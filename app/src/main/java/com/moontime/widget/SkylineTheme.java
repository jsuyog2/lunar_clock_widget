package com.moontime.widget;

/**
 * Clean 20-Theme Aesthetic Preset System overriding typography, card radius,
 * borders, accents, scrim contrast, and skyline/sky artwork treatment.
 * Add new themes here without touching core weather or location logic.
 */
public final class SkylineTheme {
    public static final int TEENAGE_ENG = 0;
    public static final int CYBERPUNK = 1;
    public static final int WIN95 = 2;
    public static final int BRAUN = 3;
    public static final int GLASSMORPHISM = 4;
    public static final int CLAYMATION = 5;
    public static final int FUNKO_POP = 6;
    public static final int PAPERCRAFT = 7;
    public static final int PIXEL_ART = 8;
    public static final int PLUSH_FELT = 9;
    public static final int STUDIO_GHIBLI = 10;
    public static final int SPIDER_VERSE = 11;
    public static final int CUPHEAD = 12;
    public static final int UKIYO_E = 13;
    public static final int LOW_POLY = 14;
    public static final int WATERCOLOR = 15;
    public static final int IMPASTO = 16;
    public static final int CHARCOAL = 17;
    public static final int STAINED_GLASS = 18;
    public static final int ART_NOUVEAU = 19;

    public static final int FONT_SANS = 0;
    public static final int FONT_MONO = 1;
    public static final int FONT_SERIF = 2;
    public static final int FONT_BOLD_CONDENSED = 3;

    public final int id;
    public final String name;
    public final String shortDesc;
    public final int fontKind;
    public final float radiusRatio;     // fraction of card height
    public final int cardBg;
    public final int borderColor;
    public final float borderWidth;
    public final int primaryText;
    public final int mutedText;
    public final int accentColor;
    public final int scrimColor;        // left-side legibility scrim
    public final int pillBg;
    public final int pillText;
    public final boolean isLightCard;

    public SkylineTheme(
            int id, String name, String shortDesc, int fontKind, float radiusRatio,
            int cardBg, int borderColor, float borderWidth,
            int primaryText, int mutedText, int accentColor,
            int scrimColor, int pillBg, int pillText, boolean isLightCard
    ) {
        this.id = id;
        this.name = name;
        this.shortDesc = shortDesc;
        this.fontKind = fontKind;
        this.radiusRatio = radiusRatio;
        this.cardBg = cardBg;
        this.borderColor = borderColor;
        this.borderWidth = borderWidth;
        this.primaryText = primaryText;
        this.mutedText = mutedText;
        this.accentColor = accentColor;
        this.scrimColor = scrimColor;
        this.pillBg = pillBg;
        this.pillText = pillText;
        this.isLightCard = isLightCard;
    }

    public static final SkylineTheme[] ALL = {
            new SkylineTheme(TEENAGE_ENG, "Teenage Engineering", "Matte grey, grid & orange dial",
                    FONT_MONO, 0.08f, 0xFFE6E6E2, 0xFFBBBBBA, 2f,
                    0xFF1A1B1E, 0xCC2C2E33, 0xFFFF5A1F, 0xAAEEEEEC, 0xDD1A1B1E, 0xFFF2F2EE, true),
            new SkylineTheme(CYBERPUNK, "Cyberpunk / Synthwave", "Neon magenta/cyan & grid",
                    FONT_BOLD_CONDENSED, 0.06f, 0xFF0E0824, 0xFF00F0FF, 3f,
                    0xFFFFFFFF, 0xDDFF7AE6, 0xFFFF2EA6, 0x9912082A, 0xCC1E1042, 0xFF00F0FF, false),
            new SkylineTheme(WIN95, "Retro Windows 95", "Classic bevelled frame & bar",
                    FONT_MONO, 0.01f, 0xFFC0C0C0, 0xFF808080, 3f,
                    0xFF0A0A0A, 0xFF3A3A3A, 0xFF000080, 0xCCECECE8, 0xFFDFDFDF, 0xFF000000, true),
            new SkylineTheme(BRAUN, "Braun / Dieter Rams", "Industrial off-white & yellow dot",
                    FONT_SANS, 0.06f, 0xFFF3F2EC, 0xFFD0CEC4, 2f,
                    0xFF191919, 0xAA4A4A46, 0xFFF4B400, 0xAAF3F2EC, 0xE6222220, 0xFFF5F4EE, true),
            new SkylineTheme(GLASSMORPHISM, "Glassmorphism", "Frosted blur & specular rim",
                    FONT_SANS, 0.14f, 0xFF1D2434, 0x66FFFFFF, 2f,
                    0xFFFFFFFF, 0xCCF2F5FA, 0xFF9ED4FF, 0x66161B28, 0x44FFFFFF, 0xFFFFFFFF, false),
            new SkylineTheme(CLAYMATION, "Claymation / Stop-Motion", "Soft sculpted 3D matte clay",
                    FONT_SANS, 0.16f, 0xFFD7E5EC, 0x55FFFFFF, 3f,
                    0xFF2B2A29, 0xBB4B4A48, 0xFFE89B4C, 0x66EBF3F7, 0xDDFFFFFF, 0xFF2B2A29, true),
            new SkylineTheme(FUNKO_POP, "Funko Pop / Vinyl Toy", "Glossy rounded vinyl toy",
                    FONT_BOLD_CONDENSED, 0.17f, 0xFFDDEBF5, 0x77FFFFFF, 3f,
                    0xFF202530, 0xBB455066, 0xFFFFAE2B, 0x66EEF6FC, 0xE0FFFFFF, 0xFF202530, true),
            new SkylineTheme(PAPERCRAFT, "Papercraft / Origami", "Layered cut-paper depth",
                    FONT_SANS, 0.10f, 0xFFE9E2D4, 0x55B8AC96, 2f,
                    0xFF262A30, 0xBB4E545E, 0xFFE07A5F, 0x88F4EEE3, 0xE62F353D, 0xFFF4EEE3, true),
            new SkylineTheme(PIXEL_ART, "Pixel Art / Voxel", "8-bit blocky skyline & sky",
                    FONT_MONO, 0.04f, 0xFF121830, 0xFF5375C8, 3f,
                    0xFFFFF8DC, 0xCCA6C8FF, 0xFFFFD84D, 0x770E1428, 0xCC1B264B, 0xFFFFE57F, false),
            new SkylineTheme(PLUSH_FELT, "Plush / Felt", "Stitched border & fabric grain",
                    FONT_SANS, 0.16f, 0xFFF0E4CE, 0xFF8B6F52, 2.5f,
                    0xFF332920, 0xBB5E4E3E, 0xFFE6A23C, 0x99F7EEE0, 0xDD3D3025, 0xFFF5EBDC, true),
            new SkylineTheme(STUDIO_GHIBLI, "Studio Ghibli", "Lush anime sky & clouds",
                    FONT_SERIF, 0.14f, 0xFF3A7CB8, 0x55FFFFFF, 2f,
                    0xFFFFFFFF, 0xE6F2F6FA, 0xFFFFDF73, 0x55182E4A, 0xBB19324A, 0xFFFFFFFF, false),
            new SkylineTheme(SPIDER_VERSE, "Spider-Verse (Halftone)", "Comic dots, ink & chroma pop",
                    FONT_BOLD_CONDENSED, 0.05f, 0xFF14182E, 0xFF0A0A0D, 4f,
                    0xFFFFFFFF, 0xEE5CF2FF, 0xFFFF246E, 0xAA0D1022, 0xE60A0A0D, 0xFFFFE600, false),
            new SkylineTheme(CUPHEAD, "Cuphead (1930s Hose)", "Sepia grain & pie-eyed city",
                    FONT_SERIF, 0.10f, 0xFFE8D8B8, 0xFF3B2E22, 3f,
                    0xFF231A12, 0xBB4E3B2B, 0xFFB83E2E, 0x99EDE0C4, 0xDD2A2017, 0xFFF2E6CE, true),
            new SkylineTheme(UKIYO_E, "Ukiyo-e (Woodblock)", "Washi paper, wave & red seal",
                    FONT_SERIF, 0.08f, 0xFFF2E6CB, 0xFF2B3F5E, 2.5f,
                    0xFF1D2430, 0xBB3A4659, 0xFFB5372A, 0xAAFAF2DE, 0xE61F3352, 0xFFF6ECDA, true),
            new SkylineTheme(LOW_POLY, "Low-Poly 3D", "Faceted geometric polygons",
                    FONT_SANS, 0.12f, 0xFF9EC1D6, 0x44FFFFFF, 2f,
                    0xFF1C2630, 0xBB364657, 0xFFF09D3C, 0x77DCEBF2, 0xD91F2C38, 0xFFF4F7F9, true),
            new SkylineTheme(WATERCOLOR, "Watercolor", "Soft pigment wash on paper",
                    FONT_SERIF, 0.14f, 0xFFFCFBF7, 0x44A0B0C0, 1.5f,
                    0xFF202A36, 0xBB4C5B6E, 0xFFE5A456, 0xAAFFFFFF, 0xDD27384D, 0xFFFCFBF7, true),
            new SkylineTheme(IMPASTO, "Impasto (Oil Swirl)", "Thick Van Gogh brushstrokes",
                    FONT_SERIF, 0.12f, 0xFF263B59, 0x55EED084, 2f,
                    0xFFFFF8E8, 0xDDF0DFB4, 0xFFF6C244, 0x80132033, 0xCC18263A, 0xFFFFE599, false),
            new SkylineTheme(CHARCOAL, "Charcoal & Graphite", "Monochrome sketch & grain",
                    FONT_SERIF, 0.10f, 0xFFF4F3EE, 0xFF424240, 2f,
                    0xFF1E1E1D, 0xBB4E4E4A, 0xFF4A4A46, 0xBBF4F3EE, 0xDD242422, 0xFFF4F3EE, true),
            new SkylineTheme(STAINED_GLASS, "Stained Glass", "Jewel mosaic & lead lines",
                    FONT_SERIF, 0.08f, 0xFF18223A, 0xFF0E0F14, 4f,
                    0xFFFFFFFF, 0xEEFFF0B8, 0xFFFFC13B, 0x8810131F, 0xE60F121A, 0xFFFFE38A, false),
            new SkylineTheme(ART_NOUVEAU, "Art Nouveau", "Ornate gold arches & cream",
                    FONT_SERIF, 0.12f, 0xFFF2E6CA, 0xFFC59B43, 3.5f,
                    0xFF2C2314, 0xBB594828, 0xFFC59B43, 0xB8F6ECDA, 0xE63D311B, 0xFFF5E5BC, true),
    };

    public static SkylineTheme get(int id) {
        for (SkylineTheme t : ALL) {
            if (t.id == id) return t;
        }
        return ALL[STUDIO_GHIBLI];
    }
}
