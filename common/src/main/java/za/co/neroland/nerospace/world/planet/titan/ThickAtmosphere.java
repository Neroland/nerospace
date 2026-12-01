package za.co.neroland.nerospace.world.planet.titan;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.suit.MovementAllowance;
import za.co.neroland.nerospace.suit.SuitFlight;
import za.co.neroland.nerospace.suit.SuitFlightMath;
import za.co.neroland.nerospace.world.gravity.GravityScanRules;

/**
 * Server side of Titan's thick air ({@link ThickAtmosphereRules}), run every tick from {@code GravityManager.tick}
 * after the gravity correction. Inside the columns that still entity-tick around each player it caps the fall speed of
 * mobs and loose entities (the server moves those) and caps the fall distance of every falling entity, players
 * included, so the landing damage matches the terminal speed. A player's own motion is capped on the client
 * ({@code ThickAtmosphereClient}). Reads only loaded entities; stores nothing.
 */
public final class ThickAtmosphere {

    private ThickAtmosphere() {
    }

    /** Whether this level has thick air (Titan only). */
    public static boolean thick(ServerLevel level) {
        return ModDimensions.TITAN_LEVEL.equals(level.dimension());
    }

    public static void tick(ServerLevel level) {
        if (!thick(level) || level.players().isEmpty()) {
            return;
        }
        int reach = GravityScanRules.horizontalReach(level.getServer().getPlayerList().getSimulationDistance());
        IntOpenHashSet seen = new IntOpenHashSet();
        int minY = level.getMinY();
        int maxY = level.getMaxY();
        for (ServerPlayer player : level.players()) {
            AABB box = new AABB(player.getX() - reach, minY, player.getZ() - reach,
                    player.getX() + reach, maxY, player.getZ() + reach);
            for (Entity entity : level.getEntities(EntityTypeTest.forClass(Entity.class), box,
                    e -> !e.onGround() && !e.isNoGravity())) {
                if (seen.add(entity.getId())) {
                    apply(entity);
                }
            }
        }
    }

    private static void apply(Entity entity) {
        if (!ThickAtmosphereRules.applies(entity.onGround(), inFluid(entity), entity.isNoGravity(), flying(entity),
                gliding(entity), climbing(entity), suitMoving(entity))) {
            return;
        }
        if (!(entity instanceof Player)) {
            Vec3 v = entity.getDeltaMovement();
            double vy = ThickAtmosphereRules.cappedVy(v.y, TitanNumbers.TERMINAL_VELOCITY);
            if (vy != v.y) {
                entity.setDeltaMovement(v.x, vy, v.z);
            }
        }
        if (entity.fallDistance > TitanNumbers.MAX_FALL_DISTANCE) {
            entity.fallDistance = (float) ThickAtmosphereRules.cappedFall(entity.fallDistance,
                    TitanNumbers.MAX_FALL_DISTANCE);
        }
    }

    static boolean inFluid(Entity entity) {
        return entity.isInWater() || entity.isInLava()
                || !entity.level().getFluidState(entity.blockPosition()).isEmpty();
    }

    private static boolean flying(Entity entity) {
        return entity instanceof Player p && p.getAbilities().flying;
    }

    private static boolean gliding(Entity entity) {
        return entity instanceof LivingEntity l && l.isFallFlying();
    }

    private static boolean climbing(Entity entity) {
        return entity instanceof LivingEntity l && l.onClimbable();
    }

    /** The suit owns the player's motion: its movement allowance is active, or its flight state is not grounded. */
    private static boolean suitMoving(Entity entity) {
        if (!(entity instanceof ServerPlayer player)) {
            return false;
        }
        if (MovementAllowance.active(player)) {
            return true;
        }
        SuitFlight.Live live = SuitFlight.live(player);
        return live != null && live.mode != SuitFlightMath.Mode.GROUNDED;
    }
}
