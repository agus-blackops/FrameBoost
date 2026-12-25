import java.util.*;
import juego.*;
import wallop.Entrada;

/** Where the time of a frame goes, without drawing: samples of the stack of the game while it plays. Perfil seconds set [plague] [seed] ("valle", or the id of a film for its free set); with a seed, someone presses keys at random. */
public class Perfil {
    public static void main(String[] a) throws Exception {
        final double dura = Double.parseDouble(a[0]); final Random r = new Random(a.length > 3 ? Long.parseLong(a[3]) : 1); final boolean toca = a.length > 3; Sin.open(320, 180); final java.io.File casa = new java.io.File("build/perfil"); casa.mkdirs();
        wallop.Plataforma.p = new PlataformaPc() { public java.io.File home() { return casa; } }; final Juego j = new Juego(); j.g.auto = false; j.tamano(320, 180, Sin.fbo); j.inicia(); for (int i = 0; i < 6; i++) j.cuadro(1 / 30f);
        if (a[1].equals("valle")) Puente.valle(j, a.length > 2 && a[2].equals("peste")); else Puente.libre(j, a[1]); Puente.ciego(j, true); while (j.estado != Juego.RODANDO) j.cuadro(1 / 60f);
        final Thread yo = Thread.currentThread(); final Map<String, Integer> hoja = new HashMap<>(), rama = new HashMap<>(); final int[] tot = {0}; final boolean[] sigue = {true};
        Thread t = new Thread(() -> { while (sigue[0]) { try { Thread.sleep(2); } catch (InterruptedException e) { } StackTraceElement[] s = yo.getStackTrace(); if (s.length == 0) continue; tot[0]++; hoja.merge(n(s[0]), 1, Integer::sum); Set<String> v = new HashSet<>(); for (StackTraceElement e : s) if (v.add(n(e))) rama.merge(n(e), 1, Integer::sum); } }); t.setDaemon(true); t.start();
        long f = System.nanoTime() + (long) (dura * 1e9); int c = 0; double sum = 0, peor = 0; boolean[] tec = new boolean[17];
        while (System.nanoTime() < f) { if (Boolean.getBoolean("rompe") && c % 60 == 59) { Puente.destroza(j, r); if (j.estado == Juego.REPE) Puente.va(j, Juego.RODANDO); } if (toca && r.nextInt(12) == 0) { int k = 1 + r.nextInt(9); tec[k] = !tec[k]; j.in.echa(tec[k] ? Entrada.TECLA : Entrada.SUELTA, k, 0, 0); } if (j.estado != Juego.RODANDO) break; long q = System.nanoTime(); j.cuadro(1 / 60f); double ms = (System.nanoTime() - q) / 1e6; sum += ms; c++; if (c > 60) peor = Math.max(peor, ms); }
        sigue[0] = false; System.out.printf("%s: %d cuadros, %.2f ms de media, peor %.1f, %d cuerpos%n", a[1], c, sum / c, peor, j.pl.w.bodies.size()); di("en total", rama, tot[0], 26); di("por si solo", hoja, tot[0], 12); System.exit(0);
    }
    static String n(StackTraceElement e) { return e.getClassName().replaceAll(".*\\.", "") + "." + e.getMethodName() + (e.getLineNumber() > 0 ? ":" + e.getLineNumber() : ""); }
    static void di(String t, Map<String, Integer> m, int tot, int k) { StringBuilder s = new StringBuilder(t); m.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(k).forEach(e -> s.append(String.format(" | %s %.0f%%", e.getKey(), 100.0 * e.getValue() / tot))); System.out.println(s); }
}
