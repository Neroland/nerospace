package za.co.neroland.nerospace.suit;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
//? if >=1.21.2 {
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
//?}
//? if >=1.21.4 {
import net.minecraft.world.item.equipment.EquipmentAssets;
//?}
import net.minecraft.world.level.ItemLike;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.registry.RegistrationProvider;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/**
 * Pathfinder pieces, plating, weaves and modules. Registered through the same item provider as {@code ModItems},
 * appended when {@link #init()} runs (after the legacy suit ids, which stay registered).
 */
public final class SuitItems {

    private static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, NerospaceCommon.MOD_ID);

    //? if >=1.21.2 {
    private static final Map<ArmorType, Integer> DEFENSE =
            Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 7, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 3);

    private static final ArmorMaterial MATERIAL = new ArmorMaterial(28, DEFENSE, 12, SoundEvents.ARMOR_EQUIP_IRON,
            1.5F, 0.0F, TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/nerosteel")),
            //? if >=1.21.4 {
            net.minecraft.resources.ResourceKey.create(EquipmentAssets.ROOT_ID,
                    Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit")));
            //?} else {
            /*Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit"));
            *///?}
    //?} else if >=1.20.5 {
    /*private static final RegistrationProvider<net.minecraft.world.item.ArmorMaterial> ARMOR_MATERIALS =
            RegistrationProvider.get(Registries.ARMOR_MATERIAL, NerospaceCommon.MOD_ID);
    private static final java.util.Map<net.minecraft.world.item.ArmorItem.Type, Integer> DEFENSE = java.util.Map.of(
            net.minecraft.world.item.ArmorItem.Type.HELMET, 3, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, 7,
            net.minecraft.world.item.ArmorItem.Type.LEGGINGS, 6, net.minecraft.world.item.ArmorItem.Type.BOOTS, 3);
    private static final RegistryEntry<net.minecraft.world.item.ArmorMaterial> LEGACY_MATERIAL = ARMOR_MATERIALS.register(
            "suit", key -> new net.minecraft.world.item.ArmorMaterial(DEFENSE, 12, SoundEvents.ARMOR_EQUIP_IRON,
                    () -> net.minecraft.world.item.crafting.Ingredient.of(TagKey.create(Registries.ITEM,
                            Identifier.fromNamespaceAndPath("c", "ingots/nerosteel"))),
                    java.util.List.of(new net.minecraft.world.item.ArmorMaterial.Layer(
                            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "suit"), "", true)),
                    1.5F, 0.0F));
    *///?} else {
    /*private static final java.util.Map<net.minecraft.world.item.ArmorItem.Type, Integer> DEFENSE = java.util.Map.of(
            net.minecraft.world.item.ArmorItem.Type.HELMET, 3, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, 7,
            net.minecraft.world.item.ArmorItem.Type.LEGGINGS, 6, net.minecraft.world.item.ArmorItem.Type.BOOTS, 3);
    private static final za.co.neroland.nerospace.registry.ModItems.LegacyArmorMaterial LEGACY_MATERIAL =
            new za.co.neroland.nerospace.registry.ModItems.LegacyArmorMaterial("suit", 28, DEFENSE, 12,
                    SoundEvents.ARMOR_EQUIP_IRON, 1.5F, "ingots/nerosteel");
    *///?}

    public static final RegistryEntry<Item> HELMET = piece("suit_helmet", SuitPiece.HELMET);
    public static final RegistryEntry<Item> CHESTPLATE = piece("suit_chestplate", SuitPiece.CHEST);
    public static final RegistryEntry<Item> LEGGINGS = piece("suit_leggings", SuitPiece.LEGS);
    public static final RegistryEntry<Item> BOOTS = piece("suit_boots", SuitPiece.BOOTS);

    public static final RegistryEntry<Item> PLATING_MK2 = module("frame_plating_mk2");
    public static final RegistryEntry<Item> PLATING_MK3 = module("frame_plating_mk3");
    public static final RegistryEntry<Item> PLATING_MK4 = module("frame_plating_mk4");
    public static final RegistryEntry<Item> THERMAL_WEAVE = module("thermal_weave");
    public static final RegistryEntry<Item> CRYO_WEAVE = module("cryo_weave");
    public static final RegistryEntry<Item> ADAPTIVE_WEAVE = module("adaptive_weave");
    public static final RegistryEntry<Item> LIFE_SUPPORT_TANK = module("life_support_tank");
    public static final RegistryEntry<Item> O2_RECLAIMER = module("o2_reclaimer");
    public static final RegistryEntry<Item> POWER_CELL = module("power_cell");
    public static final RegistryEntry<Item> SOLAR_SKIN = module("solar_skin");
    public static final RegistryEntry<Item> KINETIC_SHIELD = module("kinetic_shield");
    public static final RegistryEntry<Item> JUMP_JET = module("jump_jet");
    public static final RegistryEntry<Item> FLIGHT_HARNESS = module("flight_harness");
    public static final RegistryEntry<Item> NIGHT_VISOR = module("night_visor");
    public static final RegistryEntry<Item> SURVEY_SCANNER = module("survey_scanner");
    public static final RegistryEntry<Item> SPORE_FILTER = module("spore_filter");
    public static final RegistryEntry<Item> STRIDE_SERVOS = module("stride_servos");
    public static final RegistryEntry<Item> LEAP_SERVOS = module("leap_servos");
    public static final RegistryEntry<Item> SHOCK_ABSORBERS = module("shock_absorbers");
    public static final RegistryEntry<Item> GLIDE_FINS = module("glide_fins");
    /** Inert. Not in the creative tab and not craftable. */
    public static final RegistryEntry<Item> HARDPOINT = module("hardpoint");
    public static final RegistryEntry<Item> FABRICATOR = blockItem("suit_fabricator",
            za.co.neroland.nerospace.registry.ModBlocks.SUIT_FABRICATOR);
    public static final RegistryEntry<Item> DOCK = blockItem("suit_dock",
            za.co.neroland.nerospace.registry.ModBlocks.SUIT_DOCK);
    public static final RegistryEntry<Item> MAG_BOOTS = module("mag_boots");
    public static final RegistryEntry<Item> MANOEUVRING_THRUSTER = module("manoeuvring_thruster");
    public static final RegistryEntry<Item> RAD_GAUGE = module("rad_gauge");

    private SuitItems() {
    }

    public static void init() {
        SuitEnergy.init();
    }

    public static List<ItemLike> creative() {
        return za.co.neroland.nerospace.registry.ModItems.present(HELMET, CHESTPLATE, LEGGINGS, BOOTS, PLATING_MK2,
                PLATING_MK3, PLATING_MK4, THERMAL_WEAVE, CRYO_WEAVE, ADAPTIVE_WEAVE,
                LIFE_SUPPORT_TANK, O2_RECLAIMER, POWER_CELL, SOLAR_SKIN, KINETIC_SHIELD,
                JUMP_JET, FLIGHT_HARNESS, NIGHT_VISOR, SURVEY_SCANNER, SPORE_FILTER,
                STRIDE_SERVOS, LEAP_SERVOS, SHOCK_ABSORBERS, GLIDE_FINS,
                MAG_BOOTS, MANOEUVRING_THRUSTER, RAD_GAUGE,
                FABRICATOR, DOCK);
    }

    public static Item pieceItem(SuitPiece piece) {
        return switch (piece) {
            case HELMET -> HELMET.get();
            case CHEST -> CHESTPLATE.get();
            case LEGS -> LEGGINGS.get();
            case BOOTS -> BOOTS.get();
        };
    }

    private static RegistryEntry<Item> piece(String name, SuitPiece piece) {
        //? if >=1.21.5 {
        ArmorType type = switch (piece) {
            case HELMET -> ArmorType.HELMET;
            case CHEST -> ArmorType.CHESTPLATE;
            case LEGS -> ArmorType.LEGGINGS;
            case BOOTS -> ArmorType.BOOTS;
        };
        return ITEMS.register(name, key -> new SuitPieceItem(
                new Item.Properties().setId(key).humanoidArmor(MATERIAL, type).durability(SuitDurability.ITEM_MAX),
                piece));
        //?} else if >=1.21.2 {
        /*ArmorType type = switch (piece) {
            case HELMET -> ArmorType.HELMET;
            case CHEST -> ArmorType.CHESTPLATE;
            case LEGS -> ArmorType.LEGGINGS;
            case BOOTS -> ArmorType.BOOTS;
        };
        return ITEMS.register(name, key -> new SuitPieceItem(MATERIAL, type,
                new Item.Properties().setId(key).durability(SuitDurability.ITEM_MAX), piece));
        *///?} else if >=1.20.5 {
        /*net.minecraft.world.item.ArmorItem.Type type = switch (piece) {
            case HELMET -> net.minecraft.world.item.ArmorItem.Type.HELMET;
            case CHEST -> net.minecraft.world.item.ArmorItem.Type.CHESTPLATE;
            case LEGS -> net.minecraft.world.item.ArmorItem.Type.LEGGINGS;
            case BOOTS -> net.minecraft.world.item.ArmorItem.Type.BOOTS;
        };
        net.minecraft.resources.ResourceKey<net.minecraft.world.item.ArmorMaterial> materialKey =
                net.minecraft.resources.ResourceKey.create(Registries.ARMOR_MATERIAL, LEGACY_MATERIAL.id());
        return ITEMS.register(name, key -> new SuitPieceItem(
                ((net.minecraft.core.MappedRegistry<net.minecraft.world.item.ArmorMaterial>)
                        net.minecraft.core.registries.BuiltInRegistries.ARMOR_MATERIAL)
                        .createRegistrationLookup().getOrThrow(materialKey),
                type, new Item.Properties().durability(SuitDurability.ITEM_MAX), piece));
        *///?} else {
        /*net.minecraft.world.item.ArmorItem.Type type = switch (piece) {
            case HELMET -> net.minecraft.world.item.ArmorItem.Type.HELMET;
            case CHEST -> net.minecraft.world.item.ArmorItem.Type.CHESTPLATE;
            case LEGS -> net.minecraft.world.item.ArmorItem.Type.LEGGINGS;
            case BOOTS -> net.minecraft.world.item.ArmorItem.Type.BOOTS;
        };
        return ITEMS.register(name, key -> new SuitPieceItem(LEGACY_MATERIAL, type,
                new Item.Properties().durability(SuitDurability.ITEM_MAX), piece));
        *///?}
    }

    /** A module, weave or plating item: its hover text explains it (see {@link SuitModuleInfo}). */
    private static RegistryEntry<Item> module(String name) {
        return ITEMS.register(name, key -> new SuitModuleItem(new Item.Properties().setId(key),
                NerospaceCommon.MOD_ID + ":" + name));
    }

    private static RegistryEntry<Item> blockItem(String name,
            za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry<? extends net.minecraft.world.level.block.Block> block) {
        // As in ModItems.blockItem: on 26.x the item's name is item.nerospace.<id>, so en_us carries that key too.
        return ITEMS.register(name, key -> new net.minecraft.world.item.BlockItem(block.get(),
                new Item.Properties().setId(key)));
    }

    /** Kept so a future caller can see the inert id is registered. */
    public static List<Item> hidden() {
        List<Item> hidden = new ArrayList<>();
        hidden.add(HARDPOINT.get());
        return hidden;
    }
}
