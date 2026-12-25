package za.co.neroland.nerospace.world.planet.belt;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.nerolandcore.repair.FieldRepairKitItem;
import za.co.neroland.nerolandcore.repair.FieldRepairable;
import za.co.neroland.nerospace.progression.StarGuideGrants;
import za.co.neroland.nerospace.rocket.DockingRingBlock;
import za.co.neroland.nerospace.rocket.DockingRingPart;

/**
 * The dead Docking Ring on a derelict ship: a 3x3 plate no rocket can find. A Field Repair Kit used on any of its
 * nine cells brings it back as an ordinary {@link DockingRingBlock}, a dock anybody can choose as a destination.
 */
public class DerelictRingBlock extends Block implements FieldRepairable {

    public static final MapCodec<DerelictRingBlock> CODEC = BlockCodecs.simple(DerelictRingBlock::new);

    public static final EnumProperty<DockingRingPart> PART = DockingRingBlock.PART;

    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 3.0D, 16.0D);

    @SuppressWarnings("this-escape")
    public DerelictRingBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(PART, DockingRingPart.CENTER));
    }

    protected MapCodec<DerelictRingBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (FieldRepairKitItem.isKit(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
    *///?}
        if (FieldRepairKitItem.isKit(player.getMainHandItem()) || FieldRepairKitItem.isKit(player.getOffhandItem())) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendOverlayMessage(Component.translatable("block.nerospace.derelict_docking_ring.repair"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public Result fieldRepair(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        BlockPos centre = state.getValue(PART).centreFrom(pos);
        for (DockingRingPart part : DockingRingPart.values()) {
            BlockState cell = level.getBlockState(part.at(centre));
            boolean free = cell.is(this) || (cell.isAir() || cell.canBeReplaced())
                    && level.getBlockEntity(part.at(centre)) == null;
            if (!free) {
                return Result.REFUSED; // something was built into it: clear the 3x3 first
            }
        }
        for (DockingRingPart part : DockingRingPart.values()) {
            BlockPos at = part.at(centre);
            if (level.getBlockState(at).is(this)) {
                level.removeBlock(at, false);
            }
        }
        DockingRingBlock.placeRing(level, centre, Direction.EAST, null);
        StarGuideGrants.grant(player, "worlds/asteroid_belt/dock");
        return Result.REPAIRED;
    }
}
