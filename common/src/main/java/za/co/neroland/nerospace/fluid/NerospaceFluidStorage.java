package za.co.neroland.nerospace.fluid;

import net.minecraft.world.level.material.Fluid;

/**
 * Loader-neutral single-fluid tank interface (amount in millibuckets). Exposed per loader via a
 * mod-owned capability/lookup, like {@link za.co.neroland.nerospace.energy.NerospaceEnergyStorage}.
 * Platform-standard fluid handlers (NeoForge {@code Capabilities.Fluid} / Fabric
 * {@code FluidStorage}) + vanilla bucket interop are a deferred enhancement.
 */
public interface NerospaceFluidStorage {

    /** The stored fluid, or {@code Fluids.EMPTY} if empty. */
    Fluid getFluid();

    long getAmount();

    long getCapacity();

    /** Fill with {@code fluid} (must match the stored fluid unless empty). @return mB filled. */
    long fill(Fluid fluid, long amount, boolean simulate);

    /** Drain the stored fluid. @return mB drained. */
    long drain(long amount, boolean simulate);

    /**
     * Puts back contents this storage held before, when a transaction that changed it is undone. A storage that may
     * hold more than it now takes in overrides this, so undoing never loses fluid.
     */
    default void restore(Fluid fluid, long amount) {
        // Emptied first: the undone change may have changed the fluid, and a tank refuses a second kind.
        long held = getAmount();
        if (held > 0) {
            drain(held, false);
        }
        if (amount > 0) {
            fill(fluid, amount, false);
        }
    }
}
