package za.co.neroland.nerospace.suit;

import net.minecraft.server.level.ServerPlayer;

/**
 * Server entry points the suit's client controls call through payloads. The network layer only forwards
 * validated, rate-limited input here; every rule (what may toggle, what a pulse costs) lives behind it.
 */
public final class SuitControl {

    /** Input bits sent by the client while a flight or hover module is fitted. */
    public static final int INPUT_JUMP = 1;
    public static final int INPUT_SNEAK = 2;
    public static final int INPUT_SPRINT = 4;
    public static final int INPUT_BRAKE = 8;
    public static final int INPUT_ENGAGE = 16;
    public static final int INPUT_MASK = 31;

    private SuitControl() {
    }

    /** The latest held-input bitmask from this player's client. Unknown bits are dropped. */
    public static void input(ServerPlayer player, int flags) {
        SuitFlight.input(player, flags & INPUT_MASK);
    }

    /**
     * Switch an installed module on or off. {@code piece} is a {@link SuitPiece} ordinal and {@code index} the
     * module's position in that worn piece's loadout. Out-of-range values are ignored.
     */
    public static void toggle(ServerPlayer player, int piece, int index, boolean on) {
        SuitModules.toggle(player, piece, index, on);
    }

    /** Fire the helmet's Survey Scanner if it is fitted, switched on, charged and off cooldown. */
    public static void pulse(ServerPlayer player) {
        SuitModules.pulse(player);
    }
}
