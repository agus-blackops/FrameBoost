package juego;

import java.util.ArrayList;
import wallop.gfx.MallaPanel;
import wallop.gfx.Mesh;
import wallop.phys.Panel;

/** A shape that did not exist until something was broken. It is kept as a few bytes, which also go into the film cans, and only becomes a mesh when it has to be drawn. */
final class Geo {
    final byte[] b; private Mesh m; private int visto;
    private static int reloj; private static final ArrayList<Geo> vivas = new ArrayList<>();
    Geo(byte[] b) { this.b = b; }
    Mesh malla() { visto = reloj; if (m == null) { m = MallaPanel.haz(Panel.lee(b)); vivas.add(this); } return m; }
    /** Once per picture: what has not been seen for a while gives its memory back (it can be made again). */
    static void barre() { if (++reloj % 90 != 0) return; for (int i = vivas.size() - 1; i >= 0; i--) { Geo g = vivas.get(i); if (reloj - g.visto > 180) { g.m.libera(); g.m = null; vivas.remove(i); } } }
    static int cuantas() { return vivas.size(); }
}
