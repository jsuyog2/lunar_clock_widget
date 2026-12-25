package com.moontime.widget;

/**
 * Smooth 24-hour atmospheric palette spanning the 6 Primary Parts of the Day:
 * - Morning   (05:00 - 10:59)
 * - Noon      (11:00 - 13:59)
 * - Afternoon (14:00 - 16:59)
 * - Evening   (17:00 - 19:59)
 * - Night     (20:00 - 23:29)
 * - Midnight  (23:30 - 04:59)
 *
 * Used identically across Oil Paint Home, Anime Home, and Minimal Home while
 * keeping the cottage geometry 100% pixel-identical across every time of day.
 */
public final class DayCycle {
    public static final float[] PART_PREVIEW_HOURS = {
            7.5f,   // Morning
            12.5f,  // Noon
            15.5f,  // Afternoon
            18.2f,  // Evening
            21.5f,  // Night
            0.8f    // Midnight
    };

    public static final String[] PART_NAMES = {
            "Morning", "Noon", "Afternoon", "Evening", "Night", "Midnight"
    };

    public static final class State {
        public final String partName;
        public final float hour;
        public final int skyTop;
        public final int skyMid;
        public final int skyHorizon;
        public final int hillFar;
        public final int hillNear;
        public final int cloudColor;
        public final float cloudAlpha;
        public final float starAlpha;
        public final float windowGlow;
        public final float houseR;
        public final float houseG;
        public final float houseB;
        public final float houseSat;
        public final float sunAmount;   // 1 = sun up, 0 = moon up

        State(
                String partName, float hour,
                int skyTop, int skyMid, int skyHorizon,
                int hillFar, int hillNear,
                int cloudColor, float cloudAlpha,
                float starAlpha, float windowGlow,
                float houseR, float houseG, float houseB, float houseSat,
                float sunAmount
        ) {
            this.partName = partName;
            this.hour = hour;
            this.skyTop = skyTop;
            this.skyMid = skyMid;
            this.skyHorizon = skyHorizon;
            this.hillFar = hillFar;
            this.hillNear = hillNear;
            this.cloudColor = cloudColor;
            this.cloudAlpha = cloudAlpha;
            this.starAlpha = starAlpha;
            this.windowGlow = windowGlow;
            this.houseR = houseR;
            this.houseG = houseG;
            this.houseB = houseB;
            this.houseSat = houseSat;
            this.sunAmount = sunAmount;
        }
    }

    // Sorted keyframes across the 24-hour loop (0..24)
    private static final State[] KEYFRAMES = {
            // 01:00 Midnight - hushed deep sapphire moonlight
            new State("Midnight", 1.0f,
                    0xFF060A17, 0xFF0F1830, 0xFF1A2945,
                    0xFF121C30, 0xFF0E1626,
                    0xFF3E5278, 0.22f,
                    1.00f, 0.62f,
                    0.33f, 0.38f, 0.56f, 0.65f, 0.0f),
            // 04:45 Pre-dawn twilight
            new State("Midnight", 4.75f,
                    0xFF101936, 0xFF28355E, 0xFF5D577A,
                    0xFF212640, 0xFF191F33,
                    0xFF8C7A94, 0.35f,
                    0.65f, 0.58f,
                    0.44f, 0.45f, 0.58f, 0.72f, 0.0f),
            // 07:30 Morning - soft golden-peach sunrise light
            new State("Morning", 7.5f,
                    0xFF568BC7, 0xFF9AC0DC, 0xFFF7CFA8,
                    0xFF6B8EA3, 0xFF5D8A57,
                    0xFFFFEFE0, 0.65f,
                    0.00f, 0.06f,
                    1.06f, 1.00f, 0.92f, 1.04f, 1.0f),
            // 12:30 Noon - crisp bright cerulean daylight
            new State("Noon", 12.5f,
                    0xFF1E7AD4, 0xFF58AAEC, 0xFFC4E5F9,
                    0xFF67A4B8, 0xFF5DA052,
                    0xFFFFFFFF, 0.72f,
                    0.00f, 0.00f,
                    1.07f, 1.06f, 1.04f, 1.08f, 1.0f),
            // 15:30 Afternoon - warm golden-honey sky
            new State("Afternoon", 15.5f,
                    0xFF3976B8, 0xFF7CA7CC, 0xFFF0CDA0,
                    0xFF6D8E8C, 0xFF5E8E4C,
                    0xFFFFF0D4, 0.68f,
                    0.00f, 0.00f,
                    1.06f, 0.98f, 0.85f, 1.06f, 1.0f),
            // 18:15 Evening - dramatic coral-amber-rose sunset
            new State("Evening", 18.25f,
                    0xFF2D2E63, 0xFF9E4B6C, 0xFFF28F4D,
                    0xFF452E4A, 0xFF2F2D3A,
                    0xFFFFB28A, 0.74f,
                    0.28f, 0.78f,
                    0.82f, 0.60f, 0.54f, 0.92f, 0.65f),
            // 21:00 Night - deep indigo sky with warm glowing windows
            new State("Night", 21.0f,
                    0xFF0E162B, 0xFF1A294B, 0xFF2B3F63,
                    0xFF19243B, 0xFF131D2E,
                    0xFF4A6088, 0.30f,
                    0.92f, 1.00f,
                    0.42f, 0.45f, 0.60f, 0.70f, 0.0f)
    };

    private DayCycle() {}

    public static String getPartName(float hour) {
        float h = normalizeHour(hour);
        if (h >= 5.0f && h < 11.0f) return "Morning";
        if (h >= 11.0f && h < 14.0f) return "Noon";
        if (h >= 14.0f && h < 17.0f) return "Afternoon";
        if (h >= 17.0f && h < 20.0f) return "Evening";
        if (h >= 20.0f && h < 23.5f) return "Night";
        return "Midnight";
    }

    public static State sample(float rawHour) {
        float h = normalizeHour(rawHour);
        int n = KEYFRAMES.length;
        int i0 = n - 1;
        int i1 = 0;

        for (int i = 0; i < n; i++) {
            float kh = KEYFRAMES[i].hour;
            float nextH = (i + 1 < n) ? KEYFRAMES[i + 1].hour : KEYFRAMES[0].hour + 24f;
            float adjH = (h < KEYFRAMES[0].hour) ? h + 24f : h;
            if (adjH >= kh && adjH < nextH) {
                i0 = i;
                i1 = (i + 1) % n;
                float span = nextH - kh;
                float t = smoothstep((adjH - kh) / span);
                State a = KEYFRAMES[i0];
                State b = KEYFRAMES[i1];
                return new State(
                        getPartName(h), h,
                        lerpColor(a.skyTop, b.skyTop, t),
                        lerpColor(a.skyMid, b.skyMid, t),
                        lerpColor(a.skyHorizon, b.skyHorizon, t),
                        lerpColor(a.hillFar, b.hillFar, t),
                        lerpColor(a.hillNear, b.hillNear, t),
                        lerpColor(a.cloudColor, b.cloudColor, t),
                        lerp(a.cloudAlpha, b.cloudAlpha, t),
                        lerp(a.starAlpha, b.starAlpha, t),
                        lerp(a.windowGlow, b.windowGlow, t),
                        lerp(a.houseR, b.houseR, t),
                        lerp(a.houseG, b.houseG, t),
                        lerp(a.houseB, b.houseB, t),
                        lerp(a.houseSat, b.houseSat, t),
                        (h >= 5.5f && h < 18.6f) ? 1.0f : 0.0f
                );
            }
        }
        return KEYFRAMES[0];
    }

    /**
     * Continuous 24-hour astronomical-style arc for both Sun and Moon so they
     * physically emerge from and sink behind the hills (with natural dusk/dawn overlap,
     * never abruptly popping on/off).
     */
    public static final class CelestialArc {
        public final float sunProgress;  // 0=rising behind left hill, 0.5=noon peak, 1=setting behind right hill
        public final float sunElev;      // sin(angle): <=0 below hill crest, 1 at zenith
        public final float sunAlpha;     // smooth atmospheric visibility
        public final float moonProgress; // 0=rising behind left hill, 0.5=midnight peak, 1=setting behind right hill
        public final float moonElev;
        public final float moonAlpha;

        CelestialArc(float sp, float se, float sa, float mp, float me, float ma) {
            this.sunProgress = sp;
            this.sunElev = se;
            this.sunAlpha = sa;
            this.moonProgress = mp;
            this.moonElev = me;
            this.moonAlpha = ma;
        }
    }

    public static CelestialArc sampleArc(float rawHour) {
        float h = normalizeHour(rawHour);
        // Sun rises at 5:00 AM, solar noon ~12:00 PM, sets at 7:00 PM
        // Extend slightly before 5:00 and after 19:00 so it genuinely dips below the hill crest
        float sp = (h - 5.0f) / 14.0f;
        float sunAngle = (float) Math.PI * (1f - sp);
        float se = (sp >= -0.08f && sp <= 1.08f) ? (float) Math.sin(sunAngle) : -1f;
        float sa = clamp01((se + 0.16f) / 0.24f);

        // Moon rises at 5:15 PM (17.25), peaks around 12:15 AM, sets at 7:15 AM
        float mh = (h >= 16.0f) ? (h - 17.25f) : (h + 6.75f);
        float mp = mh / 14.0f;
        float moonAngle = (float) Math.PI * (1f - mp);
        float me = (mp >= -0.08f && mp <= 1.08f) ? (float) Math.sin(moonAngle) : -1f;
        float ma = clamp01((me + 0.14f) / 0.24f) * (1f - 0.55f * clamp01(se * 1.6f));

        return new CelestialArc(sp, se, sa, mp, me, ma);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float normalizeHour(float h) {
        return ((h % 24f) + 24f) % 24f;
    }

    private static float smoothstep(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static int lerpColor(int c0, int c1, float t) {
        int a = Math.round(((c0 >>> 24) & 0xFF) * (1f - t) + ((c1 >>> 24) & 0xFF) * t);
        int r = Math.round(((c0 >>> 16) & 0xFF) * (1f - t) + ((c1 >>> 16) & 0xFF) * t);
        int g = Math.round(((c0 >>> 8) & 0xFF) * (1f - t) + ((c1 >>> 8) & 0xFF) * t);
        int b = Math.round((c0 & 0xFF) * (1f - t) + (c1 & 0xFF) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
