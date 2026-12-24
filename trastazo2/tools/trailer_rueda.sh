#!/usr/bin/env bash
# Films shots of tools/trailer.txt (or LISTA=tools/shorts.txt W=1080 H=1920) for real: tools/trailer_rueda.sh folder shot... -> folder/shot.mp4 (nearly lossless) and folder/shot.txt (its sounds)
set -euo pipefail
cd "$(dirname "$0")/.."; export D=$1 NOBUILD=1 W=${W:-1920} H=${H:-1080} FPS=${FPS:-60} LISTA=${LISTA:-tools/trailer.txt}; shift; mkdir -p "$D"
uno() { [ -s "$D/$1.mp4" ] && return 0; bash test/run.sh Trailer rueda "$LISTA" "$1" "$W" "$H" "$FPS" "$D" 2>&1 | tail -1; ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s "${W}x$H" -r "$FPS" -i "$D/$1.rgb" -c:v libx264 -preset veryfast -crf 9 -pix_fmt yuv420p -vf scale=out_color_matrix=bt709 -colorspace bt709 -color_primaries bt709 -color_trc bt709 "$D/$1.p.mp4"; mv "$D/$1.p.mp4" "$D/$1.mp4"; rm "$D/$1.rgb"; }
export -f uno; printf '%s\n' "$@" | xargs -P 4 -I{} bash -c 'uno {}'
