package za.co.neroland.nerospace.world.station.shipyard;

/** The arithmetic of a Fuel Depot: how joined tanks share one content. Pure Java. */
public final class DepotRules {

    /** Most tanks that act together. */
    public static final int MAX_TANKS = 64;
    /** Steps of the level shown on a tank. */
    public static final int LEVELS = 4;

    private DepotRules() {
    }

    /** What tank {@code index} of {@code tanks} holds of {@code total}: even shares, the odd mB to the first ones. */
    public static int share(long total, int tanks, int index) {
        return (int) (total / tanks + (index < total % tanks ? 1 : 0));
    }

    /** What one work step pumps into a rocket: never more than the budget, the depot's fuel or the rocket's room. */
    public static int pumped(long budget, long held, long room) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, Math.min(budget, Math.min(held, room))));
    }

    /** What a tank holding {@code held} still takes in. One above a lowered capacity takes nothing and loses nothing. */
    public static int room(int capacity, int held) {
        return Math.max(0, capacity - held);
    }

    /** The shown level: 0 only when empty, 4 only when full. */
    public static int level(long amount, long capacity) {
        if (amount <= 0 || capacity <= 0) {
            return 0;
        }
        if (amount >= capacity) {
            return LEVELS;
        }
        return (int) Math.max(1, Math.min(LEVELS - 1, amount * LEVELS / capacity));
    }

    /** Comparator strength: 0 when empty, then 1 to 15. */
    public static int comparator(long amount, long capacity) {
        if (amount <= 0 || capacity <= 0) {
            return 0;
        }
        return (int) (1 + Math.min(14, amount * 14 / capacity));
    }

    /** The lower 15 bits of a value split over two data slots. */
    public static int low(long value) {
        return (int) (value & 0x7FFF);
    }

    /** The upper 15 bits of a value split over two data slots. */
    public static int high(long value) {
        return (int) ((value >> 15) & 0x7FFF);
    }

    /** Puts {@link #low} and {@link #high} together again. */
    public static int join(int low, int high) {
        return (high & 0x7FFF) << 15 | (low & 0x7FFF);
    }
}
