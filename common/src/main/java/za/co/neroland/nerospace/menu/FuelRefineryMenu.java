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
import net.minecraft.world.item.Items;

import za.co.neroland.nerospace.machine.FuelRefineryBlockEntity;
import za.co.neroland.nerospace.registry.ModMenuTypes;

/**
 * Menu for the Fuel Refinery: a carbon slot + a catalyst slot, plus energy/fuel/progress data. The 2.0 slots
 * (oxidiser, raw ilmenite, titanium output) are added AFTER the player inventory, so the 1.x menu slot indices
 * (machine 0-1, player 2-37) never move.
 */
public class FuelRefineryMenu extends AbstractContainerMenu {

    private static final int CARBON_SLOT = 0;
    private static final int CATALYST_SLOT = 1;
    private static final int PLAYER_INV_START = 2;
    private static final int PLAYER_INV_END = PLAYER_INV_START + 36;
    private static final int OXIDISER_SLOT = PLAYER_INV_END;
    private static final int ILMENITE_SLOT = PLAYER_INV_END + 1;

    /** Screen positions of the 2.0 slots (the screen draws their frames). */
    public static final int ILMENITE_X = 8;
    public static final int TITANIUM_X = 30;
    public static final int OXIDISER_X = 128;
    public static final int EXTRA_SLOT_Y = 35;

    private final Container container;
    private final ContainerData data;

    public FuelRefineryMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(FuelRefineryBlockEntity.SIZE),
                new SimpleContainerData(FuelRefineryBlockEntity.DATA_COUNT));
    }

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    public FuelRefineryMenu(int containerId, Inventory playerInventory, Container container, ContainerData data) {
        super(ModMenuTypes.FUEL_REFINERY.get(), containerId);
        checkContainerSize(container, FuelRefineryBlockEntity.SIZE);
        checkContainerDataCount(data, FuelRefineryBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.addSlot(new FilterSlot(container, FuelRefineryBlockEntity.CARBON_SLOT, 56, 35));
        this.addSlot(new FilterSlot(container, FuelRefineryBlockEntity.CATALYST_SLOT, 104, 35));
        this.addStandardInventorySlots(playerInventory, 8, 84);
        this.addSlot(new FilterSlot(container, FuelRefineryBlockEntity.OXIDISER_SLOT, OXIDISER_X, EXTRA_SLOT_Y));
        this.addSlot(new FilterSlot(container, FuelRefineryBlockEntity.ILMENITE_SLOT, ILMENITE_X, EXTRA_SLOT_Y));
        this.addSlot(new OutputSlot(container, FuelRefineryBlockEntity.TITANIUM_SLOT, TITANIUM_X, EXTRA_SLOT_Y));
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
            if (index == CARBON_SLOT || index == CATALYST_SLOT || index >= OXIDISER_SLOT) {
                if (!this.moveItemStackTo(raw, PLAYER_INV_START, PLAYER_INV_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (this.container.canPlaceItem(FuelRefineryBlockEntity.OXIDISER_SLOT, raw)) {
                if (!this.moveItemStackTo(raw, OXIDISER_SLOT, OXIDISER_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (this.container.canPlaceItem(FuelRefineryBlockEntity.ILMENITE_SLOT, raw)) {
                if (!this.moveItemStackTo(raw, ILMENITE_SLOT, ILMENITE_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (raw.is(Items.BLAZE_POWDER)) {
                if (!this.moveItemStackTo(raw, CATALYST_SLOT, CATALYST_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (this.container.canPlaceItem(FuelRefineryBlockEntity.CARBON_SLOT, raw)) {
                if (!this.moveItemStackTo(raw, CARBON_SLOT, CARBON_SLOT + 1, false)) {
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

    public int getEnergy() {
        return this.data.get(0);
    }

    public int getMaxEnergy() {
        return this.data.get(1);
    }

    public int getFuel() {
        return this.data.get(2);
    }

    public int getFuelCapacity() {
        return this.data.get(3);
    }

    /** Exact stored FE (synced as two 15-bit halves; ContainerData syncs shorts). */
    public int energyStored() {
        return (this.data.get(6) << 15) | (this.data.get(7) & 0x7FFF);
    }

    /** Refining progress in permille (0 when idle). */
    public int progressPermille() {
        return getScaledProgress(1000);
    }

    /** True while a batch is in progress. */
    public boolean isRefining() {
        return this.data.get(4) > 0;
    }

    public int getScaledProgress(int pixels) {
        int max = this.data.get(5);
        int cur = this.data.get(4);
        return (max != 0 && cur != 0) ? cur * pixels / max : 0;
    }

    /** Take-only slot (refined titanium). */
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

    private static class FilterSlot extends Slot {
        FilterSlot(Container container, int slot, int x, int y) {
            //? if >=26.4 {
            super(container, slot, x, y, Slot.Section.CONTAINER);
            //?} else {
            /*super(container, slot, x, y);
            *///?}
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.container.canPlaceItem(this.getContainerSlot(), stack);
        }
    }
}
