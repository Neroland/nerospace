package za.co.neroland.nerospace.map;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import za.co.neroland.nerospace.api.PlanetId;
import za.co.neroland.nerospace.api.route.FlightState;
import za.co.neroland.nerospace.rocket.PadRegistry;
import za.co.neroland.nerospace.rocket.StationRegistry;
import za.co.neroland.nerospace.route.PadRecord;

/**
 * Where {@link NerospaceMapLayers} reads its data. The provider owns every visibility decision; a source only
 * hands over what the stores already hold in memory, so the rules can be tested against a seeded fake without
 * a running server. Every method answers an empty collection when {@code server} is {@code null}.
 *
 * <p>Implementations never load or generate a chunk and never touch disk beyond the saved-data handles the
 * mod already keeps open.</p>
 */
public interface NerospaceMapSource {

    /** Every founded station (the provider filters by owner and member list). */
    Collection<StationRegistry.StationEntry> stations(@Nullable MinecraftServer server);

    /** Every registered cargo pad (the provider filters by owner, access list and public flag). */
    Collection<PadRecord> routePads(@Nullable MinecraftServer server);

    /** Unowned launch-pad nodes in {@code dimension}. */
    Collection<PadRegistry.PadNode> padNodes(@Nullable MinecraftServer server, ResourceKey<Level> dimension);

    /**
     * Rockets standing landed and empty (not launching, not descending, nobody aboard) among the entities
     * already loaded within {@code radius} blocks of {@code around} in {@code dimension}.
     */
    Collection<ParkedRocket> parkedRockets(@Nullable MinecraftServer server, ResourceKey<Level> dimension,
            BlockPos around, int radius);

    /** Registered terraformer reach in {@code dimension}: the frontier centre and stage-1 radius. */
    Collection<Terraformed> terraformed(@Nullable MinecraftServer server, ResourceKey<Level> dimension);

    /** The worlds {@code player} has reached (their own visit record). */
    Set<PlanetId> visited(@Nullable MinecraftServer server, UUID player);

    /**
     * Village cores (2.4.0 {@code habitats} layer) in the block entities of the chunks already loaded within
     * {@code radius} blocks of {@code centre} in {@code dimension}: position and culture id only. Never loads a
     * chunk and keeps no index.
     */
    Collection<Habitat> habitatsNear(@Nullable MinecraftServer server, ResourceKey<Level> dimension, BlockPos centre,
            int radius);

    // --- 2.12.0 (Core 1.27.0 map API). Defaults answer nothing, so an older seeded source still compiles. -------

    /**
     * The breathing state of {@code player} when they are online, in {@code dimension}, on an airless Nerospace
     * world and exposed (not creative, not a spectator, not riding a rocket). Read from the player's own oxygen
     * attachment; empty otherwise.
     */
    default Optional<Breath> breath(@Nullable MinecraftServer server, UUID player, ResourceKey<Level> dimension) {
        return Optional.empty();
    }

    /** Oxygen source cells (Oxygen Generators and the like) registered in {@code dimension}. They carry no owner. */
    default Collection<BlockPos> oxygenSources(@Nullable MinecraftServer server, ResourceKey<Level> dimension) {
        return List.of();
    }

    /**
     * Cargo routes the route registry records for {@code owner} (the provider re-checks the owner), with their
     * resolved ends and the states of their unfinished flights.
     */
    default Collection<RouteLeg> routeLegs(@Nullable MinecraftServer server, UUID owner) {
        return List.of();
    }

    /** One surveyed chunk and its ore blocks. */
    @FunctionalInterface
    interface SurveySink {
        void chunk(int chunkX, int chunkZ, int count);
    }

    /** Every surveyed chunk of {@code dimension}, from saved world data only. */
    default void surveyCounts(@Nullable MinecraftServer server, ResourceKey<Level> dimension, SurveySink sink) {
    }

    /** Terraformer reach and overlay regions in {@code dimension}, from saved world data only. */
    default Collection<TerraformStageField.Reach> terraformReaches(@Nullable MinecraftServer server,
            ResourceKey<Level> dimension) {
        return List.of();
    }

    /** Whether {@code dimension} exists on this server (a hidden planet is left off the chart). */
    default boolean dimensionAvailable(@Nullable MinecraftServer server, ResourceKey<Level> dimension) {
        return true;
    }

    /**
     * One player's breathing state: oxygen left (may exceed {@code max} while a rocket's arrival reserve lasts),
     * their normal tank size and what one check drains where they stand.
     */
    record Breath(int oxygen, int max, int drainPerCheck) {
    }

    /**
     * One cargo route: the origin pad's end, the destination's end ({@code toStationSlot} is the station slot when
     * the destination is a station, else -1), the owner UUID string and the states of its unfinished flights.
     */
    record RouteLeg(int id, String owner, ResourceKey<Level> fromDimension, BlockPos from,
            ResourceKey<Level> toDimension, BlockPos to, int toStationSlot, List<FlightState> liveFlights) {

        public RouteLeg {
            owner = owner == null ? "" : owner;
            liveFlights = liveFlights == null ? List.of() : List.copyOf(liveFlights);
        }

        /** Whether {@code player} owns this route (an erased owner owns nothing). */
        public boolean ownedBy(@Nullable UUID player) {
            return player != null && !this.owner.isEmpty() && this.owner.equals(player.toString());
        }
    }

    /** A landed, empty rocket: the entity's own id (world content, not a person) and where it stands. */
    record ParkedRocket(UUID entityId, BlockPos pos) {
    }

    /** One terraformer's reach. Used only to draw an area; the centre is never drawn as a marker. */
    record Terraformed(BlockPos centre, int radius) {
    }

    /** A village core: where it stands and its culture id ({@code nerospace:<culture>}). No owner, no reputation. */
    record Habitat(BlockPos pos, String culture) {
    }
}
