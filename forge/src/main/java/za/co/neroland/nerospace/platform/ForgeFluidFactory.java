package za.co.neroland.nerospace.platform;

import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModItems;

/** Forge {@link FluidFactory}: rocket fuel backed by ForgeFlowingFluid + FluidType. */
public final class ForgeFluidFactory implements FluidFactory {

    //? if >=1.20.2 {
    private static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(ForgeRegistries.FLUID_TYPES, NerospaceCommon.MOD_ID);
    //?} else {
    /*private static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, NerospaceCommon.MOD_ID);
    *///?}

    public static final RegistryObject<FluidType> ROCKET_FUEL_TYPE = FLUID_TYPES.register(
            "rocket_fuel", () -> new FluidType(FluidType.Properties.create()
                    .density(1200)
                    .viscosity(1500)
                    .canConvertToSource(false))
            //? if <26.1 {
            /*{
                // Before 26.1 Forge takes a fluid's still/flow sprites from its type's client extension.
                @Override
                public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions> consumer) {
                    consumer.accept(new net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions() {
                        private final net.minecraft.resources.Identifier still = net.minecraft.resources.Identifier
                                .fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_still");
                        private final net.minecraft.resources.Identifier flow = net.minecraft.resources.Identifier
                                .fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_flow");

                        @Override
                        public net.minecraft.resources.Identifier getStillTexture() {
                            return still;
                        }

                        @Override
                        public net.minecraft.resources.Identifier getFlowingTexture() {
                            return flow;
                        }
                    });
                }
            }
            *///?}
            );

    /** 2.7.0: Titan's liquid methane. Light, thin, cold (94 K), never makes new sources. */
    public static final RegistryObject<FluidType> METHANE_TYPE = FLUID_TYPES.register(
            "methane", () -> new FluidType(FluidType.Properties.create()
                    .density(450)
                    .viscosity(300)
                    .temperature(94)
                    .canExtinguish(true)
                    .canConvertToSource(false))
            //? if <26.1 {
            /*{
                @Override
                public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions> consumer) {
                    consumer.accept(new net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions() {
                        private final net.minecraft.resources.Identifier still = net.minecraft.resources.Identifier
                                .fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_still");
                        private final net.minecraft.resources.Identifier flow = net.minecraft.resources.Identifier
                                .fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_flow");

                        @Override
                        public net.minecraft.resources.Identifier getStillTexture() {
                            return still;
                        }

                        @Override
                        public net.minecraft.resources.Identifier getFlowingTexture() {
                            return flow;
                        }
                    });
                }
            }
            *///?}
            );

    // 26.4: a liquid is one fluid (source and flowing are states), so Forge's properties lose the fluid pair and
    // the bucket (the bucket rides on vanilla's Fluid.Properties); the FluidType stays.
    //? if >=26.4 {
    /*private static final ForgeFlowingFluid.Properties METHANE_PROPERTIES = new ForgeFlowingFluid.Properties(
            METHANE_TYPE)
            .block(() -> za.co.neroland.nerospace.world.planet.titan.TitanContent.LIQUID_METHANE.get())
            .slopeFindDistance(4)
            .levelDecreasePerBlock(1)
            .tickRate(5);

    private static final ForgeFlowingFluid.Properties PROPERTIES = new ForgeFlowingFluid.Properties(
            ROCKET_FUEL_TYPE)
            .block(ModBlocks.ROCKET_FUEL_BLOCK)
            .slopeFindDistance(2)
            .levelDecreasePerBlock(2);
    *///?} else {
    private static final ForgeFlowingFluid.Properties METHANE_PROPERTIES = new ForgeFlowingFluid.Properties(
            METHANE_TYPE, ModFluids.METHANE, ModFluids.METHANE_FLOWING)
            .bucket(() -> za.co.neroland.nerospace.world.planet.titan.TitanContent.METHANE_BUCKET.get())
            .block(() -> za.co.neroland.nerospace.world.planet.titan.TitanContent.LIQUID_METHANE.get())
            .slopeFindDistance(4)
            .levelDecreasePerBlock(1)
            .tickRate(5);

    private static final ForgeFlowingFluid.Properties PROPERTIES = new ForgeFlowingFluid.Properties(
            ROCKET_FUEL_TYPE, ModFluids.ROCKET_FUEL, ModFluids.ROCKET_FUEL_FLOWING)
            .bucket(ModItems.ROCKET_FUEL_BUCKET)
            .block(ModBlocks.ROCKET_FUEL_BLOCK)
            .slopeFindDistance(2)
            .levelDecreasePerBlock(2);
    //?}

    public static void registerFluidTypes(BusGroup modBusGroup) {
        FLUID_TYPES.register(modBusGroup);
    }

    @Override
    public Fluid createSource() {
        //? if >=26.4 {
        /*return new ForgeFlowingFluid(
                za.co.neroland.nerospace.fluid.NerospaceLiquidFluid.properties("rocket_fuel_bucket"), PROPERTIES);
        *///?} else {
        return new ForgeFlowingFluid.Source(PROPERTIES);
        //?}
    }

    @Override
    public Fluid createFlowing() {
        //? if >=26.4 {
        /*throw new UnsupportedOperationException("26.4 has no flowing fluid");
        *///?} else {
        return new ForgeFlowingFluid.Flowing(PROPERTIES);
        //?}
    }

    @Override
    public Fluid createMethaneSource() {
        //? if >=26.4 {
        /*return new ForgeFlowingFluid(
                za.co.neroland.nerospace.fluid.NerospaceLiquidFluid.properties("methane_bucket"), METHANE_PROPERTIES);
        *///?} else {
        return new ForgeFlowingFluid.Source(METHANE_PROPERTIES);
        //?}
    }

    @Override
    public Fluid createMethaneFlowing() {
        //? if >=26.4 {
        /*throw new UnsupportedOperationException("26.4 has no flowing fluid");
        *///?} else {
        return new ForgeFlowingFluid.Flowing(METHANE_PROPERTIES);
        //?}
    }
}
