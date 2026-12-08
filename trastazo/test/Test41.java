package com.frameboost.ragdoll;

/** Prism 4: light shafts with dust, shadows cast away from the light, floor reflections. */
public class Test41 {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        Renderer r = WorldTest.rend;
        check("graphics engine is Prism 4 or later", Engines.GRAPHICS.startsWith("Prism"));
        int[] themes = {0, Renderer.SANDBOX, 3, 5, 2};
        String[] names = {"ventana", "sandbox", "sotano", "desierto", "noche"};
        for (int t = 0; t < themes.length; t++) {
            r.theme = themes[t];
            World w = new World(null);
            Ent fire = null;
            for (int i = 0; i < 5; i++) {
                Ent e = w.spawn(i == 2 ? Items.CRATE : Items.HUMAN, 1100 + i * 170, -150, i % 2 == 0 ? 1 : -1, 1f);
                if (i == 2) fire = e;
            }
            for (int i = 0; i < 90; i++) w.update(1f / 60f);
            if (fire != null) fire.burning = true;
            for (int i = 0; i < 20; i++) w.update(1f / 60f);
            r.time = 3f;
            WorldTest.shot(w, out + "/p4_" + names[t] + ".png", 1450, -330, 0.95f);
            if (t < 4) check(names[t] + ": light shafts drawn", r.lastShafts > 0);
        }
        r.theme = 0;
        World w = new World(null);
        check("window light casts shadows to the left", r.shadowSlope(w, 1000f) < 0f);
        r.theme = Renderer.SANDBOX;
        float lx = r.lampX(w, 0);
        check("lamp shadows point away from the lamp", r.shadowSlope(w, lx + 200f) > 0f && r.shadowSlope(w, lx - 200f) < 0f);
        r.detail = false;
        r.lastShafts = 0;
        WorldTest.shot(w, out + "/p4_low.png", 1450, -330, 0.95f);
        check("low detail skips the shafts", r.lastShafts == 0);
        r.detail = true;
        System.out.println(fails == 0 ? "T41 ALL PASS" : "T41 FAILURES " + fails);
    }
}
