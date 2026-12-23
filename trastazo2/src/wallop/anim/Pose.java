package wallop.anim;

import wallop.math.Q;
import wallop.math.V;

/**
 * A body posture as a list of joint angles, easy to write by hand and to mix, and what comes out of it:
 * local rotations of the bones and their place in the world.
 */
public final class Pose {
    /** Angles: hips lift, pitch, yaw, roll; back; head; arms (forwards, out, twist, elbow, wrist); legs (forwards, out, twist, knee, ankle).
     *  MODO: 0 the lowest foot carries the body; 1 the hips are CADERA metres over (or under) their place when standing. */
    public static final int ALTO = 0, CP = 1, CY = 2, CR = 3, EP = 4, EY = 5, ER = 6, HP = 7, HY = 8, HR = 9, BI = 10, BD = 15, PI = 20, PD = 25, MODO = 30, CADERA = 31, N = 32;
    public final float[] a = new float[N];
    public final Q[] local = new Q[Esq.N], world = new Q[Esq.N];
    public final V[] pos = new V[Esq.N];
    public final V root = new V(); public final Q rot = new Q();
    private final Q t1 = new Q(), t2 = new Q(), t3 = new Q(); private final V v = new V();

    public Pose() { for (int i = 0; i < Esq.N; i++) { local[i] = new Q(); world[i] = new Q(); pos[i] = new V(); } }

    public void towards(float[] b, float k) { for (int i = 0; i < N; i++) a[i] += (b[i] - a[i]) * k; }

    /** Angles to bone rotations. Leaning forwards is positive everywhere. */
    public void solve() {
        local[0].euler(-a[CP], a[CY], a[CR]); local[1].euler(-a[EP], a[EY], a[ER]); local[2].euler(-a[HP], a[HY], a[HR]);
        for (int s = 0; s < 2; s++) {
            int o = s == 0 ? BI : BD, b = s == 0 ? Esq.BRAZO_I : Esq.BRAZO_D; float d = s == 0 ? -1f : 1f; Q h = s == 0 ? Esq.CUELGA_I : Esq.CUELGA_D;
            // shoulder: twist along the arm, then out to the side, then forwards
            t1.axis(1, 0, 0, a[o]); t2.axis(0, 0, 1, a[o + 1] * d); t3.axis(0, 1, 0, -a[o + 2] * d); t1.mul(t1, t2); t1.mul(t1, t3); local[b].mul(t1, h);
            t1.conj(h); t2.axis(1, 0, 0, a[o + 3]); t1.mul(t1, t2); local[b + 1].mul(t1, h);
            t1.conj(h); t2.axis(0, 0, 1, -a[o + 4] * d); t1.mul(t1, t2); local[b + 2].mul(t1, h);
            o = s == 0 ? PI : PD; b = s == 0 ? Esq.MUSLO_I : Esq.MUSLO_D;
            t1.axis(1, 0, 0, a[o]); t2.axis(0, 0, 1, a[o + 1] * d); t3.axis(0, 1, 0, -a[o + 2] * d); t1.mul(t1, t2); local[b].mul(t1, t3);
            local[b + 1].axis(1, 0, 0, -a[o + 3]); local[b + 2].axis(1, 0, 0, a[o + 4]);
        }
    }

    /** Places the bones: root is the point on the floor under the body, rot its heading. grounded: the lower foot rests on the floor. */
    public void place(boolean grounded) {
        chain();
        if (grounded) {
            float low = Math.min(sole(Esq.PIE_I), sole(Esq.PIE_D)), d = root.y - low + a[ALTO], m = Math.max(0, Math.min(1, a[MODO]));
            if (m > 0) { float r = Math.min(Math.min(pos[Esq.PIERNA_I].y, pos[Esq.PIERNA_D].y) - .055f, Math.min(low + .015f, pos[0].y - .10f)); d += (Math.max(a[CADERA] + a[ALTO], root.y - r) - d) * m; }
            for (int i = 0; i < Esq.N; i++) pos[i].y += d;
        }
    }
    private float sole(int f) {          // lowest of heel and toe
        world[f].rot(0, -.09f, .07f, v); float h = pos[f].y + v.y; world[f].rot(0, -.09f, -.17f, v); return Math.min(h, pos[f].y + v.y);
    }
    private void chain() {
        world[0].mul(rot, local[0]); rot.rot(0, Esq.PIV[0].y, 0, v); pos[0].set(root).add(v);
        for (int i = 1; i < Esq.N; i++) { int p = Esq.PADRE[i]; world[i].mul(world[p], local[i]); V a = Esq.PIV[i], b = Esq.PIV[p]; world[p].rot(a.x - b.x, a.y - b.y, a.z - b.z, v); pos[i].set(pos[p]).add(v); }
    }
    /** The same chain hanging from a given hip position and rotation. */
    public void placeAt(V hips, Q hipRot) {
        world[0].set(hipRot); pos[0].set(hips);
        for (int i = 1; i < Esq.N; i++) { int p = Esq.PADRE[i]; world[i].mul(world[p], local[i]); V a = Esq.PIV[i], b = Esq.PIV[p]; world[p].rot(a.x - b.x, a.y - b.y, a.z - b.z, v); pos[i].set(pos[p]).add(v); }
    }
    private final V w1 = new V(), w2 = new V(), w3 = new V(), w4 = new V();
    /** Bends a leg so that its ankle gets to a place. n: which way the floor looks there (or null). */
    public void pierna(int s, V t, V n) {
        int m = s == 0 ? Esq.MUSLO_I : Esq.MUSLO_D, k = m + 1, f = m + 2; V H = pos[m], K = pos[k], A = pos[f]; float L1 = K.dist(H), L2 = A.dist(K); w1.set(t).sub(H); float d = w1.len(); if (d < .12f) return; w1.mul(1 / d); d = Math.min(d, (L1 + L2) * .999f); if (d < Math.abs(L1 - L2) + .02f) d = Math.abs(L1 - L2) + .02f;
        float c = (L1 * L1 - L2 * L2 + d * d) / (2 * d), h = (float) Math.sqrt(Math.max(0, L1 * L1 - c * c)); world[0].rot(0, 0, -.05f, w2); w2.add(K).sub(H); w2.mad(w1, -w2.dot(w1)); if (w2.len2() < 1e-7f) return; w2.norm();
        w3.set(H).mad(w1, c).mad(w2, h); w4.set(K).sub(H).norm(); w2.set(w3).sub(H).norm(); t1.fromTo(w4, w2); world[m].mul(t1, t2.set(world[m]));                        // the knee
        w4.set(A).sub(K).norm(); K.set(w3); w3.set(H).mad(w1, d); w2.set(w3).sub(K).norm(); t1.fromTo(w4, w2); world[k].mul(t1, t2.set(world[k])); A.set(w3);
        if (n != null) { t1.fromTo(w4.set(0, 1, 0), n); world[f].mul(t1, t2.set(world[f])); }
        for (int i = m; i <= f; i++) { t1.conj(world[Esq.PADRE[i]]); local[i].mul(t1, world[i]); }
    }
    /** Point given in the rest pose, carried by a bone. */
    public V point(int bone, float x, float y, float z, V o) { V p = Esq.PIV[bone]; world[bone].rot(x - p.x, y - p.y, z - p.z, o); return o.add(pos[bone]); }

    /** Skinning matrices (3 rows of 4 per bone). */
    public void skin(float[] m) {
        for (int i = 0; i < Esq.N; i++) {
            Q q = world[i]; V p = Esq.PIV[i]; int o = i * 12;
            float x = q.x, y = q.y, z = q.z, w = q.w;
            m[o] = 1 - 2 * (y * y + z * z); m[o + 1] = 2 * (x * y - w * z); m[o + 2] = 2 * (x * z + w * y);
            m[o + 4] = 2 * (x * y + w * z); m[o + 5] = 1 - 2 * (x * x + z * z); m[o + 6] = 2 * (y * z - w * x);
            m[o + 8] = 2 * (x * z - w * y); m[o + 9] = 2 * (y * z + w * x); m[o + 10] = 1 - 2 * (x * x + y * y);
            for (int r = 0; r < 3; r++) { int k = o + r * 4; m[k + 3] = (r == 0 ? pos[i].x : r == 1 ? pos[i].y : pos[i].z) - (m[k] * p.x + m[k + 1] * p.y + m[k + 2] * p.z); }
        }
    }
}
