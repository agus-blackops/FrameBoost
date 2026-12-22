package wallop.math;

/** Mutable unit quaternion. */
public final class Q {
    public float x, y, z, w = 1f;
    public Q() { }
    public Q(float x, float y, float z, float w) { this.x = x; this.y = y; this.z = z; this.w = w; }
    public Q(Q o) { set(o); }

    public Q set(Q o) { x = o.x; y = o.y; z = o.z; w = o.w; return this; }
    public Q set(float a, float b, float c, float d) { x = a; y = b; z = c; w = d; return this; }
    public Q id() { x = y = z = 0f; w = 1f; return this; }
    public Q axis(float ax, float ay, float az, float ang) {
        float l = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        if (l < 1e-9f) return id();
        float s = (float) Math.sin(ang * 0.5f) / l;
        x = ax * s; y = ay * s; z = az * s; w = (float) Math.cos(ang * 0.5f);
        return this;
    }
    /** Rotation applied in the order: roll (Z), then pitch (X), then yaw (Y). Radians. */
    public Q euler(float pitch, float yaw, float roll) {
        float cx = (float) Math.cos(pitch * 0.5f), sx = (float) Math.sin(pitch * 0.5f);
        float cy = (float) Math.cos(yaw * 0.5f), sy = (float) Math.sin(yaw * 0.5f);
        float cz = (float) Math.cos(roll * 0.5f), sz = (float) Math.sin(roll * 0.5f);
        x = cy * sx * cz + sy * cx * sz;
        y = sy * cx * cz - cy * sx * sz;
        z = cy * cx * sz - sy * sx * cz;
        w = cy * cx * cz + sy * sx * sz;
        return this;
    }
    /** this = a * b (b is applied first). */
    public Q mul(Q a, Q b) {
        float i = a.w * b.x + a.x * b.w + a.y * b.z - a.z * b.y;
        float j = a.w * b.y - a.x * b.z + a.y * b.w + a.z * b.x;
        float k = a.w * b.z + a.x * b.y - a.y * b.x + a.z * b.w;
        float r = a.w * b.w - a.x * b.x - a.y * b.y - a.z * b.z;
        x = i; y = j; z = k; w = r;
        return this;
    }
    public Q conj() { x = -x; y = -y; z = -z; return this; }
    public Q conj(Q o) { x = -o.x; y = -o.y; z = -o.z; w = o.w; return this; }
    public Q norm() {
        float l = (float) Math.sqrt(x * x + y * y + z * z + w * w);
        if (l < 1e-9f) return id();
        l = 1f / l; x *= l; y *= l; z *= l; w *= l;
        return this;
    }
    public Q nlerp(Q b, float t) {
        float d = x * b.x + y * b.y + z * b.z + w * b.w, s = d < 0f ? -t : t, k = 1f - t;
        x = x * k + b.x * s; y = y * k + b.y * s; z = z * k + b.z * s; w = w * k + b.w * s;
        return norm();
    }
    /** out = this rotating v */
    public V rot(V v, V out) { return rot(v.x, v.y, v.z, out); }
    public V rot(float vx, float vy, float vz, V out) {
        float tx = 2f * (y * vz - z * vy), ty = 2f * (z * vx - x * vz), tz = 2f * (x * vy - y * vx);
        return out.set(vx + w * tx + (y * tz - z * ty), vy + w * ty + (z * tx - x * tz), vz + w * tz + (x * ty - y * tx));
    }
    public V unrot(V v, V out) {
        float ix = -x, iy = -y, iz = -z;
        float tx = 2f * (iy * v.z - iz * v.y), ty = 2f * (iz * v.x - ix * v.z), tz = 2f * (ix * v.y - iy * v.x);
        return out.set(v.x + w * tx + (iy * tz - iz * ty), v.y + w * ty + (iz * tx - ix * tz), v.z + w * tz + (ix * ty - iy * tx));
    }
    /** Shortest rotation taking direction a to direction b (both unit). */
    public Q fromTo(V a, V b) {
        float d = a.dot(b);
        if (d > 0.99999f) return id();
        if (d < -0.9999f) { return Math.abs(a.x) < 0.8f ? axis(0f, -a.z, a.y, 3.1415927f) : axis(a.z, 0f, -a.x, 3.1415927f); }
        x = a.y * b.z - a.z * b.y; y = a.z * b.x - a.x * b.z; z = a.x * b.y - a.y * b.x; w = 1f + d;
        return norm();
    }
    /** Rotation looking along dir (its -Z axis points to dir), Y up. */
    public Q look(V dir) {
        float yaw = (float) Math.atan2(-dir.x, -dir.z);
        float pitch = (float) Math.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z));
        return euler(pitch, yaw, 0f);
    }
    public float yaw() { return (float) Math.atan2(2f * (w * y + x * z), 1f - 2f * (y * y + x * x)); }
}
