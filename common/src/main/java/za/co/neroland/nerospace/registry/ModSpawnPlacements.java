package za.co.neroland.nerospace.registry;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/**
 * Cross-loader natural-spawn placement rules for the ported creatures. The loaders apply them
 * differently — NeoForge through {@code RegisterSpawnPlacementsEvent} (which adds a REPLACE/AND/OR
 * {@code Operation}), Fabric through the vanilla {@code SpawnPlacements#register} static — so this
 * exposes each rule (entity type + placement type + heightmap + predicate) through a {@link Sink}
 * and lets each loader register it its own way.
 *
 * <p>Every land creature spawns on solid ground with open space above; Europa's two sea creatures spawn in water
 * (2.4.0). The Xertz Stalker (hostile)
 * deliberately keeps a light-independent rule so Greenxertz is dangerous day and night; the
 * terraform livestock graze only on grassed (matured) ground. The Ruin Warden has no natural rule
 * — it is a structure/event boss only.
 */
public final class ModSpawnPlacements {

    /** Receives one placement rule for loader-specific registration. */
    public interface Sink {
        <T extends Mob> void register(EntityType<T> type, SpawnPlacementType placementType,
                Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate);
    }

    public static void registerAll(Sink sink) {
        ground(sink, ModEntities.XERTZ_STALKER);
        ground(sink, ModEntities.QUARTZ_CRAWLER);
        ground(sink, ModEntities.GREENLING);
        ground(sink, ModEntities.CINDER_STALKER);
        ground(sink, ModEntities.FROST_STRIDER);
        ground(sink, ModEntities.ALIEN_VILLAGER);
        grass(sink, ModEntities.MEADOW_LOPER);
        grass(sink, ModEntities.EMBER_STRUTTER);
        grass(sink, ModEntities.WOOLLY_DRIFT);
        // Terraform fauna: the grazers need grassed (Living) ground; the moth needs the dark.
        grass(sink, za.co.neroland.nerospace.world.planet.luna.LunaContent.MOON_HOPPER);
        grass(sink, za.co.neroland.nerospace.world.planet.mars.MarsContent.DUST_STRIDER);
        dim(sink, za.co.neroland.nerospace.world.planet.nyxara.NyxaraContent.DUSK_MOTH);
        // Europa (2.4.0): two sea creatures in water at any light (the ray on the deep floor only), the skater on ice.
        water(sink, za.co.neroland.nerospace.world.planet.europa.EuropaContent.LANTERN_DRIFTER);
        deepWater(sink, za.co.neroland.nerospace.world.planet.europa.EuropaContent.VENT_RAY);
        ground(sink, za.co.neroland.nerospace.world.planet.europa.EuropaContent.SHELL_SKATER);
        // Titan (2.7.0): both on open ground (the skimmer's spawn biome is the methane-sea shore).
        ground(sink, za.co.neroland.nerospace.world.planet.titan.TitanContent.METHANE_SKIMMER);
        ground(sink, za.co.neroland.nerospace.world.planet.titan.TitanContent.DUNE_DRIFTER);
    }

    /** In water with water above, any light. */
    private static <T extends Mob> void water(Sink sink, RegistryEntry<EntityType<T>> entry) {
        sink.register(entry.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> inWater(level, pos));
    }

    /** {@link #water} below Y {@code EuropaFaunaRules.RAY_MAX_SPAWN_Y} only. */
    private static <T extends Mob> void deepWater(Sink sink, RegistryEntry<EntityType<T>> entry) {
        sink.register(entry.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> pos.getY()
                        < za.co.neroland.nerospace.world.planet.europa.entity.EuropaFaunaRules.RAY_MAX_SPAWN_Y
                        && inWater(level, pos));
    }

    private static boolean inWater(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos) {
        return level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)
                && level.getFluidState(pos.above()).is(net.minecraft.tags.FluidTags.WATER);
    }

    /**
     * Away from lamps only (block light at most {@link za.co.neroland.nerospace.entity.FaunaStats#MOTH_MAX_LIGHT})
     * with solid ground below and air at the spawn position. Sky light is ignored: Nyxara's fixed twilight sky would
     * otherwise keep the moth out of every open lawn of the grove, and torches are what should keep it away.
     */
    private static <T extends Mob> void dim(Sink sink, RegistryEntry<EntityType<T>> entry) {
        sink.register(entry.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) ->
                        za.co.neroland.nerospace.entity.FaunaStats.mothMaySpawnAt(
                                level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos))
                                && !level.getBlockState(pos.below()).isAir()
                                && level.getBlockState(pos).isAir());
    }

    /** Solid ground below, open air at the spawn position; light-independent. */
    private static <T extends Mob> void ground(Sink sink, RegistryEntry<EntityType<T>> entry) {
        sink.register(entry.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) ->
                        !level.getBlockState(pos.below()).isAir() && level.getBlockState(pos).isAir());
    }

    /** Grassed (matured/terraformed) ground only — the reliable runtime signal for mature biomes. */
    private static <T extends Mob> void grass(Sink sink, RegistryEntry<EntityType<T>> entry) {
        sink.register(entry.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) ->
                        level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)
                                && level.getBlockState(pos).isAir());
    }

    private ModSpawnPlacements() {
    }
}
