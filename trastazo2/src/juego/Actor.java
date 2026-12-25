package juego;

import java.util.ArrayList;
import java.util.Random;
import wallop.anim.Esq;
import wallop.anim.Gestos;
import wallop.anim.Muneco;
import wallop.anim.Pose;
import wallop.gfx.Piel;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.Body;
import wallop.phys.Joint;
import wallop.phys.Shape;
import wallop.phys.World;

/** A person: walks and jumps as an animated figure, and turns into a ragdoll when something sends them flying. */
public class Actor {
    static final int PIE = 0, MUNECO = 1, LEVANTA = 2, COCHE = 3, CANON = 4, TREPA = 5;
    static final float ALTO = 1.02f;                // from the soles to the centre of the capsule

    public final Plato pl; public final String tipo; public final Reparto.Ficha ficha; public float voz;
    public final Body cap; public final Pose pose = new Pose(), meta = new Pose();
    public Muneco mu;
    public int estado = PIE;
    public final V pos = new V(), vel = new V();      // feet, and velocity
    public float yaw, fase, t, tEstado, quieto;
    /** Where it wants to go (metres per second) and look. */
    public final V quiere = new V(); public float quiereYaw; public boolean girar = true;
    public boolean enSuelo; public float aire, altoMax, coyote, saltoCd; public Body suelo;
    public int golpe = -1; public float tGolpe; boolean golpeado;
    public String gesto = "quieto"; public float tGesto;
    public float vida = 100, aturdido, culpa, miedo, grito;
    /** Seconds of fire left, how hot it is getting, and how sooty it has ended up. */
    float llamas, calor, hollin, tLlama;
    /** Whether it has caught it, and how green it looks. */
    public boolean zom; public float zombi;
    /** Bones it has lost (as bits), blood on each one (0 to 4) and how small it is getting when it is time to go. */
    int fuera; final byte[] sucio = new byte[Esq.N]; float mengua = 1, tPatada = -9, tCorte = -9, rastro;
    private static final int PIERNAS = Esq.rama(Esq.MUSLO_I) | Esq.rama(Esq.MUSLO_D);
    /** Without one of its legs it can only crawl. */
    boolean repta() { return (fuera & PIERNAS) != 0; }
    /** Whole again: everything grows back at once. */
    void recompone() {
        if (fuera == 0) return; fuera = 0; java.util.Arrays.fill(sucio, (byte) 0); if (mu != null) { V v = mu.velocity(new V()); mu.read(pose, 1); mu.stop(); mu = new Muneco(pl.w, this, Atrezo.C_MUNECO, ~0); mu.start(pose, v, new V()); mu.push(0, 1.5f, 0); quieto = 0; } talla();
    }
    /** Comes back into view as it was. */
    void mutila(int bones) { fuera = bones; for (int i = 1; i < Esq.N; i++) if ((bones >> i & 1) != 0 && (bones >> Esq.PADRE[i] & 1) == 0) { sucio[Esq.PADRE[i]] = 4; sucio[i < Esq.MUSLO_I ? Esq.PECHO : 0] = 3; } talla(); }
    /** The capsule that walks: low when it crawls. */
    private void talla() { cap.shapes.get(0).at(0, repta() ? -.47f : 0, 0); Shape s = cap.shapes.get(0); s.r = repta() ? .22f : .27f; s.h = repta() ? .01f : .40f; cap.build(70); }
    private void corta() { if (fuera != 0) Cortes.recorta(dib.bones, fuera); if (mengua < 1) Cortes.encoge(dib.bones, mengua, pose.pos[0].x, pose.pos[0].y - .1f, pose.pos[0].z); }
    public boolean ko, jugador, seco = true; float tQuejido = -9, tHueso = -9;
    public Cosa lleva; public Actor llevaA; public Joint mano; public float tLanza = -1f;
    public Cosa coche;
    public final Piel.Dibujo dib = new Piel.Dibujo();
    // face
    float parpadea = 2f, boca, sonrisa, ceja, cejas, ojos, mirX, mirY;
    // ragdoll to standing
    private final Q[] deQ = new Q[Esq.N]; private final V deP = new V(); private final Q deR = new Q(); private float mezcla = 1f; private boolean bocaAbajo;
    private final Pose suave = new Pose();
    protected final Random az;
    /** Blows received by each part since the take started, and whether it "broke". */
    public final float[] golpes = new float[Esq.N]; public final boolean[] roto = new boolean[Esq.N];
    public float giros, girando;                      // somersaults in the air, in turns
    private final V ejeAnt = new V();
    public float alturaCaida, tMuneco, tSuelo;
    public Repeticion.PistaA pista;
    float subeY; final V trepaA = new V(), trepaB = new V();

    public Actor(Plato p, String tipo, float x, float y, float z, float yaw) {
        pl = p; this.tipo = tipo; ficha = Reparto.ficha(tipo); voz = ficha.voz; az = new Random(p.actores.size() * 77L + tipo.hashCode()); this.yaw = quiereYaw = yaw; pos.set(x, y, z);
        cap = new Body().add(Shape.capsule(.27f, .40f).mat(0f, 0f, 300).bits(Atrezo.C_GENTE, ~Atrezo.C_ESCOMBRO).surf(Cosa.CARNE)).at(x, y + ALTO, z); cap.user = this; cap.lockRot = true; cap.linDamp = 0f; cap.build(70);
        p.w.add(cap); for (int i = 0; i < Esq.N; i++) deQ[i] = new Q();
        dib.piel = p.r.piel(ficha.piel); { float[] c = ficha.color(az); System.arraycopy(c, 0, dib.pal, 0, Math.min(c.length, dib.pal.length)); } dib.pattern = ficha.dibujo; Gestos.quieto(pose.a, az.nextFloat() * 9, 1); pose.solve();
        t = az.nextFloat() * 10; fase = az.nextFloat(); sonrisa = .3f;
    }

    // -------------------------------------------------------------------------------- physics ----

    /** One fixed step before the world moves. */
    void paso(float dt) {
        t += dt; tEstado += dt; if (culpa > 0) culpa -= dt; if (estado == PIE && inmune > 0) inmune -= dt; if (jugador && aguante < 4.5f) aguante = Math.min(4.5f, aguante + dt * .35f); if (saltoCd > 0) saltoCd -= dt;
        switch (estado) {
            case PIE: andar(dt); break;
            case MUNECO: muneco(dt); break;
            case LEVANTA: { levantar(dt); break; }
            case COCHE: if (coche != null) { coche.b.toWorld(-.38f, coche.id.equals("rover") ? .30f : .22f, .22f, pos); vel.set(coche.b.vx, coche.b.vy, coche.b.vz); } break;
            case TREPA: { float k = Math.min(1f, tEstado / .55f), s = k * k * (3 - 2 * k); V a = trepaA, b = trepaB; pos.set(a.x + (b.x - a.x) * V.smooth(.5f, 1f, k), a.y + (b.y - a.y) * V.smooth(0f, .7f, k), a.z + (b.z - a.z) * V.smooth(.5f, 1f, k)); cap.setVel(0, 0, 0); cap.teleport(pos.x, pos.y + ALTO, pos.z); if (k >= 1f) { estado = PIE; tEstado = 0; aire = 0; altoMax = pos.y; } break; }
            default: break;
        }
        if (golpe >= 0) { tGolpe += dt / (golpe == 2 ? .62f : golpe == 4 ? .80f : .46f); if (!golpeado && tGolpe > .34f) { golpeado = true; pega(); } if (tGolpe >= 1f) golpe = -1; }
        if (tLanza >= 0) { tLanza += dt / .5f; if (tLanza > .36f && lleva != null | llevaA != null) suelta(true); if (tLanza >= 1f) tLanza = -1f; }
        if (mano != null) sujeta();
    }

    private void andar(float dt) {
        World w = pl.w; Body c = cap;
        // floor: a few rays under the capsule, the highest wins
        float best = -1e9f, hx = 0, hz = 0, roce = 1; Body on = null; float ny = 1f; float reach = ALTO + (enSuelo ? .38f : .12f);
        for (int i = 0; i < 5; i++) {
            float ox = i == 0 ? 0 : (i < 3 ? (i * 2 - 3) * .16f : 0), oz = i < 3 ? 0 : (i * 2 - 7) * .16f;
            World.Hit h = w.ray(c.px + ox, c.py, c.pz + oz, 0, -1, 0, reach, ~(Atrezo.C_ESCOMBRO | Atrezo.C_MUNECO | Atrezo.C_GENTE), this);
            if (h != null && h.ny > .55f && h.y > best) { best = h.y; on = h.body; ny = h.ny; hx = h.nx; hz = h.nz; roce = h.shape.friction; }
        }
        boolean antes = enSuelo; float feet = c.py - ALTO;
        enSuelo = on != null && saltoCd <= 0f && c.vy < 3.5f && feet - best < (antes ? .36f : .06f) + Math.max(0, -c.vy) * dt;
        float gx = 0, gy = 0, gz = 0; suelo = enSuelo ? on : null;
        if (enSuelo) {
            if (on.type != Body.STATIC) { V v = on.velAt(c.px, best, c.pz, V1); gx = v.x; gy = v.y; gz = v.z; if (on.dynamic() && on.mass > 3) on.impulseAt(0, -70 * 14 * dt, 0, c.px, best, c.pz); }
            if (!antes) aterriza(best);
            float e = best - feet;                 // up a step, never as fast as a jump
            c.vy = V.clamp(e * 14f, -4f, 3.4f) + gy; c.gravity = 0f; coyote = .12f; aire = 0; altoMax = feet; giros = 0;
        } else { c.gravity = 1f; coyote -= dt; aire += dt; altoMax = Math.max(altoMax, feet); }
        boolean hielo = enSuelo && roce < .2f; if (enSuelo) desliza = hielo; if (hielo) { c.vx += hx * ny * 15 * dt; c.vz += hz * ny * 15 * dt; }
        float vq = (float) Math.sqrt(quiere.x * quiere.x + quiere.z * quiere.z), vv = (float) Math.sqrt(c.vx * c.vx + c.vz * c.vz), kv = desliza && vq > .5f && vv > vq && c.vx * quiere.x + c.vz * quiere.z > 0 ? vv / vq : 1;          // on ice nobody runs faster than they slide, but nobody brakes either
        float ax = hielo ? 5.5f : enSuelo ? 38f : 9f, qx = quiere.x * kv + gx, qz = quiere.z * kv + gz, dx = qx - c.vx, dz = qz - c.vz, l = (float) Math.sqrt(dx * dx + dz * dz), m = ax * dt;
        if (hielo && quiere.x * quiere.x + quiere.z * quiere.z < .01f) m *= .12f; if (!enSuelo && quiere.x * quiere.x + quiere.z * quiere.z < .01f) m *= .2f;
        if (golpe == 2 || tLanza >= 0) m *= .4f;
        if (l > m) { dx *= m / l; dz *= m / l; }
        if (Math.abs(dx) + Math.abs(dz) > 1e-4f || !enSuelo) c.wake();
        c.vx += dx; c.vz += dz;
        pos.set(c.px, c.py - ALTO, c.pz); vel.set(c.vx, c.vy, c.vz);
        if (girar) yaw += V.angDiff(yaw, quiereYaw) * V.damp(enSuelo ? 13f : 5f, dt);
        float v = (float) Math.sqrt((c.vx - gx) * (c.vx - gx) + (c.vz - gz) * (c.vz - gz)); fase += v * dt / Gestos.ciclo(v); fase -= Math.floor(fase);
        if (enSuelo && v > 3.4f && tTrop <= 0 && mano == null) {           // something small in the way of its feet
            World.Hit h = w.ray(c.px, c.py - ALTO + .16f, c.pz, c.vx / v, 0, c.vz / v, .32f + v * .05f, Atrezo.C_COSA | Atrezo.C_ESCOMBRO | Atrezo.C_MUNECO, this); if (h != null && h.body.dynamic() && h.body.user != this && h.body.mass > .7f && h.body.mass < 140) { tropieza(5.2f, azar() * 5 - 2.5f); tTrop = .8f; }
        }
        if (enSuelo && v > 1f && !repta()) { float f = fase * 2 % 1f; if (f < faseAnt) pl.pisada(this, v, on); faseAnt = f; }
        if (!enSuelo && aire > .2f && c.vy < 2.5f && mano == null && !repta()) agarraBorde(.75f);
        if (pos.y < pl.w.water - 1.05f) caeAgua();
        if (pos.y < -25f) pl.fuera(this);
        if (altoMax - pos.y > 3.8f && c.vy < -9f) { cae(0, 0, 0, 0, 0, 0); }
    }
    private float faseAnt; private static final V V1 = new V(), V2 = new V(), V3 = new V();

    private void aterriza(float y) {
        float h = altoMax - y; if (jugador && h > 1.6f && suelo != null && suelo.user instanceof Cosa && ((Cosa) suelo.user).blando) pl.esp.blando(this); if (h > .25f || aire > .3f) { agacha = Math.min(1f, .25f + h * .22f); if (h > .9f) tropieza(Math.min(5, 1.2f + h * 1.4f), azar() * 3 - 1.5f); pl.aterrizaje(this, h, aire); }
    }
    float agacha, tAgua; private boolean mojado; /** Sliding, or flying after a slide. */ boolean desliza;

    public boolean salta(float fuerza) {
        if (estado != PIE || coyote <= 0f || saltoCd > 0f || repta()) return false; if (mano == null && enSuelo && agarraBorde(1.25f)) return true;
        cap.wake(); cap.vy = fuerza + Math.max(0, suelo != null ? suelo.vy : 0); cap.gravity = 1f; saltoCd = .18f; coyote = 0; enSuelo = false; altoMax = pos.y; agacha = 0; pl.son("salto", pos, .5f, 1f); return true;
    }

    /** Looks for a ledge in front within reach of the hands, and climbs it. */
    private boolean agarraBorde(float min) {
        float fx = (float) -Math.sin(yaw), fz = (float) -Math.cos(yaw), q = (float) Math.sqrt(quiere.x * quiere.x + quiere.z * quiere.z); if (q < .5f) return false; if (quiere.x * fx + quiere.z * fz < q * .5f) return false; fx = quiere.x / q; fz = quiere.z / q;
        int mask = ~(Atrezo.C_ESCOMBRO | Atrezo.C_MUNECO | Atrezo.C_GENTE); World w = pl.w;
        if (w.ray(pos.x, pos.y + 1.0f, pos.z, 0, 1, 0, 1.35f, mask, this) != null) return false;
        for (int i = 0; i < 4; i++) {
            float d = .36f + i * .17f, tx = pos.x + fx * d, tz = pos.z + fz * d; World.Hit u = w.ray(tx, pos.y + 2.4f, tz, 0, -1, 0, 1.7f, mask, this); if (u == null) continue; if (u.ny < .7f || u.y < pos.y + min || u.body.dynamic() && u.body.mass < 60) return false;
            if (w.ray(pos.x, u.y + .25f, pos.z, fx, 0, fz, d + .35f, mask, this) != null || w.ray(tx, u.y + .1f, tz, 0, 1, 0, 1.55f, mask, this) != null) return false;
            estado = TREPA; tEstado = 0; golpe = -1; trepaA.set(pos); trepaB.set(tx + fx * .22f, u.y + .01f, tz + fz * .22f); quiereYaw = yaw = (float) Math.atan2(-fx, -fz); cap.setVel(0, 0, 0); pl.son("esfuerzo", pos, .5f, 1f); return true;
        }
        return false;
    }

    private void caeAgua() { if (estado == PIE) { cae(vel.x * .4f, 0, vel.z * .4f, 0, 0, 0); } }

    // -------------------------------------------------------------------------------- ragdoll ----

    /** Lets go: becomes a ragdoll with its present velocity plus an extra, and a spin. */
    public void cae(float ex, float ey, float ez, float sx, float sy, float sz) {
        if (estado == MUNECO) { mu.push(ex, ey, ez); mu.spin(sx, sy, sz); quieto = 0; return; }
        if (estado == COCHE && coche != null) { coche.dentro = null; if (coche.coche != null) coche.coche.throttle = 0; coche = null; }
        suelta(false); golpe = -1; tLanza = -1;
        V v = new V(vel).add(ex, ey, ez); if (estado == CANON) v.set(ex, ey, ez);
        mu = new Muneco(pl.w, this, Atrezo.C_MUNECO, ~0); if (fuera != 0) mu.sin(fuera); mu.start(pose, v, new V(sx, sy, sz)); pl.w.remove(cap);
        estado = MUNECO; tEstado = 0; tMuneco = 0; tAgua = 0; tSuelo = 0; quieto = 0; giros = 0; girando = 0; alturaCaida = Math.max(altoMax, pos.y); mu.b[Esq.PECHO].dir(0, 1, 0, ejeAnt); aire = Math.max(aire, 0f);
    }
    /** Hit by something: thrown in that direction. */
    public void golpea(float ix, float iy, float iz, float dano, Object quien) {
        if (ko && estado == MUNECO) { mu.push(ix * .4f, iy * .4f, iz * .4f); return; }
        cae(ix, iy, iz, az.nextFloat() * 4 - 2, az.nextFloat() * 6 - 3, az.nextFloat() * 4 - 2); vida -= zom && quien instanceof Figurante ? dano * .4f : dano; if (!jugador && vida <= 0) ko = true;
    }

    public final V palanca = new V(); public boolean encoge;          // air control
    private void muneco(float dt) {
        tMuneco += dt; boolean toca = mu.touching(); V v = mu.velocity(V1); vel.set(v); mu.center(pos); pos.y -= .9f; float sp = v.len(); boolean m = mu.b[0].py < pl.w.water; if (m && !mojado && jugador) pl.esp.chapuzon(alturaCaida - pl.w.water, pos); mojado = m;
        // floating is not flying: one splash and one count of somersaults per fall, and nobody stays long in the water
        tAgua = m ? tAgua + dt : Math.max(0, tAgua - dt * .5f); if (m) alturaCaida = pl.w.water; boolean moja = tAgua > 0;
        if (m) aire = 0; else if (toca) { tSuelo += dt; aire = 0; } else { aire += dt; tSuelo = 0; alturaCaida = Math.max(alturaCaida, pos.y + .9f); }
        // what the muscles want: a dive at first, windmilling on long falls, limp after the blow
        float f;
        if (ko) f = 0f;
        else if (!toca && tMuneco < 9f) { if (encoge) Gestos.bola(meta.a); else if (aire > 1.1f && v.y < -4f) Gestos.aspas(meta.a, t); else Gestos.plancha(meta.a); f = encoge ? .9f : .55f; }
        else { Gestos.bola(meta.a); f = sp > 2f ? .10f : .02f; }
        meta.solve(); mu.aim(meta, f);
        if (!toca) {
            // somersaults: how far the body has turned since it left the ground
            V up = mu.b[Esq.PECHO].dir(0, 1, 0, V2); float a = (float) Math.acos(V.clamp(up.dot(ejeAnt), -1, 1)); girando += a / 6.2831855f; ejeAnt.set(up);
            if (jugador && palanca.len2() > .01f) { float k = 7.5f * dt * (encoge ? 1.5f : 1f); mu.spin(palanca.z * k, 0, -palanca.x * k); mu.push(palanca.x * 3.2f * dt, 0, palanca.z * 3.2f * dt); }
        }
        if (toca || moja) { if (girando > .8f) pl.volteretas(this, girando); girando = 0; mu.b[Esq.PECHO].dir(0, 1, 0, ejeAnt); }
        if (sp < .8f && (toca || mu.asleep())) quieto += dt; else quieto = Math.max(0, quieto - dt * 2);
        if (pos.y < -25f) pl.fuera(this);
        if (!ko && (quieto > (jugador ? .55f : 1.4f + aturdido) || tAgua > (jugador ? 2.6f : 6f))) { tAgua = Math.min(tAgua, 2); levanta(); }
    }
    public void levanta() {
        if (estado != MUNECO) return;
        World.Hit h = pl.w.ray(mu.b[0].px, mu.b[0].py + .3f, mu.b[0].pz, 0, -1, 0, 1.6f, ~(Atrezo.C_ESCOMBRO | Atrezo.C_MUNECO | Atrezo.C_GENTE), this);
        if (h == null || pl.w.water > h.y + .9f) { if (pl.w.water > mu.b[0].py - .3f) { pl.sacaAgua(this); } else quieto = 0; return; }
        // is there room to stand?
        if (!repta() && pl.w.ray(h.x, h.y + .1f, h.z, 0, 1, 0, 1.55f, Atrezo.C_FIJO, this) != null && tMuneco < 6f) { quieto = 0; mu.push(az.nextFloat() - .5f, .5f, az.nextFloat() - .5f); return; }
        if (!repta() && pl.w.ray(h.x, h.y + .1f, h.z, 0, 1, 0, 1.55f, Atrezo.C_FIJO, this) != null) hueco(h);
        mu.read(pose, 1f); bocaAbajo = mu.faceDown(); V d = V1; mu.b[mu.b[Esq.CABEZA] == null ? Esq.PECHO : Esq.CABEZA].pos(d).sub(mu.b[0].pos(V2)); if (!bocaAbajo) d.mul(-1); yaw = quiereYaw = (float) Math.atan2(-d.x, -d.z);
        for (int i = 0; i < Esq.N; i++) deQ[i].set(pose.local[i]); deQ[0].set(pose.world[0]); deP.set(pose.pos[0]); mezcla = 0f;
        mu.stop(); mu = null; talla(); pos.set(h.x, h.y, h.z); cap.at(h.x, h.y + ALTO, h.z); cap.setVel(0, 0, 0); cap.asleep = false; pl.w.add(cap); vel.set(0, 0, 0);
        estado = LEVANTA; tEstado = 0; quieto = 0; altoMax = pos.y; aire = 0; aturdido *= .5f; pl.enPie(this);
    }
    /** Moves the place to stand out of a hole that is too low, to the nearest side where a person fits. */
    private void hueco(World.Hit h) {
        for (float d = .9f; d < 2.8f; d += .6f) for (int i = 0; i < 8; i++) {
            float a = i * .7854f, x = (float) Math.cos(a), z = (float) Math.sin(a); if (pl.w.ray(h.x, h.y + .45f, h.z, x, 0, z, d + .3f, Atrezo.C_FIJO, this) != null) continue;
            if (pl.w.ray(h.x + x * d, h.y + .45f, h.z + z * d, 0, 1, 0, 1.5f, Atrezo.C_FIJO, this) != null) continue; h.x += x * d; h.z += z * d; h.y += .05f; return;
        }
    }
    private void levantar(float dt) { float d = dLevanta(); mezcla = Math.min(1f, tEstado / .28f); quiere.set(0, 0, 0); cap.vx = cap.vz = 0; Body c = cap; c.gravity = 0; c.vy = 0; pos.set(c.px, c.py - ALTO, c.pz); if (tEstado > d) { estado = PIE; tEstado = 0; enSuelo = true; } }

    // --------------------------------------------------------------------------- hands and fists ----

    public void pega(int cual) { if (estado != PIE || golpe >= 0 || mano != null) return; golpe = cual; tGolpe = 0; golpeado = false; if (cual == 4) { float im = jugador ? 3.2f : 1.6f; cap.vx += -Math.sin(yaw) * im; cap.vz += -Math.cos(yaw) * im; pl.son("grunido", pos, .8f, voz * (1f + az.nextFloat() * .2f)); return; } pl.son("aire", pos, .4f, 1f + az.nextFloat() * .2f); if (cual == 2) { cap.vx += -Math.sin(yaw) * 2.5f; cap.vz += -Math.cos(yaw) * 2.5f; } }
    private final ArrayList<Body> cerca = new ArrayList<>();
    private void pega() {
        if (golpe == 4) { if (pl.inf != null) pl.inf.muerde(this); return; }
        float fx = (float) -Math.sin(yaw), fz = (float) -Math.cos(yaw), x = pos.x + fx * .75f, y = pos.y + (golpe == 2 ? .95f : 1.25f), z = pos.z + fz * .75f; boolean dio = false; float k = golpe == 2 ? 1.5f : 1f;
        for (Actor a : pl.actores) {
            if (a == this || a.estado == COCHE || !jugador && !a.jugador && ficha.valiente && zom == a.zom || !jugador && a.jugador && !zom && !a.zom && Infeccion.infectable(this)) continue; V p = a.centro(V1); float dx = p.x - pos.x, dz = p.z - pos.z, d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d > 1.45f || Math.abs(p.y - y) > .95f || dx * fx + dz * fz < d * .35f) continue; dio = true;
            a.recibe(this, fx, fz, k);
        }
        for (Body b : pl.w.near(x, y, z, .55f, cerca)) { if (!(b.user instanceof Cosa)) continue; Cosa c = (Cosa) b.user; if (c.escombro && b.mass < 2) continue; dio = true; if (jugador) c.culpa = 6; float j = Math.min(b.mass * 5.5f, 150f * k); b.impulseAt(fx * j, j * .25f, fz * j, x, y, z); pl.golpeCosa(c, 6.5f * k, x, y, z, 14); }
        ArrayList<Body> st = pl.w.nearStatic(x, y, z, .4f, cerca); for (Body b : st) if (b.user instanceof Cosa) { pl.golpeCosa((Cosa) b.user, 6.5f * k, x, y, z, 14); dio = true; }
        if (dio) { pl.son("punch", pos, 1f, .9f + az.nextFloat() * .2f); if (jugador) { pl.tiembla(.12f); pl.fx.put(wallop.gfx.Chispas.ESTRELLA, x, y, z, 0, 0, 0, .16f, .15f, .6f).col(3f, 2.4f, 1.2f, 1f).luz(0, 1, 0); } }
    }
    /** Takes a punch. */
    public void recibe(Actor de, float fx, float fz, float k) {
        if (jugador && inmune > 0) return; boolean tirado = estado == MUNECO || repta(); if (de.jugador) culpa = 6; aturdido = Math.min(2.5f, aturdido + .5f); aguante -= k;
        if (aguante <= 0 || k > 1.2f && !jugador) { aguante = jugador ? 4.5f : 2 + az.nextInt(2); inmune = 2f; golpea(fx * 4.6f * k, 3.0f * k, fz * 4.6f * k, 12, de); if (de.jugador) pl.punos(this); }
        else { cap.wake(); cap.vx += fx * 3; cap.vz += fz * 3; pone("dolor", .4f); float ox = (float) -Math.sin(yaw), oz = (float) -Math.cos(yaw); tropieza((fx * ox + fz * oz) * 7, (fx * -oz + fz * ox) * 7); }
        grito = .6f; pl.son("ay", pos, .8f, voz + az.nextFloat() * .1f); if (pl.gore && zom && !jugador) pl.cortes.golpe(this, fx, fz, k, de.jugador, tirado);
    }
    float aguante = 2, inmune;

    /** Picks up what is in front. */
    public boolean coge() {
        if (estado != PIE || mano != null) return false;
        float fx = (float) -Math.sin(yaw), fz = (float) -Math.cos(yaw); Body best = null; float bd = 1e9f; Object bu = null;
        for (Body b : pl.w.near(pos.x + fx * .7f, pos.y + .8f, pos.z + fz * .7f, .85f, cerca)) {
            if (b.user == this || !b.dynamic()) continue; float d;
            if (b.user instanceof Cosa) { Cosa c = (Cosa) b.user; if (!c.agarrable || b.mass > 95 || b.mass < .5f) continue; d = (b.px - pos.x - fx * .6f) * (b.px - pos.x - fx * .6f) + (b.pz - pos.z - fz * .6f) * (b.pz - pos.z - fz * .6f) + Math.abs(b.py - pos.y - .7f) * .4f; }
            else if (b.user instanceof Actor && ((Actor) b.user).estado == MUNECO && b == ((Actor) b.user).mu.b[Esq.PECHO]) d = .3f + b.pos(V1).dist(pos) * .3f; else continue;
            if (d < bd) { bd = d; best = b; bu = b.user; }
        }
        if (best == null) return false;
        lleva = bu instanceof Cosa ? (Cosa) bu : null; llevaA = bu instanceof Actor ? (Actor) bu : null; mano = Joint.grab(best, best.pos(new V())); mano.hz = 7; mano.zeta = .9f; mano.maxForce = llevaA != null ? 3200 : 260 + best.mass * 42; pl.w.add(mano); tEstado = 0; if (lleva != null && jugador) lleva.culpa = 8; if (llevaA != null && jugador) llevaA.culpa = 8;
        pl.son("coge", pos, .6f, 1f); return true;
    }
    private void sujeta() {
        Body b = mano.b; if (b.removed || estado != PIE) { suelta(false); return; }
        float size = lleva != null ? Math.min(.75f, tam(b)) : .3f, d = .42f + size, h = 1.12f + size * .15f; float fx = (float) -Math.sin(yaw), fz = (float) -Math.cos(yaw);
        mano.target.set(pos.x + fx * d, pos.y + h, pos.z + fz * d); b.wake(); if (lleva != null) { b.wx *= .85f; b.wy *= .85f; b.wz *= .85f; }
        if (b.pos(V1).dist(mano.target) > 1.9f) suelta(false);
    }
    static float tam(Body b) { float r = 0; for (Shape s : b.shapes) r = Math.max(r, s.type == Shape.HULL ? Math.min(s.hull.radius, Math.max(s.hull.hx, s.hull.hz) + .02f) : s.r + s.h); return r; }
    public void suelta(boolean lanza) {
        if (mano == null) { lleva = null; llevaA = null; return; }
        Body b = mano.b; pl.w.remove(mano); mano = null;
        if (lanza && !b.removed) { float k = V.clamp(16f - b.mass * .085f, 6.5f, 15f), fx = (float) -Math.sin(yaw), fz = (float) -Math.cos(yaw), up = 3.4f + miraY * 9f; if (llevaA != null) llevaA.cae(fx * k * .75f, up, fz * k * .75f, 0, 0, 0); else { b.setVel(vel.x * .5f + fx * k, vel.y * .3f + up, vel.z * .5f + fz * k); b.wx = az.nextFloat() * 6 - 3; b.wz = az.nextFloat() * 6 - 3; } pl.son("aire", pos, .7f, .8f); if (lleva != null && jugador) lleva.culpa = 8; }
        lleva = null; llevaA = null;
    }
    public float miraY;
    public void lanza() { if (mano != null && tLanza < 0) tLanza = 0; }

    // ------------------------------------------------------------------------------- animation ----

    public void pone(String g, float seg) { gesto = g; tGesto = seg; }
    public V centro(V o) { if (estado == MUNECO) return mu.center(o); return o.set(pos.x, pos.y + (repta() ? .3f : 1.0f), pos.z); }

    private static final float[] A = new float[Pose.N];
    /** From one movement to the next: what was left of the old one dies away like a spring, joint by joint. */
    private final float[] resto = new float[Pose.N], restoV = new float[Pose.N], sale = new float[Pose.N], saleV = new float[Pose.N]; private int clave = -1;
    /** Velocity a moment ago (leaning), and the body shaken by blows and stumbles. */
    private final V velS = new V(), tamb = new V(), tambV = new V(); private float tTrop, miraK, miraG, miraP;
    /** Something upsets its balance: f forwards, l to the right. Only for the eyes: it does not change where it goes. */
    private static float azar() { return Plato.AZV.nextFloat(); }
    public void tropieza(float f, float l) { tambV.x += f; tambV.y += l; }
    /** Works out the posture to draw. k: how far between two physics steps. */
    void anima(float dt, float k) {
        if (tGesto > 0) { tGesto -= dt; if (tGesto <= 0) gesto = "quieto"; }
        if (agacha > 0) agacha = Math.max(0, agacha - dt * 2.7f);
        dib.principal = jugador; cara(dt); float ma = estado == COCHE ? .85f : estado == TREPA ? .7f : mano != null ? .5f : -1; dib.agarra[0] = ma; dib.agarra[1] = ma < 0 && estado == PIE && gesto.equals("megafono") ? .85f : ma;
        if (estado == MUNECO) { mu.read(pose, k); clave = -1; plantado = false; velS.set(vel); pose.skin(dib.bones); corta(); dib.x = pose.pos[0].x; dib.y = pose.pos[0].y; dib.z = pose.pos[0].z; return; }
        float v = (float) Math.sqrt(vel.x * vel.x + vel.z * vel.z), w = 11f; float[] a = A; float fx = (float) -Math.sin(yaw), fz = (float) -Math.cos(yaw); int c = estado * 100000; boolean parado = false;
        if (estado == COCHE) { Gestos.conducir(a, coche == null ? 0 : coche.coche.steerNow * 1.8f); w = 16; }
        else if (estado == CANON) { Gestos.canon(a); w = 24; }
        else if (estado == TREPA) { float p = tEstado / .55f; Gestos.zero(a); Gestos.agachado(a, V.smooth(.35f, .75f, p)); a[Pose.BI] = a[Pose.BD] = 2.6f - 2.4f * V.smooth(.1f, .8f, p); a[Pose.BI + 3] = a[Pose.BD + 3] = .8f; a[Pose.PI] = 1.4f * V.smooth(.2f, .6f, p); a[Pose.PI + 3] = 1.8f * V.smooth(.2f, .6f, p); w = 20; }
        else if (repta()) { Gestos.arrastra(a, fase, estado == LEVANTA ? 0 : v, t); w = 10; c += 6; }
        else if (estado == LEVANTA) { Gestos.levantarse(a, tEstado / dLevanta(), bocaAbajo); w = 20; }
        else if (!enSuelo && aire > .09f) { Gestos.salto(a, vel.y, t); w = 13; c += 1; }
        else if (desliza && enSuelo && v > 6.4f) { Gestos.esqui(a, t, V.clamp((v - 6.4f) * .25f, 0, 1)); c += 5; w = 9; }
        else if (v > .35f && zom && !jugador) { Gestos.zombi(a, fase, V.clamp((float) Math.sqrt(velS.x * velS.x + velS.z * velS.z), v * .6f, v * 1.15f), t); c += 4; w = 12; }
        else if (v > .35f) { float vs = V.clamp((float) Math.sqrt(velS.x * velS.x + velS.z * velS.z), v * .6f, v * 1.15f); if (miedo > 0) { Gestos.susto(a, fase, vs, t); c += 2; } else { Gestos.andar(a, fase, vs, (vel.x * fx + vel.z * fz) / v, (vel.x * -fz + vel.z * fx) / v); c += 3; } w = 15; }
        else { if (zom && gesto.equals("quieto")) Gestos.zombi(a, 0, 0, t); else reposo(a); c += (zom ? 9 : 10) + (gesto.hashCode() & 0xFFFF); w = 8.5f; parado = !gesto.equals("ganar") && !gesto.equals("baile"); }
        if (estado == PIE) {
            if (agacha > 0) { Gestos.agachado(a, agacha * (v > 1 ? .5f : 1f)); w = Math.max(w, 26); }
            if (mano != null || tLanza >= 0) { if (tLanza >= 0) Gestos.lanzar(a, tLanza); else Gestos.llevar(a, Math.min(1, tEstado * 8), miraY * .3f); c += 70000; }
            if (golpe == 4) { Gestos.mordisco(a, tGolpe); w = 18; } else if (golpe >= 0) { Gestos.golpe(a, golpe, tGolpe); w = 26; if (golpe == 2) parado = false; }
        }
        mueve(a, c, w, dt); boolean pie = estado == PIE && !repta(); float[] q = pose.a;
        // leans into what it is about to do, and shakes with the blows
        float pk = V.damp(7, dt); velS.x += (vel.x - velS.x) * pk; velS.z += (vel.z - velS.z) * pk; float ax = vel.x - velS.x, az2 = vel.z - velS.z, inc = 0, lado = 0;
        if (pie && enSuelo) { inc = V.clamp((ax * fx + az2 * fz) * .062f, -.26f, .32f); lado = V.clamp((ax * -fz + az2 * fx) * .055f, -.22f, .22f); }
        for (float r = dt; r > 1e-5f; r -= 1 / 60f) { float h = Math.min(r, 1 / 60f); tambV.x += (-105 * tamb.x - 8.5f * tambV.x) * h; tambV.y += (-105 * tamb.y - 8.5f * tambV.y) * h; tamb.x += tambV.x * h; tamb.y += tambV.y * h; } if (tTrop > 0) tTrop -= dt;
        if (pie) {
            float tx = V.clamp(tamb.x, -.7f, .8f), ty = V.clamp(tamb.y, -.6f, .6f), m = Math.min(1, (float) Math.sqrt(tamb.x * tamb.x + tamb.y * tamb.y + (tambV.x * tambV.x + tambV.y * tambV.y) * .006f) * 1.5f), cp = inc * .45f + tx * .30f;
            q[Pose.CP] += cp; q[Pose.PI] += cp; q[Pose.PD] += cp; q[Pose.EP] += inc * .45f + tx * .65f; q[Pose.HP] -= inc * .6f + tx * .75f; q[Pose.ER] -= ty * .7f; q[Pose.HR] += ty * .45f; q[Pose.CR] -= ty * .2f;
            if (m > .06f && mano == null && golpe < 0) for (int s = 0; s < 2; s++) { int o = s == 0 ? Pose.BI : Pose.BD; q[o] += m * (.35f + .9f * (float) Math.sin(t * 13 + s * 2.6f)); q[o + 1] += m * .95f; q[o + 3] += (.75f - q[o + 3]) * m * .6f; }
        }
        mira(dt, pie && !zom && miedo <= 0 && golpe < 0 && !gesto.equals("megafono") && (parado || v > .35f && v < 2.2f), q);
        pose.solve();
        Body b = cap; if (estado == PIE || estado == LEVANTA) pose.root.set(b.ox + (b.px - b.ox) * k, b.oy + (b.py - b.oy) * k - ALTO, b.oz + (b.pz - b.oz) * k); else pose.root.set(pos);
        pose.rot.axis(0, 1, 0, yaw); if (lado != 0) pose.rot.mul(pose.rot, Q1.axis(0, 0, 1, -lado));
        if (estado == COCHE && coche != null) { Q r = coche.b.rotAt(k, new Q()); V p = coche.b.posAt(k, new V()); V o = r.rot(-.38f, coche.id.equals("rover") ? .36f : .24f, .36f, new V()).add(p); pose.placeAt(o, new Q().mul(r, pose.local[0])); }
        else if (estado == CANON) { pose.placeAt(canonP, canonQ); }
        else { pose.place(enSuelo || estado == LEVANTA || estado == TREPA); }
        if (mezcla < 1f && estado == LEVANTA) {           // from the floor to the first posture of getting up
            float m = V.smooth(0, 1, mezcla); Q wq = new Q(pose.world[0]); V p = new V(pose.pos[0]); Q h = new Q(deQ[0]).nlerp(wq, m); V hp = new V(deP).lerp(p, m); for (int i = 1; i < Esq.N; i++) { Q l = new Q(deQ[i]).nlerp(pose.local[i], m); pose.local[i].set(l); } pose.placeAt(hp, h);
        }
        pies(dt, parado && v < .35f, pie && enSuelo);
        pose.skin(dib.bones); corta(); dib.x = pose.pos[0].x; dib.y = pose.pos[0].y; dib.z = pose.pos[0].z;
    }
    private static final Q Q1 = new Q();
    float dLevanta() { return jugador ? .75f : repta() ? .5f : 1.05f; }
    private void mueve(float[] a, int c, float w, float dt) {
        if (c != clave) { for (int i = 0; i < Pose.N; i++) { resto[i] = clave < 0 ? 0 : sale[i] - a[i]; restoV[i] = clave < 0 ? 0 : saleV[i] * .55f; } clave = c; }
        for (int i = 0; i < Pose.N; i++) {
            float r = i >= Pose.BI && i < Pose.PI ? w * .78f : i >= Pose.HP && i <= Pose.HR ? w * .85f : w, e = (float) Math.exp(-r * dt), n = restoV[i] + r * resto[i]; float x = (resto[i] + n * dt) * e; restoV[i] = (restoV[i] - n * r * dt) * e; resto[i] = x;      // critically damped
            float y = a[i] + x; if (dt > 1e-5f) saleV[i] = V.clamp((y - sale[i]) / dt, -14, 14); sale[i] = y; pose.a[i] = y;
        }
    }
    /** People follow the stuntman with their eyes and heads. */
    private void mira(float dt, boolean puede, float[] q) {
        Actor y = pl.yo; float qk = 0, g = 0, p = 0;
        if (puede && y != null && y != this) { float dx = y.pos.x - pos.x, dy = y.pos.y - pos.y, dz = y.pos.z - pos.z, d = (float) Math.sqrt(dx * dx + dz * dz); g = V.angDiff(yaw, (float) Math.atan2(-dx, -dz)); if (d < 8 && Math.abs(g) < 2.0f && Math.sin(t * .45f) > -.75f) { qk = 1; p = V.clamp((float) Math.atan2(dy, d + .3f), -.6f, .6f); } else g = 0; }
        float m = V.damp(4.5f, dt); miraK += (qk - miraK) * m; if (qk > 0) { miraG += (V.clamp(g, -1.25f, 1.25f) - miraG) * m; miraP += (p - miraP) * m; } if (miraK < .01f) return;
        q[Pose.HY] += (miraG * .72f - q[Pose.HY]) * miraK; q[Pose.EY] += miraG * .22f * miraK; q[Pose.HP] -= miraP * .7f * miraK; dib.face[6] += (V.clamp(-(g - miraG * .94f) * .02f, -.012f, .012f) - dib.face[6]) * miraK; dib.face[7] += (V.clamp(miraP * .3f * .02f, -.006f, .006f) - dib.face[7]) * miraK;
    }
    private boolean plantado; private float hunde; private final float[] sube = new float[2], paso = {-1, -1}; private final V[] pisa = {new V(), new V()}, desde = {new V(), new V()}, ult = {new V(), new V()}, nor = {new V(0, 1, 0), new V(0, 1, 0)}; private static final V T = new V();
    /** Feet on uneven floor. When it stops they stay where they are, and it takes a step if they end up badly placed. */
    private void pies(float dt, boolean parado, boolean suelo) {
        V cam = pl.r.cam.pos; if (!suelo || !jugador && cam.dist(pos) > 22) { plantado = false; sube[0] = sube[1] = hunde = 0; return; }
        float ry = pose.root.y, qk = V.damp(16, dt); int mask = ~(Atrezo.C_ESCOMBRO | Atrezo.C_MUNECO | Atrezo.C_GENTE);
        for (int s = 0; s < 2; s++) {
            V a = pose.pos[s == 0 ? Esq.PIE_I : Esq.PIE_D]; V p = parado && plantado ? pisa[s] : a; World.Hit h = pl.w.ray(p.x, ry + .50f, p.z, 0, -1, 0, .86f, mask, this); float g = h == null || h.ny < .6f ? 0 : V.clamp(h.y - ry, -.32f, .32f); if (Math.abs(g) < .012f) g = 0; sube[s] += (g - sube[s]) * qk;
            T.set(0, 1, 0); if (h != null && h.ny > .7f) T.set(h.nx, h.ny, h.nz); nor[s].lerp(T, qk).norm();
        }
        hunde += (Math.min(0, Math.min(sube[0], sube[1])) - hunde) * qk; if (hunde < -.002f) for (int i = 0; i < Esq.N; i++) pose.pos[i].y += hunde;
        if (parado && !plantado) { plantado = true; for (int s = 0; s < 2; s++) { pisa[s].set(ult[s]); paso[s] = -1; } } else if (!parado) plantado = false;
        for (int s = 0; s < 2; s++) {
            V a = pose.pos[s == 0 ? Esq.PIE_I : Esq.PIE_D]; T.set(a.x, a.y - hunde + sube[s], a.z);
            if (parado) {
                float dx = a.x - pisa[s].x, dz = a.z - pisa[s].z, e = (float) Math.sqrt(dx * dx + dz * dz); if (e > .9f) { pisa[s].set(a); paso[s] = -1; }
                if (paso[s] < 0 && paso[1 - s] < 0 && e > .11f && e >= Math.hypot(pose.pos[s == 0 ? Esq.PIE_D : Esq.PIE_I].x - pisa[1 - s].x, pose.pos[s == 0 ? Esq.PIE_D : Esq.PIE_I].z - pisa[1 - s].z) - .02f) { paso[s] = 0; desde[s].set(pisa[s]); }
                if (paso[s] >= 0) { paso[s] += dt / .24f; float u = V.smooth(0, 1, paso[s]); pisa[s].x = desde[s].x + (a.x - desde[s].x) * u; pisa[s].z = desde[s].z + (a.z - desde[s].z) * u; T.y += .07f * (float) Math.sin(3.1416f * Math.min(1, paso[s])); if (paso[s] >= 1) paso[s] = -1; }
                T.x = pisa[s].x; T.z = pisa[s].z;
            }
            if (T.dist(a) > .004f || nor[s].y < .995f) pose.pierna(s, T, nor[s].y < .995f ? nor[s] : null); ult[s].set(pose.pos[s == 0 ? Esq.PIE_I : Esq.PIE_D]);
        }
    }
    public final V canonP = new V(); public final Q canonQ = new Q();
    void reposo(float[] a) {
        switch (gesto) {
            case "ganar": Gestos.ganar(a, t); break; case "saludo": Gestos.saludo(a, t); break; case "baile": Gestos.baile(a, t); break; case "megafono": Gestos.megafono(a, t); break;
            case "zombi": Gestos.zombi(a, 0, 0, t); break; case "guardia": Gestos.guardia(a, t); break; case "sentado": Gestos.sentado(a, t); break; case "dolor": Gestos.quieto(a, t, 0); a[Pose.EP] = .45f; a[Pose.HP] = .3f; Gestos.arm(a, Pose.BI, .7f, .1f, 0, 1.9f, 0); Gestos.arm(a, Pose.BD, .5f, .1f, 0, 1.9f, 0); break;
            default: Gestos.quieto(a, t, 1);
        }
    }

    private void cara(float dt) {
        parpadea -= dt; float b = parpadea < .13f ? 1f - Math.abs(parpadea - .065f) / .065f : 0f; if (parpadea < 0) parpadea = 1.5f + az.nextFloat() * 4f;
        float so = sonrisa0, bo = 0, ce = 0, cj = 0, oj = 0; if (grito > 0) grito -= dt;
        if (estado == MUNECO) { boolean vuela = aire > .15f; so = -.6f; bo = vuela || grito > 0 ? 1f : .25f; ce = -.8f; cj = vuela ? .9f : .1f; oj = vuela ? 1f : 0f; if (ko || !vuela && tSuelo > .3f && vel.len2() < 4) { b = 1f; bo = .3f; } }
        else if (estado == CANON) { so = -.5f; cj = 1; oj = 1; bo = .5f; ce = -.7f; }
        else if (zom) { so = -.7f; bo = golpe == 4 ? 1 : .35f + .25f * (float) Math.sin(t * 1.7f); ce = -.3f; cj = .5f; oj = .7f; }
        else if (miedo > 0) { so = -.8f; bo = .9f; ce = -1; cj = .8f; oj = 1; }
        else if (golpe >= 0 || gesto.equals("guardia")) { so = -.3f; bo = golpe >= 0 ? .55f : 0; ce = 1f; cj = -.4f; }
        else if (gesto.equals("ganar") || gesto.equals("baile")) { so = 1.2f; bo = .6f; cj = .5f; } else if (gesto.equals("megafono")) bo = .3f + .5f * (float) Math.abs(Math.sin(t * 9)); else if (!enSuelo) { bo = .35f; cj = .5f; } else if (vel.len2() > 16) { bo = .2f; ce = .3f; }
        if (grito > 0) bo = Math.max(bo, .9f); float k = V.damp(16, dt); boca += (bo - boca) * k; sonrisa += (so - sonrisa) * k; ceja += (ce - ceja) * k; cejas += (cj - cejas) * k; ojos += (oj - ojos) * k;
        if (az.nextInt(140) == 0) { mirX = (az.nextFloat() - .5f) * .016f; mirY = (az.nextFloat() - .5f) * .010f; }
        float[] f = dib.face; f[0] = b; f[1] = boca; f[2] = sonrisa; f[3] = ceja; f[4] = cejas; f[5] = ojos; f[6] = mirX; f[7] = mirY;
        for (int i = 0; i < Esq.N; i++) dib.dmg[i] = Math.min(.95f, golpes[i] * .035f + hollin * .55f) + sucio[i]; dib.dmg[15] = zombi;
    }
    public float sonrisa0 = .45f;

    /** Out of the scene for good. */
    void quita() { suelta(false); if (mu != null) { mu.stop(); mu = null; } if (cap.shapes.get(0).body == cap) pl.w.remove(cap); if (coche != null) { coche.dentro = null; coche = null; } }
}
