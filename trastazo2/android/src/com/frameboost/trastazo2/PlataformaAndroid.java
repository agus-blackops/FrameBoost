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
    /** In the gallery, album "Trastazo 2"; needs no permission since Android 10. */
    public String guardaImagen(String n, byte[] png) {
        android.content.ContentResolver r = c.getContentResolver(); android.content.ContentValues v = new android.content.ContentValues(); v.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, n + ".png"); v.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/png"); v.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/Trastazo 2"); android.net.Uri u = null;
        try { u = r.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v); if (u == null) return null; try (java.io.OutputStream o = r.openOutputStream(u)) { if (o == null) return null; o.write(png); } return "la galería, en «Trastazo 2»"; }
        catch (IOException | RuntimeException e) { if (u != null) try { r.delete(u, null, null); } catch (RuntimeException x) { } return null; }
    }
    public boolean touch() { return true; }
    public void vibrate(int ms) {
        long n = System.currentTimeMillis(); if (vib == null || n - ultima < 60) return; ultima = n;
        try { vib.vibrate(ms); } catch (RuntimeException e) { }
    }
}
