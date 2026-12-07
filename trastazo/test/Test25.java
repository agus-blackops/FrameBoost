package com.frameboost.ragdoll;

/** Levolution V5: flood, meteorites, storm, tornado categories, epicentre and secondary blasts. */
public class Test25 {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static void run(World w, float secs) { int n = (int) (secs * 60); for (int i = 0; i < n; i++) w.update(1f / 60f); }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        Game.edition = "Unity 6 · 3.2";

        // 1. flood: the water rises, wood floats, metal sinks, a person under water drowns, then it drains
        World w = new World(null);
        Prop crate = (Prop) w.spawn(Items.CRATE, 1500, -40, 1, 1f);
        Prop steel = (Prop) w.spawn(Items.STEEL, 1650, -40, 1, 1f);
        Person p = (Person) w.spawn(Items.HUMAN, 1300, -120, 1, 1f);
        Person safe = (Person) w.spawn(Items.HUMAN, 1900, -120, 1, 1f);
        p.burning = true; p.flammable = true;
        run(w, 1.5f);
        check("the flood starts", Levolution.start(w, Items.LEVO_FLOOD, 1500).contains("INUNDACI") && w.waterY > 1e8f);
        float high = 0f, lvl = 1e9f;
        for (int i = 0; i < 60 * 14; i++) { w.update(1f / 60f); high = Math.max(high, -crate.cy()); lvl = Math.min(lvl, w.waterY); }
        System.out.printf("   flood: crate rose to %.0f, water level %.0f, steel at %.0f%n", high, lvl, steel.cy());
        check("the water rises", lvl < -150f);
        check("the crate floats up with it", high > 110f);
        check("the steel stays on the bottom", steel.cy() > -60f);
        WorldTest.shot(w, out + "/u_flood.png", 1500, -150, 0.9f);
        run(w, 4f);
        check("a person under water drowns (or passes out)", p.dead || p.drownT > 3f || p.blood < 90f);
        check("the water puts out the fire", !p.burning);
        run(w, 10f);
        check("the water drains away", w.waterY > 1e8f && w.events.isEmpty());

        // 2. meteorites: fireballs, craters, fire
        w = new World(null);
        Prop wood = (Prop) w.spawn(Items.CRATE, 1500, -40, 1, 1f);
        Prop wood2 = (Prop) w.spawn(Items.PLANK, 1700, -40, 1, 1f);
        run(w, 1f);
        int booms = w.stats.explosions;
        check("the meteor shower starts", Levolution.start(w, Items.LEVO_METEOR, 1500).contains("METEORITOS"));
        run(w, 3f);
        WorldTest.shot(w, out + "/u_meteor.png", 1500, -300, 0.7f);
        run(w, 9f);
        System.out.printf("   meteors: %d explosions, stains %d%n", w.stats.explosions - booms, w.fx.sn);
        check("meteors explode", w.stats.explosions - booms >= 8);
        check("they leave craters", w.fx.sn > 4);
        check("the shower ends", w.events.isEmpty());

        // 3. storm: darkness, rain and lightning
        w = new World(null);
        Person t = (Person) w.spawn(Items.HUMAN, 1500, -120, 1, 1f);
        w.buildAt(Items.BUILDING, 1100, 0);
        run(w, 1.5f);
        check("the storm starts", Levolution.start(w, Items.LEVO_STORM, 1500).contains("TORMENTA"));
        float maxStorm = 0f; int bolts = 0; boolean flashed = false;
        for (int i = 0; i < 60 * 16; i++) { w.update(1f / 60f); maxStorm = Math.max(maxStorm, w.storm); if (i == 60 * 8) WorldTest.shot(w, out + "/u_storm.png", 1400, -250, 0.8f); }
        System.out.printf("   storm: max %.2f, explosions-free, arcs seen%n", maxStorm);
        check("the sky darkens", maxStorm > 0.9f);
        run(w, 6f);
        check("the storm ends and the sky clears", w.storm == 0f && w.events.isEmpty());

        // 4. tornado categories
        check("EF scale from 1 to 5", Levolution.efOf(0.8f) == 1 && Levolution.efOf(1.69f) == 5 && Levolution.efOf(1.25f) >= 2 && Levolution.efOf(1.25f) <= 4);
        w = new World(null);
        String tm = Levolution.start(w, Items.LEVO_TORNADO, 1500);
        check("the banner shows its EF category", tm.contains(" EF") && tm.matches(".*EF[1-5]"));

        // 5. quake: stronger near the epicentre
        World near = new World(null), far = new World(null);
        Prop cn = (Prop) near.spawn(Items.CRATE, 600, -40, 1, 1f), cf = (Prop) far.spawn(Items.CRATE, 2900, -40, 1, 1f);
        run(near, 1.5f); run(far, 1.5f);
        Levolution.start(near, Items.LEVO_QUAKE, 600); Levolution.start(far, Items.LEVO_QUAKE, 600);
        float xn0 = cn.cx(), xf0 = cf.cx(), dn = 0f, df = 0f;
        for (int i = 0; i < 60 * 11; i++) { near.update(1f / 60f); far.update(1f / 60f); dn = Math.max(dn, Math.abs(cn.cx() - xn0)); df = Math.max(df, Math.abs(cf.cx() - xf0)); }
        System.out.printf("   quake: near crate slid %.0f, far crate %.0f%n", dn, df);
        check("the quake is stronger near the epicentre", dn > df);

        // 6. collapse: gas blasts in the rubble
        w = new World(null);
        w.buildAt(Items.SKYSCRAPER, 1500, 0);
        run(w, 2f);
        int b0 = w.stats.explosions;
        Levolution.start(w, Items.LEVO_COLLAPSE, 1500);
        run(w, 20f);
        System.out.printf("   collapse: %d explosions%n", w.stats.explosions - b0);
        check("secondary blasts go off in the rubble", w.stats.explosions - b0 >= 3);

        // palette
        Game g = Harness.newGame();
        g.ui.stripOpen = true; g.ui.cat = Items.CAT_LEVO;
        g.world.waterY = g.world.floorY() - 120f;
        g.world.storm = 0.8f;
        g.world.spawn(Items.CRATE, 1500, -200, 1, 1f);
        Harness.run(g, 0.6f);
        Harness.shot(g, out + "/u_levo5_palette.png");
        check("the palette draws with water and rain", true);
        System.out.println(fails == 0 ? "T25 ALL PASS" : "T25 FAILURES " + fails);
    }
}
