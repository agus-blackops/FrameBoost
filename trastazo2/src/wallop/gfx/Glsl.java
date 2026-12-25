package wallop.gfx;

/** Shader sources (GLSL ES 3.00 / GLSL 3.30 in common). */
final class Glsl {
    private Glsl() { }

    /** Scene uniforms, sky, shadows and the lighting model shared by everything solid. */
    static final String LIGHT =
        "uniform vec3 uCam; uniform float uTime;\n"
        + "uniform vec3 uSun, uSunCol, uZen, uHor, uGnd; uniform vec4 uFog, uFog2;\n"
        + "uniform sampler2DShadow uSh; uniform mat4 uShM[2]; uniform vec4 uShP;\n"
        + "uniform vec4 uLP[8]; uniform vec4 uLC[8]; uniform int uLN;\n"
        + "uniform sampler2DShadow uShL; uniform vec4 uSP[3]; uniform vec4 uSF; uniform vec3 uSN;\n"        // shadows of lamps: place and reach of each one, how strong, size of its six pictures in the sheet
        + "uniform sampler3D uG0, uG1, uG2; uniform vec4 uGO, uGS; uniform vec2 uGQ;\n"        // the grid of bounced light: first corner and strength, one over its size and push along the normal, how fine
        + "vec3 skyLite(vec3 d, float r) {\n"
        + "  float h = d.y; vec3 c = mix(uHor, uZen, smoothstep(-0.05 - r * 0.4, 0.55 + r * 0.4, h));\n"
        + "  return mix(uGnd, c, smoothstep(-0.12 - r * 0.7, 0.10 + r * 0.7, h));\n"
        + "}\n"
        + "float shadowAt(int i, vec3 p, float bias) {\n"
        + "  vec4 q = uShM[i] * vec4(p, 1.0); vec3 s = q.xyz * 0.5 + 0.5; s.z -= bias;\n"
        + "  if (s.x < 0.004 || s.x > 0.996 || s.y < 0.004 || s.y > 0.996 || s.z > 1.0) return 1.0;\n"
        + "  s.x = (s.x + float(i)) * 0.5; vec2 t = uShP.xy; float a = 0.0;\n"
        + "  a += texture(uSh, vec3(s.xy + t * vec2(-0.94, -0.40), s.z)); a += texture(uSh, vec3(s.xy + t * vec2(0.95, -0.77), s.z));\n"
        + "  a += texture(uSh, vec3(s.xy + t * vec2(-0.09, 0.93), s.z)); a += texture(uSh, vec3(s.xy + t * vec2(0.34, 0.29), s.z));\n"
        + "  a += texture(uSh, vec3(s.xy + t * vec2(-1.7, 1.2), s.z)); a += texture(uSh, vec3(s.xy + t * vec2(1.6, 1.4), s.z));\n"
        + "  a += texture(uSh, vec3(s.xy + t * vec2(0.2, -1.9), s.z)); return a * 0.142857;\n"
        + "}\n"
        + "float shadow(vec3 p, vec3 n) {\n"
        + "  float d = distance(p, uCam), nl = clamp(dot(n, uSun), 0.0, 1.0); vec3 o = n * (0.03 + 0.05 * (1.0 - nl));\n"
        + "  float f = smoothstep(uShP.z * 0.8, uShP.z, d), s = 1.0;\n"
        + "  if (f < 1.0) s = shadowAt(0, p + o, 0.0006);\n"
        + "  if (f > 0.0) s = mix(s, shadowAt(1, p + o * 2.5, 0.0009), f);\n"
        + "  return mix(s, 1.0, smoothstep(uShP.w * 0.8, uShP.w, d));\n"
        + "}\n"
        + "float lampara(int s, vec3 p, vec3 n) {\n"
        + "  vec4 L = s == 0 ? uSP[0] : (s == 1 ? uSP[1] : uSP[2]); vec3 v = p + n * 0.05 - L.xyz, a = abs(v); vec2 q; float m, f;\n"
        + "  if (a.x >= a.y && a.x >= a.z) { m = a.x; q = v.zy; f = v.x > 0.0 ? 0.0 : 1.0; } else if (a.y >= a.z) { m = a.y; q = v.xz; f = v.y > 0.0 ? 2.0 : 3.0; } else { m = a.z; q = v.xy; f = v.z > 0.0 ? 4.0 : 5.0; }\n"
        + "  q = (vec2(f, float(s)) + q / m * 0.4825 + 0.5) * uSN.xy; m -= 0.03 + m * 0.012; float z = L.w / (L.w - 0.3) * (1.0 - 0.3 / max(m, 0.3)); vec2 t = uSN.xy * uSN.z;\n"
        + "  float b = texture(uShL, vec3(q + t * vec2(-0.9, -0.4), z)) + texture(uShL, vec3(q + t * vec2(0.4, -0.9), z)) + texture(uShL, vec3(q + t * vec2(0.9, 0.4), z)) + texture(uShL, vec3(q + t * vec2(-0.4, 0.9), z)) + texture(uShL, vec3(q, z));\n"
        + "  return mix(1.0, b * 0.2, s == 0 ? uSF.x : (s == 1 ? uSF.y : uSF.z));\n"
        + "}\n"
        + "vec3 fogged(vec3 c, vec3 p) {\n"
        + "  vec3 v = p - uCam; float d = length(v); v /= max(d, 0.001);\n"
        + "  float h = exp(-max(0.0, (p.y + uCam.y) * 0.5 - uFog2.x) * uFog2.y), f = 1.0 - exp(-max(0.0, d - uFog2.z) * uFog.w * h);\n"
        + "  float s = pow(max(dot(v, uSun), 0.0), 8.0); return mix(c, uFog.rgb + uSunCol * s * uFog2.w, clamp(f, 0.0, 1.0));\n"
        + "}\n"
        + "vec3 brdf(vec3 n, vec3 v, vec3 l, vec3 alb, vec3 f0, float a2, float k, float nv, float wrap) {\n"
        + "  float nl = dot(n, l), w = clamp((nl + wrap) / (1.0 + wrap), 0.0, 1.0); nl = max(nl, 0.0);\n"
        + "  vec3 h = normalize(l + v); float nh = max(dot(n, h), 0.0), vh = max(dot(v, h), 0.0), d = nh * nh * (a2 - 1.0) + 1.0;\n"
        + "  float D = min(a2 / (3.1416 * d * d), 60.0), G = 0.25 / ((nl * (1.0 - k) + k) * (nv * (1.0 - k) + k));\n"
        + "  vec3 F = f0 + (1.0 - f0) * pow(max(1.0 - vh, 0.0), 5.0); return alb * w + F * (D * G * nl * 3.1416);\n"
        + "}\n"
        // light of the surroundings on a surface (amb) and seen from it in the direction r (ref)
        + "void entorno(vec3 p, vec3 n, vec3 gn, vec3 r, float rough, out vec3 amb, out vec3 ref) {\n"
        + "  amb = mix(uGnd, mix(uHor, uZen, 0.5), 0.5 + 0.5 * n.y); amb = mix(amb, skyLite(n, 1.0), 0.35); ref = skyLite(r, rough); if (uGO.w <= 0.0) return;\n"
        + "  vec3 g = (p + gn * uGS.w - uGO.xyz) * uGS.xyz, e = smoothstep(vec3(0.0), vec3(0.07, 0.02, 0.07), min(g, vec3(1.0, 1.0, 1.0) - g)); float k = uGO.w * e.x * e.z * smoothstep(1.0, 0.92, g.y); if (k <= 0.0) return;\n"
        + "  vec4 a = texture(uG0, g); vec3 G, R; if (uGQ.x < 0.5) { G = a.rgb; R = a.rgb; } else { vec4 b = texture(uG1, g), c = texture(uG2, g); vec3 X = vec3(a.w, b.z, c.y), Y = vec3(b.x, b.w, c.z), Z = vec3(b.y, c.x, c.w); G = max(a.rgb + 0.667 * (n.x * X + n.y * Y + n.z * Z), a.rgb * 0.08); R = max(a.rgb + 0.9 * (r.x * X + r.y * Y + r.z * Z), a.rgb * 0.08); }\n"
        + "  vec3 s = skyLite(r, 1.0); float v = clamp(dot(R, vec3(0.3, 0.59, 0.11)) / max(dot(s, vec3(0.3, 0.59, 0.11)), 1e-3) * 1.15 - 0.10, 0.0, 1.0); G = mix(vec3(dot(G, vec3(0.3, 0.59, 0.11))), G, 0.80); G *= uGQ.y; const vec3 LU = vec3(0.3, 0.59, 0.11); G *= clamp(pow(max(dot(amb, LU), 1e-4) / max(dot(G, LU), 1e-4), 0.42), 1.0, 2.4); amb = mix(amb, G + amb * 0.13, k); ref = mix(ref, mix(ref * v, R, max(smoothstep(0.15, 0.65, rough), (1.0 - v) * 0.8)), k);\n"
        + "}\n"
        + "float gSol;\n"
        + "vec3 shade(vec3 p, vec3 n, vec3 gn, vec3 alb, float rough, float metal, float ao, float wrap) {\n"
        + "  vec3 v = normalize(uCam - p); float nv = max(dot(n, v), 0.03); rough = clamp(rough, 0.06, 1.0);\n"
        + "  vec3 f0 = mix(vec3(0.04), alb, metal), dif = alb * (1.0 - metal); float a = rough * rough, a2 = a * a, k = (rough + 1.0) * (rough + 1.0) * 0.125;\n"
        + "  float sh = dot(gn, uSun) > -wrap - 0.02 ? shadow(p, gn) : 0.0; gSol = sh;\n"
        + "  vec3 c = brdf(n, v, uSun, dif, f0, a2, k, nv, wrap) * uSunCol * sh;\n"
        + "  vec3 r = reflect(-v, n), amb, ref; entorno(p, n, gn, r, rough, amb, ref);\n"
        + "  c += dif * amb * ao; vec3 F = f0 + (max(vec3(1.0 - rough), f0) - f0) * pow(max(1.0 - nv, 0.0), 5.0);\n"
        + "  c += ref * F * mix(1.0, ao, 0.8) * mix(1.0, 0.55, rough);\n"
        + "  for (int i = 0; i < 8; i++) { if (i >= uLN) break;\n"
        + "    vec3 L = uLP[i].xyz - p; float d2 = dot(L, L), R = uLP[i].w; if (d2 > R * R) continue; float d = sqrt(d2);\n"
        + "    float at = 1.0 - d2 / (R * R); at = at * at / (0.35 + d2); if (uLC[i].w > -0.5) at *= lampara(int(uLC[i].w + 0.5), p, gn); c += brdf(n, v, L / max(d, 0.01), dif, f0, a2, k, nv, wrap) * uLC[i].rgb * at; }\n"
        + "  return c;\n"
        + "}\n";

    // ------------------------------------------------------------------- instanced solid objects ----

    static final String OBJ_VS =
        "layout(location=0) in vec3 aPos; layout(location=1) in vec3 aNor; layout(location=2) in vec3 aBev; layout(location=3) in vec2 aUv;\n"
        + "layout(location=4) in vec4 iPos; layout(location=5) in vec4 iRot; layout(location=6) in vec4 iScl; layout(location=7) in vec4 iCol; layout(location=8) in vec4 iPar;\n"
        + "uniform mat4 uVP; uniform float uBox, uSuelta;\n"
        + "out vec3 vP, vN, vL, vLN; out vec4 vUv; out float vBr; flat out vec4 vRot, vCol, vPar; flat out vec4 vSc;\n"
        + "vec3 rot(vec4 q, vec3 v) { vec3 t = 2.0 * cross(q.xyz, v); return v + q.w * t + cross(q.xyz, t); }\n"
        + "void main() {\n"
        + "  vec3 s = uSuelta > 0.5 ? vec3(1.0) : iScl.xyz; float b = min(iScl.w, 0.45 * min(s.x, min(s.y, s.z))) * uBox;\n"
        + "  vec3 l = aPos * (s - b) + aBev * b; vec3 n = uBox + uSuelta > 0.5 ? aNor : normalize(aNor / max(s, vec3(1e-4)));\n"
        + "  vL = l; vLN = n; vP = iPos.xyz + rot(iRot, l); vN = rot(iRot, n); vUv = uSuelta > 0.5 ? vec4(aUv, aBev.xy) : vec4(aUv, 0.0, 0.0); vBr = uSuelta > 0.5 ? aBev.z : 0.0; vRot = iRot; vCol = iCol; vPar = iPar; vSc = vec4(iScl.xyz, iPos.w);\n"
        + "  gl_Position = uVP * vec4(vP, 1.0);\n"
        + "}\n";

    static final String OBJ_FS =
        "in vec3 vP, vN, vL, vLN; in vec4 vUv; in float vBr; flat in vec4 vRot, vCol, vPar; flat in vec4 vSc; out vec4 o;\n"
        + "uniform sampler2DArray uTA, uTN; uniform vec4 uMat[24]; uniform float uWrap, uBox, uSuelta, uGlass;\n" + LIGHT
        + "vec3 rot(vec4 q, vec3 v) { vec3 t = 2.0 * cross(q.xyz, v); return v + q.w * t + cross(q.xyz, t); }\n"
        + "void main() {\n"
        + "  int m = int(vSc.w + 0.5); vec4 M = uMat[m]; float tile = vPar.x > 0.0 ? vPar.x : M.x;\n"
        + "  vec3 a = abs(vLN), T, B; vec2 uv; vec3 N0 = normalize(vLN); float seed = vPar.y;\n"
        + "  if (uWrap > 0.5) { float n = max(1.0, floor(6.2832 * vSc.x / tile + 0.5)); uv = vec2(vUv.x * n, vUv.y * vSc.y / tile);\n"
        + "    B = vec3(0.0, -1.0, 0.0); T = normalize(cross(vec3(0.0, 1.0, 0.0), N0) + vec3(1e-4, 0.0, 0.0)); B = normalize(cross(T, N0)); if (M.w > 0.5) { uv = uv.yx; vec3 t = T; T = -B; B = t; }\n"
        + "    if (a.y > 0.8) { uv = vL.xz / tile; T = vec3(1.0, 0.0, 0.0); B = vec3(0.0, 0.0, 1.0); }\n"
        + "  } else {\n"
        + "    vec2 e; if (a.y >= a.x && a.y >= a.z) { uv = vL.xz; e = vSc.xz; T = vec3(1.0, 0.0, 0.0); B = vec3(0.0, 0.0, 1.0); }\n"
        + "    else if (a.x >= a.z) { uv = vec2(vL.z, -vL.y); e = vSc.zy; T = vec3(0.0, 0.0, 1.0); B = vec3(0.0, -1.0, 0.0); }\n"
        + "    else { uv = vec2(vL.x, -vL.y); e = vSc.xy; T = vec3(1.0, 0.0, 0.0); B = vec3(0.0, -1.0, 0.0); }\n"
        + "    if (uSuelta > 0.5) { uv = vUv.xy; if (vUv.z > 0.5) { vec3 t = T; T = B; B = t; } }\n"
        + "    else { if (M.w > 0.5 && e.y > e.x) { uv = uv.yx; vec3 t = T; T = B; B = t; } uv /= tile; }\n"
        + "  }\n"
        + "  uv += seed * vec2(0.37, 0.71);\n"
        + "  vec4 A = texture(uTA, vec3(uv, float(m))), N = texture(uTN, vec3(uv, float(m)));\n"
        + "  float big = max(vSc.x, max(vSc.y, vSc.z)); if (big > 6.0) { float mv = texture(uTA, vec3(uv * 0.137 + 0.31, float(m)), 3.5).g / max(textureLod(uTA, vec3(uv, float(m)), 8.0).g, 0.05); A.rgb *= mix(1.0, mv, 0.55); if (big > 90.0) { float mw = texture(uTA, vec3(uv * 0.0213 + 0.17, float(m)), 3.6).g / max(textureLod(uTA, vec3(uv, float(m)), 8.0).g, 0.05); A.rgb *= mix(1.0, mw, 0.6) * vec3(0.94 + 0.10 * mw, 1.0, 1.0); } }\n"
        + "  vec3 alb = A.rgb * A.rgb * mix(vec3(1.0), vCol.rgb, A.a) * (1.0 + vUv.w * uSuelta); float rough = mix(N.b, 0.95, max(0.0, -vUv.w * uSuelta)), ao = N.a, metal = M.z;\n"
        + "  if (vPar.w > 0.0) { metal = max(metal, vPar.w - 1.0); rough *= mix(1.0, 0.45, clamp(vPar.w, 0.0, 1.0)); }\n"
        + "  float wear = uBox > 0.5 ? 1.0 - smoothstep(0.76, 0.93, max(a.x, max(a.y, a.z)) / length(vLN)) : 0.0; alb *= 1.0 + wear * M.y * 0.28; vec2 nn = (N.rg - 0.5) * 2.0 * M.y;\n"
        + "  vec3 n = normalize(N0 + T * nn.x + B * nn.y); vec3 gn = normalize(vN); n = normalize(rot(vRot, n)); if (!gl_FrontFacing) { n = -n; gn = -gn; }\n"
        + "  if (uGlass > 0.5) {\n"
        + "    vec3 v = normalize(uCam - vP); float f = 0.05 + 0.95 * pow(max(1.0 - abs(dot(gn, v)), 0.0), 4.0); vec3 r = skyLite(reflect(-v, gn), 0.05);\n"
        + "    float s = pow(max(dot(reflect(-v, gn), uSun), 0.0), 500.0) * 40.0; float al = clamp(vCol.a + f * 0.8, 0.0, 1.0);\n"
        + "    o = vec4(fogged(r * f + vCol.rgb * vCol.a * (uZen * 0.5 + uSunCol * 0.12) + uSunCol * s + vCol.rgb * vPar.z, vP), al); return;\n"
        + "  }\n"
        + "  vec3 c = shade(vP, n, gn, alb, rough, metal, ao, 0.0) + vCol.rgb * vPar.z * mix(0.4, 1.0, A.a);\n"
        + "  if (vBr > 0.01) { float q = sin(vP.x * 7.0 + vP.y * 3.0 + uTime * 1.9) * sin(vP.y * 9.0 - uTime * 2.7) * sin(vP.z * 8.0 + vP.y * 4.0 + uTime * 1.3) * 0.5 + 0.5; c += vec3(3.2, 0.62, 0.06) * vBr * vBr * (0.12 + 1.5 * q * q * (1.15 - ao)); }\n"        // embers in the cracks
        + "  o = vec4(fogged(c, vP), 1.0);\n"
        + "}\n";

    static final String OBJ_SH_VS =
        "layout(location=0) in vec3 aPos; layout(location=2) in vec3 aBev; layout(location=4) in vec4 iPos; layout(location=5) in vec4 iRot; layout(location=6) in vec4 iScl;\n"
        + "uniform mat4 uVP; uniform float uBox, uSuelta;\n"
        + "vec3 rot(vec4 q, vec3 v) { vec3 t = 2.0 * cross(q.xyz, v); return v + q.w * t + cross(q.xyz, t); }\n"
        + "void main() { vec3 s = uSuelta > 0.5 ? vec3(1.0) : iScl.xyz; float b = min(iScl.w, 0.45 * min(s.x, min(s.y, s.z))) * uBox; gl_Position = uVP * vec4(iPos.xyz + rot(iRot, aPos * (s - b) + aBev * b), 1.0); }\n";
    static final String NULL_FS = "void main() { }\n";

    // -------------------------------------------------------------------------------- characters ----

    /** Capes (type 9) and wings (10) move by themselves; the wind of whoever wears them pushes them. */
    private static final String SKIN = "uniform vec4 uB[45]; uniform float uTime; uniform vec3 uAire;\n"
        + "vec3 ondea(vec3 p, float ty) { if (ty > 8.5 && ty < 9.5) { float k = clamp((1.38 - p.y) / 0.95, 0.0, 1.0); p.z += k * (0.018 + 0.030 * sin(uTime * 3.1 + p.y * 7.0 + p.x * 5.0) + 0.012 * sin(uTime * 7.3 - p.y * 15.0)); }\n"
        + "  else if (ty > 9.5 && ty < 10.5) { float k = max(abs(p.x) - 0.05, 0.0); p.z += k * (0.16 * sin(uTime * 3.4) - 0.05); p.y += k * k * 0.25 * sin(uTime * 3.4 + 0.6); } return p; }\n"
        + "vec3 sopla(vec3 b, float ty) { if (ty < 8.5 || ty > 9.5) return vec3(0.0); float k = clamp((1.38 - b.y) / 0.95, 0.0, 1.0), f = length(uAire); return uAire * pow(k, 1.3) * 1.5 + vec3(0.0, f * k * 0.10, 0.0) + k * f * 0.16 * vec3(sin(uTime * 17.0 + b.y * 13.0), sin(uTime * 21.0 + b.x * 17.0 + b.y * 9.0), cos(uTime * 15.0 + b.y * 11.0)); }\n"
        + "float gDobla, gCo; vec3 gA, gB, gC;\n"
        + "void skin(vec3 p, vec3 n, out vec3 P, out vec3 N) { vec4 a = vec4(0.0), b = vec4(0.0), c = vec4(0.0); gCo = 0.0;\n"
        + "  for (int i = 0; i < 4; i++) { int k = int(aBone[i] + 0.5) * 3; float w = aWei[i]; if (dot(uB[k].xyz, uB[k].xyz) < 0.01) gCo += w; a += uB[k] * w; b += uB[k + 1] * w; c += uB[k + 2] * w; }\n"
        + "  vec4 q = vec4(p, 1.0); P = vec3(dot(a, q), dot(b, q), dot(c, q)); N = vec3(dot(a.xyz, n), dot(b.xyz, n), dot(c.xyz, n)); gA = a.xyz; gB = b.xyz; gC = c.xyz; gDobla = 3.0 - dot(a.xyz, a.xyz) - dot(b.xyz, b.xyz) - dot(c.xyz, c.xyz); }\n";
    /** Where the edge of a lid is: height angle over the middle of the eye. x: from the inner corner (-1) to the outer (1). */
    private static final String PARPADO = "uniform vec4 uFace, uFace2;\n"
        + "float parpado(float x, float bajo) { float sm = max(uFace.z, 0.0), w = uFace2.y, b = uFace.x; if (bajo > 0.5) return -0.62 + sm * 0.17 - 0.10 * w + b * 0.27; float e = 0.56 + 0.26 * w - max(sm - 0.5, 0.0) * 0.16 + uFace.w * (0.26 * x - 0.13); return mix(e, -0.36, b); }\n";
    /** The face, the lids and the fingers. The marks are left by tools/personajes.py. */
    private static final String GESTO = PARPADO + "uniform vec4 uDedos;\n"
        + "void gira(inout vec2 p, inout vec2 n, vec2 c, float a) { float s = sin(a), k = cos(a); vec2 q = p - c; p = c + vec2(q.x * k - q.y * s, q.x * s + q.y * k); n = vec2(n.x * k - n.y * s, n.x * s + n.y * k); }\n"
        + "void dedos(inout vec3 p, inout vec3 n, float id) {\n"
        + "  float s = sign(p.x); vec2 cs = s < 0.0 ? uDedos.xy : uDedos.zw, q = vec2(abs(p.x) - 0.185, 1.385 - p.y) * 0.70710678; float t;\n"
        + "  vec3 a = vec3(q.x + q.y - 0.52, q.y - q.x, -p.z), m = vec3((n.x * s - n.y) * 0.70710678, (-n.y - n.x * s) * 0.70710678, -n.z); float u = a.x;\n"         // along the finger, towards the palm, towards the thumb
        + "  if (id < 4.5) { vec3 d = id < 1.5 ? vec3(0.093, 0.035, 0.070) : (id < 2.5 ? vec3(0.097, 0.0118, 0.078) : (id < 3.5 ? vec3(0.094, -0.0115, 0.073) : vec3(0.086, -0.0335, 0.057))); float c = cs.x * (0.88 + 0.05 * id);\n"
        + "    t = d.x + d.z * 0.75; gira(a.xy, m.xy, vec2(t, 0.004), c * 1.10 * smoothstep(t - 0.008, t + 0.008, u)); t = d.x + d.z * 0.46; gira(a.xy, m.xy, vec2(t, 0.004), c * 1.75 * smoothstep(t - 0.010, t + 0.010, u));\n"
        + "    t = d.x - 0.004; float k = smoothstep(t - 0.014, t + 0.014, u); gira(a.xy, m.xy, vec2(t, 0.006), (c * 1.45 - 0.05) * k); gira(a.xz, m.xz, vec2(t - 0.03, d.y * 0.6), cs.y * d.y * 5.5 * k); }\n"
        + "  else { vec3 b = vec3(0.026, 0.008, 0.030), e = vec3(0.770, 0.257, 0.584); t = dot(a - b, e); gira(a.xz, m.xz, vec2(0.060, 0.056), -cs.x * 1.15 * smoothstep(0.034, 0.056, t)); t = smoothstep(-0.012, 0.018, t);\n"
        + "    gira(a.zy, m.zy, b.zy, cs.x * 1.05 * t); gira(a.xz, m.xz, b.xz, (cs.y * 0.30 - cs.x * 0.25) * t); }\n"
        + "  a.x += 0.52; p = vec3(s * ((a.x - a.y) * 0.70710678 + 0.185), 1.385 - (a.x + a.y) * 0.70710678, -a.z); n = vec3(s * (m.x - m.y) * 0.70710678, -(m.x + m.y) * 0.70710678, -m.z); }\n"
        + "vec3 gesto(vec3 p, vec4 m, inout vec3 n) { int ty = int(m.y + 0.5); float w = m.w / 255.0, s = sign(p.x);\n"
        + "  if (ty == 2 || ty == 12 || (ty == 7 && p.y < 1.62 && p.z < -0.02)) {\n"
        + "    if (ty != 12) { float sm = uFace.z; vec3 d = p - vec3(s * 0.034, 1.530, -0.112), e = p - vec3(s * 0.052, 1.566, -0.100); p += exp(-dot(d, d) * 950.0) * vec3(s * (0.0120 * sm - 0.0100 * uFace.y), 0.0165 * sm, 0.0040 * abs(sm)) + exp(-dot(e, e) * 1500.0) * max(sm, 0.0) * vec3(s * 0.002, 0.0045, -0.0045); }\n"
        + "    gira(p.zy, n.zy, vec2(0.0, 1.585), (uFace.y * 0.34 - 0.104) * w); }\n"
        + "  else if (ty == 13) { float u = clamp((abs(p.x) - 0.018) / 0.065, 0.0, 1.0), h = uFace2.x * 0.013 + uFace.w * mix(-0.0125, 0.0070, u); p += vec3(-uFace.w * 0.0045 * (1.0 - u) * s, h, h * 0.45); }\n"
        + "  else if (ty == 14) { vec3 c = vec3(s * 0.050, 1.612, -0.098), R = vec3(0.0351, 0.0376, 0.0316), q = (p - c) / R; float a = parpado(q.x * s, w) - (w > 0.5 ? -0.663 : 0.611), S = sin(a), K = cos(a); q.yz = vec2(q.y * K - q.z * S, q.z * K + q.y * S); n.yz = vec2(n.y * K - n.z * S, n.z * K + n.y * S); p = c + q * R; }\n"
        + "  else if (m.w > 0.5 && m.w < 5.5 && abs(p.x) > 0.5) dedos(p, n, m.w);\n"
        + "  return p; }\n";
    static final String CHAR_VS =
        "layout(location=0) in vec4 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aBone; layout(location=3) in vec4 aWei; layout(location=4) in vec4 aM;\n"
        + "uniform mat4 uVP; uniform vec4 uDmg[4];\n" + SKIN + GESTO
        + "out vec3 vP, vN, vB, vBN, vT; flat out vec3 vM; out float vAo, vD, vDo, vCo, vS;\n"
        + "void main() { vB = aPos.xyz / 8192.0; vBN = aNor.xyz; vec3 n = vBN, b = gesto(vB, aM, n); skin(ondea(b, aM.y), n, vP, vN); vP += sopla(b, aM.y); vM = vec3(aM.xy, aM.w / 255.0); vAo = aM.z / 255.0; vD = 0.0; vS = 0.0; vCo = gCo; vDo = max(gDobla, 0.0); vec3 t = cross(n, vec3(0.03 - vB.z, 0.0, vB.x)); vT = vec3(dot(gA, t), dot(gB, t), dot(gC, t));\n"
        + "  for (int i = 0; i < 4; i++) { int k = int(aBone[i] + 0.5); float q = uDmg[k / 4][k - (k / 4) * 4]; vD += fract(q) * aWei[i]; vS += floor(q) * aWei[i]; }\n"
        + "  gl_Position = uVP * vec4(vP, 1.0); }\n";
    static final String CHAR_SH_VS =
        "layout(location=0) in vec4 aPos; layout(location=2) in vec4 aBone; layout(location=3) in vec4 aWei; layout(location=4) in vec4 aM; uniform mat4 uVP;\n" + SKIN + GESTO
        + "void main() { vec3 P, N, n = vec3(0.0), b = gesto(aPos.xyz / 8192.0, aM, n); skin(ondea(b, aM.y), n, P, N); P += sopla(b, aM.y); gl_Position = uVP * vec4(P, 1.0); }\n";

    static final String CHAR_FS =
        "in vec3 vP, vN, vB, vBN, vT; flat in vec3 vM; in float vAo, vD, vDo, vCo, vS; out vec4 o;\n"
        + "uniform sampler2DArray uTA, uTN; uniform vec4 uPal[12]; uniform vec4 uTint; uniform int uPat; uniform float uGlass, uZom;\n" + PARPADO + LIGHT
        + "float seg(vec2 p, vec2 a, vec2 b) { vec2 q = p - a, d = b - a; return length(q - d * clamp(dot(q, d) / dot(d, d), 0.0, 1.0)); }\n"
        + "float star(vec2 p, float r) { float a = atan(p.x, p.y), s = 1.2566; a = mod(a + s * 0.5, s) - s * 0.5; vec2 q = length(p) * vec2(sin(abs(a)), cos(a)); return (dot(q - vec2(0.0, r), normalize(vec2(1.18, 0.36)))); }\n"
        + "float aa(float d) { return clamp(0.5 - d / max(fwidth(d), 1e-5), 0.0, 1.0); }\n"
        // the suits of the wardrobe: 8 plain, 9 flames, 10 skeleton, 11 bolt, 12 dots, 13 racing, 14 camouflage, 15 dinner jacket, 16 hoops, 17 galaxy, 18 hawaiian
        + "float ruido(vec3 p) { return sin(p.x + sin(p.y * 1.7)) * sin(p.y * 1.3 + sin(p.z)) * sin(p.z * 1.1 + p.x * 0.6); }\n"
        + "vec3 traje(vec3 c, vec2 q, float arm, float front) { float ax = abs(q.x), al = (ax - 0.185) * 0.7071 + (1.385 - q.y) * 0.7071, h = arm > 0.5 ? 0.54 - al : (q.y > 0.95 ? q.y - 0.97 : q.y - 0.24); vec3 d2 = uPal[2].rgb, d3 = uPal[3].rgb;\n"
        + "  vec2 en = arm > 0.5 ? vec2(atan((ax - 0.185) * 0.7071 - (1.385 - q.y) * 0.7071, -vB.z) * 0.058 + 0.5, al) : (q.y > 0.95 ? vec2(atan(q.x, -vB.z * 1.35) * 0.150, q.y) : vec2((atan(ax - 0.097, -vB.z) * 0.082 + 0.4) * sign(q.x), q.y));\n"
        + "  if (uPat == 9) { float t = en.x * 34.0, w = 0.5 + 0.5 * sin(t + sin(h * 16.0) * 0.9), k = arm > 0.5 ? 0.55 : 1.0, l = (0.16 + 0.30 * w * w + 0.05 * sin(t * 2.3)) * k; c = mix(c, d2, aa(h - l)); c = mix(c, uPal[10].rgb, aa(h - l * 0.66)); c = mix(c, vec3(1.0, 0.72, 0.10), aa(h - l * 0.34)); }\n"
        + "  else if (uPat == 10) { vec2 p = vec2(ax, q.y); float b = 9.0; if (arm > 0.5) { b = min(seg(p, vec2(0.215, 1.355), vec2(0.360, 1.210)), seg(p, vec2(0.392, 1.178), vec2(0.535, 1.035))) - 0.0105; b = min(b, length(p - vec2(0.376, 1.194)) - 0.021); b = min(b, length(p - vec2(0.205, 1.365)) - 0.021); }\n"
        + "      else if (q.y > 0.93) { b = min(max(ax - 0.0125, abs(q.y - 1.17) - 0.20), max(abs(mod(q.y, 0.030) - 0.015) - 0.0105, max(ax - 0.019, abs(q.y - 1.17) - 0.20))); float r = q.y + ax * ax * 3.2; b = min(b, max(max(abs(mod(r, 0.058) - 0.029) - 0.0105, abs(q.y - 1.235) - 0.118), ax - (0.128 - 0.30 * max(1.20 - q.y, 0.0)))); b = min(b, seg(p, vec2(0.02, 1.372), vec2(0.150, 1.385)) - 0.0105); b = min(b, max(length((p - vec2(0.052, 0.985)) * vec2(1.0, 1.25)) - 0.058, 0.020 - length(p - vec2(0.056, 0.972)))); }\n"
        + "      else { b = min(seg(p, vec2(0.093, 0.885), vec2(0.098, 0.545)), seg(p, vec2(0.098, 0.445), vec2(0.098, 0.12)) ) - 0.0125; b = min(b, length(p - vec2(0.093, 0.900)) - 0.027); b = min(b, length((p - vec2(0.098, 0.490)) * vec2(1.0, 0.8)) - 0.026); } c = mix(c, d3, aa(b)); }\n"
        + "  else if (uPat == 11) { vec2 p = (q - vec2(0.0, 1.235)) * vec2(front > 0.5 ? 1.0 : -1.0, 1.0); float k = p.y > 0.0 ? 1.0 : -1.0; p *= k; float b = max(max(-p.y - 0.004, p.y - 0.115 + (p.x) * 0.10), max(p.x - 0.022 - p.y * 0.42, -p.x - 0.052 + p.y * 0.42)); if (arm > 0.5) b = abs(al - 0.16 + abs(fract(vB.z * 9.0) - 0.5) * 0.08) - 0.018; else if (q.y < 0.95) b = max(abs(ax - 0.150 + abs(fract(q.y * 5.0) - 0.5) * 0.05) - 0.014, abs(vB.z) - 0.09); c = mix(c, vec3(0.02), aa(b - 0.009)); c = mix(c, d3, aa(b)); }\n"
        + "  else if (uPat == 12) { vec2 g = en * 13.0; g.x += 0.5 * mod(floor(g.y), 2.0); c = mix(c, d3, aa((length(fract(g) - 0.5) - 0.27) / 13.0)); }\n"
        + "  else if (uPat == 13) { vec2 k = step(0.5, fract(en * 14.0)); vec3 w = mix(d3, vec3(0.025), abs(k.x - k.y)); float b = arm > 0.5 ? abs(al - 0.12) - 0.036 : (q.y > 0.95 ? abs(q.y - 1.215 - q.x * 0.22) - 0.0714 : max(ax * 0.0 + abs(vB.z) - 0.036, 0.095 - ax)); c = mix(c, d2, aa(b - 0.010)); c = mix(c, w, aa(b)); }\n"
        + "  else if (uPat == 14) { float a = ruido(vB * 21.0), b = ruido(vB.zxy * 17.0 + 4.0); c = mix(c, c * 0.42, aa((0.10 - a) * 0.05)); c = mix(c, c * 1.5 + 0.03, aa((0.16 - b) * 0.05)); c = mix(c, vec3(0.03, 0.035, 0.025), aa((0.20 - ruido(vB.yzx * 19.0 + 9.0)) * 0.05)); }\n"
        + "  else if (uPat == 15) { if (front > 0.5 && arm < 0.5 && q.y > 0.99) { float v = ax - max(q.y - 1.035, 0.0) * 0.27, l = ax - 0.030 - max(q.y - 1.030, 0.0) * 0.33; c = mix(c, c * 2.4 + 0.012, aa(l) * step(1.03, q.y)); c = mix(c, d3, aa(v) * step(1.035, q.y)); c = mix(c, vec3(0.03), aa(length(vec2(q.x, mod(q.y, 0.075) - 0.0375)) - 0.0065) * step(1.05, q.y) * step(q.y, 1.32)); float bt = max(abs(q.y - 1.345) - 0.006 - ax * 0.42, ax - 0.052); c = mix(c, d2, aa(bt)); c = mix(c, d2, aa(max(abs(q.x + 0.095) - 0.020, abs(q.y - 1.265) - 0.011))); } else if (q.y < 0.95 && arm < 0.5) c = mix(c, c * 2.4 + 0.012, aa(max(abs(vB.z) - 0.010, 0.09 - ax))); }\n"
        + "  else if (uPat == 16) { float g = arm > 0.5 ? al : q.y; c = mix(c, d3, aa((abs(fract(g * 9.0) - 0.5) - 0.25) / 9.0)); }\n"
        + "  else if (uPat == 17) { float a = ruido(vB * 9.0) + 0.5 * ruido(vB.zxy * 19.0); vec3 n = mix(c * 0.16, d2 * 0.75, smoothstep(0.0, 0.75, a)); n = mix(n, uPal[6].rgb * 0.8, smoothstep(0.30, 0.95, ruido(vB.yzx * 11.0 + 2.0))); vec2 g = en * 30.0, i = floor(g); float s = fract(sin(dot(i, vec2(12.99, 78.23))) * 43758.5); c = n + step(0.80, s) * smoothstep(0.16 + 0.20 * fract(s * 37.0), 0.02, length(fract(g) - 0.5)) * vec3(1.6, 1.5, 1.3); }\n"
        + "  else if (uPat == 18) { vec2 g = en * 9.0; g.x += 0.5 * mod(floor(g.y), 2.0); vec2 f = fract(g) - 0.5; float s = fract(sin(dot(floor(g), vec2(12.99, 78.23))) * 437.5), a = atan(f.x, f.y) + s * 6.0; c = mix(c, vec3(0.05, 0.22, 0.09), aa((length(f - vec2(0.16, -0.24)) - 0.17) / 9.0)); c = mix(c, s > 0.5 ? uPal[6].rgb : d3, aa((length(f) - 0.20 - 0.10 * cos(a * 5.0)) / 9.0)); c = mix(c, vec3(0.95, 0.65, 0.10), aa((length(f) - 0.07) / 9.0)); }\n"
        + "  return c; }\n"
        + "float az(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); vec4 h = fract(sin(vec4(dot(i, vec2(12.99, 78.23)), dot(i + vec2(1.0, 0.0), vec2(12.99, 78.23)), dot(i + vec2(0.0, 1.0), vec2(12.99, 78.23)), dot(i + 1.0, vec2(12.99, 78.23)))) * 43758.5453); return mix(mix(h.x, h.y, f.x), mix(h.z, h.w, f.x), f.y); }\n"
        // a relief of height h (metres) on the surface, from how it changes from one pixel to the next
        + "vec3 relieve(vec3 n, float h) { vec3 x = dFdx(vP), y = dFdy(vP), a = cross(y, n), b = cross(n, x); float d = dot(x, a); return normalize(abs(d) * n - sign(d) * (dFdx(h) * a + dFdy(h) * b) + n * 1e-12); }\n"
        // folds of the cloth: they hang from what is above and pile up where the body bends
        + "float pliegues() { float ax = abs(vB.x), al = (ax - 0.185) * 0.7071 + (1.385 - vB.y) * 0.7071, filo = al - 0.02 - (vB.y - 1.30) * 0.6, brazo = step(0.0, filo) * step(0.17, ax), pierna = smoothstep(0.93, 0.84, vB.y) * (1.0 - brazo), raya = brazo > 0.5 ? 1.0 : smoothstep(0.0, 0.03, abs(vB.y - 0.885)), d = min(vDo * 1.6, 1.0);\n"
        + "  float l = mix(vB.y, al, brazo), c = brazo > 0.5 ? vB.z + 0.4 * ((ax - 0.185) - (1.385 - vB.y)) : (pierna > 0.5 ? vB.z + (ax - 0.098) * 0.7 : vB.x + vB.z * 0.35); float s = sign(vB.x) * 7.0;\n"
        + "  float n = az(vec2(l * 26.0 + s, c * 15.0)), m = az(vec2(l * 13.0 - c * 24.0 + s, c * 21.0 + l * 6.0)); float junta = max(exp(-pow((al - 0.27) * 15.0, 2.0)) * brazo, max(exp(-pow((vB.y - 0.49) * 13.0, 2.0)), exp(-pow((vB.y - 0.16) * 15.0, 2.0)) * 0.9) * pierna);\n"
        + "  float cintura = exp(-pow((vB.y - 1.045) * 15.0, 2.0)) * (1.0 - brazo) * (1.0 - pierna), axila = exp(-pow(al * 11.0, 2.0)) * brazo;\n"
        + "  float r = sin(l * 205.0 + n * 7.0 + c * 30.0) * 0.5 + 0.5; r *= r; float t = sin((c + l * 0.35 + m * 0.045) * 120.0) * 0.5 + 0.5; t *= t;\n"
        + "  return (0.0028 * r * clamp(1.9 - fwidth(l) * 260.0, 0.0, 1.0) * (0.10 + junta * 0.75 + cintura * 0.8 + axila * 0.5 + d * 1.5) * (0.35 + 0.65 * m) + 0.0032 * t * (0.22 + 0.55 * axila + 0.5 * cintura) * m + 0.0036 * m) * smoothstep(0.0, 0.05, abs(filo)) * raya; }\n"
        + "void main() {\n"
        + "  int pal = int(vM.x + 0.5), ty = int(vM.y + 0.5); vec3 c = uPal[pal].rgb; float rough = 0.85, metal = 0.0, wrap = 0.12, ns = 0.35, ao = vAo; vec3 n = normalize(vN), bn = normalize(vBN); float em = 0.0;\n"
        + "  if (uGlass > 0.5) { vec3 v = normalize(uCam - vP); float f = 0.06 + 0.94 * pow(max(1.0 - abs(dot(n, v)), 0.0), 3.0); vec3 r = skyLite(reflect(-v, n), 0.05); float s = pow(max(dot(reflect(-v, n), uSun), 0.0), 300.0) * 30.0;\n"
        + "    o = vec4(fogged(r * f + c * uPal[pal].a * 0.6 + uSunCol * s, vP), clamp(uPal[pal].a + f, 0.0, 1.0)); return; }\n"
        + "  float front = step(vB.z, 0.0); int layer = 16;\n"
        + "  bool piel = ty == 1 || ty == 2 || ty == 14 || ty == 15; if (piel) { rough = 0.50; wrap = 0.16; ns = 0.0; }\n"
        + "  else if (ty == 4) { rough = 0.32; metal = 1.0; layer = 12; ns = 0.15; } else if (ty == 5) { rough = 0.22; layer = 0; ns = 0.05; } else if (ty == 6) { rough = 0.55; layer = 17; ns = 0.3; } else if (ty == 7) { rough = 0.6; wrap = 0.25; }\n"
        + "  vec3 pelo = vec3(0.0); float alto = 0.0, relieveK = 0.0;\n"
        + "  if (ty == 2) {\n"                                                                      // face: lips, cheeks, what is seen inside the mouth
        + "    vec2 q = vB.xy - vec2(0.0, 1.6); float ax = abs(q.x), fz = smoothstep(-0.03, -0.07, vB.z), X = ax / 0.037, dy = vB.y - 1.530;\n"
        + "    c *= 0.94 + 0.12 * az(vB.xy * 60.0 + vB.z * 40.0); c = mix(c, c * vec3(1.03, 0.66, 0.60), fz * 0.55 * smoothstep(0.045, 0.0, length(vec2(ax - 0.066, (q.y + 0.036) * 1.2))));\n"
        + "    c = mix(c, c * vec3(1.02, 0.72, 0.66), 0.55 * max(fz * smoothstep(0.030, 0.0, length(vec2(ax, q.y + 0.018))), smoothstep(0.112, 0.130, ax) * step(q.y, 0.05))); c = mix(c, c * vec3(0.86, 0.72, 0.70), fz * 0.25 * smoothstep(0.047, 0.030, length(vec2(ax - 0.050, (q.y - 0.010) * 1.05))));\n"
        + "    c *= 1.0 - 0.75 * smoothstep(0.0062, 0.0034, length(vec2(ax - 0.0090, (vB.z + 0.1420) * 0.75))) * smoothstep(-0.25, -0.6, bn.y) * step(1.553, vB.y);\n"
        + "    float lb = dy > 0.0 ? dy - 0.0190 * (1.0 - 0.72 * X * X) + 0.0022 * exp(-ax * ax * 60000.0) : -dy - 0.0205 * (1.0 - 0.80 * X * X); lb = aa(max(lb, (ax - 0.036) * 0.6)) * step(vB.z, -0.098); c = mix(c, c * vec3(0.80, 0.47, 0.45), lb * 0.85); rough = mix(rough - 0.10 * fz * smoothstep(0.05, 0.0, ax), 0.33, lb);\n"
        + "    float zl = -0.1335 + X * X * 0.0230, dn = smoothstep(0.0085, 0.0145, vB.z - zl) * step(ax, 0.0345) * step(abs(dy), 0.0185) * step(vB.z, -0.045); c = mix(c, vec3(0.085, 0.012, 0.012), dn); ao *= 1.0 - 0.6 * dn; rough = mix(rough, 0.4, dn);\n"
        + "    alto = (az(vB.xy * 900.0 + vB.z * 700.0) * 0.00010); relieveK = 1.0;\n"
        + "  } else if (ty == 12) { c = pal == 1 ? vec3(0.86, 0.83, 0.76) : vec3(0.62, 0.17, 0.16); ao *= pal == 1 ? 0.75 : 0.8; rough = 0.25; ns = 0.0; wrap = 0.3; if (pal == 1) c *= 0.80 + 0.20 * smoothstep(0.0, 0.10, abs(fract(atan(vB.x, -(vB.z + 0.082)) * 3.2) - 0.5)); }\n"
        + "  else if (ty == 3) {\n"                                                                // eyes
        + "    float s = sign(vB.x); vec2 q = vec2(vB.x - s * 0.050, vB.y - 1.612); vec2 e = q - uFace2.zw; float r = length(e), a = atan(e.y, e.x), k = smoothstep(0.0065, 0.0150, r), pu = 0.0074 - 0.0022 * uFace2.y; vec3 I = uPal[7].rgb;\n"
        + "    c = mix(vec3(0.93, 0.92, 0.90), vec3(0.86, 0.66, 0.62), 0.55 * smoothstep(0.020, 0.036, length(q)) + 0.35 * smoothstep(-0.018, -0.031, q.x * s));\n"
        + "    vec3 ir = I * (0.55 + 0.80 * k * smoothstep(0.0165, 0.010, r)) * (0.72 + 0.40 * az(vec2(a * 9.0, r * 60.0)) + 0.22 * sin(a * 31.0 + sin(a * 7.0) * 2.0)) * (1.0 + 0.5 * smoothstep(0.006, -0.012, e.y)); ir = mix(ir, I * 0.16, smoothstep(0.0128, 0.0152, r)); c = mix(c, ir, aa(r - 0.0158)); c = mix(c, vec3(0.008), aa(r - pu));\n"
        + "    float ed = sin(parpado(q.x * s / 0.0335, 0.0)) * 0.036 - q.y; c *= 0.42 + 0.58 * smoothstep(-0.001, 0.0115, ed); float hl = aa(length(e - vec2(-0.0052, 0.0062)) - 0.0029) + 0.35 * aa(length(e - vec2(0.0050, -0.0062)) - 0.0016); em = hl * 0.9; rough = 0.08; ns = 0.0; ao = mix(0.62, 1.0, smoothstep(0.036, 0.012, length(q)));\n"
        + "  } else if (ty == 14) { float s = sign(vB.x); vec3 q = (vB - vec3(s * 0.050, 1.612, -0.098)) / vec3(0.0351, 0.0376, 0.0316); float a = atan(q.y, -q.z), e = vM.z > 0.5 ? -0.663 - a : a - 0.611; c *= mix(vec3(0.99, 0.90, 0.88), vec3(1.0), vM.z); c *= 1.0 - 0.28 * exp(-pow((e - 0.62) * 9.0, 2.0)) * (1.0 - vM.z);\n"
        + "    c = mix(c, vec3(0.045, 0.028, 0.024), (1.0 - smoothstep(0.045, 0.085, e)) * (vM.z > 0.5 ? 0.25 : 1.0)); ao = max(ao, vM.z > 0.5 ? 0.95 : 0.80); }\n"
        + "  else if (ty == 15) { c = mix(c, vec3(0.95, 0.80, 0.76), 0.45); rough = 0.28; }\n"
        + "  else if (ty == 13) { c = uPal[5].rgb * (0.45 + 0.45 * az(vec2(vB.x * 620.0 + vB.y * 380.0, vB.y * 90.0))); rough = 0.75; ns = 0.0; }\n"
        + "  else if (ty == 7) { float g = atan(vB.x, 0.03 - vB.z), on = g + 0.05 * sin(vB.y * 31.0 + g * 3.0), f = fwidth(on), st = az(vec2(on * 58.0, vB.y * 9.0)), fi = az(vec2(on * 170.0, vB.y * 14.0)), k1 = clamp(1.6 - f * 70.0, 0.0, 1.0), k2 = clamp(1.6 - f * 200.0, 0.0, 1.0);\n"
        + "    float h = 0.5 + (st - 0.5) * k1 * 0.55 + (fi - 0.5) * k2 * 0.65; c *= 0.62 + 0.70 * h; alto = h * 0.0008; relieveK = 1.0; ns = 0.0; rough = 0.62; vec3 T = normalize(vT + vec3(1e-9)); pelo = normalize(T + n * (h - 0.5) * 0.5); }\n"
        + "  else if (pal == 1 || (pal == 2 && uPat == 3) || pal == 3) {\n"                           // clothes
        + "    vec2 q = vB.xy; float arm = step(0.20, abs(q.x));\n"
        + "    if (uPat == 1 && pal == 1) {\n"                                                         // the stuntman's suit
        + "      vec2 f = vec2(q.x, q.y - 1.265); float d = star(f, 0.062); float side = abs(abs(vB.z) - 0.0) - 0.028; if (abs(vB.x) < 0.24 && q.y < 0.95) { float st = max(abs(vB.z) - 0.030, 0.095 - abs(vB.x)); c = mix(c, uPal[2].rgb, aa(st)); c = mix(c, uPal[3].rgb, aa(abs(st) - 0.006) ); }\n"
        + "      if (arm > 0.5) { float al = (abs(q.x) - 0.185) * 0.7071 + (1.385 - q.y) * 0.7071; float st = abs(al - 0.15) - 0.030; c = mix(c, uPal[2].rgb, aa(st)); c = mix(c, uPal[3].rgb, aa(abs(st) - 0.006)); }\n"
        + "      else { float yo = q.y - 1.335 - abs(q.x) * 0.25; c = mix(c, uPal[2].rgb, aa(-yo) * step(1.2, q.y)); c = mix(c, uPal[3].rgb, aa(abs(yo) - 0.006) * step(1.2, q.y)); c = mix(c, uPal[3].rgb, aa(d) * step(abs(vBN.x), 0.8)); c = mix(c, uPal[2].rgb, aa(d + 0.013) * step(abs(vBN.x), 0.8)); if (front > 0.5) c *= 1.0 - 0.45 * aa(abs(q.x) - 0.0022) * step(q.y, 1.18); }\n"
        + "    } else if (uPat == 2 && pal == 1) { vec2 g = vec2(arm > 0.5 ? (abs(q.x) + 1.385 - q.y) : q.x + vB.z * 0.7, arm > 0.5 ? (abs(q.x) - 1.385 + q.y) : q.y); vec2 k = abs(fract(g * 13.0) - 0.5); c = mix(c, uPal[6].rgb * 0.6, 0.5 * (smoothstep(0.30, 0.34, k.x) + smoothstep(0.30, 0.34, k.y))); c = mix(c, vec3(0.9, 0.85, 0.7), 0.5 * smoothstep(0.47, 0.485, max(k.x, k.y))); }\n"
        + "    else if (uPat == 3 && pal == 1) { float g = arm > 0.5 ? (abs(q.x) + 1.385 - q.y) * 0.7071 : q.y; c = mix(c, vec3(0.86, 0.84, 0.78), aa((abs(fract(g * 13.0) - 0.5) - 0.25) / 13.0)); }\n"
        + "    else if (uPat == 4 && ty == 0) { c = mix(c, c * 1.9, aa((abs(fract(q.x * 34.0 + vB.z * 20.0) - 0.5) - 0.05) / 34.0)); if (front > 0.5 && pal == 1) { float b = length(vec2(q.x - 0.028, mod(q.y, 0.07) - 0.035)) - 0.008; c = mix(c, vec3(0.05), aa(b) * step(q.y, 1.2) * step(0.98, q.y)); } }\n"
        + "    else if (uPat == 5 && pal == 1 && arm < 0.5 && front > 0.5) { float b = length(vec2(q.x, mod(q.y, 0.075) - 0.037)) - 0.0085; c *= 1.0 - 0.35 * aa(abs(abs(q.x) - 0.016) - 0.0015); c = mix(c, vec3(0.9, 0.87, 0.78), aa(b)); }\n"
        + "    else if (uPat == 6 && pal == 3) { vec2 f = vec2(q.x, q.y - 1.18); float d = min(max(abs(f.x) - 0.024, abs(f.y) - 0.105), max(abs(f.y - 0.030) - 0.024, abs(f.x) - 0.075)); c = mix(c, uPal[6].rgb, aa(d)); }\n"
        + "    else if (uPat > 7 && pal == 1) c = traje(c, q, arm, front);\n"
        + "    else if (uPat == 7 && pal == 1 && arm < 0.5) { float d = max(abs(q.x) - 0.105, abs(q.y - 1.245) - 0.026); if (front < 0.5) d = max(abs(q.x) - 0.12, abs(q.y - 1.28) - 0.032); c = mix(c, vec3(0.92, 0.90, 0.85), aa(d)); }\n"
        + "  }\n"
        + "  if (ty == 11) { float a = atan(vB.x, vB.z - 0.02), w = sin(a * 9.0 + sin(vB.y * 46.0) * 0.55 + sin(vB.y * 17.0) * 0.5); c = mix(c, c * 0.30, smoothstep(0.05, 0.35, w)); rough = 0.35; }\n"
        + "  if (ns > 0.0) { vec3 a = abs(bn); vec2 uv = a.x > a.z && a.x > a.y ? vB.zy : (a.y > a.z ? vB.xz : vB.xy); float t = ty == 0 ? 2.2 : 3.2; vec4 N = texture(uTN, vec3(uv * t, float(layer))); vec4 A = texture(uTA, vec3(uv * t, float(layer))); if (ty != 7) c *= mix(1.0, A.g * A.g * 1.25, ty == 4 ? 0.5 : 0.8);\n"
        + "    n = normalize(n + (dFdx(vP) * 0.0) + ((N.r - 0.5) * vec3(n.y, n.z, n.x) + (N.g - 0.5) * vec3(n.z, n.x, n.y)) * 2.0 * ns); }\n"
        + "  if (ty == 0 && vB.y < 1.43) { alto = pliegues(); relieveK = 1.0; } else if (ty == 1) { c *= 0.93 + 0.14 * az(vB.xy * 45.0 + vB.z * 30.0); alto = az(vB.xy * 700.0 + vB.z * 500.0) * 0.00012; relieveK = 1.0; if (vM.z > 0.003) c = mix(c, c * vec3(1.0, 0.76, 0.70), 0.30); }\n"
        // caught it: green and blotchy, with dark rings round milky eyes, and clothes that have been through a lot
        + "  if (uZom > 0.01) { float m1 = az(vB.xy * 34.0 + vB.z * 27.0), m2 = az(vB.xy * 11.0 - vB.z * 9.0 + 3.0);\n"
        + "    if (piel) { vec3 g = mix(vec3(0.27, 0.40, 0.17), vec3(0.44, 0.50, 0.30), m2) * (0.30 + 1.1 * dot(c, vec3(0.3, 0.5, 0.2))); g = mix(g, g * vec3(0.62, 0.40, 0.55), smoothstep(0.60, 0.80, m1) * 0.8); if (ty != 1) g *= 1.0 - 0.70 * smoothstep(0.062, 0.030, length(vec2(abs(vB.x) - 0.050, (vB.y - 1.604) * 0.9))) * step(vB.z, -0.03); c = mix(c, g, uZom); rough = mix(rough, 0.42, uZom); }\n"
        + "    else if (ty == 3) { vec2 e = vec2(vB.x - sign(vB.x) * 0.050, vB.y - 1.612) - uFace2.zw; c = mix(c, mix(vec3(0.86, 0.82, 0.42), vec3(0.03), aa(length(e) - 0.0042)), uZom); em += uZom * 0.12; }\n"
        + "    else if (ty != 12) { c *= mix(1.0, 0.62 + 0.38 * m2, uZom); c = mix(c, vec3(0.085, 0.065, 0.040), uZom * smoothstep(0.58, 0.80, m1) * 0.8); } }\n"
        + "  if (relieveK > 0.0) n = relieve(n, alto);\n"
        + "  if (vD > 0.02) { vec3 q = vB * 26.0; float k = sin(q.x + sin(q.y * 1.7)) * sin(q.y * 1.3 + sin(q.z)) * sin(q.z * 1.1 + q.x * 0.6) * 0.5 + 0.5; float m = smoothstep(1.02 - vD, 1.25 - vD, k + 0.15); c = mix(c, uTint.rgb, m * uTint.a); rough = mix(rough, 0.9, m * uTint.a); }\n"
        // blood on skin and clothes, and the raw flesh where something is missing
        + "  if (vS > 0.02 && ty != 3) { float b1 = az(vB.xy * 15.0 + vB.z * 12.0 + 7.0), b2 = az(vB.xy * 52.0 - vB.z * 41.0), m = smoothstep(0.0, 0.10, b1 * 0.72 + b2 * 0.28 - 1.02 + vS * 0.19); c = mix(c, vec3(0.085, 0.0025, 0.002) * (0.6 + 0.8 * b2), m * 0.94); rough = mix(rough, 0.24, m); metal *= 1.0 - m; }\n"
        + "  if (vCo > 0.01) { float b2 = az(vB.xy * 70.0 + vB.z * 55.0), m = smoothstep(0.02, 0.22, vCo + (b2 - 0.5) * 0.16); c = mix(c, mix(vec3(0.060, 0.002, 0.002), vec3(0.19, 0.014, 0.010), b2), m); rough = mix(rough, 0.20, m); metal *= 1.0 - m; em *= 1.0 - m; }\n"
        + "  c = shade(vP, n, normalize(vN), c, rough, metal, ao, wrap) + em; vec3 v = normalize(uCam - vP); if (piel) { float nl = dot(n, uSun); c += uPal[pal].rgb * vec3(0.85, 0.20, 0.10) * uSunCol * gSol * 0.085 * smoothstep(-0.30, 0.10, nl) * (1.0 - smoothstep(0.10, 0.55, nl)) * ao; }\n"
        + "  if (dot(pelo, pelo) > 0.5) { vec3 H = normalize(v + uSun); float th = dot(pelo, H), a = sqrt(max(1.0 - th * th, 0.0)), nl = clamp(dot(n, uSun) * 1.5 + 0.35, 0.0, 1.0); th = dot(pelo, normalize(v + vec3(0.0, 1.0, 0.0))); float b = sqrt(max(1.0 - th * th, 0.0));\n"
        + "    c += (uSunCol * gSol * nl * (0.045 * pow(a, 120.0) + (uPal[pal].rgb * 0.9 + 0.02) * 0.16 * pow(a, 26.0)) + mix(uHor, uZen, 0.5) * (uPal[pal].rgb + 0.05) * 0.30 * pow(b, 22.0)) * ao; }\n"
        + "  if (ty <= 2 || ty == 7) { float rim = pow(max(1.0 - max(dot(n, v), 0.0), 0.0), 3.0); c += rim * (uZen * 0.35 + uSunCol * 0.05) * ao * (uPal[pal].rgb * 0.6 + 0.4); }\n"
        + "  o = vec4(fogged(c, vP), 1.0);\n"
        + "}\n";

    // ----------------------------------------------------------------------------------- the sky ----

    static final String FULL_VS = "out vec2 vUv; void main() { vec2 p = vec2(gl_VertexID == 1 ? 3.0 : -1.0, gl_VertexID == 2 ? 3.0 : -1.0); vUv = p * 0.5 + 0.5; gl_Position = vec4(p, 0.0, 1.0); }\n";
    static final String SKY_VS = "out vec3 vD; uniform mat4 uInv; void main() { vec2 p = vec2(gl_VertexID == 1 ? 3.0 : -1.0, gl_VertexID == 2 ? 3.0 : -1.0); vec4 a = uInv * vec4(p, 1.0, 1.0), b = uInv * vec4(p, -1.0, 1.0); vD = a.xyz / a.w - b.xyz / b.w; gl_Position = vec4(p, 1.0, 1.0); }\n";
    static final String SKY_FS =
        "in vec3 vD; out vec4 o; uniform vec4 uSkyP, uSkyC; uniform vec4 uPlanet;\n" + LIGHT
        + "float h2(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }\n"
        + "float ns(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(h2(i), h2(i + vec2(1.0, 0.0)), f.x), mix(h2(i + vec2(0.0, 1.0)), h2(i + vec2(1.0, 1.0)), f.x), f.y); }\n"
        + "float fb(vec2 p) { float a = 0.5, s = 0.0; for (int i = 0; i < 5; i++) { s += a * ns(p); p = p * 2.03 + vec2(17.1, 9.2); a *= 0.5; } return s; }\n"
        + "void main() {\n"
        + "  vec3 d = normalize(vD); float h = d.y; vec3 c = mix(uHor, uZen, pow(clamp(h, 0.0, 1.0), 0.55)); c = mix(c, uFog.rgb, smoothstep(0.06, -0.04, h));\n"
        + "  float sd = max(dot(d, uSun), 0.0); c += uSunCol * (pow(sd, 6.0) * 0.05 + pow(sd, 60.0) * 0.12) * uSkyP.w;\n"
        + "  if (uSkyP.y > 0.0) { vec3 q = d * 160.0; vec2 g = abs(d.y) > 0.6 ? q.xz / max(abs(d.y), 0.1) : (abs(d.x) > abs(d.z) ? q.yz / abs(d.x) : q.xy / abs(d.z)); vec2 i = floor(g); float s = h2(i); vec2 f = fract(g) - 0.5 - (vec2(h2(i + 3.0), h2(i + 7.0)) - 0.5) * 0.6; float st = step(0.965, s) * smoothstep(0.16, 0.0, length(f)) * (0.4 + 0.6 * sin(uTime * (1.0 + s * 3.0) + s * 90.0) * 0.5 + 0.5); c += st * uSkyP.y * vec3(1.0, 0.95, 0.85) * smoothstep(0.0, 0.2, h);\n"
        + "    float mw = fb(vec2(atan(d.z, d.x) * 2.0, h * 4.0 + d.x)); c += uSkyP.y * vec3(0.05, 0.06, 0.12) * smoothstep(0.45, 0.8, mw) * smoothstep(0.0, 0.3, h) * 1.5; }\n"
        + "  if (uPlanet.w > 0.0) { vec3 pc = normalize(uPlanet.xyz); float R = uPlanet.w, cd = dot(d, pc); if (cd > 0.0) { vec3 e = d / cd - pc; float r = length(e) / R; if (r < 1.0) { vec3 r1 = normalize(cross(vec3(0.0, 1.0, 0.0), pc)), r2 = cross(pc, r1); vec2 u = vec2(dot(e, r1), dot(e, r2)) / R; vec3 n = normalize(r1 * u.x + r2 * u.y - pc * sqrt(1.0 - r * r)); float l = clamp(dot(n, uSun) * 1.2 + 0.1, 0.0, 1.0); float la = fb(u * 3.0 + 4.0), cl = fb(u * vec2(4.0, 7.0) + 9.0); vec3 pcx = mix(uSkyC.rgb, uSkyC.rgb * vec3(1.6, 1.8, 0.5) + vec3(0.1, 0.08, 0.0), smoothstep(0.48, 0.56, la)); pcx = mix(pcx, vec3(0.9), smoothstep(0.5, 0.75, cl) * 0.8); c = pcx * l * 1.6 + vec3(0.2, 0.45, 0.9) * pow(r, 5.0) * l; } else c += vec3(0.15, 0.35, 0.8) * exp(-(r - 1.0) * 14.0) * 0.5; } }\n"
        + "  else { float s = smoothstep(0.99965, 0.99985, sd); c += uSunCol * s * uSkyP.z; }\n"
        + "  if (uSkyP.x > 0.0 && h > 0.01) { vec2 p = d.xz / (h + 0.12) * 1.1 + uTime * vec2(0.008, 0.003); float n = fb(p), n2 = fb(p + uSun.xz * 0.18); float k = smoothstep(1.0 - uSkyP.x, 1.25 - uSkyP.x, n + 0.22); float li = clamp(0.62 + (n - n2) * 2.6, 0.15, 1.3); vec3 cc = mix(uZen * 0.75 + uHor * 0.35, uSunCol * 0.34 + uHor * 0.55, li) * uSkyC.a; c = mix(c, cc, k * smoothstep(0.01, 0.16, h) * 0.92); }\n"
        + "  o = vec4(c, 1.0);\n"
        + "}\n";

    // --------------------------------------------------------------------------- marks, particles ----

    static final String MARK_VS =
        "layout(location=0) in vec4 iPos; layout(location=1) in vec4 iRot; layout(location=2) in vec4 iCol; layout(location=3) in vec4 iPar; uniform mat4 uVP; out vec2 vUv; out vec4 vC; out vec3 vP; flat out float vMul;\n"
        + "vec3 rot(vec4 q, vec3 v) { vec3 t = 2.0 * cross(q.xyz, v); return v + q.w * t + cross(q.xyz, t); }\n"
        + "void main() { vec2 c = vec2((gl_VertexID & 1) == 0 ? -1.0 : 1.0, gl_VertexID < 2 ? -1.0 : 1.0); vP = iPos.xyz + rot(iRot, vec3(c.x * iPos.w * iPar.y, c.y * iPos.w * iPar.z, 0.0)); float k = iPar.x; vUv = (vec2(mod(k, 4.0), floor(k / 4.0)) + c * vec2(0.49, -0.49) + 0.5) * 0.25; vC = iCol; vMul = iPar.w; gl_Position = uVP * vec4(vP, 1.0); }\n";
    static final String MARK_FS =
        "in vec2 vUv; in vec4 vC; in vec3 vP; flat in float vMul; out vec4 o; uniform sampler2D uTex;\n" + LIGHT
        + "void main() { vec4 t = texture(uTex, vUv); float a = t.a * vC.a; if (a < 0.004) discard; vec3 c = vC.rgb * (0.55 + 0.45 * t.r); vec3 l = vMul > 0.5 ? vec3(vMul) : (mix(uHor, uZen, 0.5) * 0.9 + uSunCol * max(uSun.y, 0.25) * shadow(vP, vec3(0.0, 1.0, 0.0))); o = vec4(fogged(c * l, vP) * a, a); }\n";

    /** Linear depth, and the picture and depth of what is solid (only with quality 1 or more: uQ.x). */
    private static final String FONDO = "uniform sampler2D uDep, uCol; uniform vec4 uPr, uQ;\nfloat lz(float d) { return uPr.x / (d * 2.0 - 1.0 + uPr.y); }\n";

    // iPar.x under 16: a cell of the old sheet. From 16 on: a frame of the baked films (smoke, fire, explosion, splash), which take the light from any side
    static final String PART_VS =
        "layout(location=0) in vec4 iPos; layout(location=1) in vec4 iVel; layout(location=2) in vec4 iCol; layout(location=3) in vec4 iPar; uniform mat4 uVP; uniform vec3 uR, uU; out vec2 vUv, vUw; out vec4 vC; flat out vec4 vK; out vec3 vP, vPt; out vec4 vS; flat out vec3 vA1, vA2; flat out vec2 vUp; out float vZ;\n" + LIGHT
        + "void main() { vec2 c = vec2((gl_VertexID & 1) == 0 ? -1.0 : 1.0, gl_VertexID < 2 ? -1.0 : 1.0); float s = iPos.w, k = iPar.x; vec3 p, O = iPos.xyz; float vl = length(iVel.xyz); vC = iCol; vK = vec4(iPar.zw, 0.0, 0.0); vS = vec4(0.0, 0.0, 0.0, 1.0); vPt = vec3(0.0); vA1 = vA2 = vec3(0.0); vUp = vec2(0.0); vUw = vec2(0.0);\n"
        + "  if (k > 15.5) { k -= 16.0; float n = floor(k), m = iVel.w < 0.0 ? -1.0 : 1.0, a = iPar.y, co = cos(a), si = sin(a); vec3 U = normalize(mix(uU, vec3(0.0, 1.0, 0.0), 0.65)), F = normalize(cross(uR, U)), r = uR * co + U * si, u = U * co - uR * si; p = O + (r * c.x + u * c.y) * s; vK.z = 1.0; vK.w = k - n;\n"
        + "    vec2 l = (vec2(c.x * m, -c.y) * 0.5 + 0.5); float w = floor(n / 64.0) * 64.0, n2 = w == 128.0 ? w + mod(n + 1.0 - w, 64.0) : n + 1.0; vUv = (vec2(mod(n, 16.0), floor(n / 16.0)) + l) / 16.0; vUw = (vec2(mod(n2, 16.0), floor(n2 / 16.0)) + l) / 16.0;\n"
        + "    vS = vec4(dot(uSun, r) * m, dot(uSun, u), dot(uSun, F), shadow(O + (p - O) * 0.55, vec3(0.0))); vUp = vec2(r.y * m, u.y); vec3 q; entorno(O, vec3(0.0, 1.0, 0.0), vec3(0.0), vec3(0.0, 1.0, 0.0), 1.0, vA1, q); entorno(O, vec3(0.0, -1.0, 0.0), vec3(0.0), vec3(0.0, -1.0, 0.0), 1.0, vA2, q);\n"
        + "    vec3 N = normalize((p - O) / s + F * 0.8); for (int i = 0; i < 8; i++) { if (i >= uLN) break; vec3 L = uLP[i].xyz - O; float d2 = dot(L, L), R = uLP[i].w; if (d2 > R * R) continue; float at = 1.0 - d2 / (R * R); at = at * at / (0.5 + s * s * 0.5 + d2); vPt += uLC[i].rgb * at * (0.4 + 0.6 * dot(N, L / sqrt(d2 + 0.01))); } vPt = max(vPt, vec3(0.0)) * 0.8; }\n"
        + "  else { if (iVel.w > 0.0 && vl > 0.01) { vec3 d = iVel.xyz / vl, e = normalize(O - uCam), r = normalize(cross(d, e) + vec3(1e-4)); p = O + r * c.x * s + d * c.y * (s + vl * iVel.w); }\n"
        + "    else { float a = iPar.y, co = cos(a), si = sin(a); vec2 q = vec2(c.x * co - c.y * si, c.x * si + c.y * co); p = O + (uR * q.x + uU * q.y) * s; }\n"
        + "    vUv = (vec2(mod(k, 4.0), floor(k / 4.0)) + c * vec2(0.49, -0.49) + 0.5) * 0.25; }\n"
        + "  vP = p; gl_Position = uVP * vec4(p, 1.0); vZ = gl_Position.w; vK.w += floor(clamp(s * 0.5, 0.02, 4.0) * 64.0);\n"
        + "  if (vK.y > 0.7 && vK.z < 0.5 || vK.y < 0.0) { vec3 e = uCam - p; float l = length(e); float tira = min(s * 0.9, l * 0.6); vec4 z = uVP * vec4(p + e / l * tira, 1.0); gl_Position.z = z.z / z.w * gl_Position.w; vK.w = fract(vK.w) + 1024.0 + floor(clamp(tira * 0.92, 0.02, 8.0) * 64.0); } }\n";       // glows and splashes are not cut by the ground they stand on
    static final String PART_FS =
        "in vec2 vUv, vUw; in vec4 vC; flat in vec4 vK; in vec3 vP, vPt; in vec4 vS; flat in vec3 vA1, vA2; flat in vec2 vUp; in float vZ; out vec4 o; uniform sampler2D uTex, uFl;\n" + LIGHT + FONDO
        + "void main() { float D = distance(vP, uCam), cerca = smoothstep(0.25, 1.1, D), so = floor(vK.w), t0 = step(1024.0, so); so = (so - t0 * 1024.0) / 64.0; if (uQ.x > 0.5) cerca *= smoothstep(0.0, 1.0, (lz(texture(uDep, gl_FragCoord.xy * uQ.zw).r) - vZ) / so + t0);\n"
        + "  if (vK.z > 0.5) { vec4 t = mix(texture(uFl, vUv), texture(uFl, vUw), fract(vK.w)); float a = t.a * vC.a * cerca * (vK.y < 0.0 ? 1.0 : smoothstep(0.0, max(0.5, so * 2.8), D)); if (a < 0.003 && t.b * cerca < 0.004) discard; vec2 q = t.rg * 2.0 - 1.0;\n"
        + "    float f = clamp(0.46 + 0.62 * dot(q, vS.xy) + 0.16 * vS.z, 0.02, 1.2) + max(-vS.z, 0.0) * (1.0 - t.a) * (1.0 - t.a) * 0.9; vec3 am = mix(vA2, vA1, clamp(0.5 + 0.5 * dot(q, vUp), 0.0, 1.0)), l = uSunCol * vS.w * f * 0.62 + am * (0.75 + 0.25 * dot(q, vUp)) + vPt; vec3 c = vC.rgb * l;\n"
        + "    if (vK.y < 0.0) { a *= smoothstep(0.885, 0.72, fract(vUv.y * 16.0)); c = vC.rgb * l * (0.55 + 0.65 * t.b); c += uSunCol * vS.w * pow(max(dot(q, normalize(vS.xy + 1e-3)), 0.0), 5.0) * 0.35; o = vec4(fogged(c, vP) * a, a); return; }\n"
        + "    float h = t.b * smoothstep(0.0, 0.35, vC.a + 0.02); vec3 e = vec3(pow(h, 1.25) * 6.5, pow(h, 2.3) * 3.3, pow(h, 4.2) * 1.5) * vK.y * cerca * exp(-max(0.0, D - uFog2.z) * uFog.w); o = vec4(fogged(c, vP) * a + e, a); return; }\n"
        + "  vec4 t = texture(uTex, vUv); float a = t.a * vC.a; if (a < 0.003) discard; vec3 l = mix(vec3(1.0), mix(uGnd, mix(uHor, uZen, 0.4), 0.7) + uSunCol * 0.42 * t.r, vK.x); vec3 c = vC.rgb * (vK.x > 0.0 ? 0.45 + 0.75 * t.r : t.r) * l; c = mix(c, fogged(c, vP), 1.0 - vK.y); a *= cerca; o = vec4(c * a, a * (1.0 - vK.y)); }\n";

    // uW: level, height of the waves, how cloudy it is. The mesh is rings around the camera; the waves are felt less and less with the distance
    private static final String OLAS = "uniform vec4 uW;\nvec3 olas(vec2 p, float D) { float k = uW.y * smoothstep(85.0, 12.0, D), t = uTime; vec3 r = vec3(0.0); vec4 W[4]; W[0] = vec4(0.80, 0.60, 0.62, 1.00); W[1] = vec4(-0.35, 0.94, 0.95, 0.62); W[2] = vec4(0.98, -0.17, 1.45, 0.38); W[3] = vec4(0.28, -0.96, 2.10, 0.24);\n"
        + "  for (int i = 0; i < 4; i++) { float x = dot(p, W[i].xy) * W[i].z + t * sqrt(9.8 * W[i].z) * 0.55 + float(i) * 1.7, s = sin(x), e = exp(s - 1.0); r.x += e * W[i].w; r.yz += W[i].xy * W[i].z * cos(x) * e * W[i].w; } return vec3(r.x - 0.95, r.yz) * k; }\n";
    static final String WATER_VS = "layout(location=0) in vec2 aP; uniform mat4 uVP; uniform vec3 uCam; uniform float uTime; out vec3 vP; out float vZ;\n" + OLAS + "void main() { vP = vec3(uCam.x + aP.x, uW.x, uCam.z + aP.y); vP.y += olas(vP.xz, length(aP)).x; gl_Position = uVP * vec4(vP, 1.0); vZ = gl_Position.w; }\n";
    static final String WATER_FS =
        "in vec3 vP; in float vZ; out vec4 o; uniform vec4 uWC; uniform mat4 uVP; uniform vec4 uRi[8]; uniform int uRn;\n" + LIGHT + FONDO + OLAS
        + "vec2 wv(vec2 p, float t) { vec2 g = vec2(0.0); float a = 0.062, f = 1.1; vec2 d = vec2(0.8, 0.6); for (int i = 0; i < 5; i++) { float x = dot(p, d) * f + t * (1.5 + float(i) * 0.45); g += d * cos(x) * a * f; d = vec2(d.x * 0.36 - d.y * 0.93, d.x * 0.93 + d.y * 0.36); f *= 1.75; a *= 0.55; } return g; }\n"
        + "float h2(vec2 p) { p = fract(p * vec2(0.1031, 0.1030)); p += dot(p, p.yx + 33.33); return fract((p.x + p.y) * p.x * 7.13 + p.y); }\n"
        + "vec3 rd(vec2 p) { vec2 i = floor(p), f = fract(p), u = f * f * (3.0 - 2.0 * f), du = 6.0 * f * (1.0 - f); float a = h2(i), b = h2(i + vec2(1.0, 0.0)), c = h2(i + vec2(0.0, 1.0)), d = h2(i + 1.0); return vec3(a + (b - a) * u.x + (c - a) * u.y + (a - b - c + d) * u.x * u.y, du * (vec2(b - a, c - a) + (a - b - c + d) * u.yx)); }\n"
        + "float red(vec2 p, float t) { p += vec2(rd(p * 0.7 + t * 0.21).x, rd(p.yx * 0.7 - t * 0.17).x) * 1.3; float a = abs(rd(p + t * 0.10).x + rd(p * 1.9 - t * 0.14).x * 0.5 - 0.75), b = abs(rd(p * 1.31 + vec2(7.0, 3.0) - t * 0.12).x + rd(p * 2.3 + t * 0.1).x * 0.5 - 0.75); return pow(clamp(1.0 - min(a, b) * 4.0, 0.0, 1.0), 3.0); }\n"
        + "void main() { vec3 V = normalize(uCam - vP); float D = distance(uCam, vP), ca = 0.35 + 0.65 * clamp(uW.y * 9.0, 0.0, 1.0), rf = 0.0; vec3 ol = olas(vP.xz, D); vec2 g = ol.yz + wv(vP.xz, uTime) / (1.0 + D * 0.03) * ca; g += (rd(vP.xz * 1.7 + uTime * 0.5).yz + rd(vP.zx * 3.3 - uTime * 0.7).zy * 0.6) * 0.085 * ca / (1.0 + D * 0.05);\n"
        + "  for (int i = 0; i < 8; i++) { if (i >= uRn) break; vec2 e = vP.xz - uRi[i].xy; float d = length(e) + 0.01, t = uRi[i].z, x = d - 0.3 - t * 1.7, w = exp(-x * x * 2.2) * exp(-t * 1.1) * uRi[i].w * smoothstep(0.0, 0.1, t); g += e / d * cos(x * 8.0) * w * 0.55; rf += w * smoothstep(0.2, 0.9, sin(x * 8.0)) * exp(-t * 1.2) + smoothstep(0.9 + t * 0.7, 0.2, d) * exp(-t * 1.6) * uRi[i].w * 0.9; }\n"
        + "  vec3 n = normalize(vec3(-g.x, 1.0, -g.y)); float nv = max(dot(n, V), 0.0), f = 0.02 + 0.98 * pow(1.0 - nv, 5.0); f *= 1.0 / (1.0 + D * 0.004); vec3 r = reflect(-V, n); r.y = abs(r.y) + 0.01; float sh = shadow(vP, vec3(0.0, 1.0, 0.0)); vec3 amb, ref; entorno(vP + vec3(0.0, 0.4, 0.0), vec3(0.0, 1.0, 0.0), vec3(0.0, 1.0, 0.0), r, 0.08, amb, ref); vec3 luz = uSunCol * 0.18 * (0.35 + 0.65 * sh) + amb * 0.55, c; float al = 1.0, es;\n"
        + "  float cr = smoothstep(uW.y * 0.75, uW.y * 1.5, ol.x) * smoothstep(0.02, 0.10, uW.y), ns = clamp(rd(vP.xz * 2.1 + uTime * 0.12).x * 0.50 + rd(vP.xz * 5.7 - uTime * 0.17).x * 0.32 + rd(vP.xz * 14.0).x * 0.24, 0.0, 1.0);\n"
        + "  if (uQ.x > 0.5) { vec2 px = uQ.zw, uv = gl_FragCoord.xy * px; float zs = lz(texture(uDep, uv).r), gr = max(zs - vZ, 0.0) * D / vZ; vec2 u2 = clamp(uv + vec2(dot(g, vec2(V.z, -V.x)), dot(g, V.xz)) * min(gr, 2.0) * 0.10 / (0.6 + vZ * 0.25), px, 1.0 - px); float z2 = lz(texture(uDep, u2).r); if (z2 < vZ) { u2 = uv; z2 = zs; }\n"
        + "    vec3 P = uCam + (vP - uCam) * (z2 / vZ), P0 = uCam + (vP - uCam) * (zs / vZ); float gl = distance(P, vP), h = max(vP.y - P.y, 0.0), h0 = max(vP.y - P0.y, 0.0); vec3 m = uWC.rgb / max(uWC.r, max(uWC.g, uWC.b)), sg = uW.z * (vec3(1.38) - m), T = exp(-sg * (gl + h * 0.6)); vec3 b = texture(uCol, u2).rgb; float cau = red(P.xz * 1.1, uTime * 2.2) * smoothstep(0.05, 0.5, h) * exp(-h * 0.35) / (1.0 + D * 0.04) * (ca * 1.3 - 0.3); b *= 0.92 + cau * 1.1 * sh;\n"
        + "    c = b * T + uWC.rgb * luz * (vec3(1.0) - T) * 1.05; al = smoothstep(0.0, 0.05, gr); float lin = 0.5 + 0.5 * sin(h0 * 16.0 - uTime * 1.6 + ns * 4.0); es = smoothstep(0.55, 0.04, h0) * (0.35 + 0.65 * lin) * ca + smoothstep(0.35, 0.0, gr) * 0.55 * ca;\n"
        + "    if (uQ.x > 1.5) { vec3 s = vP; float st = 0.35 + D * 0.02; for (int i = 0; i < 16; i++) { s += r * st; st *= 1.27; vec4 w = uVP * vec4(s, 1.0); if (w.w < 0.1) break; vec2 u = w.xy / w.w * 0.5 + 0.5; if (u.x < 0.0 || u.x > 1.0 || u.y < 0.0 || u.y > 1.0) break; float d = texture(uDep, u).r, z = lz(d); if (d < 0.99999 && z < w.w && w.w - z < st * 1.6 + 0.4) { vec2 e = smoothstep(vec2(0.0), vec2(0.09), min(u, 1.0 - u)); ref = mix(ref, min(texture(uCol, u).rgb, vec3(8.0)), e.x * e.y); break; } } } }\n"
        + "  else { c = uWC.rgb * luz * 1.35; al = clamp(uWC.a + f * 0.2, 0.0, 1.0); es = 0.0; }\n"
        + "  c = mix(c, ref, f); c += uSunCol * pow(max(dot(r, uSun), 0.0), 420.0) * 12.0 * sh; es = clamp(es + cr * 0.6 + rf, 0.0, 1.0); es *= smoothstep(1.02 - es * 0.85, 1.30 - es * 0.75, ns + 0.10 * es + red(vP.xz * 1.6, uTime * 0.8) * 0.45); c = mix(c, (uSunCol * 0.22 * (0.3 + 0.7 * sh) + amb * 0.6) * (0.75 + 0.35 * ns), es * 0.85); o = vec4(fogged(c, vP) * al, al); }\n";

    // --------------------------------------------------------------------------- post-processing ----

    static final String AO_FS =
        "in vec2 vUv; out vec4 o; uniform sampler2D uDep; uniform vec4 uPr; uniform vec2 uPx;\n"
        + "float lz(float d) { return uPr.x / (d * 2.0 - 1.0 + uPr.y); }\n"
        + "vec3 pos(vec2 u) { float z = lz(texture(uDep, u).r); return vec3((u * 2.0 - 1.0) * uPr.zw * z, -z); }\n"
        + "void main() { vec3 p = pos(vUv); float z = -p.z; if (z > 90.0) { o = vec4(1.0, 0.0, 0.0, 1.0); return; } vec3 r = pos(vUv + vec2(uPx.x, 0.0)) - p, l = p - pos(vUv - vec2(uPx.x, 0.0)), u = pos(vUv + vec2(0.0, uPx.y)) - p, d = p - pos(vUv - vec2(0.0, uPx.y));\n"
        + "  vec3 n = normalize(cross(abs(r.z) < abs(l.z) ? r : l, abs(u.z) < abs(d.z) ? u : d)); float R = 0.55, sc = min(R / (z * uPr.w * 2.0), 0.16), a = fract(52.9829 * fract(dot(gl_FragCoord.xy, vec2(0.06711, 0.00584)))) * 6.2832, s = 0.0;\n"
        + "  for (int i = 0; i < 10; i++) { float t = (float(i) + 0.5) / 10.0, q = a + float(i) * 2.4; vec2 k = vec2(cos(q) * uPr.w / uPr.z, sin(q)) * sc * t; vec3 v = pos(vUv + k) - p; float vv = dot(v, v), vn = dot(v, n) - 0.012 * z * 0.12 - 0.01; s += max(0.0, vn / sqrt(vv + 0.002)) * max(0.0, 1.0 - vv / (R * R)); }\n"
        + "  o = vec4(clamp(1.0 - s * 0.24, 0.0, 1.0), z / 100.0, 0.0, 1.0); }\n";
    static final String AOBLUR_FS =
        "in vec2 vUv; out vec4 o; uniform sampler2D uTex; uniform vec2 uPx; void main() { vec2 c = texture(uTex, vUv).rg; float s = c.r * 2.0, w = 2.0; for (int i = -2; i <= 2; i++) { if (i == 0) continue; vec2 q = texture(uTex, vUv + uPx * float(i) * 1.5).rg; float k = max(0.0, 1.0 - abs(q.g - c.g) * 260.0 / (1.0 + c.g * 20.0)); s += q.r * k; w += k; } o = vec4(s / w, c.g, 0.0, 1.0); }\n";
    static final String DOWN_FS =
        "in vec2 vUv; out vec4 o; uniform sampler2D uTex; uniform vec2 uPx; uniform float uTh;\n"
        + "vec3 t(vec2 k) { return min(texture(uTex, vUv + k * uPx).rgb, vec3(40.0)); }\n"
        + "void main() { vec3 c = t(vec2(0.0)) * 0.25 + (t(vec2(-1.0, -1.0)) + t(vec2(1.0, -1.0)) + t(vec2(-1.0, 1.0)) + t(vec2(1.0, 1.0))) * 0.125 + (t(vec2(-2.0, 0.0)) + t(vec2(2.0, 0.0)) + t(vec2(0.0, -2.0)) + t(vec2(0.0, 2.0))) * 0.0625;\n"
        + "  if (uTh > 0.0) { float b = max(c.r, max(c.g, c.b)); c *= smoothstep(uTh * 0.7, uTh * 1.6, b) / (1.0 + b * 0.05); } o = vec4(c, 1.0); }\n";
    static final String UP_FS =
        "in vec2 vUv; out vec4 o; uniform sampler2D uTex; uniform vec2 uPx; uniform float uK;\n"
        + "void main() { vec3 c = texture(uTex, vUv).rgb * 4.0; c += (texture(uTex, vUv + uPx * vec2(-1.0, 0.0)).rgb + texture(uTex, vUv + uPx * vec2(1.0, 0.0)).rgb + texture(uTex, vUv + uPx * vec2(0.0, -1.0)).rgb + texture(uTex, vUv + uPx * vec2(0.0, 1.0)).rgb) * 2.0; c += texture(uTex, vUv + uPx * vec2(-1.0, -1.0)).rgb + texture(uTex, vUv + uPx * vec2(1.0, -1.0)).rgb + texture(uTex, vUv + uPx * vec2(-1.0, 1.0)).rgb + texture(uTex, vUv + uPx).rgb; o = vec4(c / 16.0 * uK, 1.0); }\n";
    static final String RAYS_FS =
        "in vec2 vUv; out vec4 o; uniform sampler2D uDep, uTex; uniform vec3 uSp;\n"
        + "void main() { vec2 d = (uSp.xy - vUv) / 20.0; vec2 u = vUv + d * fract(52.98 * fract(dot(gl_FragCoord.xy, vec2(0.0671, 0.00584)))); float s = 0.0, w = 1.0; for (int i = 0; i < 20; i++) { if (u.x > 0.0 && u.x < 1.0 && u.y > 0.0 && u.y < 1.0) s += step(0.99999, texture(uDep, u).r) * w; w *= 0.95; u += d; } float r = 1.0 - smoothstep(0.0, 0.9, distance(vUv, uSp.xy)); o = vec4(vec3(s / 13.0 * r * uSp.z), 1.0); }\n";

    static final String FINAL_FS =
        "in vec2 vUv; out vec4 o; uniform sampler2D uTex, uBl, uAo, uRy, uDep; uniform vec4 uP, uG, uD, uGr; uniform vec3 uLift, uGain, uRc; uniform vec4 uPr; uniform vec2 uPx; uniform vec4 uCi;\n"
        + "float lz(float d) { return uPr.x / (d * 2.0 - 1.0 + uPr.y); }\n"
        + "vec3 aces(vec3 x) { x *= 0.62; return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0); }\n"
        + "void main() {\n"
        + "  vec2 uv = vUv; if (uCi.y > 0.0) { float b = fract(uv.y * 0.9 + uCi.z * 0.13), n = fract(sin(floor(uv.y * 240.0) * 91.7 + floor(uCi.z * 24.0) * 7.3) * 4375.5); uv.x += uCi.y * (0.0009 * sin(uv.y * 190.0 + uCi.z * 11.0) + 0.0016 * sin(uv.y * 7.0 + uCi.z * 2.3) + step(0.965, b) * (n - 0.5) * 0.030 + step(uv.y, 0.030) * (n - 0.3) * 0.06); }\n"
        + "  vec2 q = vUv - 0.5; float r2 = dot(q, q); vec3 c; vec2 ca = q * uP.z * (0.004 + r2 * 0.02) + vec2(0.0032 * uCi.y, 0.0);\n"
        + "  if (uP.z + uCi.y > 0.01) c = vec3(texture(uTex, uv + ca).r, texture(uTex, uv).g, texture(uTex, uv - ca).b); else c = texture(uTex, uv).rgb;\n"
        + "  float dep = texture(uDep, uv).r;\n"
        + "  if (uD.z > 0.0) { float z = lz(dep), co = clamp(abs(z - uD.x) / (uD.x * 0.35 + uD.y) - 0.25, 0.0, 1.0) * uD.z; if (co > 0.02) { vec3 s = c; float w = 1.0; for (int i = 0; i < 18; i++) { float t = sqrt((float(i) + 0.5) / 18.0), a = float(i) * 2.4; vec2 k = vec2(cos(a), sin(a)) * t * co * uPx * 9.0 * uD.w; vec2 u = uv + k; float z2 = lz(texture(uDep, u).r); float c2 = clamp(abs(z2 - uD.x) / (uD.x * 0.35 + uD.y) - 0.25, 0.0, 1.0); float m = z2 > z - 0.4 ? 1.0 : c2; s += min(texture(uTex, u).rgb, vec3(2.5)) * m; w += m; } c = s / w; } }\n"
        + "  c *= mix(1.0, texture(uAo, uv).r, uG.w); c += texture(uBl, uv).rgb * uP.y; c += uRc * texture(uRy, uv).r;\n"
        + "  c *= uP.x; c = mix(vec3(dot(c, vec3(0.2126, 0.7152, 0.0722))), c, uG.x); c = aces(c * uGain + uLift * 0.02); c = pow(c, vec3(1.0 / 2.2));\n"
        + "  float l = dot(c, vec3(0.3, 0.59, 0.11)); c = mix(vec3(0.5), c, uG.y); c += uLift * (1.0 - l) * (1.0 - l); c = max(c, 0.0);\n"
        + "  c = mix(c, uGr.rgb, uGr.a); c *= 1.0 - uP.w * smoothstep(0.12, 0.62, r2); float g = fract(sin(dot(gl_FragCoord.xy + uG.z * 61.7, vec2(12.9898, 78.233))) * 43758.5453); c += (g - 0.5) * uCi.x; if (uCi.y > 0.0) { c *= 1.0 - uCi.y * 0.10 * (0.5 + 0.5 * sin(gl_FragCoord.y * 6.2832 / max(3.0, 0.0042 / uPx.y))); c += uCi.y * step(0.965, fract(uv.y * 0.9 + uCi.z * 0.13)) * g * 0.16; } o = vec4(c, dot(c, vec3(0.299, 0.587, 0.114)));\n"
        + "}\n";
    static final String FXAA_FS =
        "in vec2 vUv; out vec4 o; uniform sampler2D uTex; uniform vec2 uPx;\n"
        + "void main() { vec4 m = texture(uTex, vUv); float a = texture(uTex, vUv + vec2(-0.5, -0.5) * uPx).a, b = texture(uTex, vUv + vec2(0.5, -0.5) * uPx).a, c = texture(uTex, vUv + vec2(-0.5, 0.5) * uPx).a, d = texture(uTex, vUv + vec2(0.5, 0.5) * uPx).a; float mn = min(m.a, min(min(a, b), min(c, d))), mx = max(m.a, max(max(a, b), max(c, d)));\n"
        + "  if (mx - mn < max(0.035, mx * 0.10)) { vec3 e = m.rgb * 5.0 - texture(uTex, vUv + vec2(uPx.x, 0.0)).rgb - texture(uTex, vUv - vec2(uPx.x, 0.0)).rgb - texture(uTex, vUv + vec2(0.0, uPx.y)).rgb - texture(uTex, vUv - vec2(0.0, uPx.y)).rgb; o = vec4(mix(m.rgb, e, 0.16), 1.0); return; }\n"
        + "  vec2 g = vec2(-((a + b) - (c + d)), (a + c) - (b + d)); float r = max((a + b + c + d) * 0.03125, 0.0078), i = 1.0 / (min(abs(g.x), abs(g.y)) + r); g = clamp(g * i, -8.0, 8.0) * uPx; vec3 A = 0.5 * (texture(uTex, vUv + g * (1.0 / 3.0 - 0.5)).rgb + texture(uTex, vUv + g * (2.0 / 3.0 - 0.5)).rgb); vec3 B = A * 0.5 + 0.25 * (texture(uTex, vUv - g * 0.5).rgb + texture(uTex, vUv + g * 0.5).rgb); float lb = dot(B, vec3(0.299, 0.587, 0.114)); o = vec4(lb < mn || lb > mx ? A : B, 1.0); }\n";

    // -------------------------------------------------------------------------------- interface ----

    static final String UI_VS = "layout(location=0) in vec4 aPos; layout(location=1) in vec4 aCol; layout(location=2) in vec4 aCol2; layout(location=3) in vec4 aPar; uniform vec2 uScr; out vec2 vUv; out vec4 vC, vC2; flat out vec4 vP;\n"
        + "void main() { vUv = aPos.zw; vC = aCol; vC2 = aCol2; vP = aPar; gl_Position = vec4(aPos.x / uScr.x * 2.0 - 1.0, 1.0 - aPos.y / uScr.y * 2.0, 0.0, 1.0); }\n";
    /** aPar.x: 0 rounded box (yz half size, w radius), 1 glyph (y softness, z outline), 2 picture, 3 ring segment. */
    static final String UI_FS =
        "in vec2 vUv; in vec4 vC, vC2; flat in vec4 vP; out vec4 o; uniform sampler2D uTex, uPic;\n"
        + "void main() { vec4 c;\n"
        + "  if (vP.x < 0.5) { vec2 q = abs(vUv) - vP.yz + vP.w; float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - vP.w; float w = max(fwidth(d), 0.01) , a = clamp(0.5 - d / w, 0.0, 1.0); c = vC; c.a *= a; if (vC2.a > 0.0) { float b = clamp(0.5 - (-d - vC2.a * 40.0) / w, 0.0, 1.0); c.rgb = mix(c.rgb, vC2.rgb, b); c.a = max(c.a, b * a); } }\n"
        + "  else if (vP.x < 1.5) { float d = texture(uTex, vUv).r, w = max(fwidth(d) * 0.75, 0.004), e = 0.5 - vP.z; float a = smoothstep(0.5 - w, 0.5 + w, d), b = smoothstep(e - w - vP.y, e + w, d); c = vP.z > 0.0 || vP.y > 0.0 ? vec4(mix(vC2.rgb, vC.rgb, a), max(a * vC.a, b * vC2.a)) : vec4(vC.rgb, vC.a * a); }\n"
        + "  else if (vP.x < 2.5) { c = texture(uPic, vUv) * vC; }\n"
        + "  else if (vP.x > 3.5) { vec2 q = abs(vUv) - vP.yz + vP.w; float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - vP.w; c = vC; c.a *= smoothstep(vC2.r, -vC2.r, d); }\n"
        + "  else { float r = length(vUv), w = max(fwidth(r), 0.01), a = clamp(0.5 - (abs(r - vP.y) - vP.z) / w, 0.0, 1.0); float t = atan(vUv.x, -vUv.y) / 6.2832; t = t < 0.0 ? t + 1.0 : t; c = mix(vC2, vC, step(t, vP.w)); c.a *= a; }\n"
        + "  o = vec4(c.rgb * c.a, c.a); }\n";
}
