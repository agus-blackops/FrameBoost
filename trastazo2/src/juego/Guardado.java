package juego;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;
import wallop.Plataforma;

/** Progress and settings, in one small file. */
public final class Guardado {
    private final Properties p = new Properties(); private final File f = new File(Plataforma.p.home(), "partida.txt");
    public int calidad = 1; public float sonido = 1f, musica = .6f, sensible = 1f; public boolean sangre = true, auto = true, vibra = true, invierte = false, ayuda = true, fps = false;
    /** Limbs that come off in the plague of the valley, and whether to warn about it every time. */
    public boolean gore = true, avisa = true;

    public Guardado() {
        if (f.isFile()) try (FileInputStream in = new FileInputStream(f)) { p.load(in); } catch (IOException | IllegalArgumentException e) { p.clear(); }
        calidad = (int) num("calidad", Plataforma.p.touch() ? 1 : 2, 0, 2); sonido = num("sonido", 1, 0, 1); musica = num("musica", .6f, 0, 1); sensible = num("sensible", 1, .3f, 2.5f); sangre = num("sangre", 1, 0, 1) > .5f; auto = num("auto", 1, 0, 1) > .5f; vibra = num("vibra", 1, 0, 1) > .5f; invierte = num("invierte", 0, 0, 1) > .5f; ayuda = num("ayuda", 1, 0, 1) > .5f; fps = num("fps", 0, 0, 1) > .5f; gore = num("gore", 1, 0, 1) > .5f; avisa = num("avisa", 1, 0, 1) > .5f; look.lee(p.getProperty("look")); String n = p.getProperty("nombre", "").trim(); if (!n.isEmpty()) look.nombre = n.substring(0, Math.min(12, n.length()));
    }
    private float num(String k, float d, float a, float b) { try { String s = p.getProperty(k); if (s == null) return d; float v = Float.parseFloat(s); return v != v ? d : Math.max(a, Math.min(b, v)); } catch (NumberFormatException e) { return d; } }
    private void pon(String k, float v) { p.setProperty(k, String.valueOf(v)); }
    public synchronized void guarda() {
        pon("calidad", calidad); pon("sonido", sonido); pon("musica", musica); pon("sensible", sensible); pon("sangre", sangre ? 1 : 0); pon("auto", auto ? 1 : 0); pon("vibra", vibra ? 1 : 0); pon("invierte", invierte ? 1 : 0); pon("ayuda", ayuda ? 1 : 0); pon("fps", fps ? 1 : 0); pon("gore", gore ? 1 : 0); pon("avisa", avisa ? 1 : 0); p.setProperty("look", look.guarda()); p.setProperty("nombre", look.nombre);
        File t = new File(f.getPath() + ".tmp"); try (FileOutputStream o = new FileOutputStream(t)) { p.store(o, "Trastazo 2"); } catch (IOException e) { return; }
        if (!t.renameTo(f)) { f.delete(); t.renameTo(f); }
    }
    public boolean meta(String esc, int i) { return num("m." + esc + "." + i, 0, 0, 1) > .5f; }
    public void metaHecha(String esc, int i) { pon("m." + esc + "." + i, 1); }
    public int claquetas(String esc) { int n = 0; for (int i = 0; i < 3; i++) if (meta(esc, i)) n++; return n; }
    public int claquetas(Peliculas.Pelicula q) { int n = 0; for (Peliculas.Escena e : q.escenas) n += claquetas(e.id); return n; }
    public boolean estrenada(String peli) { return p.getProperty("e." + peli) != null; }
    public int estrenos() { int n = 0; for (Peliculas.Pelicula q : Peliculas.TODAS) if (estrenada(q.id)) n++; return n; }
    /** Films with a fresh tomato (60% or more). */
    public int frescas() { int n = 0; for (Peliculas.Pelicula q : Peliculas.TODAS) if (num("e." + q.id, 0, 0, 100) >= 60) n++; return n; }
    public int nota(String peli) { return (int) num("e." + peli, 0, 0, 100); }
    /** Best tomato score of a film that has been released. */
    public void estrena(String peli, int tomate) { if (!estrenada(peli) || tomate > nota(peli)) pon("e." + peli, tomate); }
    public final Vestuario.Look look = new Vestuario.Look();
    public String director(String peli) { return p.getProperty("d." + peli, "pilar"); }
    public void director(String peli, String d) { p.setProperty("d." + peli, d); }
    /** How good the take in the can of a scene is; 0 when there is none. */
    public int lata(String esc) { return (int) num("v." + esc, 0, 0, 1e9f); }
    public void lata(String esc, int v) { pon("v." + esc, v); }
    public void sinLata(String esc) { p.remove("v." + esc); }
    public int todas() { int n = 0; for (Peliculas.Pelicula q : Peliculas.TODAS) n += claquetas(q); return n; }
    public int record(String esc) { return (int) num("r." + esc, 0, 0, 1e9f); }
    public boolean record(String esc, int v) { if (v <= record(esc)) return false; pon("r." + esc, v); return true; }
    public int toma(String esc) { int n = (int) num("t." + esc, 0, 0, 9999) + 1; pon("t." + esc, n); return n; }
    public boolean abierta(int peli) { return todas() >= Peliculas.ABRE[peli]; }
    public boolean abierta(Peliculas.Escena e) { return e.num == 1 || claquetas(e.peli.escenas[e.num - 2].id) > 0; }
    /** The furthest wave of the plague. */
    public int oleada() { try { return Math.max(0, Integer.parseInt(p.getProperty("oleada", "0"))); } catch (NumberFormatException e) { return 0; } }
    public void oleada(int n) { p.setProperty("oleada", "" + n); }
    public String ultima() { return p.getProperty("ultima", "oeste"); }
    public void ultima(String s) { p.setProperty("ultima", s); }
}
