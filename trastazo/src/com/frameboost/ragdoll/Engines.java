package com.frameboost.ragdoll;

/** The game's own engines and their versions (shown on the title screen and in the reports). */
final class Engines {
    private Engines() { }

    static final String PHYSICS = "TrastazoPhys 3.1";
    static final String GRAPHICS = "Prism 6.1";
    static final String DESTRUCTION = "Shatter 2";
    static final String GORE = "VisceraBG 2";
    static final String AI = "CortexIA 3.5";
    static final String CONSCIOUS = "Sentience 2.5";

    static final String[] ALL = {PHYSICS, GRAPHICS, DESTRUCTION, GORE, AI, CONSCIOUS};

    static String line() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < ALL.length; i++) { if (i > 0) b.append(" · "); b.append(ALL[i]); }
        return b.toString();
    }
}
