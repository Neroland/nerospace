import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import groovy.json.JsonOutput
import net.minecraftforge.gradle.ForgeGradleExtension
import net.minecraftforge.gradle.MinecraftExtensionForProject
import net.minecraftforge.gradle.SlimeLauncherOptions
import net.minecraftforge.jarjar.gradle.JarJarExtension
import net.minecraftforge.renamer.gradle.RenamerExtension
import java.util.concurrent.Callable

// forge: full MinecraftForge userdev via ForgeGradle 7. Shares the common module's
// source directly (single copy -> no drift).

plugins {
    id("net.minecraftforge.gradle")
    id("net.minecraftforge.jarjar")
    id("net.minecraftforge.renamer") apply false
    id("eclipse")
    id("maven-publish")
}

val stonecutter = extensions.getByType<StonecutterBuildExtension>()
val minecraft = extensions.getByType<MinecraftExtensionForProject>()
val fg = extensions.getByType<ForgeGradleExtension>()
fun rootProp(name: String): String = rootProject.property(name).toString()
fun prop(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// MC version comes from the Stonecutter node (e.g. :forge:26.1.2), not a global property.
val mc: String = stonecutter.current.version
val legacyForge = stonecutter.eval(mc, "<1.20.5")
if (legacyForge) {
    apply(plugin = "net.minecraftforge.renamer")
}
// Upper bound of this cell's Minecraft range: the next minor line (26.1.2 -> 26.2, 26.2 -> 26.3); 1.21.x
// lines are spelled out in gradle.properties (mc_ceiling_<v>). Without it a jar built for one line loads on
// the next and dies on a changed signature at runtime
// (Sentry MC-NEROLAND-CORE-2: a 26.2 jar on 26.3 hit NoSuchMethodError in ResourceManager.listResources).
val mcCeiling = prop("mc_ceiling_$mc") ?: mc.split('.').let { "${it[0]}.${it[1].toInt() + 1}" }
// Lowest Minecraft this jar accepts: the compiled version, or an older hotfix sibling (gradle.properties).
val mcFloor = prop("mc_floor_$mc") ?: mc
// Official EMI (dev.emi on the TerraformersMC maven) for lines the unofficial 26.x port does not cover.
val emiVersion = prop("emi_version_$mc")
val forgeVersion = prop("forge_version_$mc")
        ?: throw GradleException("Missing forge_version_$mc in gradle.properties")
val jeiVersion = prop("jei_version_$mc")
// Oldest JEI this cell supports (optional-dependency floor in mods.toml); falls back to the pin.
val jeiMinVersion = prop("jei_min_version_$mc") ?: jeiVersion ?: "0"
val emiFile = prop("emi_file_neoforge_$mc")
val nerolandcoreVersion = prop("nerolandcore_version")
// NeroEconomy line this cell compiles against: itself, or the nearest line it publishes (neroeconomy_mc_<v>).
val neroeconomyMc = prop("neroeconomy_mc_$mc") ?: mc

// This node's projectDir is <loader>/versions/<v>; the authoritative loader source +
// templates live in the BRANCH root (forge/). Resolve branch-root paths via the parent.
val branchDir = project.parent!!.projectDir
val forgeBuild = forgeVersion.split("-", limit = 2)[1]
val forgeMajor = forgeBuild.split('.')[0]

// Distinct, descriptive jar name per cell.
base { archivesName = "nerospace-forge-$mc" }

// Maven publishing for sibling-mod consumption (NeroTech's optional api interop) — mirrors
// ../neroland-core's publishing; see the neoforge module's block for the full rationale.
publishing {
    publications {
        register<MavenPublication>("mod") {
            groupId = rootProp("mod_group_id")
            artifactId = "nerospace-forge-$mc"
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

// Enable Forge's Jar-in-Jar task for embedded Sentry, mirroring Fabric include and NeoForge JarJar.
extensions.getByType<JarJarExtension>().register()
// Keep the JarJar metadata out of the plain jar. The plain jar is the Maven artifact other Nero mods
// compile and dev-run against, and it never carries the nested Sentry jar (only the jarJar "-all" jar,
// which is what players download, does). A plain jar with metadata but no nested jar makes Forge's
// JarJar selector abort every dev run that has it on the classpath ("io.sentry ... no jar was provided").
// The jarJar ("-all") jar is assembled from `jar`'s copy spec, so it loses the metadata too; add the
// generated metadata to it directly. The "-all" jar keeps the same contents as before.
tasks.named<Jar>("jar") {
    eachFile {
        if (relativePath.pathString.startsWith("META-INF/jarjar/")) {
            exclude()
        }
    }
    includeEmptyDirs = false
}
tasks.named<Jar>("jarJar") {
    // Resolved lazily: the plugin registers jarJarMetadata after this script configures jarJar.
    from(Callable { tasks.findByName("jarJarMetadata") ?: emptyList<Any>() }) {
        into("META-INF/jarjar")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }
}

// Pull in the shared common source + resources.
sourceSets.main.get().java.srcDir(rootProject.extra["commonJava"]!!)
sourceSets.main.get().resources.srcDir(rootProject.extra["commonResources"]!!)

// Forge 26's ModLauncher builds a JPMS layer from the dev runtime classpath. If classes and
// processed resources are separate entries, the mod's classes can be seen as module "main" while
// mods.toml names the resources entry "nerospace", producing split-package startup failures.
sourceSets.main.get().output.setResourcesDir(sourceSets.main.get().java.classesDirectory.get().asFile)

@Suppress("UNCHECKED_CAST")
val forgeRuns = minecraft.runs as NamedDomainObjectContainer<SlimeLauncherOptions>
forgeRuns.configureEach {
    workingDir.set(layout.projectDirectory.dir("runs/client"))
    systemProperty("eventbus.api.strictRuntimeChecks", "true")
    systemProperty("forge.enabledGameTestNamespaces", rootProp("mod_id"))

    if (project.hasProperty("nerospaceDebug")) {
        jvmArgs("-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:5005")
    }
}
forgeRuns.register("client")
forgeRuns.register("server") {
    workingDir.set(layout.projectDirectory.dir("runs/server"))
    args("--nogui")
}

repositories {
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
    mavenCentral()
    maven { name = "BlameJared"; url = uri("https://maven.blamejared.com/") }
    maven {
        name = "TerraformersMC"
        url = uri("https://maven.terraformersmc.com/releases/")
        content { includeGroup("dev.emi") }
    }
}

dependencies {
    implementation(minecraft.dependency("net.minecraftforge:forge:$forgeVersion"))
    if (legacyForge) {
        annotationProcessor("org.spongepowered:mixin:0.8.7:processor")
    }
    // EventBus 7's compile-time validator; Forge before 1.21.6 ships EventBus 6, which it cannot validate.
    if (stonecutter.eval(mc, ">=1.21.6")) {
        annotationProcessor("net.minecraftforge:eventbus-validator:7.0.6")
    }

    // Neroland Core — REQUIRED shared foundation (one energy network, progression gates, data erasure).
    // Compile + dev-runtime classpath; NOT jar-in-jar — Core ships as its own mod and loads BEFORE
    // Nerospace (see mods.toml dependency). Resolved from mavenLocal() (nerolandcore-forge-<mc>).
    implementation("za.co.neroland.nerolandcore:nerolandcore-forge-$mc:$nerolandcoreVersion")

    // NeroEconomy — OPTIONAL. Its public API on the compile classpath only: never bundled, never required.
    // Every reference lives in compat/neroeconomy, touched only after isModLoaded("neroeconomy").
    if (stonecutter.eval(mc, ">=26.1")) {
        compileOnly("za.co.neroland.neroeconomy:neroeconomy-forge-$neroeconomyMc:${findProperty("neroeconomy_version")}")
    }

    // Sentry: compile + dev runtime from this one library. Core's plain Maven jar carries no nested copy or
    // JarJar request (see the jar task above), so the dev run sees exactly one Sentry module.
    implementation("io.sentry:sentry:8.64.0")
    "jarJar"("io.sentry:sentry:8.64.0")

    // JEI common API only; Forge 26.x loader artifacts are not yet published on the pinned JEI lines.
    if (jeiVersion != null) {
        compileOnly("mezz.jei:jei-$mc-common-api:$jeiVersion")
    }

    // EMI: compile-only, so the shared compat/emi plugin compiles in the Forge cells. The port publishes no
    // Forge build, so this borrows the NeoForge jar for its loader-agnostic dev.emi.emi.api classes; the
    // plugin is never loaded on Forge.
    if (emiFile != null) {
        compileOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
    }
    if (emiVersion != null) {
        compileOnly("dev.emi:emi-neoforge:$emiVersion:api")
    }
}

// compat/emi compiles only where an EMI API exists for this Minecraft line (the 26.x port or official EMI on
// 1.21.1). Elsewhere EMI itself does not exist, so the plugin is left out of the jar.
if (emiFile == null && emiVersion == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerospace/compat/emi/**")
}

// Expand mods.toml from src/main/templates into generated resources.
if (legacyForge) {
    val renamer = extensions.getByType<RenamerExtension>()
    renamer.mappings.from(minecraft.dependency.toSrgFile)
    renamer.enableMixinRefmaps {
        config("nerospace-common.mixins.json")
        refMap.set("nerospace.refmap.json")
    }
    tasks.named<Jar>("jar") {
        manifest.attributes(mapOf("MixinConfigs" to "nerospace-common.mixins.json"))
    }
    val bundled = tasks.named<Jar>("jarJar") {
        archiveClassifier.set("dev-all")
    }
    renamer.classes("renameReleaseJar", bundled) {
        mappings(renamer.mixin.generatedMappings)
        archiveClassifier.set("all")
    }
    tasks.named("assemble") { dependsOn("renameReleaseJar") }
}

val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val props = mapOf(
        "mod_id" to rootProp("mod_id"),
        "mod_version" to rootProp("mod_version"),
        "mod_name" to rootProp("mod_name"),
        "mod_authors" to rootProp("mod_authors"),
        "mod_license" to rootProp("mod_license"),
        "forge_loader_version_range" to "[$forgeMajor,)",
        // Floor the forge dependency at the compiled build: Forge adds API inside a major (the HUD's
        // AddGuiOverlayLayersEvent is missing from early 52.x/54.x builds), so "any 54.x" let Forge 54.1.2
        // crash at mod construction (MC-NEROSPACE-11). loaderVersion (javafml) stays at the major.
        "forge_version_range" to "[$forgeBuild,)",
        "minecraft_version_range" to "[$mcFloor,$mcCeiling)",
        // Floor the required Core version at what we compile against so Forge refuses to
        // load Nerospace against a Core too old to have the APIs it references (e.g. the
        // sideconfig package added in Core 1.3.0) instead of crashing at registration.
        "nerolandcore_version_range" to "[$nerolandcoreVersion,2.0)",
        // JEI stays optional; only a JEI older than this is refused (MC-NEROSPACE-V).
        "jei_version_range" to "[$jeiMinVersion,)",
    )
    inputs.properties(props)
    expand(props)
    from("$branchDir/src/main/templates")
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

// Pre-create run directories so VS Code debug-terminal cwd exists before first launch.
val createForgeRunDirs = tasks.register("createForgeRunDirs") {
    description = "Pre-create Forge run directories so the IDE debug-terminal cwd exists before first launch."
    doLast {
        file("runs/client").mkdirs()
        file("runs/server").mkdirs()
    }
}
tasks.matching { it.name == "configureLaunch" }.configureEach { dependsOn(createForgeRunDirs) }

// ecjCheck: run the Eclipse compiler over common + forge main sources, with the same prefs as VS Code.
val ecj by configurations.creating
dependencies {
    ecj("org.eclipse.jdt:ecj:3.46.100")
}
tasks.register<JavaExec>("ecjCheck") {
    group = "verification"
    description = "Run the Eclipse (IDE) analyzer over common + forge main sources and report its diagnostics."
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
