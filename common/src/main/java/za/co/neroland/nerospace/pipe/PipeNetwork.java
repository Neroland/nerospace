package za.co.neroland.nerospace.pipe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.energy.EnergyRate;
import za.co.neroland.nerospace.energy.EnergyBuffer;
import za.co.neroland.nerospace.telemetry.NerospaceTelemetry;
import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.gas.GasBuffer;
import za.co.neroland.nerolandcore.gas.NeroGasStorage;
import za.co.neroland.nerolandcore.gas.NeroGases;
import za.co.neroland.nerospace.fluid.FluidTank;
import za.co.neroland.nerospace.fluid.NerospaceFluidStorage;
import za.co.neroland.nerospace.item.ContainerItemStore;
import za.co.neroland.nerospace.item.NerospaceItemStore;
import za.co.neroland.nerospace.platform.EnergyLookup;
import za.co.neroland.nerospace.platform.FluidLookup;
import za.co.neroland.nerospace.platform.ItemLookup;
import za.co.neroland.nerospace.storage.CoreTankBridge;

/**
 * A connected group of {@link UniversalPipeBlockEntity} segments that move resources as ONE pool — the
 * cross-loader port of the root mod's network (which used NeoForge transactions). Built by flood-fill
 * over adjacent pipes and shared by reference with every member; rebuilt only when the topology changes
 * (a vanished member invalidates the network so the next tick rebuilds). Each tick it pulls from / pushes
 * to non-pipe neighbours on every face, then <b>balances</b> the energy/fluid/gas buffers evenly across
 * all members so the whole line behaves as a single shared pool — giving unlimited range instead of the
 * old per-pipe relay that only reached one block. Items route source → any pipe's buffer → any sink in
 * the network (backpressure, never dropped).
 */
public final class PipeNetwork {

    private static final int MAX_MEMBERS = 4096;
    /** Item extraction pulse: every N ticks each pulling face draws up to {@link #ITEM_EXTRACT_AMOUNT} (×speed). */
    private static final int ITEM_EXTRACT_PERIOD = 4;
    private static final int ITEM_EXTRACT_AMOUNT = 16;

    private final List<BlockPos> members;
    private final Set<Long> memberSet;
    private EnergyRate deliveredEnergy;

    long deliveredEnergyRate(long tick) {
        return this.deliveredEnergy == null ? 0 : Math.round(this.deliveredEnergy.perTick(tick));
    }
    private boolean valid = true;
    private long lastTick = -1L;
    /** Rotates over sinks so deliveries spread round-robin across destinations. */
    private int itemRoundRobin;

    private PipeNetwork(List<BlockPos> members, Set<Long> memberSet) {
        this.members = members;
        this.memberSet = memberSet;
    }

    public boolean isValid() {
        return this.valid && !this.members.isEmpty();
    }

    /** Flood-fill the connected pipes from {@code seed}, build the network, and adopt every member. */
    public static PipeNetwork getOrBuild(ServerLevel level, BlockPos seed) {
        return NerospaceTelemetry.trace("pipe.rebuild", "getOrBuild", () -> getOrBuild0(level, seed));
    }

    private static PipeNetwork getOrBuild0(ServerLevel level, BlockPos seed) {
        List<BlockPos> members = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(seed);
        seen.add(seed.asLong());

        while (!queue.isEmpty() && members.size() < MAX_MEMBERS) {
            BlockPos pos = queue.poll();
            if (!(level.getBlockEntity(pos) instanceof UniversalPipeBlockEntity)) {
                continue;
            }
            members.add(pos);
            for (Direction dir : Direction.values()) {
                BlockPos np = pos.relative(dir);
                if (seen.add(np.asLong()) && level.getBlockEntity(np) instanceof UniversalPipeBlockEntity) {
                    queue.add(np);
                }
            }
        }

        Set<Long> memberSet = new HashSet<>(Math.max(16, members.size() * 2));
        for (BlockPos pos : members) {
            memberSet.add(pos.asLong());
        }
        PipeNetwork network = new PipeNetwork(members, memberSet);
        for (BlockPos pos : members) {
            if (level.getBlockEntity(pos) instanceof UniversalPipeBlockEntity pipe) {
                pipe.adopt(network);
            }
        }
        return network;
    }

    /** Move + balance every resource layer. Guarded so it runs at most once per game tick. */
    public void tick(ServerLevel level) {
        long gameTime = level.getGameTime();
        if (gameTime == this.lastTick) {
            return;
        }
        this.lastTick = gameTime;

        List<UniversalPipeBlockEntity> pipes = new ArrayList<>(this.members.size());
        for (BlockPos pos : this.members) {
            if (level.getBlockEntity(pos) instanceof UniversalPipeBlockEntity pipe) {
                pipes.add(pipe);
            } else {
                this.valid = false; // a member vanished — rebuild next tick
                return;
            }
        }
        if (pipes.isEmpty()) {
            this.valid = false;
            return;
        }

        tickEnergy(level, pipes);
        tickFluid(level, pipes);
        tickGas(level, pipes);
        tickItems(level, pipes);
    }

    // --- Energy ---------------------------------------------------------------

    private void tickEnergy(ServerLevel level, List<UniversalPipeBlockEntity> pipes) {
        for (UniversalPipeBlockEntity pipe : pipes) {
            long io = (long) UniversalPipeBlockEntity.MAX_IO * pipe.speedMultiplier();
            BlockPos pos = pipe.getBlockPos();
            EnergyBuffer buf = pipe.energy();
            for (Direction dir : Direction.values()) {
                BlockPos np = pos.relative(dir);
                if (this.memberSet.contains(np.asLong())) {
                    continue; // internal pipe link is handled by balancing
                }
                PipeIoMode mode = pipe.mode(dir, PipeResourceType.ENERGY);
                if (!mode.isConnected()) {
                    continue;
                }
                NeroEnergyStorage neighbour = EnergyLookup.INSTANCE.find(level, np, dir.getOpposite());
                if (neighbour == null) {
                    continue;
                }
                if (mode.canPull()) {
                    moveEnergy(neighbour, buf, io);
                }
                if (mode.canPush()) {
                    long delivered = moveEnergy(buf, neighbour, io);
                    if (delivered > 0) {
                        if (this.deliveredEnergy == null) {
                            this.deliveredEnergy = new EnergyRate();
                        }
                        this.deliveredEnergy.record(level.getGameTime(), delivered);
                    }
                }
            }
        }
        // Balance the FE evenly so the network behaves as one shared pool (unlimited range).
        long total = 0L;
        for (UniversalPipeBlockEntity pipe : pipes) {
            total += pipe.energy().getAmount();
        }
        int n = pipes.size();
        long base = total / n;
        long rem = total % n;
        for (int i = 0; i < n; i++) {
            UniversalPipeBlockEntity pipe = pipes.get(i);
            int share = (int) (base + (i < rem ? 1 : 0));
            if (pipe.energy().getAmount() != share) {
                pipe.energy().setRaw(share);
                level.blockEntityChanged(pipe.getBlockPos());
            }
        }
    }

    private static long moveEnergy(NeroEnergyStorage from, NeroEnergyStorage to, long max) {
        long avail = from.extract(max, true);
        if (avail <= 0) {
            return 0;
        }
        long room = to.insert(avail, true);
        long move = Math.min(avail, room);
        if (move > 0) {
            from.extract(move, false);
            return to.insert(move, false);
        }
        return 0;
    }

    // --- Fluid ----------------------------------------------------------------

    private void tickFluid(ServerLevel level, List<UniversalPipeBlockEntity> pipes) {
        Fluid networkFluid = Fluids.EMPTY;
        for (UniversalPipeBlockEntity pipe : pipes) {
            if (pipe.fluid().getFluid() != Fluids.EMPTY) {
                networkFluid = pipe.fluid().getFluid();
                break;
            }
        }

        for (UniversalPipeBlockEntity pipe : pipes) {
            long io = (long) UniversalPipeBlockEntity.FLUID_MAX_IO * pipe.speedMultiplier();
            BlockPos pos = pipe.getBlockPos();
            FluidTank tank = pipe.fluid();
            for (Direction dir : Direction.values()) {
                BlockPos np = pos.relative(dir);
                if (this.memberSet.contains(np.asLong())) {
                    continue;
                }
                PipeIoMode mode = pipe.mode(dir, PipeResourceType.FLUID);
                if (!mode.isConnected()) {
                    continue;
                }
                NerospaceFluidStorage neighbour = FluidLookup.INSTANCE.find(level, np, dir.getOpposite());
                if (neighbour == null) {
                    continue;
                }
                if (mode.canPull()) {
                    Fluid nf = neighbour.getFluid();
                    boolean typeOk = nf != Fluids.EMPTY
                            && (networkFluid == Fluids.EMPTY || nf == networkFluid)
                            && (tank.getFluid() == Fluids.EMPTY || tank.getFluid() == nf);
                    if (typeOk) {
                        long room = tank.getCapacity() - tank.getAmount();
                        long avail = neighbour.drain(Math.min(room, io), true);
                        long moved = tank.fill(nf, avail, false);
                        if (moved > 0) {
                            neighbour.drain(moved, false);
                            if (networkFluid == Fluids.EMPTY) {
                                networkFluid = nf;
                            }
                        }
                    }
                }
                if (mode.canPush() && tank.getAmount() > 0) {
                    Fluid f = tank.getFluid();
                    long offered = tank.drain(Math.min(tank.getAmount(), io), true);
                    long accepted = neighbour.fill(f, offered, false);
                    if (accepted > 0) {
                        tank.drain(accepted, false);
                    }
                }
            }
        }

        if (networkFluid == Fluids.EMPTY) {
            return;
        }
        List<UniversalPipeBlockEntity> matching = new ArrayList<>(pipes.size());
        long total = 0L;
        for (UniversalPipeBlockEntity pipe : pipes) {
            Fluid held = pipe.fluid().getFluid();
            if (held == Fluids.EMPTY || held == networkFluid) {
                matching.add(pipe);
                total += pipe.fluid().getAmount();
            }
        }
        if (matching.isEmpty()) {
            return;
        }
        int[] shares = PipeShares.split(total, matching.stream().mapToLong(p -> p.fluid().getCapacity()).toArray());
        for (int i = 0; i < shares.length; i++) {
            UniversalPipeBlockEntity pipe = matching.get(i);
            if (pipe.fluid().getAmount() != shares[i]) {
                pipe.fluid().setRaw(networkFluid, shares[i]);
                level.blockEntityChanged(pipe.getBlockPos());
            }
        }
    }

    // --- Gas ------------------------------------------------------------------

    private void tickGas(ServerLevel level, List<UniversalPipeBlockEntity> pipes) {
        // Gas ids are Core Identifiers (any Nero gas). Every way into a pipe buffer stores the
        // CoreTankBridge.canonical id, so plain equals() compares like with like (one oxygen).
        Identifier networkGas = NeroGases.EMPTY;
        for (UniversalPipeBlockEntity pipe : pipes) {
            if (!NeroGases.isEmpty(pipe.gas().getGas())) {
                networkGas = pipe.gas().getGas();
                break;
            }
        }

        for (UniversalPipeBlockEntity pipe : pipes) {
            long io = (long) UniversalPipeBlockEntity.GAS_MAX_IO * pipe.speedMultiplier();
            BlockPos pos = pipe.getBlockPos();
            GasBuffer tank = pipe.gas();
            for (Direction dir : Direction.values()) {
                BlockPos np = pos.relative(dir);
                if (this.memberSet.contains(np.asLong())) {
                    continue;
                }
                PipeIoMode mode = pipe.mode(dir, PipeResourceType.GAS);
                if (!mode.isConnected()) {
                    continue;
                }
                NeroGasStorage neighbour = PipeGas.find(level, np, dir.getOpposite());
                if (neighbour == null) {
                    continue;
                }
                if (mode.canPull()) {
                    Identifier ng = CoreTankBridge.canonical(neighbour.getGas());
                    boolean typeOk = !NeroGases.isEmpty(ng)
                            && (NeroGases.isEmpty(networkGas) || ng.equals(networkGas))
                            && (NeroGases.isEmpty(tank.getGas()) || tank.getGas().equals(ng));
                    if (typeOk) {
                        long room = tank.getCapacity() - tank.getAmount();
                        long avail = neighbour.drain(Math.min(room, io), true);
                        long moved = tank.fill(ng, avail, false);
                        if (moved > 0) {
                            neighbour.drain(moved, false);
                            if (NeroGases.isEmpty(networkGas)) {
                                networkGas = ng;
                            }
                        }
                    }
                }
                if (mode.canPush() && tank.getAmount() > 0) {
                    Identifier g = tank.getGas();
                    long offered = tank.drain(Math.min(tank.getAmount(), io), true);
                    long accepted = CoreTankBridge.fillCanonical(neighbour, g, offered, false);
                    if (accepted > 0) {
                        tank.drain(accepted, false);
                    }
                }
            }
        }

        if (NeroGases.isEmpty(networkGas)) {
            return;
        }
        List<UniversalPipeBlockEntity> matching = new ArrayList<>(pipes.size());
        long total = 0L;
        for (UniversalPipeBlockEntity pipe : pipes) {
            Identifier held = pipe.gas().getGas();
            if (NeroGases.isEmpty(held) || held.equals(networkGas)) {
                matching.add(pipe);
                total += pipe.gas().getAmount();
            }
        }
        if (matching.isEmpty()) {
            return;
        }
        int[] shares = PipeShares.split(total, matching.stream().mapToLong(p -> p.gas().getCapacity()).toArray());
        for (int i = 0; i < shares.length; i++) {
            UniversalPipeBlockEntity pipe = matching.get(i);
            if (pipe.gas().getAmount() != shares[i]) {
                pipe.gas().setRaw(networkGas, shares[i]);
                level.blockEntityChanged(pipe.getBlockPos());
            }
        }
    }

    // --- Items ----------------------------------------------------------------

    private record Sink(BlockPos pipePos, Direction outFace, NerospaceItemStore store, FaceFilter filter) {
    }

    private void tickItems(ServerLevel level, List<UniversalPipeBlockEntity> pipes) {
        // Collect every sink in the network: a non-pipe Container behind a face whose item mode pushes.
        List<Sink> sinks = new ArrayList<>();
        for (UniversalPipeBlockEntity pipe : pipes) {
            BlockPos pos = pipe.getBlockPos();
            for (Direction dir : Direction.values()) {
                BlockPos np = pos.relative(dir);
                if (this.memberSet.contains(np.asLong())
                        || !pipe.mode(dir, PipeResourceType.ITEM).canPush()) {
                    continue;
                }
                NerospaceItemStore dst = itemStore(level, np, dir.getOpposite());
                if (dst != null) {
                    sinks.add(new Sink(pos, dir, dst, pipe.filter(dir)));
                }
            }
        }

        // 1. Extraction pulse: pull from sources into pipe buffers (backpressure — only if the pipe has room).
        //    Items are only extracted through faces EXPLICITLY set to IN: an AUTO face pushes but never
        //    pulls items, otherwise the network drains its own delivery chests straight back out and
        //    filters appear to be ignored (energy/fluid/gas AUTO still pull — they balance, items route).
        if ((level.getGameTime() % ITEM_EXTRACT_PERIOD) == 0L) {
            for (UniversalPipeBlockEntity pipe : pipes) {
                int extractMax = ITEM_EXTRACT_AMOUNT * pipe.speedMultiplier();
                BlockPos pos = pipe.getBlockPos();
                for (Direction dir : Direction.values()) {
                    BlockPos np = pos.relative(dir);
                    if (this.memberSet.contains(np.asLong())
                            || pipe.mode(dir, PipeResourceType.ITEM) != PipeIoMode.IN) {
                        continue;
                    }
                    NerospaceItemStore src = itemStore(level, np, dir.getOpposite());
                    if (src == null) {
                        continue;
                    }
                    FaceFilter faceFilter = pipe.filter(dir);
                    // Peek, then take only what the pipe's buffer can actually hold. A vanilla Container
                    // always accepts its own items back, so the old extract-then-return-the-remainder
                    // shape was safe; a FOREIGN handler need not — an extract-only output slot refuses
                    // the put-back and the items would simply cease to exist.
                    ItemStack peek = src.extract(faceFilter::test, extractMax, true);
                    if (peek.isEmpty()) {
                        continue;
                    }
                    int room = pipeRoomFor(pipe, peek);
                    if (room <= 0) {
                        continue;
                    }
                    ItemStack pulled = src.extract(faceFilter::test, Math.min(extractMax, room), false);
                    if (pulled.isEmpty()) {
                        continue;
                    }
                    ItemStack leftover = insertIntoPipe(pipe, pulled.copy());
                    int accepted = pulled.getCount() - leftover.getCount();
                    if (accepted > 0 && sinks.isEmpty()) {
                        pipe.showTravelling(pulled.copyWithCount(accepted), dir, null);
                    }
                    if (!leftover.isEmpty()) {
                        ItemStack refused = src.insert(leftover, false); // put the remainder back
                        if (!refused.isEmpty()) {
                            // The source will not take its own items back. Dropping them at the source
                            // block is a last resort; silently deleting a player's items never is.
                            Containers.dropItemStack(level, np.getX() + 0.5, np.getY() + 0.5,
                                    np.getZ() + 0.5, refused);
                        }
                    }
                }
            }
        }

        // 2. Drain every pipe's buffer toward the network's sinks (any source can reach any sink).
        //    Two passes: FILTERED faces claim their matching items first (a whitelist face is a
        //    destination, not just a gate), then unfiltered faces take whatever no filter claimed —
        //    so "cobble → chest A" doesn't round-robin cobble into the unfiltered trash can too.
        if (!sinks.isEmpty()) {
            for (UniversalPipeBlockEntity pipe : pipes) {
                for (int slot = 0; slot < pipe.getContainerSize(); slot++) {
                    ItemStack stack = pipe.getItem(slot);
                    if (stack.isEmpty()) {
                        continue;
                    }
                    // Junction gating: an item may only reach sinks it can physically route to —
                    // every pipe→pipe crossing needs BOTH faces open for it (leaving face Out/Auto,
                    // entering face In/Auto) AND both faces' filters to pass. A filter installed on
                    // a T-junction's branch therefore really controls what goes up the branch.
                    Map<Long, BlockPos> reachable = routeReachable(level, pipe.getBlockPos(), stack);
                    int n = sinks.size();
                    int offset = Math.floorMod(this.itemRoundRobin++, n);
                    for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                        boolean filteredPass = pass == 0;
                        for (int i = 0; i < n && !stack.isEmpty(); i++) {
                            Sink sink = sinks.get((offset + i) % n);
                            if (sink.filter().isEmpty() == filteredPass) {
                                continue; // pass 0 = filtered sinks only, pass 1 = unfiltered
                            }
                            if (!sink.filter().test(stack)) {
                                continue;
                            }
                            if (!sink.pipePos().equals(pipe.getBlockPos())
                                    && !reachable.containsKey(sink.pipePos().asLong())) {
                                continue; // no filter/mode-permitted path to that sink's pipe
                            }
                            ItemStack before = stack.copy();
                            int beforeCount = stack.getCount();
                            stack = sink.store().insert(stack, false);
                            int moved = beforeCount - stack.getCount();
                            if (moved > 0) {
                                showItemPath(level, pipe.getBlockPos(), sink.pipePos(), sink.outFace(),
                                        before.copyWithCount(moved), reachable);
                            }
                        }
                    }
                    pipe.setItem(slot, stack);
                }
            }
        }
    }

    /**
     * BFS over the network's pipe→pipe edges GATED for {@code stack}: crossing from pipe A to
     * neighbouring pipe B requires A's face to allow outgoing items (Out/Auto), B's opposite face
     * to allow incoming items (In/Auto), and both faces' filters to pass the stack. Returns the
     * predecessor map (key = {@code BlockPos.asLong()}); a pipe is reachable iff it is the source
     * or has an entry, and the map doubles as the shortest-path record for the delivery visuals.
     */
    private Map<Long, BlockPos> routeReachable(ServerLevel level, BlockPos source, ItemStack stack) {
        Map<Long, BlockPos> previous = new HashMap<>();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(source);
        seen.add(source.asLong());

        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            if (!(level.getBlockEntity(pos) instanceof UniversalPipeBlockEntity from)) {
                continue;
            }
            for (Direction dir : Direction.values()) {
                BlockPos np = pos.relative(dir);
                long key = np.asLong();
                if (!this.memberSet.contains(key) || seen.contains(key)) {
                    continue;
                }
                if (!(level.getBlockEntity(np) instanceof UniversalPipeBlockEntity to)) {
                    continue;
                }
                PipeIoMode outMode = from.mode(dir, PipeResourceType.ITEM);
                PipeIoMode inMode = to.mode(dir.getOpposite(), PipeResourceType.ITEM);
                if (!outMode.canPush() || !inMode.canPull()) {
                    continue; // the junction's direction settings block this crossing
                }
                if (!from.filter(dir).test(stack) || !to.filter(dir.getOpposite()).test(stack)) {
                    continue; // a junction filter rejects this item
                }
                seen.add(key);
                previous.put(key, pos);
                queue.add(np);
            }
        }
        return previous;
    }

    private void showItemPath(ServerLevel level, BlockPos source, BlockPos target, Direction outFace,
            ItemStack moved, Map<Long, BlockPos> previous) {
        if (moved.isEmpty()) {
            return;
        }
        List<BlockPos> path = new ArrayList<>();
        BlockPos cursor = target;
        int guard = 0;
        while (cursor != null && guard++ <= MAX_MEMBERS) {
            path.add(cursor);
            if (cursor.equals(source)) {
                break;
            }
            cursor = previous.get(cursor.asLong());
        }
        if (path.isEmpty() || !path.get(path.size() - 1).equals(source)) {
            path.clear();
            path.add(source); // no recorded route (same-pipe delivery)
        }
        Collections.reverse(path);
        for (int i = 0; i < path.size(); i++) {
            BlockPos pos = path.get(i);
            if (!(level.getBlockEntity(pos) instanceof UniversalPipeBlockEntity pipe)) {
                continue;
            }
            Direction nextFace = i == path.size() - 1 ? outFace : directionBetween(pos, path.get(i + 1));
            Direction inFace = i == 0 ? nextFace.getOpposite() : directionBetween(pos, path.get(i - 1));
            // Stagger: segment i starts at progress -i, so the packet flows down the line segment
            // by segment instead of the whole path pulsing at once (hidden while negative).
            pipe.showTravelling(moved, inFace, nextFace, -i);
        }
    }

    private static Direction directionBetween(BlockPos from, BlockPos to) {
        for (Direction dir : Direction.values()) {
            if (from.relative(dir).equals(to)) {
                return dir;
            }
        }
        return Direction.NORTH;
    }

    /**
     * Resolve the item inventory behind {@code np} as seen from {@code side}, or {@code null} if there is
     * none. A vanilla {@link Container} — every Nerospace machine, every chest — is taken directly;
     * anything else falls through to {@link ItemLookup}, which reaches a foreign mod's platform-standard
     * item handler. Pipes are excluded: pipe-to-pipe movement is the network's own business.
     */
    @Nullable
    private static NerospaceItemStore itemStore(ServerLevel level, BlockPos np, Direction side) {
        BlockEntity be = level.getBlockEntity(np);
        if (be instanceof UniversalPipeBlockEntity) {
            return null;
        }
        if (be instanceof Container container) {
            return new ContainerItemStore(container, side);
        }
        return ItemLookup.INSTANCE.find(level, np, side);
    }

    /**
     * Room in the pipe's own buffer for a stack like {@code like}, in items — the most an extraction
     * pulse may safely take, so nothing is pulled that would then have to be handed back.
     */
    private static int pipeRoomFor(UniversalPipeBlockEntity pipe, ItemStack like) {
        int room = 0;
        int max = Math.min(pipe.getMaxStackSize(), like.getMaxStackSize());
        for (int slot = 0; slot < pipe.getContainerSize(); slot++) {
            ItemStack inSlot = pipe.getItem(slot);
            if (inSlot.isEmpty()) {
                room += max;
            } else if (ItemStack.isSameItemSameComponents(inSlot, like)) {
                room += Math.max(0, max - inSlot.getCount());
            }
        }
        return room;
    }

    /** Insert into the pipe's own internal buffer (no sided restriction — it is a pass-through). */
    private static ItemStack insertIntoPipe(UniversalPipeBlockEntity pipe, ItemStack stack) {
        for (int slot = 0; slot < pipe.getContainerSize() && !stack.isEmpty(); slot++) {
            ItemStack inSlot = pipe.getItem(slot);
            if (inSlot.isEmpty()) {
                int max = Math.min(pipe.getMaxStackSize(), stack.getMaxStackSize());
                ItemStack put = stack.copyWithCount(Math.min(max, stack.getCount()));
                pipe.setItem(slot, put);
                stack.shrink(put.getCount());
            } else if (ItemStack.isSameItemSameComponents(inSlot, stack)) {
                int max = Math.min(pipe.getMaxStackSize(), inSlot.getMaxStackSize());
                int move = Math.min(max - inSlot.getCount(), stack.getCount());
                if (move > 0) {
                    inSlot.grow(move);
                    stack.shrink(move);
                    pipe.setChanged();
                }
            }
        }
        return stack;
    }

}
