#!/usr/bin/env bash
# Builds the PC version: engine + game (src) + desktop window (pc/src) + LWJGL -> dist/trastazo2-pc.zip. Needs a JDK.
set -euo pipefail
cd "$(dirname "$0")/.."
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
rm -f dist/trastazo2-pc.zip; ( cd "$OUT/pkg" && zip -q -r ../../../dist/trastazo2-pc.zip Trastazo2 )
ls -la dist/trastazo2-pc.zip
