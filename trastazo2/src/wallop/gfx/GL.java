package wallop.gfx;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/**
 * The few OpenGL calls the engine uses. Android (OpenGL ES 3), the PC window (OpenGL 3.3) and the headless tests
 * implement it; nothing else in the engine or the game knows which one is running.
 */
public abstract class GL {
    /** The one in use. */
    public static GL gl;

    public static final int TRIANGLES = 4, TRIANGLE_STRIP = 5, UBYTE = 0x1401, SHORT = 0x1402, BYTE = 0x1400, USHORT = 0x1403, FLOAT = 0x1406, UINT = 0x1405, HALF = 0x140B,
            ARRAY = 0x8892, ELEMENTS = 0x8893, STATIC_DRAW = 0x88E4, STREAM_DRAW = 0x88E0, DEPTH_TEST = 0x0B71, CULL_FACE = 0x0B44, BLEND = 0x0BE2, POLYGON_OFFSET = 0x8037, SCISSOR = 0x0C11,
            ONE = 1, ZERO = 0, SRC_ALPHA = 0x0302, ONE_MINUS_SRC_ALPHA = 0x0303, DST_COLOR = 0x0306, FRONT = 0x0404, BACK = 0x0405, LESS = 0x0201, LEQUAL = 0x0203, ALWAYS = 0x0207, EQUAL = 0x0202,
            COLOR_BIT = 0x4000, DEPTH_BIT = 0x100, TEX2D = 0x0DE1, TEX2DA = 0x8C1A, TEX3D = 0x806F, WRAP_R = 0x8072, NEAREST = 0x2600, LINEAR = 0x2601, LINEAR_MIP = 0x2703, REPEAT = 0x2901, CLAMP = 0x812F,
            MIN = 0x2801, MAG = 0x2800, WRAP_S = 0x2802, WRAP_T = 0x2803, COMPARE_MODE = 0x884C, COMPARE_FUNC = 0x884D, COMPARE_REF = 0x884E, ANISO = 0x84FE,
            RGBA = 0x1908, RGBA8 = 0x8058, SRGB8_A8 = 0x8C43, RGBA16F = 0x881A, R11F = 0x8C3A, RGB = 0x1907, R8 = 0x8229, RED = 0x1903, DEPTH24 = 0x81A6, DEPTH16 = 0x81A5, DEPTH = 0x1902,
            FBO = 0x8D40, READ_FBO = 0x8CA8, DRAW_FBO = 0x8CA9, COLOR0 = 0x8CE0, DEPTH_ATT = 0x8D00, COMPLETE = 0x8CD5, RBO = 0x8D41, VERSION = 0x1F02, RENDERER = 0x1F01, EXTENSIONS = 0x1F03;

    /** First lines of every shader. */
    public abstract String header();
    public abstract String string(int name);

    public abstract int program(String vs, String fs);
    public abstract int uniform(int prog, String name);
    public abstract void use(int prog);
    public abstract void u1i(int l, int v);
    public abstract void u1f(int l, float v);
    public abstract void u2f(int l, float a, float b);
    public abstract void u3f(int l, float a, float b, float c);
    public abstract void u4f(int l, float a, float b, float c, float d);
    public abstract void u4fv(int l, int n, float[] v);
    public abstract void uM4(int l, int n, float[] v);

    public abstract int buffer();
    public abstract void bindBuffer(int target, int b);
    public abstract void data(int target, ByteBuffer d, int usage);
    public abstract void data(int target, FloatBuffer d, int usage);
    public abstract void deleteBuffer(int b);
    public abstract int vao();
    public abstract void bindVao(int v);
    public abstract void deleteVao(int v);
    public abstract void attrib(int i, int size, int type, boolean norm, int stride, int off);
    public abstract void attribInt(int i, int size, int type, int stride, int off);
    public abstract void enableAttrib(int i);
    public abstract void divisor(int i, int d);

    public abstract int texture();
    public abstract void deleteTexture(int t);
    public abstract void active(int unit);
    public abstract void bindTexture(int target, int t);
    public abstract void param(int target, int p, int v);
    public abstract void image2D(int target, int level, int ifmt, int w, int h, int fmt, int type, ByteBuffer d);
    public abstract void image3D(int target, int level, int ifmt, int w, int h, int n, int fmt, int type, ByteBuffer d);
    public abstract void sub3D(int target, int level, int x, int y, int z, int w, int h, int n, int fmt, int type, ByteBuffer d);
    public abstract void mipmap(int target);

    public abstract int fbo();
    public abstract void deleteFbo(int f);
    public abstract void bindFbo(int target, int f);
    public abstract void attach(int target, int att, int tex);
    public abstract int status();
    /** A framebuffer without colour outputs (shadow maps). */
    public abstract void noColor();
    public abstract int rbo();
    public abstract void deleteRbo(int r);
    public abstract void storage(int rb, int samples, int fmt, int w, int h);
    public abstract void attachRbo(int target, int att, int rb);
    public abstract void blit(int w, int h, int w2, int h2, int mask, int filter);
    /** The depth of the bound framebuffer is not needed any more (saves memory traffic on phones). */
    public abstract void dropDepth();

    public abstract void enable(int c);
    public abstract void disable(int c);
    public abstract void blend(int s, int d);
    public abstract void depthFunc(int f);
    public abstract void depthMask(boolean b);
    public abstract void colorMask(boolean b);
    public abstract void cull(int f);
    public abstract void offset(float a, float b);
    public abstract void viewport(int x, int y, int w, int h);
    public abstract void scissor(int x, int y, int w, int h);
    public abstract void clearColor(float r, float g, float b, float a);
    public abstract void clear(int m);
    public abstract void drawArrays(int m, int first, int n);
    public abstract void drawArraysInst(int m, int first, int n, int inst);
    public abstract void drawElements(int m, int n, int type, int off);
    public abstract void drawElementsInst(int m, int n, int type, int off, int inst);
    public abstract int error();
    public abstract void read(int x, int y, int w, int h, ByteBuffer d);
    public abstract void finish();
}
