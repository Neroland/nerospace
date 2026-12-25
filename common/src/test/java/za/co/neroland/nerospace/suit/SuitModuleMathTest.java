package za.co.neroland.nerospace.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class SuitModuleMathTest {

    private static SuitLoadout loadout(List<String> modules, int toggles) {
        return SuitLoadout.EMPTY.withFrame(SuitFrame.MK2).withModules(modules).withToggles(toggles);
    }

    @Test
    void onlySwitchedOnModulesCount() {
        SuitLoadout boots = loadout(List.of(SuitIds.SHOCK_ABSORBERS, SuitIds.SHOCK_ABSORBERS), 0b01);
        assertEquals(1, SuitModuleMath.activeCount(boots, SuitIds.SHOCK_ABSORBERS));
        assertEquals(2, SuitModuleMath.activeCount(boots.withToggles(0b11), SuitIds.SHOCK_ABSORBERS));
        assertEquals(0, SuitModuleMath.activeCount(boots.withToggles(0), SuitIds.SHOCK_ABSORBERS));
        assertEquals(0, SuitModuleMath.activeCount(null, SuitIds.SHOCK_ABSORBERS));
        assertEquals(0, SuitModuleMath.activeCount(boots, SuitIds.GLIDE_FINS));
    }

    @Test
    void toggleValidation() {
        assertTrue(SuitModuleMath.validPiece(0));
        assertTrue(SuitModuleMath.validPiece(3));
        assertFalse(SuitModuleMath.validPiece(4));
        assertFalse(SuitModuleMath.validPiece(-1));
        assertTrue(SuitModuleMath.validIndex(1, 2));
        assertFalse(SuitModuleMath.validIndex(2, 2));
        assertFalse(SuitModuleMath.validIndex(-1, 2));
    }

    @Test
    void removingAModuleShiftsHigherToggles() {
        assertEquals(0b101, SuitModuleMath.removeToggleBit(0b1011, 1));
        assertEquals(0b1, SuitModuleMath.removeToggleBit(0b11, 0));
        assertEquals(0b11, SuitModuleMath.removeToggleBit(0b111, 2));
        assertEquals(0, SuitModuleMath.removeToggleBit(0b1, 0));
    }

    @Test
    void transfersKeepTogglesAligned() {
        SuitLoadout legs = SuitLoadout.EMPTY.withFrame(SuitFrame.MK3)
                .withModules(List.of(SuitIds.STRIDE_SERVOS, SuitIds.LEAP_SERVOS)).withToggles(0b10);
        var removed = SuitTransfers.remove(legs, SuitSlotKind.MODULE, 0);
        assertTrue(removed.applied());
        assertTrue(removed.loadout().toggleOn(0), "leap servos keep their switch");
        var installed = SuitTransfers.install(removed.loadout().withToggles(0b01), SuitPiece.LEGS,
                SuitIds.STRIDE_SERVOS, 1);
        assertTrue(installed.applied());
        assertTrue(installed.loadout().toggleOn(1), "a new module starts on");
    }

    @Test
    void drawRespectsTheFloor() {
        assertTrue(SuitModuleMath.canDraw(10, 4, 0));
        assertFalse(SuitModuleMath.canDraw(3, 4, 0));
        assertFalse(SuitModuleMath.canDraw(15_003, 4, 15_000));
        assertTrue(SuitModuleMath.canDraw(0, 0, 0), "free when the use multiplier is 0");
        assertEquals(15_000, SuitModuleMath.floor(true, 500_000, 3));
        assertEquals(0, SuitModuleMath.floor(false, 500_000, 3));
    }

    @Test
    void kineticShieldAbsorbsUpToTheCapAndWhatPowerAllows() {
        double cost = SuitModuleMath.shieldCostPerPoint(1.0);
        assertEquals(400.0, cost);
        var full = SuitModuleMath.absorb(10.0F, 4.0, 100_000, cost);
        assertEquals(4.0F, full.absorbed(), 1.0E-6);
        assertEquals(1600, full.cost());
        var small = SuitModuleMath.absorb(2.5F, 4.0, 100_000, cost);
        assertEquals(2.5F, small.absorbed(), 1.0E-6);
        assertEquals(1000, small.cost());
        var poor = SuitModuleMath.absorb(10.0F, 4.0, 800, cost);
        assertEquals(2.0F, poor.absorbed(), 1.0E-6);
        assertEquals(800, poor.cost());
        assertEquals(0.0F, SuitModuleMath.absorb(10.0F, 4.0, 0, cost).absorbed());
        var free = SuitModuleMath.absorb(10.0F, 4.0, 0, SuitModuleMath.shieldCostPerPoint(0.0));
        assertEquals(4.0F, free.absorbed(), 1.0E-6);
        assertEquals(0, free.cost());
    }

    @Test
    void shockAbsorbersHalvePerModuleAtFiftyFePerHeart() {
        assertEquals(0.5, SuitModuleMath.shockFraction(1));
        assertEquals(1.0, SuitModuleMath.shockFraction(2));
        assertEquals(1.0, SuitModuleMath.shockFraction(5));
        double cost = SuitModuleMath.shockCostPerPoint(1.0);
        var one = SuitModuleMath.absorb(10.0F, 10.0 * SuitModuleMath.shockFraction(1), 100_000, cost);
        assertEquals(5.0F, one.absorbed(), 1.0E-6);
        assertEquals(125, one.cost(), "2.5 hearts at 50 FE");
        var two = SuitModuleMath.absorb(10.0F, 10.0 * SuitModuleMath.shockFraction(2), 100_000, cost);
        assertEquals(10.0F, two.absorbed(), 1.0E-6);
        assertEquals(250, two.cost());
    }

    @Test
    void shieldNeverTouchesEnvironmentOrFall() {
        assertTrue(SuitModuleMath.shieldApplies(true, false, false, false, false));
        assertTrue(SuitModuleMath.shieldApplies(false, true, false, false, false));
        assertTrue(SuitModuleMath.shieldApplies(false, false, true, false, false));
        assertFalse(SuitModuleMath.shieldApplies(false, false, false, false, false), "suffocation, heat, cold");
        assertFalse(SuitModuleMath.shieldApplies(true, false, false, true, false), "fall");
        assertFalse(SuitModuleMath.shieldApplies(true, false, false, false, true), "bypasses invulnerability");
    }

    @Test
    void leapAddsAboutOneAndAHalfBlocksAtAnyGravity() {
        for (double g : new double[] {1.0, 0.4, 0.15}) {
            double boost = SuitModuleMath.leapBoost(g);
            double extra = SuitModuleMath.apex(SuitModuleMath.BASE_JUMP + boost, g)
                    - SuitModuleMath.apex(SuitModuleMath.BASE_JUMP, g);
            assertEquals(SuitModuleMath.LEAP_EXTRA_BLOCKS, extra, 0.1, "gravity " + g);
        }
        assertTrue(SuitModuleMath.leapBoost(0.4) < SuitModuleMath.leapBoost(1.0), "low gravity gets a smaller push");
        assertEquals(0.0, SuitModuleMath.leapBoost(0.0));
        assertEquals(0.0, SuitModuleMath.leapBoost(Double.NaN));
        double plain = SuitModuleMath.apex(SuitModuleMath.BASE_JUMP, 1.0);
        assertTrue(plain > 1.1 && plain < 1.3, "vanilla jump is about 1.25 blocks, got " + plain);
    }

    @Test
    void visorStaysAboveTheFlickerMark() {
        assertTrue(SuitModuleMath.VISOR_REFRESH_BELOW > 200);
        assertTrue(SuitModuleMath.needsRefresh(false, 0, 300));
        assertTrue(SuitModuleMath.needsRefresh(true, 299, 300));
        assertFalse(SuitModuleMath.needsRefresh(true, 350, 300));
    }

    @Test
    void bearings() {
        assertEquals(0, SuitModuleMath.bearing(0, -10));
        assertEquals(2, SuitModuleMath.bearing(10, 0));
        assertEquals(4, SuitModuleMath.bearing(0, 10));
        assertEquals(6, SuitModuleMath.bearing(-10, 0));
        assertEquals(1, SuitModuleMath.bearing(7, -7));
        assertEquals(7, SuitModuleMath.bearing(-7, -7));
    }

    @Test
    void magBootsAnswerWeakGravityOnly() {
        assertTrue(SuitModuleMath.lowGravity(0.1D));
        assertFalse(SuitModuleMath.lowGravity(0.0D));
        assertFalse(SuitModuleMath.lowGravity(SuitModuleMath.LOW_GRAVITY));
    }

    @Test
    void thrustHasOneSpeedAndCancels() {
        double[] v = SuitModuleMath.thrust(1.0D, 0.0D, 0.0D, true, false, true);
        assertEquals(SuitModuleMath.THRUST_SPEED, Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]), 1.0E-9);
        assertTrue(v[0] > 0.0D && v[1] > 0.0D);
        org.junit.jupiter.api.Assertions.assertNull(SuitModuleMath.thrust(1.0D, 0.0D, 0.0D, true, true, false));
    }
}
