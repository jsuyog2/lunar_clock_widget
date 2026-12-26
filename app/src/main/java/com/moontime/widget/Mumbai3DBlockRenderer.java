package com.moontime.widget;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import java.io.InputStream;
import java.util.HashMap;

/**
 * Renders the animated "Mumbai 3D City Block" style (Gateway of India & Taj Mahal Palace)
 * using 1024x576 pixel-aligned separated layers (trees, land/buildings, water, boats, cars, people),
 * full-day time-of-day color grading + night lights, real-time lunar-day moon & sun arc,
 * and independent live animations for people, trees, cars, sea waves, and boats.
 */
public final class Mumbai3DBlockRenderer {
    private static final HashMap<String, Bitmap> assetCache = new HashMap<>();

    // Local hours mapped to Sun/Moon arc positions
    private static final float[] FRAME_HOURS = {
            0.00f, 2.20f, 4.50f, 5.80f, 6.50f, 7.40f, 8.80f, 10.50f,
            12.50f, 15.00f, 16.90f, 17.90f, 18.60f, 19.50f, 21.20f, 24.00f
    };
    private static final int[] FRAME_INDICES = {
            13, 14, 15, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13
    };

    // Normalized (cx, cy, width) for Sun (frames 1..15) and Moon (frames 1..15)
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

        // Time-of-day color grading filter for all city-block layers (sunrise -> noon -> sunset -> night)
        Paint layerPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        layerPaint.setColorFilter(buildDaylightFilter(hNorm));

        float motionPhase = (animPhase != 0f) ? animPhase : ((timeMillis / 550f) % 3600f);

        canvas.save();

        // 1) Dynamic Sun & Real-Time Lunar-Day Moon behind the 3D buildings (no sky box)
        drawInterpolatedCelestial(ctx, canvas, dst, idxA, idxB, blend, timeMillis);

        // 2) Background Trees (behind Gateway of India) with gentle wind sway
        drawWindTrees(ctx, canvas, dst, "layer_trees_bg.webp", layerPaint, motionPhase, 0f);

        // 3) Land & Buildings (Gateway of India + Taj Mahal Palace + stone plaza + road)
        drawFullLayer(ctx, canvas, dst, "layer_land.webp", layerPaint, 0f, 0f);

        // 4) Sea / Water with gentle wave shift + animated wave crests
        float waterShiftX = (float) Math.sin(motionPhase * 1.15f) * (fitW * 0.0028f);
        float waterShiftY = (float) Math.cos(motionPhase * 0.90f) * (fitH * 0.0014f);
        drawFullLayer(ctx, canvas, dst, "layer_water.webp", layerPaint, waterShiftX, waterShiftY);
        drawHarbourWaves(canvas, dst, motionPhase, hNorm);

        // 5) Boats moving independently (bobbing + gentle pitch + cruising)
        drawAnimatedBoats(ctx, canvas, dst, layerPaint, motionPhase);

        // 6) Cars moving smoothly along the Taj Palace road axis (two staggered lanes)
        float carSlideA = (float) Math.sin(motionPhase * 0.85f);
        float carDxA = carSlideA * (fitW * 0.015f);
        float carDyA = -carSlideA * (fitH * 0.0072f);
        drawZone(ctx, canvas, dst, "layer_cars.webp", layerPaint, 0f, 0.62f, carDxA, carDyA);

        float carSlideB = (float) Math.sin(motionPhase * 0.85f + 2.2f);
        float carDxB = carSlideB * (fitW * 0.013f);
        float carDyB = -carSlideB * (fitH * 0.0062f);
        drawZone(ctx, canvas, dst, "layer_cars.webp", layerPaint, 0.62f, 1.0f, carDxB, carDyB);

        // 7) Foreground Trees (palm garden + right sidewalk) with coastal breeze sway
        drawWindTrees(ctx, canvas, dst, "layer_trees_fg.webp", layerPaint, motionPhase, 0.7f);

        // 8) People walking across 3 staggered plaza zones
        drawWalkingPeople(ctx, canvas, dst, layerPaint, motionPhase);

        // 9) Night Lights Switch On (Taj Palace windows, Gateway arches, streetlamps & car headlights)
        float nightAlpha = resolveNightLightAlpha(hNorm);
        if (nightAlpha > 0.02f) {
            drawNightLights(canvas, dst, nightAlpha, carDxA, carDyA, motionPhase);
        }

        canvas.restore();
    }

    private static ColorMatrixColorFilter buildDaylightFilter(float h) {
        // Keyframe RGB multipliers & brightness for full 24h cycle:
        // Midnight (0.0), Sunrise (6.0), Morning (8.0), Noon (12.5), Sunset (17.8), Dusk (18.8), Night (20.2)
        float r, g, b, add;
        if (h < 5.0f) {
            r = 0.44f; g = 0.48f; b = 0.68f; add = -12f;
        } else if (h < 6.4f) {
            float t = (h - 5.0f) / 1.4f;
            r = lerp(0.44f, 1.08f, t); g = lerp(0.48f, 0.86f, t); b = lerp(0.68f, 0.72f, t); add = lerp(-12f, 4f, t);
        } else if (h < 8.5f) {
            float t = (h - 6.4f) / 2.1f;
            r = lerp(1.08f, 1.02f, t); g = lerp(0.86f, 0.99f, t); b = lerp(0.72f, 0.96f, t); add = lerp(4f, 2f, t);
        } else if (h < 16.0f) {
            r = 1.0f; g = 1.0f; b = 1.0f; add = 0f;
        } else if (h < 18.0f) {
            float t = (h - 16.0f) / 2.0f;
            r = lerp(1.0f, 1.12f, t); g = lerp(1.0f, 0.82f, t); b = lerp(1.0f, 0.66f, t); add = lerp(0f, 3f, t);
        } else if (h < 19.6f) {
            float t = (h - 18.0f) / 1.6f;
            r = lerp(1.12f, 0.48f, t); g = lerp(0.82f, 0.50f, t); b = lerp(0.66f, 0.70f, t); add = lerp(3f, -10f, t);
        } else {
            r = 0.44f; g = 0.48f; b = 0.68f; add = -12f;
        }
        return new ColorMatrixColorFilter(new float[]{
                r, 0, 0, 0, add,
                0, g, 0, 0, add,
                0, 0, b, 0, add,
                0, 0, 0, 1, 0
        });
    }

    private static void drawFullLayer(
            Context ctx, Canvas canvas, RectF dst, String file, Paint p, float offX, float offY
    ) {
        Bitmap bmp = loadAsset(ctx, file);
        if (bmp == null) return;
        RectF shifted = new RectF(dst.left + offX, dst.top + offY, dst.right + offX, dst.bottom + offY);
        canvas.drawBitmap(bmp, null, shifted, p);
    }

    private static void drawZone(
            Context ctx, Canvas canvas, RectF dst, String file, Paint p,
            float xFrac0, float xFrac1, float offX, float offY
    ) {
        Bitmap bmp = loadAsset(ctx, file);
        if (bmp == null) return;
        int bw = bmp.getWidth();
        int bh = bmp.getHeight();
        int sx0 = Math.round(bw * xFrac0);
        int sx1 = Math.round(bw * xFrac1);
        Rect src = new Rect(sx0, 0, sx1, bh);
        RectF subDst = new RectF(
                dst.left + dst.width() * xFrac0 + offX,
                dst.top + offY,
                dst.left + dst.width() * xFrac1 + offX,
                dst.bottom + offY
        );
        canvas.drawBitmap(bmp, src, subDst, p);
    }

    private static void drawWindTrees(
            Context ctx, Canvas canvas, RectF dst, String file, Paint p, float phase, float phaseOffset
    ) {
        Bitmap bmp = loadAsset(ctx, file);
        if (bmp == null) return;
        float shear = (float) Math.sin(phase * 1.65f + phaseOffset) * 0.022f;
        float pivotX = dst.left + dst.width() * 0.62f;
        float pivotY = dst.top + dst.height() * 0.56f;
        canvas.save();
        canvas.translate(pivotX, pivotY);
        canvas.skew(shear, 0f);
        canvas.translate(-pivotX, -pivotY);
        canvas.drawBitmap(bmp, null, dst, p);
        canvas.restore();
    }

    private static void drawAnimatedBoats(
            Context ctx, Canvas canvas, RectF dst, Paint p, float phase
    ) {
        Bitmap bmp = loadAsset(ctx, "layer_boats.webp");
        if (bmp == null) return;
        int bw = bmp.getWidth();
        int bh = bmp.getHeight();
        // 4 independent boat zones: far-left ferry, mid-left ferry, center ferries, right ferry
        float[][] zones = {
                {0.00f, 0.25f, 0.17f, 0.55f, 0.0f},
                {0.25f, 0.46f, 0.41f, 0.66f, 1.4f},
                {0.46f, 0.58f, 0.53f, 0.68f, 2.7f},
                {0.58f, 1.00f, 0.63f, 0.66f, 4.1f}
        };
        float w = dst.width();
        float h = dst.height();
        for (float[] z : zones) {
            float pOff = z[4];
            float dx = (float) Math.sin(phase * 0.72f + pOff) * (w * 0.0075f);
            float dy = (float) Math.cos(phase * 2.05f + pOff) * (h * 0.0042f);
            float roll = (float) Math.sin(phase * 1.80f + pOff) * 1.25f;
            float cx = dst.left + z[2] * w + dx;
            float cy = dst.top + z[3] * h + dy;

            Rect src = new Rect(Math.round(bw * z[0]), 0, Math.round(bw * z[1]), bh);
            RectF subDst = new RectF(
                    dst.left + z[0] * w + dx,
                    dst.top + dy,
                    dst.left + z[1] * w + dx,
                    dst.bottom + dy
            );
            canvas.save();
            canvas.rotate(roll, cx, cy);
            canvas.drawBitmap(bmp, src, subDst, p);
            canvas.restore();
        }
    }

    private static void drawWalkingPeople(
            Context ctx, Canvas canvas, RectF dst, Paint p, float phase
    ) {
        Bitmap bmp = loadAsset(ctx, "layer_people.webp");
        if (bmp == null) return;
        int bw = bmp.getWidth();
        int bh = bmp.getHeight();
        // 3 plaza pedestrian zones walking with staggered stride & subtle step bob
        float[][] zones = {
                {0.00f, 0.36f, 0.0f},
                {0.36f, 0.60f, 1.8f},
                {0.60f, 1.00f, 3.3f}
        };
        float w = dst.width();
        float h = dst.height();
        for (float[] z : zones) {
            float pOff = z[2];
            float dx = (float) Math.sin(phase * 1.35f + pOff) * (w * 0.0042f);
            float dy = Math.abs((float) Math.sin(phase * 3.8f + pOff)) * (-h * 0.0018f);
            Rect src = new Rect(Math.round(bw * z[0]), 0, Math.round(bw * z[1]), bh);
            RectF subDst = new RectF(
                    dst.left + z[0] * w + dx,
                    dst.top + dy,
                    dst.left + z[1] * w + dx,
                    dst.bottom + dy
            );
            canvas.drawBitmap(bmp, src, subDst, p);
        }
    }

    private static void drawHarbourWaves(
            Canvas canvas, RectF dst, float phase, float hour
    ) {
        float w = dst.width();
        float h = dst.height();
        Path basin = new Path();
        basin.moveTo(dst.left + 0.34f * w, dst.top + 0.69f * h);
        basin.lineTo(dst.left + 0.49f * w, dst.top + 0.62f * h);
        basin.lineTo(dst.left + 0.73f * w, dst.top + 0.72f * h);
        basin.lineTo(dst.left + 0.60f * w, dst.top + 0.90f * h);
        basin.lineTo(dst.left + 0.32f * w, dst.top + 0.78f * h);
        basin.close();

        Paint waveP = new Paint(Paint.ANTI_ALIAS_FLAG);
        waveP.setStyle(Paint.Style.STROKE);
        waveP.setStrokeCap(Paint.Cap.ROUND);
        waveP.setStrokeWidth(Math.max(1.2f, w * 0.0022f));
        int waveAlpha = (hour >= 19.0f || hour < 5.5f) ? 45 : 85;
        waveP.setColor((waveAlpha << 24) | 0xE8F8FF);

        canvas.save();
        canvas.clipPath(basin);
        for (int i = 0; i < 6; i++) {
            float prog = ((phase * 0.16f + i * 0.17f) % 1.0f);
            float wy = dst.top + (0.64f + prog * 0.22f) * h;
            float wx = dst.left + (0.37f + (i % 3) * 0.08f + (float) Math.sin(phase + i) * 0.012f) * w;
            float wl = (0.045f + (i % 2) * 0.025f) * w;
            canvas.drawLine(wx, wy, wx + wl, wy + wl * 0.24f, waveP);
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
                {0.47f, 0.41f}, {0.53f, 0.43f}, {0.58f, 0.45f}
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

        // Moon interpolation using REAL-TIME lunar day (1..30) from today's date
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

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
