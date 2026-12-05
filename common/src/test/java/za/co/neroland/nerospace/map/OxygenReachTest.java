package za.co.neroland.nerospace.map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.map.MapRange;

/** 2.12.0: the Lifeline maths. */
class OxygenReachTest {

    @Test
    void reachIsOxygenTimeAtWalkingSpeed() {
        // 900 oxygen at 3 per 10-tick check: 3 000 ticks = 150 s; 150 x 4.317 = 647.55 blocks.
        assertEquals(647, OxygenReach.reachBlocks(900, 3, 10));
        // Bare lungs, 300 at 30 per check: 100 ticks = 5 s = 21.585 blocks.
        assertEquals(21, OxygenReach.reachBlocks(300, 30, 10));
        assertEquals(0, OxygenReach.reachBlocks(0, 3, 10));
        assertEquals(0, OxygenReach.reachBlocks(-5, 3, 10));
        assertEquals(OxygenReach.reachBlocks(900, 1, 10), OxygenReach.reachBlocks(900, 0, 10),
                "a zero drain counts as one");
    }

    @Test
    void warnIsTheReachOfTheLowTank() {
        // 20 % of 900 = 180 oxygen: 600 ticks = 30 s = 129.51 blocks.
        assertEquals(129, OxygenReach.warnBlocks(900, 20, 3, 10));
        assertEquals(OxygenReach.reachBlocks(180, 3, 10), OxygenReach.warnBlocks(900, 20, 3, 10));
    }

    @Test
    void nearestIsSortedCappedAndDeduplicated() {
        List<MapRange.SafePoint> in = List.of(new MapRange.SafePoint(100, 0), new MapRange.SafePoint(5, 5),
                new MapRange.SafePoint(5, 5), new MapRange.SafePoint(-3, 0), new MapRange.SafePoint(0, 50),
                new MapRange.SafePoint(3, 0), new MapRange.SafePoint(400, 400));
        List<MapRange.SafePoint> out = OxygenReach.nearest(0, 0, in, 4);
        assertEquals(List.of(new MapRange.SafePoint(-3, 0), new MapRange.SafePoint(3, 0),
                new MapRange.SafePoint(5, 5), new MapRange.SafePoint(0, 50)), out);
        assertEquals(List.of(), OxygenReach.nearest(0, 0, in, 0));
    }
}
