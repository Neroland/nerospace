package za.co.neroland.nerospace.pipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The machines of the other Nero mods offer their fluids on Neroland Core's capability only. A lookup that does not ask
 * it leaves a Universal Pipe blind to them, while they still push fluid into the pipe: until 2.25.4 a NeroAgriculture
 * Bioreactor emptied itself into pipes that never fed a Grow Bed. So every loader asks its own capability, then Core's,
 * then the standard one.
 */
class CoreFluidLookupScanTest {

    private static final String PACKAGE = "src/main/java/za/co/neroland/nerospace/platform";

    @Test
    @DisplayName("every loader's fluid lookup asks Core between its own capability and the standard one")
    void everyLookupAsksCore() throws IOException {
        Map<String, String> standard = new TreeMap<>(Map.of(
                "Fabric", "FluidStorage.SIDED.find(",
                "Forge", "ForgeCapabilities.FLUID_HANDLER,",
                "NeoForge", "Capabilities.Fluid.BLOCK.getCapability("));
        List<String> wrong = new ArrayList<>();
        for (Map.Entry<String, String> loader : standard.entrySet()) {
            Path file = repoRoot().resolve(loader.getKey().toLowerCase(java.util.Locale.ROOT)).resolve(PACKAGE)
                    .resolve(loader.getKey() + "FluidLookup.java");
            String src = Files.readString(file, StandardCharsets.UTF_8);
            int own = src.indexOf("return ", src.indexOf(" find("));
            int core = src.indexOf("nerolandcore.platform." + loader.getKey() + "FluidLookup.FLUID", own);
            if (own < 0 || core < 0 || src.indexOf(loader.getValue(), own) < core) {
                wrong.add(loader.getKey());
            }
        }
        assertEquals(List.of(), wrong, "fluid lookups that miss the other Nero mods' machines");
    }

    private static Path repoRoot() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (Path p = dir; p != null; p = p.getParent()) {
            if (Files.isDirectory(p.resolve("fabric").resolve(PACKAGE))) {
                return p;
            }
        }
        throw new IllegalStateException("repository root not found above " + dir);
    }
}
