package com.frameboost.ragdoll;

import java.util.ArrayList;

/** Buildings and skyscrapers, and The Finals-style destruction: carved holes, dust and collapses. */
public class Test23 {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static void run(World w, float secs) { int n = (int) (secs * 60); for (int i = 0; i < n; i++) w.update(1f / 60f); }
    static int tagged(World w) { int n = 0; for (Ent e : w.ents) if (e instanceof Prop && ((Prop) e).isStruct && !((Prop) e).removed && (((Prop) e).anchor || ((Prop) e).main().frozen)) n++; return n; }
    static int structs(World w) { int n = 0; for (Ent e : w.ents) if (e instanceof Prop && ((Prop) e).isStruct && !((Prop) e).frag) n++; return n; }
    static float topY(ArrayList<Ent> list) { float t = 1e9f; for (Ent e : list) { Prop p = (Prop) e; if (!p.removed) t = Math.min(t, p.main().y - p.hh); } return t; }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        Game.edition = "Unity 6 · 3.1";

        // 1. both stand on their own
        for (int it : new int[]{Items.BUILDING, Items.SKYSCRAPER}) {
            World w0 = new World(null);
            ArrayList<Ent> p = w0.buildAt(it, 1500, 0);
            int before = tagged(w0);
            float t0 = topY(p);
            run(w0, 10f);
            float t1 = topY(p);
            System.out.printf("   %s: %d pieces, standing %d -> %d, top %.0f -> %.0f, bodies %d%n", Items.find(it).name, p.size(), before, tagged(w0), t0, t1, w0.sim.bodies.size());
            check(Items.find(it).name + " stands under its own weight", tagged(w0) == before && w0.stats.destroyed == 0 && Math.abs(t1 - t0) < 12f);
        }
        World w = new World(null);
        w.buildAt(Items.BUILDING, 1500, 0);
        run(w, 2f);
        WorldTest.shot(w, out + "/u_building.png", 1500, -330, 0.75f);
        w = new World(null);
        w.buildAt(Items.SKYSCRAPER, 1500, 0);
        run(w, 2f);
        WorldTest.shot(w, out + "/u_skyscraper.png", 1500, -620, 0.42f);

        // 2. a blast on the second floor carves a hole in the wall, the rest stays up
        w = new World(null);
        ArrayList<Ent> b = w.buildAt(Items.BUILDING, 1500, 0);
        Person inside = (Person) w.spawn(Items.HUMAN, 1430, -150, 1, 1f);
        run(w, 2f);
        int s0 = structs(w), j0 = tagged(w);
        w.explode(1324, -180, 130, 3000, 60, false);
        run(w, 3f);
        System.out.printf("   blast: pieces %d -> %d, standing %d -> %d%n", s0, structs(w), j0, tagged(w));
        check("the blast carves the wall into pieces", w.stats.broken > 0 && w.stats.destroyed > 2);
        check("the building does not vanish: the other side is still welded", tagged(w) > j0 / 2);
        WorldTest.shot(w, out + "/u_building_hole.png", 1500, -300, 0.8f);

        // 3. blowing up the base of the skyscraper brings it down floor over floor
        w = new World(null);
        ArrayList<Ent> sk = w.buildAt(Items.SKYSCRAPER, 1500, 0);
        run(w, 2f);
        float top0 = topY(sk);
        for (float bx = 1380; bx <= 1620; bx += 60) w.explode(bx, -50, 150, 3500, 90, false);
        run(w, 1f);
        for (float bx = 1380; bx <= 1620; bx += 60) w.explode(bx, -120, 140, 3000, 80, false);
        run(w, 1.6f);
        WorldTest.shot(w, out + "/u_skyscraper_falling.png", 1500, -520, 0.55f);
        run(w, 12f);
        float top1 = topY(sk);
        System.out.printf("   skyscraper top: %.0f -> %.0f, collapses %d, destroyed %d%n", top0, top1, w.stats.collapses, w.stats.destroyed);
        check("the top of the skyscraper comes down", top1 > top0 + 350f);
        check("a chain of collapses: many pieces let go", w.stats.destroyed >= 100);
        WorldTest.shot(w, out + "/u_skyscraper_down.png", 1500, -260, 0.9f);

        // 4. a single rocket-sized blast high up only takes a bite out of it
        w = new World(null);
        w.buildAt(Items.SKYSCRAPER, 1500, 0);
        run(w, 2f);
        int jj = tagged(w);
        w.explode(1500, -800, 120, 2500, 60, false);
        run(w, 4f);
        check("a blast far up leaves the lower floors standing", tagged(w) > jj * 0.6f);
        WorldTest.shot(w, out + "/u_skyscraper_bite.png", 1500, -760, 0.7f);

        // 5. a saved building loads back standing, and still falls when its supports are removed
        Game sg = Harness.newGame();
        sg.world.buildAt(Items.BUILDING, 1500, 0);
        java.io.File sf = new java.io.File(out, "u_building_save.txt");
        SceneIO.save(sg, sf);
        Game lg = Harness.newGame();
        boolean okLoad = SceneIO.load(lg, sf);
        Harness.run(lg, 1.5f);
        int stand = tagged(lg.world);
        check("a saved building loads back standing", okLoad && stand == tagged(sg.world) && stand > 40);
        for (Ent e : new ArrayList<Ent>(lg.world.ents)) {
            Prop q = (Prop) e;
            if (q.isStruct && !q.anchor && q.cy() > -130f && q.hw < 20f) lg.world.remove(q);   // the whole ground floor walls
        }
        Harness.run(lg, 4f);
        check("and it falls when the ground floor is removed", tagged(lg.world) < stand / 2);

        // 6. palette
        check("the new constructions are in the build palette", Items.isBuild(Items.BUILDING) && Items.isBuild(Items.SKYSCRAPER));
        Game g = Harness.newGame();
        g.ui.stripOpen = true; g.ui.cat = Items.CAT_BUILD;
        Harness.run(g, 0.5f);
        Harness.shot(g, out + "/u_buildpal.png");
        check("the palette draws", true);
        System.out.println(fails == 0 ? "T23 ALL PASS" : "T23 FAILURES " + fails);
    }
}
