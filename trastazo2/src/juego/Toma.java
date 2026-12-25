package juego;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import wallop.gfx.Mesh;
import wallop.gfx.Piel;
import wallop.gfx.Renderer;
import wallop.math.Q;
import wallop.math.V;

/**
 * A take in the can: its best moments with everything that moved in them, so that the film can be seen from any
 * camera on another day. It does not need the simulation, only the set of its film.
 */
public final class Toma {
    private static final int FIRMA = 0x54325431, VER = 2;        // 1: before walls could be broken
    public String esc = "", director = "pilar", actor = "Trasto"; public int claquetas, puntos;
    /** What happened in the whole take, with the names of Espectaculo. */
    public final LinkedHashMap<String, Float> datos = new LinkedHashMap<>();
    public final ArrayList<Corte> cortes = new ArrayList<>();
    public float dato(String k) { Float f = datos.get(k); return f == null ? 0 : f; }
    /** Which take is worth keeping. */
    public int valor() { return puntos + claquetas * 1500; }

    /** The look of a prop: its pieces, and the wheels or the barrel that move apart. */
    static final class Modelo { boolean muro; Trozo[] t; int ruedas; float[] at = {}; float radio; float[] rueda, llanta; Trozo[] tubo; float ty, tp; float[] luz; private float[] caja;
        /** Box around everything that cannot be seen through: from and to. */
        float[] caja() { if (caja != null) return caja; float[] b = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f}; V a = new V(); for (Trozo x : t) { if (x.glass) continue; for (int i = 0; i < 8; i++) { x.q.rot((i & 1) == 0 ? -x.sx : x.sx, (i & 2) == 0 ? -x.sy : x.sy, (i & 4) == 0 ? -x.sz : x.sz, a); b[0] = Math.min(b[0], a.x + x.x); b[1] = Math.min(b[1], a.y + x.y); b[2] = Math.min(b[2], a.z + x.z); b[3] = Math.max(b[3], a.x + x.x); b[4] = Math.max(b[4], a.y + x.y); b[5] = Math.max(b[5], a.z + x.z); } } return caja = b; } }
    static final class Objeto { Modelo m; float nace, muere; float[] d; int n; float[] giro; }
    static final class Persona { String[] piel; float[] pal; int dibujo; float[] t; float[][] m; Piel.Dibujo dib; boolean estrella; }
    public static final class Ruido { public float t, x, y, z, vol, tono; public String s; public boolean lugar; }

    /** Some seconds of film. Times go from 0 to dur; pico is the best moment. */
    public static final class Corte {
        public float dur, pico, cuando; public int valor; final ArrayList<Objeto> objetos = new ArrayList<>(); final ArrayList<Persona> gente = new ArrayList<>(); final ArrayList<float[]> efectos = new ArrayList<>(); final ArrayList<Ruido> ruidos = new ArrayList<>(); float[][] centro = {}; boolean vieja;
        private float ult = -1;

        /** Where the star is: its hips. */
        public V donde(float t, V o) {
            for (Persona q : gente) if (q.estrella) { int i = busca(q.t, q.t.length, t), n = Math.min(i + 1, q.t.length - 1); float k = q.t[n] > q.t[i] ? V.clamp((t - q.t[i]) / (q.t[n] - q.t[i]), 0, 1) : 0; float[] a = q.m[i], b = q.m[n]; float x = a[1] * .95f + a[3], y = a[5] * .95f + a[7], z = a[9] * .95f + a[11]; return o.set(x + (b[1] * .95f + b[3] - x) * k, y + (b[5] * .95f + b[7] - y) * k, z + (b[9] * .95f + b[11] - z) * k); }
            float[][] c = centro; if (c.length == 0) return o.set(0, 1, 0); int lo = 0, hi = c.length - 1; while (lo < hi) { int m = (lo + hi + 1) / 2; if (c[m][0] <= t) lo = m; else hi = m - 1; }
            float[] a = c[lo], b = c[Math.min(lo + 1, c.length - 1)]; float k = b[0] > a[0] ? V.clamp((t - a[0]) / (b[0] - a[0]), 0, 1) : 0; return o.set(a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, a[3] + (b[3] - a[3]) * k);
        }
        /** Which way the star is facing, from the hips. */
        public float cara(float t) { for (Persona q : gente) if (q.estrella) { int i = busca(q.t, q.t.length, t); float[] m = q.m[i]; return (float) Math.atan2(m[2], m[10]); } return 0; }
        public void empieza(float t) { ult = t; }

        /** Draws the moment t, with the effects and the noises since the last call. */
        public void dibuja(Plato p, float t, Renderer r, Sonido son, float vol) {
            if (t < ult) ult = t; ArrayList<float[]> reg = p.fx.registro; p.fx.registro = null; for (float[] e : efectos) if (e[0] > ult && e[0] <= t) p.fx.repite(e, 1); p.fx.registro = reg;
            if (son != null) { V v = new V(); for (Ruido e : ruidos) if (e.t > ult && e.t <= t) son.toca(e.s, e.lugar ? v.set(e.x, e.y, e.z) : null, e.vol * vol, e.tono); } ult = t;
            r.statics = vieja ? p.entero : p.fijo; r.env = p.env; r.begin(); V a = new V(), v = new V(); Q qa = new Q(), qb = new Q(), w = new Q(), e = new Q();
            for (Objeto q : objetos) {
                if (t < q.nace || t > q.muere || q.n == 0) continue; float[] d = q.d; int lo = 0, hi = q.n - 1; while (lo < hi) { int m = (lo + hi + 1) / 2; if (d[m * 8] <= t) lo = m; else hi = m - 1; }
                int o = lo * 8, f = Math.min(lo + 1, q.n - 1) * 8; float k = d[f] > d[o] ? V.clamp((t - d[o]) / (d[f] - d[o]), 0, 1) : 0; a.set(d[o + 1] + (d[f + 1] - d[o + 1]) * k, d[o + 2] + (d[f + 2] - d[o + 2]) * k, d[o + 3] + (d[f + 3] - d[o + 3]) * k); qa.set(d[o + 4], d[o + 5], d[o + 6], d[o + 7]); qb.set(d[f + 4], d[f + 5], d[f + 6], d[f + 7]); qa.nlerp(qb, k);
                Modelo m = q.m; for (Trozo x : m.t) x.draw(r.dyn, r.glass, a, qa); if (m.luz != null) r.light(a.x, a.y + m.luz[4], a.z, m.luz[3], m.luz[0], m.luz[1], m.luz[2]);
                if (m.tubo != null) { e.euler(m.tp - 1.5708f, m.ty, 0); w.mul(qa, e); qa.rot(0, .55f, 0, v).add(a); for (Trozo x : m.tubo) x.draw(r.dyn, r.glass, v, w); }
                if (m.ruedas > 0) { float g = q.giro == null ? 0 : q.giro[lo] + (q.giro[Math.min(lo + 1, q.n - 1)] - q.giro[lo]) * k; for (int i = 0; i < m.ruedas; i++) { qa.rot(m.at[i * 3], m.at[i * 3 + 1], m.at[i * 3 + 2], v).add(a); e.axis(1, 0, 0, -g); w.mul(qa, e); e.axis(0, 0, 1, m.at[i * 3] < 0 ? 1.5708f : -1.5708f); w.mul(w, e); r.dyn.add(wallop.gfx.Mallas.RUEDA, v.x, v.y, v.z, w.x, w.y, w.z, w.w, m.radio, m.radio * .42f, m.radio, 0, wallop.gfx.Mat.CUERO, m.rueda[0], m.rueda[1], m.rueda[2], 1, 0, i, 0, 0); r.dyn.add(wallop.gfx.Mallas.CILINDRO, v.x, v.y, v.z, w.x, w.y, w.z, w.w, m.radio * .56f, m.radio * .36f, m.radio * .56f, 0, wallop.gfx.Mat.METAL, m.llanta[0], m.llanta[1], m.llanta[2], 1, 0, 0, 0, 0); } }
            }
            for (Persona q : gente) {
                if (q.dib == null) { Piel.Dibujo d = new Piel.Dibujo(); d.piel = r.piel(q.piel[0]); if (q.piel.length > 1) { d.extra = new Piel[q.piel.length - 1]; for (int i = 1; i < q.piel.length; i++) d.extra[i - 1] = r.piel(q.piel[i]); } System.arraycopy(q.pal, 0, d.pal, 0, Math.min(q.pal.length, d.pal.length)); d.pattern = q.dibujo; q.dib = d; }
                int i = busca(q.t, q.t.length, t), n = Math.min(i + 1, q.t.length - 1); float k = q.t[n] > q.t[i] ? V.clamp((t - q.t[i]) / (q.t[n] - q.t[i]), 0, 1) : 0; Piel.Dibujo b = q.dib; float[] x = q.m[i], y = q.m[n]; for (int c = 0; c < 180; c++) b.bones[c] = x[c] + (y[c] - x[c]) * k; for (int c = 0; c < 8; c++) b.face[c] = x[180 + c]; System.arraycopy(x, 188, b.dmg, 0, 16);
                float[] m = b.bones; b.x = m[1] * .95f + m[3]; b.y = m[5] * .95f + m[7]; b.z = m[9] * .95f + m[11]; b.oculto = false; r.chars.add(b);
            }
            for (Plato.Vivo z : p.vivos) z.dibuja(r.dyn, r.glass); p.luces();
        }
        /** Props and people between the star at a and a camera at b. */
        int estorba(float t, V a, V b) { return estorba(t, a, b, false); }
        /** foto: being inside a car also counts. */
        int estorba(float t, V a, V b, boolean foto) {
            int n = 0; Q q = new Q(); V p = new V(), d = new V(); float[] o = new float[3], v = new float[3]; for (Objeto x : objetos) {
                if (t < x.nace || t > x.muere || x.n == 0) continue; int lo = 0, hi = x.n - 1; while (lo < hi) { int m = (lo + hi + 1) / 2; if (x.d[m * 8] <= t) lo = m; else hi = m - 1; } int i = lo * 8; if (x.m.muro) continue; float[] c = x.m.caja(); if (c[0] > c[3]) continue; float gr = Math.max(c[3] - c[0], Math.max(c[4] - c[1], c[5] - c[2])), lx = x.d[i + 1] - a.x, lz = x.d[i + 3] - a.z, bl = a.dist(b); if (lx * lx + lz * lz > (gr + bl) * (gr + bl)) continue;
                q.set(-x.d[i + 4], -x.d[i + 5], -x.d[i + 6], x.d[i + 7]); q.rot(a.x - x.d[i + 1], a.y - x.d[i + 2], a.z - x.d[i + 3], p); q.rot(b.x - a.x, b.y - a.y, b.z - a.z, d); o[0] = p.x; o[1] = p.y; o[2] = p.z; v[0] = d.x; v[1] = d.y; v[2] = d.z; float k0 = 0, k1 = 1; boolean dentro = true; for (int k = 0; k < 3; k++) { if (o[k] < c[k] || o[k] > c[k + 3]) dentro = false; if (Math.abs(v[k]) < 1e-5f) { if (o[k] < c[k] || o[k] > c[k + 3]) k1 = -1; continue; } float e = (c[k] - o[k]) / v[k], f = (c[k + 3] - o[k]) / v[k]; k0 = Math.max(k0, Math.min(e, f)); k1 = Math.min(k1, Math.max(e, f)); }
                if (!dentro && k0 <= k1 || dentro && foto && x.m.ruedas > 0) n++;
            }
            float dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z, l2 = dx * dx + dy * dy + dz * dz + 1e-4f; for (Persona x : gente) { if (x.estrella) continue; float[] m = x.m[busca(x.t, x.t.length, t)]; float px = m[1] * .95f + m[3] - a.x, py = m[5] * .95f + m[7] - a.y, pz = m[9] * .95f + m[11] - a.z, k = V.clamp((px * dx + py * dy + pz * dz) / l2, 0, 1); px -= dx * k; py -= dy * k; pz -= dz * k; if (k > .12f && px * px + pz * pz < .16f && Math.abs(py) < .95f) n++; } return n;
        }
        /** Whether something is blowing up right beside the star: a white picture. */
        boolean cegado(float t, V a) { for (float[] e : efectos) if (e[1] == 3 && e[0] > t - .55f && e[0] <= t + .02f) { float x = e[2] - a.x, y = e[3] - a.y, z = e[4] - a.z, r = 2.2f + 2.6f * e[5]; if (x * x + y * y + z * z < r * r) return true; } return false; }
        /** Where the face of the star looks to, and how upright the head is (y of the second). */
        void cabeza(float t, V mira, V arriba) { for (Persona q : gente) if (q.estrella) { float[] m = q.m[busca(q.t, q.t.length, t)]; int j = wallop.anim.Esq.CABEZA * 12; mira.set(-m[j + 2], -m[j + 6], -m[j + 10]); arriba.set(m[j + 1], m[j + 5], m[j + 9]); return; } mira.set(0, 0, -1); arriba.set(0, 1, 0); }
        /** Fastest car close to the star, for the noise of its engine. */
        float motor(float t) { V s = donde(t, new V()); float best = 0; for (Objeto q : objetos) { if (q.m.ruedas == 0 || q.n < 2) continue; int lo = 0; while (lo + 1 < q.n && q.d[(lo + 1) * 8] <= t) lo++; if (lo + 1 >= q.n) continue; float[] d = q.d; int o = lo * 8; float dt = d[o + 8] - d[o], x = d[o + 9] - d[o + 1], z = d[o + 11] - d[o + 3]; if (dt <= 0 || dt > .3f || Math.abs(d[o + 1] - s.x) + Math.abs(d[o + 3] - s.z) > 12) continue; best = Math.max(best, (float) Math.sqrt(x * x + z * z) / dt); } return best; }
        /** The context was lost: the skins are not valid any more. */
        void olvida() { for (Persona q : gente) q.dib = null; }
        Piel.Dibujo estrella() { for (Persona q : gente) if (q.estrella) return q.dib; return null; }
    }
    private static int busca(float[] t, int n, float x) { int lo = 0, hi = n - 1; while (lo < hi) { int m = (lo + hi + 1) / 2; if (t[m] <= x) lo = m; else hi = m - 1; } return lo; }

    // ------------------------------------------------------------------------------------- on disk ----

    /** Numbers in columns, each one as the change from the one before and with its bytes sorted by weight: like that they shrink to almost nothing. */
    private static final class Sale {
        final DataOutputStream o; Sale(DataOutputStream o) { this.o = o; }
        void enteros(int[] v, int n) throws IOException { byte[] b = new byte[n * 4]; int a = 0; for (int i = 0; i < n; i++) { int d = v[i] - a; a = v[i]; d = d << 1 ^ d >> 31; b[i] = (byte) d; b[n + i] = (byte) (d >> 8); b[2 * n + i] = (byte) (d >> 16); b[3 * n + i] = (byte) (d >> 24); } o.write(b); }
        void floats(float[] v) throws IOException { o.writeShort(v.length); for (float f : v) o.writeFloat(f); }
    }
    private static int[] enteros(DataInputStream in, int n) throws IOException { byte[] b = new byte[n * 4]; in.readFully(b); int[] v = new int[n]; int a = 0; for (int i = 0; i < n; i++) { int d = b[i] & 255 | (b[n + i] & 255) << 8 | (b[2 * n + i] & 255) << 16 | b[3 * n + i] << 24; a += d >>> 1 ^ -(d & 1); v[i] = a; } return v; }
    private static float[] floats(DataInputStream in) throws IOException { float[] v = new float[in.readUnsignedShort()]; for (int i = 0; i < v.length; i++) v[i] = in.readFloat(); return v; }
    private static int cuenta(DataInputStream in, int max) throws IOException { int n = in.readInt(); if (n < 0 || n > max) throw new IOException("toma dañada"); return n; }

    byte[] empaqueta() throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream(1 << 18); DataOutputStream c = new DataOutputStream(bo); c.writeInt(FIRMA); c.writeInt(VER); Deflater df = new Deflater(6); DataOutputStream o = new DataOutputStream(new java.io.BufferedOutputStream(new DeflaterOutputStream(bo, df, 1 << 15), 1 << 16)); Sale s = new Sale(o);
        o.writeUTF(esc); o.writeUTF(director); o.writeUTF(actor); o.writeInt(claquetas); o.writeInt(puntos); o.writeInt(datos.size()); for (Map.Entry<String, Float> e : datos.entrySet()) { o.writeUTF(e.getKey()); o.writeFloat(e.getValue()); }
        o.writeInt(cortes.size()); for (Corte k : cortes) corte(k, o, s); o.close(); df.end(); return bo.toByteArray();
    }
    private static void corte(Corte k, DataOutputStream o, Sale s) throws IOException {
        o.writeFloat(k.dur); o.writeFloat(k.pico); o.writeFloat(k.cuando); o.writeInt(k.valor);
        HashMap<String, Integer> ya = new HashMap<>(); ArrayList<byte[]> mod = new ArrayList<>(); int[] cual = new int[k.objetos.size()]; for (int i = 0; i < cual.length; i++) { byte[] b = modelo(k.objetos.get(i).m); String h = new String(b, "ISO-8859-1"); Integer q = ya.get(h); if (q == null) { q = mod.size(); ya.put(h, q); mod.add(b); } cual[i] = q; }
        o.writeInt(mod.size()); for (byte[] b : mod) o.write(b); o.writeInt(cual.length);
        for (int i = 0; i < cual.length; i++) { Objeto q = k.objetos.get(i); o.writeInt(cual[i]); o.writeFloat(q.nace); o.writeFloat(q.muere); o.writeInt(q.n); int[] v = new int[q.n]; for (int c = 0; c < 8; c++) { float e = c == 0 ? 1000 : (c < 4 ? 2000 : 16384); for (int f = 0; f < q.n; f++) v[f] = Math.round(q.d[f * 8 + c] * e); s.enteros(v, q.n); } }
        o.writeInt(k.gente.size());
        for (Persona q : k.gente) {
            o.writeBoolean(q.estrella); o.writeInt(q.piel.length); for (String x : q.piel) o.writeUTF(x); s.floats(q.pal); o.writeInt(q.dibujo); int n = q.t.length; o.writeInt(n); int[] v = new int[n]; for (int f = 0; f < n; f++) v[f] = Math.round(q.t[f] * 1000); s.enteros(v, n);
            int[][] h = new int[15 * 7][n]; Q r = new Q(); for (int b = 0; b < 15; b++) for (int f = 0; f < n; f++) { float[] m = q.m[f]; int j = b * 12; giro(m, j, r); if (f > 0) { float d = r.x * h[b * 7][f - 1] + r.y * h[b * 7 + 1][f - 1] + r.z * h[b * 7 + 2][f - 1] + r.w * h[b * 7 + 3][f - 1]; if (d < 0) { r.x = -r.x; r.y = -r.y; r.z = -r.z; r.w = -r.w; } } h[b * 7][f] = Math.round(r.x * 16384); h[b * 7 + 1][f] = Math.round(r.y * 16384); h[b * 7 + 2][f] = Math.round(r.z * 16384); h[b * 7 + 3][f] = Math.round(r.w * 16384); for (int c = 0; c < 3; c++) h[b * 7 + 4 + c][f] = Math.round((m[j + c * 4 + 3] - (b == 0 ? 0 : m[c * 4 + 3])) * 4000); }
            for (int[] x : h) s.enteros(x, n); for (int c = 0; c < 24; c++) { for (int f = 0; f < n; f++) v[f] = Math.round(q.m[f][180 + c] * (c == 6 || c == 7 ? 20000 : 200)); s.enteros(v, n); }
        }
        o.writeInt(k.efectos.size()); for (float[] e : k.efectos) s.floats(e); o.writeInt(k.ruidos.size()); for (Ruido e : k.ruidos) { o.writeUTF(e.s); o.writeBoolean(e.lugar); o.writeFloat(e.t); o.writeFloat(e.x); o.writeFloat(e.y); o.writeFloat(e.z); o.writeFloat(e.vol); o.writeFloat(e.tono); }
        o.writeInt(k.centro.length); for (float[] e : k.centro) for (int c = 0; c < 4; c++) o.writeFloat(e[c]);
    }
    /** Turn of a bone matrix (rows of a 3x4 at j). */
    private static void giro(float[] m, int j, Q q) {
        float a = m[j], b = m[j + 5], c = m[j + 10], t = a + b + c;
        if (t > 0) { float s = (float) Math.sqrt(t + 1) * 2; q.w = s / 4; q.x = (m[j + 9] - m[j + 6]) / s; q.y = (m[j + 2] - m[j + 8]) / s; q.z = (m[j + 4] - m[j + 1]) / s; }
        else if (a > b && a > c) { float s = (float) Math.sqrt(1 + a - b - c) * 2; q.w = (m[j + 9] - m[j + 6]) / s; q.x = s / 4; q.y = (m[j + 1] + m[j + 4]) / s; q.z = (m[j + 2] + m[j + 8]) / s; }
        else if (b > c) { float s = (float) Math.sqrt(1 + b - a - c) * 2; q.w = (m[j + 2] - m[j + 8]) / s; q.x = (m[j + 1] + m[j + 4]) / s; q.y = s / 4; q.z = (m[j + 6] + m[j + 9]) / s; }
        else { float s = (float) Math.sqrt(1 + c - a - b) * 2; q.w = (m[j + 4] - m[j + 1]) / s; q.x = (m[j + 2] + m[j + 8]) / s; q.y = (m[j + 6] + m[j + 9]) / s; q.z = s / 4; }
        float l = (float) Math.sqrt(q.x * q.x + q.y * q.y + q.z * q.z + q.w * q.w); q.x /= l; q.y /= l; q.z /= l; q.w /= l;
    }
    private static void trozos(Trozo[] t, DataOutputStream o) throws IOException { o.writeShort(t.length); for (Trozo x : t) { o.writeUTF(x.m.name); o.writeByte(x.mat); o.writeBoolean(x.glass); for (float f : new float[]{x.x, x.y, x.z, x.sx, x.sy, x.sz, x.bev, x.q.x, x.q.y, x.q.z, x.q.w, x.r, x.g, x.b, x.a, x.tile, x.seed, x.glow, x.gloss}) o.writeFloat(f); o.writeInt(x.geo == null ? 0 : x.geo.b.length); if (x.geo != null) o.write(x.geo.b); } }
    private static Trozo[] trozos(DataInputStream in, int ver) throws IOException { Trozo[] t = new Trozo[in.readUnsignedShort()]; for (int i = 0; i < t.length; i++) { Mesh m = malla(in.readUTF()); int mat = in.readByte(); boolean g = in.readBoolean(); float[] f = new float[19]; for (int k = 0; k < 19; k++) f[k] = in.readFloat(); Trozo x = t[i] = new Trozo(m, f[0], f[1], f[2], f[3], f[4], f[5], mat); x.bev = f[6]; x.q.set(f[7], f[8], f[9], f[10]); x.r = f[11]; x.g = f[12]; x.b = f[13]; x.a = f[14]; x.tile = f[15]; x.seed = f[16]; x.glow = f[17]; x.gloss = f[18]; x.glass = g; if (ver > 1) { int n = cuenta(in, 1 << 20); if (n > 0) { byte[] b = new byte[n]; in.readFully(b); x.geo = new Geo(b); } } } return t; }
    private static Mesh malla(String n) throws IOException { Mesh m = Mesh.busca(n); if (m == null) throw new IOException("malla " + n); return m; }
    private static byte[] modelo(Modelo m) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream(); DataOutputStream o = new DataOutputStream(b); Sale s = new Sale(o); o.writeBoolean(m.muro); trozos(m.t, o); o.writeByte(m.ruedas); if (m.ruedas > 0) { s.floats(m.at); o.writeFloat(m.radio); s.floats(m.rueda); s.floats(m.llanta); } o.writeBoolean(m.tubo != null); if (m.tubo != null) { trozos(m.tubo, o); o.writeFloat(m.ty); o.writeFloat(m.tp); } s.floats(m.luz == null ? new float[0] : m.luz); return b.toByteArray();
    }

    static Toma lee(byte[] b) throws IOException {
        DataInputStream c = new DataInputStream(new java.io.ByteArrayInputStream(b)); int ver; if (c.readInt() != FIRMA || (ver = c.readInt()) < 1 || ver > VER) throw new IOException("no es una toma"); DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(new InflaterInputStream(c), 1 << 16)); Toma t = new Toma(); t.esc = in.readUTF(); t.director = in.readUTF(); t.actor = in.readUTF(); t.claquetas = in.readInt(); t.puntos = in.readInt(); int n = cuenta(in, 9999); for (int i = 0; i < n; i++) t.datos.put(in.readUTF(), in.readFloat());
        n = cuenta(in, 16); for (int i = 0; i < n; i++) t.cortes.add(corte(in, ver)); return t;
    }
    private static Corte corte(DataInputStream in, int ver) throws IOException {
        Corte k = new Corte(); k.vieja = ver == 1; k.dur = in.readFloat(); k.pico = in.readFloat(); k.cuando = in.readFloat(); k.valor = in.readInt(); Modelo[] mod = new Modelo[cuenta(in, 9999)]; for (int i = 0; i < mod.length; i++) { Modelo m = mod[i] = new Modelo(); if (ver > 1) m.muro = in.readBoolean(); m.t = trozos(in, ver); m.ruedas = in.readByte(); if (m.ruedas > 0) { m.at = floats(in); m.radio = in.readFloat(); m.rueda = floats(in); m.llanta = floats(in); } if (in.readBoolean()) { m.tubo = trozos(in, ver); m.ty = in.readFloat(); m.tp = in.readFloat(); } float[] l = floats(in); m.luz = l.length == 0 ? null : l; }
        int n = cuenta(in, 99999); for (int i = 0; i < n; i++) { Objeto q = new Objeto(); int c = in.readInt(); if (c < 0 || c >= mod.length) throw new IOException("toma dañada"); q.m = mod[c]; q.nace = in.readFloat(); q.muere = in.readFloat(); q.n = cuenta(in, 99999); q.d = new float[q.n * 8]; for (int h = 0; h < 8; h++) { float e = h == 0 ? 1000 : (h < 4 ? 2000 : 16384); int[] v = enteros(in, q.n); for (int f = 0; f < q.n; f++) q.d[f * 8 + h] = v[f] / e; } rueda(q); k.objetos.add(q); }
        n = cuenta(in, 999); for (int i = 0; i < n; i++) {
            Persona q = new Persona(); q.estrella = in.readBoolean(); q.piel = new String[cuenta(in, 20)]; for (int h = 0; h < q.piel.length; h++) q.piel[h] = in.readUTF(); q.pal = floats(in); q.dibujo = in.readInt(); int m = cuenta(in, 99999); q.t = new float[m]; q.m = new float[m][204]; int[] v = enteros(in, m); for (int f = 0; f < m; f++) q.t[f] = v[f] / 1000f;
            Q r = new Q(); for (int b = 0; b < 15; b++) { int[][] h = new int[7][]; for (int c = 0; c < 7; c++) h[c] = enteros(in, m); for (int f = 0; f < m; f++) { r.set(h[0][f] / 16384f, h[1][f] / 16384f, h[2][f] / 16384f, h[3][f] / 16384f); matriz(r, q.m[f], b * 12); for (int c = 0; c < 3; c++) q.m[f][b * 12 + c * 4 + 3] = h[4 + c][f] / 4000f + (b == 0 ? 0 : q.m[f][c * 4 + 3]); } }
            for (int c = 0; c < 24; c++) { v = enteros(in, m); for (int f = 0; f < m; f++) q.m[f][180 + c] = v[f] / (c == 6 || c == 7 ? 20000f : 200f); } if (m > 0) k.gente.add(q);
        }
        n = cuenta(in, 99999); for (int i = 0; i < n; i++) k.efectos.add(floats(in)); n = cuenta(in, 99999); for (int i = 0; i < n; i++) { Ruido e = new Ruido(); e.s = in.readUTF(); e.lugar = in.readBoolean(); e.t = in.readFloat(); e.x = in.readFloat(); e.y = in.readFloat(); e.z = in.readFloat(); e.vol = in.readFloat(); e.tono = in.readFloat(); k.ruidos.add(e); }
        k.centro = new float[cuenta(in, 99999)][4]; for (float[] e : k.centro) for (int c = 0; c < 4; c++) e[c] = in.readFloat(); return k;
    }
    private static void matriz(Q q, float[] m, int j) {
        float l = (float) Math.sqrt(q.x * q.x + q.y * q.y + q.z * q.z + q.w * q.w), x = q.x / l, y = q.y / l, z = q.z / l, w = q.w / l;
        m[j] = 1 - 2 * (y * y + z * z); m[j + 1] = 2 * (x * y - w * z); m[j + 2] = 2 * (x * z + w * y); m[j + 4] = 2 * (x * y + w * z); m[j + 5] = 1 - 2 * (x * x + z * z); m[j + 6] = 2 * (y * z - w * x); m[j + 8] = 2 * (x * z - w * y); m[j + 9] = 2 * (y * z + w * x); m[j + 10] = 1 - 2 * (x * x + y * y);
    }
    /** How far the wheels have turned, from the way travelled. */
    static void rueda(Objeto q) { if (q.m.ruedas == 0) return; q.giro = new float[q.n]; Q r = new Q(); V f = new V(); for (int i = 1; i < q.n; i++) { int a = i * 8 - 8, b = i * 8; r.set(q.d[a + 4], q.d[a + 5], q.d[a + 6], q.d[a + 7]).rot(0, 0, -1, f); q.giro[i] = q.giro[i - 1] + ((q.d[b + 1] - q.d[a + 1]) * f.x + (q.d[b + 2] - q.d[a + 2]) * f.y + (q.d[b + 3] - q.d[a + 3]) * f.z) / q.m.radio; } }

    // --------------------------------------------------------------------------------- the film cans ----

    private static final Object LLAVE = new Object(); private static volatile Thread escribe;
    static File carpeta() { return new File(wallop.Plataforma.p.home(), "tomas"); }
    public static File lata(String esc) { return new File(carpeta(), esc + ".toma"); }
    public static File copia(String peli, int i) { return new File(carpeta(), "peli_" + peli + "_" + i + ".toma"); }
    public static boolean hay(String esc) { espera(); return lata(esc).isFile(); }
    /** A can that cannot be opened is thrown away, so that the scene can be shot again. */
    static void tira(File f) { if (f.isFile()) f.delete(); }
    /** Writes in the background; whoever wants to read waits for it. */
    public void guarda(final File f) { fondo(new Tarea() { @Override public void haz() throws IOException { escribe(f, empaqueta()); } }); }
    interface Tarea { void haz() throws IOException; }
    static void fondo(final Tarea q) { espera(); Thread h = new Thread(new Runnable() { @Override public void run() { synchronized (LLAVE) { try { q.haz(); } catch (IOException | RuntimeException e) { error = String.valueOf(e); } } } }, "toma"); escribe = h; h.start(); }
    /** The last thing that went wrong while writing (full disk…), or null. */
    public static volatile String error;
    static void escribe(File f, byte[] b) throws IOException { File d = f.getParentFile(); if (!d.isDirectory() && !d.mkdirs()) throw new IOException("no se puede crear " + d); File t = new File(f.getPath() + ".tmp"); try (FileOutputStream o = new FileOutputStream(t)) { o.write(b); } if (!t.renameTo(f)) { f.delete(); if (!t.renameTo(f)) throw new IOException("no se puede escribir " + f); } }
    static byte[] bytes(File f) throws IOException { byte[] b = new byte[(int) f.length()]; try (DataInputStream in = new DataInputStream(new FileInputStream(f))) { in.readFully(b); } return b; }
    public static void espera() { Thread h = escribe; if (h != null && h != Thread.currentThread()) { try { h.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } } }
    /** Null when there is none or it is damaged. */
    public static Toma abre(File f) { espera(); if (!f.isFile()) return null; try { return lee(bytes(f)); } catch (IOException | RuntimeException e) { return null; } }
    static boolean copia(File a, File b) { espera(); try { escribe(b, bytes(a)); return true; } catch (IOException e) { error = String.valueOf(e); return false; } }
}
