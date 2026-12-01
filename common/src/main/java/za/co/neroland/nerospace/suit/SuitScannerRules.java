package za.co.neroland.nerospace.suit;

/**
 * The survey scanner may name a block only when it was placed by world generation. Player-placed blocks,
 * containers and anything that is not an ore-tagged generated block are ignored.
 */
public final class SuitScannerRules {

    private SuitScannerRules() {
    }

    public static boolean visible(boolean oreTag, boolean worldGenerated, boolean container, boolean playerPlaced) {
        return oreTag && worldGenerated && !container && !playerPlaced;
    }

    public static int radius(int configured) {
        return Math.max(8, Math.min(64, configured));
    }

    public static int cooldown(int configured) {
        return Math.max(20, Math.min(1200, configured));
    }

    /** Why a pulse did not fire, in the order the server checks. {@link #NONE} = it fired. */
    public enum Refusal {
        NONE(null),
        NO_SCANNER("message.nerospace.suit.scan_missing"),
        INCOMPLETE_SUIT("message.nerospace.suit.scan_incomplete"),
        BREACHED("message.nerospace.suit.scan_breached"),
        SWITCHED_OFF("message.nerospace.suit.scan_off"),
        COOLING_DOWN("message.nerospace.suit.scan_cooldown"),
        NO_POWER("message.nerospace.suit.scan_power");

        private final String messageKey;

        Refusal(String messageKey) {
            this.messageKey = messageKey;
        }

        /** The action-bar line for this refusal (null for {@link #NONE}). Only the cooldown takes an argument. */
        public String messageKey() {
            return this.messageKey;
        }
    }

    /**
     * The first reason a pulse cannot fire. {@code fitted}: the worn helmet carries a Survey Scanner;
     * {@code fullSuit}: all four Pathfinder pieces are worn; {@code breached}: the helmet is breached;
     * {@code switchedOn}: at least one fitted scanner is switched on; {@code ticksLeft}: cooldown ticks remaining;
     * {@code canPay}: the chest battery can pay the pulse above its reserve.
     */
    public static Refusal refusal(boolean fitted, boolean fullSuit, boolean breached, boolean switchedOn,
            long ticksLeft, boolean canPay) {
        if (!fitted) {
            return Refusal.NO_SCANNER;
        }
        if (!fullSuit) {
            return Refusal.INCOMPLETE_SUIT;
        }
        if (breached) {
            return Refusal.BREACHED;
        }
        if (!switchedOn) {
            return Refusal.SWITCHED_OFF;
        }
        if (ticksLeft > 0) {
            return Refusal.COOLING_DOWN;
        }
        if (!canPay) {
            return Refusal.NO_POWER;
        }
        return Refusal.NONE;
    }

    /** Whole seconds left on a cooldown, rounded up (what the action bar shows). */
    public static long secondsLeft(long ticksLeft) {
        return ticksLeft <= 0 ? 0 : (ticksLeft + 19) / 20;
    }
}
