package wallop.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;

/** Triangles on the GPU for instanced drawing. Vertices: position, normal, bevel direction, texture coordinates. */
public final class Mesh {
    public final String name;
    public final boolean box, wrap;             // box: 9-slice bevels; wrap: the texture goes around (cylinders, spheres)
    public final float radius;                  // of the unit mesh
    public int count;
    int vao, vbo, ibo;
    private float[] v; private short[] ix;
    public final int id;
    /** Every mesh by its id; the gaps are ids waiting to be used again. */
    public static final ArrayList<Mesh> all = new ArrayList<>(); private static final ArrayList<Integer> libres = new ArrayList<>();
    /** Made while playing (a broken wall, a dented door): in metres, with the texture already laid on it. cajas: boxes that stand for it when the light is worked out (centre and half size). */
    public final boolean suelta; public final float[] cajas;

    /** Vertices of a loose mesh: position, normal, {1 = the grain goes along the other axis, how much lighter it is, 0}, texture coordinates. */
    public Mesh(float[] v, int[] idx, float[] cajas) { this("~", v, idx, false, false, cajas); }
    Mesh(String name, float[] v, int[] idx, boolean box, boolean wrap) { this(name, v, idx, box, wrap, null); }
    private Mesh(String name, float[] v, int[] idx, boolean box, boolean wrap, float[] cajas) {
        this.name = name; this.v = v; this.box = box; this.wrap = wrap; this.cajas = cajas; suelta = cajas != null;
        ix = new short[idx.length];
        for (int i = 0; i < idx.length; i++) ix[i] = (short) idx[i];
        count = idx.length;
        float r = 0f;
        for (int i = 0; i < v.length; i += 11) r = Math.max(r, v[i] * v[i] + v[i + 1] * v[i + 1] + v[i + 2] * v[i + 2]);
        radius = (float) Math.sqrt(r);
        synchronized (all) { if (suelta && !libres.isEmpty()) { id = libres.remove(libres.size() - 1); all.set(id, this); } else { id = all.size(); all.add(this); } }
    }
    /** A loose mesh that nobody needs any more. */
    public void libera() { if (!suelta || all.get(id) != this) return; if (vao != 0) { GL g = GL.gl; g.deleteBuffer(vbo); g.deleteBuffer(ibo); g.deleteVao(vao); vao = 0; } all.set(id, null); libres.add(id); }
    /** One of the meshes that are always there. */
    public static Mesh busca(String n) { for (int i = 0; i < Mallas.FIJAS; i++) { Mesh m = all.get(i); if (m.name.equals(n)) return m; } return null; }

    /** Sends it to the GPU (again after losing the context). The shared instance buffer supplies attributes 4 to 8. */
    void upload(int instances) {
        GL g = GL.gl;
        vao = g.vao(); g.bindVao(vao);
        vbo = g.buffer(); g.bindBuffer(GL.ARRAY, vbo);
        FloatBuffer f = ByteBuffer.allocateDirect(v.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); f.put(v); f.flip();
        g.data(GL.ARRAY, f, GL.STATIC_DRAW);
        g.attrib(0, 3, GL.FLOAT, false, 44, 0); g.attrib(1, 3, GL.FLOAT, false, 44, 12); g.attrib(2, 3, GL.FLOAT, false, 44, 24); g.attrib(3, 2, GL.FLOAT, false, 44, 36);
        for (int i = 0; i < 4; i++) g.enableAttrib(i);
        ibo = g.buffer(); g.bindBuffer(GL.ELEMENTS, ibo);
        ByteBuffer b = ByteBuffer.allocateDirect(ix.length * 2).order(ByteOrder.nativeOrder()); b.asShortBuffer().put(ix); b.limit(ix.length * 2);
        g.data(GL.ELEMENTS, b, GL.STATIC_DRAW);
        g.bindBuffer(GL.ARRAY, instances);
        for (int i = 0; i < 5; i++) { g.attrib(4 + i, 4, GL.FLOAT, false, 80, i * 16); g.enableAttrib(4 + i); g.divisor(4 + i, 1); }
        g.bindVao(0);
    }
}
