package za.co.neroland.nerospace.route.freight;

import java.util.Collection;
import java.util.Comparator;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.freight.FreightHold;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.rocket.LaunchPadMultiblock;
import za.co.neroland.nerospace.route.CargoFlights;
import za.co.neroland.nerospace.route.CargoFormulas;
import za.co.neroland.nerospace.route.CargoLaunch;
import za.co.neroland.nerospace.route.CargoPadBlockEntity;
import za.co.neroland.nerospace.route.CargoRocketEntity;
import za.co.neroland.nerospace.route.FlightRecord;
import za.co.neroland.nerospace.route.PadRecord;
import za.co.neroland.nerospace.route.RouteRegistry;
import za.co.neroland.nerospace.route.SatelliteLift;
import za.co.neroland.nerospace.telemetry.NerospaceTelemetry;

/** The running server's Cargo Pads. It reads loaded chunks only and never loads one. */
record ServerYard(MinecraftServer server) implements FreightYard {

    /** A flight to a station lands on a Cargo Pad at most this far (squared) from the station's landing pad. */
    private static final double STATION_REACH = 6 * 6 + 2 * 2 + 6 * 6;

    @Override
    public boolean open() {
        return NerospaceConfig.cargoPadFreight();
    }

    @Override
    public FreightHold hold() {
        return FreightStore.get(this.server).hold();
    }

    @Override
    public Collection<PadRecord> pads() {
        return RouteRegistry.get(this.server).allPads().stream()
                .filter(pad -> this.server.getLevel(pad.dimension()) != null)
                .sorted(Comparator.comparingInt(PadRecord::id)).toList();
    }

    @Override
    public Look look(PadRecord record) {
        ServerLevel level = loaded(record);
        if (level == null) {
            return new Look(FreightRules.Berth.UNSEEN, 0);
        }
        if (!(level.getBlockEntity(record.pos()) instanceof CargoPadBlockEntity pad)) {
            return new Look(FreightRules.Berth.NO_ROCKET, 0);
        }
        Set<BlockPos> cluster = LaunchPadMultiblock.connectedPads(level, record.pos());
        boolean playersFirst = cargoWaits(level, cluster);
        boolean away = false;
        for (FlightRecord flight : RouteRegistry.get(this.server).liveFlights()) {
            if (!comesHere(flight, record, cluster)) {
                continue;
            }
            if (!SatelliteLift.isLift(flight)) {
                playersFirst = true;
            } else if (!flight.landed()) {
                away = true;
            }
        }
        CargoRocketEntity rocket = pad.dockedRocket();
        return new Look(FreightRules.berth(playersFirst, away, rocket != null, pad.padTier(),
                CargoLaunch.REQUIRED_PAD_TIER), rocket == null ? 0 : rocket.getFuel());
    }

    /**
     * Whether a player's cargo stands on this launch pad, or one of its Cargo Pads is private: the rocket may then
     * be that player's.
     */
    private boolean cargoWaits(ServerLevel level, Set<BlockPos> cluster) {
        for (BlockPos pos : cluster) {
            if (level.getBlockEntity(pos) instanceof CargoPadBlockEntity pad) {
                PadRecord record = pad.record();
                if (!pad.isCargoEmpty()
                        || record != null && !FreightRules.usable(record.owner(), record.isPublic())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean comesHere(FlightRecord flight, PadRecord pad, Set<BlockPos> cluster) {
        return flight.destDim().equals(pad.dim()) && (cluster.contains(flight.destPos())
                || RouteRegistry.isStationId(flight.destinationPadId())
                        && flight.destPos().distSqr(pad.pos()) <= STATION_REACH);
    }

    @Override
    public double gravity(ResourceKey<Level> dimension) {
        return CargoFormulas.gravityOf(dimension);
    }

    @Override
    public int slots() {
        return Math.max(1, Math.min(CargoPadBlockEntity.SLOTS, NerospaceConfig.cargoPadSlots()));
    }

    @Override
    public long now() {
        return this.server.overworld().getGameTime();
    }

    @Override
    public boolean launch(PadRecord origin, int fuel, int ticks) {
        ServerLevel level = loaded(origin);
        if (level == null || !(level.getBlockEntity(origin.pos()) instanceof CargoPadBlockEntity pad)) {
            return false;
        }
        CargoRocketEntity rocket = pad.dockedRocket();
        if (rocket == null || rocket.getFuel() < fuel) {
            return false;
        }
        FlightRecord flight = SatelliteLift.sendRound(level, origin, rocket, fuel, ticks, "");
        NerospaceTelemetry.breadcrumb("cargo", "freight flight=" + flight.id());
        return true;
    }

    @Override
    public void setDown(PadRecord destination) {
        ServerLevel level = loaded(destination);
        if (level != null) {
            CargoFlights.arrivalEffect(level, destination.pos());
        }
    }

    @Nullable
    private ServerLevel loaded(PadRecord pad) {
        ServerLevel level = this.server.getLevel(pad.dimension());
        return level != null && level.hasChunk(pad.pos().getX() >> 4, pad.pos().getZ() >> 4) ? level : null;
    }
}
