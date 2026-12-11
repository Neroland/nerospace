package za.co.neroland.nerospace.world.planet.solar;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import za.co.neroland.nerospace.item.DestinationCompassItem;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerospace.suit.SuitIds;
import za.co.neroland.nerospace.suit.SuitModuleItem;

/**
 * Crust blocks, bricks and compasses for the solar-system worlds. Appended after Titan so earlier raw ids stay put.
 * Each world's ore is Neroland Core's (1.29.0+) and is only named by id, like Titan's clathrate ore.
 */
public final class SolarContent {

    //? if >=26.4 {
    public static final RegistryEntry<Block> SCORCHED_BASALT = block("scorched_basalt", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.BASALT));
    //?} else {
    /*public static final RegistryEntry<Block> SCORCHED_BASALT = block("scorched_basalt", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.BASALT));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> SUNBAKED_REGOLITH = block("sunbaked_regolith", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.6F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> SUNBAKED_REGOLITH = block("sunbaked_regolith", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.6F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> CALORIS_GLASS = block("caloris_glass", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.BASALT));
    //?} else {
    /*public static final RegistryEntry<Block> CALORIS_GLASS = block("caloris_glass", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.BASALT));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> SCORCHED_BRICKS = block("scorched_bricks", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> SCORCHED_BRICKS = block("scorched_bricks", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> VENUS_BASALT = block("venus_basalt", Block::new, p -> p.mapColor(MapColor.COLOR_YELLOW).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> VENUS_BASALT = block("venus_basalt", Block::new, p -> p.mapColor(MapColor.COLOR_YELLOW).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> ACID_CRUST = block("acid_crust", Block::new, p -> p.mapColor(MapColor.COLOR_YELLOW).strength(0.6F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> ACID_CRUST = block("acid_crust", Block::new, p -> p.mapColor(MapColor.COLOR_YELLOW).strength(0.6F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> PYRITE_SAND = block("pyrite_sand", Block::new, p -> p.mapColor(MapColor.COLOR_YELLOW).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> PYRITE_SAND = block("pyrite_sand", Block::new, p -> p.mapColor(MapColor.COLOR_YELLOW).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> PYRITE_BRICKS = block("pyrite_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_YELLOW).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> PYRITE_BRICKS = block("pyrite_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_YELLOW).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> METALLIC_HYDROGEN = block("metallic_hydrogen", Block::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
    //?} else {
    /*public static final RegistryEntry<Block> METALLIC_HYDROGEN = block("metallic_hydrogen", Block::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> AMMONIA_CLOUDSTONE = block("ammonia_cloudstone", Block::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(0.6F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
    //?} else {
    /*public static final RegistryEntry<Block> AMMONIA_CLOUDSTONE = block("ammonia_cloudstone", Block::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(0.6F).requiresCorrectToolForDrops().sound(SoundType.METAL));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> RED_SPOT_STONE = block("red_spot_stone", Block::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));
    //?} else {
    /*public static final RegistryEntry<Block> RED_SPOT_STONE = block("red_spot_stone", Block::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> BAND_BRICKS = block("band_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> BAND_BRICKS = block("band_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> SATURN_ICE = block("saturn_ice", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> SATURN_ICE = block("saturn_ice", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> RING_DUST_STONE = block("ring_dust_stone", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).strength(0.6F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> RING_DUST_STONE = block("ring_dust_stone", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).strength(0.6F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> GOLD_HAZE_ROCK = block("gold_haze_rock", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> GOLD_HAZE_ROCK = block("gold_haze_rock", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> RING_BRICKS = block("ring_bricks", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> RING_BRICKS = block("ring_bricks", Block::new, p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> URANUS_ICE = block("uranus_ice", Block::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.GLASS));
    //?} else {
    /*public static final RegistryEntry<Block> URANUS_ICE = block("uranus_ice", Block::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.GLASS));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> METHANE_SLATE = block("methane_slate", Block::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(0.6F).requiresCorrectToolForDrops().sound(BlockSoundSets.GLASS));
    //?} else {
    /*public static final RegistryEntry<Block> METHANE_SLATE = block("methane_slate", Block::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(0.6F).requiresCorrectToolForDrops().sound(SoundType.GLASS));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> CYAN_CLOUDSTONE = block("cyan_cloudstone", Block::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.GLASS));
    //?} else {
    /*public static final RegistryEntry<Block> CYAN_CLOUDSTONE = block("cyan_cloudstone", Block::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.GLASS));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> CYAN_BRICKS = block("cyan_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> CYAN_BRICKS = block("cyan_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> NEPTUNE_ICE = block("neptune_ice", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE));
    //?} else {
    /*public static final RegistryEntry<Block> NEPTUNE_ICE = block("neptune_ice", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> WIND_RIDGE_STONE = block("wind_ridge_stone", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(0.6F).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE));
    //?} else {
    /*public static final RegistryEntry<Block> WIND_RIDGE_STONE = block("wind_ridge_stone", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(0.6F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> DARK_STORM_BASALT = block("dark_storm_basalt", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE));
    //?} else {
    /*public static final RegistryEntry<Block> DARK_STORM_BASALT = block("dark_storm_basalt", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> STORM_BRICKS = block("storm_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> STORM_BRICKS = block("storm_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> NITROGEN_ICE = block("nitrogen_ice", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.GLASS));
    //?} else {
    /*public static final RegistryEntry<Block> NITROGEN_ICE = block("nitrogen_ice", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.GLASS));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> THOLIN_FROST = block("tholin_frost", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.6F).requiresCorrectToolForDrops().sound(BlockSoundSets.GLASS));
    //?} else {
    /*public static final RegistryEntry<Block> THOLIN_FROST = block("tholin_frost", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.6F).requiresCorrectToolForDrops().sound(SoundType.GLASS));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> PLUTO_ROCK = block("pluto_rock", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.GLASS));
    //?} else {
    /*public static final RegistryEntry<Block> PLUTO_ROCK = block("pluto_rock", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.GLASS));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> NITROGEN_BRICKS = block("nitrogen_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> NITROGEN_BRICKS = block("nitrogen_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> GANYMEDE_ICE = block("ganymede_ice", Block::new, p -> p.mapColor(MapColor.COLOR_GRAY).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> GANYMEDE_ICE = block("ganymede_ice", Block::new, p -> p.mapColor(MapColor.COLOR_GRAY).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> GROOVED_TERRAIN = block("grooved_terrain", Block::new, p -> p.mapColor(MapColor.COLOR_GRAY).strength(0.6F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> GROOVED_TERRAIN = block("grooved_terrain", Block::new, p -> p.mapColor(MapColor.COLOR_GRAY).strength(0.6F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> GANYMEDE_ROCK = block("ganymede_rock", Block::new, p -> p.mapColor(MapColor.COLOR_GRAY).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> GANYMEDE_ROCK = block("ganymede_rock", Block::new, p -> p.mapColor(MapColor.COLOR_GRAY).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> GROOVE_BRICKS = block("groove_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_GRAY).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> GROOVE_BRICKS = block("groove_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_GRAY).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> CALLISTO_ICE = block("callisto_ice", Block::new, p -> p.mapColor(MapColor.COLOR_BROWN).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> CALLISTO_ICE = block("callisto_ice", Block::new, p -> p.mapColor(MapColor.COLOR_BROWN).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> CRATER_REGOLITH = block("crater_regolith", Block::new, p -> p.mapColor(MapColor.COLOR_BROWN).strength(0.6F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> CRATER_REGOLITH = block("crater_regolith", Block::new, p -> p.mapColor(MapColor.COLOR_BROWN).strength(0.6F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> CALLISTO_ROCK = block("callisto_rock", Block::new, p -> p.mapColor(MapColor.COLOR_BROWN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> CALLISTO_ROCK = block("callisto_rock", Block::new, p -> p.mapColor(MapColor.COLOR_BROWN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}
    //? if >=26.4 {
    public static final RegistryEntry<Block> CRATER_BRICKS = block("crater_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_BROWN).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE));
    //?} else {
    /*public static final RegistryEntry<Block> CRATER_BRICKS = block("crater_bricks", Block::new, p -> p.mapColor(MapColor.COLOR_BROWN).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    *///?}

    public static final RegistryEntry<BlockItem> SCORCHED_BASALT_ITEM = blockItem("scorched_basalt", SCORCHED_BASALT);
    public static final RegistryEntry<BlockItem> SUNBAKED_REGOLITH_ITEM = blockItem("sunbaked_regolith", SUNBAKED_REGOLITH);
    public static final RegistryEntry<BlockItem> CALORIS_GLASS_ITEM = blockItem("caloris_glass", CALORIS_GLASS);
    public static final RegistryEntry<BlockItem> SCORCHED_BRICKS_ITEM = blockItem("scorched_bricks", SCORCHED_BRICKS);
    public static final RegistryEntry<Item> MERCURY_COMPASS = ModItems.ITEMS.register("mercury_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.MERCURY_LEVEL));
    public static final RegistryEntry<BlockItem> VENUS_BASALT_ITEM = blockItem("venus_basalt", VENUS_BASALT);
    public static final RegistryEntry<BlockItem> ACID_CRUST_ITEM = blockItem("acid_crust", ACID_CRUST);
    public static final RegistryEntry<BlockItem> PYRITE_SAND_ITEM = blockItem("pyrite_sand", PYRITE_SAND);
    public static final RegistryEntry<BlockItem> PYRITE_BRICKS_ITEM = blockItem("pyrite_bricks", PYRITE_BRICKS);
    public static final RegistryEntry<Item> VENUS_COMPASS = ModItems.ITEMS.register("venus_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.VENUS_LEVEL));
    public static final RegistryEntry<BlockItem> METALLIC_HYDROGEN_ITEM = blockItem("metallic_hydrogen", METALLIC_HYDROGEN);
    public static final RegistryEntry<BlockItem> AMMONIA_CLOUDSTONE_ITEM = blockItem("ammonia_cloudstone", AMMONIA_CLOUDSTONE);
    public static final RegistryEntry<BlockItem> RED_SPOT_STONE_ITEM = blockItem("red_spot_stone", RED_SPOT_STONE);
    public static final RegistryEntry<BlockItem> BAND_BRICKS_ITEM = blockItem("band_bricks", BAND_BRICKS);
    public static final RegistryEntry<Item> JUPITER_COMPASS = ModItems.ITEMS.register("jupiter_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.JUPITER_LEVEL));
    public static final RegistryEntry<BlockItem> SATURN_ICE_ITEM = blockItem("saturn_ice", SATURN_ICE);
    public static final RegistryEntry<BlockItem> RING_DUST_STONE_ITEM = blockItem("ring_dust_stone", RING_DUST_STONE);
    public static final RegistryEntry<BlockItem> GOLD_HAZE_ROCK_ITEM = blockItem("gold_haze_rock", GOLD_HAZE_ROCK);
    public static final RegistryEntry<BlockItem> RING_BRICKS_ITEM = blockItem("ring_bricks", RING_BRICKS);
    public static final RegistryEntry<Item> SATURN_COMPASS = ModItems.ITEMS.register("saturn_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.SATURN_LEVEL));
    public static final RegistryEntry<BlockItem> URANUS_ICE_ITEM = blockItem("uranus_ice", URANUS_ICE);
    public static final RegistryEntry<BlockItem> METHANE_SLATE_ITEM = blockItem("methane_slate", METHANE_SLATE);
    public static final RegistryEntry<BlockItem> CYAN_CLOUDSTONE_ITEM = blockItem("cyan_cloudstone", CYAN_CLOUDSTONE);
    public static final RegistryEntry<BlockItem> CYAN_BRICKS_ITEM = blockItem("cyan_bricks", CYAN_BRICKS);
    public static final RegistryEntry<Item> URANUS_COMPASS = ModItems.ITEMS.register("uranus_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.URANUS_LEVEL));
    public static final RegistryEntry<BlockItem> NEPTUNE_ICE_ITEM = blockItem("neptune_ice", NEPTUNE_ICE);
    public static final RegistryEntry<BlockItem> WIND_RIDGE_STONE_ITEM = blockItem("wind_ridge_stone", WIND_RIDGE_STONE);
    public static final RegistryEntry<BlockItem> DARK_STORM_BASALT_ITEM = blockItem("dark_storm_basalt", DARK_STORM_BASALT);
    public static final RegistryEntry<BlockItem> STORM_BRICKS_ITEM = blockItem("storm_bricks", STORM_BRICKS);
    public static final RegistryEntry<Item> NEPTUNE_COMPASS = ModItems.ITEMS.register("neptune_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.NEPTUNE_LEVEL));
    public static final RegistryEntry<BlockItem> NITROGEN_ICE_ITEM = blockItem("nitrogen_ice", NITROGEN_ICE);
    public static final RegistryEntry<BlockItem> THOLIN_FROST_ITEM = blockItem("tholin_frost", THOLIN_FROST);
    public static final RegistryEntry<BlockItem> PLUTO_ROCK_ITEM = blockItem("pluto_rock", PLUTO_ROCK);
    public static final RegistryEntry<BlockItem> NITROGEN_BRICKS_ITEM = blockItem("nitrogen_bricks", NITROGEN_BRICKS);
    public static final RegistryEntry<Item> PLUTO_COMPASS = ModItems.ITEMS.register("pluto_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.PLUTO_LEVEL));
    public static final RegistryEntry<BlockItem> GANYMEDE_ICE_ITEM = blockItem("ganymede_ice", GANYMEDE_ICE);
    public static final RegistryEntry<BlockItem> GROOVED_TERRAIN_ITEM = blockItem("grooved_terrain", GROOVED_TERRAIN);
    public static final RegistryEntry<BlockItem> GANYMEDE_ROCK_ITEM = blockItem("ganymede_rock", GANYMEDE_ROCK);
    public static final RegistryEntry<BlockItem> GROOVE_BRICKS_ITEM = blockItem("groove_bricks", GROOVE_BRICKS);
    public static final RegistryEntry<Item> GANYMEDE_COMPASS = ModItems.ITEMS.register("ganymede_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.GANYMEDE_LEVEL));
    public static final RegistryEntry<BlockItem> CALLISTO_ICE_ITEM = blockItem("callisto_ice", CALLISTO_ICE);
    public static final RegistryEntry<BlockItem> CRATER_REGOLITH_ITEM = blockItem("crater_regolith", CRATER_REGOLITH);
    public static final RegistryEntry<BlockItem> CALLISTO_ROCK_ITEM = blockItem("callisto_rock", CALLISTO_ROCK);
    public static final RegistryEntry<BlockItem> CRATER_BRICKS_ITEM = blockItem("crater_bricks", CRATER_BRICKS);
    public static final RegistryEntry<Item> CALLISTO_COMPASS = ModItems.ITEMS.register("callisto_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.CALLISTO_LEVEL));
    public static final RegistryEntry<Item> ACID_LINING = ModItems.ITEMS.register("acid_lining",
            key -> new SuitModuleItem(new Item.Properties().setId(key), SuitIds.ACID_LINING));
    public static final RegistryEntry<Item> PRESSURE_LINING = ModItems.ITEMS.register("pressure_lining",
            key -> new SuitModuleItem(new Item.Properties().setId(key), SuitIds.PRESSURE_LINING));

    private SolarContent() {
    }

    private static <B extends Block> RegistryEntry<B> block(String name,
            Function<BlockBehaviour.Properties, B> factory, UnaryOperator<BlockBehaviour.Properties> props) {
        return ModBlocks.BLOCKS.register(name, (ResourceKey<Block> key) ->
                factory.apply(props.apply(BlockBehaviour.Properties.of().setId(key))));
    }

    private static RegistryEntry<BlockItem> blockItem(String name, RegistryEntry<? extends Block> block) {
        return ModItems.ITEMS.register(name, key -> new BlockItem(block.get(), new Item.Properties().setId(key)));
    }

    public static void init() {
    }

    public static List<Supplier<? extends ItemLike>> creativeContents() {
        return List.of(SCORCHED_BASALT_ITEM, SUNBAKED_REGOLITH_ITEM, CALORIS_GLASS_ITEM, SCORCHED_BRICKS_ITEM, VENUS_BASALT_ITEM, ACID_CRUST_ITEM, PYRITE_SAND_ITEM, PYRITE_BRICKS_ITEM, METALLIC_HYDROGEN_ITEM, AMMONIA_CLOUDSTONE_ITEM, RED_SPOT_STONE_ITEM, BAND_BRICKS_ITEM, SATURN_ICE_ITEM, RING_DUST_STONE_ITEM, GOLD_HAZE_ROCK_ITEM, RING_BRICKS_ITEM, URANUS_ICE_ITEM, METHANE_SLATE_ITEM, CYAN_CLOUDSTONE_ITEM, CYAN_BRICKS_ITEM, NEPTUNE_ICE_ITEM, WIND_RIDGE_STONE_ITEM, DARK_STORM_BASALT_ITEM, STORM_BRICKS_ITEM, NITROGEN_ICE_ITEM, THOLIN_FROST_ITEM, PLUTO_ROCK_ITEM, NITROGEN_BRICKS_ITEM, GANYMEDE_ICE_ITEM, GROOVED_TERRAIN_ITEM, GANYMEDE_ROCK_ITEM, GROOVE_BRICKS_ITEM, CALLISTO_ICE_ITEM, CRATER_REGOLITH_ITEM, CALLISTO_ROCK_ITEM, CRATER_BRICKS_ITEM);
    }

    /** The nine destination compasses (the gallery shelves them with the creative-only items). */
    public static List<Item> compasses() {
        return List.of(MERCURY_COMPASS.get(), VENUS_COMPASS.get(), JUPITER_COMPASS.get(), SATURN_COMPASS.get(), URANUS_COMPASS.get(), NEPTUNE_COMPASS.get(), PLUTO_COMPASS.get(), GANYMEDE_COMPASS.get(), CALLISTO_COMPASS.get());
    }
}
