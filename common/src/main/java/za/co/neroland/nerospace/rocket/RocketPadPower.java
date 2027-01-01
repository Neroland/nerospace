package za.co.neroland.nerospace.rocket;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.platform.EnergyLookup;
import za.co.neroland.nerospace.pipe.UniversalPipeBlockEntity;

/**
 * Power for a docked rocket on loaders where only a block entity can offer energy (Forge, and NeoForge below 1.20.3).
 * There Neroland Core's batteries cannot see the launch pad, so the rocket draws from what touches its pad instead.
 * Everywhere else Core finds {@link RocketPadEnergyProxy} on the pad and this does nothing.
 */
final class RocketPadPower {

    /** How often a docked rocket looks for power beside its pad. */
    static final int INTERVAL = 10;
    /** The Launch Controller's rate, 200 a tick. */
    private static final int PER_DRAW = 200 * INTERVAL;

    private RocketPadPower() {
    }

    static void draw(ServerLevel level, RocketEntity rocket, BlockPos padPos) {
        int room = Math.min(PER_DRAW, rocket.getTier().powerCapacity() - rocket.getPower());
        if (room <= 0 || EnergyLookup.INSTANCE.find(level, padPos, Direction.DOWN) != null) {
            return;
        }
        Set<BlockPos> pads = LaunchPadMultiblock.connectedPads(level, padPos);
        for (BlockPos pad : pads) {
            for (Direction side : Direction.values()) {
                BlockPos pos = pad.relative(side);
                // A pipe brings its power by itself, and only on the faces the player left open.
                if (pads.contains(pos) || !level.isLoaded(pos)
                        || level.getBlockEntity(pos) instanceof UniversalPipeBlockEntity) {
                    continue;
                }
                NeroEnergyStorage source = EnergyLookup.INSTANCE.find(level, pos, side.getOpposite());
                if (source == null) {
                    continue;
                }
                int got = (int) source.extract(room, false);
                if (got > 0) {
                    rocket.addPower(got);
                    room -= got;
                    if (room <= 0) {
                        return;
                    }
                }
            }
        }
    }
}
