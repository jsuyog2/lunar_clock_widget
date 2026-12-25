package com.moontime.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.RemoteViews;

/**
 * 2:1 City Sky, Live Weather & Clock Home Screen Widget.
 * Renders immediately from cached/fallback weather, then asynchronously refreshes
 * Open-Meteo data when stale (30-min cache TTL).
 */
public class CitySkyWidgetProvider extends AppWidgetProvider {

    @Override
    public void onEnabled(Context context) {
        super.onEnabled(context);
        WidgetPrefs.scheduleNextMinuteTick(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId, true);
        }
        WidgetPrefs.scheduleNextMinuteTick(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(
            Context context,
            AppWidgetManager appWidgetManager,
            int appWidgetId,
            Bundle newOptions
    ) {
        updateWidget(context, appWidgetManager, appWidgetId, false);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || MoonTimeWidgetProvider.ACTION_REFRESH.equals(action)) {
            updateAllWidgets(context);
            WidgetPrefs.scheduleNextMinuteTick(context);
        }
    }

    public static void updateAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName component = new ComponentName(context, CitySkyWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(component);
        for (int i = 0; i < ids.length; i++) {
            updateWidget(context, manager, ids[i], i == 0);
        }
    }

    private static int[] resolveWidgetSizePx(Context context, AppWidgetManager manager, int appWidgetId) {
        int wDp = 320;
        int hDp = 160;
        Bundle options = manager.getAppWidgetOptions(appWidgetId);
        if (options != null) {
            boolean isLandscape = context.getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE;
            wDp = options.getInt(
                    isLandscape ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                                : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
                    320
            );
            hDp = options.getInt(
                    isLandscape ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                                : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
                    160
            );
        }
        if (wDp < 180) wDp = 180;
        if (hDp < 90) hDp = 90;
        // Clamp rendered aspect ratio close to 2:1 (1.5..2.6) for balanced legibility
        float ratio = wDp / (float) hDp;
        if (ratio < 1.55f) ratio = 1.55f;
        if (ratio > 2.6f) ratio = 2.6f;
        int renderH = 400;
        int renderW = Math.round(renderH * ratio);
        if (renderW > 1040) renderW = 1040;
        return new int[]{renderW, renderH};
    }

    private static void applySnapshot(
            Context context,
            AppWidgetManager manager,
            int appWidgetId,
            int cityId,
            int themeId,
            WeatherService.Data weather,
            String weatherOverride,
            boolean fahrenheit
    ) {
        int[] px = resolveWidgetSizePx(context, manager, appWidgetId);
        long now = System.currentTimeMillis();
        Bitmap bmp = CitySkyRenderer.render(
                context,
                px[0],
                px[1],
                now,
                cityId,
                themeId,
                weather,
                weatherOverride,
                fahrenheit,
                -1f,
                0f
        );

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_city_sky);
        views.setImageViewBitmap(R.id.city_sky_image, bmp);

        PendingIntent tapIntent = WidgetPrefs.createTapPendingIntent(context, 3000 + appWidgetId);
        if (tapIntent != null) {
            views.setOnClickPendingIntent(R.id.city_sky_root, tapIntent);
        }
        manager.updateAppWidget(appWidgetId, views);
    }

    static void updateWidget(
            Context context,
            AppWidgetManager manager,
            int appWidgetId,
            boolean triggerWeatherRefresh
    ) {
        final Context appCtx = context.getApplicationContext();
        final int cityId = WidgetPrefs.getCityId(appCtx);
        final int themeId = WidgetPrefs.getSkylineThemeId(appCtx);
        final boolean fahrenheit = WidgetPrefs.isTempFahrenheit(appCtx);
        final String weatherOverride = WidgetPrefs.getWeatherOverride(appCtx);
        final CityPreset city = CityPreset.get(cityId);
        final WeatherService.Data cached = WeatherService.getCachedOrFallback(appCtx, city);

        applySnapshot(appCtx, manager, appWidgetId, cityId, themeId, cached, weatherOverride, fahrenheit);

        if (triggerWeatherRefresh && "Auto".equals(weatherOverride)) {
            WeatherService.refreshIfStale(appCtx, city, false, updated -> {
                if (updated != null && (updated.tempC != cached.tempC
                        || !updated.condition.equals(cached.condition)
                        || updated.isLive != cached.isLive)) {
                    AppWidgetManager mgr = AppWidgetManager.getInstance(appCtx);
                    ComponentName component = new ComponentName(appCtx, CitySkyWidgetProvider.class);
                    int[] ids = mgr.getAppWidgetIds(component);
                    int curCity = WidgetPrefs.getCityId(appCtx);
                    if (curCity != cityId) return;
                    int curTheme = WidgetPrefs.getSkylineThemeId(appCtx);
                    boolean curF = WidgetPrefs.isTempFahrenheit(appCtx);
                    String curOv = WidgetPrefs.getWeatherOverride(appCtx);
                    for (int id : ids) {
                        applySnapshot(appCtx, mgr, id, curCity, curTheme, updated, curOv, curF);
                    }
                }
            });
        }
    }
}
