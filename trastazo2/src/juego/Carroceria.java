package juego;

import java.util.ArrayList;
import wallop.gfx.Chapa;
import wallop.gfx.Chispas;
import wallop.gfx.Mallas;
import wallop.gfx.Mat;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.Body;
import wallop.phys.Hull;
import wallop.phys.Shape;

/** What happens to the metal of a car (or of a fridge): dents where it is hit, windows that burst, parts that work loose and come off, wheels that roll away. */
final class Carroceria {
    private static final Geo[] ENTERAS = new Geo[11];
    /** A panel without a scratch: all the cars share them. */
    static Geo entera(int id) { if (ENTERAS[id] == null) ENTERAS[id] = Geo.chapa('C', id, Mat.PINTADO, null, new float[0]); return ENTERAS[id]; }
    /** The wheels are known only when the car is finished. */
    static void cierra(Cosa c) { c.chapa.rueda = new float[c.coche.n]; java.util.Arrays.fill(c.chapa.rueda, 1); }
    /** Something that can come off. Hangs from its hinge first, when it has one. */
    static final class Parte { final String id, nombre, adios; final float aguante, kg; final V gozne, eje; final float abre; float vida = 1; boolean suelta, fuera;
        Parte(String id, String nombre, String adios, float aguante, float kg, V gozne, V eje, float abre) { this.id = id; this.nombre = nombre; this.adios = adios; this.aguante = aguante; this.kg = kg; this.gozne = gozne; this.eje = eje; this.abre = abre; } }

    final Cosa c; final ArrayList<Parte> partes = new ArrayList<>(); private float[] d = {}; float total, humo, quema = -1; private float tUlt = -9, tPlano = -9; private float[] rueda;
    /** The body of a car gets shorter with a crash: ends of its two boxes. Null for things that only get dented. */
    float[] largo;
    /** Small things get small dents: 1 is a car. */
    float talla = 1;
    static Carroceria de(Cosa c, float talla) { Carroceria k = c.chapa = new Carroceria(c); k.talla = talla; return k; }
    Carroceria(Cosa c) { this.c = c; rueda = new float[c.coche == null ? 0 : c.coche.n]; java.util.Arrays.fill(rueda, 1); }
    int parte(Parte p) { partes.add(p); return partes.size(); }
    private Parte de(Trozo t) { return t.parte == 0 ? null : partes.get(t.parte - 1); }

    /**
     * A blow at a point of the world. n: towards the inside. sp: how fast; k: how much of it the metal takes (0 to 1). plano: against something flat.
     * Returns how deep the dent is.
     */
    float golpe(Plato p, float x, float y, float z, V n, float sp, float k, boolean plano, boolean mia) {
        if (c.muerta || p.t - tUlt < .05f) return 0; if (talla < 1) plano = false; float h = V.clamp((sp - 3) * .021f * k, 0, plano ? .40f : .24f) * talla; if (h < .012f * talla) return 0; tUlt = p.t; Body b = c.b; V l = b.toLocal(x, y, z, new V()), u = new Q().conj(b.rot(new Q())).rot(n.x, n.y, n.z, new V()); float r = plano ? 1.45f : .26f * talla + h * 1.9f; if (plano) { if (p.t - tPlano < .35f) h *= .35f; tPlano = p.t; }
        p.rep.cambia(c); if (d.length >= 8 * 30) d = java.util.Arrays.copyOfRange(d, 8, d.length); int o = d.length; d = java.util.Arrays.copyOf(d, o + 8); float[] q = {plano ? Chapa.PLANO : Chapa.BOLA, l.x, l.y, l.z, u.x * h, u.y * h, u.z * h, r}; System.arraycopy(q, 0, d, o, 8); total += h * (plano ? 2 : 1);
        for (int i = c.t.size() - 1; i >= 0; i--) {
            Trozo t = c.t.get(i); Parte pa = de(t); if (pa != null && pa.suelta) continue; float[] e = t.panel >= 0 ? caja(t.panel) : t.caja(); float dx = Math.max(0, Math.max(e[0] - l.x, l.x - e[3])), dy = Math.max(0, Math.max(e[1] - l.y, l.y - e[4])), dz = Math.max(0, Math.max(e[2] - l.z, l.z - e[5])), dd = (float) Math.sqrt(dx * dx + dy * dy + dz * dz); if (dd > r) continue;
            if (t.glass || t.glow > 0 && t.panel < 0) { if (dd < Math.min(r, plano ? .75f + h : .20f + h * 1.6f) && h > .03f) { revienta(p, t); c.t.remove(i); } continue; }
            abolla(t);
        }
        for (int i = 0; i < partes.size(); i++) { Parte a = partes.get(i); if (a.fuera) continue; V m = centro(i + 1); if (m == null) continue; float dist = m.dist(l); float w = Math.max(0, 1 - dist / (plano ? 1.7f : 1.15f)); a.vida -= h * 6.5f * w / a.aguante; if (a.vida <= 0) quita(p, i, n, sp, mia); else if (a.vida < .55f && !a.suelta && a.gozne != null) cuelga(i, a.abre * (.5f + .5f * p.az.nextFloat())); }
        if (c.coche != null) for (int i = 0; i < rueda.length; i++) { if (c.coche.falta[i]) continue; V w = c.coche.at[i]; float dist = (float) Math.sqrt((w.x - l.x) * (w.x - l.x) + (w.y - .25f - l.y) * (w.y - .25f - l.y) + (w.z - l.z) * (w.z - l.z)); rueda[i] -= h * 4.2f * Math.max(0, 1 - dist / 1.0f); if (rueda[i] <= 0) rueda(p, i, mia); }
        if (plano && largo != null) encoge(p, u, h); if (total > .75f && humo <= 0) humo = .01f;
        p.son("choque", new V(x, y, z), V.clamp(.35f + h * 3, .3f, 1f) * (.45f + .55f * talla), 1.12f - h * .8f + (1 - talla) * .35f + p.az.nextFloat() * .12f); if (h > .05f) p.fx.chispas(x, y, z, -n.x, -n.y + .5f, -n.z, (int) (4 + h * 50), 6); if (h > .10f && mia && talla == 1) p.esp.suma("chapa", h > .25f ? "¡Siniestro total!" : "¡Chapa y pintura!", (int) (40 + h * 260), new V(x, y, z)); return h;
    }
    /** A bomb at (x, y, z): the whole side that faces it. */
    void bomba(Plato p, float x, float y, float z, float f) {
        Body b = c.b; V l = b.toLocal(x, y, z, new V()); boolean mia = c.culpa > 0; int n = talla < 1 ? 1 : 3; float[] m = largo != null ? new float[]{.8f, .28f, 1.7f} : new float[]{.35f, .4f, .35f}; if (c.coche != null && largo == null) m = new float[]{.8f, .2f, 1.4f}; if (talla < 1) l.set(V.clamp(l.x, -m[0], m[0]), 0, V.clamp(l.z, -m[2], m[2]));
        for (int i = 0; i < n && !c.muerta; i++) { V q = new V(V.clamp(l.x, -m[0], m[0]), V.clamp(l.y, -.1f, m[1]), V.clamp(l.z + (i - 1) * 1.1f * (n > 1 ? 1 : 0), -m[2], m[2])), w = b.toWorld(q.x, q.y, q.z, new V()), d = new V(w.x - x, w.y - y, w.z - z); if (d.len2() < .01f) d.set(0, 1, 0); d.norm(); tUlt = -9; golpe(p, w.x, w.y, w.z, d, 5 + 15 * f * (i == 1 || n == 1 ? 1.25f : .8f), 1, false, mia); } total += f * f * 1.15f;
    }
    /** Remakes the shape of a piece with all the blows so far. */
    private void abolla(Trozo t) {
        if (t.panel >= 0) { t.geo = Geo.chapa('C', t.panel, t.mat, null, d); return; } boolean cil = t.m == Mallas.CILINDRO; if (t.geo == null && !cil && t.m != Mallas.CAJA) return;
        if (t.geo == null) { t.base = new float[]{t.x, t.y, t.z, t.q.x, t.q.y, t.q.z, t.q.w, t.sx, t.sy, t.sz, t.bev}; float m = Math.max(t.sx, Math.max(t.sy, t.sz)); float[] e = t.caja(); t.sx = Math.max(Math.abs(e[0]), Math.abs(e[3])); t.sy = Math.max(Math.abs(e[1]), Math.abs(e[4])); t.sz = Math.max(Math.abs(e[2]), Math.abs(e[5])); t.x = t.y = t.z = 0; t.q.id(); t.bev = 0; t.lado = cil; }
        t.geo = Geo.chapa(t.lado ? 'Y' : 'X', 0, t.mat, t.base, d);
    }
    private static final float[][] CAJAS = new float[11][];
    /** Box around a panel of the car. */
    static float[] caja(int id) { if (CAJAS[id] == null) { float[] q = Chapa.caja(id); CAJAS[id] = q; } return CAJAS[id]; }
    private V centro(int parte) { float[] b = null; for (Trozo t : c.t) { if (t.parte != parte) continue; float[] e = t.panel >= 0 ? caja(t.panel).clone() : t.base != null ? new float[]{t.base[0], t.base[1], t.base[2], t.base[0], t.base[1], t.base[2]} : t.caja(); if (b == null) b = e; else for (int k = 0; k < 3; k++) { b[k] = Math.min(b[k], e[k]); b[k + 3] = Math.max(b[k + 3], e[k + 3]); } } return b == null ? null : new V((b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2); }

    /** It hangs open from its hinge. */
    private void cuelga(int i, float a) { Parte p = partes.get(i); if (p.suelta) return; p.suelta = true; Q g = new Q().axis(p.eje.x, p.eje.y, p.eje.z, a); V v = new V(); for (Trozo t : c.t) if (t.parte == i + 1) { g.rot(t.x - p.gozne.x, t.y - p.gozne.y, t.z - p.gozne.z, v); t.x = v.x + p.gozne.x; t.y = v.y + p.gozne.y; t.z = v.z + p.gozne.z; t.q.mul(g, new Q(t.q)); } }
    /** A door left open by whoever jumped out. */
    void abre(Plato p, String id) { for (int i = 0; i < partes.size(); i++) { Parte a = partes.get(i); if (a.id.equals(id) && !a.suelta && !a.fuera) { p.rep.cambia(c); cuelga(i, a.abre); a.vida = Math.min(a.vida, .5f); } } }
    /** It comes off and flies. */
    private void quita(Plato p, int i, V n, float sp, boolean mia) {
        Parte a = partes.get(i); a.fuera = true; ArrayList<Trozo> l = new ArrayList<>(); for (Trozo t : c.t) if (t.parte == i + 1) l.add(t); if (l.isEmpty()) return; c.t.removeAll(l); float[] b = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f}; V v = new V(); for (Trozo t : l) { float[] e = t.panel >= 0 ? caja(t.panel) : t.base != null ? pequena(t.base) : null; if (e != null) { for (int k = 0; k < 8; k++) { t.q.rot(e[(k & 1) * 3], e[1 + (k >> 1 & 1) * 3], e[2 + (k >> 2) * 3], v).add(t.x, t.y, t.z); b[0] = Math.min(b[0], v.x); b[1] = Math.min(b[1], v.y); b[2] = Math.min(b[2], v.z); b[3] = Math.max(b[3], v.x); b[4] = Math.max(b[4], v.y); b[5] = Math.max(b[5], v.z); } } else { e = t.caja(); for (int k = 0; k < 3; k++) { b[k] = Math.min(b[k], e[k]); b[k + 3] = Math.max(b[k + 3], e[k + 3]); } } }
        V m = new V((b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2); Body o = new Body().add(Shape.box(Math.max(.03f, (b[3] - b[0]) / 2), Math.max(.03f, (b[4] - b[1]) / 2), Math.max(.03f, (b[5] - b[2]) / 2)).bits(Atrezo.C_COSA, -1).mat(.4f, .2f, 300).surf(Cosa.METAL)); V w = c.b.toWorld(m.x, m.y, m.z, new V()); V f = c.b.dir(m.x, m.y + .25f, m.z, new V()).norm(); w.mad(f, .10f); o.at(w).turn(c.b.rot(new Q())); o.build(a.kg);
        Cosa q = new Cosa(a.id, o); q.sup = Cosa.METAL; q.nombre = a.nombre; q.puntos = 0; q.vida = 50; q.culpa = c.culpa; for (Trozo t : l) { t.x -= m.x; t.y -= m.y; t.z -= m.z; t.parte = 0; q.add(t); } V vv = c.b.velAt(w.x, w.y, w.z, new V()); float s = 1.5f + sp * .16f; o.vx = vv.x + f.x * s - n.x * sp * .10f; o.vy = vv.y + f.y * s + 1.6f + sp * .08f; o.vz = vv.z + f.z * s - n.z * sp * .10f; o.wx = p.az.nextFloat() * 10 - 5; o.wy = p.az.nextFloat() * 8 - 4; o.wz = p.az.nextFloat() * 10 - 5; p.w.add(o); p.cosas.add(q);
        p.son("metal", w, .9f, .7f + p.az.nextFloat() * .3f); if (mia) p.esp.suma("piezas", a.adios, 90, w);
    }
    private static float[] pequena(float[] b) { Trozo t = new Trozo(Mallas.CAJA, b[0], b[1], b[2], b[7], b[8], b[9], 0); t.q.set(b[3], b[4], b[5], b[6]); return t.caja(); }
    /** A wheel goes its own way. */
    void rueda(Plato p, int i, boolean mia) {
        if (c.coche.falta[i]) return; c.coche.falta[i] = true; float r = c.coche.radius; V at = c.coche.at[i]; Body o = new Body().add(Shape.hull(Hull.prism(14, r, r, r * .42f)).turn(new Q().axis(0, 0, 1, 1.5708f)).bits(Atrezo.C_COSA, -1).mat(.9f, .35f, 300).surf(Cosa.PLASTICO)); float s = Math.signum(at.x); V w = c.b.toWorld(at.x + s * .22f, at.y - c.susp[i], at.z, new V()); o.at(w).turn(c.b.rot(new Q())); o.build(16); o.angDamp = .05f;
        Cosa q = new Cosa("rueda", o); q.sup = Cosa.PLASTICO; q.nombre = "Rueda"; q.puntos = 0; q.vida = 60; q.culpa = c.culpa; Trozo a = new Trozo(Mallas.RUEDA, 0, 0, 0, r, r * .42f, r, Mat.CUERO).col(c.rueda[0], c.rueda[1], c.rueda[2]).sem(i), e = new Trozo(Mallas.CILINDRO, 0, 0, 0, r * .56f, r * .36f, r * .56f, Mat.METAL).col(c.llanta[0], c.llanta[1], c.llanta[2]); a.q.axis(0, 0, 1, 1.5708f); e.q.axis(0, 0, 1, 1.5708f); q.add(a, e);
        V v = c.b.velAt(w.x, w.y, w.z, new V()), f = c.b.dir(s, .35f, 0, new V()), ex = c.b.dir(1, 0, 0, new V()); float g = -c.coche.spin[i]; o.vx = v.x * 1.05f + f.x * 2.2f; o.vy = v.y + 2.2f; o.vz = v.z * 1.05f + f.z * 2.2f; o.wx = ex.x * g; o.wy = ex.y * g; o.wz = ex.z * g; p.w.add(o); p.cosas.add(q); p.son("metal", w, .8f, 1.1f); if (mia) p.esp.suma("piezas", "¡Adiós, rueda!", 110, w);
    }
    private void revienta(Plato p, Trozo t) { V w = c.b.toWorld(t.x, t.y, t.z, new V()); int n = t.glass ? 18 : 6; p.fx.trozos(Chispas.CRISTAL, w.x, w.y, w.z, n, 2.8f, .035f, t.glass ? .8f : t.r, t.glass ? .95f : t.g, t.glass ? 1f : t.b, w.y - 1.1f); p.son(t.glass ? "cristal" : "tintin", w, t.glass ? .7f : .4f, 1.15f); }

    /** After a head-on crash the box that collides ends where the metal does. */
    private void encoge(Plato p, V u, float h) {
        float ax = Math.abs(u.x), ay = Math.abs(u.y), az = Math.abs(u.z); if (Math.max(ax, Math.max(ay, az)) < .8f) return; float k = h * .72f; if (az > .8f) { if (u.z > 0) largo[0] = Math.min(largo[0] + k, -1.52f); else largo[1] = Math.max(largo[1] - k, 1.52f); } else if (ax > .8f) { if (u.x > 0) largo[2] = Math.min(largo[2] + k, -.66f); else largo[3] = Math.max(largo[3] - k, .66f); } else if (u.y < 0) largo[4] = Math.max(largo[4] - k, .48f); else return;
        Body b = c.b; Shape s = b.shapes.get(0), t = b.shapes.get(1); Shape a = Shape.box((largo[3] - largo[2]) / 2, .30f, (largo[1] - largo[0]) / 2).at((largo[2] + largo[3]) / 2, -.05f, (largo[0] + largo[1]) / 2).mat(s.friction, s.bounce, s.density).bits(s.cat, s.mask).surf(s.surface), e = Shape.box(Math.min(.74f, (largo[3] - largo[2]) / 2 - .1f), (largo[4] - .23f) / 2, 1.0f).at((largo[2] + largo[3]) / 2, (largo[4] + .23f) / 2, .25f).mat(t.friction, t.bounce, t.density).bits(t.cat, t.mask).surf(t.surface); a.body = b; e.body = b; b.shapes.set(0, a); b.shapes.set(1, e); p.w.remove(b); p.w.add(b); b.wake();
    }

    /** Smoke from the engine, and fire if it has really had enough. */
    void paso(Plato p, float dt) {
        if (c.coche == null || c.coche.power <= 0) return; if (humo > 0 && (humo -= dt) <= 0) { humo = quema > 0 ? .05f : Math.max(.07f, .26f - total * .06f); V w = c.b.toWorld(0, .30f, -1.25f, new V()); if (w.y > p.w.water) { if (quema > 0) { p.fx.fuego(w.x, w.y, w.z, .9f); if (p.az.nextInt(5) == 0) p.fuego.foco(w.x, w.y, w.z, 1.5f, .3f, c.culpa > 0); } else { float g = V.clamp(.5f - total * .14f, .05f, .5f); p.fx.polvo(w.x, w.y, w.z, .34f + Math.min(.5f, total * .15f), g, g, g * 1.03f); } } }
        if (quema < 0 && total > 3.0f) { quema = 3.6f; p.son("fuego", c.b.pos(new V()), .8f, 1); } if (quema > 0 && (quema -= dt) <= 0) { quema = -2; total = -99; humo = 0; explota(p); }
    }
    /** The petrol goes up: what is left is a black shell without doors. */
    private void explota(Plato p) {
        boolean mia = c.culpa > 0; if (c.dentro != null) { c.culpa = 8; p.salta(c.dentro); mia = true; } p.rep.cambia(c); V w = c.b.toWorld(0, .2f, -.9f, new V()), n = new V(0, 1, 0); for (int i = 0; i < partes.size(); i++) if (!partes.get(i).fuera) quita(p, i, n, 14, false); for (int i = 0; i < rueda.length; i++) if (p.az.nextInt(3) > 0) rueda(p, i, false); for (int i = c.t.size() - 1; i >= 0; i--) { Trozo t = c.t.get(i); if (t.glass || t.glow > 0) { c.t.remove(i); continue; } t.r = t.r * .10f + .012f; t.g = t.g * .10f + .011f; t.b = t.b * .10f + .010f; t.gloss = 0; if (t.mat == Mat.PINTADO) t.mat = Mat.LISO; }
        if (c.coche != null) c.coche.power = 0; c.b.vy += 5.5f; c.b.wx += p.az.nextFloat() * 3 - 1.5f; c.b.wz += p.az.nextFloat() * 4 - 2; p.explota(w.x, w.y, w.z, 1.15f, mia); if (mia) p.esp.suma("reventado", "¡Coche reventado!", 300, w);
    }
}
