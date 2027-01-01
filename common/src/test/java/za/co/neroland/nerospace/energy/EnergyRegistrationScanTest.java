package za.co.neroland.nerospace.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A battery, a pipe or a machine finds a block's energy only through the loader's capability, and each loader lists its
 * blocks by hand. A block entity with an energy buffer that is missing from a list compiles, opens its screen and never
 * gets any power (the Suit Fabricator, the Suit Dock and the Solar Wing until 2.25.2). So every block entity that makes
 * an {@code EnergyBuffer} must be in all four lists: Fabric, NeoForge, NeoForge below 1.20.3, and Forge.
 */
class EnergyRegistrationScanTest {

    private static final String PACKAGE = "src/main/java/za/co/neroland/nerospace";

    @Test
    @DisplayName("every block entity with an energy buffer is registered on every loader")
    void everyEnergyBlockIsRegistered() throws IOException {
        Path root = repoRoot();
        List<String> sources = new ArrayList<>();
        List<String> energyBlocks = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root.resolve("common").resolve(PACKAGE))) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                String src = read(file);
                sources.add(src);
                String name = file.getFileName().toString().replace(".java", "");
                if (name.endsWith("BlockEntity") && src.contains("new EnergyBuffer(")) {
                    energyBlocks.add(name);
                }
            }
        }
        assertTrue(energyBlocks.size() >= 17, "the scan found only " + energyBlocks);

        String fabric = read(root.resolve("fabric").resolve(PACKAGE).resolve("fabric/NerospaceFabric.java"));
        String neoforge = read(root.resolve("neoforge").resolve(PACKAGE).resolve("neoforge/NeoForgeCapabilities.java"));
        String forge = read(root.resolve("forge").resolve(PACKAGE).resolve("forge/ForgeCapabilities.java"));

        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, String> block : fieldNames(sources, energyBlocks).entrySet()) {
            String type = "\\b" + block.getValue() + "\\.get\\(\\)";
            require(missing, fabric, "FabricEnergyLookup\\.ENERGY\\.registerForBlockEntity\\([^;]*" + type,
                    block.getKey() + " on Fabric");
            require(missing, neoforge, "registerBlockEntity\\(\\s*core,[^;]*" + type, block.getKey() + " on NeoForge");
            String branch = "instanceof (?:[a-z]+\\.)*" + block.getKey() + " \\w+\\) \\{\\s*energy = ";
            require(missing, neoforge, branch, block.getKey() + " on NeoForge below 1.20.3");
            require(missing, forge, branch, block.getKey() + " on Forge");
        }
        assertEquals(List.of(), missing, "blocks that no battery or pipe can power");
    }

    /** The pad has no block entity, so each loader needs its own way to reach the docked rocket (fixed in 2.25.5). */
    @Test
    @DisplayName("a launch pad passes energy to the docked rocket on every loader")
    void launchPadTakesEnergy() throws IOException {
        Path root = repoRoot();
        String fabric = read(root.resolve("fabric").resolve(PACKAGE).resolve("fabric/NerospaceFabric.java"));
        String neoforge = read(root.resolve("neoforge").resolve(PACKAGE).resolve("neoforge/NeoForgeCapabilities.java"));
        String oldNeoforge = read(root.resolve("neoforge").resolve(PACKAGE).resolve("platform/NeoForgeEnergyLookup.java"));
        String forge = read(root.resolve("forge").resolve(PACKAGE).resolve("platform/ForgeEnergyLookup.java"));

        List<String> missing = new ArrayList<>();
        String proxy = "[^;]*new RocketPadEnergyProxy\\([^;]*ROCKET_LAUNCH_PAD\\.get\\(\\)";
        require(missing, fabric, "FabricEnergyLookup\\.ENERGY\\.registerForBlocks\\(" + proxy, "Fabric");
        require(missing, neoforge, "registerBlock\\(\\s*core," + proxy, "NeoForge");
        String lookup = "ROCKET_LAUNCH_PAD\\.get\\(\\)\\)\\) \\{[^}]*new (?:[a-z]+\\.)*RocketPadEnergyProxy\\(";
        require(missing, oldNeoforge, lookup, "NeoForge below 1.20.3");
        require(missing, forge, lookup, "Forge");
        assertEquals(List.of(), missing, "loaders where a launch pad takes no energy");
    }

    /** Block entity class to the name of the field that holds its registered type. */
    private static Map<String, String> fieldNames(List<String> sources, List<String> classes) {
        Map<String, String> names = new TreeMap<>();
        for (String name : classes) {
            Pattern field = Pattern.compile("BlockEntityType<(?:[a-z]+\\.)*" + name + ">>\\s+([A-Z_]+)\\s*=");
            for (String src : sources) {
                Matcher matcher = field.matcher(src);
                if (matcher.find()) {
                    names.put(name, matcher.group(1));
                }
            }
            assertTrue(names.containsKey(name), "no registered type found for " + name);
        }
        return names;
    }

    private static void require(List<String> missing, String src, String regex, String what) {
        if (!Pattern.compile(regex).matcher(src).find()) {
            missing.add(what);
        }
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static Path repoRoot() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (Path p = dir; p != null; p = p.getParent()) {
            if (Files.isDirectory(p.resolve("common").resolve(PACKAGE))) {
                return p;
            }
        }
        throw new IllegalStateException("repository root not found above " + dir);
    }
}
