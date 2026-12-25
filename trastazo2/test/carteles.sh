#!/usr/bin/env bash
# The whole route of the seven films, each with a different director, with few pictures: carteles.sh folder (CADA=seconds between pictures of the film, AN, AL)
cd "$(dirname "$0")/.."; [ -z "$NOBUILD" ] && bash test/run.sh; export NOBUILD=1 LP_NUM_THREADS=1; S=$1
for x in "oeste pilar" "neon bruno" "castillo simon" "luna greta" "pirata paco" "tiesos rita" "nieve bruno"; do p=${x% *}; d=${x#* }; [ -n "$PELIS" ] && [[ " $PELIS " != *" $p "* ]] && continue; mkdir -p "$S/$p"; timeout 170 bash test/run.sh Rodaje "$S/$p" $p $d ${CADA:-0} ${AN:-960} ${AL:-540} > "$S/$p/log" 2>&1 & while [ "$(jobs -rp | wc -l)" -ge 4 ]; do sleep .3; done; done; wait
for p in ${PELIS:-oeste neon castillo luna pirata tiesos nieve}; do grep -v "^->" "$S/$p/log" | cut -c1-${ANCHO:-400}; done
