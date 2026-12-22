package wallop.anim;

import static wallop.anim.Pose.*;

/** The moves, written as angles over time. Each one fills a whole posture. */
public final class Gestos {
    private Gestos() { }
    private static float sin(float x) { return (float) Math.sin(x); }
    private static float cos(float x) { return (float) Math.cos(x); }
    private static float cl(float x) { return x < 0 ? 0 : (x > 1 ? 1 : x); }
    private static float sm(float a, float b, float x) { float t = cl((x - a) / (b - a)); return t * t * (3 - 2 * t); }
    public static void zero(float[] a) { java.util.Arrays.fill(a, 0f); }
    /** arm: forwards, out, twist, elbow, wrist */
    public static void arm(float[] a, int o, float fw, float out, float tw, float el, float wr) { a[o] = fw; a[o + 1] = out; a[o + 2] = tw; a[o + 3] = el; a[o + 4] = wr; }
    public static void leg(float[] a, int o, float fw, float out, float tw, float kn, float an) { a[o] = fw; a[o + 1] = out; a[o + 2] = tw; a[o + 3] = kn; a[o + 4] = an; }
    public static void mix(float[] a, float[] b, float k) { for (int i = 0; i < N; i++) a[i] += (b[i] - a[i]) * k; }

    public static void quieto(float[] a, float t, float gana) {
        zero(a); float b = sin(t * 1.9f), c = sin(t * .7f);
        a[EP] = .03f + .02f * b; a[ER] = .02f * c; a[HP] = -.02f + .015f * b; a[HY] = .12f * sin(t * .41f) * gana; a[CR] = .015f * c;
        arm(a, BI, .06f + .03f * b, .13f, 0, .28f, .05f); arm(a, BD, .04f - .02f * b, .13f, 0, .30f, .05f);
        leg(a, PI, .03f, .055f, .10f, .08f, .05f); leg(a, PD, -.03f, .055f, .10f, .05f, .08f);
    }

    /** Length of a full cycle (two steps) for a given speed. */
    public static float ciclo(float v) { return v < 2.2f ? .75f + v * .55f : 1.96f + (v - 2.2f) * .42f; }

    /** Walk to run. ph: phase in turns; v: speed. */
    public static void andar(float[] a, float ph, float v) {
        zero(a); float r = sm(1.8f, 5.2f, v), w = cl(v / .5f), p = ph * 6.2831855f, A = w * (.42f + .42f * r);
        a[EP] = .05f + .22f * r; a[CP] = .03f + .10f * r; a[HP] = -.06f - .20f * r; a[CY] = .10f * sin(p) * w * (1 - r * .3f); a[EY] = -.22f * sin(p) * w; a[HY] = .12f * sin(p) * w; a[CR] = .05f * cos(p) * w; a[ER] = -.04f * cos(p) * w;
        a[ALTO] = r * .07f * Math.max(0f, sin(2 * p + 1.0f)) - .015f;
        for (int s = 0; s < 2; s++) {
            float q = p + (s == 0 ? 0 : 3.1415927f), sw = sin(q), kf = Math.max(0f, cos(q + .35f));
            leg(a, s == 0 ? PI : PD, A * sw + .06f + .22f * r * kf, .02f, .04f, w * (.10f + .10f * r) + kf * w * (.75f + .95f * r), .12f * r - .35f * r * Math.max(0f, -sin(q + .4f)) - .15f * w * cos(q));
            float ar = -sw; arm(a, s == 0 ? BI : BD, ar * w * (.42f + .55f * r) + .05f, .12f + .05f * r, .05f, .28f + 1.15f * r + .22f * ar * w, 0);
        }
    }

    /** Running away with the hands up. */
    public static void susto(float[] a, float ph, float v, float t) {
        andar(a, ph, Math.max(v, 2f)); arm(a, BI, 2.7f + .25f * sin(t * 13), .45f, 0, .5f + .3f * sin(t * 11), 0); arm(a, BD, 2.7f + .25f * sin(t * 13 + 2), .45f, 0, .5f + .3f * sin(t * 11 + 2), 0); a[EP] = -.05f; a[HP] = -.1f; a[HR] = .12f * sin(t * 9);
    }
    public static void salto(float[] a, float vy, float t) {
        zero(a); float up = cl(vy / 5f), dn = cl(-vy / 8f); a[EP] = .12f - .15f * up + .1f * dn; a[HP] = -.1f + .25f * dn;
        arm(a, BI, .7f * up + 1.0f * dn + .15f * sin(t * 12) * dn, .45f + .7f * dn, 0, .7f, 0); arm(a, BD, -.3f * up + .9f * dn + .15f * sin(t * 12 + 1) * dn, .45f + .7f * dn, 0, .7f, 0);
        leg(a, PI, 1.05f * up + .55f * dn, .06f, 0, 1.25f * up + .7f * dn, -.2f); leg(a, PD, -.25f * up + .15f * dn, .06f, 0, .7f * up + .45f * dn, -.3f);
    }
    public static void agachado(float[] a, float k) {
        float[] b = AG; zero(b); b[EP] = .55f; b[CP] = .30f; b[HP] = -.4f; arm(b, BI, .3f, .5f, 0, .6f, 0); arm(b, BD, .3f, .5f, 0, .6f, 0); leg(b, PI, 1.25f, .12f, .1f, 1.65f, .42f); leg(b, PD, 1.15f, .12f, .1f, 1.6f, .45f); mix(a, b, k);
    }
    private static final float[] AG = new float[N];
    /** Superman dive: what the muscles aim for when the stuntman lets go. */
    public static void plancha(float[] a) { zero(a); a[EP] = -.25f; a[HP] = -.55f; arm(a, BI, 2.85f, .22f, 0, .15f, 0); arm(a, BD, 2.85f, .22f, 0, .15f, 0); leg(a, PI, -.15f, .10f, 0, .25f, -.6f); leg(a, PD, -.10f, .10f, 0, .15f, -.6f); }
    /** Arms and legs all over the place while flying. */
    public static void aspas(float[] a, float t) {
        zero(a); a[EP] = .15f * sin(t * 5); a[ER] = .2f * sin(t * 4); arm(a, BI, 1.5f + 1.3f * sin(t * 9), .7f, 0, .6f, 0); arm(a, BD, 1.5f + 1.3f * sin(t * 9 + 2.4f), .7f, 0, .6f, 0); leg(a, PI, .3f + .8f * sin(t * 8), .15f, 0, .8f + .5f * sin(t * 7), 0); leg(a, PD, .3f + .8f * sin(t * 8 + 3), .15f, 0, .8f + .5f * sin(t * 7 + 3), 0);
    }
    public static void bola(float[] a) { zero(a); a[EP] = .75f; a[HP] = .55f; arm(a, BI, .95f, .15f, 0, 1.6f, 0); arm(a, BD, .95f, .15f, 0, 1.6f, 0); leg(a, PI, 1.9f, .1f, 0, 2.0f, 0); leg(a, PD, 1.9f, .1f, 0, 2.0f, 0); }

    /** Blows: 0 right hook, 1 left jab, 2 flying kick, 3 headbutt. t in 0..1. Only for what it moves; the legs keep their pose unless it kicks. */
    public static void golpe(float[] a, int k, float t) {
        float w = sm(0, .22f, t) * (1 - sm(.24f, .36f, t)), h = sm(.24f, .38f, t) * (1 - sm(.62f, 1f, t)), in = sm(0, .15f, t) * (1 - sm(.75f, 1f, t));
        if (k < 2) {
            int o = k == 0 ? BD : BI, q = k == 0 ? BI : BD; float d = k == 0 ? 1 : -1;
            a[EY] += d * (-.55f * w + .75f * h) * 1f; a[CY] += d * (-.2f * w + .35f * h); a[EP] += .22f * h; a[HY] += -d * (-.45f * w + .6f * h);
            float fw = -.5f * w + 1.62f * h, el = 1.9f * w + .12f * h; a[o] = a[o] * (1 - in) + fw * in + .2f * w; a[o + 1] = a[o + 1] * (1 - in) + (.55f * w + .10f * h) * in; a[o + 2] *= 1 - in; a[o + 3] = a[o + 3] * (1 - in) + el * in;
            a[q] = a[q] * (1 - in) + .75f * in; a[q + 1] = a[q + 1] * (1 - in) + .1f * in; a[q + 3] = a[q + 3] * (1 - in) + 1.9f * in;
            leg(a, k == 0 ? PI : PD, a[k == 0 ? PI : PD] + .35f * h, .08f, 0, a[(k == 0 ? PI : PD) + 3] + .35f * h, .1f);
        } else if (k == 2) {
            a[EP] += -.35f * h + .2f * w; a[CP] += -.25f * h; leg(a, PD, 1.0f * w + 1.55f * h, .08f, 0, 1.7f * w + .06f * h, .3f * h); leg(a, PI, -.05f, .08f, 0, .25f, .15f); arm(a, BI, .4f, .8f, 0, .8f, 0); arm(a, BD, -.3f, .8f, 0, .8f, 0);
        } else { a[EP] += -.5f * w + .75f * h; a[HP] += -.3f * w + .5f * h; arm(a, BI, -.5f, .5f, 0, .5f, 0); arm(a, BD, -.5f, .5f, 0, .5f, 0); }
    }
    /** Hands forward holding something, reaching k (0..1) towards height p. */
    public static void llevar(float[] a, float k, float p) { arm(a, BI, V(a[BI], 1.25f + p, k), V(a[BI + 1], -.10f, k), 0, V(a[BI + 3], .55f, k), 0); arm(a, BD, V(a[BD], 1.25f + p, k), V(a[BD + 1], -.10f, k), 0, V(a[BD + 3], .55f, k), 0); a[EP] = V(a[EP], -.08f, k); }
    private static float V(float a, float b, float k) { return a + (b - a) * k; }
    /** Throwing with both hands. */
    public static void lanzar(float[] a, float t) { float w = sm(0, .3f, t) * (1 - sm(.32f, .45f, t)), h = sm(.32f, .5f, t) * (1 - sm(.7f, 1f, t)); a[EP] += -.35f * w + .45f * h; for (int o = BI; o <= BD; o += 5) { a[o] = 1.2f + 1.6f * w + .1f * h; a[o + 1] = .1f; a[o + 3] = .5f + .9f * w - .35f * h; } }
    public static void conducir(float[] a, float steer) { zero(a); a[EP] = -.10f; a[HP] = .05f; a[HY] = -steer * .35f; arm(a, BI, 1.15f + steer * .30f, .12f, 0, .55f - steer * .15f, 0); arm(a, BD, 1.15f - steer * .30f, .12f, 0, .55f + steer * .15f, 0); leg(a, PI, 1.42f, .14f, 0, 1.15f, .1f); leg(a, PD, 1.42f, .14f, 0, 1.05f, .2f); }
    public static void canon(float[] a) { zero(a); arm(a, BI, 0, .02f, 0, .05f, 0); arm(a, BD, 0, .02f, 0, .05f, 0); a[HP] = -.3f; leg(a, PI, 0, 0, 0, 0, -.7f); leg(a, PD, 0, 0, 0, 0, -.7f); }
    public static void ganar(float[] a, float t) {
        quieto(a, t, 0); float j = Math.abs(sin(t * 6)); a[ALTO] = .16f * j; arm(a, BI, 2.75f + .2f * sin(t * 12), .35f, 0, .35f + .4f * (1 - j), 0); arm(a, BD, 2.75f + .2f * sin(t * 12 + 1), .35f, 0, .35f + .4f * (1 - j), 0); leg(a, PI, .5f * (1 - j), .1f, 0, .8f * (1 - j) + .3f * j, 0); leg(a, PD, .5f * (1 - j), .1f, 0, .8f * (1 - j) + .3f * j, 0); a[HP] = -.2f;
    }
    public static void saludo(float[] a, float t) { quieto(a, t, 0); arm(a, BD, 2.5f, .5f + .25f * sin(t * 9), 0, .6f, .3f * sin(t * 9)); a[HR] = .08f; a[ER] = -.06f; }
    public static void baile(float[] a, float t) {
        zero(a); float b = t * 7.5f, s = sin(b), c = sin(b * .5f); a[ALTO] = -.05f + .05f * Math.abs(cos(b * .5f)); a[CR] = .16f * c; a[ER] = -.18f * c; a[CY] = .3f * c; a[EY] = -.35f * c; a[HP] = .08f * s; a[HR] = .1f * c;
        arm(a, BI, 1.3f + .7f * c, .35f, 0, 1.6f + .3f * s, 0); arm(a, BD, 1.3f - .7f * c, .35f, 0, 1.6f + .3f * s, 0); leg(a, PI, .35f + .15f * c, .12f, .1f, .65f + .3f * c, .3f); leg(a, PD, .35f - .15f * c, .12f, .1f, .65f - .3f * c, .3f);
    }
    /** Holding up a megaphone and giving orders. */
    public static void megafono(float[] a, float t) { quieto(a, t, 0); arm(a, BD, 1.45f, .25f, .3f, 1.75f, 0); arm(a, BI, 1.0f + .5f * sin(t * 2.3f), .25f, 0, .5f + .4f * sin(t * 3.1f), 0); a[EP] = .05f + .06f * sin(t * 2.3f); a[HY] = .25f * sin(t * .9f); }
    public static void guardia(float[] a, float t) { quieto(a, t, 0); a[EP] = .16f; a[EY] = -.3f; a[HY] = .3f; a[ALTO] = .015f * sin(t * 6); arm(a, BI, 1.05f + .06f * sin(t * 6), .05f, 0, 1.75f, 0); arm(a, BD, .8f - .06f * sin(t * 6), .15f, 0, 2.0f, 0); leg(a, PI, .32f, .10f, .1f, .35f, .05f); leg(a, PD, -.22f, .10f, .2f, .3f, .3f); }
    public static void sentado(float[] a, float t) { zero(a); a[EP] = .08f + .02f * sin(t * 1.8f); a[HY] = .3f * sin(t * .5f); arm(a, BI, .55f, .1f, 0, .9f, 0); arm(a, BD, .55f, .1f, 0, .9f, 0); leg(a, PI, 1.5f, .1f, .05f, 1.5f, 0); leg(a, PD, 1.5f, .1f, .05f, 1.45f, 0); }
    /** Getting up from the floor, face down (or up): t in 0..1, the root already standing over the hips. */
    public static void levantarse(float[] a, float t, boolean boca) {
        float[] s = LE; quieto(a, 0, 0); zero(s); float k = 1 - sm(.55f, 1f, t);
        if (boca) { s[EP] = .8f; s[CP] = .75f; s[HP] = -.7f; arm(s, BI, 1.5f, .25f, 0, .35f, 0); arm(s, BD, 1.5f, .25f, 0, .35f, 0); leg(s, PI, 1.9f, .15f, 0, 2.1f, .5f); leg(s, PD, .75f, .15f, 0, 1.9f, -.2f); }
        else { s[EP] = .75f; s[CP] = .1f; s[HP] = .1f; arm(s, BI, .4f, .5f, 0, .4f, 0); arm(s, BD, -.6f, .35f, 0, .2f, 0); leg(s, PI, 1.9f, .15f, 0, 2.15f, .4f); leg(s, PD, 1.6f, .2f, 0, 2.2f, .5f); }
        mix(a, s, k);
    }
    private static final float[] LE = new float[N];
}
