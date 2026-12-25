package za.co.neroland.nerospace.world.planet.belt;

//? if <26.3 {
/*import com.mojang.serialization.Codec;
*///?}

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
//? if <26.3 {
/*import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
*///?}

import za.co.neroland.nerolandcore.ore.CoreOres;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.rocket.DockingRingPart;
import za.co.neroland.nerospace.world.AlienBuild;
import za.co.neroland.nerospace.world.SettlementPlacement;
import za.co.neroland.nerospace.world.StructureRegion;
import za.co.neroland.nerospace.world.StructureSpacing;

/**
 * A derelict ship, adrift in the Asteroid Belt: a tapered hull with a deck, a bridge, a crew room and an engine room
 * whose Drive Core still runs, shut airlock hatches, holes where rocks went through, lockers, and a dead Docking Ring
 * on its back. Three hull sizes, lying along either axis. Spaced by {@link StructureSpacing}; every write stays in the
 * feature's 3x3-chunk region.
 */
//? if >=26.3 {
public class DerelictShipFeature implements Feature {
//?} else {
/*public class DerelictShipFeature extends Feature<NoneFeatureConfiguration> {
*///?}

    //? if >=26.3 {
    // Minecraft 26.3+: features are data-driven values; this configuration-free type has one instance.
    public static final DerelictShipFeature INSTANCE = new DerelictShipFeature();
    public static final com.mojang.serialization.MapCodec<DerelictShipFeature> CODEC = com.mojang.serialization.MapCodec.unit(INSTANCE);

    @Override
    public com.mojang.serialization.MapCodec<? extends Feature> codec() {
        return CODEC;
    }
    //?}
    //? if <26.3 {
    /*public DerelictShipFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }
    *///?}

    //? if >=26.3 {
    @Override
    public boolean place(WorldGenLevel level, net.minecraft.world.level.chunk.ChunkGenerator generator, RandomSource rand,
            BlockPos o) {
        return generate(level, rand, o);
    }
    //?} else {
    /*@Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        return generate(ctx.level(), ctx.random(), ctx.origin());
    }
    *///?}

    /** The hull sizes: half length, half width, height of the roof above the deck. */
    enum Hull {
        SHUTTLE(7, 3, 4), COURIER(11, 3, 5), FREIGHTER(15, 5, 6);

        final int half;
        final int beam;
        final int roof;

        Hull(int half, int beam, int roof) {
            this.half = half;
            this.beam = beam;
            this.roof = roof;
        }

        /** Half the hull's width at {@code u} blocks from its middle towards the bow. */
        int width(int u) {
            return Math.min(this.beam, 1 + this.half - u);
        }

        /** Where the bulkhead before the engine room stands. */
        int bulkhead() {
            return -this.half + 4;
        }

        static Hull pick(float roll) {
            return roll < 0.45F ? SHUTTLE : roll < 0.8F ? COURIER : FREIGHTER;
        }
    }

    /** Version-neutral body shared by both feature APIs. */
    private boolean generate(WorldGenLevel level, RandomSource rand, BlockPos o) {
        StructureRegion region = SettlementPlacement.beginPlain(level, o, StructureSpacing.Roi.DERELICT_SHIP);
        if (region == null) {
            return false;
        }
        Hull hull = Hull.pick(rand.nextFloat());
        boolean alongX = rand.nextBoolean();
        int bow = rand.nextBoolean() ? 1 : -1;
        Plan plan = new Plan(new AlienBuild.Site(level, AlienBuild.XERTZ, region), o, alongX, bow);
        shell(plan, hull);
        breaches(plan, hull, rand);
        fittings(plan, hull);
        ring(level, plan, hull);
        lockers(level, plan, hull, rand);
        return true;
    }

    /** A shuttle for a gallery or exhibit: the hull, its holes and its fittings, always the same, with no lockers. */
    static void pose(net.minecraft.server.level.ServerLevel level, BlockPos deck) {
        Plan plan = new Plan(new AlienBuild.Site(level, AlienBuild.XERTZ, null), deck, true, 1);
        shell(plan, Hull.SHUTTLE);
        breaches(plan, Hull.SHUTTLE, RandomSource.create(4L));
        fittings(plan, Hull.SHUTTLE);
        ring(level, plan, Hull.SHUTTLE);
    }

    /** Ship space (u to the bow, h up from the deck, v across) laid onto the world. */
    private record Plan(AlienBuild.Site site, BlockPos origin, boolean alongX, int bow) {

        BlockPos at(int u, int h, int v) {
            return this.alongX ? this.origin.offset(u * this.bow, h, v) : this.origin.offset(v, h, u * this.bow);
        }

        void set(int u, int h, int v, BlockState state) {
            BlockPos at = at(u, h, v);
            this.site.set(at.getX(), at.getY(), at.getZ(), state);
        }

        BlockState hatch(boolean fore) {
            boolean x = fore == this.alongX;
            return DerelictContent.HATCH.get().defaultBlockState()
                    .setValue(DerelictHatchBlock.AXIS, x ? Direction.Axis.X : Direction.Axis.Z);
        }
    }

    private static void shell(Plan plan, Hull hull) {
        BlockState plating = DerelictContent.PLATING.get().defaultBlockState();
        BlockState deck = DerelictContent.DECK.get().defaultBlockState();
        BlockState window = DerelictContent.WINDOW.get().defaultBlockState();
        for (int u = -hull.half; u <= hull.half; u++) {
            int width = hull.width(u);
            boolean end = Math.abs(u) == hull.half;
            for (int v = -width; v <= width; v++) {
                for (int h = 0; h <= hull.roof; h++) {
                    boolean side = Math.abs(v) == width;
                    boolean edge = h == 0 || h == hull.roof;
                    if (side && edge) {
                        continue; // rounded shoulders
                    }
                    BlockState state;
                    if (h == 0) {
                        state = deck;
                    } else if (side || edge || end || u == hull.bulkhead()) {
                        boolean pane = h == 2 && side && !end && u > hull.bulkhead() + 1 && Math.floorMod(u, 4) >= 2;
                        boolean bridge = h == 2 && u == hull.half;
                        state = pane || bridge ? window : plating;
                    } else {
                        state = AlienBuild.air();
                    }
                    plan.set(u, h, v, state);
                }
            }
        }
        // Two engine bells behind the hull, and a keel rib below it.
        for (int v : new int[] {-1, 1}) {
            plan.set(-hull.half - 1, 1, v, deck);
            plan.set(-hull.half - 1, 2, v, deck);
        }
        for (int u = -hull.half + 2; u <= hull.half - 4; u++) {
            plan.set(u, -1, 0, plating);
        }
    }

    /** Where rocks went through: two or three round holes in the sides, never under the ring or at a hatch. */
    private static void breaches(Plan plan, Hull hull, RandomSource rand) {
        int holes = hull == Hull.SHUTTLE ? 2 : 3;
        for (int i = 0; i < holes; i++) {
            int u = 3 + rand.nextInt(Math.max(1, hull.half - 5));
            if (rand.nextBoolean()) {
                u = -u;
            }
            int side = rand.nextBoolean() ? 1 : -1;
            int v = side * hull.width(u);
            int h = 1 + rand.nextInt(hull.roof - 1);
            for (int du = -2; du <= 2; du++) {
                for (int dh = -1; dh <= 2; dh++) {
                    for (int in = 0; in <= 1; in++) {
                        if (du * du + dh * dh <= 2 + rand.nextInt(3) && h + dh > 0 && u + du != hull.bulkhead()
                                && Math.abs(u + du) >= 2) {
                            plan.set(u + du, h + dh, v - side * in, AlienBuild.air());
                        }
                    }
                }
            }
        }
    }

    private static void fittings(Plan plan, Hull hull) {
        for (int h = 1; h <= 2; h++) {
            plan.set(0, h, -hull.beam, plan.hatch(false));
            plan.set(0, h, hull.beam, plan.hatch(false));
            plan.set(hull.bulkhead(), h, 0, plan.hatch(true));
        }
        BlockState lamp = DerelictContent.LAMP.get().defaultBlockState();
        for (int u = hull.bulkhead() + 3; u <= hull.half - 2; u += 4) {
            plan.set(u, 0, 0, lamp);
        }
        plan.set(-hull.half + 2, 1, 0, DerelictContent.DRIVE_CORE.get().defaultBlockState());
        plan.set(-hull.half + 2, 0, 0, lamp);
    }

    /** The dead dock on the ship's back, with open sky above it. */
    private static void ring(WorldGenLevel level, Plan plan, Hull hull) {
        BlockPos centre = plan.at(0, hull.roof + 1, 0);
        BlockState plating = DerelictContent.PLATING.get().defaultBlockState();
        for (DockingRingPart part : DockingRingPart.values()) {
            BlockPos at = part.at(centre);
            int top = Math.max(at.getY() + 4, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, at.getX(), at.getZ()));
            plan.site().set(at.getX(), at.getY() - 1, at.getZ(), plating);
            for (int y = at.getY() + 1; y <= top; y++) {
                plan.site().set(at.getX(), y, at.getZ(), AlienBuild.air());
            }
            plan.site().set(at.getX(), at.getY(), at.getZ(), DerelictContent.DOCKING_RING.get().defaultBlockState()
                    .setValue(DerelictRingBlock.PART, part));
        }
    }

    private static void lockers(WorldGenLevel level, Plan plan, Hull hull, RandomSource rand) {
        locker(level, plan, hull.half - 3, 0, rand, true);
        if (hull != Hull.SHUTTLE) {
            locker(level, plan, -hull.half + 2, 2, rand, false);
        }
        if (hull == Hull.FREIGHTER) {
            locker(level, plan, 4, -3, rand, false);
            locker(level, plan, -5, 3, rand, false);
        }
    }

    private static void locker(WorldGenLevel level, Plan plan, int u, int v, RandomSource rand, boolean bridge) {
        BlockPos at = plan.at(u, 1, v);
        plan.site().set(at.getX(), at.getY(), at.getZ(), Blocks.CHEST.defaultBlockState());
        if (!(level.getBlockEntity(at) instanceof ChestBlockEntity chest)) {
            return;
        }
        chest.setItem(3, new ItemStack(CoreOres.RAW_FERRONICKEL.get(), 2 + rand.nextInt(5)));
        chest.setItem(11, new ItemStack(DerelictContent.PLATING_ITEM.get(), 4 + rand.nextInt(9)));
        chest.setItem(16, new ItemStack(CoreOres.VOLATILE_ICE_SHARD.get(), 2 + rand.nextInt(6)));
        if (rand.nextFloat() < 0.45F) {
            chest.setItem(6, new ItemStack(CoreOres.RAW_IRIDIUM.get(), 1 + rand.nextInt(2)));
        }
        if (rand.nextFloat() < 0.3F) {
            chest.setItem(22, new ItemStack(ModItems.ROCKET_FUEL_CANISTER.get(), 1 + rand.nextInt(2)));
        }
        if (bridge && rand.nextFloat() < 0.4F) {
            chest.setItem(13, new ItemStack(za.co.neroland.nerolandcore.registry.ModItems.FIELD_REPAIR_KIT.get()));
        }
    }
}
