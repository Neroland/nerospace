package za.co.neroland.nerospace.suit;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.registry.RegistrationProvider;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/** Registers the {@code nerospace:suit_upgrade} recipe serializer. */
public final class SuitRecipes {

    private static final RegistrationProvider<RecipeSerializer<?>> SERIALIZERS =
            RegistrationProvider.get(Registries.RECIPE_SERIALIZER, NerospaceCommon.MOD_ID);

    public static final RegistryEntry<RecipeSerializer<SuitUpgradeRecipe>> SUIT_UPGRADE =
            SERIALIZERS.register("suit_upgrade", key -> SuitUpgradeRecipe.newSerializer());

    private SuitRecipes() {
    }

    /** Loads the class so the provider registers on every loader. */
    public static void init() {
    }
}
