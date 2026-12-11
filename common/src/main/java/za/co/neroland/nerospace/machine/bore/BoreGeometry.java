package za.co.neroland.nerospace.machine.bore;

/**
 * The Tunnel Bore's pure rules: the tunnel face per tier, the length limits, where each cell of the tunnel lies
 * and what a block costs. No Minecraft classes, so it is unit-tested on a plain JVM.
 *
 * <p>The tunnel is a square face, {@link #faceSize} blocks wide and tall, centred on the bore's column, with its
 * bottom row level with the bore (the tunnel floor is the bore's floor). Slice 1 is the block in front of the bore.
 * Within a slice the cells are numbered from the top row down, left to right as seen from behind the bore looking
 * the way it faces.</p>
 */
public final class BoreGeometry {

    /** Lowest and highest value of the {@code tunnelBoreMaxLength} server setting. */
    public static final int CONFIG_MIN_LENGTH = 8;
    public static final int CONFIG_MAX_LENGTH = 128;
    /** Base FE per block, before the depth surcharge and the Efficiency modules. */
    public static final int BASE_ENERGY_PER_BLOCK = 40;

    private BoreGeometry() {
    }

    /** Tunnel face side in blocks: 3, 5 or 7 for tiers 1, 2 and 3. */
    public static int faceSize(int tierLevel) {
        return 2 * clampTier(tierLevel) + 1;
    }

    /** Cells in one slice of the tunnel. */
    public static int cellsPerSlice(int tierLevel) {
        int size = faceSize(tierLevel);
        return size * size;
    }

    /** The tier's own longest tunnel: 32, 64 or 128 blocks. */
    public static int tierMaxLength(int tierLevel) {
        return 16 << clampTier(tierLevel);
    }

    /** The tunnel length a bore digs: its tier's limit, cut to the server setting (itself clamped to 8..128). */
    public static int maxLength(int tierLevel, int configCap) {
        int cap = Math.max(CONFIG_MIN_LENGTH, Math.min(CONFIG_MAX_LENGTH, configCap));
        return Math.min(tierMaxLength(tierLevel), cap);
    }

    /**
     * FE to mine one block at {@code depth} (1 = the slice in front of the bore): {@code (40 + depth)} times the
     * Efficiency multiplier, at least 1.
     */
    public static int energyPerBlock(int depth, double energyMultiplier) {
        return Math.max(1, (int) Math.round((BASE_ENERGY_PER_BLOCK + Math.max(0, depth)) * energyMultiplier));
    }

    /**
     * The world cell of a tunnel cell.
     *
     * @param originX  the bore's x
     * @param originY  the bore's y (the tunnel floor)
     * @param originZ  the bore's z
     * @param stepX    the facing's x step (-1, 0 or 1)
     * @param stepZ    the facing's z step (-1, 0 or 1)
     * @param size     the face side ({@link #faceSize})
     * @param depth    the slice, 1 = in front of the bore
     * @param index    the cell in the slice, 0 = top left
     * @return {@code {x, y, z}}
     */
    public static int[] cell(int originX, int originY, int originZ, int stepX, int stepZ, int size, int depth,
            int index) {
        int row = index / size;
        int col = index % size;
        int lateral = col - size / 2;
        // Right-hand side when looking along (stepX, stepZ): north (0,-1) -> east (+1, 0).
        int rightX = -stepZ;
        int rightZ = stepX;
        int x = originX + stepX * depth + rightX * lateral;
        int y = originY + (size - 1 - row);
        int z = originZ + stepZ * depth + rightZ * lateral;
        return new int[] {x, y, z};
    }

    private static int clampTier(int tierLevel) {
        return Math.max(1, Math.min(3, tierLevel));
    }
}
