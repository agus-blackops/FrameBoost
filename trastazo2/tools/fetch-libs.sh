#!/usr/bin/env bash
# Downloads LWJGL (window + OpenGL for the PC version, EGL + OpenGL ES for the headless tests) into tools/lib.
set -euo pipefail
cd "$(dirname "$0")" && mkdir -p lib
V=3.3.4
get() { local n; n=$(basename "$1"); [ -s "lib/$n" ] && return 0
  for t in 1 2 3 4 5 6 7 8; do curl -fsS -m 60 -o "lib/$n.part" "https://repo.maven.apache.org/maven2/org/lwjgl/$1" 2>/dev/null && mv "lib/$n.part" "lib/$n" && return 0; sleep $((t * 5)); done
  echo "could not download $n" >&2; return 1; }
for m in lwjgl lwjgl-glfw lwjgl-opengl; do
  get "$m/$V/$m-$V.jar"
  for p in linux windows macos macos-arm64; do get "$m/$V/$m-$V-natives-$p.jar"; done
done
get "lwjgl-egl/$V/lwjgl-egl-$V.jar"
get "lwjgl-opengles/$V/lwjgl-opengles-$V.jar"
get "lwjgl-opengles/$V/lwjgl-opengles-$V-natives-linux.jar"
ls lib
