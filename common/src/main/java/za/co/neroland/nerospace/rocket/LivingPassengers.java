package za.co.neroland.nerospace.rocket;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Living passengers other than players (villagers, sheep, any {@link LivingEntity}) ride in the spare crew seats.
 * A lead click on the hull seats every mob leashed to that player, up to the free seats. They travel with the
 * rocket and step off beside the hull on touchdown. Cargo rockets never call this: their {@code canAddPassenger}
 * stays closed.
 *
 * <p>Cross-dimension transfer uses the vanilla {@code TeleportTransition} on 1.21.2 and later (the same call on
 * NeoForge, Forge and Fabric). Older lines have no positional entity teleport, so a lead click there leaves the
 * mob where it stands instead of dropping it in the void.</p>
 */
public final class LivingPassengers {

    private LivingPassengers() {
    }

    /** A non-player living entity may take a seat. Players use the console. */
    public static boolean admitted(Entity passenger) {
        return passenger instanceof LivingEntity && !(passenger instanceof Player);
    }

    /**
     * Seats mobs leashed to {@code player} into free seats. Returns true when the click was a lead boarding
     * (even if every seat was already full) so the console stays closed.
     */
    public static boolean trySeat(RocketEntity rocket, ServerPlayer player) {
        if (rocket.isLaunching() || rocket.isDescending() || !rocket.hatchOpens()) {
            return false;
        }
        List<LivingEntity> leashed = leashedTo(player);
        if (leashed.isEmpty()) {
            return false;
        }
        int seated = 0;
        for (LivingEntity mob : leashed) {
            if (!Crew.hasSeat(rocket.getPassengers().size(), Crew.maxCrew())) {
                break;
            }
            dropLeash(mob);
            if (mob.startRiding(rocket)) {
                seated++;
            }
        }
        if (seated > 0) {
            player.sendOverlayMessage(Component.translatable("entity.nerospace.rocket.passengers_boarded", seated));
        } else {
            player.sendOverlayMessage(Component.translatable("entity.nerospace.rocket.passengers_full"));
        }
        return true;
    }

    /**
     * Moves every non-player passenger onto {@code arriving} in {@code destination}. Returns the uuids that
     * should be reseated for the descent. A mob that cannot cross dimensions is left unleashed at the origin.
     */
    public static List<UUID> rideAcross(RocketEntity from, RocketEntity arriving, ServerLevel destination,
            double x, double y, double z) {
        List<LivingEntity> mobs = new ArrayList<>();
        for (Entity passenger : List.copyOf(from.getPassengers())) {
            if (admitted(passenger) && passenger instanceof LivingEntity living) {
                mobs.add(living);
            }
        }
        List<UUID> ids = new ArrayList<>();
        float yaw = arriving.getYRot();
        for (LivingEntity mob : mobs) {
            mob.stopRiding();
            dropLeash(mob);
            Entity moved = cross(mob, destination, x, y, z, yaw);
            if (moved instanceof LivingEntity living && living.level() == destination) {
                living.startRiding(arriving);
                ids.add(living.getUUID());
            }
        }
        return List.copyOf(ids);
    }

    /** Releases descent mobs onto the ground beside the hull. */
    public static void release(ServerLevel level, RocketEntity rocket, List<UUID> ids) {
        for (UUID id : ids) {
            Entity entity = level.getEntity(id);
            if (!(entity instanceof LivingEntity living) || living.level() != level) {
                continue;
            }
            living.stopRiding();
            living.teleportTo(rocket.getX() + 1.0D, rocket.getY() + 1.0D, rocket.getZ());
        }
    }

    private static List<LivingEntity> leashedTo(ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(12.0D);
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, box,
                living -> living.isAlive() && living instanceof Leashable leash && leash.getLeashHolder() == player)) {
            found.add(entity);
        }
        return found;
    }

    private static void dropLeash(LivingEntity mob) {
        if (!(mob instanceof Leashable leash) || !leash.isLeashed()) {
            return;
        }
        // 26.2 made this a static <E extends Entity & Leashable> dropLeash(E, boolean, boolean).
        //? if >=26.2 {
        Leashable.dropLeash(leashed(mob), true, false);
        //?} else {
        /*leash.dropLeash(true, false);
        *///?}
    }

    @SuppressWarnings("unchecked")
    private static <E extends Entity & Leashable> E leashed(LivingEntity mob) {
        return (E) mob;
    }

    private static Entity cross(Entity entity, ServerLevel destination, double x, double y, double z, float yaw) {
        if (entity.level() == destination) {
            entity.teleportTo(x, y, z);
            return entity;
        }
        //? if >=1.21.2 {
        Entity moved = entity.teleport(new net.minecraft.world.level.portal.TeleportTransition(destination,
                new Vec3(x, y, z), Vec3.ZERO, yaw, entity.getXRot(),
                net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
        return moved == null ? entity : moved;
        //?} else {
        /*return null;
        *///?}
    }
}
