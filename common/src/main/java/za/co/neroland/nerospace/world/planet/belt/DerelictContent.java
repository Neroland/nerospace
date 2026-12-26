package za.co.neroland.nerospace.world.planet.belt;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;

import za.co.neroland.nerolandcore.registry.BlockEntityTypeCompat;
import za.co.neroland.nerospace.registry.ModBlockEntities;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/** What the belt's wrecks are built of and what is made from them. Registered after {@link BeltContent}. */
public final class DerelictContent {

    public static final RegistryEntry<Block> PLATING = BeltContent.block("derelict_plating", Block::new,
            p -> BeltContent.metal(p.mapColor(MapColor.COLOR_LIGHT_GRAY).strength(3.0F, 9.0F)
                    .requiresCorrectToolForDrops()));
    public static final RegistryEntry<Block> DECK = BeltContent.block("derelict_deck", Block::new,
            p -> BeltContent.metal(p.mapColor(MapColor.COLOR_GRAY).strength(3.0F, 9.0F).requiresCorrectToolForDrops()));
    public static final RegistryEntry<TransparentBlock> WINDOW = BeltContent.block("derelict_window",
            // The constructor is protected on some lines before 1.21, so a reference to it does not compile there.
            p -> new TransparentBlock(p) { },
            p -> BeltContent.glass(p.mapColor(MapColor.COLOR_CYAN).strength(2.0F, 9.0F).requiresCorrectToolForDrops())
                    .noOcclusion().isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false));
    public static final RegistryEntry<Block> LAMP = BeltContent.block("derelict_lamp", Block::new,
            p -> BeltContent.metal(p.mapColor(MapColor.COLOR_ORANGE).strength(1.5F, 6.0F)
                    .requiresCorrectToolForDrops()).lightLevel(s -> 11));
    public static final RegistryEntry<DerelictHatchBlock> HATCH = BeltContent.block("derelict_hatch",
            DerelictHatchBlock::new,
            p -> BeltContent.metal(p.mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 9.0F).requiresCorrectToolForDrops())
                    .noOcclusion().isRedstoneConductor((s, l, pos) -> false).isSuffocating((s, l, pos) -> false));
    /** The one part of a wreck that still runs. */
    public static final RegistryEntry<Block> DRIVE_CORE = BeltContent.block("drive_core", Block::new,
            p -> BeltContent.metal(p.mapColor(MapColor.COLOR_CYAN).strength(4.0F, 12.0F).requiresCorrectToolForDrops())
                    .noOcclusion().lightLevel(s -> 12));
    public static final RegistryEntry<DerelictRingBlock> DOCKING_RING = BeltContent.block("derelict_docking_ring",
            DerelictRingBlock::new,
            p -> BeltContent.metal(p.mapColor(MapColor.COLOR_GRAY).strength(3.0F, 12.0F)).noOcclusion().noLootTable());
    public static final RegistryEntry<DriftCatcherBlock> DRIFT_CATCHER = BeltContent.block("drift_catcher",
            DriftCatcherBlock::new,
            p -> BeltContent.metal(p.mapColor(MapColor.COLOR_GRAY).strength(3.5F, 9.0F).requiresCorrectToolForDrops())
                    .noOcclusion());

    public static final RegistryEntry<BlockEntityType<DriftCatcherBlockEntity>> DRIFT_CATCHER_BE =
            ModBlockEntities.BLOCK_ENTITIES.register("drift_catcher",
                    key -> BlockEntityTypeCompat.create(DriftCatcherBlockEntity::new, DRIFT_CATCHER.get()));

    public static final RegistryEntry<BlockItem> PLATING_ITEM = BeltContent.blockItem("derelict_plating", PLATING);
    public static final RegistryEntry<BlockItem> DECK_ITEM = BeltContent.blockItem("derelict_deck", DECK);
    public static final RegistryEntry<BlockItem> WINDOW_ITEM = BeltContent.blockItem("derelict_window", WINDOW);
    public static final RegistryEntry<BlockItem> LAMP_ITEM = BeltContent.blockItem("derelict_lamp", LAMP);
    public static final RegistryEntry<BlockItem> HATCH_ITEM = BeltContent.blockItem("derelict_hatch", HATCH);
    public static final RegistryEntry<BlockItem> DRIVE_CORE_ITEM = BeltContent.blockItem("drive_core", DRIVE_CORE);
    public static final RegistryEntry<BlockItem> DRIFT_CATCHER_ITEM =
            BeltContent.blockItem("drift_catcher", DRIFT_CATCHER);

    public static final RegistryEntry<RockHarpoonItem> ROCK_HARPOON = ModItems.ITEMS.register("rock_harpoon",
            key -> new RockHarpoonItem(new Item.Properties().durability(RockHarpoonItem.DURABILITY).setId(key)));

    private DerelictContent() {
    }

    public static void init() {
        BeltDrift.init();
    }

    public static List<Supplier<? extends ItemLike>> creativeContents() {
        return List.of(PLATING_ITEM, DECK_ITEM, WINDOW_ITEM, LAMP_ITEM, HATCH_ITEM, DRIVE_CORE_ITEM,
                DRIFT_CATCHER_ITEM, ROCK_HARPOON);
    }
}
