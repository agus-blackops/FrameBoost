package com.frameboost.ragdoll;

import android.graphics.Paint;
import android.graphics.RectF;

/** Draws the world through Draw2D (GPU engine or Canvas): backgrounds, people, props, effects. */
final class Renderer {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private final float[] poly = new float[16];
    int theme;
    boolean detail = true;
    Person inspect;
    float time;
    private boolean gore = true;

    Renderer() {
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    // ----------------------------------------------------------------------------- colour utils --

    static int mix(int a, int b, float t) {
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return 0xFF000000 | (int) (ar + (br - ar) * t) << 16 | (int) (ag + (bg - ag) * t) << 8 | (int) (ab + (bb - ab) * t);
    }
    static int alpha(int c, float a) { return ((int) (255 * Math.max(0f, Math.min(1f, a))) << 24) | (c & 0xFFFFFF); }
    static int dark(int c, float t) { return mix(c, 0xFF000000, t); }
    static int light(int c, float t) { return mix(c, 0xFFffffff, t); }

    // ------------------------------------------------------------------------------- themes ------

    // wall top, wall bottom, floor top, floor body, accent
    static final int[][] THEME = {
        {0xFF2c3550, 0xFF3d4a6b, 0xFF8b7a66, 0xFF65594b, 0xFF4d5b82},
        {0xFFd5dde5, 0xFFe8eef3, 0xFFaab4bf, 0xFF8892a0, 0xFFb9c4cf},
        {0xFF0b1020, 0xFF1a2342, 0xFF2b3552, 0xFF1d2640, 0xFF8fa8ff},
        {0xFF74483a, 0xFF8a5a47, 0xFF55504b, 0xFF3f3b37, 0xFF5e3a2d},
        {0xFF140a2b, 0xFF24134a, 0xFF2a1c4a, 0xFF1c1336, 0xFFff2bd6},
        {0xFFf0c277, 0xFFf8dca5, 0xFFd8a65d, 0xFFbf8d47, 0xFFe9ba70},
        {0xFF2a2e35, 0xFF22252b, 0xFF5a5f68, 0xFF34373d, 0xFF3d424b},
    };
    static final int SANDBOX = 6;

    private void bands(Draw2D c, float x0, float x1, float y0, float y1, int top, int bot) {
        int n = 14;
        float h = (y1 - y0) / n;
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) {
            p.setColor(mix(top, bot, i / (float) (n - 1)));
            c.drawRect(x0, y0 + i * h, x1, y0 + (i + 1) * h + 1f, p);
        }
    }

    void background(Draw2D c, World w, float x0, float x1, float y0, float y1) {
        int[] th = THEME[Math.max(0, Math.min(THEME.length - 1, theme))];
        float fl = w.sim.floorY;
        p.setStyle(Paint.Style.FILL);
        p.setColor(dark(th[0], 0.35f));
        c.drawRect(x0 - 2000, y0 - 2000, x1 + 2000, y1 + 2000, p);
        float wl = w.sim.wallL, wr = w.sim.wallR, ct = w.sim.ceilY;
        bands(c, wl, wr, ct, fl, th[0], th[1]);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        switch (theme) {
            case 0: {
                p.setColor(alpha(th[4], 0.35f));
                for (float x = wl; x <= wr; x += 120f) c.drawLine(x, ct, x, fl, p);
                for (float y = fl; y >= ct; y -= 120f) c.drawLine(wl, y, wr, y, p);
                // window
                float wx = 1500f, wy = fl - 520f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF9bc4e6);
                c.drawRect(wx, wy, wx + 300f, wy + 220f, p);
                if (detail) windowClouds(c, wx, wy);
                p.setColor(alpha(0xFFffffff, 0.35f));
                c.drawRect(wx + 20f, wy + 20f, wx + 120f, wy + 100f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(8f); p.setColor(0xFFe9e0cf);
                c.drawRect(wx, wy, wx + 300f, wy + 220f, p);
                c.drawLine(wx + 150f, wy, wx + 150f, wy + 220f, p);
                c.drawLine(wx, wy + 110f, wx + 300f, wy + 110f, p);
                break;
            }
            case 1: {
                p.setColor(alpha(0xFF8da0b3, 0.7f));
                for (float x = wl; x <= wr; x += 100f) c.drawLine(x, ct, x, fl, p);
                for (float y = fl; y >= ct; y -= 100f) c.drawLine(wl, y, wr, y, p);
                p.setStyle(Paint.Style.FILL);
                for (float x = wl; x < wr; x += 80f) { p.setColor(((int) (x / 80f) & 1) == 0 ? 0xFFf2c200 : 0xFF222222); c.drawRect(x, fl - 110f, x + 40f, fl - 96f, p); }
                break;
            }
            case 2: {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFf2f1d8);
                c.emissive(true);
                c.drawCircle(2600f, fl - 780f, 60f, p);
                c.emissive(false);
                p.setColor(0xFF0e1530);
                for (int i = 0; i < 14; i++) { float bx = wl + i * 250f, bh = 160f + ((i * 73) % 5) * 70f; c.drawRect(bx, fl - bh, bx + 150f, fl, p); }
                p.setColor(0xFFffe08a);
                for (int i = 0; i < 14; i++) for (int j = 0; j < 3; j++) if (((i * 7 + j * 3) & 3) != 0) c.drawRect(wl + i * 250f + 30f + j * 40f, fl - 80f - j * 50f, wl + i * 250f + 52f + j * 40f, fl - 60f - j * 50f, p);
                for (int i = 0; i < 60; i++) { float sx = wl + (i * 97 % 3200), sy = ct + 60f + (i * 53 % 900); c.drawCircle(sx, sy, detail ? 1.2f + 1.2f * (0.5f + 0.5f * (float) Math.sin(time * (1.5f + (i % 5) * 0.7f) + i)) : 2f, p); }
                break;
            }
            case 3: {
                p.setColor(alpha(th[4], 0.8f));
                float bh = 40f, bw = 100f;
                int row = 0;
                for (float y = fl; y > ct; y -= bh, row++) {
                    c.drawLine(wl, y, wr, y, p);
                    for (float x = wl + (row % 2) * bw * 0.5f; x < wr; x += bw) c.drawLine(x, y, x, y - bh, p);
                }
                break;
            }
            case 4: {
                p.setColor(alpha(0xFFff2bd6, 0.5f));
                c.emissive(true);
                for (float x = wl; x <= wr; x += 160f) c.drawLine(x, ct, x, fl, p);
                p.setColor(alpha(0xFF00e5ff, 0.5f));
                for (float y = fl; y >= ct; y -= 160f) c.drawLine(wl, y, wr, y, p);
                c.emissive(false);
                break;
            }
            case SANDBOX: {
                // the classic sandbox look: a flat dark room with a fine and a bold grid
                p.setStrokeWidth(1.2f);
                p.setColor(alpha(0xFF59606c, 0.35f));
                for (float x = wl; x <= wr; x += 50f) c.drawLine(x, ct, x, fl, p);
                for (float y = fl; y >= ct; y -= 50f) c.drawLine(wl, y, wr, y, p);
                p.setStrokeWidth(2.4f);
                p.setColor(alpha(0xFF6c7480, 0.45f));
                for (float x = wl; x <= wr; x += 250f) c.drawLine(x, ct, x, fl, p);
                for (float y = fl; y >= ct; y -= 250f) c.drawLine(wl, y, wr, y, p);
                break;
            }
            default: {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFe8b56a);
                for (int i = 0; i < 6; i++) { float bx = wl + i * 600f; rf.set(bx - 300f, fl - 220f, bx + 500f, fl + 400f); c.drawOval(rf, p); }
                p.setColor(0xFFffefc4);
                c.drawCircle(2700f, fl - 700f, 70f, p);
            }
        }
        if (detail) { skyLife(c, w); cornerOcclusion(c, w); }
        if (detail && lampTheme()) lampFixtures(c, w);
        // floor
        p.setStyle(Paint.Style.FILL);
        p.setColor(th[3]);
        c.drawRect(wl - 400f, fl, wr + 400f, fl + 2400f, p);
        p.setColor(th[2]);
        c.drawRect(wl - 400f, fl, wr + 400f, fl + 14f, p);
        p.setColor(dark(th[3], 0.25f));
        c.drawRect(wl - 400f, fl + 14f, wr + 400f, fl + 20f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(alpha(0xFF000000, 0.18f));
        if (theme == SANDBOX) {
            p.setColor(alpha(0xFF000000, 0.25f));
            for (float x = wl - 400f; x < wr + 400f; x += 250f) c.drawLine(x, fl + 20f, x, fl + 700f, p);
            for (float y = fl + 125f; y < fl + 700f; y += 125f) c.drawLine(wl - 400f, y, wr + 400f, y, p);
        } else {
            for (float x = wl - 400f; x < wr + 400f; x += 160f) c.drawLine(x, fl + 20f, x - 40f, fl + 700f, p);
            for (float y = fl + 100f; y < fl + 700f; y += 100f) c.drawLine(wl - 400f, y, wr + 400f, y, p);
        }
        // walls' edge
        p.setStyle(Paint.Style.FILL);
        p.setColor(dark(th[0], 0.55f));
        c.drawRect(wl - 600f, ct - 800f, wl, fl + 2400f, p);
        c.drawRect(wr, ct - 800f, wr + 600f, fl + 2400f, p);
        c.drawRect(wl - 600f, ct - 800f, wr + 600f, ct, p);
    }

    // ---------------------------------------------------------------------------------- world ----

    void draw(Draw2D c, World w, float camX, float camY, float zoom, int sw, int sh) {
        time += 1f / 60f;
        float vw = sw / zoom, vh = sh / zoom;
        float x0 = camX - vw / 2f, x1 = camX + vw / 2f, y0 = camY - vh / 2f, y1 = camY + vh / 2f;
        c.save();
        c.translate(sw / 2f, sh / 2f);
        c.scale(zoom, zoom);
        c.translate(-camX, -camY);
        gore = w.fx.gore;
        zoomNow = zoom;
        culledLast = 0;
        drawErrors = 0;
        vx0 = x0; vx1 = x1; vy0 = y0; vy1 = y1;
        w.fx.viewX0 = x0; w.fx.viewX1 = x1; w.fx.viewY0 = y0; w.fx.viewY1 = y1; w.fx.viewZoom = zoom;
        background(c, w, x0, x1, y0, y1);
        w.fx.drawStains(c, p);
        if (detail) wallShadows(c, w, x0, x1);
        // ground shadows (Prism 4: cast away from the room's light, longer for tall things)
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            float h = w.sim.floorY - e.cy();
            if (h > 700f || h < -40f) continue;
            float rad = e.radius();
            float k = Math.max(0.3f, 1f - h / 700f);
            float l = e.cx() - rad * 0.8f * k, r = e.cx() + rad * 0.8f * k;
            if (detail) {
                float off = shadowSlope(w, e.cx()) * Math.min(260f, rad * 1.7f) * k;
                p.setColor(alpha(0xFF000000, 0.12f * k + 0.04f));
                rf.set(Math.min(l, l + off), w.sim.floorY - 3f, Math.max(r, r + off), w.sim.floorY + 10f);
                c.drawOval(rf, p);
                p.setColor(alpha(0xFF000000, 0.14f));
            } else p.setColor(alpha(0xFF000000, 0.22f));
            rf.set(l, w.sim.floorY - 3f, r, w.sim.floorY + 6f);
            c.drawOval(rf, p);
        }
        if (detail) { prismUnder(c, w); reflections(c, w, x0, x1); }
        // props, then people on top
        for (int i = 0; i < w.ents.size(); i++) { Ent e = w.ents.get(i); if (e instanceof Prop && visible(e)) safeProp(c, (Prop) e, w); }
        drawLinks(c, w);
        for (int i = 0; i < w.ents.size(); i++) { Ent e = w.ents.get(i); if (e instanceof Person && visible(e)) safePerson(c, (Person) e, w); }
        drawPins(c, w);
        drawArcs(c, w);
        if (detail) { volumetric(c, w, x0, x1, y0, y1); groundMist(c, w, x0, x1); }
        w.fx.draw(c, p);
        drawPowers(c, w);
        if (w.waterY < w.sim.floorY) drawWater(c, w, x0, x1);
        if (w.storm > 0.01f) drawStorm(c, w.storm, x0, x1, y0, y1);
        // tracers and rockets
        p.setStyle(Paint.Style.STROKE);
        c.emissive(true);
        for (int i = 0; i < 8; i++) {
            if (w.trT[i] <= 0f) continue;
            p.setColor(alpha(0xFFfff0b0, w.trT[i] / 0.07f));
            p.setStrokeWidth(2.4f);
            c.drawLine(w.trX0[i], w.trY0[i], w.trX1[i], w.trY1[i], p);
        }
        p.setStyle(Paint.Style.FILL);
        for (World.Rocket r : w.rockets) {
            float sp = (float) Math.sqrt(r.vx * r.vx + r.vy * r.vy), dx = r.vx / sp, dy = r.vy / sp;
            if (r.meteor) {                                         // a fireball: a round head with a long comet tail of flame tongues
                p.setStyle(Paint.Style.FILL);
                float hr = Math.max(14f, r.size * 0.07f);
                for (int tl = 0; tl < 3; tl++) {
                    float len = hr * (7f - tl * 1.6f), wd = hr * (1.5f - tl * 0.3f);
                    int col = tl == 0 ? alpha(0xFFd8320a, 0.55f) : (tl == 1 ? alpha(0xFFff7a1a, 0.85f) : alpha(0xFFffe27a, 0.95f));
                    w.fx.tongue(c, p, r.x, r.y, -dx, -dy, wd, len, col);
                }
                p.setColor(0xFFff9a22); c.drawCircle(r.x, r.y, hr, p);
                p.setColor(0xFFfff0a0); c.drawCircle(r.x + dx * hr * 0.15f, r.y + dy * hr * 0.15f, hr * 0.6f, p);
                c.light(r.x, r.y, hr * 14f, 0xFFff8a2a, 1.1f);
                continue;
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7f); p.setColor(0xFFd0d4da);
            c.drawLine(r.x - dx * 24f, r.y - dy * 24f, r.x - dx * 4f, r.y - dy * 4f, p);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFd33a2c);
            c.drawCircle(r.x + dx * 2f, r.y + dy * 2f, 6f, p);
            c.light(r.x - dx * 30f, r.y - dy * 30f, 220f, 0xFFff8a2a, 0.9f);
        }
        c.emissive(false);
        drawLights(c, w);
        if (detail) grade(c, x0, x1, y0, y1);
        c.restore();
    }

    private void drawLights(Draw2D c, World w) {
        if (!c.hasLighting()) return;
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (e.bodies.isEmpty()) continue;
            float cx = e.cx(), cy = e.cy();
            if (e.burning) c.light(cx, cy, Math.max(160f, e.radius() * 3.2f), 0xFFff7a24, 0.75f + 0.15f * (float) Math.sin(e.burnT * 23f));
            if (e instanceof Prop) {
                Prop q = (Prop) e;
                if (q.type == Items.THRUSTER && q.thrust) c.light(cx, cy + 20f, 260f, 0xFFffa040, 0.9f);
                if (q.fuse >= 0f && q.type != Items.TNT && q.type != Items.XBARREL) c.light(cx, cy - 6f, 90f, 0xFFffc83d, 0.6f);
                if (q.machine() && q.on && !q.dead) c.light(cx, cy, 110f, q.target != null ? 0xFFff3b30 : 0xFF35e0ff, 0.45f);
            }
        }
        if (lampTheme()) {
            float lc = lampCount(w);
            for (int i = 0; i < lc; i++) c.light(lampX(w, i), w.sim.floorY - 600f, 720f, lightColor(), 0.32f * lampFlicker(i));
        } else if (theme == 0) c.light(1450f, w.sim.floorY - 80f, 520f, lightColor(), 0.4f);
        if (theme == 4) for (float x = 100; x < w.sim.wallR; x += 300) c.light(x, w.sim.floorY, 360f, (((int) x / 300) & 1) == 0 ? 0xFF00e5ff : 0xFFff2bd6, 0.45f);
        else if (theme == 2) c.light(2600f, w.sim.floorY - 780f, 900f, 0xFF8fa8ff, 0.35f);
    }

    // ---------------------------------------------------------------------------------- shapes ----

    private int tint(Ent e, int col, float flash) {
        if (e.charT > 0f) col = mix(col, 0xFF1a1714, e.charT * 0.75f);
        if (flash > 0f) col = mix(col, 0xFFffffff, Math.min(0.6f, flash * 5f));
        return col;
    }

    private void capsuleShape(Draw2D c, Shape s, int col) {
        float x0 = s.cx - s.ax * s.hl, y0 = s.cy - s.ay * s.hl, x1 = s.cx + s.ax * s.hl, y1 = s.cy + s.ay * s.hl;
        p.setStyle(Paint.Style.STROKE);
        p.setColor(dark(col, 0.55f));
        p.setStrokeWidth(s.r * 2f + 3.2f);
        c.drawLine(x0, y0, x1, y1, p);
        p.setColor(col);
        p.setStrokeWidth(s.r * 2f);
        c.drawLine(x0, y0, x1, y1, p);
    }

    private void boxShape(Draw2D c, Shape s, int col, boolean outline) {
        float ux = s.ax * s.hl, uy = s.ay * s.hl, vx = -s.ay * s.hh, vy = s.ax * s.hh;
        p.setStyle(Paint.Style.FILL);
        if (outline) {
            float k = 1.6f;
            float lx = s.ax * k, ly = s.ay * k, mx = -s.ay * k, my = s.ax * k;
            poly[0] = s.cx - ux - vx - lx - mx; poly[1] = s.cy - uy - vy - ly - my;
            poly[2] = s.cx + ux - vx + lx - mx; poly[3] = s.cy + uy - vy + ly - my;
            poly[4] = s.cx + ux + vx + lx + mx; poly[5] = s.cy + uy + vy + ly + my;
            poly[6] = s.cx - ux + vx - lx + mx; poly[7] = s.cy - uy + vy - ly + my;
            p.setColor(dark(col, 0.55f));
            c.drawPoly(poly, 4, p);
        }
        poly[0] = s.cx - ux - vx; poly[1] = s.cy - uy - vy;
        poly[2] = s.cx + ux - vx; poly[3] = s.cy + uy - vy;
        poly[4] = s.cx + ux + vx; poly[5] = s.cy + uy + vy;
        poly[6] = s.cx - ux + vx; poly[7] = s.cy - uy + vy;
        p.setColor(col);
        c.drawPoly(poly, 4, p);
        if (outline && detail && s.hl > 4f && s.hh > 4f) shadeQuad(c, s.cx, s.cy, ux, uy, vx, vy);
    }

    /** December update: light on the top face and a soft shadow at the bottom of a box, so it reads as solid. */
    private void shadeQuad(Draw2D c, float cx, float cy, float ux, float uy, float vx, float vy) {
        // which side of the box faces up in the world
        float sgn = vy > 0f ? -1f : 1f;
        float tx = vx * sgn, ty = vy * sgn;                // towards the top face
        poly[0] = cx - ux + tx; poly[1] = cy - uy + ty;
        poly[2] = cx + ux + tx; poly[3] = cy + uy + ty;
        poly[4] = cx + ux + tx * 0.6f; poly[5] = cy + uy + ty * 0.6f;
        poly[6] = cx - ux + tx * 0.6f; poly[7] = cy - uy + ty * 0.6f;
        p.setColor(alpha(0xFFffffff, 0.12f)); c.drawPoly(poly, 4, p);
        poly[0] = cx - ux - tx; poly[1] = cy - uy - ty;
        poly[2] = cx + ux - tx; poly[3] = cy + uy - ty;
        poly[4] = cx + ux - tx * 0.55f; poly[5] = cy + uy - ty * 0.55f;
        poly[6] = cx - ux - tx * 0.55f; poly[7] = cy - uy - ty * 0.55f;
        p.setColor(alpha(0xFF000000, 0.14f)); c.drawPoly(poly, 4, p);
    }

    /** A broken chunk: the box with each corner chipped off by a different amount (still convex). */
    private void jagged(Draw2D c, Shape s, Prop q, int col) {
        float ux = s.ax, uy = s.ay, vx = -s.ay, vy = s.ax;
        for (int pass = 0; pass < 2; pass++) {
            float g = pass == 0 ? 1.6f : 0f;
            float hl = s.hl + g, hh = s.hh + g;
            int n = 0;
            for (int k = 0; k < 4; k++) {
                float sx = (k == 0 || k == 3) ? -1f : 1f, sy = k < 2 ? -1f : 1f;
                int h = q.id * 2654435 + k * 40503 + 977;
                float cx = ((h >>> 5) & 31) / 31f * 0.42f * s.hl, cy = ((h >>> 11) & 31) / 31f * 0.42f * s.hh;
                float ax = sx * (hl - cx), ay = sy * hh, bx = sx * hl, by = sy * (hh - cy);
                if (sx * sy < 0f) { float tx = ax, ty = ay; ax = bx; ay = by; bx = tx; by = ty; }
                poly[n++] = s.cx + ux * ax + vx * ay; poly[n++] = s.cy + uy * ax + vy * ay;
                poly[n++] = s.cx + ux * bx + vx * by; poly[n++] = s.cy + uy * bx + vy * by;
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(pass == 0 ? dark(col, 0.55f) : col);
            c.drawPoly(poly, 8, p);
        }
    }

    /** Damaged pieces of a construction lose bites out of their edges. */
    private void bites(Draw2D c, Prop q, RB m) {
        local(c, m.x, m.y, m.a);
        float k = Math.min(1f, q.wear / World.toughness(q));
        int n = 1 + (int) (k * 3f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF14100c, 0.8f));
        for (int i = 0; i < n; i++) {
            int h = q.id * 7919 + i * 104729;
            boolean horiz = q.hw >= q.hh;
            float t = (((h >>> 4) & 255) / 255f - 0.5f) * 1.8f;
            float d = Math.min(q.hw, q.hh) * (0.35f + 0.5f * k);
            float cx = horiz ? t * q.hw : (i % 2 == 0 ? -q.hw : q.hw), cy = horiz ? (i % 2 == 0 ? -q.hh : q.hh) : t * q.hh;
            float sx = horiz ? 1f : (i % 2 == 0 ? 1f : -1f), sy = horiz ? (i % 2 == 0 ? 1f : -1f) : 1f;
            poly[0] = cx - d * (horiz ? 1f : 0f); poly[1] = cy - d * (horiz ? 0f : 1f);
            poly[2] = cx + d * (horiz ? 1f : 0f); poly[3] = cy + d * (horiz ? 0f : 1f);
            poly[4] = cx + sx * (horiz ? 0f : d * 0.9f); poly[5] = cy + sy * (horiz ? d * 0.9f : 0f);
            c.drawPoly(poly, 3, p);
        }
        c.restore();
    }

    private void circleShape(Draw2D c, Shape s, int col) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(dark(col, 0.55f));
        c.drawCircle(s.cx, s.cy, s.r + 1.6f, p);
        p.setColor(col);
        c.drawCircle(s.cx, s.cy, s.r, p);
        if (detail && s.r > 4f) {                        // December update: a rounded look, shaded below and lit from above
            p.setColor(alpha(0xFF000000, 0.13f)); c.drawCircle(s.cx + s.r * 0.12f, s.cy + s.r * 0.14f, s.r * 0.84f, p);
            p.setColor(col); c.drawCircle(s.cx - s.r * 0.06f, s.cy - s.r * 0.08f, s.r * 0.74f, p);
            p.setColor(alpha(0xFFffffff, 0.22f)); c.drawCircle(s.cx - s.r * 0.35f, s.cy - s.r * 0.38f, s.r * 0.22f, p);
        }
    }

    /** Draws something in the local frame of a shape / body (x along the body axis). */
    private void local(Draw2D c, float x, float y, float angle) {
        c.save();
        c.translate(x, y);
        c.rotate((float) Math.toDegrees(angle));
    }

    // ----------------------------------------------------------------------------------- props ----

    private void drawProp(Draw2D c, Prop q, World w) {
        RB m = q.main();
        int col = tint(q, q.color, q.flash);
        switch (q.type) {
            case Items.CRATE: case Items.BIGCRATE: {
                Shape s = m.shapes.get(0);
                float hw = s.hl, hh = s.hh;
                local(c, m.x, m.y, m.a);
                orect(c, -hw, -hh, hw, hh, 2f, col);
                // planks with a dark frame and a diagonal brace
                p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.BUTT);
                int seam = dark(col, 0.35f);
                p.setColor(seam); p.setStrokeWidth(1.4f);
                int planks = q.type == Items.BIGCRATE ? 5 : 3;
                for (int i = 1; i < planks; i++) { float y = -hh + i * 2f * hh / planks; c.drawLine(-hw + 3f, y, hw - 3f, y, p); }
                float fw = hw * 0.16f;
                p.setStyle(Paint.Style.FILL); p.setColor(dark(col, 0.18f));
                rf.set(-hw, -hh, hw, -hh + fw); c.drawRect(rf, p); rf.set(-hw, hh - fw, hw, hh); c.drawRect(rf, p);
                rf.set(-hw, -hh, -hw + fw, hh); c.drawRect(rf, p); rf.set(hw - fw, -hh, hw, hh); c.drawRect(rf, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(fw * 0.9f); p.setColor(dark(col, 0.1f));
                c.drawLine(-hw + fw, hh - fw, hw - fw, -hh + fw, p);
                p.setStrokeWidth(1.2f); p.setColor(seam);
                c.drawLine(-hw + fw, -hh + fw, hw - fw, -hh + fw, p); c.drawLine(-hw + fw, hh - fw, hw - fw, hh - fw, p);
                if (detail) {
                    // wood grain: wavy lines along each plank and a knot or two
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.9f); p.setColor(alpha(dark(col, 0.3f), 0.55f));
                    for (int i = 0; i < planks; i++) {
                        float y0 = -hh + (i + 0.5f) * 2f * hh / planks;
                        int h = q.id * 97 + i * 31;
                        for (int g = -1; g <= 1; g += 2) {
                            float yy = y0 + g * hh / planks * 0.35f, ph = (h % 7) * 0.9f;
                            float px = -hw + fw, py = yy;
                            for (float x = -hw + fw + 8f; x <= hw - fw; x += 8f) { float y = yy + (float) Math.sin(x * 0.11f + ph) * 1.1f; c.drawLine(px, py, x, y, p); px = x; py = y; }
                        }
                        if ((h & 3) == 0) { p.setStyle(Paint.Style.FILL); p.setColor(alpha(dark(col, 0.45f), 0.7f)); rf.set(-hw * 0.3f + (h % 5) * 6f, y0 - 1.6f, -hw * 0.3f + (h % 5) * 6f + 5f, y0 + 1.6f); c.drawOval(rf, p); p.setStyle(Paint.Style.STROKE); p.setColor(alpha(dark(col, 0.3f), 0.55f)); }
                    }
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFF6f7177);
                    for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) c.drawCircle(sx * (hw - fw * 0.5f), sy * (hh - fw * 0.5f), 1.6f, p);
                    p.setColor(alpha(0xFFffffff, 0.14f)); rf.set(-hw + 2f, -hh + 2f, hw - 2f, -hh + fw * 0.6f); c.drawRect(rf, p);
                }
                p.setStrokeCap(Paint.Cap.ROUND);
                c.restore();
                break;
            }
            case Items.PLANK: {
                Shape s = m.shapes.get(0);
                float hw = s.hl, hh = s.hh;
                local(c, m.x, m.y, m.a);
                orect(c, -hw, -hh, hw, hh, 2f, col);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.1f); p.setColor(alpha(dark(col, 0.4f), 0.8f));
                for (float x = -hw + 14f; x < hw - 6f; x += 46f) { c.drawLine(x, -hh + 3f, x + 22f, -hh + 4.5f, p); c.drawLine(x + 10f, hh - 3f, x + 34f, hh - 4f, p); }
                p.setStyle(Paint.Style.FILL); p.setColor(dark(col, 0.45f));
                c.drawCircle(-hw * 0.35f, 0f, 2f, p); c.drawCircle(hw * 0.55f, hh * 0.2f, 1.6f, p);
                p.setColor(0xFF6f7177); c.drawCircle(-hw + 6f, 0f, 1.5f, p); c.drawCircle(hw - 6f, 0f, 1.5f, p);
                c.restore();
                break;
            }
            case Items.PLATFORM: {
                Shape s = m.shapes.get(0);
                float hw = s.hl, hh = s.hh;
                local(c, m.x, m.y, m.a);
                orect(c, -hw, -hh, hw, hh, 1.5f, col);
                p.setStyle(Paint.Style.FILL);
                // hazard stripes at both ends
                for (int e = -1; e <= 1; e += 2) for (int i = 0; i < 4; i++) {
                    float x0 = e < 0 ? -hw + i * 10f : hw - (i + 1) * 10f;
                    p.setColor((i & 1) == 0 ? 0xFFf2c200 : 0xFF222222);
                    poly[0] = x0; poly[1] = hh; poly[2] = x0 + 5f; poly[3] = -hh; poly[4] = x0 + 10f; poly[5] = -hh; poly[6] = x0 + 5f; poly[7] = hh;
                    c.drawPoly(poly, 4, p);
                }
                p.setColor(alpha(0xFFffffff, 0.2f)); rf.set(-hw + 40f, -hh + 1.5f, hw - 40f, -hh + 4f); c.drawRect(rf, p);
                p.setColor(dark(col, 0.4f)); for (float x = -hw + 52f; x < hw - 45f; x += 34f) c.drawCircle(x, 2f, 2f, p);
                c.restore();
                break;
            }
            case Items.STEEL: {
                Shape s = m.shapes.get(0);
                float hw = s.hl, hh = s.hh;
                local(c, m.x, m.y, m.a);
                // an I-beam section: web and two flanges
                orect(c, -hw, -hh, hw, hh, 1.5f, dark(col, 0.12f));
                p.setStyle(Paint.Style.FILL);
                p.setColor(col); rf.set(-hw, -hh, hw, -hh + hh * 0.38f); c.drawRect(rf, p); rf.set(-hw, hh - hh * 0.38f, hw, hh); c.drawRect(rf, p);
                p.setColor(light(col, 0.25f)); rf.set(-hw + 1f, -hh + 1f, hw - 1f, -hh + 3.5f); c.drawRect(rf, p);
                p.setColor(dark(col, 0.3f)); rf.set(-hw + 1f, hh - hh * 0.38f, hw - 1f, hh - hh * 0.38f + 2f); c.drawRect(rf, p);
                p.setColor(dark(col, 0.45f));
                for (float x = -hw + 8f; x < hw; x += 16f) { c.drawCircle(x, -hh + hh * 0.19f, 1.7f, p); c.drawCircle(x, hh - hh * 0.19f, 1.7f, p); }
                if (detail) {
                    // brushed metal
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.7f);
                    for (int i = 0; i < 6; i++) { float y = -hh * 0.5f + i * hh * 0.2f; p.setColor(alpha((i & 1) == 0 ? 0xFFffffff : 0xFF000000, 0.08f)); c.drawLine(-hw + 3f, y, hw - 3f, y, p); }
                    p.setStyle(Paint.Style.FILL);
                }
                c.restore();
                break;
            }
            case Items.BARREL: case Items.XBARREL: {
                Shape s = m.shapes.get(0);
                float hw = s.hl, hh = s.hh;
                local(c, m.x, m.y, m.a);
                orect(c, -hw, -hh, hw, hh, 5f, col);
                p.setStyle(Paint.Style.FILL);
                // cylinder shading
                p.setColor(dark(col, 0.25f)); rf.set(hw * 0.45f, -hh + 2f, hw - 1f, hh - 2f); c.drawRoundRect(rf, 4f, 4f, p);
                p.setColor(alpha(0xFFffffff, 0.22f)); rf.set(-hw * 0.6f, -hh + 3f, -hw * 0.3f, hh - 3f); c.drawRoundRect(rf, 3f, 3f, p);
                // ribs and lid
                p.setColor(dark(col, 0.45f));
                for (int i = -1; i <= 1; i += 2) { rf.set(-hw, i * hh * 0.45f - 2f, hw, i * hh * 0.45f + 2f); c.drawRect(rf, p); }
                rf.set(-hw * 0.85f, -hh - 2.5f, hw * 0.85f, -hh + 1f); c.drawRoundRect(rf, 2f, 2f, p);
                if (detail) {
                    // chipped paint and rust patches
                    for (int i = 0; i < 4; i++) {
                        int h = q.id * 131 + i * 53;
                        float rx = -hw * 0.7f + (h % 11) / 10f * hw * 1.4f, ry = -hh * 0.8f + ((h / 11) % 13) / 12f * hh * 1.6f;
                        p.setColor(alpha(0xFF7a4a24, 0.35f)); c.drawCircle(rx, ry, 2.2f + (h % 3), p);
                        p.setColor(alpha(0xFF3a2414, 0.3f)); c.drawCircle(rx + 0.8f, ry + 0.6f, 1f + (h % 2), p);
                    }
                    p.setColor(alpha(0xFF6a3a1a, 0.35f)); rf.set(-hw + 1f, hh - 6f, hw - 1f, hh - 1f); c.drawRect(rf, p);
                }
                if (q.type == Items.XBARREL) {
                    // hazard diamond with a flame
                    p.setColor(0xFFffd23f);
                    poly[0] = 0; poly[1] = -9f; poly[2] = 9f; poly[3] = 0; poly[4] = 0; poly[5] = 9f; poly[6] = -9f; poly[7] = 0;
                    c.drawPoly(poly, 4, p);
                    p.setColor(0xFF1b1b1b);
                    poly[0] = -3.5f; poly[1] = 4f; poly[2] = 3.5f; poly[3] = 4f; poly[4] = 0.5f; poly[5] = -5f; c.drawPoly(poly, 3, p);
                } else {
                    p.setColor(alpha(0xFFffffff, 0.75f)); rf.set(-hw * 0.5f, -3.5f, hw * 0.5f, 3.5f); c.drawRect(rf, p);
                }
                c.restore();
                break;
            }
            case Items.TNT: {
                Shape s = m.shapes.get(0);
                float hw = s.hl, hh = s.hh;
                local(c, m.x, m.y, m.a);
                // three sticks taped together with a timer
                float sw = hw * 2f / 3f;
                for (int i = 0; i < 3; i++) {
                    float x0 = -hw + i * sw;
                    orect(c, x0 + 0.5f, -hh, x0 + sw - 0.5f, hh, sw * 0.45f, i == 1 ? light(col, 0.06f) : col);
                    p.setStyle(Paint.Style.FILL); p.setColor(alpha(0xFFffffff, 0.2f)); rf.set(x0 + sw * 0.2f, -hh + 3f, x0 + sw * 0.4f, hh - 3f); c.drawRoundRect(rf, 2f, 2f, p);
                }
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF3a3a3a); rf.set(-hw - 1f, -hh * 0.3f, hw + 1f, hh * 0.15f); c.drawRect(rf, p);
                p.setColor(0xFF15171b); rf.set(-hw * 0.45f, -hh * 0.25f, hw * 0.45f, hh * 0.1f); c.drawRoundRect(rf, 2f, 2f, p);
                boolean blink = q.fuse >= 0f ? ((int) (time * 8f) & 1) == 0 : true;
                p.setColor(blink ? 0xFFff3b30 : 0xFF5a1a16);
                c.emissive(blink && q.fuse >= 0f);
                label(c, "TNT", hh * 0.42f);
                c.emissive(false);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f); p.setColor(0xFFe9e0c9);
                c.drawLine(0f, -hh, 3f, -hh - 7f, p); c.drawLine(3f, -hh - 7f, -1f, -hh - 11f, p);
                c.restore();
                break;
            }
            case Items.BALL: case Items.BALLOON: case Items.BOWLING: case Items.MELON: {
                Shape s = m.shapes.get(0);
                circleShape(c, s, col);
                p.setStyle(Paint.Style.FILL);
                // shade below, shine above
                p.setColor(alpha(0xFF000000, 0.18f)); c.drawCircle(s.cx + s.r * 0.15f, s.cy + s.r * 0.18f, s.r * 0.82f, p);
                p.setColor(col); c.drawCircle(s.cx - s.r * 0.08f, s.cy - s.r * 0.1f, s.r * 0.8f, p);
                p.setColor(alpha(0xFFffffff, 0.4f));
                c.drawCircle(s.cx - s.r * 0.38f, s.cy - s.r * 0.4f, s.r * 0.22f, p);
                local(c, m.x, m.y, m.a);
                if (q.type == Items.BOWLING) {
                    p.setColor(0xFF05070f);
                    c.drawCircle(-4, -6, 2.4f, p); c.drawCircle(4, -7, 2.4f, p); c.drawCircle(0, -1, 2.4f, p);
                } else if (q.type == Items.MELON) {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xFF2a6e29);
                    for (int i = -1; i <= 1; i++) c.drawLine(i * 8f, -s.r + 3, i * 11f, s.r - 3, p);
                    p.setStrokeWidth(2f); p.setColor(0xFF6b4a23); c.drawLine(0, -s.r, 2f, -s.r - 5f, p);
                } else if (q.type == Items.BALL) {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(0xFFf4f4f4);
                    rf.set(-s.r + 2, -s.r * 0.35f, s.r - 2, s.r * 0.35f); c.drawArc(rf, 0f, 180f, false, p);
                    c.drawLine(0, -s.r + 2, 0, s.r - 2, p);
                }
                c.restore();
                if (q.type == Items.BALLOON) {
                    p.setStyle(Paint.Style.FILL); p.setColor(dark(col, 0.3f));
                    poly[0] = s.cx - 3f; poly[1] = s.cy + s.r + 4f; poly[2] = s.cx + 3f; poly[3] = s.cy + s.r + 4f; poly[4] = s.cx; poly[5] = s.cy + s.r - 1f; c.drawPoly(poly, 3, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f); p.setColor(0xCC333333);
                    c.drawLine(s.cx, s.cy + s.r + 4f, s.cx + (float) Math.sin(time * 2f + q.id) * 6f, s.cy + s.r + 40f, p);
                }
                break;
            }
            case Items.WHEEL: case Items.MOTOR: {
                Shape s = m.shapes.get(0);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF111215); c.drawCircle(s.cx, s.cy, s.r + 1.4f, p);
                p.setColor(0xFF24262b); c.drawCircle(s.cx, s.cy, s.r, p);
                local(c, m.x, m.y, m.a);
                p.setColor(0xFF34373e);
                for (int i = 0; i < 12; i++) { float a = i * 0.5236f; c.drawCircle((float) Math.cos(a) * (s.r - 2.5f), (float) Math.sin(a) * (s.r - 2.5f), 2.4f, p); }
                int hub = q.motorized ? 0xFFf2b134 : 0xFFb3bac3;
                p.setColor(dark(hub, 0.5f)); c.drawCircle(0, 0, s.r * 0.6f, p);
                p.setColor(hub); c.drawCircle(0, 0, s.r * 0.52f, p);
                p.setColor(dark(hub, 0.35f));
                for (int i = 0; i < 5; i++) { float a = i * 1.2566f; c.drawCircle((float) Math.cos(a) * s.r * 0.33f, (float) Math.sin(a) * s.r * 0.33f, s.r * 0.08f, p); }
                p.setColor(light(hub, 0.3f)); c.drawCircle(0, 0, s.r * 0.16f, p);
                if (q.motorized) { p.setColor(0xFF2b2b30); rf.set(-s.r * 0.14f, -s.r * 0.14f, s.r * 0.14f, s.r * 0.14f); c.drawRect(rf, p); }
                c.restore();
                p.setColor(alpha(0xFFffffff, 0.1f)); c.drawCircle(s.cx - s.r * 0.3f, s.cy - s.r * 0.3f, s.r * 0.5f, p);
                break;
            }
            case Items.GRENADE: {
                Shape s = m.shapes.get(0);
                local(c, m.x, m.y, m.a);
                float r = s.r;
                p.setStyle(Paint.Style.FILL);
                p.setColor(dark(col, 0.6f)); rf.set(-r - 1.3f, -r * 1.15f - 1.3f, r + 1.3f, r * 1.15f + 1.3f); c.drawOval(rf, p);
                p.setColor(col); rf.set(-r, -r * 1.15f, r, r * 1.15f); c.drawOval(rf, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1f); p.setColor(dark(col, 0.4f));
                c.drawLine(-r, 0, r, 0, p); c.drawLine(0, -r * 1.1f, 0, r * 1.1f, p);
                c.drawLine(-r * 0.8f, -r * 0.55f, r * 0.8f, -r * 0.55f, p); c.drawLine(-r * 0.8f, r * 0.55f, r * 0.8f, r * 0.55f, p);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF8c9096); rf.set(-r * 0.45f, -r * 1.55f, r * 0.45f, -r * 1.05f); c.drawRect(rf, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f); p.setColor(0xFFb9bcc2);
                c.drawLine(r * 0.3f, -r * 1.4f, r * 1.2f, -r * 0.3f, p);
                if (q.fuse < 0f) { p.setStrokeWidth(1.2f); p.setColor(0xFFd8b23a); c.drawCircle(-r * 0.8f, -r * 1.5f, r * 0.35f, p); }
                c.restore();
                break;
            }
            case Items.DYNAMITE: {
                local(c, m.x, m.y, m.a);
                p.setStyle(Paint.Style.FILL);
                for (int i = -1; i <= 1; i++) { p.setColor(dark(col, 0.55f)); rf.set(-18f, i * 7f - 4.4f, 18f, i * 7f + 4.4f); c.drawRoundRect(rf, 3, 3, p); p.setColor(col); rf.set(-17f, i * 7f - 3.2f, 17f, i * 7f + 3.2f); c.drawRoundRect(rf, 3, 3, p); p.setColor(alpha(0xFFffffff, 0.22f)); rf.set(-15f, i * 7f - 2.6f, 15f, i * 7f - 1.2f); c.drawRect(rf, p); }
                p.setColor(0xFF3a3a3a); rf.set(-6f, -11f, 0f, 11f); c.drawRect(rf, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(0xFFe9e0c9);
                c.drawLine(16f, -2f, 22f, -8f, p); c.drawLine(22f, -8f, 24f, -14f, p);
                c.restore();
                break;
            }
            case Items.C4: {
                Shape s = m.shapes.get(0);
                float hw = s.hl, hh = s.hh;
                local(c, m.x, m.y, m.a);
                orect(c, -hw, -hh, hw, hh, 2f, col);
                p.setStyle(Paint.Style.FILL);
                p.setColor(dark(col, 0.2f)); rf.set(-hw + 2f, -hh + 2f, -hw * 0.1f, hh - 2f); c.drawRect(rf, p);
                p.setColor(0xFF15171b); rf.set(hw * 0.05f, -hh + 2f, hw - 2f, hh * 0.25f); c.drawRect(rf, p);
                boolean on = ((int) (time * 2.5f) & 1) == 0;
                p.setColor(on ? 0xFFff3b30 : 0xFF5a1a16);
                c.emissive(on);
                c.drawCircle(hw * 0.5f, -hh * 0.35f, 1.8f, p);
                c.emissive(false);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f);
                p.setColor(0xFFd33a2c); c.drawLine(-hw * 0.6f, -hh, -hw * 0.9f, -hh - 5f, p);
                p.setColor(0xFF3a7bd5); c.drawLine(-hw * 0.3f, -hh, -hw * 0.1f, -hh - 5f, p);
                c.restore();
                if (on) c.light(m.x, m.y - 4f, 60f, 0xFFff3b30, 0.6f);
                break;
            }
            case Items.KNIFE: case Items.SWORD: {
                boolean sw = q.type == Items.SWORD;
                local(c, m.x, m.y, m.a);
                float bl0 = sw ? -32f : -10f, bl1 = sw ? 64f : 24f, bw = sw ? 3.6f : 3.4f;
                // blade: a tapered polygon with an edge shine
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF6b7380);
                poly[0] = bl0; poly[1] = -bw - 1.2f; poly[2] = bl1 - bw * 2.5f; poly[3] = -bw - 1.2f; poly[4] = bl1 + 1.5f; poly[5] = 0f; poly[6] = bl1 - bw * 2.5f; poly[7] = bw + 1.2f; poly[8] = bl0; poly[9] = bw + 1.2f;
                c.drawPoly(poly, 5, p);
                p.setColor(0xFFdfe4ea);
                poly[0] = bl0; poly[1] = -bw; poly[2] = bl1 - bw * 2.5f; poly[3] = -bw; poly[4] = bl1; poly[5] = 0f; poly[6] = bl1 - bw * 2.5f; poly[7] = bw; poly[8] = bl0; poly[9] = bw;
                c.drawPoly(poly, 5, p);
                p.setColor(0xFFf7f9fc); rf.set(bl0 + 2f, -bw, bl1 - bw * 3f, -bw * 0.35f); c.drawRect(rf, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1f); p.setColor(0xFFa9b0ba); c.drawLine(bl0 + 2f, 0.5f, bl1 - bw * 3f, 0.5f, p);
                if (q.wear > 0.02f && gore) {
                    // blood V6: the blade is wet with blood from the tip back, and drips
                    float len = (bl1 - bl0) * Math.min(1f, q.wear * 1.6f);
                    p.setStyle(Paint.Style.FILL); p.setColor(alpha(0xFF8e0f18, 0.55f + 0.35f * Math.min(1f, q.wear)));
                    poly[0] = bl1 - len; poly[1] = -bw; poly[2] = bl1 - bw * 2.5f; poly[3] = -bw; poly[4] = bl1; poly[5] = 0f; poly[6] = bl1 - bw * 2.5f; poly[7] = bw; poly[8] = bl1 - len; poly[9] = bw;
                    c.drawPoly(poly, 5, p);
                    p.setColor(alpha(0xFF5e0a0f, 0.7f)); c.drawCircle(bl1 - len * 0.5f, bw * 0.4f, bw * 0.5f, p);
                    p.setStyle(Paint.Style.STROKE);
                }
                // guard, handle and pommel
                float gx = bl0 - 1.5f, hl0 = sw ? -52f : -22f;
                orect(c, gx - 2.5f, sw ? -9f : -6f, gx + 1f, sw ? 9f : 6f, 1.2f, sw ? 0xFFc9a23a : 0xFF3a3d44);
                orect(c, hl0, -3.4f, gx - 2.5f, 3.4f, 2.5f, 0xFF5b3a1e);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1f); p.setColor(0xFF3a2410);
                for (float x = hl0 + 3f; x < gx - 3f; x += 3.5f) c.drawLine(x, -3f, x + 1.5f, 3f, p);
                if (sw) { p.setStyle(Paint.Style.FILL); p.setColor(0xFF8a6d1f); c.drawCircle(hl0 - 2f, 0, 3.6f, p); p.setColor(0xFFc9a23a); c.drawCircle(hl0 - 2f, 0, 2.6f, p); }
                c.restore();
                break;
            }
            case Items.THRUSTER: {
                Shape s = m.shapes.get(0);
                float hw = s.hl, hh = s.hh;
                local(c, m.x, m.y, m.a);
                orect(c, -hw, -hh, hw, hh, hw * 0.7f, col);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFffffff, 0.3f)); rf.set(-hw * 0.6f, -hh + 3f, -hw * 0.2f, hh - 3f); c.drawRoundRect(rf, 2f, 2f, p);
                p.setColor(0xFFd33a2c); rf.set(-hw, -hh * 0.55f, hw, -hh * 0.3f); c.drawRect(rf, p);
                // nose cone and nozzle
                p.setColor(0xFFd33a2c); poly[0] = -hw; poly[1] = -hh + 1f; poly[2] = hw; poly[3] = -hh + 1f; poly[4] = 0; poly[5] = -hh - hw * 1.3f; c.drawPoly(poly, 3, p);
                p.setColor(0xFF3a3f48); poly[0] = -hw * 0.6f; poly[1] = hh; poly[2] = hw * 0.6f; poly[3] = hh; poly[4] = hw * 1.05f; poly[5] = hh + 8f; poly[6] = -hw * 1.05f; poly[7] = hh + 8f; c.drawPoly(poly, 4, p);
                p.setColor(q.thrust ? 0xFF6dff8a : 0xFF555b66); c.drawCircle(0, hh * 0.25f, 2.4f, p);
                if (q.thrust) { c.emissive(true); p.setColor(0xFFffe27a); poly[0] = -5; poly[1] = hh + 8; poly[2] = 5; poly[3] = hh + 8; poly[4] = 0; poly[5] = hh + 24 + (float) Math.sin(time * 50f) * 5f; c.drawPoly(poly, 3, p); c.emissive(false); }
                c.restore();
                break;
            }
            case Items.GUN_PISTOL: case Items.GUN_RIFLE: case Items.GUN_MG: {
                local(c, m.x, m.y, m.a);
                if (Math.cos(m.a) < 0) c.scale(1f, -1f);        // pointing left: keep the grip underneath, never upside down
                drawGun(c, (int) q.param, q.hw, q.firing, q.dead ? 0 : 1);
                c.restore();
                break;
            }
            case Items.BLOCK: case Items.GLASS: drawBlock(c, q, col); break;
            case Items.DOG: case Items.PIG: case Items.RAT: drawAnimal(c, q, col); break;
            case Items.POOP: drawPoop(c, q, col); break;
            case Items.FRIDGE: drawFridge(c, q); break;
            case Items.SAW: case Items.SPIKES: case Items.FAN: case Items.CRUSHER: case Items.TESLA: case Items.RUSTBAR: drawMachine(c, q); break;
            case Items.BAT: case Items.HAMMER: drawBlunt(c, q, col); break;
            case Items.LANDMINE: drawMine(c, q); break;
            case Items.GUILLOTINE: drawGuillotine(c, q); break;
            case Items.FLAMEJET: drawFlamejet(c, q); break;
            case Items.LASER: drawLaser(c, q); break;
            case Items.TURRET: drawTurret(c, q); break;
            case Items.DRONE: drawDrone(c, q); break;
            case Items.ROPE_ITEM: {
                for (RB b : q.bodies) for (Shape s : b.shapes) capsuleShape(c, s, 0xFFc9a066);
                break;
            }
            default: for (RB b : q.bodies) for (Shape s : b.shapes) { if (s.type == Shape.CIRCLE) circleShape(c, s, col); else if (s.type == Shape.BOX) boxShape(c, s, col, true); else capsuleShape(c, s, col); }
        }
        if (q.ncr > 0 && q.type != Items.BLOCK && q.type != Items.GLASS && detail) cracks(c, q);
        if (m.frozen && !Items.isTrap(q.type) && !q.isStruct && !q.rubble) pin(c, m.x, m.y);
    }

    /** The flood: a translucent body of water with a wavy surface, in front of everything that is in it. */
    private void drawWater(Draw2D c, World w, float x0, float x1) {
        float top = w.waterY, bot = w.sim.floorY + 8f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF2f7fbf, 0.38f));
        c.drawRect(x0 - 40f, top + 6f, x1 + 40f, bot, p);
        p.setColor(alpha(0xFF0f3f73, 0.22f));
        c.drawRect(x0 - 40f, Math.min(bot - 2f, top + 90f), x1 + 40f, bot, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setColor(alpha(0xFFd8f0ff, 0.75f));
        float step = 40f, px = x0 - 40f;
        float py = top + (float) Math.sin(px * 0.03f + time * 2.2f) * 3.5f;
        for (float x = px + step; x <= x1 + 40f; x += step) {
            float y = top + (float) Math.sin(x * 0.03f + time * 2.2f) * 3.5f;
            c.drawLine(px, py, x, y, p);
            px = x; py = y;
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** The storm: the scene darkens and the rain comes down slanted. */
    private void drawStorm(Draw2D c, float k, float x0, float x1, float y0, float y1) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF0a1020, 0.4f * k));
        c.drawRect(x0 - 50f, y0 - 50f, x1 + 50f, y1 + 50f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f);
        p.setColor(alpha(0xFFbcd6ff, 0.5f * k));
        float vw = x1 - x0, vh = y1 - y0;
        for (int i = 0; i < 170; i++) {
            double h1 = Math.sin(i * 12.9898) * 43758.5453, h2 = Math.sin(i * 78.233) * 12345.678;
            float rx = x0 + (float) (h1 - Math.floor(h1)) * vw;
            float ry = y0 + (float) ((h2 - Math.floor(h2)) + time * 1.6f) % 1f * vh;
            c.drawLine(rx, ry, rx - 12f, ry + 34f, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void limbLine(Draw2D c, float x0, float y0, float x1, float y1, float wdt, int col) {
        p.setStyle(Paint.Style.STROKE);
        p.setColor(dark(col, 0.6f)); p.setStrokeWidth(wdt + 2.2f); c.drawLine(x0, y0, x1, y1, p);
        p.setColor(col); p.setStrokeWidth(wdt); c.drawLine(x0, y0, x1, y1, p);
    }

    /** Dogs, pigs and rats, drawn in the body frame and mirrored to face their head. */
    private void drawAnimal(Draw2D c, Prop q, int col) {
        RB m = q.main();
        float[] d = q.dims();
        float hw = d[0], hh = d[1], hr = d[2], hx = Math.abs(d[3]), hy = d[4], leg = d[5], fr = d[6];
        int k = q.type - Items.DOG;
        local(c, m.x, m.y, m.a);
        c.scale(q.face, 1f);
        float ph = q.legPhase, sw = q.dead ? 0f : (float) Math.sin(ph) * leg * 0.5f, sw2 = q.dead ? 0f : (float) Math.sin(ph + Math.PI) * leg * 0.5f;
        float lift = q.dead ? 0f : Math.max(0f, (float) -Math.cos(ph)) * leg * 0.25f, lift2 = q.dead ? 0f : Math.max(0f, (float) Math.cos(ph)) * leg * 0.25f;
        float lw = k == Fauna.PIG ? fr * 1.9f : (k == Fauna.RAT ? fr * 1.1f : fr * 1.5f);
        float fy = hh + leg - fr;
        int back = dark(col, 0.22f);
        // far legs
        limbLine(c, hw * 0.62f, hh * 0.5f, hw * 0.72f + sw2, fy - lift2, lw, back);
        limbLine(c, -hw * 0.62f, hh * 0.5f, -hw * 0.72f + sw, fy - lift, lw, back);
        // tail
        float wag = q.dead ? 0f : (float) Math.sin(time * (q.mood.equals("Comiendo") ? 14f : 6f)) * 5f;
        p.setStyle(Paint.Style.STROKE);
        if (k == Fauna.DOG) { limbLine(c, -hw, -hh * 0.4f, -hw - 10f, -hh - 9f + wag, 3.2f, col); }
        else if (k == Fauna.PIG) {
            p.setColor(dark(col, 0.25f)); p.setStrokeWidth(2.4f);
            rf.set(-hw - 9f, -hh * 0.6f - 4f, -hw - 1f, -hh * 0.6f + 4f); c.drawArc(rf, 0f, 300f, false, p);
        } else {
            p.setColor(0xFFd9a3a8); p.setStrokeWidth(1.6f);
            c.drawLine(-hw, 0f, -hw - 9f, hh * 0.8f + wag * 0.3f, p); c.drawLine(-hw - 9f, hh * 0.8f + wag * 0.3f, -hw - 20f, hh * 0.4f, p);
        }
        // body
        p.setStyle(Paint.Style.FILL);
        float rr = hh * 0.85f;
        p.setColor(dark(col, 0.6f)); rf.set(-hw - 1.4f, -hh - 1.4f, hw + 1.4f, hh + 1.4f); c.drawRoundRect(rf, rr, rr, p);
        p.setColor(col); rf.set(-hw, -hh, hw, hh); c.drawRoundRect(rf, rr, rr, p);
        if (detail) {
            p.setColor(light(col, 0.18f)); rf.set(-hw * 0.8f, hh * 0.25f, hw * 0.8f, hh); c.drawRoundRect(rf, rr * 0.6f, rr * 0.6f, p);
            p.setColor(alpha(0xFFffffff, 0.16f)); rf.set(-hw * 0.7f, -hh * 0.85f, hw * 0.6f, -hh * 0.45f); c.drawRoundRect(rf, rr * 0.4f, rr * 0.4f, p);
            if (k == Fauna.DOG) { p.setColor(dark(col, 0.3f)); c.drawCircle(-hw * 0.3f, -hh * 0.2f, hh * 0.55f, p); }
        }
        // near legs
        limbLine(c, hw * 0.72f, hh * 0.5f, hw * 0.72f + sw, fy - lift, lw, col);
        limbLine(c, -hw * 0.72f, hh * 0.5f, -hw * 0.72f + sw2, fy - lift2, lw, col);
        // head
        p.setStyle(Paint.Style.FILL);
        float bob = q.eatT > 0f ? (float) Math.abs(Math.sin(time * 16f)) * 2.5f : 0f;
        float cy = hy + bob;
        if (k == Fauna.PIG) {
            p.setColor(dark(col, 0.25f)); poly[0] = hx - hr * 0.5f; poly[1] = cy - hr * 0.6f; poly[2] = hx - hr * 0.1f; poly[3] = cy - hr * 1.35f; poly[4] = hx + hr * 0.25f; poly[5] = cy - hr * 0.7f; c.drawPoly(poly, 3, p);
        } else if (k == Fauna.RAT) {
            p.setColor(0xFFd9a3a8); c.drawCircle(hx - hr * 0.3f, cy - hr * 0.95f, hr * 0.62f, p);
        }
        p.setColor(dark(col, 0.6f)); c.drawCircle(hx, cy, hr + 1.4f, p);
        p.setColor(col); c.drawCircle(hx, cy, hr, p);
        if (k == Fauna.DOG) {
            p.setColor(dark(col, 0.6f)); rf.set(hx + hr * 0.3f, cy - hr * 0.1f - 1.4f, hx + hr * 1.55f + 1.4f, cy + hr * 0.6f + 1.4f); c.drawRoundRect(rf, hr * 0.3f, hr * 0.3f, p);
            p.setColor(light(col, 0.12f)); rf.set(hx + hr * 0.3f, cy - hr * 0.1f, hx + hr * 1.55f, cy + hr * 0.6f); c.drawRoundRect(rf, hr * 0.3f, hr * 0.3f, p);
            p.setColor(0xFF1b1b1b); c.drawCircle(hx + hr * 1.5f, cy + hr * 0.05f, hr * 0.22f, p);
            p.setColor(dark(col, 0.35f)); rf.set(hx - hr * 0.75f, cy - hr * 0.9f, hx - hr * 0.1f, cy + hr * 0.5f); c.drawRoundRect(rf, hr * 0.3f, hr * 0.3f, p);
        } else if (k == Fauna.PIG) {
            p.setColor(dark(col, 0.12f)); rf.set(hx + hr * 0.55f, cy - hr * 0.3f, hx + hr * 1.3f, cy + hr * 0.5f); c.drawRoundRect(rf, hr * 0.25f, hr * 0.25f, p);
            p.setColor(dark(col, 0.45f)); c.drawCircle(hx + hr * 1.05f, cy, hr * 0.1f, p); c.drawCircle(hx + hr * 1.05f, cy + hr * 0.25f, hr * 0.1f, p);
        } else {
            p.setColor(col); poly[0] = hx + hr * 0.6f; poly[1] = cy - hr * 0.55f; poly[2] = hx + hr * 2.0f; poly[3] = cy + hr * 0.15f; poly[4] = hx + hr * 0.6f; poly[5] = cy + hr * 0.75f; c.drawPoly(poly, 3, p);
            p.setColor(0xFFd9a3a8); c.drawCircle(hx + hr * 1.95f, cy + hr * 0.12f, hr * 0.22f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f); p.setColor(0x99222222);
            c.drawLine(hx + hr * 1.5f, cy, hx + hr * 2.6f, cy - hr * 0.3f, p); c.drawLine(hx + hr * 1.5f, cy + hr * 0.2f, hx + hr * 2.6f, cy + hr * 0.4f, p);
            p.setStyle(Paint.Style.FILL);
        }
        // eye and mouth
        float ex = hx + hr * 0.35f, ey = cy - hr * 0.3f;
        if (q.dead) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f); p.setColor(0xFF1b1b1b);
            float e = hr * 0.18f; c.drawLine(ex - e, ey - e, ex + e, ey + e, p); c.drawLine(ex - e, ey + e, ex + e, ey - e, p);
        } else {
            p.setColor(0xFF1b1b1b); c.drawCircle(ex, ey, Math.max(1.2f, hr * 0.15f), p);
            if (q.eatT > 0f && ((int) (time * 8f) & 1) == 0) {
                p.setColor(0xFF7d1a1a); c.drawCircle(hx + hr * (k == Fauna.RAT ? 1.4f : 1.1f), cy + hr * 0.6f, hr * 0.25f, p);
            }
        }
        c.restore();
    }

    /** Saw, spikes, fan, crusher and Tesla coil. */
    private void drawMachine(Draw2D c, Prop q) {
        RB m = q.main();
        p.setStyle(Paint.Style.FILL);
        switch (q.type) {
            case Items.SAW: {
                RB st = q.bodies.get(0), bl = q.bodies.get(1);
                local(c, st.x, st.y, st.a);
                orect(c, -16f, -28f, 16f, 28f, 3f, 0xFF3a4048);
                p.setColor(0xFFf2c200); rf.set(-16f, 14f, 16f, 22f); c.drawRect(rf, p);
                p.setColor(0xFF222222); for (int i = 0; i < 4; i++) { poly[0] = -16f + i * 8f; poly[1] = 22f; poly[2] = -12f + i * 8f; poly[3] = 14f; poly[4] = -8f + i * 8f; poly[5] = 14f; poly[6] = -12f + i * 8f; poly[7] = 22f; c.drawPoly(poly, 4, p); }
                p.setColor(q.on ? 0xFF6dff8a : 0xFFe0463c); c.drawCircle(0, 0, 3.5f, p);
                c.restore();
                float r = q.param;
                local(c, bl.x, bl.y, bl.a);
                // toothed disc
                p.setColor(0xFF4a5059);
                int teeth = 18;
                for (int i = 0; i < teeth; i++) {
                    float a0 = i * 6.2832f / teeth, a1 = a0 + 6.2832f / teeth * 0.55f;
                    poly[0] = (float) Math.cos(a0) * (r - 3f); poly[1] = (float) Math.sin(a0) * (r - 3f);
                    poly[2] = (float) Math.cos(a1) * (r + 4f); poly[3] = (float) Math.sin(a1) * (r + 4f);
                    poly[4] = (float) Math.cos(a1) * (r - 3f); poly[5] = (float) Math.sin(a1) * (r - 3f);
                    c.drawPoly(poly, 3, p);
                }
                p.setColor(0xFF6f7782); c.drawCircle(0, 0, r - 1f, p);
                p.setColor(0xFFc9ced6); c.drawCircle(0, 0, r - 3f, p);
                p.setColor(0xFFa9b0ba); c.drawCircle(0, 0, r * 0.62f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f); p.setColor(0x66ffffff);
                for (int i = 0; i < 3; i++) { float a = i * 2.094f; c.drawLine((float) Math.cos(a) * r * 0.25f, (float) Math.sin(a) * r * 0.25f, (float) Math.cos(a) * r * 0.85f, (float) Math.sin(a) * r * 0.85f, p); }
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF3a4048); c.drawCircle(0, 0, r * 0.18f, p);
                c.restore();
                if (q.on) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(0x33ffffff); c.drawCircle(bl.x, bl.y, r + 1f, p); p.setStyle(Paint.Style.FILL); }
                break;
            }
            case Items.RUSTBAR: {
                Shape s = m.shapes.get(0);
                local(c, m.x, m.y, m.a);
                float hw = s.hl, hh = s.hh;
                // base plate, the corroded bar with streaks, flaking blotches and orange drips
                orect(c, -hw * 2.4f, hh - 6f, hw * 2.4f, hh + 5f, 2f, 0xFF4a4f57);
                orect(c, -hw, -hh, hw, hh, 2f, 0xFF8a4a1f);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFb5651d); rf.set(-hw + 1.5f, -hh + 2f, -hw * 0.2f, hh - 3f); c.drawRect(rf, p);
                p.setColor(alpha(0xFF3a1a08, 0.6f)); rf.set(hw * 0.3f, -hh + 4f, hw - 1f, hh - 4f); c.drawRect(rf, p);
                for (int i = 0; i < 9; i++) {
                    int h = (q.id * 71 + i * 37) * 2654435;
                    float by = -hh + 6f + ((h >>> 9) & 255) / 255f * (hh * 2f - 12f), br = 2f + ((h >>> 3) & 7) * 0.5f;
                    p.setColor(alpha(i % 3 == 0 ? 0xFF3a1a08 : (i % 3 == 1 ? 0xFFd98a3a : 0xFF6a2a0c), 0.8f));
                    c.drawCircle(((h >>> 17) & 7) / 7f * hw * 1.2f - hw * 0.6f, by, br, p);
                }
                p.setColor(0xFFd9a45a);
                rf.set(-hw, -hh, hw, -hh + 5f); c.drawRoundRect(rf, 2f, 2f, p);
                if (detail) {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f); p.setColor(alpha(0xFFd98a3a, 0.7f));
                    for (int i = 0; i < 3; i++) { float dx = -hw * 0.6f + i * hw * 0.6f, ph = (time * 0.6f + i * 0.33f) % 1f; c.drawLine(dx, hh - 8f - ph * 40f, dx, hh - 4f - ph * 40f, p); }
                    p.setStyle(Paint.Style.FILL);
                }
                c.restore();
                if (q.on) c.light(m.x, m.y - hh * 0.2f, 110f, 0xFFff8a2a, 0.35f);
                break;
            }
            case Items.SPIKES: {
                Shape s = m.shapes.get(0);
                local(c, m.x, m.y, m.a);
                float hw = s.hl, hh = s.hh;
                int n = Math.max(4, (int) (hw * 2f / 14f));
                float sw = hw * 2f / n;
                for (int i = 0; i < n; i++) {
                    float x0 = -hw + i * sw;
                    p.setColor(0xFF2f353d); poly[0] = x0 - 0.8f; poly[1] = -hh + 1f; poly[2] = x0 + sw * 0.5f; poly[3] = -hh - 23f; poly[4] = x0 + sw + 0.8f; poly[5] = -hh + 1f; c.drawPoly(poly, 3, p);
                    p.setColor(0xFFb9c0ca); poly[0] = x0 + 1f; poly[1] = -hh; poly[2] = x0 + sw * 0.5f; poly[3] = -hh - 21f; poly[4] = x0 + sw - 1f; poly[5] = -hh; c.drawPoly(poly, 3, p);
                    p.setColor(0xFFe9edf4); poly[0] = x0 + sw * 0.35f; poly[1] = -hh - 2f; poly[2] = x0 + sw * 0.5f; poly[3] = -hh - 19f; poly[4] = x0 + sw * 0.5f; poly[5] = -hh - 2f; c.drawPoly(poly, 3, p);
                }
                orect(c, -hw, -hh, hw, hh, 2f, 0xFF4a5059);
                p.setColor(0xFF6f7782); rf.set(-hw + 2f, -hh + 2f, hw - 2f, -hh + 5f); c.drawRect(rf, p);
                c.restore();
                // anything stuck on them bleeds onto the steel
                break;
            }
            case Items.FAN: {
                int dir = q.homeDirV >= 0 ? 1 : -1;
                local(c, m.x, m.y, m.a);
                c.scale(dir, 1f);
                orect(c, -26f, 22f, 26f, 34f, 3f, 0xFF2f353d);
                orect(c, -5f, 8f, 5f, 24f, 2f, 0xFF3a4048);
                orect(c, -14f, -34f, 10f, 18f, 6f, q.color);
                // the cage and spinning blades seen from the side
                float spin = q.legPhase;
                p.setColor(0xFF1d2228); rf.set(8f, -38f, 20f, 22f); c.drawRoundRect(rf, 5f, 5f, p);
                p.setColor(0xFFd5dbe6);
                for (int i = 0; i < 3; i++) {
                    float a = spin + i * 2.094f, len = (float) Math.sin(a) * 26f;
                    rf.set(11f, -8f + Math.min(0f, len), 17f, -8f + Math.max(0f, len)); c.drawRoundRect(rf, 3f, 3f, p);
                }
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f); p.setColor(0xFF8a929c);
                for (int i = 0; i < 5; i++) { float y = -36f + i * 14f; c.drawLine(8f, y, 20f, y, p); }
                p.setStyle(Paint.Style.FILL);
                p.setColor(q.on ? 0xFF6dff8a : 0xFFe0463c); c.drawCircle(-2f, -20f, 3f, p);
                c.restore();
                if (q.on && detail) {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f);
                    for (int i = 0; i < 4; i++) {
                        float ph = (time * 2.2f + i * 0.25f) % 1f;
                        float x0 = m.x + dir * (40f + ph * 380f), y0 = m.y - 8f + (i - 1.5f) * (16f + ph * 40f);
                        p.setColor(alpha(0xFFffffff, 0.22f * (1f - ph)));
                        c.drawLine(x0, y0, x0 + dir * 40f, y0, p);
                    }
                    p.setStyle(Paint.Style.FILL);
                }
                break;
            }
            case Items.CRUSHER: {
                RB beam = q.bodies.get(0), plate = q.bodies.get(3);
                for (int k = 1; k <= 2; k++) {
                    RB col = q.bodies.get(k);
                    local(c, col.x, col.y, col.a);
                    orect(c, -10f, -150f, 10f, 150f, 2f, 0xFF3a4048);
                    p.setColor(0xFF2a2f36); for (float y = -140f; y < 150f; y += 24f) c.drawCircle(0, y, 2.2f, p);
                    c.restore();
                }
                // the hydraulic rod
                p.setColor(0xFF9aa3ad); rf.set(beam.x - 9f, beam.y, beam.x + 9f, plate.y - 14f); c.drawRect(rf, p);
                p.setColor(0x55ffffff); rf.set(beam.x - 6f, beam.y, beam.x - 3f, plate.y - 14f); c.drawRect(rf, p);
                local(c, beam.x, beam.y, beam.a);
                orect(c, -120f, -12f, 120f, 12f, 2f, 0xFF3a4048);
                p.setColor(q.on ? 0xFF6dff8a : 0xFFe0463c); c.drawCircle(100f, 0, 3.5f, p);
                c.restore();
                local(c, plate.x, plate.y, plate.a);
                orect(c, -92f, -16f, 92f, 16f, 2f, 0xFFd9a420);
                p.setColor(0xFF222222);
                for (int i = 0; i < 12; i++) { float x0 = -92f + i * 16f; poly[0] = x0; poly[1] = 16f; poly[2] = x0 + 8f; poly[3] = 6f; poly[4] = x0 + 16f; poly[5] = 6f; poly[6] = x0 + 8f; poly[7] = 16f; c.drawPoly(poly, 4, p); }
                p.setColor(0x33ffffff); rf.set(-90f, -14f, 90f, -10f); c.drawRect(rf, p);
                c.restore();
                break;
            }
            default: {      // tesla coil
                local(c, m.x, m.y, m.a);
                orect(c, -28f, 62f, 28f, 78f, 3f, 0xFF2f353d);
                orect(c, -9f, -46f, 9f, 62f, 2f, 0xFF7a5a3a);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(0xFFd08a3e);
                for (float y = -40f; y < 58f; y += 5f) c.drawLine(-9f, y, 9f, y + 2f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF6f7782); rf.set(-24f, -50f, 24f, -42f); c.drawOval(rf, p);
                p.setColor(0xFF4a5059); c.drawCircle(0, -60f, 18.5f, p);
                p.setColor(0xFFc9ced6); c.drawCircle(0, -60f, 17f, p);
                p.setColor(0x88ffffff); c.drawCircle(-6f, -66f, 5f, p);
                c.restore();
                if (q.on) c.light(m.x, m.y - 60f, 180f, 0xFF9fd8ff, 0.5f + 0.2f * (float) Math.sin(time * 30f));
            }
        }
    }

    /** Bat and hammer. */
    private void drawBlunt(Draw2D c, Prop q, int col) {
        RB m = q.main();
        local(c, m.x, m.y, m.a);
        p.setStyle(Paint.Style.FILL);
        if (q.type == Items.BAT) {
            // a tapered wooden bat: thin grip, thick barrel
            p.setColor(dark(col, 0.6f));
            poly[0] = -42f; poly[1] = -3.4f; poly[2] = 10f; poly[3] = -6.8f; poly[4] = 42f; poly[5] = -6.2f; poly[6] = 42f; poly[7] = 6.2f; poly[8] = 10f; poly[9] = 6.8f; poly[10] = -42f; poly[11] = 3.4f;
            c.drawPoly(poly, 6, p);
            p.setColor(col);
            poly[0] = -41f; poly[1] = -2.3f; poly[2] = 10f; poly[3] = -5.6f; poly[4] = 40.8f; poly[5] = -5f; poly[6] = 40.8f; poly[7] = 5f; poly[8] = 10f; poly[9] = 5.6f; poly[10] = -41f; poly[11] = 2.3f;
            c.drawPoly(poly, 6, p);
            p.setColor(light(col, 0.25f)); rf.set(-30f, -3.6f, 38f, -1.6f); c.drawRect(rf, p);
            p.setColor(0xFF1d1f24); rf.set(-42f, -3.6f, -24f, 3.6f); c.drawRoundRect(rf, 2f, 2f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f); p.setColor(0xFF3a3d44);
            for (float x = -40f; x < -25f; x += 3f) c.drawLine(x, -3.4f, x + 1.5f, 3.4f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(dark(col, 0.25f)); c.drawCircle(-43f, 0, 4.2f, p);
        } else {
            orect(c, -28f, -3f, 16f, 3f, 2.5f, 0xFF6b4a2f);
            p.setColor(0xFF1d1f24); rf.set(-28f, -3.3f, -12f, 3.3f); c.drawRoundRect(rf, 2f, 2f, p);
            orect(c, 13f, -13f, 27f, 13f, 1.5f, col);
            p.setColor(light(col, 0.3f)); rf.set(14f, -12f, 17f, 12f); c.drawRect(rf, p);
            p.setColor(dark(col, 0.3f)); rf.set(13f, -13f, 27f, -9f); c.drawRect(rf, p);
            p.setColor(dark(col, 0.2f)); poly[0] = 13f; poly[1] = -13f; poly[2] = 6f; poly[3] = -18f; poly[4] = 10f; poly[5] = -10f; c.drawPoly(poly, 3, p);
        }
        c.restore();
    }

    /** Jagged electric arcs. */
    private void drawArcs(Draw2D c, World w) {
        p.setStyle(Paint.Style.STROKE);
        c.emissive(true);
        java.util.Random r = arcRnd;
        for (float[] a : w.arcs) {
            if (a[4] <= 0f) continue;
            r.setSeed((long) (a[0] * 31 + a[2] * 17) + (long) (time * 30f));
            int seg = 8;
            float px = a[0], py = a[1], dx = a[2] - a[0], dy = a[3] - a[1], len = (float) Math.hypot(dx, dy) + 1f;
            float nx = -dy / len, ny = dx / len;
            for (int pass = 0; pass < 2; pass++) {
                p.setStrokeWidth(pass == 0 ? 6f : 2f);
                p.setColor(pass == 0 ? alpha(0xFF7fc8ff, 0.35f) : 0xFFf2fbff);
                float lx = a[0], ly = a[1];
                r.setSeed((long) (a[0] * 31 + a[2] * 17) + (long) (time * 30f));
                for (int i = 1; i <= seg; i++) {
                    float t = i / (float) seg, off = i == seg ? 0f : (r.nextFloat() - 0.5f) * len * 0.18f;
                    float x = a[0] + dx * t + nx * off, y = a[1] + dy * t + ny * off;
                    c.drawLine(lx, ly, x, y, p);
                    lx = x; ly = y;
                }
            }
            c.light(a[2], a[3], 120f, 0xFF9fd8ff, 0.7f);
        }
        c.emissive(false);
        p.setStyle(Paint.Style.FILL);
    }
    private final java.util.Random arcRnd = new java.util.Random();

    /** A soft-serve swirl with stink. */
    private void drawPoop(Draw2D c, Prop q, int col) {
        RB m = q.main();
        float hw = q.hw, hh = q.hh;
        local(c, m.x, m.y, m.a);
        p.setStyle(Paint.Style.FILL);
        int out = dark(col, 0.55f);
        float[][] tiers = {{-hw, hh * 0.05f, hw, hh}, {-hw * 0.72f, -hh * 0.55f, hw * 0.72f, hh * 0.35f}, {-hw * 0.42f, -hh * 1.05f, hw * 0.42f, -hh * 0.3f}};
        for (float[] t : tiers) { p.setColor(out); rf.set(t[0] - 1.2f, t[1] - 1.2f, t[2] + 1.2f, t[3] + 1.2f); c.drawOval(rf, p); }
        for (int i = 0; i < tiers.length; i++) {
            float[] t = tiers[i];
            p.setColor(i == 1 ? light(col, 0.06f) : col); rf.set(t[0], t[1], t[2], t[3]); c.drawOval(rf, p);
        }
        poly[0] = -hw * 0.2f; poly[1] = -hh * 0.95f; poly[2] = hw * 0.25f; poly[3] = -hh * 0.9f; poly[4] = hw * 0.05f; poly[5] = -hh * 1.45f;
        p.setColor(col); c.drawPoly(poly, 3, p);
        p.setColor(alpha(0xFFffffff, 0.22f)); c.drawCircle(-hw * 0.4f, -hh * 0.1f, hh * 0.22f, p);
        c.restore();
        if (q.stinkT > 0f && detail) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f);
            p.setColor(alpha(0xFF8fa23e, Math.min(0.6f, q.stinkT * 0.05f)));
            for (int i = -1; i <= 1; i++) {
                float bx = m.x + i * hw * 0.6f, t = time * 3f + i;
                float o = (float) Math.sin(t) * 3f;
                c.drawLine(bx, m.y - hh * 1.6f, bx + o, m.y - hh * 2.4f, p);
                c.drawLine(bx + o, m.y - hh * 2.4f, bx - o, m.y - hh * 3.2f, p);
            }
        }
    }

    /** A refrigerator: cabinet, handle, and a door that swings open to show shelves and a cold light. */
    private void drawFridge(Draw2D c, Prop q) {
        RB m = q.main();
        float hw = q.hw, hh = q.hh, f = q.work;
        int out = q.homeDirV >= 0 ? 1 : -1;
        local(c, m.x, m.y, m.a);
        c.scale(out, 1f);
        p.setStyle(Paint.Style.FILL);
        orect(c, -hw, -hh, hw, hh, 5f, 0xFFcfd6de);
        if (f > 0.02f) {
            p.setColor(0xFF9fd2ef); rf.set(-hw + 6f, -hh + 8f, hw - 6f, hh - 8f); c.drawRoundRect(rf, 3f, 3f, p);
            p.setColor(0xFFe8f6ff); rf.set(-hw + 9f, -hh + 11f, hw - 9f, hh - 12f); c.drawRect(rf, p);
            p.setColor(alpha(0xFF9fd2ef, 0.5f)); rf.set(-hw + 9f, -hh + 11f, hw - 9f, -hh + 40f); c.drawRect(rf, p);
            p.setColor(0xFFb7c4cf);
            for (int i = 1; i <= 3; i++) { float y = -hh + 11f + i * (2f * hh - 24f) / 4f; rf.set(-hw + 8f, y - 1.6f, hw - 8f, y + 1.6f); c.drawRect(rf, p); }
            p.setColor(0xFFfff7c8); rf.set(-12f, -hh + 12f, 12f, -hh + 17f); c.drawRect(rf, p);
            p.setColor(alpha(0xFFffffff, 0.6f));
            for (int i = 0; i < 6; i++) c.drawCircle(-hw + 14f + i * 14f, -hh + 14f + (i % 3) * 3f, 2.2f, p);
            if (q.meal == null) { p.setColor(0xFFd85a4a); rf.set(-26f, 12f, -10f, 28f); c.drawRoundRect(rf, 3f, 3f, p); p.setColor(0xFFe8c84a); rf.set(8f, -30f, 26f, -14f); c.drawRoundRect(rf, 3f, 3f, p); }
        }
        float dw = 2f * hw * (float) Math.cos(f * 1.3f);
        float left = -hw - 16f * f * f;
        orect(c, left, -hh, left + Math.max(10f, dw), hh, 4f, 0xFFe8edf2);
        p.setColor(alpha(0xFFffffff, 0.35f)); rf.set(left + 3f, -hh + 4f, left + Math.max(7f, dw * 0.2f), hh - 4f); c.drawRect(rf, p);
        if (f < 0.6f) {
            p.setColor(0xFF8a929c); rf.set(left + dw - 15f, -hh * 0.45f, left + dw - 9f, hh * 0.1f); c.drawRoundRect(rf, 2f, 2f, p);
            p.setColor(0xFFb7c4cf); rf.set(left + dw - 15f, -hh * 0.62f, left + dw - 9f, -hh * 0.5f); c.drawRect(rf, p);
            p.setColor(alpha(0xFF000000, 0.16f)); rf.set(left, -hh * 0.35f, left + dw, -hh * 0.35f + 3f); c.drawRect(rf, p);
        }
        p.setColor(0xFF2f353d); rf.set(-hw + 4f, hh, -hw + 12f, hh + 4f); c.drawRect(rf, p); rf.set(hw - 12f, hh, hw - 4f, hh + 4f); c.drawRect(rf, p);
        c.restore();
        if (f > 0.3f && q.meal != null && detail) c.light(m.x, m.y - hh * 0.3f, 150f, 0xFFcfeeff, 0.5f);
    }

    /** Building blocks by material, fragments with cracks, and flesh/metal chunks. */
    private void drawBlock(Draw2D c, Prop q, int col) {
        RB m = q.main();
        Shape s = m.shapes.get(0);
        float hw = s.hl, hh = s.hh;
        if (q.gib && q.round) {
            float r = s.r;
            local(c, m.x, m.y, m.a);
            p.setStyle(Paint.Style.FILL);
            p.setColor(dark(col, 0.55f)); c.drawCircle(0, 0, r + 1.3f, p);
            p.setColor(col); c.drawCircle(0, 0, r, p);
            if (q.bloody) { p.setColor(alpha(q.color2, 0.55f)); c.drawCircle(r * 0.25f, r * 0.3f, r * 0.55f, p); }
            p.setColor(alpha(0xFFffffff, 0.4f)); c.drawCircle(-r * 0.35f, -r * 0.38f, r * 0.26f, p);
            c.restore();
            return;
        }
        if (q.gib && q.bone) {
            local(c, m.x, m.y, m.a);
            p.setStyle(Paint.Style.FILL);
            float k = hh + 1.2f;
            p.setColor(dark(col, 0.45f));
            rf.set(-hw - 1f, -hh - 1f, hw + 1f, hh + 1f); c.drawRoundRect(rf, hh, hh, p);
            c.drawCircle(-hw, -hh * 0.6f, k, p); c.drawCircle(-hw, hh * 0.6f, k, p); c.drawCircle(hw, -hh * 0.6f, k, p); c.drawCircle(hw, hh * 0.6f, k, p);
            p.setColor(col);
            rf.set(-hw, -hh, hw, hh); c.drawRoundRect(rf, hh, hh, p);
            c.drawCircle(-hw, -hh * 0.6f, hh * 0.95f, p); c.drawCircle(-hw, hh * 0.6f, hh * 0.95f, p); c.drawCircle(hw, -hh * 0.6f, hh * 0.95f, p); c.drawCircle(hw, hh * 0.6f, hh * 0.95f, p);
            p.setColor(alpha(0xFFffffff, 0.5f)); rf.set(-hw * 0.7f, -hh * 0.7f, hw * 0.5f, -hh * 0.2f); c.drawRect(rf, p);
            if (detail) { p.setColor(0xFFb5565a); c.drawCircle(-hw - hh * 0.2f, 0f, hh * 0.5f, p); c.drawCircle(hw + hh * 0.2f, 0f, hh * 0.5f, p); }
            c.restore();
            return;
        }
        if (q.gib) {
            local(c, m.x, m.y, m.a);
            p.setStyle(Paint.Style.FILL);
            p.setColor(dark(col, 0.5f));
            rf.set(-hw - 1.4f, -hh - 1.4f, hw + 1.4f, hh + 1.4f); c.drawRoundRect(rf, hh, hh, p);
            p.setColor(col);
            rf.set(-hw, -hh, hw, hh); c.drawRoundRect(rf, hh * 0.8f, hh * 0.8f, p);
            if (q.color2 != 0) {                // the raw inside where it was torn off
                p.setColor(q.color2);
                rf.set(hw * 0.05f, -hh * 0.7f, hw * 0.95f, hh * 0.7f); c.drawRoundRect(rf, hh * 0.5f, hh * 0.5f, p);
                p.setColor(alpha(0xFFffffff, 0.28f)); rf.set(hw * 0.2f, -hh * 0.45f, hw * 0.7f, -hh * 0.15f); c.drawRoundRect(rf, hh * 0.2f, hh * 0.2f, p);
            }
            p.setColor(alpha(0xFFffffff, 0.22f));
            c.drawCircle(-hw * 0.35f, -hh * 0.35f, Math.min(hw, hh) * 0.35f, p);
            c.restore();
            return;
        }
        if (q.color == Build.GLASS) {
            local(c, m.x, m.y, m.a);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFF2a4a5c, 0.5f)); rf.set(-hw - 1f, -hh - 1f, hw + 1f, hh + 1f); c.drawRoundRect(rf, 1.5f, 1.5f, p);
            p.setColor(alpha(0xFFa9dcf4, q.frag ? 0.75f : 0.5f)); rf.set(-hw, -hh, hw, hh); c.drawRoundRect(rf, 1f, 1f, p);
            p.setColor(alpha(0xFFffffff, 0.5f));
            if (hh > 12f) { rf.set(-hw * 0.6f, -hh * 0.85f, -hw * 0.1f, -hh * 0.2f); c.drawRect(rf, p); rf.set(-hw * 0.6f, -hh * 0.1f, -hw * 0.25f, hh * 0.3f); c.drawRect(rf, p); }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f); p.setColor(alpha(0xFFeaf8ff, 0.9f));
            rf.set(-hw, -hh, hw, hh); c.drawRoundRect(rf, 1f, 1f, p);
            p.setStyle(Paint.Style.FILL);
            c.restore();
            if (q.ncr > 0) cracks(c, q);
            return;
        }
        if (q.frag && !q.gib && q.hw > 5f && q.hh > 5f) jagged(c, s, q, col);          // broken chunks have broken corners
        else boxShape(c, s, col, true);
        if (q.isStruct && !q.frag && q.wear > World.toughness(q) * 0.45f) bites(c, q, m);
        local(c, m.x, m.y, m.a);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        if (q.color == Build.BRICK) {
            if (detail) {
                p.setStyle(Paint.Style.FILL);
                float rh0 = Math.min(10f, hh);
                int row0 = 0;
                for (float y = -hh; y < hh - 0.5f; y += rh0, row0++) {
                    int col0 = 0;
                    for (float x = -hw + (row0 % 2 == 0 ? 10f : 20f) - 20f; x < hw; x += 20f, col0++) {
                        int h = q.id * 37 + row0 * 13 + col0 * 7;
                        float tone = ((h * 2654435) >>> 24) / 255f;
                        p.setColor(alpha(tone > 0.5f ? 0xFFffffff : 0xFF000000, Math.abs(tone - 0.5f) * 0.22f));
                        rf.set(Math.max(-hw, x + 1f), y + 1f, Math.min(hw, x + 19f), Math.min(hh, y + rh0) - 1f);
                        if (rf.right > rf.left) c.drawRect(rf, p);
                    }
                }
                p.setStyle(Paint.Style.STROKE);
            }
            p.setStrokeWidth(1.6f); p.setColor(alpha(0xFFe8d8c8, 0.45f));
            float rh = Math.min(10f, hh);
            int row = 0;
            for (float y = -hh + rh; y < hh - 0.5f; y += rh, row++) c.drawLine(-hw + 1, y, hw - 1, y, p);
            row = 0;
            for (float y = -hh; y < hh - 0.5f; y += rh, row++) for (float x = -hw + (row % 2 == 0 ? 10f : 20f); x < hw - 2f; x += 20f) c.drawLine(x, y + 1, x, Math.min(hh, y + rh) - 1, p);
        } else if (q.color == Build.STEEL) {
            p.setStyle(Paint.Style.FILL); p.setColor(dark(col, 0.4f));
            if (hw > 8f && hh > 8f) for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) c.drawCircle(sx * (hw - 5f), sy * (hh - 5f), 1.8f, p);
            p.setColor(alpha(0xFFffffff, 0.22f)); rf.set(-hw + 1.5f, -hh + 1.5f, hw - 1.5f, -hh + 4f); c.drawRect(rf, p);
        } else {
            p.setStrokeWidth(1.3f); p.setColor(alpha(dark(col, 0.45f), 0.8f));
            if (hw >= hh) for (float y = -hh + 5f; y < hh - 2f; y += 6f) c.drawLine(-hw + 3f, y, hw - 3f, y + 1f, p);
            else for (float x = -hw + 5f; x < hw - 2f; x += 6f) c.drawLine(x, -hh + 3f, x + 1f, hh - 3f, p);
        }
        if (q.rebar) {                                  // reinforcing rods sticking out of a broken chunk of concrete
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f); p.setColor(0xFF6b3a22);
            for (int rr = 0; rr < 3; rr++) {
                float t = (((q.id * 31 + rr * 17) & 15) / 15f - 0.5f) * 1.5f;
                if (hw >= hh) c.drawLine(-hw * 0.6f + t * hw * 0.3f, -hh + (rr * 2 + 1) * hh / 3f, hw + 5f + rr * 1.5f, -hh + (rr * 2 + 1) * hh / 3f + t * 3f, p);
                else c.drawLine(-hw + (rr * 2 + 1) * hw / 3f, -hh * 0.6f, -hw + (rr * 2 + 1) * hw / 3f + t * 3f, hh + 5f + rr * 1.5f, p);
            }
        }
        if (q.ncr > 0) { p.setStrokeCap(Paint.Cap.ROUND); c.restore(); cracks(c, q); return; }
        if (q.frag || q.wear > 0f) {
            // cracks grow with the damage taken
            float k = q.frag ? 0.5f : Math.min(1f, q.wear / World.toughness(q));
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f); p.setColor(alpha(0xFF14100c, 0.75f));
            if (k > 0.15f) { c.drawLine(-hw * 0.9f, -hh * 0.2f, -hw * 0.2f, hh * 0.15f, p); c.drawLine(-hw * 0.2f, hh * 0.15f, hw * 0.1f, -hh * 0.5f, p); }
            if (k > 0.45f) { c.drawLine(hw * 0.1f, -hh * 0.5f, hw * 0.8f, hh * 0.3f, p); c.drawLine(-hw * 0.2f, hh * 0.15f, -hw * 0.05f, hh * 0.9f, p); }
        }
        p.setStrokeCap(Paint.Cap.ROUND);
        c.restore();
    }

    /** Rounded rectangle with the dark outline used everywhere (current transform). */
    private void orect(Draw2D c, float x0, float y0, float x1, float y1, float rad, int col) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(dark(col, 0.6f)); rf.set(x0 - 1.3f, y0 - 1.3f, x1 + 1.3f, y1 + 1.3f); c.drawRoundRect(rf, rad + 1f, rad + 1f, p);
        p.setColor(col); rf.set(x0, y0, x1, y1); c.drawRoundRect(rf, rad, rad, p);
    }

    /**
     * Guns in their own frame (barrel along +x, grip below): 0 pistol, 1 rifle, 2 machine gun. hl is the half
     * length of the physical barrel. Shared by the loose guns and the ones soldiers carry.
     */
    void drawGun(Draw2D c, int k, float hl, boolean firing, int alive) {
        int metal = 0xFF4a4f57, dark = 0xFF2b2d33, light = 0xFF7a818c;
        p.setStyle(Paint.Style.FILL);
        if (k == 0) {
            orect(c, -hl * 0.95f, 1.5f, hl * 0.55f, 5f, 1f, dark);                    // frame
            poly[0] = -hl * 0.9f; poly[1] = 3f; poly[2] = -hl * 0.25f; poly[3] = 3f; poly[4] = -hl * 0.4f; poly[5] = 15f; poly[6] = -hl * 1.0f; poly[7] = 14f;
            p.setColor(0xFF15171b); c.drawPoly(poly, 4, p);
            poly[0] = -hl * 0.82f; poly[1] = 4f; poly[2] = -hl * 0.33f; poly[3] = 4f; poly[4] = -hl * 0.45f; poly[5] = 13.5f; poly[6] = -hl * 0.92f; poly[7] = 12.8f;
            p.setColor(0xFF3b2a1c); c.drawPoly(poly, 4, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f); p.setColor(0xFF15171b);
            rf.set(-hl * 0.3f, 3f, hl * 0.15f, 10f); c.drawArc(rf, 0f, 180f, false, p);
            orect(c, -hl, -5f, hl, 1.8f, 1.2f, metal);                                 // slide
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.9f); p.setColor(dark);
            for (int i = 0; i < 4; i++) c.drawLine(-hl * 0.85f + i * 2.2f, -4f, -hl * 0.85f + i * 2.2f, 0.8f, p);
            p.setStyle(Paint.Style.FILL); p.setColor(light); rf.set(-hl * 0.6f, -4.6f, hl * 0.9f, -3.4f); c.drawRect(rf, p);
            p.setColor(0xFF15171b); c.drawCircle(hl, -1.6f, 1.3f, p);
        } else if (k == 1) {
            poly[0] = -hl * 1.3f; poly[1] = -3.5f; poly[2] = -hl * 0.5f; poly[3] = -3.5f; poly[4] = -hl * 0.5f; poly[5] = 3.5f; poly[6] = -hl * 1.3f; poly[7] = 9f;
            p.setColor(0xFF15171b); c.drawPoly(poly, 4, p);
            poly[0] = -hl * 1.27f; poly[1] = -2.4f; poly[2] = -hl * 0.52f; poly[3] = -2.4f; poly[4] = -hl * 0.52f; poly[5] = 2.6f; poly[6] = -hl * 1.27f; poly[7] = 7.8f;
            p.setColor(0xFF5b3a1e); c.drawPoly(poly, 4, p);                           // wooden stock
            orect(c, hl * 0.25f, -2.2f, hl + 7f, 0.6f, 0.8f, dark);                    // barrel
            orect(c, -hl * 0.05f, -4f, hl * 0.6f, 3f, 1.5f, 0xFF5b3a1e);               // handguard
            orect(c, -hl * 0.6f, -5f, hl * 0.05f, 3.5f, 1.2f, metal);                  // receiver
            orect(c, -hl * 0.12f, 3f, hl * 0.12f, 13f, 2f, dark);                      // magazine
            orect(c, -hl * 0.5f, 3f, -hl * 0.32f, 12f, 1.5f, 0xFF15171b);              // grip
            orect(c, -hl * 0.45f, -10.5f, hl * 0.15f, -7f, 1.6f, 0xFF15171b);          // scope
            p.setColor(0xFF15171b); rf.set(-hl * 0.3f, -7.5f, -hl * 0.22f, -5f); c.drawRect(rf, p); rf.set(hl * 0.0f, -7.5f, hl * 0.08f, -5f); c.drawRect(rf, p);
            p.setColor(alive > 0 ? 0xFF6fd6ff : 0xFF3b4652); c.drawCircle(hl * 0.15f, -8.7f, 1.4f, p);
            p.setColor(light); rf.set(-hl * 0.55f, -4.4f, hl * 0.0f, -3.4f); c.drawRect(rf, p);
        } else {
            float spin = firing ? (float) Math.sin(time * 60f) * 1.2f : 0f;
            orect(c, -hl * 0.35f, 6f, hl * 0.12f, 15f, 1.2f, 0xFF4d5a2f);              // ammo box
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(0xFFc9a23a);
            for (int i = 0; i < 4; i++) c.drawLine(-hl * 0.3f + i * 3f, 6f, -hl * 0.2f + i * 3f, 2f, p);
            for (int i = -1; i <= 1; i++) orect(c, hl * 0.15f, i * 3.2f - 1.2f + spin * (i == 0 ? 0f : 1f), hl + 5f, i * 3.2f + 1.2f + spin * (i == 0 ? 0f : 1f), 0.8f, i == 0 ? metal : dark);
            orect(c, hl * 0.85f, -5.5f, hl * 0.98f, 5.5f, 1f, 0xFF15171b);             // barrel collar
            orect(c, -hl * 0.8f, -7f, hl * 0.2f, 6f, 2.5f, metal);                     // body
            orect(c, -hl * 1.0f, -3f, -hl * 0.78f, 9f, 1.5f, 0xFF15171b);              // rear grip
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(0xFF15171b);
            c.drawLine(-hl * 0.55f, -7f, -hl * 0.45f, -12f, p); c.drawLine(-hl * 0.45f, -12f, -hl * 0.05f, -12f, p); c.drawLine(-hl * 0.05f, -12f, hl * 0.02f, -7f, p);
            p.setStyle(Paint.Style.FILL); p.setColor(light); rf.set(-hl * 0.7f, -6f, hl * 0.1f, -4.6f); c.drawRect(rf, p);
        }
        if (firing) {
            float mx = (k == 0 ? hl + 1f : hl + 7f);
            c.emissive(true);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFffd27a);
            float fl = 6f + (float) Math.abs(Math.sin(time * 70f)) * 6f;
            poly[0] = mx; poly[1] = -3f; poly[2] = mx + fl; poly[3] = -1f; poly[4] = mx; poly[5] = 1f; c.drawPoly(poly, 3, p);
            c.emissive(false);
        }
    }

    private void label(Draw2D c, String t, float size) {
        // tiny stroke font for "TNT" and "!"
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f);
        float k = size * 0.3f;
        if (t.equals("!")) { c.drawLine(0, -size * 0.6f, 0, size * 0.15f, p); p.setStyle(Paint.Style.FILL); c.drawCircle(0, size * 0.5f, 2.4f, p); return; }
        float[] xs = {-k * 2.4f, 0f, k * 2.4f};
        for (int i = 0; i < 3; i++) {
            float x = xs[i];
            if (i == 1) { c.drawLine(x - k, -k, x - k, k, p); c.drawLine(x - k, -k, x + k, k, p); c.drawLine(x + k, -k, x + k, k, p); }
            else { c.drawLine(x - k, -k, x + k, -k, p); c.drawLine(x, -k, x, k, p); }
        }
    }

    private void drawTurret(Draw2D c, Prop q) {
        RB base = q.bodies.get(0), gun = q.barrel;
        int col = tint(q, q.color, q.flash);
        for (Shape s : base.shapes) { if (s.type == Shape.CAPSULE) capsuleShape(c, s, s.color); else boxShape(c, s, s.color, true); }
        if (gun != null) {
            Shape bar = gun.shapes.get(0), head = gun.shapes.get(1);
            if (q.target != null && !q.dead && q.on) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f); p.setColor(0x88ff2a2a);
                c.emissive(true);
                float mx = gun.x + (float) Math.cos(gun.a) * 28f, my = gun.y + (float) Math.sin(gun.a) * 28f;
                c.drawLine(mx, my, mx + (float) Math.cos(gun.a) * 900f, my + (float) Math.sin(gun.a) * 900f, p);
                c.emissive(false);
            }
            capsuleShape(c, bar, bar.color);
            boxShape(c, head, col, true);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF1b222b);
            c.drawCircle(head.cx, head.cy, 5.5f, p);
            int eye = q.dead ? 0xFF3b4652 : (!q.on ? 0xFF555b66 : (q.target != null ? 0xFFff3b30 : 0xFF35e0ff));
            p.setColor(eye);
            c.emissive(!q.dead && q.on);
            c.drawCircle(head.cx, head.cy, 3f, p);
            c.emissive(false);
        }
    }

    private void drawDrone(Draw2D c, Prop q) {
        RB m = q.main();
        Shape s = m.shapes.get(0);
        capsuleShape(c, s, tint(q, q.color, q.flash));
        boolean on = q.on && !q.dead;
        float spin = on ? (float) Math.abs(Math.sin(time * 50f)) : 1f;
        float ux = s.ax, uy = s.ay, nx = uy, ny = -ux;
        if (ny > 0) { nx = -nx; ny = -ny; }
        for (int k = -1; k <= 1; k += 2) {
            float rx = s.cx + ux * s.hl * k, ry = s.cy + uy * s.hl * k;
            float hx = rx + nx * 9f, hy = ry + ny * 9f;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xFF2a2e35);
            c.drawLine(rx, ry, hx, hy, p);
            p.setStrokeWidth(3.2f); p.setColor(on ? 0x88c8d0da : 0xFF8a929c);
            float half = 6f + 14f * spin;
            c.drawLine(hx - ux * half, hy - uy * half, hx + ux * half, hy + uy * half, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF111418); c.drawCircle(s.cx - nx * 5f, s.cy - ny * 5f, 4.6f, p);
        p.setColor(q.dead ? 0xFF3b4652 : (!q.on ? 0xFF555b66 : (q.target != null ? 0xFFff3b30 : 0xFF6dff8a)));
        c.emissive(on);
        c.drawCircle(s.cx - nx * 5f, s.cy - ny * 5f, 2.6f, p);
        c.emissive(false);
    }

    private void pin(Draw2D c, float x, float y) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFe0463c);
        c.drawCircle(x, y, 5f, p);
        p.setColor(0xFFffffff);
        c.drawCircle(x - 1.5f, y - 1.5f, 1.6f, p);
    }

    private void drawPins(Draw2D c, World w) { }

    private void drawLinks(Draw2D c, World w) {
        for (int i = 0; i < w.sim.joints.size(); i++) {
            Joint j = w.sim.joints.get(i);
            if (!(j.user == null) || j.kind == Joint.MOUSE) continue;
            float x = j.anchorBX(), y = j.anchorBY();
            if (j.a != null && j.a.isStatic && j.b != null) {
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF2b2f36); c.drawCircle(x, y, 7f, p); p.setColor(0xFF9aa3ad); c.drawCircle(x, y, 5f, p);
                continue;
            }
            p.setStyle(Paint.Style.FILL);
            if (j.kind == Joint.WELD) { p.setColor(0xFF2b2f36); c.drawCircle(x, y, 6f, p); p.setColor(0xFFb9c0ca); c.drawCircle(x, y, 4f, p); }
            else { p.setColor(0xFF2b2f36); c.drawCircle(x, y, 7f, p); p.setColor(0xFFe9ecf1); c.drawCircle(x, y, 3.4f, p); p.setColor(0xFF4a525c); c.drawCircle(x, y, 1.4f, p); }
        }
    }

    // -------------------------------------------------------------------- destruction engine ----

    private final float[] big = new float[96];

    /** Cracks (wood, brick, blocks) or dents and scratches (metal) where things were hit. */
    private void cracks(Draw2D c, Prop q) {
        RB m = q.main();
        boolean metal = q.type == Items.BARREL || q.type == Items.XBARREL || q.type == Items.STEEL || q.type == Items.FRIDGE || q.color == Build.STEEL;
        local(c, m.x, m.y, m.a);
        float hw = q.hw, hh = q.hh;
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < q.ncr; i++) {
            float u = q.crU[i], v = q.crV[i], k = Math.min(1.4f, q.crS[i]);
            int seed = (int) (u * 13f + v * 7f) * 31 + i * 977 + q.id * 7919;
            if (q.crS[i] >= 2f) {                       // a bullet hole: dark pit, chipped rim, a few short cracks
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFF000000, 0.35f)); c.drawCircle(u, v, 4.2f, p);
                p.setColor(0xFF0d0b09); c.drawCircle(u, v, 2.4f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1f); p.setColor(alpha(metal ? 0xFFdfe4ea : 0xFFe8d8c8, 0.5f));
                for (int sct = 0; sct < 4; sct++) {
                    int shs = sct * 3;
                    float an = (((seed >>> shs) & 63) / 63f + sct) * 1.57f;
                    c.drawLine(u + (float) Math.cos(an) * 2.6f, v + (float) Math.sin(an) * 2.6f, u + (float) Math.cos(an) * 6.5f, v + (float) Math.sin(an) * 6.5f, p);
                }
                continue;
            }
            if (metal) {
                float r = 3f + k * 7f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFF000000, 0.22f + 0.2f * Math.min(1f, k)));
                rf.set(u - r, v - r * 0.75f, u + r, v + r * 0.75f); c.drawOval(rf, p);
                p.setColor(alpha(0xFFffffff, 0.22f));
                rf.set(u - r * 0.8f, v - r * 0.7f, u + r * 0.2f, v - r * 0.2f); c.drawOval(rf, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1f); p.setColor(alpha(0xFFdfe4ea, 0.55f));
                for (int sct = 0; sct < 2; sct++) {
                    int sh = sct * 5;
                    float an = ((seed >>> sh) & 63) / 63f * 3.1f;
                    float l = r * (1.2f + k);
                    c.drawLine(u, v, u + (float) Math.cos(an) * l, v + (float) Math.sin(an) * l * 0.6f, p);
                }
                continue;
            }
            if (q.color == Build.GLASS) {
                // Shatter 2: a spider web in glass: rings round the point of impact between the radial cracks
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(0.8f);
                p.setColor(alpha(0xFFffffff, 0.75f));
                int rings = 1 + (int) (k * 2.5f);
                for (int rg = 1; rg <= rings; rg++) {
                    float rr = rg * (4f + k * 5f);
                    for (int sct = 0; sct < 6; sct++) {
                        float a0 = sct * 1.047f + (seed & 7) * 0.1f, a1 = a0 + 1.047f;
                        float x0 = Math.max(-hw, Math.min(hw, u + (float) Math.cos(a0) * rr)), y0 = Math.max(-hh, Math.min(hh, v + (float) Math.sin(a0) * rr));
                        float x1 = Math.max(-hw, Math.min(hw, u + (float) Math.cos(a1) * rr * 0.92f)), y1 = Math.max(-hh, Math.min(hh, v + (float) Math.sin(a1) * rr * 0.92f));
                        c.drawLine(x0, y0, x1, y1, p);
                    }
                }
            }
            // a jagged star of cracks: a few branches, each one bending twice
            int branches = 3 + (int) (k * 3f);
            float len = (6f + k * 22f) * Math.min(1f, Math.max(0.5f, Math.min(hw, hh) / 25f) + 0.3f);
            p.setStyle(Paint.Style.STROKE);
            for (int b = 0; b < branches; b++) {
                int h = seed * (b + 5) * 1103515245 + 12345 * (b + 1);
                float an = b * 6.283f / branches + (((h >>> 8) & 255) / 255f - 0.5f) * 1.1f;
                float x0 = u, y0 = v;
                float seg = len * (0.35f + ((h >>> 16) & 127) / 127f * 0.35f);
                for (int st = 0; st < 3; st++) {
                    int sh = st * 4 + 2;
                    float bend = (((h >>> sh) & 15) / 15f - 0.5f) * 0.9f;
                    float x1 = x0 + (float) Math.cos(an + bend) * seg, y1 = y0 + (float) Math.sin(an + bend) * seg;
                    x1 = Math.max(-hw, Math.min(hw, x1)); y1 = Math.max(-hh, Math.min(hh, y1));
                    p.setStrokeWidth(Math.max(0.8f, (2.4f - st * 0.7f) * (0.6f + k * 0.4f)));
                    p.setColor(q.color == Build.GLASS ? alpha(0xFFffffff, 0.9f) : alpha(0xFF15100c, 0.8f));
                    c.drawLine(x0, y0, x1, y1, p);
                    x0 = x1; y0 = y1;
                    seg *= 0.7f;
                }
            }
            // the crushed spot in the middle, lighter splintered wood around it
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(light(q.color, 0.25f), 0.5f));
            c.drawCircle(u, v, 2f + k * 3f, p);
            p.setColor(alpha(0xFF15100c, 0.7f));
            c.drawCircle(u, v, 1f + k * 1.6f, p);
        }
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }

    // ---------------------------------------------------------------------------------- traps ----

    private void drawMine(Draw2D c, Prop q) {
        RB m = q.main();
        local(c, m.x, m.y, m.a);
        orect(c, -16f, -5f, 16f, 5f, 3f, 0xFF3d4a2b);
        orect(c, -9f, -9f, 9f, -3f, 3f, 0xFF59683b);
        p.setColor(alpha(0xFFffffff, 0.14f)); rf.set(-14f, -4f, 14f, -2.5f); c.drawRect(rf, p);
        boolean blink = q.ammo == 1 ? ((int) (time * 18f) & 1) == 0 : (q.thinkT <= 0f && ((int) (time * 1.6f) & 3) == 0);
        if (blink) { c.emissive(true); p.setColor(0xFFff2a1f); c.drawCircle(0f, -6f, 2.4f, p); p.setColor(alpha(0xFFff2a1f, 0.3f)); c.drawCircle(0f, -6f, 6f, p); c.emissive(false); }
        else { p.setColor(0xFF5a1410); c.drawCircle(0f, -6f, 2f, p); }
        c.restore();
    }

    private void drawGuillotine(Draw2D c, Prop q) {
        RB m = q.main();
        float bl = Traps.bladeLocalY(q);
        local(c, m.x, m.y, m.a);
        // base, posts and beam
        orect(c, -54f, 122f, 54f, 130f, 2f, 0xFF4a3524);
        orect(c, -50f, -128f, -40f, 124f, 2f, 0xFF7a5836);
        orect(c, 40f, -128f, 50f, 124f, 2f, 0xFF7a5836);
        orect(c, -54f, -136f, 54f, -122f, 3f, 0xFF5d4228);
        p.setColor(alpha(0xFF000000, 0.25f)); rf.set(-40f, -122f, -37f, 122f); c.drawRect(rf, p); rf.set(37f, -122f, 40f, 122f); c.drawRect(rf, p);
        // rope and weight
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(0xFFc9a066); c.drawLine(0f, -122f, 0f, bl - 30f, p); p.setStyle(Paint.Style.FILL);
        orect(c, -38f, bl - 34f, 38f, bl - 12f, 3f, 0xFF3a3f46);
        // the slanted blade
        poly[0] = -38f; poly[1] = bl - 12f; poly[2] = 38f; poly[3] = bl - 12f; poly[4] = 38f; poly[5] = bl + 22f; poly[6] = -38f; poly[7] = bl + 6f;
        p.setColor(0xFFd5dae1); c.drawPoly(poly, 4, p);
        p.setColor(0xFFf6f9fc); poly[0] = -38f; poly[1] = bl + 6f; poly[2] = 38f; poly[3] = bl + 22f; poly[4] = 38f; poly[5] = bl + 18f; poly[6] = -38f; poly[7] = bl + 3f; c.drawPoly(poly, 4, p);
        if (q.wear > 0.04f) { p.setColor(alpha(0xFF8a0f16, Math.min(0.85f, q.wear))); poly[0] = -34f; poly[1] = bl + 4f; poly[2] = 34f; poly[3] = bl + 18f; poly[4] = 34f; poly[5] = bl + 22f; poly[6] = -34f; poly[7] = bl + 7f; c.drawPoly(poly, 4, p); }
        c.restore();
    }

    private void drawFlamejet(Draw2D c, Prop q) {
        RB m = q.main();
        local(c, m.x, m.y, m.a);
        orect(c, -18f, -8f, 18f, 8f, 3f, 0xFF3b4047);
        orect(c, -7f, -15f, 7f, -7f, 2f, 0xFF8a929c);
        orect(c, -22f, 3f, -12f, 8f, 1f, 0xFFb3262e);
        p.setColor(alpha(0xFFffffff, 0.14f)); rf.set(-16f, -7f, 16f, -5.5f); c.drawRect(rf, p);
        if (q.on && q.work >= 2.2f) { c.emissive(true); p.setColor(0xFFffe27a); c.drawCircle(0f, -17f, 5f, p); c.emissive(false); }
        c.restore();
    }

    private void drawLaser(Draw2D c, Prop q) {
        RB m = q.main();
        float hot = q.legPhase > 0f ? 1f : 0f;
        local(c, m.x, m.y, m.a);
        for (int sd = -1; sd <= 1; sd += 2) {
            float px = sd * 124f;
            orect(c, px - 6f, -18f, px + 6f, 18f, 2f, 0xFF3a4048);
            orect(c, px - 4f, -16f, px + 4f, -8f, 1f, 0xFF59616c);
            p.setColor(q.on ? 0xFFff2a1f : 0xFF5a1410); c.drawCircle(px - sd * 1f, -12f, 2.6f, p);
        }
        if (q.on) {
            c.emissive(true);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(alpha(0xFFff2a1f, 0.22f + 0.2f * hot)); p.setStrokeWidth(7f + 4f * hot); c.drawLine(-118f, -12f, 118f, -12f, p);
            p.setColor(alpha(0xFFff6a55, 0.9f)); p.setStrokeWidth(2f + hot); c.drawLine(-118f, -12f, 118f, -12f, p);
            p.setColor(alpha(0xFFffffff, 0.85f)); p.setStrokeWidth(0.9f); c.drawLine(-118f, -12f, 118f, -12f, p);
            p.setStyle(Paint.Style.FILL);
            c.emissive(false);
        }
        c.restore();
    }

    private int bodyColor(Person b, int col) {
        if (b.frozenT > 0f) return tint(b, mix(col, 0xFFbfe6ff, 0.62f), b.flash);
        if (b.dead) col = mix(col, 0xFF9aa0a8, 0.22f);
        if (b.fleshy() && b.kind != Person.RUSTMAN) {
            // gore V6: losing blood drains the colour from the skin; the dead go grey-blue as the minutes pass
            if (!b.dead && b.maxBlood > 0f) { float bl = b.blood / b.maxBlood; if (bl < 0.65f) col = mix(col, 0xFFd9cfc6, (0.65f - bl) / 0.65f * 0.5f); }
            else if (b.dead) col = mix(col, 0xFF7f8b9c, Math.min(0.45f, b.deadT / 90f * 0.45f));
        }
        if (b.rustT >= 0f) col = mix(col, 0xFFb5651d, Math.max(0f, Math.min(0.85f, (1f - b.rustT / 7f) * 0.85f)));
        return tint(b, col, b.flash);
    }

    /** Colour of a hurt part: flesh reddens and darkens, metal blackens. */
    private int hurtColor(Person b, int idx, int col) {
        float dmg = 1f - b.hp[idx] / Person.maxHp(b, idx);
        if (dmg > 0.05f) {
            float k = Math.min(1f, dmg) * 0.42f;
            int to = b.kind == Person.ROBOT ? 0xFF22252a : (b.kind == Person.ZOMBIE ? 0xFF3e5a22 : (b.kind == Person.SKELETON ? 0xFF8a8268 : 0xFF6e1f22));
            col = mix(col, to, k);
        }
        return bodyColor(b, col);
    }

    /** A limb in the sandbox style: dark outline, flat fill, a lit edge on top and a shaded one below. */
    private void limb(Draw2D c, Shape s, int col) {
        float x0 = s.cx - s.ax * s.hl, y0 = s.cy - s.ay * s.hl, x1 = s.cx + s.ax * s.hl, y1 = s.cy + s.ay * s.hl;
        p.setStyle(Paint.Style.STROKE);
        p.setColor(dark(col, 0.62f));
        p.setStrokeWidth(s.r * 2f + 2.6f);
        c.drawLine(x0, y0, x1, y1, p);
        p.setColor(col);
        p.setStrokeWidth(s.r * 2f);
        c.drawLine(x0, y0, x1, y1, p);
        if (!detail) return;
        float nx = -s.ay, ny = s.ax;
        if (ny > 0f) { nx = -nx; ny = -ny; }          // n points up
        float o = s.r * 0.42f;
        p.setStrokeWidth(s.r * 0.5f);
        p.setColor(light(col, 0.16f));
        c.drawLine(x0 + nx * o, y0 + ny * o, x1 + nx * o, y1 + ny * o, p);
        p.setColor(dark(col, 0.16f));
        c.drawLine(x0 - nx * o, y0 - ny * o, x1 - nx * o, y1 - ny * o, p);
        // December update: a thin rim of light along the top edge and a crease across the middle
        float o2 = s.r * 0.8f;
        p.setStrokeWidth(Math.max(0.6f, s.r * 0.16f));
        p.setColor(alpha(light(col, 0.4f), 0.55f));
        c.drawLine(x0 + nx * o2 + s.ax * s.r * 0.3f, y0 + ny * o2 + s.ay * s.r * 0.3f, x1 + nx * o2 - s.ax * s.r * 0.3f, y1 + ny * o2 - s.ay * s.r * 0.3f, p);
        if (rimDir != 0f && s.r > 2.5f) {                  // 1.0: the room's light catches the edge that faces it
            float rx = -s.ay, ry = s.ax;
            if (rx * rimDir < 0f) { rx = -rx; ry = -ry; }
            float o3 = s.r * 0.86f;
            p.setStrokeWidth(Math.max(0.7f, s.r * 0.2f));
            p.setColor(alpha(lightColor(), 0.32f));
            c.drawLine(x0 + rx * o3, y0 + ry * o3, x1 + rx * o3, y1 + ry * o3, p);
        }
        if (s.hl > s.r * 1.2f) {
            float mx = s.cx + s.ax * s.hl * 0.1f, my = s.cy + s.ay * s.hl * 0.1f;
            p.setColor(alpha(dark(col, 0.3f), 0.35f));
            c.drawLine(mx + nx * s.r * 0.6f, my + ny * s.r * 0.6f, mx + nx * s.r * 0.1f + s.ax * s.r * 0.25f, my + ny * s.r * 0.1f + s.ay * s.r * 0.25f, p);
        }
    }

    // ---------------------------------------------------------------- outfits V2 (humans) ---

    static final int TOP_TEE = 0, TOP_STRIPES = 1, TOP_HOODIE = 2, TOP_SHIRT = 3, TOP_PLAID = 4, TOP_JACKET = 5, TOP_PRINT = 6;
    static final int BOT_JEANS = 0, BOT_CHINOS = 1, BOT_CARGO = 2, BOT_SHORTS = 3;
    private static final int[] WIRES = {0xFFe0463c, 0xFFf2c200, 0xFF3aa0e0};
    private static final int[] GRADE_TOP = {0xFFffd7a0, 0xFFa0c8ff, 0xFF2a4aa8, 0xFFff9a40, 0xFFff40c0, 0xFFffb060, 0xFF90a8d0};
    static final int[] SHOE = {0xFF2b2b30, 0xFFe9e9ec, 0xFF5a3a24, 0xFF2f4f7a};

    /** A stable hash of the person's colours: the outfit survives saving and loading. */
    static int outfit(Person b) {
        int h = b.shirt * 31 + b.pants * 17 + b.hair * 7 + b.skin;
        h ^= (h >>> 13);
        h *= 0x5bd1e995;
        h ^= (h >>> 15);
        return h & 0x7fffffff;
    }
    static int topStyle(Person b) { return b.kind == Person.HUMAN ? (outfit(b) >> 3) % 7 : -1; }
    static int bottomStyle(Person b) { return b.kind == Person.HUMAN ? (outfit(b) >> 7) % 4 : -1; }
    static int hairStyle(Person b) { return b.kind == Person.HUMAN ? (outfit(b) >> 11) % 6 : 0; }
    static int shoeColor(Person b) { return b.kind == Person.HUMAN ? SHOE[(outfit(b) >> 15) % SHOE.length] : 0xFF2b2b30; }
    static boolean beard(Person b) { return b.kind == Person.HUMAN && ((outfit(b) >> 18) & 7) == 0 && b.scale > 0.8f; }

    private boolean flesh(Person b) { return b.fleshy(); }

    private void part(Draw2D c, Person b, int idx, int col) {
        if (b.gibbed[idx]) return;
        Shape s = b.rb[idx].shapes.get(0);
        boolean shaped = (idx == Person.CHEST || idx == Person.PELVIS) && humanoid(b) && detail;
        if (s.type == Shape.CAPSULE) { if (!shaped) limb(c, s, hurtColor(b, idx, col)); }
        else if (s.type == Shape.CIRCLE) circleShape(c, s, hurtColor(b, idx, col));
        if (detail && s.type == Shape.CAPSULE && !shaped && zoomNow >= 0.6f) fabric(c, b, idx, s, col);
        if (detail) { soaked(c, b, idx, s); torn(c, b, idx, s); rustPatches(c, b, idx, s); openFracture(c, b, idx, s); }
        wounds(c, b, idx);
    }

    /** Blood V3: clothes and skin soak up blood in dark blotches. */
    private void soaked(Draw2D c, Person b, int idx, Shape s) {
        float k = b.soak[idx];
        if (k < 0.04f || !gore || s.type != Shape.CAPSULE || b.frozenT > 0f) return;
        int col = b.kind == Person.ZOMBIE ? 0xFF2f5a14 : 0xFF5e0710;
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(col, 0.3f + 0.45f * Math.min(1f, k)));
        int n = 1 + (int) (Math.min(1f, k) * 3f);
        for (int i = 0; i < n; i++) {
            int h = (b.id * 131 + idx * 37 + i * 71) * 2654435;
            float t = ((h >>> 8) & 255) / 255f * 1.6f - 0.8f;
            float off = ((h >>> 17) & 255) / 255f - 0.5f;
            float r = s.r * (0.5f + 0.45f * Math.min(1f, k)) * (0.75f + ((h >>> 4) & 7) / 28f);
            float x = s.cx + s.ax * s.hl * t - s.ay * off * s.r * 0.5f, y = s.cy + s.ay * s.hl * t + s.ax * off * s.r * 0.5f;
            c.drawCircle(x, y, Math.min(r, s.r * 0.95f), p);
        }
    }

    /** VisceraBG 2: a broken limb of flesh shows the broken bone poking out through the skin. */
    private void openFracture(Draw2D c, Person b, int idx, Shape s) {
        if (!gore || !b.broken[idx] || s.type != Shape.CAPSULE || !flesh(b) || b.frozenT > 0f || idx == Person.CHEST || idx == Person.PELVIS) return;
        float nx = -s.ay, ny = s.ax;
        int side = (b.id + idx) % 2 == 0 ? 1 : -1;
        float mx = s.cx + s.ax * s.hl * 0.1f + nx * s.r * 0.7f * side, my = s.cy + s.ay * s.hl * 0.1f + ny * s.r * 0.7f * side;
        float tx = mx + nx * s.r * 1.5f * side + s.ax * s.r * 0.6f, ty = my + ny * s.r * 1.5f * side + s.ay * s.r * 0.6f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF8e1111); c.drawCircle(mx, my, s.r * 0.55f, p);
        p.setColor(alpha(0xFFa52531, 0.9f)); c.drawCircle(mx, my, s.r * 0.38f, p);
        poly[0] = mx - s.ax * s.r * 0.35f; poly[1] = my - s.ay * s.r * 0.35f;
        poly[2] = mx + s.ax * s.r * 0.35f; poly[3] = my + s.ay * s.r * 0.35f;
        poly[4] = tx; poly[5] = ty;
        p.setColor(0xFFefe9d6); c.drawPoly(poly, 3, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.9f); p.setColor(0xFF9d9682);
        c.drawLine(poly[0], poly[1], tx, ty, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF9a0c16, 0.85f)); c.drawCircle(tx - (tx - mx) * 0.35f, ty - (ty - my) * 0.35f, s.r * 0.16f, p);
    }

    /** Gore V4: a limb wrecked far beyond broken shows torn muscle and the bone inside. */
    private void torn(Draw2D c, Person b, int idx, Shape s) {
        if (!gore || s.type != Shape.CAPSULE || !flesh(b) || b.frozenT > 0f) return;
        float dmg = -b.hp[idx] / Person.maxHp(b, idx);
        if (dmg < 0.2f) return;
        float k = Math.min(1f, (dmg - 0.2f) * 1.8f);
        boolean z = b.kind == Person.ZOMBIE;
        float t0 = -0.15f - 0.55f * k, t1 = 0.2f + 0.5f * k;
        float x0 = s.cx + s.ax * s.hl * t0, y0 = s.cy + s.ay * s.hl * t0, x1 = s.cx + s.ax * s.hl * t1, y1 = s.cy + s.ay * s.hl * t1;
        float nx = -s.ay * s.r, ny = s.ax * s.r;
        p.setStyle(Paint.Style.STROKE);
        p.setColor(z ? 0xFF3f6420 : 0xFF6e0f18); p.setStrokeWidth(s.r * 1.55f); c.drawLine(x0, y0, x1, y1, p);
        p.setColor(z ? 0xFF5f8a32 : 0xFFa52531); p.setStrokeWidth(s.r * 1.15f); c.drawLine(x0, y0, x1, y1, p);
        boolean ft = fine(s.r, 2.6f);                      // 1.2: fibres, sheen and fat only when they are bigger than a pixel or so
        // fibres of the muscle
        p.setStrokeWidth(Math.max(0.7f, s.r * 0.12f)); p.setColor(alpha(z ? 0xFF2a4210 : 0xFF3f050a, 0.7f));
        if (ft) for (int i = -1; i <= 1; i++) c.drawLine(x0 + nx * i * 0.35f, y0 + ny * i * 0.35f, x1 + nx * i * 0.35f, y1 + ny * i * 0.35f, p);
        if (ft) {
            p.setColor(alpha(0xFFffffff, 0.22f)); p.setStrokeWidth(Math.max(0.8f, s.r * 0.18f));
            c.drawLine(x0 - nx * 0.5f, y0 - ny * 0.5f, x1 - nx * 0.5f, y1 - ny * 0.5f, p);
            // gore V7: a glint where the wet muscle catches the light, and yellow fat at the torn edges
            p.setColor(alpha(0xFFffffff, 0.45f)); p.setStrokeWidth(Math.max(0.6f, s.r * 0.08f));
            c.drawLine(x0 + (x1 - x0) * 0.2f - nx * 0.42f, y0 + (y1 - y0) * 0.2f - ny * 0.42f, x0 + (x1 - x0) * 0.55f - nx * 0.42f, y0 + (y1 - y0) * 0.55f - ny * 0.42f, p);
        }
        if (!z && ft) {
            p.setColor(alpha(0xFFe8c27a, 0.8f)); p.setStrokeWidth(Math.max(0.8f, s.r * 0.16f));
            c.drawLine(x0 + nx * 0.72f, y0 + ny * 0.72f, x1 + nx * 0.72f, y1 + ny * 0.72f, p);
            c.drawLine(x0 - nx * 0.72f, y0 - ny * 0.72f, x1 - nx * 0.72f, y1 - ny * 0.72f, p);
        }
        if (k > 0.3f) {
            // the bone, with knobbly ends, cracked through when the part is broken
            float bx0 = x0 + (x1 - x0) * 0.12f, by0 = y0 + (y1 - y0) * 0.12f, bx1 = x1 - (x1 - x0) * 0.08f, by1 = y1 - (y1 - y0) * 0.08f;
            p.setColor(0xFF9d9682); p.setStrokeWidth(s.r * 0.62f); c.drawLine(bx0, by0, bx1, by1, p);
            p.setColor(0xFFefe9d6); p.setStrokeWidth(s.r * 0.45f); c.drawLine(bx0, by0, bx1, by1, p);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFefe9d6);
            c.drawCircle(bx1 + nx * 0.18f, by1 + ny * 0.18f, s.r * 0.3f, p); c.drawCircle(bx1 - nx * 0.18f, by1 - ny * 0.18f, s.r * 0.3f, p);
            if (b.broken[idx]) {
                float mx = (bx0 + bx1) * 0.5f, my = (by0 + by1) * 0.5f;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, s.r * 0.14f)); p.setColor(0xFF4a0a0e);
                c.drawLine(mx - nx * 0.3f, my - ny * 0.3f, mx + nx * 0.1f + s.ax * 3f, my + ny * 0.1f + s.ay * 3f, p);
                c.drawLine(mx + nx * 0.1f + s.ax * 3f, my + ny * 0.1f + s.ay * 3f, mx + nx * 0.3f, my + ny * 0.3f, p);
            }
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void foot(Draw2D c, Person b, int idx) {
        if (b.gibbed[idx]) return;
        Shape s = b.rb[idx].shapes.get(0);
        int shoe = b.kind == Person.SKELETON ? 0xFFe9e5d3 : (b.kind == Person.ROBOT ? 0xFF5d6670 : shoeColor(b));
        limb(c, s, hurtColor(b, idx, shoe));
        if (detail && b.kind == Person.HUMAN && b.frozenT <= 0f) {
            // the sole and the laces, in the shoe's own frame
            local(c, s.cx, s.cy, (float) Math.atan2(s.ay, s.ax));
            float ext = s.hl + s.r * 0.75f, up = b.dir * s.ax >= 0f ? 1f : -1f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s.r * 0.42f); p.setColor(shoe == SHOE[1] ? 0xFFc9302c : 0xFFe9e5dc);
            c.drawLine(-ext, s.r * 0.62f * up, ext, s.r * 0.62f * up, p);
            p.setStrokeWidth(Math.max(0.8f, s.r * 0.16f)); p.setColor(shoe == SHOE[1] ? 0xFF8a929c : alpha(0xFFffffff, 0.6f));
            float fwd = b.dir * (s.ax >= 0f ? 1f : -1f);
            for (int i = 0; i < 2; i++) { float lx = fwd * (s.hl * 0.05f + i * s.r * 0.5f); c.drawLine(lx, -s.r * 0.75f * up, lx + fwd * s.r * 0.25f, -s.r * 0.35f * up, p); }
            p.setStyle(Paint.Style.FILL);
            c.restore();
        }
        soaked(c, b, idx, s);
        wounds(c, b, idx);
    }

    /** Bullet holes, cuts, burns and bruises in the part's own frame; open wounds drip while they bleed. */
    private void wounds(Draw2D c, Person b, int idx) {
        if (b.nw == 0) return;
        Shape s = b.rb[idx].shapes.get(0);
        boolean open = false;
        boolean metal = b.kind == Person.ROBOT, bone = b.kind == Person.SKELETON, z = b.kind == Person.ZOMBIE;
        int deep0 = metal ? 0xFF15171b : (bone ? 0xFF4a4536 : (z ? 0xFF2c4a14 : (gore ? 0xFF4a060b : 0xFF2e2e33)));
        int red0 = metal ? 0xFF3a3f47 : (bone ? 0xFF8d8774 : (z ? 0xFF4f8a2a : (gore ? 0xFF9a1018 : 0xFF5d5d66)));
        int deep = deep0, red = red0;
        boolean drips = gore && flesh(b) && b.frozenT <= 0f && detail, dropsOn = drips;
        float dropX = s.ay, dropY = s.ax;                 // world "down" in the shape's frame
        float bleed = Math.min(1f, b.bleed[idx] / 8f + b.soak[idx] * 0.6f);
        for (int i = 0; i < b.nw; i++) {
            if (b.wpart[i] != idx || b.ws[i] <= 0f) continue;
            if (!open) { local(c, s.cx, s.cy, (float) Math.atan2(s.ay, s.ax)); open = true; }
            float u = b.wu[i], v = b.wv[i], r = b.ws[i];
            boolean fw = fine(r, 1.8f);
            float age = b.wt[i], clot = Math.min(1f, age / 45f), fresh = Math.max(0f, 1f - age / 4f);
            // gore V6: wounds clot and darken, and a fresh one is wet and glossy
            if (gore && flesh(b)) { red = mix(red0, z ? 0xFF2c4616 : 0xFF3a0a0c, clot * 0.8f); deep = mix(deep0, 0xFF1a0305, clot * 0.6f); }
            if (age > 25f) dropsOn = false; else dropsOn = drips;
            p.setStyle(Paint.Style.FILL);
            switch (b.wkind[i]) {
                case Person.W_HOLE:
                    if (dropsOn && bleed > 0.05f) {
                        float len = r * (1.5f + 3.5f * bleed);
                        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.2f, r * 0.55f)); p.setColor(alpha(red, 0.9f));
                        c.drawLine(u, v, u + dropX * len, v + dropY * len, p);
                        p.setStyle(Paint.Style.FILL); c.drawCircle(u + dropX * len, v + dropY * len, Math.max(0.9f, r * 0.38f), p);
                    }
                    if (gore && flesh(b) && fw) {
                        if (age > 3f && age < 120f) { p.setColor(alpha(0xFFc0504a, 0.22f * Math.min(1f, (age - 3f) / 10f))); c.drawCircle(u, v, r * 2.3f, p); }   // the skin swells and reddens around it
                        p.setColor(alpha(0xFF3a1208, 0.45f)); c.drawCircle(u, v, r * 1.6f, p);
                    }
                    p.setColor(red); c.drawCircle(u, v, r * 1.25f, p);
                    p.setColor(deep); c.drawCircle(u, v, r * 0.75f, p);
                    if (gore && flesh(b) && fresh > 0f && fw) { p.setColor(alpha(0xFFffd0d0, 0.5f * fresh)); c.drawCircle(u - r * 0.3f, v - r * 0.3f, r * 0.25f, p); }
                    if (metal) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1f); p.setColor(0xFFb5bcc6); c.drawCircle(u, v, r * 1.3f, p); }
                    break;
                case Person.W_CUT: {
                    float dx = (float) Math.cos(b.wa[i]) * r, dy = (float) Math.sin(b.wa[i]) * r;
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(Math.max(2f, r * 0.5f)); p.setColor(red);
                    c.drawLine(u - dx, v - dy, u + dx, v + dy, p);
                    p.setStrokeWidth(Math.max(1f, r * 0.2f)); p.setColor(deep);
                    c.drawLine(u - dx * 0.8f, v - dy * 0.8f, u + dx * 0.8f, v + dy * 0.8f, p);
                    if (gore && flesh(b) && detail && fw) {
                        // the skin curls back at the edges
                        p.setStrokeWidth(Math.max(0.8f, r * 0.12f)); p.setColor(alpha(0xFFf0c8b0, 0.55f));
                        c.drawLine(u - dx * 0.9f - dy * 0.3f, v - dy * 0.9f + dx * 0.3f, u + dx * 0.9f - dy * 0.3f, v + dy * 0.9f + dx * 0.3f, p);
                        c.drawLine(u - dx * 0.9f + dy * 0.3f, v - dy * 0.9f - dx * 0.3f, u + dx * 0.9f + dy * 0.3f, v + dy * 0.9f - dx * 0.3f, p);
                        if (fresh > 0f) { p.setColor(alpha(0xFFffffff, 0.4f * fresh)); c.drawLine(u - dx * 0.5f, v - dy * 0.5f - 0.8f, u + dx * 0.2f, v + dy * 0.2f - 0.8f, p); }
                    }
                    if (dropsOn && bleed > 0.05f) {
                        p.setStrokeWidth(Math.max(1f, r * 0.25f)); p.setColor(alpha(red, 0.85f));
                        for (int k = -1; k <= 1; k += 2) { float len = r * (0.8f + 2.2f * bleed) * (k < 0 ? 0.7f : 1f); c.drawLine(u + dx * 0.5f * k, v + dy * 0.5f * k, u + dx * 0.5f * k + dropX * len, v + dy * 0.5f * k + dropY * len, p); }
                    }
                    break;
                }
                case Person.W_BURN:
                    p.setColor(alpha(0xFF16120f, 0.55f)); c.drawCircle(u, v, r, p);
                    p.setColor(alpha(0xFF2a1e17, 0.5f)); c.drawCircle(u + r * 0.3f, v - r * 0.2f, r * 0.55f, p);
                    if (gore && flesh(b)) { p.setColor(alpha(0xFFb0402a, 0.35f)); c.drawCircle(u - r * 0.2f, v + r * 0.1f, r * 0.35f, p); }
                    break;
                default:
                    {
                        int bc = age < 15f ? 0xFF5a2a5e : (age < 40f ? mix(0xFF5a2a5e, 0xFF3a4a7a, (age - 15f) / 25f) : mix(0xFF3a4a7a, 0xFF8a8a3a, Math.min(1f, (age - 40f) / 40f)));
                        p.setColor(alpha(metal ? 0xFF1b1d22 : bc, 0.32f)); c.drawCircle(u, v, r, p);
                    }
                    p.setColor(alpha(metal ? 0xFF1b1d22 : 0xFF7a3a2a, 0.18f)); c.drawCircle(u + r * 0.2f, v, r * 0.6f, p);
            }
        }
        if (open) c.restore();
        p.setStyle(Paint.Style.FILL);
    }

    private void hand(Draw2D c, Person b, int idx) {
        if (b.gibbed[idx]) return;
        RB r = b.rb[idx];
        float hl = r.shapes.get(0).hl, rad = r.shapes.get(0).r;
        float hx = r.localToWorldX(0, hl), hy = r.localToWorldY(0, hl);
        float ux = -(float) Math.sin(r.a), uy = (float) Math.cos(r.a);       // elbow -> wrist
        float nx = -uy, ny = ux, sc = b.scale;
        p.setStyle(Paint.Style.FILL);
        int skin = bodyColor(b, b.skin);
        if (b.kind == Person.RUSTMAN) {
            // claws: three long curved blades, rusty at the base and steel at the tip
            for (int k = -1; k <= 1; k++) {
                float bx = hx + nx * k * rad * 0.7f, by = hy + ny * k * rad * 0.7f;
                float len = (24f - Math.abs(k) * 4f) * sc;
                float tx = bx + ux * len + nx * k * 3f * sc, ty = by + uy * len + ny * k * 3f * sc;
                poly[0] = bx + nx * 2.2f * sc; poly[1] = by + ny * 2.2f * sc;
                poly[2] = tx; poly[3] = ty;
                poly[4] = bx - nx * 2.2f * sc; poly[5] = by - ny * 2.2f * sc;
                p.setColor(0xFF2a2018); c.drawPoly(poly, 3, p);
                poly[0] = bx + nx * 1.3f * sc; poly[1] = by + ny * 1.3f * sc;
                poly[2] = tx - ux * 1.5f; poly[3] = ty - uy * 1.5f;
                poly[4] = bx - nx * 1.3f * sc; poly[5] = by - ny * 1.3f * sc;
                p.setColor(k == 0 ? 0xFFd9d3c4 : 0xFFb9b19c); c.drawPoly(poly, 3, p);
                p.setColor(alpha(0xFFb5651d, 0.7f));
                poly[0] = bx + nx * 1.3f * sc; poly[1] = by + ny * 1.3f * sc;
                poly[2] = bx + ux * len * 0.4f; poly[3] = by + uy * len * 0.4f;
                poly[4] = bx - nx * 1.3f * sc; poly[5] = by - ny * 1.3f * sc;
                c.drawPoly(poly, 3, p);
            }
        } else if (detail && b.kind != Person.ROBOT && b.kind != Person.SKELETON) {
            // fingers fan out a little, and the thumb sticks out on the front side
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.4f, rad * 0.55f));
            p.setColor(dark(skin, 0.55f));
            for (int k = -1; k <= 1; k++) c.drawLine(hx, hy, hx + ux * rad * 1.5f + nx * k * rad * 0.45f, hy + uy * rad * 1.5f + ny * k * rad * 0.45f, p);
            p.setStrokeWidth(Math.max(1f, rad * 0.38f));
            p.setColor(skin);
            for (int k = -1; k <= 1; k++) c.drawLine(hx, hy, hx + ux * rad * 1.5f + nx * k * rad * 0.45f, hy + uy * rad * 1.5f + ny * k * rad * 0.45f, p);
            float side = b.dir * (r.shapes.get(0).ax >= 0f ? 1f : 1f);
            p.setStrokeWidth(Math.max(1.2f, rad * 0.45f)); p.setColor(skin);
            c.drawLine(hx, hy, hx + ux * rad * 0.7f + nx * side * rad * 1.15f, hy + uy * rad * 0.7f + ny * side * rad * 1.15f, p);
            p.setStyle(Paint.Style.FILL);
        }
        p.setColor(dark(skin, 0.5f));
        c.drawCircle(hx, hy, rad * 1.15f + 0.9f, p);
        p.setColor(skin);
        c.drawCircle(hx, hy, rad * 1.15f, p);
        if (detail && b.kind != Person.ROBOT && b.kind != Person.SKELETON) {
            float tx = r.localToWorldX(b.dir * rad * 0.7f, hl - rad * 0.2f), ty = r.localToWorldY(b.dir * rad * 0.7f, hl - rad * 0.2f);
            p.setColor(dark(skin, 0.12f)); c.drawCircle(tx, ty, rad * 0.45f, p);
        }
    }

    /** Trousers V2: jeans seams and pockets, chino creases, cargo pockets, shorts cuffs. */
    private void legDetail(Draw2D c, Person b, int idx) {
        int st = bottomStyle(b);
        if (st < 0 || b.gibbed[idx] || !detail || b.frozenT > 0f) return;
        RB rb = b.rb[idx];
        Shape s = rb.shapes.get(0);
        float hl = s.hl, r = s.r;
        int d = b.dir;
        local(c, s.cx, s.cy, (float) Math.atan2(s.ay, s.ax));
        // along +x of this frame is down the leg (hip -> knee)
        int col = bodyColor(b, b.pants);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        float back = -d * r * 0.55f;
        if (st == BOT_JEANS) {
            p.setStrokeWidth(1.1f); p.setColor(alpha(0xFFd9b46a, 0.55f));
            c.drawLine(-hl, back, hl + r * 0.6f, back, p);
            if (idx == Person.THIGH_F) { rf.set(-hl - r * 0.3f, d * r * 0.05f - r * 0.4f, -hl + r * 0.9f, d * r * 0.05f + r * 0.4f); c.drawArc(rf, d > 0 ? 270f : 0f, 90f, false, p); }
            p.setColor(alpha(dark(col, 0.35f), 0.7f)); p.setStrokeWidth(1.4f);
            c.drawLine(-hl * 0.3f, back + d * 1.5f, hl * 0.5f, back + d * 1.2f, p);
        } else if (st == BOT_CHINOS) {
            p.setStrokeWidth(1.2f); p.setColor(alpha(light(col, 0.25f), 0.7f));
            c.drawLine(-hl, d * r * 0.25f, hl + r * 0.7f, d * r * 0.25f, p);
        } else if (st == BOT_CARGO) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(dark(col, 0.25f)); rf.set(-hl * 0.15f, -r * 0.55f, hl * 0.6f, r * 0.45f); c.drawRoundRect(rf, 2f, 2f, p);
            p.setColor(dark(col, 0.12f)); rf.set(-hl * 0.15f, -r * 0.55f, hl * 0.05f, r * 0.45f); c.drawRect(rf, p);
            p.setColor(0xFF2b2b30); c.drawCircle(-hl * 0.05f, -r * 0.05f, 1f, p);
        } else if (st == BOT_SHORTS) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(dark(col, 0.22f)); rf.set(hl + r * 0.3f, -r * 1.02f, hl + r * 0.95f, r * 1.02f); c.drawRect(rf, p);
        }
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }

    /** Gore V5: a chest torn open shows the ribs, the lungs and a beating heart with its vessels. */
    private void ribcage(Draw2D c, Person b) {
        if (!gore || !flesh(b) || b.gibbed[Person.CHEST] || !detail || b.frozenT > 0f) return;
        float dmg = -b.hp[Person.CHEST] / Person.maxHp(b, Person.CHEST);
        if (dmg < 0.4f) return;
        float k = Math.min(1f, (dmg - 0.4f) * 2.2f), s = b.scale;
        boolean z = b.kind == Person.ZOMBIE;
        RB ch = b.rb[Person.CHEST];
        int d = b.dir;
        float hl = 22f * s, hw = 11.5f * s;
        local(c, ch.x, ch.y, ch.a);
        p.setStyle(Paint.Style.FILL);
        // the open cavity: dark red, fading in
        p.setColor(alpha(z ? 0xFF22350f : 0xFF3a0509, 0.55f + 0.4f * k));
        rf.set(-hw * 0.85f, -hl * 0.8f, hw * 0.85f, hl * 0.45f); c.drawRoundRect(rf, hw * 0.4f, hw * 0.4f, p);
        // lungs
        p.setColor(z ? 0xFF7f9a58 : 0xFFd98a98);
        rf.set(-hw * 0.78f, -hl * 0.72f, -hw * 0.05f, hl * 0.2f); c.drawOval(rf, p);
        rf.set(hw * 0.05f, -hl * 0.72f, hw * 0.78f, hl * 0.2f); c.drawOval(rf, p);
        p.setColor(alpha(0xFFffffff, 0.2f));
        rf.set(-hw * 0.6f, -hl * 0.65f, -hw * 0.35f, -hl * 0.25f); c.drawOval(rf, p);
        rf.set(hw * 0.25f, -hl * 0.65f, hw * 0.5f, -hl * 0.25f); c.drawOval(rf, p);
        // the windpipe and the big vessels
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * s); p.setColor(0xFFe9d9c4);
        c.drawLine(0, -hl * 0.95f, 0, -hl * 0.4f, p);
        p.setStrokeWidth(1.6f * s); p.setColor(z ? 0xFF4a6a22 : 0xFF8e0f1c);
        c.drawLine(d * hw * 0.1f, -hl * 0.45f, d * hw * 0.05f, -hl * 0.78f, p);
        p.setColor(z ? 0xFF55713a : 0xFF3a5a9a);
        c.drawLine(-d * hw * 0.1f, -hl * 0.4f, -d * hw * 0.12f, -hl * 0.75f, p);
        // the heart, beating while they live
        float pulse = b.dead ? 1f : 1f + 0.16f * Math.max(0f, (float) Math.sin(time * 9f + b.id));
        float hx = d * hw * 0.12f, hy = -hl * 0.12f, hr = hw * 0.3f * pulse;
        p.setStyle(Paint.Style.FILL);
        p.setColor(z ? 0xFF4a6a22 : 0xFF7a0f1a); c.drawCircle(hx, hy, hr + 1.2f * s, p);
        p.setColor(z ? 0xFF6f9038 : 0xFFc2202f); c.drawCircle(hx, hy, hr, p);
        poly[0] = hx - hr * 0.9f; poly[1] = hy + hr * 0.4f; poly[2] = hx + hr * 0.9f; poly[3] = hy + hr * 0.4f; poly[4] = hx; poly[5] = hy + hr * 1.5f;
        c.drawPoly(poly, 3, p);
        p.setColor(alpha(0xFFffffff, 0.3f)); c.drawCircle(hx - hr * 0.35f, hy - hr * 0.35f, hr * 0.28f, p);
        // ribs curving over everything, and the breastbone
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.BUTT);
        for (int i = 0; i < 4; i++) {
            float y = -hl * 0.62f + i * hl * 0.26f;
            p.setStrokeWidth(2.6f * s); p.setColor(0xFF8d8774);
            rf.set(-hw * 0.95f, y - hl * 0.2f, hw * 0.95f, y + hl * 0.12f); c.drawArc(rf, 10f, 160f, false, p);
            p.setStrokeWidth(1.7f * s); p.setColor(0xFFefe9d6);
            c.drawArc(rf, 12f, 156f, false, p);
        }
        p.setStrokeWidth(3f * s); p.setColor(0xFFd9d3bf);
        c.drawLine(0, -hl * 0.8f, 0, hl * 0.3f, p);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }

    /** Gore V4: a torn-open belly spills the intestines, which swing as the body moves. */
    private void intestines(Draw2D c, Person b) {
        if (!gore || !flesh(b) || b.gibbed[Person.PELVIS] || !detail || b.frozenT > 0f) return;
        float hc = -b.hp[Person.CHEST] / Person.maxHp(b, Person.CHEST), hp = -b.hp[Person.PELVIS] / Person.maxHp(b, Person.PELVIS);
        if (!(b.gibbed[Person.CHEST] || hc > 0.55f || hp > 0.55f)) return;
        RB pel = b.rb[Person.PELVIS];
        float s = b.scale;
        int gut = b.kind == Person.ZOMBIE ? 0xFF8aa86a : 0xFFd9808d;
        for (int strand = 0; strand < 2; strand++) {
            float x = pel.localToWorldX(b.dir * (4f + strand * 3f) * s, -8f * s), y = pel.localToWorldY(b.dir * (4f + strand * 3f) * s, -8f * s);
            int n = strand == 0 ? 8 : 5, k = 0;
            big[k++] = x; big[k++] = y;
            for (int i = 1; i <= n; i++) {
                float sway = (float) Math.sin(time * 2.3f + i * 0.8f + b.id + strand * 2f) * 3.5f * s;
                x += b.dir * (i < 3 ? 3.5f : -1f) * s + sway * 0.45f;
                y += 6.2f * s;
                big[k++] = x; big[k++] = y;
            }
            for (int pass = 0; pass < 3; pass++) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth((pass == 0 ? 7f : (pass == 1 ? 5.4f : 1.6f)) * s);
                p.setColor(pass == 0 ? dark(gut, 0.55f) : (pass == 1 ? gut : alpha(0xFFffffff, 0.35f)));
                for (int i = 2; i < k; i += 2) c.drawLine(big[i - 2] - (pass == 2 ? 1.2f * s : 0f), big[i - 1], big[i] - (pass == 2 ? 1.2f * s : 0f), big[i + 1], p);
            }
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** Gore V4 stumps: skin, raw flesh, a ring of fat, the bone sticking out and torn strands hanging. */
    private void stumps(Draw2D c, Person b) {
        p.setStyle(Paint.Style.FILL);
        for (int j = 0; j < Person.NJOINTS; j++) {
            if (!b.severed[j]) continue;
            Joint jn = b.jt[j];
            boolean meat = flesh(b) && gore;
            boolean z = b.kind == Person.ZOMBIE;
            int stump = flesh(b) ? (z ? 0xFF3b6e1a : 0xFF8e1111) : 0xFF6b6f78;
            float r = (j == Person.NECK ? 4.8f : 4.3f) * b.scale;
            boolean fineSt = fine(r, 2.6f);
            for (int side = 0; side < 2; side++) {
                RB body = side == 0 ? jn.a : jn.b;
                if (body == null || gibbedBody(b, body)) continue;
                float x = side == 0 ? jn.anchorAX() : jn.anchorBX(), y = side == 0 ? jn.anchorAY() : jn.anchorBY();
                float ox = x - body.x, oy = y - body.y, ol = (float) Math.hypot(ox, oy) + 1e-3f;
                ox /= ol; oy /= ol;
                if (meat && detail && fineSt) {
                    // torn strands hanging down
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f * b.scale); p.setColor(z ? 0xFF2f5a14 : 0xFF6e0a12);
                    for (int k = 0; k < 2; k++) {
                        float sway = (float) Math.sin(time * 3f + j + k * 1.7f) * 2.5f * b.scale;
                        float ln = (5f + k * 3f) * b.scale;
                        c.drawLine(x + ox * r * 0.6f, y + oy * r * 0.6f, x + ox * r * 0.6f + sway, y + oy * r * 0.6f + ln, p);
                    }
                    p.setStyle(Paint.Style.FILL);
                }
                if (meat && detail && fineSt) {
                    // gore V7: a ragged rim of torn skin around the stump
                    p.setStyle(Paint.Style.FILL); p.setColor(z ? 0xFF6f8f4a : bodyColor(b, b.skin));
                    for (int k = 0; k < 9; k++) {
                        float a0 = k * 0.698f + j * 0.37f, ln = r * (1.25f + ((k * 7 + j * 3) % 4) * 0.12f);
                        poly[0] = x + (float) Math.cos(a0 - 0.28f) * r * 0.95f; poly[1] = y + (float) Math.sin(a0 - 0.28f) * r * 0.95f;
                        poly[2] = x + (float) Math.cos(a0) * ln; poly[3] = y + (float) Math.sin(a0) * ln;
                        poly[4] = x + (float) Math.cos(a0 + 0.28f) * r * 0.95f; poly[5] = y + (float) Math.sin(a0 + 0.28f) * r * 0.95f;
                        c.drawPoly(poly, 3, p);
                    }
                }
                p.setColor(dark(stump, 0.35f)); c.drawCircle(x, y, r + 1.2f, p);
                p.setColor(stump); c.drawCircle(x, y, r, p);
                if (meat && detail) {
                    // muscle bundles seen end-on and a wet sheen
                    p.setColor(z ? 0xFF2f5a14 : 0xFF6e0a12);
                    if (fineSt) {
                        for (int k = 0; k < 5; k++) { float a0 = k * 1.256f + j; c.drawCircle(x + (float) Math.cos(a0) * r * 0.55f, y + (float) Math.sin(a0) * r * 0.55f, r * 0.2f, p); }
                        p.setColor(alpha(0xFFffffff, 0.35f)); c.drawCircle(x - r * 0.35f, y - r * 0.4f, r * 0.18f, p);
                    }
                    if (!z && b.blood > 10f && b.frozenT <= 0f) {
                        // a drop gathers at the lowest point of the stump and falls, again and again
                        float ph = (time * 1.4f + j * 0.37f) % 1f;
                        p.setColor(alpha(0xFF9a0c16, 0.9f * (1f - ph * 0.6f)));
                        c.drawCircle(x, y + r + ph * 9f * b.scale, (0.9f + 0.8f * (1f - ph)) * b.scale, p);
                    }
                }
                if (meat) {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.24f); p.setColor(z ? 0xFFb8c27a : 0xFFe8c27a);
                    c.drawCircle(x, y, r * 0.78f, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(z ? 0xFF4f8a2a : 0xFFb5202c); c.drawCircle(x - ox * r * 0.2f, y - oy * r * 0.2f, r * 0.45f, p);
                    if (j != Person.WAIST) {
                        // the bone pokes out of the stump
                        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.5f); p.setColor(0xFFefe9d6);
                        c.drawLine(x, y, x + ox * r * 1.25f, y + oy * r * 1.25f, p);
                        p.setStyle(Paint.Style.FILL);
                        c.drawCircle(x + ox * r * 1.3f, y + oy * r * 1.3f, r * 0.33f, p);
                        p.setColor(0xFF8e1111); c.drawCircle(x, y, r * 0.14f, p);
                    }
                } else if (b.organic()) { p.setColor(0xFFe9e2cf); c.drawCircle(x, y, r * 0.35f, p); }
                else if (b.kind == Person.ROBOT && detail) {
                    // torn wires
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f);
                    int[] wc = WIRES;
                    for (int k = 0; k < 3; k++) {
                        float a2 = (k - 1) * 0.5f, cs = (float) Math.cos(a2), sn = (float) Math.sin(a2);
                        float wx = ox * cs - oy * sn, wy = ox * sn + oy * cs;
                        p.setColor(wc[k]); c.drawLine(x, y, x + wx * r * 1.6f, y + wy * r * 1.6f + 2f, p);
                    }
                    p.setStyle(Paint.Style.FILL);
                }
            }
        }
    }

    private boolean humanoid(Person b) { return b.kind != Person.SKELETON && b.kind != Person.ROBOT; }

    /** Model V3: the neck, a shaped torso with shoulders and a narrower waist, and wider hips, over the plain capsules. */
    private void bodyShape(Draw2D c, Person b) {
        if (!humanoid(b) || !detail) return;
        float s = b.scale;
        int d = b.dir;
        neck(c, b);
        if (!b.gibbed[Person.PELVIS]) hips(c, b);
        if (!b.gibbed[Person.CHEST]) {
            RB ch = b.rb[Person.CHEST];
            float hl = 22f * s, hw = 11.5f * s;
            local(c, ch.x, ch.y, ch.a);
            int col = hurtColor(b, Person.CHEST, b.shirt);
            if (b.kind == Person.RUSTMAN) hw *= 1.12f;
            float[] px = {-hw * 1.2f, -hw * 0.88f, hw * 0.88f, hw * 1.2f, hw * 1.0f, hw * 0.84f, -hw * 0.84f, -hw * 1.0f};
            float[] py = {-hl * 0.86f, -hl * 1.06f, -hl * 1.06f, -hl * 0.86f, hl * 0.5f, hl * 1.02f, hl * 1.02f, hl * 0.5f};
            p.setStyle(Paint.Style.FILL);
            for (int pass = 0; pass < 2; pass++) {
                float k = pass == 0 ? 1.08f : 1f;
                for (int i = 0; i < 8; i++) { poly[i * 2] = px[i] * k; poly[i * 2 + 1] = py[i] * k; }
                p.setColor(pass == 0 ? dark(col, 0.62f) : col);
                c.drawPoly(poly, 8, p);
            }
            // a lit shoulder and a shaded back
            p.setColor(alpha(0xFFffffff, 0.13f));
            rf.set(-hw * 1.05f, -hl * 1.0f, hw * 1.0f, -hl * 0.78f); c.drawRoundRect(rf, 3f * s, 3f * s, p);
            p.setColor(alpha(0xFF000000, 0.14f));
            if (d > 0) rf.set(-hw * 1.02f, -hl * 0.8f, -hw * 0.45f, hl * 0.95f); else rf.set(hw * 0.45f, -hl * 0.8f, hw * 1.02f, hl * 0.95f);
            c.drawRect(rf, p);
            c.restore();
        }
    }

    private void hips(Draw2D c, Person b) {
        float s = b.scale;
        {
            RB pel = b.rb[Person.PELVIS];
            local(c, pel.x, pel.y, pel.a);
            int col = hurtColor(b, Person.PELVIS, b.pants);
            float[] px = {-11.5f, 11.5f, 12.8f, 8f, -8f, -12.8f};
            float[] py = {-11f, -11f, 3f, 12.5f, 12.5f, 3f};
            p.setStyle(Paint.Style.FILL);
            for (int pass = 0; pass < 2; pass++) {
                float k = pass == 0 ? 1.1f : 1f;
                for (int i = 0; i < 6; i++) { poly[i * 2] = px[i] * s * k; poly[i * 2 + 1] = py[i] * s * k; }
                p.setColor(pass == 0 ? dark(col, 0.62f) : col);
                c.drawPoly(poly, 6, p);
            }
            c.restore();
        }
    }

    private void neck(Draw2D c, Person b) {
        if (!humanoid(b) || b.gibbed[Person.CHEST] || b.gibbed[Person.HEAD] || b.severed[Person.NECK]) return;
        RB ch = b.rb[Person.CHEST];
        float s = b.scale;
        local(c, ch.x, ch.y, ch.a);
        int col = hurtColor(b, Person.HEAD, b.skin);
        p.setStyle(Paint.Style.FILL);
        p.setColor(dark(col, 0.62f)); rf.set(-4.6f * s, -32f * s, 4.6f * s, -15f * s); c.drawRoundRect(rf, 2f * s, 2f * s, p);
        p.setColor(dark(col, 0.15f)); rf.set(-3.4f * s, -32f * s, 3.4f * s, -16f * s); c.drawRoundRect(rf, 1.5f * s, 1.5f * s, p);
        c.restore();
    }

    private boolean rustLook(Person b) { return b.kind == Person.RUSTMAN || b.rustT >= 0f; }

    /** Rust spreading over the body (blotches that grow with the infection) and the permanent crust of a Rust Man. */
    private void rustPatches(Draw2D c, Person b, int idx, Shape s) {
        if (!rustLook(b) || s.type != Shape.CAPSULE) return;
        float k = b.kind == Person.RUSTMAN ? 1f : Math.max(0f, Math.min(1f, 1f - b.rustT / 7f));
        if (k < 0.08f) return;
        int n = 1 + (int) (k * 3f);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) {
            int h = (b.id * 197 + idx * 41 + i * 83) * 2654435;
            float t = ((h >>> 8) & 255) / 255f * 1.6f - 0.8f, off = ((h >>> 17) & 255) / 255f - 0.5f;
            float r = s.r * (0.3f + 0.45f * k) * (0.7f + ((h >>> 4) & 7) / 20f);
            float x = s.cx + s.ax * s.hl * t - s.ay * off * s.r * 0.6f, y = s.cy + s.ay * s.hl * t + s.ax * off * s.r * 0.6f;
            p.setColor(alpha(i % 2 == 0 ? 0xFF8a3a10 : 0xFFc9772a, 0.55f + 0.3f * k));
            c.drawCircle(x, y, Math.min(r, s.r * 0.9f), p);
            p.setColor(alpha(0xFF3a1a08, 0.5f));
            c.drawCircle(x + r * 0.25f, y + r * 0.2f, r * 0.4f, p);
        }
        if (b.kind == Person.RUSTMAN) {
            // rivets along the limb
            p.setColor(0xFF2a1a10);
            for (int i = -1; i <= 1; i += 2) c.drawCircle(s.cx + s.ax * s.hl * 0.5f * i, s.cy + s.ay * s.hl * 0.5f * i, Math.max(0.9f, s.r * 0.13f), p);
        }
    }

    /** The Rust Man's armour: shoulder spikes, a riveted plate with glowing cracks and a jagged spine. */
    private void rustPlates(Draw2D c, Person b) {
        if (b.kind != Person.RUSTMAN || b.gibbed[Person.CHEST]) return;
        float s = b.scale;
        int d = b.dir;
        RB ch = b.rb[Person.CHEST];
        float hl = 22f * s, hw = 11.5f * s * 1.12f;
        local(c, ch.x, ch.y, ch.a);
        p.setStyle(Paint.Style.FILL);
        // shoulder spikes
        for (int side = -1; side <= 1; side += 2) {
            float sx = side * hw * 1.1f;
            poly[0] = sx - side * 1f * s; poly[1] = -hl * 0.78f; poly[2] = sx + side * 9f * s; poly[3] = -hl * 1.5f; poly[4] = sx - side * 5f * s; poly[5] = -hl * 1.0f;
            p.setColor(0xFF2a1a10); c.drawPoly(poly, 3, p);
            poly[0] = sx - side * 0.5f * s; poly[1] = -hl * 0.8f; poly[2] = sx + side * 7f * s; poly[3] = -hl * 1.42f; poly[4] = sx - side * 4f * s; poly[5] = -hl * 1.0f;
            p.setColor(0xFF8a4a1f); c.drawPoly(poly, 3, p);
        }
        // the plate
        p.setColor(0xFF2a1a10); rf.set(-hw * 0.8f - 1.2f, -hl * 0.6f - 1.2f, hw * 0.8f + 1.2f, hl * 0.4f + 1.2f); c.drawRoundRect(rf, 3f * s, 3f * s, p);
        p.setColor(0xFF7a3a14); rf.set(-hw * 0.8f, -hl * 0.6f, hw * 0.8f, hl * 0.4f); c.drawRoundRect(rf, 3f * s, 3f * s, p);
        p.setColor(0xFF9a5524); rf.set(-hw * 0.7f, -hl * 0.55f, hw * 0.1f, -hl * 0.05f); c.drawRoundRect(rf, 2f * s, 2f * s, p);
        p.setColor(0xFF2a1a10);
        for (int i = 0; i < 4; i++) c.drawCircle((i & 1) == 0 ? -hw * 0.62f : hw * 0.62f, -hl * 0.45f + (i / 2) * hl * 0.7f, 1.2f * s, p);
        // glowing cracks
        c.emissive(!b.dead);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f * s); p.setColor(b.dead ? 0xFF5a3a20 : 0xFFff7a1a);
        c.drawLine(-hw * 0.3f, -hl * 0.5f, 0, -hl * 0.1f, p); c.drawLine(0, -hl * 0.1f, hw * 0.35f, hl * 0.25f, p); c.drawLine(0, -hl * 0.1f, -hw * 0.25f, hl * 0.3f, p);
        c.emissive(false);
        // jagged spine on the back
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF2a1a10);
        for (int i = 0; i < 4; i++) {
            float y = -hl * 0.55f + i * hl * 0.4f;
            poly[0] = -d * hw * 1.0f; poly[1] = y - 3f * s; poly[2] = -d * (hw + 6f * s); poly[3] = y + 1f * s; poly[4] = -d * hw * 1.0f; poly[5] = y + 5f * s;
            c.drawPoly(poly, 3, p);
        }
        c.restore();
    }

    private void drawPerson(Draw2D c, Person b, World w) {
        if (b.cell != null && b.cell.work < 0.5f) return;           // still behind the closed fridge door
        float sl = detail ? shadowSlope(w, b.cx()) : 0f;
        rimDir = Math.abs(sl) < 0.05f ? 0f : -Math.signum(sl);
        int skin = b.skin;
        int top = topStyle(b), bot = bottomStyle(b);
        boolean longSleeves = top == TOP_HOODIE || top == TOP_SHIRT || top == TOP_JACKET;
        int farm = longSleeves ? b.shirt : skin;
        int shin = bot == BOT_SHORTS ? skin : b.pants;
        // back limbs
        part(c, b, Person.THIGH_B, b.pants); legDetail(c, b, Person.THIGH_B); part(c, b, Person.SHIN_B, shin); foot(c, b, Person.FOOT_B);
        part(c, b, Person.UARM_B, b.shirt); part(c, b, Person.FARM_B, farm); hand(c, b, Person.FARM_B);
        // torso
        bodyShape(c, b);
        part(c, b, Person.PELVIS, b.pants);
        part(c, b, Person.CHEST, b.shirt);
        torsoDetail(c, b);
        rustPlates(c, b);
        ribcage(c, b);
        intestines(c, b);
        // head
        drawHead(c, b);
        wounds(c, b, Person.HEAD);
        // front leg
        part(c, b, Person.THIGH_F, b.pants); legDetail(c, b, Person.THIGH_F); part(c, b, Person.SHIN_F, shin); foot(c, b, Person.FOOT_F);
        gear(c, b);
        part(c, b, Person.UARM_F, b.shirt); part(c, b, Person.FARM_F, farm); hand(c, b, Person.FARM_F);
        if (b == inspect) inspectOverlay(c, b);
        // stumps (not on the side that was blown to pieces)
        stumps(c, b);
        if (b.rb[Person.PELVIS].frozen) pin(c, b.rb[Person.PELVIS].x, b.rb[Person.PELVIS].y);
        if (b.adrenaline > 0f) { p.setStyle(Paint.Style.FILL); c.emissive(true); p.setColor(alpha(0xFFffd23f, 0.25f)); c.drawCircle(b.cx(), b.cy() - 40f, b.radius() * 0.5f, p); c.emissive(false); }
        if ((b.kind == Person.CONSCIOUS || b.puppetT > 0f) && !b.gibbed[Person.HEAD] && !b.dead) consciousLook(c, b);
        rimDir = 0f;
    }

    /** El Consciente's glowing eyes and the purple thread to its victim; its puppets' eyes glow too. */
    private void consciousLook(Draw2D c, Person b) {
        RB h = b.rb[Person.HEAD];
        float s = b.scale, d = b.dir;
        float ex = h.x + d * 5f * s, ey = h.y - 2.5f * s;
        p.setStyle(Paint.Style.FILL);
        c.emissive(true);
        int eye = b.kind == Person.CONSCIOUS ? 0xFFf2eaff : 0xFFc08cff;
        p.setColor(alpha(0xFFb48cff, 0.35f)); c.drawCircle(ex, ey, 6f * s, p);
        p.setColor(eye); c.drawCircle(ex, ey, 1.9f * s, p); c.drawCircle(ex - d * 5.5f * s, ey + 0.3f * s, 1.6f * s, p);
        c.light(ex, ey, 70f, 0xFFb48cff, 0.6f);
        Person v = b.victim;
        if (b.kind == Person.CONSCIOUS && v != null && !v.removed && b.cMode != Conscious.NONE && b.cStage >= 0) {
            RB f = b.rb[Person.FARM_F];
            float fx0 = f.localToWorldX(0, 11f * s + 4f), fy0 = f.localToWorldY(0, 11f * s + 4f);
            RB vh = v.gibbed[Person.HEAD] ? v.rb[Person.CHEST] : v.rb[Person.HEAD];
            p.setStyle(Paint.Style.STROKE);
            for (int pass = 0; pass < 2; pass++) {
                p.setStrokeWidth(pass == 0 ? 7f : 2f);
                p.setColor(pass == 0 ? alpha(0xFFb48cff, 0.25f) : alpha(0xFFe8dcff, 0.85f));
                float px0 = fx0, py0 = fy0;
                for (int k = 1; k <= 8; k++) {
                    float t = k / 8f;
                    float wob = (float) Math.sin(time * 9f + k * 1.3f) * 5f * (1f - Math.abs(t - 0.5f) * 2f);
                    float x = fx0 + (vh.x - fx0) * t, y = fy0 + (vh.y - fy0) * t + wob;
                    c.drawLine(px0, py0, x, y, p);
                    px0 = x; py0 = y;
                }
            }
            p.setStyle(Paint.Style.FILL);
        }
        c.emissive(false);
    }

    /**
     * Prism 2, drawn under everything: contact shadows where things touch the floor, the warm light of anything on
     * fire, and motion smears behind whatever moves very fast.
     */
    // ------------------------------------------------------------- 1.2: level of detail -----------

    /** World-to-screen scale of the frame being drawn, and the visible part of the world. */
    float zoomNow = 1f, vx0 = -1e9f, vx1 = 1e9f, vy0 = -1e9f, vy1 = 1e9f;
    /** Things drawn and skipped in the last frame (for the tests). */
    int culledLast;

    /** Drawing errors caught in the last frame and in total (1.2 stability: one broken thing is skipped, the frame goes on). */
    int drawErrors, drawErrorsTotal;

    private void safeProp(Draw2D c, Prop q, World w) {
        int depth = c.saveDepth();
        try {
            drawProp(c, q, w);
            if (detail) { propTexture(c, q); glint(c, q, w); }
        } catch (RuntimeException ex) { drawFailed(c, depth, ex); }
    }

    private void safePerson(Draw2D c, Person b, World w) {
        int depth = c.saveDepth();
        try { drawPerson(c, b, w); } catch (RuntimeException ex) { rimDir = 0f; drawFailed(c, depth, ex); }
    }

    private void drawFailed(Draw2D c, int depth, RuntimeException ex) {
        if (depth >= 0) c.restoreDepth(depth);
        p.setStyle(Paint.Style.FILL);
        c.emissive(false);
        drawErrors++;
        if (drawErrorsTotal++ < 3) Report.recovered("dibujar un objeto", ex);
    }

    /** Is anything of this entity on screen? (bounding boxes of its shapes, with a margin for glows and blood) */
    boolean visible(Ent e) {
        float m = 160f;
        for (int k = 0; k < e.bodies.size(); k++) {
            RB b = e.bodies.get(k);
            for (int j = 0; j < b.shapes.size(); j++) {
                Shape s = b.shapes.get(j);
                if (s.maxX + m >= vx0 && s.minX - m <= vx1 && s.maxY + m >= vy0 && s.minY - m <= vy1) return true;
            }
        }
        if (e.bodies.isEmpty()) return true;
        culledLast++;
        return false;
    }

    /**
     * Fine detail (fibres, rims, sheen, tiny drops) only when it is at least this many pixels on screen: zoomed in it
     * all shows exactly as before; from far away the sub-pixel bits are not sent to the GPU.
     */
    boolean fine(float worldSize, float px) { return worldSize * zoomNow >= px; }

    // ------------------------------------------------------------- Prism 5 (version 1.0) ----------

    /** Which side the room's light comes from while a person is drawn (+1 right, -1 left, 0 none): rim light. */
    float rimDir;

    /** 1. Soft shadows on the back wall: every body's silhouette, offset away from the light and blurred. */
    private void wallShadows(Draw2D c, World w, float x0, float x1) {
        float fl = w.sim.floorY;
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (e.bodies.isEmpty()) continue;
            float cx = e.cx();
            if (cx < x0 - 300f || cx > x1 + 300f) continue;
            if (e instanceof Person && ((Person) e).cell != null && ((Person) e).cell.work < 0.5f) continue;
            float sl = Math.max(-1f, Math.min(1f, shadowSlope(w, cx)));
            for (int layer = 0; layer < 2; layer++) {
                float ox = sl * (layer == 0 ? 30f : 18f), oy = layer == 0 ? 20f : 12f, grow = layer == 0 ? 5f : 1.5f;
                int col = alpha(0xFF000000, layer == 0 ? 0.05f : 0.07f);
                for (int k = 0; k < e.bodies.size(); k++) {
                    RB b = e.bodies.get(k);
                    for (int j = 0; j < b.shapes.size(); j++) {
                        Shape s = b.shapes.get(j);
                        float sx = s.cx + ox, sy = Math.min(s.cy + oy, fl - 2f);
                        p.setColor(col);
                        if (s.type == Shape.CIRCLE) c.drawCircle(sx, sy, s.r + grow, p);
                        else if (s.type == Shape.CAPSULE) {
                            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s.r * 2f + grow * 2f);
                            c.drawLine(sx - s.ax * s.hl, sy - s.ay * s.hl, sx + s.ax * s.hl, sy + s.ay * s.hl, p);
                            p.setStyle(Paint.Style.FILL);
                        } else {
                            float ux = s.ax * (s.hl + grow), uy = s.ay * (s.hl + grow), vx = -s.ay * (s.hh + grow), vy = s.ax * (s.hh + grow);
                            poly[0] = sx - ux - vx; poly[1] = sy - uy - vy; poly[2] = sx + ux - vx; poly[3] = sy + uy - vy;
                            poly[4] = sx + ux + vx; poly[5] = sy + uy + vy; poly[6] = sx - ux + vx; poly[7] = sy - uy + vy;
                            c.drawPoly(poly, 4, p);
                        }
                    }
                }
            }
        }
    }

    /** 2. Ambient occlusion: the corners of the room (floor, ceiling and side walls) are darker. */
    private void cornerOcclusion(Draw2D c, World w) {
        float fl = w.sim.floorY, ct = w.sim.ceilY, wl = w.sim.wallL, wr = w.sim.wallR;
        p.setStyle(Paint.Style.FILL);
        int n = 8;
        for (int i = 0; i < n; i++) {
            float t = i / (float) n, a = 0.2f * (1f - t) * (1f - t);
            p.setColor(alpha(0xFF000000, a));
            c.drawRect(wl, fl - 90f * (t + 1f / n), wr, fl - 90f * t, p);            // floor corner
            c.drawRect(wl, ct + 110f * t, wr, ct + 110f * (t + 1f / n), p);          // ceiling
            c.drawRect(wl + 120f * t, ct, wl + 120f * (t + 1f / n), fl, p);          // side walls
            c.drawRect(wr - 120f * (t + 1f / n), ct, wr - 120f * t, fl, p);
        }
    }

    /** 3. Living skies: clouds drift past the window, stars twinkle, a shooting star now and then, heat shimmer. */
    private void windowClouds(Draw2D c, float wx, float wy) {
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 4; i++) {
            float u = ((time * (6f + i * 2.5f) + i * 97f) % 420f) - 60f;   // slides across and wraps
            float cy = wy + 40f + i * 42f, cw = 50f + (i % 2) * 30f, ch = 14f + (i % 3) * 4f;
            float l = Math.max(wx + 4f, wx + u - cw), r = Math.min(wx + 296f, wx + u + cw);
            if (r - l < 6f) continue;
            p.setColor(alpha(0xFFffffff, 0.55f - i * 0.08f));
            rf.set(l, cy - ch, r, cy + ch); c.drawRoundRect(rf, ch, ch, p);
            p.setColor(alpha(0xFFc9d9ea, 0.5f));
            rf.set(l + 4f, cy + ch * 0.2f, r - 4f, cy + ch); c.drawRoundRect(rf, ch * 0.6f, ch * 0.6f, p);
        }
    }
    private void skyLife(Draw2D c, World w) {
        float fl = w.sim.floorY;
        if (theme == 2) {
            float cyc = time % 9f;
            if (cyc < 0.9f) {                       // shooting star
                float k = cyc / 0.9f, sx = 600f + 1700f * k, sy = fl - 1300f + 380f * k;
                c.emissive(true);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f);
                p.setColor(alpha(0xFFffffff, 0.9f * (1f - k)));
                c.drawLine(sx, sy, sx - 140f, sy - 32f, p);
                p.setStyle(Paint.Style.FILL);
                c.emissive(false);
            }
        } else if (theme == 5) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f);
            for (int r = 0; r < 4; r++) {
                float y = fl - 260f - r * 26f;
                p.setColor(alpha(0xFFfff2d0, 0.16f - r * 0.03f));
                float px = w.sim.wallL, py = y;
                for (float x = w.sim.wallL + 40f; x <= w.sim.wallR; x += 40f) {
                    float yy = y + (float) Math.sin(x * 0.02f + time * 2.2f + r) * 3f;
                    c.drawLine(px, py, x, yy, p); px = x; py = yy;
                }
            }
            p.setStyle(Paint.Style.FILL);
        }
    }

    /** 4. Ground mist: slow, translucent layers that drift along the floor. */
    private void groundMist(Draw2D c, World w, float x0, float x1) {
        if (theme == 4) return;
        float fl = w.sim.floorY;
        int col = theme == 5 ? 0xFFe8c48a : mix(lightColor(), 0xFF9aa3b0, 0.5f);
        p.setStyle(Paint.Style.FILL);
        for (int layer = 0; layer < 3; layer++) {
            float sp = 14f + layer * 9f, step = 380f + layer * 90f;
            float start = (float) Math.floor((x0 - 400f) / step) * step;
            for (float x = start; x < x1 + 400f; x += step) {
                float cx = x + (time * sp * (layer == 1 ? -1f : 1f)) % step;
                float h = 18f + layer * 8f + 6f * (float) Math.sin(x * 0.01f + time * 0.5f);
                p.setColor(alpha(col, 0.045f - layer * 0.01f));
                rf.set(cx - step * 0.7f, fl - h * 2f, cx + step * 0.7f, fl + 6f);
                c.drawOval(rf, p);
            }
        }
    }

    /** 5. Specular glints: polished metal flashes a little star when it turns towards the light. */
    private void glint(Draw2D c, Prop q, World w) {
        switch (q.type) {
            case Items.STEEL: case Items.BARREL: case Items.XBARREL: case Items.KNIFE: case Items.SWORD: case Items.WHEEL: case Items.MOTOR:
            case Items.GUN_PISTOL: case Items.GUN_RIFLE: case Items.GUN_MG: case Items.HAMMER: case Items.FRIDGE: case Items.TURRET: case Items.DRONE: case Items.GRENADE:
                break;
            default: return;
        }
        RB m = q.main();
        if (m.shapes.isEmpty()) return;
        float g = (float) Math.cos(m.a * 2f + q.id * 1.7f + time * 0.35f);
        if (g < 0.86f) return;
        g = (g - 0.86f) / 0.14f;
        Shape s = m.shapes.get(0);
        float gx = s.minX + (s.maxX - s.minX) * 0.28f, gy = s.minY + Math.min(4f, (s.maxY - s.minY) * 0.25f);
        float L = 7f + 9f * g;
        c.emissive(true);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f);
        p.setColor(alpha(0xFFffffff, 0.85f * g));
        c.drawLine(gx - L, gy, gx + L, gy, p);
        c.drawLine(gx, gy - L * 0.7f, gx, gy + L * 0.7f, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFFffffff, 0.9f * g)); c.drawCircle(gx, gy, 1.8f, p);
        c.emissive(false);
    }

    /** 6. Colour grading per room: a tint from the top of the view and a darker bottom, like a film look. */
    private void grade(Draw2D c, float x0, float x1, float y0, float y1) {
        int[] top = GRADE_TOP;
        int tc = top[Math.max(0, Math.min(top.length - 1, theme))];
        float hgt = y1 - y0;
        p.setStyle(Paint.Style.FILL);
        int n = 8;
        for (int i = 0; i < n; i++) {
            float t = i / (float) n;
            p.setColor(alpha(tc, 0.07f * (1f - t)));
            c.drawRect(x0, y0 + hgt * 0.5f * t, x1, y0 + hgt * 0.5f * (t + 1f / n), p);
            p.setColor(alpha(0xFF000000, 0.09f * t));
            c.drawRect(x0, y0 + hgt * (0.6f + 0.4f * t), x1, y0 + hgt * (0.6f + 0.4f * (t + 1f / n)), p);
        }
    }

    // ----------------------------------------------------------------- 1.0 textures ----------------

    /** Clothes and skin textures: denim twill with contrast stitching, knit ribs, warm skin, robot panels, zombie rot. */
    private void fabric(Draw2D c, Person b, int idx, Shape s, int col) {
        if (b.gibbed[idx]) return;
        float x0 = s.cx - s.ax * s.hl, y0 = s.cy - s.ay * s.hl, x1 = s.cx + s.ax * s.hl, y1 = s.cy + s.ay * s.hl;
        float nx = -s.ay, ny = s.ax, r = s.r;
        if (ny > 0f) { nx = -nx; ny = -ny; }              // n points up
        float len = s.hl * 2f;
        p.setStyle(Paint.Style.STROKE);
        if (b.kind == Person.ROBOT) {
            p.setStrokeWidth(1f); p.setColor(alpha(0xFF000000, 0.35f));
            c.drawLine(s.cx + nx * r * 0.9f, s.cy + ny * r * 0.9f, s.cx - nx * r * 0.9f, s.cy - ny * r * 0.9f, p);
            p.setStyle(Paint.Style.FILL); p.setColor(alpha(0xFFdfe4ea, 0.6f));
            c.drawCircle(s.cx + s.ax * 4f + nx * r * 0.45f, s.cy + s.ay * 4f + ny * r * 0.45f, 1.1f, p);
            c.drawCircle(s.cx - s.ax * 4f - nx * r * 0.45f, s.cy - s.ay * 4f - ny * r * 0.45f, 1.1f, p);
            return;
        }
        if (b.kind == Person.SKELETON) return;
        if (col == b.skin) {
            // subsurface scattering: a warm, reddish edge on the shadow side
            p.setStrokeWidth(Math.max(0.8f, r * 0.35f));
            p.setColor(alpha(b.kind == Person.ZOMBIE ? 0xFF3a4a18 : 0xFFc8463c, 0.12f));
            float o = r * 0.6f;
            c.drawLine(x0 - nx * o, y0 - ny * o, x1 - nx * o, y1 - ny * o, p);
            if (b.kind == Person.ZOMBIE) {
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 2; i++) {
                    int h = b.id * 73 + idx * 19 + i * 41;
                    float t = ((h & 15) / 15f - 0.5f) * len * 0.7f, side = ((h >> 4) & 1) == 0 ? 0.3f : -0.3f;
                    p.setColor(alpha(0xFF2c3a12, 0.35f));
                    c.drawCircle(s.cx + s.ax * t + nx * r * side, s.cy + s.ay * t + ny * r * side, r * 0.3f, p);
                }
            }
            return;
        }
        if (col == b.pants) {
            // denim twill: short diagonal lines, and an orange contrast stitch along the outer seam
            p.setStrokeWidth(0.7f); p.setColor(alpha(dark(col, 0.4f), 0.35f));
            for (float t = 3f; t < len - 2f; t += 4f) {
                float px = x0 + s.ax * t, py = y0 + s.ay * t;
                c.drawLine(px + nx * r * 0.7f, py + ny * r * 0.7f, px + s.ax * 3f - nx * r * 0.7f, py + s.ay * 3f - ny * r * 0.7f, p);
            }
            p.setStrokeWidth(0.9f); p.setColor(alpha(0xFFd89a4a, 0.55f));
            float o = r * 0.78f;
            for (float t = 2f; t < len - 3f; t += 5f) {
                float ax = x0 + s.ax * t - nx * o, ay = y0 + s.ay * t - ny * o;
                c.drawLine(ax, ay, ax + s.ax * 2.4f, ay + s.ay * 2.4f, p);
            }
        } else if (col == b.shirt) {
            // knit ribs across the sleeve, and a hem at the end of it
            p.setStrokeWidth(0.6f); p.setColor(alpha(dark(col, 0.3f), 0.22f));
            for (float t = 3f; t < len - 1f; t += 3.2f) {
                float px = x0 + s.ax * t, py = y0 + s.ay * t;
                c.drawLine(px + nx * r * 0.85f, py + ny * r * 0.85f, px - nx * r * 0.85f, py - ny * r * 0.85f, p);
            }
            p.setStrokeWidth(Math.max(1f, r * 0.3f)); p.setColor(alpha(dark(col, 0.35f), 0.5f));
            float hx = x1 - s.ax * 2f, hy = y1 - s.ay * 2f;
            c.drawLine(hx + nx * r * 0.9f, hy + ny * r * 0.9f, hx - nx * r * 0.9f, hy - ny * r * 0.9f, p);
        }
    }

    /** New object textures: paper-wrapped TNT, welded barrels, scratched steel, plank end grain, ball panels, tyre tread. */
    private void propTexture(Draw2D c, Prop q) {
        RB m = q.main();
        if (m.shapes.isEmpty()) return;
        Shape s = m.shapes.get(0);
        switch (q.type) {
            case Items.TNT: {
                local(c, m.x, m.y, m.a);
                float hw = s.hl, hh = s.hh, sw = hw * 2f / 3f;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.7f); p.setColor(alpha(0xFF000000, 0.18f));
                for (int i = 0; i < 3; i++) {
                    float xa = -hw + i * sw + sw * 0.15f, xb = -hw + (i + 1) * sw - sw * 0.15f;
                    for (float y = -hh + 5f; y < hh - 3f; y += 6f) if (y < -hh * 0.32f || y > hh * 0.18f) c.drawLine(xa, y, xb, y + 1.2f, p);
                }
                c.restore();
                break;
            }
            case Items.BARREL: case Items.XBARREL: {
                local(c, m.x, m.y, m.a);
                float hw = s.hl, hh = s.hh;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f); p.setColor(alpha(0xFF000000, 0.25f));
                c.drawLine(hw * 0.15f, -hh + 2f, hw * 0.15f, hh - 2f, p);                // weld seam
                p.setStrokeWidth(0.8f); p.setColor(alpha(0xFFffffff, 0.15f));
                for (float y = -hh + 4f; y < hh - 3f; y += 4f) c.drawLine(hw * 0.15f - 1.5f, y, hw * 0.15f + 1.5f, y + 1.5f, p);
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 3; i++) {                                              // drips from the lid
                    int h = q.id * 37 + i * 59;
                    float dx = -hw * 0.6f + (h % 9) / 8f * hw * 1.2f, dl = 5f + (h % 7) * 2f;
                    p.setColor(alpha(dark(q.color, 0.5f), 0.45f));
                    rf.set(dx - 1.3f, -hh + 1f, dx + 1.3f, -hh + dl); c.drawRoundRect(rf, 1.3f, 1.3f, p);
                    c.drawCircle(dx, -hh + dl, 1.8f, p);
                }
                c.restore();
                break;
            }
            case Items.STEEL: {
                local(c, m.x, m.y, m.a);
                float hw = s.hl, hh = s.hh;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f);
                for (int i = 0; i < 5; i++) {
                    int h = q.id * 211 + i * 67;
                    float sx = -hw + 6f + (h % 97) / 96f * (hw * 2f - 20f), sy = -hh * 0.5f + ((h / 97) % 9) / 8f * hh;
                    p.setColor(alpha(0xFFffffff, 0.22f)); c.drawLine(sx, sy, sx + 6f + (h % 5) * 2f, sy - 1.5f, p);
                }
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 3; i++) {
                    int h = q.id * 151 + i * 89;
                    float rx = -hw + 8f + (h % 89) / 88f * (hw * 2f - 16f);
                    p.setColor(alpha(0xFF8a4a20, 0.3f)); c.drawCircle(rx, hh - hh * 0.2f, 2.2f + (h % 3), p);
                }
                c.restore();
                break;
            }
            case Items.PLANK: {
                local(c, m.x, m.y, m.a);
                float hw = s.hl, hh = s.hh;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.7f); p.setColor(alpha(dark(q.color, 0.45f), 0.6f));
                for (int e = -1; e <= 1; e += 2) for (int ring = 1; ring <= 2; ring++) {
                    float rr = hh * 0.35f * ring;
                    rf.set(e * hw - e * 1.5f - rr * 0.5f, -rr, e * hw - e * 1.5f + rr * 0.5f, rr);
                    c.drawArc(rf, e < 0 ? -90f : 90f, 180f, false, p);
                }
                c.restore();
                break;
            }
            case Items.BALL: case Items.BOWLING: {
                local(c, m.x, m.y, m.a);
                float r = s.r;
                p.setStyle(Paint.Style.STROKE);
                if (q.type == Items.BALL) {
                    p.setStrokeWidth(1f); p.setColor(alpha(0xFF000000, 0.2f));
                    rf.set(-r * 0.75f, -r * 0.75f, r * 0.2f, r * 0.75f); c.drawArc(rf, -60f, 120f, false, p);
                    rf.set(-r * 0.2f, -r * 0.75f, r * 0.75f, r * 0.75f); c.drawArc(rf, 120f, 120f, false, p);
                } else {
                    p.setStrokeWidth(1.6f);                                                 // marbled swirls
                    for (int i = 0; i < 3; i++) {
                        p.setColor(alpha(i == 1 ? 0xFFffffff : 0xFF9a3ad0, 0.18f));
                        rf.set(-r * (0.8f - i * 0.2f), -r * 0.5f + i * 3f, r * (0.6f - i * 0.1f), r * 0.6f - i * 2f);
                        c.drawArc(rf, 20f + i * 70f, 150f, false, p);
                    }
                }
                p.setStyle(Paint.Style.FILL);
                c.restore();
                break;
            }
            case Items.WHEEL: case Items.MOTOR: {
                local(c, m.x, m.y, m.a);
                float r = s.r;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f); p.setColor(0xFF0c0d10);
                for (int i = 0; i < 24; i++) {
                    float a = i * 0.2618f, ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                    c.drawLine(ca * (r - 0.5f), sa * (r - 0.5f), ca * (r - 4f) - sa * 1.5f, sa * (r - 4f) + ca * 1.5f, p);
                }
                p.setStrokeWidth(0.8f); p.setColor(alpha(0xFFffffff, 0.12f));
                rf.set(-r * 0.78f, -r * 0.78f, r * 0.78f, r * 0.78f); c.drawArc(rf, 200f, 70f, false, p);
                p.setStyle(Paint.Style.FILL);
                c.restore();
                break;
            }
            default: break;
        }
    }

    // ------------------------------------------------------------------ Prism 4: volumetric light --

    static final float WIN_X = 1500f, WIN_W = 300f, WIN_TOP = 520f, WIN_H = 220f, WIN_SLOPE = 0.55f;
    static final float LAMP_DROP = 900f, LAMP_STEP = 900f;

    /** Rooms lit by hanging ceiling lamps (lab, basement, sandbox). */
    boolean lampTheme() { return theme == 1 || theme == 3 || theme == SANDBOX; }
    int lampCount(World w) { return Math.max(1, (int) ((w.sim.wallR - w.sim.wallL - 300f) / LAMP_STEP)); }
    float lampX(World w, int i) {
        int n = lampCount(w);
        float span = w.sim.wallR - w.sim.wallL;
        return w.sim.wallL + span * (i + 0.5f) / n;
    }
    /** The basement's bulbs buzz and flicker now and then; the others hold steady. */
    float lampFlicker(int i) {
        if (theme != 3) return 1f;
        float f = (float) Math.sin(time * 31f + i * 7.3f) * (float) Math.sin(time * 2.3f + i);
        return f > 0.93f ? 0.45f : 0.92f + 0.08f * (float) Math.sin(time * 9f + i);
    }
    int lightColor() {
        switch (theme) {
            case 0: return 0xFFfff1d0;
            case 1: return 0xFFe6f2ff;
            case 2: return 0xFFbfd0ff;
            case 3: return 0xFFffcf8a;
            case SANDBOX: return 0xFFf0f4ff;
            default: return 0xFFffe2a8;
        }
    }
    /** Where the sun or the moon sits in outdoor themes (null if none). */
    private final float[] skyPos = new float[2];
    private float[] skyLight(World w) {               // 1.2: one reused array, no garbage (it is asked for every shadow)
        if (theme == 2) { skyPos[0] = 2600f; skyPos[1] = w.sim.floorY - 780f; return skyPos; }
        if (theme == 5) { skyPos[0] = 2700f; skyPos[1] = w.sim.floorY - 700f; return skyPos; }
        return null;
    }

    /** How far a shadow stretches sideways per unit of height, away from the light that lights x. */
    float shadowSlope(World w, float x) {
        float fl = w.sim.floorY;
        if (theme == 0) return -WIN_SLOPE;
        if (lampTheme()) {
            float best = 1e9f;
            for (int i = 0; i < lampCount(w); i++) { float d = x - lampX(w, i); if (Math.abs(d) < Math.abs(best)) best = d; }
            return Math.max(-1.2f, Math.min(1.2f, best / LAMP_DROP));
        }
        float[] s = skyLight(w);
        if (s != null) return Math.max(-1.5f, Math.min(1.5f, (x - s[0]) / (fl - s[1])));
        return 0f;
    }

    private void lampFixtures(Draw2D c, World w) {
        float ct = w.sim.ceilY, ly = w.sim.floorY - LAMP_DROP;
        int col = lightColor();
        for (int i = 0; i < lampCount(w); i++) {
            float lx = lampX(w, i), fl = lampFlicker(i);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xFF15171b);
            c.drawLine(lx, ct, lx, ly - 30f, p);
            p.setStyle(Paint.Style.FILL);
            poly[0] = lx - 14f; poly[1] = ly - 32f; poly[2] = lx + 14f; poly[3] = ly - 32f;
            poly[4] = lx + 46f; poly[5] = ly; poly[6] = lx - 46f; poly[7] = ly;
            p.setColor(theme == 1 ? 0xFFb8c2cc : 0xFF2b2f36);
            c.drawPoly(poly, 4, p);
            p.setColor(alpha(0xFFffffff, 0.18f));
            poly[4] = lx + 4f; poly[6] = lx - 30f;
            c.drawPoly(poly, 4, p);
            c.emissive(true);
            p.setColor(mix(0xFF6a6250, col, fl));
            rf.set(lx - 38f, ly - 6f, lx + 38f, ly + 8f);
            c.drawOval(rf, p);
            p.setColor(alpha(col, 0.22f * fl));
            c.drawCircle(lx, ly + 2f, 60f, p);
            c.emissive(false);
        }
    }

    /**
     * A shaft of light with horizontal top and bottom edges: (al..ar at ay) down to (bl..br at by).
     * It fades along its length and is softer at its edges (an inner, brighter core over a wider veil).
     */
    private void shaft(Draw2D c, float al, float ar, float ay, float bl, float br, float by, int col, float a0, float a1) {
        int n = 6;
        for (int layer = 0; layer < 2; layer++) {
            float inset = layer == 0 ? 0f : 0.18f;
            for (int i = 0; i < n; i++) {
                float t0 = i / (float) n, t1 = (i + 1) / (float) n;
                float l0 = al + (bl - al) * t0, r0 = ar + (br - ar) * t0, l1 = al + (bl - al) * t1, r1 = ar + (br - ar) * t1;
                float w0 = (r0 - l0) * inset, w1 = (r1 - l1) * inset;
                poly[0] = l0 + w0; poly[1] = ay + (by - ay) * t0;
                poly[2] = r0 - w0; poly[3] = poly[1];
                poly[4] = r1 - w1; poly[5] = ay + (by - ay) * t1;
                poly[6] = l1 + w1; poly[7] = poly[5];
                float a = a0 + (a1 - a0) * (t0 + t1) * 0.5f;
                p.setColor(alpha(col, a * 0.55f));
                c.drawPoly(poly, 4, p);
            }
        }
    }

    /** Light shafts (window, lamps, sun or moon rays) with dust motes floating in them. */
    private void volumetric(Draw2D c, World w, float x0, float x1, float y0, float y1) {
        float fl = w.sim.floorY;
        int col = lightColor();
        p.setStyle(Paint.Style.FILL);
        int shafts = 0;
        if (theme == 0) {
            float wy = fl - WIN_TOP, a = WIN_SLOPE;
            // two panes, with the window's middle bar casting a dark stripe between them
            for (int pane = 0; pane < 2; pane++) {
                float p0 = WIN_X + 6f + pane * WIN_W * 0.5f, p1 = p0 + WIN_W * 0.5f - 12f;
                if (Math.max(p1, p0) < x0 - 600f || Math.min(p0, p1) - a * WIN_TOP > x1) continue;
                float yb = wy + WIN_H;
                // the part next to the glass: the right edge is still the pane, the left one already slants
                shaft(c, p0, p1, wy, p0 - a * WIN_H, p1, yb, col, 0.10f, 0.09f);
                shaft(c, p0 - a * WIN_H, p1, yb, p0 - a * WIN_TOP, p1 - a * (WIN_TOP - WIN_H), fl, col, 0.09f, 0.05f);
                motes(c, w, 101 + pane, p0, p1, wy, p0 - a * WIN_TOP, p1 - a * (WIN_TOP - WIN_H), fl, col);
                shafts++;
            }
        } else if (lampTheme()) {
            float ly = fl - LAMP_DROP;
            for (int i = 0; i < lampCount(w); i++) {
                float lx = lampX(w, i), f = lampFlicker(i);
                if (lx + 400f < x0 || lx - 400f > x1) continue;
                shaft(c, lx - 38f, lx + 38f, ly + 6f, lx - 330f, lx + 330f, fl, col, 0.11f * f, 0.025f * f);
                motes(c, w, 200 + i, lx - 38f, lx + 38f, ly + 6f, lx - 330f, lx + 330f, fl, col);
                shafts++;
            }
        } else {
            float[] s = skyLight(w);
            if (s != null) {
                // god rays fanning down from the sun or the moon, slowly breathing
                for (int r = 0; r < 6; r++) {
                    float base = s[0] - 1500f + r * 520f + 90f * (float) Math.sin(time * 0.11f + r * 1.7f);
                    float wd = 90f + 50f * (float) Math.sin(time * 0.17f + r * 2.3f);
                    if (Math.max(s[0], base + wd) < x0 || Math.min(s[0], base - wd) > x1) continue;
                    shaft(c, s[0] - 4f, s[0] + 4f, s[1], base - wd, base + wd, fl, col, theme == 2 ? 0.07f : 0.09f, 0.012f);
                    if (r % 2 == 0) motes(c, w, 300 + r, s[0] - 4f, s[0] + 4f, s[1] + 120f, base - wd, base + wd, fl, col);
                    shafts++;
                }
            }
        }
        lastShafts = shafts;
    }
    int lastShafts;

    /** Dust drifting in a shaft: no state, each mote is a function of time, so it costs nothing to keep. */
    private void motes(Draw2D c, World w, int seed, float al, float ar, float ay, float bl, float br, float by, int col) {
        int n = 18;
        c.emissive(true);
        for (int i = 0; i < n; i++) {
            int h = (seed * 7919 + i * 104729) * 2654435;
            float u = ((h >>> 4) & 1023) / 1023f, v0 = ((h >>> 14) & 1023) / 1023f, sp = 0.02f + ((h >>> 24) & 15) / 15f * 0.03f;
            float v = (v0 + time * sp) % 1f;
            float l = al + (bl - al) * v, r = ar + (br - ar) * v;
            float x = l + (r - l) * (0.1f + 0.8f * u) + 14f * (float) Math.sin(time * 0.6f + i * 1.9f + seed);
            float y = ay + (by - ay) * v;
            float tw = 0.5f + 0.5f * (float) Math.sin(time * (1.3f + u) + i * 2.1f);
            float fade = Math.min(1f, Math.min(v * 6f, (1f - v) * 4f));
            p.setColor(alpha(light(col, 0.4f), (0.25f + 0.45f * tw) * fade));
            c.drawCircle(x, y, 1.4f + 1.2f * u, p);
        }
        c.emissive(false);
    }

    /** A glossy floor: what glows or burns near it shows a soft, stretched reflection; lights leave pools. */
    private void reflections(Draw2D c, World w, float x0, float x1) {
        float fl = w.sim.floorY;
        p.setStyle(Paint.Style.FILL);
        c.emissive(true);
        int col = lightColor();
        if (theme == 0) {
            float a = WIN_SLOPE;
            float l = WIN_X - a * WIN_TOP, r = WIN_X + WIN_W - a * (WIN_TOP - WIN_H);
            p.setColor(alpha(col, 0.16f)); rf.set(l, fl - 4f, r, fl + 26f); c.drawOval(rf, p);
            p.setColor(alpha(col, 0.10f)); rf.set(l + 40f, fl + 8f, r - 40f, fl + 70f); c.drawOval(rf, p);
        } else if (lampTheme()) {
            for (int i = 0; i < lampCount(w); i++) {
                float lx = lampX(w, i), f = lampFlicker(i);
                if (lx + 400f < x0 || lx - 400f > x1) continue;
                p.setColor(alpha(col, 0.13f * f)); rf.set(lx - 300f, fl - 4f, lx + 300f, fl + 22f); c.drawOval(rf, p);
                streak(c, lx, fl, 34f, 90f, col, 0.10f * f);
            }
        } else if (theme == 4) {
            for (float x = 100; x < w.sim.wallR; x += 300) {
                if (x + 200f < x0 || x - 200f > x1) continue;
                streak(c, x, fl, 60f, 140f, (((int) x / 300) & 1) == 0 ? 0xFF00e5ff : 0xFFff2bd6, 0.12f);
            }
        }
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (e.bodies.isEmpty()) continue;
            float cx = e.cx(), h = fl - e.cy();
            if (h > 420f || cx < x0 - 300f || cx > x1 + 300f) continue;
            float near = 1f - Math.max(0f, h) / 420f;
            if (e.burning) streak(c, cx, fl, e.radius() * 1.1f + 10f, 60f + 120f * near, 0xFFff8a2a, (0.16f + 0.04f * (float) Math.sin(time * 19f + e.id)) * near);
            else if (e instanceof Prop) {
                Prop q = (Prop) e;
                if (q.machine() && q.on && !q.dead) streak(c, cx, fl, 22f, 60f * near + 20f, q.target != null ? 0xFFff3b30 : 0xFF35e0ff, 0.12f * near);
                if (q.type == Items.THRUSTER && q.thrust) streak(c, cx, fl, 40f, 140f * near, 0xFFffa040, 0.16f * near);
            }
        }
        c.emissive(false);
    }

    /** A reflection on the floor: a column that fades and narrows as it goes down into the floor. */
    private void streak(Draw2D c, float x, float fl, float half, float len, int col, float a) {
        if (a <= 0.004f || len < 4f) return;
        int n = 8;
        for (int i = 0; i < n; i++) {
            float t = i / (float) n, wd = half * (1f - t * 0.5f);
            p.setColor(alpha(col, a * 0.7f * (1f - t)));
            rf.set(x - wd, fl + 2f + len * t * 0.8f, x + wd, fl + 2f + len * (t + 2.5f / n));
            c.drawOval(rf, p);
        }
    }

    private void prismUnder(Draw2D c, World w) {
        float fl = w.sim.floorY;
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < w.ents.size(); i++) {
            Ent e = w.ents.get(i);
            if (e.bodies.isEmpty()) continue;
            // contact shadow: a dark, tight spot where it rests on the floor
            for (int k = 0; k < e.bodies.size(); k++) {
                RB b = e.bodies.get(k);
                if (b.shapes.isEmpty()) continue;
                Shape s = b.shapes.get(0);
                if (s.maxY < fl - 3f || s.maxX - s.minX < 2f) continue;
                p.setColor(alpha(0xFF000000, 0.32f));
                rf.set(s.minX + 1f, fl - 2f, s.maxX - 1f, fl + 3f);
                c.drawOval(rf, p);
            }
            // firelight on the wall behind
            if (e.burning) {
                float r = e.radius() * 1.8f + 40f;
                c.emissive(true);
                p.setColor(alpha(0xFFff8a2a, 0.10f + 0.04f * (float) Math.sin(time * 17f + e.id)));
                c.drawCircle(e.cx(), e.cy() - 10f, r, p);
                p.setColor(alpha(0xFFffb04a, 0.08f));
                c.drawCircle(e.cx(), e.cy() - 10f, r * 0.55f, p);
                c.emissive(false);
                c.light(e.cx(), e.cy(), r * 2f, 0xFFff8a2a, 0.9f);
                c.heat(e.cx(), e.cy() - e.radius() * 0.3f, e.radius() * 1.2f + 30f, 1f);
            }
            // motion smear
            for (int k = 0; k < e.bodies.size(); k++) {
                RB b = e.bodies.get(k);
                float sp2 = b.vx * b.vx + b.vy * b.vy;
                if (sp2 < 900f * 900f || b.shapes.isEmpty()) continue;
                Shape s = b.shapes.get(0);
                float rad = s.type == Shape.BOX ? Math.min(s.hl, s.hh) : s.r;
                int col = e instanceof Prop ? ((Prop) e).color : ((Person) e).shirt;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(rad * 1.6f);
                p.setColor(alpha(col, 0.22f));
                c.drawLine(b.x, b.y, b.x - b.vx * 0.035f, b.y - b.vy * 0.035f, p);
                p.setStyle(Paint.Style.FILL);
            }
        }
    }

    /** Black holes: a dark core, a bright purple-orange disc round it and a faint ring of bent light. */
    private void drawPowers(Draw2D c, World w) {
        for (int i = 0; i < w.powers.size(); i++) {
            float[] pw = w.powers.get(i);
            if (pw[0] != Powers.HOLE) continue;
            float t = pw[3], k = Math.min(1f, Math.min(t / 0.8f, (Powers.HOLE_TIME - t) / 0.6f));
            if (k <= 0f) continue;
            float x = pw[1], y = pw[2], r = 46f * k;
            p.setStyle(Paint.Style.FILL);
            c.emissive(true);
            p.setColor(alpha(0xFFb48cff, 0.18f * k)); c.drawCircle(x, y, r * 3.2f, p);
            p.setColor(alpha(0xFFffb070, 0.45f * k)); c.drawCircle(x, y, r * 1.9f, p);
            p.setColor(alpha(0xFFb48cff, 0.7f * k)); c.drawCircle(x, y, r * 1.45f, p);
            c.emissive(false);
            p.setColor(0xFF020104); c.drawCircle(x, y, r, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(alpha(0xFFffffff, 0.35f * k));
            c.drawCircle(x, y, r * 2.6f + (float) Math.sin(time * 4f) * 4f, p);
            p.setStyle(Paint.Style.FILL);
            c.light(x, y, 320f, 0xFFb48cff, 0.8f * k);
            c.ripple(x, y, r * 3f, 0.5f * k);
        }
    }

    private static boolean gibbedBody(Person b, RB body) {
        for (int i = 0; i < Person.NPARTS; i++) if (b.rb[i] == body) return b.gibbed[i];
        return false;
    }

    private void torsoDetail(Draw2D c, Person b) {
        if (b.gibbed[Person.CHEST]) return;
        RB ch = b.rb[Person.CHEST];
        float s = b.scale;
        local(c, ch.x, ch.y, ch.a);
        float hl = 22f * s, hw = 11.5f * s;
        int d = b.dir;
        p.setStrokeCap(Paint.Cap.BUTT);
        switch (b.kind) {
            case Person.SKELETON:
                p.setStyle(Paint.Style.STROKE); p.setColor(0xFF8d8774); p.setStrokeWidth(2.2f * s);
                for (int i = 0; i < 4; i++) { float y = -hl * 0.5f + i * hl * 0.3f; c.drawLine(-hw * 0.85f, y, hw * 0.85f, y, p); }
                c.drawLine(0, -hl, 0, hl, p);
                break;
            case Person.ROBOT:
                p.setStyle(Paint.Style.STROKE); p.setColor(0xFF33414f); p.setStrokeWidth(2f * s);
                c.drawLine(-hw * 0.8f, hl * 0.2f, hw * 0.8f, hl * 0.2f, p);
                c.drawLine(-hw * 0.8f, -hl * 0.55f, hw * 0.8f, -hl * 0.55f, p);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF2a3540);
                for (int i = 0; i < 3; i++) c.drawCircle(-d * hw * 0.55f, -hl * 0.35f + i * hl * 0.2f, 1.4f * s, p);
                p.setColor(b.dead ? 0xFF555f6a : 0xFF35e0ff);
                c.emissive(!b.dead);
                c.drawCircle(d * 3f * s, -hl * 0.25f, 3.2f * s, p);
                c.emissive(false);
                break;
            case Person.ZOMBIE:
                // torn rags with rotten skin showing through
                p.setStyle(Paint.Style.FILL);
                p.setColor(bodyColor(b, b.skin));
                c.drawCircle(d * hw * 0.3f, -hl * 0.2f, hw * 0.35f, p); c.drawCircle(-d * hw * 0.4f, hl * 0.45f, hw * 0.28f, p);
                p.setColor(alpha(0xFF2a3a14, 0.6f));
                c.drawCircle(d * hw * 0.3f, -hl * 0.2f, hw * 0.12f, p);
                p.setStyle(Paint.Style.STROKE); p.setColor(alpha(0xFF111111, 0.55f)); p.setStrokeWidth(2f * s);
                for (int i = 0; i < 3; i++) { float y = -hl * 0.6f + i * hl * 0.5f; c.drawLine(-hw * 0.6f, y, hw * 0.2f, y + 6f, p); }
                break;
            case Person.SOLDIER:
                p.setStyle(Paint.Style.FILL); p.setColor(alpha(0xFF2f3a22, 0.7f));
                for (int i = 0; i < 3; i++) c.drawCircle((i & 1) == 0 ? -hw * 0.4f : hw * 0.4f, -hl * 0.6f + i * hl * 0.55f, hw * 0.38f, p);
                p.setColor(alpha(0xFF6b7a4a, 0.5f));
                for (int i = 0; i < 3; i++) c.drawCircle((i & 1) == 0 ? hw * 0.3f : -hw * 0.5f, -hl * 0.3f + i * hl * 0.45f, hw * 0.26f, p);
                p.setStyle(Paint.Style.STROKE); p.setColor(0xFF3a2f1c); p.setStrokeWidth(3f * s);
                c.drawLine(-hw * 0.7f, -hl * 0.9f, hw * 0.7f, hl * 0.9f, p);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF4a4026);
                rf.set(d * hw * 0.1f, -hl * 0.1f, d * hw * 0.1f + d * hw * 0.7f, hl * 0.35f);
                if (d < 0) rf.set(d * hw * 0.8f, -hl * 0.1f, -hw * 0.1f, hl * 0.35f);
                c.drawRoundRect(rf, 2f * s, 2f * s, p);
                break;
            case Person.MEDIC: {
                float k = hw * 0.55f;
                p.setStyle(Paint.Style.STROKE); p.setColor(b.dead ? 0xFF8a5a5a : 0xFFe0332c); p.setStrokeWidth(3.4f * s);
                c.drawLine(-k, -hl * 0.25f, k, -hl * 0.25f, p);
                c.drawLine(0, -hl * 0.25f - k, 0, -hl * 0.25f + k, p);
                break;
            }
            case Person.FIREFIGHTER:
                p.setStyle(Paint.Style.STROKE); p.setColor(0xFFe9f04a); p.setStrokeWidth(3.2f * s);
                for (int i = 0; i < 2; i++) { float y = -hl * 0.1f + i * hl * 0.55f; c.drawLine(-hw, y, hw, y, p); }
                break;
            case Person.THUG:
                p.setStyle(Paint.Style.STROKE); p.setColor(0xFF4a4d55); p.setStrokeWidth(1.6f * s);
                c.drawLine(0, -hl * 0.9f, 0, hl * 0.9f, p);
                p.setColor(0xFFd8b23a); p.setStrokeWidth(1.8f * s);
                c.drawLine(-hw * 0.5f, -hl * 0.8f, 0, -hl * 0.45f, p); c.drawLine(hw * 0.5f, -hl * 0.8f, 0, -hl * 0.45f, p);
                break;
            default:
                if (detail) topDetail(c, b, hl, hw, s, d);
        }
        c.restore();
        // belt on the pelvis
        if (b.gibbed[Person.PELVIS]) { p.setStrokeCap(Paint.Cap.ROUND); return; }
        int bot = bottomStyle(b);
        if ((b.kind == Person.HUMAN && bot != BOT_SHORTS) || b.kind == Person.SOLDIER || b.kind == Person.MEDIC || b.kind == Person.THUG) {
            RB pel = b.rb[Person.PELVIS];
            local(c, pel.x, pel.y, pel.a);
            p.setStyle(Paint.Style.STROKE); p.setColor(alpha(0xFF14161c, 0.8f)); p.setStrokeWidth(3f * s);
            c.drawLine(-11f * s, -9f * s, 11f * s, -9f * s, p);
            if (detail) { p.setStyle(Paint.Style.FILL); p.setColor(0xFFc9a23a); rf.set(d * 4f * s - 2.2f * s, -11f * s, d * 4f * s + 2.2f * s, -7f * s); c.drawRect(rf, p); }
            c.restore();
        }
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    /** Tops V2 in the chest frame: stripes, hoodie, shirt and tie, plaid, jacket, printed tee. */
    private void topDetail(Draw2D c, Person b, float hl, float hw, float s, int d) {
        int col = bodyColor(b, b.shirt);
        int st = topStyle(b);
        p.setStyle(Paint.Style.STROKE);
        switch (st) {
            case TOP_STRIPES:
                p.setColor(alpha(dark(col, 0.45f), 0.8f)); p.setStrokeWidth(4f * s);
                for (int i = 0; i < 5; i++) { float y = -hl * 0.85f + i * hl * 0.4f; c.drawLine(-hw * 0.95f, y, hw * 0.95f, y, p); }
                break;
            case TOP_HOODIE: {
                // hood bunched behind the neck, front pocket and drawstrings
                p.setStyle(Paint.Style.FILL);
                p.setColor(dark(col, 0.6f)); c.drawCircle(-d * hw * 0.45f, -hl * 0.92f, hw * 0.62f, p);
                p.setColor(dark(col, 0.12f)); c.drawCircle(-d * hw * 0.45f, -hl * 0.92f, hw * 0.52f, p);
                p.setColor(dark(col, 0.2f));
                if (d > 0) rf.set(-hw * 0.1f, hl * 0.15f, hw * 0.95f, hl * 0.62f); else rf.set(-hw * 0.95f, hl * 0.15f, hw * 0.1f, hl * 0.62f);
                c.drawRoundRect(rf, 3f * s, 3f * s, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f * s); p.setColor(0xFFe9e5dc);
                c.drawLine(d * hw * 0.35f, -hl * 0.82f, d * hw * 0.3f, -hl * 0.35f, p);
                c.drawLine(d * hw * 0.6f, -hl * 0.82f, d * hw * 0.62f, -hl * 0.4f, p);
                break;
            }
            case TOP_SHIRT: {
                p.setStyle(Paint.Style.FILL);
                p.setColor(light(col, 0.2f));
                poly[0] = d * hw * 0.05f; poly[1] = -hl * 0.98f; poly[2] = d * hw * 0.85f; poly[3] = -hl * 0.98f; poly[4] = d * hw * 0.55f; poly[5] = -hl * 0.65f; c.drawPoly(poly, 3, p);
                p.setColor(dark(col, 0.5f));
                for (int i = 0; i < 4; i++) c.drawCircle(d * hw * 0.62f, -hl * 0.45f + i * hl * 0.38f, 1f * s, p);
                // tie
                int tie = ((outfit(b) >> 20) & 1) == 0 ? 0xFF8e1d24 : 0xFF23395e;
                p.setColor(tie);
                poly[0] = d * hw * 0.78f; poly[1] = -hl * 0.85f; poly[2] = d * hw * 0.98f; poly[3] = -hl * 0.85f;
                poly[4] = d * hw * 1.0f; poly[5] = hl * 0.05f; poly[6] = d * hw * 0.82f; poly[7] = hl * 0.2f;
                c.drawPoly(poly, 4, p);
                break;
            }
            case TOP_PLAID:
                p.setStrokeWidth(2.4f * s); p.setColor(alpha(dark(col, 0.4f), 0.6f));
                for (int i = 0; i < 5; i++) { float y = -hl * 0.85f + i * hl * 0.42f; c.drawLine(-hw * 0.95f, y, hw * 0.95f, y, p); }
                for (int i = 0; i < 3; i++) { float x = -hw * 0.66f + i * hw * 0.66f; c.drawLine(x, -hl * 0.95f, x, hl * 0.95f, p); }
                p.setStrokeWidth(0.9f * s); p.setColor(alpha(0xFFffffff, 0.3f));
                for (int i = 0; i < 5; i++) { float y = -hl * 0.64f + i * hl * 0.42f; c.drawLine(-hw * 0.95f, y, hw * 0.95f, y, p); }
                break;
            case TOP_JACKET: {
                // open jacket: inner shirt strip, zipper and lapels
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFe9e5dc);
                if (d > 0) rf.set(hw * 0.55f, -hl * 0.95f, hw * 0.98f, hl * 0.9f); else rf.set(-hw * 0.98f, -hl * 0.95f, -hw * 0.55f, hl * 0.9f);
                c.drawRect(rf, p);
                p.setColor(dark(col, 0.25f));
                poly[0] = d * hw * 0.55f; poly[1] = -hl * 0.95f; poly[2] = d * hw * 0.2f; poly[3] = -hl * 0.95f; poly[4] = d * hw * 0.5f; poly[5] = -hl * 0.35f; c.drawPoly(poly, 3, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f * s); p.setColor(0xFFb9c0ca);
                c.drawLine(d * hw * 0.55f, -hl * 0.3f, d * hw * 0.55f, hl * 0.9f, p);
                p.setColor(alpha(dark(col, 0.4f), 0.8f)); c.drawLine(-hw * 0.9f, hl * 0.55f, hw * 0.4f * d, hl * 0.55f, p);
                break;
            }
            case TOP_PRINT: {
                p.setStyle(Paint.Style.FILL);
                int ink = ((outfit(b) >> 21) & 1) == 0 ? 0xFFf2f0ea : 0xFF1b1d22;
                p.setColor(alpha(ink, 0.85f)); c.drawCircle(d * hw * 0.25f, -hl * 0.25f, hw * 0.45f, p);
                p.setColor(col); c.drawCircle(d * hw * 0.25f, -hl * 0.25f, hw * 0.28f, p);
                p.setColor(alpha(ink, 0.85f)); c.drawCircle(d * hw * 0.25f, -hl * 0.25f, hw * 0.12f, p);
                break;
            }
            default: {
                // plain tee: neckline and a couple of folds
                p.setStrokeWidth(1.3f * s); p.setColor(alpha(dark(col, 0.35f), 0.8f));
                rf.set(d * hw * 0.05f - hw * 0.4f, -hl * 1.15f, d * hw * 0.05f + hw * 0.4f, -hl * 0.72f); c.drawArc(rf, 20f, 140f, false, p);
                p.setColor(alpha(dark(col, 0.25f), 0.6f));
                c.drawLine(-hw * 0.5f, hl * 0.4f, -hw * 0.1f, hl * 0.6f, p); c.drawLine(hw * 0.2f, hl * 0.25f, hw * 0.6f, hl * 0.45f, p);
            }
        }
        if (st == TOP_TEE || st == TOP_STRIPES || st == TOP_PRINT || st == TOP_PLAID) {
            // shading on the side away from the light
            p.setStyle(Paint.Style.FILL); p.setColor(alpha(0xFF000000, 0.1f));
            rf.set(-d * hw * 1.0f - (d < 0 ? 0f : 0f), -hl * 0.9f, -d * hw * 0.55f, hl * 0.95f);
            if (d < 0) rf.set(hw * 0.55f, -hl * 0.9f, hw * 1.0f, hl * 0.95f);
            c.drawRect(rf, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** Hair V2: short, long, spiky, bald, ponytail, curly. */
    private void hair(Draw2D c, Person b, float r, int d) {
        int st = hairStyle(b);
        int col = bodyColor(b, b.hair);
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        switch (st) {
            case 3:                                     // bald: just a shine
                p.setColor(alpha(0xFFffffff, 0.22f)); c.drawCircle(-d * r * 0.1f, -r * 0.65f, r * 0.3f, p);
                return;
            case 1:                                     // long, down the back
                rf.set(-r * 1.06f, -r * 1.08f, r * 1.06f, -r * 0.36f); c.drawRoundRect(rf, r * 0.5f, r * 0.32f, p);
                if (d > 0) rf.set(-r * 1.1f, -r * 0.8f, -r * 0.2f, r * 1.05f); else rf.set(r * 0.2f, -r * 0.8f, r * 1.1f, r * 1.05f);
                c.drawRoundRect(rf, r * 0.35f, r * 0.35f, p);
                break;
            case 2: {                                   // spiky
                rf.set(-r * 1.02f, -r * 1.0f, r * 1.02f, -r * 0.4f); c.drawRoundRect(rf, r * 0.4f, r * 0.3f, p);
                for (int i = 0; i < 4; i++) {
                    float x = -r * 0.85f + i * r * 0.55f;
                    poly[0] = x - r * 0.28f; poly[1] = -r * 0.9f; poly[2] = x + r * 0.28f; poly[3] = -r * 0.9f; poly[4] = x - d * r * 0.18f; poly[5] = -r * 1.45f;
                    c.drawPoly(poly, 3, p);
                }
                if (d > 0) rf.set(-r * 1.04f, -r * 0.7f, -r * 0.4f, r * 0.05f); else rf.set(r * 0.4f, -r * 0.7f, r * 1.04f, r * 0.05f);
                c.drawRoundRect(rf, r * 0.3f, r * 0.3f, p);
                break;
            }
            case 4:                                     // ponytail
                rf.set(-r * 1.04f, -r * 1.06f, r * 1.04f, -r * 0.38f); c.drawRoundRect(rf, r * 0.45f, r * 0.3f, p);
                if (d > 0) rf.set(-r * 1.04f, -r * 0.7f, -r * 0.35f, r * 0.2f); else rf.set(r * 0.35f, -r * 0.7f, r * 1.04f, r * 0.2f);
                c.drawRoundRect(rf, r * 0.3f, r * 0.3f, p);
                c.drawCircle(-d * r * 1.25f, -r * 0.35f, r * 0.38f, p);
                c.drawCircle(-d * r * 1.38f, r * 0.15f, r * 0.3f, p);
                p.setColor(0xFFc0392b); c.drawCircle(-d * r * 1.05f, -r * 0.45f, r * 0.14f, p);
                break;
            case 5:                                     // curly
                for (int i = 0; i < 6; i++) { float a = 3.14f + i * 0.63f; c.drawCircle((float) Math.cos(a) * r * 0.85f - d * r * 0.1f, (float) Math.sin(a) * r * 0.85f - r * 0.1f, r * 0.42f, p); }
                c.drawCircle(-d * r * 0.95f, r * 0.0f, r * 0.38f, p);
                break;
            default:                                    // short boxy hair: a cap on top and a block at the back
                rf.set(-r * 1.04f, -r * 1.06f, r * 1.04f, -r * 0.38f); c.drawRoundRect(rf, r * 0.45f, r * 0.3f, p);
                if (d > 0) rf.set(-r * 1.04f, -r * 0.7f, -r * 0.35f, r * 0.2f); else rf.set(r * 0.35f, -r * 0.7f, r * 1.04f, r * 0.2f);
                c.drawRoundRect(rf, r * 0.3f, r * 0.3f, p);
        }
        if (detail) { p.setColor(alpha(0xFFffffff, 0.16f)); rf.set(-r * 0.6f, -r * 1.02f, r * 0.3f, -r * 0.82f); c.drawRoundRect(rf, r * 0.1f, r * 0.1f, p); }
    }

    private void drawHead(Draw2D c, Person b) {
        if (b.gibbed[Person.HEAD]) return;
        RB h = b.rb[Person.HEAD];
        float r = h.shapes.get(0).r;
        int col = hurtColor(b, Person.HEAD, b.skin);
        local(c, h.x, h.y, h.a);
        int d = b.dir;
        p.setStyle(Paint.Style.FILL);
        boolean boxy = b.kind != Person.SKELETON && b.kind != Person.ROBOT;
        p.setColor(dark(col, 0.62f));
        boolean rm = b.kind == Person.RUSTMAN;
        if (rm) {
            // a crest of rusty spikes running back over the skull
            p.setColor(0xFF2a1a10);
            for (int i = 0; i < 4; i++) {
                float x = -d * r * (0.15f + i * 0.28f);
                poly[0] = x - r * 0.2f; poly[1] = -r * 0.95f; poly[2] = x + r * 0.2f; poly[3] = -r * 0.95f; poly[4] = x - d * r * 0.25f; poly[5] = -r * (1.5f + (i % 2) * 0.25f);
                c.drawPoly(poly, 3, p);
            }
            p.setColor(0xFF8a4a1f);
            for (int i = 0; i < 4; i++) {
                float x = -d * r * (0.15f + i * 0.28f);
                poly[0] = x - r * 0.13f; poly[1] = -r * 0.95f; poly[2] = x + r * 0.13f; poly[3] = -r * 0.95f; poly[4] = x - d * r * 0.22f; poly[5] = -r * (1.42f + (i % 2) * 0.25f);
                c.drawPoly(poly, 3, p);
            }
            p.setColor(dark(col, 0.62f));
        }
        if (boxy) {
            // model V3: a wide cranium over a narrower jaw
            rf.set(-r - 1.4f, -r - 1.4f, r + 1.4f, r * 0.45f); c.drawRoundRect(rf, r * 0.5f, r * 0.5f, p);
            rf.set(-r * 0.86f - 1.4f, -r * 0.15f, r * 0.86f + 1.4f, r + 1.4f); c.drawRoundRect(rf, r * 0.38f, r * 0.38f, p);
        }
        else c.drawCircle(0, 0, r + 1.6f, p);
        p.setColor(col);
        if (boxy) {
            rf.set(-r, -r, r, r * 0.45f); c.drawRoundRect(rf, r * 0.46f, r * 0.46f, p);
            rf.set(-r * 0.86f, -r * 0.15f, r * 0.86f, r); c.drawRoundRect(rf, r * 0.34f, r * 0.34f, p);
            if (detail) {
                p.setColor(dark(col, 0.14f)); rf.set(-r, r * 0.35f, r, r); c.drawRoundRect(rf, r * 0.42f, r * 0.42f, p);
                p.setColor(alpha(0xFFffffff, 0.12f)); rf.set(-r * 0.7f, -r * 0.85f, r * 0.5f, -r * 0.45f); c.drawRoundRect(rf, r * 0.2f, r * 0.2f, p);
            }
        } else c.drawCircle(0, 0, r, p);
        float ex = d * r * 0.5f, ey = -r * 0.12f;
        float dmg = 1f - b.hp[Person.HEAD] / Person.maxHp(b, Person.HEAD);
        if (b.kind == Person.ROBOT) {
            p.setColor(bodyColor(b, 0xFF7f8c99));
            rf.set(-r * 0.95f, -r * 0.95f, r * 0.95f, r * 0.95f);
            c.drawRoundRect(rf, r * 0.25f, r * 0.25f, p);
            p.setColor(0xFF1b222b);
            if (d > 0) rf.set(-r * 0.05f, -r * 0.42f, r * 0.95f, r * 0.1f); else rf.set(-r * 0.95f, -r * 0.42f, r * 0.05f, r * 0.1f);
            c.drawRoundRect(rf, r * 0.1f, r * 0.1f, p);
            p.setColor(b.dead ? 0xFF3b4652 : 0xFF35e0ff);
            c.emissive(!b.dead);
            c.drawCircle(ex, -r * 0.16f, r * 0.14f, p);
            c.emissive(false);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(0xFF9aa5b1);
            c.drawLine(0, -r * 0.95f, 0, -r * 1.35f, p);
            if (dmg > 0.4f) { p.setStrokeWidth(1.4f); p.setColor(0xFF1b1d22); c.drawLine(-r * 0.6f, -r * 0.7f, -r * 0.1f, -r * 0.2f, p); c.drawLine(-r * 0.1f, -r * 0.2f, r * 0.2f, -r * 0.55f, p); }
            p.setStyle(Paint.Style.FILL); p.setColor(b.dead ? 0xFF555f6a : 0xFFff4d4d);
            c.drawCircle(0, -r * 1.4f, r * 0.12f, p);
        } else if (b.kind == Person.SKELETON) {
            p.setColor(0xFF2a2820);
            c.drawCircle(d * r * 0.42f, -r * 0.1f, r * 0.24f, p);
            c.drawCircle(-d * r * 0.1f, -r * 0.1f, r * 0.2f, p);
            poly[0] = d * r * 0.75f; poly[1] = r * 0.25f; poly[2] = d * r * 0.62f; poly[3] = r * 0.05f; poly[4] = d * r * 0.88f; poly[5] = r * 0.08f; c.drawPoly(poly, 3, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f);
            for (int i = -1; i <= 1; i++) c.drawLine(d * (r * 0.1f + i * r * 0.18f), r * 0.45f, d * (r * 0.1f + i * r * 0.18f), r * 0.78f, p);
            p.setStyle(Paint.Style.FILL);
        } else {
            boolean z = b.kind == Person.ZOMBIE;
            // ear on the back side of the head
            p.setColor(dark(col, 0.5f)); rf.set(-d * r * 0.25f - r * 0.22f, -r * 0.2f, -d * r * 0.25f + r * 0.22f, r * 0.32f); c.drawRoundRect(rf, r * 0.18f, r * 0.18f, p);
            p.setColor(dark(col, 0.08f)); rf.set(-d * r * 0.25f - r * 0.16f, -r * 0.14f, -d * r * 0.25f + r * 0.16f, r * 0.26f); c.drawRoundRect(rf, r * 0.14f, r * 0.14f, p);
            if (!z && !rm) hair(c, b, r, d);
            else { p.setColor(bodyColor(b, b.hair)); rf.set(-r * 1.0f, -r * 1.02f, r * 0.2f, -r * 0.55f); c.drawRoundRect(rf, r * 0.3f, r * 0.25f, p); }
            // nose sticking out at the front
            p.setColor(dark(col, 0.6f)); rf.set(d * r * 0.78f - r * 0.2f, -r * 0.08f, d * r * 0.78f + r * 0.3f, r * 0.3f);
            if (d < 0) rf.set(-r * 0.78f - r * 0.3f, -r * 0.08f, -r * 0.78f + r * 0.2f, r * 0.3f);
            c.drawRoundRect(rf, r * 0.16f, r * 0.16f, p);
            p.setColor(col); rf.set(rf.left + 1.1f, rf.top + 1.1f, rf.right - 1.1f, rf.bottom - 1.1f); c.drawRoundRect(rf, r * 0.12f, r * 0.12f, p);
            if (!z && detail) { p.setColor(alpha(0xFFe86a6a, 0.16f)); c.drawCircle(d * r * 0.4f, r * 0.32f, r * 0.2f, p); }
            // beard
            if (beard(b)) {
                p.setColor(bodyColor(b, b.hair));
                if (d > 0) rf.set(-r * 0.15f, r * 0.3f, r * 1.0f, r * 1.0f); else rf.set(-r * 1.0f, r * 0.3f, r * 0.15f, r * 1.0f);
                c.drawRoundRect(rf, r * 0.35f, r * 0.35f, p);
            }
            // a black eye after a beating
            if (dmg > 0.3f && !z && !b.dead) { p.setColor(alpha(0xFF4a2350, Math.min(0.55f, (dmg - 0.3f) * 1.2f))); c.drawCircle(ex, ey, r * 0.3f, p); }
            boolean scared = !b.dead && (b.flash > 0f || b.burning || b.panicT > 0f);
            if (b.dead && !z) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f); p.setColor(0xFF1b1b1b);
                float k = r * 0.2f;
                c.drawLine(ex - k, ey - k, ex + k, ey + k, p); c.drawLine(ex - k, ey + k, ex + k, ey - k, p);
                p.setStrokeWidth(1.6f);
                c.drawLine(d * r * 0.35f, r * 0.5f, d * r * 0.72f, r * 0.55f, p);
                if (gore) { p.setStyle(Paint.Style.FILL); p.setColor(0xFFd4606a); c.drawCircle(d * r * 0.6f, r * 0.6f, r * 0.1f, p); }
            } else if (b.ko > 0f && !z && !b.dead) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f); p.setColor(0xFF1b1b1b);
                c.drawLine(ex - r * 0.18f, ey, ex + r * 0.18f, ey, p);
                c.drawLine(d * r * 0.32f, r * 0.48f, d * r * 0.7f, r * 0.44f, p);
            } else {
                // eye white, pupil looking ahead, eyebrow
                p.setStyle(Paint.Style.FILL);
                p.setColor(z ? 0xFFd8d6a0 : (rm ? 0xFFffb04a : 0xFFf4f4f0));
                if (rm) c.emissive(!b.dead);
                rf.set(ex - r * 0.21f, ey - r * 0.17f, ex + r * 0.21f, ey + r * 0.17f); c.drawOval(rf, p);
                if (rm) c.emissive(false);
                p.setColor(z ? 0xFFd62020 : (rm ? 0xFF7a1a00 : 0xFF1b1b1b));
                float look = scared ? 0f : d * r * 0.07f;
                c.drawCircle(ex + look, ey + r * 0.02f, r * (scared ? 0.07f : 0.1f), p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.2f, r * 0.11f));
                p.setColor(hairStyle(b) == 3 ? dark(col, 0.4f) : dark(bodyColor(b, b.hair), 0.15f));
                float inner = scared ? -r * 0.06f : (b.kind == Person.THUG || z ? r * 0.08f : 0f);
                c.drawLine(ex - d * r * 0.22f, ey - r * 0.3f, ex + d * r * 0.2f, ey - r * 0.3f + inner, p);
                // mouth: neutral, open in pain or fear, or a zombie's sneer
                p.setStrokeWidth(1.6f);
                if (rm) {
                    // a jagged mouth full of broken teeth
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFF2a0a04);
                    rf.set(d > 0 ? r * 0.2f : -r * 0.85f, r * 0.34f, d > 0 ? r * 0.85f : -r * 0.2f, r * 0.68f); c.drawRect(rf, p);
                    p.setColor(0xFFe0d8b8);
                    for (int i = 0; i < 4; i++) { float tx = (d > 0 ? r * 0.25f : -r * 0.8f) + i * r * 0.15f; poly[0] = tx; poly[1] = r * 0.34f; poly[2] = tx + r * 0.1f; poly[3] = r * 0.34f; poly[4] = tx + r * 0.05f; poly[5] = r * 0.5f; c.drawPoly(poly, 3, p); }
                    p.setStyle(Paint.Style.STROKE);
                }
                else if (z) { p.setColor(0xFF4a1010); c.drawLine(d * r * 0.25f, r * 0.45f, d * r * 0.75f, r * 0.55f, p); }
                else if (scared) {
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFF3a0a0e);
                    rf.set(d * r * 0.55f - r * 0.17f, r * 0.34f, d * r * 0.55f + r * 0.17f, r * 0.7f); c.drawOval(rf, p);
                } else { p.setColor(0xFF1b1b1b); c.drawLine(d * r * 0.3f, r * 0.42f, d * r * 0.72f, r * 0.42f, p); }
            }
            p.setStyle(Paint.Style.FILL);
            // gore V4: a skull cracked by the blows, and the brain showing when it caves in
            if (gore && dmg > 0.45f && b.frozenT <= 0f) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f); p.setColor(z ? 0xFF2f4a14 : 0xFF5e0a10);
                c.drawLine(-d * r * 0.7f, -r * 0.85f, -d * r * 0.25f, -r * 0.4f, p);
                c.drawLine(-d * r * 0.25f, -r * 0.4f, -d * r * 0.05f, -r * 0.65f, p);
                c.drawLine(-d * r * 0.25f, -r * 0.4f, -d * r * 0.45f, -r * 0.05f, p);
                p.setStyle(Paint.Style.FILL);
                if (dmg > 0.8f) {
                    p.setColor(0xFFefe9d6); c.drawCircle(-d * r * 0.35f, -r * 0.62f, r * 0.48f, p);
                    p.setColor(z ? 0xFF8aa86a : 0xFFe39aa8); c.drawCircle(-d * r * 0.35f, -r * 0.62f, r * 0.38f, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1f); p.setColor(z ? 0xFF55703a : 0xFFb25a6a);
                    rf.set(-d * r * 0.35f - r * 0.25f, -r * 0.85f, -d * r * 0.35f + r * 0.05f, -r * 0.55f); c.drawArc(rf, 0f, 200f, false, p);
                    rf.set(-d * r * 0.35f - r * 0.05f, -r * 0.75f, -d * r * 0.35f + r * 0.25f, -r * 0.45f); c.drawArc(rf, 180f, 200f, false, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(alpha(0xFF8e1111, 0.6f)); c.drawCircle(-d * r * 0.1f, -r * 0.3f, r * 0.12f, p);
                }
            }
            // gore V6: a ruined chest or head fills the mouth with blood that runs down the chin
            if (gore && !z && !rm && !b.gibbed[Person.CHEST] && (b.hp[Person.CHEST] < -15f || dmg > 0.4f || b.soak[Person.HEAD] > 0.5f)) {
                p.setStyle(Paint.Style.FILL); p.setColor(alpha(0xFF7a0a10, 0.9f));
                rf.set(d > 0 ? r * 0.28f : -r * 0.78f, r * 0.4f, d > 0 ? r * 0.78f : -r * 0.28f, r * 0.56f); c.drawRoundRect(rf, 2f, 2f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.2f, r * 0.12f)); p.setColor(alpha(0xFF8e0f18, 0.9f));
                c.drawLine(d * r * 0.55f, r * 0.55f, d * r * 0.5f, r * (0.95f + 0.2f * (float) Math.sin(time * 2f + b.id)), p);
                p.setStyle(Paint.Style.FILL);
            }
            // gore V5: with the skull crushed an eye pops out and dangles on its nerve
            if (gore && dmg > 0.85f && !z && b.frozenT <= 0f) {
                float ex2 = d * r * 0.5f, ey2 = -r * 0.12f;
                float sway = (float) Math.sin(time * 3f + b.id) * r * 0.08f;
                float bx2 = ex2 + d * r * 0.25f + sway, by2 = ey2 + r * 0.85f;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, r * 0.1f)); p.setColor(0xFFa5202c);
                c.drawLine(ex2, ey2, bx2, by2 - r * 0.15f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF5a0a10); c.drawCircle(ex2, ey2, r * 0.22f, p);
                p.setColor(0xFFf4f4ee); c.drawCircle(bx2, by2, r * 0.26f, p);
                p.setColor(0xFF1b1b1b); c.drawCircle(bx2 + d * r * 0.05f, by2 + r * 0.04f, r * 0.11f, p);
                p.setColor(alpha(0xFFffffff, 0.6f)); c.drawCircle(bx2 - r * 0.08f, by2 - r * 0.08f, r * 0.05f, p);
            }
            hat(c, b, r);
        }
        c.restore();
    }

    private void hat(Draw2D c, Person b, float r) {
        p.setStyle(Paint.Style.FILL);
        int d = b.dir;
        switch (b.kind) {
            case Person.SOLDIER:
                p.setColor(bodyColor(b, 0xFF3f4a2c));
                rf.set(-r * 1.12f, -r * 1.2f, r * 1.12f, r * 0.9f); c.drawArc(rf, 180f, 180f, true, p);
                rf.set(-r * 1.25f, -r * 0.22f, r * 1.25f, r * 0.02f); c.drawRoundRect(rf, r * 0.1f, r * 0.1f, p);
                break;
            case Person.MEDIC:
                p.setColor(bodyColor(b, 0xFFf4f6f8));
                rf.set(-r * 0.98f, -r * 1.05f, r * 0.98f, r * 0.55f); c.drawArc(rf, 180f, 180f, true, p);
                p.setColor(0xFFe0332c);
                rf.set(-r * 0.08f, -r * 0.92f, r * 0.08f, -r * 0.4f); c.drawRect(rf, p);
                rf.set(-r * 0.26f, -r * 0.74f, r * 0.26f, -r * 0.58f); c.drawRect(rf, p);
                break;
            case Person.FIREFIGHTER:
                p.setColor(bodyColor(b, 0xFFf2b134));
                rf.set(-r * 1.1f, -r * 1.25f, r * 1.1f, r * 0.85f); c.drawArc(rf, 180f, 180f, true, p);
                rf.set(-d * r * 0.6f - r * 0.75f, -r * 0.24f, -d * r * 0.6f + r * 0.75f, r * 0.04f); c.drawRoundRect(rf, r * 0.12f, r * 0.12f, p);
                p.setColor(0xFFd5d9de); c.drawCircle(d * r * 0.55f, -r * 0.55f, r * 0.2f, p);
                break;
            case Person.THUG:
                p.setColor(bodyColor(b, 0xFF1c1e22));
                rf.set(-r * 1.02f, -r * 1.12f, r * 1.02f, r * 0.6f); c.drawArc(rf, 180f, 180f, true, p);
                if (!b.dead) {
                    p.setColor(0xFF0d0e10);
                    float xa = d * r * 0.15f, xb = d * r * 0.95f;
                    rf.set(Math.min(xa, xb), -r * 0.3f, Math.max(xa, xb), r * 0.05f); c.drawRoundRect(rf, r * 0.1f, r * 0.1f, p);
                }
                break;
            default: break;
        }
    }

    private void gear(Draw2D c, Person b) {
        if (b.kind != Person.SOLDIER && b.kind != Person.FIREFIGHTER) return;
        if (b.severed[Person.SH_F] || b.severed[Person.EL_F] || b.gibbed[Person.FARM_F] || b.gibbed[Person.CHEST]) return;
        float s = b.scale;
        RB f = b.rb[Person.FARM_F];
        float hl = f.shapes.get(0).hl;
        float hx = f.localToWorldX(0, hl), hy = f.localToWorldY(0, hl);
        float ux = -(float) Math.sin(f.a), uy = (float) Math.cos(f.a);        // elbow -> wrist
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        if (b.kind == Person.SOLDIER) {
            // the same rifle model as the loose one, gripped at the hand
            c.save();
            c.translate(hx, hy);
            c.rotate((float) Math.toDegrees(Math.atan2(uy, ux)));
            if (ux < 0) c.scale(1f, -1f);
            c.scale(s * 0.85f, s * 0.85f);
            c.translate(11f, -8f);
            drawGun(c, 1, 25f, false, b.dead ? 0 : 1);
            c.restore();
            p.setStyle(Paint.Style.STROKE);
        } else {
            RB ch = b.rb[Person.CHEST];
            float tx = ch.localToWorldX(-b.dir * 13f * s, 6f * s), ty = ch.localToWorldY(-b.dir * 13f * s, 6f * s);
            p.setColor(bodyColor(b, 0xFFc93a2c)); p.setStrokeWidth(10f * s);
            c.drawLine(tx, ty - 10f * s, tx, ty + 14f * s, p);
            p.setColor(0xFF1d1f24); p.setStrokeWidth(2.6f * s);
            float mx = (tx + hx) * 0.5f, my = Math.max(ty, hy) + 14f * s;
            c.drawLine(tx, ty + 14f * s, mx, my, p);
            c.drawLine(mx, my, hx, hy, p);
            p.setColor(0xFFb9c0ca); p.setStrokeWidth(4f * s);
            c.drawLine(hx, hy, hx + ux * 12f * s, hy + uy * 12f * s, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void inspectOverlay(Draw2D c, Person b) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < Person.NPARTS; i++) {
            if (i == Person.HEAD || b.gibbed[i]) continue;
            Shape s = b.rb[i].shapes.get(0);
            float h = Math.max(0f, Math.min(1f, b.hp[i] / Person.maxHp(b, i)));
            int col = b.broken[i] ? 0xFFc061ff : (h > 0.5f ? mix(0xFFf2d13a, 0xFF4cdc6b, (h - 0.5f) * 2f) : mix(0xFFe0463c, 0xFFf2d13a, h * 2f));
            p.setColor(alpha(col, 0.6f));
            p.setStrokeWidth(s.r * 2f + 2f);
            c.drawLine(s.cx - s.ax * s.hl, s.cy - s.ay * s.hl, s.cx + s.ax * s.hl, s.cy + s.ay * s.hl, p);
        }
        RB hd = b.rb[Person.HEAD];
        float hh = Math.max(0f, b.hp[Person.HEAD] / Person.maxHp(b, Person.HEAD));
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(hh > 0.5f ? 0xFF4cdc6b : 0xFFe0463c, 0.45f));
        c.drawCircle(hd.x, hd.y, hd.shapes.get(0).r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f);
        p.setColor(0xCCffffff);
        c.drawCircle(b.cx(), b.cy() - 40f * b.scale, b.radius() * 0.8f, p);
        p.setStyle(Paint.Style.FILL);
    }
}
