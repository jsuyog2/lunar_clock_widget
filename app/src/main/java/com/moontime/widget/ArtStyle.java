package com.moontime.widget;

/**
 * Complete catalog of all 34 widget artwork styles:
 * - 5 Core styles (Minimal Moon, Actual Moon, Minimal Home, Oil Paint Home, Anime Home)
 * - 15 Painting & Traditional Media styles
 * - 14 Animation & Cartoon styles
 */
public final class ArtStyle {
    public static final int CAT_CORE = 0;
    public static final int CAT_PAINTING = 1;
    public static final int CAT_ANIMATION = 2;
    public static final int CAT_CITY_SKY = 3;
    public static final int CITY_STYLE_BASE = 100;

    // Core (0..4) — preserve original IDs so existing user prefs never break
    public static final int MINIMAL_MOON = 0;
    public static final int MINIMAL_HOME = 1;
    public static final int ACTUAL_MOON = 2;
    public static final int OIL_PAINT_HOME = 3;
    public static final int ANIME_HOME = 4;

    // Painting & Traditional Media (5..19)
    public static final int ACRYLIC = 5;
    public static final int WATERCOLOR = 6;
    public static final int GOUACHE = 7;
    public static final int ACRYLIC_GOUACHE = 8;
    public static final int TEMPERA = 9;
    public static final int FRESCO = 10;
    public static final int ENCAUSTIC = 11;
    public static final int PASTEL = 12;
    public static final int INK = 13;
    public static final int CASEIN = 14;
    public static final int ENAMEL = 15;
    public static final int SPRAY_PAINT = 16;
    public static final int AIRBRUSH = 17;
    public static final int DIGITAL = 18;
    public static final int MIXED_MEDIA = 19;

    // Animation & Cartoon Styles (20..33)
    public static final int TRADITIONAL_CEL = 20;
    public static final int VECTOR_2D = 21;
    public static final int CGI_3D = 22;
    public static final int CLAYMATION = 23;
    public static final int CUT_OUT = 24;
    public static final int ROTOSCOPING = 25;
    public static final int LIVE_ACTION_HYBRID = 26;
    public static final int WHITEBOARD = 27;
    public static final int RUBBER_HOSE = 28;
    public static final int CHIBI = 29;
    public static final int WESTERN_ACTION = 30;
    public static final int ADULT_SITCOM = 31;
    public static final int UPA_MID_CENTURY = 32;
    public static final int PRINT_COMIC = 33;

    // Additional Painting, Illustration & Comic Styles (34..40)
    public static final int ART_NOUVEAU = 34;
    public static final int SOFT_ILLUSTRATION = 35;
    public static final int ILLUSTRATION = 36;
    public static final int POP_ART = 37;
    public static final int SKETCH = 38;
    public static final int WEBTOON = 39;
    public static final int INSTA_TOON = 40;
    public static final int MARINE_DRIVE_TIMELAPSE = 41;
    public static final int MUMBAI_3D_BLOCK = 42;

    public static final int MAX_ID = MUMBAI_3D_BLOCK;

    public static final class Info {
        public final int id;
        public final int category;
        public final String name;
        public final String shortDesc;
        public final boolean isHouse;
        public final boolean isIllustrated; // supports full-bleed blur & remove sky bg

        Info(int id, int category, String name, String shortDesc, boolean isHouse, boolean isIllustrated) {
            this.id = id;
            this.category = category;
            this.name = name;
            this.shortDesc = shortDesc;
            this.isHouse = isHouse;
            this.isIllustrated = isIllustrated;
        }

        public String categoryLabel() {
            if (category == CAT_PAINTING) return "Painting";
            if (category == CAT_ANIMATION) return "Animation";
            if (category == CAT_CITY_SKY) return "City Sky";
            return "Core";
        }
    }

    public static final Info[] ALL = {
            // Core
            new Info(MINIMAL_MOON, CAT_CORE, "Minimal Moon", "Clean geometric lunar phase", false, false),
            new Info(ACTUAL_MOON, CAT_CORE, "Actual Moon", "Photorealistic lunar cycle", false, false),
            new Info(MINIMAL_HOME, CAT_CORE, "Minimal Home", "Clean vector cottage & sky", true, false),
            new Info(OIL_PAINT_HOME, CAT_CORE, "Oil Paint Home", "Impasto Van Gogh swirls", true, true),
            new Info(ANIME_HOME, CAT_CORE, "Anime Home", "Luminous Ghibli / Shinkai sky", true, true),
            new Info(MARINE_DRIVE_TIMELAPSE, CAT_CORE, "Marine Drive 24h", "Full-day sunrise-to-night timelapse", true, true),
            new Info(MUMBAI_3D_BLOCK, CAT_CORE, "Mumbai 3D City Block", "Live Gateway & Taj + 30-day lunar", true, true),

            // Painting & Traditional Media
            new Info(ACRYLIC, CAT_PAINTING, "Acrylic", "Bold flat-brush textured strokes", true, true),
            new Info(WATERCOLOR, CAT_PAINTING, "Watercolor", "Soft wet-on-wet pigment blooms", true, true),
            new Info(GOUACHE, CAT_PAINTING, "Gouache", "Velvety opaque matte bands", true, true),
            new Info(ACRYLIC_GOUACHE, CAT_PAINTING, "Acrylic Gouache", "Crisp vibrant matte color blocks", true, true),
            new Info(TEMPERA, CAT_PAINTING, "Tempera (Egg Tempera)", "Fine cross-hatch gilded glow", true, true),
            new Info(FRESCO, CAT_PAINTING, "Fresco (Buon & Secco)", "Mineral plaster & aged cracks", true, true),
            new Info(ENCAUSTIC, CAT_PAINTING, "Encaustic (Hot Wax)", "Luminous melted wax pools", true, true),
            new Info(PASTEL, CAT_PAINTING, "Pastel (Soft & Oil)", "Powdery chalk on laid paper", true, true),
            new Info(INK, CAT_PAINTING, "Ink (India & Sumi-e)", "Sweeping ink wash & rice paper", true, true),
            new Info(CASEIN, CAT_PAINTING, "Casein", "Muted velvety milk-paint matte", true, true),
            new Info(ENAMEL, CAT_PAINTING, "Enamel", "Glossy rich lacquer sheen", true, true),
            new Info(SPRAY_PAINT, CAT_PAINTING, "Spray Paint (Aerosol)", "Mist gradients & overspray dots", true, true),
            new Info(AIRBRUSH, CAT_PAINTING, "Airbrush", "Ultra-smooth silky feathered glow", true, true),
            new Info(DIGITAL, CAT_PAINTING, "Digital", "Crisp cinematic bokeh & polish", true, true),
            new Info(MIXED_MEDIA, CAT_PAINTING, "Mixed Media", "Torn paper collage & splatter", true, true),
            new Info(ART_NOUVEAU, CAT_PAINTING, "Art Nouveau", "Ornate curved whiplash florals", true, true),
            new Info(SOFT_ILLUSTRATION, CAT_PAINTING, "Soft Illustration", "Airy dreamy pastel storytelling", true, true),
            new Info(ILLUSTRATION, CAT_PAINTING, "Illustration", "Editorial ink & warm wash art", true, true),
            new Info(POP_ART, CAT_PAINTING, "Pop Art", "Bold primary blocks & halftone", true, true),
            new Info(SKETCH, CAT_PAINTING, "Sketch", "Graphite pencil & cross-hatching", true, true),

            // Animation & Cartoon Styles
            new Info(TRADITIONAL_CEL, CAT_ANIMATION, "Traditional Cel Animation", "Hand-inked lines & cel grain", true, true),
            new Info(VECTOR_2D, CAT_ANIMATION, "2D Digital & Vector", "Clean crisp geometric shapes", true, true),
            new Info(CGI_3D, CAT_ANIMATION, "3D Cartoon / CGI", "Volumetric soft-shaded depth", true, true),
            new Info(CLAYMATION, CAT_ANIMATION, "Stop-Motion & Claymation", "Tactile sculpted clay miniature", true, true),
            new Info(CUT_OUT, CAT_ANIMATION, "Cut-Out Animation", "Layered paper with drop shadows", true, true),
            new Info(ROTOSCOPING, CAT_ANIMATION, "Rotoscoping", "Expressive traced contour lines", true, true),
            new Info(LIVE_ACTION_HYBRID, CAT_ANIMATION, "Mixed Media Hybrid", "Filmic sky + pop-in cartoon art", true, true),
            new Info(WHITEBOARD, CAT_ANIMATION, "Motion Graphics & Whiteboard", "Hand-drawn marker sketch lines", true, true),
            new Info(RUBBER_HOSE, CAT_ANIMATION, "Rubber Hose", "1930s sepia pie-eyed cartoon", true, true),
            new Info(CHIBI, CAT_ANIMATION, "Chibi", "Cute rounded pastel kawaii home", true, true),
            new Info(WESTERN_ACTION, CAT_ANIMATION, "Western Action / Saturday", "Bold angular cel & hero rays", true, true),
            new Info(ADULT_SITCOM, CAT_ANIMATION, "Adult Animated Sitcom", "Flat punchy prime-time cartoon", true, true),
            new Info(UPA_MID_CENTURY, CAT_ANIMATION, "Mid-Century Modern (UPA)", "1950s atomic offset color planes", true, true),
            new Info(PRINT_COMIC, CAT_ANIMATION, "Print & Comic Cartoons", "Ben-Day halftone dots & ink", true, true),
            new Info(WEBTOON, CAT_ANIMATION, "Webtoon", "Clean digital manhwa cel glow", true, true),
            new Info(INSTA_TOON, CAT_ANIMATION, "Insta Toon", "Cozy bold-line social comic", true, true),

            // 20 City Sky & Weather Themes (100..119)
            new Info(CITY_STYLE_BASE + SkylineTheme.TEENAGE_ENG, CAT_CITY_SKY, "Teenage Engineering", "Matte grey, grid & orange dial", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.CYBERPUNK, CAT_CITY_SKY, "Cyberpunk / Synthwave", "Neon magenta/cyan & grid", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.WIN95, CAT_CITY_SKY, "Retro Windows 95", "Classic bevelled frame & bar", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.BRAUN, CAT_CITY_SKY, "Braun / Dieter Rams", "Industrial off-white & yellow dot", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.GLASSMORPHISM, CAT_CITY_SKY, "Glassmorphism", "Frosted blur & specular rim", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.CLAYMATION, CAT_CITY_SKY, "Claymation / Stop-Motion", "Soft sculpted 3D matte clay", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.FUNKO_POP, CAT_CITY_SKY, "Funko Pop / Vinyl Toy", "Glossy rounded vinyl toy", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.PAPERCRAFT, CAT_CITY_SKY, "Papercraft / Origami", "Layered cut-paper depth", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.PIXEL_ART, CAT_CITY_SKY, "Pixel Art / Voxel", "8-bit blocky skyline & sky", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.PLUSH_FELT, CAT_CITY_SKY, "Plush / Felt", "Stitched border & fabric grain", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.STUDIO_GHIBLI, CAT_CITY_SKY, "Studio Ghibli", "Lush anime sky & clouds", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.SPIDER_VERSE, CAT_CITY_SKY, "Spider-Verse (Halftone)", "Comic dots, ink & chroma pop", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.CUPHEAD, CAT_CITY_SKY, "Cuphead (1930s Hose)", "Sepia grain & pie-eyed city", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.UKIYO_E, CAT_CITY_SKY, "Ukiyo-e (Woodblock)", "Washi paper, wave & red seal", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.LOW_POLY, CAT_CITY_SKY, "Low-Poly 3D", "Faceted geometric polygons", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.WATERCOLOR, CAT_CITY_SKY, "City Watercolor", "Soft pigment wash on paper", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.IMPASTO, CAT_CITY_SKY, "Impasto (Oil Swirl)", "Thick Van Gogh brushstrokes", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.CHARCOAL, CAT_CITY_SKY, "Charcoal & Graphite", "Monochrome sketch & grain", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.STAINED_GLASS, CAT_CITY_SKY, "Stained Glass", "Jewel mosaic & lead lines", true, false),
            new Info(CITY_STYLE_BASE + SkylineTheme.ART_NOUVEAU, CAT_CITY_SKY, "City Art Nouveau", "Ornate gold arches & cream", true, false),
    };

    private ArtStyle() {}

    public static Info get(int id) {
        for (Info info : ALL) {
            if (info.id == id) return info;
        }
        return ALL[0];
    }

    public static boolean isHouseStyle(int id) {
        return get(id).isHouse;
    }

    public static boolean isIllustratedHouseStyle(int id) {
        return get(id).isIllustrated;
    }

    public static boolean isCitySkyStyle(int id) {
        return id >= CITY_STYLE_BASE && id < CITY_STYLE_BASE + SkylineTheme.ALL.length;
    }

    public static boolean isValid(int id) {
        return (id >= MINIMAL_MOON && id <= MAX_ID) || isCitySkyStyle(id);
    }
}
