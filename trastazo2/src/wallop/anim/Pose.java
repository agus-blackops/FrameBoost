package wallop.anim;

import wallop.math.Q;
import wallop.math.V;

/**
 * A body posture as a list of joint angles, easy to write by hand and to mix, and what comes out of it:
 * local rotations of the bones and their place in the world.
 */
public final class Pose {
    /** Angles: hips lift, pitch, yaw, roll; back; head; arms (forwards, out, twist, elbow, wrist); legs (forwards, out, twist, knee, ankle). */
    public static final int ALTO = 0, CP = 1, CY = 2, CR = 3, EP = 4, EY = 5, ER = 6, HP = 7, HY = 8, HR = 9, BI = 10, BD = 15, PI = 20, PD = 25, N = 30;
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
            float low = Math.min(sole(Esq.PIE_I), sole(Esq.PIE_D)), d = root.y - low + a[ALTO];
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
