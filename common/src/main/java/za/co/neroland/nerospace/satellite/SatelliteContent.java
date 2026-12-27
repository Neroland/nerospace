package za.co.neroland.nerospace.satellite;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.BlockEntityTypeCompat;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.registry.ModBlockEntities;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/**
 * Satellites (2.24.0): the frame and the three satellites, the Ground Station that launches and reads them, the relay
 * dishes and the Mission Display.
 */
public final class SatelliteContent {

    /** The blocks a survey satellite counts. */
    public static final TagKey<Block> SURVEY_ORES = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "survey_ores"));

    public static final RegistryEntry<Block> GROUND_STATION = block("ground_station", GroundStationBlock::new,
            p -> metal(p).noOcclusion().lightLevel(s -> s.getValue(GroundStationBlock.LIT) ? 9 : 4));
    public static final RegistryEntry<Block> RELAY_UPLINK = block("relay_uplink", p -> new RelayDishBlock(p, true),
            p -> metal(p).noOcclusion().lightLevel(s -> s.getValue(RelayDishBlock.LIT) ? 7 : 0));
    public static final RegistryEntry<Block> RELAY_RECEIVER = block("relay_receiver", p -> new RelayDishBlock(p, false),
            p -> metal(p).noOcclusion().lightLevel(s -> s.getValue(RelayDishBlock.LIT) ? 7 : 0));
    public static final RegistryEntry<Block> MISSION_DISPLAY = block("mission_display", MissionDisplayBlock::new,
            p -> metal(p).noOcclusion().lightLevel(s -> 7));

    public static final RegistryEntry<BlockEntityType<GroundStationBlockEntity>> GROUND_STATION_BE =
            ModBlockEntities.BLOCK_ENTITIES.register("ground_station",
                    key -> BlockEntityTypeCompat.create(GroundStationBlockEntity::new, GROUND_STATION.get()));
    public static final RegistryEntry<BlockEntityType<RelayDishBlockEntity>> RELAY_DISH_BE =
            ModBlockEntities.BLOCK_ENTITIES.register("relay_dish",
                    key -> BlockEntityTypeCompat.create(RelayDishBlockEntity::new, RELAY_UPLINK.get(),
                            RELAY_RECEIVER.get()));

    public static final RegistryEntry<Item> SATELLITE_FRAME = ModItems.ITEMS.register("satellite_frame",
            key -> new SatelliteItem(new Item.Properties().setId(key), "item.nerospace.satellite_frame.tooltip"));
    public static final RegistryEntry<Item> SURVEY_SATELLITE = satellite(SatelliteType.SURVEY);
    public static final RegistryEntry<Item> RELAY_SATELLITE = satellite(SatelliteType.RELAY);
    public static final RegistryEntry<Item> WATCH_SATELLITE = satellite(SatelliteType.WATCH);

    public static final RegistryEntry<Item> GROUND_STATION_ITEM = blockItem("ground_station", GROUND_STATION);
    public static final RegistryEntry<Item> RELAY_UPLINK_ITEM = blockItem("relay_uplink", RELAY_UPLINK);
    public static final RegistryEntry<Item> RELAY_RECEIVER_ITEM = blockItem("relay_receiver", RELAY_RECEIVER);
    public static final RegistryEntry<Item> MISSION_DISPLAY_ITEM = blockItem("mission_display", MISSION_DISPLAY);

    private SatelliteContent() {
    }

    /** Triggers the static registrations above. */
    public static void init() {
        NerospaceCommon.LOGGER.debug("[Nerospace] Satellite content registered.");
    }

    /** The creative tab's order. */
    public static List<Supplier<? extends Item>> creativeItems() {
        return List.of(GROUND_STATION_ITEM, SATELLITE_FRAME, SURVEY_SATELLITE, RELAY_SATELLITE, WATCH_SATELLITE,
                RELAY_UPLINK_ITEM, RELAY_RECEIVER_ITEM, MISSION_DISPLAY_ITEM);
    }

    /** The satellite a stack is, or {@code null}. */
    @Nullable
    public static SatelliteType typeOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        return stack.is(SURVEY_SATELLITE.get()) ? SatelliteType.SURVEY
                : stack.is(RELAY_SATELLITE.get()) ? SatelliteType.RELAY
                : stack.is(WATCH_SATELLITE.get()) ? SatelliteType.WATCH : null;
    }

    public static Item itemOf(SatelliteType type) {
        return switch (type) {
            case SURVEY -> SURVEY_SATELLITE.get();
            case RELAY -> RELAY_SATELLITE.get();
            case WATCH -> WATCH_SATELLITE.get();
        };
    }

    private static RegistryEntry<Item> satellite(SatelliteType type) {
        return ModItems.ITEMS.register(type.id() + "_satellite",
                key -> new SatelliteItem(new Item.Properties().setId(key).stacksTo(16), type.nameKey() + ".tooltip"));
    }

    private static RegistryEntry<Item> blockItem(String name, RegistryEntry<Block> block) {
        return ModItems.ITEMS.register(name, key -> new SatelliteItem.OfBlock(block.get(),
                new Item.Properties().setId(key), "item.nerospace." + name + ".tooltip"));
    }

    private static <B extends Block> RegistryEntry<Block> block(String name,
            Function<BlockBehaviour.Properties, B> factory, UnaryOperator<BlockBehaviour.Properties> props) {
        return ModBlocks.BLOCKS.register(name, (ResourceKey<Block> key) ->
                factory.apply(props.apply(BlockBehaviour.Properties.of().setId(key))));
    }

    private static BlockBehaviour.Properties metal(BlockBehaviour.Properties p) {
        p.mapColor(MapColor.COLOR_GRAY).strength(3.5F, 9.0F).requiresCorrectToolForDrops();
        //? if >=26.4 {
        return p.sound(BlockSoundSets.METAL);
        //?} else {
        /*return p.sound(SoundType.METAL);
        *///?}
    }
}
