package za.co.neroland.nerospace.world.planet.belt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.ore.CoreOres;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.registry.ModEntities;
import za.co.neroland.nerospace.registry.ModSounds;

/**
 * A small rock drifting through the Asteroid Belt. It flies in a straight line, bounces off anything solid without
 * ever breaking a block, knocks into players, and can be mined with a pickaxe where it floats, reeled in with a
 * {@link RockHarpoonItem} or pulled down by a Drift Catcher. {@link BeltDrift} brings them in and clears them away;
 * they are never saved, apart from the still ones a gallery or exhibit poses.
 */
public class DrifterEntity extends Entity {

    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "drifter"));

    private static final EntityDataAccessor<Integer> SHAPE =
            SynchedEntityData.defineId(DrifterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(DrifterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> STILL =
            SynchedEntityData.defineId(DrifterEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int SHAPES = 3;
    /** Ticks a pull keeps hold of the drifter; whoever reels it renews this every tick. */
    private static final int HELD_TICKS = 3;

    private Vec3 drift = Vec3.ZERO;
    private int hits;
    private int knockCooldown;
    private int held;
    private boolean fast;

    //? if <26.3 {
    /*private final InterpolationHandler interpolation = new InterpolationHandler(this);
    *///?}

    @SuppressWarnings("this-escape")
    public DrifterEntity(EntityType<? extends DrifterEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true; // moved by hand below, so that it bounces instead of sliding
    }

    /** Adds a drifter centred on {@code centre}, moving at {@code drift} blocks a tick. */
    public static DrifterEntity spawn(ServerLevel level, Vec3 centre, Vec3 drift, DrifterRules.Kind kind, boolean fast) {
        DrifterEntity rock = new DrifterEntity(ModEntities.DRIFTER.get(), level);
        rock.entityData.set(SHAPE, level.getRandom().nextInt(SHAPES));
        rock.entityData.set(KIND, kind.ordinal());
        rock.drift = drift;
        rock.fast = fast;
        rock.setPos(centre.x, centre.y - rock.getBbHeight() / 2.0D, centre.z);
        level.addFreshEntity(rock);
        return rock;
    }

    /** Adds a drifter that hangs still and cannot be harmed, for the gallery and the demo world. */
    public static DrifterEntity pose(ServerLevel level, Vec3 centre, int shape, DrifterRules.Kind kind) {
        DrifterEntity rock = new DrifterEntity(ModEntities.DRIFTER.get(), level);
        rock.entityData.set(SHAPE, Math.floorMod(shape, SHAPES));
        rock.entityData.set(KIND, kind.ordinal());
        rock.entityData.set(STILL, true);
        rock.setPos(centre.x, centre.y - rock.getBbHeight() / 2.0D, centre.z);
        level.addFreshEntity(rock);
        return rock;
    }

    @Override
    //? if >=1.20.5 {
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHAPE, 0);
        builder.define(KIND, 0);
        builder.define(STILL, false);
    }
    //?} else {
    /*protected void defineSynchedData() {
        this.entityData.define(SHAPE, 0);
        this.entityData.define(KIND, 0);
        this.entityData.define(STILL, false);
    }
    *///?}

    //? if >=26.3 {
    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return net.minecraft.world.entity.LinearInterpolationHandler.create(this);
    }
    //?} else {
    /*@Override
    public InterpolationHandler getInterpolation() {
        return this.interpolation;
    }
    *///?}
    //? if <1.21.5 {
    /*@Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.interpolation.interpolateTo(x, y, z, yRot, xRot, steps);
    }
    *///?}

    public int shape() {
        return this.entityData.get(SHAPE);
    }

    public DrifterRules.Kind kind() {
        return DrifterRules.Kind.byId(this.entityData.get(KIND));
    }

    /** Posed for a gallery or exhibit: hangs still, cannot be mined or reeled. */
    public boolean still() {
        return this.entityData.get(STILL);
    }

    public Vec3 centre() {
        return position().add(0.0D, getBbHeight() / 2.0D, 0.0D);
    }

    public Vec3 drift() {
        return this.drift;
    }

    /** Holds the drifter on a line for this tick, moving it at {@code velocity}. It hurts nobody while it is held. */
    public void reel(Vec3 velocity) {
        if (!still()) {
            this.drift = velocity;
            this.held = HELD_TICKS;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            //? if <26.3 {
            /*if (this.interpolation.hasActiveInterpolation()) {
                this.interpolation.interpolate();
            }
            *///?}
            return;
        }
        if (still()) {
            return;
        }
        BlockPos next = BlockPos.containing(position().add(this.drift));
        if (!server.hasChunk(next.getX() >> 4, next.getZ() >> 4)) {
            discard(); // never loads ground, and is never saved with it
            return;
        }
        if (this.held > 0) {
            this.held--;
        } else {
            settle(server);
        }
        fly(server);
        if (this.knockCooldown > 0) {
            this.knockCooldown--;
        } else if (this.held == 0) {
            knock(server);
        }
    }

    private void settle(ServerLevel server) {
        double cruise = this.fast ? DrifterRules.STREAM_SPEED : DrifterRules.DRIFT_SPEED;
        double speed = this.drift.length();
        if (speed < 1.0E-4D) {
            double angle = server.getRandom().nextDouble() * Math.PI * 2.0D;
            this.drift = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle)).scale(cruise * 0.1D);
            return;
        }
        this.drift = this.drift.scale(DrifterRules.settle(speed, cruise) / speed);
    }

    /** One step along each axis in turn; an axis that is blocked is turned round. */
    private void fly(ServerLevel server) {
        double[] step = {this.drift.x, this.drift.y, this.drift.z};
        boolean bounced = false;
        for (int axis = 0; axis < 3; axis++) {
            if (step[axis] == 0.0D) {
                continue;
            }
            double dx = axis == 0 ? step[0] : 0.0D;
            double dy = axis == 1 ? step[1] : 0.0D;
            double dz = axis == 2 ? step[2] : 0.0D;
            if (server.noCollision(this, getBoundingBox().move(dx, dy, dz))) {
                setPos(getX() + dx, getY() + dy, getZ() + dz);
            } else {
                step[axis] = this.held > 0 ? 0.0D : -step[axis];
                bounced = true;
            }
        }
        this.drift = new Vec3(step[0], step[1], step[2]);
        setDeltaMovement(this.drift);
        if (bounced && this.fast) {
            server.playSound(null, getX(), getY(), getZ(), ModSounds.DRIFTER_HIT.get(), SoundSource.NEUTRAL, 1.0F, 0.6F);
        }
    }

    private void knock(ServerLevel server) {
        AABB box = getBoundingBox().inflate(0.1D);
        for (ServerPlayer player : server.getEntitiesOfClass(ServerPlayer.class, box,
                p -> p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild)) {
            Vec3 to = player.getBoundingBox().getCenter().subtract(centre());
            if (!DrifterRules.closing(this.drift.x, this.drift.y, this.drift.z, to.x, to.y, to.z)) {
                continue;
            }
            this.knockCooldown = DrifterRules.KNOCK_COOLDOWN;
            player.hurtServer(server, damageSource(server), DrifterRules.damage(this.fast));
            Vec3 push = this.drift.normalize().scale(this.fast ? 0.9D : 0.4D);
            player.setDeltaMovement(player.getDeltaMovement().add(push.x, push.y + 0.1D, push.z));
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            server.playSound(null, getX(), getY(), getZ(), ModSounds.DRIFTER_BREAK.get(), SoundSource.NEUTRAL, 1.0F, 0.5F);
            this.drift = this.drift.scale(-0.5D);
            return;
        }
    }

    private DamageSource damageSource(ServerLevel server) {
        return new DamageSource(server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE), this);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
    //?} else {
    /*// Before 1.21.2 hurt(..) runs on both sides; only the server applies it.
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return false;
        }
    *///?}
        if (isRemoved() || !(source.getEntity() instanceof Player player) || source.getDirectEntity() != player) {
            return false;
        }
        boolean creative = player.getAbilities().instabuild;
        if (still()) {
            if (creative) {
                discard();
            }
            return creative;
        }
        if (!creative && !player.getMainHandItem().is(ItemTags.PICKAXES)) {
            level.playSound(null, getX(), getY(), getZ(), ModSounds.DRIFTER_HIT.get(), SoundSource.NEUTRAL, 0.6F, 1.4F);
            return false;
        }
        this.hits++;
        chips(level, 8);
        if (creative || this.hits >= DrifterRules.HITS) {
            breakUp(level, !creative);
        } else {
            level.playSound(null, getX(), getY(), getZ(), ModSounds.DRIFTER_HIT.get(), SoundSource.NEUTRAL, 1.0F,
                    0.7F + 0.05F * this.hits);
        }
        return true;
    }

    /** What a broken drifter leaves: two to five pieces of its ore. */
    public ItemStack loot() {
        return new ItemStack(drop(kind()), DrifterRules.drops(this.random.nextInt(1 << 16)));
    }

    private static ItemLike drop(DrifterRules.Kind kind) {
        return switch (kind) {
            case ROCK -> CoreOres.RAW_FERRONICKEL.get();
            case IRIDIUM -> CoreOres.RAW_IRIDIUM.get();
            case ICE -> CoreOres.VOLATILE_ICE_SHARD.get();
        };
    }

    /** Breaks the drifter apart, dropping its pieces where it floats when {@code drops}. */
    public void breakUp(ServerLevel level, boolean drops) {
        if (isRemoved()) {
            return;
        }
        if (drops) {
            this.spawnAtLocation(level, loot());
        }
        chips(level, 40);
        level.playSound(null, getX(), getY(), getZ(), ModSounds.DRIFTER_BREAK.get(), SoundSource.NEUTRAL, 1.2F, 0.6F);
        discard();
    }

    private void chips(ServerLevel level, int count) {
        Vec3 at = centre();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, (kind() == DrifterRules.Kind.ICE
                ? CoreOres.VOLATILE_ICE.get() : BeltContent.ASTEROID_ROCK.get()).defaultBlockState()),
                at.x, at.y, at.z, count, 0.5D, 0.5D, 0.5D, 0.05D);
    }

    /** Only a posed one is kept with the world. */
    @Override
    public boolean shouldBeSaved() {
        return still() && super.shouldBeSaved();
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    //?} else {
    /*@Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        ValueInput input = ValueInput.of(tag, this.registryAccess());
    *///?}
        this.entityData.set(SHAPE, Math.floorMod(input.getIntOr("Shape", 0), SHAPES));
        this.entityData.set(KIND, DrifterRules.Kind.byId(input.getIntOr("Kind", 0)).ordinal());
        this.entityData.set(STILL, input.getBooleanOr("Still", false));
    }

    //? if >=1.21.6 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    //?} else {
    /*@Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        ValueOutput output = ValueOutput.of(tag, this.registryAccess());
    *///?}
        output.putInt("Shape", shape());
        output.putInt("Kind", kind().ordinal());
        output.putBoolean("Still", still());
    }
}
