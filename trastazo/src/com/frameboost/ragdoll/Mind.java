package com.frameboost.ragdoll;

import java.util.ArrayList;

/**
 * Programmed behaviour: civilians read danger and run, zombies hunt, soldiers shoot hostiles (never through a
 * friendly), medics treat the wounded and do CPR, firefighters put fires out, thugs pick fights;
 * turrets and drones guard the room on their own.
 */
final class Mind {
    private Mind() { }

    static final float THINK = 0.32f;

    // --------------------------------------------------------------------------- perception ----

    static float px(Person p) { return p.rb[Person.PELVIS].x; }
    static float py(Person p) { return p.rb[Person.PELVIS].y; }
    static float cxOf(Ent e) { return e instanceof Person ? ((Person) e).rb[Person.CHEST].x : e.cx(); }
    static float cyOf(Ent e) { return e instanceof Person ? ((Person) e).rb[Person.CHEST].y : e.cy(); }

    static Person nearestHostile(World w, float x, float y, float range, Person self) {
        Person best = null;
        float bd = range;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (!(e instanceof Person) || e == self) continue;
            Person o = (Person) e;
            if (!o.hostile()) continue;
            float dx = o.rb[Person.CHEST].x - x, dy = o.rb[Person.CHEST].y - y;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d < bd) { bd = d; best = o; }
        }
        return best;
    }

    private static Person nearestPrey(World w, Person self, float range) {
        Person best = null;
        float bd = range;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (!(e instanceof Person) || e == self) continue;
            Person o = (Person) e;
            if (o.dead || o.kind == Person.ZOMBIE || o.kind == Person.SKELETON || o.infected > 0f) continue;
            float d = Math.abs(px(o) - px(self)) + Math.abs(py(o) - py(self)) * 0.5f;
            if (d < bd) { bd = d; best = o; }
        }
        return best;
    }

    private static Person nearestVictim(World w, Person self, float range) {
        Person best = null;
        float bd = range;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (!(e instanceof Person) || e == self) continue;
            Person o = (Person) e;
            if (o.dead || o.hostile() || o.kind == Person.SKELETON || o.kind == Person.ZOMBIE) continue;
            float d = Math.abs(px(o) - px(self)) + Math.abs(py(o) - py(self)) * 0.6f;
            if (d < bd) { bd = d; best = o; }
        }
        return best;
    }

    /** Direction (-1/+1) to run from the worst danger around, or 0 when it is safe. */
    static int danger(World w, Person b, boolean hostiles, boolean fire) {
        float x = px(b), y = py(b);
        float best = 0f, fromX = 0f;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (e == b) continue;
            float score = 0f;
            if (e instanceof Person) {
                Person o = (Person) e;
                if (o.hostile() || (o == b.foe && !o.dead)) {
                    if (!hostiles || (b.kind == Person.THUG && o.kind == Person.THUG)) continue;
                    float d = Math.abs(px(o) - x) + Math.abs(py(o) - y) * 0.5f;
                    if (d < 520f) score = 1.5f - d / 520f;
                } else if (fire && o.burning) {
                    float d = (float) Math.hypot(o.cx() - x, o.cy() - y) - 60f;
                    if (d < 200f) score = 0.8f - Math.max(0f, d) / 400f;
                }
                fromX = o.cx();
            } else {
                Prop q = (Prop) e;
                if (q.explosive && q.fuse > 0f && q.fuse < 4.5f) {
                    float d = (float) Math.hypot(q.cx() - x, q.cy() - y), r = q.blastR * 1.1f;
                    if (d < r) score = 1.8f - d / r;
                } else if (fire && q.burning) {
                    float d = (float) Math.hypot(q.cx() - x, q.cy() - y) - q.radius();
                    if (d < 200f) score = 0.8f - Math.max(0f, d) / 400f;
                }
                fromX = q.cx();
            }
            if (score > best) { best = score; fromX = e.cx(); }
        }
        if (best <= 0f) return 0;
        int run = fromX > x ? -1 : 1;
        if (run < 0 && x < w.sim.wallL + 130f) run = 1;
        if (run > 0 && x > w.sim.wallR - 130f) run = -1;
        return run;
    }

    private static boolean flee(World w, Person b, boolean hostiles, boolean fire) {
        int run = danger(w, b, hostiles, fire);
        if (run == 0) return false;
        b.walk = run; b.run = true; b.armsUp = true; b.target = null;
        b.mood = "Huyendo";
        return true;
    }

    static boolean armsWork(Person p) { return p.armWorks(); }

    private static void aimAt(Person p, float x, float y) {
        RB ch = p.rb[Person.CHEST];
        float sx = ch.localToWorldX(0, -14f * p.scale), sy = ch.localToWorldY(0, -14f * p.scale);
        float dx = x - sx, dy = y - sy, l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l < 1f) return;
        p.aimX = dx / l; p.aimY = dy / l;
        p.aim = true;
    }

    // ------------------------------------------------------------------------------- decisions ---

    static void think(World w, Person p) {
        if (p.puppetT > 0f && p.puppeteer != null && !p.puppeteer.dead && !p.puppeteer.removed) { Conscious.puppet(w, p); return; }
        switch (p.kind) {
            case Person.CONSCIOUS: Conscious.think(w, p); break;
            case Person.HUMAN: civilian(w, p); break;
            case Person.SOLDIER: soldier(w, p); break;
            case Person.MEDIC: medic(w, p); break;
            case Person.FIREFIGHTER: firefighter(w, p); break;
            case Person.THUG: thug(w, p); break;
            case Person.ZOMBIE: zombie(w, p); break;
            case Person.RUSTMAN: rustman(w, p); break;
            case Person.ROBOT: p.mood = "En espera"; break;
            default: p.mood = ""; break;
        }
    }

    private static void civilian(World w, Person p) {
        // IA mejorada: El Consciente at work is terrifying; when in danger, run to a soldier and hide behind him
        Person horror = null;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (e instanceof Person && ((Person) e).kind == Person.CONSCIOUS && !((Person) e).dead && Math.abs(Mind.px((Person) e) - px(p)) < 650f) { horror = (Person) e; break; }
        }
        if (horror != null && horror.victim != null && horror.victim != p) {
            p.walk = px(horror) > px(p) ? -1 : 1; p.run = true; p.armsUp = true; p.target = null;
            p.mood = "Aterrado";
            return;
        }
        int run = danger(w, p, true, true);
        if (run != 0) {
            Person guard = null;
            float bd = 900f;
            for (int i = 0; i < w.ents.size(); i++) {
                Ent e = w.ents.get(i);
                if (!(e instanceof Person) || e == p) continue;
                Person o = (Person) e;
                if (o.kind != Person.SOLDIER || o.dead || !o.able) continue;
                float d = (px(o) - px(p)) * run;               // only soldiers on the side it runs to
                if (d > -40f && d < bd) { bd = d; guard = o; }
            }
            if (guard != null) {
                float spot = px(guard) + run * 70f;           // behind the soldier
                float dx = spot - px(p);
                p.walk = Math.abs(dx) > 30f ? (dx > 0 ? 1 : -1) : 0; p.run = true; p.target = null;
                p.mood = "Se esconde tras el soldado";
                return;
            }
        }
        if (flee(w, p, true, true)) return;
        if (p.panicT <= 0f) {           // CortexIA 3.5: panic spreads from person to person
            for (int i = 0; i < w.ents.size(); i++) {
                Ent e = w.ents.get(i);
                if (!(e instanceof Person) || e == p) continue;
                Person o = (Person) e;
                if (o.kind == Person.HUMAN && !o.dead && o.panicT > 1.5f && Math.abs(px(o) - px(p)) < 260f) { p.panicT = o.panicT * 0.6f; p.alarmX = o.alarmX; break; }
            }
        }
        if (p.panicT > 0f) {            // something horrible happened nearby: run away from it
            p.walk = p.alarmX > px(p) ? -1 : 1; p.run = true; p.armsUp = true; p.target = null;
            p.mood = "Pánico";
            return;
        }
        if (p.burning) { p.walk = w.rnd.nextBoolean() ? 1 : -1; p.run = true; p.armsUp = true; p.mood = "¡Se quema!"; return; }
        // curiosity: some people go and open a fridge, others stand and stare at a body
        if (p.group % 2 == 0) {
            Prop fr = nearest(w, p, 320f, Items.FRIDGE, false);
            if (fr != null) {
                float dx = fr.cx() - px(p);
                if (Math.abs(dx) < 70f) { w.toggleFridge(fr); p.mood = "Abre el refrigerador"; return; }
                p.walk = dx > 0 ? 1 : -1; p.mood = "Curioseando";
                return;
            }
        }
        if (p.group % 3 == 0) {
            Person body = null;
            float bd = 420f;
            for (int i = 0; i < w.ents.size(); i++) {
                Ent e = w.ents.get(i);
                if (!(e instanceof Person) || e == p) continue;
                Person o = (Person) e;
                if (!o.dead || o.removed || !o.organic()) continue;
                float d = Math.abs(px(o) - px(p));
                if (d < bd) { bd = d; body = o; }
            }
            if (body != null) {
                float dx = px(body) - px(p);
                if (Math.abs(dx) > 130f) p.walk = dx > 0 ? 1 : -1;
                p.mood = Math.abs(dx) > 130f ? "Se acerca a mirar" : "Mira el cuerpo";
                return;
            }
        }
        p.mood = "Tranquilo";
    }

    /** Nearest prop of a type (optionally only machines that are on / fridges that are shut). */
    private static Prop nearest(World w, Person p, float range, int type, boolean open) {
        Prop best = null;
        float bd = range;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (!(e instanceof Prop)) continue;
            Prop q = (Prop) e;
            if (q.type != type || q.removed || (type == Items.FRIDGE && q.on != open)) continue;
            float d = Math.abs(q.cx() - px(p));
            if (d < bd && Math.abs(q.cy() - py(p)) < 200f) { bd = d; best = q; }
        }
        return best;
    }

    /**
     * Movement sense, applied after every decision: back off from running saws, crushers, Tesla coils and spikes,
     * and hop over low obstacles (turn round at tall ones). Zombies do not care about hazards.
     */
    static void avoid(World w, Person p) {
        if (p.walk == 0 || !p.able || !p.upright() || p.held) return;
        RB pel = p.rb[Person.PELVIS], ch = p.rb[Person.CHEST];
        int d = p.walk;
        float s = p.scale;
        if (p.kind != Person.ZOMBIE && p.kind != Person.RUSTMAN) {
            for (int i = 0; i < w.ents.size(); i++) {
                Ent e = w.ents.get(i);
                if (!(e instanceof Prop)) continue;
                Prop q = (Prop) e;
                boolean hazard = (q.type == Items.SAW && q.on) || q.type == Items.SPIKES || (q.type == Items.CRUSHER && q.on) || (q.type == Items.TESLA && q.on) || (q.type == Items.RUSTBAR && q.on) || (q.type == Items.FLAMEJET && q.on) || (q.type == Items.LASER && q.on) || (q.type == Items.GUILLOTINE && q.on);
                if (!hazard || q.removed || Math.abs(q.cy() - pel.y) > 300f) continue;
                float reach = q.type == Items.TESLA ? 300f : (q.type == Items.SPIKES ? 110f : 170f);
                float dx = (q.cx() - pel.x) * d;
                float half = q.type == Items.CRUSHER ? q.hw : (q.type == Items.SPIKES ? q.hw : (q.type == Items.RUSTBAR ? 24f : (q.type == Items.LASER ? 125f : (q.type == Items.GUILLOTINE ? 50f : 34f))));
                if (dx > -half && dx - half < reach) { p.walk = -d; p.mood = "Evita el peligro"; return; }
            }
        }
        if (p.jumpCd > 0f) return;
        float len = 62f * s;
        float lowY = pel.y + 38f * s, highY = ch.y - 40f * s;
        float lowT = blockedAt(w, p, pel.x, lowY, d, len), highT = blockedAt(w, p, pel.x, highY, d, len + 20f);
        if (lowT < 0f) return;
        if (highT < 0f) {               // low enough to jump
            for (RB b : p.rb) b.applyImpulse(d * b.m * 170f, -b.m * 700f, b.x, b.y);
            p.jumpCd = 1.4f;
            p.mood = "Salta el obstáculo";
        } else if (p.kind != Person.ZOMBIE && p.target == null) {
            p.walk = -d; p.mood = "Da la vuelta";
        }
    }

    /** Distance to the first solid thing ahead at a height (ignores people, animals, machines and loose gibs), or -1. */
    private static float blockedAt(World w, Person p, float x, float y, int dir, float len) {
        ArrayList<Sim.Hit> hs = w.sim.ray(x, y, dir, 0f, len);
        for (int i = 0; i < hs.size(); i++) {
            Object u = hs.get(i).shape.body.user;
            if (u == p || u instanceof Person) continue;
            if (u instanceof Prop) {
                Prop q = (Prop) u;
                if (q.animal() || q.fixedMachine() || q.gib || q.type == Items.POOP || q.type == Items.BALLOON) continue;
                if (q.type == Items.FRIDGE && "Curioseando".equals(p.mood)) continue;      // walking up to open it
            }
            return hs.get(i).t;
        }
        return -1f;
    }

    private static void zombie(World w, Person p) {
        p.armsForward = true;
        Person prey = nearestPrey(w, p, 1500f);
        // IA mejorada: they smell blood (the wounded are picked first) and rush the last stretch
        float best = 1e9f;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (!(e instanceof Person) || e == p) continue;
            Person o = (Person) e;
            if (o.dead || o.kind == Person.ZOMBIE || o.kind == Person.SKELETON || o.infected > 0f) continue;
            float d = Math.abs(px(o) - px(p)) + Math.abs(py(o) - py(p)) * 0.5f;
            if (d > 1500f) continue;
            float score = d * (0.55f + 0.45f * Math.min(1f, o.blood / Math.max(1f, o.maxBlood)));
            if (score < best) { best = score; prey = o; }
        }
        if (prey != null && Math.abs(px(prey) - px(p)) < 380f) p.run = true;
        p.target = prey;
        if (prey == null) {
            if (w.noiseT > 0f && Math.abs(w.noiseX - px(p)) > 60f) { p.walk = w.noiseX > px(p) ? 1 : -1; p.mood = "Oye ruido"; return; }   // CortexIA 3.5
            p.mood = "Merodeando"; return;
        }
        p.mood = "Cazando";
        float dx = px(prey) - px(p);
        if (Math.abs(dx) > 38f * p.scale) p.walk = dx > 0 ? 1 : -1;
        if (Math.abs(dx) < 80f * p.scale && Math.abs(py(prey) - py(p)) < 130f && p.biteCd <= 0f) bite(w, p, prey);
    }

    /** The Rust Man hunts anyone alive (zombies too): his claws tear them up, and the rust gets into the wounds. */
    private static void rustman(World w, Person p) {
        p.armsForward = true;
        Person prey = null;
        float bd = 1800f;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (!(e instanceof Person) || e == p) continue;
            Person o = (Person) e;
            if (o.dead || o.kind == Person.RUSTMAN || o.kind == Person.SKELETON || o.rustT >= 0f) continue;     // the infected will join him: leave them
            float d = Math.abs(px(o) - px(p)) + Math.abs(py(o) - py(p)) * 0.5f;
            if (d < bd) { bd = d; prey = o; }
        }
        p.target = prey;
        if (prey == null) { p.mood = "Merodeando"; return; }
        p.mood = "Cazando";
        float dx = px(prey) - px(p);
        if (Math.abs(dx) > 40f * p.scale) { p.walk = dx > 0 ? 1 : -1; p.run = Math.abs(dx) > 260f; }
        if (Math.abs(dx) < 95f * p.scale && Math.abs(py(prey) - py(p)) < 140f && p.biteCd <= 0f) claw(w, p, prey);
    }

    /** One swipe of the claws: deep cuts, sometimes a limb, and the rust gets in. */
    private static void claw(World w, Person r, Person v) {
        r.biteCd = 0.65f;
        r.punch = true; r.punchT = 0.25f;
        int[] hits = {Person.CHEST, Person.UARM_F, Person.UARM_B, Person.THIGH_F, Person.HEAD, Person.PELVIS};
        int part = hits[w.rnd.nextInt(hits.length)];
        while (v.gibbed[part]) part = (part + 1) % Person.NPARTS;
        RB t = v.rb[part];
        float dir = r.dir;
        for (int k = 0; k < 3; k++) w.wound(v, part, Person.W_CUT, t.x + w.fx.rr(6f), t.y + (k - 1) * 5f, dir, -0.3f + k * 0.3f, 6f);
        w.hurt(v, part, 17f, t.x, t.y, dir, -0.2f);
        t.applyImpulse(dir * 3.2e5f, -1.4e5f, t.x, t.y);
        w.fx.sparks(t.x, t.y, 4, 0xFFffd25a);
        int j = Person.PART_JOINT[part];
        if (j >= 0 && j != Person.WAIST && !v.severed[j] && w.rnd.nextFloat() < 0.18f) w.sever(v, j, t.x, t.y);
        if (v.dead) { w.stats.rustKills++; return; }
        if (w.rnd.nextFloat() < 0.7f && w.infectRust(v)) w.fx.sparks(t.x, t.y, 6, 0xFFff9a3a);
    }

    private static void bite(World w, Person z, Person v) {
        z.biteCd = 0.9f;
        if (v.organic()) v.bitten = true;
        RB target = v.rb[Person.CHEST];
        w.hurt(v, Person.CHEST, 7f, target.x, target.y, z.dir, -0.2f);
        if (v.organic()) v.bleed[Person.CHEST] = Math.max(v.bleed[Person.CHEST], 4f);
        target.applyImpulse(z.dir * 2.4e5f, -1.2e5f, target.x, target.y);
        z.rb[Person.HEAD].applyImpulse(z.dir * 0.9e5f, 0.3e5f, z.rb[Person.HEAD].x, z.rb[Person.HEAD].y);
        if (v.organic() && v.dead && v.infected < 0f) v.infected = 3f;
        else if (v.organic() && v.blood < 35f && v.infected < 0f) v.infected = 4f;
    }

    private static boolean clearShot(World w, Person self, float x, float y, float dx, float dy, float len) {
        ArrayList<Sim.Hit> hs = w.sim.ray(x, y, dx, dy, len);
        for (int i = 0; i < hs.size(); i++) {
            Object u = hs.get(i).shape.body.user;
            if (u == self) continue;
            if (u instanceof Person) { Person o = (Person) u; return o.hostile() || o.dead; }
            if (u instanceof Prop) { Prop q = (Prop) u; if (q.machine() || q.type == Items.PLATFORM) return false; }
        }
        return true;
    }

    private static float wristX(Person p) { RB f = p.rb[Person.FARM_F]; return f.localToWorldX(0, 11f * p.scale + 4f); }
    private static float wristY(Person p) { RB f = p.rb[Person.FARM_F]; return f.localToWorldY(0, 11f * p.scale + 4f); }
    private static float armDirX(Person p) { return -(float) Math.sin(p.rb[Person.FARM_F].a); }
    private static float armDirY(Person p) { return (float) Math.cos(p.rb[Person.FARM_F].a); }

    private static void soldier(World w, Person p) {
        if (flee(w, p, false, false)) return;
        if (!armsWork(p)) { if (!flee(w, p, true, true)) p.mood = "Herido"; return; }
        RB ch = p.rb[Person.CHEST];
        Person t = nearestHostile(w, ch.x, ch.y, 1500f, p);
        p.target = t;
        if (t == null) { p.mood = "Patrullando"; return; }
        float dx = t.rb[Person.CHEST].x - ch.x, adx = Math.abs(dx);
        if (adx < 90f * p.scale && Math.abs(t.rb[Person.CHEST].y - ch.y) < 120f) {
            if (!p.punch && p.shotCd <= 0f) strike(w, p, t, 11f, 2.2e5f);
            p.mood = "Culatazo";
            return;
        }
        if (adx > 950f) { p.walk = dx > 0 ? 1 : -1; p.mood = "Avanzando"; }
        // IA mejorada: a grenade into a group, and a step back from a zombie that gets too close
        if (p.grenadeCd <= 0f && adx > 330f && adx < 900f && p.upright()) {
            int near = 0;
            for (int i = 0; i < w.ents.size(); i++) {
                Ent e = w.ents.get(i);
                if (e instanceof Person && ((Person) e).hostile() && Math.abs(cxOf(e) - t.rb[Person.CHEST].x) < 230f) near++;
            }
            boolean friendly = false;
            for (int i = 0; i < w.ents.size(); i++) {
                Ent e = w.ents.get(i);
                if (e instanceof Person && e != p && !((Person) e).hostile() && !((Person) e).dead && Math.abs(cxOf(e) - t.rb[Person.CHEST].x) < 260f) friendly = true;
            }
            if (near >= 3 && !friendly) {
                p.grenadeCd = 9f;
                p.punch = true; p.punchT = 0.3f;
                Powers.lob(w, wristX(p), wristY(p) - 30f, t.rb[Person.CHEST].x, t.rb[Person.CHEST].y);
                w.stats.grenades++;
                p.mood = "¡Granada!";
                return;
            }
        }
        if (t.kind == Person.ZOMBIE && adx < 230f && adx > 90f * p.scale && p.shotCd > 0.1f) { p.walk = dx > 0 ? -1 : 1; p.mood = "Retrocede"; return; }
        RB tg = t.rb[Person.HEAD];
        float tx = tg.x + tg.vx * 0.05f, ty = tg.y + tg.vy * 0.05f;
        aimAt(p, tx, ty);
        if (p.walk != 0) return;
        if (p.reloadT > 0f) { p.mood = "Recargando"; return; }
        if (p.shotCd > 0f) { p.mood = "Apuntando"; return; }
        if (!p.upright() || p.dir != (dx > 0 ? 1 : -1)) return;
        // fire only when the arm really points at the target
        float ax = armDirX(p), ay = armDirY(p);
        if (ax * p.aimX + ay * p.aimY < 0.985f) { p.mood = "Apuntando"; return; }
        float mx = wristX(p) + ax * 26f * p.scale, my = wristY(p) + ay * 26f * p.scale;
        float dist = (float) Math.hypot(tx - mx, ty - my);
        if (!clearShot(w, p, mx, my, ax, ay, dist + 40f)) { p.mood = "¡Civil en la línea!"; return; }
        if (adx > 520f) { p.kneel = true; p.mood = "Dispara agachado"; }   // CortexIA 3.5: steadier from a knee
        float spread = (w.rnd.nextFloat() - 0.5f) * (adx > 520f ? 0.025f : 0.05f);
        float ca = (float) Math.cos(spread), sa = (float) Math.sin(spread);
        w.shoot(p, mx, my, ax * ca - ay * sa, ax * sa + ay * ca, 24f, 780f, 1);
        if (w.sfx != null) w.sfx.shot();
        p.ammo--;
        p.shotCd = 0.24f + w.rnd.nextFloat() * 0.12f;
        if (p.ammo <= 0) p.reloadT = 1.8f;
        RB hand = p.rb[Person.FARM_F];
        hand.applyImpulse(-ax * 3.5e4f, -ay * 3.5e4f - 0.8e4f, hand.x, hand.y);
        w.fx.add(Fx.GLOW, mx, my, 0, 0, 0.06f, 15f, 0xFFfff0b0);
        p.mood = "Disparando";
    }

    static void strike(World w, Person p, Person t, float dmg, float power) {
        p.punch = true; p.punchT = 0.28f;
        if (t != p) { t.foe = p; t.foeT = 20f; }            // CortexIA 3.5: it remembers who hit it
        p.shotCd = 0.65f + w.rnd.nextFloat() * 0.3f;
        aimAt(p, t.rb[Person.HEAD].x, t.rb[Person.HEAD].y + 10f);
        int part = w.rnd.nextFloat() < 0.55f ? Person.HEAD : Person.CHEST;
        RB hit = t.rb[part];
        hit.applyImpulse(p.dir * power, -power * 0.3f, hit.x, hit.y);
        t.rb[Person.CHEST].applyImpulse(p.dir * power * 0.4f, -15000f, t.rb[Person.CHEST].x, t.rb[Person.CHEST].y);
        w.hurt(t, part, dmg, hit.x, hit.y, p.dir, -0.2f);
        if (t.kind == Person.ROBOT) w.fx.sparks(hit.x, hit.y, 4, 0xFFffd25a);
        w.fx.add(Fx.GLOW, hit.x, hit.y, 0, 0, 0.08f, 18f, 0xFFffffff);
        if (w.sfx != null) w.sfx.thud(0.6f);
        w.rumble += 0.04f;
    }

    private static boolean needsCare(Person o) {
        if (!o.organic() || o.infected > 0f || o.bitten) return false;
        if (o.dead) return o.intact() && o.acid <= 0f;
        if (o.blood < o.maxBlood * 0.8f || o.ko > 0.5f || o.legsBroken()) return true;
        for (int i = 0; i < Person.NPARTS; i++) if (o.bleed[i] > 0f || o.broken[i] || o.hp[i] < Person.maxHp(o, i) * 0.6f) return true;
        return false;
    }

    private static void medic(World w, Person p) {
        Person z = nearestHostile(w, px(p), py(p), 320f, p);
        if (z != null || danger(w, p, false, true) != 0) { flee(w, p, true, true); p.work = 0f; return; }
        Person t = p.target instanceof Person ? (Person) p.target : null;
        if (t == null || t.removed || !needsCare(t)) {
            t = null;
            float bd = 1800f;
            for (int i = 0; i < w.ents.size(); i++) {
                Ent e = w.ents.get(i);
                if (!(e instanceof Person) || e == p) continue;
                Person o = (Person) e;
                if (!needsCare(o)) continue;
                float d = Math.abs(px(o) - px(p)) + Math.abs(py(o) - py(p)) * 0.5f;
                if (o.dead) d *= 1.3f;
                if (d < bd) { bd = d; t = o; }
            }
            if (t != p.target) p.work = 0f;
            p.target = t;
        }
        if (t == null) { p.mood = "Esperando pacientes"; p.work = 0f; return; }
        // walk to the nearest part of the patient
        RB spot = t.rb[Person.CHEST];
        for (int idx : new int[]{Person.PELVIS, Person.HEAD}) if (Math.abs(t.rb[idx].x - px(p)) < Math.abs(spot.x - px(p))) spot = t.rb[idx];
        float dx = spot.x - px(p);
        if (Math.abs(dx) > 90f * p.scale || Math.abs(spot.y - py(p)) > 170f) {
            p.walk = dx > 0 ? 1 : -1;
            p.run = t.dead;
            p.mood = t.dead ? "Corre a reanimar" : "Va a curar";
            return;
        }
        p.reach = true; p.reachX = spot.x; p.reachY = spot.y - 4f; p.kneel = true;
        p.work += THINK;
        int col = 0xFF6dff8a;
        if (t.dead) {
            p.mood = "Reanimando (RCP)";
            RB c = t.rb[Person.CHEST];
            c.applyImpulse(0f, 1.1e5f, c.x, c.y);
            if (p.work > 4f) {
                w.heal(t);
                t.blood = t.maxBlood * 0.5f;
                t.dead = false; t.ko = 2.5f; t.tone = 0f;
                w.stats.revives++;
                w.fx.add(Fx.GLOW, c.x, c.y, 0, 0, 0.5f, 60f, 0xFF7fd1ff);
                if (w.sfx != null) w.sfx.pop();
                p.work = 0f; p.target = null;
                return;
            }
            col = 0xFF7fd1ff;
        } else {
            p.mood = "Curando";
            t.blood = Math.min(t.maxBlood, t.blood + 9f);
            for (int i = 0; i < Person.NPARTS; i++) t.bleed[i] = Math.max(0f, t.bleed[i] - 2f);
            if (p.work > 2.5f) {
                w.heal(t);
                p.work = 0f; p.target = null;
                if (w.sfx != null) w.sfx.pop();
            }
        }
        w.fx.add(Fx.SPARK, spot.x + w.fx.rr(14), spot.y + w.fx.rr(14), w.fx.rr(40), -60f - w.fx.rf() * 50f, 0.5f, 2.2f, col);
    }

    private static void firefighter(World w, Person p) {
        if (flee(w, p, true, false)) return;
        Ent t = null;
        float bd = 1800f;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent o = w.ents.get(i);
            if (!o.burning || o == p) continue;
            float d = Math.abs(o.cx() - px(p)) + Math.abs(o.cy() - py(p)) * 0.5f;
            if (d < bd) { bd = d; t = o; }
        }
        p.target = t;
        if (t == null) { p.mood = "De guardia"; return; }
        float dx = t.cx() - p.rb[Person.CHEST].x;
        if (Math.abs(dx) > 210f + t.radius()) { p.walk = dx > 0 ? 1 : -1; p.run = true; p.mood = "¡Al fuego!"; return; }
        aimAt(p, t.cx(), t.cy());
        p.mood = "Apagando el fuego";
    }

    private static void thug(World w, Person p) {
        if (p.blood < p.maxBlood * 0.35f) { flee(w, p, true, true); p.mood = "Huyendo"; return; }
        if (flee(w, p, false, true)) return;
        Person z = nearestHostile(w, p.rb[Person.CHEST].x, p.rb[Person.CHEST].y, 260f, p);
        if (z != null && z.kind == Person.ZOMBIE) { p.walk = px(z) > px(p) ? -1 : 1; p.run = true; p.mood = "Huyendo"; return; }
        Person t = nearestVictim(w, p, 1400f);
        if (p.foe != null && !p.foe.dead && !p.foe.removed && Math.abs(px(p.foe) - px(p)) < 1200f && p.foe.kind != Person.CONSCIOUS) t = p.foe;   // CortexIA 3.5: revenge
        // IA mejorada: a thug joins a mate who is already in a fight
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (!(e instanceof Person) || e == p) continue;
            Person o = (Person) e;
            if (o.kind == Person.THUG && !o.dead && o.target instanceof Person && !((Person) o.target).dead && Math.abs(px(o) - px(p)) < 600f) { t = (Person) o.target; break; }
        }
        p.target = t;
        if (t == null) { p.mood = "Aburrido"; return; }
        float dx = t.rb[Person.CHEST].x - p.rb[Person.CHEST].x;
        if (Math.abs(dx) > 64f * p.scale || Math.abs(t.rb[Person.CHEST].y - p.rb[Person.CHEST].y) > 120f) {
            p.walk = dx > 0 ? 1 : -1;
            p.run = Math.abs(dx) < 330f;
            p.mood = "Buscando pelea";
            return;
        }
        p.mood = "Pegando";
        p.walkIdleGuard = true;
        if (!p.punch && p.shotCd <= 0f && armsWork(p)) strike(w, p, t, 9f + w.rnd.nextFloat() * 5f, 2.0e5f);
    }

    // ----------------------------------------------------------------------------- continuous ----

    /** Per frame: the firefighter's hose. */
    static void tick(World w, Person p, float dt) {
        if (p.grenadeCd > 0f) p.grenadeCd -= dt;
        if (p.kind == Person.CONSCIOUS) Conscious.tick(w, p, dt);
        if (p.puppetT > 0f) {
            p.puppetT -= dt;
            if (!p.dead && p.puppeteer != null && !p.puppeteer.dead) { p.ko = 0f; p.tone = Math.max(p.tone, 1f); }   // the strings hold it up
            if (p.puppetT <= 0f) p.puppeteer = null;
        }
        if (p.kind == Person.FIREFIGHTER && p.aim && p.target != null && p.target.burning && p.able && armsWork(p)) {
            float s = p.scale;
            float hx = wristX(p), hy = wristY(p);
            float ax = armDirX(p), ay = armDirY(p);
            int n = (int) (60f * dt + w.rnd.nextFloat());
            for (int k = 0; k < n; k++) {
                float sp = 620f + w.fx.rf() * 160f;
                w.fx.water(hx, hy, ax * sp + w.fx.rr(50), ay * sp - 90f + w.fx.rr(50));
            }
            float reach = 320f * s;
            for (int i = 0; i < w.ents.size(); i++) {
                Ent o = w.ents.get(i);
                if (!o.burning) continue;
                float rx = o.cx() - hx, ry = o.cy() - hy;
                float t = Math.max(0f, Math.min(reach, rx * ax + ry * ay));
                float ex = rx - ax * t, ey = ry - ay * t, rr = o.radius() + 34f;
                if (ex * ex + ey * ey > rr * rr) continue;
                o.burnT -= dt * 12f;
                if (w.rnd.nextFloat() < dt * 12f) w.fx.smoke(o.cx() + w.fx.rr(o.radius()), o.cy() - 10f, 8f, 0xFFd8dde3);
                if (o instanceof Prop && ((Prop) o).explosive && ((Prop) o).fuse > 0f && ((Prop) o).type != Items.GRENADE && ((Prop) o).type != Items.DYNAMITE) ((Prop) o).fuse = -1f;
                if (o.burnT <= 0.5f) { o.burning = false; o.burnT = 0f; w.stats.fires++; }
            }
        }
    }

    // ----------------------------------------------------------------------------- machines ------

    private static float wrap(float a) {
        while (a > Math.PI) a -= 2f * (float) Math.PI;
        while (a < -Math.PI) a += 2f * (float) Math.PI;
        return a;
    }

    /** Every physics step. */
    static void machineStep(World w, Prop m, float dt) {
        RB b = m.main();
        switch (m.type) {
            case Items.THRUSTER:
                if (m.thrust) {
                    float ux = (float) Math.sin(b.a), uy = (float) -Math.cos(b.a);
                    float along = b.vx * ux + b.vy * uy;
                    if (along < 1500f) { b.fx += ux * 3.0e7f; b.fy += uy * 3.0e7f; }
                }
                break;
            case Items.DRONE: {
                if (m.dead || !m.on) { b.gravScale = 1f; break; }
                b.gravScale = 1f;
                float ax = clampF(9f * (m.goalX - b.x) - 4.5f * b.vx, -1400f, 1400f);
                float ay = clampF(14f * (m.goalY - b.y) - 6f * b.vy - w.sim.gravity, -5200f, 5200f);
                b.fx += b.m * ax; b.fy += b.m * ay;
                float tilt = clampF(ax * 0.0002f, -0.25f, 0.25f);
                float tq = -70f * (b.a - tilt) - 12f * b.w;
                b.tq += b.I * tq;
                break;
            }
            case Items.TURRET:
                if (m.aimJoint != null && !m.dead) {
                    Joint j = m.aimJoint;
                    m.aimJoint.muscle = m.on;
                    float want = m.aimA - j.a.a - j.ref;
                    float cur = j.angle();
                    while (want - cur > Math.PI) want -= 2f * (float) Math.PI;
                    while (want - cur < -Math.PI) want += 2f * (float) Math.PI;
                    // integral trim removes the small sag of the soft muscle
                    float err = wrap(m.aimA - m.barrel.a);
                    m.trim = clampF(m.trim + err * 3f * dt, -0.4f, 0.4f);
                    j.target = want + m.trim;
                    j.limit = false;
                }
                break;
            default: break;
        }
    }

    private static float clampF(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }

    /** Every frame: look for hostiles and shoot. */
    static void machineThink(World w, Prop m, float dt) {
        if (m.shotCd > 0f) m.shotCd -= dt;
        if (m.reloadT > 0f) { m.reloadT -= dt; if (m.reloadT <= 0f) m.ammo = 12; }
        if (m.dead) {
            if (w.rnd.nextFloat() < dt * 6f) w.fx.smoke(m.cx(), m.cy() - 6f, 7f, 0xFF3c3c3c);
            return;
        }
        if (!m.on) { m.target = null; m.mood = "Apagado"; return; }
        m.thinkT -= dt;
        if (m.type == Items.TURRET) turret(w, m, dt);
        else drone(w, m, dt);
    }

    private static void turret(World w, Prop m, float dt) {
        RB gun = m.barrel;
        if (gun == null) return;
        float gx = gun.x, gy = gun.y;
        if (m.thinkT <= 0f) {
            m.thinkT = 0.2f;
            Person t = nearestHostile(w, gx, gy, 1500f, null);
            if (t != null) {
                float dx = t.rb[Person.CHEST].x - gx, dy = t.rb[Person.CHEST].y - gy, d = (float) Math.hypot(dx, dy);
                ArrayList<Sim.Hit> hs = w.sim.ray(gx + dx / d * 40f, gy + dy / d * 40f, dx / d, dy / d, d);
                boolean clear = true;
                for (int i = 0; i < hs.size(); i++) {
                    Object u = hs.get(i).shape.body.user;
                    if (u == m) continue;
                    if (u instanceof Person) { clear = ((Person) u).hostile() || ((Person) u).dead; break; }
                    if (u instanceof Prop && (((Prop) u).machine() || ((Prop) u).type == Items.PLATFORM)) { clear = false; break; }
                }
                m.target = clear ? t : null;
            } else m.target = null;
        }
        Ent t = m.target;
        if (t != null && (t.removed || (t instanceof Person && !((Person) t).hostile()))) t = m.target = null;
        if (t == null) {
            m.work += dt;
            m.aimA = (m.homeDir() > 0 ? 0f : (float) Math.PI) + (float) Math.sin(m.work * 0.8f) * 0.7f * (m.homeDir() > 0 ? -1f : 1f) - 0.15f;
            m.mood = "Vigilando";
            return;
        }
        float pvx = m.aimJoint != null ? m.aimJoint.anchorAX() : gx, pvy = m.aimJoint != null ? m.aimJoint.anchorAY() : gy;
        float dx = cxOf(t) - pvx, dy = cyOf(t) - pvy;
        m.aimA = (float) Math.atan2(dy, dx);
        m.mood = "Objetivo fijado";
        float cur = gun.a;
        float diff = Math.abs(wrap(cur - m.aimA));
        if (diff > 0.02f || m.shotCd > 0f || m.reloadT > 0f) return;
        float bx = (float) Math.cos(cur), by = (float) Math.sin(cur);
        w.shoot(m, gx + bx * 30f, gy + by * 30f, bx, by, 16f, 520f, 1);
        if (w.sfx != null) w.sfx.shot();
        gun.applyImpulse(-bx * 1.2e5f, -by * 1.2e5f, gun.x, gun.y);
        m.shotCd = 0.13f;
        if (--m.ammo <= 0) { m.reloadT = 0.9f; m.mood = "Recargando"; }
    }

    private static void drone(World w, Prop m, float dt) {
        RB b = m.main();
        if (m.thinkT <= 0f) { m.thinkT = 0.25f; m.target = nearestHostile(w, b.x, b.y, 1700f, null); }
        Ent t = m.target;
        if (t != null && (t.removed || (t instanceof Person && !((Person) t).hostile()))) t = m.target = null;
        if (t == null) {
            m.work += dt;
            m.goalX = m.homeX + (float) Math.sin(m.work * 0.45f) * 220f;
            m.goalY = w.sim.floorY - 330f + (float) Math.sin(m.work * 1.3f) * 25f;
            m.mood = "Patrullando";
        } else {
            float tx = cxOf(t), ty = cyOf(t);
            float side = b.x < tx ? -1f : 1f;
            m.goalX = tx + side * 240f;
            m.goalY = ty - 200f;
            m.mood = "Atacando";
            float dx = tx - b.x, dy = ty - b.y, l = (float) Math.sqrt(dx * dx + dy * dy);
            if (l > 1f && l < 900f && m.shotCd <= 0f && m.reloadT <= 0f) {
                float ax = dx / l, ay = dy / l;
                ArrayList<Sim.Hit> hs = w.sim.ray(b.x + ax * 20f, b.y + 10f + ay * 20f, ax, ay, l);
                boolean clear = true;
                for (int i = 0; i < hs.size(); i++) {
                    Object u = hs.get(i).shape.body.user;
                    if (u == m) continue;
                    if (u instanceof Person) { clear = ((Person) u).hostile() || ((Person) u).dead; break; }
                    if (u instanceof Prop && (((Prop) u).machine() || ((Prop) u).type == Items.PLATFORM)) { clear = false; break; }
                }
                if (clear) {
                    w.shoot(m, b.x + ax * 26f, b.y + 10f + ay * 26f, ax, ay, 12f, 380f, 1);
                    if (w.sfx != null) w.sfx.shot();
                    m.shotCd = 0.32f;
                    if (--m.ammo <= 0) m.reloadT = 1.4f;
                }
            }
        }
        m.goalX = clampF(m.goalX, w.sim.wallL + 60f, w.sim.wallR - 60f);
        m.goalY = clampF(m.goalY, w.sim.ceilY + 70f, w.sim.floorY - 90f);
    }
}
