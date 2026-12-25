package juego;

import java.util.Random;
import wallop.gfx.Ambiente;

/** Whoever sits in the folding chair: what each one likes, what they shout and how their films look. */
public final class Directores {
    private Directores() { }
    public static final class Director {
        public final String id, tipo, nombre, estilo, bio, gusto; public final int color, abre; final String[] claves, animo, rotulos; /** What they say when the four scenes are done, and at the première: bad, so-so, good. */ final String rodaje; final String[] estreno; final String[][] fin;
        /** How they film: seconds per shot, speed of the good moment, height of the camera, distance, shake, bars of the wide screen (share of the height), old television. */
        public final float corte, lenta, alto, lejos, tiembla, banda; public final boolean tele; public final int angulos;
        Director(String id, String tipo, String nombre, String estilo, int color, int abre, String bio, String gusto, String[] claves, float corte, float lenta, float alto, float lejos, float tiembla, float banda, boolean tele, int angulos, String[] animo, String[][] fin, String[] rotulos, String rodaje, String[] estreno) {
            this.id = id; this.tipo = tipo; this.nombre = nombre; this.estilo = estilo; this.color = color; this.abre = abre; this.bio = bio; this.gusto = gusto; this.claves = claves; this.corte = corte; this.lenta = lenta; this.alto = alto; this.lejos = lejos; this.tiembla = tiembla; this.banda = banda; this.tele = tele; this.angulos = angulos; this.animo = animo; this.fin = fin; this.rotulos = rotulos; this.rodaje = rodaje; this.estreno = estreno;
        }
        /** Whether this kind of stunt is what they came for: it is worth half as much again. */
        public boolean gusta(String clave) { for (String c : claves) if (c.equals(clave)) return true; return false; }
        public String animo(Random r) { return animo[r.nextInt(animo.length)]; }
        public String fin(int claquetas, Random r) { String[] q = fin[Math.max(0, Math.min(3, claquetas))]; return q[r.nextInt(q.length)]; }
        public String[] nombres() { return nombre.split(" ", 2); }
    }
    private static String[] s(String... x) { return x; }
    public static final Director[] TODOS = {
        new Director("pilar", "directora", "Pilar Trueno", "Clásica", 0xB8242A, 0, "Cuarenta años gritando «acción». Ha gastado once megáfonos y a tres ayudantes.", "Los trastazos y los huesos rotos", s("trastazos", "hueso", "enPie", "silueta"), 2.6f, .38f, 1.0f, 1f, 0, .12f, false, 1,
            s("¡Más drama, %n, más drama!", "Si sale mal, sale mejor.", "El seguro está pagado. Creo.", "¡Quiero que lo sientan en la última fila!", "Recuerda: tú no tienes miedo. Yo sí.", "Una toma. Bueno, las que hagan falta.", "¡Cuidado con la cámara, que es alquilada!", "Tú cáete y yo grito «corten».", "El guion dice «se cae». Tú improvisa."),
            new String[][]{s("Eso no ha salido ni borroso. Otra vez.", "Hemos grabado una siesta muy bonita. ¡Repetimos!", "¿Y el golpe? ¿Dónde está el golpe?"), s("Vale. Se puede usar… si entornas los ojos.", "Ya tenemos escena. Ahora hazla con ganas."), s("¡Muy bien! La grúa ha llorado.", "¡Casi perfecto! Mi abuela se ha tapado los ojos."), s("¡¡TOMA BUENA!! ¡Que alguien le dé un helado!", "¡Obra maestra! ¡Corten, corten, que lo estropeamos!", "¡De premio! Reservad la alfombra roja.")}, null, "¡Fin del rodaje! Ha sido un honor verte caer, %n. Y ahora, ¡al montaje!", s("La crítica no sabe caerse. Nosotros sí. ¡Otra película!", "Ni frío ni calor. La próxima, desde más arriba.", "¡Lo sabía! ¡Cuarenta años de megáfono para esto!")),
        new Director("rita", "d_rita", "Rita Mamporro", "Puro golpe", 0xE8402A, 0, "Excampeona de lucha libre. Cree que un diálogo es un puñetazo que ha llegado tarde.", "Los tortazos y tumbar figurantes", s("golpes", "figurantes", "ko", "silueta"), 1.05f, .62f, .8f, .72f, .35f, .12f, false, 2,
            s("¡Pega primero, %n! ¡Y después!", "Menos hablar y más nudillo.", "¡Quiero oír los dientes, que son de goma!", "Los figurantes cobran por caerse. ¡Que trabajen!", "Si dudas, tortazo. Si no dudas, dos.", "¡Guardia arriba y a rodar!"),
            new String[][]{s("Mi sobrino pega más fuerte. Y es un helecho.", "¿Eso era una pelea o un saludo?"), s("Un asalto ganado. Quedan otros dos.", "Bien el puño. Falta mala leche."), s("¡Así se da! Me ha dolido hasta a mí.", "¡Eso ha sonado a primera fila!"), s("¡K.O. técnico! ¡Al cine de cabeza!", "¡Campeón del mundo! ¡Traed el cinturón!")}, null, "¡Suena la campana! Cuatro asaltos y sigues en pie, %n. Más o menos.", s("Dime dónde viven esos críticos. Solo para hablar.", "Victoria a los puntos. La próxima, por K. O.", "¡Cinturón, confeti y que alguien me sujete!")),
        new Director("greta", "d_greta", "Greta Silencio", "Arte y ensayo", 0xD8D8DC, 0, "Rueda en blanco y negro porque «el color opina demasiado». Nadie la ha visto reír.", "Las caídas largas y los chapuzones", s("caidas", "chapuzon", "blando"), 6.5f, .30f, .7f, 1.75f, 0, .07f, false, 1,
            s("Caes. Pero ¿hacia dónde, %n?", "No actúes. Pesa.", "Quiero que el suelo sea el protagonista.", "Entre el balcón y la acera hay un silencio. Ruédalo.", "Recuerda a tu infancia. Ahora tropieza con ella.", "Acción. O no. Acción."),
            new String[][]{s("Me has dado la nada. No la nada buena.", "Había más tensión en el catering."), s("Un comienzo. La herida todavía no habla.", "He sentido algo. Podría ser hambre."), s("Hay verdad en esa costilla.", "Casi lloro. Casi."), s("Eso no ha sido una caída. Ha sido una pregunta.", "Lo he sentido aquí. Apunten la fecha.")},
            s("«El suelo siempre estuvo ahí.»", "«¿Quién empuja a quién?»", "«Caer es quedarse quieto muy deprisa.»", "«Mañana también habrá escaleras.»", "«Mi madre también crujía.»", "«No era el golpe. Era yo.»", "«Una sandía sabe cuándo.»", "«El aire no me debe nada.»"), "Se acabó. Todo se acaba, %n. Esto, además, bien.", s("No la han entendido. Perfecto.", "Han aplaudido en el momento equivocado. Lo acepto.", "Una lágrima. Que conste en acta.")),
        new Director("bruno", "d_bombazo", "Bruno Bombazo", "Superproducción", 0xF08A1C, 5, "Pide permiso para explotar cosas. Lo pide después.", "Las explosiones, los incendios y los coches por el aire", s("explosiones", "vuelo", "pelos", "reventado", "incendio", "llamas"), 1.5f, .24f, .5f, .9f, .8f, .13f, false, 2,
            s("¡MÁS FUEGO, %n! ¡MÁS!", "¿Eso es un barril? Quiero cuarenta.", "¡Camina sin mirar la explosión! ¡O mírala! ¡Pero que explote!", "He vendido mi casa para pagar la dinamita.", "¡Si queda algo en pie, repetimos!", "¡Que tiemble la cámara! ¡Tú, tiembla la cámara!"),
            new String[][]{s("¿Y MI EXPLOSIÓN? ¿DÓNDE ESTÁ MI EXPLOSIÓN?", "He visto velas de cumpleaños con más presupuesto."), s("Una bomba y media. Vamos calentando.", "Bien, pero todavía conservo las cejas."), s("¡Se ha oído en tres pueblos!", "¡Ya huele a taquilla!"), s("¡¡BUUUM!! ¡Eso, eso, ESO!", "¡He llorado pólvora! ¡Secuela! ¡Dos secuelas!")}, null, "¡¡CORTEN PARA SIEMPRE!! ¡%n, HAS ESTADO EXPLOSIVO!", s("¡LE FALTÓ FUEGO! ¡A LA CRÍTICA, DIGO!", "¡La segunda parte tendrá el DOBLE DE TODO!", "¡¡BUUUM!! ¡EN TODA LA TAQUILLA!")),
        new Director("simon", "d_simon", "Simón Etría", "Todo centrado", 0xE8A0A8, 10, "Mide el plató con un pie de rey. Su bigote también está centrado.", "Las volteretas, los rebotes y el cañón", s("volteretas", "rebote", "canon", "giros"), 3.4f, .50f, .55f, 1.25f, 0, 0, false, 1,
            s("Un paso a la izquierda, %n. Medio. Ahí. Ahora salta.", "Quiero esa voltereta exactamente en el centro.", "El desorden, por favor, en orden.", "Cáigase usted, pero con simetría.", "He numerado las astillas. No las mezcle.", "Todo es rosa palo hasta que se rompe."),
            new String[][]{s("Estaba torcido. Todo. Usted también.", "Ha pisado usted la marca. La otra marca."), s("Aceptable. Dos grados a la derecha y sería cine.", "Correcto, como un cajón bien cerrado."), s("Precioso. He tenido que sentarme en mi silla del centro.", "Qué eje, qué voltereta, qué todo."), s("Simétrico. Dolorosamente simétrico.", "Perfecto por los dos lados. Lo he medido.")},
            s("Capítulo %c", "Capítulo %c", "Capítulo %c", "Capítulo %c", "en el que todo se rompe por el centro", "en el que alguien pierde un zapato", "en el que nadie pregunta a la grúa", "en el que el suelo llega puntual"), "Hemos terminado a la hora exacta, %n. Con el mismo número de zapatos. Casi.", s("Las butacas del cine no estaban alineadas. Eso ha sido.", "Una nota correcta. Le falta un decimal para ser simétrica.", "Qué ovación tan ordenada. Gracias a ambos lados de la sala.")),
        new Director("paco", "d_paco", "Paco Bobina", "Serie B", 0x3AB07A, 16, "Rueda con la cámara de comuniones de su cuñado. Ochenta y dos películas. Ninguna devuelta.", "Romper cosas y atravesar cristales", s("rotos", "cristales", "atraviesa", "eyecta", "boquetes", "piezas", "chapa", "arbol"), 2.0f, .55f, 1.1f, .85f, .55f, 0, true, 1,
            s("¡Rompe eso, %n, que es de cartón! …Creo.", "No hay segunda toma: la cinta es la de mi boda.", "Si se ve el micro, saluda.", "El monstruo es mi primo. No le des en la cara.", "¡Atraviesa el cristal, que ya lo devolveremos!", "Tenemos hasta las siete, que cierran el garaje."),
            new String[][]{s("Bueno, lo metemos en la contraportada y ya.", "¡Se me ha olvidado quitar la tapa! Aunque daba igual."), s("Suficiente. En el videoclub no miran tanto.", "Con música de miedo cuela."), s("¡Madre mía, parece cara!", "¡Esto lo alquilan hasta sin carátula!"), s("¡De estantería de arriba! ¡De las buenas!", "¡Mi cuñado se va a morir de envidia!")}, null, "¡Se acabó la cinta, %n! ¡Literalmente, no queda!", s("¡Película de culto! Dentro de treinta años, ya verás.", "Oye, para lo que ha costado… ¡Han venido mis tres primos!", "¡Que me la piden en DOS videoclubs! ¡En dos!")),
    };
    public static Director dame(String id) { for (Director d : TODOS) if (d.id.equals(id)) return d; return TODOS[0]; }
    public static String[] modelos() { String[] o = new String[TODOS.length]; for (int i = 0; i < o.length; i++) o[i] = TODOS[i].tipo; return o; }
    public static boolean abierto(Guardado g, Director d) { return g.todas() >= d.abre; }

    /** The look of their films: light, contrast and colour over the set as it is. */
    public static void revela(Director d, Ambiente e) {
        switch (d.id) {
            case "greta": e.saturation = 0; e.contrast *= 1.16f; e.vignette = Math.max(e.vignette, .55f); e.exposure *= 1.05f; e.bloom *= 1.5f; break;
            case "bruno": e.saturation *= 1.22f; e.contrast *= 1.10f; tinte(e, -.012f, .002f, .020f, 1.12f, 1.0f, .86f); e.bloom *= 1.6f; e.rays *= 1.4f; e.vignette = Math.max(e.vignette, .42f); break;
            case "simon": e.saturation *= .92f; e.contrast *= .90f; tinte(e, .034f, .020f, .026f, 1.10f, .99f, .97f); e.vignette = .12f; break;
            case "rita": e.saturation *= 1.10f; e.contrast *= 1.15f; tinte(e, .004f, -.004f, -.002f, 1.08f, .97f, .92f); e.vignette = Math.max(e.vignette, .45f); break;
            case "paco": e.saturation *= .82f; e.contrast *= .92f; tinte(e, .022f, .016f, .034f, 1.0f, 1.02f, .92f); e.bloom *= 2f; e.vignette = .38f; break;
            default: e.saturation *= 1.06f; tinte(e, .006f, .002f, 0, 1.05f, 1.0f, .93f); e.vignette = Math.max(e.vignette, .38f);
        }
    }
    private static void tinte(Ambiente e, float lr, float lg, float lb, float gr, float gg, float gb) { e.lift = new float[]{e.lift[0] + lr, e.lift[1] + lg, e.lift[2] + lb}; e.gain = new float[]{e.gain[0] * gr, e.gain[1] * gg, e.gain[2] * gb}; }
}
