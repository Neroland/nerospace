package za.co.neroland.nerospace.satellite;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.platform.EnergyLookup;
import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.energy.EnergyBuffer;

/**
 * A relay dish's buffer. {@link SatelliteTicker} moves energy between dishes; a receiver then hands its own to the
 * machines and cables beside it. The dish keeps no owner: that is a row in the {@link SatelliteRegistry}, taken out
 * when the dish is broken.
 */
public class RelayDishBlockEntity extends BlockEntity {

    public static final int CAPACITY = 40_000;
    /** Energy per tick through the dish's own sides. */
    public static final int THROUGHPUT = 4_000;
    /** The lamp stays on this long after the last energy moved. */
    private static final int LAMP_TICKS = 20;

    private final boolean uplink;
    private final EnergyBuffer energy;
    /** Moved in the last tick that moved anything, and when that was. Not saved. */
    private long lastMoved;
    private long lastMovedAt = Long.MIN_VALUE;

    public RelayDishBlockEntity(BlockPos pos, BlockState state) {
        super(SatelliteContent.RELAY_DISH_BE.get(), pos, state);
        this.uplink = state.getBlock() instanceof RelayDishBlock dish && dish.isUplink();
        this.energy = new EnergyBuffer(CAPACITY, this.uplink ? THROUGHPUT : 0, this.uplink ? 0 : THROUGHPUT,
                this::setChanged);
    }

    public boolean isUplink() {
        return this.uplink;
    }

    /** The outside view: an uplink only takes energy, a receiver only gives it. */
    public EnergyBuffer getEnergy() {
        return this.energy;
    }

    long stored() {
        return this.energy.getAmount();
    }

    long room() {
        return CAPACITY - this.energy.getAmount();
    }

    /** An uplink sent this much up. */
    void send(long amount, long gameTime) {
        this.energy.consume((int) amount);
        moved(amount, gameTime);
    }

    /** A receiver got this much down. */
    void receive(long amount, long gameTime) {
        this.energy.generate((int) amount);
        moved(amount, gameTime);
    }

    private void moved(long amount, long gameTime) {
        this.lastMoved = this.lastMovedAt == gameTime ? this.lastMoved + amount : amount;
        this.lastMovedAt = gameTime;
    }

    /** Energy per tick right now. */
    long rate(long gameTime) {
        return active(gameTime) ? this.lastMoved : 0L;
    }

    private boolean active(long gameTime) {
        return this.lastMovedAt != Long.MIN_VALUE && gameTime - this.lastMovedAt <= LAMP_TICKS
                && gameTime >= this.lastMovedAt;
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (!this.uplink && this.energy.getAmount() > 0) {
            handOut(level, pos);
        }
        boolean lit = active(level.getGameTime());
        if (state.getValue(RelayDishBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(RelayDishBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    private void handOut(Level level, BlockPos pos) {
        long left = Math.min(THROUGHPUT, this.energy.getAmount());
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (left <= 0) {
                return;
            }
            if (!level.hasChunk(next.getX() >> 4, next.getZ() >> 4)) {
                continue;
            }
            NeroEnergyStorage target = EnergyLookup.INSTANCE.find(level, next, side.getOpposite());
            if (target == null || !target.canReceive()) {
                continue;
            }
            long taken = target.insert(left, false);
            if (taken > 0) {
                this.energy.consume((int) taken);
                left -= taken;
            }
        }
    }

    /** One line about this dish for the player using it; a dish without an owner becomes theirs. */
    Component use(ServerLevel level, ServerPlayer player) {
        SatelliteRegistry registry = SatelliteRegistry.get(level.getServer());
        String dim = SatelliteRegistry.dimId(level.dimension());
        DishRecord record = registry.dish(dim, this.worldPosition);
        if (record == null) {
            if (ClaimChecks.isProtected(level, this.worldPosition)
                    && !ClaimChecks.mayInteract(player, level, this.worldPosition)) {
                return Component.translatable("message.nerospace.relay.protected");
            }
            return registry.claimDish(dim, this.worldPosition, player.getUUID(), this.uplink)
                    ? Component.translatable("message.nerospace.relay.claimed")
                    : Component.translatable("message.nerospace.relay.too_many", SatelliteRegistry.MAX_DISHES);
        }
        if (!record.ownedBy(player.getUUID())) {
            return Component.translatable("message.nerospace.relay.other_owner");
        }
        if (!NerospaceConfig.satellitesEnabled()) {
            return Component.translatable("gui.nerospace.ground_station.launch.disabled");
        }
        long now = level.getServer().overworld().getGameTime();
        List<SatelliteRecord> above = registry.ownedOver(player.getUUID(), dim, now);
        if (above.stream().noneMatch(satellite -> satellite.type() == SatelliteType.RELAY)) {
            return Component.translatable("message.nerospace.relay.no_satellite");
        }
        return Component.translatable(this.uplink ? "message.nerospace.relay.uplink" : "message.nerospace.relay.receiver",
                rate(level.getGameTime()), this.energy.getAmount(), CAPACITY);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel server) {
            SatelliteRegistry.get(server.getServer()).removeDish(SatelliteRegistry.dimId(server.dimension()), pos);
        }
    }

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
        output.putInt("Energy", (int) this.energy.getAmount());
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
        this.energy.setRaw(input.getIntOr("Energy", 0));
    }
}
