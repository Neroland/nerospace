package za.co.neroland.nerospace.world.planet.titan.entity;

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
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.world.planet.titan.TitanContent;

/**
 * Methane Skimmer: a flat, long-legged glider of Titan's methane seas. It rests its wide pads on the liquid and does
 * not sink ({@link TitanFaunaRules#skimVy}), wanders the frost shores, panics when hit and breeds with Tholin Resin.
 * Native fauna (methane never chills it); it stores nothing about any player. Sounds reuse the vanilla strider.
 */
public class MethaneSkimmer extends TerraformLivestock {

    public MethaneSkimmer(EntityType<? extends MethaneSkimmer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createLivestockAttributes(FaunaStats.SKIMMER_HEALTH, FaunaStats.SKIMMER_SPEED);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        boolean inMethane = ModFluids.isMethane(this.level().getFluidState(this.blockPosition()).getType());
        if (inMethane) {
            Vec3 v = this.getDeltaMovement();
            this.setDeltaMovement(v.x, TitanFaunaRules.skimVy(v.y, true), v.z);
            this.resetFallDistance();
        }
    }

    @Override
    protected Item breedingFood() {
        return TitanContent.THOLIN_RESIN.get();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return TitanContent.METHANE_SKIMMER.get().create(level, EntitySpawnReason.BREEDING);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.STRIDER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.STRIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STRIDER_DEATH;
    }
}
