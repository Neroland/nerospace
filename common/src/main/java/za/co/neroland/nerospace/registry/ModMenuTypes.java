package za.co.neroland.nerospace.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.menu.FuelDepotMenu;
import za.co.neroland.nerospace.menu.ShipyardFabricatorMenu;
import za.co.neroland.nerospace.menu.AdvancedFilterMenu;
import za.co.neroland.nerospace.menu.CombustionGeneratorMenu;
import za.co.neroland.nerospace.menu.NerosiumGrinderMenu;
import za.co.neroland.nerospace.menu.FuelRefineryMenu;
import za.co.neroland.nerospace.menu.FuelTankMenu;
import za.co.neroland.nerospace.menu.HydrationModuleMenu;
import za.co.neroland.nerospace.menu.LaunchControllerMenu;
import za.co.neroland.nerospace.menu.OxygenGeneratorMenu;
import za.co.neroland.nerospace.machine.quarry.QuarryMenu;
import za.co.neroland.nerospace.menu.PassiveGeneratorMenu;
import za.co.neroland.nerospace.menu.PipeConfigMenu;
import za.co.neroland.nerospace.menu.StationCharterMenu;
import za.co.neroland.nerospace.menu.TerraformMonitorMenu;
import za.co.neroland.nerospace.menu.TerraformerMenu;
import za.co.neroland.nerospace.progression.StarGuideMenu;
import za.co.neroland.nerospace.rocket.RocketMenu;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/** Menu types, shared via {@link RegistrationProvider} over the vanilla MENU registry. */
public final class ModMenuTypes {

    public static final RegistrationProvider<MenuType<?>> MENUS =
            RegistrationProvider.get(Registries.MENU, NerospaceCommon.MOD_ID);

    public static final RegistryEntry<MenuType<CombustionGeneratorMenu>> COMBUSTION_GENERATOR =
            MENUS.register("combustion_generator",
                    key -> new MenuType<>(CombustionGeneratorMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<NerosiumGrinderMenu>> NEROSIUM_GRINDER =
            MENUS.register("nerosium_grinder",
                    key -> new MenuType<>(NerosiumGrinderMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<PipeConfigMenu>> PIPE_CONFIG =
            MENUS.register("pipe_config",
                    key -> new MenuType<>(PipeConfigMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<AdvancedFilterMenu>> ADVANCED_FILTER =
            MENUS.register("advanced_filter",
                    key -> new MenuType<>(AdvancedFilterMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<PassiveGeneratorMenu>> PASSIVE_GENERATOR =
            MENUS.register("passive_generator",
                    key -> new MenuType<>(PassiveGeneratorMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<OxygenGeneratorMenu>> OXYGEN_GENERATOR =
            MENUS.register("oxygen_generator",
                    key -> new MenuType<>(OxygenGeneratorMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<RocketMenu>> ROCKET =
            MENUS.register("rocket",
                    key -> new MenuType<>(RocketMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<FuelTankMenu>> FUEL_TANK =
            MENUS.register("fuel_tank",
                    key -> new MenuType<>(FuelTankMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<FuelRefineryMenu>> FUEL_REFINERY =
            MENUS.register("fuel_refinery",
                    key -> new MenuType<>(FuelRefineryMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<QuarryMenu>> QUARRY_CONTROLLER =
            MENUS.register("quarry_controller",
                    key -> new MenuType<>(QuarryMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<za.co.neroland.nerospace.machine.bore.TunnelBoreMenu>> TUNNEL_BORE =
            MENUS.register("tunnel_bore",
                    key -> new MenuType<>(za.co.neroland.nerospace.machine.bore.TunnelBoreMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<TerraformerMenu>> TERRAFORMER =
            MENUS.register("terraformer",
                    key -> new MenuType<>(TerraformerMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<HydrationModuleMenu>> HYDRATION_MODULE =
            MENUS.register("hydration_module",
                    key -> new MenuType<>(HydrationModuleMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<za.co.neroland.nerospace.menu.DriftCatcherMenu>> DRIFT_CATCHER =
            MENUS.register("drift_catcher",
                    key -> new MenuType<>(za.co.neroland.nerospace.menu.DriftCatcherMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<ShipyardFabricatorMenu>> SHIPYARD_FABRICATOR =
            MENUS.register("shipyard_fabricator",
                    key -> new MenuType<>(ShipyardFabricatorMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<FuelDepotMenu>> FUEL_DEPOT =
            MENUS.register("fuel_depot", key -> new MenuType<>(FuelDepotMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<TerraformMonitorMenu>> TERRAFORM_MONITOR =
            MENUS.register("terraform_monitor",
                    key -> new MenuType<>(TerraformMonitorMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<StarGuideMenu>> STAR_GUIDE =
            MENUS.register("star_guide",
                    key -> new MenuType<>(StarGuideMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<LaunchControllerMenu>> LAUNCH_CONTROLLER =
            MENUS.register("launch_controller",
                    key -> new MenuType<>(LaunchControllerMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<za.co.neroland.nerospace.route.CargoPadMenu>> CARGO_PAD =
            MENUS.register("cargo_pad",
                    key -> new MenuType<>(za.co.neroland.nerospace.route.CargoPadMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<StationCharterMenu>> STATION_CHARTER =
            MENUS.register("station_charter",
                    key -> new MenuType<>(StationCharterMenu::new, FeatureFlags.VANILLA_SET));

    /** The Station Console, opened from a bound Station Core. */
    public static final RegistryEntry<MenuType<za.co.neroland.nerospace.suit.SuitFabricatorMenu>> SUIT_FABRICATOR =
            MENUS.register("suit_fabricator",
                    key -> new MenuType<>(za.co.neroland.nerospace.suit.SuitFabricatorMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<za.co.neroland.nerospace.menu.StationConsoleMenu>> STATION_CONSOLE =
            MENUS.register("station_console",
                    key -> new MenuType<>(za.co.neroland.nerospace.menu.StationConsoleMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<za.co.neroland.nerospace.menu.GroundStationMenu>> GROUND_STATION =
            MENUS.register("ground_station",
                    key -> new MenuType<>(za.co.neroland.nerospace.menu.GroundStationMenu::new, FeatureFlags.VANILLA_SET));

    private ModMenuTypes() {
    }

    public static void init() {
    }
}
