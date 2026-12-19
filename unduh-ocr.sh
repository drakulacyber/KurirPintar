#!/usr/bin/env bash
# Unduh mesin OCR native offline (Tesseract4Android 4.9.0, Apache-2.0,
# dari JitPack) + data bahasa Indonesia sebelum build APK.
# File besar ini tidak disimpan di repo; versi web memakai Tesseract.js CDN.
set -euo pipefail
DIR="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$DIR/assets/ocr" "$DIR/libs/jni"
TMP="$(mktemp -d)"
curl -fL -o "$TMP/tesseract4android.aar" \
  https://jitpack.io/cz/adaptech/tesseract4android/tesseract4android/4.9.0/tesseract4android-4.9.0.aar
python3 - "$TMP/tesseract4android.aar" "$DIR" <<'PY'
import sys, zipfile, os, shutil
aar, root = sys.argv[1], sys.argv[2]
z = zipfile.ZipFile(aar)
with z.open("classes.jar") as src, open(os.path.join(root, "libs/tesseract4android.jar"), "wb") as out:
    shutil.copyfileobj(src, out)
for nama in z.namelist():
    for abi in ("arm64-v8a", "armeabi-v7a"):
        if nama.startswith("jni/" + abi + "/") and nama.endswith(".so"):
            tujuan = os.path.join(root, "libs/jni", abi, os.path.basename(nama))
            os.makedirs(os.path.dirname(tujuan), exist_ok=True)
            with z.open(nama) as src, open(tujuan, "wb") as out:
                shutil.copyfileobj(src, out)
print("OCR native siap")
PY
curl -fL -o "$DIR/assets/ocr/ind.traineddata.gz" \
  https://tessdata.projectnaptha.com/4.0.0_fast/ind.traineddata.gz
rm -rf "$TMP"
ls -lh "$DIR/libs/tesseract4android.jar" "$DIR/assets/ocr/ind.traineddata.gz"
