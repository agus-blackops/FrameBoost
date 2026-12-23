package juego;

import wallop.math.V;

/** Lets the tests reach inside the game. */
public final class Puente {
    public static void rueda(Juego j, Peliculas.Escena e) { j.rueda(e); }
    public static void empieza(Juego j, Peliculas.Escena e) { j.rueda(e); for (int i = 0; i < 40 && j.estado != Juego.CLAQUETA; i++) j.cuadro(1 / 30f); j.accion(); j.cuadro(1 / 60f); }
    public static void libre(Juego j, Peliculas.Pelicula p) { j.libre(p); }
    public static void ciego(Juego j, boolean c) { j.ciego = c; }
    public static String di(Juego j) { Actor y = j.pl.yo; StringBuilder s = new StringBuilder(); s.append(String.format(java.util.Locale.ROOT, "pos %.1f %.1f %.1f yaw %.2f act %d puntos %d serie %dx%d", y.pos.x, y.pos.y, y.pos.z, y.yaw, y.estado, j.pl.esp.total, j.pl.esp.serie, j.pl.esp.mult)); if (j.esc != null) for (Peliculas.Meta m : j.esc.metas) s.append(" | ").append(m.txt).append(" ").append(j.pl.esp.vale(m.clave)).append("/").append(m.n); return s.toString(); }
    public static void escena(Juego j, int p, int e) { j.rueda(Peliculas.TODAS[p].escenas[e]); }
    public static void libre(Juego j, int p) { j.libre(Peliculas.TODAS[p]); }
    /** Everything unlocked. */
    public static void todo(Juego j) { for (Peliculas.Pelicula p : Peliculas.TODAS) for (Peliculas.Escena e : p.escenas) for (int i = 0; i < 3; i++) j.g.metaHecha(e.id, i); }
    /** What is wrong with the world, or null. */
    public static String sano(Juego j) {
        if (j.pl == null) return null; for (wallop.phys.Body b : j.pl.w.bodies) { float s = b.px + b.py + b.pz + b.vx + b.vy + b.vz + b.wx + b.wy + b.wz + b.qx + b.qy + b.qz + b.qw; if (s != s || Float.isInfinite(s)) return "NaN en " + b.user; if (b.type != wallop.phys.Body.STATIC && Math.abs(b.px) + Math.abs(b.pz) > 2000) return "se fue lejos: " + b.user + " " + b.px + " " + b.py + " " + b.pz; float v = b.vx * b.vx + b.vy * b.vy + b.vz * b.vz; if (v > 150 * 150) return "va a " + Math.sqrt(v) + " m/s: " + b.user; }
        for (Actor a : j.pl.actores) for (float f : a.dib.bones) if (f != f) return "hueso NaN en " + a.ficha.nombre; float c = j.r.cam.pos.x + j.r.cam.pos.y + j.r.cam.pos.z + j.r.cam.rot.x + j.r.cam.rot.w; return c != c ? "camara NaN" : null;
    }
}
