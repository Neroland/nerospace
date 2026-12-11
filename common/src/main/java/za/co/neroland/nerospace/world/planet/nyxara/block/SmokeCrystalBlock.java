package za.co.neroland.nerospace.world.planet.nyxara.block;

import com.mojang.serialization.MapCodec;

//? if <26.4 {
/*import net.minecraft.sounds.SoundEvents;
*///?}
import net.minecraft.world.level.block.HalfTransparentBlock;
//? if <26.4 {
/*import net.minecraft.world.level.block.SoundType;
*///?}

import za.co.neroland.nerolandcore.registry.BlockCodecs;

/**
 * Smoke Crystal (Nyxara nightside): absorbs sound. Steps and falls on it are silent (vanilla's
 * {@code intentionally_empty} event), breaking and placing sound like amethyst, and it is in
 * {@code #minecraft:occludes_vibration_signals} and {@code #minecraft:dampens_vibrations}. Faint inner glow, light 1.
 */
public class SmokeCrystalBlock extends HalfTransparentBlock {

    public static final MapCodec<SmokeCrystalBlock> CODEC = BlockCodecs.simple(SmokeCrystalBlock::new);

    /** Amethyst break / place / hit with silent step and fall. */
    //? if >=26.4 {
    // 26.4 sound sets are a datapack registry: data/nerospace/block_sound_set/hush.json (resources-26.4).
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> HUSH =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK_SOUND_SET,
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("nerospace", "hush"));
    //?} else {
    /*public static final SoundType HUSH = new SoundType(1.0F, 1.0F, SoundType.AMETHYST.getBreakSound(),
            SoundEvents.EMPTY, SoundType.AMETHYST.getPlaceSound(), SoundType.AMETHYST.getHitSound(), SoundEvents.EMPTY);
    *///?}

    public SmokeCrystalBlock(Properties properties) {
        super(properties);
    }

    protected MapCodec<? extends SmokeCrystalBlock> codec() {
        return CODEC;
    }
}
