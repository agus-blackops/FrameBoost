package com.frameboost.trastazo2;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import wallop.gfx.GL;
import android.opengl.GLES30;

/** The engine's GL calls on OpenGL ES 3 for Android. */
final class GLAndroid extends GL {
    private final int[] one = new int[1];
    public String header() { return "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;\nprecision highp sampler2DArray;\nprecision highp sampler2DShadow;\nprecision highp sampler3D;\n"; }
    public String string(int n) { String s = GLES30.glGetString(n); return s == null ? "" : s; }
    private int ver(int o, boolean prog) { if (prog) GLES30.glGetProgramiv(o, 0x8B82, one, 0); else GLES30.glGetShaderiv(o, 0x8B81, one, 0); return one[0]; }
    private int shader(int t, String src, String what) {
        int s = GLES30.glCreateShader(t);
        GLES30.glShaderSource(s, src); GLES30.glCompileShader(s);
        if (ver(s, false) == 0) { StringBuilder b = new StringBuilder(); String[] l = src.split("\n"); for (int i = 0; i < l.length; i++) b.append(i + 1).append(": ").append(l[i]).append('\n'); throw new RuntimeException(what + "\n" + GLES30.glGetShaderInfoLog(s) + "\n" + b); }
        return s;
    }
    public int program(String vs, String fs) {
        int p = GLES30.glCreateProgram(), a = shader(0x8B31, vs, "vertex shader"), b = shader(0x8B30, fs, "fragment shader");
        GLES30.glAttachShader(p, a); GLES30.glAttachShader(p, b); GLES30.glLinkProgram(p);
        if (ver(p, true) == 0) throw new RuntimeException("link: " + GLES30.glGetProgramInfoLog(p));
        GLES30.glDeleteShader(a); GLES30.glDeleteShader(b);
        return p;
    }
    public int uniform(int p, String n) { return GLES30.glGetUniformLocation(p, n); }
    public void use(int p) { GLES30.glUseProgram(p); }
    public void u1i(int l, int v) { GLES30.glUniform1i(l, v); }
    public void u1f(int l, float v) { GLES30.glUniform1f(l, v); }
    public void u2f(int l, float a, float b) { GLES30.glUniform2f(l, a, b); }
    public void u3f(int l, float a, float b, float c) { GLES30.glUniform3f(l, a, b, c); }
    public void u4f(int l, float a, float b, float c, float d) { GLES30.glUniform4f(l, a, b, c, d); }
    public void u4fv(int l, int n, float[] v) { GLES30.glUniform4fv(l, n, v, 0); }
    public void uM4(int l, int n, float[] v) { GLES30.glUniformMatrix4fv(l, n, false, v, 0); }
    public int buffer() { GLES30.glGenBuffers(1, one, 0); return one[0]; }
    public void bindBuffer(int t, int b) { GLES30.glBindBuffer(t, b); }
    public void data(int t, ByteBuffer d, int u) { GLES30.glBufferData(t, d.remaining(), d, u); }
    public void data(int t, FloatBuffer d, int u) { GLES30.glBufferData(t, d.remaining() * 4, d, u); }
    public void deleteBuffer(int b) { one[0] = b; GLES30.glDeleteBuffers(1, one, 0); }
    public int vao() { GLES30.glGenVertexArrays(1, one, 0); return one[0]; }
    public void bindVao(int v) { GLES30.glBindVertexArray(v); }
    public void deleteVao(int v) { one[0] = v; GLES30.glDeleteVertexArrays(1, one, 0); }
    public void attrib(int i, int n, int t, boolean m, int s, int o) { GLES30.glVertexAttribPointer(i, n, t, m, s, o); }
    public void attribInt(int i, int n, int t, int s, int o) { GLES30.glVertexAttribIPointer(i, n, t, s, o); }
    public void enableAttrib(int i) { GLES30.glEnableVertexAttribArray(i); }
    public void divisor(int i, int d) { GLES30.glVertexAttribDivisor(i, d); }
    public int texture() { GLES30.glGenTextures(1, one, 0); return one[0]; }
    public void deleteTexture(int t) { one[0] = t; GLES30.glDeleteTextures(1, one, 0); }
    public void active(int u) { GLES30.glActiveTexture(0x84C0 + u); }
    public void bindTexture(int t, int x) { GLES30.glBindTexture(t, x); }
    public void param(int t, int p, int v) { GLES30.glTexParameteri(t, p, v); }
    public void image2D(int t, int l, int f, int w, int h, int fm, int ty, ByteBuffer d) { GLES30.glTexImage2D(t, l, f, w, h, 0, fm, ty, d); }
    public void image3D(int t, int l, int f, int w, int h, int n, int fm, int ty, ByteBuffer d) { GLES30.glTexImage3D(t, l, f, w, h, n, 0, fm, ty, d); }
    public void sub3D(int t, int l, int x, int y, int z, int w, int h, int n, int fm, int ty, ByteBuffer d) { GLES30.glTexSubImage3D(t, l, x, y, z, w, h, n, fm, ty, d); }
    public void mipmap(int t) { GLES30.glGenerateMipmap(t); }
    public int fbo() { GLES30.glGenFramebuffers(1, one, 0); return one[0]; }
    public void deleteFbo(int f) { one[0] = f; GLES30.glDeleteFramebuffers(1, one, 0); }
    public void bindFbo(int t, int f) { GLES30.glBindFramebuffer(t, f); }
    public void attach(int t, int a, int x) { GLES30.glFramebufferTexture2D(t, a, 0x0DE1, x, 0); }
    public int status() { return GLES30.glCheckFramebufferStatus(0x8D40); }
    public void noColor() { one[0] = 0; GLES30.glDrawBuffers(1, one, 0); GLES30.glReadBuffer(0); }
    public int rbo() { GLES30.glGenRenderbuffers(1, one, 0); return one[0]; }
    public void deleteRbo(int r) { one[0] = r; GLES30.glDeleteRenderbuffers(1, one, 0); }
    public void storage(int r, int s, int f, int w, int h) { GLES30.glBindRenderbuffer(0x8D41, r); if (s > 1) GLES30.glRenderbufferStorageMultisample(0x8D41, s, f, w, h); else GLES30.glRenderbufferStorage(0x8D41, f, w, h); }
    public void attachRbo(int t, int a, int r) { GLES30.glFramebufferRenderbuffer(t, a, 0x8D41, r); }
    public void blit(int w, int h, int w2, int h2, int m, int f) { GLES30.glBlitFramebuffer(0, 0, w, h, 0, 0, w2, h2, m, f); }
    public void dropDepth() { one[0] = 0x8D00; GLES30.glInvalidateFramebuffer(0x8D40, 1, one, 0); }
    public void enable(int c) { GLES30.glEnable(c); }
    public void disable(int c) { GLES30.glDisable(c); }
    public void blend(int s, int d) { GLES30.glBlendFunc(s, d); }
    public void depthFunc(int f) { GLES30.glDepthFunc(f); }
    public void depthMask(boolean b) { GLES30.glDepthMask(b); }
    public void colorMask(boolean b) { GLES30.glColorMask(b, b, b, b); }
    public void cull(int f) { GLES30.glCullFace(f); }
    public void offset(float a, float b) { GLES30.glPolygonOffset(a, b); }
    public void viewport(int x, int y, int w, int h) { GLES30.glViewport(x, y, w, h); }
    public void scissor(int x, int y, int w, int h) { GLES30.glScissor(x, y, w, h); }
    public void clearColor(float r, float g, float b, float a) { GLES30.glClearColor(r, g, b, a); }
    public void clear(int m) { GLES30.glClear(m); }
    public void drawArrays(int m, int f, int n) { GLES30.glDrawArrays(m, f, n); }
    public void drawArraysInst(int m, int f, int n, int i) { GLES30.glDrawArraysInstanced(m, f, n, i); }
    public void drawElements(int m, int n, int t, int o) { GLES30.glDrawElements(m, n, t, o); }
    public void drawElementsInst(int m, int n, int t, int o, int i) { GLES30.glDrawElementsInstanced(m, n, t, o, i); }
    public int error() { return GLES30.glGetError(); }
    public void read(int x, int y, int w, int h, ByteBuffer d) { GLES30.glReadPixels(x, y, w, h, 0x1908, 0x1401, d); }
    public void finish() { GLES30.glFinish(); }
}
