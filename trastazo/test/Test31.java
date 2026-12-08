package com.frameboost.ragdoll;

/** Fire sprites (campfire flame, fireball comet, fire burst: star, fire cloud, smoke cloud). */
public class Test31 {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static int bursts(World w) { int n = 0; for (int k = 0; k < Fx.MAXP; k++) if (w.fx.life[k] > 0f && w.fx.type[k] == Fx.BURST) n++; return n; }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        World w = new World(null);
        w.explode(1500, -60, 220, 1500, 40, false);
        check("an explosion makes a fire burst sprite", bursts(w) == 1);
        float life0 = 0f; for (int k = 0; k < Fx.MAXP; k++) if (w.fx.type[k] == Fx.BURST) life0 = w.fx.maxLife[k];
        int steps = 0;
        while (bursts(w) > 0 && steps < 60 * 4) { w.update(1f / 60f); steps++; }
        check("it lives through its three stages and goes away", steps > 30 && steps < 60 * 3 && Math.abs(steps / 60f - life0) < 0.3f);
        for (int s = 0; s < 3; s++) {
            World v = new World(null);
            v.explode(1500, -60, 220, 1500, 40, false);
            for (int i = 0; i < new int[]{3, 25, 60}[s]; i++) v.update(1f / 60f);
            WorldTest.shot(v, out + "/u_burst" + s + ".png", 1500, -120, 1.5f);
        }
        World m = new World(null);
        m.launchMeteor(1200, -700, 0.5f, 1f, 400f);
        for (int i = 0; i < 8; i++) m.update(1f / 60f);
        check("a fireball is in flight", m.rockets.size() == 1 && m.rockets.get(0).meteor);
        WorldTest.shot(m, out + "/u_fireball.png", 1250, -600, 1.2f);
        System.out.println(fails == 0 ? "T31 ALL PASS" : "T31 FAILURES " + fails);
    }
}
