package juego;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import java.util.Properties;
import java.util.Random;

/** A film that has reached the cinemas: its name, its poster, what the critics said and how much money it made. */
public final class Estreno {
    /** The two pages with the marks. They belong to this game: invented critics should not speak with the name of real ones. */
    public static final String TOMATES = "Rotten Trastazos", META = "Metacríptico", PUBLICO = "Palomitómetro";
    public static final class Resena { public String medio, firma, texto; public int nota; public boolean fresca() { return nota >= 60; } }

    public String peli, titulo, director, actor, consenso = "", dice = ""; public int tomate, critica, publico, votos, taquilla, claquetas, foto, estilo; public final ArrayList<Resena> resenas = new ArrayList<>(); public final ArrayList<String> premios = new ArrayList<>();

    /** The sums of the four scenes. */
    static final class Datos {
        final int booms, huesos, rotos, tortazos, cristales, tumbados, giros, combo, gusto, claquetas, puntos, sandias, fuegos, curados, nieve; final float altura, aire, velocidad; final int variedad, boquetes, piezas; final long semilla;
        Datos(Toma[] t) {
            float[] s = new float[17]; float al = 0, ai = 0, ve = 0, co = 0; int cl = 0, pu = 0; long h = 7; String[] k = {"explosiones", "huesos", "rotos", "golpes", "cristales", "figurantes", "giros", "gusto", "roto:sandia", "boquetes", "piezas", "incendio", "curados", "roto:muneco", "alud", "hielo", "presa"};
            for (Toma x : t) { for (int i = 0; i < k.length; i++) s[i] += x.dato(k[i]); al = Math.max(al, x.dato("altura")); ai = Math.max(ai, x.dato("aire")); ve = Math.max(ve, x.dato("velocidad")); co = Math.max(co, x.dato("combo")); cl += x.claquetas; pu += x.puntos; h = h * 31 + x.puntos * 7L + x.esc.hashCode(); }
            booms = (int) s[0]; huesos = (int) s[1]; rotos = (int) s[2]; tortazos = (int) s[3]; cristales = (int) s[4]; tumbados = (int) s[5]; giros = (int) s[6]; gusto = (int) s[7]; sandias = (int) s[8]; boquetes = (int) s[9]; piezas = (int) s[10]; fuegos = (int) s[11]; curados = (int) s[12]; nieve = (int) (s[13] + s[14] + s[15] + s[16]); altura = al; aire = ai; velocidad = ve; combo = (int) co; claquetas = cl; puntos = pu; semilla = h;
            int v = 0; for (boolean b : new boolean[]{booms > 0, huesos > 0, rotos > 3, tortazos > 2, cristales > 0, tumbados > 0, giros > 0, altura > 6, velocidad > 30, combo > 4, boquetes > 1, piezas > 1, fuegos > 2}) if (b) v++; variedad = Math.min(10, v);
        }
        /** From 0 to 1: slates, points, variety and what the director wanted to see. */
        float calidad() { return .42f * claquetas / 12f + .26f * sat(puntos, 14000) + .17f * variedad / 10f + .15f * sat(gusto, 8); }
    }
    private static float sat(float x, float k) { return 1 - (float) Math.exp(-x / k); }

    // ------------------------------------------------------------------------------------ the marks ----

    /** Everything the press has to say. The same film always gets the same marks. */
    static Estreno juzga(Peliculas.Pelicula p, Toma[] t, String titulo, String director, String actor) {
        Estreno e = new Estreno(); e.peli = p.id; e.titulo = titulo; e.director = director; e.actor = actor; Datos d = new Datos(t); Directores.Director di = Directores.dame(director); Random r = new Random(d.semilla * 31 + director.hashCode()); float q = d.calidad();
        e.votos = 46 + r.nextInt(150) + d.puntos / 400; int f = 0; float m = 0; for (int i = 0; i < e.votos; i++) { float n = q * 104 + (float) r.nextGaussian() * 13 - 1; if (n >= 55) f++; m += Math.max(0, Math.min(100, n)); }
        e.tomate = Math.round(100f * f / e.votos); e.critica = Math.max(4, Math.min(99, Math.round(m / e.votos + r.nextInt(7) - 3))); e.publico = Math.max(9, Math.min(99, Math.round(30 + 62 * sat(d.booms * 1.3f + d.tortazos * .5f + d.rotos * .16f + d.altura * .30f + d.huesos * .5f + d.tumbados * .5f, 15) + 8 * q + r.nextInt(5) - 2))); e.claquetas = d.claquetas;
        e.taquilla = (int) (d.puntos * 137L * (.6f + e.publico / 100f) * (.7f + e.tomate / 160f)) / 1000 * 1000 + r.nextInt(1000);
        Medio[] ms = MEDIOS.clone(); ArrayList<Medio> l = new ArrayList<>(); Collections.addAll(l, ms); Medio abuela = l.remove(l.size() - 1); if (d.fuegos == 0) for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).nombre.equals("El Extintor")) l.remove(i); if (d.curados == 0) for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).nombre.equals("Ultratumba Hoy")) l.remove(i); if (d.nieve == 0) for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).nombre.equals("El Parte de Nieve")) l.remove(i);        // no fire, nothing to say
        Collections.shuffle(l, r); for (int i = 5; i < l.size(); i++) if (l.get(i).nombre.equals("Ultratumba Hoy") || l.get(i).nombre.equals("El Parte de Nieve")) Collections.swap(l, i, r.nextInt(3));          // these two never miss what is theirs
        l = new ArrayList<>(l.subList(0, 5)); l.add(r.nextInt(5), abuela);
        for (Medio x : l) { Resena s = new Resena(); s.medio = x.nombre.replace("%n", actor); s.firma = x.firma; s.nota = x == abuela ? 100 : Math.max(3, Math.min(100, Math.round(q * 70 + 34 * x.gusta(d, di) - 4 + r.nextInt(9)))); String[] c = x.textos[s.nota >= 75 ? 0 : (s.nota >= 45 ? 1 : 2)]; s.texto = rellena(c[r.nextInt(c.length)], d, e); e.resenas.add(s); }
        e.consenso = consenso(d, e, r); e.dice = di.estreno[e.tomate >= 75 ? 2 : (e.tomate >= 45 ? 1 : 0)].replace("%n", actor);
        if (e.tomate == 100) e.premios.add("Tomate Perfecto"); if (d.huesos >= 14) e.premios.add("Escayola de Oro"); if (d.booms >= 12) e.premios.add("Cerilla de Plata"); if (d.altura >= 22) e.premios.add("Ascensor de Bronce"); if (d.cristales >= 8) e.premios.add("Escoba de Cristal"); if (d.tortazos >= 20) e.premios.add("Guante de Terciopelo"); if (d.giros >= 10) e.premios.add("Peonza Dorada"); if (d.boquetes >= 12) e.premios.add("Tabique de Plata"); if (d.piezas >= 8) e.premios.add("Guardabarros de Oro"); if (d.fuegos >= 12) e.premios.add("Extintor Derretido"); if (e.tomate < 25) e.premios.add("Berenjena de Hojalata"); while (e.premios.size() > 3) e.premios.remove(e.premios.size() - 1); return e;
    }
    private static String consenso(Datos d, Estreno e, Random r) {
        String que = d.booms >= 10 ? "sus {e}" : (d.huesos >= 9 ? "sus {h}" : (d.altura >= 15 ? "una caída de {a}" : (d.tortazos >= 14 ? "sus {g}" : (d.rotos >= 20 ? "sus {r}" : "las ganas de %n"))));
        String[] b = {"«%t» no tiene argumento, pero tiene " + que + ", y con eso sobra.", "Una fiesta de escayola: " + que + " justifican la entrada, las palomitas y el fisio.", "%d y %n se caen con estilo durante cuatro escenas, y el público se levanta en todas."}, m = {"Simpática a ratos, «%t» vive de " + que + ". El resto del tiempo busca el suelo.", "Hay una buena película debajo de los escombros. Con " + que + " casi se ve.", "Ni un desastre ni una joya: un esguince."}, n = {"«%t» promete un trastazo y entrega un tropiezo.", "Ni " + que + " salvan una película que se cae sola.", "Lo mejor es el cartel."};
        String[] c = e.tomate >= 60 ? b : (e.tomate >= 35 ? m : n); String s = rellena(c[r.nextInt(c.length)], d, e); if (s.contains("una caída de")) s = s.replace("justifican", "justifica").replace("salvan una", "salva una"); return s;
    }
    private static String cuantos(int n, String cero, String uno, String varios) { return n == 0 ? cero : (n == 1 ? uno : Hud.miles(n) + " " + varios); }
    static String metros(float h) { return h < 10 ? (int) h + "," + (int) (h * 10) % 10 + " metros" : (int) h + " metros"; }
    static String rellena(String s, Datos d, Estreno e) {
        s = s.replace("%t", e.titulo).replace("%n", e.actor).replace("%d", Directores.dame(e.director).nombre);
        s = (s.startsWith("{") ? "\1" : "") + s.replace(". {", ". \1{").replace("¡{", "¡\1{");      // \1: a sentence starts here
        s = s.replace("{z}", cuantos(d.curados, "cero zombis curados", "un zombi curado", "zombis curados")).replace("{i}", cuantos(d.fuegos, "cero focos de fuego", "un foco de fuego", "focos de fuego")).replace("{e}", cuantos(d.booms, "cero explosiones", "una explosión", "explosiones")).replace("{h}", cuantos(d.huesos, "cero huesos rotos", "un hueso roto", "huesos rotos")).replace("{r}", cuantos(d.rotos, "cero destrozos", "un destrozo", "destrozos")).replace("{g}", cuantos(d.tortazos, "cero tortazos", "un tortazo", "tortazos")).replace("{c}", cuantos(d.cristales, "cero cristales rotos", "un cristal roto", "cristales rotos")).replace("{f}", cuantos(d.tumbados, "ningún figurante", "un figurante", "figurantes")).replace("{v}", cuantos(d.giros, "cero volteretas", "una voltereta", "volteretas")).replace("{a}", metros(d.altura)).replace("{x}", "x" + Math.max(1, d.combo)).replace("{k}", (int) d.velocidad + " km/h").replace("{b}", cuantos(d.boquetes, "cero boquetes", "un boquete", "boquetes")).replace("{p}", cuantos(d.piezas, "ninguna pieza", "una pieza", "piezas")).replace("{s}", cuantos(d.sandias, "ninguna sandía", "una sandía", "sandías"));
        for (int i = s.indexOf('\1'); i >= 0; i = s.indexOf('\1')) s = s.substring(0, i) + may(s.substring(i + 1)); return s;
    }

    /** A paper with its critic: what they look for and what they write when they like it, more or less, or not at all. */
    private abstract static class Medio { final String nombre, firma; final String[][] textos; Medio(String n, String f, String[]... t) { nombre = n; firma = f; textos = t; } abstract float gusta(Datos d, Directores.Director di); }
    private static String[] s(String... x) { return x; }
    private static final Medio[] MEDIOS = {
        new Medio("El Butacón Cojo", "Aurelio Pestaña",
            s("He visto a %n caer de {a} y, por primera vez en treinta años, he soltado el paraguas. Obra mayor.", "%d entiende algo que el cine había olvidado: el suelo también actúa.", "Clavé las uñas en la butaca. La butaca ha pedido el alta. Magnífica."), s("Correcta. Se cae con oficio, pero le falta un segundo acto. Y un primero.", "%n pone el cuerpo; el guion, no tanto. Se deja ver con las gafas en la frente."), s("Dos horas de mi vida. Bueno, dos minutos. Los quiero igual.", "En mis tiempos la gente se caía por algo.")) { @Override float gusta(Datos d, Directores.Director di) { return .5f * d.claquetas / 12f + .5f * sat(d.gusto, 6); } },
        new Medio("Palomitas Frías", "Nuria Crujiente",
            s("¡{e}! ¡Las he contado! ¡Se me han hecho las palomitas solas!", "Combo de {x} y yo de pie en la butaca. El señor de detrás, también. ¡Diez cubos!", "Tiene ruido, tiene humo y tiene a %n. ¿Qué más quieres?"), s("Mola, pero con {e} me dio tiempo a ir al baño. Y volver. Y volver a ir.", "Entretenida. He mirado el móvil solo tres veces."), s("Mis palomitas tenían más tensión. Y estaban frías.", "{e}. En toda la película. Quiero hablar con el encargado.")) { @Override float gusta(Datos d, Directores.Director di) { return .6f * sat(d.booms, 6) + .4f * sat(d.combo, 7); } },
        new Medio("Cine y Escayola", "Dr. Tibio Peroné",
            s("{h} en cuatro escenas. Como médico, me preocupa. Como espectador, quiero la segunda parte.", "Fracturas creíbles, crujido limpio y ninguna queja. %n es el sueño de cualquier traumatólogo."), s("Alguna torcedura interesante, pero echo de menos un buen fémur.", "{h}. Se puede recetar, con comida."), s("He visto más lesiones en una partida de dominó.", "Paciente sano. Película enferma.")) { @Override float gusta(Datos d, Directores.Director di) { return sat(d.huesos, 6); } },
        new Medio("La Gaceta del Porrazo", "K. O. Martínez",
            s("{g} repartidos con cariño. Gana la película por K. O. en el primer asalto.", "%n pega como quien firma autógrafos: a todos y sin mirar. ¡Campana!"), s("Gana a los puntos. Con {g} no se tumba a este jurado.", "Buena guardia, buen juego de pies, poca pegada."), s("Tira la toalla antes que el rival. {g}: tongo.", "He visto abrazos más violentos.")) { @Override float gusta(Datos d, Directores.Director di) { return sat(d.tortazos + d.tumbados, 12); } },
        new Medio("Radio Bostezo", "Casimiro Cabezada",
            s("No me he dormido. Repito, para los que nos siguen desde hace años: NO me he dormido.", "Cuando %n salió volando se me abrió un ojo. Luego el otro. Histórico."), s("Me desperté en la caída de {a}. Bonita. Buenas noches.", "Cabezada corta. Le doy media almohada."), s("Zzz.", "Recomendada para el insomnio, la digestión y los viajes largos.")) { @Override float gusta(Datos d, Directores.Director di) { return .5f * sat(d.aire, 3) + .5f * sat(d.altura, 14); } },
        new Medio("Revista Plano Holandés", "Sibila Bruma",
            s("¿Y si la que cae es la cámara? %d no lo pregunta: lo empuja por la ventana. Imprescindible.", "{v}. Cada una, una tesis. He salido del cine del revés.", "Entre {a} de aire y el suelo cabe todo el siglo."), s("Hay una idea. Está debajo de {r}, pero está.", "Interesante cuando calla. Calla poco."), s("Convencional. El golpe llega siempre desde arriba, como el poder.", "Demasiado argumento. Y no tiene.")) { @Override float gusta(Datos d, Directores.Director di) { return .4f * sat(d.giros, 4) + .3f * sat(d.altura, 16) + (di.id.equals("greta") || di.id.equals("simon") ? .3f : .05f); } },
        new Medio("Diario de Figurantes", "Extra n.º 14",
            s("Salgo en el minuto dos, volando de espaldas. Mejor papel de mi carrera. Mi madre ha llorado.", "Nos tiraron por los aires ({f}) y nos dieron bocadillo. Cine con valores."), s("Se me ve el codo. Un codo digno. La película, normal.", "Buen ambiente, buen bocadillo, poco vuelo."), s("Me tuvieron ocho horas de pie para salir desenfocado.", "Ni un atropello en condiciones. Así no se construye una carrera.")) { @Override float gusta(Datos d, Directores.Director di) { return sat(d.tumbados + d.tortazos * .3f, 5); } },
        new Medio("Muebles y Ruinas", "Loli Taladro",
            s("{r} y {c}. He llorado por cada bisagra. Cinco destornilladores.", "Por fin una película que se atreve a tocar la madera. Con la cabeza."), s("Buen trato al pino, poca atención al roble. {r}: se queda corta.", "Rompe con ganas, pero nadie barre."), s("{r}. En mi casa se rompe más un martes.", "Los muebles salen ilesos y, sinceramente, son los que mejor actúan.")) { @Override float gusta(Datos d, Directores.Director di) { return .7f * sat(d.rotos, 16) + .3f * sat(d.cristales, 4); } },
        new Medio("Tabiques de Hoy", "Pladur Pérez, arquitecto",
            s("{b}. El primer director que entiende que una pared es solo una puerta con dudas.", "La silueta de %n en la madera es el mejor grabado del año. Me la llevo al museo."), s("{b}: correcto, pero los muros de carga siguen ahí. Se nota el miedo.", "Buen uso del adobe. El tejado, desaprovechado."), s("{b}. He salido del cine con ganas de derribar algo yo mismo.", "Todas las casas siguen en pie. ¿Para eso las construyen?")) { @Override float gusta(Datos d, Directores.Director di) { return .85f * sat(d.boquetes, 6) + .15f * sat(d.booms, 6); } },
        new Medio("Chapa y Drama", "Biela Montero",
            s("{p} por el aire y ni un seguro a la vista. Emocionante hasta el parachoques.", "Un capó que se abre así dice más que cualquier diálogo."), s("{k} de velocidad y poca abolladura. Le falta calle.", "El coche actúa bien. El freno, sobreactuado."), s("{p} arrancadas. Mi cuñado hace más aparcando.", "Los coches acaban la película como entraron: aburridos.")) { @Override float gusta(Datos d, Directores.Director di) { return .75f * sat(d.piezas, 5) + .25f * sat(d.velocidad, 60); } },
        new Medio("El Extintor", "Brasa Calatrava, bombera",
            s("{i} en cuatro escenas. He aplaudido con los guantes puestos.", "Por fin alguien rueda el fuego como es: caprichoso, hambriento y con muy mala puntería.", "Empieza en una pared y acaba en el tejado. Eso es una estructura en tres actos."), s("{i}. Calienta, pero no llega a quemar.", "Buen humo. Le falta casa."), s("{i}. He visto más peligro en una tostadora.", "Todo en regla: ni una llama, ni una salida bloqueada, ni una emoción.")) { @Override float gusta(Datos d, Directores.Director di) { return .85f * sat(d.fuegos, 5) + .15f * sat(d.booms, 6); } },
        new Medio("Ultratumba Hoy", "Críspulo Fiambre, difunto",
            s("{z} a tortazo limpio. Los que seguimos muertos hemos aplaudido con lo que nos queda.", "Por fin un zombi con matices: gruñe, tropieza y saluda a su madre. Me he levantado para verlo.", "%n reparte vida a mano abierta. No me emocionaba así desde que respiraba."), s("{z}. Bien, pero en mi panteón somos cuarenta.", "Buen gruñido, regular arrastre de pies. Yo lo haría gratis."), s("{z}. Para esto no me desentierren.", "Poca cera, poca tierra y ningún respeto por el horario.")) { @Override float gusta(Datos d, Directores.Director di) { return sat(d.curados, 8); } },
        new Medio("El Parte de Nieve", "Blanca Ventisca",
            s("Nieve en polvo, hielo quebradizo y %n en caída libre. Se recomienda no salir de casa sin verla.", "Mañana, alud. Pasado, otro. El viernes repiten. Y yo, en primera fila."), s("Cotas bajas de emoción con claros de tortazo.", "Buen hielo. Al muñeco de nieve le faltaba una frase."), s("Tiempo estable. Demasiado estable.", "Se me ha derretido el interés.")) { @Override float gusta(Datos d, Directores.Director di) { return sat(d.nieve, 14); } },
        // always the last one: she is always in
        new Medio("La abuela de %n", "su abuela, 84 años",
            s("Qué delgado te veo. La película, la mejor de la historia. Ponte una rebeca.", "He ido once veces. Al señor de la taquilla ya le he enseñado tus fotos del colegio.", "Se cae preciosísimo. Lo ha sacado de su abuelo, que en paz se tropiece.", "Muy bonita. Lo de las bombas no lo he entendido, pero qué guapo sales.")) { @Override float gusta(Datos d, Directores.Director di) { return 1; } },
    };

    // ------------------------------------------------------------------------------------ the name ----

    /** Names that would suit the film, starting with those that speak of what happened in it. */
    static ArrayList<String> titulos(Peliculas.Pelicula p, Toma[] t, String director, String actor) {
        Datos d = new Datos(t); ArrayList<String> a = new ArrayList<>(), b = new ArrayList<>(); String n = actor;
        if (d.huesos >= 3 && d.huesos <= 30) a.add(may(letras(d.huesos)) + " huesos y un destino"); if (d.booms >= 4) a.add("Dinamita para " + n); if (d.altura >= 9) a.add(may(letras((int) d.altura)) + " metros de soledad"); if (d.tortazos >= 8) a.add("Por " + letras(Math.min(30, d.tortazos)) + " tortazos más"); if (d.cristales >= 4) a.add("Techo de cristal, suelo de " + n); if (d.fuegos >= 5) a.add("Lo que " + n + " se llevó por delante, ardiendo"); if (d.sandias >= 2) a.add("El silencio de las sandías"); if (d.velocidad >= 70) a.add("A " + (int) d.velocidad + " y sin frenos");
        switch (director) { case "greta": b.add("El peso de la acera"); b.add("Caer es un verbo"); break; case "bruno": b.add("Explosión total"); b.add("¡Bum! La película"); break; case "simon": b.add("Un accidente perfectamente centrado"); b.add("La familia " + n); break; case "rita": b.add("Puño, puño, patada"); b.add("El último tortazo"); break; case "paco": b.add("El ataque de los muebles asesinos"); b.add(n + " contra el garaje"); break; default: b.add("Más drama, " + n); b.add("La última toma"); }
        switch (p.id) {
            case "oeste": Collections.addAll(b, "Sin perdón ni colchón", "El bueno, el feo y el mueble", "Barranco abajo", "Un forastero con prisa", "La ley del balcón", "Solo ante el suelo"); break;
            case "neon": Collections.addAll(b, "Neones y moratones", "Noche de chapa y pintura", "Azotea 13", "Frenos de mentira", "La ciudad que se caía", "Curva peligrosa"); break;
            case "castillo": Collections.addAll(b, "Juego de porrones", "El caballero de la triste caída", "Foso y sin foto", "Almena va", "Catapulta de amor", "La espada y el esguince"); break;
            case "luna": Collections.addAll(b, "Un pequeño tropiezo para el hombre", "Gravedad opcional", "2001 golpes", "Marcianos, a dormir", "La cara oculta del trastazo", "Houston, me he caído"); break;
            case "tiesos": Collections.addAll(b, "Tiesos de cuello", "Zombis al punto", "El que se levanta tarde", "Mordisco fácil", "No es mi tumba, es la suya", "La cena de los tiesos"); break;
            case "nieve": Collections.addAll(b, "Frío, frío, escayola", "Cumbres resbaladizas", "Solo para tus moratones", "El espía que se resbaló", "Bola va", "Avalancha de chichones"); break;
            default: Collections.addAll(b, "Pólvora, ron y tiritas", "El tesoro de la escayola", "Hombre por la borda. Otra vez.", "La isla del coco en la cabeza", "Viento en popa, tablón en la cara", "Pata de palo y brazo también"); }
        for (Peliculas.Pelicula q : Peliculas.TODAS) { Estreno e = q == p ? null : lee(q.id); if (e != null) for (int i = a.size() - 1; i >= 0; i--) if (cola(a.get(i)).equals(cola(e.titulo))) a.remove(i); }      // no two films with the same joke
        Random r = new Random(d.semilla); Collections.shuffle(a, r); Collections.shuffle(b, r); ArrayList<String> o = new ArrayList<>(); int i = 0, k = 0; if (r.nextBoolean()) o.add(b.get(k++)); while (i < a.size() || k < b.size()) { if (i < a.size()) o.add(a.get(i++)); if (k < b.size()) o.add(b.get(k++)); } o.add(p.titulo); return o;
    }
    /** The last two words of a title. */
    private static String cola(String s) { String[] w = s.toLowerCase(Locale.ROOT).split(" "); return w.length < 2 ? s : w[w.length - 2] + " " + w[w.length - 1]; }
    static String may(String s) { return Character.toUpperCase(s.charAt(0)) + s.substring(1); }
    static String letras(int n) { String[] u = {"cero", "un", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez", "once", "doce", "trece", "catorce", "quince", "dieciséis", "diecisiete", "dieciocho", "diecinueve", "veinte", "veintiún", "veintidós", "veintitrés", "veinticuatro", "veinticinco", "veintiséis", "veintisiete", "veintiocho", "veintinueve", "treinta"}; return n >= 0 && n <= 30 ? u[n] : String.valueOf(n); }

    // ------------------------------------------------------------------------------------- on disk ----

    private static File f(String peli) { return new File(Toma.carpeta(), "peli_" + peli + ".txt"); }
    public static File cartel(String peli) { return new File(Toma.carpeta(), "peli_" + peli + ".png"); }
    void guarda() throws IOException {
        Properties p = new Properties(); p.setProperty("titulo", titulo); p.setProperty("director", director); p.setProperty("actor", actor); p.setProperty("consenso", consenso); p.setProperty("dice", dice); int[] v = {tomate, critica, publico, votos, taquilla, claquetas, foto, estilo}; for (int i = 0; i < v.length; i++) p.setProperty("n" + i, "" + v[i]); for (int i = 0; i < premios.size(); i++) p.setProperty("p" + i, premios.get(i));
        for (int i = 0; i < resenas.size(); i++) { Resena r = resenas.get(i); p.setProperty("r" + i, r.nota + "\n" + r.medio + "\n" + r.firma + "\n" + r.texto); } File a = f(peli), t = new File(a.getPath() + ".tmp"); a.getParentFile().mkdirs(); try (FileOutputStream o = new FileOutputStream(t)) { p.store(o, "Trastazo 2"); } if (!t.renameTo(a)) { a.delete(); if (!t.renameTo(a)) throw new IOException("no se puede escribir " + a); }
    }
    /** Null when the film has not been released or its file is damaged. */
    static Estreno lee(String peli) {
        File a = f(peli); if (!a.isFile()) return null; Properties p = new Properties(); try (FileInputStream in = new FileInputStream(a)) { p.load(in); } catch (IOException | IllegalArgumentException x) { return null; }
        try { Estreno e = new Estreno(); e.peli = peli; e.titulo = p.getProperty("titulo", "Sin título"); e.director = p.getProperty("director", "pilar"); e.actor = p.getProperty("actor", "Trasto"); e.consenso = p.getProperty("consenso", ""); e.dice = p.getProperty("dice", ""); int[] v = new int[8]; for (int i = 0; i < 8; i++) v[i] = Integer.parseInt(p.getProperty("n" + i, "0")); e.tomate = v[0]; e.critica = v[1]; e.publico = v[2]; e.votos = v[3]; e.taquilla = v[4]; e.claquetas = v[5]; e.foto = v[6]; e.estilo = v[7]; for (int i = 0; p.getProperty("p" + i) != null; i++) e.premios.add(p.getProperty("p" + i));
            for (int i = 0; p.getProperty("r" + i) != null; i++) { String[] q = p.getProperty("r" + i).split("\n", 4); if (q.length < 4) continue; Resena r = new Resena(); r.nota = Integer.parseInt(q[0]); r.medio = q[1]; r.firma = q[2]; r.texto = q[3]; e.resenas.add(r); } return e; } catch (NumberFormatException x) { return null; }
    }
    /** The four takes of the film as it was released; null if one is missing. */
    static Toma[] tomas(Peliculas.Pelicula p) { Toma[] t = new Toma[4]; for (int i = 0; i < 4; i++) if ((t[i] = Toma.abre(Toma.copia(p.id, i))) == null) return null; return t; }
    /** The four best takes that are in their cans now; null if one is missing. */
    static Toma[] latas(Peliculas.Pelicula p) { Toma[] t = new Toma[4]; for (int i = 0; i < 4; i++) if ((t[i] = Toma.abre(Toma.lata(p.escenas[i].id))) == null) { Toma.tira(Toma.lata(p.escenas[i].id)); return null; } return t; }
}
