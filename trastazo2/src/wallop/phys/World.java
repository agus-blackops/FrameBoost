package wallop.phys;

import java.util.ArrayList;
import java.util.Arrays;
import wallop.math.Q;
import wallop.math.V;

/**
 * Wallop physics. Each step finds contacts once and then solves them in small sub-steps with soft constraints:
 * integrate velocities, solve with bias, move, relax without bias. Resting groups of bodies fall asleep together.
 */
public final class World {
    public static final int SUB = 4;

    public interface Listener { void impact(Impact i); }
    /** A hit of this step: where, how fast they met and how much push it took. */
    public static final class Impact {
        public Shape a, b;
        public float x, y, z, nx, ny, nz, speed, impulse;
        /** Something fragile gave way: it did not stop what hit it. */
        public boolean cede;
    }
    public static final class Hit {
        public Body body; public Shape shape;
        public float x, y, z, nx, ny, nz, t;
    }

    public final ArrayList<Body> bodies = new ArrayList<>();
    public final ArrayList<Joint> joints = new ArrayList<>();
    public final ArrayList<Vehicle> vehicles = new ArrayList<>();
    public float gx = 0f, gy = -14f, gz = 0f;
    /** Water surface height (things float below it); -1e9 = no water. */
    public float water = -1e9f;
    public Listener listener;
    public int steps;
    /** Counters of the last step, for tests and the debug panel. */
    public int nContacts, nAwake, nPoints;

    private final Body ground = new Body(Body.STATIC);
    private final Collide col = new Collide();
    private final ArrayList<Body> movers = new ArrayList<>(), statics = new ArrayList<>();
    private Body[] sap = new Body[256];
    private int nSap; private boolean sapDirty = true;

    // static grid over XZ
    private static final int CELLS = 64; private static final float CELL = 5f, HALF = CELLS * CELL * 0.5f;
    @SuppressWarnings("unchecked") private final ArrayList<Body>[] grid = new ArrayList[CELLS * CELLS];
    private final ArrayList<Body> big = new ArrayList<>();
    // grid of the things that move, so that a short ray only looks at those around it; each one changes cell when its box does
    @SuppressWarnings("unchecked") private final ArrayList<Body>[] red = new ArrayList[CELLS * CELLS];
    private final ArrayList<Body> grandes = new ArrayList<>();
    private int stamp;
    private int[] seen = new int[1024];

    private ArrayList<Contact> cur = new ArrayList<>(), old = new ArrayList<>();
    private final ArrayList<Contact> pool = new ArrayList<>(), active = new ArrayList<>();
    private Contact[] table = new Contact[4096];
    private final ArrayList<Impact> impacts = new ArrayList<>();
    private int nImp;
    private int sleepIds;

    public World() { ground.build(); }

    // ------------------------------------------------------------------------------ contents ----

    public Body add(Body b) {
        if (b.world == this) return b;
        b.world = this; b.removed = false;
        if (b.mass == 0f && b.type == Body.DYNAMIC) b.build();
        b.axes(); b.inertia();
        for (int i = 0; i < b.shapes.size(); i++) b.shapes.get(i).update(0f);
        bounds(b);
        bodies.add(b);
        if (b.type == Body.STATIC) { b.orden = ++ordenes; statics.add(b); toGrid(b, true); } else { b.orden = ++ordenes; movers.add(b); sapDirty = true; situa(b); }
        return b;
    }
    public void remove(Body b) {
        if (b.world != this) return;
        wakeTouching(b);
        b.wake();
        b.removed = true; b.world = null;
        bodies.remove(b);
        if (statics.remove(b)) toGrid(b, false); else { movers.remove(b); saca(b); sapDirty = true; }
        for (int i = joints.size() - 1; i >= 0; i--) { Joint j = joints.get(i); if (j.a == b || j.b == b) remove(j); }
        drop(cur, b); drop(old, b);
    }
    private void drop(ArrayList<Contact> l, Body b) {
        for (int i = l.size() - 1; i >= 0; i--) { Contact c = l.get(i); if (c.a.body == b || c.b.body == b) { l.set(i, l.get(l.size() - 1)); l.remove(l.size() - 1); } }
    }
    public Joint add(Joint j) { joints.add(j); if (j.a != null) j.a.wake(); j.b.wake(); return j; }
    public void remove(Joint j) { if (joints.remove(j)) { if (j.a != null) j.a.wake(); j.b.wake(); } }
    public void clear() {
        for (Body b : bodies) { b.world = null; b.removed = true; b.enRed = false; }
        bodies.clear(); joints.clear(); vehicles.clear(); movers.clear(); statics.clear(); big.clear();
        for (ArrayList<Body> g : grid) if (g != null) g.clear(); for (ArrayList<Body> g : red) if (g != null) g.clear(); grandes.clear();
        cur.clear(); old.clear(); active.clear(); sapDirty = true; water = -1e9f;
    }
    void retype(Body b) { movers.remove(b); saca(b); if (statics.remove(b)) toGrid(b, false); if (b.type == Body.STATIC) { b.orden = ++ordenes; statics.add(b); toGrid(b, true); } else { b.orden = ++ordenes; movers.add(b); situa(b); } sapDirty = true; b.asleep = false; }
    void moved(Body b) { b.axes(); b.inertia(); for (int i = 0; i < b.shapes.size(); i++) b.shapes.get(i).update(0f); if (b.type == Body.STATIC) { toGrid(b, false); bounds(b); toGrid(b, true); } else { bounds(b); situa(b); } }

    private void bounds(Body b) {
        b.minX = b.minY = b.minZ = 1e30f; b.maxX = b.maxY = b.maxZ = -1e30f;
        for (int i = 0; i < b.shapes.size(); i++) {
            Shape s = b.shapes.get(i);
            b.minX = Math.min(b.minX, s.minX); b.minY = Math.min(b.minY, s.minY); b.minZ = Math.min(b.minZ, s.minZ);
            b.maxX = Math.max(b.maxX, s.maxX); b.maxY = Math.max(b.maxY, s.maxY); b.maxZ = Math.max(b.maxZ, s.maxZ);
        }
    }
    private static int cell(float v) { int c = (int) Math.floor((v + HALF) / CELL); return c < 0 ? 0 : (c >= CELLS ? CELLS - 1 : c); }
    private void situa(Body b) {
        int x0 = cell(b.minX), x1 = cell(b.maxX), z0 = cell(b.minZ), z1 = cell(b.maxZ);
        if (b.enRed) { if (b.g0 == x0 && b.g1 == x1 && b.g2 == z0 && b.g3 == z1) return; saca(b); }
        b.g0 = x0; b.g1 = x1; b.g2 = z0; b.g3 = z1; b.enRed = true; if ((x1 - x0 + 1) * (z1 - z0 + 1) > 60) { grandes.add(b); return; }
        for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) { ArrayList<Body> g = red[z * CELLS + x]; if (g == null) g = red[z * CELLS + x] = new ArrayList<>(4); g.add(b); }
    }
    private void saca(Body b) {
        if (!b.enRed) return; b.enRed = false; if ((b.g1 - b.g0 + 1) * (b.g3 - b.g2 + 1) > 60) { grandes.remove(b); return; }
        for (int z = b.g2; z <= b.g3; z++) for (int x = b.g0; x <= b.g1; x++) red[z * CELLS + x].remove(b);
    }
    private void toGrid(Body b, boolean in) {
        int x0 = cell(b.minX), x1 = cell(b.maxX), z0 = cell(b.minZ), z1 = cell(b.maxZ);
        if ((x1 - x0 + 1) * (z1 - z0 + 1) > 60) { if (in) big.add(b); else big.remove(b); return; }
        for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
            ArrayList<Body> g = grid[z * CELLS + x];
            if (in) { if (g == null) g = grid[z * CELLS + x] = new ArrayList<>(4); g.add(b); } else if (g != null) g.remove(b);
        }
    }

    // ------------------------------------------------------------------------------- sleeping ----

    void wakeGroup(Body b) {
        if (!b.asleep) return;
        int g = b.sleepGroup;
        for (int i = 0; i < movers.size(); i++) { Body o = movers.get(i); if (o.asleep && o.sleepGroup == g) { o.asleep = false; o.still = 0f; } }
    }
    /** Wakes everything in contact with b (it is about to go away or change). */
    public void wakeTouching(Body b) {
        for (int i = 0; i < cur.size(); i++) { Contact c = cur.get(i); if (c.a.body == b) c.b.body.wake(); else if (c.b.body == b) c.a.body.wake(); }
    }
    public void wakeAll() { for (int i = 0; i < movers.size(); i++) { Body b = movers.get(i); b.asleep = false; b.still = 0f; } }

    private static int find(Body[] a, Body b) { while (a[b.island].island != b.island) { b.island = a[b.island].island; } return b.island; }

    private void islands(float dt) {
        int n = movers.size();
        if (order.length < n) order = new Body[n + 256];
        for (int i = 0; i < n; i++) { order[i] = movers.get(i); order[i].island = i; }
        for (int i = 0; i < active.size(); i++) {
            Contact c = active.get(i);
            Body a = c.a.body, b = c.b.body;
            if (c.n == 0 || a.type != Body.DYNAMIC || b.type != Body.DYNAMIC) continue;
            int x = find(order, a), y = find(order, b);
            if (x != y) order[x].island = y;
        }
        for (int i = 0; i < joints.size(); i++) {
            Joint j = joints.get(i);
            if (j.type == Joint.GRAB) { j.b.still = 0f; continue; }
            if (j.a == null || j.a.type != Body.DYNAMIC || j.b.type != Body.DYNAMIC || j.a.world != this || j.b.world != this) continue;
            int x = find(order, j.a), y = find(order, j.b);
            if (x != y) order[x].island = y;
        }
        if (low.length < n) low = new float[n + 256];
        Arrays.fill(low, 0, n, 1e9f);
        for (int i = 0; i < n; i++) {
            Body b = order[i];
            if (b.type != Body.DYNAMIC) { b.still = 0f; continue; }
            if (!b.asleep) {
                float s = b.vx * b.vx + b.vy * b.vy + b.vz * b.vz, w = b.wx * b.wx + b.wy * b.wy + b.wz * b.wz;
                if (s < 0.018f && w < 0.05f) b.still += dt; else b.still = 0f;
            }
            int r = find(order, b);
            if (b.still < low[r]) low[r] = b.still;
        }
        int base = sleepIds;
        for (int i = 0; i < n; i++) {
            Body b = order[i];
            if (b.type != Body.DYNAMIC || b.asleep) continue;
            int r = find(order, b);
            if (low[r] > 0.55f) { b.asleep = true; b.sleepGroup = base + 1 + r; b.vx = b.vy = b.vz = b.wx = b.wy = b.wz = 0f; b.ox = b.px; b.oy = b.py; b.oz = b.pz; b.oqx = b.qx; b.oqy = b.qy; b.oqz = b.qz; b.oqw = b.qw; }
        }
        sleepIds += n + 1;
        if (sleepIds > 1000000000) { wakeAll(); sleepIds = 0; }
    }
    private Body[] order = new Body[256];
    private float[] low = new float[256];

    // ----------------------------------------------------------------------------------- step ----

    public void step(float dt) {
        steps++;
        nImp = 0;
        for (int i = 0; i < vehicles.size(); i++) vehicles.get(i).step(this, dt);
        nAwake = 0;
        for (int i = 0; i < movers.size(); i++) {
            Body b = movers.get(i);
            b.ox = b.px; b.oy = b.py; b.oz = b.pz; b.oqx = b.qx; b.oqy = b.qy; b.oqz = b.qz; b.oqw = b.qw;
            b.dx = b.dy = b.dz = b.tx = b.ty = b.tz = 0f;
            if (b.asleep) { if (b.fx != 0f || b.fy != 0f || b.fz != 0f) b.wake(); else continue; }
            nAwake++;
            guard(b);
            b.inertia();
            for (int k = 0; k < b.shapes.size(); k++) b.shapes.get(k).update(dt);
            bounds(b); situa(b);
        }
        collide(dt);
        prepare();
        float h = dt / SUB;
        softC = soft(Math.min(30f, 0.25f / h), 10f, h); softS = soft(Math.min(60f, 0.5f / h), 10f, h); softJ = soft(Math.min(60f, 0.4f / h), 2.5f, h);
        for (int i = 0; i < joints.size(); i++) begin(joints.get(i));
        for (int s = 0; s < SUB; s++) {
            forces(h);
            for (int i = 0; i < joints.size(); i++) warm(joints.get(i));
            warmContacts();
            for (int i = 0; i < joints.size(); i++) solve(joints.get(i), h, true);
            solveContacts(h, true);
            move(h);
            for (int i = 0; i < joints.size(); i++) solve(joints.get(i), h, false);
            solveContacts(h, false);
        }
        restitution();
        for (int i = joints.size() - 1; i >= 0; i--) {
            Joint j = joints.get(i);
            j.load = (float) Math.sqrt(j.jx * j.jx + j.jy * j.jy + j.jz * j.jz) / h;
            if (j.breakForce > 0f && j.load > j.breakForce) { j.broken = true; remove(j); }
        }
        for (int i = 0; i < movers.size(); i++) { Body b = movers.get(i); b.fx = b.fy = b.fz = b.qfx = b.qfy = b.qfz = 0f; }
        report();
        islands(dt);
    }

    /** A bad number must not spread through the scene: that body goes back to where it was, still. */
    private static void guard(Body b) {
        float s = b.px + b.py + b.pz + b.vx + b.vy + b.vz + b.wx + b.wy + b.wz + b.qx + b.qy + b.qz + b.qw;
        if (s - s != 0f) {
            b.vx = b.vy = b.vz = b.wx = b.wy = b.wz = 0f;
            if (b.px - b.px != 0f || b.py - b.py != 0f || b.pz - b.pz != 0f) { b.px = 0f; b.py = 5f; b.pz = 0f; }
            if (b.qx - b.qx != 0f || b.qw - b.qw != 0f || b.qy - b.qy != 0f || b.qz - b.qz != 0f) { b.qx = b.qy = b.qz = 0f; b.qw = 1f; }
            b.axes();
        }
    }

    private void forces(float h) {
        for (int i = 0; i < movers.size(); i++) {
            Body b = movers.get(i);
            if (b.asleep || b.type != Body.DYNAMIC) continue;
            float g = b.gravity * h;
            b.vx += gx * g + b.fx * b.invM * h; b.vy += gy * g + b.fy * b.invM * h; b.vz += gz * g + b.fz * b.invM * h;
            if (b.qfx != 0f || b.qfy != 0f || b.qfz != 0f) b.spin(b.qfx * h, b.qfy * h, b.qfz * h);
            float ld = 1f / (1f + h * b.linDamp), ad = 1f / (1f + h * b.angDamp);
            if (b.minY < water) {                    // floats: push up by how deep it is, and drag
                float deep = V.clamp((water - b.minY) / Math.max(0.05f, b.maxY - b.minY), 0f, 1f);
                float dens = b.mass / Math.max(0.001f, (b.maxX - b.minX) * (b.maxY - b.minY) * (b.maxZ - b.minZ));
                b.vy -= gy * h * deep * V.clamp(330f / Math.max(60f, dens), 0.35f, 2.2f);
                ld /= 1f + h * 2.2f * deep; ad /= 1f + h * 2.5f * deep;
            }
            b.vx *= ld; b.vy *= ld; b.vz *= ld; b.wx *= ad; b.wy *= ad; b.wz *= ad;
            float v2 = b.vx * b.vx + b.vy * b.vy + b.vz * b.vz;
            if (v2 > 6400f) { float k = 80f / (float) Math.sqrt(v2); b.vx *= k; b.vy *= k; b.vz *= k; }
            float w2 = b.wx * b.wx + b.wy * b.wy + b.wz * b.wz;
            if (w2 > 1600f) { float k = 40f / (float) Math.sqrt(w2); b.wx *= k; b.wy *= k; b.wz *= k; }
        }
    }

    private void move(float h) {
        for (int i = 0; i < movers.size(); i++) {
            Body b = movers.get(i);
            if (b.asleep) continue;
            float x = b.vx * h, y = b.vy * h, z = b.vz * h;
            b.px += x; b.py += y; b.pz += z; b.dx += x; b.dy += y; b.dz += z;
            x = b.wx * h; y = b.wy * h; z = b.wz * h;
            if (x == 0f && y == 0f && z == 0f) continue;
            b.tx += x; b.ty += y; b.tz += z;
            float qx = b.qx, qy = b.qy, qz = b.qz, qw = b.qw;
            x *= 0.5f; y *= 0.5f; z *= 0.5f;
            float nx = qx + x * qw + y * qz - z * qy, ny = qy + y * qw + z * qx - x * qz, nz = qz + z * qw + x * qy - y * qx, nw = qw - x * qx - y * qy - z * qz;
            float l = 1f / (float) Math.sqrt(nx * nx + ny * ny + nz * nz + nw * nw);
            b.qx = nx * l; b.qy = ny * l; b.qz = nz * l; b.qw = nw * l;
            b.axes();
        }
    }

    // ----------------------------------------------------------------------------- broad phase ----

    private void collide(float dt) {
        // yesterday's contacts, to be found by pair
        ArrayList<Contact> t = old; old = cur; cur = t;
        cur.clear(); active.clear();
        if (table.length < old.size() * 3) table = new Contact[Integer.highestOneBit(old.size() * 3) * 2];
        Arrays.fill(table, null);
        int mask = table.length - 1;
        for (int i = 0; i < old.size(); i++) {
            Contact c = old.get(i);
            Body a = c.a.body, b = c.b.body;
            if (idle(a) && idle(b)) { c.step = steps; cur.add(c); continue; }      // both at rest: kept as it is
            int k = hash(c.key) & mask;
            while (table[k] != null) k = (k + 1) & mask;
            table[k] = c;
        }
        // movers against movers: sorted along X
        if (sapDirty) {
            if (sap.length < movers.size()) sap = new Body[movers.size() * 2];
            Arrays.fill(sap, null);
            nSap = movers.size();
            for (int i = 0; i < nSap; i++) sap[i] = movers.get(i);
            sapDirty = false;
        }
        for (int i = 1; i < nSap; i++) {
            Body k = sap[i]; int j = i - 1;
            while (j >= 0 && sap[j].minX > k.minX) { sap[j + 1] = sap[j]; j--; }
            sap[j + 1] = k;
        }
        for (int i = 0; i < nSap; i++) {
            Body a = sap[i];
            for (int j = i + 1; j < nSap; j++) {
                Body b = sap[j];
                if (b.minX > a.maxX) break;
                if (b.minZ > a.maxZ || b.maxZ < a.minZ || b.minY > a.maxY || b.maxY < a.minY) continue;
                if (idle(a) && idle(b)) continue;
                if (a.invM == 0f && b.invM == 0f) continue;
                pair(a, b, dt);
            }
        }
        // movers against the set
        for (int i = 0; i < movers.size(); i++) {
            Body a = movers.get(i);
            if (a.asleep || a.type != Body.DYNAMIC) continue;
            stamp++;
            for (int k = 0; k < big.size(); k++) withStatic(a, big.get(k), dt);
            int x0 = cell(a.minX), x1 = cell(a.maxX), z0 = cell(a.minZ), z1 = cell(a.maxZ);
            for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
                ArrayList<Body> g = grid[z * CELLS + x];
                if (g != null) for (int k = 0; k < g.size(); k++) withStatic(a, g.get(k), dt);
            }
        }
        // what nobody claimed goes back to the pool
        for (int i = 0; i < old.size(); i++) { Contact c = old.get(i); if (c.step != steps) { c.a = c.b = null; pool.add(c); } }
        old.clear();
        nContacts = active.size();
    }
    private static boolean idle(Body b) { return b.asleep || b.type == Body.STATIC || (b.type == Body.KINEMATIC && b.vx == 0f && b.vy == 0f && b.vz == 0f && b.wx == 0f && b.wy == 0f && b.wz == 0f); }
    private static int hash(long k) { k *= 0x9E3779B97F4A7C15L; return (int) (k >>> 33); }

    private void withStatic(Body a, Body b, float dt) {
        if (b.id >= seen.length) seen = Arrays.copyOf(seen, b.id + 1024);
        if (seen[b.id] == stamp) return;
        seen[b.id] = stamp;
        if (b.minX > a.maxX || b.maxX < a.minX || b.minZ > a.maxZ || b.maxZ < a.minZ || b.minY > a.maxY || b.maxY < a.minY) return;
        pair(a, b, dt);
    }

    private void pair(Body a, Body b, float dt) {
        if (a.id > b.id) { Body t = a; a = b; b = t; }
        for (int i = 0; i < a.shapes.size(); i++) {
            Shape s = a.shapes.get(i);
            for (int j = 0; j < b.shapes.size(); j++) {
                Shape q = b.shapes.get(j);
                if ((s.cat & q.mask) == 0 || (q.cat & s.mask) == 0 || (s.group != 0 && s.group == q.group)) continue;
                if (s.minX > q.maxX || s.maxX < q.minX || s.minY > q.maxY || s.maxY < q.minY || s.minZ > q.maxZ || s.maxZ < q.minZ) continue;
                touch(s, q, dt);
            }
        }
    }

    private void touch(Shape s, Shape q, float dt) {
        long key = ((long) s.id << 32) | q.id;
        int mask = table.length - 1, k = hash(key) & mask;
        Contact c = null;
        while (table[k] != null) { if (table[k].key == key) { c = table[k]; break; } k = (k + 1) & mask; }
        boolean fresh = c == null;
        if (fresh) {
            c = pool.isEmpty() ? new Contact() : pool.remove(pool.size() - 1);
            c.a = s; c.b = q; c.key = key; c.age = 0; c.n = 0; c.np = 0;
        } else c.remember();
        Body a = s.body, b = q.body;
        float rvx = b.vx - a.vx, rvy = b.vy - a.vy, rvz = b.vz - a.vz;
        float margin = Math.max(0.02f, Math.min(1.2f, (float) Math.sqrt(rvx * rvx + rvy * rvy + rvz * rvz) * dt * 1.1f));
        c.n = 0;
        col.pair(c, s, q, margin);
        if (c.n == 0) { if (fresh) { c.a = c.b = null; pool.add(c); } return; }
        c.step = steps;
        cur.add(c);
        float deepest = 1f;
        for (int i = 0; i < c.n; i++) deepest = Math.min(deepest, c.p[i].sep);
        if (deepest < 0.012f) {
            c.age++;
            a.touchStep = b.touchStep = steps;
            if (c.ny < -0.5f) a.groundStep = steps; else if (c.ny > 0.5f) b.groundStep = steps;
            if (a.asleep && !b.asleep) a.wake(); else if (b.asleep && !a.asleep) b.wake();
        }
        if (s.sensor || q.sensor) return;
        active.add(c);
    }

    // --------------------------------------------------------------------------------- contacts ----

    private float[] softC, softS, softJ;
    private static float[] soft(float hz, float zeta, float h) {
        float w = 6.2831855f * hz, a1 = 2f * zeta + h * w, a2 = h * w * a1, a3 = 1f / (1f + a2);
        return new float[]{w / a1, a2 * a3, a3};
    }

    private void prepare() {
        nPoints = 0;
        for (int i = 0; i < active.size(); i++) {
            Contact c = active.get(i);
            Body a = c.a.body, b = c.b.body;
            // two asleep bodies woken during the pass still have old bounds, but their contact is right
            c.fric = (float) Math.sqrt(c.a.friction * c.b.friction);
            c.bounce = Math.max(c.a.bounce, c.b.bounce);
            c.soft = a.invM == 0f || b.invM == 0f;
            float nx = c.nx, ny = c.ny, nz = c.nz;
            if (Math.abs(nx) < 0.57f) { c.t1x = 0f; c.t1y = nz; c.t1z = -ny; } else { c.t1x = -nz; c.t1y = 0f; c.t1z = nx; }
            float l = 1f / (float) Math.sqrt(c.t1x * c.t1x + c.t1y * c.t1y + c.t1z * c.t1z);
            c.t1x *= l; c.t1y *= l; c.t1z *= l;
            c.t2x = ny * c.t1z - nz * c.t1y; c.t2y = nz * c.t1x - nx * c.t1z; c.t2z = nx * c.t1y - ny * c.t1x;
            for (int k = 0; k < c.n; k++) {
                Contact.P p = c.p[k];
                nPoints++;
                p.ax = p.x - a.px; p.ay = p.y - a.py; p.az = p.z - a.pz;
                p.bx = p.x - b.px; p.by = p.y - b.py; p.bz = p.z - b.pz;
                p.lx = a.R[0] * p.ax + a.R[3] * p.ay + a.R[6] * p.az; p.ly = a.R[1] * p.ax + a.R[4] * p.ay + a.R[7] * p.az; p.lz = a.R[2] * p.ax + a.R[5] * p.ay + a.R[8] * p.az;
                p.mn = 1f / kOf(a, b, p, nx, ny, nz); p.m1 = 1f / kOf(a, b, p, c.t1x, c.t1y, c.t1z); p.m2 = 1f / kOf(a, b, p, c.t2x, c.t2y, c.t2z);
                p.vn0 = rel(a, b, p, nx, ny, nz);
                p.maxJn = 0f;
                // carry over the impulses of the nearest point of the last step
                int best = -1; float bd = 0.0036f;
                for (int q = 0; q < c.np; q++) {
                    int o = q * 6;
                    float dx = c.prev[o] - p.lx, dy = c.prev[o + 1] - p.ly, dz = c.prev[o + 2] - p.lz, d = dx * dx + dy * dy + dz * dz;
                    if (d < bd && c.prev[o + 3] >= 0f) { bd = d; best = q; }
                }
                if (best >= 0) { int o = best * 6; p.jn = c.prev[o + 3]; p.j1 = c.prev[o + 4]; p.j2 = c.prev[o + 5]; c.prev[o + 3] = -1f; p.old = true; }
            }
            c.np = 0; c.broke = 0f;
            if (a.fragile > 0f || b.fragile > 0f) { float sp = 0f; for (int k = 0; k < c.n; k++) sp = Math.max(sp, -c.p[k].vn0); float f = Math.min(a.cede(c.b), b.cede(c.a)); if (sp > f) { c.broke = sp; for (int k = 0; k < c.n; k++) c.p[k].jn = c.p[k].j1 = c.p[k].j2 = 0f; c.solve = 0; continue; } }
            c.solve = c.n;
        }
    }
    private static float kOf(Body a, Body b, Contact.P p, float x, float y, float z) {
        float ux = p.ay * z - p.az * y, uy = p.az * x - p.ax * z, uz = p.ax * y - p.ay * x;
        float vx = p.by * z - p.bz * y, vy = p.bz * x - p.bx * z, vz = p.bx * y - p.by * x;
        return a.invM + b.invM
                + ux * (a.i00 * ux + a.i01 * uy + a.i02 * uz) + uy * (a.i01 * ux + a.i11 * uy + a.i12 * uz) + uz * (a.i02 * ux + a.i12 * uy + a.i22 * uz)
                + vx * (b.i00 * vx + b.i01 * vy + b.i02 * vz) + vy * (b.i01 * vx + b.i11 * vy + b.i12 * vz) + vz * (b.i02 * vx + b.i12 * vy + b.i22 * vz) + 1e-9f;
    }
    private static float rel(Body a, Body b, Contact.P p, float x, float y, float z) {
        return (b.vx + b.wy * p.bz - b.wz * p.by - a.vx - a.wy * p.az + a.wz * p.ay) * x
                + (b.vy + b.wz * p.bx - b.wx * p.bz - a.vy - a.wz * p.ax + a.wx * p.az) * y
                + (b.vz + b.wx * p.by - b.wy * p.bx - a.vz - a.wx * p.ay + a.wy * p.ax) * z;
    }
    private static void push(Body a, Body b, Contact.P p, float x, float y, float z) {
        if (a.invM > 0f) { a.vx -= x * a.invM; a.vy -= y * a.invM; a.vz -= z * a.invM; a.spin(-(p.ay * z - p.az * y), -(p.az * x - p.ax * z), -(p.ax * y - p.ay * x)); }
        if (b.invM > 0f) { b.vx += x * b.invM; b.vy += y * b.invM; b.vz += z * b.invM; b.spin(p.by * z - p.bz * y, p.bz * x - p.bx * z, p.bx * y - p.by * x); }
    }

    private void warmContacts() {
        for (int i = 0; i < active.size(); i++) {
            Contact c = active.get(i);
            Body a = c.a.body, b = c.b.body;
            for (int k = 0; k < c.solve; k++) {
                Contact.P p = c.p[k];
                if (p.jn == 0f && p.j1 == 0f && p.j2 == 0f) continue;
                push(a, b, p, c.nx * p.jn + c.t1x * p.j1 + c.t2x * p.j2, c.ny * p.jn + c.t1y * p.j1 + c.t2y * p.j2, c.nz * p.jn + c.t1z * p.j1 + c.t2z * p.j2);
            }
        }
    }

    private void solveContacts(float h, boolean bias) {
        final float slop = 0.005f;
        for (int i = 0; i < active.size(); i++) {
            Contact c = active.get(i);
            Body a = c.a.body, b = c.b.body;
            float[] sf = c.soft ? softS : softC;
            for (int k = 0; k < c.solve; k++) {
                Contact.P p = c.p[k];
                // friction
                float lim = c.fric * p.jn;
                if (lim > 0f || p.j1 != 0f || p.j2 != 0f) {
                    float d1 = -p.m1 * rel(a, b, p, c.t1x, c.t1y, c.t1z), d2 = -p.m2 * rel(a, b, p, c.t2x, c.t2y, c.t2z);
                    float n1 = p.j1 + d1, n2 = p.j2 + d2, l = n1 * n1 + n2 * n2;
                    if (l > lim * lim) { l = lim / (float) Math.sqrt(l); n1 *= l; n2 *= l; }
                    d1 = n1 - p.j1; d2 = n2 - p.j2; p.j1 = n1; p.j2 = n2;
                    push(a, b, p, c.t1x * d1 + c.t2x * d2, c.t1y * d1 + c.t2y * d2, c.t1z * d1 + c.t2z * d2);
                }
                // normal
                float s = p.sep
                        + (b.dx + b.ty * p.bz - b.tz * p.by - a.dx - a.ty * p.az + a.tz * p.ay) * c.nx
                        + (b.dy + b.tz * p.bx - b.tx * p.bz - a.dy - a.tz * p.ax + a.tx * p.az) * c.ny
                        + (b.dz + b.tx * p.by - b.ty * p.bx - a.dz - a.tx * p.ay + a.ty * p.ax) * c.nz;
                float bi = 0f, ms = 1f, is = 0f;
                if (s > 0f) bi = s / h;
                else if (bias && s < -slop) { bi = Math.max(sf[0] * (s + slop), -3.5f); ms = sf[1]; is = sf[2]; }
                float j = -p.mn * ms * (rel(a, b, p, c.nx, c.ny, c.nz) + bi) - is * p.jn;
                float nj = Math.max(0f, p.jn + j);
                j = nj - p.jn; p.jn = nj;
                if (nj > p.maxJn) p.maxJn = nj;
                push(a, b, p, c.nx * j, c.ny * j, c.nz * j);
            }
        }
    }

    private void restitution() {
        for (int i = 0; i < active.size(); i++) {
            Contact c = active.get(i);
            if (c.bounce < 0.02f) continue;
            Body a = c.a.body, b = c.b.body;
            for (int k = 0; k < c.solve; k++) {
                Contact.P p = c.p[k];
                if (p.vn0 > -1.2f || p.maxJn == 0f) continue;
                float j = -p.mn * (rel(a, b, p, c.nx, c.ny, c.nz) + c.bounce * p.vn0);
                float nj = Math.max(0f, p.jn + j);
                j = nj - p.jn; p.jn = nj;
                push(a, b, p, c.nx * j, c.ny * j, c.nz * j);
            }
        }
    }

    private void report() {
        if (listener == null) return;
        for (int i = 0; i < active.size(); i++) {
            Contact c = active.get(i);
            float sp = 0f, imp = 0f; int bi = -1;
            for (int k = 0; k < c.n; k++) { Contact.P p = c.p[k]; if (p.maxJn > 0f || c.broke > 0f) { imp += p.maxJn; if (-p.vn0 > sp) { sp = -p.vn0; bi = k; } } }
            if (sp < 0.9f || bi < 0) continue;
            if (nImp == impacts.size()) impacts.add(new Impact());
            Impact m = impacts.get(nImp++);
            Contact.P p = c.p[bi];
            m.a = c.a; m.b = c.b; m.x = p.x; m.y = p.y; m.z = p.z; m.nx = c.nx; m.ny = c.ny; m.nz = c.nz; m.speed = sp; m.impulse = imp; m.cede = c.broke > 0f;
        }
        for (int i = 0; i < nImp; i++) { Impact m = impacts.get(i); if (m.a.body.world == this && m.b.body.world == this) listener.impact(m); }
    }

    // ----------------------------------------------------------------------------------- joints ----

    private static void inv3(float[] o, float a, float b, float c, float d, float e, float f) {       // sym [a b c; b d e; c e f]
        float A = d * f - e * e, B = c * e - b * f, C = b * e - c * d, det = a * A + b * B + c * C;
        det = Math.abs(det) > 1e-20f ? 1f / det : 0f;
        o[0] = A * det; o[1] = B * det; o[2] = C * det; o[3] = (a * f - c * c) * det; o[4] = (b * c - a * e) * det; o[5] = (a * d - b * b) * det;
    }
    private final float[] k3 = new float[6];
    // per joint, refreshed at the start of each sub-step: anchors, limit axes and errors
    private float rax, ray, raz, rbx, rby, rbz, sx, sy, sz, sc, hx, hy, hz, ang, ex, ey, ez;

    private void begin(Joint j) {
        Body a = j.a == null ? ground : j.a, b = j.b;
        inv3(j.ki, a.i00 + b.i00 + 1e-9f, a.i01 + b.i01, a.i02 + b.i02, a.i11 + b.i11 + 1e-9f, a.i12 + b.i12, a.i22 + b.i22 + 1e-9f);
        if (j.type == Joint.GRAB) { j.jx *= 0.5f; j.jy *= 0.5f; j.jz *= 0.5f; }
    }
    private static boolean sleeping(Joint j) { return (j.a == null || j.a.asleep || j.a.invM == 0f) && (j.b.asleep || j.b.invM == 0f); }

    private void frame(Joint j, Body a, Body b) {
        float[] A = a.R, B = b.R;
        V l = j.la;
        rax = A[0] * l.x + A[1] * l.y + A[2] * l.z; ray = A[3] * l.x + A[4] * l.y + A[5] * l.z; raz = A[6] * l.x + A[7] * l.y + A[8] * l.z;
        l = j.lb;
        rbx = B[0] * l.x + B[1] * l.y + B[2] * l.z; rby = B[3] * l.x + B[4] * l.y + B[5] * l.z; rbz = B[6] * l.x + B[7] * l.y + B[8] * l.z;
        if (j.type == Joint.GRAB) return;
        l = j.axA;
        float ux = A[0] * l.x + A[1] * l.y + A[2] * l.z, uy = A[3] * l.x + A[4] * l.y + A[5] * l.z, uz = A[6] * l.x + A[7] * l.y + A[8] * l.z;
        l = j.axB;
        float vx = B[0] * l.x + B[1] * l.y + B[2] * l.z, vy = B[3] * l.x + B[4] * l.y + B[5] * l.z, vz = B[6] * l.x + B[7] * l.y + B[8] * l.z;
        // from a's axis to b's
        sx = uy * vz - uz * vy; sy = uz * vx - ux * vz; sz = ux * vy - uy * vx;
        float s = (float) Math.sqrt(sx * sx + sy * sy + sz * sz), c = ux * vx + uy * vy + uz * vz;
        if (j.type == Joint.HINGE) { hx = ux; hy = uy; hz = uz; }
        else {
            if (s > 1e-5f) { sx /= s; sy /= s; sz /= s; }
            sc = (float) Math.atan2(s, c);
            hx = ux + vx; hy = uy + vy; hz = uz + vz;             // twist axis: halfway
            float k = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
            if (k > 1e-3f) { hx /= k; hy /= k; hz /= k; } else { hx = ux; hy = uy; hz = uz; }
        }
        if (j.limits || j.muscleMax > 0f || j.type == Joint.WELD) {
            // orientation of b seen from a
            float ax = -a.qx, ay = -a.qy, az = -a.qz, aw = a.qw;
            float qx = aw * b.qx + ax * b.qw + ay * b.qz - az * b.qy, qy = aw * b.qy - ax * b.qz + ay * b.qw + az * b.qx;
            float qz = aw * b.qz + ax * b.qy - ay * b.qx + az * b.qw, qw = aw * b.qw - ax * b.qx - ay * b.qy - az * b.qz;
            if (j.limits) {
                // turned from the rest orientation: (rel^-1 q) in b's axes, projected on b's axis
                Q r = j.rel; l = j.axB;
                float rx = -r.x, ry = -r.y, rz = -r.z, rw = r.w;
                float tx = rw * qx + rx * qw + ry * qz - rz * qy, ty = rw * qy - rx * qz + ry * qw + rz * qx, tz = rw * qz + rx * qy - ry * qx + rz * qw, tw = rw * qw - rx * qx - ry * qy - rz * qz;
                float d = tx * l.x + ty * l.y + tz * l.z;
                if (tw < 0f) { d = -d; tw = -tw; }
                ang = 2f * (float) Math.atan2(d, tw);
            }
            if (j.muscleMax > 0f || j.type == Joint.WELD) {
                // error rotation in world: q * want^-1, turned by a
                Q t = j.type == Joint.WELD ? j.rel : j.want;
                float wx = -t.x, wy = -t.y, wz = -t.z, ww = t.w;
                float px = qw * wx + qx * ww + qy * wz - qz * wy, py = qw * wy - qx * wz + qy * ww + qz * wx, pz = qw * wz + qx * wy - qy * wx + qz * ww, pw = qw * ww - qx * wx - qy * wy - qz * wz;
                if (pw < 0f) { px = -px; py = -py; pz = -pz; pw = -pw; }
                float m = (float) Math.sqrt(px * px + py * py + pz * pz), k = m < 1e-5f ? 2f : 2f * (float) Math.atan2(m, pw) / m;
                px *= k; py *= k; pz *= k;
                ex = A[0] * px + A[1] * py + A[2] * pz; ey = A[3] * px + A[4] * py + A[5] * pz; ez = A[6] * px + A[7] * py + A[8] * pz;
            }
        }
    }
    private void pushJ(Body a, Body b, float x, float y, float z) {
        if (a.invM > 0f) { a.vx -= x * a.invM; a.vy -= y * a.invM; a.vz -= z * a.invM; a.spin(-(ray * z - raz * y), -(raz * x - rax * z), -(rax * y - ray * x)); }
        if (b.invM > 0f) { b.vx += x * b.invM; b.vy += y * b.invM; b.vz += z * b.invM; b.spin(rby * z - rbz * y, rbz * x - rbx * z, rbx * y - rby * x); }
    }
    private static void turn(Body a, Body b, float x, float y, float z) { a.spin(-x, -y, -z); b.spin(x, y, z); }

    private void warm(Joint j) {
        if (sleeping(j)) return;
        Body a = j.a == null ? ground : j.a, b = j.b;
        frame(j, a, b);
        pushJ(a, b, j.jx, j.jy, j.jz);
        if (j.type == Joint.GRAB) return;
        float x = j.mx + j.ax + hx * j.jt, y = j.my + j.ay + hy * j.jt, z = j.mz + j.az + hz * j.jt;
        if (j.type == Joint.BALL) { x -= sx * j.js; y -= sy * j.js; z -= sz * j.js; }
        turn(a, b, x, y, z);
    }

    private void solve(Joint j, float h, boolean bias) {
        if (sleeping(j)) return;
        Body a = j.a == null ? ground : j.a, b = j.b;
        frame(j, a, b);
        float[] ki = j.ki;
        if (j.type != Joint.GRAB) {
            float wx = b.wx - a.wx, wy = b.wy - a.wy, wz = b.wz - a.wz;
            if (j.muscleMax > 0f) {
                float w = 6.2831855f * j.muscleHz, a1 = 2f * j.muscleZeta + h * w, a2 = h * w * a1, a3 = 1f / (1f + a2), br = w / a1, ms = a2 * a3;
                float x = wx + br * ex, y = wy + br * ey, z = wz + br * ez;
                float ix = -ms * (ki[0] * x + ki[1] * y + ki[2] * z) - a3 * j.mx, iy = -ms * (ki[1] * x + ki[3] * y + ki[4] * z) - a3 * j.my, iz = -ms * (ki[2] * x + ki[4] * y + ki[5] * z) - a3 * j.mz;
                float nx = j.mx + ix, ny = j.my + iy, nz = j.mz + iz, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz), mx = j.muscleMax * h;
                if (l > mx) { l = mx / l; nx *= l; ny *= l; nz *= l; }
                turn(a, b, nx - j.mx, ny - j.my, nz - j.mz);
                j.mx = nx; j.my = ny; j.mz = nz;
            }
            if (j.type == Joint.HINGE) {
                // keep both axes aligned
                wx = b.wx - a.wx; wy = b.wy - a.wy; wz = b.wz - a.wz;
                float d = wx * hx + wy * hy + wz * hz;
                float ms = bias ? softJ[1] : 1f, is = bias ? softJ[2] : 0f, br = bias ? softJ[0] : 0f;
                float x = wx - hx * d + br * sx, y = wy - hy * d + br * sy, z = wz - hz * d + br * sz;
                float ix = -ms * (ki[0] * x + ki[1] * y + ki[2] * z) - is * j.ax, iy = -ms * (ki[1] * x + ki[3] * y + ki[4] * z) - is * j.ay, iz = -ms * (ki[2] * x + ki[4] * y + ki[5] * z) - is * j.az;
                d = ix * hx + iy * hy + iz * hz;
                ix -= hx * d; iy -= hy * d; iz -= hz * d;
                j.ax += ix; j.ay += iy; j.az += iz;
                turn(a, b, ix, iy, iz);
            } else if (j.type == Joint.WELD) {
                wx = b.wx - a.wx; wy = b.wy - a.wy; wz = b.wz - a.wz;
                float ms = bias ? softJ[1] : 1f, is = bias ? softJ[2] : 0f, br = bias ? softJ[0] : 0f;
                float x = wx + br * ex, y = wy + br * ey, z = wz + br * ez;
                float ix = -ms * (ki[0] * x + ki[1] * y + ki[2] * z) - is * j.ax, iy = -ms * (ki[1] * x + ki[3] * y + ki[4] * z) - is * j.ay, iz = -ms * (ki[2] * x + ki[4] * y + ki[5] * z) - is * j.az;
                j.ax += ix; j.ay += iy; j.az += iz;
                turn(a, b, ix, iy, iz);
            }
            if (j.limits) {
                // range around the axis (hinge angle or twist)
                float lower = ang - j.lo, upper = j.hi - ang;
                if (lower < upper) j.jt = Math.max(j.jt, 0f); else j.jt = Math.min(j.jt, 0f);
                j.jt = limit(a, b, hx, hy, hz, lower < upper ? lower : -upper, lower < upper, j.jt, h, bias);
                // cone
                if (j.type == Joint.BALL) j.js = -limit(a, b, sx, sy, sz, -(j.swing - sc), false, -j.js, h, bias);
            }
        }
        // point to point
        float px, py, pz, br, ms, is;
        if (j.type == Joint.GRAB) {
            px = b.px + rbx - j.target.x; py = b.py + rby - j.target.y; pz = b.pz + rbz - j.target.z;
            rax = ray = raz = 0f;
            float w = 6.2831855f * j.hz, a1 = 2f * j.zeta + h * w, a2 = h * w * a1;
            is = 1f / (1f + a2); ms = a2 * is; br = w / a1;
        } else {
            px = b.px + rbx - a.px - rax; py = b.py + rby - a.py - ray; pz = b.pz + rbz - a.pz - raz;
            br = bias ? softJ[0] : 0f; ms = bias ? softJ[1] : 1f; is = bias ? softJ[2] : 0f;
        }
        float m = a.invM + b.invM, k00 = m, k01 = 0f, k02 = 0f, k11 = m, k12 = 0f, k22 = m;
        for (int q = 0; q < 2; q++) {
            Body o = q == 0 ? a : b;
            if (o.invM == 0f) continue;
            float x = q == 0 ? rax : rbx, y = q == 0 ? ray : rby, z = q == 0 ? raz : rbz;
            // -[r] I^-1 [r]
            float c00 = o.i01 * z - o.i02 * y, c01 = o.i11 * z - o.i12 * y, c02 = o.i12 * z - o.i22 * y;     // rows of I[r] pieces
            float d00 = o.i02 * x - o.i00 * z, d01 = o.i12 * x - o.i01 * z, d02 = o.i22 * x - o.i02 * z;
            float e00 = o.i00 * y - o.i01 * x, e01 = o.i01 * y - o.i11 * x, e02 = o.i02 * y - o.i12 * x;
            k00 += z * c01 - y * c02; k01 += z * d01 - y * d02; k02 += z * e01 - y * e02;
            k11 += x * d02 - z * d00; k12 += x * e02 - z * e00; k22 += y * e00 - x * e01;
        }
        inv3(k3, k00, k01, k02, k11, k12, k22);
        float vx = b.vx + b.wy * rbz - b.wz * rby - a.vx - a.wy * raz + a.wz * ray + br * px;
        float vy = b.vy + b.wz * rbx - b.wx * rbz - a.vy - a.wz * rax + a.wx * raz + br * py;
        float vz = b.vz + b.wx * rby - b.wy * rbx - a.vz - a.wx * ray + a.wy * rax + br * pz;
        float ix = -ms * (k3[0] * vx + k3[1] * vy + k3[2] * vz) - is * j.jx, iy = -ms * (k3[1] * vx + k3[3] * vy + k3[4] * vz) - is * j.jy, iz = -ms * (k3[2] * vx + k3[4] * vy + k3[5] * vz) - is * j.jz;
        if (j.type == Joint.GRAB) {
            float nx = j.jx + ix, ny = j.jy + iy, nz = j.jz + iz, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz), mx = j.maxForce * h;
            if (l > mx) { l = mx / l; nx *= l; ny *= l; nz *= l; }
            ix = nx - j.jx; iy = ny - j.jy; iz = nz - j.jz;
        }
        j.jx += ix; j.jy += iy; j.jz += iz;
        pushJ(a, b, ix, iy, iz);
    }

    /** One-sided angular limit on the turn of b against a around (x, y, z). c: distance to the limit, signed towards it. */
    private float limit(Body a, Body b, float x, float y, float z, float c, boolean low, float acc, float h, boolean bias) {
        float k = x * ((a.i00 + b.i00) * x + (a.i01 + b.i01) * y + (a.i02 + b.i02) * z) + y * ((a.i01 + b.i01) * x + (a.i11 + b.i11) * y + (a.i12 + b.i12) * z) + z * ((a.i02 + b.i02) * x + (a.i12 + b.i12) * y + (a.i22 + b.i22) * z);
        if (k < 1e-9f) return 0f;
        float w = (b.wx - a.wx) * x + (b.wy - a.wy) * y + (b.wz - a.wz) * z;
        float gap = low ? c : -c, bi = 0f, ms = 1f, is = 0f;       // gap > 0: still free
        if (gap > 0f) bi = gap / h; else if (bias) { bi = Math.max(softJ[0] * gap, -8f); ms = softJ[1]; is = softJ[2]; }
        float s = low ? 1f : -1f;
        float ac = acc * s, j = -ms * (w * s + bi) / k - is * ac, n = Math.max(0f, ac + j);
        j = (n - ac) * s;
        turn(a, b, x * j, y * j, z * j);
        return n * s;
    }

    // ---------------------------------------------------------------------------------- queries ----

    /** Closest hit along a ray, or null. Shapes must match the mask; bodies whose user is skip are ignored. */
    public Hit ray(float x, float y, float z, float dx, float dy, float dz, float max, int mask, Object skip) {
        Hit h = new Hit();
        h.t = max;
        for (int l = 0; l < 2; l++) {
            ArrayList<Body> list = l == 0 ? statics : movers; int cerca = l == 0 ? cerca(grid, big, x, y, z, dx, dy, dz, max) : cerca(red, grandes, x, y, z, dx, dy, dz, h.t), n = cerca >= 0 ? cerca : list.size();
            for (int i = 0; i < n; i++) {
                Body b = cerca >= 0 ? cand[i] : list.get(i);
                if (skip != null && b.user == skip) continue;
                if (!slab(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, x, y, z, dx, dy, dz, h.t)) continue;
                for (int k = 0; k < b.shapes.size(); k++) {
                    Shape s = b.shapes.get(k);
                    if ((s.cat & mask) == 0 || s.sensor) continue;
                    if (s.type == Shape.CAPSULE) rayCap(h, s, x, y, z, dx, dy, dz); else rayHull(h, s, x, y, z, dx, dy, dz);
                }
            }
        }
        if (h.body == null) return null;
        h.x = x + dx * h.t; h.y = y + dy * h.t; h.z = z + dz * h.t;
        return h;
    }
    public Hit ray(V o, V d, float max, int mask, Object skip) { return ray(o.x, o.y, o.z, d.x, d.y, d.z, max, mask, skip); }

    private int ordenes; private Body[] cand = new Body[64];
    /** Bodies of a grid that a short ray may meet, in the order they were added; -1 when it is long and it pays to look at all of them. */
    private int cerca(ArrayList<Body>[] grid, ArrayList<Body> big, float x, float y, float z, float dx, float dy, float dz, float max) {
        float ex = x + dx * max, ez = z + dz * max; int x0 = cell(Math.min(x, ex)), x1 = cell(Math.max(x, ex)), z0 = cell(Math.min(z, ez)), z1 = cell(Math.max(z, ez)); if ((x1 - x0 + 1) * (z1 - z0 + 1) > 24) return -1;
        int n = 0; stamp++; for (int k = 0; k < big.size(); k++) n = apunta(big.get(k), n, x, y, z, dx, dy, dz, max);
        for (int j = z0; j <= z1; j++) for (int i = x0; i <= x1; i++) { ArrayList<Body> g = grid[j * CELLS + i]; if (g != null) for (int k = 0; k < g.size(); k++) n = apunta(g.get(k), n, x, y, z, dx, dy, dz, max); }
        for (int i = 1; i < n; i++) { Body b = cand[i]; int j = i - 1; while (j >= 0 && cand[j].orden > b.orden) { cand[j + 1] = cand[j]; j--; } cand[j + 1] = b; }
        return n;
    }
    private int apunta(Body b, int n, float x, float y, float z, float dx, float dy, float dz, float max) {
        if (!slab(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, x, y, z, dx, dy, dz, max)) return n; if (b.id >= seen.length) seen = Arrays.copyOf(seen, b.id + 1024); if (seen[b.id] == stamp) return n; seen[b.id] = stamp;
        if (n == cand.length) cand = Arrays.copyOf(cand, n * 2); cand[n] = b; return n + 1;
    }
    /** Whether something fixed is nearer than r to that point (measured to the planes of each shape: enough to know where a person fits). */
    public boolean ocupa(float x, float y, float z, float r) {
        for (int k = 0; k < big.size(); k++) if (toca(big.get(k), x, y, z, r)) return true; int x0 = cell(x - r), x1 = cell(x + r), z0 = cell(z - r), z1 = cell(z + r);
        for (int j = z0; j <= z1; j++) for (int i = x0; i <= x1; i++) { ArrayList<Body> g = grid[j * CELLS + i]; if (g != null) for (int k = 0; k < g.size(); k++) if (toca(g.get(k), x, y, z, r)) return true; } return false;
    }
    private static boolean toca(Body b, float x, float y, float z, float r) {
        if (x < b.minX - r || x > b.maxX + r || z < b.minZ - r || z > b.maxZ + r || y < b.minY - r || y > b.maxY + r) return false;
        for (int k = 0; k < b.shapes.size(); k++) {
            Shape s = b.shapes.get(k); if (s.sensor) continue; float d;
            if (s.type == Shape.CAPSULE) { float px = x - s.cx, py = y - s.cy, pz = z - s.cz, t = V.clamp(px * s.ax + py * s.ay + pz * s.az, -s.h, s.h); px -= s.ax * t; py -= s.ay * t; pz -= s.az * t; d = (float) Math.sqrt(px * px + py * py + pz * pz) - s.r; }
            else { d = -1e9f; Hull u = s.hull; for (int f = 0; f < u.nf; f++) { int v = u.faces[f][0] * 3; d = Math.max(d, (x - s.wv[v]) * s.wn[f * 3] + (y - s.wv[v + 1]) * s.wn[f * 3 + 1] + (z - s.wv[v + 2]) * s.wn[f * 3 + 2]); } }
            if (d < r) return true;
        } return false;
    }
    /** A fixed body that only counts inside this box: the top of a huge ball makes a hill. */
    public void recorta(Body b, float x0, float y0, float z0, float x1, float y1, float z1) {
        toGrid(b, false); for (int k = 0; k < b.shapes.size(); k++) { Shape s = b.shapes.get(k); s.minX = Math.max(s.minX, x0); s.minY = Math.max(s.minY, y0); s.minZ = Math.max(s.minZ, z0); s.maxX = Math.min(s.maxX, x1); s.maxY = Math.min(s.maxY, y1); s.maxZ = Math.min(s.maxZ, z1); } bounds(b); toGrid(b, true);
    }

    private static boolean slab(float ax, float ay, float az, float bx, float by, float bz, float x, float y, float z, float dx, float dy, float dz, float max) {
        float t0 = 0f, t1 = max;
        if (Math.abs(dx) < 1e-9f) { if (x < ax || x > bx) return false; } else { float i = 1f / dx, a = (ax - x) * i, b = (bx - x) * i; if (a > b) { float t = a; a = b; b = t; } if (a > t0) t0 = a; if (b < t1) t1 = b; if (t0 > t1) return false; }
        if (Math.abs(dy) < 1e-9f) { if (y < ay || y > by) return false; } else { float i = 1f / dy, a = (ay - y) * i, b = (by - y) * i; if (a > b) { float t = a; a = b; b = t; } if (a > t0) t0 = a; if (b < t1) t1 = b; if (t0 > t1) return false; }
        if (Math.abs(dz) < 1e-9f) { if (z < az || z > bz) return false; } else { float i = 1f / dz, a = (az - z) * i, b = (bz - z) * i; if (a > b) { float t = a; a = b; b = t; } if (a > t0) t0 = a; if (b < t1) t1 = b; if (t0 > t1) return false; }
        return true;
    }
    private static void rayHull(Hit h, Shape s, float x, float y, float z, float dx, float dy, float dz) {
        float t0 = 0f, t1 = h.t; int face = -1;
        Hull u = s.hull;
        for (int f = 0; f < u.nf; f++) {
            float nx = s.wn[f * 3], ny = s.wn[f * 3 + 1], nz = s.wn[f * 3 + 2]; int v = u.faces[f][0] * 3;
            float d = (s.wv[v] - x) * nx + (s.wv[v + 1] - y) * ny + (s.wv[v + 2] - z) * nz, k = dx * nx + dy * ny + dz * nz;
            if (Math.abs(k) < 1e-9f) { if (d < 0f) return; continue; }
            float t = d / k;
            if (k < 0f) { if (t > t0) { t0 = t; face = f; } } else if (t < t1) t1 = t;
            if (t0 > t1) return;
        }
        if (face < 0) return;
        h.t = t0; h.body = s.body; h.shape = s; h.nx = s.wn[face * 3]; h.ny = s.wn[face * 3 + 1]; h.nz = s.wn[face * 3 + 2];
    }
    private static void rayCap(Hit h, Shape s, float x, float y, float z, float dx, float dy, float dz) {
        // side
        float ox = x - s.cx, oy = y - s.cy, oz = z - s.cz, da = dx * s.ax + dy * s.ay + dz * s.az, oa = ox * s.ax + oy * s.ay + oz * s.az;
        float px = dx - s.ax * da, py = dy - s.ay * da, pz = dz - s.az * da, qx = ox - s.ax * oa, qy = oy - s.ay * oa, qz = oz - s.az * oa;
        float a = px * px + py * py + pz * pz, b = px * qx + py * qy + pz * qz, c = qx * qx + qy * qy + qz * qz - s.r * s.r;
        if (a > 1e-9f && s.h > 0f) {
            float D = b * b - a * c;
            if (D >= 0f) {
                float t = (-b - (float) Math.sqrt(D)) / a, m = oa + da * t;
                if (t >= 0f && t < h.t && Math.abs(m) <= s.h) { h.t = t; h.body = s.body; h.shape = s; float k = 1f / s.r; h.nx = (qx + px * t) * k; h.ny = (qy + py * t) * k; h.nz = (qz + pz * t) * k; }
            }
        }
        for (int e = -1; e <= 1; e += 2) {
            float cx = ox - s.ax * s.h * e, cy = oy - s.ay * s.h * e, cz = oz - s.az * s.h * e;
            float B = cx * dx + cy * dy + cz * dz, C = cx * cx + cy * cy + cz * cz - s.r * s.r, D = B * B - C;
            if (D < 0f) continue;
            float t = -B - (float) Math.sqrt(D);
            if (t < 0f || t >= h.t) continue;
            h.t = t; h.body = s.body; h.shape = s; float k = 1f / s.r; h.nx = (cx + dx * t) * k; h.ny = (cy + dy * t) * k; h.nz = (cz + dz * t) * k;
            if (s.h == 0f) break;
        }
    }

    /** Movers whose bounds come within r of a point. */
    public ArrayList<Body> near(float x, float y, float z, float r, ArrayList<Body> out) {
        out.clear();
        for (int i = 0; i < movers.size(); i++) {
            Body b = movers.get(i);
            float dx = Math.max(0f, Math.max(b.minX - x, x - b.maxX)), dy = Math.max(0f, Math.max(b.minY - y, y - b.maxY)), dz = Math.max(0f, Math.max(b.minZ - z, z - b.maxZ));
            if (dx * dx + dy * dy + dz * dz <= r * r) out.add(b);
        }
        return out;
    }
    /** Fixed bodies near a point. */
    public ArrayList<Body> nearStatic(float x, float y, float z, float r, ArrayList<Body> out) {
        out.clear();
        for (int i = 0; i < statics.size(); i++) {
            Body b = statics.get(i);
            float dx = Math.max(0f, Math.max(b.minX - x, x - b.maxX)), dy = Math.max(0f, Math.max(b.minY - y, y - b.maxY)), dz = Math.max(0f, Math.max(b.minZ - z, z - b.maxZ));
            if (dx * dx + dy * dy + dz * dz <= r * r) out.add(b);
        }
        return out;
    }
    public ArrayList<Contact> contacts() { return cur; }
    /** What does not move. */
    public ArrayList<Body> fijos() { return statics; }
}
