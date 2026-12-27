package za.co.neroland.nerospace.world.station.shipyard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Joined depot tanks: no fuel is made or lost by sharing, and the shown level is honest. */
class DepotRulesTest {

    @Test
    void sharesAddUpToTheWhole() {
        for (int tanks = 1; tanks <= DepotRules.MAX_TANKS; tanks++) {
            for (long total : new long[] {0, 1, 63, 64000, 511999, 256000L * tanks}) {
                long sum = 0;
                for (int i = 0; i < tanks; i++) {
                    int share = DepotRules.share(total, tanks, i);
                    assertTrue(share >= 0 && share <= total / tanks + 1);
                    sum += share;
                }
                assertEquals(total, sum, tanks + " tanks, " + total + " mB");
            }
        }
    }

    @Test
    void aTankAboveALoweredCapacityTakesNothingAndKeepsItsFuel() {
        assertEquals(0, DepotRules.room(1000, 64000));
        assertEquals(0, DepotRules.room(1000, 1000));
        assertEquals(400, DepotRules.room(1000, 600));
        // Undoing a transaction gives each tank its share of the earlier sum, whatever the capacity is now.
        long earlier = 3 * 64000L + 1;
        assertEquals(earlier, DepotRules.share(earlier, 3, 0) + DepotRules.share(earlier, 3, 1)
                + DepotRules.share(earlier, 3, 2));
    }

    @Test
    void pumpsOnlyWhatTheRocketTakes() {
        assertEquals(500, DepotRules.pumped(500, 64000, 9000), "the budget");
        assertEquals(120, DepotRules.pumped(500, 120, 9000), "the depot runs dry");
        assertEquals(30, DepotRules.pumped(500, 64000, 30), "the rocket is nearly full");
        assertEquals(0, DepotRules.pumped(500, 64000, 0));
        assertEquals(0, DepotRules.pumped(500, 64000, -5), "a rocket above a lowered tank size");
        assertEquals(0, DepotRules.pumped(-1, 64000, 30));
    }

    @Test
    void levelIsEmptyOnlyWhenEmptyAndFullOnlyWhenFull() {
        assertEquals(0, DepotRules.level(0, 64000));
        assertEquals(1, DepotRules.level(1, 64000));
        assertEquals(2, DepotRules.level(32000, 64000));
        assertEquals(3, DepotRules.level(63999, 64000));
        assertEquals(4, DepotRules.level(64000, 64000));
        assertEquals(4, DepotRules.level(64000, 1000), "a lowered capacity setting shows a full tank");
        assertEquals(0, DepotRules.level(5, 0));
    }

    @Test
    void comparatorRunsFromOneToFifteen() {
        assertEquals(0, DepotRules.comparator(0, 64000));
        assertEquals(1, DepotRules.comparator(1, 64000));
        assertEquals(15, DepotRules.comparator(64000, 64000));
        assertEquals(15, DepotRules.comparator(99999, 64000));
    }

    @Test
    void amountsSurviveTheShortDataSlots() {
        for (int value : new int[] {0, 1, 32767, 32768, 64000, 512000, 256000 * DepotRules.MAX_TANKS}) {
            assertTrue(DepotRules.low(value) <= Short.MAX_VALUE && DepotRules.high(value) <= Short.MAX_VALUE);
            assertEquals(value, DepotRules.join(DepotRules.low(value), DepotRules.high(value)));
        }
    }
}
