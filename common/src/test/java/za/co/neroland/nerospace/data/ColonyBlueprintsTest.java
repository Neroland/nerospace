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
 * the shape the generator promises (48 planetary buildings and the four phases of the Terraforming Spire, a full
 * floor, display names in {@code en_us}). Since 2.9.0 it also checks the Spire's wonder file
 * ({@code data/nerospace/nerocolonies/wonders/terraforming_spire.json}) against the rules NeroColonies 1.0.0 applies.
 * {@code tools/gen_colony_blueprints.py --check} is the fuller structural check.
 */
class ColonyBlueprintsTest {

    private static final Set<String> ALLOWED = Set.of("nerospace", "nerolandcore", "nerocolonies");
    private static final Set<String> AIR = Set.of("minecraft:air", "minecraft:cave_air", "minecraft:void_air");
    private static final Set<String> TYPES = Set.of("lunar_outpost", "martian_settlement", "cryo_station",
            "ember_forge", "canopy_commune", "twilight_enclave");

    /** The Terraforming Spire's phases, which every planetary colony type may raise. */
    private static final List<String> SPIRE = List.of("terraforming_spire_1", "terraforming_spire_2",
            "terraforming_spire_3", "terraforming_spire_4");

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
    @DisplayName("52 buildings, each keeping NeroColonies' mod-building rules")
    void pure() throws IOException {
        Map<String, JsonObject> all = blueprints();
        assertEquals(52, all.size(), all.keySet().toString());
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
            if (SPIRE.contains(id)) {
                assertEquals(TYPES.size(), types.size(), id + " is open to every planetary colony type");
            } else {
                assertEquals(1, types.size(), id);
            }
            for (JsonElement type : types) {
                assertTrue(TYPES.contains(type.getAsString()), id + " " + types);
            }
        }
    }

    @Test
    @DisplayName("the Terraforming Spire is a wonder of four phases that chain, grow and never shrink")
    void terraformingSpire() throws IOException {
        Map<String, JsonObject> all = blueprints();
        Path file = repoRoot().resolve(
                "common/src/main/resources/data/nerospace/nerocolonies/wonders/terraforming_spire.json");
        JsonObject wonder = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray phases = wonder.getAsJsonArray("phases");
        assertEquals(SPIRE.size(), phases.size());
        assertEquals("thriving", wonder.get("min_stage").getAsString());
        JsonArray types = wonder.getAsJsonArray("colony_types");
        assertEquals(TYPES.size(), types.size());
        for (JsonElement type : types) {
            assertTrue(TYPES.contains(type.getAsString()), "wonder type " + type);
        }
        int width = 0;
        int depth = 0;
        int height = 0;
        int bill = 0;
        for (int i = 0; i < phases.size(); i++) {
            assertEquals("nerospace:" + SPIRE.get(i), phases.get(i).getAsString(), "phase " + (i + 1));
            JsonObject phase = all.get(SPIRE.get(i));
            assertNotNull(phase, SPIRE.get(i));
            assertEquals(i + 1, phase.get("level").getAsInt(), SPIRE.get(i) + " level");
            if (i + 1 < phases.size()) {
                assertEquals(phases.get(i + 1).getAsString(), phase.get("upgrade_to").getAsString());
            } else {
                assertFalse(phase.has("upgrade_to"), "the last phase upgrades to nothing");
            }
            JsonArray layers = phase.getAsJsonArray("layers");
            int w = layers.get(0).getAsJsonArray().get(0).getAsString().length();
            int d = layers.get(0).getAsJsonArray().size();
            assertTrue(w >= width && d >= depth, SPIRE.get(i) + " shrinks");
            assertTrue(layers.size() > height, SPIRE.get(i) + " grows taller");
            int cost = 0;
            for (JsonElement material : phase.getAsJsonArray("materials")) {
                cost += material.getAsJsonObject().get("count").getAsInt();
            }
            assertTrue(cost > bill, SPIRE.get(i) + " costs more than the phase before it");
            width = w;
            depth = d;
            height = layers.size();
            bill = cost;
        }
        JsonObject effect = wonder.getAsJsonObject("effect");
        assertEquals("terraform", effect.get("type").getAsString());
        JsonArray steps = effect.getAsJsonArray("phases");
        assertEquals(phases.size(), steps.size());
        int radius = 0;
        double relief = 0.0D;
        for (JsonElement element : steps) {
            JsonObject step = element.getAsJsonObject();
            int r = step.get("radius").getAsInt();
            double o = step.get("oxygen_relief").getAsDouble();
            assertTrue(r >= 1 && r <= 256 && r > radius, "radius " + r);
            assertTrue(o >= 0.0D && o <= 1.0D && o > relief, "relief " + o);
            radius = r;
            relief = o;
        }
        assertEquals(1.0D, relief, "the crowned Spire lifts all oxygen demand");
        Path langFile = repoRoot().resolve("common/src/main/resources/assets/nerospace/lang/en_us.json");
        JsonObject lang = JsonParser.parseString(Files.readString(langFile, StandardCharsets.UTF_8)).getAsJsonObject();
        assertTrue(lang.has("wonder.nerospace.terraforming_spire"), "the wonder's display name");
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
