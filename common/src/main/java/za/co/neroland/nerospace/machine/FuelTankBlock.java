package za.co.neroland.nerospace.machine;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.nerospace.menu.MenuOpener;
import za.co.neroland.nerospace.registry.ModBlockEntities;
import za.co.neroland.nerospace.registry.ModItems;

/**
 * Fuel Tank: a fuel-storage machine that auto-fuels a rocket sitting on an adjacent launch pad.
 * Right-click with a fuel bucket/canister to deposit, with an empty bucket to draw a bucket back out,
 * or empty-handed to open its readout GUI. Emits a comparator signal scaled to its fill level.
 */
public class FuelTankBlock extends BaseEntityBlock {

    public static final MapCodec<FuelTankBlock> CODEC = BlockCodecs.simple(FuelTankBlock::new);

    public FuelTankBlock(Properties properties) {
        super(properties);
    }

    protected MapCodec<FuelTankBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelTankBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.FUEL_TANK.get(),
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
        if (!(level.getBlockEntity(pos) instanceof FuelTankBlockEntity tank)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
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
        if (stack.is(za.co.neroland.nerospace.world.planet.titan.TitanContent.METHANE_BUCKET.get())) {
            // 2.7.0: the tank stores Titan's methane too (it never pumps it into a rocket).
            if (!level.isClientSide() && tank.tryFillMethane()) {
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
                playGlug(level, pos);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.BUCKET)) {
            ItemStack filled = tank.filledBucket();
            if (!level.isClientSide() && tank.tryDrainBucket()) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                    //? if >=26.3 {
                    /*player.getInventory().placeItemBackInInventory(filled, net.minecraft.util.Prediction.SERVER_ONLY);
                    *///?} else {
                    player.getInventory().placeItemBackInInventory(filled);
                    //?}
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
        if (!level.isClientSide() && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof FuelTankBlockEntity tank) {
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
        return level.getBlockEntity(pos) instanceof FuelTankBlockEntity tank ? tank.comparatorSignal() : 0;
    }

    private static void playGlug(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7F, 1.0F);
    }
}
