package za.co.neroland.nerospace.satellite;

/** What a watch satellite adds to the ordinary meteor warning. Pure; no Minecraft types. */
public final class WatchRules {

    /** The warning everybody gets, in ticks. */
    public static final int ORDINARY_WARNING_TICKS = 600;

    private WatchRules() {
    }

    /** Ticks by which a watched world picks its next impact site earlier; the impact itself does not move. */
    public static int extraLead(int watchWarningSeconds) {
        return Math.max(0, watchWarningSeconds * 20 - ORDINARY_WARNING_TICKS);
    }

    /** Whether the next site is due to be picked early. */
    public static boolean pickEarly(boolean alreadyPicked, int cooldown, int extraLead) {
        return !alreadyPicked && cooldown > 0 && cooldown <= extraLead;
    }

    /** The timer of a site picked with {@code cooldown} ticks still to go: it falls when it always would have. */
    public static int siteTimer(int cooldown) {
        return Math.max(0, cooldown) + ORDINARY_WARNING_TICKS;
    }

    /** Whether a scheduled site is already inside the warning everybody gets. */
    public static boolean publicWarning(int timer) {
        return timer <= ORDINARY_WARNING_TICKS;
    }

    /**
     * Whether a scheduled site's timer runs. A site picked early waits, like the meteor cooldown does, while the world is
     * empty: nobody would see the warning. Once inside the ordinary warning it always falls.
     */
    public static boolean timerRuns(boolean playersPresent, int timer) {
        return playersPresent || publicWarning(timer);
    }

    /** One of eight directions, clockwise from north (0). South is +z and east is +x, as on a map. */
    public static int direction(double dx, double dz) {
        double degrees = Math.toDegrees(Math.atan2(dx, -dz));
        return Math.floorMod((int) Math.round(degrees / 45.0D), 8);
    }
}
