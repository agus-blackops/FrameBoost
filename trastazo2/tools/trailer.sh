#!/usr/bin/env bash
# The official trailer, from nothing: tools/trailer.sh folder  (about 35 minutes without a graphics card; shots already in folder/f are kept)
# It needs two released films in build/trailer/buena and build/trailer/mala (good and bad reviews) and the five posters in folder/carteles: test/Rodaje.java makes them
#   tools/trailer.txt   the shots          test/Trailer.java  films them inside the game, with real cameras and no buttons on screen
#   test/Banda.java     the music          tools/montaje.py   cuts, titles, end card and sound
set -euo pipefail
cd "$(dirname "$0")/.."; D=$1; mkdir -p "$D/audio"
bash test/run.sh; bash tools/trailer_rueda.sh "$D/f" $(grep -v '^#' tools/trailer.txt | cut -d' ' -f1)
NOBUILD=1 bash test/run.sh Banda "$D/audio"; bash tools/trailer_monta.sh "$D"
