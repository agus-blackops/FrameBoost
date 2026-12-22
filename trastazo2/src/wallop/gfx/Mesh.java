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
    public final int id = next++;
    private static int next;
    public static final ArrayList<Mesh> all = new ArrayList<>();

    Mesh(String name, float[] v, int[] idx, boolean box, boolean wrap) {
        this.name = name; this.v = v; this.box = box; this.wrap = wrap;
        ix = new short[idx.length];
        for (int i = 0; i < idx.length; i++) ix[i] = (short) idx[i];
        count = idx.length;
        float r = 0f;
        for (int i = 0; i < v.length; i += 11) r = Math.max(r, v[i] * v[i] + v[i + 1] * v[i + 1] + v[i + 2] * v[i + 2]);
        radius = (float) Math.sqrt(r);
        all.add(this);
    }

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
