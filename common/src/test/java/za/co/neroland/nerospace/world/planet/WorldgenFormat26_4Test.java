package za.co.neroland.nerospace.world.planet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Minecraft 26.4 dropped the {@code minecraft:interpolated} density function (now {@code minecraft:upscale} with a cell
 * size and mode per axis) and the noise settings' {@code default_block} (the material rule must end in a block). One
 * leftover {@code interpolated} fails the density function registry, and with it world creation.
 */
class WorldgenFormat26_4Test {

    private static final List<String> TREES_26_4 = List.of("resources", "resources-26.1", "resources-26.3", "resources-26.4");
    private static final String WORLDGEN = "data/nerospace/worldgen/";

    /** The worldgen files a 26.4 build ships: later overlays replace earlier files of the same path. */
    private static Map<String, Path> effective(List<String> trees) throws IOException {
        Path main = PlanetNoiseTest.main();
        Assumptions.assumeTrue(main != null, "common sources not found");
        Map<String, Path> out = new TreeMap<>();
        for (String tree : trees) {
            Path dir = main.resolve(tree).resolve(WORLDGEN);
            if (!Files.isDirectory(dir)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(dir)) {
                files.filter(p -> p.toString().endsWith(".json"))
                        .forEach(p -> out.put(dir.relativize(p).toString().replace('\\', '/'), p));
            }
        }
        return out;
    }

    private static JsonElement json(Path f) throws IOException {
        return JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8));
    }

    private static boolean usesType(JsonElement e, String type) {
        if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) {
                if (usesType(x, type)) {
                    return true;
                }
            }
        } else if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("type") && o.get("type").isJsonPrimitive() && type.equals(o.get("type").getAsString())) {
                return true;
            }
            for (Map.Entry<String, JsonElement> entry : o.entrySet()) {
                if (usesType(entry.getValue(), type)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The 26.3 spelling of a density function tree rewritten to 26.4's, as vanilla rewrote its own files. */
    private static JsonElement upscaled(JsonElement e) {
        if (e.isJsonArray()) {
            JsonArray out = new JsonArray();
            e.getAsJsonArray().forEach(x -> out.add(upscaled(x)));
            return out;
        }
        if (!e.isJsonObject()) {
            return e;
        }
        JsonObject o = e.getAsJsonObject();
        if (o.has("type") && "minecraft:interpolated".equals(o.get("type").getAsString())) {
            JsonObject out = new JsonObject();
            out.addProperty("type", "minecraft:upscale");
            out.add("input", upscaled(o.get("input")));
            out.add("x", axis(o.get("cell_size_xz").getAsInt()));
            out.add("y", axis(o.get("cell_size_y").getAsInt()));
            out.add("z", axis(o.get("cell_size_xz").getAsInt()));
            return out;
        }
        JsonObject out = new JsonObject();
        o.entrySet().forEach(entry -> out.add(entry.getKey(), upscaled(entry.getValue())));
        return out;
    }

    private static JsonObject axis(int cellSize) {
        JsonObject a = new JsonObject();
        a.addProperty("cell_size", cellSize);
        a.addProperty("mode", "interpolate_linear");
        return a;
    }

    @Test
    @DisplayName("no worldgen file a 26.4 build ships uses minecraft:interpolated")
    void noInterpolated() throws IOException {
        Map<String, Path> files = effective(TREES_26_4);
        assertTrue(files.size() > 300, "26.4 worldgen files found: " + files.size());
        for (Map.Entry<String, Path> f : files.entrySet()) {
            assertFalse(usesType(json(f.getValue()), "minecraft:interpolated"), f.getKey() + " still uses interpolated");
        }
    }

    @Test
    @DisplayName("the 26.4 density functions are the 26.3 ones with interpolated rewritten to upscale")
    void densityFunctionsMatch263() throws IOException {
        Map<String, Path> before = effective(List.of("resources", "resources-26.1", "resources-26.3"));
        Map<String, Path> after = effective(TREES_26_4);
        int rewritten = 0;
        for (Map.Entry<String, Path> f : before.entrySet()) {
            if (!f.getKey().startsWith("density_function/")) {
                continue;
            }
            JsonElement old = json(f.getValue());
            assertEquals(upscaled(old), json(after.get(f.getKey())), f.getKey());
            if (usesType(old, "minecraft:interpolated")) {
                rewritten++;
            }
        }
        assertTrue(rewritten >= 44, "rewritten density functions: " + rewritten);
    }

    @Test
    @DisplayName("no 26.4 fluid tag names a flowing fluid (26.4 has none, and one missing entry drops the whole tag)")
    void fluidTagsNameNoFlowingFluid() throws IOException {
        Path main = PlanetNoiseTest.main();
        Assumptions.assumeTrue(main != null, "common sources not found");
        Map<String, Path> tags = new TreeMap<>();
        for (String tree : TREES_26_4) {
            Path data = main.resolve(tree).resolve("data");
            if (!Files.isDirectory(data)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(data)) {
                files.filter(p -> p.toString().replace('\\', '/').contains("/tags/fluid/") && p.toString().endsWith(".json"))
                        .forEach(p -> tags.put(data.relativize(p).toString().replace('\\', '/'), p));
            }
        }
        assertTrue(tags.containsKey("c/tags/fluid/rocket_fuel.json"), "rocket fuel tag found");
        for (Map.Entry<String, Path> tag : tags.entrySet()) {
            for (JsonElement value : json(tag.getValue()).getAsJsonObject().getAsJsonArray("values")) {
                String id = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
                assertFalse(id.contains(":flowing_"), tag.getKey() + " names " + id);
            }
        }
    }

    @Test
    @DisplayName("every 26.4 noise setting drops default_block and ends its material rule in that block")
    void materialRuleEndsInDefaultBlock() throws IOException {
        Map<String, Path> before = effective(List.of("resources", "resources-26.1", "resources-26.3"));
        Map<String, Path> after = effective(TREES_26_4);
        int planets = 0;
        for (Map.Entry<String, Path> f : after.entrySet()) {
            if (!f.getKey().startsWith("noise_settings/")) {
                continue;
            }
            JsonObject settings = json(f.getValue()).getAsJsonObject();
            assertFalse(settings.has("default_block"), f.getKey() + " still sets default_block");
            JsonObject rule = settings.getAsJsonObject("material_rule");
            assertEquals("minecraft:sequence", rule.get("type").getAsString(), f.getKey());
            JsonArray sequence = rule.getAsJsonArray("sequence");
            JsonObject last = sequence.get(sequence.size() - 1).getAsJsonObject();
            assertEquals("minecraft:block", last.get("type").getAsString(), f.getKey() + " has no fallback block");
            JsonObject old = json(before.get(f.getKey())).getAsJsonObject();
            assertEquals(old.get("default_block"), last.get("result_state"), f.getKey() + " fallback differs from 26.3");
            planets++;
        }
        assertTrue(planets >= 17, "26.4 noise settings found: " + planets);
    }
}
