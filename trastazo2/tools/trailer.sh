#!/usr/bin/env bash
# Cuts the scenes filmed by `test/run.sh Video scene from to folder/scene` into the store video and GIF: tools/trailer.sh folder
set -euo pipefail
cd "$(dirname "$0")/.."; D=$1; S=publicar
IN=(); F=""; C=""; n=0
for c in "oe1 0.1 4.3" "ne1 0.6 4.7" "ca3 0.7 3.9" "lu1 0.7 4.4" "oe3 0.2 3.6" "pi1 0.0 2.3"; do set -- $c
  IN+=(-f rawvideo -pix_fmt rgb24 -s 1280x720 -r 30 -i "$D/$1.rgb" -f s16le -ar 44100 -ac 2 -i "$D/$1.pcm")
  F+="[$((n * 2)):v]trim=$2:$3,setpts=PTS-STARTPTS[v$n];[$((n * 2 + 1)):a]atrim=$2:$3,asetpts=PTS-STARTPTS,afade=t=in:d=0.05,areverse,afade=t=in:d=0.12,areverse[a$n];"; C+="[v$n][a$n]"; n=$((n + 1)); done
IN+=(-loop 1 -r 30 -t 3.2 -i "$S/gamejolt-miniatura-1920x1080.jpg" -f lavfi -t 3.2 -i anullsrc=r=44100:cl=stereo)
F+="[$((n * 2)):v]scale=1280:720,format=rgb24,setsar=1,fade=t=in:d=0.25,fade=t=out:st=2.8:d=0.4[v$n];[$((n * 2 + 1)):a]anull[a$n];"; C+="[v$n][a$n]"; n=$((n + 1))
ffmpeg -v error -y "${IN[@]}" -filter_complex "$F${C}concat=n=$n:v=1:a=1[v][a]" -map "[v]" -map "[a]" -c:v libx264 -preset medium -crf 24 -pix_fmt yuv420p -c:a aac -b:a 160k -movflags +faststart "$S/trastazo2-trailer.mp4"
ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s 1280x720 -r 30 -i "$D/oe1.rgb" -f rawvideo -pix_fmt rgb24 -s 1280x720 -r 30 -i "$D/ca3.rgb" -filter_complex "[0:v]trim=0.6:2.6,setpts=PTS-STARTPTS[a];[1:v]trim=1.2:3.0,setpts=PTS-STARTPTS[b];[a][b]concat=n=2,fps=12,scale=400:-1:flags=lanczos,split[x][y];[x]palettegen=max_colors=96:stats_mode=diff[p];[y][p]paletteuse=dither=bayer:bayer_scale=4" "$S/trastazo2.gif"
ls -la "$S"
