package za.co.neroland.nerospace.rocket;

/**
 * Splits a destination bitmask across two {@code ContainerData} shorts. Each short is signed and must stay in
 * {@code 0..32767}, so one slot holds bits 0–14 and the next holds bits 15–29. Indices 0–19 (Home through the Asteroid Belt)
 * need both halves; the join is what menus and screens read.
 */
public final class MaskBits {

    public static final int LOW_BITS = 15;
    /** Bits that fit in a positive short. */
    public static final int LOW_MASK = (1 << LOW_BITS) - 1;

    private MaskBits() {
    }

    public static int low(int mask) {
        return mask & LOW_MASK;
    }

    public static int high(int mask) {
        return (mask >>> LOW_BITS) & LOW_MASK;
    }

    public static int join(int low, int high) {
        return (low & LOW_MASK) | ((high & LOW_MASK) << LOW_BITS);
    }
}
