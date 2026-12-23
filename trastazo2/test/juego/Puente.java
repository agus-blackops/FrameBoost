package juego;

import wallop.math.V;

/** Lets the tests reach inside the game. */
public final class Puente {
    public static void rueda(Juego j, Peliculas.Escena e) { j.rueda(e); }
    public static void empieza(Juego j, Peliculas.Escena e) { j.rueda(e); for (int i = 0; i < 40 && j.estado != Juego.CLAQUETA; i++) j.cuadro(1 / 30f); j.accion(); j.cuadro(1 / 60f); }
    public static void libre(Juego j, Peliculas.Pelicula p) { j.libre(p); }
    public static void ciego(Juego j, boolean c) { j.ciego = c; }
    public static String di(Juego j) { Actor y = j.pl.yo; StringBuilder s = new StringBuilder(); s.append(String.format(java.util.Locale.ROOT, "pos %.1f %.1f %.1f yaw %.2f act %d puntos %d serie %dx%d", y.pos.x, y.pos.y, y.pos.z, y.yaw, y.estado, j.pl.esp.total, j.pl.esp.serie, j.pl.esp.mult)); if (j.esc != null) for (Peliculas.Meta m : j.esc.metas) s.append(" | ").append(m.txt).append(" ").append(j.pl.esp.vale(m.clave)).append("/").append(m.n); return s.toString(); }
}
