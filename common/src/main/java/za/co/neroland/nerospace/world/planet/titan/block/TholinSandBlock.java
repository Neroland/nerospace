package za.co.neroland.nerospace.world.planet.titan.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.registry.BlockCodecs;

/** Tholin Sand: fine orange-brown organic sand of Titan's dunes. Falls like sand; its dust is tholin orange. */
public class TholinSandBlock extends FallingBlock {

    public static final MapCodec<TholinSandBlock> CODEC = BlockCodecs.simple(TholinSandBlock::new);

    /** The falling-dust particle colour (0xRRGGBB). */
    public static final int DUST_COLOR = 0xA8622F;

    public TholinSandBlock(Properties properties) {
        super(properties);
    }

    protected MapCodec<? extends TholinSandBlock> codec() {
        return CODEC;
    }

    public int getDustColor(BlockState state, BlockGetter level, BlockPos pos) {
        return DUST_COLOR;
    }
}
