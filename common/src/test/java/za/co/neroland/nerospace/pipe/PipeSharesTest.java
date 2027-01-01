package za.co.neroland.nerospace.pipe;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PipeSharesTest {

    @Test
    @DisplayName("equal pipes share evenly and the first ones take the rest")
    void equalPipes() {
        assertArrayEquals(new int[] {4, 3, 3}, PipeShares.split(10, new long[] {8, 8, 8}));
        assertArrayEquals(new int[] {1, 0, 0}, PipeShares.split(1, new long[] {8, 8, 8}));
        assertArrayEquals(new int[] {0, 0}, PipeShares.split(0, new long[] {8, 8}));
        assertArrayEquals(new int[0], PipeShares.split(0, new long[0]));
    }

    @Test
    @DisplayName("an upgraded pipe keeps what its plain neighbour has no room for")
    void mixedPipes() {
        assertArrayEquals(new int[] {22_000, 8_000}, PipeShares.split(30_000, new long[] {40_000, 8_000}));
    }

    @Test
    @DisplayName("nothing is ever lost or made, and no pipe is overfilled")
    void nothingIsLost() {
        Random random = new Random(7);
        for (int round = 0; round < 2_000; round++) {
            long[] capacities = random.longs(1 + random.nextInt(12), 1, 50).toArray();
            long total = random.nextLong(Arrays.stream(capacities).sum() + 1);
            int[] shares = PipeShares.split(total, capacities);
            assertEquals(total, Arrays.stream(shares).asLongStream().sum());
            for (int i = 0; i < shares.length; i++) {
                assertTrue(shares[i] >= 0 && shares[i] <= capacities[i]);
            }
        }
    }
}
