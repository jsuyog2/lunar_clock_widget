package com.moontime.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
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

/**
 * Renders the rich artwork variations with 100% pixel-identical houses across all
 * 6 Primary Parts of the Day (Morning, Noon, Afternoon, Evening, Night, Midnight):
 * - Actual photorealistic Moon (spherical Lambertian lunar-cycle terminator & earthshine)
 * - Oil Paint Home (single canonical cottage + Van Gogh impasto brushstroke sky)
 * - Anime Home (single canonical cottage + Ghibli/Shinkai atmospheric sky)
 */
public final class ArtworkSceneRenderer {
    private static Bitmap cachedMoonTex;
    private static Bitmap cachedOilHouse;
    private static Bitmap cachedAnimeHouse;
    private static Bitmap cachedOilSkyStrokes;

    // Exact normalized window coordinates measured from house_oil_day_cut.webp
    // {centerX, centerY, halfW, halfH, brightnessScale}
    private static final float[][] OIL_WINDOWS = {
            {0.335f, 0.678f, 0.011f, 0.016f, 0.85f}, // gable attic window
            {0.478f, 0.788f, 0.020f, 0.026f, 1.00f}, // left main shuttered window
            {0.648f, 0.782f, 0.017f, 0.024f, 0.95f}, // right main shuttered window
            {0.338f, 0.803f, 0.011f, 0.016f, 0.80f}, // side shed front window
            {0.236f, 0.812f, 0.010f, 0.013f, 0.70f}, // side shed small window
    };

    // Exact normalized window & lantern coordinates measured from house_anime_day_cut.webp
    private static final float[][] ANIME_WINDOWS = {
            {0.692f, 0.696f, 0.011f, 0.016f, 0.85f}, // upper gable window
            {0.495f, 0.793f, 0.008f, 0.009f, 1.15f}, // porch lantern
            {0.562f, 0.798f, 0.022f, 0.022f, 1.00f}, // center front window
            {0.730f, 0.804f, 0.019f, 0.022f, 0.90f}, // right bay window
            {0.354f, 0.812f, 0.017f, 0.019f, 0.80f}, // left porch window
    };

    private ArtworkSceneRenderer() {}

    private static Bitmap loadRes(Context ctx, int resId) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inScaled = false;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        return BitmapFactory.decodeResource(ctx.getResources(), resId, opts);
    }

    private static Bitmap getMoonTexture(Context ctx) {
        if (cachedMoonTex == null || cachedMoonTex.isRecycled()) {
            cachedMoonTex = loadRes(ctx, R.drawable.moon_surface);
        }
        return cachedMoonTex;
    }

    private static Bitmap getCanonicalHouse(Context ctx, boolean isOil) {
        if (isOil) {
            if (cachedOilHouse == null || cachedOilHouse.isRecycled()) {
                cachedOilHouse = loadRes(ctx, R.drawable.house_oil_day_cut);
            }
            return cachedOilHouse;
        }
        if (cachedAnimeHouse == null || cachedAnimeHouse.isRecycled()) {
            cachedAnimeHouse = loadRes(ctx, R.drawable.house_anime_day_cut);
        }
        return cachedAnimeHouse;
    }

    private static Bitmap getOilSkyStrokes(Context ctx) {
        if (cachedOilSkyStrokes == null || cachedOilSkyStrokes.isRecycled()) {
            cachedOilSkyStrokes = loadRes(ctx, R.drawable.oil_sky_strokes);
        }
        return cachedOilSkyStrokes;
    }

    /**
     * Renders the real photographic moon texture with spherical terminator shading
     * calculated from the 29.53-day lunar cycle (northern hemisphere).
     */
    public static Bitmap renderRealMoon(Context ctx, long timeMillis, int sizePx, boolean isDark) {
        Bitmap result = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);

        double phase = MoonPhaseRenderer.getPhase(timeMillis);
        double illum = (1.0 - Math.cos(2.0 * Math.PI * phase)) / 2.0;

        float cx = sizePx / 2f;
        float cy = sizePx / 2f;
        float radius = sizePx * 0.455f;

        if (illum > 0.08) {
            float glowR = sizePx * 0.498f;
            int glowAlpha = Math.round((isDark ? 44f : 26f) * (float) Math.pow(illum, 0.8));
            int glowRgb = isDark ? 0xF1EAD8 : 0x5C6378;
            Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setShader(new RadialGradient(
                    cx, cy, glowR,
                    (glowAlpha << 24) | glowRgb,
                    0x00000000,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(cx, cy, glowR, glow);
        }

        Bitmap tex = getMoonTexture(ctx);
        if (tex == null) {
            return MoonPhaseRenderer.renderMoonBitmap(timeMillis, sizePx, isDark);
        }

        int d = Math.round(radius * 2f);
        Bitmap scaled = Bitmap.createScaledBitmap(tex, d, d, true);

        int[] pixels = new int[d * d];
        scaled.getPixels(pixels, 0, d, 0, 0, d, d);
        if (scaled != tex) scaled.recycle();

        double theta = 2.0 * Math.PI * phase;
        double lx = Math.sin(theta);
        double lz = -Math.cos(theta);

        double earthshine = isDark ? 0.14 : 0.22;
        double half = d / 2.0;

        for (int y = 0; y < d; y++) {
            double ny = (y + 0.5 - half) / half;
            double ny2 = ny * ny;
            int rowOff = y * d;
            for (int x = 0; x < d; x++) {
                int argb = pixels[rowOff + x];
                int a = (argb >>> 24) & 0xFF;
                if (a == 0) continue;

                double nx = (x + 0.5 - half) / half;
                double r2 = nx * nx + ny2;
                if (r2 > 1.0) {
                    pixels[rowOff + x] = 0;
                    continue;
                }
                double nz = Math.sqrt(1.0 - r2);
                double dot = nx * lx + nz * lz;

                double t = smoothstep(-0.08, 0.28, dot);
                double litFactor = earthshine + (1.0 - earthshine) * t;

                double r = ((argb >>> 16) & 0xFF);
                double g = ((argb >>> 8) & 0xFF);
                double b = (argb & 0xFF);

                double warmMix = 0.08 * t;
                double coolMix = 0.22 * (1.0 - t);

                int nr = clampByte(r * litFactor + warmMix * 241.0 + coolMix * 36.0 * earthshine);
                int ng = clampByte(g * litFactor + warmMix * 234.0 + coolMix * 44.0 * earthshine);
                int nb = clampByte(b * litFactor + warmMix * 212.0 + coolMix * 68.0 * earthshine);

                pixels[rowOff + x] = (a << 24) | (nr << 16) | (ng << 8) | nb;
            }
        }

        Bitmap shaded = Bitmap.createBitmap(d, d, Bitmap.Config.ARGB_8888);
        shaded.setPixels(pixels, 0, d, 0, 0, d, d);

        canvas.drawBitmap(shaded, cx - d / 2f, cy - d / 2f, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
        shaded.recycle();

        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(1.2f, sizePx / 220f));
        rim.setColor(isDark ? 0x26F1EAD8 : 0x331B1D24);
        canvas.drawCircle(cx, cy, radius, rim);

        return result;
    }

    /**
     * Renders a FULL-BLEED Oil Paint or Anime scene at the EXACT widget pixel aspect ratio:
     * - Wide (compact = false): full height flush LEFT, blurs/fades ONLY on RIGHT.
     * - Compact (compact = true): full width flush TOP, blurs/fades ONLY at BOTTOM.
     * Keeps the moon 100% round and the cottage 100% unsqueezed & pixel-identical across
     * Morning, Noon, Afternoon, Evening, Night, and Midnight.
     */
    public static Bitmap renderFullBleedScene(
            Context ctx,
            long timeMillis,
            int cardW,
            int cardH,
            float cardCornerRadius,
            boolean isDark,
            boolean isOilPaint,
            int artSide,
            int edgeBlurPercent,
            float hourOverride,
            float animPhase
    ) {
        return renderFullBleedScene(ctx, timeMillis, cardW, cardH, cardCornerRadius,
                isDark, isOilPaint, artSide, edgeBlurPercent, hourOverride, animPhase, 0, 0, 100);
    }

    public static Bitmap renderFullBleedScene(
            Context ctx,
            long timeMillis,
            int cardW,
            int cardH,
            float cardCornerRadius,
            boolean isDark,
            boolean isOilPaint,
            int artSide,
            int edgeBlurPercent,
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
        float blurT = Math.max(0.08f, Math.min(1f, edgeBlurPercent / 100f));
        float oxFrac = imgOffsetXPct / 100f;
        float oyFrac = imgOffsetYPct / 100f;
        float hScale = Math.max(0.50f, Math.min(3.50f, imgScalePct / 100f));
        int styleRef = isOilPaint ? ArtStyle.OIL_PAINT_HOME : ArtStyle.ANIME_HOME;

        Bitmap sceneLayer = Bitmap.createBitmap(cardW, cardH, Bitmap.Config.ARGB_8888);
        Canvas lc = new Canvas(sceneLayer);
        Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        if (artSide == ArtStyleRenderer.SIDE_LEFT || artSide == ArtStyleRenderer.SIDE_RIGHT) {
            float sceneW = Math.min(cardW * 0.64f, cardH * 1.32f);
            float unit = Math.min(sceneW, cardH);
            float sl = (artSide == ArtStyleRenderer.SIDE_LEFT) ? 0f : (cardW - sceneW);
            float sr = sl + sceneW;
            float hillTopY = cardH * 0.72f;
            float horizonY = hillTopY + cardH * 0.04f;

            float arcCx = sl + sceneW * ((artSide == ArtStyleRenderer.SIDE_LEFT) ? 0.44f : 0.56f);
            float arcRx = sceneW * 0.34f;
            float arcRy = cardH * 0.56f;
            double sunAng = Math.PI * (1.0 - arc.sunProgress);
            float sunX = arcCx + (float) Math.cos(sunAng) * arcRx;
            float sunY = horizonY - (float) Math.sin(sunAng) * arcRy;
            double moonAng = Math.PI * (1.0 - arc.moonProgress);
            float moonX = arcCx + (float) Math.cos(moonAng) * arcRx;
            float moonY = horizonY - (float) Math.sin(moonAng) * arcRy;

            drawSkyBackdrop(ctx, lc, sl, 0f, sr, cardH, st, isOilPaint, sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha, animPhase);
            drawCelestialBodiesAndStars(ctx, lc, unit, sceneW, cardH,
                    sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha,
                    timeMillis, st, isDark, isOilPaint, animPhase, true);
            SkyPainter.drawHorizonCrestGlow(lc, sl, sr, horizonY, sceneW, sunX, arc.sunElev, arc.sunAlpha);
            if (!isOilPaint) {
                SkyPainter.drawPainterlyClouds(lc, styleRef, sl, 0f, sr, cardH, st, sunX, sunY, arc.sunElev, arc.sunAlpha, isDay, animPhase);
            }
            drawHills(lc, sl, hillTopY, sr, cardH, st);

            float houseSize = unit * 0.96f * hScale;
            float houseLeft = (sl + sceneW * ((artSide == ArtStyleRenderer.SIDE_LEFT) ? 0.47f : 0.53f)) - (houseSize * 0.50f) + oxFrac * sceneW;
            float houseTop = cardH - houseSize * 0.96f + oyFrac * cardH;
            drawGradedHouseWithWindows(ctx, lc, houseLeft, houseTop, houseSize, isOilPaint, st, animPhase);

            float fadeSpan = sceneW * (0.22f + 0.30f * blurT);
            float fadeStart = (artSide == ArtStyleRenderer.SIDE_LEFT) ? (sr - fadeSpan) : (sl + fadeSpan);
            float fadeEnd = (artSide == ArtStyleRenderer.SIDE_LEFT) ? sr : sl;
            blendEdgeBlurStrip(lc, sceneLayer, cardW, cardH, fadeStart, fadeEnd, false, artSide == ArtStyleRenderer.SIDE_RIGHT);
            applyDirectionalFadeMask(lc, cardW, cardH, fadeStart, fadeEnd, false);
        } else {
            // Raised default baseline so the house sits cleanly ABOVE the date/time (yellow marker line)
            float sceneH = cardH * 0.62f;
            float unit = Math.min(cardW, sceneH);
            float stY = (artSide == ArtStyleRenderer.SIDE_TOP) ? 0f : (cardH - sceneH);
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

            drawSkyBackdrop(ctx, lc, 0f, stY, cardW, sbY, st, isOilPaint, sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha, animPhase);
            drawCelestialBodiesAndStars(ctx, lc, unit * 0.92f, cardW, sceneH,
                    sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha,
                    timeMillis, st, isDark, isOilPaint, animPhase, true);
            SkyPainter.drawHorizonCrestGlow(lc, 0f, cardW, horizonY, cardW, sunX, arc.sunElev, arc.sunAlpha);
            if (!isOilPaint) {
                SkyPainter.drawPainterlyClouds(lc, styleRef, 0f, stY, cardW, sbY, st, sunX, sunY, arc.sunElev, arc.sunAlpha, isDay, animPhase);
            }
            drawHills(lc, 0f, hillTopY, cardW, sbY, st);

            float houseSize = unit * 0.92f * hScale;
            float houseLeft = (cardW - houseSize) / 2f + oxFrac * cardW;
            float houseTop = (artSide == ArtStyleRenderer.SIDE_TOP)
                    ? (sbY - houseSize * 1.02f + oyFrac * cardH)
                    : (sbY - houseSize * 0.92f + oyFrac * cardH);
            drawGradedHouseWithWindows(ctx, lc, houseLeft, houseTop, houseSize, isOilPaint, st, animPhase);

            float fadeSpan = sceneH * (0.20f + 0.24f * blurT);
            float fadeStart = (artSide == ArtStyleRenderer.SIDE_TOP) ? (sbY - fadeSpan) : (stY + fadeSpan);
            float fadeEnd = (artSide == ArtStyleRenderer.SIDE_TOP) ? sbY : stY;
            blendEdgeBlurStrip(lc, sceneLayer, cardW, cardH, fadeStart, fadeEnd, true, artSide == ArtStyleRenderer.SIDE_BOTTOM);
            applyDirectionalFadeMask(lc, cardW, cardH, fadeStart, fadeEnd, true);
        }

        float inset = 1.5f;
        Path cardClip = new Path();
        cardClip.addRoundRect(
                new RectF(inset, inset, cardW - inset, cardH - inset),
                cardCornerRadius,
                cardCornerRadius,
                Path.Direction.CW
        );
        outCanvas.save();
        outCanvas.clipPath(cardClip);
        outCanvas.drawBitmap(sceneLayer, 0f, 0f, bmpPaint);
        outCanvas.restore();

        sceneLayer.recycle();
        return result;
    }

    /**
     * Square slot renderer used when "Remove Sky Background" (cutout mode) is ON
     * OR when Soft Edge Blur == 0% (crisp rounded frame mode).
     */
    public static Bitmap renderIllustratedHouseScene(
            Context ctx,
            long timeMillis,
            int sizePx,
            boolean isDark,
            boolean isOilPaint,
            boolean removeBg,
            int edgeBlurPercent,
            float hourOverride,
            float animPhase
    ) {
        return renderIllustratedHouseScene(ctx, timeMillis, sizePx, isDark, isOilPaint,
                removeBg, edgeBlurPercent, hourOverride, animPhase, 0, 0, 100);
    }

    public static Bitmap renderIllustratedHouseScene(
            Context ctx,
            long timeMillis,
            int sizePx,
            boolean isDark,
            boolean isOilPaint,
            boolean removeBg,
            int edgeBlurPercent,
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
        int styleRef = isOilPaint ? ArtStyle.OIL_PAINT_HOME : ArtStyle.ANIME_HOME;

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

        if (removeBg) {
            drawCelestialBodiesAndStars(ctx, canvas, s, s, s,
                    sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha,
                    timeMillis, st, isDark, isOilPaint, animPhase, false);

            // Soft ambient floor light beneath cottage matching time of day
            if (st.windowGlow > 0.1f) {
                Paint warm = new Paint(Paint.ANTI_ALIAS_FLAG);
                int a = Math.round(42f * st.windowGlow);
                warm.setShader(new RadialGradient(
                        cx, s * 0.80f, s * 0.34f,
                        (a << 24) | 0xF4C970, 0x00000000, Shader.TileMode.CLAMP
                ));
                canvas.drawCircle(cx, s * 0.80f, s * 0.34f, warm);
            }
            float houseSize = s * 1.00f * hScale;
            float left = (s - houseSize) / 2f + ox;
            float top = s * 0.04f + oy;
            drawGradedHouseWithWindows(ctx, canvas, left, top, houseSize, isOilPaint, st, animPhase);
            return result;
        }

        // Crisp framed mode (used only when Soft Edge Blur == 0%)
        float pad = s * 0.03f;
        float cornerR = s * 0.22f;
        RectF frame = new RectF(pad, pad, s - pad, s - pad);

        Path clip = new Path();
        clip.addRoundRect(frame, cornerR, cornerR, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);

        drawSkyBackdrop(ctx, canvas, frame.left, frame.top, frame.right, frame.bottom, st, isOilPaint,
                sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha, animPhase);
        drawCelestialBodiesAndStars(ctx, canvas, s, frame.width(), frame.height(),
                sunX, sunY, arc.sunElev, arc.sunAlpha, moonX, moonY, arc.moonAlpha,
                timeMillis, st, isDark, isOilPaint, animPhase, true);
        SkyPainter.drawHorizonCrestGlow(canvas, frame.left, frame.right, horizonY, frame.width(), sunX, arc.sunElev, arc.sunAlpha);
        if (!isOilPaint) {
            SkyPainter.drawPainterlyClouds(canvas, styleRef, frame.left, frame.top, frame.right, frame.bottom, st,
                    sunX, sunY, arc.sunElev, arc.sunAlpha, isDay, animPhase);
        }
        drawHills(canvas, frame.left, hillTopY, frame.right, frame.bottom, st);

        float houseSize = frame.width() * 0.96f * hScale;
        float left = frame.left + (frame.width() - houseSize) / 2f + ox;
        float top = frame.bottom - houseSize * 0.96f + oy;
        drawGradedHouseWithWindows(ctx, canvas, left, top, houseSize, isOilPaint, st, animPhase);

        canvas.restore();

        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(Math.max(1.4f, s / 180f));
        border.setColor(isDark ? 0x33F1EAD8 : 0x2B1B1D24);
        canvas.drawRoundRect(frame, cornerR, cornerR, border);

        return result;
    }

    private static void drawSkyBackdrop(
            Context ctx,
            Canvas canvas,
            float left,
            float top,
            float right,
            float bottom,
            DayCycle.State st,
            boolean isOilPaint,
            float sunX, float sunY, float sunElev, float sunAlpha,
            float moonX, float moonY, float moonAlpha,
            float animPhase
    ) {
        int styleRef = isOilPaint ? ArtStyle.OIL_PAINT_HOME : ArtStyle.ANIME_HOME;
        SkyPainter.drawAtmosphereSky(canvas, styleRef, left, top, right, bottom, st,
                st.skyTop, st.skyMid, st.skyHorizon,
                sunX, sunY, sunElev, sunAlpha, moonX, moonY, moonAlpha,
                st.sunAmount > 0.5f, animPhase);

        if (isOilPaint) {
            // Overlay genuine swirling Van Gogh impasto brushstrokes tinted to the current time of day
            Bitmap strokes = getOilSkyStrokes(ctx);
            if (strokes != null) {
                Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                strokePaint.setAlpha(st.sunAmount > 0.5f ? 115 : 138);
                strokePaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.OVERLAY));
                int side = Math.min(strokes.getWidth(), strokes.getHeight());
                canvas.drawBitmap(strokes, new Rect(0, 0, side, side), new RectF(left, top, right, bottom), strokePaint);
            }
        }
    }

    private static void drawHills(Canvas canvas, float left, float hillTopY, float right, float bottom, DayCycle.State st) {
        float w = right - left;
        float h = bottom - hillTopY;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);

        // Far hill ridge
        Path far = new Path();
        far.moveTo(left, bottom);
        far.lineTo(left, hillTopY + h * 0.25f);
        far.cubicTo(
                left + w * 0.28f, hillTopY - h * 0.06f,
                left + w * 0.64f, hillTopY + h * 0.35f,
                right, hillTopY + h * 0.12f
        );
        far.lineTo(right, bottom);
        far.close();
        p.setColor(st.hillFar);
        canvas.drawPath(far, p);

        // Near soft meadow hill behind house
        Path near = new Path();
        near.moveTo(left, bottom);
        near.lineTo(left, hillTopY + h * 0.44f);
        near.cubicTo(
                left + w * 0.35f, hillTopY + h * 0.20f,
                left + w * 0.72f, hillTopY + h * 0.54f,
                right, hillTopY + h * 0.30f
        );
        near.lineTo(right, bottom);
        near.close();
        p.setColor(st.hillNear);
        canvas.drawPath(near, p);
    }

    /**
     * Draws the EXACT canonical cottage with smooth time-of-day color grading
     * and softly glowing warm amber windows during Evening, Night, and Midnight.
     */
    private static void drawGradedHouseWithWindows(
            Context ctx,
            Canvas canvas,
            float left,
            float top,
            float size,
            boolean isOilPaint,
            DayCycle.State st,
            float animPhase
    ) {
        Bitmap house = getCanonicalHouse(ctx, isOilPaint);
        if (house == null) return;

        // Apply natural saturation + RGB lighting grade for Morning/Noon/Afternoon/Evening/Night/Midnight
        ColorMatrix sat = new ColorMatrix();
        sat.setSaturation(st.houseSat);

        ColorMatrix tint = new ColorMatrix(new float[]{
                st.houseR, 0f, 0f, 0f, 0f,
                0f, st.houseG, 0f, 0f, 0f,
                0f, 0f, st.houseB, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
        });
        sat.postConcat(tint);

        Paint housePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        housePaint.setColorFilter(new ColorMatrixColorFilter(sat));
        canvas.drawBitmap(
                house,
                new Rect(0, 0, house.getWidth(), house.getHeight()),
                new RectF(left, top, left + size, top + size),
                housePaint
        );

        // Warm glowing amber window lights & spill halo in Evening / Night / Midnight
        if (st.windowGlow > 0.04f) {
            float[][] wins = isOilPaint ? OIL_WINDOWS : ANIME_WINDOWS;
            float flicker = 0.94f + 0.06f * (float) Math.sin(animPhase * 2.1f);
            float gLevel = Math.min(1f, st.windowGlow * flicker);

            Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

            for (float[] w : wins) {
                float wx = left + w[0] * size;
                float wy = top + w[1] * size;
                float hw = w[2] * size;
                float hh = w[3] * size;
                float strength = Math.min(1f, gLevel * w[4]);

                // Soft warm glow spilling outward onto the cottage walls
                float gr = Math.max(hw, hh) * 3.1f;
                int ha = Math.round(115f * strength);
                haloPaint.setShader(new RadialGradient(
                        wx, wy, gr,
                        (ha << 24) | 0xFFBC5C,
                        0x00FFBC5C,
                        Shader.TileMode.CLAMP
                ));
                canvas.drawCircle(wx, wy, gr, haloPaint);

                // Warm lit window glass pane
                int ca = Math.round(235f * strength);
                corePaint.setColor((ca << 24) | 0xFFE296);
                RectF r = new RectF(wx - hw, wy - hh, wx + hw, wy + hh);
                canvas.drawRoundRect(r, hw * 0.25f, hw * 0.25f, corePaint);

                // Bright candle-warm center highlight
                int ba = Math.round(170f * strength);
                corePaint.setColor((ba << 24) | 0xFFF7D1);
                canvas.drawCircle(wx, wy, Math.min(hw, hh) * 0.58f, corePaint);
            }
        }
    }

    private static void drawCelestialBodiesAndStars(
            Context ctx,
            Canvas canvas,
            float unit,
            float spanW,
            float spanH,
            float sunX, float sunY, float sunElev, float sunAlpha,
            float moonX, float moonY, float moonAlpha,
            long timeMillis,
            DayCycle.State st,
            boolean isDark,
            boolean isOilPaint,
            float animPhase,
            boolean hasSkyBg
    ) {
        // Twinkling stars in Evening / Night / Midnight
        if (st.starAlpha > 0.04f) {
            if (isOilPaint) {
                float[][] stars = {
                        {0.18f, 0.22f, 0.011f, 0.0f},
                        {0.40f, 0.12f, 0.009f, 1.4f},
                        {0.68f, 0.18f, 0.010f, 2.7f},
                        {0.80f, 0.31f, 0.008f, 4.1f},
                        {0.28f, 0.35f, 0.007f, 5.2f}
                };
                Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
                for (float[] star : stars) {
                    float sx = spanW * star[0];
                    float sy = spanH * star[1];
                    if (moonAlpha > 0.2f && Math.hypot(sx - moonX, sy - moonY) < unit * 0.14f) continue;
                    float tw = 0.55f + 0.45f * (float) Math.sin(animPhase * 1.4f + star[3]);
                    int a = Math.round(230f * st.starAlpha * tw);
                    int starCol = (!hasSkyBg && !isDark) ? 0x454B5C : 0xFFE8A3;
                    sp.setColor((a << 24) | starCol);
                    canvas.drawCircle(sx, sy, unit * star[2], sp);
                    int ha = Math.round(76f * st.starAlpha * tw);
                    sp.setColor((ha << 24) | 0xFFD97A);
                    canvas.drawCircle(sx, sy, unit * star[2] * 2.3f, sp);
                }
            } else {
                float[][] stars = {
                        {0.18f, 0.22f, 0.022f, 0.0f},
                        {0.39f, 0.12f, 0.018f, 1.7f},
                        {0.68f, 0.16f, 0.024f, 3.1f},
                        {0.80f, 0.30f, 0.015f, 4.4f},
                        {0.29f, 0.34f, 0.014f, 5.0f}
                };
                int sparkleRgb = (!hasSkyBg && !isDark) ? 0x454B5C : 0xFFFFFF;
                for (float[] star : stars) {
                    float sx = spanW * star[0];
                    float sy = spanH * star[1];
                    if (moonAlpha > 0.2f && Math.hypot(sx - moonX, sy - moonY) < unit * 0.14f) continue;
                    float tw = 0.5f + 0.5f * (float) Math.sin(animPhase * 1.7f + star[3]);
                    drawSparkle(canvas, sx, sy, unit * star[2] * (0.7f + 0.3f * tw),
                            Math.round(235f * st.starAlpha * tw), sparkleRgb);
                }
            }
        }

        // Dynamic Sun rising & setting smoothly behind the hills
        if (sunAlpha > 0.02f) {
            int styleRef = isOilPaint ? ArtStyle.OIL_PAINT_HOME : ArtStyle.ANIME_HOME;
            SkyPainter.drawAtmosphericSun(canvas, styleRef, sunX, sunY, unit,
                    sunElev, sunAlpha, animPhase, hasSkyBg, isDark);

            if (isOilPaint) {
                float sunR = unit * 0.072f;
                Paint swirl = new Paint(Paint.ANTI_ALIAS_FLAG);
                swirl.setStyle(Paint.Style.STROKE);
                swirl.setStrokeCap(Paint.Cap.ROUND);
                swirl.setStrokeWidth(Math.max(2.0f, unit / 115f));
                swirl.setColor((Math.round(170f * sunAlpha) << 24) | 0xFFE484);
                swirl.setPathEffect(new DashPathEffect(new float[]{unit * 0.036f, unit * 0.024f}, animPhase * 8f));
                canvas.drawCircle(sunX, sunY, sunR * 1.48f, swirl);
            }
        }

        // Real-phase Moon rising & setting smoothly behind the hills (with dusk/dawn overlap!)
        if (moonAlpha > 0.02f) {
            float moonR = unit * 0.082f;
            double lunarPhase = MoonPhaseRenderer.getPhase(timeMillis);
            double illum = (1.0 - Math.cos(2.0 * Math.PI * lunarPhase)) / 2.0;

            if (illum > 0.08) {
                Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
                int hRgb = isOilPaint ? 0xFFE6A3 : 0xDAE9FF;
                int hAlpha = Math.round((isOilPaint ? 82f : 76f) * (float) illum * moonAlpha);
                halo.setShader(new RadialGradient(
                        moonX, moonY, moonR * 2.5f,
                        (hAlpha << 24) | hRgb, 0x00000000, Shader.TileMode.CLAMP
                ));
                canvas.drawCircle(moonX, moonY, moonR * 2.5f, halo);

                if (isOilPaint) {
                    Paint swirl = new Paint(Paint.ANTI_ALIAS_FLAG);
                    swirl.setStyle(Paint.Style.STROKE);
                    swirl.setStrokeCap(Paint.Cap.ROUND);
                    swirl.setStrokeWidth(Math.max(1.8f, unit / 135f));
                    swirl.setColor((Math.round(102f * moonAlpha) << 24) | 0xF5E3A8);
                    swirl.setPathEffect(new DashPathEffect(new float[]{unit * 0.032f, unit * 0.022f}, animPhase * 5f));
                    canvas.drawCircle(moonX, moonY, moonR * 1.48f, swirl);
                }
            }

            int md = Math.round(moonR * 2.2f);
            Bitmap realMoon = renderRealMoon(ctx, timeMillis, md, true);
            Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            mp.setAlpha(Math.round(255f * moonAlpha));
            canvas.drawBitmap(realMoon, moonX - md / 2f, moonY - md / 2f, mp);
            realMoon.recycle();
        }
    }

    private static void drawCloud(Canvas canvas, float x, float y, float w, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        canvas.drawCircle(x - w * 0.28f, y, w * 0.24f, p);
        canvas.drawCircle(x, y - w * 0.14f, w * 0.30f, p);
        canvas.drawCircle(x + w * 0.30f, y, w * 0.22f, p);
        canvas.drawRect(x - w * 0.28f, y, x + w * 0.30f, y + w * 0.20f, p);
    }

    private static void blendEdgeBlurStrip(
            Canvas targetCanvas,
            Bitmap source,
            int w,
            int h,
            float fadeStart,
            float fadeEnd,
            boolean vertical,
            boolean reverse
    ) {
        int smallW = Math.max(16, w / 8);
        int smallH = Math.max(16, h / 8);
        Bitmap small = Bitmap.createScaledBitmap(source, smallW, smallH, true);
        Bitmap blurred = Bitmap.createScaledBitmap(small, w, h, true);
        small.recycle();

        Canvas bc = new Canvas(blurred);
        Paint alphaMask = new Paint(Paint.ANTI_ALIAS_FLAG);
        alphaMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        if (vertical) {
            float y0 = reverse ? (fadeStart + h * 0.06f) : (fadeStart - h * 0.06f);
            alphaMask.setShader(new LinearGradient(
                    0f, y0, 0f, fadeEnd,
                    new int[]{0x00FFFFFF, 0xCCFFFFFF, 0xFFFFFFFF},
                    new float[]{0f, 0.45f, 1f},
                    Shader.TileMode.CLAMP
            ));
        } else {
            float x0 = reverse ? (fadeStart + w * 0.06f) : (fadeStart - w * 0.06f);
            alphaMask.setShader(new LinearGradient(
                    x0, 0f, fadeEnd, 0f,
                    new int[]{0x00FFFFFF, 0xCCFFFFFF, 0xFFFFFFFF},
                    new float[]{0f, 0.45f, 1f},
                    Shader.TileMode.CLAMP
            ));
        }
        bc.drawRect(0f, 0f, w, h, alphaMask);

        targetCanvas.drawBitmap(blurred, 0f, 0f, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
        blurred.recycle();
    }

    private static void applyDirectionalFadeMask(
            Canvas lc,
            int cardW,
            int cardH,
            float fadeStart,
            float fadeEnd,
            boolean vertical
    ) {
        Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        float span = Math.max(1f, fadeEnd - fadeStart);
        if (vertical) {
            mask.setShader(new LinearGradient(
                    0f, fadeStart, 0f, fadeEnd,
                    new int[]{0xFFFFFFFF, 0xB8FFFFFF, 0x3DFFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.52f, 0.80f, 1f},
                    Shader.TileMode.CLAMP
            ));
        } else {
            mask.setShader(new LinearGradient(
                    fadeStart, 0f, fadeEnd, 0f,
                    new int[]{0xFFFFFFFF, 0xB8FFFFFF, 0x3DFFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.52f, 0.80f, 1f},
                    Shader.TileMode.CLAMP
            ));
        }
        if (span > 0f) {
            lc.drawRect(0f, 0f, cardW, cardH, mask);
        }
    }

    private static float resolveHour(long timeMillis, float hourOverride) {
        if (hourOverride >= 0f) {
            return ((hourOverride % 24f) + 24f) % 24f;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timeMillis);
        return cal.get(Calendar.HOUR_OF_DAY) + (cal.get(Calendar.MINUTE) / 60f);
    }

    private static float computeArcProgress(float hourFloat, boolean isDay) {
        if (isDay) {
            return Math.max(0.04f, Math.min(0.96f, (hourFloat - 5.5f) / 13.1f));
        }
        float nightHours = (hourFloat >= 18.6f) ? (hourFloat - 18.6f) : (hourFloat + 5.4f);
        return Math.max(0.04f, Math.min(0.96f, nightHours / 10.9f));
    }

    private static void drawSparkle(Canvas canvas, float cx, float cy, float r, int alpha, int rgb) {
        Path p = new Path();
        float inner = r * 0.22f;
        p.moveTo(cx, cy - r);
        p.lineTo(cx + inner, cy - inner);
        p.lineTo(cx + r, cy);
        p.lineTo(cx + inner, cy + inner);
        p.lineTo(cx, cy + r);
        p.lineTo(cx - inner, cy + inner);
        p.lineTo(cx - r, cy);
        p.lineTo(cx - inner, cy - inner);
        p.close();

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor((alpha << 24) | (rgb & 0x00FFFFFF));
        canvas.drawPath(p, paint);
    }

    private static double smoothstep(double edge0, double edge1, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - edge0) / (edge1 - edge0)));
        return t * t * (3.0 - 2.0 * t);
    }

    private static int clampByte(double v) {
        if (v <= 0.0) return 0;
        if (v >= 255.0) return 255;
        return (int) Math.round(v);
    }
}
