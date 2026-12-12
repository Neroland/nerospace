package za.co.neroland.nerospace.module;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.upgrade.UpgradeHints;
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

    /**
     * The hover hint of an empty mining-machine module slot (Quarry Controller, Tunnel Bore): Core's Speed and
     * Efficiency Modules plus Nerospace's Fortune, Silk Touch and Evaporator Modules, the five types
     * {@link MachineModules} reads. Built from translation keys only, so it is safe on a dedicated server.
     */
    public static List<Component> miningSlotHint() {
        return UpgradeHints.builder()
                .accepts(UpgradeType.SPEED, UpgradeType.EFFICIENCY)
                .accepts(Component.translatable("item.nerospace.fortune_module"))
                .accepts(Component.translatable("item.nerospace.silk_touch_module"))
                .accepts(Component.translatable("item.nerospace.evaporator_module"))
                .build();
    }
}
