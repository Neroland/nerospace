import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import za.co.neroland.gradle.argList
import za.co.neroland.gradle.findPython
import za.co.neroland.gradle.pythonCandidates
import za.co.neroland.gradle.pyenvRoot
import za.co.neroland.gradle.runPythonTool
import java.io.File

// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, 1.20.x resource shapes, Eclipse projects, syncModels/genAssets) is za.co.neroland.controller; this file
// holds what Nerospace does differently: its own recipe/advancement/worldgen rewrites for older lines, armour and
// equipment assets, loader-specific resource overlays, the 1.20.x mixin additions and compressScreenshots.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. This is the committed source state: it matches
// vcsVersion in settings.gradle.kts and minecraft_version in gradle.properties. A string LITERAL: Stonecutter
// rewrites it in place on switch.
stonecutter active "26.4.1"

neroland {
    dependsOnCore = true
    // NeroEconomy (optional, compileOnly) from GitHub Packages, like Core.
    sibling("neroeconomy")
    wikiResources = true
    // Wiki chrome (_Sidebar and other _* pages) stays out of the bundled wiki.
    wikiExcludes = listOf("_*.md")
    // Recipes and advancements use this file's own rewrites below (lore, stonecutting counts, icons).
    legacyRecipes { enabled = false }
    // Obfuscated Fabric lines: 1.20.x shares one access widener.
    fabricLegacyAccessWidener = { if (it.startsWith("1.20.")) "1.20.accesswidener" else "$it.accesswidener" }
    genAssetsScripts = listOf("tools/gen_textures.py", "tools/gen_bbmodels.py", "tools/rocket_models.py")

    // Mechanical renames for older lines, applied after Neroland Core's baseline. Only pure renames Mojang made
    // with no behaviour change; anything else uses //? if blocks in the source.
    rename("1.20.5", """import net\.minecraft\.world\.entity\.SpawnPlacementTypes;""", "")
    rename("1.20.5", """\bSpawnPlacementTypes\.""", "SpawnPlacements.Type.")
    rename("1.20.2", """\bAdvancementHolder\b""", "Advancement")
    rename("1.20.2", """\b(Advancement holder = (?:manager|advancements))\.get\(""", "\$1.getAdvancement(")
    rename("1.20.5", """\.saturationModifier\(""", ".saturationMod(")
    rename("1.20.5", """!(\w+)\.isComponentsPatchEmpty\(\)""", "\$1.hasTag()")
    rename("1.20.5", """FluidStack\.isSameFluidSameComponents\((\w+), (\w+)\)""", "\$1.isFluidEqual(\$2)")
    rename("1.20.5", """\bResourceLocation\.STREAM_CODEC\.encode\(buf, ([^;]+)\);""", "buf.writeResourceLocation(\$1);")
    rename("1.20.5", """\bResourceLocation\.STREAM_CODEC\.decode\(buf\)""", "buf.readResourceLocation()")
    rename("1.20.5", """\bTransparentBlock\b""", "HalfTransparentBlock")
    rename("1.20.5", """\bMath\.clamp\(""", "net.minecraft.util.Mth.clamp(")
    rename("1.20.5", """\bMath\.ceilDiv\(""", "net.minecraft.util.Mth.positiveCeilDiv(")
    rename("1.20.5", """\bItemStack\.OPTIONAL_CODEC\b""", "ItemStack.CODEC")
    rename("1.20.5", """\bItemStack\.isSameItemSameComponents\(""", "ItemStack.isSameItemSameTags(")
    rename("1.20.5", """\b(\w+)\.(getOrDefault|set)\(((?:za\.co\.neroland\.nerospace\.registry\.)?ModDataComponents\.[A-Z_]+)\.get\(\),""", "\$3.\$2(\$1,")
    rename("1.20.5", """\b(\w+)\.(has|remove)\(((?:za\.co\.neroland\.nerospace\.registry\.)?ModDataComponents\.[A-Z_]+)\.get\(\)\)""", "\$3.\$2(\$1)")
    rename("1.20.5", """import net\.minecraft\.core\.component\.DataComponents;""", "")
    rename("1.20.5", """\b(\w+)\.get\((?:net\.minecraft\.core\.component\.)?DataComponents\.CUSTOM_NAME\)""", "(\$1.hasCustomHoverName() ? \$1.getHoverName() : null)")
    rename("1.20.5", """\b(\w+)\.set\(DataComponents\.CUSTOM_NAME, """, "\$1.setHoverName(")
    rename("1.20.5", """\bitem\.components\(\)\.has\(net\.minecraft\.core\.component\.DataComponents\.FOOD\)""", "item.isEdible()")
    rename("1.20.5", """\bthis\.registryAccess\(\)""", "this.level().registryAccess()")
    rename("1.20.5", """\bprotected ((?:[\w.<>]+) (?:getRenderShape|getShape|getCollisionShape|canSurvive|randomTick|tick|entityInside|onPlace|onRemove|updateShape|neighborChanged|useShapeForLightOcclusion|spawnAfterBreak|getDestroyProgress|isRandomlyTicking|attack|renderWidget|getDrops|getFluidState|onProjectileHit|getAnalogOutputSignal|hasAnalogOutputSignal|canBeReplaced|rotate)\()""", "public \$1")
    // --- Nerospace additions (pure renames only; everything else is a //? block in the source) ---
    // 26.1 GuiGraphicsExtractor names, for this codebase's other receiver name (`extractor`) and the other methods.
    rename("26.1", """\b(extractor)\.text\(""", "\$1.drawString(")
    rename("26.1", """\b(g|graphics|guiGraphics|extractor)\.centeredText\(""", "\$1.drawCenteredString(")
    rename("26.1", """\b(g|graphics|guiGraphics|extractor)\.textWithWordWrap\(""", "\$1.drawWordWrap(")
    rename("26.1", """\b(g|graphics|guiGraphics|extractor)\.item\(""", "\$1.renderItem(")
    rename("26.1", """\b(g|graphics|guiGraphics|extractor)\.outline\(""", "\$1.renderOutline(")
    // 26.1 renamed ClickType -> ContainerInput and FarmBlock -> FarmlandBlock.
    rename("26.1", """\bContainerInput\b""", "ClickType")
    rename("26.1", """\bFarmlandBlock\b""", "FarmBlock")
    // 26.1 made ChunkPos a record: static asLong(..) became pack(..), the BlockPos/long constructors became
    // containing(..)/unpack(..).
    rename("26.1", """\bChunkPos\.pack\(""", "ChunkPos.asLong(")
    rename("26.1", """\bChunkPos\.containing\(""", "new ChunkPos(")
    rename("26.1", """\bChunkPos\.unpack\(""", "new ChunkPos(")
    // 26.1 Player.sendSystemMessage/sendOverlayMessage were displayClientMessage(.., false|true); routed through
    // compat.mc.ChatCompat so the receiver keeps its static type.
    rename("26.1", """(?<![\w.])([a-z]\w*(?:\.[a-z]\w*)*)\.sendSystemMessage\(""", "za.co.neroland.nerospace.compat.mc.ChatCompat.system(\$1, ")
    rename("26.1", """(?<![\w.])([a-z]\w*(?:\.[a-z]\w*)*)\.sendOverlayMessage\(""", "za.co.neroland.nerospace.compat.mc.ChatCompat.overlay(\$1, ")
    // 26.1 screen render names: Screen.render -> extractRenderState (keyed on the GUI-graphics argument so entity
    // renderers' extractRenderState is left alone), AbstractContainerScreen.renderLabels -> extractLabels.
    rename("26.1", """\bextractRenderState\((?=\s*(?:GuiGraphics(?:Extractor)?\b|(?:g|extractor|graphics|guiGraphics)\s*,))""", "render(")
    rename("26.1", """\bextractLabels\(""", "renderLabels(")
    // 26.1 moved CameraRenderState into renderer.state.level and replaced Level.getDayTime() with world clocks.
    rename("26.1", """import net\.minecraft\.client\.renderer\.state\.level\.CameraRenderState;""", "import net.minecraft.client.renderer.state.CameraRenderState;")
    rename("26.1", """\.getDefaultClockTime\(\)""", ".getDayTime()")
    // Other 26.1 renames: ItemStack.getItemHolder -> typeHolder, Particle.getLightColor -> getLightCoords,
    // Holder.Reference.isBound -> areComponentsBound, ItemContainerContents.nonEmptyStream (+copy) ->
    // nonEmptyItemCopyStream, Entity.interact gained the hit location (unused by these overrides).
    rename("26.1", """\.typeHolder\(\)""", ".getItemHolder()")
    rename("26.1", """\bgetLightCoords\(""", "getLightColor(")
    rename("26.1", """\.areComponentsBound\(\)""", ".isBound()")
    rename("26.1", """\.nonEmptyItemCopyStream\(\)""", ".nonEmptyStream().map(net.minecraft.world.item.ItemStack::copy)")
    rename("26.1", """\binteract\(Player (\w+), InteractionHand (\w+), Vec3 \w+\)""", "interact(Player \$1, InteractionHand \$2)")
    rename("26.1", """\bsuper\.interact\((\w+), (\w+), hitLocation\)""", "super.interact(\$1, \$2)")
    // 1.21.11 moved RenderType into renderer.rendertype and split its factories into RenderTypes.
    rename("1.21.11", """import net\.minecraft\.client\.renderer\.rendertype\.RenderTypes?;""", "import net.minecraft.client.renderer.RenderType;")
    rename("1.21.11", """\bRenderTypes(\.|::)""", "RenderType\$1")
    // 1.21.9 input events: before it, screens got raw (key, scan, modifiers) / (x, y, button); compat.mc has
    // look-alike records and the overrides themselves are //? blocks.
    rename("1.21.9", """import net\.minecraft\.client\.input\.(KeyEvent|MouseButtonEvent);""", "import za.co.neroland.nerospace.compat.mc.\$1;")
    rename("1.21.9", """\b(this\.\w+)\.keyPressed\(event\)""", "\$1.keyPressed(event.key(), event.scancode(), event.modifiers())")
    // 1.21.9 render states + SubmitNodeCollector: before it, client.compat has same-named look-alikes that run the
    // 26.x submit(..) code straight into the old immediate-mode buffers.
    rename("1.21.9", """import net\.minecraft\.client\.renderer\.(SubmitNodeCollector|blockentity\.BlockEntityRenderer|blockentity\.state\.BlockEntityRenderState|feature\.ModelFeatureRenderer|state\.(?:level\.)?CameraRenderState|entity\.EntityRenderer);""", "import za.co.neroland.nerospace.client.compat.\$1;")
    rename("1.21.9", """import za\.co\.neroland\.nerospace\.client\.compat\.(?:\w+\.)*(\w+);""", "import za.co.neroland.nerospace.client.compat.\$1;")
    rename("1.21.9", """\.(renderState|filterIndicator)\.submit\(poseStack, collector, ([\w.]+), ([\w.]+), 0\)""", ".\$1.render(poseStack, collector.buffers(), \$2, \$3)")
    // 1.21.6 ValueInput/ValueOutput calls Core's 1.21.1-1.21.5 look-alikes don't carry: compat.mc.Values.
    rename("1.21.6", """\b(input|output)\.(putDouble|putFloat|getDoubleOr|getFloatOr|storeNullable|child|childOrEmpty)\(""", "za.co.neroland.nerospace.compat.mc.Values.\$2(\$1, ")
    rename("1.21.6", """\bContainerHelper\.(saveAllItems|loadAllItems)\((input|output), """, "za.co.neroland.nerospace.compat.mc.Values.\$1(\$2, ")
    // 1.21.6: Commands.hasPermission(level) predicates (compat.mc.PermissionCompat before it), and
    // ServerPlayer.level() narrowed to ServerLevel (it was serverLevel()).
    rename("1.21.6", """\b(?:net\.minecraft\.commands\.)?Commands\.hasPermission\(""", "za.co.neroland.nerospace.compat.mc.PermissionCompat.level(")
    rename("1.21.6", """\bServerLevel (\w+) = (player|serverPlayer|sp)\.level\(\);""", "ServerLevel \$1 = \$2.serverLevel();")
    rename("1.21.6", """\bsnapshot\((player|serverPlayer|sp)\.level\(\)\)""", "snapshot(\$1.serverLevel())")
    rename("1.21.6", """\.hurtAndBreak\((\w+), (\w+), hand\)""", ".hurtAndBreak(\$1, \$2, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand))")
    rename("1.21.6", """\b(g|extractor)\.setTooltipForNextFrame\(""", "\$1.renderTooltip(net.minecraft.client.Minecraft.getInstance().font, ")
    rename("1.21.6", """\b(g|extractor)\.setComponentTooltipForNextFrame\(""", "\$1.renderComponentTooltip(")
    rename("1.21.6", """\bScreenshot\.grab\(([^,]+), ([^,]+), target, 1,""", "Screenshot.grab(\$1, \$2, target,")
    // NeoForge 21.6 attachments serialize through a MapCodec; before it a plain Codec.
    rename("1.21.6", """\.serialize\((Codec\.\w+(?:\.listOf\(\))?)\.fieldOf\("\w+"\)\)""", ".serialize(\$1)")
    // 1.21.6 GUI pipelines: before it, blit took a RenderType factory.
    rename("1.21.6", """\bRenderPipelines\.GUI_TEXTURED\b""", "net.minecraft.client.renderer.RenderType::guiTextured")
    // NeoForge 21.9 transfer API: before it, items/fluids used the IItemHandler/IFluidHandler capabilities
    // (Nerospace's NeoForge adapters carry //? variants for those).
    rename("1.21.9", """import net\.neoforged\.neoforge\.transfer\.[\w.]+;""", "")
    rename("1.21.9", """\bCapabilities\.Item\.BLOCK\b""", "Capabilities.ItemHandler.BLOCK")
    rename("1.21.9", """\bCapabilities\.Fluid\.BLOCK\b""", "Capabilities.FluidHandler.BLOCK")
    rename("1.21.9", """\bnew WorldlyContainerWrapper\(""", "new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(")
    rename("1.21.9", """\bVanillaContainerWrapper\.of\(""", "new net.neoforged.neoforge.items.wrapper.InvWrapper(")
    rename("1.21.9", """\bResourceHandler<FluidResource>""", "net.neoforged.neoforge.fluids.capability.IFluidHandler")
    // Loader changes at 1.21.9: NeoForge FMLEnvironment fields became methods; Forge tick events became records and
    // its mod-bus events gained a static BUS (1.21.6-1.21.8 reach them through the mod's bus group).
    rename("1.21.9", """\bFMLEnvironment\.getDist\(\)""", "FMLEnvironment.dist")
    rename("1.21.9", """\bFMLEnvironment\.isProduction\(\)""", "FMLEnvironment.production")
    rename("1.21.9", """\bevent\.player\(\)""", "event.player")
    rename("1.21.9", """\bevent\.server\(\)""", "event.getServer()")
    rename("1.21.9", """\b((?:net\.minecraftforge\.client\.event\.)?(?:EntityRenderersEvent\.RegisterRenderers|AddGuiOverlayLayersEvent|RegisterParticleProvidersEvent|RegisterClientReloadListenersEvent))\.BUS\.""", "\$1.getBus(modBusGroup).")
    // 1.21.9 changes: Properties.noCollission typo fixed, comparator output gained the read direction (unused
    // here), entityInside gained isPrecise, authlib 7 made GameProfile a record.
    rename("1.21.9", """\.noCollision\(\)""", ".noCollission()")
    rename("1.21.9", """\bgetAnalogOutputSignal\(BlockState (\w+), Level (\w+), BlockPos (\w+), Direction \w+\)""", "getAnalogOutputSignal(BlockState \$1, Level \$2, BlockPos \$3)")
    rename("1.21.9", """,\s*boolean isPrecise\)""", ")")
    rename("1.21.9", """\bsuper\.entityInside\((\w+), (\w+), (\w+), (\w+), (\w+), isPrecise\)""", "super.entityInside(\$1, \$2, \$3, \$4, \$5)")
    rename("1.21.9", """\b(getProfile|getGameProfile)\(\)\.id\(\)""", "\$1().getId()")
    rename("1.21.9", """\b(getProfile|getGameProfile)\(\)\.name\(\)""", "\$1().getName()")
    // 1.21.5 added InsideBlockEffectApplier to entityInside.
    rename("1.21.5", """import net\.minecraft\.world\.entity\.InsideBlockEffectApplier;""", "")
    rename("1.21.5", """,\s*InsideBlockEffectApplier \w+\)""", ")")
    rename("1.21.5", """\bsuper\.entityInside\((\w+), (\w+), (\w+), (\w+), effects\)""", "super.entityInside(\$1, \$2, \$3, \$4)")
    // ChunkPos.x()/z() were public fields before 26.1 (keyed on this codebase's ChunkPos variable names).
    rename("26.1", """\b(chunkPos|centre)\.([xz])\(\)""", "\$1.\$2")
    // 1.21.5 renames: MobEffects.CONFUSION -> NAUSEA, Entity.moveTo -> snapTo, Inventory.items -> getNonEquipmentItems(),
    // ClickEvent factories -> records, Unit gained a STREAM_CODEC, RenderPipelines arrived (blit uses RenderType before).
    rename("1.21.5", """\bMobEffects\.NAUSEA\b""", "MobEffects.CONFUSION")
    rename("1.21.5", """\.snapTo\(""", ".moveTo(")
    rename("1.21.5", """\.getNonEquipmentItems\(\)""", ".items")
    rename("1.21.5", """\bnew ClickEvent\.OpenUrl\(URI\.create\((\w+)\)\)""", "new ClickEvent(ClickEvent.Action.OPEN_URL, \$1)")
    rename("1.21.5", """\bnew net\.minecraft\.network\.chat\.ClickEvent\.CopyToClipboard\((\w+)\)""", "new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.COPY_TO_CLIPBOARD, \$1)")
    rename("1.21.5", """\bUnit\.STREAM_CODEC\b""", "net.minecraft.network.codec.StreamCodec.unit(Unit.INSTANCE)")
    rename("1.21.5", """import net\.minecraft\.client\.renderer\.RenderPipelines;""", "")
    // 1.21.5: Entity.getInterpolation() (compat.mc.InterpolationHandler before it, fed from lerpTo), the TooltipDisplay
    // tooltip signature, ItemModelResolver's left-hand flag.
    rename("1.21.5", """\bnet\.minecraft\.world\.entity\.InterpolationHandler\b""", "za.co.neroland.nerospace.compat.mc.InterpolationHandler")
    rename("1.21.5", """@Override(\s+)public ((?:[\w.]+\.)?InterpolationHandler) getInterpolation\(\)""", "public \$2 getInterpolation()")
    rename("1.21.5", """import net\.minecraft\.world\.item\.component\.TooltipDisplay;""", "")
    rename("1.21.5", """TooltipDisplay display,(\s*)Consumer<Component> tooltip, TooltipFlag flag\) \{""", "java.util.List<Component> tooltipLines,\$1TooltipFlag flag) { Consumer<Component> tooltip = tooltipLines::add;")
    rename("1.21.5", """super\.appendHoverText\(stack, context, display, tooltip, flag\)""", "super.appendHoverText(stack, context, tooltipLines, flag)")
    rename("1.20.5", """Item\.TooltipContext context""", "net.minecraft.world.level.Level context")
    rename("1.20.5", """\.eyeHeight\([\d.]+F\)""", "")
    rename("1.20.5", """\.alwaysEdible\(""", ".alwaysEat(")
    rename("1.20.5", """\bheld\.consume\(1, player\);""", "if (!player.getAbilities().instabuild) { held.shrink(1); }")
    rename("1.20.5", """stack\.hurtAndBreak\(1, player, net\.minecraft\.world\.entity\.LivingEntity\.getSlotForHand\(hand\)\)""", "stack.hurtAndBreak(1, player, damaged -> damaged.broadcastBreakEvent(hand))")
    rename("1.20.5", """\bEnchantments\.FORTUNE\b""", "Enchantments.BLOCK_FORTUNE")
    rename("1.20.5", """\bstack\.limitSize\(getMaxStackSize\(\)\)""", "stack.setCount(Math.min(stack.getCount(), getMaxStackSize()))")
    rename("1.20.3", """\bBlocks\.SHORT_GRASS\b""", "Blocks.GRASS")
    rename("1.20.5", """\bSoundType\.COPPER_GRATE\b""", "SoundType.METAL")
    rename("1.20.3", """\.copy\(\)\.withColor\(BAD\)""", ".copy().withStyle(style -> style.withColor(BAD))")
    rename("1.20.3", """getCloneItemStack\(LevelReader level, BlockPos pos, BlockState state, boolean includeData\)""", "getCloneItemStack(net.minecraft.world.level.BlockGetter level, BlockPos pos, BlockState state)")
    rename("1.20.2", """(isValidBonemealTarget\(LevelReader level, BlockPos pos, BlockState state)\)""", "\$1, boolean isClient)")
    rename("1.20.3", """BlockState (playerWillDestroy\()""", "void \$1")
    rename("1.20.3", """return (super\.playerWillDestroy\()""", "\$1")
    rename("1.20.2", """, double scrollX, double scrollY\)""", ", double scrollY)")
    rename("1.20.2", """, scrollX, scrollY\)""", ", scrollY)")
    rename("1.20.2", """(lerpTo\(double x, double y, double z, float yRot, float xRot, int steps)\)""", "\$1, boolean teleport)")
    rename("1.21", """\b\w+\.registryAccess\(\)\.lookupOrThrow\(Registries\.ENCHANTMENT\)\.getOrThrow\((Enchantments\.\w+)\)""", "\$1")
    rename("1.21", """params\.getLevel\(\)\s*\.registryAccess\(\)\.lookupOrThrow\(Registries\.ENCHANTMENT\)\.getOrThrow\((Enchantments\.\w+)\)""", "\$1")
    rename("1.21", """enchantments\.getOrThrow\((Enchantments\.\w+)\)""", "\$1")
    rename("1.21", """\.addVertex\(pose,""", ".vertex(pose.pose(),")
    rename("1.21", """(\.vertex\(pose\.pose\(\),[^;]+)\.setColor\(""", "\$1.color(")
    rename("1.21", """\.setUv\(""", ".uv(")
    rename("1.21", """\.setOverlay\(""", ".overlayCoords(")
    rename("1.21", """\.setLight\(""", ".uv2(")
    rename("1.21", """\.setNormal\(pose,([^;]+)\);""", ".normal(pose,\$1).endVertex();")
    rename("1.20.5", """\.normal\(pose,""", ".normal(pose.normal(),")
    rename("1.21", """(\.vertex\(pose\.pose\(\),[^;]+\.color\(r, g, b, a\));""", "\$1.endVertex();")
    rename("1.21.5", """\.updateForTopItem\((\s*[\w.]+,\s*[\w.()]+,\s*ItemDisplayContext\.\w+,)""", ".updateForTopItem(\$1 false,")
    rename("1.21.5", """(fallOn\(Level \w+, BlockState \w+, BlockPos \w+, Entity \w+, )double (\w+)\)""", "\$1float \$2)")
    // 1.21.5 split block removal into BlockEntity.preRemoveSideEffects + Block.affectNeighborsAfterRemoval; before it
    // the blocks' onRemove (//? blocks) calls the same code.
    rename("1.21.5", """@Override(\s+)public void preRemoveSideEffects\(""", "public void preRemoveSideEffects(")
    rename("1.21.5", """\bsuper\.preRemoveSideEffects\(\w+, \w+\);""", "")
    rename("1.21.5", """\bsuper\.affectNeighborsAfterRemoval\(\w+, \w+, \w+, \w+\);""", "")
    // 1.21.2 renames: item/block Properties carry their registry id (setId), entity types are built from their key,
    // level heights became getMinY/getMaxY (max is inclusive now), MobSpawnType -> EntitySpawnReason,
    // spawnAtLocation/hurtServer take the server level, chunks markUnsaved().
    rename("1.21.2", """\.setId\((key|k)\)""", "")
    rename("1.21.2", """\.build\(key\)\)""", ".build(key.location().toString()))")
    rename("1.21.2", """(\w+(?:\(\))?)\.getMaxY\(\)""", "(\$1.getMaxBuildHeight() - 1)")
    rename("1.21.2", """\.getMinY\(\)""", ".getMinBuildHeight()")
    rename("1.21.2", """(\w+(?:\(\))?)\.getMaxSectionY\(\)""", "(\$1.getMaxSection() - 1)")
    rename("1.21.2", """\.getMinSectionY\(\)""", ".getMinSection()")
    rename("1.21.2", """\bEntitySpawnReason\b""", "MobSpawnType")
    rename("1.21.2", """\.spawnAtLocation\(\w+, """, ".spawnAtLocation(")
    rename("1.21.2", """\.hurtServer\(\w+, """, ".hurt(")
    rename("1.21.2", """\.markUnsaved\(\)""", ".setUnsaved(true)")
    // Forge before 1.21.6 runs EventBus 6: one IEventBus per mod (no BusGroup), game events on
    // MinecraftForge.EVENT_BUS with the event type taken from the (typed) listener, generic capability events.
    rename("1.21.6", """import net\.minecraftforge\.eventbus\.api\.bus\.BusGroup;""", "import net.minecraftforge.eventbus.api.IEventBus;")
    rename("1.21.6", """\bBusGroup\b""", "IEventBus")
    rename("1.21.6", """\.getModBusGroup\(\)""", ".getModEventBus()")
    rename("1.21.6", """\bAttachCapabilitiesEvent\.BlockEntities\.BUS\.addListener\(""", "net.minecraftforge.common.MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.level.block.entity.BlockEntity.class, ")
    rename("1.21.6", """\bAttachCapabilitiesEvent\.Entities\.BUS\.addListener\(""", "net.minecraftforge.common.MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.entity.Entity.class, ")
    rename("1.21.6", """\bAttachCapabilitiesEvent\.LevelChunks\.BUS\.addListener\(""", "net.minecraftforge.common.MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.level.chunk.LevelChunk.class, ")
    rename("1.21.6", """\bAttachCapabilitiesEvent\.BlockEntities\b""", "AttachCapabilitiesEvent<net.minecraft.world.level.block.entity.BlockEntity>")
    rename("1.21.6", """\bAttachCapabilitiesEvent\.Entities\b""", "AttachCapabilitiesEvent<net.minecraft.world.entity.Entity>")
    rename("1.21.6", """\bAttachCapabilitiesEvent\.LevelChunks\b""", "AttachCapabilitiesEvent<net.minecraft.world.level.chunk.LevelChunk>")
    rename("1.21.6", """\b((?:[a-z]\w*\.)*[A-Z][\w.]*)\.getBus\((\w+)\)\.addListener\((\w+) ->""", "\$2.addListener((\$1 \$3) ->")
    rename("1.21.6", """\b(?:[a-z]\w*\.)*[A-Z][\w.]*\.getBus\((\w+)\)\.addListener\(""", "\$1.addListener(")
    rename("1.21.6", """\b((?:[a-z]\w*\.)*[A-Z][\w.]*)\.BUS\.addListener\((\w+) ->""", "net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((\$1 \$2) ->")
    rename("1.21.6", """\b(?:[a-z]\w*\.)*[A-Z][\w.]*\.BUS\.addListener\(""", "net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(")
    // 1.21.2 folded ItemInteractionResult into InteractionResult: before it the blocks' useItemOn bodies run as helpers
    // (//? blocks) whose TRY_WITH_EMPTY_HAND / super.useItemOn(..) go through compat.mc.UseCompat.
    rename("1.21.2", """\bInteractionResult\.TRY_WITH_EMPTY_HAND\b""", "za.co.neroland.nerospace.compat.mc.UseCompat.TRY_WITH_EMPTY_HAND")
    rename("1.20.5", """\breturn super\.useItemOn\((\w+), (\w+), (\w+), (\w+), (\w+), (\w+), (\w+)\);""", "return za.co.neroland.nerospace.compat.mc.UseCompat.TRY_WITH_EMPTY_HAND;")
    rename("1.21.2", """\breturn super\.useItemOn\((\w+), (\w+), (\w+), (\w+), (\w+), (\w+), (\w+)\);""", "return za.co.neroland.nerospace.compat.mc.UseCompat.fromItem(super.useItemOn(\$1, \$2, \$3, \$4, \$5, \$6, \$7));")
    // 1.21.2 reordered Block.updateShape's arguments and added the tick scheduler + random (the overrides are //? blocks).
    rename("1.21.2", """import net\.minecraft\.world\.level\.ScheduledTickAccess;""", "")
    rename("1.21.2", """\bsuper\.updateShape\((\w+), (\w+), \w+, (\w+), (\w+), (\w+), (\w+), \w+\)""", "super.updateShape(\$1, \$4, \$6, \$2, \$3, \$5)")
    // 1.21.2 replaced neighborChanged's source position with the (nullable) redstone Orientation; unused by the overrides.
    rename("1.21.2", """import net\.minecraft\.world\.level\.redstone\.Orientation;""", "")
    rename("1.21.2", """\bneighborChanged\(BlockState (\w+), Level (\w+), BlockPos (\w+), Block (\w+), Orientation (\w+),""", "neighborChanged(BlockState \$1, Level \$2, BlockPos \$3, Block \$4, BlockPos \$5,")
    // 1.21.2 added AbstractContainerMenu.addStandardInventorySlots; compat.mc.MenuCompat lays the same slots out before it.
    rename("1.21.2", """\bthis\.addStandardInventorySlots\(""", "za.co.neroland.nerospace.compat.mc.MenuCompat.addStandardInventorySlots(this::addSlot, ")
    // 1.21.4 split the spreading half of MultifaceBlock into MultifaceSpreadeableBlock (MultifaceBlock was it before).
    rename("1.21.4", """\bMultifaceSpreadeableBlock\b""", "MultifaceBlock")
    // Other 1.21.2 renames: EntityType.create(level, reason) was create(level), SPAWN_ITEM_USE was SPAWN_EGG,
    // Animal.createAnimalAttributes was Mob.createMobAttributes, LevelHeightAccessor had only isOutsideBuildHeight.
    // Before 1.21.4 Merchant.stillValid was not part of the interface and Block.getCloneItemStack had no includeData flag.
    rename("1.21.2", """\.create\(([\w.]+(?:\(\))?), (?:EntitySpawnReason|MobSpawnType)\.\w+\)""", ".create(\$1)")
    rename("1.21.2", """\bMobSpawnType\.SPAWN_ITEM_USE\b""", "MobSpawnType.SPAWN_EGG")
    rename("1.21.2", """\bAnimal\.createAnimalAttributes\(\)""", "net.minecraft.world.entity.Mob.createMobAttributes()")
    rename("1.21.4", """@Override(\s+)public boolean stillValid\(Player """, "public boolean stillValid(Player ")
    rename("1.21.4", """\bgetCloneItemStack\(LevelReader (\w+), BlockPos (\w+), BlockState (\w+), boolean \w+\)""", "getCloneItemStack(LevelReader \$1, BlockPos \$2, BlockState \$3)")
    rename("1.21.2", """!(\w+)\.isInsideBuildHeight\(""", "\$1.isOutsideBuildHeight(")
    // 1.21.2 added Entity.teleportTo's trailing setCamera flag (always true here; 1.21.1 always resets the camera).
    rename("1.21.2", """\.teleportTo\(([^;]*?),(\s*)Set\.of\(\), ([^;]*?), true\);""", ".teleportTo(\$1,\$2Set.of(), \$3);")
    // JEI 19 (Minecraft 1.21.1): RecipeType was a class in mezz.jei.api.recipe, and the slot builder's add(..) overloads
    // were addItemStack(..) / addFluidStack(..).
    rename("1.21.2", """import mezz\.jei\.api\.recipe\.types\.IRecipeType;""", "import mezz.jei.api.recipe.RecipeType;")
    rename("1.21.2", """\bIRecipeType\b""", "RecipeType")
    rename("1.21.2", """(SlotBackground\(\)\s*)\.add\(""", "\$1.addItemStack(")
    rename("1.21.2", """\bregistration\.addCraftingStation\(""", "registration.addRecipeCatalysts(")
    rename("1.21.2", """\.add\((\w+), mb\)""", ".addFluidStack(\$1, mb)")
    // 1.21.2 moved the armour slot type to equipment.ArmorType (ArmorItem.Type before; the materials are //? blocks).
    rename("1.21.2", """\bArmorType\.""", "net.minecraft.world.item.ArmorItem.Type.")
    // 1.21.2 entity render states: before it, client.compat has same-named look-alikes (render states, a state-posed
    // EntityModel, MobRenderer, EyesLayer) that extract the state from the entity and draw through vanilla's 1.21.1 renderers.
    rename("1.21.2", """import net\.minecraft\.client\.renderer\.entity\.state\.(EntityRenderState|LivingEntityRenderState);""", "import za.co.neroland.nerospace.client.compat.\$1;")
    rename("1.21.2", """import net\.minecraft\.client\.model\.EntityModel;""", "import za.co.neroland.nerospace.client.compat.EntityModel;")
    rename("1.21.2", """import net\.minecraft\.client\.renderer\.entity\.(MobRenderer|RenderLayerParent|layers\.EyesLayer);""", "import za.co.neroland.nerospace.client.compat.\$1;")
    rename("1.21.2", """import za\.co\.neroland\.nerospace\.client\.compat\.layers\.EyesLayer;""", "import za.co.neroland.nerospace.client.compat.EyesLayer;")
    // 1.21.2 made PartPose a record (its fields were public finals before).
    rename("1.21.2", """\.getInitialPose\(\)\.([xyz]Rot|[xyz])\(\)""", ".getInitialPose().\$1")
    // 1.21.4 item render states (client.compat look-alikes before it), the GUI blit render-type argument and
    // AbstractWidget.playButtonClickSound(..) arrived after 1.21.1.
    rename("1.21.4", """import net\.minecraft\.client\.renderer\.item\.ItemStackRenderState;""", "import za.co.neroland.nerospace.client.compat.ItemStackRenderState;")
    rename("1.21.4", """\bMinecraft\.getInstance\(\)\.getItemModelResolver\(\)""", "za.co.neroland.nerospace.client.compat.ItemModelResolver.INSTANCE")
    rename("1.21.2", """\.blit\(net\.minecraft\.client\.renderer\.RenderType::guiTextured,\s*((?:[^,;]+,){8}[^,;]+)\);""", ".blit(\$1);")
    rename("1.21.2", """(?:\bnet\.minecraft\.client\.gui\.components\.)?\bAbstractWidget\.playButtonClickSound\(([^;]*)\);""", "\$1.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));")
}

// ---------------------------------------------------------------------------
// JSON helpers for the build-time datapack rewrites below. JsonSlurper/JsonOutput are Groovy's, which Gradle always
// ships, so the generated files are byte-identical to the Groovy build's.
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


subprojects {
    val sourceSets = the<SourceSetContainer>()
    if (name == "1.20" || name.startsWith("1.20.")) {
        sourceSets["main"].java.exclude("**/compat/jei/**", "**/compat/emi/**")
    }
    // JEI publishes nothing for Minecraft 1.21.3, so that cell has no JEI API to compile compat/jei against.
    if (name == "1.21.3") {
        sourceSets["main"].java.exclude("**/compat/jei/**")
    }
    // JEI publishes nothing for Minecraft 26.4 or 26.4.1 yet (no jei_version_<mc>), so those cells skip compat/jei too.
    if (name == "26.4" || name == "26.4.1") {
        sourceSets["main"].java.exclude("**/compat/jei/**")
    }
    // 1.20-1.20.4 (Java 17): the radiation-lining mixin that replaces the missing data component.
    val isNode = parent?.parent != null
    if (isNode && (name == "1.20" || name.startsWith("1.20.")) && extra["javaRelease"] == 17) {
        tasks.named<ProcessResources>("processResources") {
            filesMatching("nerospace-common.mixins.json") {
                filter { line: String -> line.replace("\"MappedRegistryStorageAliasMixin\"", "\"MappedRegistryStorageAliasMixin\",\n    \"LegacyRadLiningMixin\"") }
            }
        }
    }
}

// Registered after the controller's own node configuration, so these generated resource dirs come after its
// overlays (later dirs win on a duplicate path).
afterEvaluate {
    val commonResources = rootProject.extra["commonResources"].toString()
    subprojects {
        if (parent?.parent == null) {
            return@subprojects
        }
        afterEvaluate {
            val node = this
            val sc = node.extensions.findByName("stonecutter") as StonecutterBuildExtension?
                    ?: return@afterEvaluate
            val base = File(commonResources).canonicalFile
            fun before(v: String) = sc.eval(sc.current.version, "<$v")

            // Loader-specific overlays: <loader>/src/main/resources-<mc> follows the shared overlays, so a file only one
            // loader can read (e.g. NeoForge's custom_skybox dimension attribute) wins on that loader.
            val loaderOverlays = (File(node.parent!!.projectDir, "src/main").listFiles() ?: emptyArray()).filter {
                it.isDirectory && it.name.startsWith("resources-") && !before(it.name.substring("resources-".length))
            }.sortedWith { a, b ->
                val x = a.name.substring("resources-".length).split('.').filter { it.isNotEmpty() }.map { it.toInt() }
                val y = b.name.substring("resources-".length).split('.').filter { it.isNotEmpty() }.map { it.toInt() }
                (0 until maxOf(x.size, y.size)).map { x.getOrElse(it) { 0 }.compareTo(y.getOrElse(it) { 0 }) }
                        .firstOrNull { it != 0 } ?: 0
            }
            if (loaderOverlays.isNotEmpty()) {
                val outDir = node.file("build/generated/stonecutter-loader/resources")
                val mergeLoaderResources = node.tasks.register<Sync>("mergeLoaderResources") {
                    group = "stonecutter"
                    description = "Stages the loader-specific <loader>/src/main/resources-<mc> overlays."
                    duplicatesStrategy = DuplicatesStrategy.INCLUDE // later overlays win over earlier ones
                    loaderOverlays.forEach { from(it) }
                    into(outDir)
                }
                node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(mergeLoaderResources))
                node.tasks.named<ProcessResources>("processResources") {
                    duplicatesStrategy = DuplicatesStrategy.INCLUDE
                }
            }

            // Armour textures: before 1.21.2 an armour material draws textures/models/armor/<name>_layer_1|2.png.
            // Derive them from the 1.21.2+ equipment textures (humanoid / humanoid_leggings) instead of keeping a copy.
            if (before("1.21.2")) {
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

            // Equipment models: 1.21.2 and 1.21.3 read an armour material's model from models/equipment/<id>.json;
            // 1.21.4 moved the same file to equipment/<id>.json. Copy the 1.21.4+ files to the old path there.
            if (!before("1.21.2") && before("1.21.4")) {
                node.tasks.named<ProcessResources>("processResources") {
                    from(File(commonResources, "assets/nerospace/equipment")) {
                        into("assets/nerospace/models/equipment")
                    }
                }
            }

            // Recipes: before 1.21.2 ingredients use the {"item": ..} / {"tag": ..} object form, before 1.21.5 result
            // lore is a list of JSON text strings, before 1.20.5 results are the old shape. Rewritten at build time
            // (same files, overlaid last so they win) instead of keeping per-version copies.
            if (before("1.21.5")) {
                val outDir = node.file("build/generated/legacy-recipes")
                val legacyIngredients = before("1.21.2")
                val legacyResult = before("1.20.5")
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

            // Advancements: before 1.21.5 display.background is the full texture path (a full path on 1.21.5+ renders a
            // missing-texture tab); before 1.20.5 icons and inventory_changed predicates use the old shapes.
            if (before("1.21.5")) {
                val outDir = node.file("build/generated/legacy-advancements")
                val legacyIcon = before("1.20.5")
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

            // Datapack format: the dimension types and worldgen are written for 26.x. For older nodes, rewrite them into
            // that line's format (same files, overlaid last so they win). 1.21.11 only drops the attributes and fields
            // 26.1 added. Before 1.21.11 a dimension type goes back to the old field set derived from its attributes,
            // and each biome takes its planet's sky, fog and water-fog colours and sounds into `effects` as ints.
            if (before("26.1")) {
                val outDir = node.file("build/generated/legacy-worldgen")
                val legacyWorldgen = node.tasks.register("legacyWorldgen") {
                    group = "stonecutter"
                    description = "Rewrites the 26.x dimension types and worldgen into this Minecraft line's format."
                    inputs.dir(base)
                    inputs.property("mc", sc.current.version)
                    outputs.dir(outDir)
                    doLast {
                        node.delete(outDir)
                        writeLegacyWorldgen(base, outDir, ::before)
                    }
                }
                node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(legacyWorldgen))
                node.tasks.named<ProcessResources>("processResources") {
                    duplicatesStrategy = DuplicatesStrategy.INCLUDE
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Cap the captured gallery screenshots to <=1920px wide and <4 MiB each, IN PLACE, so they're gallery-ready (the
// CurseForge 1920x1080 target + under the 4 MB upload limit) and light in git. Run after a `/nsgallery capture` pass:
//   ./gradlew compressScreenshots
//   ./gradlew compressScreenshots -PscreenshotArgs="--max-mb 3 --max-width 1600"
// Needs Pillow. Python auto-detected (python/py/python3 + pyenv); override -PpythonCmd=. Only ever shrinks.
// ---------------------------------------------------------------------------
tasks.register("compressScreenshots") {
    group = "nerospace"
    description = "Cap captured gallery screenshots to <=1920px / <4MB in place (tools/compress_screenshots.py)."
    val repoRoot = rootProject.projectDir
    val pythonOverride = providers.gradleProperty("pythonCmd").orNull
    val pyenv = pyenvRoot()
    val extraArgs = argList(providers.gradleProperty("screenshotArgs").getOrElse(""))
    doLast {
        val python = findPython(pythonCandidates(pythonOverride, pyenv), repoRoot)
                ?: throw GradleException("compressScreenshots: no Python found; set -PpythonCmd=<path>. pyenv root: $pyenv")
        runPythonTool(python, listOf("tools/compress_screenshots.py") + extraArgs, repoRoot, "compress_screenshots.py")
    }
}
