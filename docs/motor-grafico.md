# Motor gráfico de FrameBoost (`frameboost-engine`)

Un motor 3D básico con **tecnología propia**: no usa GPU, ni OpenGL, ni
Vulkan, ni librerías externas. Cada etapa, desde la transformación de
vértices hasta el píxel final, está escrita en este crate en Rust.

## Qué incluye

| Módulo | Qué hace |
|---|---|
| `math` | Vectores y matrices 4x4 (diestro, por columnas): `look_at`, `perspective`, rotaciones. |
| `mesh` | Mallas de triángulos indexadas y primitivas: cubo, plano y esfera. |
| `scene` | Cámara, materiales (difuso, brillante, tablero de ajedrez), luz solar, cielo y niebla. Cada objeto guarda su posición del cuadro anterior. |
| `raster` | **El rasterizador propio**, descrito abajo. |
| `ftx` | **FTX**: trazado de rayos básico (sombras y reflejos). |
| `pipeline` | El bucle de cuadros conectado al controlador de FrameBoost. |
| `image` | Mapeo de tonos, codificación sRGB y salida en PPM. |
| `demo` | Un mundo animado de prueba. |

## La tecnología del rasterizador

1. **Recorte contra el plano cercano** en espacio de recorte (Sutherland–Hodgman):
   la geometría detrás de la cámara se recorta en lugar de aparecer reflejada.
2. **Aritmética de punto fijo 24.8**: los vértices se ajustan a 1/256 de píxel
   y las funciones de borde se calculan con enteros exactos.
3. **Regla de relleno "top-left"**: dos triángulos que comparten un borde
   cubren cada píxel de ese borde exactamente una vez. Sin grietas ni píxeles
   dibujados dos veces (un test lo comprueba contando fragmentos).
4. **Descarte de caras traseras** (back-face culling).
5. **Interpolación con corrección de perspectiva** de todos los atributos.
6. **Buffer de profundidad lineal** (distancia real a la cámara), justo lo
   que pide `frameboost-core`.
7. **Vectores de movimiento por píxel**, tanto de la cámara como de cada
   objeto: cada vértice se transforma dos veces, con las matrices de este
   cuadro y las del anterior. Sin esto no se puede generar cuadros.
8. **Sombreado Blinn–Phong**, luz ambiental hemisférica, sol en el cielo y
   niebla exponencial.
9. **Iluminación diferida**: primero se decide qué superficie ve cada píxel y
   después se ilumina una sola vez por píxel. Así no se gastan rayos en
   píxeles que luego quedan tapados.

## FTX: trazado de rayos básico

FTX es **híbrido**, igual que el trazado de rayos en los juegos: el
rasterizador sigue decidiendo qué ve la cámara (es mucho más barato para eso)
y los rayos se usan solo para lo que el rasterizador no puede responder.

- **BVH propia** (jerarquía de volúmenes envolventes): se reconstruye en cada
  cuadro porque los objetos se mueven. Divide por la mediana en el eje más
  largo. Un test la compara con fuerza bruta en 2000 rayos aleatorios.
- **Intersección**: prueba de "slabs" para las cajas y Möller–Trumbore para
  los triángulos.
- **Sombras duras**: un rayo de sombra hacia el sol por cada píxel iluminado.
- **Reflejos de espejo**: recursivos, con límite de rebotes (`--bounces`,
  por defecto 2) y Fresnel de Schlick (más reflejo en ángulos rasantes).
- FTX cambia el **color**, nunca la **profundidad** ni los **vectores de
  movimiento** (un test lo garantiza), porque FrameBoost reconstruye con ellos.

En el demo, la esfera es un espejo (reflectividad 0.75), el suelo refleja un
poco (0.15) y los cubos casi nada (0.1).

**Lo interesante con FrameBoost:** con tiempo real medido a 480x270, sin FTX
el motor se queda en nativo a ~16 ms por cuadro; con FTX un cuadro nativo
cuesta varias veces más y el controlador sube por la escalera para
recuperarlo, como DLSS con RTX. Además, los reflejos se mueven sobre
superficies quietas: los vectores de movimiento no los describen, y la señal
de "motion residual" existe justamente para detectar eso.

## Cómo encaja con FrameBoost

En cada cuadro, `Engine::frame`:

1. pide al `BoostController` un plan (qué peldaño y a qué resolución),
2. rasteriza la escena a esa resolución, con color, profundidad y movimiento,
3. mide las señales contra el cuadro anterior,
4. deja que el controlador juzgue,
5. genera el cuadro intermedio **solo si el controlador lo acepta**, y
   escala todo a la resolución de salida con EASU + RCAS.

## Uso

```sh
cargo run --release -p frameboost-engine                    # mide el tiempo real
cargo run --release -p frameboost-engine -- --fps 240       # objetivo exigente
cargo run --release -p frameboost-engine -- --native-ms 90 --size 480x270 --out cuadros/
cargo run --release -p frameboost-engine -- --no-ftx        # sin trazado de rayos
cargo run --release -p frameboost-engine -- --bounces 4     # más rebotes de reflejo
cargo test -p frameboost-engine
```

`--native-ms` usa el modelo de coste en vez del reloj, para que las corridas
sean reproducibles. `--out` guarda los cuadros presentados como imágenes BMP (o PPM con `--ppm`).

## Límites (a propósito, es básico)

- Sombras duras (un solo rayo, sin penumbra) y reflejos de espejo perfectos:
  sin reflejos borrosos, refracción ni iluminación global.
- Sin texturas de imagen y sin antialiasing: a lo lejos el tablero de
  ajedrez muestra aliasing.
- Un solo hilo de CPU.
- Las normales solo son correctas con rotación y escala uniforme.
