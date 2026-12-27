package za.co.neroland.nerospace.world.station.shipyard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.world.station.shipyard.ShipyardCosts.Part;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardCosts.Product;

/** The yard's cost table against the ground recipes: the same parts, never dearer, and no way back to parts. */
class ShipyardCostsTest {

    private static final Path RECIPES = repoRoot().resolve("common/src/main/resources/data/nerospace/recipe");

    private static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("settings.gradle.kts"))) {
            dir = dir.getParent();
        }
        return java.util.Objects.requireNonNull(dir);
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    /** What the ground recipe takes, with a storage block counted as nine of its ingot. */
    private static Map<String, Integer> ground(Product product) throws IOException {
        JsonObject recipe = read(RECIPES.resolve(product.item() + ".json"));
        Map<String, Integer> out = new HashMap<>();
        if (recipe.has("pattern")) {
            JsonObject key = recipe.getAsJsonObject("key");
            for (JsonElement row : recipe.getAsJsonArray("pattern")) {
                for (char c : row.getAsString().toCharArray()) {
                    if (c != ' ') {
                        add(out, key.get(String.valueOf(c)).getAsString());
                    }
                }
            }
        } else {
            recipe.getAsJsonArray("ingredients").forEach(e -> add(out, e.getAsString()));
        }
        return out;
    }

    private static void add(Map<String, Integer> out, String id) {
        String plain = id.replace("nerospace:nerosteel_ingot", "#c:ingots/nerosteel")
                .replace("nerospace:nerosteel_block", "#c:storage_blocks/nerosteel");
        boolean block = plain.startsWith("#c:storage_blocks/");
        out.merge(block ? plain.replace("storage_blocks", "ingots") : plain, block ? 9 : 1, Integer::sum);
    }

    private static String id(Part part) {
        return part.tag().isEmpty() ? part.item().contains(":") ? part.item() : "nerospace:" + part.item()
                : "#" + part.tag();
    }

    @Test
    void everyRowIsTheGroundRecipe() throws IOException {
        int checked = 0;
        for (Product product : Product.values()) {
            if (!Files.exists(RECIPES.resolve(product.item() + ".json"))) {
                assertTrue(product.item().endsWith("_satellite"), product + " has a ground recipe");
                continue;
            }
            Map<String, Integer> row = new HashMap<>();
            product.parts().forEach(p -> row.merge(id(p), p.count(), Integer::sum));
            assertEquals(ground(product), row, product.toString());
            assertEquals(product.parts().size(), row.size(), product + " lists a part twice");
            checked++;
        }
        assertTrue(checked >= 5);
    }

    @Test
    void neverDearerAndNeverFree() {
        for (Product product : Product.values()) {
            for (Part part : product.parts()) {
                assertEquals(part.count(), ShipyardCosts.needed(part, 0));
                for (int discount = 0; discount <= 100; discount++) {
                    int needed = ShipyardCosts.needed(part, discount);
                    assertTrue(needed >= 1 && needed <= part.count(), product + " " + part + " at " + discount);
                }
            }
        }
        assertEquals(11, ShipyardCosts.needed(new Part("", "x", 14), 25));
    }

    /** No recipe of this mod takes a rocket or satellite apart, so a cheaper build cannot be turned into parts. */
    @Test
    void noRecipeTakesAProductApart() throws IOException {
        Set<String> products = new HashSet<>();
        for (Product p : Product.values()) {
            products.add("nerospace:" + p.item());
        }
        List<Path> files;
        try (Stream<Path> list = Files.walk(RECIPES)) {
            files = list.filter(f -> f.toString().endsWith(".json")).toList();
        }
        for (Path file : files) {
            JsonObject recipe = read(file);
            String result = recipe.has("result") && recipe.get("result").isJsonObject()
                    && recipe.getAsJsonObject("result").has("id")
                    ? recipe.getAsJsonObject("result").get("id").getAsString() : "";
            recipe.remove("result");
            for (String product : products) {
                if (recipe.toString().contains('"' + product + '"')) {
                    assertTrue(products.contains(result), file.getFileName() + " turns " + product + " into " + result);
                }
            }
        }
    }

    @Test
    void coversNeedsEveryPart() {
        int[] have = {11, 1};
        assertTrue(ShipyardCosts.covers(Product.ROCKET_TIER_1, have, 25));
        assertFalse(ShipyardCosts.covers(Product.ROCKET_TIER_1, have, 0));
        have[1] = 0;
        assertFalse(ShipyardCosts.covers(Product.ROCKET_TIER_1, have, 25));
    }

    @Test
    void stepSkipsWhatIsNotOffered() {
        boolean[] offered = {true, false, true};
        assertEquals(2, ShipyardCosts.step(0, 1, offered));
        assertEquals(0, ShipyardCosts.step(2, 1, offered));
        assertEquals(2, ShipyardCosts.step(0, -1, offered));
        assertEquals(0, ShipyardCosts.step(0, 1, new boolean[] {true, false}));
    }
}
