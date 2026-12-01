package za.co.neroland.nerospace.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class SuitScanMarksTest {

    @Test
    void keepsTheNearestOnesNearestFirst() {
        SuitScanMarks marks = new SuitScanMarks(3);
        long[][] offers = {{10, 100}, {11, 4}, {12, 50}, {13, 1}, {14, 900}, {15, 9}};
        for (long[] o : offers) {
            marks.offer(o[0], o[1]);
        }
        assertEquals(List.of(13L, 11L, 15L), marks.nearestFirst());
    }

    @Test
    void zeroLimitKeepsNothing() {
        SuitScanMarks marks = new SuitScanMarks(0);
        marks.offer(1, 1);
        assertTrue(marks.nearestFirst().isEmpty());
    }

    @Test
    void marksLastTenSecondsAndRedrawOnTheBeat() {
        assertTrue(SuitScanMarks.live(100, 100));
        assertTrue(SuitScanMarks.live(100, 299));
        assertFalse(SuitScanMarks.live(100, 300));
        assertFalse(SuitScanMarks.live(100, 99));
        assertTrue(SuitScanMarks.redraw(100, 100));
        assertTrue(SuitScanMarks.redraw(100, 110));
        assertFalse(SuitScanMarks.redraw(100, 105));
        assertFalse(SuitScanMarks.redraw(100, 300));
    }
}
