package wallop.phys;

/** A piece of a body: a capsule along its local Y axis (a sphere when h = 0) or a convex hull. */
public final class Shape {
    public static final int CAPSULE = 0, HULL = 1;
    private static int next;

    public final int id = ++next;
    public final int type;
    public Body body;
    public float r, h;                                   // capsule: radius and half length of its segment
    public Hull hull;
    public float lx, ly, lz, lqx, lqy, lqz, lqw = 1f;    // pose inside the body
    public float friction = 0.6f, bounce = 0.05f, density = 500f;
    /** What it is and what it touches (bits). */
    public int cat = 1, mask = -1;
    /** Shapes with the same non-zero group never touch (the parts of one ragdoll). */
    public int group;
    public boolean sensor;
    /** Gameplay surface (wood, metal, glass...). */
    public int surface;

    // world state
    public float cx, cy, cz, ax, ay, az;
    final float[] m = new float[9];
    float[] wv, wn, wd;
    public float minX, minY, minZ, maxX, maxY, maxZ;

    private Shape(int t) { type = t; }
    public static Shape sphere(float r) { Shape s = new Shape(CAPSULE); s.r = r; return s; }
    public static Shape capsule(float r, float h) { Shape s = new Shape(CAPSULE); s.r = r; s.h = h; return s; }
    public static Shape hull(Hull h) {
        Shape s = new Shape(HULL); s.hull = h;
        s.wv = new float[h.nv * 3]; s.wn = new float[h.nf * 3]; s.wd = new float[h.nd * 3];
        return s;
    }
    public static Shape box(float hx, float hy, float hz) { return hull(Hull.box(hx, hy, hz)); }

    public Shape at(float x, float y, float z) { lx = x; ly = y; lz = z; return this; }
    public Shape turn(wallop.math.Q q) { lqx = q.x; lqy = q.y; lqz = q.z; lqw = q.w; return this; }
    public Shape mat(float fric, float bounce, float density) { friction = fric; this.bounce = bounce; this.density = density; return this; }
    public Shape bits(int cat, int mask) { this.cat = cat; this.mask = mask; return this; }
    public Shape surf(int s) { surface = s; return this; }

    /** Recomputes the world pose; the bounds grow by the way the body can travel in dt. */
    void update(float dt) {
        Body b = body;
        float[] R = b.R;
        cx = b.px + R[0] * lx + R[1] * ly + R[2] * lz;
        cy = b.py + R[3] * lx + R[4] * ly + R[5] * lz;
        cz = b.pz + R[6] * lx + R[7] * ly + R[8] * lz;
        if (lqw == 1f) System.arraycopy(R, 0, m, 0, 9);
        else {
            float x = lqx, y = lqy, z = lqz, w = lqw;
            float a0 = 1f - 2f * (y * y + z * z), a1 = 2f * (x * y - w * z), a2 = 2f * (x * z + w * y);
            float a3 = 2f * (x * y + w * z), a4 = 1f - 2f * (x * x + z * z), a5 = 2f * (y * z - w * x);
            float a6 = 2f * (x * z - w * y), a7 = 2f * (y * z + w * x), a8 = 1f - 2f * (x * x + y * y);
            for (int i = 0; i < 9; i += 3) {
                m[i] = R[i] * a0 + R[i + 1] * a3 + R[i + 2] * a6;
                m[i + 1] = R[i] * a1 + R[i + 1] * a4 + R[i + 2] * a7;
                m[i + 2] = R[i] * a2 + R[i + 1] * a5 + R[i + 2] * a8;
            }
        }
        if (type == CAPSULE) {
            ax = m[1]; ay = m[4]; az = m[7];
            float ex = Math.abs(ax) * h + r, ey = Math.abs(ay) * h + r, ez = Math.abs(az) * h + r;
            minX = cx - ex; maxX = cx + ex; minY = cy - ey; maxY = cy + ey; minZ = cz - ez; maxZ = cz + ez;
        } else {
            float[] v = hull.v;
            minX = minY = minZ = 1e30f; maxX = maxY = maxZ = -1e30f;
            for (int i = 0; i < wv.length; i += 3) {
                float x = cx + m[0] * v[i] + m[1] * v[i + 1] + m[2] * v[i + 2];
                float y = cy + m[3] * v[i] + m[4] * v[i + 1] + m[5] * v[i + 2];
                float z = cz + m[6] * v[i] + m[7] * v[i + 1] + m[8] * v[i + 2];
                wv[i] = x; wv[i + 1] = y; wv[i + 2] = z;
                if (x < minX) minX = x; if (x > maxX) maxX = x;
                if (y < minY) minY = y; if (y > maxY) maxY = y;
                if (z < minZ) minZ = z; if (z > maxZ) maxZ = z;
            }
            turnAll(hull.fn, wn); turnAll(hull.dirs, wd);
        }
        float e = 0.02f;
        minX -= e; minY -= e; minZ -= e; maxX += e; maxY += e; maxZ += e;
        if (dt > 0f && b.invM > 0f) {
            float dx = b.vx * dt, dy = b.vy * dt, dz = b.vz * dt;
            if (dx < 0f) minX += dx; else maxX += dx;
            if (dy < 0f) minY += dy; else maxY += dy;
            if (dz < 0f) minZ += dz; else maxZ += dz;
        }
    }
    private void turnAll(float[] s, float[] d) {
        for (int i = 0; i < s.length; i += 3) {
            d[i] = m[0] * s[i] + m[1] * s[i + 1] + m[2] * s[i + 2];
            d[i + 1] = m[3] * s[i] + m[4] * s[i + 1] + m[5] * s[i + 2];
            d[i + 2] = m[6] * s[i] + m[7] * s[i + 1] + m[8] * s[i + 2];
        }
    }
}
