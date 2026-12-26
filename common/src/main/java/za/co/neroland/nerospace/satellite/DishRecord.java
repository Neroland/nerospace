package za.co.neroland.nerospace.satellite;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;

/**
 * One relay dish that has an owner. The dish block itself stores no owner: a dish with no row here is idle until a
 * player uses it.
 */
public record DishRecord(String dim, BlockPos pos, String owner, boolean uplink) {

    public static final Codec<DishRecord> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("dim").forGetter(DishRecord::dim),
            BlockPos.CODEC.fieldOf("pos").forGetter(DishRecord::pos),
            Codec.STRING.fieldOf("owner").forGetter(DishRecord::owner),
            Codec.BOOL.fieldOf("uplink").forGetter(DishRecord::uplink)
    ).apply(inst, DishRecord::new));

    public boolean ownedBy(UUID player) {
        return player != null && player.toString().equals(this.owner);
    }
}
