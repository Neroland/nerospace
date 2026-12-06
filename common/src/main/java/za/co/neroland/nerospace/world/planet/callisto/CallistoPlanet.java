package za.co.neroland.nerospace.world.planet.callisto;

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
 * Callisto ({@code nerospace:callisto}). The outermost Galilean moon, outside the worst of the belt: ancient craters, dark ice, and dust that hangs after a strike. Rocket tier 3. Gear: a Tier 2 Pathfinder suit (mild cold).
 */
public final class CallistoPlanet extends PlanetDefinition {

    public static final double PEAK = 0.55;
    public static final double FLOOR = 0.07;
    public static final double PLANET_SOLAR = 6.4;
    public static final WeatherParams WEATHER = new WeatherParams(WeatherEvent.CRATER_DUST, 110000L,
            3000, 7000);

    public static final CallistoPlanet INSTANCE = new CallistoPlanet();

    private CallistoPlanet() {
        super(new Spec(new PlanetTraits(planet("callisto"), 0.13, true, Hazard.COLD,
                PlanetArchetype.BARREN_MOON, TemperatureBand.COLD, 0, 400000L, id("callisto"),
                Optional.of(biome("terraformed_callisto_living")), Optional.empty(), id("crater_field")),
                "callisto", "Callisto")
                .unlockTier(3)
                .salt(0x43414C4CL)
                .daylight(CallistoPlanet::daylightAt, PLANET_SOLAR)
                .weather(WEATHER)
                .mining(0.8, 2)
                .terraform(TreeStyle.OAK_BIRCH, null));
    }

    static double daylightAt(double phase) {
        return DaylightCurve.clamp01(Math.max(FLOOR, DaylightCurve.base(phase, 0.06, PEAK)));
    }
}
