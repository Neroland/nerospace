package za.co.neroland.nerospace.world.station;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.rocket.StationRegistry;
import za.co.neroland.nerospace.rocket.StationRegistry.StationEntry;

/**
 * What a station's modules offer to the machines standing in them. A module is <em>powered</em> while it is switched
 * on and at least one of the station's Solar Wings produces power. Nothing here loads a chunk.
 */
public final class StationServices {

    private StationServices() {
    }

    /** Whether {@code pos} is inside a powered Control Room. */
    public static boolean controlRoomAt(ServerLevel level, BlockPos pos) {
        return poweredModuleAt(level, pos, ModuleKind.CONTROL_ROOM);
    }

    /** Whether {@code pos} is inside a built, switched-on module of {@code kind} on a station whose wings produce. */
    public static boolean poweredModuleAt(ServerLevel level, BlockPos pos, ModuleKind kind) {
        StationEntry entry = stationWith(level, pos, kind);
        return entry != null && StationModules.power(level, entry) > 0;
    }

    /** The station whose switched-on {@code kind} module covers {@code pos}, or null. Says nothing about power. */
    @Nullable
    public static StationEntry stationWith(ServerLevel level, BlockPos pos, ModuleKind kind) {
        StationEntry entry = StationRegistry.get(level.getServer()).entryAt(level.dimension(), pos);
        if (entry == null) {
            return null;
        }
        for (ModuleEntry m : entry.modules()) {
            if (m.kind() == kind && m.enabled()
                    && ModuleTemplates.box(kind, m.index(), entry.center()).contains(pos)) {
                return entry;
            }
        }
        return null;
    }

    /** Whether {@code player} may work a machine at {@code pos}: anywhere outside a station, or as its member. */
    public static boolean mayUse(ServerLevel level, BlockPos pos, ServerPlayer player) {
        StationEntry entry = StationRegistry.get(level.getServer()).entryAt(level.dimension(), pos);
        return entry == null || StationRegistry.canUse(entry, player);
    }
}
