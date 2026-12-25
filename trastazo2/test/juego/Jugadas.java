package juego;

/** How the robot plays each scene. */
public final class Jugadas {
    private static int tiro;
    public static void juega(String id, Robot r, int n) {
        switch (id) {
            case "oe1": if (n == 1) r.traza = .15f; r.ir(-9.2f, 8, .4f, 4); if (n == 0) { r.trastazo(9, 8); } else { r.ir(-7.5f, 8, .3f, 3); r.salto(-4.0f, 8); } r.vuela(false, 3); break;
            case "oe2": r.pelea(5, 70); for (int i = 0; i < 14; i++) r.rompe(i % 3 == 2 ? "mesa" : (n == 1 ? "botella" : "silla"), 6); break;
            case "oe3": for (int i = 0; i < 2; i++) if (r.coge("dinamita")) { Cosa d = r.cosa("deposito"); if (d == null) { Cosa q = r.cosa("rojo"); if (q != null) { r.ir(q.b.px, q.b.pz, 5, 6); r.lanza(q.b.px, q.b.pz); r.espera(5); } break; } if (tiro == 0) r.ir(-7.5f, 21.5f, .5f, 5); else { float x = r.yo().pos.x - d.b.px, z = r.yo().pos.z - d.b.pz, l = (float) Math.hypot(x, z), D = 2.5f + tiro % 6; r.ir(d.b.px + x / l * D, d.b.pz + z / l * D, .4f, 6); } tiro++; r.lanza(d.b.px, d.b.pz); r.espera(5); r.pie(); } r.pie(); if (r.coge("dinamita")) { Cosa q = r.cosa("rojo"); if (q != null) r.lanza(q.b.px, q.b.pz); r.espera(5); } break;
            case "oe4": if (n == 1) { r.ir(-6, -24, .6f, 8); r.andamio(-3.9f, 0, -27.0f, 0, 5, 1.5f); r.ir(-1.6f, -30, .4f, 4); r.espera(.5f); } else if (r.usa("canon")) { r.canon(0, -30, n == 0 ? .524f : .054f); r.vuela(false, 5); } break;
            case "ne1": if (n == 1) r.traza = .25f; if (r.usa("coche")) { r.atras(1.6f); r.conduce(0, 6, 4, 9); r.conduce(0, -16, 2, 6); r.conduce(0, -40, 3, 6); r.espera(1); } break;
            case "ne2": if (r.andamio(-9.6f, .18f, 14.4f, 1.5708f, 5, 1.6f)) { r.sube(-13, 14.4f, 11.9f, 5); r.ir(-14, 11.5f, .8f, 6); r.espera(.5f); r.ir(-11.5f, 8.5f, .5f, 6); for (int i = 0; i < 4; i++) { r.ir(-9 + i * 3, 8.5f, .5f, 3); r.pulsa(wallop.Entrada.K_TRAS); r.espera(2); r.pie(); if (r.yo().pos.y < 8) break; } } for (int i = 0; i < 6; i++) r.rompe("cristal", 12); break;
            case "ne3": if (r.usa("coche")) { r.conduce(.8f, 4, 3, 7); r.conduce(-1, -8, 3, 4); if (n == 0) r.pulsa(wallop.Entrada.K_TRAS); else { r.conduce(0, -21, 1.5f, 4); r.pulsa(wallop.Entrada.K_TRAS); } r.vuela(false, 4); r.espera(1); for (int i = 0; i < 3; i++) { r.pie(); r.trastazo(-10, r.yo().pos.z); r.espera(1); } } break;
            case "ne4": case "lu3": case "pi2": r.pelea(id.equals("ne4") ? 7 : 8, 85); if (id.equals("ne4")) for (int i = 0; i < 4; i++) r.revienta(i % 2 == 0 ? "bombona" : "rojo", i % 2 == 0 ? "rojo" : "bombona"); if (id.equals("lu3")) { for (int i = 0; i < 9; i++) r.rompe("cristal", 9); for (int i = 0; i < 5; i++) r.revienta(i % 2 == 0 ? "rojo" : "bombona", "bombona"); } if (id.equals("pi2")) { for (int i = 0; i < 3; i++) r.rompe("polvora", 9); for (int i = 0; i < 12; i++) r.rompe(i % 3 == 0 ? "barril" : (i % 3 == 1 ? "caja" : "baranda"), 7); } break;
            case "ca1": if (Boolean.getBoolean("traza")) r.traza = .15f; if (n == 0) { r.usa("canon"); r.canon(0, 22.3f, -.05f); r.vuela(true, 5); r.espera(2); } else { r.ir(0, 22, .5f, 6); r.trastazo(9, 22.3f); r.espera(3); } break;
            case "ca2": if (n != 1) r.pelea(3, 50); for (int i = 0; i < 24; i++) r.rompe(n == 1 || i % 3 == 0 ? "sandia" : (i % 3 == 1 ? "silla" : "mesa"), 6); break;
            case "ca3": if (n == 1) r.traza = .5f; for (int i = 0; i < 4; i++) r.revienta(i < 2 ? "dinamita" : "polvora", "polvora"); break;
            case "ca4": r.ir(0, -16, .6f, 5); r.ir(0, -24.6f, .8f, 7); r.ir(-10.6f, -25.6f, .5f, 8); r.ir(-10.6f, -30.5f, .5f, 6); r.ir(0, -30.2f, .6f, 7); r.andamio(2.0f, 8.2f, -30.2f, 1.5708f, 4, 1.3f); r.sube(6, -31.6f, 17.2f, 8); r.ir(6, -32, .8f, 4); r.espera(.5f); r.ir(8, -26, .5f, 3); r.pulsa(wallop.Entrada.K_TRAS); r.vuela(true, 5); break;
            case "lu1": r.usa("canon"); r.canon(0, 0, -.1f); r.vuela(true, 12); r.espera(3); break;
            case "lu2": if (n == 1) r.traza = .5f; if (r.usa("rover")) { if (n == 2) { r.atropella(40); break; } r.conduce(0, 8, 2.5f, 9); r.conduce(-1, -4, 1.5f, 9); r.conduce(-1, -13, 2, 6); r.conduce(-1, -30, 3, 4); r.espera(3); r.pulsa(wallop.Entrada.K_TRAS); r.vuela(false, 6); } break;
            case "lu4": r.andamio(9.7f, 0, -26, 1.5708f, 6, 1.6f); r.sube(6, -26, 13.4f, 6); r.espera(.6f); r.ir(0, -22, .5f, 2); r.pulsa(wallop.Entrada.K_TRAS); r.vuela(true, 12); r.espera(2); r.pie(); r.pelea(99, 25); break;
            case "pi1": if (n == 0) { r.trastazo(-9, 4); r.vuela(true, 3); } else { r.ir(1.2f, 17.4f, .7f, 9); r.usa("canon"); r.canon(-20, 5, -.05f); r.vuela(true, 5); r.espera(2); } break;
            case "pi3": if (Boolean.getBoolean("traza")) r.traza = .4f; if (n == 1) { r.ir(-7.6f, 24, .5f, 8); r.rompe("cofre", 10); r.ir(12.5f, 34.5f, .6f, 9); r.rompe("cofre", 10); r.ir(14.2f, 28, .5f, 7); r.ir(16.8f, 28, .5f, 4); r.rompe("cofre", 12); break; } for (int i = 0; i < 4; i++) r.rompe("cofre", 14); for (int i = 0; i < 3; i++) r.revienta("dinamita", "polvora"); for (int i = 0; i < 3; i++) r.rompe("polvora", 12); break;
            case "ti1": r.cura(4, 75); for (int i = 0; i < 8; i++) r.rompe("lapida", 7); break;
            case "ti2": r.ir(18.3f, 4.5f, .5f, 6); r.trastazo(22, 2.0f); r.espera(1.4f); for (int i = 0; i < 11; i++) r.rompe("cristal", 8); for (int i = 0; i < 8; i++) r.rompe("calabaza", 7); break;
            case "ti3": if (n != 1) { r.espera(1.2f); if (r.coge("antidoto")) { r.junta(3, 9); r.espera(1); } r.cura(6, 70); for (int i = 0; i < 18; i++) r.rompe(i % 3 == 0 ? "mesa" : i % 3 == 1 ? "silla" : "estante", 6); } else { for (int i = 0; i < 3; i++) if (r.coge("antidoto")) { r.junta(3, 9); r.espera(1.4f); } r.cura(6, 70); } break;
            case "ti4": if (r.andamio(15.6f, 0, -20.9f, 0, 7, 1.5f)) { r.sube(15.6f, -18.6f, 14.4f, 6); r.espera(.5f); r.ir(15.6f, -16.0f, .5f, 3); r.trastazo(15.2f, -8); r.vuela(true, 5); r.espera(2); r.pie(); r.cura(99, 60); } break;
            case "ni1": if (Boolean.getBoolean("traza")) r.traza = .2f; if (n == 1) { r.ir(-3, -9.9f, .4f, 12); r.pulsa(wallop.Entrada.K_SALTO); r.ir(-3, 9, 2.0f, 3); } else { r.ir(-3, 8, 2.0f, 9); } r.espera(2.5f); break;
            case "ni2": r.pelea(7, 85); for (int i = 0; i < 7; i++) r.rompe("muneco", 9); r.pelea(99, 25); break;
            case "ni3": for (int i = 0; i < 4; i++) { if (r.coge("dinamita")) { r.ir(-13.4f, 8.5f, .6f, 5); r.lanza(i % 2 == 0 ? -18.5f : -21, i < 2 ? 6 : 11); r.espera(4); r.pie(); } } r.ir(-18, 7, .8f, 7); r.pulsa(wallop.Entrada.K_TRAS); r.espera(3); break;
            case "ni4": if (Boolean.getBoolean("traza")) r.traza = .25f; if (r.andamio(19.5f, 0, -41.6f, 0, 7, 1.5f)) { r.salto(22.9f, -41.6f); r.espera(.4f); if (r.coge("dinamita")) { r.lanza(24.5f, -40.2f); for (int i = 0; i < 9; i++) { r.espera(1); if (r.charla) System.out.println("   " + i + " presa " + Puente.presa(r.j.pl) + " bombas " + r.j.pl.esp.vale("explosiones") + " cuenta " + r.j.pl.esp.vale("alud") + " yo " + r.yo().pos.y + " " + r.yo().pos.z); } } r.pie(); } r.ir(18.5f, -8, 1.5f, 9); for (int i = 0; i < 3; i++) r.rompe("rojo", 12); r.pelea(99, 30); break;
            case "pi4": r.andamio(-.25f, 3.6f, -14.0f, 1.5708f, 6, 1.1f); r.sube(-2, -14, 16.2f, 6); r.espera(.6f); r.ir(5, -10, .5f, 2); r.pulsa(wallop.Entrada.K_TRAS); r.vuela(true, 6); r.espera(2); r.pie(); r.pelea(99, 25); break;
            default:
        }
    }
}
