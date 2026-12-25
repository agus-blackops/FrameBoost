package juego;

import java.util.HashMap;
import wallop.audio.Mezcla;
import wallop.audio.Musica;
import wallop.audio.Ondas;
import wallop.gfx.Camara;
import wallop.math.V;
import wallop.phys.World;

/** What is heard and from where. The effects and the music are made in the background. */
public final class Sonido {
    public final Mezcla m = new Mezcla(); private volatile HashMap<String, float[]> s = new HashMap<>(); private final HashMap<String, short[]> temas = new HashMap<>();
    public Camara cam; private String quiere = ""; private final java.util.Random r = new java.util.Random(); private final HashMap<String, Long> ultimo = new HashMap<>();
    public volatile boolean listo;

    public void prepara() { Thread t = new Thread(new Runnable() { @Override public void run() { Ondas o = new Ondas(); o.hace(); s = o.s; listo = true; } }, "efectos"); t.setDaemon(true); t.start(); }
    public void toca(String n, V p, float vol, float tono) {
        if (n.equals("ay")) { int k = r.nextInt(3); if (k > 0) n = "ay" + (k + 1); } else if (n.equals("grito") && r.nextBoolean()) n = "grito2"; else if (n.equals("grunido")) { int k = r.nextInt(4); if (k > 0) n = "grunido" + (k + 1); }
        float[] d = s.get(n); if (d == null) return; Long u = ultimo.get(n); long now = System.nanoTime(); if (u != null && now - u < 28000000L) vol *= .35f; ultimo.put(n, now); float pan = 0;
        if (p == null || cam == null) { m.toca(d, vol, 0, tono); return; }
        float dx = p.x - cam.pos.x, dy = p.y - cam.pos.y, dz = p.z - cam.pos.z, l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz), lejos = n.equals("explosion") ? 1 / (1 + l * .035f) : 1 / (1 + l * l * .012f), brillo = 1 / (1 + l * .022f); if (l > .5f) pan = V.clamp((dx * cam.right.x + dy * cam.right.y + dz * cam.right.z) / l * .8f, -.8f, .8f);
        // behind a wall: only the low part gets through
        if (pl != null && l > 2.5f && vol * lejos > .03f) { World.Hit h = pl.w.ray(cam.pos.x, cam.pos.y, cam.pos.z, dx / l, dy / l, dz / l, l - .9f, Atrezo.C_FIJO, null); if (h != null && h.shape.surface != 0 && h.body.user != null) { lejos *= .62f; brillo *= .22f; } }
        m.toca(d, vol * lejos, pan, tono, aire ? Math.max(0, l - 8) / 343f : 0, brillo, vol * Math.min(1, lejos * (1 + l * .05f)), true);
    }

    // ------------------------------------------------------------------------------- the place ----

    private Plato pl; private float tMira; private boolean aire = true; private static final float[][] RAYOS = new float[14][]; static { for (int i = 0; i < 14; i++) { double a = i * 2.39996, y = i < 9 ? .04 + .03 * i : i < 13 ? .75 : 1, h = Math.sqrt(1 - y * y); RAYOS[i] = new float[]{(float) (Math.cos(a) * h), (float) y, (float) (Math.sin(a) * h)}; } }
    /** How much of the sound each surface swallows. */
    private static float traga(int s) { switch (s) { case Cosa.MADERA: return .30f; case Cosa.PAJA: case Cosa.TELA: return .75f; case Cosa.NIEVE: return .85f; case Cosa.HIERBA: case Cosa.ARENA: case Cosa.TIERRA: return .60f; case Cosa.CRISTAL: return .12f; case Cosa.METAL: return .10f; default: return .10f; } }
    /** Looks around the camera to know how the place sounds: how far the walls are, what they are made of and how much sky there is. juega: somebody is filming or watching a film. */
    public void entorno(Plato p, float dt, boolean juega) {
        pl = p; if (p == null || cam == null) return; if ((tMira -= dt) > 0) return; tMira = .18f; V c = cam.pos; float lib = 0, dist = 0, tr = 0; int n = 0;
        for (float[] r : RAYOS) { World.Hit h = p.w.ray(c.x, c.y, c.z, r[0], r[1], r[2], 55, Atrezo.C_FIJO, null); if (h == null || h.shape.surface == 0 || h.body.user == null) { lib += r[1] > .7f ? 1.6f : 1; continue; } n++; dist += h.t; tr += traga(h.shape.surface); }
        float cerca = 1 - Math.min(1, lib / 17f), med = n == 0 ? 30 : dist / n, ab = n == 0 ? .6f : tr / n; boolean agua = c.y < p.w.water, medio = !agua && p.yo != null && p.yo.estado == Actor.MUNECO && p.yo.pos.y + .9f < p.w.water - .1f; boolean vacio = p.vacio != null && juega && !p.vacio.dentro(c); aire = !vacio && !agua;
        m.eco = vacio || agua ? 0 : V.clamp(.05f + .85f * cerca * cerca * (1 - ab * .7f), 0, .7f); m.ecoDura = V.clamp(.18f + med * .32f * (1.1f - ab) * cerca * cerca, .25f, 2.6f);        // under the open sky it dies at once: the sound does not come back
        m.ecoBrillo = V.clamp(1 - ab * 1.3f, .15f, .9f); m.muroT = p.muroT; m.muro = vacio || agua ? 0 : p.muroN * (1 - cerca * .7f);
        m.denso = agua ? .97f : vacio ? .985f : medio ? .80f : 0; m.fuerza = vacio ? .55f : agua ? 1.25f : 1; bucle(3, "respira", vacio ? .20f : 0, 1);
    }
    /** For the tests. */
    public void prueba(HashMap<String, float[]> o) { s = o; listo = true; }
    public String sitio() { return String.format(java.util.Locale.ROOT, "eco %.2f durante %.2f s, brillo %.2f, pared a %.2f s con %.2f, denso %.2f", m.eco, m.ecoDura, m.ecoBrillo, m.muroT, m.muro, m.denso); }
    public void bucle(int i, String n, float vol, float tono) { float[] d = s.get(n); if (d != null) m.bucle(i, d, vol, tono); }
    public void musica(final String e) {
        if (e.equals(quiere)) return; quiere = e; if (e.equals("nada")) { m.musica(null); return; } synchronized (temas) { short[] t = temas.get(e); if (t != null) { m.musica(t); return; } }
        Thread h = new Thread(new Runnable() { @Override public void run() { short[] t = Musica.tema(e); synchronized (temas) { if (temas.size() > 2) temas.clear(); temas.put(e, t); } if (e.equals(quiere)) m.musica(t); } }, "musica"); h.setDaemon(true); h.setPriority(Thread.MIN_PRIORITY); h.start();
    }
}
