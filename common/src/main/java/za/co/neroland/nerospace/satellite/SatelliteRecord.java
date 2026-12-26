package za.co.neroland.nerospace.satellite;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * One satellite over one world. Times are overworld game time. {@code owner} is the owner's UUID; the row is deleted
 * when the satellite runs out or its owner's data is erased.
 *
 * @param centreX the survey's middle chunk (used by a survey satellite only)
 * @param cursor  how far the survey has come, see {@link SurveyRules}
 */
public record SatelliteRecord(int id, SatelliteType type, String dim, String owner, long launchedAt, long expiresAt,
        int centreX, int centreZ, int cursor) {

    public static final Codec<SatelliteRecord> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("id").forGetter(SatelliteRecord::id),
            SatelliteType.CODEC.fieldOf("type").forGetter(SatelliteRecord::type),
            Codec.STRING.fieldOf("dim").forGetter(SatelliteRecord::dim),
            Codec.STRING.fieldOf("owner").forGetter(SatelliteRecord::owner),
            Codec.LONG.optionalFieldOf("launched_at", 0L).forGetter(SatelliteRecord::launchedAt),
            Codec.LONG.fieldOf("expires_at").forGetter(SatelliteRecord::expiresAt),
            Codec.INT.optionalFieldOf("centre_x", 0).forGetter(SatelliteRecord::centreX),
            Codec.INT.optionalFieldOf("centre_z", 0).forGetter(SatelliteRecord::centreZ),
            Codec.INT.optionalFieldOf("cursor", 0).forGetter(SatelliteRecord::cursor)
    ).apply(inst, SatelliteRecord::new));

    public boolean ownedBy(UUID player) {
        return player != null && player.toString().equals(this.owner);
    }

    public boolean liveAt(long now) {
        return SatelliteRules.live(this.expiresAt, now);
    }

    /** The same satellite with a full tank. */
    public SatelliteRecord refuelled(long newExpiry) {
        return new SatelliteRecord(this.id, this.type, this.dim, this.owner, this.launchedAt, newExpiry, this.centreX,
                this.centreZ, this.cursor);
    }

    /** The same satellite looking at another place, from the start. */
    public SatelliteRecord centredOn(int chunkX, int chunkZ) {
        return new SatelliteRecord(this.id, this.type, this.dim, this.owner, this.launchedAt, this.expiresAt,
                SurveyRules.clampChunk(chunkX), SurveyRules.clampChunk(chunkZ), 0);
    }

    public SatelliteRecord withCursor(int newCursor) {
        return new SatelliteRecord(this.id, this.type, this.dim, this.owner, this.launchedAt, this.expiresAt,
                this.centreX, this.centreZ, newCursor);
    }
}
