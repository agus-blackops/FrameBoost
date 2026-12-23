#!/usr/bin/env bash
# Builds the Windows version with its own Java inside -> dist/Trastazo2-v<version>-Windows-64bits.zip. Run pc/build.sh first.
# Needs a JDK 21.0.13.1 (jlink must match the Java it packs), mingw-w64 and zstd.
set -euo pipefail
cd "$(dirname "$0")/.."
V=$(sed -n 's/.*versionName="\([^"]*\)".*/\1/p' android/AndroidManifest.xml)      # the version goes in the names of the files
bash tools/fetch-java-win.sh
OUT=build/win; P=$OUT/Trastazo2; W=tools/lib/win; rm -rf "$OUT"; mkdir -p "$P/lib"
jlink --module-path $W/jdk/Library/lib/jvm/jmods --add-modules java.base,java.desktop,jdk.unsupported --strip-java-debug-attributes --no-header-files --no-man-pages --compress zip-6 --output "$P/jre"
cp $W/vc/Library/bin/{vcruntime140,vcruntime140_1,msvcp140}.dll "$P/jre/bin/"
( cd pc/win && x86_64-w64-mingw32-windres lanzador.rc -O coff -o ../../$OUT/res.o )
x86_64-w64-mingw32-gcc -Os -s -Wall -municode -mwindows -static -o "$P/Trastazo2.exe" pc/win/lanzador.c $OUT/res.o
cp build/pc/pkg/Trastazo2/Trastazo2.jar tools/fonts/*-OFL.txt "$P/"; cp tools/lib/lwjgl-3*.jar tools/lib/lwjgl-glfw-3*.jar tools/lib/lwjgl-opengl-3*.jar "$P/lib/"; rm -f "$P"/lib/*natives-linux* "$P"/lib/*natives-macos*
mkdir "$P/dll"; for j in "$P"/lib/*natives-windows.jar; do unzip -q -j "$j" '*.dll' -d "$P/dll"; rm "$j"; done   # loose libraries: nothing is unpacked into the temp folder
{ printf '%s\n' "TRASTAZO 2 - WINDOWS" "====================" "" "Windows 10 u 11 (64 bits) y una tarjeta grafica con OpenGL 3.3 (casi cualquiera desde 2010)." "No hay que instalar nada:" "  1. Descomprime el ZIP entero en una carpeta." "  2. Doble clic en Trastazo2.exe." "Si Windows avisa de que no conoce el programa: Mas informacion > Ejecutar de todas formas." ""; sed -n '/^CONTROLES/,$p' pc/launch/LEEME.txt; } | sed 's/\r*$/\r/' > "$P/LEEME.txt"
{ cat pc/launch/LICENCIAS.txt; printf '%s\n' "" "== Java 21 (Azul Zulu, OpenJDK) - GPL 2 with Classpath Exception ==" "" "jre/legal. Source code / codigo fuente: https://openjdk.org and https://www.azul.com" "" "== Microsoft Visual C++ Runtime (jre/bin/vcruntime140.dll, vcruntime140_1.dll, msvcp140.dll) ==" "" "(c) Microsoft Corporation. Redistributable files of Visual Studio."; } | sed 's/\r*$/\r/' > "$P/LICENCIAS.txt"
rm -f dist/Trastazo2-v*-Windows-64bits.zip; ( cd $OUT && zip -q -9 -r ../../dist/Trastazo2-v$V-Windows-64bits.zip Trastazo2 ); du -sh "$P/jre" | cut -f1; ls -la dist/Trastazo2-v$V-Windows-64bits.zip
