package za.co.neroland.nerospace.satellite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.data.NerospacePrivacyExport;

/** The two satellite stores in memory: saving, tolerant loading, running out, dish ownership, erasure and export. */
class SatelliteRegistryTest {

    private static final String WORLD = "minecraft:overworld";
    private static final String CINDARA = "nerospace:cindara";
    private static final UUID ME = new UUID(1, 1);
    private static final UUID OTHER = new UUID(2, 2);
    private static final BlockPos DISH = new BlockPos(10, 70, -20);

    private static SatelliteRegistry filled() {
        SatelliteRegistry registry = new SatelliteRegistry();
        registry.add(SatelliteType.SURVEY, WORLD, ME, 0, 1_000, 5, -7);
        registry.add(SatelliteType.RELAY, CINDARA, ME, 0, 2_000, 0, 0);
        registry.add(SatelliteType.WATCH, WORLD, OTHER, 0, 3_000, 0, 0);
        assertTrue(registry.claimDish(WORLD, DISH, ME, true));
        assertTrue(registry.claimDish(WORLD, DISH.above(), OTHER, false));
        return registry;
    }

    private static JsonObject encode(SatelliteRegistry registry) {
        return SatelliteRegistry.codec().encodeStart(JsonOps.INSTANCE, registry).result().orElseThrow().getAsJsonObject();
    }

    private static <T> T decode(Codec<T> codec, JsonObject json) {
        return codec.parse(JsonOps.INSTANCE, json).result().orElseThrow();
    }

    @Test
    void survivesARestart() {
        SatelliteRegistry registry = filled();
        registry.update(registry.satellite(1).withCursor(12));
        SatelliteRegistry back = decode(SatelliteRegistry.codec(), encode(registry));
        assertEquals(registry.all(), back.all());
        assertEquals(registry.dishes(), back.dishes());
        assertEquals(4, back.add(SatelliteType.WATCH, WORLD, ME, 0, 10, 0, 0).id(), "ids are never used twice");
    }

    @Test
    void anUnknownTypeLosesOnlyItsOwnRow() {
        JsonObject json = encode(filled());
        JsonArray rows = json.getAsJsonArray("satellites");
        rows.get(0).getAsJsonObject().addProperty("type", "from_a_newer_version");
        SatelliteRegistry back = decode(SatelliteRegistry.codec(), json);
        assertEquals(2, back.all().size());
        assertNull(back.satellite(1));
        assertEquals(2, back.dishes().size());
    }

    @Test
    void ownersSeeOnlyTheirOwnOverOneWorld() {
        SatelliteRegistry registry = filled();
        assertEquals(1, registry.ownedOver(ME, WORLD, 0).size());
        assertEquals(0, registry.ownedOver(ME, WORLD, 1_000).size());
        assertEquals(1, registry.liveOver(SatelliteType.WATCH, WORLD, 1_000).size());
        assertEquals(1, registry.sweep(1_000).size());
        assertNull(registry.satellite(1));
        assertEquals(0, registry.sweep(1_000).size());
        registry.update(new SatelliteRecord(1, SatelliteType.SURVEY, WORLD, ME.toString(), 0, 9, 0, 0, 0));
        assertNull(registry.satellite(1), "an update must not bring a finished satellite back");
    }

    @Test
    void aDishHasOneOwnerAndAPlayerHasALimit() {
        SatelliteRegistry registry = filled();
        assertFalse(registry.claimDish(WORLD, DISH, OTHER, true));
        for (int i = 1; i < SatelliteRegistry.MAX_DISHES; i++) {
            assertTrue(registry.claimDish(WORLD, DISH.east(i), ME, false));
        }
        assertFalse(registry.claimDish(WORLD, DISH.west(1), ME, false));
        registry.removeDish(WORLD, DISH);
        assertNull(registry.dish(WORLD, DISH));
        assertTrue(registry.claimDish(WORLD, DISH.west(1), ME, false));
    }

    @Test
    void erasureForgetsThePlayerAndNobodyElse() {
        SatelliteRegistry registry = filled();
        registry.forgetPlayer(ME);
        assertFalse(registry.retainsData(ME));
        assertTrue(registry.retainsData(OTHER));
        assertFalse(encode(registry).toString().contains(ME.toString()));
        assertNotNull(registry.dish(WORLD, DISH.above()));
        assertTrue(registry.claimDish(WORLD, DISH, OTHER, true), "a forgotten player's dish is free to claim");
    }

    @Test
    void exportListsOnlyTheRequestersRowsWithoutIds() {
        SatelliteRegistry registry = filled();
        JsonArray satellites = NerospacePrivacyExport.satellites(registry.satellitesOwnedBy(ME));
        JsonArray dishes = NerospacePrivacyExport.dishes(registry.dishesOwnedBy(ME, null));
        assertEquals(2, satellites.size());
        assertEquals("survey", satellites.get(0).getAsJsonObject().get("type").getAsString());
        assertEquals(1, dishes.size());
        String all = satellites.toString() + dishes;
        assertFalse(all.contains(OTHER.toString()) || all.contains(ME.toString()));
    }

    @Test
    void surveyCountsSurviveAndStayBounded() {
        SurveyStore store = new SurveyStore();
        store.record(WORLD, -3, 8, 41);
        store.record(WORLD, -3, 8, 40);
        store.record(CINDARA, 0, 0, 0);
        SurveyStore back = decode(SurveyStore.codec(),
                SurveyStore.codec().encodeStart(JsonOps.INSTANCE, store).result().orElseThrow().getAsJsonObject());
        assertEquals(40, back.count(WORLD, -3, 8));
        assertEquals(0, back.count(CINDARA, 0, 0));
        assertEquals(SurveyStore.UNKNOWN, back.count(WORLD, 0, 0));
        assertEquals(SurveyStore.UNKNOWN, back.count("minecraft:the_end", 0, 0));
        for (int i = 0; i <= SurveyStore.MAX_CHUNKS; i++) {
            back.record(WORLD, i, 100, 1);
        }
        assertEquals(SurveyStore.MAX_CHUNKS, back.size(WORLD));
        assertEquals(SurveyStore.UNKNOWN, back.count(WORLD, -3, 8), "the oldest counts go first");
    }
}
