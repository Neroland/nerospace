package za.co.neroland.nerospace.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.rocket.RocketPadEnergyProxy;

/**
 * Forge energy query — delegates to Neroland Core's shared {@code nerolandcore:energy} lookup so a
 * neighbour query finds machines from any Nero mod. Nerospace's own machines also attach Core's
 * capability (see {@code ForgeCapabilities}), so they remain findable through this path.
 */
public final class ForgeEnergyLookup implements EnergyLookup {

    @Nullable
    @Override
    public NeroEnergyStorage find(Level level, BlockPos pos, @Nullable Direction side) {
        // The launch pad has no block entity to carry a capability: offer the docked rocket's power cell directly.
        if (level.getBlockState(pos).is(ModBlocks.ROCKET_LAUNCH_PAD.get())) {
            return new RocketPadEnergyProxy(level, pos);
        }
        return za.co.neroland.nerolandcore.platform.EnergyLookup.INSTANCE.find(level, pos, side);
    }
}
