package wallop;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/** Pictures made by the game: writes them as PNG and reads back its own (24 bits, one filter), the same on every machine. */
public final class Png {
    private Png() { }
    private static final byte[] FIRMA = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
    /** rgba: rows from the bottom up, as OpenGL gives them; the opacity is ignored. */
    public static byte[] escribe(byte[] rgba, int w, int h) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream(w * h * 2); DataOutputStream o = new DataOutputStream(b); o.write(FIRMA); ByteArrayOutputStream c = new ByteArrayOutputStream(); DataOutputStream d = new DataOutputStream(c); d.writeInt(w); d.writeInt(h); d.write(new byte[]{8, 2, 0, 0, 0}); trozo(o, "IHDR", c.toByteArray());
        c = new ByteArrayOutputStream(w * h); Deflater df = new Deflater(6); DeflaterOutputStream z = new DeflaterOutputStream(c, df, 1 << 16); byte[] f = new byte[1 + w * 3];
        for (int y = h - 1; y >= 0; y--) { f[0] = 1; int p = y * w * 4, pr = 0, pg = 0, pb = 0; for (int x = 0; x < w; x++, p += 4) { int r = rgba[p], g = rgba[p + 1], l = rgba[p + 2]; f[1 + x * 3] = (byte) (r - pr); f[2 + x * 3] = (byte) (g - pg); f[3 + x * 3] = (byte) (l - pb); pr = r; pg = g; pb = l; } z.write(f); }
        z.close(); df.end(); trozo(o, "IDAT", c.toByteArray()); trozo(o, "IEND", new byte[0]); return b.toByteArray();
    }
    private static void trozo(DataOutputStream o, String t, byte[] d) throws IOException { byte[] n = t.getBytes("ISO-8859-1"); CRC32 c = new CRC32(); c.update(n); c.update(d); o.writeInt(d.length); o.write(n); o.write(d); o.writeInt((int) c.getValue()); }
    /** Only pictures written by escribe. */
    public static Plataforma.Imagen lee(byte[] b) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(b)); byte[] f = new byte[8]; in.readFully(f); if (!java.util.Arrays.equals(f, FIRMA)) throw new IOException("no es PNG"); Plataforma.Imagen m = new Plataforma.Imagen();
        while (true) {
            int n = in.readInt(); byte[] t = new byte[4]; in.readFully(t); if (n < 0 || n > b.length) throw new IOException("PNG dañado"); byte[] d = new byte[n]; in.readFully(d); in.readInt(); String s = new String(t, "ISO-8859-1");
            if (s.equals("IHDR")) { DataInputStream i = new DataInputStream(new ByteArrayInputStream(d)); m.w = i.readInt(); m.h = i.readInt(); if (m.w < 1 || m.h < 1 || m.w > 4096 || m.h > 4096 || i.readByte() != 8 || i.readByte() != 2) throw new IOException("PNG de otro tipo"); }
            else if (s.equals("IDAT")) { m.argb = new int[m.w * m.h]; DataInputStream z = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(d))); byte[] r = new byte[1 + m.w * 3]; for (int y = 0; y < m.h; y++) { z.readFully(r); if (r[0] != 1) throw new IOException("filtro " + r[0]); int pr = 0, pg = 0, pb = 0; for (int x = 0; x < m.w; x++) { pr = pr + r[1 + x * 3] & 255; pg = pg + r[2 + x * 3] & 255; pb = pb + r[3 + x * 3] & 255; m.argb[y * m.w + x] = 0xFF000000 | pr << 16 | pg << 8 | pb; } } return m; }
            else if (s.equals("IEND")) throw new IOException("PNG vacío");
        }
    }
}
