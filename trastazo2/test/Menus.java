import java.io.File;
import juego.*;
import wallop.Entrada;
import wallop.Plataforma;

/** Pictures of the screens of the studio: Menus folder w h what... (ropa, directores, teclado, bloqueado, carteles). */
public class Menus {
    static Juego j; static String o; static int W, H;
    static void pasa(float s) { Puente.ciego(j, true); for (float a = 0; a < s; a += 1 / 30f) j.cuadro(1 / 30f); Puente.ciego(j, false); j.cuadro(1 / 60f); }
    static void toca(float x, float y) { j.in.echa(Entrada.ABAJO, 0, x * W, y * H); j.cuadro(1 / 60f); j.in.echa(Entrada.ARRIBA, 0, x * W, y * H); j.cuadro(1 / 60f); }
    static void pulsa(String id) { if (!Puente.pulsa(j, id)) { System.out.println("MAL no hay boton " + id); System.exit(1); } j.cuadro(1 / 60f); j.cuadro(1 / 60f); }
    static void mira(String q, boolean ok) { System.out.println((ok ? "ok   " : "MAL  ") + q); if (!ok) System.exit(1); }
    static void foto(String n) { j.cuadro(1 / 60f); Sin.save(o + "/" + n + ".png"); }
    public static void main(String[] a) throws Exception {
        o = a[0]; W = Integer.parseInt(a[1]); H = Integer.parseInt(a[2]); Sin.open(W, H); final File casa = new File(System.getProperty("casa", "build/menus" + W + a[3])); casa.mkdirs(); final boolean toque = Boolean.getBoolean("toque"); Plataforma.p = new PlataformaPc() { public File home() { return casa; } public boolean touch() { return toque; } };
        j = new Juego(); j.g.auto = false; j.g.calidad = 1; j.g.ultima("oeste"); j.tamano(W, H, Sin.fbo); j.inicia(); for (int i = 0; i < 6; i++) j.cuadro(1 / 30f);
        for (int k = 3; k < a.length; k++) switch (a[k]) {
            case "titulo": Puente.va(j, Juego.TITULO); pasa(1.5f); foto("titulo"); break;
            case "ropa": Puente.todo(j); for (int i = 0; i < 8; i++) { Puente.vestuario(j, 0); pasa(.3f); pulsa("v" + i); if (i == 2) { pulsa("r2_4"); } if (i == 4) pulsa("r4_1"); if (i == 5) pulsa("r5_7"); pasa(1.2f); foto("ropa" + i); } break;
            case "bloqueado": Puente.vestuario(j, 0); pasa(.3f); pulsa("v5"); pasa(1); pulsa("r5_9"); pasa(.3f); foto("bloqueado"); break;
            case "teclado": Puente.vestuario(j, 0); pasa(.3f); pulsa("nom"); for (int i = 0; i < 12; i++) j.in.echa(Entrada.LETRA, 8, 0, 0); for (char c : "Paquita".toCharArray()) j.in.echa(Entrada.LETRA, c, 0, 0); j.cuadro(1 / 60f); foto("teclado"); pulsa("kok"); if (!j.g.look.nombre.equals("Paquita")) { System.out.println("MAL nombre " + j.g.look.nombre); System.exit(1); } break;
            case "directores": j.peli = Peliculas.TODAS[0]; Puente.escenas(j, j.peli); pasa(.3f); foto("escenas"); Puente.directores(j); pasa(1.4f); foto("directores"); Puente.todo(j); String[] d = {"rita", "greta", "bruno", "simon", "paco"}; for (String x : d) { pulsa("d" + x); pasa(.9f); foto("dir_" + x); } pulsa("con"); if (j.estado != Juego.ESCENAS || !j.g.director("oeste").equals("paco")) { System.out.println("MAL director"); System.exit(1); } break;
            case "parte": { Peliculas.Escena e = Peliculas.TODAS[0].escenas[1]; j.peli = Peliculas.TODAS[0]; for (int v = 0; v < 2; v++) { Puente.ciego(j, true); Puente.empieza(j, e); Robot r = new Robot(j); if (v == 0) Jugadas.juega(e.id, r, 0); r.espera(1); Puente.corten(j); Puente.ciego(j, false); for (int i = 0; i < 6; i++) j.cuadro(1 / 60f); foto("corten" + v); Puente.ciego(j, true); for (int i = 0; i < 900 && j.estado != Juego.PARTE; i++) j.cuadro(1 / 30f); pasa(2.5f); foto("parte" + v); } break; }
            case "pelis": Puente.va(j, Juego.PELIS); pasa(1); foto("pelis"); Puente.todo(j); pasa(.5f); foto("pelis2"); break;
            case "catalogo": Puente.libre(j, "nieve"); pasa(1.5f); Puente.catalogo(j, true); for (int i = 0; i < 7; i++) { pasa(.2f); pulsa("t" + i); pasa(.2f); foto("cat" + i); } Puente.catalogo(j, false); break;
            case "nuevas": for (int i = 5; i < 7; i++) { j.peli = Peliculas.TODAS[i]; Puente.escenas(j, j.peli); pasa(.4f); foto("esc" + i); } for (String x : new String[]{"ti1", "ti3", "ni2", "ni4"}) for (Peliculas.Pelicula p : Peliculas.TODAS) for (Peliculas.Escena e : p.escenas) if (e.id.equals(x)) { j.peli = p; Puente.empieza(j, e); pasa(1.6f); foto("hud_" + x); } break;
            case "aviso": {
                Puente.va(j, Juego.LIBRES); pasa(1); foto("libres"); pulsa("vz"); mira("sale el aviso", j.estado == Juego.AVISO); pasa(1); foto("aviso"); pulsa("atras"); mira("volver no entra", j.estado == Juego.LIBRES); pasa(1); pulsa("vz"); pasa(.7f); pulsa("singore"); mira("arranca", Puente.rodando(j)); mira("sin gore", !Puente.gore(j) && !j.g.gore); pasa(1); foto("singore");
                Puente.va(j, Juego.LIBRES); pasa(1); foto("libres2"); pulsa("vz"); mira("avisa otra vez", j.estado == Juego.AVISO); pasa(.7f); pulsa("noavisa"); foto("aviso2"); pulsa("congore"); mira("arranca", Puente.rodando(j)); mira("con gore", Puente.gore(j) && j.g.gore && !j.g.avisa); pasa(2); foto("congore"); Guardado q = new Guardado(); mira("guardado", q.gore && !q.avisa);
                j.g.look.nombre = "Trasto"; Puente.va(j, Juego.PAUSA); pulsa("aju"); pasa(.5f); foto("ajustes"); pulsa("go"); mira("se quita en marcha", !Puente.gore(j) && !j.g.gore); pulsa("go"); mira("vuelve en marcha", Puente.gore(j)); pulsa("av"); mira("vuelve a avisar", j.g.avisa); pulsa("av"); Puente.va(j, Juego.LIBRES); pasa(1); pulsa("vz"); mira("sin aviso entra directo", j.estado != Juego.AVISO && Puente.rodando(j) && Puente.gore(j));
                Puente.va(j, Juego.LIBRES); pasa(1); pulsa("vp"); mira("explorar no tiene gore", Puente.rodando(j) && !Puente.gore(j)); Puente.libre(j, "neon"); mira("los otros platos tampoco", Puente.rodando(j) && !Puente.gore(j)); break; }
            default: throw new IllegalArgumentException(a[k]);
        }
        System.out.println("MENUS BIEN"); System.exit(0);
    }
}
