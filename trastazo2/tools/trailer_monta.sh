#!/usr/bin/env bash
# Edits what is already filmed: tools/trailer_monta.sh folder -> publicar/trastazo2-trailer.mp4
set -euo pipefail
cd "$(dirname "$0")/.."; export D=$1; python3 tools/montaje.py "$D" sonido
trozo() { python3 tools/montaje.py "$D" $1 $2 | ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s 1920x1080 -r 60 -i - -vf scale=out_color_matrix=bt709,format=yuv420p -c:v libx264 -preset ultrafast -crf 6 -colorspace bt709 -color_primaries bt709 -color_trc bt709 "$D/trozo_$1.mkv"; }
export -f trozo; T="0 12 24 36 48 58"; printf '%s\n' "0 12" "12 24" "24 36" "36 48" "48 58" "58 68" | xargs -P 4 -I{} bash -c 'trozo {}'
for t in $T; do echo "file '$D/trozo_$t.mkv'"; done > "$D/lista.txt"
ffmpeg -v error -y -f concat -safe 0 -i "$D/lista.txt" -i "$D/mezcla.wav" -map 0:v -map 1:a -c:v libx264 -preset ${PRE:-medium} -crf ${CRF:-20} -maxrate 14M -bufsize 28M -profile:v high -pix_fmt yuv420p -colorspace bt709 -color_primaries bt709 -color_trc bt709 -c:a aac -b:a 320k -aac_pns 0 -aac_tns 0 -aac_is 0 -shortest -movflags +faststart publicar/trastazo2-trailer.mp4
ls -la publicar/trastazo2-trailer.mp4
