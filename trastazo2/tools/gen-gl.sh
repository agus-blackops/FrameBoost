#!/usr/bin/env bash
# Writes the two LWJGL versions of the engine's GL layer: OpenGL 3.3 (PC window) and OpenGL ES 3.0 (headless tests).
set -e
cd "$(dirname "$0")/.."; mkdir -p build/gen
sed -e 's/@LIB@/org.lwjgl.opengl.GL33C/; s/@CLS@/GL33C/g; s/@NAME@/GLPc/g; s/@HEAD@/#version 330 core\\n/' tools/tpl/GLLwjgl.java > build/gen/GLPc.java
sed -e 's/@LIB@/org.lwjgl.opengles.GLES30/; s/@CLS@/GLES30/g; s/@NAME@/GLEs/g; s/@HEAD@/#version 300 es\\nprecision highp float;\\nprecision highp int;\\nprecision highp sampler2D;\\nprecision highp sampler2DArray;\\nprecision highp sampler2DShadow;\\nprecision highp sampler3D;\\n/' tools/tpl/GLLwjgl.java > build/gen/GLEs.java
