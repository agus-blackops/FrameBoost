package wallop;

import java.util.ArrayDeque;

/** Fingers, mouse and keys. The platform throws events in from any thread; the game takes them once per frame. */
public final class Entrada {
    public static final int ABAJO = 0, MUEVE = 1, ARRIBA = 2, TECLA = 3, SUELTA = 4, RATON = 5, RUEDA = 6, LETRA = 7;
    /** What has been typed since the last frame (8 deletes, 13 finishes), for the few screens where something is written. */
    public final StringBuilder escrito = new StringBuilder();
    /** Keys, the same on every machine. */
    public static final int K_IZQ = 1, K_DER = 2, K_ARR = 3, K_ABA = 4, K_SALTO = 5, K_TRAS = 6, K_GOLPE = 7, K_COGE = 8, K_USA = 9, K_LENTO = 10, K_REP = 11, K_PAUSA = 12, K_CAT = 13, K_OK = 14, K_FOTO = 15, K_FPS = 16;
    private static final class Ev { int t, id; float x, y; }
    private final ArrayDeque<Ev> cola = new ArrayDeque<>();
    public static final int MAX = 10;
    public static final class Dedo { public boolean abajo, nuevo, fin; public float x, y, x0, y0, dx, dy; public int uso; public float t; }
    public final Dedo[] d = new Dedo[MAX];
    public final boolean[] tecla = new boolean[32], pulsa = new boolean[32];
    /** Mouse movement while it is captured, wheel, and where it points. */
    public float rx, ry, rueda, mx = -99, my = -99; public boolean raton;

    public Entrada() { for (int i = 0; i < MAX; i++) d[i] = new Dedo(); }
    public void echa(int t, int id, float x, float y) { Ev e = new Ev(); e.t = t; e.id = id; e.x = x; e.y = y; synchronized (cola) { if (t == MUEVE && cola.size() > 200) return; cola.add(e); } }
    /** Takes what happened since the last frame; a finger goes down or up at most once per frame so that no tap is lost. */
    public void toma(float s, float dt) {
        for (Dedo q : d) { q.nuevo = q.fin = false; q.dx = q.dy = 0; if (q.abajo) q.t += dt; } java.util.Arrays.fill(pulsa, false); rx = ry = rueda = 0; escrito.setLength(0); int visto = 0, kv = 0;
        synchronized (cola) {
            while (!cola.isEmpty()) {
                Ev e = cola.peek(); boolean cambia = e.t == ABAJO || e.t == ARRIBA; if (cambia && (e.id < 0 || e.id >= MAX)) { cola.poll(); continue; } if (cambia && (visto >> e.id & 1) != 0) break; if ((e.t == TECLA || e.t == SUELTA) && (kv >> e.id & 1) != 0) break; cola.poll();
                switch (e.t) {
                    case ABAJO: { Dedo q = d[e.id]; q.abajo = q.nuevo = true; q.fin = false; q.x = q.x0 = e.x / s; q.y = q.y0 = e.y / s; q.uso = 0; q.t = 0; visto |= 1 << e.id; break; }
                    case MUEVE: if (e.id >= 0 && e.id < MAX) { Dedo q = d[e.id]; float x = e.x / s, y = e.y / s; if (q.abajo) { q.dx += x - q.x; q.dy += y - q.y; } q.x = x; q.y = y; if (e.id == 0) { mx = x; my = y; } } break;
                    case ARRIBA: { Dedo q = d[e.id]; if (q.abajo) { q.abajo = false; q.fin = true; } visto |= 1 << e.id; break; }
                    case TECLA: tecla[e.id] = pulsa[e.id] = true; kv |= 1 << e.id; break;
                    case SUELTA: tecla[e.id] = false; kv |= 1 << e.id; break;
                    case RATON: rx += e.x; ry += e.y; break;
                    case RUEDA: rueda += e.y; break; case LETRA: if (e.id > 0 && e.id < 65536) escrito.append((char) e.id); break; default: }
            }
        }
    }
    public void olvida() { synchronized (cola) { cola.clear(); } for (Dedo q : d) q.abajo = q.nuevo = q.fin = false; java.util.Arrays.fill(tecla, false); }
}
