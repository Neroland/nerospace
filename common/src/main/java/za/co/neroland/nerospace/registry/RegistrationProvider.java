package za.co.neroland.nerospace.registry;

import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import za.co.neroland.nerospace.platform.Services;

/**
 * Cross-loader registration seam (the MultiLoader-Template alternative to
 * Architectury's {@code DeferredRegister}, which has not ported to 26.x yet).
 *
 * <p>Common code obtains a provider for a vanilla registry and registers
 * factories that receive the entry's {@link ResourceKey} — so the value can set
 * its own id ({@code Properties.setId(key)}, mandatory since 1.21.2). Each loader
 * ships one {@link Factory} implementation, resolved via {@link Services}
 * ({@link java.util.ServiceLoader}):
 * <ul>
 *   <li>NeoForge wraps a {@code DeferredRegister} (attached to the mod bus);</li>
 *   <li>Fabric calls {@code Registry.register} eagerly.</li>
 * </ul>
 */
public interface RegistrationProvider<T> {

    static <T> RegistrationProvider<T> get(ResourceKey<? extends Registry<T>> registryKey, String modId) {
        return Factory.INSTANCE.create(registryKey, modId);
    }

    <I extends T> RegistryEntry<I> register(String name, Function<ResourceKey<T>, I> factory);

    /** A registered entry: a {@link Supplier} of the value plus its id. */
    interface RegistryEntry<R> extends Supplier<R> {
        @Override
        R get();

        Identifier id();

        /**
         * Whether {@link #get()} can currently return a value. Always true on Fabric (eager registration).
         * On Forge / NeoForge it is false before the register event has bound the entry and, on a Forge
         * client, after the registries were replaced by a server snapshot that does not contain it (joining
         * a server without Nerospace drops every client-only entry; MC-NEROSPACE-W). Per-tick client code
         * must check this instead of letting {@link #get()} throw.
         */
        default boolean isPresent() {
            return true;
        }
    }

    /**
     * A Nerospace-typed view of an entry another mod registered (the ores that moved to Neroland Core in 1.25.0), so
     * existing callers keep compiling. Registers nothing.
     */
    static <R> RegistryEntry<R> alias(za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry<? extends R> entry) {
        return new RegistryEntry<R>() {
            @Override
            public R get() {
                return entry.get();
            }

            @Override
            public Identifier id() {
                return entry.id();
            }

            @Override
            public boolean isPresent() {
                // Core's entry has no presence check; on a Forge client that joined a server without Neroland
                // Core the server's registry snapshot drops the id and get() throws (MC-NEROSPACE-17).
                return RegistrationProvider.isPresent(entry);
            }
        };
    }

    /**
     * Whether {@code entry.get()} can return a value right now, without throwing. A Nerospace
     * {@link RegistryEntry} answers through {@link RegistryEntry#isPresent()}; any other supplier (another mod's
     * entry) is asked once and counts as absent if it throws or returns null. Use it wherever an item is looked
     * up on a path that a server without Nerospace or Neroland Core can reach (ticks, creative tabs).
     */
    static boolean isPresent(Supplier<?> entry) {
        if (entry instanceof RegistryEntry<?> own) {
            return own.isPresent();
        }
        try {
            return entry.get() != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Loader-provided bridge to the platform registry. */
    interface Factory {
        Factory INSTANCE = Services.load(Factory.class);

        <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> registryKey, String modId);
    }
}
