package za.co.neroland.nerospace.fluid;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.platform.FluidFactory;
import za.co.neroland.nerospace.registry.RegistrationProvider;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/**
 * The {@code rocket_fuel} fluid (Phase 7b), ported cross-loader. Registers a still + flowing
 * {@link Fluid} into the vanilla fluid registry through the {@link RegistrationProvider} seam; the
 * concrete instances come from the per-loader {@link FluidFactory} (NeoForge
 * {@code BaseFlowingFluid} + {@code FluidType}; Fabric {@link RocketFuelFluid}).
 *
 * <p>Registered BEFORE blocks/items (see {@code ModRegistries}) because the liquid block and bucket
 * resolve {@link #ROCKET_FUEL} at their own registration time on the eager (Fabric) loader.
 */
public final class ModFluids {

    public static final RegistrationProvider<Fluid> FLUIDS =
            RegistrationProvider.get(Registries.FLUID, NerospaceCommon.MOD_ID);

    public static final RegistryEntry<Fluid> ROCKET_FUEL =
            FLUIDS.register("rocket_fuel", key -> FluidFactory.INSTANCE.createSource());
    // (26.4 folds the flowing form into the one fluid as a state, so the *_FLOWING entries name the source there.)
    //? if >=26.4 {
    /*public static final RegistryEntry<Fluid> ROCKET_FUEL_FLOWING = ROCKET_FUEL;
    *///?} else {
    public static final RegistryEntry<Fluid> ROCKET_FUEL_FLOWING =
            FLUIDS.register("flowing_rocket_fuel", key -> FluidFactory.INSTANCE.createFlowing());
    //?}

    /** 2.7.0: Titan's liquid methane (lakes and seas; pipes and tanks move it). Appended after rocket fuel. */
    public static final RegistryEntry<Fluid> METHANE =
            FLUIDS.register("methane", key -> FluidFactory.INSTANCE.createMethaneSource());
    //? if >=26.4 {
    /*public static final RegistryEntry<Fluid> METHANE_FLOWING = METHANE;
    *///?} else {
    public static final RegistryEntry<Fluid> METHANE_FLOWING =
            FLUIDS.register("flowing_methane", key -> FluidFactory.INSTANCE.createMethaneFlowing());
    //?}

    /** Whether {@code fluid} is liquid methane, still or flowing. */
    public static boolean isMethane(Fluid fluid) {
        return fluid == METHANE.get() || fluid == METHANE_FLOWING.get();
    }

    private ModFluids() {
    }

    public static void init() {
    }
}
