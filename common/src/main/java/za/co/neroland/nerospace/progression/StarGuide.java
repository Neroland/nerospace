package za.co.neroland.nerospace.progression;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModItems;

/**
 * The Star Guide content table (chapters → steps, in code). Completion is advancement-driven — each
 * step names the advancement that completes it, and the menu packs per-chapter completion bitmasks
 * from {@code ServerPlayer.getAdvancements()}. Icons are suppliers because the table is built before
 * registry objects exist.
 *
 * <p>Cross-loader port note: two steps reference content not yet ported (the station-founding
 * {@code STATION_CHARTER} and the meadow-loper {@code LOPER_HAUNCH}); their icons are substituted with
 * ported stand-ins (Station Floor / Drift Fleece). Those steps' advancements stay unresolved, so they
 * read as incomplete — forward-looking guidance until those systems land.</p>
 */
public final class StarGuide {

    /**
     * One step of a chapter: icon + lang keys + the advancement that completes it. A {@code hidden} step is not
     * shown, hinted or counted toward the chapter until it is complete (the Luna cheese step).
     */
    public record Step(String id, Supplier<? extends ItemLike> icon, @Nullable Identifier advancement, boolean hidden,
            @Nullable Identifier gate) {

        public Step(String id, Supplier<? extends ItemLike> icon, Identifier advancement, boolean hidden) {
            this(id, icon, advancement, hidden, null);
        }

        public Step(String id, Supplier<? extends ItemLike> icon, Identifier advancement) {
            this(id, icon, advancement, false, null);
        }

        /**
         * A step completed by a Neroland Core player-scope record gate instead of an advancement (the Precursors
         * chapter reads NeroRuins' trail gates by id). Such a step has no advancement.
         */
        public static Step ofGate(String id, Supplier<? extends ItemLike> icon, Identifier gate) {
            return new Step(id, icon, null, false, gate);
        }

        public String titleKey() {
            return "gui.nerospace.star_guide.step." + this.id;
        }

        public String textKey() {
            return "gui.nerospace.star_guide.step." + this.id + ".text";
        }

        public ItemStack iconStack() {
            return new ItemStack(this.icon.get());
        }
    }

    /**
     * A chapter: lang key + ordered steps (≤ 16 so the completion bitmask fits a data slot). A chapter with a
     * {@code requiresMod} is shown only when that mod is loaded on the server (see {@link #availabilityMask}); such
     * chapters are appended after every unconditional one so the indices of the others never move.
     */
    public record Chapter(String id, List<Step> steps, @Nullable String requiresMod) {

        public Chapter(String id, List<Step> steps) {
            this(id, steps, null);
        }

        public String titleKey() {
            return "gui.nerospace.star_guide.chapter." + this.id;
        }

        /** Whether step {@code index} is shown for completion {@code mask}: every visible step, a hidden one once done. */
        public boolean isShown(int index, int mask) {
            return !this.steps.get(index).hidden() || (mask & (1 << index)) != 0;
        }

        /** Bits of the steps that count toward finishing the chapter (hidden steps never do). */
        public int requiredMask() {
            int mask = 0;
            for (int i = 0; i < this.steps.size(); i++) {
                if (!this.steps.get(i).hidden()) {
                    mask |= 1 << i;
                }
            }
            return mask;
        }

        /** Whether every required step is complete in {@code mask}. */
        public boolean isComplete(int mask) {
            int required = requiredMask();
            return (mask & required) == required;
        }
    }

    private static Identifier adv(String path) {
        return Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, path);
    }

    private static Step step(String id, Supplier<? extends ItemLike> icon, String advancementPath) {
        return new Step(id, icon, adv(advancementPath));
    }

    private static Step hiddenStep(String id, Supplier<? extends ItemLike> icon, String advancementPath) {
        return new Step(id, icon, adv(advancementPath), true);
    }

    /** An item icon by Nerospace id, looked up lazily (the table is built before registries are populated). */
    /** An item of Neroland Core's by id (Titan's clathrate, the solar worlds' raw ores), resolved at display time. */
    private static Supplier<ItemLike> coreItem(String path) {
        net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.fromNamespaceAndPath("nerolandcore", path);
        return () -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id);
    }

    private static Supplier<ItemLike> item(String path) {
        // Ores and their raw materials live in Neroland Core since its 1.25.0.
        net.minecraft.resources.Identifier id = za.co.neroland.nerolandcore.registry.LegacyIds.blockOrItem(NerospaceCommon.MOD_ID, path) != null
                ? net.minecraft.resources.Identifier.fromNamespaceAndPath("nerolandcore", path) : adv(path);
        return () -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id);
    }

    /**
     * One 2.0 Worlds chapter: arrive, first ore, first unique block used, survive the weather, terraform stage 1.
     * Step ids {@code worlds_<planet>_<step>}; advancements {@code worlds/<planet>/<step>} except the arrival, which
     * is the top-level planet advancement ({@code luna}, {@code mars}, {@code nyxara} are new; {@code greenxertz},
     * {@code cindara}, {@code glacira} are the 1.x ones, so a 1.6.0 visitor sees the step already done).
     */
    private static Chapter worlds(String planet, String arriveAdvancement, String oreIcon, String blockIcon,
            String weatherIcon) {
        return worlds(planet, arriveAdvancement, item(oreIcon), blockIcon, weatherIcon);
    }

    /** A Worlds chapter whose ore step shows an item given directly (the solar worlds: Neroland Core's raw ore). */
    private static Chapter worlds(String planet, String arriveAdvancement, Supplier<? extends ItemLike> oreIcon,
            String blockIcon, String weatherIcon) {
        String p = "worlds_" + planet + "_";
        String a = "worlds/" + planet + "/";
        return new Chapter("worlds_" + planet, List.of(
                step(p + "arrive", item(blockIcon), arriveAdvancement),
                step(p + "ore", oreIcon, a + "ore"),
                step(p + "block", item(blockIcon), a + "block"),
                step(p + "weather", item(weatherIcon), a + "weather"),
                step(p + "terraform", () -> ModBlocks.TERRAFORMER.get(), a + "terraform")));
    }

    /** The planet langIds of the Worlds chapters, by chapter id ({@code worlds_<planet>}). */
    public static final String WORLDS_PREFIX = "worlds_";

    /** The mod whose trail gates the Precursors chapter reads. Nerospace has no dependency on it of any kind. */
    public static final String NERORUINS = "neroruins";

    /**
     * The Precursor Trail worlds, in trail order; each has a gate {@code neroruins:trail/<world>}. Declared before
     * {@link #CHAPTERS}, whose initialiser reads it.
     */
    public static final List<String> PRECURSOR_TRAIL = List.of("luna", "mars", "cindara", "nyxara", "europa", "titan",
            "pluto");

    /** The chapters (order = chapter index used by menu completion bitmasks). */
    public static final List<Chapter> CHAPTERS = List.of(
            new Chapter("nerosium", List.of(
                    step("raw_nerosium", () -> ModItems.RAW_NEROSIUM.get(), "guide/raw_nerosium"),
                    step("nerosium_ingot", () -> ModItems.NEROSIUM_INGOT.get(), "root"),
                    step("nerosium_pickaxe", () -> ModItems.NEROSIUM_PICKAXE.get(), "guide/nerosium_pickaxe"))),
            new Chapter("machines", List.of(
                    step("nerosium_grinder", () -> ModBlocks.NEROSIUM_GRINDER.get(), "nerosium_grinder"),
                    step("nerosium_dust", () -> ModItems.NEROSIUM_DUST.get(), "guide/nerosium_dust"),
                    step("combustion_generator", () -> ModBlocks.COMBUSTION_GENERATOR.get(), "guide/combustion_generator"))),
            new Chapter("power_grid", List.of(
                    step("universal_pipe", () -> ModBlocks.UNIVERSAL_PIPE.get(), "guide/universal_pipe"),
                    step("battery", () -> za.co.neroland.nerolandcore.registry.ModBlocks.BATTERY.get(), "guide/battery"),
                    step("passive_generator", () -> ModBlocks.PASSIVE_GENERATOR.get(), "guide/passive_generator"),
                    step("configurator", coreItem("configurator"), "guide/configurator"))),
            new Chapter("rocketry", List.of(
                    step("rocket_fuel_canister", () -> ModItems.ROCKET_FUEL_CANISTER.get(), "guide/rocket_fuel_canister"),
                    step("rocket_launch_pad", () -> ModBlocks.ROCKET_LAUNCH_PAD.get(), "guide/rocket_launch_pad"),
                    step("rocket_tier_1", () -> ModItems.ROCKET_TIER_1.get(), "rocket"),
                    step("station", () -> ModBlocks.STATION_FLOOR.get(), "station"),
                    step("station_charter", () -> ModItems.STATION_CHARTER.get(), "guide/station_charter"))),
            new Chapter("new_worlds", List.of(
                    step("rocket_tier_2", () -> ModItems.ROCKET_TIER_2.get(), "guide/rocket_tier_2"),
                    step("greenxertz", () -> ModItems.NEROSTEEL_INGOT.get(), "greenxertz"),
                    step("nerosteel_ingot", () -> ModItems.RAW_NEROSTEEL.get(), "guide/nerosteel_ingot"),
                    step("rocket_tier_3", () -> ModItems.ROCKET_TIER_3.get(), "guide/rocket_tier_3"),
                    step("cindara", () -> ModItems.CINDRITE.get(), "cindara"),
                    step("cindrite", () -> ModBlocks.CINDRITE_BLOCK.get(), "guide/cindrite"),
                    step("rocket_tier_4", () -> ModItems.ROCKET_TIER_4.get(), "guide/rocket_tier_4"),
                    step("glacira", () -> ModItems.GLACITE.get(), "glacira"),
                    step("glacite", () -> ModBlocks.GLACITE_BLOCK.get(), "guide/glacite"))),
            new Chapter("mining", List.of(
                    step("quarry_landmark", () -> ModBlocks.QUARRY_LANDMARK.get(), "guide/quarry_landmark"),
                    step("frame_casing", () -> ModItems.FRAME_CASING.get(), "guide/frame_casing"),
                    step("quarry_controller", () -> ModBlocks.QUARRY_CONTROLLER.get(), "guide/quarry_controller"),
                    step("upgrade_module", coreItem("speed_module"), "guide/upgrade_module"))),
            new Chapter("vacuum", List.of(
                    step("oxygen_generator", () -> ModBlocks.OXYGEN_GENERATOR.get(), "guide/oxygen_generator"),
                    step("gas_tank", () -> za.co.neroland.nerolandcore.registry.ModBlocks.GAS_TANK.get(), "guide/gas_tank"),
                    step("oxygen_suit", () -> za.co.neroland.nerospace.suit.SuitItems.HELMET.get(), "guide/oxygen_suit"),
                    step("oxygen_suit_t2", () -> za.co.neroland.nerospace.suit.SuitItems.HELMET.get(), "guide/oxygen_suit_t2"),
                    step("thermal_suit", () -> za.co.neroland.nerospace.suit.SuitItems.THERMAL_WEAVE.get(), "guide/thermal_suit"),
                    step("cryo_suit", () -> za.co.neroland.nerospace.suit.SuitItems.CRYO_WEAVE.get(), "guide/cryo_suit"),
                    step("suit_fabricator", () -> za.co.neroland.nerospace.suit.SuitItems.FABRICATOR.get(), "guide/suit_fabricator"),
                    step("rad_lining_module", () -> ModItems.RAD_LINING.get(), "guide/rad_lining"),
                    step("first_flight", () -> za.co.neroland.nerospace.suit.SuitItems.FLIGHT_HARNESS.get(), "guide/first_flight"))),
            new Chapter("terraforming", List.of(
                    step("terraformer", () -> ModBlocks.TERRAFORMER.get(), "guide/terraformer"),
                    step("terraformed_ground", () -> ModBlocks.TERRAFORMER.get(), "guide/terraformed_ground"),
                    step("hydration_module", () -> ModBlocks.HYDRATION_MODULE.get(), "guide/hydration_module"),
                    step("living_world", () -> ModItems.MEADOW_LOPER_SPAWN_EGG.get(), "guide/living_world"),
                    // LOPER_HAUNCH not yet ported — substitute the Drift Fleece icon.
                    step("new_life", () -> ModItems.DRIFT_FLEECE.get(), "guide/new_life"))),
            new Chapter("meteor_events", List.of(
                    step("meteor_site", () -> ModItems.ALIEN_FRAGMENT.get(), "guide/alien_fragment"),
                    step("alien_tech", () -> ModItems.ALIEN_TECH_SCRAP.get(), "guide/alien_tech_scrap"),
                    step("alien_core", () -> ModItems.ALIEN_CORE.get(), "guide/alien_core"))),
            // Cargo rockets (docs/CARGO-ROCKETS.md): pad → rocket → the first unattended delivery, which is
            // code-granted by CargoFlights when the owner's first flight is delivered.
            new Chapter("freight", List.of(
                    step("cargo_pad", () -> ModBlocks.CARGO_PAD.get(), "guide/cargo_pad"),
                    step("cargo_rocket", () -> ModItems.CARGO_ROCKET.get(), "guide/cargo_rocket"),
                    step("first_freight", () -> ModItems.CARGO_CRATE.get(), "guide/first_freight"))),
            // ---- 2.0: Worlds chapters, APPENDED after the ten frozen 1.x chapters (index 10+). Chapter index and
            // step position are bitmask bits, so nothing above this line may move and new steps only append.
            // worlds_luna starts with the arrival step. The remaining Worlds steps go in BEFORE the hidden cheese
            // step while 2.0.0 is unreleased (the layout freezes at release); the cheese step stays last.
            new Chapter("worlds_luna", List.of(
                    step("worlds_luna_arrive", () -> za.co.neroland.nerospace.world.planet.luna.LunaContent.REGOLITH_ITEM.get(), "luna"),
                    step("worlds_luna_ore", item("raw_ilmenite"), "worlds/luna/ore"),
                    step("worlds_luna_block", item("polished_lunar_basalt"), "worlds/luna/block"),
                    step("worlds_luna_weather", item("lunar_basalt"), "worlds/luna/weather"),
                    step("worlds_luna_terraform", () -> ModBlocks.TERRAFORMER.get(), "worlds/luna/terraform"),
                    // The hidden cheese step stays LAST in worlds_luna (frozen at release with the rest of the layout).
                    hiddenStep("big_cheese", () -> za.co.neroland.nerospace.world.planet.luna.LunaContent.MOON_CHEESE.get(),
                            "luna/the_big_cheese"))),
            // ---- 2.0 Worlds chapters 11..15 (roster order). Append only: index = bitmask slot.
            worlds("mars", "mars", "raw_hematite", "martian_sandstone", "red_regolith"),
            worlds("cindara", "cindara", "cindrite", "magma_glass", "ash_layer"),
            worlds("glacira", "glacira", "glacite", "aurora_stone", "frost_crystal_cluster"),
            worlds("greenxertz", "greenxertz", "amber_sap", "bio_bark_log", "spore_moss"),
            worlds("nyxara", "nyxara", "voidglass", "dawnband_stone", "void_crystal"),
            // ---- 2.4 Europa (chapter 16). Written out like worlds_luna because of the hidden step, which stays last.
            new Chapter("worlds_europa", List.of(
                    step("worlds_europa_arrive", item("cut_europa_ice"), "europa"),
                    step("worlds_europa_ore", item("deuterium_shard"), "worlds/europa/ore"),
                    step("worlds_europa_block", item("cut_europa_ice"), "worlds/europa/block"),
                    step("worlds_europa_weather", item("oxidant_crystal"), "worlds/europa/weather"),
                    step("worlds_europa_terraform", () -> ModBlocks.TERRAFORMER.get(), "worlds/europa/terraform"),
                    hiddenStep("rare_earth",
                            () -> za.co.neroland.nerospace.world.planet.europa.EuropaContent.RAW_EUROPIUM.get(),
                            "europa/rare_earth"))),
            // ---- 2.7 Titan (chapter 17), appended. The ore is Neroland Core's methane clathrate, looked up by id.
            new Chapter("worlds_titan", List.of(
                    step("worlds_titan_arrive", item("tholin_sand"), "titan"),
                    step("worlds_titan_ore", coreItem("methane_clathrate"), "worlds/titan/ore"),
                    step("worlds_titan_block", item("tholin_bricks"), "worlds/titan/block"),
                    step("worlds_titan_weather", item("methane_bucket"), "worlds/titan/weather"),
                    step("worlds_titan_terraform", () -> ModBlocks.TERRAFORMER.get(), "worlds/titan/terraform"))),
            // ---- Solar System, appended. Each ore is Neroland Core's (1.29.0); the step shows its raw drop.
            worlds("mercury", "mercury", coreItem("raw_cinnabar"), "scorched_bricks", "sunbaked_regolith"),
            worlds("venus", "venus", coreItem("raw_tesserite"), "pyrite_bricks", "acid_crust"),
            worlds("jupiter", "jupiter", coreItem("raw_jovium"), "band_bricks", "ammonia_cloudstone"),
            worlds("saturn", "saturn", coreItem("raw_cronium"), "ring_bricks", "ring_dust_stone"),
            worlds("uranus", "uranus", coreItem("raw_caelite"), "cyan_bricks", "methane_slate"),
            worlds("neptune", "neptune", coreItem("raw_abyssite"), "storm_bricks", "wind_ridge_stone"),
            worlds("pluto", "pluto", coreItem("raw_charonite"), "nitrogen_bricks", "nitrogen_ice"),
            worlds("ganymede", "ganymede", coreItem("raw_ganymedite"), "groove_bricks", "grooved_terrain"),
            worlds("callisto", "callisto", coreItem("raw_callistite"), "crater_bricks", "crater_regolith"),
            // ---- 2.15 Precursors (chapter 27): shown only with NeroRuins. Each step reads one of NeroRuins' player-scope record gates by id through Core;
            // Nerospace never opens them and never checks them for access to anything.
            precursors(),
            // ---- 2.23 The Asteroid Belt (chapter 28), appended so that no earlier index moves.
            asteroidBelt(),
            // ---- 2.27 Packing (chapter 29), appended: what to take along, read before the trip and ticked off by it.
            new Chapter("packing", List.of(
                    step("pack_flight", () -> ModItems.ROCKET_FUEL_CANISTER.get(), "station"),
                    step("pack_station", () -> ModItems.STATION_CHARTER.get(), "guide/station_charter"),
                    step("pack_world", () -> ModBlocks.OXYGEN_GENERATOR.get(), "luna"))));

    /** The Asteroid Belt chapter: arrive, live there, then take rocks and wrecks apart. */
    private static Chapter asteroidBelt() {
        return new Chapter("asteroid_belt", List.of(
                step("belt_arrive", item("asteroid_belt_compass"), "asteroid_belt"),
                step("belt_ice", coreItem("volatile_ice_shard"), "worlds/asteroid_belt/ice"),
                step("belt_boots", item("mag_boots"), "worlds/asteroid_belt/boots"),
                step("belt_iridium", coreItem("raw_iridium"), "worlds/asteroid_belt/iridium"),
                step("belt_harpoon", item("rock_harpoon"), "worlds/asteroid_belt/harpoon"),
                step("belt_core", item("drive_core"), "worlds/asteroid_belt/core"),
                step("belt_dock", coreItem("field_repair_kit"), "worlds/asteroid_belt/dock"),
                step("belt_catcher", item("drift_catcher"), "worlds/asteroid_belt/catcher")));
    }

    /** The Precursors chapter: one step per trail world, then the finale ({@code neroruins:trail/complete}). */
    private static Chapter precursors() {
        List<Step> steps = new ArrayList<>();
        List<String> icons = List.of("lunar_basalt", "martian_sandstone", "magma_glass", "dawnband_stone",
                "cut_europa_ice", "tholin_bricks", "nitrogen_bricks");
        for (int i = 0; i < PRECURSOR_TRAIL.size(); i++) {
            String world = PRECURSOR_TRAIL.get(i);
            steps.add(Step.ofGate("precursors_" + world, item(icons.get(i)), trailGate(world)));
        }
        steps.add(Step.ofGate("precursors_complete", starlogShard(), trailGate("complete")));
        return new Chapter("precursors", List.copyOf(steps), NERORUINS);
    }

    /** NeroRuins' trail record gate {@code neroruins:trail/<path>}, named by id only. */
    public static Identifier trailGate(String path) {
        return Identifier.fromNamespaceAndPath(NERORUINS, "trail/" + path);
    }

    /** NeroRuins' Starlog Shard by id, or the Alien Core when it is not registered. */
    private static Supplier<ItemLike> starlogShard() {
        Identifier id = Identifier.fromNamespaceAndPath(NERORUINS, "starlog_shard");
        return () -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(id)
                .<ItemLike>map(item -> item).orElseGet(() -> ModItems.ALIEN_CORE.get());
    }

    public static final int CHAPTER_COUNT = CHAPTERS.size();

    private StarGuide() {
    }

    /** Total step count across the unconditional chapters, hidden steps excluded (they are bonuses, never required). */
    public static int totalSteps() {
        return totalSteps(0);
    }

    /** Total required steps across the chapters available under {@code availableMask} (see {@link #availabilityMask}). */
    public static int totalSteps(int availableMask) {
        int total = 0;
        for (int i = 0; i < CHAPTER_COUNT; i++) {
            if (isAvailable(i, availableMask)) {
                total += Integer.bitCount(CHAPTERS.get(i).requiredMask());
            }
        }
        return total;
    }

    // --- mod-gated chapters ---------------------------------------------------------------------------------

    /**
     * The bit a mod-gated chapter takes in an availability mask: its position among the mod-gated chapters, in table
     * order. -1 for an unconditional chapter.
     */
    public static int conditionalBit(int chapterIndex) {
        if (CHAPTERS.get(chapterIndex).requiresMod() == null) {
            return -1;
        }
        int bit = 0;
        for (int i = 0; i < chapterIndex; i++) {
            if (CHAPTERS.get(i).requiresMod() != null) {
                bit++;
            }
        }
        return bit;
    }

    /** Bit k set = the k-th mod-gated chapter's mod is loaded. Pure: {@code modLoaded} answers per mod id. */
    public static int availabilityMask(Predicate<String> modLoaded) {
        int mask = 0;
        int bit = 0;
        for (Chapter chapter : CHAPTERS) {
            if (chapter.requiresMod() != null) {
                if (modLoaded.test(chapter.requiresMod())) {
                    mask |= 1 << bit;
                }
                bit++;
            }
        }
        return mask;
    }

    /** Whether chapter {@code chapterIndex} is shown under {@code availableMask}: always, or when its mod is loaded. */
    public static boolean isAvailable(int chapterIndex, int availableMask) {
        int bit = conditionalBit(chapterIndex);
        return bit < 0 || (availableMask & (1 << bit)) != 0;
    }

    /** The chapter indices shown under {@code availableMask}, in table order (the Star Guide rail). */
    public static List<Integer> visibleChapters(int availableMask) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < CHAPTER_COUNT; i++) {
            if (isAvailable(i, availableMask)) {
                out.add(i);
            }
        }
        return out;
    }

    private static volatile int serverMask = -1;

    /**
     * This side's availability mask, from the platform's loaded-mod list (resolved once; the mod list never changes
     * after loading). Server code uses it directly; the client screen uses the mask the server syncs through the
     * menu, so a chapter is shown only when the server has the mod.
     */
    public static int availableMask() {
        int mask = serverMask;
        if (mask < 0) {
            mask = availabilityMask(za.co.neroland.nerospace.platform.Services.PLATFORM::isModLoaded);
            serverMask = mask;
        }
        return mask;
    }
}
