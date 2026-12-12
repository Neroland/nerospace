package za.co.neroland.nerospace.machine.bore;

import java.util.Set;
import java.util.HashSet;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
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
import za.co.neroland.nerospace.machine.quarry.QuarryFrameBlock;
import za.co.neroland.nerospace.module.MachineModules;
import za.co.neroland.nerospace.module.UpgradeModuleItem;
import za.co.neroland.nerospace.registry.ModBlockEntities;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModItems;

/**
 * The Tunnel Bore's machine: bores a straight horizontal tunnel forward from the block's front face, slice by
 * slice (top row first, left to right), using the quarry's mining rules ({@link MiningSupport}): the same
 * harvest tool and modules, the same output buffer with auto-eject, the same liquid handling. It never loads a
 * chunk, stops at the world border and on claimed ground, and pauses (never losing items) when the buffer is full
 * or the power runs out. No player is recorded.
 *
 * <p>Like the quarry, it first needs a frame ring of Frame Casing ({@link QuarryFrameBlock}) round the tunnel mouth,
 * in the plane of slice 1 ({@link BoreGeometry#frameCell}): it builds the ring from its frame slot one casing at a
 * time, adopts a complete hand-built ring at once, re-checks it while digging and, when a casing is broken, rebuilds
 * from stock or pauses ("frame incomplete") until the ring is whole again. A finished tunnel reclaims the ring into
 * the frame slot; breaking the bore leaves the ring to crumble, as a broken quarry does.</p>
 *
 * <p>The container is {@code [frame 0][modules 1..4][output 5..16]}, the quarry's order: always four module slots so
 * the client menu has one layout for every tier; slots past the tier's {@link MinerTier#moduleSlots()} refuse every
 * item. Every slot is saved under its own name, so the layout is free of the save format.</p>
 */
public class TunnelBoreBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    public static final int FRAME_SLOT = 0;
    public static final int FRAME_SLOTS = 1;
    public static final int MODULE_START = FRAME_SLOTS;
    public static final int MODULE_SLOTS = 4;
    public static final int OUTPUT_SLOTS = 12;
    public static final int OUTPUT_START = MODULE_START + MODULE_SLOTS;
    public static final int CONTAINER_SIZE = OUTPUT_START + OUTPUT_SLOTS;
    public static final int ENERGY_BUFFER = 200_000;
    public static final int ENERGY_MAX_INSERT = 10_000;
    public static final int DATA_COUNT = 12;
    /** The quarry's frame pace: one casing every 10 ticks, and the ring re-checked every 20 while digging. */
    private static final int FRAME_BUILD_INTERVAL = 10;
    private static final int FRAME_BLOCKS_PER_STEP = 1;
    private static final int FRAME_CHECK_INTERVAL = 20;
    /** How often (server ticks) the bore pushes its dig state to clients for the mining head, as the quarry does. */
    private static final int RENDER_SYNC_INTERVAL = 4;
    private static final int FLUID_CAPACITY = 16_000;
    /** Cells looked at per work step at most (air, skipped cells and liquids are free). */
    private static final int SCAN_BUDGET = 512;
    /** Liquid source blocks cleared per work step at most. */
    private static final int LIQUID_PER_CALL = 64;

    /** What the bore is doing; the ordinal is the menu's wire code (new values go at the end). */
    public enum Status {
        RUNNING, NO_POWER, BUFFER_FULL, WAITING_CHUNK, CLAIMED, WORLD_BORDER, WRONG_PLANET, FINISHED,
        BUILDING_FRAME, NEED_MATERIAL, FRAME_INCOMPLETE;

        static Status byOrdinal(int ordinal) {
            Status[] values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : RUNNING;
        }
    }

    private final MinerTier tier;
    private final EnergyBuffer energy = new EnergyBuffer(ENERGY_BUFFER, ENERGY_MAX_INSERT, 0, this::setChanged);
    private final FluidTank fluidBuffer = new FluidTank(FLUID_CAPACITY, this::setChanged);
    private final NonNullList<ItemStack> output = NonNullList.withSize(OUTPUT_SLOTS, ItemStack.EMPTY);
    private final NonNullList<ItemStack> frame = NonNullList.withSize(FRAME_SLOTS, ItemStack.EMPTY);
    private final MachineModules modules;

    /** The slice being dug, 1 = the block in front of the bore. */
    private int depth = 1;
    /** The cell within the slice, 0 = top left. */
    private int cursor;
    private Status status = Status.BUILDING_FRAME;
    /** Whether the frame ring stands complete (the bore digs only then). */
    private boolean frameBuilt;
    /** Whether the ring was complete once and then broken (a missing casing then reads "frame incomplete"). */
    private boolean frameBroken;
    /** The next ring cell the builder looks at. */
    private int frameIndex;

    /** Client-only: the mining head's eased position in the renderer's bore space (see TunnelBoreRenderer). */
    public double dispX;
    public double dispY;
    public double dispZ;
    /** Client-only: the previous tick's eased position, for sub-tick interpolation. */
    public double prevDispX;
    public double prevDispY;
    public double prevDispZ;
    public boolean dispInit;
    /** Client-only: game time of the last per-tick ease (FPS-independent). */
    public long lastDispTick = Long.MIN_VALUE;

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
                case 11 -> BoreGeometry.frameCells(BoreGeometry.faceSize(tier.level()));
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

    // --- Renderer accessors (the mining head reads the synced dig state) ----------------

    /** The slice being dug (1 = in front of the bore); past {@link #maxLength()} once finished. */
    public int renderDepth() {
        return this.depth;
    }

    /** The cell being dug within the slice (0 = top left). */
    public int renderCursor() {
        return this.cursor;
    }

    public boolean renderFrameBuilt() {
        return this.frameBuilt;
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
        // The frame ring reaches one block past the face on every side: its corners may sit in another chunk.
        int ring = BoreGeometry.frameCells(size);
        for (int corner : new int[] {0, size + 1, 2 * (size + 1), 3 * (size + 1)}) {
            int[] c = BoreGeometry.frameCell(pos.getX(), pos.getY(), pos.getZ(), facing.getStepX(), facing.getStepZ(),
                    size, corner % ring);
            long chunk = chunkKey(c[0] >> 4, c[2] >> 4);
            if (!seen.add(chunk)) {
                continue;
            }
            BlockPos probe = new BlockPos(c[0], c[1], c[2]);
            if (ClaimChecks.isProtected(level, probe) && ClaimChecks.mayInteract(player, level, probe)) {
                this.authorisedChunks.add(chunk);
            }
        }
        setChanged();
    }

    private boolean claimRefuses(ServerLevel level, BlockPos target) {
        return ClaimChecks.isProtected(level, target)
                && !this.authorisedChunks.contains(chunkKey(target.getX() >> 4, target.getZ() >> 4));
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return (chunkX & 0xFFFFFFFFL) | ((long) chunkZ << 32);
    }

    // --- Ticking ----------------------------------------------------------------

    public void tick(Level level, BlockPos pos, BlockState blockState) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        long time = serverLevel.getGameTime();
        if (!this.tier.canOperateIn(serverLevel.dimension())) {
            setStatus(Status.WRONG_PLANET);
        } else if (this.depth > maxLength()) {
            finish(serverLevel);
        } else if (!this.frameBuilt) {
            if (time % FRAME_BUILD_INTERVAL == 0L) {
                buildFrame(serverLevel, pos, blockState);
            }
        } else if (time % FRAME_CHECK_INTERVAL == 0L && !frameIntact(serverLevel, pos, blockState, true)) {
            onFrameBroken();
        } else if (time % MiningSupport.miningInterval(this.tier, this.modules, serverLevel.dimension()) == 0L) {
            mine(serverLevel, pos, blockState);
        }
        autoEject(serverLevel, pos);
        updateActive(serverLevel, pos, blockState);
        // Push a throttled render snapshot (depth, cursor, status and frame state ride the update tag) so the mining
        // head tracks the dig, as the quarry's does. A finished bore is static (its last state is pushed once from
        // finish()).
        if (this.status != Status.FINISHED && time % RENDER_SYNC_INTERVAL == 0L) {
            serverLevel.sendBlockUpdated(pos, blockState, blockState, Block.UPDATE_CLIENTS);
        }
    }

    // --- Client sync (the dig state rides the block-entity update packet, as the quarry's does) -----------

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    //? if >=26.4 {
    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
    //?} else if >=1.20.5 {
    /*@Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
    *///?} else {
    /*@Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }
    *///?}

    // --- Frame ring ---------------------------------------------------------------

    private static Direction facingOf(BlockState blockState) {
        return blockState.hasProperty(TunnelBoreBlock.FACING)
                ? blockState.getValue(TunnelBoreBlock.FACING) : Direction.NORTH;
    }

    private BlockPos frameCellPos(BlockPos pos, Direction facing, int size, int index) {
        int[] c = BoreGeometry.frameCell(pos.getX(), pos.getY(), pos.getZ(), facing.getStepX(), facing.getStepZ(),
                size, index);
        return new BlockPos(c[0], c[1], c[2]);
    }

    /**
     * Ring cells the builder leaves alone, as the quarry's does: the bore's own block, block entities and (so the
     * ring never replaces bedrock) unbreakable blocks; also cells outside the build height.
     */
    private boolean skippedFrameCell(ServerLevel level, BlockPos cell, BlockState existing) {
        return cell.equals(this.worldPosition) || level.isOutsideBuildHeight(cell) || existing.hasBlockEntity()
                || existing.getDestroySpeed(level, cell) < 0.0F;
    }

    /**
     * Whether every ring cell holds a frame block, apart from the cells the builder skips. Never loads a chunk: a cell
     * in an unloaded chunk counts as whole when {@code unloadedIsWhole} (the check while digging), else as missing.
     */
    private boolean frameIntact(ServerLevel level, BlockPos pos, BlockState blockState, boolean unloadedIsWhole) {
        Direction facing = facingOf(blockState);
        int size = BoreGeometry.faceSize(this.tier.level());
        int ring = BoreGeometry.frameCells(size);
        for (int i = 0; i < ring; i++) {
            BlockPos cell = frameCellPos(pos, facing, size, i);
            if (!level.hasChunk(cell.getX() >> 4, cell.getZ() >> 4)) {
                if (unloadedIsWhole) {
                    continue;
                }
                return false;
            }
            BlockState existing = level.getBlockState(cell);
            if (existing.getBlock() instanceof QuarryFrameBlock || skippedFrameCell(level, cell, existing)) {
                continue;
            }
            return false;
        }
        return true;
    }

    private void buildFrame(ServerLevel level, BlockPos pos, BlockState blockState) {
        // A complete ring (hand-built, or rebuilt by hand after a break) is adopted at once.
        if (frameIntact(level, pos, blockState, false)) {
            adoptFrame(level, pos, blockState);
            return;
        }
        Direction facing = facingOf(blockState);
        int size = BoreGeometry.faceSize(this.tier.level());
        int ring = BoreGeometry.frameCells(size);
        if (this.frameIndex >= ring) {
            this.frameIndex = 0; // a pass ended with the ring still open (a cell was lost meanwhile): go round again
        }
        int placed = 0;
        boolean changed = false;
        Status next = Status.BUILDING_FRAME;
        while (this.frameIndex < ring && placed < FRAME_BLOCKS_PER_STEP) {
            BlockPos cell = frameCellPos(pos, facing, size, this.frameIndex);
            if (level.isOutsideBuildHeight(cell)) {
                this.frameIndex++;
                continue;
            }
            if (!level.getWorldBorder().isWithinBounds(cell)) {
                next = Status.WORLD_BORDER;
                break;
            }
            // Never load a chunk: wait until something else has it loaded.
            if (!level.hasChunk(cell.getX() >> 4, cell.getZ() >> 4)) {
                next = Status.WAITING_CHUNK;
                break;
            }
            BlockState existing = level.getBlockState(cell);
            if (existing.getBlock() instanceof QuarryFrameBlock || skippedFrameCell(level, cell, existing)) {
                this.frameIndex++;
                continue;
            }
            // The ring follows the dig's claim rule: no casing where the bore could not dig.
            if (claimRefuses(level, cell)) {
                next = Status.CLAIMED;
                break;
            }
            ItemStack casing = this.frame.get(FRAME_SLOT);
            if (casing.isEmpty()) {
                next = this.frameBroken ? Status.FRAME_INCOMPLETE : Status.NEED_MATERIAL;
                break;
            }
            level.setBlock(cell, ModBlocks.QUARRY_FRAME.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            casing.shrink(1);
            placed++;
            this.frameIndex++;
            changed = true;
        }
        if (this.frameIndex >= ring && frameIntact(level, pos, blockState, false)) {
            adoptFrame(level, pos, blockState);
            return;
        }
        setStatus(next);
        if (changed) {
            setChanged();
        }
    }

    /** The ring is complete: clear any orphan-decay flags (a ring left by a broken bore stops crumbling) and dig. */
    private void adoptFrame(ServerLevel level, BlockPos pos, BlockState blockState) {
        Direction facing = facingOf(blockState);
        int size = BoreGeometry.faceSize(this.tier.level());
        int ring = BoreGeometry.frameCells(size);
        for (int i = 0; i < ring; i++) {
            BlockPos cell = frameCellPos(pos, facing, size, i);
            BlockState fs = level.getBlockState(cell);
            if (fs.getBlock() instanceof QuarryFrameBlock && fs.getValue(QuarryFrameBlock.ORPHANED)) {
                level.setBlock(cell, fs.setValue(QuarryFrameBlock.ORPHANED, Boolean.FALSE), Block.UPDATE_CLIENTS);
            }
        }
        this.frameBuilt = true;
        this.frameBroken = false;
        this.frameIndex = 0;
        setStatus(Status.RUNNING);
        setChanged();
    }

    /** A ring casing was broken while digging: rebuild from stock if there is any, else pause until it is whole. */
    private void onFrameBroken() {
        this.frameBuilt = false;
        this.frameBroken = true;
        this.frameIndex = 0;
        setStatus(this.frame.get(FRAME_SLOT).isEmpty() ? Status.FRAME_INCOMPLETE : Status.BUILDING_FRAME);
        setChanged();
    }

    /** The tunnel is complete: reclaim the ring into the frame slot (as a finished quarry does) and stop. */
    private void finish(ServerLevel level) {
        if (this.frameBuilt) {
            reclaimFrame(level);
            this.frameBuilt = false;
            setChanged();
        }
        if (this.status != Status.FINISHED) {
            setStatus(Status.FINISHED);
            // Final render snapshot: FINISHED is left out of the periodic sync, so push it once here.
            level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void reclaimFrame(ServerLevel level) {
        BlockState blockState = getBlockState();
        Direction facing = facingOf(blockState);
        int size = BoreGeometry.faceSize(this.tier.level());
        int ring = BoreGeometry.frameCells(size);
        int reclaimed = 0;
        for (int i = 0; i < ring; i++) {
            BlockPos cell = frameCellPos(this.worldPosition, facing, size, i);
            if (level.hasChunk(cell.getX() >> 4, cell.getZ() >> 4)
                    && level.getBlockState(cell).getBlock() instanceof QuarryFrameBlock) {
                level.removeBlock(cell, false);
                reclaimed++;
            }
        }
        returnFrameCasings(level, reclaimed);
    }

    /** Returns {@code count} casings to the frame slot; anything that does not fit drops at the bore. */
    private void returnFrameCasings(ServerLevel level, int count) {
        int remaining = count;
        ItemStack slot = this.frame.get(FRAME_SLOT);
        if (slot.isEmpty()) {
            int put = Math.min(remaining, new ItemStack(ModItems.FRAME_CASING.get()).getMaxStackSize());
            if (put > 0) {
                this.frame.set(FRAME_SLOT, new ItemStack(ModItems.FRAME_CASING.get(), put));
                remaining -= put;
            }
        } else if (slot.is(ModItems.FRAME_CASING.get())) {
            int put = Math.min(remaining, slot.getMaxStackSize() - slot.getCount());
            if (put > 0) {
                slot.grow(put);
                remaining -= put;
            }
        }
        while (remaining > 0) {
            int put = Math.min(remaining, 64);
            Containers.dropItemStack(level, this.worldPosition.getX() + 0.5,
                    this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5,
                    new ItemStack(ModItems.FRAME_CASING.get(), put));
            remaining -= put;
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel serverLevel && this.frameBuilt) {
            orphanFrame(serverLevel, pos, state);
        }
    }

    /**
     * Breaking the bore while its ring stands orphans the ring, as a broken quarry does: every casing is flagged and
     * crumbles on its own staggered tick, dropping its Frame Casing. A new bore adopting the ring cancels the decay.
     */
    private void orphanFrame(ServerLevel level, BlockPos pos, BlockState blockState) {
        Direction facing = facingOf(blockState);
        int size = BoreGeometry.faceSize(this.tier.level());
        int ring = BoreGeometry.frameCells(size);
        for (int i = 0; i < ring; i++) {
            BlockPos cell = frameCellPos(pos, facing, size, i);
            if (level.hasChunk(cell.getX() >> 4, cell.getZ() >> 4)) {
                QuarryFrameBlock.startDecay(level, cell, level.getBlockState(cell), level.getRandom());
            }
        }
    }

    private void mine(ServerLevel level, BlockPos pos, BlockState blockState) {
        Direction facing = facingOf(blockState);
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
            if (claimRefuses(level, target)) {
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
        if (next == Status.FINISHED) {
            finish(level);
        } else {
            setStatus(next);
        }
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
        for (int i = 0; i < FRAME_SLOTS; i++) {
            out.store("Frame" + i, ItemStack.OPTIONAL_CODEC, this.frame.get(i));
        }
        this.modules.save(out);
        out.putInt("Depth", this.depth);
        out.putInt("Cursor", this.cursor);
        out.putString("BoreStatus", this.status.name());
        out.putBoolean("FrameBuilt", this.frameBuilt);
        out.putBoolean("FrameBroken", this.frameBroken);
        out.putInt("FrameIndex", this.frameIndex);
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
        // A bore saved before 2.18.0 has no frame slot and no ring: it loads empty here and builds its ring first.
        for (int i = 0; i < FRAME_SLOTS; i++) {
            this.frame.set(i, in.read("Frame" + i, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        this.modules.load(in);
        this.depth = Math.max(1, in.getIntOr("Depth", 1));
        this.cursor = Math.max(0, in.getIntOr("Cursor", 0));
        this.status = parseStatus(in.getStringOr("BoreStatus", Status.RUNNING.name()));
        this.frameBuilt = in.getBooleanOr("FrameBuilt", false);
        this.frameBroken = in.getBooleanOr("FrameBroken", false);
        this.frameIndex = Math.max(0, in.getIntOr("FrameIndex", 0));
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

    // --- WorldlyContainer ([frame 0], [modules 1..4], [output 5..16]) --------------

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
        return slot >= OUTPUT_START; // output slots only: frame casing is never pulled out as output
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < MODULE_START) {
            return stack.is(ModItems.FRAME_CASING.get());
        }
        // Module slots past the tier's count stay closed; output slots are take-only.
        return slot < OUTPUT_START && slot - MODULE_START < this.tier.moduleSlots() && UpgradeModuleItem.isModule(stack);
    }

    private NonNullList<ItemStack> routeList(int slot) {
        if (slot < MODULE_START) {
            return this.frame;
        }
        return slot < OUTPUT_START ? this.modules.items() : this.output;
    }

    private static int routeIndex(int slot) {
        if (slot < MODULE_START) {
            return slot;
        }
        return slot < OUTPUT_START ? slot - MODULE_START : slot - OUTPUT_START;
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
        for (ItemStack stack : this.frame) {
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
        this.frame.clear();
    }
}
