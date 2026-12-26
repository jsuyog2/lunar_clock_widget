package com.moontime.widget;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.io.InputStream;
import java.util.HashMap;

/**
 * Renders the animated "Mumbai 3D City Block" style (Gateway of India & Taj Mahal Palace)
 * using the 15 time-of-day separated transparent layers, 30 real-time lunar day moons,
 * and continuous live motion for boats, cars, water, trees, and people.
 */
public final class Mumbai3DBlockRenderer {
    private static final HashMap<String, Bitmap> assetCache = new HashMap<>();

    // Local hours mapped to the 15 separated keyframes (01_sunrise_start .. 15_moonset_predawn)
    private static final float[] FRAME_HOURS = {
            0.00f,  // 13_midnight
            2.20f,  // 14_late_night
            4.50f,  // 15_moonset_predawn
            5.80f,  // 01_sunrise_start
            6.50f,  // 02_sunrise_glow
            7.40f,  // 03_early_morning
            8.80f,  // 04_morning
            10.50f, // 05_late_morning
            12.50f, // 06_midday
            15.00f, // 07_afternoon
            16.90f, // 08_golden_hour
            17.90f, // 09_sunset_peak
            18.60f, // 10_sunset_dusk
            19.50f, // 11_moonrise
            21.20f, // 12_night_early
            24.00f  // 13_midnight wrap
    };
    private static final int[] FRAME_INDICES = {
            13, 14, 15, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13
    };

    // Exact normalized (cx, cy, width) for Sun (frames 1..15) and Moon (frames 1..15)
    private static final float[][] SUN_POS = {
            {0.1340f, 0.3160f, 0.0867f}, {0.2066f, 0.2368f, 0.0867f}, {0.2879f, 0.1618f, 0.0867f},
            {0.3777f, 0.1007f, 0.0867f}, {0.4590f, 0.0750f, 0.0867f}, {0.5402f, 0.0750f, 0.0867f},
            {0.6293f, 0.1049f, 0.0867f}, {0.7184f, 0.1688f, 0.0867f}, {0.8082f, 0.2535f, 0.0867f},
            {0.8809f, 0.3340f, 0.0867f}, {-1f, -1f, 0f}, {-1f, -1f, 0f},
            {-1f, -1f, 0f}, {-1f, -1f, 0f}, {-1f, -1f, 0f}
    };
    private static final float[][] MOON_POS = {
            {-1f, -1f, 0f}, {-1f, -1f, 0f}, {-1f, -1f, 0f}, {-1f, -1f, 0f}, {-1f, -1f, 0f},
            {-1f, -1f, 0f}, {-1f, -1f, 0f}, {-1f, -1f, 0f}, {-1f, -1f, 0f}, {-1f, -1f, 0f},
            {0.1871f, 0.2625f, 0.0711f}, {0.3438f, 0.1278f, 0.0703f}, {0.4996f, 0.0764f, 0.0711f},
            {0.6715f, 0.1375f, 0.0711f}, {0.8277f, 0.2792f, 0.0711f}
    };

    private Mumbai3DBlockRenderer() {}

    private static Bitmap loadAsset(Context ctx, String relPath) {
        Bitmap cached = assetCache.get(relPath);
        if (cached != null && !cached.isRecycled()) return cached;
        AssetManager am = ctx.getAssets();
        try (InputStream is = am.open("mumbai3d/" + relPath)) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp = BitmapFactory.decodeStream(is, null, opts);
            if (bmp != null) assetCache.put(relPath, bmp);
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    private static String twoDigit(int n) {
        return (n < 10 ? "0" : "") + n;
    }

    public static void drawScene(
            Context ctx,
            Canvas canvas,
            float l, float t, float r, float b,
            float hourFloat,
            long timeMillis,
            DayCycle.State st,
            boolean hasSkyBg,
            float oxFrac, float oyFrac, float hScale,
            float animPhase
    ) {
        float hNorm = ((hourFloat % 24f) + 24f) % 24f;
        int seg = 0;
        for (int i = 0; i < FRAME_HOURS.length - 1; i++) {
            if (hNorm >= FRAME_HOURS[i] && hNorm <= FRAME_HOURS[i + 1]) {
                seg = i;
                break;
            }
        }
        float h0 = FRAME_HOURS[seg];
        float h1 = FRAME_HOURS[seg + 1];
        float blend = (h1 > h0) ? Math.max(0f, Math.min(1f, (hNorm - h0) / (h1 - h0))) : 0f;
        int idxA = FRAME_INDICES[seg];
        int idxB = FRAME_INDICES[seg + 1];

        float dstW = r - l;
        float dstH = b - t;
        // Fit 16:9 isometric block completely inside bounds at 100% (no edge cropping), scale up to 350%
        float srcRatio = 16f / 9f;
        float scale = Math.max(0.50f, Math.min(3.50f, hScale));
        float fitW = dstW * 0.96f;
        float fitH = fitW / srcRatio;
        if (fitH > dstH * 0.96f) {
            fitH = dstH * 0.96f;
            fitW = fitH * srcRatio;
        }
        fitW *= scale;
        fitH *= scale;

        float dx = l + (dstW - fitW) * 0.5f + oxFrac * dstW * 0.45f;
        float dy = t + (dstH - fitH) * 0.52f + oyFrac * dstH * 0.45f;
        RectF dst = new RectF(dx, dy, dx + fitW, dy + fitH);

        canvas.save();
        if (hasSkyBg) {
            canvas.clipRect(l, t, r, b);
        }

        // 1) Optional atmospheric sky background
        if (hasSkyBg) {
            SkyPainter.drawAtmosphereSky(
                    canvas, ArtStyle.ANIME_HOME, l, t, r, b, st,
                    st.skyTop, st.skyMid, st.skyHorizon,
                    dx + fitW * 0.5f, dy + fitH * 0.25f, st.sunAmount, st.sunAmount,
                    dx + fitW * 0.5f, dy + fitH * 0.20f, 1f - st.sunAmount,
                    st.sunAmount > 0.5f, animPhase
            );
        }

        // 2) Dynamic Sun & Real-Time Lunar-Day Moon behind the 3D buildings
        drawInterpolatedCelestial(ctx, canvas, dst, idxA, idxB, blend, timeMillis);

        // 3) Land (Gateway of India + Taj Mahal Palace)
        drawBlendedLayer(ctx, canvas, dst, "land", idxA, idxB, blend, 255, 0f, 0f);

        // 4) Animated Water (cross-fade base + movement frame + subtle shimmer)
        float motionPhase = (animPhase != 0f) ? animPhase : ((timeMillis / 550f) % 3600f);
        float waveMix = 0.5f + 0.5f * (float) Math.sin(motionPhase * 1.45f);
        float waterShiftX = (float) Math.sin(motionPhase * 1.05f) * (fitW * 0.0032f);
        drawAnimatedLayer(ctx, canvas, dst, "water", idxA, idxB, blend, waveMix, waterShiftX, 0f);

        // 5) Animated Trees (gentle palm breeze sway)
        float treeMix = 0.5f + 0.5f * (float) Math.sin(motionPhase * 1.25f + 1.0f);
        float treeSwayX = (float) Math.sin(motionPhase * 1.6f) * (fitW * 0.0028f);
        drawAnimatedLayer(ctx, canvas, dst, "trees", idxA, idxB, blend, treeMix, treeSwayX, 0f);

        // 6) Animated Boats (harbour bobbing & gentle cruise)
        float boatMix = 0.5f + 0.5f * (float) Math.sin(motionPhase * 0.95f + 2.0f);
        float boatDriftX = (float) Math.sin(motionPhase * 0.72f) * (fitW * 0.0085f);
        float boatBobY = (float) Math.cos(motionPhase * 2.1f) * (fitH * 0.0038f);
        drawAnimatedLayer(ctx, canvas, dst, "boats", idxA, idxB, blend, boatMix, boatDriftX, boatBobY);

        // 7) Animated Cars (gliding smoothly along the isometric Taj road axis)
        float carSlide = (float) Math.sin(motionPhase * 0.85f);
        float carDx = carSlide * (fitW * 0.0135f);
        float carDy = -carSlide * (fitH * 0.0068f);
        drawBlendedLayer(ctx, canvas, dst, "cars", idxA, idxB, blend, 255, carDx, carDy);

        // 8) Animated People (strolling on plaza)
        float pplMix = 0.5f + 0.5f * (float) Math.sin(motionPhase * 1.35f + 0.5f);
        float pplDx = (float) Math.cos(motionPhase * 1.25f) * (fitW * 0.0035f);
        drawAnimatedLayer(ctx, canvas, dst, "people", idxA, idxB, blend, pplMix, pplDx, 0f);

        // 9) Night Lights Switch On (Taj Palace windows, Gateway arches, streetlamps & car headlights)
        float nightAlpha = resolveNightLightAlpha(hNorm);
        if (nightAlpha > 0.02f) {
            drawNightLights(canvas, dst, nightAlpha, carDx, carDy, motionPhase);
        }

        canvas.restore();
    }

    private static float resolveNightLightAlpha(float hour) {
        if (hour >= 19.0f || hour < 5.2f) return 1.0f;
        if (hour >= 17.6f) return (hour - 17.6f) / 1.4f;
        if (hour >= 5.2f && hour < 6.2f) return 1.0f - (hour - 5.2f);
        return 0f;
    }

    private static void drawNightLights(
            Canvas canvas, RectF dst, float alpha, float carDx, float carDy, float motionPhase
    ) {
        Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        float w = dst.width();
        float h = dst.height();
        float flicker = 0.92f + 0.08f * (float) Math.sin(motionPhase * 2.7f);
        int baseA = Math.round(145f * alpha * flicker);

        // Taj Mahal Palace illuminated windows & dome lights
        float[][] tajLights = {
                {0.52f, 0.28f, 0.045f}, {0.58f, 0.30f, 0.045f}, {0.63f, 0.19f, 0.040f},
                {0.68f, 0.31f, 0.050f}, {0.74f, 0.32f, 0.045f}, {0.79f, 0.33f, 0.040f}
        };
        for (float[] pt : tajLights) {
            float lx = dst.left + pt[0] * w;
            float ly = dst.top + pt[1] * h;
            float lr = pt[2] * w;
            glow.setShader(new RadialGradient(lx, ly, lr, (baseA << 24) | 0xFFCC66, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawCircle(lx, ly, lr, glow);
        }

        // Gateway of India warm arch & plaza streetlamps
        float[][] plazaLamps = {
                {0.34f, 0.44f, 0.032f}, {0.41f, 0.47f, 0.028f},
                {0.48f, 0.49f, 0.024f}, {0.56f, 0.51f, 0.024f},
                {0.67f, 0.54f, 0.024f}, {0.78f, 0.56f, 0.024f}
        };
        int lampA = Math.round(165f * alpha);
        for (float[] pt : plazaLamps) {
            float lx = dst.left + pt[0] * w;
            float ly = dst.top + pt[1] * h;
            float lr = pt[2] * w;
            glow.setShader(new RadialGradient(lx, ly, lr, (lampA << 24) | 0xFFE28A, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawCircle(lx, ly, lr, glow);
        }

        // Moving car headlights along Taj road
        float[][] carBeams = {
                {0.47f, 0.39f}, {0.53f, 0.37f}, {0.60f, 0.35f}
        };
        int headA = Math.round(190f * alpha);
        float hr = 0.018f * w;
        for (float[] pt : carBeams) {
            float cx = dst.left + pt[0] * w + carDx;
            float cy = dst.top + pt[1] * h + carDy;
            glow.setShader(new RadialGradient(cx, cy, hr, (headA << 24) | 0xFFF5C0, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, hr, glow);
        }
    }

    private static void drawInterpolatedCelestial(
            Context ctx, Canvas canvas, RectF dst,
            int idxA, int idxB, float blend, long timeMillis
    ) {
        // Sun interpolation
        float[] sa = SUN_POS[idxA - 1];
        float[] sb = SUN_POS[idxB - 1];
        if (sa[0] >= 0f || sb[0] >= 0f) {
            float sx = (sa[0] >= 0f && sb[0] >= 0f) ? lerp(sa[0], sb[0], blend) : (sa[0] >= 0f ? sa[0] : sb[0]);
            float sy = (sa[1] >= 0f && sb[1] >= 0f) ? lerp(sa[1], sb[1], blend) : (sa[1] >= 0f ? sa[1] : sb[1]);
            float sw = (sa[2] > 0f) ? sa[2] : sb[2];
            float alpha = (sa[0] >= 0f && sb[0] >= 0f) ? 1f : (sa[0] >= 0f ? (1f - blend) : blend);
            if (alpha > 0.03f) {
                float cx = dst.left + sx * dst.width();
                float cy = dst.top + sy * dst.height();
                float r = sw * dst.width() * 0.52f;
                Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
                int ga = Math.round(110f * alpha);
                glow.setShader(new RadialGradient(cx, cy, r * 2.6f, (ga << 24) | 0xFFCC55, 0x00000000, Shader.TileMode.CLAMP));
                canvas.drawCircle(cx, cy, r * 2.6f, glow);

                Bitmap sunBmp = loadAsset(ctx, "sun_disc.webp");
                if (sunBmp != null) {
                    Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                    sp.setAlpha(Math.round(alpha * 255f));
                    canvas.drawBitmap(sunBmp, null, new RectF(cx - r, cy - r, cx + r, cy + r), sp);
                }
            }
        }

        // Moon interpolation using REAL-TIME lunar day (1..30) from today's date!
        float[] ma = MOON_POS[idxA - 1];
        float[] mb = MOON_POS[idxB - 1];
        if (ma[0] >= 0f || mb[0] >= 0f) {
            float mx = (ma[0] >= 0f && mb[0] >= 0f) ? lerp(ma[0], mb[0], blend) : (ma[0] >= 0f ? ma[0] : mb[0]);
            float my = (ma[1] >= 0f && mb[1] >= 0f) ? lerp(ma[1], mb[1], blend) : (ma[1] >= 0f ? ma[1] : mb[1]);
            float mw = (ma[2] > 0f) ? ma[2] : mb[2];
            float alpha = (ma[0] >= 0f && mb[0] >= 0f) ? 1f : (ma[0] >= 0f ? (1f - blend) : blend);
            if (alpha > 0.03f) {
                float cx = dst.left + mx * dst.width();
                float cy = dst.top + my * dst.height();
                float r = mw * dst.width() * 0.54f;
                Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
                int ga = Math.round(75f * alpha);
                glow.setShader(new RadialGradient(cx, cy, r * 2.4f, (ga << 24) | 0xCFE3FF, 0x00000000, Shader.TileMode.CLAMP));
                canvas.drawCircle(cx, cy, r * 2.4f, glow);

                double phase = MoonPhaseRenderer.getPhase(timeMillis); // 0..1
                int lunarDay = Math.max(1, Math.min(30, (int) Math.round(phase * 29.0) + 1));
                Bitmap lunarBmp = loadAsset(ctx, "lunar_" + twoDigit(lunarDay) + ".webp");
                if (lunarBmp != null) {
                    Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                    mp.setAlpha(Math.round(alpha * 255f));
                    canvas.drawBitmap(lunarBmp, null, new RectF(cx - r, cy - r, cx + r, cy + r), mp);
                }
            }
        }
    }

    private static void drawBlendedLayer(
            Context ctx, Canvas canvas, RectF dst, String layer,
            int idxA, int idxB, float blend, int masterAlpha, float offX, float offY
    ) {
        Bitmap a = loadAsset(ctx, layer + "_" + twoDigit(idxA) + ".webp");
        Bitmap b = loadAsset(ctx, layer + "_" + twoDigit(idxB) + ".webp");
        if (a == null) return;
        RectF shifted = new RectF(dst.left + offX, dst.top + offY, dst.right + offX, dst.bottom + offY);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setAlpha(masterAlpha);
        canvas.drawBitmap(a, null, shifted, p);
        if (b != null && idxB != idxA && blend > 0.02f) {
            p.setAlpha(Math.round(masterAlpha * blend));
            canvas.drawBitmap(b, null, shifted, p);
        }
    }

    private static void drawAnimatedLayer(
            Context ctx, Canvas canvas, RectF dst, String layer,
            int idxA, int idxB, float timeBlend, float motionMix, float offX, float offY
    ) {
        int activeIdx = (timeBlend >= 0.5f) ? idxB : idxA;
        Bitmap base = loadAsset(ctx, layer + "_" + twoDigit(activeIdx) + ".webp");
        Bitmap mov = loadAsset(ctx, layer + "_b_" + twoDigit(activeIdx) + ".webp");
        if (base == null) return;
        RectF shifted = new RectF(dst.left + offX, dst.top + offY, dst.right + offX, dst.bottom + offY);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setAlpha(Math.round((1f - motionMix * 0.65f) * 255f));
        canvas.drawBitmap(base, null, shifted, p);
        if (mov != null) {
            p.setAlpha(Math.round(motionMix * 255f));
            canvas.drawBitmap(mov, null, shifted, p);
        }
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
