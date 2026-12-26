package za.co.neroland.nerospace.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
//? if >=1.21.2 {
import net.minecraft.world.item.ToolMaterial;
//?}
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
//? if >=1.21.2 {
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
//?}
//? if >=1.21.4 {
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
//?}
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.gear.XertzResonatorItem;
import za.co.neroland.nerospace.item.AdvancedPipeFilterItem;
import za.co.neroland.nerospace.item.DestinationCompassItem;
import za.co.neroland.nerospace.item.NerospaceSpawnEggItem;
import za.co.neroland.nerospace.item.PipeFilterItem;
import za.co.neroland.nerospace.item.PipeUpgradeItem;
import za.co.neroland.nerospace.item.StarGuideBookItem;
import za.co.neroland.nerospace.item.StationCharterItem;
import za.co.neroland.nerospace.meteor.MeteorCallerItem;
import za.co.neroland.nerospace.module.ModuleType;
import za.co.neroland.nerospace.module.UpgradeModuleItem;
import za.co.neroland.nerospace.rocket.RocketItem;
import za.co.neroland.nerospace.rocket.RocketTier;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/**
 * Item registrations shared by both loaders, plus the creative-tab grouping the
 * loader entry points consume. Tools/armor use vanilla {@code Item.Properties}
 * delegates ({@code pickaxe(...)}, {@code humanoidArmor(...)}) — confirmed
 * present on the vanilla classpath, so they compile on both loaders.
 */
public final class ModItems {

    public static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, NerospaceCommon.MOD_ID);

    // --- Block items --------------------------------------------------------
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:nerosium_ore}). */
    public static final RegistryEntry<BlockItem> NEROSIUM_ORE_ITEM =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.NEROSIUM_ORE_ITEM);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:deepslate_nerosium_ore}). */
    public static final RegistryEntry<BlockItem> DEEPSLATE_NEROSIUM_ORE_ITEM =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.DEEPSLATE_NEROSIUM_ORE_ITEM);
    public static final RegistryEntry<BlockItem> NEROSIUM_BLOCK_ITEM = blockItem("nerosium_block", ModBlocks.NEROSIUM_BLOCK);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:raw_nerosium_block}). */
    public static final RegistryEntry<BlockItem> RAW_NEROSIUM_BLOCK_ITEM =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.RAW_NEROSIUM_BLOCK_ITEM);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:nerosteel_ore}). */
    public static final RegistryEntry<BlockItem> NEROSTEEL_ORE_ITEM =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.NEROSTEEL_ORE_ITEM);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:xertz_quartz_ore}). */
    public static final RegistryEntry<BlockItem> XERTZ_QUARTZ_ORE_ITEM =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.XERTZ_QUARTZ_ORE_ITEM);
    public static final RegistryEntry<BlockItem> NEROSTEEL_BLOCK_ITEM = blockItem("nerosteel_block", ModBlocks.NEROSTEEL_BLOCK);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:cindrite_ore}). */
    public static final RegistryEntry<BlockItem> CINDRITE_ORE_ITEM =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.CINDRITE_ORE_ITEM);
    public static final RegistryEntry<BlockItem> CINDRITE_BLOCK_ITEM = blockItem("cindrite_block", ModBlocks.CINDRITE_BLOCK);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:glacite_ore}). */
    public static final RegistryEntry<BlockItem> GLACITE_ORE_ITEM =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.GLACITE_ORE_ITEM);
    public static final RegistryEntry<BlockItem> GLACITE_BLOCK_ITEM = blockItem("glacite_block", ModBlocks.GLACITE_BLOCK);
    public static final RegistryEntry<BlockItem> STATION_FLOOR_ITEM = blockItem("station_floor", ModBlocks.STATION_FLOOR);
    public static final RegistryEntry<BlockItem> STATION_WALL_ITEM = blockItem("station_wall", ModBlocks.STATION_WALL);
    public static final RegistryEntry<BlockItem> ALIEN_BRICKS_ITEM = blockItem("alien_bricks", ModBlocks.ALIEN_BRICKS);
    public static final RegistryEntry<BlockItem> CRACKED_ALIEN_BRICKS_ITEM = blockItem("cracked_alien_bricks", ModBlocks.CRACKED_ALIEN_BRICKS);
    public static final RegistryEntry<BlockItem> ALIEN_TILE_ITEM = blockItem("alien_tile", ModBlocks.ALIEN_TILE);
    public static final RegistryEntry<BlockItem> ALIEN_PILLAR_ITEM = blockItem("alien_pillar", ModBlocks.ALIEN_PILLAR);
    public static final RegistryEntry<BlockItem> ALIEN_LAMP_ITEM = blockItem("alien_lamp", ModBlocks.ALIEN_LAMP);
    public static final RegistryEntry<BlockItem> ALIEN_CRYSTAL_BLOCK_ITEM = blockItem("alien_crystal_block", ModBlocks.ALIEN_CRYSTAL_BLOCK);
    public static final RegistryEntry<BlockItem> VILLAGE_CORE_ITEM = blockItem("village_core", ModBlocks.VILLAGE_CORE);
    public static final RegistryEntry<BlockItem> METEOR_ROCK_ITEM = blockItem("meteor_rock", ModBlocks.METEOR_ROCK);
    public static final RegistryEntry<BlockItem> METEOR_CORE_ITEM = blockItem("meteor_core", ModBlocks.METEOR_CORE);
    public static final RegistryEntry<BlockItem> COMBUSTION_GENERATOR_ITEM = blockItem("combustion_generator", ModBlocks.COMBUSTION_GENERATOR);
    public static final RegistryEntry<BlockItem> NEROSIUM_GRINDER_ITEM = blockItem("nerosium_grinder", ModBlocks.NEROSIUM_GRINDER);
    public static final RegistryEntry<BlockItem> PASSIVE_GENERATOR_ITEM = blockItem("passive_generator", ModBlocks.PASSIVE_GENERATOR);
    public static final RegistryEntry<BlockItem> UNIVERSAL_PIPE_ITEM = blockItem("universal_pipe", ModBlocks.UNIVERSAL_PIPE);
    public static final RegistryEntry<BlockItem> OXYGEN_GENERATOR_ITEM = blockItem("oxygen_generator", ModBlocks.OXYGEN_GENERATOR);
    public static final RegistryEntry<BlockItem> TERRAFORMER_ITEM = blockItem("terraformer", ModBlocks.TERRAFORMER);
    public static final RegistryEntry<BlockItem> HYDRATION_MODULE_ITEM = blockItem("hydration_module", ModBlocks.HYDRATION_MODULE);
    public static final RegistryEntry<BlockItem> TERRAFORM_MONITOR_ITEM = blockItem("terraform_monitor", ModBlocks.TERRAFORM_MONITOR);
    public static final RegistryEntry<BlockItem> SOLAR_PANEL_ITEM = blockItem("solar_panel", ModBlocks.SOLAR_PANEL);
    public static final RegistryEntry<BlockItem> SOLAR_PANEL_T2_ITEM = blockItem("solar_panel_t2", ModBlocks.SOLAR_PANEL_T2);
    public static final RegistryEntry<BlockItem> SOLAR_PANEL_T3_ITEM = blockItem("solar_panel_t3", ModBlocks.SOLAR_PANEL_T3);
    public static final RegistryEntry<BlockItem> ROCKET_LAUNCH_PAD_ITEM = blockItem("rocket_launch_pad", ModBlocks.ROCKET_LAUNCH_PAD);
    public static final RegistryEntry<BlockItem> CARGO_PAD_ITEM = blockItem("cargo_pad", ModBlocks.CARGO_PAD);
    public static final RegistryEntry<BlockItem> LAUNCH_GANTRY_ITEM = blockItem("launch_gantry", ModBlocks.LAUNCH_GANTRY);
    public static final RegistryEntry<BlockItem> LAUNCH_CONTROLLER_ITEM = blockItem("launch_controller", ModBlocks.LAUNCH_CONTROLLER);
    public static final RegistryEntry<BlockItem> LANDING_POD_ITEM = blockItem("landing_pod", ModBlocks.LANDING_POD);
    public static final RegistryEntry<BlockItem> DOCKING_PORT_ITEM = blockItem("docking_port", ModBlocks.DOCKING_PORT);
    public static final RegistryEntry<BlockItem> FUEL_TANK_ITEM = blockItem("fuel_tank", ModBlocks.FUEL_TANK);
    public static final RegistryEntry<BlockItem> FUEL_REFINERY_ITEM = blockItem("fuel_refinery", ModBlocks.FUEL_REFINERY);
    public static final RegistryEntry<BlockItem> QUARRY_CONTROLLER_ITEM = blockItem("quarry_controller", ModBlocks.QUARRY_CONTROLLER);
    public static final RegistryEntry<BlockItem> QUARRY_LANDMARK_ITEM = blockItem("quarry_landmark", ModBlocks.QUARRY_LANDMARK);
    public static final RegistryEntry<BlockItem> TUNNEL_BORE_ITEM = ITEMS.register("tunnel_bore",
            key -> new za.co.neroland.nerospace.machine.bore.TunnelBoreItem(ModBlocks.TUNNEL_BORE.get(), new Item.Properties().setId(key)));
    public static final RegistryEntry<BlockItem> TUNNEL_BORE_T2_ITEM = ITEMS.register("tunnel_bore_t2",
            key -> new za.co.neroland.nerospace.machine.bore.TunnelBoreItem(ModBlocks.TUNNEL_BORE_T2.get(), new Item.Properties().setId(key)));
    public static final RegistryEntry<BlockItem> TUNNEL_BORE_T3_ITEM = ITEMS.register("tunnel_bore_t3",
            key -> new za.co.neroland.nerospace.machine.bore.TunnelBoreItem(ModBlocks.TUNNEL_BORE_T3.get(), new Item.Properties().setId(key)));

    // --- Materials ----------------------------------------------------------
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:raw_nerosium}). */
    public static final RegistryEntry<Item> RAW_NEROSIUM =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.RAW_NEROSIUM);
    public static final RegistryEntry<Item> NEROSIUM_INGOT = item("nerosium_ingot");
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:raw_nerosteel}). */
    public static final RegistryEntry<Item> RAW_NEROSTEEL =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.RAW_NEROSTEEL);
    public static final RegistryEntry<Item> NEROSTEEL_INGOT = item("nerosteel_ingot");
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:xertz_quartz}). */
    public static final RegistryEntry<Item> XERTZ_QUARTZ =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.XERTZ_QUARTZ);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:cindrite}). */
    public static final RegistryEntry<Item> CINDRITE =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.CINDRITE);
    /** Moved to Neroland Core 1.25.0 ({@code nerolandcore:glacite}). */
    public static final RegistryEntry<Item> GLACITE =
            za.co.neroland.nerospace.registry.RegistrationProvider.alias(za.co.neroland.nerolandcore.ore.CoreOres.GLACITE);
    public static final RegistryEntry<Item> NEROSIUM_DUST = item("nerosium_dust");
    public static final RegistryEntry<Item> ALIEN_FRAGMENT = item("alien_fragment");
    public static final RegistryEntry<Item> ALIEN_TECH_SCRAP = item("alien_tech_scrap");
    public static final RegistryEntry<Item> ALIEN_CORE = item("alien_core");
    public static final RegistryEntry<Item> ROCKET_FUEL_CANISTER = item("rocket_fuel_canister");
    /** A real bucket of the {@code rocket_fuel} fluid; places the liquid block / fills tanks. */
    public static final RegistryEntry<BucketItem> ROCKET_FUEL_BUCKET = ITEMS.register("rocket_fuel_bucket",
            key -> new BucketItem(ModFluids.ROCKET_FUEL.get(), new Item.Properties().stacksTo(1).setId(key)));
    /** Quarry frame material — a {@link BlockItem} since the frame-rectangle setup path: players can
     *  place casings as {@code quarry_frame} blocks by hand (outline an area, or patch a broken ring). */
    public static final RegistryEntry<BlockItem> FRAME_CASING = blockItem("frame_casing", ModBlocks.QUARRY_FRAME);
    public static final RegistryEntry<Item> GRAV_STRIDERS = item("grav_striders");
    public static final RegistryEntry<Item> DRIFT_FLEECE = item("drift_fleece");
    /** Meadow Loper drop: a hearty haunch (no cooked variant — design §13). */
    public static final RegistryEntry<Item> LOPER_HAUNCH = item("loper_haunch",
            p -> p.food(new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(8).saturationModifier(0.8F).build()));
    /** Ember Strutter drop: a lean drumstick. */
    public static final RegistryEntry<Item> STRUTTER_DRUMSTICK = item("strutter_drumstick",
            p -> p.food(new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(6).saturationModifier(0.6F).build()));
    /** Trade-only Artificer gear: right-click pings nearby ores ({@code c:ores}); see {@link XertzResonatorItem}. */
    public static final RegistryEntry<Item> XERTZ_RESONATOR = ITEMS.register("xertz_resonator",
            key -> new XertzResonatorItem(new Item.Properties().setId(key)));

    // --- Universal Pipe tools (item filters, throughput upgrades) ----
    // Per-face I/O modes are set with Neroland Core's Configurator (nerolandcore:configurator), which
    // UniversalPipeBlockEntity answers as a ConfiguratorTool.Target.
    public static final RegistryEntry<Item> PIPE_FILTER = ITEMS.register("pipe_filter",
            key -> new PipeFilterItem(new Item.Properties().stacksTo(16).setId(key)));
    /** Higher-tier filter (issue #25): up to 9 item/tag entries, whitelist/blacklist, GUI-configured. */
    public static final RegistryEntry<Item> ADVANCED_PIPE_FILTER = ITEMS.register("advanced_pipe_filter",
            key -> new AdvancedPipeFilterItem(new Item.Properties().stacksTo(16).setId(key)));
    public static final RegistryEntry<Item> SPEED_UPGRADE = ITEMS.register("speed_upgrade",
            key -> new PipeUpgradeItem(new Item.Properties().setId(key), PipeUpgradeItem.Kind.SPEED));
    public static final RegistryEntry<Item> CAPACITY_UPGRADE = ITEMS.register("capacity_upgrade",
            key -> new PipeUpgradeItem(new Item.Properties().setId(key), PipeUpgradeItem.Kind.CAPACITY));

    // --- Star Guide (progression pedestal + book) ---------------------------
    public static final RegistryEntry<BlockItem> STAR_GUIDE_ITEM = blockItem("star_guide", ModBlocks.STAR_GUIDE);
    public static final RegistryEntry<Item> STAR_GUIDE_BOOK = ITEMS.register("star_guide_book",
            key -> new StarGuideBookItem(new Item.Properties().stacksTo(1).setId(key)));

    // --- Machine upgrade modules (the quarry is the first consumer) ----------
    // Speed and Efficiency are Neroland Core's shared modules (nerolandcore:speed_module /
    // nerolandcore:efficiency_module); only the Nerospace-only module types are registered here.
    public static final RegistryEntry<Item> FORTUNE_MODULE = module("fortune_module", ModuleType.FORTUNE);
    public static final RegistryEntry<Item> SILK_TOUCH_MODULE = module("silk_touch_module", ModuleType.SILK_TOUCH);
    public static final RegistryEntry<Item> EVAPORATOR_MODULE = module("evaporator_module", ModuleType.EVAPORATOR);

    // --- Rockets (one item per tier; deploys a RocketEntity onto a launch pad) ----
    public static final RegistryEntry<RocketItem> ROCKET_TIER_1 = ITEMS.register("rocket_tier_1",
            key -> new RocketItem(new Item.Properties().stacksTo(1).setId(key), RocketTier.TIER_1));
    public static final RegistryEntry<RocketItem> ROCKET_TIER_2 = ITEMS.register("rocket_tier_2",
            key -> new RocketItem(new Item.Properties().stacksTo(1).setId(key), RocketTier.TIER_2));
    public static final RegistryEntry<RocketItem> ROCKET_TIER_3 = ITEMS.register("rocket_tier_3",
            key -> new RocketItem(new Item.Properties().stacksTo(1).setId(key), RocketTier.TIER_3));
    public static final RegistryEntry<RocketItem> ROCKET_TIER_4 = ITEMS.register("rocket_tier_4",
            key -> new RocketItem(new Item.Properties().stacksTo(1).setId(key), RocketTier.TIER_4));

    // --- Cargo rockets (docs/CARGO-ROCKETS.md) --------------------------------
    /** Crafting intermediate: the pressurised hold a cargo rocket is built around. */
    public static final RegistryEntry<Item> CARGO_HULL = item("cargo_hull");
    /** Deploys an uncrewed cargo rocket onto a Cargo Pad. */
    public static final RegistryEntry<Item> CARGO_ROCKET = ITEMS.register("cargo_rocket",
            key -> new za.co.neroland.nerospace.route.CargoRocketItem(new Item.Properties().stacksTo(1).setId(key)));
    /** Not craftable: an undeliverable flight's cargo, never deleted. Right-click to unpack. */
    public static final RegistryEntry<Item> CARGO_CRATE = ITEMS.register("cargo_crate",
            key -> new za.co.neroland.nerospace.route.CargoCrateItem(new Item.Properties().stacksTo(1).setId(key)));

    // --- Creative travel devices --------------------------------------------
    public static final RegistryEntry<Item> STATION_COMPASS = ITEMS.register("station_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.STATION_LEVEL));
    public static final RegistryEntry<Item> GREENXERTZ_COMPASS = ITEMS.register("greenxertz_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.GREENXERTZ_LEVEL));
    public static final RegistryEntry<Item> CINDARA_COMPASS = ITEMS.register("cindara_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.CINDARA_LEVEL));
    public static final RegistryEntry<Item> GLACIRA_COMPASS = ITEMS.register("glacira_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.GLACIRA_LEVEL));
    public static final RegistryEntry<Item> LUNA_COMPASS = ITEMS.register("luna_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.LUNA_LEVEL));
    public static final RegistryEntry<Item> MARS_COMPASS = ITEMS.register("mars_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.MARS_LEVEL));
    public static final RegistryEntry<Item> NYXARA_COMPASS = ITEMS.register("nyxara_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.NYXARA_LEVEL));

    /** Station Charter: right-click founds a player station in the void station dimension + travels there. */
    public static final RegistryEntry<Item> STATION_CHARTER = ITEMS.register("station_charter",
            key -> new StationCharterItem(new Item.Properties().stacksTo(16).setId(key)));

    /** Creative-only Meteor Caller: right-click the ground to call a loot-bearing meteor down on that spot. */
    public static final RegistryEntry<Item> METEOR_CALLER = ITEMS.register("meteor_caller",
            key -> new MeteorCallerItem(new Item.Properties().stacksTo(1).setId(key)));

    /** Meteor Tracker: while held, shows the nearest tracked meteor's heading/distance/state (server-synced). */
    public static final RegistryEntry<Item> METEOR_TRACKER = item("meteor_tracker", p -> p.stacksTo(1));

    // --- Spawn eggs (lazy entity-type supplier; ruin warden is summon-only) ----
    public static final RegistryEntry<Item> XERTZ_STALKER_SPAWN_EGG = spawnEgg("xertz_stalker_spawn_egg", ModEntities.XERTZ_STALKER);
    public static final RegistryEntry<Item> QUARTZ_CRAWLER_SPAWN_EGG = spawnEgg("quartz_crawler_spawn_egg", ModEntities.QUARTZ_CRAWLER);
    public static final RegistryEntry<Item> GREENLING_SPAWN_EGG = spawnEgg("greenling_spawn_egg", ModEntities.GREENLING);
    public static final RegistryEntry<Item> ALIEN_VILLAGER_SPAWN_EGG = spawnEgg("alien_villager_spawn_egg", ModEntities.ALIEN_VILLAGER);
    public static final RegistryEntry<Item> CINDER_STALKER_SPAWN_EGG = spawnEgg("cinder_stalker_spawn_egg", ModEntities.CINDER_STALKER);
    public static final RegistryEntry<Item> FROST_STRIDER_SPAWN_EGG = spawnEgg("frost_strider_spawn_egg", ModEntities.FROST_STRIDER);
    public static final RegistryEntry<Item> MEADOW_LOPER_SPAWN_EGG = spawnEgg("meadow_loper_spawn_egg", ModEntities.MEADOW_LOPER);
    public static final RegistryEntry<Item> EMBER_STRUTTER_SPAWN_EGG = spawnEgg("ember_strutter_spawn_egg", ModEntities.EMBER_STRUTTER);
    public static final RegistryEntry<Item> WOOLLY_DRIFT_SPAWN_EGG = spawnEgg("woolly_drift_spawn_egg", ModEntities.WOOLLY_DRIFT);

    // --- Tool + armor materials --------------------------------------------
    //? if >=1.21.2 {
    public static final ToolMaterial NEROSIUM_TOOL_MATERIAL = new ToolMaterial(
            BlockTags.INCORRECT_FOR_IRON_TOOL, 350, 7.0F, 2.5F, 15, cTag("ingots/nerosium"));

    //? if >=1.21.4 {
    public static final ResourceKey<EquipmentAsset> OXYGEN_SUIT_ASSET = equipAsset("oxygen_suit");
    public static final ResourceKey<EquipmentAsset> OXYGEN_SUIT_T2_ASSET = equipAsset("oxygen_suit_t2");
    public static final ResourceKey<EquipmentAsset> OXYGEN_SUIT_HEAT_ASSET = equipAsset("oxygen_suit_heat");
    public static final ResourceKey<EquipmentAsset> OXYGEN_SUIT_COLD_ASSET = equipAsset("oxygen_suit_cold");
    //?} else {
    /*// 1.21.2 - 1.21.3: an armour material names its equipment model by id (models/equipment/<id>.json).
    public static final Identifier OXYGEN_SUIT_ASSET = equipAsset("oxygen_suit");
    public static final Identifier OXYGEN_SUIT_T2_ASSET = equipAsset("oxygen_suit_t2");
    public static final Identifier OXYGEN_SUIT_HEAT_ASSET = equipAsset("oxygen_suit_heat");
    public static final Identifier OXYGEN_SUIT_COLD_ASSET = equipAsset("oxygen_suit_cold");
    *///?}

    private static final Map<ArmorType, Integer> T1_DEFENSE =
            Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 7, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 3);
    private static final Map<ArmorType, Integer> T2_DEFENSE =
            Map.of(ArmorType.HELMET, 4, ArmorType.CHESTPLATE, 8, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 4);

    public static final ArmorMaterial OXYGEN_SUIT_MATERIAL = new ArmorMaterial(
            28, T1_DEFENSE, 12, SoundEvents.ARMOR_EQUIP_IRON, 1.5F, 0.0F, cTag("ingots/nerosteel"), OXYGEN_SUIT_ASSET);
    public static final ArmorMaterial OXYGEN_SUIT_T2_MATERIAL = new ArmorMaterial(
            36, T2_DEFENSE, 14, SoundEvents.ARMOR_EQUIP_NETHERITE, 2.0F, 0.0F, cTag("gems/cindrite"), OXYGEN_SUIT_T2_ASSET);
    public static final ArmorMaterial OXYGEN_SUIT_HEAT_MATERIAL = new ArmorMaterial(
            36, T2_DEFENSE, 14, SoundEvents.ARMOR_EQUIP_NETHERITE, 2.0F, 0.0F, cTag("gems/cindrite"), OXYGEN_SUIT_HEAT_ASSET);
    public static final ArmorMaterial OXYGEN_SUIT_COLD_MATERIAL = new ArmorMaterial(
            36, T2_DEFENSE, 14, SoundEvents.ARMOR_EQUIP_NETHERITE, 2.0F, 0.0F, cTag("gems/glacite"), OXYGEN_SUIT_COLD_ASSET);
    //?} else {
    /*// Minecraft 1.21.1: tools take a Tier; armour materials are entries of the ARMOR_MATERIAL registry (texture
    // textures/models/armor/<name>_layer_1|2.png, derived from the equipment textures at build time) and each
    // armour piece sets its own durability (durability multiplier 28 / 36, as the 1.21.2+ materials).
    public static final net.minecraft.world.item.Tier NEROSIUM_TOOL_MATERIAL = new net.minecraft.world.item.Tier() {
        @Override
        public int getUses() {
            return 350;
        }

        @Override
        public float getSpeed() {
            return 7.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 2.5F;
        }

        //? if >=1.20.5 {
        @Override
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return BlockTags.INCORRECT_FOR_IRON_TOOL;
        }
        //?} else {
        /^@Override
        public int getLevel() {
            return net.minecraft.world.item.Tiers.IRON.getLevel();
        }
        ^///?}

        @Override
        public int getEnchantmentValue() {
            return 15;
        }

        @Override
        public net.minecraft.world.item.crafting.Ingredient getRepairIngredient() {
            return net.minecraft.world.item.crafting.Ingredient.of(cTag("ingots/nerosium"));
        }
    };

    //? if >=1.20.5 {
    public static final RegistrationProvider<net.minecraft.world.item.ArmorMaterial> ARMOR_MATERIALS =
            RegistrationProvider.get(Registries.ARMOR_MATERIAL, NerospaceCommon.MOD_ID);
    //?}

    private static final Map<net.minecraft.world.item.ArmorItem.Type, Integer> T1_DEFENSE = Map.of(
            net.minecraft.world.item.ArmorItem.Type.HELMET, 3, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, 7,
            net.minecraft.world.item.ArmorItem.Type.LEGGINGS, 6, net.minecraft.world.item.ArmorItem.Type.BOOTS, 3);
    private static final Map<net.minecraft.world.item.ArmorItem.Type, Integer> T2_DEFENSE = Map.of(
            net.minecraft.world.item.ArmorItem.Type.HELMET, 4, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, 8,
            net.minecraft.world.item.ArmorItem.Type.LEGGINGS, 6, net.minecraft.world.item.ArmorItem.Type.BOOTS, 4);

    //? if >=1.20.5 {
    // An armour material entry plus the durability multiplier its pieces use.
    public record LegacyArmorMaterial(RegistryEntry<net.minecraft.world.item.ArmorMaterial> entry, int durability) {
    }
    //?} else {
    /^public record LegacyArmorMaterial(String name, int multiplier,
            Map<net.minecraft.world.item.ArmorItem.Type, Integer> defense, int enchantability,
            net.minecraft.sounds.SoundEvent sound, float toughness, String repairTag)
            implements net.minecraft.world.item.ArmorMaterial {
        @Override
        public int getDurabilityForType(net.minecraft.world.item.ArmorItem.Type type) {
            return switch (type) {
                case BOOTS -> 13 * multiplier;
                case LEGGINGS -> 15 * multiplier;
                case CHESTPLATE -> 16 * multiplier;
                case HELMET -> 11 * multiplier;
            };
        }

        @Override
        public int getDefenseForType(net.minecraft.world.item.ArmorItem.Type type) {
            return defense.getOrDefault(type, 0);
        }

        @Override
        public int getEnchantmentValue() {
            return enchantability;
        }

        @Override
        public net.minecraft.sounds.SoundEvent getEquipSound() {
            return sound;
        }

        @Override
        public net.minecraft.world.item.crafting.Ingredient getRepairIngredient() {
            return net.minecraft.world.item.crafting.Ingredient.of(cTag(repairTag));
        }

        @Override
        public String getName() {
            return NerospaceCommon.MOD_ID + ":" + name;
        }

        @Override
        public float getToughness() {
            return toughness;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    }
    ^///?}

    public static final LegacyArmorMaterial OXYGEN_SUIT_MATERIAL = armorMaterial("oxygen_suit", 28, T1_DEFENSE, 12,
            SoundEvents.ARMOR_EQUIP_IRON, 1.5F, "ingots/nerosteel");
    public static final LegacyArmorMaterial OXYGEN_SUIT_T2_MATERIAL = armorMaterial("oxygen_suit_t2", 36, T2_DEFENSE, 14,
            SoundEvents.ARMOR_EQUIP_NETHERITE, 2.0F, "gems/cindrite");
    public static final LegacyArmorMaterial OXYGEN_SUIT_HEAT_MATERIAL = armorMaterial("oxygen_suit_heat", 36, T2_DEFENSE,
            14, SoundEvents.ARMOR_EQUIP_NETHERITE, 2.0F, "gems/cindrite");
    public static final LegacyArmorMaterial OXYGEN_SUIT_COLD_MATERIAL = armorMaterial("oxygen_suit_cold", 36, T2_DEFENSE,
            14, SoundEvents.ARMOR_EQUIP_NETHERITE, 2.0F, "gems/glacite");

    //? if >=1.20.5 {
    private static LegacyArmorMaterial armorMaterial(String name, int durability,
            Map<net.minecraft.world.item.ArmorItem.Type, Integer> defense, int enchantability,
            net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound, float toughness, String repairTag) {
        RegistryEntry<net.minecraft.world.item.ArmorMaterial> entry = ARMOR_MATERIALS.register(name,
                key -> new net.minecraft.world.item.ArmorMaterial(defense, enchantability, sound,
                        () -> net.minecraft.world.item.crafting.Ingredient.of(cTag(repairTag)),
                        List.of(new net.minecraft.world.item.ArmorMaterial.Layer(
                                Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, name))),
                        toughness, 0.0F));
        return new LegacyArmorMaterial(entry, durability);
    }
    //?} else {
    /^private static LegacyArmorMaterial armorMaterial(String name, int durability,
            Map<net.minecraft.world.item.ArmorItem.Type, Integer> defense, int enchantability,
            net.minecraft.sounds.SoundEvent sound, float toughness, String repairTag) {
        return new LegacyArmorMaterial(name, durability, defense, enchantability, sound, toughness, repairTag);
    }
    ^///?}
    *///?}

    // --- Tools + armor items -----------------------------------------------
    public static final RegistryEntry<Item> NEROSIUM_PICKAXE =
            //? if >=1.21.5 {
            item("nerosium_pickaxe", p -> p.pickaxe(NEROSIUM_TOOL_MATERIAL, 1.0F, -2.8F));
            //?} else if >=1.21.2 {
            /*ITEMS.register("nerosium_pickaxe", key -> new net.minecraft.world.item.PickaxeItem(
                    NEROSIUM_TOOL_MATERIAL, 1.0F, -2.8F, new Item.Properties().setId(key)));
            *///?} else if >=1.20.5 {
            /*ITEMS.register("nerosium_pickaxe", key -> new net.minecraft.world.item.PickaxeItem(
                    NEROSIUM_TOOL_MATERIAL, new Item.Properties().attributes(
                            net.minecraft.world.item.PickaxeItem.createAttributes(NEROSIUM_TOOL_MATERIAL, 1.0F, -2.8F))));
            *///?} else {
            /*ITEMS.register("nerosium_pickaxe", key -> new net.minecraft.world.item.PickaxeItem(
                    NEROSIUM_TOOL_MATERIAL, 1, -2.8F, new Item.Properties()));
            *///?}

    public static final RegistryEntry<Item> OXYGEN_SUIT_HELMET = armor("oxygen_suit_helmet", OXYGEN_SUIT_MATERIAL, ArmorType.HELMET);
    public static final RegistryEntry<Item> OXYGEN_SUIT_CHESTPLATE = armor("oxygen_suit_chestplate", OXYGEN_SUIT_MATERIAL, ArmorType.CHESTPLATE);
    public static final RegistryEntry<Item> OXYGEN_SUIT_LEGGINGS = armor("oxygen_suit_leggings", OXYGEN_SUIT_MATERIAL, ArmorType.LEGGINGS);
    public static final RegistryEntry<Item> OXYGEN_SUIT_BOOTS = armor("oxygen_suit_boots", OXYGEN_SUIT_MATERIAL, ArmorType.BOOTS);
    public static final RegistryEntry<Item> OXYGEN_SUIT_T2_HELMET = armor("oxygen_suit_t2_helmet", OXYGEN_SUIT_T2_MATERIAL, ArmorType.HELMET);
    public static final RegistryEntry<Item> OXYGEN_SUIT_T2_CHESTPLATE = armor("oxygen_suit_t2_chestplate", OXYGEN_SUIT_T2_MATERIAL, ArmorType.CHESTPLATE);
    public static final RegistryEntry<Item> OXYGEN_SUIT_T2_LEGGINGS = armor("oxygen_suit_t2_leggings", OXYGEN_SUIT_T2_MATERIAL, ArmorType.LEGGINGS);
    public static final RegistryEntry<Item> OXYGEN_SUIT_T2_BOOTS = armor("oxygen_suit_t2_boots", OXYGEN_SUIT_T2_MATERIAL, ArmorType.BOOTS);
    public static final RegistryEntry<Item> OXYGEN_SUIT_HEAT_HELMET = armor("oxygen_suit_heat_helmet", OXYGEN_SUIT_HEAT_MATERIAL, ArmorType.HELMET);
    public static final RegistryEntry<Item> OXYGEN_SUIT_HEAT_CHESTPLATE = armor("oxygen_suit_heat_chestplate", OXYGEN_SUIT_HEAT_MATERIAL, ArmorType.CHESTPLATE);
    public static final RegistryEntry<Item> OXYGEN_SUIT_HEAT_LEGGINGS = armor("oxygen_suit_heat_leggings", OXYGEN_SUIT_HEAT_MATERIAL, ArmorType.LEGGINGS);
    public static final RegistryEntry<Item> OXYGEN_SUIT_HEAT_BOOTS = armor("oxygen_suit_heat_boots", OXYGEN_SUIT_HEAT_MATERIAL, ArmorType.BOOTS);
    public static final RegistryEntry<Item> OXYGEN_SUIT_COLD_HELMET = armor("oxygen_suit_cold_helmet", OXYGEN_SUIT_COLD_MATERIAL, ArmorType.HELMET);
    public static final RegistryEntry<Item> OXYGEN_SUIT_COLD_CHESTPLATE = armor("oxygen_suit_cold_chestplate", OXYGEN_SUIT_COLD_MATERIAL, ArmorType.CHESTPLATE);
    public static final RegistryEntry<Item> OXYGEN_SUIT_COLD_LEGGINGS = armor("oxygen_suit_cold_leggings", OXYGEN_SUIT_COLD_MATERIAL, ArmorType.LEGGINGS);
    public static final RegistryEntry<Item> OXYGEN_SUIT_COLD_BOOTS = armor("oxygen_suit_cold_boots", OXYGEN_SUIT_COLD_MATERIAL, ArmorType.BOOTS);
    /** Smithing upgrade: lines a T2 / heat / cryo suit piece against radiation (adds {@code nerospace:rad_lining}). */
    public static final RegistryEntry<Item> RAD_LINING = ITEMS.register("rad_lining",
            key -> new za.co.neroland.nerospace.suit.SuitModuleItem(new Item.Properties().setId(key),
                    za.co.neroland.nerospace.suit.SuitIds.RAD_LINING));
    /** 2.4.0: Europa's creative compass, appended after the last ModItems registration. No recipe. */
    public static final RegistryEntry<Item> EUROPA_COMPASS = ITEMS.register("europa_compass",
            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), ModDimensions.EUROPA_LEVEL));

    // --- helpers ------------------------------------------------------------
    private static RegistryEntry<Item> item(String name) {
        return item(name, p -> p);
    }

    private static RegistryEntry<Item> item(String name, UnaryOperator<Item.Properties> cfg) {
        return ITEMS.register(name, key -> new Item(cfg.apply(new Item.Properties().setId(key))));
    }

    //? if >=1.21.5 {
    private static RegistryEntry<Item> armor(String name, ArmorMaterial material, ArmorType type) {
        return item(name, p -> p.humanoidArmor(material, type));
    }
    //?} else if >=1.21.2 {
    /*private static RegistryEntry<Item> armor(String name, ArmorMaterial material, ArmorType type) {
        return ITEMS.register(name, key -> new net.minecraft.world.item.ArmorItem(material, type,
                new Item.Properties().setId(key)));
    }
    *///?} else if >=1.20.5 {
    /*private static RegistryEntry<Item> armor(String name, LegacyArmorMaterial material,
            net.minecraft.world.item.ArmorItem.Type type) {
        // The material registers in its own (ARMOR_MATERIAL) registry event, which a loader may fire after the item
        // one: take a registration reference by key, bound once the material registers.
        ResourceKey<net.minecraft.world.item.ArmorMaterial> materialKey =
                ResourceKey.create(Registries.ARMOR_MATERIAL, material.entry().id());
        return ITEMS.register(name, key -> new net.minecraft.world.item.ArmorItem(
                ((net.minecraft.core.MappedRegistry<net.minecraft.world.item.ArmorMaterial>)
                        net.minecraft.core.registries.BuiltInRegistries.ARMOR_MATERIAL)
                        .createRegistrationLookup().getOrThrow(materialKey),
                type, new Item.Properties().durability(type.getDurability(material.durability()))));
    }
    *///?} else {
    /*private static RegistryEntry<Item> armor(String name, LegacyArmorMaterial material,
            net.minecraft.world.item.ArmorItem.Type type) {
        return ITEMS.register(name, key -> new net.minecraft.world.item.ArmorItem(material, type, new Item.Properties()));
    }
    *///?}

    private static RegistryEntry<BlockItem> blockItem(String name, RegistryEntry<? extends Block> block) {
        // NOTE: 26.x Item.getDescriptionId() is final and resolves to item.nerospace.<id>; BlockItem no
        // longer delegates to the block's key. So every block item needs a matching item.nerospace.<id>
        // lang entry (mirrored from block.nerospace.<id>) or it shows the raw key — see en_us.json.
        return ITEMS.register(name, key -> new BlockItem(block.get(), new Item.Properties().setId(key)));
    }

    private static RegistryEntry<Item> spawnEgg(String name, RegistryEntry<? extends EntityType<? extends Mob>> type) {
        return ITEMS.register(name, key -> new NerospaceSpawnEggItem(new Item.Properties().setId(key), type));
    }

    private static RegistryEntry<Item> module(String name, ModuleType type) {
        return ITEMS.register(name, key -> new UpgradeModuleItem(new Item.Properties().setId(key), type));
    }

    private static TagKey<Item> cTag(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
    }

    //? if >=1.21.4 {
    private static ResourceKey<EquipmentAsset> equipAsset(String name) {
        return ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, name));
    }
    //?} else if >=1.21.2 {
    /*private static Identifier equipAsset(String name) {
        return Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, name);
    }
    *///?}

    /** Items grouped by the vanilla creative tab they should appear in (entries that are absent left out). */
    public static Map<ResourceKey<CreativeModeTab>, List<ItemLike>> creativeTabItems() {
        return Map.of(
                CreativeModeTabs.NATURAL_BLOCKS,
                present(NEROSIUM_ORE_ITEM, DEEPSLATE_NEROSIUM_ORE_ITEM,
                        NEROSTEEL_ORE_ITEM, XERTZ_QUARTZ_ORE_ITEM,
                        CINDRITE_ORE_ITEM, GLACITE_ORE_ITEM, METEOR_ROCK_ITEM,
                        METEOR_CORE_ITEM),
                CreativeModeTabs.BUILDING_BLOCKS,
                present(NEROSIUM_BLOCK_ITEM, RAW_NEROSIUM_BLOCK_ITEM,
                        NEROSTEEL_BLOCK_ITEM, CINDRITE_BLOCK_ITEM, GLACITE_BLOCK_ITEM,
                        STATION_FLOOR_ITEM, STATION_WALL_ITEM,
                        ALIEN_BRICKS_ITEM, CRACKED_ALIEN_BRICKS_ITEM, ALIEN_TILE_ITEM,
                        ALIEN_PILLAR_ITEM, ALIEN_LAMP_ITEM, ALIEN_CRYSTAL_BLOCK_ITEM,
                        VILLAGE_CORE_ITEM),
                CreativeModeTabs.INGREDIENTS,
                present(RAW_NEROSIUM, NEROSIUM_INGOT,
                        RAW_NEROSTEEL, NEROSTEEL_INGOT,
                        XERTZ_QUARTZ, CINDRITE, GLACITE,
                        NEROSIUM_DUST, ALIEN_FRAGMENT, ALIEN_TECH_SCRAP, ALIEN_CORE,
                        ROCKET_FUEL_CANISTER, CARGO_HULL, FRAME_CASING, GRAV_STRIDERS, DRIFT_FLEECE,
                        LOPER_HAUNCH, STRUTTER_DRUMSTICK),
                CreativeModeTabs.TOOLS_AND_UTILITIES,
                present(NEROSIUM_PICKAXE, ROCKET_FUEL_BUCKET, XERTZ_RESONATOR,
                        ROCKET_TIER_1, ROCKET_TIER_2, ROCKET_TIER_3, ROCKET_TIER_4,
                        CARGO_ROCKET,
                        STATION_COMPASS, GREENXERTZ_COMPASS, CINDARA_COMPASS,
                        GLACIRA_COMPASS, LUNA_COMPASS, MARS_COMPASS, NYXARA_COMPASS,
                        EUROPA_COMPASS, za.co.neroland.nerospace.world.planet.titan.TitanContent.TITAN_COMPASS,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.MERCURY_COMPASS,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.VENUS_COMPASS,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.JUPITER_COMPASS,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.SATURN_COMPASS,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.URANUS_COMPASS,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.NEPTUNE_COMPASS,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.PLUTO_COMPASS,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.GANYMEDE_COMPASS,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.CALLISTO_COMPASS,
                        za.co.neroland.nerospace.world.planet.belt.BeltContent.ASTEROID_BELT_COMPASS,
                        za.co.neroland.nerospace.world.planet.belt.DerelictContent.ROCK_HARPOON,
                        METEOR_CALLER, METEOR_TRACKER,
                        PIPE_FILTER, ADVANCED_PIPE_FILTER,
                        SPEED_UPGRADE, CAPACITY_UPGRADE,
                        STAR_GUIDE_BOOK, STATION_CHARTER),
                CreativeModeTabs.SPAWN_EGGS,
                present(XERTZ_STALKER_SPAWN_EGG, QUARTZ_CRAWLER_SPAWN_EGG,
                        GREENLING_SPAWN_EGG, ALIEN_VILLAGER_SPAWN_EGG, CINDER_STALKER_SPAWN_EGG,
                        FROST_STRIDER_SPAWN_EGG, MEADOW_LOPER_SPAWN_EGG, EMBER_STRUTTER_SPAWN_EGG,
                        WOOLLY_DRIFT_SPAWN_EGG,
                        za.co.neroland.nerospace.world.planet.luna.LunaContent.MOON_HOPPER_SPAWN_EGG,
                        za.co.neroland.nerospace.world.planet.mars.MarsContent.DUST_STRIDER_SPAWN_EGG,
                        za.co.neroland.nerospace.world.planet.nyxara.NyxaraContent.DUSK_MOTH_SPAWN_EGG,
                        za.co.neroland.nerospace.world.planet.europa.EuropaContent.LANTERN_DRIFTER_SPAWN_EGG,
                        za.co.neroland.nerospace.world.planet.europa.EuropaContent.VENT_RAY_SPAWN_EGG,
                        za.co.neroland.nerospace.world.planet.europa.EuropaContent.SHELL_SKATER_SPAWN_EGG,
                        za.co.neroland.nerospace.world.planet.titan.TitanContent.METHANE_SKIMMER_SPAWN_EGG,
                        za.co.neroland.nerospace.world.planet.titan.TitanContent.DUNE_DRIFTER_SPAWN_EGG),
                CreativeModeTabs.COMBAT,
                present(RAD_LINING,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.ACID_LINING,
                        za.co.neroland.nerospace.world.planet.solar.SolarContent.PRESSURE_LINING),
                CreativeModeTabs.FUNCTIONAL_BLOCKS,
                present(COMBUSTION_GENERATOR_ITEM, NEROSIUM_GRINDER_ITEM, PASSIVE_GENERATOR_ITEM, UNIVERSAL_PIPE_ITEM, OXYGEN_GENERATOR_ITEM, SOLAR_PANEL_ITEM, SOLAR_PANEL_T2_ITEM, SOLAR_PANEL_T3_ITEM, ROCKET_LAUNCH_PAD_ITEM, CARGO_PAD_ITEM, LAUNCH_GANTRY_ITEM, LAUNCH_CONTROLLER_ITEM, FUEL_TANK_ITEM, FUEL_REFINERY_ITEM, QUARRY_CONTROLLER_ITEM, QUARRY_LANDMARK_ITEM, TUNNEL_BORE_ITEM, TUNNEL_BORE_T2_ITEM, TUNNEL_BORE_T3_ITEM, TERRAFORMER_ITEM, HYDRATION_MODULE_ITEM, TERRAFORM_MONITOR_ITEM,
                        za.co.neroland.nerospace.world.planet.belt.DerelictContent.DRIFT_CATCHER_ITEM,
                        za.co.neroland.nerospace.world.station.shipyard.ShipyardContent.SHIPYARD_FABRICATOR_ITEM,
                        za.co.neroland.nerospace.world.station.shipyard.ShipyardContent.FUEL_DEPOT_TANK_ITEM,
                        LANDING_POD_ITEM, DOCKING_PORT_ITEM,
                        za.co.neroland.nerospace.satellite.SatelliteContent.GROUND_STATION_ITEM,
                        za.co.neroland.nerospace.satellite.SatelliteContent.SATELLITE_FRAME,
                        za.co.neroland.nerospace.satellite.SatelliteContent.SURVEY_SATELLITE,
                        za.co.neroland.nerospace.satellite.SatelliteContent.RELAY_SATELLITE,
                        za.co.neroland.nerospace.satellite.SatelliteContent.WATCH_SATELLITE,
                        za.co.neroland.nerospace.satellite.SatelliteContent.RELAY_UPLINK_ITEM,
                        za.co.neroland.nerospace.satellite.SatelliteContent.RELAY_RECEIVER_ITEM,
                        za.co.neroland.nerospace.satellite.SatelliteContent.MISSION_DISPLAY_ITEM,
                        FORTUNE_MODULE, SILK_TOUCH_MODULE, EVAPORATOR_MODULE,
                        STAR_GUIDE_ITEM));
    }

    /**
     * The values of the entries that are present, in order. On a Forge client that joined a server without
     * Nerospace or Neroland Core, the server's registry snapshot drops those mods' items and {@code get()} would
     * throw (MC-NEROSPACE-17); such entries are left out of the creative tabs instead.
     */
    @SafeVarargs
    public static List<ItemLike> present(java.util.function.Supplier<? extends ItemLike>... entries) {
        List<ItemLike> out = new ArrayList<>(entries.length);
        for (java.util.function.Supplier<? extends ItemLike> entry : entries) {
            if (RegistrationProvider.isPresent(entry)) {
                out.add(entry.get());
            }
        }
        return out;
    }

    /**
     * All mod items in a defined order, for the dedicated {@link ModCreativeTab}. Flattens
     * {@link #creativeTabItems()} (which still groups by vanilla theme) in a stable tab order.
     */
    public static List<ItemLike> creativeContents() {
        Map<ResourceKey<CreativeModeTab>, List<ItemLike>> groups = creativeTabItems();
        List<ItemLike> all = new ArrayList<>();
        for (ResourceKey<CreativeModeTab> tab : List.of(
                CreativeModeTabs.NATURAL_BLOCKS, CreativeModeTabs.BUILDING_BLOCKS,
                CreativeModeTabs.INGREDIENTS, CreativeModeTabs.TOOLS_AND_UTILITIES,
                CreativeModeTabs.COMBAT, CreativeModeTabs.FUNCTIONAL_BLOCKS,
                CreativeModeTabs.SPAWN_EGGS)) {
            List<ItemLike> group = groups.get(tab);
            if (group != null) {
                all.addAll(group);
            }
        }
        return all;
    }

    private ModItems() {
    }

    public static void init() {
    }
}
