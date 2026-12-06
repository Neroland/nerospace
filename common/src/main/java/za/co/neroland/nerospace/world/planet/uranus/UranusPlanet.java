package za.co.neroland.nerospace.world.planet.uranus;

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
 * Uranus ({@code nerospace:uranus}). A featureless-looking methane ice giant up close is anything but: tilted seasons, cyan slate, and squalls that sand the crust smooth. Rocket tier 4. Gear: Cryo Weave and Pressure Lining.
 */
public final class UranusPlanet extends PlanetDefinition {

    public static final double PEAK = 0.4;
    public static final double FLOOR = 0.05;
    public static final double PLANET_SOLAR = 9.2;
    public static final WeatherParams WEATHER = new WeatherParams(WeatherEvent.ICE_SQUALL, 60000L,
            5000, 10000);

    public static final UranusPlanet INSTANCE = new UranusPlanet();

    private UranusPlanet() {
        super(new Spec(new PlanetTraits(planet("uranus"), 0.89, true, Hazard.COLD,
                PlanetArchetype.GAS_GIANT, TemperatureBand.FRIGID, 0, 17200L, id("uranus"),
                Optional.of(biome("terraformed_uranus_living")), Optional.empty(), id("ice_giant_crust")),
                "uranus", "Uranus")
                .unlockTier(4)
                .salt(0x5552414EL)
                .daylight(UranusPlanet::daylightAt, PLANET_SOLAR)
                .weather(WEATHER)
                .mining(0.55, 4)
                .terraform(TreeStyle.SPRUCE, null));
    }

    static double daylightAt(double phase) {
        return DaylightCurve.clamp01(Math.max(FLOOR, DaylightCurve.base(phase, 0.06, PEAK)));
    }
}
