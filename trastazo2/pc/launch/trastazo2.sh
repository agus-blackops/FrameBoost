#!/bin/sh
# Trastazo 2 para PC (Linux/macOS): necesita Java 8 o superior
cd "$(dirname "$0")" || exit 1
if ! command -v java >/dev/null 2>&1; then
  echo "No se ha encontrado Java. Instálalo (por ejemplo: sudo apt install default-jre) y vuelve a intentarlo."
  exit 1
fi
EXTRA=""
[ "$(uname)" = "Darwin" ] && EXTRA="-XstartOnFirstThread"
exec java $EXTRA -Xms256m -Xmx1024m -jar Trastazo2.jar "$@"
