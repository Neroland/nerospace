package za.co.neroland.nerospace.route;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.rocket.LaunchPadMultiblock;
import za.co.neroland.nerospace.satellite.SatelliteRules;
import za.co.neroland.nerospace.telemetry.NerospaceTelemetry;

/**
 * Flies a satellite up on a Cargo Rocket. The rocket makes an ordinary cargo flight with an empty hold whose far pad is
 * its own pad, so everything that keeps a cargo flight safe (restarts, unloaded chunks, a pad in use) keeps this
 * one safe too, and the rocket comes home.
 */
public final class SatelliteLift {

    /** Flights that belong to no route. */
    static final int NO_ROUTE = -1;

    /** The best Cargo Pad near a Ground Station and what it answers. {@code pad} is set only when it is ready. */
    public record Found(SatelliteRules.Launch answer, @Nullable CargoPadBlockEntity pad, int fuelNeeded, int fuel) {
    }

    private SatelliteLift() {
    }

    /** Fuel for one satellite from this world. */
    public static int fuelMb(ServerLevel level) {
        return CargoFormulas.fuelMb(SatelliteRules.LAUNCH_MASS, CargoFormulas.gravityOf(level.dimension()));
    }

    /** Looks through the loaded Cargo Pads near {@code station} for one this player may launch from. */
    public static Found find(ServerLevel level, BlockPos station, ServerPlayer player) {
        RouteRegistry registry = RouteRegistry.get(level.getServer());
        UUID me = player.getUUID();
        int needed = fuelMb(level);
        Found best = new Found(SatelliteRules.Launch.NO_PAD, null, needed, 0);
        double range = SatelliteRules.PAD_RANGE * (double) SatelliteRules.PAD_RANGE;
        for (PadRecord record : registry.allPads()) {
            if (!record.dim().equals(RouteRegistry.dimId(level.dimension())) || record.pos().distSqr(station) > range
                    || !record.accessibleBy(me)
                    || !level.hasChunk(record.pos().getX() >> 4, record.pos().getZ() >> 4)
                    || !(level.getBlockEntity(record.pos()) instanceof CargoPadBlockEntity pad)
                    || !pad.openVerdict(player).allowed()) {
                continue;
            }
            Found found = answer(pad, needed);
            if (SatelliteRules.further(best.answer(), found.answer()) != best.answer()) {
                best = found;
            }
            if (best.answer().ready()) {
                break;
            }
        }
        if (best.answer().ready() && registry.liveFlightsOwnedBy(me) >= NerospaceConfig.cargoMaxFlightsPerOwner()) {
            return new Found(SatelliteRules.Launch.TOO_MANY_FLIGHTS, null, needed, best.fuel());
        }
        return best;
    }

    private static Found answer(CargoPadBlockEntity pad, int needed) {
        CargoRocketEntity rocket = pad.dockedRocket();
        if (rocket == null || rocket.isLaunching()) {
            return new Found(SatelliteRules.Launch.NO_ROCKET, null, needed, 0);
        }
        int fuel = rocket.getFuel();
        if (pad.padTier() < CargoLaunch.REQUIRED_PAD_TIER) {
            return new Found(SatelliteRules.Launch.PAD_TOO_SMALL, null, needed, fuel);
        }
        if (fuel < needed) {
            return new Found(SatelliteRules.Launch.NOT_ENOUGH_FUEL, null, needed, fuel);
        }
        return new Found(SatelliteRules.Launch.READY, pad, needed, fuel);
    }

    /**
     * Sends the rocket up. Fuel, then the satellite's record ({@code deploy}), then the flight and lift-off, all in one
     * tick: there is no moment at which a restart could lose the satellite.
     *
     * @return false, with nothing spent, when the pad is no longer ready
     */
    public static boolean fly(ServerLevel level, Found found, ServerPlayer player, Runnable deploy) {
        CargoPadBlockEntity pad = found.pad();
        if (pad == null) {
            return false;
        }
        PadRecord record = pad.record();
        if (record == null || !answer(pad, found.fuelNeeded()).answer().ready()) {
            return false;
        }
        CargoRocketEntity rocket = pad.dockedRocket();
        deploy.run();
        double gravity = CargoFormulas.gravityOf(level.dimension());
        FlightRecord flight = sendRound(level, record, rocket, found.fuelNeeded(),
                CargoFormulas.travelTicks(gravity, gravity, true), player.getUUID().toString());
        NerospaceTelemetry.breadcrumb("satellite", "launch flight=" + flight.id());
        return true;
    }

    /**
     * Sends a docked rocket up on a flight that ends on its own pad, with an empty hold. The fuel is burned here.
     *
     * @param owner the player's UUID, or {@code ""} for freight, which belongs to nobody
     */
    public static FlightRecord sendRound(ServerLevel level, PadRecord record, CargoRocketEntity rocket, int fuel,
            int ticks, String owner) {
        MinecraftServer server = level.getServer();
        rocket.burnFuel(fuel);
        RouteRegistry.Endpoint home = new RouteRegistry.Endpoint(level.dimension(), record.pos(), false);
        FlightRecord flight = RouteRegistry.get(server).createFlight(NO_ROUTE, record.id(), record.id(), owner, true,
                home, home, Math.max(0, rocket.getFuel()), List.of(), server.overworld().getGameTime(), ticks);
        rocket.liftOff();
        RouteEventDispatch.departed(flight.view());
        return flight;
    }

    /** Whether {@code pad} is kept for a round trip other than {@code arriving} that is still on its way home. */
    static boolean keepsPad(ServerLevel level, RouteRegistry registry, FlightRecord arriving, BlockPos pad) {
        Set<BlockPos> cluster = null;
        for (FlightRecord flight : registry.liveFlights()) {
            if (flight.id() == arriving.id() || !isLift(flight) || flight.landed()
                    || !flight.destDim().equals(RouteRegistry.dimId(level.dimension()))) {
                continue;
            }
            if (cluster == null) {
                cluster = LaunchPadMultiblock.connectedPads(level, pad);
            }
            if (flight.destPos().equals(pad) || cluster.contains(flight.destPos())) {
                return true;
            }
        }
        return false;
    }

    /** Whether this rocket comes home to its own pad: a satellite launch or a freight run. */
    public static boolean isLift(FlightRecord flight) {
        return flight.routeId() == NO_ROUTE && flight.originPadId() == flight.destinationPadId();
    }
}
