import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import wallop.Plataforma;

/** Files, images and settings folder on a computer. Assets come from the jar, or from assets/ when running from source. */
public class PlataformaPc extends Plataforma {
    public InputStream open(String a) throws IOException {
        InputStream in = PlataformaPc.class.getResourceAsStream("/assets/" + a);
        return in != null ? new BufferedInputStream(in) : new BufferedInputStream(new FileInputStream("assets/" + a));
    }
    public Imagen image(String a) {
        try (InputStream in = open(a)) {
            BufferedImage b = ImageIO.read(in); Imagen m = new Imagen(); m.w = b.getWidth(); m.h = b.getHeight();
            if (b.getType() == BufferedImage.TYPE_BYTE_GRAY) {      // getRGB would apply a gamma curve to grey images
                m.argb = new int[m.w * m.h]; int[] s = b.getRaster().getSamples(0, 0, m.w, m.h, 0, (int[]) null);
                for (int i = 0; i < s.length; i++) m.argb[i] = 0xFF000000 | s[i] << 16 | s[i] << 8 | s[i];
            } else m.argb = b.getRGB(0, 0, m.w, m.h, null, 0, m.w);
            return m;
        } catch (IOException e) { throw new RuntimeException("no se pudo leer " + a, e); }
    }
    public File home() {
        String w = System.getenv("APPDATA"); File f = w != null ? new File(w, "Trastazo2") : new File(System.getProperty("user.home"), ".trastazo2");
        f.mkdirs(); return f;
    }
    /** The pictures folder of the system, or the game's own if there is none. */
    public String guardaImagen(String n, byte[] png) {
        File c = null, u = new File(System.getProperty("user.home")); for (String s : new String[]{"Pictures", "Imágenes", "OneDrive/Pictures", "OneDrive/Imágenes"}) if (new File(u, s).isDirectory()) { c = new File(u, s); break; } c = new File(c == null ? home() : c, "Trastazo 2"); c.mkdirs(); File f = new File(c, n + ".png"); for (int i = 2; f.exists(); i++) f = new File(c, n + " (" + i + ").png");
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(png); return f.getPath(); } catch (IOException e) { return null; }
    }
    public String device() { return System.getProperty("os.name") + " · Java " + System.getProperty("java.version"); }
}
