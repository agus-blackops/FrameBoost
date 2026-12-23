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

## Descargar

* **Android 13 o superior:** [`dist/trastazo2.apk`](dist/trastazo2.apk) (OpenGL ES 3.0 o superior, pantalla horizontal).
* **Windows 10/11 (64 bits):** [`dist/trastazo2-windows.zip`](dist/trastazo2-windows.zip). Descomprime y abre `Trastazo2.exe`;
  lleva su propio Java, no hay que instalar nada. Necesita OpenGL 3.3.
* **Linux y macOS:** [`dist/trastazo2-pc.zip`](dist/trastazo2-pc.zip). Descomprime y abre `./trastazo2.sh`. Necesita Java 8 o
  superior ([adoptium.net](https://adoptium.net)) y OpenGL 3.3. También sirve en Windows con `Trastazo2.bat`.
* **Para publicarlo:** textos, portadas, vídeo y APK firmado en [`publicar/`](publicar/PUBLICAR.md).

## Qué trae

* **Cinco películas, veinte escenas, sesenta claquetas:** *Duelo en Barranco Seco* (Oeste), *Persecución en Neónida*
  (acción nocturna), *El castillo del conde Ruina* (capa y espada), *Base Cero-G* (ciencia ficción, con poca gravedad) y
  *La isla del Loro Cojo* (piratas). Cada escena pide un objetivo principal y dos extras.
* **El botón TRASTAZO:** suelta el cuerpo y Trasto pasa a ser un muñeco con física. En el aire puede girar, encogerse y
  hacer volteretas.
* **Correr, saltar, trepar, pegar, coger y lanzar, conducir coches y un rover, dispararse con un cañón.**
* **Combos:** cuanto más variado es el destrozo, más sube el multiplicador (hasta x12).
* **Repetición a cámara lenta** con cámaras de cine, y **parte médico (de mentira)** con los huesos rotos.
* **Plató libre:** los cinco decorados sin guion y un catálogo de atrezo y figurantes, amables o enfadados.
* Partida guardada, ajustes de imagen, sonido y cámara, y sangre de mentira que se puede quitar.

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

## Motor Wallop

Escrito para este juego, en Java, sin motores ni recursos de terceros (las letras Lilita One y Rubik son libres, licencia OFL).

| Parte | Qué hace |
|---|---|
| Física | cuerpos rígidos 3D (cápsulas y poliedros convexos), subpasos, juntas con límites y músculos, vehículos, cosas que se rompen, islas que se duermen |
| Gráficos | OpenGL ES 3 (Android) y OpenGL 3.3 (PC): materiales PBR, sombras en cascada, HDR, bloom, oclusión ambiental, agua, cielo por código, partículas, manchas en el suelo |
| Animación | poses y ciclos por código; paso de animado a muñeco y vuelta |
| Sonido | mezclador propio, 48 efectos sintetizados y seis músicas por secuenciador |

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
bash test/retos.sh               # un robot juega las veinte escenas y comprueba que se pueden completar
bash test/run.sh Mono 1 45       # un mono pulsa al azar durante 45 s: ni cierres, ni NaN, ni fugas
bash test/windows.sh carpeta     # abre el zip de Windows con Wine y juega con ratón y teclado
bash test/run.sh Oido            # nivel, silencios y saturación de cada sonido
bash test/ventana.sh carpeta     # abre la versión de PC empaquetada y juega con ratón y teclado reales
```

## El tráiler

`bash tools/trailer.sh carpeta` lo rehace entero en `publicar/trastazo2-trailer.mp4`: un robot juega cada escena, `test/Trailer.java`
la vuelve a filmar desde los planos de `tools/trailer.txt`, `test/Banda.java` toca la música con los instrumentos del juego y
`tools/montaje.py` corta, rotula y mezcla. Los símbolos de itch.io y Game Jolt (`tools/marcas/`) vienen de Simple Icons (CC0) y son
marcas de sus propietarios.

**Lo que no está probado:** un móvil de verdad y una tarjeta gráfica de verdad. Todo se ha comprobado con una GPU por
software (Mesa llvmpipe). La parte de Android que habla con OpenGL se ejecuta en las pruebas y da la misma imagen que la
de PC, pero los toques, el sonido y la velocidad en un teléfono están sin medir. Si la app falla al abrirse, enseña el
error con un botón para copiarlo. La versión de Windows solo se ha probado con Wine (menús, una escena y la repetición), no en un Windows de verdad. En macOS no se ha abierto.
