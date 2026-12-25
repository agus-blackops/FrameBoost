package wallop.gfx;

import java.nio.FloatBuffer;
import java.util.Random;
import wallop.math.Q;
import wallop.math.V;

/** Particles (smoke, fire, sparks, dust, splinters, water, confetti) and the marks left on the floor and the walls. */
public final class Chispas {
    /** Cells of the sprite sheet. */
    public static final int HUMO = 0, FUEGO = 4, LUZ = 6, PUNTO = 7, ESTRELLA = 8, ARO = 9, GOTA = 10, PAJA = 11, CRISTAL = 12, ASTILLA = 13, PAPEL = 14, ESTALLIDO = 15;
    /** Baked films (tools/fluidos.py): first frame, and how many. */
    public static final int F_EXPLOSION = 0, F_HUMO = 64, F_LLAMA = 128, F_AGUA = 192, F_HUMO2 = 224;
    public static final int SALPICA = 0, QUEMA = 4, GRIETA = 6, RUEDA = 8, PISADA = 9, POLVO = 10, SOMBRA = 11, CHARCO = 12, FLECHA = 13, EQUIS = 14, DIANA = 15;
    private static final int MAX = 1400, MARKS = 320;

    private final float[] x = new float[MAX], y = new float[MAX], z = new float[MAX], vx = new float[MAX], vy = new float[MAX], vz = new float[MAX], life = new float[MAX], max = new float[MAX], s0 = new float[MAX], s1 = new float[MAX],
            r = new float[MAX], g = new float[MAX], b = new float[MAX], a = new float[MAX], rot = new float[MAX], vr = new float[MAX], grav = new float[MAX], drag = new float[MAX], lit = new float[MAX], add = new float[MAX], str = new float[MAX], floor = new float[MAX];
    private final int[] cell = new int[MAX], film = new int[MAX]; private final float[] espejo = new float[MAX];
    /** Rings on the water: x, z, age, strength. */
    private final float[] onda = new float[32]; private int ko;
    int ondas(float[] o) { int c = 0; for (int k = 0; k < 32; k += 4) if (onda[k + 3] > 0) { System.arraycopy(onda, k, o, c * 4, 4); c++; } return c; }
    public void onda(float px, float pz, float k) { onda[ko] = px; onda[ko + 1] = pz; onda[ko + 2] = 0; onda[ko + 3] = Math.min(1.4f, k); ko = (ko + 4) % 32; }
    private int n;
    private final float[] m = new float[MARKS * 16], mLife = new float[MARKS], mTam = new float[MARKS], mCrece = new float[MARKS]; private int mk, mn;
    private final Random q = new Random(3);
    public float wind = 0.4f;
    /** How many particles effects may ask for (quality). */
    public float amount = 1f;
    private final Integer[] ord = new Integer[MAX]; private final float[] key = new float[MAX];

    /** Light that the fire and the blasts give: place, reach, colour, life left and whole, and how much is burning there. */
    private final java.util.ArrayList<float[]> luces = new java.util.ArrayList<>(); private float reloj;
    void alumbra(Renderer R) { for (int k = 0; k < luces.size(); k++) { float[] l = luces.get(k); float q0 = l[7] / l[8], f = l[9] > 0 ? Math.min(1, l[7] * 4) * (.80f + .13f * (float) Math.sin(reloj * 17 + l[0] * 3) + .10f * (float) Math.sin(reloj * 29 + l[2] * 5)) : q0 * q0; R.light(l[0], l[1], l[2], l[3], l[4] * f, l[5] * f, l[6] * f); } }
    private void fogonazo(float px, float py, float pz, float R, float cr, float cg, float cb, float t) { luces.add(new float[]{px, py, pz, R, cr, cg, cb, t, t, 0}); }
    /** A flame feeds the light of the fire it belongs to. */
    private void brasa(float px, float py, float pz, float k) {
        float[] c = null; float cd = 3.4f; for (float[] l : luces) { if (l[9] <= 0) continue; float d = Math.abs(l[0] - px) + Math.abs(l[1] - py) * .7f + Math.abs(l[2] - pz); if (d < cd) { cd = d; c = l; } } if (c == null) { if (luces.size() > 14) return; luces.add(c = new float[]{px, py + .5f, pz, 5, 0, 0, 0, .1f, .5f, .01f}); }
        c[0] += (px - c[0]) * .04f; c[1] += (py + .5f - c[1]) * .04f; c[2] += (pz - c[2]) * .04f; c[7] = .5f; c[9] = Math.min(9, c[9] + .30f * k);
    }

    public void clear() { n = 0; mk = mn = 0; java.util.Arrays.fill(onda, 0); luces.clear(); }
    public int count() { return n; }
    public float rnd(float k) { return (q.nextFloat() - 0.5f) * 2f * k; }
    public float rnd(float lo, float hi) { return lo + q.nextFloat() * (hi - lo); }

    /** The last particle made, to finish setting it up. */
    private int i;
    public Chispas put(int c, float px, float py, float pz, float ux, float uy, float uz, float t, float size, float grow) {
        i = n < MAX ? n++ : q.nextInt(MAX);
        cell[i] = c; x[i] = px; y[i] = py; z[i] = pz; vx[i] = ux; vy[i] = uy; vz[i] = uz; life[i] = max[i] = t; s0[i] = size; s1[i] = grow; r[i] = g[i] = b[i] = a[i] = 1f; rot[i] = rnd(3.14f); vr[i] = 0f; grav[i] = 0f; drag[i] = 0f; lit[i] = 0f; add[i] = 0f; str[i] = 0f; floor[i] = -1e9f; film[i] = -1; espejo[i] = 0f;
        if (c >= HUMO && c < HUMO + 4) { film[i] = c < HUMO + 2 ? F_HUMO : F_HUMO2; espejo[i] = q.nextBoolean() ? -1f : 0f; s0[i] *= 1.35f; s1[i] *= 1.30f; }
        else if (c >= FUEGO && c < FUEGO + 2) film(F_LLAMA, .15f);
        return this;
    }
    /** Uses one of the films instead of a cell; giro: how much it may be tilted. */
    public Chispas film(int f, float giro) { film[i] = f; rot[i] = rnd(giro); espejo[i] = q.nextBoolean() ? -1f : 0f; return this; }
    public Chispas col(float cr, float cg, float cb, float ca) { r[i] = cr; g[i] = cg; b[i] = cb; a[i] = ca; return this; }
    public Chispas fis(float gr, float dr, float spin) { grav[i] = gr; drag[i] = dr; vr[i] = spin; return this; }
    /** lit: takes the light of the scene; glow: adds light instead of covering; stretch: seconds of its path it draws. */
    public Chispas luz(float li, float glow, float stretch) { lit[i] = li; add[i] = glow; str[i] = stretch; return this; }
    public Chispas suelo(float fy) { floor[i] = fy; return this; }

    public void update(float dt) {
        reloj += dt; for (int k = luces.size() - 1; k >= 0; k--) { float[] l = luces.get(k); if (l[9] > 0) { l[9] = Math.max(.01f, l[9] - l[9] * 1.6f * dt); float e = Math.min(1, l[9] / 3.2f); l[3] = 6 + 8 * e; l[4] = 6 + 30 * e; l[5] = 2.5f + 12.5f * e; l[6] = .6f + 2.8f * e; } if ((l[7] -= dt) <= 0) luces.remove(k); }
        for (int k = 0; k < n; k++) {
            life[k] -= dt;
            if (life[k] <= 0f) { move(--n, k); k--; continue; }
            float d = 1f / (1f + drag[k] * dt);
            vx[k] = vx[k] * d + (lit[k] > 0f && grav[k] <= 0f ? wind * dt * drag[k] * 0.3f : 0f); vy[k] = vy[k] * d + grav[k] * dt; vz[k] *= d;
            x[k] += vx[k] * dt; y[k] += vy[k] * dt; z[k] += vz[k] * dt; rot[k] += vr[k] * dt;
            if (y[k] < floor[k]) { y[k] = floor[k]; if (vy[k] < 0f) vy[k] *= -0.3f; vx[k] *= 0.6f; vz[k] *= 0.6f; vr[k] *= 0.5f; if (str[k] > 0f && vx[k] * vx[k] + vz[k] * vz[k] < 0.2f) str[k] = 0f; }
        }
        for (int k = 0; k < 32; k += 4) if (onda[k + 3] > 0) { onda[k + 2] += dt; if (onda[k + 2] > 4.5f) onda[k + 3] = 0; }
        for (int k = 0; k < mn; k++) if (mCrece[k] > 0f) { float s = m[k * 16 + 3] += Math.min(mCrece[k], (mTam[k] - m[k * 16 + 3]) * 1.5f) * dt; if (s > mTam[k] * .985f) mCrece[k] = 0; }
        for (int k = 0; k < mn; k++) if (mLife[k] > 0f) { mLife[k] -= dt; if (mLife[k] < 1f) m[k * 16 + 11] = Math.max(0f, m[k * 16 + 11] - dt * m[k * 16 + 11] / Math.max(mLife[k], 0.01f)); }
    }
    private void move(int f, int t) {
        x[t] = x[f]; y[t] = y[f]; z[t] = z[f]; vx[t] = vx[f]; vy[t] = vy[f]; vz[t] = vz[f]; life[t] = life[f]; max[t] = max[f]; s0[t] = s0[f]; s1[t] = s1[f]; r[t] = r[f]; g[t] = g[f]; b[t] = b[f]; a[t] = a[f]; rot[t] = rot[f]; vr[t] = vr[f]; grav[t] = grav[f]; drag[t] = drag[f]; lit[t] = lit[f]; add[t] = add[f]; film[t] = film[f]; espejo[t] = espejo[f]; str[t] = str[f]; floor[t] = floor[f]; cell[t] = cell[f];
    }

    int fill(Renderer R) {
        if (n == 0) return 0;
        final V c = R.cam.pos, f = R.cam.fwd;
        for (int k = 0; k < n; k++) { ord[k] = k; key[k] = (x[k] - c.x) * f.x + (y[k] - c.y) * f.y + (z[k] - c.z) * f.z; }
        java.util.Arrays.sort(ord, 0, n, BY);
        FloatBuffer o = R.scratch(n);
        for (int j = 0; j < n; j++) {
            int k = ord[j]; if (key[k] < 0.1f) continue;
            float t = 1f - life[k] / max[k], s = s0[k] + (s1[k] - s0[k]) * (float) Math.sqrt(t), al = a[k] * Math.min(1f, t * 14f + (add[k] > 0f ? 1f : 0.15f)) * (lit[k] > 0f ? (1f - t) * (1f - t * 0.3f) : Math.min(1f, (1f - t) * 2.5f));
            if (film[k] >= 0) {
                int F = film[k]; float N = F >= F_AGUA ? 31 : 63, fr = F == F_LLAMA ? (rot[k] * 977f + 4000f + (max[k] - life[k]) * 32f) % 64f : t * N, op = F == F_LLAMA ? Math.min(1f, t * 5f) * Math.min(1f, (1f - t) * 3f) : Math.min(1f, t * 20f + .2f) * Math.min(1f, (1f - t) * 5f) * (F == F_HUMO || F == F_HUMO2 ? 1f - .65f * t : 1f);
                o.put(x[k]).put(y[k]).put(z[k]).put(s).put(vx[k]).put(vy[k]).put(vz[k]).put(espejo[k]).put(r[k]).put(g[k]).put(b[k]).put(a[k] * op).put(16 + F + Math.min(fr, F == F_LLAMA ? 63.99f : N)).put(rot[k]).put(lit[k]).put(add[k] * (F == F_LLAMA ? op : 1f)); continue;
            }
            o.put(x[k]).put(y[k]).put(z[k]).put(s).put(vx[k]).put(vy[k]).put(vz[k]).put(str[k]).put(r[k]).put(g[k]).put(b[k]).put(al).put(cell[k]).put(rot[k]).put(lit[k]).put(add[k]);
        }
        int c2 = o.position() / 16; o.flip(); return c2;
    }
    private final java.util.Comparator<Integer> BY = new java.util.Comparator<Integer>() { @Override public int compare(Integer p, Integer q) { return Float.compare(key[q], key[p]); } };

    /** Leaves a mark on a surface. sx, sy: proportions. life 0 = stays. glow > 0 = painted light, not shaded. */
    public void mark(int c, float px, float py, float pz, float nx, float ny, float nz, float size, float turn, float sx, float sy, float cr, float cg, float cb, float ca, float lifeT, float glow) {
        Q k = new Q().fromTo(new V(0, 0, 1), new V(nx, ny, nz)), t = new Q().axis(0, 0, 1, turn); k.mul(new Q(k), t);
        int o = mk * 16; mCrece[mk] = 0; mLife[mk] = lifeT; mk = (mk + 1) % MARKS; mn = Math.min(MARKS, Math.max(mn, mk == 0 ? MARKS : mk));
        float e = 0.012f + (mk % 7) * 0.0012f;
        m[o] = px + nx * e; m[o + 1] = py + ny * e; m[o + 2] = pz + nz * e; m[o + 3] = size; m[o + 4] = k.x; m[o + 5] = k.y; m[o + 6] = k.z; m[o + 7] = k.w; m[o + 8] = cr; m[o + 9] = cg; m[o + 10] = cb; m[o + 11] = ca; m[o + 12] = c; m[o + 13] = sx; m[o + 14] = sy; m[o + 15] = glow;
    }
    int fillMarks(Renderer R) { if (mn == 0) return 0; FloatBuffer o = R.scratch(mn); int c = 0; for (int k = 0; k < mn; k++) if (m[k * 16 + 11] > 0.01f) { o.put(m, k * 16, 16); c++; } o.flip(); return c; }

    /** When set, every recipe leaves a note here so that a replay can repeat it. */
    public java.util.ArrayList<float[]> registro;
    private void nota(float... v) { if (registro != null) registro.add(v); }
    /** Repeats a noted recipe (its code at index o). */
    public void repite(float[] e, int o) {
        switch ((int) e[o]) {
            case 0: polvo(e[o + 1], e[o + 2], e[o + 3], e[o + 4], e[o + 5], e[o + 6], e[o + 7]); break;
            case 1: chispas(e[o + 1], e[o + 2], e[o + 3], e[o + 4], e[o + 5], e[o + 6], (int) e[o + 7], e[o + 8]); break;
            case 2: trozos((int) e[o + 1], e[o + 2], e[o + 3], e[o + 4], (int) e[o + 5], e[o + 6], e[o + 7], e[o + 8], e[o + 9], e[o + 10], e[o + 11]); break;
            case 3: explosion(e[o + 1], e[o + 2], e[o + 3], e[o + 4]); break;
            case 4: fuego(e[o + 1], e[o + 2], e[o + 3], e[o + 4]); break;
            case 5: agua(e[o + 1], e[o + 2], e[o + 3], e[o + 4]); break;
            case 7: llama(e[o + 1], e[o + 2], e[o + 3], e[o + 4]); break;
            case 8: sangre(e[o + 1], e[o + 2], e[o + 3], e[o + 4], e[o + 5], e[o + 6], e[o + 7], e[o + 8]); break;
            case 9: mancha((int) e[o + 1], e[o + 2], e[o + 3], e[o + 4], e[o + 5], e[o + 6], e[o + 7], e[o + 8], e[o + 9], e[o + 10], e[o + 11], e[o + 12]); break;
            default: confeti(e[o + 1], e[o + 2], e[o + 3], (int) e[o + 4]);
        }
    }

    // --------------------------------------------------------------------------------- recipes ----

    public void polvo(float px, float py, float pz, float k, float cr, float cg, float cb) {
        nota(0, px, py, pz, k, cr, cg, cb);
        int c = (int) (6 * k * amount) + 1;
        for (int j = 0; j < c; j++) put(HUMO + q.nextInt(4), px + rnd(.2f * k), py + rnd(0f, .15f), pz + rnd(.2f * k), rnd(1.1f * k), rnd(.2f, .9f * k), rnd(1.1f * k), rnd(.5f, 1.3f), .12f * k, .60f * k + .2f).col(cr, cg, cb, Math.min(.30f, .11f + .14f * k)).fis(.1f, 2.2f, rnd(1f)).luz(1f, 0f, 0f);
    }
    public void chispas(float px, float py, float pz, float nx, float ny, float nz, int c, float sp) {
        nota(1, px, py, pz, nx, ny, nz, c, sp);
        c = (int) (c * amount) + 1;
        for (int j = 0; j < c; j++) put(LUZ, px, py, pz, nx * sp * .5f + rnd(sp * .6f), ny * sp * .5f + rnd(sp * .6f) + sp * .15f, nz * sp * .5f + rnd(sp * .6f), rnd(.2f, .7f), .018f, .006f).col(9f, 5f, 1.6f, 1f).fis(-12f, .6f, 0f).luz(0f, 1f, .028f).suelo(py - 3f);
    }
    public void trozos(int c, float px, float py, float pz, int num, float sp, float size, float cr, float cg, float cb, float fl) {
        nota(2, c, px, py, pz, num, sp, size, cr, cg, cb, fl);
        num = (int) (num * amount) + 1;
        for (int j = 0; j < num; j++) { float k = rnd(.8f, 1.15f); put(c, px + rnd(.15f), py + rnd(.15f), pz + rnd(.15f), rnd(sp), rnd(sp * .1f, sp * 1.1f), rnd(sp), rnd(1.1f, 2.6f), size * rnd(.5f, 1.3f), size * .8f).col(cr * k, cg * k, cb * k, 1f).fis(-13f, .4f, rnd(12f)).luz(.9f, 0f, 0f).suelo(fl + .02f); }
    }
    /** Blood thrown at a speed (vx, vy, vz). k: how much; below .3, just the drops of a jet. fl: height of the floor. */
    public void sangre(float px, float py, float pz, float ux, float uy, float uz, float k, float fl) {
        nota(8, px, py, pz, ux, uy, uz, k, fl); int c = (int) (38 * k * amount) + 1; float d = k < .3f ? .5f : 1.6f + k;
        for (int j = 0; j < c; j++) { float s = rnd(.25f, 1.1f), w = rnd(.7f, 1.2f); put(GOTA, px + rnd(.04f), py + rnd(.04f), pz + rnd(.04f), ux * s + rnd(d), uy * s + rnd(d * .8f) + .4f, uz * s + rnd(d), rnd(.55f, 1.1f), rnd(.012f, .030f), .010f).col(.15f * w, .004f * w, .003f * w, 1f).fis(-12.5f, .25f, 0).luz(.8f, 0f, .035f).suelo(fl + .015f); }
        if (k < .3f) return;
        for (int j = 0; j < 2 + 3 * k * amount; j++) put(HUMO + q.nextInt(4), px + rnd(.08f), py + rnd(.08f), pz + rnd(.08f), ux * .22f + rnd(.6f), uy * .15f + rnd(.5f), uz * .22f + rnd(.6f), rnd(.18f, .42f), .06f + .06f * k, .20f + .22f * k).col(.13f, .004f, .003f, .20f).fis(-1.2f, 3.2f, rnd(1f)).luz(1f, 0f, 0f);
    }
    /** A stain that spreads up to tam (grow: metres per second; 0 = at once). */
    public void mancha(int c, float px, float py, float pz, float nx, float ny, float nz, float tam, float turn, float sx, float sy, float grow) {
        nota(9, c, px, py, pz, nx, ny, nz, tam, turn, sx, sy, grow); int k = mk; mark(c, px, py, pz, nx, ny, nz, grow > 0 ? tam * .25f : tam, turn, sx, sy, .075f, .0022f, .0018f, .95f, 55, 0); mTam[k] = tam; mCrece[k] = grow;
    }
    public void explosion(float px, float py, float pz, float k) {
        nota(3, px, py, pz, k); fogonazo(px, py + .9f * Math.min(1, k), pz, 20 + 10 * k, 520 * k, 285 * k, 115 * k, .45f); java.util.ArrayList<float[]> reg = registro; registro = null;
        put(LUZ, px, py + .3f * k, pz, 0, 0, 0, .13f, 2.2f * k, 4.2f * k).col(4.2f, 2.5f, 1.0f, 1f).luz(0f, 1f, 0f);
        put(ESTALLIDO, px, py + .2f, pz, 0, 0, 0, .12f, .7f * k, 2.4f * k).col(6.5f, 3.7f, 1.2f, 1f).luz(0f, 1f, 0f);
        put(ARO, px, py + .1f, pz, 0, 0, 0, .22f, .5f * k, 4.6f * k).col(1.1f, .95f, .8f, .20f).luz(0f, 1f, 0f);
        put(HUMO, px, py + 1.0f * k, pz, 0, .55f * k, 0, 2.5f, 2.3f * k, 3.5f * k).film(F_EXPLOSION, .15f).col(.17f, .155f, .14f, 1f).fis(.10f, .9f, 0).luz(1f, 1.0f, 0f);
        int c = Math.max(2, (int) (5 * amount * Math.min(k, 1.3f)));
        for (int j = 0; j < c; j++) { double t = j * 6.283 / c + rnd(.5f); float ca = (float) Math.cos(t), sa = (float) Math.sin(t); put(HUMO, px + ca * .8f * k, py + rnd(.1f, 1.0f) * k, pz + sa * .8f * k, ca * 3.0f * k, rnd(.4f, 2.4f) * k, sa * 3.0f * k, rnd(1.0f, 1.8f), 1.0f * k, rnd(1.6f, 2.3f) * k).film(F_EXPLOSION, 1.7f).col(.15f, .135f, .12f, .95f).fis(.25f, 2.4f, 0).luz(1f, rnd(.7f, 1.0f), 0f); }
        c = Math.max(2, (int) (6 * amount * Math.min(k, 1.5f)));
        for (int j = 0; j < c; j++) { float e = rnd(.07f, .14f); put(HUMO + q.nextInt(4), px + rnd(.5f * k), py + rnd(.6f, 1.6f) * k, pz + rnd(.5f * k), rnd(.9f * k), rnd(1.4f, 3.0f) * k, rnd(.9f * k), rnd(3f, 5.5f), .55f * k, 1.9f * k).col(e, e * .95f, e * .90f, .75f).fis(.25f, 1.1f, rnd(.25f)).luz(1f, 0f, 0f); }
        chispas(px, py + .2f, pz, 0, 1, 0, (int) (40 * k), 13f);
        for (int j = 0; j < 14 * amount; j++) { double t = q.nextDouble() * 6.283; float v = rnd(3f, 8f) * k; put(LUZ, px, py + .3f, pz, (float) Math.cos(t) * v, rnd(4f, 10f) * k, (float) Math.sin(t) * v, rnd(.9f, 1.9f), .045f, .012f).col(8f, 3.4f, .8f, 1f).fis(-9.5f, .35f, 0f).luz(0f, 1f, .03f).suelo(py - 3f); }
        for (int j = 0; j < 9 * amount; j++) { double t = j / (9 * amount) * 6.28 + rnd(.2f); put(HUMO + q.nextInt(4), px, py - .1f, pz, (float) Math.cos(t) * 7f * k, .4f, (float) Math.sin(t) * 7f * k, rnd(1.0f, 1.9f), .3f * k, 1.3f * k).col(.55f, .48f, .40f, .55f).fis(0f, 3.6f, rnd(.6f)).luz(1f, 0f, 0f); }
        registro = reg;
    }
    public void fuego(float px, float py, float pz, float k) {
        nota(4, px, py, pz, k); brasa(px, py, pz, k); int c = q.nextInt(12);
        if (c < 4) { float h = rnd(.42f, .62f) * k; put(FUEGO, px + rnd(.13f * k), py + h * .80f, pz + rnd(.13f * k), 0, rnd(.02f, .10f), 0, rnd(.9f, 1.4f), h, h * 1.08f).col(.10f, .09f, .08f, .8f).luz(1f, rnd(.55f, .85f), 0f); }
        else if (c < 6) put(LUZ, px + rnd(.2f * k), py + rnd(.2f, .5f) * k, pz + rnd(.2f * k), rnd(.4f), rnd(1.0f, 2.4f), rnd(.4f), rnd(.6f, 1.5f), .012f, .005f).col(8f, 3.2f, .7f, 1f).fis(.6f, .8f, 0f).luz(0f, 1f, .02f);
        else if (c < 8) put(HUMO + q.nextInt(4), px + rnd(.12f), py + .95f * k, pz + rnd(.12f), rnd(.12f), rnd(.9f, 1.4f), rnd(.12f), rnd(2.2f, 3.8f), .20f * k, .85f * k).col(.10f, .095f, .09f, .42f).fis(.15f, .4f, rnd(.3f)).luz(1f, 0f, 0f);
    }
    /** One tongue of a big fire, now and then with its smoke and its sparks. */
    public void llama(float px, float py, float pz, float k) {
        nota(7, px, py, pz, k); brasa(px, py, pz, k * 1.3f); float h = rnd(.60f, 1.05f) * k; int c = q.nextInt(12);
        put(FUEGO, px + rnd(.15f * k), py + h * .58f, pz + rnd(.15f * k), 0, rnd(.15f, .55f), 0, rnd(.75f, 1.25f), h, h * 1.18f).col(.10f, .09f, .08f, .85f).luz(1f, rnd(.60f, .92f), 0f);
        if (c < 3) put(LUZ, px + rnd(.25f * k), py + rnd(.2f, .9f) * k, pz + rnd(.25f * k), rnd(.7f), rnd(1.4f, 3.6f), rnd(.7f), rnd(.8f, 2.4f), .014f, .005f).col(8f, 3.2f, .7f, 1f).fis(.5f, .7f, 0f).luz(0f, 1f, .02f);
        else if (c < 5) { float e = rnd(.045f, .085f); put(HUMO + q.nextInt(4), px + rnd(.25f), py + 1.15f * k, pz + rnd(.25f), rnd(.25f), rnd(1.3f, 2.3f), rnd(.25f), rnd(3.2f, 5.2f), .34f * k, 1.7f * k).col(e, e * .96f, e * .92f, .58f).fis(.10f, .25f, rnd(.3f)).luz(1f, 0f, 0f); }
    }
    public void agua(float px, float py, float pz, float k) {
        nota(5, px, py, pz, k); onda(px, pz, .45f + .65f * k);
        float h = .75f + 1.05f * k; put(HUMO, px, py + h * .74f, pz, 0, 0, 0, 1.15f + .15f * k, h, h * 1.06f).film(F_AGUA, .06f).col(.80f, .90f, .95f, .95f).luz(1f, -1f, 0f);
        for (int j = 0; j < 3 * amount * Math.min(1, k); j++) { float g2 = h * rnd(.45f, .7f); put(HUMO, px + rnd(.5f * k), py + g2 * .74f, pz + rnd(.5f * k), 0, 0, 0, rnd(.8f, 1.15f), g2, g2).film(F_AGUA, .3f).col(.78f, .88f, .94f, .8f).luz(1f, -1f, 0f); }
        int c = (int) (22 * k * amount);
        for (int j = 0; j < c; j++) put(GOTA, px + rnd(.4f * k), py, pz + rnd(.4f * k), rnd(2.6f * k), rnd(2f, 6.4f * k), rnd(2.6f * k), rnd(.5f, 1.2f), .028f * k + .006f, .02f).col(.75f, .88f, .95f, .75f).fis(-13f, .3f, 0f).luz(.8f, 0f, .02f);
        for (int j = 0; j < 4 * k; j++) put(HUMO + q.nextInt(4), px + rnd(.5f * k), py + .3f, pz + rnd(.5f * k), rnd(1.2f * k), rnd(.6f, 1.8f * k), rnd(1.2f * k), rnd(.9f, 1.8f), .25f * k, .9f * k).col(.80f, .87f, .92f, .26f).fis(-1f, 1.5f, rnd(.5f)).luz(1f, 0f, 0f);
    }
    public void confeti(float px, float py, float pz, int c) {
        nota(6, px, py, pz, c);
        float[][] p = {{.95f, .25f, .2f}, {1f, .75f, .1f}, {.2f, .7f, .95f}, {.35f, .85f, .4f}, {.85f, .35f, .85f}};
        for (int j = 0; j < c * amount; j++) { float[] k = p[q.nextInt(5)]; put(PAPEL, px + rnd(1.5f), py + rnd(1f), pz + rnd(1.5f), rnd(3f), rnd(1f, 5f), rnd(3f), rnd(2f, 4.5f), rnd(.03f, .06f), .04f).col(k[0], k[1], k[2], 1f).fis(-3.2f, 1.6f, rnd(9f)).luz(.6f, 0f, 0f); }
    }
}
