package com.frameboost.ragdoll;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/**
 * Screen-space interface in the sandbox style: a category rail on the left, a catalog panel with a grid of
 * items next to it, and the top buttons. In challenges a bottom dock holds the allowed tools. Hit testing + drawing.
 */
final class Ui {
    static final int NONE = 0, BLOCK = 1, TAB = 100, ITEM = 200, BTN = 300, RECENT = 500;
    static final int BTN_PAUSE = 0, BTN_SLOW = 1, BTN_GRAV = 2, BTN_UNDO = 3, BTN_CLEAR = 4, BTN_SOUND = 5, BTN_MENU = 6, BTN_COUNT = 7;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final RectF r2 = new RectF();

    float d = 1f;
    int sw, sh;
    int cat = 0;
    boolean stripOpen = false;
    float scrollX, scrollY;
    // layout
    float tabH, stripH, topH, cardW, cardH, gap, railW, panelW, headH;
    final String[] btnLabel = new String[BTN_COUNT];
    final boolean[] btnOn = new boolean[BTN_COUNT];
    final boolean[] btnHidden = new boolean[BTN_COUNT];
    int[] cats = Items.PALETTE;
    boolean showFps;
    boolean dock;              // challenge mode: the bottom bar holds the allowed tools directly
    String dockBadge;          // e.g. "x3" uses left
    int gravMode;              // for the gravity icon
    float infoW;
    private final float[] btnX = new float[BTN_COUNT], btnW = new float[BTN_COUNT];

    final java.util.HashSet<Integer> active = new java.util.HashSet<>();
    String toast;
    float toastT;

    void layout(int w, int h, float density) {
        sw = w; sh = h; d = density;
        tabH = 50 * d; stripH = 88 * d; topH = 40 * d;
        cardW = 84 * d; cardH = 86 * d; gap = 7 * d;
        // 1.2: the new catalog has three columns when the screen is wide enough, two on small ones
        cols = w / d >= 700f ? 3 : 2;
        railW = 70 * d; panelW = cols * cardW + (cols + 1) * gap; headH = 46 * d;
        chip = 38 * d; recentH = chip + 22 * d;
        layoutKey = -1;
        p.setTextSize(12 * d);
        placeButtons();
    }

    /**
     * The top-right buttons share the free space right of the rail and the open catalog: on narrow screens
     * they get smaller instead of hiding behind the panel (called every frame, as the catalog opens and closes).
     */
    void placeButtons() {
        int n = 0;
        for (int i = 0; i < BTN_COUNT; i++) if (!btnHidden[i]) n++;
        if (n == 0) return;
        float gap = 6 * d, avail = sw - leftW() - 16 * d;
        float w = Math.max(24 * d, Math.min(topH, (avail - gap * (n - 1)) / n));
        float x = sw - 8 * d;
        int[] order = {BTN_MENU, BTN_PAUSE, BTN_SLOW, BTN_GRAV, BTN_UNDO, BTN_CLEAR, BTN_SOUND};
        for (int oi = order.length - 1; oi >= 0; oi--) {
            int i = order[oi];
            if (btnHidden[i]) continue;
            btnW[i] = w;
            x -= btnW[i];
            btnX[i] = x;
            x -= gap;
        }
        infoW = Math.max(120 * d, Math.min(300 * d, buttonsLeft() - railW - 20 * d));
    }

    /** Width covered by the rail (and the open catalog) on the left. */
    float leftW() { return dock ? 0f : railW + (stripOpen ? panelW : 0f); }
    float infoX() { return dock ? 8 * d : leftW() + 8 * d; }

    float rowH() { return Math.min(60 * d, (sh - 8 * d) / (float) Math.max(1, cats.length)); }
    float railRowY(int i) { return 4 * d + i * rowH(); }
    /** Rail row of a category, or -1. */
    int railIndex(int cat) { for (int i = 0; i < cats.length; i++) if (cats[i] == cat) return i; return -1; }

    // ---------------------------------------------------------- 1.2: the new object / NPC catalog ----

    int cols = 2;
    float chip, recentH;
    /** Last items picked from the catalog (any category), newest first. */
    final int[] recent = new int[6];
    int nRecent;
    /** Item whose card is being held: its sheet is shown next to the catalog (-1 = none). */
    int detail = -1;
    private float[] posX = new float[0], posY = new float[0];
    private String[] secName = new String[0];
    private float[] secY = new float[0];
    private int nSec, layoutKey = -1;
    private float contentH;

    void pushRecent(int id) {
        int k = 0;
        while (k < nRecent && recent[k] != id) k++;
        if (k == nRecent) { if (nRecent < recent.length) nRecent++; k = nRecent - 1; }
        for (int i = k; i > 0; i--) recent[i] = recent[i - 1];
        recent[0] = id;
    }

    /** The "Recientes" row is shown in the object, NPC and weapon catalogs (not in mods, styles or challenges). */
    boolean recentShown() { return nRecent > 0 && cat != Items.CAT_MODS && cat != Items.CAT_STYLE && cat != Items.CAT_CHAL; }
    float listTop() { return headH + (recentShown() ? recentH : 0f); }

    /** Places the cards of the open category in sections (computed once per category and screen). */
    private void relayout() {
        Items.Item[] items = Items.CATS[cat];
        int key = cat * 100000 + items.length * 10 + cols;
        if (key == layoutKey) return;
        layoutKey = key;
        if (posX.length < items.length) { posX = new float[items.length]; posY = new float[items.length]; }
        String[] names = Items.sectionNames(cat);
        int[][] ids = Items.sectionIds(cat);
        boolean[] placed = new boolean[items.length];
        int ns = names == null ? 0 : names.length;
        secName = new String[ns + 1]; secY = new float[ns + 1]; nSec = 0;
        float y = gap * 0.6f;
        for (int sec = 0; sec <= ns; sec++) {
            // the items of this section, in the section's order; the last pass takes whatever is left
            int col = 0;
            boolean header = false;
            for (int pass = 0; pass < (sec < ns ? ids[sec].length : items.length); pass++) {
                int i = -1;
                if (sec < ns) { for (int j = 0; j < items.length; j++) if (!placed[j] && items[j].id == ids[sec][pass]) { i = j; break; } }
                else if (!placed[pass]) i = pass;
                if (i < 0) continue;
                if (!header && ns > 0) {
                    secName[nSec] = sec < ns ? names[sec] : "Más"; secY[nSec] = y; nSec++;
                    y += 22 * d;
                    header = true;
                }
                placed[i] = true;
                posX[i] = railW + gap + col * (cardW + gap);
                posY[i] = y;
                if (++col == cols) { col = 0; y += cardH + gap; }
            }
            if (col > 0) y += cardH + gap;
            if (header) y += 4 * d;
        }
        contentH = y;
    }

    float cardX(int i) { relayout(); return posX[i]; }
    float cardY(int i) { relayout(); return listTop() + posY[i] - scrollY; }

    float maxScrollY() {
        relayout();
        return Math.max(0, listTop() + contentH + gap - sh);
    }

    void toast(String s) { toast = s; toastT = 2.2f; }

    float btnLeft(int i) { return btnHidden[i] ? Float.MAX_VALUE : btnX[i]; }

    /** Left edge of the right-hand button group (the info box must stop before it). */
    private float buttonsLeft() {
        float m = sw;
        for (int i = 0; i < BTN_COUNT; i++) if (!btnHidden[i]) m = Math.min(m, btnX[i]);
        return m;
    }

    float stripTop() { return sh - tabH - stripH; }

    float contentW(int n) { return n * (cardW + gap) + gap; }

    float maxScroll() {
        int n = Items.CATS[cat].length;
        return Math.max(0, contentW(n) - sw);
    }

    /** What is under the screen point? */
    int hit(float x, float y) {
        if (y >= sh - tabH && dock) {
            int n = Math.max(1, Items.CATS[Items.CAT_CHAL].length);
            int i = (int) (x / (sw / (float) n));
            return ITEM + Math.max(0, Math.min(n - 1, i));
        }
        if (!dock && x < railW) {
            int i = (int) ((y - 4 * d) / rowH());
            if (i >= 0 && i < cats.length) return TAB + cats[i];
            return BLOCK;
        }
        if (!dock && stripOpen && x < railW + panelW) {
            float lt = listTop();
            if (recentShown() && y >= headH && y < lt) {
                int k = (int) ((x - railW - gap) / (chip + gap * 0.6f));
                if (k >= 0 && k < nRecent && x - railW - gap - k * (chip + gap * 0.6f) <= chip) return RECENT + k;
                return BLOCK;
            }
            if (y > lt) {
                Items.Item[] items = Items.CATS[cat];
                for (int i = 0; i < items.length; i++) {
                    float cx = cardX(i), cy = cardY(i);
                    if (x >= cx && x <= cx + cardW && y >= cy && y <= cy + cardH) return ITEM + i;
                }
            }
            return BLOCK;
        }
        if (y <= topH + 6 * d) {
            for (int i = 0; i < BTN_COUNT; i++)
                if (!btnHidden[i] && x >= btnX[i] && x <= btnX[i] + btnW[i] && y >= 4 * d && y <= 4 * d + topH) return BTN + i;
        }
        return NONE;
    }

    void update(float dt) {
        if (toastT > 0) toastT -= dt;
        placeButtons();
    }

    // ------------------------------------------------------------------------------ drawing -----

    void draw(Canvas c, int selectedTool, String hudName, String hudHint, float fps, int bodies, boolean confirmClear) {
        // top-left info
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99141820);
        float ix = infoX(), iw = Math.min(infoW, buttonsLeft() - ix - 12 * d);
        boolean info = iw >= 100 * d;                // on small screens it makes way for the catalog
        if (info) {
            r.set(ix, 4 * d, ix + iw, 4 * d + topH + 14 * d);
            c.drawRoundRect(r, 8 * d, 8 * d, p);
        }
        if (info) {
            p.setColor(0xFF2fd0b5);
            p.setTextSize(14 * d);
            p.setTextAlign(Paint.Align.LEFT);
            p.setFakeBoldText(true);
            drawFitted(c, hudName, ix + 8 * d, 22 * d, iw - 16 * d);
            p.setFakeBoldText(false);
            p.setColor(0xFFd5dbe6);
            p.setTextSize(10 * d);
            drawFitted(c, hudHint, ix + 8 * d, 38 * d, iw - 16 * d);
            p.setColor(0x88ffffff);
            p.setTextSize(9 * d);
            if (showFps) c.drawText(String.format("%d FPS · %d objetos", (int) fps, bodies), ix + 8 * d, 52 * d, p);
            else c.drawText(bodies + " objetos", ix + 8 * d, 52 * d, p);
        }

        // top-right buttons
        for (int i = 0; i < BTN_COUNT; i++) {
            if (btnHidden[i]) continue;
            boolean on = btnOn[i] || (i == BTN_CLEAR && confirmClear);
            p.setColor(on ? 0xEEf2b134 : 0xCC1b2029);
            r.set(btnX[i], 4 * d, btnX[i] + btnW[i], 4 * d + topH);
            c.drawRoundRect(r, 8 * d, 8 * d, p);
            btnIcon(c, i, btnX[i] + btnW[i] / 2, 4 * d + topH / 2, topH * 0.27f, on ? 0xFF1b2029 : 0xFFe9edf4, confirmClear);
        }

        if (dock) { drawDock(c, selectedTool); drawToast(c); return; }

        // catalog panel (1.2): header, recently used items, and the cards of the open category in sections
        if (stripOpen) drawCatalog(c, selectedTool);

        // category rail
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xF2121418);
        c.drawRect(0, 0, railW, sh, p);
        p.setColor(0x22ffffff);
        c.drawRect(railW - 1.5f * d, 0, railW, sh, p);
        int n = cats.length;
        float rh = rowH();
        for (int i = 0; i < n; i++) {
            int ci = cats[i];
            boolean sel = ci == cat && stripOpen;
            float y0 = railRowY(i);
            if (sel) {
                p.setColor(0xFF2a2e36);
                r.set(3 * d, y0 + 1.5f * d, railW - 3 * d, y0 + rh - 1.5f * d);
                c.drawRoundRect(r, 6 * d, 6 * d, p);
                p.setColor(0xFF2fd0b5);
                c.drawRect(0, y0 + 4 * d, 3 * d, y0 + rh - 4 * d, p);
            }
            boolean small = rh < 44 * d;
            float iconS = Math.min(9 * d, rh * 0.22f);
            catIcon(c, ci, railW / 2, y0 + (small ? rh * 0.36f : rh * 0.4f), iconS, false);
            p.setStyle(Paint.Style.FILL);
            p.setColor(sel ? 0xFF2fd0b5 : 0xFFd5dbe6);
            p.setTextSize(Math.min(10.5f * d, rh * 0.26f));
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(sel);
            drawFittedCentered(c, Items.CAT_NAMES[ci], railW / 2, y0 + rh - (small ? 3 * d : 7 * d), railW - 6 * d);
            p.setFakeBoldText(false);
        }
        drawToast(c);
    }

    private void drawCatalog(Canvas c, int selectedTool) {
        relayout();
        int accent = Items.CAT_COLOR[Math.max(0, Math.min(Items.CAT_COLOR.length - 1, cat))];
        float px0 = railW, px1 = railW + panelW, lt = listTop();
        Items.Item[] items = Items.CATS[cat];
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xF0171a20);
        c.drawRect(px0, 0, px1, sh, p);
        p.setColor(0x22ffffff);
        c.drawRect(px1 - 1.5f * d, 0, px1, sh, p);
        // cards
        c.save();
        c.clipRect(px0, lt - 2 * d, px1, sh);
        for (int sct = 0; sct < nSec; sct++) {
            float hy = lt + secY[sct] - scrollY;
            if (hy + 22 * d < lt || hy > sh) continue;
            p.setColor(accent);
            c.drawRect(px0 + gap, hy + 7 * d, px0 + gap + 3 * d, hy + 17 * d, p);
            p.setColor(0xFFb9c2d0);
            p.setTextSize(11 * d);
            p.setTextAlign(Paint.Align.LEFT);
            p.setFakeBoldText(true);
            drawFitted(c, secName[sct].toUpperCase(), px0 + gap + 8 * d, hy + 16 * d, panelW - 3 * gap);
            p.setFakeBoldText(false);
            p.setColor(0x1effffff);
            float tw = p.measureText(secName[sct].toUpperCase());
            c.drawRect(px0 + gap + 14 * d + tw, hy + 12 * d, px1 - gap, hy + 12 * d + 1.2f * d, p);
        }
        for (int i = 0; i < items.length; i++) {
            float x0 = cardX(i), cy0 = cardY(i);
            if (cy0 + cardH < lt || cy0 > sh) continue;
            boolean sel = items[i].id == selectedTool || active.contains(items[i].id);
            p.setStyle(Paint.Style.FILL);
            p.setColor(sel ? 0xFF343b49 : 0xFF252a32);
            r.set(x0, cy0, x0 + cardW, cy0 + cardH);
            c.drawRoundRect(r, 8 * d, 8 * d, p);
            // a tinted tile behind the icon, in the colour of the category
            p.setColor(Renderer.alpha(accent, sel ? 0.26f : 0.13f));
            r2.set(x0 + 3 * d, cy0 + 3 * d, x0 + cardW - 3 * d, cy0 + cardH * 0.56f);
            c.drawRoundRect(r2, 6 * d, 6 * d, p);
            p.setColor(0x10ffffff);
            r2.set(x0 + 3 * d, cy0 + 3 * d, x0 + cardW - 3 * d, cy0 + cardH * 0.22f);
            c.drawRoundRect(r2, 6 * d, 6 * d, p);
            if (sel) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.5f * d);
                p.setColor(accent);
                c.drawRoundRect(r, 8 * d, 8 * d, p);
                p.setStyle(Paint.Style.FILL);
            }
            float iconY = cy0 + cardH * 0.31f, iconS = cardH * 0.26f;
            if (items[i].id >= Items.MOD_CREATE) letterIcon(c, items[i], x0 + cardW / 2, iconY, iconS);
            else drawIcon(c, items[i].id, x0 + cardW / 2, iconY, iconS);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFeef1f6);
            p.setTextSize(11.5f * d);
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true);
            drawFittedCentered(c, items[i].name, x0 + cardW / 2, cy0 + cardH * 0.72f, cardW - 8 * d);
            p.setFakeBoldText(false);
            String tag = Items.tag(items[i]);
            if (tag.length() > 0) {
                p.setColor(0xFF8f9aab);
                p.setTextSize(8.5f * d);
                c.drawText(ellipsize(tag, cardW - 10 * d), x0 + cardW / 2, cy0 + cardH * 0.89f, p);
            }
        }
        c.restore();
        // header: the category name, how many things it holds, and its colour
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xF0171a20);
        c.drawRect(px0, 0, px1 - 1.5f * d, lt - 2 * d, p);
        p.setColor(accent);
        c.drawRect(px0, headH - 3 * d, px0 + panelW * 0.35f, headH - 1.5f * d, p);
        p.setColor(0xFFffffff);
        p.setTextSize(15 * d);
        p.setTextAlign(Paint.Align.LEFT);
        p.setFakeBoldText(true);
        drawFitted(c, Items.CAT_NAMES[cat], px0 + gap + 2 * d, 22 * d, panelW * 0.62f);
        p.setFakeBoldText(false);
        p.setColor(0xFF8f9aab);
        p.setTextSize(10 * d);
        drawFitted(c, items.length + (items.length == 1 ? " elemento" : " elementos") + " · mantén pulsado para ver la ficha", px0 + gap + 2 * d, 37 * d, panelW - 2 * gap);
        // recently used, from any category
        if (recentShown()) {
            p.setColor(0xFF8f9aab);
            p.setTextSize(9.5f * d);
            p.setFakeBoldText(true);
            c.drawText("RECIENTES", px0 + gap, headH + 12 * d, p);
            p.setFakeBoldText(false);
            for (int k = 0; k < nRecent; k++) {
                float x = railW + gap + k * (chip + gap * 0.6f), y = headH + 16 * d;
                if (x + chip > px1 - gap) break;
                boolean sel = recent[k] == selectedTool;
                p.setColor(sel ? 0xFF343b49 : 0xFF252a32);
                r.set(x, y, x + chip, y + chip);
                c.drawRoundRect(r, 7 * d, 7 * d, p);
                if (sel) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f * d); p.setColor(accent); c.drawRoundRect(r, 7 * d, 7 * d, p); p.setStyle(Paint.Style.FILL); }
                drawIcon(c, recent[k], x + chip / 2, y + chip / 2, chip * 0.3f);
                p.setStyle(Paint.Style.FILL);
            }
        }
        // scroll bar
        float ms = maxScrollY();
        if (ms > 0) {
            float trackH = sh - lt - 8 * d, barH = Math.max(24 * d, trackH * sh / (sh + ms));
            float by = lt + (trackH - barH) * (scrollY / ms);
            p.setColor(0x55ffffff);
            r.set(px1 - 5 * d, by, px1 - 2.5f * d, by + barH);
            c.drawRoundRect(r, 2 * d, 2 * d, p);
        }
        if (detail >= 0 && detail < items.length) drawSheet(c, items[detail], accent, cardY(detail));
    }

    /** The sheet of the held card: a big icon, the name, the category and the full description. */
    private void drawSheet(Canvas c, Items.Item it, int accent, float nearY) {
        float w = Math.min(300 * d, sw - railW - panelW - 24 * d);
        if (w < 160 * d) return;
        float x = railW + panelW + 12 * d, h = 150 * d;
        float y = Math.max(8 * d, Math.min(sh - h - 8 * d, nearY - 20 * d));
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xF2121418);
        r.set(x, y, x + w, y + h);
        c.drawRoundRect(r, 12 * d, 12 * d, p);
        p.setColor(accent);
        r.set(x, y, x + 5 * d, y + h);
        c.drawRect(x, y + 12 * d, x + 3.5f * d, y + h - 12 * d, p);
        p.setColor(Renderer.alpha(accent, 0.16f));
        r.set(x + 14 * d, y + 14 * d, x + 74 * d, y + 74 * d);
        c.drawRoundRect(r, 10 * d, 10 * d, p);
        if (it.id >= Items.MOD_CREATE) letterIcon(c, it, x + 44 * d, y + 44 * d, 20 * d);
        else drawIcon(c, it.id, x + 44 * d, y + 44 * d, 20 * d);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFffffff);
        p.setTextSize(15 * d);
        p.setTextAlign(Paint.Align.LEFT);
        p.setFakeBoldText(true);
        drawFitted(c, it.name, x + 86 * d, y + 36 * d, w - 98 * d);
        p.setFakeBoldText(false);
        p.setColor(accent);
        p.setTextSize(10 * d);
        drawFitted(c, Items.CAT_NAMES[cat].toUpperCase(), x + 86 * d, y + 54 * d, w - 98 * d);
        // the description, wrapped to the sheet
        p.setColor(0xFFd5dbe6);
        p.setTextSize(11 * d);
        StringBuilder tb = new StringBuilder(it.hint == null ? "" : it.hint.replace(" · ", ". "));
        for (int i = 2; i < tb.length(); i++) if (tb.charAt(i - 2) == '.' && tb.charAt(i - 1) == ' ') tb.setCharAt(i, Character.toUpperCase(tb.charAt(i)));
        if (tb.length() > 0 && !(tb.charAt(tb.length() - 1) == '.')) tb.append('.');
        String text = tb.toString();
        float ty = y + 98 * d, maxW = w - 28 * d;
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int lines = 0;
        for (int i = 0; i < words.length && lines < 4; i++) {
            String tryL = line.length() == 0 ? words[i] : line + " " + words[i];
            if (p.measureText(tryL) > maxW && line.length() > 0) {
                c.drawText(line.toString(), x + 14 * d, ty, p);
                ty += 15 * d; lines++;
                line.setLength(0); line.append(words[i]);
            } else { line.setLength(0); line.append(tryL); }
        }
        if (lines < 4 && line.length() > 0) c.drawText(line.toString(), x + 14 * d, ty, p);
    }

    private void drawDock(Canvas c, int selectedTool) {
        Items.Item[] items = Items.CATS[Items.CAT_CHAL];
        int n = Math.max(1, items.length);
        float tw = sw / (float) n;
        for (int i = 0; i < items.length; i++) {
            boolean sel = items[i].id == selectedTool;
            p.setStyle(Paint.Style.FILL);
            p.setColor(sel ? 0xFF3a4560 : 0xF0161a22);
            r.set(i * tw, sh - tabH, (i + 1) * tw, sh);
            c.drawRect(r, p);
            if (sel) { p.setColor(0xFF2fd0b5); c.drawRect(i * tw, sh - tabH, (i + 1) * tw, sh - tabH + 3 * d, p); }
            p.setColor(0x33ffffff);
            c.drawRect(i * tw, sh - tabH, i * tw + 1.5f, sh, p);
            drawIcon(c, items[i].id, i * tw + tw / 2 - 40 * d, sh - tabH / 2, 14 * d);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFe9edf4);
            p.setTextSize(14 * d);
            p.setTextAlign(Paint.Align.LEFT);
            p.setFakeBoldText(true);
            String label = items[i].name + (dockBadge != null && Items.isShot(items[i].id) || dockBadge != null && items[i].id == Items.DETONATE ? "  " + dockBadge : "");
            drawFitted(c, label, i * tw + tw / 2 - 20 * d, sh - tabH / 2 + 5 * d, tw / 2 + 10 * d);
            p.setFakeBoldText(false);
        }
    }

    private void drawToast(Canvas c) {
        if (toastT > 0 && toast != null) {
            p.setTextSize(14 * d);
            p.setTextAlign(Paint.Align.CENTER);
            while (p.measureText(toast) > sw - 60 * d && p.getTextSize() > 8 * d) p.setTextSize(p.getTextSize() - 0.5f * d);
            float w = p.measureText(toast) + 28 * d;
            float ty = dock ? sh - tabH - 84 * d : sh - 30 * d;
            float tx = (leftW() + sw) / 2f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xE6000000, Math.min(1f, toastT * 2f)));
            r.set(tx - w / 2, ty - 22 * d, tx + w / 2, ty + 12 * d);
            c.drawRoundRect(r, 14 * d, 14 * d, p);
            p.setColor(alpha(0xFFffffff, Math.min(1f, toastT * 2f)));
            c.drawText(toast, tx, ty, p);
        }
    }

    /** Icon for workshop mods and styles: coloured tile with the initial (or a symbol). */
    private void letterIcon(Canvas c, Items.Item it, float cx, float cy, float s) {
        int id = it.id;
        int[] pal = {0xFFe0463c, 0xFF3aa0e0, 0xFF4cbf6b, 0xFF2fd0b5, 0xFFb06ad8, 0xFFf27ab0, 0xFF2fb5a8, 0xFFdd7b2f};
        int col = id == Items.MOD_CREATE ? 0xFF4a5568 : pal[Math.abs(id * 7 + it.name.length()) % pal.length];
        if (id >= Items.STYLE_BASE) {
            int[] wall = {0xFF2f3846, 0xFFdde5ea, 0xFF0f1630, 0xFF6b3b32, 0xFF0a0612, 0xFFe8c98a, 0xFF2a2e35};
            int[] flr = {0xFF666d7a, 0xFFf2f6f8, 0xFF3a4258, 0xFF7a5636, 0xFF00e5ff, 0xFFe6b867, 0xFF5a5f68};
            int k = Math.max(0, Math.min(wall.length - 1, id - Items.STYLE_BASE));
            box(c, cx - s * 0.9f, cy - s * 0.7f, cx + s * 0.9f, cy + s * 0.7f, wall[k], s * 0.12f);
            if (k == Renderer.SANDBOX) for (int g = -1; g <= 1; g++) {
                line(c, cx + g * s * 0.45f, cy - s * 0.6f, cx + g * s * 0.45f, cy + s * 0.25f, Math.max(1f, s * 0.05f), 0xFF59606c);
                line(c, cx - s * 0.8f, cy - s * 0.2f + g * s * 0.3f, cx + s * 0.8f, cy - s * 0.2f + g * s * 0.3f, Math.max(1f, s * 0.05f), 0xFF59606c);
            }
            box(c, cx - s * 0.9f, cy + s * 0.25f, cx + s * 0.9f, cy + s * 0.7f, flr[k], s * 0.12f);
            return;
        }
        box(c, cx - s * 0.8f, cy - s * 0.7f, cx + s * 0.8f, cy + s * 0.7f, col, s * 0.2f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFffffff);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true);
        p.setTextSize(s * 1.2f);
        String t = id == Items.MOD_CREATE ? "+" : it.name.substring(0, 1).toUpperCase();
        c.drawText(t, cx, cy + s * 0.42f, p);
        p.setFakeBoldText(false);
    }

    private final android.graphics.Path path = new android.graphics.Path();

    /** Vector icons for the top bar. */
    private void btnIcon(Canvas c, int i, float cx, float cy, float s, int col, boolean confirmClear) {
        p.setColor(col);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s * 0.24f);
        switch (i) {
            case BTN_MENU:
                p.setStyle(Paint.Style.STROKE);
                for (int k = -1; k <= 1; k++) c.drawLine(cx - s, cy + k * s * 0.6f, cx + s, cy + k * s * 0.6f, p);
                break;
            case BTN_PAUSE:
                p.setStyle(Paint.Style.FILL);
                if (btnOn[BTN_PAUSE]) {
                    path.reset(); path.moveTo(cx - s * 0.6f, cy - s); path.lineTo(cx + s, cy); path.lineTo(cx - s * 0.6f, cy + s); path.close();
                    c.drawPath(path, p);
                } else {
                    r2.set(cx - s * 0.8f, cy - s, cx - s * 0.25f, cy + s); c.drawRoundRect(r2, s * 0.12f, s * 0.12f, p);
                    r2.set(cx + s * 0.25f, cy - s, cx + s * 0.8f, cy + s); c.drawRoundRect(r2, s * 0.12f, s * 0.12f, p);
                }
                break;
            case BTN_SLOW:   // stopwatch
                p.setStyle(Paint.Style.STROKE);
                c.drawCircle(cx, cy + s * 0.12f, s * 0.85f, p);
                c.drawLine(cx, cy + s * 0.12f, cx + s * 0.4f, cy - s * 0.3f, p);
                c.drawLine(cx - s * 0.3f, cy - s * 1.05f, cx + s * 0.3f, cy - s * 1.05f, p);
                break;
            case BTN_GRAV:
                p.setStyle(Paint.Style.STROKE);
                if (gravMode == 0) {
                    c.drawLine(cx, cy - s, cx, cy + s * 0.7f, p);
                    c.drawLine(cx, cy + s * 0.7f, cx - s * 0.5f, cy + s * 0.2f, p);
                    c.drawLine(cx, cy + s * 0.7f, cx + s * 0.5f, cy + s * 0.2f, p);
                    c.drawLine(cx - s, cy + s * 1.05f, cx + s, cy + s * 1.05f, p);
                } else if (gravMode == 1) {
                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(cx, cy, s * 0.95f, p);
                    p.setColor(btnOn[BTN_GRAV] ? 0xFF2fd0b5 : 0xFF1b2029);
                    c.drawCircle(cx + s * 0.45f, cy - s * 0.3f, s * 0.8f, p);
                } else {
                    c.drawCircle(cx, cy, s * 0.45f, p);
                    r2.set(cx - s * 1.1f, cy - s * 0.45f, cx + s * 1.1f, cy + s * 0.45f);
                    c.drawOval(r2, p);
                }
                break;
            case BTN_UNDO:
                p.setStyle(Paint.Style.STROKE);
                r2.set(cx - s * 0.8f, cy - s * 0.7f, cx + s * 0.9f, cy + s * 0.9f);
                c.drawArc(r2, 180f, 230f, false, p);
                c.drawLine(cx - s * 0.8f, cy + s * 0.1f, cx - s * 1.1f, cy - s * 0.4f, p);
                c.drawLine(cx - s * 0.8f, cy + s * 0.1f, cx - s * 0.25f, cy - s * 0.15f, p);
                break;
            case BTN_CLEAR:
                if (confirmClear) {
                    p.setStyle(Paint.Style.FILL);
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setTextSize(s * 1.7f);
                    p.setFakeBoldText(true);
                    c.drawText("?", cx, cy + s * 0.6f, p);
                    p.setFakeBoldText(false);
                    break;
                }
                p.setStyle(Paint.Style.STROKE);
                c.drawLine(cx - s, cy - s * 0.6f, cx + s, cy - s * 0.6f, p);
                c.drawLine(cx - s * 0.3f, cy - s * 0.95f, cx + s * 0.3f, cy - s * 0.95f, p);
                c.drawLine(cx - s * 0.7f, cy - s * 0.4f, cx - s * 0.55f, cy + s, p);
                c.drawLine(cx + s * 0.7f, cy - s * 0.4f, cx + s * 0.55f, cy + s, p);
                c.drawLine(cx - s * 0.55f, cy + s, cx + s * 0.55f, cy + s, p);
                break;
            case BTN_SOUND:
                p.setStyle(Paint.Style.FILL);
                path.reset(); path.moveTo(cx - s, cy - s * 0.35f); path.lineTo(cx - s * 0.5f, cy - s * 0.35f);
                path.lineTo(cx, cy - s * 0.9f); path.lineTo(cx, cy + s * 0.9f); path.lineTo(cx - s * 0.5f, cy + s * 0.35f);
                path.lineTo(cx - s, cy + s * 0.35f); path.close();
                c.drawPath(path, p);
                p.setStyle(Paint.Style.STROKE);
                if (btnOn[BTN_SOUND]) {
                    c.drawLine(cx + s * 0.35f, cy - s * 0.45f, cx + s * 1.1f, cy + s * 0.45f, p);
                    c.drawLine(cx + s * 0.35f, cy + s * 0.45f, cx + s * 1.1f, cy - s * 0.45f, p);
                } else {
                    r2.set(cx - s * 0.4f, cy - s * 0.7f, cx + s * 0.9f, cy + s * 0.7f);
                    c.drawArc(r2, -45f, 90f, false, p);
                }
                break;
            default: break;
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** Small icon per category tab. */
    private void catIcon(Canvas c, int ci, float cx, float cy, float s, boolean sel) {
        int[] rep = {Items.HAND, Items.HUMAN, Items.CRATE, Items.DYNAMITE, Items.PISTOL, Items.FIRE, Items.SYR_HEAL};
        if (ci == Items.CAT_BUILD) { drawIcon(c, Items.HOUSE, cx, cy, s); return; }
        if (ci == Items.CAT_ANIMALS) { drawIcon(c, Items.DOG, cx, cy, s); return; }
        if (ci == Items.CAT_MACHINES) { drawIcon(c, Items.SAW, cx, cy, s); return; }
        if (ci == Items.CAT_TRAPS) { drawIcon(c, Items.GUILLOTINE, cx, cy, s); return; }
        if (ci == Items.CAT_LEVO) { drawIcon(c, Items.LEVO_COLLAPSE, cx, cy, s); return; }
        if (ci < rep.length) { drawIcon(c, rep[ci], cx, cy, s); return; }
        p.setStyle(Paint.Style.FILL);
        if (ci == Items.CAT_MODS) {            // puzzle-piece-ish gear
            p.setColor(sel ? 0xFF161a22 : 0xFFb06ad8);
            c.drawCircle(cx, cy, s * 0.7f, p);
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3;
                c.drawCircle(cx + (float) Math.cos(a) * s * 0.85f, cy + (float) Math.sin(a) * s * 0.85f, s * 0.25f, p);
            }
            p.setColor(sel ? 0xFF2fd0b5 : 0xF0161a22);
            c.drawCircle(cx, cy, s * 0.3f, p);
        } else {                               // palette
            int[] cols = {0xFFe0463c, 0xFF3aa0e0, 0xFF4cbf6b, 0xFF2fd0b5};
            p.setColor(sel ? 0xFF161a22 : 0xFFe9edf4);
            c.drawCircle(cx, cy, s * 0.95f, p);
            for (int k = 0; k < 4; k++) {
                double a = -Math.PI * 0.9 + k * 0.55;
                p.setColor(cols[k]);
                c.drawCircle(cx + (float) Math.cos(a) * s * 0.55f, cy + (float) Math.sin(a) * s * 0.55f, s * 0.2f, p);
            }
        }
    }

    private static int alpha(int c, float a) {
        int al = (int) ((c >>> 24) * Math.max(0f, Math.min(1f, a)));
        return (al << 24) | (c & 0xFFFFFF);
    }

    private void drawFitted(Canvas c, String s, float x, float y, float maxW) {
        float size = p.getTextSize();
        while (p.measureText(s) > maxW && size > 6 * d) { size -= 0.5f * d; p.setTextSize(size); }
        c.drawText(s, x, y, p);
    }

    /** Cuts a text with "…" so that it fits in maxW at the current text size. */
    private String ellipsize(String s, float maxW) {
        if (p.measureText(s) <= maxW) return s;
        int n = s.length();
        while (n > 1 && p.measureText(s.substring(0, n).trim() + "…") > maxW) n--;
        return s.substring(0, n).trim() + "…";
    }

    private void drawFittedCentered(Canvas c, String s, float x, float y, float maxW) {
        float size = p.getTextSize();
        while (p.measureText(s) > maxW && size > 6 * d) { size -= 0.5f * d; p.setTextSize(size); }
        c.drawText(s, x, y, p);
    }

    // ------------------------------------------------------------------------------------ icons ---

    private void line(Canvas c, float x0, float y0, float x1, float y1, float w, int col) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(w);
        p.setColor(col);
        c.drawLine(x0, y0, x1, y1, p);
    }

    private void disc(Canvas c, float x, float y, float rad, int col) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawCircle(x, y, rad, p);
    }

    private void box(Canvas c, float x0, float y0, float x1, float y1, int col, float rad) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        r2.set(x0, y0, x1, y1);
        c.drawRoundRect(r2, rad, rad, p);
    }

    private void person(Canvas c, float cx, float cy, float s, int shirt) { person(c, cx, cy, s, shirt, 0xFFf1c7a0, 0xFF2c3e60, 1f); }

    private void person(Canvas c, float cx, float cy, float s, int shirt, int skin, int pants, float thick) {
        float w = Math.max(1.6f, s * 0.13f);
        disc(c, cx, cy - s * 0.78f, s * 0.2f, skin);
        line(c, cx, cy - s * 0.55f, cx, cy + s * 0.05f, s * 0.3f * thick, shirt);
        line(c, cx, cy - s * 0.45f, cx - s * 0.3f, cy - s * 0.05f, w * thick, skin);
        line(c, cx, cy - s * 0.45f, cx + s * 0.3f, cy - s * 0.05f, w * thick, skin);
        line(c, cx - s * 0.08f, cy + s * 0.05f, cx - s * 0.2f, cy + s * 0.7f, w * 1.4f * thick, pants);
        line(c, cx + s * 0.08f, cy + s * 0.05f, cx + s * 0.2f, cy + s * 0.7f, w * 1.4f * thick, pants);
    }

    void drawIcon(Canvas c, int id, float cx, float cy, float s) {
        float w = Math.max(2f, s * 0.14f);
        switch (id) {
            case Items.HAND:
                disc(c, cx, cy + s * 0.15f, s * 0.42f, 0xFFf1c7a0);
                for (int i = -1; i <= 2; i++) line(c, cx + i * s * 0.2f - s * 0.1f, cy - s * 0.1f, cx + i * s * 0.2f - s * 0.1f, cy - s * 0.6f, s * 0.15f, 0xFFf1c7a0);
                break;
            case Items.DELETE:
                line(c, cx - s * 0.55f, cy - s * 0.55f, cx + s * 0.55f, cy + s * 0.55f, w * 1.6f, 0xFFe0463c);
                line(c, cx + s * 0.55f, cy - s * 0.55f, cx - s * 0.55f, cy + s * 0.55f, w * 1.6f, 0xFFe0463c);
                break;
            case Items.FREEZE:
                disc(c, cx, cy - s * 0.2f, s * 0.32f, 0xFFe9ecf1);
                line(c, cx, cy, cx, cy + s * 0.65f, w, 0xFFb4bac4);
                break;
            case Items.CUT:
                line(c, cx - s * 0.6f, cy + s * 0.5f, cx + s * 0.6f, cy - s * 0.5f, w * 1.3f, 0xFFdfe4ea);
                line(c, cx - s * 0.1f, cy - s * 0.6f, cx + s * 0.1f, cy + s * 0.6f, w * 0.7f, 0xFFe0463c);
                break;
            case Items.HUMAN: person(c, cx, cy + s * 0.1f, s * 0.9f, 0xFF3b6ea8); break;
            case Items.GIANT: person(c, cx, cy + s * 0.2f, s * 1.15f, 0xFFb23a3a); break;
            case Items.KID: person(c, cx, cy + s * 0.35f, s * 0.6f, 0xFF3f8f55); break;
            case Items.CROWD:
                person(c, cx - s * 0.45f, cy + s * 0.3f, s * 0.55f, 0xFFd4a62a);
                person(c, cx + s * 0.45f, cy + s * 0.3f, s * 0.55f, 0xFF7a4aa8);
                person(c, cx, cy + s * 0.2f, s * 0.7f, 0xFF3b6ea8);
                break;
            case Items.INSPECT:
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w);
                p.setColor(0xFFe9edf4);
                c.drawCircle(cx - s * 0.12f, cy - s * 0.12f, s * 0.42f, p);
                line(c, cx + s * 0.18f, cy + s * 0.18f, cx + s * 0.62f, cy + s * 0.62f, w * 1.4f, 0xFFe9edf4);
                line(c, cx - s * 0.3f, cy - s * 0.12f, cx + s * 0.06f, cy - s * 0.12f, w * 0.6f, 0xFF4cbf6b);
                break;
            case Items.SYR_HEAL: case Items.SYR_ADRENALINE: case Items.SYR_LIFE: case Items.SYR_ZOMBIE: case Items.SYR_ACID: case Items.SYR_SEDATIVE: case Items.SYR_FREEZE: {
                int[] cols = {0xFF4cdc6b, 0xFFffd23f, 0xFF7fd1ff, 0xFF5aa02a, 0xFFb6ff3a, 0xFF9a8cff, 0xFFdff4ff};
                int liquid = cols[id - Items.SYR_HEAL];
                line(c, cx - s * 0.55f, cy + s * 0.55f, cx + s * 0.35f, cy - s * 0.35f, s * 0.34f, 0xFFdfe4ea);
                line(c, cx - s * 0.45f, cy + s * 0.45f, cx + s * 0.1f, cy - s * 0.1f, s * 0.22f, liquid);
                line(c, cx + s * 0.35f, cy - s * 0.35f, cx + s * 0.75f, cy - s * 0.75f, s * 0.06f, 0xFFb9c0ca);
                line(c, cx - s * 0.62f, cy + s * 0.3f, cx - s * 0.3f, cy + s * 0.62f, s * 0.12f, 0xFF8a9099);
                break;
            }
            case Items.GUN_PISTOL: case Items.GUN_RIFLE: case Items.GUN_MG: {
                float len = id == Items.GUN_PISTOL ? 0.55f : 0.9f;
                line(c, cx - s * len, cy - s * 0.1f, cx + s * len, cy - s * 0.1f, s * (id == Items.GUN_MG ? 0.32f : 0.24f), 0xFF5a5f68);
                line(c, cx - s * len + s * 0.15f, cy, cx - s * len + s * 0.05f, cy + s * 0.45f, s * 0.2f, 0xFF2b2b30);
                if (id == Items.GUN_MG) line(c, cx, cy, cx, cy + s * 0.45f, s * 0.22f, 0xFF6a5a2a);
                if (id == Items.GUN_RIFLE) line(c, cx - s * 0.2f, cy - s * 0.35f, cx + s * 0.2f, cy - s * 0.35f, s * 0.12f, 0xFF22252a);
                disc(c, cx - s * len * 0.1f, cy + s * 0.75f, s * 0.12f, 0xFF6dff8a);
                break;
            }
            case Items.SOLDIER:
                person(c, cx, cy + s * 0.1f, s * 0.9f, 0xFF55663a, 0xFFe0ac81, 0xFF4a5232, 1f);
                disc(c, cx, cy - s * 0.66f, s * 0.24f, 0xFF3f4a2c);
                line(c, cx - s * 0.25f, cy - s * 0.18f, cx + s * 0.75f, cy - s * 0.3f, s * 0.13f, 0xFF1d2024);
                break;
            case Items.MEDIC:
                person(c, cx, cy + s * 0.1f, s * 0.9f, 0xFFf4f6f8, 0xFFf1c7a0, 0xFF3f8f9a, 1f);
                line(c, cx - s * 0.13f, cy - s * 0.12f, cx + s * 0.13f, cy - s * 0.12f, s * 0.08f, 0xFFe0332c);
                line(c, cx, cy - s * 0.25f, cx, cy + s * 0.01f, s * 0.08f, 0xFFe0332c);
                break;
            case Items.FIREFIGHTER:
                person(c, cx, cy + s * 0.1f, s * 0.9f, 0xFFb8402c, 0xFFf1c7a0, 0xFF2d2f36, 1f);
                disc(c, cx, cy - s * 0.68f, s * 0.24f, 0xFF2fd0b5);
                line(c, cx - s * 0.3f, cy - s * 0.66f, cx + s * 0.3f, cy - s * 0.62f, s * 0.08f, 0xFF2fd0b5);
                disc(c, cx + s * 0.62f, cy - s * 0.42f, s * 0.07f, 0xFF8fd3ff);
                disc(c, cx + s * 0.78f, cy - s * 0.5f, s * 0.06f, 0xFF8fd3ff);
                break;
            case Items.THUG:
                person(c, cx, cy + s * 0.1f, s * 0.95f, 0xFF26282e, 0xFFd9a066, 0xFF3a4a6a, 1.15f);
                disc(c, cx, cy - s * 0.7f, s * 0.22f, 0xFF1c1e22);
                line(c, cx - s * 0.02f, cy - s * 0.6f, cx + s * 0.2f, cy - s * 0.6f, s * 0.08f, 0xFF0d0e10);
                break;
            case Items.TURRET:
                line(c, cx, cy - s * 0.05f, cx - s * 0.45f, cy + s * 0.65f, s * 0.12f, 0xFF2f353d);
                line(c, cx, cy - s * 0.05f, cx + s * 0.45f, cy + s * 0.65f, s * 0.12f, 0xFF2f353d);
                line(c, cx, cy - s * 0.15f, cx + s * 0.85f, cy - s * 0.35f, s * 0.16f, 0xFF2a2e35);
                box(c, cx - s * 0.32f, cy - s * 0.4f, cx + s * 0.32f, cy + s * 0.1f, 0xFF5d6875, s * 0.1f);
                disc(c, cx + s * 0.08f, cy - s * 0.16f, s * 0.1f, 0xFFff3b30);
                break;
            case Items.DRONE:
                line(c, cx - s * 0.6f, cy, cx + s * 0.6f, cy, s * 0.14f, 0xFF39414c);
                line(c, cx - s * 0.85f, cy - s * 0.25f, cx - s * 0.35f, cy - s * 0.25f, s * 0.08f, 0xFFc8d0da);
                line(c, cx + s * 0.35f, cy - s * 0.25f, cx + s * 0.85f, cy - s * 0.25f, s * 0.08f, 0xFFc8d0da);
                line(c, cx - s * 0.6f, cy, cx - s * 0.6f, cy - s * 0.25f, s * 0.06f, 0xFF2a2e35);
                line(c, cx + s * 0.6f, cy, cx + s * 0.6f, cy - s * 0.25f, s * 0.06f, 0xFF2a2e35);
                disc(c, cx, cy + s * 0.08f, s * 0.24f, 0xFF4d5764);
                disc(c, cx, cy + s * 0.14f, s * 0.1f, 0xFF6dff8a);
                break;
            case Items.C4:
                box(c, cx - s * 0.7f, cy - s * 0.25f, cx + s * 0.7f, cy + s * 0.3f, 0xFF7a7f3a, s * 0.08f);
                disc(c, cx, cy - s * 0.32f, s * 0.12f, 0xFFff3b30);
                line(c, cx - s * 0.4f, cy + s * 0.05f, cx + s * 0.4f, cy + s * 0.05f, s * 0.06f, 0xFF3a3d20);
                break;
            case Items.ROPE: {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w * 0.9f);
                p.setColor(0xFFc8a46a);
                r2.set(cx - s * 0.7f, cy - s * 0.9f, cx + s * 0.7f, cy + s * 0.5f);
                c.drawArc(r2, 10f, 160f, false, p);
                disc(c, cx - s * 0.68f, cy - s * 0.1f, s * 0.14f, 0xFF9aa3ad);
                disc(c, cx + s * 0.68f, cy - s * 0.1f, s * 0.14f, 0xFF9aa3ad);
                break;
            }
            case Items.WELD:
                box(c, cx - s * 0.85f, cy - s * 0.15f, cx - s * 0.1f, cy + s * 0.55f, 0xFF8a9099, s * 0.08f);
                box(c, cx + s * 0.1f, cy - s * 0.15f, cx + s * 0.85f, cy + s * 0.55f, 0xFF8a9099, s * 0.08f);
                line(c, cx - s * 0.3f, cy + s * 0.2f, cx + s * 0.3f, cy + s * 0.2f, w, 0xFFe9ecf1);
                disc(c, cx, cy - s * 0.35f, s * 0.18f, 0xFFffc83d);
                for (int i = 0; i < 4; i++) line(c, cx, cy - s * 0.35f, cx + (i - 1.5f) * s * 0.25f, cy - s * 0.8f, w * 0.4f, 0xFFffe08a);
                break;
            case Items.HINGE:
                box(c, cx - s * 0.85f, cy - s * 0.1f, cx + s * 0.85f, cy + s * 0.18f, 0xFFC9A066, s * 0.06f);
                disc(c, cx, cy, s * 0.32f, 0xFFb9c0ca);
                disc(c, cx, cy, s * 0.13f, 0xFF4a525c);
                break;
            case Items.ACTIVATE:
                disc(c, cx, cy, s * 0.6f, 0xFF3a4255);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w);
                p.setColor(0xFF6dff8a);
                r2.set(cx - s * 0.38f, cy - s * 0.38f, cx + s * 0.38f, cy + s * 0.38f);
                c.drawArc(r2, -60f, 300f, false, p);
                line(c, cx, cy - s * 0.5f, cx, cy - s * 0.1f, w, 0xFF6dff8a);
                break;
            case Items.MOTOR:
                disc(c, cx, cy, s * 0.62f, 0xFF25272c);
                disc(c, cx, cy, s * 0.32f, 0xFF2fd0b5);
                disc(c, cx, cy, s * 0.12f, 0xFF1b2029);
                break;
            case Items.THRUSTER:
                box(c, cx - s * 0.18f, cy - s * 0.55f, cx + s * 0.18f, cy + s * 0.35f, 0xFFd0d4da, s * 0.1f);
                disc(c, cx, cy - s * 0.55f, s * 0.2f, 0xFFd33a2c);
                disc(c, cx, cy + s * 0.6f, s * 0.2f, 0xFFff9a1f);
                disc(c, cx, cy + s * 0.78f, s * 0.12f, 0xFFffe27a);
                break;
            case Items.ROBOT:
                person(c, cx, cy + s * 0.1f, s * 0.9f, 0xFF68788a, 0xFFa9b4bf, 0xFF4b5666, 1f);
                line(c, cx, cy - s * 0.88f, cx, cy - s * 1.05f, w * 0.5f, 0xFF9aa5b1);
                disc(c, cx, cy - s * 1.08f, s * 0.07f, 0xFFff4d4d);
                disc(c, cx + s * 0.08f, cy - s * 0.62f, s * 0.05f, 0xFF35e0ff);
                break;
            case Items.ZOMBIE:
                person(c, cx, cy + s * 0.1f, s * 0.9f, 0xFF5d5a4a, 0xFF7fa65a, 0xFF3b3f4c, 1f);
                line(c, cx, cy - s * 0.3f, cx + s * 0.55f, cy - s * 0.32f, w, 0xFF7fa65a);
                disc(c, cx + s * 0.07f, cy - s * 0.62f, s * 0.05f, 0xFFd62020);
                break;
            case Items.RUSTMAN:
                person(c, cx, cy + s * 0.1f, s * 0.9f, 0xFF4a3220, 0xFFa8551f, 0xFF2f2218, 1.15f);
                for (int k = -1; k <= 1; k++) line(c, cx + s * 0.3f, cy - s * 0.05f, cx + s * 0.62f, cy - s * 0.2f + k * s * 0.14f, Math.max(1f, w * 0.35f), 0xFFd9d3c4);
                disc(c, cx + s * 0.07f, cy - s * 0.62f, s * 0.05f, 0xFFffb04a);
                break;
            case Items.RUSTBAR:
                box(c, cx - s * 0.18f, cy - s * 0.85f, cx + s * 0.18f, cy + s * 0.7f, 0xFF8a4a1f, s * 0.04f);
                box(c, cx - s * 0.5f, cy + s * 0.6f, cx + s * 0.5f, cy + s * 0.78f, 0xFF4a4f57, s * 0.04f);
                disc(c, cx - s * 0.05f, cy - s * 0.4f, s * 0.12f, 0xFFc9772a);
                disc(c, cx + s * 0.06f, cy + s * 0.1f, s * 0.1f, 0xFF5a2a0c);
                disc(c, cx - s * 0.04f, cy + s * 0.4f, s * 0.09f, 0xFFc9772a);
                break;
            case Items.SKELETON:
                person(c, cx, cy + s * 0.1f, s * 0.9f, 0xFFe9e5d3, 0xFFe9e5d3, 0xFFe3dfcc, 0.55f);
                disc(c, cx + s * 0.06f, cy - s * 0.62f, s * 0.05f, 0xFF2a2820);
                break;
            case Items.WHEEL:
                disc(c, cx, cy, s * 0.62f, 0xFF25272c);
                disc(c, cx, cy, s * 0.32f, 0xFF9aa3ad);
                disc(c, cx, cy, s * 0.12f, 0xFF4a525c);
                break;
            case Items.BOWLING:
                disc(c, cx, cy, s * 0.5f, 0xFF1d2a5a);
                disc(c, cx - s * 0.12f, cy - s * 0.2f, s * 0.07f, 0xFF05070f);
                disc(c, cx + s * 0.1f, cy - s * 0.22f, s * 0.07f, 0xFF05070f);
                disc(c, cx, cy - s * 0.04f, s * 0.07f, 0xFF05070f);
                break;
            case Items.MELON:
                disc(c, cx, cy, s * 0.55f, 0xFF3f9a3c);
                line(c, cx - s * 0.25f, cy - s * 0.4f, cx - s * 0.2f, cy + s * 0.4f, w * 0.6f, 0xFF2a6e29);
                line(c, cx + s * 0.15f, cy - s * 0.45f, cx + s * 0.2f, cy + s * 0.42f, w * 0.6f, 0xFF2a6e29);
                break;
            case Items.CRATE: case Items.BIGCRATE: {
                float k = id == Items.CRATE ? 0.55f : 0.72f;
                box(c, cx - s * k, cy - s * k, cx + s * k, cy + s * k, 0xFFB7864B, s * 0.1f);
                line(c, cx - s * k, cy - s * k, cx + s * k, cy + s * k, w * 0.7f, 0xFF6a4a22);
                line(c, cx + s * k, cy - s * k, cx - s * k, cy + s * k, w * 0.7f, 0xFF6a4a22);
                break;
            }
            case Items.PLANK:
                box(c, cx - s * 0.9f, cy - s * 0.18f, cx + s * 0.9f, cy + s * 0.18f, 0xFFC9A066, s * 0.1f);
                break;
            case Items.BARREL:
                box(c, cx - s * 0.4f, cy - s * 0.65f, cx + s * 0.4f, cy + s * 0.65f, 0xFF4f6b8a, s * 0.14f);
                line(c, cx - s * 0.4f, cy - s * 0.25f, cx + s * 0.4f, cy - s * 0.25f, w * 0.7f, 0xFF2c3f55);
                line(c, cx - s * 0.4f, cy + s * 0.25f, cx + s * 0.4f, cy + s * 0.25f, w * 0.7f, 0xFF2c3f55);
                break;
            case Items.BALL:
                disc(c, cx, cy, s * 0.55f, 0xFFe0463c);
                disc(c, cx - s * 0.2f, cy - s * 0.2f, s * 0.14f, 0x66ffffff);
                break;
            case Items.BALLOON:
                disc(c, cx, cy - s * 0.15f, s * 0.5f, 0xFF3aa0e0);
                line(c, cx, cy + s * 0.35f, cx + s * 0.1f, cy + s * 0.8f, w * 0.5f, 0xFFdddddd);
                break;
            case Items.STEEL:
                box(c, cx - s * 0.55f, cy - s * 0.55f, cx + s * 0.55f, cy + s * 0.55f, 0xFF8a9099, s * 0.08f);
                line(c, cx - s * 0.3f, cy - s * 0.3f, cx + s * 0.3f, cy - s * 0.3f, w * 0.6f, 0xFFc9ced6);
                break;
            case Items.PLATFORM:
                box(c, cx - s * 0.9f, cy - s * 0.12f, cx + s * 0.9f, cy + s * 0.12f, 0xFF6b7280, s * 0.05f);
                disc(c, cx - s * 0.7f, cy, s * 0.08f, 0xFFe9ecf1);
                disc(c, cx + s * 0.7f, cy, s * 0.08f, 0xFFe9ecf1);
                break;
            case Items.GRENADE:
                box(c, cx - s * 0.32f, cy - s * 0.35f, cx + s * 0.32f, cy + s * 0.5f, 0xFF4d6030, s * 0.25f);
                line(c, cx, cy - s * 0.35f, cx + s * 0.28f, cy - s * 0.65f, w, 0xFFb9bcc2);
                break;
            case Items.DYNAMITE:
                for (int i = -1; i <= 1; i++) line(c, cx - s * 0.5f, cy + i * s * 0.28f, cx + s * 0.5f, cy + i * s * 0.28f, s * 0.26f, 0xFFcc2e2e);
                line(c, cx + s * 0.5f, cy, cx + s * 0.7f, cy - s * 0.4f, w * 0.5f, 0xFFeadfc4);
                disc(c, cx + s * 0.7f, cy - s * 0.42f, s * 0.1f, 0xFFffc83d);
                break;
            case Items.TNT:
                box(c, cx - s * 0.55f, cy - s * 0.55f, cx + s * 0.55f, cy + s * 0.55f, 0xFFc0392b, s * 0.1f);
                p.setColor(0xFFfff2cf); p.setTextSize(s * 0.55f); p.setTextAlign(Paint.Align.CENTER); p.setFakeBoldText(true);
                p.setStyle(Paint.Style.FILL);
                c.drawText("TNT", cx, cy + s * 0.2f, p);
                p.setFakeBoldText(false);
                break;
            case Items.XBARREL:
                box(c, cx - s * 0.4f, cy - s * 0.65f, cx + s * 0.4f, cy + s * 0.65f, 0xFFb03a2e, s * 0.14f);
                line(c, cx - s * 0.4f, cy - s * 0.2f, cx + s * 0.4f, cy - s * 0.2f, w * 0.7f, 0xFFffd23f);
                line(c, cx - s * 0.4f, cy + s * 0.2f, cx + s * 0.4f, cy + s * 0.2f, w * 0.7f, 0xFFffd23f);
                break;
            case Items.DETONATE: case Items.NUKE: {
                int col = id == Items.NUKE ? 0xFFfff2b0 : 0xFFff9a1f;
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    line(c, cx, cy, cx + (float) Math.cos(a) * s * 0.8f, cy + (float) Math.sin(a) * s * 0.8f, w * 1.2f, col);
                }
                disc(c, cx, cy, s * 0.4f, id == Items.NUKE ? 0xFFffffff : 0xFFffd25a);
                break;
            }
            case Items.PISTOL:
                box(c, cx - s * 0.6f, cy - s * 0.3f, cx + s * 0.5f, cy, 0xFF8a8f99, s * 0.06f);
                box(c, cx - s * 0.55f, cy - s * 0.05f, cx - s * 0.25f, cy + s * 0.6f, 0xFF4a4d55, s * 0.06f);
                break;
            case Items.RIFLE:
                box(c, cx - s * 0.9f, cy - s * 0.18f, cx + s * 0.9f, cy + s * 0.05f, 0xFF8a8f99, s * 0.05f);
                box(c, cx - s * 0.9f, cy - s * 0.25f, cx - s * 0.35f, cy + s * 0.2f, 0xFF6a4a2a, s * 0.05f);
                box(c, cx - s * 0.1f, cy, cx + s * 0.1f, cy + s * 0.45f, 0xFF4a4d55, s * 0.04f);
                break;
            case Items.SHOTGUN:
                box(c, cx - s * 0.9f, cy - s * 0.2f, cx + s * 0.9f, cy - s * 0.02f, 0xFF8a8f99, s * 0.05f);
                box(c, cx - s * 0.9f, cy + s * 0.02f, cx + s * 0.9f, cy + s * 0.2f, 0xFF8a8f99, s * 0.05f);
                box(c, cx - s * 0.9f, cy - s * 0.25f, cx - s * 0.4f, cy + s * 0.3f, 0xFF6a4a2a, s * 0.05f);
                break;
            case Items.ROCKET:
                box(c, cx - s * 0.8f, cy - s * 0.2f, cx + s * 0.5f, cy + s * 0.2f, 0xFFcfd3da, s * 0.1f);
                disc(c, cx + s * 0.6f, cy, s * 0.22f, 0xFFd33a2c);
                line(c, cx - s * 0.8f, cy, cx - s * 1.0f, cy, w * 1.5f, 0xFFff9a1f);
                break;
            case Items.KNIFE:
                line(c, cx - s * 0.7f, cy + s * 0.5f, cx - s * 0.3f, cy + s * 0.1f, s * 0.2f, 0xFF5b3a1e);
                line(c, cx - s * 0.3f, cy + s * 0.1f, cx + s * 0.6f, cy - s * 0.6f, s * 0.2f, 0xFFdfe4ea);
                break;
            case Items.SWORD:
                line(c, cx - s * 0.8f, cy + s * 0.7f, cx - s * 0.6f, cy + s * 0.5f, s * 0.2f, 0xFF5b3a1e);
                line(c, cx - s * 0.75f, cy + s * 0.25f, cx - s * 0.25f, cy + s * 0.75f, s * 0.16f, 0xFFc9a14a);
                line(c, cx - s * 0.5f, cy + s * 0.5f, cx + s * 0.8f, cy - s * 0.8f, s * 0.18f, 0xFFdfe4ea);
                break;
            case Items.FIRE:
                disc(c, cx, cy + s * 0.15f, s * 0.5f, 0xFFe8521a);
                disc(c, cx, cy + s * 0.25f, s * 0.32f, 0xFFffb02e);
                disc(c, cx, cy + s * 0.32f, s * 0.15f, 0xFFfff2a0);
                line(c, cx, cy - s * 0.2f, cx, cy - s * 0.7f, s * 0.2f, 0xFFe8521a);
                break;
            case Items.LIGHTNING:
                line(c, cx + s * 0.3f, cy - s * 0.8f, cx - s * 0.2f, cy - s * 0.05f, w * 1.3f, 0xFFffe14a);
                line(c, cx - s * 0.2f, cy - s * 0.05f, cx + s * 0.25f, cy + s * 0.05f, w * 1.3f, 0xFFffe14a);
                line(c, cx + s * 0.25f, cy + s * 0.05f, cx - s * 0.2f, cy + s * 0.8f, w * 1.3f, 0xFFffe14a);
                break;
            case Items.PUSH:
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xFFbfe3ff);
                for (int i = 1; i <= 3; i++) {
                    p.setStrokeWidth(w * 0.8f);
                    c.drawCircle(cx, cy, s * 0.25f * i, p);
                }
                break;
            case Items.HOUSE:
                box(c, cx - s * 0.6f, cy - s * 0.05f, cx + s * 0.6f, cy + s * 0.6f, 0xFFc9a066, s * 0.05f);
                p.setColor(0xFF6d4a2f);
                c.drawLine(cx - s * 0.75f, cy - s * 0.05f, cx, cy - s * 0.75f, p);
                c.drawLine(cx, cy - s * 0.75f, cx + s * 0.75f, cy - s * 0.05f, p);
                break;
            case Items.PYRAMID:
                for (int r = 0; r < 4; r++) for (int k = 0; k < 4 - r; k++) box(c, cx + (k - (3 - r) / 2f) * s * 0.42f - s * 0.19f, cy + s * 0.55f - r * s * 0.32f - s * 0.14f, cx + (k - (3 - r) / 2f) * s * 0.42f + s * 0.19f, cy + s * 0.55f - r * s * 0.32f + s * 0.14f, 0xFFa8553a, s * 0.02f);
                break;
            case Items.CASTLE:
                box(c, cx - s * 0.9f, cy - s * 0.1f, cx + s * 0.9f, cy + s * 0.6f, 0xFFa8553a, s * 0.03f);
                box(c, cx - s * 0.95f, cy - s * 0.7f, cx - s * 0.5f, cy + s * 0.6f, 0xFFb8654a, s * 0.03f);
                box(c, cx + s * 0.5f, cy - s * 0.7f, cx + s * 0.95f, cy + s * 0.6f, 0xFFb8654a, s * 0.03f);
                for (int k = 0; k < 3; k++) box(c, cx - s * 0.35f + k * s * 0.35f, cy - s * 0.25f, cx - s * 0.15f + k * s * 0.35f, cy - s * 0.1f, 0xFFa8553a, 0f);
                break;
            case Items.GREENHOUSE:
                box(c, cx - s * 0.85f, cy + s * 0.5f, cx + s * 0.85f, cy + s * 0.62f, 0xFF8d96a3, s * 0.02f);
                box(c, cx - s * 0.8f, cy - s * 0.5f, cx + s * 0.8f, cy + s * 0.5f, 0x889fd2ef, s * 0.03f);
                line(c, cx - s * 0.85f, cy - s * 0.55f, cx + s * 0.85f, cy - s * 0.55f, Math.max(1.5f, s * 0.12f), 0xFF8d96a3);
                line(c, cx, cy - s * 0.5f, cx, cy + s * 0.5f, Math.max(1f, s * 0.07f), 0xFFeaf8ff);
                break;
            case Items.DOMINOES:
                for (int k = 0; k < 4; k++) box(c, cx - s * 0.8f + k * s * 0.45f + (k == 0 ? s * 0.1f : 0f), cy - s * 0.55f + (k == 0 ? s * 0.12f : 0f), cx - s * 0.62f + k * s * 0.45f + (k == 0 ? s * 0.25f : 0f), cy + s * 0.6f, k % 2 == 0 ? 0xFFe9e2cf : 0xFFd8453a, s * 0.03f);
                break;
            case Items.LEVO_COLLAPSE:
                box(c, cx - s * 0.75f, cy - s * 0.1f, cx - s * 0.2f, cy + s * 0.75f, 0xFF59687a, s * 0.03f);
                box(c, cx - s * 0.2f, cy - s * 0.7f, cx + s * 0.25f, cy + s * 0.75f, 0xFF7a8b9f, s * 0.03f);
                disc(c, cx + s * 0.4f, cy + s * 0.55f, s * 0.3f, 0xAAb8ab9c);
                disc(c, cx + s * 0.7f, cy + s * 0.65f, s * 0.22f, 0xAAa39a8e);
                disc(c, cx - s * 0.5f, cy + s * 0.7f, s * 0.2f, 0xAAb8ab9c);
                break;
            case Items.LEVO_QUAKE:
                line(c, cx - s * 0.9f, cy + s * 0.5f, cx - s * 0.4f, cy + s * 0.35f, Math.max(1.5f, s * 0.1f), 0xFFb3a595);
                line(c, cx - s * 0.4f, cy + s * 0.35f, cx - s * 0.1f, cy + s * 0.65f, Math.max(1.5f, s * 0.1f), 0xFFb3a595);
                line(c, cx - s * 0.1f, cy + s * 0.65f, cx + s * 0.3f, cy + s * 0.3f, Math.max(1.5f, s * 0.1f), 0xFFb3a595);
                line(c, cx + s * 0.3f, cy + s * 0.3f, cx + s * 0.9f, cy + s * 0.55f, Math.max(1.5f, s * 0.1f), 0xFFb3a595);
                box(c, cx - s * 0.35f, cy - s * 0.55f, cx + s * 0.35f, cy + s * 0.25f, 0xFF7a8b9f, s * 0.03f);
                line(c, cx - s * 0.5f, cy - s * 0.2f, cx - s * 0.65f, cy - s * 0.2f, Math.max(1f, s * 0.07f), 0xFFffd25a);
                line(c, cx + s * 0.5f, cy - s * 0.2f, cx + s * 0.65f, cy - s * 0.2f, Math.max(1f, s * 0.07f), 0xFFffd25a);
                break;
            case Items.LEVO_STRIKE:
                for (int k = -1; k <= 1; k++) {
                    line(c, cx + k * s * 0.5f - s * 0.1f, cy - s * 0.85f + Math.abs(k) * s * 0.2f, cx + k * s * 0.5f, cy - s * 0.1f + Math.abs(k) * s * 0.2f, Math.max(2f, s * 0.14f), 0xFF8a929c);
                    disc(c, cx + k * s * 0.5f, cy - s * 0.05f + Math.abs(k) * s * 0.2f, s * 0.13f, 0xFFff7a1f);
                }
                disc(c, cx, cy + s * 0.7f, s * 0.3f, 0xFFffb02e);
                break;
            case Items.LEVO_TORNADO:
                line(c, cx - s * 0.8f, cy - s * 0.7f, cx + s * 0.8f, cy - s * 0.7f, Math.max(2f, s * 0.14f), 0xFF77706a);
                line(c, cx - s * 0.6f, cy - s * 0.35f, cx + s * 0.6f, cy - s * 0.35f, Math.max(2f, s * 0.14f), 0xFF5a5f66);
                line(c, cx - s * 0.4f, cy, cx + s * 0.4f, cy, Math.max(2f, s * 0.14f), 0xFF77706a);
                line(c, cx - s * 0.25f, cy + s * 0.35f, cx + s * 0.25f, cy + s * 0.35f, Math.max(2f, s * 0.14f), 0xFF5a5f66);
                line(c, cx - s * 0.1f, cy + s * 0.7f, cx + s * 0.1f, cy + s * 0.7f, Math.max(2f, s * 0.14f), 0xFF77706a);
                break;
            case Items.LEVO_FLOOD:
                box(c, cx - s * 0.9f, cy + s * 0.05f, cx + s * 0.9f, cy + s * 0.85f, 0xAA2f7fbf, s * 0.04f);
                line(c, cx - s * 0.9f, cy + s * 0.05f, cx - s * 0.45f, cy - s * 0.08f, Math.max(1.5f, s * 0.1f), 0xFFd8f0ff);
                line(c, cx - s * 0.45f, cy - s * 0.08f, cx, cy + s * 0.08f, Math.max(1.5f, s * 0.1f), 0xFFd8f0ff);
                line(c, cx, cy + s * 0.08f, cx + s * 0.45f, cy - s * 0.08f, Math.max(1.5f, s * 0.1f), 0xFFd8f0ff);
                line(c, cx + s * 0.45f, cy - s * 0.08f, cx + s * 0.9f, cy + s * 0.05f, Math.max(1.5f, s * 0.1f), 0xFFd8f0ff);
                box(c, cx - s * 0.3f, cy - s * 0.6f, cx + s * 0.3f, cy - s * 0.05f, 0xFFc9a066, s * 0.03f);
                break;
            case Items.LEVO_METEOR:
                line(c, cx + s * 0.8f, cy - s * 0.9f, cx - s * 0.1f, cy + s * 0.1f, Math.max(3f, s * 0.3f), 0x88ff6a1f);
                disc(c, cx - s * 0.2f, cy + s * 0.2f, s * 0.38f, 0xFFff6a1f);
                disc(c, cx - s * 0.2f, cy + s * 0.2f, s * 0.22f, 0xFFffd25a);
                box(c, cx - s * 0.9f, cy + s * 0.75f, cx + s * 0.9f, cy + s * 0.9f, 0xFF3a2f26, s * 0.03f);
                break;
            case Items.LEVO_STORM:
                disc(c, cx - s * 0.35f, cy - s * 0.35f, s * 0.38f, 0xFF59616c);
                disc(c, cx + s * 0.2f, cy - s * 0.45f, s * 0.45f, 0xFF6b7380);
                disc(c, cx + s * 0.6f, cy - s * 0.25f, s * 0.3f, 0xFF59616c);
                line(c, cx + s * 0.05f, cy + s * 0.0f, cx - s * 0.15f, cy + s * 0.4f, Math.max(2f, s * 0.14f), 0xFFffe27a);
                line(c, cx - s * 0.15f, cy + s * 0.4f, cx + s * 0.1f, cy + s * 0.4f, Math.max(2f, s * 0.14f), 0xFFffe27a);
                line(c, cx + s * 0.1f, cy + s * 0.4f, cx - s * 0.1f, cy + s * 0.85f, Math.max(2f, s * 0.14f), 0xFFffe27a);
                break;
            case Items.CRANE:
                box(c, cx - s * 0.1f, cy - s * 0.9f, cx + s * 0.1f, cy + s * 0.85f, 0xFFd9a420, s * 0.02f);
                box(c, cx - s * 0.1f, cy - s * 0.9f, cx + s * 0.95f, cy - s * 0.75f, 0xFFd9a420, s * 0.02f);
                line(c, cx + s * 0.8f, cy - s * 0.75f, cx + s * 0.45f, cy + s * 0.25f, Math.max(1f, s * 0.06f), 0xFF8d96a3);
                disc(c, cx + s * 0.4f, cy + s * 0.42f, s * 0.27f, 0xFF2a2d33);
                box(c, cx - s * 0.5f, cy + s * 0.75f, cx + s * 0.5f, cy + s * 0.9f, 0xFF8d96a3, s * 0.02f);
                break;
            case Items.BUILDING:
                box(c, cx - s * 0.7f, cy - s * 0.85f, cx + s * 0.7f, cy + s * 0.8f, 0xFFb9b4ac, s * 0.03f);
                for (int r = 0; r < 4; r++) for (int k = 0; k < 3; k++)
                    box(c, cx - s * 0.5f + k * s * 0.38f, cy - s * 0.7f + r * s * 0.4f, cx - s * 0.3f + k * s * 0.38f, cy - s * 0.45f + r * s * 0.4f, (r + k) % 3 == 0 ? 0xFFffe27a : 0xFF9fd2ef, s * 0.02f);
                break;
            case Items.SKYSCRAPER:
                line(c, cx, cy - s * 1.05f, cx, cy - s * 0.8f, Math.max(1f, s * 0.06f), 0xFF8d96a3);
                box(c, cx - s * 0.45f, cy - s * 0.8f, cx + s * 0.45f, cy + s * 0.85f, 0xFF59687a, s * 0.03f);
                for (int r = 0; r < 7; r++) for (int k = 0; k < 2; k++)
                    box(c, cx - s * 0.32f + k * s * 0.36f, cy - s * 0.7f + r * s * 0.22f, cx - s * 0.08f + k * s * 0.36f, cy - s * 0.55f + r * s * 0.22f, (r * 2 + k) % 4 == 0 ? 0xFFffe27a : 0xFF9fd2ef, s * 0.01f);
                break;
            case Items.SCAFFOLD:
                line(c, cx - s * 0.65f, cy - s * 0.8f, cx - s * 0.65f, cy + s * 0.7f, Math.max(1.5f, s * 0.1f), 0xFF8d96a3);
                line(c, cx + s * 0.65f, cy - s * 0.8f, cx + s * 0.65f, cy + s * 0.7f, Math.max(1.5f, s * 0.1f), 0xFF8d96a3);
                line(c, cx - s * 0.85f, cy - s * 0.05f, cx + s * 0.85f, cy - s * 0.05f, Math.max(2f, s * 0.14f), 0xFFc9a066);
                line(c, cx - s * 0.85f, cy - s * 0.75f, cx + s * 0.85f, cy - s * 0.75f, Math.max(2f, s * 0.14f), 0xFFc9a066);
                break;
            case Items.BRIDGE:
                line(c, cx - s * 0.9f, cy - s * 0.25f, cx + s * 0.9f, cy - s * 0.25f, w * 1.6f, 0xFFc9a066);
                line(c, cx - s * 0.7f, cy - s * 0.25f, cx - s * 0.7f, cy + s * 0.6f, w * 1.2f, 0xFF8d96a3);
                line(c, cx + s * 0.7f, cy - s * 0.25f, cx + s * 0.7f, cy + s * 0.6f, w * 1.2f, 0xFF8d96a3);
                break;
            case Items.TOWER:
                for (int r = 0; r < 4; r++) for (int k = -1; k <= 1; k++)
                    box(c, cx + k * s * 0.38f - s * 0.19f, cy - s * 0.8f + r * s * 0.4f, cx + k * s * 0.38f + s * 0.19f, cy - s * 0.4f + r * s * 0.4f, 0xFFa8553a, s * 0.02f);
                break;
            case Items.WALL:
                for (int r = 0; r < 3; r++) for (int k = -2; k <= 2; k++)
                    box(c, cx + k * s * 0.34f - s * 0.17f, cy - s * 0.5f + r * s * 0.36f, cx + k * s * 0.34f + s * 0.17f, cy - s * 0.18f + r * s * 0.36f, 0xFFa8553a, s * 0.02f);
                break;
            case Items.CAR:
                box(c, cx - s * 0.8f, cy - s * 0.3f, cx + s * 0.8f, cy + s * 0.05f, 0xFFd33a2c, s * 0.08f);
                disc(c, cx - s * 0.45f, cy + s * 0.35f, s * 0.3f, 0xFF25272c);
                disc(c, cx + s * 0.45f, cy + s * 0.35f, s * 0.3f, 0xFF25272c);
                break;
            case Items.DOG: case Items.PIG: case Items.RAT: {
                int col = Prop.ANIMAL_COL[id - Items.DOG];
                float k = id == Items.RAT ? 0.7f : 1f, w2 = Math.max(2f, s * 0.12f);
                for (int i = -1; i <= 1; i += 2) line(c, cx + i * s * 0.4f * k, cy, cx + i * s * 0.42f * k, cy + s * 0.5f * k, w2, Renderer.dark(col, 0.2f));
                if (id == Items.RAT) line(c, cx - s * 0.5f * k, cy, cx - s * 0.95f, cy + s * 0.3f, Math.max(1f, s * 0.05f), 0xFFd9a3a8);
                if (id == Items.DOG) line(c, cx - s * 0.55f, cy - s * 0.1f, cx - s * 0.75f, cy - s * 0.45f, w2, col);
                box(c, cx - s * 0.6f * k, cy - s * 0.25f * k, cx + s * 0.45f * k, cy + s * 0.15f * k, col, s * 0.2f * k);
                disc(c, cx + s * 0.55f * k, cy - s * 0.3f * k, s * 0.28f * k, col);
                if (id == Items.DOG) { box(c, cx + s * 0.6f, cy - s * 0.33f, cx + s * 0.95f, cy - s * 0.12f, Renderer.light(col, 0.15f), s * 0.06f); disc(c, cx + s * 0.94f, cy - s * 0.27f, s * 0.07f, 0xFF1b1b1b); }
                if (id == Items.PIG) { box(c, cx + s * 0.72f, cy - s * 0.42f, cx + s * 0.9f, cy - s * 0.16f, Renderer.dark(col, 0.12f), s * 0.05f); }
                if (id == Items.RAT) disc(c, cx + s * 0.4f * k, cy - s * 0.55f * k, s * 0.17f, 0xFFd9a3a8);
                disc(c, cx + s * 0.62f * k, cy - s * 0.38f * k, Math.max(1f, s * 0.05f), 0xFF1b1b1b);
                break;
            }
            case Items.FRIDGE:
                box(c, cx - s * 0.45f, cy - s * 0.85f, cx + s * 0.45f, cy + s * 0.8f, 0xFFcfd6de, s * 0.1f);
                box(c, cx - s * 0.38f, cy - s * 0.78f, cx + s * 0.38f, cy + s * 0.15f, 0xFFe8edf2, s * 0.06f);
                box(c, cx - s * 0.38f, cy + s * 0.2f, cx + s * 0.38f, cy + s * 0.74f, 0xFFe8edf2, s * 0.06f);
                line(c, cx + s * 0.26f, cy - s * 0.55f, cx + s * 0.26f, cy - s * 0.2f, Math.max(1.5f, s * 0.08f), 0xFF8a929c);
                line(c, cx + s * 0.26f, cy + s * 0.35f, cx + s * 0.26f, cy + s * 0.6f, Math.max(1.5f, s * 0.08f), 0xFF8a929c);
                break;
            case Items.SAW: {
                box(c, cx - s * 0.2f, cy + s * 0.1f, cx + s * 0.2f, cy + s * 0.75f, 0xFF3a4048, s * 0.05f);
                for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6; disc(c, cx + (float) Math.cos(a) * s * 0.52f, cy - s * 0.15f + (float) Math.sin(a) * s * 0.52f, s * 0.09f, 0xFF6f7782); }
                disc(c, cx, cy - s * 0.15f, s * 0.5f, 0xFFc9ced6);
                disc(c, cx, cy - s * 0.15f, s * 0.12f, 0xFF3a4048);
                break;
            }
            case Items.SPIKES: {
                for (int i = 0; i < 5; i++) {
                    float x0 = cx - s * 0.75f + i * s * 0.3f;
                    line(c, x0 + s * 0.15f, cy + s * 0.2f, x0 + s * 0.15f, cy - s * 0.45f, s * 0.1f, 0xFFb9c0ca);
                }
                box(c, cx - s * 0.8f, cy + s * 0.15f, cx + s * 0.8f, cy + s * 0.45f, 0xFF4a5059, s * 0.06f);
                break;
            }
            case Items.FAN:
                box(c, cx - s * 0.5f, cy + s * 0.45f, cx + s * 0.5f, cy + s * 0.65f, 0xFF2f353d, s * 0.05f);
                box(c, cx - s * 0.35f, cy - s * 0.6f, cx + s * 0.15f, cy + s * 0.45f, 0xFF4f6d8a, s * 0.15f);
                box(c, cx + s * 0.15f, cy - s * 0.7f, cx + s * 0.35f, cy + s * 0.35f, 0xFFd5dbe6, s * 0.08f);
                for (int i = 0; i < 3; i++) line(c, cx + s * 0.5f, cy - s * 0.4f + i * s * 0.3f, cx + s * 0.85f, cy - s * 0.4f + i * s * 0.3f, Math.max(1f, s * 0.06f), 0x99ffffff);
                break;
            case Items.CRUSHER:
                box(c, cx - s * 0.8f, cy - s * 0.8f, cx - s * 0.62f, cy + s * 0.75f, 0xFF3a4048, s * 0.04f);
                box(c, cx + s * 0.62f, cy - s * 0.8f, cx + s * 0.8f, cy + s * 0.75f, 0xFF3a4048, s * 0.04f);
                box(c, cx - s * 0.8f, cy - s * 0.85f, cx + s * 0.8f, cy - s * 0.65f, 0xFF3a4048, s * 0.04f);
                box(c, cx - s * 0.08f, cy - s * 0.65f, cx + s * 0.08f, cy - s * 0.1f, 0xFF9aa3ad, 0f);
                box(c, cx - s * 0.58f, cy - s * 0.12f, cx + s * 0.58f, cy + s * 0.12f, 0xFFd9a420, s * 0.04f);
                break;
            case Items.TESLA:
                box(c, cx - s * 0.45f, cy + s * 0.55f, cx + s * 0.45f, cy + s * 0.75f, 0xFF2f353d, s * 0.05f);
                box(c, cx - s * 0.15f, cy - s * 0.3f, cx + s * 0.15f, cy + s * 0.55f, 0xFFb87333, s * 0.04f);
                disc(c, cx, cy - s * 0.5f, s * 0.28f, 0xFFc9ced6);
                line(c, cx + s * 0.25f, cy - s * 0.6f, cx + s * 0.55f, cy - s * 0.85f, Math.max(1f, s * 0.06f), 0xFF9fd8ff);
                line(c, cx + s * 0.55f, cy - s * 0.85f, cx + s * 0.75f, cy - s * 0.6f, Math.max(1f, s * 0.06f), 0xFF9fd8ff);
                break;
            case Items.BAT:
                line(c, cx - s * 0.75f, cy + s * 0.6f, cx + s * 0.55f, cy - s * 0.55f, s * 0.18f, 0xFFb07a45);
                line(c, cx - s * 0.1f, cy, cx + s * 0.6f, cy - s * 0.62f, s * 0.3f, 0xFFb07a45);
                line(c, cx - s * 0.78f, cy + s * 0.63f, cx - s * 0.5f, cy + s * 0.38f, s * 0.2f, 0xFF1d1f24);
                break;
            case Items.HAMMER:
                line(c, cx - s * 0.6f, cy + s * 0.65f, cx + s * 0.25f, cy - s * 0.25f, s * 0.14f, 0xFF6b4a2f);
                line(c, cx - s * 0.05f, cy - s * 0.6f, cx + s * 0.6f, cy + s * 0.05f, s * 0.36f, 0xFF8d96a3);
                break;
            case Items.POOP:
                box(c, cx - s * 0.6f, cy + s * 0.05f, cx + s * 0.6f, cy + s * 0.45f, 0xFF6b4423, s * 0.2f);
                box(c, cx - s * 0.42f, cy - s * 0.25f, cx + s * 0.42f, cy + s * 0.12f, 0xFF7a4f2a, s * 0.18f);
                box(c, cx - s * 0.22f, cy - s * 0.5f, cx + s * 0.22f, cy - s * 0.18f, 0xFF6b4423, s * 0.14f);
                line(c, cx - s * 0.3f, cy - s * 0.7f, cx - s * 0.2f, cy - s * 0.95f, Math.max(1f, s * 0.06f), 0xFF8fa23e);
                line(c, cx + s * 0.3f, cy - s * 0.7f, cx + s * 0.2f, cy - s * 0.95f, Math.max(1f, s * 0.06f), 0xFF8fa23e);
                break;
            case Items.GLASS:
                box(c, cx - s * 0.35f, cy - s * 0.85f, cx + s * 0.35f, cy + s * 0.85f, 0xFF9fd2ef, s * 0.05f);
                line(c, cx - s * 0.18f, cy - s * 0.6f, cx - s * 0.18f, cy - s * 0.1f, Math.max(1.5f, s * 0.1f), 0xCCffffff);
                line(c, cx - s * 0.18f, cy + s * 0.15f, cx - s * 0.18f, cy + s * 0.35f, Math.max(1.5f, s * 0.1f), 0xCCffffff);
                break;
            case Items.CONSCIOUS:
                disc(c, cx, cy - s * 0.5f, s * 0.36f, 0xFFc9ccd4);
                box(c, cx - s * 0.32f, cy - s * 0.12f, cx + s * 0.32f, cy + s * 0.85f, 0xFF121318, s * 0.12f);
                disc(c, cx + s * 0.1f, cy - s * 0.55f, s * 0.08f, 0xFFb48cff);
                disc(c, cx - s * 0.12f, cy - s * 0.55f, s * 0.07f, 0xFFb48cff);
                line(c, cx + s * 0.35f, cy + s * 0.1f, cx + s * 0.9f, cy - s * 0.2f, Math.max(1.5f, s * 0.08f), 0xFFb48cff);
                break;
            case Items.BATTLE:
                disc(c, cx - s * 0.5f, cy - s * 0.45f, s * 0.24f, 0xFFe0b48a);
                box(c, cx - s * 0.7f, cy - s * 0.2f, cx - s * 0.3f, cy + s * 0.7f, 0xFF55663a, s * 0.08f);
                disc(c, cx + s * 0.5f, cy - s * 0.45f, s * 0.24f, 0xFF7fa65a);
                box(c, cx + s * 0.3f, cy - s * 0.2f, cx + s * 0.7f, cy + s * 0.7f, 0xFF5d5a4a, s * 0.08f);
                line(c, cx - s * 0.3f, cy, cx + s * 0.25f, cy - s * 0.05f, Math.max(1f, s * 0.06f), 0xFFffe08a);
                break;
            case Items.SNIPER:
                line(c, cx - s * 0.95f, cy + s * 0.15f, cx + s * 0.95f, cy + s * 0.05f, Math.max(2f, s * 0.14f), 0xFF2b2d33);
                box(c, cx - s * 0.35f, cy - s * 0.3f, cx + s * 0.2f, cy - s * 0.12f, 0xFF15171b, s * 0.05f);
                box(c, cx - s * 0.95f, cy + s * 0.1f, cx - s * 0.45f, cy + s * 0.4f, 0xFF5b3a1e, s * 0.05f);
                break;
            case Items.RAILGUN:
                box(c, cx - s * 0.9f, cy - s * 0.18f, cx + s * 0.6f, cy + s * 0.18f, 0xFF3a3f47, s * 0.08f);
                line(c, cx + s * 0.6f, cy, cx + s * 1.0f, cy, Math.max(2f, s * 0.16f), 0xFF9cc8ff);
                line(c, cx - s * 0.7f, cy, cx + s * 0.4f, cy, Math.max(1f, s * 0.06f), 0xFF9cc8ff);
                break;
            case Items.FLAMER:
                box(c, cx - s * 0.9f, cy - s * 0.12f, cx + s * 0.1f, cy + s * 0.12f, 0xFF4a4f57, s * 0.06f);
                box(c, cx - s * 0.75f, cy + s * 0.1f, cx - s * 0.45f, cy + s * 0.65f, 0xFFb3262e, s * 0.1f);
                disc(c, cx + s * 0.45f, cy, s * 0.3f, 0xFFff8a1f); disc(c, cx + s * 0.4f, cy, s * 0.16f, 0xFFfff0a0);
                break;
            case Items.GLAUNCHER:
                box(c, cx - s * 0.9f, cy - s * 0.2f, cx + s * 0.55f, cy + s * 0.2f, 0xFF4d5a2f, s * 0.1f);
                disc(c, cx - s * 0.2f, cy, s * 0.28f, 0xFF2b2d33);
                disc(c, cx + s * 0.75f, cy - s * 0.45f, s * 0.18f, 0xFF55663a);
                break;
            case Items.BLACKHOLE:
                disc(c, cx, cy, s * 0.75f, 0x55b48cff); disc(c, cx, cy, s * 0.55f, 0xCCffb070); disc(c, cx, cy, s * 0.42f, 0xFFb48cff); disc(c, cx, cy, s * 0.3f, 0xFF020104);
                break;
            case Items.LEVITATE:
                box(c, cx - s * 0.3f, cy - s * 0.55f, cx + s * 0.3f, cy + s * 0.05f, 0xFFc9a066, s * 0.05f);
                for (int k = -1; k <= 1; k++) line(c, cx + k * s * 0.35f, cy + s * 0.25f, cx + k * s * 0.35f, cy + s * 0.85f, Math.max(1f, s * 0.08f), 0xFFb48cff);
                break;
            case Items.FIREBALL:
                line(c, cx - s * 0.8f, cy - s * 0.8f, cx, cy, Math.max(3f, s * 0.3f), 0x88ff6a1f);
                disc(c, cx + s * 0.15f, cy + s * 0.15f, s * 0.42f, 0xFFff6a1f); disc(c, cx + s * 0.15f, cy + s * 0.15f, s * 0.24f, 0xFFffe08a);
                break;
            case Items.ICEWAVE:
                disc(c, cx, cy, s * 0.8f, 0x559fd2ef); disc(c, cx, cy, s * 0.5f, 0xAAd8f0ff);
                for (int k = 0; k < 3; k++) { double a = k * Math.PI / 3; line(c, cx - (float) Math.cos(a) * s * 0.45f, cy - (float) Math.sin(a) * s * 0.45f, cx + (float) Math.cos(a) * s * 0.45f, cy + (float) Math.sin(a) * s * 0.45f, Math.max(1f, s * 0.07f), 0xFFffffff); }
                break;
            case Items.LANDMINE: {
                box(c, cx - s * 0.75f, cy + s * 0.1f, cx + s * 0.75f, cy + s * 0.5f, 0xFF3d4a2b, s * 0.15f);
                box(c, cx - s * 0.4f, cy - s * 0.2f, cx + s * 0.4f, cy + s * 0.15f, 0xFF59683b, s * 0.15f);
                disc(c, cx, cy - s * 0.1f, s * 0.1f, 0xFFff2a1f);
                break;
            }
            case Items.GUILLOTINE: {
                box(c, cx - s * 0.7f, cy - s * 0.9f, cx - s * 0.5f, cy + s * 0.8f, 0xFF7a5836, s * 0.04f);
                box(c, cx + s * 0.5f, cy - s * 0.9f, cx + s * 0.7f, cy + s * 0.8f, 0xFF7a5836, s * 0.04f);
                box(c, cx - s * 0.8f, cy - s * 1.0f, cx + s * 0.8f, cy - s * 0.78f, 0xFF5d4228, s * 0.05f);
                box(c, cx - s * 0.5f, cy - s * 0.1f, cx + s * 0.5f, cy + s * 0.3f, 0xFFd5dae1, s * 0.08f);
                line(c, cx - s * 0.5f, cy + s * 0.3f, cx + s * 0.5f, cy + s * 0.18f, Math.max(1f, s * 0.07f), 0xFFf6f9fc);
                break;
            }
            case Items.FLAMEJET: {
                box(c, cx - s * 0.6f, cy + s * 0.35f, cx + s * 0.6f, cy + s * 0.7f, 0xFF3b4047, s * 0.1f);
                box(c, cx - s * 0.2f, cy + s * 0.15f, cx + s * 0.2f, cy + s * 0.4f, 0xFF8a929c, s * 0.05f);
                disc(c, cx, cy - s * 0.15f, s * 0.38f, 0xFFff8a1f);
                disc(c, cx, cy - s * 0.4f, s * 0.24f, 0xFFffb83a);
                disc(c, cx, cy - s * 0.05f, s * 0.2f, 0xFFfff0a0);
                break;
            }
            case Items.LASER: {
                box(c, cx - s * 0.85f, cy - s * 0.4f, cx - s * 0.6f, cy + s * 0.7f, 0xFF3a4048, s * 0.04f);
                box(c, cx + s * 0.6f, cy - s * 0.4f, cx + s * 0.85f, cy + s * 0.7f, 0xFF3a4048, s * 0.04f);
                line(c, cx - s * 0.6f, cy + s * 0.2f, cx + s * 0.6f, cy + s * 0.2f, Math.max(2f, s * 0.2f), 0x66ff2a1f);
                line(c, cx - s * 0.6f, cy + s * 0.2f, cx + s * 0.6f, cy + s * 0.2f, Math.max(1f, s * 0.07f), 0xFFff6a55);
                break;
            }
            default:
                disc(c, cx, cy, s * 0.4f, 0xFFaaaaaa);
        }
    }
}
