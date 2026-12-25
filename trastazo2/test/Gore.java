import wallop.gfx.*;

/** The bloody side of the plague: Gore fotos|partida folder (-Dnoche=true), Gore miembros folder people..., Gore reglas 0..7. */
public final class Gore {
    public static void main(String[] a) throws Exception {
        if (a[0].equals("partida")) { int w = Integer.getInteger("w", 1280), h = Integer.getInteger("h", w * 9 / 16); Rebote.espera = true; Sin.open(w, h); new java.io.File(a[1]).mkdirs(); juego.PuenteGore.partida(w, h, Sin.fbo, a[1], Boolean.getBoolean("noche")); System.exit(0); }
        int w = Integer.getInteger("w", !a[0].equals("reglas") ? 960 : 64), h = Integer.getInteger("h", w * 9 / 16); Sin.open(w, h); Renderer r = new Renderer(); r.quality = Integer.getInteger("q", 2); if (!a[0].equals("reglas")) Rebote.espera = true; else r.rebote.activo = false; r.w = w; r.h = h; r.target = Sin.fbo; r.init();
        if (a[0].equals("fotos")) { new java.io.File(a[1]).mkdirs(); juego.PuenteGore.fotos(r, a[1], Boolean.getBoolean("noche")); }
        if (a[0].equals("miembros")) { new java.io.File(a[1]).mkdirs(); juego.PuenteGore.miembros(r, a[1], java.util.Arrays.copyOfRange(a, 2, a.length)); }
        if (a[0].equals("reglas")) for (int i = 1; i < a.length; i++) juego.PuenteGore.reglas(r, Integer.parseInt(a[i]));
        System.exit(0);
    }
}
