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
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.View;
import android.widget.RemoteViews;

/**
 * Responsive Home Screen widget provider:
 * - Wide (3x2, 4x2, 2:1+): full-height left artwork fading RIGHT, right-aligned clock
 * - Compact / Square (2x2): full-width top artwork fading BOTTOM, centered clock below
 *
 * Bitmaps are generated at the widget's ACTUAL aspect ratio so the moon stays perfectly
 * round and cottages never squeeze or stretch on any launcher grid size.
 */
public class MoonTimeWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_REFRESH = "com.moontime.widget.ACTION_REFRESH";
    private static final int ARTWORK_SIZE_PX = 400;
    private static final Handler liveHandler = new Handler(Looper.getMainLooper());
    private static Context liveAppCtx;
    private static final Runnable liveTicker = new Runnable() {
        @Override
        public void run() {
            Context ctx = liveAppCtx;
            if (ctx == null) return;
            if (!WidgetPrefs.isArtworkEnabled(ctx)
                    || WidgetPrefs.getArtworkStyle(ctx) != ArtStyle.MUMBAI_3D_BLOCK) {
                return;
            }
            AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, MoonTimeWidgetProvider.class));
            if (ids == null || ids.length == 0) return;

            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            if (pm != null && pm.isInteractive()) {
                for (int id : ids) {
                    updateWidget(ctx, mgr, id);
                }
            }
            liveHandler.postDelayed(this, 850L);
        }
    };

    private static void ensureLiveTicker(Context context) {
        liveAppCtx = context.getApplicationContext();
        liveHandler.removeCallbacks(liveTicker);
        // Home Screen animation runs natively via ViewFlipper (150ms flipInterval);
        // AlarmManager updates the clock, time-of-day lighting, and lunar moon every minute.
    }

    @Override
    public void onEnabled(Context context) {
        super.onEnabled(context);
        WidgetPrefs.scheduleNextMinuteTick(context);
        ensureLiveTicker(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId);
        }
        WidgetPrefs.scheduleNextMinuteTick(context);
        ensureLiveTicker(context);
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
                || ACTION_REFRESH.equals(action)) {
            WidgetPrefs.refreshAllWidgets(context);
            WidgetPrefs.scheduleNextMinuteTick(context);
            ensureLiveTicker(context);
        }
    }

    public static void updateAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName component = new ComponentName(context, MoonTimeWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(component);
        for (int id : ids) {
            updateWidget(context, manager, id);
        }
        ensureLiveTicker(context);
    }

    private static int[] resolveWidgetSizeDp(Context context, AppWidgetManager manager, int appWidgetId) {
        Bundle options = manager.getAppWidgetOptions(appWidgetId);
        if (options == null) {
            return new int[]{320, 160};
        }
        boolean isLandscape = context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int wDp = options.getInt(
                isLandscape ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                            : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
                260
        );
        int hDp = options.getInt(
                isLandscape ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                            : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
                140
        );
        if (wDp <= 0) wDp = 260;
        if (hDp <= 0) hDp = 140;
        return new int[]{wDp, hDp};
    }

    private static boolean isCompactSize(int wDp, int hDp) {
        // 2x2 (~160x180) => compact (art TOP, clock BOTTOM)
        // 3x2 (~240x180) and 4x2 (~330x180) => WIDE (art LEFT, clock RIGHT)
        return wDp < 200 || (wDp < hDp * 1.15f);
    }

    static void updateWidget(Context context, AppWidgetManager manager, int appWidgetId) {
        long now = System.currentTimeMillis();
        int themeMode = WidgetPrefs.getThemeMode(context);
        boolean isDark = WidgetPrefs.isEffectiveDark(context);
        int opacity = WidgetPrefs.getBgOpacity(context);
        boolean showArtwork = WidgetPrefs.isArtworkEnabled(context);
        int artworkStyle = WidgetPrefs.getArtworkStyle(context);
        boolean removeSkyBg = WidgetPrefs.isRemoveSkyBg(context);
        int edgeBlur = WidgetPrefs.getEdgeBlur(context);

        int[] sizeDp = resolveWidgetSizeDp(context, manager, appWidgetId);
        int wDp = sizeDp[0];
        int hDp = sizeDp[1];
        boolean compact = isCompactSize(wDp, hDp);
        int artSide = WidgetPrefs.resolveArtSide(context, compact);
        int fontScale = WidgetPrefs.getFontScale(context);
        int imgOffsetX = WidgetPrefs.getImgOffsetX(context);
        int imgOffsetY = WidgetPrefs.getImgOffsetY(context);
        int imgScale = WidgetPrefs.getImgScale(context);
        int primaryColor = WidgetPrefs.getEffectivePrimaryTextColor(context, isDark);
        int mutedColor = WidgetPrefs.getEffectiveMutedTextColor(context, isDark);
        int periodColor = WidgetPrefs.getEffectivePeriodTextColor(context, isDark);

        // Generate card & full-bleed artwork at the widget's REAL aspect ratio so circles stay round
        float aspect = Math.max(0.65f, Math.min(3.2f, (float) wDp / (float) hDp));
        int bgW;
        int bgH;
        if (aspect >= 1.0f) {
            bgW = 720;
            bgH = Math.max(225, Math.round(720f / aspect));
        } else {
            bgH = 600;
            bgW = Math.max(390, Math.round(600f * aspect));
        }
        float pxPerDp = bgW / (float) wDp;
        float bgR = Math.max(36f, Math.min(82f, 28f * pxPerDp));

        int layoutRes;
        if (artSide == ArtStyleRenderer.SIDE_RIGHT) {
            layoutRes = R.layout.widget_moon_time_right;
        } else if (artSide == ArtStyleRenderer.SIDE_TOP) {
            layoutRes = R.layout.widget_moon_time_compact;
        } else if (artSide == ArtStyleRenderer.SIDE_BOTTOM) {
            layoutRes = R.layout.widget_moon_time_bottom;
        } else {
            layoutRes = R.layout.widget_moon_time;
        }
        RemoteViews views = new RemoteViews(context.getPackageName(), layoutRes);

        // Layer 1: Background transparency + theme
        if (themeMode == WidgetPrefs.THEME_SYSTEM) {
            views.setImageViewResource(R.id.widget_bg_image, R.drawable.widget_bg);
            int alpha255 = Math.round((opacity / 100f) * 255f);
            views.setInt(R.id.widget_bg_image, "setImageAlpha", alpha255);
        } else {
            Bitmap bg = WidgetPrefs.renderCardBackground(bgW, bgH, bgR, isDark, opacity);
            views.setImageViewBitmap(R.id.widget_bg_image, bg);
            views.setInt(R.id.widget_bg_image, "setImageAlpha", 255);
        }

        // Layer 1.5: City Sky & Weather 20-theme mode (self-contained full-card artwork + clock + weather)
        if (showArtwork && ArtStyle.isCitySkyStyle(artworkStyle)) {
            int themeId = artworkStyle - ArtStyle.CITY_STYLE_BASE;
            int cityId = WidgetPrefs.getCityId(context);
            boolean fahrenheit = WidgetPrefs.isTempFahrenheit(context);
            String weatherOv = WidgetPrefs.getWeatherOverride(context);
            CityPreset city = CityPreset.get(cityId);
            WeatherService.Data cached = WeatherService.getCachedOrFallback(context, city);

            int cityW = (aspect >= 1.2f) ? bgW : 720;
            int cityH = (aspect >= 1.2f) ? bgH : 360;
            Bitmap cityBmp = CitySkyRenderer.render(
                    context, cityW, cityH, now, cityId, themeId, cached, weatherOv, fahrenheit, -1f, 0f);
            views.setViewVisibility(R.id.widget_bg_image, View.GONE);
            views.setViewVisibility(R.id.fullbleed_art_image, View.VISIBLE);
            views.setImageViewBitmap(R.id.fullbleed_art_image, cityBmp);
            views.setContentDescription(R.id.fullbleed_art_image, ArtStyle.get(artworkStyle).name);
            views.setViewVisibility(R.id.moon_image, View.GONE);
            views.setViewVisibility(R.id.clock_image, View.GONE);

            PendingIntent tapIntent = WidgetPrefs.createTapPendingIntent(context, 1000 + appWidgetId);
            views.setOnClickPendingIntent(R.id.widget_root, tapIntent);
            manager.updateAppWidget(appWidgetId, views);

            if ("Auto".equals(weatherOv)) {
                final Context appCtx = context.getApplicationContext();
                WeatherService.refreshIfStale(appCtx, city, false, updated -> {
                    if (updated != null && (updated.tempC != cached.tempC
                            || !updated.condition.equals(cached.condition)
                            || updated.isLive != cached.isLive)) {
                        updateAllWidgets(appCtx);
                    }
                });
            }
            return;
        }

        views.setViewVisibility(R.id.widget_bg_image, View.VISIBLE);
        views.setViewVisibility(R.id.clock_image, View.VISIBLE);

        // Layer 2 vs Layer 3: Full-bleed directional blur when illustrated house + Sky ON + Blur > 0
        boolean useFullBleed = showArtwork
                && ((WidgetPrefs.isIllustratedHouseStyle(artworkStyle) && !removeSkyBg && edgeBlur > 0)
                        || artworkStyle == ArtStyle.MUMBAI_3D_BLOCK);

        if (!showArtwork) {
            views.setViewVisibility(R.id.fullbleed_art_image, View.GONE);
            views.setViewVisibility(R.id.fullbleed_art_flipper, View.GONE);
            views.setViewVisibility(R.id.moon_image, View.GONE);
        } else if (useFullBleed && artworkStyle == ArtStyle.MUMBAI_3D_BLOCK) {
            int[] flipperIds = {
                    R.id.vf_frame_0, R.id.vf_frame_1, R.id.vf_frame_2, R.id.vf_frame_3, R.id.vf_frame_4,
                    R.id.vf_frame_5, R.id.vf_frame_6, R.id.vf_frame_7, R.id.vf_frame_8, R.id.vf_frame_9
            };
            // Seamless ping-pong sequence across the 15 upscaled Zip frames
            int[] seq = {1, 3, 5, 7, 9, 11, 13, 15, 11, 6};
            java.io.File frameDir = new java.io.File(context.getCacheDir(), "widget_frames");
            if (!frameDir.exists()) frameDir.mkdirs();
            String prefix = "w_" + appWidgetId + "_";
            java.io.File[] oldFiles = frameDir.listFiles();
            if (oldFiles != null) {
                for (java.io.File f : oldFiles) {
                    if (f.getName().startsWith(prefix)) f.delete();
                }
            }
            long gen = now / 1000L;
            for (int i = 0; i < flipperIds.length; i++) {
                float encodedSlot = -(100f + i);
                Bitmap frameBmp = ArtStyleRenderer.renderFullBleed(
                        context, artworkStyle, now, bgW, bgH, bgR, isDark, artSide, edgeBlur, removeSkyBg,
                        -1f, encodedSlot, imgOffsetX, imgOffsetY, imgScale
                );
                String fname = prefix + "f" + i + "_" + gen + ".png";
                java.io.File outFile = new java.io.File(frameDir, fname);
                try (java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile)) {
                    frameBmp.compress(Bitmap.CompressFormat.PNG, 92, fos);
                } catch (Exception ignored) {}
                frameBmp.recycle();
                android.net.Uri uri = android.net.Uri.parse(
                        "content://" + WidgetFrameProvider.AUTHORITY + "/" + fname
                );
                views.setImageViewUri(flipperIds[i], uri);
            }
            views.setInt(R.id.fullbleed_art_flipper, "setFlipInterval", WidgetPrefs.getAnimIntervalMs(context));
            views.setViewVisibility(R.id.fullbleed_art_image, View.GONE);
            views.setViewVisibility(R.id.fullbleed_art_flipper, View.VISIBLE);
            views.setContentDescription(R.id.fullbleed_art_flipper, ArtStyle.get(artworkStyle).name);
            views.setViewVisibility(R.id.moon_image, View.INVISIBLE);
        } else if (useFullBleed) {
            views.setViewVisibility(R.id.fullbleed_art_flipper, View.GONE);
            Bitmap bleed;
            if (artworkStyle == ArtStyle.OIL_PAINT_HOME || artworkStyle == ArtStyle.ANIME_HOME) {
                boolean isOil = (artworkStyle == ArtStyle.OIL_PAINT_HOME);
                bleed = ArtworkSceneRenderer.renderFullBleedScene(
                        context, now, bgW, bgH, bgR, isDark, isOil, artSide, edgeBlur, -1f, 0f,
                        imgOffsetX, imgOffsetY, imgScale
                );
            } else {
                bleed = ArtStyleRenderer.renderFullBleed(
                        context, artworkStyle, now, bgW, bgH, bgR, isDark, artSide, edgeBlur, removeSkyBg,
                        -1f, 0f, imgOffsetX, imgOffsetY, imgScale
                );
            }
            views.setImageViewBitmap(R.id.fullbleed_art_image, bleed);
            views.setViewVisibility(R.id.fullbleed_art_image, View.VISIBLE);
            views.setContentDescription(R.id.fullbleed_art_image, ArtStyle.get(artworkStyle).name);
            views.setViewVisibility(R.id.moon_image, View.INVISIBLE);
        } else {
            views.setViewVisibility(R.id.fullbleed_art_flipper, View.GONE);
            views.setViewVisibility(R.id.fullbleed_art_image, View.GONE);
            views.setViewVisibility(R.id.moon_image, View.VISIBLE);
            Bitmap art;
            String desc = ArtStyle.get(artworkStyle).name;
            if (artworkStyle == ArtStyle.ACTUAL_MOON) {
                double phase = MoonPhaseRenderer.getPhase(now);
                art = ArtworkSceneRenderer.renderRealMoon(context, now, ARTWORK_SIZE_PX, isDark);
                desc = "Actual moon, "
                        + MoonPhaseRenderer.getPhaseName(phase)
                        + ", "
                        + MoonPhaseRenderer.getIlluminationPercent(phase)
                        + "% illuminated";
            } else if (artworkStyle == ArtStyle.OIL_PAINT_HOME) {
                art = ArtworkSceneRenderer.renderIllustratedHouseScene(
                        context, now, ARTWORK_SIZE_PX, isDark, true, removeSkyBg, edgeBlur, -1f, 0f,
                        imgOffsetX, imgOffsetY, imgScale
                );
            } else if (artworkStyle == ArtStyle.ANIME_HOME) {
                art = ArtworkSceneRenderer.renderIllustratedHouseScene(
                        context, now, ARTWORK_SIZE_PX, isDark, false, removeSkyBg, edgeBlur, -1f, 0f,
                        imgOffsetX, imgOffsetY, imgScale
                );
            } else if (artworkStyle == ArtStyle.MINIMAL_HOME) {
                art = HouseSkyRenderer.renderHouseScene(now, ARTWORK_SIZE_PX, isDark);
            } else if (artworkStyle == ArtStyle.MINIMAL_MOON) {
                double phase = MoonPhaseRenderer.getPhase(now);
                art = MoonPhaseRenderer.renderMoonBitmap(now, ARTWORK_SIZE_PX, isDark);
                desc = MoonPhaseRenderer.getPhaseName(phase)
                        + ", "
                        + MoonPhaseRenderer.getIlluminationPercent(phase)
                        + "% illuminated";
            } else {
                art = ArtStyleRenderer.renderSquare(
                        context, artworkStyle, now, ARTWORK_SIZE_PX, isDark, removeSkyBg, -1f, 0f,
                        imgOffsetX, imgOffsetY, imgScale
                );
            }
            views.setImageViewBitmap(R.id.moon_image, art);
            views.setContentDescription(R.id.moon_image, desc);
        }

        // Clock alignment matches side opposite the artwork (centered when top/bottom or art hidden)
        int alignMode;
        if (!showArtwork || artSide == ArtStyleRenderer.SIDE_TOP || artSide == ArtStyleRenderer.SIDE_BOTTOM) {
            alignMode = ClockBitmapRenderer.ALIGN_CENTER;
        } else if (artSide == ArtStyleRenderer.SIDE_RIGHT) {
            alignMode = ClockBitmapRenderer.ALIGN_LEFT;
        } else {
            alignMode = ClockBitmapRenderer.ALIGN_RIGHT;
        }
        Bitmap clockBitmap = ClockBitmapRenderer.renderStackedClock(
                context, now, isDark, alignMode, fontScale, primaryColor, mutedColor, periodColor
        );
        views.setImageViewBitmap(R.id.clock_image, clockBitmap);

        PendingIntent tapIntent = WidgetPrefs.createTapPendingIntent(context, 1000 + appWidgetId);
        views.setOnClickPendingIntent(R.id.widget_root, tapIntent);

        manager.updateAppWidget(appWidgetId, views);
    }
}
