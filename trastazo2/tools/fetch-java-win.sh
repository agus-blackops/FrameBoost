#!/usr/bin/env bash
# Downloads the Java 21 for Windows (Azul Zulu, as packed by conda-forge) and the Visual C++ runtime it needs into tools/lib/win.
# pc/windows.sh cuts it down to what the game uses.
set -euo pipefail
cd "$(dirname "$0")" && mkdir -p lib/win && cd lib/win
B=https://conda.anaconda.org/conda-forge/win-64
get() { [ -s "$1.conda" ] || { curl -fsS -m 170 -o "$1.part" "$B/$1.conda" && mv "$1.part" "$1.conda"; }; echo "$2  $1.conda" | sha256sum -c -
  [ -d "$3" ] || { mkdir -p "$3.tmp"; ( cd "$3.tmp"; unzip -q -o "../$1.conda"; for t in *.tar.zst; do zstd -q -dc "$t" | tar x; done; rm -f *.tar.zst ); mv "$3.tmp" "$3"; }; }
get openjdk-21.0.13.1-h18f690b_22 321db04536d77cc84b792c7ab44441eab69cafcabd6b69cd6be25af347ce6165 jdk
get vc14_runtime-14.52.37029-h0e191be_46 8291fefd950b3cab8770327ce3db243bb9c6cbe9a4fb9e635dd260bb2bb514d7 vc
