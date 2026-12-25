package juego;

import wallop.math.V;
import wallop.phys.World;

/** An extra: strolls, poses, runs away or fights back. */
public final class Figurante extends Actor {
    /** "pasea", "quieto" (keeps doing its gesture), "pelea" (goes for the stuntman). */
    public String conducta = "pasea"; public String gestoFijo = "quieto";
    public final V casa = new V(), destino = new V(); public float radio = 7, enfado, espera, piensa, rapidez = 1.35f;
    public boolean enemigo;
    private float choca, evita; float golpeCd; Infeccion.Vecino vecino;

    public Figurante(Plato p, String tipo, float x, float y, float z, float yaw) { super(p, tipo, x, y, z, yaw); casa.set(x, y, z); destino.set(casa); espera = az.nextFloat() * 4; sonrisa0 = az.nextFloat() * .8f - .1f; }
    public Figurante hace(String g) { conducta = "quieto"; gestoFijo = g; gesto = g; return this; }
    public Figurante malo() { enemigo = true; conducta = "pelea"; sonrisa0 = -.5f; return this; }
    public Figurante cerca(float r) { radio = r; return this; }

    @Override void paso(float dt) {
        if (miedo > 0) miedo -= dt; if (enfado > 0) enfado -= dt; if (golpeCd > 0) golpeCd -= dt; piensa -= dt; if (evita > 0) evita -= dt;
        if (estado == PIE) { if (vecino == null || pl.inf == null || !pl.inf.piensa(this, dt)) piensa(dt); } else quiere.set(0, 0, 0);
        super.paso(dt);
    }
    /** Something scary happened there. */
    public void asusta(V p, float s) { if (ko || estado != PIE || zom) return; if (ficha.valiente && s < 3) return; miedo = Math.max(miedo, s + az.nextFloat() * 2); float dx = pos.x - p.x, dz = pos.z - p.z, l = (float) Math.sqrt(dx * dx + dz * dz) + .1f; destino.set(pos.x + dx / l * 14, 0, pos.z + dz / l * 14); if (grito <= 0) { grito = 1; pl.son("grito", pos, .5f, ficha.voz * (.9f + az.nextFloat() * .2f)); } }

    private void piensa(float dt) {
        Actor y = pl.yo; float d = y == null ? 99 : y.centro(V1).distXZ(pos), v = 0; float tx = destino.x, tz = destino.z; if (gesto.equals("dolor") && tGesto > 0) { quiere.set(0, 0, 0); return; }
        boolean pelea = !pl.paz && (enemigo || enfado > 0) && y != null && d < 26 && y.estado != COCHE && y.estado != CANON && miedo <= 0;
        if (pelea) {
            V p = y.centro(V1); tx = p.x; tz = p.z; float dy = Math.abs(p.y - pos.y - 1); boolean turno = turno(d); if (y.estado == MUNECO || y.estado == LEVANTA) { v = d > 3.6f ? 2.2f : 0; if (d <= 3.6f) { gesto = "ganar"; if (d < 2.3f) { tx = 2 * pos.x - p.x; tz = 2 * pos.z - p.z; v = 1.6f; } } golpeCd = Math.max(golpeCd, .7f); }
            else if (!turno && d < 3.2f) { gesto = "guardia"; v = 0; if (d < 2.5f) { tx = 2 * pos.x - p.x; tz = 2 * pos.z - p.z; v = 1.5f; } else quiereYaw = (float) Math.atan2(pos.x - p.x, pos.z - p.z); }
            else if (d > 1.15f) { v = d > 4 ? 4.3f : 2.6f; gesto = "guardia"; } else { gesto = "guardia"; if (golpeCd <= 0 && dy < 1f) { pega(az.nextInt(4) == 0 ? 2 : az.nextInt(2)); golpeCd = 1.1f + az.nextFloat() * 1.1f; } }
        } else if (miedo > 0) { v = 4.6f; if (pos.distXZ(destino) < 1.5f) miedo = Math.min(miedo, .3f); gesto = "quieto"; }
        else if (conducta.equals("quieto")) { if (pos.distXZ(casa) > 1.2f) { tx = casa.x; tz = casa.z; v = 1.5f; } else { gesto = gestoFijo; if (d < 7 && !gestoFijo.equals("sentado")) quiereYaw = (float) Math.atan2(pos.x - y.pos.x, pos.z - y.pos.z); } }
        else { if (espera > 0) { espera -= dt; if (d < 4) quiereYaw = (float) Math.atan2(pos.x - y.pos.x, pos.z - y.pos.z); if (espera <= 0) { double a = az.nextFloat() * 6.28; float r = radio * az.nextFloat(); destino.set(casa.x + (float) Math.cos(a) * r, 0, casa.z + (float) Math.sin(a) * r); tx = destino.x; tz = destino.z; gesto = "quieto"; } } else { v = rapidez; if (pos.distXZ(destino) < .5f || choca > 2.5f) { espera = 1.5f + az.nextFloat() * 6; choca = 0; v = 0; gesto = az.nextInt(6) == 0 ? "saludo" : "quieto"; } } }
        camina(tx, tz, v, dt, pelea || miedo > 0);
    }
    /** Goes towards a point at that speed, round whatever is in the way. */
    void camina(float tx, float tz, float v, float dt, boolean prisa) {
        if (v <= 0) { quiere.set(0, 0, 0); return; }
        float dx = tx - pos.x, dz = tz - pos.z, l = (float) Math.sqrt(dx * dx + dz * dz) + 1e-3f; dx /= l; dz /= l;
        // feels its way around obstacles
        if (evita <= 0 && piensa <= 0) { piensa = .15f; if (libre(dx, dz) < 1.1f && l > 1.2f) { float bi = -1, best = 0; for (int i = 1; i <= 5; i++) for (int s = -1; s <= 1; s += 2) { float a = i * .5f * s, c = (float) Math.cos(a), n = (float) Math.sin(a), ex = dx * c - dz * n, ez = dx * n + dz * c, f = Math.min(3f, libre(ex, ez)) - i * .22f; if (f > bi) { bi = f; best = a; } } giro = best; evita = .45f + az.nextFloat() * .3f; } }
        if (evita > 0) { float c = (float) Math.cos(giro), n = (float) Math.sin(giro), ex = dx * c - dz * n; dz = dx * n + dz * c; dx = ex; }
        quiere.set(dx * v, 0, dz * v); quiereYaw = (float) Math.atan2(-dx, -dz); if (vel.len2() < .3f) choca += dt; else choca = Math.max(0, choca - dt);
        if (choca > 1 && enSuelo && prisa && !repta()) { salta(5.6f); choca = 0; }
    }
    /** Only the two nearest may throw punches. */
    private boolean turno(float d) { int n = 0; for (Actor a : pl.actores) if (a != this && a instanceof Figurante && ((Figurante) a).enemigo && a.estado == PIE && !a.ko && a.pos.distXZ(pl.yo.pos) < d) n++; return n < 2; }
    private float giro; private static final V V1 = new V();
    private float libre(float dx, float dz) { World.Hit h = pl.w.ray(pos.x, pos.y + .5f, pos.z, dx, 0, dz, 3f, ~(Atrezo.C_ESCOMBRO | Atrezo.C_MUNECO), this); if (h == null) { World.Hit p = pl.w.ray(pos.x + dx * .9f, pos.y + .6f, pos.z + dz * .9f, 0, -1, 0, 2.6f, Atrezo.C_FIJO | Atrezo.C_COSA, this); return p == null ? .3f : 3f; } return h.t; }

    @Override public void recibe(Actor de, float fx, float fz, float k) { super.recibe(de, fx, fz, k); if (zom) return; if (ficha.valiente) enfado = 25; else asusta(de.pos, 5); }
}
