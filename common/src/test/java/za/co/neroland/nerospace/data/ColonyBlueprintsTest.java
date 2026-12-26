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
import java.util.HashMap;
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
 * ({@code data/nerospace/nerocolonies/wonders/terraforming_spire.json}) against the rules NeroColonies 1.0.0 applies,
 * since 2.10.0 the Spaceport, and since 2.11.0 the Spaceport's Cargo Pad and its tending file
 * ({@code data/nerospace/nerocolonies/tending/spaceport.json}).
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

    /** The Spaceport's levels, which every colony type may build (no {@code colony_types}). */
    private static final List<String> SPACEPORT = List.of("spaceport_1", "spaceport_2", "spaceport_3");

    /** The block-entity blocks a Spaceport places, which NeroColonies never replaces during an upgrade. */
    private static final Set<String> KEEP = Set.of("nerospace:fuel_tank", "nerospace:launch_gantry",
            "nerospace:cargo_pad", "nerospace:fuel_refinery");

    /** The launch-pad blocks: plain plates and (2.11.0) the Cargo Pad at the centre of the Spaceport's cargo bay. */
    private static final Set<String> PADS = Set.of("nerospace:rocket_launch_pad", "nerospace:cargo_pad");

    /** The Cargo Pad's plot cell (x from the centre column, z rows in from the south edge), from level II on. */
    private static final List<Integer> CARGO_PAD = List.of(6, 0, 7);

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
    @DisplayName("55 buildings, each keeping NeroColonies' mod-building rules")
    void pure() throws IOException {
        Map<String, JsonObject> all = blueprints();
        assertEquals(55, all.size(), all.keySet().toString());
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
            if (SPACEPORT.contains(id)) {
                assertFalse(json.has("colony_types"), id + " is open to every colony type");
                continue;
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

    /** A blueprint's cells keyed by plot cell: x from the centre column, y, z rows in from the south edge. */
    private static Map<List<Integer>, String> plotCells(JsonObject json) {
        JsonObject palette = json.getAsJsonObject("palette");
        JsonArray layers = json.getAsJsonArray("layers");
        int depth = layers.get(0).getAsJsonArray().size();
        int width = layers.get(0).getAsJsonArray().get(0).getAsString().length();
        Map<List<Integer>, String> out = new HashMap<>();
        for (int y = 0; y < layers.size(); y++) {
            JsonArray rows = layers.get(y).getAsJsonArray();
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z).getAsString();
                for (int x = 0; x < row.length(); x++) {
                    String key = String.valueOf(row.charAt(x));
                    if (palette.has(key)) {
                        out.put(List.of(x - width / 2, y, depth - 1 - z), palette.get(key).getAsString());
                    }
                }
            }
        }
        return out;
    }

    @Test
    @DisplayName("the Spaceport chains in three levels, keeps its pads open to the sky and its machines in place")
    void spaceport() throws IOException {
        Map<String, JsonObject> all = blueprints();
        int bill = 0;
        int pads = 0;
        for (int i = 0; i < SPACEPORT.size(); i++) {
            String id = SPACEPORT.get(i);
            JsonObject json = all.get(id);
            assertNotNull(json, id);
            assertEquals(i + 1, json.get("level").getAsInt(), id + " level");
            if (i + 1 < SPACEPORT.size()) {
                assertEquals("nerospace:" + SPACEPORT.get(i + 1), json.get("upgrade_to").getAsString());
            } else {
                assertFalse(json.has("upgrade_to"), "the last level upgrades to nothing");
            }
            int cost = 0;
            for (JsonElement material : json.getAsJsonArray("materials")) {
                cost += material.getAsJsonObject().get("count").getAsInt();
            }
            assertTrue(cost > bill, id + " costs more than the level before it");
            bill = cost;
            Map<List<Integer>, String> cells = plotCells(json);
            int height = json.getAsJsonArray("layers").size();
            int count = 0;
            for (Map.Entry<List<Integer>, String> cell : cells.entrySet()) {
                String block = blockId(cell.getValue());
                if (!PADS.contains(block) && !block.equals("nerospace:launch_gantry")) {
                    continue;
                }
                int x = cell.getKey().get(0);
                int y = cell.getKey().get(1);
                int z = cell.getKey().get(2);
                assertEquals(0, y, id + " has a pad or gantry off the floor layer");
                if (PADS.contains(block)) {
                    count++;
                }
                for (int above = 1; above < height; above++) {
                    String state = cells.get(List.of(x, above, z));
                    assertTrue(state == null || AIR.contains(blockId(state)),
                            id + " has " + state + " above the pad at " + x + "," + z);
                }
            }
            assertTrue(count >= 9 && count > pads, id + " has " + count + " pad cells");
            pads = count;
            assertEquals(i == 2 ? 1 : 0, cells.values().stream()
                    .filter(s -> blockId(s).equals("nerospace:launch_gantry")).count(), id + " gantries");
            // one Cargo Pad from level II, at the cargo bay's centre, ringed by plain plates (a full 3 x 3)
            assertEquals(i == 0 ? 0 : 1, cells.values().stream()
                    .filter(s -> blockId(s).equals("nerospace:cargo_pad")).count(), id + " Cargo Pads");
            if (i > 0) {
                assertEquals("nerospace:cargo_pad", cells.get(CARGO_PAD), id + " Cargo Pad cell");
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx != 0 || dz != 0) {
                            assertEquals("nerospace:rocket_launch_pad",
                                    cells.get(List.of(CARGO_PAD.get(0) + dx, 0, CARGO_PAD.get(2) + dz)),
                                    id + " plate beside the Cargo Pad");
                        }
                    }
                }
            }
            if (i + 1 < SPACEPORT.size()) {
                Map<List<Integer>, String> upper = plotCells(all.get(SPACEPORT.get(i + 1)));
                for (Map.Entry<List<Integer>, String> cell : cells.entrySet()) {
                    if (KEEP.contains(blockId(cell.getValue()))) {
                        assertEquals(cell.getValue(), upper.get(cell.getKey()),
                                id + " moves its " + cell.getValue() + " at " + cell.getKey());
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("the Spaceport's tending files keep its Fuel Tanks in canisters and level III's Fuel Refinery in ice")
    void spaceportTending() throws IOException {
        checkTending("spaceport", "spaceport_2", Map.of("nerospace:fuel_tank", "nerospace:rocket_fuel_canister"));
        checkTending("spaceport_3", "spaceport_3", Map.of("nerospace:fuel_tank", "nerospace:rocket_fuel_canister",
                "nerospace:fuel_refinery", "nerolandcore:volatile_ice_shard"));
    }

    /** One tending file: the one building it names, and per machine block the one item it keeps stocked. */
    private static void checkTending(String file, String building, Map<String, String> stock) throws IOException {
        Path path = repoRoot().resolve("common/src/main/resources/data/nerospace/nerocolonies/tending")
                .resolve(file + ".json");
        JsonObject tending = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray buildings = tending.getAsJsonArray("buildings");
        assertEquals(1, buildings.size(), buildings.toString());
        assertEquals("nerospace:" + building, buildings.get(0).getAsString());
        JsonObject json = blueprints().get(building);
        assertNotNull(json, building);
        JsonArray machines = tending.getAsJsonArray("machines");
        assertEquals(stock.size(), machines.size(), file);
        for (JsonElement element : machines) {
            JsonObject machine = element.getAsJsonObject();
            String block = machine.get("block").getAsString();
            assertFalse(machine.has("outputs") || machine.has("power"), "stocked only: " + machine);
            JsonArray lines = machine.getAsJsonArray(machine.has("fuel") ? "fuel" : "inputs");
            assertEquals(1, lines.size(), block);
            JsonObject line = lines.get(0).getAsJsonObject();
            assertEquals(stock.get(block), line.get("item").getAsString(), block);
            int keep = line.get("keep").getAsInt();
            assertTrue(keep >= 1 && keep <= 64, "keep " + keep);
            int budget = machine.get("budget").getAsInt();
            assertTrue(budget >= 1 && budget <= 256, "budget " + budget);
            assertTrue(json.getAsJsonObject("palette").entrySet().stream()
                    .anyMatch(e -> blockId(e.getValue().getAsString()).equals(block)), building + " places no " + block);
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
