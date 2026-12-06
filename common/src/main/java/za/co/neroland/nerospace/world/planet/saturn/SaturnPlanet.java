package za.co.neroland.nerospace.world.planet.saturn;

import java.util.Optional;

import za.co.neroland.nerospace.api.Hazard;
import za.co.neroland.nerospace.api.PlanetArchetype;
import za.co.neroland.nerospace.api.PlanetTraits;
import za.co.neroland.nerospace.api.TemperatureBand;
import za.co.neroland.nerospace.world.planet.DaylightCurve;
import za.co.neroland.nerospace.world.planet.PlanetDefinition;
import za.co.neroland.nerospace.world.planet.TreeStyle;
import za.co.neroland.nerospace.world.planet.WeatherEvent;
import za.co.neroland.nerospace.world.planet.WeatherParams;

/**
 * Saturn ({@code nerospace:saturn}). A pale gold ice crust. Ring-shadow lanes stripe the ground, and ammonia snow falls in slow sheets. Rocket tier 4. Gear: Cryo Weave and Pressure Lining.
 */
public final class SaturnPlanet extends PlanetDefinition {

    public static final double PEAK = 0.55;
    public static final double FLOOR = 0.06;
    public static final double PLANET_SOLAR = 6.0;
    public static final WeatherParams WEATHER = new WeatherParams(WeatherEvent.RING_SNOW, 80000L,
            4000, 9000);

    public static final SaturnPlanet INSTANCE = new SaturnPlanet();

    private SaturnPlanet() {
        super(new Spec(new PlanetTraits(planet("saturn"), 1.06, true, Hazard.COLD,
                PlanetArchetype.GAS_GIANT, TemperatureBand.FRIGID, 1, 11000L, id("saturn"),
                Optional.of(biome("terraformed_saturn_living")), Optional.empty(), id("ring_plain")),
                "saturn", "Saturn")
                .unlockTier(4)
                .salt(0x53415455L)
                .daylight(SaturnPlanet::daylightAt, PLANET_SOLAR)
                .weather(WEATHER)
                .mining(0.6, 3)
                .terraform(TreeStyle.SPRUCE, null));
    }

    static double daylightAt(double phase) {
        return DaylightCurve.clamp01(Math.max(FLOOR, DaylightCurve.base(phase, 0.06, PEAK)));
    }
}
