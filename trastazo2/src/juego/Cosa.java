package juego;

import java.util.ArrayList;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.Body;
import wallop.phys.Vehicle;

/** Anything that moves and is not a person: furniture, barrels, bricks, glass, cars, cannons, rubble. */
public final class Cosa {
    /** What it is made of: how it sounds, how it breaks. */
    public static final int MADERA = 1, METAL = 2, CRISTAL = 3, PIEDRA = 4, PAJA = 5, TELA = 6, PLASTICO = 7, TIERRA = 8, CARNE = 9, AGUA = 10, HIERBA = 11, ARENA = 12, NIEVE = 13;

    public final String id; public final Body b; public final ArrayList<Trozo> t = new ArrayList<>();
    public int sup = MADERA;
    /** Blow (metres per second, by mass) that breaks it; 0 = never. */
    public float aguante, dano;
    public int puntos = 20;
    public float explosion;                        // radius in "barrels"; 0 = does not explode
    public float mecha = -1f;                      // seconds left, -1 = not lit
    public float fuego;                            // seconds of fire left
    /** How hot it is (1 = catches fire; below 0 it is wet), how long it was going to burn, whether it is the fault of somebody famous, and the fire in its zones if it is a wall. */
    float calor, fuego0; boolean culpaFuego; Fuego.Hoja hoja;
    public boolean blando, agarrable = true, escombro, fijo;
    /** Somebody famous had something to do with what happens to it (seconds left). */
    public float culpa;
    public float vida = -1f;                       // rubble: time left
    public Vehicle coche; public Canon canon; public float rebote;
    public boolean muerta;
    public Actor dentro;
    public Repeticion.Pista pista;
    public String nombre = "";
    public float luzR, luzG, luzB, luzRadio, luzY;
    /** A bucket that still has its water. */
    boolean lleno;
    float encoge = 1f;
    /** Walls and what is left of them: the sheet that breaks, where its middle is in the body, how many times it has come apart, and who went through it last. */
    public wallop.phys.Panel panel; float despX, despY, tRoto = -9; int veces; Object quien;
    /** Bodywork: what can be dented and what comes off. */
    Carroceria chapa;
    /** What hangs from walls: which one, and which of its cells hold it. */
    int[][] cuelga; Cosa[] muros;

    public Cosa(String id, Body b) { this.id = id; this.b = b; b.user = this; }
    public Cosa add(Trozo... ts) { for (Trozo x : ts) t.add(x); return this; }

    public static final class Canon { public float yaw, pitch = .8f, fuerza = 24f, espera; }
    private final V p = new V(); private final Q q = new Q();
    /** The front of a building: what is behind it cannot be seen from the other side, so it is not drawn. */
    static final class Sala { float x, z, nx, nz, medio, fondo, alto; }
    Sala sala; boolean fachada;
    /** Whether the building it belongs to hides it from there. (x, z): where it is now. */
    boolean tapada(V cam, float x, float z) {
        Sala s = sala; if (s == null) return false; float dx = cam.x - s.x, dz = cam.z - s.z, d = dx * s.nx + dz * s.nz, l = Math.abs(dx * s.nz - dz * s.nx); if (fachada) return d < 0;
        if (d > 0 ? d * d + l * l < 48 * 48 : d > -s.fondo - 1 && l < s.medio + 1 && cam.y < s.alto + 1) return false;
        dx = x - s.x; dz = z - s.z; d = dx * s.nx + dz * s.nz; return d < 0 && d > -s.fondo && Math.abs(dx * s.nz - dz * s.nx) < s.medio;
    }
    void draw(wallop.gfx.Lote s, wallop.gfx.Lote g, float k) {
        b.posAt(k, p); b.rotAt(k, q); draw(s, g, p, q);
    }
    /** As it was before it changed. */
    void draw(wallop.gfx.Lote s, wallop.gfx.Lote g, V p, Q q, Trozo[] foto, boolean[] sin) { for (Trozo x : foto) x.draw(s, g, p, q); if (coche != null) ruedas(s, p, q, sin); }
    void draw(wallop.gfx.Lote s, wallop.gfx.Lote g, V p, Q q) {
        if (encoge < 1f) { for (Trozo x : t) { Trozo c = x.copy(); c.x *= encoge; c.y *= encoge; c.z *= encoge; c.sx *= encoge; c.sy *= encoge; c.sz *= encoge; c.draw(s, g, p, q); } return; }
        for (int i = 0; i < t.size(); i++) t.get(i).draw(s, g, p, q);
        if (canon != null) { Q e = new Q().mul(q, new Q().euler(canon.pitch - 1.5708f, canon.yaw, 0)); V c = q.rot(0, .55f, 0, new V()).add(p); for (Trozo x : tubo) x.draw(s, g, c, e); }
        if (coche != null) ruedas(s, p, q, coche.falta);
    }
    /** Barrel of the cannon, along +Y from its pivot. */
    public ArrayList<Trozo> tubo;
    public float[] giro = {0, 0, 0, 0}, susp = {.3f, .3f, .3f, .3f}; public float volante;
    private void ruedas(wallop.gfx.Lote s, V p, Q q, boolean[] sin) {
        V v = new V(); Q w = new Q(), e = new Q();
        for (int i = 0; i < coche.n; i++) {
            if (sin != null && sin[i]) continue;
            V h = coche.at[i]; q.rot(h.x, h.y - susp[i], h.z, v).add(p); w.euler(0, h.z < 0 ? volante : 0, 0); w.mul(q, w); e.axis(1, 0, 0, -giro[i]); w.mul(w, e); e.axis(0, 0, 1, h.x < 0 ? 1.5708f : -1.5708f); w.mul(w, e);
            s.add(wallop.gfx.Mallas.RUEDA, v.x, v.y, v.z, w.x, w.y, w.z, w.w, coche.radius, coche.radius * .42f, coche.radius, 0, wallop.gfx.Mat.CUERO, rueda[0], rueda[1], rueda[2], 1, 0, i, 0, 0);
            s.add(wallop.gfx.Mallas.CILINDRO, v.x, v.y, v.z, w.x, w.y, w.z, w.w, coche.radius * .56f, coche.radius * .36f, coche.radius * .56f, 0, wallop.gfx.Mat.METAL, llanta[0], llanta[1], llanta[2], 1, 0, 0, 0, 0);
        }
    }
    public float[] rueda = {.05f, .05f, .055f}, llanta = {.8f, .8f, .82f};
}
