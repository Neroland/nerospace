package za.co.neroland.nerospace.satellite;

/**
 * The order in which a survey satellite looks at its square of chunks. The cursor counts chunks: the first pass reads
 * every loaded chunk again, ring by ring from the middle; later passes only fill in chunks that were not loaded.
 * Pure; no Minecraft types.
 */
public final class SurveyRules {

    /** Chunk coordinates stay inside Minecraft's largest world border. */
    public static final int MAX_CHUNK = 1_874_999;
    /** Chunks looked at (not read) in one step, so a far away survey costs next to nothing. */
    public static final int MAX_LOOKS = 64;

    private SurveyRules() {
    }

    public static int clampChunk(int chunk) {
        return Math.max(-MAX_CHUNK, Math.min(MAX_CHUNK, chunk));
    }

    public static int side(int radius) {
        return radius * 2 + 1;
    }

    /** Chunks in the whole square. */
    public static int area(int radius) {
        return side(radius) * side(radius);
    }

    /** Whether the cursor is still on its first pass, which reads chunks again even when they are known. */
    public static boolean firstPass(int cursor, int radius) {
        return cursor < area(radius);
    }

    /** The cursor after one more chunk; it stays in the second pass for ever instead of growing without end. */
    public static int advance(int cursor, int radius) {
        int area = area(radius);
        int next = Math.max(0, cursor) + 1;
        return next >= area * 2 ? area : next;
    }

    /** The {@code index}th chunk offset, spiralling out from the middle: {@code {dx, dz}}. */
    public static int[] offset(int index) {
        if (index <= 0) {
            return new int[] {0, 0};
        }
        int ring = (int) Math.ceil((Math.sqrt(index + 1.0D) - 1.0D) / 2.0D);
        int start = (2 * ring - 1) * (2 * ring - 1);
        int along = index - start;
        int edge = ring * 2;
        int step = along % edge;
        return switch (along / edge) {
            case 0 -> new int[] {-ring + step, -ring};
            case 1 -> new int[] {ring, -ring + step};
            case 2 -> new int[] {ring - step, ring};
            default -> new int[] {-ring, ring - step};
        };
    }

    /** The chunk offset under the cursor. */
    public static int[] cell(int cursor, int radius) {
        return offset(Math.floorMod(cursor, area(radius)));
    }
}
