package za.co.neroland.nerospace.rocket;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Geometry helpers for the launch-pad multiblock. A "launch pad" in survival is not a single block:
 * any horizontally-connected cluster of {@link RocketLaunchPadBlock} blocks (sharing one Y level)
 * forms the pad footprint a rocket is fuelled on. A complete {@code 3x3} square is the canonical pad,
 * recognised so adjacent machinery can reward it; a {@code 5x5} with a Launch Gantry on its ring is
 * the Heavy Launch Complex. The same with a {@code 7x7} is the Grand Launch Complex: an optional bigger pad that
 * launches nothing more, but fuels faster.
 *
 * <p>This class is pure geometry: it never mutates the world, so it is safe to call from a tick.</p>
 */
public final class LaunchPadMultiblock {

    /** Cap on the flood fill so a pathological field of pads can't stall a tick (≥ a sloppy 7x7 field). */
    private static final int MAX_PADS = 64;
    /** How far above the pad surface a rocket's feet may be and still count as "on the pad". */
    private static final double SCAN_HEIGHT = 8.0D;

    /** Pads along one side of the Grand Launch Complex. */
    public static final int GRAND_SIZE = 7;
    private static final Predicate<BlockState> IS_GANTRY = state -> state.getBlock() instanceof LaunchGantryBlock;

    private LaunchPadMultiblock() {
    }

    /** @return the first horizontally-adjacent launch-pad position to {@code origin}, or {@code null}. */
    @Nullable
    public static BlockPos adjacentPad(Level level, BlockPos origin) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos candidate = origin.relative(dir);
            if (isPad(level, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * Flood-fills the horizontally-connected pad cluster containing {@code start} (same Y level),
     * capped at {@link #MAX_PADS}. Returns an empty set if {@code start} is not a pad.
     */
    public static Set<BlockPos> connectedPads(Level level, BlockPos start) {
        Set<BlockPos> found = new HashSet<>();
        if (!isPad(level, start)) {
            return found;
        }
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start.immutable());
        found.add(start.immutable());
        while (!queue.isEmpty() && found.size() < MAX_PADS) {
            BlockPos pos = queue.poll();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(dir);
                if (!found.contains(next) && isPad(level, next)) {
                    BlockPos immutable = next.immutable();
                    found.add(immutable);
                    queue.add(immutable);
                }
            }
        }
        return found;
    }

    /** Whether {@code pads} contains a complete aligned 3x3 square (the canonical full pad). */
    public static boolean isFullThreeByThree(Set<BlockPos> pads) {
        return fullSquareCorner(pads, 3) != null;
    }

    // --- Pad tier --------------------------------------------------------------

    /**
     * The pad tier a cluster provides at its best (cluster-wide); used at deploy time. The
     * progression escalates the footprint each tier:
     * <ul>
     *   <li><b>Tier 1</b> — any single Launch Pad block.</li>
     *   <li><b>Tier 2</b> — a complete 3x3 pad.</li>
     *   <li><b>Tier 3</b> — a 3x3 pad ringed with Station Wall (5x5 outline).</li>
     *   <li><b>Tier 4</b> — a 5x5 Heavy Launch Complex (a Launch Gantry on the ring).</li>
     * </ul>
     * A higher pad always satisfies a lower-tier rocket: launch/deploy is gated on
     * {@code padTier >= rocketTier.level()}.
     *
     * @return the best tier 1..4 the cluster forms, or 0 if {@code pads} is empty.
     */
    public static int padTier(Level level, Set<BlockPos> pads) {
        return tierOf(level::getBlockState, pads);
    }

    /**
     * The tier {@code pads} formed before the block at {@code placed} went down: the same check as
     * {@link #padTier}, with that position read as air and dropped from the cluster. A placement that
     * makes {@link #padTier} exceed this is the one that completed a new tier.
     */
    public static int padTierWithout(Level level, Set<BlockPos> pads, BlockPos placed) {
        Set<BlockPos> rest = new HashSet<>(pads);
        rest.remove(placed);
        BlockState air = Blocks.AIR.defaultBlockState();
        return tierOf(pos -> pos.equals(placed) ? air : level.getBlockState(pos), rest);
    }

    /** {@link #padTier} against any block-state lookup. */
    private static int tierOf(Function<BlockPos, BlockState> states, Set<BlockPos> pads) {
        if (pads.isEmpty()) {
            return 0;
        }
        if (hasGantrySquare(states, pads, 5, null)) {
            return 4;
        }
        for (BlockPos corner : pads) {
            if (isThreeByThreeFrom(pads, corner) && wallRingAt(states, corner)) {
                return 3;
            }
        }
        if (isFullThreeByThree(pads)) {
            return 2;
        }
        return 1;
    }

    /** {@link #padTier} but the qualifying formation must CONTAIN {@code pos} (launch gating). */
    public static int padTierContaining(Level level, Set<BlockPos> pads, BlockPos pos) {
        if (pads.isEmpty()) {
            return 0;
        }
        if (isHeavyComplexContaining(level, pads, pos)) {
            return 4;
        }
        if (hasStationWallRingAround(level, pads, pos)) {
            return 3;
        }
        if (fullSquareCornerContaining(pads, 3, pos) != null) {
            return 2;
        }
        return pads.contains(pos) ? 1 : 0;
    }

    /** The min-corner of the first complete aligned {@code size x size} square in {@code pads}, or {@code null}. */
    @Nullable
    public static BlockPos fullSquareCorner(Set<BlockPos> pads, int size) {
        if (pads.size() < size * size) {
            return null;
        }
        for (BlockPos corner : pads) {
            if (isSquareFrom(pads, corner, size)) {
                return corner;
            }
        }
        return null;
    }

    /**
     * Like {@link #fullSquareCorner(Set, int)} but the square must CONTAIN {@code pos} (XZ) — used by
     * launch gating so a rocket is grounded when the square it actually stands on degrades.
     */
    @Nullable
    public static BlockPos fullSquareCornerContaining(Set<BlockPos> pads, int size, BlockPos pos) {
        if (pads.size() < size * size) {
            return null;
        }
        for (BlockPos corner : pads) {
            if (pos.getX() >= corner.getX() && pos.getX() < corner.getX() + size
                    && pos.getZ() >= corner.getZ() && pos.getZ() < corner.getZ() + size
                    && isSquareFrom(pads, corner, size)) {
                return corner;
            }
        }
        return null;
    }

    /** Whether the {@code size x size} square with min-corner {@code corner} is contained in {@code pads}. */
    private static boolean isSquareFrom(Set<BlockPos> pads, BlockPos corner, int size) {
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                if (!pads.contains(new BlockPos(corner.getX() + dx, corner.getY(), corner.getZ() + dz))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isThreeByThreeFrom(Set<BlockPos> pads, BlockPos corner) {
        return isSquareFrom(pads, corner, 3);
    }

    // --- Heavy Launch Complex ------------------------------------------------

    /**
     * The Heavy Launch Complex: a complete aligned 5x5 pad with at least one Launch Gantry module on
     * its border ring at pad level. A Heavy complex deploys/launches Tier 3 without the Station-Wall ring.
     */
    public static boolean isHeavyComplex(Level level, Set<BlockPos> pads) {
        return hasGantrySquare(level::getBlockState, pads, 5, null);
    }

    /** {@link #isHeavyComplex} where the 5x5 must contain {@code pos} (launch gating). */
    public static boolean isHeavyComplexContaining(Level level, Set<BlockPos> pads, BlockPos pos) {
        return hasGantrySquare(level::getBlockState, pads, 5, pos);
    }

    /**
     * The Grand Launch Complex: a complete aligned 7x7 pad with a Launch Gantry on its border ring. It is a Heavy
     * Launch Complex too (every ring cell of the 7x7 lies on the ring of a 5x5 inside it), so it launches every tier;
     * all it adds is faster fuelling.
     */
    public static boolean isGrandComplex(Level level, Set<BlockPos> pads) {
        return hasGantrySquare(level::getBlockState, pads, GRAND_SIZE, null);
    }

    /** {@link #isGrandComplex} where the 7x7 must contain {@code pos}. */
    public static boolean isGrandComplexContaining(Level level, Set<BlockPos> pads, BlockPos pos) {
        return hasGantrySquare(level::getBlockState, pads, GRAND_SIZE, pos);
    }

    /**
     * Whether any complete {@code size x size} square in {@code pads} (containing {@code pos}, unless it is null) has a
     * Launch Gantry on its border ring. Every square is tried: a bigger pad holds several, and the gantry touches
     * only some of them.
     */
    static boolean hasGantrySquare(Function<BlockPos, BlockState> states, Set<BlockPos> pads, int size,
            @Nullable BlockPos pos) {
        if (pads.size() < size * size) {
            return false;
        }
        for (BlockPos corner : pads) {
            boolean inReach = pos == null || (pos.getX() >= corner.getX() && pos.getX() < corner.getX() + size
                    && pos.getZ() >= corner.getZ() && pos.getZ() < corner.getZ() + size);
            if (inReach && isSquareFrom(pads, corner, size) && ringHas(states, corner, size, IS_GANTRY)) {
                return true;
            }
        }
        return false;
    }

    /** {@link #hasStationWallRing} where the ringed 3x3 must contain {@code pos} (launch gating). */
    public static boolean hasStationWallRingAround(Level level, Set<BlockPos> pads, BlockPos pos) {
        for (BlockPos corner : pads) {
            if (pos.getX() >= corner.getX() && pos.getX() < corner.getX() + 3
                    && pos.getZ() >= corner.getZ() && pos.getZ() < corner.getZ() + 3
                    && isThreeByThreeFrom(pads, corner) && hasRingAt(level, corner)) {
                return true;
            }
        }
        return false;
    }

    /** Whether any cell of the border ring around the {@code size} square matches {@code predicate}. */
    public static boolean borderRingHas(Level level, BlockPos corner, int size, Predicate<BlockState> predicate) {
        return ringHas(level::getBlockState, corner, size, predicate);
    }

    private static boolean ringHas(Function<BlockPos, BlockState> states, BlockPos corner, int size,
            Predicate<BlockState> predicate) {
        for (int dx = -1; dx <= size; dx++) {
            for (int dz = -1; dz <= size; dz++) {
                if (dx != -1 && dx != size && dz != -1 && dz != size) {
                    continue; // interior — the pad itself
                }
                BlockPos pos = new BlockPos(corner.getX() + dx, corner.getY(), corner.getZ() + dz);
                if (predicate.test(states.apply(pos))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Tier 3 gating: whether some complete 3x3 in {@code pads} is ringed with Station Wall. */
    public static boolean hasStationWallRing(Level level, Set<BlockPos> pads) {
        for (BlockPos corner : pads) {
            if (isThreeByThreeFrom(pads, corner) && hasRingAt(level, corner)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the 5x5 border around the 3x3 with min-corner {@code corner} is all Station Wall. */
    private static boolean hasRingAt(Level level, BlockPos corner) {
        return wallRingAt(level::getBlockState, corner);
    }

    private static boolean wallRingAt(Function<BlockPos, BlockState> states, BlockPos corner) {
        for (int dx = -1; dx <= 3; dx++) {
            for (int dz = -1; dz <= 3; dz++) {
                if (dx != -1 && dx != 3 && dz != -1 && dz != 3) {
                    continue; // interior — the pad itself
                }
                BlockPos pos = new BlockPos(corner.getX() + dx, corner.getY(), corner.getZ() + dz);
                if (!states.apply(pos).is(za.co.neroland.nerospace.registry.ModBlocks.STATION_WALL.get())) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The non-launching rocket docked on the pad cluster containing {@code padPos}, or {@code null}. */
    @Nullable
    public static RocketEntity dockedRocket(Level level, BlockPos padPos) {
        return rocketAbove(level, connectedPads(level, padPos));
    }

    /** The first {@link RocketEntity} standing on top of any pad in {@code pads}, or {@code null}. */
    @Nullable
    public static RocketEntity rocketAbove(Level level, Set<BlockPos> pads) {
        if (pads.isEmpty()) {
            return null;
        }
        List<RocketEntity> rockets = level.getEntitiesOfClass(RocketEntity.class, scanBox(pads));
        for (RocketEntity rocket : rockets) {
            if (!rocket.isLaunching()) {
                return rocket;
            }
        }
        return null;
    }

    /** The space above a non-empty pad cluster that {@link #rocketAbove} scans for a standing rocket. */
    public static AABB scanBox(Set<BlockPos> pads) {
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        int padY = pads.iterator().next().getY();
        for (BlockPos pad : pads) {
            minX = Math.min(minX, pad.getX());
            minZ = Math.min(minZ, pad.getZ());
            maxX = Math.max(maxX, pad.getX());
            maxZ = Math.max(maxZ, pad.getZ());
        }
        return new AABB(minX, padY + 0.1D, minZ, maxX + 1.0D, padY + 1.0D + SCAN_HEIGHT, maxZ + 1.0D);
    }

    private static boolean isPad(Level level, BlockPos pos) {
        if (!level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            return false; // a pad cluster never loads the chunk next door
        }
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof RocketLaunchPadBlock;
    }
}
