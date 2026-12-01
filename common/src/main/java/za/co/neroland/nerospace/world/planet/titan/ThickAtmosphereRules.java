package za.co.neroland.nerospace.world.planet.titan;

/**
 * Pure rules for Titan's thick air (no Minecraft types, JUnit-tested). Falling in the open air is capped at a terminal
 * speed, and the fall distance a fall can build up is capped too, so a long fall lands like a short one.
 *
 * <p>The rule never applies while something else owns the entity's vertical motion: on the ground, in any fluid, with
 * no gravity, while creative-flying, elytra-gliding or climbing, or while the Pathfinder Suit's own movement (hover,
 * flight, its movement allowance) is active. The suit's rules stay authoritative while it flies.</p>
 */
public final class ThickAtmosphereRules {

    /** The planet with thick air (Titan's id). */
    public static final String THICK_AIR_PLANET = "nerospace:titan";

    private ThickAtmosphereRules() {
    }

    /** Whether the planet with this id has thick air (only Titan). */
    public static boolean thickAir(String planetId) {
        return THICK_AIR_PLANET.equals(planetId);
    }

    /** Whether the thick-air cap applies to an entity in this state. */
    public static boolean applies(boolean onGround, boolean inFluid, boolean noGravity, boolean flying,
            boolean gliding, boolean climbing, boolean suitMoving) {
        return !onGround && !inFluid && !noGravity && !flying && !gliding && !climbing && !suitMoving;
    }

    /** Vertical speed after the terminal-velocity cap (a rise is never touched). */
    public static double cappedVy(double vy, double terminal) {
        double t = Math.abs(terminal);
        return vy < -t ? -t : vy;
    }

    /** Fall distance after the cap. */
    public static double cappedFall(double fallDistance, double max) {
        return Math.min(fallDistance, Math.max(0.0, max));
    }

    /** Vanilla-style fall damage (distance beyond the 3-block safe fall, rounded up), for the tests and the wiki. */
    public static int fallDamage(double fallDistance) {
        return (int) Math.max(0.0, Math.ceil(fallDistance - 3.0));
    }
}
