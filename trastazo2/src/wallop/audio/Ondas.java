package wallop.audio;

import java.util.HashMap;
import java.util.Random;

/** The sound effects, synthesised: struck materials, breaking things, blasts, footsteps, voices and engines. */
public final class Ondas {
    private static final int HZ = Mezcla.HZ; private final Random r = new Random(5); public final HashMap<String, float[]> s = new HashMap<>();
    private static float[] n(float seg) { return new float[(int) (seg * HZ)]; }
    private float ru() { return r.nextFloat() * 2 - 1; }

    /** Struck object: decaying partials {hz, volume, seconds}. */
    private float[] modal(float seg, float golpe, float... p) {
        float[] o = n(seg); for (int k = 0; k < p.length; k += 3) { double w = p[k] * 2 * Math.PI / HZ, f = r.nextFloat() * 6; for (int i = 0; i < o.length; i++) o[i] += Math.sin(w * i + f) * p[k + 1] * Math.exp(-i / (p[k + 2] * HZ)); }
        for (int i = 0; i < HZ * .012; i++) o[i] += ru() * golpe * (1 - i / (HZ * .012f)); return fin(o);
    }
    private static float[] fin(float[] o) { int f = Math.min(o.length / 4, HZ / 60); for (int i = 0; i < f; i++) o[o.length - 1 - i] *= i / (float) f; for (int i = 0; i < 40 && i < o.length; i++) o[i] *= i / 40f; return o; }
    private static float[] nivel(float[] o, float m) { float a = 0; for (float v : o) a = Math.max(a, Math.abs(v)); if (a > 0) for (int i = 0; i < o.length; i++) o[i] *= m / a; return o; }
    /** Filtered noise with an envelope; the cut-off goes from f0 to f1. */
    private float[] ruido(float seg, float f0, float f1, float q, float at, float dec, boolean banda) {
        float[] o = n(seg); float lo = 0, ba = 0; for (int i = 0; i < o.length; i++) { float t = i / (float) o.length, f = (float) (2 * Math.sin(Math.PI * Math.min(.24, f0 * Math.pow(f1 / f0, t) / HZ))); lo += f * ba; float hi = ru() - lo - q * ba; ba += f * hi; float e = Math.min(1, i / (at * HZ)) * (float) Math.exp(-Math.max(0, i - at * HZ) / (dec * HZ)); o[i] = (banda ? ba : lo) * e; } return fin(o);
    }
    private static float[] mas(float[] a, float[] b, float k, float seg) { int d = (int) (seg * HZ); if (b.length + d > a.length) a = java.util.Arrays.copyOf(a, b.length + d); for (int i = 0; i < b.length; i++) a[i + d] += b[i] * k; return a; }
    /** Vowel-like cry sliding from h0 to h1; form: formants. */
    private float[] voz(float seg, float h0, float h1, float h2, float[] fa, float[] fb, float aire) {
        float[] o = n(seg); double f = 0; float[] y1 = new float[3], y2 = new float[3]; for (int i = 0; i < o.length; i++) {
            float t = i / (float) o.length, h = t < .3f ? h0 + (h1 - h0) * t / .3f : h1 + (h2 - h1) * (t - .3f) / .7f; h *= 1 + .02f * (float) Math.sin(i * 2 * Math.PI * 6 / HZ); f += h / HZ; f -= Math.floor(f); float g = (float) (f < .4 ? Math.sin(f / .4 * Math.PI) : 0) - .25f + ru() * aire, v = 0;
            for (int k = 0; k < 3; k++) { float ff = fa[k] + (fb[k] - fa[k]) * Math.min(1, t * 1.6f), bw = 90 + k * 40; double rr = Math.exp(-Math.PI * bw / HZ), a1 = 2 * rr * Math.cos(2 * Math.PI * ff / HZ), a2 = -rr * rr; float y = (float) (g * (1 - rr) + a1 * y1[k] + a2 * y2[k]); y2[k] = y1[k]; y1[k] = y; v += y * (k == 0 ? 1 : .7f / k); }
            o[i] = v * Math.min(1, t * 18) * (float) Math.pow(1 - t, .6); } return nivel(fin(o), .8f);
    }
    private static final float[] A = {750, 1250, 2600}, I = {330, 2200, 2950}, O = {460, 850, 2500}, U = {330, 720, 2300}, E = {480, 1900, 2600};

    public void hace() {
        s.put("madera", nivel(modal(.35f, .5f, 210, 1, .05f, 430, .6f, .035f, 780, .35f, .025f, 1310, .18f, .015f), .75f)); s.put("metal", nivel(modal(.9f, .4f, 340, .7f, .20f, 812, .8f, .28f, 1390, .5f, .22f, 2260, .4f, .16f, 3720, .25f, .1f), .55f)); s.put("piedra", nivel(modal(.3f, 1f, 150, 1, .04f, 320, .5f, .03f, 900, .2f, .01f), .8f));
        s.put("tintin", nivel(modal(.6f, .1f, 2100, .6f, .10f, 3420, .7f, .13f, 5230, .5f, .09f, 7100, .3f, .05f), .45f)); s.put("plastico", nivel(modal(.22f, .3f, 260, 1, .03f, 640, .5f, .02f), .6f)); s.put("blando", nivel(ruido(.25f, 420, 120, .9f, .004f, .05f, false), .7f)); s.put("tierra", nivel(ruido(.22f, 900, 200, .8f, .002f, .04f, false), .7f));
        float[] c = nivel(modal(.32f, .3f, 85, 1, .06f, 140, .6f, .04f), .8f); s.put("cuerpo", nivel(mas(c, ruido(.18f, 700, 200, .8f, .002f, .04f, false), .7f, 0), .8f)); s.put("cuerpo2", nivel(mas(mas(nivel(modal(.45f, .5f, 62, 1, .10f, 105, .7f, .07f), 1), ruido(.3f, 1400, 200, .7f, .002f, .06f, false), 1f, 0), modal(.1f, .2f, 300, .5f, .02f), .5f, .01f), .95f));
        float[] cr = n(.2f); for (int k = 0; k < 7; k++) cr = mas(cr, modal(.05f, .9f, 900 + r.nextInt(1400), .6f, .006f), .4f + r.nextFloat() * .6f, k * .013f + r.nextFloat() * .008f); s.put("crac", nivel(cr, .85f));
        float[] ro = n(.7f); for (int k = 0; k < 22; k++) { float t = (float) Math.pow(r.nextFloat(), 2) * .4f; ro = mas(ro, modal(.14f, .8f, 180 + r.nextInt(700), 1, .02f + r.nextFloat() * .02f, 700 + r.nextInt(1200), .4f, .012f), .9f - t, t); } s.put("romper", nivel(ro, .9f));
        float[] v = nivel(ruido(.25f, 7000, 3000, .5f, .001f, .06f, true), .8f); for (int k = 0; k < 46; k++) { float t = (float) Math.pow(r.nextFloat(), 1.7) * .75f; v = mas(v, modal(.35f, .05f, 1900 + r.nextInt(5200), .8f, .03f + r.nextFloat() * .07f, 3100 + r.nextInt(6000), .5f, .03f), (.55f - t * .45f) * r.nextFloat(), t); } s.put("cristal", nivel(v, .9f));
        float[] ex = nivel(ruido(2.1f, 2600, 60, .6f, .002f, .42f, false), 1f); float[] sub = n(1.2f); double f = 0; for (int i = 0; i < sub.length; i++) { f += (95 * Math.exp(-i / (HZ * .16)) + 32) / HZ; sub[i] = (float) (Math.sin(f * 6.2832) * Math.exp(-i / (HZ * .38))); } ex = mas(ex, fin(sub), 1.1f, 0); for (int k = 0; k < 24; k++) ex = mas(ex, modal(.1f, .6f, 200 + r.nextInt(900), .5f, .02f), .18f * r.nextFloat(), .25f + r.nextFloat() * 1.1f); for (int i = 0; i < ex.length; i++) ex[i] = (float) Math.tanh(ex[i] * 2.2f); s.put("explosion", nivel(ex, 1f));
        float[] ca = nivel(ruido(.9f, 1800, 90, .6f, .001f, .16f, false), 1f); ca = mas(ca, fin(java.util.Arrays.copyOf(sub, (int) (HZ * .7f))), 1f, 0); s.put("canon", nivel(ca, 1f));
        s.put("punch", nivel(mas(nivel(modal(.2f, .4f, 95, 1, .035f, 180, .8f, .025f), 1), ruido(.12f, 3200, 500, .8f, .001f, .022f, false), .9f, 0), .95f)); s.put("aire", nivel(ruido(.26f, 700, 2100, .5f, .09f, .06f, true), .5f)); s.put("salto", nivel(ruido(.2f, 500, 1500, .6f, .05f, .05f, true), .35f)); s.put("coge", nivel(ruido(.1f, 1500, 700, .8f, .004f, .025f, false), .5f));
        s.put("caida", nivel(mas(modal(.25f, .4f, 90, 1, .05f), ruido(.2f, 900, 250, .8f, .002f, .05f, false), 1f, 0), .8f)); s.put("paso", nivel(ruido(.09f, 1700, 500, .8f, .002f, .016f, false), .6f)); s.put("paso_m", nivel(modal(.14f, .3f, 150, 1, .025f, 310, .5f, .018f), .6f)); s.put("paso_h", nivel(modal(.3f, .2f, 420, .6f, .06f, 990, .5f, .07f), .4f)); s.put("paso_a", nivel(ruido(.14f, 2600, 1500, .7f, .02f, .03f, true), .45f));
        s.put("agua", nivel(mas(ruido(.9f, 1600, 500, .5f, .02f, .2f, true), ruido(.5f, 400, 200, .7f, .01f, .1f, false), .8f, 0), .85f)); s.put("puerta", nivel(mas(modal(.2f, .5f, 120, 1, .04f, 420, .4f, .03f), modal(.1f, .4f, 800, .4f, .02f), .5f, .05f), .8f)); s.put("tuerca", nivel(mas(modal(.3f, .5f, 510, .7f, .06f, 1220, .5f, .05f), modal(.25f, .5f, 480, .7f, .06f, 1420, .5f, .05f), .8f, .12f), .6f));
        float[] mu = n(.55f); f = 0; for (int i = 0; i < mu.length; i++) { float t = i / (float) HZ; f += (140 + 260 * t + 60 * Math.sin(t * 60)) / HZ; mu[i] = (float) (Math.sin(f * 6.2832) * Math.exp(-t * 6) + .3 * Math.sin(f * 12.566) * Math.exp(-t * 9)); } s.put("muelle", nivel(fin(mu), .8f));
        float[] pi = n(2.2f); int[] pn = {110, 117, 147, 185, 233, 277, 330, 415, 523, 740, 988}; for (int k = 0; k < pn.length; k++) pi = mas(pi, modal(2f, .1f, pn[k], .6f, .5f, pn[k] * 2.01f, .4f, .35f, pn[k] * 3.02f, .2f, .2f), .5f, k * .012f + r.nextFloat() * .03f); s.put("piano", nivel(pi, .9f));
        s.put("ay", voz(.34f, 260, 330, 190, A, I, .05f)); s.put("ay2", voz(.30f, 230, 250, 160, U, O, .05f)); s.put("ay3", voz(.42f, 300, 380, 210, A, E, .06f)); s.put("grito", voz(.75f, 330, 480, 360, A, A, .05f)); s.put("grito2", voz(.9f, 300, 520, 330, I, A, .05f)); s.put("esfuerzo", voz(.2f, 150, 170, 130, U, U, .12f)); s.put("yuju", voz(.7f, 240, 420, 520, I, U, .03f));
        // walls: rubble coming down, and wood that is about to give way
        float[] de = nivel(ruido(1.5f, 900, 120, .7f, .01f, .35f, false), .7f); for (int k = 0; k < 30; k++) { float t = (float) Math.pow(r.nextFloat(), 1.5) * 1.1f; de = mas(de, modal(.12f, 1.1f, 130 + r.nextInt(500), 1, .016f + r.nextFloat() * .02f, 600 + r.nextInt(900), .4f, .01f), (1.15f - t) * .8f, t); } s.put("derrumbe", nivel(fin(de), .95f));
        float[] cj = n(1.1f); float tt = 0; while (tt < .9f) { float hz = 240 + 260 * tt + r.nextInt(60); cj = mas(cj, modal(.05f, .5f, hz, 1, .012f, hz * 2.3f, .5f, .008f), .35f + .65f * (float) Math.sin(Math.PI * Math.min(1, tt / .9f)), tt); tt += .012f + r.nextFloat() * .03f; } s.put("crujido", nivel(fin(cj), .8f));
        // sheet metal that folds
        float[] ch = nivel(modal(.7f, 1f, 96, 1, .07f, 168, .8f, .06f, 287, .6f, .05f, 431, .5f, .045f), 1f); for (int k = 0; k < 16; k++) { float t = r.nextFloat() * r.nextFloat() * .28f; ch = mas(ch, modal(.18f, .8f, 380 + r.nextInt(900), .8f, .018f + r.nextFloat() * .03f, 1500 + r.nextInt(2400), .4f, .014f), .55f - t, t); } ch = mas(ch, ruido(.32f, 2600, 500, .8f, .002f, .07f, false), .7f, 0); s.put("choque", nivel(fin(ch), .95f));
        // the director through her megaphone: "¡Acción!", "¡Corten!"
        float[] ac = voz(.16f, 230, 260, 240, A, A, .03f); ac = mas(ac, ruido(.05f, 3000, 3000, .6f, .002f, .02f, true), .6f, .15f); ac = mas(ac, ruido(.10f, 6500, 6500, .4f, .02f, .04f, true), .7f, .20f); ac = mas(ac, voz(.38f, 330, 350, 230, I, O, .03f), 1.1f, .29f); s.put("accion", mega(ac));
        float[] co = ruido(.04f, 1500, 1500, .6f, .002f, .015f, true); co = mas(co, voz(.26f, 300, 310, 270, O, O, .03f), 1.1f, .03f); co = mas(co, voz(.32f, 270, 250, 190, E, E, .03f), 1f, .33f); s.put("corten", mega(co));
        s.put("claqueta", nivel(mas(modal(.2f, 1f, 900, .8f, .02f, 1700, .6f, .015f, 420, .6f, .03f), ruido(.05f, 5000, 2500, .6f, .001f, .01f, true), .8f, 0), .95f)); s.put("clic", nivel(modal(.06f, .2f, 1250, 1, .012f, 2100, .4f, .008f), .4f)); s.put("no", nivel(mas(modal(.12f, 0, 220, 1, .05f, 440, .3f, .04f), modal(.16f, 0, 165, 1, .06f, 330, .3f, .04f), 1f, .09f), .5f));
        s.put("punto", campana(880, .25f)); s.put("logro", mas(mas(campana(784, .5f), campana(988, .5f), .9f, .09f), campana(1318, .8f), 1f, .18f)); float[] fa = campana(523, .6f); int[] fn = {659, 784, 1047, 784, 1047}; for (int k = 0; k < 5; k++) fa = mas(fa, campana(fn[k], k == 4 ? 1.4f : .5f), 1f, .13f * (k + 1) + (k > 2 ? .08f : 0)); s.put("fanfarria", nivel(fa, .8f));
        float[] ap = n(2.4f); for (int k = 0; k < 420; k++) { float t = r.nextFloat() * 2.2f, e = Math.min(1, t * 4) * Math.min(1, (2.4f - t) * 1.1f); ap = mas(ap, ruido(.03f, 1300 + r.nextInt(1800), 1200, .5f, .001f, .007f, true), e * (.25f + r.nextFloat() * .5f), t); } for (int k = 0; k < 6; k++) ap = mas(ap, voz(.7f, 260 + r.nextInt(220), 420 + r.nextInt(200), 380, I, U, .05f), .10f, r.nextFloat() * 1.2f); s.put("aplauso", nivel(java.util.Arrays.copyOf(ap, (int) (2.4f * HZ)), .8f));
        // loops
        float[] m = new float[HZ / 2]; int cyc = 36; for (int i = 0; i < m.length; i++) { double p = i * (double) cyc / m.length, q = p - Math.floor(p); m[i] = (float) ((q < .5 ? 1 : -1) * Math.exp(-q * 5) * .7 + .35 * Math.sin(p * 6.2832) + .18 * Math.sin(p * 3.1416 * 4 + 1) + .25 * Math.sin(p * 6.2832 * .5)); } float lp = 0; for (int k = 0; k < 2; k++) for (int i = 0; i < m.length; i++) { lp += (m[i] - lp) * .12f; if (k == 1) m[i] = lp; } float dc = 0; for (float z : m) dc += z / m.length; for (int i = 0; i < m.length; i++) m[i] -= dc; s.put("motor", nivel(m, .8f));
        float[] re = n(4.2f); { float[] q = ruido(4.2f, 900, 900, .55f, .001f, 99f, true), z = ruido(4.2f, 420, 420, .6f, .001f, 99f, true); for (int i = 0; i < re.length; i++) { float t = i / (float) HZ, u = t < 1.5f ? t / 1.5f : 0, sa = t > 1.9f && t < 3.9f ? (t - 1.9f) / 2f : 0; re[i] = q[i] * (float) Math.pow(Math.sin(Math.PI * u), 1.4) * .8f + z[i] * (float) Math.pow(Math.sin(Math.PI * Math.sqrt(sa)), 1.3) * 1.3f; } } s.put("respira", nivel(re, .5f));
        float[] w = lazo(ruido(2.4f, 900, 900, .5f, .001f, 99f, true)); s.put("viento", nivel(w, .8f)); s.put("derrape", nivel(lazo(ruido(1.2f, 1500, 1500, .08f, .001f, 99f, true)), .6f)); s.put("fuego", nivel(lazo(ruido(1.8f, 500, 500, .6f, .001f, 99f, false)), .5f));
    }
    private float[] campana(float hz, float seg) { return nivel(modal(seg, .02f, hz, 1, seg * .25f, hz * 2, .5f, seg * .2f, hz * 3, .25f, seg * .12f, hz * 5.4f, .12f, seg * .05f), .55f); }
    private static float[] mega(float[] o) { float h = 0, l = 0, pr = 0; for (int i = 0; i < o.length; i++) { h = .93f * (h + o[i] - pr); pr = o[i]; float v = (float) Math.tanh(h * 5); l += (v - l) * .42f; o[i] = l; } return nivel(fin(o), .75f); }
    /** Makes noise loop without a click. */
    private static float[] lazo(float[] o) { int c = o.length / 5, n = o.length - c; float[] q = new float[n]; System.arraycopy(o, 0, q, 0, n); for (int i = 0; i < c; i++) { float k = i / (float) c; q[i] = o[i] * (float) Math.sqrt(k) + o[n + i] * (float) Math.sqrt(1 - k); } return q; }
}
