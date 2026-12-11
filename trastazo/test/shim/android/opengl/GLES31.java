package android.opengl;

/** Desktop stand-in for android.opengl.GLES31 (compute shaders, image load/store) - test harness only. */
public class GLES31 extends GLES30 {
    public static final int GL_COMPUTE_SHADER = 0x91B9, GL_TEXTURE_FETCH_BARRIER_BIT = 0x8, GL_SHADER_IMAGE_ACCESS_BARRIER_BIT = 0x20, GL_WRITE_ONLY = 0x88B9;

    public static void glDispatchCompute(int x, int y, int z) { org.lwjgl.opengles.GLES31.glDispatchCompute(x, y, z); }
    public static void glMemoryBarrier(int bits) { org.lwjgl.opengles.GLES31.glMemoryBarrier(bits); }
    public static void glBindImageTexture(int unit, int tex, int level, boolean layered, int layer, int access, int fmt) {
        org.lwjgl.opengles.GLES31.glBindImageTexture(unit, tex, level, layered, layer, access, fmt);
    }
}
