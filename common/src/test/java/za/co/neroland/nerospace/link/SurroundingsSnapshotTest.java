package za.co.neroland.nerospace.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.world.planet.WeatherEvent;

/** The schema v5 life_support fields: radiation, rock shadow and weather around the requester. */
class SurroundingsSnapshotTest {

    @Test
    void beltSendsShadowAndWeather() {
        JsonObject root = new JsonObject();
        NerospaceLinkSnapshots.surroundings(root, 1, true, () -> true, WeatherEvent.FLARE);
        assertEquals(1, root.get("radiation").getAsInt());
        assertTrue(root.get("in_shadow").getAsBoolean());
        assertEquals("FLARE", root.get("weather").getAsString());

        JsonObject stream = new JsonObject();
        NerospaceLinkSnapshots.surroundings(stream, 2, true, () -> false, WeatherEvent.DEBRIS_STREAM);
        assertFalse(stream.get("in_shadow").getAsBoolean());
        assertEquals("DEBRIS_STREAM", stream.get("weather").getAsString());
    }

    @Test
    void elsewhereShadowIsNeverReadAndClearWeatherIsLeftOut() {
        JsonObject root = new JsonObject();
        NerospaceLinkSnapshots.surroundings(root, 9, false, () -> {
            throw new AssertionError("no shadow ray outside the belt");
        }, WeatherEvent.NONE);
        assertEquals(3, root.get("radiation").getAsInt(), "clamped to 0..3");
        assertFalse(root.has("in_shadow"));
        assertFalse(root.has("weather"));
    }
}
