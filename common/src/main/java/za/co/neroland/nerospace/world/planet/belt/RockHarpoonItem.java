package za.co.neroland.nerospace.world.planet.belt;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Fires a {@link HarpoonHeadEntity} on a line; using it again lets go. Nothing is written to the item but its wear. */
public class RockHarpoonItem extends Item {

    public static final int DURABILITY = 384;

    public RockHarpoonItem(Properties properties) {
        super(properties);
    }

    /** Whether the player still has a harpoon in hand, which keeps a fired line attached. */
    static boolean holds(Player player) {
        return player.getMainHandItem().getItem() instanceof RockHarpoonItem
                || player.getOffhandItem().getItem() instanceof RockHarpoonItem;
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //?} else {
    /*// Before 1.21.2 Item.use returns the held stack with the result.
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResult result = useResult(level, player, hand);
        return new net.minecraft.world.InteractionResultHolder<>(result, player.getItemInHand(hand));
    }

    private InteractionResult useResult(Level level, Player player, InteractionHand hand) {
    *///?}
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            HarpoonHeadEntity out = HarpoonHeadEntity.of(server, serverPlayer);
            if (out != null) {
                out.discard();
            } else {
                HarpoonHeadEntity.fire(server, serverPlayer);
                //? if >=1.21.5 {
                player.getItemInHand(hand).hurtAndBreak(1, player, hand);
                //?} else if >=1.20.5 {
                /*player.getItemInHand(hand).hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND
                        ? net.minecraft.world.entity.EquipmentSlot.MAINHAND
                        : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                *///?} else {
                /*player.getItemInHand(hand).hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
                *///?}
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.nerospace.rock_harpoon.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item.nerospace.rock_harpoon.tooltip.2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
