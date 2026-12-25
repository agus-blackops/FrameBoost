package wallop.anim;

import wallop.math.Q;
import wallop.math.V;
import wallop.phys.Body;
import wallop.phys.Joint;
import wallop.phys.Shape;
import wallop.phys.World;

/** The body when nobody controls it: 13 rigid parts with human limits and muscles that can aim for a posture. */
public final class Muneco {
    /** Bones that have a body (the hands go with the forearms). */
    static final int[] HUESO = {0, 1, 2, 3, 4, 6, 7, 9, 10, 11, 12, 13, 14};
    private static final float[] KG = {11, 21, 6, 2.6f, 2.3f, 2.6f, 2.3f, 8, 4, 1.6f, 8, 4, 1.6f};
    private static int groups = 1000;

    public final World w;
    public final Body[] b = new Body[Esq.N];
    public final Joint[] j = new Joint[Esq.N];
    private final V[] cen = new V[Esq.N];
    public float strength = 1f;
    private final V t = new V(), u = new V(); private final Q q = new Q();

    public Muneco(World w, Object user, int cat, int mask) {
        this.w = w; int g = ++groups;
        for (int i = 0; i < HUESO.length; i++) {
            int h = HUESO[i]; V p = Esq.PIV[h], c = new V(p); Shape s; Q turn = null;
            switch (h) {
                case Esq.PELVIS: c.set(0, .96f, 0); s = Shape.capsule(.108f, .05f).turn(new Q().axis(0, 0, 1, 1.5708f)); break;
                case Esq.PECHO: c.set(0, 1.25f, .005f); s = Shape.capsule(.128f, .075f); break;
                case Esq.CABEZA: c.set(0, 1.60f, .005f); s = Shape.sphere(.158f); break;
                case Esq.BRAZO_I: case Esq.BRAZO_D: c.set(p).add(Esq.PIV[h + 1]).mul(.5f); s = Shape.capsule(.055f, .095f).turn(new Q().axis(0, 0, 1, h == Esq.BRAZO_I ? -.7854f : .7854f)); break;
                case Esq.ANTE_I: case Esq.ANTE_D: { V m = Esq.PIV[h + 1]; float d = h == Esq.ANTE_I ? -1 : 1; c.set(p).add(m).mul(.5f).add(d * .035f, -.035f, 0); s = Shape.capsule(.048f, .135f).turn(new Q().axis(0, 0, 1, h == Esq.ANTE_I ? -.7854f : .7854f)); break; }
                case Esq.MUSLO_I: case Esq.MUSLO_D: c.set(p.x, .695f, 0); s = Shape.capsule(.075f, .14f); break;
                case Esq.PIERNA_I: case Esq.PIERNA_D: c.set(p.x, .29f, .004f); s = Shape.capsule(.058f, .145f); break;
                default: c.set(p.x, .052f, -.045f); s = Shape.capsule(.048f, .085f).turn(new Q().axis(1, 0, 0, 1.5708f));
            }
            cen[h] = c; s.group = g; s.friction = .62f; s.bounce = .06f; s.cat = cat; s.mask = mask; s.surface = SUPERFICIE;
            Body o = new Body().add(s).at(c); o.user = user; o.angDamp = .6f; o.linDamp = .04f; o.build(KG[i]); b[h] = o;
        }
        V up = new V(0, 1, 0), dn = new V(0, -1, 0);
        for (int h : HUESO) {
            if (h == 0) continue;
            int p = Esq.PADRE[h]; Joint k; V at = Esq.PIV[h];
            switch (h) {
                case Esq.PECHO: k = Joint.ball(b[p], b[h], at, new V(0, 1, -.22f).norm(), up, .72f, .6f).muscle(9, 1.1f, 160); break;
                case Esq.CABEZA: k = Joint.ball(b[p], b[h], at, new V(0, 1, -.1f).norm(), up, .72f, 1.0f).muscle(8, 1.1f, 32); break;
                case Esq.BRAZO_I: case Esq.BRAZO_D: { float d = h == Esq.BRAZO_I ? -1 : 1; k = Joint.ball(b[p], b[h], at, new V(d * .75f, .12f, -.75f).norm(), new V(d * .7071f, -.7071f, 0), 1.75f, 1.35f).muscle(7, 1.1f, 48); break; }
                case Esq.ANTE_I: case Esq.ANTE_D: k = Joint.hinge(b[p], b[h], at, new V(1, 0, 0), -.05f, 2.5f); { float d = h == Esq.ANTE_I ? -1 : 1; Q c = d < 0 ? Esq.CUELGA_I : Esq.CUELGA_D; V ax = new Q().conj(c).rot(1, 0, 0, new V()); k = Joint.hinge(b[p], b[h], at, ax, -.05f, 2.5f).muscle(7, 1.1f, 30); } break;
                case Esq.MUSLO_I: case Esq.MUSLO_D: { float d = h == Esq.MUSLO_I ? -1 : 1; k = Joint.ball(b[p], b[h], at, new V(d * .22f, -.80f, -.62f).norm(), dn, 1.22f, .7f).muscle(8, 1.1f, 130); break; }
                case Esq.PIERNA_I: case Esq.PIERNA_D: k = Joint.hinge(b[p], b[h], at, new V(1, 0, 0), -2.45f, .04f).muscle(8, 1.1f, 80); break;
                default: k = Joint.ball(b[p], b[h], at, new V(0, 1, 0), up, .7f, .35f).muscle(8, 1.1f, 22);
            }
            j[h] = k;
        }
    }
    /** Gameplay surface code of flesh and clothes. */
    public static int SUPERFICIE = 9;

    /** Takes over from a posture: every part appears where the animation had it, with this velocity. */
    public void start(Pose p, V vel, V spin) {
        for (int h : HUESO) {
            Body o = b[h]; if (o == null) continue; V c = cen[h], pi = Esq.PIV[h];
            p.world[h].rot(c.x - pi.x, c.y - pi.y, c.z - pi.z, t).add(p.pos[h]);
            o.at(t).turn(p.world[h]); o.build(o.mass);
            float x = t.x - p.pos[0].x, y = t.y - p.pos[0].y, z = t.z - p.pos[0].z;
            o.vx = vel.x + spin.y * z - spin.z * y; o.vy = vel.y + spin.z * x - spin.x * z; o.vz = vel.z + spin.x * y - spin.y * x; o.wx = spin.x; o.wy = spin.y; o.wz = spin.z;
            o.asleep = false; w.add(o);
        }
        for (int h : HUESO) if (j[h] != null) w.add(j[h]);
    }
    public void stop() { for (int h : HUESO) if (b[h] != null) w.remove(b[h]); }

    // ------------------------------------------------------------------------------ parts that come off ----

    /** Before starting: this body no longer has those bones. */
    public void sin(int bones) { for (int h : HUESO) if ((bones >> h & 1) != 0) { b[h] = null; j[h] = null; } }
    /** A limb on its own, still in the world: it bends where it always did. */
    public static final class Resto {
        public final Body[] b = new Body[Esq.N]; private final V[] cen; private final V t = new V(), u = new V(); private final Q q = new Q();
        Resto(V[] c) { cen = c; }
        public void read(Pose p, float k) {
            for (int h = 0; h < Esq.N; h++) {
                if (b[h] == null) { if (h == Esq.MANO_I || h == Esq.MANO_D) { int a = h - 1; if (b[a] != null) { V x = Esq.PIV[h], y = Esq.PIV[a]; p.world[h].set(p.world[a]); p.world[a].rot(x.x - y.x, x.y - y.y, x.z - y.z, u); p.pos[h].set(p.pos[a]).add(u); } } continue; }
                V c = cen[h], pi = Esq.PIV[h]; b[h].rotAt(k, p.world[h]); b[h].posAt(k, t); p.world[h].rot(pi.x - c.x, pi.y - c.y, pi.z - c.z, u); p.pos[h].set(t).add(u);
            }
        }
        public boolean asleep() { for (Body o : b) if (o != null && !o.asleep) return false; return true; }
        public void quita(World w) { for (Body o : b) if (o != null) w.remove(o); }
    }
    /** Lets go of a bone and what hangs from it. Its parts stay in the world, limp. */
    public Resto corta(int h) {
        Resto r = new Resto(cen); if (j[h] != null) { w.remove(j[h]); j[h] = null; } int m = Esq.rama(h);
        for (int i : HUESO) if ((m >> i & 1) != 0 && b[i] != null) { r.b[i] = b[i]; b[i] = null; if (j[i] != null) j[i].muscleMax = 0; j[i] = null; r.b[i].wake(); }
        return r;
    }

    /** Muscles aim for the posture p with strength s (0 = limp). */
    public void aim(Pose p, float s) {
        for (int h : HUESO) {
            if (h == 0 || j[h] == null) continue;
            float k = h == Esq.CABEZA ? 32 : h == Esq.PECHO ? 160 : h == Esq.MUSLO_I || h == Esq.MUSLO_D ? 130 : h == Esq.PIERNA_I || h == Esq.PIERNA_D ? 80 : h == Esq.PIE_I || h == Esq.PIE_D ? 22 : h == Esq.BRAZO_I || h == Esq.BRAZO_D ? 48 : 30;
            j[h].want.set(p.local[h]); j[h].muscleMax = k * s * strength;
        }
    }
    /** Copies where the parts are into a posture (smoothed between steps by k). */
    public void read(Pose p, float k) {
        for (int h : HUESO) {
            Body o = b[h]; V c = cen[h], pi = Esq.PIV[h]; if (o == null) { int a = Esq.PADRE[h]; V y = Esq.PIV[a]; p.world[h].mul(p.world[a], p.local[h]); p.world[a].rot(pi.x - y.x, pi.y - y.y, pi.z - y.z, u); p.pos[h].set(p.pos[a]).add(u); continue; } o.rotAt(k, p.world[h]); o.posAt(k, t);
            p.world[h].rot(pi.x - c.x, pi.y - c.y, pi.z - c.z, u); p.pos[h].set(t).add(u);
        }
        for (int s = 0; s < 2; s++) { int h = s == 0 ? Esq.MANO_I : Esq.MANO_D, a = h - 1; p.world[h].mul(p.world[a], p.local[h].id()); V x = Esq.PIV[h], y = Esq.PIV[a]; p.world[a].rot(x.x - y.x, x.y - y.y, x.z - y.z, u); p.pos[h].set(p.pos[a]).add(u); }
        for (int i = 1; i < Esq.N; i++) { q.conj(p.world[Esq.PADRE[i]]); p.local[i].mul(q, p.world[i]).norm(); }
    }
    public V center(V o) { return b[Esq.PECHO].pos(o).lerp(b[0].pos(t), .5f); }
    public V velocity(V o) { o.set(0, 0, 0); float m = 0; for (int h : HUESO) { Body x = b[h]; if (x == null) continue; o.add(x.vx * x.mass, x.vy * x.mass, x.vz * x.mass); m += x.mass; } return o.mul(1f / m); }
    public void push(float x, float y, float z) { for (int h : HUESO) { Body o = b[h]; if (o == null) continue; o.wake(); o.vx += x; o.vy += y; o.vz += z; } }
    /** Turns the whole body around its centre. */
    public void spin(float x, float y, float z) {
        center(t); float cx = t.x, cy = t.y, cz = t.z;
        for (int h : HUESO) { Body o = b[h]; if (o == null) continue; o.wake(); float rx = o.px - cx, ry = o.py - cy, rz = o.pz - cz; o.wx += x; o.wy += y; o.wz += z; o.vx += y * rz - z * ry; o.vy += z * rx - x * rz; o.vz += x * ry - y * rx; }
    }
    public boolean asleep() { return b[0].asleep; }
    /** Is it touching anything? */
    public boolean touching() { for (int h : HUESO) if (b[h] != null && w.steps - b[h].touchStep < 3) return true; return false; }
    public boolean faceDown() { V d = b[Esq.PECHO].dir(0, 0, -1, t); return d.y < 0f; }
}
