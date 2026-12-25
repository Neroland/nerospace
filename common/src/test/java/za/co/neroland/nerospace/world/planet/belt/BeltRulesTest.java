package za.co.neroland.nerospace.world.planet.belt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The Asteroid Belt's pure rules: the sun's shadow, the waystation rock and the drifters. */
class BeltRulesTest {

    @Test
    @DisplayName("open space is lit; a wall on the sun's side shades, one on the far side or out of reach does not")
    void sunShadow() {
        assertFalse(BeltSun.shaded(0.5D, 1.5D, 0.5D, (x, y, z) -> false));
        assertTrue(BeltSun.shaded(0.5D, 1.5D, 0.5D, (x, y, z) -> x == 4 && y <= 8), "the sun stands in the east");
        assertFalse(BeltSun.shaded(0.5D, 1.5D, 0.5D, (x, y, z) -> x == -4), "a wall behind the player");
        assertFalse(BeltSun.shaded(0.5D, 1.5D, 0.5D, (x, y, z) -> x == 4 && y <= 2), "a wall too low to matter");
        assertFalse(BeltSun.shaded(0.5D, 1.5D, 0.5D, (x, y, z) -> x > BeltSun.REACH), "beyond the ray");
        assertTrue(BeltSun.shaded(0.5D, 1.5D, 0.5D, (x, y, z) -> y == 3), "a roof");
    }

    @Test
    @DisplayName("the sun that shades is the sun that is drawn")
    void skyMatches() throws IOException {
        try (InputStream in = BeltRulesTest.class.getResourceAsStream("/assets/nerospace/sky/asteroid_belt.json")) {
            assertNotNull(in);
            JsonObject sky = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertTrue(sky.toString().contains("\"fixedAngle\":{\"yaw\":" + BeltSun.YAW + ",\"pitch\":" + BeltSun.PITCH + "}"));
        }
    }

    @Test
    @DisplayName("the waystation has a whole floor under the ring, clear space over it and shade beside it")
    void waystation() {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                assertEquals(WaystationShape.Cell.FLOOR, WaystationShape.at(x, -1, z), x + "," + z);
                assertEquals(WaystationShape.Cell.NONE, WaystationShape.at(x, 0, z), x + "," + z);
            }
        }
        net.minecraft.core.BlockPos stand = BeltWaystation.standing().subtract(BeltWaystation.CENTRE);
        assertTrue(BeltSun.shaded(stand.getX() + 0.5D, stand.getY() + 1.5D, stand.getZ() + 0.5D,
                (x, y, z) -> WaystationShape.at(x, y, z) != WaystationShape.Cell.NONE), "the ridge shades the arrival");
    }

    @Test
    @DisplayName("drifter kinds follow their weights, drops stay in range and the caps hold")
    void drifters() {
        int[] seen = new int[DrifterRules.Kind.values().length];
        for (int roll = 0; roll < 100; roll++) {
            seen[DrifterRules.kind(roll).ordinal()]++;
        }
        for (DrifterRules.Kind kind : DrifterRules.Kind.values()) {
            assertEquals(kind.weight(), seen[kind.ordinal()], kind.name());
        }
        for (int roll = 0; roll < 50; roll++) {
            int drops = DrifterRules.drops(roll);
            assertTrue(drops >= DrifterRules.MIN_DROPS && drops <= DrifterRules.MAX_DROPS);
        }
        assertTrue(DrifterRules.maySpawn(0, 0));
        assertFalse(DrifterRules.maySpawn(DrifterRules.MAX_PER_PLAYER, 0));
        assertFalse(DrifterRules.maySpawn(0, DrifterRules.MAX_PER_LEVEL));
    }

    @Test
    @DisplayName("a reeled drifter slows to its cruising speed and a stopped one gathers way")
    void settling() {
        double fast = 1.0D;
        double slow = 0.0D;
        for (int i = 0; i < 100; i++) {
            fast = DrifterRules.settle(fast, DrifterRules.DRIFT_SPEED);
            slow = DrifterRules.settle(slow, DrifterRules.DRIFT_SPEED);
        }
        assertEquals(DrifterRules.DRIFT_SPEED, fast, 1.0E-9);
        assertEquals(DrifterRules.DRIFT_SPEED, slow, 1.0E-9);
    }
}
