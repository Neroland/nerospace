package za.co.neroland.nerospace.machine.bore;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.nerospace.machine.quarry.MinerTier;
import za.co.neroland.nerospace.menu.MenuOpener;
import za.co.neroland.nerospace.registry.ModBlockEntities;

/**
 * The Tunnel Bore: a facing machine that bores a straight horizontal tunnel forward from its front face, once a frame
 * ring of Frame Casing stands round the tunnel mouth. Placed facing away from the player, so it digs the way the
 * player looks. Holds its {@link MinerTier}; backed by {@link TunnelBoreBlockEntity}. Right-click opens the menu.
 */
public class TunnelBoreBlock extends BaseEntityBlock {

    public static final MapCodec<TunnelBoreBlock> CODEC =
            BlockCodecs.simple(props -> new TunnelBoreBlock(props, MinerTier.TIER_1));
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private final MinerTier tier;

    @SuppressWarnings("this-escape")
    public TunnelBoreBlock(Properties properties, MinerTier tier) {
        super(properties);
        this.tier = tier;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH).setValue(ACTIVE, Boolean.FALSE));
    }

    public MinerTier tier() {
        return this.tier;
    }

    protected MapCodec<TunnelBoreBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Bores the way the player looks: the drill face points away from them.
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Nullable
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel serverLevel && placer instanceof ServerPlayer player
                && level.getBlockEntity(pos) instanceof TunnelBoreBlockEntity bore) {
            bore.authoriseClaims(serverLevel, pos, state, player);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TunnelBoreBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.TUNNEL_BORE.get(),
                (lvl, pos, st, be) -> be.tick(lvl, pos, st));
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
    *///?}
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof TunnelBoreBlockEntity bore) {
            return MenuOpener.openOrConsume(serverPlayer, bore);
        }
        return InteractionResult.SUCCESS;
    }

    //? if <1.21.5 {
    /*// Before 1.21.5 there is no BlockEntity.preRemoveSideEffects hook (which drops a Container's contents):
    // drop the bore's inventory from the block when it is replaced, then run the hook (it orphans the frame ring).
    @Override
    protected void onRemove(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TunnelBoreBlockEntity be) {
            net.minecraft.world.Containers.dropContents(level, pos, be);
            be.preRemoveSideEffects(pos, state);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    *///?}
}
