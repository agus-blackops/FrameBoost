#!/usr/bin/env bash
# Builds the PC version: engine + game (src) + desktop window (pc/src) + LWJGL -> dist/Trastazo2-v<version>-Linux-Mac.zip. Needs a JDK.
set -euo pipefail
cd "$(dirname "$0")/.."
V=$(sed -n 's/.*versionName="\([^"]*\)".*/\1/p' android/AndroidManifest.xml)      # the version goes in the names of the files
[ -s tools/lib/lwjgl-opengl-3.3.4.jar ] || bash tools/fetch-libs.sh
bash tools/gen-gl.sh
OUT=build/pc; rm -rf "$OUT"; mkdir -p "$OUT/classes" "$OUT/pkg/Trastazo2/lib" dist
LIBS=$(ls tools/lib/lwjgl-3*.jar tools/lib/lwjgl-glfw-3*.jar tools/lib/lwjgl-opengl-3*.jar)
javac -nowarn --release 8 -encoding UTF-8 -cp "$(echo "$LIBS" | tr '\n' ':')" -d "$OUT/classes" $(find src pc/src -name '*.java') build/gen/GLPc.java 2>&1 | grep -v "^warning: \[options\]\|^Note:\|^[0-9]* warning" || true
test -f "$OUT/classes/PcMain.class"
cp pc/res/icono.png "$OUT/classes/"; cp -r assets "$OUT/classes/assets"
cp $LIBS "$OUT/pkg/Trastazo2/lib/"
{ echo "Main-Class: PcMain"; echo "Enable-Native-Access: ALL-UNNAMED"; echo -n "Class-Path:"; for l in $LIBS; do printf ' \n  lib/%s' "$(basename "$l")"; done; echo; } > "$OUT/manifest.txt"
jar cfm "$OUT/pkg/Trastazo2/Trastazo2.jar" "$OUT/manifest.txt" -C "$OUT/classes" .
cp pc/launch/* pc/res/trastazo2.ico tools/fonts/*-OFL.txt "$OUT/pkg/Trastazo2/"; chmod +x "$OUT/pkg/Trastazo2/trastazo2.sh"
rm -f dist/Trastazo2-v*-Linux-Mac.zip; ( cd "$OUT/pkg" && zip -q -r ../../../dist/Trastazo2-v$V-Linux-Mac.zip Trastazo2 )
ls -la dist/Trastazo2-v$V-Linux-Mac.zip
