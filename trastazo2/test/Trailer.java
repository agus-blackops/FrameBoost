import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.List;
import juego.*;
import org.lwjgl.opengles.GLES30;
import wallop.gfx.Camara;
import wallop.math.*;

/**
 * Films the replays of the robot with cinema cameras, for the trailer.
 * Trailer ojea scene until file.png          contact sheet of the last 21 seconds before `until`
 * Trailer rueda shots.txt shot W H fps folder films one shot of the list: folder/shot.rgb and folder/shot.txt (what is heard and when), and folder/shot.pos (moment of the replay and where the star is)
 * Three kinds of shot: a scene (esc=oe1, libre:...), somebody posing on a set (esc=posa:film) and a screen of the game with its letters (esc=ficha:film casa=folder)
 */
public class Trailer {
    static final class Corta extends RuntimeException { }
    static Juego j; static float reloj; static final List<float[]> oido = new ArrayList<float[]>(); static final List<String> nombre = new ArrayList<String>();

    /** Plays the scene without drawing until that moment. */
    static void juega(String id, final float hasta, int modo) throws Exception {
        for (Peliculas.Pelicula p : Peliculas.TODAS) for (Peliculas.Escena e : p.escenas) if (e.id.equals(id)) {
            Puente.empieza(j, e); final juego.Robot r = new juego.Robot(j); final Puente.Oreja o = new Puente.Oreja(j); r.luego = new Runnable() { public void run() { o.apunta(j.pl.rep.reloj, nombre, oido); if (j.pl.rep.reloj >= hasta) throw new Corta(); } };
            try { Jugadas.juega(id, r, modo); r.espera(Math.min(5, hasta - j.pl.rep.reloj)); } catch (Corta c) { } return; }
        throw new IllegalArgumentException(id);
    }
    static float azimut(V c, V f) { return (float) Math.atan2(c.x - f.x, c.z - f.z); }
    static void abre(int w, int h) throws Exception { wallop.gfx.Rebote.espera = true; Sin.open(w, h); j = new Juego(); j.g.auto = false; j.tamano(w, h, Sin.fbo); j.inicia(); Puente.ciego(j, true); for (int i = 0; i < 12; i++) j.cuadro(1 / 30f); while (!j.son.listo) Thread.sleep(50); }

    public static void main(String[] a) throws Exception { if (a[0].equals("ojea")) ojea(a); else rueda(a); Runtime.getRuntime().halt(0); }

    static void ojea(String[] a) throws Exception {
        int W = 320, H = 180, N = 8; abre(W, H); if (a[1].startsWith("libre")) Puente.lio(j, a[1], Float.parseFloat(a[2]), oido, nombre); else juega(a[1], Float.parseFloat(a[2]), a.length > 4 ? Integer.parseInt(a[4]) : 0); Repeticion q = j.pl.rep; float t0 = q.desde(), t1 = q.reloj - .05f, paso = .5f; int n = (int) ((t1 - t0) / paso) + 1; BufferedImage m = new BufferedImage(W * N, H * ((n + N - 1) / N), BufferedImage.TYPE_INT_RGB); Graphics2D g = m.createGraphics(); g.setFont(new Font("SansSerif", Font.BOLD, 20)); q.empieza(j.pl, t0); V f = q.donde(t0, new V()), v = new V(), an = new V(f); float az = 0;
        for (int i = 0; i < n; i++) { float t = t0 + i * paso; for (int k = 0; k < 5; k++) { float u = t - paso + paso * (k + 1) / 5; if (u < t0) continue; j.pl.fx.update(paso / 5); q.dibuja(j.pl, u, j.r); } q.donde(t, f); v.set(f).sub(an); if (v.x * v.x + v.z * v.z > .1f) az = (float) Math.atan2(-v.x, -v.z); an.set(f); Puente.plano(j, f, az + .5f, 7, 1.6f); j.r.cam.fov = .95f; j.r.cam.lookAt(f); j.r.focus = 7; j.r.blur = 0; j.r.time = t; j.r.render(j.pl.fx); g.drawImage(Sin.grab(), i % N * W, i / N * H, null); String s = String.format(Locale.ROOT, "%.1f", t) + String.format(Locale.ROOT, "  (%.0f %.0f %.0f)", f.x, f.y, f.z); g.setColor(Color.BLACK); g.drawString(s, i % N * W + 7, i / N * H + 21); g.setColor(Color.YELLOW); g.drawString(s, i % N * W + 6, i / N * H + 20); }
        javax.imageio.ImageIO.write(m, "png", new File(a[3])); System.out.println(a[1] + " de " + t0 + " a " + t1);
    }

    /** "name key=value ..." */
    static Map<String, String> lee(String f, String n) throws IOException { for (String l : new String(java.nio.file.Files.readAllBytes(new File(f).toPath()), "UTF-8").split("\n")) { String[] p = l.trim().split("\\s+"); if (p[0].equals(n)) { Map<String, String> m = new HashMap<String, String>(); for (int i = 1; i < p.length; i++) { int k = p[i].indexOf('='); m.put(p[i].substring(0, k), p[i].substring(k + 1)); } return m; } } throw new IllegalArgumentException(n); }
    static float[] nums(Map<String, String> m, String k, String def) { String[] p = (m.containsKey(k) ? m.get(k) : def).split("[,:]"); float[] f = new float[p.length]; for (int i = 0; i < f.length; i++) f[i] = Float.parseFloat(p[i]); return f; }
    static float va(float[] f, float k) { return f.length == 1 ? f[0] : f[0] + (f[1] - f[0]) * k; }

    /** Keys: esc hasta modo | dur (s) t0 (when the replay starts) vel=time:speed,... | az d al fov (from,to) | cam=x,y,z,x,y,z (instead of az d al) | foco=x,y,z | sube (looks higher) sigue (damping) dof giro (roll) */
    static void rueda(String[] a) throws Exception {
        Map<String, String> m = lee(a[1], a[2]); int W = Integer.parseInt(a[3]), H = Integer.parseInt(a[4]), fps = Integer.parseInt(a[5]); String esc = m.get("esc"); if (esc.startsWith("ficha:") || esc.startsWith("posa:")) { sala(m, esc, W, H, fps, a[6] + "/" + a[2]); return; } abre(W, H); if (esc.startsWith("libre")) Puente.lio(j, esc, nums(m, "hasta", "8")[0], oido, nombre); else juega(esc, nums(m, "hasta", "999")[0], (int) nums(m, "modo", "0")[0]);
        Repeticion q = j.pl.rep; float dur = nums(m, "dur", "2")[0], t = nums(m, "t0", "0")[0], dt = 1f / fps, y = nums(m, "sube", "0")[0], sig = nums(m, "sigue", "9")[0]; float[] vel = nums(m, "vel", "0:1"), az = nums(m, "az", "0"), d = nums(m, "d", "5"), al = nums(m, "al", "1"), fov = nums(m, "fov", ".9"), giro = nums(m, "giro", "0"), dof = nums(m, "dof", ".6"), cam = nums(m, "cam", "0"), fo = nums(m, "foco", "0"), lado = nums(m, "lado", "0");
        String base = a[6] + "/" + a[2]; OutputStream o = new BufferedOutputStream(new FileOutputStream(base + ".rgb"), 1 << 22); PrintWriter w = new PrintWriter(base + ".txt", "UTF-8"), ps = new PrintWriter(base + ".pos", "UTF-8"); byte[] b = new byte[W * H * 3]; ByteBuffer px = ByteBuffer.allocateDirect(W * H * 4); boolean caza = m.containsKey("caza"); float arr = Math.min(1.2f, t); q.empieza(j.pl, t - arr); for (float u = t - arr; u < t; u += 1 / 60f) { j.pl.fx.update(1 / 60f); q.dibuja(j.pl, u, j.r); }   // the smoke that was already there
        V f = new V(), p = new V(), rg = new V(); q.donde(t, f); f.y += y; if (fo.length > 2) f.set(fo[0], fo[1], fo[2]); int N = Math.round(dur * fps); float ra = 0, tie = 0, ant = t;
        for (int i = 0; i < N; i++) {
            float u = i * dt, k = u / dur, e = k * k * (3 - 2 * k), v = vel[1]; for (int z = 0; z + 3 < vel.length; z += 2) if (u >= vel[z]) { float s = V.clamp((u - vel[z]) / Math.max(.001f, vel[z + 2] - vel[z]), 0, 1); v = vel[z + 1] + (vel[z + 3] - vel[z + 1]) * s; } ant = t; t = Math.min(q.reloj - .02f, t + dt * v); j.pl.fx.update(dt * v); q.dibuja(j.pl, t, j.r);
            for (int z = 0; z < oido.size(); z++) { float[] s = oido.get(z); if (s[0] > ant && s[0] <= t) { w.printf(Locale.ROOT, "%.4f %s %.3f %.3f %.3f %.3f%n", u, nombre.get(z), s[1], s[2], s[3], v); if (nombre.get(z).equals("explosion")) tie = Math.min(1, tie + .7f * Math.min(1, s[1] + s[2])); else if (s[1] + s[2] > .9f) tie = Math.min(1, tie + .12f); } }
            q.donde(t, p); ps.printf(Locale.ROOT, "%.4f %.2f %.2f %.2f%n", t, p.x, p.y, p.z); p.y += y; if (fo.length > 2) { if (fo.length > 5) p.set(fo[0] + (fo[3] - fo[0]) * e, fo[1] + (fo[4] - fo[1]) * e, fo[2] + (fo[5] - fo[2]) * e); else p.set(fo[0], fo[1], fo[2]); } f.lerp(p, V.damp(sig * Math.max(.35f, v), dt)); Camara c = j.r.cam; if (cam.length > 2) { if (cam.length > 5) c.pos.set(cam[0] + (cam[3] - cam[0]) * e, cam[1] + (cam[4] - cam[1]) * e, cam[2] + (cam[5] - cam[2]) * e); else c.pos.set(cam[0], cam[1], cam[2]); } else Puente.plano(j, f, va(az, k), va(d, e), va(al, e));
            tie *= Math.exp(-dt * 3.2f); float sh = tie * tie * .16f, r = i * 60f / fps; c.pos.x += Math.sin(r * 1.02f) * sh; c.pos.y += Math.sin(r * 1.23f + 1) * sh; V l = new V(f); c.rot.look(new V(f).sub(c.pos)); c.rot.rot(1, 0, 0, rg); l.mad(rg, va(lado, k)); c.lookAt(l); float g = va(giro, k) + (float) Math.sin(r * .8f) * sh * .2f; if (g != 0) c.rot.mul(c.rot, new Q().axis(0, 0, 1, g)); c.fov = va(fov, e); j.r.focus = c.pos.dist(f); j.r.blur = va(dof, k); j.r.aberration = .12f + tie * .5f; j.r.time = t; for (Actor x : Puente.gente(j)) x.dib.oculto = false; j.r.render(j.pl.fx);
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, Sin.fbo); px.clear(); GLES30.glReadPixels(0, 0, W, H, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, px); for (int yy = 0, z = 0; yy < H; yy++) { int s = (H - 1 - yy) * W * 4; for (int x = 0; x < W; x++, s += 4) { b[z++] = px.get(s); b[z++] = px.get(s + 1); b[z++] = px.get(s + 2); } } o.write(b);
        }
        o.close(); w.close(); ps.close(); System.out.println(a[2] + " " + N + " cuadros, acaba en " + t);
    }

    static byte[] copia(int W, int H, ByteBuffer px, byte[] b) { GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, Sin.fbo); px.clear(); GLES30.glReadPixels(0, 0, W, H, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, px); for (int y = 0, z = 0; y < H; y++) { int s = (H - 1 - y) * W * 4; for (int x = 0; x < W; x++, s += 4) { b[z++] = px.get(s); b[z++] = px.get(s + 1); b[z++] = px.get(s + 2); } } return b; }
    /** Keys: ropa=a,b,c... or dir=name, gesto | dur ini (seconds of posing before) vel | az (from the front) d al fov lado sube dof giro (from,to) | luz (of the lamp) cara (light from the camera) confeti=n bum=time,x,y,z,size (to the right, up and behind, seen from the camera) */
    static void sala(final Map<String, String> m, String esc, int W, int H, int fps, String base) throws Exception {
        String peli = esc.substring(esc.indexOf(':') + 1); if (m.containsKey("casa")) { final wallop.Plataforma b = wallop.Plataforma.p; Sin.open(W, H); wallop.Plataforma.p = new PlataformaPc() { public File home() { return new File(m.get("casa")); } }; j = new Juego(); j.g.auto = false; j.tamano(W, H, Sin.fbo); j.inicia(); Puente.ciego(j, true); for (int i = 0; i < 12; i++) j.cuadro(1 / 30f); } else abre(W, H);
        float dur = nums(m, "dur", ".5")[0], ini = nums(m, "ini", "1")[0], dt = 1f / fps; int N = Math.round(dur * fps); OutputStream o = new BufferedOutputStream(new FileOutputStream(base + ".rgb"), 1 << 22); PrintWriter w = new PrintWriter(base + ".txt", "UTF-8"); byte[] b = new byte[W * H * 3]; ByteBuffer px = ByteBuffer.allocateDirect(W * H * 4);
        if (esc.startsWith("ficha:")) { Puente.ficha(j, peli); Puente.ciego(j, false); for (int i = 0; i < 3; i++) { Thread.sleep(400); j.cuadro(0); } Puente.ficha(j, peli); for (int i = 0; i < N; i++) { j.cuadro(dt); o.write(copia(W, H, px, b)); } }
        else {
            Puente.posa(j, peli, m.containsKey("ropa") ? m.get("ropa").replace(',', ' ') : null, m.get("dir"), m.containsKey("gesto") ? m.get("gesto") : "saludo"); for (float u = 0; u < ini; u += 1 / 60f) Puente.vive(j, 1 / 60f);
            float[] e = Puente.entrada(j), az = nums(m, "az", "0"), d = nums(m, "d", "3.4"), al = nums(m, "al", ".1"), fov = nums(m, "fov", ".7"), lado = nums(m, "lado", "0"), dof = nums(m, "dof", ".7"), giro = nums(m, "giro", "0"), bum = nums(m, "bum", "9"), v = nums(m, "vel", "1"); float sube = nums(m, "sube", "1.15")[0], tie = 0; boolean[] ya = new boolean[bum.length]; V f = new V(), rg = new V();
            if (m.containsKey("confeti")) j.pl.fx.confeti(e[0], e[1] + 1.2f, e[2], (int) nums(m, "confeti", "0")[0]); float s0 = (float) Math.sin(e[3]), c0 = (float) Math.cos(e[3]);
            for (int i = 0; i < N; i++) {
                float u = i * dt, k = u / dur, q = k * k * (3 - 2 * k); for (int z = 0; z + 4 < bum.length; z += 5) if (!ya[z] && u >= bum[z]) { ya[z] = true; tie = 1; Puente.bum(j, e[0] + c0 * bum[z + 1] - s0 * bum[z + 3], e[1] + bum[z + 2], e[2] - s0 * bum[z + 1] - c0 * bum[z + 3], bum[z + 4]); w.printf(Locale.ROOT, "%.4f explosion 1 1 1 1%n", u); }
                Puente.vive(j, dt * va(v, k)); f.set(e[0], e[1] + sube, e[2]); Camara c = j.r.cam; float A = e[3] + va(az, q), D = va(d, q); c.pos.set(f).add((float) Math.sin(A) * D, va(al, q), (float) Math.cos(A) * D); tie *= Math.exp(-dt * 3.2f); float sh = tie * tie * .12f, r = i * 60f / fps; c.pos.x += Math.sin(r * 1.02f) * sh; c.pos.y += Math.sin(r * 1.23f + 1) * sh;
                c.rot.look(new V(f).sub(c.pos)); c.rot.rot(1, 0, 0, rg); c.lookAt(new V(f).mad(rg, va(lado, q))); float g = va(giro, q); if (g != 0) c.rot.mul(c.rot, new Q().axis(0, 0, 1, g)); c.fov = va(fov, q); j.r.focus = D; j.r.blur = va(dof, q); j.r.aberration = .12f + tie * .5f; j.r.time = j.pl.t;
                float l = (j.pl.env.noche() ? 5f : 1.5f) * nums(m, "luz", "1")[0], ca = nums(m, "cara", "0")[0]; if (ca > 0) j.r.light(c.pos.x, c.pos.y + .5f, c.pos.z, 6, ca, ca * .95f, ca * .9f); j.r.light(e[0] + s0 * 2.2f + c0 * 1.5f, e[1] + 2.3f, e[2] + c0 * 2.2f - s0 * 1.5f, 6, l, l * .95f, l * .88f); j.r.render(j.pl.fx); o.write(copia(W, H, px, b)); } }
        o.close(); w.close(); System.out.println(base + " " + N + " cuadros");
    }
}
