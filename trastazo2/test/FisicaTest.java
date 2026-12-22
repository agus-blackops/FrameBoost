import wallop.math.*;
import wallop.phys.*;
import java.util.*;

/** Wallop physics: rest, stacks, rolling, joints, fast bodies, sleep and speed. */
public class FisicaTest {
    static int fails;
    static void check(String n, boolean ok, String extra) { System.out.println((ok ? "PASS " : "FAIL ") + n + "  " + extra); if (!ok) fails++; }
    static World world() { World w = new World(); w.add(new Body(Body.STATIC).add(Shape.box(60, 1, 60)).at(0, -1, 0).build()); return w; }
    static Body box(World w, float hx, float hy, float hz, float x, float y, float z) { return w.add(new Body().add(Shape.box(hx, hy, hz)).at(x, y, z).build()); }
    static void run(World w, int n) { for (int i = 0; i < n; i++) w.step(1f / 60f); }
    static String f(float... v) { StringBuilder s = new StringBuilder(); for (float x : v) s.append(String.format(Locale.US, "%.3f ", x)); return s.toString(); }

    public static void main(String[] a) {
        World w = world();
        Body b = box(w, .5f, .5f, .5f, 0, 3, 0);
        run(w, 180);
        check("a box comes to rest on the floor", Math.abs(b.py - .5f) < .02f && b.asleep, f(b.py, b.speed()));

        w = world();
        Body[] st = new Body[10];
        for (int i = 0; i < 10; i++) st[i] = box(w, .5f, .5f, .5f, (i % 2) * .03f, .5f + i * 1.0f, 0);
        run(w, 600);
        check("a tower of ten stands", Math.abs(st[9].py - 9.5f) < .12f && Math.abs(st[9].px) < .1f, f(st[9].px, st[9].py, st[9].pz) + st[9].asleep);

        w = world();
        for (int r = 0; r < 12; r++) for (int i = 0; i < 12 - r; i++) box(w, .3f, .2f, .2f, (i - (12 - r) * .5f) * .64f, .2f + r * .4f, 0);
        Body top = w.bodies.get(w.bodies.size() - 1);
        run(w, 400);
        check("a brick pyramid stands and sleeps", Math.abs(top.py - 4.6f) < .1f && top.asleep, f(top.py) + top.asleep);

        w = world();
        Body cyl = w.add(new Body().add(Shape.hull(Hull.prism(12, .4f, .4f, .6f))).at(0, 1.2f, 0).build());
        Body roll = w.add(new Body().add(Shape.hull(Hull.prism(12, .4f, .4f, .6f))).at(3, 1.2f, 0).turn(new Q().axis(0, 0, 1, 1.5707f)).build());
        roll.setVel(0, 0, -4); 
        run(w, 60); float rz = roll.pz;
        run(w, 240);
        check("a barrel stands", Math.abs(cyl.py - .6f) < .02f && cyl.R1() > .99f, f(cyl.py, cyl.R1()));
        check("a barrel on its side rolls", rz < -2.4f, f(rz, roll.py));

        w = world();
        Body cap = w.add(new Body().add(Shape.capsule(.2f, .5f)).at(0, 1f, 0).turn(new Q().axis(0, 0, 1, 1.4f)).build());
        Body ped = w.add(new Body(Body.STATIC).add(Shape.box(.3f, .5f, 1)).at(5, .5f, 0).build());
        Body cap2 = w.add(new Body().add(Shape.capsule(.15f, .6f)).at(5, 1.6f, 0).turn(new Q().axis(0, 0, 1, 1.5707f)).build());
        run(w, 300);
        check("a capsule lies on the floor", Math.abs(cap.py - .2f) < .02f, f(cap.py) + cap.asleep);
        check("a capsule balances across a wall top", Math.abs(cap2.py - 1.15f) < .03f, f(cap2.px, cap2.py) + cap2.asleep);

        w = world();
        w.add(new Body(Body.STATIC).add(Shape.box(.05f, 3, 3)).at(5, 3, 0).build());
        Body bul = w.add(new Body().add(Shape.sphere(.08f)).at(0, 2, 0).build());
        bul.setVel(70, 0, 0);
        run(w, 30);
        check("a fast ball does not cross a thin wall", bul.px < 5f, f(bul.px));

        // chain of capsules hanging from a point
        w = world();
        Body prev = null; ArrayList<Body> ch = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Shape s = Shape.capsule(.08f, .2f); s.group = 7;
            Body c = w.add(new Body().add(s).at(i * .5f + .25f, 6, 0).turn(new Q().axis(0, 0, 1, 1.5707f)).build());
            w.add(prev == null ? Joint.hinge(null, c, new V(0, 6, 0), new V(0, 0, 1), 1, -1) : Joint.ball(prev, c, new V(i * .5f, 6, 0), new V(1, 0, 0), new V(1, 0, 0), 1.2f, .5f));
            prev = c; ch.add(c);
        }
        float worst = 0;
        for (int i = 0; i < 400; i++) { w.step(1 / 60f); for (Joint j : w.joints) if (j.a != null) { V p = j.a.toWorld(j.la.x, j.la.y, j.la.z, new V()), q = j.b.toWorld(j.lb.x, j.lb.y, j.lb.z, new V()); worst = Math.max(worst, p.dist(q)); } }
        Body last = ch.get(7);
        check("a hanging chain stays together", worst < .06f && last.py < 5f, f(worst, last.px, last.py));

        // elbow: hinge with a range, falling on the floor
        w = world();
        Body u = w.add(new Body().add(g(Shape.capsule(.07f, .15f))).at(0, 3, 0).build()), l = w.add(new Body().add(g(Shape.capsule(.06f, .15f))).at(0, 2.6f, 0).build());
        Joint el = w.add(Joint.hinge(u, l, new V(0, 2.8f, 0), new V(1, 0, 0), 0f, 2.4f));
        u.spin(3, 1, 0); float lo = 9, hi = -9;
        for (int i = 0; i < 300; i++) { w.step(1 / 60f); float an = angle(el); lo = Math.min(lo, an); hi = Math.max(hi, an); }
        check("an elbow keeps its range", lo > -.15f && hi < 2.55f, f(lo, hi));

        // muscle
        w = world();
        Body base = w.add(new Body(Body.STATIC).add(g(Shape.box(.1f, .1f, .1f))).at(0, 3, 0).build());
        Body arm = w.add(new Body().add(g(Shape.capsule(.06f, .25f))).at(0, 2.7f, 0).build(3f));
        Joint m = w.add(Joint.ball(base, arm, new V(0, 3, 0), new V(0, -1, 0), new V(0, -1, 0), 2f, 1f).muscle(6, 1, 60));
        m.want.axis(1, 0, 0, 1.2f);
        run(w, 200);
        Q qa = arm.rot(new Q()); float an = 2 * (float) Math.asin(qa.x);
        check("a muscle holds an arm up", Math.abs(an - 1.2f) < .25f, f(an));

        // breakable weld
        w = world();
        Body p1 = w.add(new Body(Body.STATIC).add(g(Shape.box(.2f, .2f, .2f))).at(0, 5, 0).build()), p2 = w.add(new Body().add(g(Shape.box(.8f, .05f, .2f))).at(1f, 5, 0).build(5f));
        Joint wd = w.add(Joint.weld(p1, p2, new V(.2f, 5, 0)));
        run(w, 100); float sag = p2.py;
        wd.breakForce = 200; Body hv = box(w, .3f, .3f, .3f, 1.5f, 8, 0); run(w, 90);
        check("a weld holds a shelf and snaps under a blow", sag > 4.9f && wd.broken && p2.py < 2f, f(sag, p2.py) + wd.broken);

        // slope and friction
        w = world();
        w.add(new Body(Body.STATIC).add(Shape.box(4, .2f, 2)).at(0, 2, 0).turn(new Q().axis(0, 0, 1, .4f)).build());
        Body s1 = w.add(new Body().add(Shape.box(.3f, .3f, .3f).mat(.8f, 0, 500)).at(0, 2.7f, 0).turn(new Q().axis(0, 0, 1, .4f)).build());
        Body s2 = w.add(new Body().add(Shape.box(.3f, .3f, .3f).mat(.02f, 0, 500)).at(0, 2.7f, 1.2f).turn(new Q().axis(0, 0, 1, .4f)).build());
        run(w, 120);
        check("friction holds on a slope, ice slides", Math.abs(s1.px) < .25f && s2.px < -1.5f, f(s1.px, s2.px));

        // car
        w = world();
        Body car = new Body().add(Shape.box(.85f, .3f, 1.9f).mat(.4f, .1f, 200)).at(0, 1.2f, 0); car.user = car; car.build(900); w.add(car);
        Vehicle ve = new Vehicle(car, .36f, new V[]{new V(-.8f, -.1f, -1.25f), new V(.8f, -.1f, -1.25f), new V(-.8f, -.1f, 1.25f), new V(.8f, -.1f, 1.25f)});
        w.vehicles.add(ve);
        run(w, 60); float hgt = car.py; ve.throttle = 1; run(w, 180); float sp = ve.forwardSpeed(); ve.steer = 1; run(w, 60);
        check("a car stands, accelerates and turns upright", hgt > .4f && sp > 8 && car.R1() > .8f && Math.abs(car.rot(new Q()).yaw()) > .4f, f(hgt, sp, car.R1(), car.rot(new Q()).yaw()));

        // speed: 400 boxes thrown in a heap
        w = world(); Random r = new Random(4);
        for (int i = 0; i < 400; i++) box(w, .2f + r.nextFloat() * .3f, .2f + r.nextFloat() * .2f, .2f + r.nextFloat() * .3f, r.nextFloat() * 6 - 3, 2 + i * .08f, r.nextFloat() * 6 - 3);
        long t0 = System.nanoTime(); double max = 0;
        for (int i = 0; i < 400; i++) { long t = System.nanoTime(); w.step(1 / 60f); if (i > 60) max = Math.max(max, (System.nanoTime() - t) / 1e6); }
        double ms = (System.nanoTime() - t0) / 1e6 / 400;
        float low = 9, sl = 0; for (Body q : w.bodies) if (q.dynamic()) { low = Math.min(low, q.py); if (q.asleep) sl++; }
        check("400 boxes in a heap", low > .1f && ms < 14, String.format("%.2f ms media, %.1f peor, contactos %d, dormidas %.0f, min y %.2f", ms, max, w.nContacts, sl, low));
        run(w, 400); sl = 0; for (Body q : w.bodies) if (q.dynamic() && q.asleep) sl++;
        check("the heap falls asleep", sl > 390, f(sl));
        System.out.println(fails == 0 ? "FISICA ALL PASS" : "FISICA FAILURES " + fails);
    }
    static Shape g(Shape s) { s.group = 5; return s; }
    static float angle(Joint j) { Q q = new Q().mul(new Q().conj(j.a.rot(new Q())), j.b.rot(new Q())); return 2 * (float) Math.atan2(q.x, q.w); }
}
