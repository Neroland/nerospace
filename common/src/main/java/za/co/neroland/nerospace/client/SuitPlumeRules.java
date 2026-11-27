package za.co.neroland.nerospace.client;

/**
 * When a jet plume is drawn under a player, and how many particles this tick. Pure. The local player's own plume
 * follows the server's flight mode from the status payload; other players only send their worn suit, so their
 * plume follows what can be seen: airborne with a jet fitted and not falling freely.
 */
public final class SuitPlumeRules {

    /** Vertical speed (blocks/tick) below which another player counts as falling, not hovering. */
    public static final double FALLING = -0.25D;

    private SuitPlumeRules() {
    }

    /** {@code mode} is a {@code SuitFlightMath.Mode} ordinal: HOVER 1, CRUISE 2, BOOST 3, FAILSAFE 4. */
    public static boolean localThrusting(int mode) {
        return mode >= 1 && mode <= 4;
    }

    public static boolean otherThrusting(boolean jetFitted, boolean onGround, boolean inWater, boolean riding,
            double verticalSpeed) {
        return jetFitted && !onGround && !inWater && !riding && verticalSpeed > FALLING;
    }

    /** Whole particles to spawn this tick for a rate like 0.6 a tick, using {@code roll} in [0, 1). */
    public static int count(double perTick, boolean boost, double roll) {
        double rate = Math.max(0.0D, perTick) * (boost ? 2.0D : 1.0D);
        int whole = (int) Math.floor(rate);
        return whole + (roll < rate - whole ? 1 : 0);
    }
}
