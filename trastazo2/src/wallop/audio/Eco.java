package wallop.audio;

/** The sound of a place: eight delays that feed each other (a room that rings) and one far wall that answers. */
final class Eco {
    private static final int HZ = Mezcla.HZ, N = 8, MAX = 1 << 13, LEJOS = 1 << 15; private static final int[] LARGO = {1123, 1367, 1609, 1861, 2153, 2477, 2833, 3259};
    private final float[][] d = new float[N][MAX]; private final float[] lp = new float[N], x = new float[N], g = new float[N]; private final float[] pared = new float[LEJOS]; private int k; private float pl, dura = -1, nivel, muro, t;

    /** Adds to L and R the answer of the place to s. nivel: how much; dura: seconds until it dies; brillo: 0 dull, 1 bright; tMuro, nMuro: the far wall. */
    void suma(float[] s, float[] L, float[] R, int n, float quiereNivel, float dura, float brillo, float tMuro, float nMuro) {
        if (quiereNivel < .001f && nivel < .001f && nMuro < .001f && muro < .001f) return; if (Math.abs(dura - this.dura) > .02f) { this.dura = dura; for (int i = 0; i < N; i++) g[i] = (float) Math.pow(10, -3.0 * LARGO[i] / (HZ * Math.max(.08, dura))); }
        float c = .12f + .7f * brillo; if (t <= 0) t = tMuro; for (int j = 0; j < n; j++) {
            nivel += (quiereNivel - nivel) * .0002f; muro += (nMuro - muro) * .0002f; t += (tMuro - t) * .00005f; float in = s[j] * .35f, m = 0; for (int i = 0; i < N; i++) { float v = d[i][k - LARGO[i] & MAX - 1]; lp[i] += (v - lp[i]) * c; x[i] = lp[i] * g[i]; m += x[i]; } m *= 2f / N;
            float l = 0, r = 0; for (int i = 0; i < N; i++) { d[i][k & MAX - 1] = in + x[i] - m + 1e-18f; if ((i & 1) == 0) l += x[i]; else r += x[i]; }
            pared[k & LEJOS - 1] = s[j]; float w = pared[k - (int) (t * HZ) & LEJOS - 1] + .5f * pared[k - (int) (t * HZ * 1.55f) & LEJOS - 1]; pl += (w - pl) * .22f; L[j] += l * nivel + pl * muro * .8f; R[j] += r * nivel + pl * muro; k++;
        }
    }
}
