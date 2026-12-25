package juego;

import wallop.math.V;

/** The films and their scenes: what is asked for, how the set is prepared and what the director says. */
public final class Peliculas {
    private Peliculas() { }
    private static final float PI = 3.1415927f;
    /** Something to achieve: a counter of the show that must reach a figure. */
    public static final class Meta { public final String txt, clave; public final float n; Meta(String t, String c, float n) { txt = t; clave = c; this.n = n; } public boolean hecha(Plato p) { return p.esp.vale(clave) >= n; } }
    public static final class Escena {
        public final String id, titulo, guion; public final Meta[] metas; public final float tiempo; public Pelicula peli; public int num;
        Escena(String id, String t, String g, float seg, Meta... m) { this.id = id; titulo = t; guion = g; metas = m; tiempo = seg; }
    }
    public static final class Pelicula {
        public final String id, titulo, genero, lema; public final int color, oscuro; public final Escena[] escenas;
        Pelicula(String id, String t, String g, String l, int c, int o, Escena... e) { this.id = id; titulo = t; genero = g; lema = l; color = c; oscuro = o; escenas = e; for (int i = 0; i < e.length; i++) { e[i].peli = this; e[i].num = i + 1; } }
    }
    private static Meta m(String t, String c, float n) { return new Meta(t, c, n); }

    public static final Pelicula[] TODAS = {
        new Pelicula("oeste", "Duelo en Barranco Seco", "Película del Oeste", "Un pueblo. Un forastero. Muchísimos muebles.", 0xE8902A, 0x5A2410,
            new Escena("oe1", "El balcón", "Trasto sale del salón. Por el balcón. Sin puerta.", 120, m("Cae desde más de 3 metros", "altura", 3), m("Atraviesa un cristal", "atraviesa", 1), m("Aterriza sobre algo blando", "blando", 1)),
            new Escena("oe2", "Pelea en el salón", "Cuatro bandidos, dos mesas de póquer y ningún diálogo.", 150, m("Reparte 5 tortazos", "golpes", 5), m("Destroza 10 muebles", "rotos", 10), m("Consigue 2.500 puntos", "total", 2500)),
            new Escena("oe3", "Se acabó el agua", "El depósito del pueblo tiene los minutos contados.", 150, m("Derriba el depósito de agua", "roto:deposito", 1), m("Provoca 3 explosiones", "explosiones", 3), m("Encadena un combo de x6", "combo", 6)),
            new Escena("oe4", "Doblan las campanas", "El plan: llegar al campanario. El método: un cañón.", 180, m("Llega al campanario", "zona:campana", 1), m("Dispárate con el cañón", "canon", 1), m("Vuela más de 3 segundos", "aire", 3))),
        new Pelicula("neon", "Persecución en Neónida", "Acción nocturna", "La ciudad nunca duerme. Y menos con este ruido.", 0xFF2A90, 0x2A1048,
            new Escena("ne1", "Anuncio gigante", "Hay un cartel de cristal al final de la calle. Y un coche al principio.", 120, m("Atraviesa el anuncio en coche", "cartel", 1), m("Pasa de 70 km/h", "velocidad", 70), m("Vuela 1 segundo con el coche", "saltoCoche", 1)),
            new Escena("ne2", "Por los tejados", "Trasto huye por las azoteas. El puente es de cristal. Buena suerte.", 150, m("Sube a la azotea del hotel", "zona:azotea", 1), m("Cae desde más de 10 metros", "altura", 10), m("Rompe 4 cristales", "cristales", 4)),
            new Escena("ne3", "¡Salta ya!", "El coche no tiene frenos. En realidad sí, pero no queda bien en cámara.", 120, m("Salta del coche en marcha", "eyecta", 1), m("Rómpete 3 huesos (de mentira)", "huesos", 3), m("Atropella a 2 figurantes", "figurantes", 2)),
            new Escena("ne4", "La noche de los punks", "Seis punks quieren su dinero. Trasto trae otra cosa.", 150, m("Reparte 7 tortazos", "golpes", 7), m("Provoca 4 explosiones", "explosiones", 4), m("Consigue 5.000 puntos", "total", 5000))),
        new Pelicula("castillo", "El castillo del conde Ruina", "Capa y espada", "Mil años en pie. Hasta que llegó el rodaje.", 0x4A9A4A, 0x16301C,
            new Escena("ca1", "Al foso", "El conde ha pedido un caballero mojado.", 120, m("Cae al foso", "cae:foso", 1), m("Da 2 volteretas en el aire", "giros", 2), m("Cae desde más de 5 metros", "altura", 5)),
            new Escena("ca2", "Banquete arruinado", "Hoy se come en el patio. O se comía.", 150, m("Destroza 20 cosas", "rotos", 20), m("Rompe 3 sandías", "roto:sandia", 3), m("Tumba a 3 caballeros", "golpes", 3)),
            new Escena("ca3", "Pólvora medieval", "Nadie avisó al conde de dónde guardaban la pólvora.", 150, m("Provoca 6 explosiones", "explosiones", 6), m("Encadena un combo de x8", "combo", 8), m("Una serie de 3.000 puntos", "serie", 3000)),
            new Escena("ca4", "La torre del conde", "Arriba del todo hay una bandera. Trasto la quiere.", 180, m("Llega a lo alto de la torre", "zona:torre", 1), m("Cae desde más de 14 metros", "altura", 14), m("Consigue 4.000 puntos", "total", 4000))),
        new Pelicula("luna", "Base Cero-G", "Ciencia ficción", "En la Luna nadie puede oír cómo te la pegas.", 0x30A8E8, 0x0C1C38,
            new Escena("lu1", "Un pequeño salto", "Con esta gravedad, caerse lleva su tiempo.", 120, m("Vuela más de 4 segundos", "aire", 4), m("Da 4 volteretas en el aire", "giros", 4), m("Sube a más de 8 metros y cae", "altura", 8)),
            new Escena("lu2", "Rover sin frenos", "Vehículo espacial de alquiler. No devolver con golpes.", 120, m("Vuela 1,5 segundos con el rover", "saltoCoche", 1.5f), m("Salta del rover en marcha", "eyecta", 1), m("Atropella a 3 figurantes", "figurantes", 3)),
            new Escena("lu3", "Invasión de goma", "Los marcianos han llegado. Son de goma y vienen enfadados.", 150, m("Reparte 8 tortazos", "golpes", 8), m("Rompe 6 cristales", "cristales", 6), m("Provoca 4 explosiones", "explosiones", 4)),
            new Escena("lu4", "Rumbo a casa", "El cohete sale en tres minutos. Con o sin Trasto.", 180, m("Llega a la punta del cohete", "zona:cohete", 1), m("Cae desde más de 12 metros", "altura", 12), m("Consigue 5.000 puntos", "total", 5000))),
        new Pelicula("pirata", "La isla del Loro Cojo", "Piratas", "Un tesoro, un barco y un seguro que no lo cubre.", 0x18B0A0, 0x0A3A40,
            new Escena("pi1", "Hombre al agua", "Hay que caerse al mar con estilo. El estilo puntúa.", 120, m("Cae al mar", "cae:mar", 1), m("Dos volteretas en un mismo salto", "girosMax", 2), m("Cae desde más de 6 metros", "altura", 6)),
            new Escena("pi2", "Motín a bordo", "La tripulación quiere cobrar. Trasto viene a negociar.", 150, m("Reparte 8 tortazos", "golpes", 8), m("Destroza 12 cosas", "rotos", 12), m("Provoca 3 explosiones", "explosiones", 3)),
            new Escena("pi3", "El tesoro", "Tres cofres. Ninguna llave.", 150, m("Rompe 3 cofres", "roto:cofre", 3), m("Provoca 5 explosiones", "explosiones", 5), m("Encadena un combo de x10", "combo", 10)),
            new Escena("pi4", "Gran final", "La última toma. Desde la cofa. Que se note el presupuesto.", 180, m("Sube a la cofa del barco", "zona:cofa", 1), m("Cae desde más de 12 metros", "altura", 12), m("Consigue 6.000 puntos", "total", 6000))),
        new Pelicula("tiesos", "La noche de los tiesos", "Comedia de zombis", "Han salido de la tumba. Preguntan por el bufé.", 0x7ACB3A, 0x1C2440,
            new Escena("ti1", "Levantarse con mal pie", "Los vecinos del cementerio se han despertado. A tortazos vuelven en sí.", 150, m("Cura a 4 zombis", "curados", 4), m("Rompe 5 lápidas", "roto:lapida", 5), m("Consigue 2.500 puntos", "total", 2500)),
            new Escena("ti2", "Alergia al invernadero", "Un invernadero entero de cristal. Trasto ha traído los codos.", 150, m("Atraviesa un cristal", "atraviesa", 1), m("Rompe 10 cristales", "cristales", 10), m("Rompe 6 calabazas", "roto:calabaza", 6)),
            new Escena("ti3", "La cena está servida", "Seis invitados que no estaban en la lista. Y muerden.", 180, m("Cura a 6 zombis", "curados", 6), m("Cura a 3 con un solo antídoto", "deGolpe", 3), m("Destroza 15 cosas", "rotos", 15)),
            new Escena("ti4", "A medianoche, todos abajo", "Arriba del torreón se ve la luna. Y se baja rapidísimo.", 180, m("Llega a lo alto del torreón", "zona:torreon", 1), m("Cae desde más de 13 metros", "altura", 13), m("Consigue 6.000 puntos", "total", 6000))),
        new Pelicula("nieve", "Nieve a la fuga", "Espías en la nieve", "El plan era perfecto. El hielo, no tanto.", 0x7CC4F4, 0x163A66,
            new Escena("ni1", "Salto de esquí", "Trasto huye por la rampa. Los esquís llegan mañana.", 120, m("Vuela más de 1,5 segundos", "aire", 1.5f), m("Cae desde más de 7 metros", "altura", 7), m("Aterriza sobre algo blando", "blando", 1)),
            new Escena("ni2", "Guerra de nieve", "Seis espías con abrigo blanco. Creen que no se les ve.", 150, m("Reparte 7 tortazos", "golpes", 7), m("Rompe 5 muñecos de nieve", "roto:muneco", 5), m("Consigue 5.000 puntos", "total", 5000)),
            new Escena("ni3", "Hielo fino", "Pone «no pisar». Trasto ha entendido «no, ¡pisar!».", 150, m("Cae al lago helado", "cae:lago", 1), m("Abre 6 agujeros en el hielo", "hielo", 6), m("Encadena un combo de x10", "combo", 10)),
            new Escena("ni4", "El alud", "Trece bolas de nieve, tres bidones y un tablón. ¿Qué puede salir bien?", 180, m("Baja 8 bolones rodando", "alud", 8), m("Provoca 4 explosiones", "explosiones", 4), m("Consigue 6.000 puntos", "total", 6000))),
    };
    public static final int TOTAL = 84;
    /** Claquetas needed to open each film. */
    public static final int[] ABRE = {0, 3, 8, 14, 20, 26, 32};

    /** Extra people and props that a scene needs, and where it starts. */
    public static void prepara(Plato p, String e) {
        switch (e) {
            case "oe1": p.entrada.set(-13.0f, 3.62f, 8); p.entradaYaw = -1.5708f; for (int i = 0; i < 12; i++) p.pon("heno", -4.4f + (i / 3) * .9f, .04f, 6.7f + (i % 3) * 1.27f, 1.5708f); for (int i = 0; i < 2; i++) p.pon("heno", -3.1f, .78f, 7.4f + i * 1.27f, 1.5708f); p.pon("colchon", -5.0f, .04f, 5.0f, .2f); p.pon("colchon", -5.0f, .04f, 11.2f, .1f); break;
            case "oe2": p.entrada.set(-2.4f, .04f, 8); p.entradaYaw = 1.5708f; for (int i = 0; i < 5; i++) malo(p, "bandido", -11.5f - i * .9f, .24f, 5.2f + i * 1.5f); break;
            case "oe3": p.entrada.set(-4, .04f, 27); p.entradaYaw = .5f; p.pon("rojo", -9.4f, 0, 23.4f, 0); p.pon("rojo", -6.4f, 0, 20.4f, 0); p.pon("dinamita", -5.4f, 0, 24.5f, 0); p.pon("dinamita", -5.0f, 0, 24.9f, 1); p.pon("rojo", -3.6f, .04f, 22.2f, 0); break;
            case "oe4": p.pon("canon", 0, .04f, -6.5f, 0).canon.fuerza = 25; p.entrada.set(0, .04f, 2); p.pon("colchon", 1.5f, .04f, -23, 0); break;
            case "ne1": p.entrada.set(.8f, 0, 21); break;
            case "ne2": p.entrada.set(-7.6f, .18f, 18.5f); p.entradaYaw = 1.2f; break;
            case "ne3": p.entrada.set(.8f, 0, 21); for (int i = 0; i < 5; i++) ((Figurante) p.gente(i % 2 == 0 ? "oficinista" : "urbano", -1.5f + i * .8f, 0, 6 - i * 4.4f, 0)).cerca(1.6f); break;
            case "ne4": p.entrada.set(0, 0, 14); for (int i = 0; i < 6; i++) malo(p, "punk", -4 + i * 1.7f, 0, 2 - (i % 2) * 2.5f); p.pon("bombona", 3.2f, 0, 5, 0); p.pon("bombona", -3.4f, 0, 4, 0); p.pon("rojo", -2.2f, 0, -5, 0); p.pon("rojo", 2.4f, 0, -7, 0); break;
            case "ca1": p.entrada.set(0, 0, 11); p.pon("trampolin", 3.0f, .22f, 27.6f, 0); break;
            case "ca2": p.entrada.set(4.2f, 0, 1.5f); p.entradaYaw = -.9f; for (int i = 0; i < 4; i++) malo(p, "caballero", 9 + i * .9f, 0, -10 + i * 1.7f); for (int i = 0; i < 4; i++) p.pon("sandia", 7.2f, .54f, -7.6f + i * 1.7f, 0); break;
            case "ca3": p.entrada.set(-6, 0, -5); p.entradaYaw = .5f; for (int i = 0; i < 4; i++) p.pon("polvora", -9 + i * 1.6f, 0, -11.6f, 0); for (int i = 0; i < 3; i++) p.pon("dinamita", -5 - i * .5f, 0, -8.4f, i); break;
            case "ca4": p.entrada.set(0, 0, -11); break;
            case "lu1": for (Cosa c : p.cosas) if (c.canon != null) c.canon.fuerza = 13; p.entrada.set(4.6f, 0, 9); p.entradaYaw = -.4f; p.pon("trampolin", 4.8f, .22f, 1.5f, 0); break;
            case "lu2": p.entrada.set(1.4f, 0, 22); for (int i = 0; i < 6; i++) ((Figurante) p.gente(i % 2 == 0 ? "marciano" : "astronauta", -3 + i * 1.5f, 0, 4 - i * 3.6f, 0)).cerca(2); break;
            case "lu3": p.entrada.set(-4.4f, 0, 14); p.entradaYaw = .8f; for (int i = 0; i < 7; i++) malo(p, "marciano", -9 + i * 1.6f, 0, 2 - (i % 2) * 2.6f); break;
            case "lu4": p.entrada.set(4, 0, -12); break;
            case "pi1": p.entrada.set(-2, 1.6f, 4); break;
            case "pi2": p.entrada.set(-2, 3.65f, -8); p.entradaYaw = 0; for (int i = 0; i < 6; i++) malo(p, i % 3 == 0 ? "pirata2" : "pirata", -4.4f + (i % 3) * 2.2f, 3.65f, -14.5f - (i / 3) * 2.4f); break;
            case "pi3": p.entrada.set(2, 1.3f, 27); for (int i = 0; i < 3; i++) p.pon("polvora", 5.4f + i * .8f, 1.3f, 21.4f, 0); p.pon("polvora", -8, 1.3f, 24.6f, 0); p.pon("polvora", 13, 1.3f, 34, 0); p.pon("dinamita", 3.2f, 1.3f, 23, 0); p.pon("dinamita", 3.6f, 1.3f, 22.8f, 0); p.pon("cofre", 6.2f, 1.3f, 22.6f, .5f); p.pon("cofre", -3.6f, 1.3f, 26.0f, -.4f); break;
            case "pi4": p.entrada.set(-2, 3.65f, -9.5f); p.entradaYaw = 0; break;
            case "ti1": p.entrada.set(-7.2f, 0, 13.2f); p.entradaYaw = .9f; break;
            case "ti2": p.entrada.set(15.5f, 0, 8.2f); p.entradaYaw = -.75f; for (int i = 0; i < 3; i++) p.gente("zombi", 22.4f + i * 1.1f, .13f, -4.6f + i * 3, 1); break;
            case "ti3": p.entrada.set(2.6f, .31f, -14.4f); p.entradaYaw = 0; for (int i = 0; i < 6; i++) p.gente("zombi", -1.6f + (i % 3) * 1.1f, .31f, -9.6f + (i / 3) * 1.3f, 0); for (int i = 0; i < 3; i++) p.pon("antidoto", 4.0f + i * .35f, .31f, -14.6f, 0); break;
            case "ti4": p.entrada.set(12.8f, 0, -13.2f); p.entradaYaw = 0; break;
            case "ni1": p.entrada.set(-3, 17.72f, -41); p.entradaYaw = PI; break;
            case "ni2": p.entrada.set(0, .02f, 23.5f); for (int i = 0; i < 6; i++) malo(p, "espia", -4.4f + i * 1.8f, .02f, 12 - (i % 2) * 2.4f); break;
            case "ni3": p.entrada.set(-11, .02f, 10); p.entradaYaw = 1.5708f; for (int i = 0; i < 4; i++) p.pon("dinamita", -11.4f, .02f, 12 + i * .5f, i); for (int i = 0; i < 2; i++) p.pon("rojo", -18 - i * 4.4f, .02f, 5.4f + i * 5, 0); p.pon("bombona", -25, .02f, 6.4f, 0); break;
            case "ni4": p.entrada.set(16.6f, .02f, -38.6f); p.entradaYaw = -.9f; for (int i = 0; i < 3; i++) p.pon("rojo", 24.5f + i * 3.4f, .02f, -5.5f + (i % 2) * 1.6f, 0); break;
            default:
        }
    }
    private static void malo(Plato p, String t, float x, float y, float z) { ((Figurante) p.gente(t, x, y, z, 3)).malo(); }

}
