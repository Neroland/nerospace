package za.co.neroland.nerospace.menu;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerospace.registry.ModMenuTypes;
import za.co.neroland.nerospace.world.station.shipyard.DepotRules;
import za.co.neroland.nerospace.world.station.shipyard.FuelDepotTankBlockEntity;

/** A Fuel Depot's screen: one canister slot, what the joined tanks hold, and whether they are refuelling. */
public class FuelDepotMenu extends AbstractContainerMenu {

    public static final int CANISTER_X = 152;
    public static final int CANISTER_Y = 56;

    private static final int PLAYER_INV_START = FuelDepotTankBlockEntity.SIZE;
    private static final int PLAYER_INV_END = PLAYER_INV_START + 36;

    private final Container container;
    private final ContainerData data;

    public FuelDepotMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(FuelDepotTankBlockEntity.SIZE),
                new SimpleContainerData(FuelDepotTankBlockEntity.DATA_COUNT));
    }

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    public FuelDepotMenu(int containerId, Inventory playerInventory, Container container, ContainerData data) {
        super(ModMenuTypes.FUEL_DEPOT.get(), containerId);
        checkContainerSize(container, FuelDepotTankBlockEntity.SIZE);
        checkContainerDataCount(data, FuelDepotTankBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.addSlot(new CanisterSlot(container, 0, CANISTER_X, CANISTER_Y));
        this.addStandardInventorySlots(playerInventory, 8, 84);
        this.addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player) && (!(player instanceof ServerPlayer serverPlayer)
                || !(this.container instanceof FuelDepotTankBlockEntity tank) || tank.mayUse(serverPlayer));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack raw = slot.getItem();
        ItemStack moved = raw.copy();
        boolean done = index < PLAYER_INV_START
                ? this.moveItemStackTo(raw, PLAYER_INV_START, PLAYER_INV_END, true)
                : FuelDepotTankBlockEntity.isCanister(raw) && this.moveItemStackTo(raw, 0, PLAYER_INV_START, false);
        if (!done) {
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

    // --- Screen helpers -------------------------------------------------------------------------

    public int fuel() {
        return DepotRules.join(this.data.get(0), this.data.get(1));
    }

    public int capacity() {
        return DepotRules.join(this.data.get(2), this.data.get(3));
    }

    public int tanks() {
        return this.data.get(4);
    }

    public FuelDepotTankBlockEntity.Status status() {
        FuelDepotTankBlockEntity.Status[] all = FuelDepotTankBlockEntity.Status.values();
        return all[Math.floorMod(this.data.get(5), all.length)];
    }

    private static class CanisterSlot extends Slot {
        CanisterSlot(Container container, int slot, int x, int y) {
            //? if >=26.4 {
            super(container, slot, x, y, Slot.Section.CONTAINER);
            //?} else {
            /*super(container, slot, x, y);
            *///?}
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return FuelDepotTankBlockEntity.isCanister(stack);
        }
    }
}
