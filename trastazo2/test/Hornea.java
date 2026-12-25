import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import juego.*;
import wallop.gfx.*;
import wallop.math.*;

/** Bakes pictures that the menus use from the real game: prop thumbnails and film posters. */
public class Hornea {
    public static void main(String[] a) throws Exception { Rebote.espera = true; if (a[0].equals("atrezo")) atrezo(); else if (a[0].equals("ropa")) ropa(); else if (a[0].equals("icono")) icono(); else if (a[0].equals("portada")) cartel(a[1], Integer.parseInt(a[2]), Integer.parseInt(a[3]), Float.parseFloat(a[4]), Float.parseFloat(a[5]), new File(a[6])); else for (int i = 1; i < a.length; i++) cartel(a[i]); }
    static void atrezo() throws Exception {
        int S = 256; Sin.open(S, S); Renderer r = new Renderer(); r.quality = 2; r.w = r.h = S; r.target = Sin.fbo; r.init(); BufferedImage o = new BufferedImage(1024, 1280, BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); int n = Atrezo.CATALOGO.length;
        for (int i = 0; i < n + Reparto.TODOS.length; i++) {
            Plato p = new Plato(r, null); Ambiente e = p.env; e.clouds = 0; e.zenith = new float[]{.30f, .24f, .42f}; e.horizon = new float[]{.30f, .24f, .42f}; e.ground = new float[]{.3f, .26f, .36f}; e.fogDensity = 0; e.sunYaw = .7f; e.sunPitch = .8f; e.sun = new float[]{4, 3.8f, 3.4f}; e.halo = 0; e.exposure = .8f; e.vignette = 0; e.bloom = .04f; p.caja(0, -1, 0, 30, 1, 30, Mat.LISO, 1).col(.15f, .12f, .23f).bis(0); V c; float d;
            if (i < n) { String id = Atrezo.CATALOGO[i][0]; Cosa k = p.pon(id.equals("ladrillos") ? "ladrillo" : id, 0, 0, 0, id.equals("piano") ? 3.6f : .55f); if (id.equals("cristal")) k.t.get(0).col(.75f, .92f, 1f).cristal(.62f); if (id.equals("ladrillos")) for (int q = 1; q < 6; q++) { V v = new Q().axis(0, 1, 0, .55f).rot(q < 3 ? (q == 1 ? -.62f : .62f) : (q < 5 ? (q == 3 ? -.31f : .31f) : 0), 0, 0, new V()); p.pon("ladrillo", v.x, q < 3 ? 0 : (q < 5 ? .305f : .61f), v.z, .55f); } float s = 0; for (wallop.phys.Shape q : k.b.shapes) s = Math.max(s, (q.type == wallop.phys.Shape.HULL ? q.hull.radius : q.r + q.h) + (float) Math.sqrt(q.lx * q.lx + q.ly * q.ly + q.lz * q.lz)); c = new V(0, k.b.py, 0); if (id.equals("ladrillos")) { c.y = .45f; s = .85f; } if (k.id.equals("canon")) { c.y += .5f; s *= 1.25f; } if (k.id.equals("botella") || k.id.equals("dinamita")) s *= 1.05f; d = s * (k.coche != null ? 2.55f : 2.75f) + .1f; }
            else { Actor k = p.gente(Reparto.TODOS[i - n], 0, 0, 0, 3.1416f + .35f); k.pone("quieto", 9); c = new V(0, 1.12f, 0); d = 1.5f; for (int q = 0; q < 30; q++) p.dibuja(1 / 30f, 1); }
            p.lista(); p.dibuja(1 / 30f, 1); r.cam.fov = .82f; r.cam.near = .02f; float pi = i < n ? .42f : .06f; r.cam.pos.set(c.x + d * (float) (Math.sin(.35) * Math.cos(pi)), c.y + d * (float) Math.sin(pi), c.z + d * (float) (Math.cos(.35) * Math.cos(pi))); r.cam.lookAt(c); r.render(null); r.render(null); Image m = Sin.grab().getScaledInstance(126, 126, Image.SCALE_AREA_AVERAGING); int x = i % 8 * 128 + 1, y = i / 8 * 128 + 1; g.setClip(new RoundRectangle2D.Float(x, y, 126, 126, 26, 26)); g.drawImage(m, x, y, null); p.w.clear();
        }
        g.dispose(); javax.imageio.ImageIO.write(o, "png", new File("assets/ui/atrezo.png")); System.out.println("atrezo " + (n + Reparto.TODOS.length));
    }
    /** Every garment on somebody, and the portraits of the directors in the last row, over nothing. */
    static void ropa() throws Exception {
        int S = 512; Sin.open(S, S); Renderer r = new Renderer(); r.quality = 2; r.w = r.h = S; r.target = Sin.fbo; r.init(); r.rebote.activo = false; Mallas.make(); BufferedImage o = new BufferedImage(1024, 1024, BufferedImage.TYPE_INT_ARGB); int cel = 0; wallop.anim.Pose q = new wallop.anim.Pose(); Ambiente e = r.env; e.clouds = 0; e.zenith = new float[]{.42f, .42f, .52f}; e.horizon = new float[]{.42f, .40f, .46f}; e.ground = new float[]{.40f, .34f, .30f}; e.fogDensity = 0; e.sunYaw = .75f; e.sunPitch = .65f; e.sun = new float[]{4.2f, 3.9f, 3.5f}; e.halo = 0; e.exposure = .85f; e.vignette = 0; e.bloom = 0; e.saturation = 1.1f; e.ao = 0; r.grano = 0;
        for (int c = 0; c < 7; c++) { if (c == 6) cel = 56; int m = c == 6 ? Directores.TODOS.length : Vestuario.TODO[c].length; for (int i = 0; i < m; i++, cel++) {
            Piel.Dibujo d = new Piel.Dibujo(); Vestuario.Look l = new Vestuario.Look(); if (c != Vestuario.CABEZA) l.p[Vestuario.CABEZA] = 0; if (c == Vestuario.CABEZA) l.p[Vestuario.CARA] = 0; if (c == 0) l.p[Vestuario.TRAJE] = 1; if (c < 6) { l.p[c] = i; if (c == Vestuario.TRAJE) { String id = Vestuario.TODO[c][i].id; if (id.equals("esqueleto") || id.equals("etiqueta") || id.equals("galaxia")) l.c[0] = 13; if (id.equals("camuflaje")) l.c[0] = 9; } Vestuario.viste(d, r, l); } else { Reparto.Ficha f = Reparto.ficha(Directores.TODOS[i].tipo); d.piel = r.piel(f.piel); d.pal = Reparto.colores(f, 3); d.pattern = f.dibujo; }
            float alto = c == 0 ? .95f : (c == Vestuario.TRAJE || c == Vestuario.ESPALDA ? 1.08f : (c == Vestuario.CABEZA ? 1.72f : (c == 6 ? 1.52f : 1.64f))), vis = c == 0 ? 2.05f : (c == Vestuario.TRAJE ? 1.12f : (c == Vestuario.ESPALDA ? 1.5f : (c == Vestuario.CABEZA ? .84f : (c == 6 ? .80f : .62f)))), g = c == Vestuario.ESPALDA ? -.55f : 3.1416f + .38f; BufferedImage[] im = new BufferedImage[2];
            for (int b = 0; b < 2; b++) {
                r.statics = new Lote(); float k = b; r.begin(); r.statics.add(Mallas.CAJA, 0, 0, -6, 0, 0, 0, 1, 30, 30, .5f, 0, Mat.LISO, k, k, k, 1, 0, 0, b == 0 ? 0 : 6, 0); wallop.anim.Gestos.quieto(q.a, 1, 1); q.solve(); q.root.set(0, 0, 0); q.rot.axis(0, 1, 0, g); q.place(true); q.skin(d.bones); d.x = 0; d.y = .95f; d.z = 0; d.r = 3; d.face[2] = .7f; r.chars.add(d); r.cam.fov = .30f; r.cam.near = .1f; float dist = vis * .5f / (float) Math.tan(.15f); r.cam.pos.set(0, alto + dist * .06f, dist); r.cam.lookAt(new V(0, alto, 0)); r.time = 1; r.render(null); r.render(null); im[b] = Sin.grab(); }
            int x0 = cel % 8 * 128, y0 = cel / 8 * 128; float ref = 0; for (int v = 4; v < 20; v++) for (int u = 4; u < 20; u++) ref += ((im[1].getRGB(u, v) >> 8 & 255) - (im[0].getRGB(u, v) >> 8 & 255)) / 256f; for (int y = 0; y < 128; y++) for (int x = 0; x < 128; x++) { float[] n = new float[3], w = new float[3]; for (int v = 0; v < 4; v++) for (int u = 0; u < 4; u++) { int A = im[0].getRGB(x * 4 + u, y * 4 + v), B = im[1].getRGB(x * 4 + u, y * 4 + v); for (int h = 0; h < 3; h++) { n[h] += (A >> 16 - 8 * h & 255) / 16f; w[h] += (B >> 16 - 8 * h & 255) / 16f; } }
                float al = 1 - Math.max(0, Math.min(1, ((w[0] - n[0]) + (w[1] - n[1]) + (w[2] - n[2])) / 3 / ref)); al = (al - .07f) / .93f; if (al < .02f) al = 0; if (al > .97f) al = 1; int rgb = 0; for (int h = 0; h < 3; h++) rgb = rgb << 8 | Math.max(0, Math.min(255, Math.round(al > 0 ? n[h] / al : 60))); o.setRGB(x0 + x, y0 + y, Math.round(al * 255) << 24 | rgb); }
        } if (c < 6) System.out.println(Vestuario.NOMBRE[c] + " hasta " + cel); }
        javax.imageio.ImageIO.write(o, "png", new File("assets/ui/ropa.png"));
    }
    /** The star on a black and on a white wall, with and without them, for tools/icono.py to cut out. */
    static void icono() throws Exception {
        int S = 1024; Sin.open(S, S); Renderer r = new Renderer(); r.quality = 2; r.w = r.h = S; r.target = Sin.fbo; r.init(); r.rebote.activo = false;
        for (int i = 0; i < 4; i++) {
            Plato p = new Plato(r, null); Ambiente e = p.env; e.clouds = 0; e.zenith = new float[]{.42f, .42f, .52f}; e.horizon = new float[]{.42f, .40f, .46f}; e.ground = new float[]{.40f, .34f, .30f}; e.fogDensity = 0; e.sunYaw = .75f; e.sunPitch = .65f; e.sun = new float[]{4.2f, 3.9f, 3.5f}; e.halo = 0; e.exposure = .85f; e.vignette = 0; e.bloom = 0; e.saturation = 1.12f; float b = i < 2 ? 0 : 1; p.caja(0, 0, -7, 30, 30, .5f, Mat.LISO, 1).col(b, b, b).bis(0); p.lista(); p.dibuja(1 / 30f, 1);
            if (i % 2 == 0) { float[] g = new float[wallop.anim.Pose.N]; wallop.anim.Gestos.aspas(g, 1.13f); wallop.anim.Pose q = new wallop.anim.Pose(); System.arraycopy(g, 0, q.a, 0, g.length); q.solve(); q.placeAt(new V(0, 0, 0), new Q().euler(-.30f, 3.1416f + .30f, .22f)); Piel.Dibujo t = new Piel.Dibujo(); Vestuario.viste(t, r, new Vestuario.Look()); q.skin(t.bones); t.r = 3; float[] fa = {0, .95f, .5f, .2f, .9f, 1, 0, 0}; System.arraycopy(fa, 0, t.face, 0, 8); r.chars.add(t); }
            r.cam.fov = .62f; r.cam.pos.set(.35f, .30f, 2.5f); r.cam.lookAt(new V(.02f, .42f, 0)); r.time = p.t; r.render(null); r.render(null); Sin.save("build/icono" + i + ".png"); p.w.clear();
        }
    }
    /** The star in mid-air in front of each set, upright like a poster. */
    static void cartel(String id) throws Exception { cartel(id, 512, 768, 0, 2.75f, new File("assets/ui/cartel_" + id + ".jpg")); }
    /** The same for any size, with the star bx metres to the right and lejos metres away (store pages). */
    static void cartel(String id, int W, int H, float lado, float lejos, File sale) throws Exception {
        Sin.open(W, H); Renderer r = new Renderer(); r.quality = 2; r.w = W; r.h = H; r.target = Sin.fbo; r.init(); Plato p = new Plato(r, null); Platos.monta(p, id); p.lista(); V cam, mira, boom; float[] g = new float[wallop.anim.Pose.N]; float pi, ya, ro, d = lejos, bx = lado, by = -.1f, k = 1.2f; int n = 13;
        switch (id) {
            case "oeste": cam = new V(3.4f, 1.0f, 21); mira = new V(-1.6f, 5.2f, -4); boom = new V(-3.4f, 1.2f, 3); wallop.anim.Gestos.aspas(g, 1.13f); pi = -.35f; ya = .25f; ro = .30f; break;
            case "neon": cam = new V(-1.4f, .8f, 15); mira = new V(1.4f, 5.4f, -10); boom = new V(2.6f, 1.4f, -6); wallop.anim.Gestos.aspas(g, 2.2f); pi = -.55f; ya = -.35f; ro = -.5f; k = 1.4f; break;
            case "castillo": cam = new V(2.6f, .9f, 38); mira = new V(-.6f, 5.6f, 17); boom = new V(-1.2f, 2.0f, 13); wallop.anim.Gestos.salto(g, 4, .4f); pi = -.25f; ya = -.35f; ro = -.4f; k = 1.5f; break;
            case "luna": cam = new V(-3.2f, .8f, 18); mira = new V(5.2f, 7.4f, -10); boom = new V(6, 1.2f, -2); wallop.anim.Gestos.aspas(g, .4f); pi = .35f; ya = .3f; ro = .55f; k = 1.4f; break;
            case "tiesos": cam = new V(-3.4f, .9f, 9.5f); mira = new V(2.6f, 5.0f, -14); boom = new V(3.4f, 1.2f, -8); wallop.anim.Gestos.salto(g, 3, 1.1f); pi = -.35f; ya = -.3f; ro = -.35f; k = 1.1f; break;
            case "nieve": cam = new V(1.4f, .9f, 13); mira = new V(-3.6f, 8.2f, -18); boom = new V(-6.5f, 1.4f, -4); wallop.anim.Gestos.aspas(g, .9f); pi = .30f; ya = .35f; ro = .45f; k = 1.2f; break;
            default: cam = new V(3.4f, 2.3f, 9.5f); mira = new V(-1.8f, 8.0f, -12); boom = new V(-4.2f, 5.0f, -8); wallop.anim.Gestos.salto(g, -3, 1.6f); pi = -.4f; ya = .4f; ro = .35f; k = 1.4f; }
        for (int i = 0; i < 20; i++) p.dibuja(1 / 30f, 1); p.explota(boom.x, boom.y, boom.z, k, false); for (int i = 0; i < n; i++) { p.paso(1 / 60f); p.dibuja(1 / 60f, 1); }
        r.cam.fov = 1.02f; r.cam.pos.set(cam); r.cam.lookAt(mira); r.cam.update(W / (float) H); V f = r.cam.fwd, c = new V(cam).mad(f, d).mad(r.cam.right, bx).mad(r.cam.up, by - .35f); float yc = (float) Math.atan2(cam.x - c.x, cam.z - c.z) + 3.1416f; wallop.anim.Pose q = new wallop.anim.Pose(); System.arraycopy(g, 0, q.a, 0, g.length); q.solve(); q.placeAt(c, new Q().euler(pi, yc + ya, ro)); Piel.Dibujo t = new Piel.Dibujo(); Vestuario.viste(t, r, new Vestuario.Look()); q.skin(t.bones); t.x = c.x; t.y = c.y; t.z = c.z; float[] fa = {0, .95f, .5f, .2f, .9f, 1, 0, 0}; System.arraycopy(fa, 0, t.face, 0, 8);
        p.dibuja(1 / 60f, 1); r.chars.add(t); V luz = new V(cam).mad(r.cam.right, -1.2f).mad(r.cam.up, .8f); float lz = id.equals("neon") ? 5 : (id.equals("luna") ? 3 : id.equals("tiesos") ? 3.6f : 1.2f); r.light(luz.x, luz.y, luz.z, 6, lz, lz * .92f, lz * .84f); r.focus = d; r.blur = .30f; r.time = p.t; r.env.vignette = .42f; r.env.saturation *= 1.08f; r.render(p.fx); r.render(p.fx);
        BufferedImage im = Sin.grab(); javax.imageio.ImageWriter w = javax.imageio.ImageIO.getImageWritersByFormatName("jpg").next(); javax.imageio.ImageWriteParam u = w.getDefaultWriteParam(); u.setCompressionMode(2); u.setCompressionQuality(.9f); try (javax.imageio.stream.FileImageOutputStream o = new javax.imageio.stream.FileImageOutputStream(borra(sale))) { w.setOutput(o); w.write(null, new javax.imageio.IIOImage(im, null, null), u); } System.out.println("cartel " + id);
    }
    static File borra(File f) { f.delete(); return f; }
}
