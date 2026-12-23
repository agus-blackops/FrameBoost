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
