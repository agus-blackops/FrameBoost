package com.frameboost.trastazo2;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;
import wallop.audio.Mezcla;

/** Sends what the mixer produces to the phone's loudspeaker. If the sound cannot be opened the game goes on in silence. */
final class SonidoAndroid implements Mezcla.Salida {
    private volatile boolean vivo; private Thread hilo;
    public void abre(final Mezcla m) {
        if (vivo) return; vivo = true;
        hilo = new Thread("sonido") { @Override public void run() { Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO); while (vivo) { try { suena(m); } catch (RuntimeException e) { } if (vivo) try { Thread.sleep(1000); } catch (InterruptedException e) { return; } } } }; hilo.start();
    }
    private void suena(Mezcla m) {
        int n = 512, min = AudioTrack.getMinBufferSize(Mezcla.HZ, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT); if (min <= 0) min = n * 16;
        AudioTrack.Builder b = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).setAudioFormat(new AudioFormat.Builder().setSampleRate(Mezcla.HZ).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build()).setBufferSizeInBytes(Math.max(min, n * 4 * 4)).setTransferMode(AudioTrack.MODE_STREAM);
        try { AudioTrack.Builder.class.getMethod("setPerformanceMode", int.class).invoke(b, 1); } catch (Exception e) { }     // low latency, newer than the SDK this is compiled with
        AudioTrack t = b.build(); short[] s = new short[n * 2];
        try { t.play(); while (vivo) { m.bloque(s, n); if (t.write(s, 0, s.length) < 0) break; } } finally { try { t.pause(); t.flush(); } catch (RuntimeException e) { } t.release(); }
    }
    public void cierra() { vivo = false; try { if (hilo != null) hilo.join(400); } catch (InterruptedException e) { } hilo = null; }
}
