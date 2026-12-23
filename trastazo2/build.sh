#!/usr/bin/env bash
# Builds the APK without the Android SDK: aapt + javac + dx + zipalign + apksigner
# (Ubuntu packages: aapt zipalign apksigner dalvik-exchange libandroid-23-java) -> dist/pruebas-v<version>-Android.apk (test copy)
set -euo pipefail
export PATH="$PATH:/usr/lib/android-sdk/build-tools/debian"
cd "$(dirname "$0")"
V=$(sed -n 's/.*versionName="\([^"]*\)".*/\1/p' android/AndroidManifest.xml)      # the version goes in the names of the files
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar; OUT=build/apk; KEY=../trastazo/tools/debug.keystore; PASS=pass:android; SALE=dist/pruebas-v$V-Android.apk
# "build.sh publicar" signs with the private key of privado/ (never in the repository) -> publicar/Trastazo2-v<version>-Android.apk
if [ "${1:-}" = publicar ]; then KEY=privado/trastazo2.keystore; PASS=file:privado/clave.txt; SALE=publicar/Trastazo2-v$V-Android.apk; mkdir -p publicar; test -s "$KEY"; fi
rm -rf "$OUT" "${SALE%%-v*}"-v*-Android.apk; mkdir -p "$OUT/classes" "$OUT/gen" dist
aapt package -f -m -J "$OUT/gen" -M android/AndroidManifest.xml -S android/res -A assets -I "$JAR" -F "$OUT/res.apk"
javac -nowarn -source 8 -target 8 -encoding UTF-8 -bootclasspath "$JAR" -d "$OUT/classes" $(find src android/src "$OUT/gen" -name '*.java') 2>&1 | grep -v "^warning: \[options\]\|^Note:\|^[0-9]* warning\|^Picked up" || true
test -f "$OUT/classes/com/frameboost/trastazo2/MainActivity.class"
dx --dex --min-sdk-version=26 --output="$OUT/classes.dex" "$OUT/classes"
cp "$OUT/res.apk" "$OUT/unaligned.apk"; ( cd "$OUT" && zip -q -j unaligned.apk classes.dex )
zipalign -f -p 4 "$OUT/unaligned.apk" "$OUT/aligned.apk"
apksigner sign --ks "$KEY" --ks-pass "$PASS" --min-sdk-version 33 --v2-signing-enabled true --v3-signing-enabled true --out "$SALE" "$OUT/aligned.apk"
apksigner verify --min-sdk-version 33 --verbose "$SALE" | head -5; aapt dump badging "$SALE" | grep "^package\|sdkVersion\|targetSdk\|launchable\|label:\|gl-es"; ls -la "$SALE"
