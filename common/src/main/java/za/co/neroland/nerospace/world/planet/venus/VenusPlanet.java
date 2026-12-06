package za.co.neroland.nerospace.world.planet.venus;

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
 * Venus ({@code nerospace:venus}). A crushing oven of sulfuric cloud over a basalt crust. Acid rain eats an unlined suit. The air never becomes breathable. Rocket tier 4. Gear: Thermal Weave and Acid Lining.
 */
public final class VenusPlanet extends PlanetDefinition {

    public static final double PEAK = 0.42;
    public static final double FLOOR = 0.06;
    public static final double PLANET_SOLAR = 12.0;
    public static final WeatherParams WEATHER = new WeatherParams(WeatherEvent.ACID_RAIN, 70000L,
            5000, 11000);

    public static final VenusPlanet INSTANCE = new VenusPlanet();

    private VenusPlanet() {
        super(new Spec(new PlanetTraits(planet("venus"), 0.9, true, Hazard.HEAT,
                PlanetArchetype.VOLCANIC, TemperatureBand.INFERNAL, 1, 243000L, id("venus"),
                Optional.of(biome("terraformed_venus_living")), Optional.empty(), id("acid_shore")),
                "venus", "Venus")
                .unlockTier(4)
                .salt(0x56454E55L)
                .daylight(VenusPlanet::daylightAt, PLANET_SOLAR)
                .weather(WEATHER)
                .mining(0.6, 3)
                .terraform(TreeStyle.OAK_BIRCH, null));
    }

    static double daylightAt(double phase) {
        return DaylightCurve.clamp01(Math.max(FLOOR, DaylightCurve.base(phase, 0.06, PEAK)));
    }
}
