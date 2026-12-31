package za.co.neroland.nerospace.satellite;

import java.util.List;

import org.jetbrains.annotations.Nullable;

/** The satellite clock and the launch decision. Pure; no Minecraft types. */
public final class SatelliteRules {

    public static final long TICKS_PER_DAY = 24_000L;
    /** Satellite mass in cargo units, for the rocket's fuel bill. */
    public static final int LAUNCH_MASS = 8;
    /** How far from a Ground Station a Cargo Pad may stand, in blocks. */
    public static final int PAD_RANGE = 32;

    /** Why a launch may or may not go ahead. The order is the wire order; append only. */
    public enum Launch {
        READY,
        /** Ready, and it refuels the selected satellite instead of adding one. */
        READY_REFUEL,
        DISABLED,
        NO_WORLD,
        NO_SATELLITE,
        LIMIT,
        NO_PAD,
        NO_ROCKET,
        PAD_TOO_SMALL,
        NOT_ENOUGH_FUEL,
        TOO_MANY_FLIGHTS,
        /** The Ground Station stands in a station the player is not a member of. */
        MEMBERS_ONLY,
        /** The Ground Station stands on claimed land the player may not use. */
        CLAIMED;

        public boolean ready() {
            return this == READY || this == READY_REFUEL;
        }

        /** Whether the player may only look: the slot, the launch and the survey's controls are closed to them. */
        public boolean lookOnly() {
            return this == MEMBERS_ONLY || this == CLAIMED;
        }

        public String key() {
            return "gui.nerospace.ground_station.launch." + name().toLowerCase(java.util.Locale.ROOT);
        }

        public static Launch byOrdinal(int ordinal) {
            Launch[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : DISABLED;
        }
    }

    private SatelliteRules() {
    }

    public static boolean live(long expiresAt, long now) {
        return expiresAt > now;
    }

    public static long expiry(long now, int lifetimeDays) {
        return now + Math.max(1, lifetimeDays) * TICKS_PER_DAY;
    }

    /** Whole minutes left, rounded up so a working satellite never reads zero. */
    public static int minutesLeft(long expiresAt, long now) {
        long left = expiresAt - now;
        return left <= 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, (left + 1_199L) / 1_200L);
    }

    /**
     * Whether a player may change anything at a Ground Station. Everybody may open it and look at their own satellites.
     *
     * @param stationLets the space station's own rule: a member, or not in a station at all
     * @param groundLets  the land claim's rule: allowed to act here, or nothing is claimed
     */
    public static Launch access(boolean stationLets, boolean groundLets) {
        return !stationLets ? Launch.MEMBERS_ONLY : groundLets ? Launch.READY : Launch.CLAIMED;
    }

    /**
     * The checks the station can make by itself, in the order a player would fix them.
     *
     * @param access   what {@link #access} answered
     * @param world    there is a world to send it to
     * @param loaded   a satellite sits in the slot
     * @param refuels  the selected satellite is of the same type
     * @param owned    the player's satellites over that world
     * @param pad      the best answer the Cargo Pads nearby gave
     */
    public static Launch decide(Launch access, boolean enabled, boolean world, boolean loaded, boolean refuels, int owned,
            int limit, Launch pad) {
        if (!access.ready()) {
            return access;
        }
        if (!enabled) {
            return Launch.DISABLED;
        }
        if (!world) {
            return Launch.NO_WORLD;
        }
        if (!loaded) {
            return Launch.NO_SATELLITE;
        }
        if (!refuels && owned >= limit) {
            return Launch.LIMIT;
        }
        if (!pad.ready()) {
            return pad;
        }
        return refuels ? Launch.READY_REFUEL : Launch.READY;
    }

    /** Which of two pad refusals to show: the one that got further. */
    public static Launch further(Launch a, Launch b) {
        if (a.ready()) {
            return a;
        }
        if (b.ready()) {
            return b;
        }
        return a.ordinal() >= b.ordinal() ? a : b;
    }

    /**
     * Where the picked world is in the list a Ground Station offers, or 0. With no world to work on (the Nether, a space
     * station without a Control Room) nothing is picked, and an immutable list throws when it is asked for null.
     */
    public static <T> int worldIndex(List<T> worlds, @Nullable T picked) {
        return picked == null ? 0 : Math.max(0, worlds.indexOf(picked));
    }
}
