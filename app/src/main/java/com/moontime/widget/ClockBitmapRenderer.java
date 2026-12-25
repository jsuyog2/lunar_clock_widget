package com.moontime.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Renders the Date, 12-hour Time (with genuine EB Garamond old-style numerals),
 * and AM/PM directly to high-resolution anti-aliased Bitmaps so every Android
 * launcher (including Samsung One UI, Xiaomi, OnePlus, etc.) displays the exact
 * EB Garamond typography without stripping @font/ or OpenType "onum" features.
 */
public final class ClockBitmapRenderer {
    public static final int ALIGN_RIGHT = 0;
    public static final int ALIGN_CENTER = 1;
    public static final int ALIGN_LEFT = 2;

    private static Typeface cachedTypeface;

    private ClockBitmapRenderer() {}

    public static Typeface getTypeface(Context context) {
        if (cachedTypeface == null) {
            cachedTypeface = context.getResources().getFont(R.font.eb_garamond);
        }
        return cachedTypeface;
    }

    /**
     * Backward-compatible wrapper using default 100% scale and theme text colors.
     */
    public static Bitmap renderStackedClock(
            Context context,
            long timeMillis,
            boolean isDark,
            boolean centered
    ) {
        return renderStackedClock(
                context,
                timeMillis,
                isDark,
                centered ? ALIGN_CENTER : ALIGN_RIGHT,
                100,
                WidgetPrefs.getPrimaryTextColor(isDark),
                WidgetPrefs.getMutedTextColor(isDark),
                WidgetPrefs.getPeriodTextColor(isDark)
        );
    }

    /**
     * Renders the stacked date + large time + AM/PM block with configurable
     * alignment (LEFT / CENTER / RIGHT), font scale (60..140%), and colors.
     */
    public static Bitmap renderStackedClock(
            Context context,
            long timeMillis,
            boolean isDark,
            int alignMode,
            int fontScalePercent,
            int primaryColor,
            int mutedColor,
            int periodColor
    ) {
        boolean centered = (alignMode == ALIGN_CENTER);
        int width = centered ? 680 : 620;
        int height = 310;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        float scaleFactor = Math.max(0.60f, Math.min(1.40f, fontScalePercent / 100f));

        Date now = new Date(timeMillis);
        String dateText = new SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now);
        String timeText = new SimpleDateFormat("h:mm", Locale.getDefault()).format(now);
        String periodText = new SimpleDateFormat("a", Locale.getDefault())
                .format(now)
                .toUpperCase(Locale.getDefault());

        Typeface tf = getTypeface(context);

        Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        datePaint.setTypeface(tf);
        datePaint.setFontFeatureSettings("'lnum' 1, 'pnum' 1");
        datePaint.setTextSize(48f * scaleFactor);
        datePaint.setLetterSpacing(0.02f);
        datePaint.setColor(mutedColor);

        Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        timePaint.setTypeface(tf);
        timePaint.setFontFeatureSettings("'onum' 1, 'pnum' 1");
        timePaint.setTextSize(176f * scaleFactor);
        timePaint.setLetterSpacing(-0.02f);
        timePaint.setColor(primaryColor);

        Paint periodPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        periodPaint.setTypeface(tf);
        periodPaint.setTextSize(38f * scaleFactor);
        periodPaint.setLetterSpacing(0.08f);
        periodPaint.setColor(periodColor);

        float gapPx = 16f * scaleFactor;
        float edgeMargin = 10f;
        float maxAvailableW = width - edgeMargin * 2f;

        // Fit date width safely
        float dateW = datePaint.measureText(dateText);
        if (dateW > maxAvailableW) {
            float s = maxAvailableW / dateW;
            datePaint.setTextSize(datePaint.getTextSize() * s);
            dateW = datePaint.measureText(dateText);
        }

        // Fit time + AM/PM row width safely
        float timeW = timePaint.measureText(timeText);
        float periodW = periodPaint.measureText(periodText);
        float totalTimeRowW = timeW + gapPx + periodW;
        if (totalTimeRowW > maxAvailableW) {
            float s = maxAvailableW / totalTimeRowW;
            timePaint.setTextSize(timePaint.getTextSize() * s);
            periodPaint.setTextSize(periodPaint.getTextSize() * s);
            gapPx *= s;
            timeW = timePaint.measureText(timeText);
            periodW = periodPaint.measureText(periodText);
            totalTimeRowW = timeW + gapPx + periodW;
        }

        // Vertical block measurement (account for old-style descenders on 3, 4, 5, 7, 9)
        float dateCap = -datePaint.ascent() * 0.78f;
        float timeCap = -timePaint.ascent() * 0.72f;
        float timeDesc = Math.max(timePaint.descent(), timePaint.getTextSize() * 0.24f);
        float lineGap = Math.max(12f, 26f * scaleFactor);
        float maxAvailableH = height - 24f;
        float totalBlockH = dateCap + lineGap + timeCap + timeDesc;

        if (totalBlockH > maxAvailableH) {
            float s = maxAvailableH / totalBlockH;
            datePaint.setTextSize(datePaint.getTextSize() * s);
            timePaint.setTextSize(timePaint.getTextSize() * s);
            periodPaint.setTextSize(periodPaint.getTextSize() * s);
            gapPx *= s;
            lineGap *= s;
            dateW = datePaint.measureText(dateText);
            timeW = timePaint.measureText(timeText);
            periodW = periodPaint.measureText(periodText);
            totalTimeRowW = timeW + gapPx + periodW;
            dateCap = -datePaint.ascent() * 0.78f;
            timeCap = -timePaint.ascent() * 0.72f;
            timeDesc = Math.max(timePaint.descent(), timePaint.getTextSize() * 0.24f);
            totalBlockH = dateCap + lineGap + timeCap + timeDesc;
        }

        float topY = (height - totalBlockH) / 2f;
        float dateBaseline = topY + dateCap;
        float timeBaseline = dateBaseline + lineGap + timeCap;

        float dateX;
        float timeX;
        if (alignMode == ALIGN_CENTER) {
            dateX = (width - dateW) / 2f;
            timeX = (width - totalTimeRowW) / 2f;
        } else if (alignMode == ALIGN_LEFT) {
            dateX = edgeMargin;
            timeX = edgeMargin;
        } else {
            dateX = width - edgeMargin - dateW;
            timeX = width - edgeMargin - totalTimeRowW;
        }
        float periodX = timeX + timeW + gapPx;

        canvas.drawText(dateText, dateX, dateBaseline, datePaint);
        canvas.drawText(timeText, timeX, timeBaseline, timePaint);
        canvas.drawText(periodText, periodX, timeBaseline, periodPaint);

        return bitmap;
    }

    /**
     * Backward-compatible wrapper using default 100% scale and theme text colors.
     */
    public static Bitmap renderOneLineClock(
            Context context,
            long timeMillis,
            boolean isDark
    ) {
        return renderOneLineClock(
                context,
                timeMillis,
                isDark,
                100,
                WidgetPrefs.getPrimaryTextColor(isDark),
                WidgetPrefs.getMutedTextColor(isDark),
                WidgetPrefs.getPeriodTextColor(isDark)
        );
    }

    /**
     * Renders the single-line time + AM/PM (left) and date (right) for the 4x1 widget.
     */
    public static Bitmap renderOneLineClock(
            Context context,
            long timeMillis,
            boolean isDark,
            int fontScalePercent,
            int primaryColor,
            int mutedColor,
            int periodColor
    ) {
        int width = 880;
        int height = 160;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        float scaleFactor = Math.max(0.60f, Math.min(1.40f, fontScalePercent / 100f));

        Date now = new Date(timeMillis);
        String dateText = new SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now);
        String timeText = new SimpleDateFormat("h:mm", Locale.getDefault()).format(now);
        String periodText = new SimpleDateFormat("a", Locale.getDefault())
                .format(now)
                .toUpperCase(Locale.getDefault());

        Typeface tf = getTypeface(context);

        Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        timePaint.setTypeface(tf);
        timePaint.setFontFeatureSettings("'onum' 1, 'pnum' 1");
        timePaint.setTextSize(108f * scaleFactor);
        timePaint.setLetterSpacing(-0.02f);
        timePaint.setColor(primaryColor);

        Paint periodPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        periodPaint.setTypeface(tf);
        periodPaint.setTextSize(32f * scaleFactor);
        periodPaint.setLetterSpacing(0.08f);
        periodPaint.setColor(periodColor);

        Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        datePaint.setTypeface(tf);
        datePaint.setFontFeatureSettings("'lnum' 1, 'pnum' 1");
        datePaint.setTextSize(42f * scaleFactor);
        datePaint.setLetterSpacing(0.02f);
        datePaint.setColor(mutedColor);

        float padX = 12f;
        float gapPx = 14f * scaleFactor;
        float minMidGap = 24f;

        float timeW = timePaint.measureText(timeText);
        float periodW = periodPaint.measureText(periodText);
        float dateW = datePaint.measureText(dateText);
        float maxRowW = width - padX * 2f;

        if (timeW + gapPx + periodW + minMidGap + dateW > maxRowW) {
            float s = (maxRowW - minMidGap) / (timeW + gapPx + periodW + dateW);
            timePaint.setTextSize(timePaint.getTextSize() * s);
            periodPaint.setTextSize(periodPaint.getTextSize() * s);
            datePaint.setTextSize(datePaint.getTextSize() * s);
            gapPx *= s;
        }

        // Clamp vertically so large font scales never clip old-style descenders
        float timeCap = -timePaint.ascent() * 0.72f;
        float timeDesc = Math.max(timePaint.descent(), timePaint.getTextSize() * 0.24f);
        float maxH = height - 18f;
        if (timeCap + timeDesc > maxH) {
            float s = maxH / (timeCap + timeDesc);
            timePaint.setTextSize(timePaint.getTextSize() * s);
            periodPaint.setTextSize(periodPaint.getTextSize() * s);
            datePaint.setTextSize(datePaint.getTextSize() * s);
            gapPx *= s;
            timeCap = -timePaint.ascent() * 0.72f;
            timeDesc = Math.max(timePaint.descent(), timePaint.getTextSize() * 0.24f);
        }

        timeW = timePaint.measureText(timeText);
        dateW = datePaint.measureText(dateText);
        float baseline = (height - (timeCap + timeDesc)) / 2f + timeCap;

        canvas.drawText(timeText, padX, baseline, timePaint);
        canvas.drawText(periodText, padX + timeW + gapPx, baseline, periodPaint);
        canvas.drawText(dateText, width - padX - dateW, baseline, datePaint);

        return bitmap;
    }

    /**
     * Backward-compatible wrapper using default 100% scale and theme text colors.
     */
    public static Bitmap renderOneLineCompact(
            Context context,
            long timeMillis,
            boolean isDark
    ) {
        return renderOneLineCompact(
                context,
                timeMillis,
                isDark,
                100,
                WidgetPrefs.getPrimaryTextColor(isDark),
                WidgetPrefs.getMutedTextColor(isDark),
                WidgetPrefs.getPeriodTextColor(isDark)
        );
    }

    /**
     * Renders a centered stacked time + date block optimized for narrow 2x1 widgets.
     */
    public static Bitmap renderOneLineCompact(
            Context context,
            long timeMillis,
            boolean isDark,
            int fontScalePercent,
            int primaryColor,
            int mutedColor,
            int periodColor
    ) {
        int width = 520;
        int height = 220;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        float scaleFactor = Math.max(0.60f, Math.min(1.40f, fontScalePercent / 100f));

        Date now = new Date(timeMillis);
        String dateText = new SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now);
        String timeText = new SimpleDateFormat("h:mm", Locale.getDefault()).format(now);
        String periodText = new SimpleDateFormat("a", Locale.getDefault())
                .format(now)
                .toUpperCase(Locale.getDefault());

        Typeface tf = getTypeface(context);

        Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        timePaint.setTypeface(tf);
        timePaint.setFontFeatureSettings("'onum' 1, 'pnum' 1");
        timePaint.setTextSize(128f * scaleFactor);
        timePaint.setLetterSpacing(-0.02f);
        timePaint.setColor(primaryColor);

        Paint periodPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        periodPaint.setTypeface(tf);
        periodPaint.setTextSize(34f * scaleFactor);
        periodPaint.setLetterSpacing(0.08f);
        periodPaint.setColor(periodColor);

        Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        datePaint.setTypeface(tf);
        datePaint.setFontFeatureSettings("'lnum' 1, 'pnum' 1");
        datePaint.setTextSize(42f * scaleFactor);
        datePaint.setLetterSpacing(0.02f);
        datePaint.setColor(mutedColor);

        float gapPx = 12f * scaleFactor;
        float maxW = width - 20f;

        float dateW = datePaint.measureText(dateText);
        if (dateW > maxW) {
            float s = maxW / dateW;
            datePaint.setTextSize(datePaint.getTextSize() * s);
            dateW = datePaint.measureText(dateText);
        }

        float timeW = timePaint.measureText(timeText);
        float periodW = periodPaint.measureText(periodText);
        float totalW = timeW + gapPx + periodW;
        if (totalW > maxW) {
            float s = maxW / totalW;
            timePaint.setTextSize(timePaint.getTextSize() * s);
            periodPaint.setTextSize(periodPaint.getTextSize() * s);
            gapPx *= s;
        }

        float dateCap = -datePaint.ascent() * 0.78f;
        float timeCap = -timePaint.ascent() * 0.72f;
        float timeDesc = Math.max(timePaint.descent(), timePaint.getTextSize() * 0.24f);
        float lineGap = Math.max(8f, 18f * scaleFactor);
        float maxH = height - 18f;
        if (dateCap + lineGap + timeCap + timeDesc > maxH) {
            float s = maxH / (dateCap + lineGap + timeCap + timeDesc);
            datePaint.setTextSize(datePaint.getTextSize() * s);
            timePaint.setTextSize(timePaint.getTextSize() * s);
            periodPaint.setTextSize(periodPaint.getTextSize() * s);
            gapPx *= s;
            lineGap *= s;
            dateCap = -datePaint.ascent() * 0.78f;
            timeCap = -timePaint.ascent() * 0.72f;
            timeDesc = Math.max(timePaint.descent(), timePaint.getTextSize() * 0.24f);
        }

        timeW = timePaint.measureText(timeText);
        periodW = periodPaint.measureText(periodText);
        totalW = timeW + gapPx + periodW;
        dateW = datePaint.measureText(dateText);

        float topY = (height - (dateCap + lineGap + timeCap + timeDesc)) / 2f;
        float dateBaseline = topY + dateCap;
        float timeBaseline = dateBaseline + lineGap + timeCap;

        float timeX = (width - totalW) / 2f;
        float dateX = (width - dateW) / 2f;

        canvas.drawText(dateText, dateX, dateBaseline, datePaint);
        canvas.drawText(timeText, timeX, timeBaseline, timePaint);
        canvas.drawText(periodText, timeX + timeW + gapPx, timeBaseline, periodPaint);

        return bitmap;
    }
}
