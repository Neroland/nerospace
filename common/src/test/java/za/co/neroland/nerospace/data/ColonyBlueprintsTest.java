package za.co.neroland.nerospace.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The planetary colony buildings Nerospace ships for NeroColonies (2.8.0) under
 * {@code data/nerospace/nerocolonies/blueprints/}. They are data only (Nerospace never depends on NeroColonies), so
 * this test checks the contract NeroColonies applies to a mod building when it loads them: only
 * {@code nerospace:}, {@code nerolandcore:} and {@code nerocolonies:} blocks (or air), only those namespaces as
 * materials, at least one material, never a Starter Works, {@code upgrade_to} only inside {@code nerospace}; plus
 * the shape the generator promises (48 buildings, a full floor, display names in {@code en_us}).
 * {@code tools/gen_colony_blueprints.py --check} is the fuller structural check.
 */
class ColonyBlueprintsTest {

    private static final Set<String> ALLOWED = Set.of("nerospace", "nerolandcore", "nerocolonies");
    private static final Set<String> AIR = Set.of("minecraft:air", "minecraft:cave_air", "minecraft:void_air");
    private static final Set<String> TYPES = Set.of("lunar_outpost", "martian_settlement", "cryo_station",
            "ember_forge", "canopy_commune", "twilight_enclave");

    private static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("common").resolve("src").resolve("main"))) {
            dir = dir.getParent();
        }
        assertNotNull(dir, "repository root not found");
        return dir;
    }

    private static Map<String, JsonObject> blueprints() throws IOException {
        Path folder = repoRoot().resolve("common/src/main/resources/data/nerospace/nerocolonies/blueprints");
        Map<String, JsonObject> out = new TreeMap<>();
        List<Path> files;
        try (Stream<Path> list = Files.list(folder)) {
            files = new ArrayList<>(list.filter(p -> p.toString().endsWith(".json")).toList());
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            out.put(name.substring(0, name.length() - 5),
                    JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject());
        }
        return out;
    }

    private static String blockId(String state) {
        int bracket = state.indexOf('[');
        String id = (bracket < 0 ? state : state.substring(0, bracket)).trim();
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static String namespace(String id) {
        return id.substring(0, id.indexOf(':'));
    }

    @Test
    @DisplayName("48 buildings, each keeping NeroColonies' mod-building rules")
    void pure() throws IOException {
        Map<String, JsonObject> all = blueprints();
        assertEquals(48, all.size(), all.keySet().toString());
        for (Map.Entry<String, JsonObject> entry : all.entrySet()) {
            String id = entry.getKey();
            JsonObject json = entry.getValue();
            assertFalse("founding".equals(json.get("stage").getAsString()), id + " is a Starter Works");
            for (Map.Entry<String, JsonElement> palette : json.getAsJsonObject("palette").entrySet()) {
                assertEquals(1, palette.getKey().length(), id + " palette key " + palette.getKey());
                String block = blockId(palette.getValue().getAsString());
                assertTrue(AIR.contains(block) || ALLOWED.contains(namespace(block)), id + " places " + block);
            }
            JsonArray materials = json.getAsJsonArray("materials");
            assertTrue(materials != null && materials.size() > 0, id + " lists no materials");
            for (JsonElement material : materials) {
                JsonObject m = material.getAsJsonObject();
                assertTrue(m.has("item") && !m.has("tag"), id + " material " + m);
                assertTrue(ALLOWED.contains(namespace(m.get("item").getAsString())), id + " material " + m);
                assertTrue(m.get("count").getAsInt() > 0, id + " material " + m);
            }
            if (json.has("upgrade_to")) {
                String next = json.get("upgrade_to").getAsString();
                assertEquals("nerospace", namespace(next), id + " upgrades out of its namespace");
                assertTrue(all.containsKey(next.substring(next.indexOf(':') + 1)), id + " upgrades to a missing "
                        + next);
            }
            JsonArray types = json.getAsJsonArray("colony_types");
            assertEquals(1, types.size(), id);
            assertTrue(TYPES.contains(types.get(0).getAsString()), id + " " + types);
        }
    }

    @Test
    @DisplayName("every building has a full floor, fits NeroColonies' default limits and a display name")
    void shapeAndNames() throws IOException {
        JsonObject lang;
        Path langFile = repoRoot().resolve("common/src/main/resources/assets/nerospace/lang/en_us.json");
        lang = JsonParser.parseString(Files.readString(langFile, StandardCharsets.UTF_8)).getAsJsonObject();
        for (Map.Entry<String, JsonObject> entry : blueprints().entrySet()) {
            String id = entry.getKey();
            JsonObject json = entry.getValue();
            String name = json.get("name").getAsString();
            assertEquals("blueprint.nerospace." + id, name);
            assertTrue(lang.has(name), "en_us has no " + name);
            JsonObject palette = json.getAsJsonObject("palette");
            JsonArray layers = json.getAsJsonArray("layers");
            assertTrue(layers.size() <= 40, id + " is " + layers.size() + " high");
            JsonArray floor = layers.get(0).getAsJsonArray();
            assertTrue(floor.size() <= 32, id + " is " + floor.size() + " deep");
            for (JsonElement row : floor) {
                String cells = row.getAsString();
                assertTrue(cells.length() <= 32, id + " is " + cells.length() + " wide");
                for (char c : cells.toCharArray()) {
                    String state = palette.has(String.valueOf(c)) ? palette.get(String.valueOf(c)).getAsString()
                            : null;
                    assertTrue(state != null && !AIR.contains(blockId(state)), id + " has a hole in its floor");
                }
            }
        }
    }
}
