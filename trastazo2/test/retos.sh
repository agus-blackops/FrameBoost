#!/usr/bin/env bash
# The robot plays all the scenes (four processes at a time) and says which objectives it managed.
cd "$(dirname "$0")/.."; [ -z "$NOBUILD" ] && bash test/run.sh; export NOBUILD=1; O=${OUT:-build/retos}; mkdir -p "$O"
for f in ${@:-oe ne ca lu pi ti ni}; do timeout 200 bash test/run.sh Retos $f > "$O/$f.log" 2>&1 & while [ "$(jobs -rp | wc -l)" -ge 4 ]; do sleep .3; done; done; wait
for f in ${@:-oe ne ca lu pi ti ni}; do grep -v "^ " "$O/$f.log"; done
