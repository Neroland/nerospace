package za.co.neroland.nerospace.world.planet.mercury;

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
 * Mercury ({@code nerospace:mercury}). A sun-baked iron crust. Days are long and blinding, nights hard and cold, and the open ground is irradiated. Rocket tier 3. Gear: Thermal Weave and Rad Lining.
 */
public final class MercuryPlanet extends PlanetDefinition {

    public static final double PEAK = 1.0;
    public static final double FLOOR = 0.14;
    public static final double PLANET_SOLAR = 4.6;
    public static final WeatherParams WEATHER = new WeatherParams(WeatherEvent.SOLAR_SCORCH, 90000L,
            3000, 7000);

    public static final MercuryPlanet INSTANCE = new MercuryPlanet();

    private MercuryPlanet() {
        super(new Spec(new PlanetTraits(planet("mercury"), 0.38, true, Hazard.HEAT,
                PlanetArchetype.VOLCANIC, TemperatureBand.INFERNAL, 3, 176000L, id("mercury"),
                Optional.of(biome("terraformed_mercury_living")), Optional.empty(), id("scorched_basin")),
                "mercury", "Mercury")
                .unlockTier(3)
                .salt(0x4D455243L)
                .daylight(MercuryPlanet::daylightAt, PLANET_SOLAR)
                .weather(WEATHER)
                .mining(0.85, 2)
                .terraform(TreeStyle.OAK_BIRCH, null));
    }

    static double daylightAt(double phase) {
        return DaylightCurve.clamp01(Math.max(FLOOR, DaylightCurve.base(phase, 0.06, PEAK)));
    }
}
