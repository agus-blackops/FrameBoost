# Trastazo 2 — *Tú te caes. Ellos graban.*

Un juego nuevo en 3D para Android y PC. Eres **Trasto**, un especialista de cine: te tiran de balcones, te meten en
cañones, te suben a coches que atraviesan anuncios... y el equipo de rodaje lo graba todo. No continúa el Trastazo
anterior (una sala 2D en la que se colocan muñecos): cambia la vista, el protagonista, el objetivo y el motor. Es otra
aplicación y se instala al lado de la 1.2.

![Título](capturas/titulo.jpg)

| | |
|---|---|
| ![Balcón](capturas/balcon.jpg) | ![Anuncio](capturas/anuncio.jpg) |
| ![Castillo](capturas/castillo.jpg) | ![Luna](capturas/luna.jpg) |
| ![Piratas](capturas/pirata.jpg) | ![Plató libre](capturas/libre.jpg) |
| ![La mansión de los tiesos](capturas/tiesos.jpg) | ![Nieve a la fuga](capturas/nieve.jpg) |
| ![El valle, mundo abierto](capturas/valle.jpg) | ![Infección zombi](capturas/infeccion.jpg) |
| ![Vestuario](capturas/vestuario.jpg) | ![Directores](capturas/directores.jpg) |
| ![Estreno](capturas/estreno.jpg) | ![Reseñas](capturas/resenas.jpg) |

![Carteles de cinco películas](capturas/carteles.jpg)

> ⚠️ **Aviso:** la infección zombi del mundo abierto contiene **desmembramiento y gore** (sangre, carne y huesos). El juego avisa antes de
> entrar y deja jugarla sin gore. Las películas y el resto del juego no lo tienen.

## Descargar

* **Android 13 o superior:** [`publicar/Trastazo2-v2.6-Android.apk`](publicar/Trastazo2-v2.6-Android.apk) (OpenGL ES 3.0 o superior, pantalla horizontal).
* **Windows 10/11 (64 bits):** [`dist/Trastazo2-v2.6-Windows-64bits.zip`](dist/Trastazo2-v2.6-Windows-64bits.zip). Descomprime y abre `Trastazo2.exe`;
  lleva su propio Java, no hay que instalar nada. Necesita OpenGL 3.3.
* **Linux y macOS:** [`dist/Trastazo2-v2.6-Linux-Mac.zip`](dist/Trastazo2-v2.6-Linux-Mac.zip). Descomprime y abre `./trastazo2.sh`. Necesita Java 8 o
  superior ([adoptium.net](https://adoptium.net)) y OpenGL 3.3. También sirve en Windows con `Trastazo2.bat`.
* **Para publicarlo:** textos, portadas, vídeo y APK firmado en [`publicar/`](publicar/PUBLICAR.md).

## Novedades de la 2.6: gore en la infección zombi

* **Desmembramiento:** en la infección del valle, las patadas, los coches, las bombas y las caídas fuertes arrancan brazos, piernas y
  cabezas a los zombis. Cada miembro cae suelto, con su ropa, y se queda por el suelo un rato.
* **Sangre, carne y hueso:** chorros, charcos que crecen, muñones con el hueso fuera y manchas en la ropa de los zombis y en la tuya.
* **Siguen viniendo:** sin un brazo muerden igual; sin piernas se arrastran. Sin cabeza, se acabó.
* **Curar o rematar:** el antídoto los cura y los deja enteros. Un golpe que no arranca nada también cura. Si caen a trozos, no hay cura:
  cuentan como rematados y a la oleada siguiente llegan vecinos nuevos.
* **Aviso antes de entrar:** una pantalla dice lo que hay y deja elegir *con gore* o *sin gore*. La tarjeta del valle lleva la etiqueta
  puesta y en Ajustes hay un interruptor para el gore y otro para el aviso. Sin gore, la infección es la de la 2.5.
* **Solo ahí:** las siete películas, *Explorar* y los otros platós siguen como estaban. Ni a Trasto ni a los vecinos sanos se les cae nada.

<details><summary>⚠️ Ver la captura (contiene gore)</summary>

![Lo nuevo de la 2.6](capturas/novedades26-gore.jpg)

</details>

![El aviso](capturas/aviso.jpg)

## Novedades de la 2.5: infección zombi y niveles nuevos

* **El valle, un mundo abierto en el plató libre:** unos trescientos metros de lado con pueblo, urbanización, granja, bosque, hospital,
  gasolinera, cementerio, campamento de rodaje, río y lomas. Se recorre a pie o en coche, de día o de noche, con mapa en la esquina y casi
  noventa vecinos que van a lo suyo. Se rompe y arde como todo lo demás.
* **Infección zombi (de broma):** empieza en un punto del valle y se contagia a mordiscos. Los vecinos huyen, algunos se defienden y los
  mordidos se vuelven zombis al rato. Un buen golpe o una nube de antídoto los cura. Va por oleadas y guarda tu récord. Si te muerden
  demasiado, el zombi eres tú, hasta que se te pase.
* **Película nueva, *La noche de los tiesos*** (comedia de zombis): una mansión de dos plantas con torreón, cementerio, cripta e
  invernadero. Cuatro escenas.
* **Película nueva, *Nieve a la fuga*** (espías en la nieve): rampa de esquí, pueblo nevado, un lago helado que se abre a pedazos y un alud
  de bolas gigantes. Cuatro escenas. En total son ya siete películas, veintiocho escenas y ochenta y cuatro claquetas.
* **Nieve y hielo:** en el hielo se resbala, cuesta abajo se coge velocidad y la nieve blanda para el golpe.
* **Para el plató libre:** zombi, antídoto, lápida, buzón, muñeco, bola, bolón y montón de nieve, trineo, mayordomo, esquiador y espía.
* **Dos críticos nuevos** (inventados): uno que escribe desde el panteón y otra que da el parte de nieve.
* **Más ligero:** el motor busca con qué choca cada paso solo entre lo que hay cerca. En el valle, la física cuesta menos de la mitad.

![Lo nuevo de la 2.5](capturas/novedades25.jpg)

La partida, los trajes, las tomas y las películas de versiones anteriores siguen sirviendo.

## Novedades de la 2.4: motor Wallop 2.3

* **Fuego que se propaga:** la madera prende, el fuego sube, salta a lo que tiene al lado, ennegrece las paredes y se las come. Cuando
  ya no queda quien sujete el tejado, el tejado se cae. El agua lo apaga.
* **Gente en llamas (de mentira):** si Trasto o un figurante se acercan demasiado, echan a arder un rato y salen tiznados. Se apagan
  solos, rodando por el suelo o con agua.
* **Farol de aceite y cubo de agua:** uno se rompe y deja un charco ardiendo; el otro se vuelca y lo apaga. Están por los platós y en
  el plató libre.
* **Las tiendas de Neónida por dentro:** ocho locales con escaparate, muebles y estanterías. Se rompen los cristales, la fachada de
  ladrillo, las marquesinas y todas las ventanas de los pisos de arriba.
* **Murallas del castillo:** la pólvora les abre boquetes, y si un tramo se queda sin pie, se derrumba.
* **Postes y mástiles:** se parten por donde les das. Sin sus postes, el porche se cae; un mástil cae entero, con sus velas y su cofa.
* **Farolas y explosiones que dan sombra** en todas direcciones: cada fogonazo barre la calle con las sombras de lo que hay en medio.
* **Una crítica nueva:** una bombera, que solo va al cine si ha ardido algo.
* **Arreglado:** si Trasto caía lejos en el mar, se quedaba flotando un buen rato y cada ola le contaba otro chapuzón. Ahora sale a los
  tres segundos y cada caída cuenta una vez.

![Lo nuevo de la 2.4](capturas/incendio.jpg)

La partida, los trajes, las tomas y las películas de versiones anteriores siguen sirviendo.

## Novedades de la 2.3: motor Wallop 2.2

* **Roturas de verdad:** las paredes, los tejados, los balcones y los suelos de los andamios se rompen por donde les das. La
  madera se astilla, el adobe se desmorona, y lo que se queda sin apoyo se viene abajo: con unas cuantas bombas cae una casa.
* **Siluetas:** si Trasto (o cualquiera) sale volando contra una pared, la atraviesa y deja su forma en ella.
* **Objetos que se parten en sus piezas:** una mesa se rompe en dos con sus patas, un barril se abre en duelas.
* **Coches de chapa:** se abollan donde pega el golpe, se les abre el capó, pierden puertas, parachoques y ruedas, echan humo y,
  si insistes, arden y revientan. Las neveras, los bidones y el rover también se abollan.
* **Cada sitio suena a lo suyo:** eco en la iglesia y en el cañón, golpes apagados detrás de un muro o bajo el agua, y en la
  Luna solo se oye tu respiración, salvo dentro de la cúpula.
* **Plató libre:** dos paredes para poner donde quieras y atravesarlas. Dos críticos nuevos: un arquitecto y una de motor.
* **Arreglado:** nadie da un salto al empezar la escena (en la Luna eran más de dos metros).

![Lo nuevo de la 2.3](capturas/roturas.jpg)

## Novedades de la 2.2: motor Wallop 2

* **Personajes:** cabezas nuevas con pómulos, párpados que se cierran, boca que se abre, dedos que agarran, pelo con mechones,
  piel que deja pasar algo de luz y ropa con pliegues.
* **Animaciones:** el pie que pisa se queda en su sitio, el cuerpo se inclina al arrancar y al frenar, tropieza con lo que
  hay por el suelo, pisa bien los escalones y se levanta por fases (boca abajo o boca arriba). La gente te sigue con la mirada.
* **Luz rebotada:** el color del suelo, las paredes y los letreros tiñe lo que tienen cerca, y la cámara se adapta al entrar
  en sitios oscuros.
* **Humo, fuego y agua:** salen de una simulación de fluidos en 3D hecha antes y reciben la luz de la escena. El agua deja ver
  el fondo, refleja el decorado, hace espuma en la orilla y ondas donde cae algo.

![Antes y después](capturas/antes_despues.jpg)

La partida, los trajes, las tomas y las películas de la 2.1 siguen sirviendo, y las películas se ven con el motor nuevo.

## Novedades de la 2.1

* **Vestuario:** cuerpo, pelo, sombreros y cascos, gafas y barbas, capas y mochilas, doce trajes, colores, voz y el nombre
  que quieras. Varias piezas se ganan con claquetas, estrenos o buenas notas.
* **Seis directores** (todos inventados). Cada uno tiene sus frases, premia un tipo de trastazo con un +50 % y rueda la
  película a su manera: en blanco y negro, por capítulos, como una cinta de vídeo...
* **Estreno:** al rodar las cuatro escenas de una película se monta sola con lo mejor de tus tomas. Eliges el título (o lo
  escribes) y el cartel (varias fotos y cinco estilos).
* **Notas y reseñas:** *Rotten Trastazos*, *Metacríptico* y *Palomitómetro*, con críticas que hablan de lo que has hecho en
  tus tomas, premios y la opinión de quien dirige.
* **Cine:** la película se puede ver entera, con títulos, cortes, cámara lenta y créditos, y el cartel se guarda como imagen.
* La repetición de una escena solo cambia la toma guardada si es mejor, o si tú lo pides.

Las partidas de la 2.0 sirven, pero entonces no se guardaban las tomas: para estrenar una película hay que rodar sus
escenas otra vez. Las claquetas y los récords se conservan.

## Qué trae

* **Siete películas, veintiocho escenas, ochenta y cuatro claquetas:** *Duelo en Barranco Seco* (Oeste), *Persecución en Neónida*
  (acción nocturna), *El castillo del conde Ruina* (capa y espada), *Base Cero-G* (ciencia ficción, con poca gravedad),
  *La isla del Loro Cojo* (piratas), *La noche de los tiesos* (zombis) y *Nieve a la fuga* (espías en la nieve). Cada escena pide un objetivo principal y dos extras.
* **El botón TRASTAZO:** suelta el cuerpo y Trasto pasa a ser un muñeco con física. En el aire puede girar, encogerse y
  hacer volteretas.
* **Correr, saltar, trepar, pegar, coger y lanzar, conducir coches y un rover, dispararse con un cañón.**
* **Combos:** cuanto más variado es el destrozo, más sube el multiplicador (hasta x12).
* **Repetición a cámara lenta** con cámaras de cine, y **parte médico (de mentira)** con los huesos rotos.
* **Plató libre:** el valle (mundo abierto, con infección zombi o sin ella), los siete decorados sin guion y un catálogo de atrezo y
  figurantes, amables o enfadados.
* Partida guardada, ajustes de imagen, sonido y cámara, y sangre de mentira y gore que se pueden quitar.

## Controles

| | PC | Móvil |
|---|---|---|
| Moverse / conducir | WASD o flechas | palanca izquierda |
| Cámara | ratón | arrastrar por la derecha |
| Saltar, trepar | Espacio | botón Saltar |
| Trastazo / levantarse | Q | botón grande amarillo |
| Pegar o lanzar | clic izquierdo o J | puño |
| Coger y soltar | clic derecho o K | mano |
| Subir a coche o cañón | E | botón verde |
| Cámara lenta | Mayús | reloj |
| Terminar la escena | R | claqueta |
| Catálogo (plató libre) | Tab | caja |
| Pausa | Esc | pausa |

F11 pone la pantalla completa y F3 enseña los fotogramas por segundo. También hay soporte para mando tipo Xbox (sin probar
con uno real).

## Motor Wallop 2.3

Escrito para este juego, en Java, sin motores ni recursos de terceros (las letras Lilita One y Rubik son libres, licencia OFL).

| Parte | Qué hace |
|---|---|
| Física | cuerpos rígidos 3D (cápsulas y poliedros convexos), subpasos, juntas con límites y músculos, vehículos que pierden ruedas, paneles que se rompen por casillas con cálculo de apoyos, postes, fuego que se propaga por zonas, islas que se duermen |
| Gráficos | OpenGL ES 3 (Android) y OpenGL 3.3 (PC): materiales PBR, sombras en cascada, sombras de farolas y explosiones en todas direcciones, luz rebotada con una malla de sondas que se calcula en segundo plano, HDR, bloom, oclusión ambiental, agua con fondo, reflejos y espuma, humo y fuego simulados, cielo por código, manchas en el suelo |
| Animación | andar y correr calculados desde la pisada, inercia entre movimientos, pies que se adaptan al suelo, manos y caras; paso de animado a muñeco y vuelta |
| Sonido | mezclador propio con eco según las paredes, distancia, obstáculos y falta de aire, 65 efectos sintetizados y nueve músicas por secuenciador |

Texturas, personajes, carteles, icono, efectos y música se generan con los programas de `tools/` y `test/`.

## Compilar

```
bash build.sh          # APK: aapt, dx, zipalign y apksigner (paquetes de Ubuntu)
bash pc/build.sh       # zip de PC: JDK y LWJGL (tools/fetch-libs.sh lo descarga)
bash pc/windows.sh     # zip de Windows con Java incluido: jlink 21, mingw-w64 y zstd (después de pc/build.sh)
```

## Pruebas

```
bash test/run.sh FisicaTest      # física
bash test/retos.sh               # un robot juega las veintiocho escenas y comprueba que se pueden completar
bash test/run.sh Andar carpeta    # pasos y levantarse, y cuánto resbala el pie que pisa
bash test/run.sh Humos carpeta oeste 4 1.8 22 0 .1 14 explosion 2 .2 .6   # fotos de explosiones, fuego y agua
bash test/run.sh Mono 1 45       # un mono pulsa al azar durante 45 s: ni cierres, ni NaN, ni fugas
bash test/windows.sh carpeta     # abre el zip de Windows con Wine y juega con ratón y teclado
bash test/carteles.sh carpeta     # rueda, estrena, proyecta y puntúa las siete películas, cada una con un director
bash test/run.sh Menus carpeta 1280 720 ropa teclado directores parte   # fotos de las pantallas del estudio
bash test/run.sh Rotas oeste     # rollos de película cortados o dañados: se rechazan sin romper el juego (después de carteles.sh)
bash test/run.sh Oido            # nivel, silencios y saturación de cada sonido
bash test/run.sh Rompe carpeta montar silueta bomba derrumbe cosas repite coche golpes metal fuego tejado libre incendio llamas postes muralla tiendas cine sombras fogonazo   # fotos de todo lo que se rompe (JOPTS=-Dpc=true: con el OpenGL de PC)
bash test/run.sh Paneles carpeta # paredes rotas sueltas, por materiales
bash test/run.sh Peste reglas    # la infección cumple sus reglas; con un número, la deja correr esos segundos
bash test/run.sh Gore reglas 0 1 2 3 4 5 6 7   # el gore cumple sus reglas (contiene imágenes con «fotos» y «partida»)
bash test/run.sh Alud carpeta    # el alud: cuántos bolones llegan abajo
bash test/run.sh Perfil 8 valle peste   # en qué se va el tiempo de cada paso
bash test/run.sh Quietos         # nadie salta al empezar una escena
bash test/run.sh Sitios          # cómo suena cada sitio
bash test/ventana.sh carpeta     # abre la versión de PC empaquetada y juega con ratón y teclado reales
```

## El tráiler

`bash tools/trailer.sh carpeta` lo rehace entero en `publicar/Trastazo2-Trailer-v2.2.mp4` (la versión va en el nombre): un robot juega cada escena, `test/Trailer.java`
la vuelve a filmar desde los planos de `tools/trailer.txt`, `test/Banda.java` toca la música con los instrumentos del juego y
`tools/montaje.py` corta, rotula y mezcla. Antes hacen falta dos películas ya estrenadas en `build/trailer/buena` y `build/trailer/mala` (para las
reseñas) y los cinco carteles en `carpeta/carteles`: los hace `test/Rodaje.java` (la mala, con `-Dvago=1`). Los símbolos de itch.io y Game Jolt (`tools/marcas/`) vienen de Simple Icons (CC0) y son
marcas de sus propietarios.

`bash tools/shorts.sh carpeta` hace los cinco vídeos verticales de `publicar/shorts/`: filma los planos de `tools/shorts.txt` a 1080x1920 y
`tools/shorts.py` los corta al ritmo de la música del juego, los rotula y los mezcla. Los metros que salen en pantalla están medidos en el juego.

**Lo que no está probado:** jugar al valle en un móvil (es el sitio más grande y el que más pide). Tampoco un móvil de verdad y una tarjeta gráfica de verdad. Todo se ha comprobado con una GPU por
software (Mesa llvmpipe). La parte de Android que habla con OpenGL se ejecuta en las pruebas y da la misma imagen que la
de PC, pero los toques, el sonido, la velocidad y guardar el cartel en la galería de un teléfono están sin probar. Si la app falla al abrirse, enseña el
error con un botón para copiarlo. La versión de Windows solo se ha probado con Wine (menús, una escena, el vestuario, el cine y las reseñas), no en un Windows de verdad. En macOS no se ha abierto.
