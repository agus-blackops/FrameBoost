"""Joins screenshots in one sheet: hoja.py folder out.png name name ..."""
import sys
from PIL import Image
S, o, ns = sys.argv[1] + '/', sys.argv[2], sys.argv[3:]; c = 3
W = Image.new('RGB', (c * 640, ((len(ns) + c - 1) // c) * 360))
for i, n in enumerate(ns): W.paste(Image.open(S + n + '.png').resize((640, 360)), (i % c * 640, i // c * 360))
W.save(S + o)
