package za.co.neroland.nerospace.map;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import za.co.neroland.nerolandcore.map.MapRange;

/**
 * The oxygen range (Lifeline) maths, pure (2.12.0). How far an exposed player can still walk on the oxygen they
 * carry, where a map starts warning, and which places to top up are nearest. No player, level or position is held
 * here: the provider passes numbers in and gets numbers out.
 *
 * <p><b>Walking speed.</b> {@link #WALK_BLOCKS_PER_SECOND} is vanilla's plain walking speed on flat ground, about
 * 4.317 blocks a second (no sprint, no effects, no gravity bonus). A sprinting or low-gravity player covers more
 * ground, a climbing one less: the range is a guide, not a promise, and the warning keeps a margin.</p>
 */
public final class OxygenReach {

    /** Vanilla walking speed on flat ground, in blocks per second. */
    public static final double WALK_BLOCKS_PER_SECOND = 4.317D;
    /** Game ticks per second. */
    static final int TICKS_PER_SECOND = 20;
    /** Most safe points one range lists (Core allows more; four keeps the ring readable). */
    public static final int MAX_SAFE_POINTS = 4;

    private OxygenReach() {
    }

    /**
     * Blocks a player can still walk on {@code oxygen}, losing {@code drainPerCheck} every
     * {@code checkIntervalTicks}. Zero when there is no oxygen; never negative. Not clamped to Core's
     * {@link MapRange#MAX_REACH} (the range record clamps).
     */
    public static int reachBlocks(int oxygen, int drainPerCheck, int checkIntervalTicks) {
        if (oxygen <= 0 || checkIntervalTicks <= 0) {
            return 0;
        }
        long ticks = (long) oxygen * checkIntervalTicks / Math.max(1, drainPerCheck);
        double blocks = ticks * WALK_BLOCKS_PER_SECOND / TICKS_PER_SECOND;
        return (int) Math.min(Integer.MAX_VALUE, Math.floor(blocks));
    }

    /**
     * The remaining walk at which a map warns: the reach of a tank at {@code lowPercent} of {@code max}, the
     * level at which the mod's own "oxygen low" cue shows.
     */
    public static int warnBlocks(int max, int lowPercent, int drainPerCheck, int checkIntervalTicks) {
        int low = (int) ((long) Math.max(0, max) * Math.max(0, lowPercent) / 100L);
        return reachBlocks(low, drainPerCheck, checkIntervalTicks);
    }

    /**
     * The {@code limit} candidates nearest {@code (x, z)}, nearest first; ties by x then z so the order is stable.
     * Repeats are dropped. The candidates must already be ones the viewer may see.
     */
    public static List<MapRange.SafePoint> nearest(int x, int z, List<MapRange.SafePoint> candidates, int limit) {
        List<MapRange.SafePoint> unique = new ArrayList<>();
        for (MapRange.SafePoint point : candidates) {
            if (point != null && !unique.contains(point)) {
                unique.add(point);
            }
        }
        unique.sort(Comparator.<MapRange.SafePoint>comparingLong(p -> distanceSquared(x, z, p))
                .thenComparingInt(MapRange.SafePoint::x)
                .thenComparingInt(MapRange.SafePoint::z));
        return List.copyOf(unique.subList(0, Math.min(Math.max(0, limit), unique.size())));
    }

    static long distanceSquared(int x, int z, MapRange.SafePoint p) {
        long dx = (long) p.x() - x;
        long dz = (long) p.z() - z;
        return dx * dx + dz * dz;
    }
}
