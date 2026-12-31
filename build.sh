#!/usr/bin/env bash
# Fast standalone ARM64 APK builder for About-Phone (aapt2 -> javac -> d8 -> zipalign -> apksigner)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_SDK_ROOT:-/opt/antigem/android-sdk}"
TOOLS="$SDK/build-tools/36.0.0"
ANDROID="$SDK/platforms/android-36/android.jar"
ANDROID_RES="$SDK/platforms/android-28/android.jar"
XPOSED_JAR="$ROOT/build/xposed-api-82.jar"
OUT="$ROOT/build/out"
KEYSTORE="$ROOT/keystore/aboutphone.keystore"

VERSION="$(sed -n "s/.*versionName[[:space:]]*'\\([^']*\\)'.*/\\1/p" "$ROOT/app/build.gradle" | head -n 1)"
VERSION_CODE="$(sed -n "s/.*versionCode[[:space:]]*\\([0-9][0-9]*\\).*/\\1/p" "$ROOT/app/build.gradle" | head -n 1)"
VERSION="${VERSION:-3.8.0}"
VERSION_CODE="${VERSION_CODE:-380}"

if [[ ! -f "$KEYSTORE" ]]; then
  echo "ERROR: Permanent release keystore not found at $KEYSTORE" >&2
  exit 1
fi

if [[ ! -f "$XPOSED_JAR" ]]; then
  mkdir -p "$ROOT/build"
  curl -fsSL -o "$XPOSED_JAR" "https://api.xposed.info/framework/api/82/api-82.jar"
fi

rm -rf "${OUT:?}"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" "$ROOT/release"

# Inject package/version attributes into manifest copy for aapt2 link
python3 - "$ROOT/app/src/main/AndroidManifest.xml" "$OUT/AndroidManifest.xml" "$VERSION_CODE" "$VERSION" <<'PY'
import sys, re
src, dst, vcode, vname = sys.argv[1:5]
xml = open(src, 'r', encoding='utf-8').read()
if 'package=' not in xml:
    xml = xml.replace('<manifest ', f'<manifest package="com.vivo.aboutphonevideo" android:versionCode="{vcode}" android:versionName="{vname}" ', 1)
open(dst, 'w', encoding='utf-8').write(xml)
PY

echo "[1/5] aapt2 compile & link (v$VERSION / $VERSION_CODE)"
/usr/bin/aapt2 compile --dir "$ROOT/app/src/main/res" -o "$OUT/res.zip"
/usr/bin/aapt2 link -o "$OUT/base.apk" \
  -I "$ANDROID_RES" \
  --manifest "$OUT/AndroidManifest.xml" \
  --min-sdk-version 28 \
  --target-sdk-version 35 \
  --java "$OUT/gen" \
  "$OUT/res.zip"

echo "[2/5] javac"
find "$ROOT/app/src/main/java" "$OUT/gen" -name '*.java' | sort > "$OUT/sources.txt"
javac -source 11 -target 11 -encoding UTF-8 \
  -Xlint:none \
  -classpath "$ANDROID:$XPOSED_JAR" \
  -d "$OUT/classes" @"$OUT/sources.txt"

echo "[3/5] d8"
find "$OUT/classes" -name '*.class' | sort > "$OUT/classes.txt"
"$TOOLS/d8" --release --min-api 28 \
  --lib "$ANDROID" \
  --classpath "$XPOSED_JAR" \
  --output "$OUT/dex" @"$OUT/classes.txt"

echo "[4/5] package (4-byte aligned resources.arsc)"
python3 - "$OUT/base.apk" "$OUT/dex/classes.dex" "$ROOT/app/src/main/assets" "$OUT/aligned.apk" <<'PY'
import os, sys, zipfile

base_apk, dex_path, assets_dir, out_apk = sys.argv[1:5]

def entries():
    with zipfile.ZipFile(base_apk, 'r') as zin:
        for item in zin.infolist():
            yield item.filename, zin.read(item.filename), item.filename == 'resources.arsc'
    with open(dex_path, 'rb') as f:
        yield 'classes.dex', f.read(), False
    if os.path.isdir(assets_dir):
        for root, dirs, files in os.walk(assets_dir):
            dirs.sort()
            for f in sorted(files):
                full = os.path.join(root, f)
                rel = 'assets/' + os.path.relpath(full, assets_dir).replace(os.sep, '/')
                with open(full, 'rb') as fp:
                    yield rel, fp.read(), False

with zipfile.ZipFile(out_apk, 'w') as zout:
    for name, data, stored in entries():
        info = zipfile.ZipInfo(name, (2008, 1, 1, 0, 0, 0))
        info.external_attr = 0o644 << 16
        if stored:
            info.compress_type = zipfile.ZIP_STORED
            start = zout.fp.tell() + 30 + len(name.encode('utf-8'))
            info.extra = b'\0' * (-start % 4)
        else:
            info.compress_type = zipfile.ZIP_DEFLATED
        zout.writestr(info, data, compresslevel=9)
PY

echo "[5/5] sign & verify"
APK="$ROOT/release/AboutPhone_v${VERSION}_OS5_OS6_OS7_huyzxr.apk"
"$TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias "${ABOUTPHONE_KEY_ALIAS:-aboutphone}" \
  --ks-pass "pass:${ABOUTPHONE_KS_PASS:-android}" \
  --key-pass "pass:${ABOUTPHONE_KEY_PASS:-android}" \
  --v4-signing-enabled false \
  --out "$APK" \
  "$OUT/aligned.apk"

"$TOOLS/apksigner" verify --print-certs --verbose "$APK" | grep -E "Verifies|Verified using|Signer #1 certificate (DN|SHA-256)"
ls -lh "$APK"
