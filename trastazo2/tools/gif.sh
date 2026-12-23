#!/usr/bin/env bash
# The store GIF, from the scenes filmed by `test/run.sh Video scene from to folder/scene`: tools/gif.sh folder
set -euo pipefail
cd "$(dirname "$0")/.."; D=$1; S=publicar
ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s 1280x720 -r 30 -i "$D/oe1.rgb" -f rawvideo -pix_fmt rgb24 -s 1280x720 -r 30 -i "$D/ca3.rgb" -filter_complex "[0:v]trim=0.6:2.6,setpts=PTS-STARTPTS[a];[1:v]trim=1.2:3.0,setpts=PTS-STARTPTS[b];[a][b]concat=n=2,fps=12,scale=400:-1:flags=lanczos,split[x][y];[x]palettegen=max_colors=96:stats_mode=diff[p];[y][p]paletteuse=dither=bayer:bayer_scale=4" "$S/trastazo2.gif"
