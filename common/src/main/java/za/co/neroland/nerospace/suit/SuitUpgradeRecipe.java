package za.co.neroland.nerospace.suit;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * {@code nerospace:suit_upgrade}: a shaped crafting recipe whose result is the suit piece from the grid with a new
 * frame or weave, keeping every component (enchantments, name, trim, durability, loadout). A legacy
 * {@code oxygen_suit_*} piece in the grid is converted to its Pathfinder piece first.
 *
 * <p>The JSON is a vanilla {@code minecraft:crafting_shaped} body (pattern, key, result, category) plus
 * {@code "frame": <Mk number>} and/or {@code "weave": "<weave id>"}. The shaped part is decoded by vanilla's own
 * shaped serializer and wrapped, so the grid matching, recipe book and placement behave as a shaped recipe on every
 * line. The JSON result is only the preview: {@link SuitUpgradeRules} decides the real output, and an upgrade the
 * Fabricator would refuse produces nothing.
 *
 * <p>Serializer per line: a JSON/buffer serializer before 1.20.2; a {@code Codec} plus buffer methods for
 * 1.20.2-1.20.4; a {@code MapCodec} plus {@code StreamCodec} from 1.20.5 (an interface implementation until 1.21.11,
 * the {@code RecipeSerializer} record from 26.1).
 */
public final class SuitUpgradeRecipe implements CraftingRecipe {

    private final ShapedRecipe inner;
    private final int frame;
    private final String weave;

    public SuitUpgradeRecipe(ShapedRecipe inner, int frame, String weave) {
        this.inner = inner;
        this.frame = frame;
        this.weave = weave == null ? "" : weave;
    }

    public ShapedRecipe inner() {
        return this.inner;
    }

    /** The Mk number this recipe upgrades to, or 0. */
    public int frame() {
        return this.frame;
    }

    /** The weave id this recipe installs, or empty. */
    public String weave() {
        return this.weave;
    }

    /** The upgraded piece for these grid contents, or empty. Exactly one suit piece may be in the grid. */
    public ItemStack upgrade(List<ItemStack> grid) {
        ItemStack base = ItemStack.EMPTY;
        for (ItemStack stack : grid) {
            if (stack == null || stack.isEmpty() || !isSuitPiece(stack)) {
                continue;
            }
            if (!base.isEmpty()) {
                return ItemStack.EMPTY;
            }
            base = stack;
        }
        if (base.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = base.copy();
        copy.setCount(1);
        ItemStack piece = SuitTicker.convert(copy);
        if (!(piece.getItem() instanceof SuitPieceItem item)) {
            return ItemStack.EMPTY;
        }
        SuitLoadout next = SuitUpgradeRules.apply(SuitStacks.loadout(piece), item.piece(), this.frame, this.weave);
        if (next == null) {
            return ItemStack.EMPTY;
        }
        SuitStacks.setLoadout(piece, next);
        return piece;
    }

    private static boolean isSuitPiece(ItemStack stack) {
        if (stack.getItem() instanceof SuitPieceItem) {
            return true;
        }
        return LegacySuitConversion.isLegacyId(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    //? if <1.21 {
    /*private static List<ItemStack> grid(net.minecraft.world.inventory.CraftingContainer input) {
        List<ItemStack> items = new ArrayList<>(input.getContainerSize());
        for (int i = 0; i < input.getContainerSize(); i++) {
            items.add(input.getItem(i));
        }
        return items;
    }

    @Override
    public boolean matches(net.minecraft.world.inventory.CraftingContainer input, Level level) {
        return this.inner.matches(input, level) && !upgrade(grid(input)).isEmpty();
    }
    *///?} else {
    private static List<ItemStack> grid(net.minecraft.world.item.crafting.CraftingInput input) {
        return new ArrayList<>(input.items());
    }

    @Override
    public boolean matches(net.minecraft.world.item.crafting.CraftingInput input, Level level) {
        return this.inner.matches(input, level) && !upgrade(grid(input)).isEmpty();
    }
    //?}

    //? if >=26.1 {
    @Override
    public ItemStack assemble(net.minecraft.world.item.crafting.CraftingInput input) {
        return upgrade(grid(input));
    }
    //?} else if >=1.21 {
    /*@Override
    public ItemStack assemble(net.minecraft.world.item.crafting.CraftingInput input,
            net.minecraft.core.HolderLookup.Provider registries) {
        return upgrade(grid(input));
    }
    *///?} else if >=1.20.5 {
    /*@Override
    public ItemStack assemble(net.minecraft.world.inventory.CraftingContainer input,
            net.minecraft.core.HolderLookup.Provider registries) {
        return upgrade(grid(input));
    }
    *///?} else {
    /*@Override
    public ItemStack assemble(net.minecraft.world.inventory.CraftingContainer input,
            net.minecraft.core.RegistryAccess registries) {
        return upgrade(grid(input));
    }
    *///?}

    @Override
    public CraftingBookCategory category() {
        return this.inner.category();
    }

    @Override
    public RecipeSerializer<SuitUpgradeRecipe> getSerializer() {
        return SuitRecipes.SUIT_UPGRADE.get();
    }

    //? if >=1.21.2 {
    @Override
    public boolean showNotification() {
        return this.inner.showNotification();
    }

    @Override
    public String group() {
        return this.inner.group();
    }

    @Override
    public net.minecraft.world.item.crafting.PlacementInfo placementInfo() {
        return this.inner.placementInfo();
    }

    @Override
    public List<net.minecraft.world.item.crafting.display.RecipeDisplay> display() {
        return this.inner.display();
    }
    //?} else {
    /*@Override
    public boolean showNotification() {
        return this.inner.showNotification();
    }

    @Override
    public String getGroup() {
        return this.inner.getGroup();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return this.inner.canCraftInDimensions(width, height);
    }

    @Override
    public net.minecraft.core.NonNullList<net.minecraft.world.item.crafting.Ingredient> getIngredients() {
        return this.inner.getIngredients();
    }

    @Override
    public boolean isIncomplete() {
        return this.inner.isIncomplete();
    }
    *///?}

    //? if >=1.20.5 <1.21.2 {
    /*@Override
    public ItemStack getResultItem(net.minecraft.core.HolderLookup.Provider registries) {
        return this.inner.getResultItem(registries);
    }
    *///?} else if <1.20.5 {
    /*@Override
    public ItemStack getResultItem(net.minecraft.core.RegistryAccess registries) {
        return this.inner.getResultItem(registries);
    }
    *///?}

    //? if <1.20.2 {
    /*@Override
    public net.minecraft.resources.ResourceLocation getId() {
        return this.inner.getId();
    }
    *///?}

    // ---- serialization --------------------------------------------------------------------------------------------

    //? if >=26.1 {
    private static final com.mojang.serialization.MapCodec<ShapedRecipe> SHAPED_CODEC = ShapedRecipe.MAP_CODEC;
    private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,
            ShapedRecipe> SHAPED_STREAM = ShapedRecipe.STREAM_CODEC;
    //?} else if >=1.20.5 {
    /*private static final com.mojang.serialization.MapCodec<ShapedRecipe> SHAPED_CODEC = ShapedRecipe.Serializer.CODEC;
    private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,
            ShapedRecipe> SHAPED_STREAM = ShapedRecipe.Serializer.STREAM_CODEC;
    *///?}

    //? if >=1.20.5 {
    public static final com.mojang.serialization.MapCodec<SuitUpgradeRecipe> CODEC =
            com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(instance -> instance.group(
                    SHAPED_CODEC.forGetter(SuitUpgradeRecipe::inner),
                    com.mojang.serialization.Codec.INT.optionalFieldOf("frame", 0).forGetter(SuitUpgradeRecipe::frame),
                    com.mojang.serialization.Codec.STRING.optionalFieldOf("weave", "")
                            .forGetter(SuitUpgradeRecipe::weave)
            ).apply(instance, SuitUpgradeRecipe::new));

    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,
            SuitUpgradeRecipe> STREAM_CODEC = net.minecraft.network.codec.StreamCodec.composite(
                    SHAPED_STREAM, SuitUpgradeRecipe::inner,
                    net.minecraft.network.codec.ByteBufCodecs.VAR_INT, SuitUpgradeRecipe::frame,
                    net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8, SuitUpgradeRecipe::weave,
                    SuitUpgradeRecipe::new);
    //?} else if >=1.20.2 {
    /*private record Spec(int frame, String weave) {
        static final com.mojang.serialization.Codec<Spec> CODEC =
                com.mojang.serialization.codecs.RecordCodecBuilder.create(instance -> instance.group(
                        com.mojang.serialization.Codec.INT.optionalFieldOf("frame", 0).forGetter(Spec::frame),
                        com.mojang.serialization.Codec.STRING.optionalFieldOf("weave", "").forGetter(Spec::weave)
                ).apply(instance, Spec::new));
    }

    public static final com.mojang.serialization.Codec<SuitUpgradeRecipe> CODEC = codec();

    // The recipe dispatch reads a MapCodecCodec from the same JSON object; anything else would be read from a
    // nested "value". Vanilla's shaped codec is a MapCodecCodec, so wrap its MapCodec when it is one.
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static com.mojang.serialization.Codec<SuitUpgradeRecipe> codec() {
        com.mojang.serialization.Codec<ShapedRecipe> shaped = RecipeSerializer.SHAPED_RECIPE.codec();
        if (shaped instanceof com.mojang.serialization.MapCodec.MapCodecCodec mapCodecCodec) {
            com.mojang.serialization.MapCodec<ShapedRecipe> map = mapCodecCodec.codec();
            return com.mojang.serialization.codecs.RecordCodecBuilder.<SuitUpgradeRecipe>mapCodec(instance ->
                    instance.group(
                            map.forGetter(SuitUpgradeRecipe::inner),
                            com.mojang.serialization.Codec.INT.optionalFieldOf("frame", 0)
                                    .forGetter(SuitUpgradeRecipe::frame),
                            com.mojang.serialization.Codec.STRING.optionalFieldOf("weave", "")
                                    .forGetter(SuitUpgradeRecipe::weave)
                    ).apply(instance, SuitUpgradeRecipe::new)).codec();
        }
        return com.mojang.serialization.Codec.pair(shaped, Spec.CODEC).xmap(
                pair -> new SuitUpgradeRecipe(pair.getFirst(), pair.getSecond().frame(), pair.getSecond().weave()),
                recipe -> com.mojang.datafixers.util.Pair.of(recipe.inner(), new Spec(recipe.frame(), recipe.weave())));
    }
    *///?}

    /** The serializer instance registered as {@code nerospace:suit_upgrade}. */
    public static RecipeSerializer<SuitUpgradeRecipe> newSerializer() {
        //? if >=26.1 {
        return new RecipeSerializer<>(CODEC, STREAM_CODEC);
        //?} else {
        /*return new Serializer();
        *///?}
    }

    //? if <26.1 {
    /*private static final class Serializer implements RecipeSerializer<SuitUpgradeRecipe> {
        //? if >=1.20.5 {
        @Override
        public com.mojang.serialization.MapCodec<SuitUpgradeRecipe> codec() {
            return CODEC;
        }

        @Override
        public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, SuitUpgradeRecipe>
                streamCodec() {
            return STREAM_CODEC;
        }
        //?} else if >=1.20.2 {
        /^@Override
        public com.mojang.serialization.Codec<SuitUpgradeRecipe> codec() {
            return CODEC;
        }

        @Override
        public SuitUpgradeRecipe fromNetwork(net.minecraft.network.FriendlyByteBuf buf) {
            ShapedRecipe shaped = RecipeSerializer.SHAPED_RECIPE.fromNetwork(buf);
            int frame = buf.readVarInt();
            return new SuitUpgradeRecipe(shaped, frame, buf.readUtf());
        }

        @Override
        public void toNetwork(net.minecraft.network.FriendlyByteBuf buf, SuitUpgradeRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe.inner());
            buf.writeVarInt(recipe.frame());
            buf.writeUtf(recipe.weave());
        }
        ^///?} else {
        /^@Override
        public SuitUpgradeRecipe fromJson(net.minecraft.resources.ResourceLocation id, com.google.gson.JsonObject json) {
            ShapedRecipe shaped = RecipeSerializer.SHAPED_RECIPE.fromJson(id, json);
            return new SuitUpgradeRecipe(shaped, net.minecraft.util.GsonHelper.getAsInt(json, "frame", 0),
                    net.minecraft.util.GsonHelper.getAsString(json, "weave", ""));
        }

        @Override
        public SuitUpgradeRecipe fromNetwork(net.minecraft.resources.ResourceLocation id,
                net.minecraft.network.FriendlyByteBuf buf) {
            ShapedRecipe shaped = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf);
            int frame = buf.readVarInt();
            return new SuitUpgradeRecipe(shaped, frame, buf.readUtf());
        }

        @Override
        public void toNetwork(net.minecraft.network.FriendlyByteBuf buf, SuitUpgradeRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe.inner());
            buf.writeVarInt(recipe.frame());
            buf.writeUtf(recipe.weave());
        }
        ^///?}
    }
    *///?}
}
