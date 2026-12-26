package za.co.neroland.nerospace.neoforge;

import net.minecraft.client.Minecraft;
//? if >=26.1 {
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
import net.neoforged.bus.api.IEventBus;
//? if >=1.20.5 {
import net.neoforged.neoforge.client.event.ClientTickEvent;
//?}
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
//? if >=26.1 {
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
//?}
//? if >=1.20.5 <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
*///?}
//? if >=1.20.4 <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
*///?}
//? if >=1.20.5 <26.4 {
/*import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
*///?}
//? if >=26.1 {
import net.neoforged.neoforge.client.fluid.FluidTintSources;
//?}
//? if >=1.20.5 <26.4 {
/*import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
*///?}
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.client.ClientBlockEntityRenderers;
import za.co.neroland.nerospace.client.ClientEntityRenderers;
import za.co.neroland.nerospace.client.ClientOxygenVisuals;
import za.co.neroland.nerospace.client.GalleryCaptureHarness;
import za.co.neroland.nerospace.client.MeteorTrackerHud;
import za.co.neroland.nerospace.client.OxygenHud;
import za.co.neroland.nerospace.client.CombustionGeneratorScreen;
import za.co.neroland.nerospace.client.OxygenGeneratorScreen;
import za.co.neroland.nerospace.client.NerosiumGrinderScreen;
import za.co.neroland.nerospace.client.FuelRefineryScreen;
import za.co.neroland.nerospace.client.FuelTankScreen;
import za.co.neroland.nerospace.client.PassiveGeneratorScreen;
import za.co.neroland.nerospace.client.PipeConfigScreen;
import za.co.neroland.nerospace.client.HydrationModuleScreen;
import za.co.neroland.nerospace.client.QuarryScreen;
import za.co.neroland.nerospace.client.TunnelBoreScreen;
import za.co.neroland.nerospace.client.RocketScreen;
import za.co.neroland.nerospace.client.StarGuideScreen;
import za.co.neroland.nerospace.client.TerraformMonitorScreen;
import za.co.neroland.nerospace.client.TerraformerScreen;
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.registry.ModMenuTypes;
import za.co.neroland.nerospace.world.OxygenFieldEvents;

/** NeoForge client-only wiring (screen + fluid-model registration). Loaded only behind Dist.CLIENT. */
public final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    public static void init(IEventBus modEventBus) {
        //? if >=26.4 {
        // 26.4 keeps menu screens, entity and block-entity renderers and particle providers in client registries,
        // filled through RegisterEvent.
        modEventBus.addListener(NeoForgeClientSetup::onRegisterClientRegistries);
        //?} else if >=1.20.4 {
        /*modEventBus.addListener(NeoForgeClientSetup::onRegisterScreens);
        *///?} else {
        /*modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) ->
                event.enqueueWork(() -> onRegisterScreens(new LegacyScreens())));
        *///?}
        //? if >=26.1 {
        modEventBus.addListener(NeoForgeClientSetup::onRegisterFluidModels);
        //?} else if >=1.21 {
        /*modEventBus.addListener(NeoForgeClientSetup::onRegisterClientExtensions);
        *///?}
        //? if <26.4 {
        /*modEventBus.addListener(NeoForgeClientSetup::onRegisterEntityRenderers);
        *///?}
        //? if <1.21.6 {
        /*// Methane's sprites are part-transparent: before 1.21.6 a fluid draws on the solid layer unless told.
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(ModFluids.METHANE.get(),
                    net.minecraft.client.renderer.RenderType.translucent());
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(ModFluids.METHANE_FLOWING.get(),
                    net.minecraft.client.renderer.RenderType.translucent());
        }));
        *///?}
        modEventBus.addListener(NeoForgeClientSetup::onRegisterGuiLayers);
        // Pathfinder Suit keys (Suit Panel, Suit Brake), polled in the client tick below.
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) -> {
            for (net.minecraft.client.KeyMapping key : za.co.neroland.nerospace.client.SuitKeys.all()) {
                event.register(key);
            }
        });
        //? if <26.4 {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) ->
                za.co.neroland.nerospace.client.particle.ClientParticles.registerAll((type, factory) ->
                        event.registerSpriteSet(type, factory::apply)));
        *///?}
        // Planet sky: profile reload listener + (26.3) the custom skybox hook (not on 26.4 yet: vanilla sky there).
        NeoForgeSky.init(modEventBus);
        // Suppress the vanilla air-bubble row on airless dimensions (the bespoke gauge is the readout there).
        NeoForge.EVENT_BUS.addListener(NeoForgeClientSetup::onRenderGuiLayer);
        // Meteor Tracker readout + oxygen-field visuals + the screenshot harness — game-bus client tick
        // (counterpart to Fabric's END_CLIENT_TICK).
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ClientTickEvent event) -> {
            if (event.phase != net.neoforged.neoforge.event.TickEvent.Phase.END) {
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
        // World fog follows the planet sky profile (phase, position, weather, eclipse) on every NeoForge line; the
        // dimension's fog attribute stays the floor when the hook returns no colour.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor event) -> {
            int rgb = za.co.neroland.nerospace.client.sky.PlanetSkyRenderer.fogRgb(event.getCamera(),
                    (float) event.getPartialTick());
            if (rgb >= 0) {
                event.setRed(((rgb >> 16) & 0xFF) / 255.0F);
                event.setGreen(((rgb >> 8) & 0xFF) / 255.0F);
                event.setBlue((rgb & 0xFF) / 255.0F);
            }
        });
        // Client-side /nsgallery capture command tree (drives the local camera; separate dispatcher
        // from the server-side /nerospace gallery builder — a shared "nerospace" root would shadow it).
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
    }

    /** Register the bespoke oxygen/hazard HUD gauge on top of the vanilla HUD (shared draw in {@code common}). */
    //? if >=26.4 {
    // NeoForge renamed gui layers to hud layers during the 26.4 beta (RegisterHudLayersEvent, VanillaHudLayers).
    private static void onRegisterGuiLayers(net.neoforged.neoforge.client.event.RegisterHudLayersEvent event) {
        event.registerAboveAll(
                Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "oxygen_hud"),
                g -> OxygenHud.render(g));
    }

    // Hide the vanilla air-bubble row on airless Nerospace dimensions (see the 1.20.5-26.3 variant below).
    private static void onRenderGuiLayer(net.neoforged.neoforge.client.event.RenderHudLayerEvent.Pre event) {
        if (!event.getName().equals(net.neoforged.neoforge.client.gui.VanillaHudLayers.AIR_LEVEL)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null
                && OxygenFieldEvents.isFieldDimension(mc.player.level().dimension())) {
            event.setCanceled(true);
        }
    }

    //?} else if >=1.20.5 {
    /*private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(
                Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "oxygen_hud"),
                (g, delta) -> OxygenHud.render(g));
    }

    /^*
     * Hide the vanilla air-bubble row on airless Nerospace dimensions — the bespoke {@link OxygenHud} is
     * the oxygen readout there. The server still mirrors oxygen onto the air supply (that mirror IS the
     * client sync the gauge reads); it just no longer double-renders as bubbles.
     ^/
    private static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.AIR_LEVEL)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null
                && OxygenFieldEvents.isFieldDimension(mc.player.level().dimension())) {
            event.setCanceled(true);
        }
    }

    *///?} else {
    /*private static void onRegisterGuiLayers(net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("oxygen_hud", (gui, graphics, tick, width, height) -> OxygenHud.render(graphics));
    }

    private static void onRenderGuiLayer(net.neoforged.neoforge.client.event.RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay().id().equals(net.neoforged.neoforge.client.gui.overlay.VanillaGuiOverlay.AIR_LEVEL.id())) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && OxygenFieldEvents.isFieldDimension(mc.player.level().dimension())) {
                event.setCanceled(true);
            }
        }
    }
    *///?}

    //? if >=26.4 {
    private static void onRegisterClientRegistries(net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN,
                helper -> onRegisterScreens(new ScreenSink(helper)));
        event.register(net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER, helper ->
                ClientEntityRenderers.registerAll(new ClientEntityRenderers.Sink() {
                    @Override
                    public <E extends Entity> void register(EntityType<? extends E> type,
                            EntityRendererProvider<E> provider) {
                        helper.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type),
                                provider);
                    }
                }));
        event.register(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, helper ->
                ClientBlockEntityRenderers.registerAll(new ClientBlockEntityRenderers.Sink() {
                    @Override
                    public <T extends BlockEntity, S extends BlockEntityRenderState> void register(
                            BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
                        helper.register(
                                net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type),
                                provider);
                    }
                }));
        // Sprite-backed providers go through NeoForge's ParticleResources.instantiateSpriteParticleRegistration
        // (what DeferredClientRegister.ParticleProviders uses).
        event.register(net.minecraft.client.core.registries.ClientRegistries.PARTICLE_PROVIDER, helper ->
                za.co.neroland.nerospace.client.particle.ClientParticles.registerAll((type, factory) ->
                        helper.register(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.getKey(type),
                                net.minecraft.client.particle.ParticleResources.instantiateSpriteParticleRegistration(
                                        type, factory::apply))));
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

    //? if >=26.4 {
    // 26.4: the menu screen registry's RegisterEvent helper, shaped like RegisterMenuScreensEvent for the list below.
    private static final class ScreenSink {
        private final net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>> helper;

        ScreenSink(net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>> helper) {
            this.helper = helper;
        }

        <M extends net.minecraft.world.inventory.AbstractContainerMenu,
                U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
                void register(net.minecraft.world.inventory.MenuType<? extends M> type,
                        net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> factory) {
            this.helper.register(net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), factory);
        }
    }

    private static void onRegisterScreens(ScreenSink event) {
    //?} else if <1.20.4 {
    /*// NeoForge 20.2 / 20.3 have no RegisterMenuScreensEvent: screens go straight to MenuScreens during client setup.
    private static final class LegacyScreens {
        <M extends net.minecraft.world.inventory.AbstractContainerMenu,
                U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
                void register(net.minecraft.world.inventory.MenuType<? extends M> type,
                        net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> factory) {
            net.minecraft.client.gui.screens.MenuScreens.register(type, factory);
        }
    }

    private static void onRegisterScreens(LegacyScreens event) {
    *///?} else {
    /*private static void onRegisterScreens(RegisterMenuScreensEvent event) {
    *///?}
        event.register(ModMenuTypes.COMBUSTION_GENERATOR.get(), CombustionGeneratorScreen::new);
        event.register(ModMenuTypes.OXYGEN_GENERATOR.get(), OxygenGeneratorScreen::new);
        event.register(ModMenuTypes.NEROSIUM_GRINDER.get(), NerosiumGrinderScreen::new);
        event.register(ModMenuTypes.PASSIVE_GENERATOR.get(), PassiveGeneratorScreen::new);
        event.register(ModMenuTypes.PIPE_CONFIG.get(), PipeConfigScreen::new);
        event.register(ModMenuTypes.ADVANCED_FILTER.get(), za.co.neroland.nerospace.client.AdvancedFilterScreen::new);
        event.register(ModMenuTypes.ROCKET.get(), RocketScreen::new);
        event.register(ModMenuTypes.FUEL_TANK.get(), FuelTankScreen::new);
        event.register(ModMenuTypes.FUEL_REFINERY.get(), FuelRefineryScreen::new);
        event.register(ModMenuTypes.QUARRY_CONTROLLER.get(), QuarryScreen::new);
        event.register(ModMenuTypes.TUNNEL_BORE.get(), TunnelBoreScreen::new);
        event.register(ModMenuTypes.TERRAFORMER.get(), TerraformerScreen::new);
        event.register(ModMenuTypes.HYDRATION_MODULE.get(), HydrationModuleScreen::new);
        event.register(ModMenuTypes.DRIFT_CATCHER.get(), za.co.neroland.nerospace.client.DriftCatcherScreen::new);
        event.register(ModMenuTypes.GROUND_STATION.get(), za.co.neroland.nerospace.client.GroundStationScreen::new);
        event.register(ModMenuTypes.SHIPYARD_FABRICATOR.get(), za.co.neroland.nerospace.client.ShipyardFabricatorScreen::new);
        event.register(ModMenuTypes.FUEL_DEPOT.get(), za.co.neroland.nerospace.client.FuelDepotScreen::new);
        event.register(ModMenuTypes.TERRAFORM_MONITOR.get(), TerraformMonitorScreen::new);
        event.register(ModMenuTypes.STAR_GUIDE.get(), StarGuideScreen::new);
        event.register(ModMenuTypes.LAUNCH_CONTROLLER.get(), za.co.neroland.nerospace.client.LaunchControllerScreen::new);
        event.register(ModMenuTypes.STATION_CHARTER.get(), za.co.neroland.nerospace.client.StationCharterScreen::new);
        event.register(ModMenuTypes.STATION_CONSOLE.get(), za.co.neroland.nerospace.client.StationConsoleScreen::new);
        event.register(ModMenuTypes.CARGO_PAD.get(), za.co.neroland.nerospace.client.CargoPadScreen::new);
        event.register(ModMenuTypes.SUIT_FABRICATOR.get(), za.co.neroland.nerospace.client.SuitFabricatorScreen::new);
    }

    //? if >=26.1 {
    /** Rocket fuel renders as itself (amber still/flow) instead of the default missing art. */
    private static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        Material still = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_still"));
        Material flow = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_flow"));
        //? if >=26.4 {
        event.register(ModFluids.ROCKET_FUEL,
                new FluidModel.Unbaked(still, flow, still, FluidTintSources.constant(0xFFFFFFFF)));
        //?} else {
        /*event.register(
                new FluidModel.Unbaked(still, flow, still, FluidTintSources.constant(0xFFFFFFFF)),
                ModFluids.ROCKET_FUEL, ModFluids.ROCKET_FUEL_FLOWING);
        *///?}
        // 2.7.0: Titan's methane, its own still/flow sprites, untinted.
        Material methaneStill = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_still"));
        Material methaneFlow = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_flow"));
        //? if >=26.4 {
        event.register(ModFluids.METHANE,
                new FluidModel.Unbaked(methaneStill, methaneFlow, methaneStill, FluidTintSources.constant(0xFFFFFFFF)));
        //?} else {
        /*event.register(
                new FluidModel.Unbaked(methaneStill, methaneFlow, methaneStill, FluidTintSources.constant(0xFFFFFFFF)),
                ModFluids.METHANE, ModFluids.METHANE_FLOWING);
        *///?}
    }
    //?} else if >=1.21 {
    /*// Before 26.1: the same still/flow sprites through the fluid type's client extension.
    private static void onRegisterClientExtensions(
            net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        Identifier still = Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_still");
        Identifier flow = Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_flow");
        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override
            public Identifier getStillTexture() {
                return still;
            }

            @Override
            public Identifier getFlowingTexture() {
                return flow;
            }
        }, za.co.neroland.nerospace.platform.NeoForgeFluidFactory.ROCKET_FUEL_TYPE.get());
        Identifier methaneStill = Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_still");
        Identifier methaneFlow = Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_flow");
        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override
            public Identifier getStillTexture() {
                return methaneStill;
            }

            @Override
            public Identifier getFlowingTexture() {
                return methaneFlow;
            }
        }, za.co.neroland.nerospace.platform.NeoForgeFluidFactory.METHANE_TYPE.get());
    }
    *///?}
}
