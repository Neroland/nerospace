import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, common/ source, Maven publishing, Neroland
// Core, Sentry JarJar, JEI/EMI, unit tests, neoforge.mods.toml tokens, the wiki bundle, runs, ecjCheck - is
// za.co.neroland.neoforge; this file holds what Nerospace does differently.
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x branch
// (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to the version it prints.
plugins {
    id("za.co.neroland.neoforge")
}

val node = nerolandNode
val mc = node.mc
fun rootProp(name: String): String = rootProject.property(name).toString()

// Oldest JEI this cell supports (optional-dependency floor in neoforge.mods.toml); falls back to the pin.
node.tokens["jei_version_range"] = "[${node.prop("jei_min_version_$mc") ?: node.prop("jei_version_$mc") ?: "0"},)"

// NeroEconomy - OPTIONAL. Its public API on the compile classpath only: never bundled, never required. Every reference
// lives in compat/neroeconomy, touched only after isModLoaded("neroeconomy"). The line it compiles against is this
// cell's, or the nearest line NeroEconomy publishes (neroeconomy_mc_<v>).
if (node.eval(">=26.1")) {
    val neroeconomyMc = node.prop("neroeconomy_mc_$mc") ?: mc
    dependencies {
        compileOnly("za.co.neroland.neroeconomy:neroeconomy-neoforge-$neroeconomyMc:${rootProp("neroeconomy_version")}")
    }
}

// compat/emi compiles only where an EMI API exists for this Minecraft line (the 26.x port or official EMI on
// 1.21.1). Elsewhere EMI itself does not exist, so the plugin is left out of the jar.
if (node.prop("emi_file_neoforge_$mc") == null && node.prop("emi_version_$mc") == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerospace/compat/emi/**")
}

// NeoForge before 20.4 has no [[mixins]] tables: the sky and shader configs go in the jar manifest with the common one.
if (node.eval("<1.20.4")) {
    tasks.named<ProcessResources>("generateModMetadata") {
        filesMatching(listOf("META-INF/neoforge.mods.toml", "META-INF/mods.toml")) {
            filter { line: String ->
                if (Regex("""\s*config\s*=\s*"nerospace-.*\.mixins\.json"\s*""").matches(line)) "" else line
            }
        }
    }
    tasks.named<Jar>("jar") {
        manifest.attributes(mapOf("MixinConfigs" to "nerospace-common.mixins.json,nerospace-sky.mixins.json,nerospace-shaders.mixins.json"))
    }
}

// Minecraft 1.20.2's registries refuse to be created before the game bootstrap, which these plain-JVM tests never
// run (1.20.3 and later allow it). The suites below build registry keys through the planet, dimension and tier tables;
// they run on every other NeoForge cell, which compiles the same source. The rest of the suite runs here too.
val legacyRegistrySuites = listOf(
        "za.co.neroland.nerospace.api.PlanetTraitsCompatTest",
        "za.co.neroland.nerospace.client.sky.SkyAssetsTest",
        "za.co.neroland.nerospace.client.ui.ClockDialTest",
        "za.co.neroland.nerospace.client.ui.DestinationListTest",
        "za.co.neroland.nerospace.client.ui.PlanetAccentsTest",
        "za.co.neroland.nerospace.client.ui.PlanetCardStateTest",
        "za.co.neroland.nerospace.client.ui.SolarSystemLayoutTest.oneNodePerDestination",
        "za.co.neroland.nerospace.command.GallerySkyStatesTest",
        "za.co.neroland.nerospace.config.ConfigSchemaCompatTest",
        "za.co.neroland.nerospace.data.Compliance21Test",
        "za.co.neroland.nerospace.data.NerospaceErasureConformanceTest",
        "za.co.neroland.nerospace.data.NerospacePrivacyExportTest",
        "za.co.neroland.nerospace.entity.AlienVillagerPlanetOrdinalTest",
        "za.co.neroland.nerospace.map.NerospaceMapAnswersTest",
        "za.co.neroland.nerospace.map.NerospaceMapLayersTest",
        "za.co.neroland.nerospace.map.StarChartTest",
        "za.co.neroland.nerospace.rocket.CrewRocketTest",
        "za.co.neroland.nerospace.rocket.DestinationGateSyncTest",
        "za.co.neroland.nerospace.rocket.DestinationSelectionTest",
        "za.co.neroland.nerospace.rocket.PadNodeMigrationTest",
        "za.co.neroland.nerospace.rocket.RocketTierDefaultsTest",
        "za.co.neroland.nerospace.rocket.StationPadRegistrationTest",
        "za.co.neroland.nerospace.route.RouteRegistryTest",
        "za.co.neroland.nerospace.village.AlienTradesTest",
        "za.co.neroland.nerospace.village.BrinekinTradesTest",
        "za.co.neroland.nerospace.village.HazebornTradesTest",
        "za.co.neroland.nerospace.world.planet.AtmosphereRulesTest",
        "za.co.neroland.nerospace.world.planet.ColdShelterRulesTest",
        "za.co.neroland.nerospace.world.planet.HazardModelTest",
        "za.co.neroland.nerospace.world.planet.OpenOceanRulesTest",
        "za.co.neroland.nerospace.world.planet.PlanetClockTest",
        "za.co.neroland.nerospace.world.planet.PlanetSleepRulesTest",
        "za.co.neroland.nerospace.world.planet.PlanetWeatherTest",
        "za.co.neroland.nerospace.world.planet.RadiationRulesTest",
        "za.co.neroland.nerospace.world.planet.SolarAverageTest",
        "za.co.neroland.nerospace.world.planet.TerraformFaunaTableTest",
        "za.co.neroland.nerospace.world.planet.TerraformTablesTest",
        "za.co.neroland.nerospace.world.planet.WeatherPickRulesTest",
        "za.co.neroland.nerospace.world.planet.europa.EuropaEclipseTest",
        "za.co.neroland.nerospace.world.planet.europa.EuropaTerraformTest",
        "za.co.neroland.nerospace.world.planet.glacira.GlaciraTerraformContinuationTest",
        "za.co.neroland.nerospace.world.planet.greenxertz.GreenxertzDimensionTypeTest",
        "za.co.neroland.nerospace.world.planet.titan.TitanWorldTest"
)

tasks.named<Test>("test") {
    systemProperty("nerospace.pluralDatapackDirectories", node.eval("<1.21"))
    systemProperty("nerospace.nbtItems", node.eval("<1.20.5"))
    if (mc == "1.20.2") {
        filter { legacyRegistrySuites.forEach { excludeTestsMatching(it) } }
    }
}
