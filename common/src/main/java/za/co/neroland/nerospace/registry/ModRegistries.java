package za.co.neroland.nerospace.registry;

/**
 * Aggregates the cross-loader content registries. Called once from
 * {@link za.co.neroland.nerospace.NerospaceCommon#init()}. Order matters on the eager (Fabric)
 * loader: fluids before blocks/items (the liquid block + bucket resolve the fluid at construction),
 * and blocks before items (the block item references its block).
 */
public final class ModRegistries {

    private ModRegistries() {
    }

    public static void init() {
        ModSounds.init();
        ModParticles.init();
        ModDataComponents.init();
        za.co.neroland.nerospace.fluid.ModFluids.init();
        ModBlocks.init();
        ModItems.init();
        ModBlockEntities.init();
        ModMenuTypes.init();
        ModEntities.init();
        ModFeatures.init();
        // Planet content: each planet class registers its blocks before its block items through
        // the shared providers above, so these run after every provider exists and before the tab.
        za.co.neroland.nerospace.world.planet.luna.LunaContent.init();
        za.co.neroland.nerospace.world.planet.mars.MarsContent.init();
        za.co.neroland.nerospace.world.planet.cindara.CindaraContent.init();
        za.co.neroland.nerospace.world.planet.glacira.GlaciraContent.init();
        za.co.neroland.nerospace.world.planet.greenxertz.GreenxertzContent.init();
        za.co.neroland.nerospace.world.planet.nyxara.NyxaraContent.init();
        // Orbital station blocks (hull, truss, wings, plates, trays, telescope).
        za.co.neroland.nerospace.world.station.StationContent.init();
        // The Docking Ring (a DOCK landing node) — block + item.
        za.co.neroland.nerospace.rocket.DockingContent.init();
        // 2.4.0: appended after every 2.3.1 provider so the earlier runtime raw ids keep their order.
        za.co.neroland.nerospace.world.planet.europa.EuropaContent.init();
        // 2.7.0: Titan, appended after Europa.
        za.co.neroland.nerospace.world.planet.titan.TitanContent.init();
        za.co.neroland.nerospace.world.planet.solar.SolarContent.init();
        // 2.23.0: the Asteroid Belt, appended after the solar worlds.
        za.co.neroland.nerospace.world.planet.belt.BeltContent.init();
        za.co.neroland.nerospace.world.planet.belt.DerelictContent.init();
        // 2.24.0: the Shipyard Fabricator and the Fuel Depot Tank, then the satellites and their ground equipment.
        za.co.neroland.nerospace.world.station.shipyard.ShipyardContent.init();
        za.co.neroland.nerospace.satellite.SatelliteContent.init();
        ModCreativeTab.init();
        za.co.neroland.nerospace.network.ModNetwork.init();
        za.co.neroland.nerospace.suit.SuitItems.init();
        za.co.neroland.nerospace.suit.SuitRecipes.init();
    }
}
