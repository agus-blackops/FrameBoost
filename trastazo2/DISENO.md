# Trastazo 2 — diseño

**Qué es.** Un juego nuevo en 3D. Eres **Trasto**, un especialista de cine. Cada película es un plató distinto y cada
escena te pide un accidente espectacular. Al acabar se ve la **repetición** a cámara lenta, con cámaras de cine.
No es una continuación jugable de Trastazo 1 (sala 2D en la que se colocan muñecos con el dedo): cambia la vista, el
protagonista, el objetivo, el aspecto y el motor. Es otra app y se instala al lado.

**Pedido por el usuario:** Trastazo 2, mucho mejor, con motor propio, original y que no sea como Trastazo.
Todo lo demás de este documento son decisiones de quien lo construye.

## Cómo se juega

* **Tercera persona.** Correr, saltar, rodar, agarrar y lanzar cosas, pegar, conducir, meterse en un cañón.
* **El botón TRASTAZO** suelta el cuerpo: Trasto se convierte en un muñeco con física y se lleva por delante lo que haya.
  Al parar, se levanta.
* **Espectáculo:** altura, volteretas, cristales, explosiones, golpes a figurantes... dan puntos y se encadenan en combos.
* **Parte médico:** al final de cada escena, los huesos rotos (de mentira) multiplican la puntuación.
* **Escenas:** un objetivo principal y dos extras (tres claquetas). **Plató libre:** el mapa entero y un catálogo de atrezo.

## El estudio (2.1)

**Pedido por el usuario:** personalizar al personaje, directores y, al terminar el rodaje, notas al estilo de Rotten Tomatoes
y Metacritic, ver la película, las reseñas, el nombre y el cartel.

* **Tomas.** Al decir «corten» se guarda en una lata (`tomas/<escena>.toma`) lo mejor de la escena: movimientos de personas y
  objetos, destrozos y efectos, no vídeo. Ocupa unos cientos de KB y se vuelve a filmar con cualquier cámara.
* **Montaje.** `Proyector` corta las cuatro latas según el estilo de quien dirige: cámaras, ritmo, color, rótulos y créditos.
  Si un decorado tapa a Trasto, corta a otra cámara.
* **Cartel.** `Afiche` busca los mejores momentos de las tomas y la cámara que mejor enseña la cara; hay cinco estilos.
* **Notas.** `Estreno` puntúa con lo que ha pasado en las tomas (caídas, explosiones, destrozos, variedad, claquetas y gustos de
  quien dirige). Los medios, críticos y directores son inventados. *Rotten Trastazos* y *Metacríptico* son parodias: no se usan
  los nombres ni los logotipos reales. Se cambian en las constantes de `Estreno.java`.

## Wallop 2 (2.2)

**Pedido por el usuario:** una segunda versión del motor. Se acordaron cuatro bloques: personajes, animaciones, luz rebotada, y humo,
fuego y agua con más volumen. No busca parecer una película real: los muñecos tienen que seguir teniendo gracia.

* **Personajes** (`tools/personajes.py`). Esculpidos por código, cada uno con una versión sencilla para cuando está lejos. Dedos,
  párpados, boca y pliegues salen de los huesos y del gesto al dibujar, así que las tomas de la 2.1 siguen sirviendo.
* **Andar** (`Gestos.andar`). La zancada sale de la velocidad: el pie que pisa va hacia atrás justo a la velocidad del cuerpo y
  las piernas se doblan para llegar a él. `Actor.anima` funde los movimientos con muelles y `pies` los ajusta al suelo de verdad.
  Todo esto es solo lo que se ve: el control y la física del jugador son los de antes.
* **Luz rebotada** (`Rebote`). 60 × 12 × 60 sondas alrededor de la cámara; otro hilo lanza rayos contra una copia sencilla del
  decorado y el resultado se lee en tres texturas 3D.
* **Humo, fuego y agua** (`tools/fluidos.py`). Una simulación 3D se hornea en una lámina con 256 fotogramas que guarda hacia
  dónde mira cada punto, el calor y la opacidad, y así cada nube coge el sol, las sombras y las farolas de donde está. El agua lee
  la profundidad de la escena para el color, la orilla y la refracción; en calidad alta también refleja lo que se ve.
* **Medido** (pantalla de 1280 × 720 dibujada por software, `test/Coste.java`; en una tarjeta gráfica las proporciones cambian): cada
  cuadro cuesta un 20 % más que en la 2.1 en calidad alta y un 9 % más en la baja. El pie apoyado resbala .09 m/s andando y .38
  corriendo; en la 2.1, 1.75 y 6.7 (`test/Andar.java`).
* **El azar de lo que solo se ve o se oye va aparte** (`Plato.AZV`): cambiar un efecto ya no cambia lo que pasa en la escena. Al
  separarlo se vio que el robot de `test/retos.sh` dependía de una tirada concreta: con otras, a la 2.1 también se le resistían
  escenas. Ahora repite cada escena hasta 24 tomas con tiradas distintas; las sesenta claquetas salen.

## Wallop 2.2 (Trastazo 2.3)

**Pedido por el usuario:** roturas por donde das el golpe, coches que se abollan y pierden piezas, sonido según el sitio y el
arreglo del saltito al empezar cada escena.

* **Paneles** (`wallop.phys.Panel`, `MallaPanel`). Una pared es una lámina de casillas de unos 11 cm. Un golpe quita las que caen
  dentro de una forma (redonda, de coche o de persona) y mueve las esquinas del borde hasta donde pasa la forma, así que no se ve
  la rejilla. La madera se parte por tablas y saca astillas en el sentido de la veta.
* **Apoyos** (`Roturas.apoyos`). Al montar el plató se apunta qué casillas tocan algo firme y qué paneles se tocan. Después de cada
  rotura se agrupa lo que queda: cada grupo necesita .115 m de apoyo por metro cuadrado (las casas enteras tienen .17 o más). Lo
  que no llega cae entero y se rompe al chocar. Los marcos, letreros y cristales caen con su pared.
* **Quién atraviesa.** La madera cede a 8,5 m/s y el adobe a 12; un tejado, a 4,5 más. Un coche necesita la mitad. Quien pasa pierde
  parte de la velocidad.
* **Chapa** (`Chapa`, `Carroceria`). Los paneles del coche son hojas con puntos; cada golpe son ocho números (un cuenco o un plano que
  aplasta). La caja que choca se acorta con la chapa. Las piezas tienen aguante propio: primero cuelgan y luego se van.
* **Mallas hechas al vuelo** (`Mesh` suelta, `Geo`). Se guardan como bytes y se dibujan cuando hacen falta; si no se ven en tres
  segundos, devuelven la memoria. Esos bytes van también en las tomas (versión 2 del formato). Las tomas de antes se ven con el
  decorado entero (`Plato.entero`).
* **Sonido del sitio** (`Eco`, `Sonido.entorno`). Catorce rayos desde la cámara miden lo cerca que están las paredes, de qué son y cuánto
  cielo hay. De ahí salen el eco, su duración y su brillo. Cada sonido llega tarde y apagado según la distancia y lo que haya en medio.
* **Medido** (sin tarjeta gráfica, `test/Coste.java`): un cuadro cuesta lo mismo que en la 2.2, dentro del ruido de la medida. Con cinco
  bombas seguidas, el paso de física sube a unos 5 ms en este equipo; en un móvil no se ha medido.

## Wallop 2.3 (Trastazo 2.4)

**Pedido por el usuario:** fuego que se propaga, más cosas que se rompen y sombras de farolas y explosiones. Quedan para después las
telas de verdad, las olas que empujan y la gente más lista.

* **Sombras en todas direcciones** (`Renderer.lamparas`, `Glsl.lampara`). Tres luces a la vez (una en calidad media, ninguna en baja)
  tienen un cubo de seis caras de profundidad en una sola lámina. Una luz más importante le quita el sitio a la que menos se nota; los
  fogonazos se redibujan al momento y las demás, por turnos. Las luces de fuego y explosiones viven en `Chispas`, así que también salen
  en las repeticiones y en las películas.
* **Fuego** (`Fuego`). Las paredes arden por zonas de medio metro. Una zona con calor 1 prende; mientras arde calienta a sus vecinas (más
  a la de arriba), a las paredes y cosas que alcanzan sus llamas y a la gente. Al consumirse se quita del panel, y el cálculo de apoyos
  de la 2.2 hace el resto: los tejados caen porque ya no hay pared. Hay un tope de zonas encendidas según la calidad de efectos. Sin aire
  (la Luna) o bajo el agua no hay fuego. El agua deja las cosas mojadas un rato.
* **Quemado** (`Panel.negro`). Cada casilla guarda lo negra que está y si le quedan brasas. Va con la forma de la pared, así que las
  tomas lo recuerdan; las latas anteriores se leen igual.
* **Postes** (`Plato.poste`, `Roturas.parte`). Un palo fijo que sujeta casillas de paneles. Al partirse, el pie se queda y el resto cae con
  todo lo que lleva. Un techo que pierde más de la mitad de sus postes se suelta también de la pared en la que se apoyaba.
* **Murallas.** Son paneles de 1,9 m de grueso en tramos de cinco metros. Cada tramo se sostiene solo: si pierde dos tercios de su pie, cae.
* **Puntos del fuego.** Lo que el fuego rompe por su cuenta vale menos y no alarga el combo (`Espectaculo.solo`); si no, un incendio daba
  puntos sin parar.
* **Medido** (sin tarjeta gráfica, `test/Coste.java`, contra la 2.3): en calidad alta un cuadro cuesta entre un 5 % y un 25 % más, según el
  plató, sobre todo por las sombras de las lámparas. En calidad baja, sin esas sombras, lo mismo en el castillo y el barco, y algo más en
  las calles de Neónida, que ahora tienen el interior de ocho tiendas. Los muebles que tapan los edificios no se dibujan (`Cosa.Sala`).
* **Tiendas** (`Platos.local`). El bajo de cada edificio de Neónida es hueco; el resto sigue siendo macizo.

## Trastazo 2.5: niveles nuevos, mundo abierto e infección zombi

**Pedido por el usuario:** «Agrega nuevos niveles y en plató libre haya una cosa de una infección zombi y es un open world».

* **El valle** (`Valle`). Suelo por código (lomas y cauce), nueve sitios con nombre y casas de paneles que se rompen y arden. Lo que queda
  lejos no se dibuja (`Plato.lejos`) y los rayos usan dos rejillas de cinco metros: una con lo fijo y otra con lo que se mueve
  (`World.cerca`). Con la segunda, el mismo resultado exacto cuesta menos de la mitad.
* **Infección** (`Infeccion`). Los vecinos son una lista de unos noventa. Solo los que están cerca de la cámara tienen cuerpo; el resto camina
  por un mapa de casillas de un metro y se dibuja con pocas piezas. Dos campos de distancias (hacia los sanos y hacia los zombis) guían a
  unos y a otros. Un mordisco incuba y al rato convierte. Se curan con un golpe fuerte o con la nube del antídoto: nadie muere.
* **Contagio de Trasto.** Una barra que sube con los mordiscos. Al llenarse, juega de zombi un rato y puede morder.
* **Tumbas** (`Infeccion.tumbas`). En *La noche de los tiesos* los zombis salen de la tierra; no hay oleadas.
* **Hielo y nieve** (`Cosa.NIEVE`, `Plato.resbala`). Con rozamiento menor de 0,2 el personaje conserva la velocidad y acelera cuesta abajo;
  por encima de 6,4 m/s se pone en postura de esquí. El lago son 49 placas que se rompen sueltas.
* **Alud** (`Platos2.nieve`). Trece bolones de 210 kg detrás de una presa de cuatro paneles: si cede uno, ceden todos.
* **Claquetas.** 84 en total; las películas nuevas se abren con 26 y 32.

## Trastazo 2.6: desmembramiento y gore en la infección

**Pedido por el usuario:** «Advierte que la infección zombi en mundo abierto tiene desmembramiento y gore y agrégale eso».

* **Dónde.** Solo en la infección del valle y solo a los zombis (`Plato.gore`). Ni películas, ni *Explorar*, ni vecinos sanos, ni Trasto,
  aunque esté convertido.
* **Cortar** (`Cortes`). El miembro se lleva sus cuerpos físicos (`Muneco.corta`) y sus triángulos (`Piel.trozo`); al dueño se le encogen
  esos huesos hasta la articulación. El sombreado reconoce un hueso encogido y pinta carne, así que muñones, sombras y repeticiones salen
  de los mismos datos que la pose.
* **Quién corta.** Patadas de Trasto (la mitad; tres de cada cuatro si el zombi está en el suelo), atropellos, bombas, objetos lanzados y
  caídas de verdad. Los puñetazos no, y una caída por un puñetazo o una patada tampoco: así sigue habiendo curas a trastazos.
* **Curar o rematar.** Fuera de combate y entero, se cura. Con algo de menos, rematado. El antídoto cura y recompone, salvo sin cabeza.
* **Topes** según la calidad: miembros, trozos y cuerpos. Lo viejo se encoge y desaparece antes de un minuto.
* **Aviso.** Pantalla `AVISO` antes de entrar, sin opción marcada de antemano; etiqueta en la tarjeta; dos interruptores en Ajustes. Quitar
  el gore a media partida limpia lo que hubiera y deja a todos enteros.

## Motor Wallop (Java, sin librerías de motor)

| Parte | Qué hace |
|---|---|
| Física | cuerpos rígidos 3D, cápsulas y poliedros convexos (SAT), solver de subpasos con restricciones blandas, juntas con límites y músculos, reposo por islas, vehículo |
| Gráficos | OpenGL ES 3.x (Android) / OpenGL 3.3 (PC): PBR, sombras en cascada, HDR, bloom, oclusión ambiental, cielo procedural, piel por huesos, partículas, marcas en el suelo |
| Animación | poses y ciclos por código, mezcla, paso de animado a muñeco y vuelta |
| Sonido | mezclador propio, efectos sintetizados y música por secuenciador |

El código del juego no toca Android ni LWJGL: solo ve `GL`, `Plataforma`, `Entrada` y `Mezcla.Salida`. Android y PC los implementan.
Los recursos (texturas, modelos de personajes, tipografías) se generan con `tools/` y se guardan en `assets/`.

## Límites

* Android 13+, OpenGL ES 3.0 como mínimo (usa lo de 3.2 si está). PC con Java 8+.
* Nada de marcas, personajes ni niveles de otros juegos.
* Se prueba con GPU por software; no hay móvil real en este entorno y hay que decirlo.
