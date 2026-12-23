package wallop.audio;

import java.util.Random;

/** The soundtrack: a small sequencer with synthesised instruments. Each film has its own theme; a theme is rendered once as a loop. */
public final class Musica {
    private static final int HZ = Mezcla.HZ;
    private final Random r = new Random(9); private float[] L, R; private int paso, total; private float bpm;

    /** The theme of a style, stereo, ready to loop. */
    public static short[] tema(String e) { return new Musica().haz(e); }

    private void compas(float bpm, int pasosPorNegra, int pasos) { this.bpm = bpm; paso = (int) (HZ * 60 / bpm / pasosPorNegra); total = pasos * paso; L = new float[total]; R = new float[total]; }
    private void mete(float[] d, int en, float v, float pan) { float a = v * (float) Math.sqrt(.5f - pan * .5f), b = v * (float) Math.sqrt(.5f + pan * .5f); int p = en % total; for (float x : d) { L[p] += x * a; R[p] += x * b; if (++p == total) p = 0; } }
    private static float hz(int m) { return 440f * (float) Math.pow(2, (m - 69) / 12.0); }
    /** "E4" to a MIDI number. */
    private static int nota(String s) { int b = "C D EF G A B".indexOf(s.charAt(0)), i = 1; if (s.length() > 1 && s.charAt(1) == '#') { b++; i++; } else if (s.length() > 1 && s.charAt(1) == 'b') { b--; i++; } return b + 12 * (s.charAt(i) - '0' + 1); }
    /** Plays "E4:2 -:1 G4+B4:3" (note, or several with +, and steps; - is a rest), repeating until the loop ends if rep. */
    private void toca(String m, int desde, int inst, float vol, float pan, boolean rep) { String[] q = m.trim().split("\\s+"); int t = desde; do { for (String x : q) { int c = x.indexOf(':'), n = Integer.parseInt(x.substring(c + 1)); String s = x.substring(0, c); if (!s.equals("-")) for (String o : s.split("\\+")) mete(instr(inst, hz(nota(o)), n * paso), t * paso, vol, pan); t += n; if (t * paso >= total) return; } } while (rep); }
    /** Drum line: one character per step. */
    private void ritmo(String p, char c, float[] d, float vol, float pan) { int n = total / paso; for (int i = 0; i < n; i++) { char k = p.charAt(i % p.length()); if (k == c) mete(d, i * paso, vol, pan); else if (k == Character.toUpperCase(c) && k != c) mete(d, i * paso, vol * 1.4f, pan); } }

    private static final int PUA = 0, TWANG = 1, SILBO = 2, BAJO = 3, METAL = 4, COLCHON = 5, ACORDEON = 6, FLAUTA = 7, SINTE = 8, THEREMIN = 9, CAMPANA = 10, ORGANO = 11, LAUD = 12, ARPEGIO = 13, COROS = 14;
    private float[] instr(int k, float f, int n) {
        float[] o;
        switch (k) {
            case PUA: case TWANG: case LAUD: {      // plucked string
                int len = Math.max(n, HZ / 2) + (k == TWANG ? HZ / 2 : 0), p = Math.max(2, (int) (HZ / f)); o = new float[len]; float[] d = new float[p]; float lp = 0; for (int i = 0; i < p; i++) { lp += ((r.nextFloat() * 2 - 1) - lp) * (k == LAUD ? .55f : .8f); d[i] = lp; } float dec = k == TWANG ? .9975f : (k == LAUD ? .993f : .995f); int q = 0; for (int i = 0; i < len; i++) { int j = q + 1 == p ? 0 : q + 1; float v = (d[q] * .5f + d[j] * .5f) * dec; o[i] = d[q]; d[q] = v; q = j; }
                if (k == TWANG) for (int i = 0; i < len; i++) { o[i] = (float) Math.tanh(o[i] * 1.8f) * (1 + .22f * (float) Math.sin(i * 2 * Math.PI * 5.2 / HZ)); } return caida(o, HZ / 20); }
            case SILBO: case FLAUTA: case THEREMIN: { o = new float[n]; double p = 0; float br = 0; for (int i = 0; i < n; i++) { float t = i / (float) HZ, vib = Math.min(1, t * 3) * (k == THEREMIN ? .018f : .008f) * (float) Math.sin(t * 2 * Math.PI * (k == THEREMIN ? 6.2 : 5.3)); p += f * (1 + vib - (k == FLAUTA ? 0 : .03f * Math.exp(-t * 18))) / HZ; br += ((r.nextFloat() * 2 - 1) - br) * .3f; float e = Math.min(1, t * (k == THEREMIN ? 9 : 22)) * Math.min(1, (n - i) / (HZ * .05f)); o[i] = e * (float) (Math.sin(p * 6.2832) + (k == FLAUTA ? .3 * Math.sin(p * 12.566) + .12 * Math.sin(p * 18.85) : .06 * Math.sin(p * 12.566)) + br * (k == FLAUTA ? .10 : .05)); } return o; }
            case BAJO: { o = new float[n]; double p = 0; float lp = 0; for (int i = 0; i < n; i++) { float t = i / (float) HZ; p += f / HZ; double s = p - Math.floor(p); float v = (float) (s * 2 - 1) * .5f + (float) Math.sin(p * 6.2832) * .8f; float c = .03f + .16f * (float) Math.exp(-t * 14); lp += (v - lp) * c; o[i] = lp * 1.5f * Math.min(1, t * 300) * (float) Math.exp(-t * 1.6) * Math.min(1, (n - i) / (HZ * .015f)); } return o; }
            case METAL: case SINTE: case COLCHON: case ACORDEON: case ARPEGIO: case COROS: {
                int len = n + (k == COLCHON || k == COROS ? HZ / 3 : HZ / 25); o = new float[len]; double[] p = {0, .33, .71}; float[] det = k == ACORDEON ? new float[]{.996f, 1f, 1.004f} : new float[]{.993f, 1f, 1.007f}; float l1 = 0, l2 = 0; for (int i = 0; i < len; i++) { float t = i / (float) HZ, v = 0; for (int j = 0; j < 3; j++) { p[j] += f * det[j] / HZ; double s = p[j] - Math.floor(p[j]); v += k == ACORDEON ? (s < .3 ? 1 : -.43f) : (float) (s * 2 - 1); }
                    float c = k == METAL ? .06f + .30f * Math.min(1, t * 18) * (float) Math.exp(-t * 3) : (k == COLCHON ? .05f : (k == COROS ? .035f : (k == ARPEGIO ? .05f + .35f * (float) Math.exp(-t * 16) : (k == SINTE ? .10f + .25f * (float) Math.exp(-t * 5) : .22f)))); l1 += (v / 3 - l1) * c; l2 += (l1 - l2) * Math.min(1, c * 1.6f); float at = k == COLCHON || k == COROS ? Math.min(1, t * 2.2f) : Math.min(1, t * (k == METAL ? 45 : 120)); o[i] = l2 * at * Math.min(1, (len - i) / (float) (len - n)) * (k == ARPEGIO ? (float) Math.exp(-t * 5) : 1f); } return o; }
            case CAMPANA: { o = new float[Math.max(n, HZ)]; for (int i = 0; i < o.length; i++) { float t = i / (float) HZ; o[i] = (float) ((Math.sin(t * f * 6.2832) * Math.exp(-t * 4) + .5 * Math.sin(t * f * 6.2832 * 2.76) * Math.exp(-t * 7) + .25 * Math.sin(t * f * 6.2832 * 5.4) * Math.exp(-t * 13)) * .7); } return caida(o, HZ / 30); }
            default: { o = new float[n + 400]; for (int i = 0; i < o.length; i++) { float t = i / (float) HZ; o[i] = (float) (Math.sin(t * f * 6.2832) + .6 * Math.sin(t * f * 12.566) + .4 * Math.sin(t * f * 18.85) + .3 * Math.sin(t * f * 25.1)) * .4f * Math.min(1, t * 150) * Math.min(1, (o.length - i) / 400f); } return o; }
        }
    }
    private static float[] caida(float[] o, int f) { for (int i = 0; i < f; i++) o[o.length - 1 - i] *= i / (float) f; return o; }
    private float[] bombo(float f, float d) { float[] o = new float[(int) (HZ * d * 2.4f)]; double p = 0; for (int i = 0; i < o.length; i++) { float t = i / (float) HZ; p += (f + f * 3.2 * Math.exp(-t * 38)) / HZ; o[i] = (float) (Math.sin(p * 6.2832) * Math.exp(-t / d * 1.6)) + (i < 90 ? (r.nextFloat() - .5f) * .7f : 0); } return caida(o, 300); }
    private float[] caja(float d, float tono) { float[] o = new float[(int) (HZ * d * 2.5f)]; float b = 0; for (int i = 0; i < o.length; i++) { float t = i / (float) HZ, n = r.nextFloat() * 2 - 1; b += (n - b) * .7f; o[i] = (float) ((n - b * .4f) * Math.exp(-t / d) * .8 + tono * Math.sin(t * 6.2832 * 190) * Math.exp(-t * 26)); } return caida(o, 300); }
    private float[] plato(float d) { float[] o = new float[(int) (HZ * d * 3)]; float b = 0, c = 0; for (int i = 0; i < o.length; i++) { float n = r.nextFloat() * 2 - 1; b += (n - b) * .55f; c += (n - b - c) * .7f; o[i] = (n - b) * (float) Math.exp(-i / (HZ * d)); } return caida(o, 200); }
    private float[] palma() { float[] o = new float[HZ / 5]; for (int k = 0; k < 4; k++) for (int i = 0; i < HZ / 7; i++) { int q = i + k * HZ / 95; if (q < o.length) o[q] += (r.nextFloat() * 2 - 1) * (float) Math.exp(-i / (HZ * (k == 3 ? .035 : .005))) * .6f; } float l = 0, h = 0; for (int i = 0; i < o.length; i++) { l += (o[i] - l) * .28f; h += (l - h) * .06f; o[i] = (l - h) * 1.6f; } return o; }

    private short[] haz(String e) {
        float eco = .22f; int ecoT = 3;
        switch (e) {
            case "oeste": {          // gallop, twang and a lonely whistle
                compas(104, 4, 256); float[] tr = bombo(70, .10f), sn = caja(.05f, .2f), sh = plato(.02f); ritmo("k..kk.kkk..kk.kk", 'k', tr, .55f, 0); ritmo("....s.......s..s", 's', sn, .28f, .1f); ritmo("h.hhh.hhh.hhh.hh", 'h', sh, .10f, -.3f);
                String b = "A1:3 A1:1 A1:4 E2:3 A1:1 A1:4 A1:3 A1:1 A1:4 E2:4 G2:4 F1:3 F1:1 F1:4 C2:3 F1:1 F1:4 G1:3 G1:1 G1:4 G1:4 B1:4 A1:3 A1:1 A1:4 E2:3 A1:1 A1:4 D2:3 D2:1 D2:4 A1:4 D2:4 E2:3 E2:1 E2:4 B1:3 E2:1 E2:4 E2:3 E2:1 E2:4 G#2:4 B1:4"; toca(b, 0, BAJO, .60f, 0, true);
                toca("A3+C4+E4:16 -:16 F3+A3+C4:16 G3+B3+D4:16 A3+C4+E4:16 D3+F3+A3:16 E3+G#3+B3:16 -:16", 0, PUA, .20f, .35f, true);
                toca("-:4 A4:2 E5:6 D5:2 C5:2 D5:4 E5:12 -:4 C5:4 A4:2 F4:6 A4:4 B4:2 G4:6 B4:4 -:4 A4:2 E5:6 G5:2 E5:2 D5:4 F5:8 E5:4 D5:4 E5:20 -:8", 0, TWANG, .42f, -.2f, false);
                toca("-:4 E5:4 A5:12 G5:2 E5:2 G5:8 -:4 F5:4 C6:10 B5:2 G5:4 D5:8 -:4 E5:4 A5:12 B5:2 C6:2 D6:8 A5:8 B5:24 -:8", 128, SILBO, .20f, .15f, false); toca("A2+E3:32 F2+C3:16 G2+D3:16 A2+E3:16 D3+A3:16 E3+B3:32", 128, COROS, .28f, 0, false); eco = .30f; break; }
            case "neon": {           // night drive
                compas(112, 4, 256); ritmo("K...k...K...k...", 'k', bombo(52, .16f), .62f, 0); ritmo("....s.......s...", 's', caja(.12f, .4f), .40f, 0); ritmo("..h...h...h...hh", 'h', plato(.035f), .15f, .25f); ritmo("h.h.h.h.h.h.h.h.", 'h', plato(.012f), .07f, -.3f);
                String[] ac = {"F#1", "D1", "A1", "E1"}; StringBuilder b = new StringBuilder(); for (String x : ac) for (int i = 0; i < 16; i++) b.append(x.replace("1", i % 4 == 3 ? "2" : "1")).append(":1 "); toca(b.toString(), 0, BAJO, .55f, 0, true);
                toca("F#3+A3+C#4:16 D3+F#3+A3:16 E3+A3+C#4:16 E3+G#3+B3:16", 0, COLCHON, .40f, -.1f, true); toca("F#4:1 A4:1 C#5:1 A4:1 F#5:1 C#5:1 A4:1 C#5:1 D4:1 F#4:1 A4:1 F#4:1 D5:1 A4:1 F#4:1 A4:1 A4:1 C#5:1 E5:1 C#5:1 A5:1 E5:1 C#5:1 E5:1 E4:1 G#4:1 B4:1 G#4:1 E5:1 B4:1 G#4:1 B4:1", 0, ARPEGIO, .20f, .3f, true);
                toca("C#5:6 A4:2 F#4:4 A4:4 D5:6 C#5:2 A4:8 E5:6 C#5:2 A4:4 C#5:4 B4:6 G#4:2 B4:8 C#5:6 E5:2 F#5:4 E5:4 D5:6 C#5:2 A4:8 A5:4 G#5:4 E5:4 C#5:4 B4:12 -:4", 128, SINTE, .24f, 0, false); eco = .28f; break; }
            case "castillo": {       // market day, in three
                compas(132, 2, 192); ritmo("K..k..", 'k', bombo(78, .14f), .50f, 0); ritmo("..t.tt", 't', bombo(150, .06f), .22f, .3f); ritmo("h.hh.h", 'h', plato(.03f), .10f, -.3f); String b = "D2:3 A2:3 D2:3 A2:3 C2:3 G2:3 C2:3 G2:3 D2:3 A2:3 F2:3 C3:3 G2:3 D3:3 A2:3 E3:3"; toca(b, 0, LAUD, .50f, -.25f, true); toca("D3+A3:6 D3+F3:6 C3+G3:6 C3+E3:6 D3+A3:6 F3+A3:6 G3+Bb3:6 A3+C#4:6", 0, LAUD, .26f, .3f, true);
                String m = "D5:2 E5:1 F5:2 E5:1 D5:2 A4:1 A4:3 C5:2 D5:1 E5:2 C5:1 G4:3 G4:3 D5:2 E5:1 F5:2 G5:1 A5:2 F5:1 F5:3 G5:2 F5:1 E5:2 D5:1 C#5:3 A4:3"; toca(m, 0, FLAUTA, .24f, .1f, false); toca(m, 48, FLAUTA, .24f, .1f, false); String n = "A5:3 A5:2 G5:1 F5:3 D5:3 G5:3 G5:2 F5:1 E5:3 C5:3 F5:2 G5:1 A5:2 G5:1 F5:2 E5:1 D5:3 Bb4:2 C5:1 D5:2 Bb4:1 A4:3 C#5:3"; toca(n, 96, FLAUTA, .24f, .1f, false); toca(m, 144, FLAUTA, .24f, .1f, false); toca(n, 96, CAMPANA, .07f, -.4f, false); break; }
            case "luna": {           // lounge on the Moon
                compas(100, 4, 256); ritmo("k..k..k...k.k...", 'k', bombo(58, .12f), .42f, 0); ritmo("...s..s....s..s.", 's', caja(.025f, .1f), .20f, .25f); ritmo("h.hhh.hhh.hhh.hh", 'h', plato(.018f), .09f, -.25f); toca("C2:6 G2:2 G1:6 G2:2 A1:6 E2:2 E1:6 E2:2 D2:6 A2:2 A1:6 C2:2 G1:6 D2:2 D1:4 G1:4", 0, BAJO, .50f, 0, true);
                toca("-:2 E4+G4+B4:3 -:3 E4+G4+B4:2 -:6 -:2 C4+E4+G4:3 -:3 C4+E4+G4:2 -:6 -:2 F4+A4+C5:3 -:3 F4+A4+C5:2 -:6 -:2 F4+A4+B4:3 -:3 F4+B4+D5:2 -:6", 0, ORGANO, .13f, .3f, true); toca("G5:6 E5:2 B4:8 C5:4 E5:4 G5:8 A5:6 G5:2 F5:8 D5:6 F5:2 B4:8 G5:6 B5:2 C6:8 B5:4 G5:4 E5:8 A5:6 C6:2 D6:8 B5:8 G5:8", 64, THEREMIN, .17f, -.1f, true); toca("E3+G3+B3:16 C3+E3+G3:16 F3+A3+C4:16 G3+B3+D4:16", 0, COROS, .26f, 0, true); toca("-:12 B5:1 G5:1 E5:1 B4:1 -:44 -:1", 0, CAMPANA, .12f, .5f, true); eco = .34f; break; }
            case "pirata": {         // shanty
                compas(120, 3, 192); ritmo("K..k..", 'k', bombo(66, .14f), .55f, 0); ritmo("...s..", 's', palma(), .45f, .1f); ritmo("h.hh.h", 'h', plato(.025f), .08f, -.3f); toca("D2:3 A2:3 D2:3 A2:3 G2:3 D3:3 A2:3 E3:3 D2:3 A2:3 Bb2:3 F2:3 C2:3 G2:3 D2:3 A1:3", 0, BAJO, .52f, 0, true); toca("-:1 D4+F4+A4:1 D4+F4+A4:1 -:1 D4+F4+A4:1 D4+F4+A4:1 -:1 G3+Bb3+D4:1 G3+Bb3+D4:1 -:1 A3+C#4+E4:1 A3+C#4+E4:1 -:1 D4+F4+A4:1 D4+F4+A4:1 -:1 Bb3+D4+F4:1 Bb3+D4+F4:1 -:1 C4+E4+G4:1 C4+E4+G4:1 -:1 D4+F4+A4:1 D4+F4+A4:1", 0, ACORDEON, .10f, .3f, true);
                String m = "A4:2 A4:1 A4:2 F4:1 A4:2 D5:1 D5:3 Bb4:2 Bb4:1 G4:3 A4:6 F5:2 E5:1 D5:2 A4:1 Bb4:2 A4:1 F4:3 G4:2 E4:1 C#4:2 E4:1 D4:6", q = "D5:3 F5:3 E5:2 D5:1 A4:3 Bb4:2 C5:1 D5:3 C#5:6 D5:2 E5:1 F5:3 D5:2 Bb4:1 F5:3 E5:2 C5:1 G4:3 D5:6"; toca(m, 0, ACORDEON, .20f, -.15f, false); toca(m, 48, ACORDEON, .20f, -.15f, false); toca(q, 96, ACORDEON, .20f, -.15f, false); toca(m, 144, ACORDEON, .20f, -.15f, false); toca(q, 96, SILBO, .12f, .3f, false); break; }
            default: {               // the studio: show tune with brass
                compas(118, 4, 256); ritmo("K..k..k.K..k..k.", 'k', bombo(56, .13f), .55f, 0); ritmo("....s..s....s...", 's', caja(.09f, .4f), .38f, 0); ritmo("h.hhh.hhh.hhh.hH", 'h', plato(.022f), .12f, .25f); toca("C2:3 C2:3 G1:2 Bb1:2 C2:2 E2:2 G2:2 F2:3 F2:3 C2:2 A1:2 F1:2 G1:2 A1:2 C2:3 C2:3 G1:2 Bb1:2 C2:2 E2:2 G2:2 G1:3 G1:3 D2:2 F2:2 G2:2 F2:2 D2:2", 0, BAJO, .58f, 0, true);
                toca("-:4 C4+E4+G4:2 -:6 C4+E4+Bb4:2 -:2 -:4 F4+A4+C5:2 -:6 F4+A4+Eb5:2 -:2 -:4 C4+E4+G4:2 -:6 C4+E4+Bb4:2 -:2 -:4 F4+G4+B4:2 -:6 F4+G4+D5:4", 0, ORGANO, .14f, -.3f, true); toca("G4+C5:2 -:1 G4+C5:1 A4+C5:2 G4+C5:2 -:2 E4+G4:4 -:2 A4+C5:2 -:1 A4+C5:1 C5+F5:2 A4+C5:2 -:8 G4+C5:2 -:1 G4+C5:1 Bb4+E5:2 C5+E5:2 -:2 G4+C5:4 -:2 B4+F5:2 A4+D5:2 G4+B4:4 -:8", 0, METAL, .34f, .2f, true); toca("C5:2 D5:2 E5:4 G5:6 E5:2 F5:4 D5:4 A4:8 C5:2 D5:2 E5:4 Bb5:6 G5:2 F5:4 D5:4 B4:8", 128, METAL, .26f, -.2f, true); eco = .14f; }
        }
        return mezcla(eco, ecoT);
    }
    /** Echo and a short room, then levels. */
    /** Less bass and more brilliance, so that it can be heard on the loudspeaker of a phone. The filters go round the loop twice so that it joins up. */
    private void tono(float[] x) { float a = 1 - (float) Math.exp(-6.2832 * 190 / HZ), b = 1 - (float) Math.exp(-6.2832 * 2200 / HZ), lo = 0, md = 0; for (int k = 0; k < 2; k++) for (int i = 0; i < total; i++) { lo += (x[i] - lo) * a; md += (x[i] - md) * b; if (k == 1) x[i] = x[i] - lo * .62f + (x[i] - md) * .9f; else if (i < total - 4000) i = Math.max(i, total - 4000); } }
    private short[] mezcla(float eco, int ecoT) {
        int d = paso * ecoT; float[] a = L.clone(), b = R.clone(); for (int k = 0; k < 3; k++) { float g = (float) Math.pow(eco, k + 1); int o = d * (k + 1); for (int i = 0; i < total; i++) { int j = i + o; while (j >= total) j -= total; L[j] += (k % 2 == 0 ? b[i] : a[i]) * g; R[j] += (k % 2 == 0 ? a[i] : b[i]) * g; } }
        int[] t = {1557, 1617, 1491, 1422, 1277}; float[][] q = new float[t.length][]; float[] lp = new float[t.length]; int[] p = new int[t.length]; for (int i = 0; i < t.length; i++) q[i] = new float[t[i]]; float[] w = new float[total]; for (int pass = 0; pass < 2; pass++) for (int i = 0; i < total; i++) { float in = (a[i] + b[i]) * .5f, s = 0; for (int k = 0; k < t.length; k++) { float y = q[k][p[k]]; lp[k] += (y - lp[k]) * .6f; q[k][p[k]] = in * .2f + lp[k] * .80f; if (++p[k] == t[k]) p[k] = 0; s += y; } if (pass == 1) w[i] = s; }
        float m = 0; for (int i = 0; i < total; i++) { L[i] += w[i] * .32f; R[i] += w[(i + 311) % total] * .32f; } tono(L); tono(R); for (int i = 0; i < total; i++) m = Math.max(m, Math.max(Math.abs(L[i]), Math.abs(R[i]))); float g = 1.25f / m; short[] o = new short[total * 2]; for (int i = 0; i < total; i++) { o[i * 2] = (short) (Math.tanh(L[i] * g) * 27000); o[i * 2 + 1] = (short) (Math.tanh(R[i] * g) * 27000); } return o;
    }
}
