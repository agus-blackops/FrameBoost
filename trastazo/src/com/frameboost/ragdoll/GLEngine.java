package com.frameboost.ragdoll;

import android.graphics.Paint;
import android.graphics.RectF;
import android.opengl.GLES30;
import android.opengl.GLES31;
import android.opengl.GLES31Ext;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

/**
 * GPU renderer, Prism 6: OpenGL ES 3.2 (GLSL ES 3.20 shaders, compute-shader bloom, HDR scene buffer, KHR_debug messages),
 * with the OpenGL ES 3.0 path kept for devices that only have 3.0 or 3.1.
 *
 * Every primitive is a quad whose fragment shader evaluates a signed distance field (capsule, ring,
 * rounded box, ellipse, sector, arc), which gives exact anti-aliasing at any zoom. Shapes are batched
 * into a handful of draw calls. A frame goes through three off-screen buffers:
 *   scene  -> full-resolution colour,
 *   glow   -> emissive shapes, blurred (bloom),
 *   light  -> additive dynamic point lights,
 * and a final composite pass applies lighting, bloom, shock-wave refraction, vignette, grading and flashes.
 */
final class GLEngine implements Draw2D {
    // ------------------------------------------------------------------------------- shaders ----
    private static final String SHAPE_VS =
            "#version 300 es\nin vec2 aPos; in vec2 aLocal; in vec4 aA; in vec4 aB; in vec4 aCol;\n"
            + "uniform vec2 uScreen;\n"
            + "out vec2 vLocal; out vec4 vA; out vec4 vB; out vec4 vCol;\n"
            + "void main() {\n"
            + "  vLocal = aLocal; vA = aA; vB = aB; vCol = aCol;\n"
            + "  gl_Position = vec4(aPos.x / uScreen.x * 2.0 - 1.0, 1.0 - aPos.y / uScreen.y * 2.0, 0.0, 1.0);\n"
            + "}\n";

    private static final String SHAPE_FS =
            "#version 300 es\nprecision highp float;\n"
            + "in vec2 vLocal; in vec4 vA; in vec4 vB; in vec4 vCol;\nout vec4 fragColor;\n"
            + "const float TAU = 6.2831853;\n"
            + "float sector(vec2 p, float a0, float sweep) {\n"           // signed distance to an angular wedge
            + "  float ang = atan(p.y, p.x);\n"
            + "  float rel = mod(ang - a0, TAU);\n"
            + "  float len = length(p);\n"
            + "  if (rel <= sweep) return -min(rel, sweep - rel) * len;\n"
            + "  return min(rel - sweep, TAU - rel) * len;\n"
            + "}\n"
            + "void main() {\n"
            + "  float t = vB.x; float d;\n"
            + "  vec2 p = vLocal;\n"
            + "  if (t < 0.5) {\n"                                       // 0 capsule: p=(u,v), A=(length, radius)
            + "    float u = max(0.0, max(-p.x, p.x - vA.x));\n"
            + "    d = length(vec2(u, p.y)) - vA.y;\n"
            + "  } else if (t < 1.5) {\n"                                // 1 ring: A=(radius, half width)
            + "    d = abs(length(p) - vA.x) - vA.y;\n"
            + "  } else if (t < 2.5) {\n"                                // 2 rounded box: A=(hx, hy, radius)
            + "    vec2 q = abs(p) - vA.xy + vA.z;\n"
            + "    d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - vA.z;\n"
            + "  } else if (t < 3.5) {\n"                                // 3 ellipse: A=(rx, ry)
            + "    d = (length(p / vA.xy) - 1.0) * min(vA.x, vA.y);\n"
            + "  } else if (t < 4.5) {\n"                                // 4 pie: A=(r, a0, sweep)
            + "    d = max(length(p) - vA.x, sector(p, vA.y, vA.z));\n"
            + "  } else if (t < 5.5) {\n"                                // 5 arc stroke: A=(r, a0, sweep, half width)
            + "    d = max(abs(length(p) - vA.x) - vA.w, sector(p, vA.y, vA.z));\n"
            + "  } else if (t < 6.5) {\n"                                // 6 solid triangles
            + "    d = -1.0;\n"
            + "  } else {\n"                                             // 7 light: p in -1..1, soft falloff
            + "    float f = clamp(1.0 - length(p), 0.0, 1.0);\n"
            + "    fragColor = vec4(vCol.rgb * vCol.a * f * f, 1.0);\n"
            + "    return;\n"
            + "  }\n"
            + "  float a = clamp(0.5 - d, 0.0, 1.0);\n"                 // one pixel of anti-aliasing
            + "  if (a <= 0.0) discard;\n"
            + "  fragColor = vec4(vCol.rgb, vCol.a * a);\n"
            + "}\n";

    private static final String QUAD_VS =
            "#version 300 es\nin vec2 aPos; out vec2 vUv;\n"
            + "void main() { vUv = aPos * 0.5 + 0.5; gl_Position = vec4(aPos, 0.0, 1.0); }\n";

    private static final String BLUR_FS =
            "#version 300 es\nprecision mediump float;\n"
            + "uniform sampler2D uTex; uniform vec2 uDir; in vec2 vUv; out vec4 fragColor;\n"
            + "void main() {\n"
            + "  vec4 c = texture(uTex, vUv) * 0.227027;\n"
            + "  c += (texture(uTex, vUv + uDir * 1.3846153) + texture(uTex, vUv - uDir * 1.3846153)) * 0.3162162;\n"
            + "  c += (texture(uTex, vUv + uDir * 3.2307692) + texture(uTex, vUv - uDir * 3.2307692)) * 0.0702702;\n"
            + "  fragColor = c;\n"
            + "}\n";

    private static final String COMPOSITE_FS =
            "#version 300 es\nprecision highp float;\n"
            + "uniform sampler2D uScene; uniform sampler2D uGlow; uniform sampler2D uLight; uniform sampler2D uGlowWide; uniform float uWide;\n"
            + "uniform vec4 uRip[4]; uniform vec4 uHeat[4]; uniform vec3 uAmbient; uniform float uAspect, uFlash, uBloom, uLightAmt, uVignette, uSat, uAber, uTime, uTone;\n"
            + "in vec2 vUv; out vec4 fragColor;\n"
            + "void main() {\n"
            + "  vec2 off = vec2(0.0);\n"
            + "  for (int i = 0; i < 4; i++) {\n"                        // shock-wave refraction
            + "    vec4 r = uRip[i];\n"
            + "    if (r.w > 0.0) {\n"
            + "      vec2 dv = vUv - r.xy; dv.x *= uAspect;\n"
            + "      float dist = length(dv);\n"
            + "      float band = (dist - r.z) / max(0.02, r.z * 0.25);\n"
            + "      float w = r.w * exp(-band * band) * 0.018;\n"
            + "      vec2 dir = dv / max(dist, 0.0001); dir.x /= uAspect;\n"
            + "      off += dir * w;\n"
            + "    }\n"
            + "  }\n"
            + "  for (int i = 0; i < 4; i++) {\n"                         // Prism 3.5: heat haze: the air above a fire wobbles
            + "    vec4 h = uHeat[i];\n"
            + "    if (h.w > 0.0) {\n"
            + "      vec2 dv = vUv - h.xy; dv.x *= uAspect;\n"
            + "      float up = dv.y;\n"                                    // only above the source
            + "      float fall = exp(-dot(dv, dv) / (h.z * h.z)) * smoothstep(-0.02, 0.05, up);\n"
            + "      off.x += sin(vUv.y * 90.0 - uTime * 9.0 + h.x * 40.0) * 0.0035 * h.w * fall;\n"
            + "      off.y += sin(vUv.x * 70.0 + uTime * 6.0) * 0.0012 * h.w * fall;\n"
            + "    }\n"
            + "  }\n"
            + "  vec2 uv = vUv + off;\n"
            + "  vec3 c = texture(uScene, uv).rgb;\n"
            + "  if (uAber > 0.002) {\n"                                  // Prism 3: colour fringes towards the edges when the screen shakes or flashes
            + "    vec2 dir = (uv - 0.5) * uAber * 0.008;\n"
            + "    c.r = texture(uScene, uv + dir).r; c.b = texture(uScene, uv - dir).b;\n"
            + "  }\n"
            + "  vec3 L = uAmbient + texture(uLight, vUv).rgb * uLightAmt;\n"
            + "  c = c * min(L, vec3(1.6)) + texture(uLight, vUv).rgb * 0.035;\n"
            + "  vec3 g = texture(uGlow, vUv).rgb + texture(uGlowWide, vUv).rgb * uWide;\n  c += g * uBloom * (1.0 - c * 0.5);\n"
            + "  if (uTone > 0.0) {\n"                                    // Prism 3.5: a horizontal anamorphic streak off very bright things
            + "    vec3 s = vec3(0.0);\n"
            + "    for (int k = 1; k <= 6; k++) { float o = float(k) * 0.022; s += (texture(uGlow, vUv + vec2(o, 0.0)).rgb + texture(uGlow, vUv - vec2(o, 0.0)).rgb) * (1.0 - float(k) / 7.0); }\n"
            + "    c += s * vec3(0.55, 0.7, 1.0) * 0.045 * uBloom * uTone;\n"
            + "  }\n"
            + "  if (uTone > 0.0) {\n"                                    // Prism 3: filmic tone mapping (ACES fit) and split toning: cool shadows, warm highlights
            + "    vec3 x = c * 0.92;\n"
            + "    vec3 f = clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);\n"
            + "    c = mix(c, f, uTone);\n"
            + "    float lm = dot(c, vec3(0.299, 0.587, 0.114));\n"
            + "    c += (vec3(-0.012, 0.0, 0.02) * (1.0 - lm) + vec3(0.025, 0.012, -0.01) * lm) * uTone;\n"
            + "  }\n"
            + "  float l = dot(c, vec3(0.299, 0.587, 0.114));\n"
            + "  c = mix(vec3(l), c, uSat);\n"
            + "  vec2 q = vUv - 0.5;\n"
            + "  c *= 1.0 - uVignette * dot(q, q) * 1.9;\n"
            + "  c = mix(c, vec3(1.0, 0.97, 0.88), uFlash);\n"
            + "  if (uTone > 0.0) {\n"                                    // Prism 3: fine film grain, stronger in the dark
            + "    float n = fract(sin(dot(vUv * 913.7 + uTime, vec2(12.9898, 78.233))) * 43758.5453);\n"
            + "    c += (n - 0.5) * 0.028 * uTone * (1.1 - l);\n"
            + "  }\n"
            + "  fragColor = vec4(c, 1.0);\n"
            + "}\n";

    /**
     * Prism 6 (OpenGL ES 3.1+/3.2): one compute pass of a 13-texel Gaussian along uDir, read through the sampler (bilinear taps)
     * and written with imageStore. With uDir = 0 it is a bilinear downsample into a smaller image (the wide bloom layer).
     */
    private static final String BLUR_CS =
            "#version 310 es\nprecision highp float;\n"
            + "layout(local_size_x = 8, local_size_y = 8) in;\n"
            + "layout(binding = 0) uniform highp sampler2D uSrc;\n"
            + "layout(rgba16f, binding = 0) writeonly uniform highp image2D uDst;\n"
            + "uniform vec2 uDir;\n"
            + "void main() {\n"
            + "  ivec2 g = ivec2(gl_GlobalInvocationID.xy); ivec2 sz = imageSize(uDst);\n"
            + "  if (g.x >= sz.x || g.y >= sz.y) return;\n"
            + "  vec2 uv = (vec2(g) + 0.5) / vec2(sz);\n"
            + "  vec4 c = textureLod(uSrc, uv, 0.0) * 0.1964825501511404;\n"
            + "  c += (textureLod(uSrc, uv + uDir * 1.4117647, 0.0) + textureLod(uSrc, uv - uDir * 1.4117647, 0.0)) * 0.2969069646728344;\n"
            + "  c += (textureLod(uSrc, uv + uDir * 3.2941176, 0.0) + textureLod(uSrc, uv - uDir * 3.2941176, 0.0)) * 0.0944703978504473;\n"
            + "  c += (textureLod(uSrc, uv + uDir * 5.1764706, 0.0) + textureLod(uSrc, uv - uDir * 5.1764706, 0.0)) * 0.0103813624011481;\n"
            + "  imageStore(uDst, g, c);\n"
            + "}\n";

    // ------------------------------------------------------------------------------ settings ----
    float ambR = 1f, ambG = 1f, ambB = 1f;
    float aber, time, tone = 0.75f;      // Prism 3: colour fringes, shader clock, filmic strength
    float flash, bloomAmt = 0.5f, lightAmt = 0.85f, vignette = 0.55f, saturation = 1.08f;
    boolean effects = true;          // bloom + lights (quality setting)
    int targetFbo = 0;               // where the final image goes (0 = the window)

    // -------------------------------------------------------------------------------- batches ----
    private static final int FLOATS = 16;               // pos2 local2 A4 B4 col4
    private static final int MAX_QUADS = 16000;

    private static final class Batch {
        float[] v = new float[4096 * FLOATS];
        int quads;
        void ensure(int more) {
            int need = (quads + more) * 4 * FLOATS;
            if (need > v.length) { float[] n = new float[Math.max(need, v.length * 2)]; System.arraycopy(v, 0, n, 0, quads * 4 * FLOATS); v = n; }
        }
    }

    private final Batch scene = new Batch(), glow = new Batch(), lights = new Batch();
    private boolean emissive;
    private FloatBuffer vbuf;
    private int vbo, ibo;

    // programs
    private int pShape, pBlur, pComp, quadVbo;
    private int pBlurCS, uCsDir, uCGlowWide, uCWide;
    private int uScreen, uBlurTex, uBlurDir, uCScene, uCGlow, uCLight, uCRip, uCAmb, uCAspect, uCFlash, uCBloom, uCLightAmt, uCVig, uCSat, uCAber, uCTime, uCTone, uCHeat;
    private final float[] heatArr = new float[16];
    private int heatN;
    // render targets
    private int sw, sh;
    private final int[] fbo = new int[6], tex = new int[6];        // 0 scene, 1 glowA, 2 glowB, 3 light, 4 wide glowA, 5 wide glowB
    private final int[] tw = new int[6], th = new int[6];
    boolean ready;
    String error;
    /** OpenGL ES 3.0: the glow and light buffers are 16-bit float when the device can render to them (brighter bloom without banding). */
    boolean halfFloat;
    /** Prism 6: the OpenGL ES version the driver gave us (3.0, 3.1 or 3.2) and what it lets the engine do. */
    int esMinor;
    String glVersion = "";
    /** Compute-shader bloom with a second, wide layer (needs OpenGL ES 3.1+). */
    boolean compute;
    /** 16-bit float scene buffer: emissive things can be brighter than white and the tone mapping rolls them off (ES 3.2). */
    boolean hdr;
    /** KHR_debug (core in ES 3.2): the driver's own error and warning messages, kept for the crash report. */
    boolean debugOutput;
    volatile String lastDebug;
    volatile int debugCount;
    /** Tests can force the old OpenGL ES 3.0 path. */
    static boolean forceES30;
    /** What the engine runs on, for the settings screen and the toast ("3.2", "3.0"...). */
    static volatile String activeVersion = "3.2";
    private GLES31Ext.DebugProcKHR debugProc;

    // ------------------------------------------------------------------------------ transform ----
    private final float[] stack = new float[6 * 32];
    private int sp;
    private float ma = 1, mb = 0, mc = 0, md = 1, me = 0, mf = 0;     // x' = a x + c y + e ; y' = b x + d y + f

    private final float[] rip = new float[16];
    private int ripN;

    // =============================================================================== lifecycle ====

    /** Creates every GL object. Throws with a readable message if the device can't run the engine. */
    void init() {
        String ext = GLES30.glGetString(GLES30.GL_EXTENSIONS);
        glVersion = GLES30.glGetString(GLES30.GL_VERSION);
        esMinor = forceES30 ? 0 : parseMinor(glVersion);
        halfFloat = (ext != null && (ext.contains("GL_EXT_color_buffer_float") || ext.contains("GL_EXT_color_buffer_half_float"))) || esMinor >= 2;
        hdr = esMinor >= 2;                                   // float colour buffers are core in OpenGL ES 3.2
        String v = esMinor >= 2 ? "#version 320 es" : "#version 300 es";
        pShape = program(glsl(SHAPE_VS, v), glsl(SHAPE_FS, v), new String[]{"aPos", "aLocal", "aA", "aB", "aCol"});
        pBlur = program(glsl(QUAD_VS, v), glsl(BLUR_FS, v), new String[]{"aPos"});
        pComp = program(glsl(QUAD_VS, v), glsl(COMPOSITE_FS, v), new String[]{"aPos"});
        compute = false;
        if (esMinor >= 1) {
            try {
                pBlurCS = computeProgram(esMinor >= 2 ? BLUR_CS.replace("#version 310 es", "#version 320 es") : BLUR_CS);
                uCsDir = GLES30.glGetUniformLocation(pBlurCS, "uDir");
                compute = true;
            } catch (RuntimeException e) {
                lastDebug = "compute: " + e.getMessage();           // keep the fragment-shader bloom
                while (GLES30.glGetError() != GLES30.GL_NO_ERROR) { }
            }
        }
        if (esMinor >= 2 && ext != null && ext.contains("GL_KHR_debug")) {
            try {
                debugProc = new GLES31Ext.DebugProcKHR() {
                    @Override public void onMessage(int source, int type, int id, int severity, String message) {
                        if (severity == GLES31Ext.GL_DEBUG_SEVERITY_NOTIFICATION_KHR) return;
                        debugCount++;
                        lastDebug = message;
                    }
                };
                GLES30.glEnable(GLES31Ext.GL_DEBUG_OUTPUT_KHR);
                GLES31Ext.glDebugMessageCallbackKHR(debugProc);
                debugOutput = true;
            } catch (Throwable t) {
                debugOutput = false;
            }
            while (GLES30.glGetError() != GLES30.GL_NO_ERROR) { }
        }
        activeVersion = "3." + esMinor;
        uCGlowWide = GLES30.glGetUniformLocation(pComp, "uGlowWide");
        uCWide = GLES30.glGetUniformLocation(pComp, "uWide");
        uScreen = GLES30.glGetUniformLocation(pShape, "uScreen");
        uBlurTex = GLES30.glGetUniformLocation(pBlur, "uTex");
        uBlurDir = GLES30.glGetUniformLocation(pBlur, "uDir");
        uCScene = GLES30.glGetUniformLocation(pComp, "uScene");
        uCGlow = GLES30.glGetUniformLocation(pComp, "uGlow");
        uCLight = GLES30.glGetUniformLocation(pComp, "uLight");
        uCRip = GLES30.glGetUniformLocation(pComp, "uRip");
        uCAmb = GLES30.glGetUniformLocation(pComp, "uAmbient");
        uCAspect = GLES30.glGetUniformLocation(pComp, "uAspect");
        uCFlash = GLES30.glGetUniformLocation(pComp, "uFlash");
        uCBloom = GLES30.glGetUniformLocation(pComp, "uBloom");
        uCLightAmt = GLES30.glGetUniformLocation(pComp, "uLightAmt");
        uCVig = GLES30.glGetUniformLocation(pComp, "uVignette");
        uCSat = GLES30.glGetUniformLocation(pComp, "uSat");
        uCAber = GLES30.glGetUniformLocation(pComp, "uAber");
        uCTime = GLES30.glGetUniformLocation(pComp, "uTime");
        uCTone = GLES30.glGetUniformLocation(pComp, "uTone");
        uCHeat = GLES30.glGetUniformLocation(pComp, "uHeat");

        int[] ids = new int[3];
        GLES30.glGenBuffers(3, ids, 0);
        vbo = ids[0]; ibo = ids[1]; quadVbo = ids[2];
        ShortBuffer ib = ByteBuffer.allocateDirect(MAX_QUADS / 4 * 6 * 2).order(ByteOrder.nativeOrder()).asShortBuffer();
        // 16-bit indices address 65536 vertices = 16384 quads per draw call
        int quadsPerDraw = Math.min(MAX_QUADS, 16383);
        ib = ByteBuffer.allocateDirect(quadsPerDraw * 6 * 2).order(ByteOrder.nativeOrder()).asShortBuffer();
        for (int i = 0; i < quadsPerDraw; i++) {
            short o = (short) (i * 4);
            ib.put(o).put((short) (o + 1)).put((short) (o + 2)).put(o).put((short) (o + 2)).put((short) (o + 3));
        }
        ib.position(0);
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, quadsPerDraw * 6 * 2, ib, GLES30.GL_STATIC_DRAW);
        FloatBuffer q = ByteBuffer.allocateDirect(8 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        q.put(new float[]{-1, -1, 1, -1, -1, 1, 1, 1}).position(0);
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadVbo);
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, 8 * 4, q, GLES30.GL_STATIC_DRAW);
        vbuf = ByteBuffer.allocateDirect(4096 * 4 * FLOATS * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        GLES30.glGenFramebuffers(6, fbo, 0);
        GLES30.glGenTextures(6, tex, 0);
        check("init");
        ready = true;
    }

    /** (Re)creates the off-screen buffers for a screen size. */
    void resize(int w, int h) {
        sw = w; sh = h;
        target(0, w, h);
        target(1, Math.max(1, w / 2), Math.max(1, h / 2));
        target(2, Math.max(1, w / 2), Math.max(1, h / 2));
        target(3, Math.max(1, w / 4), Math.max(1, h / 4));
        if (compute) {
            target(4, Math.max(1, w / 8), Math.max(1, h / 8));
            target(5, Math.max(1, w / 8), Math.max(1, h / 8));
        }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, targetFbo);
        check("resize");
    }

    private void target(int i, int w, int h) {
        tw[i] = w; th[i] = h;
        boolean image = compute && (i == 1 || i == 2 || i == 4 || i == 5);   // written by compute shaders: immutable RGBA16F
        if (image) {                                       // immutable storage cannot be resized: a fresh texture each time
            GLES30.glDeleteTextures(1, tex, i);
            int[] t = new int[1];
            GLES30.glGenTextures(1, t, 0);
            tex[i] = t[0];
        }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[i]);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);
        boolean hf = halfFloat && (i != 0 || hdr);            // the scene is 16-bit float only on OpenGL ES 3.2 (HDR)
        if (image) GLES30.glTexStorage2D(GLES30.GL_TEXTURE_2D, 1, GLES30.GL_RGBA16F, w, h);
        else if (hf) GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA16F, w, h, 0, GLES30.GL_RGBA, GLES30.GL_HALF_FLOAT, null);
        else GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null);
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo[i]);
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, tex[i], 0);
        int st = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER);
        if (st != GLES30.GL_FRAMEBUFFER_COMPLETE && hf && !image) {         // that device cannot render to float: fall back to 8-bit for this one
            GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null);
            st = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER);
        }
        if (st != GLES30.GL_FRAMEBUFFER_COMPLETE) throw new RuntimeException("Framebuffer " + i + " incompleto: 0x" + Integer.toHexString(st));
    }

    /** "OpenGL ES 3.2 Mesa..." / "OpenGL ES 3.1 V@..." -> 2 / 1; anything unexpected counts as 3.0. */
    static int parseMinor(String version) {
        if (version == null) return 0;
        int k = version.indexOf("OpenGL ES ");
        if (k < 0 || version.length() < k + 13) return 0;
        char major = version.charAt(k + 10), minor = version.charAt(k + 12);
        if (major > '3') return 2;
        if (major != '3' || minor < '0' || minor > '9') return 0;
        return Math.min(2, minor - '0');
    }

    private static String glsl(String src, String version) { return src.replace("#version 300 es", version); }

    private static int computeProgram(String cs) {
        int p = GLES30.glCreateProgram();
        GLES30.glAttachShader(p, shader(GLES31.GL_COMPUTE_SHADER, cs));
        GLES30.glLinkProgram(p);
        int[] ok = new int[1];
        GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("Programa de cómputo: " + GLES30.glGetProgramInfoLog(p));
        return p;
    }

    private static int shader(int type, String src) {
        int s = GLES30.glCreateShader(type);
        GLES30.glShaderSource(s, src);
        GLES30.glCompileShader(s);
        int[] ok = new int[1];
        GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("Shader: " + GLES30.glGetShaderInfoLog(s));
        return s;
    }

    private static int program(String vs, String fs, String[] attribs) {
        int p = GLES30.glCreateProgram();
        GLES30.glAttachShader(p, shader(GLES30.GL_VERTEX_SHADER, vs));
        GLES30.glAttachShader(p, shader(GLES30.GL_FRAGMENT_SHADER, fs));
        for (int i = 0; i < attribs.length; i++) GLES30.glBindAttribLocation(p, i, attribs[i]);
        GLES30.glLinkProgram(p);
        int[] ok = new int[1];
        GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("Programa: " + GLES30.glGetProgramInfoLog(p));
        return p;
    }

    private static void check(String where) {
        int e = GLES30.glGetError();
        if (e != GLES30.GL_NO_ERROR) throw new RuntimeException("GL error 0x" + Integer.toHexString(e) + " en " + where);
    }

    private void checkFrame() {
        int e = GLES30.glGetError();
        if (e != GLES30.GL_NO_ERROR) throw new RuntimeException("GL error 0x" + Integer.toHexString(e) + " en frame" + (lastDebug != null ? " (" + lastDebug + ")" : ""));
    }

    // ================================================================================== frame ====

    void begin() {
        scene.quads = glow.quads = lights.quads = 0;
        offscreenLast = offscreenCount; offscreenCount = 0;
        ripN = 0;
        heatN = 0;
        sp = 0;
        ma = 1; mb = 0; mc = 0; md = 1; me = 0; mf = 0;
        emissive = false;
    }

    /** Runs every pass and puts the final picture on targetFbo. */
    void end() {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST);
        GLES30.glDisable(GLES30.GL_CULL_FACE);
        GLES30.glEnable(GLES30.GL_BLEND);
        // scene
        bindTarget(0);
        GLES30.glClearColor(0.05f, 0.06f, 0.08f, 1f);
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA);
        drawBatch(scene, sw, sh);
        // glow (bloom)
        bindTarget(1);
        GLES30.glClearColor(0, 0, 0, 1);
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);
        if (effects) {
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE);
            drawBatch(glow, sw, sh);
            GLES30.glDisable(GLES30.GL_BLEND);
            if (compute) computeBloom();
            else for (int it = 0; it < 3; it++) {             // Prism 3: a third blur pass, a wider and softer bloom
                blur(1, 2, 1f / tw[1], 0);
                blur(2, 1, 0, 1f / th[1]);
            }
            GLES30.glEnable(GLES30.GL_BLEND);
        }
        // lights
        bindTarget(3);
        GLES30.glClearColor(0, 0, 0, 1);
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);
        if (effects) {
            GLES30.glBlendFunc(GLES30.GL_ONE, GLES30.GL_ONE);
            drawBatch(lights, sw, sh);
        }
        // composite
        GLES30.glDisable(GLES30.GL_BLEND);
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, targetFbo);
        GLES30.glViewport(0, 0, sw, sh);
        GLES30.glUseProgram(pComp);
        bindTex(0, tex[0], uCScene);
        bindTex(1, tex[1], uCGlow);
        bindTex(2, tex[3], uCLight);
        bindTex(3, compute ? tex[4] : tex[1], uCGlowWide);
        GLES30.glUniform1f(uCWide, compute && effects ? 0.7f : 0f);
        for (int i = ripN; i < 4; i++) rip[i * 4 + 3] = 0f;
        GLES30.glUniform4fv(uCRip, 4, rip, 0);
        for (int i = heatN; i < 4; i++) heatArr[i * 4 + 3] = 0f;
        GLES30.glUniform4fv(uCHeat, 4, effects ? heatArr : NO_HEAT, 0);
        GLES30.glUniform3f(uCAmb, ambR, ambG, ambB);
        GLES30.glUniform1f(uCAspect, sw / (float) sh);
        GLES30.glUniform1f(uCFlash, flash);
        GLES30.glUniform1f(uCBloom, effects ? bloomAmt : 0f);
        GLES30.glUniform1f(uCLightAmt, effects ? lightAmt : 0f);
        GLES30.glUniform1f(uCVig, vignette);
        GLES30.glUniform1f(uCSat, saturation);
        GLES30.glUniform1f(uCAber, effects ? aber : 0f);
        GLES30.glUniform1f(uCTime, time % 100f);
        GLES30.glUniform1f(uCTone, effects ? tone : 0f);
        fullscreen();
        checkFrame();
    }

    /** Prism 6: the bloom on compute shaders: two wide Gaussian passes at half size, then a wide halo at 1/8 size. */
    private void computeBloom() {
        GLES30.glUseProgram(pBlurCS);
        csPass(1, 2, 1f / tw[1], 0f);
        csPass(2, 1, 0f, 1f / th[1]);
        csPass(1, 2, 1.6f / tw[1], 0f);
        csPass(2, 1, 0f, 1.6f / th[1]);
        csPass(1, 4, 0f, 0f);                              // downsample to the wide layer
        for (int it = 0; it < 2; it++) {
            csPass(4, 5, 1f / tw[4], 0f);
            csPass(5, 4, 0f, 1f / th[4]);
        }
    }

    /** GL_SHADER_IMAGE_ACCESS_BARRIER_BIT (missing from the android.jar the APK is built against). */
    private static final int SHADER_IMAGE_ACCESS_BARRIER_BIT = 0x20;

    private void csPass(int from, int to, float dx, float dy) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[from]);
        GLES31.glBindImageTexture(0, tex[to], 0, false, 0, GLES31.GL_WRITE_ONLY, GLES30.GL_RGBA16F);
        GLES30.glUniform2f(uCsDir, dx, dy);
        GLES31.glDispatchCompute((tw[to] + 7) / 8, (th[to] + 7) / 8, 1);
        GLES31.glMemoryBarrier(GLES31.GL_TEXTURE_FETCH_BARRIER_BIT | SHADER_IMAGE_ACCESS_BARRIER_BIT);
    }

    private void bindTarget(int i) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo[i]);
        GLES30.glViewport(0, 0, tw[i], th[i]);
    }

    private void bindTex(int unit, int t, int uniform) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t);
        GLES30.glUniform1i(uniform, unit);
    }

    private void blur(int from, int to, float dx, float dy) {
        bindTarget(to);
        GLES30.glUseProgram(pBlur);
        bindTex(0, tex[from], uBlurTex);
        GLES30.glUniform2f(uBlurDir, dx, dy);
        fullscreen();
    }

    private void fullscreen() {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadVbo);
        for (int i = 1; i < 5; i++) GLES30.glDisableVertexAttribArray(i);
        GLES30.glEnableVertexAttribArray(0);
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0);
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4);
    }

    private void drawBatch(Batch b, int w, int h) {
        if (b.quads == 0) return;
        GLES30.glUseProgram(pShape);
        GLES30.glUniform2f(uScreen, w, h);
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo);
        int done = 0;
        while (done < b.quads) {
            int n = Math.min(16383, b.quads - done);
            int floats = n * 4 * FLOATS;
            if (vbuf.capacity() < floats) vbuf = ByteBuffer.allocateDirect(floats * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            vbuf.clear();
            vbuf.put(b.v, done * 4 * FLOATS, floats);
            vbuf.position(0);
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, floats * 4, vbuf, GLES30.GL_STREAM_DRAW);
            int stride = FLOATS * 4;
            for (int i = 0; i < 5; i++) GLES30.glEnableVertexAttribArray(i);
            GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, stride, 0);
            GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, 8);
            GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, stride, 16);
            GLES30.glVertexAttribPointer(3, 4, GLES30.GL_FLOAT, false, stride, 32);
            GLES30.glVertexAttribPointer(4, 4, GLES30.GL_FLOAT, false, stride, 48);
            GLES30.glDrawElements(GLES30.GL_TRIANGLES, n * 6, GLES30.GL_UNSIGNED_SHORT, 0);
            done += n;
        }
    }

    // ============================================================================ geometry out ====

    private float cr, cg, cb, ca;

    private void color(int c) {
        ca = (c >>> 24) / 255f; cr = ((c >> 16) & 255) / 255f; cg = ((c >> 8) & 255) / 255f; cb = (c & 255) / 255f;
    }

    /** Appends one quad: corners in screen pixels (x,y) with local coordinates (lx,ly). */
    private void quad(Batch b, float[] q, float type, float a0, float a1, float a2, float a3) {
        if (b.quads >= MAX_QUADS * 4) return;
        b.ensure(1);
        float[] v = b.v;
        int o = b.quads * 4 * FLOATS;
        for (int k = 0; k < 4; k++) {
            v[o] = q[k * 4]; v[o + 1] = q[k * 4 + 1]; v[o + 2] = q[k * 4 + 2]; v[o + 3] = q[k * 4 + 3];
            v[o + 4] = a0; v[o + 5] = a1; v[o + 6] = a2; v[o + 7] = a3;
            v[o + 8] = type; v[o + 9] = 0; v[o + 10] = 0; v[o + 11] = 0;
            v[o + 12] = cr; v[o + 13] = cg; v[o + 14] = cb; v[o + 15] = ca;
            o += FLOATS;
        }
        b.quads++;
    }

    private final float[] q = new float[16];
    private static final float[] SX = {-1f, 1f, 1f, -1f}, SY = {-1f, -1f, 1f, 1f};
    private static final float[] NO_HEAT = new float[16];
    /** Quads thrown away before upload because they were entirely off screen (1.2 optimisation; for the tests). */
    int offscreenLast, offscreenCount;

    private void emit(float type, float a0, float a1, float a2, float a3) {
        // 1.2: a quad entirely outside the screen is never uploaded or rasterised
        float mnx = Math.min(Math.min(q[0], q[4]), Math.min(q[8], q[12])), mxx = Math.max(Math.max(q[0], q[4]), Math.max(q[8], q[12]));
        float mny = Math.min(Math.min(q[1], q[5]), Math.min(q[9], q[13])), mxy = Math.max(Math.max(q[1], q[5]), Math.max(q[9], q[13]));
        if (sw > 0 && (mxx < -8f || mxy < -8f || mnx > sw + 8f || mny > sh + 8f)) { offscreenCount++; return; }
        if (emissive && hdr && effects) {                  // Prism 6 HDR: glowing things are brighter than white in the scene buffer
            float r = cr, g = cg, b = cb;
            cr *= 1.45f; cg *= 1.45f; cb *= 1.45f;
            quad(scene, q, type, a0, a1, a2, a3);
            cr = r; cg = g; cb = b;
        } else quad(scene, q, type, a0, a1, a2, a3);
        if (emissive && effects) quad(glow, q, type, a0, a1, a2, a3);
    }

    private float tx(float x, float y) { return ma * x + mc * y + me; }
    private float ty(float x, float y) { return mb * x + md * y + mf; }
    private float scaleOf() { return (float) Math.sqrt(ma * ma + mb * mb); }

    /** Quad around a shape centred at (x,y) in user space with half-size (hx,hy); local coords in pixels. */
    private void box(float x, float y, float hx, float hy) {
        float s = scaleOf(), pad = 1.5f / s;
        float ex = hx + pad, ey = hy + pad;
        for (int k = 0; k < 4; k++) {                    // 1.2: no temporary arrays per shape (no garbage for the collector)
            float cx = SX[k] * ex, cy = SY[k] * ey;
            q[k * 4] = tx(x + cx, y + cy);
            q[k * 4 + 1] = ty(x + cx, y + cy);
            q[k * 4 + 2] = cx * s;
            q[k * 4 + 3] = cy * s;
        }
    }

    private void capsule(float x0, float y0, float x1, float y1, float r) {
        float X0 = tx(x0, y0), Y0 = ty(x0, y0), X1 = tx(x1, y1), Y1 = ty(x1, y1);
        float R = r * scaleOf();
        float dx = X1 - X0, dy = Y1 - Y0, L = (float) Math.sqrt(dx * dx + dy * dy);
        float ux = 1, uy = 0;
        if (L > 1e-4f) { ux = dx / L; uy = dy / L; }
        float nx = -uy, ny = ux, e = R + 1.5f;
        // corners in (u, v) along the segment
        for (int k = 0; k < 4; k++) {
            float us = SX[k] < 0f ? -e : L + e, vs = SY[k] * e;
            q[k * 4] = X0 + ux * us + nx * vs;
            q[k * 4 + 1] = Y0 + uy * us + ny * vs;
            q[k * 4 + 2] = us;
            q[k * 4 + 3] = vs;
        }
        emit(0, L, R, 0, 0);
    }

    // =============================================================================== Draw2D ====

    @Override public void save() {
        if (sp + 6 > stack.length) return;
        stack[sp] = ma; stack[sp + 1] = mb; stack[sp + 2] = mc; stack[sp + 3] = md; stack[sp + 4] = me; stack[sp + 5] = mf;
        sp += 6;
    }

    @Override public int saveDepth() { return sp / 6; }
    @Override public void restoreDepth(int d) { while (sp / 6 > d && sp >= 6) restore(); }

    @Override public void restore() {
        if (sp < 6) return;
        sp -= 6;
        ma = stack[sp]; mb = stack[sp + 1]; mc = stack[sp + 2]; md = stack[sp + 3]; me = stack[sp + 4]; mf = stack[sp + 5];
    }

    @Override public void translate(float x, float y) { me += ma * x + mc * y; mf += mb * x + md * y; }
    @Override public void scale(float sx, float sy) { ma *= sx; mb *= sx; mc *= sy; md *= sy; }
    @Override public void rotate(float deg) {
        double r = Math.toRadians(deg);
        float c = (float) Math.cos(r), s = (float) Math.sin(r);
        float a = ma * c + mc * s, b = mb * c + md * s, cc = -ma * s + mc * c, d = -mb * s + md * c;
        ma = a; mb = b; mc = cc; md = d;
    }

    @Override public void drawLine(float x0, float y0, float x1, float y1, Paint p) {
        color(p.getColor());
        capsule(x0, y0, x1, y1, Math.max(0.5f / scaleOf(), p.getStrokeWidth() * 0.5f));
    }

    @Override public void drawCircle(float x, float y, float r, Paint p) {
        color(p.getColor());
        if (p.getStyle() == Paint.Style.STROKE) {
            float hw = p.getStrokeWidth() * 0.5f;
            box(x, y, r + hw, r + hw);
            float s = scaleOf();
            emit(1, r * s, Math.max(0.5f, hw * s), 0, 0);
        } else capsule(x, y, x, y, r);
    }

    @Override public void drawRect(float l, float t, float r, float b, Paint p) {
        color(p.getColor());
        if (p.getStyle() == Paint.Style.STROKE) {
            drawLine(l, t, r, t, p); drawLine(r, t, r, b, p); drawLine(r, b, l, b, p); drawLine(l, b, l, t, p);
            return;
        }
        float hx = (r - l) * 0.5f, hy = (b - t) * 0.5f;
        box(l + hx, t + hy, hx, hy);
        float s = scaleOf();
        emit(2, hx * s, hy * s, 0, 0);
    }

    @Override public void drawRect(RectF r, Paint p) { drawRect(r.left, r.top, r.right, r.bottom, p); }

    @Override public void drawOval(RectF r, Paint p) {
        color(p.getColor());
        float hx = (r.right - r.left) * 0.5f, hy = (r.bottom - r.top) * 0.5f;
        box(r.left + hx, r.top + hy, hx, hy);
        float s = scaleOf();
        emit(3, Math.max(0.5f, hx * s), Math.max(0.5f, hy * s), 0, 0);
    }

    @Override public void drawRoundRect(RectF r, float rx, float ry, Paint p) {
        color(p.getColor());
        float hx = (r.right - r.left) * 0.5f, hy = (r.bottom - r.top) * 0.5f;
        box(r.left + hx, r.top + hy, hx, hy);
        float s = scaleOf();
        emit(2, hx * s, hy * s, Math.min(Math.min(hx, hy), rx) * s, 0);
    }

    @Override public void drawArc(RectF r, float start, float sweep, boolean center, Paint p) {
        color(p.getColor());
        float hx = (r.right - r.left) * 0.5f;
        float cx = r.left + hx, cy = (r.top + r.bottom) * 0.5f;
        if (sweep < 0) { start += sweep; sweep = -sweep; }
        float a0 = (float) Math.toRadians(start), sw0 = (float) Math.toRadians(Math.min(360f, sweep));
        float s = scaleOf();
        if (p.getStyle() == Paint.Style.STROKE) {
            float hw = p.getStrokeWidth() * 0.5f;
            box(cx, cy, hx + hw, hx + hw);
            emit(5, hx * s, a0, sw0, Math.max(0.5f, hw * s));
        } else {
            box(cx, cy, hx, hx);
            emit(4, hx * s, a0, sw0, 0);
        }
    }

    @Override public void drawPoly(float[] xy, int n, Paint p) {
        color(p.getColor());
        for (int i = 1; i + 1 < n; i++) {               // fan -> degenerate quads (triangle + repeated vertex)
            for (int k = 0; k < 4; k++) {
                int v = k == 0 ? 0 : (k == 1 ? i : i + 1);
                float x = xy[v * 2], y = xy[v * 2 + 1];
                q[k * 4] = tx(x, y); q[k * 4 + 1] = ty(x, y); q[k * 4 + 2] = 0; q[k * 4 + 3] = 0;
            }
            emit(6, 0, 0, 0, 0);
        }
    }

    @Override public void emissive(boolean on) { emissive = on; }

    @Override public void light(float x, float y, float radius, int c, float intensity) {
        if (!effects || intensity <= 0.01f) return;
        if (lights.quads > 400) return;
        float X = tx(x, y), Y = ty(x, y), R = radius * scaleOf();
        if (X + R < 0 || Y + R < 0 || X - R > sw || Y - R > sh) return;
        cr = ((c >> 16) & 255) / 255f; cg = ((c >> 8) & 255) / 255f; cb = (c & 255) / 255f; ca = Math.min(2f, intensity);
        for (int k = 0; k < 4; k++) {
            q[k * 4] = X + SX[k] * R; q[k * 4 + 1] = Y + SY[k] * R; q[k * 4 + 2] = SX[k]; q[k * 4 + 3] = SY[k];
        }
        quad(lights, q, 7, 0, 0, 0, 0);
    }

    @Override public boolean hasLighting() { return effects; }

    @Override public void heat(float x, float y, float radius, float strength) {
        if (heatN >= 4 || sw == 0) return;
        float X = tx(x, y), Y = ty(x, y);
        heatArr[heatN * 4] = X / sw;
        heatArr[heatN * 4 + 1] = 1f - Y / sh;
        heatArr[heatN * 4 + 2] = Math.max(0.03f, radius * scaleOf() / sh);
        heatArr[heatN * 4 + 3] = strength;
        heatN++;
    }

    @Override public void ripple(float x, float y, float radius, float strength) {
        if (ripN >= 4 || sw == 0) return;
        float X = tx(x, y), Y = ty(x, y);
        rip[ripN * 4] = X / sw;
        rip[ripN * 4 + 1] = 1f - Y / sh;
        rip[ripN * 4 + 2] = radius * scaleOf() / sh;
        rip[ripN * 4 + 3] = strength;
        ripN++;
    }
}
