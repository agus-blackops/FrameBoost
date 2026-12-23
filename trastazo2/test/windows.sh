#!/usr/bin/env bash
# Opens the Windows version (its .exe and its own Java) under Wine and plays with a real mouse and keyboard: test/windows.sh folder [estudio: the wardrobe and a film, needs build/rodaje_oeste]
set -e; E=${2:-}; N=96; [ -n "$E" ] && N=$((N+3))
cd "$(dirname "$0")/.."; S=$(realpath -m "$1"); T=$(mktemp -d); D="$T/Con espacios y ñ"; mkdir -p "$D" "$S/casa"; unzip -q dist/Trastazo2-v*-Windows-64bits.zip -d "$D"
Xvfb :$N -screen 0 1366x800x24 >/dev/null 2>&1 & X=$!; sleep 1
w() { env -i HOME="$S/casa" PATH=/usr/bin:/bin LANG=C.UTF-8 DISPLAY=:$N WINEPREFIX="$S/prefijo" WINEARCH=win64 WINEDEBUG=-all WINEDLLOVERRIDES="mscoree,mshtml=" "$@"; }
mkdir -p "$S/prefijo"; w /usr/lib/wine/wine64 wineboot -u >/dev/null 2>&1; w wineserver -w
[ -n "$E" ] && { C="$S/prefijo/drive_c/users/$(ls "$S/prefijo/drive_c/users" | grep -v Public | head -1)/AppData/Roaming/Trastazo2"; mkdir -p "$C"; cp -r build/rodaje_oeste/{partida.txt,tomas} "$C/"; }
( cd "$T"; w /usr/lib/wine/wine64 "$D/Trastazo2/Trastazo2.exe" ) > "$S/ventana.log" 2>&1 & J=$!
DISPLAY=:$N java -cp build/t Ventana "$S" $E 2>&1 | grep -v "Picked up" || true
kill -0 $J 2>/dev/null && echo "la ventana sigue viva" || echo "LA VENTANA SE HA CERRADO"; w /usr/lib/wine/wine64 tasklist 2>/dev/null | grep -i "java\|trastazo" || true
w wineserver -k || true; wait $J 2>/dev/null || true; kill $X; head -20 "$S/ventana.log"; find "$S/prefijo/drive_c/users" -ipath "*trastazo2*" -type f; rm -rf "$T"
