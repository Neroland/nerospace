package za.co.neroland.nerospace.world.station.shipyard;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.nerospace.compat.mc.ChatCompat;
import za.co.neroland.nerospace.menu.MenuOpener;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.world.station.StationServices;

/**
 * The Fuel Depot Tank: a big rocket fuel tank that joins the tanks beside it into one depot
 * ({@link FuelDepotTankBlockEntity}). Use it with a full fuel bucket or canister to fill, with an empty bucket to
 * draw one out, or with an empty hand to open it. A comparator reads the whole depot.
 */
public class FuelDepotTankBlock extends BaseEntityBlock {

    public static final MapCodec<FuelDepotTankBlock> CODEC = BlockCodecs.simple(FuelDepotTankBlock::new);

    /** How full the depot is, shown on the tank: 0 empty, 4 full. */
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, DepotRules.LEVELS);

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    public FuelDepotTankBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    protected MapCodec<FuelDepotTankBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelDepotTankBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ShipyardContent.FUEL_DEPOT_TANK_BE.get(),
                (lvl, pos, st, be) -> be.tick(lvl, pos, st));
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
    //?} else if >=1.20.5 {
    /*// Before 1.21.2 useItemOn returns an ItemInteractionResult; the 26.x body below runs as a helper.
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return za.co.neroland.nerospace.compat.mc.UseCompat.toItem(
                useItemOnResult(stack, state, level, pos, player, hand, hit));
    }

    private InteractionResult useItemOnResult(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
    *///?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult result = useItemOnResult(player.getItemInHand(hand), state, level, pos, player, hand, hit);
        return result == null ? useWithoutItem(state, level, pos, player, hit) : result;
    }

    private InteractionResult useItemOnResult(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
    *///?}
        if (!(level.getBlockEntity(pos) instanceof FuelDepotTankBlockEntity tank)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (refused(level, pos, player)) {
            return InteractionResult.SUCCESS;
        }

        if (stack.is(ModItems.ROCKET_FUEL_BUCKET.get())) {
            if (!level.isClientSide() && tank.tryFillContainer()) {
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
                playGlug(level, pos);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(ModItems.ROCKET_FUEL_CANISTER.get())) {
            if (!level.isClientSide() && tank.tryFillContainer()) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                playGlug(level, pos);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.BUCKET)) {
            ItemStack filled = new ItemStack(ModItems.ROCKET_FUEL_BUCKET.get());
            if (!level.isClientSide() && tank.tryDrainBucket()) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                    //? if >=26.3 {
                    player.getInventory().placeItemBackInInventory(filled, net.minecraft.util.Prediction.SERVER_ONLY);
                    //?} else {
                    /*player.getInventory().placeItemBackInInventory(filled);
                    *///?}
                }
                playGlug(level, pos);
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    //? if >=1.20.5 {
    @Override
    //?}
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof FuelDepotTankBlockEntity tank) {
            if (refused(level, pos, player)) {
                return InteractionResult.SUCCESS;
            }
            return MenuOpener.openOrConsume(serverPlayer, tank);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof FuelDepotTankBlockEntity tank ? tank.comparatorSignal() : 0;
    }

    /** On a station the depot is its members' own; says so to anyone else (server only). */
    private static boolean refused(Level level, BlockPos pos, Player player) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)
                || StationServices.mayUse(server, pos, serverPlayer)) {
            return false;
        }
        ChatCompat.overlay(serverPlayer, Component.translatable("gui.nerospace.station_console.members_only"));
        return true;
    }

    private static void playGlug(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7F, 1.0F);
    }

    //? if <1.21.5 {
    /*// Before 1.21.5 a container's contents are dropped by its block, not by the block entity.
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FuelDepotTankBlockEntity be) {
            net.minecraft.world.Containers.dropContents(level, pos, be);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    *///?}
}
