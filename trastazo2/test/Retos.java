import juego.*;
import wallop.Plataforma;

/** A robot plays every scene and reports which objectives it managed, to know that they can be done. */
public class Retos {
    public static void main(String[] a) throws Exception {
        Sin.open(320, 180); Juego j = new Juego(); j.g.auto = false; j.tamano(320, 180, Sin.fbo); j.inicia(); Puente.ciego(j, true); for (int i = 0; i < 12; i++) j.cuadro(1 / 30f); boolean voz = Boolean.getBoolean("voz"); long azar = Long.getLong("azar", 0);          // another throw of the dice
        int mal = 0;
        for (Peliculas.Pelicula p : Peliculas.TODAS) for (Peliculas.Escena e : p.escenas) { boolean toca = false; for (String s : a) toca |= e.id.startsWith(s); if (!toca) continue; boolean[] ok = new boolean[3]; StringBuilder s = new StringBuilder(); float seg = 0; int intento = 0;
            for (; intento < 24 && !(ok[0] && ok[1] && ok[2]); intento++) { Puente.empieza(j, e); if (azar > 0 || intento > 2) Puente.azar(j, azar * 100 + intento); Robot r = new Robot(j); r.charla = voz; Jugadas.juega(e.id, r, intento % 3); r.espera(2.5f); seg = r.usado; if (voz) System.out.println("  " + e.id + " toma " + intento + ": " + Puente.di(j)); for (int m = 0; m < 3; m++) ok[m] |= e.metas[m].hecha(j.pl); }
            for (int m = 0; m < 3; m++) { s.append(ok[m] ? " OK " : " -- ").append(e.metas[m].txt).append(ok[m] ? "" : " (" + j.pl.esp.vale(e.metas[m].clave) + ")").append(";"); if (!ok[m]) mal++; } System.out.println(e.id + " [" + intento + " tomas, " + (int) seg + " s]" + s); }
        System.out.println(mal == 0 ? "TODAS LAS CLAQUETAS SE PUEDEN CONSEGUIR" : "FALTAN " + mal);
    }
}
