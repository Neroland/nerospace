package za.co.neroland.nerospace.world.planet.belt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.tether.TetherRules;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.energy.EnergyBuffer;
import za.co.neroland.nerospace.menu.DriftCatcherMenu;
import za.co.neroland.nerospace.progression.StarGuideGrants;

/**
 * The Drift Catcher's works: every second it looks for the nearest {@link DrifterEntity drifter} within
 * {@value #RANGE} blocks, reels it in on power, breaks it at the claw and keeps the pieces in nine slots that pipes
 * and hoppers empty. One rock per {@value #COOLDOWN} ticks; with its store full or its power out it lets go.
 */
public class DriftCatcherBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    public static final int SIZE = 9;
    public static final int DATA_COUNT = 2;
    public static final int RANGE = 24;
    public static final int COOLDOWN = 200;
    public static final int ENERGY_CAPACITY = 40_000;
    /** Energy per tick while a rock is on the line. */
    public static final int ENERGY_PER_TICK = 40;
    private static final int MAX_INSERT = 400;
    private static final int SCAN_TICKS = 20;
    /** How close to the claw a rock is broken. */
    private static final double GRAB = 1.6D;
    private static final TetherRules.Spec LINE = new TetherRules.Spec(1.0D, RANGE + 8.0D, 0.03D, 0.35D);

    /** What the screen says. */
    public enum Status { IDLE, PULLING, NO_POWER, FULL }

    private static final int[] SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final EnergyBuffer energy = new EnergyBuffer(ENERGY_CAPACITY, MAX_INSERT, 0, this::setChanged);

    @Nullable
    private DrifterEntity target;
    private int cooldown;
    private Status status = Status.IDLE;

    /** Synced to the menu: [0]=energy, thousandths of the capacity, [1]=status. */
    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? (int) (energy.getAmount() * 1000L / ENERGY_CAPACITY) : status.ordinal();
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

    public DriftCatcherBlockEntity(BlockPos pos, BlockState state) {
        super(DerelictContent.DRIFT_CATCHER_BE.get(), pos, state);
    }

    public EnergyBuffer getEnergy() {
        return this.energy;
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (this.cooldown > 0) {
            this.cooldown--;
        }
        Vec3 claw = Vec3.atCenterOf(pos).add(0.0D, 1.2D, 0.0D);
        if (this.target != null && (this.target.isRemoved() || TetherRules.snapped(this.target.centre(), claw, LINE))) {
            this.target = null;
        }
        if (this.target == null && server.getGameTime() % SCAN_TICKS == 0L) {
            if (!hasRoom()) {
                this.status = Status.FULL;
            } else if (this.energy.getAmount() < ENERGY_PER_TICK) {
                this.status = Status.NO_POWER;
            } else {
                this.status = Status.IDLE;
                this.target = this.cooldown > 0 ? null : nearest(server, claw);
            }
        }
        if (this.target != null) {
            if (this.energy.getAmount() < ENERGY_PER_TICK) {
                this.target = null;
                this.status = Status.NO_POWER;
            } else {
                this.energy.consume(ENERGY_PER_TICK);
                this.status = Status.PULLING;
                pull(server, claw, this.target);
            }
        }
        boolean open = this.target != null;
        if (state.getValue(DriftCatcherBlock.OPEN) != open) {
            level.setBlock(pos, state.setValue(DriftCatcherBlock.OPEN, open), Block.UPDATE_ALL);
        }
    }

    private void pull(ServerLevel level, Vec3 claw, DrifterEntity rock) {
        Vec3 at = rock.centre();
        if (!TetherRules.arrived(at, claw, GRAB)) {
            rock.reel(TetherRules.reel(at, rock.drift().scale(0.9D), claw, LINE));
            if (level.getGameTime() % 4L == 0L) {
                Vec3 spark = claw.add(at.subtract(claw).scale(level.getRandom().nextDouble()));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, spark.x, spark.y, spark.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            return;
        }
        store(rock.loot());
        rock.breakUp(level, false);
        this.target = null;
        this.cooldown = NerospaceConfig.scaleInterval(COOLDOWN, NerospaceConfig.machineSpeedMultiplier());
        setChanged();
        ServerPlayer player = level.getServer().getPlayerList().getPlayers().stream()
                .filter(p -> p.containerMenu instanceof DriftCatcherMenu menu && menu.isFor(this)).findFirst().orElse(null);
        if (player != null) {
            StarGuideGrants.grant(player, "worlds/asteroid_belt/catcher");
        }
    }

    @Nullable
    private static DrifterEntity nearest(ServerLevel level, Vec3 claw) {
        DrifterEntity best = null;
        double distance = (double) RANGE * RANGE;
        for (DrifterEntity rock : level.getEntitiesOfClass(DrifterEntity.class,
                new AABB(claw, claw).inflate(RANGE), rock -> !rock.still())) {
            double d = rock.centre().distanceToSqr(claw);
            if (d < distance) {
                distance = d;
                best = rock;
            }
        }
        return best;
    }

    /** A free slot: enough for any rock, so that nothing is ever lost at the claw. */
    private boolean hasRoom() {
        return this.items.stream().anyMatch(ItemStack::isEmpty);
    }

    private void store(ItemStack stack) {
        for (int slot = 0; slot < SIZE && !stack.isEmpty(); slot++) {
            ItemStack held = this.items.get(slot);
            if (ItemStack.isSameItemSameComponents(held, stack)) {
                int moved = Math.min(stack.getCount(), held.getMaxStackSize() - held.getCount());
                held.grow(moved);
                stack.shrink(moved);
            }
        }
        for (int slot = 0; slot < SIZE && !stack.isEmpty(); slot++) {
            if (this.items.get(slot).isEmpty()) {
                this.items.set(slot, stack.copy());
                stack.setCount(0);
            }
        }
    }

    // --- Persistence --------------------------------------------------------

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
        output.putInt("Cooldown", this.cooldown);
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
        this.cooldown = input.getIntOr("Cooldown", 0);
    }

    // --- MenuProvider -------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.nerospace.drift_catcher");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new DriftCatcherMenu(containerId, playerInventory, this, this.dataAccess);
    }

    // --- WorldlyContainer: nine slots, out only ----------------------

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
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
