package za.co.neroland.nerospace.world.planet.titan.entity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.entity.FaunaStats;
import za.co.neroland.nerospace.entity.TerraformLivestock;
import za.co.neroland.nerospace.world.planet.titan.TitanContent;

/**
 * Dune Drifter: a slow puffball under a kite membrane that rides Titan's thick air low over the tholin dunes. It falls
 * no faster than {@link TitanFaunaRules#DRIFT_FALL}, so it never takes fall damage, and on the ground it now and then
 * takes off again. Breeds with Methane Clathrate (Neroland Core's {@code nerolandcore:methane_clathrate}, looked up by
 * id; Tholin Resin if that item is missing). Native fauna; it stores nothing about any player.
 */
public class DuneDrifter extends TerraformLivestock {

    private static final Identifier CLATHRATE = Identifier.fromNamespaceAndPath("nerolandcore", "methane_clathrate");

    public DuneDrifter(EntityType<? extends DuneDrifter> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createLivestockAttributes(FaunaStats.DUNE_DRIFTER_HEALTH, FaunaStats.DUNE_DRIFTER_SPEED);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 v = this.getDeltaMovement();
        double vy = TitanFaunaRules.driftVy(v.y);
        if (!this.level().isClientSide()
                && TitanFaunaRules.hops(this.onGround(), this.getRandom().nextInt(TitanFaunaRules.DRIFT_HOP_CHANCE))) {
            vy = TitanFaunaRules.DRIFT_HOP;
        }
        if (vy != v.y) {
            this.setDeltaMovement(v.x, vy, v.z);
        }
        this.resetFallDistance();
    }

    @Override
    protected Item breedingFood() {
        return BuiltInRegistries.ITEM.getOptional(CLATHRATE).orElseGet(() -> TitanContent.THOLIN_RESIN.get());
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return TitanContent.DUNE_DRIFTER.get().create(level, EntitySpawnReason.BREEDING);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }
}
