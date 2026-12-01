package za.co.neroland.nerospace.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.config.NerospaceConfig;

/** Every suit module, weave, lining and plating explains itself in en_us, with the numbers the code uses. */
class SuitModuleTooltipTest {

    private static JsonObject lang() throws IOException {
        try (InputStream in = SuitModuleTooltipTest.class.getResourceAsStream("/assets/nerospace/lang/en_us.json")) {
            assertNotNull(in, "en_us.json");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static Set<String> suitIds() throws IllegalAccessException {
        Set<String> ids = new HashSet<>();
        for (Field field : SuitIds.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == String.class) {
                ids.add((String) field.get(null));
            }
        }
        return ids;
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    @Test
    @DisplayName("every SuitIds id is either described (with an en_us tooltip) or a reserved, unregistered id")
    void everyIdHasATooltip() throws Exception {
        JsonObject lang = lang();
        Set<String> ids = suitIds();
        assertTrue(ids.size() >= 27, "SuitIds read by reflection");
        for (String id : ids) {
            if (SuitModuleInfo.RESERVED.contains(id)) {
                assertFalse(SuitModuleInfo.described(id), id);
                assertFalse(lang.has("item.nerospace." + path(id)), "reserved id has an item name: " + id);
                continue;
            }
            assertTrue(SuitModuleInfo.described(id), "no explanation for " + id);
            assertEquals("item.nerospace." + path(id) + ".tooltip", SuitModuleInfo.key(id));
            assertTrue(lang.has(SuitModuleInfo.key(id)), "missing " + SuitModuleInfo.key(id));
            assertTrue(lang.has("item.nerospace." + path(id)), "missing item name for " + id);
        }
        for (String id : SuitModuleInfo.DESCRIBED) {
            assertTrue(ids.contains(id), "described id not in SuitIds: " + id);
        }
        for (String key : new String[] {"fits", "toggle", "always_on", "weave", "lining", "plating"}) {
            assertTrue(lang.has("item.nerospace.suit.tooltip." + key), key);
        }
        assertTrue(lang.has(SuitModuleInfo.PANEL_KEY));
        for (SuitPiece piece : SuitPiece.values()) {
            assertTrue(lang.has("gui.nerospace.suit_panel.piece." + piece.id), piece.id);
        }
        for (SuitFrame frame : SuitFrame.values()) {
            assertTrue(lang.has("item.nerospace.suit.frame." + frame.name().toLowerCase(Locale.ROOT)), frame.name());
        }
    }

    @Test
    @DisplayName("the always-on list names only real, switchable-looking modules")
    void alwaysOn() {
        for (String id : SuitModuleInfo.ALWAYS_ON) {
            SuitSlotRules.Rule rule = SuitSlotRules.rule(id);
            assertNotNull(rule, id);
            assertEquals(SuitSlotKind.MODULE, rule.kind(), id);
        }
    }

    @Test
    @DisplayName("the numbers in the tooltips match the code")
    void numbers() throws IOException {
        JsonObject lang = lang();
        Map<String, String> expected = Map.ofEntries(
                Map.entry(SuitIds.NIGHT_VISOR, SuitEnergyMath.NIGHT_VISOR_PER_TICK + " FE a tick"),
                Map.entry(SuitIds.STRIDE_SERVOS, SuitEnergyMath.STRIDE_PER_TICK + " FE a tick"),
                Map.entry(SuitIds.LEAP_SERVOS, SuitEnergyMath.LEAP_PER_JUMP + " FE a jump"),
                Map.entry(SuitIds.SHOCK_ABSORBERS, SuitEnergyMath.SHOCK_PER_HEART + " FE per heart"),
                Map.entry(SuitIds.KINETIC_SHIELD, SuitEnergyMath.SHIELD_PER_POINT + " FE a point"),
                Map.entry(SuitIds.SURVEY_SCANNER, SuitEnergyMath.SCANNER_PER_PULSE + " FE a pulse"),
                Map.entry(SuitIds.JUMP_JET, SuitEnergyMath.HOVER_PER_TICK + " FE a tick"),
                Map.entry(SuitIds.FLIGHT_HARNESS, SuitEnergyMath.CRUISE_PER_TICK + " FE a tick"),
                Map.entry(SuitIds.LIFE_SUPPORT_TANK, SuitOxygenMath.TANK + " more air"));
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            assertTrue(text(lang, entry.getKey()).contains(entry.getValue()),
                    entry.getKey() + " should say '" + entry.getValue() + "'");
        }
        assertTrue(text(lang, SuitIds.FLIGHT_HARNESS).contains(SuitEnergyMath.BOOST_PER_TICK + " boosting"));
        assertTrue(text(lang, SuitIds.LIFE_SUPPORT_TANK).contains("suit: " + SuitOxygenMath.SUIT));
        assertTrue(text(lang, SuitIds.STRIDE_SERVOS).contains(Math.round(SuitModuleMath.STRIDE_BONUS * 100) + "%"));
        assertTrue(text(lang, SuitIds.LEAP_SERVOS).contains(SuitModuleMath.LEAP_EXTRA_BLOCKS + " blocks"));
        int mk2 = SuitEnergyMath.capacity(SuitFrame.MK2, 0, 1.0D);
        int mk2Cell = SuitEnergyMath.capacity(SuitFrame.MK2, 1, 1.0D);
        assertTrue(text(lang, SuitIds.POWER_CELL).contains(String.format(Locale.ROOT, "%,d FE becomes %,d", mk2, mk2Cell)));
        // Config-driven values are quoted as defaults.
        assertTrue(text(lang, SuitIds.KINETIC_SHIELD).contains(
                Math.round(NerospaceConfig.suitKineticShieldCap()) + " damage a hit by default"));
        assertTrue(text(lang, SuitIds.SURVEY_SCANNER).contains(NerospaceConfig.suitScannerRadius() + " blocks by default"));
        assertTrue(text(lang, SuitIds.SURVEY_SCANNER).contains(
                NerospaceConfig.suitScannerCooldownTicks() / 20 + " s recharge by default"));
        assertTrue(text(lang, SuitIds.SURVEY_SCANNER).contains("for " + SuitScanMarks.MARK_TICKS / 20 + " s"));
        assertTrue(lang.has(SuitModuleInfo.SCANNER_KEY));
        assertTrue(lang.has(SuitModuleInfo.key(SuitIds.SURVEY_SCANNER) + ".key"));
        assertTrue(text(lang, SuitIds.SOLAR_SKIN).contains(NerospaceConfig.suitSolarSkinRate() + " FE a tick by default"));
    }

    private static String text(JsonObject lang, String id) {
        String key = SuitModuleInfo.key(id);
        String out = lang.get(key).getAsString();
        if (lang.has(key + ".2")) {
            out += " " + lang.get(key + ".2").getAsString();
        }
        return out;
    }
}
