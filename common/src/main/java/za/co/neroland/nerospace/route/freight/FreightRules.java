package za.co.neroland.nerospace.route.freight;

import java.util.function.IntUnaryOperator;

/** The rules of freight by Cargo Rocket, with no Minecraft in them. */
public final class FreightRules {

    /** How long goods wait for a rocket before they go back: an hour, three Minecraft days. */
    public static final long WAIT_LIMIT = 72_000L;
    private static final String SINCE = "since=";
    private static final String PAD = "pad=";

    /** What a Cargo Pad can do for freight right now. */
    public enum Berth {
        /** Its chunk is not loaded, so nobody can tell. */
        UNSEEN(true),
        /** Its rocket is on a round trip and comes back. */
        AWAY(true),
        READY(true),
        NO_ROCKET(false),
        PAD_TOO_SMALL(false),
        /** A player's cargo or flight has the pad first. */
        IN_USE(false);

        private final boolean promising;

        Berth(boolean promising) {
            this.promising = promising;
        }

        /** Whether new goods may be promised a rocket from here. */
        public boolean promising() {
            return this.promising;
        }
    }

    private FreightRules() {
    }

    /** Anyone's goods may use a pad that has no owner, or whose owner marked it public. Never any other pad. */
    public static boolean usable(String owner, boolean isPublic) {
        return owner.isEmpty() || isPublic;
    }

    /** What a loaded pad answers. A player's cargo always goes first. */
    public static Berth berth(boolean playersFirst, boolean away, boolean rocket, int padTier, int neededTier) {
        if (playersFirst) {
            return Berth.IN_USE;
        }
        if (away) {
            return Berth.AWAY;
        }
        if (!rocket) {
            return Berth.NO_ROCKET;
        }
        return padTier < neededTier ? Berth.PAD_TOO_SMALL : Berth.READY;
    }

    /** The most stacks that fit the hold and that {@code fuel} can carry there and back; 0 when it can't fly at all. */
    public static int maxStacks(int slots, int fuel, IntUnaryOperator fuelForStacks) {
        for (int stacks = Math.max(0, slots); stacks > 0; stacks--) {
            if (fuelForStacks.applyAsInt(stacks) <= fuel) {
                return stacks;
            }
        }
        return 0;
    }

    /** How long new goods wait while the rocket flies {@code ahead} round trips first. */
    public static long queueTicks(int ahead, long roundTrip) {
        return Math.max(0, ahead) * Math.max(0L, roundTrip);
    }

    /** Goods whose wait can't be told have waited long enough. */
    public static boolean waitedTooLong(long since, long now) {
        return since < 0 || now < since || now - since >= WAIT_LIMIT;
    }

    /** The note on waiting goods: when they came in. */
    public static String waitingNote(long now) {
        return SINCE + now;
    }

    /** The note on flying goods: the Cargo Pad they are for. */
    public static String flyingNote(int padId) {
        return PAD + padId;
    }

    /** When waiting goods came in, or -1. */
    public static long since(String note) {
        return number(note, SINCE);
    }

    /** The pad flying goods are for, or -1. */
    public static int pad(String note) {
        long pad = number(note, PAD);
        return pad > Integer.MAX_VALUE ? -1 : (int) pad;
    }

    private static long number(String note, String key) {
        if (note != null && note.startsWith(key)) {
            try {
                return Math.max(-1L, Long.parseLong(note.substring(key.length())));
            } catch (NumberFormatException e) {
                return -1L;
            }
        }
        return -1L;
    }
}
