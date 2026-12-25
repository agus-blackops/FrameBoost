package wallop.audio;

/** Software mixer: up to 28 voices with position, a few loops and the music. The platform pulls blocks from it. */
public final class Mezcla {
    public static final int HZ = 44100; private static final int VOCES = 28;
    /** Plays what the mixer produces (Android AudioTrack, Java Sound, or nothing). */
    public interface Salida { void abre(Mezcla m); void cierra(); }

    private final float[][] s = new float[VOCES][]; private final double[] pos = new double[VOCES]; private final float[] paso = new float[VOCES], vi = new float[VOCES], vd = new float[VOCES], corte = new float[VOCES], filtro = new float[VOCES], envia = new float[VOCES]; private final boolean[] mundo = new boolean[VOCES];
    public volatile float volumen = 1f, volMusica = .6f, lento = 1f;
    private short[] mus, sig; private double pm; private float fm = 0f; private boolean cambia;
    private static final int BUCLES = 4;
    private final float[][] bs = new float[BUCLES][]; private final double[] bp = new double[BUCLES]; private final float[] bv = new float[BUCLES], bo = new float[BUCLES], bt = new float[BUCLES], bto = new float[BUCLES];
    private float lp1, lp2, lq1, lq2, aSuave, vSuave = 1;
    /** The place: how much it rings and for how long, how bright, and the far wall that answers (seconds and level). */
    public volatile float eco, ecoDura = .5f, ecoBrillo = .5f, muroT = .3f, muro;
    /** 1 = everything is heard through something thick: water, or the ground when there is no air. And how loud. */
    public volatile float denso, fuerza = 1; private final Eco sala = new Eco();
    /** Muffles everything but the music, for slow motion (0..1). */
    public volatile float tapado;

    /** Something that sounds in your ear: buttons, the director, prizes. */
    public void toca(float[] d, float vol, float pan, float tono) { toca(d, vol, pan, tono, 0, 1, 0, false); }
    /** Something in the world. tarde: seconds until it gets here; brillo: 1 clear, less when it is far or behind a wall; eco: how much the place hears of it. */
    public synchronized void toca(float[] d, float vol, float pan, float tono, float tarde, float brillo, float eco, boolean fuera) {
        if (d == null || vol < .004f) return; int k = -1; double far = -1; for (int i = 0; i < VOCES; i++) { if (s[i] == null) { k = i; break; } double q = pos[i] / s[i].length; if (q > far) { far = q; k = i; } }
        s[k] = d; pos[k] = -tarde * HZ * tono; paso[k] = tono; corte[k] = brillo; filtro[k] = 0; envia[k] = eco; mundo[k] = fuera; vi[k] = vol * (float) Math.sqrt(.5f - pan * .5f) * 1.3f; vd[k] = vol * (float) Math.sqrt(.5f + pan * .5f) * 1.3f;
    }
    /** Keeps a loop going at this volume and pitch (0 = silent). */
    public synchronized void bucle(int i, float[] d, float vol, float tono) { bs[i] = d; bo[i] = vol; bto[i] = tono; if (bt[i] == 0) bt[i] = tono; }
    public synchronized void musica(short[] m) { if (m == mus && !cambia) return; sig = m; cambia = true; }

    private float[] L = new float[0], R = new float[0], A = L, B = L, E = L;
    public synchronized void bloque(short[] out, int n) {
        if (L.length < n) { L = new float[n]; R = new float[n]; A = new float[n]; B = new float[n]; E = new float[n]; } for (float[] z : new float[][]{L, R, A, B, E}) java.util.Arrays.fill(z, 0, n, 0f); float sl = lento;        // A, B: the world; E: what the place hears of it
        for (int k = 0; k < VOCES; k++) { float[] d = s[k]; if (d == null) continue; double p = pos[k]; float st = paso[k] * sl, a = vi[k], b = vd[k]; int e = d.length - 1; float[] x = mundo[k] ? A : L, y = mundo[k] ? B : R; float co = corte[k], fi = filtro[k], en = envia[k]; for (int i = 0; i < n; i++) { if (p < 0) { p += st; continue; } int q = (int) p; if (q >= e) { d = null; break; } float f = (float) (p - q), v = d[q] + (d[q + 1] - d[q]) * f; fi += (v - fi) * co; v = fi; x[i] += v * a; y[i] += v * b; E[i] += v * en; p += st; } filtro[k] = fi; pos[k] = p; if (d == null) s[k] = null; }
        for (int k = 0; k < BUCLES; k++) { float[] d = bs[k]; if (d == null || (bv[k] < .002f && bo[k] < .002f)) continue; double p = bp[k]; int e = d.length; for (int i = 0; i < n; i++) { bv[k] += (bo[k] - bv[k]) * .0006f; bt[k] += (bto[k] - bt[k]) * .0008f; int q = (int) p; float f = (float) (p - q), v = (d[q] + (d[(q + 1) % e] - d[q]) * f) * bv[k]; if (k == 3) { L[i] += v; R[i] += v; } else { A[i] += v; B[i] += v; E[i] += v * .35f; } p += bt[k] * sl; if (p >= e) p -= e; } bp[k] = p; }        // the last loop is inside your own helmet
        sala.suma(E, A, B, n, eco, ecoDura, ecoBrillo, muroT, muro); float c = 1f - tapado * .88f; for (int i = 0; i < n; i++) { aSuave += (denso - aSuave) * .0006f; vSuave += (fuerza - vSuave) * .0006f; float g = c * (1 - .955f * aSuave), h = 1 - .90f * aSuave; lp1 += (A[i] - lp1) * g; lp2 += (B[i] - lp2) * g; lq1 += (lp1 - lq1) * h; lq2 += (lp2 - lq2) * h; L[i] += lq1 * vSuave; R[i] += lq2 * vSuave; }
        float vm = volMusica;
        for (int i = 0; i < n; i++) {
            float l = L[i] * volumen, r = R[i] * volumen;
            if (cambia) { fm -= 1f / (HZ * .35f); if (fm <= 0 || mus == null) { fm = 0; mus = sig; pm = 0; cambia = false; } } else if (mus != null && fm < 1) fm = Math.min(1, fm + 1f / (HZ * .5f));
            if (mus != null) { int q = (int) pm; float f = (float) (pm - q); int m = mus.length / 2, a = q * 2, b = (q + 1) % m * 2; l += (mus[a] + (mus[b] - mus[a]) * f) * (1 / 32768f) * fm * vm; r += (mus[a + 1] + (mus[b + 1] - mus[a + 1]) * f) * (1 / 32768f) * fm * vm; pm += .55f + .45f * sl; if (pm >= m) pm -= m; }
            out[i * 2] = lim(l); out[i * 2 + 1] = lim(r);
        }
    }
    private static short lim(float v) { v = v > 1.5f ? 1f : (v < -1.5f ? -1f : v - v * v * v * .148148f); return (short) (v * 32000); }
}
