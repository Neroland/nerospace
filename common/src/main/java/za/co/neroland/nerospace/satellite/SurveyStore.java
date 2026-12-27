package za.co.neroland.nerospace.satellite;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.route.RouteRegistry;

/**
 * What survey satellites found: how many ore blocks each scanned chunk holds. World data only. It never says who
 * launched the satellite or who looked, and each world keeps its {@value #MAX_CHUNKS} newest chunks.
 */
public final class SurveyStore extends SavedData {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "survey");
    public static final String RECOVERY_NAME = "nerospace:survey";
    public static final int MAX_CHUNKS = 16_384;
    /** The answer for a chunk nobody has scanned. */
    public static final int UNKNOWN = -1;

    public static final SavedDataType<SurveyStore> TYPE = SavedDataCompat.type(ID, SurveyStore::new, codec());

    private record WorldRow(String dim, LongStream chunks, IntStream counts) {
        private static final Codec<WorldRow> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("dim").forGetter(WorldRow::dim),
                Codec.LONG_STREAM.fieldOf("chunks").forGetter(WorldRow::chunks),
                Codec.INT_STREAM.fieldOf("counts").forGetter(WorldRow::counts)
        ).apply(inst, WorldRow::new));
    }

    /** World id, then packed chunk, to ore count; oldest scan first. */
    private final Map<String, LinkedHashMap<Long, Integer>> worlds = new LinkedHashMap<>();

    public SurveyStore() {
    }

    public static SurveyStore get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), TYPE, SurveyStore::new, RECOVERY_NAME);
    }

    public static Codec<SurveyStore> codec() {
        return RecordCodecBuilder.create(inst -> inst.group(
                RouteRegistry.lenientList(WorldRow.CODEC).optionalFieldOf("worlds", List.of())
                        .forGetter(SurveyStore::rows)
        ).apply(inst, SurveyStore::fromRows));
    }

    private List<WorldRow> rows() {
        List<WorldRow> out = new ArrayList<>();
        this.worlds.forEach((dim, chunks) -> out.add(new WorldRow(dim,
                chunks.keySet().stream().mapToLong(Long::longValue),
                chunks.values().stream().mapToInt(Integer::intValue))));
        return out;
    }

    private static SurveyStore fromRows(List<WorldRow> rows) {
        SurveyStore store = new SurveyStore();
        for (WorldRow row : rows) {
            long[] chunks = row.chunks().toArray();
            int[] counts = row.counts().toArray();
            for (int i = 0; i < Math.min(chunks.length, counts.length); i++) {
                store.put(row.dim(), chunks[i], counts[i]);
            }
        }
        return store;
    }

    /** A chunk as one number, as vanilla packs it. */
    public static long pack(int chunkX, int chunkZ) {
        return chunkX & 0xFFFFFFFFL | (chunkZ & 0xFFFFFFFFL) << 32;
    }

    private void put(String dim, long chunk, int count) {
        LinkedHashMap<Long, Integer> chunks = this.worlds.computeIfAbsent(dim, key -> new LinkedHashMap<>());
        chunks.remove(chunk);
        chunks.put(chunk, Math.max(0, count));
        if (chunks.size() > MAX_CHUNKS) {
            chunks.remove(chunks.keySet().iterator().next());
        }
    }

    public void record(String dim, int chunkX, int chunkZ, int count) {
        put(dim, pack(chunkX, chunkZ), count);
        setDirty();
    }

    /** The ore blocks in a chunk, or {@link #UNKNOWN}. */
    public int count(String dim, int chunkX, int chunkZ) {
        LinkedHashMap<Long, Integer> chunks = this.worlds.get(dim);
        Integer count = chunks == null ? null : chunks.get(pack(chunkX, chunkZ));
        return count == null ? UNKNOWN : count;
    }

    /** Every scanned chunk of a world, packed, with its count. */
    public void forEach(String dim, BiConsumer<Long, Integer> visitor) {
        LinkedHashMap<Long, Integer> chunks = this.worlds.get(dim);
        if (chunks != null) {
            chunks.forEach(visitor);
        }
    }

    public int size(String dim) {
        LinkedHashMap<Long, Integer> chunks = this.worlds.get(dim);
        return chunks == null ? 0 : chunks.size();
    }
}
