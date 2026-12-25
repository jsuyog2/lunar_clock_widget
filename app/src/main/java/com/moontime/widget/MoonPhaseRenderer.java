package com.moontime.widget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Computes the lunar phase using the 29.53-day mean synodic cycle and renders
 * the moon circle as seen from the northern hemisphere (waxing lit on the right,
 * waning lit on the left). Supports both Dark and Light themes and reusable
 * canvas drawing for the House & Sky scene.
 */
public final class MoonPhaseRenderer {
    public static final double SYNODIC_MONTH = 29.530588853;
    private static final double MS_PER_DAY = 86_400_000.0;
    private static final long KNOWN_NEW_MOON_UTC_MS;

    // Dark theme moon colors (original spec)
    private static final int DARK_COLOR_LIT = 0xFFF1EAD8;      // #f1ead8 warm cream
    private static final int DARK_COLOR_DARK = 0xFF2A2D38;     // #2a2d38 muted blue-grey
    private static final int DARK_COLOR_OUTLINE = 0x24F1EAD8;  // faint cream outline

    // Light theme moon colors (crisp contrast on warm parchment card)
    private static final int LIGHT_COLOR_LIT = 0xFFFFFCF3;     // soft ivory lit side
    private static final int LIGHT_COLOR_DARK = 0xFF454B5C;    // muted slate blue-grey shadow
    private static final int LIGHT_COLOR_OUTLINE = 0x381B1D24; // delicate ink outline

    static {
        Calendar epoch = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        epoch.clear();
        epoch.set(2000, Calendar.JANUARY, 6, 18, 14, 0);
        KNOWN_NEW_MOON_UTC_MS = epoch.getTimeInMillis();
    }

    private MoonPhaseRenderer() {}

    /**
     * Returns the normalized lunar phase in [0, 1):
     * 0.0 = New Moon, 0.25 = First Quarter, 0.5 = Full Moon, 0.75 = Last Quarter.
     */
    public static double getPhase(long timeMillis) {
        double elapsedDays = (timeMillis - KNOWN_NEW_MOON_UTC_MS) / MS_PER_DAY;
        double normalized = ((elapsedDays % SYNODIC_MONTH) + SYNODIC_MONTH) % SYNODIC_MONTH;
        return normalized / SYNODIC_MONTH;
    }

    public static int getIlluminationPercent(double phase) {
        double fraction = (1.0 - Math.cos(2.0 * Math.PI * phase)) / 2.0;
        return (int) Math.round(fraction * 100.0);
    }

    public static String getPhaseName(double phase) {
        if (phase < 0.03 || phase > 0.97) return "New Moon";
        if (phase < 0.22) return "Waxing Crescent";
        if (phase < 0.28) return "First Quarter";
        if (phase < 0.47) return "Waxing Gibbous";
        if (phase < 0.53) return "Full Moon";
        if (phase < 0.72) return "Waning Gibbous";
        if (phase < 0.78) return "Last Quarter";
        return "Waning Crescent";
    }

    public static Bitmap renderMoonBitmap(long timeMillis, int sizePx, boolean isDark) {
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        float cx = sizePx / 2f;
        float cy = sizePx / 2f;
        float strokeWidth = Math.max(1.5f, sizePx / 130f);
        float radius = (sizePx / 2f) - strokeWidth - 2f;

        drawMoonOnCanvas(canvas, cx, cy, radius, getPhase(timeMillis), isDark, strokeWidth);
        return bitmap;
    }

    /**
     * Draws a northern-hemisphere moon circle directly onto any Canvas.
     */
    public static void drawMoonOnCanvas(
            Canvas canvas,
            float cx,
            float cy,
            float radius,
            double phase,
            boolean isDark,
            float strokeWidth
    ) {
        int litColor = isDark ? DARK_COLOR_LIT : LIGHT_COLOR_LIT;
        int darkColor = isDark ? DARK_COLOR_DARK : LIGHT_COLOR_DARK;
        int outlineColor = isDark ? DARK_COLOR_OUTLINE : LIGHT_COLOR_OUTLINE;

        Paint darkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        darkPaint.setStyle(Paint.Style.FILL);
        darkPaint.setColor(darkColor);

        Paint litPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        litPaint.setStyle(Paint.Style.FILL);
        litPaint.setColor(litColor);

        Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        outlinePaint.setStyle(Paint.Style.STROKE);
        outlinePaint.setStrokeWidth(strokeWidth);
        outlinePaint.setColor(outlineColor);

        canvas.drawCircle(cx, cy, radius, darkPaint);

        if (phase >= 0.002 && phase <= 0.998) {
            if (Math.abs(phase - 0.5) < 0.002) {
                canvas.drawCircle(cx, cy, radius, litPaint);
            } else {
                Path clipPath = new Path();
                clipPath.addCircle(cx, cy, radius, Path.Direction.CW);

                double theta = 2.0 * Math.PI * phase;
                double cosTheta = Math.cos(theta);
                float rx = (float) (Math.abs(cosTheta) * radius);
                boolean waxing = phase < 0.5;

                RectF outerOval = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
                Path litPath = new Path();

                float outerSweep = waxing ? 180f : -180f;
                litPath.arcTo(outerOval, -90f, outerSweep, true);

                if (rx < 0.5f) {
                    litPath.lineTo(cx, cy - radius);
                } else {
                    RectF termOval = new RectF(cx - rx, cy - radius, cx + rx, cy + radius);
                    float termSweep;
                    if (waxing) {
                        termSweep = cosTheta > 0 ? -180f : 180f;
                    } else {
                        termSweep = cosTheta > 0 ? 180f : -180f;
                    }
                    litPath.arcTo(termOval, 90f, termSweep, false);
                }
                litPath.close();

                canvas.save();
                canvas.clipPath(clipPath);
                canvas.drawPath(litPath, litPaint);
                canvas.restore();
            }
        }

        if (strokeWidth > 0f) {
            canvas.drawCircle(cx, cy, radius, outlinePaint);
        }
    }
}
