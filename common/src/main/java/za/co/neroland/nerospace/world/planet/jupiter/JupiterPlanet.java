package za.co.neroland.nerospace.world.planet.jupiter;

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
 * Jupiter ({@code nerospace:jupiter}). A solid metallic-hydrogen deck under the cloud bands, heavy to walk and washed in magnetospheric radiation. The Great Red Spot is a stone basin. Rocket tier 4. Gear: Rad Lining and Pressure Lining.
 */
public final class JupiterPlanet extends PlanetDefinition {

    public static final double PEAK = 0.7;
    public static final double FLOOR = 0.08;
    public static final double PLANET_SOLAR = 5.3;
    public static final WeatherParams WEATHER = new WeatherParams(WeatherEvent.BAND_STORM, 50000L,
            4000, 9000);

    public static final JupiterPlanet INSTANCE = new JupiterPlanet();

    private JupiterPlanet() {
        super(new Spec(new PlanetTraits(planet("jupiter"), 1.65, true, Hazard.RADIATION,
                PlanetArchetype.GAS_GIANT, TemperatureBand.COLD, 3, 10000L, id("jupiter"),
                Optional.of(biome("terraformed_jupiter_living")), Optional.empty(), id("metallic_deck")),
                "jupiter", "Jupiter")
                .unlockTier(4)
                .salt(0x4A555049L)
                .daylight(JupiterPlanet::daylightAt, PLANET_SOLAR)
                .weather(WEATHER)
                .mining(0.5, 4)
                .terraform(TreeStyle.OAK_BIRCH, null));
    }

    static double daylightAt(double phase) {
        return DaylightCurve.clamp01(Math.max(FLOOR, DaylightCurve.base(phase, 0.06, PEAK)));
    }
}
