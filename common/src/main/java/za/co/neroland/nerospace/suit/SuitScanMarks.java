package za.co.neroland.nerospace.suit;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The nearest few ores a Survey Scanner pulse marks for its wearer. Pure: positions are packed block positions,
 * distances are squared. Held in memory only for the marking window and never saved or logged.
 */
public final class SuitScanMarks {

    /** How many ores one pulse marks. */
    public static final int MAX_MARKS = 24;
    /** How long the marks stay up (10 s). */
    public static final int MARK_TICKS = 200;
    /** How often the marks are re-drawn while they stay up. */
    public static final int REDRAW_TICKS = 10;

    private record Mark(long pos, long distance) {
    }

    private final int limit;
    // Max-heap on distance: the farthest kept mark is at the head and is the one replaced.
    private final PriorityQueue<Mark> heap = new PriorityQueue<>((a, b) -> Long.compare(b.distance, a.distance));

    public SuitScanMarks(int limit) {
        this.limit = Math.max(0, limit);
    }

    public void offer(long pos, long distanceSquared) {
        if (this.limit == 0) {
            return;
        }
        if (this.heap.size() < this.limit) {
            this.heap.add(new Mark(pos, distanceSquared));
        } else if (distanceSquared < this.heap.peek().distance) {
            this.heap.poll();
            this.heap.add(new Mark(pos, distanceSquared));
        }
    }

    /** The kept positions, nearest first. */
    public List<Long> nearestFirst() {
        List<Mark> marks = new ArrayList<>(this.heap);
        marks.sort((a, b) -> Long.compare(a.distance, b.distance));
        List<Long> out = new ArrayList<>(marks.size());
        for (Mark m : marks) {
            out.add(m.pos);
        }
        return out;
    }

    /** Whether marks placed at {@code placedAt} are still shown at {@code now}. */
    public static boolean live(long placedAt, long now) {
        return now >= placedAt && now - placedAt < MARK_TICKS;
    }

    /** Whether this tick re-draws the marks (the first tick and then every {@link #REDRAW_TICKS}). */
    public static boolean redraw(long placedAt, long now) {
        return live(placedAt, now) && (now - placedAt) % REDRAW_TICKS == 0;
    }

    /** The last ticks of the window, during which the client's outlines blink out. */
    public static final int FADE_TICKS = 40;

    /**
     * Client side: whether the outlines show at {@code age} ticks after the marks arrived. Steady until the last
     * {@link #FADE_TICKS}, then blinking faster (every 4 ticks, then every 2) until the window ends.
     */
    public static boolean outlineShown(long age) {
        if (age < 0 || age >= MARK_TICKS) {
            return false;
        }
        long left = MARK_TICKS - age;
        if (left > FADE_TICKS) {
            return true;
        }
        long period = left > FADE_TICKS / 2 ? 4 : 2;
        return (age / period) % 2 == 0;
    }

    /** Client side: whether marks that arrived {@code age} ticks ago are still kept. */
    public static boolean liveAge(long age) {
        return age >= 0 && age < MARK_TICKS;
    }
}
