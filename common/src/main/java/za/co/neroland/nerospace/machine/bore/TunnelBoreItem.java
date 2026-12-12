package za.co.neroland.nerospace.machine.bore;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import za.co.neroland.nerospace.config.NerospaceConfig;

/** The Tunnel Bore's block item: a tooltip with the tier's tunnel face, length and frame ring. */
public class TunnelBoreItem extends BlockItem {

    private final TunnelBoreBlock bore;

    public TunnelBoreItem(TunnelBoreBlock block, Item.Properties properties) {
        super(block, properties);
        this.bore = block;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        int level = this.bore.tier().level();
        int size = BoreGeometry.faceSize(level);
        tooltip.accept(Component.translatable("item.nerospace.tunnel_bore.tooltip", size, size,
                BoreGeometry.maxLength(level, NerospaceConfig.tunnelBoreMaxLength())).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item.nerospace.tunnel_bore.tooltip.frame",
                BoreGeometry.frameCells(size)).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item.nerospace.tunnel_bore.tooltip.modules",
                this.bore.tier().moduleSlots()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
