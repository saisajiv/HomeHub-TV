#!/bin/bash
# Manual APK build (no Gradle): aapt2 + javac + d8 + zipalign + apksigner.
# Needs: JDK 17, Android build-tools 34 + platform android-34.
# Set JAVA_HOME and ANDROID_HOME, or place them in ~/workspace/tools (default below).
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-$HOME/workspace/tools/jdk-17.0.21.1+2}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/workspace/tools/android-sdk}"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJAR="$ANDROID_HOME/platforms/android-34/android.jar"
export PATH="$JAVA_HOME/bin:$PATH"

python3 make-icons.py
rm -rf build && mkdir -p build/compiled build/classes build/dex
"$BT/aapt2" compile --dir res -o build/compiled/res.zip
"$BT/aapt2" link -o build/unsigned.apk -I "$AJAR" --manifest AndroidManifest.xml \
  --min-sdk-version 23 --target-sdk-version 34 build/compiled/res.zip
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJAR" -d build/classes \
  src/com/saisajiv/homehubtv/MainActivity.java
"$BT/d8" --lib "$AJAR" --min-api 23 --output build/dex \
  $(find build/classes -name '*.class')
cd build && zip -q unsigned.apk -j dex/classes.dex && cd ..
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=HomeHubTV,C=SG"
fi
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android \
  --key-pass pass:android --out ../HomeHub-TV.apk build/aligned.apk
"$BT/apksigner" verify --verbose ../HomeHub-TV.apk
"$BT/aapt" dump badging ../HomeHub-TV.apk | head -8
ls -lh ../HomeHub-TV.apk
