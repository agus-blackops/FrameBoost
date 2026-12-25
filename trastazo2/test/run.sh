#!/usr/bin/env bash
# Compiles engine + game + tests and runs one: test/run.sh Clase args...
set -e
cd "$(dirname "$0")/.."; BT=${BT:-build/t}        # BT: another folder of classes, to test a copy while the next one is being compiled
if [ -z "$NOBUILD" ]; then bash tools/gen-gl.sh; rm -rf "$BT"; mkdir -p "$BT"; javac -nowarn -d "$BT" -cp "$(ls tools/lib/*.jar | tr '\n' ':')" $(find src pc/src/PlataformaPc.java pc/src/SonidoPc.java android/src/com/frameboost/trastazo2/GLAndroid.java test build/gen -name '*.java' 2>/dev/null) 2>&1 | grep -v "Picked up\|^Note" || true; fi
[ -n "$1" ] && EGL_PLATFORM=surfaceless java ${JOPTS:-} -Djava.awt.headless=true -cp "$BT:$(ls tools/lib/*.jar | tr '\n' ':')" "$@" 2>&1 | grep --line-buffered -v "Picked up"
