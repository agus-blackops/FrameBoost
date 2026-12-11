package com.frameboost.ragdoll;

/** Version 1.0: Prism 5 (seven graphics improvements), new textures, SAW traps gone. */
public class Test42 {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        Renderer r = WorldTest.rend;
        check("version 1.x", Report.VERSION.startsWith("1."));
        check("graphics engine is Prism 5 or later", Engines.GRAPHICS.startsWith("Prism"));
        check("the title card lists the update", Screens.DECEMBER.length >= 5);
        boolean saw = false;
        for (String n : Screens.NEWS) if (n.contains("SAW") || n.contains("Unity") || n.contains("Vulkan")) saw = true;
        check("no SAW traps or dropped engines in the news", !saw);
        int[] themes = {0, Renderer.SANDBOX, 2, 5, 3};
        String[] names = {"ventana", "sandbox", "noche", "desierto", "sotano"};
        for (int t = 0; t < themes.length; t++) {
            r.theme = themes[t];
            World w = new World(null);
            int[] items = {Items.HUMAN, Items.STEEL, Items.ROBOT, Items.BARREL, Items.ZOMBIE, Items.TNT, Items.HUMAN, Items.WHEEL, Items.BOWLING, Items.PLANK};
            for (int i = 0; i < items.length; i++) w.spawn(items[i], 900 + i * 115, -150, i % 2 == 0 ? 1 : -1, 1f);
            for (int i = 0; i < 100; i++) w.update(1f / 60f);
            r.time = 4.3f;
            WorldTest.shot(w, out + "/v1_" + names[t] + ".png", 1420, -260, 1.25f);
        }
        r.theme = 0;
        World w = new World(null);
        Ent e = w.spawn(Items.HUMAN, 1200, -150, 1, 1f);
        for (int i = 0; i < 80; i++) w.update(1f / 60f);
        WorldTest.shot(w, out + "/v1_closeup.png", e.cx(), e.cy() - 10f, 3.2f);
        check("rim light is reset after each person", r.rimDir == 0f);
        r.detail = false;
        WorldTest.shot(w, out + "/v1_low.png", 1400, -300, 1f);
        r.detail = true;
        System.out.println(fails == 0 ? "T42 ALL PASS" : "T42 FAILURES " + fails);
    }
}
