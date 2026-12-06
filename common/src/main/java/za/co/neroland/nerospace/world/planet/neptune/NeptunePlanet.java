package za.co.neroland.nerospace.world.planet.neptune;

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
 * Neptune ({@code nerospace:neptune}). The deepest blue ice, cut by wind ridges. Dark storms crawl the crust and the sun is a small hard point. Rocket tier 4. Gear: Cryo Weave and Pressure Lining.
 */
public final class NeptunePlanet extends PlanetDefinition {

    public static final double PEAK = 0.35;
    public static final double FLOOR = 0.05;
    public static final double PLANET_SOLAR = 10.3;
    public static final WeatherParams WEATHER = new WeatherParams(WeatherEvent.DARK_STORM, 45000L,
            5000, 12000);

    public static final NeptunePlanet INSTANCE = new NeptunePlanet();

    private NeptunePlanet() {
        super(new Spec(new PlanetTraits(planet("neptune"), 1.14, true, Hazard.COLD,
                PlanetArchetype.GAS_GIANT, TemperatureBand.FRIGID, 0, 16100L, id("neptune"),
                Optional.of(biome("terraformed_neptune_living")), Optional.empty(), id("wind_crust")),
                "neptune", "Neptune")
                .unlockTier(4)
                .salt(0x4E455054L)
                .daylight(NeptunePlanet::daylightAt, PLANET_SOLAR)
                .weather(WEATHER)
                .mining(0.5, 4)
                .terraform(TreeStyle.SPRUCE, null));
    }

    static double daylightAt(double phase) {
        return DaylightCurve.clamp01(Math.max(FLOOR, DaylightCurve.base(phase, 0.06, PEAK)));
    }
}
