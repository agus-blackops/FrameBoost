import java.io.*;
import java.nio.*;
import java.awt.image.*;
import juego.*;

/** The robot plays a scene and it is filmed with the game's own sound: Video scene from to file (raw 1280x720 rgb at 30 fps in file.rgb, sound in file.pcm). Without times it lists when things happen. */
public class Video {
    static float t, de, a; static int q; static String antes = ""; static OutputStream v, s;
    public static void main(final String[] arg) throws Exception {
        final int W = 1280, H = 720; final boolean graba = arg.length > 3; final Peliculas.Escena[] es = new Peliculas.Escena[1]; for (Peliculas.Pelicula p : Peliculas.TODAS) for (Peliculas.Escena e : p.escenas) if (e.id.equals(arg[0])) es[0] = e;
        Sin.open(W, H); final Juego j = new Juego(); j.g.auto = false; j.tamano(W, H, Sin.fbo); j.inicia(); Puente.ciego(j, true); for (int i = 0; i < 12; i++) j.cuadro(1 / 30f); if (graba) Thread.sleep(6000);   // the effects are made in the background
        if (graba) { de = Float.parseFloat(arg[1]); a = Float.parseFloat(arg[2]); v = new BufferedOutputStream(new FileOutputStream(arg[3] + ".rgb"), 1 << 20); s = new BufferedOutputStream(new FileOutputStream(arg[3] + ".pcm")); }
        Puente.empieza(j, es[0]); final Robot r = new Robot(j); final short[] so = new short[735 * 2]; final byte[] sb = new byte[735 * 4]; final byte[] f = new byte[W * H * 3];
        r.luego = new Runnable() { public void run() {
            t += 1 / 60f; q++; boolean dentro = graba && t >= de && t < a; if (graba) j.son.m.bloque(so, 735);
            try {
                if (dentro) { for (int i = 0; i < so.length; i++) { sb[i * 2] = (byte) so[i]; sb[i * 2 + 1] = (byte) (so[i] >> 8); } s.write(sb); if (q % 2 == 0) { BufferedImage b = Sin.grab(); int[] p = b.getRGB(0, 0, W, H, null, 0, W); for (int i = 0; i < p.length; i++) { f[i * 3] = (byte) (p[i] >> 16); f[i * 3 + 1] = (byte) (p[i] >> 8); f[i * 3 + 2] = (byte) p[i]; } v.write(f); } }
                if (graba && t >= a) { v.close(); s.close(); System.out.println(arg[0] + " grabada"); Runtime.getRuntime().halt(0); }
            } catch (IOException e) { throw new RuntimeException(e); }
            Puente.ciego(j, !(graba && t + 1 / 60f >= de && q % 2 == 1));
            if (!graba) { String k = "expl " + (int) j.pl.esp.vale("explosiones") + " cris " + (int) j.pl.esp.vale("cristales") + " golpes " + (int) j.pl.esp.vale("golpes"); if (!k.equals(antes)) System.out.printf("%s %.1f %s%n", arg[0], t, antes = k); }
        } };
        Jugadas.juega(arg[0], r, 0); if (graba) r.espera(5); System.out.printf("%s acaba en %.1f%n", arg[0], t); if (graba) { v.close(); s.close(); } Runtime.getRuntime().halt(0);
    }
}
