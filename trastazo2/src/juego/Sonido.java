package juego;

import java.util.HashMap;
import wallop.audio.Mezcla;
import wallop.audio.Musica;
import wallop.audio.Ondas;
import wallop.gfx.Camara;
import wallop.math.V;

/** What is heard and from where. The effects and the music are made in the background. */
public final class Sonido {
    public final Mezcla m = new Mezcla(); private volatile HashMap<String, float[]> s = new HashMap<>(); private final HashMap<String, short[]> temas = new HashMap<>();
    public Camara cam; private String quiere = ""; private final java.util.Random r = new java.util.Random(); private final HashMap<String, Long> ultimo = new HashMap<>();
    public volatile boolean listo;

    public void prepara() { Thread t = new Thread(new Runnable() { @Override public void run() { Ondas o = new Ondas(); o.hace(); s = o.s; listo = true; } }, "efectos"); t.setDaemon(true); t.start(); }
    public void toca(String n, V p, float vol, float tono) {
        if (n.equals("ay")) { int k = r.nextInt(3); if (k > 0) n = "ay" + (k + 1); } else if (n.equals("grito") && r.nextBoolean()) n = "grito2";
        float[] d = s.get(n); if (d == null) return; Long u = ultimo.get(n); long now = System.nanoTime(); if (u != null && now - u < 28000000L) vol *= .35f; ultimo.put(n, now); float pan = 0;
        if (p != null && cam != null) { float dx = p.x - cam.pos.x, dy = p.y - cam.pos.y, dz = p.z - cam.pos.z, l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz); vol *= n.equals("explosion") ? 1 / (1 + l * .035f) : 1 / (1 + l * l * .012f); if (l > .5f) pan = V.clamp((dx * cam.right.x + dy * cam.right.y + dz * cam.right.z) / l * .8f, -.8f, .8f); }
        m.toca(d, vol, pan, tono);
    }
    public void bucle(int i, String n, float vol, float tono) { float[] d = s.get(n); if (d != null) m.bucle(i, d, vol, tono); }
    public void musica(final String e) {
        if (e.equals(quiere)) return; quiere = e; if (e.equals("nada")) { m.musica(null); return; } synchronized (temas) { short[] t = temas.get(e); if (t != null) { m.musica(t); return; } }
        Thread h = new Thread(new Runnable() { @Override public void run() { short[] t = Musica.tema(e); synchronized (temas) { if (temas.size() > 2) temas.clear(); temas.put(e, t); } if (e.equals(quiere)) m.musica(t); } }, "musica"); h.setDaemon(true); h.setPriority(Thread.MIN_PRIORITY); h.start();
    }
}
