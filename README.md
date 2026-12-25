# Moon & Time Android Widgets (v2.0)

Minimal native Android Home Screen widgets in **EB Garamond** with old-style numerals for time (`minSdk 26` / Android 8.0+, `targetSdk 35`, zero external dependencies).

## Included Widgets
1. **Moon & Time (`4×2`, 2:1 ratio):** Current northern-hemisphere moon phase **or** a minimal **Home & Sky** scene where the sun (6 AM – 6 PM) and current-phase moon (6 PM – 6 AM) arc over the roof based on local time, paired with date and 12-hour clock. Left artwork can also be toggled off.
2. **Moon & Time (One-Line) (`4×1`):** Single-line time + AM/PM + date only (no moon, no house).

## Features
- **Tap to open Alarm app** (`AlarmClock.ACTION_SHOW_ALARMS` with clock-app fallback)
- **Background transparency slider** (`0%` – `100%`) inside widget settings
- **Theme selector:** `Device` (auto Dark/Light via `values`/`values-night`), `Dark` (`#16181f`), `Light` (`#f6f2e9`)
- **Show Moon / Scene switch** + **Artwork Style** toggle (`Moon` vs `Home & Sky`)
- **Live 24-hour sky animation preview** inside the app when `Home & Sky` is selected

## Install
```bash
adb install -r dist/moon-time-widget.apk
```
Or copy `dist/moon-time-widget.apk` to your Android device and install it. Open **Moon & Time** to adjust settings and pin either widget (or long-press the widget → settings pencil icon on Android 9+ launchers).

## Rebuild
```bash
./build-apk.sh
```
