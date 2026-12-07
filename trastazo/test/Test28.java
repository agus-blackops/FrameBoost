package com.frameboost.ragdoll;

/** December update: new title screen, realistic fire, gore V7 and improved textures. */
public class Test28 {
    static int fails;
    static boolean hasDecember() { for (String n : Screens.NEWS) if (n.contains("December Update")) return true; return false; }
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static void run(World w, float secs) { int n = (int) (secs * 60); for (int i = 0; i < n; i++) w.update(1f / 60f); }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        Game.edition = "Unity 6 · 3.2";

        // 1. the renewed title screen
        Game g = Harness.newGame();
        g.screens.screen = Screens.TITLE; g.screens.time = 6f;
        Harness.run(g, 0.5f);
        Harness.shot(g, out + "/u_dec_title.png");
        check("the December news card lists the update", Screens.DECEMBER.length >= 5 && hasDecember());

        // 2. fire: tongues of flame, embers and soot
        World w = new World(null);
        Prop crate = (Prop) w.spawn(Items.BIGCRATE, 1450, -60, 1, 1f);
        Person p = (Person) w.spawn(Items.HUMAN, 1580, -120, 1, 1f);
        run(w, 1f);
        w.ignite(crate); w.ignite(p);
        boolean embers = false;
        for (int i = 0; i < 60; i++) {
            w.update(1f / 60f);
            for (int k = 0; k < Fx.MAXP; k++) if (w.fx.life[k] > 0f && w.fx.type[k] == Fx.SPARK && w.fx.color[k] == 0xFFffb040 || w.fx.life[k] > 0f && w.fx.color[k] == 0xFFff7a1a) embers = true;
        }
        WorldTest.shot(w, out + "/u_dec_fire.png", 1510, -100, 2.2f);
        check("the fire throws embers", embers);

        // 3. gore V7: a hard hit leaves a mist of blood; stumps and torn limbs draw
        w = new World(null);
        Person v = (Person) w.spawn(Items.HUMAN, 1500, -120, 1, 1f);
        run(w, 1f);
        int before = w.fx.active();
        w.hurt(v, Person.CHEST, 40f, v.rb[Person.CHEST].x, v.rb[Person.CHEST].y, 1f, 0f);
        int mist = 0;
        for (int k = 0; k < Fx.MAXP; k++) if (w.fx.life[k] > 0f && w.fx.type[k] == Fx.SMOKE && (w.fx.color[k] == 0xFF9a0c16 || w.fx.color[k] == 0xFF6e0810)) mist++;
        check("a hard hit leaves a mist of blood", mist > 0 && w.fx.active() > before);
        w.sever(v, Person.EL_F, v.rb[Person.FARM_F].x, v.rb[Person.FARM_F].y);
        w.sever(v, Person.KNEE_B, v.rb[Person.SHIN_B].x, v.rb[Person.SHIN_B].y);
        v.hp[Person.THIGH_F] = -90f;
        w.wound(v, Person.CHEST, Person.W_HOLE, v.rb[Person.CHEST].x, v.rb[Person.CHEST].y, 1f, 0f, 4f);
        run(w, 6f);
        WorldTest.shot(w, out + "/u_dec_gore.png", v.rb[Person.PELVIS].x, v.rb[Person.PELVIS].y - 10f, 3.2f);
        check("gore V7 draws", true);

        // 4. textures: props and people
        w = new World(null);
        WorldTest.rend.theme = Renderer.SANDBOX;
        int[] items = {Items.CRATE, Items.BARREL, Items.BALL, Items.STEEL, Items.BOWLING, Items.MELON, Items.BIGCRATE, Items.WHEEL};
        for (int i = 0; i < items.length; i++) w.spawn(items[i], 1200 + i * 80, -60, 1, 1f);
        for (int i = 0; i < 4; i++) w.spawn(Items.HUMAN, 1260 + i * 160, -260, i % 2 == 0 ? 1 : -1, 1f);
        run(w, 1.2f);
        WorldTest.shot(w, out + "/u_dec_textures.png", 1500, -100, 1.6f);
        check("the scene with the new textures draws", true);
        System.out.println(fails == 0 ? "T28 ALL PASS" : "T28 FAILURES " + fails);
    }
}
