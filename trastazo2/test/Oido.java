import java.io.*;
import java.util.*;
import wallop.audio.*;

/** Listens to every effect and every tune: level, clipping, silence and length; writes them as WAV when a folder is given. */
public class Oido {
    static int mal;
    public static void main(String[] a) throws Exception {
        long t0 = System.nanoTime(); Ondas on = new Ondas(); on.hace(); System.out.printf("efectos: %d en %.1f s%n", on.s.size(), (System.nanoTime() - t0) / 1e9); File d = a.length > 0 ? new File(a[0]) : null; if (d != null) d.mkdirs(); StringBuilder s = new StringBuilder();
        for (String k : new TreeSet<String>(on.s.keySet())) { short[] w = corto(on.s.get(k)); s.append(mide(k, w, 1)); if (d != null) wav(new File(d, k + ".wav"), w, 1); } System.out.println(s);
        for (String e : new String[]{"estudio", "oeste", "neon", "castillo", "luna", "pirata", "valle", "tiesos", "nieve"}) { t0 = System.nanoTime(); short[] w = Musica.tema(e); System.out.print("musica " + mide(e, w, 2)); System.out.printf(" hecha en %.1f s, bucle de %.1f s%n", (System.nanoTime() - t0) / 1e9, w.length / 2 / 44100f); if (d != null) wav(new File(d, "musica_" + e + ".wav"), w, 2); }
        // a loud moment: everything at once through the mixer
        Mezcla m = new Mezcla(); m.volumen = .9f; m.volMusica = .5f; m.musica(Musica.tema("oeste")); short[] o = new short[2 * 512], all = new short[2 * 44100 * 6]; Random r = new Random(1); List<String> n = new ArrayList<String>(on.s.keySet()); int p = 0, tope = 0;
        while (p + o.length <= all.length) { if (r.nextInt(3) == 0) m.toca(on.s.get(n.get(r.nextInt(n.size()))), .9f, r.nextFloat() * 2 - 1, .8f + r.nextFloat() * .5f); m.bloque(o, 512); System.arraycopy(o, 0, all, p, o.length); p += o.length; } for (short v : all) if (Math.abs((int) v) >= 32767) tope++; System.out.println("mezcla " + mide("todo", all, 2) + " muestras al tope " + tope); if (tope > all.length / 1000) mal++; if (d != null) wav(new File(d, "_mezcla.wav"), all, 2);
        System.out.println(mal == 0 ? "SONIDO BIEN" : "SONIDO: " + mal + " PROBLEMAS");
    }
    static short[] corto(float[] f) { short[] w = new short[f.length]; for (int i = 0; i < f.length; i++) { if (f[i] != f[i]) { System.out.println("NaN"); mal++; break; } w[i] = (short) Math.max(-32768, Math.min(32767, f[i] * 32767)); } return w; }
    static String mide(String k, short[] w, int c) { double e = 0, dc = 0; int p = 0, clip = 0; for (short v : w) { e += v * (double) v; dc += v; p = Math.max(p, Math.abs((int) v)); if (Math.abs((int) v) >= 32767) clip++; } double rms = Math.sqrt(e / w.length) / 32768; int fin = 0; for (int i = Math.max(0, w.length - 40); i < w.length; i++) fin = Math.max(fin, Math.abs((int) w[i])); boolean mala = p < 1500 || rms < .004 || clip > w.length / 500 || Math.abs(dc / w.length) > 700; if (mala) mal++; return String.format("%s%s %.2fs pico %.2f rms %.3f%s; ", mala ? "!!" : "", k, w.length / c / 44100f, p / 32768f, rms, clip > 0 ? " tope " + clip : ""); }
    static void wav(File f, short[] w, int c) throws IOException { DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(f))); int n = w.length * 2; o.writeBytes("RIFF"); le(o, 36 + n, 4); o.writeBytes("WAVEfmt "); le(o, 16, 4); le(o, 1, 2); le(o, c, 2); le(o, 44100, 4); le(o, 44100 * c * 2, 4); le(o, c * 2, 2); le(o, 16, 2); o.writeBytes("data"); le(o, n, 4); for (short v : w) le(o, v, 2); o.close(); }
    static void le(DataOutputStream o, int v, int n) throws IOException { for (int i = 0; i < n; i++) o.write(v >> (8 * i)); }
}
