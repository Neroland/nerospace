package za.co.neroland.nerospace.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.config.ConfigSchema;
import za.co.neroland.nerolandcore.config.ConfigValue;

/**
 * The 24 1.x keys keep their names and defaults (an old nerospace.properties loads
 * unchanged), and every 2.0 key exists with its stated default and is server-authoritative.
 */
class ConfigSchemaCompatTest {

    private static Map<String, String> legacy() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("telemetryEnabled", "true");
        m.put("energyRateMultiplier", "1.0");
        m.put("oxygenDrainMultiplier", "1.0");
        m.put("oxygenCapacityMultiplier", "1.0");
        m.put("fuelCostMultiplier", "1.0");
        m.put("machineSpeedMultiplier", "1.0");
        m.put("gravityMultiplier", "1.0");
        m.put("quarryMaxSide", "64");
        m.put("quarryFrameDecayTicks", "600");
        m.put("alienRaidsEnabled", "true");
        m.put("terraformerForceLoadEnabled", "false");
        m.put("linkModuleEnabled", "true");
        m.put("welcomeMessageEnabled", "true");
        m.put("cargoPadSlots", "18");
        m.put("cargoFuelCapacity", "16000");
        m.put("cargoTravelTimeMultiplier", "1.0");
        m.put("cargoHoldRetrySeconds", "30");
        m.put("cargoHoldTimeoutMinutes", "30");
        m.put("cargoFlightRetentionDays", "7");
        m.put("cargoMaxFlightsPerOwner", "16");
        m.put("cargoMaxPads", "256");
        m.put("economyFirstVisitReward", "0");
        m.put("economyLaunchFee", "0");
        m.put("economyDockingFee", "0");
        return m;
    }

    private static Map<String, String> added() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("blocks.nyxStoneLightAbsorb", "true");
        m.put("blocks.methaneIceBreaksBlocks", "false");
        m.put("blocks.sporeMossCap", "48");
        m.put("blocks.shadowLichenCap", "32");
        m.put("blocks.regolithDriftCap", "16");
        m.put("blocks.ashLayerCap", "4");
        m.put("blocks.frostCrystalCap", "64");
        m.put("blocks.dawnbandCap", "256");
        m.put("blocks.gravityOverrideCap", "64");
        m.put("blocks.methaneChainCap", "4");
        m.put("weather.emberStrikeIntervalTicks", "100");
        m.put("weather.enabled", "true");
        m.put("weather.frequencyMultiplier", "1.0");
        m.put("weather.durationMultiplier", "1.0");
        m.put("weather.particleBudget", "1000");
        m.put("weather.greenxertz.enabled", "true");
        m.put("weather.mars.enabled", "true");
        m.put("weather.cindara.enabled", "true");
        m.put("weather.glacira.enabled", "true");
        m.put("weather.nyxara.enabled", "true");
        m.put("clock.enabled", "true");
        m.put("solar.clockDriven", "true");
        m.put("landing.podSearchRadius", "24");
        m.put("stations.maxMembers", "16");
        m.put("stations.maxModules", "10");
        m.put("nyxara.twilightBandWidth", "2048");
        m.put("suit.underwaterRebreather", "true");
        m.put("suit.statusMessages", "true");
        m.put("suit.legacyConversion", "true");
        m.put("suit.energyCapacityMultiplier", "1.0");
        m.put("suit.energyUseMultiplier", "1.0");
        m.put("suit.flight.enabled", "true");
        m.put("suit.flight.dimensionMode", "all");
        m.put("suit.flight.dimensionDenylist", "");
        m.put("suit.flight.maxSpeed", "0.6");
        m.put("suit.flight.combatLockTicks", "60");
        m.put("suit.flight.failsafeReservePercent", "3");
        m.put("suit.hover.maxBurstTicks", "60");
        m.put("suit.kineticShield.maxAbsorbPerHit", "4.0");
        m.put("suit.scanner.radius", "32");
        m.put("suit.scanner.cooldownTicks", "100");
        m.put("suit.solarSkinRate", "2");
        m.put("suit.fabricatorChargeRate", "2000");
        m.put("suit.dockChargeRate", "500");
        m.put("suit.allowEnchanting", "true");
        m.put("rockets.ascentHeight", "96");
        m.put("tunnelBoreMaxLength", "128");
        m.put("satellitesEnabled", "true");
        m.put("satelliteLifetimeDays", "14");
        m.put("satellitesPerPlayer", "4");
        m.put("surveyRadiusChunks", "8");
        m.put("surveyChunksPerSecond", "4");
        m.put("relayMaxPerTick", "2000");
        m.put("relayBaseLossPercent", "10");
        m.put("relayLossPercentPer100Blocks", "5");
        m.put("relayRange", "2000");
        m.put("watchWarningSeconds", "120");
        m.put("shipyardDiscountPercent", "25");
        m.put("fuelDepotCapacityMb", "64000");
        m.put("fuelDepotRefuelPerTick", "200");
        return m;
    }

    @Test
    @DisplayName("the 24 1.x keys keep names and defaults, and come first in the file")
    void legacyKeys() {
        ConfigSchema schema = NerospaceConfig.schema();
        Map<String, String> legacy = legacy();
        assertEquals(24, legacy.size());
        for (Map.Entry<String, String> e : legacy.entrySet()) {
            ConfigValue<?> v = schema.value(e.getKey());
            assertNotNull(v, "missing 1.x key " + e.getKey());
            assertEquals(e.getValue(), v.defaultAsString(), "default changed for " + e.getKey());
        }
        assertEquals(legacy.keySet().stream().toList(),
                schema.values().stream().map(ConfigValue::key).limit(24).toList());
    }

    @Test
    @DisplayName("every 2.0 key exists with its default and is server-authoritative")
    void addedKeys() {
        ConfigSchema schema = NerospaceConfig.schema();
        for (Map.Entry<String, String> e : added().entrySet()) {
            ConfigValue<?> v = schema.value(e.getKey());
            assertNotNull(v, "missing 2.0 key " + e.getKey());
            assertEquals(e.getValue(), v.defaultAsString(), "default for " + e.getKey());
            assertTrue(v.serverAuthoritative(), e.getKey() + " must be server-authoritative");
        }
    }

    @Test
    @DisplayName("the ambient particle, HUD and sky keys are client-side (never forced by a server)")
    void particleKeysAreClientSide() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("particles.enabled", "true");
        m.put("particles.dust.perPlayerPerTick", "0.6");
        m.put("particles.ash.perPlayerPerTick", "0.5");
        m.put("particles.spore.perPlayerPerTick", "0.4");
        m.put("particles.diamond_dust.perPlayerPerTick", "0.8");
        m.put("particles.ember.perPlayerPerTick", "0.2");
        m.put("particles.nebula_mote.perPlayerPerTick", "0.3");
        m.put("hud.clockDial", "true");
        m.put("hud.clockDialScale", "1");
        m.put("hud.weatherLine", "true");
        m.put("sky.aurora", "true");
        m.put("sky.shootingStars", "true");
        m.put("sky.quality", "full");
        m.put("sky.bodyStyle", "globe");
        m.put("shaders.dimensionCompat", "auto");
        m.put("shaders.drawPlanetSky", "true");
        m.put("particles.jet.perPlayerPerTick", "0.6");
        m.put("hud.suitEnergyBar", "true");
        m.put("hud.suitModuleIcons", "true");
        m.put("hud.suitScale", "1.0");
        m.put("suit.scanner.outline", "true");
        for (Map.Entry<String, String> e : m.entrySet()) {
            ConfigValue<?> v = NerospaceConfig.schema().value(e.getKey());
            assertNotNull(v, "missing key " + e.getKey());
            assertEquals(e.getValue(), v.defaultAsString(), "default for " + e.getKey());
            assertTrue(!v.serverAuthoritative(), e.getKey() + " must stay client-side");
        }
    }

    @Test
    @DisplayName("every planet with weather has its weather.<planet>.enabled key")
    void weatherKeysCoverPlanets() {
        for (za.co.neroland.nerospace.world.planet.PlanetDefinition p : za.co.neroland.nerospace.world.planet.Planets.ALL) {
            if (p.weather().hasWeather()) {
                assertNotNull(NerospaceConfig.schema().value(p.weatherConfigKey()), p.weatherConfigKey());
            }
        }
        // 2.4: one switch for both of Europa's events.
        assertNotNull(NerospaceConfig.schema().value("weather.europa.enabled"));
        assertEquals("weather.europa.enabled", za.co.neroland.nerospace.world.planet.Planets.EUROPA.weatherConfigKey());
    }
}
