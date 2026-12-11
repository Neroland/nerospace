package za.co.neroland.nerospace.world.planet.titan;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;

import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.item.DestinationCompassItem;
import za.co.neroland.nerospace.item.NerospaceSpawnEggItem;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.registry.ModEntities;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerospace.world.planet.titan.block.MethaneLiquidBlock;
import za.co.neroland.nerospace.world.planet.titan.block.TholinSandBlock;
import za.co.neroland.nerospace.world.planet.titan.entity.DuneDrifter;
import za.co.neroland.nerospace.world.planet.titan.entity.MethaneSkimmer;

/**
 * Titan's blocks, items and creatures (2.7.0), registered through the shared providers. Nothing registers until
 * {@link #init()} loads the class (called once from the shared registry init, after {@code EuropaContent}). The
 * methane fluids themselves live in {@link ModFluids}. Titan's ore ({@code nerolandcore:clathrate_ore}) and its raw
 * drop ({@code nerolandcore:methane_clathrate}) are Neroland Core's and are only referenced by id.
 *
 * <p>Registration order is fixed: new entries are appended, never inserted.</p>
 */
public final class TitanContent {

    // --- blocks ---------------------------------------------------------------------------------
    public static final RegistryEntry<Block> TITAN_ICE = block("titan_ice", Block::new,
            p -> p.mapColor(MapColor.ICE).strength(1.5F, 6.0F).requiresCorrectToolForDrops()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.GLASS));
                    //?} else {
                    /*.sound(SoundType.GLASS));
                    *///?}

    public static final RegistryEntry<TholinSandBlock> THOLIN_SAND = block("tholin_sand", TholinSandBlock::new,
            //? if >=26.4 {
            p -> p.mapColor(MapColor.COLOR_ORANGE).strength(0.5F).sound(BlockSoundSets.SAND));
            //?} else {
            /*p -> p.mapColor(MapColor.COLOR_ORANGE).strength(0.5F).sound(SoundType.SAND));
            *///?}

    public static final RegistryEntry<Block> THOLIN_SANDSTONE = block("tholin_sandstone", Block::new,
            p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.8F).requiresCorrectToolForDrops()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.STONE));
                    //?} else {
                    /*.sound(SoundType.STONE));
                    *///?}

    public static final RegistryEntry<Block> METHANE_FROST = block("methane_frost", Block::new,
            p -> p.mapColor(MapColor.SNOW).strength(0.5F).friction(TitanNumbers.FROST_FRICTION)
                    //? if >=26.4 {
                    .sound(BlockSoundSets.GLASS));
                    //?} else {
                    /*.sound(SoundType.GLASS));
                    *///?}

    public static final RegistryEntry<Block> CRYOLAVA_ROCK = block("cryolava_rock", Block::new,
            p -> p.mapColor(MapColor.TERRACOTTA_GREEN).strength(2.0F, 6.0F).requiresCorrectToolForDrops()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.BASALT));
                    //?} else {
                    /*.sound(SoundType.BASALT));
                    *///?}

    public static final RegistryEntry<Block> THOLIN_BRICKS = block("tholin_bricks", Block::new,
            p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5F, 6.0F).requiresCorrectToolForDrops()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.STONE));
                    //?} else {
                    /*.sound(SoundType.STONE));
                    *///?}

    public static final RegistryEntry<StairBlock> THOLIN_BRICK_STAIRS = block("tholin_brick_stairs",
            p -> new StairBlock(THOLIN_BRICKS.get().defaultBlockState(), p),
            p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5F, 6.0F).requiresCorrectToolForDrops()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.STONE));
                    //?} else {
                    /*.sound(SoundType.STONE));
                    *///?}

    public static final RegistryEntry<SlabBlock> THOLIN_BRICK_SLAB = block("tholin_brick_slab", SlabBlock::new,
            p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5F, 6.0F).requiresCorrectToolForDrops()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.STONE));
                    //?} else {
                    /*.sound(SoundType.STONE));
                    *///?}

    public static final RegistryEntry<WallBlock> THOLIN_BRICK_WALL = block("tholin_brick_wall", WallBlock::new,
            p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5F, 6.0F).requiresCorrectToolForDrops()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.STONE).forceSolidOn());
                    //?} else {
                    /*.sound(SoundType.STONE).forceSolidOn());
                    *///?}

    public static final RegistryEntry<Block> TITAN_ICE_BRICKS = block("titan_ice_bricks", Block::new,
            p -> p.mapColor(MapColor.ICE).strength(1.5F, 6.0F).requiresCorrectToolForDrops()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.GLASS));
                    //?} else {
                    /*.sound(SoundType.GLASS));
                    *///?}

    public static final RegistryEntry<Block> CUT_TITAN_ICE = block("cut_titan_ice", Block::new,
            p -> p.mapColor(MapColor.ICE).strength(1.5F, 6.0F).requiresCorrectToolForDrops()
                    //? if >=26.4 {
                    .sound(BlockSoundSets.GLASS));
                    //?} else {
                    /*.sound(SoundType.GLASS));
                    *///?}

    /** The methane fluid's world block (placed by the bucket and by worldgen). No item of its own. */
    public static final RegistryEntry<MethaneLiquidBlock> LIQUID_METHANE = block("liquid_methane",
            p -> new MethaneLiquidBlock((FlowingFluid) ModFluids.METHANE.get(), p),
            p -> p.mapColor(MapColor.TERRACOTTA_BROWN).replaceable().noCollision().strength(100.0F)
                    .noLootTable());

    // --- block items ----------------------------------------------------------------------------
    public static final RegistryEntry<BlockItem> TITAN_ICE_ITEM = blockItem("titan_ice", TITAN_ICE);
    public static final RegistryEntry<BlockItem> THOLIN_SAND_ITEM = blockItem("tholin_sand", THOLIN_SAND);
    public static final RegistryEntry<BlockItem> THOLIN_SANDSTONE_ITEM = blockItem("tholin_sandstone", THOLIN_SANDSTONE);
    public static final RegistryEntry<BlockItem> METHANE_FROST_ITEM = blockItem("methane_frost", METHANE_FROST);
    public static final RegistryEntry<BlockItem> CRYOLAVA_ROCK_ITEM = blockItem("cryolava_rock", CRYOLAVA_ROCK);
    public static final RegistryEntry<BlockItem> THOLIN_BRICKS_ITEM = blockItem("tholin_bricks", THOLIN_BRICKS);
    public static final RegistryEntry<BlockItem> THOLIN_BRICK_STAIRS_ITEM = blockItem("tholin_brick_stairs",
            THOLIN_BRICK_STAIRS);
    public static final RegistryEntry<BlockItem> THOLIN_BRICK_SLAB_ITEM = blockItem("tholin_brick_slab", THOLIN_BRICK_SLAB);
    public static final RegistryEntry<BlockItem> THOLIN_BRICK_WALL_ITEM = blockItem("tholin_brick_wall", THOLIN_BRICK_WALL);
    public static final RegistryEntry<BlockItem> TITAN_ICE_BRICKS_ITEM = blockItem("titan_ice_bricks", TITAN_ICE_BRICKS);
    public static final RegistryEntry<BlockItem> CUT_TITAN_ICE_ITEM = blockItem("cut_titan_ice", CUT_TITAN_ICE);

    // --- items ----------------------------------------------------------------------------------
    /** Places liquid methane; pipes and Fuel Tanks also move and store the fluid. */
    public static final RegistryEntry<BucketItem> METHANE_BUCKET = ModItems.ITEMS.register("methane_bucket",
            key -> new BucketItem(ModFluids.METHANE.get(),
                    new Item.Properties().setId(key).stacksTo(1).craftRemainder(Items.BUCKET)));
    /** Ground from Tholin Sand in the Nerosium Grinder. */
    public static final RegistryEntry<Item> THOLIN_RESIN = item("tholin_resin", Item::new);
    /** Creative-only compass to Titan, like the other destination compasses. No recipe. */
    public static final RegistryEntry<Item> TITAN_COMPASS = ModItems.ITEMS.register("titan_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.TITAN_LEVEL));

    // --- entities -------------------------------------------------------------------------------
    /** Lake-surface glider of the methane seas and their frost shores. */
    public static final RegistryEntry<EntityType<MethaneSkimmer>> METHANE_SKIMMER = ModEntities.ENTITY_TYPES.register(
            "methane_skimmer", key -> EntityType.Builder.<MethaneSkimmer>of(MethaneSkimmer::new,
                    MobCategory.CREATURE).sized(1.0F, 0.5F).eyeHeight(0.3F).clientTrackingRange(8).build(key));
    public static final RegistryEntry<Item> METHANE_SKIMMER_SPAWN_EGG = ModItems.ITEMS.register(
            "methane_skimmer_spawn_egg", key -> new NerospaceSpawnEggItem(new Item.Properties().setId(key),
                    METHANE_SKIMMER));
    /** Wind-borne puffball that drifts low over the tholin dunes. */
    public static final RegistryEntry<EntityType<DuneDrifter>> DUNE_DRIFTER = ModEntities.ENTITY_TYPES.register(
            "dune_drifter", key -> EntityType.Builder.<DuneDrifter>of(DuneDrifter::new,
                    MobCategory.CREATURE).sized(0.8F, 1.0F).eyeHeight(0.6F).clientTrackingRange(8).build(key));
    public static final RegistryEntry<Item> DUNE_DRIFTER_SPAWN_EGG = ModItems.ITEMS.register(
            "dune_drifter_spawn_egg", key -> new NerospaceSpawnEggItem(new Item.Properties().setId(key),
                    DUNE_DRIFTER));

    private TitanContent() {
    }

    /** Forces class load, which registers everything above. */
    public static void init() {
    }

    /** Creative order: the crust and dune blocks, the frost and cryolava, the building sets, then items. */
    public static List<Supplier<? extends ItemLike>> creativeContents() {
        return List.of(TITAN_ICE_ITEM, THOLIN_SAND_ITEM, THOLIN_SANDSTONE_ITEM, METHANE_FROST_ITEM,
                CRYOLAVA_ROCK_ITEM, THOLIN_BRICKS_ITEM, THOLIN_BRICK_STAIRS_ITEM, THOLIN_BRICK_SLAB_ITEM,
                THOLIN_BRICK_WALL_ITEM, TITAN_ICE_BRICKS_ITEM, CUT_TITAN_ICE_ITEM, METHANE_BUCKET, THOLIN_RESIN);
    }

    private static <B extends Block> RegistryEntry<B> block(String name,
            Function<BlockBehaviour.Properties, B> factory, UnaryOperator<BlockBehaviour.Properties> props) {
        return ModBlocks.BLOCKS.register(name, (ResourceKey<Block> key) ->
                factory.apply(props.apply(BlockBehaviour.Properties.of().setId(key))));
    }

    private static RegistryEntry<BlockItem> blockItem(String name, RegistryEntry<? extends Block> block) {
        return ModItems.ITEMS.register(name, key -> new BlockItem(block.get(), new Item.Properties().setId(key)));
    }

    private static <I extends Item> RegistryEntry<I> item(String name, Function<Item.Properties, I> factory) {
        return ModItems.ITEMS.register(name, key -> factory.apply(new Item.Properties().setId(key)));
    }
}
