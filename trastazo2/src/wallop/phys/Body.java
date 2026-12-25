package wallop.phys;

import java.util.ArrayList;
import wallop.math.Q;
import wallop.math.V;

/** Rigid body. Position is its centre of mass; inertia is diagonal in its own axes. */
public final class Body {
    public static final int STATIC = 0, KINEMATIC = 1, DYNAMIC = 2;
    private static int next; int orden, g0, g1, g2, g3; boolean enRed;

    public final int id = ++next;
    public int type = DYNAMIC;
    public float px, py, pz, qx, qy, qz, qw = 1f;
    public float vx, vy, vz, wx, wy, wz;
    public float mass, invM, invIx, invIy, invIz;
    public float gravity = 1f, linDamp = 0.02f, angDamp = 0.1f;
    public boolean lockRot, removed, bullet;
    public final ArrayList<Shape> shapes = new ArrayList<>(2);
    public Object user;
    /** Position and orientation at the previous step, for smooth drawing between steps. */
    public float ox, oy, oz, oqx, oqy, oqz, oqw = 1f;

    // solver state
    final float[] R = {1, 0, 0, 0, 1, 0, 0, 0, 1};
    float i00, i01, i02, i11, i12, i22;       // world inverse inertia (symmetric)
    float dx, dy, dz, tx, ty, tz;             // travelled in this step: position and rotation vector
    float fx, fy, fz, qfx, qfy, qfz;          // forces and torques for the next step
    float minX, minY, minZ, maxX, maxY, maxZ;
    public boolean asleep;
    /** Glass and the like: hit faster than this it does not stop what hits it (0 = solid). The listener still hears of the impact. */
    public float fragile;
    /** For walls: only what weighs this much gets through (a limb counts as the whole body), and what is really heavy needs half the speed. 0 = anything. */
    public float fragileMin;
    /** Kinds of shapes that never go through it, however fast they come: people and small stones against a thick wall. */
    public int recio;
    float cede(Shape o) { if (fragile <= 0f || (recio & o.cat) != 0) return 1e9f; if (fragileMin <= 0f) return fragile; float m = o.body.mass; return o.group == 0 && m < fragileMin ? 1e9f : (m > 150f ? fragile * .55f : fragile); }
    float still;
    int sleepGroup, island, index = -1;
    World world;
    /** Step in which it last touched something, and something below it. */
    public int touchStep = -10, groundStep = -10;

    public Body() { }
    public Body(int type) { this.type = type; }
    public Body at(float x, float y, float z) { px = ox = x; py = oy = y; pz = oz = z; return this; }
    public Body at(V p) { return at(p.x, p.y, p.z); }
    public Body turn(Q q) { qx = oqx = q.x; qy = oqy = q.y; qz = oqz = q.z; qw = oqw = q.w; axes(); return this; }
    public Body add(Shape s) { s.body = this; shapes.add(s); return this; }

    /** Mass and inertia from the shapes; the centre of mass is assumed to be the body's origin. */
    public Body build() { return build(0f); }
    /** The same, forcing a total mass (kg) when m > 0. */
    public Body build(float m) {
        axes();
        if (type != DYNAMIC) { mass = invM = invIx = invIy = invIz = 0f; return this; }
        float ma = 0f, ix = 0f, iy = 0f, iz = 0f;
        for (int i = 0; i < shapes.size(); i++) {
            Shape s = shapes.get(i);
            float sm, a, b, c;
            if (s.type == Shape.CAPSULE) {
                float cyl = 3.1415927f * s.r * s.r * 2f * s.h, sph = 4.18879f * s.r * s.r * s.r;
                sm = (cyl + sph) * s.density;
                float mc = cyl * s.density, ms = sph * s.density, L = 2f * s.h;
                b = mc * s.r * s.r * 0.5f + ms * 0.4f * s.r * s.r;
                a = c = mc * (s.r * s.r * 0.25f + L * L / 12f) + ms * (0.4f * s.r * s.r + s.h * s.h + 0.75f * s.h * s.r);
            } else { sm = s.hull.volume * s.density; a = s.hull.inertia[0] * s.density; b = s.hull.inertia[1] * s.density; c = s.hull.inertia[2] * s.density; }
            if (s.lqw != 1f) {               // diagonal of R I R^T
                float x = s.lqx, y = s.lqy, z = s.lqz, w = s.lqw;
                float r0 = 1f - 2f * (y * y + z * z), r1 = 2f * (x * y - w * z), r2 = 2f * (x * z + w * y);
                float r3 = 2f * (x * y + w * z), r4 = 1f - 2f * (x * x + z * z), r5 = 2f * (y * z - w * x);
                float r6 = 2f * (x * z - w * y), r7 = 2f * (y * z + w * x), r8 = 1f - 2f * (x * x + y * y);
                float na = r0 * r0 * a + r1 * r1 * b + r2 * r2 * c, nb = r3 * r3 * a + r4 * r4 * b + r5 * r5 * c, nc = r6 * r6 * a + r7 * r7 * b + r8 * r8 * c;
                a = na; b = nb; c = nc;
            }
            ma += sm;
            ix += a + sm * (s.ly * s.ly + s.lz * s.lz); iy += b + sm * (s.lx * s.lx + s.lz * s.lz); iz += c + sm * (s.lx * s.lx + s.ly * s.ly);
        }
        if (m > 0f) { float k = m / ma; ix *= k; iy *= k; iz *= k; ma = m; }
        mass = ma; invM = 1f / ma;
        if (lockRot) invIx = invIy = invIz = 0f;
        else {
            // very thin things get a little extra inertia: it keeps the solver calm and nobody notices
            float mx = Math.max(ix, Math.max(iy, iz)) * 0.12f;
            invIx = 1f / Math.max(ix, mx); invIy = 1f / Math.max(iy, mx); invIz = 1f / Math.max(iz, mx);
        }
        inertia();
        return this;
    }

    void axes() {
        float x = qx, y = qy, z = qz, w = qw;
        R[0] = 1f - 2f * (y * y + z * z); R[1] = 2f * (x * y - w * z); R[2] = 2f * (x * z + w * y);
        R[3] = 2f * (x * y + w * z); R[4] = 1f - 2f * (x * x + z * z); R[5] = 2f * (y * z - w * x);
        R[6] = 2f * (x * z - w * y); R[7] = 2f * (y * z + w * x); R[8] = 1f - 2f * (x * x + y * y);
    }
    void inertia() {
        float a = invIx, b = invIy, c = invIz;
        float[] r = R;
        i00 = r[0] * r[0] * a + r[1] * r[1] * b + r[2] * r[2] * c;
        i01 = r[0] * r[3] * a + r[1] * r[4] * b + r[2] * r[5] * c;
        i02 = r[0] * r[6] * a + r[1] * r[7] * b + r[2] * r[8] * c;
        i11 = r[3] * r[3] * a + r[4] * r[4] * b + r[5] * r[5] * c;
        i12 = r[3] * r[6] * a + r[4] * r[7] * b + r[5] * r[8] * c;
        i22 = r[6] * r[6] * a + r[7] * r[7] * b + r[8] * r[8] * c;
    }

    // ------------------------------------------------------------------------------ helpers ----

    public boolean dynamic() { return type == DYNAMIC; }
    /** How upright it is: 1 = its Y axis points up. */
    public float R1() { return R[4]; }
    public V pos(V o) { return o.set(px, py, pz); }
    public Q rot(Q o) { return o.set(qx, qy, qz, qw); }
    public V vel(V o) { return o.set(vx, vy, vz); }
    public float speed() { return (float) Math.sqrt(vx * vx + vy * vy + vz * vz); }
    /** Box around it in the world: from and to. */
    public float[] caja() { return new float[]{minX, minY, minZ, maxX, maxY, maxZ}; }
    /** Local direction to world. */
    public V dir(float x, float y, float z, V o) { return o.set(R[0] * x + R[1] * y + R[2] * z, R[3] * x + R[4] * y + R[5] * z, R[6] * x + R[7] * y + R[8] * z); }
    public V toWorld(float x, float y, float z, V o) { dir(x, y, z, o); o.x += px; o.y += py; o.z += pz; return o; }
    public V toLocal(float x, float y, float z, V o) { x -= px; y -= py; z -= pz; return o.set(R[0] * x + R[3] * y + R[6] * z, R[1] * x + R[4] * y + R[7] * z, R[2] * x + R[5] * y + R[8] * z); }
    /** Velocity of the point of the body at a world position. */
    public V velAt(float x, float y, float z, V o) { x -= px; y -= py; z -= pz; return o.set(vx + wy * z - wz * y, vy + wz * x - wx * z, vz + wx * y - wy * x); }

    public void setVel(float x, float y, float z) { vx = x; vy = y; vz = z; wake(); }
    public void force(float x, float y, float z) { fx += x; fy += y; fz += z; }
    public void torque(float x, float y, float z) { qfx += x; qfy += y; qfz += z; }
    public void impulse(float ix, float iy, float iz) { if (invM == 0f) return; wake(); vx += ix * invM; vy += iy * invM; vz += iz * invM; }
    public void impulseAt(float ix, float iy, float iz, float x, float y, float z) {
        if (invM == 0f) return;
        wake();
        vx += ix * invM; vy += iy * invM; vz += iz * invM;
        x -= px; y -= py; z -= pz;
        spin(y * iz - z * iy, z * ix - x * iz, x * iy - y * ix);
    }
    /** Angular impulse. */
    public void spin(float x, float y, float z) { wx += i00 * x + i01 * y + i02 * z; wy += i01 * x + i11 * y + i12 * z; wz += i02 * x + i12 * y + i22 * z; }

    public void wake() { still = 0f; if (asleep && world != null) world.wakeGroup(this); }
    /** Moves it at once (no velocity). */
    public void teleport(float x, float y, float z) { px = ox = x; py = oy = y; pz = oz = z; wake(); if (world != null) world.moved(this); }
    /** Changes the material density / mass kind at run time. */
    public void setType(int t) { type = t; build(); if (world != null) { world.retype(this); } }

    /** Smooth position between the last two steps (k in 0..1). */
    public V posAt(float k, V o) { return o.set(ox + (px - ox) * k, oy + (py - oy) * k, oz + (pz - oz) * k); }
    public Q rotAt(float k, Q o) {
        float d = oqx * qx + oqy * qy + oqz * qz + oqw * qw, s = d < 0f ? -k : k, j = 1f - k;
        return o.set(oqx * j + qx * s, oqy * j + qy * s, oqz * j + qz * s, oqw * j + qw * s).norm();
    }
}
