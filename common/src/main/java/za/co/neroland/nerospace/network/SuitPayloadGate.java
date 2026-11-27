package za.co.neroland.nerospace.network;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerospace.suit.SuitControl;
import za.co.neroland.nerospace.suit.SuitRateLimit;

/**
 * Server handlers for the three suit control payloads. Each player gets one shared budget of
 * {@link #LIMIT} suit messages per second; the excess is dropped silently and only counted.
 *
 * <p><b>Privacy (POPIA/GDPR):</b> the budgets are weakly keyed by the player object (gone with it) and store no
 * identifier; the drop metric is a plain int.</p>
 */
public final class SuitPayloadGate {

    /** Suit messages a player may send per 20-tick second. */
    public static final int LIMIT = 20;

    private static final Map<ServerPlayer, SuitRateLimit> BUDGETS = new WeakHashMap<>();
    private static int dropped;

    private SuitPayloadGate() {
    }

    public static void input(SuitInputPayload payload, ServerPlayer player) {
        if (allow(player)) {
            SuitControl.input(player, payload.flags());
        }
    }

    public static void toggle(SuitTogglePayload payload, ServerPlayer player) {
        if (allow(player)) {
            SuitControl.toggle(player, payload.piece(), payload.index(), payload.on());
        }
    }

    public static void pulse(SuitPulsePayload payload, ServerPlayer player) {
        if (allow(player)) {
            SuitControl.pulse(player);
        }
    }

    /** Total suit messages dropped by the rate limit since start. */
    public static int dropped() {
        return dropped;
    }

    private static boolean allow(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        SuitRateLimit budget;
        synchronized (BUDGETS) {
            budget = BUDGETS.computeIfAbsent(player, key -> new SuitRateLimit());
        }
        if (budget.allow(player.tickCount, LIMIT)) {
            return true;
        }
        dropped++;
        return false;
    }
}
