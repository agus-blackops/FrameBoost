#!/usr/bin/env bash
# Builds the APK without the Android SDK: aapt + javac + dx + zipalign + apksigner
# (Ubuntu packages: aapt zipalign apksigner dalvik-exchange libandroid-23-java) -> dist/trastazo2.apk
set -euo pipefail
export PATH="$PATH:/usr/lib/android-sdk/build-tools/debian"
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar; OUT=build/apk; KEY=../trastazo/tools/debug.keystore
rm -rf "$OUT"; mkdir -p "$OUT/classes" "$OUT/gen" dist
aapt package -f -m -J "$OUT/gen" -M android/AndroidManifest.xml -S android/res -A assets -I "$JAR" -F "$OUT/res.apk"
javac -nowarn -source 8 -target 8 -encoding UTF-8 -bootclasspath "$JAR" -d "$OUT/classes" $(find src android/src "$OUT/gen" -name '*.java') 2>&1 | grep -v "^warning: \[options\]\|^Note:\|^[0-9]* warning\|^Picked up" || true
test -f "$OUT/classes/com/frameboost/trastazo2/MainActivity.class"
dx --dex --min-sdk-version=26 --output="$OUT/classes.dex" "$OUT/classes"
cp "$OUT/res.apk" "$OUT/unaligned.apk"; ( cd "$OUT" && zip -q -j unaligned.apk classes.dex )
zipalign -f -p 4 "$OUT/unaligned.apk" "$OUT/aligned.apk"
apksigner sign --ks "$KEY" --ks-pass pass:android --key-pass pass:android --min-sdk-version 33 --v2-signing-enabled true --v3-signing-enabled true --out dist/trastazo2.apk "$OUT/aligned.apk"
apksigner verify --min-sdk-version 33 --verbose dist/trastazo2.apk | head -5; aapt dump badging dist/trastazo2.apk | grep "^package\|sdkVersion\|targetSdk\|launchable\|label:\|gl-es"; ls -la dist/trastazo2.apk
