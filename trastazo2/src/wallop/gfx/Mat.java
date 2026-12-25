package wallop.gfx;

/** Material layers of the texture array, in the order they are loaded. */
public final class Mat {
    private Mat() { }
    public static final int LISO = 0, TABLA = 1, MADERA = 2, ADOBE = 3, PIEDRA = 4, LADRILLO = 5, HORMIGON = 6, ASFALTO = 7, ARENA = 8, TIERRA = 9, HIERBA = 10, PINTADO = 11, METAL = 12, CHAPA = 13, TEJA = 14, PAJA = 15, TELA = 16, CUERO = 17, CARTON = 18, ROCA = 19, LUNAR = 20, LOSA = 21, PANEL = 22, NIEVE = 23;
    static final String[] FILE = {"liso", "tabla", "madera", "adobe", "piedra", "ladrillo", "hormigon", "asfalto", "arena", "tierra", "hierba", "pintado", "metal", "chapa", "teja", "paja", "tela", "cuero", "carton", "roca", "lunar", "losa", "panel", "nieve"};
    /** Per layer: size of the tile in metres, relief, metalness, 1 = the grain follows the longest side. */
    static final float[] PAR = {
        1.5f, .5f, 0, 0,  1.5f, 1, 0, 1,  1.1f, .9f, 0, 1,  3f, 1, 0, 0,  2.6f, 1.1f, 0, 0,  1.5f, 1, 0, 0,  3.2f, .9f, 0, 0,  2.6f, 1, 0, 0,  3.4f, .9f, 0, 0,  3f, 1, 0, 0,  1.7f, 1, 0, 0,  1.6f, .8f, 0, 0,
        1.2f, .5f, 1, 1,  1.6f, 1, .55f, 0,  1.7f, 1.1f, 0, 0,  1f, 1.1f, 0, 0,  .8f, .8f, 0, 0,  .7f, .7f, 0, 0,  .9f, .7f, 0, 0,  4.5f, 1.2f, 0, 0,  7f, 1, 0, 0,  2.4f, 1, 0, 0,  2.2f, 1, .25f, 0,  3.6f, 1, 0, 0};
}
