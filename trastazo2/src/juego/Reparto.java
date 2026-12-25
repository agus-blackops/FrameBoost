package juego;

import java.util.HashMap;
import java.util.Random;

/** The cast: which model, pattern and colours each role wears. */
public final class Reparto {
    private Reparto() { }
    public static final class Ficha {
        public final String tipo, piel, nombre; public final int dibujo; public final float voz; private final int[][] pal; public final boolean valiente;
        Ficha(String t, String p, String n, int d, float v, boolean val, int[][] pal) { tipo = t; piel = p; nombre = n; dibujo = d; voz = v; valiente = val; this.pal = pal; }
        /** Eight colours, picking a variation of each. */
        float[] color(Random r) {
            float[] o = new wallop.gfx.Piel.Dibujo().pal; for (int i = 0; i < 8; i++) { int[] c = i < pal.length ? pal[i] : pal[0]; int k = c[r.nextInt(c.length)]; o[i * 4] = Trozo.lin(k >> 16); o[i * 4 + 1] = Trozo.lin(k >> 8); o[i * 4 + 2] = Trozo.lin(k); o[i * 4 + 3] = .16f; } return o;
        }
    }
    private static final HashMap<String, Ficha> F = new HashMap<>();
    private static final int[] PIEL = {0xE8B48C, 0xD89A70, 0xB87A50, 0x8A5434, 0x5E3824, 0xF0C4A0}, PELO = {0x2A1A10, 0x5A3418, 0x8A5A24, 0xC89848, 0x141210, 0x7A2C14}, OJOS = {0x3A6A9A, 0x5A3A1C, 0x3E7A4A, 0x2A2A30};
    private static int[] c(int... v) { return v; }
    private static void f(String t, String p, String n, int d, float v, boolean val, int[]... pal) { F.put(t, new Ficha(t, p, n, d, v, val, pal)); }
    static {
        // skin, top, legs, shoes, accessory, hair, detail, eyes
        f("trasto", "cuerpo1", "Trasto", 1, 1f, true, c(0xE8B48C), c(0xF6B21C), c(0xD42A1E), c(0xF6F2E8), c(0x26262A), c(0x4A2A14), c(0x6AB0D0), c(0x3A7AAA));
        f("vaquero", "vaquero", "Vaquero", 2, .9f, true, PIEL, c(0xB04030, 0x3A6A8A, 0xC89A50, 0x5A7A4A), c(0x3A4E78, 0x6A5038, 0x4A4A50), c(0x5A3418, 0x3A2414), c(0x7A5230, 0x4A3020, 0xC8B088), PELO, c(0xC83A28, 0x2A5A8A, 0xE8C050), OJOS);
        f("vaquera", "vaquera", "Vaquera", 5, 1.35f, true, PIEL, c(0xE0D4B8, 0xA83A4A, 0x5A8A9A), c(0x3A4E78, 0x8A6A44), c(0x7A4A24, 0x4A2A1A), c(0x9A7248, 0xD8C49A), PELO, c(0xC83A28, 0xE8A030), OJOS);
        f("bandido", "bandido", "Bandido", 4, .75f, true, PIEL, c(0x2E2A2C, 0x4A2A24), c(0x2A2A30, 0x4A3A2C), c(0x1E1814), c(0x1C1A1C), PELO, c(0xA82420, 0x2A2A2E), OJOS);
        f("tabernero", "tabernero", "Tabernero", 5, .7f, false, PIEL, c(0xF0E8D8), c(0x3A2E28), c(0xEEE8DC), c(0x2A2A2A), PELO, c(0x8A2420), OJOS);
        f("urbano", "urbano", "Vecino", 7, 1f, false, PIEL, c(0x2A8A9A, 0xD84A6A, 0xE8A020, 0x5A4AAA, 0x3A9A5A), c(0x2A3448, 0x4A4A52, 0x8A7A5A), c(0xF0F0F0, 0xD83A30, 0x2A2A2A), c(0x2A2A30, 0xD8442A, 0x3A6ACA), PELO, c(0xF0F0F0), OJOS);
        f("oficinista", "oficinista", "Oficinista", 4, 1.3f, false, PIEL, c(0x3A3E50, 0x5A3A4A, 0x2E4A5A), c(0x3A3E50, 0x2A2A32), c(0xF4F2EC), c(0x1A1A1E), PELO, c(0xC83A3A, 0x3A8AC8, 0xE8B020), OJOS);
        f("punk", "punk", "Punk", 0, .85f, true, PIEL, c(0x1E1C22, 0x3A1A2A), c(0x2A2A3A, 0x8A2A2A), c(0x1A1A1A), c(0xC8C8D0), c(0xE83A8A, 0x3AE08A, 0xF0A020, 0x5A5AF0), c(0x1A1A22), OJOS);
        f("afro", "afro", "Bailarina", 0, 1.3f, false, PIEL, c(0xE86A2A, 0xF0C030, 0x9A3AC0), c(0xF0E8D8, 0x3A8A9A), c(0xE8C030, 0xE8E8E8), c(0x2A2A2A), c(0x1C1210, 0x3A2014), c(0xE8609A, 0xF0A030), OJOS);
        f("caballero", "caballero", "Caballero", 6, .8f, true, PIEL, c(0x8A8E96), c(0xD0D4DC, 0xB8B0A0), c(0xB02820, 0x2A4A9A, 0x2E7A4A), c(0x5A3A20), c(0xD03028, 0x3A6AD0, 0xF0C030), c(0xE8C050), OJOS);
        f("aldeano", "aldeano", "Aldeano", 0, .95f, false, PIEL, c(0x7A6A4A, 0x5A6A3A, 0x8A5A3A), c(0x4A3E30, 0x5A5040), c(0x4A3020), c(0x3A2818), PELO, c(0x6A4A30, 0x4A5A3A, 0x7A3A2A), OJOS);
        f("aldeana", "aldeana", "Aldeana", 5, 1.4f, false, PIEL, c(0xE8DCC4, 0xB8C8A8), c(0x8A3A3A, 0x3A5A7A, 0x6A7A3A), c(0x4A3020), c(0x5A3A20), PELO, c(0xF0E8D8), OJOS);
        f("astronauta", "astronauta", "Astronauta", 0, 1f, false, PIEL, c(0xF0F0F2, 0xF0A830), c(0xE86A1C, 0x2A7ACA), c(0xB8BCC4), c(0x2A2A30), PELO, c(0xA8D8F0), OJOS);
        f("marciano", "marciano", "Marciano de goma", 0, 1.7f, true, c(0x6AC04A, 0x9A6AD0, 0x4AB0A0), c(0xC8CCD8, 0x3A3A5A), c(0xE8A020, 0xD03A8A), c(0x3A3A48), c(0x0A0A10), c(0x2A4A1A), c(0xF0E040, 0xF06AA0), OJOS);
        f("pirata", "pirata", "Pirata", 3, .7f, true, PIEL, c(0xB83028, 0x2A4A7A, 0x3A3A3A), c(0x4A3A2A, 0x3A3E50), c(0x2A1A10), c(0xC03028, 0x2A2A2E), PELO, c(0xE8C050), OJOS);
        f("pirata2", "pirata2", "Contramaestre", 0, 1.25f, true, PIEL, c(0xF0E8D8), c(0x3A2A3A, 0x2A3A4A), c(0x1E1612), c(0x8A2430, 0x2A4A6A), PELO, c(0xE8C050), OJOS);
        f("directora", "directora", "Directora Pilar Trueno", 0, 1.3f, false, c(0xD89A70), c(0x2A2A2E), c(0x4A4A58), c(0x1A1A1A), c(0xB8242A), c(0x1A1412), c(0xE8A030), OJOS);
        f("d_rita", "d_rita", "Rita Mamporro", 0, 1.15f, true, c(0xB87A50), c(0xB8241C), c(0x26262C), c(0xF0F0F0), c(0x1C1C20), c(0x141210), c(0xE8C050), c(0x3A2414));
        f("d_greta", "d_greta", "Greta Silencio", 0, 1.1f, false, c(0xF0C4A0), c(0x1A1A1E), c(0x222226), c(0x141416), c(0x2C2C32), c(0xD8D4CC), c(0x9A9AA2), c(0x7A8A9A));
        f("d_bombazo", "d_bombazo", "Bruno Bombazo", 18, .7f, true, c(0xD89A70), c(0xE86A1C), c(0x8A7A54), c(0x3A2818), c(0x3E4430), c(0x5A3418), c(0xF0C030), c(0x3A6A9A));
        f("d_simon", "d_simon", "Simón Etría", 0, 1.2f, false, c(0xF0C4A0), c(0xE8A8A0), c(0xC87A78), c(0xF4ECE0), c(0x8A5434), c(0x7A3C1C), c(0x8A2436), c(0x3E7A4A));
        f("d_paco", "d_paco", "Paco Bobina", 18, .95f, false, c(0xD89A70), c(0x2E9A8A), c(0x5A5A66), c(0x1C1C1E), c(0x2A2420), c(0x3A2A1C), c(0xF08A2A), c(0x5A3A1C));
        f("zombi", "urbano", "Zombi", 7, .7f, false, PIEL, c(0x5A6A5A, 0x7A4A4A, 0x4A5A7A, 0x8A7A4A), c(0x3A3A40, 0x5A4A3A), c(0x4A3A30), c(0x2A2A30), PELO, c(0xC0B8A8), OJOS);
        f("mayordomo", "oficinista", "Mayordomo", 4, .8f, false, PIEL, c(0x1A1A1E, 0x241C22), c(0x2A2A32, 0x1A1A1E), c(0xF4F2EC), c(0x1A1A1E), c(0xB8B4AC, 0x2A1A10, 0x8A8880), c(0x8A1A24, 0x1A1A1E), OJOS);
        f("esquiador", "urbano", "Esquiador", 7, 1.05f, false, PIEL, c(0xE83A2A, 0x2A8AE0, 0xF0B020, 0x9A3AC8, 0x2AB07A), c(0x1E2A44, 0x3A3A44, 0x5A2A5A), c(0xF0F0F0, 0xF0B020, 0x2A2A2A), c(0xF0F0F4, 0xD8342A, 0x2A7AD0), PELO, c(0xF0F0F0), OJOS);
        f("espia", "oficinista", "Espía", 4, .9f, true, PIEL, c(0xE4E8EE, 0xD0D8E2), c(0xE4E8EE, 0xC8D0DA), c(0x20242C), c(0x14161A), PELO, c(0x1A1C22, 0x8A1A24), OJOS);
        f("tecnico", "tecnico", "Técnico", 7, .9f, false, PIEL, c(0x2A2A30, 0x3A4A5A), c(0x6A5A3A, 0x3A3E48), c(0x2A2A2A), c(0xD84A2A, 0x3A6ACA, 0x2A2A2E), PELO, c(0x2A2A2A), OJOS);
    }
    public static boolean existe(String t) { return F.containsKey(t); }
    public static float[] colores(Ficha f, int semilla) { return f.color(new Random(semilla)); }
    public static Ficha ficha(String t) { Ficha x = F.get(t); if (x == null) throw new IllegalArgumentException("papel " + t); return x; }
    public static final String[] TODOS = {"vaquero", "vaquera", "bandido", "tabernero", "urbano", "oficinista", "punk", "afro", "caballero", "aldeano", "aldeana", "astronauta", "marciano", "pirata", "pirata2", "directora", "zombi", "mayordomo", "esquiador", "espia", "tecnico", "d_rita", "d_greta", "d_bombazo", "d_simon", "d_paco"};
}
