package com.frameboost.ragdoll;

import java.util.ArrayList;
import java.util.Random;

/** The game world: entities on top of the physics, damage, blood, fire, explosions, projectiles. */
final class World implements Sim.Listener, Sim.Hook {
    static final int MAX_BODIES = 900;

    static final class Stats {
        int executions, consciousKills, puppets, blinks, hurls, blackHoles, swallowed, frozen, rails, grenades, explosions, headshots, kills, severed, infections, melons, thrusts, links, revives, heals, fires, machinesDown, aiKills, recentBooms, hits, destroyed, gibs, broken, eaten, poops, shocks, impaled, shattered, fridges, trapped, trapsSprung, trapsEscaped, splats, glass, collapses, rusted, rustKills;
        float recentT;
    }

    static final class Rocket { float x, y, vx, vy, life, size; Ent owner; boolean raid, meteor; }

    /** Electric arcs (Tesla coil) drawn for a moment: x0 y0 x1 y1 life. */
    final float[][] arcs = new float[12][5];
    private int arcNext;
    void addArc(float x0, float y0, float x1, float y1, float life) {
        float[] a = arcs[arcNext]; arcNext = (arcNext + 1) % arcs.length;
        a[0] = x0; a[1] = y0; a[2] = x1; a[3] = y1; a[4] = life;
    }

    final Sim sim = new Sim();
    final Fx fx = new Fx();
    Sfx sfx;
    final Random rnd = new Random();
    final ArrayList<Ent> ents = new ArrayList<>();
    final ArrayList<Rocket> rockets = new ArrayList<>();
    final Stats stats = new Stats();
    float rumble, time;
    final float[] trX0 = new float[8], trY0 = new float[8], trX1 = new float[8], trY1 = new float[8], trT = new float[8];
    private int trNext;
    Ent[] snap = new Ent[64];
    private final float[] hitCd = new float[0];

    World(Sfx sfx) {
        this.sfx = sfx;
        sim.listener = this;
        sim.hook = this;
        sim.floorY = 0f; sim.ceilY = -1900f; sim.wallL = 0f; sim.wallR = 3200f;
        fx.floorY = 0f; fx.wallL = 0f; fx.wallR = 3200f;
    }

    float floorY() { return sim.floorY; }

    // ------------------------------------------------------------------------------ entities ---

    boolean canAdd() { return sim.bodies.size() < MAX_BODIES; }

    Ent add(Ent e) {
        if (e == null) return null;
        ents.add(e);
        return e;
    }

    void remove(Ent e) {
        if (e == null || e.removed) return;
        e.removed = true;
        e.burning = false;                                    // what burned away is no longer on fire
        if (e instanceof Prop && ((Prop) e).isStruct) integrityDirty = true;
        for (RB b : e.bodies) sim.remove(b);
        for (Joint j : e.joints) sim.remove(j);
        // links made by the player that hang from this entity's bodies
        ents.remove(e);
        for (int i = sim.joints.size() - 1; i >= 0; i--) {
            Joint j = sim.joints.get(i);
            if ((j.a != null && j.a.removed) || (j.b != null && j.b.removed)) sim.remove(j);
        }
        for (int i = ents.size() - 1; i >= 0; i--) {
            Ent o = ents.get(i);
            if (o instanceof Prop && ((Prop) o).type == Items.ROPE_ITEM && ((Prop) o).bodies.isEmpty()) { ents.remove(i); }
        }
    }

    void clear() {
        for (int i = ents.size() - 1; i >= 0; i--) remove(ents.get(i));
        ents.clear();
        sim.clear();
        rockets.clear();
        events.clear(); powers.clear(); bannerT = 0f; waterY = 1e9f; storm = 0f;
        fx.clear();
        for (int i = 0; i < 8; i++) trT[i] = 0f;
    }

    Person newPerson(float x, float y, float scale, int dir, int kind) {
        if (!canAdd()) return null;
        float stand = sim.floorY - 92f * scale - 1f;
        float py = stand - y < 160f ? stand : y;   // close to the floor: start on foot; higher up: fall
        Person p = Person.create(sim, x, py, scale, dir, kind, rnd);
        p.item = itemOfKind(kind, scale);
        p.tone = 1f;
        if (kind == Person.ZOMBIE || kind == Person.ROBOT || kind == Person.SKELETON) fx.bloodA = fx.bloodA;
        ents.add(p);
        return p;
    }

    static int itemOfKind(int kind, float scale) {
        switch (kind) {
            case Person.ROBOT: return Items.ROBOT;
            case Person.ZOMBIE: return Items.ZOMBIE;
            case Person.SKELETON: return Items.SKELETON;
            case Person.SOLDIER: return Items.SOLDIER;
            case Person.MEDIC: return Items.MEDIC;
            case Person.FIREFIGHTER: return Items.FIREFIGHTER;
            case Person.THUG: return Items.THUG;
            case Person.RUSTMAN: return Items.RUSTMAN;
            case Person.CONSCIOUS: return Items.CONSCIOUS;
            default: return scale > 1.4f ? Items.GIANT : (scale < 0.8f ? Items.KID : Items.HUMAN);
        }
    }

    /** Places an item. Returns the first entity created (or null when nothing could be added). */
    Ent spawn(int item, float x, float y, int dir, float headScale) {
        Person.headScale = headScale;
        if (Items.isBuild(item)) return null;   // constructions are placed with buildAt()
        float fl = sim.floorY;
        x = Math.max(sim.wallL + 70, Math.min(sim.wallR - 70, x));
        y = Math.max(sim.ceilY + 120, y);
        Ent e = null;
        switch (item) {
            case Items.HUMAN: e = newPerson(x, y, 1f, dir, Person.HUMAN); break;
            case Items.GIANT: e = newPerson(x, y, 1.8f, dir, Person.HUMAN); break;
            case Items.KID: e = newPerson(x, y, 0.62f, dir, Person.HUMAN); break;
            case Items.ROBOT: e = newPerson(x, y, 1f, dir, Person.ROBOT); break;
            case Items.ZOMBIE: e = newPerson(x, y, 1f, dir, Person.ZOMBIE); break;
            case Items.SKELETON: e = newPerson(x, y, 1f, dir, Person.SKELETON); break;
            case Items.SOLDIER: e = newPerson(x, y, 1f, dir, Person.SOLDIER); break;
            case Items.MEDIC: e = newPerson(x, y, 1f, dir, Person.MEDIC); break;
            case Items.FIREFIGHTER: e = newPerson(x, y, 1f, dir, Person.FIREFIGHTER); break;
            case Items.THUG: e = newPerson(x, y, 1.08f, dir, Person.THUG); break;
            case Items.RUSTMAN: e = newPerson(x, y, 1.1f, dir, Person.RUSTMAN); break;
            case Items.CONSCIOUS: {
                Person c = newPerson(x, y, 1.05f, dir, Person.CONSCIOUS);
                if (c != null) Conscious.say(this, c, "Hola. Sé que eres tú quien me ha puesto aquí.");
                e = c;
                break;
            }
            case Items.BATTLE:                                  // más acción: a squad of soldiers against a horde
                for (int i = 0; i < 3; i++) {
                    float sx = Math.max(sim.wallL + 70, Math.min(sim.wallR - 70, x - 520f + i * 70f));
                    Ent q = newPerson(sx, y - (i % 2) * 30f, 1f, 1, Person.SOLDIER);
                    if (e == null) e = q;
                }
                for (int i = 0; i < 6; i++) {
                    float zx = Math.max(sim.wallL + 70, Math.min(sim.wallR - 70, x + 300f + i * 65f));
                    newPerson(zx, y - (i % 2) * 30f, 1f, -1, i % 3 == 2 ? Person.THUG : Person.ZOMBIE);
                }
                break;
            case Items.CROWD:
                for (int i = 0; i < 5; i++) {
                    float hx = Math.max(sim.wallL + 70, Math.min(sim.wallR - 70, x + (i - 2) * 75f));
                    Ent q = newPerson(hx, y - (i % 2) * 30f, 1f, rnd.nextBoolean() ? 1 : -1, Person.HUMAN);
                    if (e == null) e = q;
                }
                break;
            case Items.TURRET: if (canAdd()) { e = add(Prop.turret(sim, x, Math.min(y, fl - 34f), dir)); } break;
            case Items.DRONE: if (canAdd()) { e = add(Prop.drone(sim, x, Math.min(y, fl - 200f))); } break;
            default: {
                if (!canAdd()) return null;
                float ry = y;
                switch (item) {
                    case Items.CRATE: ry = Math.min(y, fl - 32f); break;
                    case Items.BIGCRATE: ry = Math.min(y, fl - 57f); break;
                    case Items.PLANK: ry = Math.min(y, fl - 10f); break;
                    case Items.BARREL: case Items.XBARREL: ry = Math.min(y, fl - 29f); break;
                    case Items.TNT: ry = Math.min(y, fl - 22f); break;
                    case Items.BALL: case Items.BALLOON: ry = Math.min(y, fl - 30f); break;
                    case Items.WHEEL: case Items.MOTOR: ry = Math.min(y, fl - 28f); break;
                    case Items.BOWLING: ry = Math.min(y, fl - 18f); break;
                    case Items.MELON: ry = Math.min(y, fl - 24f); break;
                    case Items.STEEL: ry = Math.min(y, fl - 27f); break;
                    case Items.PLATFORM: ry = y; break;
                    case Items.GLASS: ry = Math.min(y, fl - 63f); break;
                    case Items.THRUSTER: ry = Math.min(y, fl - 20f); break;
                    case Items.DOG: case Items.PIG: case Items.RAT: {
                        float[] d = Prop.ANIMAL[item - Items.DOG];
                        ry = Math.min(y, fl - d[1] - d[5] - 2f);
                        break;
                    }
                    case Items.POOP: ry = Math.min(y, fl - 9f); break;
                    case Items.FRIDGE: ry = Math.min(y, fl - 101f); break;
                    case Items.SAW: case Items.SPIKES: case Items.FAN: case Items.CRUSHER: case Items.TESLA: case Items.RUSTBAR: ry = Math.min(y + 40f, fl); break;
                    case Items.LANDMINE: case Items.GUILLOTINE: case Items.FLAMEJET: case Items.LASER: ry = fl; break;
                    default: ry = Math.min(y, fl - 14f); break;
                }
                Prop p = Prop.make(sim, item, x, ry, rnd);
                if (p == null) return null;
                if (item == Items.MOTOR) p.motorized = true;
                if (p.animal()) p.turn(dir >= 0 ? 1 : -1);
                if (p.fixedMachine() || p.type == Items.FRIDGE) p.homeDirV = dir >= 0 ? 1 : -1;
                if (p.fuse >= 0f) p.fuse = item == Items.GRENADE ? 3f : 4f;
                if (item == Items.KNIFE || item == Items.SWORD) { /* sharp bodies are registered by the factory */ }
                p.register(sim);
                if (p.fixedMachine() || p.type == Items.FRIDGE || Items.isFixedTrap(p.type)) for (RB b : p.bodies) b.setFrozen(true);
                e = add(p);
                if (p.type == Items.FRIDGE) stockFridge(p, x);
            }
        }
        if (e != null) fx.add(Fx.GLOW, e.cx(), e.cy(), 0, 0, 0.18f, Math.max(16f, e.radius() * 0.6f), 0xFFffffff);
        return e;
    }

    // ------------------------------------------------------------------------------ stepping ---

    Ent[] snapshot() {
        int n = ents.size();
        if (snap.length < n) snap = new Ent[n * 2];
        ents.toArray(snap);
        for (int i = n; i < snap.length; i++) snap[i] = null;
        return snap;
    }

    @Override public void before(float dt) {
        int n = ents.size();
        for (int i = 0; i < n; i++) {
            Ent e = ents.get(i);
            if (e instanceof Person) ((Person) e).control(sim, dt);
            else Mind.machineStep(this, (Prop) e, dt);
        }
    }

    boolean integrityDirty;
    final java.util.ArrayList<Levolution.Event> events = new java.util.ArrayList<Levolution.Event>();
    final java.util.ArrayList<float[]> powers = new java.util.ArrayList<float[]>();
    String banner = "";
    float waterY = 1e9f;           // surface of the flood (1e9 = no water)
    float storm;                   // 0..1: rain and darkness
    float bannerT;

    /** Works out which pieces of the standing constructions touch each other (by their boxes). */
    void linkStruct() {
        java.util.ArrayList<Prop> list = new java.util.ArrayList<Prop>();
        for (int i = 0; i < ents.size(); i++) {
            Ent e = ents.get(i);
            if (!(e instanceof Prop)) continue;
            Prop q = (Prop) e;
            if (q.isStruct && !q.removed && !q.bodies.isEmpty() && (q.anchor || (q.main().frozen && q.relT < 0f))) list.add(q);
        }
        for (Prop q : list) { q.nbr = new java.util.ArrayList<Prop>(); q.slab = !q.anchor && q.hh <= 6.5f && q.hw > q.hh * 3f; }
        for (int i = 0; i < list.size(); i++) {
            Prop a = list.get(i);
            for (int j = i + 1; j < list.size(); j++) {
                Prop b = list.get(j);
                if (Math.abs(a.main().x - b.main().x) <= a.hw + b.hw + 3f && Math.abs(a.main().y - b.main().y) <= a.hh + b.hh + 3f) { a.nbr.add(b); b.nbr.add(a); }
            }
        }
        integrityDirty = true;
    }

    /**
     * Structural integrity: what is no longer joined to a foundation through standing pieces lets go and falls, and a
     * floor slab needs at least two supports below it. Checked whenever a piece of a construction is destroyed.
     */
    private void integrity() {
        java.util.ArrayList<Prop> all = new java.util.ArrayList<Prop>();
        for (int i = 0; i < ents.size(); i++) {
            Ent e = ents.get(i);
            if (!(e instanceof Prop)) continue;
            Prop q = (Prop) e;
            if (q.isStruct && !q.removed && q.nbr != null && q.relT < 0f && (q.anchor || q.main().frozen)) all.add(q);
        }
        if (all.isEmpty()) return;
        for (Prop q : all) { q.mark = 0; q.hops = 99; }
        // spread from the foundations; floor sections may overhang at most 2 sections past a support
        java.util.ArrayList<Prop> stack = new java.util.ArrayList<Prop>();
        for (Prop q : all) if (q.anchor) { q.mark = 1; q.hops = 0; stack.add(q); }
        while (!stack.isEmpty()) {
            Prop q = stack.remove(stack.size() - 1);
            for (Prop n : q.nbr) {
                if (n.removed || n.mark == 3) continue;
                int h = n.slab && q.slab ? q.hops + 1 : 0;
                if (n.slab && h > 2) continue;
                if (n.mark == 1 && n.hops <= h) continue;
                n.mark = 1; n.hops = h;
                stack.add(n);
            }
        }
        int freed = 0;
        float lowest = -1e9f;
        for (Prop q : all) if (q.mark != 1 && !q.anchor) lowest = Math.max(lowest, q.cy());
        for (Prop q : all) {
            if (q.mark == 1 || q.anchor) continue;
            q.relT = 0.04f + rnd.nextFloat() * 0.12f + (lowest - q.cy()) * 0.0006f;   // the lowest pieces go first, the rest follow upwards
            q.mark = 3;
            freed++;
        }
        for (Prop q : all) if (q.mark == 1) q.mark = 3;
        if (freed > 0) {
            stats.collapses++;
            rumble += 0.4f;
            if (sfx != null) sfx.crunch();
        }
    }

    void update(float dt) {
        if (dt > 0.1f) dt = 0.1f;
        time += dt;
        rumble = 0f;
        sim.update(dt);
        post(dt);
        if (integrityDirty) { integrityDirty = false; integrity(); }
        Levolution.update(this, dt);
        if (noiseT > 0f) noiseT -= dt;
        Powers.update(this, dt);
        fx.update(dt);
        for (int i = 0; i < 8; i++) if (trT[i] > 0) trT[i] -= dt;
        for (float[] a : arcs) if (a[4] > 0f) a[4] -= dt;
        if (stats.recentT > 0) { stats.recentT -= dt; if (stats.recentT <= 0) stats.recentBooms = 0; }
        updateRockets(dt);
    }

    private void post(float dt) {
        // 1.2 stability: whatever owns a body the solver could not repair goes away (better than a frozen or exploding scene)
        if (!sim.broken.isEmpty()) {
            for (int i = 0; i < sim.broken.size(); i++) { RB b = sim.broken.get(i); if (b.user instanceof Ent && !((Ent) b.user).removed) remove((Ent) b.user); }
            sim.broken.clear();
        }
        Ent[] list = snapshot();
        int n = ents.size();
        for (int i = n - 1; i >= 0; i--) {
            Ent e = list[i];
            list[i] = null;
            if (e == null || e.removed) continue;
            // out of the room for good
            RB m = e.bodies.isEmpty() ? null : e.bodies.get(0);
            if (m != null && (m.y > sim.floorY + 600f || Math.abs(m.x) > 9000f || Sim.bad(m.x) || Sim.bad(m.y))) { remove(e); continue; }
            if (e instanceof Person) updatePerson((Person) e, dt);
            else updateProp((Prop) e, dt);
            if (e.burning && !e.removed) updateBurning(e, dt);
        }
        spreadT -= dt;
        if (spreadT <= 0f) { spreadT = 0.12f; spreadFire(); }
        // breakage found during the physics step is applied here, outside the solver
        for (int i = 0; i < breakQ.size(); i++) { Prop q = breakQ.get(i); if (!q.removed) fracture(q, q.cx(), q.cy()); }
        breakQ.clear();
        for (int i = 0; i < gibQ.size(); i++) { Person p = gibQ.get(i); int part = gibQP.get(i); if (!p.removed) gib(p, part, 0f, -1f); }
        gibQ.clear(); gibQP.clear();
        for (int i = 0; i < impQ.size(); i++) Machines.impale(this, impQ.get(i), impQP.get(i), impQS.get(i), impQX.get(i), impQY.get(i));
        impQ.clear(); impQP.clear(); impQS.clear(); impQX.clear(); impQY.clear();
        for (int i = 0; i < shatterQ.size(); i++) Machines.shatter(this, shatterQ.get(i));
        shatterQ.clear();
    }

    private final ArrayList<Person> impQ = new ArrayList<>(), shatterQ = new ArrayList<>();
    private final ArrayList<Integer> impQP = new ArrayList<>();
    private final ArrayList<Prop> impQS = new ArrayList<>();
    private final ArrayList<Float> impQX = new ArrayList<>(), impQY = new ArrayList<>();

    private final ArrayList<Prop> breakQ = new ArrayList<>();
    private final ArrayList<Person> gibQ = new ArrayList<>();
    private final ArrayList<Integer> gibQP = new ArrayList<>();
    /** gib chunks and fragments, oldest first: the oldest go away past the cap */
    private final ArrayList<Prop> chunks = new ArrayList<>();
    static final int MAX_CHUNKS = 260, MAX_RUBBLE = 220;

    // ------------------------------------------------------------------------------- persons ---

    private void updatePerson(Person p, float dt) {
        if (p.flash > 0f) p.flash -= dt;
        for (int wi = 0; wi < p.nw; wi++) p.wt[wi] += dt;
        if (p.dead) p.deadT += dt;
        if (p.convT > 0f) {
            p.convT -= dt;
            // gore V6: death throes - the limbs twitch in bursts that die away
            if (rnd.nextFloat() < dt * 16f) {
                RB cb = p.rb[rnd.nextInt(Person.NPARTS)];
                if (cb.invM > 0f) {
                    float k = Math.min(1f, p.convT / 1.2f);
                    cb.applyImpulse((rnd.nextFloat() - 0.5f) * 4e5f * k, (rnd.nextFloat() - 0.5f) * 3e5f * k - 0.5e5f * k, cb.x, cb.y);
                }
            }
        }
        if (fx.gore && p.fleshy() && !p.dead && p.blood > 20f && p.frozenT <= 0f) bloodPressure(p, dt);
        if (fx.gore && p.fleshy() && p.frozenT <= 0f) dripOff(p, dt);
        int whole = 0;
        for (int k = 0; k < Person.NPARTS; k++) { if (p.gibbed[k]) { if (!p.rb[k].frozen) p.rb[k].setFrozen(true); } else whole++; }
        if (whole == 0) { remove(p); return; }     // nothing left of them
        if (p.jumpCd > 0f) p.jumpCd -= dt;
        if (p.panicT > 0f) p.panicT -= dt;
        if (p.cell != null) {
            if (p.cell.removed) releaseInmate(p, 1);                  // the fridge is gone: out it comes
            else { p.frozenT = Math.max(p.frozenT, 1e8f); p.ko = Math.max(p.ko, 1e8f); return; }
        }
        if (p.frozenT > 0f) {
            if (p.burning) { p.burning = false; Machines.thaw(this, p); }
            else { p.frozenT -= dt; if (p.frozenT <= 0f) Machines.thaw(this, p); }
        }
        if (p.rustT >= 0f && !p.dead) {
            p.rustT -= dt;
            if (rnd.nextFloat() < dt * 6f) { RB rb = p.rb[rnd.nextInt(Person.NPARTS)]; fx.add(Fx.DEBRIS, rb.x, rb.y, fx.rr(40f), -30f - fx.rf() * 50f, 0.6f, 1.8f, 0xFFb5651d); }
            if (p.rustT < 0f) rustify(p);
        }
        if (p.punchT > 0f) { p.punchT -= dt; if (p.punchT <= 0f) p.punch = false; }
        if (p.shotCd > 0f) p.shotCd -= dt;
        if (p.reloadT > 0f) { p.reloadT -= dt; if (p.reloadT <= 0f) p.ammo = 12; }
        if (p.ko > 0f) p.ko -= dt;
        if (p.biteCd > 0f) p.biteCd -= dt;
        for (int i = 0; i < Person.NPARTS; i++) if (p.hitCd[i] > 0f) p.hitCd[i] -= dt;
        p.held = false;
        for (int i = 0; i < grabCount; i++) if (grabbed[i] != null && grabbed[i].user == p) p.held = true;
        // bleeding
        float lost = 0f;
        for (int i = 0; i < Person.NPARTS; i++) {
            if (p.bleed[i] <= 0f || p.frozenT > 0f) continue;
            p.bleed[i] -= dt;
            RB b = p.rb[i];
            lost += 2.2f;
            if (p.fleshy()) {
                if (rnd.nextFloat() < dt * 22f) fx.blood(b.x, b.y, 0f, 0.4f, 1);
                // blood soaks the clothes and runs down the body
                p.soak[i] = Math.min(1f, p.soak[i] + dt * 0.05f);
                int below = i == Person.CHEST ? Person.PELVIS : (i == Person.PELVIS ? Person.THIGH_F : (i == Person.HEAD ? Person.CHEST : -1));
                if (below >= 0) p.soak[below] = Math.min(1f, p.soak[below] + dt * 0.025f);
                // an open neck pumps
                if (i == Person.CHEST && p.severed[Person.NECK] && p.bleed[i] > 1f) {
                    // gore V5: the artery pumps with the heartbeat, in jets that arc forward and up and hit the wall behind
                    Joint nk = p.jt[Person.NECK];
                    float ux = (float) Math.sin(b.a), uy = (float) -Math.cos(b.a);
                    float beat = (float) Math.sin(time * 9f + p.id);
                    if (beat > 0.55f && rnd.nextFloat() < dt * 40f) {
                        float jet = Math.min(1f, p.bleed[i] / 5f);
                        fx.arterial(nk.anchorAX(), nk.anchorAY(), ux * 0.7f + p.dir * 0.5f, uy * 0.9f - 0.1f, 4 + (int) (jet * 6f));
                        if (fx.gore && rnd.nextFloat() < 0.25f) fx.wallSplat(nk.anchorAX() + p.dir * (40f + rnd.nextFloat() * 90f), nk.anchorAY() - 20f + fx.rr(40f), 5f + jet * 7f, fx.bloodA);
                    }
                }
            } else if (rnd.nextFloat() < dt * 6f) fx.sparks(b.x, b.y, 2, 0xFFffd25a);
        }
        if (!p.dead && p.fleshy()) { if (!p.dead) p.blood -= lost * dt * 0.5f; }
        if (fx.gore && p.fleshy() && p.frozenT <= 0f) goreFloor(p, dt);
        if (!p.dead && p.blood <= 0f) kill(p);
        // infection / acid / adrenaline
        if (p.dead && p.bitten && p.infected < 0f && p.organic()) p.infected = 3f;
        if (p.infected > 0f) { p.infected -= dt; if (p.infected <= 0f) reanimate(p); }
        if (p.adrenaline > 0f) p.adrenaline -= dt;
        if (p.acid > 0f) updateAcid(p, dt);
        // tone: conscious people tense up, hurt or sleeping ones go limp
        boolean conscious = !p.dead && p.ko <= 0f && !p.severed[Person.NECK] && p.frozenT <= 0f;
        float target = conscious && !p.held ? Math.min(1f, p.blood / 45f) : 0f;
        if (p.burning) target *= 0.5f;
        if (p.adrenaline > 0f) target = Math.max(target, conscious ? 1f : 0f);
        if (target > p.tone) p.tone = Math.min(target, p.tone + dt * 0.8f);
        else p.tone = target;
        p.strength = p.baseStrength * (p.adrenaline > 0f ? 1.35f : 1f);
        // losing balance: leaning far over, or the pelvis support is saturated for too long
        if (conscious && p.tone > 0.9f && p.canMove()) {
            RB pel = p.rb[Person.PELVIS], ch = p.rb[Person.CHEST];
            float tilt = Math.abs(ch.a);
            if (tilt > 1.0f || Math.abs(pel.a) > 1.1f) { p.ko = Math.max(p.ko, 1.0f); p.tone = 0f; }
            if (p.balanceStress > 0.97f) { p.balanceStress = 0f; p.ko = Math.max(p.ko, 0.9f); p.tone = 0f; }
        }
        // VisceraBG 2: a limb that has just come off twitches for a few seconds; a bleeding body leaves a smear
        if (p.organic()) {
            for (int j = 0; j < Person.NJOINTS; j++) {
                if (p.sevT[j] <= 0f || p.sevT[j] > 3.5f) continue;
                p.sevT[j] += dt;
                RB lb = p.rb[Person.PART_JOINT_CHILD[j]];
                float k = 1f - p.sevT[j] / 3.5f;
                if (rnd.nextFloat() < dt * 9f) { lb.w += fx.rr(9f) * k; lb.vx += fx.rr(40f) * k; lb.vy -= fx.rf() * 50f * k; }
            }
        }
        if (fx.gore && p.fleshy() && p.frozenT <= 0f) {
            for (int k = 0; k < Person.NPARTS; k++) {
                if (p.gibbed[k] || (p.bleed[k] <= 0f && p.soak[k] < 0.35f)) continue;
                RB pb = p.rb[k];
                if (pb.y < sim.floorY - 16f || Math.abs(pb.vx) < 60f || rnd.nextFloat() > dt * 14f) continue;
                fx.stain(pb.x, 3f + Math.min(5f, Math.abs(pb.vx) * 0.01f), fx.bloodB);
            }
        }
        if (p.foeT > 0f) { p.foeT -= dt; if (p.foeT <= 0f) p.foe = null; }
        // struggling while held or burning
        if ((p.held || p.burning) && !p.dead && rnd.nextFloat() < dt * 6f) {
            RB limb = p.rb[Person.FARM_F + rnd.nextInt(4)];
            limb.applyImpulse((rnd.nextFloat() - 0.5f) * 2.5e5f, (rnd.nextFloat() - 0.5f) * 2.5e5f, limb.x, limb.y);
        }
        p.thinkT -= dt;
        if (p.thinkT <= 0f) {
            p.thinkT = 0.25f + rnd.nextFloat() * 0.15f;
            p.walk = 0; p.run = false; p.aim = false; p.reach = false; p.armsUp = false; p.armsForward = false; p.kneel = false;
            p.walkIdleGuard = false;
            if (p.able && p.tone > 0.6f) { Mind.think(this, p); Mind.avoid(this, p); }
            else { p.target = null; p.mood = p.dead ? "" : (p.ko > 0f ? "Inconsciente" : (p.legsBroken() ? "No puede andar" : "Aturdido")); }
            // keep inside the room
            if (p.walk < 0 && p.rb[Person.PELVIS].x < sim.wallL + 90f) p.walk = 0;
            if (p.walk > 0 && p.rb[Person.PELVIS].x > sim.wallR - 90f) p.walk = 0;
            if (p.walk != 0 && p.walk != p.dir && p.upright() && p.able) p.turn();
            else if (p.walk == 0 && p.target != null && p.able && p.upright()) {
                float tx = p.target instanceof Person ? ((Person) p.target).rb[Person.CHEST].x : p.target.cx();
                int want = tx > p.rb[Person.PELVIS].x ? 1 : -1;
                if (want != p.dir) p.turn();
            }
        }
        Mind.tick(this, p, dt);
    }

    /** Starts the rust infection (the rust bar and the Rust Man's claws do this). Returns true if it took. */
    boolean infectRust(Person p) {
        if (p.dead || p.rustT >= 0f || p.kind == Person.RUSTMAN || p.kind == Person.SKELETON || p.removed) return false;
        p.rustT = 7f;
        fx.add(Fx.SMOKE, p.cx(), p.cy(), fx.rr(20f), -30f, 1f, 8f, 0x88b5651d);
        stats.rusted++;
        return true;
    }

    /** The rust takes over: the person becomes a Rust Man. */
    void rustify(Person p) {
        if (p.dead || p.kind == Person.RUSTMAN) { p.rustT = -1f; return; }
        p.kind = Person.RUSTMAN;
        p.item = Items.RUSTMAN;
        p.rustT = -1f;
        p.skin = 0xFFa8551f; p.shirt = Renderer.mix(p.shirt, 0xFF4a3220, 0.7f); p.pants = Renderer.mix(p.pants, 0xFF2f2218, 0.7f); p.hair = 0xFF3a2410;
        p.flammable = false;
        p.hpMul = 1.8f;
        p.baseStrength = 1.3f; p.strength = 1.3f; p.speed = 0.85f;
        p.maxBlood = Math.max(p.maxBlood, 230f); p.blood = p.maxBlood;
        p.infected = -1f; p.bitten = false; p.ko = 0f; p.tone = 0f;
        for (int i = 0; i < Person.NPARTS; i++) { p.hp[i] = Person.maxHp(p, i); p.broken[i] = false; p.bleed[i] = 0f; p.soak[i] = 0f; }
        recolor(p);
        RB c = p.rb[Person.CHEST];
        for (int i = 0; i < 18; i++) fx.add(Fx.DEBRIS, c.x + fx.rr(24f), c.y + fx.rr(40f), fx.rr(300f), -fx.rf() * 320f, 1.1f, 2f + fx.rf() * 3f, i % 2 == 0 ? 0xFFb5651d : 0xFF7a3a14);
        for (int i = 0; i < 6; i++) fx.add(Fx.SMOKE, c.x + fx.rr(20f), c.y + fx.rr(30f), fx.rr(60f), -40f - fx.rf() * 60f, 1.4f, 8f, 0x99a05a20);
        fx.sparks(c.x, c.y, 16, 0xFFff9a3a);
        fx.flash = Math.min(1f, fx.flash + 0.25f);
        if (sfx != null) { sfx.crunch(); sfx.zap(); }
        alarm(c.x, c.y, 900f, 8f);
        rumble += 0.4f;
    }

    /** Blood V6: what soaks a body drips off its lowest parts, drop by drop, and falls into the pools below. */
    private void dripOff(Person p, float dt) {
        for (int i = 0; i < Person.NPARTS; i++) {
            float k = p.soak[i];
            if (k < 0.3f || p.gibbed[i] || rnd.nextFloat() > dt * k * 2.4f) continue;
            RB b = p.rb[i];
            if (b.y > sim.floorY - 6f) continue;
            Shape sh = b.shapes.get(0);
            bloodStyle(p);
            float lowY = sh.type == Shape.CAPSULE ? Math.max(sh.cy + Math.abs(sh.ay) * sh.hl, sh.cy) + sh.r * 0.7f : sh.cy + sh.r * 0.7f;
            fx.add(Fx.BLOOD, sh.cx + fx.rr(sh.r * 0.5f), lowY, fx.rr(12f) + b.vx * 0.2f, 10f, 1.6f, 2f + fx.rf() * 1.6f, rnd.nextBoolean() ? fx.bloodB : fx.bloodA);
            p.soak[i] = Math.max(0f, p.soak[i] - 0.012f);
        }
    }

    /** Gore V6: the heart still pushes blood out of an open stump, in jets with each beat, and a ruined chest makes them cough blood. */
    private void bloodPressure(Person p, float dt) {
        float beat = (float) Math.sin(time * 9f + p.id);
        if (beat > 0.6f) {
            for (int j = 0; j < Person.NJOINTS; j++) {
                if (!p.severed[j] || j == Person.NECK || j == Person.WAIST) continue;
                int part = stumpParts(j)[0];
                if (p.gibbed[part] || p.bleed[part] <= 0f || rnd.nextFloat() > dt * 26f) continue;
                Joint jn = p.jt[j];
                RB body = p.rb[part];
                float ax = jn.a == body ? jn.anchorAX() : jn.anchorBX(), ay = jn.a == body ? jn.anchorAY() : jn.anchorBY();
                float ox = ax - body.x, oy = ay - body.y, ol = (float) Math.sqrt(ox * ox + oy * oy) + 1e-3f;
                float jet = Math.min(1f, p.bleed[part] / 9f);
                bloodStyle(p);
                fx.arterial(ax, ay, ox / ol, oy / ol - 0.1f, 2 + (int) (jet * 4f));
            }
        }
        if (p.hp[Person.CHEST] < -15f && !p.gibbed[Person.HEAD] && rnd.nextFloat() < dt * 1.6f) {
            RB h = p.rb[Person.HEAD];
            bloodStyle(p);
            fx.blood(h.x + p.dir * 10f * p.scale, h.y + 8f * p.scale, p.dir * 0.8f, 0.1f, 2);
            p.soak[Person.HEAD] = Math.min(1f, p.soak[Person.HEAD] + 0.04f);
        }
    }

    /** Gore V5 on the floor: bleeding bodies lying down make a growing pool, and feet that step in blood leave prints. */
    private void goreFloor(Person p, float dt) {
        bloodStyle(p);
        int col = Renderer.alpha(fx.bloodA, 0.85f);
        // a pool under every bleeding part that rests on the floor
        for (int i = 0; i < Person.NPARTS; i++) {
            if (p.bleed[i] <= 0f || p.gibbed[i]) continue;
            RB b = p.rb[i];
            if (b.y < sim.floorY - 34f) continue;
            if (rnd.nextFloat() < dt * 5f) fx.stain(b.x + fx.rr(8f), 3f + Math.min(5f, p.bleed[i] * 0.4f), col);
        }
        // feet in a pool get soaked, then print
        p.printT -= dt;
        int[] feet = {Person.FOOT_F, Person.FOOT_B};
        for (int f : feet) {
            if (p.gibbed[f]) continue;
            RB b = p.rb[f];
            if (b.y < sim.floorY - 26f) continue;
            if (fx.poolAt(b.x) > 12f) p.soak[f] = Math.min(1f, p.soak[f] + dt * 0.9f);
            if (p.soak[f] > 0.25f && p.printT <= 0f && Math.abs(b.vx) > 25f && !p.dead) {
                fx.stain(b.x, 4.5f, 0xB08a0a12);
                p.soak[f] = Math.max(0f, p.soak[f] - 0.05f);
                p.printT = 0.2f;
            }
        }
    }

    void kill(Person p) {
        if (p.dead) return;
        p.dead = true;
        p.blood = 0f;
        p.tone = 0f;
        p.deadT = 0f;
        p.convT = p.fleshy() ? 1.6f : 0f;       // gore V6: the body convulses for a moment after death
        stats.kills++;
    }

    /** A bitten person rises again as a zombie. */
    void reanimate(Person p) {
        if (!p.intact() || p.removed) return;
        p.kind = Person.ZOMBIE;
        p.item = Items.ZOMBIE;
        p.target = null;
        stats.infections++;
        p.skin = 0xFF7fa65a;
        p.shirt = Renderer.mix(p.shirt, 0xFF4a473a, 0.6f);
        p.dead = false; p.blood = 120f; p.ko = 1.5f; p.tone = 0f; p.baseStrength = 0.8f; p.speed = 0.55f;
        for (int i = 0; i < Person.NPARTS; i++) { p.broken[i] = false; if (p.hp[i] < 40f) p.hp[i] = 40f; }
        recolor(p);
        fx.smoke(p.rb[Person.HEAD].x, p.rb[Person.HEAD].y, 12, 0xFF5aa02a);
        if (sfx != null) sfx.splat();
    }

    void recolor(Person p) {
        int[] cols = {p.pants, p.shirt, p.skin, p.shirt, p.skin, p.shirt, p.skin, p.pants, p.pants, 0xFF2b2b30, p.pants, p.pants, 0xFF2b2b30};
        for (int i = 0; i < Person.NPARTS; i++) if (!p.rb[i].shapes.isEmpty()) p.rb[i].shapes.get(0).color = cols[i];
    }

    // damage ------------------------------------------------------------------------------------

    void bloodStyle(Person p) {
        switch (p.kind) {
            case Person.ZOMBIE: fx.bloodA = 0xFF5aa02a; fx.bloodB = 0xFF3b6e1a; break;
            case Person.RUSTMAN: fx.bloodA = 0xFFb5481a; fx.bloodB = 0xFF6e2a0c; break;
            case Person.ROBOT: fx.bloodA = 0xFF2b2b2f; fx.bloodB = 0xFF4a4a52; break;
            case Person.SKELETON: fx.bloodA = 0xFFe9e5d3; fx.bloodB = 0xFFc9c4ad; break;
            default: fx.bloodA = 0xFFa80f18; fx.bloodB = 0xFF5e0a0f; break;
        }
    }

    /** Damage to one part of a person. Heavy hits knock people out, break bones, open wounds. */
    void hurt(Person p, int part, float dmg, float x, float y, float dx, float dy) {
        if (dmg <= 0f || part < 0) return;
        if (p.kind == Person.CONSCIOUS && !p.dead) { dmg *= 0.2f; if (fx.rf() < 0.3f) fx.sparks(x, y, 3, 0xFFb48cff); }   // its mind turns most of the harm aside
        bloodStyle(p);
        p.flash = 0.12f;
        p.hp[part] -= dmg;
        if (p.kind == Person.ROBOT) fx.sparks(x, y, 4, 0xFFffd25a);
        else if (p.kind == Person.SKELETON) fx.debris(x, y, 2, 0xFFf0ead6, 160f);
        else if (dmg > 3f) {
            fx.blood(x, y, dx, dy, (int) Math.min(10, 2 + dmg * 0.25f));
            if (dmg > 18f && fx.gore && p.fleshy()) fx.mist(x, y, dx, dy, dmg * 0.12f);
            if (dmg > 12f && fx.gore && p.fleshy()) for (int mk = 0; mk < 8; mk++) fx.add(Fx.BLOOD, x, y, dx * 120f + fx.rr(220f), dy * 120f - fx.rf() * 200f, 0.6f, 1.1f, fx.bloodA);   // a fine mist
            if (p.fleshy()) {
                p.soak[part] = Math.min(1f, p.soak[part] + dmg * 0.012f);
                // a hard hit sprays the wall behind
                if (dmg > 14f && fx.gore && rnd.nextFloat() < 0.5f) { fx.wallSplat(x + dx * 30f + fx.rr(20f), y + dy * 20f + fx.rr(20f), 6f + Math.min(18f, dmg * 0.25f), fx.bloodA); stats.splats++; }
            }
        }
        if (!p.dead && p.organic()) p.blood -= dmg * 0.22f;
        if (!p.dead && p.kind == Person.ZOMBIE) p.blood -= dmg * 0.18f;
        if (dmg > 9f && !p.dead) {
            float kt = Math.min(5f, 1.1f + dmg * 0.06f) * (p.kind == Person.ROBOT ? 0.5f : 1f);
            p.ko = Math.max(p.ko, kt);
            p.tone = 0f;
        }
        if (p.hp[part] <= 0f && !p.broken[part]) {
            p.broken[part] = true;
            if (sfx != null) sfx.crunch();
            if (p.organic()) p.bleed[part] = Math.max(p.bleed[part], 6f);
            if (part == Person.HEAD) { if (!p.dead) { kill(p); } }
            else if (part == Person.CHEST && !p.dead && p.hp[Person.CHEST] < -40f) kill(p);
            else if (!p.dead) { p.ko = Math.max(p.ko, 0.6f); p.tone = 0f; }
        }
        if (p.blood <= 0f && !p.dead) kill(p);
        // a part far beyond destroyed bursts into pieces
        if (p.hp[part] < -Person.maxHp(p, part) * 1.7f && dmg > 20f && !p.gibbed[part]) { gib(p, part, dx, dy); return; }
        // deep damage tears the joint (dismemberment) for the extremities
        if (p.hp[part] < -60f) {
            int j = Person.PART_JOINT[part];
            if (j >= 0 && j != Person.WAIST && !p.severed[j]) sever(p, j, x, y);
        }
        rumble += Math.min(0.5f, dmg * 0.01f);
    }

    static final int[][] DETACH = {
        {Person.HEAD},
        {Person.CHEST, Person.HEAD, Person.UARM_F, Person.FARM_F, Person.UARM_B, Person.FARM_B},
        {Person.UARM_F, Person.FARM_F}, {Person.FARM_F}, {Person.UARM_B, Person.FARM_B}, {Person.FARM_B},
        {Person.THIGH_F, Person.SHIN_F, Person.FOOT_F}, {Person.SHIN_F, Person.FOOT_F}, {Person.FOOT_F},
        {Person.THIGH_B, Person.SHIN_B, Person.FOOT_B}, {Person.SHIN_B, Person.FOOT_B}, {Person.FOOT_B},
    };

    /** Cuts a joint: the limb flies off. */
    void sever(Person p, int j, float x, float y) {
        if (p.severed[j]) return;
        Joint jn = p.jt[j];
        if (!jn.removed) sim.remove(jn);
        p.severed[j] = true;
        p.sevT[j] = 0.001f;
        stats.severed++;
        jn.muscle = false;
        int g = ++Person.groupSeq;
        for (int part : DETACH[j]) for (Shape s : p.rb[part].shapes) s.group = g;
        bloodStyle(p);
        if (p.fleshy()) {
            fx.blood(x, y, 0f, -0.3f, 18);
            fx.wallSplat(x + fx.rr(25f), y + fx.rr(20f), 9f + fx.rf() * 10f, fx.bloodA);
            for (int part : stumpParts(j)) { p.bleed[part] = Math.max(p.bleed[part], 9f); p.soak[part] = Math.min(1f, p.soak[part] + 0.3f); }
            for (int part : DETACH[j]) { p.bleed[part] = Math.max(p.bleed[part], 6f); p.soak[part] = Math.min(1f, p.soak[part] + 0.5f); }
            if (!p.dead) p.blood -= 6f;
        } else fx.sparks(x, y, 14, 0xFFffd25a);
        if (sfx != null) sfx.crunch();
        alarm(x, y, 450f, 3f);
        if (!p.dead) { p.ko = Math.max(p.ko, j == Person.NECK ? 99f : 1.2f); p.tone = 0f; }
        if (j == Person.NECK || j == Person.WAIST) kill(p);
        rumble += 0.3f;
    }

    private static int[] stumpParts(int j) {
        switch (j) {
            case Person.NECK: return new int[]{Person.CHEST};
            case Person.SH_F: case Person.EL_F: return new int[]{j == Person.SH_F ? Person.CHEST : Person.UARM_F};
            case Person.SH_B: case Person.EL_B: return new int[]{j == Person.SH_B ? Person.CHEST : Person.UARM_B};
            case Person.HIP_F: case Person.HIP_B: return new int[]{Person.PELVIS};
            case Person.KNEE_F: return new int[]{Person.THIGH_F};
            case Person.KNEE_B: return new int[]{Person.THIGH_B};
            default: return new int[]{Person.PELVIS};
        }
    }

    @Override public void jointBroken(Joint j) {
        if (j.tag == Build.TAG) {                       // a construction let go: pieces fall and debris flies
            float x = j.anchorBX(), y = j.anchorBY();
            fx.debris(x, y, 7, Build.WOOD, 200f);
            fx.dust(x, y, 26f, 3);
            fx.smoke(x, y, 10, 0xFF9a9a9a);
            for (int k = 0; k < 3; k++) fx.smoke(x + fx.rr(30f), y + fx.rr(20f), 12f, 0xFFb3a595);
            // the structure around a lost joint carries more load: its pieces weaken and crack, so collapses spread
            for (int side = 0; side < 2; side++) {
                RB rb = side == 0 ? j.a : j.b;
                if (rb == null || !(rb.user instanceof Prop)) continue;
                Prop o = (Prop) rb.user;
                if (!breakable(o) || o.removed) continue;
                crack(o, x, y, 0.3f);
                wear(o, toughness(o) * 0.22f, true);
            }
            stats.collapses++;
            if (sfx != null) sfx.crunch();
            stats.destroyed++;
            rumble += 0.12f;
            return;
        }
        if (j.tag == Machines.IMPALE_TAG) {             // pulled off the spikes
            fx.bloodA = 0xFFa80f18; fx.bloodB = 0xFF5e0a0f;
            fx.blood(j.anchorBX(), j.anchorBY(), 0f, -0.5f, 8);
            if (sfx != null) sfx.splat();
            return;
        }
        if (j.user instanceof Person) {
            Person p = (Person) j.user;
            int idx = j.tag;
            if (idx >= 0 && idx < Person.NJOINTS && !p.severed[idx]) {
                j.removed = true;
                // already removed by the Sim: replay the bookkeeping
                p.severed[idx] = true;
                stats.severed++;
                int g = ++Person.groupSeq;
                for (int part : DETACH[idx]) for (Shape s : p.rb[part].shapes) s.group = g;
                bloodStyle(p);
                float x = j.anchorBX(), y = j.anchorBY();
                if (p.fleshy()) {
                    fx.blood(x, y, 0f, -0.3f, 18);
                    for (int part : stumpParts(idx)) p.bleed[part] = Math.max(p.bleed[part], 9f);
                    for (int part : DETACH[idx]) p.bleed[part] = Math.max(p.bleed[part], 6f);
                    if (!p.dead) p.blood -= 6f;
                } else fx.sparks(x, y, 14, 0xFFffd25a);
                if (sfx != null) sfx.crunch();
                if (!p.dead) { p.ko = Math.max(p.ko, idx == Person.NECK ? 99f : 1.2f); p.tone = 0f; }
                if (idx == Person.NECK || idx == Person.WAIST) kill(p);
                rumble += 0.3f;
            }
        } else if (j.user instanceof Prop && ((Prop) j.user).type == Items.ROPE_ITEM) {
            fx.sparks(j.anchorBX(), j.anchorBY(), 6, 0xFFe8c48a);
        }
    }

    // impacts ------------------------------------------------------------------------------------

    /** per-part damage cooldown shared by both sides of a contact */
    @Override public void impact(Shape a, Shape b, float dv, float px, float py, float nx, float ny) {
        impactOn(a, b, dv, px, py, -nx, -ny);
        if (b != null) impactOn(b, a, dv, px, py, nx, ny);
        else if (dv > 300f) { if (sfx != null) sfx.thud(Math.min(1f, dv / 1400f)); rumble += Math.min(0.3f, dv * 0.0002f); }
        if (dv > 600f && b != null && sfx != null) sfx.thud(Math.min(1f, dv / 1600f));
    }

    private void impactOn(Shape s, Shape other, float dv, float px, float py, float dx, float dy) {
        Object u = s.body.user;
        if (u instanceof Person) {
            Person p = (Person) u;
            if (p.removed) return;
            int part = Person.partOf(p, s);
            if (part < 0 || p.hitCd[part] > 0f) return;
            float thr = part == Person.HEAD ? 520f : (part == Person.FOOT_F || part == Person.FOOT_B ? 1250f : (part == Person.SHIN_F || part == Person.SHIN_B ? 1000f : (part >= Person.THIGH_F ? 880f : 640f)));
            if (p.kind == Person.ROBOT) thr *= 1.6f;
            boolean sharp = other != null && other.body.user instanceof Prop && ((Prop) other.body.user).sharp;
            if (p.frozenT > 0f && dv > 1150f) { shatterQ.add(p); return; }
            if (sharp && dv > 220f && ((Prop) other.body.user).type == Items.SPIKES) { impQ.add(p); impQP.add(part); impQS.add((Prop) other.body.user); impQX.add(px); impQY.add(py); p.hitCd[part] = 0.3f; return; }
            float heavy = 1f;
            if (other != null) {
                float om = other.body.movable() ? other.body.m : 20000f;
                heavy = Math.max(0.35f, Math.min(2.2f, (float) Math.sqrt(om / Math.max(1f, s.body.m)) * 0.9f));
                if (other.body.user instanceof Person) heavy = Math.min(heavy, 0.9f);
            }
            if (sharp && dv > 140f) {
                p.hitCd[part] = 0.18f;
                Prop blade = (Prop) other.body.user;
                if ((Items.isTrap(blade.type) || blade.type == Items.KNIFE || blade.type == Items.SWORD || blade.type == Items.SAW) && flesh(p)) blade.wear = Math.min(1f, blade.wear + 0.15f);
                boolean glassEdge = ((Prop) other.body.user).color == Build.GLASS;
                wound(p, part, Person.W_CUT, px, py, dx, dy, (5f + Math.min(9f, dv * 0.01f)) * (glassEdge ? 0.6f : 1f));
                hurt(p, part, (8f + dv * 0.05f) * (glassEdge ? 0.3f : 1f), px, py, dx, dy);
                if (dv > 330f && rnd.nextFloat() < (glassEdge ? 0.06f : 0.55f)) {
                    int j = Person.PART_JOINT[part];
                    if (j >= 0 && j != Person.WAIST && !p.severed[j]) sever(p, j, px, py);
                }
                stats.hits++;
            } else if (dv > thr) {
                p.hitCd[part] = 0.2f;
                if (dv > thr * 4.5f && heavy >= 0.9f && p.kind != Person.ROBOT) { gibQ.add(p); gibQP.add(part); return; }
                float d = (dv - thr) * 0.05f * heavy;
                if (d > 6f) wound(p, part, Person.W_BRUISE, px, py, dx, dy, 3f + Math.min(7f, d * 0.25f));
                hurt(p, part, d, px, py, dx, dy);
            }
            // a hurt person drops what they were doing when thrown hard
            if (dv > 1000f && !p.dead && p.ko <= 0f && (part == Person.PELVIS || part == Person.CHEST || part == Person.HEAD)) { p.ko = 0.9f; p.tone = 0f; }
        } else if (u instanceof Prop) {
            Prop q = (Prop) u;
            if (q.removed) return;
            boolean sharp = other != null && (other.body.user instanceof Prop && ((Prop) other.body.user).sharp);
            if (q.type == Items.BALLOON) { if (dv > 90f || sharp) pop(q); return; }
            if (q.type == Items.MELON) { if (dv > 480f || (sharp && dv > 100f)) smash(q); return; }
            if (q.type == Items.POOP) { if (dv > 700f && q.age > 0.5f) squish(q); return; }
            if (q.gib && q.bloody && fx.gore && dv > 240f && q.splatT <= 0f) {
                q.splatT = 0.25f;
                for (int k = 0; k < 4; k++) fx.add(Fx.BLOOD, px, py, dx * 90f + fx.rr(140f), -fx.rf() * 220f, 1.5f, 2f + fx.rf() * 3f, q.color2);
                if (sfx != null && dv > 420f) sfx.splat();
            }
            if (q.animal()) {
                if (sharp && dv > 150f) hurtAnimal(q, 10f + dv * 0.04f, px, py, dx, dy);
                if (!sharp && dv > 750f) hurtAnimal(q, (dv - 750f) * 0.05f, px, py, dx, dy);
                return;
            }
            if (q.explosive && q.fuse < 0f && q.type != Items.C4 && dv > 1500f && q.age > 0.8f) q.fuse = 0.05f;
            if (q.machine() && dv > 600f) damageMachine(q, (dv - 600f) * 0.08f);
            if (q.isStruct && dv > 420f && q.dustCd <= 0f && !q.main().frozen) {        // a falling floor or wall raises dust where it lands
                q.dustCd = 0.4f;
                fx.dust(px, py, Math.min(46f, 12f + Math.max(q.hw, q.hh) * 0.3f), 2 + (int) Math.min(4f, dv / 500f));
            }
            if (breakable(q)) {
                float th = q.color == Build.GLASS ? 150f : (sharp ? 200f : 650f);
                boolean wreck = other != null && other.body.movable() && other.body.m > 5000f;     // a wrecking ball breaks what a crate would only dent
                if (wreck) th = 180f;
                // the contact speed is noisy for heavy welded stacks: cap it by how fast things were really moving
                float osp = other == null ? 0f : (other.body.user instanceof Prop ? ((Prop) other.body.user).lastSp : (float) Math.hypot(other.body.vx, other.body.vy));
                dv = Math.min(dv, q.lastSp + osp);
                if (dv > th) {
                    float heavy = 1f;
                    if (other != null) {
                        float om = other.body.movable() ? other.body.m : 20000f;
                        heavy = Math.max(0.3f, Math.min(wreck ? 7f : 2.5f, (float) Math.sqrt(om / Math.max(1f, s.body.m))));
                    }
                    float dmg = (dv - th) * 0.04f * heavy * (sharp ? 2f : 1f);
                    crack(q, px, py, dmg / Math.max(20f, toughness(q)));
                    wear(q, dmg, true);
                }
            } else if ((q.type == Items.BARREL || q.type == Items.XBARREL || q.type == Items.STEEL || q.type == Items.FRIDGE) && dv > 520f) {
                crack(q, px, py, (dv - 520f) * 0.0012f);       // dents and scratches
            }
        }
    }

    // --------------------------------------------------------------------------- destruction ---

    /** Records a wound on the skin of a part (bullet hole, cut, burn, bruise) in its own frame. */
    void wound(Person p, int part, int kind, float x, float y, float dx, float dy, float size) {
        if (part < 0 || p.gibbed[part] || p.rb[part].shapes.isEmpty()) return;
        Shape s = p.rb[part].shapes.get(0);
        float ex = x - s.cx, ey = y - s.cy;
        float u = ex * s.ax + ey * s.ay, v = -ex * s.ay + ey * s.ax;
        if (s.type == Shape.CAPSULE) {
            u = Math.max(-s.hl - s.r * 0.4f, Math.min(s.hl + s.r * 0.4f, u));
            v = Math.max(-s.r * 0.62f, Math.min(s.r * 0.62f, v));
        } else if (s.type == Shape.CIRCLE) {
            float d = (float) Math.sqrt(u * u + v * v), m = s.r * 0.62f;
            if (d > m) { u *= m / d; v *= m / d; }
        } else {
            u = Math.max(-s.hl * 0.85f, Math.min(s.hl * 0.85f, u));
            v = Math.max(-s.hh * 0.85f, Math.min(s.hh * 0.85f, v));
        }
        int i = p.wNext;
        p.wNext = (p.wNext + 1) % Person.MAXW;
        if (p.nw < Person.MAXW) p.nw++;
        p.wpart[i] = (byte) part; p.wkind[i] = (byte) kind; p.wt[i] = 0f;
        p.wu[i] = u; p.wv[i] = v; p.ws[i] = size * p.scale;
        // cuts follow the blow direction, in the shape frame
        p.wa[i] = (float) Math.atan2(-dx * s.ay + dy * s.ax, dx * s.ax + dy * s.ay) + (rnd.nextFloat() - 0.5f) * 0.6f;
    }

    /** Blows a part of a person into meat (or metal, or bone) chunks. */
    void gib(Person p, int part, float dx, float dy) { gib(p, part, dx, dy, true); }

    /** chunks=false: the part just disappears (eaten) with a little blood. */
    void gib(Person p, int part, float dx, float dy, boolean chunks) {
        if (p.removed || part < 0 || p.gibbed[part]) return;
        RB b = p.rb[part];
        float bx = b.x, by = b.y, vx = b.vx, vy = b.vy;
        for (int j = 0; j < Person.NJOINTS; j++) {
            Joint jn = p.jt[j];
            if (!p.severed[j] && (jn.a == b || jn.b == b)) sever(p, j, bx, by);
        }
        p.gibbed[part] = true;
        p.bleed[part] = 0f;
        for (Shape s : b.shapes) s.sensor = true;
        b.vx = b.vy = 0f; b.w = 0f;
        b.setFrozen(true);
        for (int k = 0; k < p.nw; k++) if (p.wpart[k] == part) p.ws[k] = 0f;
        stats.gibs++;
        bloodStyle(p);
        if (fx.gore && p.fleshy()) {
            // gore V5: whoever stands near gets sprayed
            for (int k = 0; k < ents.size(); k++) {
                Ent e2 = ents.get(k);
                if (!(e2 instanceof Person) || e2 == p) continue;
                Person q2 = (Person) e2;
                float dd = (float) Math.abs(q2.cx() - bx);
                if (dd > 260f || !q2.fleshy()) continue;
                float amt = 0.45f * (1f - dd / 260f);
                for (int pi = 0; pi < Person.NPARTS; pi++) q2.soak[pi] = Math.min(1f, q2.soak[pi] + amt * (pi == Person.CHEST || pi == Person.HEAD || pi == Person.UARM_F ? 1f : 0.5f));
            }
        }
        boolean metal = p.kind == Person.ROBOT, bone = p.kind == Person.SKELETON;
        Shape s0 = b.shapes.get(0);
        float size = s0.type == Shape.CIRCLE ? s0.r : (s0.type == Shape.CAPSULE ? s0.r + s0.hl * 0.35f : (s0.hl + s0.hh) * 0.4f);
        if (chunks) spawnGibs(p, part, bx, by, vx, vy, dx, dy, size, s0.color, metal, bone);
        if (p.frozenT > 0f) { fx.debris(bx, by, 6, 0xFFcfeeff, 260f); }
        else if (!chunks) { fx.blood(bx, by, 0f, -0.4f, 8); if (sfx != null) sfx.splat(); }
        else if (metal) { fx.sparks(bx, by, 24, 0xFFffd25a); fx.smoke(bx, by, 10f, 0xFF3c3c3c); }
        else if (bone) fx.debris(bx, by, 12, 0xFFf0ead6, 320f);
        else {
            // a mist of blood in every direction, a heavier spray along the blow, and a few droplets that hang
            if (fx.gore && p.fleshy()) {
                for (int k = 0; k < 3; k++) fx.wallSplat(bx + dx * 30f + fx.rr(60f), by + dy * 20f + fx.rr(45f), 14f + fx.rf() * 20f, k == 0 ? fx.bloodA : fx.bloodB);
                stats.splats += 3;
            }
            for (int k = 0; k < 8; k++) { float an = k * 0.785f + rnd.nextFloat() * 0.4f; fx.blood(bx, by, (float) Math.cos(an), (float) Math.sin(an) - 0.3f, 6); }
            fx.blood(bx, by, dx, dy, 22);
            fx.debris(bx, by, 6, p.kind == Person.ZOMBIE ? 0xFF4f7d2a : 0xFF8e1111, 300f);
            for (int k = 0; k < 5; k++) fx.add(Fx.SMOKE, bx + fx.rr(14f), by + fx.rr(14f), fx.rr(60f), -30f - fx.rf() * 50f, 0.9f, 6f + fx.rf() * 6f, p.kind == Person.ZOMBIE ? 0x886aa63a : 0x88a3202a);
        }
        if (sfx != null && chunks) { sfx.splat(); sfx.crunch(); }
        if (chunks) alarm(bx, by, 700f, 5f);
        if (!p.dead && (part == Person.HEAD || part == Person.CHEST || part == Person.PELVIS)) kill(p);
        else if (!p.dead) { p.ko = Math.max(p.ko, 2f); p.tone = 0f; p.blood -= 15f; if (p.blood <= 0f) kill(p); }
        if (chunks) rumble += 0.35f;
    }

    // -------------------------------------------------------------------------------- fridge ---

    /** The fridge door swings; once it is wide open the frozen person inside topples out. */
    private void fridgeTick(Prop q, float dt) {
        float target = q.on ? 1f : 0f;
        if (q.work < target) q.work = Math.min(target, q.work + dt * 2.2f);
        else if (q.work > target) q.work = Math.max(target, q.work - dt * 2.2f);
        if (q.main().invM > 0f) q.main().setFrozen(true);           // fridges stay where they are
        boolean cold = q.work > 0.15f && q.meal != null;
        if (cold && rnd.nextFloat() < dt * 14f)
            fx.add(Fx.SMOKE, q.cx() + fx.rr(q.hw * 0.8f), q.cy() + q.hh * 0.6f, q.homeDirV * (20f + fx.rf() * 30f), 10f + fx.rf() * 20f, 1.6f, 5f + fx.rf() * 4f, 0x99cfeeff);
        if (q.on && q.work >= 0.99f && q.meal != null && !q.meal.removed) releaseInmate(q.meal, q.homeDirV);
    }

    void toggleFridge(Prop q) {
        q.on = !q.on;
        if (sfx != null) sfx.thud(0.35f);
    }

    /** Wakes the frozen person up from the fridge (or wherever it was held): the statue tips over, ice and all. */
    void releaseInmate(Person in, int out) {
        Prop fr = in.cell;
        in.cell = null;
        if (fr != null) fr.meal = null;
        for (int k = 0; k < Person.NPARTS; k++) {
            if (in.gibbed[k]) continue;
            RB b = in.rb[k];
            b.setFrozen(false);
            for (Shape sh : b.shapes) sh.sensor = false;
        }
        in.frozenT = 40f;
        in.ko = 40f;
        in.tone = 0f;
        for (int k = 0; k < Person.NPARTS; k++) {
            if (in.gibbed[k]) continue;
            RB b = in.rb[k];
            float lift = k == Person.HEAD || k == Person.CHEST ? 1f : 0.45f;
            b.vx = out * 210f * lift; b.vy = -30f;
        }
        RB h = in.rb[Person.HEAD];
        h.applyImpulse(out * h.m * 90f, 0f, h.x, h.y);
        stats.fridges++;
        RB c = in.rb[Person.CHEST];
        for (int i = 0; i < 16; i++) fx.add(Fx.SMOKE, c.x + fx.rr(40f), c.y + fx.rr(60f), out * (40f + fx.rf() * 80f), fx.rr(30f), 1.6f, 6f + fx.rf() * 5f, 0xAAdff4ff);
        if (sfx != null) sfx.crunch();
        rumble += 0.15f;
    }

    /** Puts a frozen person inside a new fridge. */
    private void stockFridge(Prop fr, float x) {
        Person in = newPerson(x, sim.floorY - 93f, 1f, fr.homeDirV, Person.HUMAN);
        if (in == null) return;
        Machines.freeze(this, in, 1e9f);
        in.cell = fr; fr.meal = in;
        for (RB b : in.rb) {
            b.vx = b.vy = b.w = 0f;
            b.setFrozen(true);
            for (Shape sh : b.shapes) sh.sensor = true;
        }
        for (RB b : fr.bodies) for (Shape sh : b.shapes) sh.group = in.group;
    }

    /** People nearby panic: they run away from this spot for a while. */
    void alarm(float x, float y, float r, float secs) {
        for (int i = 0; i < ents.size(); i++) {
            Ent e = ents.get(i);
            if (!(e instanceof Person)) continue;
            Person q = (Person) e;
            if (q.kind != Person.HUMAN || q.dead || Math.abs(q.cx() - x) > r || Math.abs(q.cy() - y) > r) continue;
            q.panicT = Math.max(q.panicT, secs);
            q.alarmX = x;
        }
    }

    /** One loose chunk (flesh, bone, organ or metal) thrown out of a gibbed part. */
    private Prop chunk(float x, float y, float hw, float hh, int col, int col2, boolean round, boolean isBone, boolean bloody, float dens,
                       float vx, float vy, float dx, float dy, float power) {
        if (!canAdd()) return null;
        Prop c = round ? Prop.gibBall(x, y, hw, col, dens) : Prop.block(x, y, hw, hh, col, dens, false);
        c.gib = true; c.round = round; c.bone = isBone; c.bloody = bloody; c.color2 = col2;
        c.register(sim);
        RB r = c.main();
        r.setAngle(rnd.nextFloat() * 6.283f);
        float sp = (180f + rnd.nextFloat() * 420f) * power, ang = rnd.nextFloat() * 6.283f;
        r.vx = vx * 0.5f + dx * 220f + (float) Math.cos(ang) * sp;
        r.vy = vy * 0.5f + dy * 220f + (float) Math.sin(ang) * sp - 160f;
        r.w = fx.rr(34f);
        add(c);
        keepChunk(c);
        return c;
    }

    /** What a part is made of when it bursts: meat with a raw inside, bone shards, organs; or plates and gears for robots. */
    private void spawnGibs(Person p, int part, float bx, float by, float vx, float vy, float dx, float dy, float size, int outer, boolean metal, boolean skeleton) {
        boolean gore = fx.gore, zombie = p.kind == Person.ZOMBIE, ice = p.frozenT > 0f;
        int raw = zombie ? 0xFF8a9b3a : 0xFFb0252f;
        int bonec = 0xFFe9e5d3;
        boolean limb = part != Person.CHEST && part != Person.PELVIS && part != Person.HEAD;
        if (metal) {
            for (int k = 0; k < 4; k++) chunk(bx + fx.rr(size), by + fx.rr(size), Math.max(3.5f, size * (0.3f + rnd.nextFloat() * 0.3f)), Math.max(2.5f, size * 0.2f),
                    k % 2 == 0 ? 0xFF6b737d : dark(outer, 0.2f), 0, false, false, false, 2f, vx, vy, dx, dy, 1f);
            for (int k = 0; k < 2; k++) chunk(bx + fx.rr(size), by + fx.rr(size), 4.5f, 4.5f, 0xFF8d96a3, 0, true, false, false, 2.4f, vx, vy, dx, dy, 1f);
            return;
        }
        int nFlesh = skeleton ? 0 : (part == Person.CHEST ? 4 : (part == Person.PELVIS ? 3 : (part == Person.HEAD ? 2 : 3)));
        for (int k = 0; k < nFlesh; k++) {
            float hw = Math.max(3.5f, size * (0.3f + rnd.nextFloat() * 0.3f)), hh = Math.max(3f, hw * (0.55f + rnd.nextFloat() * 0.4f));
            int col = ice ? Renderer.mix(k % 2 == 0 ? outer : raw, 0xFFcfeeff, 0.6f) : outer;
            int inner = ice ? 0xFFe6f6ff : (gore ? raw : dark(outer, 0.3f));
            chunk(bx + fx.rr(size), by + fx.rr(size), hw, hh, col, inner, false, false, gore && !ice, 1f, vx, vy, dx, dy, 1f);
        }
        if (!gore && !skeleton) return;
        int nBone = skeleton ? 5 : (part == Person.CHEST ? 3 : (part == Person.HEAD ? 3 : (part == Person.PELVIS ? 2 : 2)));
        for (int k = 0; k < nBone; k++) {
            boolean skull = part == Person.HEAD && !skeleton;
            float hw = skull ? 3.5f + rnd.nextFloat() * 3f : (limb ? 8f : 7f) + rnd.nextFloat() * 5f, hh = skull ? 3f + rnd.nextFloat() * 2f : 1.9f + rnd.nextFloat() * 0.6f;
            int bc = ice ? 0xFFe6f6ff : (zombie ? 0xFFcfd2a8 : bonec);
            chunk(bx + fx.rr(size), by + fx.rr(size), hw, hh, bc, 0, false, true, false, 0.8f, vx, vy, dx, dy, 1.1f);
        }
        if (skeleton || ice) return;
        // organs and the brain
        if (part == Person.CHEST) {
            chunk(bx + fx.rr(8f), by + fx.rr(8f), 6.5f, 6.5f, zombie ? 0xFF5a7a2a : 0xFF8f1d2c, raw, true, false, true, 1.1f, vx, vy, dx, dy, 0.9f);
            chunk(bx + fx.rr(8f), by + fx.rr(8f), 5.5f, 5.5f, zombie ? 0xFF6e8a3a : 0xFF7a3b5a, raw, true, false, true, 1.1f, vx, vy, dx, dy, 0.9f);
        } else if (part == Person.HEAD) {
            chunk(bx, by, 7f, 7f, zombie ? 0xFF8aa86a : 0xFFd98aa0, raw, true, false, true, 1f, vx, vy, dx, dy, 0.8f);
        } else if (part == Person.PELVIS) {
            chunk(bx + fx.rr(6f), by + fx.rr(6f), 5.5f, 5.5f, zombie ? 0xFF6e8a3a : 0xFFc2606a, raw, true, false, true, 1.1f, vx, vy, dx, dy, 0.9f);
        }
    }

    // ------------------------------------------------------------------------------ animals ---

    /** Damage to an animal: blood, a yelp, and it dies at zero (bursts far below). */
    void hurtAnimal(Prop a, float dmg, float x, float y, float dx, float dy) {
        if (a.removed || dmg <= 0f) return;
        a.hp -= dmg;
        a.flash = 0.12f;
        fx.bloodA = 0xFFa80f18; fx.bloodB = 0xFF5e0a0f;
        if (dmg > 3f) fx.blood(x, y, dx, dy, (int) Math.min(8, 2 + dmg * 0.2f));
        int k = a.type - Items.DOG;
        if (!a.dead && dmg > 4f && a.barkT <= 0f) { a.barkT = 0.5f; if (sfx != null) sfx.call(Fauna.PITCH[k] * 1.35f); }
        if (!a.dead && a.hp <= 0f) { a.dead = true; a.mood = "Muerto"; a.meal = null; if (sfx != null) sfx.crunch(); }
        if (a.hp < -Prop.ANIMAL_HP[k] * 1.3f) gibAnimal(a, dx, dy);
    }

    void gibAnimal(Prop a, float dx, float dy) {
        if (a.removed) return;
        RB b = a.main();
        float[] d = a.dims();
        float bx = b.x, by = b.y, vx = b.vx, vy = b.vy;
        remove(a);
        stats.gibs++;
        int n = a.type == Items.RAT ? 3 : 6;
        for (int k = 0; k < n && canAdd(); k++) {
            float hw = Math.max(3f, d[1] * (0.4f + rnd.nextFloat() * 0.4f)), hh = Math.max(2.5f, hw * (0.6f + rnd.nextFloat() * 0.4f));
            int col = !fx.gore ? (k % 2 == 0 ? a.color : dark(a.color, 0.25f)) : (k % 3 == 0 ? a.color : (k % 3 == 1 ? 0xFFa3202a : 0xFFc94a52));
            Prop c = Prop.block(bx + fx.rr(d[0]), by + fx.rr(d[1]), hw, hh, col, 1f, false);
            c.gib = true;
            c.register(sim);
            RB r = c.main();
            r.setAngle(rnd.nextFloat() * 6.283f);
            float sp = 240f + rnd.nextFloat() * 380f, ang = rnd.nextFloat() * 6.283f;
            r.vx = vx * 0.5f + dx * 200f + (float) Math.cos(ang) * sp;
            r.vy = vy * 0.5f + dy * 200f + (float) Math.sin(ang) * sp - 150f;
            add(c);
            keepChunk(c);
        }
        fx.bloodA = 0xFFa80f18; fx.bloodB = 0xFF5e0a0f;
        fx.blood(bx, by, 0f, -0.4f, 24);
        if (sfx != null) { sfx.splat(); sfx.crunch(); }
        rumble += 0.25f;
    }

    /** A poop is squashed: brown splat. */
    void squish(Prop q) {
        if (q.removed) return;
        for (int i = 0; i < 10; i++) fx.add(Fx.BLOOD, q.cx(), q.cy(), fx.rr(220), -fx.rf() * 220f, 1.2f, 2.5f + fx.rf() * 2.5f, i % 2 == 0 ? 0xFF6b4423 : 0xFF4f3018);
        if (sfx != null) sfx.splat();
        remove(q);
    }

    private static int dark(int c, float t) { return Renderer.dark(c, t); }
    private static boolean flesh(Person p) { return p.fleshy(); }

    final ArrayList<Prop> rubble = new ArrayList<>();

    /**
     * Shatter 2: up to MAX_CHUNKS loose pieces are kept (most of them asleep, so they cost little); past that the
     * oldest one that lies still becomes fixed rubble, and only past MAX_RUBBLE does the oldest rubble go.
     */
    void keepChunk(Prop c) {
        chunks.add(c);
        while (chunks.size() > MAX_CHUNKS) {
            Prop o = chunks.remove(0);
            if (o.removed) continue;
            if (!o.bodies.isEmpty() && o.lastSp < 25f && !o.burning) {
                o.main().setFrozen(true);
                o.rubble = true;
                rubble.add(o);
                while (rubble.size() > MAX_RUBBLE) { Prop r = rubble.remove(0); if (!r.removed) remove(r); }
            } else { fx.debris(o.cx(), o.cy(), 2, o.color, 80f); remove(o); }
        }
    }

    /** Things that splinter and break apart (not machines, bombs or static pillars). */
    static boolean breakable(Prop q) {
        if (q.bodies.isEmpty() || q.main().isStatic) return false;
        if (q.color == Build.GLASS && q.frag) return false;       // shards do not break again
        return q.type == Items.CRATE || q.type == Items.BIGCRATE || q.type == Items.PLANK || q.type == Items.BLOCK || q.type == Items.GLASS;
    }

    /** How much damage a breakable thing takes before it breaks. */
    static float toughness(Prop q) {
        float base;
        if (q.gib) base = 30f;
        else if (q.color == Build.GLASS) base = 30f;
        else if (q.type == Items.CRATE) base = 70f;
        else if (q.type == Items.BIGCRATE) base = 120f;
        else if (q.type == Items.PLANK) base = 80f;
        else if (q.color == Build.STEEL) base = 420f;
        else if (q.color == Build.CONCRETE) base = 230f;
        else if (q.color == Build.BRICK) base = 150f;
        else base = 85f;
        float size = Math.max(q.hw, q.hh);
        return base * Math.max(0.3f, Math.min(1f, size / 30f));
    }

    /** Adds damage to a breakable thing; it breaks when it has taken enough. */
    void wear(Prop q, float dmg, boolean deferred) {
        if (q.removed || dmg <= 0f || !breakable(q)) return;
        q.wear += dmg;
        if (q.wear < toughness(q)) {
            if (dmg > 6f) {                                   // chips fly off the damaged spot
                float cx0 = Float.isNaN(q.impX) ? q.cx() : q.impX, cy0 = Float.isNaN(q.impY) ? q.cy() : q.impY;
                fx.debris(cx0, cy0, 1 + (int) Math.min(4f, dmg / 25f), q.color == Build.GLASS ? 0xFFd8efff : q.color, 110f + dmg);
                if (q.isStruct && dmg > 20f) fx.dust(cx0, cy0, 10f, 1);
            }
            return;
        }
        if (deferred) { if (!breakQ.contains(q)) breakQ.add(q); }
        else fracture(q, q.cx(), q.cy());
    }

    /** A bullet hole: a dark pit with chipped edges (stored as a crack of strength 2). */
    void punch(Prop q, float wx, float wy, float dx, float dy) {
        if (q.bodies.isEmpty() || q.color == Build.GLASS) return;
        RB b = q.main();
        float ex = wx - b.x, ey = wy - b.y;
        float u = Math.max(-q.hw * 0.9f, Math.min(q.hw * 0.9f, ex * b.c + ey * b.s)), v = Math.max(-q.hh * 0.9f, Math.min(q.hh * 0.9f, -ex * b.s + ey * b.c));
        int slot = q.ncr < Prop.MAXCRACK ? q.ncr++ : rnd.nextInt(Prop.MAXCRACK);
        q.crU[slot] = u; q.crV[slot] = v; q.crS[slot] = 2f;
        fx.add(Fx.SMOKE, wx, wy, dx * 40f, dy * 40f - 10f, 0.5f, 5f, 0xFFb3a595);
    }

    /** Destruction engine: a crack (or a dent on metal) where something hit, in the thing's own frame. */
    void crack(Prop q, float wx, float wy, float amount) {
        if (q.bodies.isEmpty() || amount <= 0f) return;
        RB b = q.main();
        float ex = wx - b.x, ey = wy - b.y;
        float u = ex * b.c + ey * b.s, v = -ex * b.s + ey * b.c;
        u = Math.max(-q.hw * 0.9f, Math.min(q.hw * 0.9f, u));
        v = Math.max(-q.hh * 0.9f, Math.min(q.hh * 0.9f, v));
        q.impX = wx; q.impY = wy;
        // chips fly off the spot (not off metal): the harder the hit the more
        boolean metal = q.type == Items.BARREL || q.type == Items.XBARREL || q.type == Items.STEEL || q.type == Items.FRIDGE || q.color == Build.STEEL;
        if (!metal && amount > 0.06f) fx.debris(wx, wy, 1 + (int) Math.min(4f, amount * 6f), q.color == Build.GLASS ? 0xFFd8efff : q.color, 150f + amount * 200f);
        // a hit next to an old crack makes it longer
        for (int i = 0; i < q.ncr; i++) {
            if (Math.abs(q.crU[i] - u) < 10f && Math.abs(q.crV[i] - v) < 10f) { q.crS[i] = Math.min(1.6f, q.crS[i] + amount); return; }
        }
        int slot = q.ncr < Prop.MAXCRACK ? q.ncr++ : rnd.nextInt(Prop.MAXCRACK);
        q.crU[slot] = u; q.crV[slot] = v; q.crS[slot] = Math.min(1.6f, amount);
    }

    /**
     * Breaks a block/crate/plank: the piece is cut again and again around the point of impact, so the pieces
     * are small and fly fast where it was hit and large and slow far from it; tiny bits become splinters.
     */
    void fracture(Prop q, float ix, float iy) {
        if (q.removed) return;
        if (!Float.isNaN(q.impX)) { ix = q.impX; iy = q.impY; }
        RB b = q.main();
        float hw = q.hw, hh = q.hh, bx = b.x, by = b.y, a = b.a, vx = b.vx, vy = b.vy, w = b.w;
        boolean burning = q.burning;
        int col = q.color;
        // Shatter 2: the load it carried goes to the pieces it touched; they crack and may give way too
        if (q.isStruct && q.nbr != null) {
            for (Prop nb : q.nbr) {
                if (nb.removed || nb.anchor || !breakable(nb)) continue;
                crack(nb, (bx + nb.cx()) * 0.5f, (by + nb.cy()) * 0.5f, 0.25f);
                wear(nb, toughness(nb) * 0.16f, true);
            }
        }
        boolean brick = col == Build.BRICK || col == Build.CONCRETE, steel = col == Build.STEEL;
        remove(q);
        stats.broken++;
        if (!q.gib) stats.destroyed++;
        if (q.isStruct) fx.dust(bx, by, Math.min(70f, (hw + hh) * 0.5f), Math.min(8, 2 + (int) ((hw + hh) / 30f)));
        if (col == Build.GLASS) { shatterGlass(q, bx, by, a, hw, hh, vx, vy, w, ix, iy); return; }
        // splinters and dust by material
        int nsp = Math.min(16, 4 + (int) ((hw + hh) * 0.15f));
        for (int k = 0; k < nsp; k++) {
            float an = rnd.nextFloat() * 6.283f, sp = 120f + rnd.nextFloat() * 300f;
            fx.add(Fx.DEBRIS, ix + fx.rr(hw * 0.4f), iy + fx.rr(hh * 0.4f), (float) Math.cos(an) * sp, (float) Math.sin(an) * sp - 140f, 0.9f + rnd.nextFloat() * 0.8f,
                    brick ? 2.5f + rnd.nextFloat() * 3f : 1.6f + rnd.nextFloat() * 2.4f, k % 3 == 0 ? Renderer.dark(col, 0.25f) : col);
        }
        fx.smoke(ix, iy, brick ? 16f : 9f, brick ? 0xFFb09a8a : (steel ? 0xFF7a7a7a : 0xFFa89a86));
        if (brick) for (int k = 0; k < 4; k++) fx.smoke(bx + fx.rr(hw), by + fx.rr(hh), 10f, 0xFFc4ae9c);
        if (steel) fx.sparks(ix, iy, 12, 0xFFffd25a);
        if (sfx != null) sfx.crunch();
        rumble += 0.1f;
        if (Math.max(hw, hh) < 9f || q.gib) return;
        // pieces as rectangles in the local frame: l, t, r, b
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        float lix = (ix - bx) * ca + (iy - by) * sa, liy = -(ix - bx) * sa + (iy - by) * ca;
        lix = Math.max(-hw, Math.min(hw, lix)); liy = Math.max(-hh, Math.min(hh, liy));
        float[][] pc = new float[10][];
        int n = 1;
        pc[0] = new float[]{-hw, -hh, hw, hh};
        int cuts = Math.min(7, 2 + (int) ((hw + hh) / 26f) + (col == Build.CONCRETE ? 2 : 0));
        if (steel) cuts = Math.min(cuts, 2);                  // metal bends and tears into a few pieces, it does not crumble
        for (int c = 0; c < cuts && n < pc.length; c++) {
            // cut the piece that holds the impact point most of the time, otherwise the biggest one
            int pick = 0;
            float best = -1f;
            boolean nearHit = rnd.nextFloat() < 0.65f;
            for (int k = 0; k < n; k++) {
                float[] rk = pc[k];
                float area = (rk[2] - rk[0]) * (rk[3] - rk[1]);
                boolean holds = lix >= rk[0] - 0.5f && lix <= rk[2] + 0.5f && liy >= rk[1] - 0.5f && liy <= rk[3] + 0.5f;
                float score = nearHit ? (holds ? area + 1e6f : area) : area;
                if (score > best) { best = score; pick = k; }
            }
            float[] r = pc[pick];
            float pw = r[2] - r[0], ph = r[3] - r[1];
            if (Math.max(pw, ph) < 14f) continue;
            boolean vertical = pw > ph * (0.8f + rnd.nextFloat() * 0.5f);
            float lo = vertical ? r[0] : r[1], len = vertical ? pw : ph, at = vertical ? lix : liy;
            float f = 0.3f + rnd.nextFloat() * 0.4f;
            if (at > lo && at < lo + len) f = f * 0.5f + Math.max(0.2f, Math.min(0.8f, (at - lo) / len)) * 0.5f;
            float cut = lo + len * f;
            float[] other = r.clone();
            if (vertical) { r[2] = cut; other[0] = cut; } else { r[3] = cut; other[1] = cut; }
            pc[n++] = other;
        }
        for (int k = 0; k < n; k++) {
            if (!canAdd()) return;
            float[] r = pc[k];
            float pw = (r[2] - r[0]) * 0.5f, ph = (r[3] - r[1]) * 0.5f;
            float lx = (r[0] + r[2]) * 0.5f, ly = (r[1] + r[3]) * 0.5f;
            float wx = bx + ca * lx - sa * ly, wy = by + sa * lx + ca * ly;
            if (Math.min(pw, ph) < 2.5f || pw * ph < 30f) { fx.debris(wx, wy, 2, col, 220f); continue; }
            float jw = pw * (0.9f + rnd.nextFloat() * 0.08f), jh = ph * (0.9f + rnd.nextFloat() * 0.08f);
            Prop f = Prop.block(wx, wy, jw, jh, col, q.type == Items.BLOCK ? q.dens : 0.7f, q.flammable);
            f.frag = true;
            f.rebar = col == Build.CONCRETE;
            f.trail = q.isStruct;
            f.register(sim);
            RB rb = f.main();
            rb.setAngle(a + (rnd.nextFloat() - 0.5f) * 0.25f);
            float ox = wx - ix, oy = wy - iy, ol = (float) Math.sqrt(ox * ox + oy * oy) + 1f;
            // close to the hit: fast; far: just falls apart
            float kick = (60f + rnd.nextFloat() * 120f) + 5200f / (ol + 25f);
            rb.vx = vx - w * (wy - by) + ox / ol * kick;
            rb.vy = vy + w * (wx - bx) + oy / ol * kick - 40f;
            rb.w = w + fx.rr(8f);
            // the broken edges keep a crack or two
            f.ncr = 1; f.crU[0] = (ix - wx) * ca + (iy - wy) * sa; f.crV[0] = -(ix - wx) * sa + (iy - wy) * ca;
            f.crU[0] = Math.max(-jw, Math.min(jw, f.crU[0])); f.crV[0] = Math.max(-jh, Math.min(jh, f.crV[0])); f.crS[0] = 0.5f;
            add(f);
            keepChunk(f);
            if (burning) ignite(f);
        }
    }

    /** Glass: many thin shards with sharp edges that spray out from the hit and cut whoever they hit; a glittering burst. */
    private void shatterGlass(Prop q, float bx, float by, float a, float hw, float hh, float vx, float vy, float w, float ix, float iy) {
        stats.glass++;
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        int n = Math.min(16, 6 + (int) ((hw + hh) * 0.1f));
        for (int k = 0; k < n && canAdd(); k++) {
            float lx = (rnd.nextFloat() * 2f - 1f) * hw, ly = (rnd.nextFloat() * 2f - 1f) * hh;
            float wx = bx + ca * lx - sa * ly, wy = by + sa * lx + ca * ly;
            float sw = 2.5f + rnd.nextFloat() * Math.min(9f, Math.max(hw, hh) * 0.2f), sh = 1.1f + rnd.nextFloat() * 1.3f;
            Prop f = Prop.block(wx, wy, sw, sh, Build.GLASS, 0.4f, false);
            f.frag = true; f.sharp = true;
            f.register(sim);
            RB rb = f.main();
            rb.setAngle(rnd.nextFloat() * 6.283f);
            float ox = wx - ix, oy = wy - iy, ol = (float) Math.sqrt(ox * ox + oy * oy) + 1f;
            float kick = 120f + rnd.nextFloat() * 260f + 3600f / (ol + 30f);
            rb.vx = vx - w * (wy - by) + ox / ol * kick;
            rb.vy = vy + w * (wx - bx) + oy / ol * kick - 60f;
            rb.w = rnd.nextFloat() * 20f - 10f;
            add(f);
            keepChunk(f);
        }
        for (int k = 0; k < 18; k++) {
            float an = rnd.nextFloat() * 6.283f, sp = 120f + rnd.nextFloat() * 420f;
            fx.add(Fx.DEBRIS, ix + fx.rr(hw), iy + fx.rr(hh), (float) Math.cos(an) * sp, (float) Math.sin(an) * sp - 160f, 0.8f + rnd.nextFloat() * 0.9f, 1.5f + rnd.nextFloat() * 2.2f, k % 3 == 0 ? 0xFFffffff : 0xFFbfe3f7);
        }
        fx.sparks(ix, iy, 8, 0xFFeaf6ff);
        if (sfx != null) { sfx.pop(); sfx.crunch(); }
        rumble += 0.08f;
    }

    void pop(Prop q) {
        fx.sparks(q.cx(), q.cy(), 8, q.color);
        fx.debris(q.cx(), q.cy(), 6, q.color, 220f);
        if (sfx != null) sfx.pop();
        remove(q);
    }

    void smash(Prop q) {
        stats.melons++;
        fx.debris(q.cx(), q.cy(), 8, 0xFF3f9a3c, 300f);
        for (int i = 0; i < 12; i++) fx.add(Fx.BLOOD, q.cx(), q.cy(), fx.rr(300), -fx.rf() * 300f, 1.3f, 3f + fx.rf() * 3f, 0xFFd8344a);
        if (sfx != null) sfx.splat();
        remove(q);
    }

    // props ---------------------------------------------------------------------------------------

    private void updateProp(Prop q, float dt) {
        if (q.flash > 0f) q.flash -= dt;
        if (q.dustCd > 0f) q.dustCd -= dt;
        if (q.trail && q.lastSp > 260f && rnd.nextFloat() < dt * 9f) fx.dust(q.cx(), q.cy(), 5f + Math.max(q.hw, q.hh) * 0.2f, 1);
        if (!q.bodies.isEmpty()) { RB r = q.main(); q.lastSp = (float) Math.hypot(r.vx, r.vy) + Math.abs(r.w) * Math.max(q.hw, q.hh); }
        q.age += dt;
        RB m = q.main();
        if (q.fuse >= 0f) {
            q.fuse -= dt;
            if (rnd.nextFloat() < 0.6f && q.type != Items.TNT && q.type != Items.XBARREL)
                fx.add(Fx.SPARK, m.x, m.y - 8f, fx.rr(120), -120f - fx.rf() * 160f, 0.3f, 2f, 0xFFffc83d);
            if (q.fuse <= 0f) {
                float bx = m.x, by = m.y;
                boolean fire = q.type == Items.XBARREL;
                float r = q.blastR, pw = q.blastPow, dm = q.blastDmg;
                remove(q);
                explode(bx, by, r, pw, dm, true);
                if (fire) for (int k = 0; k < 6; k++) fx.flame(bx + fx.rr(60), by + fx.rr(30), 18f);
                return;
            }
        }
        if (q.type == Items.THRUSTER && q.thrust) {
            if (rnd.nextFloat() < dt * 60f) {
                float ux = (float) Math.sin(m.a), uy = (float) -Math.cos(m.a);
                fx.add(Fx.FLAME, m.x - ux * 20f, m.y - uy * 20f, -ux * 160f + fx.rr(40), -uy * 160f + fx.rr(40), 0.3f, 9f, 0xFFffa040);
            }
        }
        if (q.type == Items.GUN_MG && q.firing) {
            q.fireCd -= dt;
            if (q.fireCd <= 0f) { q.fireCd = 0.075f; fireGun(q); }
        }
        if (q.machine()) Mind.machineThink(this, q, dt);
        if (q.gib && q.bloody && fx.gore) {
            // gore V5: chunks sliding on the floor leave a smear
            if (m.y + q.hh >= sim.floorY - 5f && q.lastSp > 90f && rnd.nextFloat() < dt * 16f) fx.stain(m.x, 3f + Math.min(5f, q.lastSp * 0.01f), Renderer.alpha(q.color2, 0.8f));
            if (q.splatT > 0f) q.splatT -= dt;
            if (q.lastSp > 160f && rnd.nextFloat() < dt * 22f)       // a trail of drops while it flies
                fx.add(Fx.BLOOD, m.x, m.y, m.vx * 0.12f + fx.rr(30f), m.vy * 0.12f + fx.rr(30f), 1.4f, 2f + fx.rf() * 2.2f, q.color2);
        }
        if (q.type == Items.FRIDGE) fridgeTick(q, dt);
        if (q.fixedMachine()) Machines.update(this, q, dt);
        if (q.isStruct && q.relT >= 0f && m.frozen) {                 // unsupported: it lets go
            q.relT -= dt;
            if (q.relT <= 0f) {
                m.setFrozen(false);
                m.w += fx.rr(0.8f);
                fx.dust(q.cx(), q.cy(), Math.min(60f, Math.max(q.hw, q.hh) * 0.6f), 2);
                stats.destroyed++;
            }
        }
        if (Items.isTrap(q.type)) Traps.update(this, q, dt);
        if (q.animal()) Fauna.think(this, q, dt);
        else if (q.type == Items.POOP) Fauna.stink(this, q, dt);
    }

    /** Fires a gun object along its barrel with recoil. */
    void fireGun(Prop g) {
        RB b = g.main();
        float hl = g.hw;
        float dx = (float) Math.cos(b.a), dy = (float) Math.sin(b.a);
        float ox = b.x + dx * (hl + 8f), oy = b.y + dy * (hl + 8f);
        int k = (int) g.param;
        switch (k) {
            case 0: shoot(g, ox, oy, dx, dy, 24f, 950f, 1); break;
            case 1: shoot(g, ox, oy, dx, dy, 40f, 1600f, 3); break;
            default: {
                float ang = (float) Math.atan2(dy, dx) + (rnd.nextFloat() - 0.5f) * 0.07f;
                shoot(g, ox, oy, (float) Math.cos(ang), (float) Math.sin(ang), 14f, 600f, 1);
            }
        }
        float rec = (k == 1 ? 9e5f : (k == 2 ? 3e5f : 5e5f));
        b.applyImpulse(-dx * rec, -dy * rec, b.x, b.y);
        b.w += -(dx > 0 ? 1f : -1f) * 0.8f * (k == 1 ? 3f : 1f);
        fx.add(Fx.GLOW, ox, oy, 0, 0, 0.06f, 16f, 0xFFfff0b0);
        fx.sparks(ox, oy, 3, 0xFFffd25a);
        if (sfx != null) sfx.shot();
        rumble += 0.06f;
    }

    void damageMachine(Prop m, float dmg) {
        if (m.dead || dmg <= 0f) return;
        m.hp -= dmg;
        m.flash = 0.12f;
        fx.sparks(m.cx(), m.cy(), 4, 0xFFffd25a);
        if (m.hp <= 0f) {
            m.dead = true; m.on = false; m.thrust = false;
            m.mood = "Averiado";
            fx.sparks(m.cx(), m.cy(), 18, 0xFFffd25a);
            fx.smoke(m.cx(), m.cy(), 16f, 0xFF3c3c3c);
            fx.add(Fx.GLOW, m.cx(), m.cy(), 0, 0, 0.25f, 70f, 0xFFffb060);
            if (sfx != null) sfx.boom(0.15f);
            stats.machinesDown++;
            if (m.type == Items.DRONE) for (RB b : m.bodies) b.gravScale = 1f;
            if (m.aimJoint != null) m.aimJoint.muscle = false;
        }
    }

    /** The shock wave snaps construction welds near the blast, the nearer the likelier. */
    private void shockWelds(float x, float y, float R) {
        for (int i = sim.joints.size() - 1; i >= 0; i--) {
            Joint j = sim.joints.get(i);
            if (j.tag != Build.TAG || j.removed) continue;
            float dx = j.anchorBX() - x, dy = j.anchorBY() - y;
            float f = 1f - (float) Math.sqrt(dx * dx + dy * dy) / R;
            if (f <= 0.1f || rnd.nextFloat() >= (f - 0.05f) * 1.6f) continue;
            sim.remove(j);
            jointBroken(j);
        }
    }

    // ------------------------------------------------------------------------------- explosions --

    /** Blast: damages and throws everything, sets fire, detonates neighbours. power is a speed in units/s. */
    void explode(float x, float y, float R, float power, float dmg, boolean chain) {
        fx.explosion(x, y, R);
        rumble += Math.min(1.2f, R / 450f);
        stats.explosions++;
        noiseX = x; noiseT = 8f;
        if (R >= 110f && y > sim.floorY - R) fx.dust(x, sim.floorY - 8f, R * 0.5f, 3 + (int) (R / 90f));
        stats.recentBooms++;
        stats.recentT = 2f;
        if (sfx != null) sfx.boom(Math.min(1f, R / 600f));
        sim.blast(x, y, R, power);
        shockWelds(x, y, R);
        // a blast near the ground burns it black
        if (y > sim.floorY - R * 0.9f) {
            fx.stain(x, R * 1.1f, 0xE6120e0b);
            fx.stain(x + fx.rr(R * 0.3f), R * 0.6f, 0xE61c130d);
        }
        alarm(x, y, R * 2f + 300f, 6f);
        Ent[] list = snapshot();
        int n = ents.size();
        for (int i = n - 1; i >= 0; i--) {
            Ent e = list[i];
            list[i] = null;
            if (e == null || e.removed) continue;
            float dx = e.cx() - x, dy = e.cy() - y;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d - e.radius() > R) continue;
            float f = Math.max(0f, 1f - Math.max(0f, d - e.radius() * 0.6f) / R);
            if (f <= 0.02f) continue;
            if (e instanceof Prop) {
                Prop q = (Prop) e;
                if (q.type == Items.BALLOON) { if (f > 0.1f) pop(q); continue; }
                if (q.type == Items.MELON) { if (f > 0.15f) smash(q); continue; }
                if (q.type == Items.POOP) { if (f > 0.15f) squish(q); continue; }
                if (q.animal()) {
                    if (f > 0.7f && dmg > 55f) gibAnimal(q, dx / (d + 1f), dy / (d + 1f));
                    else { hurtAnimal(q, dmg * f * f * 1.6f, q.cx(), q.cy(), dx / (d + 1f), dy / (d + 1f)); if (f > 0.35f) ignite(q); }
                    continue;
                }
                if (q.explosive && q.fuse < 0f && f > 0.15f) q.fuse = 0.06f + rnd.nextFloat() * 0.25f;
                if (q.flammable && f > 0.35f) ignite(q);
                if (q.machine()) damageMachine(q, dmg * f * f * 2f);
                if (q.isStruct && f > 0.42f && breakable(q)) { q.impX = x; q.impY = y; wear(q, toughness(q) * 3f, true); }   // the blast carves a hole
                if (f > 0.1f && breakable(q)) crack(q, x, y, f);
                else if (f > 0.1f && (q.type == Items.BARREL || q.type == Items.STEEL || q.type == Items.FRIDGE)) crack(q, x, y, f * 0.6f);
                if (f > 0.1f) wear(q, dmg * f * f * 2.6f, false);
            } else {
                Person p = (Person) e;
                if (p.flammable && f > 0.35f) ignite(p);
                for (int part = 0; part < Person.NPARTS; part++) {
                    RB b = p.rb[part];
                    float px = b.x - x, py = b.y - y, pd = (float) Math.sqrt(px * px + py * py);
                    float pf = Math.max(0f, 1f - pd / R);
                    if (pf <= 0.02f) continue;
                    if (p.gibbed[part]) continue;
                    float hd = dmg * pf * pf * 0.9f;
                    if (hd > 8f) wound(p, part, Person.W_BURN, b.x - px / (pd + 1f) * 8f, b.y - py / (pd + 1f) * 8f, px, py, 4f + Math.min(8f, hd * 0.12f));
                    // point blank: the part bursts
                    if (hd > 55f && rnd.nextFloat() < (pf - 0.7f) * 2.2f) { gib(p, part, px / (pd + 1f), py / (pd + 1f)); continue; }
                    hurt(p, part, hd, b.x, b.y, px / (pd + 1f), py / (pd + 1f));
                }
                if (f > 0.4f) {
                    for (int j = 0; j < Person.NJOINTS; j++) {
                        if (p.severed[j] || j == Person.WAIST) continue;
                        if (rnd.nextFloat() < (f - 0.3f) * 1.25f) {
                            RB b = p.rb[Person.PART_JOINT_CHILD[j]];
                            sever(p, j, b.x, b.y);
                        }
                    }
                }
                if (f > 0.7f && !p.dead) kill(p);
            }
        }
    }

    // ------------------------------------------------------------------------------------ fire ---

    void ignite(Ent e) {
        if (e.burning || !e.flammable) return;
        if (e instanceof Prop && ((Prop) e).type == Items.C4) return;
        e.burning = true;
        e.burnT = e instanceof Person ? 16f : (e instanceof Prop && ((Prop) e).explosive ? 1f : 9f);
        if (e instanceof Prop && ((Prop) e).explosive && ((Prop) e).fuse < 0f) ((Prop) e).fuse = 0.4f + rnd.nextFloat() * 0.5f;
    }

    private void updateBurning(Ent e, float dt) {
        e.burnT -= dt;
        e.charT = Math.min(0.85f, e.charT + dt * 0.07f);
        int nb = e.bodies.size();
        if (nb == 0) { e.burning = false; return; }
        float rate = e instanceof Person ? 70f : 45f;
        int cnt = (int) (rate * dt + rnd.nextFloat());
        for (int k = 0; k < cnt; k++) {
            RB b = e.bodies.get(rnd.nextInt(nb));
            fx.flame(b.x, b.y, 7f + (b.shapes.isEmpty() ? 6f : b.shapes.get(0).reach() * 0.3f));
        }
        if (rnd.nextFloat() < 14f * dt) { RB b = e.bodies.get(rnd.nextInt(nb)); fx.smoke(b.x, b.y - 8f, 6f, 0xFF3c3c3c); }
        if (e instanceof Person) {
            Person p = (Person) e;
            if (!p.dead) { p.blood -= 4.5f * dt; if (p.blood <= 0f) kill(p); }
        } else if (((Prop) e).animal()) {
            Prop a = (Prop) e;
            a.hp -= 6f * dt;
            if (!a.dead && a.hp <= 0f) { a.dead = true; a.mood = "Muerto"; }
        }
        if (e instanceof Prop) {                               // wood burns through: crates and planks fall apart, houses collapse
            Prop bq = (Prop) e;
            if (bq.flammable && breakable(bq) && !bq.removed) wear(bq, toughness(bq) * 0.17f * dt, true);
        }
        if (e.burnT <= 0f) e.burning = false;
    }

    private float spreadT;

    private void spreadFire() {
        int n = ents.size();
        for (int i = 0; i < n; i++) {
            Ent a = ents.get(i);
            if (!a.burning) continue;
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                Ent b = ents.get(j);
                if (b.burning || !b.flammable) continue;
                float dx = a.cx() - b.cx(), dy = a.cy() - b.cy(), rr = a.radius() + b.radius() + 14f;
                if (dx * dx + dy * dy > rr * rr) continue;
                boolean near = false;
                for (int u = 0; u < a.bodies.size() && !near; u++) {
                    RB p = a.bodies.get(u);
                    for (int v = 0; v < b.bodies.size(); v++) {
                        RB q = b.bodies.get(v);
                        float ex = p.x - q.x, ey = p.y - q.y;
                        float r = (p.shapes.isEmpty() ? 10f : p.shapes.get(0).reach()) + (q.shapes.isEmpty() ? 10f : q.shapes.get(0).reach()) + 16f;
                        if (ex * ex + ey * ey < r * r) { near = true; break; }
                    }
                }
                if (near && rnd.nextFloat() < 0.28f) ignite(b);
            }
        }
    }

    // ------------------------------------------------------------------------------- projectiles --

    private void tracer(float x0, float y0, float x1, float y1) {
        int i = trNext;
        trNext = (trNext + 1) & 7;
        trX0[i] = x0; trY0[i] = y0; trX1[i] = x1; trY1[i] = y1; trT[i] = 0.07f;
    }

    /** Fires a bullet. Returns the distance travelled. The shooter's own parts are ignored. */
    float noiseX, noiseT;          // CortexIA 3.5: where the last gunshot or blast was heard

    float shoot(Ent shooter, float x, float y, float dx, float dy, float dmg, float impulse, int pierce) {
        noiseX = x; noiseT = 6f;
        float l = (float) Math.sqrt(dx * dx + dy * dy);
        dx /= l; dy /= l;
        float tEnd = sim.rayRoom(x, y, dx, dy, 5200f);
        boolean hitRoom = true;
        ArrayList<Sim.Hit> hs = sim.ray(x, y, dx, dy, tEnd);
        int pierced = 0;
        float stopT = tEnd;
        for (int i = 0; i < hs.size(); i++) {
            Sim.Hit h = hs.get(i);
            Object u = h.shape.body.user;
            if (u == shooter && shooter != null) continue;
            float hx = x + dx * h.t, hy = y + dy * h.t;
            applyBullet(h.shape, u, hx, hy, dx, dy, dmg, impulse, shooter);
            if (++pierced >= pierce) { stopT = h.t; hitRoom = false; break; }
        }
        float ix = x + dx * stopT, iy = y + dy * stopT;
        fx.add(Fx.GLOW, x, y, 0, 0, 0.05f, 14f, 0xFFfff0b0);
        tracer(x, y, ix, iy);
        if (hitRoom) fx.sparks(ix, iy, 6, 0xFFffe08a);
        return stopT;
    }

    private void applyBullet(Shape s, Object u, float hx, float hy, float dx, float dy, float dmg, float impulse, Ent shooter) {
        RB b = s.body;
        float J = impulse * 350f;
        if (u instanceof Prop) {
            Prop q = (Prop) u;
            if (q.type == Items.BALLOON) { pop(q); return; }
            if (q.type == Items.MELON) { smash(q); return; }
            if (q.type == Items.POOP) { squish(q); return; }
            if (q.animal()) { b.applyImpulse(dx * J, dy * J, hx, hy); hurtAnimal(q, dmg * 1.4f, hx, hy, dx, dy); if (sfx != null) sfx.splat(); return; }
            if (q.explosive && q.fuse < 0f && q.type != Items.GRENADE && q.type != Items.DYNAMITE) q.fuse = 0.05f;
            if (q.machine()) damageMachine(q, dmg * 1.1f);
            b.applyImpulse(dx * J, dy * J, hx, hy);
            fx.sparks(hx, hy, 5, q.type == Items.CRATE || q.type == Items.PLANK ? 0xFFe8c48a : 0xFFffe08a);
            if (q.type == Items.CRATE || q.type == Items.PLANK) fx.debris(hx, hy, 2, q.color, 180f);
            if (breakable(q)) { fx.debris(hx, hy, 2, q.color, 160f); punch(q, hx, hy, dx, dy); crack(q, hx, hy, dmg * 1.3f / Math.max(20f, toughness(q))); wear(q, dmg * 1.3f, false); }
            else if (q.type == Items.BARREL || q.type == Items.XBARREL || q.type == Items.STEEL || q.type == Items.FRIDGE) crack(q, hx, hy, 0.35f);
        } else if (u instanceof Person) {
            Person p = (Person) u;
            if (shooter instanceof Person && shooter != p) { p.foe = (Person) shooter; p.foeT = 20f; }   // CortexIA 3.5: it remembers who shot it
            int part = Person.partOf(p, s);
            b.applyImpulse(dx * J, dy * J, hx, hy);
            bloodStyle(p);
            fx.blood(hx, hy, dx, dy, 7);
            if (part < 0) return;
            if (p.frozenT > 0f) { boolean core = part == Person.HEAD || part == Person.CHEST; gib(p, part, dx, dy); if (core) Machines.shatter(this, p); return; }
            wound(p, part, Person.W_HOLE, hx, hy, dx, dy, 2.2f + dmg * 0.03f);
            if (p.organic()) p.bleed[part] = Math.max(p.bleed[part], 6f);
            // heavy rounds burst heads
            if (part == Person.HEAD && dmg >= 40f && rnd.nextFloat() < 0.6f) { boolean alive = !p.dead; gib(p, part, dx, dy); if (alive) { stats.headshots++; if (shooter != null && !(shooter instanceof Person && ((Person) shooter).kind == Person.THUG)) stats.aiKills++; } return; }
            boolean wasAlive = !p.dead;
            if (part == Person.HEAD && wasAlive) {
                stats.headshots++;
                hurt(p, part, 140f, hx, hy, dx, dy);
                kill(p);
                fx.blood(hx, hy, dx, dy, 12);
            } else {
                hurt(p, part, dmg * 1.2f, hx, hy, dx, dy);
            }
            if (sfx != null) sfx.splat();
            if (wasAlive && p.dead && shooter != null && !(shooter instanceof Person && ((Person) shooter).kind == Person.THUG)) stats.aiKills++;
        }
    }

    void shotgun(float x, float y, float dx, float dy) {
        float base = (float) Math.atan2(dy, dx);
        for (int i = 0; i < 9; i++) {
            float a = base + (rnd.nextFloat() - 0.5f) * 0.28f;
            shoot(null, x, y, (float) Math.cos(a), (float) Math.sin(a), 9f, 420f, 1);
        }
    }

    /** A bomb of an air raid: falls faster, with a thick trail, and lands with a crater, fire and a column of smoke. */
    void launchBomb(float x, float y, float dx, float dy, float size) {
        if (rockets.size() > 30) return;
        Rocket r = new Rocket();
        float l = (float) Math.sqrt(dx * dx + dy * dy);
        r.x = x; r.y = y; r.vx = dx / l * 1500f; r.vy = dy / l * 1500f; r.life = 5f; r.raid = true; r.size = size;
        rockets.add(r);
        if (sfx != null) sfx.launch();
    }

    /** A meteorite: a huge fireball that falls steeply and burns everything where it lands. */
    void launchMeteor(float x, float y, float dx, float dy, float size) {
        if (rockets.size() > 30) return;
        Rocket r = new Rocket();
        float l = (float) Math.sqrt(dx * dx + dy * dy);
        r.x = x; r.y = y; r.vx = dx / l * 1900f; r.vy = dy / l * 1900f; r.life = 5f; r.raid = true; r.meteor = true; r.size = size;
        rockets.add(r);
        if (sfx != null) sfx.launch();
    }

    void launchRocket(float x, float y, float dx, float dy, Ent owner) {
        if (rockets.size() > 8) return;
        Rocket r = new Rocket();
        float l = (float) Math.sqrt(dx * dx + dy * dy);
        r.x = x; r.y = y; r.vx = dx / l * 1250f; r.vy = dy / l * 1250f; r.life = 4f; r.owner = owner;
        rockets.add(r);
        if (sfx != null) sfx.launch();
    }

    private void updateRockets(float dt) {
        for (int i = rockets.size() - 1; i >= 0; i--) {
            Rocket r = rockets.get(i);
            r.life -= dt;
            float sp = (float) Math.sqrt(r.vx * r.vx + r.vy * r.vy);
            float dx = r.vx / sp, dy = r.vy / sp, step = sp * dt;
            boolean boom = r.life <= 0f;
            float hx = r.x + dx * step, hy = r.y + dy * step;
            ArrayList<Sim.Hit> hs = sim.ray(r.x, r.y, dx, dy, step);
            for (int k = 0; k < hs.size(); k++) {
                if (hs.get(k).shape.body.user == r.owner && r.owner != null) continue;
                hx = r.x + dx * hs.get(k).t; hy = r.y + dy * hs.get(k).t; boom = true; break;
            }
            float room = sim.rayRoom(r.x, r.y, dx, dy, step + 1f);
            if (room < step) { hx = r.x + dx * room; hy = r.y + dy * room; boom = true; }
            if (r.meteor) {
                for (int k = 0; k < 3; k++) fx.add(Fx.FLAME, r.x + fx.rr(10f), r.y + fx.rr(10f), fx.rr(60f) - r.vx * 0.05f, fx.rr(60f) - r.vy * 0.05f, 0.5f, 16f + fx.rf() * 10f, 0xFFff6a1f);
                fx.add(Fx.GLOW, r.x, r.y, 0, 0, 0.12f, 46f, 0xFFfff0b0);
            }
            fx.add(Fx.SMOKE, r.x, r.y, fx.rr(30), fx.rr(30), r.raid ? 2.2f : 0.7f, r.raid ? 11f : 7f, r.raid ? 0xFFb4b4b4 : 0xFF9a9a9a);
            fx.add(Fx.FLAME, r.x, r.y, fx.rr(40), fx.rr(40), 0.2f, 7f, 0xFFffa040);
            r.x = hx; r.y = hy;
            if (boom) {
                rockets.remove(i);
                if (r.meteor) { explode(hx, hy, r.size, 3200f, 150f, true); Levolution.impact(this, hx, hy, r.size); Levolution.burn(this, hx, hy, r.size * 1.3f); }
                else if (r.raid) { explode(hx, hy, r.size, 1800f + r.size * 3f, 70f + r.size * 0.25f, true); Levolution.impact(this, hx, hy, r.size); }
                else explode(hx, hy, 340f, 2300f, 95f, true);
            }
        }
    }

    // ------------------------------------------------------------------------------ other fx ----

    void lightning(float x, float y) {
        float top = sim.ceilY;
        fx.lightning(x + fx.rr(60), top, x, y);
        if (sfx != null) sfx.zap();
        rumble += 0.6f;
        sim.blast(x, y, 120f, 700f);
        Shape s = sim.pick(x, y, 36f, false);
        if (s != null && s.body.user instanceof Person) {
            Person p = (Person) s.body.user;
            for (int i = 0; i < Person.NPARTS; i++) hurt(p, i, 22f, p.rb[i].x, p.rb[i].y, 0f, -1f);
            ignite(p);
            if (!p.dead && p.blood < 30f) kill(p);
        } else if (s != null && s.body.user instanceof Ent) ignite((Ent) s.body.user);
    }

    void push(float x, float y) {
        fx.ring(x, y, 280f);
        sim.blast(x, y, 280f, 1400f);
        if (sfx != null) sfx.pop();
    }

    // ------------------------------------------------------------------------------- syringes ----

    String inject(Person p, int kind) {
        if (kind == Items.SYR_FREEZE) { Machines.freeze(this, p, 25f); fx.add(Fx.GLOW, p.rb[Person.CHEST].x, p.rb[Person.CHEST].y, 0, 0, 0.3f, 26f, 0xFFbfe8ff); if (sfx != null) sfx.pop(); return "¡Congelado! Un golpe fuerte y se rompe"; }
        if (p.kind == Person.ROBOT || p.kind == Person.SKELETON) return "No hace efecto: no tiene sangre";
        RB at = p.rb[Person.CHEST];
        int col;
        String msg;
        switch (kind) {
            case Items.SYR_HEAL: heal(p); col = 0xFF6dff8a; msg = "Curado"; break;
            case Items.SYR_ADRENALINE:
                if (p.dead) return "Está muerto: usa Resurrección";
                p.adrenaline = 25f; p.ko = 0f; p.blood = Math.min(p.maxBlood, p.blood + 20f);
                col = 0xFFffd23f; msg = "¡Adrenalina!";
                break;
            case Items.SYR_LIFE:
                if (!p.dead) return "Todavía está vivo";
                if (!p.intact()) return "Está hecho pedazos: no hay resurrección";
                heal(p); p.dead = false; p.ko = 2.5f; p.tone = 0f; p.blood = p.maxBlood * 0.6f;
                stats.revives++;
                col = 0xFF7fd1ff; msg = "¡Ha vuelto a la vida!";
                break;
            case Items.SYR_ZOMBIE:
                if (p.kind == Person.ZOMBIE) return "Ya es un zombi";
                if (!p.intact()) return "Está hecho pedazos: no hay zombi";
                p.infected = 2.5f; p.bitten = true;
                col = 0xFF5aa02a; msg = "Infectado... en unos segundos";
                break;
            case Items.SYR_ACID: p.acid = 9f; col = 0xFFb6ff3a; msg = "Ácido en las venas"; break;
            case Items.SYR_FREEZE: Machines.freeze(this, p, 25f); col = 0xFFbfe8ff; msg = "¡Congelado! Un golpe fuerte y se rompe"; break;
            default:
                if (p.dead) return "Está muerto";
                p.ko = 25f; p.tone = 0f; p.adrenaline = 0f;
                col = 0xFF9a8cff; msg = "Zzz...";
        }
        for (int i = 0; i < 10; i++) fx.add(Fx.SPARK, at.x, at.y, fx.rr(180), -80f - fx.rf() * 160f, 0.5f, 2.2f, col);
        fx.add(Fx.GLOW, at.x, at.y, 0, 0, 0.3f, 26f, col);
        if (sfx != null) sfx.pop();
        return msg;
    }

    void heal(Person p) {
        p.blood = p.maxBlood;
        p.burning = false; p.burnT = 0f; p.acid = 0f; p.ko = 0f; p.infected = -1f; p.bitten = false;
        for (int i = 0; i < Person.NPARTS; i++) {
            p.bleed[i] = 0f;
            p.soak[i] *= 0.3f;
            if (p.broken[i]) p.broken[i] = false;
            p.hp[i] = Person.maxHp(p, i);
        }
        p.nw = 0; p.wNext = 0;          // wounds close
        stats.heals++;
    }

    private void updateAcid(Person p, float dt) {
        p.acid -= dt;
        p.blood -= 9f * dt;
        p.charT = Math.min(0.55f, p.charT + dt * 0.05f);
        if (rnd.nextFloat() < dt * 10f) { RB b = p.rb[rnd.nextInt(Person.NPARTS)]; fx.smoke(b.x, b.y, 7f, 0xFF8fd14a); }
        if (rnd.nextFloat() < dt * 0.6f) {
            int[] js = {Person.EL_F, Person.EL_B, Person.KNEE_F, Person.KNEE_B, Person.SH_F, Person.SH_B};
            int j = js[rnd.nextInt(js.length)];
            if (!p.severed[j]) sever(p, j, p.rb[Person.PART_JOINT_CHILD[j]].x, p.rb[Person.PART_JOINT_CHILD[j]].y);
        }
        if (p.blood <= 0f && !p.dead) kill(p);
        if (p.acid <= 0f && p.dead) skeletonize(p);
    }

    void skeletonize(Person p) {
        p.kind = Person.SKELETON;
        p.item = Items.SKELETON;
        p.skin = p.shirt = p.hair = 0xFFe9e5d3; p.pants = 0xFFe3dfcc;
        p.charT = 0f; p.burning = false;
        recolor(p);
        for (int i = 0; i < Person.NPARTS; i++) p.bleed[i] = 0f;
        for (int i = Person.UARM_F; i < Person.NPARTS; i++) {
            if (i == Person.FOOT_F || i == Person.FOOT_B) continue;
            for (Shape s : p.rb[i].shapes) s.r *= 0.6f;
        }
        fx.smoke(p.cx(), p.cy(), 16f, 0xFF8fd14a);
    }

    // ------------------------------------------------------------------------------ grabbing -----

    RB[] grabbed = new RB[8];
    int grabCount;

    // ---------------------------------------------------------------------------- construction ----

    int detonateC4() {
        int n = 0;
        for (int i = 0; i < ents.size(); i++) {
            Ent e = ents.get(i);
            if (e instanceof Prop && ((Prop) e).type == Items.C4 && ((Prop) e).fuse < 0f) { ((Prop) e).fuse = 0.05f + n * 0.08f; n++; }
        }
        return n;
    }

    /** A rope: a chain of capsules between two anchor points, pinned to the bodies at both ends. */
    Ent rope(RB a, float ax, float ay, RB b, float bx, float by) {
        float dx = bx - ax, dy = by - ay, len = (float) Math.sqrt(dx * dx + dy * dy);
        int n = Math.max(2, Math.min(70, (int) (len / 16f)));
        if (sim.bodies.size() + n > MAX_BODIES) return null;
        Prop r = ropeShell(n, ax, ay, bx, by);
        RB prev = a;
        float px = ax, py = ay;
        for (int i = 0; i < n; i++) {
            RB seg = r.bodies.get(i);
            Joint j = Joint.pin(prev, seg, px, py);
            j.breakForce = 9e7f;
            r.joint(j);
            sim.add(j);
            px = ax + dx * (i + 1) / n; py = ay + dy * (i + 1) / n;
            prev = seg;
        }
        Joint j = Joint.pin(prev, b, bx, by);
        j.breakForce = 9e7f;
        r.joint(j);
        sim.add(j);
        stats.links++;
        return r;
    }

    /** The bodies of a rope without any joint (also used when loading a scene). */
    Prop ropeShell(int n, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay, len = (float) Math.sqrt(dx * dx + dy * dy);
        float ang = (float) Math.atan2(dy, dx), seg = len / n;
        Prop r = Prop.of(Items.ROPE_ITEM);
        r.param = n;
        int g = ++Person.groupSeq;
        for (int i = 0; i < n; i++) {
            float t = (i + 0.5f) / n;
            RB s = new RB(ax + dx * t, ay + dy * t, ang);
            s.add(Shape.capsule(Math.max(2f, seg / 2f - 1.5f), 3.2f).mat(0.6f, 0.5f, 0.02f).grp(g));
            s.linDamp = 0.1f; s.angDamp = 0.3f;
            r.body(s);
            sim.add(s);
        }
        ents.add(r);
        return r;
    }

    /** Welds or pins two bodies together (the pivot is the first anchor, or a wheel's own centre). */
    Joint link(RB a, float ax, float ay, RB b, float bx, float by, boolean weld) {
        float px = ax, py = ay;
        if (isRound(b) && !isRound(a)) { px = bx; py = by; }
        Joint j = weld ? Joint.weld(a, b, px, py) : Joint.pin(a, b, px, py);
        j.collide = false;
        if (weld) j.breakForce = 2.5e8f;
        sim.add(j);
        stats.links++;
        if (!weld) {
            Prop wa = a.user instanceof Prop ? (Prop) a.user : null, wb = b.user instanceof Prop ? (Prop) b.user : null;
            Prop wheel = wb != null && wb.motorized ? wb : (wa != null && wa.motorized ? wa : null);
            if (wheel != null) { if (wheel.motor == 0) wheel.motor = 1; setMotor(wheel); }
        }
        return j;
    }

    private static boolean isRound(RB b) {
        return b.shapes.size() == 1 && b.shapes.get(0).type == Shape.CIRCLE;
    }

    /** Applies a wheel's motor state to every pin it has. */
    void setMotor(Prop wheel) {
        RB w = wheel.main();
        for (int i = 0; i < w.joints.size(); i++) {
            Joint j = w.joints.get(i);
            if (j.kind != Joint.REVOLUTE || j.user != null) continue;
            j.motor = wheel.motor != 0;
            j.motorSpeed = wheel.motor * 9.5f * (j.b == w ? 1f : -1f);
            j.motorMax = 6e7f;
        }
    }

    /** Places a ready-made construction. Returns its pieces (for undo). */
    java.util.ArrayList<Ent> buildAt(int item, float x, float y) {
        float fl = sim.floorY;
        x = Math.max(sim.wallL + 150, Math.min(sim.wallR - 150, x));
        java.util.ArrayList<Ent> list = Build.build(this, item, x, fl);
        if (!list.isEmpty()) fx.add(Fx.GLOW, x, fl - 60, 0, 0, 0.25f, 120f, 0xFFffffff);
        return list;
    }

    /** Loading: a person of the given item, without the spawn effects or position clamping. */
    Person newPersonRaw(int item, float scale, int dir, int kind) {
        if (!canAdd()) return null;
        Person.headScale = 1f;
        Person p = Person.create(sim, 400f, -100f, scale, dir, kind, rnd);
        p.item = item;
        ents.add(p);
        return p;
    }

    /** Loading: a prop of the given item at the origin of the room. */
    Ent spawnRaw(int item) {
        Ent e;
        if (item == Items.TURRET) e = add(Prop.turret(sim, 400f, -100f, 1));
        else if (item == Items.DRONE) e = add(Prop.drone(sim, 400f, -200f));
        else {
            Prop q = Prop.make(sim, item, 400f, -100f, rnd);
            if (q == null) return null;
            q.register(sim);
            e = add(q);
        }
        return e;
    }

    /** Loading: cut a joint without effects. */
    void silentSever(Person p, int j) {
        if (p.severed[j]) return;
        if (!p.jt[j].removed) sim.remove(p.jt[j]);
        p.severed[j] = true;
        int g = ++Person.groupSeq;
        for (int part : DETACH[j]) for (Shape s : p.rb[part].shapes) s.group = g;
    }
}
