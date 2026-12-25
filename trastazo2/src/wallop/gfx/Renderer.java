package wallop.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import wallop.Plataforma;
import wallop.math.M4;
import wallop.math.V;

/**
 * Wallop graphics. A frame: shadow maps, the scene in HDR, ambient occlusion, bloom, sun rays, the final grade,
 * edge smoothing, and the interface on top.
 */
public final class Renderer {
    /** 0 low, 1 medium, 2 high. */
    public int quality = 2;
    /** Size of the 3D image against the screen; the game lowers it when frames take too long. */
    public float scale = 1f;
    public final Camara cam = new Camara();
    /** Light that bounces around the set. */
    public final Rebote rebote = new Rebote();
    public Ambiente env = new Ambiente();
    public Lote statics = new Lote();
    public final Lote dyn = new Lote(), glass = new Lote();
    public final ArrayList<Piel.Dibujo> chars = new ArrayList<>();
    public float time;
    /** Lens: focus distance and strength of the blur (0 = everything sharp); colour fade over the picture; aberration. */
    public float focus = 6f, blur = 0f, aberration = 0f; public final float[] fade = {0, 0, 0, 0};
    public int w, h, target;                      // screen size and the framebuffer that shows it
    public boolean hdr, ready;
    public String info = "";
    public int drawn, calls;

    private final HashMap<String, Piel> pieles = new HashMap<>();
    /** Film grain, and how much it looks like an old video tape. */
    public static final float GRANO = .022f; public float grano = GRANO, cinta;
    private int pObj, pObjSh, pChar, pCharSh, pSky, pMark, pPart, pWater, pAo, pAoB, pDown, pUp, pRays, pFinal, pFxaa;
    private final HashMap<Long, Integer> locs = new HashMap<>();
    private int inst, empty, quadInst, vMark, vPart, bMark, bPart, vWater, nWater, bWater;
    private int texA, texN, texChispas, texMarcas, texFluidos, tCol, tProf, fCopia;
    private FloatBuffer buf = floats(20 * 4096);
    // targets
    private int sw, sh, shSize, fShadow, tShadow, fScene, tScene, tDepth, fAo, tAo, fAo2, tAo2, fLdr, tLdr, fRays, tRays;
    private final int[] fBl = new int[6], tBl = new int[6], bw = new int[6], bh = new int[6];
    private final float[][] shVp = {new float[16], new float[16]};
    private final float[] shBoth = new float[32], planes = new float[24], lp = new float[32], lc = new float[32], zero = new float[32];
    private final ArrayList<float[]> lights = new ArrayList<>();
    private int nLights;
    private final V sun = new V();
    /** Lamps and blasts that cast shadows: place, reach, strength, when they were drawn. Each one fills six pictures of the sheet. */
    private final float[][] plaza = new float[3][6]; private final float[] sp = new float[12]; private int fLuz, tLuz, lado, turnoLuz, plazas; private float tPlazas; private boolean sinBrillo, alumbrado;
    /** How many lamps may cast shadows (-1: what the quality allows). */
    public int sombras = -1;
    private int frame;

    static FloatBuffer floats(int n) { return ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); }

    public Piel piel(String name) {
        Piel p = pieles.get(name);
        if (p == null) { p = new Piel(name); if (ready) p.upload(); else p.load(); pieles.put(name, p); }
        return p;
    }
    public void light(float x, float y, float z, float radius, float r, float g, float b) {
        if (nLights == lights.size()) lights.add(new float[8]);
        float[] l = lights.get(nLights++); l[0] = x; l[1] = y; l[2] = z; l[3] = radius; l[4] = r; l[5] = g; l[6] = b;
        float dx = x - cam.pos.x, dy = y - cam.pos.y, dz = z - cam.pos.z; l[7] = (r + g + b) * radius * radius / (4f + dx * dx + dy * dy + dz * dz);
    }

    int luces() { return nLights; }
    float[] luz(int i) { return lights.get(i); }

    // ------------------------------------------------------------------------------------- setup ----

    private static int prog(String vs, String fs) { String h = GL.gl.header(); return GL.gl.program(h + vs, h + fs); }
    private int u(int p, String n) {
        long k = ((long) p << 32) ^ n.hashCode(); Integer v = locs.get(k);
        if (v == null) { v = GL.gl.uniform(p, n); locs.put(k, v); }
        return v;
    }

    /** Creates everything on the GPU; called again if the phone throws the context away. */
    public void init() {
        GL g = GL.gl; locs.clear(); rebote.olvida(); fShadow = fScene = fLuz = 0; shSize = lado = 0; sw = 0;
        String ver = g.string(GL.VERSION), ext = g.string(GL.EXTENSIONS);
        hdr = !ver.contains("ES") || ver.contains("ES 3.2") || ext.contains("EXT_color_buffer_float") || ext.contains("EXT_color_buffer_half_float");
        info = ver + " · " + g.string(GL.RENDERER);
        pObj = prog(Glsl.OBJ_VS, Glsl.OBJ_FS); pObjSh = prog(Glsl.OBJ_SH_VS, Glsl.NULL_FS); pChar = prog(Glsl.CHAR_VS, Glsl.CHAR_FS); pCharSh = prog(Glsl.CHAR_SH_VS, Glsl.NULL_FS);
        pSky = prog(Glsl.SKY_VS, Glsl.SKY_FS); pMark = prog(Glsl.MARK_VS, Glsl.MARK_FS); pPart = prog(Glsl.PART_VS, Glsl.PART_FS); pWater = prog(Glsl.WATER_VS, Glsl.WATER_FS);
        pAo = prog(Glsl.FULL_VS, Glsl.AO_FS); pAoB = prog(Glsl.FULL_VS, Glsl.AOBLUR_FS); pDown = prog(Glsl.FULL_VS, Glsl.DOWN_FS); pUp = prog(Glsl.FULL_VS, Glsl.UP_FS); pRays = prog(Glsl.FULL_VS, Glsl.RAYS_FS); pFinal = prog(Glsl.FULL_VS, Glsl.FINAL_FS); pFxaa = prog(Glsl.FULL_VS, Glsl.FXAA_FS);
        Mallas.make();
        inst = g.buffer(); empty = g.vao();
        for (Mesh m : Mesh.all) if (m != null) { if (m.suelta) m.vao = 0; else m.upload(inst); }
        for (Piel p : pieles.values()) p.upload();
        bMark = g.buffer(); vMark = quads(bMark); bPart = g.buffer(); vPart = quads(bPart);
        water();
        textures();
        texChispas = picture("ui/chispas.png", true); texMarcas = picture("ui/marcas.png", true); texFluidos = picture("ui/fluidos.png", true, quality == 0);
        ready = true;
        check("init");
    }
    private int quads(int b) {
        GL g = GL.gl; int v = g.vao(); g.bindVao(v); g.bindBuffer(GL.ARRAY, b);
        for (int i = 0; i < 4; i++) { g.attrib(i, 4, GL.FLOAT, false, 64, i * 16); g.enableAttrib(i); g.divisor(i, 1); }
        g.bindVao(0); return v;
    }
    private void water() {
        // rings around the camera that get wider with the distance
        GL g = GL.gl; int n = quality == 0 ? 56 : 112, m = quality == 0 ? 60 : 108; float[] c = new float[n + 1]; float q = (float) Math.pow(1100 / .35, 1.0 / (n - 1)); c[0] = 0; for (int i = 1; i <= n; i++) c[i] = .35f * (float) Math.pow(q, i - 1);
        FloatBuffer f = floats(n * m * 12); for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) { double a = j * 6.283185307 / m, b = ((j + 1) % m) * 6.283185307 / m; float ax = (float) Math.cos(a), ay = (float) Math.sin(a), bx = (float) Math.cos(b), by = (float) Math.sin(b), r = c[i], R = c[i + 1]; f.put(ax * r).put(ay * r).put(ax * R).put(ay * R).put(bx * R).put(by * R).put(ax * r).put(ay * r).put(bx * R).put(by * R).put(bx * r).put(by * r); }
        f.flip(); nWater = n * m * 6; vWater = g.vao(); g.bindVao(vWater); bWater = g.buffer(); g.bindBuffer(GL.ARRAY, bWater); g.data(GL.ARRAY, f, GL.STATIC_DRAW); g.attrib(0, 2, GL.FLOAT, false, 8, 0); g.enableAttrib(0); g.bindVao(0);
    }
    private static Plataforma.Imagen mitad(Plataforma.Imagen a) {
        Plataforma.Imagen m = new Plataforma.Imagen(); m.w = a.w / 2; m.h = a.h / 2; m.argb = new int[m.w * m.h];
        for (int y = 0; y < m.h; y++) for (int x = 0; x < m.w; x++) { int o = 0, p = y * 2 * a.w + x * 2, q = a.argb[p], r = a.argb[p + 1], s = a.argb[p + a.w], t = a.argb[p + a.w + 1]; for (int k = 0; k < 32; k += 8) o |= ((q >>> k & 255) + (r >>> k & 255) + (s >>> k & 255) + (t >>> k & 255) + 2 >> 2) << k; m.argb[y * m.w + x] = o; }
        return m;
    }
    private void textures() {
        GL g = GL.gl; int n = Mat.FILE.length, S = quality == 0 ? 256 : 512;
        texA = array(S, n); texN = array(S, n);
        ByteBuffer a = ByteBuffer.allocateDirect(S * S * 4), b = ByteBuffer.allocateDirect(S * S * 4);
        for (int i = 0; i < n; i++) {
            Plataforma.Imagen A = Plataforma.p.image("tex/" + Mat.FILE[i] + "_a.jpg"), N = Plataforma.p.image("tex/" + Mat.FILE[i] + "_n.jpg"), M = Plataforma.p.image("tex/" + Mat.FILE[i] + "_m.jpg");
            int k = A.w / S; a.clear(); b.clear(); double m0 = 0, m1 = 0, m2 = 0, m3 = 0;
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                int r = 0, gg = 0, bb = 0, nx = 0, ny = 0, ro = 0, ma = 0, ao = 0;
                for (int j = 0; j < k; j++) for (int q = 0; q < k; q++) { int o = (y * k + j) * A.w + x * k + q, c = A.argb[o], e = N.argb[o], m = M.argb[o]; r += c >> 16 & 255; gg += c >> 8 & 255; bb += c & 255; nx += e >> 16 & 255; ny += e >> 8 & 255; ro += e & 255; ma += m >> 16 & 255; ao += m >> 8 & 255; }
                int z = k * k; m0 += (double) r * r; m1 += (double) gg * gg; m2 += (double) bb * bb; m3 += ma; a.put((byte) (r / z)).put((byte) (gg / z)).put((byte) (bb / z)).put((byte) (ma / z)); b.put((byte) (nx / z)).put((byte) (ny / z)).put((byte) (ro / z)).put((byte) (ao / z));
            }
            double q2 = 1.0 / ((double) k * k * k * k * 65025 * S * S); Rebote.MEDIA[i * 4] = (float) (m0 * q2); Rebote.MEDIA[i * 4 + 1] = (float) (m1 * q2); Rebote.MEDIA[i * 4 + 2] = (float) (m2 * q2); Rebote.MEDIA[i * 4 + 3] = (float) (m3 / ((double) k * k * 255 * S * S));
            a.flip(); b.flip();
            g.bindTexture(GL.TEX2DA, texA); g.sub3D(GL.TEX2DA, 0, 0, 0, i, S, S, 1, GL.RGBA, GL.UBYTE, a);
            g.bindTexture(GL.TEX2DA, texN); g.sub3D(GL.TEX2DA, 0, 0, 0, i, S, S, 1, GL.RGBA, GL.UBYTE, b);
        }
        g.bindTexture(GL.TEX2DA, texA); g.mipmap(GL.TEX2DA); g.bindTexture(GL.TEX2DA, texN); g.mipmap(GL.TEX2DA);
    }
    private int array(int S, int n) {
        GL g = GL.gl; int t = g.texture(); g.bindTexture(GL.TEX2DA, t); g.image3D(GL.TEX2DA, 0, GL.RGBA8, S, S, n, GL.RGBA, GL.UBYTE, null);
        g.param(GL.TEX2DA, GL.MIN, GL.LINEAR_MIP); g.param(GL.TEX2DA, GL.MAG, GL.LINEAR); g.param(GL.TEX2DA, GL.WRAP_S, GL.REPEAT); g.param(GL.TEX2DA, GL.WRAP_T, GL.REPEAT);
        if (g.string(GL.EXTENSIONS).contains("texture_filter_anisotropic") || !g.string(GL.VERSION).contains("ES")) g.param(GL.TEX2DA, GL.ANISO, quality == 0 ? 2 : (quality == 1 ? 4 : 8));
        g.error(); return t;
    }
    /** Loads an image as a texture. */
    public int picture(String asset, boolean mip) { return picture(asset, mip, false); }
    /** mitad: at half its size, to save memory. */
    public int picture(String asset, boolean mip, boolean mitad) {
        GL g = GL.gl; Plataforma.Imagen m = Plataforma.p.image(asset); if (mitad) m = mitad(m); ByteBuffer b = ByteBuffer.allocateDirect(m.w * m.h * 4);
        for (int c : m.argb) b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24));
        b.flip(); int t = g.texture(); g.bindTexture(GL.TEX2D, t); g.image2D(GL.TEX2D, 0, GL.RGBA8, m.w, m.h, GL.RGBA, GL.UBYTE, b);
        if (mip) g.mipmap(GL.TEX2D);
        g.param(GL.TEX2D, GL.MIN, mip ? GL.LINEAR_MIP : GL.LINEAR); g.param(GL.TEX2D, GL.MAG, GL.LINEAR); g.param(GL.TEX2D, GL.WRAP_S, GL.CLAMP); g.param(GL.TEX2D, GL.WRAP_T, GL.CLAMP);
        return t;
    }
    static void check(String where) { int e = GL.gl.error(); if (e != 0) throw new RuntimeException("GL 0x" + Integer.toHexString(e) + " en " + where); }

    private int tex(int fmt, int w, int h, int f, int t, int filter) {
        GL g = GL.gl; int x = g.texture(); g.bindTexture(GL.TEX2D, x); g.image2D(GL.TEX2D, 0, fmt, w, h, f, t, null);
        g.param(GL.TEX2D, GL.MIN, filter); g.param(GL.TEX2D, GL.MAG, filter); g.param(GL.TEX2D, GL.WRAP_S, GL.CLAMP); g.param(GL.TEX2D, GL.WRAP_T, GL.CLAMP); return x;
    }
    private int fboOf(int color, int depth) {
        GL g = GL.gl; int f = g.fbo(); g.bindFbo(GL.FBO, f);
        if (color != 0) g.attach(GL.FBO, GL.COLOR0, color); else g.noColor();
        if (depth != 0) g.attach(GL.FBO, GL.DEPTH_ATT, depth);
        int s = g.status(); if (s != GL.COMPLETE) throw new RuntimeException("framebuffer 0x" + Integer.toHexString(s)); return f;
    }
    private void targets() {
        GL g = GL.gl;
        int S = quality == 0 ? 1024 : (quality == 1 ? 1536 : 2048);
        if (shSize != S) {
            if (fShadow != 0) { g.deleteFbo(fShadow); g.deleteTexture(tShadow); }
            shSize = S; tShadow = tex(GL.DEPTH24, S * 2, S, GL.DEPTH, GL.UINT, GL.LINEAR); g.param(GL.TEX2D, GL.COMPARE_MODE, GL.COMPARE_REF); g.param(GL.TEX2D, GL.COMPARE_FUNC, GL.LEQUAL); fShadow = fboOf(0, tShadow);
        }
        int nw = Math.max(160, Math.round(w * scale)), nh = Math.max(90, Math.round(h * scale));
        if (nw == sw && nh == sh) return;
        if (fScene != 0) { for (int f : new int[]{fScene, fAo, fAo2, fLdr, fRays}) g.deleteFbo(f); for (int t : new int[]{tScene, tDepth, tAo, tAo2, tLdr, tRays}) g.deleteTexture(t); for (int i = 0; i < 6; i++) { g.deleteFbo(fBl[i]); g.deleteTexture(tBl[i]); } }
        sw = nw; sh = nh; int fc = hdr ? GL.R11F : GL.RGBA8, ff = hdr ? GL.RGB : GL.RGBA, ft = hdr ? GL.HALF : GL.UBYTE;
        tScene = tex(fc, sw, sh, ff, ft, GL.LINEAR); tDepth = tex(GL.DEPTH24, sw, sh, GL.DEPTH, GL.UINT, GL.NEAREST);
        try { fScene = fboOf(tScene, tDepth); } catch (RuntimeException e) { hdr = false; g.deleteTexture(tScene); fc = GL.RGBA8; ff = GL.RGBA; ft = GL.UBYTE; tScene = tex(fc, sw, sh, ff, ft, GL.LINEAR); fScene = fboOf(tScene, tDepth); }
        int aw = Math.max(1, sw / 2), ah = Math.max(1, sh / 2);
        tAo = tex(GL.RGBA8, aw, ah, GL.RGBA, GL.UBYTE, GL.LINEAR); fAo = fboOf(tAo, 0); tAo2 = tex(GL.RGBA8, aw, ah, GL.RGBA, GL.UBYTE, GL.LINEAR); fAo2 = fboOf(tAo2, 0);
        tRays = tex(GL.RGBA8, Math.max(1, sw / 4), Math.max(1, sh / 4), GL.RGBA, GL.UBYTE, GL.LINEAR); fRays = fboOf(tRays, 0);
        tLdr = tex(GL.RGBA8, sw, sh, GL.RGBA, GL.UBYTE, GL.LINEAR); fLdr = fboOf(tLdr, 0);
        int x = sw, y = sh; for (int i = 0; i < 6; i++) { x = Math.max(1, x / 2); y = Math.max(1, y / 2); bw[i] = x; bh[i] = y; tBl[i] = tex(fc, x, y, ff, ft, GL.LINEAR); fBl[i] = fboOf(tBl[i], 0); }
        if (fCopia != 0) { g.deleteFbo(fCopia); g.deleteTexture(tCol); g.deleteTexture(tProf); fCopia = 0; }
        if (quality > 0) { tCol = tex(fc, sw, sh, ff, ft, GL.LINEAR); tProf = tex(GL.DEPTH24, sw, sh, GL.DEPTH, GL.UINT, GL.NEAREST); fCopia = fboOf(tCol, tProf); }
        check("targets");
    }

    // ------------------------------------------------------------------------------------- frame ----

    public void begin() { dyn.clear(); glass.clear(); chars.clear(); nLights = 0; alumbrado = false; }

    public void render(Chispas fx) {
        GL g = GL.gl; frame++; drawn = calls = 0;
        targets();
        cam.update(w / (float) h);
        float cp = (float) Math.cos(env.sunPitch); sun.set((float) Math.sin(env.sunYaw) * cp, (float) Math.sin(env.sunPitch), (float) Math.cos(env.sunYaw) * cp).norm();
        for (Piel.Dibujo d : chars) { manos(d); viento(d); } if (fx != null && !alumbrado) { alumbrado = true; fx.alumbra(this); }
        rebote.camX = cam.pos.x; rebote.camY = cam.pos.y; rebote.camZ = cam.pos.z; rebote.mira(this);
        shadows(); pickLights(); lamparas();
        // scene
        g.bindFbo(GL.FBO, fScene); g.viewport(0, 0, sw, sh);
        g.enable(GL.DEPTH_TEST); g.depthFunc(GL.LEQUAL); g.depthMask(true); g.enable(GL.CULL_FACE); g.cull(GL.BACK); g.disable(GL.BLEND);
        g.clearColor(0, 0, 0, 1); g.clear(GL.COLOR_BIT | GL.DEPTH_BIT);
        frustum(cam.vp); g.active(10); g.bindTexture(GL.TEX2D, plazas > 0 ? tLuz : tShadow);
        g.active(0); g.bindTexture(GL.TEX2DA, texA); g.active(1); g.bindTexture(GL.TEX2DA, texN); g.active(2); g.bindTexture(GL.TEX2D, tShadow);
        g.use(pObj); common(pObj); g.u1i(u(pObj, "uTA"), 0); g.u1i(u(pObj, "uTN"), 1); g.u4fv(u(pObj, "uMat[0]"), Mat.PAR.length / 4, Mat.PAR); g.u1f(u(pObj, "uGlass"), 0f);
        objects(pObj, statics, dyn, 0f);
        g.use(pChar); common(pChar); g.u1i(u(pChar, "uTA"), 0); g.u1i(u(pChar, "uTN"), 1); g.u1f(u(pChar, "uGlass"), 0f);
        for (Piel.Dibujo d : chars) if (!d.oculto && inside(d.x, d.y, d.z, d.r)) character(d, false);
        // sky where nothing was drawn
        g.depthFunc(GL.LEQUAL); g.depthMask(false); g.disable(GL.CULL_FACE); g.use(pSky); common(pSky); g.uM4(u(pSky, "uInv"), 1, cam.inv);
        g.u4f(u(pSky, "uSkyP"), env.clouds, env.stars, env.disc, env.halo); g.u4f(u(pSky, "uSkyC"), env.planetColor[0], env.planetColor[1], env.planetColor[2], env.cloudLight); g.u4f(u(pSky, "uPlanet"), env.planet[0], env.planet[1], env.planet[2], env.planet[3]);
        g.bindVao(empty); g.drawArrays(GL.TRIANGLES, 0, 3);
        g.enable(GL.BLEND); g.blend(GL.ONE, GL.ONE_MINUS_SRC_ALPHA);
        // marks on the floor and walls
        int n = fx == null ? 0 : fx.fillMarks(this);
        if (n > 0) { g.use(pMark); common(pMark); g.active(3); g.bindTexture(GL.TEX2D, texMarcas); g.u1i(u(pMark, "uTex"), 3); g.enable(GL.POLYGON_OFFSET); g.offset(-2f, -4f); stream(bMark); g.bindVao(vMark); g.drawArraysInst(GL.TRIANGLE_STRIP, 0, 4, n); g.disable(GL.POLYGON_OFFSET); }
        // what has been drawn so far, for the water and the smoke to look at
        n = fx == null ? 0 : fx.count(); boolean mar = env.water > -1e8f, copia = quality > 0 && (n > 0 || mar);
        if (copia) { g.bindFbo(GL.READ_FBO, fScene); g.bindFbo(GL.DRAW_FBO, fCopia); g.blit(sw, sh, sw, sh, (mar ? GL.COLOR_BIT : 0) | GL.DEPTH_BIT, GL.NEAREST); g.bindFbo(GL.FBO, fScene); }
        if (mar) {
            g.use(pWater); common(pWater); fondo(pWater, copia); g.u4f(u(pWater, "uW"), env.water, env.olas, env.turbia, 0); g.u4f(u(pWater, "uWC"), env.waterColor[0], env.waterColor[1], env.waterColor[2], env.waterColor[3]); int rn = fx == null ? 0 : fx.ondas(ond); g.u1i(u(pWater, "uRn"), rn); if (rn > 0) g.u4fv(u(pWater, "uRi[0]"), 8, ond);
            g.depthMask(true); g.bindVao(vWater); g.drawArrays(GL.TRIANGLES, 0, nWater); g.depthMask(false);
        }
        // glass
        g.enable(GL.CULL_FACE); g.use(pObj); g.u1f(u(pObj, "uGlass"), 1f); objects(pObj, null, glass, 0f);
        g.use(pChar); g.u1f(u(pChar, "uGlass"), 1f); for (Piel.Dibujo d : chars) if (!d.oculto && inside(d.x, d.y, d.z, d.r)) character(d, true);
        g.disable(GL.CULL_FACE);
        n = fx == null ? 0 : fx.fill(this);
        if (n > 0) { g.use(pPart); common(pPart); g.active(3); g.bindTexture(GL.TEX2D, texChispas); g.u1i(u(pPart, "uTex"), 3); g.active(8); g.bindTexture(GL.TEX2D, texFluidos); g.u1i(u(pPart, "uFl"), 8); fondo(pPart, copia); g.u3f(u(pPart, "uR"), cam.right.x, cam.right.y, cam.right.z); g.u3f(u(pPart, "uU"), cam.up.x, cam.up.y, cam.up.z); stream(bPart); g.bindVao(vPart); g.drawArraysInst(GL.TRIANGLE_STRIP, 0, 4, n); }
        g.disable(GL.BLEND); g.disable(GL.DEPTH_TEST);
        post();
        g.bindVao(0); g.depthMask(true);
    }

    private final float[] ond = new float[32];
    private void fondo(int p, boolean hay) {
        GL g = GL.gl; g.u4f(u(p, "uPr"), cam.proj[14], cam.proj[10], 0, 0); g.u4f(u(p, "uQ"), hay ? quality : 0, 0, 1f / sw, 1f / sh); g.u1i(u(p, "uDep"), 4); g.u1i(u(p, "uCol"), 9);
        g.active(4); g.bindTexture(GL.TEX2D, hay ? tProf : texMarcas); g.active(9); g.bindTexture(GL.TEX2D, hay ? tCol : texMarcas); g.active(0);
    }
    private void common(int p) {
        GL g = GL.gl; Ambiente e = env;
        g.uM4(u(p, "uVP"), 1, cam.vp); g.u3f(u(p, "uCam"), cam.pos.x, cam.pos.y, cam.pos.z); g.u1f(u(p, "uTime"), time % 3600f);
        g.u3f(u(p, "uSun"), sun.x, sun.y, sun.z); g.u3f(u(p, "uSunCol"), e.sun[0], e.sun[1], e.sun[2]); g.u3f(u(p, "uZen"), e.zenith[0], e.zenith[1], e.zenith[2]); g.u3f(u(p, "uHor"), e.horizon[0], e.horizon[1], e.horizon[2]); g.u3f(u(p, "uGnd"), e.ground[0], e.ground[1], e.ground[2]);
        g.u4f(u(p, "uFog"), e.fog[0], e.fog[1], e.fog[2], e.fogDensity); g.u4f(u(p, "uFog2"), e.fogBase, e.fogFall, e.fogStart, e.fogSun);
        g.u1i(u(p, "uSh"), 2); g.uM4(u(p, "uShM[0]"), 2, shBoth); g.u4f(u(p, "uShP"), 0.7f / shSize, 1.4f / shSize, env.shadowNear, env.shadowFar);
        g.u1i(u(p, "uG0"), 5); g.u1i(u(p, "uG1"), 6); g.u1i(u(p, "uG2"), 7); rebote.uniformes(this, p, 5); Rebote q = rebote; g.u4f(u(p, "uGO"), q.ox - q.cx * .5f, q.oy - q.cy * .5f, q.oz - q.cz * .5f, q.activo ? q.fuerza : 0); g.u4f(u(p, "uGS"), 1 / (q.cx * Rebote.NX), 1 / (q.cy * Rebote.NY), 1 / (q.cz * Rebote.NZ), .5f); g.u2f(u(p, "uGQ"), quality == 0 ? 0 : 1, e.rebote);
        g.u1i(u(p, "uShL"), 10); g.u4fv(u(p, "uSP[0]"), 3, sp); g.u4f(u(p, "uSF"), plaza[0][4], plaza[1][4], plaza[2][4], 0); g.u3f(u(p, "uSN"), 1f / 6, plazas > 0 ? 1f / plazas : 1, 1.1f / Math.max(1, lado / 8));
        g.u4fv(u(p, "uLP[0]"), 8, lp); g.u4fv(u(p, "uLC[0]"), 8, lc); g.u1i(u(p, "uLN"), Math.min(nLights, quality == 0 ? 4 : 8));
    }

    private void pickLights() {
        int n = Math.min(nLights, 8);
        for (int i = 0; i < n; i++) {
            int b = i; for (int j = i + 1; j < nLights; j++) if (lights.get(j)[7] > lights.get(b)[7]) b = j;
            float[] l = lights.get(b); lights.set(b, lights.get(i)); lights.set(i, l);
            lp[i * 4] = l[0]; lp[i * 4 + 1] = l[1]; lp[i * 4 + 2] = l[2]; lp[i * 4 + 3] = l[3]; lc[i * 4] = l[4]; lc[i * 4 + 1] = l[5]; lc[i * 4 + 2] = l[6]; lc[i * 4 + 3] = -1f;
        }
        nLights = n;
    }

    private void frustum(float[] m) {
        for (int i = 0; i < 6; i++) {
            int r = i / 2; float s = (i & 1) == 0 ? 1f : -1f;
            float a = m[3] + s * m[r], b = m[7] + s * m[4 + r], c = m[11] + s * m[8 + r], d = m[15] + s * m[12 + r], l = 1f / (float) Math.sqrt(a * a + b * b + c * c);
            planes[i * 4] = a * l; planes[i * 4 + 1] = b * l; planes[i * 4 + 2] = c * l; planes[i * 4 + 3] = d * l;
        }
    }
    private boolean inside(float x, float y, float z, float r) {
        for (int i = 0; i < 24; i += 4) if (planes[i] * x + planes[i + 1] * y + planes[i + 2] * z + planes[i + 3] < -r) return false;
        return true;
    }

    private void objects(int p, Lote a, Lote b, float minSize) {
        GL g = GL.gl;
        for (int k = 0; k < Mesh.all.size(); k++) {
            Mesh m = Mesh.all.get(k); if (m == null) continue; int n = 0; buf.clear();
            if (a != null) n = gather(a, k, n, minSize);
            if (b != null) n = gather(b, k, n, minSize);
            if (n == 0) continue;
            if (m.vao == 0) m.upload(inst); buf.flip(); stream(inst); g.bindVao(m.vao); g.u1f(u(p, "uBox"), m.box ? 1f : 0f); g.u1f(u(p, "uSuelta"), m.suelta ? 1f : 0f); g.u1f(u(p, "uWrap"), m.wrap ? 1f : 0f);
            g.drawElementsInst(GL.TRIANGLES, m.count, GL.USHORT, 0, n); drawn += n; calls++;
        }
    }
    private int gather(Lote l, int k, int n, float minSize) {
        if (k >= l.d.length || l.n[k] == 0) return n;
        float[] d = l.d[k]; int e = l.n[k] * Lote.F;
        for (int o = 0; o < e; o += Lote.F) {
            float r = (float) Math.sqrt(d[o + 8] * d[o + 8] + d[o + 9] * d[o + 9] + d[o + 10] * d[o + 10]);
            if (r < minSize || !inside(d[o], d[o + 1], d[o + 2], r)) continue; if (sinBrillo && (d[o + 18] > 0f || r > 40f)) continue;
            if (minSize == 0f) { float x = d[o] - cam.pos.x, y = d[o + 1] - cam.pos.y, z = d[o + 2] - cam.pos.z; if (r * r * 90000f < x * x + y * y + z * z) continue; }     // smaller than a pixel or two
            if (buf.remaining() < Lote.F) { FloatBuffer f = floats(buf.capacity() * 2); buf.flip(); f.put(buf); buf = f; }
            buf.put(d, o, Lote.F); n++;
        }
        return n;
    }
    private void stream(int b) { GL.gl.bindBuffer(GL.ARRAY, b); GL.gl.data(GL.ARRAY, buf, GL.STREAM_DRAW); }
    /** Scratch buffer for marks and particles: 16 floats each. */
    FloatBuffer scratch(int n) { if (buf.capacity() < n * 16) buf = floats(n * 16); buf.clear(); return buf; }

    private void character(Piel.Dibujo d, boolean glassPart) {
        boolean hay = !glassPart || d.piel.count > d.piel.solid; if (!hay && d.extra != null) for (Piel e : d.extra) hay |= e.count > e.solid; if (!hay) return;
        GL g = GL.gl; int p = pChar;
        g.u4fv(u(p, "uB[0]"), 45, d.bones); g.u4fv(u(p, "uPal[0]"), 12, d.pal); g.u3f(u(p, "uAire"), d.viento[0], d.viento[1], d.viento[2]); g.u4f(u(p, "uFace"), d.face[0], d.face[1], d.face[2], d.face[3]); g.u4f(u(p, "uFace2"), d.face[4], d.face[5], d.face[6], d.face[7]);
        g.u4fv(u(p, "uDmg[0]"), 4, d.dmg); g.u4f(u(p, "uTint"), d.tint[0], d.tint[1], d.tint[2], d.tint[3]); g.u1i(u(p, "uPat"), d.pattern); g.u1f(u(p, "uZom"), d.dmg[15]);
        g.u4f(u(p, "uDedos"), d.dedos[0], d.dedos[1], d.dedos[2], d.dedos[3]); float x = d.x - cam.pos.x, y = d.y - cam.pos.y, z = d.z - cam.pos.z, l = (float) Math.sqrt(x * x + y * y + z * z) * cam.fov; boolean lejos = l > (quality == 0 ? 6 : quality == 1 ? 9 : 15) && !d.principal;
        parte(d.piel, glassPart, lejos, d.solo); if (d.extra != null) for (Piel e : d.extra) parte(e, glassPart, lejos, d.solo);
    }
    private void parte(Piel q, boolean glassPart, boolean lejos, int solo) { if (solo != 0) { Piel.Trozo t = q.trozo(solo); int c = lejos ? t.count2 : t.count, s = lejos ? t.solid2 : t.solid, o = (glassPart ? s : 0) + (lejos ? t.count : 0), n = glassPart ? c - s : s; if (n <= 0) return; GL.gl.bindVao(t.vao); GL.gl.drawElements(GL.TRIANGLES, n, GL.USHORT, o * 2); calls++; return; } int c = lejos ? q.count2 : q.count, s = lejos ? q.solid2 : q.solid, o = (glassPart ? s : 0) + (lejos ? q.count : 0), n = glassPart ? c - s : s; if (n <= 0) return; GL.gl.bindVao(q.vao); GL.gl.drawElements(GL.TRIANGLES, n, GL.USHORT, o * 2); calls++; }
    /** What the hands do: fists when angry or running, spread when scared, otherwise half open. */
    private void manos(Piel.Dibujo d) {
        float dt = time - d.at, x = d.x - d.ax, z = d.z - d.az, q = dt <= 0 ? 0 : dt > .25f ? 1 : V.damp(12, dt); if (dt > 0 && dt < .25f) d.correr += (V.clamp((float) Math.sqrt(x * x + z * z) / dt * .22f - .35f, 0, 1) - d.correr) * V.damp(5, dt); else if (dt >= .25f) d.correr = 0;
        float ira = V.clamp(d.face[3] * 1.3f - .2f, 0, 1), susto = V.clamp(Math.max(d.face[5], -d.face[3] * 1.2f), 0, 1) * (1 - ira);
        for (int i = 0; i < 2; i++) { float c = .30f + .30f * d.correr, s = .15f; c += (1 - c) * ira; c += (.10f - c) * susto; s += (1 - s) * susto; if (d.agarra[i] >= 0) { c = d.agarra[i]; s = .1f; } float[] m = d.dedos; m[i * 2] += (c - m[i * 2]) * q; m[i * 2 + 1] += (s - m[i * 2 + 1]) * q; }
    }
    /** Capes stay behind when their owner moves. */
    private void viento(Piel.Dibujo d) {
        float dt = time - d.at, x = d.x - d.ax, y = d.y - d.ay, z = d.z - d.az, l = (float) Math.sqrt(x * x + y * y + z * z); d.ax = d.x; d.ay = d.y; d.az = d.z; d.at = time; if (dt <= 0) return; if (dt > .25f || l > dt * 45) { d.viento[0] = d.viento[1] = d.viento[2] = 0; return; }
        float k = .085f / dt, m = Math.min(1, .55f / (l * k + 1e-4f)), q = V.damp(9, dt); d.viento[0] += (-x * k * m - d.viento[0]) * q; d.viento[1] += (-y * k * m - d.viento[1]) * q; d.viento[2] += (-z * k * m - d.viento[2]) * q;
    }

    // ------------------------------------------------------------------------------------ shadows ----

    private void shadows() {
        GL g = GL.gl; g.bindFbo(GL.FBO, fShadow); g.enable(GL.DEPTH_TEST); g.depthFunc(GL.LESS); g.depthMask(true); g.disable(GL.BLEND); g.enable(GL.CULL_FACE); g.cull(GL.BACK);
        g.viewport(0, 0, shSize * 2, shSize); g.clear(GL.DEPTH_BIT); g.enable(GL.POLYGON_OFFSET); g.offset(1.6f, 3f);
        V f = cam.fwd, c = new V(); V r = new V(), up = new V();
        r.cross(Math.abs(sun.y) > 0.98f ? new V(1, 0, 0) : new V(0, 1, 0), sun).norm(); up.cross(sun, r).norm();
        for (int i = 0; i < 2; i++) {
            float R = i == 0 ? env.shadowNear : env.shadowFar; c.set(cam.pos).mad(f, R * (i == 0 ? 0.55f : 0.45f)); float size = R * (i == 0 ? 0.95f : 0.98f);
            // moves in whole texels so that the edges do not crawl
            float t = size * 2f / shSize, a = (float) Math.floor(c.dot(r) / t) * t, b = (float) Math.floor(c.dot(up) / t) * t, d = c.dot(sun), D = 130f;
            float[] m = shVp[i]; float k = 1f / size, z = -1f / D;
            m[0] = r.x * k; m[4] = r.y * k; m[8] = r.z * k; m[12] = -a * k; m[1] = up.x * k; m[5] = up.y * k; m[9] = up.z * k; m[13] = -b * k; m[2] = sun.x * z; m[6] = sun.y * z; m[10] = sun.z * z; m[14] = -d * z; m[3] = m[7] = m[11] = 0f; m[15] = 1f;
            System.arraycopy(m, 0, shBoth, i * 16, 16);
            g.viewport(i * shSize, 0, shSize, shSize); g.enable(GL.SCISSOR); g.scissor(i * shSize, 0, shSize, shSize);
            frustum(m); planes[4 * 4 + 3] = planes[5 * 4 + 3] = 1e6f;
            g.use(pObjSh); g.uM4(u(pObjSh, "uVP"), 1, m); objects(pObjSh, statics, dyn, i == 0 ? 0.02f : 0.16f);
            g.use(pCharSh); g.uM4(u(pCharSh, "uVP"), 1, m);
            for (Piel.Dibujo q : chars) if (inside(q.x, q.y, q.z, q.r)) sombra(q, i == 1 || quality < 2 && !q.principal);
        }
        g.disable(GL.SCISSOR); g.disable(GL.POLYGON_OFFSET);
    }

    /** Gives the sheet to the lamps that matter most, and draws what each of them sees: one or two every frame, the blasts at once. */
    private void lamparas() {
        GL g = GL.gl; int K = sombras >= 0 ? Math.min(3, sombras) : quality == 0 ? 0 : quality == 1 ? 1 : 3, T = quality > 1 ? 384 : 256; plazas = K; if (K == 0) return; float dt = V.clamp(time - tPlazas, 0, .1f); tPlazas = time;
        if (lado != T * 8 + K) { if (fLuz != 0) { g.deleteFbo(fLuz); g.deleteTexture(tLuz); } lado = T * 8 + K; tLuz = tex(GL.DEPTH24, T * 6, T * K, GL.DEPTH, GL.UINT, GL.LINEAR); g.param(GL.TEX2D, GL.COMPARE_MODE, GL.COMPARE_REF); g.param(GL.TEX2D, GL.COMPARE_FUNC, GL.LEQUAL); fLuz = fboOf(0, tLuz); for (float[] p : plaza) p[3] = 0; }
        int[] de = {-1, -1, -1}; for (int i = 0; i < Math.min(nLights, K + 2); i++) for (int k = 0; k < K; k++) { float[] p = plaza[k]; if (p[3] <= 0 || de[k] >= 0 || lc[i * 4 + 3] >= 0) continue; float dx = p[0] - lp[i * 4], dy = p[1] - lp[i * 4 + 1], dz = p[2] - lp[i * 4 + 2]; if (dx * dx + dy * dy + dz * dz < 1.2f) { de[k] = i; lc[i * 4 + 3] = k; } }
        boolean[] ya = new boolean[3]; for (int i = 0; i < Math.min(nLights, K); i++) { if (lc[i * 4 + 3] >= 0 || lp[i * 4 + 3] < 3) continue; int q = -1; for (int k = 0; k < K; k++) if (de[k] < 0 || de[k] >= K && (q < 0 || de[q] >= 0 && de[k] > de[q])) q = k; if (q < 0) break; if (de[q] >= 0) lc[de[q] * 4 + 3] = -1; de[q] = i; lc[i * 4 + 3] = q; plaza[q][4] = 0; ya[q] = true; }        // a new one that matters more takes the place of the least important
        g.bindFbo(GL.FBO, fLuz); g.enable(GL.DEPTH_TEST); g.depthFunc(GL.LESS); g.depthMask(true); g.disable(GL.BLEND); g.disable(GL.CULL_FACE); g.enable(GL.SCISSOR); sinBrillo = true; turnoLuz = (turnoLuz + 1) % K;
        for (int k = 0; k < K; k++) { float[] p = plaza[k]; if (de[k] < 0) { p[3] = p[4] = 0; continue; } int i = de[k]; float br = lc[i * 4] + lc[i * 4 + 1] + lc[i * 4 + 2]; p[4] = br > 26 || Rebote.espera ? 1 : Math.min(1, p[4] + dt * 5); if (ya[k] || br > 26 || k == turnoLuz || Rebote.espera) { p[0] = lp[i * 4]; p[1] = lp[i * 4 + 1]; p[2] = lp[i * 4 + 2]; p[3] = lp[i * 4 + 3]; for (int f = 0; f < 6; f++) cara(p, k, f, T); } System.arraycopy(p, 0, sp, k * 4, 4); }
        sinBrillo = false; g.disable(GL.SCISSOR); g.enable(GL.CULL_FACE);
    }
    private final float[] mCara = new float[16];
    /** One of the six directions. The axes are those of the shader (lampara). */
    private void cara(float[] p, int k, int f, int T) {
        GL g = GL.gl; g.viewport(f * T, k * T, T, T); g.scissor(f * T, k * T, T, T); g.clear(GL.DEPTH_BIT); int ax = f / 2, r = ax == 0 ? 2 : 0, u = ax == 1 ? 2 : 1; float s = (f & 1) == 0 ? 1 : -1, n = .3f, fa = Math.max(1, p[3]), A = (fa + n) / (fa - n), B = -2 * fa * n / (fa - n), z = .965f; float[] m = mCara; java.util.Arrays.fill(m, 0);
        m[r * 4] = z; m[12] = -p[r] * z; m[u * 4 + 1] = z; m[13] = -p[u] * z; m[ax * 4 + 2] = s * A; m[14] = -s * p[ax] * A + B; m[ax * 4 + 3] = s; m[15] = -s * p[ax]; frustum(m);
        g.use(pObjSh); g.uM4(u(pObjSh, "uVP"), 1, m); objects(pObjSh, statics, dyn, .05f); g.use(pCharSh); g.uM4(u(pCharSh, "uVP"), 1, m); for (Piel.Dibujo q : chars) if (!q.oculto && inside(q.x, q.y, q.z, q.r)) sombra(q, quality < 2 && !q.principal);
    }
    private void sombra(Piel.Dibujo q, boolean le) { GL g = GL.gl; g.u4fv(u(pCharSh, "uB[0]"), 45, q.bones); g.u3f(u(pCharSh, "uAire"), q.viento[0], q.viento[1], q.viento[2]); g.u1f(u(pCharSh, "uTime"), time % 3600f); g.u4f(u(pCharSh, "uFace"), q.face[0], q.face[1], q.face[2], q.face[3]); g.u4f(u(pCharSh, "uFace2"), q.face[4], q.face[5], q.face[6], q.face[7]); g.u4f(u(pCharSh, "uDedos"), q.dedos[0], q.dedos[1], q.dedos[2], q.dedos[3]); parte(q.piel, false, le, q.solo); if (q.extra != null) for (Piel e : q.extra) parte(e, false, le, q.solo); }

    // --------------------------------------------------------------------------------------- post ----

    private void pass(int fbo, int w, int h, int p) { GL g = GL.gl; g.bindFbo(GL.FBO, fbo); g.viewport(0, 0, w, h); g.use(p); g.bindVao(empty); }
    private void in(int p, String n, int unit, int tex) { GL g = GL.gl; g.active(unit); g.bindTexture(GL.TEX2D, tex); g.u1i(u(p, n), unit); }

    private void post() {
        GL g = GL.gl; int aw = Math.max(1, sw / 2), ah = Math.max(1, sh / 2); float m14 = cam.proj[14], m10 = cam.proj[10], ix = 1f / cam.proj[0], iy = 1f / cam.proj[5];
        boolean ao = quality > 0 && env.ao > 0f;
        if (ao) {
            pass(fAo, aw, ah, pAo); in(pAo, "uDep", 4, tDepth); g.u4f(u(pAo, "uPr"), m14, m10, ix, iy); g.u2f(u(pAo, "uPx"), 1f / sw, 1f / sh); g.drawArrays(GL.TRIANGLES, 0, 3);
            pass(fAo2, aw, ah, pAoB); in(pAoB, "uTex", 4, tAo); g.u2f(u(pAoB, "uPx"), 1f / aw, 0f); g.drawArrays(GL.TRIANGLES, 0, 3);
            pass(fAo, aw, ah, pAoB); in(pAoB, "uTex", 4, tAo2); g.u2f(u(pAoB, "uPx"), 0f, 1f / ah); g.drawArrays(GL.TRIANGLES, 0, 3);
        }
        int lv = quality == 0 ? 4 : 6;
        for (int i = 0; i < lv; i++) { pass(fBl[i], bw[i], bh[i], pDown); in(pDown, "uTex", 4, i == 0 ? tScene : tBl[i - 1]); g.u2f(u(pDown, "uPx"), 1f / (i == 0 ? sw : bw[i - 1]), 1f / (i == 0 ? sh : bh[i - 1])); g.u1f(u(pDown, "uTh"), i == 0 ? 1.1f / env.exposure : 0f); g.drawArrays(GL.TRIANGLES, 0, 3); }
        g.enable(GL.BLEND); g.blend(GL.ONE, GL.ONE);
        for (int i = lv - 1; i > 0; i--) { pass(fBl[i - 1], bw[i - 1], bh[i - 1], pUp); in(pUp, "uTex", 4, tBl[i]); g.u2f(u(pUp, "uPx"), 1f / bw[i], 1f / bh[i]); g.u1f(u(pUp, "uK"), 0.85f); g.drawArrays(GL.TRIANGLES, 0, 3); }
        g.disable(GL.BLEND);
        // sun rays: only when looking towards it
        V s = cam.project(new V(cam.pos).mad(sun, 300f), new V()); float fr = Math.max(0f, cam.fwd.dot(sun)); boolean rays = quality > 0 && env.rays > 0f && s.z > 0f && fr > 0.15f;
        pass(fRays, Math.max(1, sw / 4), Math.max(1, sh / 4), pRays);
        if (rays) { in(pRays, "uDep", 4, tDepth); g.u3f(u(pRays, "uSp"), s.x, 1f - s.y, V.smooth(0.15f, 0.7f, fr)); g.drawArrays(GL.TRIANGLES, 0, 3); } else { g.clearColor(0, 0, 0, 1); g.clear(GL.COLOR_BIT); }
        Ambiente e = env; pass(fLdr, sw, sh, pFinal); int p = pFinal;
        in(p, "uTex", 4, tScene); in(p, "uBl", 5, tBl[0]); in(p, "uAo", 6, tAo); in(p, "uRy", 7, tRays); in(p, "uDep", 3, tDepth);
        g.u4f(u(p, "uP"), e.exposure * (rebote.activo ? rebote.ojo : 1), e.bloom, aberration, e.vignette); g.u4f(u(p, "uG"), e.saturation, e.contrast, time % 10f, ao ? e.ao : 0f); g.u4f(u(p, "uCi"), grano, cinta, time % 60f, 0); g.u4f(u(p, "uD"), focus, 1.2f, blur, sh / 720f); g.u4f(u(p, "uGr"), fade[0], fade[1], fade[2], fade[3]);
        g.u3f(u(p, "uLift"), e.lift[0], e.lift[1], e.lift[2]); g.u3f(u(p, "uGain"), e.gain[0], e.gain[1], e.gain[2]); float rk = e.rays * 0.10f; g.u3f(u(p, "uRc"), e.sun[0] * rk, e.sun[1] * rk, e.sun[2] * rk); g.u4f(u(p, "uPr"), m14, m10, ix, iy); g.u2f(u(p, "uPx"), 1f / sw, 1f / sh);
        g.drawArrays(GL.TRIANGLES, 0, 3);
        pass(target, w, h, pFxaa); in(pFxaa, "uTex", 4, tLdr); g.u2f(u(pFxaa, "uPx"), 1f / sw, 1f / sh); g.drawArrays(GL.TRIANGLES, 0, 3);
        g.active(0);
    }
}
