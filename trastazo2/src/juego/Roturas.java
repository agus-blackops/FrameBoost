package juego;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import wallop.anim.Esq;
import wallop.gfx.Chispas;
import wallop.gfx.Mallas;
import wallop.gfx.Mat;
import wallop.gfx.Mesh;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.Body;
import wallop.phys.Panel;
import wallop.phys.Shape;

/** Breaking things where they are hit: walls that keep the hole, props that come apart into their own pieces, and what falls when nothing holds it up. */
final class Roturas {
    private final Plato p; Roturas(Plato p) { this.p = p; }
    private final ArrayList<Cosa> paneles = new ArrayList<>(), adornos = new ArrayList<>(); private boolean mira;

    // --------------------------------------------------------------------------------- walls ----

    /** How fast somebody has to hit it to go through. */
    private static float umbral(int mat) { return mat == Mat.TELA ? 7f : mat == Mat.TABLA || mat == Mat.MADERA || mat == Mat.PAJA ? 8.5f : mat == Mat.LADRILLO || mat == Mat.CARTON ? 10.5f : 12f; }
    /** From here on it is not a sheet but a rampart: big stones, and each stretch stands on its own foot. */
    private static final float GRUESO = .4f;
    /** A sheet that can be broken, standing at pos with its own axes turned by q. */
    Cosa panel(Panel a, V pos, Q q, int sup, String nombre, boolean suelo) {
        Body b = new Body(Body.STATIC); for (int k = 0; k < a.piezas.length; k += 4) b.add(forma(a.piezas[k], a.piezas[k + 1], a.piezas[k + 2], a.piezas[k + 3], a.hz, sup, Atrezo.C_FIJO)); b.at(pos).turn(q); b.fragile = umbral(a.mat) + (suelo && a.mat != Mat.TELA ? 4.5f : 0) + (a.hz > GRUESO ? 8 : 0); b.fragileMin = a.hz > GRUESO ? 90 : 25; b.recio = a.hz > GRUESO ? Atrezo.C_MUNECO | Atrezo.C_GENTE | Atrezo.C_ESCOMBRO : 0; b.build();
        Cosa c = new Cosa("pared", b); c.panel = a; a.user = c; c.sup = sup; c.fijo = true; c.agarrable = false; c.aguante = b.fragile; c.puntos = 0; c.nombre = nombre; a.firme = new boolean[a.cel.length]; p.w.add(b); p.cosas.add(c); paneles.add(c); return c;
    }
    private static Shape forma(float x, float y, float hx, float hy, float hz, int sup, int cat) { Shape s = Shape.box(hx, hy, hz).at(x, y, 0).surf(sup).bits(cat, -1); s.friction = .8f; s.bounce = .02f; return s; }

    /** A loose wall that stands on whatever is under it. */
    void pie(Cosa c) { Panel a = c.panel; for (int k = 0; k < a.nx; k++) a.firme[k] = true; }
    void olvida(Cosa c) { if (paneles.remove(c)) mira = true; }
    /** The set is finished: finds out what holds each wall, and which ornaments hang from them. */
    void lista(ArrayList<Trozo> pend) {
        for (Cosa c : paneles) {
            Panel a = c.panel; float[] m = c.b.caja(); V v = new V(); int np = sostenes.size();
            for (Body s : p.w.fijos()) {
                boolean poste = s.user instanceof Cosa && ((Cosa) s.user).id.equals("poste"); if (s == c.b || s.user != Plato.SUP && !poste && !(s.user instanceof Cosa && ((Cosa) s.user).panel != null)) continue; float[] o = s.caja(); if (o[0] > m[3] + .1f || o[3] < m[0] - .1f || o[1] > m[4] + .1f || o[4] < m[1] - .1f || o[2] > m[5] + .1f || o[5] < m[2] - .1f) continue;
                if (s.user == Plato.SUP) { for (Shape f : s.shapes) for (int k = 0; k < a.cel.length; k++) { if (a.cel[k] == 0 || a.firme[k]) continue; c.b.toWorld(a.cx(k), a.cy(k), 0, v); float e = .10f + a.hz * .5f; if (v.x > f.minX - e && v.x < f.maxX + e && v.y > f.minY - e && v.y < f.maxY + e && v.z > f.minZ - e && v.z < f.maxZ + e) a.firme[k] = true; } continue; }
                if (poste) { ArrayList<Integer> l = new ArrayList<>(); for (Shape f : s.shapes) for (int k = 0; k < a.cel.length; k++) { if (a.cel[k] == 0) continue; c.b.toWorld(a.cx(k), a.cy(k), 0, v); float e = .10f + a.hz * .5f; if (v.x > f.minX - e && v.x < f.maxX + e && v.y > f.minY - e && v.y < f.maxY + e && v.z > f.minZ - e && v.z < f.maxZ + e && !l.contains(k)) l.add(k); } if (!l.isEmpty()) sostenes.add(new Sosten(c, (Cosa) s.user, l)); continue; }
                Cosa d = (Cosa) s.user; Panel z = d.panel; if (paneles.indexOf(d) < paneles.indexOf(c) || c.nombre.equals("Pretil") && d.nombre.equals("Pretil")) continue; V l = new V(); float e = z.hz + Math.max(.06f, a.hz) + .06f, m2 = .11f + (a.hz > .21f ? a.hz : 0); int ia = -1, iz = -1;
                for (int k = 0; k < a.cel.length; k++) { if (a.cel[k] == 0) continue; c.b.toWorld(a.cx(k), a.cy(k), 0, v); d.b.toLocal(v.x, v.y, v.z, l); if (Math.abs(l.z) > e || Math.abs(l.x) > z.hx + m2 || Math.abs(l.y) > z.hy + m2) continue; int q = z.en(V.clamp(l.x, -z.hx, z.hx), V.clamp(l.y, -z.hy, z.hy)); if (q < 0 || z.cel[q] == 0) continue; if (ia < 0) { ia = a.vecinos.size(); a.vecinos.add(z); iz = z.vecinos.size(); z.vecinos.add(a); } a.lazos.add(new int[]{k, ia, q}); z.lazos.add(new int[]{q, iz, k}); }
            }
            for (int i = sostenes.size() - 1; i >= np; i--) { Sosten o = sostenes.get(i); for (int k = o.cel.size() - 1; k >= 0; k--) if (a.firme[o.cel.get(k)]) o.cel.remove(k); } for (int i = np; i < sostenes.size(); i++) for (int k : sostenes.get(i).cel) a.firme[k] = true; if (a.hz > GRUESO) a.pie = pie(a);
        }
        cuelga(pend);
    }
    private static float pie(Panel a) { float s = 0; for (int k = 0; k < a.cel.length; k++) if (a.cel[k] != 0 && a.firme[k]) s += (float) Math.sqrt(a.area(k)); return s; }
    /** What a post holds of a wall, a roof or an awning. */
    private static final class Sosten { final Cosa que, poste; final ArrayList<Integer> cel; Sosten(Cosa q, Cosa p, ArrayList<Integer> c) { que = q; poste = p; cel = c; } }
    private final ArrayList<Sosten> sostenes = new ArrayList<>();
    /** That post is not there any more. A roof that has lost more than half of its posts comes down, whatever it leans on. */
    private void falla(Cosa poste) {
        for (int i = sostenes.size() - 1; i >= 0; i--) { Sosten s = sostenes.get(i); if (s.poste != poste) continue; mira = true; Panel a = s.que.panel; int hay = 0, n = 0; for (Sosten o : sostenes) if (o.que == s.que) { n++; if (!o.poste.muerta) hay++; } if (hay * 2 < n) a.suelto = true; for (int k : s.cel) { boolean otro = false; for (Sosten o : sostenes) if (o.que == s.que && !o.poste.muerta && o.cel.contains(k)) otro = true; if (!otro) a.firme[k] = false; } }
    }
    /** The shape of a piece, to be touched. */
    static Shape solido(Trozo t, int sup, int cat) { Shape s = t.m == Mallas.CILINDRO || t.m == Mallas.TRONCO ? Shape.hull(wallop.phys.Hull.prism(10, Math.max(t.sx, .05f), Math.max(t.sx * (t.m == Mallas.TRONCO ? .72f : 1), .05f), t.sy)) : Shape.box(t.sx, t.sy, t.sz); s.at(t.x, t.y, t.z).turn(t.q).surf(sup).bits(cat, -1); s.friction = .8f; s.bounce = .02f; return s; }

    /** A post or a mast breaks where it is hit: the foot stays, and the rest falls with all it carries. */
    void parte(Cosa c, float x, float y, float z, float fuerza) {
        boolean mia = c.culpa > 0; p.esp.roto(c, mia); Body b = c.b; Trozo pal = c.t.get(0); float r = pal.sx, h = pal.sy, e = Math.min(.22f + r, h * .5f); V l = b.toLocal(x, y, z, new V()), v = new V(), eje, u = b.dir(0, 1, 0, new V()); Q q = b.rot(new Q()); float yc = V.clamp(l.y + rnd(.08f), -h + e, h - e);
        eje = b.toWorld(0, yc, 0, new V()); V d = new V(eje.x - x, 0, eje.z - z); float dl = d.len(); if (dl < .03f) { float a = p.az.nextFloat() * 6.28f; d.set((float) Math.sin(a), 0, (float) Math.cos(a)); } else d.mul(1 / dl); p.w.wakeTouching(b); p.quita(c); falla(c); ArrayList<Trozo> arriba = new ArrayList<>(), abajo = new ArrayList<>(); for (Trozo t : c.t) if (t != pal) (t.y > yc ? arriba : abajo).add(t);
        // the foot
        float hb = (yc + h) * .5f; if (hb > .07f) {
            float mb = yc - hb; Body o = new Body(Body.STATIC); Cosa n = new Cosa("poste", o); Trozo t = pal.copy(); t.y = 0; t.sy = hb; o.add(solido(t, c.sup, Atrezo.C_FIJO)); n.add(t); punta(n, pal, hb, 1); for (Trozo k : abajo) { Trozo w = k.copy(); w.y -= mb; if (!w.adorno) o.add(solido(w, c.sup, Atrezo.C_FIJO)); n.add(w); }
            b.toWorld(0, mb, 0, v); o.at(v).turn(q); n.sup = c.sup; n.fijo = true; n.agarrable = false; n.nombre = c.nombre; n.puntos = 10; n.calor = c.calor; n.aguante = hb > .35f ? c.aguante : 0; o.fragile = n.aguante; o.fragileMin = 25; o.build(); p.w.add(o); p.cosas.add(n);
        }
        // the rest
        float ha = (h - yc) * .5f; if (r < .15f) ha *= .93f; if (ha > .07f) {
            Trozo t = pal.copy(); t.y = 0; t.sy = ha; float ma = yc + ha + .02f, vol = 0; V m = new V(); ArrayList<Trozo> ts = new ArrayList<>(); ts.add(t); for (Trozo k : arriba) { Trozo w = k.copy(); w.y -= ma; ts.add(w); }
            for (Trozo k : ts) if (!k.adorno) { float s = k.sx * k.sy * k.sz * (k.m == Mallas.CAJA ? 8 : 6.28f); m.mad(new V(k.x, k.y, k.z), s); vol += s; } m.mul(1 / vol); Body o = new Body(); Cosa n = new Cosa("resto", o); n.add(t); punta(n, pal, ha, -1); for (int i = 1; i < ts.size(); i++) n.add(ts.get(i)); for (Trozo k : n.t) { k.x -= m.x; k.y -= m.y; k.z -= m.z; } for (Trozo k : ts) if (!k.adorno) o.add(solido(k, c.sup, Atrezo.C_COSA)); for (Shape s : o.shapes) { s.friction = .6f; s.density = 300; }
            b.toWorld(m.x, ma + m.y, m.z, v); o.at(v).turn(q); o.build(V.clamp(vol * 450, 2.5f, 1400)); n.sup = c.sup; n.aguante = c.aguante * 1.2f; n.puntos = 0; n.nombre = c.nombre; n.agarrable = o.mass < 90; n.vida = 26 + p.az.nextFloat() * 14; n.culpa = Math.max(c.culpa, mia ? 6 : 0); float k = ha > 2 ? .32f : 1.1f, s = Math.min(3, .5f + fuerza * .12f) * (ha > 2 ? .35f : 1); o.wx = (u.y * d.z - u.z * d.y) * k; o.wy = (u.z * d.x - u.x * d.z) * k + rnd(.2f); o.wz = (u.x * d.y - u.y * d.x) * k; o.vx = d.x * s; o.vy = ha > 2 ? 0 : .6f; o.vz = d.z * s; p.w.add(o); p.cosas.add(n); if (c.fuego > 0) { n.calor = 1; p.fuego.tuesta(n, .1f, mia); }
        }
        boolean lena = c.sup == Cosa.MADERA; if (lena) p.fx.trozos(Chispas.ASTILLA, eje.x, eje.y, eje.z, (int) (10 + r * 90), 3.2f, .07f, .75f * pal.r + .1f, .55f * pal.g + .06f, .34f * pal.b + .03f, eje.y - 3); p.fx.polvo(eje.x, eje.y, eje.z, .5f + r * 3, .62f, .5f, .36f); p.son(lena ? "romper" : "metal", eje, V.clamp(.5f + r * 2, .5f, 1), r > .15f ? .65f : 1.05f); if (ha > 2) { p.son("crujido", eje, 1, .7f); if (mia) p.esp.suma("arbol", "¡Árbol va!", 200, eje); }
    }
    /** Splinters where a pole has broken: hacia = 1 at its top, -1 at its foot. */
    private void punta(Cosa n, Trozo pal, float h, int hacia) { float r = pal.sx; for (int i = 0; i < (r > .15f ? 4 : 1); i++) { float a = i * 1.57f + .5f, k = r > .15f ? r * .45f : 0, w = r > .15f ? r * .5f : r * .85f, u = Math.min(h * .4f, r * 1.6f) * (.6f + p.az.nextFloat() * .9f); Trozo q = new Trozo(Mallas.ASTILLA[p.az.nextInt(4)], (float) Math.cos(a) * k, hacia * (h + u * .92f), (float) Math.sin(a) * k, u, w, w, Mat.MADERA).col(pal.r * 1.2f + .04f, pal.g * 1.2f + .03f, pal.b * 1.2f + .015f).sem(pal.seed + i); q.q.axis(0, 0, 1, hacia > 0 ? 1.5708f : -1.5708f); q.adorno = true; n.add(q); } }

    /** Ornaments that only touch breakable walls (window frames, signs, cornices) come down with them. */
    private void cuelga(ArrayList<Trozo> pend) {
        ArrayList<Trozo> l = new ArrayList<>(); for (Trozo t : pend) if (t.adorno && t.m != Mallas.VELA && Math.max(t.sx, Math.max(t.sy, t.sz)) < 9) l.add(t); int n = l.size(); float[][] cj = new float[n][]; for (int i = 0; i < n; i++) cj[i] = l.get(i).caja(); int[] g = new int[n]; for (int i = 0; i < n; i++) g[i] = i;
        ArrayList<ArrayList<int[]>> de = new ArrayList<>(); boolean[] suyo = new boolean[n], firme = new boolean[n]; V v = new V();
        for (int i = 0; i < n; i++) {
            ArrayList<int[]> q = new ArrayList<>(); de.add(q); float[] b = cj[i]; Trozo t = l.get(i);
            for (Body s : p.w.fijos()) if (s.user == Plato.SUP && toca(b, s.caja(), .03f)) for (Shape f : s.shapes) if (b[0] < f.maxX + .03f && b[3] > f.minX - .03f && b[1] < f.maxY + .03f && b[4] > f.minY - .03f && b[2] < f.maxZ + .03f && b[5] > f.minZ - .03f) firme[i] = true; if (firme[i]) continue;
            for (int k = 0; k < paneles.size(); k++) { Cosa c = paneles.get(k); if (!toca(b, c.b.caja(), .06f)) continue; Panel a = c.panel; float[] e = t.ejes(c.b); c.b.toLocal(t.x, t.y, t.z, v); if (Math.abs(v.z) > a.hz + e[2] + .06f || Math.abs(v.x) > a.hx + e[0] || Math.abs(v.y) > a.hy + e[1]) continue; for (int z = 0; z < a.cel.length; z++) if (a.cel[z] != 0 && Math.abs(a.cx(z) - v.x) < e[0] + .09f && Math.abs(a.cy(z) - v.y) < e[1] + .09f) q.add(new int[]{k, z}); } suyo[i] = !q.isEmpty();
        }
        // what touches an ornament that hangs, hangs too: the letters of a sign
        for (boolean mas = true; mas; ) { mas = false; for (int i = 0; i < n; i++) if (suyo[i]) for (int j = 0; j < n; j++) if (!firme[j] && raiz(g, i) != raiz(g, j) && toca(cj[i], cj[j], .05f)) { g[raiz(g, j)] = raiz(g, i); if (!suyo[j]) suyo[j] = mas = true; } }
        IdentityHashMap<Object, ArrayList<Integer>> gr = new IdentityHashMap<>(); Object[] cl = new Object[n]; for (int i = 0; i < n; i++) if (suyo[i]) { int r = raiz(g, i); if (cl[r] == null) { cl[r] = new Object(); gr.put(cl[r], new ArrayList<Integer>()); } gr.get(cl[r]).add(i); }
        java.util.HashSet<Trozo> van = new java.util.HashSet<>();
        for (int r = 0; r < n; r++) if (cl[r] != null) {
            ArrayList<Integer> q = gr.get(cl[r]); float[] b = cj[q.get(0)].clone(); ArrayList<int[]> d = new ArrayList<>(); for (int i : q) { une(b, cj[i]); d.addAll(de.get(i)); } V m = new V((b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2);
            Body o = new Body(Body.STATIC).add(Shape.box((b[3] - b[0]) / 2, (b[4] - b[1]) / 2, (b[5] - b[2]) / 2).bits(0, 0)).at(m); o.build(); Cosa c = new Cosa("adorno", o); c.fijo = true; c.agarrable = false; c.puntos = 0; c.cuelga = d.toArray(new int[0][]); for (int i : q) { Trozo t = l.get(i); van.add(t); Trozo u = t.copy(); u.x -= m.x; u.y -= m.y; u.z -= m.z; c.add(u); } p.w.add(o); p.cosas.add(c); adornos.add(c);
        }
        pend.removeAll(van);
    }
    private static int raiz(int[] g, int i) { while (g[i] != i) i = g[i] = g[g[i]]; return i; }
    private static boolean toca(float[] a, float[] b, float e) { return a[0] < b[3] + e && a[3] > b[0] - e && a[1] < b[4] + e && a[4] > b[1] - e && a[2] < b[5] + e && a[5] > b[2] - e; }
    private static void une(float[] a, float[] b) { for (int k = 0; k < 3; k++) { a[k] = Math.min(a[k], b[k]); a[k + 3] = Math.max(a[k + 3], b[k + 3]); } }

    /** Something hard went through a wall: a hole of its size. */
    void atraviesa(final Cosa c, wallop.phys.World.Impact m, Body o, Cosa oc, Actor oa) {
        if (c.muerta || c.tRoto > p.t - .30f && (oa != null || oc == c.quien) && c.quien == (oa != null ? oa : oc)) return; V v = new V(o.vx, o.vy, o.vz); Object q = oa != null ? oa : oc; c.quien = q; c.tRoto = p.t; if (!c.b.dynamic() && c.b.recio == 0) c.b.fragile = 1.4f; boolean mia = oa != null ? oa.jugador || oa.culpa > 0 : c.culpa > 0;
        final V l = c.b.toLocal(m.x, m.y, m.z, new V()); Panel.Forma f; float sp = m.speed;
        if (oa != null) {
            V cen = oa.centro(new V()), cl = c.b.toLocal(cen.x, cen.y, cen.z, new V()); V up = oa.mu.b[Esq.PECHO].dir(0, 1, 0, new V()), ul = new Q().conj(c.b.rot(new Q())).rot(up.x, up.y, up.z, new V()); if (ul.x * ul.x + ul.y * ul.y < .12f) { V w = new Q().conj(c.b.rot(new Q())).rot(0, 1, 0, new V()); ul.x = w.x + .1f; ul.y = w.y; if (ul.x * ul.x + ul.y * ul.y < .12f) { ul.x = 0; ul.y = 1; } }
            f = persona(cl.x, cl.y, (float) Math.atan2(ul.x, ul.y)); v.set(oa.mu.velocity(new V())); oa.mu.push(-v.x * .16f, -v.y * .10f, -v.z * .16f); if (oa.jugador) p.tiembla(.5f);
        } else if (oc != null && oc.coche != null) { V cl = c.b.toLocal(o.px, o.py + .25f, o.pz, new V()); final float x = cl.x, y = cl.y, a = 1.15f, b = 1.0f; f = new Panel.Forma() { @Override public float d(float X, float Y) { float dx = Math.abs(X - x) - a, dy = Math.abs(Y - y) - b; return Math.max(dx, dy); } }; o.vx *= .86f; o.vz *= .86f; if (oc.dentro == p.yo) p.tiembla(.7f);
        } else { float r = .25f; for (Shape s : o.shapes) r = Math.max(r, s.type == Shape.HULL ? s.hull.radius * .75f : s.r * 1.1f); f = redondo(l.x, l.y, Math.min(1.1f, r + .02f * sp)); o.vx *= .78f; o.vy *= .85f; o.vz *= .78f; }
        int quita = agujero(c, f, oa != null ? .16f : 1f, m.x, m.y, m.z, v, 2 + sp * .3f); if (quita == 0) return;
        if (oa != null) p.esp.silueta(oa, c.nombre, mia); else if (mia) p.esp.boquete(c.nombre, m.x, m.y, m.z);
    }
    private static Panel.Forma redondo(final float x, final float y, final float r) { return new Panel.Forma() { @Override public float d(float X, float Y) { return (float) Math.hypot(X - x, Y - y) - r; } }; }
    /** The outline that people leave in walls: arms and legs wide open, whatever they were really doing. */
    private static Panel.Forma persona(final float x, final float y, float giro) {
        final float s = (float) Math.sin(giro), c = (float) Math.cos(giro); final float[] h = {0, .72f, 0, .72f, .215f, 0, -.08f, 0, .34f, .225f, .1f, .36f, .62f, .62f, .115f, -.1f, .36f, -.60f, .68f, .115f, .08f, -.12f, .36f, -.86f, .135f, -.08f, -.12f, -.42f, -.82f, .135f};
        return new Panel.Forma() { @Override public float d(float X, float Y) { float u = (X - x) * c - (Y - y) * s, v = (X - x) * s + (Y - y) * c, d = 9; for (int k = 0; k < h.length; k += 5) { float dx = h[k + 2] - h[k], dy = h[k + 3] - h[k + 1], t = V.clamp(((u - h[k]) * dx + (v - h[k + 1]) * dy) / (dx * dx + dy * dy + 1e-9f), 0, 1); d = Math.min(d, (float) Math.hypot(u - h[k] - dx * t, v - h[k + 1] - dy * t) - h[k + 4]); } return d; } };
    }
    /** An explosion of size k at a point. */
    void explosion(Cosa c, float x, float y, float z, float k) {
        if (c.muerta) return; V l = c.b.toLocal(x, y, z, new V()); Panel a = c.panel; float R = (a.veta ? 2.5f : 1.9f) * (float) Math.sqrt(k), d = Math.max(0, Math.abs(l.z) - a.hz), r2 = R * R - d * d; if (r2 < .1f) return; float ex = Math.max(0, Math.abs(l.x) - a.hx), ey = Math.max(0, Math.abs(l.y) - a.hy); if (ex * ex + ey * ey > r2) return;
        V n = new V(); c.b.dir(0, 0, l.z > 0 ? -9 : 9, n); if (agujero(c, redondo(l.x, l.y, (float) Math.sqrt(r2)), 1.3f, x, y, z, n, 5) > 0 && c.culpa > 0) p.esp.boquete(c.nombre, x, y, z);
    }

    /** Takes a shape out of a panel and throws the pieces. (x, y, z): where the push comes from; v: which way. Returns how many cells have gone. */
    int agujero(Cosa c, Panel.Forma f, float roto, float x, float y, float z, V v, float fuerza) {
        Panel a = c.panel; p.rep.cambia(c); int[] r = a.rompe(f, roto, p.az.nextInt(9999)); if (r.length == 0) return 0; restos(c, a, r, x, y, z, v, fuerza);
        if (c.b.dynamic()) { separa(c); return r.length; }
        p.w.remove(c.b); c.b.shapes.clear(); float[] q = a.cajas(); if (q.length == 0) { p.quita(c); return r.length; } for (int k = 0; k < q.length; k += 4) c.b.add(forma(q[k], q[k + 1], q[k + 2], q[k + 3], a.hz, c.sup, Atrezo.C_FIJO)); c.b.build(); p.w.add(c.b); viste(c, 0, 0); mira = true; return r.length;
    }
    /** What the fire has eaten is taken away: a few black boards fall, no more. */
    void consume(Cosa c, Panel.Forma f) {
        Panel a = c.panel; int[] r = a.rompe(f, .8f, p.az.nextInt(9999)); if (r.length > 0) { V w = new V(); for (int i = 0; i < 1 + r.length / 14; i++) { int k = r[p.az.nextInt(r.length)]; c.b.toWorld(a.cx(k) - c.despX, a.cy(k) - c.despY, 0, w); p.fx.trozos(Chispas.ASTILLA, w.x, w.y, w.z, 3, 1.2f, .05f, .05f, .045f, .04f, w.y - 3); if (i > 2 || !a.veta) continue; Cosa t = tabla(.14f + .22f * p.az.nextFloat(), .05f + .04f * p.az.nextFloat(), a.hz * .7f, a.mat, c.t.get(0), c.sup); for (Trozo x : t.t) { x.r *= .1f; x.g *= .1f; x.b *= .1f; } echa(t, w, c.b.rot(new Q()), rnd(.7f), rnd(.4f), rnd(.7f), 4); t.vida = 5 + 4 * p.az.nextFloat(); t.calor = 1; p.fuego.tuesta(t, .1f, false); } }
        if (r.length > 0) { if (c.b.dynamic()) { separa(c); return; } p.w.remove(c.b); c.b.shapes.clear(); float[] q = a.cajas(); if (q.length == 0) { p.quita(c); return; } for (int k = 0; k < q.length; k += 4) c.b.add(forma(q[k], q[k + 1], q[k + 2], q[k + 3], a.hz, c.sup, Atrezo.C_FIJO)); c.b.build(); p.w.add(c.b); mira = true; } pinta(c);
    }
    /** The same, with other colours. */
    void pinta(Cosa c) { viste(c, c.despX, c.despY); }
    void suelta(Cosa c) { adornos.remove(c); suelta(c, null, 0, 0, 0, 0); }
    /** From now on it is drawn as it has been left. */
    private void viste(Cosa c, float mx, float my) { Panel a = c.panel; Trozo o = c.t.get(0), t = new Trozo(Mallas.CAJA, -mx, -my, 0, a.hx, a.hy, a.hz, a.mat).col(o.r, o.g, o.b).lus(o.gloss).tam(o.tile).bis(0); t.geo = new Geo(a.guarda()); c.t.clear(); c.add(t); }

    /** Pieces of what has been taken out: boards along the grain, or lumps. */
    private void restos(Cosa c, Panel a, int[] r, float x, float y, float z, V v, float fuerza) {
        float area = 0; for (int k : r) area += a.area(k); V w = new V(), c0 = new V(); Trozo o = c.t.get(0); Q q = c.b.rot(new Q()); float vl = v.len(); V d = new V(v); if (vl > .01f) d.mul(1 / vl); boolean gordo = a.hz > GRUESO; int max = (int) (V.clamp(area * 9, 3, gordo ? 22 : 13) * (.5f + .5f * p.fx.amount));
        for (int k : r) { c.b.toWorld(a.cx(k), a.cy(k), 0, w); c0.add(w); } c0.mul(1f / r.length); float[] po = Plato.polvo(c.sup);
        for (int i = 0; i < Math.min(7, 2 + area * 2.5f); i++) { int k = r[p.az.nextInt(r.length)]; c.b.toWorld(a.cx(k), a.cy(k), 0, w); p.fx.polvo(w.x, w.y, w.z, .7f + Math.min(1.1f, area * .3f), po[0], po[1], po[2]); if (a.veta) p.fx.trozos(Chispas.ASTILLA, w.x, w.y, w.z, 7, 3.2f, .06f, .75f * o.r + .1f, .55f * o.g + .06f, .34f * o.b + .03f, w.y - 3); }
        p.son(a.veta ? "romper" : a.mat == Mat.TELA ? "blando" : "derrumbe", c0, V.clamp(.55f + area * .2f, .5f, 1f), .85f + p.az.nextFloat() * .25f);
        ArrayList<float[]> l = a.veta ? tablas(a, r) : bultos(a, r); java.util.Collections.sort(l, new java.util.Comparator<float[]>() { @Override public int compare(float[] s, float[] t) { return Float.compare(t[2] * t[3], s[2] * s[3]); } });
        for (int i = 0; i < Math.min(max, gordo ? l.size() * 2 : l.size()); i++) {
            float[] e = l.get(gordo ? i % l.size() : i); c.b.toWorld(e[0], e[1], gordo ? rnd(a.hz * .75f) : 0, w); float dx = w.x - x, dy = w.y - y, dz = w.z - z, m = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + .2f, s = Math.min(9, fuerza) * (.7f + p.az.nextFloat() * .6f) / (.6f + m); Q g = new Q(q); if (e[4] > .5f) g.mul(q, new Q().axis(0, 0, 1, 1.5708f));
            Cosa t = a.veta ? tabla(e[2], e[3], a.hz * .8f, a.mat, o, c.sup) : bulto(e[2] * (gordo ? .7f + .5f * p.az.nextFloat() : 1), e[3], gordo ? .14f + .2f * p.az.nextFloat() : a.hz, a.mat, o, c.sup); echa(t, w, g, d.x * vl * .32f + dx * s + rnd(1), d.y * vl * .2f + dy * s + rnd(1) + 1.2f, d.z * vl * .32f + dz * s + rnd(1), 9); t.culpa = c.culpa * .5f; if (a.negro != null) { int k = a.en(e[0], e[1]); if (k >= 0) p.fuego.tabla(c, a, k, t); }
        }
    }
    private float rnd(float k) { return (p.az.nextFloat() * 2 - 1) * k; }
    /** Boards that have gone: centre, half length, half width, whether they stand up. */
    private ArrayList<float[]> tablas(Panel a, int[] r) {
        ArrayList<float[]> o = new ArrayList<>(); java.util.TreeMap<Integer, ArrayList<float[]>> f = new java.util.TreeMap<>(); for (int c : r) { boolean t = a.hx >= a.hy; for (int k = 0; k < a.piezas.length; k += 4) if (Math.abs(a.cx(c) - a.piezas[k]) < a.piezas[k + 2] && Math.abs(a.cy(c) - a.piezas[k + 1]) < a.piezas[k + 3]) t = a.piezas[k + 2] >= a.piezas[k + 3]; float u = t ? a.cx(c) : a.cy(c), w = t ? a.cy(c) : a.cx(c); int b = (int) Math.floor(w / .19f) * 2 + (t ? 0 : 1); if (!f.containsKey(b)) f.put(b, new ArrayList<float[]>()); f.get(b).add(new float[]{u, w}); }
        for (java.util.Map.Entry<Integer, ArrayList<float[]>> e : f.entrySet()) { ArrayList<float[]> l = e.getValue(); boolean t = (e.getKey() & 1) == 0; java.util.Collections.sort(l, new java.util.Comparator<float[]>() { @Override public int compare(float[] s, float[] q) { return Float.compare(s[0], q[0]); } }); int i = 0; while (i < l.size()) { float u0 = l.get(i)[0], u1 = u0, w = 0; int n = 0; float tope = .5f + p.az.nextFloat() * .9f; while (i < l.size() && l.get(i)[0] - u1 < .16f && l.get(i)[0] - u0 < tope) { u1 = l.get(i)[0]; w += l.get(i)[1]; n++; i++; } float h = (u1 - u0) * .5f + .05f; if (h < .07f) continue; float u = (u0 + u1) * .5f; w /= n; o.add(new float[]{t ? u : w, t ? w : u, h, .055f + p.az.nextFloat() * .035f, t ? 0 : 1}); } }
        return o;
    }
    private ArrayList<float[]> bultos(Panel a, int[] r) { java.util.TreeMap<Integer, float[]> m = new java.util.TreeMap<>(); for (int c : r) { float x = a.cx(c), y = a.cy(c); int j = (int) Math.floor(y / .34f), i = (int) Math.floor(x / .44f + (j & 1) * .5f), k = j * 1000 + i; float[] b = m.get(k); if (b == null) m.put(k, new float[]{x, x, y, y}); else { b[0] = Math.min(b[0], x); b[1] = Math.max(b[1], x); b[2] = Math.min(b[2], y); b[3] = Math.max(b[3], y); } } ArrayList<float[]> o = new ArrayList<>(); for (float[] b : m.values()) o.add(new float[]{(b[0] + b[1]) / 2, (b[2] + b[3]) / 2, (b[1] - b[0]) / 2 + .06f, (b[3] - b[2]) / 2 + .06f, 0}); return o; }

    /** A broken board: long on X, with splinters at both ends. */
    Cosa tabla(float hl, float hw, float hz, int mat, Trozo o, int sup) {
        hz = V.clamp(hz, .012f, .06f); Body b = new Body().add(Shape.box(hl, hw, hz).bits(Atrezo.C_ESCOMBRO, Atrezo.C_FIJO | Atrezo.C_COSA | Atrezo.C_COCHE).mat(.6f, .15f, 350).surf(sup)); Cosa c = new Cosa("escombro", b); b.build(); float s = p.az.nextFloat() * 9, e = Math.min(.16f, hl * .45f);
        c.add(new Trozo(Mallas.CAJA, 0, 0, 0, hl - e * .6f, hw, hz, Mat.MADERA).col(o.r, o.g, o.b).sem(s).bis(.004f)); for (int i = -1; i <= 1; i += 2) { Trozo t = new Trozo(Mallas.ASTILLA[p.az.nextInt(4)], i * (hl - e * .6f + e * .5f), 0, 0, e * .5f * (.8f + p.az.nextFloat() * .7f), hw, hz, Mat.MADERA).col(o.r * 1.3f + .03f, o.g * 1.3f + .02f, o.b * 1.3f + .01f).sem(s); if (i < 0) t.q.axis(0, 0, 1, 3.1416f); c.add(t); } return resto(c, sup);
    }
    /** A lump of wall. */
    Cosa bulto(float hx, float hy, float hz, int mat, Trozo o, int sup) { hz = Math.min(hz, .36f); Body b = new Body().add(Shape.box(hx * .78f, hy * .78f, hz).bits(Atrezo.C_ESCOMBRO, Atrezo.C_FIJO | Atrezo.C_COSA | Atrezo.C_COCHE).mat(.7f, .08f, 900).surf(sup)); Cosa c = new Cosa("escombro", b); b.build(); c.add(new Trozo(Mallas.LASCA[p.az.nextInt(6)], 0, 0, 0, hx, hy, hz, mat).col(o.r, o.g, o.b).sem(p.az.nextFloat() * 9).tam(o.tile)); return resto(c, sup); }
    private Cosa resto(Cosa c, int sup) { c.sup = sup; c.escombro = true; c.agarrable = false; c.vida = 18 + p.az.nextFloat() * 16; return c; }
    private void echa(Cosa c, V w, Q g, float vx, float vy, float vz, float gira) { c.b.at(w).turn(g); c.b.build(c.b.mass); c.b.vx = vx; c.b.vy = vy; c.b.vz = vz; c.b.wx = rnd(gira); c.b.wy = rnd(gira); c.b.wz = rnd(gira); p.w.add(c.b); p.cosas.add(c); }

    // ------------------------------------------------------------------------- things made of wood ----

    /** One of the pieces a thing is made of: what is seen of it, its box, where it is and how it is turned in the thing. */
    private static final class Pieza { final ArrayList<Trozo> t = new ArrayList<>(); final V c = new V(); final Q q = new Q(); float hx, hy, hz; float vol() { return hx * hy * hz * 8; } float largo() { return Math.max(hx, Math.max(hy, hz)); }
        Pieza(Trozo o, float x, float y, float z, Q g, float hx, float hy, float hz) { c.set(x, y, z); q.set(g); this.hx = Math.max(hx, .012f); this.hy = Math.max(hy, .012f); this.hz = Math.max(hz, .012f); Trozo u = o.copy(); u.x = u.y = u.z = 0; u.q.id(); u.sx = hx; u.sy = hy; u.sz = hz; u.bev = Math.min(u.bev, .006f); t.add(u); } }

    /**
     * A thing of wood comes apart: boxes into the boards of their sides, barrels into staves, and long things in two at the place of the blow,
     * each half with the parts that belong to it, so that it can be broken again.
     */
    void madera(Cosa c, V o, Q q, V v, float x, float y, float z, float fuerza) {
        V l = new Q().conj(q).rot(x - o.x, y - o.y, z - o.z, new V()); float[] b = null; for (Trozo t : c.t) { float[] k = t.caja(); if (b == null) b = k; else une(b, k); } int ax = 0; float[] L = {l.x, l.y, l.z}; for (int k = 1; k < 3; k++) if (b[k + 3] - b[k] > b[ax + 3] - b[ax]) ax = k; float me = (b[ax] + b[ax + 3]) / 2, la = (b[ax + 3] - b[ax]) / 2, cor = V.clamp(L[ax], me - la * .72f, me + la * .72f);
        ArrayList<Pieza> ps = new ArrayList<>(), sueltas = new ArrayList<>(); boolean hueca = false; Q id = new Q();
        for (Trozo t : c.t) {
            float mx = Math.max(t.sx, Math.max(t.sy, t.sz)), mn = Math.min(t.sx, Math.min(t.sy, t.sz)); if (t.mat == Mat.PAJA) { V w = q.rot(t.x, t.y, t.z, new V()).add(o); p.fx.trozos(Chispas.PAJA, w.x, w.y, w.z, 30, 3f, .12f, .85f, .68f, .28f, w.y - 1); continue; } if (t.glass || mx < .045f) continue; boolean lena = t.mat == Mat.TABLA || t.mat == Mat.MADERA, recta = Math.abs(t.q.w) > .995f;
            if (t.m == Mallas.BARRIL) { hueca = true; int n = 10; for (int i = 0; i < n; i++) { float a = i * 6.2832f / n; ps.add(con(new Pieza(t, t.x + (float) Math.sin(a) * t.sx * .92f, t.y, t.z + (float) Math.cos(a) * t.sz * .92f, new Q().axis(0, 1, 0, a), t.sx * 3.1416f / n * .96f, t.sy, .045f), Mallas.DUELA, i)); } for (int i = -1; i <= 1; i += 2) ps.add(con(new Pieza(t, t.x, t.y + i * t.sy * .93f, t.z, id, t.sx * .78f, .014f, t.sz * .78f), Mallas.CILINDRO, i)); continue; }
            if (t.m == Mallas.CILINDRO && lena && t.sx > .5f) { hueca = true; int n = 14; for (int i = 0; i < n; i++) { float a = i * 6.2832f / n; ps.add(con(new Pieza(t, t.x + (float) Math.sin(a) * t.sx * .97f, t.y, t.z + (float) Math.cos(a) * t.sz * .97f, new Q().axis(0, 1, 0, a), t.sx * 3.1416f / n * .96f, t.sy, .035f), Mallas.CAJA, i)); } continue; }
            if (t.m == Mallas.CAJA && lena && recta && mn > .14f) { hueca = mx < .8f; float g = .017f; float[] s = {t.sx, t.sy, t.sz}, ce = {t.x, t.y, t.z}; for (int e = 0; e < 3; e++) for (int i = -1; i <= 1; i += 2) { int u = (e + 1) % 3, w = (e + 2) % 3; if (s[u] < s[w]) { int k = u; u = w; w = k; } int n = Math.max(1, Math.min(3, Math.round(s[w] / .17f))); for (int k = 0; k < n; k++) { float[] p0 = ce.clone(), h = new float[3]; p0[e] += i * (s[e] - g); p0[w] += s[w] * ((2 * k + 1f) / n - 1); h[e] = g; h[u] = s[u] * .985f; h[w] = s[w] / n * .97f; ps.add(con(new Pieza(t, p0[0], p0[1], p0[2], id, h[0], h[1], h[2]), Mallas.CAJA, p.az.nextFloat() * 9)); } } continue; }
            Pieza z0 = new Pieza(t, t.x, t.y, t.z, t.q, t.sx, t.sy, t.sz); ps.add(z0);
        }
        // whatever crosses the place of the blow is cut there, with splinters on both sides
        if (!hueca || la > .6f) for (int i = ps.size() - 1; i >= 0; i--) {
            Pieza a = ps.get(i); if (Math.abs(a.q.w) < .995f || a.t.get(0).m != Mallas.CAJA) continue; float[] s = {a.hx, a.hy, a.hz}, ce = {a.c.x, a.c.y, a.c.z}; float k0 = ce[ax] - s[ax], k1 = ce[ax] + s[ax], cx = cor + rnd(.05f); if (s[ax] < .24f || cx < k0 + .09f || cx > k1 - .09f) continue; ps.remove(i); Trozo m = a.t.get(0);
            for (int e = -1; e <= 1; e += 2) { float j0 = e < 0 ? k0 : cx + .02f, j1 = e < 0 ? cx - .02f : k1; float[] ce2 = ce.clone(), h = s.clone(); ce2[ax] = (j0 + j1) / 2; h[ax] = (j1 - j0) / 2; Pieza n = new Pieza(m, ce2[0], ce2[1], ce2[2], id, h[0], h[1], h[2]); float u = Math.min(.15f, h[ax] * .5f) * (.7f + p.az.nextFloat() * .5f); Trozo q0 = new Trozo(Mallas.ASTILLA[p.az.nextInt(4)], 0, 0, 0, u, ax == 1 ? h[0] : h[1], ax == 2 ? h[0] : h[2], m.mat == Mat.TABLA ? Mat.MADERA : m.mat).col(m.r * 1.3f + .03f, m.g * 1.3f + .02f, m.b * 1.3f + .01f).sem(m.seed + e); float at = -e * (h[ax] + u * .92f); if (ax == 0) { q0.x = at; if (e > 0) q0.q.axis(0, 0, 1, 3.1416f); } else if (ax == 1) { q0.y = at; q0.q.axis(0, 0, 1, e > 0 ? -1.5708f : 1.5708f); } else { q0.z = at; q0.q.axis(0, 1, 0, e > 0 ? 1.5708f : -1.5708f); } n.t.add(q0); ps.add(n); }
        }
        ArrayList<ArrayList<Pieza>> lado = new ArrayList<>(); lado.add(new ArrayList<Pieza>()); lado.add(new ArrayList<Pieza>()); boolean todas = hueca || fuerza >= 10 || c.b.mass < 8 || c.veces > 2; float R = .24f + .02f * fuerza;
        for (Pieza a : ps) { float dx = a.c.x - l.x, dy = a.c.y - l.y, dz = a.c.z - l.z; float[] ce = {a.c.x, a.c.y, a.c.z}; if (todas || a.largo() < .55f && dx * dx + dy * dy + dz * dz < R * R) sueltas.add(a); else lado.get(ce[ax] < cor ? 0 : 1).add(a); }
        float vol = 0; for (Pieza a : ps) vol += a.vol();
        for (ArrayList<Pieza> g : lado) { float m = 0; for (Pieza a : g) m = Math.max(m, a.largo()); if (m < .22f) { sueltas.addAll(g); continue; } mitad(c, g, o, q, v, x, y, z, vol, ax); }
        java.util.Collections.sort(sueltas, new java.util.Comparator<Pieza>() { @Override public int compare(Pieza a, Pieza e) { return Float.compare(e.vol(), a.vol()); } }); int max = (int) (17 * (.5f + .5f * p.fx.amount)), sp = 0; if (sueltas.size() > max) { java.util.List<Pieza> f = sueltas.subList(max / 2, sueltas.size()); java.util.Collections.shuffle(f, p.az); }
        for (Pieza a : sueltas) {
            if (sp++ >= max) break; Body bo = new Body().add(Shape.box(a.hx, a.hy, a.hz).bits(Atrezo.C_ESCOMBRO, Atrezo.C_FIJO | Atrezo.C_COSA | Atrezo.C_COCHE).mat(.6f, .15f, 350).surf(c.sup)); Cosa n = new Cosa("escombro", bo); bo.build(); n.t.addAll(a.t); resto(n, c.sup); n.culpa = c.culpa * .5f; V w = q.rot(a.c.x, a.c.y, a.c.z, new V()).add(o); float dx = w.x - x, dy = w.y - y + .15f, dz = w.z - z, d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + .2f, s = 2.0f + Math.min(fuerza, 14) * .22f;
            echa(n, w, new Q().mul(q, a.q), v.x * .6f + dx / d * s + rnd(.6f), v.y * .5f + dy / d * s + 1f + rnd(.5f), v.z * .6f + dz / d * s + rnd(.6f), 5);
        }
    }
    private static Pieza con(Pieza a, Mesh m, float seed) { a.t.get(0).m = m; a.t.get(0).seed = seed; return a; }
    /** Half of a thing, with all its parts. */
    private void mitad(Cosa c, ArrayList<Pieza> g, V o, Q q, V v, float x, float y, float z, float vol, int ax) {
        V m = new V(); float s = 0; for (Pieza a : g) { float k = a.vol(); m.mad(a.c, k); s += k; } m.mul(1 / s); Body b = new Body(); for (Pieza a : g) b.add(Shape.box(a.hx, a.hy, a.hz).at(a.c.x - m.x, a.c.y - m.y, a.c.z - m.z).turn(a.q).bits(Atrezo.C_COSA, -1).mat(.6f, .12f, 350).surf(c.sup)); V w = q.rot(m.x, m.y, m.z, new V()).add(o); b.at(w).turn(q); b.build(Math.max(1.5f, c.b.mass * V.clamp(s / Math.max(vol, 1e-6f), .1f, .9f)));
        Cosa n = new Cosa("resto", b); n.sup = c.sup; n.aguante = c.aguante; n.puntos = 10; n.nombre = c.nombre; n.veces = c.veces + 1; n.agarrable = c.agarrable && b.mass < 90; n.vida = 45; n.culpa = c.culpa; for (Pieza a : g) for (Trozo t : a.t) { Trozo u = t.copy(); V d = a.q.rot(t.x, t.y, t.z, new V()); u.x = a.c.x - m.x + d.x; u.y = a.c.y - m.y + d.y; u.z = a.c.z - m.z + d.z; u.q.mul(a.q, t.q); n.add(u); }
        V d = new V(w.x - x, w.y - y, w.z - z); float dl = d.len() + .2f; b.vx = v.x * .7f + d.x / dl * 1.6f; b.vy = v.y * .7f + d.y / dl * 1.2f + .6f; b.vz = v.z * .7f + d.z / dl * 1.6f; b.wx = rnd(2); b.wy = rnd(2); b.wz = rnd(2); p.w.add(b); p.cosas.add(n);
    }

    // ------------------------------------------------------------------------------- what falls ----

    /** Every step: gives walls their strength back, and lets go of what has lost its support. */
    void paso() {
        for (int i = 0; i < paneles.size(); i++) { Cosa c = paneles.get(i); if (c.b.fragile < c.aguante && c.tRoto < p.t - .35f && c.b.type == Body.STATIC) c.b.fragile = c.aguante; }
        if (!mira) return; mira = false; int n = paneles.size(); int[][] lab = new int[n][]; boolean[][] ok = apoyos(lab, false);
        for (int i = n - 1; i >= 0; i--) { Cosa c = paneles.get(i); boolean todo = true, algo = false; for (int k = 1; k < ok[i].length; k++) if (ok[i][k]) todo = false; else algo = true; if (!algo) continue; Panel a = c.panel; for (int k = 1; k < ok[i].length; k++) if (!ok[i][k]) cae(c, a.solo(lab[i], k), new V(), 0);
            if (todo) p.quita(c); else { p.rep.cambia(c); for (int k = 0; k < a.cel.length; k++) if (a.cel[k] != 0 && !ok[i][lab[i][k]]) a.cel[k] = 0; p.w.remove(c.b); c.b.shapes.clear(); float[] q = a.cajas(); for (int k = 0; k < q.length; k += 4) c.b.add(forma(q[k], q[k + 1], q[k + 2], q[k + 3], a.hz, c.sup, Atrezo.C_FIJO)); c.b.build(); p.w.add(c.b); viste(c, 0, 0); } }
        for (int i = adornos.size() - 1; i >= 0; i--) { Cosa c = adornos.get(i); int hay = 0; for (int[] e : c.cuelga) { Cosa w = c.muros == null ? null : c.muros[e[0]]; if (w != null && !w.muerta && w.panel.cel[e[1]] != 0) hay++; } if (hay * 3 < c.cuelga.length) { adornos.remove(i); suelta(c, null, 0, 0, 0, 0); } }
        for (Cosa c : new ArrayList<>(p.cosas)) if (c.fijo && !c.muerta && c.id.equals("cristal") && c.muros != null) { int hay = 0; for (int[] e : c.cuelga) if (!c.muros[e[0]].muerta && c.muros[e[0]].panel.cel[e[1]] != 0) hay++; if (hay * 2 < c.cuelga.length) p.romper(c, c.b.px, c.b.py, c.b.pz, 2); }
    }
    /**
     * Which parts of each wall are held by something. Parts that touch each other stand or fall together, and what holds them has to be
     * enough for their size: a roof does not hang from one step of a ladder.
     */
    private boolean[][] apoyos(int[][] lab, boolean avisa) {
        int n = paneles.size(); for (Cosa c : paneles) if (c.panel.pie > 0 && !c.panel.suelto && pie(c.panel) < c.panel.pie * .36f) c.panel.suelto = true; boolean[][] ok = new boolean[n][], visto = new boolean[n][]; IdentityHashMap<Panel, Integer> id = new IdentityHashMap<>(); for (int i = 0; i < n; i++) { Panel a = paneles.get(i).panel; id.put(a, i); lab[i] = new int[a.cel.length]; ok[i] = new boolean[a.partes(lab[i]) + 1]; visto[i] = new boolean[ok[i].length]; }
        float[][] area = new float[n][], pie = new float[n][]; for (int i = 0; i < n; i++) { Panel a = paneles.get(i).panel; area[i] = new float[ok[i].length]; pie[i] = new float[ok[i].length]; for (int k = 0; k < a.cel.length; k++) if (a.cel[k] != 0) { float s = a.area(k); area[i][lab[i][k]] += s; if (a.firme[k]) pie[i][lab[i][k]] += (float) Math.sqrt(s); } }
        for (int i = 0; i < n; i++) for (int k = 1; k < ok[i].length; k++) {
            if (visto[i][k]) continue; ArrayList<int[]> g = new ArrayList<>(); g.add(new int[]{i, k}); visto[i][k] = true; float A = 0, P = 0;
            for (int h = 0; h < g.size(); h++) { int[] e = g.get(h); A += area[e[0]][e[1]]; P += pie[e[0]][e[1]]; Panel a = paneles.get(e[0]).panel; if (a.suelto) continue; for (int[] z : a.lazos) { if (a.cel[z[0]] == 0 || lab[e[0]][z[0]] != e[1]) continue; Panel b = a.vecinos.get(z[1]); Integer j = id.get(b); if (j == null || b.suelto || b.cel[z[2]] == 0) continue; int q = lab[j][z[2]]; if (!visto[j][q]) { visto[j][q] = true; g.add(new int[]{j, q}); } } }
            boolean aguanta = P > A * .115f;       // whole houses have .17 or more
             if (Boolean.getBoolean("apoyos") && A > 2) { Cosa c = paneles.get(i); System.out.printf("   grupo %s en %.0f %.0f %.0f: %.1f m2 sobre %.2f m = %.3f (%d partes)%n", c.nombre, c.b.px, c.b.py, c.b.pz, A, P, P / A, g.size()); } if (aguanta) for (int[] e : g) ok[e[0]][e[1]] = true; else if (avisa) { Cosa c = paneles.get(i); System.out.printf("   sin apoyo: %s en %.1f %.1f %.1f, %.1f m2 sobre %.2f m%n", c.nombre, c.b.px, c.b.py, c.b.pz, A, P); }
        }
        return ok;
    }
    /** For the tests: how many parts of walls are not held by enough. */
    int vuelan() { int n = 0; for (boolean[] q : apoyos(new int[paneles.size()][], true)) for (int k = 1; k < q.length; k++) if (!q[k]) n++; return n; }
    /** The walls by number, for whoever hangs from them; and which cells hold each window pane. */
    void amarra() {
        Cosa[] m = paneles.toArray(new Cosa[0]); for (Cosa c : adornos) c.muros = m; V v = new V();
        for (Cosa c : p.cosas) if (c.fijo && c.id.equals("cristal")) { float[] b = c.b.caja(); ArrayList<int[]> d = new ArrayList<>(); for (int k = 0; k < m.length; k++) { if (!toca(b, m[k].b.caja(), .12f)) continue; Panel a = m[k].panel; for (int z = 0; z < a.cel.length; z++) { if (a.cel[z] == 0) continue; m[k].b.toWorld(a.cx(z), a.cy(z), 0, v); if (v.x > b[0] - .16f && v.x < b[3] + .16f && v.y > b[1] - .16f && v.y < b[4] + .16f && v.z > b[2] - .16f && v.z < b[5] + .16f) d.add(new int[]{k, z}); } } if (d.size() > 5) { c.cuelga = d.toArray(new int[0][]); c.muros = m; } }
    }
    /** A part of a wall that nothing holds: falls whole, and breaks when it lands. */
    private void cae(Cosa de, Panel a, V v, int veces) {
        float ar = a.area(); if (ar < .10f || veces > 3) { int[] r = new int[a.cel.length]; int n = 0; for (int k = 0; k < r.length; k++) if (a.cel[k] != 0) r[n++] = k; V w = de.b.pos(new V()); restos(de, a, java.util.Arrays.copyOf(r, n), w.x, w.y, w.z, v, 1.2f); return; }
        float mx = 0, my = 0; for (int k = 0; k < a.cel.length; k++) if (a.cel[k] != 0) { float s = a.area(k); mx += a.cx(k) * s; my += a.cy(k) * s; } mx /= ar; my /= ar; float[] q = a.cajas(); ArrayList<float[]> l = new ArrayList<>(); for (int k = 0; k < q.length; k += 4) l.add(new float[]{q[k], q[k + 1], q[k + 2], q[k + 3]}); java.util.Collections.sort(l, new java.util.Comparator<float[]>() { @Override public int compare(float[] s, float[] t) { return Float.compare(t[2] * t[3], s[2] * s[3]); } });
        Body b = new Body(); for (int k = 0; k < Math.min(26, l.size()); k++) { float[] e = l.get(k); if (k > 0 && e[2] * e[3] < .0025f) break; b.add(Shape.box(e[2], e[3], a.hz).at(e[0] - mx, e[1] - my, 0).bits(Atrezo.C_COSA, -1).mat(.7f, .05f, 300).surf(de.sup)); }
        V w = de.b.toWorld(mx, my, 0, new V()); Q g = de.b.rot(new Q()); b.at(w).turn(g); b.build(V.clamp(ar * a.hz * 2 * (a.veta ? 320 : 700), 4, 3500)); V vv = de.b.velAt(w.x, w.y, w.z, new V()); b.vx = vv.x + v.x; b.vy = vv.y + v.y; b.vz = vv.z + v.z; b.wx = de.b.wx + rnd(.25f); b.wy = de.b.wy; b.wz = de.b.wz + rnd(.25f);
        Cosa c = new Cosa("resto", b); c.panel = a; c.sup = de.sup; c.aguante = 5f; c.puntos = 0; c.nombre = de.nombre; c.agarrable = b.mass < 90; c.vida = 16 + p.az.nextFloat() * 10; c.culpa = de.culpa; c.veces = veces + 1; c.t.addAll(de.t); viste(c, mx, my); c.despX = mx; c.despY = my; p.w.add(b); p.cosas.add(c); p.fuego.hereda(de, c);
        if (ar > 2) p.son("crujido", w, .9f, .8f + p.az.nextFloat() * .3f);
    }
    /** A falling piece has been broken again: each part goes its own way. */
    private void separa(Cosa c) { Panel a = c.panel; int[] lab = new int[a.cel.length]; int n = a.partes(lab); Body b = c.b; float mx = c.despX, my = c.despY; V w = b.toWorld(-mx, -my, 0, new V()); Cosa marco = new Cosa("resto", new Body().at(w).turn(b.rot(new Q()))); V v = b.velAt(w.x, w.y, w.z, new V()); marco.b.vx = v.x; marco.b.vy = v.y; marco.b.vz = v.z; marco.b.wx = b.wx; marco.b.wy = b.wy; marco.b.wz = b.wz; marco.t.addAll(c.t); marco.sup = c.sup; marco.nombre = c.nombre; marco.culpa = c.culpa; marco.hoja = c.hoja; p.quita(c); for (int k = 1; k <= n; k++) cae(marco, a.solo(lab, k), new V(), c.veces); }
    /** A falling piece hits something. */
    void choca(Cosa c, float sp, float x, float y, float z) { V l = c.b.toLocal(x, y, z, new V()); if (c.tRoto > p.t - .12f) return; c.tRoto = p.t; agujero(c, redondo(l.x + c.despX, l.y + c.despY, V.clamp(.22f + sp * .035f, .25f, .8f)), 1.2f, x, y - .5f, z, new V(c.b.vx * .5f, 1, c.b.vz * .5f), 1.5f); }

    /** Ornaments near a blast fly one by one; without a blast the whole thing comes down. */
    void suelta(Cosa c, float[] cen, float x, float y, float z, float r) {
        if (c.muerta) return; ArrayList<Trozo> l = new ArrayList<>(); V w = new V(); for (Trozo t : c.t) { c.b.toWorld(t.x, t.y, t.z, w); if (r <= 0 || Math.hypot(Math.hypot(w.x - x, w.y - y), w.z - z) < r + Math.max(t.sx, Math.max(t.sy, t.sz)) * .5f) l.add(t); } if (l.isEmpty()) return;
        if (r <= 0 || l.size() == c.t.size() && l.size() < 4) { p.quita(c); if (l.size() < 4 || r > 0) for (Trozo t : l) uno(c, t, x, y, z, r); else entero(c); return; }
        p.rep.cambia(c); c.t.removeAll(l); int n = 0; java.util.Collections.shuffle(l, p.az); for (Trozo t : l) { if (n++ < 9) uno(c, t, x, y, z, r); else { c.b.toWorld(t.x, t.y, t.z, w); p.fx.trozos(Chispas.ASTILLA, w.x, w.y, w.z, 2, 3, .05f, t.r, t.g, t.b, w.y - 4); } } if (c.t.isEmpty()) p.quita(c);
    }
    private void uno(Cosa c, Trozo t, float x, float y, float z, float r) {
        Body b = new Body().add(Shape.box(Math.max(.02f, t.sx), Math.max(.02f, t.sy), Math.max(.012f, t.sz)).bits(Atrezo.C_ESCOMBRO, Atrezo.C_FIJO | Atrezo.C_COSA | Atrezo.C_COCHE).mat(.6f, .15f, 300).surf(Cosa.MADERA)); Cosa o = new Cosa("escombro", b); b.build(); Trozo u = t.copy(); u.x = u.y = u.z = 0; u.q.id(); o.add(u); resto(o, Cosa.MADERA); V w = c.b.toWorld(t.x, t.y, t.z, new V()); float dx = w.x - x, dy = w.y - y, dz = w.z - z, d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + .3f, s = r > 0 ? 7f / d : 0; echa(o, w, new Q().mul(c.b.rot(new Q()), t.q), dx / d * s + rnd(.6f), dy / d * s + (r > 0 ? 2 : 0), dz / d * s + rnd(.6f), r > 0 ? 8 : 1);
    }
    private void entero(Cosa c) { float[] b = null; for (Trozo t : c.t) { float[] q = t.caja(); if (b == null) b = q; else une(b, q); } Body o = new Body(); float mx = (b[0] + b[3]) / 2, my = (b[1] + b[4]) / 2, mz = (b[2] + b[5]) / 2; o.add(Shape.box(Math.max(.02f, (b[3] - b[0]) / 2), Math.max(.02f, (b[4] - b[1]) / 2), Math.max(.02f, (b[5] - b[2]) / 2)).bits(Atrezo.C_COSA, -1).mat(.6f, .1f, 120).surf(Cosa.MADERA)); V w = c.b.toWorld(mx, my, mz, new V()); o.at(w).turn(c.b.rot(new Q())); o.build(); if (o.mass > 120) o.build(120); Cosa q = new Cosa("resto", o); for (Trozo t : c.t) { Trozo u = t.copy(); u.x -= mx; u.y -= my; u.z -= mz; q.add(u); } q.puntos = 0; q.vida = 18; q.aguante = 5; o.wx = rnd(.3f); o.wz = rnd(.3f); p.w.add(o); p.cosas.add(q); }
    void explosionAdornos(float x, float y, float z, float R) { for (int i = adornos.size() - 1; i >= 0; i--) { Cosa c = adornos.get(i); float[] b = c.b.caja(); float dx = Math.max(0, Math.max(b[0] - x, x - b[3])), dy = Math.max(0, Math.max(b[1] - y, y - b[4])), dz = Math.max(0, Math.max(b[2] - z, z - b[5])); if (dx * dx + dy * dy + dz * dz < R * R) suelta(c, null, x, y, z, R); if (c.muerta) adornos.remove(i); } }
}
