package wallop.gfx;

/** Instances to draw, grouped by mesh. The scenery keeps one for good; the moving things refill theirs every frame. */
public final class Lote {
    static final int F = 20;
    float[][] d = new float[64][]; int[] n = new int[64];

    public void clear() { java.util.Arrays.fill(n, 0); }
    public int size() { int s = 0; for (int k : n) s += k; return s; }

    /**
     * layer: material (Mat). bevel: rounded edge of boxes in metres. tile: texture size in metres (0 = the material's).
     * seed: shifts the texture. glow: light it gives off. gloss: 0 as the material, up to 1 polished, above 1 metal.
     */
    public void add(Mesh m, float x, float y, float z, float qx, float qy, float qz, float qw, float sx, float sy, float sz, float bevel, int layer, float r, float g, float b, float a, float tile, float seed, float glow, float gloss) {
        if (m.id >= d.length) { d = java.util.Arrays.copyOf(d, m.id + 32); n = java.util.Arrays.copyOf(n, m.id + 32); }
        float[] q = d[m.id]; int o = n[m.id] * F;
        if (q == null) q = d[m.id] = new float[F * 32]; else if (o + F > q.length) q = d[m.id] = java.util.Arrays.copyOf(q, q.length * 2);
        q[o] = x; q[o + 1] = y; q[o + 2] = z; q[o + 3] = layer; q[o + 4] = qx; q[o + 5] = qy; q[o + 6] = qz; q[o + 7] = qw; q[o + 8] = sx; q[o + 9] = sy; q[o + 10] = sz; q[o + 11] = bevel;
        q[o + 12] = r; q[o + 13] = g; q[o + 14] = b; q[o + 15] = a; q[o + 16] = tile; q[o + 17] = seed; q[o + 18] = glow; q[o + 19] = gloss;
        n[m.id]++;
    }
}
