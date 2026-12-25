package za.co.neroland.nerospace.world.planet.belt;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.registry.ModEntities;
import za.co.neroland.nerospace.world.planet.WeatherEffects;
import za.co.neroland.nerospace.world.planet.WeatherEvent;
import za.co.neroland.nerospace.world.planet.WeatherMachine;

/**
 * Keeps the space around each player in the Asteroid Belt scattered with {@link DrifterEntity drifters}: once a second
 * a few come in from out of sight, on a line that passes near the player, and those far from everybody go. During a
 * debris stream they come fast and all from one side. Loaded chunks only; nothing is stored about anyone.
 */
public final class BeltDrift {

    private static final int INTERVAL = 20;
    /** How far to the side of the player a drifter's line may pass. */
    private static final double MISS = 12.0D;
    private static final int STREAM_PER_SECOND = 2;

    private BeltDrift() {
    }

    public static void init() {
        WeatherEffects.Registry.register(WeatherEvent.DEBRIS_STREAM, new WeatherEffects() {
            @Override
            public void onSecond(ServerLevel level, WeatherMachine weather) {
                stream(level, weather.seed);
            }
        });
    }

    public static void tick(MinecraftServer server) {
        ServerLevel belt = server.getLevel(ModDimensions.ASTEROID_BELT_LEVEL);
        if (belt == null || belt.getGameTime() % INTERVAL != 0L) {
            return;
        }
        List<? extends DrifterEntity> all = drifters(belt);
        List<ServerPlayer> players = belt.players();
        int count = all.size();
        for (DrifterEntity rock : all) {
            if (players.stream().noneMatch(p -> p.distanceToSqr(rock)
                    < DrifterRules.REMOVE_DISTANCE * DrifterRules.REMOVE_DISTANCE)) {
                rock.discard();
                count--;
            }
        }
        RandomSource random = belt.getRandom();
        for (ServerPlayer player : players) {
            // On average one every three seconds, so a mined-out sky fills up again slowly.
            if (!player.isSpectator() && random.nextInt(3) == 0 && DrifterRules.maySpawn(near(belt, player), count)
                    && spawn(belt, player, heading(random), DrifterRules.DRIFT_SPEED, false)) {
                count++;
            }
        }
    }

    private static void stream(ServerLevel belt, long seed) {
        if (!BeltSun.isBelt(belt.dimension())) {
            return;
        }
        // The whole stream comes from one side, fixed for as long as it lasts.
        double angle = Math.floorMod(seed, 360L) * Math.PI / 180.0D;
        Vec3 heading = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
        int count = drifters(belt).size();
        for (ServerPlayer player : belt.players()) {
            for (int i = 0; i < STREAM_PER_SECOND && !player.isSpectator(); i++) {
                if (DrifterRules.maySpawn(near(belt, player), count)
                        && spawn(belt, player, heading, DrifterRules.STREAM_SPEED, true)) {
                    count++;
                }
            }
        }
    }

    private static List<? extends DrifterEntity> drifters(ServerLevel level) {
        return level.getEntities(ModEntities.DRIFTER.get(), rock -> !rock.still());
    }

    private static int near(ServerLevel level, ServerPlayer player) {
        return level.getEntitiesOfClass(DrifterEntity.class,
                player.getBoundingBox().inflate(DrifterRules.REMOVE_DISTANCE), rock -> !rock.still()).size();
    }

    private static Vec3 heading(RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double pitch = (random.nextDouble() - 0.5D) * 0.6D;
        return new Vec3(Math.cos(angle) * Math.cos(pitch), Math.sin(pitch), Math.sin(angle) * Math.cos(pitch));
    }

    /** One drifter that comes in along {@code heading}, if its starting place is loaded and clear. */
    private static boolean spawn(ServerLevel level, ServerPlayer player, Vec3 heading, double speed, boolean fast) {
        RandomSource random = level.getRandom();
        double distance = DrifterRules.SPAWN_MIN
                + random.nextDouble() * (DrifterRules.SPAWN_MAX - DrifterRules.SPAWN_MIN);
        // A point beside the player, moved back along the heading.
        Vec3 aim = player.getEyePosition().add((random.nextDouble() - 0.5D) * 2.0D * MISS,
                (random.nextDouble() - 0.5D) * MISS, (random.nextDouble() - 0.5D) * 2.0D * MISS);
        Vec3 from = aim.subtract(heading.scale(distance));
        BlockPos at = BlockPos.containing(from);
        if (!level.hasChunk(at.getX() >> 4, at.getZ() >> 4) || at.getY() < level.getMinY() + 4
                || at.getY() > level.getMaxY() - 4
                || !level.noCollision(new AABB(from, from).inflate(1.2D))) {
            return false;
        }
        DrifterEntity.spawn(level, from, heading.scale(speed), DrifterRules.kind(random.nextInt(100)), fast);
        return true;
    }
}
