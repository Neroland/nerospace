package za.co.neroland.nerospace.satellite;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.route.RouteRegistry;

/**
 * Every satellite in orbit and every relay dish with an owner, for the whole server.
 *
 * <p><b>Privacy (POPIA/GDPR):</b> both kinds of row hold the owner's UUID, because a satellite works for its owner
 * only. A satellite's row is deleted when it runs out, a dish's when the dish is broken, and all of a player's rows on
 * erasure ({@link #forgetPlayer}); a dish that loses its row is idle until a player uses it. No name is stored.</p>
 */
public final class SatelliteRegistry extends SavedData {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "satellites");
    /** Stable, non-identifying label for logs, telemetry and the recovery backup file name. */
    public static final String RECOVERY_NAME = "nerospace:satellites";
    /** Dishes one player may own in one world. */
    public static final int MAX_DISHES = 16;

    public static final SavedDataType<SatelliteRegistry> TYPE =
            SavedDataCompat.type(ID, SatelliteRegistry::new, codec());

    private final Map<Integer, SatelliteRecord> satellites = new LinkedHashMap<>();
    private final List<DishRecord> dishes = new ArrayList<>();
    private int nextId = 1;

    public SatelliteRegistry() {
    }

    /** The one registry, on the overworld so it is always loaded. Guarded by Core's recovery ladder. */
    public static SatelliteRegistry get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), TYPE, SatelliteRegistry::new, RECOVERY_NAME);
    }

    /** Push the current state into the last-known-good backup immediately (erasure path). */
    public static void backupNow(MinecraftServer server, SatelliteRegistry registry) {
        SavedDataRecovery.backupNow(server.overworld(), TYPE, registry, RECOVERY_NAME);
    }

    /** The codec, exposed for the plain-JVM round-trip tests. */
    public static Codec<SatelliteRegistry> codec() {
        return RecordCodecBuilder.create(inst -> inst.group(
                RouteRegistry.lenientList(SatelliteRecord.CODEC).optionalFieldOf("satellites", List.of())
                        .forGetter(SatelliteRegistry::all),
                RouteRegistry.lenientList(DishRecord.CODEC).optionalFieldOf("dishes", List.of())
                        .forGetter(SatelliteRegistry::dishes),
                Codec.INT.optionalFieldOf("next_id", 1).forGetter(r -> r.nextId)
        ).apply(inst, SatelliteRegistry::fromData));
    }

    private static SatelliteRegistry fromData(List<SatelliteRecord> satellites, List<DishRecord> dishes, Integer next) {
        SatelliteRegistry out = new SatelliteRegistry();
        int highest = 0;
        for (SatelliteRecord satellite : satellites) {
            out.satellites.put(satellite.id(), satellite);
            highest = Math.max(highest, satellite.id());
        }
        out.dishes.addAll(dishes);
        out.nextId = Math.max(next.intValue(), highest + 1);
        return out;
    }

    public static String dimId(ResourceKey<Level> dimension) {
        return dimension.identifier().toString();
    }

    // --- Satellites --------------------------------------------------------------------------

    public List<SatelliteRecord> all() {
        return List.copyOf(this.satellites.values());
    }

    public boolean hasSatellites() {
        return !this.satellites.isEmpty();
    }

    @Nullable
    public SatelliteRecord satellite(int id) {
        return this.satellites.get(id);
    }

    /** The player's working satellites over one world, oldest first. */
    public List<SatelliteRecord> ownedOver(UUID owner, String dim, long now) {
        List<SatelliteRecord> out = new ArrayList<>();
        for (SatelliteRecord satellite : this.satellites.values()) {
            if (satellite.dim().equals(dim) && satellite.ownedBy(owner) && satellite.liveAt(now)) {
                out.add(satellite);
            }
        }
        return out;
    }

    /** Every working satellite of one type over one world, whoever owns it. */
    public List<SatelliteRecord> liveOver(SatelliteType type, String dim, long now) {
        List<SatelliteRecord> out = new ArrayList<>();
        for (SatelliteRecord satellite : this.satellites.values()) {
            if (satellite.type() == type && satellite.dim().equals(dim) && satellite.liveAt(now)) {
                out.add(satellite);
            }
        }
        return out;
    }

    public SatelliteRecord add(SatelliteType type, String dim, UUID owner, long now, long expiresAt, int centreX,
            int centreZ) {
        SatelliteRecord satellite = new SatelliteRecord(this.nextId++, type, dim, owner.toString(), now, expiresAt,
                SurveyRules.clampChunk(centreX), SurveyRules.clampChunk(centreZ), 0);
        this.satellites.put(satellite.id(), satellite);
        setDirty();
        return satellite;
    }

    /** Replaces a satellite's row; does nothing when it is gone already. */
    public void update(SatelliteRecord satellite) {
        if (this.satellites.replace(satellite.id(), satellite) != null) {
            setDirty();
        }
    }

    /** Takes out and returns every satellite that has run out. */
    public List<SatelliteRecord> sweep(long now) {
        List<SatelliteRecord> gone = new ArrayList<>();
        for (SatelliteRecord satellite : this.satellites.values()) {
            if (!satellite.liveAt(now)) {
                gone.add(satellite);
            }
        }
        for (SatelliteRecord satellite : gone) {
            this.satellites.remove(satellite.id());
        }
        if (!gone.isEmpty()) {
            setDirty();
        }
        return gone;
    }

    // --- Dishes ------------------------------------------------------------------------------

    public List<DishRecord> dishes() {
        return List.copyOf(this.dishes);
    }

    @Nullable
    public DishRecord dish(String dim, BlockPos pos) {
        for (DishRecord dish : this.dishes) {
            if (dish.pos().equals(pos) && dish.dim().equals(dim)) {
                return dish;
            }
        }
        return null;
    }

    public List<DishRecord> dishesOwnedBy(UUID owner, @Nullable String dim) {
        List<DishRecord> out = new ArrayList<>();
        for (DishRecord dish : this.dishes) {
            if (dish.ownedBy(owner) && (dim == null || dish.dim().equals(dim))) {
                out.add(dish);
            }
        }
        return out;
    }

    /** Records a dish as {@code owner}'s; false when it already has an owner or the player has too many. */
    public boolean claimDish(String dim, BlockPos pos, UUID owner, boolean uplink) {
        if (dish(dim, pos) != null || dishesOwnedBy(owner, dim).size() >= MAX_DISHES) {
            return false;
        }
        this.dishes.add(new DishRecord(dim, pos.immutable(), owner.toString(), uplink));
        setDirty();
        return true;
    }

    public void removeDish(String dim, BlockPos pos) {
        if (this.dishes.removeIf(dish -> dish.pos().equals(pos) && dish.dim().equals(dim))) {
            setDirty();
        }
    }

    // --- Player data -------------------------------------------------------------------------

    /** Removes every row that names this player. Their dishes stay standing, idle and free to claim. */
    public void forgetPlayer(UUID player) {
        boolean changed = this.satellites.values().removeIf(satellite -> satellite.ownedBy(player));
        changed |= this.dishes.removeIf(dish -> dish.ownedBy(player));
        if (changed) {
            setDirty();
        }
    }

    public boolean retainsData(UUID player) {
        return this.satellites.values().stream().anyMatch(satellite -> satellite.ownedBy(player))
                || this.dishes.stream().anyMatch(dish -> dish.ownedBy(player));
    }

    public List<SatelliteRecord> satellitesOwnedBy(UUID owner) {
        return this.satellites.values().stream().filter(satellite -> satellite.ownedBy(owner)).toList();
    }
}
