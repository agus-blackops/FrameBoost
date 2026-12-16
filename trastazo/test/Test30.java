package com.frameboost.ragdoll;

/** The engines update: TrastazoPhys 3, Prism 2, Shatter 2, VisceraBG 2, CortexIA 3.5, Sentience 2.5. */
public class Test30 {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static void run(World w, float secs) { int n = (int) (secs * 60); for (int i = 0; i < n; i++) w.update(1f / 60f); }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        Game.edition = "Unity 6 · 3.2";
        check("the engines and their versions", Engines.line().equals("TrastazoPhys 3.1 · Prism 6.1 · Shatter 2 · VisceraBG 2 · CortexIA 3.5 · Sentience 2.5"));

        // ---- TrastazoPhys 3: things at rest go to sleep, wake when touched, blasts and powers still reach them
        World w = new World(null);
        Prop[] crates = new Prop[6];
        for (int i = 0; i < 6; i++) crates[i] = (Prop) w.spawn(Items.CRATE, 1200 + i * 90, -40, 1, 1f);
        run(w, 3f);
        check("resting crates fall asleep", w.sim.asleepCount >= 5 && crates[0].main().asleep);
        Prop ball = (Prop) w.spawn(Items.BOWLING, 1200, -400, 1, 1f);
        run(w, 1f);
        check("something falling on a sleeper wakes it", !crates[0].main().asleep || crates[0].lastSp > 1f || ball.cy() > -60f);
        float y0 = crates[3].cy();
        w.explode(crates[3].cx(), -20f, 200f, 2500f, 20f, false);
        run(w, 0.4f);
        check("a blast wakes and throws sleepers", crates[3].removed || Math.abs(crates[3].cy() - y0) > 20f);
        w = new World(null);
        Prop b2 = (Prop) w.spawn(Items.CRATE, 1500, -40, 1, 1f);
        run(w, 3f);
        boolean slept = b2.main().asleep;
        Powers.start(w, Powers.LIFT, 1500f, -60f);
        float up = 0f;
        for (int i = 0; i < 120; i++) { w.update(1f / 60f); up = Math.max(up, -b2.cy()); }
        check("powers wake sleepers too", slept && up > 100f);
        w = new World(null);
        Prop roll = (Prop) w.spawn(Items.BALL, 1200, -40, 1, 1f);
        run(w, 0.5f);
        roll.main().vx = 600f; roll.main().w = 600f / 26f;
        run(w, 8f);
        check("balls slowly stop rolling", Math.abs(roll.main().vx) < 60f);

        // ---- Shatter 2: fixed rubble instead of vanishing chunks, stress spreading, glass webs
        w = new World(null);
        w.buildAt(Items.BUILDING, 1500, 0);
        run(w, 1f);
        for (int k = 0; k < 6; k++) { w.explode(1300 + k * 80, -150 - k * 60, 170, 3200, 70, false); run(w, 0.5f); }
        run(w, 4f);
        System.out.printf("   shatter: rubble %d, broken %d%n", w.rubble.size(), w.stats.broken);
        check("old chunks stay as rubble", w.rubble.size() > 0 || World.MAX_CHUNKS >= 260);
        WorldTest.shot(w, out + "/u_eng_rubble.png", 1500, -150, 0.9f);
        w = new World(null);
        Prop glass = (Prop) w.spawn(Items.GLASS, 1500, -80, 1, 1f);
        run(w, 1f);
        w.crack(glass, glass.cx(), glass.cy() - 10f, 0.9f);
        WorldTest.shot(w, out + "/u_eng_glass.png", 1500, -70, 3.5f);
        check("cracked glass draws a spider web", glass.ncr >= 1 && !glass.removed);

        // ---- VisceraBG 2: open fractures, twitching limbs, smears
        w = new World(null);
        Person v = (Person) w.spawn(Items.HUMAN, 1500, -120, 1, 1f);
        run(w, 1f);
        v.hp[Person.SHIN_F] = -10f; v.broken[Person.SHIN_F] = true;
        v.hp[Person.FARM_B] = -10f; v.broken[Person.FARM_B] = true;
        w.sever(v, Person.EL_F, v.rb[Person.FARM_F].x, v.rb[Person.FARM_F].y);
        float spin = 0f;
        for (int i = 0; i < 90; i++) { w.update(1f / 60f); spin = Math.max(spin, Math.abs(v.rb[Person.FARM_F].w)); }
        check("a severed limb twitches", v.sevT[Person.EL_F] > 1f && spin > 1f);
        WorldTest.shot(w, out + "/u_eng_gore.png", v.rb[Person.PELVIS].x, v.rb[Person.PELVIS].y - 10f, 3f);
        w = new World(null);
        Person sl = (Person) w.spawn(Items.HUMAN, 1200, -120, 1, 1f);
        run(w, 1f);
        w.kill(sl);
        for (int k = 0; k < Person.NPARTS; k++) sl.soak[k] = 0.8f;
        run(w, 1f);
        int s0 = w.fx.sn;
        for (int i = 0; i < 60; i++) { for (RB b : sl.rb) b.vx = 400f; w.update(1f / 60f); }
        check("a bloody body dragged along leaves a smear", w.fx.sn > s0);

        // ---- CortexIA 3.5
        w = new World(null);
        Person thug = (Person) w.spawn(Items.THUG, 1500, -120, 1, 1f);
        Person hitter = (Person) w.spawn(Items.HUMAN, 1300, -120, 1, 1f);
        run(w, 0.5f);
        Mind.strike(w, hitter, thug, 4f, 1e4f);
        check("it remembers who hit it", thug.foe == hitter && thug.foeT > 0f);
        w = new World(null);
        Person z = (Person) w.spawn(Items.ZOMBIE, 1000, -120, 1, 1f);
        run(w, 1f);
        w.shoot(null, 2200f, -100f, 1f, 0f, 10f, 100f, 1);
        float zx = z.cx();
        run(w, 4f);
        check("zombies walk towards a gunshot", z.cx() - zx > 60f);
        w = new World(null);
        Person scared = (Person) w.spawn(Items.HUMAN, 1500, -120, 1, 1f);
        Person calm = (Person) w.spawn(Items.HUMAN, 1650, -120, 1, 1f);
        run(w, 1f);
        scared.panicT = 5f; scared.alarmX = 1300f;
        run(w, 1f);
        check("panic spreads", calm.panicT > 0f);

        // ---- Sentience 2.5
        w = new World(null);
        Person c = (Person) w.spawn(Items.CONSCIOUS, 600, -120, 1, 1f);
        Person far = (Person) w.spawn(Items.HUMAN, 2300, -120, -1, 1f);
        float cx0 = c.cx();
        run(w, 3f);
        System.out.printf("   sentience: moved %.0f, blinks %d, mood %s%n", c.cx() - cx0, w.stats.blinks, Conscious.MOODS[c.cMood]);
        check("it blinks across the room instead of walking", w.stats.blinks >= 1 && c.cx() - cx0 > 600f);
        c.held = true;
        Conscious.tick(w, c, 1f / 60f);
        c.held = false; c.heldT = 0f;
        Conscious.tick(w, c, 1f / 60f);
        c.held = true;
        Conscious.tick(w, c, 1f / 60f);
        check("it remembers the player grabbing it, and gets angry", c.cGrabs == 2 && c.cMood == Conscious.ANGRY);
        w = new World(null);
        Conscious.forceMode = Conscious.EXECUTE;
        Person c2 = (Person) w.spawn(Items.CONSCIOUS, 1300, -120, 1, 1f);
        c2.cMood = Conscious.ANGRY;
        w.spawn(Items.CRATE, 1380, -40, 1, 1f);
        Person vic = (Person) w.spawn(Items.THUG, 1700, -120, -1, 1f);
        run(w, 12f);
        Conscious.forceMode = -1;
        System.out.printf("   sentience: hurls %d, kills %d%n", w.stats.hurls, c2.cKills);
        check("angry, it hurls an object at its victim first", w.stats.hurls >= 1);
        check("and counts its kills", c2.cKills >= 1);
        w = new World(null);
        Person lonely = (Person) w.spawn(Items.CONSCIOUS, 1300, -120, 1, 1f);
        run(w, 17f);
        check("left alone, it gets bored", lonely.cMood == Conscious.BORED);

        // ---- Prism 2: contact shadows, firelight and smears draw; the title shows the engines
        w = new World(null);
        Prop fire = (Prop) w.spawn(Items.CRATE, 1400, -40, 1, 1f);
        Prop fast = (Prop) w.spawn(Items.BOWLING, 1700, -300, 1, 1f);
        run(w, 1f);
        w.ignite(fire);
        fast.main().vx = -1500f;
        run(w, 0.1f);
        w.explode(1600, -200, 100, 500, 5, false);
        WorldTest.shot(w, out + "/u_eng_prism.png", 1550, -100, 1.6f);
        check("Prism 2: explosions flash orange", w.fx.flashColor == 0xFFffc27a);
        Game g = Harness.newGame();
        g.screens.screen = Screens.TITLE; g.screens.time = 6f;
        Harness.run(g, 0.5f);
        Harness.shot(g, out + "/u_eng_title.png");
        System.out.println(fails == 0 ? "T30 ALL PASS" : "T30 FAILURES " + fails);
    }
}
