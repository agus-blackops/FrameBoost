# Trastazo Playground 1.2 — Estabilidad, nuevo menú y optimización

**Trastazo Playground**: laboratorio de muñecos, trampas y caos para Android y PC. Código propio en Java, con motor
propio (OpenGL ES 3.2 en Android, con 3.0 de reserva), sin motores ni assets externos.

**PC (Windows 10/11, Linux, macOS):** [`dist/trastazo-pc.zip`](dist/trastazo-pc.zip) — descomprimir y abrir `Trastazo.bat` (o `java -jar Trastazo.jar`). Necesita Java 8 o superior ([adoptium.net](https://adoptium.net)).

APK listo para instalar: [`dist/trastazo.apk`](dist/trastazo.apk) (Android 13 o superior, OpenGL ES 3.2, pantalla
horizontal; se instala encima de las versiones anteriores).

## Novedades de la 1.2: estabilidad, nuevo menú de objetos y NPCs, optimización

### Nuevo menú de objetos y NPCs
* **Panel más ancho:** tres columnas en pantallas de móvil en horizontal (dos en pantallas pequeñas).
* **Secciones:** *Gente* se divide en Civiles, Con IA, Criaturas y Escenas. *Objetos* en Cajas y madera, Ruedas y motores,
  Pelotas y Pesados y frágiles. *Armas* en Disparos, Cuerpo a cuerpo y Armas como objeto.
* **Recientes:** una fila con lo último que elegiste (de cualquier categoría) para volver a cogerlo de un toque.
* **Tarjetas nuevas:** cada categoría tiene su color, y cada tarjeta tiene una línea con lo que hace ese objeto o NPC
  ("caza y contagia", "IA: cura heridos…").
* **Ficha:** mantén pulsada una tarjeta para ver su ficha con la descripción completa; al soltar no se elige nada.

### Estabilidad
* **La física se repara sola:** si un cálculo da un número inválido (NaN o infinito), ese cuerpo se para en su último sitio
  bueno en vez de contagiar a toda la escena. Si no se puede reparar, se quita solo ese objeto.
* **Dibujado protegido:** si un objeto o NPC falla al dibujarse, se salta solo ese en ese fotograma y el fallo queda en el
  informe; el juego sigue.
* **Partida guardada más segura:** se guarda una copia de seguridad de la partida anterior y cada guardado lleva una marca de
  final. Una partida cortada a medias (por ejemplo, si el móvil se apaga mientras guarda) o dañada se recupera de la copia.
  Las partidas de la 1.1 se siguen cargando.

### Optimización (sin quitar nada)
* **Física (TrastazoPhys 3.1):** el orden de los cuerpos se conserva de un paso al siguiente (antes se reordenaba todo en
  cada paso) y el solver ya no repite contactos entre cosas que no se pueden mover (dormidas, clavadas o fijas). Con 200 objetos:
  de 5,8 a 3,3 ms por fotograma cuando todo se mueve, y unos 2,05 → 1,6 ms con la escena quieta.
* **Dibujado (Prism 6.1):** lo que está fuera de la pantalla no se dibuja, y los detalles más pequeños que un píxel (fibras,
  bordes de las heridas, gotitas…) no se mandan a la GPU cuando la cámara está lejos; al acercarla se ve todo igual que antes.
  Con 200 objetos y la cámara alejada: de 59.000 a 38.000 piezas por fotograma, y la mitad de tiempo de CPU.
* **Motor GPU:** ya no crea memoria temporal por cada forma (menos tirones del recolector de basura en Android) y no sube a la
  GPU lo que queda fuera de la pantalla.

Medido en este ordenador (no en un móvil): los tiempos reales en el móvil serán otros, pero la proporción del ahorro es la
misma idea.

![Nuevo menú: Gente](../archivo/trastazo-unity/docs/v12-menu-gente.png)
![Ficha al mantener pulsado](../archivo/trastazo-unity/docs/v12-ficha.png)
![Nuevo menú: Armas](../archivo/trastazo-unity/docs/v12-menu-armas.png)

## Novedades de la 1.1: Prism 6 en OpenGL ES 3.2

El motor gráfico de la GPU sube de OpenGL ES 3.0 a **OpenGL ES 3.2** (Prism 6):

* **Shaders GLSL ES 3.20** en todos los pasos cuando el móvil tiene ES 3.2.
* **Bloom con compute shaders** (ES 3.1+): dos pasadas gaussianas de 13 texeles a media resolución en lugar de seis
  pasadas de fragmentos, más una **segunda capa de halo amplio** a 1/8 de resolución: el brillo del fuego, los láseres y las
  explosiones es más suave y llega más lejos.
* **Escena HDR de 16 bits** (los búferes de color en coma flotante son obligatorios en ES 3.2): lo que brilla puede pasar
  del blanco y el tone mapping lo suaviza en vez de quemarlo.
* **Mensajes de depuración del driver** (KHR_debug, de serie en ES 3.2): si la GPU falla, el aviso del driver sale en el
  mensaje de error.
* **Reserva:** si el móvil solo tiene ES 3.0 o 3.1, el motor usa automáticamente la ruta de antes (en 3.1 ya usa el bloom por
  cómputo). Ajustes muestra la versión real que está usando ("GPU ES 3.2").
* El manifiesto declara OpenGL ES 3.2. Instalando el APK a mano, un móvil con 3.0 también lo instala y usa la reserva.

Probado con el contexto OpenGL ES 3.2 de Mesa llvmpipe (GPU por software): las dos rutas, 3.2 y 3.0, dibujan sin errores
del driver. No probado en un móvil real.

![Arriba ES 3.0, abajo ES 3.2](../archivo/trastazo-unity/docs/es32-comparacion.png)
![En la GPU con ES 3.2](../archivo/trastazo-unity/docs/es32-gpu.png)
![Menú de la 1.1](../archivo/trastazo-unity/docs/es32-menu.png)

## Novedades de la 1.0: el juego completo

La 1.0 deja de ser beta. Incluye todo lo de las betas (física TrastazoPhys 3, destrucción Shatter 2, gore VisceraBG 2,
IA CortexIA 3.5, El Consciente con Sentience 2.5, poderes, armas, máquinas, animales, trampas, Levolution, edificios,
construcciones, jeringas, mods, desafíos y logros) **menos las trampas de SAW** (ya quitadas, y ahora también su
código sobrante) **y lo descartado** (las versiones Unity y Godot, HTML y Vulkan).

### Prism 5: 7 mejoras gráficas

1. **Sombras suaves en la pared:** cada cuerpo proyecta su silueta difuminada en la pared del fondo, desplazada lejos de la luz.
2. **Oclusión ambiental:** las esquinas de la habitación (suelo, techo y paredes) se oscurecen.
3. **Cielos vivos:** nubes que pasan por la ventana, estrellas que titilan y una estrella fugaz de vez en cuando, y calima en el desierto.
4. **Niebla a ras de suelo:** capas translúcidas que se mueven despacio por el suelo (polvo de arena en el desierto).
5. **Destellos en el metal:** el acero, los barriles, cuchillos, espadas, ruedas, armas, nevera, torreta, dron y granadas destellan al girar hacia la luz.
6. **Luz de borde:** el lado de brazos y piernas que mira a la luz de la sala tiene un borde iluminado del color de esa luz.
7. **Gradación de color por escenario:** cada sala tiene su tono (cálido, frío, nocturno, neón...) y la parte de abajo de la imagen es más oscura, como en el cine.

### Texturas nuevas

* **NPCs:** vaqueros con tejido de sarga y costura naranja, mangas de punto con dobladillo, piel con un borde cálido en el lado
  de la sombra, robots con juntas de panel y tornillos, zombis con manchas de podredumbre.
* **Objetos:** TNT envuelto en papel, barriles con soldadura y chorretones de pintura, acero con arañazos y óxido, tablones con
  los anillos de la madera en los extremos, balón con costuras, bola de bolos jaspeada y neumáticos con dibujo.

Todo esto va en GPU, Canvas y PC, y se desactiva con el detalle bajo.

![Menú de la 1.0](../archivo/trastazo-unity/docs/v1-menu.png)
![Ventana](../archivo/trastazo-unity/docs/v1-ventana.png)
![Texturas de cerca](../archivo/trastazo-unity/docs/v1-texturas.png)
![Noche](../archivo/trastazo-unity/docs/v1-noche.png)
![En la GPU](../archivo/trastazo-unity/docs/v1-gpu.png)

## Novedades de la 6.7: Prism 4 (luz volumétrica)

Mejora gráfica en el motor **Prism 4**, en todos los motores (GPU OpenGL ES 3.0, Canvas y PC):

* **Rayos de luz volumétricos:** la luz de la ventana entra en **dos haces** (el marco del medio deja una franja oscura), las
  habitaciones con lámparas colgantes (laboratorio, sótano, sandbox) tienen **conos de luz**, y el desierto y la noche tienen
  **rayos de sol / luna** que se mueven despacio. Los haces se desvanecen a lo largo y tienen los bordes suaves.
* **Polvo flotante** dentro de los haces, que sube, se mece y parpadea (sin coste de memoria: cada mota es función del tiempo).
* **Sombras direccionales:** las sombras en el suelo se alargan **en dirección contraria a la luz** (ventana, lámpara más cercana
  o sol) y son más largas en cosas altas.
* **Suelo con reflejos:** el fuego, las máquinas encendidas, los propulsores, las lámparas y el neón dejan un **reflejo** en el
  suelo, y la luz forma **charcos de luz**.
* Las **bombillas del sótano** zumban y parpadean de vez en cuando. En la GPU cada lámpara también ilumina de verdad la escena.
* Con el detalle bajo se desactiva todo esto.

![Prism 4: ventana](../archivo/trastazo-unity/docs/prism4-ventana.png)
![Prism 4: sótano](../archivo/trastazo-unity/docs/prism4-sotano.png)
![Prism 4 en la GPU](../archivo/trastazo-unity/docs/prism4-gpu.png)

## Novedades de la 6.6: sprites de fuego

El fuego se redibuja con el estilo de una hoja de sprites de fuego (llama, hoguera, bola de fuego y explosión), en todos los motores:

* **Llama / hoguera:** las llamas grandes llevan además **dos lenguas pequeñas** inclinadas a los lados, como una hoguera.
* **Bola de fuego:** los meteoritos y la bola de fuego van con una **cabeza redonda y una larga cola de cometa** hecha de lenguas de llama.
* **Explosión de fuego en 3 fases:** primero una **estrella de picos**, luego una **nube de fuego** hinchada y por último una **nube
  de humo** oscura que se desvanece. Va encima de las llamas, las ondas y los destellos de antes.

![Explosión en tres fases](../archivo/trastazo-unity/docs/fuego-explosion.png)
![Bola de fuego](../archivo/trastazo-unity/docs/fuego-bola.png)

## Novedades de la 6.5: Prism 3.5

Otra mejora gráfica del motor de GPU (OpenGL ES 3.0):

* **Calor sobre el fuego:** el aire por encima de todo lo que arde **ondula** (distorsión de calor), con más fuerza cerca de la llama.
* **Destello horizontal:** las cosas muy brillantes (explosiones, rayos, fuego fuerte) sueltan una **estela horizontal azulada**,
  como el destello de una lente anamórfica de cine.
* Van con *Calidad: Alta*. Con *Ahorro* se apagan. Cada fotograma cuesta algo más; si en tu móvil va justo, usa *Ahorro*.

![Prism 3.5: fuego y explosión de noche](../archivo/trastazo-unity/docs/prism35-fuego.png)

## Novedades de la 6.4: mejora gráfica (Prism 3)

Solo en el motor de GPU (OpenGL ES 3.0); el modo Canvas y el de PC se quedan como estaban:

* **Tonos de cine:** mapeo de tonos filmico (ajuste ACES): las luces fuertes (explosiones, fuego, rayos) ya no se «queman» a blanco
  plano y conservan color; sombras algo frías y luces algo cálidas (*split toning*).
* **Bloom más suave:** una tercera pasada de desenfoque da un resplandor más ancho y limpio.
* **Aberración cromática:** al temblar la pantalla o destellar una explosión, los bordes de la imagen se separan en franjas de color.
* **Grano de película:** un grano fino, más visible en las zonas oscuras.
* Se activan con *Calidad: Alta*; con *Ahorro* se apagan, igual que el bloom y las luces.

![Prism 3: explosión](../archivo/trastazo-unity/docs/prism3-explosion.png)
![Prism 3: sala](../archivo/trastazo-unity/docs/prism3-sala.png)

## Novedades de la 6.3: fuera Unity y Godot, OpenGL ES 3.0

* **Se cancelan las versiones de Unity y Godot** (quedan archivadas en [`../archivo`](../archivo/LEEME.md), sin mantener).
  El juego sigue siendo el Java de siempre, con su **motor gráfico propio**.
* **Motor gráfico OpenGL ES 3.0 (Prism 2.5):** vuelve el motor GPU, ahora en **OpenGL ES 3.0** (shaders GLSL ES 3.00) y con
  buffers de brillo y luz de **16 bits en coma flotante** cuando el móvil los admite (bloom más brillante y sin bandas).
  Si el móvil no puede, se usa el Canvas como antes. Requiere **Android 13 o superior** con OpenGL ES 3.0.
  En PC sigue el dibujo Java2D.

![OpenGL ES 3.0](../archivo/trastazo-unity/docs/gl-es3-explosion.png)
* El «solo Vulkan» de la 6.1 se retira: era de la versión de Unity.

## Novedades de la 6.2: motores nuevos

Los motores propios del juego tienen ahora nombre y versión (se ven al pie del menú principal; Prism pasa a 3.5 con OpenGL ES 3.0):

| Motor | Versión | Qué trae |
|---|---|---|
| Física | **TrastazoPhys 3** | **Cuerpos que se duermen:** lo que lleva un rato quieto deja de simularse (no tiembla y no gasta) y despierta si algo lo toca, lo empuja, explota cerca, lo alcanza un poder o pierde su apoyo. **Resistencia a la rodadura:** las pelotas acaban parándose. |
| Gráficos | **Prism 2** | **Sombras de contacto** donde las cosas tocan el suelo, **luz del fuego** que ilumina la pared, **estelas de movimiento** detrás de lo que va muy rápido y **destellos de color** (naranja en explosiones, azulado en rayos). |
| Destrucción | **Shatter 2** | **Escombros que se quedan:** se guardan hasta 260 trozos sueltos y, pasado eso, los más antiguos quietos se fijan como escombro permanente (hasta 220). **Tensión:** al romperse una pieza de un edificio, sus vecinas se agrietan y se debilitan. **Telarañas** en el cristal agrietado. |
| Sangre y gore | **VisceraBG 2** | **Fracturas abiertas** (el hueso asoma por la piel), **miembros arrancados que se retuercen** unos segundos y **rastros de sangre** al arrastrarse un cuerpo ensangrentado. |
| IA | **CortexIA 3.5** | **Rencores:** recuerdan quién les pegó o disparó (los matones se vengan, los civiles le huyen). **El pánico se contagia** entre civiles. **Los zombis oyen** disparos y explosiones y van hacia el ruido. **Los soldados se agachan** para disparar de lejos con más precisión. |
| El Consciente | **Sentience 2.5** | **Estados de ánimo** (tranquilo, curioso, furioso, aburrido) que cambian lo que hace. **Memoria:** cuenta sus víctimas («Ya van 3») y las veces que lo agarras. **Teletransporte** en vez de cruzar la sala andando. **Lanza objetos** con la mente a su víctima antes de ejecutarla. |

![Prism 2](../archivo/trastazo-unity/docs/eng-prism2.png)
![Shatter 2: cristal](../archivo/trastazo-unity/docs/eng-shatter2-cristal.png)
![VisceraBG 2](../archivo/trastazo-unity/docs/eng-viscera2.png)

## Novedades de la 6.1 (December Update, parte 2)

* **El Consciente** (en *Gente*): un NPC con conciencia propia. Sabe que está en un juego y le habla al jugador
  («Sé que me estás mirando»; si lo agarras, se suelta). A cualquier NPC **neutral u hostil** que pongas cerca lo
  **manipula** —le obliga a pegar a otros, a meterse en un peligro (máquinas, pinchos, trampas, fuego, explosivos) o a
  hacerse daño hasta romperse el cuello— o **lo mata de la forma más horrible**: lo levanta en el aire con la mente, le
  arranca brazos y piernas uno a uno y lo remata (cabeza aplastada, partido por la mitad o reventado por dentro).
  A médicos y bomberos los deja en paz. Las balas apenas le hacen daño y se cura solo.
* **Más poderes** (la pestaña *Efectos* pasa a llamarse *Poderes*): **agujero negro** (lo atrae todo 7 s y despedaza lo que
  llega al centro), **levitación** (la zona flota y cae de golpe), **bola de fuego** y **ola de hielo** (congela a la gente).
* **Más armas:** **francotirador** (atraviesa a varios), **cañón de riel** (un rayo que lo atraviesa todo y arranca
  miembros), **lanzallamas** (mantén pulsado) y **lanzagranadas** (granada en arco que explota donde tocas).
* **IA mejorada:** los civiles corren a esconderse **detrás de un soldado** y huyen aterrados de El Consciente; los zombis
  **huelen la sangre** (van a por los heridos) y esprintan al final; los soldados **lanzan granadas a los grupos** (nunca si
  hay civiles cerca) y **retroceden** ante un zombi; los matones **se ayudan** en las peleas.
* **Más acción:** *Batalla* (en *Gente*) pone un pelotón de soldados contra una horda de zombis y matones.
* **(Retirado en la 6.3) Solo Vulkan, adiós a OpenGL:** la versión oficial (Unity 6) usa **solo Vulkan** en Android, Windows y Linux; el motor
  OpenGL de la versión Java se ha eliminado. Godot también usa Vulkan.
* **Nuevo motor de física TrastazoPhys 2:** **subpasos adaptativos** (lo que va muy rápido se simula en hasta 4 pasos para
  no atravesar cosas finas) y **solver adaptativo** (más pasadas en escenas abarrotadas).
* **Las trampas de SAW se van:** cepo, péndulo, trampa invertida y Billy desaparecen; la categoría *Trampas* conserva la
  mina, la guillotina, el lanzallamas y el láser.

> La versión Java (APK y `.jar` de esta carpeta) dibuja con el Canvas del sistema: el «solo Vulkan» se aplica a la versión
> oficial de Unity 6.

![El Consciente](../archivo/trastazo-unity/docs/dec2-consciente.png)
![Agujero negro](../archivo/trastazo-unity/docs/dec2-agujero-negro.png)
![Batalla](../archivo/trastazo-unity/docs/dec2-batalla.png)

## Novedades de la 6.0 (December Update)

* **Ahora es Unity 6** para Android y PC: el proyecto [`../archivo/trastazo-unity`](../archivo/trastazo-unity/README.md) pasa a Unity 6 y es
  la versión oficial. El APK y el `.jar` de esta carpeta (Java) quedan como versión de compatibilidad, con lo mismo.
* **Compatibilidad: Android 13 o superior** (API 33; el APK ya no se instala en versiones anteriores) y **Windows 10 / 11**.
* **Fuego más realista**, **texturas mejoradas** (objetos y gente), **gore V7** y **menú principal renovado**
  (detalles en el README de Unity).

![Menú renovado](../archivo/trastazo-unity/docs/dec-menu.png)
![Fuego](../archivo/trastazo-unity/docs/dec-fuego.png)
![Gore V7](../archivo/trastazo-unity/docs/dec-gore.png)

## Novedades de la 5.6

* **Mejor destrucción:**
  * **El fuego derriba la madera:** las cajas, tablones y casas de madera que arden **se consumen y se rompen** en unos segundos
    (una casa en llamas se viene abajo; la integridad estructural hace el resto).
  * **Trozos rotos de verdad:** los fragmentos ya no son rectángulos: cada esquina está **astillada** de forma distinta.
  * **Muros castigados:** las piezas de un edificio que han aguantado muchos golpes **pierden mordiscos** en los bordes antes de ceder.
  * **Polvo al caer:** los cascotes de un edificio **dejan estela de polvo** mientras ruedan, y se conservan **más escombros** en el suelo (150).

![Casa ardiendo](../archivo/trastazo-unity/docs/dest4-casa.png)
![Muro castigado](../archivo/trastazo-unity/docs/dest4-muro.png)

## Novedades de la 5.5

* **Nueva destrucción (Destruction Engine 3.0):**
  * **Grúa de demolición** (en *Construir*): mástil y brazo de acero con una **bola de acero** colgada de un cable. Arranca
    balanceándose y destroza lo que toca: una bola así rompe de un golpe lo que una caja solo abollaría.
  * **Agujeros de bala:** los disparos dejan **agujeros** con el borde astillado en cajas, tablones, ladrillos y hormigón (además de las grietas).
  * **Hormigón con armadura:** al romperse, los trozos de hormigón enseñan **varillas de acero** que sobresalen; el hormigón se
    rompe en más trozos y **el acero se desgarra en pocos** (dobla, no se desmenuza).
  * **Astillas y polvo:** una pieza dañada que aún no se rompe **suelta esquirlas** (y polvo si es de un edificio), y las
    explosiones grandes junto al suelo **levantan una nube de polvo**.

![Grúa de demolición](../archivo/trastazo-unity/docs/dest3-grua.png)
![Hormigón con armadura](../archivo/trastazo-unity/docs/dest3-armadura.png)

## Novedades de la 5.4

* **Levolution V5:** ahora hay **7 eventos** (antes 4):
  * **Inundación (nuevo):** el agua sube por toda la sala en 12 s, se mantiene y se retira. La madera y los globos **flotan**, el metal
    **se hunde**, el agua **apaga los fuegos** y quien se queda con la cabeza bajo el agua **se desmaya y se ahoga**
    (los muertos suben a la superficie).
  * **Meteoritos (nuevo):** 12 bolas de fuego con estela que caen en diagonal, abren **cráteres**, explotan con onda de choque y
    **prenden fuego** a todo lo inflamable alrededor.
  * **Tormenta (nuevo):** el cielo se oscurece, llueve en diagonal y caen **rayos sobre lo más alto** de cada zona; la lluvia apaga
    fuegos.
  * **Tornado:** ahora tiene **categoría EF1 a EF5** (se muestra en el título); cuanto mayor, más ancho y más fuerte.
  * **Terremoto:** tiene **epicentro** (donde tocas): sacude más cerca de él y menos lejos.
  * **Derrumbe:** tras caer, **explosiones secundarias** (gas y cableado) entre los escombros, con fuego.

![Inundación](../archivo/trastazo-unity/docs/levo5-inundacion.png)
![Meteoritos](../archivo/trastazo-unity/docs/levo5-meteoritos.png)
![Tormenta](../archivo/trastazo-unity/docs/levo5-tormenta.png)

## Novedades de la 5.3

* **Levolution V2 (más realista):**
  * **Derrumbe:** 2 s de aviso en los que el edificio cruje, suelta polvo y se agrieta; luego explotan las cargas de dos
    en dos, algo descompasadas. Los pisos caen **de abajo arriba** (como un derrumbe «en tortita»), cada suelo o muro
    que golpea algo **levanta polvo**, y al final sale una **columna de polvo**, la ola por el suelo y una **neblina** que se queda
    varios segundos mientras tiembla el suelo.
  * **Terremoto:** ahora el suelo **se desliza de lado a lado** (onda S), con **grietas en el suelo** que echan polvo, personas
    que **pierden el equilibrio**, 8 s de sacudida principal y una **réplica**.
  * **Bombardeo:** bombas con **trayectoria inclinada y estela de humo**, de varios tamaños (alguna pesada), **cráteres**
    quemados en el suelo, llamas, tierra lanzada y **columnas de humo negro** que tardan en disiparse.
  * **Tornado:** embudo en forma de **cuerda** que se ensancha, se **balancea**, con **nube oscura** arriba, anillo de tierra en la base,
    escombros lanzados y fuerza distinta cada vez.

![Derrumbe V2](../archivo/trastazo-unity/docs/levo2-derrumbe.png)
![Bombardeo V2](../archivo/trastazo-unity/docs/levo2-bombardeo.png)
![Tornado V2](../archivo/trastazo-unity/docs/levo2-tornado.png)

## Novedades de la 5.2

* **Levolution** (pestaña nueva, inspirada en el Levolution de Battlefield): eventos enormes que cambian el mapa, con
  título grande en pantalla. Se eligen y se tocan en la escena:
  * **Derrumbe:** toca junto a un Edificio o Rascacielos: suena el aviso, se colocan cargas una a una en los pilares y
    muros de la planta baja y el edificio entero se viene abajo; al caer rueda por el suelo una **ola de polvo** que empuja
    todo lo que hay cerca.
  * **Terremoto:** 8 s de temblor: la pantalla vibra, todo salta, los edificios se agrietan y pierden piezas.
  * **Bombardeo:** una lluvia de 16 misiles sobre la zona; la gente huye.
  * **Tornado:** un embudo de humo y escombros que recorre la sala 16 s, arranca lo que pilla, destroza edificios y lanza
    rayos.

![Levolution](../archivo/trastazo-unity/docs/levo-paleta.png)
![Derrumbe](../archivo/trastazo-unity/docs/levo-derrumbe.png)
![Tornado](../archivo/trastazo-unity/docs/levo-tornado.png)

## Novedades de la 5.1

* **Edificio** (5 plantas) y **Rascacielos** (10 plantas, con mástil) en *Construir*. Cada planta tiene forjado de hormigón,
  muros de ladrillo con ventana, tabiques de yeso (el edificio) o columnas de acero y paneles de cristal (el rascacielos).
* **Destrucción tipo The Finals:**
  * **Todo se rompe por trozos:** los forjados están cortados en secciones y los muros en paneles; una explosión
    **abre un agujero** donde cae y deja el resto en pie. También se dañan con disparos, golpes y cascotes.
  * **Integridad estructural:** una pieza solo se sostiene mientras esté unida a la cimentación a través de otras piezas
    en pie. Lo que se queda sin apoyo **se suelta y cae** (con retraso escalonado, de abajo arriba), y un forjado no
    puede quedar en voladizo más de dos secciones. Si vuelas la planta baja, **cae todo el edificio**.
  * **Polvo:** cada pieza que se rompe o se suelta levanta **nubes de polvo** pesadas que flotan y se disipan despacio.
  * Los edificios no gastan física mientras están intactos (sus piezas están quietas hasta que pierden apoyo) y se
    guardan y cargan con la escena.

![Edificio con un agujero](../archivo/trastazo-unity/docs/finals-edificio.png)
![Rascacielos](../archivo/trastazo-unity/docs/finals-rascacielos.png)
![Rascacielos cayendo](../archivo/trastazo-unity/docs/finals-colapso.png)

## Novedades de la 5.0

* **Más trampas** (categoría *Trampas SAW*, ahora 8):
  * **Mina:** enterrada en el suelo; al pisarla suena un *clic* y, una fracción de segundo después, explota
    (con cadena a otros explosivos). *Activar* la detona a distancia.
  * **Guillotina:** un marco de madera con una cuchilla inclinada. Cae sola sobre quien pasa por debajo, le
    corta lo que pille (la cabeza casi siempre) y se vuelve a izar lentamente. *Activar* la suelta a mano.
  * **Lanzallamas:** boquilla en el suelo con llama piloto que escupe **ráfagas de fuego** hacia arriba:
    prende a personas, animales y objetos inflamables. *Activar* la enciende/apaga.
  * **Láser:** dos postes y un rayo rojo a la altura de las espinillas que **corta las piernas** de quien lo
    cruza. *Activar* lo enciende/apaga.
  * La gente con cabeza evita lanzallamas, láseres y guillotinas encendidos.

![Más trampas](../archivo/trastazo-unity/docs/trampas2-paleta.png)
![Guillotina](../archivo/trastazo-unity/docs/trampas2-guillotina.png)
![Láser](../archivo/trastazo-unity/docs/trampas2-laser.png)

## Novedades de la 4.9

* **Sangre V6 (remake, más realista):**
  * **Sangre arterial vs. venosa:** los chorros del cuello y de los muñones son de un rojo vivo y más rápidos;
    la que rezuma de heridas normales es oscura y espesa.
  * **Gotas y salpicaduras:** las gotas brillan al volar y, si caen rápido, **se rompen en gotitas satélite**
    que rebotan hacia arriba al chocar con el suelo.
  * **Cuerpos que gotean:** lo que empapa la ropa y la piel **gotea** desde las partes más bajas, gota a gota,
    hacia los charcos (y el cuerpo se va «secando»).
  * **Charcos con estructura:** borde que se seca primero (línea oscura), centro que **se coagula** en gelatina
    oscura y, pasado más de un minuto, **grietas** de sangre seca.
  * **Pared:** las manchas ya no son redondas: **estrías finas** salen disparadas con gotitas en las puntas,
    además de los satélites y los chorretones.
  * **Armas ensangrentadas:** cuchillos y espadas (y la sierra y las trampas) que cortan carne quedan
    **mojados de sangre** desde la punta hacia atrás.

## Novedades de la 4.8

* **Gore V6 (más realista):**
  * **Sangre real:** rojo más oscuro y menos saturado (arterial vs. venosa), y una **fina niebla de gotitas**
    cuando el golpe es fuerte.
  * **Palidez:** quien pierde sangre se queda **pálido** (hasta un 50 %); los muertos se ponen **gris
    azulados** con los minutos.
  * **Heridas que se coagulan:** una herida fresca es roja, húmeda y brillante; en ~45 s se **seca y se
    oscurece**, y deja de gotear. Los cortes muestran la **piel doblada** en los bordes y los agujeros de bala
    un **anillo oscuro** de abrasión. Los **moratones** cambian de color con el tiempo: morado → azul → verde
    amarillento.
  * **Espasmos de agonía:** al morir, el cuerpo se **convulsiona** ~1,5 s y se queda quieto.
  * **Muñones a presión:** un miembro arrancado a alguien vivo **escupe chorros al ritmo del corazón**.
  * **Sangre en la boca:** un pecho destrozado hace **toser sangre**, que mancha la cara y gotea por la barbilla.
  * **Trozos más creíbles:** fibras musculares y borde de grasa en la carne, y **médula** roja en los extremos de
    los huesos.
  * Con el gore apagado, nada de esto aparece (salvo la palidez).
* **Hombre óxido:** ya no ataca a los infectados (se unirán a él) y la infección por zarpazo sube al 70 %.

## Novedades de la 4.7

* **Hombre óxido y Barra de óxido:**
  * **Barra de óxido** (categoría *Máquinas*): una barra corroída. **Quien la toque se infecta**: el óxido se
    extiende por su cuerpo en manchas naranjas durante 7 s y, **al completarse, se convierte en Hombre óxido**
    (reaparece con la vida llena). *Activar* la apaga. Los esqueletos y los muertos son inmunes.
  * **Hombre óxido** (categoría *Gente*, también se puede colocar directamente): piel de metal corroído, cresta
    de pinchos, púas en los hombros, placa remachada con grietas incandescentes, ojos encendidos y **garras de
    acero**. Caza a todo el que esté vivo (zombis incluidos): cada zarpazo hace cortes profundos y a veces
    arranca un miembro; **mata o infecta de óxido** (70 %), y los infectados se convierten en nuevos Hombres
    óxido. Sangra naranja y aguanta casi el doble. Se guarda y se carga con la infección en curso.
* **Modelo de humanos renovado (V3):** torso con hombros y cintura, caderas, cuello, **cabeza con mandíbula**
  (cráneo ancho sobre mandíbula más estrecha), **manos con dedos y pulgar**, hombros con luz y sombra. Las
  heridas y la sangre se siguen viendo encima.

## Novedades de la 4.6

* **Sangre V3 + Gore V5:**
  * **Arterias:** un cuello cortado bombea **chorros al ritmo del corazón** que salen en arco hacia delante y
    arriba y **salpican la pared** del fondo; las extremidades arrancadas **sangran mientras vuelan**.
  * **Charcos bajo los cuerpos:** un cadáver que sigue sangrando extiende un charco (elipse que se
    engrosa y se oscurece al secarse).
  * **Huellas de sangre:** quien pisa un charco se empapa los pies y deja **huellas** al andar.
  * **Manchas:** los trozos de carne que se deslizan por el suelo dejan un rastro.
  * **Salpicaduras a los vecinos:** un reventón rocía la ropa de quien esté cerca.
  * **Costillas, pulmones y corazón:** un pecho destrozado enseña las costillas, el esternón, los pulmones, la
    tráquea, los vasos y un **corazón que late** mientras vive.
  * **Ojo colgando:** con el cráneo aplastado, un ojo salta y cuelga de su nervio.

## Novedades de la 4.5

* **Portada nueva:** la pantalla de inicio es ahora un póster del juego: un foco desde el techo y, debajo,
  una escena en vivo: Billy en su triciclo, un hombre con la **trampa invertida** y su cuenta atrás, un
  **cepo**, un **péndulo** que se pone en marcha, una lámina de cristal, un barril rojo y un zombi. Los
  personajes posan quietos unos segundos y luego empieza el espectáculo. Las novedades pasan a una línea
  roja abajo para no tapar la escena. **Icono nuevo** de la app (T sobre fondo oscuro con sangre y «PLAYGROUND»).

## Novedades de la 4.4

* **Nuevo nombre: Trastazo Playground.** En el menú (logo con «PLAYGROUND»), el nombre de la app en Android, la
  ventana de PC, Unity y el informe de errores. Las partidas guardadas y las carpetas de datos no cambian.

## Novedades de la 4.3

* **Más construcciones** (categoría *Construir*, ahora 10): **Pirámide** (28 ladrillos escalonados),
  **Castillo** (muro con dos torres y almenas), **Invernadero** (marco de acero con paredes y techo de
  cristal que se hace añicos), **Dominó** (14 fichas en fila, la primera inclinada) y **Andamio** (postes de
  acero y tablones en dos pisos). Todas aguantan solas y se derrumban con una explosión.

## Novedades de la 4.2 (Destruction Engine 1.5)

* **Destruction Engine 1.5:**
  * **Cristal** (Objetos): se agrieta con cada golpe o bala y se hace **añicos** en 6-16 esquirlas finas que
    salen disparadas desde el impacto, con destellos y sonido; las esquirlas **cortan** (menos que un cuchillo)
    y no se rompen otra vez.
  * **Astillas:** los golpes fuertes arrancan astillas y trocitos del punto golpeado (no en metal).
  * **Colapsos en cadena:** cuando se suelta una unión de una construcción, las piezas vecinas cargan con más
    peso, se **agrietan y se debilitan**, y el derrumbe se extiende; nubes de polvo en cada unión.
  * **Suelo quemado:** las explosiones cerca del suelo dejan **marcas de quemadura** anchas.
  * Las esquirlas de cristal conservan el filo al guardar y cargar.

## Novedades de la 4.1 (lo de Trastazo Unity 1.3, ahora en Android)

* **Menú principal nuevo:** sangre que gotea, botones con iconos y un cuadro de novedades.
* **Trampas de SAW** (categoría *Trampas SAW*): **cepo** que atrapa el pie que lo pisa, **péndulo** con una
  cuchilla gigante, **trampa invertida** con cuenta atrás de 12 s (*Activar* la quita a tiempo) y **Billy** en
  su triciclo («Hola. Quiero jugar a un juego.»).
* **Sangre V3:** charcos que crecen y se secan, salpicaduras en la pared que chorrean, ropa empapada, heridas
  que gotean.
* **Gore V4:** músculo y hueso a la vista, muñones con hueso y jirones, cráneo roto y cerebro, intestinos.
* **Modelos V2:** ropa por estilos, zapatillas, caras con ojos, cejas, nariz y expresiones, seis peinados.
* **Motor de destrucción:** grietas donde pegan los golpes y roturas en trozos alrededor del impacto.
* **Texturas nuevas:** madera con veta, barriles oxidados, acero cepillado, ladrillos de varios tonos.

## Novedades de la 4.0 beta (pulido)

* **Más robusto:** un fallo dentro de la simulación ya no cierra el juego (se registra, y si se repite se
  limpia el escenario); **informe de errores** en un archivo de texto (`trastazo-informe.txt`) con versión,
  dispositivo y pila de llamadas, y un aviso en la pantalla de inicio si el juego se cerró la última vez;
  **guardado seguro** (se escribe a un archivo temporal antes de sustituir la partida).
* **Interfaz:** los botones de arriba a la derecha se reducen en pantallas estrechas en vez de quedar tapados
  por el catálogo (el cuadro con el nombre de la herramienta cede el sitio); etiqueta *BETA* en el inicio.
* **PC:** el juego se pausa solo al perder el foco de la ventana.
* **Armas:** las armas sueltas ya no se dibujan boca abajo al apuntar a la izquierda.
* Pruebas de estrés con acciones al azar sobre todos los objetos (sin valores NaN ni excepciones) y de la
  disposición de la interfaz en 7 tamaños de pantalla.
* **`BETA.md`:** guía para probadores (qué mirar, dónde está el informe de errores, qué no está probado).

## Novedades de la 3.9

* **Refrigerador** (Objetos): trae una persona **congelada dentro**. Con *Activar* la puerta se abre, sale
  niebla fría y la estatua de hielo se cae hacia fuera; se descongela sola a los 40 s, o se hace añicos si la
  golpeas fuerte. Se guarda y se carga con la partida. Algunos civiles curiosos lo abren por su cuenta.
* **Gibs mejorados:** al reventar una parte salen trozos de carne con el interior en carne viva (verde en
  zombis), **huesos** (costillas, astillas de cráneo, canillas), **órganos** (corazón, pulmón, cerebro) y
  placas y engranajes en los robots; una niebla de sangre en todas direcciones; los trozos **dejan rastro de
  gotas** al volar y salpican al chocar. Los gibs de hielo salen azulados.
* **IA mejorada:**
  * **Esquivan peligros:** se detienen y dan la vuelta ante sierras, prensas y bobinas Tesla encendidas y
    ante los pinchos (los zombis no tienen miedo).
  * **Saltan obstáculos bajos** (cajas, tablas...) cuando caminan o cazan; si son muy altos, dan la vuelta.
  * **Pánico:** los civiles cercanos a una explosión, a un desmembramiento o a un cuerpo reventado huyen
    durante unos segundos, lejos del lugar.
  * **Curiosidad:** algunos se acercan a mirar un cadáver o a abrir un refrigerador.
* Logro nuevo *Sorpresa congelada*.

## Novedades de la 3.8

Más cosas al estilo People Playground:

* **Categoría Máquinas** (fijas en su sitio; *Activar* las enciende y apaga):
  * **Sierra circular:** el disco gira y corta lo que toca: heridas, sangre, chispas y amputaciones; también
    destroza cajas y tablas.
  * **Pinchos:** quien cae encima con fuerza **se queda clavado** (sangra, forcejea). Un tirón fuerte con la
    mano lo suelta.
  * **Ventilador:** sopla hacia donde mira; las pelotas salen volando y a la gente la empuja y tumba.
  * **Prensa hidráulica:** la placa baja de golpe y sube despacio; lo que queda debajo contra el suelo se
    **aplasta** (personas, animales, sandías, cajas...). El acero y lo muy pesado la frenan.
  * **Bobina Tesla:** lanza rayos a lo que se acerca: **electrocuta** (sacudidas, quemaduras, KO), detona
    explosivos y avería máquinas.
* **Nitrógeno líquido** (jeringa): la persona se **congela**, queda rígida y azulada; se descongela sola (o con
  fuego). Un golpe fuerte, una caída o un balazo la **hace añicos** en trozos de hielo.
* **Bate y martillo** (Armas) para golpear agarrándolos con la mano.
* Logros nuevos *Brocheta* y *Cubito de hielo*.

## Novedades de la 3.7: versión PC

* **El mismo juego en una ventana de escritorio**: misma física, IA, animales, construcciones, desafíos, logros,
  mods y música. El código del juego es el mismo que en Android; solo cambian el dibujo (Java2D), el sonido
  (Java Sound, con mezclador propio para los efectos) y la entrada (ratón y teclado).
* **Controles:** clic izquierdo = dedo (tocar y arrastrar; mantener = menú del objeto), clic derecho o
  central = mover la cámara, rueda = zoom (sobre el catálogo, desplazar), 1-9/0 = categorías, Espacio/P =
  pausa, S = cámara lenta, G = gravedad, Ctrl+Z = deshacer, H = soltar la herramienta, flechas/A/D/W y +/- =
  cámara, Esc = volver/menú, F11 o Alt+Enter = pantalla completa (también en Ajustes).
* La interfaz se escala con la ventana y la **resolución de dibujo se ajusta sola** si el PC va justo, para
  mantener la fluidez.
* Partidas, ajustes y mods en `%APPDATA%\Trastazo` (Windows) o `~/.trastazo` (Linux/macOS).
* Se compila con `pc/build.sh` (solo necesita un JDK); `pc/test/PcSmoke.java` prueba la ventana real con
  ratón y teclado simulados.

## Novedades de la 3.6

* **La mano ya no es una herramienta:** como en el original, siempre está activa. Elijas lo que elijas en el
  catálogo, arrastrar algo con el dedo lo agarra; tocar sin arrastrar usa la herramienta elegida (colocar,
  disparar, inyectar...); mantener pulsado abre el menú del objeto. Tocar otra vez la carta elegida la
  deselecciona. Borrar, Cortar, Fuego y Rifle siguen usando el arrastre para sí mismos.
* **Animales (nueva categoría):** perro, cerdo y rata. Pasean, se caen y se levantan; el perro ladra a zombis
  y matones, el cerdo y la rata huyen. **Se comen los cadáveres pieza a pieza** (con mordiscos, sangre y algún
  hueso que dejan tirado) y unos segundos después **hacen caca**, que huele (humo verde) y se aplasta si la
  pisas o le disparas. Se les puede herir, matar o reventar. También hay *Caca* colocable.
* **Remodelado de armas y objetos:** pistola, rifle con mira y culata de madera, ametralladora de tres
  cañones, cuchillo y espada con hoja afilada, cajas con tablas y refuerzo, barriles con aros, TNT en
  cartuchos con temporizador, granada, C4, ruedas, propulsor, viga de acero y plataforma con franjas. Los
  soldados llevan el mismo rifle nuevo.
* Sonidos nuevos (ladrido/gruñido/chillido, mordisco, pedo) y logro *Ciclo de la vida*.

## Novedades de la 3.5

* **Destrucción estilo sandbox:**
  * **Heridas visibles** en cada parte del cuerpo: agujeros de bala, cortes de armas afiladas, quemaduras de
    explosión y moratones de golpes, pegados a la pieza y girando con ella. Las partes dañadas se enrojecen
    (o se ennegrecen en robots). La jeringa de curación las cierra.
  * **Gibs:** una explosión a quemarropa, una bala pesada en la cabeza o un golpe brutal revientan la parte en
    trozos físicos (carne, metal o hueso según el personaje) que rebotan por la sala. Con la sangre
    desactivada los trozos salen del color de la ropa/piel. Sin cabeza, torso o pelvis no hay resurrección.
  * **Objetos que se rompen:** cajas, tablas y bloques de construcción acumulan daño (balas, golpes, explosiones),
    se agrietan y se parten en fragmentos más pequeños, que a su vez pueden romperse hasta quedar en astillas.
    Los ladrillos aguantan más que la madera y el acero mucho más. Hay un límite de 90 trozos en la sala.
* **Remodelado:** cuerpos con contorno oscuro, relleno plano, borde iluminado y sombra; cabezas cuadradas con
  pelo en bloque; bloques con textura de ladrillo, madera o acero; nuevo fondo **Sandbox** (sala oscura con
  cuadrícula), que es el fondo por defecto.
* **Interfaz como un sandbox de PC:** barra de categorías a la izquierda y catálogo de objetos en cuadrícula
  de dos columnas al lado, con desplazamiento vertical. Al elegir algo el catálogo se cierra solo. En los
  desafíos se mantiene la barra de herramientas abajo.
* Logros nuevos *Carnicero* y *Escombros*; corregido el orden de los logros (en la 3.4 reanimar mostraba
  *Demoledor*).

## Novedades de la 3.4

* **Construir (pestaña primera):** casa, puente, torre de ladrillos, muro y coche ya montados. Un toque
  coloca la construcción entera. El coche arranca solo.
* **Destrucción de verdad:** cada construcción son bloques unidos por soldaduras con fuerza de rotura. Un
  golpe fuerte o una explosión las rompe, y las piezas caen y se separan. Una persona que cae sobre una casa
  no la derriba; una caja pesada o una explosión sí. Logro *Demoledor* (10 uniones rotas).
* **Interfaz:** la pestaña de construcciones es la primera y el juego arranca con ella a mano.

## Novedades de la 3.3

## Qué hay de nuevo respecto a la 3.2

* **Motor de física de cuerpos rígidos propio** (`Sim`, `RB`, `Shape`, `Joint`): círculos, cápsulas y cajas,
  contactos persistentes con *warm starting*, articulaciones con límites, **músculos PD**, motores de velocidad,
  uniones soldadas y rotas por fuerza, pasos fijos de 120 Hz. Las pilas de cajas se sostienen, las ruedas ruedan
  de verdad y los coches se mueven con motores reales.
* **Ragdolls activos de 13 piezas y 12 articulaciones** (`Person`): se mantienen en pie con un titiritero
  suave, andan y corren con una marcha cinemática (IK de dos eslabones), se giran, caen, quedan KO y **se
  levantan solos**. Cada pieza tiene su propia vida: fracturas, hemorragias, amputaciones por fuerza o por corte.
* **IA programada** (`Mind`): civiles que huyen de zombis, matones, explosivos encendidos y fuego; zombis que
  cazan y contagian; **soldados** que apuntan con el brazo de verdad y solo disparan cuando el arma apunta al
  objetivo y no hay un civil en la línea; **médicos** que curan y hacen RCP; **bomberos** que apagan con manguera;
  **matones** que buscan pelea; **torretas** con servo y mira láser; **drones** con control de vuelo.
* **Mundo** (`World`): daño por velocidad de impacto, sangre, fuego que se propaga, explosiones con onda
  de choque, balas con perforación, cohetes, rayos, jeringas (curar, adrenalina, resucitar, virus, ácido, sedante).
* **Cuerdas** como cadenas de cápsulas, **soldar**, **eje** (con ruedas motor), **cortar**, **clavar**, C4 remoto,
  armas como objeto (se sueldan a un coche o a una mesa), menú contextual con pulsación larga, inspector.
* Guardado de escena completo (poses, estado, uniones), Taller de mods, 7 desafíos, 15 logros, 6 fondos.

## Cómo se juega

| Gesto | Efecto |
|---|---|
| Barra inferior | Categorías: Herramientas, Gente, Objetos, Explosivos, Armas, Efectos, Jeringas, Taller, Estilo |
| Tocar una tarjeta | Elige el objeto/herramienta |
| Mano + arrastrar algo | Agarra y lanza personas y objetos |
| Mano + mantener pulsado | Menú: Activar, Inspeccionar, Duplicar, Clavar, Borrar |
| Dos dedos / arrastrar el fondo | Zoom y cámara |
| Objeto elegido + tocar | Lo coloca |
| Cortar / Borrar / Fuego | Desliza sobre las cosas |
| Cuerda / Soldar / Eje | Toca dos piezas (o el aire) |

## Estructura

```
src/com/frameboost/ragdoll/
  Sim, RB, Shape, Joint      física de cuerpos rígidos
  Person, Mind               ragdoll activo + IA
  World, Prop, Ent           mundo, objetos, daño, fuego, explosiones
  Game, Ui, Screens          entrada, herramientas, menús
  Renderer, Fx, Draw2D …     dibujo (motor GPU OpenGL ES 2.0 o Canvas), partículas
  Music, MusicPlayer, Sfx    banda sonora y efectos generados por código
```

## Compilar y probar

```
./build.sh                     # APK sin SDK: aapt + javac + dx + zipalign + apksigner
test/fetch-lwjgl.sh            # (una vez) bibliotecas para las pruebas de GPU
MAIN=PhysTest   test/run.sh    # motor de física
MAIN=InputTest  test/run.sh /tmp/shots
MAIN=AiTest     test/run.sh /tmp/shots   # comportamiento de la IA
MAIN=MonkeyTest test/run.sh 6            # juego aleatorio
MAIN=GLStress   test/run.sh /tmp/shots   # motor GPU con Mesa llvmpipe
```
