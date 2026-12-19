#!/usr/bin/env bash
set -euo pipefail
PROJ="$(cd "$(dirname "$0")" && pwd)"
TOOLS="$HOME/workspace/tools"
export JAVA_HOME="$TOOLS/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$TOOLS/android-sdk/build-tools/35"
AJAR="$TOOLS/android-sdk/platforms/android-34/android.jar"
OUT="$HOME/workspace/apk-renovasi/hasil"
WORK="$PROJ/build"
rm -rf "$WORK"; mkdir -p "$WORK/classes" "$WORK/dex" "$OUT"

"$BT/aapt2" compile --dir "$PROJ/res" -o "$WORK/res.zip"
"$BT/aapt2" link -o "$WORK/base.apk" -I "$AJAR" \
  --manifest "$PROJ/AndroidManifest.xml" -A "$PROJ/assets" \
  --min-sdk-version 26 --target-sdk-version 34 "$WORK/res.zip"

javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJAR" -cp "$AJAR" -d "$WORK/classes" \
  "$PROJ/src/com/ayunda/kurirpintar/MainActivity.java"
"$BT/d8" --min-api 26 --lib "$AJAR" --output "$WORK/dex" \
  $(find "$WORK/classes" -name '*.class')

cp "$WORK/base.apk" "$WORK/unsigned.apk"
python3 - "$WORK/unsigned.apk" "$WORK/dex/classes.dex" <<'PY'
import sys, zipfile
apk, dex = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, "a", zipfile.ZIP_DEFLATED) as z:
    z.write(dex, "classes.dex")
PY

"$BT/zipalign" -p -f 4 "$WORK/unsigned.apk" "$WORK/aligned.apk"

KS="$PROJ/kurirpintar.keystore"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -alias kurirpintar \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass kurirpintar -keypass kurirpintar \
    -dname "CN=KurirPintar, O=Ayunda, C=ID"
fi

"$BT/apksigner" sign --ks "$KS" --ks-pass pass:kurirpintar \
  --key-pass pass:kurirpintar --ks-key-alias kurirpintar \
  --out "$OUT/KurirPintar.apk" "$WORK/aligned.apk"

echo "=== VERIFY ==="
"$BT/apksigner" verify --verbose --print-certs "$OUT/KurirPintar.apk"
echo "=== BADGING ==="
"$BT/aapt2" dump badging "$OUT/KurirPintar.apk"
ls -lh "$OUT/KurirPintar.apk"
sha256sum "$OUT/KurirPintar.apk"
