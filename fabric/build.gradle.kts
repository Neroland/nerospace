import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import groovy.json.JsonOutput
import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.api.fabricapi.FabricApiExtension

// fabric: Fabric Loom. De-obfuscated 26.x: NO `mappings` line. Shares the common
// module's source directly (single copy -> no drift).

plugins {
    // Two Loom flavours from the same plugin jar: `fabric-loom` for de-obfuscated 26.x (no mappings, no
    // remap) and `fabric-loom-remap` for obfuscated 1.21.x (Mojang mappings + remapJar to intermediary).
    // Neither is applied here; the node picks one below from its Minecraft version.
    id("net.fabricmc.fabric-loom") apply false
    id("net.fabricmc.fabric-loom-remap") apply false
    id("eclipse")   // for eclipse.synchronizationTasks (VS Code / Buildship import hook)
    id("maven-publish")
}

val stonecutter = extensions.getByType<StonecutterBuildExtension>()
fun rootProp(name: String): String = rootProject.property(name).toString()
fun prop(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// MC version comes from the Stonecutter node (e.g. :fabric:26.1.2), not a global property.
val mc: String = stonecutter.current.version
// Minecraft before 26.1 ships obfuscated, so those cells need mappings and a remapped jar.
val obfuscated = mc.startsWith("1.")
apply(plugin = if (obfuscated) "net.fabricmc.fabric-loom-remap" else "net.fabricmc.fabric-loom")
// Loom is applied above (not in the plugins block), so it has no generated accessors: reach it by type.
val loom = extensions.getByType<LoomGradleExtensionAPI>()
// Upper bound of this cell's Minecraft range: the next minor line (26.1.2 -> 26.2, 26.2 -> 26.3); 1.21.x
// lines are spelled out in gradle.properties (mc_ceiling_<v>). Without it a jar built for one line loads on
// the next and dies on a changed signature at runtime
// (Sentry MC-NEROLAND-CORE-2: a 26.2 jar on 26.3 hit NoSuchMethodError in ResourceManager.listResources).
val mcCeiling = prop("mc_ceiling_$mc") ?: mc.split('.').let { "${it[0]}.${it[1].toInt() + 1}" }
// Lowest Minecraft this jar accepts: the compiled version, or an older hotfix sibling (gradle.properties).
val mcFloor = prop("mc_floor_$mc") ?: mc
// Official EMI (dev.emi on the TerraformersMC maven) for lines the unofficial 26.x port does not cover.
val emiVersion = prop("emi_version_$mc")
val fabricApi = prop("fabric_api_version_$mc")
val jeiVersion = prop("jei_version_$mc")
// Oldest JEI this cell supports (optional-dependency floor in fabric.mod.json `breaks`); falls back to the pin.
val jeiMinVersion = prop("jei_min_version_$mc") ?: jeiVersion ?: "0"
val emiFile = prop("emi_file_fabric_$mc")
val nerolandcoreVersion = prop("nerolandcore_version")
// NeroEconomy line this cell compiles against: itself, or the nearest line it publishes (neroeconomy_mc_<v>).
val neroeconomyMc = prop("neroeconomy_mc_$mc") ?: mc

// This node's projectDir is <loader>/versions/<v>; the authoritative loader source +
// resources live in the BRANCH root (fabric/). Resolve branch-root paths via the parent.
val branchDir = project.parent!!.projectDir

// Distinct, descriptive jar name per cell (the node project is named after the MC version, so the
// default jar would be "<mc>-<version>.jar" and COLLIDE with the neoforge cell of the same version).
base { archivesName = "nerospace-fabric-$mc" }

// Maven publishing for sibling-mod consumption (NeroTech's optional api interop) — mirrors
// ../neroland-core's publishing; see the neoforge module's block for the full rationale.
publishing {
    publications {
        register<MavenPublication>("mod") {
            groupId = rootProp("mod_group_id")
            artifactId = "nerospace-fabric-$mc"
            version = rootProp("mod_version")
            // 1.21.x consumers remap Nerospace with modCompileOnly/modImplementation, so they need the
            // intermediary jar.
            artifact(tasks.named(if (obfuscated) "remapJar" else "jar"))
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

// Pull in the shared common source + resources.
sourceSets.main.get().java.srcDir(rootProject.extra["commonJava"]!!)
sourceSets.main.get().resources.srcDir(rootProject.extra["commonResources"]!!)

dependencies {
    "minecraft"("com.mojang:minecraft:$mc")
    if (obfuscated) {
        // Obfuscated 1.21.x: Mojang's official names, remapped to intermediary on jar. Mod dependencies
        // (loader, Fabric API, Core) go through modImplementation so Loom remaps them; optional NeroEconomy is
        // remapped compile-only.
        "mappings"(loom.officialMojangMappings())
        "modImplementation"("net.fabricmc:fabric-loader:${rootProp("fabric_loader_version")}")
        if (fabricApi != null) {
            "modImplementation"("net.fabricmc.fabric-api:fabric-api:$fabricApi")
        }
        "modImplementation"("za.co.neroland.nerolandcore:nerolandcore-fabric-$mc:$nerolandcoreVersion")
    } else {
        // NOTE: no `mappings` — de-obfuscated 26.x needs none (Fabric Loom 1.17+).
        implementation("net.fabricmc:fabric-loader:${rootProp("fabric_loader_version")}")
        if (fabricApi != null) {
            implementation("net.fabricmc.fabric-api:fabric-api:$fabricApi")
        }

        // Neroland Core — REQUIRED shared foundation (one energy network, progression gates, data erasure).
        // Plain `implementation` (NOT `include`) — matching how fabric-api is declared here: this de-obf 26.x
        // Loom setup omits `mappings`, so there is no intermediary→named remap and Loom's `modImplementation`
        // configuration isn't available. Core's classes land on the compile+dev-runtime classpath and Fabric
        // Loader discovers it as a mod via its bundled fabric.mod.json. Resolved from mavenLocal(). Core loads
        // BEFORE Nerospace (see fabric.mod.json depends).
        implementation("za.co.neroland.nerolandcore:nerolandcore-fabric-$mc:$nerolandcoreVersion")

        // NeroEconomy — OPTIONAL. Its public API on the compile classpath only: never bundled, never required.
        // Every reference lives in compat/neroeconomy, touched only after isModLoaded("neroeconomy").
        compileOnly("za.co.neroland.neroeconomy:neroeconomy-fabric-$neroeconomyMc:${findProperty("neroeconomy_version")}")
    }

    // Sentry SDK (telemetry/NerospaceTelemetry): compile against it + embed it as a jar-in-jar so the
    // shipped Fabric jar carries it. Counterpart to the NeoForge JarJar bundling.
    implementation("io.sentry:sentry:8.64.0")
    "include"("io.sentry:sentry:8.64.0")

    // JEI (optional recipe-viewer compat). The shared compat/jei plugin lives in `common` and uses ONLY
    // the loader-agnostic JEI common API; on Fabric it compiles against the common + fabric APIs and loads
    // against the Fabric JEI mod at dev runtime. JEI is a soft dependency (compile-time API only; the mod
    // is runtime-only). Same per-MC version as NeoForge (jei_version_<mc>, BlameJared maven from the root).
    if (jeiVersion != null && obfuscated) {
        // 1.21.x: JEI's Fabric artifacts are intermediary-named, so they go through Loom's remap. JEI published
        // no Fabric build for 1.21.4, so that cell compiles against the (Mojang-named) common API only
        // (jei_fabric_<mc>=false in gradle.properties).
        if (findProperty("jei_fabric_$mc")?.toString() != "false") {
            "modCompileOnly"("mezz.jei:jei-$mc-common-api-intermediary:$jeiVersion")
            "modCompileOnly"("mezz.jei:jei-$mc-fabric-api:$jeiVersion")
            "modRuntimeOnly"("mezz.jei:jei-$mc-fabric:$jeiVersion")
        } else {
            compileOnly("mezz.jei:jei-$mc-common-api:$jeiVersion")
        }
    } else if (jeiVersion != null) {
        compileOnly("mezz.jei:jei-$mc-common-api:$jeiVersion")
        compileOnly("mezz.jei:jei-$mc-fabric-api:$jeiVersion")
        runtimeOnly("mezz.jei:jei-$mc-fabric:$jeiVersion")
    }

    // EMI (optional recipe-viewer compat). Same shape as NeoForge: compile against the Fabric EMI jar, load
    // it in the dev client only with -PwithEmi. EMI finds the plugin through the `emi` entrypoint in
    // fabric.mod.json.
    if (emiFile != null) {
        compileOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        if (project.hasProperty("withEmi")) {
            runtimeOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        }
    }
    if (emiVersion != null) {
        "modCompileOnly"("dev.emi:emi-fabric:$emiVersion:api")
        if (project.hasProperty("withEmi")) {
            "modRuntimeOnly"("dev.emi:emi-fabric:$emiVersion")
        }
    }
}

// compat/emi compiles only where an EMI API exists for this Minecraft line (the 26.x port or official EMI on
// 1.21.1). Elsewhere EMI itself does not exist, so the plugin is left out of the jar.
if (emiFile == null && emiVersion == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerospace/compat/emi/**")
}

// Expand fabric.mod.json from src/main/templates into a generated resources dir.
// The template is NOT under src/main/resources, so the IDE never copies a RAW
// (token-laden) fabric.mod.json into bin/main. eclipse.synchronizationTasks runs
// this on VS Code/Buildship import, so bin/main gets the EXPANDED manifest and
// Run & Debug works — while values stay dynamic (sourced from gradle.properties).
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val props = mapOf(
        "mod_id" to rootProp("mod_id"),
        "mod_version" to rootProp("mod_version"),
        "mod_name" to rootProp("mod_name"),
        "mod_authors" to rootProp("mod_authors"),
        "mod_license" to rootProp("mod_license"),
        "fabric_loader_version" to rootProp("fabric_loader_version"),
        "minecraft_version" to mcFloor,
        "minecraft_version_ceiling" to mcCeiling,
        "java_version" to (if (stonecutter.eval(mc, "<1.20.5")) 17 else 21),
        // Floor the required Core version at what we compile against so the loader refuses to
        // run Nerospace against a Core too old to have the APIs it references (e.g. the
        // sideconfig package added in Core 1.3.0) instead of crashing at registration.
        "nerolandcore_version" to nerolandcoreVersion,
        // JEI stays optional; only a JEI older than this is refused (MC-NEROSPACE-V).
        "jei_min_version" to jeiMinVersion,
    )
    inputs.properties(props)
    expand(props)
    from("$branchDir/src/main/templates")
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main.get().resources.srcDir(generateModMetadata)
eclipse.synchronizationTasks(generateModMetadata)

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
eclipse.synchronizationTasks(generateWikiResources)

// The access widener's namespace differs by era: 26.x is `official` (de-obfuscated), 1.21.x is `named`
// (Mojang mappings, remapped to intermediary in remapJar). Each 1.21.x line has its own file under
// src/main/accesswidener/, swapped into the jar under the name fabric.mod.json declares.
val awVersion = if (mc.startsWith("1.20.")) "1.20" else mc
if (mc in listOf("1.20", "1.20.2", "1.20.3")) {
    tasks.named<ProcessResources>("processResources") {
        filesMatching("nerospace.mixins.json") {
            filter { line: String ->
                line.replace("\"mixins\": []",
                        "\"mixins\": [\"LegacyPlayerAttachmentsMixin\", \"LegacyChunkAttachmentsMixin\", \"LegacyChunkSerializationMixin\"]")
            }
        }
    }
}
val awFile = if (obfuscated) file("$branchDir/src/main/accesswidener/$awVersion.accesswidener")
        else file("$branchDir/src/main/resources/nerospace.accesswidener")
if (obfuscated) {
    tasks.named<ProcessResources>("processResources") {
        exclude("nerospace.accesswidener")
        from(awFile) { rename { "nerospace.accesswidener" } }
    }
}

loom.apply {
    accessWidenerPath.set(awFile)

    runs {
        maybeCreate("client").apply {
            client()
            // Do NOT let Loom write Eclipse *.launch files — they embed absolute machine
            // paths. The committed .vscode/launch.json (relative ${workspaceFolder}) is the
            // single source of truth for run/debug.
            ideConfigGenerated(false)
            runDir("runs/client")
        }
        maybeCreate("server").apply {
            server()
            ideConfigGenerated(false)
            runDir("runs/server")
        }
    }
}

// Loom creates each run's `runDir` lazily on first launch, but VS Code opens the
// debug terminal in that cwd BEFORE the program starts — so a never-yet-run config
// fails with "Starting directory (cwd) ... does not exist". Pre-create the dirs so
// the cwd always exists. Wired into (a) the Fabric preLaunchTask `configureLaunch`
// (runs before each launch) and (b) eclipse.synchronizationTasks (fresh IDE import).
val createFabricRunDirs = tasks.register("createFabricRunDirs") {
    description = "Pre-create Loom run directories so the IDE debug-terminal cwd exists before first launch."
    doLast {
        file("runs/client").mkdirs()
        file("runs/server").mkdirs()
    }
}
eclipse.synchronizationTasks(createFabricRunDirs)
tasks.matching { it.name == "configureLaunch" }.configureEach { dependsOn(createFabricRunDirs) }

// ecjCheck: run the Eclipse compiler over common + fabric main sources, with the same prefs as VS Code.
val ecj by configurations.creating
dependencies {
    ecj("org.eclipse.jdt:ecj:3.46.100")
}
tasks.register<JavaExec>("ecjCheck") {
    group = "verification"
    description = "Run the Eclipse (IDE) analyzer over common + fabric main sources and report its diagnostics."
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

// ------------------------------------------------------------------------------------------------------------
// Gallery capture (DEV ONLY, LOCAL ONLY, Fabric 26.3 cell only). A Fabric client gametest in its own `gametest`
// source set (fabric/src/gametest) opens the game, stages each gallery shot and writes 1920x1080 PNGs to art/gallery/.
//   ./gradlew :fabric:26.3:captureGallery        (see art/gallery/README.md)
// It opens a game window, so it is opt-in: nothing here is a dependency of build/check/assemble/publish, and the
// gametest source set is never packed into `jar`.
// ------------------------------------------------------------------------------------------------------------
if (mc == "26.3") {
    // (`fabricApi` is the Fabric API version local above, so reach the extension by name.)
    (project.extensions.getByName("fabricApi") as FabricApiExtension).configureTests {
        createSourceSet.set(true)
        modId.set("nerospace_gallery")
        enableGameTests.set(false)
        enableClientGameTests.set(true)
        eula.set(true)
        clearRunDirectory.set(false) // never let Loom delete a run dir; this one is runs/gallery (ignored)
    }
    sourceSets.maybeCreate("gametest").apply {
        java.setSrcDirs(listOf("$branchDir/src/gametest/java"))
        resources.setSrcDirs(listOf("$branchDir/src/gametest/resources"))
    }
    val galleryRunDir = "runs/gallery"
    loom.runs.matching { it.name == "clientGameTest" }.configureEach {
        runDir(galleryRunDir)
        property("nerospace.gallery.outDir", rootProject.file("art/gallery").absolutePath)
    }
    // Capture runs must not report to Sentry: seed the run dir's mod configs with telemetry off.
    val prepareGalleryRun = tasks.register("prepareGalleryRun") {
        doLast {
            val cfgDir = file("$galleryRunDir/config")
            cfgDir.mkdirs()
            listOf("nerospace", "nerolandcore").forEach { id ->
                val f = File(cfgDir, "$id.properties")
                var text = if (f.exists()) f.readText(Charsets.UTF_8) else ""
                text = if (text.contains("telemetryEnabled="))
                    text.replace(Regex("""(?m)^telemetryEnabled=.*$"""), "telemetryEnabled=false")
                else
                    text + "telemetryEnabled=false\n"
                f.writeText(text, Charsets.UTF_8)
            }
        }
    }
    tasks.matching { it.name == "runClientGameTest" }.configureEach { dependsOn(prepareGalleryRun) }
    tasks.register("captureGallery") {
        group = "gallery"
        description = "Opens the game (Fabric 26.3) and captures the Nerospace gallery images into art/gallery/. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    // Nero Mods Demo walkthrough (DEV ONLY, LOCAL ONLY): the same client gametest run, with only
    // DemoWorldClientGameTest acting. It opens the singleplayer world list, uses Neroland Core's demo button and
    // picker, creates the demo world, rides every Nerospace travel pad and writes screenshots to build/demo-capture/.
    //   ./gradlew :fabric:26.3:captureDemo
    tasks.register("captureDemo") {
        group = "gallery"
        description = "Opens the game (Fabric 26.3) and walks through the Nero Mods Demo with screenshots. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    val captureDemoPath = "${project.path}:captureDemo"
    gradle.taskGraph.whenReady {
        if (hasTask(captureDemoPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("nerospace.gametest", "demo")
                systemProperty("nerospace.demo.outDir", rootProject.file("build/demo-capture").absolutePath)
            }
        }
    }
}
