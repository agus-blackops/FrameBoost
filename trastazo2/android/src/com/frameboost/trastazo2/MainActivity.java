package com.frameboost.trastazo2;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import java.io.PrintWriter;
import java.io.StringWriter;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import juego.Juego;
import wallop.Entrada;
import wallop.Plataforma;
import wallop.gfx.GL;

/** Trastazo 2 on Android: one full-screen OpenGL ES 3 surface, fingers, gamepad and sound. */
public final class MainActivity extends Activity implements GLSurfaceView.Renderer {
    private Juego j; private GLSurfaceView v; private SonidoAndroid son; private long antes; private boolean roto; private volatile boolean yendo; private final boolean[] palo = new boolean[4]; private volatile float mrx, mry;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
        try {
            Plataforma.p = new PlataformaAndroid(this); j = new Juego(); son = new SonidoAndroid(); v = new GLSurfaceView(this) {
                @Override public boolean onTouchEvent(MotionEvent e) { dedos(e); return true; }
            };
            v.setEGLContextClientVersion(3); v.setEGLConfigChooser(8, 8, 8, 0, 0, 0); v.setPreserveEGLContextOnPause(true); v.setRenderer(this); setContentView(v);
        } catch (RuntimeException e) { falla(e); }
        completa();
    }
    private void completa() { getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) completa(); else if (v != null && !roto) v.queueEvent(new Runnable() { @Override public void run() { j.pausa(); } }); }
    @Override protected void onPause() { super.onPause(); if (v == null) return; v.queueEvent(new Runnable() { @Override public void run() { if (!roto) j.pausa(); } }); v.onPause(); son.cierra(); }
    @Override protected void onResume() { super.onResume(); if (v == null) return; antes = 0; v.onResume(); if (!roto) son.abre(j.son.m); }

    // -------------------------------------------------------------------------------- drawing (GL thread) ----

    @Override public void onSurfaceCreated(GL10 g, EGLConfig c) { if (roto) return; try { GL.gl = new GLAndroid(); j.inicia(); } catch (RuntimeException e) { falla(e); } }
    @Override public void onSurfaceChanged(GL10 g, int w, int h) { if (roto) return; try { j.tamano(w, h, 0); } catch (RuntimeException e) { falla(e); } }
    @Override public void onDrawFrame(GL10 g) {
        if (roto) return; long n = System.nanoTime(); float dt = antes == 0 ? 1 / 60f : (n - antes) / 1e9f; antes = n; if (mrx != 0 || mry != 0) j.in.echa(Entrada.RATON, 0, mrx * Math.abs(mrx) * 850 * dt, mry * Math.abs(mry) * 600 * dt);
        try { j.cuadro(dt); } catch (RuntimeException e) { falla(e); } catch (OutOfMemoryError e) { falla(e); }
        if (j.salir && !yendo) { yendo = true; runOnUiThread(new Runnable() { @Override public void run() { finish(); } }); }
    }
    /** Something went wrong: say it instead of closing without a word, with the details ready to copy. */
    private void falla(final Throwable e) {
        roto = true; StringWriter s = new StringWriter(); e.printStackTrace(new PrintWriter(s)); String l = s.toString(); final String t = Plataforma.p.device() + "\n" + (l.length() > 3500 ? l.substring(0, 3500) : l);
        try { java.io.FileOutputStream o = openFileOutput("error.txt", MODE_PRIVATE); o.write(t.getBytes("UTF-8")); o.close(); } catch (java.io.IOException x) { }
        runOnUiThread(new Runnable() { @Override public void run() {
            if (isFinishing()) return; new AlertDialog.Builder(MainActivity.this).setTitle("Trastazo 2 ha fallado").setMessage(t).setCancelable(false)
                .setPositiveButton("Cerrar", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) { finish(); } })
                .setNeutralButton("Copiar", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) { ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Trastazo 2", t)); finish(); } }).show(); } });
    }

    // ------------------------------------------------------------------------------------------- controls ----

    private void dedos(MotionEvent e) {
        int a = e.getActionMasked(), i = e.getActionIndex(); Entrada in = j.in;
        switch (a) {
            case MotionEvent.ACTION_DOWN: case MotionEvent.ACTION_POINTER_DOWN: in.echa(Entrada.ABAJO, e.getPointerId(i), e.getX(i), e.getY(i)); break;
            case MotionEvent.ACTION_MOVE: for (int k = 0; k < e.getPointerCount(); k++) in.echa(Entrada.MUEVE, e.getPointerId(k), e.getX(k), e.getY(k)); break;
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_POINTER_UP: in.echa(Entrada.ARRIBA, e.getPointerId(i), e.getX(i), e.getY(i)); break;
            case MotionEvent.ACTION_CANCEL: for (int k = 0; k < Entrada.MAX; k++) in.echa(Entrada.ARRIBA, k, 0, 0); break; default: }
    }
    /** Physical keyboards and gamepads. */
    private static int tecla(int k) {
        switch (k) {
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_ESCAPE: case KeyEvent.KEYCODE_BUTTON_START: return Entrada.K_PAUSA; case KeyEvent.KEYCODE_A: case KeyEvent.KEYCODE_DPAD_LEFT: return Entrada.K_IZQ; case KeyEvent.KEYCODE_D: case KeyEvent.KEYCODE_DPAD_RIGHT: return Entrada.K_DER; case KeyEvent.KEYCODE_W: case KeyEvent.KEYCODE_DPAD_UP: return Entrada.K_ARR; case KeyEvent.KEYCODE_S: case KeyEvent.KEYCODE_DPAD_DOWN: return Entrada.K_ABA;
            case KeyEvent.KEYCODE_SPACE: case KeyEvent.KEYCODE_BUTTON_A: return Entrada.K_SALTO; case KeyEvent.KEYCODE_Q: case KeyEvent.KEYCODE_BUTTON_B: return Entrada.K_TRAS; case KeyEvent.KEYCODE_J: case KeyEvent.KEYCODE_BUTTON_X: return Entrada.K_GOLPE; case KeyEvent.KEYCODE_K: case KeyEvent.KEYCODE_BUTTON_R1: return Entrada.K_COGE; case KeyEvent.KEYCODE_E: case KeyEvent.KEYCODE_BUTTON_Y: return Entrada.K_USA; case KeyEvent.KEYCODE_SHIFT_LEFT: case KeyEvent.KEYCODE_BUTTON_L1: return Entrada.K_LENTO;
            case KeyEvent.KEYCODE_R: case KeyEvent.KEYCODE_BUTTON_SELECT: return Entrada.K_REP; case KeyEvent.KEYCODE_TAB: return Entrada.K_CAT; case KeyEvent.KEYCODE_ENTER: return Entrada.K_OK; default: return 0; }
    }
    @Override public boolean onKeyDown(int k, KeyEvent e) { if (j != null) { int l = k == KeyEvent.KEYCODE_DEL ? 8 : (k == KeyEvent.KEYCODE_ENTER ? 13 : e.getUnicodeChar() & 0x7FFFFFFF); if (l == 8 || l == 13 || l >= 32) j.in.echa(Entrada.LETRA, l, 0, 0); } int q = tecla(k); if (q == 0 || j == null) return super.onKeyDown(k, e); if (e.getRepeatCount() == 0) j.in.echa(Entrada.TECLA, q, 0, 0); return true; }
    @Override public boolean onKeyUp(int k, KeyEvent e) { int q = tecla(k); if (q == 0 || j == null) return super.onKeyUp(k, e); j.in.echa(Entrada.SUELTA, q, 0, 0); return true; }
    @Override public boolean onGenericMotionEvent(MotionEvent e) {
        if (j == null || (e.getSource() & InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK || e.getActionMasked() != MotionEvent.ACTION_MOVE) return super.onGenericMotionEvent(e);
        float x = e.getAxisValue(MotionEvent.AXIS_X) + e.getAxisValue(MotionEvent.AXIS_HAT_X), y = e.getAxisValue(MotionEvent.AXIS_Y) + e.getAxisValue(MotionEvent.AXIS_HAT_Y); boolean[] p = {x < -.4f, x > .4f, y < -.4f, y > .4f}; for (int i = 0; i < 4; i++) if (p[i] != palo[i]) { palo[i] = p[i]; j.in.echa(p[i] ? Entrada.TECLA : Entrada.SUELTA, Entrada.K_IZQ + i, 0, 0); }
        float rx = e.getAxisValue(MotionEvent.AXIS_Z), ry = e.getAxisValue(MotionEvent.AXIS_RZ); boolean m = rx * rx + ry * ry > .03f; mrx = m ? rx : 0; mry = m ? ry : 0; j.in.raton = true; return true;
    }
}
