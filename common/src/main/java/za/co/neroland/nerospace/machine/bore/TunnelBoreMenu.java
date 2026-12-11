package za.co.neroland.nerospace.machine.bore;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerospace.module.UpgradeModuleItem;
import za.co.neroland.nerospace.registry.ModMenuTypes;

/**
 * Menu for the Tunnel Bore: four module slots (only the tier's count accept a card), the 2x6 output buffer and
 * the player inventory. Status, depth and gauges are synced through {@link ContainerData}; the open module count
 * too, so one client layout serves every tier.
 */
public class TunnelBoreMenu extends AbstractContainerMenu {

    private final Container container;
    private final ContainerData data;

    /** Client constructor. */
    public TunnelBoreMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(TunnelBoreBlockEntity.CONTAINER_SIZE),
                new SimpleContainerData(TunnelBoreBlockEntity.DATA_COUNT));
    }

    /** Server constructor. */
    @SuppressWarnings("this-escape")
    public TunnelBoreMenu(int containerId, Inventory playerInventory, Container container, ContainerData data) {
        super(ModMenuTypes.TUNNEL_BORE.get(), containerId);
        this.container = container;
        this.data = data;

        for (int i = 0; i < TunnelBoreBlockEntity.MODULE_SLOTS; i++) {
            this.addSlot(new ModuleSlot(this, container, i, 8 + i * 18, 20));
        }
        for (int i = 0; i < TunnelBoreBlockEntity.OUTPUT_SLOTS; i++) {
            int row = i / 6;
            int col = i % 6;
            this.addSlot(new OutputSlot(container, TunnelBoreBlockEntity.OUTPUT_START + i, 8 + col * 18, 42 + row * 18));
        }

        this.addStandardInventorySlots(playerInventory, 8, 126);
        this.addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack raw = slot.getItem();
        ItemStack moved = raw.copy();
        int machineSlots = TunnelBoreBlockEntity.CONTAINER_SIZE;
        int playerStart = machineSlots;
        int playerEnd = machineSlots + 36;

        if (index < machineSlots) {
            if (!this.moveItemStackTo(raw, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (UpgradeModuleItem.isModule(raw) && openModuleSlots() > 0) {
            if (!this.moveItemStackTo(raw, 0, openModuleSlots(), false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (raw.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (raw.getCount() == moved.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, raw);
        return moved;
    }

    // --- Screen helpers ---------------------------------------------------------

    public int getEnergy() {
        return this.data.get(0);
    }

    public int getMaxEnergy() {
        return this.data.get(1);
    }

    /** Exact stored FE (synced as two 15-bit halves; ContainerData syncs shorts). */
    public int energyStored() {
        return (this.data.get(8) << 15) | (this.data.get(9) & 0x7FFF);
    }

    public TunnelBoreBlockEntity.Status getStatus() {
        return TunnelBoreBlockEntity.Status.byOrdinal(this.data.get(2));
    }

    public int getFluid() {
        return this.data.get(3);
    }

    public int getMaxFluid() {
        return this.data.get(4);
    }

    public int getDepth() {
        return this.data.get(5);
    }

    public int getMaxLength() {
        return this.data.get(6);
    }

    /** How many module slots this bore's tier opens (1, 2 or 4). */
    public int openModuleSlots() {
        return Math.max(0, Math.min(TunnelBoreBlockEntity.MODULE_SLOTS, this.data.get(7)));
    }

    /** The tier this world needs (for the "needs Tier N here" line). */
    public int requiredTier() {
        return Math.max(1, this.data.get(10));
    }

    // --- Slot kinds -------------------------------------------------------------

    private static final class ModuleSlot extends Slot {
        private final TunnelBoreMenu menu;
        private final int moduleIndex;

        ModuleSlot(TunnelBoreMenu menu, Container container, int slot, int x, int y) {
            //? if >=26.4 {
            super(container, slot, x, y, Slot.Section.CONTAINER);
            //?} else {
            /*super(container, slot, x, y);
            *///?}
            this.menu = menu;
            this.moduleIndex = slot;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.moduleIndex < this.menu.openModuleSlots() && UpgradeModuleItem.isModule(stack);
        }
    }

    private static final class OutputSlot extends Slot {
        OutputSlot(Container container, int slot, int x, int y) {
            //? if >=26.4 {
            super(container, slot, x, y, Slot.Section.RESULT);
            //?} else {
            /*super(container, slot, x, y);
            *///?}
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
