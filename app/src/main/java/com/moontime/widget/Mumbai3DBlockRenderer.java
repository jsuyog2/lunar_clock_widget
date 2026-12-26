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
 * Renders the animated "Mumbai 3D City Block" style using the 60 HD frames
 * extracted from the user's full-day video (daytime -> sunset -> night),
 * complete with real cars, boats, trees, people, waves, and night lights.
 */
public final class Mumbai3DBlockRenderer {
    private static final HashMap<String, Bitmap> assetCache = new HashMap<>();

    // Ping-pong indices for the 10-frame Home Screen ViewFlipper within a segment
    private static final float[] SLOT_FRACS = {
            0.00f, 0.22f, 0.44f, 0.67f, 0.89f, 1.00f, 0.78f, 0.56f, 0.33f, 0.11f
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

        // Map 24-hour clock to the 60-frame full-day video (green.mp4):
        // 05:00..08:00 Sunrise      -> video_00..07
        // 08:00..13:00 Morning/Noon -> video_08..17
        // 13:00..16:30 Afternoon    -> video_18..25
        // 16:30..19:00 Evening/Sun  -> video_26..35
        // 19:00..22:30 Night        -> video_36..47
        // 22:30..05:00 Midnight     -> video_48..59
        int segStart;
        int segEnd;
        if (hNorm >= 5.0f && hNorm < 8.0f) {
            segStart = 0;  segEnd = 7;
        } else if (hNorm >= 8.0f && hNorm < 13.0f) {
            segStart = 8;  segEnd = 17;
        } else if (hNorm >= 13.0f && hNorm < 16.5f) {
            segStart = 18; segEnd = 25;
        } else if (hNorm >= 16.5f && hNorm < 19.0f) {
            segStart = 26; segEnd = 35;
        } else if (hNorm >= 19.0f && hNorm < 22.5f) {
            segStart = 36; segEnd = 47;
        } else {
            segStart = 48; segEnd = 59;
        }

        int frameIdx;
        if (animPhase <= -100f) {
            // Discrete Home Screen ViewFlipper slot 0..9
            int slot = Math.max(0, Math.min(9, Math.round(-animPhase - 100f)));
            frameIdx = segStart + Math.round(SLOT_FRACS[slot] * (segEnd - segStart));
        } else {
            // Continuous live preview ping-pong within the current time-of-day segment
            int span = segEnd - segStart;
            float phase = (animPhase != 0f) ? animPhase : ((timeMillis / 600f) % 3600f);
            float tNorm = 0.5f - 0.5f * (float) Math.cos(phase * 0.65f);
            frameIdx = segStart + Math.round(tNorm * span);
        }
        frameIdx = Math.max(0, Math.min(59, frameIdx));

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

        Bitmap frameBmp = loadAsset(ctx, "video_" + twoDigit(frameIdx) + ".webp");
        if (frameBmp != null) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            canvas.drawBitmap(frameBmp, null, dst, p);
        }
    }
}
