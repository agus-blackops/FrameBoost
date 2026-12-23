package wallop.gfx;

/** Light, sky, haze and colour grading of a set. */
public final class Ambiente {
    public float sunYaw = 0.8f, sunPitch = 0.7f;
    public float[] sun = {3.6f, 3.1f, 2.45f}, zenith = {0.12f, 0.27f, 0.62f}, horizon = {0.42f, 0.50f, 0.58f}, ground = {0.20f, 0.16f, 0.12f};
    public float[] fog = {0.44f, 0.50f, 0.56f}; public float fogDensity = 0.004f, fogBase = 0f, fogFall = 0.05f, fogStart = 6f, fogSun = 0.10f;
    public float clouds = 0.5f, stars = 0f, disc = 18f, halo = 1f, cloudLight = 1f;
    /** Planet in the sky: direction and size (0 = the sun is drawn instead), and its colour. */
    public float[] planet = {0, 0, 0, 0}, planetColor = {0.05f, 0.18f, 0.55f};
    public float exposure = 0.62f, bloom = 0.06f, saturation = 1.05f, contrast = 1.06f, vignette = 0.30f, ao = 1f, rays = 0.5f;
    public float[] lift = {0f, 0f, 0f}, gain = {1f, 1f, 1f};
    /** Water: level (-1e9 = none) and colour with opacity. */
    public float water = -1e9f; public float[] waterColor = {0.03f, 0.20f, 0.24f, 0.82f};
    /** Height of the waves in metres, and how cloudy the water is (what a metre of it takes away). */
    public float olas = .13f, turbia = .30f;
    public boolean noche() { return sun[0] + sun[1] + sun[2] < 3.5f; }
    public Ambiente copia() {
        Ambiente o = new Ambiente(); o.sunYaw = sunYaw; o.sunPitch = sunPitch; o.sun = sun.clone(); o.zenith = zenith.clone(); o.horizon = horizon.clone(); o.ground = ground.clone(); o.fog = fog.clone(); o.fogDensity = fogDensity; o.fogBase = fogBase; o.fogFall = fogFall; o.fogStart = fogStart; o.fogSun = fogSun; o.clouds = clouds; o.stars = stars; o.disc = disc; o.halo = halo; o.cloudLight = cloudLight; o.planet = planet.clone(); o.planetColor = planetColor.clone();
        o.exposure = exposure; o.bloom = bloom; o.saturation = saturation; o.contrast = contrast; o.vignette = vignette; o.ao = ao; o.rays = rays; o.lift = lift.clone(); o.gain = gain.clone(); o.water = water; o.waterColor = waterColor.clone(); o.olas = olas; o.turbia = turbia; o.shadowNear = shadowNear; o.shadowFar = shadowFar; o.rebote = rebote; return o;
    }
    /** Strength of the light that bounces. */
    public float rebote = 1.45f;
    public float shadowNear = 15f, shadowFar = 62f;
}
