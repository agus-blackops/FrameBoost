package android.opengl;

/** Desktop stand-in for android.opengl.GLES30 (extends the GLES20 stand-in, like the real one) - test harness only. */
public class GLES30 extends GLES20 {
    public static final int GL_RGBA8 = 0x8058, GL_RGBA16F = 0x881A, GL_HALF_FLOAT = 0x140B, GL_EXTENSIONS = 0x1F03;

    public static String glGetString(int name) { String v = org.lwjgl.opengles.GLES30.glGetString(name); return v == null ? "" : v; }
    public static void glTexStorage2D(int t, int levels, int fmt, int w, int h) { org.lwjgl.opengles.GLES30.glTexStorage2D(t, levels, fmt, w, h); }
}
