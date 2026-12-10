package za.co.neroland.nerospace.data;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * No two crafting recipes take the same grid. Two shaped recipes with the same pattern and ingredients (or two
 * shapeless recipes with the same ingredients) mean the game always picks one and the other can never be crafted,
 * as happened to the Universal Pipe and the Suit Fabricator. Mirrored patterns are compared too.
 */
class RecipeClashTest {

    private static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("common").resolve("src").resolve("main"))) {
            dir = dir.getParent();
        }
        assertNotNull(dir, "repository root not found");
        return dir;
    }

    @Test
    @DisplayName("no two crafting recipes share a grid")
    void noTwoRecipesShareAGrid() throws IOException {
        Path folder = repoRoot().resolve("common/src/main/resources/data/nerospace/recipe");
        Map<String, String> seen = new TreeMap<>();
        List<String> clashes = new ArrayList<>();
        try (Stream<Path> list = Files.list(folder)) {
            for (Path file : list.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                JsonObject recipe = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                        .getAsJsonObject();
                String name = file.getFileName().toString();
                for (String key : signatures(recipe)) {
                    String other = seen.putIfAbsent(key, name);
                    if (other != null && !other.equals(name)) {
                        clashes.add(other + " and " + name);
                    }
                }
            }
        }
        assertTrue(clashes.isEmpty(), "recipes with the same crafting grid: " + clashes);
    }

    /** The grid keys of a crafting recipe (a shaped one and its mirror), or none for any other recipe type. */
    private static List<String> signatures(JsonObject recipe) {
        String type = recipe.has("type") ? recipe.get("type").getAsString() : "";
        if (type.equals("minecraft:crafting_shaped")) {
            JsonObject keys = recipe.getAsJsonObject("key");
            JsonArray pattern = recipe.getAsJsonArray("pattern");
            StringBuilder plain = new StringBuilder("shaped");
            StringBuilder mirror = new StringBuilder("shaped");
            for (JsonElement row : pattern) {
                String line = row.getAsString();
                plain.append('|');
                mirror.append('|');
                for (int i = 0; i < line.length(); i++) {
                    plain.append(cell(keys, line.charAt(i))).append(',');
                    mirror.append(cell(keys, line.charAt(line.length() - 1 - i))).append(',');
                }
            }
            return List.of(plain.toString(), mirror.toString());
        }
        if (type.equals("minecraft:crafting_shapeless")) {
            List<String> parts = new ArrayList<>();
            for (JsonElement ingredient : recipe.getAsJsonArray("ingredients")) {
                parts.add(ingredient.toString());
            }
            parts.sort(null);
            return List.of("shapeless|" + String.join(",", parts));
        }
        return List.of();
    }

    private static String cell(JsonObject keys, char symbol) {
        return symbol == ' ' ? "_" : keys.get(String.valueOf(symbol)).toString();
    }
}
