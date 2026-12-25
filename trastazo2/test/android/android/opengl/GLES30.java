package android.opengl;

/** Stand-in for the Android class with the same signatures (made from the real android.jar), on this machine's OpenGL ES: checks GLAndroid. */
public class GLES30 {
    private static java.nio.ByteBuffer trozo(java.nio.Buffer b, int n) { if (b == null) return null; if (b instanceof java.nio.FloatBuffer) { java.nio.FloatBuffer f = (java.nio.FloatBuffer) b; if (f.remaining() * 4 < n) throw new RuntimeException("size"); return org.lwjgl.system.MemoryUtil.memByteBuffer(org.lwjgl.system.MemoryUtil.memAddress(f), n); } java.nio.ByteBuffer c = ((java.nio.ByteBuffer) b).duplicate().order(java.nio.ByteOrder.nativeOrder()); if (c.remaining() < n) throw new RuntimeException("size"); c.limit(c.position() + n); return c; }
    public static void glActiveTexture(int a0) { org.lwjgl.opengles.GLES30.glActiveTexture(a0); }
    public static void glAttachShader(int a0, int a1) { org.lwjgl.opengles.GLES30.glAttachShader(a0, a1); }
    public static void glBindBuffer(int a0, int a1) { org.lwjgl.opengles.GLES30.glBindBuffer(a0, a1); }
    public static void glBindFramebuffer(int a0, int a1) { org.lwjgl.opengles.GLES30.glBindFramebuffer(a0, a1); }
    public static void glBindRenderbuffer(int a0, int a1) { org.lwjgl.opengles.GLES30.glBindRenderbuffer(a0, a1); }
    public static void glBindTexture(int a0, int a1) { org.lwjgl.opengles.GLES30.glBindTexture(a0, a1); }
    public static void glBlendFunc(int a0, int a1) { org.lwjgl.opengles.GLES30.glBlendFunc(a0, a1); }
    public static void glBufferData(int a0, int a1, java.nio.Buffer a2, int a3) { java.nio.ByteBuffer b = trozo(a2, a1); if (b == null) org.lwjgl.opengles.GLES30.glBufferData(a0, (long) a1, a3); else org.lwjgl.opengles.GLES30.glBufferData(a0, b, a3); }
    public static int glCheckFramebufferStatus(int a0) { return org.lwjgl.opengles.GLES30.glCheckFramebufferStatus(a0); }
    public static void glClear(int a0) { org.lwjgl.opengles.GLES30.glClear(a0); }
    public static void glClearColor(float a0, float a1, float a2, float a3) { org.lwjgl.opengles.GLES30.glClearColor(a0, a1, a2, a3); }
    public static void glColorMask(boolean a0, boolean a1, boolean a2, boolean a3) { org.lwjgl.opengles.GLES30.glColorMask(a0, a1, a2, a3); }
    public static void glCompileShader(int a0) { org.lwjgl.opengles.GLES30.glCompileShader(a0); }
    public static int glCreateProgram() { return org.lwjgl.opengles.GLES30.glCreateProgram(); }
    public static int glCreateShader(int a0) { return org.lwjgl.opengles.GLES30.glCreateShader(a0); }
    public static void glCullFace(int a0) { org.lwjgl.opengles.GLES30.glCullFace(a0); }
    public static void glDeleteBuffers(int a0, int[] a1, int a2) { for (int i = 0; i < a0; i++) org.lwjgl.opengles.GLES30.glDeleteBuffers(a1[a2 + i]); }
    public static void glDeleteVertexArrays(int n, int[] a, int o) { for (int i = 0; i < n; i++) org.lwjgl.opengles.GLES30.glDeleteVertexArrays(a[o + i]); }
    public static void glDeleteFramebuffers(int a0, int[] a1, int a2) { for (int i = 0; i < a0; i++) org.lwjgl.opengles.GLES30.glDeleteFramebuffers(a1[a2 + i]); }
    public static void glDeleteRenderbuffers(int a0, int[] a1, int a2) { for (int i = 0; i < a0; i++) org.lwjgl.opengles.GLES30.glDeleteRenderbuffers(a1[a2 + i]); }
    public static void glDeleteShader(int a0) { org.lwjgl.opengles.GLES30.glDeleteShader(a0); }
    public static void glDeleteTextures(int a0, int[] a1, int a2) { for (int i = 0; i < a0; i++) org.lwjgl.opengles.GLES30.glDeleteTextures(a1[a2 + i]); }
    public static void glDepthFunc(int a0) { org.lwjgl.opengles.GLES30.glDepthFunc(a0); }
    public static void glDepthMask(boolean a0) { org.lwjgl.opengles.GLES30.glDepthMask(a0); }
    public static void glDisable(int a0) { org.lwjgl.opengles.GLES30.glDisable(a0); }
    public static void glDrawArrays(int a0, int a1, int a2) { org.lwjgl.opengles.GLES30.glDrawArrays(a0, a1, a2); }
    public static void glDrawElements(int a0, int a1, int a2, int a3) { org.lwjgl.opengles.GLES30.glDrawElements(a0, a1, a2, (long) a3); }
    public static void glEnable(int a0) { org.lwjgl.opengles.GLES30.glEnable(a0); }
    public static void glEnableVertexAttribArray(int a0) { org.lwjgl.opengles.GLES30.glEnableVertexAttribArray(a0); }
    public static void glFinish() { org.lwjgl.opengles.GLES30.glFinish(); }
    public static void glFramebufferRenderbuffer(int a0, int a1, int a2, int a3) { org.lwjgl.opengles.GLES30.glFramebufferRenderbuffer(a0, a1, a2, a3); }
    public static void glFramebufferTexture2D(int a0, int a1, int a2, int a3, int a4) { org.lwjgl.opengles.GLES30.glFramebufferTexture2D(a0, a1, a2, a3, a4); }
    public static void glGenBuffers(int a0, int[] a1, int a2) { for (int i = 0; i < a0; i++) a1[a2 + i] = org.lwjgl.opengles.GLES30.glGenBuffers(); }
    public static void glGenerateMipmap(int a0) { org.lwjgl.opengles.GLES30.glGenerateMipmap(a0); }
    public static void glGenFramebuffers(int a0, int[] a1, int a2) { for (int i = 0; i < a0; i++) a1[a2 + i] = org.lwjgl.opengles.GLES30.glGenFramebuffers(); }
    public static void glGenRenderbuffers(int a0, int[] a1, int a2) { for (int i = 0; i < a0; i++) a1[a2 + i] = org.lwjgl.opengles.GLES30.glGenRenderbuffers(); }
    public static void glGenTextures(int a0, int[] a1, int a2) { for (int i = 0; i < a0; i++) a1[a2 + i] = org.lwjgl.opengles.GLES30.glGenTextures(); }
    public static int glGetError() { return org.lwjgl.opengles.GLES30.glGetError(); }
    public static void glGetProgramiv(int a0, int a1, int[] a2, int a3) { a2[a3] = org.lwjgl.opengles.GLES30.glGetProgrami(a0, a1); }
    public static String glGetProgramInfoLog(int a0) { return org.lwjgl.opengles.GLES30.glGetProgramInfoLog(a0); }
    public static void glGetShaderiv(int a0, int a1, int[] a2, int a3) { a2[a3] = org.lwjgl.opengles.GLES30.glGetShaderi(a0, a1); }
    public static String glGetShaderInfoLog(int a0) { return org.lwjgl.opengles.GLES30.glGetShaderInfoLog(a0); }
    public static String glGetString(int a0) { return org.lwjgl.opengles.GLES30.glGetString(a0); }
    public static int glGetUniformLocation(int a0, java.lang.String a1) { return org.lwjgl.opengles.GLES30.glGetUniformLocation(a0, a1); }
    public static void glLinkProgram(int a0) { org.lwjgl.opengles.GLES30.glLinkProgram(a0); }
    public static void glPolygonOffset(float a0, float a1) { org.lwjgl.opengles.GLES30.glPolygonOffset(a0, a1); }
    public static void glReadPixels(int a0, int a1, int a2, int a3, int a4, int a5, java.nio.Buffer a6) { org.lwjgl.opengles.GLES30.glReadPixels(a0, a1, a2, a3, a4, a5, (java.nio.ByteBuffer) a6); }
    public static void glRenderbufferStorage(int a0, int a1, int a2, int a3) { org.lwjgl.opengles.GLES30.glRenderbufferStorage(a0, a1, a2, a3); }
    public static void glScissor(int a0, int a1, int a2, int a3) { org.lwjgl.opengles.GLES30.glScissor(a0, a1, a2, a3); }
    public static void glShaderSource(int a0, java.lang.String a1) { org.lwjgl.opengles.GLES30.glShaderSource(a0, a1); }
    public static void glTexImage2D(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7, java.nio.Buffer a8) { org.lwjgl.opengles.GLES30.glTexImage2D(a0, a1, a2, a3, a4, a5, a6, a7, (java.nio.ByteBuffer) a8); }
    public static void glTexParameteri(int a0, int a1, int a2) { org.lwjgl.opengles.GLES30.glTexParameteri(a0, a1, a2); }
    public static void glUniform1f(int a0, float a1) { org.lwjgl.opengles.GLES30.glUniform1f(a0, a1); }
    public static void glUniform1i(int a0, int a1) { org.lwjgl.opengles.GLES30.glUniform1i(a0, a1); }
    public static void glUniform2f(int a0, float a1, float a2) { org.lwjgl.opengles.GLES30.glUniform2f(a0, a1, a2); }
    public static void glUniform3f(int a0, float a1, float a2, float a3) { org.lwjgl.opengles.GLES30.glUniform3f(a0, a1, a2, a3); }
    public static void glUniform4f(int a0, float a1, float a2, float a3, float a4) { org.lwjgl.opengles.GLES30.glUniform4f(a0, a1, a2, a3, a4); }
    public static void glUniform4fv(int a0, int a1, float[] a2, int a3) { org.lwjgl.opengles.GLES30.glUniform4fv(a0, java.util.Arrays.copyOfRange(a2, a3, a3 + a1 * 4)); }
    public static void glUniformMatrix4fv(int a0, int a1, boolean a2, float[] a3, int a4) { org.lwjgl.opengles.GLES30.glUniformMatrix4fv(a0, a2, java.util.Arrays.copyOfRange(a3, a4, a4 + a1 * 16)); }
    public static void glUseProgram(int a0) { org.lwjgl.opengles.GLES30.glUseProgram(a0); }
    public static void glVertexAttribPointer(int a0, int a1, int a2, boolean a3, int a4, int a5) { org.lwjgl.opengles.GLES30.glVertexAttribPointer(a0, a1, a2, a3, a4, (long) a5); }
    public static void glViewport(int a0, int a1, int a2, int a3) { org.lwjgl.opengles.GLES30.glViewport(a0, a1, a2, a3); }
    public static void glReadBuffer(int a0) { org.lwjgl.opengles.GLES30.glReadBuffer(a0); }
    public static void glTexImage3D(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7, int a8, java.nio.Buffer a9) { org.lwjgl.opengles.GLES30.glTexImage3D(a0, a1, a2, a3, a4, a5, a6, a7, a8, (java.nio.ByteBuffer) a9); }
    public static void glTexSubImage3D(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7, int a8, int a9, java.nio.Buffer a10) { org.lwjgl.opengles.GLES30.glTexSubImage3D(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9, (java.nio.ByteBuffer) a10); }
    public static void glDrawBuffers(int a0, int[] a1, int a2) { org.lwjgl.opengles.GLES30.glDrawBuffers(java.util.Arrays.copyOfRange(a1, a2, a2 + a0)); }
    public static void glBlitFramebuffer(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7, int a8, int a9) { org.lwjgl.opengles.GLES30.glBlitFramebuffer(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9); }
    public static void glRenderbufferStorageMultisample(int a0, int a1, int a2, int a3, int a4) { org.lwjgl.opengles.GLES30.glRenderbufferStorageMultisample(a0, a1, a2, a3, a4); }
    public static void glBindVertexArray(int a0) { org.lwjgl.opengles.GLES30.glBindVertexArray(a0); }
    public static void glGenVertexArrays(int a0, int[] a1, int a2) { for (int i = 0; i < a0; i++) a1[a2 + i] = org.lwjgl.opengles.GLES30.glGenVertexArrays(); }
    public static void glVertexAttribIPointer(int a0, int a1, int a2, int a3, int a4) { org.lwjgl.opengles.GLES30.glVertexAttribIPointer(a0, a1, a2, a3, (long) a4); }
    public static void glDrawArraysInstanced(int a0, int a1, int a2, int a3) { org.lwjgl.opengles.GLES30.glDrawArraysInstanced(a0, a1, a2, a3); }
    public static void glDrawElementsInstanced(int a0, int a1, int a2, int a3, int a4) { org.lwjgl.opengles.GLES30.glDrawElementsInstanced(a0, a1, a2, (long) a3, a4); }
    public static void glVertexAttribDivisor(int a0, int a1) { org.lwjgl.opengles.GLES30.glVertexAttribDivisor(a0, a1); }
    public static void glInvalidateFramebuffer(int a0, int a1, int[] a2, int a3) { org.lwjgl.opengles.GLES30.glInvalidateFramebuffer(a0, java.util.Arrays.copyOfRange(a2, a3, a3 + a1)); }
}
