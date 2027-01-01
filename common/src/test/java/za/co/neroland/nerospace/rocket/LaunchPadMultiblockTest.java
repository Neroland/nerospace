package za.co.neroland.nerospace.rocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;

import net.minecraft.core.BlockPos;

import org.junit.jupiter.api.Test;

/** The squares a pad cluster holds: a 7x7 is every smaller pad as well. */
class LaunchPadMultiblockTest {

    private static final Set<BlockPos> SEVEN = LandingPadGeometryTest.square(0, 0, LaunchPadMultiblock.GRAND_SIZE);

    @Test
    void sevenBySevenHoldsTheSmallerSquares() {
        assertEquals(new BlockPos(0, 64, 0), LaunchPadMultiblock.fullSquareCorner(SEVEN, 7));
        assertNotNull(LaunchPadMultiblock.fullSquareCorner(SEVEN, 5));
        assertNotNull(LaunchPadMultiblock.fullSquareCorner(SEVEN, 3));
        assertNull(LaunchPadMultiblock.fullSquareCorner(LandingPadGeometryTest.square(0, 0, 5), 7));
    }
}
