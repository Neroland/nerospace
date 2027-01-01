package za.co.neroland.nerospace.pipe;

/**
 * How a pipe network spreads what it holds over its pipes: evenly, but never more than a pipe can hold. A pipe with
 * Capacity Upgrades takes what its plain neighbours have no room for, so nothing is lost. Pure.
 */
public final class PipeShares {

    private PipeShares() {
    }

    /** Splits {@code total} over pipes of these capacities. The shares add up to {@code total} if it fits at all. */
    public static int[] split(long total, long[] capacities) {
        int[] shares = new int[capacities.length];
        long left = total;
        int open = capacities.length;
        while (left > 0 && open > 0) {
            long each = left / open;
            long extra = left % open;
            open = 0;
            for (int i = 0; i < shares.length; i++) {
                long room = capacities[i] - shares[i];
                if (room <= 0) {
                    continue;
                }
                long give = Math.min(room, each + (extra > 0 ? 1 : 0));
                extra = Math.max(0, extra - 1);
                shares[i] += (int) give;
                left -= give;
                if (give < room) {
                    open++;
                }
            }
        }
        return shares;
    }
}
