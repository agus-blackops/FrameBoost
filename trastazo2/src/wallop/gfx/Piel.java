package wallop.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import wallop.Plataforma;

/** A character's skinned mesh (made by tools/personajes.py). */
public final class Piel {
    public final String name;
    int count, solid, vao, bv, bi;
    /** The simple version, for people far away: after the good one. */
    int count2, solid2;
    private ByteBuffer v, ix; private int nv;
    public Piel(String n) { name = n; }

    void load() {
        ByteBuffer b = ByteBuffer.wrap(Plataforma.p.bytes("char/" + name + ".wch")).order(ByteOrder.LITTLE_ENDIAN);
        b.getInt(); nv = b.getInt(); count = b.getInt(); solid = b.getInt(); count2 = b.getInt(); solid2 = b.getInt();
        byte[] a = new byte[nv * 24]; b.get(a); v = ByteBuffer.allocateDirect(a.length).order(ByteOrder.nativeOrder()); v.put(a); v.flip();
        a = new byte[(count + count2) * 2]; b.get(a); ix = ByteBuffer.allocateDirect(a.length).order(ByteOrder.nativeOrder()); ix.put(a); ix.flip();
    }
    void upload() {
        if (v == null) load(); trozos.clear();
        GL g = GL.gl;
        vao = g.vao(); g.bindVao(vao); bv = g.buffer(); g.bindBuffer(GL.ARRAY, bv); g.data(GL.ARRAY, v, GL.STATIC_DRAW);
        atributos(g);
        bi = g.buffer(); g.bindBuffer(GL.ELEMENTS, bi); g.data(GL.ELEMENTS, ix, GL.STATIC_DRAW);
        g.bindVao(0);
        v = ix = null;
    }

    private static void atributos(GL g) { g.attrib(0, 4, GL.SHORT, false, 24, 0); g.attrib(1, 4, GL.BYTE, true, 24, 8); g.attrib(2, 4, GL.UBYTE, false, 24, 12); g.attrib(3, 4, GL.UBYTE, true, 24, 16); g.attrib(4, 4, GL.UBYTE, false, 24, 20); for (int i = 0; i < 5; i++) g.enableAttrib(i); }
    /** Only the triangles that hang from some bones: a loose arm does not need to draw a whole person. */
    static final class Trozo { int vao, solid, count, solid2, count2; }
    private final java.util.HashMap<Integer, Trozo> trozos = new java.util.HashMap<>();
    Trozo trozo(int bones) {
        Trozo t = trozos.get(bones); if (t != null) return t; ByteBuffer b = ByteBuffer.wrap(Plataforma.p.bytes("char/" + name + ".wch")).order(ByteOrder.LITTLE_ENDIAN); int n = b.getInt(4), i0 = 24 + n * 24, tot = count + count2; boolean[] si = new boolean[n];
        for (int i = 0; i < n; i++) for (int k = 0; k < 4; k++) if (b.get(24 + i * 24 + 16 + k) != 0 && (bones >> (b.get(24 + i * 24 + 12 + k) & 255) & 1) != 0) si[i] = true;
        ByteBuffer o = ByteBuffer.allocateDirect(tot * 2).order(ByteOrder.nativeOrder()); t = new Trozo(); int c = 0; for (int i = 0; i < tot; i += 3) { if (i == solid) t.solid = c; if (i == count) t.count = c; if (i == count + solid2) t.solid2 = c - t.count; int x = b.getShort(i0 + i * 2) & 65535, y = b.getShort(i0 + i * 2 + 2) & 65535, z = b.getShort(i0 + i * 2 + 4) & 65535; if (!si[x] && !si[y] && !si[z]) continue; o.putShort((short) x).putShort((short) y).putShort((short) z); c += 3; }
        if (solid >= count) t.solid = count2 == 0 ? c : t.count; if (count2 == 0) t.count = c; t.count2 = c - t.count; if (solid2 >= count2) t.solid2 = t.count2; o.flip();
        GL g = GL.gl; t.vao = g.vao(); g.bindVao(t.vao); g.bindBuffer(GL.ARRAY, bv); atributos(g); int e = g.buffer(); g.bindBuffer(GL.ELEMENTS, e); g.data(GL.ELEMENTS, o, GL.STATIC_DRAW); g.bindVao(0); trozos.put(bones, t); return t;
    }

    /** One character to draw this frame. */
    public static final class Dibujo {
        public Piel piel; public boolean oculto;
        /** When it is a loose piece, the bones it has (as bits); 0 = a whole person. */
        public int solo;
        /** Always drawn with every detail. */
        public boolean principal;
        /** Things it wears over the body: they share its bones and colours. */
        public Piel[] extra;
        public final float[] bones = new float[180];       // 15 bones, 3 rows of 4
        public float[] pal = new float[48];
        { float[] f = {.80f, .52f, .10f, .16f, .62f, .64f, .68f, .16f, 1f, .33f, .03f, .16f, .10f, .34f, .07f, .16f}; System.arraycopy(f, 0, pal, 32, 16); }          // the last four are the same for everybody: gold, steel, orange, green
        /** How the air moves what hangs (metres), worked out by the renderer from how it moves. */
        final float[] viento = new float[3]; float ax, ay, az, at = -9;
        /** blink, mouth, smile, brow (anger +, fear -) / brows up, wide eyes, look x, look y. */
        public final float[] face = new float[8];
        /** How closed each hand is (-1: whatever fits what it is doing), left and right. */
        public final float[] agarra = {-1, -1};
        final float[] dedos = {.3f, 0, .3f, 0}; float correr;
        /** For each bone, dirt and bruises (the part after the point) and blood (0 to 4); the last one, how green it is. */
        public final float[] dmg = new float[16];
        public final float[] tint = {0.10f, 0.08f, 0.07f, 0.8f};
        public int pattern;
        public float x, y, z, r = 1.3f;
    }
}
