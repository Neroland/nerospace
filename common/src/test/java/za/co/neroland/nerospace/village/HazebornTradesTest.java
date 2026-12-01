package za.co.neroland.nerospace.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.entity.AlienVillager;

/** The Hazeborn (Titan, 2.7.0): appended culture, its table, and the Cryo Weave helmet fit-out. */
class HazebornTradesTest {

    @Test
    @DisplayName("the culture is appended last, after the Brinekin, and maps to the TITAN species")
    void appended() {
        assertEquals(VillagerCultures.HAZEBORN, VillagerCultures.ALL.get(VillagerCultures.ALL.size() - 1));
        assertEquals(AlienVillager.Planet.TITAN, VillagerCultures.HAZEBORN.legacy());
        assertEquals(AlienVillager.Planet.values().length - 1, AlienVillager.Planet.TITAN.ordinal());
        assertEquals(VillagerCultures.HAZEBORN, VillagerCultures.byId(AlienTrades.HAZEBORN).orElseThrow());
    }

    @Test
    @DisplayName("the table sells methane, resin, clathrate, Titan blocks and the helmet, and buys resin")
    void table() {
        TradeTable t = AlienTrades.table(AlienTrades.HAZEBORN);
        List<String> results = t.rowsUpTo(5).stream().map(TradeTable.Row::result).collect(Collectors.toList());
        assertTrue(results.contains("nerospace:methane_bucket"));
        assertTrue(results.contains("nerospace:tholin_resin"));
        assertTrue(results.contains("nerolandcore:methane_clathrate"));
        assertTrue(results.contains("nerospace:tholin_bricks"));
        assertTrue(results.contains("nerospace:titan_ice_bricks"));
        assertTrue(results.contains("nerospace:suit_helmet"));
        assertTrue(t.rowsUpTo(1).stream().anyMatch(r -> r.costA().equals("nerospace:tholin_resin")));
    }

    @Test
    @DisplayName("a Hazeborn helmet gets the Frostbound fit-out (Cryo Weave); every other culture its own")
    void suitCulture() {
        assertEquals(AlienTrades.FROSTBOUND, AlienTrades.suitCulture(AlienTrades.HAZEBORN));
        assertEquals(AlienTrades.BRINEKIN, AlienTrades.suitCulture(AlienTrades.BRINEKIN));
        assertEquals(AlienTrades.EMBER_KIN, AlienTrades.suitCulture(AlienTrades.EMBER_KIN));
        assertEquals(null, AlienTrades.suitCulture(null));
    }
}
