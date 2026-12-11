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
                za.co.neroland.nerospace.registry.ModBlocks.ROCKET_FUEL_BLOCK, 2, 2, 20);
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
                za.co.neroland.nerospace.world.planet.titan.TitanContent.LIQUID_METHANE, 4, 1, 5);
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
