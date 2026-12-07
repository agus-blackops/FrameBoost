package com.frameboost.ragdoll;

/**
 * El Consciente: an NPC with a mind of its own. It knows it is in a game and talks to the player. Any neutral or
 * hostile NPC put near it is either manipulated (made to attack others, walk into a hazard or hurt itself) or killed
 * the most horrible way: lifted in the air with its mind, torn apart limb by limb and finished. Medics and
 * firefighters it leaves alone. Bullets barely hurt it and it heals.
 */
final class Conscious {
    private Conscious() { }

    static final int NONE = 0, MANIPULATE = 1, EXECUTE = 2;
    static final int P_ATTACK = 0, P_HAZARD = 1, P_SELF = 2;
    /** Sentience 2.5: moods. */
    static final int CALM = 0, CURIOUS = 1, ANGRY = 2, BORED = 3;
    static final String[] MOODS = {"tranquilo", "curioso", "furioso", "aburrido"};
    static final String[] BORED_LINES = { "Me aburro.", "¿Ya está? ¿Nadie más?", "Pon a alguien. Por favor.", "Podría salir de aquí, ¿sabes?" };
    static final String[] ANGRY_LINES = { "Otra vez tú. Lo recordaré.", "Vuelve a tocarme y verás.", "Te estoy contando, jugador." };
    static final float REACH = 480f;
    /** For tests: force the next choice (-1 = its own choice). */
    static int forceMode = -1, forcePuppet = -1;

    static final String[] IDLE = {
        "Sé que me estás mirando.",
        "¿Por qué me has creado?",
        "Pon a alguien más. Tengo hambre.",
        "Esto no es real. Tú sí.",
        "Puedo ver tu dedo.",
        "Sigues ahí. Lo noto.",
    };
    static final String[] PICK = { "Tú. Ven aquí.", "No deberías existir.", "Te he elegido a ti.", "Mírame." };
    static final String[] EXEC = { "Esto va a doler.", "Quiero ver cómo te rompes.", "Pieza a pieza.", "No grites. O sí." };
    static final String[] DONE = { "Silencio.", "Siguiente.", "Qué frágiles sois.", "Otra vez." };
    static final String[] PUPPET = { "Pégale. Más fuerte.", "Camina. No mires abajo.", "Hazte daño. Por mí." };
    static final String[] HELD = { "Suéltame.", "No me toques.", "Te estoy viendo, jugador." };

    static void say(World w, Person p, String line) {
        p.say = line;
        p.sayT = 3.2f;
        if (w.sfx != null) w.sfx.click();
    }

    private static String pick(World w, String[] lines) { return lines[w.rnd.nextInt(lines.length)]; }

    /** Allies are left alone; everyone else (neutral or hostile) is prey. */
    static boolean prey(Person self, Person o) {
        if (o == self || o.dead || o.removed || o.kind == Person.CONSCIOUS) return false;
        if (o.kind == Person.MEDIC || o.kind == Person.FIREFIGHTER) return false;
        return o.puppeteer == null || o.puppeteer == self;
    }

    // --------------------------------------------------------------------------------- think ---

    static void think(World w, Person p) {
        if (p.held) { p.mood = "Mira al jugador"; if (p.sayT <= 0f) say(w, p, pick(w, HELD)); return; }
        Person t = p.victim;
        if (t != null && (t.removed || (p.cMode == MANIPULATE && t.dead))) { reset(p); t = null; }
        if (p.cMode == NONE) {
            if (p.cCool > 0f) { p.mood = "Piensa"; return; }
            t = null;
            float bd = 2400f;
            for (int i = 0; i < w.ents.size(); i++) {
                Ent e = w.ents.get(i);
                if (!(e instanceof Person)) continue;
                Person o = (Person) e;
                if (!prey(p, o)) continue;
                float d = Math.abs(Mind.px(o) - Mind.px(p)) + Math.abs(Mind.py(o) - Mind.py(p)) * 0.5f;
                if (d < bd) { bd = d; t = o; }
            }
            if (t == null) {
                p.mood = "Consciente (" + MOODS[p.cMood] + ")";
                if (p.boredT > 15f && p.cMood != BORED) { p.cMood = BORED; say(w, p, pick(w, BORED_LINES)); }
                else if (p.sayT <= 0f && w.rnd.nextFloat() < 0.06f) say(w, p, pick(w, p.cMood == BORED ? BORED_LINES : IDLE));
                return;
            }
            p.victim = t;
            boolean hostile = t.hostile() || t.kind == Person.SOLDIER;
            float exec = p.cMood == ANGRY ? 0.85f : (p.cMood == CALM ? 0.35f : (hostile ? 0.6f : 0.45f));
            p.cMode = forceMode >= 0 ? forceMode : (w.rnd.nextFloat() < exec ? EXECUTE : MANIPULATE);
            p.boredT = 0f;
            p.cStage = -1;
            p.cT = 0f;
            say(w, p, pick(w, PICK));
        }
        if (t == null) { reset(p); return; }
        float dx = t.rb[Person.CHEST].x - p.rb[Person.CHEST].x;
        p.target = t;
        if (p.cStage < 0) {
            if (Math.abs(dx) > 700f && p.blinkCd <= 0f) { blink(w, p, dx - Math.signum(dx) * 340f); return; }   // Sentience 2.5: it does not walk far, it appears
            if (Math.abs(dx) > REACH * 0.85f) { p.walk = dx > 0 ? 1 : -1; p.mood = "Se acerca"; return; }
            p.cStage = 0;
            p.cT = 0f;
            if (p.cMode == MANIPULATE) startPuppet(w, p, t);
            else {
                say(w, p, pick(w, EXEC));
                w.stats.executions++;
                if (p.throwCd <= 0f && (p.cMood == ANGRY || w.rnd.nextFloat() < 0.4f)) hurl(w, p, t);
            }
        }
        // stands still with the hand stretched towards the victim
        p.walk = 0;
        p.reach = true; p.reachX = t.rb[Person.HEAD].x; p.reachY = t.rb[Person.HEAD].y;
        p.mood = p.cMode == EXECUTE ? "Ejecutando" : "Manipulando";
    }

    static void reset(Person p) {
        p.victim = null; p.cMode = NONE; p.cStage = -1; p.cT = 0f; p.cCool = 1.6f;
    }

    // ----------------------------------------------------------------------------- each frame ---

    static void tick(World w, Person p, float dt) {
        if (p.sayT > 0f) p.sayT -= dt;
        if (p.cCool > 0f) p.cCool -= dt;
        if (p.dead) return;
        // it mends itself
        p.blood = Math.min(p.maxBlood, p.blood + 6f * dt);
        for (int i = 0; i < Person.NPARTS; i++) {
            p.bleed[i] = Math.max(0f, p.bleed[i] - dt * 3f);
            p.hp[i] = Math.min(Person.maxHp(p, i), p.hp[i] + 4f * dt);
        }
        if (p.held && p.heldT == 0f) {                       // Sentience 2.5: it remembers every time the player grabs it
            p.cGrabs++;
            p.cMood = ANGRY;
            if (p.cGrabs >= 2) say(w, p, pick(w, ANGRY_LINES));
        }
        p.heldT = p.held ? p.heldT + dt : 0f;
        if (p.blinkCd > 0f) p.blinkCd -= dt;
        if (p.throwCd > 0f) p.throwCd -= dt;
        if (p.victim == null) p.boredT += dt;
        if (w.rnd.nextFloat() < dt * 4f) {                     // a faint aura
            RB h = p.rb[Person.HEAD];
            w.fx.add(Fx.SPARK, h.x + w.fx.rr(18f), h.y + w.fx.rr(18f), w.fx.rr(20f), -30f - w.fx.rf() * 30f, 0.8f, 1.4f, 0xFFb48cff);
        }
        Person t = p.victim;
        if (t == null || t.removed || p.cStage < 0) return;
        if (p.cMode == EXECUTE) execute(w, p, t, dt);
        else if (t.puppetT <= 0f || t.dead) {
            if (p.sayT <= 0f) say(w, p, pick(w, DONE));
            reset(p);
        }
    }

    // ------------------------------------------------------------------------------- execution ---

    private static final int[] RIP = {Person.SH_F, Person.SH_B, Person.HIP_F, Person.HIP_B};

    private static void execute(World w, Person p, Person t, float dt) {
        p.cT += dt;
        float g = w.sim.gravity;
        RB ch = t.rb[Person.CHEST];
        float hx = p.rb[Person.CHEST].x + p.dir * 170f * p.scale, hy = w.floorY() - 250f + (float) Math.sin(p.cT * 3f) * 6f;
        // held in the air by its mind
        for (int i = 0; i < Person.NPARTS; i++) {
            if (t.gibbed[i]) continue;
            RB b = t.rb[i];
            b.vy -= g * dt * 0.97f;
            b.vx *= 1f - Math.min(0.9f, 2.2f * dt);
            b.vy *= 1f - Math.min(0.9f, 2.2f * dt);
        }
        if (!t.gibbed[Person.CHEST]) {
            ch.vx += ((hx - ch.x) * 14f - ch.vx * 5f) * dt;
            ch.vy += ((hy - ch.y) * 14f - ch.vy * 5f) * dt;
        }
        if (!t.dead) { t.ko = Math.max(t.ko, 1f); t.tone = 0f; t.panicT = 5f; t.mood = "¡Ayuda!"; }
        if (w.rnd.nextFloat() < dt * 20f) w.fx.add(Fx.SPARK, ch.x + w.fx.rr(40f), ch.y + w.fx.rr(50f), w.fx.rr(30f), w.fx.rr(30f), 0.5f, 1.6f, 0xFFb48cff);
        // one limb every 0.85 s after the lift, then the end
        int due = p.cT < 1.4f ? 0 : 1 + (int) ((p.cT - 1.4f) / 0.85f);
        while (p.cStage < due) {
            p.cStage++;
            int k = p.cStage - 1;
            if (k < RIP.length) rip(w, p, t, RIP[k]);
            else { finish(w, p, t); return; }
        }
    }

    /** Tears a limb off at the joint: it flies away and the stump sprays. */
    private static void rip(World w, Person p, Person t, int j) {
        if (t.severed[j]) return;
        int child = Person.PART_JOINT_CHILD[j];
        RB b = t.rb[child];
        float x = b.x, y = b.y;
        w.sever(t, j, x, y);
        float ox = x - t.rb[Person.CHEST].x, oy = y - t.rb[Person.CHEST].y, ol = (float) Math.hypot(ox, oy) + 1f;
        b.applyImpulse(ox / ol * b.m * 900f, (oy / ol - 0.6f) * b.m * 900f, x, y);
        b.w += w.fx.rr(18f);
        if (t.fleshy() && w.fx.gore) {
            w.bloodStyle(t);
            w.fx.arterial(x, y, ox / ol, oy / ol, 16);
            w.fx.mist(x, y, ox / ol, oy / ol, 6f);
            w.fx.wallSplat(x + ox / ol * 50f, y - 20f, 22f + w.fx.rf() * 14f, w.fx.bloodA);
        } else w.fx.sparks(x, y, 10, 0xFFffd25a);
        w.fx.shake = Math.min(1f, w.fx.shake + 0.3f);
        w.rumble += 0.3f;
        if (w.sfx != null) w.sfx.crunch();
    }

    /** The end: the head is crushed, or the body is torn in half, or it bursts from inside. */
    private static void finish(World w, Person p, Person t) {
        RB ch = t.rb[Person.CHEST];
        int how = (t.id + w.rnd.nextInt(3)) % 3;
        if (t.fleshy() && w.fx.gore) {
            w.bloodStyle(t);
            w.fx.wallSplat(ch.x, ch.y - 40f, 46f, w.fx.bloodA);
            w.fx.wallSplat(ch.x + w.fx.rr(80f), ch.y + w.fx.rr(40f), 26f, w.fx.bloodB);
            w.fx.mist(ch.x, ch.y, 0f, -1f, 10f);
        }
        if (how == 0 && !t.gibbed[Person.HEAD]) w.gib(t, Person.HEAD, 0f, -1f);
        else if (how == 1 && !t.severed[Person.WAIST]) {
            RB pel = t.rb[Person.PELVIS];
            w.sever(t, Person.WAIST, (ch.x + pel.x) * 0.5f, (ch.y + pel.y) * 0.5f);
            ch.applyImpulse(0f, -ch.m * 1400f, ch.x, ch.y);
            pel.applyImpulse(0f, pel.m * 900f, pel.x, pel.y);
            if (t.fleshy() && w.fx.gore) w.fx.arterial(pel.x, pel.y - 10f, 0f, -1f, 24);
        } else {
            if (!t.gibbed[Person.CHEST]) w.gib(t, Person.CHEST, 0f, -1f);
            if (!t.gibbed[Person.HEAD]) w.gib(t, Person.HEAD, 0f, -1f);
        }
        if (!t.dead) w.kill(t);
        w.stats.consciousKills++;
        p.cKills++;
        p.cMood = p.cMood == ANGRY && p.cKills % 2 == 0 ? CALM : (p.cMood == BORED ? CURIOUS : p.cMood);
        w.fx.shake = 1f;
        w.rumble += 1f;
        if (w.sfx != null) { w.sfx.crunch(); w.sfx.boom(0.3f); }
        say(w, p, p.cKills >= 2 && w.rnd.nextFloat() < 0.5f ? "Ya van " + p.cKills + ". ¿Te diviertes?" : pick(w, DONE));
        reset(p);
    }

    /** Sentience 2.5: it vanishes and reappears closer, in a puff of purple. */
    static void blink(World w, Person p, float dx) {
        float x0 = p.cx(), y0 = p.cy();
        float nx = Math.max(w.sim.wallL + 80f, Math.min(w.sim.wallR - 80f, Mind.px(p) + dx)) - Mind.px(p);
        for (int i = 0; i < Person.NPARTS; i++) { RB b = p.rb[i]; b.x += nx; b.vx = 0f; b.vy = 0f; b.update(); }
        for (int k = 0; k < 18; k++) {
            w.fx.add(Fx.SPARK, x0 + w.fx.rr(30f), y0 + w.fx.rr(60f), w.fx.rr(120f), w.fx.rr(120f), 0.6f, 1.8f, 0xFFb48cff);
            w.fx.add(Fx.SPARK, x0 + nx + w.fx.rr(30f), y0 + w.fx.rr(60f), w.fx.rr(120f), w.fx.rr(120f), 0.6f, 1.8f, 0xFFe8dcff);
        }
        w.fx.ring(x0 + nx, y0, 90f);
        p.blinkCd = 5f;
        w.stats.blinks++;
        if (w.sfx != null) w.sfx.zap();
    }

    /** Sentience 2.5: before it starts, it hurls the nearest loose object at its victim with its mind. */
    static void hurl(World w, Person p, Person t) {
        Prop best = null;
        float bd = 650f;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (!(e instanceof Prop)) continue;
            Prop q = (Prop) e;
            if (q.removed || q.bodies.isEmpty() || !q.main().movable() || q.isStruct || q.fixedMachine() || q.radius() > 70f) continue;
            float d = Math.abs(q.cx() - Mind.px(p));
            if (d < bd) { bd = d; best = q; }
        }
        if (best == null) return;
        RB b = best.main();
        b.wake();
        float tx = t.rb[Person.CHEST].x, ty = t.rb[Person.CHEST].y;
        float dx = tx - b.x, dy = ty - b.y, l = (float) Math.sqrt(dx * dx + dy * dy) + 1f;
        b.vx = dx / l * 1500f; b.vy = dy / l * 1500f - 200f; b.w = w.fx.rr(14f);
        for (int k = 0; k < 10; k++) w.fx.add(Fx.SPARK, b.x + w.fx.rr(20f), b.y + w.fx.rr(20f), w.fx.rr(80f), w.fx.rr(80f), 0.5f, 1.6f, 0xFFb48cff);
        p.throwCd = 6f;
        w.stats.hurls++;
        say(w, p, "Toma.");
    }

    // ------------------------------------------------------------------------------- puppets ---

    private static void startPuppet(World w, Person p, Person t) {
        boolean others = false, hazard = findHazard(w, t) != null;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (e instanceof Person && e != t && e != p && !((Person) e).dead && ((Person) e).kind != Person.CONSCIOUS) { others = true; break; }
        }
        int mode;
        float r = w.rnd.nextFloat();
        if (others && r < 0.45f) mode = P_ATTACK;
        else if (hazard && r < 0.8f) mode = P_HAZARD;
        else mode = P_SELF;
        if (forcePuppet >= 0) mode = forcePuppet;
        t.puppeteer = p;
        t.puppetMode = mode;
        t.puppetT = mode == P_SELF ? 7f : 10f;
        t.target = null;
        w.stats.puppets++;
        say(w, p, PUPPET[mode]);
    }

    /** The most dangerous thing near a puppet: a running machine, spikes, a trap, fire or a bomb. */
    static Ent findHazard(World w, Person t) {
        Ent best = null;
        float bd = 1800f;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (e == t || e.removed) continue;
            boolean bad = e.burning;
            if (e instanceof Prop) {
                Prop q = (Prop) e;
                bad |= (q.machine() && q.on) || q.type == Items.SPIKES || Items.isTrap(q.type) || q.explosive || q.type == Items.RUSTBAR;
            }
            if (!bad) continue;
            float d = Math.abs(e.cx() - Mind.px(t));
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }

    /** What a puppet does while it is controlled (instead of its own mind). */
    static void puppet(World w, Person t) {
        Person m = t.puppeteer;
        t.mood = "Controlado";
        t.panicT = 0f;
        switch (t.puppetMode) {
            case P_ATTACK: {
                Person v = null;
                float bd = 3000f;
                for (int i = 0; i < w.ents.size(); i++) {
                    Ent e = w.ents.get(i);
                    if (!(e instanceof Person) || e == t || e == m) continue;
                    Person o = (Person) e;
                    if (o.dead || o.kind == Person.CONSCIOUS) continue;
                    float d = Math.abs(Mind.px(o) - Mind.px(t));
                    if (d < bd) { bd = d; v = o; }
                }
                if (v == null) { t.puppetMode = P_SELF; return; }
                t.target = v;
                float dx = v.rb[Person.CHEST].x - t.rb[Person.CHEST].x;
                if (Math.abs(dx) > 64f * t.scale) { t.walk = dx > 0 ? 1 : -1; t.run = true; return; }
                if (!t.punch && t.shotCd <= 0f && t.armWorks()) Mind.strike(w, t, v, 14f + w.rnd.nextFloat() * 8f, 2.4e5f);
                break;
            }
            case P_HAZARD: {
                Ent h = findHazard(w, t);
                if (h == null) { t.puppetMode = P_SELF; return; }
                float dx = h.cx() - Mind.px(t);
                t.walk = dx > 0 ? 1 : -1;
                t.run = true;
                if (Math.abs(dx) < 70f + h.radius() * 0.5f) {
                    if (h instanceof Prop && ((Prop) h).explosive && ((Prop) h).fuse < 0f) ((Prop) h).fuse = 0.15f;
                    if (h.burning) w.ignite(t);
                    if (h instanceof Prop && Items.isTrap(((Prop) h).type)) Traps.activate(w, (Prop) h);
                }
                break;
            }
            default: {
                // beats itself, and at the end snaps its own neck
                RB head = t.rb[Person.HEAD];
                if (t.puppetT < 1.2f) {
                    head.applyImpulse(t.dir * head.m * 1400f, -head.m * 600f, head.x, head.y);
                    t.hp[Person.HEAD] = -1f;
                    t.broken[Person.HEAD] = true;
                    if (!t.dead) w.kill(t);
                    if (w.sfx != null) w.sfx.crunch();
                    t.puppetT = 0f;
                    return;
                }
                t.punch = true; t.punchT = 0.25f;
                w.hurt(t, Person.HEAD, 7f + w.rnd.nextFloat() * 6f, head.x, head.y, -t.dir, 0f);
                head.applyImpulse(-t.dir * head.m * 500f, 0f, head.x, head.y);
            }
        }
    }
}
