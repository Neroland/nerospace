package za.co.neroland.nerospace.compat.jei;

import java.util.List;
import java.util.Locale;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.placement.IPlaceable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.gui.widgets.ITextWidget;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;

import za.co.neroland.nerolandcore.ore.CoreOres;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.fluid.ModFluids;
import za.co.neroland.nerospace.machine.FuelRefineryBlockEntity;
import za.co.neroland.nerospace.machine.RefineryRules;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModItems;

/**
 * JEI category for the Fuel Refinery's in-code processes: carbon (coal/charcoal) + blaze powder + grid power → liquid
 * rocket fuel, and a Volatile Ice Shard on its own for a smaller batch. Inputs/outputs mirror {@link FuelRefineryBlockEntity}'s slot filters
 * and batch maths; the FE cost and cycle time derive from the refinery's constants + the live
 * {@link NerospaceConfig} machine-speed multiplier.
 */
public class RefiningCategory extends AbstractRecipeCategory<RefiningCategory.RefiningRecipe> {

    public static final IRecipeType<RefiningRecipe> TYPE =
            IRecipeType.create(NerospaceCommon.MOD_ID, "refining", RefiningRecipe.class);

    /** One refinery process: any carbon stack + any catalyst stack (none for ice) → {@code mb} of fuel. */
    public record RefiningRecipe(List<ItemStack> carbon, List<ItemStack> catalyst, int mb) {
        /** Mirrors {@link FuelRefineryBlockEntity}'s slot filters (coal/charcoal + blaze powder). */
        public static RefiningRecipe standard() {
            return new RefiningRecipe(
                    List.of(new ItemStack(Items.COAL), new ItemStack(Items.CHARCOAL)),
                    List.of(new ItemStack(Items.BLAZE_POWDER)), FuelRefineryBlockEntity.MB_PER_BATCH);
        }

        /** The Asteroid Belt's ice, which needs no catalyst. */
        public static RefiningRecipe volatileIce() {
            return new RefiningRecipe(List.of(new ItemStack(CoreOres.VOLATILE_ICE_SHARD.get())), List.of(),
                    RefineryRules.VOLATILE_MB);
        }
    }

    public RefiningCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("jei.nerospace.category.refining"),
                guiHelper.createDrawableItemLike(ModBlocks.FUEL_REFINERY.get()), 90, 62);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RefiningRecipe recipe, IFocusGroup focuses) {
        int mb = recipe.mb();
        builder.addInputSlot(1, 1).setStandardSlotBackground().addItemStacks(recipe.carbon());
        if (!recipe.catalyst().isEmpty()) {
            builder.addInputSlot(1, 21).setStandardSlotBackground().addItemStacks(recipe.catalyst());
        }
        Fluid fuel = ModFluids.ROCKET_FUEL.get();
        if (fuel.builtInRegistryHolder().areComponentsBound()) {
            builder.addOutputSlot(66, 11).setStandardSlotBackground()
                    .setFluidRenderer(Math.max(1, mb), false, 16, 16)
                    .add(fuel, mb);
        } else {
            // NeoForge builds a FluidStack from the fluid's registry holder, and JEI can start (on the
            // recipes packet) before that holder's data components are bound — creating the stack then
            // throws "Components not bound yet" and drops the whole category. Show the bucket instead.
            builder.addOutputSlot(66, 11).setStandardSlotBackground()
                    .add(new ItemStack(ModItems.ROCKET_FUEL_BUCKET.get()));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RefiningRecipe recipe, IFocusGroup focuses) {
        // Guarded: an older installed JEI must degrade to a page without extras, not crash (MC-NEROSPACE-V).
        JeiExtras.run("refining", () -> addExtras(builder));
    }

    private void addExtras(IRecipeExtrasBuilder builder) {
        int ticks = NerospaceConfig.scaleInterval(FuelRefineryBlockEntity.WORK_TICKS,
                NerospaceConfig.machineSpeedMultiplier());
        builder.addAnimatedRecipeArrow(ticks).setPosition(28, 11);
        ITextWidget text = builder.addText(List.of(
                        Component.translatable("jei.nerospace.stat.energy_cost",
                                String.format(Locale.ROOT, "%,d",
                                        (long) ticks * FuelRefineryBlockEntity.FE_PER_TICK)),
                        Component.translatable("jei.nerospace.stat.time",
                                String.format(Locale.ROOT, "%.1f", ticks / 20.0))),
                        getWidth(), 20);
        text.setTextAlignment(HorizontalAlignment.CENTER).setColor(0xFF808080);
        // Position through IPlaceable, not ITextWidget: older JEI builds (e.g. 30.26 on 26.2) declare no
        // ITextWidget#setPosition, so a call bound to it throws NoSuchMethodError on an older JEI
        // (MC-NEROSPACE-T). IPlaceable#setPosition(int, int) exists in every supported JEI build.
        IPlaceable<?> placeable = text;
        placeable.setPosition(0, 42);
    }
}
