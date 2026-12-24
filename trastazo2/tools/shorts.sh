#!/usr/bin/env bash
# The vertical videos, from nothing: tools/shorts.sh folder -> publicar/shorts/Trastazo2-Short*-v<version>.mp4  (about 45 minutes without a graphics card; shots already in folder/f are kept)
# It needs a released film with bad reviews in build/trailer/mala: test/Rodaje.java makes it
#   tools/shorts.txt   the shots          tools/shorts.py   cuts, titles, end card and sound
set -euo pipefail
cd "$(dirname "$0")/.."; D=$1; V=$(sed -n 's/.*versionName="\([^"]*\)".*/\1/p' android/AndroidManifest.xml); mkdir -p "$D/audio" publicar/shorts
bash test/run.sh; W=1080 H=1920 LISTA=tools/shorts.txt bash tools/trailer_rueda.sh "$D/f" $(grep -v '^#' tools/shorts.txt | cut -d' ' -f1)
export NOBUILD=1; bash test/run.sh Banda "$D/audio"; bash test/run.sh Banda "$D/audio" oeste neon castillo luna
if [ ! -s "$D/ficha.png" ]; then    # the reviews in 4K, once the marks have finished counting
  echo 'k1 esc=ficha:luna casa=build/trailer/mala dur=3' > "$D/ficha.txt"; bash test/run.sh Trailer rueda "$D/ficha.txt" k1 3840 2160 5 "$D"
  ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s 3840x2160 -i "$D/k1.rgb" -vf "select=eq(n\,14)" -frames:v 1 "$D/ficha.png"; rm "$D/k1.rgb"
fi
export D V; python3 tools/shorts.py "$D" nombres | xargs -P 3 -I{} bash -c 'python3 tools/shorts.py "$D" {} "publicar/shorts/Trastazo2-{}-v$V.mp4"'
