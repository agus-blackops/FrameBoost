package android.opengl;

/** Desktop stand-in for android.opengl.GLES31: stubs so the shared GPU code compiles on PC (which draws with Java2D). */
public class GLES31 extends GLES30 {
    public static final int GL_COMPUTE_SHADER = 0x91B9, GL_TEXTURE_FETCH_BARRIER_BIT = 0x8, GL_SHADER_IMAGE_ACCESS_BARRIER_BIT = 0x20, GL_WRITE_ONLY = 0x88B9;

    public static void glDispatchCompute(int x, int y, int z) { }
    public static void glMemoryBarrier(int bits) { }
    public static void glBindImageTexture(int unit, int tex, int level, boolean layered, int layer, int access, int fmt) { }
}
