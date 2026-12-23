package juego;

import static wallop.gfx.Mallas.*;
import static wallop.gfx.Mat.*;
import java.util.ArrayList;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.Body;
import wallop.phys.Hull;
import wallop.phys.Shape;
import wallop.phys.Vehicle;

/** The prop department: how each thing is built. */
public final class Atrezo {
    private Atrezo() { }
    static final int C_FIJO = 1, C_GENTE = 2, C_MUNECO = 4, C_COSA = 8, C_COCHE = 16, C_ESCOMBRO = 32, C_GORDO = 64;       // C_GORDO: big enough to hide the star from the camera

    /** Catalogue for the free set: id, name, group. */
    public static final String[][] CATALOGO = {
        {"caja", "Caja", "Madera"}, {"cajon", "Cajón grande", "Madera"}, {"barril", "Barril", "Madera"}, {"silla", "Silla", "Madera"}, {"mesa", "Mesa", "Madera"}, {"tablon", "Tablón", "Madera"}, {"valla", "Valla", "Madera"}, {"cofre", "Cofre", "Madera"}, {"piano", "Piano", "Madera"},
        {"heno", "Paca de heno", "Blando"}, {"colchon", "Colchón", "Blando"}, {"carton", "Cajas de cartón", "Blando"}, {"saco", "Saco", "Blando"}, {"trampolin", "Cama elástica", "Blando"},
        {"cristal", "Cristal", "Romper"}, {"botella", "Botella", "Romper"}, {"maceta", "Maceta", "Romper"}, {"ladrillos", "Muro de ladrillo", "Romper"}, {"farola", "Farola", "Romper"}, {"sandia", "Sandía", "Romper"}, {"nevera", "Nevera", "Romper"},
        {"rojo", "Barril rojo", "¡Bum!"}, {"dinamita", "Dinamita", "¡Bum!"}, {"bombona", "Bombona", "¡Bum!"}, {"polvora", "Pólvora", "¡Bum!"},
        {"coche", "Coche", "Motor"}, {"rover", "Rover lunar", "Motor"}, {"carreta", "Carreta", "Motor"}, {"canon", "Cañón humano", "Motor"},
        {"bola", "Bola de acero", "Pesado"}, {"bidon", "Bidón", "Pesado"}, {"roca", "Roca", "Pesado"}, {"yunque", "Yunque", "Pesado"}, {"cono", "Cono", "Pesado"}, {"papelera", "Contenedor", "Pesado"},
    };

    private static Trozo T(wallop.gfx.Mesh m, float x, float y, float z, float sx, float sy, float sz, int mat) { return new Trozo(m, x, y, z, sx, sy, sz, mat); }
    private static Cosa box(String id, float hx, float hy, float hz, float kg, int sup, float fric) { Body b = new Body().add(Shape.box(hx, hy, hz).mat(fric, .08f, 300).bits(C_COSA, -1).surf(sup)); Cosa c = new Cosa(id, b); c.sup = sup; b.build(kg); return c; }
    private static Cosa cyl(String id, int n, float r, float h, float kg, int sup, float bounce) { Body b = new Body().add(Shape.hull(Hull.prism(n, r, r, h)).mat(.5f, bounce, 300).bits(C_COSA, -1).surf(sup)); Cosa c = new Cosa(id, b); c.sup = sup; b.build(kg); return c; }
    private static float r(int k) { long h = k * 2654435761L; return ((h >>> 12) & 1023) / 1023f; }
    private static int serie;

    public static Cosa make(String id) {
        int k = ++serie; float s = r(k) * 7f; Cosa c;
        switch (id) {
            case "caja": {
                c = box(id, .38f, .38f, .38f, 14, Cosa.MADERA, .6f); c.aguante = 7f; c.puntos = 40; c.nombre = "Caja";
                c.add(T(CAJA, 0, 0, 0, .35f, .35f, .35f, TABLA).sem(s).col(.95f, .85f, .7f)); marco(c, .38f, .38f, .38f, .05f, s); return c;
            }
            case "cajon": { c = box(id, .7f, .6f, .7f, 45, Cosa.MADERA, .6f); c.aguante = 9f; c.puntos = 70; c.nombre = "Cajón"; c.add(T(CAJA, 0, 0, 0, .66f, .56f, .66f, TABLA).sem(s)); marco(c, .7f, .6f, .7f, .07f, s); return c; }
            case "barril": { c = cyl(id, 12, .34f, .46f, 26, Cosa.MADERA, .1f); c.aguante = 8f; c.puntos = 50; c.nombre = "Barril"; c.add(T(BARRIL, 0, 0, 0, .36f, .46f, .36f, TABLA).tam(.62f).sem(s)); aros(c, .355f, .30f); aros(c, .345f, .42f); return c; }
            case "polvora": { c = cyl(id, 12, .34f, .46f, 26, Cosa.MADERA, .1f); c.aguante = 6f; c.explosion = 1.1f; c.puntos = 120; c.nombre = "Pólvora"; c.add(T(BARRIL, 0, 0, 0, .36f, .46f, .36f, TABLA).tam(.62f).col(.45f, .32f, .26f)); aros(c, .355f, .30f); aros(c, .345f, .42f); calavera(c, .365f); return c; }
            case "rojo": { c = cyl(id, 12, .31f, .46f, 22, Cosa.METAL, .15f); c.aguante = 6f; c.explosion = 1f; c.puntos = 120; c.nombre = "Barril rojo"; c.add(T(CILINDRO, 0, 0, 0, .305f, .46f, .305f, PINTADO).col(0xD8281C)); for (int i = -1; i <= 1; i++) c.add(T(TORO, 0, i * .30f, 0, .325f, .09f, .325f, PINTADO).col(0xC0221A)); c.add(T(CILINDRO, 0, 0, 0, .3085f, .10f, .3085f, LISO).col(0xF4C01E)); return c; }
            case "bidon": { c = cyl(id, 12, .31f, .46f, 30, Cosa.METAL, .15f); c.nombre = "Bidón"; float[][] q = {{.08f, .25f, .5f}, {.1f, .35f, .2f}, {.6f, .4f, .1f}}; float[] e = q[k % 3]; c.add(T(CILINDRO, 0, 0, 0, .305f, .46f, .305f, PINTADO).col(e[0], e[1], e[2]).sem(s)); for (int i = -1; i <= 1; i++) c.add(T(TORO, 0, i * .30f, 0, .325f, .09f, .325f, PINTADO).col(e[0], e[1], e[2])); return c; }
            case "bombona": { c = cyl(id, 10, .19f, .42f, 18, Cosa.METAL, .2f); c.aguante = 6.5f; c.explosion = .85f; c.puntos = 120; c.nombre = "Bombona"; c.add(T(CAPSULA, 0, 0, 0, .19f, .42f, .19f, PINTADO).col(0xE8851C), T(CILINDRO, 0, .42f, 0, .05f, .06f, .05f, METAL), T(ANILLO, 0, .44f, 0, .13f, .3f, .13f, METAL)); return c; }
            case "dinamita": { c = box(id, .13f, .16f, .07f, 2.5f, Cosa.TELA, .8f); c.aguante = 11f; c.explosion = .9f; c.puntos = 120; c.nombre = "Dinamita"; for (int i = 0; i < 3; i++) c.add(T(CILINDRO, (i - 1) * .082f, 0, 0, .042f, .16f, .042f, LISO).col(0xC4241A)); c.add(T(CAJA, 0, .02f, 0, .135f, .035f, .055f, CUERO).col(.05f, .05f, .05f), T(CILINDRO, .03f, .21f, 0, .008f, .06f, .008f, TELA).col(.8f, .75f, .6f)); return c; }
            case "botella": { c = cyl(id, 8, .05f, .16f, .8f, Cosa.CRISTAL, .1f); c.aguante = 3.5f; c.puntos = 15; c.nombre = "Botella"; float[][] q = {{.12f, .45f, .18f}, {.5f, .28f, .08f}, {.4f, .55f, .6f}}; float[] e = q[k % 3]; c.add(T(BOTELLA, 0, 0, 0, .05f, .16f, .05f, LISO).col(e[0], e[1], e[2]).cristal(.55f), T(CILINDRO, 0, -.05f, 0, .0508f, .045f, .0508f, CARTON).col(.9f, .85f, .7f)); return c; }
            case "maceta": { c = cyl(id, 10, .2f, .2f, 9, Cosa.PIEDRA, .05f); c.aguante = 5f; c.puntos = 25; c.nombre = "Maceta"; c.add(T(TRONCO, 0, 0, 0, .21f, -.2f, .21f, LISO).col(0xB5603A).bis(0), T(CILINDRO, 0, .15f, 0, .19f, .02f, .19f, TIERRA), T(HOJA, 0, .5f, 0, .5f, .36f, .5f, LISO).col(.12f, .32f, .08f)); c.t.get(0).q.axis(1, 0, 0, 3.1416f); c.t.get(0).sy = .2f; return c; }
            case "sandia": { Body b = new Body().add(Shape.sphere(.19f).mat(.6f, .15f, 300).bits(C_COSA, -1).surf(Cosa.TELA)); c = new Cosa(id, b); c.sup = Cosa.TELA; b.build(5); c.aguante = 2.8f; c.puntos = 30; c.nombre = "Sandía"; c.add(T(ESFERA, 0, 0, 0, .19f, .19f, .19f, LISO).col(.05f, .25f, .06f).lus(.4f)); for (int i = 0; i < 4; i++) c.add(T(ANILLO, 0, 0, 0, .1935f, .55f, .1935f, LISO).col(.18f, .48f, .12f).rot(1.5708f, 0, i * .7854f)); return c; }
            case "silla": {
                Body b = new Body().add(Shape.box(.21f, .03f, .21f).at(0, 0, 0).mat(.5f, .1f, 300).bits(C_COSA, -1)).add(Shape.box(.21f, .25f, .025f).at(0, .27f, .19f).bits(C_COSA, -1)).add(Shape.box(.20f, .21f, .20f).at(0, -.24f, 0).bits(C_COSA, -1)); c = new Cosa(id, b); b.build(6); c.aguante = 5f; c.puntos = 30; c.nombre = "Silla";
                c.add(T(CAJA, 0, 0, 0, .21f, .025f, .21f, MADERA).sem(s)); for (int i = 0; i < 4; i++) { float x = (i & 1) == 0 ? -.18f : .18f, z = i < 2 ? -.18f : .19f; c.add(T(CILINDRO, x, -.23f, z, .02f, .22f, .02f, MADERA).sem(i)); } for (int i = -1; i <= 1; i += 2) c.add(T(CAJA, i * .18f, .26f, .19f, .02f, .26f, .02f, MADERA)); for (int i = 0; i < 3; i++) c.add(T(CAJA, 0, .18f + i * .14f, .19f, .19f, .035f, .012f, MADERA).sem(i)); return c;
            }
            case "mesa": { Body b = new Body().add(Shape.box(.75f, .035f, .5f).at(0, .22f, 0).bits(C_COSA, -1)).add(Shape.box(.30f, .33f, .25f).at(0, -.12f, 0).bits(C_COSA, -1)); c = new Cosa(id, b); b.build(24); c.aguante = 6.5f; c.puntos = 60; c.nombre = "Mesa"; c.add(T(CAJA, 0, .22f, 0, .75f, .035f, .5f, TABLA).sem(s)); for (int i = 0; i < 4; i++) c.add(T(CAJA, ((i & 1) == 0 ? -1 : 1) * .62f, -.12f, (i < 2 ? -1 : 1) * .38f, .035f, .33f, .035f, MADERA).sem(i)); c.add(T(CAJA, 0, .14f, 0, .6f, .045f, .03f, MADERA)); return c; }
            case "tablon": { c = box(id, 1.3f, .04f, .16f, 11, Cosa.MADERA, .6f); c.aguante = 8f; c.puntos = 25; c.nombre = "Tablón"; c.add(T(CAJA, 0, 0, 0, 1.3f, .04f, .16f, MADERA).sem(s).col(.95f, .88f, .75f)); return c; }
            case "valla": { c = box(id, .85f, .45f, .05f, 13, Cosa.MADERA, .6f); c.aguante = 4.5f; c.puntos = 35; c.nombre = "Valla"; for (int i = 0; i < 6; i++) c.add(T(CAJA, -.7f + i * .28f, .02f * (r(k + i) - .5f), 0, .10f, .45f, .018f, MADERA).sem(i + s).rot(0, 0, (r(k + i * 3) - .5f) * .05f)); for (int i = -1; i <= 1; i += 2) c.add(T(CAJA, 0, i * .24f, .03f, .85f, .05f, .02f, MADERA).sem(i)); return c; }
            case "baranda": { c = box(id, 1.0f, .48f, .06f, 14, Cosa.MADERA, .7f); c.aguante = 3.6f; c.puntos = 45; c.nombre = "Baranda"; for (int i = -1; i <= 1; i += 2) c.add(T(CAJA, 0, i * .42f, 0, 1.0f, .05f, .05f, MADERA).sem(i + s)); for (int i = 0; i < 7; i++) c.add(T(CAJA, -.88f + i * .293f, 0, 0, .028f, .40f, .028f, MADERA).sem(i)); return c; }
            case "cofre": { c = box(id, .45f, .30f, .28f, 28, Cosa.MADERA, .6f); c.aguante = 9f; c.puntos = 90; c.nombre = "Cofre"; c.add(T(CAJA, 0, -.08f, 0, .43f, .21f, .26f, TABLA).col(.75f, .5f, .35f), T(MEDIO, 0, .20f, 0, .26f, .08f, .43f, TABLA).rot(0, 1.5708f, 0).col(.75f, .5f, .35f)); for (int i = -1; i <= 1; i++) c.add(T(CAJA, i * .36f, -.06f, 0, .035f, .235f, .272f, METAL).col(.9f, .65f, .25f)); c.add(T(CAJA, 0, .06f, -.28f, .06f, .07f, .02f, METAL).col(1f, .75f, .25f)); return c; }
            case "piano": { c = box(id, .78f, .62f, .34f, 190, Cosa.MADERA, .5f); c.aguante = 9.5f; c.puntos = 250; c.nombre = "Piano"; c.agarrable = true; c.add(T(CAJA, 0, .02f, .08f, .78f, .60f, .24f, MADERA).col(.28f, .12f, .07f).lus(.6f), T(CAJA, 0, -.02f, -.20f, .74f, .05f, .16f, MADERA).col(.28f, .12f, .07f).lus(.6f), T(CAJA, 0, .045f, -.22f, .68f, .02f, .12f, LISO).col(.9f, .88f, .8f)); for (int i = 0; i < 18; i++) if (i % 7 != 2 && i % 7 != 6) c.add(T(CAJA, -.62f + i * .073f, .075f, -.17f, .016f, .015f, .07f, LISO).col(.02f, .02f, .02f)); for (int i = -1; i <= 1; i += 2) c.add(T(CAJA, i * .70f, -.33f, -.26f, .05f, .29f, .05f, MADERA).col(.28f, .12f, .07f)); return c; }
            case "heno": { c = box(id, .62f, .36f, .42f, 18, Cosa.PAJA, .9f); c.blando = true; c.aguante = 13f; c.puntos = 20; c.nombre = "Heno"; c.add(T(CAJA, 0, 0, 0, .62f, .36f, .42f, wallop.gfx.Mat.PAJA).bis(.07f).sem(s)); for (int i = -1; i <= 1; i += 2) c.add(T(CAJA, i * .3f, 0, 0, .012f, .365f, .425f, CUERO).col(.35f, .22f, .1f)); return c; }
            case "colchon": { c = box(id, 1.0f, .16f, .75f, 14, Cosa.TELA, .8f); c.blando = true; c.rebote = 4.5f; c.puntos = 20; c.nombre = "Colchón"; c.add(T(CAJA, 0, 0, 0, 1.0f, .16f, .75f, wallop.gfx.Mat.TELA).bis(.07f).col(.75f, .82f, .9f)); for (int i = -3; i <= 3; i += 2) c.add(T(CAJA, i * .25f, 0, 0, .05f, .1625f, .7525f, wallop.gfx.Mat.TELA).bis(.07f).col(.25f, .4f, .75f)); return c; }
            case "carton": { c = box(id, .34f, .26f, .28f, 1.6f, Cosa.TELA, .6f); c.blando = true; c.aguante = 9f; c.puntos = 10; c.nombre = "Cartón"; c.add(T(CAJA, 0, 0, 0, .34f, .26f, .28f, CARTON).bis(.008f).tam(.72f)); return c; }
            case "saco": { c = box(id, .32f, .14f, .22f, 22, Cosa.TELA, .9f); c.blando = true; c.puntos = 10; c.nombre = "Saco"; c.add(T(CAJA, 0, 0, 0, .34f, .16f, .24f, wallop.gfx.Mat.TELA).bis(.1f).col(.62f, .47f, .28f)); return c; }
            case "trampolin": { Body b = new Body(Body.STATIC).add(Shape.hull(Hull.prism(12, 1.3f, 1.3f, .22f)).mat(.7f, .2f, 300).surf(Cosa.TELA)); c = new Cosa(id, b); b.build(); c.sup = Cosa.TELA; c.blando = true; c.fijo = true; c.rebote = 13f; c.agarrable = false; c.nombre = "Cama elástica"; c.add(T(CILINDRO, 0, .17f, 0, 1.12f, .02f, 1.12f, wallop.gfx.Mat.TELA).col(.04f, .04f, .05f), T(TORO, 0, .17f, 0, 1.3f, .22f, 1.3f, CUERO).col(.75f, .1f, .08f)); for (int i = 0; i < 6; i++) { float a = i * 1.047f; c.add(T(CILINDRO, (float) Math.cos(a) * 1.15f, -.04f, (float) Math.sin(a) * 1.15f, .03f, .18f, .03f, METAL)); } return c; }
            case "cristal": return cristal(1.1f, 1.0f, .025f, 0xBFE6EE, .16f);
            case "ladrillo": { c = box(id, .30f, .15f, .15f, 13, Cosa.PIEDRA, .75f); c.puntos = 8; c.nombre = "Ladrillo"; float e = .8f + .4f * r(k); c.add(T(CAJA, 0, 0, 0, .298f, .148f, .148f, HORMIGON).bis(.012f).sem(s).col(.95f * e, .42f * e, .30f * e)); return c; }
            case "bloque": { c = box(id, .50f, .32f, .36f, 95, Cosa.PIEDRA, .8f); c.puntos = 15; c.nombre = "Bloque"; float e = .85f + .3f * r(k); c.add(T(CAJA, 0, 0, 0, .497f, .317f, .357f, ROCA).tam(2.2f).bis(.03f).sem(s).col(.86f * e, .90f * e, .98f * e)); return c; }
            case "farola": { c = box(id, .10f, 1.7f, .10f, 40, Cosa.METAL, .6f); c.aguante = 0; c.puntos = 50; c.nombre = "Farola"; c.add(T(CILINDRO, 0, -.05f, 0, .05f, 1.62f, .05f, METAL).col(.12f, .13f, .14f), T(TRONCO, 0, -1.55f, 0, .14f, .15f, .14f, METAL).col(.12f, .13f, .14f), T(ESFERA, 0, 1.62f, 0, .16f, .16f, .16f, LISO).col(1f, .85f, .6f).luz(5f)); c.luzR = 5; c.luzG = 3.6f; c.luzB = 2; c.luzRadio = 9; c.luzY = 1.62f; return c; }
            case "nevera": { c = box(id, .36f, .85f, .36f, 65, Cosa.METAL, .5f); c.puntos = 60; c.nombre = "Nevera"; c.add(T(CAJA, 0, 0, .02f, .36f, .85f, .33f, LISO).col(.85f, .9f, .88f).bis(.05f).lus(.7f), T(CAJA, 0, .42f, -.33f, .35f, .40f, .03f, LISO).col(.85f, .9f, .88f).lus(.7f), T(CAJA, 0, -.43f, -.33f, .35f, .40f, .03f, LISO).col(.85f, .9f, .88f).lus(.7f), T(CILINDRO, .28f, .30f, -.39f, .018f, .16f, .018f, METAL), T(CILINDRO, .28f, -.18f, -.39f, .018f, .12f, .018f, METAL)); return c; }
            case "bola": { Body b = new Body().add(Shape.sphere(.55f).mat(.5f, .1f, 300).bits(C_COSA, -1).surf(Cosa.METAL)); c = new Cosa(id, b); c.sup = Cosa.METAL; b.build(320); c.puntos = 0; c.nombre = "Bola de acero"; c.add(T(ESFERA, 0, 0, 0, .55f, .55f, .55f, METAL).col(.45f, .47f, .5f)); return c; }
            case "roca": { Body b = new Body().add(Shape.sphere(.42f).mat(.8f, .05f, 300).bits(C_COSA, -1).surf(Cosa.PIEDRA)); c = new Cosa(id, b); c.sup = Cosa.PIEDRA; b.angDamp = 1.2f; b.build(160); c.puntos = 0; c.nombre = "Roca"; c.add(T(k % 2 == 0 ? PENA : PENA2, 0, 0, 0, .5f, .46f, .48f, wallop.gfx.Mat.ROCA)); return c; }
            case "yunque": { c = box(id, .34f, .2f, .13f, 180, Cosa.METAL, .7f); c.puntos = 0; c.nombre = "Yunque"; c.add(T(CAJA, 0, .12f, 0, .26f, .08f, .13f, METAL).col(.2f, .21f, .23f), T(CONO, -.32f, .13f, 0, .075f, .14f, .1f, METAL).rot(0, 0, 1.5708f).col(.2f, .21f, .23f), T(CAJA, 0, -.02f, 0, .1f, .08f, .08f, METAL).col(.2f, .21f, .23f), T(CAJA, 0, -.15f, 0, .2f, .05f, .13f, METAL).col(.2f, .21f, .23f)); return c; }
            case "cono": { Body b = new Body().add(Shape.hull(Hull.prism(8, .20f, .05f, .30f)).mat(.7f, .3f, 300).bits(C_COSA, -1).surf(Cosa.PLASTICO)); c = new Cosa(id, b); c.sup = Cosa.PLASTICO; b.build(2); c.puntos = 10; c.nombre = "Cono"; c.add(T(CONO, 0, .04f, 0, .17f, .32f, .17f, LISO).col(0xF0641A), T(CAJA, 0, -.28f, 0, .21f, .02f, .21f, LISO).col(0xE05A14), T(TRONCO, 0, .0f, 0, .115f, .05f, .115f, LISO).col(.9f, .9f, .9f)); return c; }
            case "papelera": { c = box(id, .55f, .55f, .42f, 45, Cosa.PLASTICO, .5f); c.puntos = 30; c.nombre = "Contenedor"; c.add(T(CAJA, 0, -.03f, 0, .55f, .48f, .42f, LISO).col(.08f, .3f, .16f).bis(.05f), T(CAJA, 0, .50f, .01f, .58f, .06f, .45f, LISO).col(.06f, .24f, .13f).bis(.05f)); for (int i = -1; i <= 1; i += 2) c.add(T(CILINDRO, i * .44f, -.48f, .3f, .08f, .05f, .08f, CUERO).rot(0, 0, 1.5708f).col(.05f, .05f, .05f)); return c; }
            case "carreta": return carreta();
            case "coche": return coche(k);
            case "rover": return rover();
            case "canon": return canon();
            default: throw new IllegalArgumentException(id);
        }
    }
    private static void marco(Cosa c, float x, float y, float z, float g, float s) {
        for (int i = 0; i < 4; i++) { float a = (i & 1) == 0 ? -1 : 1, b = i < 2 ? -1 : 1; c.add(T(CAJA, a * (x - g * .5f), 0, b * (z - g * .5f), g * .55f, y, g * .55f, MADERA).sem(s + i), T(CAJA, 0, a * (y - g * .5f), b * (z - g * .5f), x - g, g * .55f, g * .55f, MADERA).sem(s + i), T(CAJA, a * (x - g * .5f), b * (y - g * .5f), 0, g * .55f, g * .55f, z - g, MADERA).sem(s + i)); }
        for (int i = -1; i <= 1; i += 2) c.add(T(CAJA, 0, 0, i * (z - g * .35f), g * .5f, (float) Math.hypot(x, y) - g * 1.6f, g * .25f, MADERA).rot(0, 0, i * (float) Math.atan2(x, y)).sem(s), T(CAJA, i * (x - g * .35f), 0, 0, g * .25f, (float) Math.hypot(z, y) - g * 1.6f, g * .5f, MADERA).rot(i * (float) Math.atan2(z, y), 0, 0).sem(s));
    }
    private static void aros(Cosa c, float r, float y) { for (int i = -1; i <= 1; i += 2) c.add(T(CORONA, 0, i * y, 0, r + .004f, .028f, r + .004f, METAL).col(.35f, .36f, .38f)); }
    private static void calavera(Cosa c, float r) { c.add(T(ESFERA, 0, .06f, -r + .02f, .075f, .07f, .035f, LISO).col(.9f, .88f, .8f), T(CAJA, 0, -.02f, -r + .012f, .04f, .03f, .025f, LISO).col(.9f, .88f, .8f)); for (int i = -1; i <= 1; i += 2) c.add(T(ESFERA, i * .028f, .06f, -r - .012f, .018f, .02f, .012f, LISO).col(.03f, .02f, .02f), T(CAJA, 0, -.10f, -r + .012f, .10f, .013f, .013f, LISO).rot(0, 0, i * .5f).col(.9f, .88f, .8f)); }

    /** Pane of glass of any size. */
    public static Cosa cristal(float hx, float hy, float hz, int color, float alpha) {
        Cosa c = box("cristal", hx, hy, hz, Math.max(4, hx * hy * 26), Cosa.CRISTAL, .4f); c.aguante = 2.6f; c.puntos = 60; c.nombre = "Cristal"; c.agarrable = false;
        c.add(T(CAJA, 0, 0, 0, hx, hy, hz, LISO).col(color).cristal(alpha).bis(.004f)); return c;
    }

    private static Cosa coche(int k) {
        Body b = new Body().add(Shape.box(.88f, .30f, 2.0f).at(0, -.05f, 0).mat(.35f, .12f, 200).bits(C_COCHE, -1).surf(Cosa.METAL)).add(Shape.box(.74f, .27f, 1.0f).at(0, .50f, .25f).mat(.35f, .12f, 120).bits(C_COCHE, -1).surf(Cosa.METAL)); b.build(1050); b.invIx *= .75f; b.invIz *= .7f;
        Cosa c = new Cosa("coche", b); c.sup = Cosa.METAL; c.puntos = 150; c.nombre = "Coche"; c.agarrable = false;
        int[] cs = {0xC8241A, 0x1E5AA8, 0xE8A41C, 0x2C8A5A, 0xD8D4C8, 0x7A2C8C}; int q = cs[k % cs.length];
        // body
        c.add(T(CAJA, 0, -.10f, 0, .90f, .20f, 2.02f, PINTADO).col(q).bis(.10f).lus(.8f).tam(5), T(CAJA, 0, .14f, -1.18f, .84f, .12f, .78f, PINTADO).col(q).bis(.10f).lus(.8f).tam(5), T(CAJA, 0, .14f, 1.50f, .84f, .14f, .50f, PINTADO).col(q).bis(.10f).lus(.8f).tam(5), T(CAJA, 0, .12f, .25f, .86f, .14f, .95f, PINTADO).col(q).bis(.04f).lus(.8f).tam(5));
        c.add(T(CAJA, 0, .765f, .30f, .66f, .025f, .72f, PINTADO).col(q).bis(.03f).lus(.8f).tam(5));
        for (int i = -1; i <= 1; i += 2) { c.add(T(CAJA, i * .72f, .51f, -.62f, .025f, .30f, .035f, PINTADO).rot(.62f, 0, i * .10f).col(q).lus(.8f), T(CAJA, i * .72f, .51f, 1.16f, .025f, .29f, .04f, PINTADO).rot(-.55f, 0, i * .10f).col(q).lus(.8f), T(CAJA, i * .725f, .51f, .32f, .022f, .26f, .035f, PINTADO).rot(0, 0, i * .10f).col(q).lus(.8f)); c.add(T(CAJA, i * .715f, .52f, .28f, .008f, .22f, .78f, LISO).rot(0, 0, i * .10f).col(.25f, .35f, .4f).cristal(.35f)); }
        c.add(T(CAJA, 0, .52f, -.64f, .66f, .29f, .008f, LISO).rot(.62f, 0, 0).col(.25f, .35f, .4f).cristal(.30f), T(CAJA, 0, .52f, 1.18f, .66f, .28f, .008f, LISO).rot(-.55f, 0, 0).col(.25f, .35f, .4f).cristal(.35f));
        for (int i = -1; i <= 1; i += 2) c.add(T(CAJA, 0, -.18f, i * 2.04f, .88f, .07f, .05f, METAL).bis(.03f), T(CILINDRO, i * .62f, .06f, -2.0f, .12f, .03f, .12f, LISO).rot(1.5708f, 0, 0).col(1f, .95f, .8f).luz(1.6f), T(CAJA, i * .66f, .06f, 2.0f, .13f, .055f, .02f, LISO).col(.8f, .02f, .02f).luz(1.2f), T(CAJA, i * .38f, .15f, .25f, .22f, .07f, .24f, CUERO).col(.12f, .1f, .09f).bis(.04f), T(CAJA, i * .38f, .38f, .52f, .22f, .22f, .06f, CUERO).col(.12f, .1f, .09f).bis(.04f));
        c.add(T(TORO, -.38f, .36f, -.20f, .17f, .10f, .17f, CUERO).rot(-1.1f, 0, 0).col(.04f, .04f, .04f), T(CAJA, 0, -.02f, -2.02f, .40f, .06f, .02f, METAL).col(.1f, .1f, .1f));
        c.coche = new Vehicle(b, .36f, new V[]{new V(-.80f, -.05f, -1.28f), new V(.80f, -.05f, -1.28f), new V(-.80f, -.05f, 1.28f), new V(.80f, -.05f, 1.28f)}); return c;
    }
    private static Cosa rover() {
        Body b = new Body().add(Shape.box(.95f, .22f, 1.7f).at(0, 0, 0).mat(.4f, .1f, 200).bits(C_COCHE, -1).surf(Cosa.METAL)).add(Shape.box(.5f, .35f, .3f).at(0, .5f, .75f).mat(.4f, .1f, 60).bits(C_COCHE, -1).surf(Cosa.METAL)); b.build(620); b.invIx *= .7f; b.invIz *= .7f;
        Cosa c = new Cosa("rover", b); c.sup = Cosa.METAL; c.puntos = 120; c.nombre = "Rover"; c.agarrable = false;
        c.add(T(CAJA, 0, -.05f, 0, .80f, .10f, 1.7f, PANEL).col(.85f, .85f, .88f).tam(1.2f), T(CAJA, 0, .10f, -1.35f, .55f, .10f, .30f, PINTADO).col(0xE8A41C).bis(.05f).lus(.5f), T(CAJA, 0, .55f, 1.15f, .55f, .30f, .28f, PANEL).col(.9f, .9f, .92f), T(CILINDRO, .45f, 1.15f, 1.25f, .015f, .55f, .015f, METAL), T(CUPULA, .45f, 1.70f, 1.25f, .26f, .12f, .26f, LISO).rot(2.4f, 0, 0).col(.9f, .9f, .9f));
        for (int i = -1; i <= 1; i += 2) c.add(T(CAJA, i * .36f, .22f, .22f, .24f, .06f, .25f, CUERO).col(.75f, .3f, .08f), T(CAJA, i * .36f, .50f, .50f, .24f, .25f, .05f, CUERO).col(.75f, .3f, .08f), T(CILINDRO, i * .88f, .04f, 0, .035f, 1.5f, .035f, METAL).rot(1.5708f, 0, 0), T(CILINDRO, i * .42f, .14f, -1.68f, .09f, .03f, .09f, LISO).rot(1.5708f, 0, 0).col(1, 1, .9f).luz(2f), T(CAJA, i * .62f, .38f, .95f, .02f, .5f, .02f, METAL));
        c.add(T(TORO, -.36f, .48f, -.22f, .15f, .10f, .15f, CUERO).rot(-1.0f, 0, 0).col(.05f, .05f, .05f));
        c.coche = new Vehicle(b, .46f, new V[]{new V(-1.0f, .05f, -1.15f), new V(1.0f, .05f, -1.15f), new V(-1.0f, .05f, 1.15f), new V(1.0f, .05f, 1.15f)}); c.coche.rest = .42f; c.coche.hz = 1.5f; c.coche.topSpeed = 24; c.coche.grip = 2.9f; c.coche.power = 11; c.rueda = new float[]{.22f, .22f, .24f}; c.llanta = new float[]{.95f, .65f, .15f}; return c;
    }
    private static Cosa carreta() {
        Body b = new Body().add(Shape.box(.75f, .30f, 1.35f).at(0, .05f, 0).mat(.4f, .05f, 200).bits(C_COCHE, -1).surf(Cosa.MADERA)); b.build(260);
        Cosa c = new Cosa("carreta", b); c.puntos = 90; c.nombre = "Carreta"; c.agarrable = false; c.aguante = 0;
        c.add(T(CAJA, 0, -.16f, 0, .75f, .05f, 1.35f, TABLA)); for (int i = -1; i <= 1; i += 2) c.add(T(CAJA, i * .74f, .10f, 0, .03f, .26f, 1.35f, TABLA), T(CAJA, 0, .10f, i * 1.33f, .75f, .26f, .03f, TABLA)); c.add(T(CAJA, 0, .02f, .0f, .70f, .16f, 1.28f, wallop.gfx.Mat.PAJA).bis(.08f), T(COPA, 0, .16f, 0, .66f, .24f, 1.2f, wallop.gfx.Mat.PAJA)); c.blando = true;
        c.coche = new Vehicle(b, .48f, new V[]{new V(-.86f, -.05f, -.9f), new V(.86f, -.05f, -.9f), new V(-.86f, -.05f, .9f), new V(.86f, -.05f, .9f)}); c.coche.rest = .22f; c.coche.power = 0; c.coche.topSpeed = 20; c.rueda = new float[]{.30f, .17f, .09f}; c.llanta = new float[]{.35f, .2f, .1f}; return c;
    }
    private static Cosa canon() {
        Body b = new Body(Body.STATIC).add(Shape.box(.55f, .45f, .8f).at(0, .45f, 0).surf(Cosa.METAL)); Cosa c = new Cosa("canon", b); b.build(); c.sup = Cosa.METAL; c.fijo = true; c.agarrable = false; c.canon = new Cosa.Canon(); c.nombre = "Cañón";
        for (int i = -1; i <= 1; i += 2) c.add(T(CAJA, i * .46f, .42f, .05f, .06f, .30f, .75f, MADERA).col(.75f, .12f, .08f), T(RUEDA, i * .62f, .48f, -.15f, .48f, .07f, .48f, MADERA).rot(0, 0, 1.5708f).col(.95f, .75f, .25f)); c.add(T(CAJA, 0, .18f, .3f, .46f, .06f, .5f, MADERA).col(.75f, .12f, .08f));
        c.tubo = new ArrayList<>(); c.tubo.add(T(TUBO, 0, .55f, 0, .40f, 1.05f, .40f, PINTADO).col(.10f, .22f, .55f).lus(.6f)); c.tubo.add(T(CUPULA, 0, -.48f, 0, .40f, .40f, .40f, PINTADO).rot(3.1416f, 0, 0).col(.10f, .22f, .55f).lus(.6f)); for (float y : new float[]{-.42f, .55f, 1.56f}) c.tubo.add(T(CORONA, 0, y, 0, .45f, .06f, .45f, METAL).col(1f, .72f, .2f)); for (int i = 0; i < 5; i++) c.tubo.add(T(ESFERA, (float) Math.cos(i * 1.2566f) * .41f, 1.05f, (float) Math.sin(i * 1.2566f) * .41f, .07f, .07f, .03f, LISO).col(1f, .9f, .4f)); return c;
    }
}
