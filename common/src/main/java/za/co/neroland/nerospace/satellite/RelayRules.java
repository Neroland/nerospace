package za.co.neroland.nerospace.satellite;

import java.util.ArrayList;
import java.util.List;

/**
 * How a relay satellite shares energy out. Pure; no Minecraft types. Energy is never created: what arrives is what was
 * sent less the loss, rounded down, and a link that would deliver nothing sends nothing.
 */
public final class RelayRules {

    public static final int MAX_LOSS_PERCENT = 75;
    /** The loss of a pair of dishes that cannot reach each other. */
    public static final int OUT_OF_RANGE = -1;

    /** Energy taken from uplink {@code from} and given to receiver {@code to}. */
    public record Transfer(int from, int to, long sent, long received) {
    }

    private RelayRules() {
    }

    /** The loss between two dishes, or {@link #OUT_OF_RANGE}. */
    public static int lossPercent(double distance, int range, int basePercent, int percentPer100Blocks) {
        if (distance > range) {
            return OUT_OF_RANGE;
        }
        long loss = basePercent + (long) (distance / 100.0D) * percentPer100Blocks;
        return (int) Math.max(0L, Math.min(MAX_LOSS_PERCENT, loss));
    }

    public static long received(long sent, int lossPercent) {
        return sent <= 0 || lossPercent < 0 ? 0L : sent * (100 - lossPercent) / 100L;
    }

    /** The least energy that must be sent for {@code wanted} to arrive. */
    public static long needed(long wanted, int lossPercent) {
        int kept = 100 - lossPercent;
        return wanted <= 0 ? 0L : (wanted * 100L + kept - 1) / kept;
    }

    /**
     * Splits one tick's energy.
     *
     * @param available what each uplink holds
     * @param room      what each receiver can still take
     * @param loss      {@code loss[uplink][receiver]} in percent, or {@link #OUT_OF_RANGE}
     * @param cap       the most energy that may be sent in all
     * @param turn      any number that changes every tick: the receiver that goes first moves on with it
     */
    public static List<Transfer> share(long[] available, long[] room, int[][] loss, long cap, long turn) {
        long[] left = available.clone();
        long[] space = room.clone();
        long budget = Math.max(0L, cap);
        List<Transfer> out = new ArrayList<>();
        // Two rounds: an even share for everybody, then whatever a full or far receiver left over.
        for (int round = 0; round < 2 && budget > 0; round++) {
            int waiting = 0;
            for (int r = 0; r < space.length; r++) {
                waiting += reachable(left, space, loss, r) ? 1 : 0;
            }
            for (int k = 0; k < space.length && waiting > 0 && budget > 0; k++) {
                int r = (int) Math.floorMod(k + turn, (long) space.length);
                if (!reachable(left, space, loss, r)) {
                    continue;
                }
                long share = round == 0 ? Math.max(1L, Math.min(budget, total(left)) / waiting) : budget;
                waiting--;
                budget -= feed(left, space, loss, r, Math.min(share, budget), out);
            }
        }
        return out;
    }

    /** Feeds one receiver from its best uplinks first; returns what was sent. */
    private static long feed(long[] left, long[] space, int[][] loss, int receiver, long share, List<Transfer> out) {
        long sentInAll = 0L;
        boolean[] tried = new boolean[left.length];
        while (sentInAll < share && space[receiver] > 0) {
            int best = -1;
            for (int u = 0; u < left.length; u++) {
                if (!tried[u] && left[u] > 0 && loss[u][receiver] >= 0
                        && (best < 0 || loss[u][receiver] < loss[best][receiver])) {
                    best = u;
                }
            }
            if (best < 0) {
                break;
            }
            tried[best] = true;
            int percent = loss[best][receiver];
            long sent = Math.min(Math.min(share - sentInAll, left[best]), needed(space[receiver], percent));
            long arrives = Math.min(space[receiver], received(sent, percent));
            if (arrives <= 0) {
                continue;
            }
            left[best] -= sent;
            space[receiver] -= arrives;
            sentInAll += sent;
            out.add(new Transfer(best, receiver, sent, arrives));
        }
        return sentInAll;
    }

    private static boolean reachable(long[] left, long[] space, int[][] loss, int receiver) {
        if (space[receiver] <= 0) {
            return false;
        }
        for (int u = 0; u < left.length; u++) {
            if (left[u] > 0 && loss[u][receiver] >= 0) {
                return true;
            }
        }
        return false;
    }

    private static long total(long[] values) {
        long sum = 0L;
        for (long value : values) {
            sum += Math.max(0L, value);
        }
        return sum;
    }
}
