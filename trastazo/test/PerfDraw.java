package com.frameboost.ragdoll;

import android.graphics.Paint;
import android.graphics.RectF;

/** 1.2: the renderer's own CPU cost (what the phone pays every frame before the GPU works), through a no-op Draw2D. */
public class PerfDraw {
    static long calls;
    static final java.util.HashMap<String, Long> by = new java.util.HashMap<>();
    static boolean trace;
    static void t() {
        if (!trace) return;
        StackTraceElement[] st = new Throwable().getStackTrace();
        for (StackTraceElement e : st) if (e.getClassName().endsWith("Renderer") || e.getClassName().endsWith("Fx")) { by.merge(e.getClassName().replaceAll(".*\\.", "") + "." + e.getMethodName(), 1L, Long::sum); break; }
    }
    static final class NullDraw implements Draw2D {
        public void save() { calls++; t(); } public void restore() { } public void translate(float x, float y) { } public void scale(float sx, float sy) { }
        public void rotate(float d) { } public void drawLine(float a, float b, float c, float d, Paint p) { calls++; t(); }
        public void drawCircle(float x, float y, float r, Paint p) { calls++; t(); } public void drawRect(float l, float t, float r, float b, Paint p) { calls++; t(); }
        public void drawRect(RectF r, Paint p) { calls++; t(); } public void drawOval(RectF r, Paint p) { calls++; t(); }
        public void drawRoundRect(RectF r, float rx, float ry, Paint p) { calls++; t(); } public void drawArc(RectF r, float s, float w, boolean u, Paint p) { calls++; t(); }
        public void drawPoly(float[] xy, int n, Paint p) { calls++; t(); } public void emissive(boolean on) { }
        public void light(float x, float y, float r, int c, float i) { calls++; t(); } public boolean hasLighting() { return true; }
        public void ripple(float x, float y, float r, float s) { }
    }

    public static void main(String[] a) {
        int frames = a.length > 0 ? Integer.parseInt(a[0]) : 600;
        World w = new World(null);
        java.util.Random r = new java.util.Random(7);
        int[] kinds = {Items.HUMAN, Items.ZOMBIE, Items.CRATE, Items.BALL, Items.BARREL, Items.PLANK, Items.SOLDIER, Items.STEEL, Items.TNT, Items.WHEEL};
        for (int i = 0; i < 200; i++) w.spawn(kinds[i % kinds.length], 200 + r.nextInt(2600), -400 - r.nextInt(900), 1, 1f);
        for (int i = 0; i < 120; i++) w.update(1f / 60f);
        Renderer rend = new Renderer();
        NullDraw d = new NullDraw();
        for (int t : new int[]{0, Renderer.SANDBOX, 2}) {
            rend.theme = t;
            for (int i = 0; i < 60; i++) rend.draw(d, w, 1600, -400, 0.5f, 2400, 1080);
            double best = 1e9;
            for (int rep = 0; rep < 5; rep++) {
                calls = 0;
                long t0 = System.nanoTime();
                for (int i = 0; i < frames; i++) rend.draw(d, w, 1600, -400, 0.5f, 2400, 1080);
                best = Math.min(best, (System.nanoTime() - t0) / 1e6 / frames);
            }
            if (t == 0) {
                trace = true; rend.draw(d, w, 1600, -400, 0.5f, 2400, 1080); trace = false;
                by.entrySet().stream().sorted((x, y) -> Long.compare(y.getValue(), x.getValue())).limit(25).forEach(e -> System.out.println("   " + e.getValue() + "  " + e.getKey()));
            }
            System.out.printf("theme %d: renderer CPU best %.3f ms per frame, %d draw calls per frame%n", t, best, calls / frames);
        }
    }
}
