package com.moontime.widget;

/**
 * Extensible city configuration catalog for the City Sky & Clock widget.
 * Add new cities here without modifying weather or rendering logic.
 */
public final class CityPreset {
    public static final int MUMBAI = 0;
    public static final int NEW_YORK = 1;
    public static final int TOKYO = 2;
    public static final int LONDON = 3;
    public static final int PARIS = 4;
    public static final int SYDNEY = 5;

    public final int id;
    public final String name;
    public final String subtitle;
    public final double lat;
    public final double lon;
    public final String timezoneId;
    public final int fallbackTempC;
    public final float defaultSunriseHour; // local hour (e.g. 6.9 = 6:54 AM)
    public final float defaultSunsetHour;  // local hour (e.g. 18.1 = 6:06 PM)
    public final String fallbackWeather;

    public CityPreset(
            int id, String name, String subtitle,
            double lat, double lon, String timezoneId,
            int fallbackTempC, float defaultSunriseHour, float defaultSunsetHour,
            String fallbackWeather
    ) {
        this.id = id;
        this.name = name;
        this.subtitle = subtitle;
        this.lat = lat;
        this.lon = lon;
        this.timezoneId = timezoneId;
        this.fallbackTempC = fallbackTempC;
        this.defaultSunriseHour = defaultSunriseHour;
        this.defaultSunsetHour = defaultSunsetHour;
        this.fallbackWeather = fallbackWeather;
    }

    public static final CityPreset[] ALL = {
            new CityPreset(MUMBAI, "Mumbai", "Marine Drive", 18.9438, 72.8231, "Asia/Kolkata", 28, 7.1f, 18.15f, WeatherService.COND_CLEAR),
            new CityPreset(NEW_YORK, "New York", "Manhattan / Central Park", 40.7580, -73.9855, "America/New_York", 18, 7.3f, 16.55f, WeatherService.COND_CLEAR),
            new CityPreset(TOKYO, "Tokyo", "Shibuya / Mt. Fuji", 35.6762, 139.6503, "Asia/Tokyo", 14, 6.8f, 16.6f, WeatherService.COND_CLEAR),
            new CityPreset(LONDON, "London", "Big Ben / Thames", 51.5007, -0.1246, "Europe/London", 9, 8.05f, 15.9f, WeatherService.COND_RAINY),
            new CityPreset(PARIS, "Paris", "Eiffel Tower / Seine", 48.8584, 2.2945, "Europe/Paris", 6, 8.7f, 16.95f, WeatherService.COND_CLEAR),
            new CityPreset(SYDNEY, "Sydney", "Opera House / Harbour Bridge", -33.8568, 151.2153, "Australia/Sydney", 22, 5.75f, 20.1f, WeatherService.COND_CLEAR),
    };

    public static CityPreset get(int id) {
        for (CityPreset c : ALL) {
            if (c.id == id) return c;
        }
        return ALL[0];
    }
}
