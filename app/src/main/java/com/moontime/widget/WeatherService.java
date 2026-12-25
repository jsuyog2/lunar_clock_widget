package com.moontime.widget;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lightweight zero-dependency Open-Meteo weather service with 30-minute caching,
 * automatic offline fallback, WMO condition mapping, and real sunrise/sunset times.
 */
public final class WeatherService {
    private static final String PREFS = "city_weather_cache_v1";
    private static final long CACHE_TTL_MS = 30L * 60L * 1000L;

    public static final String COND_CLEAR = "Clear";
    public static final String COND_CLOUDY = "Cloudy";
    public static final String COND_OVERCAST = "Overcast";
    public static final String COND_RAINY = "Rainy";
    public static final String COND_STORMY = "Stormy";
    public static final String COND_SNOWY = "Snowy";

    public static final String[] OVERRIDE_OPTIONS = {
            "Auto", COND_CLEAR, COND_CLOUDY, COND_OVERCAST, COND_RAINY, COND_STORMY, COND_SNOWY
    };

    public static final class Data {
        public final int tempC;
        public final String condition;
        public final float sunriseHour; // local hour in city's timezone
        public final float sunsetHour;  // local hour in city's timezone
        public final boolean isLive;
        public final long fetchedAtMs;

        public Data(int tempC, String condition, float sunriseHour, float sunsetHour, boolean isLive, long fetchedAtMs) {
            this.tempC = tempC;
            this.condition = condition;
            this.sunriseHour = sunriseHour;
            this.sunsetHour = sunsetHour;
            this.isLive = isLive;
            this.fetchedAtMs = fetchedAtMs;
        }

        public int displayTemp(boolean fahrenheit) {
            return fahrenheit ? Math.round(tempC * 9f / 5f + 32f) : tempC;
        }

        public String formattedTemp(boolean fahrenheit) {
            return displayTemp(fahrenheit) + (fahrenheit ? "°F" : "°C");
        }
    }

    public interface Callback {
        void onUpdated(Data data);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private WeatherService() {}

    public static Data getCachedOrFallback(Context ctx, CityPreset city) {
        SharedPreferences sp = ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String p = "c" + city.id + "_";
        if (sp.contains(p + "tempC")) {
            return new Data(
                    sp.getInt(p + "tempC", city.fallbackTempC),
                    sp.getString(p + "cond", city.fallbackWeather),
                    sp.getFloat(p + "rise", city.defaultSunriseHour),
                    sp.getFloat(p + "set", city.defaultSunsetHour),
                    true,
                    sp.getLong(p + "ts", 0L)
            );
        }
        return new Data(city.fallbackTempC, city.fallbackWeather, city.defaultSunriseHour, city.defaultSunsetHour, false, 0L);
    }

    public static void refreshIfStale(Context ctx, CityPreset city, boolean force, Callback cb) {
        Data current = getCachedOrFallback(ctx, city);
        long age = System.currentTimeMillis() - current.fetchedAtMs;
        if (!force && current.isLive && age < CACHE_TTL_MS) {
            if (cb != null) cb.onUpdated(current);
            return;
        }
        final Context appCtx = ctx.getApplicationContext();
        EXECUTOR.execute(() -> {
            Data fetched = fetchOpenMeteo(city);
            if (fetched != null) {
                SharedPreferences sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                String p = "c" + city.id + "_";
                sp.edit()
                        .putInt(p + "tempC", fetched.tempC)
                        .putString(p + "cond", fetched.condition)
                        .putFloat(p + "rise", fetched.sunriseHour)
                        .putFloat(p + "set", fetched.sunsetHour)
                        .putLong(p + "ts", fetched.fetchedAtMs)
                        .apply();
                if (cb != null) cb.onUpdated(fetched);
            } else if (cb != null) {
                cb.onUpdated(current);
            }
        });
    }

    private static Data fetchOpenMeteo(CityPreset city) {
        HttpURLConnection conn = null;
        try {
            String urlStr = String.format(Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                            + "&current=temperature_2m,weather_code&daily=sunrise,sunset&timezone=%s&forecast_days=1",
                    city.lat, city.lon, city.timezoneId
            );
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestMethod("GET");
            if (conn.getResponseCode() != 200) return null;

            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();

            JSONObject root = new JSONObject(sb.toString());
            JSONObject cur = root.getJSONObject("current");
            int tempC = (int) Math.round(cur.getDouble("temperature_2m"));
            int code = cur.getInt("weather_code");
            String cond = mapWmoCode(code);

            float rise = city.defaultSunriseHour;
            float set = city.defaultSunsetHour;
            JSONObject daily = root.optJSONObject("daily");
            if (daily != null) {
                JSONArray ra = daily.optJSONArray("sunrise");
                JSONArray sa = daily.optJSONArray("sunset");
                if (ra != null && ra.length() > 0) rise = parseIsoHour(ra.getString(0), rise);
                if (sa != null && sa.length() > 0) set = parseIsoHour(sa.getString(0), set);
            }
            return new Data(tempC, cond, rise, set, true, System.currentTimeMillis());
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static float parseIsoHour(String iso, float fallback) {
        try {
            int tIdx = iso.indexOf('T');
            if (tIdx < 0) return fallback;
            String hm = iso.substring(tIdx + 1);
            String[] parts = hm.split(":");
            return Integer.parseInt(parts[0]) + Integer.parseInt(parts[1]) / 60f;
        } catch (Exception e) {
            return fallback;
        }
    }

    public static String mapWmoCode(int code) {
        if (code == 0 || code == 1) return COND_CLEAR;
        if (code == 2) return COND_CLOUDY;
        if (code == 3 || code == 45 || code == 48) return COND_OVERCAST;
        if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return COND_RAINY;
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return COND_SNOWY;
        if (code >= 95) return COND_STORMY;
        return COND_CLOUDY;
    }

    public static float getCityLocalHour(CityPreset city, long timeMillis) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone(city.timezoneId));
        c.setTimeInMillis(timeMillis);
        return c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60f;
    }

    /**
     * Resolves the 5 time-of-day states:
     * Morning / Sunrise (5:00 - 10:59)
     * Afternoon / Clear (11:00 - 15:59)
     * Golden Hour / Sunset (16:00 - 18:59)
     * Dusk / Overcast (when weather is cloudy/overcast/rainy/stormy during daytime)
     * Night (19:00 - 4:59)
     */
    public static String resolveDayStateLabel(float hour, String condition) {
        if (hour >= 19.0f || hour < 5.0f) return "Night";
        boolean gloomy = COND_OVERCAST.equals(condition) || COND_RAINY.equals(condition) || COND_STORMY.equals(condition);
        if (gloomy) return "Overcast";
        if (hour < 11.0f) return "Sunrise";
        if (hour < 16.0f) return "Sunny";
        return "Golden Hour";
    }
}
