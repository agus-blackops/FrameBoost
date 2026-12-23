import javax.sound.sampled.*;
import wallop.audio.Mezcla;

/** Sends what the mixer produces to the computer's loudspeakers. Without a sound card the game goes on in silence. */
public final class SonidoPc implements Mezcla.Salida {
    private volatile boolean vivo; private Thread hilo;
    public void abre(final Mezcla m) {
        vivo = true; hilo = new Thread("sonido") { public void run() { while (vivo) { try { suena(m); } catch (Exception e) { espera(2000); } catch (LinkageError e) { return; } } } }; hilo.setDaemon(true); hilo.setPriority(Thread.MAX_PRIORITY); hilo.start();
    }
    /** Until it is told to stop, or the device goes away (headphones unplugged): then it is opened again. */
    private void suena(Mezcla m) throws Exception {
        AudioFormat f = new AudioFormat(Mezcla.HZ, 16, 2, true, false); SourceDataLine l = AudioSystem.getSourceDataLine(f); int n = 512; short[] s = new short[n * 2]; byte[] b = new byte[n * 4];
        try {
            l.open(f, n * 4 * 5); l.start(); int malas = 0;
            while (vivo && malas < 20) { m.bloque(s, n); for (int i = 0; i < s.length; i++) { b[i * 2] = (byte) s[i]; b[i * 2 + 1] = (byte) (s[i] >> 8); } if (l.write(b, 0, b.length) < b.length) { malas++; espera(20); } else malas = 0; }
        } finally { l.stop(); l.close(); }
    }
    private static void espera(int ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { } }
    public void cierra() { vivo = false; try { if (hilo != null) hilo.join(500); } catch (InterruptedException e) { } }
}
