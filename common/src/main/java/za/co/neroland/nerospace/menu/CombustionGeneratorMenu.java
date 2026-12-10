package za.co.neroland.nerospace.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerospace.machine.CombustionGeneratorBlockEntity;
import za.co.neroland.nerospace.registry.ModMenuTypes;

/** Combustion Generator menu: 1 fuel slot + player inventory + synced energy/burn data. */
public class CombustionGeneratorMenu extends AbstractContainerMenu {

    private static final int MACHINE_SLOTS = CombustionGeneratorBlockEntity.SIZE;
    private final Container container;
    private final ContainerData data;

    /** Client constructor (dummy container/data; slots + data sync from the server). */
    public CombustionGeneratorMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(MACHINE_SLOTS), new SimpleContainerData(6));
    }

    public CombustionGeneratorMenu(int id, Inventory playerInventory, Container container, ContainerData data) {
        super(ModMenuTypes.COMBUSTION_GENERATOR.get(), id);
        checkContainerSize(container, MACHINE_SLOTS);
        this.container = container;
        this.data = data;

        //? if >=26.4 {
        /*this.addSlot(new Slot(container, CombustionGeneratorBlockEntity.FUEL_SLOT, 80, 46, Slot.Section.FUEL) {
        *///?} else {
        this.addSlot(new Slot(container, CombustionGeneratorBlockEntity.FUEL_SLOT, 80, 46) {
        //?}
            @Override
            public boolean mayPlace(ItemStack stack) {
                return CombustionGeneratorBlockEntity.fuelValue(stack) > 0;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                //? if >=26.4 {
                /*this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18, Slot.Section.INVENTORY));
                *///?} else {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
                //?}
            }
        }
        for (int col = 0; col < 9; col++) {
            //? if >=26.4 {
            /*this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142, Slot.Section.HOTBAR));
            *///?} else {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
            //?}
        }
        this.addDataSlots(data);
    }

    public int energy() {
        return this.data.get(0);
    }

    public int capacity() {
        return this.data.get(1);
    }

    /** Exact stored FE (synced as two 15-bit halves; ContainerData syncs shorts). */
    public int energyStored() {
        return (this.data.get(4) << 15) | (this.data.get(5) & 0x7FFF);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            int invStart = MACHINE_SLOTS;
            int invEnd = invStart + 36;
            if (index < invStart) {
                if (!this.moveItemStackTo(stack, invStart, invEnd, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, invStart, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }
}
