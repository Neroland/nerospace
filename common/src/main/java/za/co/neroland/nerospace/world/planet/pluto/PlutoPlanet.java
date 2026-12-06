package za.co.neroland.nerospace.world.planet.pluto;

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
 * Pluto ({@code nerospace:pluto}). Frozen nitrogen over a dark tholin rock. Gravity is a suggestion. The sun is a bright star and the snow never melts. Rocket tier 4. Gear: Cryo Weave.
 */
public final class PlutoPlanet extends PlanetDefinition {

    public static final double PEAK = 0.22;
    public static final double FLOOR = 0.04;
    public static final double PLANET_SOLAR = 16.0;
    public static final WeatherParams WEATHER = new WeatherParams(WeatherEvent.NITROGEN_SNOW, 100000L,
            4000, 8000);

    public static final PlutoPlanet INSTANCE = new PlutoPlanet();

    private PlutoPlanet() {
        super(new Spec(new PlanetTraits(planet("pluto"), 0.07, true, Hazard.COLD,
                PlanetArchetype.FROZEN, TemperatureBand.FRIGID, 0, 153000L, id("pluto"),
                Optional.of(biome("terraformed_pluto_living")), Optional.empty(), id("nitrogen_plain")),
                "pluto", "Pluto")
                .unlockTier(4)
                .salt(0x504C5554L)
                .daylight(PlutoPlanet::daylightAt, PLANET_SOLAR)
                .weather(WEATHER)
                .mining(0.75, 3)
                .terraform(TreeStyle.SPRUCE, null));
    }

    static double daylightAt(double phase) {
        return DaylightCurve.clamp01(Math.max(FLOOR, DaylightCurve.base(phase, 0.06, PEAK)));
    }
}
