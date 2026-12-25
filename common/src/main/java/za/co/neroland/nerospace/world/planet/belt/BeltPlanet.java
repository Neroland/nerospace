package za.co.neroland.nerospace.world.planet.belt;

import java.util.Optional;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerospace.api.Hazard;
import za.co.neroland.nerospace.api.PlanetArchetype;
import za.co.neroland.nerospace.api.PlanetTraits;
import za.co.neroland.nerospace.api.TemperatureBand;
import za.co.neroland.nerospace.world.planet.ClockSource;
import za.co.neroland.nerospace.world.planet.DaylightCurve;
import za.co.neroland.nerospace.world.planet.PlanetDefinition;
import za.co.neroland.nerospace.world.planet.TreeStyle;
import za.co.neroland.nerospace.world.planet.WeatherEvent;
import za.co.neroland.nerospace.world.planet.WeatherParams;

/**
 * The Asteroid Belt ({@code nerospace:asteroid_belt}): a black void full of floating rock between Mars and Jupiter.
 * Almost no gravity, no air, no ground, and a sun that never moves, so a rock between you and it is shelter from the
 * radiation ({@link BeltSun}). Nothing here can be terraformed. Rocket tier 3. Gear: a Rad-Lined suit, or shadow.
 */
public final class BeltPlanet extends PlanetDefinition {

    /**
     * Gravity as a share of the Overworld's. Never below 0.038: vanilla rounds a fall slower than 0.003 blocks a tick to
     * nothing, so a player would hang in the air, never land and never be able to jump.
     */
    public static final double GRAVITY = 0.04;
    /** Solar output: far from the sun, but with nothing in the way and no night, so it meets the common floor. */
    public static final double SOLAR = 2.0;
    /** Solar Storm: a flare that adds 1 to the radiation in the open. */
    public static final WeatherParams SOLAR_STORM = new WeatherParams(WeatherEvent.FLARE, 72_000L, 1_800, 3_600);
    /** Debris Stream: fast drifters all from one side. */
    public static final WeatherParams DEBRIS_STREAM =
            new WeatherParams(WeatherEvent.DEBRIS_STREAM, 60_000L, 1_200, 2_400);

    public static final BeltPlanet INSTANCE = new BeltPlanet();

    private BeltPlanet() {
        super(new Spec(new PlanetTraits(planet("asteroid_belt"), GRAVITY, true, Hazard.RADIATION,
                PlanetArchetype.ASTEROID_FIELD, TemperatureBand.COLD, 2, 0L, id("asteroid_belt"),
                Optional.empty(), Optional.empty(), id("generic")), "asteroid_belt", "Asteroid Belt")
                .unlockTier(3)
                .salt(0x42454C54L)
                .clock(ClockSource.PLANET_CLOCK, 0.30)
                .daylight(DaylightCurve.constant(1.0), SOLAR)
                .weather(SOLAR_STORM)
                .alsoWeather(DEBRIS_STREAM)
                .mining(1.0, 2)
                .noMeteors()
                .terraform(TreeStyle.OAK_BIRCH, null));
    }

    @Override
    public BlockPos arrivalAnchor() {
        return BeltWaystation.CENTRE;
    }
}
