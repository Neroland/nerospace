package za.co.neroland.nerospace.world.station.shipyard;

import java.util.function.Function;
import java.util.function.UnaryOperator;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import za.co.neroland.nerolandcore.registry.BlockEntityTypeCompat;
import za.co.neroland.nerospace.registry.ModBlockEntities;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/** The machines of the Shipyard and Fuel Depot modules: the Shipyard Fabricator and the Fuel Depot Tank. */
public final class ShipyardContent {

    public static final RegistryEntry<ShipyardFabricatorBlock> SHIPYARD_FABRICATOR = block("shipyard_fabricator",
            ShipyardFabricatorBlock::new, p -> p.mapColor(MapColor.COLOR_ORANGE)
                    .lightLevel(state -> state.getValue(ShipyardFabricatorBlock.LIT) ? 10 : 0));

    public static final RegistryEntry<FuelDepotTankBlock> FUEL_DEPOT_TANK = block("fuel_depot_tank",
            FuelDepotTankBlock::new, p -> p.mapColor(MapColor.METAL));

    public static final RegistryEntry<BlockEntityType<ShipyardFabricatorBlockEntity>> SHIPYARD_FABRICATOR_BE =
            ModBlockEntities.BLOCK_ENTITIES.register("shipyard_fabricator",
                    key -> BlockEntityTypeCompat.create(ShipyardFabricatorBlockEntity::new, SHIPYARD_FABRICATOR.get()));
    public static final RegistryEntry<BlockEntityType<FuelDepotTankBlockEntity>> FUEL_DEPOT_TANK_BE =
            ModBlockEntities.BLOCK_ENTITIES.register("fuel_depot_tank",
                    key -> BlockEntityTypeCompat.create(FuelDepotTankBlockEntity::new, FUEL_DEPOT_TANK.get()));

    public static final RegistryEntry<BlockItem> SHIPYARD_FABRICATOR_ITEM =
            blockItem("shipyard_fabricator", SHIPYARD_FABRICATOR);
    public static final RegistryEntry<BlockItem> FUEL_DEPOT_TANK_ITEM =
            blockItem("fuel_depot_tank", FUEL_DEPOT_TANK);

    private ShipyardContent() {
    }

    /** Forces class load, which registers everything above. */
    public static void init() {
    }

    private static <B extends Block> RegistryEntry<B> block(String name,
            Function<BlockBehaviour.Properties, B> factory, UnaryOperator<BlockBehaviour.Properties> props) {
        return ModBlocks.BLOCKS.register(name, key -> factory.apply(props.apply(BlockBehaviour.Properties.of()
                .setId(key).strength(4.0F, 12.0F).requiresCorrectToolForDrops().noOcclusion()
                //? if >=26.4 {
                .sound(BlockSoundSets.METAL))));
                //?} else {
                /*.sound(SoundType.METAL))));
                *///?}
    }

    private static RegistryEntry<BlockItem> blockItem(String name, RegistryEntry<? extends Block> block) {
        return ModItems.ITEMS.register(name, key -> new BlockItem(block.get(), new Item.Properties().setId(key)));
    }
}
