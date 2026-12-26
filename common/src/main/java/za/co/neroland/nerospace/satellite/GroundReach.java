package za.co.neroland.nerospace.satellite;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * What a Ground Station can reach from where it stands. On a planet it always works for the world it stands in. In
 * the station void it reaches nothing, unless it stands in a control room: then it may work for any world its viewer
 * has visited. The station code supplies the control room rule with {@link #setControlRoomRule}; without one there
 * is no control room anywhere.
 */
public final class GroundReach {

    /** Decides whether a block position is inside a control room. Must not load a chunk. */
    @FunctionalInterface
    public interface ControlRoomRule {
        boolean test(ServerLevel level, BlockPos pos);
    }

    private static volatile ControlRoomRule rule = (level, pos) -> false;

    private GroundReach() {
    }

    /** Sets the control room rule. Called once from common init; {@code null} puts the default (never) back. */
    public static void setControlRoomRule(ControlRoomRule newRule) {
        rule = newRule == null ? (level, pos) -> false : newRule;
    }

    /** Whether {@code pos} is inside a control room. */
    public static boolean controlRoom(ServerLevel level, BlockPos pos) {
        return rule.test(level, pos);
    }
}
