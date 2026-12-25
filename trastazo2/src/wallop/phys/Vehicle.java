package wallop.phys;

import wallop.math.V;

/** Car on four ray wheels: suspension, engine, brakes, steering and tyre grip as impulses on the chassis. */
public final class Vehicle {
    public final Body body;
    public final int n;
    public final V[] at;                    // hub position in the body
    public final float[] comp, spin, contact;
    public final boolean[] ground;
    /** Wheels that have come off. */
    public final boolean[] falta;
    public final float radius;
    public float rest = 0.32f, hz = 2.1f, damp = 0.55f, grip = 1.7f, power = 12.5f, brake = 14f, topSpeed = 30f, maxSteer = 0.55f;
    public float throttle, steer, steerNow;
    public boolean handbrake;
    /** How much the tyres slide sideways, for smoke and squeal. */
    public float slide;
    public int onGround;
    private final V p = new V(), up = new V(), fw = new V(), sd = new V(), v = new V();

    public Vehicle(Body b, float radius, V[] hubs) {
        body = b; this.radius = radius; at = hubs; n = hubs.length;
        comp = new float[n]; spin = new float[n]; contact = new float[n]; ground = new boolean[n]; falta = new boolean[n];
    }
    public float forwardSpeed() { body.dir(0, 0, -1, fw); return fw.x * body.vx + fw.y * body.vy + fw.z * body.vz; }

    void step(World w, float dt) {
        Body b = body;
        if (b.asleep) { if (Math.abs(throttle) > 0.01f) b.wake(); else return; }
        float fwd = forwardSpeed();
        float lim = maxSteer / (1f + Math.abs(fwd) * 0.055f);
        steerNow += (steer * lim - steerNow) * V.damp(9f, dt);
        slide = 0f; onGround = 0;
        b.dir(0, 1, 0, up);
        float share = b.mass / n;
        for (int i = 0; i < n; i++) {
            if (falta[i]) { ground[i] = false; comp[i] = 0; continue; }
            b.toWorld(at[i].x, at[i].y, at[i].z, p);
            World.Hit h = w.ray(p.x, p.y, p.z, -up.x, -up.y, -up.z, rest + radius, -1, b.user);
            ground[i] = h != null && h.nx * up.x + h.ny * up.y + h.nz * up.z > 0.3f;
            if (!ground[i]) { comp[i] += (0f - comp[i]) * V.damp(10f, dt); contact[i] = rest; spin[i] += (throttle * topSpeed / radius - spin[i]) * V.damp(2f, dt); continue; }
            onGround++;
            float c = rest + radius - h.t;
            contact[i] = rest - c;
            comp[i] = c;
            b.velAt(h.x, h.y, h.z, v);
            if (h.body.invM > 0f || h.body.type == Body.KINEMATIC) { V o = new V(); h.body.velAt(h.x, h.y, h.z, o); v.sub(o); }
            float vu = v.x * h.nx + v.y * h.ny + v.z * h.nz;
            float om = 6.2831855f * hz, k = share * om * om, d = 2f * damp * share * om;
            float f = Math.max(0f, k * c - d * vu) + (c > rest * 0.9f ? (c - rest * 0.9f) * k * 6f : 0f);
            float jn = Math.min(f * dt, share * 14f);
            b.impulseAt(h.nx * jn, h.ny * jn, h.nz * jn, h.x, h.y, h.z);
            // tyre directions on the ground
            boolean front = at[i].z < 0f;
            float sa = front ? steerNow : 0f, cs = (float) Math.cos(sa), sn = (float) Math.sin(sa);
            b.dir(-sn, 0f, -cs, fw);
            float dn = fw.x * h.nx + fw.y * h.ny + fw.z * h.nz;
            fw.add(-h.nx * dn, -h.ny * dn, -h.nz * dn).norm();
            sd.cross(fw, new V(h.nx, h.ny, h.nz)).norm();
            float vf = v.dot(fw), vs = v.dot(sd);
            float maxJ = grip * jn * (handbrake && !front ? 0.45f : 1f);
            float js = -vs * share * 0.5f;
            float want = 0f;
            if (handbrake && !front) want = -vf * share * 0.6f;
            else if (Math.abs(throttle) > 0.01f) {
                boolean braking = throttle * vf < -0.5f;
                float a = braking ? brake : power * Math.max(0f, 1f - Math.abs(vf) / (throttle < 0f ? topSpeed * 0.4f : topSpeed));
                want = throttle * a * share * dt;
            } else want = -vf * share * 0.012f - Math.signum(vf) * Math.min(Math.abs(vf) * share * 0.2f, share * 0.6f * dt);
            float l = (float) Math.sqrt(js * js + want * want);
            if (l > maxJ) { slide = Math.max(slide, Math.min(1f, (l - maxJ) / (share * 0.4f))); float q = maxJ / l; js *= q; want *= q; }
            // applied near the height of the centre of mass: it leans in the bends but does not roll over
            float lift = ((b.px - h.x) * up.x + (b.py - h.y) * up.y + (b.pz - h.z) * up.z) * 0.8f;
            float ux = up.x * lift, uy = up.y * lift, uz = up.z * lift;
            b.impulseAt(sd.x * js + fw.x * want, sd.y * js + fw.y * want, sd.z * js + fw.z * want, h.x + ux, h.y + uy, h.z + uz);
            if (h.body.dynamic()) h.body.impulseAt(-h.nx * jn * 0.5f, -h.ny * jn * 0.5f, -h.nz * jn * 0.5f, h.x, h.y, h.z);
            spin[i] = handbrake && !front ? 0f : vf / radius;
        }
    }
}
