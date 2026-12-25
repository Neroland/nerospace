package za.co.neroland.nerospace.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;

/**
 * The single dedicated Nerospace creative tab, registered cross-loader via {@link RegistrationProvider}
 * over the vanilla {@code CREATIVE_MODE_TAB} registry (the root mod's approach).
 *
 * <p>The earlier multiloader scattered items into the vanilla tabs through each loader's own injection
 * API ({@code BuildCreativeModeTabContentsEvent} on NeoForge, {@code CreativeModeTabEvents} on Fabric);
 * that never actually populated the tabs at runtime (the multiloader had only ever been build-verified).
 * A dedicated tab built via {@code CreativeModeTab.builder().displayItems(...)} is plain vanilla and so
 * works identically on both loaders, mirroring the root mod, and shows a proper "Nerospace" tab.</p>
 */
public final class ModCreativeTab {

    public static final RegistrationProvider<CreativeModeTab> TABS =
            RegistrationProvider.get(Registries.CREATIVE_MODE_TAB, NerospaceCommon.MOD_ID);

    // NOTE: vanilla CreativeModeTab.builder takes (Row, column) — the no-arg overload is NeoForge-only;
    // likewise withTabsBefore/After are NeoForge extensions, so neither is used here (common = raw vanilla).
    public static final RegistryEntry<CreativeModeTab> NEROSPACE = TABS.register("nerospace",
            key -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.nerospace"))
                    .icon(() -> icon(ModItems.NEROSIUM_INGOT))
                    .displayItems((params, output) -> {
                        ModItems.creativeContents().forEach(output::accept);
                        za.co.neroland.nerospace.suit.SuitItems.creative().forEach(output::accept);
                        ModItems.present(za.co.neroland.nerospace.rocket.DockingContent.DOCKING_RING_ITEM).forEach(output::accept);
                    })
                    .build());

    /**
     * The planets tab: every planet's natural blocks and drops, by planet in roster order (Luna, Mars, ...).
     * Machines stay in the main tab.
     */
    public static final RegistryEntry<CreativeModeTab> PLANETS = TABS.register("planets",
            key -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 1)
                    .title(Component.translatable("itemGroup.nerospace.planets"))
                    .icon(() -> icon(za.co.neroland.nerospace.world.planet.luna.LunaContent.REGOLITH_ITEM))
                    .displayItems((params, output) -> {
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.luna.LunaContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.mars.MarsContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.cindara.CindaraContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.glacira.GlaciraContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.greenxertz.GreenxertzContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.nyxara.NyxaraContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.station.StationContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.europa.EuropaContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.titan.TitanContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.solar.SolarContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.belt.BeltContent.creativeContents());
                        acceptPresent(output, za.co.neroland.nerospace.world.planet.belt.DerelictContent.creativeContents());
                    })
                    .build());

    /**
     * The tab icon, or an empty stack while the item is absent: a Forge client that joined a server without
     * Nerospace or Neroland Core loses those mods' items to the server's registry snapshot (MC-NEROSPACE-17).
     */
    private static ItemStack icon(java.util.function.Supplier<? extends net.minecraft.world.level.ItemLike> item) {
        return RegistrationProvider.isPresent(item) ? new ItemStack(item.get()) : ItemStack.EMPTY;
    }

    /** Adds the items that are present, in order (see {@link #icon}). */
    private static void acceptPresent(CreativeModeTab.Output output,
            java.util.List<? extends java.util.function.Supplier<? extends net.minecraft.world.level.ItemLike>> items) {
        for (java.util.function.Supplier<? extends net.minecraft.world.level.ItemLike> item : items) {
            if (RegistrationProvider.isPresent(item)) {
                output.accept(item.get());
            }
        }
    }

    private ModCreativeTab() {
    }

    public static void init() {
    }
}
