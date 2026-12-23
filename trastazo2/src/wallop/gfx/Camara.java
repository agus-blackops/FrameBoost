package wallop.gfx;

import wallop.math.M4;
import wallop.math.Q;
import wallop.math.V;

public final class Camara {
    public final V pos = new V(0, 2, 6);
    public final Q rot = new Q();
    public float fov = 1.05f, near = 0.12f, far = 700f;
    public final float[] view = new float[16], proj = new float[16], vp = new float[16], inv = new float[16];
    public final V right = new V(), up = new V(), fwd = new V();

    public void lookAt(V t) { rot.look(new V(t).sub(pos)); }
    public void update(float aspect) {
        M4.view(view, pos, rot); M4.persp(proj, fov, aspect, near, far); M4.mul(vp, proj, view); M4.invert(inv, vp);
        rot.rot(1, 0, 0, right); rot.rot(0, 1, 0, up); rot.rot(0, 0, -1, fwd);
    }
    /** World point to the screen (0..1, y down); z < 0 when it is behind. */
    public V project(V w, V o) {
        float x = vp[0] * w.x + vp[4] * w.y + vp[8] * w.z + vp[12], y = vp[1] * w.x + vp[5] * w.y + vp[9] * w.z + vp[13], k = vp[3] * w.x + vp[7] * w.y + vp[11] * w.z + vp[15];
        if (k < 0.01f) return o.set(0, 0, -1);
        return o.set(x / k * 0.5f + 0.5f, 0.5f - y / k * 0.5f, k);
    }
}
