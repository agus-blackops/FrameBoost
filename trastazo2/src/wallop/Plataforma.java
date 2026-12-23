package wallop;

/** What the engine needs from the machine it runs on. */
public abstract class Plataforma {
    public static Plataforma p;

    public static final class Imagen { public int w, h; public int[] argb; }

    public abstract java.io.InputStream open(String asset) throws java.io.IOException;
    public abstract Imagen image(String asset);
    /** Folder for settings and progress. */
    public abstract java.io.File home();
    public abstract String device();
    public void vibrate(int ms) { }
    /** Leaves a picture where the player keeps theirs. Says where, or null when it could not. */
    public String guardaImagen(String nombre, byte[] png) { return null; }
    public boolean touch() { return false; }

    public byte[] bytes(String asset) {
        try (java.io.InputStream in = open(asset)) {
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); byte[] b = new byte[65536];
            for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
            return o.toByteArray();
        } catch (java.io.IOException e) { throw new RuntimeException("falta el recurso " + asset, e); }
    }
}
