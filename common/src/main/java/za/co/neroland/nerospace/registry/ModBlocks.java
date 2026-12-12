package za.co.neroland.nerospace.registry;

import java.util.function.UnaryOperator;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.fluid.RocketFuelLiquidBlock;
import za.co.neroland.nerospace.machine.CombustionGeneratorBlock;
import za.co.neroland.nerospace.machine.FuelRefineryBlock;
import za.co.neroland.nerospace.machine.FuelTankBlock;
import za.co.neroland.nerospace.machine.NerosiumGrinderBlock;
import za.co.neroland.nerospace.machine.OxygenGeneratorBlock;
import za.co.neroland.nerospace.machine.PassiveGeneratorBlock;
import za.co.neroland.nerospace.machine.HydrationModuleBlock;
import za.co.neroland.nerospace.machine.SolarPanelBlock;
import za.co.neroland.nerospace.machine.TerraformMonitorBlock;
import za.co.neroland.nerospace.machine.TerraformerBlock;
import za.co.neroland.nerospace.machine.bore.TunnelBoreBlock;
import za.co.neroland.nerospace.machine.quarry.MinerTier;
import za.co.neroland.nerospace.machine.quarry.QuarryControllerBlock;
import za.co.neroland.nerospace.machine.quarry.QuarryFrameBlock;
import za.co.neroland.nerospace.machine.quarry.QuarryLandmarkBlock;
import za.co.neroland.nerospace.meteor.MeteorCoreBlock;
import za.co.neroland.nerospace.pipe.UniversalPipeBlock;
import za.co.neroland.nerospace.progression.StarGuideBlock;
import za.co.neroland.nerospace.rocket.LaunchControllerBlock;
import za.co.neroland.nerospace.rocket.LaunchControllerPartBlock;
import za.co.neroland.nerospace.rocket.LaunchGantryBlock;
import za.co.neroland.nerospace.rocket.DockingPortBlock;
import za.co.neroland.nerospace.rocket.LandingPodBlock;
import za.co.neroland.nerospace.rocket.StationCoreBlock;
import za.co.neroland.nerospace.rocket.RocketLaunchPadBlock;
import za.co.neroland.nerospace.village.VillageCoreBlock;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/**
 * Block registrations shared by both loaders, registered through
 * {@link RegistrationProvider}. Properties are configured via a
 * {@link UnaryOperator} (mirrors the root project's style), so per-block
 * variations (light level, tool requirement) stay inline.
 */
public final class ModBlocks {

    public static final RegistrationProvider<Block> BLOCKS =
            RegistrationProvider.get(Registries.BLOCK, NerospaceCommon.MOD_ID);

    // --- Ores / materials ---------------------------------------------------
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:nerosium_ore}). */
    public static final RegistryEntry<Block> NEROSIUM_ORE =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.NEROSIUM_ORE);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:deepslate_nerosium_ore}). */
    public static final RegistryEntry<Block> DEEPSLATE_NEROSIUM_ORE =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.DEEPSLATE_NEROSIUM_ORE);
    public static final RegistryEntry<Block> NEROSIUM_BLOCK = block("nerosium_block",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
            *///?}
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:raw_nerosium_block}). */
    public static final RegistryEntry<Block> RAW_NEROSIUM_BLOCK =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.RAW_NEROSIUM_BLOCK);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:nerosteel_ore}). */
    public static final RegistryEntry<Block> NEROSTEEL_ORE =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.NEROSTEEL_ORE);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:xertz_quartz_ore}). */
    public static final RegistryEntry<Block> XERTZ_QUARTZ_ORE =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.XERTZ_QUARTZ_ORE);
    public static final RegistryEntry<Block> NEROSTEEL_BLOCK = block("nerosteel_block",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_GRAY).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_GRAY).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
            *///?}
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:cindrite_ore}). */
    public static final RegistryEntry<Block> CINDRITE_ORE =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.CINDRITE_ORE);
    public static final RegistryEntry<Block> CINDRITE_BLOCK = block("cindrite_block",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_RED).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_RED).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
            *///?}
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:glacite_ore}). */
    public static final RegistryEntry<Block> GLACITE_ORE =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.GLACITE_ORE);
    public static final RegistryEntry<Block> GLACITE_BLOCK = block("glacite_block",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
            *///?}

    // --- Station + alien decorative + meteor --------------------------------
    public static final RegistryEntry<Block> STATION_FLOOR = block("station_floor",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.METAL).strength(4.0F, 12.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
            //?} else {
            /*p -> p.mapColor(MapColor.METAL).strength(4.0F, 12.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
            *///?}
    /** A {@link za.co.neroland.nerospace.rocket.StationWallBlock} so a finished Tier 3 pad ring is announced. */
    public static final RegistryEntry<Block> STATION_WALL = BLOCKS.register("station_wall",
            key -> new za.co.neroland.nerospace.rocket.StationWallBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_LIGHT_GRAY).strength(4.0F, 12.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL)));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL)));
                    *///?}
    public static final RegistryEntry<Block> ALIEN_BRICKS = block("alien_bricks",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
            *///?}
    public static final RegistryEntry<Block> CRACKED_ALIEN_BRICKS = block("cracked_alien_bricks",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
            *///?}
    public static final RegistryEntry<Block> ALIEN_TILE = block("alien_tile",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
            *///?}
    public static final RegistryEntry<Block> ALIEN_PILLAR = block("alien_pillar",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
            *///?}
    public static final RegistryEntry<Block> ALIEN_LAMP = block("alien_lamp",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).lightLevel(s -> 15).sound(BlockSoundSets.METAL));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).lightLevel(s -> 15).sound(SoundType.METAL));
            *///?}
    public static final RegistryEntry<Block> ALIEN_CRYSTAL_BLOCK = block("alien_crystal_block",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.EMERALD).strength(1.5F, 6.0F).lightLevel(s -> 12).sound(BlockSoundSets.AMETHYST_BLOCK));
            //?} else {
            /*p -> p.mapColor(MapColor.EMERALD).strength(1.5F, 6.0F).lightLevel(s -> 12).sound(SoundType.AMETHYST));
            *///?}
    public static final RegistryEntry<VillageCoreBlock> VILLAGE_CORE = BLOCKS.register("village_core",
            key -> new VillageCoreBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.EMERALD).strength(2.0F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().lightLevel(s -> 10).sound(BlockSoundSets.AMETHYST_BLOCK)));
                    //?} else {
                    /*.requiresCorrectToolForDrops().lightLevel(s -> 10).sound(SoundType.AMETHYST)));
                    *///?}
    public static final RegistryEntry<Block> METEOR_ROCK = block("meteor_rock",
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(3.0F, 4.0F).requiresCorrectToolForDrops().lightLevel(s -> 3).sound(BlockSoundSets.STONE));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_BLACK).strength(3.0F, 4.0F).requiresCorrectToolForDrops().lightLevel(s -> 3).sound(SoundType.STONE));
            *///?}
    /** The glowing, loot-bearing core at a crater's centre. World-generated only (no block item); breaking it spills the rolled loot. */
    public static final RegistryEntry<MeteorCoreBlock> METEOR_CORE = BLOCKS.register("meteor_core",
            key -> new MeteorCoreBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_BLACK).strength(4.0F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().lightLevel(s -> 9).sound(BlockSoundSets.AMETHYST_BLOCK)));
                    //?} else {
                    /*.requiresCorrectToolForDrops().lightLevel(s -> 9).sound(SoundType.AMETHYST)));
                    *///?}

    /** The founded-station anchor. Placed only by founding (no block item / loot table); breaking it pops the charter. */
    public static final RegistryEntry<StationCoreBlock> STATION_CORE = BLOCKS.register("station_core",
            key -> new StationCoreBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_CYAN).strength(-1.0F, 3_600_000.0F)
                    //? if >=26.4 {
                    .lightLevel(s -> 12).sound(BlockSoundSets.METAL).noLootTable()));
                    //?} else {
                    /*.lightLevel(s -> 12).sound(SoundType.METAL).noLootTable()));
                    *///?}

    public static final RegistryEntry<CombustionGeneratorBlock> COMBUSTION_GENERATOR = BLOCKS.register("combustion_generator",
            key -> new CombustionGeneratorBlock(BlockBehaviour.Properties.of()
                    .setId(key)
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.METAL)
                    //?} else {
                    /*.sound(SoundType.METAL)
                    *///?}
                    .noOcclusion()));


    public static final RegistryEntry<NerosiumGrinderBlock> NEROSIUM_GRINDER = BLOCKS.register("nerosium_grinder",
            key -> new NerosiumGrinderBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}


    public static final RegistryEntry<PassiveGeneratorBlock> PASSIVE_GENERATOR = BLOCKS.register("passive_generator",
            key -> new PassiveGeneratorBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}


    public static final RegistryEntry<UniversalPipeBlock> UNIVERSAL_PIPE = BLOCKS.register("universal_pipe",
            key -> new UniversalPipeBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(1.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}


    public static final RegistryEntry<OxygenGeneratorBlock> OXYGEN_GENERATOR = BLOCKS.register("oxygen_generator",
            key -> new OxygenGeneratorBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<TerraformerBlock> TERRAFORMER = BLOCKS.register("terraformer",
            key -> new TerraformerBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_GREEN).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().lightLevel(s -> 6).sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().lightLevel(s -> 6).sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<HydrationModuleBlock> HYDRATION_MODULE = BLOCKS.register("hydration_module",
            key -> new HydrationModuleBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().lightLevel(s -> 4).sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().lightLevel(s -> 4).sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<TerraformMonitorBlock> TERRAFORM_MONITOR = BLOCKS.register("terraform_monitor",
            key -> new TerraformMonitorBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_GREEN).strength(3.0F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().lightLevel(s -> 7).sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().lightLevel(s -> 7).sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<StarGuideBlock> STAR_GUIDE = BLOCKS.register("star_guide",
            key -> new StarGuideBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_PURPLE).strength(3.0F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().lightLevel(s -> 7).sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().lightLevel(s -> 7).sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<SolarPanelBlock> SOLAR_PANEL = BLOCKS.register("solar_panel",
            key -> new SolarPanelBlock(za.co.neroland.nerospace.machine.SolarTier.TIER_1, BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_BLUE).strength(2.0F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<SolarPanelBlock> SOLAR_PANEL_T2 = BLOCKS.register("solar_panel_t2",
            key -> new SolarPanelBlock(za.co.neroland.nerospace.machine.SolarTier.TIER_2, BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_MAGENTA).strength(2.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<SolarPanelBlock> SOLAR_PANEL_T3 = BLOCKS.register("solar_panel_t3",
            key -> new SolarPanelBlock(za.co.neroland.nerospace.machine.SolarTier.TIER_3, BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.GOLD).strength(3.0F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    // --- Fuel machines ------------------------------------------------------
    public static final RegistryEntry<FuelTankBlock> FUEL_TANK = BLOCKS.register("fuel_tank",
            key -> new FuelTankBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<FuelRefineryBlock> FUEL_REFINERY = BLOCKS.register("fuel_refinery",
            key -> new FuelRefineryBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    // --- Quarry -------------------------------------------------------------
    public static final RegistryEntry<QuarryControllerBlock> QUARRY_CONTROLLER = BLOCKS.register("quarry_controller",
            key -> new QuarryControllerBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion(), MinerTier.TIER_1));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion(), MinerTier.TIER_1));
                    *///?}

    public static final RegistryEntry<QuarryFrameBlock> QUARRY_FRAME = BLOCKS.register("quarry_frame",
            key -> new QuarryFrameBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(1.5F, 6.0F)
                    //? if >=26.4 {
                    .sound(BlockSoundSets.METAL).lightLevel(s -> 7).noOcclusion()));
                    //?} else {
                    /*.sound(SoundType.METAL).lightLevel(s -> 7).noOcclusion()));
                    *///?}

    public static final RegistryEntry<QuarryLandmarkBlock> QUARRY_LANDMARK = BLOCKS.register("quarry_landmark",
            key -> new QuarryLandmarkBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_RED).strength(1.0F, 3.0F)
                    //? if >=26.4 {
                    .sound(BlockSoundSets.METAL).lightLevel(s -> 7).noOcclusion()));
                    //?} else {
                    /*.sound(SoundType.METAL).lightLevel(s -> 7).noOcclusion()));
                    *///?}

    // --- Tunnel Bore (horizontal miner; shares the quarry's MinerTier) --------
    public static final RegistryEntry<TunnelBoreBlock> TUNNEL_BORE = BLOCKS.register("tunnel_bore",
            key -> new TunnelBoreBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion(), MinerTier.TIER_1));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion(), MinerTier.TIER_1));
                    *///?}

    public static final RegistryEntry<TunnelBoreBlock> TUNNEL_BORE_T2 = BLOCKS.register("tunnel_bore_t2",
            key -> new TunnelBoreBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_MAGENTA).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion(), MinerTier.TIER_2));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion(), MinerTier.TIER_2));
                    *///?}

    public static final RegistryEntry<TunnelBoreBlock> TUNNEL_BORE_T3 = BLOCKS.register("tunnel_bore_t3",
            key -> new TunnelBoreBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.GOLD).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion(), MinerTier.TIER_3));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion(), MinerTier.TIER_3));
                    *///?}

    // --- Rockets ------------------------------------------------------------
    public static final RegistryEntry<RocketLaunchPadBlock> ROCKET_LAUNCH_PAD = BLOCKS.register("rocket_launch_pad",
            key -> new RocketLaunchPadBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(3.0F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    /** Cargo Pad: a launch-pad plate with a hold, fuel buffer and route selector (docs/CARGO-ROCKETS.md). */
    public static final RegistryEntry<za.co.neroland.nerospace.route.CargoPadBlock> CARGO_PAD = BLOCKS.register("cargo_pad",
            key -> new za.co.neroland.nerospace.route.CargoPadBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(3.0F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<LaunchGantryBlock> LAUNCH_GANTRY = BLOCKS.register("launch_gantry",
            key -> new LaunchGantryBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.METAL).strength(3.0F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<LaunchControllerBlock> LAUNCH_CONTROLLER = BLOCKS.register("launch_controller",
            key -> new LaunchControllerBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_BLACK).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noLootTable()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noLootTable()));
                    *///?}

    /** Solid filler cube of the Launch Controller multiblock (3×2). Not a separate item. */
    public static final RegistryEntry<LaunchControllerPartBlock> LAUNCH_CONTROLLER_PART = BLOCKS.register("launch_controller_part",
            key -> new LaunchControllerPartBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_BLACK).strength(3.5F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noLootTable()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noLootTable()));
                    *///?}

    public static final RegistryEntry<LandingPodBlock> LANDING_POD = BLOCKS.register("landing_pod",
            key -> new LandingPodBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3.0F, 6.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    public static final RegistryEntry<za.co.neroland.nerospace.suit.SuitFabricatorBlock> SUIT_FABRICATOR =
            BLOCKS.register("suit_fabricator", key -> new za.co.neroland.nerospace.suit.SuitFabricatorBlock(
                    BlockBehaviour.Properties.of().setId(key).mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                            //? if >=26.4 {
                            .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                            //?} else {
                            /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                            *///?}

    public static final RegistryEntry<za.co.neroland.nerospace.suit.SuitDockBlock> SUIT_DOCK =
            BLOCKS.register("suit_dock", key -> new za.co.neroland.nerospace.suit.SuitDockBlock(
                    BlockBehaviour.Properties.of().setId(key).mapColor(MapColor.COLOR_CYAN).strength(3.0F, 6.0F)
                            //? if >=26.4 {
                            .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                            //?} else {
                            /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                            *///?}

    public static final RegistryEntry<DockingPortBlock> DOCKING_PORT = BLOCKS.register("docking_port",
            key -> new DockingPortBlock(BlockBehaviour.Properties.of()
                    .setId(key).mapColor(MapColor.COLOR_CYAN).strength(3.5F, 8.0F)
                    //? if >=26.4 {
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL).noOcclusion()));
                    //?} else {
                    /*.requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()));
                    *///?}

    // Rocket fuel world block (placed by the bucket). LiquidBlock holds the source fluid, resolved
    // lazily on NeoForge / after ModFluids.init() on Fabric — hence ModFluids registers first.
    public static final RegistryEntry<RocketFuelLiquidBlock> ROCKET_FUEL_BLOCK = BLOCKS.register("rocket_fuel",
            key -> new RocketFuelLiquidBlock((FlowingFluid) ModFluids.ROCKET_FUEL.get(),
                    BlockBehaviour.Properties.of().setId(key)
                            .mapColor(MapColor.COLOR_ORANGE).replaceable().noCollision()
                            .strength(100.0F).noLootTable()));

    private static RegistryEntry<Block> block(String name, UnaryOperator<BlockBehaviour.Properties> props) {
        return BLOCKS.register(name, key -> new Block(props.apply(BlockBehaviour.Properties.of().setId(key))));
    }

    private ModBlocks() {
    }

    public static void init() {
    }
}
