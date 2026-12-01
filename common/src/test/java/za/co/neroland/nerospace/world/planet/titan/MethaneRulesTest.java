package za.co.neroland.nerospace.world.planet.titan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.world.planet.HazardOrderRules.SuitClass;

class MethaneRulesTest {

    @Test
    @DisplayName("swimming in methane chills everyone but natives and Cryo or Adaptive Weave suits")
    void chills() {
        for (SuitClass suit : SuitClass.values()) {
            boolean shielded = suit == SuitClass.CRYO || suit == SuitClass.ADAPTIVE;
            assertEquals(!shielded, MethaneRules.chills(true, suit, false), suit.name());
            assertFalse(MethaneRules.chills(true, suit, true), "a native is never chilled");
        }
        assertTrue(MethaneRules.chills(true, null, false), "no suit reading means no suit");
        assertTrue(MethaneRules.chills(false, null, false), "a non-native mob freezes");
        assertFalse(MethaneRules.chills(false, null, true));
    }

    @Test
    @DisplayName("the freeze meter climbs a net 1 a tick after vanilla's thaw and stays fully frozen at the cap")
    void freezeMeter() {
        int required = 140;
        int t = 0;
        for (int i = 0; i < 400; i++) {
            t = MethaneRules.frozenTicksAfter(t, required);
            t = Math.max(0, t - MethaneRules.VANILLA_THAW);
        }
        assertEquals(required, t, "after vanilla's thaw the meter rests at fully frozen");
        assertEquals(MethaneRules.FREEZE_PER_TICK + MethaneRules.VANILLA_THAW, MethaneRules.frozenTicksAfter(0, required));
        assertEquals(required + MethaneRules.VANILLA_THAW, MethaneRules.frozenTicksAfter(10_000, required));
        assertEquals(MethaneRules.FREEZE_PER_TICK + MethaneRules.VANILLA_THAW, MethaneRules.frozenTicksAfter(-5, required));
    }
}
