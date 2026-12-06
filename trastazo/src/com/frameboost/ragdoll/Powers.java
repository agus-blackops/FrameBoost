package com.frameboost.ragdoll;

/**
 * Powers (December update part 2): a black hole that swallows and tears apart everything near it, levitation that
 * lifts an area and slams it down, a fireball and an ice wave. Weapons too: sniper, railgun, flamethrower and
 * grenade launcher.
 */
final class Powers {
    private Powers() { }

    static final int HOLE = 0, LIFT = 1;
    static final float HOLE_TIME = 7f, LIFT_TIME = 5f;

    /** [type, x, y, t] */
    static void start(World w, int type, float x, float y) {
        w.powers.add(new float[]{type, x, y, 0f});
        if (type == HOLE) { w.stats.blackHoles++; if (w.sfx != null) w.sfx.zap(); }
        else if (w.sfx != null) w.sfx.pop();
    }

    static void update(World w, float dt) {
        for (int i = w.powers.size() - 1; i >= 0; i--) {
            float[] pw = w.powers.get(i);
            pw[3] += dt;
            boolean done = pw[0] == HOLE ? hole(w, pw, dt) : lift(w, pw, dt);
            if (done) w.powers.remove(i);
        }
    }

    private static boolean hole(World w, float[] pw, float dt) {
        float x = pw[1], y = pw[2], t = pw[3];
        float k = Math.min(1f, Math.min(t / 0.8f, (HOLE_TIME - t) / 0.6f));
        if (k < 0f) k = 0f;
        for (int i = 0; i < w.sim.bodies.size(); i++) {
            RB b = w.sim.bodies.get(i);
            if (b.invM == 0f) continue;
            float dx = x - b.x, dy = y - b.y, d2 = dx * dx + dy * dy, d = (float) Math.sqrt(d2) + 1f;
            if (d > 1300f) continue;
            float acc = Math.min(9000f, 6.0e7f / (d2 + 6000f)) * k;
            b.vx += (dx / d * acc + dy / d * acc * 0.35f) * dt;      // pulled in, and swirling round
            b.vy += (dy / d * acc - dx / d * acc * 0.35f - w.sim.gravity * 0.6f * k * Math.max(0f, 1f - d / 700f)) * dt;
            if (d < 70f && k > 0.5f && w.rnd.nextFloat() < dt * 10f) consume(w, b);
        }
        if (w.rnd.nextFloat() < dt * 40f) {                       // matter spiralling into it
            float a = w.rnd.nextFloat() * 6.283f, r = 90f + w.rnd.nextFloat() * 160f;
            w.fx.add(Fx.SPARK, x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r, -(float) Math.sin(a) * 300f - (float) Math.cos(a) * 200f, (float) Math.cos(a) * 300f - (float) Math.sin(a) * 200f, 0.5f, 1.6f, w.rnd.nextBoolean() ? 0xFFb48cff : 0xFFffb070);
        }
        w.fx.shake = Math.max(w.fx.shake, 0.18f * k);
        if (t >= HOLE_TIME) { w.explode(x, y, 220f, 1600f, 25f, false); return true; }
        return false;
    }

    /** Something reaches the centre of the black hole: people are torn apart, small things vanish, the rest breaks. */
    private static void consume(World w, RB b) {
        Object u = b.user;
        if (u instanceof Person) {
            Person p = (Person) u;
            for (int k = 0; k < Person.NPARTS; k++) {
                if (p.rb[k] != b || p.gibbed[k]) continue;
                if (k == Person.PELVIS) { if (!p.dead) w.kill(p); w.remove(p); w.stats.swallowed++; return; }
                w.gib(p, k, 0f, 0f, false);
                if (w.fx.gore && p.fleshy()) w.fx.mist(b.x, b.y, 0f, 0f, 4f);
                return;
            }
        } else if (u instanceof Prop) {
            Prop q = (Prop) u;
            if (q.removed || q.fixedMachine() || q.isStruct && q.anchor) return;
            if (World.breakable(q) && Math.max(q.hw, q.hh) > 12f) { w.fracture(q, b.x, b.y); return; }
            if (q.radius() < 60f) { w.fx.sparks(b.x, b.y, 4, 0xFFb48cff); w.remove(q); w.stats.swallowed++; }
        }
    }

    private static boolean lift(World w, float[] pw, float dt) {
        float x = pw[1], y = pw[2], t = pw[3];
        float R = 320f;
        boolean end = t >= LIFT_TIME;
        for (int i = 0; i < w.sim.bodies.size(); i++) {
            RB b = w.sim.bodies.get(i);
            if (b.invM == 0f) continue;
            float dx = b.x - x, dy = b.y - y;
            if (dx * dx + dy * dy > R * R * 1.8f) continue;
            if (end) { b.vy += 1700f; continue; }               // dropped, hard
            b.vy -= w.sim.gravity * 1.25f * dt;
            if (b.vy < -200f) b.vy = -200f;
            b.vx *= 1f - Math.min(0.9f, 1.5f * dt);
            b.w += 1.2f * dt * (dx > 0 ? 1f : -1f);
        }
        if (w.rnd.nextFloat() < dt * 25f) {
            float a = w.rnd.nextFloat() * 6.283f, r = w.rnd.nextFloat() * R;
            w.fx.add(Fx.SPARK, x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r * 0.6f, 0f, -60f, 0.9f, 1.5f, 0xFFb48cff);
        }
        if (end && w.sfx != null) w.sfx.thud(1f);
        return end;
    }

    /** A wave of cold: people in it freeze solid (a hard hit shatters them), fires go out. */
    static void iceWave(World w, float x, float y) {
        float R = 320f;
        w.fx.ring(x, y, R);
        for (int k = 0; k < 40; k++) {
            float a = w.rnd.nextFloat() * 6.283f, sp = 200f + w.rnd.nextFloat() * 400f;
            w.fx.add(Fx.SMOKE, x, y, (float) Math.cos(a) * sp, (float) Math.sin(a) * sp, 0.9f, 10f + w.rnd.nextFloat() * 8f, 0xFFd8f0ff);
        }
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            float dx = e.cx() - x, dy = e.cy() - y;
            if (dx * dx + dy * dy > R * R) continue;
            e.burning = false;
            if (e instanceof Person) { Person p = (Person) e; if (p.kind != Person.CONSCIOUS) Machines.freeze(w, p, 20f); }
        }
        w.stats.frozen++;
        if (w.sfx != null) w.sfx.zap();
    }

    // ------------------------------------------------------------------------------- weapons ---

    /** Railgun: a beam that goes through everything in its path and takes limbs off. */
    static void rail(World w, float x, float y, float dx, float dy) {
        float l = (float) Math.sqrt(dx * dx + dy * dy);
        dx /= l; dy /= l;
        java.util.ArrayList<Sim.Hit> hs = w.sim.ray(x, y, dx, dy, 3200f);
        java.util.ArrayList<Person> cut = new java.util.ArrayList<Person>();
        java.util.ArrayList<Integer> parts = new java.util.ArrayList<Integer>();
        for (int i = 0; i < hs.size(); i++) {
            Object u = hs.get(i).shape.body.user;
            if (!(u instanceof Person)) continue;
            Person p = (Person) u;
            for (int k = 0; k < Person.NPARTS; k++) if (p.rb[k] == hs.get(i).shape.body) { cut.add(p); parts.add(k); }
        }
        w.shoot(null, x, y, dx, dy, 75f, 2600f, 14);
        for (int i = 0; i < cut.size(); i++) {
            Person p = cut.get(i);
            int k = parts.get(i);
            int j = Person.PART_JOINT[k];
            if (j >= 0 && j != Person.WAIST && !p.severed[j] && w.rnd.nextFloat() < 0.65f) w.sever(p, j, p.rb[k].x, p.rb[k].y);
        }
        float room = w.sim.rayRoom(x, y, dx, dy, 3200f);
        w.addArc(x, y, x + dx * room, y + dy * room, 0.25f);
        w.fx.sparks(x + dx * room, y + dy * room, 12, 0xFF9cc8ff);
        w.stats.rails++;
        if (w.sfx != null) w.sfx.zap();
    }

    /** Flamethrower: one puff of the jet (called many times a second while held). */
    static void flamer(World w, float x, float y, float dx, float dy) {
        float l = (float) Math.sqrt(dx * dx + dy * dy);
        dx /= l; dy /= l;
        for (int k = 0; k < 4; k++) {
            float sp = 560f + w.rnd.nextFloat() * 260f;
            w.fx.add(Fx.FLAME, x + w.fx.rr(6f), y + w.fx.rr(6f), dx * sp + w.fx.rr(70f), dy * sp + w.fx.rr(70f) - 30f, 0.45f + w.rnd.nextFloat() * 0.3f, 10f + w.rnd.nextFloat() * 9f, 0xFFff9a1f);
        }
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            float rx = e.cx() - x, ry = e.cy() - y;
            float t = rx * dx + ry * dy;
            if (t < 0f || t > 380f) continue;
            float ex = rx - dx * t, ey = ry - dy * t;
            float rr = 30f + t * 0.22f + e.radius() * 0.5f;
            if (ex * ex + ey * ey > rr * rr) continue;
            w.ignite(e);
            if (e instanceof Person && w.rnd.nextFloat() < 0.2f) { Person p = (Person) e; RB b = p.rb[Person.CHEST]; w.wound(p, Person.CHEST, Person.W_BURN, b.x, b.y, dx, dy, 5f); w.hurt(p, Person.CHEST, 2.5f, b.x, b.y, dx, dy); }
        }
    }

    /** Grenade launcher: a grenade lobbed in an arc that lands on the point and goes off. */
    static void lob(World w, float x, float y, float tx, float ty) {
        Ent g = w.spawn(Items.GRENADE, x, y, 1, 1f);
        if (!(g instanceof Prop)) return;
        Prop q = (Prop) g;
        RB b = q.main();
        float d = (float) Math.hypot(tx - b.x, ty - b.y);
        float T = Math.max(0.45f, Math.min(1.4f, d / 950f));
        b.vx = (tx - b.x) / T;
        b.vy = (ty - b.y) / T - 0.5f * w.sim.gravity * T;
        b.w = 8f;
        q.fuse = T + 0.15f;
        if (w.sfx != null) w.sfx.launch();
    }
}
