import java.io.File;
import java.nio.file.*;
import java.util.*;
import juego.*;
import wallop.Plataforma;

/** Cans of film cut short or with wrong bytes, as after a full disk or a dead battery: they must be refused or read, never break the game. Rotas film */
public class Rotas {
    public static void main(String[] a) throws Exception {
        final File casa = new File("build/rotas"); new File(casa, "tomas").mkdirs(); Plataforma.p = new PlataformaPc() { public File home() { return casa; } }; Random r = new Random(5); int malas = 0, buenas = 0; long peor = 0;
        for (File f : new File("build/rodaje_" + a[0] + "/tomas").listFiles()) {
            byte[] b = Files.readAllBytes(f.toPath()); boolean txt = f.getName().endsWith(".txt"), png = f.getName().endsWith(".png"); if (png) continue;
            for (int i = 0; i < 60; i++) {
                byte[] c = i % 3 == 0 ? Arrays.copyOf(b, r.nextInt(b.length)) : b.clone(); if (i % 3 != 0 && c.length > 0) for (int k = 0; k < 1 + i % 5; k++) c[i % 3 == 1 ? r.nextInt(Math.min(400, c.length)) : r.nextInt(c.length)] = (byte) r.nextInt(256);
                File g = new File(casa, "tomas/" + f.getName()); Files.write(g.toPath(), c); long t = System.nanoTime();
                boolean ok; try { ok = txt ? Puente.lee(a[0]) : Puente.abre(g); } catch (Throwable e) { System.out.println("MAL " + f.getName() + " intento " + i); e.printStackTrace(System.out); System.exit(1); return; }
                peor = Math.max(peor, System.nanoTime() - t); if (ok) buenas++; else malas++;
            }
        }
        System.out.printf("ROTAS BIEN: %d rechazadas, %d leidas, la mas lenta %d ms%n", malas, buenas, peor / 1000000); System.exit(0);
    }
}
