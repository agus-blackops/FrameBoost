package com.frameboost.ragdoll;

import java.io.File;
import java.io.FileWriter;

/** 1.2: stability (bad numbers, a drawing that fails, damaged saves), the new object/NPC catalog, optimisations. */
public class Test43 {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "PASS " : "FAIL ") + n); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        check("version 1.2", Report.VERSION.equals("1.2"));

        // ---- stability: a body gets a NaN velocity; the rest of the scene must not be poisoned
        World w = new World(null);
        Person victim = (Person) w.spawn(Items.HUMAN, 1200, -150, 1, 1f);
        Ent other = w.spawn(Items.CRATE, 1260, -60, 1, 1f);
        for (int i = 0; i < 60; i++) w.update(1f / 60f);
        victim.rb[Person.CHEST].vx = Float.NaN;
        for (int i = 0; i < 120; i++) w.update(1f / 60f);
        boolean finite = true;
        for (RB b : w.sim.bodies) if (Sim.bad(b.x) || Sim.bad(b.y) || Sim.bad(b.vx) || Sim.bad(b.vy)) finite = false;
        check("a NaN velocity is repaired and does not spread", finite && w.sim.repaired > 0);
        check("the crate next to it is still fine", !other.removed && !Sim.bad(other.cx()));
        // a body whose position itself became NaN: its owner is removed
        Person v2 = (Person) w.spawn(Items.HUMAN, 1600, -150, 1, 1f);
        for (int i = 0; i < 30; i++) w.update(1f / 60f);
        v2.rb[Person.HEAD].x = Float.NaN;
        for (int i = 0; i < 10; i++) w.update(1f / 60f);
        finite = true;
        for (RB b : w.sim.bodies) if (Sim.bad(b.x) || Sim.bad(b.y)) finite = false;
        check("a body with a broken position is taken out", finite);

        // ---- stability: drawing a broken person does not stop the frame
        Renderer r = WorldTest.rend;
        World w2 = new World(null);
        Person bad = (Person) w2.spawn(Items.HUMAN, 1300, -150, 1, 1f);
        w2.spawn(Items.HUMAN, 1500, -150, -1, 1f);
        for (int i = 0; i < 30; i++) w2.update(1f / 60f);
        bad.rb[Person.HEAD].shapes.clear();                   // drawHead will fail on it
        WorldTest.shot(w2, out + "/s_broken_draw.png", 1400, -200, 1.4f);
        check("a failing drawing is caught and skipped", r.drawErrors >= 1);

        // ---- stability: damaged saves fall back to the backup
        Game g = Harness.newGame();
        File dir = new File(out, "saves"); dir.mkdirs();
        g.saveFile = new File(dir, "autosave2.trz");
        g.saveFile.delete(); g.backupFile().delete();
        g.spawn(Items.HUMAN, 900, -100); g.spawn(Items.CRATE, 1100, -100);
        Harness.run(g, 0.5f);
        g.saveScene();
        g.spawn(Items.ZOMBIE, 1300, -100);
        Harness.run(g, 0.3f);
        g.saveScene();
        check("the previous save is kept as a backup", g.backupFile().exists() && g.saveFile.exists());
        String good = new String(java.nio.file.Files.readAllBytes(g.saveFile.toPath()), "UTF-8");
        check("a save ends with END", good.trim().endsWith("END"));
        // cut the save in half, as if the phone died while writing it
        try (FileWriter fw = new FileWriter(g.saveFile)) { fw.write(good.substring(0, good.length() / 2)); }
        check("a cut-off save is recovered from the backup", g.loadScene() && g.world.ents.size() > 0);
        try (FileWriter fw = new FileWriter(g.saveFile)) { fw.write("basura"); }
        check("a garbage save is recovered from the backup", g.loadScene());
        // a save from 1.1 (no END line) still loads
        try (FileWriter fw = new FileWriter(g.saveFile)) { fw.write(good.replace("TRASTAZO 2 fin", "TRASTAZO 2").replace("END\n", "")); }
        g.backupFile().delete();
        check("old saves without END still load", g.loadScene() && g.world.ents.size() > 0);

        // ---- the new catalog
        Game m = Harness.newGame();
        m.spawn(Items.HUMAN, 1300, -100); m.spawn(Items.ZOMBIE, 1500, -100); m.spawn(Items.CRATE, 1700, -100);
        Harness.run(m, 1f);
        check("three columns on a wide phone screen", m.ui.cols == 3);
        Harness.tapScreen(m, m.ui.railW / 2f, m.ui.railRowY(m.ui.railIndex(Items.CAT_PEOPLE)) + m.ui.rowH() / 2f);
        check("Gente opens", m.ui.stripOpen && m.ui.cat == Items.CAT_PEOPLE);
        Harness.shot(m, out + "/m_people.png");
        // every item has a card, no two cards overlap
        Items.Item[] people = Items.CATS[Items.CAT_PEOPLE];
        boolean overlap = false;
        for (int i = 0; i < people.length; i++) for (int j = i + 1; j < people.length; j++)
            if (Math.abs(m.ui.cardX(i) - m.ui.cardX(j)) < m.ui.cardW && Math.abs(m.ui.cardY(i) - m.ui.cardY(j)) < m.ui.cardH) overlap = true;
        check("every NPC has its own card (no overlap)", !overlap);
        check("NPCs are in sections: civilians before creatures", m.ui.cardY(0) < m.ui.cardY(indexOf(people, Items.ZOMBIE)));
        int zi = indexOf(people, Items.ZOMBIE);
        Harness.tapScreen(m, m.ui.cardX(zi) + m.ui.cardW / 2f, m.ui.cardY(zi) + m.ui.cardH / 2f);
        check("tapping the Zombi card picks it", m.tool == Items.ZOMBIE && !m.ui.stripOpen);
        check("it goes to the recent row", m.ui.nRecent == 1 && m.ui.recent[0] == Items.ZOMBIE);
        // pick something else, then reopen Objetos: the recent row lets you pick the zombie again
        Harness.tapScreen(m, m.ui.railW / 2f, m.ui.railRowY(m.ui.railIndex(Items.CAT_OBJECTS)) + m.ui.rowH() / 2f);
        Harness.tapScreen(m, m.ui.cardX(0) + m.ui.cardW / 2f, m.ui.cardY(0) + m.ui.cardH / 2f);
        check("objects are picked too", m.tool == Items.CATS[Items.CAT_OBJECTS][0].id && m.ui.nRecent == 2);
        Harness.tapScreen(m, m.ui.railW / 2f, m.ui.railRowY(m.ui.railIndex(Items.CAT_OBJECTS)) + m.ui.rowH() / 2f);
        Harness.shot(m, out + "/m_objects.png");
        float chipX = m.ui.railW + m.ui.gap + 1 * (m.ui.chip + m.ui.gap * 0.6f) + m.ui.chip / 2f, chipY = m.ui.headH + 16 * m.ui.d + m.ui.chip / 2f;
        check("the recent row is under the header", m.ui.hit(chipX, chipY) == Ui.RECENT + 1);
        Harness.tapScreen(m, chipX, chipY);
        check("tapping a recent item picks it again", m.tool == Items.ZOMBIE);
        // holding a card shows its sheet and does not pick it
        Harness.tapScreen(m, m.ui.railW / 2f, m.ui.railRowY(m.ui.railIndex(Items.CAT_PEOPLE)) + m.ui.rowH() / 2f);
        int ci = indexOf(people, Items.CONSCIOUS);
        float hx = m.ui.cardX(ci) + m.ui.cardW / 2f, hy = m.ui.cardY(ci) + m.ui.cardH / 2f;
        if (hy > m.sh - 10) { m.ui.scrollY = m.ui.maxScrollY(); hx = m.ui.cardX(ci) + m.ui.cardW / 2f; hy = m.ui.cardY(ci) + m.ui.cardH / 2f; }
        m.touch(Game.DOWN, 0, hx, hy);
        for (int i = 0; i < 40; i++) m.update(1f / 60f);
        check("holding a card opens its sheet", m.ui.detail == ci);
        Harness.shot(m, out + "/m_sheet.png");
        m.touch(Game.UP, 0, hx, hy); m.update(1f / 60f);
        check("letting go closes the sheet without picking", m.ui.detail == -1 && m.tool == Items.ZOMBIE);
        // weapons have sections too
        Harness.tapScreen(m, m.ui.railW / 2f, m.ui.railRowY(m.ui.railIndex(Items.CAT_WEAPONS)) + m.ui.rowH() / 2f);
        Harness.shot(m, out + "/m_weapons.png");
        Items.Item[] wp = Items.CATS[Items.CAT_WEAPONS];
        check("guns come before melee weapons", m.ui.cardY(indexOf(wp, Items.PISTOL)) < m.ui.cardY(indexOf(wp, Items.KNIFE)));
        // two columns on a small screen
        Game s = new Game(null);
        s.resize(1280, 720, 2.75f);
        check("two columns on a small screen", s.ui.cols == 2);

        // ---- optimisation: off-screen things are not drawn
        World w3 = new World(null);
        for (int i = 0; i < 12; i++) w3.spawn(Items.HUMAN, 200 + i * 240, -150, 1, 1f);
        for (int i = 0; i < 30; i++) w3.update(1f / 60f);
        WorldTest.shot(w3, out + "/s_zoom.png", 400, -150, 3f);
        check("things outside the view are skipped", r.culledLast >= 8);
        System.out.println(fails == 0 ? "T43 ALL PASS" : "T43 FAILURES " + fails);
    }

    static int indexOf(Items.Item[] it, int id) { for (int i = 0; i < it.length; i++) if (it[i].id == id) return i; return -1; }
}
