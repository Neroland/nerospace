package za.co.neroland.nerospace.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SuitPlumeRulesTest {

    @Test
    void localPlumeFollowsTheServerMode() {
        assertFalse(SuitPlumeRules.localThrusting(0));
        assertTrue(SuitPlumeRules.localThrusting(1));
        assertTrue(SuitPlumeRules.localThrusting(4));
        assertFalse(SuitPlumeRules.localThrusting(5));
    }

    @Test
    void otherPlayersOnlyWhileAirborneAndNotFalling() {
        assertTrue(SuitPlumeRules.otherThrusting(true, false, false, false, 0.0D));
        assertFalse(SuitPlumeRules.otherThrusting(true, false, false, false, -0.5D));
        assertFalse(SuitPlumeRules.otherThrusting(true, true, false, false, 0.0D));
        assertFalse(SuitPlumeRules.otherThrusting(false, false, false, false, 0.0D));
        assertFalse(SuitPlumeRules.otherThrusting(true, false, true, false, 0.0D));
        assertFalse(SuitPlumeRules.otherThrusting(true, false, false, true, 0.0D));
    }

    @Test
    void countHonoursTheBudget() {
        assertEquals(0, SuitPlumeRules.count(0.0D, false, 0.0D));
        assertEquals(1, SuitPlumeRules.count(0.6D, false, 0.5D));
        assertEquals(0, SuitPlumeRules.count(0.6D, false, 0.7D));
        assertEquals(2, SuitPlumeRules.count(0.6D, true, 0.1D));
        assertEquals(8, SuitPlumeRules.count(8.0D, false, 0.99D));
    }
}
