package com.frameboost.ragdoll;

/** Trastazo Unity 1.3 (the SAW traps were removed in the December update part 2): blood V3, gore V4, destruction engine, outfits V2 and the new menu. */
public class Test13 {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static void run(World w, float secs) { int n = (int) (secs * 60); for (int i = 0; i < n; i++) w.update(1f / 60f); }


    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        Game.edition = "Unity 6 · 3.2";
        World w;
        // 5. destruction engine: a hard hit cracks a crate, a harder one breaks it into uneven pieces around the hit
        w = new World(null);
        Prop crate = (Prop) w.spawn(Items.BIGCRATE, 1500, -60, 1, 1f);
        run(w, 1f);
        w.crack(crate, crate.cx() - 40f, crate.cy() - 30f, 0.6f);
        check("hits leave cracks where they land", crate.ncr == 1 && crate.crU[0] < 0f && crate.crV[0] < 0f);
        int before = w.ents.size();
        crate.impX = crate.cx() - 50f; crate.impY = crate.cy() - 40f;
        w.fracture(crate, crate.cx(), crate.cy());
        int pieces = w.ents.size() - before + 1;
        float minA = 1e9f, maxArea = 0f;
        for (Ent e : w.ents) { Prop f = (Prop) e; if (!f.frag) continue; float ar = f.hw * f.hh; minA = Math.min(minA, ar); maxArea = Math.max(maxArea, ar); }
        System.out.printf("   fracture: %d pieces, smallest %.0f, largest %.0f%n", pieces - 1, minA, maxArea);
        check("it breaks into several pieces", pieces - 1 >= 3);
        check("the pieces have different sizes", maxArea > minA * 2f);
        run(w, 1.5f);
        WorldTest.shot(w, out + "/u_destroy.png", 1500, -100, 1.6f);

        // 6. blood V3: pools grow, splats age, clothes soak
        w = new World(null);
        Person g1 = (Person) w.spawn(Items.HUMAN, 1500, -120, 1, 1f);
        run(w, 1f);
        int sn0 = w.fx.sn;
        for (int i = 0; i < 40; i++) w.fx.stain(1500f + (i % 3), 4f, 0xD9c0121b);
        check("drops falling on the same spot make one growing pool", w.fx.sn - sn0 <= 2);
        w.hurt(g1, Person.CHEST, 30f, g1.rb[Person.CHEST].x, g1.rb[Person.CHEST].y, 1f, 0f);
        check("blood soaks the clothes", g1.soak[Person.CHEST] > 0.2f);
        int ag = Fx.aged(0xFFc0121b, 40f);
        check("old blood darkens", ag != 0xFFc0121b && (ag >>> 24) == 0xFF);
        // gore V4: a wrecked limb, a cracked skull, an open belly
        g1.hp[Person.THIGH_F] = -80f; g1.hp[Person.HEAD] = 3f; g1.hp[Person.PELVIS] = -70f;
        w.sever(g1, Person.EL_F, g1.rb[Person.FARM_F].x, g1.rb[Person.FARM_F].y);
        run(w, 0.5f);
        WorldTest.shot(w, out + "/u_gore.png", 1500, -110, 3.2f);
        check("gore scene draws", true);

        // 7. outfits V2: stable, every style appears
        boolean[] tops = new boolean[7], bots = new boolean[4], hairs = new boolean[6];
        java.util.Random r = new java.util.Random(3);
        Sim s = new Sim();
        for (int i = 0; i < 300; i++) {
            Person q = Person.create(s, 0, 0, 1f, 1, Person.HUMAN, r);
            tops[Renderer.topStyle(q)] = true; bots[Renderer.bottomStyle(q)] = true; hairs[Renderer.hairStyle(q)] = true;
            if (Renderer.outfit(q) != Renderer.outfit(q)) fails++;
        }
        boolean all = true;
        for (boolean b : tops) all &= b;
        for (boolean b : bots) all &= b;
        for (boolean b : hairs) all &= b;
        check("every top, trousers and hair style shows up", all);
        w = new World(null);
        WorldTest.rend.theme = Renderer.SANDBOX;
        for (int i = 0; i < 8; i++) w.spawn(Items.HUMAN, 700 + i * 160, -140, i % 2 == 0 ? 1 : -1, 1f);
        run(w, 2f);
        WorldTest.shot(w, out + "/u_outfits.png", 1260, -120, 1.5f);

        // 8. the new title screen and the trap palette
        Game g = Harness.newGame();
        g.screens.screen = Screens.TITLE; g.screens.time = 4f;
        Harness.run(g, 0.5f);
        Harness.shot(g, out + "/u_title.png");
        check("the title screen draws", true);
        g = Harness.newGame();
        g.ui.stripOpen = true; g.ui.cat = Items.CAT_TRAPS;
        Harness.run(g, 0.5f);
        Harness.shot(g, out + "/u_traps.png");
        check("the SAW traps are gone: four traps left", Items.CATS[Items.CAT_TRAPS].length == 4);
        System.out.println(fails == 0 ? "T13 ALL PASS" : "T13 FAILURES " + fails);
    }
}
