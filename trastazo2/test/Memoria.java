import juego.*;

/** Whether anything is left behind on leaving the valley: goes in and out several times, plays a bit with the plague on and measures what is still in use. Memoria times */
public class Memoria {
    static long usada() { for (int i = 0; i < 3; i++) System.gc(); Runtime q = Runtime.getRuntime(); return (q.totalMemory() - q.freeMemory()) >> 10; }
    static void hasta(Juego j) { do j.cuadro(1 / 60f); while (j.estado != Juego.RODANDO); }
    public static void main(String[] a) throws Exception {
        Sin.open(320, 180); final java.io.File casa = new java.io.File("build/memoria"); casa.mkdirs(); wallop.Plataforma.p = new PlataformaPc() { public java.io.File home() { return casa; } };
        Juego j = new Juego(); j.g.auto = false; j.tamano(320, 180, Sin.fbo); j.inicia(); for (int i = 0; i < 6; i++) j.cuadro(1 / 30f); Puente.ciego(j, true); long uno = 0, dos = 0; java.util.Random az = new java.util.Random(4);
        for (int k = 0; k < Integer.parseInt(a[0]); k++) { Puente.valle(j, true); hasta(j); for (int i = 0; i < 1500; i++) { if (i % 60 == 59) Puente.destroza(j, az); j.cuadro(1 / 60f); if (j.estado != Juego.RODANDO) Puente.va(j, Juego.RODANDO); } dos = usada(); Puente.libre(j, "castillo"); hasta(j); for (int i = 0; i < 200; i++) j.cuadro(1 / 60f); long m = usada(); if (k == 1) uno = m; System.out.println("en el valle " + dos + " KB, de vuelta en el castillo " + m + " KB"); if (k == Integer.parseInt(a[0]) - 1) { boolean ok = m - uno < 3000; System.out.println(ok ? "NO SE QUEDA NADA" : "MAL crece " + (m - uno) + " KB"); System.exit(ok ? 0 : 1); } }
    }
}
