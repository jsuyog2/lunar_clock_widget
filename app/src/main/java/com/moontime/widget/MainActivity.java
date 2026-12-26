package com.moontime.widget;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/**
 * Compact modern widget settings screen featuring:
 * - Top-right "+ Add ▾" dropdown menu for pinning 2:1 or 1-Line widgets
 * - Live interactive preview with overlay Play/Pause button & drag-to-position house
 * - Inline expandable dropdown sliders (Background Opacity, Font Size, Image Position & Size)
 * - Color Picker modal (Follow Theme, 12 curated swatches, live HSB sliders & hex readout)
 * - Image & Time Position dropdown menu (Auto / Left / Right / Top / Bottom)
 * - Split List + Live Image Preview modal for all 41 styles, Remove Sky, and Soft Edge Blur
 */
public class MainActivity extends Activity {
    private static final int TAB_STANDARD = 0;
    private static final int TAB_COMPACT = 1;
    private static final int TAB_ONELINE = 2;

    private int activeTab = TAB_STANDARD;
    private boolean animatingCycle = false;
    private int selectedPartIndex = -1; // -1 = Live, 0..5 = Morning..Midnight
    private float animPhase = 0f;
    private float cycleHour = -1f;

    private float dragStartX = 0f;
    private float dragStartY = 0f;
    private int dragStartOffX = 0;
    private int dragStartOffY = 0;
    private boolean draggingPreview = false;

    private FrameLayout previewStage;
    private FrameLayout previewStandardCard;
    private FrameLayout previewCompactCard;
    private FrameLayout previewOneLineCard;
    private LinearLayout previewStdContent;
    private LinearLayout previewCmpContent;
    private ImageView previewStdBg;
    private ImageView previewStdFullBleed;
    private ImageView previewCmpBg;
    private ImageView previewCmpFullBleed;
    private ImageView previewOlBg;
    private ImageView previewMoon;
    private ImageView previewClockImg;
    private ImageView previewCmpArt;
    private ImageView previewCmpClock;
    private ImageView previewOlClockImg;
    private TextView previewCycleBadge;
    private ImageView btnPreviewCycle;
    private int appliedStdLayoutKey = -1;
    private int appliedCmpLayoutKey = -1;

    private TextView tabStandard;
    private TextView tabCompact;
    private TextView tabOneLine;
    private TextView btnAddDropdown;

    private int activeSettingsTab = 0; // 0=Style, 1=Layout, 2=Look, 3=Tap
    private TextView stabStyle;
    private TextView stabLayout;
    private TextView stabLook;
    private TextView stabTap;
    private View panelTabStyle;
    private View panelTabLayout;
    private View panelTabLook;
    private View panelTabTap;

    private View citySkySettingsGroup;
    private LinearLayout cityPillsRow;
    private TextView tempUnitC;
    private TextView tempUnitF;
    private LinearLayout weatherPillsRow;
    private TextView btnRefreshWeather;
    private TextView weatherStatusNote;

    private TextView themeDevice;
    private TextView themeDark;
    private TextView themeLight;

    private TextView opacityValue;
    private SeekBar seekOpacity;

    private TextView fontSizeValue;
    private SeekBar seekFontSize;

    private View rowTextColor;
    private View dotTextColor;
    private TextView valueTextColor;

    private TextView posAuto;
    private TextView posLeft;
    private TextView posRight;
    private TextView posTop;
    private TextView posBottom;

    private Switch switchArtwork;
    private View rowBrowseStyles;
    private ImageView styleRowThumb;
    private TextView valueSelectedStyle;

    private View imgAdjustCard;
    private TextView btnResetImgPos;
    private TextView imgYValue;
    private SeekBar seekImgY;
    private TextView imgXValue;
    private SeekBar seekImgX;
    private TextView imgScaleValue;
    private SeekBar seekImgScale;
    private TextView animSpeedValue;
    private SeekBar seekAnimSpeed;

    private TextView valueTapAction;
    private TextView tapAlarm;
    private TextView tapCustom;
    private TextView tapSettings;
    private TextView tapNone;

    private TextView btnExactAlarm;
    private final HashMap<Integer, Bitmap> styleThumbCache = new HashMap<>();

    private static final int[] PRESET_COLOR_VALUES = {
            0xFFF1EAD8, 0xFFFFFFFF, 0xFF1B1D24, 0xFFE5C17B,
            0xFFA8C8E8, 0xFFE6B0B8, 0xFFA9C7A8, 0xFFC4B5DC,
            0xFFE8A084, 0xFF7B8FA8, 0xFFCF8A5A, 0xFF9BD1C8
    };
    private static final String[] PRESET_COLOR_NAMES = {
            "Warm Cream", "Pure White", "Charcoal", "Antique Gold",
            "Sky Mist", "Blush Rose", "Sage Leaf", "Lavender",
            "Warm Coral", "Slate Blue", "Copper", "Seafoam Mint"
    };

    private View dayPartScroll;
    private TextView partLive;
    private TextView partMorning;
    private TextView partNoon;
    private TextView partAfternoon;
    private TextView partEvening;
    private TextView partNight;
    private TextView partMidnight;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable animRunnable = new Runnable() {
        @Override
        public void run() {
            float speedScale = WidgetPrefs.getAnimSpeed(MainActivity.this) / 50f;
            animPhase += 0.09f * speedScale;
            if (animatingCycle) {
                cycleHour += 0.08f;
                if (cycleHour >= 24f) cycleHour -= 24f;
                updateCycleOverlay();
            }
            updateArtworkAndPreviewClock();
            int st = WidgetPrefs.getArtworkStyle(MainActivity.this);
            boolean fast = animatingCycle
                    || (WidgetPrefs.isArtworkEnabled(MainActivity.this)
                    && (WidgetPrefs.isHouseStyle(st) || ArtStyle.isCitySkyStyle(st)));
            handler.postDelayed(this, fast ? 75L : 1000L);
        }
    };

    private static final class AppEntry {
        final String label;
        final String packageName;
        final Drawable icon;

        AppEntry(String label, String packageName, Drawable icon) {
            this.label = label;
            this.packageName = packageName;
            this.icon = icon;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Intent intent = getIntent();
        if (intent != null && AppWidgetManager.ACTION_APPWIDGET_CONFIGURE.equals(intent.getAction())) {
            int widgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
            );
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                Intent result = new Intent();
                result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
                setResult(RESULT_OK, result);
            }
        }

        bindViews();
        applyTypography();
        bindControls();
        setupPreviewDrag();
        syncControlsFromPrefs();
        updatePreview();

        WidgetPrefs.scheduleNextMinuteTick(this);
        WidgetPrefs.refreshAllWidgets(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncControlsFromPrefs();
        updateExactAlarmBanner();
        updatePreview();
        handler.removeCallbacks(animRunnable);
        handler.post(animRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(animRunnable);
    }

    private void bindViews() {
        previewStage = findViewById(R.id.preview_stage);
        previewStandardCard = findViewById(R.id.preview_standard_card);
        previewCompactCard = findViewById(R.id.preview_compact_card);
        previewOneLineCard = findViewById(R.id.preview_oneline_card);
        previewStdContent = findViewById(R.id.preview_std_content);
        previewCmpContent = findViewById(R.id.preview_cmp_content);
        previewStdBg = findViewById(R.id.preview_std_bg);
        previewStdFullBleed = findViewById(R.id.preview_std_fullbleed);
        previewCmpBg = findViewById(R.id.preview_cmp_bg);
        previewCmpFullBleed = findViewById(R.id.preview_cmp_fullbleed);
        previewOlBg = findViewById(R.id.preview_ol_bg);
        previewMoon = findViewById(R.id.preview_moon);
        previewClockImg = findViewById(R.id.preview_clock_img);
        previewCmpArt = findViewById(R.id.preview_cmp_art);
        previewCmpClock = findViewById(R.id.preview_cmp_clock);
        previewOlClockImg = findViewById(R.id.preview_ol_clock_img);
        previewCycleBadge = findViewById(R.id.preview_cycle_badge);
        btnPreviewCycle = findViewById(R.id.btn_preview_cycle);

        tabStandard = findViewById(R.id.tab_standard);
        tabCompact = findViewById(R.id.tab_compact);
        tabOneLine = findViewById(R.id.tab_oneline);
        btnAddDropdown = findViewById(R.id.btn_add_dropdown);

        stabStyle = findViewById(R.id.stab_style);
        stabLayout = findViewById(R.id.stab_layout);
        stabLook = findViewById(R.id.stab_look);
        stabTap = findViewById(R.id.stab_tap);
        panelTabStyle = findViewById(R.id.panel_tab_style);
        panelTabLayout = findViewById(R.id.panel_tab_layout);
        panelTabLook = findViewById(R.id.panel_tab_look);
        panelTabTap = findViewById(R.id.panel_tab_tap);

        citySkySettingsGroup = findViewById(R.id.city_sky_settings_group);
        cityPillsRow = findViewById(R.id.city_pills_row);
        tempUnitC = findViewById(R.id.temp_unit_c);
        tempUnitF = findViewById(R.id.temp_unit_f);
        weatherPillsRow = findViewById(R.id.weather_pills_row);
        btnRefreshWeather = findViewById(R.id.btn_refresh_weather);
        weatherStatusNote = findViewById(R.id.weather_status_note);

        themeDevice = findViewById(R.id.theme_device);
        themeDark = findViewById(R.id.theme_dark);
        themeLight = findViewById(R.id.theme_light);

        opacityValue = findViewById(R.id.opacity_value);
        seekOpacity = findViewById(R.id.seek_opacity);

        fontSizeValue = findViewById(R.id.font_size_value);
        seekFontSize = findViewById(R.id.seek_font_size);

        rowTextColor = findViewById(R.id.row_text_color);
        dotTextColor = findViewById(R.id.dot_text_color);
        valueTextColor = findViewById(R.id.value_text_color);

        posAuto = findViewById(R.id.pos_auto);
        posLeft = findViewById(R.id.pos_left);
        posRight = findViewById(R.id.pos_right);
        posTop = findViewById(R.id.pos_top);
        posBottom = findViewById(R.id.pos_bottom);

        switchArtwork = findViewById(R.id.switch_artwork);
        rowBrowseStyles = findViewById(R.id.row_browse_styles);
        styleRowThumb = findViewById(R.id.style_row_thumb);
        valueSelectedStyle = findViewById(R.id.value_selected_style);

        imgAdjustCard = findViewById(R.id.img_adjust_card);
        btnResetImgPos = findViewById(R.id.btn_reset_img_pos);
        imgYValue = findViewById(R.id.img_y_value);
        seekImgY = findViewById(R.id.seek_img_y);
        imgXValue = findViewById(R.id.img_x_value);
        seekImgX = findViewById(R.id.seek_img_x);
        imgScaleValue = findViewById(R.id.img_scale_value);
        seekImgScale = findViewById(R.id.seek_img_scale);
        animSpeedValue = findViewById(R.id.anim_speed_value);
        seekAnimSpeed = findViewById(R.id.seek_anim_speed);

        valueTapAction = findViewById(R.id.value_tap_action);
        tapAlarm = findViewById(R.id.tap_alarm);
        tapCustom = findViewById(R.id.tap_custom);
        tapSettings = findViewById(R.id.tap_settings);
        tapNone = findViewById(R.id.tap_none);

        btnExactAlarm = findViewById(R.id.btn_exact_alarm);

        dayPartScroll = findViewById(R.id.day_part_scroll);
        partLive = findViewById(R.id.part_live);
        partMorning = findViewById(R.id.part_morning);
        partNoon = findViewById(R.id.part_noon);
        partAfternoon = findViewById(R.id.part_afternoon);
        partEvening = findViewById(R.id.part_evening);
        partNight = findViewById(R.id.part_night);
        partMidnight = findViewById(R.id.part_midnight);
    }

    private void applyTypography() {
        Typeface eb = ClockBitmapRenderer.getTypeface(this);
        int[] uiIds = {
                R.id.settings_heading, R.id.tab_standard, R.id.tab_compact, R.id.tab_oneline,
                R.id.btn_add_dropdown, R.id.preview_cycle_badge,
                R.id.stab_style, R.id.stab_layout, R.id.stab_look, R.id.stab_tap,
                R.id.label_tap_action, R.id.value_tap_action,
                R.id.tap_alarm, R.id.tap_custom, R.id.tap_settings, R.id.tap_none,
                R.id.label_city_select, R.id.temp_unit_c, R.id.temp_unit_f,
                R.id.label_weather_select, R.id.btn_refresh_weather, R.id.weather_status_note,
                R.id.theme_device, R.id.theme_dark, R.id.theme_light,
                R.id.label_opacity, R.id.opacity_value,
                R.id.label_font_size, R.id.font_size_value,
                R.id.label_text_color, R.id.value_text_color,
                R.id.label_layout_pos, R.id.pos_auto, R.id.pos_left, R.id.pos_right, R.id.pos_top, R.id.pos_bottom,
                R.id.label_show_artwork,
                R.id.label_all_styles, R.id.value_selected_style, R.id.btn_browse_styles_label,
                R.id.label_img_hint, R.id.btn_reset_img_pos,
                R.id.label_img_y, R.id.img_y_value,
                R.id.label_img_x, R.id.img_x_value,
                R.id.label_img_scale, R.id.img_scale_value,
                R.id.btn_exact_alarm,
                R.id.part_live, R.id.part_morning, R.id.part_noon,
                R.id.part_afternoon, R.id.part_evening, R.id.part_night, R.id.part_midnight,
                R.id.hint_label
        };
        for (int id : uiIds) {
            TextView tv = findViewById(id);
            if (tv != null) tv.setTypeface(eb);
        }
    }

    private void selectSettingsTab(int tab) {
        activeSettingsTab = tab;
        setPillState(stabStyle, tab == 0);
        setPillState(stabLayout, tab == 1);
        setPillState(stabLook, tab == 2);
        setPillState(stabTap, tab == 3);
        panelTabStyle.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        panelTabLayout.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        panelTabLook.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
        panelTabTap.setVisibility(tab == 3 ? View.VISIBLE : View.GONE);
    }

    private TextView makeInlinePill(String label) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(11.5f);
        tv.setTypeface(ClockBitmapRenderer.getTypeface(this));
        tv.setSingleLine(true);
        int hp = Math.round(dp(11));
        int vp = Math.round(dp(6));
        tv.setPadding(hp, vp, hp, vp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Math.round(dp(6)));
        tv.setLayoutParams(lp);
        return tv;
    }

    private void bindControls() {
        tabStandard.setOnClickListener(v -> { activeTab = TAB_STANDARD; updatePreview(); });
        tabCompact.setOnClickListener(v -> { activeTab = TAB_COMPACT; updatePreview(); });
        tabOneLine.setOnClickListener(v -> { activeTab = TAB_ONELINE; updatePreview(); });

        stabStyle.setOnClickListener(v -> selectSettingsTab(0));
        stabLayout.setOnClickListener(v -> selectSettingsTab(1));
        stabLook.setOnClickListener(v -> selectSettingsTab(2));
        stabTap.setOnClickListener(v -> selectSettingsTab(3));
        selectSettingsTab(0);

        // Populate City Skyline horizontal pills (no dropdown)
        for (CityPreset c : CityPreset.ALL) {
            TextView pill = makeInlinePill(c.name);
            pill.setTag(c.id);
            pill.setOnClickListener(v -> {
                WidgetPrefs.setCityId(this, c.id);
                syncControlsFromPrefs();
                updateArtworkAndPreviewClock();
                WidgetPrefs.refreshAllWidgets(this);
                refreshCityWeather(false);
            });
            cityPillsRow.addView(pill);
        }

        // Populate Weather horizontal pills (no dropdown)
        for (String opt : WeatherService.OVERRIDE_OPTIONS) {
            TextView pill = makeInlinePill("Auto".equals(opt) ? "Auto (Live)" : opt);
            pill.setTag(opt);
            pill.setOnClickListener(v -> {
                WidgetPrefs.setWeatherOverride(this, opt);
                syncControlsFromPrefs();
                updateArtworkAndPreviewClock();
                WidgetPrefs.refreshAllWidgets(this);
            });
            weatherPillsRow.addView(pill);
        }

        tempUnitC.setOnClickListener(v -> {
            WidgetPrefs.setTempFahrenheit(this, false);
            syncControlsFromPrefs();
            updateArtworkAndPreviewClock();
            WidgetPrefs.refreshAllWidgets(this);
        });
        tempUnitF.setOnClickListener(v -> {
            WidgetPrefs.setTempFahrenheit(this, true);
            syncControlsFromPrefs();
            updateArtworkAndPreviewClock();
            WidgetPrefs.refreshAllWidgets(this);
        });
        btnRefreshWeather.setOnClickListener(v -> refreshCityWeather(true));

        // Top-right "+ Add ▾" dropdown menu
        btnAddDropdown.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(this, v);
            menu.getMenu().add(0, 1, 0, getString(R.string.add_standard_widget));
            menu.getMenu().add(0, 2, 1, getString(R.string.add_oneline_widget));
            menu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) requestPin(MoonTimeWidgetProvider.class);
                else if (item.getItemId() == 2) requestPin(OneLineWidgetProvider.class);
                return true;
            });
            menu.show();
        });

        partLive.setOnClickListener(v -> selectDayPart(-1));
        partMorning.setOnClickListener(v -> selectDayPart(0));
        partNoon.setOnClickListener(v -> selectDayPart(1));
        partAfternoon.setOnClickListener(v -> selectDayPart(2));
        partEvening.setOnClickListener(v -> selectDayPart(3));
        partNight.setOnClickListener(v -> selectDayPart(4));
        partMidnight.setOnClickListener(v -> selectDayPart(5));

        // Direct Tap Action pills (no dropdown)
        tapAlarm.setOnClickListener(v -> {
            WidgetPrefs.setTapAction(this, WidgetPrefs.TAP_ALARM, "", "Alarm / Clock");
            syncControlsFromPrefs();
            WidgetPrefs.refreshAllWidgets(this);
        });
        tapCustom.setOnClickListener(v -> showInstalledAppPicker());
        tapSettings.setOnClickListener(v -> {
            WidgetPrefs.setTapAction(this, WidgetPrefs.TAP_SETTINGS, "", "Widget Settings");
            syncControlsFromPrefs();
            WidgetPrefs.refreshAllWidgets(this);
        });
        tapNone.setOnClickListener(v -> {
            WidgetPrefs.setTapAction(this, WidgetPrefs.TAP_NONE, "", "Disabled");
            syncControlsFromPrefs();
            WidgetPrefs.refreshAllWidgets(this);
        });

        // Direct Position pills (no dropdown)
        posAuto.setOnClickListener(v -> setPosChoice(WidgetPrefs.POS_AUTO));
        posLeft.setOnClickListener(v -> setPosChoice(WidgetPrefs.POS_LEFT));
        posRight.setOnClickListener(v -> setPosChoice(WidgetPrefs.POS_RIGHT));
        posTop.setOnClickListener(v -> setPosChoice(WidgetPrefs.POS_TOP));
        posBottom.setOnClickListener(v -> setPosChoice(WidgetPrefs.POS_BOTTOM));

        btnExactAlarm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    i.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(this, "Open Settings → Apps → Moon & Time → Alarms & reminders", Toast.LENGTH_LONG).show();
                }
            }
        });

        themeDevice.setOnClickListener(v -> onThemeSelected(WidgetPrefs.THEME_SYSTEM));
        themeDark.setOnClickListener(v -> onThemeSelected(WidgetPrefs.THEME_DARK));
        themeLight.setOnClickListener(v -> onThemeSelected(WidgetPrefs.THEME_LIGHT));

        rowTextColor.setOnClickListener(v -> showColorPickerModal());
        rowBrowseStyles.setOnClickListener(v -> showAllStylesPicker());

        seekOpacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                opacityValue.setText(progress + "%");
                if (fromUser) {
                    WidgetPrefs.setBgOpacity(MainActivity.this, progress);
                    updatePreview();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                WidgetPrefs.refreshAllWidgets(MainActivity.this);
            }
        });

        seekFontSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int scale = progress + 60;
                fontSizeValue.setText(scale + "%");
                if (fromUser) {
                    WidgetPrefs.setFontScale(MainActivity.this, scale);
                    updateArtworkAndPreviewClock();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                WidgetPrefs.refreshAllWidgets(MainActivity.this);
            }
        });

        switchArtwork.setOnCheckedChangeListener((buttonView, isChecked) -> {
            WidgetPrefs.setArtworkEnabled(MainActivity.this, isChecked);
            if (!isChecked) {
                animatingCycle = false;
                selectedPartIndex = -1;
                cycleHour = -1f;
            }
            syncControlsFromPrefs();
            updatePreview();
            WidgetPrefs.refreshAllWidgets(MainActivity.this);
        });

        seekImgY.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = progress - 30;
                imgYValue.setText(formatSignedPercent(val));
                if (fromUser) {
                    WidgetPrefs.setImgOffsetY(MainActivity.this, val);
                    updateArtworkAndPreviewClock();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                WidgetPrefs.refreshAllWidgets(MainActivity.this);
            }
        });

        seekImgX.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = progress - 30;
                imgXValue.setText(formatSignedPercent(val));
                if (fromUser) {
                    WidgetPrefs.setImgOffsetX(MainActivity.this, val);
                    updateArtworkAndPreviewClock();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                WidgetPrefs.refreshAllWidgets(MainActivity.this);
            }
        });

        seekImgScale.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = progress + 50;
                imgScaleValue.setText(val + "%");
                if (fromUser) {
                    WidgetPrefs.setImgScale(MainActivity.this, val);
                    updateArtworkAndPreviewClock();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                WidgetPrefs.refreshAllWidgets(MainActivity.this);
            }
        });

        seekAnimSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = progress + 10;
                int ms = Math.max(150, Math.round(1150f - val * 10f));
                animSpeedValue.setText(val + "% (" + String.format(Locale.US, "%.2fs", ms / 1000f) + ")");
                if (fromUser) {
                    WidgetPrefs.setAnimSpeed(MainActivity.this, val);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                WidgetPrefs.refreshAllWidgets(MainActivity.this);
            }
        });

        btnResetImgPos.setOnClickListener(v -> {
            WidgetPrefs.setImgOffsetX(MainActivity.this, 0);
            WidgetPrefs.setImgOffsetY(MainActivity.this, 0);
            WidgetPrefs.setImgScale(MainActivity.this, 100);
            syncControlsFromPrefs();
            updateArtworkAndPreviewClock();
            WidgetPrefs.refreshAllWidgets(MainActivity.this);
        });

        btnPreviewCycle.setOnClickListener(v -> {
            animatingCycle = !animatingCycle;
            if (animatingCycle) {
                selectedPartIndex = -1;
                Calendar now = Calendar.getInstance();
                cycleHour = now.get(Calendar.HOUR_OF_DAY) + (now.get(Calendar.MINUTE) / 60f);
            } else {
                cycleHour = -1f;
            }
            updateCycleOverlay();
            syncDayPartPills();
            updateArtworkAndPreviewClock();
        });
    }

    /**
     * Allows dragging directly on the top preview card to reposition the house/image X & Y live.
     */
    private void setupPreviewDrag() {
        previewStage.setOnTouchListener((v, event) -> {
            boolean canDrag = activeTab != TAB_ONELINE
                    && WidgetPrefs.isArtworkEnabled(this)
                    && WidgetPrefs.isIllustratedHouseStyle(WidgetPrefs.getArtworkStyle(this));
            if (!canDrag) return false;

            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragStartX = event.getX();
                    dragStartY = event.getY();
                    dragStartOffX = WidgetPrefs.getImgOffsetX(this);
                    dragStartOffY = WidgetPrefs.getImgOffsetY(this);
                    draggingPreview = false;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = event.getX() - dragStartX;
                    float dy = event.getY() - dragStartY;
                    if (!draggingPreview && (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6))) {
                        draggingPreview = true;
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    if (draggingPreview) {
                        int nx = Math.max(-30, Math.min(30, dragStartOffX + Math.round((dx / Math.max(1f, v.getWidth())) * 120f)));
                        int ny = Math.max(-30, Math.min(30, dragStartOffY + Math.round((dy / Math.max(1f, v.getHeight())) * 100f)));
                        WidgetPrefs.setImgOffsetX(this, nx);
                        WidgetPrefs.setImgOffsetY(this, ny);
                        seekImgX.setProgress(nx + 30);
                        seekImgY.setProgress(ny + 30);
                        imgXValue.setText(formatSignedPercent(nx));
                        imgYValue.setText(formatSignedPercent(ny));
                        updateArtworkAndPreviewClock();
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (draggingPreview) {
                        draggingPreview = false;
                        v.getParent().requestDisallowInterceptTouchEvent(false);
                        WidgetPrefs.refreshAllWidgets(this);
                    }
                    return true;
                default:
                    return false;
            }
        });
    }

    private void updateCycleOverlay() {
        btnPreviewCycle.setImageResource(animatingCycle ? R.drawable.ic_pause_circle : R.drawable.ic_play_circle);
        if (animatingCycle && cycleHour >= 0f) {
            int hr = (int) Math.floor(cycleHour) % 24;
            int min = (int) Math.floor((cycleHour - Math.floor(cycleHour)) * 60f);
            int h12 = (hr % 12 == 0) ? 12 : (hr % 12);
            String ampm = (hr < 12) ? "AM" : "PM";
            previewCycleBadge.setText(DayCycle.getPartName(cycleHour) + " · " + h12 + ":" + String.format(Locale.US, "%02d", min) + " " + ampm);
            previewCycleBadge.setVisibility(View.VISIBLE);
        } else if (selectedPartIndex >= 0 && cycleHour >= 0f) {
            previewCycleBadge.setText(DayCycle.PART_NAMES[selectedPartIndex]);
            previewCycleBadge.setVisibility(View.VISIBLE);
        } else {
            previewCycleBadge.setVisibility(View.GONE);
        }
    }

    private void selectDayPart(int index) {
        animatingCycle = false;
        selectedPartIndex = index;
        cycleHour = (index < 0) ? -1f : DayCycle.PART_PREVIEW_HOURS[index];
        updateCycleOverlay();
        syncDayPartPills();
        updateArtworkAndPreviewClock();
    }

    private void syncDayPartPills() {
        setPillState(partLive, !animatingCycle && selectedPartIndex == -1);
        setPillState(partMorning, !animatingCycle && selectedPartIndex == 0);
        setPillState(partNoon, !animatingCycle && selectedPartIndex == 1);
        setPillState(partAfternoon, !animatingCycle && selectedPartIndex == 2);
        setPillState(partEvening, !animatingCycle && selectedPartIndex == 3);
        setPillState(partNight, !animatingCycle && selectedPartIndex == 4);
        setPillState(partMidnight, !animatingCycle && selectedPartIndex == 5);
    }

    private void setPosChoice(int pos) {
        WidgetPrefs.setLayoutPos(this, pos);
        syncControlsFromPrefs();
        updatePreview();
        WidgetPrefs.refreshAllWidgets(this);
    }

    private void showColorPickerModal() {
        final boolean[] useCustom = {WidgetPrefs.isCustomTextColorEnabled(this)};
        int initial = useCustom[0]
                ? WidgetPrefs.getCustomTextColor(this)
                : WidgetPrefs.getPrimaryTextColor(WidgetPrefs.isEffectiveDark(this));
        final float[] hsv = new float[3];
        Color.colorToHSV(initial, hsv);
        final int[] chosen = {initial | 0xFF000000};

        Typeface eb = ClockBitmapRenderer.getTypeface(this);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(dp(16));
        container.setPadding(pad, Math.round(dp(10)), pad, Math.round(dp(6)));

        // Top preview row: big circular swatch + hex readout + "Follow Theme" toggle pill
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topLp.bottomMargin = Math.round(dp(14));

        View bigSwatch = new View(this);
        int bs = Math.round(dp(44));
        LinearLayout.LayoutParams bsLp = new LinearLayout.LayoutParams(bs, bs);
        bsLp.setMarginEnd(Math.round(dp(12)));
        top.addView(bigSwatch, bsLp);

        LinearLayout hexCol = new LinearLayout(this);
        hexCol.setOrientation(LinearLayout.VERTICAL);
        hexCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView hexReadout = new TextView(this);
        hexReadout.setTypeface(eb);
        hexReadout.setTextSize(18f);
        hexReadout.setTextColor(WidgetPrefs.DARK_TEXT);
        hexCol.addView(hexReadout);
        TextView modeHint = new TextView(this);
        modeHint.setTypeface(eb);
        modeHint.setTextSize(11.5f);
        modeHint.setTextColor(WidgetPrefs.DARK_TEXT_PERIOD);
        hexCol.addView(modeHint);
        top.addView(hexCol);

        TextView themeBtn = new TextView(this);
        themeBtn.setTypeface(eb);
        themeBtn.setTextSize(12f);
        themeBtn.setText("Theme");
        themeBtn.setPadding(Math.round(dp(12)), Math.round(dp(6)), Math.round(dp(12)), Math.round(dp(6)));
        top.addView(themeBtn);
        container.addView(top, topLp);

        // 2x6 curated editorial swatches grid
        final List<View> dots = new ArrayList<>();
        int dotSize = Math.round(dp(30));
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = Math.round(dp(8));
            for (int colIdx = 0; colIdx < 6; colIdx++) {
                int idx = rowIdx * 6 + colIdx;
                int c = PRESET_COLOR_VALUES[idx];
                View dot = new View(this);
                dot.setTag(c);
                dot.setContentDescription(PRESET_COLOR_NAMES[idx]);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dotSize, dotSize);
                if (colIdx < 5) dlp.setMarginEnd(Math.round(dp(10)));
                dots.add(dot);
                r.addView(dot, dlp);
            }
            container.addView(r, rLp);
        }

        // HSB Sliders
        TextView lHue = makeSliderLabel("Hue", eb); container.addView(lHue);
        SeekBar sHue = new SeekBar(this); sHue.setMax(360); sHue.setProgress(Math.round(hsv[0])); container.addView(sHue);
        TextView lSat = makeSliderLabel("Saturation", eb); container.addView(lSat);
        SeekBar sSat = new SeekBar(this); sSat.setMax(100); sSat.setProgress(Math.round(hsv[1] * 100f)); container.addView(sSat);
        TextView lVal = makeSliderLabel("Brightness", eb); container.addView(lVal);
        SeekBar sVal = new SeekBar(this); sVal.setMax(100); sVal.setProgress(Math.round(hsv[2] * 100f)); container.addView(sVal);

        Runnable refresh = () -> {
            int display = useCustom[0]
                    ? (chosen[0] | 0xFF000000)
                    : WidgetPrefs.getPrimaryTextColor(WidgetPrefs.isEffectiveDark(this));
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(display);
            gd.setStroke(Math.round(dp(1.5f)), 0x66FFFFFF);
            bigSwatch.setBackground(gd);
            hexReadout.setText(formatHex(display));
            modeHint.setText(useCustom[0] ? "Custom Color" : "Follows Device / Theme");
            setPillState(themeBtn, !useCustom[0]);

            for (View d : dots) {
                int c = (Integer) d.getTag();
                boolean sel = useCustom[0] && ((c & 0x00FFFFFF) == (chosen[0] & 0x00FFFFFF));
                GradientDrawable dg = new GradientDrawable();
                dg.setShape(GradientDrawable.OVAL);
                dg.setColor(c);
                dg.setStroke(Math.round(dp(sel ? 2.8f : 1f)), sel ? WidgetPrefs.DARK_TEXT : 0x55FFFFFF);
                d.setBackground(dg);
                d.setScaleX(sel ? 1.12f : 1f);
                d.setScaleY(sel ? 1.12f : 1f);
            }
        };

        themeBtn.setOnClickListener(v -> { useCustom[0] = false; refresh.run(); });
        for (View d : dots) {
            d.setOnClickListener(v -> {
                int c = (Integer) d.getTag();
                useCustom[0] = true;
                chosen[0] = c;
                Color.colorToHSV(c, hsv);
                sHue.setProgress(Math.round(hsv[0]));
                sSat.setProgress(Math.round(hsv[1] * 100f));
                sVal.setProgress(Math.round(hsv[2] * 100f));
                refresh.run();
            });
        }

        SeekBar.OnSeekBarChangeListener sl = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                useCustom[0] = true;
                if (seekBar == sHue) hsv[0] = progress;
                else if (seekBar == sSat) hsv[1] = progress / 100f;
                else hsv[2] = progress / 100f;
                chosen[0] = Color.HSVToColor(hsv) | 0xFF000000;
                refresh.run();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        };
        sHue.setOnSeekBarChangeListener(sl);
        sSat.setOnSeekBarChangeListener(sl);
        sVal.setOnSeekBarChangeListener(sl);
        refresh.run();

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Time & Date Color")
                .setView(container)
                .setPositiveButton("Apply", (d, w) -> {
                    if (useCustom[0]) WidgetPrefs.setCustomTextColor(MainActivity.this, chosen[0]);
                    else WidgetPrefs.setCustomTextColorEnabled(MainActivity.this, false);
                    syncControlsFromPrefs();
                    updateArtworkAndPreviewClock();
                    WidgetPrefs.refreshAllWidgets(MainActivity.this);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private TextView makeSliderLabel(String text, Typeface tf) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTypeface(tf);
        tv.setTextSize(12f);
        tv.setTextColor(WidgetPrefs.DARK_TEXT_MUTED);
        tv.setPadding(0, Math.round(dp(6)), 0, 0);
        return tv;
    }

    private void showInstalledAppPicker() {
        PackageManager pm = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(query, 0);

        List<AppEntry> allApps = new ArrayList<>();
        for (ResolveInfo ri : resolved) {
            allApps.add(new AppEntry(ri.loadLabel(pm).toString(), ri.activityInfo.packageName, ri.loadIcon(pm)));
        }
        Collections.sort(allApps, Comparator.comparing(a -> a.label.toLowerCase(Locale.getDefault())));
        if (allApps.isEmpty()) {
            Toast.makeText(this, "No launchable apps found", Toast.LENGTH_SHORT).show();
            return;
        }

        List<AppEntry> filtered = new ArrayList<>(allApps);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(dp(14));
        container.setPadding(pad, pad, pad, pad);

        EditText search = new EditText(this);
        search.setHint("Search apps…");
        search.setSingleLine(true);
        search.setTextColor(WidgetPrefs.DARK_TEXT);
        search.setHintTextColor(0x88F1EAD8);
        container.addView(search);

        ListView listView = new ListView(this);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(360)));
        listParams.topMargin = Math.round(dp(8));
        container.addView(listView, listParams);

        BaseAdapter adapter = new BaseAdapter() {
            @Override public int getCount() { return filtered.size(); }
            @Override public Object getItem(int position) { return filtered.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                AppEntry entry = filtered.get(position);
                LinearLayout row = (LinearLayout) convertView;
                if (row == null) {
                    row = new LinearLayout(MainActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    int rp = Math.round(dp(10));
                    row.setPadding(rp / 2, rp, rp / 2, rp);
                    ImageView iv = new ImageView(MainActivity.this);
                    int iconSize = Math.round(dp(34));
                    LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(iconSize, iconSize);
                    ip.setMarginEnd(Math.round(dp(12)));
                    row.addView(iv, ip);
                    TextView tv = new TextView(MainActivity.this);
                    tv.setTextSize(15f);
                    tv.setTextColor(WidgetPrefs.DARK_TEXT);
                    tv.setSingleLine(true);
                    row.addView(tv);
                }
                ((ImageView) row.getChildAt(0)).setImageDrawable(entry.icon);
                ((TextView) row.getChildAt(1)).setText(entry.label);
                return row;
            }
        };
        listView.setAdapter(adapter);

        AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Choose App")
                .setView(container)
                .setNegativeButton("Cancel", null)
                .create();

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s.toString().trim().toLowerCase(Locale.getDefault());
                filtered.clear();
                for (AppEntry e : allApps) {
                    if (q.isEmpty() || e.label.toLowerCase(Locale.getDefault()).contains(q)
                            || e.packageName.toLowerCase(Locale.getDefault()).contains(q)) {
                        filtered.add(e);
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        listView.setOnItemClickListener((parent, view, position, id) -> {
            AppEntry picked = filtered.get(position);
            WidgetPrefs.setTapAction(this, WidgetPrefs.TAP_CUSTOM_APP, picked.packageName, picked.label);
            syncControlsFromPrefs();
            WidgetPrefs.refreshAllWidgets(this);
            dialog.dismiss();
        });
        dialog.show();
    }

    /**
     * Split-pane Style Gallery Modal matching the user's [ list | image ] sketch:
     * Left pane: searchable scrollable list of all 41 themes.
     * Right pane: big live artwork preview + Remove Sky Background toggle + Soft Edge Blur slider.
     */
    private void showAllStylesPicker() {
        final int[] catFilter = {-1};
        final int[] pendingStyle = {WidgetPrefs.getArtworkStyle(this)};
        final boolean[] pendingRemoveSky = {WidgetPrefs.isRemoveSkyBg(this)};
        final int[] pendingBlur = {WidgetPrefs.getEdgeBlur(this)};
        final List<ArtStyle.Info> filtered = new ArrayList<>();
        Collections.addAll(filtered, ArtStyle.ALL);

        styleThumbCache.clear();
        final long nowMs = System.currentTimeMillis();
        final boolean isDark = WidgetPrefs.isEffectiveDark(this);
        final float hourParam = (animatingCycle || selectedPartIndex >= 0) ? cycleHour : -1f;
        final Typeface eb = ClockBitmapRenderer.getTypeface(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(dp(12));
        root.setPadding(pad, Math.round(dp(8)), pad, Math.round(dp(6)));

        // Search box
        EditText search = new EditText(this);
        search.setHint("Search " + ArtStyle.ALL.length + " styles…");
        search.setSingleLine(true);
        search.setTextColor(WidgetPrefs.DARK_TEXT);
        search.setHintTextColor(0x88F1EAD8);
        search.setTypeface(eb);
        root.addView(search);

        // Category pills
        LinearLayout catRow = new LinearLayout(this);
        catRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams catParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        catParams.topMargin = Math.round(dp(6));
        catParams.bottomMargin = Math.round(dp(10));
        String[] catLabels = {"All", "Core", "Painting", "Anim", "City"};
        int[] catIds = {-1, ArtStyle.CAT_CORE, ArtStyle.CAT_PAINTING, ArtStyle.CAT_ANIMATION, ArtStyle.CAT_CITY_SKY};
        final TextView[] catBtns = new TextView[5];
        for (int i = 0; i < 5; i++) {
            TextView pill = new TextView(this);
            pill.setText(catLabels[i]);
            pill.setTextSize(11f);
            pill.setTypeface(eb);
            pill.setGravity(Gravity.CENTER);
            int vp = Math.round(dp(5));
            pill.setPadding(0, vp, 0, vp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 4) lp.setMarginEnd(Math.round(dp(4)));
            setPillState(pill, i == 0);
            catBtns[i] = pill;
            catRow.addView(pill, lp);
        }
        root.addView(catRow, catParams);

        // Split pane: LEFT ListView | RIGHT Live Preview & Effects
        LinearLayout split = new LinearLayout(this);
        split.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams splitLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(340)));
        root.addView(split, splitLp);

        ListView listView = new ListView(this);
        listView.setDividerHeight(1);
        LinearLayout.LayoutParams lvLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.08f);
        lvLp.setMarginEnd(Math.round(dp(8)));
        split.addView(listView, lvLp);

        // Right preview panel
        LinearLayout rightPane = new LinearLayout(this);
        rightPane.setOrientation(LinearLayout.VERTICAL);
        rightPane.setGravity(Gravity.CENTER_HORIZONTAL);
        rightPane.setBackgroundResource(R.drawable.row_bg);
        int rp = Math.round(dp(10));
        rightPane.setPadding(rp, rp, rp, rp);
        LinearLayout.LayoutParams rpLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.92f);
        split.addView(rightPane, rpLp);

        ImageView bigPreview = new ImageView(this);
        bigPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams bpLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(130)));
        bpLp.bottomMargin = Math.round(dp(8));
        rightPane.addView(bigPreview, bpLp);

        TextView pvTitle = new TextView(this);
        pvTitle.setTypeface(eb);
        pvTitle.setTextColor(WidgetPrefs.DARK_TEXT);
        pvTitle.setTextSize(13.5f);
        pvTitle.setGravity(Gravity.CENTER);
        pvTitle.setMaxLines(2);
        rightPane.addView(pvTitle);

        TextView pvDesc = new TextView(this);
        pvDesc.setTypeface(eb);
        pvDesc.setTextColor(WidgetPrefs.DARK_TEXT_PERIOD);
        pvDesc.setTextSize(10.5f);
        pvDesc.setGravity(Gravity.CENTER);
        pvDesc.setPadding(0, Math.round(dp(2)), 0, Math.round(dp(10)));
        rightPane.addView(pvDesc);

        LinearLayout effectsBox = new LinearLayout(this);
        effectsBox.setOrientation(LinearLayout.VERTICAL);
        effectsBox.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout skyRow = new LinearLayout(this);
        skyRow.setOrientation(LinearLayout.HORIZONTAL);
        skyRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView skyLbl = new TextView(this);
        skyLbl.setTypeface(eb);
        skyLbl.setTextSize(11f);
        skyLbl.setTextColor(WidgetPrefs.DARK_TEXT_MUTED);
        skyLbl.setText("Remove Sky");
        skyLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        skyRow.addView(skyLbl);
        Switch swSky = new Switch(this);
        swSky.setChecked(pendingRemoveSky[0]);
        skyRow.addView(swSky);
        effectsBox.addView(skyRow);

        LinearLayout blurBox = new LinearLayout(this);
        blurBox.setOrientation(LinearLayout.VERTICAL);
        blurBox.setPadding(0, Math.round(dp(6)), 0, 0);
        TextView blurLbl = new TextView(this);
        blurLbl.setTypeface(eb);
        blurLbl.setTextSize(11f);
        blurLbl.setTextColor(WidgetPrefs.DARK_TEXT_MUTED);
        blurBox.addView(blurLbl);
        SeekBar sBlur = new SeekBar(this);
        sBlur.setMax(100);
        sBlur.setProgress(pendingBlur[0]);
        blurBox.addView(sBlur);
        effectsBox.addView(blurBox);
        rightPane.addView(effectsBox);

        final int cityId = WidgetPrefs.getCityId(this);
        final CityPreset cityObj = CityPreset.get(cityId);
        final WeatherService.Data cityWeather = WeatherService.getCachedOrFallback(this, cityObj);
        final String cityWeatherOv = WidgetPrefs.getWeatherOverride(this);
        final boolean cityFahr = WidgetPrefs.isTempFahrenheit(this);

        Runnable refreshRight = () -> {
            ArtStyle.Info info = ArtStyle.get(pendingStyle[0]);
            pvTitle.setText(info.name);
            pvDesc.setText(info.categoryLabel() + " · " + info.shortDesc);
            boolean ill = info.isIllustrated;
            effectsBox.setVisibility(ill ? View.VISIBLE : View.GONE);
            blurBox.setVisibility((ill && !pendingRemoveSky[0]) ? View.VISIBLE : View.GONE);
            blurLbl.setText("Soft Edge Blur · " + pendingBlur[0] + "%");

            Bitmap bmp;
            if (ArtStyle.isCitySkyStyle(info.id)) {
                bmp = CitySkyRenderer.render(this, 360, 180, nowMs, cityId,
                        info.id - ArtStyle.CITY_STYLE_BASE, cityWeather, cityWeatherOv, cityFahr, hourParam, 0f);
            } else if (info.id == ArtStyle.OIL_PAINT_HOME || info.id == ArtStyle.ANIME_HOME) {
                bmp = (!pendingRemoveSky[0] && pendingBlur[0] > 0)
                        ? ArtworkSceneRenderer.renderFullBleedScene(this, nowMs, 260, 200, 24f, isDark,
                        info.id == ArtStyle.OIL_PAINT_HOME, ArtStyleRenderer.SIDE_LEFT, pendingBlur[0], hourParam, 0f)
                        : ArtworkSceneRenderer.renderIllustratedHouseScene(this, nowMs, 220, isDark,
                        info.id == ArtStyle.OIL_PAINT_HOME, pendingRemoveSky[0], pendingBlur[0], hourParam, 0f);
            } else if (ill) {
                bmp = (!pendingRemoveSky[0] && pendingBlur[0] > 0)
                        ? ArtStyleRenderer.renderFullBleed(this, info.id, nowMs, 260, 200, 24f, isDark,
                        ArtStyleRenderer.SIDE_LEFT, pendingBlur[0], hourParam, 0f)
                        : ArtStyleRenderer.renderSquare(this, info.id, nowMs, 220, isDark, pendingRemoveSky[0], hourParam, 0f);
            } else {
                bmp = ArtStyleRenderer.renderThumbnail(this, info.id, nowMs, 220, isDark, hourParam);
            }
            bigPreview.setImageBitmap(bmp);
        };

        BaseAdapter adapter = new BaseAdapter() {
            @Override public int getCount() { return filtered.size(); }
            @Override public Object getItem(int position) { return filtered.get(position); }
            @Override public long getItemId(int position) { return filtered.get(position).id; }
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                ArtStyle.Info info = filtered.get(position);
                LinearLayout row = (LinearLayout) convertView;
                if (row == null) {
                    row = new LinearLayout(MainActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    int rpx = Math.round(dp(6));
                    row.setPadding(rpx, rpx, rpx, rpx);

                    ImageView thumb = new ImageView(MainActivity.this);
                    int ts = Math.round(dp(38));
                    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ts, ts);
                    tp.setMarginEnd(Math.round(dp(8)));
                    thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    row.addView(thumb, tp);

                    LinearLayout texts = new LinearLayout(MainActivity.this);
                    texts.setOrientation(LinearLayout.VERTICAL);
                    texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    TextView title = new TextView(MainActivity.this);
                    title.setTextSize(12.5f);
                    title.setTypeface(eb);
                    title.setSingleLine(true);
                    texts.addView(title);
                    TextView sub = new TextView(MainActivity.this);
                    sub.setTextSize(10f);
                    sub.setTypeface(eb);
                    sub.setSingleLine(true);
                    texts.addView(sub);
                    row.addView(texts);
                }
                boolean sel = (info.id == pendingStyle[0]);
                row.setBackgroundColor(sel ? 0x26F1EAD8 : 0x00000000);
                ImageView thumb = (ImageView) row.getChildAt(0);
                Bitmap bmp = styleThumbCache.get(info.id);
                if (bmp == null || bmp.isRecycled()) {
                    bmp = ArtStyle.isCitySkyStyle(info.id)
                            ? CitySkyRenderer.render(MainActivity.this, 128, 64, nowMs, cityId,
                                    info.id - ArtStyle.CITY_STYLE_BASE, cityWeather, cityWeatherOv, cityFahr, hourParam, 0f)
                            : ArtStyleRenderer.renderThumbnail(MainActivity.this, info.id, nowMs, 72, isDark, hourParam);
                    styleThumbCache.put(info.id, bmp);
                }
                thumb.setImageBitmap(bmp);
                LinearLayout texts = (LinearLayout) row.getChildAt(1);
                TextView t = (TextView) texts.getChildAt(0);
                TextView s = (TextView) texts.getChildAt(1);
                t.setText(info.name);
                t.setTextColor(sel ? WidgetPrefs.DARK_TEXT : WidgetPrefs.DARK_TEXT_MUTED);
                s.setText(info.categoryLabel());
                s.setTextColor(WidgetPrefs.DARK_TEXT_PERIOD);
                return row;
            }
        };
        listView.setAdapter(adapter);

        Runnable applyFilter = () -> {
            String q = search.getText().toString().trim().toLowerCase(Locale.getDefault());
            filtered.clear();
            for (ArtStyle.Info info : ArtStyle.ALL) {
                boolean catOk = (catFilter[0] == -1 || info.category == catFilter[0]);
                boolean qOk = q.isEmpty() || info.name.toLowerCase(Locale.getDefault()).contains(q)
                        || info.shortDesc.toLowerCase(Locale.getDefault()).contains(q)
                        || info.categoryLabel().toLowerCase(Locale.getDefault()).contains(q);
                if (catOk && qOk) filtered.add(info);
            }
            adapter.notifyDataSetChanged();
        };

        for (int i = 0; i < 5; i++) {
            final int idx = i;
            catBtns[i].setOnClickListener(v -> {
                catFilter[0] = catIds[idx];
                for (int j = 0; j < 5; j++) setPillState(catBtns[j], j == idx);
                applyFilter.run();
            });
        }
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilter.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        listView.setOnItemClickListener((parent, view, position, id) -> {
            pendingStyle[0] = filtered.get(position).id;
            adapter.notifyDataSetChanged();
            refreshRight.run();
        });
        swSky.setOnCheckedChangeListener((b, isChecked) -> { pendingRemoveSky[0] = isChecked; refreshRight.run(); });
        sBlur.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean u) { pendingBlur[0] = p; refreshRight.run(); }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        refreshRight.run();

        AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Artwork Style (" + ArtStyle.ALL.length + ")")
                .setView(root)
                .setPositiveButton("Apply", (d, w) -> {
                    WidgetPrefs.setArtworkStyle(this, pendingStyle[0]);
                    WidgetPrefs.setRemoveSkyBg(this, pendingRemoveSky[0]);
                    WidgetPrefs.setEdgeBlur(this, pendingBlur[0]);
                    if (!WidgetPrefs.isHouseStyle(pendingStyle[0])) {
                        animatingCycle = false;
                        selectedPartIndex = -1;
                        cycleHour = -1f;
                    }
                    syncControlsFromPrefs();
                    updatePreview();
                    WidgetPrefs.refreshAllWidgets(this);
                })
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnDismissListener(d -> styleThumbCache.clear());
        dialog.show();
    }

    private void refreshCityWeather(boolean force) {
        CityPreset city = CityPreset.get(WidgetPrefs.getCityId(this));
        if (force) {
            btnRefreshWeather.setText("…");
            btnRefreshWeather.setEnabled(false);
        }
        WeatherService.refreshIfStale(this, city, force, data -> runOnUiThread(() -> {
            btnRefreshWeather.setText("↻ Sync");
            btnRefreshWeather.setEnabled(true);
            syncControlsFromPrefs();
            updateArtworkAndPreviewClock();
            if (force) {
                WidgetPrefs.refreshAllWidgets(MainActivity.this);
                Toast.makeText(
                        MainActivity.this,
                        data.isLive ? ("Synced " + city.name + ": " + data.formattedTemp(WidgetPrefs.isTempFahrenheit(MainActivity.this)) + " · " + data.condition)
                                    : "Offline — showing fallback weather",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }));
    }

    private void updateExactAlarmBanner() {
        btnExactAlarm.setVisibility(
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !WidgetPrefs.canScheduleExactAlarms(this))
                        ? View.VISIBLE : View.GONE
        );
    }

    private void onThemeSelected(int mode) {
        WidgetPrefs.setThemeMode(this, mode);
        syncControlsFromPrefs();
        updatePreview();
        WidgetPrefs.refreshAllWidgets(this);
    }

    private void syncControlsFromPrefs() {
        valueTapAction.setText(WidgetPrefs.getTapDisplaySummary(this));
        int tapMode = WidgetPrefs.getTapMode(this);
        setPillState(tapAlarm, tapMode == WidgetPrefs.TAP_ALARM);
        setPillState(tapCustom, tapMode == WidgetPrefs.TAP_CUSTOM_APP);
        setPillState(tapSettings, tapMode == WidgetPrefs.TAP_SETTINGS);
        setPillState(tapNone, tapMode == WidgetPrefs.TAP_NONE);

        int themeMode = WidgetPrefs.getThemeMode(this);
        setPillState(themeDevice, themeMode == WidgetPrefs.THEME_SYSTEM);
        setPillState(themeDark, themeMode == WidgetPrefs.THEME_DARK);
        setPillState(themeLight, themeMode == WidgetPrefs.THEME_LIGHT);

        int opacity = WidgetPrefs.getBgOpacity(this);
        seekOpacity.setProgress(opacity);
        opacityValue.setText(opacity + "%");

        int fontScale = WidgetPrefs.getFontScale(this);
        seekFontSize.setProgress(fontScale - 60);
        fontSizeValue.setText(fontScale + "%");

        boolean isDark = WidgetPrefs.isEffectiveDark(this);
        boolean customCol = WidgetPrefs.isCustomTextColorEnabled(this);
        int displayCol = customCol ? WidgetPrefs.getCustomTextColor(this) : WidgetPrefs.getPrimaryTextColor(isDark);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(displayCol);
        dg.setStroke(Math.round(dp(1f)), 0x66FFFFFF);
        dotTextColor.setBackground(dg);
        valueTextColor.setText(customCol ? formatHex(displayCol) : "Follow Theme");

        int layoutPos = WidgetPrefs.getLayoutPos(this);
        setPillState(posAuto, layoutPos == WidgetPrefs.POS_AUTO);
        setPillState(posLeft, layoutPos == WidgetPrefs.POS_LEFT);
        setPillState(posRight, layoutPos == WidgetPrefs.POS_RIGHT);
        setPillState(posTop, layoutPos == WidgetPrefs.POS_TOP);
        setPillState(posBottom, layoutPos == WidgetPrefs.POS_BOTTOM);

        boolean showArt = WidgetPrefs.isArtworkEnabled(this);
        switchArtwork.setChecked(showArt);
        rowBrowseStyles.setAlpha(showArt ? 1f : 0.4f);
        rowBrowseStyles.setEnabled(showArt);

        int style = WidgetPrefs.getArtworkStyle(this);
        ArtStyle.Info info = ArtStyle.get(style);
        valueSelectedStyle.setText(info.name + " · " + info.categoryLabel());

        boolean isCityStyle = showArt && ArtStyle.isCitySkyStyle(style);
        CityPreset city = CityPreset.get(WidgetPrefs.getCityId(this));
        boolean fahrenheit = WidgetPrefs.isTempFahrenheit(this);
        String weatherOv = WidgetPrefs.getWeatherOverride(this);
        WeatherService.Data wData = WeatherService.getCachedOrFallback(this, city);

        if (ArtStyle.isCitySkyStyle(style)) {
            styleRowThumb.setImageBitmap(CitySkyRenderer.render(
                    this, 128, 64, System.currentTimeMillis(), city.id, style - ArtStyle.CITY_STYLE_BASE,
                    wData, weatherOv, fahrenheit,
                    (animatingCycle || selectedPartIndex >= 0) ? cycleHour : -1f, 0f
            ));
        } else {
            styleRowThumb.setImageBitmap(ArtStyleRenderer.renderThumbnail(
                    this, style, System.currentTimeMillis(), 72, isDark,
                    (animatingCycle || selectedPartIndex >= 0) ? cycleHour : -1f
            ));
        }

        boolean showImgAdjust = showArt && info.isIllustrated;
        imgAdjustCard.setVisibility(showImgAdjust ? View.VISIBLE : View.GONE);

        int ox = WidgetPrefs.getImgOffsetX(this);
        int oy = WidgetPrefs.getImgOffsetY(this);
        int sc = WidgetPrefs.getImgScale(this);
        seekImgX.setProgress(ox + 30);
        imgXValue.setText(formatSignedPercent(ox));
        seekImgY.setProgress(oy + 30);
        imgYValue.setText(formatSignedPercent(oy));
        seekImgScale.setProgress(sc - 50);
        imgScaleValue.setText(sc + "%");

        int spd = WidgetPrefs.getAnimSpeed(this);
        int spdMs = WidgetPrefs.getAnimIntervalMs(this);
        seekAnimSpeed.setProgress(spd - 10);
        animSpeedValue.setText(spd + "% (" + String.format(Locale.US, "%.2fs", spdMs / 1000f) + ")");

        syncDayPartPills();
        updateCycleOverlay();

        citySkySettingsGroup.setVisibility(isCityStyle ? View.VISIBLE : View.GONE);

        for (int i = 0; i < cityPillsRow.getChildCount(); i++) {
            TextView p = (TextView) cityPillsRow.getChildAt(i);
            setPillState(p, ((Integer) p.getTag()) == city.id);
        }
        setPillState(tempUnitC, !fahrenheit);
        setPillState(tempUnitF, fahrenheit);
        for (int i = 0; i < weatherPillsRow.getChildCount(); i++) {
            TextView p = (TextView) weatherPillsRow.getChildAt(i);
            setPillState(p, weatherOv.equals(p.getTag()));
        }
        weatherStatusNote.setText(
                (wData.isLive ? "Live · " : "Offline fallback · ")
                        + wData.formattedTemp(fahrenheit) + " · " + wData.condition
                        + " (Open-Meteo, 30-min cache)"
        );
    }

    private String formatSignedPercent(int v) {
        return (v > 0 ? "+" : "") + v + "%";
    }

    private String formatHex(int color) {
        return String.format(Locale.US, "#%06X", (color & 0x00FFFFFF));
    }

    private void setPillState(TextView tv, boolean selected) {
        tv.setBackgroundResource(selected ? R.drawable.pill_selected : R.drawable.pill_unselected);
        tv.setTextColor(selected ? WidgetPrefs.DARK_BG : WidgetPrefs.DARK_TEXT_MUTED);
    }

    private void applyPreviewContentLayout(
            LinearLayout container, ImageView artView, ImageView clockView,
            int artSide, boolean showArt, boolean isCompactCard
    ) {
        int key = (artSide << 2) | (showArt ? 2 : 0) | (isCompactCard ? 1 : 0);
        if (isCompactCard && appliedCmpLayoutKey == key) return;
        if (!isCompactCard && appliedStdLayoutKey == key) return;
        if (isCompactCard) appliedCmpLayoutKey = key;
        else appliedStdLayoutKey = key;

        container.removeAllViews();
        if (!showArt) {
            container.setOrientation(LinearLayout.HORIZONTAL);
            int p = Math.round(dp(isCompactCard ? 10 : 18));
            container.setPadding(p, p, p, p);
            clockView.setPadding(0, 0, 0, 0);
            container.addView(artView, new LinearLayout.LayoutParams(0, 0));
            container.addView(clockView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return;
        }

        if (artSide == ArtStyleRenderer.SIDE_LEFT || artSide == ArtStyleRenderer.SIDE_RIGHT) {
            container.setOrientation(LinearLayout.HORIZONTAL);
            container.setGravity(Gravity.CENTER_VERTICAL);
            int phStart = Math.round(dp(isCompactCard ? 10 : (artSide == ArtStyleRenderer.SIDE_LEFT ? 20 : 22)));
            int phEnd = Math.round(dp(isCompactCard ? 10 : (artSide == ArtStyleRenderer.SIDE_LEFT ? 22 : 20)));
            int pv = Math.round(dp(isCompactCard ? 10 : 14));
            container.setPadding(phStart, pv, phEnd, pv);
            LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.39f);
            LinearLayout.LayoutParams clkLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.61f);
            int gap = Math.round(dp(isCompactCard ? 4 : 8));
            if (artSide == ArtStyleRenderer.SIDE_LEFT) {
                clockView.setPadding(gap, 0, 0, 0);
                container.addView(artView, artLp);
                container.addView(clockView, clkLp);
            } else {
                clockView.setPadding(0, 0, gap, 0);
                container.addView(clockView, clkLp);
                container.addView(artView, artLp);
            }
        } else {
            container.setOrientation(LinearLayout.VERTICAL);
            container.setGravity(Gravity.CENTER);
            int p = Math.round(dp(10));
            container.setPadding(p, p, p, p);
            LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.58f);
            LinearLayout.LayoutParams clkLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.42f);
            int gap = Math.round(dp(2));
            if (artSide == ArtStyleRenderer.SIDE_TOP) {
                clockView.setPadding(0, gap, 0, 0);
                container.addView(artView, artLp);
                container.addView(clockView, clkLp);
            } else {
                clockView.setPadding(0, 0, 0, gap);
                container.addView(clockView, clkLp);
                container.addView(artView, artLp);
            }
        }
    }

    private void updatePreview() {
        boolean isDark = WidgetPrefs.isEffectiveDark(this);
        int opacity = WidgetPrefs.getBgOpacity(this);
        boolean showArt = WidgetPrefs.isArtworkEnabled(this);
        int style = WidgetPrefs.getArtworkStyle(this);

        setPillState(tabStandard, activeTab == TAB_STANDARD);
        setPillState(tabCompact, activeTab == TAB_COMPACT);
        setPillState(tabOneLine, activeTab == TAB_ONELINE);

        previewStandardCard.setVisibility(activeTab == TAB_STANDARD ? View.VISIBLE : View.GONE);
        previewCompactCard.setVisibility(activeTab == TAB_COMPACT ? View.VISIBLE : View.GONE);
        previewOneLineCard.setVisibility(activeTab == TAB_ONELINE ? View.VISIBLE : View.GONE);

        boolean showHouseControls = activeTab != TAB_ONELINE && showArt && WidgetPrefs.isHouseStyle(style);
        btnPreviewCycle.setVisibility(showHouseControls ? View.VISIBLE : View.GONE);
        dayPartScroll.setVisibility(showHouseControls ? View.VISIBLE : View.GONE);
        if (!showHouseControls) previewCycleBadge.setVisibility(View.GONE);
        else updateCycleOverlay();

        GradientDrawable stageBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                isDark ? new int[]{Color.parseColor("#2B3142"), Color.parseColor("#181B24")}
                       : new int[]{Color.parseColor("#D8D4CB"), Color.parseColor("#BFC5CE")}
        );
        stageBg.setCornerRadius(dp(20));
        previewStage.setBackground(stageBg);

        previewStdBg.setImageBitmap(WidgetPrefs.renderCardBackground(720, 360, 62f, isDark, opacity));
        previewCmpBg.setImageBitmap(WidgetPrefs.renderCardBackground(480, 480, 62f, isDark, opacity));
        previewOlBg.setImageBitmap(WidgetPrefs.renderCardBackground(720, 152, 52f, isDark, opacity));

        updateArtworkAndPreviewClock();
    }

    private Bitmap buildArtworkBitmap(long nowMs, boolean isDark, float hourParam) {
        int style = WidgetPrefs.getArtworkStyle(this);
        boolean removeBg = WidgetPrefs.isRemoveSkyBg(this);
        int edgeBlur = WidgetPrefs.getEdgeBlur(this);
        int ox = WidgetPrefs.getImgOffsetX(this);
        int oy = WidgetPrefs.getImgOffsetY(this);
        int sc = WidgetPrefs.getImgScale(this);

        if (style == ArtStyle.ACTUAL_MOON) {
            return ArtworkSceneRenderer.renderRealMoon(this, nowMs, 400, isDark);
        } else if (style == ArtStyle.OIL_PAINT_HOME) {
            return ArtworkSceneRenderer.renderIllustratedHouseScene(
                    this, nowMs, 400, isDark, true, removeBg, edgeBlur, hourParam, animPhase, ox, oy, sc);
        } else if (style == ArtStyle.ANIME_HOME) {
            return ArtworkSceneRenderer.renderIllustratedHouseScene(
                    this, nowMs, 400, isDark, false, removeBg, edgeBlur, hourParam, animPhase, ox, oy, sc);
        } else if (style == ArtStyle.MINIMAL_HOME) {
            return HouseSkyRenderer.renderHouseScene(nowMs, 400, isDark, hourParam, animPhase);
        } else if (style == ArtStyle.MINIMAL_MOON) {
            return MoonPhaseRenderer.renderMoonBitmap(nowMs, 400, isDark);
        }
        return ArtStyleRenderer.renderSquare(this, style, nowMs, 400, isDark, removeBg, hourParam, animPhase, ox, oy, sc);
    }

    private Bitmap buildFullBleedBitmap(long nowMs, int w, int h, float r, boolean isDark, int artSide, float hourParam) {
        int style = WidgetPrefs.getArtworkStyle(this);
        int edgeBlur = WidgetPrefs.getEdgeBlur(this);
        int ox = WidgetPrefs.getImgOffsetX(this);
        int oy = WidgetPrefs.getImgOffsetY(this);
        int sc = WidgetPrefs.getImgScale(this);
        if (style == ArtStyle.OIL_PAINT_HOME || style == ArtStyle.ANIME_HOME) {
            boolean isOil = (style == ArtStyle.OIL_PAINT_HOME);
            return ArtworkSceneRenderer.renderFullBleedScene(
                    this, nowMs, w, h, r, isDark, isOil, artSide, edgeBlur, hourParam, animPhase, ox, oy, sc);
        }
        return ArtStyleRenderer.renderFullBleed(
                this, style, nowMs, w, h, r, isDark, artSide, edgeBlur, WidgetPrefs.isRemoveSkyBg(this),
                hourParam, animPhase, ox, oy, sc);
    }

    private int alignForArtSide(boolean showArt, int artSide) {
        if (!showArt || artSide == ArtStyleRenderer.SIDE_TOP || artSide == ArtStyleRenderer.SIDE_BOTTOM) {
            return ClockBitmapRenderer.ALIGN_CENTER;
        }
        return (artSide == ArtStyleRenderer.SIDE_RIGHT)
                ? ClockBitmapRenderer.ALIGN_LEFT
                : ClockBitmapRenderer.ALIGN_RIGHT;
    }

    private void updateArtworkAndPreviewClock() {
        long nowMs = System.currentTimeMillis();
        long displayMs = nowMs;
        float hourParam = (animatingCycle || selectedPartIndex >= 0) ? cycleHour : -1f;

        if (hourParam >= 0f) {
            Calendar c = Calendar.getInstance();
            int h = (int) Math.floor(hourParam);
            int m = (int) Math.floor((hourParam - h) * 60f);
            c.set(Calendar.HOUR_OF_DAY, h);
            c.set(Calendar.MINUTE, m);
            displayMs = c.getTimeInMillis();
        }

        boolean isDark = WidgetPrefs.isEffectiveDark(this);
        boolean showArt = WidgetPrefs.isArtworkEnabled(this);
        int style = WidgetPrefs.getArtworkStyle(this);
        boolean removeBg = WidgetPrefs.isRemoveSkyBg(this);
        int edgeBlur = WidgetPrefs.getEdgeBlur(this);
        int fontScale = WidgetPrefs.getFontScale(this);
        int primaryColor = WidgetPrefs.getEffectivePrimaryTextColor(this, isDark);
        int mutedColor = WidgetPrefs.getEffectiveMutedTextColor(this, isDark);
        int periodColor = WidgetPrefs.getEffectivePeriodTextColor(this, isDark);
        boolean isCityStyle = showArt && ArtStyle.isCitySkyStyle(style);
        boolean useFullBleed = showArt
                && ((WidgetPrefs.isIllustratedHouseStyle(style) && !removeBg && edgeBlur > 0)
                        || style == ArtStyle.MUMBAI_3D_BLOCK);

        if (activeTab == TAB_ONELINE) {
            previewOlClockImg.setImageBitmap(ClockBitmapRenderer.renderOneLineClock(
                    this, displayMs, isDark, fontScale, primaryColor, mutedColor, periodColor));
        } else if (activeTab == TAB_COMPACT) {
            if (isCityStyle) {
                int cityId = WidgetPrefs.getCityId(this);
                boolean fahrenheit = WidgetPrefs.isTempFahrenheit(this);
                String weatherOv = WidgetPrefs.getWeatherOverride(this);
                CityPreset city = CityPreset.get(cityId);
                WeatherService.Data wData = WeatherService.getCachedOrFallback(this, city);
                previewCmpBg.setVisibility(View.GONE);
                previewCmpContent.setVisibility(View.GONE);
                previewCmpFullBleed.setVisibility(View.VISIBLE);
                previewCmpFullBleed.setScaleType(ImageView.ScaleType.FIT_CENTER);
                previewCmpFullBleed.setImageBitmap(CitySkyRenderer.render(
                        this, 720, 360, displayMs, cityId, style - ArtStyle.CITY_STYLE_BASE,
                        wData, weatherOv, fahrenheit, hourParam, animPhase
                ));
                return;
            }
            previewCmpBg.setVisibility(View.VISIBLE);
            previewCmpContent.setVisibility(View.VISIBLE);
            previewCmpFullBleed.setScaleType(ImageView.ScaleType.FIT_XY);
            int artSide = WidgetPrefs.resolveArtSide(this, true);
            applyPreviewContentLayout(previewCmpContent, previewCmpArt, previewCmpClock, artSide, showArt, true);
            int align = alignForArtSide(showArt, artSide);
            previewCmpClock.setImageBitmap(ClockBitmapRenderer.renderStackedClock(
                    this, displayMs, isDark, align, fontScale, primaryColor, mutedColor, periodColor));
            if (!showArt) {
                previewCmpFullBleed.setVisibility(View.GONE);
                previewCmpArt.setVisibility(View.GONE);
            } else if (useFullBleed) {
                previewCmpFullBleed.setVisibility(View.VISIBLE);
                previewCmpFullBleed.setImageBitmap(buildFullBleedBitmap(nowMs, 480, 480, 62f, isDark, artSide, hourParam));
                previewCmpArt.setVisibility(View.INVISIBLE);
            } else {
                previewCmpFullBleed.setVisibility(View.GONE);
                previewCmpArt.setVisibility(View.VISIBLE);
                previewCmpArt.setImageBitmap(buildArtworkBitmap(nowMs, isDark, hourParam));
            }
        } else {
            if (isCityStyle) {
                int cityId = WidgetPrefs.getCityId(this);
                boolean fahrenheit = WidgetPrefs.isTempFahrenheit(this);
                String weatherOv = WidgetPrefs.getWeatherOverride(this);
                CityPreset city = CityPreset.get(cityId);
                WeatherService.Data wData = WeatherService.getCachedOrFallback(this, city);
                previewStdBg.setVisibility(View.GONE);
                previewStdContent.setVisibility(View.GONE);
                previewStdFullBleed.setVisibility(View.VISIBLE);
                previewStdFullBleed.setImageBitmap(CitySkyRenderer.render(
                        this, 720, 360, displayMs, cityId, style - ArtStyle.CITY_STYLE_BASE,
                        wData, weatherOv, fahrenheit, hourParam, animPhase
                ));
                return;
            }
            previewStdBg.setVisibility(View.VISIBLE);
            previewStdContent.setVisibility(View.VISIBLE);
            int artSide = WidgetPrefs.resolveArtSide(this, false);
            applyPreviewContentLayout(previewStdContent, previewMoon, previewClockImg, artSide, showArt, false);
            int align = alignForArtSide(showArt, artSide);
            previewClockImg.setImageBitmap(ClockBitmapRenderer.renderStackedClock(
                    this, displayMs, isDark, align, fontScale, primaryColor, mutedColor, periodColor));
            if (!showArt) {
                previewStdFullBleed.setVisibility(View.GONE);
                previewMoon.setVisibility(View.GONE);
            } else if (useFullBleed) {
                previewStdFullBleed.setVisibility(View.VISIBLE);
                previewStdFullBleed.setImageBitmap(buildFullBleedBitmap(nowMs, 720, 360, 62f, isDark, artSide, hourParam));
                previewMoon.setVisibility(View.INVISIBLE);
            } else {
                previewStdFullBleed.setVisibility(View.GONE);
                previewMoon.setVisibility(View.VISIBLE);
                previewMoon.setImageBitmap(buildArtworkBitmap(nowMs, isDark, hourParam));
            }
        }
    }

    private void requestPin(Class<?> providerClass) {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        ComponentName provider = new ComponentName(this, providerClass);
        if (manager.isRequestPinAppWidgetSupported()) {
            manager.requestPinAppWidget(provider, null, null);
        } else {
            Toast.makeText(this, R.string.pin_not_supported, Toast.LENGTH_LONG).show();
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
