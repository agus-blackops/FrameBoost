import juego.*;
import wallop.gfx.*;

/** The plague left alone in the valley, much faster than real time: how it spreads, what it costs and whether anybody gets stuck. Peste seconds [wave] */
public class Peste {
    public static void main(String[] a) throws Exception { Sin.open(64, 64); Renderer r = new Renderer(); r.rebote.activo = false; r.quality = Integer.getInteger("q", 2); r.w = r.h = 64; r.target = Sin.fbo; r.init(); if (a[0].equals("reglas")) PuentePeste.reglas(r); else if (a[0].equals("partida")) PuentePeste.partida(r, Integer.parseInt(a[1])); else PuentePeste.corre(r, Integer.parseInt(a[0]), a.length > 1 ? Integer.parseInt(a[1]) : 1); }
}
