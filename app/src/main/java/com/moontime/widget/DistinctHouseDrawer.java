package com.moontime.widget;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Draws genuinely distinct architectural homes for each painting & animation style
 * so no two themes look like recolored copies of the same cottage.
 * Every house adapts dynamically to all 6 Primary Parts of the Day (Morning..Midnight)
 * while keeping the exact same house silhouette inside its own style.
 */
public final class DistinctHouseDrawer {
    private DistinctHouseDrawer() {}

    public static boolean hasCustomHouse(int styleId) {
        switch (styleId) {
            case ArtStyle.POP_ART:
            case ArtStyle.SKETCH:
            case ArtStyle.TRADITIONAL_CEL:
            case ArtStyle.VECTOR_2D:
            case ArtStyle.CGI_3D:
            case ArtStyle.CLAYMATION:
            case ArtStyle.CUT_OUT:
            case ArtStyle.ROTOSCOPING:
            case ArtStyle.WHITEBOARD:
            case ArtStyle.RUBBER_HOSE:
            case ArtStyle.CHIBI:
            case ArtStyle.WESTERN_ACTION:
            case ArtStyle.ADULT_SITCOM:
            case ArtStyle.UPA_MID_CENTURY:
            case ArtStyle.PRINT_COMIC:
            case ArtStyle.WEBTOON:
            case ArtStyle.INSTA_TOON:
                return true;
            default:
                return false;
        }
    }

    public static void draw(Canvas c, int styleId, float l, float t, float s, DayCycle.State st, boolean isDay) {
        float cx = l + s * 0.50f;
        float base = t + s * 0.92f;
        switch (styleId) {
            case ArtStyle.ACRYLIC_GOUACHE: drawDesignerBlockHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.TEMPERA: drawTuscanVilla(c, cx, base, s, st, isDay); break;
            case ArtStyle.FRESCO: drawMediterraneanFarmhouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.INK: drawSumiPagoda(c, cx, base, s, st, isDay); break;
            case ArtStyle.ENAMEL: drawEnamelDomeCottage(c, cx, base, s, st, isDay); break;
            case ArtStyle.SPRAY_PAINT: drawUrbanBrickLoft(c, cx, base, s, st, isDay); break;
            case ArtStyle.AIRBRUSH: drawAirbrushDomeHome(c, cx, base, s, st, isDay); break;
            case ArtStyle.DIGITAL: drawGlassCliffCabin(c, cx, base, s, st, isDay); break;
            case ArtStyle.MIXED_MEDIA: drawCollageTownhouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.TRADITIONAL_CEL: drawFairyGableCottage(c, cx, base, s, st, isDay); break;
            case ArtStyle.VECTOR_2D: drawVectorAFrameCabin(c, cx, base, s, st, isDay); break;
            case ArtStyle.CGI_3D: drawCgiTurretCottage(c, cx, base, s, st, isDay); break;
            case ArtStyle.CLAYMATION: drawClaymationCottage(c, cx, base, s, st, isDay); break;
            case ArtStyle.CUT_OUT: drawCutOutPaperHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.ROTOSCOPING: drawRotoscopeHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.WHITEBOARD: drawWhiteboardSketchHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.RUBBER_HOSE: drawRubberHoseHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.CHIBI: drawChibiMushroomHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.WESTERN_ACTION: drawActionCliffVilla(c, cx, base, s, st, isDay); break;
            case ArtStyle.ADULT_SITCOM: drawSitcomSuburbanHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.UPA_MID_CENTURY: drawUpaButterflyHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.PRINT_COMIC: drawComicStripHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.ART_NOUVEAU: drawArtNouveauTownhouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.SOFT_ILLUSTRATION: drawSoftIllustrationCottage(c, cx, base, s, st, isDay); break;
            case ArtStyle.ILLUSTRATION: drawEditorialIllustrationHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.POP_ART: drawPopArtHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.SKETCH: drawPencilSketchHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.WEBTOON: drawWebtoonLoftHouse(c, cx, base, s, st, isDay); break;
            case ArtStyle.INSTA_TOON: drawInstaToonHouse(c, cx, base, s, st, isDay); break;
            default: break;
        }
    }

    private static int tint(int c, DayCycle.State st) {
        int r = Math.min(255, Math.max(0, Math.round(Color.red(c) * st.houseR)));
        int g = Math.min(255, Math.max(0, Math.round(Color.green(c) * st.houseG)));
        int b = Math.min(255, Math.max(0, Math.round(Color.blue(c) * st.houseB)));
        return Color.rgb(r, g, b);
    }

    private static int blend(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return Color.rgb(
                Math.round(Color.red(a) * (1 - t) + Color.red(b) * t),
                Math.round(Color.green(a) * (1 - t) + Color.green(b) * t),
                Math.round(Color.blue(a) * (1 - t) + Color.blue(b) * t)
        );
    }

    private static void winGlow(Canvas c, float x, float y, float w, float h, float strength, int rgb) {
        if (strength <= 0.06f) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float r = Math.max(w, h) * 1.9f;
        int a = Math.round(125f * strength);
        p.setShader(new RadialGradient(x, y, r, (a << 24) | (rgb & 0x00FFFFFF), 0x00000000, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
    }

    private static Paint fill(int col) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        return p;
    }

    private static Paint stroke(int col, float w) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(col);
        return p;
    }

    // 1. Acrylic Gouache: bold flat-matte two-story modernist villa
    private static void drawDesignerBlockHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Geometric lollipop trees
        c.drawRect(cx - s * 0.30f, base - s * 0.14f, cx - s * 0.28f, base, fill(tint(0xFF4A3C35, st)));
        c.drawCircle(cx - s * 0.29f, base - s * 0.19f, s * 0.07f, fill(tint(0xFF2FA37C, st)));
        c.drawRect(cx + s * 0.28f, base - s * 0.12f, cx + s * 0.30f, base, fill(tint(0xFF4A3C35, st)));
        c.drawCircle(cx + s * 0.29f, base - s * 0.16f, s * 0.055f, fill(tint(0xFF1F7D69, st)));

        // Left cobalt tower + right warm ivory block
        c.drawRect(cx - s * 0.23f, base - s * 0.32f, cx - s * 0.02f, base, fill(tint(0xFF2858B5, st)));
        c.drawRect(cx - s * 0.02f, base - s * 0.22f, cx + s * 0.23f, base, fill(tint(0xFFF6EFE0, st)));
        // Bold vermilion flat overhangs
        c.drawRect(cx - s * 0.26f, base - s * 0.35f, cx + s * 0.01f, base - s * 0.31f, fill(tint(0xFFE34B36, st)));
        c.drawRect(cx - s * 0.03f, base - s * 0.25f, cx + s * 0.26f, base - s * 0.21f, fill(tint(0xFFE34B36, st)));
        // Door & windows
        c.drawRect(cx + s * 0.08f, base - s * 0.12f, cx + s * 0.16f, base, fill(tint(0xFF2858B5, st)));
        int wc = blend(tint(0xFF9ADDFB, st), 0xFFFFE18A, st.windowGlow);
        winGlow(c, cx - s * 0.125f, base - s * 0.23f, s * 0.10f, s * 0.06f, st.windowGlow, 0xFFFFCC66);
        c.drawRect(cx - s * 0.18f, base - s * 0.27f, cx - s * 0.07f, base - s * 0.19f, fill(wc));
        c.drawRect(cx - s * 0.18f, base - s * 0.14f, cx - s * 0.07f, base - s * 0.07f, fill(wc));
    }

    // 2. Tempera: Renaissance Tuscan arched stone villa with cypresses
    private static void drawTuscanVilla(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Tall slender cypress trees
        float[] tx = {cx - s * 0.31f, cx + s * 0.31f};
        for (float x : tx) {
            Path cp = new Path();
            cp.moveTo(x - s * 0.035f, base);
            cp.quadTo(x - s * 0.045f, base - s * 0.20f, x, base - s * 0.35f);
            cp.quadTo(x + s * 0.045f, base - s * 0.20f, x + s * 0.035f, base);
            cp.close();
            c.drawPath(cp, fill(tint(0xFF2E5438, st)));
        }
        // Villa body
        c.drawRect(cx - s * 0.24f, base - s * 0.25f, cx + s * 0.24f, base, fill(tint(0xFFEAD4A8, st)));
        // Shallow terracotta hip roof
        Path roof = new Path();
        roof.moveTo(cx - s * 0.27f, base - s * 0.24f);
        roof.lineTo(cx - s * 0.15f, base - s * 0.33f);
        roof.lineTo(cx + s * 0.15f, base - s * 0.33f);
        roof.lineTo(cx + s * 0.27f, base - s * 0.24f);
        roof.close();
        c.drawPath(roof, fill(tint(0xFFB85C3E, st)));
        // Three Renaissance loggia arches
        int archCol = blend(tint(0xFF5A4030, st), 0xFFFFD87A, st.windowGlow * 0.9f);
        for (int i = -1; i <= 1; i++) {
            float ax = cx + i * s * 0.115f;
            if (st.windowGlow > 0.1f) winGlow(c, ax, base - s * 0.08f, s * 0.06f, s * 0.08f, st.windowGlow, 0xFFFFC866);
            c.drawRoundRect(new RectF(ax - s * 0.035f, base - s * 0.12f, ax + s * 0.035f, base), s * 0.035f, s * 0.035f, fill(archCol));
        }
        int wc = blend(tint(0xFF6B7F94, st), 0xFFFFDF8E, st.windowGlow);
        c.drawRect(cx - s * 0.16f, base - s * 0.21f, cx - s * 0.10f, base - s * 0.15f, fill(wc));
        c.drawRect(cx - s * 0.03f, base - s * 0.21f, cx + s * 0.03f, base - s * 0.15f, fill(wc));
        c.drawRect(cx + s * 0.10f, base - s * 0.21f, cx + s * 0.16f, base - s * 0.15f, fill(wc));
    }

    // 3. Fresco: Rustic Mediterranean sun-bleached stucco farmhouse & olive tree
    private static void drawMediterraneanFarmhouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Olive tree
        c.drawRect(cx - s * 0.28f, base - s * 0.16f, cx - s * 0.255f, base, fill(tint(0xFF5D4B3B, st)));
        c.drawCircle(cx - s * 0.27f, base - s * 0.21f, s * 0.085f, fill(tint(0xFF7D9473, st)));
        c.drawCircle(cx - s * 0.21f, base - s * 0.19f, s * 0.065f, fill(tint(0xFF687E60, st)));
        // Warm peach plaster wall
        c.drawRect(cx - s * 0.19f, base - s * 0.27f, cx + s * 0.25f, base, fill(tint(0xFFEBC5A2, st)));
        c.drawRect(cx - s * 0.19f, base - s * 0.27f, cx + s * 0.25f, base, stroke(tint(0xFF9C7A60, st), 2f));
        // Sloped terracotta tile roof
        Path roof = new Path();
        roof.moveTo(cx - s * 0.22f, base - s * 0.26f);
        roof.lineTo(cx + s * 0.03f, base - s * 0.36f);
        roof.lineTo(cx + s * 0.28f, base - s * 0.26f);
        roof.close();
        c.drawPath(roof, fill(tint(0xFFC26446, st)));
        // Arched wooden door + shuttered window
        c.drawRoundRect(new RectF(cx + s * 0.07f, base - s * 0.13f, cx + s * 0.16f, base), s * 0.045f, s * 0.045f, fill(tint(0xFF6B4E3B, st)));
        int wc = blend(tint(0xFF5D7A8A, st), 0xFFFFDA8A, st.windowGlow);
        winGlow(c, cx - s * 0.06f, base - s * 0.14f, s * 0.08f, s * 0.08f, st.windowGlow, 0xFFFFBE5C);
        c.drawRect(cx - s * 0.10f, base - s * 0.18f, cx - s * 0.02f, base - s * 0.10f, fill(wc));
        c.drawRect(cx - s * 0.13f, base - s * 0.18f, cx - s * 0.105f, base - s * 0.10f, fill(tint(0xFF5A827D, st)));
        c.drawRect(cx - s * 0.015f, base - s * 0.18f, cx + s * 0.01f, base - s * 0.10f, fill(tint(0xFF5A827D, st)));
    }

    // 4. Ink (Sumi-e): Traditional Japanese pagoda / tea pavilion with bamboo!
    private static void drawSumiPagoda(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        int ink = isDay ? 0xFF1F2329 : 0xFF0E1116;
        int wash = isDay ? 0xFF474E57 : 0xFF282F38;
        int paper = blend(isDay ? 0xFFECE6D8 : 0xFF39404A, 0xFFFFD885, st.windowGlow);

        // Bamboo stalks on left & right
        Paint bm = stroke(isDay ? 0x88353B42 : 0x558B95A1, Math.max(2.5f, s / 95f));
        c.drawLine(cx - s * 0.30f, base, cx - s * 0.32f, base - s * 0.36f, bm);
        c.drawLine(cx - s * 0.25f, base, cx - s * 0.26f, base - s * 0.28f, bm);
        c.drawLine(cx + s * 0.29f, base, cx + s * 0.31f, base - s * 0.32f, bm);

        // Lower stone base + pavilion floor
        c.drawRect(cx - s * 0.24f, base - s * 0.03f, cx + s * 0.24f, base, fill(wash));
        if (st.windowGlow > 0.1f) winGlow(c, cx, base - s * 0.10f, s * 0.24f, s * 0.10f, st.windowGlow, 0xFFFFC866);
        c.drawRect(cx - s * 0.18f, base - s * 0.15f, cx + s * 0.18f, base - s * 0.03f, fill(paper));
        c.drawRect(cx - s * 0.18f, base - s * 0.15f, cx + s * 0.18f, base - s * 0.03f, stroke(ink, 2.2f));
        // Shoji vertical slats
        for (int i = -2; i <= 2; i++) {
            float sx = cx + i * s * 0.06f;
            c.drawLine(sx, base - s * 0.15f, sx, base - s * 0.03f, stroke(ink, 1.5f));
        }
        // Curved lower eave
        drawPagodaRoof(c, cx, base - s * 0.15f, s * 0.30f, s * 0.09f, ink);
        // Upper tier
        c.drawRect(cx - s * 0.12f, base - s * 0.29f, cx + s * 0.12f, base - s * 0.20f, fill(paper));
        c.drawRect(cx - s * 0.12f, base - s * 0.29f, cx + s * 0.12f, base - s * 0.20f, stroke(ink, 2f));
        // Curved upper eave + finial spire
        drawPagodaRoof(c, cx, base - s * 0.29f, s * 0.23f, s * 0.085f, ink);
        c.drawLine(cx, base - s * 0.37f, cx, base - s * 0.44f, stroke(ink, Math.max(2.5f, s / 100f)));
    }

    private static void drawPagodaRoof(Canvas c, float cx, float y, float hw, float h, int col) {
        Path p = new Path();
        p.moveTo(cx - hw, y - h * 0.25f);
        p.quadTo(cx - hw * 0.45f, y - h * 0.05f, cx, y - h);
        p.quadTo(cx + hw * 0.45f, y - h * 0.05f, cx + hw, y - h * 0.25f);
        p.quadTo(cx + hw * 0.55f, y + h * 0.22f, cx, y + h * 0.12f);
        p.quadTo(cx - hw * 0.55f, y + h * 0.22f, cx - hw, y - h * 0.25f);
        p.close();
        c.drawPath(p, fill(col));
    }

    // 5. Enamel: glossy lacquered rounded tin-toy cottage
    private static void drawEnamelDomeCottage(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        RectF body = new RectF(cx - s * 0.23f, base - s * 0.28f, cx + s * 0.23f, base);
        Paint bp = fill(tint(0xFFD64550, st));
        c.drawRoundRect(body, s * 0.10f, s * 0.10f, bp);
        // White glossy lower enamel stripe
        c.drawRoundRect(new RectF(cx - s * 0.23f, base - s * 0.14f, cx + s * 0.23f, base), s * 0.04f, s * 0.04f, fill(tint(0xFFFAF3E6, st)));
        // Roof dome cap
        Path cap = new Path();
        cap.moveTo(cx - s * 0.26f, base - s * 0.22f);
        cap.quadTo(cx, base - s * 0.44f, cx + s * 0.26f, base - s * 0.22f);
        cap.close();
        c.drawPath(cap, fill(tint(0xFF1F7A8C, st)));
        // High-gloss specular reflection pill
        c.drawRoundRect(new RectF(cx - s * 0.15f, base - s * 0.31f, cx - s * 0.03f, base - s * 0.28f), 8f, 8f, fill(0xAAFFFFFF));
        // Rounded door & porthole window
        c.drawRoundRect(new RectF(cx - s * 0.05f, base - s * 0.13f, cx + s * 0.05f, base), s * 0.045f, s * 0.045f, fill(tint(0xFFF2B138, st)));
        int wc = blend(tint(0xFF8AE0F2, st), 0xFFFFE58A, st.windowGlow);
        winGlow(c, cx - s * 0.14f, base - s * 0.18f, s * 0.06f, s * 0.06f, st.windowGlow, 0xFFFFCF6E);
        c.drawCircle(cx - s * 0.14f, base - s * 0.18f, s * 0.035f, fill(wc));
        c.drawCircle(cx + s * 0.14f, base - s * 0.18f, s * 0.035f, fill(wc));
    }

    // 6. Spray Paint (Aerosol): urban brick mural loft + rooftop water tower + paint drips
    private static void drawUrbanBrickLoft(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Rooftop water tower
        c.drawLine(cx + s * 0.08f, base - s * 0.26f, cx + s * 0.11f, base - s * 0.36f, stroke(tint(0xFF2B2E36, st), 3f));
        c.drawLine(cx + s * 0.18f, base - s * 0.26f, cx + s * 0.15f, base - s * 0.36f, stroke(tint(0xFF2B2E36, st), 3f));
        c.drawRect(cx + s * 0.07f, base - s * 0.43f, cx + s * 0.19f, base - s * 0.34f, fill(tint(0xFF6B5A4D, st)));
        Path wt = new Path();
        wt.moveTo(cx + s * 0.06f, base - s * 0.43f);
        wt.lineTo(cx + s * 0.13f, base - s * 0.47f);
        wt.lineTo(cx + s * 0.20f, base - s * 0.43f);
        wt.close();
        c.drawPath(wt, fill(tint(0xFF423D39, st)));

        // Flat brick loft building
        c.drawRect(cx - s * 0.26f, base - s * 0.27f, cx + s * 0.24f, base, fill(tint(0xFF3E3538, st)));
        // Street-art neon cyan & magenta stencil mural stripe
        c.drawRect(cx - s * 0.26f, base - s * 0.10f, cx + s * 0.24f, base - s * 0.04f, fill(0xFF39D2FF));
        c.drawRect(cx - s * 0.16f, base - s * 0.06f, cx + s * 0.08f, base, fill(0xFFFF5E99));
        // Paint drips
        c.drawRect(cx - s * 0.10f, base - s * 0.04f, cx - s * 0.085f, base + s * 0.01f, fill(0xFF39D2FF));
        c.drawRect(cx + s * 0.04f, base - s * 0.04f, cx + s * 0.055f, base + s * 0.015f, fill(0xFFFF5E99));
        // Loft grid windows
        int wc = blend(tint(0xFF667788, st), 0xFFFFDF82, st.windowGlow);
        for (int i = 0; i < 3; i++) {
            float wx = cx - s * 0.19f + i * s * 0.145f;
            if (st.windowGlow > 0.1f) winGlow(c, wx + s * 0.035f, base - s * 0.18f, s * 0.07f, s * 0.07f, st.windowGlow, 0xFFFFC95C);
            c.drawRect(wx, base - s * 0.22f, wx + s * 0.075f, base - s * 0.14f, fill(wc));
        }
    }

    // 7. Airbrush: 1980s smooth retro-futuristic dome house + palm silhouettes
    private static void drawAirbrushDomeHome(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Palm tree silhouettes
        drawPalm(c, cx - s * 0.29f, base, s * 0.26f, tint(0xFF282040, st));
        drawPalm(c, cx + s * 0.30f, base, s * 0.21f, tint(0xFF282040, st));
        // Smooth airbrushed pastel dome
        Paint dome = new Paint(Paint.ANTI_ALIAS_FLAG);
        dome.setShader(new LinearGradient(cx - s * 0.22f, base - s * 0.30f, cx + s * 0.22f, base,
                new int[]{0xFFFF9BD2, 0xFF9C7CF2, 0xFF3E3573}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(cx - s * 0.23f, base - s * 0.28f, cx + s * 0.23f, base + s * 0.06f), s * 0.23f, s * 0.22f, dome);
        c.drawRect(cx - s * 0.25f, base - s * 0.03f, cx + s * 0.25f, base, fill(0xFF56F0FF));
        // Curved panoramic glass
        int wc = blend(0xFF35E0FF, 0xFFFFC870, st.windowGlow);
        winGlow(c, cx, base - s * 0.11f, s * 0.20f, s * 0.08f, Math.max(0.35f, st.windowGlow), 0xFF56F0FF);
        c.drawRoundRect(new RectF(cx - s * 0.13f, base - s * 0.16f, cx + s * 0.13f, base - s * 0.06f), s * 0.05f, s * 0.05f, fill(wc));
    }

    private static void drawPalm(Canvas c, float x, float base, float h, int col) {
        Paint tr = stroke(col, Math.max(4f, h / 18f));
        Path tp = new Path();
        tp.moveTo(x, base);
        tp.quadTo(x - h * 0.08f, base - h * 0.55f, x + h * 0.05f, base - h);
        c.drawPath(tp, tr);
        float tx = x + h * 0.05f, ty = base - h;
        for (int a : new int[]{-150, -110, -40, -10, 20}) {
            double rad = Math.toRadians(a);
            c.drawLine(tx, ty, tx + (float) Math.cos(rad) * h * 0.36f, ty + (float) Math.sin(rad) * h * 0.24f, stroke(col, 3.2f));
        }
    }

    // 8. Digital: Sleek modern timber-and-glass cliffside cabin
    private static void drawGlassCliffCabin(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Dark steel frame cantilevered cabin
        c.drawRect(cx - s * 0.27f, base - s * 0.25f, cx + s * 0.27f, base, fill(tint(0xFF28303B, st)));
        // Warm cedar wood soffit panel
        c.drawRect(cx - s * 0.27f, base - s * 0.25f, cx - s * 0.09f, base, fill(tint(0xFFA86F45, st)));
        // Massive panoramic glowing window
        int gc = blend(tint(0xFF66B2D6, st), 0xFFFFD885, Math.max(0.18f, st.windowGlow));
        if (st.windowGlow > 0.08f) winGlow(c, cx + s * 0.08f, base - s * 0.125f, s * 0.26f, s * 0.18f, st.windowGlow, 0xFFFFC966);
        c.drawRect(cx - s * 0.06f, base - s * 0.21f, cx + s * 0.23f, base - s * 0.04f, fill(gc));
        c.drawLine(cx + s * 0.085f, base - s * 0.21f, cx + s * 0.085f, base - s * 0.04f, stroke(tint(0xFF28303B, st), 3f));
        // Sleek slanted roofline
        c.drawRect(cx - s * 0.30f, base - s * 0.28f, cx + s * 0.30f, base - s * 0.24f, fill(tint(0xFF1A2028, st)));
    }

    // 9. Mixed Media: Torn-paper collage townhouse
    private static void drawCollageTownhouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        c.drawRect(cx - s * 0.22f, base - s * 0.30f, cx + s * 0.22f, base, fill(tint(0xFFF0E4CA, st)));
        // Mismatched teal scrap panel
        c.drawRect(cx - s * 0.22f, base - s * 0.15f, cx + s * 0.02f, base, fill(tint(0xFF4F8E8B, st)));
        // Diagonal kraft-paper roof scrap
        Path rf = new Path();
        rf.moveTo(cx - s * 0.26f, base - s * 0.28f);
        rf.lineTo(cx - s * 0.02f, base - s * 0.42f);
        rf.lineTo(cx + s * 0.25f, base - s * 0.26f);
        rf.close();
        c.drawPath(rf, fill(tint(0xFFD97254, st)));
        // Masking tape strip across roof corner
        c.save();
        c.rotate(-22f, cx - s * 0.15f, base - s * 0.33f);
        c.drawRect(cx - s * 0.21f, base - s * 0.35f, cx - s * 0.09f, base - s * 0.31f, fill(0xB8F5EBC6));
        c.restore();
        // Sketchy ink border & windows
        c.drawRect(cx - s * 0.22f, base - s * 0.30f, cx + s * 0.22f, base, stroke(0xCC22201E, 2.2f));
        int wc = blend(tint(0xFF6B7F94, st), 0xFFFFDF8E, st.windowGlow);
        c.drawRect(cx + s * 0.07f, base - s * 0.23f, cx + s * 0.16f, base - s * 0.14f, fill(wc));
        c.drawRect(cx - s * 0.14f, base - s * 0.11f, cx - s * 0.05f, base, fill(tint(0xFFD9A441, st)));
    }

    // 10. Traditional Cel Animation: steep-gable fairy-tale cottage
    private static void drawFairyGableCottage(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        int ink = 0xFF281F1D;
        c.drawRect(cx - s * 0.20f, base - s * 0.21f, cx + s * 0.20f, base, fill(tint(0xFFF5E6C8, st)));
        c.drawRect(cx - s * 0.20f, base - s * 0.21f, cx + s * 0.20f, base, stroke(ink, 2.5f));
        // Curved brick chimney
        c.drawRoundRect(new RectF(cx + s * 0.10f, base - s * 0.39f, cx + s * 0.16f, base - s * 0.22f), 4f, 4f, fill(tint(0xFF9C4D3B, st)));
        // Steep witch-hat storybook gable roof
        Path roof = new Path();
        roof.moveTo(cx - s * 0.27f, base - s * 0.19f);
        roof.quadTo(cx - s * 0.08f, base - s * 0.34f, cx, base - s * 0.45f);
        roof.quadTo(cx + s * 0.08f, base - s * 0.34f, cx + s * 0.27f, base - s * 0.19f);
        roof.close();
        c.drawPath(roof, fill(tint(0xFF7D3D4A, st)));
        c.drawPath(roof, stroke(ink, 2.6f));
        // Timber beams + round door
        c.drawLine(cx, base - s * 0.44f, cx, base - s * 0.19f, stroke(ink, 1.8f));
        c.drawRoundRect(new RectF(cx - s * 0.055f, base - s * 0.13f, cx + s * 0.055f, base), s * 0.055f, s * 0.055f, fill(tint(0xFF6B4C35, st)));
        int wc = blend(tint(0xFF7BC8E2, st), 0xFFFFE28A, st.windowGlow);
        winGlow(c, cx - s * 0.12f, base - s * 0.11f, s * 0.06f, s * 0.06f, st.windowGlow, 0xFFFFC966);
        c.drawCircle(cx - s * 0.12f, base - s * 0.11f, s * 0.032f, fill(wc));
        c.drawCircle(cx - s * 0.12f, base - s * 0.11f, s * 0.032f, stroke(ink, 2f));
        c.drawCircle(cx + s * 0.12f, base - s * 0.11f, s * 0.032f, fill(wc));
        c.drawCircle(cx + s * 0.12f, base - s * 0.11f, s * 0.032f, stroke(ink, 2f));
    }

    // 11. 2D Digital & Vector: clean geometric A-frame cabin + crisp pines
    private static void drawVectorAFrameCabin(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        drawPine(c, cx - s * 0.28f, base, s * 0.26f, tint(0xFF2D6A5B, st));
        drawPine(c, cx - s * 0.20f, base, s * 0.19f, tint(0xFF3E8C75, st));
        drawPine(c, cx + s * 0.27f, base, s * 0.23f, tint(0xFF2D6A5B, st));
        // Clean A-frame triangle
        Path tri = new Path();
        tri.moveTo(cx - s * 0.22f, base);
        tri.lineTo(cx, base - s * 0.40f);
        tri.lineTo(cx + s * 0.22f, base);
        tri.close();
        c.drawPath(tri, fill(tint(0xFFD9644A, st)));
        // Crisp inner timber face
        Path inner = new Path();
        inner.moveTo(cx - s * 0.16f, base);
        inner.lineTo(cx, base - s * 0.30f);
        inner.lineTo(cx + s * 0.16f, base);
        inner.close();
        c.drawPath(inner, fill(tint(0xFFF4E4C8, st)));
        // Glowing triangular loft window
        int wc = blend(tint(0xFF4F92B8, st), 0xFFFFDF82, st.windowGlow);
        if (st.windowGlow > 0.1f) winGlow(c, cx, base - s * 0.14f, s * 0.16f, s * 0.14f, st.windowGlow, 0xFFFFCC66);
        Path wTri = new Path();
        wTri.moveTo(cx - s * 0.08f, base - s * 0.08f);
        wTri.lineTo(cx, base - s * 0.24f);
        wTri.lineTo(cx + s * 0.08f, base - s * 0.08f);
        wTri.close();
        c.drawPath(wTri, fill(wc));
        c.drawRect(cx - s * 0.03f, base - s * 0.08f, cx + s * 0.03f, base, fill(tint(0xFF3E4A59, st)));
    }

    private static void drawPine(Canvas c, float x, float base, float h, int col) {
        Path p = new Path();
        p.moveTo(x - h * 0.28f, base);
        p.lineTo(x, base - h);
        p.lineTo(x + h * 0.28f, base);
        p.close();
        c.drawPath(p, fill(col));
    }

    // 12. 3D CGI Animation: Pixar-style rounded soft-shaded turret cottage
    private static void drawCgiTurretCottage(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Soft ambient occlusion ground shadow
        c.drawOval(new RectF(cx - s * 0.30f, base - s * 0.04f, cx + s * 0.30f, base + s * 0.04f), fill(0x44000000));
        // Rounded main body with smooth 3D gradient
        Paint wp = new Paint(Paint.ANTI_ALIAS_FLAG);
        wp.setShader(new LinearGradient(cx - s * 0.2f, 0f, cx + s * 0.2f, 0f,
                tint(0xFFFFF4E0, st), tint(0xFFCBBBA4, st), Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(cx - s * 0.22f, base - s * 0.24f, cx + s * 0.14f, base), s * 0.05f, s * 0.05f, wp);
        // Side turret tower
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setShader(new LinearGradient(cx + s * 0.04f, 0f, cx + s * 0.24f, 0f,
                tint(0xFFF6E8CE, st), tint(0xFFBBA990, st), Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(cx + s * 0.04f, base - s * 0.30f, cx + s * 0.23f, base), s * 0.05f, s * 0.05f, tp);
        // Conical shaded roof on turret
        Path cone = new Path();
        cone.moveTo(cx + s * 0.00f, base - s * 0.28f);
        cone.lineTo(cx + s * 0.135f, base - s * 0.45f);
        cone.lineTo(cx + s * 0.27f, base - s * 0.28f);
        cone.close();
        c.drawPath(cone, fill(tint(0xFF3E6BA8, st)));
        // Main rounded roof
        c.drawRoundRect(new RectF(cx - s * 0.26f, base - s * 0.28f, cx + s * 0.14f, base - s * 0.19f), s * 0.045f, s * 0.045f, fill(tint(0xFF4A7EC2, st)));
        // Glowing round window
        int wc = blend(tint(0xFF8BD3F5, st), 0xFFFFE58A, st.windowGlow);
        winGlow(c, cx - s * 0.06f, base - s * 0.12f, s * 0.09f, s * 0.09f, st.windowGlow, 0xFFFFCE6B);
        c.drawCircle(cx - s * 0.06f, base - s * 0.12f, s * 0.045f, fill(wc));
        c.drawCircle(cx + s * 0.135f, base - s * 0.20f, s * 0.032f, fill(wc));
    }

    // 13. Stop-Motion & Claymation: chunky lumpy polymer-clay cottage
    private static void drawClaymationCottage(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        c.drawOval(new RectF(cx - s * 0.29f, base - s * 0.04f, cx + s * 0.29f, base + s * 0.04f), fill(0x55000000));
        // Thick chunky clay walls
        Paint wall = new Paint(Paint.ANTI_ALIAS_FLAG);
        wall.setShader(new RadialGradient(cx - s * 0.08f, base - s * 0.18f, s * 0.28f,
                tint(0xFFF5D8B3, st), tint(0xFFC49D78, st), Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(cx - s * 0.22f, base - s * 0.24f, cx + s * 0.22f, base), s * 0.08f, s * 0.08f, wall);
        // Sculpted scalloped chunky clay roof blobs
        Paint roof = fill(tint(0xFFD1604A, st));
        c.drawRoundRect(new RectF(cx - s * 0.27f, base - s * 0.30f, cx + s * 0.27f, base - s * 0.19f), s * 0.06f, s * 0.06f, roof);
        c.drawCircle(cx - s * 0.14f, base - s * 0.29f, s * 0.09f, roof);
        c.drawCircle(cx, base - s * 0.34f, s * 0.11f, roof);
        c.drawCircle(cx + s * 0.14f, base - s * 0.29f, s * 0.09f, roof);
        // Fat sculpted door & windows
        c.drawRoundRect(new RectF(cx - s * 0.06f, base - s * 0.13f, cx + s * 0.06f, base), s * 0.05f, s * 0.05f, fill(tint(0xFF4F8E6F, st)));
        int wc = blend(tint(0xFF8CC5DB, st), 0xFFFFDF82, st.windowGlow);
        c.drawCircle(cx - s * 0.14f, base - s * 0.11f, s * 0.036f, fill(wc));
        c.drawCircle(cx + s * 0.14f, base - s * 0.11f, s * 0.036f, fill(wc));
    }

    // 14. Cut-Out Animation: layered folded construction-paper house with drop shadows
    private static void drawCutOutPaperHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Drop shadow under entire paper house
        c.drawRect(cx - s * 0.20f + 5f, base - s * 0.25f + 6f, cx + s * 0.20f + 5f, base + 6f, fill(0x55000000));
        // Paper body
        c.drawRect(cx - s * 0.20f, base - s * 0.25f, cx + s * 0.20f, base, fill(tint(0xFFEDE2C7, st)));
        // Roof shadow + folded paper roof triangle
        Path r = new Path();
        r.moveTo(cx - s * 0.26f, base - s * 0.24f);
        r.lineTo(cx, base - s * 0.42f);
        r.lineTo(cx + s * 0.26f, base - s * 0.24f);
        r.close();
        c.save(); c.translate(4f, 5f); c.drawPath(r, fill(0x55000000)); c.restore();
        c.drawPath(r, fill(tint(0xFFC85B43, st)));
        // Subtle fold center line
        c.drawLine(cx, base - s * 0.42f, cx, base, stroke(0x28000000, 1.8f));
        // Paper-cut door & windows
        c.drawRect(cx - s * 0.05f, base - s * 0.12f, cx + s * 0.05f, base, fill(tint(0xFF3A6F73, st)));
        int wc = blend(tint(0xFF83B8C7, st), 0xFFFFDF82, st.windowGlow);
        c.drawRect(cx - s * 0.16f, base - s * 0.18f, cx - s * 0.08f, base - s * 0.10f, fill(wc));
        c.drawRect(cx + s * 0.08f, base - s * 0.18f, cx + s * 0.16f, base - s * 0.10f, fill(wc));
    }

    // 15. Rotoscoping: expressive double-traced sketchy indie-film house
    private static void drawRotoscopeHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        c.drawRect(cx - s * 0.22f, base - s * 0.24f, cx + s * 0.22f, base, fill(tint(0xFFD8C9B5, st)));
        Path roof = new Path();
        roof.moveTo(cx - s * 0.27f, base - s * 0.22f);
        roof.lineTo(cx, base - s * 0.40f);
        roof.lineTo(cx + s * 0.27f, base - s * 0.22f);
        roof.close();
        c.drawPath(roof, fill(tint(0xFF7B4A52, st)));
        // Double offset traced ink lines
        Paint sk = stroke(isDay ? 0xDD1B1D24 : 0xDDEEE8DC, 2.0f);
        c.drawRect(cx - s * 0.22f, base - s * 0.24f, cx + s * 0.22f, base, sk);
        c.drawRect(cx - s * 0.21f, base - s * 0.25f, cx + s * 0.23f, base - 2f, stroke(isDay ? 0x771B1D24 : 0x77EEE8DC, 1.4f));
        c.drawPath(roof, sk);
        c.save(); c.translate(3f, -2f); c.drawPath(roof, stroke(isDay ? 0x771B1D24 : 0x77EEE8DC, 1.4f)); c.restore();
        int wc = blend(tint(0xFF6B8599, st), 0xFFFFDF8E, st.windowGlow);
        c.drawRect(cx - s * 0.14f, base - s * 0.17f, cx - s * 0.05f, base - s * 0.08f, fill(wc));
        c.drawRect(cx - s * 0.14f, base - s * 0.17f, cx - s * 0.05f, base - s * 0.08f, sk);
        c.drawRect(cx + s * 0.06f, base - s * 0.13f, cx + s * 0.14f, base, sk);
    }

    // 16. Motion Graphics & Whiteboard: clean marker sketch doodle house
    private static void drawWhiteboardSketchHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        int ink = isDay ? 0xFF1F3B5C : 0xFFE2E8F0;
        Paint sk = stroke(ink, Math.max(2.6f, s / 80f));
        c.drawRect(cx - s * 0.22f, base - s * 0.24f, cx + s * 0.22f, base, sk);
        Path roof = new Path();
        roof.moveTo(cx - s * 0.28f, base - s * 0.23f);
        roof.lineTo(cx, base - s * 0.44f);
        roof.lineTo(cx + s * 0.28f, base - s * 0.23f);
        c.drawPath(roof, stroke(isDay ? 0xFFD95F43 : 0xFFFCA5A5, Math.max(2.8f, s / 76f)));
        c.drawRect(cx - s * 0.05f, base - s * 0.12f, cx + s * 0.05f, base, stroke(isDay ? 0xFF2D7A68 : 0xFF86EFAC, 2.6f));
        if (st.windowGlow > 0.1f) {
            Paint wg = fill(0x99FDE68A);
            c.drawRect(cx - s * 0.17f, base - s * 0.17f, cx - s * 0.09f, base - s * 0.09f, wg);
            c.drawRect(cx + s * 0.09f, base - s * 0.17f, cx + s * 0.17f, base - s * 0.09f, wg);
        }
        c.drawRect(cx - s * 0.17f, base - s * 0.17f, cx - s * 0.09f, base - s * 0.09f, sk);
        c.drawRect(cx + s * 0.09f, base - s * 0.17f, cx + s * 0.17f, base - s * 0.09f, sk);
    }

    // 17. Rubber Hose: 1930s monochrome sepia bouncing cartoon house with smiling face!
    private static void drawRubberHoseHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        int ink = 0xFF1A1816;
        int wall = isDay ? 0xFFF4ECDA : 0xFF6B6559;
        int roofC = isDay ? 0xFF3E3932 : 0xFF2A2622;
        Paint ol = stroke(ink, Math.max(3f, s / 72f));

        // Tilted bouncing chimney
        c.save(); c.rotate(14f, cx + s * 0.12f, base - s * 0.28f);
        c.drawRect(cx + s * 0.09f, base - s * 0.43f, cx + s * 0.16f, base - s * 0.24f, fill(roofC));
        c.drawRect(cx + s * 0.09f, base - s * 0.43f, cx + s * 0.16f, base - s * 0.24f, ol);
        c.restore();

        // Squashy curved walls
        Path w = new Path();
        w.moveTo(cx - s * 0.22f, base);
        w.quadTo(cx - s * 0.26f, base - s * 0.13f, cx - s * 0.20f, base - s * 0.24f);
        w.lineTo(cx + s * 0.20f, base - s * 0.24f);
        w.quadTo(cx + s * 0.26f, base - s * 0.13f, cx + s * 0.22f, base);
        w.close();
        c.drawPath(w, fill(wall));
        c.drawPath(w, ol);

        // Bouncy curving roof
        Path rf = new Path();
        rf.moveTo(cx - s * 0.28f, base - s * 0.21f);
        rf.quadTo(cx, base - s * 0.46f, cx + s * 0.28f, base - s * 0.21f);
        rf.close();
        c.drawPath(rf, fill(roofC));
        c.drawPath(rf, ol);

        // Pie-eyed windows + smiling curved door!
        int wc = st.windowGlow > 0.1f ? 0xFFF7E5B4 : 0xFF1A1816;
        c.drawCircle(cx - s * 0.12f, base - s * 0.15f, s * 0.042f, fill(wc));
        c.drawCircle(cx - s * 0.12f, base - s * 0.15f, s * 0.042f, ol);
        c.drawCircle(cx + s * 0.12f, base - s * 0.15f, s * 0.042f, fill(wc));
        c.drawCircle(cx + s * 0.12f, base - s * 0.15f, s * 0.042f, ol);
        c.drawArc(new RectF(cx - s * 0.09f, base - s * 0.14f, cx + s * 0.09f, base - s * 0.02f), 10f, 160f, false, ol);
    }

    // 18. Chibi: adorable kawaii spotted toadstool/mushroom cottage!
    private static void drawChibiMushroomHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        Paint ol = stroke(0xFF4A312C, Math.max(3f, s / 68f));
        // Chubby mushroom stalk walls
        RectF stalk = new RectF(cx - s * 0.19f, base - s * 0.24f, cx + s * 0.19f, base);
        c.drawRoundRect(stalk, s * 0.09f, s * 0.08f, fill(isDay ? 0xFFFFF4E3 : 0xFF564B63));
        c.drawRoundRect(stalk, s * 0.09f, s * 0.08f, ol);
        // Giant cute domed spotted mushroom cap roof!
        RectF cap = new RectF(cx - s * 0.31f, base - s * 0.45f, cx + s * 0.31f, base - s * 0.12f);
        c.drawArc(cap, 180f, 180f, true, fill(isDay ? 0xFFFF7E9D : 0xFF7D4B6B));
        c.drawArc(cap, 180f, 180f, true, ol);
        // Cream mushroom spots
        Paint spot = fill(isDay ? 0xFFFFF6EA : 0xFFD9C7D8);
        c.drawCircle(cx - s * 0.14f, base - s * 0.33f, s * 0.045f, spot);
        c.drawCircle(cx + s * 0.04f, base - s * 0.39f, s * 0.038f, spot);
        c.drawCircle(cx + s * 0.16f, base - s * 0.31f, s * 0.034f, spot);
        // Cute arched door + rosy blush cheeks + round window
        c.drawRoundRect(new RectF(cx - s * 0.06f, base - s * 0.13f, cx + s * 0.06f, base), s * 0.06f, s * 0.06f, fill(isDay ? 0xFF7EC9B7 : 0xFF3E4A5C));
        c.drawRoundRect(new RectF(cx - s * 0.06f, base - s * 0.13f, cx + s * 0.06f, base), s * 0.06f, s * 0.06f, ol);
        int wc = st.windowGlow > 0.1f ? 0xFFFFE58F : 0xFFB0E2FF;
        c.drawCircle(cx - s * 0.11f, base - s * 0.10f, s * 0.035f, fill(wc));
        c.drawCircle(cx - s * 0.11f, base - s * 0.10f, s * 0.035f, ol);
        c.drawCircle(cx + s * 0.11f, base - s * 0.10f, s * 0.035f, fill(wc));
        c.drawCircle(cx + s * 0.11f, base - s * 0.10f, s * 0.035f, ol);
    }

    // 19. Western Action / Saturday Morning: dramatic angular cliffside villa
    private static void drawActionCliffVilla(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Sharp dark angular shadow cast behind
        Path bld = new Path();
        bld.moveTo(cx - s * 0.28f, base);
        bld.lineTo(cx - s * 0.24f, base - s * 0.28f);
        bld.lineTo(cx - s * 0.02f, base - s * 0.40f);
        bld.lineTo(cx + s * 0.28f, base - s * 0.22f);
        bld.lineTo(cx + s * 0.26f, base);
        bld.close();
        c.drawPath(bld, fill(tint(0xFF283447, st)));
        c.drawPath(bld, stroke(0xFF10131A, 3f));
        // Punchy sunlit cel-shaded wall facet
        Path lit = new Path();
        lit.moveTo(cx - s * 0.24f, base - s * 0.28f);
        lit.lineTo(cx - s * 0.02f, base - s * 0.40f);
        lit.lineTo(cx + s * 0.06f, base - s * 0.16f);
        lit.lineTo(cx - s * 0.28f, base);
        lit.close();
        c.drawPath(lit, fill(tint(0xFF47638A, st)));
        // Glowing electric amber/cyan visor windows
        int wc = isDay ? 0xFFFFD154 : 0xFF56E0FF;
        c.drawRect(cx - s * 0.16f, base - s * 0.20f, cx + s * 0.16f, base - s * 0.13f, fill(wc));
        c.drawRect(cx - s * 0.16f, base - s * 0.20f, cx + s * 0.16f, base - s * 0.13f, stroke(0xFF10131A, 2.5f));
    }

    // 20. Adult Animated Sitcom: classic flat suburban family house + garage + picket fence!
    private static void drawSitcomSuburbanHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        Paint ol = stroke(0xFF1B1D24, 2.4f);
        // Main two-story pink/yellow house + attached garage
        c.drawRect(cx - s * 0.25f, base - s * 0.24f, cx + s * 0.08f, base, fill(tint(0xFFF5D58D, st)));
        c.drawRect(cx - s * 0.25f, base - s * 0.24f, cx + s * 0.08f, base, ol);
        c.drawRect(cx + s * 0.08f, base - s * 0.18f, cx + s * 0.27f, base, fill(tint(0xFFECD084, st)));
        c.drawRect(cx + s * 0.08f, base - s * 0.18f, cx + s * 0.27f, base, ol);
        // Garage door
        c.drawRect(cx + s * 0.11f, base - s * 0.12f, cx + s * 0.24f, base, fill(tint(0xFFEEE8DC, st)));
        c.drawRect(cx + s * 0.11f, base - s * 0.12f, cx + s * 0.24f, base, ol);
        // Roofs
        Path r1 = new Path();
        r1.moveTo(cx - s * 0.28f, base - s * 0.24f);
        r1.lineTo(cx - s * 0.085f, base - s * 0.37f);
        r1.lineTo(cx + s * 0.11f, base - s * 0.24f);
        r1.close();
        c.drawPath(r1, fill(tint(0xFF7D564E, st)));
        c.drawPath(r1, ol);
        c.drawRect(cx + s * 0.08f, base - s * 0.21f, cx + s * 0.29f, base - s * 0.18f, fill(tint(0xFF7D564E, st)));
        // Door & windows
        c.drawRect(cx - s * 0.12f, base - s * 0.12f, cx - s * 0.05f, base, fill(tint(0xFFC84B3E, st)));
        c.drawRect(cx - s * 0.12f, base - s * 0.12f, cx - s * 0.05f, base, ol);
        int wc = blend(tint(0xFF8CD5FA, st), 0xFFFFE58A, st.windowGlow);
        c.drawRect(cx - s * 0.21f, base - s * 0.17f, cx - s * 0.15f, base - s * 0.10f, fill(wc));
        c.drawRect(cx - s * 0.21f, base - s * 0.17f, cx - s * 0.15f, base - s * 0.10f, ol);
        c.drawRect(cx - s * 0.02f, base - s * 0.17f, cx + s * 0.04f, base - s * 0.10f, fill(wc));
        c.drawRect(cx - s * 0.02f, base - s * 0.17f, cx + s * 0.04f, base - s * 0.10f, ol);
        // Little white picket fence at edges
        Paint fp = fill(tint(0xFFFAF6EE, st));
        for (int i = 0; i < 3; i++) {
            float fx = cx - s * 0.34f + i * s * 0.03f;
            c.drawRect(fx, base - s * 0.06f, fx + s * 0.018f, base, fp);
        }
    }

    // 21. Mid-Century Modern (UPA Style): iconic 1950s butterfly-roof house!
    private static void drawUpaButterflyHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Atomic offset shadow block
        c.drawRect(cx - s * 0.27f, base - s * 0.22f, cx + s * 0.25f, base, fill(isDay ? 0xFF2C3E50 : 0xFF1A252F));
        // Cream & teal offset color planes
        c.drawRect(cx - s * 0.22f, base - s * 0.23f, cx + s * 0.28f, base - s * 0.01f, fill(tint(0xFFEDE2C7, st)));
        c.drawRect(cx + s * 0.10f, base - s * 0.23f, cx + s * 0.28f, base - s * 0.01f, fill(tint(0xFF3E8C84, st)));
        // Iconic 1950s V-shaped butterfly roof!
        Path bRoof = new Path();
        bRoof.moveTo(cx - s * 0.31f, base - s * 0.34f);
        bRoof.lineTo(cx, base - s * 0.24f);
        bRoof.lineTo(cx + s * 0.33f, base - s * 0.38f);
        bRoof.lineTo(cx + s * 0.31f, base - s * 0.32f);
        bRoof.lineTo(cx, base - s * 0.19f);
        bRoof.lineTo(cx - s * 0.29f, base - s * 0.29f);
        bRoof.close();
        c.drawPath(bRoof, fill(tint(0xFFE06B47, st)));
        // Coral retro door & atomic tall windows
        c.drawRect(cx + s * 0.15f, base - s * 0.14f, cx + s * 0.22f, base - s * 0.01f, fill(tint(0xFFE06B47, st)));
        int wc = blend(tint(0xFF5FA3A0, st), 0xFFF5D06B, st.windowGlow);
        c.drawRect(cx - s * 0.16f, base - s * 0.20f, cx - s * 0.02f, base - s * 0.06f, fill(wc));
        c.drawRect(cx + s * 0.01f, base - s * 0.20f, cx + s * 0.08f, base - s * 0.06f, fill(wc));
    }

    // 22. Print & Comic Cartoons: bold black-ink Sunday-strip townhouse with dormer
    private static void drawComicStripHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        Paint ol = stroke(0xFF101218, Math.max(3.2f, s / 68f));
        c.drawRect(cx - s * 0.23f, base - s * 0.26f, cx + s * 0.23f, base, fill(tint(0xFFFFF4DC, st)));
        c.drawRect(cx - s * 0.23f, base - s * 0.26f, cx + s * 0.23f, base, ol);
        Path roof = new Path();
        roof.moveTo(cx - s * 0.28f, base - s * 0.25f);
        roof.lineTo(cx, base - s * 0.42f);
        roof.lineTo(cx + s * 0.28f, base - s * 0.25f);
        roof.close();
        c.drawPath(roof, fill(tint(0xFFE65345, st)));
        c.drawPath(roof, ol);
        // Comic dormer attic window
        c.drawRect(cx - s * 0.06f, base - s * 0.34f, cx + s * 0.06f, base - s * 0.25f, fill(tint(0xFFFFF4DC, st)));
        c.drawRect(cx - s * 0.06f, base - s * 0.34f, cx + s * 0.06f, base - s * 0.25f, ol);
        // Bold inked door & windows
        int wc = blend(tint(0xFF5DC4F0, st), 0xFFFFDF6B, st.windowGlow);
        c.drawRect(cx - s * 0.17f, base - s * 0.18f, cx - s * 0.08f, base - s * 0.09f, fill(wc));
        c.drawRect(cx - s * 0.17f, base - s * 0.18f, cx - s * 0.08f, base - s * 0.09f, ol);
        c.drawRect(cx + s * 0.08f, base - s * 0.18f, cx + s * 0.17f, base - s * 0.09f, fill(wc));
        c.drawRect(cx + s * 0.08f, base - s * 0.18f, cx + s * 0.17f, base - s * 0.09f, ol);
        c.drawRect(cx - s * 0.04f, base - s * 0.13f, cx + s * 0.04f, base, fill(tint(0xFF3E6BA8, st)));
        c.drawRect(cx - s * 0.04f, base - s * 0.13f, cx + s * 0.04f, base, ol);
    }

    // 23. Art Nouveau: ornate curved Belle Epoque house with dome turret, stained-glass arch & whiplash vines
    private static void drawArtNouveauTownhouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        int gold = tint(0xFFCFA85A, st);
        int sage = tint(0xFF4B7568, st);
        Paint ol = stroke(gold, Math.max(1.8f, s / 115f));
        // Main limestone facade with curved top gable
        Path wall = new Path();
        wall.moveTo(cx - s * 0.22f, base);
        wall.lineTo(cx - s * 0.22f, base - s * 0.26f);
        wall.quadTo(cx, base - s * 0.42f, cx + s * 0.22f, base - s * 0.26f);
        wall.lineTo(cx + s * 0.22f, base);
        wall.close();
        c.drawPath(wall, fill(tint(0xFFF2E6CA, st)));
        c.drawPath(wall, ol);
        // Side curved copper turret dome
        c.drawRect(cx + s * 0.17f, base - s * 0.30f, cx + s * 0.26f, base, fill(tint(0xFFE7DAC0, st)));
        Path dome = new Path();
        dome.moveTo(cx + s * 0.15f, base - s * 0.30f);
        dome.quadTo(cx + s * 0.215f, base - s * 0.44f, cx + s * 0.28f, base - s * 0.30f);
        dome.close();
        c.drawPath(dome, fill(sage));
        c.drawPath(dome, ol);
        // Arched stained-glass upper window
        int wc = blend(tint(0xFF6DA69C, st), 0xFFF7D57E, st.windowGlow);
        winGlow(c, cx, base - s * 0.22f, s * 0.10f, s * 0.08f, st.windowGlow, 0xFFE8BE60);
        c.drawArc(new RectF(cx - s * 0.08f, base - s * 0.30f, cx + s * 0.08f, base - s * 0.14f), 180f, 180f, true, fill(wc));
        c.drawArc(new RectF(cx - s * 0.08f, base - s * 0.30f, cx + s * 0.08f, base - s * 0.14f), 180f, 180f, true, ol);
        // Whiplash wrought-iron curved arch doorway
        c.drawRoundRect(new RectF(cx - s * 0.06f, base - s * 0.15f, cx + s * 0.06f, base), s * 0.06f, s * 0.06f, fill(sage));
        c.drawRoundRect(new RectF(cx - s * 0.06f, base - s * 0.15f, cx + s * 0.06f, base), s * 0.06f, s * 0.06f, ol);
        // Decorative curling side vines
        Paint vine = stroke(sage, Math.max(1.6f, s / 130f));
        Path vl = new Path();
        vl.moveTo(cx - s * 0.22f, base);
        vl.cubicTo(cx - s * 0.27f, base - s * 0.09f, cx - s * 0.18f, base - s * 0.18f, cx - s * 0.23f, base - s * 0.24f);
        c.drawPath(vl, vine);
    }

    // 24. Soft Illustration: airy dreamy pastel cottage with blossom trees and rounded peach windows
    private static void drawSoftIllustrationCottage(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        // Fluffy blossom trees
        c.drawRect(cx - s * 0.29f, base - s * 0.13f, cx - s * 0.27f, base, fill(tint(0xFF9E877E, st)));
        c.drawCircle(cx - s * 0.28f, base - s * 0.18f, s * 0.075f, fill(tint(0xFFF2C6CE, st)));
        c.drawCircle(cx - s * 0.23f, base - s * 0.15f, s * 0.048f, fill(tint(0xFFE7B3BF, st)));
        c.drawRect(cx + s * 0.27f, base - s * 0.11f, cx + s * 0.29f, base, fill(tint(0xFF9E877E, st)));
        c.drawCircle(cx + s * 0.28f, base - s * 0.15f, s * 0.060f, fill(tint(0xFFC8DEC8, st)));
        // Soft rounded cottage body
        c.drawRoundRect(new RectF(cx - s * 0.21f, base - s * 0.22f, cx + s * 0.21f, base), s * 0.035f, s * 0.035f, fill(tint(0xFFFCF3E8, st)));
        // Gentle dusty-rose curved roof
        Path roof = new Path();
        roof.moveTo(cx - s * 0.26f, base - s * 0.20f);
        roof.quadTo(cx, base - s * 0.42f, cx + s * 0.26f, base - s * 0.20f);
        roof.close();
        c.drawPath(roof, fill(tint(0xFFD1939E, st)));
        // Warm dreamy glowing windows
        int wc = blend(tint(0xFFB4C9D6, st), 0xFFFFDF9E, st.windowGlow);
        winGlow(c, cx - s * 0.11f, base - s * 0.11f, s * 0.06f, s * 0.06f, st.windowGlow, 0xFFFFC982);
        winGlow(c, cx + s * 0.11f, base - s * 0.11f, s * 0.06f, s * 0.06f, st.windowGlow, 0xFFFFC982);
        c.drawRoundRect(new RectF(cx - s * 0.145f, base - s * 0.145f, cx - s * 0.075f, base - s * 0.075f), s * 0.025f, s * 0.025f, fill(wc));
        c.drawRoundRect(new RectF(cx + s * 0.075f, base - s * 0.145f, cx + s * 0.145f, base - s * 0.075f), s * 0.025f, s * 0.025f, fill(wc));
        c.drawRoundRect(new RectF(cx - s * 0.045f, base - s * 0.125f, cx + s * 0.045f, base), s * 0.04f, s * 0.04f, fill(tint(0xFF9EB5A8, st)));
    }

    // 25. Illustration: editorial picture-book mansard house with brick chimney & garden shrubs
    private static void drawEditorialIllustrationHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        Paint ol = stroke(isDay ? 0xFF332D2B : 0xFF1A1615, Math.max(1.8f, s / 120f));
        // Brick chimney
        c.drawRect(cx + s * 0.11f, base - s * 0.40f, cx + s * 0.17f, base - s * 0.25f, fill(tint(0xFFA85C47, st)));
        c.drawRect(cx + s * 0.11f, base - s * 0.40f, cx + s * 0.17f, base - s * 0.25f, ol);
        // Warm ochre body
        c.drawRect(cx - s * 0.21f, base - s * 0.23f, cx + s * 0.21f, base, fill(tint(0xFFEBD2A4, st)));
        c.drawRect(cx - s * 0.21f, base - s * 0.23f, cx + s * 0.21f, base, ol);
        // Slate mansard roof
        Path roof = new Path();
        roof.moveTo(cx - s * 0.25f, base - s * 0.22f);
        roof.lineTo(cx - s * 0.15f, base - s * 0.36f);
        roof.lineTo(cx + s * 0.15f, base - s * 0.36f);
        roof.lineTo(cx + s * 0.25f, base - s * 0.22f);
        roof.close();
        c.drawPath(roof, fill(tint(0xFF475C6C, st)));
        c.drawPath(roof, ol);
        // Dormer + glowing windows
        int wc = blend(tint(0xFF7D9DB3, st), 0xFFF7D47A, st.windowGlow);
        c.drawRect(cx - s * 0.045f, base - s * 0.33f, cx + s * 0.045f, base - s * 0.24f, fill(wc));
        c.drawRect(cx - s * 0.045f, base - s * 0.33f, cx + s * 0.045f, base - s * 0.24f, ol);
        winGlow(c, cx - s * 0.12f, base - s * 0.12f, s * 0.06f, s * 0.07f, st.windowGlow, 0xFFF5C16C);
        winGlow(c, cx + s * 0.12f, base - s * 0.12f, s * 0.06f, s * 0.07f, st.windowGlow, 0xFFF5C16C);
        c.drawRect(cx - s * 0.155f, base - s * 0.16f, cx - s * 0.085f, base - s * 0.08f, fill(wc));
        c.drawRect(cx - s * 0.155f, base - s * 0.16f, cx - s * 0.085f, base - s * 0.08f, ol);
        c.drawRect(cx + s * 0.085f, base - s * 0.16f, cx + s * 0.155f, base - s * 0.08f, fill(wc));
        c.drawRect(cx + s * 0.085f, base - s * 0.16f, cx + s * 0.155f, base - s * 0.08f, ol);
        c.drawRect(cx - s * 0.04f, base - s * 0.14f, cx + s * 0.04f, base, fill(tint(0xFF7D4B3B, st)));
        c.drawRect(cx - s * 0.04f, base - s * 0.14f, cx + s * 0.04f, base, ol);
        // Shrubs
        c.drawCircle(cx - s * 0.24f, base - s * 0.045f, s * 0.048f, fill(tint(0xFF5D7F57, st)));
        c.drawCircle(cx + s * 0.24f, base - s * 0.042f, s * 0.045f, fill(tint(0xFF4D6B4A, st)));
    }

    // 26. Pop Art: bold Warhol/Lichtenstein primary color blocks with thick black outlines
    private static void drawPopArtHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        Paint ol = stroke(0xFF0A0A0C, Math.max(3.6f, s / 58f));
        // Offset neon shadow silhouette
        c.drawRect(cx - s * 0.20f, base - s * 0.24f, cx + s * 0.28f, base + s * 0.01f, fill(tint(0xFFE6007A, st)));
        // Electric yellow main block + cyan wing
        c.drawRect(cx - s * 0.24f, base - s * 0.26f, cx + s * 0.08f, base, fill(tint(0xFFFFE500, st)));
        c.drawRect(cx + s * 0.08f, base - s * 0.26f, cx + s * 0.24f, base, fill(tint(0xFF00C2FF, st)));
        c.drawRect(cx - s * 0.24f, base - s * 0.26f, cx + s * 0.24f, base, ol);
        // Bold red pitched roof
        Path roof = new Path();
        roof.moveTo(cx - s * 0.30f, base - s * 0.25f);
        roof.lineTo(cx, base - s * 0.43f);
        roof.lineTo(cx + s * 0.30f, base - s * 0.25f);
        roof.close();
        c.drawPath(roof, fill(tint(0xFFFF2438, st)));
        c.drawPath(roof, ol);
        // Pop windows & door
        int wc = blend(0xFF00E5FF, 0xFFFFFFFF, st.windowGlow);
        c.drawRect(cx - s * 0.17f, base - s * 0.18f, cx - s * 0.07f, base - s * 0.08f, fill(wc));
        c.drawRect(cx - s * 0.17f, base - s * 0.18f, cx - s * 0.07f, base - s * 0.08f, ol);
        c.drawRect(cx + s * 0.11f, base - s * 0.18f, cx + s * 0.20f, base - s * 0.08f, fill(wc));
        c.drawRect(cx + s * 0.11f, base - s * 0.18f, cx + s * 0.20f, base - s * 0.08f, ol);
        c.drawRect(cx - s * 0.03f, base - s * 0.14f, cx + s * 0.06f, base, fill(tint(0xFFE6007A, st)));
        c.drawRect(cx - s * 0.03f, base - s * 0.14f, cx + s * 0.06f, base, ol);
    }

    // 27. Sketch: expressive graphite pencil & architectural cross-hatching house
    private static void drawPencilSketchHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        int ink = isDay ? 0xFF2B2B2E : 0xFFE6E1D5;
        Paint main = stroke(ink, Math.max(2.0f, s / 108f));
        Paint faint = stroke((0x66 << 24) | (ink & 0x00FFFFFF), Math.max(1.1f, s / 210f));
        // Subtle tinted fill on shaded wall
        c.drawRect(cx - s * 0.22f, base - s * 0.24f, cx + s * 0.22f, base, fill(isDay ? 0x22333338 : 0x28FFFFFF));
        // Diagonal pencil hatching on right side of house
        for (float i = -s * 0.02f; i < s * 0.21f; i += s * 0.032f) {
            c.drawLine(cx + i, base - s * 0.23f, cx + i - s * 0.06f, base, faint);
        }
        // Double loose architectural outline + overshoot corners
        c.drawRect(cx - s * 0.22f, base - s * 0.24f, cx + s * 0.22f, base, main);
        c.drawLine(cx - s * 0.26f, base, cx + s * 0.28f, base, main);
        c.drawLine(cx - s * 0.28f, base - s * 0.22f, cx + s * 0.01f, base - s * 0.42f, main);
        c.drawLine(cx - s * 0.01f, base - s * 0.42f, cx + s * 0.28f, base - s * 0.22f, main);
        c.drawLine(cx - s * 0.27f, base - s * 0.23f, cx + s * 0.27f, base - s * 0.23f, main);
        // Overshoot vertical guide lines
        c.drawLine(cx - s * 0.22f, base - s * 0.30f, cx - s * 0.22f, base + s * 0.02f, faint);
        c.drawLine(cx + s * 0.22f, base - s * 0.30f, cx + s * 0.22f, base + s * 0.02f, faint);
        // Windows & door (glow softly yellow at night)
        if (st.windowGlow > 0.08f) {
            int gw = (Math.round(190f * st.windowGlow) << 24) | 0xFFE38E;
            c.drawRect(cx - s * 0.16f, base - s * 0.17f, cx - s * 0.08f, base - s * 0.09f, fill(gw));
            c.drawRect(cx + s * 0.08f, base - s * 0.17f, cx + s * 0.16f, base - s * 0.09f, fill(gw));
        }
        c.drawRect(cx - s * 0.16f, base - s * 0.17f, cx - s * 0.08f, base - s * 0.09f, main);
        c.drawRect(cx + s * 0.08f, base - s * 0.17f, cx + s * 0.16f, base - s * 0.09f, main);
        c.drawRect(cx - s * 0.04f, base - s * 0.13f, cx + s * 0.04f, base, main);
    }

    // 28. Webtoon: sleek Korean hillside rooftop loft with teal glass balcony & crisp cel glow
    private static void drawWebtoonLoftHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        Paint ol = stroke(isDay ? 0xFF232738 : 0xFF0E1120, Math.max(2.0f, s / 108f));
        // Tall clean modern two-story home
        c.drawRect(cx - s * 0.22f, base - s * 0.32f, cx + s * 0.22f, base, fill(tint(0xFFF6F7FB, st)));
        c.drawRect(cx - s * 0.22f, base - s * 0.32f, cx + s * 0.22f, base, ol);
        // Subtle manhwa right-side cel shade strip
        c.drawRect(cx + s * 0.10f, base - s * 0.32f, cx + s * 0.22f, base, fill(tint(0xFFDDE3F2, st)));
        // Flat rooftop parapet + tiny rooftop awning
        c.drawRect(cx - s * 0.24f, base - s * 0.35f, cx + s * 0.24f, base - s * 0.32f, fill(tint(0xFF475569, st)));
        c.drawRect(cx - s * 0.16f, base - s * 0.40f, cx + s * 0.04f, base - s * 0.35f, fill(tint(0xFF5D9DFF, st)));
        c.drawRect(cx - s * 0.16f, base - s * 0.40f, cx + s * 0.04f, base - s * 0.35f, ol);
        // Glass balcony rail across second floor
        c.drawRect(cx - s * 0.23f, base - s * 0.19f, cx + s * 0.06f, base - s * 0.14f, fill(isDay ? 0xAA8FE3F5 : 0x664DA8C7));
        c.drawRect(cx - s * 0.23f, base - s * 0.19f, cx + s * 0.06f, base - s * 0.14f, ol);
        // Luminous cafe-style windows
        int wc = blend(tint(0xFF8CC5F5, st), 0xFFFFE59E, st.windowGlow);
        winGlow(c, cx - s * 0.08f, base - s * 0.25f, s * 0.14f, s * 0.07f, st.windowGlow, 0xFFFFC978);
        c.drawRect(cx - s * 0.17f, base - s * 0.28f, cx + s * 0.02f, base - s * 0.19f, fill(wc));
        c.drawRect(cx - s * 0.17f, base - s * 0.28f, cx + s * 0.02f, base - s * 0.19f, ol);
        c.drawRect(cx - s * 0.17f, base - s * 0.11f, cx - s * 0.04f, base - s * 0.04f, fill(wc));
        c.drawRect(cx - s * 0.17f, base - s * 0.11f, cx - s * 0.04f, base - s * 0.04f, ol);
        c.drawRect(cx + s * 0.08f, base - s * 0.13f, cx + s * 0.17f, base, fill(tint(0xFF3E4C66, st)));
        c.drawRect(cx + s * 0.08f, base - s * 0.13f, cx + s * 0.17f, base, ol);
    }

    // 29. Insta Toon: cozy chunky-outline doodle cottage with mustard door & cute chimney puff
    private static void drawInstaToonHouse(Canvas c, float cx, float base, float s, DayCycle.State st, boolean isDay) {
        Paint ol = stroke(isDay ? 0xFF43322B : 0xFF201815, Math.max(3.2f, s / 68f));
        // Rounded cozy cream cottage body
        c.drawRoundRect(new RectF(cx - s * 0.20f, base - s * 0.22f, cx + s * 0.20f, base), s * 0.05f, s * 0.05f, fill(tint(0xFFFFF5E6, st)));
        c.drawRoundRect(new RectF(cx - s * 0.20f, base - s * 0.22f, cx + s * 0.20f, base), s * 0.05f, s * 0.05f, ol);
        // Cute chimney + smoke puff
        c.drawRoundRect(new RectF(cx + s * 0.09f, base - s * 0.38f, cx + s * 0.15f, base - s * 0.24f), s * 0.02f, s * 0.02f, fill(tint(0xFFD97D64, st)));
        c.drawRoundRect(new RectF(cx + s * 0.09f, base - s * 0.38f, cx + s * 0.15f, base - s * 0.24f), s * 0.02f, s * 0.02f, ol);
        c.drawCircle(cx + s * 0.15f, base - s * 0.43f, s * 0.026f, fill(isDay ? 0xCCFFFFFF : 0x88E5DED5));
        // Chubby terracotta roof
        Path roof = new Path();
        roof.moveTo(cx - s * 0.25f, base - s * 0.20f);
        roof.quadTo(cx, base - s * 0.41f, cx + s * 0.25f, base - s * 0.20f);
        roof.close();
        c.drawPath(roof, fill(tint(0xFFE07A5F, st)));
        c.drawPath(roof, ol);
        // Mustard arched door + round glowing window
        c.drawRoundRect(new RectF(cx - s * 0.055f, base - s * 0.135f, cx + s * 0.055f, base), s * 0.05f, s * 0.05f, fill(tint(0xFFF2CC63, st)));
        c.drawRoundRect(new RectF(cx - s * 0.055f, base - s * 0.135f, cx + s * 0.055f, base), s * 0.05f, s * 0.05f, ol);
        int wc = blend(tint(0xFF9AC5C0, st), 0xFFFFE184, st.windowGlow);
        winGlow(c, cx - s * 0.125f, base - s * 0.105f, s * 0.05f, s * 0.05f, st.windowGlow, 0xFFFFC966);
        winGlow(c, cx + s * 0.125f, base - s * 0.105f, s * 0.05f, s * 0.05f, st.windowGlow, 0xFFFFC966);
        c.drawCircle(cx - s * 0.125f, base - s * 0.105f, s * 0.036f, fill(wc));
        c.drawCircle(cx - s * 0.125f, base - s * 0.105f, s * 0.036f, ol);
        c.drawCircle(cx + s * 0.125f, base - s * 0.105f, s * 0.036f, fill(wc));
        c.drawCircle(cx + s * 0.125f, base - s * 0.105f, s * 0.036f, ol);
    }
}
