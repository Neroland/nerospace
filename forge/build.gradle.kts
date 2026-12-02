import za.co.neroland.gradle.nerolandNode

// A MinecraftForge node (:forge:<mc>). Everything shared - ForgeGradle, JarJar, the legacy renamer, common/ source,
// Maven publishing, Neroland Core, Sentry, JEI/EMI, mods.toml tokens, the wiki bundle, runs, ecjCheck - is
// za.co.neroland.forge; this file holds what Nerospace does differently.
plugins {
    id("za.co.neroland.forge")
}

val node = nerolandNode
val mc = node.mc
fun rootProp(name: String): String = rootProject.property(name).toString()

// Oldest JEI this cell supports (optional-dependency floor in mods.toml); falls back to the pin.
node.tokens["jei_version_range"] = "[${node.prop("jei_min_version_$mc") ?: node.prop("jei_version_$mc") ?: "0"},)"

// NeroEconomy - OPTIONAL, compileOnly (never bundled or required); 26.x lines only.
if (node.eval(">=26.1")) {
    val neroeconomyMc = node.prop("neroeconomy_mc_$mc") ?: mc
    dependencies {
        compileOnly("za.co.neroland.neroeconomy:neroeconomy-forge-$neroeconomyMc:${rootProp("neroeconomy_version")}")
    }
}

// compat/emi compiles only where an EMI API exists for this Minecraft line.
if (node.prop("emi_file_neoforge_$mc") == null && node.prop("emi_version_$mc") == null) {
    sourceSets.main.get().java.exclude("za/co/neroland/nerospace/compat/emi/**")
}
