package za.co.neroland.nerospace.satellite;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.satellite.SatelliteRules.Launch;

/** The pure satellite rules: the clock, the launch decision, the survey order, the watch and the relay. */
class SatelliteRulesTest {

    @Test
    void satelliteLivesItsDaysAndNoLonger() {
        long end = SatelliteRules.expiry(100L, 14);
        assertEquals(100L + 14 * 24_000L, end);
        assertTrue(SatelliteRules.live(end, end - 1));
        assertFalse(SatelliteRules.live(end, end));
        assertEquals(1, SatelliteRules.minutesLeft(end, end - 1));
        assertEquals(0, SatelliteRules.minutesLeft(end, end + 5));
        assertEquals(280, SatelliteRules.minutesLeft(end, 100L));
    }

    @Test
    void launchChecksInTheOrderAPlayerFixesThem() {
        assertEquals(Launch.DISABLED, SatelliteRules.decide(Launch.READY, false, true, true, true, 0, 4, Launch.READY));
        assertEquals(Launch.NO_WORLD, SatelliteRules.decide(Launch.READY, true, false, true, false, 0, 4, Launch.READY));
        assertEquals(Launch.NO_SATELLITE, SatelliteRules.decide(Launch.READY, true, true, false, false, 0, 4, Launch.READY));
        assertEquals(Launch.LIMIT, SatelliteRules.decide(Launch.READY, true, true, true, false, 4, 4, Launch.READY));
        assertEquals(Launch.READY_REFUEL, SatelliteRules.decide(Launch.READY, true, true, true, true, 4, 4, Launch.READY));
        assertEquals(Launch.NOT_ENOUGH_FUEL,
                SatelliteRules.decide(Launch.READY, true, true, true, true, 4, 4, Launch.NOT_ENOUGH_FUEL));
        assertEquals(Launch.READY, SatelliteRules.decide(Launch.READY, true, true, true, false, 3, 4, Launch.READY));
        assertEquals(Launch.NOT_ENOUGH_FUEL, SatelliteRules.further(Launch.NO_ROCKET, Launch.NOT_ENOUGH_FUEL));
        assertEquals(Launch.READY, SatelliteRules.further(Launch.TOO_MANY_FLIGHTS, Launch.READY));
        assertEquals(Launch.DISABLED, Launch.byOrdinal(99));
    }

    @Test
    void strangersMayOnlyLook() {
        assertEquals(Launch.READY, SatelliteRules.access(true, true));
        assertEquals(Launch.MEMBERS_ONLY, SatelliteRules.access(false, true));
        assertEquals(Launch.MEMBERS_ONLY, SatelliteRules.access(false, false));
        assertEquals(Launch.CLAIMED, SatelliteRules.access(true, false));
        for (Launch answer : Launch.values()) {
            assertEquals(answer == Launch.MEMBERS_ONLY || answer == Launch.CLAIMED, answer.lookOnly());
            assertFalse(answer.ready() && answer.lookOnly());
        }
        // Nothing else that is wrong hides why a stranger may not launch, and nothing that is right lets them.
        assertEquals(Launch.CLAIMED, SatelliteRules.decide(Launch.CLAIMED, true, true, true, false, 0, 4, Launch.READY));
        assertEquals(Launch.MEMBERS_ONLY,
                SatelliteRules.decide(Launch.MEMBERS_ONLY, false, false, false, true, 9, 4, Launch.NO_PAD));
    }

    @Test
    void anEarlyPickWaitsWhileTheWorldIsEmpty() {
        int warning = WatchRules.ORDINARY_WARNING_TICKS;
        assertFalse(WatchRules.timerRuns(false, warning + 1));
        assertTrue(WatchRules.timerRuns(true, warning + 1));
        assertTrue(WatchRules.timerRuns(false, warning), "inside the ordinary warning it falls as it always did");
        assertTrue(WatchRules.timerRuns(false, 1));
    }

    @Test
    void surveySpiralCoversTheSquareOnce() {
        for (int radius = 0; radius <= 16; radius++) {
            Set<List<Integer>> seen = new HashSet<>();
            int lastRing = 0;
            for (int i = 0; i < SurveyRules.area(radius); i++) {
                int[] at = SurveyRules.cell(i, radius);
                int ring = Math.max(Math.abs(at[0]), Math.abs(at[1]));
                assertTrue(ring <= radius && ring >= lastRing, "ring order at " + i);
                lastRing = ring;
                assertTrue(seen.add(List.of(at[0], at[1])), "twice at " + i);
            }
            assertEquals(SurveyRules.area(radius), seen.size());
        }
    }

    @Test
    void surveyCursorNeverRunsAway() {
        int cursor = 0;
        for (int i = 0; i < 100; i++) {
            cursor = SurveyRules.advance(cursor, 1);
            assertTrue(cursor < 18);
            assertEquals(i < 8, SurveyRules.firstPass(cursor, 1));
        }
        assertEquals(1, SurveyRules.advance(-5, 1));
        assertEquals(SurveyRules.MAX_CHUNK, SurveyRules.clampChunk(Integer.MAX_VALUE));
        assertEquals(-SurveyRules.MAX_CHUNK, SurveyRules.clampChunk(Integer.MIN_VALUE));
    }

    @Test
    void watchPicksEarlyButTheMeteorKeepsItsTime() {
        assertEquals(1_800, WatchRules.extraLead(120));
        assertEquals(0, WatchRules.extraLead(10));
        assertTrue(WatchRules.pickEarly(false, 1_800, 1_800));
        assertFalse(WatchRules.pickEarly(true, 1_800, 1_800));
        assertFalse(WatchRules.pickEarly(false, 1_801, 1_800));
        assertFalse(WatchRules.pickEarly(false, 0, 1_800));
        assertEquals(2_400, WatchRules.siteTimer(1_800));
        assertTrue(WatchRules.publicWarning(600));
        assertFalse(WatchRules.publicWarning(601));
        assertEquals(0, WatchRules.direction(0, -10));
        assertEquals(2, WatchRules.direction(10, 0));
        assertEquals(4, WatchRules.direction(0, 10));
        assertEquals(7, WatchRules.direction(-10, -10));
    }

    @Test
    void relayLossGrowsWithDistanceAndStopsAtTheRange() {
        assertEquals(10, RelayRules.lossPercent(99, 2000, 10, 5));
        assertEquals(60, RelayRules.lossPercent(1000, 2000, 10, 5));
        assertEquals(RelayRules.MAX_LOSS_PERCENT, RelayRules.lossPercent(2000, 2000, 10, 5));
        assertEquals(RelayRules.OUT_OF_RANGE, RelayRules.lossPercent(2001, 2000, 10, 5));
        assertEquals(90, RelayRules.received(100, 10));
        assertEquals(0, RelayRules.received(100, RelayRules.OUT_OF_RANGE));
    }

    @Test
    void relayNeverMakesEnergyAndKeepsToItsCap() {
        java.util.Random random = new java.util.Random(42);
        for (int run = 0; run < 2_000; run++) {
            long[] have = random.longs(1 + random.nextInt(4), 0, 3_000).toArray();
            long[] room = random.longs(1 + random.nextInt(4), 0, 3_000).toArray();
            int[][] loss = new int[have.length][room.length];
            for (int[] row : loss) {
                for (int i = 0; i < row.length; i++) {
                    row[i] = random.nextInt(5) == 0 ? RelayRules.OUT_OF_RANGE : random.nextInt(76);
                }
            }
            long[] haveBefore = have.clone();
            long[] roomBefore = room.clone();
            long[] sent = new long[have.length];
            long[] got = new long[room.length];
            long all = 0;
            for (RelayRules.Transfer t : RelayRules.share(have, room, loss, 2_000, run)) {
                assertTrue(t.sent() > 0 && t.received() > 0 && t.received() <= t.sent());
                assertTrue(loss[t.from()][t.to()] >= 0, "sent out of range");
                assertTrue(t.received() <= RelayRules.received(t.sent(), loss[t.from()][t.to()]));
                sent[t.from()] += t.sent();
                got[t.to()] += t.received();
                all += t.sent();
            }
            assertTrue(all <= 2_000, "over the cap");
            for (int i = 0; i < sent.length; i++) {
                assertTrue(sent[i] <= have[i]);
            }
            for (int i = 0; i < got.length; i++) {
                assertTrue(got[i] <= room[i]);
            }
            assertArrayEquals(haveBefore, have);
            assertArrayEquals(roomBefore, room);
        }
    }

    @Test
    void relaySharesEvenlyAndPassesOnWhatIsLeft() {
        int[][] loss = {{0, 0}};
        List<RelayRules.Transfer> even = RelayRules.share(new long[] {1_000}, new long[] {5_000, 5_000}, loss, 2_000, 0);
        assertEquals(500, received(even, 0));
        assertEquals(500, received(even, 1));
        List<RelayRules.Transfer> full = RelayRules.share(new long[] {1_000}, new long[] {100, 5_000}, loss, 2_000, 0);
        assertEquals(100, received(full, 0));
        assertEquals(900, received(full, 1));
        assertTrue(RelayRules.share(new long[0], new long[] {1}, new int[0][], 2_000, 7).isEmpty());
        assertTrue(RelayRules.share(new long[] {5}, new long[0], new int[1][0], 2_000, 7).isEmpty());
    }

    @Test
    void groundStationOpensWithNoWorldToWorkOn() {
        assertEquals(0, SatelliteRules.worldIndex(List.of(), null));
        assertEquals(0, SatelliteRules.worldIndex(List.of("a", "b"), null));
        assertEquals(1, SatelliteRules.worldIndex(List.of("a", "b"), "b"));
        assertEquals(0, SatelliteRules.worldIndex(List.of("a", "b"), "gone"));
    }

    private static long received(List<RelayRules.Transfer> transfers, int to) {
        return transfers.stream().filter(t -> t.to() == to).mapToLong(RelayRules.Transfer::received).sum();
    }
}
