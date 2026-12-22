package wallop.phys;

import java.util.ArrayList;

/** Convex polyhedron in local space: vertices, faces (counter-clockwise from outside), edges and mass properties. */
public final class Hull {
    public final float[] v;          // vertices, xyz
    public final int nv, nf, ne, nd;
    public final int[][] faces;
    public final float[] fn;         // face normals
    public final int[] edges;        // vertex pairs
    public final int[] edgeFace;     // the two faces of each edge
    public final float[] dirs;       // unique edge directions
    public float volume, radius;
    public final float[] inertia = new float[3];   // diagonal, for density 1
    /** Set for boxes: half sizes (0 = not a box). */
    public float hx, hy, hz;

    public Hull(float[] verts, int[][] f) {
        v = verts; nv = verts.length / 3; faces = f; nf = f.length;
        fn = new float[nf * 3];
        for (int i = 0; i < nf; i++) {
            int a = f[i][0] * 3, b = f[i][1] * 3, c = f[i][2] * 3;
            float ux = v[b] - v[a], uy = v[b + 1] - v[a + 1], uz = v[b + 2] - v[a + 2];
            float wx = v[c] - v[a], wy = v[c + 1] - v[a + 1], wz = v[c + 2] - v[a + 2];
            float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
            float l = 1f / (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            fn[i * 3] = nx * l; fn[i * 3 + 1] = ny * l; fn[i * 3 + 2] = nz * l;
        }
        ArrayList<int[]> es = new ArrayList<>();
        for (int i = 0; i < nf; i++) for (int k = 0; k < f[i].length; k++) {
            int a = f[i][k], b = f[i][(k + 1) % f[i].length];
            int[] found = null;
            for (int[] e : es) if (e[0] == b && e[1] == a) found = e;
            if (found != null) found[3] = i; else es.add(new int[]{a, b, i, i});
        }
        ne = es.size();
        edges = new int[ne * 2]; edgeFace = new int[ne * 2];
        ArrayList<float[]> ds = new ArrayList<>();
        for (int i = 0; i < ne; i++) {
            int[] e = es.get(i);
            edges[i * 2] = e[0]; edges[i * 2 + 1] = e[1]; edgeFace[i * 2] = e[2]; edgeFace[i * 2 + 1] = e[3];
            float dx = v[e[1] * 3] - v[e[0] * 3], dy = v[e[1] * 3 + 1] - v[e[0] * 3 + 1], dz = v[e[1] * 3 + 2] - v[e[0] * 3 + 2];
            float l = 1f / (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx *= l; dy *= l; dz *= l;
            boolean dup = false;
            for (float[] d : ds) if (Math.abs(d[0] * dx + d[1] * dy + d[2] * dz) > 0.9995f) { dup = true; break; }
            if (!dup) ds.add(new float[]{dx, dy, dz});
        }
        nd = ds.size();
        dirs = new float[nd * 3];
        for (int i = 0; i < nd; i++) System.arraycopy(ds.get(i), 0, dirs, i * 3, 3);
        for (int i = 0; i < nv; i++) radius = Math.max(radius, (float) Math.sqrt(v[i * 3] * v[i * 3] + v[i * 3 + 1] * v[i * 3 + 1] + v[i * 3 + 2] * v[i * 3 + 2]));
        mass();
    }

    /** Volume and diagonal inertia by adding signed tetrahedra (the products of inertia are ignored). */
    private void mass() {
        double vol = 0, xx = 0, yy = 0, zz = 0;
        for (int[] f : faces) for (int k = 1; k + 1 < f.length; k++) {
            int a = f[0] * 3, b = f[k] * 3, c = f[k + 1] * 3;
            double d = v[a] * (v[b + 1] * v[c + 2] - v[b + 2] * v[c + 1]) - v[a + 1] * (v[b] * v[c + 2] - v[b + 2] * v[c]) + v[a + 2] * (v[b] * v[c + 1] - v[b + 1] * v[c]);
            vol += d / 6.0;
            xx += d * quad(v[a], v[b], v[c]); yy += d * quad(v[a + 1], v[b + 1], v[c + 1]); zz += d * quad(v[a + 2], v[b + 2], v[c + 2]);
        }
        volume = (float) Math.abs(vol);
        double s = vol < 0 ? -1 : 1;
        inertia[0] = (float) ((yy + zz) * s); inertia[1] = (float) ((xx + zz) * s); inertia[2] = (float) ((xx + yy) * s);
    }
    private static double quad(double a, double b, double c) { return (a * a + b * b + c * c + a * b + b * c + c * a) / 60.0; }

    public static Hull box(float hx, float hy, float hz) {
        float[] v = {-hx, -hy, -hz, hx, -hy, -hz, hx, hy, -hz, -hx, hy, -hz, -hx, -hy, hz, hx, -hy, hz, hx, hy, hz, -hx, hy, hz};
        int[][] f = {{0, 3, 2, 1}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 7, 6, 2}, {0, 4, 7, 3}, {1, 2, 6, 5}};
        Hull h = new Hull(v, f);
        h.hx = hx; h.hy = hy; h.hz = hz;
        return h;
    }

    /** Upright prism (cylinder / cone frustum) with n sides, radius r0 at the bottom and r1 at the top, half height hy. */
    public static Hull prism(int n, float r0, float r1, float hy) {
        float[] v = new float[n * 6];
        for (int i = 0; i < n; i++) {
            double a = (i + 0.5) * Math.PI * 2 / n;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            v[i * 3] = c * r0; v[i * 3 + 1] = -hy; v[i * 3 + 2] = s * r0;
            v[(n + i) * 3] = c * r1; v[(n + i) * 3 + 1] = hy; v[(n + i) * 3 + 2] = s * r1;
        }
        int[][] f = new int[n + 2][];
        f[0] = new int[n]; f[1] = new int[n];
        for (int i = 0; i < n; i++) { f[0][i] = i; f[1][i] = n + n - 1 - i; f[2 + i] = new int[]{i, n + i, n + (i + 1) % n, (i + 1) % n}; }
        return new Hull(v, f);
    }

    /** Ramp: a box with its top slanted, high at -Z and touching the floor at +Z. */
    public static Hull wedge(float hx, float hy, float hz) {
        float[] v = {-hx, -hy, -hz, hx, -hy, -hz, hx, -hy, hz, -hx, -hy, hz, -hx, hy, -hz, hx, hy, -hz};
        int[][] f = {{0, 1, 2, 3}, {0, 4, 5, 1}, {4, 3, 2, 5}, {0, 3, 4}, {1, 5, 2}};
        return new Hull(v, f);
    }

    /** A flat convex polygon (x, y pairs, counter-clockwise) given a thickness along Z. */
    public static Hull slab(float[] poly, float hz) {
        int n = poly.length / 2;
        float[] v = new float[n * 6];
        for (int i = 0; i < n; i++) {
            v[i * 3] = poly[i * 2]; v[i * 3 + 1] = poly[i * 2 + 1]; v[i * 3 + 2] = hz;
            v[(n + i) * 3] = poly[i * 2]; v[(n + i) * 3 + 1] = poly[i * 2 + 1]; v[(n + i) * 3 + 2] = -hz;
        }
        int[][] f = new int[n + 2][];
        f[0] = new int[n]; f[1] = new int[n];
        for (int i = 0; i < n; i++) { f[0][i] = i; f[1][i] = n + n - 1 - i; f[2 + i] = new int[]{i, n + i, n + (i + 1) % n, (i + 1) % n}; }
        return new Hull(v, f);
    }
}
