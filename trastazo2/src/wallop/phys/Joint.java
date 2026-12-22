package wallop.phys;

import wallop.math.Q;
import wallop.math.V;

/**
 * Joint between two bodies (b may hang from a, or a may be null for a point of the world).
 * BALL: shoulder with cone and twist limits. HINGE: one axis with an angle range. WELD: rigid. GRAB: soft pull to a point.
 * Any of them can carry a muscle: a spring that turns b towards a wanted orientation relative to a.
 */
public final class Joint {
    public static final int BALL = 0, HINGE = 1, WELD = 2, GRAB = 3;

    public final int type;
    public final Body a, b;
    public final V la = new V(), lb = new V();       // anchors in each body
    public final V axA = new V(0, 1, 0), axB = new V(0, 1, 0);   // hinge axis, or bone axis for the cone
    public final Q rel = new Q();                     // orientation of b seen from a when it was made
    public boolean limits;
    public float swing = 1f, lo = -1f, hi = 1f;       // cone angle; hinge or twist range
    // muscle
    public final Q want = new Q();
    public float muscleHz, muscleZeta = 1f, muscleMax;
    // grab
    public final V target = new V();
    public float hz = 6f, zeta = 1f, maxForce = 1e9f;
    /** Force that snaps it (newtons, 0 = never). */
    public float breakForce;
    public boolean broken;
    /** Largest force of the last step, for effects. */
    public float load;

    float jx, jy, jz, ax, ay, az, js, jt, mx, my, mz, jw;
    final float[] ki = new float[6];

    private Joint(int t, Body a, Body b) { type = t; this.a = a; this.b = b; }

    private static Joint make(int t, Body a, Body b, V p) {
        Joint j = new Joint(t, a, b);
        if (a != null) a.toLocal(p.x, p.y, p.z, j.la); else j.la.set(p);
        b.toLocal(p.x, p.y, p.z, j.lb);
        Q qa = new Q(), qb = new Q();
        if (a != null) a.rot(qa);
        b.rot(qb);
        j.rel.mul(new Q().conj(qa), qb).norm();
        j.want.set(j.rel);
        return j;
    }
    public static Joint ball(Body a, Body b, V p, V cone, V bone, float swing, float twist) {
        Joint j = make(BALL, a, b, p);
        a.toLocal(a.px + cone.x, a.py + cone.y, a.pz + cone.z, j.axA).norm();
        b.toLocal(b.px + bone.x, b.py + bone.y, b.pz + bone.z, j.axB).norm();
        j.swing = swing; j.lo = -twist; j.hi = twist; j.limits = true;
        return j;
    }
    public static Joint hinge(Body a, Body b, V p, V axis, float lo, float hi) {
        Joint j = make(HINGE, a, b, p);
        if (a != null) a.toLocal(a.px + axis.x, a.py + axis.y, a.pz + axis.z, j.axA).norm(); else j.axA.set(axis).norm();
        b.toLocal(b.px + axis.x, b.py + axis.y, b.pz + axis.z, j.axB).norm();
        j.lo = lo; j.hi = hi; j.limits = lo < hi;
        return j;
    }
    public static Joint weld(Body a, Body b, V p) { return make(WELD, a, b, p); }
    public static Joint grab(Body b, V p) { Joint j = make(GRAB, null, b, p); j.target.set(p); return j; }
    public Joint muscle(float hz, float zeta, float max) { muscleHz = hz; muscleZeta = zeta; muscleMax = max; return this; }
    public Joint strength(float f) { breakForce = f; return this; }
}
