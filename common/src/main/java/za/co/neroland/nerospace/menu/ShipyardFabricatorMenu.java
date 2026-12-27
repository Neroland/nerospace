package za.co.neroland.nerospace.menu;

import net.minecraft.server.level.ServerLevel;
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
import za.co.neroland.nerospace.suit.SuitRateLimit;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardCosts.Part;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardCosts.Product;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardFabricatorBlockEntity;

/** The Shipyard Fabricator: twelve part slots, the finished item, and the buttons that choose and start a build. */
public class ShipyardFabricatorMenu extends AbstractContainerMenu {

    public static final int BUTTON_PREVIOUS = 0;
    public static final int BUTTON_NEXT = 1;
    public static final int BUTTON_BUILD = 2;
    public static final int PARTS_X = 8;
    public static final int PARTS_Y = 82;
    public static final int OUTPUT_X = 152;
    public static final int OUTPUT_Y = 91;
    public static final int INV_Y = 150;

    private static final int PRESSES_PER_SECOND = 8;
    private static final int INPUTS = ShipyardFabricatorBlockEntity.INPUTS;
    private static final int PLAYER_INV_START = ShipyardFabricatorBlockEntity.SIZE;
    private static final int PLAYER_INV_END = PLAYER_INV_START + 36;

    private final Container container;
    private final ContainerData data;
    private final SuitRateLimit presses = new SuitRateLimit();

    public ShipyardFabricatorMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(ShipyardFabricatorBlockEntity.SIZE),
                new SimpleContainerData(ShipyardFabricatorBlockEntity.DATA_COUNT));
    }

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    public ShipyardFabricatorMenu(int containerId, Inventory playerInventory, Container container,
            ContainerData data) {
        super(ModMenuTypes.SHIPYARD_FABRICATOR.get(), containerId);
        checkContainerSize(container, ShipyardFabricatorBlockEntity.SIZE);
        checkContainerDataCount(data, ShipyardFabricatorBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        for (int slot = 0; slot < INPUTS; slot++) {
            this.addSlot(new PartSlot(container, slot, PARTS_X + slot % 6 * 18, PARTS_Y + slot / 6 * 18));
        }
        this.addSlot(new OutputSlot(container, ShipyardFabricatorBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y));
        this.addStandardInventorySlots(playerInventory, 8, INV_Y);
        this.addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player) && (!(player instanceof ServerPlayer serverPlayer)
                || !(this.container instanceof ShipyardFabricatorBlockEntity machine) || machine.mayUse(serverPlayer));
    }

    /** Every press is checked again: the machine still stands in reach, the presser may work it, not too often. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer) || player.isSpectator()
                || !(this.container instanceof ShipyardFabricatorBlockEntity machine)
                || !(machine.getLevel() instanceof ServerLevel level) || !stillValid(player)
                || !this.presses.allow((int) level.getServer().overworld().getGameTime(), PRESSES_PER_SECOND)) {
            return false;
        }
        switch (id) {
            case BUTTON_PREVIOUS -> machine.selectNext(-1);
            case BUTTON_NEXT -> machine.selectNext(1);
            case BUTTON_BUILD -> machine.toggleBuild();
            default -> {
                return false;
            }
        }
        return true;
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
                : ShipyardFabricatorBlockEntity.isPart(raw) && this.moveItemStackTo(raw, 0, INPUTS, false);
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

    /** Stored energy, to the nearest thousandth of the capacity. */
    public int energy() {
        return (int) ((long) this.data.get(0) * ShipyardFabricatorBlockEntity.ENERGY_CAPACITY / 1000L);
    }

    public ShipyardFabricatorBlockEntity.Status status() {
        ShipyardFabricatorBlockEntity.Status[] all = ShipyardFabricatorBlockEntity.Status.values();
        return all[Math.floorMod(this.data.get(1), all.length)];
    }

    /** Build progress, thousandths. */
    public int progress() {
        return this.data.get(2);
    }

    public Product product() {
        Product[] all = Product.values();
        return all[Math.floorMod(this.data.get(3), all.length)];
    }

    public boolean running() {
        return this.data.get(4) != 0;
    }

    public int discount() {
        return this.data.get(5);
    }

    /** How many of {@code part} lie in the part slots. */
    public int have(Part part) {
        return ShipyardFabricatorBlockEntity.count(this.container, part);
    }

    private static class PartSlot extends Slot {
        PartSlot(Container container, int slot, int x, int y) {
            //? if >=26.4 {
            super(container, slot, x, y, Slot.Section.CONTAINER);
            //?} else {
            /*super(container, slot, x, y);
            *///?}
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return ShipyardFabricatorBlockEntity.isPart(stack);
        }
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
