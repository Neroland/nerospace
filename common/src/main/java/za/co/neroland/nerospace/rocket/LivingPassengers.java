package za.co.neroland.nerospace.rocket;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
//? if >=1.21 {
import net.minecraft.world.entity.Leashable;
//?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Living passengers other than players (villagers, sheep, any {@link LivingEntity}) ride in the spare crew seats.
 * A lead click on the hull seats every mob leashed to that player, up to the free seats; while no player is aboard
 * one seat stays free for a pilot. A sneaking click with no leashed mob unloads them beside the hull. They travel
 * with the rocket and step off beside the hull on touchdown. Cargo rockets never call this: their
 * {@code canAddPassenger} stays closed.
 *
 * <p>Cross-dimension transfer uses the vanilla {@code TeleportTransition} on 1.21.2 and later (the same call on
 * NeoForge, Forge and Fabric). Older lines have no positional entity teleport, so a mob that cannot cross is set
 * down on the pad it left instead of being dropped at the top of the climb.</p>
 */
public final class LivingPassengers {

    private LivingPassengers() {
    }

    /** A non-player living entity may take a seat. Players use the console. */
    public static boolean admitted(Entity passenger) {
        return passenger instanceof LivingEntity && !(passenger instanceof Player);
    }

    /**
     * Seats for living passengers beside {@code seated} riders, {@code players} of them players, under a cap of
     * {@code configured}. One seat stays free for a pilot while no player is aboard, so animals never lock the
     * rocket. Pure.
     */
    public static int freeSeats(int seated, int players, int configured) {
        int reserve = players == 0 ? 1 : 0;
        return Math.max(0, Crew.cap(configured) - seated - reserve);
    }

    /**
     * Seats mobs leashed to {@code player} into free seats, or, when the player is sneaking and leads nothing,
     * unloads the living passengers beside the hull. Returns true when the click was handled here (even if every
     * seat was already full) so the console stays closed.
     */
    public static boolean trySeat(RocketEntity rocket, ServerPlayer player) {
        if (rocket.isLaunching() || rocket.isDescending() || !rocket.hatchOpens()) {
            return false;
        }
        List<LivingEntity> leashed = leashedTo(player);
        if (leashed.isEmpty()) {
            if (player.isShiftKeyDown() && aboard(rocket) > 0) {
                int unloaded = setDown(rocket, besideHull(rocket));
                player.sendOverlayMessage(
                        Component.translatable("entity.nerospace.rocket.passengers_unloaded", unloaded));
                return true;
            }
            return false;
        }
        int seated = 0;
        for (LivingEntity mob : leashed) {
            if (freeSeats(rocket.getPassengers().size(), Crew.count(rocket), Crew.maxCrew()) <= 0) {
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
     * should be reseated for the descent. A mob that cannot cross dimensions is set down at {@code home} (the pad
     * it left, in the origin level) rather than at the top of the climb.
     */
    public static List<UUID> rideAcross(RocketEntity from, RocketEntity arriving, ServerLevel destination,
            double x, double y, double z, Vec3 home) {
        List<UUID> ids = new ArrayList<>();
        float yaw = arriving.getYRot();
        for (LivingEntity mob : living(from)) {
            mob.stopRiding();
            dropLeash(mob);
            Entity moved = cross(mob, destination, x, y, z, yaw);
            if (moved instanceof LivingEntity living && living.level() == destination) {
                living.startRiding(arriving);
                ids.add(living.getUUID());
            } else {
                place(mob, home);
            }
        }
        return List.copyOf(ids);
    }

    /**
     * Sets every living passenger down at {@code at} (same level as the rocket). Used when the hull is spent with no
     * pilot to carry them on, and for a sneaking unload. Returns how many stepped off.
     */
    public static int setDown(RocketEntity rocket, Vec3 at) {
        int n = 0;
        for (LivingEntity mob : living(rocket)) {
            mob.stopRiding();
            place(mob, at);
            n++;
        }
        return n;
    }

    /**
     * Releases descent mobs onto the ground beside the hull. Any other living passenger still seated (a rocket
     * reloaded mid-descent forgets its list) steps off too.
     */
    public static void release(ServerLevel level, RocketEntity rocket, List<UUID> ids) {
        Set<LivingEntity> out = new LinkedHashSet<>(living(rocket));
        for (UUID id : ids) {
            if (level.getEntity(id) instanceof LivingEntity living && living.level() == level
                    && living.getVehicle() == rocket) {
                out.add(living);
            }
        }
        Vec3 at = besideHull(rocket);
        for (LivingEntity living : out) {
            living.stopRiding();
            place(living, at);
        }
    }

    /** How many living (non-player) passengers ride {@code rocket}. */
    public static int aboard(Entity rocket) {
        return living(rocket).size();
    }

    private static List<LivingEntity> living(Entity rocket) {
        List<LivingEntity> mobs = new ArrayList<>();
        for (Entity passenger : List.copyOf(rocket.getPassengers())) {
            if (admitted(passenger) && passenger instanceof LivingEntity living) {
                mobs.add(living);
            }
        }
        return mobs;
    }

    private static Vec3 besideHull(Entity rocket) {
        return new Vec3(rocket.getX() + 1.0D, rocket.getY() + 1.0D, rocket.getZ());
    }

    private static void place(LivingEntity mob, Vec3 at) {
        mob.teleportTo(at.x, at.y, at.z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.resetFallDistance();
    }

    private static List<LivingEntity> leashedTo(ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(12.0D);
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, box,
                living -> living.isAlive() && leashHolder(living) == player)) {
            found.add(entity);
        }
        return found;
    }

    private static Entity leashHolder(LivingEntity mob) {
        //? if >=1.21 {
        return mob instanceof Leashable leash ? leash.getLeashHolder() : null;
        //?} else {
        /*return mob instanceof net.minecraft.world.entity.Mob leashed ? leashed.getLeashHolder() : null;
        *///?}
    }

    private static void dropLeash(LivingEntity mob) {
        // 1.21.11 replaced dropLeash(boolean, boolean) with removeLeash() (no item) and dropLeash() (drops the lead).
        // The two-boolean overload is private there. Before 1.21 the leash lived on Mob. The player already holds
        // the lead, so never drop another.
        //? if >=1.21.11 {
        if (mob instanceof Leashable leash && leash.isLeashed()) {
            leash.removeLeash();
        }
        //?} else if >=1.21 {
        /*if (mob instanceof Leashable leash && leash.isLeashed()) {
            leash.dropLeash(true, false);
        }
        *///?} else {
        /*if (mob instanceof net.minecraft.world.entity.Mob leashed && leashed.isLeashed()) {
            leashed.dropLeash(true, false);
        }
        *///?}
    }

    private static Entity cross(Entity entity, ServerLevel destination, double x, double y, double z, float yaw) {
        if (entity.level() == destination) {
            entity.teleportTo(x, y, z);
            return entity;
        }
        //? if >=1.21.2 {
        return entity.teleport(new net.minecraft.world.level.portal.TeleportTransition(destination,
                new Vec3(x, y, z), Vec3.ZERO, yaw, entity.getXRot(),
                net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
        //?} else {
        /*return null;
        *///?}
    }
}
