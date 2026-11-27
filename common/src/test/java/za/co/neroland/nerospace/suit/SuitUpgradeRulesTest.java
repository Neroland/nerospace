package za.co.neroland.nerospace.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.TestResourcePaths;

class SuitUpgradeRulesTest {

    private static final List<String> SLOTS = List.of("helmet", "chestplate", "leggings", "boots");

    private static SuitLoadout loadout(SuitFrame frame, String weave) {
        return new SuitLoadout(frame.ordinal(), weave, List.of(SuitIds.RAD_LINING),
                List.of(SuitIds.NIGHT_VISOR), 5, 0x123456, 2);
    }

    @Test
    @DisplayName("frame upgrade: Mk I to Mk II keeps every other loadout field")
    void frameUpgradeKeepsLoadout() {
        SuitLoadout before = loadout(SuitFrame.MK1, "");
        SuitLoadout after = SuitUpgradeRules.apply(before, SuitPiece.HELMET, 2, "");
        assertNotNull(after);
        assertEquals(SuitFrame.MK2, after.frameEnum());
        assertEquals(before.linings(), after.linings());
        assertEquals(before.modules(), after.modules());
        assertEquals(before.toggles(), after.toggles());
        assertEquals(before.liveryColor(), after.liveryColor());
        assertEquals(before.liveryPattern(), after.liveryPattern());
    }

    @Test
    @DisplayName("frame upgrade is refused at or above the target frame")
    void frameUpgradeRefusedWhenNotHigher() {
        assertNull(SuitUpgradeRules.apply(loadout(SuitFrame.MK2, ""), SuitPiece.CHEST, 2, ""));
        assertNull(SuitUpgradeRules.apply(loadout(SuitFrame.MK4, ""), SuitPiece.CHEST, 2, ""));
        assertNotNull(SuitUpgradeRules.apply(loadout(SuitFrame.MK2, ""), SuitPiece.CHEST, 3, ""));
    }

    @Test
    @DisplayName("weave install needs a free weave slot on Mk II or later")
    void weaveInstall() {
        SuitLoadout mk2 = loadout(SuitFrame.MK2, "");
        SuitLoadout thermal = SuitUpgradeRules.apply(mk2, SuitPiece.LEGS, 0, SuitIds.THERMAL_WEAVE);
        assertNotNull(thermal);
        assertEquals(SuitIds.THERMAL_WEAVE, thermal.weave());
        assertEquals(SuitFrame.MK2, thermal.frameEnum());
        assertEquals(mk2.modules(), thermal.modules());
        // Mk I has no weave slot.
        assertNull(SuitUpgradeRules.apply(loadout(SuitFrame.MK1, ""), SuitPiece.LEGS, 0, SuitIds.THERMAL_WEAVE));
        // The slot is taken.
        assertNull(SuitUpgradeRules.apply(loadout(SuitFrame.MK2, SuitIds.THERMAL_WEAVE), SuitPiece.LEGS, 0,
                SuitIds.CRYO_WEAVE));
        assertNull(SuitUpgradeRules.apply(loadout(SuitFrame.MK2, SuitIds.CRYO_WEAVE), SuitPiece.LEGS, 0,
                SuitIds.CRYO_WEAVE));
        // Adaptive needs Mk IV.
        assertNull(SuitUpgradeRules.apply(mk2, SuitPiece.BOOTS, 0, SuitIds.ADAPTIVE_WEAVE));
    }

    @Test
    @DisplayName("a recipe must name a real frame or weave")
    void invalidSpecs() {
        assertFalse(SuitUpgradeRules.validSpec(0, ""));
        assertFalse(SuitUpgradeRules.validSpec(1, ""), "Mk I is never an upgrade target");
        assertFalse(SuitUpgradeRules.validSpec(9, ""));
        assertFalse(SuitUpgradeRules.validSpec(0, SuitIds.NIGHT_VISOR), "modules are not weaves");
        assertTrue(SuitUpgradeRules.validSpec(2, ""));
        assertTrue(SuitUpgradeRules.validSpec(0, SuitIds.CRYO_WEAVE));
        assertNull(SuitUpgradeRules.apply(loadout(SuitFrame.MK1, ""), SuitPiece.HELMET, 0, ""));
        assertNull(SuitUpgradeRules.apply(null, SuitPiece.HELMET, 2, ""));
        assertNull(SuitUpgradeRules.apply(loadout(SuitFrame.MK1, ""), null, 2, ""));
    }

    @Test
    @DisplayName("the old Tier 2 / Thermal / Cryo recipe ids are suit_upgrade recipes on the same grid")
    void recipeFiles() throws IOException {
        boolean nbtItems = Boolean.getBoolean("nerospace.nbtItems");
        String resultItemKey = nbtItems ? "item" : "id";
        for (String slot : SLOTS) {
            String piece = "nerospace:suit_" + slot;

            JsonObject t2 = recipe("oxygen_suit_t2_" + slot);
            assertEquals("nerospace:suit_upgrade", t2.get("type").getAsString());
            assertEquals(2, t2.get("frame").getAsInt());
            assertFalse(t2.has("weave"));
            assertGrid(t2, "C", "c:gems/cindrite", true, "nerospace:oxygen_suit_" + slot, piece);
            assertEquals(piece, t2.getAsJsonObject("result").get(resultItemKey).getAsString());

            for (String[] weave : new String[][] {{"heat", "nerolandcore:cindrite", SuitIds.THERMAL_WEAVE},
                    {"cold", "nerolandcore:glacite", SuitIds.CRYO_WEAVE}}) {
                JsonObject r = recipe("oxygen_suit_" + weave[0] + "_" + slot);
                assertEquals("nerospace:suit_upgrade", r.get("type").getAsString());
                assertEquals(weave[2], r.get("weave").getAsString());
                assertFalse(r.has("frame"));
                assertGrid(r, "G", weave[1], false, "nerospace:oxygen_suit_t2_" + slot, piece);
                assertEquals(piece, r.getAsJsonObject("result").get(resultItemKey).getAsString());
                assertTrue(SuitUpgradeRules.validSpec(0, weave[2]));
            }
        }
    }

    private static void assertGrid(JsonObject recipe, String materialKey, String material, boolean tag,
            String legacyBase, String newBase) {
        assertEquals(List.of(" " + materialKey + " ", materialKey + "H" + materialKey, " " + materialKey + " "),
                recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
        JsonObject key = recipe.getAsJsonObject("key");
        assertEquals(material, ingredient(key.get(materialKey), tag));
        List<String> bases = key.getAsJsonArray("H").asList().stream().map(e -> ingredient(e, false)).toList();
        assertEquals(List.of(legacyBase, newBase), bases);
    }

    private static String ingredient(JsonElement element, boolean tag) {
        if (element.isJsonObject()) {
            return element.getAsJsonObject().get(tag ? "tag" : "item").getAsString();
        }
        String id = element.getAsString();
        return tag ? id.substring(1) : id;
    }

    private static JsonObject recipe(String name) throws IOException {
        String path = TestResourcePaths.datapack("/data/nerospace/recipe/" + name + ".json");
        try (InputStream in = SuitUpgradeRulesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
