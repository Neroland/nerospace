package za.co.neroland.nerospace.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SuitEnergyLedgerTest {

    @Test
    void noExternalChangeKeepsTheLiveValue() {
        assertEquals(900, SuitEnergyLedger.reconcile(900, 1000, 1000, 50_000));
    }

    @Test
    void externalChargeIsAddedNotLost() {
        // The record drew 100 since its last write; a Dock added 5000 to the stack in the meantime.
        assertEquals(5900, SuitEnergyLedger.reconcile(900, 1000, 6000, 50_000));
    }

    @Test
    void externalDrainIsHonoured() {
        assertEquals(400, SuitEnergyLedger.reconcile(900, 1000, 500, 50_000));
        assertEquals(0, SuitEnergyLedger.reconcile(100, 1000, 0, 50_000));
    }

    @Test
    void clampsToCapacityAndNeverOverflows() {
        assertEquals(50_000, SuitEnergyLedger.reconcile(49_000, 0, 40_000, 50_000));
        assertEquals(Integer.MAX_VALUE,
                SuitEnergyLedger.reconcile(Integer.MAX_VALUE, 0, Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertEquals(0, SuitEnergyLedger.reconcile(5, 10, 0, -1));
    }

    @Test
    void sequenceOfTicksMatchesTheSumOfChanges() {
        int stack = 10_000;
        int live = stack;
        int written = stack;
        for (int tick = 1; tick <= 30; tick++) {
            live -= 4;                      // a module draw
            if (tick % 3 == 0) {
                stack += 500;               // a charger fills the stack in place
            }
            live = SuitEnergyLedger.reconcile(live, written, stack, 1_000_000);
            written = stack;
            if (SuitEnergyLedger.flushDue(tick)) {
                stack = live;
                written = live;
            }
        }
        assertEquals(10_000 - 30 * 4 + 10 * 500, SuitEnergyLedger.reconcile(live, written, stack, 1_000_000));
    }

    @Test
    void flushCadence() {
        assertTrue(SuitEnergyLedger.flushDue(0));
        assertTrue(SuitEnergyLedger.flushDue(20));
        assertFalse(SuitEnergyLedger.flushDue(7));
    }
}
