package com.moontime.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Build;
import android.provider.AlarmClock;

import java.util.Calendar;

/**
 * Shared widget settings, theme resolution, customizable tap-app PendingIntent,
 * rounded background rendering, and exact-minute refresh scheduling.
 */
public final class WidgetPrefs {
    private static final String PREFS_NAME = "moon_time_widget_prefs";

    public static final String KEY_BG_OPACITY = "bg_opacity";            // 0..100
    public static final String KEY_THEME_MODE = "theme_mode";            // 0=System, 1=Dark, 2=Light
    public static final String KEY_ARTWORK_ENABLED = "artwork_enabled";  // show left moon/house
    public static final String KEY_ARTWORK_STYLE = "artwork_style";      // 0=Moon, 1=House & Sky
    public static final String KEY_TAP_MODE = "tap_mode";                // 0=Alarm, 1=Custom App, 2=Settings, 3=None
    public static final String KEY_TAP_PACKAGE = "tap_package";
    public static final String KEY_TAP_LABEL = "tap_label";
    public static final String KEY_REMOVE_SKY_BG = "remove_sky_bg";      // cutout mode (house + sun/moon only)
    public static final String KEY_EDGE_BLUR = "edge_blur";              // 0..100 soft blurred edge blend
    public static final String KEY_FONT_SCALE = "font_scale";            // 60..140 percent
    public static final String KEY_LAYOUT_POS = "layout_pos";            // 0=Auto, 1=Left, 2=Right, 3=Top, 4=Bottom
    public static final String KEY_TEXT_COLOR_CUSTOM = "text_color_custom";
    public static final String KEY_TEXT_COLOR_VALUE = "text_color_value";
    public static final String KEY_IMG_OFFSET_X = "img_offset_x";        // -30..30 percent
    public static final String KEY_IMG_OFFSET_Y = "img_offset_y";        // -30..30 percent (negative = UP)
    public static final String KEY_IMG_SCALE = "img_scale";              // 65..130 percent
    public static final String KEY_CITY_ID = "city_id";                  // CityPreset ID
    public static final String KEY_SKYLINE_THEME_ID = "skyline_theme_id";// SkylineTheme ID (0..19)
    public static final String KEY_TEMP_FAHRENHEIT = "temp_fahrenheit";  // false=°C, true=°F
    public static final String KEY_WEATHER_OVERRIDE = "weather_override";// "Auto" or condition label
    public static final String KEY_ANIM_SPEED = "anim_speed";            // 10..100 percent (default 40 = 750ms)

    public static final int THEME_SYSTEM = 0;
    public static final int THEME_DARK = 1;
    public static final int THEME_LIGHT = 2;

    public static final int STYLE_MOON = 0;
    public static final int STYLE_HOUSE = 1;
    public static final int STYLE_REAL_MOON = 2;
    public static final int STYLE_OIL_HOME = 3;
    public static final int STYLE_ANIME_HOME = 4;

    public static final int POS_AUTO = 0;
    public static final int POS_LEFT = 1;    // Image left, time right
    public static final int POS_RIGHT = 2;   // Time left, image right
    public static final int POS_TOP = 3;     // Image top, time bottom
    public static final int POS_BOTTOM = 4;  // Time top, image bottom

    public static final int TAP_ALARM = 0;
    public static final int TAP_CUSTOM_APP = 1;
    public static final int TAP_SETTINGS = 2;
    public static final int TAP_NONE = 3;

    // Dark palette
    public static final int DARK_BG = 0xFF16181F;
    public static final int DARK_TEXT = 0xFFF1EAD8;
    public static final int DARK_TEXT_MUTED = 0xCCF1EAD8;
    public static final int DARK_TEXT_PERIOD = 0xB8F1EAD8;
    public static final int DARK_BORDER = 0x16F1EAD8;

    // Light palette
    public static final int LIGHT_BG = 0xFFF6F2E9;
    public static final int LIGHT_TEXT = 0xFF1B1D24;
    public static final int LIGHT_TEXT_MUTED = 0xB81B1D24;
    public static final int LIGHT_TEXT_PERIOD = 0xA31B1D24;
    public static final int LIGHT_BORDER = 0x1C1B1D24;

    private WidgetPrefs() {}

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static int getBgOpacity(Context context) {
        return clamp(prefs(context).getInt(KEY_BG_OPACITY, 100), 0, 100);
    }

    public static void setBgOpacity(Context context, int opacity) {
        prefs(context).edit().putInt(KEY_BG_OPACITY, clamp(opacity, 0, 100)).apply();
    }

    public static int getThemeMode(Context context) {
        int mode = prefs(context).getInt(KEY_THEME_MODE, THEME_DARK);
        return (mode >= THEME_SYSTEM && mode <= THEME_LIGHT) ? mode : THEME_DARK;
    }

    public static void setThemeMode(Context context, int mode) {
        prefs(context).edit().putInt(KEY_THEME_MODE, mode).apply();
    }

    public static boolean isArtworkEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ARTWORK_ENABLED, true);
    }

    public static void setArtworkEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ARTWORK_ENABLED, enabled).apply();
    }

    public static int getArtworkStyle(Context context) {
        int style = prefs(context).getInt(KEY_ARTWORK_STYLE, STYLE_MOON);
        return ArtStyle.isValid(style) ? style : STYLE_MOON;
    }

    public static boolean isHouseStyle(int style) {
        return ArtStyle.isHouseStyle(style);
    }

    public static boolean isIllustratedHouseStyle(int style) {
        return ArtStyle.isIllustratedHouseStyle(style);
    }

    public static void setArtworkStyle(Context context, int style) {
        prefs(context).edit().putInt(KEY_ARTWORK_STYLE, style).apply();
    }

    public static boolean isRemoveSkyBg(Context context) {
        return prefs(context).getBoolean(KEY_REMOVE_SKY_BG, false);
    }

    public static void setRemoveSkyBg(Context context, boolean removeBg) {
        prefs(context).edit().putBoolean(KEY_REMOVE_SKY_BG, removeBg).apply();
    }

    public static int getEdgeBlur(Context context) {
        return clamp(prefs(context).getInt(KEY_EDGE_BLUR, 72), 0, 100);
    }

    public static void setEdgeBlur(Context context, int blur) {
        prefs(context).edit().putInt(KEY_EDGE_BLUR, clamp(blur, 0, 100)).apply();
    }

    public static int getFontScale(Context context) {
        return clamp(prefs(context).getInt(KEY_FONT_SCALE, 100), 60, 140);
    }

    public static void setFontScale(Context context, int scalePercent) {
        prefs(context).edit().putInt(KEY_FONT_SCALE, clamp(scalePercent, 60, 140)).apply();
    }

    public static int getLayoutPos(Context context) {
        int pos = prefs(context).getInt(KEY_LAYOUT_POS, POS_AUTO);
        return (pos >= POS_AUTO && pos <= POS_BOTTOM) ? pos : POS_AUTO;
    }

    public static void setLayoutPos(Context context, int pos) {
        prefs(context).edit().putInt(KEY_LAYOUT_POS, clamp(pos, POS_AUTO, POS_BOTTOM)).apply();
    }

    public static int resolveArtSide(Context context, boolean isCompact) {
        int pos = getLayoutPos(context);
        switch (pos) {
            case POS_LEFT:
                return ArtStyleRenderer.SIDE_LEFT;
            case POS_RIGHT:
                return ArtStyleRenderer.SIDE_RIGHT;
            case POS_TOP:
                return ArtStyleRenderer.SIDE_TOP;
            case POS_BOTTOM:
                return ArtStyleRenderer.SIDE_BOTTOM;
            case POS_AUTO:
            default:
                return isCompact ? ArtStyleRenderer.SIDE_TOP : ArtStyleRenderer.SIDE_LEFT;
        }
    }

    public static boolean isCustomTextColorEnabled(Context context) {
        return prefs(context).getBoolean(KEY_TEXT_COLOR_CUSTOM, false);
    }

    public static void setCustomTextColorEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_TEXT_COLOR_CUSTOM, enabled).apply();
    }

    public static int getCustomTextColor(Context context) {
        return prefs(context).getInt(KEY_TEXT_COLOR_VALUE, DARK_TEXT) | 0xFF000000;
    }

    public static void setCustomTextColor(Context context, int argb) {
        prefs(context).edit()
                .putBoolean(KEY_TEXT_COLOR_CUSTOM, true)
                .putInt(KEY_TEXT_COLOR_VALUE, argb | 0xFF000000)
                .apply();
    }

    public static int getEffectivePrimaryTextColor(Context context, boolean isDark) {
        return isCustomTextColorEnabled(context)
                ? getCustomTextColor(context)
                : getPrimaryTextColor(isDark);
    }

    public static int getEffectiveMutedTextColor(Context context, boolean isDark) {
        if (!isCustomTextColorEnabled(context)) {
            return getMutedTextColor(isDark);
        }
        return (0xCC << 24) | (getCustomTextColor(context) & 0x00FFFFFF);
    }

    public static int getEffectivePeriodTextColor(Context context, boolean isDark) {
        if (!isCustomTextColorEnabled(context)) {
            return getPeriodTextColor(isDark);
        }
        return (0xB8 << 24) | (getCustomTextColor(context) & 0x00FFFFFF);
    }

    public static int getImgOffsetX(Context context) {
        return clamp(prefs(context).getInt(KEY_IMG_OFFSET_X, 0), -30, 30);
    }

    public static void setImgOffsetX(Context context, int percent) {
        prefs(context).edit().putInt(KEY_IMG_OFFSET_X, clamp(percent, -30, 30)).apply();
    }

    public static int getImgOffsetY(Context context) {
        return clamp(prefs(context).getInt(KEY_IMG_OFFSET_Y, 0), -30, 30);
    }

    public static void setImgOffsetY(Context context, int percent) {
        prefs(context).edit().putInt(KEY_IMG_OFFSET_Y, clamp(percent, -30, 30)).apply();
    }

    public static int getImgScale(Context context) {
        return clamp(prefs(context).getInt(KEY_IMG_SCALE, 100), 50, 350);
    }

    public static void setImgScale(Context context, int percent) {
        prefs(context).edit().putInt(KEY_IMG_SCALE, clamp(percent, 50, 350)).apply();
    }

    public static int getAnimSpeed(Context context) {
        return clamp(prefs(context).getInt(KEY_ANIM_SPEED, 40), 10, 100);
    }

    public static void setAnimSpeed(Context context, int percent) {
        prefs(context).edit().putInt(KEY_ANIM_SPEED, clamp(percent, 10, 100)).apply();
    }

    public static int getAnimIntervalMs(Context context) {
        int speed = getAnimSpeed(context); // 10..100
        // 10% -> 1050ms (slow), 40% -> 750ms (default), 100% -> 150ms (fast)
        return Math.max(150, Math.round(1150f - speed * 10f));
    }

    public static int getCityId(Context context) {
        return CityPreset.get(prefs(context).getInt(KEY_CITY_ID, CityPreset.MUMBAI)).id;
    }

    public static void setCityId(Context context, int cityId) {
        prefs(context).edit().putInt(KEY_CITY_ID, CityPreset.get(cityId).id).apply();
    }

    public static int getSkylineThemeId(Context context) {
        return SkylineTheme.get(prefs(context).getInt(KEY_SKYLINE_THEME_ID, SkylineTheme.STUDIO_GHIBLI)).id;
    }

    public static void setSkylineThemeId(Context context, int themeId) {
        prefs(context).edit().putInt(KEY_SKYLINE_THEME_ID, SkylineTheme.get(themeId).id).apply();
    }

    public static boolean isTempFahrenheit(Context context) {
        return prefs(context).getBoolean(KEY_TEMP_FAHRENHEIT, false);
    }

    public static void setTempFahrenheit(Context context, boolean fahrenheit) {
        prefs(context).edit().putBoolean(KEY_TEMP_FAHRENHEIT, fahrenheit).apply();
    }

    public static String getWeatherOverride(Context context) {
        String val = prefs(context).getString(KEY_WEATHER_OVERRIDE, "Auto");
        return (val == null || val.isEmpty()) ? "Auto" : val;
    }

    public static void setWeatherOverride(Context context, String override) {
        prefs(context).edit().putString(KEY_WEATHER_OVERRIDE, (override == null || override.isEmpty()) ? "Auto" : override).apply();
    }

    public static int getTapMode(Context context) {
        int mode = prefs(context).getInt(KEY_TAP_MODE, TAP_ALARM);
        return (mode >= TAP_ALARM && mode <= TAP_NONE) ? mode : TAP_ALARM;
    }

    public static String getTapPackage(Context context) {
        return prefs(context).getString(KEY_TAP_PACKAGE, "");
    }

    public static String getTapLabel(Context context) {
        return prefs(context).getString(KEY_TAP_LABEL, "");
    }

    public static void setTapAction(Context context, int mode, String packageName, String label) {
        prefs(context).edit()
                .putInt(KEY_TAP_MODE, mode)
                .putString(KEY_TAP_PACKAGE, packageName == null ? "" : packageName)
                .putString(KEY_TAP_LABEL, label == null ? "" : label)
                .apply();
    }

    public static String getTapDisplaySummary(Context context) {
        int mode = getTapMode(context);
        if (mode == TAP_CUSTOM_APP) {
            String label = getTapLabel(context);
            return label.isEmpty() ? "Custom App" : label;
        }
        if (mode == TAP_SETTINGS) return "Widget Settings";
        if (mode == TAP_NONE) return "Disabled";
        return "Alarm / Clock";
    }

    public static boolean isDeviceNightMode(Context context) {
        int mask = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mask == Configuration.UI_MODE_NIGHT_YES;
    }

    public static boolean isEffectiveDark(Context context) {
        int mode = getThemeMode(context);
        if (mode == THEME_DARK) return true;
        if (mode == THEME_LIGHT) return false;
        return isDeviceNightMode(context);
    }

    public static int getPrimaryTextColor(boolean isDark) {
        return isDark ? DARK_TEXT : LIGHT_TEXT;
    }

    public static int getMutedTextColor(boolean isDark) {
        return isDark ? DARK_TEXT_MUTED : LIGHT_TEXT_MUTED;
    }

    public static int getPeriodTextColor(boolean isDark) {
        return isDark ? DARK_TEXT_PERIOD : LIGHT_TEXT_PERIOD;
    }

    /**
     * Builds the PendingIntent for tapping either widget based on the user's chosen app.
     * Returns null if tap action is disabled.
     */
    public static PendingIntent createTapPendingIntent(Context context, int requestCode) {
        int mode = getTapMode(context);
        if (mode == TAP_NONE) {
            return null;
        }

        PackageManager pm = context.getPackageManager();
        Intent target = null;

        if (mode == TAP_SETTINGS) {
            target = new Intent(context, MainActivity.class);
            target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        } else if (mode == TAP_CUSTOM_APP) {
            String pkg = getTapPackage(context);
            if (!pkg.isEmpty()) {
                target = pm.getLaunchIntentForPackage(pkg);
                if (target != null) {
                    target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                }
            }
        }

        // Default or fallback: open Alarm / Clock app
        if (target == null) {
            target = resolveAlarmIntent(context, pm);
        }

        return PendingIntent.getActivity(
                context,
                requestCode,
                target,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static Intent resolveAlarmIntent(Context context, PackageManager pm) {
        Intent alarm = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
        alarm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (alarm.resolveActivity(pm) != null) return alarm;

        Intent timers = new Intent(AlarmClock.ACTION_SHOW_TIMERS);
        timers.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (timers.resolveActivity(pm) != null) return timers;

        String[] clockPackages = {
                "com.sec.android.app.clockpackage",
                "com.google.android.deskclock",
                "com.android.deskclock",
                "com.oneplus.deskclock",
                "com.coloros.alarmclock"
        };
        for (String pkg : clockPackages) {
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                return launch;
            }
        }

        Intent settings = new Intent(context, MainActivity.class);
        settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return settings;
    }

    /**
     * Renders a crisp rounded-rectangle background bitmap with exact alpha transparency.
     */
    public static Bitmap renderCardBackground(
            int widthPx,
            int heightPx,
            float cornerRadiusPx,
            boolean isDark,
            int opacityPercent
    ) {
        Bitmap bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        if (opacityPercent <= 0) return bitmap;

        int baseColor = isDark ? DARK_BG : LIGHT_BG;
        int alpha = Math.round((opacityPercent / 100f) * 255f);
        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor((alpha << 24) | (baseColor & 0x00FFFFFF));

        float inset = 1.5f;
        RectF rect = new RectF(inset, inset, widthPx - inset, heightPx - inset);
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint);

        int baseBorder = isDark ? DARK_BORDER : LIGHT_BORDER;
        int borderAlpha = Math.round(((baseBorder >>> 24) & 0xFF) * (opacityPercent / 100f));
        if (borderAlpha > 0) {
            Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(2f);
            strokePaint.setColor((borderAlpha << 24) | (baseBorder & 0x00FFFFFF));
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, strokePaint);
        }
        return bitmap;
    }

    public static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            return am != null && am.canScheduleExactAlarms();
        }
        return true;
    }

    /**
     * Schedules the next minute refresh right at :00.060 so the EB Garamond
     * bitmap clock stays accurate every single minute. Uses exact alarms when
     * permitted, otherwise gracefully falls back to allow-while-idle alarms.
     */
    public static void scheduleNextMinuteTick(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        Intent intent = new Intent(context, MoonTimeWidgetProvider.class);
        intent.setAction(MoonTimeWidgetProvider.ACTION_REFRESH);
        PendingIntent pi = PendingIntent.getBroadcast(
                context,
                9001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Calendar next = Calendar.getInstance();
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 60);
        next.add(Calendar.MINUTE, 1);
        long triggerAt = next.getTimeInMillis();

        try {
            if (canScheduleExactAlarms(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pi);
        }
    }

    public static void refreshAllWidgets(Context context) {
        MoonTimeWidgetProvider.updateAllWidgets(context);
        OneLineWidgetProvider.updateAllWidgets(context);
        CitySkyWidgetProvider.updateAllWidgets(context);
    }

    private static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}
