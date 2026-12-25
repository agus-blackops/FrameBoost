package wallop.anim;

import wallop.math.Q;
import wallop.math.V;

/** The skeleton everybody shares: 15 bones whose axes match the world in the rest pose (arms 45 degrees down, facing -Z). */
public final class Esq {
    private Esq() { }
    public static final int PELVIS = 0, PECHO = 1, CABEZA = 2, BRAZO_I = 3, ANTE_I = 4, MANO_I = 5, BRAZO_D = 6, ANTE_D = 7, MANO_D = 8, MUSLO_I = 9, PIERNA_I = 10, PIE_I = 11, MUSLO_D = 12, PIERNA_D = 13, PIE_D = 14, N = 15;
    public static final int[] PADRE = {-1, 0, 1, 1, 3, 4, 1, 6, 7, 0, 9, 10, 0, 12, 13};
    public static final V[] PIV = new V[N];
    /** Turns the arms from the rest pose to hanging straight down. */
    static final Q CUELGA_I = new Q().axis(0, 0, 1, 0.7853982f), CUELGA_D = new Q().axis(0, 0, 1, -0.7853982f);
    public static final float PIERNA = 0.86f;            // hip to ankle
    /** A bone and everything that hangs from it, as bits. */
    public static int rama(int h) { int m = 1 << h; for (int i = h + 1; i < N; i++) if ((m >> PADRE[i] & 1) != 0) m |= 1 << i; return m; }
    static {
        float[][] p = {{0, .95f, 0}, {0, 1.08f, 0}, {0, 1.455f, .005f}};
        for (int i = 0; i < 3; i++) PIV[i] = new V(p[i][0], p[i][1], p[i][2]);
        for (int s = 0; s < 2; s++) {
            float d = s == 0 ? -1 : 1, k = 0.70710678f; float[] a = {0, .27f, .52f};
            for (int i = 0; i < 3; i++) PIV[3 + s * 3 + i] = new V(d * (.185f + k * a[i]), 1.385f - k * a[i], 0);
            PIV[9 + s * 3] = new V(d * .098f, .90f, 0); PIV[10 + s * 3] = new V(d * .098f, .49f, 0); PIV[11 + s * 3] = new V(d * .098f, .09f, .01f);
        }
    }
}
