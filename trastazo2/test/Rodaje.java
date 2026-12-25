import java.io.File;
import java.util.*;
import juego.*;
import wallop.Plataforma;

/**
 * A whole film from the first take to the reviews: Rodaje folder film director [every] [w h]. The robot shoots the four
 * scenes (kept in build/rodaje_film for the next time), names and releases the film, and saves pictures of the
 * premiere, of the film every so many seconds and of the reviews. Fails if anything is lost on the way.
 */
public class Rodaje {
    static Juego j; static int W = 1280, H = 720;
    static void mal(String s) { System.out.println("MAL " + s); System.exit(1); }
    static boolean ciego = true;
    /** Lets time go by without drawing; only the last frame is drawn, for the picture. */
    static void pasa(float s) { Puente.ciego(j, true); for (float a = 0; a < s; a += 1 / 60f) j.cuadro(1 / 60f); Puente.ciego(j, ciego); j.cuadro(1 / 60f); }
    static void hasta(int e, float max) { for (float a = 0; a < max && j.estado != e; a += 1 / 30f) j.cuadro(1 / 30f); if (j.estado != e) mal("no llega al estado " + e + ", esta en " + j.estado); }
    public static void main(String[] a) throws Exception { wallop.gfx.Rebote.espera = true;
        String o = a[0], peli = a[1], dir = a[2]; float cada = a.length > 3 ? Float.parseFloat(a[3]) : 2.5f; if (a.length > 5) { W = Integer.parseInt(a[4]); H = Integer.parseInt(a[5]); } Sin.open(W, H); final int vago = Integer.getInteger("vago", 0); final File casa = new File(System.getProperty("casa", "build/rodaje") + "_" + peli + (vago > 0 ? "_vago" + vago : "")); casa.mkdirs(); Plataforma.p = new PlataformaPc() { public File home() { return casa; } };
        Peliculas.Pelicula p = null; for (Peliculas.Pelicula q : Peliculas.TODAS) if (q.id.equals(peli)) p = q; j = new Juego(); j.g.auto = false; j.g.calidad = 2; Puente.todo(j); j.g.director(peli, dir); j.g.ultima(peli); j.peli = p; j.tamano(W, H, Sin.fbo); j.inicia(); Puente.ciego(j, true); hasta(Juego.TITULO, 5); HashSet<String> ns = new HashSet<>(); for (wallop.gfx.Mesh m : wallop.gfx.Mesh.all) if (!ns.add(m.name)) mal("malla repetida " + m.name);
        for (Peliculas.Escena e : p.escenas) {
            if (Toma.hay(e.id)) continue; Puente.empieza(j, e); Robot r = new Robot(j); if (vago == 0) Jugadas.juega(e.id, r, 0); else for (int i = 0; i < vago * 2; i++) { r.espera(1); Puente.suelta(j); r.espera(1.5f); } r.espera(1); long t0 = System.nanoTime(); Puente.corten(j); double peor = 0; for (int i = 0; i < 400 && j.estado == Juego.CORTEN; i++) { long q = System.nanoTime(); j.cuadro(1 / 60f); peor = Math.max(peor, (System.nanoTime() - q) / 1e6); } hasta(Juego.PARTE, 20); Toma.espera(); if (Toma.error != null) mal(Toma.error); File f = Toma.lata(e.id); if (!f.isFile()) mal("sin lata " + e.id);
            long q = System.nanoTime(); Toma t = Toma.abre(f); if (t == null) mal("lata ilegible " + e.id); StringBuilder s = new StringBuilder(); for (Toma.Corte c : t.cortes) s.append(String.format(Locale.ROOT, " [%.1f s, pico %.1f, valor %d]", c.dur, c.pico, c.valor)); System.out.printf(Locale.ROOT, "%s: %d KB, leer %.0f ms, cuadro peor al cortar %.0f ms, claquetas %d, puntos %d,%s frase: %s%n", e.id, f.length() >> 10, (System.nanoTime() - q) / 1e6, peor, t.claquetas, t.puntos, s, Puente.frase(j));
        }
        ciego = false; Puente.ciego(j, false); Puente.escenas(j, p); pasa(.6f); Sin.save(o + "/1escenas.png"); Puente.alEstreno(j); hasta(Juego.CARTEL, 5); pasa(.4f); Sin.save(o + "/2estreno.png"); Puente.cartel(j, o + "/cartel_" + peli + "_" + dir + ".png");
        long t0 = System.nanoTime(); Puente.estrena(j); System.out.printf("estrenar %.0f ms%n", (System.nanoTime() - t0) / 1e6); if (j.estado != Juego.CINE) mal("no hay cine"); float t = 0, foto = Float.parseFloat(System.getProperty("desde", "1.5")); int n = 0; double suma = 0, peor = 0; int ve0 = 0, ve1 = 0; float lejos = 0; System.out.println(Puente.montaje(j)); boolean salta = cada <= 0;
        while (j.estado == Juego.CINE && t < Float.parseFloat(System.getProperty("hasta", "240"))) { boolean ve = !salta && t >= foto; if (t < .1f) { Puente.ciego(j, false); j.cuadro(1 / 30f); t += 1 / 30f; continue; } Puente.ciego(j, !ve); long q = System.nanoTime(); j.cuadro(1 / 30f); double ms = (System.nanoTime() - q) / 1e6; if (!ve) { suma += ms; peor = Math.max(peor, ms); } if (ve) { Sin.save(o + String.format("/c%03d.png", n)); System.out.println("luz " + n + ": se ve " + Puente.seVe(j) + ", " + j.r.rebote.estado(j.r)); n++; foto += cada; } t += 1 / 30f; if (j.estado == Juego.CINE) { int k = Puente.seVe(j); if (k >= 0) { ve0++; ve1 += k; lejos += Puente.metros(j); } } }
        System.out.printf(Locale.ROOT, "se ve a Trasto el %.1f %% de las tomas, a %.1f m de media%n", 100f * ve1 / Math.max(1, ve0), lejos / Math.max(1, ve0));
        System.out.printf(Locale.ROOT, "la pelicula dura %.1f s; cuadro sin dibujar %.1f ms de media, peor %.0f%n", t, suma / (t * 30), peor); if (j.estado != Juego.FICHA) mal("no hay resenas"); Puente.ciego(j, false); Toma.espera(); for (int i = 0; i < 20; i++) { Thread.sleep(30); j.cuadro(1 / 60f); } pasa(2.4f); Sin.save(o + "/3ficha.png"); System.out.println(Puente.critica(j)); if (!j.g.estrenada(peli)) mal("no consta el estreno"); Puente.escenas(j, p); pasa(.6f); Sin.save(o + "/4escenas.png"); Puente.pelis(j); pasa(.9f); Sin.save(o + "/5pelis.png");
        // and it can be seen again from the disk, in another session
        Juego b = new Juego(); b.g.auto = false; b.peli = p; b.tamano(W, H, Sin.fbo); b.inicia(); j = b; ciego = true; Puente.ciego(j, true); hasta(Juego.TITULO, 5); b.peli = p; Puente.ver(b, p); hasta(Juego.CINE, 5); pasa(8); if (j.estado != Juego.CINE) mal("no se puede volver a ver"); b.atras(); if (j.estado != Juego.FICHA) mal("no sale del cine"); System.out.println("RODAJE BIEN " + peli + " " + dir); System.exit(0);
    }
}
