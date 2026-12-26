package za.co.neroland.nerospace.suit;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Widens vanilla's movement checks only while suit flight or EVA is active, and only up to the suit's own
 * speed cap. Off by default. The map is weakly keyed by the player object and holds no identifier.
 */
public final class MovementAllowance {

    public record Grant(double maxSpeedBlocksPerTick, boolean eva) {
    }

    private static final Map<Object, Grant> ACTIVE = new WeakHashMap<>();

    private MovementAllowance() {
    }

    public static void activate(Object player, double maxSpeed, boolean eva) {
        if (player == null) {
            return;
        }
        ACTIVE.put(player, new Grant(Math.max(0.0D, maxSpeed), eva));
    }

    public static void clear(Object player) {
        if (player != null) {
            ACTIVE.remove(player);
        }
    }

    public static boolean active(Object player) {
        return player != null && ACTIVE.containsKey(player);
    }

    public static Grant grant(Object player) {
        return player == null ? null : ACTIVE.get(player);
    }

    /** True when a movement of {@code blocks} this tick is inside the grant. No grant → never allowed. */
    public static boolean withinCap(Object player, double blocks) {
        Grant grant = grant(player);
        if (grant == null) {
            return false;
        }
        return Math.abs(blocks) <= grant.maxSpeedBlocksPerTick() + 1.0E-4;
    }

    /** Whether vanilla's airborne counters may be zeroed this tick. Only while a grant is live. */
    public static boolean suppressFlyingKick(Object player) {
        return active(player) || driftsInBelt(player);
    }

    /** Before 1.20.5 vanilla allows any fall 80 ticks, and a hop in the Asteroid Belt lasts longer than that. */
    private static boolean driftsInBelt(Object player) {
        //? if <1.20.5 {
        /*return player instanceof net.minecraft.server.level.ServerPlayer wearer
                && za.co.neroland.nerospace.registry.ModDimensions.ASTEROID_BELT_LEVEL.equals(wearer.level().dimension());
        *///?} else {
        return false;
        //?}
    }

    /**
     * The "moved too quickly" threshold to use, in vanilla's units (squared blocks per move packet). No grant →
     * {@code vanilla} unchanged. With a grant, the suit's own cap squared (plus {@link #SPEED_SLACK}) if that is
     * higher; never lower than vanilla, so a grant can only widen the check up to the suit's speed.
     */
    public static float tooQuicklyThreshold(Object player, float vanilla) {
        Grant grant = grant(player);
        if (grant == null) {
            return vanilla;
        }
        double cap = grant.maxSpeedBlocksPerTick() + SPEED_SLACK;
        return (float) Math.max(vanilla, cap * cap);
    }

    /** Blocks per tick of tolerance on the cap for rounding between client and server positions. */
    public static final double SPEED_SLACK = 0.05D;

    /** Test hook. */
    public static void clearAll() {
        ACTIVE.clear();
    }
}
