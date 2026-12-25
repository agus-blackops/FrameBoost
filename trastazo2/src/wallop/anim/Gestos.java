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
        zero(a); float b = sin(t * 1.9f), c = sin(t * .7f), g = sin(t * .29f + sin(t * .13f) * 2), l = g * Math.abs(g) * gana;          // the weight goes slowly from one leg to the other
        a[EP] = .03f + .02f * b; a[ER] = .02f * c; a[HP] = -.02f + .015f * b; a[HY] = .12f * sin(t * .41f) * gana; a[CR] = .015f * c;
        arm(a, BI, .06f + .03f * b, .13f, 0, .28f, .05f); arm(a, BD, .04f - .02f * b, .13f, 0, .30f, .05f);
        leg(a, PI, .03f, .055f, .10f, .08f, .05f); leg(a, PD, -.03f, .055f, .10f, .05f, .08f);
        a[CR] += .055f * l; a[ER] -= .07f * l; a[HR] += .02f * l; a[PI + 1] += .055f * l; a[PD + 1] -= .055f * l; int o = l > 0 ? PD : PI; l = Math.abs(l); a[o] += .10f * l; a[o + 3] += .22f * l; a[o + 4] += .12f * l;
    }

    /** Length of a full cycle (two steps) for a given speed. */
    public static float ciclo(float v) { return v < 2.2f ? .55f + v * .50f : 1.65f + (v - 2.2f) * .52f; }
    /** Part of the cycle that a foot spends on the floor. */
    static float apoyo(float v) { return v < 1.6f ? .62f : v < 2.6f ? .62f - (v - 1.6f) * .16f : Math.max(.25f, .46f - (v - 2.6f) * .065f); }
    static final float L1 = .41f, L2 = .40f;
    /** Bends a leg to leave the ankle f metres ahead of the hip, d metres to the right and y over the floor. H: height of the hip; pie: which way the foot points (toe up is positive). */
    public static void pierna(float[] a, int o, float H, float f, float d, float y, float pie) {
        float h = Math.max(.05f, H - y), D = Math.min((float) Math.sqrt(f * f + h * h), (L1 + L2) * .998f), ck = (D * D - L1 * L1 - L2 * L2) / (2 * L1 * L2), k = (float) Math.acos(ck < -1 ? -1 : ck > 1 ? 1 : ck), t = (float) (Math.atan2(f, h) + Math.atan2(L2 * Math.sin(k), L1 + L2 * Math.cos(k)));
        a[o] = t + a[CP]; a[o + 1] = d / (H < .4f ? .4f : H) * (o == PI ? -1 : 1); a[o + 2] = .05f; a[o + 3] = k; a[o + 4] = pie - (t - k);
    }

    /** Walk to run. ph: phase in turns (the left foot lands at 0, the right one at a half); v: speed. */
    public static void andar(float[] a, float ph, float v) { andar(a, ph, v, 1, 0); }
    /** cf, cs: which way it goes, seen from its body (forwards, to the right). The foot on the floor goes back exactly as fast as the body moves on. */
    public static void andar(float[] a, float ph, float v, float cf, float cs) {
        zero(a); float r = sm(1.9f, 4.4f, v), w = cl(v / .6f), p = ph * 6.2831855f, C = ciclo(v), B = apoyo(v), S = B * C, c = cos(p + .15f), s1 = sin(p);
        a[MODO] = 1; a[CADERA] = V(-.026f - .018f * w * cos(2 * p - .75f), -.098f - .034f * cos(2 * p - 6.2831855f * B), r); a[CP] = .03f + .10f * r; a[EP] = .04f + .15f * r; a[HP] = -.85f * (a[CP] + a[EP]);
        a[CY] = .13f * c * w * cf; a[EY] = -(.24f + .10f * r) * c * w * cf; a[HY] = .15f * c * w * cf; a[CR] = -.045f * s1 * w; a[ER] = .055f * s1 * w; a[HR] = -.01f * s1 * w;
        float F0 = V(.5f * S - .03f, .38f * S + .02f, r), pm = (.72f + .28f * r) * w, qh = (.34f * (1 - r) + .06f * r) * w * Math.max(cf, 0), H = .90f + a[CADERA];
        for (int s = 0; s < 2; s++) {
            float q = ph + s * .5f, f, y, pie; q -= (float) Math.floor(q); int o = s == 0 ? PI : PD;
            if (q < B) { float t = q / B, h = qh * (1 - sm(0, .22f, t)), k = pm * sm(V(.50f, .30f, r), 1, t); f = F0 - S * t + talon(h) + punta(k); y = .09f * (cos(h) + cos(k) - 1) + .05f * sin(h) + .17f * sin(k); pie = h - k; }
            else {
                float u = (q - B) / (1 - B), f1 = F0 - S + punta(pm), y1 = .09f * cos(pm) + .17f * sin(pm), f0 = F0 + talon(qh), y0 = .09f * cos(qh) + .05f * sin(qh), m = -C * (1 - B) * .45f, u2 = u * u, u3 = u2 * u;
                f = (2 * u3 - 3 * u2 + 1) * f1 + (u3 - 2 * u2 + u) * m + (3 * u2 - 2 * u3) * f0 + (u3 - u2) * m; y = V(y1, y0, sm(0, 1, u)) + (.05f + .23f * r) * w * 6.75f * u * (1 - u) * (1 - u); pie = V(-pm, qh, sm(.10f, .85f, u)) - .55f * r * sin(3.1416f * cl(u * 1.5f));
            }
            pierna(a, o, H, f * cf, f * cs - (s == 0 ? -1 : 1) * .045f * r, y, pie);
            float ar = (s == 0 ? -1 : 1) * cos(p + .05f) * w; arm(a, s == 0 ? BI : BD, ar * (.36f + .52f * r) * (.4f + .6f * Math.abs(cf)) + .04f + .04f * r, .10f + .05f * r, .10f * r + .12f * Math.max(ar, 0) * r, .22f + .12f * w + 1.12f * r + .30f * ar * (.4f + .6f * r), .04f);
        }
    }
    private static float talon(float q) { return .05f * cos(q) - .09f * sin(q) - .05f; }
    private static float punta(float p) { return .17f - .17f * cos(p) + .09f * sin(p); }

    /** Running away with the hands up. */
    public static void susto(float[] a, float ph, float v, float t) {
        andar(a, ph, Math.max(v, 2f)); arm(a, BI, 2.7f + .25f * sin(t * 13), .45f, 0, .5f + .3f * sin(t * 11), 0); arm(a, BD, 2.7f + .25f * sin(t * 13 + 2), .45f, 0, .5f + .3f * sin(t * 11 + 2), 0); a[EP] = -.05f; a[HP] = -.1f; a[HR] = .12f * sin(t * 9);
    }
    /** Dragging one foot, arms out in front and the head to one side. Standing still it sways. */
    public static void zombi(float[] a, float ph, float v, float t) {
        if (v > .3f) { andar(a, ph, v); float s = sin(ph * 6.2832f); a[PD + 3] *= .45f; a[PD] *= .8f; a[CR] += .07f * s; a[ER] += .10f * s; } else quieto(a, t * .8f, .5f);
        float b = sin(t * 1.9f), c = sin(t * 2.7f + 1); a[EP] = .20f + .05f * b; a[EY] *= .4f; a[HP] = -.18f + .06f * c; a[HR] = .30f + .07f * b; a[HY] = .10f * c;
        arm(a, BI, 1.42f + .10f * b, .02f, 0, .22f + .10f * c, .45f + .15f * b); arm(a, BD, 1.22f + .12f * c, .06f, 0, .42f + .10f * b, .35f - .15f * c);
    }
    /** Flat on its face, pulling itself along with whatever arms it has left. */
    public static void arrastra(float[] a, float ph, float v, float t) {
        zero(a); a[MODO] = 1; float s = sin(ph * 6.2832f), c = sin(ph * 6.2832f + 1.5708f), q = cl(v * 2), b = sin(t * 1.7f); a[CADERA] = -.77f; a[CP] = 1.36f + .03f * c * q; a[EP] = -.30f + .05f * c * q; a[HP] = -.72f + .07f * b; a[HR] = .22f * b; a[CR] = .10f * s * q; a[ER] = .12f * s * q; a[EY] = .16f * s * q; a[CY] = -.10f * s * q;
        float l = .5f + .5f * s * q, r = 1 - l; arm(a, BI, 1.55f + 1.05f * l, .30f + .25f * (1 - l), 0, 1.15f * (1 - l) + .12f, .3f); arm(a, BD, 1.55f + 1.05f * r, .30f + .25f * (1 - r), 0, 1.15f * (1 - r) + .12f, .3f); leg(a, PI, -.06f + .08f * s * q, .10f, .15f, .10f, -1.0f); leg(a, PD, -.03f - .08f * s * q, .14f, .15f, .16f, -1.0f);
    }
    /** Grabs, throws the head forward and closes the mouth. */
    public static void mordisco(float[] a, float t) {
        float w = sm(0, .24f, t) * (1 - sm(.30f, .42f, t)), h = sm(.28f, .42f, t) * (1 - sm(.60f, 1f, t)), in = sm(0, .15f, t) * (1 - sm(.75f, 1f, t)); a[EP] += -.22f * w + .45f * h; a[CP] += .16f * h; a[HP] += -.45f * w + .35f * h; a[HR] *= 1 - in * .7f;
        arm(a, BI, V(a[BI], 1.45f + .35f * w, in), V(a[BI + 1], .25f * w - .12f * h, in), 0, V(a[BI + 3], .25f + .95f * h, in), 0); arm(a, BD, V(a[BD], 1.45f + .35f * w, in), V(a[BD + 1], .25f * w - .12f * h, in), 0, V(a[BD + 3], .25f + .95f * h, in), 0);
    }
    public static void salto(float[] a, float vy, float t) {
        zero(a); float up = cl(vy / 5f), dn = cl(-vy / 8f); a[EP] = .12f - .15f * up + .1f * dn; a[HP] = -.1f + .25f * dn;
        arm(a, BI, .7f * up + 1.0f * dn + .15f * sin(t * 12) * dn, .45f + .7f * dn, 0, .7f, 0); arm(a, BD, -.3f * up + .9f * dn + .15f * sin(t * 12 + 1) * dn, .45f + .7f * dn, 0, .7f, 0);
        leg(a, PI, 1.05f * up + .55f * dn, .06f, 0, 1.25f * up + .7f * dn, -.2f); leg(a, PD, -.25f * up + .15f * dn, .06f, 0, .7f * up + .45f * dn, -.3f);
    }
    public static void agachado(float[] a, float k) {
        float[] b = AG; zero(b); b[EP] = .55f; b[CP] = .30f; b[HP] = -.4f; arm(b, BI, .3f, .5f, 0, .6f, 0); arm(b, BD, .3f, .5f, 0, .6f, 0); leg(b, PI, 1.25f, .12f, .1f, 1.65f, .42f); leg(b, PD, 1.15f, .12f, .1f, 1.6f, .45f); mix(a, b, k);
    }
    /** Down the slope with the knees bent and the arms back; the faster the lower. */
    public static void esqui(float[] a, float t, float k) {
        float b = sin(t * 7.3f), c = sin(t * 4.1f + 1), u = 1 - k; zero(a); a[EP] = .35f + .55f * k; a[CP] = .12f; a[HP] = -.35f - .35f * k; a[ER] = .05f * c; a[EY] = .06f * b;
        arm(a, BI, -.2f - .75f * k + .06f * b, .35f + .5f * u + .08f * c, 0, .45f, 0); arm(a, BD, -.2f - .75f * k + .06f * c, .35f + .5f * u + .08f * b, 0, .45f, 0); leg(a, PI, .85f + .25f * k, .11f, .05f, 1.20f + .30f * k, .38f); leg(a, PD, .75f + .25f * k + .05f * b, .11f, .05f, 1.12f + .30f * k, .38f);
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
    /** Getting up from the floor, face down (push up, one knee, stand) or face up (sit, roll over the feet, stand): t in 0..1, the root already standing over the hips. */
    public static void levantarse(float[] a, float t, boolean boca) {
        float[][] k = boca ? BOCA : ESPALDA; float x = cl(t) * 4; int i = Math.min(3, (int) x); float u = x - i, u2 = u * u, u3 = u2 * u; float[] p0 = k[Math.max(0, i - 1)], p1 = k[i], p2 = k[i + 1], p3 = k[Math.min(4, i + 2)];
        for (int j = 0; j < N; j++) a[j] = .5f * (2 * p1[j] + (p2[j] - p0[j]) * u + (2 * p0[j] - 5 * p1[j] + 4 * p2[j] - p3[j]) * u2 + (3 * p1[j] - p0[j] - 3 * p2[j] + p3[j]) * u3); a[MODO] = 1;
    }
    private static float[] clave(float h, float cp, float ep, float hp, float giro) { float[] a = new float[N]; a[MODO] = 1; a[CADERA] = h - .90f; a[CP] = cp; a[EP] = ep; a[HP] = hp; a[EY] = giro; a[CR] = giro * .3f; return a; }
    private static final float[][] BOCA = new float[5][], ESPALDA = new float[5][];
    static {
        float[] a = BOCA[0] = clave(.15f, 1.42f, 0, -.5f, 0); arm(a, BI, -.1f, .95f, 0, 2.1f, 0); arm(a, BD, -.1f, .95f, 0, 2.1f, 0); leg(a, PI, -.03f, .08f, .1f, .08f, -1.1f); leg(a, PD, .15f, .12f, .1f, .5f, -1.1f);
        a = BOCA[1] = clave(.47f, .95f, .12f, -.55f, 0); arm(a, BI, 1.25f, .15f, 0, .35f, 0); arm(a, BD, 1.20f, .15f, 0, .40f, 0); pierna(a, PI, .47f, -.24f, 0, .12f, -1.2f); pierna(a, PD, .47f, -.32f, .02f, .12f, -1.2f);
        a = BOCA[2] = clave(.52f, .32f, .45f, -.45f, .18f); arm(a, BI, 1.05f, .10f, 0, .80f, 0); arm(a, BD, .75f, .30f, 0, .35f, 0); pierna(a, PI, .52f, .30f, -.03f, .09f, 0); pierna(a, PD, .52f, -.30f, .03f, .15f, -1.0f);
        a = BOCA[3] = clave(.72f, .36f, .42f, -.45f, .08f); arm(a, BI, .60f, .15f, 0, .70f, 0); arm(a, BD, .20f, .28f, 0, .60f, 0); pierna(a, PI, .72f, .15f, -.02f, .09f, 0); pierna(a, PD, .72f, -.20f, .02f, .13f, -.45f);
        a = BOCA[4] = new float[N]; quieto(a, 0, 0); a[MODO] = 1; a[CADERA] = -.012f; ESPALDA[4] = a;
        a = ESPALDA[0] = clave(.14f, -1.42f, .05f, .25f, 0); arm(a, BI, -.05f, .75f, 0, .5f, 0); arm(a, BD, .05f, .65f, 0, .6f, 0); leg(a, PI, .10f, .10f, .1f, .15f, -.4f); leg(a, PD, .35f, .12f, .1f, .8f, -.2f);
        a = ESPALDA[1] = clave(.15f, -.50f, .78f, .10f, .15f); arm(a, BI, .95f, .10f, 0, .75f, 0); arm(a, BD, -.75f, .38f, 0, .15f, -.4f); pierna(a, PI, .15f, .40f, -.04f, .09f, 0); pierna(a, PD, .15f, .47f, .05f, .09f, .1f);
        a = ESPALDA[2] = clave(.35f, .30f, .52f, -.40f, .22f); arm(a, BI, .95f, .20f, 0, .50f, 0); arm(a, BD, .55f, .35f, 0, .15f, 0); pierna(a, PI, .35f, .13f, -.05f, .09f, 0); pierna(a, PD, .35f, -.06f, .05f, .15f, -.55f);
        a = ESPALDA[3] = clave(.67f, .42f, .42f, -.45f, .08f); arm(a, BI, .55f, .22f, 0, .65f, 0); arm(a, BD, .30f, .28f, 0, .60f, 0); pierna(a, PI, .67f, .08f, -.03f, .09f, 0); pierna(a, PD, .67f, -.10f, .03f, .10f, -.15f);
    }
}
