package juego;

import java.util.ArrayList;
import java.util.Random;
import wallop.anim.Esq;
import wallop.gfx.*;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.*;

/** A film set with everything on it: scenery, props, people, effects and the rules of breaking things. */
public final class Plato implements World.Listener {
    public final World w = new World();
    public final Renderer r; public final Lote fijo = new Lote();
    /** The scenery as it is before anything breaks, for the takes of older versions, which did not know what a broken wall was. */
    public final Lote entero = new Lote(); final Roturas rot = new Roturas(this); final Fuego fuego = new Fuego(this);
    public final ArrayList<Cosa> cosas = new ArrayList<>(); public final ArrayList<Actor> actores = new ArrayList<>();
    public final Chispas fx = new Chispas();
    public final Espectaculo esp = new Espectaculo();
    public final Repeticion rep = new Repeticion();
    /** Who is filming: sits next to the camera and pays more for what they like. */
    public Directores.Director director = Directores.TODOS[0];
    public Ambiente env = new Ambiente();
    public Sonido son;
    public final Random az = new Random(11);
    /** Dice for what is only seen or heard: it must not change what happens. */
    static final Random AZV = new Random(5);
    public Actor yo;
    public final V entrada = new V(0, 0, 0); public float entradaYaw;
    public float t, tiembla, lento, destello;
    public final ArrayList<Zona> zonas = new ArrayList<>();
    public final ArrayList<float[]> luces = new ArrayList<>();         // fixed lights: x y z radius r g b flicker
    public final ArrayList<Runnable> luego = new ArrayList<>();
    public float limite = 60;                                          // half size of the set
    /** A place too big to draw or to move all at once. */
    public boolean abierto;
    /** The plague, if there is one here. */
    public Infeccion inf;
    public Infeccion peste() { if (inf == null) { inf = new Infeccion(this); inf.adoptaTodos(); inf.plano(); } return inf; }
    public String musica = "oeste";
    /** How the place answers to a loud noise: seconds and level. And, when there is no air, the only room that has some. */
    public float muroT = .3f, muroN; public interface Sala { boolean dentro(V p); } public Sala vacio;
    /** For things that need drawing every frame (flags, signs...). */
    public interface Vivo { void paso(float dt); void dibuja(Lote s, Lote g); }
    public final ArrayList<Vivo> vivos = new ArrayList<>();
    /** Graves somebody may climb out of. */
    public final ArrayList<V> tumbas = new ArrayList<>();

    public static final class Zona { public String id; public float x, y, z, rx, ry, rz; public boolean visible; public boolean dentro(V p) { return Math.abs(p.x - x) < rx && Math.abs(p.y - y) < ry && Math.abs(p.z - z) < rz; } }
    public Zona zona(String id, float x, float y, float z, float rx, float ry, float rz) { Zona q = new Zona(); V v = lugar(x, y, z); q.id = id; q.x = v.x; q.y = v.y; q.z = v.z; q.rx = rx; q.ry = ry; q.rz = rz; zonas.add(q); return q; }
    public Zona zona(String id) { for (Zona z : zonas) if (z.id.equals(id)) return z; return null; }

    public Plato(Renderer r, Sonido s) { this.r = r; son = s; w.listener = this; esp.pl = this; }

    // ------------------------------------------------------------------------- building the set ----

    private float ox, oy, oz, oa; private final Q oq = new Q();
    /** Everything added from now on is placed relative to this spot and heading. */
    public Plato en(float x, float y, float z, float yaw) { ox = x; oy = y; oz = z; oa = yaw; oq.axis(0, 1, 0, yaw); return this; }
    public Plato origen() { return en(0, 0, 0, 0); }
    private V lugar(float x, float y, float z) { V v = oq.rot(x, y, z, new V()); return v.add(ox, oy, oz); }

    /** Fixed piece. solid: people and things collide with it. */
    public Trozo pieza(Mesh m, float x, float y, float z, float sx, float sy, float sz, int mat, int sup, boolean solid) { return pieza(m, x, y, z, 0, 0, 0, sx, sy, sz, mat, sup, solid); }
    public Trozo pieza(Mesh m, float x, float y, float z, float pitch, float yaw, float roll, float sx, float sy, float sz, int mat, int sup, boolean solid) {
        Trozo t = new Trozo(m, 0, 0, 0, sx, sy, sz, mat); V p = lugar(x, y, z); Q q = new Q().mul(oq, new Q().euler(pitch, yaw, roll)); t.x = p.x; t.y = p.y; t.z = p.z; t.q.set(q); t.adorno = !solid; pend.add(t);
        if (solid) {
            Shape s; if (m == Mallas.CUNA) s = Shape.hull(Hull.wedge(sx, sy, sz)); else if (m == Mallas.TEJADO) s = Shape.hull(tejado(sx, sy, sz));
            else if (m == Mallas.CILINDRO || m == Mallas.BARRIL || m == Mallas.TRONCO || m == Mallas.CACTUS || m == Mallas.TUBO) s = Shape.hull(Hull.prism(10, Math.max(sx, .05f), Math.max(sx * (m == Mallas.TRONCO ? .72f : 1f), .05f), sy)); else if (m == Mallas.ESFERA || m == Mallas.PENA || m == Mallas.PENA2 || m == Mallas.COPA) s = Shape.sphere(Math.min(sx, Math.min(sy, sz)) * .92f);
            else s = Shape.box(sx, sy, sz);
            s.surf(sup).bits(Atrezo.C_FIJO, -1); s.friction = .8f; s.bounce = .02f; Body b = new Body(Body.STATIC).add(s).at(p).turn(q); b.user = SUP; b.build(); w.add(b);
        }
        return t;
    }
    static final Object SUP = new Object();
    private final ArrayList<Trozo> pend = new ArrayList<>();
    /** What was put last is slippery: ice, or snow trodden by a hundred skiers. */
    public void resbala(float roce) { Body b = w.bodies.get(w.bodies.size() - 1); for (Shape s : b.shapes) s.friction = roce; }
    public Trozo caja(float x, float y, float z, float sx, float sy, float sz, int mat, int sup) { return pieza(Mallas.CAJA, x, y, z, sx, sy, sz, mat, sup, true); }
    /** Like caja(), but thin: a wall, a floor or a roof that breaks where it is hit. */
    public Trozo fragil(String nombre, float x, float y, float z, float sx, float sy, float sz, int mat, int sup) { return fragil(nombre, x, y, z, 0, 0, 0, sx, sy, sz, mat, sup); }
    public Trozo fragil(String nombre, float x, float y, float z, float pitch, float yaw, float roll, float sx, float sy, float sz, int mat, int sup) {
        Q g = new Q(), q = new Q().mul(oq, new Q().euler(pitch, yaw, roll)); boolean suelo = sy <= sx && sy <= sz, lado = !suelo && sx < sz; if (suelo) g.axis(1, 0, 0, -1.5707964f); else if (lado) g.axis(0, 1, 0, 1.5707964f);     // which way the sheet lies in the box
        float hx = lado ? sz : sx, hy = suelo ? sz : sy, hz = suelo ? sy : lado ? sx : sz; Panel a = new Panel(hx, hy, hz, new float[]{0, 0, hx, hy}, mat, veta(mat), lado, casilla(hx * hy)); Cosa c = rot.panel(a, lugar(x, y, z), new Q().mul(q, g), sup, nombre, suelo); Trozo t = new Trozo(Mallas.CAJA, 0, 0, 0, sx, sy, sz, mat); t.q.conj(g); c.add(t); return t;
    }
    /** Something tall that holds what is on it until it breaks: a post, a mast. The first piece is the pole, upright in the middle; the rest is what it carries (ornaments cannot be touched). */
    public Cosa poste(String nombre, float aguante, int puntos, float x, float y, float z, float yaw, Trozo... ts) {
        Body b = new Body(Body.STATIC); Cosa c = new Cosa("poste", b); c.nombre = nombre; c.aguante = aguante; c.puntos = puntos; c.fijo = true; c.agarrable = false; c.sup = ts[0].mat == Mat.METAL ? Cosa.METAL : Cosa.MADERA; for (Trozo t : ts) { if (!t.adorno) b.add(Roturas.solido(t, c.sup, Atrezo.C_FIJO)); c.add(t); }
        b.at(lugar(x, y, z)).turn(new Q().mul(oq, new Q().axis(0, 1, 0, yaw))); b.fragile = aguante; b.fragileMin = 25; b.build(); w.add(b); cosas.add(c); return c;
    }
    /** A plain wooden post. */
    public Trozo poste(float x, float y, float z, float r, float h) { Trozo t = new Trozo(Mallas.CILINDRO, 0, 0, 0, r, h, r, Mat.MADERA); poste("Poste", 6.5f, 25, x, y, z, 0, t); return t; }
    /** Triangular wall under a gable roof: sx is its thickness. */
    public Trozo hastial(String nombre, float x, float y, float z, float yaw, float sx, final float sy, final float sz, int mat, int sup) {
        Trozo t = fragil(nombre, x, y, z, 0, yaw, 0, sx, sy, sz, mat, sup); t.m = Mallas.TEJADO; Cosa c = cosas.get(cosas.size() - 1); final float k = 1 / (float) Math.sqrt(1 / (sz * sz) + 1 / (4 * sy * sy)); c.panel.rompe(new Panel.Forma() { @Override public float d(float X, float Y) { return (1 - Math.abs(X) / sz - (Y + sy) / (2 * sy)) * k; } }, 0, 0); w.remove(c.b); c.b.shapes.clear(); c.b.add(Shape.hull(tejado(sx, sy, sz)).turn(t.q).surf(sup).bits(Atrezo.C_FIJO, -1)); c.b.build(); w.add(c.b); return t;
    }
    private static Hull tejado(float sx, float sy, float sz) { return new Hull(new float[]{-sx, -sy, -sz, sx, -sy, -sz, sx, -sy, sz, -sx, -sy, sz, -sx, sy, 0, sx, sy, 0}, new int[][]{{0, 1, 2, 3}, {0, 4, 5, 1}, {4, 3, 2, 5}, {0, 3, 4}, {1, 5, 2}}); }
    private static boolean veta(int mat) { return mat == Mat.TABLA || mat == Mat.MADERA || mat == Mat.PAJA; }
    private static float casilla(float area) { return area > 26 ? .15f : area > 12 ? .13f : .11f; }
    /** Only seen, not touched. */
    public Trozo adorno(Mesh m, float x, float y, float z, float sx, float sy, float sz, int mat) { return pieza(m, x, y, z, sx, sy, sz, mat, 0, false); }
    public void barrera(float x, float y, float z, float sx, float sy, float sz) { V p = lugar(x, y, z); Body b = new Body(Body.STATIC).add(Shape.box(sx, sy, sz).surf(Cosa.PIEDRA)).at(p).turn(oq); b.shapes.get(0).friction = 0; b.build(); w.add(b); }
    public void luz(float x, float y, float z, float radio, float cr, float cg, float cb, float parpadeo) { V p = lugar(x, y, z); luces.add(new float[]{p.x, p.y, p.z, radio, cr, cg, cb, parpadeo}); }

    /** Wall along X with openings {u0, u1, v0, v1} measured from its left end and the floor. */
    public void muro(float x, float y, float z, float yaw, float largo, float alto, float grueso, int mat, int sup, int color, float[]... huecos) {
        float gx = ox, gy = oy, gz = oz, ga = oa; V p = lugar(x, y, z); en(p.x, p.y, p.z, ga + yaw);
        java.util.Arrays.sort(huecos, new java.util.Comparator<float[]>() { @Override public int compare(float[] a, float[] b) { return Float.compare(a[0], b[0]); } });
        ArrayList<float[]> l = new ArrayList<>(); float u = 0; for (float[] h : huecos) { trozoMuro(l, u, h[0], 0, alto, largo, alto); trozoMuro(l, h[0], h[1], 0, h[2], largo, alto); trozoMuro(l, h[0], h[1], h[3], alto, largo, alto); u = h[1]; } trozoMuro(l, u, largo, 0, alto, largo, alto);
        float[] q = new float[l.size() * 4]; for (int i = 0; i < l.size(); i++) System.arraycopy(l.get(i), 0, q, i * 4, 4); Panel a = new Panel(largo * .5f, alto * .5f, grueso, q, mat, veta(mat), false, casilla(largo * alto * .25f)); Cosa c = rot.panel(a, lugar(0, alto * .5f, 0), oq, sup, "Pared", false); for (float[] e : l) c.add(new Trozo(Mallas.CAJA, e[0], e[1], 0, e[2], e[3], grueso, mat).col(color).bis(.012f)); en(gx, gy, gz, ga);
    }
    private static void trozoMuro(ArrayList<float[]> l, float u0, float u1, float v0, float v1, float largo, float alto) { if (u1 - u0 < .02f || v1 - v0 < .02f) return; l.add(new float[]{(u0 + u1) * .5f - largo * .5f, (v0 + v1) * .5f - alto * .5f, (u1 - u0) * .5f, (v1 - v0) * .5f}); }

    public Cosa pon(String id, float x, float y, float z, float yaw) {
        boolean ma = id.equals("pared"); if (!ma && !id.equals("tapia")) return pon(Atrezo.make(id), x, y, z, yaw);
        float gx = ox, gy = oy, gz = oz, ga = oa, g = ma ? .07f : .11f; V v = lugar(x, y, z); en(v.x, v.y, v.z, ga + yaw); int[] cs = ma ? new int[]{0xC8542C, 0xE8B050, 0x4A8AA8, 0x7AA85A} : new int[]{0xF2ECDC, 0xE8C8A0, 0xD8A890}; fragil(ma ? "Pared" : "Tapia", 0, ma ? 1.35f : 1.2f, 0, ma ? 1.8f : 1.7f, ma ? 1.35f : 1.2f, g, ma ? Mat.TABLA : Mat.ADOBE, ma ? Cosa.MADERA : Cosa.PIEDRA).col(cs[az.nextInt(cs.length)]).bis(.012f); en(gx, gy, gz, ga); Cosa c = cosas.get(cosas.size() - 1); rot.pie(c); return c;
    }
    /** Puts a prop with its base at height y. */
    public Cosa pon(Cosa c, float x, float y, float z, float yaw) {
        V p = lugar(x, 0, z); c.b.at(p.x, 0, p.z).turn(new Q().axis(0, 1, 0, oa + yaw)); c.b.build(c.b.mass); float low = 0; for (Shape s : c.b.shapes) low = Math.max(low, (s.type == Shape.HULL ? alto(s.hull) : s.r + s.h) - s.ly);
        if (c.id.equals("canon")) low = 0; if (c.coche != null) low = -c.coche.at[0].y + c.coche.rest * .72f + c.coche.radius;
        return mete(c, p.x, oy + y + low + .004f, p.z);
    }
    private static float alto(Hull h) { float m = 0; for (int i = 1; i < h.v.length; i += 3) m = Math.max(m, -h.v[i]); return m; }
    /** Puts it exactly there, with the rotation it has. */
    public Cosa mete(Cosa c, float x, float y, float z) { c.b.at(x, y, z); c.b.user = c; for (Shape s : c.b.shapes) { if (s.surface == 0) s.surface = c.sup; if (c.coche == null && s.type == Shape.HULL && s.hull.volume > .25f) s.cat |= Atrezo.C_GORDO; } w.add(c.b); if (c.coche != null) w.vehicles.add(c.coche); cosas.add(c); return c; }
    public Cosa cristal(float x, float y, float z, float yaw, float hx, float hy) { return cristal(x, y, z, 0, yaw, 0, hx, hy); }
    public Cosa cristal(float x, float y, float z, float pitch, float yaw, float roll, float hx, float hy) { Cosa c = Atrezo.cristal(hx, hy, .018f, 0xBFE6EE, .13f); c.b.type = Body.STATIC; c.fijo = true; c.b.fragile = c.aguante; V p = lugar(x, y, z); c.b.turn(new Q().mul(oq, new Q().euler(pitch, yaw, roll))); c.b.build(); return mete(c, p.x, p.y, p.z); }
    public Actor gente(String tipo, float x, float y, float z, float yaw) { V p = lugar(x, y, z); Figurante a = new Figurante(this, tipo, p.x, p.y, p.z, oa + yaw); actores.add(a); if (inf != null && !tipo.equals("zombi")) inf.adopta(a); if (tipo.equals("zombi")) peste().hazZombi(inf.adopta(a)); return a; }

    /** Finishes the set: joins the scenery and lets everything settle. */
    public void lista() {
        Lote no = new Lote(); V z = new V(); Q i = new Q(); for (Trozo t : pend) t.draw(entero, no, z, i); for (Cosa c : cosas) if (c.panel != null || c.id.equals("poste")) c.draw(entero, no, 1); rot.lista(pend); rot.amarra(); for (Trozo t : pend) t.draw(fijo, no, z, i); pend.clear();
        World.Listener l = w.listener; w.listener = null; for (Actor a : actores) a.cap.gravity = 0; for (int k = 0; k < 50; k++) w.step(1 / 60f); w.listener = l;
        for (Actor a : actores) { a.cap.gravity = 1; a.cap.setVel(0, 0, 0); a.cap.teleport(a.pos.x, a.pos.y + Actor.ALTO, a.pos.z); }        // people do not sink while things settle
        for (Cosa c : cosas) if (c.b.dynamic() && c.coche == null && c.b.speed() < .6f) { c.b.vx = c.b.vy = c.b.vz = c.b.wx = c.b.wy = c.b.wz = 0; }
    }
    public void sonar(String s) { if (son != null) son.toca(s, null, 1f, 1f); }
    public void son(String s, V p, float vol, float tono) { rep.ruido(s, p, vol, tono); if (son != null) son.toca(s, p, vol, tono); }
    public void tiembla(float k) { tiembla = Math.min(1.2f, tiembla + k); }

    // ----------------------------------------------------------------------------- the simulation ----

    public void paso(float dt) {
        t += dt; if (tiembla > 0) tiembla = Math.max(0, tiembla - dt * 1.9f);
        for (int i = 0; i < actores.size(); i++) actores.get(i).paso(dt);
        for (int i = 0; i < vivos.size(); i++) vivos.get(i).paso(dt);
        if (inf != null) inf.paso(dt); cortes.paso(dt); w.step(dt);
        while (!cola.isEmpty()) { ArrayList<Runnable> q = new ArrayList<>(cola); cola.clear(); for (Runnable k : q) k.run(); }
        fuego.paso(dt); rot.paso();
        if (yo != null) { yo.centro(V8); boolean suelto = yo.estado == Actor.MUNECO; for (Zona z : zonas) if (z.dentro(V8)) { esp.maximo("zona:" + z.id, 1); if (suelto) esp.maximo("cae:" + z.id, 1); if (z.id.equals("cartel") && yo.estado == Actor.COCHE) esp.maximo("cartel", 1); } }
        cosas(dt); esp.paso(dt); fx.update(dt);
        rep.graba(this, dt);
    }
    private final ArrayList<Runnable> cola = new ArrayList<>();
    private void despues(Runnable k) { cola.add(k); }

    private void cosas(float dt) {
        int esc = 0;
        for (int i = cosas.size() - 1; i >= 0; i--) {
            Cosa c = cosas.get(i); Body b = c.b; if (c.muerta) { cosas.remove(i); continue; }
            if (c.culpa > 0) c.culpa -= dt; if (c.escombro && c.vida > .6f) esc++;
            if (c.vida > 0) { c.vida -= dt; if (c.vida < .6f && c.panel == null) c.encoge = Math.max(.01f, c.vida / .6f); if (c.vida <= 0) { if (c.panel != null) deshace(c); quita(c); continue; } }
            if (c.mecha > 0) { c.mecha -= dt; if (c.id.equals("dinamita") && az.nextInt(3) == 0) { V p = b.toWorld(.03f, .27f, 0, new V()); fx.chispas(p.x, p.y, p.z, 0, 1, 0, 2, 2.5f); } if (c.mecha <= 0) { revienta(c); continue; } }
            if (b.oy > w.water && b.py <= w.water && b.vy < -1.5f) { fx.agua(b.px, w.water, b.pz, V.clamp(b.mass / 60f, .3f, 1.6f)); son("agua", b.pos(new V()), .7f, 1.1f); }
            if (b.py < -25f) { quita(c); continue; }
            if (c.lleno && b.dir(0, 1, 0, V8).y < .4f) derrama(c);
            if (c.canon != null && c.canon.espera > 0) c.canon.espera -= dt;
            if (c.chapa != null) { c.chapa.paso(this, dt); if (c.muerta) continue; }
            if (c.coche != null) for (int k = 0; k < c.coche.n; k++) { c.giro[k] += c.coche.spin[k] * dt; c.susp[k] += (c.coche.contact[k] - c.susp[k]) * .5f; c.volante = c.coche.steerNow; if (c.coche.slide > .45f && c.coche.ground[k] && Math.abs(c.coche.forwardSpeed()) > 3 && az.nextInt(3) == 0) { V p = b.toWorld(c.coche.at[k].x, c.coche.at[k].y - c.susp[k] - c.coche.radius, c.coche.at[k].z, new V()); fx.polvo(p.x, p.y, p.z, .5f, .6f, .57f, .5f); } }
        }
        int tope = (int) (60 + 110 * fx.amount); if (esc > tope) for (Cosa c : cosas) if (c.escombro && c.vida > .6f) { c.vida = .6f; if (--esc <= tope - 20) break; }
    }
    /** Old pieces of wall go in a cloud of dust. */
    private void deshace(Cosa c) { float[] q = c.panel.cajas(), k = polvo(c.sup); V v = new V(); for (int i = 0; i < Math.min(q.length, 24); i += 4) { c.b.toWorld(q[i] - c.despX, q[i + 1] - c.despY, 0, v); fx.polvo(v.x, v.y, v.z, .5f + q[i + 2] * .5f, k[0], k[1], k[2]); } }
    public void quita(Cosa c) { if (c.muerta) return; c.muerta = true; if (c.panel != null) rot.olvida(c); if (c.dentro != null) { Actor a = c.dentro; a.cae(0, 3, 0, 0, 0, 0); } if (c.coche != null) w.vehicles.remove(c.coche); w.remove(c.b); if (c.pista != null) c.pista.muere = rep.reloj; }

    // ------------------------------------------------------------------------------------ impacts ----

    private static Cosa cosa(Shape s) { return s.body.user instanceof Cosa ? (Cosa) s.body.user : null; }
    private static Actor actor(Shape s) { return s.body.user instanceof Actor ? (Actor) s.body.user : null; }
    private int ruidos; private float tRuido;

    @Override public void impact(World.Impact m) {
        Cosa ca = cosa(m.a), cb = cosa(m.b); Actor aa = actor(m.a), ab = actor(m.b); float sp = m.speed; Body A = m.a.body, B = m.b.body;
        if (ca != null && cb != null) { if (ca.culpa > cb.culpa) cb.culpa = Math.max(cb.culpa, ca.culpa - .2f); else ca.culpa = Math.max(ca.culpa, cb.culpa - .2f); }
        if (aa != null && cb != null && aa.jugador) cb.culpa = 5; if (ab != null && ca != null && ab.jugador) ca.culpa = 5;
        if (aa != null && ab != null) { if (aa.jugador || aa.culpa > 0) ab.culpa = Math.max(ab.culpa, 4); if (ab.jugador || ab.culpa > 0) aa.culpa = Math.max(aa.culpa, 4); }
        if (ca != null && ca.culpa > 0 && ab != null) ab.culpa = Math.max(ab.culpa, 4); if (cb != null && cb.culpa > 0 && aa != null) aa.culpa = Math.max(aa.culpa, 4);
        if (ca != null) golpeDe(ca, m, B, cb, ab, 1); if (cb != null) golpeDe(cb, m, A, ca, aa, -1);
        if (aa != null) golpeA(aa, m, m.a, B, cb, ab, 1); if (ab != null) golpeA(ab, m, m.b, A, ca, aa, -1);
        // noise and dust
        if (t - tRuido > .04f) { tRuido = t; ruidos = 0; }
        float heavy = m.impulse / 60f; if (sp > 1.6f && ruidos < 5 && (aa == null || aa.estado == Actor.MUNECO) && (ab == null || ab.estado == Actor.MUNECO)) { ruidos++; int s = m.a.surface == 0 || m.a.surface == Cosa.CARNE ? m.b.surface : m.a.surface, s2 = m.a.surface == s ? m.b.surface : m.a.surface; float vol = V.clamp((sp - 1f) * .10f * Math.min(1.4f, .35f + heavy), .05f, 1f); String n = aa != null || ab != null ? (sp > 7 ? "cuerpo2" : "cuerpo") : sonido(s2 == 0 ? s : (s == Cosa.PIEDRA || s == Cosa.TIERRA || s == Cosa.ARENA ? s2 : s)); son(n, V9.set(m.x, m.y, m.z), vol, .85f + az.nextFloat() * .3f); }
        if (sp > 4f && heavy > .25f) { int s = A.type == Body.STATIC ? m.a.surface : m.b.surface; float[] c = polvo(s); fx.polvo(m.x, m.y, m.z, Math.min(1.5f, .35f + sp * .05f * Math.min(1.5f, heavy)), c[0], c[1], c[2]); if ((m.a.surface == Cosa.METAL || m.b.surface == Cosa.METAL) && sp > 5) fx.chispas(m.x, m.y, m.z, 0, 1, 0, (int) Math.min(14, sp), 5); }
    }
    private static final V V9 = new V(), V8 = new V();
    static String sonido(int s) { switch (s) { case Cosa.METAL: return "metal"; case Cosa.CRISTAL: return "tintin"; case Cosa.PIEDRA: return "piedra"; case Cosa.PAJA: case Cosa.TELA: case Cosa.NIEVE: case Cosa.HIERBA: return "blando"; case Cosa.PLASTICO: return "plastico"; case Cosa.TIERRA: case Cosa.ARENA: return "tierra"; default: return "madera"; } }
    static float[] polvo(int s) { switch (s) { case Cosa.ARENA: return new float[]{.80f, .66f, .46f}; case Cosa.NIEVE: return new float[]{.93f, .96f, 1f}; case Cosa.TIERRA: return new float[]{.52f, .40f, .28f}; case Cosa.PAJA: return new float[]{.85f, .72f, .38f}; case Cosa.MADERA: return new float[]{.62f, .50f, .36f}; default: return new float[]{.62f, .60f, .57f}; } }

    /** All the water of a bucket at once. */
    private void derrama(Cosa c) { if (!c.lleno || c.muerta) return; c.lleno = false; rep.cambia(c); c.t.remove(3); V p = c.b.pos(new V()); p.mad(new V(c.b.vx, 0, c.b.vz), .12f); fx.agua(p.x, Math.max(piso(p), p.y - 1), p.z, .7f); son("agua", p, .8f, 1.25f); fuego.apaga(p.x, p.y, p.z, 2.4f, c.culpa > 0); }
    private void golpeDe(final Cosa c, World.Impact m, Body o, Cosa oc, Actor oa, int side) {
        if (c.muerta) return;
        if (c.chapa != null && m.speed > 3.4f && !(oc != null && (oc.escombro && o.mass < 8 || oc.panel != null && m.cede && m.speed < 6))) { final boolean quieto = o.type == Body.STATIC || o.invM == 0; final float om = quieto ? c.b.mass * 3 : oa != null ? 60 : o.mass, k = Math.min(1f, (float) Math.sqrt(om / (c.b.mass * .7f))) * (oc != null && oc.blando ? .15f : 1) * (m.cede ? .45f : 1), sp = m.speed, x = m.x, y = m.y, z = m.z; final V n = new V(side * -m.nx, side * -m.ny, side * -m.nz); final boolean pl = (quieto || om > 500) && !(((side > 0 ? m.b : m.a).type == Shape.CAPSULE) || (side > 0 ? m.b : m.a).hull.radius < .7f); despues(new Runnable() { @Override public void run() { chapa(c, x, y, z, n, sp, k, pl); } }); }
        if (c.lleno && m.speed > 3.2f) despues(new Runnable() { @Override public void run() { derrama(c); } });
        if (c.aguante <= 0 || oc != null && oc.escombro && o.mass < 4) return;
        if (c.panel != null) {
            final float x = m.x, y = m.y, z = m.z, sp = m.speed; if (!c.fijo) { if (sp > c.aguante) despues(new Runnable() { @Override public void run() { if (!c.muerta) rot.choca(c, sp, x, y, z); } }); return; }
            if (!m.cede || oa != null && oa.estado != Actor.MUNECO) return; final World.Impact n = new World.Impact(); n.x = x; n.y = y; n.z = z; n.speed = sp; final Body ob = o; final Cosa co = oc; final Actor ac = oa; despues(new Runnable() { @Override public void run() { rot.atraviesa(c, n, ob, co, ac); } }); return;
        }
        float om = o.type == Body.STATIC || o.invM == 0 ? Math.max(400, c.b.mass) : o.mass; if (oa != null) om = Math.max(om, 45);
        if (oc != null && oc.blando) om *= .3f; golpeCosa(c, m.speed, m.x, m.y, m.z, om);
    }
    /** Metal that bends. The wheels and the springs take the blows from below. */
    private void chapa(Cosa c, float x, float y, float z, V n, float sp, float k, boolean plano) {
        V l = c.b.toLocal(x, y, z, new V()); boolean abajo = c.coche != null && l.y < -.24f && c.b.dir(0, 1, 0, new V()).dot(n) > .7f; if (abajo) k *= .4f; V d = c.b.dir(0, 0, 1, new V()), e = c.b.dir(1, 0, 0, new V()), u = c.b.dir(0, 1, 0, new V()); if (plano && Math.max(Math.abs(d.dot(n)), Math.max(Math.abs(e.dot(n)), Math.abs(u.dot(n)))) < .72f) plano = false; c.chapa.golpe(this, x, y, z, n, sp, k, plano && !abajo, c.culpa > 0);
    }
    /** A blow of a given speed by something of that mass. */
    public void golpeCosa(final Cosa c, float sp, final float x, final float y, final float z, float masa) {
        if (c.muerta || c.aguante <= 0) return;
        float k = c.b.type == Body.STATIC || c.b.mass == 0 ? 1f : Math.min(1.15f, (float) Math.sqrt(masa / Math.max(c.b.mass, .5f))), e = sp * k; if (e < c.aguante * .4f) return; c.dano += Math.max(0, e - c.aguante * .4f);
        if (e > c.aguante || c.dano > c.aguante * 1.7f) { final float f = e; if (c.explosion > 0) { if (c.mecha < 0) c.mecha = .03f + az.nextFloat() * .22f; } else despues(new Runnable() { @Override public void run() { romper(c, x, y, z, f); } }); }
    }

    private void golpeA(final Actor a, World.Impact m, Shape mio, final Body o, final Cosa oc, Actor oa, int side) {
        float sp = m.speed; float suave = o.user instanceof Cosa && ((Cosa) o.user).blando ? .25f : m.cede && oc != null && oc.panel != null ? .5f : oc != null && oc.sup == Cosa.CRISTAL ? .45f : (oc == null && (oa == null) && (side > 0 ? m.b : m.a).surface == Cosa.PAJA ? .25f : 1f);
        if (oc != null && oc.rebote > 0 && (side > 0 ? -m.ny : m.ny) > .5f && sp > 1.2f) { final float up = oc.rebote; final Cosa tr = oc; despues(new Runnable() { @Override public void run() { rebota(a, tr, up); } }); return; }
        if (a.estado == Actor.MUNECO) {
            if (a.mu == null) return; int h = -1; for (int i = 0; i < Esq.N; i++) if (a.mu.b[i] == mio.body) h = i; if (h < 0) return;
            if (a.jugador && suave < 1f && sp > 5.5f) esp.blando(a);
            if (oa != null && sp < 5) return; float d = (sp - 3.2f) * suave * (oc != null && oc.b.dynamic() ? Math.min(1f, oc.b.mass / 25f) : 1f); if (d <= 0) return;
            a.golpes[h] += d; if (!a.jugador) { a.vida -= d * 2.2f; if (gore && a.zom && t - a.tCorte < 2.5f && (a.fuera >> Esq.CABEZA & 1) == 0 && !a.ko) a.vida = Math.max(a.vida, 4); if (a.vida <= 0 && !a.ko) { a.ko = true; esp.fuera(a); } }
            if (d > 4.6f && !a.roto[h] && t - a.tHueso > .12f) { a.roto[h] = true; a.tHueso = t; esp.hueso(a, h, m.x, m.y, m.z); son("crac", V9.set(m.x, m.y, m.z), .9f, .9f + az.nextFloat() * .3f); }
            if (a.jugador && d > 2) { tiembla(Math.min(.6f, d * .07f)); esp.trastazo(d, m.x, m.y, m.z); }
            if (d > 3 && t - a.tQuejido > .5f) { a.tQuejido = t; a.grito = .5f; son("ay", a.pos, .9f, a.voz); }
            if (a.seco && d > 5.5f && !m.cede) sangra(a, m, side);
            if (gore && a.zom && d > 5.2f) { final int hh = h; final float dd = d, vx = mio.body.vx, vy = mio.body.vy, vz = mio.body.vz; despues(new Runnable() { @Override public void run() { cortes.impacto(a, hh, dd, vx, vy, vz, a.culpa > 0); } }); }
            return;
        }
        if (a.estado != Actor.PIE && a.estado != Actor.LEVANTA && a.estado != Actor.TREPA) return;
        // something hit a person who was standing
        float om = o.invM == 0 ? 0 : o.mass; if (oa != null) { if (oa.estado != Actor.MUNECO) return; om = 45; } if (om < 3f) return;
        float ov = (float) Math.sqrt(o.vx * o.vx + o.vy * o.vy + o.vz * o.vz); if (ov < 2.6f || sp < 3.0f) return; float f = Math.min(1.1f, om / 40f + .15f) * suave; if (sp * f < 2.6f) return;
        final float ix = o.vx * f * .8f, iy = Math.max(o.vy * f, 0) + 2.0f + sp * f * .16f, iz = o.vz * f * .8f; final float dano = sp * f * 3, q = sp * Math.min(1, (om + 4) / 22) * suave, alto = m.y - a.pos.y, wx = o.vx, wy = o.vy, wz = o.vz; final Object quien = o.user;
        despues(new Runnable() { @Override public void run() { if (a.estado == Actor.MUNECO || a.estado == Actor.COCHE) return; a.golpea(ix, iy, iz, dano, quien); a.grito = .7f; son("ay", a.pos, .9f, a.voz); if (!a.jugador) esp.atropello(a, oc); if (gore && a.zom) cortes.atropello(a, q, alto, wx, wy, wz, a.culpa > 0); } });
    }
    private void rebota(Actor a, Cosa tr, float up) { if (a.estado == Actor.PIE) { if (a.saltoCd > 0) return; a.cap.wake(); a.cap.vy = up; a.saltoCd = .25f; a.enSuelo = false; a.aire = .1f; a.altoMax = a.pos.y; } else if (a.estado == Actor.MUNECO) { V v = a.mu.velocity(new V()); if (v.y > 1) return; a.mu.push(0, up * .85f - v.y, 0); } son("muelle", a.pos, .9f, 1f); if (a.jugador) esp.suma("rebote", "¡Boing!", 40, a.pos); for (Trozo t : tr.t) if (t.y > .1f) t.y = .17f; }
    /** Stage blood: small red marks, only if it is switched on. */
    public boolean sangre = true;
    /** Limbs that come off and blood by the bucket: only in the plague of the valley, and only for whoever has asked for it. */
    public boolean gore; void ponGore(boolean si) { gore = si; if (!si) { cortes.limpia(); if (inf != null) inf.cose(); } } final Cortes cortes = new Cortes(this);
    /** The take is over: nobody fights any more. */
    public boolean paz;
    private void sangra(Actor a, World.Impact m, int side) {
        if (!sangre || a.tipo.equals("marciano") || a.tipo.equals("caballero")) return; float nx = side > 0 ? -m.nx : m.nx, ny = side > 0 ? -m.ny : m.ny, nz = side > 0 ? -m.nz : m.nz; Body o = side > 0 ? m.b.body : m.a.body;
        for (int i = 0; i < 9; i++) fx.put(Chispas.GOTA, m.x, m.y, m.z, fx.rnd(2f) + nx, fx.rnd(1f, 3f), fx.rnd(2f) + nz, fx.rnd(.4f, .8f), .03f, .02f).col(.45f, .015f, .01f, 1f).fis(-13, .4f, 0).luz(.7f, 0, .02f);
        if (o.type == Body.STATIC) fx.mark(Chispas.SALPICA + az.nextInt(4), m.x, m.y, m.z, nx, ny, nz, .25f + az.nextFloat() * .3f, az.nextFloat() * 6, 1, 1, .30f, .008f, .006f, .85f, 40, 0);
    }

    // ---------------------------------------------------------------------------- breaking things ----

    public void romper(Cosa c, float x, float y, float z, float fuerza) {
        if (c.muerta) return; if (c.panel != null) { if (c.fijo) rot.explosion(c, x, y, z, fuerza * .08f); else rot.choca(c, 6 + fuerza, x, y, z); return; } if (c.id.equals("poste")) { rot.parte(c, x, y, z, fuerza); return; } Body b = c.b; V v = new V(b.vx, b.vy, b.vz); boolean mia = c.culpa > 0; esp.roto(c, mia); Shape s0 = b.shapes.get(0); float hx = .2f, hy = .2f, hz = .2f; if (s0.type == Shape.HULL && s0.hull.hx > 0) { hx = s0.hull.hx; hy = s0.hull.hy; hz = s0.hull.hz; } else if (s0.type == Shape.HULL) { hx = hz = s0.hull.radius * .6f; hy = alto(s0.hull); } else hx = hy = hz = s0.r;
        for (Shape s : b.shapes) if (s.type == Shape.HULL && s.hull.hx > 0) { hx = Math.max(hx, s.hull.hx); hy = Math.max(hy, s.hull.hy); hz = Math.max(hz, s.hull.hz); }
        Q q = b.rot(new Q()); V p = b.pos(new V()); w.wakeTouching(b); quita(c); Trozo base = c.t.get(0);
        if (c.id.equals("farol")) fuego.charco(p.x, p.y, p.z, mia);
        if (c.sup == Cosa.CRISTAL && c.id.equals("cristal")) { cristales(p, q, hx, hy, x, y, z, v, base, c.culpa); return; }
        if (c.id.equals("antidoto")) { fx.trozos(Chispas.CRISTAL, p.x, p.y, p.z, 14, 2.5f, .035f, .5f, 1f, .6f, p.y - .3f); son("cristal", p, .7f, 1.5f); son("apaga", p, .5f, 1.3f); peste().nube(p, mia); return; }
        if (c.sup == Cosa.CRISTAL) { fx.trozos(Chispas.CRISTAL, p.x, p.y, p.z, 12, 2.5f, .035f, base.r + .2f, base.g + .2f, base.b + .2f, p.y - .3f); son("cristal", p, .5f, 1.4f); return; }
        if (c.id.equals("sandia")) { fx.trozos(Chispas.ASTILLA, p.x, p.y, p.z, 16, 3f, .06f, .75f, .05f, .05f, p.y - .3f); fx.mark(Chispas.SALPICA + az.nextInt(4), p.x, piso(p), p.z, 0, 1, 0, .5f, az.nextFloat() * 6, 1, 1, .5f, .03f, .02f, .9f, 30, 0); son("blando", p, 1f, .7f); return; }
        if (c.sup == Cosa.NIEVE) { float k = c.b.mass > 60 ? 1.5f : c.b.mass > 8 ? 1f : .5f; for (int i = 0; i < 3; i++) fx.polvo(p.x + fx.rnd(.3f * k), p.y + fx.rnd(.3f * k), p.z + fx.rnd(.3f * k), 1.3f * k, .93f, .96f, 1f); fx.trozos(Chispas.HUMO, p.x, p.y, p.z, (int) (14 * k), 3f, .05f, .9f, .94f, 1f, p.y - 1); son("nieve", p, .5f + .3f * k, 1.3f - .3f * k); return; }
        if (c.sup == Cosa.PAJA) { fx.trozos(Chispas.PAJA, p.x, p.y, p.z, 40, 3f, .12f, .85f, .68f, .28f, p.y - .4f); fx.polvo(p.x, p.y, p.z, 1.4f, .85f, .72f, .38f); son("blando", p, 1f, 1f); return; }
        if (c.sup == Cosa.TELA) { fx.trozos(Chispas.PAPEL, p.x, p.y, p.z, 10, 2f, .06f, .7f, .55f, .35f, p.y - .3f); return; }
        if (c.sup == Cosa.PIEDRA) { fx.polvo(p.x, p.y, p.z, 1f, .6f, .5f, .42f); for (int i = 0; i < 6; i++) escombro(Mallas.PENA, p, q, az.nextFloat() * .2f - .1f, az.nextFloat() * .2f - .1f, az.nextFloat() * .2f - .1f, .07f, .06f, .06f, base, v, x, y, z, 2f, Cosa.PIEDRA, c.culpa); son("piedra", p, .9f, 1.3f); return; }
        if (c.coche != null) { Carroceria r = new Carroceria(c); for (int i = 0; i < c.coche.n; i++) r.rueda(this, i, false); }
        rot.madera(c, p, q, v, x, y, z, fuerza); if (c.id.equals("deposito")) { for (int i = 0; i < 4; i++) fx.agua(p.x + (az.nextFloat() - .5f) * 3, Math.max(piso(p), p.y - 4.5f) + .1f, p.z + (az.nextFloat() - .5f) * 3, 2.2f); fx.agua(p.x, p.y, p.z, 2.4f); son("agua", p, 1f, .7f); fuego.apaga(p.x, Math.max(piso(p), p.y - 4.5f) + 1, p.z, 8, mia); }
        fx.trozos(Chispas.ASTILLA, p.x, p.y, p.z, 14, 3.5f, .07f, .75f * base.r, .55f * base.g, .34f * base.b, p.y - hy); fx.polvo(p.x, p.y, p.z, .9f, .62f, .5f, .36f); son("romper", p, V.clamp(.4f + hx * hy * 2, .4f, 1f), .9f + az.nextFloat() * .25f); if (c.id.equals("piano")) son("piano", p, 1f, 1f);
    }
    float piso(V p) { World.Hit h = w.ray(p.x, p.y + .2f, p.z, 0, -1, 0, 6, Atrezo.C_FIJO, null); return h == null ? -50 : h.y; }

    /** One loose bit of rubble. */
    private void escombro(Mesh m, V p, Q q, float lx, float ly, float lz, float sx, float sy, float sz, Trozo base, V v, float x, float y, float z, float sp, int sup, float culpa) {
        Shape s = m == Mallas.CAJA ? Shape.box(sx, sy, sz) : Shape.sphere(sx); s.bits(Atrezo.C_ESCOMBRO, Atrezo.C_FIJO | Atrezo.C_COSA | Atrezo.C_COCHE).mat(.6f, .15f, sup == Cosa.PIEDRA ? 900 : 350).surf(sup); Body b = new Body().add(s); Cosa c = new Cosa("escombro", b); c.sup = sup; c.escombro = true; c.agarrable = false; c.vida = 7 + az.nextFloat() * 6; c.culpa = culpa * .5f;
        Trozo t = base.copy(); t.m = m; t.x = t.y = t.z = 0; t.q.id(); t.sx = sx; t.sy = sy; t.sz = sz; t.bev = .004f; t.seed = az.nextFloat() * 9; t.glass = false; if (sup == Cosa.MADERA && t.mat != Mat.TABLA) t.mat = Mat.MADERA; c.add(t);
        V o = q.rot(lx, ly, lz, new V()).add(p); b.at(o).turn(new Q().mul(q, new Q().euler(az.nextFloat() * .6f - .3f, az.nextFloat() * .6f - .3f, az.nextFloat() * .6f - .3f)).norm()); b.build();
        float dx = o.x - x, dy = o.y - y + .15f, dz = o.z - z, d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + .15f; b.vx = v.x * .6f + dx / d * sp + az.nextFloat() - .5f; b.vy = v.y * .5f + dy / d * sp + 1f; b.vz = v.z * .6f + dz / d * sp + az.nextFloat() - .5f; b.wx = az.nextFloat() * 14 - 7; b.wy = az.nextFloat() * 14 - 7; b.wz = az.nextFloat() * 14 - 7; w.add(b); cosas.add(c);
    }
    /** A pane flies apart from the point of impact. */
    private void cristales(V p, Q q, float hx, float hy, float x, float y, float z, V v, Trozo base, float culpa) {
        V l = q.unrot(new V(x - p.x, y - p.y, z - p.z), new V()); V f = new V(); int nx = Math.max(2, Math.min(6, (int) (hx * 2 / .42f))), ny = Math.max(2, Math.min(5, (int) (hy * 2 / .42f)));
        Actor a = yo; V pv = a != null && a.centro(new V()).dist(p) < 3 ? a.vel : v;
        for (int i = 0; i < nx; i++) for (int j = 0; j < ny; j++) {
            float cx = -hx + (i + .5f) * 2 * hx / nx, cy = -hy + (j + .5f) * 2 * hy / ny, sx = hx / nx * (.75f + az.nextFloat() * .3f), sy = hy / ny * (.75f + az.nextFloat() * .3f);
            Body b = new Body().add(Shape.box(sx * .8f, sy * .8f, .012f).bits(Atrezo.C_ESCOMBRO, Atrezo.C_FIJO).mat(.4f, .1f, 900).surf(Cosa.CRISTAL)); Cosa c = new Cosa("escombro", b); c.sup = Cosa.CRISTAL; c.escombro = true; c.agarrable = false; c.vida = 3.5f + az.nextFloat() * 4;
            Trozo t = base.copy(); t.m = Mallas.PINCHO; t.sx = sx * 1.25f; t.sy = sy * 1.2f; t.sz = .010f; t.a = Math.max(base.glass ? base.a : 0, .22f); t.glass = true; t.glow = 0; t.q.axis(0, 0, 1, az.nextFloat() * 6.28f); t.y = -sy * .2f; c.add(t);
            q.rot(cx, cy, 0, f).add(p); b.at(f).turn(q); b.build(); float d = (float) Math.hypot(cx - l.x, cy - l.y), k = 3.2f / (1 + d * 1.5f); V n = q.rot((cx - l.x) * k, (cy - l.y) * k, 0, new V()); b.vx = n.x + pv.x * .55f * (1 / (1 + d)) + az.nextFloat() - .5f; b.vy = n.y + pv.y * .3f + .5f; b.vz = n.z + pv.z * .55f * (1 / (1 + d)) + az.nextFloat() - .5f; b.wx = az.nextFloat() * 10 - 5; b.wy = az.nextFloat() * 10 - 5; b.wz = az.nextFloat() * 10 - 5; w.add(b); cosas.add(c);
        }
        for (int i = 0; i < 46 * fx.amount; i++) { q.rot((az.nextFloat() * 2 - 1) * hx, (az.nextFloat() * 2 - 1) * hy, 0, f).add(p); fx.put(Chispas.CRISTAL, f.x, f.y, f.z, pv.x * .4f + fx.rnd(2.2f), pv.y * .2f + fx.rnd(-.5f, 2.5f), pv.z * .4f + fx.rnd(2.2f), fx.rnd(.8f, 1.8f), fx.rnd(.02f, .06f), .02f).col(1.1f, 1.4f, 1.5f, .75f).fis(-13, .3f, fx.rnd(12)).luz(.5f, .35f, 0); }
        son("cristal", p, 1f, .9f + az.nextFloat() * .2f);
    }

    private void revienta(final Cosa c) { V p = c.b.pos(new V()); boolean mia = c.culpa > 0; esp.roto(c, mia); quita(c); explota(p.x, p.y, p.z, c.explosion, mia); }
    public void explota(float x, float y, float z, float k, boolean mia) {
        fx.explosion(x, y, z, k); V p = new V(x, y, z); son("explosion", p, 1f, .9f + az.nextFloat() * .2f); float dy = yo != null ? yo.centro(new V()).dist(p) : 30; tiembla(V.clamp(1.4f - dy * .05f, .1f, 1f) * k); esp.explosion(p, mia);
        float gy = piso(p); if (y - gy < 1.5f) fx.mark(Chispas.QUEMA + az.nextInt(2), x, gy, z, 0, 1, 0, 2.2f * k, az.nextFloat() * 6, 1, 1, .02f, .018f, .016f, .85f, 0, 0);
        float R = 5.4f * k; ArrayList<Body> near = w.near(x, y, z, R, new ArrayList<Body>()); ArrayList<Actor> hechos = new ArrayList<>();
        for (Body b : near) {
            float dx = b.px - x, dyy = b.py - y + .35f, dz = b.pz - z, d = (float) Math.sqrt(dx * dx + dyy * dyy + dz * dz) + .01f, f = V.clamp(1 - d / (R + .6f), 0, 1); if (f <= 0 || b.removed) continue; dx /= d; dyy /= d; dz /= d;
            if (b.user instanceof Actor) { Actor a = (Actor) b.user; if (mia && !a.jugador) a.culpa = 6; if (hechos.contains(a)) continue; hechos.add(a); float s = 15f * f + 3; if (!a.jugador) esp.volado(a, mia); a.golpea(dx * s, Math.max(dyy, .25f) * s + 3.5f * f, dz * s, 45 * f * k, this); a.mu.spin(az.nextFloat() * 8 - 4, 0, az.nextFloat() * 8 - 4); if (a.mu != null) for (int i : new int[]{1, 0, 2}) a.golpes[i] += 5 * f; if (gore && a.zom) cortes.bomba(a, dx, dyy, dz, f, mia); continue; }
            if (!(b.user instanceof Cosa)) continue; Cosa c = (Cosa) b.user; if (c.muerta) continue; if (mia) c.culpa = 6;
            if (c.explosion > 0) { if (c.mecha < 0 || c.mecha > .4f) c.mecha = .08f + d * .05f + az.nextFloat() * .1f; } else if (c.aguante > 0 && f > .3f && !c.escombro && !c.id.equals("bolon")) { romper(c, x, y, z, 12 * f); continue; } else if (c.sup == Cosa.MADERA && f > .15f && c.fuego <= 0 && !c.escombro && az.nextInt(3) == 0) fuego.tuesta(c, 2, mia);
            if (c.chapa != null && f > .12f) { c.chapa.bomba(this, x, y, z, Math.min(1.3f, f * k)); if (c.muerta) continue; }
            float s = Math.min(26f, 900f * k * f / (b.mass + 25)); b.wake(); b.vx += dx * s; b.vy += Math.max(dyy, .3f) * s; b.vz += dz * s; b.wx += az.nextFloat() * 8 - 4; b.wz += az.nextFloat() * 8 - 4;
        }
        for (Body b : w.nearStatic(x, y, z, R * .8f, new ArrayList<Body>())) if (b.user instanceof Cosa) { Cosa c = (Cosa) b.user; if (mia) c.culpa = 6; if (c.panel != null) rot.explosion(c, x, y, z, k); else if (c.aguante > 0 && c.explosion <= 0) romper(c, x, y, z, 10); }
        rot.explosionAdornos(x, y, z, R * .5f); fuego.explosion(x, y, z, k, mia);
    }

    // ----------------------------------------------------------------------------- things people do ----

    void pisada(Actor a, float v, Body on) { int s = on.shapes.get(0).surface; son(s == Cosa.MADERA ? "paso_m" : (s == Cosa.METAL ? "paso_h" : (s == Cosa.NIEVE ? "paso_n" : s == Cosa.ARENA || s == Cosa.TIERRA || s == Cosa.HIERBA ? "paso_a" : "paso")), a.pos, (a.jugador ? .32f : .16f) * Math.min(1, v / 5), .9f + AZV.nextFloat() * .2f); if (v > 4 && (s == Cosa.ARENA || s == Cosa.TIERRA)) { float[] c = polvo(s); fx.polvo(a.pos.x, a.pos.y + .05f, a.pos.z, .28f, c[0], c[1], c[2]); } }
    void aterrizaje(Actor a, float h, float aire) { if (h > .5f) { son("caida", a.pos, Math.min(1, .3f + h * .2f), 1f); fx.polvo(a.pos.x, a.pos.y + .05f, a.pos.z, .5f + h * .1f, .65f, .58f, .48f); } if (a.jugador) esp.salto(h, aire, a.pos); }
    void volteretas(Actor a, float n) { if (a.jugador) esp.giros(n, a.pos); }
    void enPie(Actor a) { if (a.jugador) esp.enPie(a); }
    void punos(Actor a) { esp.suma("golpes", "¡Tortazo!", 90, a.pos); }
    void sacaAgua(Actor a) { V e = new V(entrada); if (!a.jugador) { a.ko = true; return; } a.mu.stop(); a.mu = null; a.cap.at(e.x, e.y + Actor.ALTO, e.z); a.cap.setVel(0, 0, 0); a.cap.asleep = false; w.add(a.cap); a.pos.set(e); a.vel.set(0, 0, 0); a.estado = Actor.PIE; a.yaw = a.quiereYaw = entradaYaw; a.altoMax = e.y; a.enSuelo = true; }
    void fuera(Actor a) { if (a.estado == Actor.MUNECO) sacaAgua(a); else { a.cap.teleport(entrada.x, entrada.y + Actor.ALTO, entrada.z); a.cap.setVel(0, 0, 0); a.altoMax = entrada.y; } }

    /** What the player could use right now: a car, a cannon... */
    public Cosa usable(Actor a) { Cosa best = null; float bd = 2.7f; V p = new V(); for (Cosa c : cosas) { if (c.muerta || c.dentro != null || (c.canon == null && (c.coche == null || c.coche.power <= 0))) continue; float d = c.b.pos(p).dist(a.centro(new V())) - (c.coche != null ? .8f : 0); if (d < bd) { bd = d; best = c; } } return best; }
    public void sube(Actor a, Cosa c) {
        if (a.estado != Actor.PIE || c.dentro != null) return; a.suelta(false); w.remove(a.cap); c.dentro = a; a.coche = c; c.culpa = 99999; a.tEstado = 0;
        if (c.canon != null) { a.estado = Actor.CANON; son("tuerca", a.pos, 1, 1); } else { a.estado = Actor.COCHE; c.b.wake(); son("puerta", a.pos, 1, 1); esp.suma("sube", "", 0, a.pos); }
    }
    public void baja(Actor a) {
        Cosa c = a.coche; if (c == null) return; c.dentro = null; a.coche = null; c.culpa = 6; if (c.coche != null) { c.coche.throttle = 0; c.coche.steer = 0; c.coche.handbrake = false; }
        V p = new V(); float[][] lados = {{-1.6f, 0}, {1.6f, 0}, {0, 2.8f}, {0, -2.8f}}; for (float[] l : lados) { c.b.toWorld(l[0], .3f, l[1], p); World.Hit h = w.ray(p.x, p.y + 1f, p.z, 0, -1, 0, 4, Atrezo.C_FIJO | Atrezo.C_COSA, a); if (h == null || h.t < .3f) continue; if (w.ray(h.x, h.y + .2f, h.z, 0, 1, 0, 1.6f, -1, a) != null) continue; p.set(h.x, h.y, h.z); break; }
        a.cap.at(p.x, p.y + Actor.ALTO, p.z); a.cap.asleep = false; a.cap.vx = c.b.vx * .5f; a.cap.vy = 0; a.cap.vz = c.b.vz * .5f; w.add(a.cap); a.pos.set(p); a.estado = Actor.PIE; a.tEstado = 0; a.altoMax = p.y; a.aire = 0; if (c.coche != null) { a.yaw = a.quiereYaw = c.b.rot(new Q()).yaw(); son("puerta", a.pos, 1, .9f); }
    }
    /** Out of a moving car and into the air. */
    public void salta(Actor a) { Cosa c = a.coche; if (c == null) return; if (c.chapa != null) c.chapa.abre(this, "puerta"); float vx = c.b.vx, vy = c.b.vy, vz = c.b.vz; V up = c.b.dir(0, 1, 0, new V()); c.dentro = null; a.coche = null; c.culpa = 8; if (c.coche != null) { c.coche.throttle = 0; c.coche.steer = 0; } a.vel.set(vx, vy, vz); a.estado = Actor.PIE; a.pos.y += 1.1f; for (int i = 0; i < Esq.N; i++) a.pose.pos[i].y += 1.0f; a.altoMax = a.pos.y; a.cae(up.x * 5 + vx * .1f, up.y * 5 + 2, up.z * 5 + vz * .1f, 0, 0, 0); esp.suma("eyecta", "¡Fuera del coche!", 150, a.pos); }
    public void dispara(Actor a) {
        Cosa c = a.coche; if (c == null || c.canon == null) return; Q q = c.b.rot(new Q()), e = new Q().mul(q, new Q().euler(c.canon.pitch - 1.5708f, c.canon.yaw, 0)); V d = e.rot(0, 1, 0, new V()), m = new V(c.b.px, c.b.py + .55f, c.b.pz).mad(d, 2.0f); c.dentro = null; c.canon.espera = 1; a.coche = null; float f = c.canon.fuerza;
        a.pose.placeAt(m, e); a.pos.set(m.x, m.y - .9f, m.z); a.altoMax = a.pos.y; a.cae(d.x * f, d.y * f, d.z * f, 0, 0, 0); a.mu.spin(-d.z * 1.2f, 0, d.x * 1.2f); fx.explosion(m.x, m.y, m.z, .45f); fx.confeti(m.x + d.x, m.y + d.y, m.z + d.z, 70); son("canon", m, 1, 1); tiembla(.7f); esp.suma("canon", "¡Bala humana!", 200, m);
    }

    // ------------------------------------------------------------------------------------- drawing ----

    public void dibuja(float dt, float k) {
        r.statics = fijo; r.env = env; r.begin(); w.water = env.water;
        float lx = r.cam.pos.x, lz = r.cam.pos.z; for (int i = 0; i < cosas.size(); i++) { Cosa c = cosas.get(i); if (c.muerta) continue; if (abierto && lejos(c, lx, lz)) continue; if (c.sala == null || !c.tapada(r.cam.pos, c.b.px, c.b.pz)) c.draw(r.dyn, r.glass, k); if (c.luzRadio > 0) { V p = c.b.toWorld(0, c.luzY, 0, V9); r.light(p.x, p.y, p.z, c.luzRadio, c.luzR, c.luzG, c.luzB); } if (c.dentro != null && c.coche != null && env.stars > 0) { V p = c.b.toWorld(0, .3f, -4.5f, V9); r.light(p.x, p.y, p.z, 8, 5, 4.6f, 3.6f); } }
        for (int i = 0; i < actores.size(); i++) { Actor a = actores.get(i); a.anima(dt, k); r.chars.add(a.dib); if (a.fuera != 0 && a.mengua >= 1) Cortes.munones(a.dib, r.dyn, r.cam.pos); }
        for (int i = 0; i < vivos.size(); i++) vivos.get(i).dibuja(r.dyn, r.glass); if (inf != null) inf.dibuja(r.dyn, k); cortes.dibuja(k);
        luces();
    }
    /** In the open, small things are not worth drawing from far away. */
    private static boolean lejos(Cosa c, float x, float z) { float dx = c.b.px - x, dz = c.b.pz - z, d = dx * dx + dz * dz; return d > 45 * 45 && c.panel == null && c.coche == null && !c.id.equals("farola") && !c.id.equals("poste") && d > (c.b.mass > 25 || c.fijo ? 95 * 95 : 45 * 45); }
    void luces() {
        for (float[] l : luces) { if (abierto && Math.abs(l[0] - r.cam.pos.x) + Math.abs(l[2] - r.cam.pos.z) > 70) continue; float f = l[7] > 0 ? 1 - l[7] * (.5f + .5f * (float) Math.sin(t * 23 + l[0]) * (float) Math.sin(t * 9.1f + l[2])) : 1; r.light(l[0], l[1], l[2], l[3], l[4] * f, l[5] * f, l[6] * f); }
    }
}
