package za.co.neroland.nerospace.world.planet.titan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ThickAtmosphereRulesTest {

    @Test
    @DisplayName("a fall is capped at the terminal speed; a rise and a slower fall are untouched")
    void terminalVelocity() {
        double t = TitanNumbers.TERMINAL_VELOCITY;
        assertEquals(-t, ThickAtmosphereRules.cappedVy(-3.0, t), 1.0E-12);
        assertEquals(-t, ThickAtmosphereRules.cappedVy(-t - 1.0E-6, t), 1.0E-12);
        assertEquals(-0.1, ThickAtmosphereRules.cappedVy(-0.1, t), 1.0E-12);
        assertEquals(0.42, ThickAtmosphereRules.cappedVy(0.42, t), 1.0E-12);
        assertEquals(-t, ThickAtmosphereRules.cappedVy(-3.0, -t), 1.0E-12, "the sign of the limit does not matter");
    }

    @Test
    @DisplayName("fall distance is capped, so the worst open-air fall deals at most 3 damage")
    void fallDistance() {
        double max = TitanNumbers.MAX_FALL_DISTANCE;
        assertEquals(max, ThickAtmosphereRules.cappedFall(200.0, max), 1.0E-12);
        assertEquals(2.0, ThickAtmosphereRules.cappedFall(2.0, max), 1.0E-12);
        assertEquals(0.0, ThickAtmosphereRules.cappedFall(5.0, -1.0), 1.0E-12);
        assertEquals(3, ThickAtmosphereRules.fallDamage(ThickAtmosphereRules.cappedFall(1_000.0, max)));
        assertEquals(0, ThickAtmosphereRules.fallDamage(3.0));
        assertEquals(97, ThickAtmosphereRules.fallDamage(100.0), "without the cap a 100-block fall would kill");
    }

    @Test
    @DisplayName("the cap never touches the ground, fluids, creative flight, elytra, ladders or the suit's own flight")
    void applies() {
        assertTrue(ThickAtmosphereRules.applies(false, false, false, false, false, false, false));
        assertFalse(ThickAtmosphereRules.applies(true, false, false, false, false, false, false), "on the ground");
        assertFalse(ThickAtmosphereRules.applies(false, true, false, false, false, false, false), "in a fluid");
        assertFalse(ThickAtmosphereRules.applies(false, false, true, false, false, false, false), "no gravity");
        assertFalse(ThickAtmosphereRules.applies(false, false, false, true, false, false, false), "creative flight");
        assertFalse(ThickAtmosphereRules.applies(false, false, false, false, true, false, false), "elytra");
        assertFalse(ThickAtmosphereRules.applies(false, false, false, false, false, true, false), "climbing");
        assertFalse(ThickAtmosphereRules.applies(false, false, false, false, false, false, true),
                "the Pathfinder Suit's flight stays authoritative");
    }

    @Test
    @DisplayName("only Titan has thick air")
    void onlyTitan() {
        assertTrue(ThickAtmosphereRules.thickAir("nerospace:titan"));
        assertFalse(ThickAtmosphereRules.thickAir("nerospace:europa"));
        assertFalse(ThickAtmosphereRules.thickAir("nerospace:mars"));
        assertFalse(ThickAtmosphereRules.thickAir(""));
    }

    @Test
    @DisplayName("the terminal speed is a real slowdown at Titan's gravity but above the drifter's float")
    void numbersAreSane() {
        assertTrue(TitanNumbers.TERMINAL_VELOCITY > 0.0 && TitanNumbers.TERMINAL_VELOCITY < 1.0);
        assertTrue(TitanNumbers.MAX_FALL_DISTANCE > 3.0, "a capped fall still stings a little");
        assertTrue(za.co.neroland.nerospace.world.planet.titan.entity.TitanFaunaRules.DRIFT_FALL
                < TitanNumbers.TERMINAL_VELOCITY);
    }
}
