package za.co.neroland.nerospace.registry;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import net.minecraft.resources.Identifier;

/**
 * A Forge client that joined a server without Nerospace or Neroland Core loses those mods' items to the server's
 * registry snapshot, and the entries then throw from {@code get()} (MC-NEROSPACE-17 / -18). The presence check
 * must answer false instead of throwing, for Nerospace's own entries and for Core aliases alike.
 */
class RegistryPresenceTest {

    private static final Identifier ID = Identifier.fromNamespaceAndPath("nerolandcore", "nerosium_ore");

    private static za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry<String> core(
            Supplier<String> value) {
        return new za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry<>() {
            @Override
            public String get() {
                return value.get();
            }

            @Override
            public Identifier id() {
                return ID;
            }
        };
    }

    @Test
    void coreAliasIsAbsentWhenItsEntryThrows() {
        RegistrationProvider.RegistryEntry<String> alias = RegistrationProvider.alias(core(() -> {
            throw new NullPointerException("Registry Object not present: " + ID);
        }));
        assertFalse(alias.isPresent());
        assertFalse(RegistrationProvider.isPresent(alias));
    }

    @Test
    void coreAliasIsPresentWhenBound() {
        assertTrue(RegistrationProvider.alias(core(() -> "ore")).isPresent());
    }

    @Test
    void ownEntryAnswersThroughItsOwnCheckWithoutCallingGet() {
        RegistrationProvider.RegistryEntry<String> absent = new RegistrationProvider.RegistryEntry<>() {
            @Override
            public String get() {
                throw new AssertionError("get() must not be called on an absent entry");
            }

            @Override
            public Identifier id() {
                return ID;
            }

            @Override
            public boolean isPresent() {
                return false;
            }
        };
        assertFalse(RegistrationProvider.isPresent(absent));
    }

    @Test
    void plainSupplierIsAbsentWhenItThrowsOrIsNull() {
        assertFalse(RegistrationProvider.isPresent(() -> {
            throw new IllegalStateException("unbound");
        }));
        assertFalse(RegistrationProvider.isPresent(() -> null));
        assertTrue(RegistrationProvider.isPresent(() -> "value"));
    }
}
