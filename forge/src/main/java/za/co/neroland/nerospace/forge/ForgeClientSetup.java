package za.co.neroland.nerospace.forge;

import net.minecraft.client.gui.screens.MenuScreens;
//? if >=26.1 {
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.block.FluidModel;
//?}
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
//? if >=26.1 {
import net.minecraft.client.resources.model.sprite.Material;
//?}
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
//? if >=1.20.5 {
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
//?}
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.client.ClientBlockEntityRenderers;
import za.co.neroland.nerospace.client.ClientEntityRenderers;
import za.co.neroland.nerospace.client.ClientOxygenVisuals;
import za.co.neroland.nerospace.client.GalleryCaptureHarness;
import za.co.neroland.nerospace.client.CombustionGeneratorScreen;
import za.co.neroland.nerospace.client.FuelRefineryScreen;
import za.co.neroland.nerospace.client.FuelTankScreen;
import za.co.neroland.nerospace.client.HydrationModuleScreen;
import za.co.neroland.nerospace.client.MeteorTrackerHud;
import za.co.neroland.nerospace.client.NerosiumGrinderScreen;
import za.co.neroland.nerospace.client.OxygenGeneratorScreen;
import za.co.neroland.nerospace.client.OxygenHud;
import za.co.neroland.nerospace.client.PassiveGeneratorScreen;
import za.co.neroland.nerospace.client.PipeConfigScreen;
import za.co.neroland.nerospace.client.QuarryScreen;
import za.co.neroland.nerospace.client.TunnelBoreScreen;
import za.co.neroland.nerospace.client.RocketScreen;
import za.co.neroland.nerospace.client.StarGuideScreen;
import za.co.neroland.nerospace.client.TerraformMonitorScreen;
import za.co.neroland.nerospace.client.TerraformerScreen;
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.registry.ModMenuTypes;

/** Forge client-only wiring for screens, renderers, fluid models, HUD, and client ticks. */
public final class ForgeClientSetup {

    private ForgeClientSetup() {
    }

    public static void init(BusGroup modBusGroup) {
        FMLClientSetupEvent.getBus(modBusGroup).addListener(ForgeClientSetup::onClientSetup);
        // 26.4: no renderer or particle-provider events; both go into the client registries, the renderers from client
        // setup.
        //? if >=26.4 {
        // Particle providers are read once, when vanilla builds its particle resources, so they go in as soon as
        // Nerospace's particle types exist (after its own DeferredRegister, hence LOWEST) instead of at client setup.
        net.minecraftforge.registries.RegisterEvent.getBus(modBusGroup).addListener(
                net.minecraftforge.eventbus.api.listener.Priority.LOWEST, event -> {
                    if (event.getRegistryKey().equals(net.minecraft.core.registries.Registries.PARTICLE_TYPE)) {
                        registerParticles();
                    }
                });
        //?}
        //? if <26.4 {
        /*EntityRenderersEvent.RegisterRenderers.BUS.addListener(ForgeClientSetup::onRegisterEntityRenderers);
        *///?}
        // Pathfinder Suit keys (Suit Panel, Suit Brake), polled in the client tick below.
        //? if >=1.21.9 {
        net.minecraftforge.client.event.RegisterKeyMappingsEvent.BUS.addListener(ForgeClientSetup::onRegisterKeys);
        //?} else {
        /*net.minecraftforge.client.event.RegisterKeyMappingsEvent.getBus(modBusGroup).addListener(ForgeClientSetup::onRegisterKeys);
        *///?}
        //? if >=26.1 {
        ModelEvent.BakeFluidModels.BUS.addListener(ForgeClientSetup::onBakeFluidModels);
        //?}
        //? if >=1.20.5 {
        AddGuiOverlayLayersEvent.BUS.addListener(ForgeClientSetup::onAddGuiLayers);
        //?} else {
        /*modBusGroup.addListener(ForgeClientSetup::onAddGuiLayers);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ForgeClientSetup::onRenderGuiOverlay);
        *///?}
        //? if <26.4 {
        /*net.minecraftforge.client.event.RegisterParticleProvidersEvent.BUS.addListener(event ->
                za.co.neroland.nerospace.client.particle.ClientParticles.registerAll((type, factory) ->
                        event.registerSpriteSet(type, factory::apply)));
        *///?}
        // Planet sky profiles (client resources, reload with F3+T). Forge has no sky hook yet: data-only sky, but the
        // profile drives the world fog (below).
        net.minecraftforge.client.event.RegisterClientReloadListenersEvent.BUS.addListener(event ->
                event.registerReloadListener(za.co.neroland.nerospace.client.sky.SkyProfiles.INSTANCE));
        //? if >=1.20.4 {
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
        //?} else {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
        *///?}
            MeteorTrackerHud.tick();
            ClientOxygenVisuals.tick();
            GalleryCaptureHarness.tick();
            za.co.neroland.nerospace.client.WeatherAmbience.tick();
            za.co.neroland.nerospace.client.ThickAtmosphereClient.tick();
            za.co.neroland.nerospace.client.LegacyGravityClient.tick();
            za.co.neroland.nerospace.client.SuitClient.tick();
        });
        // World fog follows the planet sky profile (phase, position, weather, eclipse) on every Forge line; the
        // dimension's fog attribute stays the floor when the hook returns no colour.
        net.minecraftforge.client.event.ViewportEvent.ComputeFogColor.BUS.addListener(event -> {
            //? if >=1.21.9 {
            int rgb = za.co.neroland.nerospace.client.sky.PlanetSkyRenderer.fogRgb(event.getCamera(),
                    event.getPartialTick());
            //?} else {
            /*// Before Forge 58 (1.21.9) the fog event reports the partial tick as a double.
            int rgb = za.co.neroland.nerospace.client.sky.PlanetSkyRenderer.fogRgb(event.getCamera(),
                    (float) event.getPartialTick());
            *///?}
            if (rgb >= 0) {
                event.setRed(((rgb >> 16) & 0xFF) / 255.0F);
                event.setGreen(((rgb >> 8) & 0xFF) / 255.0F);
                event.setBlue((rgb & 0xFF) / 255.0F);
            }
        });
        // Client-side /nsgallery capture command tree (drives the local camera; separate dispatcher
        // from the server-side /nerospace gallery builder — a shared "nerospace" root would shadow it).
        RegisterClientCommandsEvent.BUS.addListener(event ->
                GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
    }

    private static void onRegisterKeys(net.minecraftforge.client.event.RegisterKeyMappingsEvent event) {
        for (net.minecraft.client.KeyMapping key : za.co.neroland.nerospace.client.SuitKeys.all()) {
            event.register(key);
        }
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(ForgeClientSetup::registerScreens);
        //? if >=26.4 {
        event.enqueueWork(ForgeClientSetup::registerRenderers);
        //?}
        //? if <1.21.6 {
        /*// Methane's sprites are part-transparent: before 1.21.6 a fluid draws on the solid layer unless told.
        event.enqueueWork(() -> {
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(ModFluids.METHANE.get(),
                    net.minecraft.client.renderer.RenderType.translucent());
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(ModFluids.METHANE_FLOWING.get(),
                    net.minecraft.client.renderer.RenderType.translucent());
        });
        *///?}
    }

    //? if >=1.20.5 {
    private static void onAddGuiLayers(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().add(
                Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "oxygen_hud"),
                (g, delta) -> OxygenHud.render(g));
    }

    //?} else {
    /*private static void onAddGuiLayers(net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("oxygen_hud", (gui, graphics, tick, width, height) -> OxygenHud.render(graphics));
    }

    private static void onRenderGuiOverlay(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.AIR_LEVEL.id())) {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player != null && za.co.neroland.nerospace.world.OxygenFieldEvents.isFieldDimension(mc.player.level().dimension())) {
                event.setCanceled(true);
            }
        }
    }
    *///?}

    //? if >=26.4 {
    private static void registerRenderers() {
        ClientEntityRenderers.registerAll(new ClientEntityRenderers.Sink() {
            @Override
            public <E extends Entity> void register(EntityType<? extends E> type, EntityRendererProvider<E> provider) {
                registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
            }
        });
        ClientBlockEntityRenderers.registerAll(new ClientBlockEntityRenderers.Sink() {
            @Override
            public <T extends BlockEntity, S extends BlockEntityRenderState> void register(
                    BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
                registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
            }
        });
    }

    private static void registerParticles() {
        za.co.neroland.nerospace.client.particle.ClientParticles.registerAll(ForgeClientSetup::registerParticle);
    }

    // A sprite-backed particle provider must also get its sprite set into ParticleResources (refilled on every
    // resource reload). Vanilla's private register(registry, type, SpriteParticleRegistration) does both, and Forge
    // has no public route to it on 26.4, so it is called by name with the registry opened briefly.
    private static void registerParticle(net.minecraft.core.particles.SimpleParticleType type,
            java.util.function.Function<net.minecraft.client.particle.SpriteSet, net.minecraft.client.particle
                    .ParticleProvider<net.minecraft.core.particles.SimpleParticleType>> factory) {
        net.minecraft.client.particle.ParticleResources.SpriteParticleRegistration<
                net.minecraft.core.particles.SimpleParticleType> registration = factory::apply;
        @SuppressWarnings("unchecked")
        net.minecraft.core.MappedRegistry<net.minecraft.client.particle.ParticleProvider<?>> mapped =
                (net.minecraft.core.MappedRegistry<net.minecraft.client.particle.ParticleProvider<?>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.PARTICLE_PROVIDER;
        synchronized (mapped) {
            mapped.unfreeze();
            try {
                java.lang.reflect.Method register = net.minecraft.client.particle.ParticleResources.class
                        .getDeclaredMethod("register", net.minecraft.core.WritableRegistry.class,
                                net.minecraft.core.particles.ParticleType.class,
                                net.minecraft.client.particle.ParticleResources.SpriteParticleRegistration.class);
                register.setAccessible(true);
                register.invoke(null, mapped, type, registration);
            } catch (ReflectiveOperationException | RuntimeException e) {
                NerospaceCommon.LOGGER.warn("Could not register a Nerospace particle provider", e);
            } finally {
                mapped.freeze();
            }
        }
    }

    // 26.4 keeps screens/renderers in client registries. Forge 26.4 freezes them before mods load and fires no
    // register event for them, so each registry is opened just long enough to add this mod's entries.
    @SuppressWarnings("unchecked")
    private static <T> void registerClient(net.minecraft.core.Registry<T> registry,
            net.minecraft.resources.Identifier id, T value) {
        net.minecraft.core.MappedRegistry<T> mapped = (net.minecraft.core.MappedRegistry<T>) registry;
        synchronized (mapped) {
            mapped.unfreeze();
            try {
                net.minecraft.core.Registry.register(mapped, id, value);
            } finally {
                mapped.freeze();
            }
        }
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void screen(net.minecraft.world.inventory.MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> ctor) {
        registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), ctor);
    }
    //?} else {
    /*private static void onRegisterEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        ClientEntityRenderers.registerAll(new ClientEntityRenderers.Sink() {
            @Override
            public <E extends Entity> void register(EntityType<? extends E> type, EntityRendererProvider<E> provider) {
                event.registerEntityRenderer(type, provider);
            }
        });
        ClientBlockEntityRenderers.registerAll(new ClientBlockEntityRenderers.Sink() {
            @Override
            //? if >=1.21.9 {
            public <T extends BlockEntity, S extends BlockEntityRenderState> void register(
                    BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
            //?} else {
            /^public <T extends BlockEntity> void register(BlockEntityType<? extends T> type,
                    BlockEntityRendererProvider<T> provider) {
            ^///?}
                event.registerBlockEntityRenderer(type, provider);
            }
        });
    }

    *///?}

    private static void registerScreens() {
        //? if >=26.4 {
        screen(ModMenuTypes.COMBUSTION_GENERATOR.get(), CombustionGeneratorScreen::new);
        screen(ModMenuTypes.OXYGEN_GENERATOR.get(), OxygenGeneratorScreen::new);
        screen(ModMenuTypes.NEROSIUM_GRINDER.get(), NerosiumGrinderScreen::new);
        screen(ModMenuTypes.PASSIVE_GENERATOR.get(), PassiveGeneratorScreen::new);
        screen(ModMenuTypes.PIPE_CONFIG.get(), PipeConfigScreen::new);
        screen(ModMenuTypes.ADVANCED_FILTER.get(), za.co.neroland.nerospace.client.AdvancedFilterScreen::new);
        screen(ModMenuTypes.ROCKET.get(), RocketScreen::new);
        screen(ModMenuTypes.FUEL_TANK.get(), FuelTankScreen::new);
        screen(ModMenuTypes.FUEL_REFINERY.get(), FuelRefineryScreen::new);
        screen(ModMenuTypes.QUARRY_CONTROLLER.get(), QuarryScreen::new);
        screen(ModMenuTypes.TUNNEL_BORE.get(), TunnelBoreScreen::new);
        screen(ModMenuTypes.TERRAFORMER.get(), TerraformerScreen::new);
        screen(ModMenuTypes.HYDRATION_MODULE.get(), HydrationModuleScreen::new);
        screen(ModMenuTypes.DRIFT_CATCHER.get(), za.co.neroland.nerospace.client.DriftCatcherScreen::new);
        screen(ModMenuTypes.GROUND_STATION.get(), za.co.neroland.nerospace.client.GroundStationScreen::new);
        screen(ModMenuTypes.SHIPYARD_FABRICATOR.get(), za.co.neroland.nerospace.client.ShipyardFabricatorScreen::new);
        screen(ModMenuTypes.FUEL_DEPOT.get(), za.co.neroland.nerospace.client.FuelDepotScreen::new);
        screen(ModMenuTypes.TERRAFORM_MONITOR.get(), TerraformMonitorScreen::new);
        screen(ModMenuTypes.STAR_GUIDE.get(), StarGuideScreen::new);
        screen(ModMenuTypes.LAUNCH_CONTROLLER.get(), za.co.neroland.nerospace.client.LaunchControllerScreen::new);
        screen(ModMenuTypes.STATION_CHARTER.get(), za.co.neroland.nerospace.client.StationCharterScreen::new);
        screen(ModMenuTypes.STATION_CONSOLE.get(), za.co.neroland.nerospace.client.StationConsoleScreen::new);
        screen(ModMenuTypes.CARGO_PAD.get(), za.co.neroland.nerospace.client.CargoPadScreen::new);
        screen(ModMenuTypes.SUIT_FABRICATOR.get(), za.co.neroland.nerospace.client.SuitFabricatorScreen::new);
        //?} else {
        /*MenuScreens.register(ModMenuTypes.COMBUSTION_GENERATOR.get(), CombustionGeneratorScreen::new);
        MenuScreens.register(ModMenuTypes.OXYGEN_GENERATOR.get(), OxygenGeneratorScreen::new);
        MenuScreens.register(ModMenuTypes.NEROSIUM_GRINDER.get(), NerosiumGrinderScreen::new);
        MenuScreens.register(ModMenuTypes.PASSIVE_GENERATOR.get(), PassiveGeneratorScreen::new);
        MenuScreens.register(ModMenuTypes.PIPE_CONFIG.get(), PipeConfigScreen::new);
        MenuScreens.register(ModMenuTypes.ADVANCED_FILTER.get(), za.co.neroland.nerospace.client.AdvancedFilterScreen::new);
        MenuScreens.register(ModMenuTypes.ROCKET.get(), RocketScreen::new);
        MenuScreens.register(ModMenuTypes.FUEL_TANK.get(), FuelTankScreen::new);
        MenuScreens.register(ModMenuTypes.FUEL_REFINERY.get(), FuelRefineryScreen::new);
        MenuScreens.register(ModMenuTypes.QUARRY_CONTROLLER.get(), QuarryScreen::new);
        MenuScreens.register(ModMenuTypes.TUNNEL_BORE.get(), TunnelBoreScreen::new);
        MenuScreens.register(ModMenuTypes.TERRAFORMER.get(), TerraformerScreen::new);
        MenuScreens.register(ModMenuTypes.HYDRATION_MODULE.get(), HydrationModuleScreen::new);
        MenuScreens.register(ModMenuTypes.DRIFT_CATCHER.get(), za.co.neroland.nerospace.client.DriftCatcherScreen::new);
        MenuScreens.register(ModMenuTypes.GROUND_STATION.get(), za.co.neroland.nerospace.client.GroundStationScreen::new);
        MenuScreens.register(ModMenuTypes.SHIPYARD_FABRICATOR.get(), za.co.neroland.nerospace.client.ShipyardFabricatorScreen::new);
        MenuScreens.register(ModMenuTypes.FUEL_DEPOT.get(), za.co.neroland.nerospace.client.FuelDepotScreen::new);
        MenuScreens.register(ModMenuTypes.TERRAFORM_MONITOR.get(), TerraformMonitorScreen::new);
        MenuScreens.register(ModMenuTypes.STAR_GUIDE.get(), StarGuideScreen::new);
        MenuScreens.register(ModMenuTypes.LAUNCH_CONTROLLER.get(), za.co.neroland.nerospace.client.LaunchControllerScreen::new);
        MenuScreens.register(ModMenuTypes.STATION_CHARTER.get(), za.co.neroland.nerospace.client.StationCharterScreen::new);
        MenuScreens.register(ModMenuTypes.STATION_CONSOLE.get(), za.co.neroland.nerospace.client.StationConsoleScreen::new);
        MenuScreens.register(ModMenuTypes.CARGO_PAD.get(), za.co.neroland.nerospace.client.CargoPadScreen::new);
        MenuScreens.register(ModMenuTypes.SUIT_FABRICATOR.get(), za.co.neroland.nerospace.client.SuitFabricatorScreen::new);
        *///?}
    }

    //? if >=26.1 {
    private static void onBakeFluidModels(ModelEvent.BakeFluidModels event) {
        Material still = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_still"));
        Material flow = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_flow"));
        FluidModel model = new FluidModel.Unbaked(still, flow, still, BlockTintSources.constant(0xFFFFFFFF))
                .bake(event.materials(), () -> NerospaceCommon.MOD_ID + ":rocket_fuel");
        // MC-NEROSPACE-1C: when mod loading stopped before the fluids registered (another mod failed), Forge still
        // bakes models for its error screen. Skip unbound fluids so that screen shows the real cause.
        registerFluidModel(event, ModFluids.ROCKET_FUEL, model);
        registerFluidModel(event, ModFluids.ROCKET_FUEL_FLOWING, model);
        // 2.7.0: Titan's methane, its own still/flow sprites, untinted.
        Material methaneStill = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_still"));
        Material methaneFlow = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_flow"));
        FluidModel methane = new FluidModel.Unbaked(methaneStill, methaneFlow, methaneStill, BlockTintSources.constant(0xFFFFFFFF))
                .bake(event.materials(), () -> NerospaceCommon.MOD_ID + ":methane");
        registerFluidModel(event, ModFluids.METHANE, methane);
        registerFluidModel(event, ModFluids.METHANE_FLOWING, methane);
    }

    private static void registerFluidModel(ModelEvent.BakeFluidModels event,
            java.util.function.Supplier<? extends net.minecraft.world.level.material.Fluid> fluid, FluidModel model) {
        if (za.co.neroland.nerospace.registry.RegistrationProvider.isPresent(fluid)) {
            event.register(fluid.get(), model);
        }
    }
    //?}
}
