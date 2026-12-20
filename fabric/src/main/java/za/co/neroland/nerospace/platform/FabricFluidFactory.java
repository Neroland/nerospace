package za.co.neroland.nerospace.platform;

import net.minecraft.world.level.material.Fluid;

//? if <26.4 {
/*import za.co.neroland.nerospace.fluid.RocketFuelFluid;
*///?}

/** Fabric {@link FluidFactory}: hand-written vanilla {@link RocketFuelFluid} still + flowing. */
public final class FabricFluidFactory implements FluidFactory {

    @Override
    public Fluid createSource() {
        //? if >=26.4 {
        return new za.co.neroland.nerospace.fluid.NerospaceLiquidFluid(
                za.co.neroland.nerospace.fluid.NerospaceLiquidFluid.properties("rocket_fuel_bucket"),
                // Lazy: naming ModBlocks here would start its static init while ModFluids is still mid-init,
                // and its rocket fuel block reads ModFluids.ROCKET_FUEL (still null) at once on Fabric.
                () -> za.co.neroland.nerospace.registry.ModBlocks.ROCKET_FUEL_BLOCK.get(), 2, 2, 20);
        //?} else {
        /*return new RocketFuelFluid.Source();
        *///?}
    }

    @Override
    public Fluid createFlowing() {
        //? if >=26.4 {
        throw new UnsupportedOperationException("26.4 has no flowing fluid");
        //?} else {
        /*return new RocketFuelFluid.Flowing();
        *///?}
    }

    @Override
    public Fluid createMethaneSource() {
        //? if >=26.4 {
        return new za.co.neroland.nerospace.fluid.NerospaceLiquidFluid(
                za.co.neroland.nerospace.fluid.NerospaceLiquidFluid.properties("methane_bucket"),
                // Lazy for the same reason: TitanContent's methane block reads ModFluids.METHANE.
                () -> za.co.neroland.nerospace.world.planet.titan.TitanContent.LIQUID_METHANE.get(), 4, 1, 5);
        //?} else {
        /*return new za.co.neroland.nerospace.fluid.MethaneFluid.Source();
        *///?}
    }

    @Override
    public Fluid createMethaneFlowing() {
        //? if >=26.4 {
        throw new UnsupportedOperationException("26.4 has no flowing fluid");
        //?} else {
        /*return new za.co.neroland.nerospace.fluid.MethaneFluid.Flowing();
        *///?}
    }
}
