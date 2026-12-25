package com.moontime.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;

/**
 * Specification-accurate 2:1 City Sky & Clock renderer:
 * - Layer 0: Dynamic city scenery (Mumbai Marine Drive w/ palms & Arabian Sea,
 *            New York w/ Central Park, Tokyo w/ Tower & Mt. Fuji, London w/ Big Ben & Thames Bridge,
 *            Paris w/ Eiffel Tower & Seine, Sydney w/ Opera House & Harbour Bridge)
 * - Layer 1: Time-of-day sky & dynamic celestial Sun/Moon node (sunrise..sunset arc)
 * - Layer 2: Glassmorphic legibility overlay scrim
 * - Layer 3: Foreground UI typography & chrome:
 *            Top-left: "10:14 AM" + "Thursday, Dec 24"
 *            Top-right: Weather/Temp pill ("☀ 28°C · Clear")
 *            Bottom-left: "Mumbai • Marine Drive" + "Warm & Sunny • Clear"
 *            Bottom-right: Circular Refresh (↻) & Settings (⚙) glassmorphic buttons
 */
public final class CitySkyRenderer {
    private CitySkyRenderer() {}

    public static Bitmap render(
            Context ctx,
            int w,
            int h,
            long timeMillis,
            int cityId,
            int themeId,
            WeatherService.Data weather,
            String weatherOverride,
            boolean fahrenheit,
            float hourOverride,
            float animPhase
    ) {
        CityPreset city = CityPreset.get(cityId);
        SkylineTheme theme = SkylineTheme.get(themeId);
        String cond = (weatherOverride != null && !weatherOverride.isEmpty() && !"Auto".equals(weatherOverride))
                ? weatherOverride : weather.condition;
        float hour = (hourOverride >= 0f) ? (((hourOverride % 24f) + 24f) % 24f)
                : WeatherService.getCityLocalHour(city, timeMillis);
        String stateLabel = WeatherService.resolveDayStateLabel(hour, cond);
        boolean isNight = "Night".equals(stateLabel);
        boolean isOvercast = "Overcast".equals(stateLabel);
        boolean isGolden = "Golden Hour".equals(stateLabel);
        boolean isSunrise = "Sunrise".equals(stateLabel);

        // Realistic Sun & Moon rise/set arcs extending slightly below the horizon (-0.08..1.08)
        float rise = weather.sunriseHour;
        float set = weather.sunsetHour;
        if (set <= rise + 1f) { rise = 6.5f; set = 18.0f; }
        boolean sunUp = (hour >= rise && hour < set);
        float daySpan = Math.max(1f, set - rise);
        float nightSpan = Math.max(1f, (24f - set) + rise);

        float sunProg = (hour - rise) / daySpan;
        float sunElev = (sunProg >= -0.09f && sunProg <= 1.09f)
                ? (float) Math.sin(Math.PI * (1.0 - sunProg)) : -1f;
        float sunAlpha = clamp01((sunElev + 0.16f) / 0.24f);

        float moonElapsed = (hour >= set - 1.5f) ? (hour - set) : ((24f - set) + hour);
        float moonProg = moonElapsed / nightSpan;
        float moonElev = (moonProg >= -0.09f && moonProg <= 1.09f)
                ? (float) Math.sin(Math.PI * (1.0 - moonProg)) : -1f;
        float moonAlpha = clamp01((moonElev + 0.14f) / 0.24f) * (1f - 0.60f * clamp01(sunElev * 1.8f));

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        // 28dp-equivalent corner radius (~16% of height on 2:1 card, or theme override)
        float cr = (theme.id == SkylineTheme.WIN95) ? 4f : Math.max(h * 0.14f, h * theme.radiusRatio);
        RectF card = new RectF(2f, 2f, w - 2f, h - 2f);
        Path clip = new Path();
        clip.addRoundRect(card, cr, cr, Path.Direction.CW);

        c.save();
        c.clipPath(clip);

        float contentTop = (theme.id == SkylineTheme.WIN95) ? h * 0.145f : 0f;
        float groundY = (city.id == CityPreset.MUMBAI || city.id == CityPreset.SYDNEY
                || city.id == CityPreset.LONDON || city.id == CityPreset.PARIS) ? h * 0.78f : h * 0.88f;

        // Layer 1 (sky) behind Layer 0 (skyline)
        drawThemedSky(c, theme, w, h, contentTop, stateLabel, cond, isNight, isOvercast, isGolden, isSunrise, animPhase);

        // Horizon arc anchored behind the skyline so Sun/Moon genuinely rise & set behind buildings
        float arcCx = w * 0.62f;
        float arcCy = groundY + h * 0.03f;
        float arcRx = w * 0.25f;
        float arcRy = groundY * 0.76f;

        if (sunAlpha > 0.02f) {
            double sunAng = Math.PI * (1.0 - sunProg);
            float sx = arcCx + (float) Math.cos(sunAng) * arcRx;
            float sy = arcCy - (float) Math.sin(sunAng) * arcRy;
            float horizonFactor = 1f - clamp01(sunElev * 2.2f);
            // Warm atmospheric solar scatter along horizon at sunrise & sunset
            if (horizonFactor > 0.05f && theme.id != SkylineTheme.TEENAGE_ENG
                    && theme.id != SkylineTheme.BRAUN && theme.id != SkylineTheme.WIN95
                    && theme.id != SkylineTheme.CHARCOAL) {
                Paint hg = new Paint(Paint.ANTI_ALIAS_FLAG);
                int ha = Math.round(95f * sunAlpha * horizonFactor);
                hg.setShader(new RadialGradient(sx, Math.min(groundY, sy), h * 0.55f,
                        (ha << 24) | 0xFFAA4A, 0x00000000, Shader.TileMode.CLAMP));
                c.drawCircle(sx, Math.min(groundY, sy), h * 0.55f, hg);
            }
            int sa = c.saveLayerAlpha(0f, 0f, w, h, Math.round(sunAlpha * 255f));
            float refractScale = 1f + 0.24f * horizonFactor;
            c.save();
            c.translate(sx, sy);
            c.scale(refractScale, refractScale);
            c.translate(-sx, -sy);
            drawThemedCelestial(ctx, c, theme, sx, sy, w, h, timeMillis, true, isGolden || isSunrise || horizonFactor > 0.45f, animPhase);
            c.restore();
            c.restoreToCount(sa);
        }

        if (moonAlpha > 0.02f) {
            double moonAng = Math.PI * (1.0 - moonProg);
            float mx = arcCx + (float) Math.cos(moonAng) * arcRx;
            float my = arcCy - (float) Math.sin(moonAng) * arcRy;
            int ma = c.saveLayerAlpha(0f, 0f, w, h, Math.round(moonAlpha * 255f));
            drawThemedCelestial(ctx, c, theme, mx, my, w, h, timeMillis, false, false, animPhase);
            c.restoreToCount(ma);
        }

        // Layer 0: Detailed City Scenery foreground
        drawCitySkyline(c, city, theme, cond, w, h, contentTop, isNight, isOvercast, isGolden, isSunrise, animPhase);

        // Theme special foreground effects (Cyberpunk grid, Ukiyo-e Great Wave, Braun dials, etc.)
        drawThemeForeground(c, theme, w, h, contentTop, isNight, animPhase);

        // Multi-weather environmental layering (Monsoon rain, Thunderstorm lightning, Overcast fog, Snow)
        drawWeatherOverlay(c, theme, cond, w, h, contentTop, isNight, animPhase);

        // Layer 2: Glassmorphic legibility scrim (top-left & bottom-left)
        Paint scrim = new Paint(Paint.ANTI_ALIAS_FLAG);
        scrim.setShader(new LinearGradient(0f, 0f, w * 0.56f, 0f,
                new int[]{theme.scrimColor, (theme.scrimColor & 0x00FFFFFF) | 0x26000000, 0x00000000},
                new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0f, contentTop, w, h, scrim);

        // Layer 3: Foreground UI Typography + Top-right Weather Pill + Bottom-right Action Buttons
        drawForegroundTextAndChrome(ctx, c, city, theme, weather, cond, stateLabel,
                fahrenheit, timeMillis, sunUp, w, h, contentTop, isNight);

        c.restore();

        drawCardBorder(c, card, cr, theme, w, h);
        return bmp;
    }

    private static void drawThemedSky(
            Canvas c, SkylineTheme t, int w, int h, float top,
            String stateLabel, String cond, boolean isNight, boolean isOvercast, boolean isGolden, boolean isSunrise,
            float animPhase
    ) {
        int c0, c1, c2;
        if (isNight) {
            c0 = 0xFF091124; c1 = 0xFF152544; c2 = 0xFF283D66;
        } else if (WeatherService.COND_STORMY.equals(cond)) {
            c0 = 0xFF1D1B30; c1 = 0xFF393654; c2 = 0xFF5D5978;
        } else if (isOvercast || WeatherService.COND_RAINY.equals(cond)) {
            c0 = 0xFF475461; c1 = 0xFF6B7987; c2 = 0xFFA2AFB8;
        } else if (WeatherService.COND_SNOWY.equals(cond)) {
            c0 = 0xFF4E6885; c1 = 0xFF7D98B3; c2 = 0xFFBCCDD9;
        } else if (isGolden) {
            c0 = 0xFF4A426E; c1 = 0xFFD67E58; c2 = 0xFFFAD189;
        } else if (isSunrise) {
            c0 = 0xFF5D89BC; c1 = 0xFFD8B09E; c2 = 0xFFFFE4B5;
        } else {
            c0 = 0xFF277FD4; c1 = 0xFF68B6EB; c2 = 0xFFCDEAF9;
        }

        switch (t.id) {
            case SkylineTheme.TEENAGE_ENG:
                c0 = 0xFFE6E6E2; c1 = 0xFFE9E9E5; c2 = 0xFFDCDCD6; break;
            case SkylineTheme.BRAUN:
                c0 = 0xFFF4F3ED; c1 = 0xFFF0EFE8; c2 = 0xFFE6E4DB; break;
            case SkylineTheme.WIN95:
                c0 = 0xFFA8BACF; c1 = 0xFFCCD8E6; c2 = 0xFFECEFF4; break;
            case SkylineTheme.CYBERPUNK:
                c0 = 0xFF11062B; c1 = 0xFF4D115C; c2 = 0xFFFF2E93; break;
            case SkylineTheme.GLASSMORPHISM:
                c0 = 0xFF172133; c1 = 0xFF29384F; c2 = 0xFF3E4E66; break;
            case SkylineTheme.CLAYMATION:
                c0 = isNight ? 0xFF283A52 : 0xFF6FAFD1;
                c1 = isNight ? 0xFF3E5673 : 0xFF9ACCE0;
                c2 = isNight ? 0xFF677B91 : 0xFFD8E8EE; break;
            case SkylineTheme.FUNKO_POP:
                c0 = isNight ? 0xFF1E325C : 0xFF5BB3E8;
                c1 = isNight ? 0xFF335085 : 0xFF9AD4F5;
                c2 = isNight ? 0xFF5472A6 : 0xFFDFF1FC; break;
            case SkylineTheme.PAPERCRAFT:
                c0 = isNight ? 0xFF1F3042 : 0xFF7EB2C2;
                c1 = isNight ? 0xFF354A5E : 0xFFB4D0D4;
                c2 = isNight ? 0xFF5C6C7D : 0xFFEAE3D2; break;
            case SkylineTheme.PIXEL_ART:
                c0 = 0xFF3579D6; c1 = 0xFF6BB5F0; c2 = 0xFFC2E5FC; break;
            case SkylineTheme.PLUSH_FELT:
                c0 = isNight ? 0xFF2E3852 : 0xFFEDE0C8;
                c1 = isNight ? 0xFF475470 : 0xFFF4E9D4;
                c2 = isNight ? 0xFF6B718A : 0xFFF9F2E4; break;
            case SkylineTheme.STUDIO_GHIBLI:
                c0 = isNight ? 0xFF13244A : 0xFF2E85D4;
                c1 = isNight ? 0xFF284375 : 0xFF74BEEB;
                c2 = isNight ? 0xFF4F6A96 : 0xFFD9F0FA; break;
            case SkylineTheme.SPIDER_VERSE:
                c0 = 0xFF11193B; c1 = 0xFF009BE0; c2 = 0xFFFF2478; break;
            case SkylineTheme.CUPHEAD:
                c0 = 0xFFCDB994; c1 = 0xFFE3D3B3; c2 = 0xFFF2E6CC; break;
            case SkylineTheme.UKIYO_E:
                c0 = 0xFFEBDFC3; c1 = 0xFFF3E9D2; c2 = 0xFFE0E5DF; break;
            case SkylineTheme.LOW_POLY:
                c0 = isNight ? 0xFF1B2B45 : 0xFF7CA7C7;
                c1 = isNight ? 0xFF2E4566 : 0xFFAECBE0;
                c2 = isNight ? 0xFF4D6682 : 0xFFE4EDF2; break;
            case SkylineTheme.WATERCOLOR:
                c0 = 0xFFFDFCF9; c1 = 0xFFF7F9FB; c2 = 0xFFFCFBF8; break;
            case SkylineTheme.IMPASTO:
                c0 = isNight ? 0xFF102247 : 0xFF29659E;
                c1 = isNight ? 0xFF244982 : 0xFF6BA6CC;
                c2 = isNight ? 0xFF5D78A3 : 0xFFECD084; break;
            case SkylineTheme.CHARCOAL:
                c0 = 0xFFF0EFEA; c1 = 0xFFF6F5F1; c2 = 0xFFFCFCFA; break;
            case SkylineTheme.STAINED_GLASS:
                c0 = 0xFF1D4E9E; c1 = 0xFF9C2E7B; c2 = 0xFFF29D35; break;
            case SkylineTheme.ART_NOUVEAU:
                c0 = 0xFFE8D8B3; c1 = 0xFFF3E7CA; c2 = 0xFFFAF2DF; break;
            default:
                break;
        }

        Paint sky = new Paint(Paint.ANTI_ALIAS_FLAG);
        sky.setShader(new LinearGradient(0f, top, 0f, h, new int[]{c0, c1, c2},
                new float[]{0f, 0.56f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0f, top, w, h, sky);

        Random rnd = new Random(t.id * 401L + 19L);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        if (t.id == SkylineTheme.TEENAGE_ENG) {
            p.setColor(0x14000000);
            float gs = Math.max(16f, w / 30f);
            for (float x = gs; x < w; x += gs) c.drawLine(x, top, x, h, p);
            for (float y = top + gs; y < h; y += gs) c.drawLine(0f, y, w, y, p);
        } else if (t.id == SkylineTheme.PIXEL_ART) {
            drawPixelCloud(c, w * 0.45f, h * 0.24f, h * 0.055f);
            drawPixelCloud(c, w * 0.72f, h * 0.19f, h * 0.045f);
        } else if (t.id == SkylineTheme.SPIDER_VERSE) {
            p.setColor(0x2EFFFFFF);
            float g = 13f;
            for (float y = top + g; y < h * 0.85f; y += g) {
                float ox = (((int) (y / g)) % 2 == 0) ? 0f : g * 0.5f;
                for (float x = ox; x < w; x += g) c.drawCircle(x, y, 2.2f, p);
            }
            p.setColor(0x2BFFE600);
            for (int i = 0; i < 6; i++) {
                Path ray = new Path();
                float ax = w * 0.78f, ay = h * 0.42f;
                double a = i * (Math.PI / 3.0) + 0.15;
                ray.moveTo(ax, ay);
                ray.lineTo(ax + (float) Math.cos(a - 0.11) * w, ay + (float) Math.sin(a - 0.11) * w);
                ray.lineTo(ax + (float) Math.cos(a + 0.11) * w, ay + (float) Math.sin(a + 0.11) * w);
                ray.close();
                c.drawPath(ray, p);
            }
        } else if (t.id == SkylineTheme.WATERCOLOR) {
            for (int i = 0; i < 12; i++) {
                float bx = w * (0.25f + rnd.nextFloat() * 0.75f);
                float by = top + rnd.nextFloat() * h * 0.65f;
                float br = w * (0.10f + rnd.nextFloat() * 0.18f);
                int col = (i % 3 == 0) ? 0x386CB0D9 : (i % 3 == 1 ? 0x38F4B86E : 0x289DC9BA);
                p.setShader(new RadialGradient(bx, by, br, col, 0x00000000, Shader.TileMode.CLAMP));
                c.drawCircle(bx, by, br, p);
            }
            p.setShader(null);
        } else if (t.id == SkylineTheme.IMPASTO) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < 48; i++) {
                float sx = rnd.nextFloat() * w, sy = top + rnd.nextFloat() * h * 0.72f;
                float len = w * (0.055f + rnd.nextFloat() * 0.095f);
                p.setStrokeWidth(4.5f + rnd.nextFloat() * 6f);
                p.setColor(i % 3 == 0 ? 0x44FFF0AD : (i % 3 == 1 ? 0x3885BEEB : 0x301B3B70));
                c.drawArc(new RectF(sx - len, sy - len * 0.45f, sx + len, sy + len * 0.45f),
                        rnd.nextFloat() * 180f, 85f + rnd.nextFloat() * 75f, false, p);
            }
        } else if (t.id == SkylineTheme.CHARCOAL) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.3f); p.setColor(0x1E262624);
            for (int i = 0; i < 54; i++) {
                float x = rnd.nextFloat() * w, y = top + rnd.nextFloat() * h * 0.72f;
                c.drawLine(x, y, x + w * 0.09f, y - h * 0.07f, p);
            }
        } else if (t.id == SkylineTheme.STAINED_GLASS) {
            int[] cols = {0xBB2563EB, 0xBB9333EA, 0xBBD946EF, 0xBBF59E0B, 0xBB14B8A6, 0xBBEF4444};
            p.setStyle(Paint.Style.FILL);
            Paint lead = new Paint(Paint.ANTI_ALIAS_FLAG);
            lead.setStyle(Paint.Style.STROKE); lead.setStrokeWidth(3.6f); lead.setColor(0xFF0E0F14);
            float cw = w / 8f, ch = h / 4f;
            for (int gy = 0; gy < 4; gy++) {
                for (int gx = 0; gx < 8; gx++) {
                    p.setColor(cols[(gx * 3 + gy * 5) % cols.length]);
                    RectF tile = new RectF(gx * cw, top + gy * ch, (gx + 1) * cw, top + (gy + 1) * ch);
                    c.drawRect(tile, p);
                    c.drawRect(tile, lead);
                }
            }
        } else if (t.id == SkylineTheme.LOW_POLY) {
            p.setStyle(Paint.Style.FILL);
            float step = w / 6f;
            for (int i = 0; i < 6; i++) {
                Path tri = new Path();
                tri.moveTo(i * step, top);
                tri.lineTo((i + 1) * step, top + (i % 2 == 0 ? h * 0.45f : h * 0.25f));
                tri.lineTo(i * step, top + h * 0.65f);
                tri.close();
                p.setColor(i % 2 == 0 ? 0x1AFFFFFF : 0x16000000);
                c.drawPath(tri, p);
            }
            drawLowPolyCloud(c, w * 0.50f, h * 0.24f, h * 0.085f);
            drawLowPolyCloud(c, w * 0.88f, h * 0.20f, h * 0.070f);
        } else if (t.id == SkylineTheme.CLAYMATION) {
            drawPuffyCloud(c, w * 0.48f, h * 0.24f, h * 0.085f, 0xFFF2F6F8, 0x2A000000);
            drawPuffyCloud(c, w * 0.67f, h * 0.19f, h * 0.075f, 0xFFF2F6F8, 0x2A000000);
        } else if (t.id == SkylineTheme.FUNKO_POP) {
            drawPuffyCloud(c, w * 0.52f, h * 0.22f, h * 0.085f, 0xFFFFFFFF, 0x1E000000);
            drawPuffyCloud(c, w * 0.72f, h * 0.28f, h * 0.070f, 0xFFFFFFFF, 0x1E000000);
        } else if (t.id == SkylineTheme.PAPERCRAFT) {
            drawPuffyCloud(c, w * 0.56f, h * 0.20f, h * 0.075f, 0xFFFBF8F0, 0x36000000);
            drawPuffyCloud(c, w * 0.88f, h * 0.26f, h * 0.068f, 0xFFFBF8F0, 0x36000000);
        } else if (t.id == SkylineTheme.PLUSH_FELT) {
            drawPuffyCloud(c, w * 0.49f, h * 0.24f, h * 0.082f, 0xFFFCF7EE, 0x225E4A35);
            drawPuffyCloud(c, w * 0.68f, h * 0.18f, h * 0.068f, 0xFFFCF7EE, 0x225E4A35);
        } else if (t.id == SkylineTheme.STUDIO_GHIBLI) {
            if (!isNight && !isOvercast) {
                DayCycle.State ds = DayCycle.sample(12.5f);
                SkyPainter.drawPainterlyClouds(c, ArtStyle.ANIME_HOME, w * 0.36f, top, w, h * 0.86f, ds, w * 0.72f, h * 0.24f, 0.75f, 0.96f, true, animPhase);
            }
        }

        if (t.id == SkylineTheme.CUPHEAD) {
            p.setShader(new RadialGradient(w * 0.5f, h * 0.5f, w * 0.65f,
                    0x00000000, 0x552B1E12, Shader.TileMode.CLAMP));
            c.drawRect(0f, top, w, h, p);
            p.setShader(null);
        }
        if (t.id == SkylineTheme.CYBERPUNK) {
            Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
            st.setColor(0xDDFFFFFF); st.setStrokeWidth(2.4f); st.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(w * 0.93f, h * 0.14f, w * 0.84f, h * 0.24f, st);
        }

        if (isNight && !WeatherService.COND_OVERCAST.equals(cond)
                && t.id != SkylineTheme.TEENAGE_ENG && t.id != SkylineTheme.BRAUN
                && t.id != SkylineTheme.WIN95 && t.id != SkylineTheme.WATERCOLOR
                && t.id != SkylineTheme.CHARCOAL && t.id != SkylineTheme.CUPHEAD) {
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            for (int i = 0; i < 24; i++) {
                float sx = w * (0.28f + rnd.nextFloat() * 0.70f);
                float sy = top + h * (0.06f + rnd.nextFloat() * 0.44f);
                float tw = 0.55f + 0.45f * (float) Math.sin(animPhase * 1.4f + i);
                sp.setColor((Math.round(215f * tw) << 24) | 0xFFF5D8);
                c.drawCircle(sx, sy, 1.2f + rnd.nextFloat() * 1.8f, sp);
            }
        }
    }

    private static void drawPixelCloud(Canvas c, float cx, float cy, float ps) {
        Paint p = new Paint();
        p.setColor(0xEEFFFFFF);
        c.drawRect(cx - ps * 2, cy - ps, cx + ps * 2, cy + ps, p);
        c.drawRect(cx - ps, cy - ps * 2, cx + ps, cy + ps, p);
        c.drawRect(cx - ps * 3, cy, cx + ps * 3, cy + ps, p);
    }

    private static void drawPuffyCloud(Canvas c, float cx, float cy, float r, int fillCol, int shadowCol) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(shadowCol);
        c.drawCircle(cx + 3f, cy + 4f, r, p);
        c.drawCircle(cx - r * 0.72f + 3f, cy + r * 0.22f + 4f, r * 0.72f, p);
        c.drawCircle(cx + r * 0.75f + 3f, cy + r * 0.25f + 4f, r * 0.66f, p);

        p.setColor(fillCol);
        c.drawCircle(cx, cy, r, p);
        c.drawCircle(cx - r * 0.72f, cy + r * 0.22f, r * 0.72f, p);
        c.drawCircle(cx + r * 0.75f, cy + r * 0.25f, r * 0.66f, p);
    }

    private static void drawLowPolyCloud(Canvas c, float cx, float cy, float r) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path p1 = new Path();
        p1.moveTo(cx - r * 1.3f, cy + r * 0.4f);
        p1.lineTo(cx - r * 0.2f, cy - r * 0.7f);
        p1.lineTo(cx + r * 0.4f, cy + r * 0.4f);
        p1.close();
        p.setColor(0xFFF6FAFC);
        c.drawPath(p1, p);

        Path p2 = new Path();
        p2.moveTo(cx - r * 0.2f, cy - r * 0.7f);
        p2.lineTo(cx + r * 1.2f, cy + r * 0.4f);
        p2.lineTo(cx + r * 0.4f, cy + r * 0.4f);
        p2.close();
        p.setColor(0xFFD5E2EC);
        c.drawPath(p2, p);
    }

    private static void drawThemedCelestial(
            Context ctx, Canvas c, SkylineTheme t,
            float bx, float by, int w, int h, long timeMillis,
            boolean sunUp, boolean warmLow, float animPhase
    ) {
        float r = h * 0.095f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        if (t.id == SkylineTheme.TEENAGE_ENG) {
            // TE orange rotary dial top-right (matching image_2.png)
            float dx = w * 0.87f, dy = h * 0.26f, dr = h * 0.13f;
            p.setColor(0xFFFF5A1F); c.drawCircle(dx, dy, dr, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.8f); p.setColor(0xFF1A1B1E);
            c.drawCircle(dx, dy, dr, p);
            p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(dx, dy, dx + dr * 0.52f, dy - dr * 0.45f, p);
            return;
        }
        if (t.id == SkylineTheme.BRAUN) {
            // Dual Braun hardware dials on right (dark top dial + white/silver bottom dial w/ red dot)
            float dx = w * 0.87f, dr = h * 0.115f;
            p.setColor(0xFF2D2E30); c.drawCircle(dx, h * 0.25f, dr, p);
            p.setColor(0xFFEAE8DF); c.drawCircle(dx, h * 0.66f, dr * 1.15f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(0xFF9C9A90);
            c.drawCircle(dx, h * 0.66f, dr * 1.15f, p);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFFF5A1F);
            c.drawCircle(dx + dr * 0.45f, h * 0.62f, dr * 0.16f, p);
            return;
        }
        if (t.id == SkylineTheme.CYBERPUNK) {
            float sx = w * 0.62f, sy = h * 0.54f, sr = h * 0.23f;
            if (sunUp) {
                p.setShader(new LinearGradient(sx, sy - sr, sx, sy + sr,
                        new int[]{0xFFFFE53B, 0xFFFF6A00, 0xFFFF1E8E}, null, Shader.TileMode.CLAMP));
                c.drawCircle(sx, sy, sr, p);
                p.setShader(null);
                p.setColor(0xFF3E1050);
                for (int i = 0; i < 5; i++) {
                    float ly = sy + sr * (0.10f + i * 0.16f);
                    c.drawRect(sx - sr, ly, sx + sr, ly + (2f + i * 2.2f), p);
                }
            } else {
                p.setColor(0xFF00F0FF); c.drawCircle(sx, sy, sr * 0.85f, p);
                p.setColor(0xFF280A40); c.drawCircle(sx + sr * 0.32f, sy - sr * 0.15f, sr * 0.72f, p);
            }
            return;
        }
        if (t.id == SkylineTheme.WIN95) {
            p.setColor(sunUp ? 0xFFFFD84D : 0xFFE8EEF5);
            c.drawCircle(bx, by, r * 0.85f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(0xFF404040);
            c.drawCircle(bx, by, r * 0.85f, p);
            return;
        }
        if (t.id == SkylineTheme.GLASSMORPHISM) {
            int core = sunUp ? 0xFFFFDDA1 : 0xFFCFE3FF;
            p.setShader(new RadialGradient(bx, by, r * 2.3f,
                    new int[]{core, (0x77 << 24) | (core & 0x00FFFFFF), 0x00000000},
                    new float[]{0f, 0.38f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(bx, by, r * 2.3f, p);
            return;
        }
        if (t.id == SkylineTheme.CLAYMATION) {
            if (sunUp) drawRayedSun(c, bx, by, r, 10, 0xFFF4B942, 0xFFD99426, 0x33000000, false);
            else drawSculptedMoon(c, bx, by, r, 0xFFF0E6C8, 0xFF283A52, true);
            return;
        }
        if (t.id == SkylineTheme.FUNKO_POP) {
            if (sunUp) drawRayedSun(c, bx, by, r, 10, 0xFFFFC933, 0xFFE89B1E, 0x22000000, true);
            else drawSculptedMoon(c, bx, by, r, 0xFFFFF2B2, 0xFF1E325C, true);
            return;
        }
        if (t.id == SkylineTheme.PAPERCRAFT) {
            p.setColor(0x36000000);
            c.drawCircle(bx + 4f, by + 5f, r * 0.95f, p);
            p.setColor(sunUp ? 0xFFF6D37A : 0xFFF4EFE4);
            c.drawArc(new RectF(bx - r * 0.95f, by - r * 0.95f, bx + r * 0.95f, by + r * 0.95f), 90f, 180f, true, p);
            p.setColor(sunUp ? 0xFFE4AA44 : 0xFFD5CFC2);
            c.drawArc(new RectF(bx - r * 0.95f, by - r * 0.95f, bx + r * 0.95f, by + r * 0.95f), -90f, 180f, true, p);
            return;
        }
        if (t.id == SkylineTheme.PIXEL_ART) {
            float ps = Math.max(4f, r * 0.35f);
            p.setColor(sunUp ? 0xFFFFDF59 : 0xFFFFF0A8);
            c.drawRect(bx - ps * 2, by - ps * 3, bx + ps * 2, by + ps * 3, p);
            c.drawRect(bx - ps * 3, by - ps * 2, bx + ps * 3, by + ps * 2, p);
            return;
        }
        if (t.id == SkylineTheme.PLUSH_FELT) {
            if (sunUp) {
                drawRayedSun(c, bx, by, r * 1.05f, 12, 0xFFF7C948, 0xFFD49A2A, 0x265E4A35, false);
                Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
                st.setStyle(Paint.Style.STROKE); st.setStrokeWidth(2f); st.setColor(0x888B5E14);
                st.setPathEffect(new DashPathEffect(new float[]{5f, 4f}, 0f));
                c.drawCircle(bx, by, r * 0.72f, st);
            } else {
                drawSculptedMoon(c, bx, by, r, 0xFFFCF3D9, 0xFF2E3852, false);
            }
            return;
        }
        if (t.id == SkylineTheme.SPIDER_VERSE) {
            p.setColor(sunUp ? 0xFFFFE600 : 0xFF5CF2FF); c.drawCircle(bx, by, r, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.5f); p.setColor(0xFF0A0A0D);
            c.drawCircle(bx, by, r, p);
            return;
        }
        if (t.id == SkylineTheme.CUPHEAD) {
            p.setColor(sunUp ? 0xFFE3B963 : 0xFFF5EBCE); c.drawCircle(bx, by, r * 0.9f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f); p.setColor(0xFF2C2017);
            c.drawCircle(bx, by, r * 0.9f, p);
            return;
        }
        if (t.id == SkylineTheme.UKIYO_E) {
            p.setColor(sunUp ? 0xFFD96443 : 0xFFF8F0D8); c.drawCircle(bx, by, r * 1.05f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(0x662B3F5E);
            c.drawCircle(bx, by, r * 1.05f, p);
            return;
        }
        if (t.id == SkylineTheme.LOW_POLY) {
            int base = sunUp ? 0xFFF4B942 : 0xFFE8EEF5;
            for (int i = 0; i < 8; i++) {
                double a0 = i * Math.PI / 4.0;
                double a1 = (i + 1) * Math.PI / 4.0;
                Path tri = new Path();
                tri.moveTo(bx, by);
                tri.lineTo(bx + (float) Math.cos(a0) * r, by + (float) Math.sin(a0) * r);
                tri.lineTo(bx + (float) Math.cos(a1) * r, by + (float) Math.sin(a1) * r);
                tri.close();
                p.setColor(blend(base, i % 2 == 0 ? 0xFFFFFFFF : 0xFF000000, i % 2 == 0 ? 0.18f : 0.12f));
                c.drawPath(tri, p);
            }
            return;
        }
        if (t.id == SkylineTheme.WATERCOLOR) {
            int col = sunUp ? 0x77F5B461 : 0x554E6B8F;
            p.setShader(new RadialGradient(bx, by, r * 1.8f, col, 0x00000000, Shader.TileMode.CLAMP));
            c.drawCircle(bx, by, r * 1.8f, p);
            return;
        }
        if (t.id == SkylineTheme.IMPASTO) {
            p.setColor(sunUp ? 0xFFFFD84D : 0xFFFFF2B2); c.drawCircle(bx, by, r * 0.9f, p);
            Paint sw = new Paint(Paint.ANTI_ALIAS_FLAG);
            sw.setStyle(Paint.Style.STROKE); sw.setStrokeCap(Paint.Cap.ROUND); sw.setStrokeWidth(4.5f);
            sw.setColor(0x99FFE680);
            c.drawArc(new RectF(bx - r * 1.5f, by - r * 1.5f, bx + r * 1.5f, by + r * 1.5f), 20f, 120f, false, sw);
            c.drawArc(new RectF(bx - r * 1.5f, by - r * 1.5f, bx + r * 1.5f, by + r * 1.5f), 190f, 130f, false, sw);
            return;
        }
        if (t.id == SkylineTheme.CHARCOAL) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(0x992C2C2A);
            c.drawCircle(bx, by, r * 0.85f, p);
            c.drawCircle(bx + 1.5f, by - 1.5f, r * 0.92f, p);
            return;
        }
        if (t.id == SkylineTheme.STAINED_GLASS) {
            p.setColor(sunUp ? 0xFFFACC15 : 0xFF93C5FD); c.drawCircle(bx, by, r, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f); p.setColor(0xFF0E0F14);
            c.drawCircle(bx, by, r, p);
            return;
        }
        if (t.id == SkylineTheme.ART_NOUVEAU) {
            p.setColor(0xFFF8EBC7); c.drawCircle(bx, by, r * 0.9f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(0xFFC59B43);
            c.drawCircle(bx, by, r * 0.9f, p);
            c.drawCircle(bx, by, r * 1.25f, p);
            return;
        }

        // Studio Ghibli / photorealistic sky sun or crisp crescent moon
        if (sunUp) {
            SkyPainter.drawAtmosphericSun(c, ArtStyle.ANIME_HOME, bx, by, h * 1.05f,
                    warmLow ? 0.18f : 0.72f, 1.0f, animPhase, true, !t.isLightCard);
        } else {
            p.setShader(new RadialGradient(bx, by, r * 2.5f, 0x55CFE3FF, 0x00000000, Shader.TileMode.CLAMP));
            c.drawCircle(bx, by, r * 2.5f, p);
            p.setShader(null);
            int md = Math.round(r * 2.1f);
            Bitmap realMoon = ArtworkSceneRenderer.renderRealMoon(ctx, timeMillis, md, true);
            c.drawBitmap(realMoon, bx - md / 2f, by - md / 2f, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
            realMoon.recycle();
        }
    }

    private static void drawRayedSun(
            Canvas c, float cx, float cy, float r, int rays,
            int fillCol, int rayCol, int shadowCol, boolean glossy
    ) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < rays; i++) {
            double a = i * (2.0 * Math.PI / rays);
            Path tri = new Path();
            tri.moveTo(cx + (float) Math.cos(a) * r * 1.48f, cy + (float) Math.sin(a) * r * 1.48f);
            tri.lineTo(cx + (float) Math.cos(a - 0.22) * r * 0.85f, cy + (float) Math.sin(a - 0.22) * r * 0.85f);
            tri.lineTo(cx + (float) Math.cos(a + 0.22) * r * 0.85f, cy + (float) Math.sin(a + 0.22) * r * 0.85f);
            tri.close();
            p.setColor(rayCol);
            c.drawPath(tri, p);
        }
        p.setColor(shadowCol); c.drawCircle(cx + 3f, cy + 4f, r * 0.92f, p);
        p.setColor(fillCol); c.drawCircle(cx, cy, r * 0.92f, p);
        if (glossy) {
            p.setColor(0x66FFFFFF);
            c.drawCircle(cx - r * 0.28f, cy - r * 0.28f, r * 0.28f, p);
        }
    }

    private static void drawSculptedMoon(Canvas c, float cx, float cy, float r, int col, int cutCol, boolean glossy) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(col); c.drawCircle(cx, cy, r * 0.95f, p);
        p.setColor(cutCol); c.drawCircle(cx + r * 0.35f, cy - r * 0.20f, r * 0.78f, p);
        if (glossy) {
            p.setColor(0x44FFFFFF);
            c.drawCircle(cx - r * 0.38f, cy - r * 0.25f, r * 0.20f, p);
        }
    }

    private static void drawCitySkyline(
            Canvas c, CityPreset city, SkylineTheme t, String cond,
            int w, int h, float top,
            boolean isNight, boolean isOvercast, boolean isGolden, boolean isSunrise, float animPhase
    ) {
        float groundY = (city.id == CityPreset.MUMBAI || city.id == CityPreset.SYDNEY
                || city.id == CityPreset.LONDON || city.id == CityPreset.PARIS) ? h * 0.78f : h * 0.88f;

        int farCol, nearCol, winCol;
        if (isNight) {
            farCol = 0xFF1A2540; nearCol = 0xFF0E1528; winCol = 0xFFFFD87A;
        } else if (isOvercast) {
            farCol = 0xFF5D6673; nearCol = 0xFF3E454F; winCol = 0x66FFE2A6;
        } else if (isGolden) {
            farCol = 0xFF6B536A; nearCol = 0xFF3F313E; winCol = 0xAAFFD27A;
        } else {
            farCol = 0xFF7D9CB5; nearCol = 0xFF42596E; winCol = 0x55FFFFFF;
        }

        boolean isWireframeTE = (t.id == SkylineTheme.TEENAGE_ENG);
        boolean isGlass = (t.id == SkylineTheme.GLASSMORPHISM);

        if (isWireframeTE || t.id == SkylineTheme.BRAUN) {
            farCol = 0xFFDADAD4; nearCol = 0xFFEAEAE5; winCol = 0xFF2B2D30;
        } else if (t.id == SkylineTheme.CYBERPUNK) {
            farCol = 0xFF1F0A42; nearCol = 0xFF0A051A; winCol = 0xFF00F0FF;
        } else if (t.id == SkylineTheme.PAPERCRAFT) {
            farCol = 0xFFD9D0C0; nearCol = 0xFFF4EFE4; winCol = 0x00000000;
        } else if (t.id == SkylineTheme.CLAYMATION) {
            farCol = 0xFF7EA2B8; nearCol = 0xFFC96E54; winCol = 0xFFFFE7A6;
        } else if (t.id == SkylineTheme.FUNKO_POP) {
            farCol = 0xFF9BBCD4; nearCol = 0xFFE8A468; winCol = 0xFFFFFFFF;
        } else if (t.id == SkylineTheme.PLUSH_FELT) {
            farCol = 0xFF83A8BD; nearCol = 0xFFD47B5E; winCol = 0xFFFFE599;
        } else if (t.id == SkylineTheme.CHARCOAL) {
            farCol = 0xFFB8B7B1; nearCol = 0xFF565652; winCol = 0x28FFFFFF;
        } else if (t.id == SkylineTheme.UKIYO_E) {
            farCol = 0xFF8CA0A6; nearCol = 0xFF4A6375; winCol = 0xAAFFD48A;
        } else if (t.id == SkylineTheme.CUPHEAD) {
            farCol = 0xFFB09E7E; nearCol = 0xFF574432; winCol = 0xFFF5E6C8;
        } else if (t.id == SkylineTheme.SPIDER_VERSE) {
            farCol = 0xFF2B235A; nearCol = 0xFF100C26; winCol = 0xFFFFE600;
        } else if (t.id == SkylineTheme.ART_NOUVEAU) {
            farCol = 0xFFD9C390; nearCol = 0xFFB59A5B; winCol = 0xFFFFF4D2;
        } else if (t.id == SkylineTheme.WATERCOLOR) {
            farCol = 0x887BA1BD; nearCol = 0xAA4D6C87; winCol = 0x55FFE2A3;
        } else if (t.id == SkylineTheme.STAINED_GLASS) {
            farCol = 0xCC1E3A8A; nearCol = 0xEE0F172A; winCol = 0xFFFACC15;
        }

        Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
        bp.setStyle(Paint.Style.FILL);
        Paint ol = new Paint(Paint.ANTI_ALIAS_FLAG);
        ol.setStyle(Paint.Style.STROKE);
        ol.setStrokeWidth(t.id == SkylineTheme.SPIDER_VERSE ? 3.5f : (isWireframeTE ? 2.2f : 2f));
        ol.setColor(t.id == SkylineTheme.CYBERPUNK ? 0xFF00F0FF
                : (isGlass ? 0x88A3C8E8 : (isWireframeTE ? 0xFF222428 : 0xFF101218)));
        boolean outline = (isWireframeTE || isGlass || t.id == SkylineTheme.WIN95 || t.id == SkylineTheme.SPIDER_VERSE
                || t.id == SkylineTheme.CUPHEAD || t.id == SkylineTheme.CYBERPUNK
                || t.id == SkylineTheme.STAINED_GLASS || t.id == SkylineTheme.ART_NOUVEAU
                || t.id == SkylineTheme.CHARCOAL || t.id == SkylineTheme.PIXEL_ART);

        // Tokyo Mt. Fuji silhouette
        if (city.id == CityPreset.TOKYO) {
            Path fuji = new Path();
            fuji.moveTo(w * 0.44f, groundY);
            fuji.lineTo(w * 0.68f, h * 0.36f);
            fuji.lineTo(w * 0.74f, h * 0.36f);
            fuji.lineTo(w * 0.96f, groundY);
            fuji.close();
            bp.setColor(blend(farCol, 0xFF6B80A3, 0.38f));
            c.drawPath(fuji, bp);
            Path snow = new Path();
            snow.moveTo(w * 0.68f, h * 0.36f);
            snow.lineTo(w * 0.74f, h * 0.36f);
            snow.lineTo(w * 0.79f, h * 0.48f);
            snow.lineTo(w * 0.71f, h * 0.44f);
            snow.lineTo(w * 0.63f, h * 0.48f);
            snow.close();
            bp.setColor(isNight ? 0xCC9CB2D1 : 0xEEFFFFFF);
            c.drawPath(snow, bp);
        }

        // Far skyline blocks
        Random rnd = new Random(city.id * 71L + 13L);
        bp.setColor(farCol);
        float fx = isWireframeTE ? w * 0.04f : w * 0.14f;
        float maxX = (t.id == SkylineTheme.BRAUN) ? w * 0.75f : w;
        while (fx < maxX) {
            float bw = w * (0.036f + rnd.nextFloat() * 0.042f);
            float bh = h * (0.14f + rnd.nextFloat() * 0.22f);
            if (t.id == SkylineTheme.PAPERCRAFT) {
                Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG); sh.setColor(0x33000000);
                c.drawRect(fx + 4f, groundY - bh + 2f, fx + bw + 4f, groundY, sh);
            }
            c.drawRect(fx, groundY - bh, fx + bw, groundY, bp);
            fx += bw * 0.88f;
        }

        // City Landmarks
        if (city.id == CityPreset.PARIS) {
            drawEiffelTower(c, w * 0.78f, groundY, h * 0.56f, isNight ? 0xFFFFCF6E : nearCol, outline ? ol : null);
        } else if (city.id == CityPreset.LONDON) {
            drawBigBen(c, w, groundY, h, nearCol, isNight ? 0xFFFFDE8A : winCol);
        } else if (city.id == CityPreset.NEW_YORK) {
            drawOneWtcAndEmpire(c, w, groundY, h, nearCol);
        } else if (city.id == CityPreset.TOKYO) {
            drawTokyoTower(c, w * 0.42f, groundY, h * 0.50f, isNight ? 0xFFFF6B4A : 0xFFDD4B33);
        } else if (city.id == CityPreset.SYDNEY) {
            drawSydneyHarbourBridge(c, w, groundY, h, nearCol);
        }

        // Near skyline foreground towers
        rnd = new Random(city.id * 193L + 29L);
        float nx = (isWireframeTE || t.id == SkylineTheme.PIXEL_ART) ? w * 0.06f : w * 0.22f;
        boolean roundTops = (t.id == SkylineTheme.CLAYMATION || t.id == SkylineTheme.FUNKO_POP || t.id == SkylineTheme.PLUSH_FELT);
        boolean isSnowy = WeatherService.COND_SNOWY.equals(cond);
        int idx = 0;
        int[] clayPalette = {0xFFC96E54, 0xFF4F7B9E, 0xFFE3B963, 0xFF6E9987, 0xFFD98C72};
        while (nx < maxX) {
            float bw = w * (0.042f + rnd.nextFloat() * 0.048f);
            float bh = h * (0.12f + rnd.nextFloat() * 0.25f);
            if (city.id == CityPreset.MUMBAI && nx > w * 0.46f && nx < w * 0.70f) bh *= 0.65f;
            float topY = groundY - bh;
            RectF bRect = new RectF(nx, topY, nx + bw, groundY);
            if (t.id == SkylineTheme.PAPERCRAFT) {
                Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG); sh.setColor(0x3D000000);
                c.drawRect(nx + 5f, topY + 3f, nx + bw + 5f, groundY, sh);
            }

            int bCol = nearCol;
            if (t.id == SkylineTheme.CLAYMATION || t.id == SkylineTheme.FUNKO_POP || t.id == SkylineTheme.PLUSH_FELT || t.id == SkylineTheme.PIXEL_ART) {
                bCol = clayPalette[idx % clayPalette.length];
            } else if (isGlass) {
                bCol = (idx % 2 == 0) ? 0x33FFFFFF : 0x2299C2E8;
            }
            bp.setColor(bCol);
            if (roundTops) c.drawRoundRect(bRect, bw * 0.28f, bw * 0.28f, bp);
            else c.drawRect(bRect, bp);

            if (isSnowy) {
                bp.setColor(0xEEFFFFFF);
                c.drawRect(nx, topY, nx + bw, topY + 6f, bp);
            }

            if (t.id == SkylineTheme.LOW_POLY) {
                Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
                shade.setColor(0x33000000);
                c.drawRect(nx + bw * 0.55f, topY, nx + bw, groundY, shade);
            }

            if (outline) {
                if (roundTops) c.drawRoundRect(bRect, bw * 0.28f, bw * 0.28f, ol);
                else c.drawRect(bRect, ol);
            }

            if (t.id == SkylineTheme.CUPHEAD && bw > w * 0.050f && bh > h * 0.16f) {
                Paint eye = new Paint(Paint.ANTI_ALIAS_FLAG);
                eye.setColor(0xFFF5EBCE);
                c.drawCircle(nx + bw * 0.34f, topY + bh * 0.28f, bw * 0.14f, eye);
                c.drawCircle(nx + bw * 0.66f, topY + bh * 0.28f, bw * 0.14f, eye);
                eye.setColor(0xFF1A1410);
                c.drawCircle(nx + bw * 0.37f, topY + bh * 0.28f, bw * 0.06f, eye);
                c.drawCircle(nx + bw * 0.69f, topY + bh * 0.28f, bw * 0.06f, eye);
            } else if ((winCol >>> 24) > 0x10 && t.id != SkylineTheme.BRAUN && !isGlass) {
                Paint wp = new Paint(Paint.ANTI_ALIAS_FLAG);
                for (float wy = topY + 9f; wy < groundY - 10f; wy += 14f) {
                    for (float wx = nx + 6f; wx < nx + bw - 8f; wx += 10f) {
                        if (rnd.nextFloat() < (isNight ? 0.54f : 0.28f)) {
                            wp.setColor(winCol);
                            c.drawRect(wx, wy, wx + 4.8f, wy + 7f, wp);
                        }
                    }
                }
            }
            nx += bw + w * (0.004f + rnd.nextFloat() * 0.011f);
            idx++;
        }

        // Foreground water / promenade / Central Park / Harbour / Opera House
        if (city.id == CityPreset.MUMBAI) {
            // Arabian Sea water + curved Marine Drive Queen's Necklace promenade + palm trees!
            Paint water = new Paint(Paint.ANTI_ALIAS_FLAG);
            water.setShader(new LinearGradient(0f, groundY, 0f, h,
                    isNight ? new int[]{0xFF12203A, 0xFF0A1324}
                            : (isGolden || isSunrise ? new int[]{0xFFD99F72, 0xFF6E7D96} : new int[]{0xFF3E84B8, 0xFF285F8A}),
                    null, Shader.TileMode.CLAMP));
            c.drawRect(0f, groundY, w, h, water);

            // Curved promenade road sweeping from bottom-left into the distance
            Path prom = new Path();
            prom.moveTo(0f, h);
            prom.lineTo(0f, groundY + h * 0.02f);
            prom.quadTo(w * 0.42f, groundY + h * 0.06f, w * 0.60f, groundY);
            prom.lineTo(w * 0.64f, groundY);
            prom.quadTo(w * 0.50f, h * 0.90f, w * 0.26f, h);
            prom.close();
            bp.setColor(isNight ? 0xFF242938 : 0xFFC5B9A5);
            c.drawPath(prom, bp);

            // Marine Drive necklace lights
            Paint lt = new Paint(Paint.ANTI_ALIAS_FLAG);
            lt.setColor(isNight || isGolden || isSunrise ? 0xFFFFDF8E : 0xAAFFFFFF);
            for (int i = 0; i < 14; i++) {
                float u = i / 13f;
                float lx = w * (0.04f + u * 0.54f);
                float ly = h * (0.94f - u * 0.16f);
                c.drawCircle(lx, ly, isNight ? 2.8f : 1.9f, lt);
            }
            // Palm trees along left Marine Drive
            drawPalmTree(c, w * 0.07f, h * 0.92f, h * 0.34f, isNight ? 0xFF15241E : 0xFF2B4D2B);
            drawPalmTree(c, w * 0.14f, h * 0.88f, h * 0.26f, isNight ? 0xFF15241E : 0xFF345932);
        } else if (city.id == CityPreset.SYDNEY) {
            Paint water = new Paint(Paint.ANTI_ALIAS_FLAG);
            water.setColor(isNight ? 0xFF12233E : 0xFF2C6B9E);
            c.drawRect(0f, groundY, w, h, water);
            drawSydneyOperaHouse(c, w * 0.18f, groundY + h * 0.04f, h * 0.22f, isNight ? 0xFFD9E2EC : 0xFFF7F5F0);
        } else if (city.id == CityPreset.LONDON || city.id == CityPreset.PARIS) {
            Paint water = new Paint(Paint.ANTI_ALIAS_FLAG);
            water.setColor(isNight ? 0xFF12203A : 0xFF4B647A);
            c.drawRect(0f, groundY, w, h, water);
            if (city.id == CityPreset.LONDON) {
                // Westminster Bridge arch across Thames
                Paint br = new Paint(Paint.ANTI_ALIAS_FLAG);
                br.setColor(isNight ? 0xFF1B2436 : 0xFF3C4652);
                c.drawRect(0f, groundY - h * 0.04f, w * 0.68f, groundY + h * 0.02f, br);
            }
        } else if (city.id == CityPreset.NEW_YORK) {
            // Central Park greenery foreground
            bp.setColor(isNight ? 0xFF1A3324 : 0xFF4A8C3E);
            c.drawRect(0f, groundY, w, h, bp);
            for (int i = 0; i < 9; i++) {
                float tx = w * (0.08f + i * 0.11f);
                c.drawCircle(tx, groundY, h * 0.075f, bp);
            }
        } else if (t.id == SkylineTheme.PIXEL_ART) {
            bp.setColor(0xFF45A832);
            c.drawRect(0f, groundY, w, h, bp);
        } else if (t.id != SkylineTheme.WATERCOLOR) {
            bp.setColor(t.isLightCard ? blend(nearCol, 0xFF000000, 0.15f) : nearCol);
            c.drawRect(0f, groundY, w, h, bp);
        }
    }

    private static void drawPalmTree(Canvas c, float bx, float by, float height, int col) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(col); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4.5f); p.setStrokeCap(Paint.Cap.ROUND);
        float tx = bx + height * 0.08f, ty = by - height;
        c.drawLine(bx, by, tx, ty, p);
        p.setStrokeWidth(3f);
        for (int i = -2; i <= 2; i++) {
            double a = -Math.PI / 2.0 + i * 0.55;
            c.drawLine(tx, ty, tx + (float) Math.cos(a) * height * 0.30f, ty + (float) Math.sin(a) * height * 0.18f + 6f, p);
        }
    }

    private static void drawSydneyOperaHouse(Canvas c, float cx, float baseY, float h, int sailCol) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(sailCol);
        for (int i = 0; i < 3; i++) {
            float sx = cx + i * h * 0.58f;
            float sh = h * (0.95f - i * 0.12f);
            Path sail = new Path();
            sail.moveTo(sx - h * 0.32f, baseY);
            sail.quadTo(sx - h * 0.10f, baseY - sh * 0.90f, sx + h * 0.25f, baseY - sh);
            sail.quadTo(sx + h * 0.20f, baseY - sh * 0.30f, sx + h * 0.32f, baseY);
            sail.close();
            c.drawPath(sail, p);
        }
    }

    private static void drawSydneyHarbourBridge(Canvas c, int w, float groundY, int h, int col) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5f); p.setColor(col);
        RectF arch = new RectF(w * 0.50f, groundY - h * 0.36f, w * 0.94f, groundY + h * 0.14f);
        c.drawArc(arch, 180f, 180f, false, p);
        p.setStrokeWidth(3f);
        c.drawLine(w * 0.46f, groundY - h * 0.06f, w * 0.98f, groundY - h * 0.06f, p);
    }

    private static void drawEiffelTower(Canvas c, float cx, float baseY, float height, int glowCol, Paint ol) {
        Path p = new Path();
        p.moveTo(cx - height * 0.24f, baseY);
        p.quadTo(cx - height * 0.06f, baseY - height * 0.45f, cx - height * 0.025f, baseY - height * 0.90f);
        p.lineTo(cx, baseY - height);
        p.lineTo(cx + height * 0.025f, baseY - height * 0.90f);
        p.quadTo(cx + height * 0.06f, baseY - height * 0.45f, cx + height * 0.24f, baseY);
        p.lineTo(cx + height * 0.11f, baseY);
        p.quadTo(cx, baseY - height * 0.24f, cx - height * 0.11f, baseY);
        p.close();
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(glowCol);
        c.drawPath(p, fill);
        if (ol != null) c.drawPath(p, ol);
    }

    private static void drawBigBen(Canvas c, int w, float groundY, int h, int col, int winCol) {
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(col);
        float bx = w * 0.80f, bw = w * 0.048f, bh = h * 0.46f;
        c.drawRect(bx - bw / 2f, groundY - bh, bx + bw / 2f, groundY, fill);
        Path spire = new Path();
        spire.moveTo(bx - bw * 0.55f, groundY - bh);
        spire.lineTo(bx, groundY - bh - h * 0.13f);
        spire.lineTo(bx + bw * 0.55f, groundY - bh);
        spire.close();
        c.drawPath(spire, fill);
        fill.setColor(winCol);
        c.drawCircle(bx, groundY - bh + bw * 0.65f, bw * 0.28f, fill);
    }

    private static void drawOneWtcAndEmpire(Canvas c, int w, float groundY, int h, int col) {
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG); fill.setColor(col);
        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG); line.setColor(col); line.setStrokeWidth(3f);
        float wx = w * 0.78f;
        c.drawRect(wx - w * 0.028f, groundY - h * 0.48f, wx + w * 0.028f, groundY, fill);
        c.drawLine(wx, groundY - h * 0.48f, wx, groundY - h * 0.62f, line);
        float ex = w * 0.62f;
        c.drawRect(ex - w * 0.030f, groundY - h * 0.38f, ex + w * 0.030f, groundY, fill);
        c.drawRect(ex - w * 0.018f, groundY - h * 0.46f, ex + w * 0.018f, groundY - h * 0.38f, fill);
        c.drawLine(ex, groundY - h * 0.46f, ex, groundY - h * 0.56f, line);
    }

    private static void drawTokyoTower(Canvas c, float cx, float baseY, float height, int redCol) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(redCol);
        Path t = new Path();
        t.moveTo(cx - height * 0.16f, baseY);
        t.lineTo(cx - height * 0.025f, baseY - height * 0.85f);
        t.lineTo(cx, baseY - height);
        t.lineTo(cx + height * 0.025f, baseY - height * 0.85f);
        t.lineTo(cx + height * 0.16f, baseY);
        t.close();
        c.drawPath(t, p);
    }

    private static void drawThemeForeground(Canvas c, SkylineTheme t, int w, int h, float top, boolean isNight, float animPhase) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (t.id == SkylineTheme.CYBERPUNK) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(0x8800F0FF);
            float hy = h * 0.88f;
            for (int i = -5; i <= 5; i++) c.drawLine(w * 0.5f + i * w * 0.05f, hy, w * 0.5f + i * w * 0.18f, h, p);
            for (int i = 0; i < 4; i++) { float y = hy + (h - hy) * (i / 3f); c.drawLine(0f, y, w, y, p); }
        } else if (t.id == SkylineTheme.UKIYO_E) {
            Path wave = new Path();
            wave.moveTo(w * 0.16f, h);
            wave.cubicTo(w * 0.28f, h * 0.56f, w * 0.42f, h * 0.76f, w * 0.56f, h * 0.90f);
            wave.lineTo(w, h * 0.88f); wave.lineTo(w, h); wave.close();
            p.setColor(0xDD1F3D66); c.drawPath(wave, p);
            p.setColor(0xCCB5372A);
            c.drawRoundRect(new RectF(w * 0.91f, h * 0.20f, w * 0.96f, h * 0.52f), 4f, 4f, p);
        } else if (t.id == SkylineTheme.CUPHEAD) {
            float rx = w * 0.90f, ry = h * 0.28f, rr = h * 0.13f;
            p.setColor(0xFFF5EBCE); c.drawCircle(rx, ry, rr, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xFF2C2017);
            c.drawCircle(rx, ry, rr, p);
            c.drawLine(rx, ry, rx, ry - rr * 0.6f, p);
            c.drawLine(rx, ry, rx + rr * 0.45f, ry + rr * 0.15f, p);
        } else if (t.id == SkylineTheme.SPIDER_VERSE) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f);
            p.setColor(0x6600F0FF); c.drawRect(6f, 6f, w - 10f, h - 10f, p);
            p.setColor(0x66FF2478); c.drawRect(10f, 8f, w - 6f, h - 6f, p);
        } else if (t.id == SkylineTheme.ART_NOUVEAU) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f); p.setColor(0xFFC59B43);
            c.drawArc(new RectF(10f, 10f, w * 0.16f, h * 0.30f), 180f, 90f, false, p);
            c.drawArc(new RectF(w * 0.84f, 10f, w - 10f, h * 0.30f), 270f, 90f, false, p);
        }
    }

    private static void drawWeatherOverlay(Canvas c, SkylineTheme t, String cond, int w, int h, float top, boolean isNight, float animPhase) {
        if (t.id == SkylineTheme.TEENAGE_ENG || t.id == SkylineTheme.BRAUN || t.id == SkylineTheme.WIN95) return;
        Random rnd = new Random(909L);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (WeatherService.COND_OVERCAST.equals(cond)) {
            // Soft atmospheric fog mist over lower skyline
            p.setShader(new LinearGradient(0f, h * 0.45f, 0f, h,
                    new int[]{0x00D8DFE6, 0x77D8DFE6, 0x99C8D0D8}, null, Shader.TileMode.CLAMP));
            c.drawRect(0f, h * 0.45f, w, h, p);
            p.setShader(null);
        } else if (WeatherService.COND_RAINY.equals(cond) || WeatherService.COND_STORMY.equals(cond)) {
            p.setColor(0x88DCEEFF);
            p.setStrokeWidth(2.0f);
            float shift = (animPhase * 42f) % h;
            for (int i = 0; i < 52; i++) {
                float rx = rnd.nextFloat() * w;
                float ry = ((rnd.nextFloat() * h + shift) % (h - top)) + top;
                c.drawLine(rx, ry, rx - 7f, ry + 18f, p);
            }
            if (WeatherService.COND_STORMY.equals(cond)) {
                Paint bolt = new Paint(Paint.ANTI_ALIAS_FLAG);
                bolt.setColor(0xF0FFF2A8); bolt.setStrokeWidth(4f); bolt.setStyle(Paint.Style.STROKE);
                Path bp = new Path();
                bp.moveTo(w * 0.68f, top + h * 0.08f);
                bp.lineTo(w * 0.64f, top + h * 0.25f);
                bp.lineTo(w * 0.69f, top + h * 0.27f);
                bp.lineTo(w * 0.62f, top + h * 0.48f);
                c.drawPath(bp, bolt);
            }
        } else if (WeatherService.COND_SNOWY.equals(cond)) {
            p.setColor(0xDDFFFFFF);
            float shift = (animPhase * 16f) % h;
            for (int i = 0; i < 42; i++) {
                float sx = rnd.nextFloat() * w;
                float sy = ((rnd.nextFloat() * h + shift) % (h - top)) + top;
                c.drawCircle(sx, sy, 2f + rnd.nextFloat() * 3f, p);
            }
        }
    }

    private static void drawForegroundTextAndChrome(
            Context ctx, Canvas c, CityPreset city, SkylineTheme theme,
            WeatherService.Data weather, String cond, String stateLabel,
            boolean fahrenheit, long timeMillis, boolean sunUp,
            int w, int h, float contentTop, boolean isNight
    ) {
        Typeface tf;
        if (theme.fontKind == SkylineTheme.FONT_MONO) tf = Typeface.MONOSPACE;
        else if (theme.fontKind == SkylineTheme.FONT_SERIF) tf = ClockBitmapRenderer.getTypeface(ctx);
        else tf = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);

        Date now = new Date(timeMillis);
        TimeZone tz = TimeZone.getTimeZone(city.timezoneId);
        SimpleDateFormat fmtTime = new SimpleDateFormat("h:mm", Locale.getDefault());
        fmtTime.setTimeZone(tz);
        SimpleDateFormat fmtAmPm = new SimpleDateFormat("a", Locale.getDefault());
        fmtAmPm.setTimeZone(tz);
        SimpleDateFormat fmtDate = new SimpleDateFormat("EEEE, MMM d", Locale.getDefault());
        fmtDate.setTimeZone(tz);

        String timeText = fmtTime.format(now);
        String ampmText = fmtAmPm.format(now).toUpperCase(Locale.getDefault());
        String dateText = fmtDate.format(now);
        String tempText = weather.formattedTemp(fahrenheit);

        // Win95 classic blue window titlebar
        if (theme.id == SkylineTheme.WIN95) {
            Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
            bar.setColor(0xFF000080);
            c.drawRect(6f, 6f, w - 6f, contentTop, bar);
            Paint bt = new Paint(Paint.ANTI_ALIAS_FLAG);
            bt.setTypeface(Typeface.MONOSPACE);
            bt.setFakeBoldText(true);
            bt.setTextSize(h * 0.068f);
            bt.setColor(0xFFFFFFFF);
            c.drawText("Widget - " + timeText, 18f, contentTop - h * 0.032f, bt);
            float bs = contentTop * 0.65f;
            float by0 = (contentTop - bs) * 0.55f + 3f;
            for (int i = 0; i < 3; i++) {
                float bx0 = w - 12f - (3 - i) * (bs + 3f);
                bar.setColor(0xFFC0C0C0);
                c.drawRect(bx0, by0, bx0 + bs, by0 + bs, bar);
            }
        }

        // 16dp-proportional padding (~5.5% width)
        float padL = w * 0.055f;
        float mainY = contentTop + h * 0.31f;

        // Top-left: Big Clock ("10:14 AM") + Full Date ("Thursday, Dec 24")
        Paint mainP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        mainP.setTypeface(tf);
        mainP.setTextSize(h * 0.225f);
        mainP.setColor(theme.id == SkylineTheme.PIXEL_ART ? 0xFFFFD84D : theme.primaryText);
        if (theme.fontKind == SkylineTheme.FONT_SERIF) mainP.setFontFeatureSettings("'lnum' 1, 'pnum' 1");
        if (!theme.isLightCard) mainP.setShadowLayer(4f, 0f, 2f, 0x66000000);

        if (theme.id == SkylineTheme.SPIDER_VERSE) {
            Paint ch = new Paint(mainP); ch.setColor(0xFF00F0FF); c.drawText(timeText, padL - 3f, mainY, ch);
            ch.setColor(0xFFFF2478); c.drawText(timeText, padL + 3f, mainY, ch);
        } else if (theme.id == SkylineTheme.PIXEL_ART) {
            Paint out = new Paint(mainP); out.setStyle(Paint.Style.STROKE); out.setStrokeWidth(5f); out.setColor(0xFF1A1F36);
            c.drawText(timeText, padL, mainY, out);
        }
        c.drawText(timeText, padL, mainY, mainP);

        float timeW = mainP.measureText(timeText);
        Paint amP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        amP.setTypeface(tf);
        amP.setTextSize(h * 0.088f);
        amP.setColor(theme.mutedText);
        c.drawText(ampmText, padL + timeW + w * 0.010f, mainY, amP);

        Paint dateP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        dateP.setTypeface(tf);
        dateP.setTextSize(h * 0.072f);
        dateP.setColor(theme.mutedText);
        if (!theme.isLightCard) dateP.setShadowLayer(3f, 0f, 1.5f, 0x55000000);
        c.drawText(dateText, padL, mainY + h * 0.115f, dateP);

        // Skip top-right weather pill & bottom buttons on pure hardware/window themes (TE, Braun, Win95)
        if (theme.id == SkylineTheme.TEENAGE_ENG || theme.id == SkylineTheme.BRAUN || theme.id == SkylineTheme.WIN95) {
            return;
        }

        // Top-right: Glassmorphic Weather & Temp Pill ("☀ 28°C · Clear")
        String pillText = tempText + " · " + cond;
        Paint pp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        pp.setTypeface(tf);
        pp.setTextSize(h * 0.058f);
        pp.setColor(theme.pillText);
        float pw = pp.measureText(pillText) + h * 0.17f;
        float ph = h * 0.125f;
        float pillTop = h * 0.095f;
        RectF pillRect = new RectF(w - padL - pw, pillTop, w - padL, pillTop + ph);
        Paint pillBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        pillBg.setColor(theme.pillBg);
        c.drawRoundRect(pillRect, ph / 2f, ph / 2f, pillBg);

        // Mini sun/moon icon inside top-right pill
        Paint ico = new Paint(Paint.ANTI_ALIAS_FLAG);
        ico.setColor(sunUp ? 0xFFFFCA3A : 0xFFCFE3FF);
        c.drawCircle(pillRect.left + ph * 0.45f, pillRect.centerY(), ph * 0.24f, ico);
        c.drawText(pillText, pillRect.left + ph * 0.85f, pillRect.centerY() + h * 0.020f, pp);

        // Bottom-left: "Mumbai • Marine Drive" + "Warm & Sunny • Clear"
        float botY = h * 0.835f;
        Paint locP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        locP.setTypeface(tf);
        locP.setTextSize(h * 0.068f);
        locP.setColor(theme.primaryText);
        if (!theme.isLightCard) locP.setShadowLayer(3f, 0f, 1.5f, 0x77000000);
        c.drawText(city.name + " • " + city.subtitle, padL, botY, locP);

        Paint condP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        condP.setTypeface(tf);
        condP.setTextSize(h * 0.052f);
        condP.setColor(theme.mutedText);
        if (!theme.isLightCard) condP.setShadowLayer(3f, 0f, 1.5f, 0x77000000);
        c.drawText(stateLabel + " • " + cond, padL, botY + h * 0.075f, condP);

        // Bottom-right: Circular Refresh (↻) & Settings (⚙) glassmorphic buttons
        float btnR = h * 0.062f;
        float btnY = h - h * 0.145f;
        float setCx = w - padL - btnR;
        float refCx = setCx - btnR * 2.45f;

        Paint btnBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        btnBg.setColor(theme.pillBg);
        c.drawCircle(refCx, btnY, btnR, btnBg);
        c.drawCircle(setCx, btnY, btnR, btnBg);

        Paint btnStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        btnStroke.setStyle(Paint.Style.STROKE);
        btnStroke.setStrokeWidth(1.6f);
        btnStroke.setColor(theme.isLightCard ? 0x33000000 : 0x55FFFFFF);
        c.drawCircle(refCx, btnY, btnR, btnStroke);
        c.drawCircle(setCx, btnY, btnR, btnStroke);

        // Draw crisp ↻ refresh arc + arrowhead
        Paint icP = new Paint(Paint.ANTI_ALIAS_FLAG);
        icP.setStyle(Paint.Style.STROKE);
        icP.setStrokeWidth(Math.max(2f, btnR * 0.16f));
        icP.setStrokeCap(Paint.Cap.ROUND);
        icP.setColor(theme.pillText);
        float ir = btnR * 0.44f;
        c.drawArc(new RectF(refCx - ir, btnY - ir, refCx + ir, btnY + ir), 30f, 275f, false, icP);

        // Draw crisp ⚙ gear icon
        c.drawCircle(setCx, btnY, ir * 0.48f, icP);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0;
            c.drawLine(setCx + (float) Math.cos(a) * ir * 0.56f, btnY + (float) Math.sin(a) * ir * 0.56f,
                    setCx + (float) Math.cos(a) * ir * 0.92f, btnY + (float) Math.sin(a) * ir * 0.92f, icP);
        }
    }

    private static void drawCardBorder(Canvas c, RectF card, float cr, SkylineTheme theme, int w, int h) {
        Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
        bp.setStyle(Paint.Style.STROKE);
        bp.setStrokeWidth(theme.borderWidth);
        bp.setColor(theme.borderColor);
        if (theme.id == SkylineTheme.PLUSH_FELT) {
            RectF inner = new RectF(10f, 10f, w - 10f, h - 10f);
            bp.setPathEffect(new DashPathEffect(new float[]{12f, 9f}, 0f));
            c.drawRoundRect(inner, Math.max(8f, cr - 6f), Math.max(8f, cr - 6f), bp);
        } else if (theme.id == SkylineTheme.WIN95) {
            bp.setColor(0xFFFFFFFF);
            c.drawLine(2f, 2f, w - 2f, 2f, bp);
            c.drawLine(2f, 2f, 2f, h - 2f, bp);
            bp.setColor(0xFF404040);
            c.drawLine(2f, h - 2f, w - 2f, h - 2f, bp);
            c.drawLine(w - 2f, 2f, w - 2f, h - 2f, bp);
        } else if (theme.id == SkylineTheme.ART_NOUVEAU) {
            c.drawRoundRect(card, cr, cr, bp);
            RectF inner = new RectF(10f, 10f, w - 10f, h - 10f);
            bp.setStrokeWidth(2f);
            c.drawRoundRect(inner, Math.max(10f, cr - 6f), Math.max(10f, cr - 6f), bp);
        } else {
            c.drawRoundRect(card, cr, cr, bp);
        }
    }

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }

    private static int blend(int c0, int c1, float t) {
        t = clamp01(t);
        return Color.rgb(
                Math.round(Color.red(c0) * (1f - t) + Color.red(c1) * t),
                Math.round(Color.green(c0) * (1f - t) + Color.green(c1) * t),
                Math.round(Color.blue(c0) * (1f - t) + Color.blue(c1) * t)
        );
    }
}
