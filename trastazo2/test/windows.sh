#!/usr/bin/env bash
# Opens the Windows version (its .exe and its own Java) under Wine and plays with a real mouse and keyboard: test/windows.sh folder
set -e
cd "$(dirname "$0")/.."; S=$(realpath -m "$1"); T=$(mktemp -d); D="$T/Con espacios y ñ"; mkdir -p "$D" "$S/casa"; unzip -q dist/trastazo2-windows.zip -d "$D"
Xvfb :96 -screen 0 1366x800x24 >/dev/null 2>&1 & X=$!; sleep 1
w() { env -i HOME="$S/casa" PATH=/usr/bin:/bin LANG=C.UTF-8 DISPLAY=:96 WINEPREFIX="$S/prefijo" WINEARCH=win64 WINEDEBUG=-all WINEDLLOVERRIDES="mscoree,mshtml=" "$@"; }
mkdir -p "$S/prefijo"; w /usr/lib/wine/wine64 wineboot -u >/dev/null 2>&1; w wineserver -w
( cd "$T"; w /usr/lib/wine/wine64 "$D/Trastazo2/Trastazo2.exe" ) > "$S/ventana.log" 2>&1 & J=$!
DISPLAY=:96 java -cp build/t Ventana "$S" 2>&1 | grep -v "Picked up" || true
kill -0 $J 2>/dev/null && echo "la ventana sigue viva" || echo "LA VENTANA SE HA CERRADO"; w /usr/lib/wine/wine64 tasklist 2>/dev/null | grep -i "java\|trastazo" || true
w wineserver -k || true; wait $J 2>/dev/null || true; kill $X; head -20 "$S/ventana.log"; find "$S/prefijo/drive_c/users" -ipath "*trastazo2*" -type f; rm -rf "$T"
