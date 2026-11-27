package za.co.neroland.nerospace.suit;

/**
 * The decision behind the {@code nerospace:suit_upgrade} crafting recipe. Pure: no item stacks, so it runs in unit
 * tests. A recipe names a frame by its Mk number ({@code "frame": 2} is Mk II) and/or a weave id; the result is the
 * same piece with that frame or weave and everything else on the loadout kept. Anything the Fabricator would refuse
 * is refused here too, so the crafting grid shows no result.
 */
public final class SuitUpgradeRules {

    private SuitUpgradeRules() {
    }

    /** Whether a recipe's {@code frame} / {@code weave} pair can ever produce a result. */
    public static boolean validSpec(int frameMark, String weave) {
        boolean wantsFrame = frameMark != 0;
        boolean wantsWeave = weave != null && !weave.isEmpty();
        if (!wantsFrame && !wantsWeave) {
            return false;
        }
        if (wantsFrame && frameOf(frameMark) == null) {
            return false;
        }
        return !wantsWeave || SuitIds.isWeave(weave);
    }

    /** Mk number to frame: 2 is Mk II. Mk I is never an upgrade target; unknown numbers are null. */
    public static SuitFrame frameOf(int frameMark) {
        int ordinal = frameMark - 1;
        if (ordinal < 1 || ordinal >= SuitFrame.values().length) {
            return null;
        }
        return SuitFrame.values()[ordinal];
    }

    /**
     * The loadout after the upgrade, or null when the recipe must not produce anything: the piece is already at or
     * above the frame, the weave slot is missing or taken, or the weave is not allowed on this piece and frame.
     */
    public static SuitLoadout apply(SuitLoadout current, SuitPiece piece, int frameMark, String weave) {
        if (current == null || piece == null || !validSpec(frameMark, weave)) {
            return null;
        }
        SuitLoadout next = current;
        if (frameMark != 0) {
            SuitFrame target = frameOf(frameMark);
            if (current.frameEnum().ordinal() >= target.ordinal()) {
                return null;
            }
            next = next.withFrame(target);
        }
        if (weave != null && !weave.isEmpty()) {
            if (!SuitSlotRules.accepts(next, piece, weave)) {
                return null;
            }
            next = next.withWeave(weave);
        }
        return next;
    }
}
