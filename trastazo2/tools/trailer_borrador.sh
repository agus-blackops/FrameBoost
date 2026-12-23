#!/usr/bin/env bash
# Quick look at some shots: tools/trailer_borrador.sh folder shot... -> folder/h.png, one row of ten pictures per shot
set -euo pipefail
cd "$(dirname "$0")/.."; D=$1; shift; mkdir -p "$D"; export NOBUILD=1
printf '%s\n' "$@" | xargs -P 4 -I{} bash -c 'n=$(grep "^{} " tools/trailer.txt | grep -o " dur=[0-9.]*" | cut -d= -f2); timeout 110 bash test/run.sh Trailer rueda tools/trailer.txt {} 384 216 20 '"$D"' 2>&1 | tail -2; ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s 384x216 -r 20 -i '"$D"'/{}.rgb -vf "fps=8/$n,scale=320:-1,tile=8x1" -frames:v 1 '"$D"'/{}.png'
python3 - "$D" "$@" <<'P'
import sys
from PIL import Image, ImageDraw
d=sys.argv[1]; n=sys.argv[2:]; w=Image.new('RGB',(2560,180*len(n)))
for i,k in enumerate(n): w.paste(Image.open(f'{d}/{k}.png').convert('RGB'),(0,i*180)); ImageDraw.Draw(w).text((8,i*180+4),k,(255,255,0),font_size=26,stroke_width=3,stroke_fill=0)
w.resize((1920,135*len(n))).save(d+'/h.png')
P
