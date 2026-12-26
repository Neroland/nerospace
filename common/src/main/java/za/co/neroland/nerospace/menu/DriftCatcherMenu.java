package za.co.neroland.nerospace.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerospace.world.planet.belt.DriftCatcherBlockEntity;
import za.co.neroland.nerospace.registry.ModMenuTypes;

/** The Drift Catcher's nine take-only slots, its power and what it is doing. */
public class DriftCatcherMenu extends AbstractContainerMenu {

    private static final int PLAYER_INV_START = DriftCatcherBlockEntity.SIZE;
    private static final int PLAYER_INV_END = PLAYER_INV_START + 36;

    private final Container container;
    private final ContainerData data;

    public DriftCatcherMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(DriftCatcherBlockEntity.SIZE),
                new SimpleContainerData(DriftCatcherBlockEntity.DATA_COUNT));
    }

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    public DriftCatcherMenu(int containerId, Inventory playerInventory, Container container, ContainerData data) {
        super(ModMenuTypes.DRIFT_CATCHER.get(), containerId);
        checkContainerSize(container, DriftCatcherBlockEntity.SIZE);
        checkContainerDataCount(data, DriftCatcherBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        for (int slot = 0; slot < DriftCatcherBlockEntity.SIZE; slot++) {
            this.addSlot(new OutputSlot(container, slot, 8 + 18 * slot, 52));
        }
        this.addStandardInventorySlots(playerInventory, 8, 84);
        this.addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack moved = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack raw = slot.getItem();
            moved = raw.copy();
            if (index < PLAYER_INV_START) {
                if (!this.moveItemStackTo(raw, PLAYER_INV_START, PLAYER_INV_END, true)) {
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
        }
        return moved;
    }

    // --- Screen helpers -----------------------------------------------------

    /** Whether this menu is open on {@code catcher} (server side). */
    public boolean isFor(DriftCatcherBlockEntity catcher) {
        return this.container == catcher;
    }

    /** Stored energy, to the nearest thousandth of the capacity. */
    public int energy() {
        return (int) ((long) this.data.get(0) * DriftCatcherBlockEntity.ENERGY_CAPACITY / 1000L);
    }

    public DriftCatcherBlockEntity.Status status() {
        DriftCatcherBlockEntity.Status[] all = DriftCatcherBlockEntity.Status.values();
        return all[Math.floorMod(this.data.get(1), all.length)];
    }

    private static class OutputSlot extends Slot {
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
