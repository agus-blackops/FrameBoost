package wallop.math;

/** Column-major 4x4 matrices in float[16]. */
public final class M4 {
    private M4() { }

    public static float[] id(float[] m) { java.util.Arrays.fill(m, 0f); m[0] = m[5] = m[10] = m[15] = 1f; return m; }

    public static float[] mul(float[] out, float[] a, float[] b) {
        float[] r = out == a || out == b ? new float[16] : out;
        for (int c = 0; c < 4; c++) for (int i = 0; i < 4; i++)
            r[c * 4 + i] = a[i] * b[c * 4] + a[4 + i] * b[c * 4 + 1] + a[8 + i] * b[c * 4 + 2] + a[12 + i] * b[c * 4 + 3];
        if (r != out) System.arraycopy(r, 0, out, 0, 16);
        return out;
    }

    public static float[] persp(float[] m, float fovy, float aspect, float n, float f) {
        java.util.Arrays.fill(m, 0f);
        float t = 1f / (float) Math.tan(fovy * 0.5f);
        m[0] = t / aspect; m[5] = t; m[10] = (f + n) / (n - f); m[11] = -1f; m[14] = 2f * f * n / (n - f);
        return m;
    }

    public static float[] ortho(float[] m, float l, float r, float b, float t, float n, float f) {
        java.util.Arrays.fill(m, 0f);
        m[0] = 2f / (r - l); m[5] = 2f / (t - b); m[10] = -2f / (f - n);
        m[12] = -(r + l) / (r - l); m[13] = -(t + b) / (t - b); m[14] = -(f + n) / (f - n); m[15] = 1f;
        return m;
    }

    /** View matrix of a camera at p with orientation q (looks along its -Z). */
    public static float[] view(float[] m, V p, Q q) {
        float[] r = new float[16];
        trs(r, p.x, p.y, p.z, q.x, q.y, q.z, q.w, 1f, 1f, 1f);
        m[0] = r[0]; m[1] = r[4]; m[2] = r[8]; m[3] = 0f;
        m[4] = r[1]; m[5] = r[5]; m[6] = r[9]; m[7] = 0f;
        m[8] = r[2]; m[9] = r[6]; m[10] = r[10]; m[11] = 0f;
        m[12] = -(r[0] * p.x + r[1] * p.y + r[2] * p.z);
        m[13] = -(r[4] * p.x + r[5] * p.y + r[6] * p.z);
        m[14] = -(r[8] * p.x + r[9] * p.y + r[10] * p.z);
        m[15] = 1f;
        return m;
    }

    public static float[] trs(float[] m, float px, float py, float pz, float x, float y, float z, float w, float sx, float sy, float sz) {
        float xx = x * x, yy = y * y, zz = z * z, xy = x * y, xz = x * z, yz = y * z, wx = w * x, wy = w * y, wz = w * z;
        m[0] = (1f - 2f * (yy + zz)) * sx; m[1] = 2f * (xy + wz) * sx; m[2] = 2f * (xz - wy) * sx; m[3] = 0f;
        m[4] = 2f * (xy - wz) * sy; m[5] = (1f - 2f * (xx + zz)) * sy; m[6] = 2f * (yz + wx) * sy; m[7] = 0f;
        m[8] = 2f * (xz + wy) * sz; m[9] = 2f * (yz - wx) * sz; m[10] = (1f - 2f * (xx + yy)) * sz; m[11] = 0f;
        m[12] = px; m[13] = py; m[14] = pz; m[15] = 1f;
        return m;
    }

    public static boolean invert(float[] o, float[] m) {
        float a00 = m[0], a01 = m[1], a02 = m[2], a03 = m[3], a10 = m[4], a11 = m[5], a12 = m[6], a13 = m[7];
        float a20 = m[8], a21 = m[9], a22 = m[10], a23 = m[11], a30 = m[12], a31 = m[13], a32 = m[14], a33 = m[15];
        float b00 = a00 * a11 - a01 * a10, b01 = a00 * a12 - a02 * a10, b02 = a00 * a13 - a03 * a10, b03 = a01 * a12 - a02 * a11;
        float b04 = a01 * a13 - a03 * a11, b05 = a02 * a13 - a03 * a12, b06 = a20 * a31 - a21 * a30, b07 = a20 * a32 - a22 * a30;
        float b08 = a20 * a33 - a23 * a30, b09 = a21 * a32 - a22 * a31, b10 = a21 * a33 - a23 * a31, b11 = a22 * a33 - a23 * a32;
        float d = b00 * b11 - b01 * b10 + b02 * b09 + b03 * b08 - b04 * b07 + b05 * b06;
        if (Math.abs(d) < 1e-20f) return false;
        d = 1f / d;
        o[0] = (a11 * b11 - a12 * b10 + a13 * b09) * d; o[1] = (a02 * b10 - a01 * b11 - a03 * b09) * d;
        o[2] = (a31 * b05 - a32 * b04 + a33 * b03) * d; o[3] = (a22 * b04 - a21 * b05 - a23 * b03) * d;
        o[4] = (a12 * b08 - a10 * b11 - a13 * b07) * d; o[5] = (a00 * b11 - a02 * b08 + a03 * b07) * d;
        o[6] = (a32 * b02 - a30 * b05 - a33 * b01) * d; o[7] = (a20 * b05 - a22 * b02 + a23 * b01) * d;
        o[8] = (a10 * b10 - a11 * b08 + a13 * b06) * d; o[9] = (a01 * b08 - a00 * b10 - a03 * b06) * d;
        o[10] = (a30 * b04 - a31 * b02 + a33 * b00) * d; o[11] = (a21 * b02 - a20 * b04 - a23 * b00) * d;
        o[12] = (a11 * b07 - a10 * b09 - a12 * b06) * d; o[13] = (a00 * b09 - a01 * b07 + a02 * b06) * d;
        o[14] = (a31 * b01 - a30 * b03 - a32 * b00) * d; o[15] = (a20 * b03 - a21 * b01 + a22 * b00) * d;
        return true;
    }
}
