import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import groovy.json.JsonOutput

// neoforge: full NeoForge userdev via ModDevGradle. Shares the common module's
// source directly (single copy -> no drift).
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x
// branch (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to
// the version it prints — mavenLocal() below resolves it.

plugins {
    id("net.neoforged.moddev")
    id("maven-publish")
}

val stonecutter = extensions.getByType<StonecutterBuildExtension>()
fun rootProp(name: String): String = rootProject.property(name).toString()
fun prop(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// MC version comes from the Stonecutter node (e.g. :neoforge:26.1.2), not a global property.
val mc: String = stonecutter.current.version
// Upper bound of this cell's Minecraft range: the next minor line (26.1.2 -> 26.2, 26.2 -> 26.3); 1.21.x
// lines are spelled out in gradle.properties (mc_ceiling_<v>). Without it a jar built for one line loads on
// the next and dies on a changed signature at runtime
// (Sentry MC-NEROLAND-CORE-2: a 26.2 jar on 26.3 hit NoSuchMethodError in ResourceManager.listResources).
val mcCeiling = prop("mc_ceiling_$mc") ?: mc.split('.').let { "${it[0]}.${it[1].toInt() + 1}" }
// Lowest Minecraft this jar accepts: the compiled version, or an older hotfix sibling (gradle.properties).
val mcFloor = prop("mc_floor_$mc") ?: mc
// Official EMI (dev.emi on the TerraformersMC maven) for lines the unofficial 26.x port does not cover.
val emiVersion = prop("emi_version_$mc")
val neoVersion = prop("neo_version_$mc")
val jeiVersion = prop("jei_version_$mc")
// Oldest JEI this cell supports (optional-dependency floor in neoforge.mods.toml); falls back to the pin.
val jeiMinVersion = prop("jei_min_version_$mc") ?: jeiVersion ?: "0"
val emiFile = prop("emi_file_neoforge_$mc")
val nerolandcoreVersion = prop("nerolandcore_version")
// NeroEconomy line this cell compiles against: itself, or the nearest line it publishes (neroeconomy_mc_<v>).
val neroeconomyMc = prop("neroeconomy_mc_$mc") ?: mc

// This node's projectDir is <loader>/versions/<v>; the authoritative loader source +
// templates live in the BRANCH root (neoforge/). Resolve branch-root paths via the parent.
val branchDir = project.parent!!.projectDir

// Distinct, descriptive jar name per cell (the node project is named after the MC version, so the
// default jar would be "<mc>-<version>.jar" and COLLIDE with the fabric cell of the same version).
base { archivesName = "nerospace-neoforge-$mc" }

// Publish this cell's jar to Maven Local (~/.m2) so sibling Nero mods (e.g. NeroTech's optional
// planet-trait interop against za.co.neroland.nerospace.api) can declare Nerospace a compileOnly
// dependency in dev: `za.co.neroland.nerospace:nerospace-neoforge-<mc>:<version>`. Dependency-free
// POM on purpose — mirrors ../neroland-core's publishing. `./gradlew publishToMavenLocal` installs
// all six cells; the GitHubPackages target serves CI/fresh clones like Core's.
publishing {
    publications {
        register<MavenPublication>("mod") {
            groupId = rootProp("mod_group_id")
            artifactId = "nerospace-neoforge-$mc"
            version = rootProp("mod_version")
            artifact(tasks.named("jar"))
        }
    }
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/Neroland/nerospace")
            credentials {
                username = providers.gradleProperty("gpr.user").orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
                password = providers.gradleProperty("gpr.key").orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
            }
        }
    }
}

repositories {
    mavenLocal() // resolves a self-built NeoForge 26.2 until the official jar drops
}

// Pull in the shared common source + resources.
sourceSets.main.get().java.srcDir(rootProject.extra["commonJava"]!!)
sourceSets.main.get().resources.srcDir(rootProject.extra["commonResources"]!!)

// Shared plain-JVM tests for the public API's pure model classes (bounds, codecs, atmosphere rules).
// `common` is source-only and is spliced into each loader node, so it cannot run tests itself — the
// NeoForge nodes own execution. These are model tests, not gameplay tests: no server is started.
sourceSets.test.get().java.srcDir("${rootProject.projectDir}/common/src/test/java")

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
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
        "za.co.neroland.nerospace.command.GallerySkyStatesTest",
        "za.co.neroland.nerospace.config.ConfigSchemaCompatTest",
        "za.co.neroland.nerospace.data.Compliance21Test",
        "za.co.neroland.nerospace.data.NerospaceErasureConformanceTest",
        "za.co.neroland.nerospace.data.NerospacePrivacyExportTest",
        "za.co.neroland.nerospace.entity.AlienVillagerPlanetOrdinalTest",
        "za.co.neroland.nerospace.map.NerospaceMapLayersTest",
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
    systemProperty("nerospace.pluralDatapackDirectories", stonecutter.eval(mc, "<1.21"))
    systemProperty("nerospace.nbtItems", stonecutter.eval(mc, "<1.20.5"))
    useJUnitPlatform()
    if (mc == "1.20.2") {
        filter { legacyRegistrySuites.forEach { excludeTestsMatching(it) } }
    }
}

dependencies {
    // Neroland Core — REQUIRED shared foundation (one energy network, progression gates, data erasure).
    // Compile + dev-runtime classpath; NOT jar-in-jar — Core ships as its own mod and loads BEFORE
    // Nerospace (see the mods.toml dependency). Resolved from mavenLocal() (nerolandcore-neoforge-<mc>).
    implementation("za.co.neroland.nerolandcore:nerolandcore-neoforge-$mc:$nerolandcoreVersion")

    // NeroEconomy — OPTIONAL. Its public API on the compile classpath only: never bundled, never required.
    // Every reference lives in compat/neroeconomy, touched only after isModLoaded("neroeconomy").
    if (stonecutter.eval(mc, ">=26.1")) {
        compileOnly("za.co.neroland.neroeconomy:neroeconomy-neoforge-$neroeconomyMc:${rootProp("neroeconomy_version")}")
    }

    // Sentry SDK embedded via NeoForge JarJar so players need no extra download (JarJar dedupes if
    // another mod also ships Sentry). Adds it to the compile classpath AND the mod jar.
    "jarJar"(implementation("io.sentry:sentry:8.64.0")!!)

    // JEI (optional recipe-viewer compat; the compat/jei plugin loads only when JEI is present). The API
    // is compile-time; the full NeoForge artifact is runtime-only (dev/test) so it is never published as a
    // hard dependency. Per-MC-version via jei_version_<mc> (BlameJared maven, inherited from the root).
    if (jeiVersion != null) {
        compileOnly("mezz.jei:jei-$mc-common-api:$jeiVersion")
        compileOnly("mezz.jei:jei-$mc-neoforge-api:$jeiVersion")
        runtimeOnly("mezz.jei:jei-$mc-neoforge:$jeiVersion")
    }

    // EMI (optional recipe-viewer compat; compat/emi loads only when EMI is present). EMI ships one jar per
    // loader with its API inside, so compile against the whole jar; it is never published as a dependency.
    // The dev client only loads it with -PwithEmi, so default runs keep the plain JEI setup. With both
    // installed, EMI's JEI bridge skips Nerospace's JEI pages because the native EMI plugin covers them.
    if (emiFile != null) {
        compileOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        if (project.hasProperty("withEmi")) {
            runtimeOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        }
    }
    if (emiVersion != null) {
        compileOnly("dev.emi:emi-neoforge:$emiVersion:api")
        if (project.hasProperty("withEmi")) {
            runtimeOnly("dev.emi:emi-neoforge:$emiVersion")
        }
    }
}

// compat/emi compiles only where an EMI API exists for this Minecraft line (the 26.x port or official EMI on
// 1.21.1). Elsewhere EMI itself does not exist, so the plugin is left out of the jar.
if (emiFile == null && emiVersion == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerospace/compat/emi/**")
}

// Expand neoforge.mods.toml from src/main/templates into a generated resources dir
// (same pattern as the repo-root build). The template is NOT under src/main/resources,
// so the IDE never copies a RAW (token-laden) mods.toml into bin/main;
// neoForge.ideSyncTask runs this on IDE sync so bin/main gets the EXPANDED manifest
// and Run & Debug works — values stay dynamic (from gradle.properties).
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val props = mapOf(
        "mod_id" to rootProp("mod_id"),
        "mod_version" to rootProp("mod_version"),
        "mod_name" to rootProp("mod_name"),
        "mod_authors" to rootProp("mod_authors"),
        "mod_license" to rootProp("mod_license"),
        "minecraft_version_range" to "[$mcFloor,$mcCeiling)",
        // Floor the required Core version at what we compile against so NeoForge refuses to
        // load Nerospace against a Core too old to have the APIs it references (e.g. the
        // sideconfig package added in Core 1.3.0) instead of crashing at registration.
        "nerolandcore_version_range" to "[$nerolandcoreVersion,2.0)",
        // JEI stays optional; only a JEI older than this is refused (MC-NEROSPACE-V).
        "jei_version_range" to "[$jeiMinVersion,)",
    )
    inputs.properties(props)
    expand(props)
    from("$branchDir/src/main/templates")
    if (stonecutter.eval(mc, "<1.20.5")) {
        filesMatching("META-INF/neoforge.mods.toml") {
            name = "mods.toml"
            // NeoForge before 20.4 reads `mandatory` rather than `type`, and no [[mixins]] tables: those cells
            // name the mixin configs in the jar manifest instead (below).
            if (stonecutter.eval(mc, "<1.20.4")) {
                filter { line: String ->
                    line.replace("type = \"required\"", "mandatory = true")
                            .replace("type = \"optional\"", "mandatory = false")
                }
                filter { line: String ->
                    if (Regex("""\s*\[\[mixins]]\s*""").matches(line) ||
                            Regex("""\s*config\s*=\s*"nerospace-.*\.mixins\.json"\s*""").matches(line)) "" else line
                }
            }
        }
    }
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main.get().resources.srcDir(generateModMetadata)

// Bundle the in-repo wiki/ pages as runtime classpath resources under assets/nerospace/wiki/ so the
// NeroLink `wiki` section (link.WikiLibrary) can serve them on the server. wiki/ stays the single
// source of truth; a generated index.json (slug + title per page) rides along, since classpath
// directory listing is unreliable across loaders. Wiki chrome (_Sidebar and other _* pages) is left out.
val generateWikiResources = tasks.register<Copy>("generateWikiResources") {
    val wikiSrcDir = file("${rootProject.projectDir}/wiki")
    inputs.dir(wikiSrcDir)
    from(wikiSrcDir) {
        include("*.md")
        exclude("_*.md")
        into("assets/nerospace/wiki")
    }
    into(layout.buildDirectory.dir("generated/sources/wiki"))
    doLast {
        val outDir = layout.buildDirectory.dir("generated/sources/wiki/assets/nerospace/wiki").get().asFile
        outDir.mkdirs()
        val entries = mutableListOf<Pair<String, String>>()
        (wikiSrcDir.listFiles() ?: emptyArray())
                .filter { it.isFile && it.name.endsWith(".md") && !it.name.startsWith("_") }
                .sortedBy { it.name }
                .forEach { f ->
                    val slug = f.name.substring(0, f.name.length - 3)
                    var title = slug.replace('-', ' ')
                    for (line in f.readLines(Charsets.UTF_8)) {
                        val t = line.trim()
                        if (t.startsWith("# ")) {
                            title = t.substring(2).trim()
                            break
                        }
                        if (t.isNotEmpty()) {
                            break
                        }
                    }
                    entries += slug to title
                }
        val sb = StringBuilder("{\n  \"pages\": [\n")
        entries.forEachIndexed { i, e ->
            sb.append("    {\"slug\": ").append(JsonOutput.toJson(e.first))
                    .append(", \"title\": ").append(JsonOutput.toJson(e.second)).append("}")
                    .append(if (i < entries.size - 1) "," else "").append("\n")
        }
        sb.append("  ]\n}\n")
        File(outDir, "index.json").writeText(sb.toString(), Charsets.UTF_8)
    }
}
sourceSets.main.get().resources.srcDir(generateWikiResources)

if (stonecutter.eval(mc, "<1.20.4")) {
    tasks.named<Jar>("jar") {
        manifest.attributes(mapOf("MixinConfigs" to "nerospace-common.mixins.json,nerospace-sky.mixins.json,nerospace-shaders.mixins.json"))
    }
}

// These NeoForge POMs (20.2, 20.3, 20.5) predate the ModDevGradle variants. The original userdev jar supplies
// the game patches and the original POM supplies dependencies for the compile and test classpaths.
if (mc in listOf("1.20.2", "1.20.3", "1.20.5")) {
    val legacyNeoVersion = neoVersion!!
    dependencies.components.withModule("net.neoforged:neoforge") {
        val details = this
        if (details.id.version == legacyNeoVersion) {
            details.withVariant("sources") {
                withDependencies { clear() }
            }
            details.addVariant("legacyModDevBundle") {
                withCapabilities { addCapability("net.neoforged", "neoforge-moddev-bundle", legacyNeoVersion) }
                withFiles { addFile("neoforge-$legacyNeoVersion-userdev.jar") }
            }
            listOf("compile", "runtime").forEach { pomVariant ->
                details.addVariant("legacyModDev-$pomVariant", pomVariant) {
                    withCapabilities {
                        removeCapability("net.neoforged", "neoforge")
                        addCapability("net.neoforged", "neoforge-dependencies", legacyNeoVersion)
                    }
                    withFiles { removeAllFiles() }
                }
            }
        }
    }
}

neoForge {
    // setVersion (NOT `version =`, which would set the Gradle project's version in Kotlin).
    setVersion(neoVersion)
    ideSyncTask(generateModMetadata)
    // The model tests touch BlockPos/Identifier/codecs, so the test source set needs the same
    // de-obfuscated Minecraft classes the main source set compiles against.
    addModdingDependenciesTo(sourceSets.test.get())

    val at = rootProject.file("common/src/main/resources/META-INF/accesstransformer.cfg")
    if (at.exists()) {
        accessTransformers.from(at.absolutePath)
    }

    runs {
        register("client") {
            client()
            gameDirectory.set(file("runs/client"))
        }
        register("server") {
            server()
            gameDirectory.set(file("runs/server"))
        }

        // Stop ModDevGradle from (re)generating absolute, machine-specific
        // "neoforge - Client/Server" entries into multiloader/.vscode/launch.json
        // on every Gradle/IDE sync. The committed relative configs
        // (${workspaceFolder} + preLaunchTask) are the source of truth.
        // Mirrors the root build's runs.configureEach { disableIdeRun() }.
        configureEach {
            disableIdeRun()
            // ModDevGradle run tasks IGNORE Gradle's `--debug-jvm` (unlike Fabric Loom), so VS Code
            // can't attach. Opt-in JDWP agent instead: the 'ML: Debug NeoForge ...' tasks pass
            // `-PnerospaceDebug`, which makes the game JVM suspend listening on :5005 so the matching
            // 'Debug: NeoForge ...' attach config can connect. No effect on normal runs/builds.
            if (project.hasProperty("nerospaceDebug")) {
                jvmArguments.add("-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:5005")
            }
        }
    }

    mods {
        register(rootProp("mod_id")) {
            sourceSet(sourceSets.main.get())
        }
    }
}

// ecjCheck: run the Eclipse compiler (the SAME analyzer VS Code's Java extension uses) over the shared
// common + neoforge main sources, with the repo-root tools/ecj.prefs mirroring the IDE's diagnostic
// settings. Surfaces Problems-panel diagnostics (null analysis, unused members, unnecessary
// suppressions, ...) from the command line / gradle MCP. Warnings are reported in the log; the task only
// FAILS on real errors. The NeoForge module is analysed because its compile classpath resolves the full
// vanilla + NeoForge API (common alone is raw vanilla and won't resolve loader-facing references), and
// its main sourceSet already includes the common sources (srcDir above). Mirrors the repo-root ecjCheck.
val ecj by configurations.creating
dependencies {
    ecj("org.eclipse.jdt:ecj:3.46.100")
}
tasks.register<JavaExec>("ecjCheck") {
    group = "verification"
    description = "Run the Eclipse (IDE) analyzer over common + neoforge main sources and report its diagnostics."
    notCompatibleWithConfigurationCache("assembles the analysis classpath at execution time")
    dependsOn(tasks.named("compileJava"))
    classpath = ecj
    mainClass = "org.eclipse.jdt.internal.compiler.batch.Main"
    val exec = this
    doFirst {
        val main = sourceSets.main.get()
        val analysisCp = (main.compileClasspath.files + main.output.files)
                .filter { it.exists() }
                .joinToString(File.pathSeparator)
        val srcDirs = main.java.srcDirs.filter { it.exists() }.map { it.absolutePath }
        exec.args = listOf(
                "--release", "${project.extra["javaRelease"]}",
                "-proc:none",
                "-d", "none",
                "-properties", rootProject.file("tools/ecj.prefs").absolutePath,
                // No '-warn:' override — tools/ecj.prefs is the single source of truth for severities.
                // A CLI -warn:+token forces a category ON regardless of the prefs `ignore`, so the
                // framework-interop nullness categories would re-appear. nullanalysis=enabled in the
                // prefs already turns annotation-based analysis on for the genuine categories.
                "-annotationpath", "CLASSPATH",
                "-classpath", analysisCp,
        ) + srcDirs
    }
}
