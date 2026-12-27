package za.co.neroland.nerospace.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.satellite.SatelliteRecord;
import za.co.neroland.nerospace.satellite.SatelliteType;

/** The schema v6 satellites rows: type, world, state and time left, and nothing about the owner or the place. */
class SatelliteSnapshotTest {

    // 1.20.2 can't name a dimension without a running game.
    //? if >=1.20.3 {
    private static final UUID OWNER = new UUID(7, 9);

    private static SatelliteRecord over(String dim) {
        return new SatelliteRecord(3, SatelliteType.SURVEY, dim, OWNER.toString(), 0L, 25_000L, 12_345, -54_321, 0);
    }

    @Test
    void rowSaysWhatItIsAndHowLongItHas() {
        JsonObject row = NerospaceLinkSnapshots.satelliteRow(over("nerospace:asteroid_belt"), 1_000L, true);
        assertEquals(3, row.get("id").getAsInt());
        assertEquals("SURVEY", row.get("type").getAsString());
        assertEquals("nerospace:asteroid_belt", row.get("dimension").getAsString());
        assertEquals("Asteroid Belt", row.get("world").getAsString());
        assertEquals("WORKING", row.get("state").getAsString());
        assertEquals(24_000L, row.get("ticks_remaining").getAsLong());
        assertEquals(20, row.get("minutes_remaining").getAsInt());
    }

    @Test
    void satellitesSwitchedOffArePausedAndTimeNeverGoesBelowZero() {
        JsonObject row = NerospaceLinkSnapshots.satelliteRow(over("minecraft:overworld"), 99_000L, false);
        assertEquals("PAUSED", row.get("state").getAsString());
        assertEquals("Overworld", row.get("world").getAsString());
        assertFalse(row.has("planet"), "the Overworld is not a Nerospace planet");
        assertEquals(0L, row.get("ticks_remaining").getAsLong());
    }

    @Test
    void ownerAndPlaceStayOut() {
        JsonObject row = NerospaceLinkSnapshots.satelliteRow(over("nerospace:mars"), 0L, true);
        String json = row.toString();
        assertFalse(json.contains(OWNER.toString()));
        assertFalse(json.contains("12345"));
        assertFalse(json.contains("54321"));
        assertTrue(Set.of("id", "type", "dimension", "planet", "world", "state", "ticks_remaining",
                "minutes_remaining").containsAll(row.keySet()));
    }
    //?}
}
