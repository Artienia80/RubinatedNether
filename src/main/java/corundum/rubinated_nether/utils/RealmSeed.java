package corundum.rubinated_nether.utils;

/**
 * Mixes the world seed into the realm field, so leylines and null zones sit in different places in every world.
 * The field is computed on both sides from coordinates alone, so the server sends its seed to each client on login.
 */
public final class RealmSeed {
    private static final long BASE = 0x5DEECE66DL;
    private static volatile long world;
    private static volatile long mix = BASE;

    private RealmSeed() {
    }

    public static long mix() {
        return mix;
    }

    public static long world() {
        return world;
    }

    public static void set(long seed) {
        if (seed == world) {
            return;
        }
        long x = seed * 0x9E3779B97F4A7C15L;
        x ^= x >>> 29;
        x *= 0xBF58476D1CE4E5B9L;
        x ^= x >>> 32;
        world = seed;
        mix = BASE ^ x;
        RealmField.reseed();
        RealmLeylines.reseed();
        RealmPath.reseed();
        RealmProbe.clear();
    }
}
