package wallop.phys;

/** Narrow phase: capsules (and spheres) and convex hulls. Normals go from a to b; points are midway between surfaces. */
final class Collide {
    private final float[] poly = new float[192], poly2 = new float[192], pd = new float[64];
    private float bnx, bny, bnz, bsep;
    private float s1, s2;            // closest point parameters

    void pair(Contact c, Shape a, Shape b, float margin) {
        if (a.type == Shape.CAPSULE && b.type == Shape.CAPSULE) capCap(c, a, b, margin);
        else if (a.type == Shape.CAPSULE) capHull(c, a, b, margin, false);
        else if (b.type == Shape.CAPSULE) capHull(c, b, a, margin, true);
        else hullHull(c, a, b, margin);
    }

    // --------------------------------------------------------------------- capsule - capsule ----

    private void capCap(Contact c, Shape a, Shape b, float margin) {
        float rr = a.r + b.r;
        float par = Math.abs(a.ax * b.ax + a.ay * b.ay + a.az * b.az);
        if (a.h > 0f && b.h > 0f && par > 0.985f) {
            // nearly parallel: two points along the shared stretch
            float ox = b.cx - a.cx, oy = b.cy - a.cy, oz = b.cz - a.cz;
            float m = ox * a.ax + oy * a.ay + oz * a.az;
            float lo = Math.max(-a.h, m - b.h), hi = Math.min(a.h, m + b.h);
            if (hi - lo > 0.02f) {
                capPoint(c, a, b, lo, margin, rr, true);
                capPoint(c, a, b, hi, margin, rr, c.n == 0);
                return;
            }
        }
        segSeg(a.cx, a.cy, a.cz, a.ax * a.h, a.ay * a.h, a.az * a.h, b.cx, b.cy, b.cz, b.ax * b.h, b.ay * b.h, b.az * b.h);
        float x1 = a.cx + a.ax * a.h * s1, y1 = a.cy + a.ay * a.h * s1, z1 = a.cz + a.az * a.h * s1;
        float x2 = b.cx + b.ax * b.h * s2, y2 = b.cy + b.ay * b.h * s2, z2 = b.cz + b.az * b.h * s2;
        two(c, x1, y1, z1, a.r, x2, y2, z2, b.r, margin, true);
    }
    private void capPoint(Contact c, Shape a, Shape b, float t, float margin, float rr, boolean setN) {
        float x1 = a.cx + a.ax * t, y1 = a.cy + a.ay * t, z1 = a.cz + a.az * t;
        float s = (x1 - b.cx) * b.ax + (y1 - b.cy) * b.ay + (z1 - b.cz) * b.az;
        s = s < -b.h ? -b.h : (s > b.h ? b.h : s);
        two(c, x1, y1, z1, a.r, b.cx + b.ax * s, b.cy + b.ay * s, b.cz + b.az * s, b.r, margin, setN);
    }
    private void two(Contact c, float x1, float y1, float z1, float r1, float x2, float y2, float z2, float r2, float margin, boolean setN) {
        float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1, d2 = dx * dx + dy * dy + dz * dz, rr = r1 + r2 + margin;
        if (d2 > rr * rr) return;
        float d = (float) Math.sqrt(d2);
        if (d < 1e-5f) { dx = 0f; dy = 1f; dz = 0f; } else { dx /= d; dy /= d; dz /= d; }
        if (setN) { c.nx = dx; c.ny = dy; c.nz = dz; }
        float sep = d - r1 - r2, k = r1 + sep * 0.5f;
        c.add(x1 + dx * k, y1 + dy * k, z1 + dz * k, sep);
    }

    /** Closest points of two segments given by centre and half vector; the parameters go to s1, s2 (-1..1). */
    private void segSeg(float px, float py, float pz, float ux, float uy, float uz, float qx, float qy, float qz, float vx, float vy, float vz) {
        float wx = px - qx, wy = py - qy, wz = pz - qz;
        float a = ux * ux + uy * uy + uz * uz, b = ux * vx + uy * vy + uz * vz, c = vx * vx + vy * vy + vz * vz;
        float d = ux * wx + uy * wy + uz * wz, e = vx * wx + vy * wy + vz * wz, D = a * c - b * b, s, t;
        if (a < 1e-9f) { s = 0f; t = c < 1e-9f ? 0f : e / c; }
        else if (c < 1e-9f) { t = 0f; s = -d / a; }
        else {
            s = D < 1e-7f * a * c ? 0f : (b * e - c * d) / D;
            s = s < -1f ? -1f : (s > 1f ? 1f : s);
            t = (b * s + e) / c;
            if (t < -1f) { t = -1f; s = (-b - d) / a; } else if (t > 1f) { t = 1f; s = (b - d) / a; }
        }
        s1 = s < -1f ? -1f : (s > 1f ? 1f : s);
        s2 = t < -1f ? -1f : (t > 1f ? 1f : t);
    }

    // ------------------------------------------------------------------------ capsule - hull ----

    private float qx, qy, qz, qnx, qny, qnz, qd;      // closest feature of the hull to a point: point, direction to it, distance

    /** Signed distance from a point to the hull, with the outward direction. */
    private void pointHull(Shape s, float x, float y, float z) {
        Hull h = s.hull;
        float best = -1e30f; int bf = 0;
        for (int f = 0; f < h.nf; f++) {
            int v0 = h.faces[f][0] * 3;
            float d = (x - s.wv[v0]) * s.wn[f * 3] + (y - s.wv[v0 + 1]) * s.wn[f * 3 + 1] + (z - s.wv[v0 + 2]) * s.wn[f * 3 + 2];
            if (d > best) { best = d; bf = f; }
        }
        if (best <= 0f) {
            qnx = s.wn[bf * 3]; qny = s.wn[bf * 3 + 1]; qnz = s.wn[bf * 3 + 2]; qd = best;
            qx = x - qnx * best; qy = y - qny * best; qz = z - qnz * best;
            return;
        }
        // outside: the closest point over the faces that look at it
        float bd = 1e30f;
        for (int f = 0; f < h.nf; f++) {
            int[] fc = h.faces[f];
            float nx = s.wn[f * 3], ny = s.wn[f * 3 + 1], nz = s.wn[f * 3 + 2];
            int v0 = fc[0] * 3;
            float d = (x - s.wv[v0]) * nx + (y - s.wv[v0 + 1]) * ny + (z - s.wv[v0 + 2]) * nz;
            if (d <= 0f || d * d >= bd) continue;
            float ix = x - nx * d, iy = y - ny * d, iz = z - nz * d;
            boolean in = true;
            for (int k = 0; k < fc.length; k++) {
                int a = fc[k] * 3, b = fc[(k + 1) % fc.length] * 3;
                float ex = s.wv[b] - s.wv[a], ey = s.wv[b + 1] - s.wv[a + 1], ez = s.wv[b + 2] - s.wv[a + 2];
                float rx = ix - s.wv[a], ry = iy - s.wv[a + 1], rz = iz - s.wv[a + 2];
                // outward side normal = e x n
                float side = rx * (ey * nz - ez * ny) + ry * (ez * nx - ex * nz) + rz * (ex * ny - ey * nx);
                if (side > 0f) {
                    in = false;
                    float t = (rx * ex + ry * ey + rz * ez) / (ex * ex + ey * ey + ez * ez);
                    t = t < 0f ? 0f : (t > 1f ? 1f : t);
                    float cx = s.wv[a] + ex * t, cy = s.wv[a + 1] + ey * t, cz = s.wv[a + 2] + ez * t;
                    float gx = x - cx, gy = y - cy, gz = z - cz, g = gx * gx + gy * gy + gz * gz;
                    if (g < bd) { bd = g; qx = cx; qy = cy; qz = cz; }
                }
            }
            if (in) { bd = d * d; qx = ix; qy = iy; qz = iz; }
        }
        qd = (float) Math.sqrt(bd);
        float k = 1f / Math.max(qd, 1e-6f);
        qnx = (x - qx) * k; qny = (y - qy) * k; qnz = (z - qz) * k;
    }

    private void capHull(Contact c, Shape cap, Shape s, float margin, boolean flip) {
        float r = cap.r;
        if (cap.h == 0f) {
            pointHull(s, cap.cx, cap.cy, cap.cz);
            if (qd - r > margin) return;
            setN(c, flip);
            put(c, qd - r);
            return;
        }
        Hull h = s.hull;
        float ux = cap.ax * cap.h, uy = cap.ay * cap.h, uz = cap.az * cap.h;
        // separating axes: the faces, then edge x segment
        float best = -1e30f; int bf = -1;
        for (int f = 0; f < h.nf; f++) {
            float nx = s.wn[f * 3], ny = s.wn[f * 3 + 1], nz = s.wn[f * 3 + 2];
            int v0 = h.faces[f][0] * 3;
            float d = (cap.cx - s.wv[v0]) * nx + (cap.cy - s.wv[v0 + 1]) * ny + (cap.cz - s.wv[v0 + 2]) * nz - Math.abs(ux * nx + uy * ny + uz * nz);
            if (d - r > margin) return;
            if (d > best) { best = d; bf = f; }
        }
        // where along the capsule the hull is closest, from outside: test its edges against the segment
        float eb = 1e30f, ex1 = 0, ey1 = 0, ez1 = 0, enx = 0, eny = 0, enz = 0;
        for (int e = 0; e < h.ne; e++) {
            int a = h.edges[e * 2] * 3, b = h.edges[e * 2 + 1] * 3;
            float mx = (s.wv[a] + s.wv[b]) * 0.5f, my = (s.wv[a + 1] + s.wv[b + 1]) * 0.5f, mz = (s.wv[a + 2] + s.wv[b + 2]) * 0.5f;
            float hx = (s.wv[b] - s.wv[a]) * 0.5f, hy = (s.wv[b + 1] - s.wv[a + 1]) * 0.5f, hz = (s.wv[b + 2] - s.wv[a + 2]) * 0.5f;
            segSeg(cap.cx, cap.cy, cap.cz, ux, uy, uz, mx, my, mz, hx, hy, hz);
            float x1 = cap.cx + ux * s1, y1 = cap.cy + uy * s1, z1 = cap.cz + uz * s1;
            float x2 = mx + hx * s2, y2 = my + hy * s2, z2 = mz + hz * s2;
            float dx = x1 - x2, dy = y1 - y2, dz = z1 - z2, d = dx * dx + dy * dy + dz * dz;
            if (d < eb) {
                // only from outside: the direction must not point into either face of the edge
                int f1 = h.edgeFace[e * 2] * 3, f2 = h.edgeFace[e * 2 + 1] * 3;
                if (dx * s.wn[f1] + dy * s.wn[f1 + 1] + dz * s.wn[f1 + 2] < -1e-5f && dx * s.wn[f2] + dy * s.wn[f2 + 1] + dz * s.wn[f2 + 2] < -1e-5f) continue;
                eb = d; ex1 = x2; ey1 = y2; ez1 = z2; enx = dx; eny = dy; enz = dz;
            }
        }
        float ed = (float) Math.sqrt(eb);
        // the segment runs through the hull or lies flat on a face: clip it against that face
        float fnx = s.wn[bf * 3], fny = s.wn[bf * 3 + 1], fnz = s.wn[bf * 3 + 2];
        float t0 = -1f, t1 = 1f;
        int[] fc = h.faces[bf];
        for (int k = 0; k < fc.length && t0 <= t1; k++) {
            int a = fc[k] * 3, b = fc[(k + 1) % fc.length] * 3;
            float ex = s.wv[b] - s.wv[a], ey = s.wv[b + 1] - s.wv[a + 1], ez = s.wv[b + 2] - s.wv[a + 2];
            float sx = ey * fnz - ez * fny, sy = ez * fnx - ex * fnz, sz = ex * fny - ey * fnx;
            float d0 = (cap.cx - s.wv[a]) * sx + (cap.cy - s.wv[a + 1]) * sy + (cap.cz - s.wv[a + 2]) * sz, dd = ux * sx + uy * sy + uz * sz;
            if (Math.abs(dd) < 1e-9f) { if (d0 > 0f) t0 = 2f; }
            else { float t = -d0 / dd; if (dd > 0f) t1 = Math.min(t1, t); else t0 = Math.max(t0, t); }
        }
        boolean clipped = t0 <= t1;
        int v0 = fc[0] * 3;
        float base = (cap.cx - s.wv[v0]) * fnx + (cap.cy - s.wv[v0 + 1]) * fny + (cap.cz - s.wv[v0 + 2]) * fnz, sl = ux * fnx + uy * fny + uz * fnz;
        float dA = base + sl * t0, dB = base + sl * t1;
        boolean faceBest = clipped && Math.min(dA, dB) <= ed + 0.002f;
        if (faceBest) {
            if (flip) { c.nx = fnx; c.ny = fny; c.nz = fnz; } else { c.nx = -fnx; c.ny = -fny; c.nz = -fnz; }
            for (int k = 0; k < 2; k++) {
                float t = k == 0 ? t0 : t1, d = k == 0 ? dA : dB, sep = d - r;
                if (sep > margin) continue;
                if (k == 1 && c.n == 1 && (t1 - t0) * cap.h < 0.01f) continue;
                float x = cap.cx + ux * t, y = cap.cy + uy * t, z = cap.cz + uz * t, q = r + sep * 0.5f;
                c.add(x - fnx * q, y - fny * q, z - fnz * q, sep);
            }
            return;
        }
        if (ed - r > margin) return;
        float k = 1f / Math.max(ed, 1e-6f);
        qnx = enx * k; qny = eny * k; qnz = enz * k; qx = ex1; qy = ey1; qz = ez1;
        setN(c, flip);
        put(c, ed - r);
        // the ends of the capsule may touch too (it lies across an edge with one end on the top)
        for (int e = -1; e <= 1; e += 2) {
            pointHull(s, cap.cx + ux * e, cap.cy + uy * e, cap.cz + uz * e);
            if (qd - r > margin * 0.5f) continue;
            float al = qnx * c.nx + qny * c.ny + qnz * c.nz;
            if ((flip ? al : -al) < 0.9f) continue;
            float gx = qx - ex1, gy = qy - ey1, gz = qz - ez1;
            if (gx * gx + gy * gy + gz * gz < 0.0009f) continue;
            put(c, qd - r);
        }
    }
    /** The hull's direction (hull to capsule) as contact normal. flip: the hull is shape a. */
    private void setN(Contact c, boolean flip) { if (flip) { c.nx = qnx; c.ny = qny; c.nz = qnz; } else { c.nx = -qnx; c.ny = -qny; c.nz = -qnz; } }
    private void put(Contact c, float sep) { c.add(qx + qnx * sep * 0.5f, qy + qny * sep * 0.5f, qz + qnz * sep * 0.5f, sep); }

    // --------------------------------------------------------------------------- hull - hull ----

    private int faceQuery(Shape a, Shape b, float margin) {
        Hull h = a.hull;
        float best = -1e30f; int bf = -1;
        float[] w = b.wv;
        for (int f = 0; f < h.nf; f++) {
            float nx = a.wn[f * 3], ny = a.wn[f * 3 + 1], nz = a.wn[f * 3 + 2];
            int v0 = h.faces[f][0] * 3;
            float d0 = a.wv[v0] * nx + a.wv[v0 + 1] * ny + a.wv[v0 + 2] * nz, m = 1e30f;
            for (int i = 0; i < w.length; i += 3) { float d = w[i] * nx + w[i + 1] * ny + w[i + 2] * nz; if (d < m) m = d; }
            m -= d0;
            if (m > best) { best = m; bf = f; if (m > margin) break; }
        }
        bsep = best;
        return bf;
    }

    private void hullHull(Contact c, Shape a, Shape b, float margin) {
        int fa = faceQuery(a, b, margin); float sa = bsep;
        if (sa > margin) return;
        int fb = faceQuery(b, a, margin); float sb = bsep;
        if (sb > margin) return;
        float es = -1e30f, ex = 0, ey = 0, ez = 0; int ea = -1, eb = -1;
        float ox = b.cx - a.cx, oy = b.cy - a.cy, oz = b.cz - a.cz;
        for (int i = 0; i < a.hull.nd; i++) for (int j = 0; j < b.hull.nd; j++) {
            float ux = a.wd[i * 3], uy = a.wd[i * 3 + 1], uz = a.wd[i * 3 + 2], wx = b.wd[j * 3], wy = b.wd[j * 3 + 1], wz = b.wd[j * 3 + 2];
            float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx, l = nx * nx + ny * ny + nz * nz;
            if (l < 0.0025f) continue;
            l = 1f / (float) Math.sqrt(l); nx *= l; ny *= l; nz *= l;
            if (nx * ox + ny * oy + nz * oz < 0f) { nx = -nx; ny = -ny; nz = -nz; }
            float mx = -1e30f, mn = 1e30f;
            float[] w = a.wv;
            for (int k = 0; k < w.length; k += 3) { float d = w[k] * nx + w[k + 1] * ny + w[k + 2] * nz; if (d > mx) mx = d; }
            w = b.wv;
            for (int k = 0; k < w.length; k += 3) { float d = w[k] * nx + w[k + 1] * ny + w[k + 2] * nz; if (d < mn) mn = d; }
            float s = mn - mx;
            if (s > margin) return;
            if (s > es) { es = s; ex = nx; ey = ny; ez = nz; ea = i; eb = j; }
        }
        float fs = Math.max(sa, sb);
        if (ea >= 0 && es > fs + 0.004f && es > 0.95f * fs) {
            edgeEdge(c, a, b, ea, eb, ex, ey, ez, es, margin);
            if (c.n > 0) return;
        }
        // prefer keeping a's face when both are as good: steadier contacts
        boolean useB = sb > sa + 0.002f;
        if (useB) clip(c, b, a, fb, margin, true); else clip(c, a, b, fa, margin, false);
    }

    private void edgeEdge(Contact c, Shape a, Shape b, int da, int db, float nx, float ny, float nz, float sep, float margin) {
        int e1 = support(a, da, nx, ny, nz), e2 = support(b, db, -nx, -ny, -nz);
        if (e1 < 0 || e2 < 0) return;
        int p = a.hull.edges[e1 * 2] * 3, q = a.hull.edges[e1 * 2 + 1] * 3, r = b.hull.edges[e2 * 2] * 3, s = b.hull.edges[e2 * 2 + 1] * 3;
        float[] v = a.wv, w = b.wv;
        float mx = (v[p] + v[q]) * 0.5f, my = (v[p + 1] + v[q + 1]) * 0.5f, mz = (v[p + 2] + v[q + 2]) * 0.5f;
        float ux = (v[q] - v[p]) * 0.5f, uy = (v[q + 1] - v[p + 1]) * 0.5f, uz = (v[q + 2] - v[p + 2]) * 0.5f;
        float kx = (w[r] + w[s]) * 0.5f, ky = (w[r + 1] + w[s + 1]) * 0.5f, kz = (w[r + 2] + w[s + 2]) * 0.5f;
        float wx = (w[s] - w[r]) * 0.5f, wy = (w[s + 1] - w[r + 1]) * 0.5f, wz = (w[s + 2] - w[r + 2]) * 0.5f;
        segSeg(mx, my, mz, ux, uy, uz, kx, ky, kz, wx, wy, wz);
        c.nx = nx; c.ny = ny; c.nz = nz;
        c.add((mx + ux * s1 + kx + wx * s2) * 0.5f, (my + uy * s1 + ky + wy * s2) * 0.5f, (mz + uz * s1 + kz + wz * s2) * 0.5f, sep);
    }
    /** The edge of s with direction d that is furthest along n. */
    private int support(Shape s, int d, float nx, float ny, float nz) {
        Hull h = s.hull;
        float best = -1e30f; int be = -1;
        float dx = s.wd[d * 3], dy = s.wd[d * 3 + 1], dz = s.wd[d * 3 + 2];
        for (int e = 0; e < h.ne; e++) {
            int a = h.edges[e * 2] * 3, b = h.edges[e * 2 + 1] * 3;
            float ex = s.wv[b] - s.wv[a], ey = s.wv[b + 1] - s.wv[a + 1], ez = s.wv[b + 2] - s.wv[a + 2];
            float k = ex * dx + ey * dy + ez * dz;
            if (k * k < 0.99f * (ex * ex + ey * ey + ez * ez)) continue;
            float m = (s.wv[a] + s.wv[b]) * nx + (s.wv[a + 1] + s.wv[b + 1]) * ny + (s.wv[a + 2] + s.wv[b + 2]) * nz;
            if (m > best) { best = m; be = e; }
        }
        return be;
    }

    /** Face contact: the most opposed face of inc clipped by the sides of ref's face. */
    private void clip(Contact c, Shape ref, Shape inc, int rf, float margin, boolean flip) {
        float nx = ref.wn[rf * 3], ny = ref.wn[rf * 3 + 1], nz = ref.wn[rf * 3 + 2];
        Hull hi = inc.hull;
        float mn = 1e30f; int f2 = 0;
        for (int f = 0; f < hi.nf; f++) { float d = inc.wn[f * 3] * nx + inc.wn[f * 3 + 1] * ny + inc.wn[f * 3 + 2] * nz; if (d < mn) { mn = d; f2 = f; } }
        int[] fc = hi.faces[f2];
        float[] in = poly, out = poly2;
        int n = fc.length;
        for (int i = 0; i < n; i++) { int v = fc[i] * 3; in[i * 3] = inc.wv[v]; in[i * 3 + 1] = inc.wv[v + 1]; in[i * 3 + 2] = inc.wv[v + 2]; }
        int[] rc = ref.hull.faces[rf];
        for (int k = 0; k < rc.length && n > 0; k++) {
            int a = rc[k] * 3, b = rc[(k + 1) % rc.length] * 3;
            float ex = ref.wv[b] - ref.wv[a], ey = ref.wv[b + 1] - ref.wv[a + 1], ez = ref.wv[b + 2] - ref.wv[a + 2];
            float sx = ey * nz - ez * ny, sy = ez * nx - ex * nz, sz = ex * ny - ey * nx;
            float off = ref.wv[a] * sx + ref.wv[a + 1] * sy + ref.wv[a + 2] * sz;
            int m = 0;
            float px = in[(n - 1) * 3], py = in[(n - 1) * 3 + 1], pz = in[(n - 1) * 3 + 2], pdist = px * sx + py * sy + pz * sz - off;
            for (int i = 0; i < n; i++) {
                float x = in[i * 3], y = in[i * 3 + 1], z = in[i * 3 + 2], d = x * sx + y * sy + z * sz - off;
                if (d <= 0f) {
                    if (pdist > 0f) { float t = pdist / (pdist - d); out[m * 3] = px + (x - px) * t; out[m * 3 + 1] = py + (y - py) * t; out[m * 3 + 2] = pz + (z - pz) * t; m++; }
                    out[m * 3] = x; out[m * 3 + 1] = y; out[m * 3 + 2] = z; m++;
                } else if (pdist <= 0f) { float t = pdist / (pdist - d); out[m * 3] = px + (x - px) * t; out[m * 3 + 1] = py + (y - py) * t; out[m * 3 + 2] = pz + (z - pz) * t; m++; }
                px = x; py = y; pz = z; pdist = d;
                if (m > 60) break;
            }
            float[] t = in; in = out; out = t;
            n = m;
        }
        if (n == 0) return;
        int v0 = rc[0] * 3;
        float off = ref.wv[v0] * nx + ref.wv[v0 + 1] * ny + ref.wv[v0 + 2] * nz;
        int m = 0;
        for (int i = 0; i < n; i++) {
            float d = in[i * 3] * nx + in[i * 3 + 1] * ny + in[i * 3 + 2] * nz - off;
            if (d > margin) continue;
            in[m * 3] = in[i * 3]; in[m * 3 + 1] = in[i * 3 + 1]; in[m * 3 + 2] = in[i * 3 + 2]; pd[m] = d; m++;
        }
        if (m == 0) return;
        if (flip) { c.nx = -nx; c.ny = -ny; c.nz = -nz; } else { c.nx = nx; c.ny = ny; c.nz = nz; }
        if (m <= 4) { for (int i = 0; i < m; i++) keep(c, in, i, nx, ny, nz); return; }
        // the deepest, the furthest from it, and the two that open the widest area on both sides
        int i0 = 0;
        for (int i = 1; i < m; i++) if (pd[i] < pd[i0]) i0 = i;
        int i1 = far(in, m, i0);
        float ax = in[i1 * 3] - in[i0 * 3], ay = in[i1 * 3 + 1] - in[i0 * 3 + 1], az = in[i1 * 3 + 2] - in[i0 * 3 + 2];
        float sx = ay * nz - az * ny, sy = az * nx - ax * nz, sz = ax * ny - ay * nx, hi2 = 1e-6f, lo2 = -1e-6f;
        int i2 = -1, i3 = -1;
        for (int i = 0; i < m; i++) {
            float d = (in[i * 3] - in[i0 * 3]) * sx + (in[i * 3 + 1] - in[i0 * 3 + 1]) * sy + (in[i * 3 + 2] - in[i0 * 3 + 2]) * sz;
            if (d > hi2) { hi2 = d; i2 = i; } else if (d < lo2) { lo2 = d; i3 = i; }
        }
        keep(c, in, i0, nx, ny, nz);
        if (i1 != i0) keep(c, in, i1, nx, ny, nz);
        if (i2 >= 0) keep(c, in, i2, nx, ny, nz);
        if (i3 >= 0) keep(c, in, i3, nx, ny, nz);
    }
    private static int far(float[] p, int n, int from) {
        float b = -1f; int bi = from;
        for (int i = 0; i < n; i++) {
            float x = p[i * 3] - p[from * 3], y = p[i * 3 + 1] - p[from * 3 + 1], z = p[i * 3 + 2] - p[from * 3 + 2], d = x * x + y * y + z * z;
            if (d > b) { b = d; bi = i; }
        }
        return bi;
    }
    private void keep(Contact c, float[] p, int i, float nx, float ny, float nz) {
        float h = pd[i] * 0.5f;
        c.add(p[i * 3] - nx * h, p[i * 3 + 1] - ny * h, p[i * 3 + 2] - nz * h, pd[i]);
    }
}
