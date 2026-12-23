package wallop.math;

/** Mutable 3D vector. Methods that change it return this, so calls can be chained. */
public final class V {
    public float x, y, z;
    public V() { }
    public V(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }
    public V(V o) { x = o.x; y = o.y; z = o.z; }

    public V set(float a, float b, float c) { x = a; y = b; z = c; return this; }
    public V set(V o) { x = o.x; y = o.y; z = o.z; return this; }
    public V add(V o) { x += o.x; y += o.y; z += o.z; return this; }
    public V add(float a, float b, float c) { x += a; y += b; z += c; return this; }
    public V sub(V o) { x -= o.x; y -= o.y; z -= o.z; return this; }
    public V mul(float k) { x *= k; y *= k; z *= k; return this; }
    /** this += o * k */
    public V mad(V o, float k) { x += o.x * k; y += o.y * k; z += o.z * k; return this; }
    public V lerp(V o, float t) { x += (o.x - x) * t; y += (o.y - y) * t; z += (o.z - z) * t; return this; }
    public float dot(V o) { return x * o.x + y * o.y + z * o.z; }
    public V cross(V a, V b) {
        float i = a.y * b.z - a.z * b.y, j = a.z * b.x - a.x * b.z, k = a.x * b.y - a.y * b.x;
        x = i; y = j; z = k; return this;
    }
    public float len2() { return x * x + y * y + z * z; }
    public float len() { return (float) Math.sqrt(x * x + y * y + z * z); }
    public float dist(V o) { float a = x - o.x, b = y - o.y, c = z - o.z; return (float) Math.sqrt(a * a + b * b + c * c); }
    public float distXZ(V o) { float a = x - o.x, c = z - o.z; return (float) Math.sqrt(a * a + c * c); }
    public V norm() { float l = len(); if (l > 1e-8f) mul(1f / l); return this; }
    @Override public String toString() { return String.format(java.util.Locale.US, "(%.2f %.2f %.2f)", x, y, z); }

    /** Remainder that is never negative. */
    public static int modulo(int a, int b) { int r = a % b; return r < 0 ? r + b : r; }
    public static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }
    public static float mix(float a, float b, float t) { return a + (b - a) * t; }
    public static float smooth(float a, float b, float v) { float t = clamp((v - a) / (b - a), 0f, 1f); return t * t * (3f - 2f * t); }
    /** Shortest way from angle a to angle b. */
    public static float angDiff(float a, float b) {
        float d = (b - a) % 6.2831855f;
        if (d > 3.1415927f) d -= 6.2831855f; else if (d < -3.1415927f) d += 6.2831855f;
        return d;
    }
    /** Frame-rate independent approach factor. */
    public static float damp(float rate, float dt) { return 1f - (float) Math.exp(-rate * dt); }
}
