package com.moontime.widget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Random;

/**
 * Procedural atmospheric painter producing rich, textured, non-vector skies,
 * multi-layered sunlit cumulus clouds, and luminous atmospheric sun/moon halos
 * tailored to each painting, illustration, and animation theme.
 */
public final class SkyPainter {
    private static Bitmap cachedCloudNoise;
    private static Bitmap cachedPaperGrain;
    private static Bitmap cachedBrushTexture;

    private SkyPainter() {}

    /**
     * Paints a rich atmospheric sky with solar horizon scattering bloom and
     * authentic medium texture (zero flat rectangles or harsh vector bars).
     */
    public static void drawAtmosphereSky(
            Canvas canvas,
            int styleId,
            float l, float t, float r, float b,
            DayCycle.State st,
            int cTop, int cMid, int cHor,
            float sunX, float sunY, float sunElev, float sunAlpha,
            float moonX, float moonY, float moonAlpha,
            boolean isDay,
            float animPhase
    ) {
        float w = r - l;
        float h = b - t;

        // 1) Multi-stop smooth atmospheric vertical gradient
        int cUpperMid = blend(cTop, cMid, 0.55f);
        Paint sky = new Paint(Paint.ANTI_ALIAS_FLAG);
        sky.setShader(new LinearGradient(
                0f, t, 0f, b,
                new int[]{cTop, cUpperMid, cMid, cHor},
                new float[]{0f, 0.30f, 0.62f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(l, t, r, b, sky);

        // 2) Solar atmospheric scattering bloom (golden/coral at sunrise/sunset, radiant cyan-white at noon)
        if (sunAlpha > 0.04f) {
            float lowT = Math.max(0f, Math.min(1f, 1f - sunElev * 1.45f));
            int scatterRgb = blend(0xFFF6D6, 0xFF8A4B, lowT);
            int sa = Math.round((78f + 95f * lowT) * sunAlpha);
            float sr = Math.max(w, h) * (0.62f + 0.28f * lowT);
            float sy = Math.min(b - h * 0.08f, Math.max(t + h * 0.12f, sunY));
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            sp.setShader(new RadialGradient(
                    sunX, sy, sr,
                    (sa << 24) | (scatterRgb & 0x00FFFFFF),
                    0x00000000,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRect(l, t, r, b, sp);
        }

        // 3) Soft cool silver-blue moonlight atmospheric glow
        if (moonAlpha > 0.08f) {
            int ma = Math.round(52f * moonAlpha);
            float mr = Math.max(w, h) * 0.52f;
            Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG);
            mp.setShader(new RadialGradient(
                    moonX, Math.min(b * 0.85f, moonY), mr,
                    (ma << 24) | 0x9CC0F5,
                    0x00000000,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRect(l, t, r, b, mp);
        }

        // 4) Soft drifting procedural nebula/haze texture (breaks up flat digital banding)
        Bitmap noise = getCloudNoise();
        if (noise != null) {
            Paint np = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            int na = isSoftMedia(styleId) ? 54 : (isPainterlyMedia(styleId) ? 44 : 30);
            np.setAlpha(na);
            np.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.OVERLAY));
            float shift = ((animPhase * 3.0f) % noise.getWidth());
            int srcL = Math.round(shift * 0.2f) % Math.max(1, noise.getWidth() / 3);
            canvas.drawBitmap(noise,
                    new Rect(srcL, 0, noise.getWidth(), noise.getHeight()),
                    new RectF(l, t, r, b),
                    np);
        }

        // 5) Medium-authentic brushstroke / pigment / paper layers
        Random rnd = new Random(styleId * 997L + 42L);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        if (styleId == ArtStyle.ACRYLIC || styleId == ArtStyle.ACRYLIC_GOUACHE
                || styleId == ArtStyle.ENCAUSTIC || styleId == ArtStyle.GOUACHE
                || styleId == ArtStyle.CASEIN) {
            // Layered organic impasto brush dabs with feathered bristle texture (NOT sharp rectangles!)
            Bitmap brush = getBrushTexture();
            if (brush != null) {
                Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                bp.setAlpha(styleId == ArtStyle.ACRYLIC ? 98 : (styleId == ArtStyle.ENCAUSTIC ? 86 : 64));
                bp.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.OVERLAY));
                canvas.drawBitmap(brush, new Rect(0, 0, brush.getWidth(), brush.getHeight()),
                        new RectF(l, t, r, b), bp);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            int strokeCount = (styleId == ArtStyle.ACRYLIC) ? 26 : 18;
            for (int i = 0; i < strokeCount; i++) {
                float sx = l + rnd.nextFloat() * w;
                float sy = t + rnd.nextFloat() * h * 0.72f;
                float len = w * (0.14f + rnd.nextFloat() * 0.22f);
                float tilt = (rnd.nextFloat() - 0.5f) * h * 0.08f;
                float sw = h * (0.018f + rnd.nextFloat() * 0.032f);
                int col = (i % 3 == 0) ? blend(cHor, 0xFFFFFFFF, 0.35f)
                        : (i % 3 == 1 ? blend(cMid, cHor, 0.45f) : blend(cTop, 0xFF000000, 0.20f));
                p.setShader(new LinearGradient(sx - len / 2f, sy, sx + len / 2f, sy + tilt,
                        new int[]{0x00000000, (0x2A << 24) | (col & 0x00FFFFFF), 0x00000000},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                p.setStrokeWidth(sw);
                Path wave = new Path();
                wave.moveTo(sx - len / 2f, sy);
                wave.quadTo(sx, sy + tilt * 0.5f + (rnd.nextFloat() - 0.5f) * sw * 1.4f, sx + len / 2f, sy + tilt);
                canvas.drawPath(wave, p);
            }
            p.setShader(null);
        } else if (styleId == ArtStyle.WATERCOLOR || styleId == ArtStyle.PASTEL
                || styleId == ArtStyle.SOFT_ILLUSTRATION || styleId == ArtStyle.TEMPERA
                || styleId == ArtStyle.FRESCO) {
            // Luminous wet-on-wet pigment blooms
            for (int i = 0; i < 18; i++) {
                float bx = l + rnd.nextFloat() * w;
                float by = t + rnd.nextFloat() * h * 0.74f;
                float br = w * (0.18f + rnd.nextFloat() * 0.26f);
                int col = (i % 3 == 0) ? cHor : (i % 3 == 1 ? blend(cMid, 0xFFFFFFFF, 0.3f) : cTop);
                p.setShader(new RadialGradient(bx, by, br,
                        (0x34 << 24) | (col & 0x00FFFFFF), 0x00000000, Shader.TileMode.CLAMP));
                canvas.drawCircle(bx, by, br, p);
            }
            p.setShader(null);
        } else if (styleId == ArtStyle.SPRAY_PAINT || styleId == ArtStyle.AIRBRUSH) {
            // Soft neon/atmospheric aerosol mist + subtle stipple
            for (int i = 0; i < 10; i++) {
                float bx = l + rnd.nextFloat() * w;
                float by = t + rnd.nextFloat() * h * 0.70f;
                float br = w * (0.18f + rnd.nextFloat() * 0.22f);
                int col = (styleId == ArtStyle.SPRAY_PAINT)
                        ? (i % 2 == 0 ? 0xFF39D2FF : 0xFFFF5E99)
                        : (isDay ? 0xFFFFB27D : 0xFF6B59C9);
                p.setShader(new RadialGradient(bx, by, br,
                        (0x2E << 24) | (col & 0x00FFFFFF), 0x00000000, Shader.TileMode.CLAMP));
                canvas.drawCircle(bx, by, br, p);
            }
            p.setShader(null);
            if (styleId == ArtStyle.SPRAY_PAINT) {
                for (int i = 0; i < 90; i++) {
                    p.setColor((i % 2 == 0) ? 0x26FFFFFF : 0x1E000000);
                    canvas.drawCircle(l + rnd.nextFloat() * w, t + rnd.nextFloat() * h * 0.78f,
                            1.0f + rnd.nextFloat() * 1.8f, p);
                }
            }
        } else if (styleId == ArtStyle.INK) {
            // Delicate sweeping sumi-e mist washes
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < 7; i++) {
                float y = t + h * (0.14f + i * 0.11f);
                float len = w * (0.55f + rnd.nextFloat() * 0.45f);
                int inkCol = isDay ? 0x1B1D24 : 0xDDE6EC;
                p.setShader(new LinearGradient(l, y, l + len, y,
                        new int[]{0x00000000, (0x1E << 24) | inkCol, 0x00000000},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
                p.setStrokeWidth(h * (0.035f + rnd.nextFloat() * 0.045f));
                canvas.drawLine(l - w * 0.05f, y + 6f, l + len, y - 6f, p);
            }
            p.setShader(null);
        } else if (styleId == ArtStyle.WESTERN_ACTION) {
            // Feathered dramatic hero light shafts
            for (int i = 0; i < 4; i++) {
                float x0 = l + w * (i * 0.28f - 0.08f);
                p.setShader(new LinearGradient(x0, t, x0 + w * 0.28f, b,
                        new int[]{isDay ? 0x28FFFFFF : 0x2260A5FA, 0x00000000},
                        null, Shader.TileMode.CLAMP));
                Path beam = new Path();
                beam.moveTo(x0, t); beam.lineTo(x0 + w * 0.12f, t);
                beam.lineTo(x0 + w * 0.36f, b); beam.lineTo(x0 + w * 0.18f, b);
                beam.close();
                canvas.drawPath(beam, p);
            }
            p.setShader(null);
        } else if (styleId == ArtStyle.WHITEBOARD) {
            p.setColor(isDay ? 0x1E4B5563 : 0x1DFFFFFF);
            float step = Math.max(18f, w / 16f);
            for (float gy = t + step; gy < b; gy += step) {
                for (float gx = l + step; gx < r; gx += step) {
                    canvas.drawCircle(gx, gy, 1.3f, p);
                }
            }
        } else if (styleId == ArtStyle.MIXED_MEDIA) {
            for (int i = 0; i < 3; i++) {
                float sy = t + h * (0.14f + i * 0.18f);
                Path strip = new Path();
                strip.moveTo(l, sy);
                for (int k = 1; k <= 8; k++) strip.lineTo(l + w * k / 8f, sy + (rnd.nextFloat() - 0.5f) * h * 0.04f);
                strip.lineTo(r, sy + h * 0.12f); strip.lineTo(l, sy + h * 0.12f);
                strip.close();
                p.setColor((i % 2 == 0) ? 0x24FFF3DC : 0x181B1D24);
                canvas.drawPath(strip, p);
            }
        }

        // 6) Subtle paper/canvas micro-grain for organic warmth (replaces sterile vector look)
        Bitmap grain = getPaperGrain();
        if (grain != null) {
            Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            gp.setAlpha((styleId == ArtStyle.DIGITAL || styleId == ArtStyle.VECTOR_2D) ? 20 : 38);
            gp.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.OVERLAY));
            canvas.drawBitmap(grain, new Rect(0, 0, grain.getWidth(), grain.getHeight()),
                    new RectF(l, t, r, b), gp);
        }
    }

    /**
     * Paints multi-layered, atmospherically lit painterly cumulus clouds (sunlit top
     * facing the real sun position, soft cool shaded belly — never flat 3-circle blobs).
     */
    public static void drawPainterlyClouds(
            Canvas canvas,
            int styleId,
            float l, float t, float r, float b,
            DayCycle.State st,
            float sunX, float sunY, float sunElev, float sunAlpha,
            boolean isDay,
            float animPhase
    ) {
        if (st.cloudAlpha <= 0.18f) return;
        if (styleId == ArtStyle.INK || styleId == ArtStyle.WHITEBOARD || styleId == ArtStyle.SPRAY_PAINT) return;

        float w = r - l;
        float h = b - t;
        float drift = (float) Math.sin(animPhase * 0.25f) * w * 0.024f;
        float lowSun = Math.max(0f, Math.min(1f, 1f - sunElev * 1.4f));

        // Sun-lit crest color & cool atmospheric belly shadow color
        int baseCol = st.cloudColor;
        int rimCol = (sunAlpha > 0.12f)
                ? blend(baseCol, blend(0xFFFFF8E8, 0xFFFFB278, lowSun), 0.55f * sunAlpha)
                : blend(baseCol, 0xFF9FB4DC, 0.35f);
        int shadeCol = (sunAlpha > 0.12f)
                ? blend(st.skyMid, blend(0xFF7D92B8, 0xFF6B4C70, lowSun), 0.55f)
                : blend(st.skyTop, 0xFF1A2540, 0.50f);

        if (styleId == ArtStyle.RUBBER_HOSE) {
            rimCol = isDay ? 0xFFF7F0E2 : 0xFF6B655D;
            shadeCol = isDay ? 0xFF9E9482 : 0xFF2E2A24;
        } else if (styleId == ArtStyle.POP_ART) {
            rimCol = isDay ? 0xFFFFFFFF : 0xFF6CE5FF;
            shadeCol = isDay ? 0xFFBDEBFF : 0xFF562873;
        }

        float alphaMul = (styleId == ArtStyle.CUT_OUT) ? 0.94f : 0.78f;
        int masterA = Math.round(235f * st.cloudAlpha * alphaMul);

        // Two or three varied cloud banks drifting at slightly different depths
        float[][] clouds = {
                {l + w * 0.20f + drift, t + h * 0.44f, w * 0.20f, 11f},
                {l + w * 0.78f - drift * 0.75f, t + h * 0.34f, w * 0.17f, 23f},
                {l + w * 0.52f + drift * 0.45f, t + h * 0.54f, w * 0.13f, 37f}
        };

        boolean outlined = (styleId == ArtStyle.PRINT_COMIC || styleId == ArtStyle.ADULT_SITCOM
                || styleId == ArtStyle.RUBBER_HOSE || styleId == ArtStyle.SKETCH
                || styleId == ArtStyle.ROTOSCOPING || styleId == ArtStyle.POP_ART);
        boolean softBlur = !outlined && styleId != ArtStyle.CUT_OUT && styleId != ArtStyle.VECTOR_2D;

        for (float[] cl : clouds) {
            float cx = cl[0], cy = cl[1], cw = cl[2];
            long seed = (long) cl[3] + styleId * 17L;
            float lightDir = Math.max(-1f, Math.min(1f, (sunX - cx) / (w * 0.45f)));

            if (styleId == ArtStyle.CUT_OUT) {
                drawCloudCluster(canvas, cx + 3f, cy + 5f, cw, seed, 0x3A000000, 0x3A000000, false, false, 0f);
            }
            int ra = (masterA << 24) | (rimCol & 0x00FFFFFF);
            int sa = (Math.round(masterA * 0.85f) << 24) | (shadeCol & 0x00FFFFFF);
            drawCloudCluster(canvas, cx, cy, cw, seed, ra, sa, softBlur, outlined, lightDir);
        }
    }

    private static void drawCloudCluster(
            Canvas canvas, float cx, float cy, float cw, long seed,
            int litCol, int shadeCol, boolean softFeathered, boolean outlined, float lightDir
    ) {
        Random rnd = new Random(seed);
        int lobes = 7;
        float[] lx = new float[lobes];
        float[] ly = new float[lobes];
        float[] lr = new float[lobes];

        for (int i = 0; i < lobes; i++) {
            float t = (i / (float) (lobes - 1)) - 0.5f; // -0.5 .. +0.5
            float arch = 1f - 3.0f * t * t;             // taller in center
            lx[i] = cx + t * cw * 1.15f + (rnd.nextFloat() - 0.5f) * cw * 0.14f;
            ly[i] = cy - arch * cw * 0.22f + (rnd.nextFloat() - 0.5f) * cw * 0.08f;
            lr[i] = cw * (0.17f + Math.max(0f, arch) * 0.16f + rnd.nextFloat() * 0.05f);
        }

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);

        // Soft ambient belly shadow layer (shifted slightly down & opposite sun)
        for (int i = 0; i < lobes; i++) {
            float sx = lx[i] - lightDir * lr[i] * 0.12f;
            float sy = ly[i] + lr[i] * 0.16f;
            if (softFeathered) {
                p.setShader(new RadialGradient(sx, sy, lr[i] * 1.32f,
                        shadeCol, 0x00000000, Shader.TileMode.CLAMP));
                canvas.drawCircle(sx, sy, lr[i] * 1.32f, p);
            } else {
                p.setShader(null);
                p.setColor(shadeCol);
                canvas.drawCircle(sx, sy, lr[i] * 0.96f, p);
            }
        }

        // Lit billowing body puffs
        for (int i = 0; i < lobes; i++) {
            float rx = lx[i] + lightDir * lr[i] * 0.10f;
            float ry = ly[i] - lr[i] * 0.08f;
            if (softFeathered) {
                p.setShader(new RadialGradient(rx, ry, lr[i] * 1.18f,
                        litCol, (0x00FFFFFF & litCol), Shader.TileMode.CLAMP));
                canvas.drawCircle(rx, ry, lr[i] * 1.18f, p);
            } else {
                p.setShader(null);
                p.setColor(litCol);
                canvas.drawCircle(rx, ry, lr[i], p);
            }
        }
        p.setShader(null);

        // Bright sunlit upper rim wisps (creates authentic cumulus volume)
        int rimA = Math.round(((litCol >>> 24) & 0xFF) * 0.58f);
        int brightTop = (rimA << 24) | 0xFFFFFF;
        for (int i = 1; i < lobes - 1; i++) {
            float hx = lx[i] + lightDir * lr[i] * 0.22f;
            float hy = ly[i] - lr[i] * 0.26f;
            p.setShader(new RadialGradient(hx, hy, lr[i] * 0.72f,
                    brightTop, 0x00FFFFFF, Shader.TileMode.CLAMP));
            canvas.drawCircle(hx, hy, lr[i] * 0.72f, p);
        }
        p.setShader(null);

        if (outlined) {
            Paint ol = new Paint(Paint.ANTI_ALIAS_FLAG);
            ol.setStyle(Paint.Style.STROKE);
            ol.setStrokeWidth(Math.max(1.8f, cw / 42f));
            ol.setColor(0xAA1B1D24);
            for (int i = 0; i < lobes; i++) {
                canvas.drawArc(new RectF(lx[i] - lr[i], ly[i] - lr[i], lx[i] + lr[i], ly[i] + lr[i]),
                        190f, 160f, false, ol);
            }
        }
    }

    /**
     * Paints a soft, luminous, multi-layered atmospheric sun (reddens naturally near
     * sunrise/sunset and fades gracefully when dipping behind the hills).
     */
    public static void drawAtmosphericSun(
            Canvas canvas, int styleId,
            float bx, float by, float unit,
            float sunElev, float sunAlpha,
            float animPhase, boolean hasSkyBg, boolean isDark
    ) {
        if (sunAlpha <= 0.02f) return;

        float lowT = Math.max(0f, Math.min(1f, 1f - sunElev * 1.45f));
        float r = unit * ((styleId == ArtStyle.CHIBI) ? 0.088f : 0.072f) * (1f + 0.14f * lowT);
        float pulse = 1f + 0.045f * (float) Math.sin(animPhase * 1.1f);

        int coreRgb, rimRgb, haloRgb;
        if (styleId == ArtStyle.INK) {
            coreRgb = 0xD94E3E; rimRgb = 0xA83228; haloRgb = 0xD46854;
        } else if (styleId == ArtStyle.RUBBER_HOSE) {
            coreRgb = 0xFFF7E0; rimRgb = 0xE6D8B4; haloRgb = 0xF5EBC8;
        } else if (styleId == ArtStyle.AIRBRUSH) {
            coreRgb = 0xFFFFD9; rimRgb = 0xFF6EC7; haloRgb = 0xFF8CD6;
        } else if (styleId == ArtStyle.SPRAY_PAINT) {
            coreRgb = 0xE8FDFF; rimRgb = 0x39D2FF; haloRgb = 0x5CE1FF;
        } else if (styleId == ArtStyle.UPA_MID_CENTURY) {
            coreRgb = 0xFFE39E; rimRgb = 0xF0A83C; haloRgb = 0xFFBA54;
        } else {
            coreRgb = blend(0xFFFDF2, 0xFFFFC987, lowT);
            rimRgb = blend(0xFFFFCF4D, 0xFFFF7A3D, lowT);
            haloRgb = blend(0xFFFFD970, 0xFFFF6E3A, lowT);
        }

        if (styleId == ArtStyle.WHITEBOARD) {
            Paint sk = new Paint(Paint.ANTI_ALIAS_FLAG);
            sk.setStyle(Paint.Style.STROKE); sk.setStrokeWidth(3f);
            sk.setColor((Math.round(235f * sunAlpha) << 24) | 0xE07A2E);
            canvas.drawCircle(bx, by, r, sk);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4.0 + animPhase * 0.08f;
                canvas.drawLine(bx + (float) Math.cos(a) * r * 1.28f, by + (float) Math.sin(a) * r * 1.28f,
                        bx + (float) Math.cos(a) * r * 1.72f, by + (float) Math.sin(a) * r * 1.72f, sk);
            }
            return;
        }

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 1) Wide atmospheric Mie scattering halo
        int ha1 = Math.round(92f * sunAlpha);
        int ha2 = Math.round(145f * sunAlpha);
        p.setShader(new RadialGradient(
                bx, by, r * 3.8f * pulse,
                new int[]{(ha2 << 24) | haloRgb, (ha1 << 24) | rimRgb, 0x00000000},
                new float[]{0f, 0.38f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(bx, by, r * 3.8f * pulse, p);
        p.setShader(null);

        // 2) Soft feathered volumetric sunbeams (NOT thin vector sticks!)
        if (hasSkyBg && styleId != ArtStyle.INK && styleId != ArtStyle.CUT_OUT && styleId != ArtStyle.PRINT_COMIC) {
            float beamLen = r * 2.9f * pulse;
            int ba = Math.round((46f + 22f * lowT) * sunAlpha);
            p.setShader(new RadialGradient(bx, by, beamLen,
                    (ba << 24) | 0xFFF2C9, 0x00000000, Shader.TileMode.CLAMP));
            float rot = animPhase * 0.05f;
            for (int i = 0; i < 10; i++) {
                double a = rot + i * (Math.PI * 2.0 / 10.0);
                double spread = (i % 2 == 0) ? 0.14 : 0.09;
                float len = (i % 2 == 0) ? beamLen : beamLen * 0.78f;
                Path wedge = new Path();
                wedge.moveTo(bx, by);
                wedge.lineTo(bx + (float) Math.cos(a - spread) * len, by + (float) Math.sin(a - spread) * len);
                wedge.lineTo(bx + (float) Math.cos(a + spread) * len, by + (float) Math.sin(a + spread) * len);
                wedge.close();
                canvas.drawPath(wedge, p);
            }
            p.setShader(null);
        }

        // 3) Style accents
        if (styleId == ArtStyle.UPA_MID_CENTURY || styleId == ArtStyle.WESTERN_ACTION) {
            drawStarburst(canvas, bx, by, r * 1.9f, 8, (Math.round(215f * sunAlpha) << 24) | rimRgb);
        } else if (styleId == ArtStyle.CUT_OUT) {
            p.setColor((Math.round(70f * sunAlpha) << 24));
            canvas.drawCircle(bx + 3f, by + 5f, r, p);
        }

        // 4) Softly shaded spherical solar disc (no harsh flat circle!)
        int da = Math.round(255f * sunAlpha);
        p.setShader(new RadialGradient(
                bx - r * 0.14f, by - r * 0.14f, r * 1.06f,
                new int[]{(da << 24) | coreRgb, (da << 24) | rimRgb, (Math.round(da * 0.85f) << 24) | haloRgb},
                new float[]{0f, 0.72f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(bx, by, r, p);
        p.setShader(null);

        if (styleId == ArtStyle.INK) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(2.4f, unit / 95f));
            p.setColor((Math.round(115f * sunAlpha) << 24) | 0x2B2420);
            canvas.drawArc(new RectF(bx - r * 1.24f, by - r * 1.24f, bx + r * 1.24f, by + r * 1.24f),
                    -20f, 305f, false, p);
        } else if (styleId == ArtStyle.ADULT_SITCOM || styleId == ArtStyle.PRINT_COMIC
                || styleId == ArtStyle.RUBBER_HOSE || styleId == ArtStyle.ROTOSCOPING) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.8f, unit / 145f));
            p.setColor((Math.round(220f * sunAlpha) << 24) | 0x1B1D24);
            canvas.drawCircle(bx, by, r, p);
        }
    }

    /**
     * Paints a warm glowing crest bloom right behind the hills as the sun rises or sets.
     */
    public static void drawHorizonCrestGlow(
            Canvas canvas, float l, float r, float horizonY, float spanW,
            float sunX, float sunElev, float sunAlpha
    ) {
        if (sunAlpha <= 0.02f) return;
        float lowFactor = Math.max(0f, Math.min(1f, 1f - Math.abs(sunElev - 0.05f) * 2.4f));
        if (lowFactor <= 0.05f) return;
        int ga = Math.round(135f * lowFactor * sunAlpha);
        float gr = spanW * 0.44f;
        Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
        gp.setShader(new RadialGradient(
                sunX, horizonY, gr,
                (ga << 24) | 0xFF964F,
                0x00000000,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(l, horizonY - gr, r, horizonY + gr * 0.4f, gp);
    }

    private static boolean isSoftMedia(int id) {
        return id == ArtStyle.WATERCOLOR || id == ArtStyle.PASTEL || id == ArtStyle.SOFT_ILLUSTRATION
                || id == ArtStyle.AIRBRUSH || id == ArtStyle.TEMPERA;
    }

    private static boolean isPainterlyMedia(int id) {
        return id == ArtStyle.ACRYLIC || id == ArtStyle.GOUACHE || id == ArtStyle.ACRYLIC_GOUACHE
                || id == ArtStyle.ENCAUSTIC || id == ArtStyle.FRESCO || id == ArtStyle.CASEIN
                || id == ArtStyle.ILLUSTRATION || id == ArtStyle.ART_NOUVEAU;
    }

    private static void drawStarburst(Canvas canvas, float cx, float cy, float r, int points, int color) {
        Path p = new Path();
        for (int i = 0; i < points * 2; i++) {
            double a = (i * Math.PI) / points - Math.PI / 2.0;
            float rad = (i % 2 == 0) ? r : r * 0.44f;
            float x = cx + (float) Math.cos(a) * rad, y = cy + (float) Math.sin(a) * rad;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setStyle(Paint.Style.FILL); fill.setColor(color);
        canvas.drawPath(p, fill);
    }

    private static Bitmap getCloudNoise() {
        if (cachedCloudNoise != null && !cachedCloudNoise.isRecycled()) return cachedCloudNoise;
        int w = 96, h = 64;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float n = fbm(x * 0.08f, y * 0.10f);
                int v = Math.max(0, Math.min(255, Math.round(n * 255f)));
                px[y * w + x] = (0xFF << 24) | (v << 16) | (v << 8) | v;
            }
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h);
        cachedCloudNoise = bmp;
        return bmp;
    }

    private static Bitmap getBrushTexture() {
        if (cachedBrushTexture != null && !cachedBrushTexture.isRecycled()) return cachedBrushTexture;
        int w = 128, h = 96;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF808080);
        Random r = new Random(1903L);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 160; i++) {
            float x = r.nextFloat() * w;
            float y = r.nextFloat() * h;
            float len = 10f + r.nextFloat() * 24f;
            float ang = (r.nextFloat() - 0.5f) * 0.45f;
            int shade = 95 + r.nextInt(70);
            p.setColor((0x66 << 24) | (shade << 16) | (shade << 8) | shade);
            p.setStrokeWidth(1.5f + r.nextFloat() * 4.5f);
            c.drawLine(x - len / 2f, y - len * ang, x + len / 2f, y + len * ang, p);
        }
        cachedBrushTexture = bmp;
        return bmp;
    }

    private static Bitmap getPaperGrain() {
        if (cachedPaperGrain != null && !cachedPaperGrain.isRecycled()) return cachedPaperGrain;
        int w = 128, h = 128;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] px = new int[w * h];
        Random r = new Random(7741L);
        for (int i = 0; i < px.length; i++) {
            int v = 108 + r.nextInt(40);
            px[i] = (0xFF << 24) | (v << 16) | (v << 8) | v;
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h);
        cachedPaperGrain = bmp;
        return bmp;
    }

    private static float hash2(int x, int y) {
        int n = x * 374761393 + y * 668265263;
        n = (n ^ (n >> 13)) * 1274126177;
        return ((n ^ (n >> 16)) & 0xFFFF) / 65535f;
    }

    private static float smoothNoise(float x, float y) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        float fx = x - ix, fy = y - iy;
        fx = fx * fx * (3f - 2f * fx);
        fy = fy * fy * (3f - 2f * fy);
        float a = hash2(ix, iy);
        float b = hash2(ix + 1, iy);
        float c = hash2(ix, iy + 1);
        float d = hash2(ix + 1, iy + 1);
        return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy;
    }

    private static float fbm(float x, float y) {
        return 0.50f * smoothNoise(x, y)
                + 0.28f * smoothNoise(x * 2.0f, y * 2.0f)
                + 0.14f * smoothNoise(x * 4.0f, y * 4.0f)
                + 0.08f * smoothNoise(x * 8.0f, y * 8.0f);
    }

    private static int blend(int c0, int c1, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return Color.rgb(
                Math.round(Color.red(c0) * (1f - t) + Color.red(c1) * t),
                Math.round(Color.green(c0) * (1f - t) + Color.green(c1) * t),
                Math.round(Color.blue(c0) * (1f - t) + Color.blue(c1) * t)
        );
    }
}
