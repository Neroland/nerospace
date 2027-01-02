import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.api.fabricapi.FabricApiExtension
import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). Everything shared - Loom (loom-remap on obfuscated lines), common/ source, Maven
// publishing, Neroland Core, Sentry, JEI/EMI, fabric.mod.json tokens, the wiki bundle, the access widener, runs,
// ecjCheck - is za.co.neroland.fabric; this file holds what Nerospace does differently, including the 26.4.1 gallery
// capture (client game tests).
plugins {
    id("za.co.neroland.fabric")
}

val node = nerolandNode
val mc = node.mc
val loom = extensions.getByType<LoomGradleExtensionAPI>()
fun rootProp(name: String): String = rootProject.property(name).toString()
val branchDir = project.parent!!.projectDir

// fabric.mod.json: JEI older than this cell's floor is refused ("breaks"); falls back to the pin.
node.tokens["jei_min_version"] = node.prop("jei_min_version_$mc") ?: node.prop("jei_version_$mc") ?: "0"

// NeroEconomy - OPTIONAL, compileOnly (never bundled or required); de-obfuscated 26.x lines only.
if (!node.obfuscated) {
    val neroeconomyMc = node.prop("neroeconomy_mc_$mc") ?: mc
    dependencies {
        compileOnly("za.co.neroland.neroeconomy:neroeconomy-fabric-$neroeconomyMc:${rootProp("neroeconomy_version")}")
    }
}

// compat/emi compiles only where an EMI API exists for this Minecraft line.
if (node.prop("emi_file_fabric_$mc") == null && node.prop("emi_version_$mc") == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerospace/compat/emi/**")
}

// 1.20, 1.20.2 and 1.20.3 have no Fabric data-attachment API: the legacy attachment mixins stand in for it.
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

// ------------------------------------------------------------------------------------------------------------
// Gallery capture (DEV ONLY, LOCAL ONLY, Fabric 26.4.1 cell only). A Fabric client gametest in its own `gametest`
// source set (fabric/src/gametest) opens the game, stages each gallery shot and writes 1920x1080 PNGs to art/gallery/.
//   ./gradlew :fabric:26.4.1:captureGallery        (see art/gallery/README.md)
// It opens a game window, so it is opt-in: nothing here is a dependency of build/check/assemble/publish, and the
// gametest source set is never packed into `jar`.
// ------------------------------------------------------------------------------------------------------------
if (mc == "26.4.1") {
    // (reach the Fabric API extension by name.)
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
        description = "Opens the game (Fabric 26.4.1) and captures the Nerospace gallery images into art/gallery/. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    // Nero Mods Demo walkthrough (DEV ONLY, LOCAL ONLY): the same client gametest run, with only
    // DemoWorldClientGameTest acting. It opens the singleplayer world list, uses Neroland Core's demo button and
    // picker, creates the demo world, rides every Nerospace travel pad and writes screenshots to build/demo-capture/.
    //   ./gradlew :fabric:26.4.1:captureDemo
    tasks.register("captureDemo") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1) and walks through the Nero Mods Demo with screenshots. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    // Satellite and shipyard screens, their gallery bay and the station modules (DEV ONLY, LOCAL ONLY), with only
    // ScreenCaptureClientGameTest acting. Writes screenshots to build/screen-capture/.
    //   ./gradlew :fabric:26.4.1:captureScreens
    tasks.register("captureScreens") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1) and captures the satellite and shipyard screens. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    // Freight by Cargo Rocket against real pads and goods, with Neroland Core's FreightConformance (DEV ONLY, LOCAL
    // ONLY); only FreightClientGameTest acts.
    //   ./gradlew :fabric:26.4.1:testFreight
    tasks.register("testFreight") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1) and checks freight by Cargo Rocket. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    // Every block that takes energy, next to a Creative Battery and behind a Universal Pipe (DEV ONLY, LOCAL ONLY); only
    // EnergyClientGameTest acts.
    //   ./gradlew :fabric:26.4.1:testEnergy
    tasks.register("testEnergy") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1) and checks that energy reaches the suit blocks. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    // The launch pads from 3x3 to 7x7 with their fuelling speeds, and the rocket console's two lists (DEV ONLY, LOCAL ONLY);
    // only LaunchPadClientGameTest acts. Writes screenshots to build/screen-capture/.
    //   ./gradlew :fabric:26.4.1:testLaunchPads
    tasks.register("testLaunchPads") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1) and checks the launch pads and the rocket console. Local only."
        dependsOn(prepareGalleryRun, "runClientGameTest")
    }
    val testLaunchPadsPath = "${project.path}:testLaunchPads"
    val testEnergyPath = "${project.path}:testEnergy"
    val testFreightPath = "${project.path}:testFreight"
    val captureScreensPath = "${project.path}:captureScreens"
    val captureDemoPath = "${project.path}:captureDemo"
    gradle.taskGraph.whenReady {
        if (hasTask(captureDemoPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("nerospace.gametest", "demo")
                systemProperty("nerospace.demo.outDir", rootProject.file("build/demo-capture").absolutePath)
            }
        }
        if (hasTask(testFreightPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("nerospace.gametest", "freight")
            }
        }
        if (hasTask(testEnergyPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("nerospace.gametest", "energy")
            }
        }
        if (hasTask(testLaunchPadsPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("nerospace.gametest", "pads")
                systemProperty("nerospace.demo.outDir", rootProject.file("build/screen-capture").absolutePath)
            }
        }
        if (hasTask(captureScreensPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("nerospace.gametest", "screens")
                systemProperty("nerospace.demo.outDir", rootProject.file("build/screen-capture").absolutePath)
            }
        }
    }
}
