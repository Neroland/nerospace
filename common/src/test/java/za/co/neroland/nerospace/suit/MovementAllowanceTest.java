package za.co.neroland.nerospace.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MovementAllowanceTest {

    @AfterEach
    void clean() {
        MovementAllowance.clearAll();
    }

    @Test
    void offByDefaultAndCapped() {
        Object player = new Object();
        assertFalse(MovementAllowance.active(player));
        assertFalse(MovementAllowance.withinCap(player, 0.1));
        MovementAllowance.activate(player, 0.6, false);
        assertTrue(MovementAllowance.active(player));
        assertTrue(MovementAllowance.withinCap(player, 0.6));
        assertFalse(MovementAllowance.withinCap(player, 0.61));
        MovementAllowance.clear(player);
        assertFalse(MovementAllowance.active(player));
    }

    @Test
    void movementChecksStayVanillaWithoutAGrant() {
        Object player = new Object();
        assertFalse(MovementAllowance.suppressFlyingKick(player));
        assertFalse(MovementAllowance.suppressFlyingKick(null));
        assertEquals(100.0F, MovementAllowance.tooQuicklyThreshold(player, 100.0F));
        assertEquals(100.0F, MovementAllowance.tooQuicklyThreshold(null, 100.0F));
        MovementAllowance.activate(new Object(), 50.0, false);
        assertEquals(100.0F, MovementAllowance.tooQuicklyThreshold(player, 100.0F), "another player's grant");
        assertFalse(MovementAllowance.suppressFlyingKick(player));
    }

    @Test
    void grantOnlyWidensUpToTheSuitCap() {
        Object player = new Object();
        MovementAllowance.activate(player, 0.6, false);
        assertTrue(MovementAllowance.suppressFlyingKick(player));
        // A slow cap never lowers vanilla's threshold.
        assertEquals(100.0F, MovementAllowance.tooQuicklyThreshold(player, 100.0F));
        MovementAllowance.activate(player, 12.0, true);
        double cap = 12.0 + MovementAllowance.SPEED_SLACK;
        assertEquals((float) (cap * cap), MovementAllowance.tooQuicklyThreshold(player, 100.0F), 1.0E-3F);
        MovementAllowance.clear(player);
        assertFalse(MovementAllowance.suppressFlyingKick(player));
        assertEquals(100.0F, MovementAllowance.tooQuicklyThreshold(player, 100.0F));
    }
}
