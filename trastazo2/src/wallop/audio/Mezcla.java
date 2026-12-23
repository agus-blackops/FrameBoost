package wallop.audio;

/** Software mixer: up to 28 voices with position, a few loops and the music. The platform pulls blocks from it. */
public final class Mezcla {
    public static final int HZ = 44100; private static final int VOCES = 28;
    /** Plays what the mixer produces (Android AudioTrack, Java Sound, or nothing). */
    public interface Salida { void abre(Mezcla m); void cierra(); }

    private final float[][] s = new float[VOCES][]; private final double[] pos = new double[VOCES]; private final float[] paso = new float[VOCES], vi = new float[VOCES], vd = new float[VOCES];
    public volatile float volumen = 1f, volMusica = .6f, lento = 1f;
    private short[] mus, sig; private double pm; private float fm = 0f; private boolean cambia;
    private static final int BUCLES = 4;
    private final float[][] bs = new float[BUCLES][]; private final double[] bp = new double[BUCLES]; private final float[] bv = new float[BUCLES], bo = new float[BUCLES], bt = new float[BUCLES], bto = new float[BUCLES];
    private float lp1, lp2;
    /** Muffles everything but the music, for slow motion (0..1). */
    public volatile float tapado;

    public synchronized void toca(float[] d, float vol, float pan, float tono) {
        if (d == null || vol < .004f) return; int k = -1; double far = -1; for (int i = 0; i < VOCES; i++) { if (s[i] == null) { k = i; break; } double q = pos[i] / s[i].length; if (q > far) { far = q; k = i; } }
        s[k] = d; pos[k] = 0; paso[k] = tono; vi[k] = vol * (float) Math.sqrt(.5f - pan * .5f) * 1.3f; vd[k] = vol * (float) Math.sqrt(.5f + pan * .5f) * 1.3f;
    }
    /** Keeps a loop going at this volume and pitch (0 = silent). */
    public synchronized void bucle(int i, float[] d, float vol, float tono) { bs[i] = d; bo[i] = vol; bto[i] = tono; if (bt[i] == 0) bt[i] = tono; }
    public synchronized void musica(short[] m) { if (m == mus && !cambia) return; sig = m; cambia = true; }

    private float[] L = new float[0], R = new float[0];
    public synchronized void bloque(short[] out, int n) {
        if (L.length < n) { L = new float[n]; R = new float[n]; } java.util.Arrays.fill(L, 0, n, 0f); java.util.Arrays.fill(R, 0, n, 0f); float sl = lento;
        for (int k = 0; k < VOCES; k++) { float[] d = s[k]; if (d == null) continue; double p = pos[k]; float st = paso[k] * sl, a = vi[k], b = vd[k]; int e = d.length - 1; for (int i = 0; i < n; i++) { int q = (int) p; if (q >= e) { d = null; break; } float f = (float) (p - q), v = d[q] + (d[q + 1] - d[q]) * f; L[i] += v * a; R[i] += v * b; p += st; } pos[k] = p; if (d == null) s[k] = null; }
        for (int k = 0; k < BUCLES; k++) { float[] d = bs[k]; if (d == null || (bv[k] < .002f && bo[k] < .002f)) continue; double p = bp[k]; int e = d.length; for (int i = 0; i < n; i++) { bv[k] += (bo[k] - bv[k]) * .0006f; bt[k] += (bto[k] - bt[k]) * .0008f; int q = (int) p; float f = (float) (p - q), v = (d[q] + (d[(q + 1) % e] - d[q]) * f) * bv[k]; L[i] += v; R[i] += v; p += bt[k] * sl; if (p >= e) p -= e; } bp[k] = p; }
        float c = 1f - tapado * .88f; for (int i = 0; i < n; i++) { lp1 += (L[i] - lp1) * c; lp2 += (R[i] - lp2) * c; L[i] = lp1; R[i] = lp2; }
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
