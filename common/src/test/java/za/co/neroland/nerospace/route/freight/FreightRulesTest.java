package za.co.neroland.nerospace.route.freight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.route.freight.FreightRules.Berth;

class FreightRulesTest {

    @Test
    void onlyAPadWithoutAnOwnerOrAPublicOneIsUsed() {
        assertTrue(FreightRules.usable("", false));
        assertTrue(FreightRules.usable("someone", true));
        assertFalse(FreightRules.usable("someone", false));
    }

    @Test
    void aPlayersCargoGoesFirst() {
        assertEquals(Berth.IN_USE, FreightRules.berth(true, false, true, 2, 2));
        assertEquals(Berth.IN_USE, FreightRules.berth(true, true, true, 2, 2));
        assertEquals(Berth.AWAY, FreightRules.berth(false, true, false, 2, 2));
        assertEquals(Berth.NO_ROCKET, FreightRules.berth(false, false, false, 2, 2));
        assertEquals(Berth.PAD_TOO_SMALL, FreightRules.berth(false, false, true, 1, 2));
        assertEquals(Berth.READY, FreightRules.berth(false, false, true, 2, 2));
        assertTrue(Berth.UNSEEN.promising());
        assertFalse(Berth.IN_USE.promising());
        assertFalse(Berth.NO_ROCKET.promising());
    }

    @Test
    void fuelAndTheHoldLimitTheStacks() {
        assertEquals(18, FreightRules.maxStacks(18, 12_000, stacks -> 2_000 + 100 * stacks));
        assertEquals(5, FreightRules.maxStacks(18, 2_599, stacks -> 2_000 + 100 * stacks));
        assertEquals(0, FreightRules.maxStacks(18, 2_099, stacks -> 2_000 + 100 * stacks));
        assertEquals(0, FreightRules.maxStacks(0, 12_000, stacks -> 0));
    }

    @Test
    void goodsWaitAnHourAndNoLonger() {
        assertFalse(FreightRules.waitedTooLong(100, 100 + FreightRules.WAIT_LIMIT - 1));
        assertTrue(FreightRules.waitedTooLong(100, 100 + FreightRules.WAIT_LIMIT));
        assertTrue(FreightRules.waitedTooLong(-1, 5), "a note that can't be read");
        assertTrue(FreightRules.waitedTooLong(100, 99), "a clock that was set back");
        assertEquals(12_000, FreightRules.queueTicks(2, 6_000));
        assertEquals(0, FreightRules.queueTicks(0, 6_000));
    }

    @Test
    void notesReadBack() {
        assertEquals(77, FreightRules.since(FreightRules.waitingNote(77)));
        assertEquals(9, FreightRules.pad(FreightRules.flyingNote(9)));
        for (String bad : new String[] {null, "", "since=", "since=x", "pad=9"}) {
            assertEquals(-1, FreightRules.since(bad));
        }
        assertEquals(-1, FreightRules.pad("pad=99999999999"));
    }
}
