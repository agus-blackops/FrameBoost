import juego.*;

/** Nobody jumps when a scene begins: how far each one rises above the place where they were put, in the first seconds. */
public class Quietos {
    public static void main(String[] a) throws Exception {
        Sin.open(320, 180); Juego j = new Juego(); j.g.auto = false; j.tamano(320, 180, Sin.fbo); j.inicia(); Puente.ciego(j, true); for (int i = 0; i < 12; i++) j.cuadro(1 / 30f); int mal = 0;
        for (int p = 0; p < 5; p++) {
            Puente.empieza(j, Peliculas.TODAS[p].escenas[0]); float[] sube = Puente.alturas(j), max = sube.clone(); for (int i = 0; i < 240; i++) { j.cuadro(1 / 60f); float[] h = Puente.alturas(j); for (int k = 0; k < Math.min(h.length, max.length); k++) max[k] = Math.max(max[k], h[k]); }
            float yo = max[0], otros = 0; for (int k = 1; k < max.length; k++) otros = Math.max(otros, max[k]); boolean bien = yo < .06f && otros < .30f; if (!bien) mal++;
            System.out.printf(java.util.Locale.ROOT, "%s %s: Trasto sube %.2f m, los demas %.2f m%n", bien ? "PASS" : "FAIL", Peliculas.TODAS[p].id, yo, otros);
        }
        System.out.println(mal == 0 ? "NADIE SALTA" : "SALTAN EN " + mal);
    }
}
