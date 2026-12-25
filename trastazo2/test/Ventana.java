import java.awt.*;
import java.awt.event.*;
import java.io.File;

/** Drives the real PC window from outside, like a person would: mouse and keys through X (test/ventana.sh). */
public class Ventana {
    static Robot r; static String dir;
    static void foto(String n) throws Exception { javax.imageio.ImageIO.write(r.createScreenCapture(new Rectangle(Toolkit.getDefaultToolkit().getScreenSize())), "png", new File(dir, n + ".png")); }
    static void clic(int x, int y, int b) throws Exception { r.mouseMove(x, y); Thread.sleep(500); r.mousePress(b); Thread.sleep(350); r.mouseRelease(b); Thread.sleep(500); }
    static void tecla(int k, int ms) throws Exception { r.keyPress(k); Thread.sleep(ms); r.keyRelease(k); Thread.sleep(300); }
    /** Waits for the title: its first button is yellow. */
    static void espera(int x, int y) throws Exception { long t = System.nanoTime(); while (System.nanoTime() - t < 60e9) { Color c = r.getPixelColor(x + 100, y + 303); if (c.getRed() > 200 && c.getGreen() > 130 && c.getGreen() < 215 && c.getBlue() < 90) break; Thread.sleep(250); } System.out.printf("menu a los %.1f s%n", (System.nanoTime() - t) / 1e9); Thread.sleep(2500); }
    public static void main(String[] a) throws Exception {
        dir = a[0]; r = new Robot(); int L = InputEvent.BUTTON1_DOWN_MASK, R = InputEvent.BUTTON3_DOWN_MASK; Dimension d = Toolkit.getDefaultToolkit().getScreenSize(); int x = (d.width - 1280) / 2, y = Math.max(30, (d.height - 720) / 2);
        if (a.length > 1 && a[1].equals("valle")) { espera(x, y); clic(x + 225, y + 440, L); Thread.sleep(2500); foto("z1"); clic(x + 200, y + 287, L); Thread.sleep(2500); foto("aviso"); clic(x + 450, y + 541, L); Thread.sleep(9000); foto("z2"); r.keyPress(KeyEvent.VK_W); Thread.sleep(6000); foto("z3"); r.keyRelease(KeyEvent.VK_W); clic(x + 640, y + 300, L); Thread.sleep(1500); tecla(KeyEvent.VK_TAB, 300); Thread.sleep(1500); foto("z4"); return; }
        if (a.length > 1) { estudio(x, y, L); return; }
        espera(x, y); foto("v1"); clic(x + 225, y + 310, L); Thread.sleep(2000); foto("v2"); clic(x + 145, y + 350, L); Thread.sleep(2500); foto("v3");
        clic(x + 700, y + 240, L); Thread.sleep(4500); foto("v4"); tecla(KeyEvent.VK_SPACE, 400); Thread.sleep(3500); foto("v5"); r.keyPress(KeyEvent.VK_W); Thread.sleep(2500); for (int i = 0; i < 6; i++) { Point p = MouseInfo.getPointerInfo().getLocation(); r.mouseMove(p.x + 60, p.y); Thread.sleep(120); } r.keyRelease(KeyEvent.VK_W); foto("v6");
        tecla(KeyEvent.VK_Q, 300); Thread.sleep(1500); foto("v7"); tecla(KeyEvent.VK_ESCAPE, 300); Thread.sleep(1500); foto("v8"); tecla(KeyEvent.VK_F11, 200); Thread.sleep(2500); foto("v9"); tecla(KeyEvent.VK_ESCAPE, 300); Thread.sleep(1000); tecla(KeyEvent.VK_R, 300); Thread.sleep(5000); foto("v10");
    }
    /** With a film already released: dresses the star, types its name with the keyboard, watches the film and saves the poster. */
    static void estudio(int x, int y, int L) throws Exception {
        espera(x, y); foto("e1"); clic(x + 225, y + 382, L); Thread.sleep(1500); clic(x + 1130, y + 66, L); clic(x + 975, y + 420, L); Thread.sleep(1200); foto("e2");
        clic(x + 258, y + 671, L); Thread.sleep(800); for (int i = 0; i < 12; i++) tecla(KeyEvent.VK_BACK_SPACE, 60); r.keyPress(KeyEvent.VK_SHIFT); tecla(KeyEvent.VK_P, 60); r.keyRelease(KeyEvent.VK_SHIFT); for (int k : new int[]{KeyEvent.VK_A, KeyEvent.VK_C, KeyEvent.VK_A}) tecla(k, 60); foto("e3"); tecla(KeyEvent.VK_ENTER, 100); Thread.sleep(600); foto("e4");
        clic(x + 1126, y + 655, L); Thread.sleep(1500); clic(x + 225, y + 303, L); Thread.sleep(1500); foto("e5"); clic(x + 145, y + 350, L); Thread.sleep(2000); foto("e6"); clic(x + 220, y + 630, L); Thread.sleep(9000); foto("e7"); Thread.sleep(8000); foto("e8");
        tecla(KeyEvent.VK_ESCAPE, 200); Thread.sleep(3000); foto("e9"); clic(x + 390, y + 676, L); Thread.sleep(2500); foto("e10");
    }
}
