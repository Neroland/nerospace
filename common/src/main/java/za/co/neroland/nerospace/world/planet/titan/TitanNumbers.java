package za.co.neroland.nerospace.world.planet.titan;

/** Titan's fixed numbers (2.7.0). Gameplay values are first-pass and tunable; ids are not. */
public final class TitanNumbers {

    // --- world -----------------------------------------------------------------------------------
    /** Surface gravity, as a fraction of Earth's (Titan is 0.138 g). */
    public static final double GRAVITY = 0.14;
    /** One Titan day in ticks: eight vanilla days (the real one is about 16 Earth days). */
    public static final long DAY_TICKS = 192_000L;
    /** Methane seas and lakes fill open cells below this Y. */
    public static final int SEA_LEVEL = 58;

    // --- thick atmosphere ------------------------------------------------------------------------
    /** Terminal fall speed in Titan's open air, blocks per tick (6 m/s). */
    public static final double TERMINAL_VELOCITY = 0.30;
    /**
     * The most fall distance a fall in the open air can build up, in blocks. Vanilla's safe fall is 3, so an unarmoured
     * fall from any height deals at most 3 damage on Titan.
     */
    public static final double MAX_FALL_DISTANCE = 6.0;

    // --- blocks ----------------------------------------------------------------------------------
    /** Methane Frost's friction: as slippery as vanilla ice. */
    public static final float FROST_FRICTION = 0.98F;

    private TitanNumbers() {
    }
}
