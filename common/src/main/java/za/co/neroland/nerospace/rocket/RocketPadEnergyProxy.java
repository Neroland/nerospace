package za.co.neroland.nerospace.rocket;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.energy.NerospaceEnergyStorage;

/**
 * Charges a docked rocket's power cell through the pad: a stateless {@link NerospaceEnergyStorage} exposed as the
 * energy of a {@link RocketLaunchPadBlock}, so a battery, a generator or a Universal Pipe beside any pad block powers
 * the {@link RocketEntity} standing on the cluster. The energy counterpart of {@link RocketPadGasProxy}, and like it a
 * sink only.
 *
 * <p>It re-finds the rocket on every call and reports an empty 0-capacity store when none is docked.</p>
 */
public final class RocketPadEnergyProxy implements NerospaceEnergyStorage {

    private final Level level;
    private final BlockPos padPos;

    public RocketPadEnergyProxy(Level level, BlockPos padPos) {
        this.level = level;
        this.padPos = padPos;
    }

    @Nullable
    private RocketEntity rocket() {
        return LaunchPadMultiblock.dockedRocket(this.level, this.padPos);
    }

    @Override
    public long getAmount() {
        RocketEntity rocket = rocket();
        return rocket == null ? 0 : rocket.getPower();
    }

    @Override
    public long getCapacity() {
        RocketEntity rocket = rocket();
        return rocket == null ? 0 : rocket.getTier().powerCapacity();
    }

    @Override
    public long insert(long maxAmount, boolean simulate) {
        if (maxAmount <= 0) {
            return 0;
        }
        RocketEntity rocket = rocket();
        if (rocket == null || rocket.isLaunching()) {
            return 0;
        }
        int accept = (int) Math.min(maxAmount, Math.max(0, rocket.getTier().powerCapacity() - rocket.getPower()));
        if (accept <= 0) {
            return 0;
        }
        return simulate ? accept : accept - rocket.addPower(accept);
    }

    @Override
    public long extract(long maxAmount, boolean simulate) {
        return 0; // a docked rocket never gives power back through the pad
    }

    @Override
    public boolean canExtract() {
        return false;
    }
}
