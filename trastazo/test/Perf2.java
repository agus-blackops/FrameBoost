package com.frameboost.ragdoll;

import android.graphics.Canvas;
import java.awt.image.BufferedImage;

/** 1.2: times the simulation and the drawing (Canvas path) with a full room, the numbers the optimisation is checked against. */
public class Perf2 {
    public static void main(String[] a) {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 200;
        int frames = a.length > 1 ? Integer.parseInt(a[1]) : 300;
        World w = new World(null);
        java.util.Random r = new java.util.Random(7);
        int[] kinds = {Items.HUMAN, Items.ZOMBIE, Items.CRATE, Items.BALL, Items.BARREL, Items.PLANK, Items.SOLDIER, Items.STEEL, Items.TNT, Items.WHEEL};
        for (int i = 0; i < n; i++) w.spawn(kinds[i % kinds.length], 200 + r.nextInt(2600), -400 - r.nextInt(900), 1, 1f);
        for (int i = 0; i < 120; i++) w.update(1f / 60f);
        Renderer rend = new Renderer();
        rend.theme = 0;
        BufferedImage img = new BufferedImage(1600, 720, BufferedImage.TYPE_INT_RGB);
        CanvasDraw d = new CanvasDraw(new Canvas(img));
        for (int i = 0; i < 30; i++) rend.draw(d, w, 1500, -300, 0.6f, 1600, 720);
        long sim = 0, draw = 0;
        for (int i = 0; i < frames; i++) {
            long t0 = System.nanoTime();
            w.update(1f / 60f);
            long t1 = System.nanoTime();
            rend.draw(d, w, 1500, -300, 0.6f, 1600, 720);
            long t2 = System.nanoTime();
            sim += t1 - t0; draw += t2 - t1;
        }
        System.out.printf("%d objects (%d bodies): sim %.2f ms, draw %.2f ms per frame%n", n, w.sim.bodies.size(), sim / 1e6 / frames, draw / 1e6 / frames);
    }
}
