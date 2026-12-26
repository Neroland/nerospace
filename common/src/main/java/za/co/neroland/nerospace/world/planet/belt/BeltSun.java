package za.co.neroland.nerospace.world.planet.belt;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.registry.ModTags;

/**
 * The belt's fixed sun and the shadow it throws. One short ray from the head toward the sun decides whether a spot is
 * shaded; a shaded spot has radiation 1 (harmless) instead of the belt's 2. Works on either side, reads only loaded
 * chunks and stores nothing.
 */
public final class BeltSun {

    /** Where the sun hangs, as the sky file's {@code fixedAngle}: due east, a third of the way up. */
    public static final float YAW = 270.0F;
    public static final float PITCH = 35.0F;
    /** How far toward the sun a rock still shades you. */
    public static final int REACH = 16;
    /** Radiation behind a rock. */
    public static final int SHADED_RADIATION = 1;

    private static final double DX = -Math.sin(Math.toRadians(YAW)) * Math.cos(Math.toRadians(PITCH));
    private static final double DY = Math.sin(Math.toRadians(PITCH));
    private static final double DZ = Math.cos(Math.toRadians(YAW)) * Math.cos(Math.toRadians(PITCH));

    /** Whether a cell stops the sun. */
    @FunctionalInterface
    public interface Blocker {
        boolean blocks(int x, int y, int z);
    }

    private BeltSun() {
    }

    public static boolean isBelt(ResourceKey<Level> dimension) {
        return ModDimensions.ASTEROID_BELT_LEVEL.equals(dimension);
    }

    /** Whether {@code feet} (a player's block position) lies in the shadow of a solid block or a radiation shade. */
    public static boolean shaded(Level level, BlockPos feet) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        return shaded(feet.getX() + 0.5D, feet.getY() + 1.5D, feet.getZ() + 0.5D, (x, y, z) -> {
            cursor.set(x, y, z);
            if (!level.hasChunkAt(cursor)) {
                return false;
            }
            BlockState state = level.getBlockState(cursor);
            return !state.isAir() && (state.canOcclude() || state.is(ModTags.Blocks.RADIATION_SHADE));
        });
    }

    /** The ray itself, cell by cell (a voxel walk, so no block is skipped at a corner). */
    static boolean shaded(double x, double y, double z, Blocker blocker) {
        int cx = Mth.floor(x);
        int cy = Mth.floor(y);
        int cz = Mth.floor(z);
        int sx = DX > 0 ? 1 : -1;
        int sy = DY > 0 ? 1 : -1;
        int sz = DZ > 0 ? 1 : -1;
        double tx = first(x, cx, DX);
        double ty = first(y, cy, DY);
        double tz = first(z, cz, DZ);
        double stepX = step(DX);
        double stepY = step(DY);
        double stepZ = step(DZ);
        while (true) {
            double t;
            if (tx <= ty && tx <= tz) {
                t = tx;
                cx += sx;
                tx += stepX;
            } else if (ty <= tz) {
                t = ty;
                cy += sy;
                ty += stepY;
            } else {
                t = tz;
                cz += sz;
                tz += stepZ;
            }
            if (t > REACH) {
                return false;
            }
            if (blocker.blocks(cx, cy, cz)) {
                return true;
            }
        }
    }

    private static double first(double from, int cell, double d) {
        if (Math.abs(d) < 1.0E-6D) {
            return Double.MAX_VALUE;
        }
        return d > 0 ? (cell + 1 - from) / d : (cell - from) / d;
    }

    private static double step(double d) {
        return Math.abs(d) < 1.0E-6D ? Double.MAX_VALUE : 1.0D / Math.abs(d);
    }
}
