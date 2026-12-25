package juego;

import java.util.ArrayList;
import wallop.gfx.Chapa;
import wallop.gfx.MallaPanel;
import wallop.gfx.Mesh;
import wallop.phys.Panel;

/** A shape that did not exist until something was broken. It is kept as a few bytes, which also go into the film cans, and only becomes a mesh when it has to be drawn. */
final class Geo {
    final byte[] b; private Mesh m; private int visto;
    private static int reloj; private static final ArrayList<Geo> vivas = new ArrayList<>();
    Geo(byte[] b) { this.b = b; }
    Mesh malla() { visto = reloj; if (m == null) { m = b[0] == 'P' || b[0] == 'N' ? MallaPanel.haz(Panel.lee(b)) : chapa(); vivas.add(this); } return m; }
    /** Sheet metal: a panel of the car, or a box or a cylinder (t: see Chapa.solido), with the blows that have reached it. */
    static Geo chapa(char tipo, int panel, int mat, float[] t, float[] d) { java.nio.ByteBuffer o = java.nio.ByteBuffer.allocate(5 + (t == null ? 0 : 44) + d.length * 4); o.put((byte) tipo).put((byte) panel).put((byte) mat).putShort((short) d.length); if (t != null) for (float f : t) o.putFloat(f); for (float f : d) o.putFloat(f); return new Geo(o.array()); }
    private Mesh chapa() { java.nio.ByteBuffer o = java.nio.ByteBuffer.wrap(b); int k = o.get(), id = o.get(), mat = o.get(); float[] d = new float[o.getShort()], t = new float[k == 'C' ? 0 : 11]; for (int i = 0; i < t.length; i++) t[i] = o.getFloat(); for (int i = 0; i < d.length; i++) d[i] = o.getFloat(); return k == 'C' ? Chapa.panel(id, d, mat) : Chapa.solido(k == 'Y', t, d, mat); }
    /** Once per picture: what has not been seen for a while gives its memory back (it can be made again). */
    static void barre() { if (++reloj % 90 != 0) return; for (int i = vivas.size() - 1; i >= 0; i--) { Geo g = vivas.get(i); if (reloj - g.visto > 180) { g.m.libera(); g.m = null; vivas.remove(i); } } }
    static int cuantas() { return vivas.size(); }
}
