package juego;

import wallop.Entrada;
import wallop.math.*;

/** Plays a scene with the same keys as a person. It only knows where to go and what to press. */
public final class Robot {
    public final Juego j; public Runnable luego; public float usado; static final float DT = 1 / 60f; public boolean charla;
    public Robot(Juego j) { this.j = j; }
    public Actor yo() { return j.pl.yo; }
    void t(int k, boolean on) { j.in.echa(on ? Entrada.TECLA : Entrada.SUELTA, k, 0, 0); }
    public float traza; private float tt; public void paso() { if (j.estado == Juego.RODANDO) { j.cuadro(DT); if (luego != null) luego.run(); usado += DT; if (traza > 0 && (tt -= DT) <= 0) { tt = traza; Actor y = yo(); System.out.printf("     %.2f est %d pos %.1f %.1f %.1f v %.1f %.1f %.1f%n", usado, y.estado, y.pos.x, y.pos.y, y.pos.z, y.vel.x, y.vel.y, y.vel.z); } } }
    public boolean vivo() { return j.estado == Juego.RODANDO; }
    public void espera(float s) { for (float a = 0; a < s && vivo(); a += DT) paso(); }
    public void pulsa(int k) { t(k, true); paso(); t(k, false); paso(); }
    public void mira(float x, float z) { V p = yo().pos; j.cy = (float) Math.atan2(p.x - x, p.z - z); j.tMira = 0; }
    /** Waits until it is on its feet. */
    public void pie() { for (float a = 0; a < 9 && vivo() && yo().estado != Actor.PIE; a += DT) { if (yo().estado == Actor.MUNECO && yo().tMuneco > 1f && ((int) (a * 60)) % 30 == 0) pulsa(Entrada.K_TRAS); else paso(); } }
    /** Walks there, jumping over whatever gets in the way. */
    public boolean ir(float x, float z, float cerca, float max) {
        t(Entrada.K_ARR, true); float mejor = 1e9f, atasco = 0; boolean ok = false;
        for (float a = 0; a < max && vivo(); a += DT) { if (yo().estado == Actor.MUNECO) { t(Entrada.K_ARR, false); pie(); t(Entrada.K_ARR, true); } float d = (float) Math.hypot(yo().pos.x - x, yo().pos.z - z); if (d < cerca) { ok = true; break; } mira(x, z); if (d < mejor - .15f) { mejor = d; atasco = 0; } else atasco += DT; if (atasco > .45f) { t(Entrada.K_SALTO, true); paso(); t(Entrada.K_SALTO, false); atasco = 0; mejor = d; } paso(); }
        t(Entrada.K_ARR, false); if (charla && !ok) System.out.printf("   no llega a %.1f %.1f: esta en %.1f %.1f %.1f%n", x, z, yo().pos.x, yo().pos.y, yo().pos.z); return ok;
    }
    /** Jumps towards a point holding forward, until it stands at least that high. */
    public boolean sube(float x, float z, float y, float max) {
        for (float a = 0; a < max && vivo(); ) { if (yo().pos.y > y - .25f && yo().estado == Actor.PIE && yo().enSuelo) return true; if (yo().estado == Actor.MUNECO) { pie(); return false; } mira(x, z); t(Entrada.K_ARR, true); t(Entrada.K_SALTO, true); paso(); t(Entrada.K_SALTO, false); for (float b = 0; b < 1.3f && vivo(); b += DT) { mira(x, z); paso(); a += DT; if (yo().estado == Actor.TREPA) { while (yo().estado == Actor.TREPA && vivo()) paso(); break; } } t(Entrada.K_ARR, false); }
        if (charla) System.out.printf("   no sube a %.1f: esta en %.1f %.1f %.1f%n", y, yo().pos.x, yo().pos.y, yo().pos.z); return false;
    }
    /** Climbs a scaffold like Platos.andamio, floor by floor, the way a person would: from the open end of each deck. */
    public boolean andamio(float x, float y, float z, float yaw, int pisos, float w) {
        V o = new Q().axis(0, 1, 0, yaw).rot(1, 0, 0, new V());
        for (int f = 1; f <= pisos && vivo(); f++) { if (yo().pos.y > y + f * 2 - .3f) continue; float s = (f & 1) == 0 ? -1 : 1, a = -s * w * (f == 1 ? 1.25f : .80f), b = s * w * .3f; if (!ir(x + o.x * a, z + o.z * a, .3f, 6)) return false; if (!sube(x + o.x * b, z + o.z * b, y + f * 2, 8)) return false; }
        return true;
    }
    /** Breaks something with fists. */
    public boolean rompe(String id, float max) { Cosa c = cosa(id); if (c == null) return false; float a0 = usado; while (vivo() && !c.muerta && usado - a0 < max) { pie(); float d = (float) Math.hypot(c.b.px - yo().pos.x, c.b.pz - yo().pos.z); if (d > 1.05f && !ir(c.b.px, c.b.pz, 1.0f, 4)) break; mira(c.b.px, c.b.pz); t(Entrada.K_ARR, true); paso(); paso(); t(Entrada.K_ARR, false); pulsa(Entrada.K_GOLPE); espera(.45f); } if (charla) System.out.printf("   rompe %s %s: %.1f %.1f %.1f y yo %.1f %.1f %.1f dano %.1f%n", id, c.muerta, c.b.px, c.b.py, c.b.pz, yo().pos.x, yo().pos.y, yo().pos.z, c.dano); if (!c.muerta) no.add(c); return c.muerta; }
    public void trastazo(float x, float z) { mira(x, z); t(Entrada.K_ARR, true); espera(.5f); mira(x, z); pulsa(Entrada.K_TRAS); t(Entrada.K_ARR, false); }
    /** Fights whoever wants to fight. */
    public void pelea(int cuantos, float max) {
        float a0 = usado; while (vivo() && usado - a0 < max && j.pl.esp.vale("golpes") < cuantos) { pie(); Actor m = null; float bd = 1e9f; for (Actor a : j.pl.actores) if (a != yo() && !a.ko && a.estado == Actor.PIE) { float d = a.pos.dist(yo().pos); if (a instanceof Figurante && !((Figurante) a).enemigo) d += 6; if (d < bd) { bd = d; m = a; } } if (m == null) { espera(.2f); continue; }
            mira(m.pos.x, m.pos.z); if (bd > 1.25f) { t(Entrada.K_ARR, true); float ant = bd; espera(.08f); if (bd > 1.6f && yo().vel.len() < 1) pulsa(Entrada.K_SALTO); } else { t(Entrada.K_ARR, false); pulsa(Entrada.K_GOLPE); espera(.32f); } } t(Entrada.K_ARR, false);
    }
    /** Slaps zombies until that many are cured. */
    public void cura(int cuantos, float max) { float a0 = usado; while (vivo() && usado - a0 < max && j.pl.esp.vale("curados") < cuantos) { pie(); Actor m = zombi(); if (m == null) { espera(.2f); continue; } float d = m.pos.dist(yo().pos); mira(m.pos.x, m.pos.z); if (d > 1.25f) { t(Entrada.K_ARR, true); espera(.08f); if (d > 1.6f && yo().vel.len() < 1) pulsa(Entrada.K_SALTO); } else { t(Entrada.K_ARR, false); pulsa(Entrada.K_GOLPE); espera(.32f); } } t(Entrada.K_ARR, false); }
    Actor zombi() { Actor m = null; float bd = 1e9f; for (Actor a : j.pl.actores) if (a.zom && a != yo() && !a.ko && a.estado == Actor.PIE) { float d = a.pos.dist(yo().pos); if (d < bd) { bd = d; m = a; } } return m; }
    /** With a flask in the hand: waits until some of them are close together and throws it at them. */
    public void junta(int n, float max) { for (float a = 0; a < max && vivo() && yo().mano != null; a += DT) { Actor m = zombi(); if (m != null) { int k = 0; for (Actor b : j.pl.actores) if (b.zom && b.pos.dist(m.pos) < 2.6f) k++; float d = m.pos.dist(yo().pos); if (k >= n && d < 5 || d < 2.2f) { lanza(m.pos.x, m.pos.z); return; } } paso(); } Actor m = zombi(); if (m != null) lanza(m.pos.x, m.pos.z); }
    public boolean coge(String id) { for (int k = 0; k < 5 && vivo(); k++) { Cosa c = cosa(id); if (c == null) return false; ir(c.b.px, c.b.pz, .75f, 9); mira(c.b.px, c.b.pz); espera(.1f); pulsa(Entrada.K_COGE); espera(.35f); if (yo().mano != null) return true; } if (charla) System.out.println("   no coge " + id); return false; }
    public void revienta(String con, String a) { if (!coge(con)) return; Cosa q = cosa(a); if (q == null) return; float d = (float) Math.hypot(q.b.px - yo().pos.x, q.b.pz - yo().pos.z); if (d > 5.5f) ir(q.b.px, q.b.pz, 5, 9); lanza(q.b.px, q.b.pz); espera(3.5f); pie(); }
    public void lanza(float x, float z) { mira(x, z); yo().yaw = yo().quiereYaw = j.cy; pulsa(Entrada.K_GOLPE); espera(.6f); }
    private final java.util.HashSet<Cosa> no = new java.util.HashSet<>();
    public Cosa cosa(String id) { Cosa m = null; float bd = 1e9f; for (Cosa c : j.pl.cosas) if (c.id.equals(id) && !c.muerta && !no.contains(c)) { float d = c.b.pos(new V()).dist(yo().pos); if (d < bd) { bd = d; m = c; } } return m; }
    public boolean usa(String id) { for (int k = 0; k < 4 && vivo(); k++) { Cosa c = cosa(id); if (c == null) return false; ir(c.b.px, c.b.pz, 1.9f, 12); pulsa(Entrada.K_USA); espera(.1f); if (yo().estado == Actor.COCHE || yo().estado == Actor.CANON) return true; } if (charla) System.out.println("   no usa " + id); return false; }
    /** Drives to a point. */
    public boolean conduce(float x, float z, float cerca, float max) { float ant = 0; for (float a = 0; a < max && vivo() && yo().estado == Actor.COCHE; a += DT) { Body b = new Body(yo().coche); float dx = x - b.x, dz = z - b.z, d = (float) Math.hypot(dx, dz); if (d < cerca) { quieto(); return true; } float g = V.angDiff(b.yaw, (float) Math.atan2(-dx, -dz)); t(Entrada.K_ARR, true); t(Entrada.K_IZQ, g > .06f); t(Entrada.K_DER, g < -.06f); paso(); } quieto(); return false; }
    /** Runs people over (they are extras, they get up again). */
    public void atropella(float max) { float a0 = usado; while (vivo() && usado - a0 < max && yo().estado == Actor.COCHE) { Actor m = null; float bd = 1e9f; for (Actor a : j.pl.actores) if (a != yo() && a.estado == Actor.PIE) { float d = a.pos.dist(yo().pos); if (d < bd && d > 4) { bd = d; m = a; } } if (m == null) return; conduce(m.pos.x, m.pos.z, 1.5f, 2.5f); } }
    public void atras(float s) { t(Entrada.K_ABA, true); espera(s); t(Entrada.K_ABA, false); }
    void quieto() { t(Entrada.K_ARR, false); t(Entrada.K_IZQ, false); t(Entrada.K_DER, false); }
    static final class Body { float x, z, yaw; Body(Cosa c) { x = c.b.px; z = c.b.pz; yaw = c.b.rot(new Q()).yaw(); } }
    /** From inside a cannon: aims (camera angles) and fires. */
    public void canon(float x, float z, float cp) { mira(x, z); j.cp = cp; espera(.15f); mira(x, z); j.cp = cp; pulsa(Entrada.K_GOLPE); }
    public void salto(float x, float z) { mira(x, z); t(Entrada.K_ARR, true); espera(.15f); pulsa(Entrada.K_SALTO); for (float a = 0; a < 2.5f && vivo() && !(a > .3f && yo().enSuelo); a += DT) { float d = (float) Math.hypot(yo().pos.x - x, yo().pos.z - z); t(Entrada.K_ARR, d > .5f); mira(x, z); paso(); } t(Entrada.K_ARR, false); }
    public void vuela(boolean bola, float max) { t(Entrada.K_ARR, true); t(Entrada.K_SALTO, bola); for (float a = 0; a < max && vivo() && (a < .2f || yo().estado == Actor.MUNECO && !yo().mu.touching()); a += DT) paso(); t(Entrada.K_ARR, false); t(Entrada.K_SALTO, false); }
}
