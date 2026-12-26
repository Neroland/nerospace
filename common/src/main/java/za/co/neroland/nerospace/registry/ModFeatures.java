package za.co.neroland.nerospace.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
//? if <26.3 {
/*import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
*///?}

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerospace.world.HamletFeature;
import za.co.neroland.nerospace.world.IceFractureFeature;
import za.co.neroland.nerospace.world.MegaCityFeature;
import za.co.neroland.nerospace.world.RuinFeature;
import za.co.neroland.nerospace.world.planet.belt.DerelictShipFeature;
import za.co.neroland.nerospace.world.planet.mars.worldgen.DerelictHabitatFeature;
import za.co.neroland.nerospace.world.planet.mars.worldgen.RoverWreckFeature;

/**
 * Custom worldgen feature types, ported cross-loader via {@link RegistrationProvider} over the vanilla
 * {@code FEATURE} registry (the root used a NeoForge {@code DeferredRegister}). The configured/placed
 * feature JSON (copied from the root's datagen) reference these by id; the Greenxertz biome lists the
 * placed features so they generate there.
 */
public final class ModFeatures {

    //? if >=26.3 {
    // Minecraft 26.3 made features data-driven values: the registry now holds each type's MapCodec, and
    // the configured instances live in data/nerospace/worldgen/feature/*.json.
    public static final RegistrationProvider<com.mojang.serialization.MapCodec<? extends Feature>> FEATURE_TYPES =
            RegistrationProvider.get(Registries.FEATURE_TYPE, NerospaceCommon.MOD_ID);

    public static final RegistryEntry<com.mojang.serialization.MapCodec<HamletFeature>> HAMLET =
            FEATURE_TYPES.register("hamlet", key -> HamletFeature.CODEC);

    public static final RegistryEntry<com.mojang.serialization.MapCodec<RuinFeature>> RUIN =
            FEATURE_TYPES.register("ruin", key -> RuinFeature.CODEC);

    public static final RegistryEntry<com.mojang.serialization.MapCodec<MegaCityFeature>> MEGA_CITY =
            FEATURE_TYPES.register("mega_city", key -> MegaCityFeature.CODEC);

    public static final RegistryEntry<com.mojang.serialization.MapCodec<RoverWreckFeature>> ROVER_WRECK =
            FEATURE_TYPES.register("rover_wreck", key -> RoverWreckFeature.CODEC);

    public static final RegistryEntry<com.mojang.serialization.MapCodec<DerelictHabitatFeature>> DERELICT_HABITAT =
            FEATURE_TYPES.register("derelict_habitat", key -> DerelictHabitatFeature.CODEC);

    public static final RegistryEntry<com.mojang.serialization.MapCodec<DerelictShipFeature>> DERELICT_SHIP =
            FEATURE_TYPES.register("derelict_ship", key -> DerelictShipFeature.CODEC);

    public static final RegistryEntry<com.mojang.serialization.MapCodec<IceFractureFeature>> ICE_FRACTURE =
            FEATURE_TYPES.register("ice_fracture", key -> IceFractureFeature.CODEC);

    //?} else {
    /*public static final RegistrationProvider<Feature<?>> FEATURES =
            RegistrationProvider.get(Registries.FEATURE, NerospaceCommon.MOD_ID);

    public static final RegistryEntry<HamletFeature> HAMLET =
            FEATURES.register("hamlet", key -> new HamletFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryEntry<RuinFeature> RUIN =
            FEATURES.register("ruin", key -> new RuinFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryEntry<MegaCityFeature> MEGA_CITY =
            FEATURES.register("mega_city", key -> new MegaCityFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryEntry<RoverWreckFeature> ROVER_WRECK =
            FEATURES.register("rover_wreck", key -> new RoverWreckFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryEntry<DerelictHabitatFeature> DERELICT_HABITAT =
            FEATURES.register("derelict_habitat", key -> new DerelictHabitatFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryEntry<DerelictShipFeature> DERELICT_SHIP =
            FEATURES.register("derelict_ship", key -> new DerelictShipFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryEntry<IceFractureFeature> ICE_FRACTURE =
            FEATURES.register("ice_fracture", key -> new IceFractureFeature(NoneFeatureConfiguration.CODEC));
    *///?}

    private ModFeatures() {
    }

    public static void init() {
    }
}
