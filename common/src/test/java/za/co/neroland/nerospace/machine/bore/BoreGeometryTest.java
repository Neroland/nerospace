package za.co.neroland.nerospace.machine.bore;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The Tunnel Bore's geometry and cost rules — pure functions, no server. */
class BoreGeometryTest {

    @Test
    @DisplayName("face size and length per tier")
    void tiers() {
        assertEquals(3, BoreGeometry.faceSize(1));
        assertEquals(5, BoreGeometry.faceSize(2));
        assertEquals(7, BoreGeometry.faceSize(3));
        assertEquals(9, BoreGeometry.cellsPerSlice(1));
        assertEquals(49, BoreGeometry.cellsPerSlice(3));
        assertEquals(32, BoreGeometry.tierMaxLength(1));
        assertEquals(64, BoreGeometry.tierMaxLength(2));
        assertEquals(128, BoreGeometry.tierMaxLength(3));
    }

    @Test
    @DisplayName("the server setting cuts the tier length and is itself clamped to 8..128")
    void lengthClamp() {
        assertEquals(32, BoreGeometry.maxLength(1, 128));
        assertEquals(128, BoreGeometry.maxLength(3, 128));
        assertEquals(40, BoreGeometry.maxLength(3, 40));
        assertEquals(32, BoreGeometry.maxLength(1, 40));
        assertEquals(8, BoreGeometry.maxLength(2, 1));
        assertEquals(64, BoreGeometry.maxLength(2, 500));
    }

    @Test
    @DisplayName("energy per block rises with depth and follows the Efficiency multiplier, at least 1")
    void energy() {
        assertEquals(41, BoreGeometry.energyPerBlock(1, 1.0));
        assertEquals(168, BoreGeometry.energyPerBlock(128, 1.0));
        assertEquals(42, BoreGeometry.energyPerBlock(128, 0.25));
        assertTrue(BoreGeometry.energyPerBlock(10, 1.0) < BoreGeometry.energyPerBlock(11, 1.0));
        assertEquals(1, BoreGeometry.energyPerBlock(0, 0.0));
    }

    @Test
    @DisplayName("facing north: slice 1 is in front, top row first, left (west) to right (east), floor at the bore")
    void north() {
        // Bore at (0, 64, 0) facing north = step (0, -1).
        assertArrayEquals(new int[] {-1, 66, -1}, BoreGeometry.cell(0, 64, 0, 0, -1, 3, 1, 0));
        assertArrayEquals(new int[] {1, 66, -1}, BoreGeometry.cell(0, 64, 0, 0, -1, 3, 1, 2));
        assertArrayEquals(new int[] {0, 65, -1}, BoreGeometry.cell(0, 64, 0, 0, -1, 3, 1, 4));
        assertArrayEquals(new int[] {1, 64, -1}, BoreGeometry.cell(0, 64, 0, 0, -1, 3, 1, 8));
        assertArrayEquals(new int[] {0, 64, -5}, BoreGeometry.cell(0, 64, 0, 0, -1, 3, 5, 7));
    }

    @Test
    @DisplayName("facing east: left is north, right is south")
    void east() {
        assertArrayEquals(new int[] {11, 70, 18}, BoreGeometry.cell(10, 66, 20, 1, 0, 5, 1, 0));
        assertArrayEquals(new int[] {11, 66, 22}, BoreGeometry.cell(10, 66, 20, 1, 0, 5, 1, 24));
    }

    @Test
    @DisplayName("every cell of a slice is distinct and inside the face")
    void sliceCoversFace() {
        for (int[] step : new int[][] {{0, -1}, {0, 1}, {1, 0}, {-1, 0}}) {
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < BoreGeometry.cellsPerSlice(3); i++) {
                int[] c = BoreGeometry.cell(0, 0, 0, step[0], step[1], 7, 3, i);
                assertTrue(c[1] >= 0 && c[1] <= 6);
                assertTrue(seen.add(c[0] + "," + c[1] + "," + c[2]));
                // The slice lies 3 blocks along the facing.
                assertEquals(3, c[0] * step[0] + c[2] * step[1]);
            }
            assertEquals(49, seen.size());
        }
    }
}
