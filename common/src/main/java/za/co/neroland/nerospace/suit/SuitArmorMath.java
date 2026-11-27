package za.co.neroland.nerospace.suit;

/**
 * Armour a Pathfinder piece gives for its frame. Pure, so the per-frame table is tested without a game. A breached
 * piece gives nothing. Mk I matches the old Tier 1 suit and Mk II the old Tier 2 / Thermal / Cryo suits, so a
 * converted suit keeps exactly the armour it had.
 */
public final class SuitArmorMath {

    public record Values(int armor, float toughness, double knockback) {
        public static final Values NONE = new Values(0, 0.0F, 0.0D);
    }

    private SuitArmorMath() {
    }

    public static Values of(SuitFrame frame, SuitPiece piece, boolean breached) {
        if (breached) {
            return Values.NONE;
        }
        SuitFrame f = frame == null ? SuitFrame.MK1 : frame;
        // float → double through the decimal string, so 0.1F reads as 0.1 and not 0.10000000149.
        return new Values(f.armor(piece), f.toughness(), Double.parseDouble(Float.toString(f.knockbackResistance)));
    }

    /** The equipment asset path a frame wears ({@code suit_mk1} … {@code suit_mk4}). */
    public static String assetPath(SuitFrame frame) {
        SuitFrame f = frame == null ? SuitFrame.MK1 : frame;
        return "suit_mk" + (f.ordinal() + 1);
    }

    /** A compact marker of what was last applied, so the tick can skip unchanged stacks. */
    public static int marker(SuitFrame frame, boolean breached) {
        SuitFrame f = frame == null ? SuitFrame.MK1 : frame;
        return (f.ordinal() + 1) * 2 + (breached ? 1 : 0);
    }
}
