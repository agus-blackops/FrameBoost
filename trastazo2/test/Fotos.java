import juego.*;

/** The robot plays scenes at full quality and a picture is taken just after each hit or explosion (or every -Dcada seconds): Fotos folder scene... */
public class Fotos {
    static int n; static float cita = -1; static double antes; static float reloj;
    public static void main(final String[] a) throws Exception {
        wallop.gfx.Rebote.espera = true;
        Sin.open(1920, 1080); final Juego j = new Juego(); j.g.auto = false; j.tamano(1920, 1080, Sin.fbo); j.inicia(); Puente.ciego(j, true); for (int i = 0; i < 12; i++) j.cuadro(1 / 30f);
        for (int q = 1; q < a.length; q++) { final String id = a[q]; for (Peliculas.Pelicula p : Peliculas.TODAS) for (Peliculas.Escena e : p.escenas) if (e.id.equals(id)) {
            Puente.empieza(j, e); final Robot r = new Robot(j); n = 0; antes = 0; cita = -1; reloj = 0;
            r.luego = new Runnable() { public void run() { reloj += 1 / 60f; double v = j.pl.esp.vale("explosiones") * 100 + j.pl.esp.vale("golpes"); if (v > antes && cita < 0) cita = reloj + (v - antes >= 100 ? .02f + .06f * (n % 4) : .07f); antes = v; float c = Float.parseFloat(System.getProperty("cada", "0")); if (c > 0) { cita = -1; if (reloj >= (n + 1) * c && n < 60) { Puente.ciego(j, false); j.cuadro(1 / 60f); Puente.ciego(j, true); Sin.save(String.format("%s/%s_c%02d.png", a[0], id, n++)); } return; } if (cita > 0 && reloj >= cita) { cita = -1; if (n < 9) { Puente.ciego(j, false); j.cuadro(1 / 60f); Puente.ciego(j, true); Sin.save(a[0] + "/" + id + "_" + n++ + ".png"); } } } };
            Jugadas.juega(id, r, 0); } }
    }
}
