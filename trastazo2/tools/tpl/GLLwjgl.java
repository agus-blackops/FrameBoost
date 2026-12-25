import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import wallop.gfx.GL;
import @LIB@;

/** Generated from tools/tpl/GLLwjgl.java: the engine's GL calls on LWJGL (@CLS@). */
public final class @NAME@ extends GL {
    private final int[] one = new int[1];
    public String header() { return "@HEAD@"; }
    public String string(int n) { String s = @CLS@.glGetString(n); return s == null ? "" : s; }
    private int shader(int t, String src, String what) {
        int s = @CLS@.glCreateShader(t);
        @CLS@.glShaderSource(s, src); @CLS@.glCompileShader(s);
        if (@CLS@.glGetShaderi(s, 0x8B81) == 0) { StringBuilder b = new StringBuilder(); String[] l = src.split("\n"); for (int i = 0; i < l.length; i++) b.append(i + 1).append(": ").append(l[i]).append('\n'); throw new RuntimeException(what + "\n" + @CLS@.glGetShaderInfoLog(s) + "\n" + b); }
        return s;
    }
    public int program(String vs, String fs) {
        int p = @CLS@.glCreateProgram(), a = shader(0x8B31, vs, "vertex shader"), b = shader(0x8B30, fs, "fragment shader");
        @CLS@.glAttachShader(p, a); @CLS@.glAttachShader(p, b); @CLS@.glLinkProgram(p);
        if (@CLS@.glGetProgrami(p, 0x8B82) == 0) throw new RuntimeException("link: " + @CLS@.glGetProgramInfoLog(p));
        @CLS@.glDeleteShader(a); @CLS@.glDeleteShader(b);
        return p;
    }
    public int uniform(int p, String n) { return @CLS@.glGetUniformLocation(p, n); }
    public void use(int p) { @CLS@.glUseProgram(p); }
    public void u1i(int l, int v) { @CLS@.glUniform1i(l, v); }
    public void u1f(int l, float v) { @CLS@.glUniform1f(l, v); }
    public void u2f(int l, float a, float b) { @CLS@.glUniform2f(l, a, b); }
    public void u3f(int l, float a, float b, float c) { @CLS@.glUniform3f(l, a, b, c); }
    public void u4f(int l, float a, float b, float c, float d) { @CLS@.glUniform4f(l, a, b, c, d); }
    public void u4fv(int l, int n, float[] v) { if (v.length == n * 4) @CLS@.glUniform4fv(l, v); else @CLS@.glUniform4fv(l, java.util.Arrays.copyOf(v, n * 4)); }
    public void uM4(int l, int n, float[] v) { @CLS@.glUniformMatrix4fv(l, false, v.length == n * 16 ? v : java.util.Arrays.copyOf(v, n * 16)); }
    public int buffer() { return @CLS@.glGenBuffers(); }
    public void bindBuffer(int t, int b) { @CLS@.glBindBuffer(t, b); }
    public void data(int t, ByteBuffer d, int u) { @CLS@.glBufferData(t, d, u); }
    public void data(int t, FloatBuffer d, int u) { @CLS@.glBufferData(t, d, u); }
    public void deleteBuffer(int b) { @CLS@.glDeleteBuffers(b); }
    public int vao() { return @CLS@.glGenVertexArrays(); }
    public void bindVao(int v) { @CLS@.glBindVertexArray(v); }
    public void deleteVao(int v) { @CLS@.glDeleteVertexArrays(v); }
    public void attrib(int i, int n, int t, boolean m, int s, int o) { @CLS@.glVertexAttribPointer(i, n, t, m, s, (long) o); }
    public void attribInt(int i, int n, int t, int s, int o) { @CLS@.glVertexAttribIPointer(i, n, t, s, (long) o); }
    public void enableAttrib(int i) { @CLS@.glEnableVertexAttribArray(i); }
    public void divisor(int i, int d) { @CLS@.glVertexAttribDivisor(i, d); }
    public int texture() { return @CLS@.glGenTextures(); }
    public void deleteTexture(int t) { @CLS@.glDeleteTextures(t); }
    public void active(int u) { @CLS@.glActiveTexture(0x84C0 + u); }
    public void bindTexture(int t, int x) { @CLS@.glBindTexture(t, x); }
    public void param(int t, int p, int v) { @CLS@.glTexParameteri(t, p, v); }
    public void image2D(int t, int l, int f, int w, int h, int fm, int ty, ByteBuffer d) { @CLS@.glTexImage2D(t, l, f, w, h, 0, fm, ty, d); }
    public void image3D(int t, int l, int f, int w, int h, int n, int fm, int ty, ByteBuffer d) { @CLS@.glTexImage3D(t, l, f, w, h, n, 0, fm, ty, d); }
    public void sub3D(int t, int l, int x, int y, int z, int w, int h, int n, int fm, int ty, ByteBuffer d) { @CLS@.glTexSubImage3D(t, l, x, y, z, w, h, n, fm, ty, d); }
    public void mipmap(int t) { @CLS@.glGenerateMipmap(t); }
    public int fbo() { return @CLS@.glGenFramebuffers(); }
    public void deleteFbo(int f) { @CLS@.glDeleteFramebuffers(f); }
    public void bindFbo(int t, int f) { @CLS@.glBindFramebuffer(t, f); }
    public void attach(int t, int a, int x) { @CLS@.glFramebufferTexture2D(t, a, 0x0DE1, x, 0); }
    public int status() { return @CLS@.glCheckFramebufferStatus(0x8D40); }
    public void noColor() { one[0] = 0; @CLS@.glDrawBuffers(one); @CLS@.glReadBuffer(0); }
    public int rbo() { return @CLS@.glGenRenderbuffers(); }
    public void deleteRbo(int r) { @CLS@.glDeleteRenderbuffers(r); }
    public void storage(int r, int s, int f, int w, int h) { @CLS@.glBindRenderbuffer(0x8D41, r); if (s > 1) @CLS@.glRenderbufferStorageMultisample(0x8D41, s, f, w, h); else @CLS@.glRenderbufferStorage(0x8D41, f, w, h); }
    public void attachRbo(int t, int a, int r) { @CLS@.glFramebufferRenderbuffer(t, a, 0x8D41, r); }
    public void blit(int w, int h, int w2, int h2, int m, int f) { @CLS@.glBlitFramebuffer(0, 0, w, h, 0, 0, w2, h2, m, f); }
    public void dropDepth() { }
    public void enable(int c) { @CLS@.glEnable(c); }
    public void disable(int c) { @CLS@.glDisable(c); }
    public void blend(int s, int d) { @CLS@.glBlendFunc(s, d); }
    public void depthFunc(int f) { @CLS@.glDepthFunc(f); }
    public void depthMask(boolean b) { @CLS@.glDepthMask(b); }
    public void colorMask(boolean b) { @CLS@.glColorMask(b, b, b, b); }
    public void cull(int f) { @CLS@.glCullFace(f); }
    public void offset(float a, float b) { @CLS@.glPolygonOffset(a, b); }
    public void viewport(int x, int y, int w, int h) { @CLS@.glViewport(x, y, w, h); }
    public void scissor(int x, int y, int w, int h) { @CLS@.glScissor(x, y, w, h); }
    public void clearColor(float r, float g, float b, float a) { @CLS@.glClearColor(r, g, b, a); }
    public void clear(int m) { @CLS@.glClear(m); }
    public void drawArrays(int m, int f, int n) { @CLS@.glDrawArrays(m, f, n); }
    public void drawArraysInst(int m, int f, int n, int i) { @CLS@.glDrawArraysInstanced(m, f, n, i); }
    public void drawElements(int m, int n, int t, int o) { @CLS@.glDrawElements(m, n, t, (long) o); }
    public void drawElementsInst(int m, int n, int t, int o, int i) { @CLS@.glDrawElementsInstanced(m, n, t, (long) o, i); }
    public int error() { return @CLS@.glGetError(); }
    public void read(int x, int y, int w, int h, ByteBuffer d) { @CLS@.glReadPixels(x, y, w, h, 0x1908, 0x1401, d); }
    public void finish() { @CLS@.glFinish(); }
}
