package za.co.neroland.nerospace.world.planet.titan.entity;

/**
 * Pure movement rules for Titan's creatures (no Minecraft types, JUnit-tested).
 *
 * <p>The Methane Skimmer floats: with its feet in methane it is lifted at {@link #SKIM_LIFT} a tick at most, and never
 * sinks faster than {@link #SKIM_SINK}. The Dune Drifter falls no faster than {@link #DRIFT_FALL} (it rides the thick
 * air) and, on the ground, takes off again now and then with {@link #DRIFT_HOP}.</p>
 */
public final class TitanFaunaRules {

    /** Most upward push per tick for a skimmer in methane, blocks per tick. */
    public static final double SKIM_LIFT = 0.06D;
    /** Fastest a skimmer sinks in methane, blocks per tick. */
    public static final double SKIM_SINK = 0.02D;
    /** Fastest a drifter falls, blocks per tick. */
    public static final double DRIFT_FALL = 0.04D;
    /** Upward speed of a drifter's take-off hop, blocks per tick. */
    public static final double DRIFT_HOP = 0.22D;
    /** One in this many grounded ticks a drifter takes off. */
    public static final int DRIFT_HOP_CHANCE = 80;

    private TitanFaunaRules() {
    }

    /** The skimmer's vertical speed after one tick with its feet in methane (unchanged out of it). */
    public static double skimVy(double vy, boolean inMethane) {
        if (!inMethane) {
            return vy;
        }
        return Math.min(SKIM_LIFT, Math.max(-SKIM_SINK, vy + SKIM_LIFT));
    }

    /** The drifter's vertical speed after one tick: its fall is capped at {@link #DRIFT_FALL}. */
    public static double driftVy(double vy) {
        return Math.max(-DRIFT_FALL, vy);
    }

    /** Whether a grounded drifter takes off this tick, from a roll in [0, DRIFT_HOP_CHANCE). */
    public static boolean hops(boolean onGround, int roll) {
        return onGround && roll == 0;
    }
}
