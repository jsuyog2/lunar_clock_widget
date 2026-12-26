package com.moontime.widget;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import java.io.InputStream;
import java.util.HashMap;

/**
 * Renders the "Mumbai 3D City Block" style using the 60 HD frames extracted from green.mp4,
 * mapped smoothly across the full 24-hour day-to-night cycle based on the current time.
 */
public final class Mumbai3DBlockRenderer {
    private static final HashMap<String, Bitmap> assetCache = new HashMap<>();

    // Hours since 05:00 (0.0 .. 24.0) mapped to frame index (0.0 .. 59.0)
    // 05:00 (0h) -> 0 (sunrise), 08:00 (3h) -> 8 (morning), 13:00 (8h) -> 18 (noon),
    // 16:30 (11.5h) -> 26 (afternoon), 19:00 (14h) -> 36 (evening/sunset),
    // 22:30 (17.5h) -> 48 (night), 05:00 (24h) -> 59 (midnight/predawn)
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
        // Shift so 05:00 is 0.0 and 04:59 is 23.99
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
        float dy = t + (dstH - fitH) * 0.52f + oyFrac * dstH * 0.45f;
        RectF dst = new RectF(dx, dy, dx + fitW, dy + fitH);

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
}
