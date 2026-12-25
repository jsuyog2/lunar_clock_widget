package com.moontime.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.RemoteViews;

/**
 * Minimal single-line Home Screen widget showing only time and date (no moon or house).
 * Automatically switches to a crisp centered compact stacked layout when resized narrow (2x1).
 */
public class OneLineWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId);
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
        updateWidget(context, appWidgetManager, appWidgetId);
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
        ComponentName component = new ComponentName(context, OneLineWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(component);
        for (int id : ids) {
            updateWidget(context, manager, id);
        }
    }

    static void updateWidget(Context context, AppWidgetManager manager, int appWidgetId) {
        long now = System.currentTimeMillis();
        int themeMode = WidgetPrefs.getThemeMode(context);
        boolean isDark = WidgetPrefs.isEffectiveDark(context);
        int opacity = WidgetPrefs.getBgOpacity(context);

        Bundle options = manager.getAppWidgetOptions(appWidgetId);
        int minW = (options != null) ? options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 260) : 260;
        boolean compact = (minW > 0 && minW < 215);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_one_line);

        if (themeMode == WidgetPrefs.THEME_SYSTEM) {
            views.setImageViewResource(R.id.oneline_bg_image, R.drawable.widget_bg_oneline);
            int alpha255 = Math.round((opacity / 100f) * 255f);
            views.setInt(R.id.oneline_bg_image, "setImageAlpha", alpha255);
        } else {
            int bgW = compact ? 420 : 680;
            int bgH = compact ? 180 : 148;
            Bitmap bg = WidgetPrefs.renderCardBackground(bgW, bgH, 52f, isDark, opacity);
            views.setImageViewBitmap(R.id.oneline_bg_image, bg);
            views.setInt(R.id.oneline_bg_image, "setImageAlpha", 255);
        }

        int fontScale = WidgetPrefs.getFontScale(context);
        int primaryColor = WidgetPrefs.getEffectivePrimaryTextColor(context, isDark);
        int mutedColor = WidgetPrefs.getEffectiveMutedTextColor(context, isDark);
        int periodColor = WidgetPrefs.getEffectivePeriodTextColor(context, isDark);

        Bitmap clockBitmap = compact
                ? ClockBitmapRenderer.renderOneLineCompact(
                        context, now, isDark, fontScale, primaryColor, mutedColor, periodColor
                )
                : ClockBitmapRenderer.renderOneLineClock(
                        context, now, isDark, fontScale, primaryColor, mutedColor, periodColor
                );
        views.setImageViewBitmap(R.id.oneline_clock_image, clockBitmap);

        PendingIntent tapIntent = WidgetPrefs.createTapPendingIntent(context, 2000 + appWidgetId);
        views.setOnClickPendingIntent(R.id.oneline_root, tapIntent);

        manager.updateAppWidget(appWidgetId, views);
    }
}
