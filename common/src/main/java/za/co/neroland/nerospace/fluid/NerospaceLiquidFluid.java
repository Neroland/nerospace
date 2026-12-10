package za.co.neroland.nerospace.fluid;

//? if >=26.4 {
/*import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

import za.co.neroland.nerospace.NerospaceCommon;

// A Nerospace liquid (rocket fuel, methane) on Minecraft 26.4, where a liquid is one fluid whose source and
// flowing forms are states (SOURCE + LEVEL) instead of two registered fluids. Both loaders build it from
// here with their old flow values; NeoForge adds its extended properties first. Never converts to a source.
public class NerospaceLiquidFluid extends FlowingFluid {

    private final Supplier<? extends Block> block;
    private final int slopeFindDistance;
    private final int dropOff;
    private final int tickDelay;

    public NerospaceLiquidFluid(Fluid.Properties properties, Supplier<? extends Block> block,
            int slopeFindDistance, int dropOff, int tickDelay) {
        super(properties);
        this.block = block;
        this.slopeFindDistance = slopeFindDistance;
        this.dropOff = dropOff;
        this.tickDelay = tickDelay;
    }

    // The shared properties: the bucket item by id and water's explosion resistance.
    public static Fluid.Properties properties(String bucketId) {
        return Fluid.Properties.of()
                .bucketItem(ResourceKey.create(Registries.ITEM,
                        Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, bucketId)))
                .explosionResistance(100.0F);
    }

    @Override
    protected boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        Block.dropResources(state, level, pos, state.hasBlockEntity() ? level.getBlockEntity(pos) : null);
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return this.slopeFindDistance;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return this.dropOff;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return this.tickDelay;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other,
            Direction direction) {
        return direction == Direction.DOWN && other.getType() != this;
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return this.block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
}
*///?}
