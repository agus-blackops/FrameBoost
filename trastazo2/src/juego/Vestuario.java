package juego;

import wallop.gfx.Piel;
import wallop.gfx.Renderer;

/** The wardrobe: everything the stuntman can wear and what it takes to get it. */
public final class Vestuario {
    private Vestuario() { }
    /** What is chosen from the lists of TODO, and the colours. */
    public static final int CUERPO = 0, PELO = 1, CABEZA = 2, CARA = 3, ESPALDA = 4, TRAJE = 5, VOZ = 6, N = 7;
    public static final int C_TRAJE = 0, C_DETALLE = 1, C_RIBETE = 2, C_GUANTES = 3, C_PIEL = 4, C_PELO = 5, C_OJOS = 6, NC = 7;
    /** modelo: mesh to wear (null = nothing). num: pattern of the suit. req: "" free, cN slates, eN premieres, bN films with a fresh tomato. */
    public static final class Prenda {
        public final String id, nombre, modelo, req; public final float num;
        Prenda(String id, String n, String m, float num, String req) { this.id = id; nombre = n; modelo = m; this.num = num; this.req = req; }
    }
    private static Prenda p(String id, String n, String m, String req) { return new Prenda(id, n, m, 0, req); }
    private static Prenda t(String id, String n, float num, String req) { return new Prenda(id, n, null, num, req); }
    public static final Prenda[][] TODO = {
        {p("normal", "Normal", "cuerpo1", ""), p("fornido", "Fornido", "cuerpo2", ""), p("menudo", "Menudo", "cuerpo3", "")},
        {p("rapado", "Rapado", null, ""), p("corto", "Corto", "p_corto", ""), p("coleta", "Coleta", "p_coleta", ""), p("melena", "Melena", "p_melena", ""), p("mono", "Moño", "p_mono", ""), p("afro", "Afro", "p_afro", ""), p("cresta", "Cresta", "p_cresta", ""), p("calvo", "Coronilla", "p_calvo", "")},
        {p("nada", "Nada", null, ""), p("casco", "Casco clásico", "s_casco", ""), p("integral", "Casco integral", "s_integral", ""), p("gorra", "Gorra", "s_gorra", ""), p("vaquero", "Vaquero", "s_vaquero", ""), p("fiesta", "Fiesta", "s_fiesta", ""), p("pirata", "Pirata", "s_pirata", "c4"), p("vikingo", "Vikingo", "s_vikingo", "c8"), p("chistera", "Chistera", "s_chistera", "e1"), p("sandia", "Sandía", "s_sandia", "c14"), p("pollo", "Pollo", "s_pollo", "c22"), p("corona", "Corona", "s_corona", "b1")},
        {p("nada", "Nada", null, ""), p("sol", "Gafas de sol", "f_sol", ""), p("redondas", "Gafas redondas", "f_redondas", ""), p("bigote", "Bigote", "f_bigote", ""), p("barba", "Barba", "f_barba", ""), p("parche", "Parche", "f_parche", ""), p("panuelo", "Pañuelo", "f_panuelo", "c2"), p("antifaz", "Antifaz", "f_antifaz", "c6"), p("payaso", "Nariz de payaso", "f_payaso", "c10")},
        {p("nada", "Nada", null, ""), p("capa", "Capa", "e_capa", ""), p("mochila", "Mochila", "e_mochila", ""), p("extintor", "Extintor", "e_extintor", "c5"), p("cohete", "Cohete", "e_cohete", "e1"), p("alas", "Alas", "e_alas", "b2")},
        {t("estrella", "Estrella", 1, ""), t("liso", "Liso", 8, ""), t("aros", "Aros", 16, ""), t("lunares", "Lunares", 12, ""), t("rayo", "Rayo", 11, ""), t("carreras", "Carreras", 13, "c3"), t("llamas", "Llamas", 9, "c7"), t("hawai", "Vacaciones", 18, "c9"), t("camuflaje", "Camuflaje", 14, "c12"), t("esqueleto", "Esqueleto", 10, "c18"), t("etiqueta", "Etiqueta", 15, "e1"), t("galaxia", "Galaxia", 17, "e3")},
        {t("normal", "Normal", 1, ""), t("grave", "Grave", .74f, ""), t("aguda", "Aguda", 1.34f, ""), t("marciana", "Marciana", 1.85f, "c16")},
    };
    public static final String[] NOMBRE = {"Cuerpo", "Pelo", "Cabeza", "Cara", "Espalda", "Traje", "Voz"}, NOMBRE_C = {"Traje", "Detalles", "Ribete", "Guantes", "Piel", "Pelo", "Ojos"};
    private static final int[] TELA = {0xF6B21C, 0xE8702A, 0xD42A1E, 0xE8408A, 0x9A4AD0, 0x4A4AC8, 0x2A78D8, 0x28B4C8, 0x2EA85A, 0x8CC832, 0xF6F2E8, 0x9A9AA6, 0x54545E, 0x26262A, 0x7A4A28, 0xD8B878};
    public static final int[][] COLOR = {TELA, TELA, TELA, TELA, {0xF0C4A0, 0xE8B48C, 0xD89A70, 0xB87A50, 0x8A5434, 0x5E3824, 0x6AC04A, 0x5A9AE0}, {0x4A2A14, 0x141210, 0x8A5A24, 0xC89848, 0xE8D08A, 0xB0441C, 0xB8B8C0, 0xF4F0E8, 0xE83A8A, 0x3AB0E0, 0x3AC06A, 0x8A4AD0}, {0x3A7AAA, 0x5A3A1C, 0x3E7A4A, 0x2A2A30, 0x8A5AC0, 0xC88A20, 0xC03028, 0x30B0B0}};

    /** One complete outfit. */
    public static final class Look {
        public final int[] p = new int[N], c = new int[NC]; public String nombre = "Trasto";
        public Look() { original(); }
        public void original() { int[] a = {0, 1, 1, 0, 0, 0, 0}, b = {0, 2, 10, 13, 1, 0, 0}; System.arraycopy(a, 0, p, 0, N); System.arraycopy(b, 0, c, 0, NC); }
        public Look copia() { Look o = new Look(); System.arraycopy(p, 0, o.p, 0, N); System.arraycopy(c, 0, o.c, 0, NC); o.nombre = nombre; return o; }
        /** As text, with names and not numbers, so that new clothes never change an old outfit. */
        public String guarda() { StringBuilder s = new StringBuilder(); for (int i = 0; i < N; i++) s.append(TODO[i][p[i]].id).append(' '); for (int i = 0; i < NC; i++) s.append(Integer.toHexString(COLOR[i][c[i]])).append(' '); return s.toString().trim(); }
        public void lee(String s) {
            if (s == null) return; String[] q = s.trim().split(" "); for (int i = 0; i < N && i < q.length; i++) for (int k = 0; k < TODO[i].length; k++) if (TODO[i][k].id.equals(q[i])) p[i] = k;
            for (int i = 0; i < NC && N + i < q.length; i++) for (int k = 0; k < COLOR[i].length; k++) if (Integer.toHexString(COLOR[i][k]).equals(q[N + i])) c[i] = k;
        }
        public float voz() { return TODO[VOZ][p[VOZ]].num; }
        public boolean lleva(int que, String id) { return TODO[que][p[que]].id.equals(id); }
    }

    /** Dresses a figure. */
    public static void viste(Piel.Dibujo d, Renderer r, Look l) {
        d.piel = r.piel(TODO[CUERPO][l.p[CUERPO]].modelo); String cab = TODO[CABEZA][l.p[CABEZA]].modelo, pel = TODO[PELO][l.p[PELO]].modelo;
        if (cab != null) { if (tapa(cab)) pel = null; else if (pel != null && !cab.equals("s_corona") && !cab.equals("s_fiesta") && !pel.equals("p_calvo")) pel = pel.equals("p_coleta") ? "b_coleta" : (pel.equals("p_melena") || pel.equals("p_afro") ? "b_melena" : "b_corto"); }
        String[] m = {pel, cab, TODO[CARA][l.p[CARA]].modelo, TODO[ESPALDA][l.p[ESPALDA]].modelo}; if (cab != null && cab.equals("s_integral") && m[2] != null && !m[2].equals("f_sol")) m[2] = null; int n = 0; for (String x : m) if (x != null) n++; d.extra = new Piel[n]; n = 0; for (String x : m) if (x != null) d.extra[n++] = r.piel(x);
        d.pattern = (int) TODO[TRAJE][l.p[TRAJE]].num; pinta(d.pal, 0, COLOR[C_PIEL][l.c[C_PIEL]]); pinta(d.pal, 1, COLOR[C_TRAJE][l.c[C_TRAJE]]); pinta(d.pal, 2, COLOR[C_DETALLE][l.c[C_DETALLE]]); pinta(d.pal, 3, COLOR[C_RIBETE][l.c[C_RIBETE]]); pinta(d.pal, 4, COLOR[C_GUANTES][l.c[C_GUANTES]]); pinta(d.pal, 5, COLOR[C_PELO][l.c[C_PELO]]); pinta(d.pal, 6, 0x6AB0D0); pinta(d.pal, 7, COLOR[C_OJOS][l.c[C_OJOS]]);
    }
    /** Things that cover the whole head: no hair under them. */
    private static boolean tapa(String m) { return m.equals("s_casco") || m.equals("s_integral") || m.equals("s_sandia") || m.equals("s_pollo"); }
    private static void pinta(float[] p, int i, int c) { p[i * 4] = Trozo.lin(c >> 16); p[i * 4 + 1] = Trozo.lin(c >> 8); p[i * 4 + 2] = Trozo.lin(c); p[i * 4 + 3] = .16f; }

    public static boolean tiene(Guardado g, Prenda q) { if (q.req.isEmpty()) return true; int n = Integer.parseInt(q.req.substring(1)); switch (q.req.charAt(0)) { case 'c': return g.todas() >= n; case 'e': return g.estrenos() >= n; default: return g.frescas() >= n; } }
    public static String pide(Prenda q) { int n = Integer.parseInt(q.req.substring(1)); switch (q.req.charAt(0)) { case 'c': return "Consigue " + n + " claquetas"; case 'e': return n == 1 ? "Estrena una película" : "Estrena " + n + " películas"; default: return n == 1 ? "Estrena una película con tomate fresco" : "Ten " + n + " películas con tomate fresco"; } }
    public static void azar(Look l, Guardado g, java.util.Random r) { for (int i = 0; i < N; i++) { int k; do k = r.nextInt(TODO[i].length); while (!tiene(g, TODO[i][k])); l.p[i] = k; } for (int i = 0; i < NC; i++) l.c[i] = r.nextInt(COLOR[i].length); }
}
