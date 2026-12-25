package juego;

import wallop.math.V;

/** Lets the tests reach inside the game. */
public final class Puente {
    public static void rueda(Juego j, Peliculas.Escena e) { j.rueda(e); }
    // breaking things in a bare set (test/Rompe.java)
    public static Actor estrella(Plato p, float x, float y, float z) { Actor a = new Actor(p, "trasto", x, y, z, 0); a.jugador = true; p.actores.add(a); p.yo = a; return a; }
    public static void lanza(Actor a, float vx, float vy, float vz) { a.cae(vx, vy, vz, 0, 0, 0); }
    public static void explota(Plato p, float x, float y, float z, float k) { p.explota(x, y, z, k, true); }
    public static String cuenta(Plato p) { int m = 0, a = 0, e = 0, r = 0; for (Cosa c : p.cosas) { if (c.panel != null && c.fijo) m++; if (c.cuelga != null) a++; if (c.escombro) e++; if (c.id.equals("resto")) r++; } return m + " paredes, " + a + " adornos, " + e + " escombros, " + r + " restos grandes, " + p.cosas.size() + " cosas, " + Geo.cuantas() + " formas"; }
    public static Cosa coche(Plato p, String id, int n) { for (Cosa c : p.cosas) if (c.id.equals(id) && n-- == 0) return c; return null; }
    public static void graba(Plato p) { p.rep.monta = true; p.esp.activo = true; }
    public static void repite(Plato p, float t, wallop.gfx.Renderer r) { p.rep.empieza(p, t - .02f); p.rep.dibuja(p, t, r); p.rep.acaba(); }
    /** The same, but having seen the second and a half before it: fire needs its time. */
    public static void corre(Plato p, float t, wallop.gfx.Renderer r) { p.rep.empieza(p, t - 1.6f); for (float s = t - 1.6f; s < t; s += 1 / 30f) { p.rep.dibuja(p, s, r); p.fx.update(1 / 30f); } p.rep.dibuja(p, t, r); p.rep.acaba(); }
    public static void corre(Toma t, int i, Plato p, float s, wallop.gfx.Renderer r) { Toma.Corte c = t.cortes.get(i); s = Math.max(.1f, Math.min(c.dur - .05f, s)); p.fx.clear(); c.empieza(Math.max(0, s - 1.6f)); for (float u = Math.max(0, s - 1.6f); u < s; u += 1 / 30f) { c.dibuja(p, u, r, null, 0); p.fx.update(1 / 30f); } c.dibuja(p, s, r, null, 0); }
    /** The best moment of the take, packed and opened again as from a film can. */
    public static Toma lata(Plato p) throws Exception { Toma t = new Toma(); t.esc = "oe1"; t.cortes.addAll(p.rep.acabada(p)); byte[] b = t.empaqueta(); System.out.println("  lata: " + b.length / 1024 + " KB, " + t.cortes.size() + " cortes"); return Toma.lee(b); }
    public static float cuando(Toma t, int i) { return t.cortes.get(i).cuando; } public static float dura(Toma t, int i) { return t.cortes.get(i).dur; }
    public static void ve(Toma t, int i, Plato p, float s, wallop.gfx.Renderer r) { Toma.Corte c = t.cortes.get(i); c.empieza(s - .02f); c.dibuja(p, s, r, null, 0); }
    public static void vieja(Toma t, int i) { t.cortes.get(i).vieja = true; t.cortes.get(i).objetos.clear(); }
    public static String chapa(Cosa c) { StringBuilder s = new StringBuilder("daño " + String.format(java.util.Locale.ROOT, "%.2f", c.chapa.total)); for (Carroceria.Parte p : c.chapa.partes) s.append(p.fuera ? " -" : p.suelta ? " ~" : " +").append(p.id); if (c.coche != null) for (boolean b : c.coche.falta) s.append(b ? " x" : " o"); return s.toString(); }
    public static void lanza(Cosa c, float x, float y, float z, float yaw, float v) { wallop.math.V d = new wallop.math.Q().axis(0, 1, 0, yaw).rot(0, 0, -1, new wallop.math.V()); c.b.at(x, y, z).turn(new wallop.math.Q().axis(0, 1, 0, yaw)); c.b.teleport(x, y, z); c.b.setVel(d.x * v, 0, d.z * v); c.culpa = 99; }
    /** Puts something in the free set as the catalogue does; returns how many things there are. */
    public static int pon(Juego j, String id) { j.catalogo = true; j.cuadro(1 / 60f); boolean b = j.pon(id, false); j.catalogo = false; return b ? j.pl.cosas.size() : -1; }
    public static int borra(Juego j) { j.catalogo = true; j.cuadro(1 / 60f); j.borra(); j.catalogo = false; j.cuadro(1 / 60f); return j.pl.cosas.size(); }
    public static void catalogo(Juego j, boolean s) { j.catalogo = s; }
    /** Cells of the walls that hang in the air, held by nothing: there must be none once things have settled. */
    public static int vuelan(Plato p) { return p.rot.vuelan(); }
    /** How far above the floor everybody has their feet; the star first. */
    public static float[] alturas(Juego j) { java.util.ArrayList<Actor> l = new java.util.ArrayList<>(j.pl.actores); l.remove(j.pl.yo); l.add(0, j.pl.yo); float[] h = new float[l.size()]; for (int i = 0; i < h.length; i++) { Actor a = l.get(i); wallop.phys.World.Hit q = j.pl.w.ray(a.pos.x, a.pos.y + .9f, a.pos.z, 0, -1, 0, 9, Atrezo.C_FIJO | Atrezo.C_COSA, a); h[i] = q == null || a.estado != Actor.PIE ? 0 : a.pos.y - q.y; } return h; }
    public static void azar(Juego j, long n) { j.pl.az.setSeed(n * 7919); int k = 0; for (Actor a : j.pl.actores) a.az.setSeed(n * 104729 + k++); }
    public static void empieza(Juego j, Peliculas.Escena e) { j.rueda(e); for (int i = 0; i < 40 && j.estado != Juego.CLAQUETA; i++) j.cuadro(1 / 30f); j.accion(); j.cuadro(1 / 60f); }
    public static void libre(Juego j, Peliculas.Pelicula p) { j.libre(p); }
    public static void ciego(Juego j, boolean c) { j.ciego = c; }
    /** The star lets itself fall where it stands. */
    public static void suelta(Juego j) { j.in.echa(wallop.Entrada.TECLA, wallop.Entrada.K_TRAS, 0, 0); j.cuadro(1 / 60f); j.in.echa(wallop.Entrada.SUELTA, wallop.Entrada.K_TRAS, 0, 0); }
    /** The buttons work but the set is not drawn. */
    public static void soloUi(Juego j, boolean s) { j.soloUi = s; }
    public static void corten(Juego j) { if (j.estado == Juego.RODANDO) j.corten(); }
    public static String frase(Juego j) { return j.frase; }
    public static void va(Juego j, int e) { j.va(e); }
    public static void escenas(Juego j, Peliculas.Pelicula p) { j.peli = p; j.va(Juego.ESCENAS); }
    public static void pelis(Juego j) { j.va(Juego.PELIS); }
    public static void alEstreno(Juego j) { j.alEstreno(); }
    public static void estrena(Juego j) { j.estrena(); }
    public static void ver(Juego j, Peliculas.Pelicula p) { j.ver(p); }
    public static void directores(Juego j) { j.directores(); for (int i = 0; i < 9 && j.estado != Juego.DIRECTORES; i++) j.cuadro(1 / 30f); }
    /** Presses a button of the screen by its name: finds where it was drawn. */
    public static boolean pulsa(Juego j, String id) { boolean c = j.ciego; j.ciego = false; Pantallas.busco = id; Pantallas.hallado = null; j.cuadro(1 / 60f); float[] q = Pantallas.hallado; Pantallas.busco = null; if (q == null) { j.ciego = c; return false; } float s = j.ui.s; j.in.echa(wallop.Entrada.ABAJO, 0, q[0] * s, q[1] * s); j.cuadro(1 / 60f); j.in.echa(wallop.Entrada.ARRIBA, 0, q[0] * s, q[1] * s); j.cuadro(1 / 60f); j.ciego = c; return true; }
    public static void vestuario(Juego j, int pest) { j.vestuario(); j.enfoca(pest); }
    public static void cartel(Juego j, String f) throws Exception { java.nio.file.Files.write(new java.io.File(f).toPath(), wallop.Png.escribe(j.afiche.puntos, Afiche.W, Afiche.H)); }
    public static void cartel(Juego j, int foto, int estilo, String titulo) { j.estreno.foto = foto; j.estreno.estilo = estilo; if (titulo != null) j.estreno.titulo = titulo; j.pintaCartel(); }
    /** 1 when the star is in the picture of the film, 0 when not, -1 in the titles. */
    public static int seVe(Juego j) { return j.cine.parte().tipo != Proyector.TOMA ? -1 : j.cine.seVe() ? 1 : 0; }
    public static float metros(Juego j) { return j.cine.metros(); }
    public static String montaje(Juego j) { StringBuilder s = new StringBuilder(); for (Proyector.Parte p : j.cine.partes) s.append(String.format(java.util.Locale.ROOT, "%s%s %.1f", s.length() > 0 ? " | " : "", new String[]{"logo", "titulo", "rotulo", "toma", "fin", "creditos"}[p.tipo] + (p.tipo == 3 ? "" + p.cam : ""), p.dur)); return s.toString(); }
    public static String critica(Juego j) { Estreno e = j.estreno; StringBuilder s = new StringBuilder(e.titulo + ": tomate " + e.tomate + ", critica " + e.critica + ", publico " + e.publico + ", taquilla " + e.taquilla + ", premios " + e.premios + "\n  consenso: " + e.consenso + "\n  dice: " + e.dice); for (Estreno.Resena r : e.resenas) s.append("\n  ").append(r.nota).append(" ").append(r.medio).append(": ").append(r.texto); return s.toString(); }
    public static String di(Juego j) { Actor y = j.pl.yo; StringBuilder s = new StringBuilder(); s.append(String.format(java.util.Locale.ROOT, "pos %.1f %.1f %.1f yaw %.2f act %d puntos %d serie %dx%d", y.pos.x, y.pos.y, y.pos.z, y.yaw, y.estado, j.pl.esp.total, j.pl.esp.serie, j.pl.esp.mult)); if (j.esc != null) for (Peliculas.Meta m : j.esc.metas) s.append(" | ").append(m.txt).append(" ").append(j.pl.esp.vale(m.clave)).append("/").append(m.n); return s.toString(); }
    public static void escena(Juego j, int p, int e) { j.rueda(Peliculas.TODAS[p].escenas[e]); }
    public static String sitio(Juego j) { return j.esc != null ? j.esc.id : j.pl == null ? "-" : "libre " + j.set() + (j.pl.inf != null ? " " + j.pl.actores.size() : ""); }
    public static void valle(Juego j, boolean peste) { j.valle(peste); }
    public static void libre(Juego j, int p) { j.libre(Peliculas.TODAS[p]); }
    /** Everything unlocked. */
    public static void todo(Juego j) { for (Peliculas.Pelicula p : Peliculas.TODAS) for (Peliculas.Escena e : p.escenas) for (int i = 0; i < 3; i++) j.g.metaHecha(e.id, i); }
    /** Opens a can and walks through it as the film does. */
    public static boolean abre(java.io.File f) { Toma t = Toma.abre(f); if (t == null) return false; V a = new V(), b = new V(), c = new V(); for (Toma.Corte q : t.cortes) for (float s = 0; s <= q.dur && s < 60; s += .5f) { q.donde(s, a); q.cabeza(s, b, c); q.motor(s); q.cegado(s, a); q.estorba(s, a, b); } return true; }
    public static boolean lee(String peli) { return Estreno.lee(peli) != null; }
    /** The can of a scene, as if it had just been filmed. */
    public static void llena(Juego j, String esc) { j.g.lata(esc, 100); }
    /** Goes to one of the rooms of the studio: 0 wardrobe, 1 directors, 2 scenes, 3 premiere, 4 releases it, 5 sees it again, 6 reviews. */
    public static void estudio(Juego j, int que, int peli) {
        if (j.estado == Juego.MONTANDO || j.estado == Juego.CARGA) return; j.peli = Peliculas.TODAS[peli];
        switch (que) { case 0: j.vestuario(); break; case 1: j.directores(); break; case 2: j.va(Juego.ESCENAS); break; case 3: j.alEstreno(); break; case 4: j.alEstreno(); for (int i = 0; i < 9 && j.estado == Juego.MONTANDO; i++) j.cuadro(1 / 30f); if (j.estado == Juego.CARTEL) { j.cuadro(1 / 30f); j.estrena(); } break; case 5: j.ver(j.peli); break; default: if (j.g.estrenada(j.peli.id)) j.ficha(j.peli); }
    }
    /** What is wrong with the world, or null. */
    public static String sano(Juego j) {
        if (j.pl == null) return null; for (wallop.phys.Body b : j.pl.w.bodies) { float s = b.px + b.py + b.pz + b.vx + b.vy + b.vz + b.wx + b.wy + b.wz + b.qx + b.qy + b.qz + b.qw; if (s != s || Float.isInfinite(s)) return "NaN en " + b.user; if (b.type != wallop.phys.Body.STATIC && Math.abs(b.px) + Math.abs(b.pz) > 2000) return "se fue lejos: " + b.user + " " + b.px + " " + b.py + " " + b.pz; float v = b.vx * b.vx + b.vy * b.vy + b.vz * b.vz; if (v > 150 * 150) return "va a " + Math.sqrt(v) + " m/s: " + b.user; }
        for (Actor a : j.pl.actores) for (float f : a.dib.bones) if (f != f) return "hueso NaN en " + a.ficha.nombre; float c = j.r.cam.pos.x + j.r.cam.pos.y + j.r.cam.pos.z + j.r.cam.rot.x + j.r.cam.rot.w; return c != c ? "camara NaN" : null;
    }
    public static java.util.List<Actor> gente(Juego j) { return j.pl.actores; }
    /** The camera at an angle, distance and height from f, in front of whatever wall there is. */
    public static void plano(Juego j, V f, float az, float d, float al) { V p = new V((float) Math.sin(az) * d, al, (float) Math.cos(az) * d); float l = p.len(); wallop.phys.World.Hit h = j.pl.w.ray(f.x, f.y, f.z, p.x / l, p.y / l, p.z / l, l + .3f, Atrezo.C_FIJO, null); if (h != null) p.mul(Math.max(.6f, h.t - .35f) / l); j.r.cam.pos.set(f).add(p.x, p.y, p.z); if (j.pl.w.water > -1e8f) j.r.cam.pos.y = Math.max(j.r.cam.pos.y, j.pl.w.water + .25f); }
    public static void libre(Juego j, String e) { for (Peliculas.Pelicula p : Peliculas.TODAS) if (p.id.equals(e)) j.libre(p); }

    /** Writes down every sound of the take with its real volume and pitch, so that it can be mixed again in slow motion. */
    public static final class Oreja {
        private final java.util.ArrayList<String> n = new java.util.ArrayList<String>(); private final java.util.ArrayList<float[]> d = new java.util.ArrayList<float[]>(); private final Juego j;
        private static java.lang.reflect.Field campo(Object o, String k) throws Exception { java.lang.reflect.Field f = o.getClass().getDeclaredField(k); f.setAccessible(true); return f; }
        @SuppressWarnings("unchecked") public Oreja(Juego j) throws Exception {
            this.j = j; final java.lang.reflect.Field f = campo(j.son, "s"); final java.util.HashMap<String, float[]> v = (java.util.HashMap<String, float[]>) f.get(j.son); if (v.getClass() != java.util.HashMap.class) return;
            f.set(j.son, new java.util.HashMap<String, float[]>(v) { @Override public float[] get(Object k) { float[] x = super.get(k); if (x == null) return null; x = x.clone(); n.add((String) k); d.add(x); return x; } });
        }
        public void apunta(float t, java.util.List<String> nombre, java.util.List<float[]> oido) {
            try {
                ((java.util.Map<?, ?>) campo(j.son, "ultimo").get(j.son)).clear(); float[][] s = (float[][]) campo(j.son.m, "s").get(j.son.m); float[] vi = (float[]) campo(j.son.m, "vi").get(j.son.m), vd = (float[]) campo(j.son.m, "vd").get(j.son.m), paso = (float[]) campo(j.son.m, "paso").get(j.son.m);
                for (int i = 0; i < d.size(); i++) for (int k = 0; k < s.length; k++) if (s[k] == d.get(i)) { nombre.add(n.get(i)); oido.add(new float[]{t, vi[k], vd[k], paso[k]}); s[k] = null; }
                n.clear(); d.clear();
            } catch (Exception e) { throw new RuntimeException(e); }
        }
    }
    /** A mess made for the trailer in a free set, with things from the catalogue: libre:heroe (nobody looks at the explosions) and libre:lluvia (it rains pianos). */
    public static void lio(final Juego j, String que, final float hasta, final java.util.List<float[]> oido, final java.util.List<String> nombre) throws Exception {
        final boolean heroe = !que.equals("libre:lluvia"); libre(j, heroe ? "oeste" : "castillo"); for (int i = 0; i < 400 && j.estado != Juego.RODANDO; i++) j.cuadro(1 / 30f); final Plato p = j.pl; final Robot r = new Robot(j); final Oreja o = new Oreja(j); final java.util.Random az = new java.util.Random(4);
        for (Actor a : new java.util.ArrayList<Actor>(p.actores)) if (a != p.yo) { if (p.w.bodies.contains(a.cap)) p.w.remove(a.cap); p.actores.remove(a); } final float quieto = que.equals("libre:quieto") ? 1 : 0, x0 = heroe ? 0 : 1, z0 = quieto > 0 ? 20 : (heroe ? 2 : 1); p.yo.cap.teleport(x0, Actor.ALTO + .1f, z0); p.yo.pos.set(x0, .1f, z0);
        final float[][] bum = {{1.3f, -3.4f, -13, 1.3f}, {1.6f, 3.6f, -10.5f, 1.3f}, {1.9f, -3.2f, -8, 1.3f}, {2.2f, 3.4f, -6, 1.3f}, {2.5f, -3.3f, -4, 1.3f}, {2.8f, 3.2f, -1.6f, 1.4f}, {3.1f, .5f, 0, 1.3f}};
        if (quieto > 0) { } else if (heroe) {
            for (int i = 0; i < bum.length - 1; i++) { float[] b = bum[i]; p.pon("caja", b[1] + .9f, 0, b[2], .4f); p.pon("caja", b[1] - .8f, 0, b[2] + .3f, 1); p.pon("barril", b[1], 0, b[2] + .9f, 0); p.pon("bidon", b[1], 0, b[2] - .3f, 0); } String[] t = {"bandido", "vaquero", "vaquera", "bandido", "tabernero"}; for (int i = 0; i < 5; i++) p.gente(t[i], (i % 2 * 2 - 1) * (2.2f + i * .25f), 0, -13.5f + i * 2.5f, .3f * i);
        } else { String[] t = {"caballero", "aldeano", "aldeana", "caballero", "aldeano", "caballero", "aldeana", "aldeano", "caballero", "aldeana"}; for (int i = 0; i < 10; i++) { float a = i * .628f + .2f, d = 3.2f + i % 3 * 1.3f; p.gente(t[i], x0 + (float) Math.sin(a) * d, 0, z0 + (float) Math.cos(a) * d, a + 3.1416f); } }
        if (heroe) for (int i = 0; i < 30; i++) { p.yo.yaw = p.yo.quiereYaw = 3.1416f; j.cuadro(1 / 60f); } p.rep.limpia(p); final int[] n = {0}; final String[] cosas = {"piano", "sandia", "yunque", "cofre", "nevera", "piano", "sandia", "bola", "piano", "maceta", "sandia", "yunque", "piano", "cofre", "sandia", "piano", "nevera", "sandia"};
        r.luego = new Runnable() { public void run() {
            float t = p.rep.reloj; if (heroe) { while (quieto == 0 && n[0] < bum.length && t >= bum[n[0]][0]) { float[] b = bum[n[0]++]; float z = n[0] == bum.length ? p.yo.pos.z - 2.1f : b[2]; p.explota(b[1], .5f, z, b[3], false); } }
            else while (n[0] < cosas.length && t >= .5f + n[0] * .17f) { float a = n[0] * 2.4f, d = 1.6f + n[0] % 5 * .9f; Cosa c = p.pon(cosas[n[0]], x0 + (float) Math.sin(a) * d, 21, z0 + (float) Math.cos(a) * d, a); c.b.wake(); c.b.vy = -9; c.b.wx = az.nextFloat() * 4 - 2; c.b.wz = az.nextFloat() * 4 - 2; n[0]++; }
            o.apunta(t, nombre, oido); } };
        if (heroe && quieto == 0) { float s = j.ui.s; r.mira(0, 40); j.in.echa(wallop.Entrada.ABAJO, 1, 190 * s, 520 * s); r.paso(); j.in.echa(wallop.Entrada.MUEVE, 1, 190 * s, (520 - ANDA) * s); }
        while (p.rep.reloj < hasta) { if (heroe && quieto == 0 && p.yo.estado == Actor.PIE) r.mira(0, 40); r.paso(); }
    }
    public static float ANDA = 34;
    /** The star alone on the set of a film, dressed (names of Vestuario.Look.guarda) or replaced by a director, doing something. */
    public static void posa(Juego j, String peli, String ropa, String dir, String gesto) {
        for (Peliculas.Pelicula p : Peliculas.TODAS) if (p.id.equals(peli)) j.peli = p; j.directores(); for (int i = 0; i < 9 && j.estado != Juego.DIRECTORES; i++) j.cuadro(1 / 30f); Actor y = j.pl.yo;
        if (dir != null) j.miraA(Directores.dame(dir)); else { Vestuario.Look l = new Vestuario.Look(); l.original(); if (ropa != null) l.lee(ropa); Vestuario.viste(y.dib, j.r, l); } y.pone(gesto, 99);
    }
    public static float[] entrada(Juego j) { return new float[]{j.pl.entrada.x, j.pl.entrada.y, j.pl.entrada.z, j.pl.entradaYaw}; }
    public static void bum(Juego j, float x, float y, float z, float k) { j.pl.explota(x, y, z, k, false); }
    /** Time goes by on the set with nobody at the controls. */
    static float ac;
    public static void vive(Juego j, float dt) { j.pl.yo.quiere.set(0, 0, 0); j.pl.yo.quiereYaw = j.pl.yo.yaw = j.pl.entradaYaw + 3.1416f; j.pl.esp.letreros.clear(); ac += dt; while (ac >= 1 / 60f) { ac -= 1 / 60f; j.pl.paso(1 / 60f); } j.pl.dibuja(dt, ac * 60); }
    public static void ficha(Juego j, String peli) { for (Peliculas.Pelicula p : Peliculas.TODAS) if (p.id.equals(peli)) { j.peli = p; j.ficha(p); } }
    /** Fire, for the tests. */
    public static void quema(Plato p, float x, float y, float z, float R) { p.fuego.foco(x, y, z, R, 3, true); }
    public static void moja(Plato p, float x, float y, float z, float r) { p.fuego.apaga(x, y, z, r, true); }
    public static void enllamas(Plato p, Actor a) { p.fuego.quema(a, true); }
    public static int zonas(Plato p) { return p.fuego.zonas(); }
    public static float quemado(Plato p) { return p.fuego.quemado(); }
    public static int paredes(Plato p) { int n = 0; for (Cosa c : p.cosas) if (c.panel != null && c.fijo) n++; return n; }
    /** What is left of the dam, board by board. */
    public static String presa(Plato p) { StringBuilder s = new StringBuilder(); for (Cosa c : p.cosas) if ("Presa".equals(c.nombre) && c.panel != null) { int n = 0; for (byte b : c.panel.cel) if (b != 0) n++; s.append(c.b.type == wallop.phys.Body.STATIC ? "" : "~").append(n * 100 / c.panel.cel.length).append("% "); } return s.toString(); }
    public static boolean gore(Juego j) { return j.pl != null && j.pl.gore; }
    /** Waits for the set to be ready. */
    public static boolean rodando(Juego j) { boolean c = j.ciego; j.ciego = true; for (int i = 0; i < 600 && j.estado != Juego.RODANDO; i++) j.cuadro(1 / 30f); j.ciego = c; return j.estado == Juego.RODANDO; }
    /** Bombs, cuts and bites at random in the plague, to see that nothing breaks but the zombies. */
    public static void destroza(Juego j, java.util.Random r) {
        if (!gore(j) || j.pl.inf == null || j.estado != Juego.RODANDO) return; Plato p = j.pl; java.util.ArrayList<Actor> z = new java.util.ArrayList<>(); for (Actor a : p.actores) if (!a.jugador) z.add(a); if (z.isEmpty()) return; Actor a = z.get(r.nextInt(z.size())); wallop.math.V c = a.centro(new wallop.math.V());
        switch (r.nextInt(9)) { case 0: case 1: p.explota(c.x + r.nextFloat() - .5f, c.y - .3f, c.z + r.nextFloat() - .5f, 1, r.nextBoolean()); break; case 2: case 3: if (a instanceof Figurante && ((Figurante) a).vecino != null) p.inf.hazZombi(((Figurante) a).vecino); break; case 4: case 5: case 6: p.cortes.arranca(a, 2 + r.nextInt(12), r.nextFloat() * 8 - 4, r.nextFloat() * 5, r.nextFloat() * 8 - 4, r.nextBoolean()); break; case 7: if (a instanceof Figurante && ((Figurante) a).vecino != null) p.inf.cura(((Figurante) a).vecino, true); break; default: if (r.nextInt(12) == 0) { j.ponGore(false); j.ponGore(true); } else if (r.nextInt(4) == 0) j.repite(false); }
    }
}
