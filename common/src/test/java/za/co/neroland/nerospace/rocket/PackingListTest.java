package za.co.neroland.nerospace.rocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.client.ui.RocketConsoleLayout;
import za.co.neroland.nerospace.rocket.PackingList.Kind;
import za.co.neroland.nerospace.rocket.PackingList.Need;
import za.co.neroland.nerospace.rocket.PackingList.Trip;

/** What the rocket console tells a player to bring. */
class PackingListTest {

    private static final int COST = RocketTravel.rawCost(true, 0);

    private static List<Kind> kinds(Trip trip) {
        return PackingList.of(trip, 0, COST, kind -> 0).stream().map(Need::kind).toList();
    }

    @Test
    void fuelForTheWayHome() {
        assertEquals(2, PackingList.canistersHome(3_000, COST), "a full Tier 1 tank arrives with 500 mB");
        assertEquals(0, PackingList.canistersHome(6_000, COST), "a full Tier 2 tank covers both flights");
        assertEquals(0, PackingList.canistersHome(2 * COST, COST));
        assertEquals(1, PackingList.canistersHome(2 * COST - 1, COST));
        assertEquals(3, PackingList.canistersHome(0, COST), "an empty tank says nothing about what is left");
    }

    @Test
    void stationList() {
        assertEquals(List.of(Kind.FUEL, Kind.CHARTER, Kind.SOLAR_WING, Kind.PIPES, Kind.HULL, Kind.FOOD, Kind.BED),
                kinds(Trip.NEW_STATION));
        assertFalse(kinds(Trip.STATION).contains(Kind.CHARTER));
        assertFalse(kinds(Trip.STATION).contains(Kind.OXYGEN), "a station's own rooms come with air");
    }

    @Test
    void worldLists() {
        assertTrue(kinds(Trip.AIRLESS_WORLD).contains(Kind.OXYGEN));
        assertFalse(kinds(Trip.WORLD).contains(Kind.OXYGEN));
        assertTrue(kinds(Trip.HOME).isEmpty());
        for (Trip trip : Trip.values()) {
            assertTrue(kinds(trip).size() <= RocketConsoleLayout.BRING_ROWS, trip + " does not fit the card");
        }
    }

    @Test
    void carriedItemsAreTickedOff() {
        Map<Kind, Integer> bag = Map.of(Kind.FUEL, 2, Kind.HULL, 63, Kind.FOOD, 5);
        for (Need need : PackingList.of(Trip.NEW_STATION, 3_000, COST, kind -> bag.getOrDefault(kind, 0))) {
            assertEquals(need.kind() == Kind.FUEL || need.kind() == Kind.FOOD, need.met(), need.kind().name());
        }
        assertTrue(PackingList.of(Trip.STATION, 6_000, COST, kind -> 0).get(0).met(), "fuel already aboard");
    }

    @Test
    void everyRowHasItsText() throws Exception {
        try (var in = PackingListTest.class.getResourceAsStream("/assets/nerospace/lang/en_us.json")) {
            JsonObject lang = JsonParser.parseString(new String(in.readAllBytes(),
                    java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for (Kind kind : Kind.values()) {
                assertTrue(lang.has(kind.nameKey()), kind.nameKey());
                assertTrue(lang.has(kind.whyKey()), kind.whyKey());
            }
        }
    }
}
