import java.io.*;
import java.lang.reflect.*;
import java.nio.*;
import java.util.*;
import wallop.audio.*;

/** The music of the trailer, played with the instruments of the game, and its sound effects as files: Banda folder -> musica.pcm (stereo) and onda_name.pcm (mono), 44100 Hz s16 */
public class Banda {
    static Musica m; static final int PUA = 0, TWANG = 1, SILBO = 2, BAJO = 3, METAL = 4, COLCHON = 5, ACORDEON = 6, FLAUTA = 7, SINTE = 8, THEREMIN = 9, CAMPANA = 10, ORGANO = 11, LAUD = 12, ARPEGIO = 13, COROS = 14;
    static Object di(String n, Object... a) throws Exception { for (Method q : Musica.class.getDeclaredMethods()) if (q.getName().equals(n) && q.getParameterTypes().length == a.length) { q.setAccessible(true); return q.invoke(m, a); } throw new NoSuchMethodException(n); }
    /** Notes from a bar (2 seconds, 16 steps) on. */
    static void t(int bar, int inst, float v, float pan, String s) throws Exception { di("toca", s, bar * 16, inst, v, pan, false); }
    static String sube(String s, int k) { String[] N = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"}; StringBuilder o = new StringBuilder(); for (String x : s.trim().split("\\s+")) { int c = x.indexOf(':'); String[] q = x.substring(0, c).split("\\+"); for (int i = 0; i < q.length; i++) { if (i > 0) o.append('+'); if (q[i].equals("-")) { o.append('-'); continue; } String n = q[i].substring(0, q[i].length() - 1); int oc = q[i].charAt(q[i].length() - 1) - '0', b = Arrays.asList(N).indexOf(n.equals("Bb") ? "A#" : n); if (b < 0) throw new IllegalArgumentException(x); b += k + oc * 12; o.append(N[b % 12]).append(b / 12); } o.append(x.substring(c)).append(' '); } return o.toString(); }
    /** A drum line over some bars. */
    static void d(int de, int a, String p, char c, float[] s, float v, float pan) throws Exception { StringBuilder o = new StringBuilder(); for (int i = 0; i < BARRAS; i++) for (int k = 0; k < 16; k++) o.append(i >= de && i < a ? p.charAt(((i - de) * 16 + k) % p.length()) : '.'); di("ritmo", o.toString(), c, s, v, pan); }
    static final int BARRAS = 30;
    static float[] f(Object o) { return (float[]) o; }

    public static void main(String[] a) throws Exception {
        Constructor<Musica> c = Musica.class.getDeclaredConstructor(); c.setAccessible(true); m = c.newInstance(); di("compas", 120f, 4, BARRAS * 16);
        float[] bo = f(di("bombo", 54f, .15f)), hondo = f(di("bombo", 34f, .55f)), ca = f(di("caja", .11f, .45f)), chas = f(di("plato", .6f)), hi = f(di("plato", .02f)), ab = f(di("plato", .09f)), pa = f(di("palma")), tom = f(di("bombo", 92f, .12f)), tomb = f(di("bombo", 66f, .16f)), re = f(di("caja", .03f, .15f));
        // 0-6 s: the serious film that this is not
        t(0, COROS, .34f, 0, "A2+E3+A3:16 A2+E3+C4:12 F2+C3+A3:16 E2+B2+G#3:4"); t(0, COLCHON, .30f, .1f, "A1+E2:28 F1+C2:16 E1+B1:4"); d(0, 3, "k..k............", 'k', hondo, .50f, 0); t(0, CAMPANA, .12f, .3f, "-:4 A4:12 E5:12 C5:8 F5:8 E5:4"); t(0, TWANG, .20f, -.2f, "-:6 E4:2 A4:8 C5:2 B4:2 A4:8 F4:2 G4:2 A4:8 C5:4 B4:4");
        // 6-8 s: one breath before the jump
        t(3, COROS, .30f, 0, "E3+G#3+B3+D4:16"); d(3, 4, "............tttt", 't', tom, .34f, -.2f); d(3, 4, "........r.r.rrrr", 'r', re, .22f, .1f);
        // 8-24 s: go
        String bE = "E1:2 E2:1 E1:1 E1:2 B1:2 E1:2 E2:1 E1:1 G1:2 B1:2", bG = "G1:2 G2:1 G1:1 G1:2 D2:2 G1:2 G2:1 G1:1 B1:2 D2:2", bA = "A1:2 A2:1 A1:1 A1:2 E2:2 A1:2 A2:1 A1:1 G1:2 F#1:2", bC = "C2:2 C3:1 C2:1 C2:2 G1:2 C2:2 C3:1 C2:1 D2:2 C2:2", bB = "B1:2 B2:1 B1:1 B1:2 F#1:2 B1:2 B2:1 B1:1 A1:2 F#1:2";
        String mE = "E4:1 E4:1 G4:1 E4:1 A4:1 E4:1 Bb4:1 A4:1 G4:2 E4:2 D4:2 E4:2", mE2 = "E4:1 E4:1 G4:1 E4:1 A4:1 E4:1 B4:1 D5:1 E5:4 D5:2 B4:2", mG = "G4:1 G4:1 B4:1 G4:1 D5:1 B4:1 G4:1 B4:1 D5:2 B4:2 G4:2 B4:2", mA = "A4:1 A4:1 C#5:1 A4:1 E5:1 C#5:1 A4:1 C#5:1 E5:4 G5:2 E5:2", mE3 = "E5:1 E5:1 E5:1 E5:1 D5:1 D5:1 B4:1 B4:1 G4:2 A4:2 B4:4", mC = "C5:1 C5:1 E5:1 C5:1 G5:1 E5:1 C5:1 E5:1 G5:2 E5:2 C5:2 D5:2", mB = "B4:1 B4:1 D#5:1 B4:1 F#5:1 D#5:1 B4:1 D#5:1 A5:2 F#5:2 D#5:2 B4:2", fin = "B4:2 C5:2 C#5:2 D5:2 D#5:4 -:4";
        String sE = "E4+G4+B4:2 -:4 E4+G4+B4:2 -:3 E4+G4+B4:1 -:4", sG = "D4+G4+B4:2 -:4 D4+G4+B4:2 -:3 D4+G4+B4:1 -:4", sA = "E4+A4+C#5:2 -:4 E4+A4+C#5:2 -:3 E4+A4+C#5:1 -:4", sC = "E4+G4+C5:2 -:4 E4+G4+C5:2 -:3 E4+G4+C5:1 -:4", sB = "D#4+F#4+B4:2 -:4 D#4+F#4+B4:2 -:3 D#4+F#4+A4:1 -:4";
        String sp = " "; t(4, BAJO, .62f, 0, bE + sp + bE + sp + bG + sp + bA + sp + bE + sp + bC + sp + bB + sp + "B1:2 C2:2 C#2:2 D2:2 D#2:4 -:4"); t(4, TWANG, .46f, -.18f, mE + sp + mE2 + sp + mG + sp + mA + sp + mE3 + sp + mC + sp + mB + sp + fin); t(4, METAL, .30f, .25f, sE + sp + sE + sp + sG + sp + sA + sp + sE + sp + sC + sp + sB + sp + "B3+B4:2 C4+C5:2 C#4+C#5:2 D4+D5:2 D#4+D#5:4 -:4");
        t(8, ORGANO, .13f, .35f, "-:2 E4+G4:2 -:2 E4+G4:2 -:2 E4+G4:2 -:2 E4+G4:2 -:2 E4+G4:2 -:2 E4+G4:2 -:2 E4+G4:2 -:2 E4+G4:2 -:2 D#4+A4:2 -:2 D#4+A4:2 -:2 D#4+A4:2 -:2 D#4+A4:2");
        d(4, 11, "K..k..k.k..k..k.", 'k', bo, .56f, 0); d(4, 11, "....S..s.s..S...", 's', ca, .30f, .05f); d(4, 11, "h.hhh.hhh.hhh.hh", 'h', hi, .16f, -.3f); d(4, 11, "..o...o...o...o.", 'o', ab, .13f, .3f); d(11, 12, "k.k.k.k.k.......", 'k', bo, .60f, 0); d(11, 12, "s.s.s.s.S.......", 's', ca, .34f, 0); for (int b : new int[]{4, 8}) d(b, b + 1, "c...............", 'c', chas, .34f, -.25f);
        // 24-30 s: nobody laughs, somebody whistles
        t(12, SILBO, .20f, .1f, "-:4 E5:2 G5:2 A5:6 G5:2 E5:4 D5:2 E5:8 -:4 E5:2 G5:2 Bb5:6 A5:2"); t(12, PUA, .22f, -.2f, "-:2 E3:2 -:2 B2:2 -:2 E3:2 -:2 B2:2 -:2 E3:2 -:2 B2:2 -:2 E3:2 -:2 B2:2"); d(14, 15, "........t.t.tttt", 't', tomb, .40f, .2f); d(14, 15, "............ssss", 's', ca, .26f, 0);
        // 30-40 s: again, higher and with everybody
        String b2 = bE + sp + bG + sp + bA + sp + bC + sp + bB, m2 = mE2 + sp + mG + sp + mA + sp + mC + sp + mB, s2 = sE + sp + sG + sp + sA + sp + sC + sp + sB; t(15, BAJO, .64f, 0, sube(b2, 2)); t(15, TWANG, .46f, -.25f, sube(m2, 2)); t(15, SINTE, .13f, .25f, sube(m2, 2)); t(15, METAL, .36f, .2f, sube(s2, 2)); t(15, METAL, .17f, -.35f, sube(s2, -10));
        d(15, 20, "K..k..k.k..k..k.", 'k', bo, .60f, 0); d(15, 20, "....S..s.s..S..s", 's', ca, .32f, .05f); d(15, 20, "....p.......p...", 'p', pa, .40f, -.1f); d(15, 20, "h.hhh.hhh.hhh.hh", 'h', hi, .18f, -.3f); d(15, 20, "..o...o...o...o.", 'o', ab, .17f, .3f); d(15, 16, "c...............", 'c', chas, .40f, .25f); d(18, 19, "c...............", 'c', chas, .30f, -.25f);
        // 40-44 s: the walk
        t(20, COROS, .46f, 0, "F#2+C#3+F#3+A3:16 D3+F#3+A3+D4:8 E3+G#3+B3+E4:8"); t(20, BAJO, .60f, 0, "F#1:4 F#1:4 F#1:4 F#1:4 D1:4 D1:4 E1:4 E1:4"); t(20, METAL, .30f, .15f, "F#4:6 A4:2 C#5:8 D5:6 C#5:2 B4:4 G#4:4"); t(20, METAL, .22f, -.2f, "A3:6 C#4:2 F#4:8 F#4:8 E4:8"); t(20, ARPEGIO, .13f, .3f, "F#4:1 A4:1 C#5:1 A4:1 F#5:1 C#5:1 A4:1 C#5:1 F#4:1 A4:1 C#5:1 A4:1 F#5:1 C#5:1 A4:1 C#5:1 D4:1 F#4:1 A4:1 F#4:1 D5:1 A4:1 F#4:1 A4:1 E4:1 G#4:1 B4:1 G#4:1 E5:1 B4:1 G#4:1 B4:1"); d(20, 22, "k...k...k...k...", 'k', hondo, .46f, 0); d(20, 22, "................r.r.r.r.rrrrrrrr", 'r', re, .26f, 0); d(20, 21, "c...............", 'c', chas, .30f, 0); d(21, 22, "............tttt", 't', tomb, .40f, .15f);
        // 44-48 s: the name. 48 s: out now
        t(22, COROS, .40f, 0, "D3+F#3+A3+D4:16 E3+G#3+B3+E4:16"); t(22, METAL, .36f, .15f, "D5:3 D5:1 D5:2 E5:2 F#5:8 E5:3 E5:1 E5:2 F#5:2 G#5:8"); t(22, METAL, .26f, -.2f, "A4:3 A4:1 A4:2 A4:2 D5:8 B4:3 B4:1 B4:2 B4:2 E5:8"); t(22, BAJO, .60f, 0, "D1:8 D2:8 E1:8 E2:8"); d(22, 24, "K.........k.k...", 'k', hondo, .42f, 0); d(22, 23, "c...............", 'c', chas, .40f, 0); d(23, 24, "........r.r.rrrr", 'r', re, .30f, 0); d(23, 24, "............tttt", 't', tom, .40f, -.1f);
        t(24, BAJO, .64f, 0, "A1:2 A2:1 A1:1 A1:2 E2:2 A1:2 A2:1 A1:1 C#2:2 E2:2 D2:2 D3:1 D2:1 D2:4 E2:2 E3:1 E2:1 E2:4 A1:8"); t(24, METAL, .38f, .2f, "A4+C#5+E5:4 -:2 A4+C#5+E5:2 -:3 A4+C#5+E5:1 -:4 A4+D5+F#5:4 -:4 G#4+B4+E5:2 G#4+B4+E5:2 G#4+B4+E5:2 -:2 A4+C#5+E5+A5:6"); t(24, TWANG, .44f, -.2f, "A4:1 A4:1 C#5:1 A4:1 E5:1 C#5:1 A5:1 E5:1 C#5:2 E5:2 A5:4 F#5:1 F#5:1 D5:1 F#5:1 A5:2 F#5:2 E5:1 E5:1 G#5:1 E5:1 B5:4 A4+E5+A5:12"); t(24, COROS, .26f, 0, "A2+E3+C#4:16 D3+F#3+A3:8 E3+G#3+B3:8 A2+E3+A3+C#4:10");
        d(24, 26, "K..k..k.k..k..k.", 'k', bo, .60f, 0); d(24, 26, "....S..s.s..S..s", 's', ca, .32f, .05f); d(24, 26, "....p.......p...", 'p', pa, .40f, -.1f); d(24, 26, "h.hhh.hhh.hhh.hh", 'h', hi, .18f, -.3f); d(24, 25, "c...............", 'c', chas, .46f, .2f); d(26, 27, "K...............", 'k', hondo, .50f, 0); d(26, 27, "S...............", 's', ca, .40f, 0); d(26, 27, "c...............", 'c', chas, .46f, 0);
        guarda(a[0] + "/musica.pcm", (short[]) di("mezcla", .16f, 3)); Ondas o = new Ondas(); o.hace(); for (Map.Entry<String, float[]> e : o.s.entrySet()) { float[] x = e.getValue(); short[] s = new short[x.length]; for (int i = 0; i < s.length; i++) s[i] = (short) (Math.max(-1, Math.min(1, x[i])) * 32000); guarda(a[0] + "/onda_" + e.getKey() + ".pcm", s); }
        System.out.println(new TreeSet<String>(o.s.keySet()));
    }
    static void guarda(String n, short[] s) throws IOException { ByteBuffer b = ByteBuffer.allocate(s.length * 2).order(ByteOrder.LITTLE_ENDIAN); b.asShortBuffer().put(s); FileOutputStream f = new FileOutputStream(n); f.write(b.array()); f.close(); }
}
