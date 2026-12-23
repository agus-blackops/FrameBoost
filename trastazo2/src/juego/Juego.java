package juego;

import java.util.ArrayList;
import java.util.Random;
import wallop.Entrada;
import wallop.Plataforma;
import wallop.anim.Esq;
import wallop.gfx.Chispas;
import wallop.gfx.Mallas;
import wallop.gfx.Mat;
import wallop.gfx.Renderer;
import wallop.gfx.Ui;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.Body;
import wallop.phys.World;

/** The whole game: which screen is on, the take being filmed, the cameras and the controls. */
public final class Juego {
    public static final int CARGA = 0, TITULO = 1, PELIS = 2, ESCENAS = 3, CLAQUETA = 4, RODANDO = 5, PAUSA = 6, CORTEN = 7, REPE = 8, PARTE = 9, AJUSTES = 10, MONTANDO = 11, LIBRES = 12;
    private static final float H = 1 / 60f;
    public final Entrada in = new Entrada(); public final Ui ui = new Ui(); public final Renderer r = new Renderer(); public final Sonido son = new Sonido(); public final Guardado g = new Guardado();
    public Plato pl; public int estado = CARGA; public float t, tEstado;
    public Peliculas.Pelicula peli = Peliculas.TODAS[0]; public Peliculas.Escena esc; public int toma = 1;
    public final Random az = new Random();
    private final Pantallas pan = new Pantallas(this); final Hud hud = new Hud(this);
    int w = 1280, h = 720, target; int volver = TITULO; boolean cargado; private int espera; public boolean salir;
    // the take
    float ac, escala = 1, conc = 1; boolean lento; public float reloj; final boolean[] hecha = new boolean[3]; final float[] tHecha = new float[3]; public boolean nuevoRecord; int taquilla, claquetasAntes; String frase = ""; float tTodo;
    // camera
    float cy, cp = .28f, dist = 4.6f, tMira = 9, fov = 1.05f; final V foco = new V(); boolean corte = true;
    // controls of this frame
    float mx, my; boolean aSalto, aTras, aGolpe, aCoge, aUsa, mSalto; Cosa usa; private int puno; private float tUsa;
    boolean catalogo; final ArrayList<Object> puestos = new ArrayList<>(); final V punto = new V(); boolean puntoBien;
    // replay
    float rt, r0, r1, rv = .4f; int plano; float tPlano; boolean repeAuto, repePausa; final V camA = new V(); int tipoPlano;
    // speed of the machine
    float media = 1 / 60f, tAjuste = 3, cuadros;

    public Juego() { r.quality = g.calidad; if (g.auto && Plataforma.p.touch()) r.scale = .75f; }      // phones start light and go up if they can

    // ------------------------------------------------------------------------------ life of the app ----

    /** The graphics context is new: everything has to be created again. */
    public void inicia() { ui.init(); pan.olvida(); r.ready = false; r.quality = g.calidad; espera = 0; if (!cargado) estado = CARGA; }
    public void tamano(int w, int h, int target) { this.w = Math.max(16, w); this.h = Math.max(16, h); this.target = target; ui.size(this.w, this.h); r.w = this.w; r.h = this.h; r.target = target; }
    public void pausa() { if (estado == RODANDO) va(PAUSA); in.olvida(); g.guarda(); }
    /** Whether the mouse belongs to the camera. */
    public boolean quiereRaton() { return estado == RODANDO && !catalogo; }
    /** Back button or Escape. True when the game should close. */
    public boolean atras() {
        switch (estado) {
            case TITULO: return true; case PELIS: va(TITULO); break; case LIBRES: va(TITULO); break; case ESCENAS: va(PELIS); break; case RODANDO: if (catalogo) catalogo = false; else va(PAUSA); break; case PAUSA: va(RODANDO); break; case AJUSTES: g.guarda(); va(volver); break;
            case REPE: finRepe(); break; case PARTE: va(esc != null ? ESCENAS : TITULO); break; case CLAQUETA: accion(); break; default: } return false;
    }
    void va(int e) { if (e == TITULO && (estado == PAUSA || estado == PARTE)) desmonta(); estado = e; tEstado = 0; son.m.tapado = e == PAUSA ? .85f : 0; if (e != RODANDO) callaMotores(); if (e == TITULO || e == PELIS || e == ESCENAS || e == LIBRES) son.musica("estudio"); }
    private void desmonta() { esc = null; monta(g.ultima()); posaTitulo(); }

    // -------------------------------------------------------------------------------------- frame ----

    public void cuadro(float dt) {
        dt = Math.min(dt, .1f); t += dt; tEstado += dt; in.toma(ui.s, dt); son.m.volumen = g.sonido * .9f; son.m.volMusica = g.musica * .75f;
        if (!r.ready || estado == MONTANDO) { carga(); return; }
        velocidad(dt); if (in.pulsa[Entrada.K_FPS]) g.fps = !g.fps;
        if (in.pulsa[Entrada.K_PAUSA]) { son.toca("clic", null, 1, 1); if (atras()) salir = true; }
        switch (estado) {
            case CLAQUETA: simula(dt, false); camaraClaqueta(); if (tEstado > 4.2f || tEstado > .6f && (toque() || in.pulsa[Entrada.K_SALTO] || in.pulsa[Entrada.K_OK])) accion(); break;
            case RODANDO: hud.manda(dt); controla(dt); simula(dt, true); camara(dt); reglas(dt); break;
            case CORTEN: { escala = .12f; avanza(dt); camara(dt); if (tEstado > 1.5f) { if (pl.esp.mejorT >= 0 && esc != null) repite(true); else va(PARTE); } break; }
            case REPE: repeticion(dt); break;
            case PARTE: escala = 1; avanza(dt); camaraParte(); break;
            case PAUSA: case AJUSTES: if (volver != TITULO && estado == AJUSTES || estado == PAUSA) { camara(0); pl.dibuja(0, 1); break; }
            default: escala = 1; avanza(dt); titulo(dt); camaraTitulo(); break;
        }
        if (estado != REPE) { r.focus = 6; r.blur = estado == PARTE ? .5f : 0; }
        r.time = pl.t; if (ciego) { r.cam.update(w / (float) h); return; } r.render(pl.fx); ui.begin(target); pan.dibuja(dt); if (g.fps) ui.texto(Ui.TEXTO, Math.round(1 / media) + " fps · " + Math.round(r.scale * 100) + "% · " + r.drawn, ui.w - 12, ui.h - 14, 15, Ui.DER, 0xFFFFFF, .8f, 0, 1.5f); ui.end();
    }
    /** For tests: everything but the drawing. */
    boolean ciego;
    boolean toque() { return in.d[0].nuevo; }

    private void carga() {
        ui.begin(target); ui.caja(0, 0, ui.w, ui.h, 0, 0x17141C, 1); pan.cargando(); ui.end(); if (++espera < 3) return; espera = 0;
        if (!r.ready) { r.init(); if (!cargado) { cargado = true; son.prepara(); son.cam = r.cam; monta(g.ultima()); posaTitulo(); va(TITULO); } return; }
        Peliculas.Escena e = esc; monta(e == null ? peli.id : e.peli.id); if (e == null) { va(RODANDO); accionLibre(); } else empieza();
    }
    /** Builds a set with the stuntman on it. */
    void monta(String id) {
        if (pl != null) pl.w.clear(); r.fade[3] = 0; pl = new Plato(r, son); pl.sangre = g.sangre; Platos.monta(pl, id); if (esc != null) Peliculas.prepara(pl, esc.id); V e = pl.entrada; Actor y = new Actor(pl, "trasto", e.x, e.y, e.z, pl.entradaYaw); y.jugador = true; y.ko = false; pl.actores.add(y); pl.yo = y;
        pl.lista(); pl.esp.limpia(); pl.rep.limpia(pl); puestos.clear(); catalogo = false; ac = 0; escala = 1; lento = false; conc = 1; corte = true; cy = pl.entradaYaw; cp = .22f; usa = null; r.time = 0; pl.fx.amount = r.quality == 0 ? .5f : (r.quality == 1 ? .8f : 1f); foco.set(e.x, e.y + 1.4f, e.z);
    }
    void rueda(Peliculas.Escena e) { esc = e; peli = e.peli; g.ultima(peli.id); estado = MONTANDO; tEstado = 0; espera = 0; }
    void libre(Peliculas.Pelicula p) { esc = null; peli = p; g.ultima(p.id); estado = MONTANDO; tEstado = 0; espera = 0; }
    private void empieza() { toma = g.toma(esc.id); claquetasAntes = g.claquetas(esc.id); java.util.Arrays.fill(hecha, false); java.util.Arrays.fill(tHecha, 0); reloj = esc.tiempo; tTodo = 0; frase = Peliculas.ANIMO[az.nextInt(Peliculas.ANIMO.length)]; va(CLAQUETA); son.musica(pl.musica); pl.rep.graba = false; }
    void accion() { if (estado != CLAQUETA) return; pl.rep.graba = true; pl.rep.limpia(pl); pl.esp.limpia(); va(RODANDO); corte = true; cy = pl.entradaYaw; cp = .22f; son.toca("claqueta", null, 1, 1); son.toca("accion", null, .8f, 1); }
    private void accionLibre() { reloj = 0; java.util.Arrays.fill(hecha, false); son.musica(pl.musica); son.toca("claqueta", null, 1, 1); }
    void otraToma() { if (esc != null) rueda(esc); else libre(peli); }

    // --------------------------------------------------------------------------------- simulation ----

    private void simula(float dt, boolean juego) {
        float q = 1f; if (juego && lento) { conc -= dt / 5.5f; if (conc <= 0) { conc = 0; lento = false; } q = .26f; } else conc = Math.min(1, conc + dt * .10f); if (pl.lento > 0) { pl.lento -= dt; q = Math.min(q, .22f); }
        escala += (q - escala) * V.damp(q < escala ? 16 : 7, dt); son.m.lento = .35f + .65f * escala; son.m.tapado = V.clamp((1 - escala) * .95f, 0, .8f); avanza(dt);
    }
    private void avanza(float dt) { ac = Math.min(ac + dt * escala, H * 5); while (ac >= H) { ac -= H; pl.paso(H); } pl.dibuja(dt * escala, ac / H); if (estado == RODANDO) marcas(); }

    private void controla(float dt) {
        Actor y = pl.yo; float s = (float) Math.sin(cy), c = (float) Math.cos(cy), m = (float) Math.sqrt(mx * mx + my * my), wx = c * mx - s * my, wz = -s * mx - c * my; if (lento && conc <= 0) lento = false;
        y.quiere.set(0, 0, 0); y.palanca.set(0, 0, 0); y.encoge = false; y.miraY = V.clamp((.30f - cp) * .9f, -.3f, .9f); tUsa -= dt;
        if (tUsa <= 0) { tUsa = .1f; usa = y.estado == Actor.PIE && y.mano == null ? pl.usable(y) : null; }
        switch (y.estado) {
            case Actor.PIE: {
                float v = y.mano != null ? 4.3f : 5.9f; if (m > .08f) { y.quiere.set(wx * v, 0, wz * v); if (y.golpe < 0) y.quiereYaw = (float) Math.atan2(-wx, -wz); }
                if (aSalto) y.salta(5.9f);
                if (aTras) { float fx = (float) -Math.sin(y.yaw), fz = (float) -Math.cos(y.yaw); if (m > .08f) { fx = wx / m; fz = wz / m; } boolean su = y.enSuelo; float k = m > .3f ? 1 : .35f; y.cae(fx * 2.8f * k, su ? 3.3f * k + .6f : .8f, fz * 2.8f * k, fz * 3.4f * k, 0, -fx * 3.4f * k); son.toca("esfuerzo", y.pos, .9f, 1); }
                else if (aGolpe) { if (y.mano != null) { if (m < .3f) y.quiereYaw = y.yaw = cy; y.lanza(); } else { apunta(y); puno++; y.pega(m > .6f || puno % 3 == 0 ? 2 : puno % 2); } }
                else if (aCoge) { if (y.mano != null) y.suelta(false); else if (!y.coge() && usa != null) pl.sube(y, usa); else if (y.mano == null) son.toca("aire", y.pos, .3f, .8f); }
                else if (aUsa && usa != null) { pl.sube(y, usa); if (y.estado == Actor.CANON) { Cosa q = y.coche; cy = q.b.rot(new Q()).yaw() + q.canon.yaw; cp = .5f; } else cy = y.coche.b.rot(new Q()).yaw(); }
                break; }
            case Actor.MUNECO: y.palanca.set(wx, 0, wz); y.encoge = mSalto; if ((aTras || aSalto) && y.tMuneco > .5f && y.tSuelo > .1f && y.vel.len2() < 5f) y.levanta(); break;
            case Actor.COCHE: { Cosa q = y.coche; q.coche.throttle = V.clamp(my, -1, 1); q.coche.steer = V.clamp(-mx, -1, 1); q.coche.handbrake = mSalto; if (aTras) pl.salta(y); else if (aUsa || aCoge) { pl.baja(y); if (Math.abs(q.coche.forwardSpeed()) > 4) y.cae(0, .5f, 0, 0, 0, 0); } break; }
            case Actor.CANON: { Cosa q = y.coche; float base = q.b.rot(new Q()).yaw(); q.canon.yaw = V.clamp(V.angDiff(base, cy), -1.3f, 1.3f); q.canon.pitch = V.clamp(1.02f - (cp - .28f) * 1.1f, .28f, 1.40f); V d = new Q().mul(q.b.rot(new Q()), new Q().euler(q.canon.pitch - 1.5708f, q.canon.yaw, 0)).rot(0, 1, 0, new V()); y.canonP.set(q.b.px, q.b.py + .55f, q.b.pz).mad(d, .75f); y.canonQ.mul(q.b.rot(new Q()), new Q().euler(q.canon.pitch - 1.5708f, q.canon.yaw, 0)); y.pos.set(y.canonP); if (aTras || aSalto || aGolpe) { pl.dispara(y); vibra(40); } else if (aUsa || aCoge) pl.baja(y); break; }
            default:
        }
        // engines and wind
        if (y.estado == Actor.COCHE && y.coche != null) { float v = Math.abs(y.coche.coche.forwardSpeed()); son.bucle(0, "motor", .30f + .16f * Math.abs(my), .55f + v * .055f + .18f * Math.abs(my)); son.bucle(1, "derrape", y.coche.coche.onGround > 1 ? V.clamp(y.coche.coche.slide - .35f, 0, .6f) * V.clamp(v / 8, 0, 1) * .6f : 0, 1); } else callaMotores();
        float v = y.vel.len(); son.bucle(2, "viento", y.enSuelo && y.estado == Actor.PIE ? 0 : V.clamp((v - 7) * .035f, 0, .5f), .8f + v * .02f);
        if (y.estado == Actor.MUNECO && y.vel.len2() > 200 && y.aire > .5f) r.aberration = Math.min(1, r.aberration + dt * 2); else r.aberration = Math.max(lento ? .4f : 0, r.aberration - dt * 3);
    }
    private void callaMotores() { son.bucle(0, "motor", 0, .6f); son.bucle(1, "derrape", 0, 1); son.bucle(2, "viento", 0, 1); r.aberration = 0; }
    /** Turns towards whoever is close before punching. */
    private void apunta(Actor y) { Actor b = null; float bd = 2.4f; for (Actor a : pl.actores) { if (a == y || a.ko || a.estado == Actor.COCHE) continue; float d = a.centro(new V()).dist(y.centro(new V())); if (d < bd) { bd = d; b = a; } } if (b != null) { V p = b.centro(new V()); y.quiereYaw = y.yaw = (float) Math.atan2(y.pos.x - p.x, y.pos.z - p.z); } }
    void vibra(int ms) { if (g.vibra) Plataforma.p.vibrate(ms); }

    private int antesTras; private float antesD;
    private void reglas(float dt) {
        int n = (int) pl.esp.vale("trastazos"); if (n > antesTras) { vibra(35); if (pl.esp.vale("trastazo") > 11 && pl.esp.vale("trastazo") > antesD) { pl.lento = .32f; antesD = pl.esp.vale("trastazo"); } } antesTras = n; if (n == 0) antesD = 0;
        if (esc == null) return; reloj -= dt * escala; boolean todas = true;
        for (int i = 0; i < 3; i++) { if (tHecha[i] > 0) tHecha[i] -= dt; if (!hecha[i] && esc.metas[i].hecha(pl)) { hecha[i] = true; tHecha[i] = 3; son.toca("logro", null, .9f, 1); vibra(25); } todas &= hecha[i]; }
        if (todas) { boolean quieto = pl.yo.estado != Actor.MUNECO && pl.esp.serie == 0; tTodo += quieto ? dt : dt * .25f; }
        if (reloj <= 0 && pl.yo.estado != Actor.MUNECO || reloj < -6 || tTodo > 1.6f) corten();
    }
    void corten() {
        if (estado != RODANDO) return; if (esc == null) { if (pl.rep.reloj > 1) repite(false); return; } pl.paz = true; pl.esp.cobra(); for (int i = 0; esc != null && i < 3; i++) if (esc.metas[i].hecha(pl)) hecha[i] = true; int hu = (int) pl.esp.vale("huesos"); taquilla = Math.round(pl.esp.total * (1 + hu * .05f)); nuevoRecord = false;
        if (esc != null) { for (int i = 0; i < 3; i++) if (hecha[i]) g.metaHecha(esc.id, i); nuevoRecord = g.record(esc.id, taquilla) && taquilla > 0; int c = 0; for (boolean b : hecha) if (b) c++; frase = Peliculas.fin(c, nuevoRecord, az); g.guarda(); }
        va(CORTEN); catalogo = false; son.toca("corten", null, .9f, 1); if (hecha[0]) son.toca("aplauso", null, .5f, 1);
    }

    /** Signs in the world: where to go, where the cannon ball lands, where a prop will appear. */
    private void marcas() {
        Actor y = pl.yo; if (esc != null) for (int i = 0; i < 3; i++) { Plato.Zona z = zona(i); if (z == null || hecha[i]) continue; float b = .5f + .5f * (float) Math.sin(t * 4), rr = Math.min(1.5f, Math.min(z.rx, z.rz)), by = z.y - z.ry + .25f; Q q = new Q().axis(0, 1, 0, t); for (int k = 0; k < 3; k++) r.glass.add(Mallas.CORONA, z.x, by + ((t * .5f + k / 3f) % 1) * 2.4f, z.z, q.x, q.y, q.z, q.w, rr, .035f, rr, 0, Mat.LISO, 1f, .72f, .12f, .55f, 0, 0, 2.6f + b, 0); }
        if (y.estado == Actor.CANON && y.coche != null) { Q q = y.canonQ; V d = q.rot(0, 1, 0, new V()), p = new V(y.coche.b.px, y.coche.b.py + .55f, y.coche.b.pz).mad(d, 2f), v = new V(d).mul(y.coche.canon.fuerza); for (int i = 0; i < 30; i++) { V a = new V(p); for (int k = 0; k < 5; k++) { v.y += pl.w.gy * .0167f; p.mad(v, .0167f); } V l = new V(p).sub(a); float e = l.len(); World.Hit hit = pl.w.ray(a.x, a.y, a.z, l.x / e, l.y / e, l.z / e, e, Atrezo.C_FIJO | Atrezo.C_COSA, y); if (hit != null && i > 1) { Q fl = new Q(); r.glass.add(Mallas.CORONA, hit.x, hit.y + .06f, hit.z, fl.x, fl.y, fl.z, fl.w, .9f, .05f, .9f, 0, Mat.LISO, 1f, .3f, .1f, .8f, 0, 0, 4, 0); break; } float z = .11f - i * .0015f; r.dyn.add(Mallas.ESFERA, p.x, p.y, p.z, 0, 0, 0, 1, z, z, z, 0, Mat.LISO, 1f, .85f, .3f, 1, 0, 0, 2.2f, 0); } }
        if (catalogo) { busca(); if (puntoBien) r.glass.add(Mallas.CORONA, punto.x, punto.y + .05f, punto.z, 0, (float) Math.sin(t), 0, (float) Math.cos(t), .7f, .05f, .7f, 0, Mat.LISO, .3f, 1f, .5f, .8f, 0, 0, 3.5f, 0); }
    }
    /** Place that an objective sends you to, if it has one. */
    Plato.Zona zona(int i) { String k = esc.metas[i].clave; Plato.Zona z = k.equals("cartel") ? pl.zona("cartel") : (k.startsWith("zona:") ? pl.zona(k.substring(5)) : null); return z != null && z.rx > 20 ? null : z; }

    // ------------------------------------------------------------------------------- free filming ----

    private void busca() { Actor y = pl.yo; float s = (float) -Math.sin(cy), c = (float) -Math.cos(cy); V p = y.centro(new V()); float d = 3.4f; World.Hit f = pl.w.ray(p.x, p.y, p.z, s, 0, c, d + .8f, Atrezo.C_FIJO, y); if (f != null) d = Math.max(1.2f, f.t - .9f); World.Hit h = pl.w.ray(p.x + s * d, p.y + 1.2f, p.z + c * d, 0, -1, 0, 12, Atrezo.C_FIJO | Atrezo.C_COSA, y); puntoBien = h != null; if (h != null) punto.set(h.x, h.y, h.z); }
    boolean pon(String id, boolean malo) {
        if (!puntoBien) return false; float ya = cy + 3.1415927f; int nc = 0; for (Cosa c : pl.cosas) if (!c.escombro) nc++;
        if (Reparto.existe(id)) { if (pl.actores.size() > 30) return false; Actor a = pl.gente(id, punto.x, punto.y + .05f, punto.z, ya); if (malo) ((Figurante) a).malo(); puestos.add(a); } else if (id.equals("ladrillos")) { if (nc > 300) return false; int n0 = pl.cosas.size(); Platos.pared(pl, "ladrillo", punto.x, punto.y, punto.z, cy, 4, 6, .605f, .302f); for (int i = n0; i < pl.cosas.size(); i++) puestos.add(pl.cosas.get(i)); } else { if (nc > 330) return false; Cosa c = pl.pon(id, punto.x, punto.y, punto.z, id.equals("coche") || id.equals("rover") || id.equals("canon") ? cy : ya); c.culpa = 0; puestos.add(c); }
        pl.fx.polvo(punto.x, punto.y + .1f, punto.z, .9f, .9f, .9f, .9f); son.toca("coge", null, .8f, 1.3f); return true;
    }
    void borra() { Object b = null; float bd = 1.8f; V p = new V(); for (Cosa c : pl.cosas) { if (c.muerta || c.fijo || c.dentro != null) continue; float d = c.b.pos(p).dist(punto); if (d < bd) { bd = d; b = c; } } for (Actor a : pl.actores) if (a != pl.yo) { float d = a.centro(p).dist(punto) - .8f; if (d < bd) { bd = d; b = a; } } if (b == null) { son.toca("no", null, .8f, 1); return; } quita(b); son.toca("coge", null, .8f, .7f); }
    private void quita(Object o) { if (o instanceof Cosa) pl.quita((Cosa) o); else { Actor a = (Actor) o; if (pl.actores.remove(a)) a.quita(); } pl.fx.polvo(punto.x, punto.y + .4f, punto.z, 1f, .9f, .9f, .9f); puestos.remove(o); }
    void vacia() { for (Object o : new ArrayList<>(puestos)) quita(o); for (Cosa c : pl.cosas) if (c.escombro) c.vida = Math.min(c.vida, .6f); }

    // ----------------------------------------------------------------------------------- cameras ----

    private final V sujeto = new V();
    void mira(float dx, float dy) { float k = .0052f * g.sensible; cy -= dx * k; cp = V.clamp(cp + dy * k * (g.invierte ? -1 : 1), -.75f, 1.38f); if (Math.abs(dx) + Math.abs(dy) > .3f) tMira = 0; }
    /** Whoever stands right between the camera and the stuntman is left out of the picture. */
    private void despeja(Actor y, V f, V c) {
        V q = new V(); float dx = c.x - f.x, dz = c.z - f.z, h = (float) Math.sqrt(dx * dx + dz * dz) + 1e-4f; dx /= h; dz /= h;
        for (int i = 0; i < pl.actores.size(); i++) { Actor a = pl.actores.get(i); if (a == y) continue; a.centro(q); float px = q.x - f.x, pz = q.z - f.z, m = px * dx + pz * dz, e = Math.abs(px * dz - pz * dx); a.dib.oculto = m > .75f && m < h + .7f && e < .50f && Math.abs(q.y - (f.y + (c.y - f.y) * m / h)) < 1.25f; }
    }
    private void camara(float dt) {
        Actor y = pl.yo; float want = 4.5f, alto = .45f; y.centro(sujeto); if (y.estado == Actor.PIE || y.estado == Actor.LEVANTA || y.estado == Actor.TREPA) { Body b = y.cap; float k = ac / H; sujeto.set(b.ox + (b.px - b.ox) * k, b.oy + (b.py - b.oy) * k, b.oz + (b.pz - b.oz) * k); if (y.estado == Actor.TREPA) sujeto.set(y.pos.x, y.pos.y + 1, y.pos.z); } else if (y.estado == Actor.COCHE && y.coche != null) { y.coche.b.posAt(ac / H, sujeto); want = 7.6f; alto = 1.35f; } else if (y.estado == Actor.CANON && y.coche != null) { want = 6.2f; alto = 1.0f; } else if (y.estado == Actor.MUNECO) { want = 5.2f; alto = .30f; }
        tMira += dt; float v = (float) Math.sqrt(y.vel.x * y.vel.x + y.vel.z * y.vel.z);
        if (tMira > (y.estado == Actor.COCHE ? .8f : 1.4f) && v > 1.5f && dt > 0) { if (y.estado == Actor.COCHE) { boolean atras = y.coche.coche.forwardSpeed() < -1; float a = V.angDiff(cy, y.coche.b.rot(new Q()).yaw() + (atras ? 3.14159f : 0)); cy += a * V.damp(2.6f, dt); cp += (.20f - cp) * V.damp(1.2f, dt); } else if (y.estado == Actor.PIE) { float a = V.angDiff(cy, y.yaw); if (Math.abs(a) < 2.3f) cy += a * V.damp(.9f, dt); cp += (.24f - cp) * V.damp(.5f, dt); } }
        float ty = sujeto.y + alto; if (corte) { foco.set(sujeto.x, ty, sujeto.z); dist = want; corte = false; } else { float kh = V.damp(y.estado == Actor.PIE ? 22 : 16, dt), kv = V.damp(y.estado == Actor.PIE && y.enSuelo ? 9 : 14, dt); foco.x += (sujeto.x - foco.x) * kh; foco.z += (sujeto.z - foco.z) * kh; foco.y += (ty - foco.y) * kv; }
        // pull in when there is a wall behind
        float cc = (float) Math.cos(cp), dx = (float) Math.sin(cy) * cc, dy = (float) Math.sin(cp), dz = (float) Math.cos(cy) * cc, d = want; float ox = foco.x, oy = foco.y, oz = foco.z; V rg = new V((float) Math.cos(cy), 0, (float) -Math.sin(cy));
        for (int i = 0; i < 5; i++) { float a = i == 1 ? .22f : (i == 2 ? -.22f : 0), b = i == 3 ? .2f : (i == 4 ? -.2f : 0); World.Hit h = pl.w.ray(ox + rg.x * a, oy + b, oz + rg.z * a, dx, dy, dz, want + .3f, Atrezo.C_FIJO | Atrezo.C_GORDO, y); if (h != null) d = Math.min(d, Math.max(.45f, h.t - .28f)); }
        dist = d < dist ? d : dist + (d - dist) * V.damp(3.5f, dt); V c = r.cam.pos.set(ox + dx * dist, oy + dy * dist, oz + dz * dist); if (pl.w.water > -1e8f) c.y = Math.max(c.y, pl.w.water + .25f);
        float sh = pl.tiembla * pl.tiembla * .22f; c.x += (float) Math.sin(t * 61) * sh; c.y += (float) Math.sin(t * 73 + 1) * sh; V look = new V(foco.x, foco.y + .1f, foco.z); if (dist < 1.2f) look.add(-dx * 3, -dy * 3, -dz * 3); r.cam.lookAt(look); if (sh > 0) { r.cam.rot.mul(r.cam.rot, new Q().axis(0, 0, 1, (float) Math.sin(t * 47) * sh * .25f)); }
        float q = 1.05f + V.clamp((y.vel.len() - 7) * .012f, 0, .24f) - (lento ? .10f : 0); fov += (q - fov) * V.damp(4, dt); r.cam.fov = fov; y.dib.oculto = dist < .8f && y.estado != Actor.COCHE;
despeja(y, foco, c);
    }
    private void camaraClaqueta() { float k = V.smooth(0, 1, Math.min(1, tEstado / 4.0f)); V e = pl.entrada; float ya = pl.entradaYaw, a = ya + 1.3f * (1 - k), d = 15 * (1 - k) + 4.5f * k, al = 7 * (1 - k) + 1.2f * k; V f = new V(e.x, e.y + 1.4f, e.z); foco.set(f); cy = ya; r.cam.fov = 1.05f; plano(f, a, d, al); r.cam.lookAt(f); }
    /** Puts the camera around a point, nearer if something is in the way. */
    private void plano(V f, float a, float d, float al) { V p = new V((float) Math.sin(a) * d, al, (float) Math.cos(a) * d); float l = p.len(); World.Hit h = pl.w.ray(f.x, f.y, f.z, p.x / l, p.y / l, p.z / l, l + .3f, Atrezo.C_FIJO | Atrezo.C_GORDO, pl.yo); if (h != null) p.mul(Math.max(.8f, h.t - .35f) / l); r.cam.pos.set(f).add(p.x, p.y, p.z); if (pl.w.water > -1e8f) r.cam.pos.y = Math.max(r.cam.pos.y, pl.w.water + .3f); }
    private void camaraParte() { V f = pl.yo.centro(new V()).add(0, .15f, 0); foco.lerp(f, .2f); plano(foco, pl.yo.yaw + 3.14159f + .5f + .12f * (float) Math.sin(t * .4f), 3.4f, .35f); V l = new V(foco), rg = new V(); r.cam.rot.look(new V(foco).sub(r.cam.pos)); r.cam.rot.rot(1, 0, 0, rg); l.mad(rg, -1.05f); r.cam.lookAt(l); r.cam.fov = .95f; r.focus = r.cam.pos.dist(f); if (pl.yo.estado == Actor.PIE) pl.yo.pone(hecha[0] ? "ganar" : "quieto", 1f); pl.yo.quiere.set(0, 0, 0);  despeja(pl.yo, foco, r.cam.pos); }

    // -------------------------------------------------------------------------------- title set ----

    private float tNumero; private int numero;
    void posaTitulo() { tNumero = 5; numero = 0; pl.rep.graba = false; pl.yo.quiereYaw = pl.yo.yaw = pl.entradaYaw + 3.1416f; pl.yo.pone("saludo", 3); foco.set(pl.entrada.x, pl.entrada.y + 1.2f, pl.entrada.z); pl.esp.activo = false; r.blur = 0; }
    private void titulo(float dt) { Actor y = pl.yo; pl.esp.letreros.clear(); y.quiere.set(0, 0, 0); if (y.estado != Actor.PIE) return; if (y.pos.dist(pl.entrada) > .4f && y.tEstado > .4f) { V d = new V(pl.entrada).sub(y.pos); d.y = 0; float l = d.len(); y.quiere.set(d.x / l * 3, 0, d.z / l * 3); y.quiereYaw = (float) Math.atan2(-d.x, -d.z); if (l < .5f || y.tEstado > 7) { y.quiere.set(0, 0, 0); } else return; } y.quiereYaw = pl.entradaYaw + 3.1416f; tNumero -= dt; if (tNumero > 0) return; tNumero = 4.5f; switch (numero++ % 4) { case 0: y.pone("ganar", 3.5f); break; case 1: { float s = (float) Math.sin(pl.entradaYaw + 1.3f), c = (float) Math.cos(pl.entradaYaw + 1.3f); y.cae(s * 3.5f, 6.4f, c * 3.5f, c * 7, 0, -s * 7); break; } case 2: y.pone("baile", 4); break; default: y.pone("saludo", 3); } }
    private void camaraTitulo() { V f = new V(pl.yo.centro(new V())); V e = pl.entrada; f.x = V.clamp(f.x, e.x - 1.5f, e.x + 1.5f); f.z = V.clamp(f.z, e.z - 1.5f, e.z + 1.5f); f.y = e.y + 1.15f + (V.clamp(f.y - e.y - 1.15f, -1, 3)) * .4f; foco.lerp(f, .05f); float a = pl.entradaYaw + .35f * (float) Math.sin(t * .13f); V o = new V((float) Math.sin(a + 0f) * 4.4f, .45f, (float) Math.cos(a) * 4.4f); r.cam.pos.set(foco).add(o.x, o.y, o.z); r.cam.fov = .92f; V rg = new V(); r.cam.lookAt(foco); r.cam.rot.rot(1, 0, 0, rg); r.cam.lookAt(new V(foco).mad(rg, -1.35f).add(0, .28f, 0)); }

    // ------------------------------------------------------------------------------------ replay ----

    void repite(boolean auto) { repeAuto = auto; Repeticion q = pl.rep; float m = pl.esp.mejorT >= 0 ? pl.esp.mejorT : q.reloj - 3; if (auto) { r0 = Math.max(q.desde(), m - 2.6f); r1 = Math.min(q.reloj - .05f, m + 1.8f); } else { r0 = q.desde(); r1 = q.reloj - .05f; } rt = auto ? r0 : Math.max(r0, m - 3); rv = auto ? .5f : .5f; plano = -1; tPlano = 0; repePausa = false; q.empieza(pl, rt); volver = estado; q.graba = false; va(REPE); siguientePlano(); }
    void siguientePlano() { plano++; tPlano = 0; tipoPlano = plano % 5; V f = pl.rep.donde(rt + .7f, new V()); float a = az.nextFloat() * 6.28f; float best = -1; V bp = new V(); for (int i = 0; i < 10; i++) { float b = a + i * .628f, d = tipoPlano == 1 ? 7.5f : (tipoPlano == 3 ? 3.0f : 5.2f), al = tipoPlano == 0 ? .1f : (tipoPlano == 2 ? 4.5f : (tipoPlano == 1 ? 1.4f : .6f)); V p = new V((float) Math.sin(b) * d, al, (float) Math.cos(b) * d); float l = p.len(); World.Hit h = pl.w.ray(f.x, f.y, f.z, p.x / l, p.y / l, p.z / l, l + .3f, Atrezo.C_FIJO, null); float q = h == null ? l : Math.max(.5f, h.t - .4f); q += az.nextFloat() * .6f; if (q > best) { best = q; p.mul(Math.min(1, (h == null ? l : Math.max(.5f, h.t - .4f)) / l)); bp.set(p); } } camA.set(f).add(bp.x, bp.y, bp.z); World.Hit s = pl.w.ray(camA.x, camA.y + .3f, camA.z, 0, -1, 0, 1.2f, Atrezo.C_FIJO, null); if (s != null) camA.y = Math.max(camA.y, s.y + .35f); if (pl.w.water > -1e8f) camA.y = Math.max(camA.y, pl.w.water + .35f); foco.set(pl.rep.donde(rt, new V())); }
    private void repeticion(float dt) {
        if (!repePausa) { rt += dt * rv; tPlano += dt; } if (rt >= r1) { if (repeAuto) { finRepe(); pl.dibuja(0, 1); return; } rt = r0; pl.rep.empieza(pl, rt); siguientePlano(); } if (tPlano > (repeAuto ? 2.6f : 4f)) siguientePlano();
        if (repeAuto && tEstado > .5f && toque() || in.pulsa[Entrada.K_SALTO] && repeAuto) { finRepe(); pl.dibuja(0, 1); return; }
        pl.fx.update(repePausa ? 0 : dt * rv); pl.rep.dibuja(pl, rt, r); V f = pl.rep.donde(rt, new V()); foco.lerp(f, V.damp(tipoPlano == 1 ? 9 : 14, dt)); V c = r.cam.pos; float k = tPlano; r.cam.fov = tipoPlano == 1 ? .55f : (tipoPlano == 3 ? .8f : .95f);
        if (tipoPlano == 3 || tipoPlano == 4) { V o = new V(camA).sub(pl.rep.donde(rt - k * rv * .0f, new V())); float d = tipoPlano == 3 ? 2.6f : 4.2f, a = (float) Math.atan2(camA.x - foco.x, camA.z - foco.z) + k * .35f; plano(foco, a, d, tipoPlano == 3 ? .3f : 1.4f); } else { c.set(camA); c.y += tipoPlano == 2 ? -k * .5f : k * .06f; }
        r.cam.lookAt(foco); r.focus = c.dist(foco); r.blur = .85f; r.aberration = .25f; for (Actor a : pl.actores) a.dib.oculto = false;
    }
    void finRepe() { pl.rep.acaba(); r.blur = 0; r.aberration = 0; pl.fx.clear(); corte = true; if (repeAuto) va(PARTE); else { va(volver == PARTE ? PARTE : (volver == RODANDO ? RODANDO : PAUSA)); if (esc == null || volver != PARTE) pl.rep.graba = true; } }

    // ------------------------------------------------------------------------ keeps it running smooth ----

    private void velocidad(float dt) {
        if (dt < .09f) media += (dt - media) * .04f; tAjuste -= dt; float max = r.quality == 0 ? .8f : 1f; if (!g.auto) { if (r.scale != max) r.scale = max; return; } if (tAjuste > 0) return; tAjuste = 1.6f; float s = r.scale; if (media > 1 / 50f && s > .5f) s -= media > 1 / 32f ? .15f : .08f; else if (media < 1 / 58.5f && s < max) { s += .05f; tAjuste = 5; } s = V.clamp(s, .5f, max); r.scale = s;
    }
    void calidad(int q) { g.calidad = q; r.quality = q; r.scale = q == 0 ? .8f : 1; if (pl != null) pl.fx.amount = q == 0 ? .5f : (q == 1 ? .8f : 1f); }
}
