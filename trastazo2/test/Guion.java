import juego.*;
import wallop.Entrada;
import wallop.Plataforma;
import wallop.gfx.GL;

/** Drives the real game with a script of touches and keys, and takes pictures. Orders separated by commas:
 *  w0.5 wait seconds · t640:360 tap (units of 720 high) · +k / -k key down / up · k9 press key · f name = picture · touch / pc · skip */
public class Guion {
    static Juego j; static boolean dedo = false; static float dt = 1 / 30f;
    static void pasa(float s) { for (float t = 0; t < s; t += dt) { j.cuadro(dt); if (GL.gl.error() != 0) throw new RuntimeException("GL error"); } }
    public static void main(String[] a) throws Exception {
        wallop.gfx.Rebote.espera = true; int W = Integer.getInteger("w", 1280), H = Integer.getInteger("h", 720); Sin.open(W, H); final Plataforma b = Plataforma.p; dedo = Boolean.getBoolean("touch");
        Plataforma.p = new PlataformaPc() { public java.io.File home() { return b.home(); } public boolean touch() { return dedo; } };
        java.io.File f = new java.io.File(b.home(), "partida.txt"); if (!Boolean.getBoolean("keep")) f.delete(); if (Boolean.getBoolean("todo")) { java.util.Properties p = new java.util.Properties(); for (Peliculas.Pelicula q : Peliculas.TODAS) for (Peliculas.Escena e : q.escenas) { p.setProperty("m." + e.id + ".0", "1"); if (e.num % 2 == 0) p.setProperty("m." + e.id + ".1", "1"); p.setProperty("r." + e.id, "" + 1000 * e.num); } p.store(new java.io.FileOutputStream(f), ""); }
        j = new Juego(); j.g.auto = false; j.tamano(W, H, Sin.fbo); j.inicia(); Puente.ciego(j, true); long t0 = System.nanoTime();
        pasa(.3f); for (String o : a[1].split(",")) { o = o.trim(); if (o.isEmpty()) continue; char c = o.charAt(0); String r = o.substring(1).trim();
            switch (c) { case 'w': pasa(Float.parseFloat(r)); break; case 't': { String[] q = r.split(":"); float x = Float.parseFloat(q[0]) * j.ui.s, y = Float.parseFloat(q[1]) * j.ui.s; Puente.ciego(j, false); j.in.echa(Entrada.ABAJO, 0, x, y); pasa(.05f); j.in.echa(Entrada.ARRIBA, 0, x, y); pasa(.05f); Puente.ciego(j, true); break; }
                case '+': j.in.echa(Entrada.TECLA, Integer.parseInt(r), 0, 0); break; case '-': j.in.echa(Entrada.SUELTA, Integer.parseInt(r), 0, 0); break; case 'k': j.in.echa(Entrada.TECLA, Integer.parseInt(r), 0, 0); pasa(.05f); j.in.echa(Entrada.SUELTA, Integer.parseInt(r), 0, 0); pasa(.05f); break;
                case 'm': { String[] q = r.split(":"); j.in.raton = true; j.in.echa(Entrada.RATON, 0, Float.parseFloat(q[0]), Float.parseFloat(q[1])); pasa(.05f); break; } case 'f': Puente.ciego(j, false); j.cuadro(dt); j.cuadro(dt); Puente.ciego(j, true); Sin.save(a[0] + "/" + r + ".png"); break;
                case 'e': { for (Peliculas.Pelicula p : Peliculas.TODAS) for (Peliculas.Escena e : p.escenas) if (e.id.equals(r)) Puente.rueda(j, e); pasa(.3f); break; } case 'l': for (Peliculas.Pelicula p : Peliculas.TODAS) if (p.id.equals(r)) Puente.libre(j, p); pasa(.3f); break;
                case 'p': System.out.println(r + ": estado " + j.estado + " | " + Puente.di(j)); break; default: throw new RuntimeException(o); } }
        System.out.printf("%.1f s%n", (System.nanoTime() - t0) / 1e9);
    }
}
