package wallop.phys;

/** Touching pair of shapes with up to four points, kept from step to step (warm starting). */
public final class Contact {
    public Shape a, b;
    long key;
    int step;
    public int n;
    int solve;                               // points that really push
    public float nx, ny, nz;                 // from a to b
    float t1x, t1y, t1z, t2x, t2y, t2z;
    float fric, bounce;
    final P[] p = {new P(), new P(), new P(), new P()};
    float broke;                             // speed at which something fragile gave way
    boolean soft;                            // against something that cannot move: stiffer
    /** How long this pair has been touching (steps). */
    public int age;

    static final class P {
        float x, y, z, sep;                  // world point and separation at the start of the step
        float ax, ay, az, bx, by, bz;        // anchors from each centre of mass
        float jn, j1, j2, maxJn;             // impulses
        float mn, m1, m2, adj, vn0;
        float lx, ly, lz;                    // the point in a's axes, to recognise it next step
        boolean old;
    }

    // the points of the previous step, to carry their impulses over
    final float[] prev = new float[24];
    int np;

    void remember() {
        np = n;
        for (int i = 0; i < n; i++) { P q = p[i]; int o = i * 6; prev[o] = q.lx; prev[o + 1] = q.ly; prev[o + 2] = q.lz; prev[o + 3] = q.jn; prev[o + 4] = q.j1; prev[o + 5] = q.j2; }
        n = 0;
    }
    void add(float x, float y, float z, float sep) {
        if (n >= 4) return;
        P q = p[n++];
        q.x = x; q.y = y; q.z = z; q.sep = sep; q.jn = q.j1 = q.j2 = q.maxJn = 0f; q.old = false;
    }
}
