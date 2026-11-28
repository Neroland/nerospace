package za.co.neroland.nerospace.world.planet.titan;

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
 * Titan ({@code nerospace:titan}, 2.7.0): Saturn's largest moon. A frigid world of tholin dunes, water-ice plains,
 * cryovolcanoes and polar methane seas under a thick orange haze. The air is nitrogen and methane: nothing to breathe,
 * but dense enough that falls are slow ({@link ThickAtmosphereRules}). The day is long and dim; Saturn and a small
 * hazy sun show through the haze. Its one weather event is methane rain.
 */
public final class TitanPlanet extends PlanetDefinition {

    /** The haze passes about a third of a small, distant sun. */
    public static final double PEAK = 0.32;
    /** Night floor: Saturnshine and airglow through the haze. */
    public static final double SATURN_SHINE = 0.04;
    /** Long, soft dawns: the haze scatters the low sun. */
    public static final double DAWN_WIDTH = 0.08;
    /** A ground panel's factor at full daylight; day average times this is at least the legacy 2.0. */
    public static final double PLANET_SOLAR = 11.5;

    /** Methane rain: slow, heavy drops. About one shower per Titan day, lasting a quarter to half a vanilla day. */
    public static final WeatherParams METHANE_RAIN = new WeatherParams(WeatherEvent.METHANE_RAIN, 150_000L, 6_000,
            12_000);

    public static final TitanPlanet INSTANCE = new TitanPlanet();

    private TitanPlanet() {
        super(new Spec(new PlanetTraits(planet("titan"), TitanNumbers.GRAVITY, true, Hazard.COLD,
                PlanetArchetype.FROZEN, TemperatureBand.FRIGID, 0, TitanNumbers.DAY_TICKS, id("titan"),
                Optional.of(biome("terraformed_titan_living")), Optional.of(id("hazeborn")), id("methane_shore")),
                "titan", "Titan")
                .unlockTier(4)
                .salt(0x5449544EL)
                .daylight(TitanPlanet::daylightAt, PLANET_SOLAR)
                .weather(METHANE_RAIN)
                .mining(0.7, 3)
                .terraform(TreeStyle.SPRUCE, () -> TitanContent.DUNE_DRIFTER.get()));
    }

    static double daylightAt(double phase) {
        return DaylightCurve.clamp01(Math.max(SATURN_SHINE, DaylightCurve.base(phase, DAWN_WIDTH, PEAK)));
    }
}
