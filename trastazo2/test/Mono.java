import java.util.Random;
import juego.*;
import wallop.Entrada;

/** A monkey plays: random keys, clicks and fingers on every screen, scene and film. Fails on any exception, NaN, runaway body or leak. Mono seed seconds */
public class Mono {
    public static void main(String[] a) throws Exception {
        long sem = Long.parseLong(a[0]); double dura = Double.parseDouble(a[1]); Random r = new Random(sem); Sin.open(320, 180); final boolean toca = sem % 2 == 0; final java.io.File casa = new java.io.File("build/mono21_" + sem); casa.mkdirs(); wallop.Plataforma.p = new PlataformaPc() { public java.io.File home() { return casa; } public boolean touch() { return toca; } }; Juego j = new Juego(); j.g.auto = false; Puente.todo(j); j.tamano(320, 180, Sin.fbo); j.inicia(); Puente.ciego(j, true); for (int i = 0; i < 14; i++) j.cuadro(1 / 30f);
        long t0 = System.nanoTime(), fin = t0 + (long) (dura * 1e9); int n = 0, dib = 0, salidas = 0; double peor = 0, sum = 0; String donde = ""; int[] vis = new int[18]; final int su = (int) (sem % 5); { String id = Peliculas.TODAS[su].id; java.io.File de = new java.io.File("build/rodaje_" + id + "/tomas"), a2 = new java.io.File(casa, "tomas"); a2.mkdirs(); if (de.isDirectory()) for (Peliculas.Escena e : Peliculas.TODAS[su].escenas) { java.nio.file.Files.copy(new java.io.File(de, e.id + ".toma").toPath(), new java.io.File(a2, e.id + ".toma").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); Puente.llena(j, e.id); } } long mem0 = 0; int maxC = 0; boolean[] dedo = new boolean[4], tec = new boolean[17]; int proxima = 0;
        try {
            while (System.nanoTime() < fin) {
                n++; if (n >= proxima) { proxima = n + 500 + r.nextInt(1500); for (int k = 0; k < 17; k++) if (tec[k]) { tec[k] = false; j.in.echa(Entrada.SUELTA, k, 0, 0); } int q = r.nextInt(48); if (q >= 26) Puente.estudio(j, new int[]{0, 1, 2, 3, 4, 5, 6, 4, 5, 6, 5}[(q - 26) % 11], r.nextInt(4) > 0 ? su : r.nextInt(5)); else if (q < 20) Puente.escena(j, q / 4, q % 4); else if (q < 25) Puente.libre(j, q - 20); else j.pausa(); }
                if (r.nextInt(5) == 0) { int k = 1 + r.nextInt(14); if (k == 12 && r.nextInt(4) > 0 || k == 11 && r.nextInt(6) > 0) k = 3; tec[k] = !tec[k]; j.in.echa(tec[k] ? Entrada.TECLA : Entrada.SUELTA, k, 0, 0); }
                if (r.nextInt(5) == 0) j.in.echa(Entrada.LETRA, r.nextInt(9) == 0 ? 13 : r.nextInt(4) == 0 ? 8 : 32 + r.nextInt(400), 0, 0); if (r.nextInt(6) == 0) { int k = r.nextInt(4); dedo[k] = !dedo[k]; j.in.echa(dedo[k] ? Entrada.ABAJO : Entrada.ARRIBA, k, r.nextInt(320), r.nextInt(180)); } if (r.nextInt(3) == 0) j.in.echa(Entrada.MUEVE, r.nextInt(4), r.nextInt(320), r.nextInt(180)); if (r.nextInt(8) == 0) { j.in.raton = r.nextBoolean(); j.in.echa(Entrada.RATON, 0, r.nextInt(200) - 100, r.nextInt(60) - 30); }
                boolean ve = n % 150 == 0 ; boolean ui = !ve && (n % 4 == 0 || j.estado != Juego.RODANDO && j.estado != Juego.CLAQUETA); Puente.soloUi(j, ui); Puente.ciego(j, !ve && !ui); int est0 = j.estado; long q0 = System.nanoTime(); j.cuadro(r.nextInt(50) == 0 ? .1f : 1 / 60f); double ms = (System.nanoTime() - q0) / 1e6; if (ve) dib++; else { sum += ms; if (ms > peor) { peor = ms; donde = est0 + ">" + j.estado; } } vis[j.estado]++; if (j.salir) { j.salir = false; salidas++; }
                maxC = Math.max(maxC, j.pl == null ? 0 : j.pl.w.bodies.size()); if (n % 200 == 0) { String e = Puente.sano(j); if (e != null) { System.out.println("MAL semilla " + sem + " cuadro " + n + " estado " + j.estado + ": " + e); System.exit(1); } }
                if (n == 6000) { System.gc(); mem0 = usada(); }
            }
        } catch (Throwable e) { System.out.println("MAL semilla " + sem + " cuadro " + n + " estado " + j.estado + " escena " + (j.esc == null ? "-" : j.esc.id)); e.printStackTrace(System.out); System.exit(1); }
        System.gc(); System.out.printf("semilla %d BIEN: %d cuadros (%.0f s de juego), %d dibujados, paso medio %.2f ms, peor %.0f ms (%s), cuerpos max %d, memoria %d -> %d MB, salidas %d, estados %s%n", sem, n, n / 60.0, dib, sum / (n - dib), peor, donde, maxC, mem0 >> 20, usada() >> 20, salidas, java.util.Arrays.toString(vis)); System.exit(0);
    }
    static long usada() { Runtime q = Runtime.getRuntime(); return q.totalMemory() - q.freeMemory(); }
}
