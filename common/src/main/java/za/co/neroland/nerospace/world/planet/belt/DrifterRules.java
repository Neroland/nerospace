package za.co.neroland.nerospace.world.planet.belt;

/**
 * The numbers behind the belt's drifting rocks: what they are made of, how many there may be, how hard they hit and
 * how much they give. Pure, so the whole table is unit-tested; {@link DrifterEntity} and {@link BeltDrift} apply it.
 */
public final class DrifterRules {

    /** What a drifter is made of, in the order it is synced. */
    public enum Kind {
        /** Plain rock: raw ferronickel. */
        ROCK(60),
        /** A rock with iridium in it. */
        IRIDIUM(10),
        /** A lump of volatile ice. */
        ICE(30);

        private final int weight;

        Kind(int weight) {
            this.weight = weight;
        }

        public int weight() {
            return this.weight;
        }

        /** The kind for a synced id; anything unknown is plain rock. */
        public static Kind byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : ROCK;
        }
    }

    /** Pickaxe hits that break a drifter. */
    public static final int HITS = 12;
    public static final int MIN_DROPS = 2;
    public static final int MAX_DROPS = 5;

    /** Blocks per tick: an ordinary drifter, and one carried by a debris stream. */
    public static final double DRIFT_SPEED = 0.05D;
    public static final double STREAM_SPEED = 0.4D;
    public static final float DRIFT_DAMAGE = 2.0F;
    public static final float STREAM_DAMAGE = 4.0F;
    /** Ticks between two knocks from the same drifter. */
    public static final int KNOCK_COOLDOWN = 20;

    public static final int MAX_PER_PLAYER = 6;
    public static final int MAX_PER_LEVEL = 24;
    public static final double SPAWN_MIN = 48.0D;
    public static final double SPAWN_MAX = 64.0D;
    /** Beyond this from every player a drifter is gone. */
    public static final double REMOVE_DISTANCE = 96.0D;

    private DrifterRules() {
    }

    /** The kind for a roll in 0..99. */
    public static Kind kind(int roll) {
        int left = Math.floorMod(roll, 100);
        for (Kind kind : Kind.values()) {
            left -= kind.weight();
            if (left < 0) {
                return kind;
            }
        }
        return Kind.ROCK;
    }

    /** How many pieces a broken drifter gives, for a roll of 0 or more. */
    public static int drops(int roll) {
        return MIN_DROPS + Math.floorMod(roll, MAX_DROPS - MIN_DROPS + 1);
    }

    public static float damage(boolean fast) {
        return fast ? STREAM_DAMAGE : DRIFT_DAMAGE;
    }

    /** Whether one more may appear for a player with {@code near} drifters around them. */
    public static boolean maySpawn(int near, int inLevel) {
        return near < MAX_PER_PLAYER && inLevel < MAX_PER_LEVEL;
    }

    /**
     * The speed after a tick on its own: a reeled or knocked drifter eases back to its cruising speed, and one that
     * was stopped gathers way again.
     */
    public static double settle(double speed, double cruise) {
        return speed > cruise ? Math.max(cruise, speed * 0.9D) : Math.min(cruise, speed + cruise * 0.05D);
    }

    /** Whether a drifter moving at ({@code vx},{@code vy},{@code vz}) is coming at something in that direction. */
    public static boolean closing(double vx, double vy, double vz, double dx, double dy, double dz) {
        return vx * dx + vy * dy + vz * dz > 0.0D;
    }
}
