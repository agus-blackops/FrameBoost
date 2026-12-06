package com.frameboost.ragdoll;

/** December update part 2: El Consciente, powers, weapons, smarter AI, TrastazoPhys 2, the SAW traps gone. */
public class Test29 {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static void run(World w, float secs) { int n = (int) (secs * 60); for (int i = 0; i < n; i++) w.update(1f / 60f); }
    static int severed(Person p) { int n = 0; for (int j = 0; j < Person.NJOINTS; j++) if (p.severed[j]) n++; return n; }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        Game.edition = "Unity 6 · 3.1";

        // 0. the SAW traps are gone
        check("the SAW traps are gone", Items.keyId("billy") < 0 && Items.keyId("beartrap") < 0 && Items.CATS[Items.CAT_TRAPS].length == 4
                && Items.CAT_NAMES[Items.CAT_TRAPS].equals("Trampas"));

        // 1. El Consciente executes a zombie: lifts it and tears it apart
        World w = new World(null);
        Conscious.forceMode = Conscious.EXECUTE;
        Person c = (Person) w.spawn(Items.CONSCIOUS, 1300, -120, 1, 1f);
        Person z = (Person) w.spawn(Items.ZOMBIE, 1700, -120, -1, 1f);
        Person med = (Person) w.spawn(Items.MEDIC, 900, -120, 1, 1f);
        check("it greets the player", c.say.length() > 0 && c.sayT > 0f);
        float highest = 0f;
        boolean shot = false;
        for (int i = 0; i < 60 * 14; i++) {
            w.update(1f / 60f);
            highest = Math.max(highest, w.floorY() - z.rb[Person.CHEST].y);
            if (!shot && c.cMode == Conscious.EXECUTE && c.cStage >= 3) { WorldTest.shot(w, out + "/u_conscious_exec.png", (c.cx() + z.cx()) / 2f, -200f, 1.5f); shot = true; }
        }
        System.out.printf("   execution: lifted to %.0f, severed %d, dead %b, kills %d%n", highest, severed(z), z.dead, w.stats.consciousKills);
        check("it lifts the victim with its mind", highest > 150f);
        check("and tears it apart limb by limb", severed(z) >= 3 && z.dead && w.stats.consciousKills >= 1);
        check("medics are left alone", !med.dead && med.puppeteer == null);
        WorldTest.shot(w, out + "/u_conscious_after.png", 1500f, -100f, 1.4f);

        // 2. ...or manipulates: a man made to beat himself to death
        w = new World(null);
        Conscious.forceMode = Conscious.MANIPULATE; Conscious.forcePuppet = Conscious.P_SELF;
        c = (Person) w.spawn(Items.CONSCIOUS, 1300, -120, 1, 1f);
        Person h = (Person) w.spawn(Items.HUMAN, 1650, -120, -1, 1f);
        boolean controlled = false;
        for (int i = 0; i < 60 * 16; i++) {
            w.update(1f / 60f);
            if (h.puppetT > 0f) controlled = true;
        }
        System.out.printf("   puppet: controlled %b, dead %b, puppets %d%n", controlled, h.dead, w.stats.puppets);
        check("it takes control of a neutral NPC", controlled && w.stats.puppets >= 1);
        check("and makes it kill itself", h.dead);

        // 3. a puppet made to attack someone else
        w = new World(null);
        Conscious.forcePuppet = Conscious.P_ATTACK;
        c = (Person) w.spawn(Items.CONSCIOUS, 1300, -120, 1, 1f);
        Person thug = (Person) w.spawn(Items.THUG, 1600, -120, -1, 1f);
        Person other = (Person) w.spawn(Items.HUMAN, 2100, -120, -1, 1f);
        float hp0 = 0f; for (float x : other.hp) hp0 += x;
        for (int i = 0; i < 60 * 14; i++) {
            w.update(1f / 60f);
            if (i == 60 * 6) WorldTest.shot(w, out + "/u_conscious_puppet.png", 1700f, -150f, 1.1f);
        }
        float hp1 = 0f; for (float x : other.hp) hp1 += x;
        check("a manipulated thug beats someone else", hp1 < hp0 - 10f || other.dead);

        Conscious.forceMode = -1; Conscious.forcePuppet = -1;
        // 4. it shrugs off bullets and heals
        w = new World(null);
        c = (Person) w.spawn(Items.CONSCIOUS, 1300, -120, 1, 1f);
        run(w, 1f);
        float before = c.hp[Person.CHEST];
        w.hurt(c, Person.CHEST, 60f, c.rb[Person.CHEST].x, c.rb[Person.CHEST].y, 1f, 0f);
        check("bullets barely hurt it", before - c.hp[Person.CHEST] < 15f);
        c.held = true;
        for (int i = 0; i < 150; i++) Conscious.tick(w, c, 1f / 60f);
        check("it notices being held", c.heldT > 2f);

        // 5. powers
        w = new World(null);
        Prop crate = (Prop) w.spawn(Items.CRATE, 1450, -40, 1, 1f);
        Person v = (Person) w.spawn(Items.HUMAN, 1650, -120, 1, 1f);
        run(w, 1f);
        Powers.start(w, Powers.HOLE, 1550f, -300f);
        run(w, 3f);
        WorldTest.shot(w, out + "/u_blackhole.png", 1550f, -260f, 1.0f);
        run(w, 5f);
        System.out.printf("   black hole: swallowed %d, crate removed %b, person removed %b%n", w.stats.swallowed, crate.removed, v.removed);
        check("the black hole swallows things and people", w.stats.swallowed >= 1 || v.removed || severed(v) >= 2 || crate.removed);
        check("and ends", w.powers.isEmpty());
        w = new World(null);
        Prop box = (Prop) w.spawn(Items.CRATE, 1500, -40, 1, 1f);
        run(w, 1f);
        Powers.start(w, Powers.LIFT, 1500f, -60f);
        float up = 0f;
        for (int i = 0; i < 60 * 4; i++) { w.update(1f / 60f); up = Math.max(up, -box.cy()); }
        check("levitation lifts things", up > 120f);
        w = new World(null);
        Person ice = (Person) w.spawn(Items.HUMAN, 1500, -120, 1, 1f);
        run(w, 1f);
        Powers.iceWave(w, 1500f, -100f);
        check("the ice wave freezes people", ice.frozenT > 0f);

        // 6. weapons
        w = new World(null);
        Person r1 = (Person) w.spawn(Items.HUMAN, 1400, -120, 1, 1f);
        Person r2 = (Person) w.spawn(Items.HUMAN, 1600, -120, 1, 1f);
        run(w, 1f);
        Powers.rail(w, 1000f, r1.rb[Person.UARM_F].y, 1f, 0f);
        check("the railgun goes through both and takes limbs", severed(r1) + severed(r2) >= 1 && w.stats.rails == 1);
        w = new World(null);
        Prop wood = (Prop) w.spawn(Items.CRATE, 1500, -40, 1, 1f);
        run(w, 0.5f);
        for (int i = 0; i < 20; i++) { Powers.flamer(w, 1250f, -60f, 1f, 0f); w.update(1f / 60f); }
        check("the flamethrower sets things alight", wood.burning);
        w = new World(null);
        int b0 = w.stats.explosions;
        Powers.lob(w, 900f, -300f, 1500f, -20f);
        run(w, 2.5f);
        check("the grenade launcher lobs a grenade that goes off", w.stats.explosions > b0);

        // 7. smarter AI: soldiers throw grenades at groups
        w = new World(null);
        Person sol = (Person) w.spawn(Items.SOLDIER, 900, -120, 1, 1f);
        sol.grenadeCd = 0f;
        for (int i = 0; i < 4; i++) w.spawn(Items.ZOMBIE, 1750 + i * 45, -120, -1, 1f);
        run(w, 12f);
        System.out.printf("   soldier: grenades %d, explosions %d%n", w.stats.grenades, w.stats.explosions);
        check("a soldier throws a grenade into a group", w.stats.grenades >= 1);
        w = new World(null);
        w.spawn(Items.BATTLE, 1500, -120, 1, 1f);
        int sold = 0, zomb = 0;
        for (Ent e : w.ents) if (e instanceof Person) { if (((Person) e).kind == Person.SOLDIER) sold++; else zomb++; }
        check("Batalla spawns a squad against a horde", sold == 3 && zomb == 6);
        run(w, 4f);
        WorldTest.shot(w, out + "/u_battle.png", 1500f, -150f, 0.8f);

        // 8. TrastazoPhys 2: a fast small body does not tunnel through a thin plank
        w = new World(null);
        Prop plank = Prop.block(1500, -200, 90f, 4f, Build.STEEL, 1f, false); plank.register(w.sim); plank.main().makeStatic(); w.add(plank);
        Prop ball = Prop.block(1500, -700, 4f, 4f, Build.STEEL, 1f, false); ball.register(w.sim); w.add(ball);
        ball.main().vy = 4000f;
        int maxSub = 1;
        for (int i = 0; i < 60; i++) { w.update(1f / 60f); maxSub = Math.max(maxSub, w.sim.lastSub); }
        System.out.printf("   phys: ball at %.0f (plank at -200), substeps up to %d%n", ball.cy(), maxSub);
        check("fast bodies get sub-steps", maxSub > 1);
        check("and do not tunnel through thin things", ball.cy() < -200f);

        // 9. palettes
        Game g = Harness.newGame();
        g.ui.stripOpen = true; g.ui.cat = Items.CAT_FX;
        Harness.run(g, 0.4f);
        Harness.shot(g, out + "/u_powers.png");
        g.ui.cat = Items.CAT_WEAPONS;
        Harness.run(g, 0.2f);
        Harness.shot(g, out + "/u_weapons.png");
        check("powers and weapons palettes", Items.CAT_NAMES[Items.CAT_FX].equals("Poderes") && Items.isPower(Items.BLACKHOLE) && Items.isShot(Items.RAILGUN));
        System.out.println(fails == 0 ? "T29 ALL PASS" : "T29 FAILURES " + fails);
    }
}
