package za.co.neroland.nerospace.suit;

import java.util.function.Consumer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * A suit module, weave, lining or frame plating: a plain item whose hover text explains what it does, which piece
 * it fits, the lowest frame that takes it, how many fit and how it is switched (see {@link SuitModuleInfo}).
 */
public class SuitModuleItem extends Item {

    private final String id;

    public SuitModuleItem(Properties properties, String id) {
        super(properties);
        this.id = id;
    }

    /** The suit id this item installs, e.g. {@code nerospace:jump_jet}. */
    public String suitId() {
        return this.id;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        SuitModuleInfo.describe(this.id, tooltip);
    }
}
