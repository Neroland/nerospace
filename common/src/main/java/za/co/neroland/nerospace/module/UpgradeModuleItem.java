package za.co.neroland.nerospace.module;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.upgrade.UpgradeModules;
import za.co.neroland.nerolandcore.upgrade.UpgradeType;

/**
 * A Nerospace machine upgrade module card (Fortune, Silk Touch, Evaporator; Speed and Efficiency are Neroland
 * Core's shared cards, see {@link #typeOf}). One {@link UpgradeModuleItem} class backs these module types; each
 * registered item fixes its {@link ModuleType} so the card is identified purely by its item (no data
 * component needed) and is portable across every machine that embeds a {@link MachineModules}.
 */
public class UpgradeModuleItem extends Item {

    private final ModuleType type;

    public UpgradeModuleItem(Properties properties, ModuleType type) {
        super(properties);
        this.type = type;
    }

    public ModuleType moduleType() {
        return this.type;
    }

    /**
     * The module type of {@code stack}, or {@code null} if no Nerospace module slot takes it. Nerospace's own
     * cards (Fortune, Silk Touch, Evaporator) answer through their item; Speed and Efficiency are Neroland Core's
     * shared modules, classified through {@link UpgradeModules#typeOf} (Core's cards and anything in the
     * {@code neroland:upgrades/speed} or {@code neroland:upgrades/efficiency} tags). Core's Range and Capacity
     * have no use in a Nerospace machine, so they are not modules here.
     */
    @Nullable
    public static ModuleType typeOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof UpgradeModuleItem module) {
            return module.moduleType();
        }
        UpgradeType core = UpgradeModules.typeOf(stack);
        if (core == null) {
            return null;
        }
        return switch (core) {
            case SPEED -> ModuleType.SPEED;
            case EFFICIENCY -> ModuleType.EFFICIENCY;
            default -> null;
        };
    }

    public static boolean isModule(ItemStack stack) {
        return typeOf(stack) != null;
    }
}
