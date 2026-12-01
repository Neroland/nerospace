package za.co.neroland.nerospace.mixin;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mixin refuses to load any class from a package a mixin config owns unless it is a mixin or that config's plugin
 * ("... is in a defined mixin package ... and cannot be referenced directly"), and the game then fails at
 * bootstrap. So every class under {@code mixin/} must be a mixin or a config plugin, and nothing outside it may
 * import from it, except accessor/invoker interface mixins, which Mixin applies and lets other code cast to.
 */
class MixinPackageHygieneTest {

    private static Path sourceRoot() {
        for (Path p = Path.of(System.getProperty("user.dir")).toAbsolutePath(); p != null; p = p.getParent()) {
            Path c = p.resolve("common/src/main/java/za/co/neroland/nerospace");
            if (Files.isDirectory(c)) {
                return c;
            }
        }
        throw new IllegalStateException("common source not found");
    }

    @Test
    @DisplayName("every class in a mixin package is a mixin or a mixin config plugin")
    void onlyMixinsAndPlugins() throws IOException {
        List<String> bad = new ArrayList<>();
        try (Stream<Path> files = Files.walk(sourceRoot().resolve("mixin"))) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String src = Files.readString(f);
                boolean mixin = src.contains("@Mixin(") || src.contains("@Mixin (");
                boolean plugin = src.contains("implements IMixinConfigPlugin");
                if (!mixin && !plugin) {
                    bad.add(f.getFileName().toString());
                }
            }
        }
        assertTrue(bad.isEmpty(), "move these helpers out of the mixin package: " + bad);
    }

    @Test
    @DisplayName("no code outside the mixin packages imports from them, except accessor interfaces")
    void nothingReachesIn() throws IOException {
        Path root = sourceRoot();
        Path mixins = root.resolve("mixin");
        // Accessor/invoker interface mixins are the one kind Mixin lets other code reference (cast to) directly.
        Set<String> accessors = new HashSet<>();
        try (Stream<Path> files = Files.walk(mixins)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String src = Files.readString(f);
                if (src.contains("public interface") && (src.contains("@Invoker(") || src.contains("@Accessor("))
                        && !src.contains("@Inject") && !src.contains("@Redirect") && !src.contains("@Overwrite")
                        && !src.contains("@Modify")) {
                    accessors.add(f.getFileName().toString().replace(".java", ""));
                }
            }
        }
        Pattern ref = Pattern.compile("\\bza\\.co\\.neroland\\.nerospace\\.mixin\\.([A-Z]\\w*)");
        List<String> bad = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java")
                    && !p.startsWith(mixins))::iterator) {
                Matcher m = ref.matcher(Files.readString(f));
                while (m.find()) {
                    if (!accessors.contains(m.group(1))) {
                        bad.add(root.relativize(f) + " -> " + m.group(1));
                    }
                }
            }
        }
        assertTrue(bad.isEmpty(), "these files reference a mixin-package class: " + bad);
    }
}
