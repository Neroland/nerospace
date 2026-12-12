package za.co.neroland.nerospace.machine.bore;

import java.util.Set;
import java.util.HashSet;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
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
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.energy.EnergyBuffer;
import za.co.neroland.nerospace.energy.NerospaceEnergyStorage;
import za.co.neroland.nerospace.fluid.FluidTank;
import za.co.neroland.nerospace.fluid.NerospaceFluidStorage;
import za.co.neroland.nerospace.machine.quarry.MinerTier;
import za.co.neroland.nerospace.machine.quarry.MiningSupport;
import za.co.neroland.nerospace.module.MachineModules;
import za.co.neroland.nerospace.module.UpgradeModuleItem;
import za.co.neroland.nerospace.registry.ModBlockEntities;

/**
 * The Tunnel Bore's machine: bores a straight horizontal tunnel forward from the block's front face, slice by
 * slice (top row first, left to right), using the quarry's mining rules ({@link MiningSupport}): the same
 * harvest tool and modules, the same output buffer with auto-eject, the same liquid handling. It never loads a
 * chunk, stops at the world border and on claimed ground, and pauses (never losing items) when the buffer is full
 * or the power runs out. No player is recorded.
 *
 * <p>The container is {@code [modules 0..3][output 0..11]}: always four module slots so the client menu has one
 * layout for every tier; slots past the tier's {@link MinerTier#moduleSlots()} refuse every item.</p>
 */
public class TunnelBoreBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    public static final int MODULE_SLOTS = 4;
    public static final int OUTPUT_SLOTS = 12;
    public static final int OUTPUT_START = MODULE_SLOTS;
    public static final int CONTAINER_SIZE = MODULE_SLOTS + OUTPUT_SLOTS;
    public static final int ENERGY_BUFFER = 200_000;
    public static final int ENERGY_MAX_INSERT = 10_000;
    public static final int DATA_COUNT = 11;
    private static final int FLUID_CAPACITY = 16_000;
    /** Cells looked at per work step at most (air, skipped cells and liquids are free). */
    private static final int SCAN_BUDGET = 512;
    /** Liquid source blocks cleared per work step at most. */
    private static final int LIQUID_PER_CALL = 64;

    /** What the bore is doing; the ordinal is the menu's wire code. */
    public enum Status {
        RUNNING, NO_POWER, BUFFER_FULL, WAITING_CHUNK, CLAIMED, WORLD_BORDER, WRONG_PLANET, FINISHED;

        static Status byOrdinal(int ordinal) {
            Status[] values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : RUNNING;
        }
    }

    private final MinerTier tier;
    private final EnergyBuffer energy = new EnergyBuffer(ENERGY_BUFFER, ENERGY_MAX_INSERT, 0, this::setChanged);
    private final FluidTank fluidBuffer = new FluidTank(FLUID_CAPACITY, this::setChanged);
    private final NonNullList<ItemStack> output = NonNullList.withSize(OUTPUT_SLOTS, ItemStack.EMPTY);
    private final MachineModules modules;

    /** The slice being dug, 1 = the block in front of the bore. */
    private int depth = 1;
    /** The cell within the slice, 0 = top left. */
    private int cursor;
    private Status status = Status.RUNNING;
    /** Client-only: the drill head's spin for the renderer (eased from the {@code active} state; never saved). */
    public final BoreDrill.Spin drillSpin = new BoreDrill.Spin();

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                // Power as a per-mille: ContainerData syncs 16-bit shorts, so raw FE would wrap on the client.
                case 0 -> (int) (energy.getAmount() * 1000L / Math.max(1L, energy.getCapacity()));
                case 1 -> 1000;
                case 2 -> status.ordinal();
                case 3 -> (int) fluidBuffer.getAmount();
                case 4 -> (int) fluidBuffer.getCapacity();
                case 5 -> Math.min(depth - 1, maxLength());
                case 6 -> maxLength();
                case 7 -> tier.moduleSlots();
                case 8 -> (energy.getRaw() >> 15) & 0x7FFF; // exact FE, high 15 bits
                case 9 -> energy.getRaw() & 0x7FFF;         // exact FE, low 15 bits
                case 10 -> TunnelBoreBlockEntity.this.level == null ? 1
                        : MinerTier.requiredTier(TunnelBoreBlockEntity.this.level.dimension());
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // server-authoritative
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    @SuppressWarnings("this-escape") // setChanged callback only invoked after construction
    public TunnelBoreBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.TUNNEL_BORE.get(), pos, blockState);
        this.tier = blockState.getBlock() instanceof TunnelBoreBlock bore ? bore.tier() : MinerTier.TIER_1;
        this.modules = new MachineModules(MODULE_SLOTS, this::setChanged);
    }

    // --- Capability accessors ---------------------------------------------------

    public NerospaceEnergyStorage getEnergy() {
        return this.energy;
    }

    public NerospaceFluidStorage getTank() {
        return this.fluidBuffer;
    }

    public ContainerData getDataAccess() {
        return this.dataAccess;
    }

    public MinerTier tier() {
        return this.tier;
    }

    public Status status() {
        return this.status;
    }

    /** Blocks of tunnel already finished (whole slices). */
    public int finishedLength() {
        return Math.min(this.depth - 1, maxLength());
    }

    /** The tunnel length this bore digs: its tier's limit cut to the server setting. */
    public int maxLength() {
        return BoreGeometry.maxLength(this.tier.level(), NerospaceConfig.tunnelBoreMaxLength());
    }

    /** Fills the energy buffer (the creative gallery's demo power). */
    public void fillEnergy() {
        this.energy.setRaw(ENERGY_BUFFER);
        setChanged();
    }

    /** Sets a part charge (the creative gallery's demo power for a bore that must stop inside its wall). */
    public void fillEnergy(int amount) {
        this.energy.setRaw(Math.max(0, Math.min(ENERGY_BUFFER, amount)));
        setChanged();
    }

    /**
     * Claimed chunks along the tunnel that the player who placed this bore was allowed to work in at the time
     * (Core's {@link ClaimChecks#mayInteract}). Chunk positions only: no player id is kept. Every other claimed
     * chunk stops the bore.
     */
    private final Set<Long> authorisedChunks = new HashSet<>();

    /** Records which claimed chunks on the tunnel's path the placing player may dig in. Called once, on placement. */
    public void authoriseClaims(ServerLevel level, BlockPos pos, BlockState blockState, ServerPlayer player) {
        this.authorisedChunks.clear();
        if (!ClaimChecks.active()) {
            return;
        }
        Direction facing = blockState.hasProperty(TunnelBoreBlock.FACING)
                ? blockState.getValue(TunnelBoreBlock.FACING) : Direction.NORTH;
        int size = BoreGeometry.faceSize(this.tier.level());
        Set<Long> seen = new HashSet<>();
        for (int d = 1; d <= maxLength(); d++) {
            for (int corner : new int[] {0, size - 1, size * size - size, size * size - 1}) {
                int[] c = BoreGeometry.cell(pos.getX(), pos.getY(), pos.getZ(), facing.getStepX(), facing.getStepZ(),
                        size, d, corner);
                long chunk = chunkKey(c[0] >> 4, c[2] >> 4);
                if (!seen.add(chunk)) {
                    continue;
                }
                BlockPos probe = new BlockPos(c[0], c[1], c[2]);
                if (ClaimChecks.isProtected(level, probe) && ClaimChecks.mayInteract(player, level, probe)) {
                    this.authorisedChunks.add(chunk);
                }
            }
        }
        setChanged();
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return (chunkX & 0xFFFFFFFFL) | ((long) chunkZ << 32);
    }

    // --- Ticking ----------------------------------------------------------------

    public void tick(Level level, BlockPos pos, BlockState blockState) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!this.tier.canOperateIn(serverLevel.dimension())) {
            setStatus(Status.WRONG_PLANET);
        } else if (this.depth > maxLength()) {
            setStatus(Status.FINISHED);
        } else if (serverLevel.getGameTime()
                % MiningSupport.miningInterval(this.tier, this.modules, serverLevel.dimension()) == 0L) {
            mine(serverLevel, pos, blockState);
        }
        autoEject(serverLevel, pos);
        updateActive(serverLevel, pos, blockState);
    }

    private void mine(ServerLevel level, BlockPos pos, BlockState blockState) {
        Direction facing = blockState.hasProperty(TunnelBoreBlock.FACING)
                ? blockState.getValue(TunnelBoreBlock.FACING) : Direction.NORTH;
        int size = BoreGeometry.faceSize(this.tier.level());
        int cells = size * size;
        int max = maxLength();
        ItemStack tool = MiningSupport.miningTool(level, this.modules);
        boolean changed = false;
        int liquidCleared = 0;
        Status next = Status.RUNNING;

        for (int scanned = 0, processed = 0; processed < 1 && scanned < SCAN_BUDGET; scanned++) {
            if (this.cursor >= cells) {
                this.cursor = 0;
                this.depth++;
                changed = true;
            }
            if (this.depth > max) {
                next = Status.FINISHED;
                break;
            }
            int[] c = BoreGeometry.cell(pos.getX(), pos.getY(), pos.getZ(), facing.getStepX(), facing.getStepZ(),
                    size, this.depth, this.cursor);
            BlockPos target = new BlockPos(c[0], c[1], c[2]);
            if (level.isOutsideBuildHeight(target)) {
                this.cursor++;
                changed = true;
                continue;
            }
            if (!level.getWorldBorder().isWithinBounds(target)) {
                next = Status.WORLD_BORDER;
                break;
            }
            // Never load a chunk: wait until something else has it loaded.
            if (!level.hasChunk(c[0] >> 4, c[2] >> 4)) {
                next = Status.WAITING_CHUNK;
                break;
            }
            BlockState state = level.getBlockState(target);
            if (state.isAir() || state.hasBlockEntity()) {
                this.cursor++;
                changed = true;
                continue;
            }
            if (ClaimChecks.isProtected(level, target)
                    && !this.authorisedChunks.contains(chunkKey(c[0] >> 4, c[2] >> 4))) {
                next = Status.CLAIMED;
                break;
            }
            FluidState fluidState = state.getFluidState();
            if (state.getBlock() instanceof LiquidBlock && fluidState.isSource()) {
                MiningSupport.absorbSource(this.fluidBuffer, fluidState, this.modules.evaporator());
                level.removeBlock(target, false);
                this.cursor++;
                changed = true;
                if (++liquidCleared >= LIQUID_PER_CALL) {
                    break;
                }
                continue;
            }
            if (state.getDestroySpeed(level, target) < 0.0F) {
                this.cursor++;
                changed = true;
                continue;
            }
            int cost = BoreGeometry.energyPerBlock(this.depth, this.modules.energyMultiplier());
            if (this.energy.getAmount() < cost) {
                next = Status.NO_POWER;
                break;
            }
            List<ItemStack> drops = Block.getDrops(state, level, target, null, null, tool);
            if (!MiningSupport.acceptAll(this.output, 0, OUTPUT_SLOTS, drops)) {
                next = Status.BUFFER_FULL;
                break;
            }
            level.removeBlock(target, false);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                    target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.0);
            this.energy.consume(cost);
            this.cursor++;
            processed++;
            changed = true;
        }
        setStatus(next);
        if (changed) {
            setChanged();
        }
    }

    private void setStatus(Status next) {
        if (this.status != next) {
            this.status = next;
            setChanged();
        }
    }

    private void updateActive(ServerLevel level, BlockPos pos, BlockState blockState) {
        if (!blockState.hasProperty(TunnelBoreBlock.ACTIVE)) {
            return;
        }
        boolean active = this.status == Status.RUNNING;
        if (blockState.getValue(TunnelBoreBlock.ACTIVE) != active) {
            level.setBlock(pos, blockState.setValue(TunnelBoreBlock.ACTIVE, active), Block.UPDATE_ALL);
        }
    }

    // --- Auto-eject (items → adjacent containers, fluid → adjacent fluid stores) ---

    private void autoEject(ServerLevel level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            if (level.getBlockEntity(pos.relative(dir)) instanceof Container target
                    && !(target instanceof TunnelBoreBlockEntity)) {
                MiningSupport.ejectInto(this.output, 0, OUTPUT_SLOTS, target);
                setChanged();
            }
        }
        if (MiningSupport.pushFluid(level, pos, this.fluidBuffer)) {
            setChanged();
        }
    }

    // --- Persistence ------------------------------------------------------------

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
    //?} else if >=1.20.5 {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ValueOutput out = ValueOutput.of(tag, registries);
    *///?} else {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
        super.saveAdditional(tag);
        ValueOutput out = ValueOutput.of(tag, level == null ? net.minecraft.core.RegistryAccess.EMPTY : level.registryAccess());
    *///?}
        out.putInt("Energy", this.energy.getRaw());
        out.putString("Fluid", BuiltInRegistries.FLUID.getKey(this.fluidBuffer.getRawFluid()).toString());
        out.putInt("FluidAmount", this.fluidBuffer.getRawAmount());
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            out.store("Out" + i, ItemStack.OPTIONAL_CODEC, this.output.get(i));
        }
        this.modules.save(out);
        out.putInt("Depth", this.depth);
        out.putInt("Cursor", this.cursor);
        out.putString("BoreStatus", this.status.name());
        out.putInt("ClaimChunks", this.authorisedChunks.size());
        int k = 0;
        for (long chunk : this.authorisedChunks) {
            out.putLong("ClaimChunk" + k++, chunk);
        }
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
    //?} else if >=1.20.5 {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ValueInput in = ValueInput.of(tag, registries);
    *///?} else {
    /*@Override
    public void load(net.minecraft.nbt.CompoundTag tag) {
        super.load(tag);
        ValueInput in = ValueInput.of(tag, level == null ? net.minecraft.core.RegistryAccess.EMPTY : level.registryAccess());
    *///?}
        this.energy.setRaw(in.getIntOr("Energy", 0));
        Fluid fluid = BuiltInRegistries.FLUID.getValue(Identifier.parse(in.getStringOr("Fluid", "minecraft:empty")));
        this.fluidBuffer.setRaw(fluid, in.getIntOr("FluidAmount", 0));
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            this.output.set(i, in.read("Out" + i, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        this.modules.load(in);
        this.depth = Math.max(1, in.getIntOr("Depth", 1));
        this.cursor = Math.max(0, in.getIntOr("Cursor", 0));
        this.status = parseStatus(in.getStringOr("BoreStatus", Status.RUNNING.name()));
        this.authorisedChunks.clear();
        int claimChunks = Math.max(0, Math.min(64, in.getIntOr("ClaimChunks", 0)));
        for (int k = 0; k < claimChunks; k++) {
            this.authorisedChunks.add(in.getLongOr("ClaimChunk" + k, 0L));
        }
    }

    private static Status parseStatus(String name) {
        try {
            return Status.valueOf(name);
        } catch (IllegalArgumentException ex) {
            return Status.RUNNING;
        }
    }

    // --- MenuProvider -----------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.nerospace.tunnel_bore");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new TunnelBoreMenu(containerId, playerInventory, this, this.dataAccess);
    }

    // --- WorldlyContainer ([modules 0..3], [output 0..11]) ----------------------

    @Override
    public int[] getSlotsForFace(Direction side) {
        int[] slots = new int[CONTAINER_SIZE];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= OUTPUT_START; // output slots only
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        // Module slots past the tier's count stay closed; output slots are take-only.
        return slot < this.tier.moduleSlots() && UpgradeModuleItem.isModule(stack);
    }

    private NonNullList<ItemStack> routeList(int slot) {
        return slot < MODULE_SLOTS ? this.modules.items() : this.output;
    }

    private static int routeIndex(int slot) {
        return slot < MODULE_SLOTS ? slot : slot - OUTPUT_START;
    }

    @Override
    public int getContainerSize() {
        return CONTAINER_SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.output) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        for (ItemStack stack : this.modules.items()) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return routeList(slot).get(routeIndex(slot));
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack r = ContainerHelper.removeItem(routeList(slot), routeIndex(slot), amount);
        if (!r.isEmpty()) {
            this.setChanged();
        }
        return r;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(routeList(slot), routeIndex(slot));
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        routeList(slot).set(routeIndex(slot), stack);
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
        this.output.clear();
        this.modules.items().clear();
    }
}
