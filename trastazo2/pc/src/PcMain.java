import java.io.*;
import java.nio.ByteBuffer;
import juego.Juego;
import org.lwjgl.glfw.*;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;
import wallop.Entrada;
import wallop.Plataforma;
import wallop.gfx.GL;
import static org.lwjgl.glfw.GLFW.*;

/** Trastazo 2 in a window: OpenGL 3.3, keyboard, mouse and gamepad. */
public final class PcMain {
    private final Juego j; private final long v; private final int[] a = new int[1], b = new int[1]; private boolean presa, fuera; private double ux, uy; private boolean completa; private int wx, wy, ww = 1280, wh = 720;
    private final int[] mando = new int[17]; private final GLFWGamepadState gp = GLFWGamepadState.create(); private final boolean[] palo = new boolean[4];

    public static void main(String[] args) { javax.imageio.ImageIO.setUseCache(false);   // pictures are read in memory, without a temporary file each
       
        File casa = null;
        try { Plataforma.p = new PlataformaPc(); casa = Plataforma.p.home(); new PcMain(args).corre(); System.exit(0); }
        catch (Throwable e) {
            StringWriter s = new StringWriter(); e.printStackTrace(new PrintWriter(s)); System.err.println(s);
            if (casa != null) try (Writer w = new OutputStreamWriter(new FileOutputStream(new File(casa, "error.txt")), "UTF-8")) { w.write(Plataforma.p.device() + "\n" + s); } catch (IOException x) { }
            String que = e instanceof SinGl ? e.getMessage() : "Trastazo 2 se ha cerrado por un error.\n" + e + (casa == null ? "" : "\n\nLos detalles están en " + new File(casa, "error.txt"));
            try { if (!java.awt.GraphicsEnvironment.isHeadless() && System.getProperty("os.name").toLowerCase().indexOf("mac") < 0) javax.swing.JOptionPane.showMessageDialog(null, que, "Trastazo 2", javax.swing.JOptionPane.ERROR_MESSAGE); else System.err.println(que); } catch (Throwable x) { }
            System.exit(1);
        }
    }
    private static final class SinGl extends RuntimeException { SinGl(String s) { super(s); } }

    private PcMain(String[] args) {
        GLFWErrorCallback.createPrint(System.err).set(); if (!glfwInit()) throw new SinGl("No se ha podido abrir la ventana.");
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3); glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3); glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE); glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE); glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE); glfwWindowHint(GLFW_DEPTH_BITS, 0); glfwWindowHint(GLFW_STENCIL_BITS, 0); glfwWindowHint(GLFW_SCALE_TO_MONITOR, GLFW_TRUE);
        v = glfwCreateWindow(ww, wh, "Trastazo 2", 0, 0); if (v == 0) throw new SinGl("Tu tarjeta gráfica (o su controlador) no tiene OpenGL 3.3.\nActualiza los controladores de vídeo y vuelve a probar.");
        glfwSetWindowSizeLimits(v, 640, 360, GLFW_DONT_CARE, GLFW_DONT_CARE); glfwMakeContextCurrent(v); org.lwjgl.opengl.GL.createCapabilities(); GL.gl = new GLPc(); glfwSwapInterval(1); icono();
        GLFWVidMode vm = glfwGetVideoMode(glfwGetPrimaryMonitor()); if (vm != null) { glfwGetWindowSize(v, a, b); if (a[0] > vm.width() || b[0] > vm.height() - 60) { glfwSetWindowSize(v, Math.min(a[0], vm.width() * 9 / 10), Math.min(b[0], vm.height() * 85 / 100)); glfwGetWindowSize(v, a, b); } glfwSetWindowPos(v, Math.max(0, (vm.width() - a[0]) / 2), Math.max(30, (vm.height() - b[0]) / 2)); }
        j = new Juego(); teclado(); raton(); for (String s : args) if (s.equals("-completa")) completa(true); glfwShowWindow(v); glfwFocusWindow(v);
    }

    private void corre() {
        SonidoPc son = new SonidoPc(); son.abre(j.son.m); j.inicia(); int w = 0, h = 0; double t = glfwGetTime();
        while (!glfwWindowShouldClose(v) && !j.salir) {
            glfwPollEvents(); glfwGetFramebufferSize(v, a, b); if (a[0] <= 0 || b[0] <= 0 || glfwGetWindowAttrib(v, GLFW_ICONIFIED) == GLFW_TRUE) { duerme(50); t = glfwGetTime(); continue; }
            if (a[0] != w || b[0] != h) { w = a[0]; h = b[0]; j.tamano(w, h, 0); } captura(); mandos(); double n = glfwGetTime(); float dt = (float) (n - t); t = n; j.cuadro(dt); glfwSwapBuffers(v); if (glfwGetWindowAttrib(v, GLFW_FOCUSED) == GLFW_FALSE) duerme(15);
        }
        j.pausa(); son.cierra(); glfwDestroyWindow(v); glfwTerminate();
    }
    private static void duerme(int ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { } }

    /** The mouse belongs to the camera while filming, and to the menus the rest of the time. */
    private void captura() {
        boolean q = j.quiereRaton() && glfwGetWindowAttrib(v, GLFW_FOCUSED) == GLFW_TRUE; if (q == presa) return; presa = q; j.in.raton = q; glfwSetInputMode(v, GLFW_CURSOR, q ? GLFW_CURSOR_DISABLED : GLFW_CURSOR_NORMAL); if (q && glfwRawMouseMotionSupported()) glfwSetInputMode(v, GLFW_RAW_MOUSE_MOTION, GLFW_TRUE); fuera = true;
        if (!q) { glfwGetWindowSize(v, a, b); glfwSetCursorPos(v, a[0] / 2.0, b[0] / 2.0); j.in.echa(Entrada.SUELTA, Entrada.K_GOLPE, 0, 0); j.in.echa(Entrada.SUELTA, Entrada.K_COGE, 0, 0); } else j.in.echa(Entrada.ARRIBA, 0, 0, 0);
    }
    private void raton() {
        glfwSetCursorPosCallback(v, new GLFWCursorPosCallback() { public void invoke(long z, double x, double y) { if (presa) { if (!fuera) j.in.echa(Entrada.RATON, 0, (float) (x - ux), (float) (y - uy)); } else j.in.echa(Entrada.MUEVE, 0, pix(x, true), pix(y, false)); fuera = false; ux = x; uy = y; } });
        glfwSetMouseButtonCallback(v, new GLFWMouseButtonCallback() { public void invoke(long z, int k, int e, int m) {
            boolean s = e == GLFW_PRESS; if (presa) { int q = k == 0 ? Entrada.K_GOLPE : (k == 1 ? Entrada.K_COGE : (k == 2 ? Entrada.K_TRAS : 0)); if (q > 0) tecla(q, s); return; } if (k != 0) return;
            double[] x = new double[1], y = new double[1]; glfwGetCursorPos(v, x, y); j.in.echa(s ? Entrada.ABAJO : Entrada.ARRIBA, 0, pix(x[0], true), pix(y[0], false)); } });
        glfwSetScrollCallback(v, new GLFWScrollCallback() { public void invoke(long z, double x, double y) { j.in.echa(Entrada.RUEDA, 0, 0, (float) y); } });
    }
    /** Window units to pixels (they differ on some screens). */
    private float pix(double x, boolean h) { int[] w = new int[1], g = new int[1], fw = new int[1], fh = new int[1]; glfwGetWindowSize(v, w, g); glfwGetFramebufferSize(v, fw, fh); return (float) (x * (h ? fw[0] / (double) Math.max(1, w[0]) : fh[0] / (double) Math.max(1, g[0]))); }
    private void tecla(int k, boolean s) { j.in.echa(s ? Entrada.TECLA : Entrada.SUELTA, k, 0, 0); }

    private void teclado() {
        glfwSetKeyCallback(v, new GLFWKeyCallback() { public void invoke(long z, int k, int sc, int e, int m) {
            if (e != GLFW_RELEASE && (k == GLFW_KEY_BACKSPACE || k == GLFW_KEY_ENTER || k == GLFW_KEY_KP_ENTER)) j.in.echa(Entrada.LETRA, k == GLFW_KEY_BACKSPACE ? 8 : 13, 0, 0); if (e == GLFW_REPEAT) return; boolean s = e == GLFW_PRESS; if (s && (k == GLFW_KEY_F11 || k == GLFW_KEY_ENTER && (m & GLFW_MOD_ALT) != 0)) { completa(!completa); return; } int q = 0;
            switch (k) {
                case GLFW_KEY_A: case GLFW_KEY_LEFT: q = Entrada.K_IZQ; break; case GLFW_KEY_D: case GLFW_KEY_RIGHT: q = Entrada.K_DER; break; case GLFW_KEY_W: case GLFW_KEY_UP: q = Entrada.K_ARR; break; case GLFW_KEY_S: case GLFW_KEY_DOWN: q = Entrada.K_ABA; break;
                case GLFW_KEY_SPACE: q = Entrada.K_SALTO; break; case GLFW_KEY_Q: q = Entrada.K_TRAS; break; case GLFW_KEY_J: q = Entrada.K_GOLPE; break; case GLFW_KEY_K: q = Entrada.K_COGE; break; case GLFW_KEY_E: q = Entrada.K_USA; break; case GLFW_KEY_LEFT_SHIFT: case GLFW_KEY_RIGHT_SHIFT: q = Entrada.K_LENTO; break;
                case GLFW_KEY_R: q = Entrada.K_REP; break; case GLFW_KEY_ESCAPE: q = Entrada.K_PAUSA; break; case GLFW_KEY_TAB: q = Entrada.K_CAT; break; case GLFW_KEY_ENTER: case GLFW_KEY_KP_ENTER: q = Entrada.K_OK; break; case GLFW_KEY_F3: q = Entrada.K_FPS; break; default: }
            if (q > 0) tecla(q, s); } });
        glfwSetCharCallback(v, new GLFWCharCallback() { public void invoke(long z, int c) { j.in.echa(Entrada.LETRA, c, 0, 0); } });
        glfwSetWindowFocusCallback(v, new GLFWWindowFocusCallback() { public void invoke(long z, boolean f) { if (!f) j.pausa(); } });
    }
    private void completa(boolean c) {
        completa = c; long m = glfwGetPrimaryMonitor(); GLFWVidMode vm = glfwGetVideoMode(m); if (vm == null) return; if (c) { glfwGetWindowPos(v, a, b); wx = a[0]; wy = b[0]; glfwGetWindowSize(v, a, b); ww = a[0]; wh = b[0]; glfwSetWindowMonitor(v, m, 0, 0, vm.width(), vm.height(), vm.refreshRate()); } else glfwSetWindowMonitor(v, 0, wx, Math.max(30, wy), ww, wh, GLFW_DONT_CARE); glfwSwapInterval(1); fuera = true;
    }

    /** Gamepad: left stick moves, right stick looks. A jump, B smash, X punch, Y use, RB grab, LB slow motion, Start pause, Back cut. */
    private void mandos() {
        if (!glfwJoystickIsGamepad(GLFW_JOYSTICK_1) || !glfwGetGamepadState(GLFW_JOYSTICK_1, gp)) return;
        int[] q = {Entrada.K_SALTO, Entrada.K_TRAS, Entrada.K_GOLPE, Entrada.K_USA, Entrada.K_LENTO, Entrada.K_COGE, Entrada.K_REP, Entrada.K_PAUSA}; for (int i = 0; i < q.length; i++) { int s = gp.buttons(i); if (s != mando[i]) { mando[i] = s; tecla(q[i], s == GLFW_PRESS); } }
        float x = gp.axes(0), y = gp.axes(1); boolean[] p = {x < -.4f, x > .4f, y < -.4f, y > .4f}; for (int i = 0; i < 4; i++) if (p[i] != palo[i]) { palo[i] = p[i]; tecla(Entrada.K_IZQ + i, p[i]); }
        float rx = gp.axes(2), ry = gp.axes(3); if (presa && rx * rx + ry * ry > .03f) j.in.echa(Entrada.RATON, 0, rx * Math.abs(rx) * 14, ry * Math.abs(ry) * 10);
    }
    private void icono() {
        try (InputStream in = PcMain.class.getResourceAsStream("/icono.png"); MemoryStack s = MemoryStack.stackPush()) {
            if (in == null) return; java.awt.image.BufferedImage m = javax.imageio.ImageIO.read(in); int n = m.getWidth(); ByteBuffer d = org.lwjgl.BufferUtils.createByteBuffer(n * n * 4); for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int c = m.getRGB(x, y); d.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24)); } d.flip(); GLFWImage.Buffer g = GLFWImage.malloc(1, s); g.position(0).width(n).height(n).pixels(d); glfwSetWindowIcon(v, g);
        } catch (Exception e) { }
    }
}
