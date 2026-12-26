#!/bin/bash
# Living World build: manual javac/aapt2/d8 (same pattern as Aegis/Velox)
set -eo pipefail
cd "$(dirname "$0")"
export JAVA_HOME=$HOME/workspace/toolchain/jdk
export PATH=$JAVA_HOME/bin:$PATH
SDK=$HOME/workspace/toolchain/android-sdk
BT=$SDK/build-tools/35.0.0
AJAR=$SDK/platforms/android-34/android.jar
VER=1.0.0; CODE=1
OUT=../LivingWorld-v$VER.apk
MAIN_VER=$(sed -n 's/.*public static final String VERSION = "\([0-9.]*\)".*/\1/p' \
  src/com/shahriar/livingworld/MainActivity.java | head -1)
[ "$MAIN_VER" = "$VER" ] || { echo "VERSION MISMATCH $MAIN_VER != $VER"; exit 1; }
grep -q "android:versionName=\"$VER\"" AndroidManifest.xml || { echo "MANIFEST VERSION MISMATCH"; exit 1; }
KEYDIR=$HOME/.livingworld-keys; KEYSTORE=$KEYDIR/livingworld.keystore; KEYPASS_FILE=$KEYDIR/.keystore-pass
mkdir -p "$KEYDIR"; chmod 700 "$KEYDIR"
if [ ! -f "$KEYSTORE" ]; then
  PASS=$(head -c 32 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 24)
  printf '%s' "$PASS" > "$KEYPASS_FILE"; chmod 600 "$KEYPASS_FILE"
  keytool -genkeypair -keystore "$KEYSTORE" -alias shahriar -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass "$PASS" -keypass "$PASS" \
    -dname "CN=Shahriar Hasan, O=Living World" >/dev/null 2>&1
  chmod 600 "$KEYSTORE"; echo "created new signing key (new app identity)"
fi
PASS=$(cat "$KEYPASS_FILE")
rm -rf build; mkdir -p build/res build/classes build/dex
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/unsigned.apk -I "$AJAR" --manifest AndroidManifest.xml \
  -A assets build/res.zip --min-sdk-version 26 --target-sdk-version 34
find src -name '*.java' > build/sources.txt
javac -encoding UTF-8 -source 17 -target 17 -cp "$AJAR" -d build/classes @build/sources.txt
$BT/d8 --lib "$AJAR" --min-api 26 --output build/dex $(find build/classes -name '*.class')
cd build && zip -q unsigned.apk dex/classes.dex && cd ..
$BT/zipalign -f 4 build/unsigned.apk build/aligned.apk
$BT/apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$PASS" --key-pass "pass:$PASS" \
  --out "$OUT" build/aligned.apk
$BT/apksigner verify --print-certs "$OUT" | head -3
ls -lh "$OUT"
rm -rf build
