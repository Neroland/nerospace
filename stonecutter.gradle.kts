import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.EclipseModel
import org.gradle.plugins.ide.eclipse.model.SourceFolder
import java.io.File
import java.util.Properties
import java.util.regex.Pattern

// =====================================================================
// Stonecutter controller — this IS the root project's build script.
// (Stonecutter repoints rootProject.buildFileName here, so the root
// build config lives in this file.)
//
// Holds: (a) the active version checked out in the IDE, (b) the shared
// config applied to every loader node, (c) the shared-common source roots.
// =====================================================================
plugins {
    id("dev.kikugie.stonecutter")
}

// The version checked out in the IDE / used by a plain `build`. This is the committed
// source state: it matches vcsVersion in settings.gradle.kts and minecraft_version in
// gradle.properties. The full matrix is listed in settings.gradle.kts; switching the
// IDE does not change that. A string LITERAL — Stonecutter rewrites it in place on switch.
stonecutter active "26.2"

allprojects {
    group = rootProject.property("mod_group_id")!!
    version = rootProject.property("mod_version")!!
}

// Mechanical renames for Minecraft lines older than the source state (the source is written for 26.x).
// Applied, in order, to the shared common/ Java source of every node whose version is below `below`,
// AFTER Stonecutter's own //? processing. Only for pure renames Mojang made with no behaviour change;
// anything else uses //? if blocks in the source. `from` is a Java regex and `to` a Java replacement
// string (`$1` = group 1), exactly as String.replaceAll reads them.
data class LegacyRename(val below: String, val from: String, val to: String)

val legacyRenames = listOf(
    // 1.21.11 renamed ResourceLocation -> Identifier and ResourceKey.location() -> identifier().
    LegacyRename("1.21.11", """\bIdentifier\b""", "ResourceLocation"),
    LegacyRename("1.21.11", """\.identifier\(\)""", ".location()"),
    LegacyRename("1.21", """\b((?:net\.minecraft\.resources\.)?ResourceLocation)\s*\.(?:fromNamespaceAndPath|parse|withDefaultNamespace)\(""", "new \$1("),
    LegacyRename("1.20.5", """\bSpawnPlacementType\b""", "SpawnPlacements.Type"),
    LegacyRename("1.20.5", """import net\.minecraft\.world\.entity\.SpawnPlacements\.Type;""", ""),
    LegacyRename("1.20.5", """import net\.minecraft\.world\.entity\.SpawnPlacementTypes;""", ""),
    LegacyRename("1.20.5", """\bSpawnPlacementTypes\.""", "SpawnPlacements.Type."),
    LegacyRename("1.20.2", """\bAdvancementHolder\b""", "Advancement"),
    LegacyRename("1.20.2", """\b(Advancement holder = (?:manager|advancements))\.get\(""", "\$1.getAdvancement("),
    LegacyRename("1.20.5", """\.saturationModifier\(""", ".saturationMod("),
    LegacyRename("1.20.5", """import net\.minecraft\.network\.RegistryFriendlyByteBuf;""", "import net.minecraft.network.FriendlyByteBuf;"),
    LegacyRename("1.20.5", """\bRegistryFriendlyByteBuf\b""", "FriendlyByteBuf"),
    LegacyRename("1.20.5", """import net\.minecraft\.network\.codec\.StreamCodec;""", "import za.co.neroland.nerolandcore.network.legacy.LegacyStreamCodec;"),
    LegacyRename("1.20.5", """\bStreamCodec\b""", "LegacyStreamCodec"),
    LegacyRename("1.20.5", """import net\.minecraft\.network\.protocol\.common\.custom\.CustomPacketPayload;""", "import za.co.neroland.nerolandcore.network.legacy.LegacyPayload;"),
    LegacyRename("1.20.5", """(?<![.\w])CustomPacketPayload\b""", "LegacyPayload"),
    LegacyRename("1.20.5", """!(\w+)\.isComponentsPatchEmpty\(\)""", "\$1.hasTag()"),
    LegacyRename("1.20.5", """FluidStack\.isSameFluidSameComponents\((\w+), (\w+)\)""", "\$1.isFluidEqual(\$2)"),
    LegacyRename("1.20.5", """\bResourceLocation\.STREAM_CODEC\.encode\(buf, ([^;]+)\);""", "buf.writeResourceLocation(\$1);"),
    LegacyRename("1.20.5", """\bResourceLocation\.STREAM_CODEC\.decode\(buf\)""", "buf.readResourceLocation()"),
    LegacyRename("1.20.5", """\bTransparentBlock\b""", "HalfTransparentBlock"),
    LegacyRename("1.20.5", """\bMath\.clamp\(""", "net.minecraft.util.Mth.clamp("),
    LegacyRename("1.20.5", """\bMath\.ceilDiv\(""", "net.minecraft.util.Mth.positiveCeilDiv("),
    LegacyRename("1.20.5", """\bItemStack\.OPTIONAL_CODEC\b""", "ItemStack.CODEC"),
    LegacyRename("1.20.5", """\bItemStack\.isSameItemSameComponents\(""", "ItemStack.isSameItemSameTags("),
    LegacyRename("1.20.5", """\b(\w+)\.(getOrDefault|set)\(((?:za\.co\.neroland\.nerospace\.registry\.)?ModDataComponents\.[A-Z_]+)\.get\(\),""", "\$3.\$2(\$1,"),
    LegacyRename("1.20.5", """\b(\w+)\.(has|remove)\(((?:za\.co\.neroland\.nerospace\.registry\.)?ModDataComponents\.[A-Z_]+)\.get\(\)\)""", "\$3.\$2(\$1)"),
    LegacyRename("1.20.5", """import net\.minecraft\.core\.component\.DataComponents;""", ""),
    LegacyRename("1.20.5", """\b(\w+)\.get\((?:net\.minecraft\.core\.component\.)?DataComponents\.CUSTOM_NAME\)""", "(\$1.hasCustomHoverName() ? \$1.getHoverName() : null)"),
    LegacyRename("1.20.5", """\b(\w+)\.set\(DataComponents\.CUSTOM_NAME, """, "\$1.setHoverName("),
    LegacyRename("1.20.5", """\bitem\.components\(\)\.has\(net\.minecraft\.core\.component\.DataComponents\.FOOD\)""", "item.isEdible()"),
    LegacyRename("1.20.5", """\bthis\.registryAccess\(\)""", "this.level().registryAccess()"),
    LegacyRename("1.20.5", """\bprotected ((?:[\w.<>]+) (?:getRenderShape|getShape|getCollisionShape|canSurvive|randomTick|tick|entityInside|onPlace|onRemove|updateShape|neighborChanged|useShapeForLightOcclusion|spawnAfterBreak|getDestroyProgress|isRandomlyTicking|attack|renderWidget|getDrops|getFluidState|onProjectileHit|getAnalogOutputSignal|hasAnalogOutputSignal|canBeReplaced|rotate)\()""", "public \$1"),
    // 26.1 renamed GuiGraphics -> GuiGraphicsExtractor and its drawString(..) -> text(..). The text()
    // rename is keyed on the receiver names this codebase uses for the graphics object (g / graphics).
    LegacyRename("26.1", """\bGuiGraphicsExtractor\b""", "GuiGraphics"),
    // 1.21.1-1.21.4 have no SavedDataType and an abstract NBT SavedData.save(..). Core ships look-alikes
    // in data.compat; stores are declared through data.SavedDataCompat, so only these two lines differ.
    LegacyRename("1.21.5", """import net\.minecraft\.world\.level\.saveddata\.SavedDataType;""", "import za.co.neroland.nerolandcore.data.compat.SavedDataType;"),
    LegacyRename("1.21.5", """(\bclass\s+\w+\s+)extends\s+SavedData\b""", "\$1extends za.co.neroland.nerolandcore.data.compat.CodecSavedData"),
    LegacyRename("26.1", """\b(g|graphics|guiGraphics)\.text\(""", "\$1.drawString("),
    // 1.21.2 renamed Registry.get(ResourceLocation|ResourceKey) -> getValue(..) (same arguments, same result).
    // Keyed on BuiltInRegistries receivers so Map.Entry/BlockState getValue(..) calls are left alone.
    LegacyRename("1.21.2", """\b(BuiltInRegistries\.[A-Z_]+)\.getValue\(""", "\$1.get("),
    // 1.21.1-1.21.5 have no ValueInput/ValueOutput (block entities load/save a CompoundTag + registry
    // lookup). Core ships look-alikes in data.compat; the save/load overrides themselves are //? blocks.
    LegacyRename("1.21.6", """import net\.minecraft\.world\.level\.storage\.ValueInput;""", "import za.co.neroland.nerolandcore.data.compat.ValueInput;"),
    LegacyRename("1.21.6", """import net\.minecraft\.world\.level\.storage\.ValueOutput;""", "import za.co.neroland.nerolandcore.data.compat.ValueOutput;"),
    // Loader APIs renamed for 26.1: Fabric Transfer's ContainerStorage was InventoryStorage, the payload
    // registries were playS2C/playC2S; Forge's ModList was an instance (ModList.get()).
    LegacyRename("26.1", """\bContainerStorage\b""", "InventoryStorage"),
    LegacyRename("26.1", """PayloadTypeRegistry\.clientboundPlay\(\)""", "PayloadTypeRegistry.playS2C()"),
    LegacyRename("26.1", """PayloadTypeRegistry\.serverboundPlay\(\)""", "PayloadTypeRegistry.playC2S()"),
    LegacyRename("26.1", """\bModList\.(getMods|isLoaded|getModContainerById)\(""", "ModList.get().\$1("),
    // --- Nerospace additions (pure renames only; everything else is a //? block in the source) ---
    // 26.1 GuiGraphicsExtractor names, for this codebase's other receiver name (`extractor`) and the other methods.
    LegacyRename("26.1", """\b(extractor)\.text\(""", "\$1.drawString("),
    LegacyRename("26.1", """\b(g|graphics|guiGraphics|extractor)\.centeredText\(""", "\$1.drawCenteredString("),
    LegacyRename("26.1", """\b(g|graphics|guiGraphics|extractor)\.textWithWordWrap\(""", "\$1.drawWordWrap("),
    LegacyRename("26.1", """\b(g|graphics|guiGraphics|extractor)\.item\(""", "\$1.renderItem("),
    LegacyRename("26.1", """\b(g|graphics|guiGraphics|extractor)\.outline\(""", "\$1.renderOutline("),
    // 26.1 renamed ClickType -> ContainerInput and FarmBlock -> FarmlandBlock.
    LegacyRename("26.1", """\bContainerInput\b""", "ClickType"),
    LegacyRename("26.1", """\bFarmlandBlock\b""", "FarmBlock"),
    // 26.1 made ChunkPos a record: static asLong(..) became pack(..), the BlockPos/long constructors became
    // containing(..)/unpack(..).
    LegacyRename("26.1", """\bChunkPos\.pack\(""", "ChunkPos.asLong("),
    LegacyRename("26.1", """\bChunkPos\.containing\(""", "new ChunkPos("),
    LegacyRename("26.1", """\bChunkPos\.unpack\(""", "new ChunkPos("),
    // 26.1 Player.sendSystemMessage/sendOverlayMessage were displayClientMessage(.., false|true); routed through
    // compat.mc.ChatCompat so the receiver keeps its static type.
    LegacyRename("26.1", """(?<![\w.])([a-z]\w*(?:\.[a-z]\w*)*)\.sendSystemMessage\(""", "za.co.neroland.nerospace.compat.mc.ChatCompat.system(\$1, "),
    LegacyRename("26.1", """(?<![\w.])([a-z]\w*(?:\.[a-z]\w*)*)\.sendOverlayMessage\(""", "za.co.neroland.nerospace.compat.mc.ChatCompat.overlay(\$1, "),
    // 26.1 screen render names: Screen.render -> extractRenderState (keyed on the GUI-graphics argument so entity
    // renderers' extractRenderState is left alone), AbstractContainerScreen.renderLabels -> extractLabels.
    LegacyRename("26.1", """\bextractRenderState\((?=\s*(?:GuiGraphics(?:Extractor)?\b|(?:g|extractor|graphics|guiGraphics)\s*,))""", "render("),
    LegacyRename("26.1", """\bextractLabels\(""", "renderLabels("),
    // 26.1 moved CameraRenderState into renderer.state.level and replaced Level.getDayTime() with world clocks.
    LegacyRename("26.1", """import net\.minecraft\.client\.renderer\.state\.level\.CameraRenderState;""", "import net.minecraft.client.renderer.state.CameraRenderState;"),
    LegacyRename("26.1", """\.getDefaultClockTime\(\)""", ".getDayTime()"),
    // Other 26.1 renames: ItemStack.getItemHolder -> typeHolder, Particle.getLightColor -> getLightCoords,
    // Holder.Reference.isBound -> areComponentsBound, ItemContainerContents.nonEmptyStream (+copy) ->
    // nonEmptyItemCopyStream, Entity.interact gained the hit location (unused by these overrides).
    LegacyRename("26.1", """\.typeHolder\(\)""", ".getItemHolder()"),
    LegacyRename("26.1", """\bgetLightCoords\(""", "getLightColor("),
    LegacyRename("26.1", """\.areComponentsBound\(\)""", ".isBound()"),
    LegacyRename("26.1", """\.nonEmptyItemCopyStream\(\)""", ".nonEmptyStream().map(net.minecraft.world.item.ItemStack::copy)"),
    LegacyRename("26.1", """\binteract\(Player (\w+), InteractionHand (\w+), Vec3 \w+\)""", "interact(Player \$1, InteractionHand \$2)"),
    LegacyRename("26.1", """\bsuper\.interact\((\w+), (\w+), hitLocation\)""", "super.interact(\$1, \$2)"),
    // 1.21.11 moved RenderType into renderer.rendertype and split its factories into RenderTypes.
    LegacyRename("1.21.11", """import net\.minecraft\.client\.renderer\.rendertype\.RenderTypes?;""", "import net.minecraft.client.renderer.RenderType;"),
    LegacyRename("1.21.11", """\bRenderTypes(\.|::)""", "RenderType\$1"),
    // 1.21.9 input events: before it, screens got raw (key, scan, modifiers) / (x, y, button); compat.mc has
    // look-alike records and the overrides themselves are //? blocks.
    LegacyRename("1.21.9", """import net\.minecraft\.client\.input\.(KeyEvent|MouseButtonEvent);""", "import za.co.neroland.nerospace.compat.mc.\$1;"),
    LegacyRename("1.21.9", """\b(this\.\w+)\.keyPressed\(event\)""", "\$1.keyPressed(event.key(), event.scancode(), event.modifiers())"),
    // 1.21.9 render states + SubmitNodeCollector: before it, client.compat has same-named look-alikes that run the
    // 26.x submit(..) code straight into the old immediate-mode buffers.
    LegacyRename("1.21.9", """import net\.minecraft\.client\.renderer\.(SubmitNodeCollector|blockentity\.BlockEntityRenderer|blockentity\.state\.BlockEntityRenderState|feature\.ModelFeatureRenderer|state\.(?:level\.)?CameraRenderState|entity\.EntityRenderer);""", "import za.co.neroland.nerospace.client.compat.\$1;"),
    LegacyRename("1.21.9", """import za\.co\.neroland\.nerospace\.client\.compat\.(?:\w+\.)*(\w+);""", "import za.co.neroland.nerospace.client.compat.\$1;"),
    LegacyRename("1.21.9", """\.(renderState|filterIndicator)\.submit\(poseStack, collector, ([\w.]+), ([\w.]+), 0\)""", ".\$1.render(poseStack, collector.buffers(), \$2, \$3)"),
    // 1.21.6 ValueInput/ValueOutput calls Core's 1.21.1-1.21.5 look-alikes don't carry: compat.mc.Values.
    LegacyRename("1.21.6", """\b(input|output)\.(putDouble|putFloat|getDoubleOr|getFloatOr|storeNullable|child|childOrEmpty)\(""", "za.co.neroland.nerospace.compat.mc.Values.\$2(\$1, "),
    LegacyRename("1.21.6", """\bContainerHelper\.(saveAllItems|loadAllItems)\((input|output), """, "za.co.neroland.nerospace.compat.mc.Values.\$1(\$2, "),
    // 1.21.6: Commands.hasPermission(level) predicates (compat.mc.PermissionCompat before it), and
    // ServerPlayer.level() narrowed to ServerLevel (it was serverLevel()).
    LegacyRename("1.21.6", """\b(?:net\.minecraft\.commands\.)?Commands\.hasPermission\(""", "za.co.neroland.nerospace.compat.mc.PermissionCompat.level("),
    LegacyRename("1.21.6", """\bServerLevel (\w+) = (player|serverPlayer|sp)\.level\(\);""", "ServerLevel \$1 = \$2.serverLevel();"),
    LegacyRename("1.21.6", """\bsnapshot\((player|serverPlayer|sp)\.level\(\)\)""", "snapshot(\$1.serverLevel())"),
    LegacyRename("1.21.6", """\.hurtAndBreak\((\w+), (\w+), hand\)""", ".hurtAndBreak(\$1, \$2, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand))"),
    LegacyRename("1.21.6", """\b(g|extractor)\.setTooltipForNextFrame\(""", "\$1.renderTooltip(net.minecraft.client.Minecraft.getInstance().font, "),
    LegacyRename("1.21.6", """\b(g|extractor)\.setComponentTooltipForNextFrame\(""", "\$1.renderComponentTooltip("),
    LegacyRename("1.21.6", """\bScreenshot\.grab\(([^,]+), ([^,]+), target, 1,""", "Screenshot.grab(\$1, \$2, target,"),
    // NeoForge 21.6 attachments serialize through a MapCodec; before it a plain Codec.
    LegacyRename("1.21.6", """\.serialize\((Codec\.\w+(?:\.listOf\(\))?)\.fieldOf\("\w+"\)\)""", ".serialize(\$1)"),
    // 1.21.6 GUI pipelines: before it, blit took a RenderType factory.
    LegacyRename("1.21.6", """\bRenderPipelines\.GUI_TEXTURED\b""", "net.minecraft.client.renderer.RenderType::guiTextured"),
    // NeoForge 21.9 transfer API: before it, items/fluids used the IItemHandler/IFluidHandler capabilities
    // (Nerospace's NeoForge adapters carry //? variants for those).
    LegacyRename("1.21.9", """import net\.neoforged\.neoforge\.transfer\.[\w.]+;""", ""),
    LegacyRename("1.21.9", """\bCapabilities\.Item\.BLOCK\b""", "Capabilities.ItemHandler.BLOCK"),
    LegacyRename("1.21.9", """\bCapabilities\.Fluid\.BLOCK\b""", "Capabilities.FluidHandler.BLOCK"),
    LegacyRename("1.21.9", """\bnew WorldlyContainerWrapper\(""", "new net.neoforged.neoforge.items.wrapper.SidedInvWrapper("),
    LegacyRename("1.21.9", """\bVanillaContainerWrapper\.of\(""", "new net.neoforged.neoforge.items.wrapper.InvWrapper("),
    LegacyRename("1.21.9", """\bResourceHandler<FluidResource>""", "net.neoforged.neoforge.fluids.capability.IFluidHandler"),
    // Loader changes at 1.21.9: NeoForge FMLEnvironment fields became methods; Forge tick events became records and
    // its mod-bus events gained a static BUS (1.21.6-1.21.8 reach them through the mod's bus group).
    LegacyRename("1.21.9", """\bFMLEnvironment\.getDist\(\)""", "FMLEnvironment.dist"),
    LegacyRename("1.21.9", """\bFMLEnvironment\.isProduction\(\)""", "FMLEnvironment.production"),
    LegacyRename("1.21.9", """\bevent\.player\(\)""", "event.player"),
    LegacyRename("1.21.9", """\bevent\.server\(\)""", "event.getServer()"),
    LegacyRename("1.21.9", """\b((?:net\.minecraftforge\.client\.event\.)?(?:EntityRenderersEvent\.RegisterRenderers|AddGuiOverlayLayersEvent|RegisterParticleProvidersEvent|RegisterClientReloadListenersEvent))\.BUS\.""", "\$1.getBus(modBusGroup)."),
    // 1.21.9 changes: Properties.noCollission typo fixed, comparator output gained the read direction (unused
    // here), entityInside gained isPrecise, authlib 7 made GameProfile a record.
    LegacyRename("1.21.9", """\.noCollision\(\)""", ".noCollission()"),
    LegacyRename("1.21.9", """\bgetAnalogOutputSignal\(BlockState (\w+), Level (\w+), BlockPos (\w+), Direction \w+\)""", "getAnalogOutputSignal(BlockState \$1, Level \$2, BlockPos \$3)"),
    LegacyRename("1.21.9", """,\s*boolean isPrecise\)""", ")"),
    LegacyRename("1.21.9", """\bsuper\.entityInside\((\w+), (\w+), (\w+), (\w+), (\w+), isPrecise\)""", "super.entityInside(\$1, \$2, \$3, \$4, \$5)"),
    LegacyRename("1.21.9", """\b(getProfile|getGameProfile)\(\)\.id\(\)""", "\$1().getId()"),
    LegacyRename("1.21.9", """\b(getProfile|getGameProfile)\(\)\.name\(\)""", "\$1().getName()"),
    // 1.21.5 added InsideBlockEffectApplier to entityInside.
    LegacyRename("1.21.5", """import net\.minecraft\.world\.entity\.InsideBlockEffectApplier;""", ""),
    LegacyRename("1.21.5", """,\s*InsideBlockEffectApplier \w+\)""", ")"),
    LegacyRename("1.21.5", """\bsuper\.entityInside\((\w+), (\w+), (\w+), (\w+), effects\)""", "super.entityInside(\$1, \$2, \$3, \$4)"),
    // ChunkPos.x()/z() were public fields before 26.1 (keyed on this codebase's ChunkPos variable names).
    LegacyRename("26.1", """\b(chunkPos|centre)\.([xz])\(\)""", "\$1.\$2"),
    // 1.21.5 renames: MobEffects.CONFUSION -> NAUSEA, Entity.moveTo -> snapTo, Inventory.items -> getNonEquipmentItems(),
    // ClickEvent factories -> records, Unit gained a STREAM_CODEC, RenderPipelines arrived (blit uses RenderType before).
    LegacyRename("1.21.5", """\bMobEffects\.NAUSEA\b""", "MobEffects.CONFUSION"),
    LegacyRename("1.21.5", """\.snapTo\(""", ".moveTo("),
    LegacyRename("1.21.5", """\.getNonEquipmentItems\(\)""", ".items"),
    LegacyRename("1.21.5", """\bnew ClickEvent\.OpenUrl\(URI\.create\((\w+)\)\)""", "new ClickEvent(ClickEvent.Action.OPEN_URL, \$1)"),
    LegacyRename("1.21.5", """\bnew net\.minecraft\.network\.chat\.ClickEvent\.CopyToClipboard\((\w+)\)""", "new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.COPY_TO_CLIPBOARD, \$1)"),
    LegacyRename("1.21.5", """\bUnit\.STREAM_CODEC\b""", "net.minecraft.network.codec.StreamCodec.unit(Unit.INSTANCE)"),
    LegacyRename("1.21.5", """import net\.minecraft\.client\.renderer\.RenderPipelines;""", ""),
    // 1.21.5: Entity.getInterpolation() (compat.mc.InterpolationHandler before it, fed from lerpTo), the TooltipDisplay
    // tooltip signature, ItemModelResolver's left-hand flag.
    LegacyRename("1.21.5", """\bnet\.minecraft\.world\.entity\.InterpolationHandler\b""", "za.co.neroland.nerospace.compat.mc.InterpolationHandler"),
    LegacyRename("1.21.5", """@Override(\s+)public ((?:[\w.]+\.)?InterpolationHandler) getInterpolation\(\)""", "public \$2 getInterpolation()"),
    LegacyRename("1.21.5", """import net\.minecraft\.world\.item\.component\.TooltipDisplay;""", ""),
    LegacyRename("1.21.5", """TooltipDisplay display,(\s*)Consumer<Component> tooltip, TooltipFlag flag\) \{""", "java.util.List<Component> tooltipLines,\$1TooltipFlag flag) { Consumer<Component> tooltip = tooltipLines::add;"),
    LegacyRename("1.21.5", """super\.appendHoverText\(stack, context, display, tooltip, flag\)""", "super.appendHoverText(stack, context, tooltipLines, flag)"),
    LegacyRename("1.20.5", """Item\.TooltipContext context""", "net.minecraft.world.level.Level context"),
    LegacyRename("1.20.5", """\.eyeHeight\([\d.]+F\)""", ""),
    LegacyRename("1.20.5", """\.alwaysEdible\(""", ".alwaysEat("),
    LegacyRename("1.20.5", """\bheld\.consume\(1, player\);""", "if (!player.getAbilities().instabuild) { held.shrink(1); }"),
    LegacyRename("1.20.5", """stack\.hurtAndBreak\(1, player, net\.minecraft\.world\.entity\.LivingEntity\.getSlotForHand\(hand\)\)""", "stack.hurtAndBreak(1, player, damaged -> damaged.broadcastBreakEvent(hand))"),
    LegacyRename("1.20.5", """\bEnchantments\.FORTUNE\b""", "Enchantments.BLOCK_FORTUNE"),
    LegacyRename("1.20.5", """\bstack\.limitSize\(getMaxStackSize\(\)\)""", "stack.setCount(Math.min(stack.getCount(), getMaxStackSize()))"),
    LegacyRename("1.20.3", """\bBlocks\.SHORT_GRASS\b""", "Blocks.GRASS"),
    LegacyRename("1.20.5", """\bSoundType\.COPPER_GRATE\b""", "SoundType.METAL"),
    LegacyRename("1.20.3", """\.copy\(\)\.withColor\(BAD\)""", ".copy().withStyle(style -> style.withColor(BAD))"),
    LegacyRename("1.20.3", """getCloneItemStack\(LevelReader level, BlockPos pos, BlockState state, boolean includeData\)""", "getCloneItemStack(net.minecraft.world.level.BlockGetter level, BlockPos pos, BlockState state)"),
    LegacyRename("1.20.2", """(isValidBonemealTarget\(LevelReader level, BlockPos pos, BlockState state)\)""", "\$1, boolean isClient)"),
    LegacyRename("1.20.3", """BlockState (playerWillDestroy\()""", "void \$1"),
    LegacyRename("1.20.3", """return (super\.playerWillDestroy\()""", "\$1"),
    LegacyRename("1.20.2", """, double scrollX, double scrollY\)""", ", double scrollY)"),
    LegacyRename("1.20.2", """, scrollX, scrollY\)""", ", scrollY)"),
    LegacyRename("1.20.2", """(lerpTo\(double x, double y, double z, float yRot, float xRot, int steps)\)""", "\$1, boolean teleport)"),
    LegacyRename("1.21", """\b\w+\.registryAccess\(\)\.lookupOrThrow\(Registries\.ENCHANTMENT\)\.getOrThrow\((Enchantments\.\w+)\)""", "\$1"),
    LegacyRename("1.21", """params\.getLevel\(\)\s*\.registryAccess\(\)\.lookupOrThrow\(Registries\.ENCHANTMENT\)\.getOrThrow\((Enchantments\.\w+)\)""", "\$1"),
    LegacyRename("1.21", """enchantments\.getOrThrow\((Enchantments\.\w+)\)""", "\$1"),
    LegacyRename("1.21", """\.addVertex\(pose,""", ".vertex(pose.pose(),"),
    LegacyRename("1.21", """(\.vertex\(pose\.pose\(\),[^;]+)\.setColor\(""", "\$1.color("),
    LegacyRename("1.21", """\.setUv\(""", ".uv("),
    LegacyRename("1.21", """\.setOverlay\(""", ".overlayCoords("),
    LegacyRename("1.21", """\.setLight\(""", ".uv2("),
    LegacyRename("1.21", """\.setNormal\(pose,([^;]+)\);""", ".normal(pose,\$1).endVertex();"),
    LegacyRename("1.20.5", """\.normal\(pose,""", ".normal(pose.normal(),"),
    LegacyRename("1.21", """(\.vertex\(pose\.pose\(\),[^;]+\.color\(r, g, b, a\));""", "\$1.endVertex();"),
    LegacyRename("1.21.5", """\.updateForTopItem\((\s*[\w.]+,\s*[\w.()]+,\s*ItemDisplayContext\.\w+,)""", ".updateForTopItem(\$1 false,"),
    LegacyRename("1.21.5", """(fallOn\(Level \w+, BlockState \w+, BlockPos \w+, Entity \w+, )double (\w+)\)""", "\$1float \$2)"),
    // 1.21.5 split block removal into BlockEntity.preRemoveSideEffects + Block.affectNeighborsAfterRemoval; before it
    // the blocks' onRemove (//? blocks) calls the same code.
    LegacyRename("1.21.5", """@Override(\s+)public void preRemoveSideEffects\(""", "public void preRemoveSideEffects("),
    LegacyRename("1.21.5", """\bsuper\.preRemoveSideEffects\(\w+, \w+\);""", ""),
    LegacyRename("1.21.5", """\bsuper\.affectNeighborsAfterRemoval\(\w+, \w+, \w+, \w+\);""", ""),
    // 1.21.2 renames: item/block Properties carry their registry id (setId), entity types are built from their key,
    // level heights became getMinY/getMaxY (max is inclusive now), MobSpawnType -> EntitySpawnReason,
    // spawnAtLocation/hurtServer take the server level, chunks markUnsaved().
    LegacyRename("1.21.2", """\.setId\((key|k)\)""", ""),
    LegacyRename("1.21.2", """\.build\(key\)\)""", ".build(key.location().toString()))"),
    LegacyRename("1.21.2", """(\w+(?:\(\))?)\.getMaxY\(\)""", "(\$1.getMaxBuildHeight() - 1)"),
    LegacyRename("1.21.2", """\.getMinY\(\)""", ".getMinBuildHeight()"),
    LegacyRename("1.21.2", """(\w+(?:\(\))?)\.getMaxSectionY\(\)""", "(\$1.getMaxSection() - 1)"),
    LegacyRename("1.21.2", """\.getMinSectionY\(\)""", ".getMinSection()"),
    LegacyRename("1.21.2", """\bEntitySpawnReason\b""", "MobSpawnType"),
    LegacyRename("1.21.2", """\.spawnAtLocation\(\w+, """, ".spawnAtLocation("),
    LegacyRename("1.21.2", """\.hurtServer\(\w+, """, ".hurt("),
    LegacyRename("1.21.2", """\.markUnsaved\(\)""", ".setUnsaved(true)"),
    // Forge before 1.21.6 runs EventBus 6: one IEventBus per mod (no BusGroup), game events on
    // MinecraftForge.EVENT_BUS with the event type taken from the (typed) listener, generic capability events.
    LegacyRename("1.21.6", """import net\.minecraftforge\.eventbus\.api\.bus\.BusGroup;""", "import net.minecraftforge.eventbus.api.IEventBus;"),
    LegacyRename("1.21.6", """\bBusGroup\b""", "IEventBus"),
    LegacyRename("1.21.6", """\.getModBusGroup\(\)""", ".getModEventBus()"),
    LegacyRename("1.21.6", """\bAttachCapabilitiesEvent\.BlockEntities\.BUS\.addListener\(""", "net.minecraftforge.common.MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.level.block.entity.BlockEntity.class, "),
    LegacyRename("1.21.6", """\bAttachCapabilitiesEvent\.Entities\.BUS\.addListener\(""", "net.minecraftforge.common.MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.entity.Entity.class, "),
    LegacyRename("1.21.6", """\bAttachCapabilitiesEvent\.LevelChunks\.BUS\.addListener\(""", "net.minecraftforge.common.MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.level.chunk.LevelChunk.class, "),
    LegacyRename("1.21.6", """\bAttachCapabilitiesEvent\.BlockEntities\b""", "AttachCapabilitiesEvent<net.minecraft.world.level.block.entity.BlockEntity>"),
    LegacyRename("1.21.6", """\bAttachCapabilitiesEvent\.Entities\b""", "AttachCapabilitiesEvent<net.minecraft.world.entity.Entity>"),
    LegacyRename("1.21.6", """\bAttachCapabilitiesEvent\.LevelChunks\b""", "AttachCapabilitiesEvent<net.minecraft.world.level.chunk.LevelChunk>"),
    LegacyRename("1.21.6", """\b((?:[a-z]\w*\.)*[A-Z][\w.]*)\.getBus\((\w+)\)\.addListener\((\w+) ->""", "\$2.addListener((\$1 \$3) ->"),
    LegacyRename("1.21.6", """\b(?:[a-z]\w*\.)*[A-Z][\w.]*\.getBus\((\w+)\)\.addListener\(""", "\$1.addListener("),
    LegacyRename("1.21.6", """\b((?:[a-z]\w*\.)*[A-Z][\w.]*)\.BUS\.addListener\((\w+) ->""", "net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((\$1 \$2) ->"),
    LegacyRename("1.21.6", """\b(?:[a-z]\w*\.)*[A-Z][\w.]*\.BUS\.addListener\(""", "net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener("),
    // 1.21.2 folded ItemInteractionResult into InteractionResult: before it the blocks' useItemOn bodies run as helpers
    // (//? blocks) whose TRY_WITH_EMPTY_HAND / super.useItemOn(..) go through compat.mc.UseCompat.
    LegacyRename("1.21.2", """\bInteractionResult\.TRY_WITH_EMPTY_HAND\b""", "za.co.neroland.nerospace.compat.mc.UseCompat.TRY_WITH_EMPTY_HAND"),
    LegacyRename("1.20.5", """\breturn super\.useItemOn\((\w+), (\w+), (\w+), (\w+), (\w+), (\w+), (\w+)\);""", "return za.co.neroland.nerospace.compat.mc.UseCompat.TRY_WITH_EMPTY_HAND;"),
    LegacyRename("1.21.2", """\breturn super\.useItemOn\((\w+), (\w+), (\w+), (\w+), (\w+), (\w+), (\w+)\);""", "return za.co.neroland.nerospace.compat.mc.UseCompat.fromItem(super.useItemOn(\$1, \$2, \$3, \$4, \$5, \$6, \$7));"),
    // 1.21.2 reordered Block.updateShape's arguments and added the tick scheduler + random (the overrides are //? blocks).
    LegacyRename("1.21.2", """import net\.minecraft\.world\.level\.ScheduledTickAccess;""", ""),
    LegacyRename("1.21.2", """\bsuper\.updateShape\((\w+), (\w+), \w+, (\w+), (\w+), (\w+), (\w+), \w+\)""", "super.updateShape(\$1, \$4, \$6, \$2, \$3, \$5)"),
    // 1.21.2 replaced neighborChanged's source position with the (nullable) redstone Orientation; unused by the overrides.
    LegacyRename("1.21.2", """import net\.minecraft\.world\.level\.redstone\.Orientation;""", ""),
    LegacyRename("1.21.2", """\bneighborChanged\(BlockState (\w+), Level (\w+), BlockPos (\w+), Block (\w+), Orientation (\w+),""", "neighborChanged(BlockState \$1, Level \$2, BlockPos \$3, Block \$4, BlockPos \$5,"),
    // 1.21.2 added AbstractContainerMenu.addStandardInventorySlots; compat.mc.MenuCompat lays the same slots out before it.
    LegacyRename("1.21.2", """\bthis\.addStandardInventorySlots\(""", "za.co.neroland.nerospace.compat.mc.MenuCompat.addStandardInventorySlots(this::addSlot, "),
    // 1.21.4 split the spreading half of MultifaceBlock into MultifaceSpreadeableBlock (MultifaceBlock was it before).
    LegacyRename("1.21.4", """\bMultifaceSpreadeableBlock\b""", "MultifaceBlock"),
    // Other 1.21.2 renames: EntityType.create(level, reason) was create(level), SPAWN_ITEM_USE was SPAWN_EGG,
    // Animal.createAnimalAttributes was Mob.createMobAttributes, LevelHeightAccessor had only isOutsideBuildHeight.
    // Before 1.21.4 Merchant.stillValid was not part of the interface and Block.getCloneItemStack had no includeData flag.
    LegacyRename("1.21.2", """\.create\(([\w.]+(?:\(\))?), (?:EntitySpawnReason|MobSpawnType)\.\w+\)""", ".create(\$1)"),
    LegacyRename("1.21.2", """\bMobSpawnType\.SPAWN_ITEM_USE\b""", "MobSpawnType.SPAWN_EGG"),
    LegacyRename("1.21.2", """\bAnimal\.createAnimalAttributes\(\)""", "net.minecraft.world.entity.Mob.createMobAttributes()"),
    LegacyRename("1.21.4", """@Override(\s+)public boolean stillValid\(Player """, "public boolean stillValid(Player "),
    LegacyRename("1.21.4", """\bgetCloneItemStack\(LevelReader (\w+), BlockPos (\w+), BlockState (\w+), boolean \w+\)""", "getCloneItemStack(LevelReader \$1, BlockPos \$2, BlockState \$3)"),
    LegacyRename("1.21.2", """!(\w+)\.isInsideBuildHeight\(""", "\$1.isOutsideBuildHeight("),
    // 1.21.2 added Entity.teleportTo's trailing setCamera flag (always true here; 1.21.1 always resets the camera).
    LegacyRename("1.21.2", """\.teleportTo\(([^;]*?),(\s*)Set\.of\(\), ([^;]*?), true\);""", ".teleportTo(\$1,\$2Set.of(), \$3);"),
    // JEI 19 (Minecraft 1.21.1): RecipeType was a class in mezz.jei.api.recipe, and the slot builder's add(..) overloads
    // were addItemStack(..) / addFluidStack(..).
    LegacyRename("1.21.2", """import mezz\.jei\.api\.recipe\.types\.IRecipeType;""", "import mezz.jei.api.recipe.RecipeType;"),
    LegacyRename("1.21.2", """\bIRecipeType\b""", "RecipeType"),
    LegacyRename("1.21.2", """(SlotBackground\(\)\s*)\.add\(""", "\$1.addItemStack("),
    LegacyRename("1.21.2", """\bregistration\.addCraftingStation\(""", "registration.addRecipeCatalysts("),
    LegacyRename("1.21.2", """\.add\((\w+), mb\)""", ".addFluidStack(\$1, mb)"),
    // 1.21.2 moved the armour slot type to equipment.ArmorType (ArmorItem.Type before; the materials are //? blocks).
    LegacyRename("1.21.2", """\bArmorType\.""", "net.minecraft.world.item.ArmorItem.Type."),
    // 1.21.2 entity render states: before it, client.compat has same-named look-alikes (render states, a state-posed
    // EntityModel, MobRenderer, EyesLayer) that extract the state from the entity and draw through vanilla's 1.21.1 renderers.
    LegacyRename("1.21.2", """import net\.minecraft\.client\.renderer\.entity\.state\.(EntityRenderState|LivingEntityRenderState);""", "import za.co.neroland.nerospace.client.compat.\$1;"),
    LegacyRename("1.21.2", """import net\.minecraft\.client\.model\.EntityModel;""", "import za.co.neroland.nerospace.client.compat.EntityModel;"),
    LegacyRename("1.21.2", """import net\.minecraft\.client\.renderer\.entity\.(MobRenderer|RenderLayerParent|layers\.EyesLayer);""", "import za.co.neroland.nerospace.client.compat.\$1;"),
    LegacyRename("1.21.2", """import za\.co\.neroland\.nerospace\.client\.compat\.layers\.EyesLayer;""", "import za.co.neroland.nerospace.client.compat.EyesLayer;"),
    // 1.21.2 made PartPose a record (its fields were public finals before).
    LegacyRename("1.21.2", """\.getInitialPose\(\)\.([xyz]Rot|[xyz])\(\)""", ".getInitialPose().\$1"),
    // 1.21.4 item render states (client.compat look-alikes before it), the GUI blit render-type argument and
    // AbstractWidget.playButtonClickSound(..) arrived after 1.21.1.
    LegacyRename("1.21.4", """import net\.minecraft\.client\.renderer\.item\.ItemStackRenderState;""", "import za.co.neroland.nerospace.client.compat.ItemStackRenderState;"),
    LegacyRename("1.21.4", """\bMinecraft\.getInstance\(\)\.getItemModelResolver\(\)""", "za.co.neroland.nerospace.client.compat.ItemModelResolver.INSTANCE"),
    LegacyRename("1.21.2", """\.blit\(net\.minecraft\.client\.renderer\.RenderType::guiTextured,\s*((?:[^,;]+,){8}[^,;]+)\);""", ".blit(\$1);"),
    LegacyRename("1.21.2", """(?:\bnet\.minecraft\.client\.gui\.components\.)?\bAbstractWidget\.playButtonClickSound\(([^;]*)\);""", "\$1.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));"),
)

fun applyRenames(text: String, renames: List<LegacyRename>): String =
    renames.fold(text) { t, r -> Pattern.compile(r.from).matcher(t).replaceAll(r.to) }

fun renamesKey(renames: List<LegacyRename>): String = renames.joinToString("|") { "${it.from}->${it.to}" }

// Shared common source — pulled into every loader node (single copy -> no drift).
// Dynamic, machine-independent paths (resolved from rootProject.projectDir). The loader scripts read
// them as rootProject.extra["commonJava"] / rootProject.extra["commonResources"].
val commonJava = "${rootProject.projectDir}/common/src/main/java"
val commonResources = "${rootProject.projectDir}/common/src/main/resources"
extra["commonJava"] = commonJava
extra["commonResources"] = commonResources

// ---------------------------------------------------------------------------
// JSON helpers for the build-time datapack rewrites below. JsonSlurper/JsonOutput are Groovy's, which
// Gradle always ships, so the generated files are byte-identical to the Groovy build's.
// ---------------------------------------------------------------------------

/** Groovy truth: null, false, 0, "" and empty collections/maps are false. Mirrors the old `?:` fallbacks. */
fun truthy(v: Any?): Boolean = when (v) {
    null -> false
    is Boolean -> v
    is Number -> v.toDouble() != 0.0
    is CharSequence -> v.isNotEmpty()
    is Collection<*> -> v.isNotEmpty()
    is Map<*, *> -> v.isNotEmpty()
    else -> true
}

/** Groovy's `a ?: b`. */
fun orElse(a: Any?, b: Any?): Any? = if (truthy(a)) a else b

@Suppress("UNCHECKED_CAST")
fun jsonMap(v: Any?): MutableMap<String, Any?> = v as MutableMap<String, Any?>

@Suppress("UNCHECKED_CAST")
fun jsonMapOrNull(v: Any?): MutableMap<String, Any?>? = v as? MutableMap<String, Any?>

fun relPath(root: File, f: File): String = root.toPath().relativize(f.toPath()).toString().replace('\\', '/')

fun writePrettyJson(dst: File, value: Any?) {
    dst.parentFile.mkdirs()
    dst.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(value)), Charsets.UTF_8)
}

/** 1.20-1.20.4 loot tables: the pre-1.20.5 match_tool predicate shape. Rewrites in place. */
fun convertLegacyLoot(value: Any?) {
    if (value is Map<*, *>) {
        val m = jsonMap(value)
        if (m["condition"] == "minecraft:match_tool" && m["predicate"] is Map<*, *>) {
            val tools = jsonMap(m["predicate"])
            val ids = tools["items"]
            if (ids is String) {
                if (ids.startsWith("#")) {
                    tools.remove("items")
                    tools["tag"] = ids.substring(1)
                } else {
                    tools["items"] = listOf(ids)
                }
            }
            val enchantments = jsonMapOrNull(tools.remove("predicates"))?.get("minecraft:enchantments")
            if (enchantments != null) {
                tools["enchantments"] = (enchantments as List<*>).map { predicate ->
                    val p = jsonMap(predicate)
                    if (p["enchantments"] is String) {
                        p["enchantment"] = p.remove("enchantments")
                    }
                    p
                }
            }
        }
        m.values.toList().forEach { convertLegacyLoot(it) }
    } else if (value is List<*>) {
        value.forEach { convertLegacyLoot(it) }
    }
}

/** Short-form recipe ingredients -> the pre-1.21.2 object form; pre-1.21.5 lore; pre-1.20.5 results. */
fun writeLegacyRecipes(base: File, outDir: File, legacyIngredients: Boolean, legacyResult: Boolean) {
    val slurper = JsonSlurper()
    fun conv(v: Any?): Any? {
        if (!legacyIngredients) {
            return v
        }
        if (v is String) {
            return if (v.startsWith("#")) linkedMapOf("tag" to v.substring(1)) else linkedMapOf("item" to v)
        }
        return if (v is List<*>) v.map { conv(it) } else v
    }
    val recipePath = Regex("""data/[^/]+/recipe/.+\.json""")
    base.walkTopDown().filter { it.isFile }.forEach { f ->
        val rel = relPath(base, f)
        if (!recipePath.matches(rel)) {
            return@forEach
        }
        val json = jsonMap(slurper.parse(f))
        val result = json["result"]
        val lore = if (result is Map<*, *>) jsonMapOrNull(result["components"])?.get("minecraft:lore") else null
        if (!legacyIngredients && lore !is List<*>) {
            return@forEach
        }
        if (lore is List<*>) {
            jsonMap(jsonMap(result)["components"])["minecraft:lore"] = lore.map { JsonOutput.toJson(it) }
        }
        val key = json["key"]
        if (key is Map<*, *>) {
            json["key"] = jsonMap(key).mapValuesTo(LinkedHashMap()) { conv(it.value) }
        }
        val ingredients = json["ingredients"]
        if (ingredients is List<*>) {
            json["ingredients"] = ingredients.map { conv(it) }
        }
        listOf("ingredient", "template", "base", "addition").forEach { k ->
            if (json[k] != null) {
                json[k] = conv(json[k])
            }
        }
        val res = json["result"]
        if (legacyResult && res is Map<*, *> && res["id"] is String) {
            val r = jsonMap(res)
            if (json["type"] in listOf<Any?>("minecraft:smelting", "minecraft:blasting", "minecraft:stonecutting")) {
                if (json["type"] == "minecraft:stonecutting") {
                    json["count"] = orElse(r["count"], 1)
                }
                json["result"] = r["id"]
            } else {
                r["item"] = r.remove("id")
                r.remove("components")
            }
        }
        writePrettyJson(File(outDir, rel), json)
    }
}

/** Advancement background asset ids -> pre-1.21.5 texture paths; pre-1.20.5 icon/predicate shapes. */
fun writeLegacyAdvancements(base: File, outDir: File, legacyIcon: Boolean) {
    val slurper = JsonSlurper()
    val advancementPath = Regex("""data/[^/]+/advancement/.+\.json""")
    base.walkTopDown().filter { it.isFile }.forEach { f ->
        val rel = relPath(base, f)
        if (!advancementPath.matches(rel)) {
            return@forEach
        }
        val json = jsonMap(slurper.parse(f))
        if (legacyIcon) {
            val icon = jsonMapOrNull(jsonMapOrNull(json["display"])?.get("icon"))
            if (icon != null && icon["id"] is String) {
                icon["item"] = icon.remove("id")
            }
            jsonMapOrNull(json["criteria"])?.values?.forEach { c ->
                val criterion = jsonMap(c)
                if (criterion["trigger"] == "minecraft:inventory_changed") {
                    (jsonMapOrNull(criterion["conditions"])?.get("items") as? List<*>)?.forEach { p ->
                        val predicate = jsonMap(p)
                        val ids = predicate["items"]
                        if (ids is String) {
                            if (ids.startsWith("#")) {
                                predicate.remove("items")
                                predicate["tag"] = ids.substring(1)
                            } else {
                                predicate["items"] = listOf(ids)
                            }
                        }
                    }
                }
            }
        }
        val display = json["display"]
        val bg = if (display is Map<*, *>) display["background"] else null
        if (!legacyIcon && (bg !is String || bg.endsWith(".png"))) {
            return@forEach
        }
        if (bg is String && !bg.endsWith(".png")) {
            val ns = if (bg.contains(':')) bg.substring(0, bg.indexOf(':')) else "minecraft"
            val path = if (bg.contains(':')) bg.substring(bg.indexOf(':') + 1) else bg
            jsonMap(display)["background"] = "$ns:textures/$path.png"
        }
        writePrettyJson(File(outDir, rel), json)
    }
}

/**
 * Rewrites the 26.x dimension types and worldgen into an older Minecraft line's format (see the comment at the
 * registration of legacyWorldgen below). `below(v)` answers "is this node's Minecraft older than v".
 */
fun writeLegacyWorldgen(base: File, outDir: File, below: (String) -> Boolean) {
    val slurper = JsonSlurper()
    val files = LinkedHashMap<String, MutableMap<String, Any?>>() // "data/<ns>/<kind>/<path>.json" -> parsed json
    val worldgenPath = Regex("""data/[^/]+/(dimension_type|dimension|worldgen/(biome|noise_settings|configured_feature|placed_feature))/.+\.json""")
    base.walkTopDown().filter { it.isFile }.forEach { f ->
        val rel = relPath(base, f)
        if (worldgenPath.matches(rel)) {
            files[rel] = jsonMap(slurper.parse(f))
        }
    }
    fun kind(rel: String): String {
        val p = rel.split('/')
        return if (p[2] == "worldgen") p[3] else p[2]
    }
    fun idOf(rel: String): String { // data/ns/<kind dirs>/name.json -> ns:name
        val p = rel.split('/')
        return p[1] + ":" + p.subList(if (p[2] == "worldgen") 4 else 3, p.size).joinToString("/").replace(Regex("""\.json$"""), "")
    }
    // Attributes that only exist from 26.1 (1.21.11 rejects the unknown id); older lines have no equivalent.
    val only26 = listOf("minecraft:visual/ambient_light_color", "minecraft:visual/block_light_tint",
            "minecraft:visual/night_vision_color")
    // Fields 26.1 added to dimension_type; 1.21.11 has neither (the dragon fight is tied to the End there).
    val only26Fields = listOf("default_clock", "has_ender_dragon_fight")
    // 26.x `skybox` -> pre-1.21.11 `effects`.
    val skyEffects = mapOf("overworld" to "minecraft:overworld", "end" to "minecraft:the_end", "none" to "minecraft:the_nether")
    val legacy = below("1.21.11") // no environment attributes at all: the pre-1.21.11 field set
    fun rgb(v: Any?): Any? = if (v is String) (v.substring(1).toLong(16) and 0xFFFFFFL).toInt() else v
    fun alpha(v: Any?): Int = if (v is String && v.length == 9) v.substring(1, 3).toInt(16) else 255
    // A fixed sun angle (0 = noon, degrees) as the fixed day time old lines take, inverting their
    // celestial angle curve f(d) = (2d + 0.5 - cos(pi d) / 2) / 3 with d = frac(time / 24000 - 0.25).
    fun fixedTime(deg: Number): Long {
        val f = ((deg.toDouble() % 360) + 360) % 360 / 360.0
        var lo = 0.0
        var hi = 1.0
        for (i in 0 until 50) {
            val mid = (lo + hi) / 2
            if ((mid * 2 + 0.5 - Math.cos(mid * Math.PI) / 2) / 3 < f) {
                lo = mid
            } else {
                hi = mid
            }
        }
        return Math.round(((lo + 0.25) % 1.0) * 24000) % 24000
    }
    fun attributesOf(j: Map<String, Any?>): Map<String, Any?> =
            (jsonMapOrNull(orElse(j["attributes"], null)) ?: emptyMap<String, Any?>()).filterKeys { it !in only26 }
    val types = LinkedHashMap<String, MutableMap<String, Any?>>()
    files.filter { kind(it.key) == "dimension_type" }.forEach { (rel, j) -> types[idOf(rel)] = j }
    // Which dimension type's attributes a biome sits under: a level stem listing it, else the type whose
    // name prefixes the biome's (e.g. terraformed_mars_* -> mars). Unmatched biomes get vanilla defaults.
    val typeOfBiome = LinkedHashMap<String, Any?>()
    fun ids(o: Any?): List<String> = when (o) {
        is Map<*, *> -> o.values.flatMap { ids(it) }
        is List<*> -> o.flatMap { ids(it) }
        is String -> if (o.contains(':')) listOf(o) else emptyList()
        else -> emptyList()
    }
    files.filter { kind(it.key) == "dimension" }.forEach { (_, j) ->
        val generator = jsonMapOrNull(j["generator"])
        val settings = generator?.get("settings")
        ids(listOf(generator?.get("biome_source"), if (settings is Map<*, *>) settings["biome"] else null)).forEach {
            typeOfBiome.putIfAbsent(it, j["type"])
        }
    }
    fun typeFor(biome: String): String? {
        val known = typeOfBiome[biome]
        if (truthy(known)) {
            return known.toString()
        }
        return types.keys.find { t ->
            val ns = t.split(':')[0]
            val n = t.split(':')[1]
            val b = biome.split(':')
            b[0] == ns && (b[1] == n || b[1].startsWith(n + "_") || b[1].startsWith("terraformed_" + n + "_"))
        }
    }
    val out = LinkedHashMap<String, Any?>()
    files.forEach { (rel, j) ->
        when (kind(rel)) {
            "dimension_type" -> {
                val a = attributesOf(j)
                if (!legacy) {
                    val t = LinkedHashMap(j.filterKeys { it !in only26Fields })
                    if (j["attributes"] != null) {
                        t["attributes"] = a
                    }
                    out[rel] = t
                } else {
                    val bed = jsonMap(orElse(a["minecraft:gameplay/bed_rule"],
                            linkedMapOf<String, Any?>("can_sleep" to "when_dark", "can_set_spawn" to "always")))
                    val t = LinkedHashMap<String, Any?>()
                    listOf("ambient_light", "coordinate_scale", "has_ceiling", "has_skylight", "height", "infiniburn",
                            "logical_height", "min_y", "monster_spawn_block_light_limit", "monster_spawn_light_level").forEach {
                        if (j.containsKey(it)) {
                            t[it] = j[it]
                        }
                    }
                    t["bed_works"] = bed["explodes"] != true
                    t["effects"] = skyEffects[orElse(j["skybox"], "overworld").toString()]
                    if (j["has_fixed_time"] == true) {
                        t["fixed_time"] = fixedTime(orElse(a["minecraft:visual/sun_angle"], 0) as Number)
                    }
                    t["has_raids"] = a["minecraft:gameplay/can_start_raid"] != false
                    // `natural` gated sleeping/spawn-setting, portal piglins and working clocks/compasses.
                    t["natural"] = a["minecraft:gameplay/nether_portal_spawns_piglin"] == true || bed["can_sleep"] != "never"
                    t["piglin_safe"] = a["minecraft:gameplay/piglins_zombify"] == false
                    t["respawn_anchor_works"] = a["minecraft:gameplay/respawn_anchor_works"] == true
                    t["ultrawarm"] = a["minecraft:gameplay/water_evaporates"] == true
                    val cloud = orElse(a["minecraft:visual/cloud_color"], "#00000000")
                    if (!below("1.21.6") && alpha(cloud) > 0 && rgb(cloud) != 0) {
                        t["cloud_height"] = Math.round((orElse(a["minecraft:visual/cloud_height"], 192.33) as Number).toDouble()).toInt()
                    }
                    out[rel] = LinkedHashMap(t.toSortedMap())
                }
            }
            "biome" -> {
                val a = attributesOf(j)
                if (!legacy) {
                    val b = LinkedHashMap(j)
                    if (j["attributes"] != null) {
                        b["attributes"] = a
                    }
                    out[rel] = b
                } else {
                    // A biome no planet claims (generic terraformed ones) keeps vanilla overworld's sky and fog.
                    val dim = jsonMapOrNull(orElse(typeFor(idOf(rel))?.let { types[it] }?.get("attributes"), null))
                            ?: mapOf<String, Any?>("minecraft:visual/sky_color" to 7907327, "minecraft:visual/fog_color" to 12638463)
                    fun attr(k: String): Any? = if (a.containsKey(k)) a[k] else dim[k] // biome layer overrides the dimension
                    val e = LinkedHashMap<String, Any?>()
                    (jsonMapOrNull(orElse(j["effects"], null)) ?: emptyMap<String, Any?>()).forEach { (k, v) ->
                        if (k != "dry_foliage_color" || !below("1.21.5")) {
                            e[k] = if (k.endsWith("_color")) rgb(v) else v
                        }
                    }
                    e["sky_color"] = rgb(orElse(attr("minecraft:visual/sky_color"), 0))
                    e["fog_color"] = rgb(orElse(attr("minecraft:visual/fog_color"), 0))
                    e["water_fog_color"] = rgb(orElse(attr("minecraft:visual/water_fog_color"), 329011))
                    e.putIfAbsent("water_color", 4159204)
                    val sounds = jsonMapOrNull(orElse(attr("minecraft:audio/ambient_sounds"), null)) ?: emptyMap<String, Any?>()
                    if (truthy(sounds["loop"])) {
                        e["ambient_sound"] = sounds["loop"]
                    }
                    if (truthy(sounds["mood"])) {
                        e["mood_sound"] = sounds["mood"]
                    }
                    val additions = sounds["additions"]
                    val adds = if (additions is List<*>) additions.firstOrNull() else additions
                    if (truthy(adds)) {
                        e["additions_sound"] = adds
                    }
                    val music = jsonMapOrNull(attr("minecraft:audio/background_music"))?.get("default")
                    if (truthy(music)) {
                        val m = LinkedHashMap<String, Any?>()
                        m["replace_current_music"] = false // required before 26.1
                        m.putAll(jsonMap(music))
                        e["music"] = if (below("1.21.4")) m else listOf(linkedMapOf<String, Any?>("data" to m, "weight" to 1))
                    }
                    val b = LinkedHashMap(j.filterKeys { it != "attributes" })
                    b["effects"] = LinkedHashMap(e.toSortedMap())
                    if (below("1.21.2") && b["carvers"] is List<*>) {
                        b["carvers"] = linkedMapOf("air" to b["carvers"])
                    }
                    out[rel] = b
                }
            }
            "noise_settings" -> {
                val router = jsonMapOrNull(j["noise_router"])
                val p = router?.get("preliminary_surface_level")
                if (below("1.21.9") && p != null) {
                    // find_top_surface(density - 0.390625) is the old initial_density_without_jaggedness.
                    val d = if (p is Map<*, *> && p["type"] == "minecraft:find_top_surface") p["density"] else p
                    val init = if (d is Map<*, *> && d["type"] == "minecraft:add" && (d["argument1"] as? Number)?.toDouble() == -0.390625) {
                        d["argument2"]
                    } else {
                        linkedMapOf<String, Any?>("type" to "minecraft:add", "argument1" to 0.390625, "argument2" to d)
                    }
                    val r = LinkedHashMap(router!!.filterKeys { it != "preliminary_surface_level" })
                    r["initial_density_without_jaggedness"] = init
                    out[rel] = LinkedHashMap(j).apply { put("noise_router", LinkedHashMap(r.toSortedMap())) }
                }
            }
            "configured_feature" -> {
                // 26.1 made the lake's block checks configurable; older lines hard-code the same defaults.
                if (j["type"] == "minecraft:lake") {
                    val config = jsonMap(j["config"]).filterKeys {
                        it !in listOf("can_place_feature", "can_replace_with_air_or_fluid", "can_replace_with_barrier")
                    }
                    out[rel] = LinkedHashMap(j).apply { put("config", LinkedHashMap(config)) }
                }
            }
        }
    }
    if (below("1.20.5")) {
        fun nestIntProviders(value: Any?): Boolean {
            if (value is Map<*, *>) {
                val m = jsonMap(value)
                if (m["type"] == "minecraft:uniform" && m["min_inclusive"] is Number && m["max_inclusive"] is Number) {
                    val min = m.remove("min_inclusive")
                    val max = m.remove("max_inclusive")
                    m["value"] = linkedMapOf("min_inclusive" to min, "max_inclusive" to max)
                    return true
                }
                return m.values.toList().map { nestIntProviders(it) }.any { it }
            }
            return value is List<*> && value.map { nestIntProviders(it) }.any { it }
        }
        files.forEach { (rel, source) ->
            val result = orElse(out[rel], source)
            if (nestIntProviders(result)) {
                out[rel] = result
            }
        }
    }
    out.forEach { (rel, j) -> writePrettyJson(File(outDir, rel), j) }
}

// ---------------------------------------------------------------------------
// Python helpers for the on-demand asset tasks at the bottom (syncModels, genAssets, compressScreenshots).
// Python is auto-detected (python/py/python3 + pyenv shims); override with -PpythonCmd=<path>.
// ---------------------------------------------------------------------------
val isWindows = System.getProperty("os.name").lowercase().contains("win")

fun pyenvRoot(): String? {
    var root = System.getenv("PYENV_ROOT") ?: System.getenv("PYENV")
    if (root.isNullOrEmpty() && !System.getenv("USERPROFILE").isNullOrEmpty()) {
        root = System.getenv("USERPROFILE") + "\\.pyenv\\pyenv-win"
    }
    if (root.isNullOrEmpty() && !System.getenv("HOME").isNullOrEmpty()) {
        root = System.getenv("HOME") + "/.pyenv"
    }
    return root
}

data class ProcResult(val exit: Int, val out: String, val err: String)

/** Runs a command in `dir`, draining stdout/stderr (so a chatty child never blocks), and waits for it. */
fun runCommand(command: List<String>, dir: File): ProcResult {
    val full = if (isWindows) listOf("cmd", "/c") + command else command
    val proc = ProcessBuilder(full).directory(dir).start()
    var err = ""
    val errReader = Thread { err = proc.errorStream.bufferedReader().readText() }
    errReader.start()
    val out = proc.inputStream.bufferedReader().readText()
    errReader.join()
    return ProcResult(proc.waitFor(), out, err)
}

fun findPython(repoRoot: File, pythonOverride: String?, pyenv: String?): List<String>? {
    val candidates = mutableListOf<List<String>>()
    if (!pythonOverride.isNullOrEmpty()) {
        candidates += listOf(pythonOverride)
    }
    candidates += listOf(listOf("python"), listOf("py"), listOf("python3"))
    if (!pyenv.isNullOrEmpty()) {
        val r = pyenv.replace(Regex("""[\\/]+$"""), "")
        candidates += listOf(r + (if (isWindows) "\\shims\\python.bat" else "/shims/python"))
        candidates += listOf(r + (if (isWindows) "\\bin\\python.exe" else "/bin/python"))
    }
    for (c in candidates) {
        try {
            if (runCommand(c + "--version", repoRoot).exit == 0) {
                return c
            }
        } catch (ignored: Exception) {
        }
    }
    return null
}

subprojects {
    apply(plugin = "java")
    val sourceSets = the<SourceSetContainer>()

    // Minecraft 1.21.x runs on Java 21, so its cells must emit Java 21 bytecode (and may not use
    // Java 22+ language features). 26.x cells stay on Java 25. A node's project name IS its MC version.
    val javaRelease = if (name == "1.20" || Regex("""1\.20\.[1-4]""").matches(name)) 17 else (if (name.startsWith("1.")) 21 else 25)
    extra["javaRelease"] = javaRelease
    if (name == "1.20" || name.startsWith("1.20.")) {
        sourceSets["main"].java.exclude("**/compat/jei/**", "**/compat/emi/**")
    }
    // JEI publishes nothing for Minecraft 1.21.3, so that cell has no JEI API to compile compat/jei against.
    if (name == "1.21.3") {
        sourceSets["main"].java.exclude("**/compat/jei/**")
    }

    configure<JavaPluginExtension> {
        toolchain.languageVersion = JavaLanguageVersion.of(javaRelease)
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release = javaRelease
    }

    repositories {
        mavenLocal() // Neroland Core (nerolandcore-<loader>-<mc>) published locally; see USING-CORE.md
        // Neroland Core from GitHub Packages — resolves in CI and on fresh clones, where mavenLocal is
        // empty. mavenLocal() above still wins for local devs who run Core's publishToMavenLocal.
        // Auth: gradle props gpr.user/gpr.key, else env GITHUB_ACTOR/GITHUB_TOKEN. The repo is only
        // DECLARED when both are present: a maven repo with a null username fails the whole resolve
        // ("Username must not be null!") the moment Gradle consults it — it does NOT fall through to
        // the next repository — so tokenless local builds must not see this repo at all. Without a
        // token, Core resolves from mavenLocal (run Core's publishToMavenLocal). See USING-CORE.md.
        val gprUser = providers.gradleProperty("gpr.user").orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
        val gprKey = providers.gradleProperty("gpr.key").orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
        if (gprUser != null && gprKey != null) {
            maven {
                name = "NerolandCoreGitHubPackages"
                url = uri("https://maven.pkg.github.com/Neroland/neroland-core")
                credentials {
                    username = gprUser
                    password = gprKey
                }
                content { includeGroup("za.co.neroland.nerolandcore") }
            }
            // NeroEconomy (optional, compileOnly) — same credential rule as Core above.
            maven {
                name = "NeroEconomyGitHubPackages"
                url = uri("https://maven.pkg.github.com/Neroland/neroeconomy")
                credentials {
                    username = gprUser
                    password = gprKey
                }
                content { includeGroup("za.co.neroland.neroeconomy") }
            }
        }
        mavenCentral()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases/")
        maven("https://maven.minecraftforge.net/")
        maven { name = "BlameJared"; url = uri("https://maven.blamejared.com/") } // JEI
        // Official EMI (dev.emi) for Minecraft 1.21.1, where the unofficial 26.x port does not apply.
        maven {
            name = "TerraformersMC"
            url = uri("https://maven.terraformersmc.com/releases/")
            content { includeGroup("dev.emi") }
        }
        // CurseMaven — EMI Unofficial Port (compat/emi). Restricted to its group so nothing else resolves here.
        maven {
            name = "CurseMaven"
            url = uri("https://cursemaven.com")
            content { includeGroup("curse.maven") }
        }
    }

    // Generate static Eclipse projects (.project/.classpath) ONLY for the version
    // NODES (:fabric:26.1.2, :neoforge:26.2, :forge:26.2, ...), NOT the branch-parent containers
    // (:fabric / :neoforge / :forge) or root. A node lives INSIDE its branch dir
    // (fabric/versions/26.2); if the branch parent ALSO carried a .project, the redhat
    // Java extension would reject the nested node ("not a valid java project"). Keeping
    // branch parents as plain folders lets VS Code import each node as a standalone project.
    val isNode = parent?.parent != null

    // Stonecutter only preprocesses a node's own src/ tree; the shared common/ source above is spliced
    // in raw, so it could never carry `//? if >=26.3 {` blocks. Route it through Stonecutter's public
    // process() API for every NON-active node (output under build/generated/stonecutter-common/java).
    // The active node keeps the raw folder, so the IDE still edits the real files. Keep common/ in the
    // vcsVersion state, exactly like the loader src/ trees.
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
            if (sc == null || sc.current.isActive) {
                return@afterEvaluate
            }
            val raw = File(commonJava).canonicalFile
            val outRel = "build/generated/stonecutter-common/java"
            val outDir = node.file(outRel)
            // Mechanical renames that apply to this node (see legacyRenames above), in order.
            val renames = legacyRenames.filter { sc.eval(sc.current.version, "<" + it.below) }
            // Preprocess one shared source tree (//? blocks + mechanical renames) into a node-local copy.
            val processTree = { srcRoot: File, dstRel: String ->
                val dstRoot = node.file(dstRel)
                node.delete(dstRoot)
                srcRoot.walkTopDown().filter { it.isFile }.forEach { f ->
                    val rel = relPath(srcRoot, f)
                    val dst = File(dstRoot, rel)
                    if (f.name.endsWith(".java") && f.readText(Charsets.UTF_8).contains("//?")) {
                        sc.process(f, "$dstRel/$rel")
                    } else {
                        dst.parentFile.mkdirs()
                        dst.writeBytes(f.readBytes())
                    }
                    if (f.name.endsWith(".java") && renames.isNotEmpty()) {
                        dst.writeText(applyRenames(dst.readText(Charsets.UTF_8), renames), Charsets.UTF_8)
                    }
                }
            }
            val processCommon = node.tasks.register("stonecutterProcessCommon") {
                group = "stonecutter"
                description = "Preprocesses the shared common/ Java source for this Minecraft version."
                inputs.dir(raw)
                inputs.property("mc", sc.current.version)
                inputs.property("renames", renamesKey(renames))
                outputs.dir(outDir)
                doLast {
                    processTree(raw, outRel)
                }
            }
            // The loader src/ trees are preprocessed by Stonecutter's own stonecutterGenerate task; apply the same
            // mechanical renames to its output so loader code follows the same rules as common/.
            val scGen = node.tasks.findByName("stonecutterGenerate")
            if (scGen != null && renames.isNotEmpty()) {
                scGen.inputs.property("legacyRenames", renamesKey(renames))
                scGen.doLast {
                    scGen.outputs.files.forEach { root ->
                        if (!root.exists()) {
                            return@forEach
                        }
                        root.walkTopDown().filter { it.isFile && it.name.endsWith(".java") }.forEach { f ->
                            val text = f.readText(Charsets.UTF_8)
                            val out = applyRenames(text, renames)
                            if (out != text) {
                                f.writeText(out, Charsets.UTF_8)
                            }
                        }
                    }
                }
            }
            // Re-setting srcDirs resolves every entry to a plain File, which would drop Stonecutter's own
            // task dependency on its generated sources, so re-attach it to the untouched entries.
            val nodeSourceSets = node.the<SourceSetContainer>()
            val scGenerate = node.tasks.findByName("stonecutterGenerate")
            val javaSrc = nodeSourceSets["main"].java
            javaSrc.setSrcDirs(javaSrc.srcDirs.map {
                if (it.canonicalFile == raw) {
                    node.files(outDir).builtBy(processCommon)
                } else if (scGenerate != null) {
                    node.files(it).builtBy(scGenerate)
                } else {
                    it
                }
            })
            // The shared unit tests (common/src/test/java, wired into a node's test source set by its loader
            // build script) are written against the same 26.x source state, so they get the same treatment.
            val rawTest = File("${rootProject.projectDir}/common/src/test/java").canonicalFile
            val testSet = nodeSourceSets.findByName("test")
            if (testSet != null && rawTest.isDirectory && testSet.java.srcDirs.any { it.canonicalFile == rawTest }) {
                val testOutRel = "build/generated/stonecutter-common/test-java"
                val processCommonTest = node.tasks.register("stonecutterProcessCommonTest") {
                    group = "stonecutter"
                    description = "Preprocesses the shared common/ unit-test source for this Minecraft version."
                    inputs.dir(rawTest)
                    inputs.property("mc", sc.current.version)
                    inputs.property("renames", renamesKey(renames))
                    outputs.dir(node.file(testOutRel))
                    doLast {
                        processTree(rawTest, testOutRel)
                    }
                }
                // As for main: keep Stonecutter's own generated test dir wired to the task that produces it.
                val scGenerateTest = node.tasks.findByName("stonecutterGenerateTest")
                testSet.java.setSrcDirs(testSet.java.srcDirs.map {
                    if (it.canonicalFile == rawTest) {
                        node.files(node.file(testOutRel)).builtBy(processCommonTest)
                    } else if (scGenerateTest != null) {
                        node.files(it).builtBy(scGenerateTest)
                    } else {
                        it
                    }
                })
            }
        }
    }

    if (isNode && (name == "1.20" || name.startsWith("1.20."))) {
        val packFormats = mapOf(
                "1.20" to listOf(15, 15), "1.20.1" to listOf(15, 15), "1.20.2" to listOf(18, 18),
                "1.20.3" to listOf(22, 26), "1.20.4" to listOf(22, 26), "1.20.5" to listOf(32, 41), "1.20.6" to listOf(32, 41)
        ).getValue(name)
        val common = File(commonResources)
        val legacyItemModels = tasks.register("legacyItemModels") {
            val assets = File(common, "assets/nerospace")
            val out = layout.buildDirectory.dir("generated/legacy-item-models")
            inputs.dir(assets)
            outputs.dir(out)
            doLast {
                val destination = out.get().asFile
                project.delete(destination)
                val models = File(destination, "assets/nerospace/models/item")
                models.mkdirs()
                (File(assets, "items").listFiles() ?: emptyArray()).filter { it.isFile && it.name.endsWith(".json") }.forEach { definition ->
                    if (!File(assets, "models/item/${definition.name}").isFile) {
                        val model = jsonMap(jsonMap(JsonSlurper().parse(definition))["model"])
                        if (model["type"] != "minecraft:model" || !truthy(model["model"])) {
                            throw GradleException("Unsupported 1.20 item model: ${definition.name}")
                        }
                        File(models, definition.name).writeText(JsonOutput.toJson(mapOf("parent" to model["model"])))
                    }
                }
            }
        }
        sourceSets["main"].resources.srcDir(files(layout.buildDirectory.dir("generated/legacy-item-models"))
                .builtBy(legacyItemModels))
        if (javaRelease == 17) {
            tasks.named<ProcessResources>("processResources") {
                val pr = this
                doLast {
                    project.fileTree(pr.destinationDir).matching {
                        include("data/*/loot_tables/**/*.json")
                    }.forEach { file ->
                        val loot = JsonSlurper().parse(file)
                        convertLegacyLoot(loot)
                        file.writeText(JsonOutput.toJson(loot), Charsets.UTF_8)
                    }
                }
            }
        }
        val isForge = parent!!.name == "forge"
        tasks.named<ProcessResources>("processResources") {
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
            filesMatching("pack.mcmeta") {
                filter { line: String ->
                    line.replace("\"pack_format\": 84,", "\"pack_format\": ${packFormats[0]},")
                            .replace("\"min_format\": 84,", "")
                            .replace("\"max_format\": 121", "\"supported_formats\": [${packFormats[0]}, ${packFormats[1]}]")
                }
            }
            if (javaRelease == 17) {
                filesMatching("**/*.mixins.json") {
                    filter { line: String -> line.replace("JAVA_21", "JAVA_17") }
                }
                filesMatching("nerospace-common.mixins.json") {
                    filter { line: String -> line.replace("\"MappedRegistryStorageAliasMixin\"", "\"MappedRegistryStorageAliasMixin\",\n    \"LegacyRadLiningMixin\"") }
                }
            }
            if (isForge && javaRelease == 17) {
                filesMatching("nerospace-common.mixins.json") {
                    filter { line: String -> line.replace("\"minVersion\": \"0.8\",", "\"minVersion\": \"0.8\",\n  \"refmap\": \"nerospace.refmap.json\",") }
                }
            }
            eachFile {
                path = path.replaceFirst(Regex("""^(data/[^/]+/)(advancement|loot_table|recipe)/"""), "\$1\$2s/")
                        .replaceFirst(Regex("""^(data/[^/]+/tags/)(block|entity_type|fluid|item)/"""), "\$1\$2s/")
            }
            includeEmptyDirs = false
        }
    }
    // Version-specific resource overlays: common/src/main/resources-<mc> is merged OVER the shared
    // common/src/main/resources for every node whose Minecraft version is >= <mc> (later overlays win).
    // Needed where a datapack file's format differs between versions (e.g. 26.3's worldgen/feature).
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
                    ?: return@afterEvaluate
            val base = File(commonResources).canonicalFile
            val verOf = { d: File -> d.name.substring("resources-".length) }
            // Loader-specific overlays (<loader>/src/main/resources-<mc>) follow the shared ones of the same version, so
            // a file only one loader can read (e.g. NeoForge's custom_skybox dimension attribute) wins on that loader.
            val loaderMain = File(node.parent!!.projectDir, "src/main")
            val isLoader = { d: File -> d.parentFile.canonicalFile == loaderMain.canonicalFile }
            // The common nodes' loaderMain IS common/src/main: list it once.
            val sameRoot = loaderMain.canonicalFile == base.parentFile.canonicalFile
            val candidates = (base.parentFile.listFiles() ?: emptyArray()).toList() +
                    (if (sameRoot) emptyList() else (loaderMain.listFiles() ?: emptyArray()).toList())
            val overlays = candidates.filter {
                it.isDirectory && it.name.startsWith("resources-") && sc.eval(sc.current.version, ">=" + verOf(it))
            }.sortedWith { a, b ->
                val x = verOf(a).split('.').filter { it.isNotEmpty() }.map { it.toInt() }
                val y = verOf(b).split('.').filter { it.isNotEmpty() }.map { it.toInt() }
                val n = maxOf(x.size, y.size)
                var result = 0
                for (i in 0 until n) {
                    val c = (if (i < x.size) x[i] else 0).compareTo(if (i < y.size) y[i] else 0)
                    if (c != 0) {
                        result = c
                        break
                    }
                }
                if (result != 0) result else (if (isLoader(a)) 1 else 0).compareTo(if (isLoader(b)) 1 else 0)
            }
            if (overlays.isEmpty()) {
                return@afterEvaluate
            }
            // Stage ONLY the overlays, and ADD that directory as an extra resource srcDir — never
            // rebuild sourceSets.main.resources.srcDirs. Reading srcDirs resolves every entry to a
            // plain File and discards the task that produces it; re-adding them with a blanket
            // builtBy(stonecutterGenerate) silently replaced generateModMetadata as the producer of
            // the generated manifest, so processResources stopped running it and the jar shipped
            // with no fabric.mod.json / mods.toml. Incremental builds hid it (a manifest from an
            // earlier run was still on disk); clean builds failed.
            val outDir = node.file("build/generated/stonecutter-common/resources")
            val mergeResources = node.tasks.register<Sync>("mergeCommonResources") {
                group = "stonecutter"
                description = "Stages the version-specific common/src/main/resources-<mc> overlays."
                duplicatesStrategy = DuplicatesStrategy.INCLUDE // later overlays win over earlier ones
                overlays.forEach { from(it) }
                into(outDir)
            }
            // Appended last, so on a duplicate path the overlay wins over the shared common resources.
            node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(mergeResources))
            node.tasks.named<ProcessResources>("processResources") {
                duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }
        }
    }
    // Armour textures: before 1.21.2 an armour material draws textures/models/armor/<name>_layer_1|2.png. Derive them
    // from the 1.21.2+ equipment textures (humanoid / humanoid_leggings) at build time instead of keeping a copy.
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
            if (sc == null || !sc.eval(sc.current.version, "<1.21.2")) {
                return@afterEvaluate
            }
            val equipment = File(commonResources, "assets/nerospace/textures/entity/equipment")
            node.tasks.named<ProcessResources>("processResources") {
                from(File(equipment, "humanoid")) {
                    into("assets/nerospace/textures/models/armor")
                    rename("(.+)\\.png", "\$1_layer_1.png")
                }
                from(File(equipment, "humanoid_leggings")) {
                    into("assets/nerospace/textures/models/armor")
                    rename("(.+)\\.png", "\$1_layer_2.png")
                }
            }
        }
    }
    // Equipment models: 1.21.2 and 1.21.3 read an armour material's model from models/equipment/<id>.json; 1.21.4 moved
    // the same file to equipment/<id>.json. Copy the 1.21.4+ files to the old path for those two lines.
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
            if (sc == null || !(sc.eval(sc.current.version, ">=1.21.2") && sc.eval(sc.current.version, "<1.21.4"))) {
                return@afterEvaluate
            }
            val equipmentModels = File(commonResources, "assets/nerospace/equipment")
            node.tasks.named<ProcessResources>("processResources") {
                from(equipmentModels) {
                    into("assets/nerospace/models/equipment")
                }
            }
        }
    }
    // Recipe ingredients: 1.21.2 made a bare item id / "#tag" string a valid ingredient, and the source
    // recipes use that short form. For older nodes, rewrite every data/*/recipe/*.json to the
    // {"item": ..} / {"tag": ..} object form at build time (same files, overlaid last so they win), instead
    // of keeping a second hand-written copy of each recipe. Before 1.21.5 a result's item lore is also a list of
    // JSON text strings rather than text component objects, so those are written as strings there.
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
            if (sc == null || !sc.eval(sc.current.version, "<1.21.5")) {
                return@afterEvaluate
            }
            val base = File(commonResources).canonicalFile
            val outDir = node.file("build/generated/legacy-recipes")
            val legacyIngredients = sc.eval(sc.current.version, "<1.21.2")
            val legacyResult = sc.eval(sc.current.version, "<1.20.5")
            val legacyRecipes = node.tasks.register("legacyRecipes") {
                group = "stonecutter"
                description = "Rewrites short-form recipe ingredients to the pre-1.21.2 object form."
                inputs.dir(base)
                inputs.property("legacyResult", legacyResult)
                outputs.dir(outDir)
                doLast {
                    node.delete(outDir)
                    writeLegacyRecipes(base, outDir, legacyIngredients, legacyResult)
                }
            }
            node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(legacyRecipes))
            node.tasks.named<ProcessResources>("processResources") {
                duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }
        }
    }
    // Advancement tab backgrounds: from 1.21.5 display.background is a texture asset id
    // ("minecraft:gui/advancements/backgrounds/stone") that the client expands to textures/<path>.png. Before
    // 1.21.5 it is the full texture path. The source is written for 26.x; rewrite it for the older nodes at
    // build time (same files, overlaid last so they win). A full path on 1.21.5+ renders a missing-texture tab.
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
            if (sc == null || !sc.eval(sc.current.version, "<1.21.5")) {
                return@afterEvaluate
            }
            val base = File(commonResources).canonicalFile
            val outDir = node.file("build/generated/legacy-advancements")
            val legacyIcon = sc.eval(sc.current.version, "<1.20.5")
            val legacyAdvancements = node.tasks.register("legacyAdvancements") {
                group = "stonecutter"
                description = "Rewrites advancement background asset ids to the pre-1.21.5 full texture path."
                inputs.dir(base)
                inputs.property("legacyIcon", legacyIcon)
                outputs.dir(outDir)
                doLast {
                    node.delete(outDir)
                    writeLegacyAdvancements(base, outDir, legacyIcon)
                }
            }
            node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(legacyAdvancements))
            node.tasks.named<ProcessResources>("processResources") {
                duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }
        }
    }
    // Datapack format: the dimension types and worldgen in common/src/main/resources are written for 26.x. For older
    // nodes, rewrite them at build time into that line's format (same files, overlaid last so they win) instead of
    // keeping per-version copies. 1.21.11 only drops the attributes and fields 26.1 added. Before 1.21.11 a dimension
    // type goes back to the old field set (ultrawarm, natural, bed_works, effects, fixed_time, ...) derived from its
    // attributes, and each biome takes its planet's sky, fog and water-fog colours and sounds into `effects` as ints.
    // Old lines have no equivalent for the ambient light tint, star brightness, sunrise and cloud colours, or a moon
    // that is not opposite the sun, so those are dropped there.
    if (isNode) {
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
            if (sc == null || !sc.eval(sc.current.version, "<26.1")) {
                return@afterEvaluate
            }
            val base = File(commonResources).canonicalFile
            val below = { v: String -> sc.eval(sc.current.version, "<$v") }
            val outDir = node.file("build/generated/legacy-worldgen")
            val legacyWorldgen = node.tasks.register("legacyWorldgen") {
                group = "stonecutter"
                description = "Rewrites the 26.x dimension types and worldgen into this Minecraft line's format."
                inputs.dir(base)
                inputs.property("mc", sc.current.version)
                outputs.dir(outDir)
                doLast {
                    node.delete(outDir)
                    writeLegacyWorldgen(base, outDir, below)
                }
            }
            node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(legacyWorldgen))
            node.tasks.named<ProcessResources>("processResources") {
                duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }
        }
    }
    if (isNode) {
        // Compute the unique name HERE (project = the Gradle project); inside the eclipse model block
        // `project` means the Eclipse model, which has no `parent`.
        val nodeEclipseName = "nerospace-${parent!!.name}-$name"
        apply(plugin = "eclipse")
        configure<EclipseModel> {
            project {
                // Multiple nodes share the leaf name ('26.1.2' under fabric/neoforge/forge);
                // give each a unique Eclipse project name.
                name = nodeEclipseName
                // Strip Loom's Buildship nature so VS Code imports the static .classpath
                // instead of attempting a live (failing) Gradle import.
                file {
                    whenMerged(Action<org.gradle.plugins.ide.eclipse.model.Project> {
                        natures.removeAll { it.startsWith("org.eclipse.buildship") }
                        buildCommands.removeAll { it.name.startsWith("org.eclipse.buildship") }
                    })
                }
            }
            // SINGLE SOURCE OF TRUTH: merge tools/ecj.prefs into this node's generated
            // .settings/org.eclipse.jdt.core.prefs so the VS Code Java language server applies the
            // EXACT same compiler-problem severities (and disabled null analysis) as the `ecjCheck`
            // Gradle task. Edit tools/ecj.prefs, re-run `./gradlew eclipse`, reload VS Code.
            jdt {
                file {
                    withProperties {
                        val props = this
                        val prefsFile = rootProject.file("tools/ecj.prefs")
                        if (prefsFile.exists()) {
                            val loaded = Properties()
                            prefsFile.inputStream().use { loaded.load(it) }
                            loaded.stringPropertyNames().forEach { k ->
                                props.setProperty(k, loaded.getProperty(k))
                            }
                        }
                    }
                }
            }
            // De-duplicate source-folder classpath entries. Loom/ModDevGradle + the `eclipse` plugin
            // can emit the SAME generated source dir twice (e.g. build/generated/sources/modMetadata
            // and build/generated/stonecutter/main/resources — once as a real entry, once with
            // excluding="**"), which Eclipse/VS Code rejects as "Build path contains duplicate entry"
            // and refuses to build. Keep one entry per path, preferring the non-excluded (real) one.
            classpath {
                file {
                    whenMerged(Action<Classpath> {
                        val byPath = LinkedHashMap<String, org.gradle.plugins.ide.eclipse.model.ClasspathEntry>()
                        val excludesOf = { e: Any -> if (e is SourceFolder) e.excludes else emptySet<String>() }
                        val pathOf = { e: Any -> (e as org.gradle.plugins.ide.eclipse.model.AbstractClasspathEntry).path }
                        entries.forEach { e ->
                            if (e.kind == "src") {
                                val prev = byPath[pathOf(e)]
                                if (prev == null) {
                                    byPath[pathOf(e)] = e
                                } else {
                                    val prevAll = excludesOf(prev).contains("**")
                                    val curAll = excludesOf(e).contains("**")
                                    if (prevAll && !curAll) {
                                        byPath[pathOf(e)] = e
                                    }
                                }
                            }
                        }
                        val keep = byPath.values.toSet()
                        entries.removeAll { it.kind == "src" && it !in keep }
                    })
                }
            }
        }
    }
}

/** Runs one repo Python tool, echoing its stdout and failing the build (with its stderr) on a non-zero exit. */
fun runPythonTool(python: List<String>, args: List<String>, repoRoot: File, label: String) {
    val proc = runCommand(python + args, repoRoot)
    if (proc.out.isNotEmpty()) {
        println(proc.out.trim())
    }
    if (proc.exit != 0) {
        throw GradleException("$label failed (exit ${proc.exit}):\n${proc.err}")
    }
}

fun argList(raw: String): List<String> = raw.split(' ').filter { it.isNotEmpty() }

// ---------------------------------------------------------------------------
// Bidirectional Blockbench <-> Java entity-model sync for the MULTILOADER.
// Runs the shared tools/model_sync.py with --multiloader, so it operates on
// common/src/main/java (the entity model classes carry the
// model_sync:begin/end markers) + the repo-root art/blockbench/entity/*.bbmodel.
// Standalone (NOT auto-wired into compileJava — keeps the green build free of a
// hard Python requirement); run it deliberately when you edit a .bbmodel or the
// marked Java cube block:
//   ./gradlew syncModels                          # auto direction (newest wins)
//   ./gradlew syncModels -PmodelSyncArgs=--check  # report drift, write nothing
//   ./gradlew syncModels -PmodelSyncArgs=--to-java # force .bbmodel -> Java
// Python is auto-detected (python/py/python3 + pyenv shims); override -PpythonCmd=.
// ---------------------------------------------------------------------------
tasks.register("syncModels") {
    group = "nerospace"
    description = "Sync entity-model Blockbench <-> Java for common (tools/model_sync.py --multiloader)."
    // <repo> = the project root (now flattened); run python from there so tools/model_sync.py resolves.
    val repoRoot = rootProject.projectDir
    val pythonOverride = providers.gradleProperty("pythonCmd").orNull
    val pyenv = pyenvRoot()
    val extraArgs = argList(providers.gradleProperty("modelSyncArgs").getOrElse(""))
    doLast {
        val python = findPython(repoRoot, pythonOverride, pyenv)
                ?: throw GradleException("model_sync: no Python found; set -PpythonCmd=<path>. Detected pyenv root: $pyenv")
        runPythonTool(python, listOf("tools/model_sync.py", "--multiloader") + extraArgs, repoRoot, "model_sync")
    }
}

// ---------------------------------------------------------------------------
// Regenerate procedural textures + Blockbench block/item models for the MULTILOADER
// (tools/gen_textures.py + gen_bbmodels.py with --multiloader). Both are ADDITIVE — they
// skip any asset that already exists, so reruns only fill gaps and never overwrite
// committed/edited art. gen_textures needs Pillow (skips gracefully without it). Run on
// demand: `./gradlew genAssets`. Python auto-detected; override -PpythonCmd=.
// ---------------------------------------------------------------------------
tasks.register("genAssets") {
    group = "nerospace"
    description = "Regenerate textures + Blockbench block/item models into common (additive) and the rocket entity models (spec-driven)."
    val repoRoot = rootProject.projectDir
    val pythonOverride = providers.gradleProperty("pythonCmd").orNull
    val pyenv = pyenvRoot()
    doLast {
        val python = findPython(repoRoot, pythonOverride, pyenv)
                ?: throw GradleException("genAssets: no Python found; set -PpythonCmd=<path>. pyenv root: $pyenv")
        listOf("tools/gen_textures.py", "tools/gen_bbmodels.py", "tools/rocket_models.py").forEach { script ->
            runPythonTool(python, listOf(script, "--multiloader"), repoRoot, script)
        }
    }
}

// ---------------------------------------------------------------------------
// Cap the captured gallery screenshots to <=1920px wide and <4 MiB each, IN PLACE, so they're
// gallery-ready (the CurseForge 1920x1080 target + under the 4 MB upload limit) and light in git.
// The capture harness writes at the game window's native resolution, so on a big display the PNGs
// come out 2.5k+ wide and 5-8 MB. Run this after a `/nsgallery capture` pass, before committing:
//   ./gradlew compressScreenshots
//   ./gradlew compressScreenshots -PscreenshotArgs="--max-mb 3 --max-width 1600"
// Needs Pillow (pip install Pillow). Python auto-detected (python/py/python3 + pyenv); override
// -PpythonCmd=. Only ever shrinks — images already within the caps are left as-is.
// ---------------------------------------------------------------------------
tasks.register("compressScreenshots") {
    group = "nerospace"
    description = "Cap captured gallery screenshots to <=1920px / <4MB in place (tools/compress_screenshots.py)."
    val repoRoot = rootProject.projectDir
    val pythonOverride = providers.gradleProperty("pythonCmd").orNull
    val pyenv = pyenvRoot()
    val extraArgs = argList(providers.gradleProperty("screenshotArgs").getOrElse(""))
    doLast {
        val python = findPython(repoRoot, pythonOverride, pyenv)
                ?: throw GradleException("compressScreenshots: no Python found; set -PpythonCmd=<path>. pyenv root: $pyenv")
        runPythonTool(python, listOf("tools/compress_screenshots.py") + extraArgs, repoRoot, "compress_screenshots.py")
    }
}
