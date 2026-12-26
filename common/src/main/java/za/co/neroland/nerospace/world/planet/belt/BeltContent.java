package za.co.neroland.nerospace.world.planet.belt;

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

/**
 * The Asteroid Belt's blocks and items. Appended after {@code SolarContent} so earlier raw ids stay put. The belt's
 * ores (Ferronickel, Iridium, Volatile Ice) are Neroland Core's and are only named by id in the world generation.
 */
public final class BeltContent {

    /** The rock every asteroid is made of. */
    public static final RegistryEntry<Block> ASTEROID_ROCK = block("asteroid_rock", Block::new,
            p -> stone(p.mapColor(MapColor.TERRACOTTA_GRAY).strength(1.8F, 6.0F).requiresCorrectToolForDrops()));
    /** The loose, pebbly skin on top of the larger rocks. */
    public static final RegistryEntry<Block> ASTEROID_REGOLITH = block("asteroid_regolith", Block::new,
            p -> gravel(p.mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.6F)));
    /** Dark, carbon-rich stone in bands through the rock. */
    public static final RegistryEntry<Block> CHONDRITE = block("chondrite", Block::new,
            p -> stone(p.mapColor(MapColor.COLOR_BLACK).strength(2.2F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryEntry<Block> ASTEROID_BRICKS = block("asteroid_bricks", Block::new,
            p -> stone(p.mapColor(MapColor.TERRACOTTA_GRAY).strength(1.8F, 6.0F).requiresCorrectToolForDrops()));
    /** Building block that stops the sun's radiation ({@code #nerospace:radiation_shade}). */
    public static final RegistryEntry<Block> SHIELD_PANEL = block("shield_panel", Block::new,
            p -> metal(p.mapColor(MapColor.GOLD).strength(3.0F, 9.0F).requiresCorrectToolForDrops()));

    public static final RegistryEntry<BlockItem> ASTEROID_ROCK_ITEM = blockItem("asteroid_rock", ASTEROID_ROCK);
    public static final RegistryEntry<BlockItem> ASTEROID_REGOLITH_ITEM =
            blockItem("asteroid_regolith", ASTEROID_REGOLITH);
    public static final RegistryEntry<BlockItem> CHONDRITE_ITEM = blockItem("chondrite", CHONDRITE);
    public static final RegistryEntry<BlockItem> ASTEROID_BRICKS_ITEM = blockItem("asteroid_bricks", ASTEROID_BRICKS);
    public static final RegistryEntry<BlockItem> SHIELD_PANEL_ITEM = blockItem("shield_panel", SHIELD_PANEL);

    public static final RegistryEntry<Item> ASTEROID_BELT_COMPASS = ModItems.ITEMS.register("asteroid_belt_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key),
                    ModDimensions.ASTEROID_BELT_LEVEL));

    private BeltContent() {
    }

    //? if >=26.4 {
    static BlockBehaviour.Properties stone(BlockBehaviour.Properties p) {
        return p.sound(BlockSoundSets.STONE);
    }

    static BlockBehaviour.Properties gravel(BlockBehaviour.Properties p) {
        return p.sound(BlockSoundSets.GRAVEL);
    }

    static BlockBehaviour.Properties metal(BlockBehaviour.Properties p) {
        return p.sound(BlockSoundSets.METAL);
    }

    static BlockBehaviour.Properties glass(BlockBehaviour.Properties p) {
        return p.sound(BlockSoundSets.GLASS);
    }
    //?} else {
    /*static BlockBehaviour.Properties stone(BlockBehaviour.Properties p) {
        return p.sound(SoundType.STONE);
    }

    static BlockBehaviour.Properties gravel(BlockBehaviour.Properties p) {
        return p.sound(SoundType.GRAVEL);
    }

    static BlockBehaviour.Properties metal(BlockBehaviour.Properties p) {
        return p.sound(SoundType.METAL);
    }

    static BlockBehaviour.Properties glass(BlockBehaviour.Properties p) {
        return p.sound(SoundType.GLASS);
    }
    *///?}

    static <B extends Block> RegistryEntry<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
            UnaryOperator<BlockBehaviour.Properties> props) {
        return ModBlocks.BLOCKS.register(name, (ResourceKey<Block> key) ->
                factory.apply(props.apply(BlockBehaviour.Properties.of().setId(key))));
    }

    static RegistryEntry<BlockItem> blockItem(String name, RegistryEntry<? extends Block> block) {
        return ModItems.ITEMS.register(name, key -> new BlockItem(block.get(), new Item.Properties().setId(key)));
    }

    public static void init() {
    }

    public static List<Supplier<? extends ItemLike>> creativeContents() {
        return List.of(ASTEROID_ROCK_ITEM, ASTEROID_REGOLITH_ITEM, CHONDRITE_ITEM, ASTEROID_BRICKS_ITEM,
                SHIELD_PANEL_ITEM);
    }

    /** The destination compass (the gallery shelves it with the creative-only items). */
    public static List<Item> compasses() {
        return List.of(ASTEROID_BELT_COMPASS.get());
    }
}
