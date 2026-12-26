package com.moontime.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Calendar;
import java.util.Random;

/**
 * Renders all 29 Painting & Animation styles using:
 * - Real generated cottages for Acrylic, Watercolor/Pastel, Gouache/Casein, Oil/Encaustic, Anime/Hybrid
 * - 22 distinct custom architectural homes via DistinctHouseDrawer
 * - 4-way directional full-bleed blur (LEFT, RIGHT, TOP, BOTTOM)
 * - Exact 6 Primary Parts of the Day (Morning, Noon, Afternoon, Evening, Night, Midnight)
 */
public final class ArtStyleRenderer {
    public static final int SIDE_LEFT = 0;   // image left, blur fades right
    public static final int SIDE_RIGHT = 1;  // image right, blur fades left
    public static final int SIDE_TOP = 2;    // image top, blur fades bottom
    public static final int SIDE_BOTTOM = 3; // image bottom, blur fades top

    private static final java.util.HashMap<Integer, Bitmap> houseCache = new java.util.HashMap<>();
    private static final java.util.HashMap<Integer, Bitmap> timelapseCache = new java.util.HashMap<>();

    // 15 real 24h timelapse frames ordered by local hour (0.0 .. 24.0)
    private static final float[] TIMELAPSE_HOURS = {
            0.00f,  // #09 Midnight
            3.00f,  // #10 Late Night
            5.00f,  // #11 Pre-Dawn
            5.75f,  // #12 Dawn
            6.40f,  // #13 Early Sunrise
            7.00f,  // #14 Sunrise
            8.50f,  // #15 Morning
            11.50f, // #01 Noon / Bright Day
            14.50f, // #02 Afternoon
            16.75f, // #03 Golden Hour
            17.90f, // #04 Sunset
            18.60f, // #05 Dusk / Twilight
            19.40f, // #06 Early Night
            20.50f, // #07 Night
            22.00f, // #08 Deep Night
            24.00f  // #09 Midnight wrap
    };
    private static final int[] TIMELAPSE_RES = {
            R.drawable.timelapse_09,
            R.drawable.timelapse_10,
            R.drawable.timelapse_11,
            R.drawable.timelapse_12,
            R.drawable.timelapse_13,
            R.drawable.timelapse_14,
            R.drawable.timelapse_15,
            R.drawable.timelapse_01,
            R.drawable.timelapse_02,
            R.drawable.timelapse_03,
            R.drawable.timelapse_04,
            R.drawable.timelapse_05,
            R.drawable.timelapse_06,
            R.drawable.timelapse_07,
            R.drawable.timelapse_08,
            R.drawable.timelapse_09
    };

    private ArtStyleRenderer() {}

    public static Bitmap renderFullBleed(
            Context ctx,
            int styleId,
            long timeMillis,
            int cardW,
            int cardH,
            float cardCornerRadius,
            boolean isDark,
            int artSide,
            int edgeBlurPercent,
            float hourOverride,
            float animPhase
    ) {
        return renderFullBleed(ctx, styleId, timeMillis, cardW, cardH, cardCornerRadius,
                isDark, artSide, edgeBlurPercent, hourOverride, animPhase, 0, 0, 100);
    }

    public static Bitmap renderFullBleed(
            Context ctx,
            int styleId,
            long timeMillis,
            int cardW,
            int cardH,
            float cardCornerRadius,
            boolean isDark,
            int artSide,
            int edgeBlurPercent,
            float hourOverride,
            float animPhase,
            int imgOffsetXPct,
            int imgOffsetYPct,
            int imgScalePct
    ) {
        return renderFullBleed(ctx, styleId, timeMillis, cardW, cardH, cardCornerRadius,
                isDark, artSide, edgeBlurPercent, false, hourOverride, animPhase,
                imgOffsetXPct, imgOffsetYPct, imgScalePct);
    }

    public static Bitmap renderFullBleed(
            Context ctx,
            int styleId,
            long timeMillis,
            int cardW,
            int cardH,
            float cardCornerRadius,
            boolean isDark,
            int artSide,
            int edgeBlurPercent,
            boolean removeSkyBg,
            float hourOverride,
            float animPhase,
            int imgOffsetXPct,
            int imgOffsetYPct,
            int imgScalePct
    ) {
        Bitmap result = Bitmap.createBitmap(cardW, cardH, Bitmap.Config.ARGB_8888);
        Canvas outCanvas = new Canvas(result);

        float hourFloat = resolveHour(timeMillis, hourOverride);
        DayCycle.State st = DayCycle.sample(hourFloat);
        DayCycle.CelestialArc arc = DayCycle.sampleArc(hourFloat);
        boolean isDay = st.sunAmount > 0.5f;
        float blurT = Math.max(0f, Math.min(1f, edgeBlurPercent / 100f));
        float oxFrac = imgOffsetXPct / 100f;
        float oyFrac = imgOffsetYPct / 100f;
        float hScale = Math.max(0.50f, Math.min(3.50f, imgScalePct / 100f));

        Bitmap sceneLayer = Bitmap.createBitmap(cardW, cardH, Bitmap.Config.ARGB_8888);
        Canvas lc = new Canvas(sceneLayer);

        if (artSide == SIDE_LEFT || artSide == SIDE_RIGHT) {
            float sceneW = (styleId == ArtStyle.MUMBAI_3D_BLOCK)
                    ? Math.min(cardW * 0.70f, cardH * 1.48f)
                    : Math.min(cardW * 0.64f, cardH * 1.32f);
            float unit = Math.min(sceneW, cardH);
            float sl = (artSide == SIDE_LEFT) ? 0f : (cardW - sceneW);
            float sr = sl + sceneW;
            float hillTopY = cardH * 0.72f;
            float horizonY = hillTopY + cardH * 0.04f; // sun/moon sink physically behind hill crest!

            float arcCx = sl + sceneW * ((artSide == SIDE_LEFT) ? 0.44f : 0.56f);
            float arcRx = sceneW * 0.34f;
            float arcRy = cardH * 0.56f;
            double sunAng = Math.PI * (1.0 - arc.sunProgress);
            float sunX = arcCx + (float) Math.cos(sunAng) * arcRx;
            float sunY = horizonY - (float) Math.sin(sunAng) * arcRy;
            double moonAng = Math.PI * (1.0 - arc.moonProgress);
            float moonX = arcCx + (float) Math.cos(moonAng) * arcRx;
            float moonY = horizonY - (float) Math.sin(moonAng) * arcRy;

            float houseSize = unit * 0.96f * hScale;
            float houseLeft = (sl + sceneW * ((artSide == SIDE_LEFT) ? 0.47f : 0.53f)) - (houseSize * 0.50f) + oxFrac * sceneW;
            float houseTop = cardH - houseSize * 0.94f + oyFrac * cardH;

            if (styleId == ArtStyle.MARINE_DRIVE_TIMELAPSE) {
                drawTimelapseScene(ctx, lc, sl, 0f, sr, cardH, hourFloat, oxFrac, oyFrac, hScale);
            } else if (styleId == ArtStyle.MUMBAI_3D_BLOCK) {
                Mumbai3DBlockRenderer.drawScene(ctx, lc, sl, 0f, sr, cardH, hourFloat, timeMillis,
                        st, false, oxFrac, oyFrac, hScale, animPhase);
            } else {
                drawCompleteStyleScene(ctx, lc, styleId, sl, 0f, sr, cardH, hillTopY, horizonY,
                        unit, sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha,
                        houseLeft, houseTop, houseSize,
                        timeMillis, st, isDark, isDay, !removeSkyBg, animPhase);
            }

            if (!removeSkyBg && edgeBlurPercent > 0 && styleId != ArtStyle.MUMBAI_3D_BLOCK) {
                float fadeSpan = sceneW * (0.22f + 0.30f * blurT);
                float fadeStart = (artSide == SIDE_LEFT) ? (sr - fadeSpan) : (sl + fadeSpan);
                float fadeEnd = (artSide == SIDE_LEFT) ? sr : sl;
                blendEdgeBlurStrip(lc, sceneLayer, cardW, cardH, fadeStart, fadeEnd, false, artSide == SIDE_RIGHT);
                applyDirectionalFadeMask(lc, cardW, cardH, fadeStart, fadeEnd, false);
            }
        } else {
            // Raised default baseline so the house sits cleanly ABOVE the date/time (yellow marker line)
            float sceneH = (styleId == ArtStyle.MUMBAI_3D_BLOCK) ? cardH * 0.66f : cardH * 0.62f;
            float unit = Math.min(cardW, sceneH);
            float stY = (artSide == SIDE_TOP) ? 0f : (cardH - sceneH);
            float sbY = stY + sceneH;
            float hillTopY = stY + sceneH * 0.68f;
            float horizonY = hillTopY + sceneH * 0.06f;

            float arcCx = cardW * 0.50f;
            float arcRx = cardW * 0.36f;
            float arcRy = sceneH * 0.54f;
            double sunAng = Math.PI * (1.0 - arc.sunProgress);
            float sunX = arcCx + (float) Math.cos(sunAng) * arcRx;
            float sunY = horizonY - (float) Math.sin(sunAng) * arcRy;
            double moonAng = Math.PI * (1.0 - arc.moonProgress);
            float moonX = arcCx + (float) Math.cos(moonAng) * arcRx;
            float moonY = horizonY - (float) Math.sin(moonAng) * arcRy;

            float houseSize = unit * 0.90f * hScale;
            float houseLeft = (cardW - houseSize) / 2f + oxFrac * cardW;
            float houseTop = (artSide == SIDE_TOP)
                    ? (sbY - houseSize * 1.02f + oyFrac * cardH)
                    : (sbY - houseSize * 0.92f + oyFrac * cardH);

            if (styleId == ArtStyle.MARINE_DRIVE_TIMELAPSE) {
                drawTimelapseScene(ctx, lc, 0f, stY, cardW, sbY, hourFloat, oxFrac, oyFrac, hScale);
            } else if (styleId == ArtStyle.MUMBAI_3D_BLOCK) {
                Mumbai3DBlockRenderer.drawScene(ctx, lc, 0f, stY, cardW, sbY, hourFloat, timeMillis,
                        st, false, oxFrac, oyFrac, hScale, animPhase);
            } else {
                drawCompleteStyleScene(ctx, lc, styleId, 0f, stY, cardW, sbY, hillTopY, horizonY,
                        unit * 0.92f, sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha,
                        houseLeft, houseTop, houseSize,
                        timeMillis, st, isDark, isDay, !removeSkyBg, animPhase);
            }

            if (!removeSkyBg && edgeBlurPercent > 0 && styleId != ArtStyle.MUMBAI_3D_BLOCK) {
                float fadeSpan = sceneH * (0.20f + 0.24f * blurT);
                float fadeStart = (artSide == SIDE_TOP) ? (sbY - fadeSpan) : (stY + fadeSpan);
                float fadeEnd = (artSide == SIDE_TOP) ? sbY : stY;
                blendEdgeBlurStrip(lc, sceneLayer, cardW, cardH, fadeStart, fadeEnd, true, artSide == SIDE_BOTTOM);
                applyDirectionalFadeMask(lc, cardW, cardH, fadeStart, fadeEnd, true);
            }
        }

        float inset = 1.5f;
        Path cardClip = new Path();
        cardClip.addRoundRect(
                new RectF(inset, inset, cardW - inset, cardH - inset),
                cardCornerRadius, cardCornerRadius, Path.Direction.CW
        );
        outCanvas.save();
        outCanvas.clipPath(cardClip);
        outCanvas.drawBitmap(sceneLayer, 0f, 0f, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
        outCanvas.restore();
        sceneLayer.recycle();
        return result;
    }

    public static Bitmap renderSquare(
            Context ctx,
            int styleId,
            long timeMillis,
            int sizePx,
            boolean isDark,
            boolean removeBg,
            float hourOverride,
            float animPhase
    ) {
        return renderSquare(ctx, styleId, timeMillis, sizePx, isDark, removeBg, hourOverride, animPhase, 0, 0, 100);
    }

    public static Bitmap renderSquare(
            Context ctx,
            int styleId,
            long timeMillis,
            int sizePx,
            boolean isDark,
            boolean removeBg,
            float hourOverride,
            float animPhase,
            int imgOffsetXPct,
            int imgOffsetYPct,
            int imgScalePct
    ) {
        Bitmap result = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);

        float s = sizePx;
        float hourFloat = resolveHour(timeMillis, hourOverride);
        DayCycle.State st = DayCycle.sample(hourFloat);
        DayCycle.CelestialArc arc = DayCycle.sampleArc(hourFloat);
        boolean isDay = st.sunAmount > 0.5f;
        float ox = (imgOffsetXPct / 100f) * s;
        float oy = (imgOffsetYPct / 100f) * s;
        float hScale = Math.max(0.50f, Math.min(3.50f, imgScalePct / 100f));

        float cx = s * 0.50f;
        float hillTopY = s * 0.72f;
        float horizonY = removeBg ? s * 0.68f : hillTopY + s * 0.04f;
        float arcRx = s * 0.36f;
        float arcRy = s * 0.54f;
        double sunAng = Math.PI * (1.0 - arc.sunProgress);
        float sunX = cx + (float) Math.cos(sunAng) * arcRx;
        float sunY = horizonY - (float) Math.sin(sunAng) * arcRy;
        double moonAng = Math.PI * (1.0 - arc.moonProgress);
        float moonX = cx + (float) Math.cos(moonAng) * arcRx;
        float moonY = horizonY - (float) Math.sin(moonAng) * arcRy;

        if (removeBg && styleId != ArtStyle.MARINE_DRIVE_TIMELAPSE) {
            if (styleId == ArtStyle.MUMBAI_3D_BLOCK) {
                Mumbai3DBlockRenderer.drawScene(ctx, canvas, 0f, 0f, s, s, hourFloat, timeMillis,
                        st, false, imgOffsetXPct / 100f, imgOffsetYPct / 100f, hScale, animPhase);
                return result;
            }
            drawStyledCelestial(ctx, canvas, styleId, s, 0f, 0f, s, s,
                    sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha,
                    timeMillis, st, isDark, false, animPhase);
            float hs = s * 0.96f * hScale;
            drawStyledHouse(ctx, canvas, styleId, (s - hs) / 2f + ox, s * 0.04f + oy, hs, st, isDay, animPhase);
            return result;
        }

        float pad = s * 0.03f;
        float cornerR = s * 0.22f;
        RectF frame = new RectF(pad, pad, s - pad, s - pad);
        Path clip = new Path();
        clip.addRoundRect(frame, cornerR, cornerR, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);

        float hs = frame.width() * 0.94f * hScale;
        float hLeft = frame.left + (frame.width() - hs) / 2f + ox;
        float hTop = frame.bottom - hs * 0.94f + oy;

        if (styleId == ArtStyle.MARINE_DRIVE_TIMELAPSE) {
            drawTimelapseScene(ctx, canvas, frame.left, frame.top, frame.right, frame.bottom,
                    hourFloat, imgOffsetXPct / 100f, imgOffsetYPct / 100f, hScale);
        } else if (styleId == ArtStyle.MUMBAI_3D_BLOCK) {
            Mumbai3DBlockRenderer.drawScene(ctx, canvas, frame.left, frame.top, frame.right, frame.bottom,
                    hourFloat, timeMillis, st, true, imgOffsetXPct / 100f, imgOffsetYPct / 100f, hScale, animPhase);
        } else {
            drawCompleteStyleScene(ctx, canvas, styleId,
                    frame.left, frame.top, frame.right, frame.bottom, hillTopY, horizonY,
                    s, sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha,
                    hLeft, hTop, hs,
                    timeMillis, st, isDark, isDay, true, animPhase);
        }

        canvas.restore();

        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(Math.max(1.4f, s / 180f));
        border.setColor(isDark ? 0x33F1EAD8 : 0x2B1B1D24);
        canvas.drawRoundRect(frame, cornerR, cornerR, border);
        return result;
    }

    private static Bitmap loadTimelapseBitmap(Context ctx, int resId) {
        Bitmap cached = timelapseCache.get(resId);
        if (cached != null && !cached.isRecycled()) return cached;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bmp = BitmapFactory.decodeResource(ctx.getResources(), resId, opts);
        if (bmp != null) timelapseCache.put(resId, bmp);
        return bmp;
    }

    private static void drawTimelapseScene(
            Context ctx, Canvas canvas,
            float l, float t, float r, float b,
            float hourFloat, float oxFrac, float oyFrac, float hScale
    ) {
        float hNorm = ((hourFloat % 24f) + 24f) % 24f;
        int seg = 0;
        for (int i = 0; i < TIMELAPSE_HOURS.length - 1; i++) {
            if (hNorm >= TIMELAPSE_HOURS[i] && hNorm <= TIMELAPSE_HOURS[i + 1]) {
                seg = i;
                break;
            }
        }
        float h0 = TIMELAPSE_HOURS[seg];
        float h1 = TIMELAPSE_HOURS[seg + 1];
        float alpha = (h1 > h0) ? Math.max(0f, Math.min(1f, (hNorm - h0) / (h1 - h0))) : 0f;

        Bitmap bmpA = loadTimelapseBitmap(ctx, TIMELAPSE_RES[seg]);
        Bitmap bmpB = loadTimelapseBitmap(ctx, TIMELAPSE_RES[seg + 1]);
        if (bmpA == null) return;

        float dstW = r - l;
        float dstH = b - t;
        float srcW = bmpA.getWidth();
        float srcH = bmpA.getHeight();
        float scale = Math.max(dstW / srcW, dstH / srcH) * Math.max(0.85f, hScale);
        float drawW = srcW * scale;
        float drawH = srcH * scale;
        float dx = l + (dstW - drawW) * 0.5f + oxFrac * dstW * 0.45f;
        float dy = t + (dstH - drawH) * 0.5f + oyFrac * dstH * 0.45f;
        RectF dstRect = new RectF(dx, dy, dx + drawW, dy + drawH);

        canvas.save();
        canvas.clipRect(l, t, r, b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(bmpA, null, dstRect, p);
        if (bmpB != null && bmpB != bmpA && alpha > 0.02f) {
            p.setAlpha(Math.round(alpha * 255f));
            canvas.drawBitmap(bmpB, null, dstRect, p);
        }
        canvas.restore();
    }

    public static Bitmap renderThumbnail(Context ctx, int styleId, long timeMillis, int sizePx, boolean isDark, float hourOverride) {
        if (styleId == ArtStyle.MINIMAL_MOON) {
            return MoonPhaseRenderer.renderMoonBitmap(timeMillis, sizePx, isDark);
        } else if (styleId == ArtStyle.ACTUAL_MOON) {
            return ArtworkSceneRenderer.renderRealMoon(ctx, timeMillis, sizePx, isDark);
        } else if (styleId == ArtStyle.MINIMAL_HOME) {
            return HouseSkyRenderer.renderHouseScene(timeMillis, sizePx, isDark, hourOverride, 0f);
        } else if (styleId == ArtStyle.OIL_PAINT_HOME) {
            return ArtworkSceneRenderer.renderIllustratedHouseScene(ctx, timeMillis, sizePx, isDark, true, false, 0, hourOverride, 0f);
        } else if (styleId == ArtStyle.ANIME_HOME) {
            return ArtworkSceneRenderer.renderIllustratedHouseScene(ctx, timeMillis, sizePx, isDark, false, false, 0, hourOverride, 0f);
        }
        return renderSquare(ctx, styleId, timeMillis, sizePx, isDark, false, hourOverride, 0f);
    }

    private static void drawCompleteStyleScene(
            Context ctx, Canvas canvas, int styleId,
            float l, float t, float r, float b, float hillTopY, float horizonY,
            float unit,
            float sunX, float sunY, float sunElev, float sunAlpha,
            float moonX, float moonY, float moonAlpha,
            float houseLeft, float houseTop, float houseSize,
            long timeMillis, DayCycle.State st, boolean isDark, boolean isDay,
            boolean hasSkyBg, float animPhase
    ) {
        // Layer order ensures REAL rise & set: Sky -> Stars -> Sun & Moon -> Crest Glow -> Clouds -> Hills -> House -> Finish
        int[] pal = resolveStyleSkyPalette(styleId, st, isDay);
        SkyPainter.drawAtmosphereSky(canvas, styleId, l, t, r, b, st,
                pal[0], pal[1], pal[2], sunX, sunY, sunElev, sunAlpha, moonX, moonY, moonAlpha, isDay, animPhase);
        drawStyledCelestial(ctx, canvas, styleId, unit, l, t, r - l, b - t,
                sunX, sunY, sunElev, sunAlpha, moonX, moonY, moonAlpha,
                timeMillis, st, isDark, hasSkyBg, animPhase);
        SkyPainter.drawHorizonCrestGlow(canvas, l, r, horizonY, r - l, sunX, sunElev, sunAlpha);
        SkyPainter.drawPainterlyClouds(canvas, styleId, l, t, r, b, st,
                sunX, sunY, sunElev, sunAlpha, isDay, animPhase);
        drawStyledHills(canvas, styleId, l, hillTopY, r, b, st, isDay);
        drawStyledHouse(ctx, canvas, styleId, houseLeft, houseTop, houseSize, st, isDay, animPhase);
        drawPostFinish(canvas, styleId, l, t, r, b, st, isDay);
    }

    private static int[] resolveStyleSkyPalette(int styleId, DayCycle.State st, boolean isDay) {
        int cTop = st.skyTop, cMid = st.skyMid, cHor = st.skyHorizon;

        switch (styleId) {
            case ArtStyle.ACRYLIC:
                cTop = isDay ? 0xFF008B9C : 0xFF102A3A;
                cMid = isDay ? 0xFF42B6B8 : 0xFF1C4359;
                cHor = isDay ? 0xFFFFB27D : 0xFF474E63;
                break;
            case ArtStyle.WATERCOLOR:
                cTop = blend(cTop, 0xFFE9F2FA, isDay ? 0.35f : 0.12f);
                cMid = blend(cMid, 0xFFFFF1E8, isDay ? 0.32f : 0.10f);
                cHor = blend(cHor, 0xFFFFE5D9, isDay ? 0.35f : 0.08f);
                break;
            case ArtStyle.GOUACHE:
                cTop = isDay ? 0xFF426A8C : 0xFF1B2B3F;
                cMid = isDay ? 0xFF7FA3B5 : 0xFF2E4259;
                cHor = isDay ? 0xFFEAD4A8 : 0xFF465363;
                break;
            case ArtStyle.ACRYLIC_GOUACHE:
                cTop = isDay ? 0xFF1C4ED8 : 0xFF0F1E54;
                cMid = isDay ? 0xFF38BDF8 : 0xFF1D3A73;
                cHor = isDay ? 0xFFFDE68A : 0xFF4A3F6E;
                break;
            case ArtStyle.TEMPERA:
                cTop = isDay ? 0xFF3B6B91 : 0xFF17223B;
                cMid = isDay ? 0xFF9C8F70 : 0xFF303048;
                cHor = isDay ? 0xFFEEC978 : 0xFF5A4236;
                break;
            case ArtStyle.FRESCO:
                cTop = blend(cTop, 0xFFC7B299, 0.42f);
                cMid = blend(cMid, 0xFFD9C5AB, 0.42f);
                cHor = blend(cHor, 0xFFEAD8BC, 0.42f);
                break;
            case ArtStyle.ENCAUSTIC:
                cTop = isDay ? 0xFF8C6239 : 0xFF261C18;
                cMid = isDay ? 0xFFC79B5B : 0xFF402C20;
                cHor = isDay ? 0xFFF2D492 : 0xFF5C4029;
                break;
            case ArtStyle.PASTEL:
                cTop = isDay ? 0xFFB8A9E0 : 0xFF282442;
                cMid = isDay ? 0xFFF2BDD0 : 0xFF463554;
                cHor = isDay ? 0xFFFFE5CC : 0xFF5E475C;
                break;
            case ArtStyle.INK:
                cTop = isDay ? 0xFFBDC2C0 : 0xFF14181E;
                cMid = isDay ? 0xFFDDE0DB : 0xFF262D36;
                cHor = isDay ? 0xFFF5F1E8 : 0xFF464E57;
                break;
            case ArtStyle.CASEIN:
                cTop = isDay ? 0xFF6B7780 : 0xFF1C232A;
                cMid = isDay ? 0xFFA6A095 : 0xFF2F3438;
                cHor = isDay ? 0xFFD8CEB8 : 0xFF494844;
                break;
            case ArtStyle.ENAMEL:
                cTop = isDay ? 0xFF0E7490 : 0xFF0E1D33;
                cMid = isDay ? 0xFF06B6D4 : 0xFF164E63;
                cHor = isDay ? 0xFFFDE047 : 0xFF334155;
                break;
            case ArtStyle.SPRAY_PAINT:
                cTop = isDay ? 0xFF1E293B : 0xFF0C1020;
                cMid = isDay ? 0xFF3B4F6B : 0xFF2A1D42;
                cHor = isDay ? 0xFFF472B6 : 0xFF5E2B57;
                break;
            case ArtStyle.AIRBRUSH:
                cTop = isDay ? 0xFF4B3D8F : 0xFF140F33;
                cMid = isDay ? 0xFFB569BA : 0xFF3B245C;
                cHor = isDay ? 0xFFFFB296 : 0xFF6E355E;
                break;
            case ArtStyle.DIGITAL:
                cTop = isDay ? 0xFF0F3D5E : 0xFF091421;
                cMid = isDay ? 0xFF277B9E : 0xFF132F44;
                cHor = isDay ? 0xFF96E0DB : 0xFF24495C;
                break;
            case ArtStyle.MIXED_MEDIA:
                cTop = isDay ? 0xFF5E7A80 : 0xFF1D2429;
                cMid = isDay ? 0xFFB8AD9C : 0xFF333036;
                cHor = isDay ? 0xFFE6C296 : 0xFF4D423A;
                break;
            case ArtStyle.TRADITIONAL_CEL:
                cTop = isDay ? 0xFF4A8AC2 : 0xFF1A2847;
                cMid = isDay ? 0xFF8CC4E3 : 0xFF2E436E;
                cHor = isDay ? 0xFFF7E2B5 : 0xFF4B5C78;
                break;
            case ArtStyle.VECTOR_2D:
                cTop = isDay ? 0xFF2A9D8F : 0xFF102430;
                cMid = isDay ? 0xFF58B9A6 : 0xFF1B3A4B;
                cHor = isDay ? 0xFFE9C46A : 0xFF2C4D5E;
                break;
            case ArtStyle.CGI_3D:
                cTop = isDay ? 0xFF2F6BD6 : 0xFF0E1B3B;
                cMid = isDay ? 0xFF6DA8F2 : 0xFF1E3666;
                cHor = isDay ? 0xFFD9EEFF : 0xFF35507A;
                break;
            case ArtStyle.CLAYMATION:
                cTop = isDay ? 0xFF5C8FB8 : 0xFF242B3E;
                cMid = isDay ? 0xFFA3BED1 : 0xFF3A3F54;
                cHor = isDay ? 0xFFF2D6B8 : 0xFF524B5C;
                break;
            case ArtStyle.CUT_OUT:
                cTop = isDay ? 0xFF34748A : 0xFF142230;
                cMid = isDay ? 0xFF5B99AD : 0xFF243B50;
                cHor = isDay ? 0xFFE3C998 : 0xFF385063;
                break;
            case ArtStyle.ROTOSCOPING:
                cTop = isDay ? 0xFF6B6570 : 0xFF1D1B22;
                cMid = isDay ? 0xFFA6989C : 0xFF342E38;
                cHor = isDay ? 0xFFE8CEB5 : 0xFF52434A;
                break;
            case ArtStyle.LIVE_ACTION_HYBRID:
                cTop = blend(cTop, 0xFF3A424D, 0.55f);
                cMid = blend(cMid, 0xFF555E6B, 0.50f);
                cHor = blend(cHor, 0xFF7D8085, 0.45f);
                break;
            case ArtStyle.WHITEBOARD:
                cTop = isDay ? 0xFFF8F9FA : 0xFF1E242B;
                cMid = isDay ? 0xFFF3F5F7 : 0xFF222932;
                cHor = isDay ? 0xFFECEFF2 : 0xFF262E38;
                break;
            case ArtStyle.RUBBER_HOSE:
                cTop = isDay ? 0xFFB5A992 : 0xFF1E1C19;
                cMid = isDay ? 0xFFD2C7B0 : 0xFF33302B;
                cHor = isDay ? 0xFFEBE2CE : 0xFF4B453C;
                break;
            case ArtStyle.CHIBI:
                cTop = isDay ? 0xFFFFCFE6 : 0xFF2E2342;
                cMid = isDay ? 0xFFCFEFFF : 0xFF463560;
                cHor = isDay ? 0xFFFFF5CC : 0xFF664873;
                break;
            case ArtStyle.WESTERN_ACTION:
                cTop = isDay ? 0xFF1D4ED8 : 0xFF0F172A;
                cMid = isDay ? 0xFF3B82F6 : 0xFF1E293B;
                cHor = isDay ? 0xFFFB923C : 0xFF4338CA;
                break;
            case ArtStyle.ADULT_SITCOM:
                cTop = isDay ? 0xFF3FA9F5 : 0xFF1A2854;
                cMid = isDay ? 0xFF7ACBF7 : 0xFF2D4073;
                cHor = isDay ? 0xFFC4ECFF : 0xFF4B5A87;
                break;
            case ArtStyle.UPA_MID_CENTURY:
                cTop = isDay ? 0xFF2B6F7A : 0xFF1A222A;
                cMid = isDay ? 0xFF5FA3A0 : 0xFF26404A;
                cHor = isDay ? 0xFFEAB761 : 0xFF7B4A3E;
                break;
            case ArtStyle.PRINT_COMIC:
                cTop = isDay ? 0xFFF2E2BE : 0xFF222536;
                cMid = isDay ? 0xFFF6E8C8 : 0xFF30354A;
                cHor = isDay ? 0xFFFAF1DC : 0xFF47495C;
                break;
            case ArtStyle.ART_NOUVEAU:
                cTop = isDay ? 0xFF3F6E66 : 0xFF19282B;
                cMid = isDay ? 0xFF8AA899 : 0xFF2A4240;
                cHor = isDay ? 0xFFEED8A1 : 0xFF5D5340;
                break;
            case ArtStyle.SOFT_ILLUSTRATION:
                cTop = isDay ? 0xFFBBD7E6 : 0xFF2A324D;
                cMid = isDay ? 0xFFE3D7E8 : 0xFF444263;
                cHor = isDay ? 0xFFF9E5D8 : 0xFF69566B;
                break;
            case ArtStyle.ILLUSTRATION:
                cTop = isDay ? 0xFF6E93AC : 0xFF1C273A;
                cMid = isDay ? 0xFFB9CED7 : 0xFF314059;
                cHor = isDay ? 0xFFF2DFC4 : 0xFF574F5A;
                break;
            case ArtStyle.POP_ART:
                cTop = isDay ? 0xFF00B4E6 : 0xFF1E1450;
                cMid = isDay ? 0xFF4CE0FF : 0xFF4A186E;
                cHor = isDay ? 0xFFFFE53B : 0xFFB01E68;
                break;
            case ArtStyle.SKETCH:
                cTop = isDay ? 0xFFEFECE3 : 0xFF242426;
                cMid = isDay ? 0xFFF5F2EA : 0xFF323236;
                cHor = isDay ? 0xFFFAF8F2 : 0xFF44444A;
                break;
            case ArtStyle.WEBTOON:
                cTop = isDay ? 0xFF4FA8FF : 0xFF121A3B;
                cMid = isDay ? 0xFF9CD4FF : 0xFF25346B;
                cHor = isDay ? 0xFFFFDFEB : 0xFF54437A;
                break;
            case ArtStyle.INSTA_TOON:
                cTop = isDay ? 0xFFFFE8C8 : 0xFF2D2638;
                cMid = isDay ? 0xFFFFF3E0 : 0xFF3E344D;
                cHor = isDay ? 0xFFFFFAF0 : 0xFF5A4863;
                break;
            default:
                break;
        }

        return new int[]{cTop, cMid, cHor};
    }

    private static void drawStyledHills(
            Canvas canvas, int styleId,
            float l, float hillTopY, float r, float b,
            DayCycle.State st, boolean isDay
    ) {
        if (styleId == ArtStyle.WHITEBOARD) {
            Paint sk = new Paint(Paint.ANTI_ALIAS_FLAG);
            sk.setStyle(Paint.Style.STROKE);
            sk.setStrokeWidth(3f);
            sk.setColor(isDay ? 0xAA3A7D56 : 0xAA86EFAC);
            Path hp = new Path();
            hp.moveTo(l, hillTopY + (b - hillTopY) * 0.55f);
            hp.cubicTo(l + (r - l) * 0.35f, hillTopY + 10f, l + (r - l) * 0.65f, hillTopY + 42f, r, hillTopY + 20f);
            canvas.drawPath(hp, sk);
            return;
        }

        float w = r - l, h = b - hillTopY;
        int farCol = st.hillFar, nearCol = st.hillNear;
        if (styleId == ArtStyle.INK) { farCol = isDay ? 0xFFAEB4B2 : 0xFF232930; nearCol = isDay ? 0xFF7D8582 : 0xFF15191F; }
        else if (styleId == ArtStyle.RUBBER_HOSE) { farCol = isDay ? 0xFF8C816D : 0xFF2A2722; nearCol = isDay ? 0xFF6B6252 : 0xFF1C1A17; }
        else if (styleId == ArtStyle.UPA_MID_CENTURY) { farCol = isDay ? 0xFF3E7874 : 0xFF243A40; nearCol = isDay ? 0xFF6C9A5C : 0xFF1D332B; }
        else if (styleId == ArtStyle.CHIBI) { farCol = blend(farCol, 0xFFB8ECCB, isDay ? 0.38f : 0.10f); nearCol = blend(nearCol, 0xFF9EE4A8, isDay ? 0.38f : 0.10f); }
        else if (styleId == ArtStyle.AIRBRUSH) { farCol = isDay ? 0xFF4A2E75 : 0xFF1F163B; nearCol = isDay ? 0xFF2F1D4F : 0xFF140F29; }
        else if (styleId == ArtStyle.SPRAY_PAINT) { farCol = isDay ? 0xFF2D3748 : 0xFF1A1F2B; nearCol = isDay ? 0xFF1E2530 : 0xFF121620; }

        Path far = new Path();
        far.moveTo(l, b); far.lineTo(l, hillTopY + h * 0.25f);
        far.cubicTo(l + w * 0.28f, hillTopY - h * 0.06f, l + w * 0.64f, hillTopY + h * 0.35f, r, hillTopY + h * 0.12f);
        far.lineTo(r, b); far.close();

        Path near = new Path();
        near.moveTo(l, b); near.lineTo(l, hillTopY + h * 0.44f);
        near.cubicTo(l + w * 0.35f, hillTopY + h * 0.20f, l + w * 0.72f, hillTopY + h * 0.54f, r, hillTopY + h * 0.30f);
        near.lineTo(r, b); near.close();

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        if (styleId == ArtStyle.CUT_OUT) {
            p.setColor(0x44000000);
            canvas.save(); canvas.translate(0f, -4f); canvas.drawPath(far, p); canvas.restore();
        }
        p.setColor(farCol); canvas.drawPath(far, p);
        if (styleId == ArtStyle.CUT_OUT) {
            p.setColor(0x44000000);
            canvas.save(); canvas.translate(0f, -4f); canvas.drawPath(near, p); canvas.restore();
        }
        p.setColor(nearCol); canvas.drawPath(near, p);

        if (styleId == ArtStyle.ADULT_SITCOM || styleId == ArtStyle.PRINT_COMIC || styleId == ArtStyle.ROTOSCOPING) {
            Paint ol = new Paint(Paint.ANTI_ALIAS_FLAG);
            ol.setStyle(Paint.Style.STROKE); ol.setStrokeWidth(2.6f); ol.setColor(0xCC1B1D24);
            canvas.drawPath(far, ol); canvas.drawPath(near, ol);
        }
    }

    private static void drawStyledCelestial(
            Context ctx, Canvas canvas, int styleId,
            float unit, float originX, float originY, float spanW, float spanH,
            float sunX, float sunY, float sunElev, float sunAlpha,
            float moonX, float moonY, float moonAlpha,
            long timeMillis, DayCycle.State st,
            boolean isDark, boolean hasSkyBg, float animPhase
    ) {
        if (st.starAlpha > 0.04f) {
            float[][] stars = {
                    {0.18f, 0.22f, 0.015f, 0.0f},
                    {0.39f, 0.12f, 0.012f, 1.7f},
                    {0.68f, 0.16f, 0.016f, 3.1f},
                    {0.80f, 0.30f, 0.011f, 4.4f},
            };
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            for (float[] star : stars) {
                float sx = originX + spanW * star[0];
                float sy = originY + spanH * star[1];
                if (moonAlpha > 0.2f && Math.hypot(sx - moonX, sy - moonY) < unit * 0.14f) continue;
                float tw = 0.5f + 0.5f * (float) Math.sin(animPhase * 1.5f + star[3]);
                int a = Math.round(230f * st.starAlpha * tw);
                if (styleId == ArtStyle.UPA_MID_CENTURY || styleId == ArtStyle.CHIBI) {
                    drawStarburst(canvas, sx, sy, unit * star[2] * 1.8f, 4, (a << 24) | 0xFFF3B8);
                } else {
                    sp.setColor((a << 24) | (styleId == ArtStyle.WHITEBOARD && st.sunAmount > 0.5f ? 0x2C5D8F : 0xFFF7DC));
                    canvas.drawCircle(sx, sy, unit * star[2] * 0.65f, sp);
                }
            }
        }

        // Real continuous atmospheric Sun (rises & sets behind hills)
        if (sunAlpha > 0.02f) {
            SkyPainter.drawAtmosphericSun(canvas, styleId, sunX, sunY, unit,
                    sunElev, sunAlpha, animPhase, hasSkyBg, isDark);
        }

        // Real continuous lunar-phase Moon (rises & sets behind hills, visible during twilight overlap!)
        if (moonAlpha > 0.02f) {
            float r = unit * 0.082f;
            int ma = Math.round(255f * moonAlpha);
            Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            mp.setAlpha(ma);

            if (styleId == ArtStyle.RUBBER_HOSE || styleId == ArtStyle.CHIBI) {
                int sc = canvas.saveLayerAlpha(moonX - r * 1.3f, moonY - r * 1.3f, moonX + r * 1.3f, moonY + r * 1.3f, ma);
                MoonPhaseRenderer.drawMoonOnCanvas(canvas, moonX, moonY, r, MoonPhaseRenderer.getPhase(timeMillis), true, 2f);
                drawSimpleFace(canvas, moonX, moonY, r * 0.85f, styleId == ArtStyle.RUBBER_HOSE);
                canvas.restoreToCount(sc);
            } else if (styleId == ArtStyle.WHITEBOARD) {
                Paint sk = new Paint(Paint.ANTI_ALIAS_FLAG);
                sk.setStyle(Paint.Style.STROKE); sk.setStrokeWidth(3f);
                sk.setColor((ma << 24) | 0xFDE68A);
                canvas.drawCircle(moonX, moonY, r * 0.9f, sk);
            } else {
                // Soft silver moon halo
                int ha = Math.round(68f * moonAlpha);
                Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
                halo.setShader(new RadialGradient(moonX, moonY, r * 2.3f,
                        (ha << 24) | 0xD8E8FF, 0x00000000, Shader.TileMode.CLAMP));
                canvas.drawCircle(moonX, moonY, r * 2.3f, halo);

                int md = Math.round(r * 2.2f);
                Bitmap realMoon = ArtworkSceneRenderer.renderRealMoon(ctx, timeMillis, md, true);
                canvas.drawBitmap(realMoon, moonX - md / 2f, moonY - md / 2f, mp);
                realMoon.recycle();
            }
        }
    }

    private static void drawStyledHouse(
            Context ctx, Canvas canvas, int styleId,
            float left, float top, float size,
            DayCycle.State st, boolean isDay, float animPhase
    ) {
        // 22 genuinely unique architectural houses drawn cleanly for each style!
        if (DistinctHouseDrawer.hasCustomHouse(styleId)) {
            DistinctHouseDrawer.draw(canvas, styleId, left, top, size, st, isDay);
            return;
        }

        // Remaining styles use our 20 distinct REAL generated painted cottage cutouts!
        int resId;
        float yShift = 0f;
        float scale = 1f;
        switch (styleId) {
            case ArtStyle.ACRYLIC:
                resId = R.drawable.house_acrylic_cut; scale = 0.86f; yShift = size * 0.14f; break;
            case ArtStyle.ACRYLIC_GOUACHE:
                resId = R.drawable.house_acrylic_gouache_cut; scale = 0.96f; yShift = size * 0.04f; break;
            case ArtStyle.WATERCOLOR:
                resId = R.drawable.house_watercolor_cut; scale = 0.86f; yShift = size * 0.14f; break;
            case ArtStyle.GOUACHE:
                resId = R.drawable.house_gouache_cut; scale = 0.84f; yShift = size * 0.16f; break;
            case ArtStyle.TEMPERA:
                resId = R.drawable.house_tempera_cut; scale = 0.96f; yShift = size * 0.04f; break;
            case ArtStyle.FRESCO:
                resId = R.drawable.house_fresco_cut; scale = 0.96f; yShift = size * 0.04f; break;
            case ArtStyle.ENCAUSTIC:
                resId = R.drawable.house_encaustic_cut; scale = 0.94f; yShift = size * 0.06f; break;
            case ArtStyle.PASTEL:
                resId = R.drawable.house_pastel_cut; scale = 0.94f; yShift = size * 0.06f; break;
            case ArtStyle.INK:
                resId = R.drawable.house_ink_cut; scale = 0.96f; yShift = size * 0.04f; break;
            case ArtStyle.CASEIN:
                resId = R.drawable.house_casein_cut; scale = 0.94f; yShift = size * 0.06f; break;
            case ArtStyle.ENAMEL:
                resId = R.drawable.house_enamel_cut; scale = 0.94f; yShift = size * 0.06f; break;
            case ArtStyle.SPRAY_PAINT:
                resId = R.drawable.house_spray_paint_cut; scale = 0.96f; yShift = size * 0.04f; break;
            case ArtStyle.AIRBRUSH:
                resId = R.drawable.house_airbrush_cut; scale = 0.96f; yShift = size * 0.04f; break;
            case ArtStyle.DIGITAL:
                resId = R.drawable.house_digital_cut; scale = 0.96f; yShift = size * 0.04f; break;
            case ArtStyle.MIXED_MEDIA:
                resId = R.drawable.house_mixed_media_cut; scale = 0.96f; yShift = size * 0.04f; break;
            case ArtStyle.ART_NOUVEAU:
                resId = R.drawable.house_art_nouveau_cut; scale = 0.96f; yShift = size * 0.04f; break;
            case ArtStyle.SOFT_ILLUSTRATION:
                resId = R.drawable.house_soft_illustration_cut; scale = 0.96f; yShift = size * 0.04f; break;
            case ArtStyle.ILLUSTRATION:
                resId = R.drawable.house_illustration_cut; scale = 0.96f; yShift = size * 0.04f; break;
            default:
                resId = R.drawable.house_anime_day_cut; break;
        }

        Bitmap house = decodeHouseCached(ctx, resId);
        if (house == null) return;

        float sat = st.houseSat;
        float rm = st.houseR, gm = st.houseG, bm = st.houseB;
        if (styleId == ArtStyle.LIVE_ACTION_HYBRID) { sat *= 1.35f; }

        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(sat);
        cm.postConcat(new ColorMatrix(new float[]{
                rm, 0f, 0f, 0f, 0f,
                0f, gm, 0f, 0f, 0f,
                0f, 0f, bm, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
        }));

        float ds = size * scale;
        float dx = left + (size - ds) / 2f;
        float dy = top + yShift;
        Paint hp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        hp.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(house, new Rect(0, 0, house.getWidth(), house.getHeight()),
                new RectF(dx, dy, dx + ds, dy + ds), hp);

        // Warm night window glows
        if (st.windowGlow > 0.06f) {
            float[][] wins;
            if (resId == R.drawable.house_acrylic_cut) {
                wins = new float[][]{{0.35f, 0.59f, 0.018f, 0.022f}, {0.34f, 0.73f, 0.020f, 0.024f}, {0.52f, 0.72f, 0.020f, 0.024f}, {0.68f, 0.72f, 0.018f, 0.024f}};
            } else if (resId == R.drawable.house_acrylic_gouache_cut) {
                wins = new float[][]{
                        {0.190f, 0.820f, 0.017f, 0.030f}, {0.232f, 0.820f, 0.018f, 0.030f}, {0.273f, 0.820f, 0.016f, 0.030f},
                        {0.533f, 0.735f, 0.031f, 0.015f}, {0.603f, 0.735f, 0.031f, 0.015f}, {0.673f, 0.735f, 0.030f, 0.015f},
                        {0.533f, 0.830f, 0.031f, 0.032f}, {0.603f, 0.830f, 0.031f, 0.032f}, {0.673f, 0.830f, 0.030f, 0.032f},
                        {0.800f, 0.825f, 0.018f, 0.027f}, {0.843f, 0.826f, 0.018f, 0.026f}
                };
            } else if (resId == R.drawable.house_watercolor_cut) {
                wins = new float[][]{{0.33f, 0.57f, 0.015f, 0.020f}, {0.33f, 0.74f, 0.020f, 0.026f}, {0.48f, 0.74f, 0.020f, 0.026f}, {0.67f, 0.74f, 0.018f, 0.024f}};
            } else if (resId == R.drawable.house_gouache_cut) {
                wins = new float[][]{{0.33f, 0.56f, 0.018f, 0.024f}, {0.33f, 0.72f, 0.024f, 0.032f}, {0.50f, 0.72f, 0.026f, 0.034f}, {0.68f, 0.71f, 0.022f, 0.030f}};
            } else if (resId == R.drawable.house_oil_day_cut) {
                wins = new float[][]{{0.335f, 0.678f, 0.011f, 0.016f}, {0.478f, 0.788f, 0.020f, 0.026f}, {0.648f, 0.782f, 0.017f, 0.024f}};
            } else if (resId == R.drawable.house_anime_day_cut) {
                wins = new float[][]{{0.692f, 0.696f, 0.011f, 0.016f}, {0.495f, 0.793f, 0.008f, 0.009f}, {0.562f, 0.798f, 0.022f, 0.022f}, {0.730f, 0.804f, 0.019f, 0.022f}};
            } else {
                wins = new float[][]{{0.36f, 0.78f, 0.018f, 0.024f}, {0.64f, 0.78f, 0.018f, 0.024f}};
            }
            Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
            float flicker = 0.94f + 0.06f * (float) Math.sin(animPhase * 2.0f);
            float lvl = Math.min(1f, st.windowGlow * flicker);
            for (float[] w : wins) {
                float wx = dx + w[0] * ds;
                float wy = dy + w[1] * ds;
                float hw = w[2] * ds;
                float hh = w[3] * ds;
                float gr = Math.max(hw, hh) * 2.8f;
                gp.setShader(new RadialGradient(wx, wy, gr, (Math.round(115f * lvl) << 24) | 0xFFBC5C, 0x00FFBC5C, Shader.TileMode.CLAMP));
                canvas.drawCircle(wx, wy, gr, gp);
                gp.setShader(null);
                gp.setColor((Math.round(230f * lvl) << 24) | 0xFFE296);
                canvas.drawRoundRect(new RectF(wx - hw, wy - hh, wx + hw, wy + hh), hw * 0.25f, hw * 0.25f, gp);
            }
        }
    }

    private static Bitmap decodeHouseCached(Context ctx, int resId) {
        Bitmap cached = houseCache.get(resId);
        if (cached != null && !cached.isRecycled()) return cached;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        Bitmap decoded = BitmapFactory.decodeResource(ctx.getResources(), resId, o);
        if (decoded != null) houseCache.put(resId, decoded);
        return decoded;
    }

    private static void drawPostFinish(Canvas canvas, int styleId, float l, float t, float r, float b, DayCycle.State st, boolean isDay) {
        float w = r - l, h = b - t;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Random rnd = new Random(styleId * 313L + 7L);

        switch (styleId) {
            case ArtStyle.PRINT_COMIC:
                p.setColor(isDay ? 0x261B1D24 : 0x26FFFFFF);
                float gap = Math.max(12f, w / 26f);
                for (float y = t + gap; y < t + h * 0.68f; y += gap) {
                    float off = (((int) (y / gap)) % 2 == 0) ? 0f : gap * 0.5f;
                    for (float x = l + off; x < r; x += gap) canvas.drawCircle(x, y, gap * 0.16f, p);
                }
                break;
            case ArtStyle.FRESCO:
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.3f); p.setColor(0x363A2F26);
                for (int i = 0; i < 5; i++) {
                    float cx = l + rnd.nextFloat() * w, cy = t + rnd.nextFloat() * h * 0.7f;
                    canvas.drawLine(cx, cy, cx + (rnd.nextFloat() - 0.5f) * w * 0.18f, cy + rnd.nextFloat() * h * 0.22f, p);
                }
                break;
            case ArtStyle.ENAMEL:
                p.setShader(new LinearGradient(l, t, r, b,
                        new int[]{0x38FFFFFF, 0x00FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.36f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(l, t, r, b, p);
                break;
            case ArtStyle.RUBBER_HOSE:
                p.setColor(0x28FFFFFF);
                for (int i = 0; i < 3; i++) { float sx = l + rnd.nextFloat() * w; canvas.drawLine(sx, t, sx + 1f, b, p); }
                p.setShader(new RadialGradient((l + r) / 2f, (t + b) / 2f, Math.max(w, h) * 0.65f,
                        0x00000000, 0x5A000000, Shader.TileMode.CLAMP));
                canvas.drawRect(l, t, r, b, p);
                break;
            case ArtStyle.TEMPERA:
                p.setShader(new LinearGradient(l, t, r, b, 0x26FFD980, 0x00FFD980, Shader.TileMode.CLAMP));
                canvas.drawRect(l, t, r, b, p);
                break;
            case ArtStyle.ART_NOUVEAU:
                // Subtle gilded Art Nouveau arch framing accent at top corners
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1.8f, w / 160f));
                p.setColor(isDay ? 0x66C9A34E : 0x55E2BD6B);
                canvas.drawArc(new RectF(l + w * 0.04f, t + h * 0.04f, l + w * 0.36f, t + h * 0.36f), 180f, 90f, false, p);
                canvas.drawArc(new RectF(r - w * 0.36f, t + h * 0.04f, r - w * 0.04f, t + h * 0.36f), 270f, 90f, false, p);
                break;
            case ArtStyle.SOFT_ILLUSTRATION:
                // Soft dreamy pastel bokeh circles
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 6; i++) {
                    p.setColor(i % 2 == 0 ? 0x22FFFFFF : 0x1EFFD6E4);
                    canvas.drawCircle(l + rnd.nextFloat() * w, t + rnd.nextFloat() * h * 0.65f, w * (0.03f + rnd.nextFloat() * 0.05f), p);
                }
                break;
            case ArtStyle.POP_ART:
                // Bold comic pop halftone dots in upper sky
                p.setStyle(Paint.Style.FILL);
                p.setColor(isDay ? 0x33FF007F : 0x3300E5FF);
                float pg = Math.max(14f, w / 20f);
                for (float y = t + pg * 0.6f; y < t + h * 0.45f; y += pg) {
                    float off = (((int) (y / pg)) % 2 == 0) ? 0f : pg * 0.5f;
                    for (float x = l + off; x < r; x += pg) canvas.drawCircle(x, y, pg * 0.20f, p);
                }
                break;
            case ArtStyle.SKETCH:
                // Paper grain + faint diagonal graphite hatch strokes
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.0f);
                p.setColor(isDay ? 0x182B2B2E : 0x18FFFFFF);
                for (int i = 0; i < 16; i++) {
                    float sx = l + rnd.nextFloat() * w, sy = t + rnd.nextFloat() * h * 0.72f;
                    canvas.drawLine(sx, sy, sx + w * 0.06f, sy - h * 0.05f, p);
                }
                break;
            case ArtStyle.WEBTOON:
                // Clean diagonal digital light flare
                p.setShader(new LinearGradient(l, t, l + w * 0.7f, t + h * 0.65f,
                        new int[]{isDay ? 0x26FFFFFF : 0x2279B8FF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
                canvas.drawRect(l, t, r, b, p);
                break;
            case ArtStyle.INSTA_TOON:
                // Cute tiny 4-point sparkles in sky
                p.setStyle(Paint.Style.FILL);
                p.setColor(isDay ? 0x88FFF6D6 : 0x99FFE7A3);
                for (int i = 0; i < 4; i++) {
                    drawStarburst(canvas, l + w * (0.14f + i * 0.23f), t + h * (0.14f + (i % 2) * 0.14f), w * 0.022f, 4, p.getColor());
                }
                break;
            default:
                break;
        }
    }

    private static void drawSimpleFace(Canvas canvas, float cx, float cy, float r, boolean pieEyes) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF1B1D24);
        canvas.drawCircle(cx - r * 0.28f, cy - r * 0.10f, r * (pieEyes ? 0.14f : 0.10f), p);
        canvas.drawCircle(cx + r * 0.28f, cy - r * 0.10f, r * (pieEyes ? 0.14f : 0.10f), p);
        if (!pieEyes) {
            p.setColor(0x66FF8CA8);
            canvas.drawCircle(cx - r * 0.44f, cy + r * 0.08f, r * 0.12f, p);
            canvas.drawCircle(cx + r * 0.44f, cy + r * 0.08f, r * 0.12f, p);
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.6f, r * 0.10f)); p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFF1B1D24);
        canvas.drawArc(new RectF(cx - r * 0.25f, cy - r * 0.02f, cx + r * 0.25f, cy + r * 0.32f), 15f, 150f, false, p);
    }

    private static void drawStarburst(Canvas canvas, float cx, float cy, float r, int points, int color) {
        Path p = new Path();
        for (int i = 0; i < points * 2; i++) {
            double a = (i * Math.PI) / points - Math.PI / 2.0;
            float rad = (i % 2 == 0) ? r : r * 0.42f;
            float x = cx + (float) Math.cos(a) * rad, y = cy + (float) Math.sin(a) * rad;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG); fill.setStyle(Paint.Style.FILL); fill.setColor(color);
        canvas.drawPath(p, fill);
    }

    private static void drawCloud(Canvas canvas, float x, float y, float w, int color, boolean outline, int outlineCol) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.FILL); p.setColor(color);
        canvas.drawCircle(x - w * 0.28f, y, w * 0.24f, p);
        canvas.drawCircle(x, y - w * 0.14f, w * 0.30f, p);
        canvas.drawCircle(x + w * 0.30f, y, w * 0.22f, p);
        canvas.drawRect(x - w * 0.28f, y, x + w * 0.30f, y + w * 0.20f, p);
        if (outline) {
            Paint ol = new Paint(Paint.ANTI_ALIAS_FLAG); ol.setStyle(Paint.Style.STROKE); ol.setStrokeWidth(2.2f); ol.setColor(outlineCol);
            canvas.drawCircle(x - w * 0.28f, y, w * 0.24f, ol);
            canvas.drawCircle(x, y - w * 0.14f, w * 0.30f, ol);
            canvas.drawCircle(x + w * 0.30f, y, w * 0.22f, ol);
        }
    }

    private static void blendEdgeBlurStrip(
            Canvas targetCanvas, Bitmap source,
            int w, int h, float fadeStart, float fadeEnd, boolean vertical, boolean reverse
    ) {
        int smallW = Math.max(16, w / 8), smallH = Math.max(16, h / 8);
        Bitmap small = Bitmap.createScaledBitmap(source, smallW, smallH, true);
        Bitmap blurred = Bitmap.createScaledBitmap(small, w, h, true);
        small.recycle();
        Canvas bc = new Canvas(blurred);
        Paint alphaMask = new Paint(Paint.ANTI_ALIAS_FLAG);
        alphaMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        if (vertical) {
            float y0 = reverse ? (fadeStart + h * 0.06f) : (fadeStart - h * 0.06f);
            alphaMask.setShader(new LinearGradient(0f, y0, 0f, fadeEnd,
                    new int[]{0x00FFFFFF, 0xCCFFFFFF, 0xFFFFFFFF}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        } else {
            float x0 = reverse ? (fadeStart + w * 0.06f) : (fadeStart - w * 0.06f);
            alphaMask.setShader(new LinearGradient(x0, 0f, fadeEnd, 0f,
                    new int[]{0x00FFFFFF, 0xCCFFFFFF, 0xFFFFFFFF}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        }
        bc.drawRect(0f, 0f, w, h, alphaMask);
        targetCanvas.drawBitmap(blurred, 0f, 0f, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
        blurred.recycle();
    }

    private static void applyDirectionalFadeMask(
            Canvas lc, int cardW, int cardH, float fadeStart, float fadeEnd, boolean vertical
    ) {
        Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        if (vertical) {
            mask.setShader(new LinearGradient(0f, fadeStart, 0f, fadeEnd,
                    new int[]{0xFFFFFFFF, 0xB8FFFFFF, 0x3DFFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.52f, 0.80f, 1f}, Shader.TileMode.CLAMP));
        } else {
            mask.setShader(new LinearGradient(fadeStart, 0f, fadeEnd, 0f,
                    new int[]{0xFFFFFFFF, 0xB8FFFFFF, 0x3DFFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.52f, 0.80f, 1f}, Shader.TileMode.CLAMP));
        }
        lc.drawRect(0f, 0f, cardW, cardH, mask);
    }

    private static int blend(int c0, int c1, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return Color.rgb(
                Math.round(Color.red(c0) * (1f - t) + Color.red(c1) * t),
                Math.round(Color.green(c0) * (1f - t) + Color.green(c1) * t),
                Math.round(Color.blue(c0) * (1f - t) + Color.blue(c1) * t)
        );
    }

    private static float resolveHour(long timeMillis, float hourOverride) {
        if (hourOverride >= 0f) return ((hourOverride % 24f) + 24f) % 24f;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timeMillis);
        return cal.get(Calendar.HOUR_OF_DAY) + (cal.get(Calendar.MINUTE) / 60f);
    }

    private static float computeArcProgress(float hourFloat, boolean isDay) {
        if (isDay) return Math.max(0.04f, Math.min(0.96f, (hourFloat - 5.5f) / 13.1f));
        float nightHours = (hourFloat >= 18.6f) ? (hourFloat - 18.6f) : (hourFloat + 5.4f);
        return Math.max(0.04f, Math.min(0.96f, nightHours / 10.9f));
    }
}
