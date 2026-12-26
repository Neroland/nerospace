package za.co.neroland.nerospace.world.station.shipyard;

import java.util.Arrays;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.energy.EnergyBuffer;
import za.co.neroland.nerospace.menu.ShipyardFabricatorMenu;
import za.co.neroland.nerospace.world.station.ModuleKind;
import za.co.neroland.nerospace.world.station.StationServices;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardCosts.Part;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardCosts.Product;

/**
 * The Shipyard Fabricator's works. A build is chosen and started on its screen; the parts lie in twelve slots and stay
 * there until the build is done, when they are taken and the finished item is put out in one step, so nothing is lost
 * if the block, its power or the station fails on the way. It runs only inside a powered Shipyard module.
 */
public class ShipyardFabricatorBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    public static final int INPUTS = 12;
    public static final int OUTPUT = INPUTS;
    public static final int SIZE = INPUTS + 1;
    public static final int DATA_COUNT = 6;
    public static final int ENERGY_CAPACITY = 200_000;
    /** Energy per tick while building. */
    public static final int ENERGY_PER_TICK = 100;
    private static final int MAX_INSERT = 2_000;
    private static final int YARD_CHECK_TICKS = 20;

    /** What the screen says, in the order the checks are made. */
    public enum Status { NOT_IN_YARD, NO_STATION_POWER, OUTPUT_FULL, MISSING_PARTS, NO_ENERGY, READY, BUILDING }

    private static final int[] SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, OUTPUT};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final EnergyBuffer energy = new EnergyBuffer(ENERGY_CAPACITY, MAX_INSERT, 0, this::setChanged);

    private Product product = Product.ROCKET_TIER_1;
    private boolean running;
    private int progress;
    private Status status = Status.NOT_IN_YARD;
    /** Null while the yard is fine, else what is wrong with it; looked at every {@value #YARD_CHECK_TICKS} ticks. */
    @Nullable
    private Status yardFault = Status.NOT_IN_YARD;
    private int yardCheck;

    /** Synced: energy and progress in thousandths, status, product, running, discount percent. */
    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> (int) (energy.getAmount() * 1000L / ENERGY_CAPACITY);
                case 1 -> status.ordinal();
                case 2 -> (int) Math.min(1000L, progress * 1000L / buildTicks());
                case 3 -> product.ordinal();
                case 4 -> running ? 1 : 0;
                default -> NerospaceConfig.shipyardDiscountPercent();
            };
        }

        @Override
        public void set(int index, int value) {
            // Server values only.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public ShipyardFabricatorBlockEntity(BlockPos pos, BlockState state) {
        super(ShipyardContent.SHIPYARD_FABRICATOR_BE.get(), pos, state);
    }

    public EnergyBuffer getEnergy() {
        return this.energy;
    }

    // --- Products -------------------------------------------------------------------------------

    /** The item a product or part names, or null when it is not registered. */
    @Nullable
    public static Item item(String path) {
        return BuiltInRegistries.ITEM.getOptional(path.indexOf(':') >= 0 ? Identifier.parse(path)
                        : Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, path))
                .orElse(null);
    }

    /** Which products exist in this game: the item and every part of it are registered. */
    public static boolean[] offered() {
        Product[] all = Product.values();
        boolean[] out = new boolean[all.length];
        for (int i = 0; i < all.length; i++) {
            out[i] = offered(all[i]);
        }
        return out;
    }

    private static boolean offered(Product product) {
        return item(product.item()) != null
                && product.parts().stream().allMatch(part -> item(part.item()) != null);
    }

    /** Whether {@code stack} counts as {@code part}. */
    public static boolean matches(ItemStack stack, Part part) {
        if (stack.isEmpty()) {
            return false;
        }
        Item exact = item(part.item());
        if (exact != null && stack.is(exact)) {
            return true;
        }
        return !part.tag().isEmpty()
                && stack.is(TagKey.create(Registries.ITEM, Identifier.parse(part.tag())));
    }

    /** Whether any product uses {@code stack}; what a player may put in the part slots. */
    public static boolean isPart(ItemStack stack) {
        return Arrays.stream(Product.values()).anyMatch(p -> p.parts().stream().anyMatch(part -> matches(stack, part)));
    }

    /** How many of {@code part} lie in the first {@value #INPUTS} slots of {@code container}. */
    public static int count(net.minecraft.world.Container container, Part part) {
        int n = 0;
        for (int slot = 0; slot < INPUTS; slot++) {
            ItemStack stack = container.getItem(slot);
            if (matches(stack, part)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    // --- Screen buttons (the menu has checked the sender) -------------------------------------------

    /** Turns to the next product that exists; a running build is stopped and its parts stay where they are. */
    public void selectNext(int step) {
        int next = ShipyardCosts.step(this.product.ordinal(), step, offered());
        if (next != this.product.ordinal()) {
            this.product = Product.values()[next];
            this.running = false;
            this.progress = 0;
            setChanged();
        }
    }

    /** Starts the chosen build, or stops it. */
    public void toggleBuild() {
        this.running = !this.running && offered(this.product);
        this.progress = 0;
        setChanged();
    }

    /** Whether {@code player} may work this machine now. */
    public boolean mayUse(ServerPlayer player) {
        return this.level instanceof ServerLevel server && StationServices.mayUse(server, this.worldPosition, player);
    }

    // --- Ticking --------------------------------------------------------------------------------

    private int buildTicks() {
        return Math.max(1, NerospaceConfig.scaleInterval(this.product.ticks(),
                NerospaceConfig.machineSpeedMultiplier()));
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (--this.yardCheck <= 0) {
            this.yardCheck = YARD_CHECK_TICKS;
            this.yardFault = StationServices.poweredModuleAt(server, pos, ModuleKind.SHIPYARD) ? null
                    : StationServices.stationWith(server, pos, ModuleKind.SHIPYARD) == null ? Status.NOT_IN_YARD
                    : Status.NO_STATION_POWER;
        }
        this.status = check();
        if (this.status == Status.READY && this.running) {
            this.status = Status.BUILDING;
            this.energy.consume(ENERGY_PER_TICK);
            if (++this.progress >= buildTicks()) {
                finish(server, pos);
            } else if (this.progress % 10 == 0) {
                effects(server, pos, state);
            }
        } else if (this.status == Status.MISSING_PARTS && this.progress != 0) {
            this.progress = 0;
            setChanged();
        }
        boolean lit = this.status == Status.BUILDING;
        if (state.getValue(ShipyardFabricatorBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(ShipyardFabricatorBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    private Status check() {
        if (this.yardFault != null) {
            return this.yardFault;
        }
        if (!this.items.get(OUTPUT).isEmpty()) {
            return Status.OUTPUT_FULL;
        }
        List<Part> parts = this.product.parts();
        int[] have = new int[parts.size()];
        for (int i = 0; i < have.length; i++) {
            have[i] = count(this, parts.get(i));
        }
        if (!offered(this.product) || !ShipyardCosts.covers(this.product, have,
                NerospaceConfig.shipyardDiscountPercent())) {
            return Status.MISSING_PARTS;
        }
        return this.energy.getAmount() < ENERGY_PER_TICK ? Status.NO_ENERGY : Status.READY;
    }

    /** Takes the parts and puts the finished item out. {@link #check} has just found both possible. */
    private void finish(ServerLevel level, BlockPos pos) {
        Item built = item(this.product.item());
        if (built == null) {
            return;
        }
        int discount = NerospaceConfig.shipyardDiscountPercent();
        for (Part part : this.product.parts()) {
            int left = ShipyardCosts.needed(part, discount);
            for (int slot = 0; slot < INPUTS && left > 0; slot++) {
                ItemStack stack = this.items.get(slot);
                if (matches(stack, part)) {
                    int taken = Math.min(left, stack.getCount());
                    stack.shrink(taken);
                    left -= taken;
                    if (stack.isEmpty()) {
                        this.items.set(slot, ItemStack.EMPTY);
                    }
                }
            }
        }
        this.items.set(OUTPUT, new ItemStack(built));
        this.running = false;
        this.progress = 0;
        setChanged();
        level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8F, 0.8F);
    }

    private static void effects(ServerLevel level, BlockPos pos, BlockState state) {
        Direction front = state.getValue(ShipyardFabricatorBlock.FACING);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D + front.getStepX() * 0.6D,
                pos.getY() + 0.8D, pos.getZ() + 0.5D + front.getStepZ() * 0.6D, 2, 0.15D, 0.1D, 0.15D, 0.02D);
    }

    // --- Persistence ----------------------------------------------------------------------------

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
        for (int slot = 0; slot < SIZE; slot++) {
            output.store("Item" + slot, ItemStack.OPTIONAL_CODEC, this.items.get(slot));
        }
        output.putInt("Energy", this.energy.getRaw());
        output.putString("Product", this.product.item());
        output.putInt("Running", this.running ? 1 : 0);
        output.putInt("Progress", this.progress);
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
        for (int slot = 0; slot < SIZE; slot++) {
            this.items.set(slot, input.read("Item" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        this.energy.setRaw(input.getIntOr("Energy", 0));
        String chosen = input.getStringOr("Product", "");
        this.product = Arrays.stream(Product.values()).filter(p -> p.item().equals(chosen)).findFirst()
                .orElse(Product.ROCKET_TIER_1);
        this.running = input.getIntOr("Running", 0) != 0;
        this.progress = Math.max(0, input.getIntOr("Progress", 0));
    }

    // --- MenuProvider ---------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.nerospace.shipyard_fabricator");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ShipyardFabricatorMenu(containerId, playerInventory, this, this.dataAccess);
    }

    // --- WorldlyContainer: the chosen build's parts in, the finished item out -----------------------

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT;
    }

    /** Pipes and hoppers bring only what the chosen build still needs. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot >= INPUTS) {
            return false;
        }
        int discount = NerospaceConfig.shipyardDiscountPercent();
        for (Part part : this.product.parts()) {
            if (matches(stack, part)) {
                return count(this, part) < ShipyardCosts.needed(part, discount);
            }
        }
        return false;
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return this.items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack r = ContainerHelper.removeItem(this.items, slot, amount);
        if (!r.isEmpty()) {
            this.setChanged();
        }
        return r;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        this.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr(this.worldPosition.getX() + 0.5,
                this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }
}
