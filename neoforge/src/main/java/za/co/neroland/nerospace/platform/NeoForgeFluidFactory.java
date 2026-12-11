package za.co.neroland.nerospace.platform;

import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
//? if <26.4 {
/*import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
*///?}

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModItems;

/**
 * NeoForge {@link FluidFactory}: the rocket-fuel fluid as a {@link BaseFlowingFluid} backed by a
 * registered {@link FluidType} (NeoForge's per-fluid metadata carrier). The {@code FluidType}
 * DeferredRegister is attached to the mod bus from the loader entry point via
 * {@link #registerFluidTypes(IEventBus)}. The {@link BaseFlowingFluid.Properties} reference the
 * common fluid/bucket/block holders (all lazily-resolved {@code Supplier}s), so registration order
 * across the separate registries is not a concern.
 */
public final class NeoForgeFluidFactory implements FluidFactory {

    // 26.4 has no FluidType: a liquid is one fluid, and NeoForge's extended traits ride on Fluid.Properties.
    //? if <26.4 {
    /*private static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, NerospaceCommon.MOD_ID);

    public static final DeferredHolder<FluidType, FluidType> ROCKET_FUEL_TYPE = FLUID_TYPES.register(
            "rocket_fuel", () -> new FluidType(FluidType.Properties.create()
                    .density(1200)
                    .viscosity(1500)
                    .canConvertToSource(false))
                    //? if <1.21 {
                    /^{
                        @Override
                        public void initializeClient(java.util.function.Consumer<
                                net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions> consumer) {
                            consumer.accept(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
                                @Override
                                public net.minecraft.resources.ResourceLocation getStillTexture() {
                                    return new net.minecraft.resources.ResourceLocation(NerospaceCommon.MOD_ID, "block/rocket_fuel_still");
                                }

                                @Override
                                public net.minecraft.resources.ResourceLocation getFlowingTexture() {
                                    return new net.minecraft.resources.ResourceLocation(NerospaceCommon.MOD_ID, "block/rocket_fuel_flow");
                                }
                            });
                        }
                    }
                    ^///?}
            );

    /^* 2.7.0: Titan's liquid methane. Light (about 0.45 of water), thin, cold (94 K), never makes new sources. ^/
    public static final DeferredHolder<FluidType, FluidType> METHANE_TYPE = FLUID_TYPES.register(
            "methane", () -> new FluidType(FluidType.Properties.create()
                    .density(450)
                    .viscosity(300)
                    .temperature(94)
                    .canExtinguish(true)
                    .canConvertToSource(false))
                    //? if <1.21 {
                    /^{
                        @Override
                        public void initializeClient(java.util.function.Consumer<
                                net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions> consumer) {
                            consumer.accept(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
                                @Override
                                public net.minecraft.resources.ResourceLocation getStillTexture() {
                                    return new net.minecraft.resources.ResourceLocation(NerospaceCommon.MOD_ID, "block/methane_still");
                                }

                                @Override
                                public net.minecraft.resources.ResourceLocation getFlowingTexture() {
                                    return new net.minecraft.resources.ResourceLocation(NerospaceCommon.MOD_ID, "block/methane_flow");
                                }
                            });
                        }
                    }
                    ^///?}
            );

    private static final BaseFlowingFluid.Properties METHANE_PROPERTIES = new BaseFlowingFluid.Properties(
            METHANE_TYPE, ModFluids.METHANE, ModFluids.METHANE_FLOWING)
            .bucket(() -> za.co.neroland.nerospace.world.planet.titan.TitanContent.METHANE_BUCKET.get())
            .block(() -> za.co.neroland.nerospace.world.planet.titan.TitanContent.LIQUID_METHANE.get())
            .slopeFindDistance(4)
            .levelDecreasePerBlock(1)
            .tickRate(5);

    private static final BaseFlowingFluid.Properties PROPERTIES = new BaseFlowingFluid.Properties(
            ROCKET_FUEL_TYPE, ModFluids.ROCKET_FUEL, ModFluids.ROCKET_FUEL_FLOWING)
            .bucket(ModItems.ROCKET_FUEL_BUCKET)
            .block(ModBlocks.ROCKET_FUEL_BLOCK)
            .slopeFindDistance(2)
            .levelDecreasePerBlock(2);
    *///?}

    /** Attach the FluidType DeferredRegister to the mod event bus (call from the entry point). */
    public static void registerFluidTypes(IEventBus modEventBus) {
        //? if <26.4 {
        /*FLUID_TYPES.register(modEventBus);
        *///?}
    }

    @Override
    public Fluid createSource() {
        //? if >=26.4 {
        return new za.co.neroland.nerospace.fluid.NerospaceLiquidFluid(za.co.neroland.nerospace.fluid.NerospaceLiquidFluid.properties("rocket_fuel_bucket")
                .descriptionId("fluid_type.nerospace.rocket_fuel"), ModBlocks.ROCKET_FUEL_BLOCK, 2, 2, 5);
        //?} else {
        /*return new BaseFlowingFluid.Source(PROPERTIES);
        *///?}
    }

    @Override
    public Fluid createFlowing() {
        //? if >=26.4 {
        throw new UnsupportedOperationException("26.4 has no flowing fluid");
        //?} else {
        /*return new BaseFlowingFluid.Flowing(PROPERTIES);
        *///?}
    }

    @Override
    public Fluid createMethaneSource() {
        //? if >=26.4 {
        return new za.co.neroland.nerospace.fluid.NerospaceLiquidFluid(za.co.neroland.nerospace.fluid.NerospaceLiquidFluid.properties("methane_bucket")
                .descriptionId("fluid_type.nerospace.methane").canExtinguish(true),
                za.co.neroland.nerospace.world.planet.titan.TitanContent.LIQUID_METHANE, 4, 1, 5);
        //?} else {
        /*return new BaseFlowingFluid.Source(METHANE_PROPERTIES);
        *///?}
    }

    @Override
    public Fluid createMethaneFlowing() {
        //? if >=26.4 {
        throw new UnsupportedOperationException("26.4 has no flowing fluid");
        //?} else {
        /*return new BaseFlowingFluid.Flowing(METHANE_PROPERTIES);
        *///?}
    }
}
