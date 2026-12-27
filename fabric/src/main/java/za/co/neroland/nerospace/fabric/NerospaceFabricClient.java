package za.co.neroland.nerospace.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
//?}
//? if <26.4 {
/*import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
*///?}
//? if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
//?}
import net.minecraft.client.Minecraft;
//? if >=26.1 {
import net.minecraft.client.color.block.BlockTintSources;
//?}
import net.minecraft.client.gui.screens.MenuScreens;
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

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.world.OxygenFieldEvents;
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
import za.co.neroland.nerospace.registry.ModMenuTypes;

/** Fabric client entry point — screen + entity-renderer registration. */
public final class NerospaceFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        NerospaceCommon.LOGGER.info("[Nerospace] Fabric client bootstrap");
        FabricNetwork.registerClient();
        //? if >=26.4 {
        menuScreen(ModMenuTypes.COMBUSTION_GENERATOR.get(), CombustionGeneratorScreen::new);
        menuScreen(ModMenuTypes.OXYGEN_GENERATOR.get(), OxygenGeneratorScreen::new);
        menuScreen(ModMenuTypes.NEROSIUM_GRINDER.get(), NerosiumGrinderScreen::new);
        menuScreen(ModMenuTypes.PASSIVE_GENERATOR.get(), PassiveGeneratorScreen::new);
        menuScreen(ModMenuTypes.PIPE_CONFIG.get(), PipeConfigScreen::new);
        menuScreen(ModMenuTypes.ADVANCED_FILTER.get(), za.co.neroland.nerospace.client.AdvancedFilterScreen::new);
        menuScreen(ModMenuTypes.ROCKET.get(), RocketScreen::new);
        menuScreen(ModMenuTypes.FUEL_TANK.get(), FuelTankScreen::new);
        menuScreen(ModMenuTypes.FUEL_REFINERY.get(), FuelRefineryScreen::new);
        menuScreen(ModMenuTypes.QUARRY_CONTROLLER.get(), QuarryScreen::new);
        menuScreen(ModMenuTypes.TUNNEL_BORE.get(), TunnelBoreScreen::new);
        menuScreen(ModMenuTypes.TERRAFORMER.get(), TerraformerScreen::new);
        menuScreen(ModMenuTypes.HYDRATION_MODULE.get(), HydrationModuleScreen::new);
        menuScreen(ModMenuTypes.DRIFT_CATCHER.get(), za.co.neroland.nerospace.client.DriftCatcherScreen::new);
        menuScreen(ModMenuTypes.GROUND_STATION.get(), za.co.neroland.nerospace.client.GroundStationScreen::new);
        menuScreen(ModMenuTypes.SHIPYARD_FABRICATOR.get(), za.co.neroland.nerospace.client.ShipyardFabricatorScreen::new);
        menuScreen(ModMenuTypes.FUEL_DEPOT.get(), za.co.neroland.nerospace.client.FuelDepotScreen::new);
        menuScreen(ModMenuTypes.TERRAFORM_MONITOR.get(), TerraformMonitorScreen::new);
        menuScreen(ModMenuTypes.STAR_GUIDE.get(), StarGuideScreen::new);
        menuScreen(ModMenuTypes.LAUNCH_CONTROLLER.get(), za.co.neroland.nerospace.client.LaunchControllerScreen::new);
        menuScreen(ModMenuTypes.STATION_CHARTER.get(), za.co.neroland.nerospace.client.StationCharterScreen::new);
        menuScreen(ModMenuTypes.STATION_CONSOLE.get(), za.co.neroland.nerospace.client.StationConsoleScreen::new);
        menuScreen(ModMenuTypes.CARGO_PAD.get(), za.co.neroland.nerospace.client.CargoPadScreen::new);
        menuScreen(ModMenuTypes.SUIT_FABRICATOR.get(), za.co.neroland.nerospace.client.SuitFabricatorScreen::new);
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

        ClientEntityRenderers.registerAll(new ClientEntityRenderers.Sink() {
            @Override
            public <E extends Entity> void register(EntityType<? extends E> type, EntityRendererProvider<E> provider) {
                //? if >=26.4 {
                clientRegister(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                        net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER,
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
                //?} else {
                /*EntityRendererRegistry.register(type, provider);
                *///?}
            }
        });
        ClientBlockEntityRenderers.registerAll(new ClientBlockEntityRenderers.Sink() {
            @Override
            //? if >=1.21.9 {
            public <T extends BlockEntity, S extends BlockEntityRenderState> void register(
                    BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
            //?} else {
            /*public <T extends BlockEntity> void register(BlockEntityType<? extends T> type,
                    BlockEntityRendererProvider<T> provider) {
            *///?}
                //? if >=26.4 {
                clientRegister(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                        net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER,
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
                //?} else {
                /*BlockEntityRendererRegistry.register(type, provider);
                *///?}
            }
        });

        registerFluidRendering();
        //? if >=26.1 {
        za.co.neroland.nerospace.client.particle.ClientParticles.registerAll((type, factory) ->
                net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance()
                        .register(type, sprites -> factory.apply(sprites)));
        //?} else {
        /*za.co.neroland.nerospace.client.particle.ClientParticles.registerAll((type, factory) ->
                net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance()
                        .register(type, sprites -> factory.apply(sprites)));
        *///?}
        registerOxygenHud();
        // Pathfinder Suit keys (Suit Panel, Suit Brake), polled in the client tick below.
        for (net.minecraft.client.KeyMapping key : za.co.neroland.nerospace.client.SuitKeys.all()) {
            //? if >=26.1 {
            net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(key);
            //?} else {
            /*net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(key);
            *///?}
        }
        // Planet sky profiles (client resources, reload with F3+T). Fabric API has no sky hook on 26.x: data-only.
        //? if >=26.1 {
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
                .registerReloadListener(za.co.neroland.nerospace.client.sky.SkyProfiles.ID,
                        za.co.neroland.nerospace.client.sky.SkyProfiles.INSTANCE);
        //?} else {
        /*net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
                .registerReloadListener(new net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener() {
                    @Override
                    public Identifier getFabricId() {
                        return za.co.neroland.nerospace.client.sky.SkyProfiles.ID;
                    }

                    @Override
                    public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager manager) {
                        za.co.neroland.nerospace.client.sky.SkyProfiles.INSTANCE.onResourceManagerReload(manager);
                    }
                });
        *///?}

        // Meteor Tracker readout + oxygen-field visuals + the screenshot harness — counterpart to
        // NeoForge's ClientTickEvent.Post.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            MeteorTrackerHud.tick();
            ClientOxygenVisuals.tick();
            GalleryCaptureHarness.tick();
            za.co.neroland.nerospace.client.WeatherAmbience.tick();
            za.co.neroland.nerospace.client.ThickAtmosphereClient.tick();
            za.co.neroland.nerospace.client.LegacyGravityClient.tick();
            za.co.neroland.nerospace.client.SuitClient.tick();
        });
        // Client-side /nsgallery capture command tree (drives the local camera; separate dispatcher
        // from the server-side /nerospace gallery builder — a shared "nerospace" root would shadow it).
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                GalleryCaptureHarness.registerClientCommands(dispatcher));
    }

    //? if >=26.4 {
    // 26.4 keeps menu screens and entity / block-entity renderers in client registries; Fabric leaves them open
    // until mod initialisation ends.
    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void menuScreen(net.minecraft.world.inventory.MenuType<M> type, MenuScreens.ScreenConstructor<M, U> ctor) {
        clientRegister(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN,
                net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), ctor);
    }

    private static <R, V extends R> void clientRegister(net.minecraft.core.Registry<R> registry,
            net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<R>> registryKey, Identifier id,
            V value) {
        net.minecraft.core.Registry.register(registry, net.minecraft.resources.ResourceKey.create(registryKey, id),
                value);
    }

    //?}
    /**
     * Bespoke oxygen/hazard HUD gauge — Fabric counterpart to NeoForge's {@code RegisterGuiLayersEvent}
     * in {@code NeoForgeClientSetup}. Draws the shared {@link OxygenHud} on top of the vanilla HUD, and
     * suppresses the vanilla air-bubble element on airless dimensions so the gauge doesn't double up (the
     * server still mirrors oxygen onto the air supply — that mirror IS the client sync the gauge reads).
     */
    private static void registerOxygenHud() {
        //? if <1.21.6 {
        /*// Fabric API before 1.21.6 has no HUD element registry: the oxygen readout is drawn from the HUD callback
        // and vanilla's air bubbles cannot be hidden on airless worlds (cosmetic only).
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(
                (graphics, delta) -> OxygenHud.render(graphics));
        *///?} else {
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "oxygen_hud"),
                //? if >=26.4 {
                graphics -> OxygenHud.render(graphics));
                //?} else {
                /*(graphics, delta) -> OxygenHud.render(graphics));
                *///?}
        //? if >=26.4 {
        HudElementRegistry.replaceElement(VanillaHudElements.AIR_BAR, original -> graphics -> {
        //?} else {
        /*HudElementRegistry.replaceElement(VanillaHudElements.AIR_BAR, original -> (graphics, delta) -> {
        *///?}
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null
                    && OxygenFieldEvents.isFieldDimension(mc.player.level().dimension())) {
                return; // suppress vanilla air bubbles on airless dims
            }
            //? if >=26.4 {
            original.extractRenderState(graphics);
            //?} else {
            /*original.extractRenderState(graphics, delta);
            *///?}
        });
        //?}
    }

    /**
     * Rocket fuel renders as itself (amber still/flow) in the world instead of the missing-texture
     * checkerboard. Counterpart to NeoForge's {@code RegisterFluidModelsEvent} wiring in
     * {@code NeoForgeClientSetup}: same still/flow sprites, same constant (untinted) colour — here via
     * Fabric API's {@code FluidRenderingRegistry} + the vanilla {@code FluidModel.Unbaked} / vanilla
     * {@code BlockTintSources.constant(...)} (the Fabric-rendering-fluids-v1 module ships in fabric-api).
     */
    private static void registerFluidRendering() {
        //? if >=26.1 {
        Material still = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_still"));
        Material flow = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_flow"));
        FluidModel.Unbaked model = new FluidModel.Unbaked(still, flow, still, BlockTintSources.constant(0xFFFFFFFF));
        //? if >=26.4 {
        FluidRenderingRegistry.register(ModFluids.ROCKET_FUEL.get(), model);
        //?} else {
        /*FluidRenderingRegistry.register(ModFluids.ROCKET_FUEL.get(), ModFluids.ROCKET_FUEL_FLOWING.get(), model);
        *///?}
        // 2.7.0: Titan's methane, its own still/flow sprites, untinted.
        Material methaneStill = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_still"));
        Material methaneFlow = new Material(Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_flow"));
        //? if >=26.4 {
        FluidRenderingRegistry.register(ModFluids.METHANE.get(),
                new FluidModel.Unbaked(methaneStill, methaneFlow, methaneStill, BlockTintSources.constant(0xFFFFFFFF)));
        //?} else {
        /*FluidRenderingRegistry.register(ModFluids.METHANE.get(), ModFluids.METHANE_FLOWING.get(),
                new FluidModel.Unbaked(methaneStill, methaneFlow, methaneStill, BlockTintSources.constant(0xFFFFFFFF)));
        *///?}
        //?} else {
        /*// Before 26.1: Fabric API's FluidRenderHandlerRegistry with the same still/flow sprites, untinted.
        net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry.INSTANCE.register(
                ModFluids.ROCKET_FUEL.get(), ModFluids.ROCKET_FUEL_FLOWING.get(),
                new net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler(
                        Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_still"),
                        Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/rocket_fuel_flow")));
        net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry.INSTANCE.register(
                ModFluids.METHANE.get(), ModFluids.METHANE_FLOWING.get(),
                new net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler(
                        Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_still"),
                        Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "block/methane_flow")));
        *///?}
        //? if <1.21.6 {
        /*// Methane's sprites are part-transparent: before 1.21.6 a fluid draws on the solid layer unless told.
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putFluids(
                net.minecraft.client.renderer.RenderType.translucent(),
                ModFluids.METHANE.get(), ModFluids.METHANE_FLOWING.get());
        *///?}
    }
}
