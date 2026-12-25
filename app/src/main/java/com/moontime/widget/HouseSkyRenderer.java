package com.moontime.widget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Calendar;

/**
 * Renders the minimal cottage beneath a celestial arc powered by DayCycle
 * across all 6 Primary Parts of the Day (Morning, Noon, Afternoon, Evening,
 * Night, Midnight), keeping the house identical at every hour.
 */
public final class HouseSkyRenderer {
    private HouseSkyRenderer() {}

    public static Bitmap renderHouseScene(long timeMillis, int sizePx, boolean isDark) {
        return renderHouseScene(timeMillis, sizePx, isDark, -1f, 0f);
    }

    public static Bitmap renderHouseScene(
            long timeMillis,
            int sizePx,
            boolean isDark,
            float hourOverride,
            float animPhase
    ) {
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        float s = sizePx;
        float cx = s * 0.50f;

        float hourFloat;
        if (hourOverride >= 0f) {
            hourFloat = ((hourOverride % 24f) + 24f) % 24f;
        } else {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(timeMillis);
            hourFloat = cal.get(Calendar.HOUR_OF_DAY) + (cal.get(Calendar.MINUTE) / 60f);
        }

        DayCycle.State st = DayCycle.sample(hourFloat);
        DayCycle.CelestialArc arc = DayCycle.sampleArc(hourFloat);
        boolean isDay = st.sunAmount > 0.5f;

        float horizonY = s * 0.72f;
        float arcRx = s * 0.39f;
        float arcRy = s * 0.54f;

        double sunAng = Math.PI * (1.0 - arc.sunProgress);
        float sunX = cx + (float) Math.cos(sunAng) * arcRx;
        float sunY = horizonY - (float) Math.sin(sunAng) * arcRy;
        double moonAng = Math.PI * (1.0 - arc.moonProgress);
        float moonX = cx + (float) Math.cos(moonAng) * arcRx;
        float moonY = horizonY - (float) Math.sin(moonAng) * arcRy;

        // 1) Subtle atmospheric halo matching exact part of day
        Paint skyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int skyAlpha = isDark ? 0x36 : 0x28;
        float fx = (arc.sunAlpha >= arc.moonAlpha) ? sunX : moonX;
        float fy = Math.min(horizonY, (arc.sunAlpha >= arc.moonAlpha) ? sunY : moonY);
        skyPaint.setShader(new RadialGradient(
                fx, fy, s * 0.42f,
                (skyAlpha << 24) | (st.skyHorizon & 0x00FFFFFF),
                0x00000000,
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(fx, fy, s * 0.42f, skyPaint);

        // 2) Painterly clouds during day/evening, stars during evening/night/midnight
        if (st.cloudAlpha > 0.30f) {
            SkyPainter.drawPainterlyClouds(canvas, ArtStyle.MINIMAL_HOME, 0f, 0f, s, horizonY * 0.95f,
                    st, sunX, sunY, arc.sunElev, arc.sunAlpha, st.sunAmount > 0.5f, animPhase);
        }
        if (st.starAlpha > 0.05f) {
            float[][] stars = {
                    {0.20f, 0.28f, 0.0085f, 0.0f},
                    {0.34f, 0.14f, 0.0065f, 1.3f},
                    {0.68f, 0.16f, 0.0075f, 2.5f},
                    {0.81f, 0.30f, 0.0060f, 3.8f},
                    {0.50f, 0.29f, 0.0055f, 4.9f}
            };
            Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            starPaint.setStyle(Paint.Style.FILL);
            int starBase = isDark ? 0xFFF1EAD8 : 0xFF454B5C;
            for (float[] star : stars) {
                float sx = s * star[0];
                float sy = s * star[1];
                if (arc.moonAlpha > 0.2f && Math.hypot(sx - moonX, sy - moonY) < s * 0.13f) continue;
                float tw = 0.55f + 0.45f * (float) Math.sin(animPhase * 1.4f + star[3]);
                int alpha = Math.round(255f * 0.75f * st.starAlpha * tw);
                starPaint.setColor((alpha << 24) | (starBase & 0x00FFFFFF));
                canvas.drawCircle(sx, sy, s * star[2], starPaint);
            }
        }

        // 3) Sun & current-phase Moon rising and setting smoothly behind the horizon/house
        if (arc.sunAlpha > 0.02f) {
            SkyPainter.drawAtmosphericSun(canvas, ArtStyle.MINIMAL_HOME, sunX, sunY, s,
                    arc.sunElev, arc.sunAlpha, animPhase, true, isDark);
        }
        if (arc.moonAlpha > 0.02f) {
            float moonRadius = s * 0.078f;
            double lunarPhase = MoonPhaseRenderer.getPhase(timeMillis);
            double illum = (1.0 - Math.cos(2.0 * Math.PI * lunarPhase)) / 2.0;

            if (illum > 0.15) {
                float glowRadius = moonRadius * 2.25f;
                int haloAlpha = Math.round(48f * (float) illum * arc.moonAlpha);
                int haloRgb = isDark ? 0xF1EAD8 : 0x454B5C;
                Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                glowPaint.setShader(new RadialGradient(
                        moonX, moonY, glowRadius,
                        (haloAlpha << 24) | haloRgb, 0x00000000, Shader.TileMode.CLAMP
                ));
                canvas.drawCircle(moonX, moonY, glowRadius, glowPaint);
            }

            int sc = canvas.saveLayerAlpha(moonX - moonRadius * 1.2f, moonY - moonRadius * 1.2f,
                    moonX + moonRadius * 1.2f, moonY + moonRadius * 1.2f, Math.round(255f * arc.moonAlpha));
            MoonPhaseRenderer.drawMoonOnCanvas(
                    canvas, moonX, moonY, moonRadius, lunarPhase, isDark, Math.max(1.2f, s / 220f)
            );
            canvas.restoreToCount(sc);
        }

        // 4) Exact SAME house smoothly tinted from Morning -> Noon -> Afternoon -> Evening -> Night -> Midnight
        float groundY = s * 0.855f;
        float houseHalfW = s * 0.215f;
        float wallTopY = s * 0.655f;
        float roofPeakY = s * 0.495f;
        float eaveOverhang = s * 0.050f;
        float strokeW = Math.max(1.6f, s / 165f);

        int houseWall = tintColor(0xFFF5ECDA, st.houseR, st.houseG, st.houseB);
        int houseWallShade = tintColor(0xFFE9DCC2, st.houseR, st.houseG, st.houseB);
        int houseRoof = tintColor(0xFFC85B43, st.houseR, st.houseG, st.houseB);
        int houseRoofHi = tintColor(0xFFDF795F, st.houseR, st.houseG, st.houseB);
        int chimneyCol = tintColor(0xFFB04A34, st.houseR, st.houseG, st.houseB);
        int houseStroke = isDay ? 0x807A5B44 : 0x48F1EAD8;
        int doorColor = tintColor(0xFF3E8070, st.houseR, st.houseG, st.houseB);
        int doorKnob = isDay ? 0xFFF0C967 : 0x77F1EAD8;
        int dayWin = tintColor(0xFF82C8EA, st.houseR, st.houseG, st.houseB);
        int winColor = blendColor(dayWin, 0xFFF4C970, st.windowGlow);
        int winFrame = isDay ? 0xFFFFFBF2 : 0xFF2B3042;
        int bushLight = tintColor(0xFF68A959, st.houseR, st.houseG, st.houseB);
        int bushDark = tintColor(0xFF4C8642, st.houseR, st.houseG, st.houseB);
        int grassLine = tintColor(0xFF5D9A4E, st.houseR, st.houseG, st.houseB);

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setStyle(Paint.Style.FILL);
        Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeWidth(strokeW);
        outline.setStrokeJoin(Paint.Join.ROUND);
        outline.setStrokeCap(Paint.Cap.ROUND);
        outline.setColor(houseStroke);

        drawBush(canvas, cx - houseHalfW - s * 0.040f, groundY, s * 0.056f, bushDark, bushLight);
        drawBush(canvas, cx + houseHalfW + s * 0.042f, groundY, s * 0.048f, bushDark, bushLight);

        RectF chimney = new RectF(cx + s * 0.088f, s * 0.518f, cx + s * 0.145f, s * 0.625f);
        fill.setColor(chimneyCol);
        canvas.drawRoundRect(chimney, s * 0.008f, s * 0.008f, fill);
        canvas.drawRoundRect(chimney, s * 0.008f, s * 0.008f, outline);

        RectF walls = new RectF(cx - houseHalfW, wallTopY, cx + houseHalfW, groundY);
        fill.setColor(houseWall);
        canvas.drawRect(walls, fill);
        fill.setColor(houseWallShade);
        canvas.drawRect(cx - houseHalfW, wallTopY, cx + houseHalfW, wallTopY + s * 0.022f, fill);
        canvas.drawRect(walls, outline);

        Path roofPath = new Path();
        roofPath.moveTo(cx - houseHalfW - eaveOverhang, wallTopY + s * 0.012f);
        roofPath.lineTo(cx, roofPeakY);
        roofPath.lineTo(cx + houseHalfW + eaveOverhang, wallTopY + s * 0.012f);
        roofPath.close();
        fill.setColor(houseRoof);
        canvas.drawPath(roofPath, fill);

        Path leftSlope = new Path();
        leftSlope.moveTo(cx - houseHalfW - eaveOverhang, wallTopY + s * 0.012f);
        leftSlope.lineTo(cx, roofPeakY);
        leftSlope.lineTo(cx, wallTopY + s * 0.012f);
        leftSlope.close();
        fill.setColor(houseRoofHi);
        canvas.drawPath(leftSlope, fill);
        canvas.drawPath(roofPath, outline);

        float doorW = s * 0.072f;
        float doorH = s * 0.112f;
        float dLeft = cx - doorW / 2f;
        float dRight = cx + doorW / 2f;
        float dTop = groundY - doorH;
        Path doorPath = new Path();
        doorPath.moveTo(dLeft, groundY);
        doorPath.lineTo(dLeft, dTop + doorW / 2f);
        doorPath.arcTo(new RectF(dLeft, dTop, dRight, dTop + doorW), 180f, 180f, false);
        doorPath.lineTo(dRight, groundY);
        doorPath.close();
        fill.setColor(doorColor);
        canvas.drawPath(doorPath, fill);
        fill.setColor(doorKnob);
        canvas.drawCircle(dRight - s * 0.016f, groundY - s * 0.044f, s * 0.007f, fill);

        float winW = s * 0.070f;
        float winH = s * 0.070f;
        float winTop = wallTopY + s * 0.056f;
        RectF leftWin = new RectF(cx - houseHalfW + s * 0.042f, winTop, cx - houseHalfW + s * 0.042f + winW, winTop + winH);
        RectF rightWin = new RectF(cx + houseHalfW - s * 0.042f - winW, winTop, cx + houseHalfW - s * 0.042f, winTop + winH);

        if (st.windowGlow > 0.08f) {
            Paint winGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
            float gR = winW * 1.25f;
            int ga = Math.round(92f * st.windowGlow);
            winGlow.setShader(new RadialGradient(
                    leftWin.centerX(), leftWin.centerY(), gR,
                    (ga << 24) | 0xF4C970, 0x00F4C970, Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(leftWin.centerX(), leftWin.centerY(), gR, winGlow);
            winGlow.setShader(new RadialGradient(
                    rightWin.centerX(), rightWin.centerY(), gR,
                    (ga << 24) | 0xF4C970, 0x00F4C970, Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(rightWin.centerX(), rightWin.centerY(), gR, winGlow);
        }

        float winR = s * 0.010f;
        fill.setColor(winColor);
        canvas.drawRoundRect(leftWin, winR, winR, fill);
        canvas.drawRoundRect(rightWin, winR, winR, fill);

        Paint mullion = new Paint(Paint.ANTI_ALIAS_FLAG);
        mullion.setStyle(Paint.Style.STROKE);
        mullion.setStrokeWidth(Math.max(1.2f, s / 220f));
        mullion.setColor(winFrame);
        canvas.drawRoundRect(leftWin, winR, winR, mullion);
        canvas.drawRoundRect(rightWin, winR, winR, mullion);
        canvas.drawLine(leftWin.centerX(), leftWin.top, leftWin.centerX(), leftWin.bottom, mullion);
        canvas.drawLine(leftWin.left, leftWin.centerY(), leftWin.right, leftWin.centerY(), mullion);
        canvas.drawLine(rightWin.centerX(), rightWin.top, rightWin.centerX(), rightWin.bottom, mullion);
        canvas.drawLine(rightWin.left, rightWin.centerY(), rightWin.right, rightWin.centerY(), mullion);

        Paint groundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        groundPaint.setStyle(Paint.Style.STROKE);
        groundPaint.setStrokeCap(Paint.Cap.ROUND);
        groundPaint.setStrokeWidth(Math.max(3.0f, s / 80f));
        groundPaint.setColor(grassLine);
        canvas.drawLine(cx - s * 0.35f, groundY, cx + s * 0.35f, groundY, groundPaint);

        return bitmap;
    }

    private static int tintColor(int base, float rMul, float gMul, float bMul) {
        int r = Math.min(255, Math.max(0, Math.round(((base >>> 16) & 0xFF) * rMul)));
        int g = Math.min(255, Math.max(0, Math.round(((base >>> 8) & 0xFF) * gMul)));
        int b = Math.min(255, Math.max(0, Math.round((base & 0xFF) * bMul)));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int blendColor(int c0, int c1, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((c0 >>> 16) & 0xFF) * (1f - t) + ((c1 >>> 16) & 0xFF) * t);
        int g = Math.round(((c0 >>> 8) & 0xFF) * (1f - t) + ((c1 >>> 8) & 0xFF) * t);
        int b = Math.round((c0 & 0xFF) * (1f - t) + (c1 & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static void drawCloud(Canvas canvas, float x, float y, float w, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        canvas.drawCircle(x - w * 0.28f, y, w * 0.24f, p);
        canvas.drawCircle(x, y - w * 0.12f, w * 0.30f, p);
        canvas.drawCircle(x + w * 0.30f, y, w * 0.22f, p);
        canvas.drawRect(x - w * 0.28f, y, x + w * 0.30f, y + w * 0.22f, p);
    }

    private static void drawBush(Canvas canvas, float x, float groundY, float r, int darkCol, int lightCol) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(darkCol);
        canvas.drawCircle(x, groundY - r * 0.55f, r * 0.72f, p);
        p.setColor(lightCol);
        canvas.drawCircle(x - r * 0.18f, groundY - r * 0.72f, r * 0.52f, p);
        p.setColor(darkCol);
        canvas.drawRect(x - r * 0.72f, groundY - r * 0.42f, x + r * 0.72f, groundY, p);
    }
}
