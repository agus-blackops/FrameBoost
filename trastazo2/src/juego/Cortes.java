package juego;

import static wallop.anim.Esq.*;
import java.util.ArrayList;
import java.util.Random;
import wallop.anim.Esq;
import wallop.anim.Muneco;
import wallop.anim.Pose;
import wallop.gfx.Chispas;
import wallop.gfx.Lote;
import wallop.gfx.Mallas;
import wallop.gfx.Mat;
import wallop.gfx.Piel;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.Body;
import wallop.phys.World;

/** What comes off a zombie: limbs that fall on their own, raw stumps, jets, pools and lumps.
 *  Only in the plague of the valley, and only for those who have said yes to the warning (Plato.gore). */
final class Cortes {
    /** An arm, a leg or a head on the loose. */
    static final class Miembro { Muneco.Resto r; final Piel.Dibujo dib = new Piel.Dibujo(); int raiz, bones; float t, encoge = 1, cae; boolean toca, charco, hecho; Repeticion.PistaA pista; final V c = new V(); Body b; }
    private static final class Chorro { Actor a; Miembro m; int h; float t, ac, mancha, piso; }
    /** A lump: where it is at any moment comes out of how it was thrown, so a replay can ask for any moment. */
    private static final class Cacho { float t0, r0, x, y, z, vx, vy, vz, t1, piso, tam, w; final V eje = new V(); boolean hueso, cayo; }
    private static final class Cuerpo { Actor a; float t; boolean charco; }

    final ArrayList<Miembro> sueltos = new ArrayList<>(); private final ArrayList<Chorro> chorros = new ArrayList<>(); private final ArrayList<Cacho> cachos = new ArrayList<>(); private final ArrayList<Cuerpo> cuerpos = new ArrayList<>();
    private final Plato p; final Random az = new Random(5); private final Pose pose = new Pose(); private float tLimpia, tSon; int arrancados;
    Cortes(Plato p) { this.p = p; }

    // ------------------------------------------------------------------------ bones that are missing ----

    private static final float NADA = .001f;
    /** Bone a becomes a dot on the joint j, carried by another bone. */
    private static void punto(float[] m, int de, int a, V j) {
        for (int r = 0; r < 3; r++) { int k = de * 12 + r * 4, q = a * 12 + r * 4; float x = m[k] * j.x + m[k + 1] * j.y + m[k + 2] * j.z + m[k + 3], A = m[k] * NADA, B = m[k + 1] * NADA, C = m[k + 2] * NADA; m[q] = A; m[q + 1] = B; m[q + 2] = C; m[q + 3] = x - A * j.x - B * j.y - C * j.z; }
    }
    /** Hides those bones: what they carried closes over the joint. */
    static void recorta(float[] m, int fuera) { for (int i = 1; i < N; i++) if ((fuera >> i & 1) != 0) { int a = PADRE[i]; if ((fuera >> a & 1) != 0) System.arraycopy(m, a * 12, m, i * 12, 12); else punto(m, a, i, PIV[i]); } }
    /** Hides everything but a limb. */
    static void aisla(float[] m, int raiz, int bones) { int r = Esq.rama(raiz); recorta(m, r & ~bones); for (int i = 0; i < N; i++) if ((r >> i & 1) == 0) punto(m, raiz, i, PIV[raiz]); }
    static void encoge(float[] m, float s, float x, float y, float z) { for (int i = 0; i < N * 3; i++) { int o = i * 4; float c = i % 3 == 0 ? x : i % 3 == 1 ? y : z; m[o] *= s; m[o + 1] *= s; m[o + 2] *= s; m[o + 3] = c + (m[o + 3] - c) * s; } }
    private static boolean falta(float[] m, int i) { int o = i * 12; return m[o] * m[o] + m[o + 1] * m[o + 1] + m[o + 2] * m[o + 2] < .01f; }

    // ---------------------------------------------------------------------------------- the stumps ----

    private static final float[] GROSOR = {0, 0, .050f, .060f, .040f, .030f, .060f, .040f, .030f, .080f, .054f, .036f, .080f, .054f, .036f};
    private static final V[] DIR = new V[N]; private static final Q[] GIRO = new Q[N], GIRO2 = new Q[N];
    static { V y = new V(0, 1, 0); for (int i = 1; i < N; i++) { DIR[i] = i == CABEZA ? new V(0, 1, 0) : i >= MUSLO_I ? new V(0, -1, 0) : new V(i < BRAZO_D ? -.7071f : .7071f, -.7071f, 0); GIRO[i] = new Q().fromTo(y, DIR[i]); GIRO2[i] = new Q().fromTo(y, new V(DIR[i]).mul(-1)); } }
    private static final Q R = new Q(), O = new Q(), T = new Q(), U = new Q(); private static final V J = new V(), D = new V(), E = new V(), V1 = new V();
    private static void giro(float[] m, int b, Q q) {
        int o = b * 12; float a = m[o], b1 = m[o + 1], c = m[o + 2], d = m[o + 4], e = m[o + 5], f = m[o + 6], g = m[o + 8], h = m[o + 9], i = m[o + 10], t = a + e + i;
        if (t > 0) { float s = (float) Math.sqrt(t + 1) * 2; q.set((h - f) / s, (c - g) / s, (d - b1) / s, s / 4); } else if (a > e && a > i) { float s = (float) Math.sqrt(1 + a - e - i) * 2; q.set(s / 4, (b1 + d) / s, (c + g) / s, (h - f) / s); } else if (e > i) { float s = (float) Math.sqrt(1 + e - a - i) * 2; q.set((b1 + d) / s, s / 4, (f + h) / s, (c - g) / s); } else { float s = (float) Math.sqrt(1 + i - a - e) * 2; q.set((c + g) / s, (f + h) / s, s / 4, (d - b1) / s); }
        q.norm();
    }
    private static void junta(float[] m, int b, int i, V o) { V j = PIV[i]; int k = b * 12; o.set(m[k] * j.x + m[k + 1] * j.y + m[k + 2] * j.z + m[k + 3], m[k + 4] * j.x + m[k + 5] * j.y + m[k + 6] * j.z + m[k + 7], m[k + 8] * j.x + m[k + 9] * j.y + m[k + 10] * j.z + m[k + 11]); }
    /** Flesh and bone wherever a drawn body or limb is cut. */
    static void munones(Piel.Dibujo d, Lote s, V cam) {
        float[] m = d.bones; float x = d.x - cam.x, y = d.y - cam.y, z = d.z - cam.z, l = x * x + y * y + z * z; if (l > 70 * 70) return;
        for (int i = 1; i < N; i++) { boolean a = falta(m, i), b = falta(m, PADRE[i]); if (a != b) munon(m, a ? PADRE[i] : i, i, a, s, l < 16 * 16); }
    }
    private static void munon(float[] m, int b, int i, boolean tronco, Lote s, boolean cerca) {
        junta(m, b, i, J); giro(m, b, R); R.rot(DIR[i], D); if (!tronco) D.mul(-1); O.mul(R, tronco ? GIRO[i] : GIRO2[i]); float r = GROSOR[i], g = r * (tronco ? 1.02f : .94f);
        s.add(Mallas.PENA, J.x - D.x * r * .10f, J.y - D.y * r * .10f, J.z - D.z * r * .10f, O.x, O.y, O.z, O.w, g, r * .52f, g, 0, Mat.LISO, .10f, .004f, .0035f, 1, 0, i, 0, .72f); if (!cerca) return;
        if (!tronco && (i == MUSLO_I || i == MUSLO_D || i == BRAZO_I || i == BRAZO_D) && !falta(m, i + 1)) { float n = i >= MUSLO_I ? .205f : .135f, e = i >= MUSLO_I ? .045f : .030f; s.add(Mallas.CAPSULA, J.x - D.x * n, J.y - D.y * n, J.z - D.z * n, O.x, O.y, O.z, O.w, e, n, e, 0, Mat.LISO, .12f, .008f, .006f, 1, 0, i, 0, .6f);          // the muscle: some skirts have no leg underneath
            if (i >= MUSLO_I) { junta(m, i + 1, i + 1, E); giro(m, i + 1, T); T.rot(DIR[i], V1); s.add(Mallas.CAPSULA, E.x + V1.x * .055f, E.y + V1.y * .055f, E.z + V1.z * .055f, T.x, T.y, T.z, T.w, .046f, .105f, .046f, 0, Mat.LISO, .12f, .008f, .006f, 1, 0, i, 0, .6f); } }
        float h = r * (i == CABEZA ? .55f : tronco ? .95f : .70f); s.add(Mallas.CILINDRO, J.x + D.x * h * .7f, J.y + D.y * h * .7f, J.z + D.z * h * .7f, O.x, O.y, O.z, O.w, r * .30f, h * .55f, r * .30f, 0, Mat.LISO, .48f, .34f, .21f, 1, 0, i, 0, .35f);
        s.add(Mallas.PENA2, J.x + D.x * h * 1.22f, J.y + D.y * h * 1.22f, J.z + D.z * h * 1.22f, O.x, O.y, O.z, O.w, r * .27f, r * .16f, r * .27f, 0, Mat.LISO, .13f, .012f, .008f, 1, 0, i, 0, .6f);
        for (int k = 0; k < 5; k++) {          // torn strips round the edge
            float a = k * 1.2566f + i * .7f, w = r * (.70f + .16f * ((k * 7 + i) % 3)), n = r * (.42f + .22f * ((k * 5 + i) % 3)); T.axis(0, 1, 0, a); U.mul(O, T); T.axis(0, 0, 1, -.45f - .16f * (k % 3)); U.mul(U.norm(), T); U.rot(w, 0, 0, E); boolean claro = k % 2 == 0;
            s.add(Mallas.PENA2, J.x + E.x + D.x * n * .45f, J.y + E.y + D.y * n * .45f, J.z + E.z + D.z * n * .45f, U.x, U.y, U.z, U.w, r * .22f, n, r * .30f, 0, Mat.LISO, claro ? .16f : .075f, claro ? .009f : .0025f, claro ? .007f : .002f, 1, 0, k, 0, .75f);
        }
    }

    // ------------------------------------------------------------------------------------- blood ----

    private World.Hit suelo(float x, float y, float z) { return p.w.ray(x, y + .35f, z, 0, -1, 0, 7, Atrezo.C_FIJO, null); }
    private boolean lejos(V c) { V k = p.r.cam.pos; return Math.abs(c.x - k.x) + Math.abs(c.z - k.z) > 65; }
    private void mancha(int cual, V c, float tam, float crece) { World.Hit h = suelo(c.x, c.y, c.z); if (h != null && h.ny > .5f) p.fx.mancha(cual, h.x, h.y, h.z, h.nx, h.ny, h.nz, tam, az.nextFloat() * 6.28f, .85f + az.nextFloat() * .3f, .85f + az.nextFloat() * .3f, crece); }
    private void chorrea(V c, float vx, float vy, float vz, float k) { World.Hit h = suelo(c.x, c.y, c.z); p.fx.sangre(c.x, c.y, c.z, vx, vy, vz, k, h == null ? c.y - 2 : h.y); }
    static void ensucia(Actor a, int h, int n) { a.sucio[h] = (byte) Math.min(4, a.sucio[h] + n); }
    private void salpica(V c, float vx, float vz) { Actor y = p.yo; if (y == null || y.centro(new V()).dist(c) > 1.9f) return; ensucia(y, PECHO, 1 + az.nextInt(2)); ensucia(y, az.nextBoolean() ? ANTE_D : ANTE_I, 2); if (az.nextInt(3) == 0) ensucia(y, CABEZA, 1); if (az.nextInt(2) == 0) ensucia(y, MUSLO_I + 3 * az.nextInt(2), 1); }
    /** Bitten. */
    void mordida(Actor b, V c) { chorrea(c.set(c.x, c.y + .35f, c.z), az.nextFloat() * 2 - 1, 1.6f, az.nextFloat() * 2 - 1, .5f); mancha(Chispas.SALPICA + az.nextInt(4), c, .35f, 0); ensucia(b, az.nextBoolean() ? BRAZO_D : BRAZO_I, 3); ensucia(b, PECHO, 1); }

    // --------------------------------------------------------------------------------- tearing off ----

    private int[] LISTA = new int[9];
    /** One of the limbs it still has. arms, legs, head: which ones are worth it. */
    private int alguno(Actor a, boolean brazos, boolean piernas, boolean cabeza) {
        int n = 0; if (brazos) for (int h : new int[]{BRAZO_I, ANTE_I, BRAZO_D, ANTE_D}) if ((a.fuera >> h & 1) == 0) LISTA[n++] = h; if (piernas) for (int h : new int[]{MUSLO_I, PIERNA_I, MUSLO_D, PIERNA_D}) if ((a.fuera >> h & 1) == 0) LISTA[n++] = h; if (cabeza && (a.fuera >> CABEZA & 1) == 0) LISTA[n++] = CABEZA; return n == 0 ? -1 : LISTA[az.nextInt(n)];
    }
    /** Takes a limb off and throws it. Never from inside the step of the physics. */
    boolean arranca(Actor a, int h, float vx, float vy, float vz, boolean mia) {
        if (!p.gore || !a.zom || a.jugador || h < CABEZA || (a.fuera >> h & 1) != 0) return false; if (a.mu == null) { a.cae(vx * .2f, 1.6f, vz * .2f, az.nextFloat() * 4 - 2, az.nextFloat() * 4 - 2, az.nextFloat() * 4 - 2); if (a.mu == null) return false; }
        int rama = Esq.rama(h); Miembro m = new Miembro(); m.raiz = h; m.bones = rama & ~a.fuera; m.r = a.mu.corta(h); m.b = m.r.b[h]; a.fuera |= rama; arrancados++;
        Piel.Dibujo d = m.dib, o = a.dib; d.piel = o.piel; d.extra = o.extra; d.pattern = o.pattern; System.arraycopy(o.pal, 0, d.pal, 0, d.pal.length); d.solo = m.bones; d.r = .75f; d.agarra[0] = d.agarra[1] = .45f; float[] f = {.45f, .7f, -.5f, -.5f, .2f, 0, 0, 0}; System.arraycopy(f, 0, d.face, 0, 8);
        ensucia(a, PADRE[h], 4); ensucia(a, h < MUSLO_I ? PECHO : PELVIS, 2); if (h == CABEZA) { ensucia(a, PECHO, 4); ensucia(a, BRAZO_I, 1); ensucia(a, BRAZO_D, 1); } a.sucio[h] = (byte) Math.max(a.sucio[h], 3);
        for (int i = 0; i < N; i++) d.dmg[i] = Math.min(.95f, a.golpes[i] * .035f) + Math.max(a.sucio[i], i == h ? 3 : i == h + 1 ? 2 : 1); d.dmg[15] = Math.max(.6f, a.zombi);
        float s = .8f + az.nextFloat() * .5f; for (Body b : m.r.b) if (b != null) { b.user = m; for (wallop.phys.Shape q : b.shapes) { q.cat = Atrezo.C_ESCOMBRO; q.bounce = .16f; } b.vx = b.vx * .4f + vx * s; b.vy = Math.max(b.vy * .4f, 0) + vy * s; b.vz = b.vz * .4f + vz * s; b.wx += az.nextFloat() * 16 - 8; b.wy += az.nextFloat() * 10 - 5; b.wz += az.nextFloat() * 16 - 8; b.wake(); }
        m.b.pos(m.c); sueltos.add(m); V c = new V(m.c); boolean ver = !lejos(c); a.tCorte = p.t;
        if (ver) { chorrea(c, vx * .45f, 1.5f + vy * .3f, vz * .45f, h == CABEZA ? 1.2f : .85f); mancha(Chispas.SALPICA + az.nextInt(4), c, .45f + az.nextFloat() * .35f, 0); cachos(c, 2 + az.nextInt(3), vx * .5f, 2, vz * .5f); salpica(c, vx, vz); if (p.t - tSon > .07f) { tSon = p.t; p.son("desgarro", c, 1, .9f + az.nextFloat() * .25f); p.son("crac", c, .7f, .8f + az.nextFloat() * .3f); } }
        Chorro k = new Chorro(); k.a = a; k.h = h; k.t = h == CABEZA ? 3.4f : 2.4f; chorros.add(k); k = new Chorro(); k.m = m; k.h = h; k.t = .9f; chorros.add(k);
        boolean manco = (a.fuera >> BRAZO_I & 1) != 0 && (a.fuera >> BRAZO_D & 1) != 0 && a.repta(); if (h == CABEZA || manco) { a.vida = 0; a.ko = true; } else { a.vida = Math.max(a.vida, 9); a.aguante = Math.max(a.aguante, 1); }
        if (mia) p.esp.suma(h == CABEZA ? "cabezas" : h >= MUSLO_I ? "piernas" : "brazos", h == CABEZA ? "¡Cabeza fuera!" : h >= MUSLO_I ? "¡Pierna fuera!" : "¡Brazo fuera!", h == CABEZA ? 120 : 50, c); return true;
    }
    /** A blow by hand: punches only draw blood; kicks take things off, more so to those on the floor. */
    void golpe(Actor a, float fx, float fz, float k, boolean mia, boolean tirado) {
        V c = a.centro(new V()); c.y += tirado ? .05f : .28f; if (!lejos(c)) { chorrea(c, fx * 2.6f, 1.3f, fz * 2.6f, .32f * k); if (az.nextInt(2) == 0) mancha(Chispas.SALPICA + az.nextInt(4), new V(c.x + fx * .7f, c.y, c.z + fz * .7f), .22f + az.nextFloat() * .2f, 0); } ensucia(a, tirado ? PECHO : CABEZA + az.nextInt(2) - 1, 1); if (mia && az.nextInt(2) == 0) ensucia(p.yo, k > 1.2f ? PIE_D : az.nextBoolean() ? ANTE_D : ANTE_I, 1);
        if (k > 1.2f) a.tPatada = p.t; if (k <= 1.2f || !mia || az.nextFloat() > (tirado ? .75f : .5f)) return; int h = az.nextFloat() < (tirado ? .55f : .28f) && (a.fuera >> CABEZA & 1) == 0 ? CABEZA : alguno(a, true, tirado, false); if (h > 0) arranca(a, h, fx * 5.5f, 3.2f, fz * 5.5f, true);
    }
    /** Run over, or hit by something heavy, at that height over its feet. q: how hard. */
    void atropello(Actor a, float q, float alto, float vx, float vy, float vz, boolean mia) {
        if (q < 4.6f || az.nextFloat() > (q - 4) / 5) { V c = a.centro(new V()); if (!lejos(c)) chorrea(c, vx * .3f, 1.2f, vz * .3f, .35f); return; } int n = 1 + (q > 9 && az.nextInt(2) == 0 ? 1 : 0) + (q > 13 ? 1 : 0);
        for (int i = 0; i < n; i++) { int h = i > 0 ? alguno(a, true, true, i > 1) : alto > 1.32f ? CABEZA : alguno(a, alto > .80f, alto <= .80f, false); if (h < 0) h = alguno(a, true, true, true); if (h > 0) arranca(a, h, vx * .55f + az.nextFloat() * 3 - 1.5f, 2.5f + vy * .5f + az.nextFloat() * 2, vz * .55f + az.nextFloat() * 3 - 1.5f, mia); }
    }
    /** A limp body hits something with that bone. */
    void impacto(Actor a, int h, float d, float vx, float vy, float vz, boolean mia) {
        if (d < 5.2f || p.t - a.tCorte < .12f || p.t - a.tPatada < 1.3f || az.nextFloat() > (d - 4) / 5.5f) return; if (h == PIE_I || h == PIE_D) h--; if (h < CABEZA) { if (az.nextInt(3) > 0) return; h = alguno(a, true, true, d > 9); } if (h > 0) arranca(a, h, vx * .35f, 1.6f, vz * .35f, mia);
    }
    /** An explosion, f from 0 (far) to 1 (on top of it). */
    void bomba(Actor a, float dx, float dy, float dz, float f, boolean mia) {
        if (f < .22f) return; V c = a.centro(new V()); float s = 5 + 9 * f; int n = 0; if (f > .66f) { for (int h : new int[]{CABEZA, BRAZO_I, BRAZO_D, MUSLO_I, MUSLO_D}) if (az.nextFloat() < .85f && arranca(a, az.nextInt(3) == 0 && h != CABEZA ? h + 1 : h, dx * s + az.nextFloat() * 8 - 4, 4 + az.nextFloat() * 5, dz * s + az.nextFloat() * 8 - 4, false)) n++; }
        else { int k = 1 + (f > .42f ? 1 : 0) + az.nextInt(2); for (int i = 0; i < k; i++) { int h = alguno(a, true, true, i == 0 && az.nextInt(3) == 0); if (h > 0 && arranca(a, h, dx * s + az.nextFloat() * 5 - 2.5f, 3.5f + az.nextFloat() * 4, dz * s + az.nextFloat() * 5 - 2.5f, false)) n++; } }
        if (n > 0 && !lejos(c)) { chorrea(c, dx * 4, 3, dz * 4, 1.6f); cachos(c, 6 + n * 3, dx * 5, 4, dz * 5); for (int i = 0; i < 3; i++) mancha(Chispas.SALPICA + az.nextInt(4), new V(c.x + az.nextFloat() * 3 - 1.5f, c.y, c.z + az.nextFloat() * 3 - 1.5f), .5f + az.nextFloat() * .5f, 0); for (int i = 0; i < 2; i++) ensucia(a, i, 3); }
        if (n > 2) { a.ko = true; a.vida = 0; } if (mia && n > 0) p.esp.suma("trizas", n > 2 ? "¡Hecho pedazos!" : "¡Desmembrado!", n > 2 ? 200 : 90, c);
    }

    // --------------------------------------------------------------------------------------- lumps ----

    private int tope(int a, int b, int c) { return p.r.quality == 0 ? a : p.r.quality == 1 ? b : c; }
    void cachos(V c, int n, float vx, float vy, float vz) {
        for (int i = 0; i < n; i++) {
            Cacho k = new Cacho(); k.t0 = p.t; k.r0 = p.rep.reloj; k.x = c.x + az.nextFloat() * .2f - .1f; k.y = c.y + az.nextFloat() * .2f - .1f; k.z = c.z + az.nextFloat() * .2f - .1f; k.vx = vx * (.4f + az.nextFloat()) + az.nextFloat() * 4 - 2; k.vy = vy * (.5f + az.nextFloat() * .9f) + az.nextFloat() * 1.5f; k.vz = vz * (.4f + az.nextFloat()) + az.nextFloat() * 4 - 2; k.tam = .022f + az.nextFloat() * .042f; k.hueso = az.nextInt(5) == 0; k.w = 6 + az.nextFloat() * 10; k.eje.set(az.nextFloat() - .5f, az.nextFloat() - .5f, az.nextFloat() - .4f).norm();
            World.Hit h = suelo(k.x, k.y, k.z); k.piso = h == null ? k.y - 5 : h.y; for (int r = 0; r < 2; r++) { k.t1 = cuando(k); h = suelo(k.x + k.vx * k.t1, Math.max(k.piso, k.y) + 1.2f, k.z + k.vz * k.t1); if (h != null) k.piso = h.y; } k.t1 = cuando(k); cachos.add(k);
        }
        int max = tope(24, 44, 70); while (cachos.size() > max) cachos.remove(0);
    }
    private static final float G = 12;
    private static float cuando(Cacho k) { float h = k.y - k.piso - k.tam * .5f; return (k.vy + (float) Math.sqrt(Math.max(0, k.vy * k.vy + 2 * G * Math.max(h, 0)))) / G; }
    private void cachos(Lote s, float t, boolean rep) {
        V cam = p.r.cam.pos; for (int i = 0; i < cachos.size(); i++) {
            Cacho k = cachos.get(i); float u = t - (rep ? k.r0 : k.t0); if (u < 0 || u > 24) continue; float v = Math.min(u, k.t1), w = u - k.t1, x = k.x + k.vx * v, y = k.y + k.vy * v - G * .5f * v * v, z = k.z + k.vz * v, b = k.w * v; if (w > 0) { float sv = Math.min(2.2f, (G * k.t1 - k.vy) * .22f), dt = 2 * sv / G, q = Math.min(w, dt * 1.6f), r = q * (1 - q / (dt * 3.2f)); y = k.piso + k.tam * .5f + (w < dt ? sv * w - G * .5f * w * w : 0); x += k.vx * .30f * r; z += k.vz * .30f * r; b += k.w * .4f * r; }
            if (Math.abs(x - cam.x) + Math.abs(z - cam.z) > 40) continue; float e = k.tam * Math.min(1, (24 - u) * 1.5f); R.axis(k.eje.x, k.eje.y, k.eje.z, b); if (k.hueso) s.add(Mallas.CILINDRO, x, y, z, R.x, R.y, R.z, R.w, e * .34f, e * 1.3f, e * .34f, 0, Mat.LISO, .44f, .29f, .18f, 1, 0, i, 0, .4f); else s.add(i % 2 == 0 ? Mallas.PENA : Mallas.PENA2, x, y, z, R.x, R.y, R.z, R.w, e * 1.25f, e * .72f, e, 0, Mat.LISO, i % 3 == 0 ? .17f : .085f, i % 3 == 0 ? .012f : .003f, i % 3 == 0 ? .009f : .0025f, 1, 0, i, 0, .75f);
        }
    }

    // ----------------------------------------------------------------------------------- each step ----

    /** It will not get up again. */
    void cadaver(Actor a) { Cuerpo c = new Cuerpo(); c.a = a; cuerpos.add(c); }
    boolean vacio() { return sueltos.isEmpty() && chorros.isEmpty() && cachos.isEmpty() && cuerpos.isEmpty(); }
    private boolean mirado(V c) { V k = p.r.cam.pos, f = p.r.cam.fwd; float x = c.x - k.x, y = c.y - k.y, z = c.z - k.z; return x * f.x + y * f.y + z * f.z > -1 && x * x + y * y + z * z < 40 * 40; }

    void paso(float dt) {
        if (!p.gore) return; V c = new V(), d = new V();
        if ((tLimpia -= dt) < 0) { tLimpia = 9; for (Actor a : p.actores) if (!a.zom) for (int i = 0; i < N; i++) if (a.sucio[i] > 0) a.sucio[i]--; } if (p.yo != null && p.yo.tAgua > .2f) java.util.Arrays.fill(p.yo.sucio, (byte) 0);
        for (int i = chorros.size() - 1; i >= 0; i--) {
            Chorro k = chorros.get(i); k.t -= dt; float[] m = k.m != null ? k.m.dib.bones : k.a.dib.bones; if (k.t <= 0 || k.m == null && (k.a.fuera >> k.h & 1) == 0) { chorros.remove(i); continue; } if (m[0] == 0 && m[5] == 0) continue; k.ac += dt; k.mancha -= dt; if (k.ac < .045f) continue; k.ac = 0; int b = k.m != null ? k.h : PADRE[k.h];
            junta(m, b, k.h, c); if (lejos(c)) continue; giro(m, b, R); R.rot(DIR[k.h], d); if (k.m != null) d.mul(-1); float f = Math.min(1, k.t * .6f) * (.55f + .45f * (float) Math.sin(k.t * 15)) * (k.h == CABEZA ? 3.4f : 2.5f);
            if (k.mancha <= 0) { World.Hit h = suelo(c.x, c.y, c.z); k.piso = h == null ? c.y - 2 : h.y; k.mancha = .34f; mancha(Chispas.SALPICA + az.nextInt(4), c.set(c.x + d.x * f * .15f, c.y, c.z + d.z * f * .15f), .14f + az.nextFloat() * .18f, 0); junta(m, b, k.h, c); } V v = k.m != null ? d.mul(f).add(k.m.b.vx * .4f, k.m.b.vy * .3f, k.m.b.vz * .4f) : d.mul(f).add(k.a.vel.x * .6f, 0, k.a.vel.z * .6f); p.fx.sangre(c.x, c.y, c.z, v.x, v.y, v.z, .09f, k.piso);
        }
        for (int i = sueltos.size() - 1; i >= 0; i--) {
            Miembro m = sueltos.get(i); m.t += dt; Body b = m.b; b.pos(m.c); boolean toca = p.w.steps - b.touchStep < 2; if (toca && !m.toca && !lejos(m.c)) { float v = Math.min(1, -m.cae * .12f); if (v > .12f) { p.son("chof", m.c, .35f + v * .6f, .9f + az.nextFloat() * .3f); mancha(Chispas.SALPICA + az.nextInt(4), m.c, .20f + v * .3f, 0); } } if (toca) m.toca = true; else if (b.vy < -2.5f) m.toca = false; m.cae = b.vy;
            if (!m.charco && m.t > 1.6f && toca && Math.abs(b.vx) + Math.abs(b.vz) < .4f) { m.charco = true; if (!lejos(m.c)) mancha(Chispas.CHARCO, m.c, .24f + GROSOR[m.raiz] * 2.4f, .16f); }
            if (m.t > 42 && m.encoge >= 1 || m.c.y < -20) m.encoge = Math.min(m.encoge, .999f); if (m.encoge < 1) { m.encoge -= dt * 1.6f; if (m.encoge <= .12f) { fuera(m); sueltos.remove(i); } }
        }
        int max = tope(9, 16, 26), vivos = 0; for (Miembro m : sueltos) if (m.encoge >= 1) vivos++; for (int i = 0; i < sueltos.size() && vivos > max; i++) { Miembro m = sueltos.get(i); if (m.encoge >= 1) { m.encoge = mirado(m.c) ? .999f : .1f; vivos--; } }
        for (int i = cachos.size() - 1; i >= 0; i--) { Cacho k = cachos.get(i); float u = p.t - k.t0; if (u > 24) { cachos.remove(i); continue; } if (!k.cayo && u >= k.t1) { k.cayo = true; if (k.tam > .036f && !k.hueso) { c.set(k.x + k.vx * k.t1, k.piso, k.z + k.vz * k.t1); if (!lejos(c)) mancha(Chispas.SALPICA + az.nextInt(4), c, .07f + k.tam * 2.4f, 0); } } }
        int muertos = tope(5, 8, 12); for (int i = 0; i < cuerpos.size(); i++) {
            Cuerpo q = cuerpos.get(i); Actor a = q.a; q.t += dt; if (!p.actores.contains(a)) { cuerpos.remove(i--); continue; } boolean lleva = p.yo != null && p.yo.llevaA == a; if (!q.charco && q.t > .8f && a.mu != null && a.vel.len2() < .5f) { q.charco = true; a.centro(c); if (!lejos(c)) mancha(Chispas.CHARCO, c, .85f + az.nextFloat() * .35f, .22f); }
            if (!lleva && a.mengua >= 1 && (q.t > 34 || cuerpos.size() - i > muertos || a.pos.y < -15)) a.mengua = mirado(a.pos) ? .999f : .1f; if (a.mengua < 1) { a.mengua -= dt * 1.4f; if (a.mengua <= .12f) { p.actores.remove(a); a.quita(); cuerpos.remove(i--); } }
        }
        for (Actor a : p.actores) if (a.zom && a.estado == Actor.PIE && a.repta() && a.vel.len2() > .05f) { a.rastro += (float) Math.sqrt(a.vel.x * a.vel.x + a.vel.z * a.vel.z) * dt; if (a.rastro > .5f) { a.rastro = 0; c.set(a.pos.x + (float) Math.sin(a.yaw) * .35f, a.pos.y + .2f, a.pos.z + (float) Math.cos(a.yaw) * .35f); if (!lejos(c)) mancha(Chispas.SALPICA + az.nextInt(4), c, .20f + az.nextFloat() * .12f, 0); } }
    }
    /** Everything clean, as if nothing had happened. */
    void limpia() { for (Miembro m : sueltos) fuera(m); for (Cuerpo c : cuerpos) if (p.actores.remove(c.a)) c.a.quita(); for (Actor a : p.actores) java.util.Arrays.fill(a.sucio, (byte) 0); sueltos.clear(); cuerpos.clear(); chorros.clear(); cachos.clear(); p.fx.clear(); }
    private void fuera(Miembro m) { m.r.quita(p.w); if (m.pista != null) m.pista.muere = p.rep.reloj; }

    void dibuja(float k) {
        for (int i = 0; i < sueltos.size(); i++) {
            Miembro m = sueltos.get(i); Piel.Dibujo d = m.dib; if (!m.hecho || m.encoge < 1) { m.r.read(pose, k); pose.skin(d.bones); aisla(d.bones, m.raiz, m.bones); m.b.posAt(k, m.c); d.x = m.c.x; d.y = m.c.y; d.z = m.c.z; if (m.encoge < 1) encoge(d.bones, m.encoge, m.c.x, m.c.y - .05f, m.c.z); } m.hecho = m.r.asleep();
            p.r.chars.add(d); if (m.encoge >= 1) munones(d, p.r.dyn, p.r.cam.pos);
        }
        cachos(p.r.dyn, p.t, false);
    }
    /** The lumps as they were at a moment of the replay. */
    void repite(float t) { cachos(p.r.dyn, t, true); }
}
