package za.co.neroland.nerospace.world.planet.titan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.world.planet.titan.entity.TitanFaunaRules;

class TitanFaunaRulesTest {

    @Test
    @DisplayName("the skimmer floats on methane: lifted at most SKIM_LIFT, never sinking faster than SKIM_SINK")
    void skimmer() {
        assertEquals(TitanFaunaRules.SKIM_LIFT, TitanFaunaRules.skimVy(0.0, true), 1.0E-12);
        assertEquals(TitanFaunaRules.SKIM_LIFT, TitanFaunaRules.skimVy(0.5, true), 1.0E-12);
        assertEquals(-TitanFaunaRules.SKIM_SINK, TitanFaunaRules.skimVy(-1.0, true), 1.0E-12);
        assertEquals(-0.4, TitanFaunaRules.skimVy(-0.4, false), 1.0E-12, "out of methane nothing changes");
    }

    @Test
    @DisplayName("the drifter falls slowly and only takes off from the ground")
    void drifter() {
        assertEquals(-TitanFaunaRules.DRIFT_FALL, TitanFaunaRules.driftVy(-0.5), 1.0E-12);
        assertEquals(0.1, TitanFaunaRules.driftVy(0.1), 1.0E-12);
        assertTrue(TitanFaunaRules.hops(true, 0));
        assertFalse(TitanFaunaRules.hops(true, 1));
        assertFalse(TitanFaunaRules.hops(false, 0));
        assertTrue(TitanFaunaRules.DRIFT_HOP > 0.0);
    }
}
