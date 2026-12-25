import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.*;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengles.GLES;
import org.lwjgl.opengles.GLES30;
import org.lwjgl.system.MemoryStack;
import wallop.Plataforma;
import wallop.gfx.*;
import static org.lwjgl.egl.EGL10.*;
import static org.lwjgl.egl.EGL14.*;

/** A real OpenGL ES context without a screen (Mesa, by software) that saves what it draws as PNG. */
public class Sin {
    static int W, H, fbo;
    static void open(int w, int h) {
        W = w; H = h; Plataforma.p = new PlataformaPc() { public File home() { File f = new File("build/casa"); f.mkdirs(); return f; } };
        long d = eglGetDisplay(EGL_DEFAULT_DISPLAY);
        try (MemoryStack s = MemoryStack.stackPush()) {
            if (!eglInitialize(d, s.mallocInt(1), s.mallocInt(1))) throw new RuntimeException("egl");
            if (Boolean.getBoolean("pc")) { pc(d, s); return; }        // the OpenGL 3.3 of the PC version, instead of the one of the phones
            eglBindAPI(EGL_OPENGL_ES_API);
            PointerBuffer c = s.mallocPointer(1); IntBuffer n = s.mallocInt(1); eglChooseConfig(d, s.ints(EGL_SURFACE_TYPE, 0, EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT, EGL_NONE), c, n);
            long x = eglCreateContext(d, c.get(0), EGL_NO_CONTEXT, s.ints(EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE)); if (!eglMakeCurrent(d, EGL_NO_SURFACE, EGL_NO_SURFACE, x)) throw new RuntimeException("current");
        }
        GLES.createCapabilities(); GL.gl = Boolean.getBoolean("android") ? com.frameboost.trastazo2.Abre.gl() : new GLEs(); fbo = GLES30.glGenFramebuffers(); int t = GLES30.glGenTextures();
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t); GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, W, H, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo); GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, t, 0);
    }
    private static void pc(long d, MemoryStack s) {
        eglBindAPI(EGL_OPENGL_API); PointerBuffer c = s.mallocPointer(1); IntBuffer n = s.mallocInt(1); eglChooseConfig(d, s.ints(EGL_SURFACE_TYPE, 0, EGL_RENDERABLE_TYPE, EGL_OPENGL_BIT, EGL_NONE), c, n); long x = eglCreateContext(d, c.get(0), EGL_NO_CONTEXT, s.ints(0x3098, 3, 0x30FB, 3, 0x30FD, 1, EGL_NONE)); if (!eglMakeCurrent(d, EGL_NO_SURFACE, EGL_NO_SURFACE, x)) throw new RuntimeException("current");
        org.lwjgl.opengl.GL.createCapabilities(); GL.gl = new GLPc(); fbo = org.lwjgl.opengl.GL33C.glGenFramebuffers(); int t = org.lwjgl.opengl.GL33C.glGenTextures(); org.lwjgl.opengl.GL33C.glBindTexture(0x0DE1, t); org.lwjgl.opengl.GL33C.glTexImage2D(0x0DE1, 0, 0x8058, W, H, 0, 0x1908, 0x1401, (ByteBuffer) null); org.lwjgl.opengl.GL33C.glBindFramebuffer(0x8D40, fbo); org.lwjgl.opengl.GL33C.glFramebufferTexture2D(0x8D40, 0x8CE0, 0x0DE1, t, 0); System.out.println("OpenGL " + org.lwjgl.opengl.GL33C.glGetString(0x1F02));
    }
    static BufferedImage grab() {
        ByteBuffer b = ByteBuffer.allocateDirect(W * H * 4).order(ByteOrder.nativeOrder()); if (Boolean.getBoolean("pc")) { org.lwjgl.opengl.GL33C.glBindFramebuffer(0x8D40, fbo); org.lwjgl.opengl.GL33C.glReadPixels(0, 0, W, H, 0x1908, 0x1401, b); } else { GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo); GLES30.glReadPixels(0, 0, W, H, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, b); }
        BufferedImage m = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int i = ((H - 1 - y) * W + x) * 4; m.setRGB(x, y, (b.get(i) & 255) << 16 | (b.get(i + 1) & 255) << 8 | b.get(i + 2) & 255); }
        return m;
    }
    static void save(String f) { try { File o = new File(f); if (o.getParentFile() != null) o.getParentFile().mkdirs(); javax.imageio.ImageIO.write(grab(), "png", o); System.out.println("-> " + f); } catch (Exception e) { throw new RuntimeException(e); } }
}
