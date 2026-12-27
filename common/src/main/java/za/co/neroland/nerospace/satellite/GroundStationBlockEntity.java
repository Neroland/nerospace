package za.co.neroland.nerospace.satellite;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.nerospace.menu.GroundStationMenu;

/** The Ground Station's tray: one slot for the satellite that goes up next. It stores nothing about any player. */
public class GroundStationBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    private static final int[] SLOTS = {0};

    private ItemStack tray = ItemStack.EMPTY;

    public GroundStationBlockEntity(BlockPos pos, BlockState state) {
        super(SatelliteContent.GROUND_STATION_BE.get(), pos, state);
    }

    private void trayChanged() {
        setChanged();
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        BlockState state = this.level.getBlockState(this.worldPosition);
        boolean lit = !this.tray.isEmpty();
        if (state.getBlock() instanceof GroundStationBlock && state.getValue(GroundStationBlock.LIT) != lit) {
            this.level.setBlock(this.worldPosition, state.setValue(GroundStationBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    // --- Menu --------------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.nerospace.ground_station");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new GroundStationMenu(containerId, inventory, this,
                player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
    }

    // --- Container ---------------------------------------------------------------------------

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return SatelliteContent.typeOf(stack) != null;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return this.tray.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.tray;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack out = this.tray.split(amount);
        if (!out.isEmpty()) {
            trayChanged();
        }
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack out = this.tray;
        this.tray = ItemStack.EMPTY;
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.tray = stack;
        trayChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return !this.isRemoved() && this.level == player.level() && player.distanceToSqr(
                this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        this.tray = ItemStack.EMPTY;
        setChanged();
    }

    // --- Saving ------------------------------------------------------------------------------

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
    //?} else if >=1.20.5 {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ValueOutput output = ValueOutput.of(tag, registries);
    *///?} else {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
        super.saveAdditional(tag);
        ValueOutput output = ValueOutput.of(tag, level == null ? net.minecraft.core.RegistryAccess.EMPTY : level.registryAccess());
    *///?}
        output.store("Tray", ItemStack.OPTIONAL_CODEC, this.tray);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
    //?} else if >=1.20.5 {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ValueInput input = ValueInput.of(tag, registries);
    *///?} else {
    /*@Override
    public void load(net.minecraft.nbt.CompoundTag tag) {
        super.load(tag);
        ValueInput input = ValueInput.of(tag, level == null ? net.minecraft.core.RegistryAccess.EMPTY : level.registryAccess());
    *///?}
        this.tray = input.read("Tray", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }
}
