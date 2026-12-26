package za.co.neroland.nerospace.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.TestResourcePaths;
import za.co.neroland.nerospace.machine.GrinderRows;
import za.co.neroland.nerospace.suit.SuitIds;

/**
 * Every item and block new in 2.7.0 (the Pathfinder Suit and Titan) has a survival source: a recipe whose output is
 * that item (with an unlock advancement), a block loot table, a creature drop or a grinder row. Items with no source
 * by design are allow-listed with the reason.
 */
class SurvivalSources270Test {

    /** Suit ids that are data only in 2.7.0 (not registered as items), so they need no source. */
    private static final Set<String> SUIT_DATA_ONLY = Set.of(SuitIds.EVA_THRUSTERS,
            SuitIds.TOOL_LINK, SuitIds.UPLINK_VISOR, SuitIds.MAG_CLAMPS);

    /** Registered with no survival source on purpose. */
    private static final Map<String, String> NO_SOURCE = Map.of(
            SuitIds.HARDPOINT, "inert hook: no recipe, hidden from the creative tab (suit design)",
            "nerospace:titan_compass", "creative-only travel device, like every destination compass",
            "nerospace:methane_skimmer_spawn_egg", "spawn egg",
            "nerospace:dune_drifter_spawn_egg", "spawn egg");

    /** Item id to the sources that must exist for it. A source is "recipe:<file>", "loot:<table>" or "grinder". */
    private static final Map<String, List<String>> SOURCES = new LinkedHashMap<>();

    static {
        // Pathfinder pieces, made by the legacy suit recipes (which now output Pathfinder pieces) and sold by cultures.
        source("nerospace:suit_helmet", "recipe:oxygen_suit_helmet");
        source("nerospace:suit_chestplate", "recipe:oxygen_suit_chestplate");
        source("nerospace:suit_leggings", "recipe:oxygen_suit_leggings");
        source("nerospace:suit_boots", "recipe:oxygen_suit_boots");
        source("nerospace:suit_fabricator", "recipe:suit_fabricator", "loot:blocks/suit_fabricator");
        source("nerospace:suit_dock", "recipe:suit_dock", "loot:blocks/suit_dock");
        for (String id : List.of(SuitIds.PLATING_MK2, SuitIds.PLATING_MK3, SuitIds.PLATING_MK4, SuitIds.THERMAL_WEAVE,
                SuitIds.CRYO_WEAVE, SuitIds.ADAPTIVE_WEAVE, SuitIds.RAD_LINING, SuitIds.LIFE_SUPPORT_TANK,
                SuitIds.O2_RECLAIMER, SuitIds.POWER_CELL, SuitIds.SOLAR_SKIN, SuitIds.KINETIC_SHIELD, SuitIds.JUMP_JET,
                SuitIds.FLIGHT_HARNESS, SuitIds.NIGHT_VISOR, SuitIds.SURVEY_SCANNER, SuitIds.SPORE_FILTER,
                SuitIds.STRIDE_SERVOS, SuitIds.LEAP_SERVOS, SuitIds.SHOCK_ABSORBERS, SuitIds.GLIDE_FINS,
                SuitIds.ACID_LINING, SuitIds.PRESSURE_LINING,
                SuitIds.MAG_BOOTS, SuitIds.MANOEUVRING_THRUSTER, SuitIds.RAD_GAUGE)) {
            source(id, "recipe:" + id.substring(id.indexOf(':') + 1));
        }
        // Titan: natural blocks drop themselves, building blocks are crafted, resin is ground or dropped.
        for (String natural : List.of("titan_ice", "tholin_sand", "methane_frost", "cryolava_rock")) {
            source("nerospace:" + natural, "loot:blocks/" + natural);
        }
        source("nerospace:tholin_sandstone", "recipe:tholin_sandstone", "loot:blocks/tholin_sandstone");
        source("nerospace:tholin_bricks", "recipe:tholin_bricks", "loot:blocks/tholin_bricks");
        source("nerospace:tholin_brick_stairs", "recipe:tholin_brick_stairs");
        source("nerospace:tholin_brick_slab", "recipe:tholin_brick_slab");
        source("nerospace:tholin_brick_wall", "recipe:tholin_brick_wall");
        source("nerospace:titan_ice_bricks", "recipe:titan_ice_bricks");
        source("nerospace:cut_titan_ice", "recipe:cut_titan_ice");
        source("nerospace:methane_bucket", "recipe:methane_bucket_from_clathrate");
        source("nerospace:tholin_resin", "grinder", "loot:entities/methane_skimmer");
    }

    /** Every Titan item and block item registered in 2.7.0 ({@code TitanContent}), in registration order. */
    private static final List<String> TITAN_ITEMS = List.of("titan_ice", "tholin_sand", "tholin_sandstone",
            "methane_frost", "cryolava_rock", "tholin_bricks", "tholin_brick_stairs", "tholin_brick_slab",
            "tholin_brick_wall", "titan_ice_bricks", "cut_titan_ice", "methane_bucket", "tholin_resin", "titan_compass",
            "methane_skimmer_spawn_egg", "dune_drifter_spawn_egg");

    private static void source(String id, String... sources) {
        SOURCES.put(id, List.of(sources));
    }

    @Test
    @DisplayName("every 2.7.0 suit and Titan item is either sourced or allow-listed with a reason")
    void everyNewItemIsCovered() throws IllegalAccessException {
        Set<String> ids = new TreeSet<>();
        for (Field f : SuitIds.class.getFields()) {
            if (Modifier.isStatic(f.getModifiers()) && f.getType() == String.class) {
                ids.add((String) f.get(null));
            }
        }
        ids.removeAll(SUIT_DATA_ONLY);
        ids.addAll(List.of("nerospace:suit_helmet", "nerospace:suit_chestplate", "nerospace:suit_leggings",
                "nerospace:suit_boots", "nerospace:suit_fabricator", "nerospace:suit_dock"));
        for (String titan : TITAN_ITEMS) {
            ids.add("nerospace:" + titan);
        }
        List<String> missing = new ArrayList<>();
        for (String id : ids) {
            if (!SOURCES.containsKey(id) && !NO_SOURCE.containsKey(id)) {
                missing.add(id);
            }
        }
        assertTrue(missing.isEmpty(), "no survival source and not allow-listed: " + missing);
    }

    @Test
    @DisplayName("each listed source exists and yields the item; each recipe has an unlock advancement")
    void sourcesExist() throws IOException {
        for (Map.Entry<String, List<String>> e : SOURCES.entrySet()) {
            String id = e.getKey();
            for (String src : e.getValue()) {
                if (src.equals("grinder")) {
                    GrinderRows.Row row = null;
                    for (GrinderRows.Row r : GrinderRows.TITAN) {
                        if (r.output().equals(id)) {
                            row = r;
                        }
                    }
                    assertNotNull(row, id + " has a grinder row");
                } else if (src.startsWith("recipe:")) {
                    String name = src.substring("recipe:".length());
                    assertEquals(id, resultId(json("/data/nerospace/recipe/" + name + ".json")), name + " output");
                    assertTrue(advancement(name), name + " has a recipe unlock advancement");
                } else if (src.startsWith("loot:")) {
                    String table = src.substring("loot:".length());
                    String text = json("/data/nerospace/loot_table/" + table + ".json").toString();
                    assertTrue(text.contains("\"" + id + "\""), table + " drops " + id);
                } else {
                    fail("unknown source kind " + src);
                }
            }
        }
    }

    private static boolean advancement(String recipe) {
        for (String folder : List.of("equipment", "building", "misc", "tools", "blocks", "redstone")) {
            String path = TestResourcePaths.datapack("/data/nerospace/advancement/recipes/" + folder + "/" + recipe
                    + ".json");
            if (SurvivalSources270Test.class.getResource(path) != null) {
                return true;
            }
        }
        return false;
    }

    private static String resultId(JsonObject recipe) {
        JsonElement result = recipe.get("result");
        assertNotNull(result, "recipe has a result");
        if (result.isJsonPrimitive()) {
            return result.getAsString();
        }
        JsonObject o = result.getAsJsonObject();
        return o.has("id") ? o.get("id").getAsString() : o.get("item").getAsString();
    }

    private static JsonObject json(String path) throws IOException {
        try (InputStream in = SurvivalSources270Test.class.getResourceAsStream(TestResourcePaths.datapack(path))) {
            assertNotNull(in, "missing " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
