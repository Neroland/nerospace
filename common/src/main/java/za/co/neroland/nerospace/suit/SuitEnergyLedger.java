package za.co.neroland.nerospace.suit;

/**
 * Reconciles the in-memory suit battery with the chest stack's {@code suit_core} component.
 *
 * <p>The server keeps a live copy of the battery so a module can draw every tick without writing the stack every
 * tick. Anything else that charges the stack in place (the Suit Dock, the Fabricator, a Core item-energy charger)
 * changes the component between writes. The live record remembers the value it last wrote or read; the difference
 * between that and what the stack carries now is an external change, and it is added to the live value before
 * the next write. So nothing is lost in either direction.</p>
 */
public final class SuitEnergyLedger {

    /** Ticks between writes of the live record onto the chest component. */
    public static final int FLUSH_INTERVAL = 10;

    private SuitEnergyLedger() {
    }

    /**
     * @param live        the in-memory value after this record's own draws and gains
     * @param lastWritten the value the stack carried when this record last wrote or read it
     * @param onStack     the value the stack carries now
     * @param capacity    the upper bound (battery size, or the RCS reservoir)
     * @return the live value with any external change folded in, clamped to {@code [0, capacity]}
     */
    public static int reconcile(int live, int lastWritten, int onStack, int capacity) {
        long next = (long) live + ((long) onStack - (long) lastWritten);
        long cap = Math.max(0, capacity);
        return (int) Math.max(0L, Math.min(cap, next));
    }

    /** Whether the regular write is due this game tick. */
    public static boolean flushDue(long gameTime) {
        return gameTime % FLUSH_INTERVAL == 0;
    }
}
