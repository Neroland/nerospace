package za.co.neroland.nerospace.world.station.shipyard;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.fluid.NerospaceFluidStorage;
import za.co.neroland.nerospace.menu.FuelDepotMenu;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.rocket.RocketEntity;
import za.co.neroland.nerospace.rocket.StationRegistry;
import za.co.neroland.nerospace.rocket.StationRegistry.StationEntry;
import za.co.neroland.nerospace.rocket.StationVisitorSender;
import za.co.neroland.nerospace.world.station.ModuleKind;
import za.co.neroland.nerospace.world.station.StationModules;
import za.co.neroland.nerospace.world.station.StationServices;

/**
 * One tank of a Fuel Depot. Tanks that touch act as one: each keeps its own share of the rocket fuel, evened out twice
 * a second, and pipes, buckets and the screen see the sum. In a powered Fuel Depot module the first tank of the group
 * pumps the shared fuel into rockets docked at the station's pads. Rocket fuel only.
 */
public class FuelDepotTankBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    /** One bucket or canister, mB. */
    public static final int CONTAINER_MB = 1_000;
    public static final int SIZE = 1;
    public static final int DATA_COUNT = 6;
    private static final int WORK_TICKS = 10;
    private static final int[] SLOTS = {0};

    /** What the screen says about refuelling. */
    public enum Status { STORING, NO_STATION_POWER, STANDING_BY, REFUELLING }

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    /** This tank's own share, mB. Never cut when the capacity setting shrinks: it only stops taking more. */
    private int amount;
    private Status status = Status.STORING;
    private List<FuelDepotTankBlockEntity> group = List.of();
    private long groupedAt = Long.MIN_VALUE;

    /** The whole depot as one tank. */
    private final NerospaceFluidStorage depot = new NerospaceFluidStorage() {
        @Override
        public Fluid getFluid() {
            return getAmount() > 0 ? ModFluids.ROCKET_FUEL.get() : Fluids.EMPTY;
        }

        @Override
        public long getAmount() {
            long sum = 0;
            for (FuelDepotTankBlockEntity tank : group()) {
                sum += tank.amount;
            }
            return sum;
        }

        @Override
        public long getCapacity() {
            return (long) group().size() * NerospaceConfig.fuelDepotCapacityMb();
        }

        @Override
        public long fill(Fluid fluid, long max, boolean simulate) {
            if (max <= 0 || fluid != ModFluids.ROCKET_FUEL.get()) {
                return 0;
            }
            long left = max;
            for (FuelDepotTankBlockEntity tank : group()) {
                int moved = (int) Math.min(left, DepotRules.room(NerospaceConfig.fuelDepotCapacityMb(), tank.amount));
                if (!simulate) {
                    tank.setAmount(tank.amount + moved);
                }
                left -= moved;
            }
            return max - left;
        }

        @Override
        public long drain(long max, boolean simulate) {
            if (max <= 0) {
                return 0;
            }
            long left = max;
            for (FuelDepotTankBlockEntity tank : group()) {
                int moved = (int) Math.min(left, tank.amount);
                if (!simulate) {
                    tank.setAmount(tank.amount - moved);
                }
                left -= moved;
            }
            return max - left;
        }

        /** The exact earlier amount, also when the tanks held more than a lowered capacity setting allows. */
        @Override
        public void restore(Fluid fluid, long total) {
            List<FuelDepotTankBlockEntity> tanks = group();
            for (int i = 0; i < tanks.size(); i++) {
                tanks.get(i).setAmount(DepotRules.share(total, tanks.size(), i));
            }
        }
    };

    /** Synced: amount and capacity in 15-bit halves, number of tanks, status. */
    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> DepotRules.low(depot.getAmount());
                case 1 -> DepotRules.high(depot.getAmount());
                case 2 -> DepotRules.low(depot.getCapacity());
                case 3 -> DepotRules.high(depot.getCapacity());
                case 4 -> group().size();
                default -> group().get(0).status.ordinal();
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

    public FuelDepotTankBlockEntity(BlockPos pos, BlockState state) {
        super(ShipyardContent.FUEL_DEPOT_TANK_BE.get(), pos, state);
    }

    /** The whole depot this tank belongs to. */
    public NerospaceFluidStorage getTank() {
        return this.depot;
    }

    /** Adds one bucket or canister of fuel; true if all of it fitted. */
    public boolean tryFillContainer() {
        Fluid fuel = ModFluids.ROCKET_FUEL.get();
        return this.depot.fill(fuel, CONTAINER_MB, true) == CONTAINER_MB
                && this.depot.fill(fuel, CONTAINER_MB, false) == CONTAINER_MB;
    }

    /** Takes one bucket of fuel out; true if there was a whole one. */
    public boolean tryDrainBucket() {
        return this.depot.drain(CONTAINER_MB, true) == CONTAINER_MB
                && this.depot.drain(CONTAINER_MB, false) == CONTAINER_MB;
    }

    public int comparatorSignal() {
        return DepotRules.comparator(this.depot.getAmount(), this.depot.getCapacity());
    }

    private void setAmount(int value) {
        if (value != this.amount) {
            this.amount = value;
            setChanged();
        }
    }

    // --- The group ------------------------------------------------------------------------------

    /** The tanks that act as one with this one, itself included, in a fixed order. Loaded tanks only. */
    private List<FuelDepotTankBlockEntity> group() {
        if (this.level == null || this.level.isClientSide()) {
            return List.of(this);
        }
        long now = this.level.getGameTime();
        boolean stale = this.group.isEmpty() || now < this.groupedAt || now - this.groupedAt >= WORK_TICKS;
        if (!stale) {
            for (FuelDepotTankBlockEntity tank : this.group) {
                stale |= tank.isRemoved();
            }
        }
        if (stale) {
            this.group = findGroup(this.level);
            this.groupedAt = now;
        }
        return this.group;
    }

    private List<FuelDepotTankBlockEntity> findGroup(Level level) {
        List<FuelDepotTankBlockEntity> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<FuelDepotTankBlockEntity> open = new ArrayDeque<>();
        open.add(this);
        seen.add(this.worldPosition);
        while (!open.isEmpty() && found.size() < DepotRules.MAX_TANKS) {
            FuelDepotTankBlockEntity tank = open.poll();
            found.add(tank);
            for (Direction side : Direction.values()) {
                BlockPos next = tank.worldPosition.relative(side);
                if (seen.add(next) && level.isLoaded(next)
                        && level.getBlockEntity(next) instanceof FuelDepotTankBlockEntity other && !other.isRemoved()) {
                    open.add(other);
                }
            }
        }
        found.sort(Comparator.comparing(BlockEntity::getBlockPos));
        return List.copyOf(found);
    }

    /** Whether {@code player} may work this depot: anywhere outside a station, or as its member. */
    public boolean mayUse(ServerPlayer player) {
        return this.level instanceof ServerLevel server && StationServices.mayUse(server, this.worldPosition, player);
    }

    // --- Ticking --------------------------------------------------------------------------------

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel server) || server.getGameTime() % WORK_TICKS != 0L) {
            return;
        }
        ItemStack canister = this.items.get(0);
        if (isCanister(canister) && tryFillContainer()) {
            canister.shrink(1);
            setItem(0, canister.isEmpty() ? ItemStack.EMPTY : canister);
        }
        List<FuelDepotTankBlockEntity> tanks = group();
        if (tanks.get(0) != this) {
            return;
        }
        long total = this.depot.getAmount();
        int level04 = DepotRules.level(total, this.depot.getCapacity());
        for (int i = 0; i < tanks.size(); i++) {
            FuelDepotTankBlockEntity tank = tanks.get(i);
            tank.setAmount(DepotRules.share(total, tanks.size(), i));
            BlockState shown = tank.getBlockState();
            if (shown.hasProperty(FuelDepotTankBlock.LEVEL) && shown.getValue(FuelDepotTankBlock.LEVEL) != level04) {
                server.setBlock(tank.worldPosition, shown.setValue(FuelDepotTankBlock.LEVEL, level04),
                        Block.UPDATE_CLIENTS);
            }
        }
        this.status = refuel(server, tanks);
    }

    /** Shares one work step's fuel among the rockets docked at this depot's station. */
    private Status refuel(ServerLevel level, List<FuelDepotTankBlockEntity> tanks) {
        StationEntry station = null;
        for (FuelDepotTankBlockEntity tank : tanks) {
            station = StationServices.stationWith(level, tank.worldPosition, ModuleKind.FUEL_DEPOT);
            if (station != null) {
                break;
            }
        }
        if (station == null) {
            return Status.STORING;
        }
        if (StationModules.power(level, station) <= 0) {
            return Status.NO_STATION_POWER;
        }
        long budget = (long) NerospaceConfig.fuelDepotRefuelPerTick() * WORK_TICKS;
        Status result = Status.STANDING_BY;
        if (budget <= 0 || this.depot.getAmount() <= 0) {
            return result;
        }
        StationEntry home = station;
        AABB claim = new AABB(station.center()).inflate(StationRegistry.CLAIM_RADIUS, 32.0D,
                StationRegistry.CLAIM_RADIUS);
        for (RocketEntity rocket : level.getEntitiesOfClass(RocketEntity.class, claim,
                r -> r.isAlive() && !r.isLaunching() && !r.isDescending() && r.getFuel() < r.fuelCapacity()
                        && StationRegistry.inClaimBox(home, r.blockPosition())
                        && StationVisitorSender.onDock(level, r.blockPosition()))) {
            // Only what the rocket took leaves the tanks: nothing has to be put back.
            int offered = DepotRules.pumped(budget, this.depot.getAmount(), rocket.fuelCapacity() - rocket.getFuel());
            int taken = offered - rocket.addFuel(offered);
            this.depot.drain(taken, false);
            budget -= taken;
            if (taken > 0) {
                result = Status.REFUELLING;
                level.sendParticles(ParticleTypes.CLOUD, rocket.getX(), rocket.getY() + 0.3D, rocket.getZ(), 2,
                        0.3D, 0.1D, 0.3D, 0.0D);
                if (level.getGameTime() % 40L == 0L) {
                    level.playSound(null, rocket.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS,
                            0.35F, 0.9F);
                }
            }
            if (budget <= 0) {
                break;
            }
        }
        return result;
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
        output.putInt("Amount", this.amount);
        output.store("Canister", ItemStack.OPTIONAL_CODEC, this.items.get(0));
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
        this.amount = Math.max(0, input.getIntOr("Amount", 0));
        this.items.set(0, input.read("Canister", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
    }

    // --- MenuProvider ---------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.nerospace.fuel_depot_tank");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new FuelDepotMenu(containerId, playerInventory, this, this.dataAccess);
    }

    // --- WorldlyContainer: canisters in only --------------------------------------------------------

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return isCanister(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isCanister(stack);
    }

    /** Whether {@code stack} is a full rocket fuel canister. */
    public static boolean isCanister(ItemStack stack) {
        return stack.is(ModItems.ROCKET_FUEL_CANISTER.get());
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
