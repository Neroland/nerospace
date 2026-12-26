package za.co.neroland.nerospace.world.planet.belt;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerolandcore.registry.BlockCodecs;

/** A ship's hatch: a thick sliding door, one block at a time. Hatches stacked on each other open together. */
public class DerelictHatchBlock extends Block {

    public static final MapCodec<DerelictHatchBlock> CODEC = BlockCodecs.simple(DerelictHatchBlock::new);

    /** The horizontal direction the hatch spans along {@code x} when {@code z}, and along {@code z} when {@code x}. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final int MAX_STACK = 4;

    private static final VoxelShape SHUT_Z = Block.box(0, 0, 5, 16, 16, 11);
    private static final VoxelShape SHUT_X = Block.box(5, 0, 0, 11, 16, 16);
    private static final VoxelShape OPEN_Z = Shapes.or(Block.box(0, 0, 5, 2, 16, 11), Block.box(14, 0, 5, 16, 16, 11));
    private static final VoxelShape OPEN_X = Shapes.or(Block.box(5, 0, 0, 11, 16, 2), Block.box(5, 0, 14, 11, 16, 16));

    @SuppressWarnings("this-escape")
    public DerelictHatchBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(OPEN, false));
    }

    protected MapCodec<DerelictHatchBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean z = state.getValue(AXIS) == Direction.Axis.Z;
        return state.getValue(OPEN) ? (z ? OPEN_Z : OPEN_X) : (z ? SHUT_Z : SHUT_X);
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
    *///?}
        if (!level.isClientSide()) {
            boolean open = !state.getValue(OPEN);
            slide(level, pos, state, open);
            for (int way = -1; way <= 1; way += 2) {
                for (int i = 1; i < MAX_STACK; i++) {
                    BlockPos at = pos.above(way * i);
                    BlockState other = level.getBlockState(at);
                    if (!other.is(this) || other.getValue(AXIS) != state.getValue(AXIS)) {
                        break;
                    }
                    slide(level, at, other, open);
                }
            }
            level.playSound(null, pos, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                    SoundSource.BLOCKS, 0.8F, 0.7F);
        }
        return InteractionResult.SUCCESS;
    }

    private static void slide(Level level, BlockPos pos, BlockState state, boolean open) {
        if (state.getValue(OPEN) != open) {
            level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
        }
    }
}
