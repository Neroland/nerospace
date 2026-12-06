package za.co.neroland.nerospace.world.planet.ganymede;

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
 * Ganymede ({@code nerospace:ganymede}). Jupiter's largest moon: grooved ice lanes and a rockier ancient terrain, still inside the radiation belt. Rocket tier 4. Gear: Cryo Weave and Rad Lining.
 */
public final class GanymedePlanet extends PlanetDefinition {

    public static final double PEAK = 0.5;
    public static final double FLOOR = 0.06;
    public static final double PLANET_SOLAR = 7.4;
    public static final WeatherParams WEATHER = new WeatherParams(WeatherEvent.RAD_BELT, 80000L,
            4000, 8000);

    public static final GanymedePlanet INSTANCE = new GanymedePlanet();

    private GanymedePlanet() {
        super(new Spec(new PlanetTraits(planet("ganymede"), 0.15, true, Hazard.COLD,
                PlanetArchetype.FROZEN, TemperatureBand.FRIGID, 2, 172000L, id("ganymede"),
                Optional.of(biome("terraformed_ganymede_living")), Optional.empty(), id("grooved_ice")),
                "ganymede", "Ganymede")
                .unlockTier(4)
                .salt(0x47414E59L)
                .daylight(GanymedePlanet::daylightAt, PLANET_SOLAR)
                .weather(WEATHER)
                .mining(0.7, 3)
                .terraform(TreeStyle.SPRUCE, null));
    }

    static double daylightAt(double phase) {
        return DaylightCurve.clamp01(Math.max(FLOOR, DaylightCurve.base(phase, 0.06, PEAK)));
    }
}
