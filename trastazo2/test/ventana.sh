#!/usr/bin/env bash
# Opens the packaged PC version in a virtual screen and plays with a real mouse and keyboard: test/ventana.sh folder
set -e
cd "$(dirname "$0")/.."; S=$(realpath "$1"); T=$(mktemp -d); unzip -q dist/trastazo2-pc.zip -d "$T"; mkdir -p "$T/casa" "$S"
Xvfb :97 -screen 0 1366x800x24 >/dev/null 2>&1 & X=$!; sleep 1; export DISPLAY=:97
( cd "$T/Trastazo2"; exec java -Duser.home="$T/casa" -Xmx1024m -jar Trastazo2.jar ) > "$S/ventana.log" 2>&1 & J=$!
java -cp build/t Ventana "$S" 2>&1 | grep -v "Picked up" || true
kill -0 $J && echo "la ventana sigue viva" || echo "LA VENTANA SE HA CERRADO"; kill $J 2>/dev/null; wait $J 2>/dev/null || true; kill $X; grep -v "Picked up" "$S/ventana.log" || true; ls "$T/casa/.trastazo2"; rm -rf "$T"
