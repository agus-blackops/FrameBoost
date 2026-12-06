package com.frameboost.ragdoll;

/** More traps: landmine, guillotine, flamethrower and the laser tripwire. */
public class Test22 {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }
    static void run(World w, float secs) { int n = (int) (secs * 60); for (int i = 0; i < n; i++) w.update(1f / 60f); }
    static float hp(Person p) { float t = 0f; for (float h : p.hp) t += h; return t; }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        Game.edition = "Unity 6 · 3.1";

        // 1. landmine: clicks when stepped on, then blows the walker apart; Activate detonates
        World w = new World(null);
        Prop mine = (Prop) w.spawn(Items.LANDMINE, 1500, -40, 1, 1f);
        run(w, 1.5f);
        check("an armed mine stays quiet on its own", !mine.removed && mine.ammo == 0);
        Person v = (Person) w.spawn(Items.HUMAN, 1500, -200, 1, 1f);
        float hp0 = hp(v);
        int booms = w.stats.explosions;
        run(w, 0.6f);
        check("stepping on it triggers the click", mine.ammo == 1 || mine.removed);
        run(w, 1f);
        check("then it explodes", w.stats.explosions > booms && mine.removed);
        check("the blast hurts the victim", hp(v) < hp0 - 60f || v.dead);
        WorldTest.shot(w, out + "/u_mine.png", 1500, -100, 1.6f);
        w = new World(null);
        Prop m2 = (Prop) w.spawn(Items.LANDMINE, 1500, -40, 1, 1f);
        run(w, 1.5f);
        Traps.activate(w, m2);
        run(w, 0.3f);
        check("Activate detonates it", m2.removed && w.stats.explosions == 1);

        // 2. guillotine: drops on whoever stands in the frame, takes the head, then goes back up
        w = new World(null);
        Prop gui = (Prop) w.spawn(Items.GUILLOTINE, 1500, -40, 1, 1f);
        run(w, 1.2f);
        check("the blade waits up", gui.ammo == 0 && gui.work == 0f);
        Person g = (Person) w.spawn(Items.HUMAN, 1500, -90, 1, 1f);
        g.rb[Person.HEAD].x = 1500f;
        boolean fell = false;
        for (int i = 0; i < 60 * 3; i++) { w.update(1f / 60f); if (gui.ammo == 1 || gui.ammo == 3) fell = true; }
        check("it drops on someone under it", fell);
        check("the head comes off", g.severed[Person.NECK] || g.gibbed[Person.HEAD] || g.dead);
        check("the blade gets bloody", gui.wear > 0f);
        WorldTest.shot(w, out + "/u_guillotine.png", 1500, -120, 1.5f);
        run(w, 6f);
        check("then it is hoisted back up, ready again", gui.ammo == 0 && gui.work < 0.05f);
        w = new World(null);
        Prop g2 = (Prop) w.spawn(Items.GUILLOTINE, 1500, -40, 1, 1f);
        run(w, 1.2f);
        Traps.activate(w, g2);
        run(w, 0.5f);
        check("Activate lets it fall", g2.work > 0.95f);

        // 3. flamethrower: periodic bursts that set people on fire
        w = new World(null);
        Prop fj = (Prop) w.spawn(Items.FLAMEJET, 1500, -40, 1, 1f);
        Person f = (Person) w.spawn(Items.HUMAN, 1500, -60, 1, 1f);
        f.rb[Person.PELVIS].x = 1500f;
        float fh = hp(f);
        boolean lit = false;
        for (int i = 0; i < 60 * 8; i++) { w.update(1f / 60f); if (f.burning) lit = true; }
        check("the burst sets the victim alight", lit);
        check("the flames hurt", hp(f) < fh - 20f || f.dead);
        check("the nozzle is shown as a trap, not pinned", Items.isTrap(Items.FLAMEJET));
        w = new World(null);
        Prop fj2 = (Prop) w.spawn(Items.FLAMEJET, 1500, -40, 1, 1f);
        Prop box = (Prop) w.spawn(Items.CRATE, 1500, -120, 1, 1f);
        run(w, 0.1f);
        Traps.activate(w, fj2);
        check("Activate turns it off", !fj2.on);
        w = new World(null);
        w.spawn(Items.FLAMEJET, 1500, -40, 1, 1f);
        Person f3 = (Person) w.spawn(Items.HUMAN, 1500, -200, 1, 1f);
        for (int i = 0; i < 60 * 3; i++) { w.update(1f / 60f); if (i > 100) break; }
        run(w, 1.8f);
        WorldTest.shot(w, out + "/u_flamejet.png", 1500, -100, 1.6f);

        // 4. laser: a ray at shin height that cuts a walker's legs
        w = new World(null);
        Prop las = (Prop) w.spawn(Items.LASER, 1500, -40, 1, 1f);
        Person l = (Person) w.spawn(Items.HUMAN, 1380, -120, 1, 1f);
        float lh = hp(l);
        for (int i = 0; i < 60 * 8; i++) w.update(1f / 60f);
        boolean cut = false; for (int j = 0; j < Person.NJOINTS; j++) if (l.severed[j]) cut = true;
        check("walking into the beam hurts", hp(l) < lh - 30f || cut);
        check("the beam cuts a limb off", cut);
        WorldTest.shot(w, out + "/u_laser.png", 1500, -80, 1.4f);
        Traps.activate(w, las);
        check("Activate switches it off", !las.on);
        w = new World(null);
        Prop las2 = (Prop) w.spawn(Items.LASER, 1500, -40, 1, 1f);
        Person safe = (Person) w.spawn(Items.HUMAN, 1380, -120, 1, 1f);
        Traps.activate(w, las2);
        run(w, 1.5f);
        float sh = hp(safe);
        run(w, 6f);
        check("a switched-off laser is harmless", hp(safe) >= sh - 1f);

        // 5. palette, ids, persistence of the keys
        check("the traps palette has four items", Items.CATS[Items.CAT_TRAPS].length == 4);
        check("all new traps are spawnable and keyed", Items.isSpawn(Items.LANDMINE) && Items.isSpawn(Items.LASER)
                && Items.keyId("landmine") == Items.LANDMINE && Items.keyId("guillotine") == Items.GUILLOTINE
                && Items.keyId("flamejet") == Items.FLAMEJET && Items.keyId("laser") == Items.LASER);
        Game g0 = Harness.newGame();
        g0.ui.stripOpen = true; g0.ui.cat = Items.CAT_TRAPS;
        g0.world.spawn(Items.GUILLOTINE, 1700, -40, 1, 1f);
        g0.world.spawn(Items.LASER, 1300, -40, 1, 1f);
        g0.world.spawn(Items.LANDMINE, 1480, -40, 1, 1f);
        g0.world.spawn(Items.FLAMEJET, 1560, -40, 1, 1f);
        Harness.run(g0, 2.0f);
        Harness.shot(g0, out + "/u_traps2.png");
        check("the new palette draws", true);
        System.out.println(fails == 0 ? "T22 ALL PASS" : "T22 FAILURES " + fails);
    }
}
