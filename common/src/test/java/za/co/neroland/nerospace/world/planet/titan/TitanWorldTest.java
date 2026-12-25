package za.co.neroland.nerospace.world.planet.titan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerospace.api.Hazard;
import za.co.neroland.nerospace.api.NerospacePlanets;
import za.co.neroland.nerospace.api.TemperatureBand;
import za.co.neroland.nerospace.machine.GrinderRows;
import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.rocket.Destinations;
import za.co.neroland.nerospace.rocket.RocketTier;
import za.co.neroland.nerospace.world.planet.PlanetDefinition;
import za.co.neroland.nerospace.world.planet.Planets;
import za.co.neroland.nerospace.world.planet.SolarMath;
import za.co.neroland.nerospace.world.planet.TerraformTable;
import za.co.neroland.nerospace.world.planet.TerraformTables;
import za.co.neroland.nerospace.world.planet.WeatherEvent;

/** Titan (2.7.0): its traits, and that it is appended after Europa in every ordered world list. */
class TitanWorldTest {

    @Test
    @DisplayName("Titan's traits: low gravity, airless, frigid cold, a long dim day, Tier 4")
    void traits() {
        PlanetDefinition t = Planets.TITAN;
        assertEquals("nerospace:titan", t.id().asString());
        assertEquals(ModDimensions.TITAN_LEVEL, t.dimension());
        assertEquals(0.14, t.traits().defaultGravity(), 1.0E-9);
        assertTrue(t.traits().airless());
        assertEquals(Hazard.COLD, t.traits().hazard());
        assertEquals(TemperatureBand.FRIGID, t.traits().temperatureBand());
        assertEquals(0, t.traits().radiation(), "the thick haze stops the radiation");
        assertEquals(TitanNumbers.DAY_TICKS, t.traits().dayLengthTicks());
        assertTrue(TitanNumbers.DAY_TICKS > Planets.EUROPA.traits().dayLengthTicks(), "the longest day of any world");
        assertEquals(4, t.unlockTier());
        assertEquals("nerospace:hazeborn", t.traits().villagerCulture().orElseThrow().toString());
        assertEquals("weather.titan.enabled", t.weatherConfigKey());
    }

    @Test
    @DisplayName("the day is dim (peak under a third) yet a solar panel still averages the legacy 2.0")
    void daylight() {
        double peak = 0.0;
        for (int i = 0; i < 1000; i++) {
            peak = Math.max(peak, t().daylight().at(i / 1000.0));
        }
        assertTrue(peak <= TitanPlanet.PEAK + 1.0E-9);
        assertTrue(t().daylight().at(0.75) >= TitanPlanet.SATURN_SHINE - 1.0E-9, "Saturnshine at midnight");
        assertTrue(SolarMath.dayAverage(t(), 1.0, 2000) >= SolarMath.LEGACY_FLAT);
    }

    @Test
    @DisplayName("methane rain is the one event; there is no second event")
    void weather() {
        assertEquals(WeatherEvent.METHANE_RAIN, t().weather().event());
        assertTrue(t().weather().hasWeather());
        assertFalse(t().secondaryWeather().hasWeather());
        assertEquals(WeatherEvent.METHANE_RAIN, WeatherEvent.byName("METHANE_RAIN"));
        // Appended after the 2.6 events (later events, such as the solar-system worlds', come after it).
        assertEquals(WeatherEvent.FLARE.ordinal() + 1, WeatherEvent.METHANE_RAIN.ordinal(), "appended after FLARE");
        assertEquals(6, WeatherEvent.METHANE_RAIN.ordinal(), "Titan's event keeps its place");
    }

    @Test
    @DisplayName("terraforming settles the dunes and keeps the methane, and never makes the air breathable")
    void terraform() {
        TerraformTable table = t().terraform().orElseThrow();
        assertEquals("titan", table.langId());
        assertTrue(table.rules().contains(TerraformTable.Rule.NO_ATMOSPHERE));
        assertEquals("nerospace:liquid_methane", table.liquid().toString());
        assertEquals("nerospace:terraformed_titan_living", t().terraformLiving().orElseThrow().identifier().toString());
        assertEquals(8, TerraformTables.indexOf(table), "Titan stays at terraform index 8");
    }

    @Test
    @DisplayName("appended after Europa in the planet list, the public API, the destinations and Tier 4")
    void appended() {
        assertEquals(Planets.EUROPA, Planets.ALL.get(Planets.ALL.indexOf(Planets.TITAN) - 1));
        assertEquals(Planets.ASTEROID_BELT, Planets.ALL.get(Planets.ALL.size() - 1));
        List<?> api = NerospacePlanets.all();
        assertEquals(NerospacePlanets.ASTEROID_BELT, api.get(api.size() - 1));
        assertEquals(NerospacePlanets.TITAN, api.get(8));
        assertEquals(9, Destinations.TITAN);
        assertEquals(Destinations.TITAN, Destinations.indexOf(ModDimensions.TITAN_LEVEL));
        assertEquals(8, Destinations.indexOf(ModDimensions.EUROPA_LEVEL), "Europa keeps its index");
        assertTrue(RocketTier.TIER_4.destinations().contains(ModDimensions.TITAN_LEVEL));
        assertFalse(RocketTier.TIER_3.destinations().contains(ModDimensions.TITAN_LEVEL));
    }

    @Test
    @DisplayName("the grinder's Titan rows come after Europa's and resolve by id")
    void grinder() {
        assertNotNull(GrinderRows.find("nerospace:tholin_sand"));
        assertEquals("nerospace:tholin_resin", GrinderRows.find("nerospace:tholin_sand").output());
        assertEquals("nerolandcore:methane_clathrate", GrinderRows.find("nerolandcore:clathrate_ore").output());
        assertEquals("nerospace:sulfur", GrinderRows.find("nerolandcore:raw_vent_sulfide").output(),
                "Europa's rows are unchanged");
    }

    private static PlanetDefinition t() {
        return Planets.TITAN;
    }
}
