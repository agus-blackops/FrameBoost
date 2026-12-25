#!/usr/bin/env bash
# Opens the packaged PC version in a virtual screen and plays with a real mouse and keyboard: test/ventana.sh folder [estudio: the wardrobe and a film; valle: the plague in the open world; both need build/rodaje_oeste]
set -e; E=${2:-}; N=97; [ -n "$E" ] && N=$((N+3))
cd "$(dirname "$0")/.."; S=$(realpath "$1"); T=$(mktemp -d); unzip -q dist/Trastazo2-v*-Linux-Mac.zip -d "$T"; mkdir -p "$T/casa/.trastazo2" "$S"; [ -n "$E" ] && cp -r build/rodaje_oeste/{partida.txt,tomas} "$T/casa/.trastazo2/"
Xvfb :$N -screen 0 1366x800x24 >/dev/null 2>&1 & X=$!; sleep 1; export DISPLAY=:$N
( cd "$T/Trastazo2"; exec java -Duser.home="$T/casa" -Xmx1024m -jar Trastazo2.jar ) > "$S/ventana.log" 2>&1 & J=$!
java -cp build/t Ventana "$S" $E 2>&1 | grep -v "Picked up" || true
kill -0 $J && echo "la ventana sigue viva" || echo "LA VENTANA SE HA CERRADO"; kill $J 2>/dev/null; wait $J 2>/dev/null || true; kill $X; grep -v "Picked up" "$S/ventana.log" || true; find "$T/casa" -name "*.png" -not -name "peli_*" -size +1k; grep "nombre\|look" "$T/casa/.trastazo2/partida.txt" || true; ls "$T/casa/.trastazo2"; rm -rf "$T"
