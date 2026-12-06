package za.co.neroland.nerospace.map;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import za.co.neroland.nerolandcore.map.MapArea;
import za.co.neroland.nerolandcore.map.MapBounds;

/**
 * The terraform stage as a per-chunk field (2.12.0), pure. A chunk's value is the highest stage (1 Rooted,
 * 2 Hydrated, 3 Living) whose recorded radius reaches the chunk's centre column, over every terraformer and every
 * reversible overlay region in the level. Both come from saved world data (the terraformer registry and the
 * overlay store), never from which chunks happen to be loaded, so the field is the same for every viewer and says
 * nothing about where anyone is. Chunks at stage 0 are left out.
 */
public final class TerraformStageField {

    /** The highest stage. */
    public static final int MAX_STAGE = 3;

    private TerraformStageField() {
    }

    /**
     * One source of terraforming: a centre and the radius each stage reaches (0 when it has not started).
     *
     * @param x        centre block x
     * @param z        centre block z
     * @param rooted   stage-1 radius
     * @param hydrated stage-2 radius
     * @param living   stage-3 radius
     */
    public record Reach(int x, int z, int rooted, int hydrated, int living) {

        /** An overlay region: one radius, at one stage. */
        public static Reach region(int x, int z, int radius, int stage) {
            return new Reach(x, z, stage >= 1 ? radius : 0, stage >= 2 ? radius : 0, stage >= 3 ? radius : 0);
        }

        int widest() {
            return Math.max(this.rooted, Math.max(this.hydrated, this.living));
        }

        /** The stage this reach gives the column {@code (bx, bz)}. */
        int stageAt(int bx, int bz) {
            long dx = (long) bx - this.x;
            long dz = (long) bz - this.z;
            long d2 = dx * dx + dz * dz;
            if (covers(this.living, d2)) {
                return 3;
            }
            if (covers(this.hydrated, d2)) {
                return 2;
            }
            return covers(this.rooted, d2) ? 1 : 0;
        }

        private static boolean covers(int radius, long d2) {
            return radius > 0 && d2 <= (long) radius * radius;
        }
    }

    /** One chunk and its stage. */
    public record ChunkStage(int chunkX, int chunkZ, int stage) {
    }

    /** The stage of the chunk {@code (chunkX, chunkZ)}, read at its centre column. */
    public static int stageOf(List<Reach> reaches, int chunkX, int chunkZ) {
        int bx = (chunkX << 4) + 8;
        int bz = (chunkZ << 4) + 8;
        int best = 0;
        for (Reach reach : reaches) {
            best = Math.max(best, reach.stageAt(bx, bz));
            if (best == MAX_STAGE) {
                break;
            }
        }
        return best;
    }

    /**
     * Every chunk intersecting {@code bounds} at stage 1 or more, nearest the bounds' centre first (so a truncated
     * answer is the same for every viewer), at most {@code limit}.
     */
    public static List<ChunkStage> chunks(List<Reach> reaches, MapBounds bounds, int limit) {
        int minCx = bounds.minX() >> 4;
        int maxCx = bounds.maxX() >> 4;
        int minCz = bounds.minZ() >> 4;
        int maxCz = bounds.maxZ() >> 4;
        Map<Long, ChunkStage> found = new LinkedHashMap<>();
        for (Reach reach : reaches) {
            int r = reach.widest();
            if (r <= 0) {
                continue;
            }
            int x0 = Math.max(minCx, (reach.x() - r) >> 4);
            int x1 = Math.min(maxCx, (reach.x() + r) >> 4);
            int z0 = Math.max(minCz, (reach.z() - r) >> 4);
            int z1 = Math.min(maxCz, (reach.z() + r) >> 4);
            for (int cx = x0; cx <= x1; cx++) {
                for (int cz = z0; cz <= z1; cz++) {
                    long key = MapArea.Chunks.pack(cx, cz);
                    if (found.containsKey(key)) {
                        continue;
                    }
                    int stage = stageOf(reaches, cx, cz);
                    if (stage > 0) {
                        found.put(key, new ChunkStage(cx, cz, stage));
                    }
                }
            }
        }
        int ccx = bounds.centreX() >> 4;
        int ccz = bounds.centreZ() >> 4;
        List<ChunkStage> out = new ArrayList<>(found.values());
        out.sort(Comparator.<ChunkStage>comparingLong(c -> {
            long dx = (long) c.chunkX() - ccx;
            long dz = (long) c.chunkZ() - ccz;
            return dx * dx + dz * dz;
        }).thenComparingInt(ChunkStage::chunkX).thenComparingInt(ChunkStage::chunkZ));
        return out.size() <= limit ? out : List.copyOf(out.subList(0, Math.max(0, limit)));
    }
}
