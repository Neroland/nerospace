package za.co.neroland.nerospace.suit;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.progression.CoreGates;
import za.co.neroland.nerolandcore.progression.ProgressionGates;
import za.co.neroland.nerospace.api.NerospaceSuitPolicy;
import za.co.neroland.nerospace.api.TemperatureBand;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.suit.SuitFlightMath.Input;
import za.co.neroland.nerospace.suit.SuitFlightMath.Mode;
import za.co.neroland.nerospace.world.gravity.GravityManager;
import za.co.neroland.nerospace.world.planet.Planets;

/** Server-authoritative flight. The client only sends an input bitmask. */
public final class SuitFlight {

    /** In-memory flight state. Weakly keyed, gone when the player object is. No identifier is stored. */
    public static final class Live {
        public int energy;
        public int rcs;
        public int heat;
        public int burst;
        public int combat;
        public Mode mode = Mode.GROUNDED;
        public int flags;
        public boolean seeded;
        /** The chest stack this record mirrors, compared by identity. */
        ItemStack stack;
        /** What {@link #stack} carried when this record last wrote or read it (see {@link SuitEnergyLedger}). */
        int writtenEnergy;
        int writtenRcs;
    }

    private static final Map<ServerPlayer, Live> LIVE = new WeakHashMap<>();

    private SuitFlight() {
    }

    public static Live live(ServerPlayer player) {
        return LIVE.get(player);
    }

    public static void input(ServerPlayer player, int flags) {
        Live live = LIVE.computeIfAbsent(player, key -> new Live());
        // ENGAGE is an edge: latch it until the next flight tick consumes it, so a press is never lost when two
        // input packets land between server ticks.
        live.flags = flags | (live.flags & SuitControl.INPUT_ENGAGE);
    }

    public static void tick(ServerPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof SuitPieceItem piece) || piece.piece() != SuitPiece.CHEST) {
            MovementAllowance.clear(player);
            Live gone = LIVE.remove(player);
            if (gone != null) {
                // Unequipped, dropped on death or moved into a Fabricator: write what the record still holds.
                write(gone);
            }
            return;
        }
        Live live = LIVE.computeIfAbsent(player, key -> new Live());
        sync(live, chest);
        SuitLoadout loadout = SuitStacks.loadout(chest);
        SuitProtection.Reading worn = SuitView.worn(player);
        boolean full = worn.suit() != za.co.neroland.nerospace.world.planet.HazardOrderRules.SuitClass.NONE;
        boolean breached = SuitView.slot(chest).breached();
        int capacity = SuitEnergyMath.capacity(loadout.frameEnum(), loadout.moduleCount(SuitIds.POWER_CELL),
                NerospaceConfig.suitEnergyCapacityMultiplier());
        boolean harness = full && !breached && loadout.hasModule(SuitIds.FLIGHT_HARNESS)
                && worn.effective() == SuitFrame.MK4
                && ProgressionGates.isOpen(player, CoreGates.DEEP_SPACE);
        boolean jet = full && !breached && !harness && loadout.hasModule(SuitIds.JUMP_JET)
                && worn.effective() != null && worn.effective().ordinal() >= SuitFrame.MK3.ordinal();
        ServerLevel level = player.level();
        double gravity = GravityManager.factorAt(level, player.blockPosition());
        TemperatureBand band = Planets.get(level.dimension()) == null ? TemperatureBand.TEMPERATE
                : Planets.get(level.dimension()).traits().temperatureBand();
        if (player.getLastHurtByMob() instanceof Player && player.hurtTime > 0) {
            live.combat = NerospaceConfig.suitFlightCombatLockTicks();
        } else if (live.combat > 0) {
            live.combat--;
        }
        boolean jump = (live.flags & 1) != 0;
        boolean sneak = (live.flags & 2) != 0;
        boolean sprint = (live.flags & 4) != 0;
        boolean brake = (live.flags & 8) != 0;
        boolean engage = (live.flags & 16) != 0;
        live.flags &= ~SuitControl.INPUT_ENGAGE;
        boolean allowed = flightAllowed(player) && (harness || jet);
        Input input = new Input(jump, sneak, sprint, brake, engage && harness, !player.onGround(), live.combat > 0,
                allowed);
        boolean reserve = SuitEnergyMath.aboveReserve(live.energy, capacity, NerospaceConfig.suitFlightReservePercent());
        var step = SuitFlightMath.step(input, live.mode, player.getLookAngle().x, player.getLookAngle().z, gravity,
                live.heat, live.burst, NerospaceConfig.suitHoverMaxBurstTicks(), NerospaceConfig.suitFlightMaxSpeed(),
                reserve, band);
        live.mode = step.mode();
        live.heat = step.heat();
        if (step.mode() == Mode.HOVER && step.vy() > 0) {
            live.burst++;
        } else if (step.mode() != Mode.HOVER) {
            live.burst = 0;
        }
        int cost = 0;
        if (step.mode() == Mode.HOVER && step.vy() > 0) {
            cost = SuitEnergyMath.flightCost(SuitEnergyMath.HOVER_PER_TICK, gravity, NerospaceConfig.suitEnergyUseMultiplier());
        } else if (step.mode() == Mode.CRUISE || step.mode() == Mode.BOOST) {
            int base = step.mode() == Mode.BOOST ? SuitEnergyMath.BOOST_PER_TICK : SuitEnergyMath.CRUISE_PER_TICK;
            cost = SuitEnergyMath.flightCost(base, gravity, NerospaceConfig.suitEnergyUseMultiplier());
        }
        if (cost > 0 && live.energy > SuitEnergyMath.reserve(capacity, NerospaceConfig.suitFlightReservePercent())) {
            live.energy = Math.max(0, live.energy - cost);
        }
        if (step.mode() == Mode.CRUISE || step.mode() == Mode.BOOST || step.mode() == Mode.HOVER) {
            player.setDeltaMovement(step.vx(), Math.max(step.vy(), player.getDeltaMovement().y * 0.9), step.vz());
            player.fallDistance = 0;
            MovementAllowance.activate(player, NerospaceConfig.suitFlightMaxSpeed() * 1.6D, false);
        } else if (step.mode() == Mode.FAILSAFE) {
            player.setDeltaMovement(0, step.vy(), 0);
            player.fallDistance = 0;
            MovementAllowance.activate(player, 0.2D, false);
        } else if (!thrust(player, live, loadout, full && !breached, capacity, gravity, jump, sneak, sprint)) {
            MovementAllowance.clear(player);
        }
        passive(player, chest, loadout, live, full && !breached);
    }

    /**
     * Manoeuvring Thruster: off the ground in low gravity, jump pushes up, sneak down and sprint the way the wearer
     * looks. A steady push, not a hover: letting go leaves the wearer drifting. Open to every frame from the start.
     *
     * @return whether it pushed this tick (and so holds the movement grant)
     */
    private static boolean thrust(ServerPlayer player, Live live, SuitLoadout loadout, boolean working, int capacity,
            double gravity, boolean jump, boolean sneak, boolean sprint) {
        if (!working || player.onGround() || player.isInWater() || player.isPassenger()
                || player.getAbilities().flying || live.mode != Mode.GROUNDED || !(jump || sneak || sprint)
                || !SuitModuleMath.lowGravity(gravity)
                || SuitModuleMath.activeCount(loadout, SuitIds.MANOEUVRING_THRUSTER) < 1 || !flightAllowed(player)) {
            return false;
        }
        int cost = SuitEnergyMath.cost(SuitEnergyMath.THRUSTER_PER_TICK, NerospaceConfig.suitEnergyUseMultiplier());
        int floor = loadout.hasModule(SuitIds.JUMP_JET) || loadout.hasModule(SuitIds.FLIGHT_HARNESS)
                ? SuitEnergyMath.reserve(capacity, NerospaceConfig.suitFlightReservePercent()) : 0;
        if (!SuitModuleMath.canDraw(live.energy, cost, floor)) {
            return false;
        }
        Vec3 look = player.getLookAngle();
        double[] push = SuitModuleMath.thrust(look.x, look.y, look.z, jump, sneak, sprint);
        if (push == null) {
            return false;
        }
        live.energy -= cost;
        player.setDeltaMovement(push[0], push[1], push[2]);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.fallDistance = 0;
        MovementAllowance.activate(player, SuitModuleMath.THRUST_SPEED * 1.6D, false);
        return true;
    }

    private static void passive(ServerPlayer player, ItemStack chest, SuitLoadout loadout, Live live, boolean active) {
        int capacity = capacity(chest);
        if (active && loadout.hasModule(SuitIds.SOLAR_SKIN) && player.level().canSeeSky(player.blockPosition())) {
            live.energy = (int) Math.min((long) capacity, (long) live.energy + NerospaceConfig.suitSolarSkinRate());
        }
        live.energy = Math.max(0, Math.min(live.energy, capacity));
        // Helmet, leg and boot modules are applied by SuitModules from the piece they are installed in. The
        // component is written by flush(..), at most every SuitEnergyLedger.FLUSH_INTERVAL ticks.
    }

    /** Battery size of a chest stack. */
    static int capacity(ItemStack chest) {
        SuitLoadout loadout = SuitStacks.loadout(chest);
        return SuitEnergyMath.capacity(loadout.frameEnum(), loadout.moduleCount(SuitIds.POWER_CELL),
                NerospaceConfig.suitEnergyCapacityMultiplier());
    }

    /**
     * Point the record at {@code chest}. A different stack writes the old one and re-seeds; the same stack folds
     * in anything that charged it in place since the last write or read.
     */
    static void sync(Live live, ItemStack chest) {
        if (live.seeded && live.stack != chest) {
            write(live);
            live.seeded = false;
        }
        SuitCoreState core = SuitStacks.core(chest);
        if (!live.seeded) {
            live.stack = chest;
            live.energy = core.energy();
            live.rcs = core.rcs();
            live.heat = core.heat();
            live.writtenEnergy = core.energy();
            live.writtenRcs = core.rcs();
            live.seeded = true;
            return;
        }
        live.energy = SuitEnergyLedger.reconcile(live.energy, live.writtenEnergy, core.energy(), capacity(chest));
        live.rcs = SuitEnergyLedger.reconcile(live.rcs, live.writtenRcs, core.rcs(), SuitCoreState.RCS_CAPACITY);
        live.writtenEnergy = core.energy();
        live.writtenRcs = core.rcs();
    }

    /** Write the record onto the stack it mirrors, folding in external changes first. Writes only on change. */
    static void write(Live live) {
        ItemStack stack = live.stack;
        if (!live.seeded || stack == null || stack.isEmpty()) {
            return;
        }
        SuitCoreState core = SuitStacks.core(stack);
        int energy = SuitEnergyLedger.reconcile(live.energy, live.writtenEnergy, core.energy(), capacity(stack));
        int rcs = SuitEnergyLedger.reconcile(live.rcs, live.writtenRcs, core.rcs(), SuitCoreState.RCS_CAPACITY);
        SuitCoreState next = new SuitCoreState(energy, rcs, live.heat);
        if (!next.equals(core)) {
            SuitStacks.setCore(stack, next);
        }
        SuitCoreState stored = SuitStacks.core(stack);
        live.energy = stored.energy();
        live.rcs = stored.rcs();
        live.heat = stored.heat();
        live.writtenEnergy = stored.energy();
        live.writtenRcs = stored.rcs();
    }

    /**
     * Write the player's record onto the worn chest: every {@link SuitEnergyLedger#FLUSH_INTERVAL} ticks, or at
     * once when {@code force} (logout, opening the Fabricator).
     */
    public static void flush(ServerPlayer player, boolean force) {
        Live live = LIVE.get(player);
        if (live == null || !live.seeded) {
            return;
        }
        if (!force && !SuitEnergyLedger.flushDue(player.level().getGameTime())) {
            return;
        }
        write(live);
    }

    /** Write and forget the record (logout). */
    public static void forget(ServerPlayer player) {
        Live live = LIVE.remove(player);
        if (live != null) {
            write(live);
        }
    }

    private static boolean flightAllowed(ServerPlayer player) {
        if (!NerospaceConfig.suitFlightEnabled()) {
            return false;
        }
        String id = player.level().dimension().identifier().toString();
        String mode = NerospaceConfig.suitFlightDimensionMode();
        if ("none".equals(mode)) {
            return false;
        }
        if ("nerospace_only".equals(mode) && !id.startsWith("nerospace:")) {
            return false;
        }
        String deny = NerospaceConfig.suitFlightDimensionDenylist();
        if (deny != null && !deny.isBlank()) {
            for (String part : deny.split(",")) {
                if (id.equals(part.trim())) {
                    return false;
                }
            }
        }
        Vec3 pos = player.position();
        if (NerospaceSuitPolicy.vetoed(player.level(), pos, player.getType())) {
            return false;
        }
        return !StationFlight.denied(player);
    }
}
