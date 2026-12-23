package com.frameboost.trastazo2;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Vibrator;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import wallop.Plataforma;

/** Files, images and vibration on Android. */
final class PlataformaAndroid extends Plataforma {
    private final Context c; private Vibrator vib; private long ultima;
    PlataformaAndroid(Context c) { this.c = c.getApplicationContext(); try { vib = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE); if (vib != null && !vib.hasVibrator()) vib = null; } catch (RuntimeException e) { vib = null; } }
    public InputStream open(String a) throws IOException { return new BufferedInputStream(c.getAssets().open(a), 65536); }
    public Imagen image(String a) {
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inScaled = false; o.inPremultiplied = false; o.inPreferredConfig = Bitmap.Config.ARGB_8888; Bitmap b = null;
        try (InputStream in = open(a)) { b = BitmapFactory.decodeStream(in, null, o); } catch (IOException e) { throw new RuntimeException("no se pudo leer " + a, e); }
        if (b == null) throw new RuntimeException("no se pudo leer " + a); Imagen m = new Imagen(); m.w = b.getWidth(); m.h = b.getHeight(); m.argb = new int[m.w * m.h]; b.getPixels(m.argb, 0, m.w, 0, 0, m.w, m.h); b.recycle(); return m;
    }
    public File home() { return c.getFilesDir(); }
    public String device() { return "Android " + Build.VERSION.RELEASE + " · " + Build.MANUFACTURER + " " + Build.MODEL; }
    public boolean touch() { return true; }
    public void vibrate(int ms) {
        long n = System.currentTimeMillis(); if (vib == null || n - ultima < 60) return; ultima = n;
        try { vib.vibrate(ms); } catch (RuntimeException e) { }
    }
}
