package za.co.neroland.nerospace.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.world.level.block.state.properties.EnumProperty;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.ore.OreHost;

/** An ore that generates in more than one rock names the rock it replaces, in both feature formats. */
class OreHostDataTest {

    private static final Map<String, EnumProperty<OreHost>> ORES = Map.ofEntries(
            Map.entry("nerosium_ore", OreHost.NEROSIUM), Map.entry("nerosteel_ore", OreHost.NEROSTEEL),
            Map.entry("xertz_quartz_ore", OreHost.OVERWORLD_STONES), Map.entry("cindrite_ore", OreHost.OVERWORLD_STONES),
            Map.entry("glacite_ore", OreHost.OVERWORLD_STONES), Map.entry("amber_sap_ore", OreHost.OVERWORLD_STONES),
            Map.entry("ilmenite_ore", OreHost.ILMENITE), Map.entry("cheese_ore", OreHost.CHEESE),
            Map.entry("hematite_ore", OreHost.HEMATITE), Map.entry("voidglass_ore", OreHost.VOIDGLASS),
            Map.entry("brine_salt_ore", OreHost.BRINE_SALT));

    @Test
    void oresMatchTheRockTheyReplace() throws IOException {
        assertEquals(31, check("resources/data/nerospace/worldgen/configured_feature", "Name", "Properties"));
        assertEquals(31, check("resources-26.3/data/nerospace/worldgen/feature", "id", "properties"));
    }

    private static int check(String folder, String id, String properties) throws IOException {
        List<Path> files;
        try (Stream<Path> found = Files.list(commonMain().resolve(folder))) {
            files = found.filter(p -> p.toString().endsWith(".json")).collect(Collectors.toList());
        }
        int checked = 0;
        for (Path file : files) {
            JsonObject feature = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonObject config = feature.has("config") ? feature.getAsJsonObject("config") : feature;
            if (!config.has("targets") || !config.get("targets").isJsonArray()) {
                continue;
            }
            for (JsonElement element : config.getAsJsonArray("targets")) {
                JsonElement state = element.getAsJsonObject().get("state");
                String name = state.isJsonObject() ? state.getAsJsonObject().get(id).getAsString() : state.getAsString();
                EnumProperty<OreHost> hosts = ORES.get(name.replace("nerolandcore:", ""));
                if (hosts == null) {
                    continue;
                }
                String where = file.getFileName() + ": " + name;
                assertTrue(state.isJsonObject(), where);
                JsonObject values = state.getAsJsonObject().getAsJsonObject(properties);
                assertNotNull(values, where);
                String host = values.get("host").getAsString();
                assertEquals(rock(element.getAsJsonObject().getAsJsonObject("target")), host, where);
                assertTrue(hosts.getValue(host).isPresent(), where + " cannot be in " + host);
                checked++;
            }
        }
        return checked;
    }

    private static String rock(JsonObject target) {
        if (target.has("block")) {
            return target.get("block").getAsString().replaceFirst("^.*:", "");
        }
        return target.get("tag").getAsString().replaceFirst("^minecraft:", "").replace("_ore_replaceables", "");
    }

    private static Path commonMain() {
        for (Path p = Path.of(System.getProperty("user.dir")).toAbsolutePath(); p != null; p = p.getParent()) {
            if (Files.isDirectory(p.resolve("common/src/main"))) {
                return p.resolve("common/src/main");
            }
        }
        throw new IllegalStateException("common/src/main not found");
    }
}
