#!/usr/bin/env bash
set -euo pipefail

SDK="${ANDROID_HOME:-/opt/android-sdk}"
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
PROJ="$(cd "$(dirname "$0")" && pwd)"
OUT="$PROJ/build_cli"

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" "$PROJ/dist"

"$BT/aapt2" compile --dir "$PROJ/app/src/main/res" -o "$OUT/compiled_res.zip"
"$BT/aapt2" link \
  -o "$OUT/unsigned.apk" \
  -I "$PLATFORM" \
  --manifest "$PROJ/app/src/main/AndroidManifest.xml" \
  --java "$OUT/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 35 \
  --version-code 24 \
  --version-name 12.8 \
  --auto-add-overlay \
  -A "$PROJ/app/src/main/assets" \
  "$OUT/compiled_res.zip"

javac --release 17 \
  -classpath "$PLATFORM" \
  -d "$OUT/classes" \
  "$OUT/gen/com/moontime/widget/R.java" \
  $(find "$PROJ/app/src/main/java" -name "*.java" | sort)

"$BT/d8" --lib "$PLATFORM" --min-api 26 --output "$OUT/dex" $(find "$OUT/classes" -name "*.class")

cp "$OUT/unsigned.apk" "$OUT/with_dex.apk"
python3 -c "
import zipfile
with zipfile.ZipFile('$OUT/with_dex.apk', 'a', zipfile.ZIP_DEFLATED) as zf:
    zf.write('$OUT/dex/classes.dex', 'classes.dex')
"

"$BT/zipalign" -f -p 4 "$OUT/with_dex.apk" "$OUT/aligned.apk"

KEYSTORE="$PROJ/debug.keystore"
if [[ ! -f "$KEYSTORE" ]]; then
  keytool -genkeypair \
    -keystore "$KEYSTORE" \
    -storepass android -keypass android \
    -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=MoonTimeWidget,O=Local,C=US" >/dev/null 2>&1
fi

"$BT/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --ks-key-alias androiddebugkey \
  --out "$PROJ/dist/moon-time-widget.apk" \
  "$OUT/aligned.apk"

"$BT/apksigner" verify "$PROJ/dist/moon-time-widget.apk"
rm -rf "$OUT"
echo "Built: $PROJ/dist/moon-time-widget.apk"
