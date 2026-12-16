package com.frameboost.ragdoll;

/** 1.2: simulation-only load for the profiler (200 mixed objects for N frames). */
public class PerfSim {
    public static void main(String[] a) {
        int frames = a.length > 0 ? Integer.parseInt(a[0]) : 1200;
        World w = new World(null);
        java.util.Random r = new java.util.Random(7);
        int[] kinds = {Items.HUMAN, Items.ZOMBIE, Items.CRATE, Items.BALL, Items.BARREL, Items.PLANK, Items.SOLDIER, Items.STEEL, Items.TNT, Items.WHEEL};
        for (int i = 0; i < 200; i++) w.spawn(kinds[i % kinds.length], 200 + r.nextInt(2600), -400 - r.nextInt(900), 1, 1f);
        for (int i = 0; i < 120; i++) w.update(1f / 60f);
        double best = 1e9;
        for (int rep = 0; rep < 5; rep++) {
            long t0 = System.nanoTime();
            for (int i = 0; i < frames; i++) w.update(1f / 60f);
            best = Math.min(best, (System.nanoTime() - t0) / 1e6 / frames);
        }
        System.out.printf("sim best %.2f ms per frame (%d bodies, %d contacts, %d inert)%n", best, w.sim.bodies.size(), w.sim.nc, w.sim.inertLast);
    }
}
