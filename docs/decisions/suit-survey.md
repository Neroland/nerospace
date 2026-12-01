# Suit survey (Milestone S, stage S0)

Checked against the tree at 2.4.2 before this branch. Where the brief and the source disagree, the source wins.

## What the source actually is

- The version axis is **27 cells**: Minecraft 1.21.1, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1.2, 26.2, 26.3, each on Fabric, Forge and NeoForge (`gradle.properties` `mc_versions`, `settings.gradle`). `AGENTS.md` still says nine 26.x cells. That file is stale.
- `mod_version` was **2.4.2**. Milestone A (liveries, 2.5.0) is not in this tree. The owner locked S as **2.6.0-beta.1** anyway, so the version moves from 2.4.2 to 2.6.0-beta.1 and 2.5.0 is skipped.
- Neroland Core pin is **1.20.1**. The published `nerolandcore-neoforge-26.3-1.20.1.jar` contains `energy.ItemEnergyLookup` and `ItemEnergyProvider`. Core's changelog lists them under 1.20.1. The class javadoc still says "Core 1.21.0". No Core release is required.
- There is no `RegistryIdFreezeTest` or `AdvancementIdFreezeTest` in `common/src/test`. The freezes that exist are `StarGuideLayoutFreezeTest` and `ConfigSchemaCompatTest`. This milestone extends those and adds suit tests, rather than inventing a freeze file the tree does not have.

## Suit readers

Code that decides what a worn suit does, all now routed through `SuitView` where they read a piece:

- `OxygenManager` — full suit, piece count, oxygen capacity and drain, `suitTier`, `suitClass`, `hazardShield`, `shields`, `radLined`, `isRadLined`.
- `PlanetHazards` — calls `OxygenManager.suitClass` and `radLined`.
- `BlockSuits` — sealed boots, heat boots, sealed helmet.
- `api.NerospaceSuits` — radiation queries, plus the new read methods.
- `client.OxygenHud` — tier and shield badges from `OxygenManager`.
- `link.NerospaceLinkSnapshots.lifeSupport` — `suit_tier` and `hazard_shield`, plus additive frame, energy and module fields. `SCHEMA_VERSION` stays 4.
- `village.AlienTrades` — culture tables sell `suit_*` with that world's weave or Rad Lining preinstalled. A saved villager offer keeps its old output and converts when the stack reaches a player.
- `progression.StarGuide` vacuum chapter — step ids kept, icons moved, three steps appended.
- Guide advancements `guide/oxygen_suit`, `oxygen_suit_t2`, `thermal_suit`, `cryo_suit` — criterion names kept.
- NeroQuests `breathe_easy` — collects the four new pieces.
- Tags `#nerospace:suits/radiation_capable` (old twelve kept, four new added), `#nerospace:suits/pieces` and the per-slot tags.
- Recipes: the sixteen `oxygen_suit_*` recipe files stay. Tier 1 results are now `suit_*`. The twelve rad-lining smithing recipes install the lining on `suit_*` and still set `nerospace:rad_lining`.

## Armour, assets, inventory tick, recipes

- **1.21.5+** armour is a plain `Item` whose properties call `humanoidArmor`. The Pathfinder piece does the same and sets durability to 100,000 so one hit cannot break it. Breach is the virtual durability (material multiplier × the vanilla slot factor) minus one.
- **1.21.2–1.21.4** armour is `ArmorItem(material, type, properties)`. `SuitPieceItem` extends `ArmorItem` on those lines.
- **1.21.1** has no equipment-asset component. The 1.21.1 registration still needs the legacy `ArmorMaterial` holder constructor. The shared texture is `textures/entity/equipment/*/suit.png`, copied from the Tier 1 sheet. Per-frame tint is the documented fallback and is not a separate asset on that line.
- **1.21.2+** equipment assets: `assets/nerospace/equipment/suit.json`. One asset for the first pass. Per-frame asset swapping via the equippable component is recorded as follow-up; the item id is one, the model is one.
- `inventoryTick` is ` (ItemStack, Level, Entity, int, boolean)` before 1.21.5 and `(ItemStack, ServerLevel, Entity, EquipmentSlot)` from 1.21.5. Conversion does not use it. It runs from the existing server player tick, which is the first server tick a stack spends in a player's inventory, and it never runs for a client world. Armour stands, mobs and chests are not scanned.
- Vanilla `crafting_transmute` is not used. 1.21.1 does not have it, and the shaped Tier 1 recipes do not need to copy components (they create a new Mk I piece). Frame upgrades that must keep enchantments go through the Suit Fabricator, which copies the stack. The old Tier 2 / Thermal / Cryo recipe ids now use the `nerospace:suit_upgrade` serializer (`suit.SuitUpgradeRecipe`, registered by `suit.SuitRecipes`). The JSON is a vanilla shaped body plus `"frame": <Mk number>` or `"weave": "<id>"`; the shaped part is decoded by vanilla's shaped serializer and wrapped. `oxygen_suit_t2_<piece>` takes a legacy T1 or Pathfinder piece and gives the same piece at Mk II; `oxygen_suit_heat_<piece>` / `oxygen_suit_cold_<piece>` take a legacy T2 or Pathfinder piece and install the Thermal / Cryo weave. The grid piece is copied (a legacy piece goes through `SuitTicker.convert` first), so enchantments, name, trim, durability and the rest of the loadout are kept. `SuitUpgradeRules` refuses (no result) a piece already at or above the frame, a missing or taken weave slot, or a weave the slot rules reject. Serializer per line: JSON + buffer before 1.20.2; `Codec` + buffer for 1.20.2-1.20.4; `MapCodec` + `StreamCodec` from 1.20.5 (interface until 1.21.11, the `RecipeSerializer` record from 26.1). The legacy-recipe rewrite in `stonecutter.gradle` needs no change: it converts the key lists to object form below 1.21.2 and the result to `item` (dropping the preview components) below 1.20.5, and leaves `frame` / `weave` alone.

## Movement checks

Vanilla kicks a floating player with `multiplayer.disconnect.flying` from the airborne counters (`aboveGroundTickCount`, `aboveGroundVehicleTickCount`) and rejects a move with "moved too quickly" when the packet's squared distance beats `100.0F` (`300.0F` while fall-flying) per packet. `MovementAllowance` is the tested service: off unless flight or EVA granted it for that player, keyed weakly by the player object with no identifier. `mixin.ServerGamePacketListenerSuitMixin` (common mixin config, every loader) hooks both checks only while a grant is live; with no grant both handlers return vanilla's own values.

- **Flying kick.** `@Inject` at the head of `ServerGamePacketListenerImpl.tick()` (`require = 0`) zeroes both counters while the grant is live, so the kick branch never sees more than one tick of hover, and a grant that ends mid-air resumes from zero rather than from a stale count. 1.21.11 and later call vanilla's public `resetFlyingTicks()`; 1.20 to 1.21.10 write the two fields through `@Shadow` (both `private int`, same names, javap-checked on every Fabric line plus Forge 1.20.1 and NeoForge 1.20.2). The kick itself sits in `tick()` up to 1.21.8 and in `tickPlayer()` (called from `tick()`) from 1.21.10; the head of `tick()` runs before both.
- **Moved too quickly.** `@ModifyConstant` on the `100.0F` float (`require = 0`) raises the non-elytra threshold to the grant's speed cap plus 0.05 blocks, squared, and never lowers it (`MovementAllowance.tooQuicklyThreshold`). The constant is in `handleMovePlayer` from 1.20 to 26.2 and in `handlePlayerPositionChange` on 26.3 (a Stonecutter block picks the method). The elytra `300.0F` constant, vehicle moves (`handleMoveVehicle`) and the "moved wrongly" correction are not touched.

| Cells | Flying kick | Moved too quickly |
|-------|-------------|-------------------|
| 1.20 – 1.21.10, all loaders | hooked: `tick()` head, `@Shadow` counters | hooked: `handleMovePlayer` `100.0F` |
| 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, all loaders | hooked: `tick()` head, `resetFlyingTicks()` | hooked: `handleMovePlayer` `100.0F` |
| 26.3, all loaders | hooked: `tick()` head, `resetFlyingTicks()` | hooked: `handlePlayerPositionChange` `100.0F` |

No cell is left unhooked by design. The bytecode was read on Fabric 1.20, 1.20.1–1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1, 26.2, 26.3, Forge 1.20.1 and 26.3, and NeoForge 1.20.2 and 26.3; the other cells share those Minecraft jars. The injectors are applied at runtime, so a hook that misses on some cell leaves vanilla behaviour in place and is only visible in a dedicated-server test. The `@Shadow` fields are the one part that is not `require = 0`: they were confirmed present on every line that uses them. Suit flight itself still zeroes fall distance and sets velocity on the server.

## Advancement criteria

`AdvancementProgress` stores the time a criterion was obtained under the criterion's name. That map has been the save format since advancements existed, and nothing in 1.21.1 through 26.3 replaced it. Keeping `has_suit`, `has_thermal_suit` and the other names keeps a completed advancement completed. The conditions now also accept the new items through an extra OR criterion, so a player who never had the old suit can still earn the step.

## Numbers used

The brief's first-pass table, locked by the owner. Worked cruise at 60 FE/t × max(g, 0.25), Mk IV with two Power Cells (1,000,000 FE) before the 3% reserve:

- Earth 1.0 g: 60 FE/t, about 16,166 ticks, about 13.5 minutes.
- Mars 0.38 g: about 23 FE/t, about 35 minutes.
- Luna, floored at 0.25 g: 15 FE/t, about 54 minutes.

Oxygen: bare 300 / drain 30, suit 900 / drain 3, tank +450 (max 2), reclaimer ×0.67 (max 2, floor ×0.5), hazard ×4. A legacy suit with no modules is still 900 and 3.
