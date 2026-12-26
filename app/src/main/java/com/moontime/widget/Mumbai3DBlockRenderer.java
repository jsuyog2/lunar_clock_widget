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
 * Renders the "Mumbai 3D City Block" style using the 60 HD frames extracted from green.mp4,
 * mapped smoothly across the full 24-hour day-to-night cycle based on the current time,
 * with a 3D-shaded Sun and real-time Lunar-Cycle Moon rising and setting behind the city block.
 */
public final class Mumbai3DBlockRenderer {
    private static final HashMap<String, Bitmap> assetCache = new HashMap<>();

    // Hours since 05:00 (0.0 .. 24.0) mapped to frame index (0.0 .. 59.0)
    private static final float[] CYCLE_HOURS = {0f, 3f, 8f, 11.5f, 14f, 17.5f, 24f};
    private static final float[] CYCLE_FRAMES = {0f, 8f, 18f, 26f, 36f, 48f, 59f};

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
        float shifted = (hNorm >= 5.0f) ? (hNorm - 5.0f) : (hNorm + 19.0f);

        float exactFrame = 0f;
        for (int i = 0; i < CYCLE_HOURS.length - 1; i++) {
            if (shifted >= CYCLE_HOURS[i] && shifted <= CYCLE_HOURS[i + 1]) {
                float span = CYCLE_HOURS[i + 1] - CYCLE_HOURS[i];
                float frac = (span > 0f) ? (shifted - CYCLE_HOURS[i]) / span : 0f;
                exactFrame = CYCLE_FRAMES[i] + frac * (CYCLE_FRAMES[i + 1] - CYCLE_FRAMES[i]);
                break;
            }
        }

        int idxA = Math.max(0, Math.min(59, (int) Math.floor(exactFrame)));
        int idxB = Math.max(0, Math.min(59, idxA + 1));
        float blend = exactFrame - idxA;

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
        float dy = t + (dstH - fitH) * 0.54f + oyFrac * dstH * 0.45f;
        RectF dst = new RectF(dx, dy, dx + fitW, dy + fitH);

        // 1) 3D Sun & 3D Lunar-Cycle Moon rising and setting BEHIND the city block
        draw3DCelestialArc(ctx, canvas, dst, hNorm, timeMillis);

        // 2) City Block 24h frame on top (buildings naturally occlude rising/setting Sun & Moon)
        Bitmap bmpA = loadAsset(ctx, "video_" + twoDigit(idxA) + ".webp");
        if (bmpA != null) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            canvas.drawBitmap(bmpA, null, dst, p);
            if (idxB != idxA && blend > 0.03f) {
                Bitmap bmpB = loadAsset(ctx, "video_" + twoDigit(idxB) + ".webp");
                if (bmpB != null) {
                    Paint p2 = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                    p2.setAlpha(Math.round(blend * 255f));
                    canvas.drawBitmap(bmpB, null, dst, p2);
                }
            }
        }
    }

    private static void draw3DCelestialArc(
            Context ctx, Canvas canvas, RectF dst, float hourFloat, long timeMillis
    ) {
        DayCycle.CelestialArc arc = DayCycle.sampleArc(hourFloat);
        float w = dst.width();
        float h = dst.height();
        float arcCx = dst.left + w * 0.48f;
        float horizonY = dst.top + h * 0.44f;
        float arcRx = w * 0.36f;
        float arcRy = h * 0.35f;

        // 3D Sun (rises 05:00 left -> peaks 12:00 above Taj/Gateway -> sets 19:00 right)
        if (arc.sunAlpha > 0.02f) {
            double sunAng = Math.PI * (1.0 - arc.sunProgress);
            float sx = arcCx + (float) Math.cos(sunAng) * arcRx;
            float sy = horizonY - (float) Math.sin(sunAng) * arcRy;
            float r = w * 0.044f;

            Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
            int ha = Math.round(135f * arc.sunAlpha);
            halo.setShader(new RadialGradient(
                    sx, sy, r * 2.8f,
                    new int[]{(ha << 24) | 0xFFE38A, (Math.round(ha * 0.42f) << 24) | 0xFFAE42, 0x00000000},
                    new float[]{0.2f, 0.58f, 1.0f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(sx, sy, r * 2.8f, halo);

            Bitmap sunBmp = loadAsset(ctx, "sun_disc.webp");
            if (sunBmp != null) {
                Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                sp.setAlpha(Math.round(arc.sunAlpha * 255f));
                canvas.drawBitmap(sunBmp, null, new RectF(sx - r, sy - r, sx + r, sy + r), sp);

                // Subtle 3D volumetric rim highlight matching the diorama lighting
                Paint spec = new Paint(Paint.ANTI_ALIAS_FLAG);
                int sa = Math.round(90f * arc.sunAlpha);
                spec.setShader(new RadialGradient(
                        sx - r * 0.28f, sy - r * 0.28f, r * 0.9f,
                        (sa << 24) | 0xFFFFFF, 0x00000000, Shader.TileMode.CLAMP
                ));
                canvas.drawCircle(sx, sy, r, spec);
            }
        }

        // 3D Lunar-Cycle Moon (rises 17:15 left -> peaks 00:15 above Taj/Gateway -> sets 07:15 right)
        if (arc.moonAlpha > 0.02f) {
            double moonAng = Math.PI * (1.0 - arc.moonProgress);
            float mx = arcCx + (float) Math.cos(moonAng) * arcRx;
            float my = horizonY - (float) Math.sin(moonAng) * arcRy;
            float r = w * 0.040f;

            Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
            int ha = Math.round(95f * arc.moonAlpha);
            halo.setShader(new RadialGradient(
                    mx, my, r * 2.5f,
                    new int[]{(ha << 24) | 0xD6E8FF, (Math.round(ha * 0.35f) << 24) | 0x8BB2E8, 0x00000000},
                    new float[]{0.2f, 0.55f, 1.0f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(mx, my, r * 2.5f, halo);

            double phase = MoonPhaseRenderer.getPhase(timeMillis); // 0..1 lunar cycle
            int lunarDay = Math.max(1, Math.min(30, (int) Math.round(phase * 29.0) + 1));
            Bitmap lunarBmp = loadAsset(ctx, "lunar_" + twoDigit(lunarDay) + ".webp");
            if (lunarBmp != null) {
                Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                mp.setAlpha(Math.round(arc.moonAlpha * 255f));
                canvas.drawBitmap(lunarBmp, null, new RectF(mx - r, my - r, mx + r, my + r), mp);
            }
        }
    }
}
