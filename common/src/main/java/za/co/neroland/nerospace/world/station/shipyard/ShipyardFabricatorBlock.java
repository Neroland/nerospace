package za.co.neroland.nerospace.world.station.shipyard;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.nerospace.compat.mc.ChatCompat;
import za.co.neroland.nerospace.menu.MenuOpener;
import za.co.neroland.nerospace.world.station.StationServices;

/**
 * The Shipyard Fabricator: builds rockets and satellites from less material than the crafting grid, inside a powered
 * Shipyard module ({@link ShipyardFabricatorBlockEntity}). It glows while it builds.
 */
public class ShipyardFabricatorBlock extends BaseEntityBlock {

    public static final MapCodec<ShipyardFabricatorBlock> CODEC = BlockCodecs.simple(ShipyardFabricatorBlock::new);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** A build is under way. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    public ShipyardFabricatorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    protected MapCodec<ShipyardFabricatorBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShipyardFabricatorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ShipyardContent.SHIPYARD_FABRICATOR_BE.get(),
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
                && level.getBlockEntity(pos) instanceof ShipyardFabricatorBlockEntity be) {
            if (level instanceof ServerLevel server && !StationServices.mayUse(server, pos, serverPlayer)) {
                ChatCompat.overlay(serverPlayer,
                        Component.translatable("gui.nerospace.station_console.members_only"));
                return InteractionResult.SUCCESS;
            }
            return MenuOpener.openOrConsume(serverPlayer, be);
        }
        return InteractionResult.SUCCESS;
    }

    //? if <1.21.5 {
    /*// Before 1.21.5 a container's contents are dropped by its block, not by the block entity.
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ShipyardFabricatorBlockEntity be) {
            net.minecraft.world.Containers.dropContents(level, pos, be);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    *///?}
}
