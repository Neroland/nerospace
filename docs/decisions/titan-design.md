# Titan (2.7.0) — shared design spec

Titan, Saturn's largest moon, joins the worlds in 2.7.0 alongside the Pathfinder Suit. This file is the contract between the
code pass and the art pass: ids and texture paths below are fixed; numbers are first-pass and tunable.

## The world

- Dimension `nerospace:titan`, appended after Europa everywhere a world list is ordered (planet list, Star Guide, compass,
  quests, advancements, link snapshots, demo outposts, gallery shots). Append-only: no reordering of existing worlds.
- Unlock: rocket Tier 4, the same gate as Europa (Core `DEEP_SPACE`).
- Gravity ~0.14 (planet default; the existing low-gravity biome tags still apply).
- Airless for breathing (nitrogen-methane atmosphere, no oxygen): suits and oxygen work as on every other world.
- **Frigid cold** (−180 °C): needs Cryo or Adaptive Weave, like Glacira and Europa's surface.
- **Thick atmosphere** — Titan's signature, and what makes it different from every airless world:
  - dense orange haze fog: short, warm fog distance, no stars by day, Saturn a dim banded disc with its rings through the haze;
  - falling is slow: falling entities have a capped terminal velocity in the open air, so long falls do little damage
    (pure rule, unit-tested; the Glide Fins and Jump-Jet feel strong here, Flight Harness still floors at 0.25 g cost);
  - sound and particles are muffled/tinted where cheap; no gameplay hazard from the atmosphere itself.
- Weather: **methane rain** (slow, heavy drops, orange-grey) as the world's event; optional secondary **haze storm**.
- Clock: a long, dim day (Titan's day is ~16 Earth days; use the planet-clock system with a slow phase).

## Methane lakes

- A real fluid on every loader, built the same way as the existing rocket-fuel fluid (`fluid/ModFluids`, `platform/FluidFactory`,
  the loader fluid factories): fluid `nerospace:methane` / `nerospace:flowing_methane`, liquid block `nerospace:liquid_methane`,
  bucket `nerospace:methane_bucket`. Dark, glassy, slightly amber; low viscosity; no fire; does not freeze.
- Lakes and seas generate in the polar lowlands (the northern seas are big — a "Kraken"-style sea biome, plus smaller lakes),
  with shores of `methane_frost`.
- Uses: Universal Pipes and Fuel Tanks can move/store it; the Fuel Refinery and/or Combustion Generator accept methane as a
  fuel input where that is a small, clean addition (follow how rocket fuel / fuels are already registered). Swimming in it is
  frigid cold exposure without Cryo/Adaptive Weave.
- Contacting it with water-based fluids does nothing special (no lava-style interactions).

## Blocks (ids fixed; all `nerospace:`)

| id | look | notes |
|---|---|---|
| `titan_ice` | grey-blue water-ice "bedrock", hard as stone | the crust under everything; stone-like mining |
| `tholin_sand` | orange-brown organic sand, fine grain | falls like sand; dune fields |
| `tholin_sandstone` | compacted tholin, layered | under dunes; craftable from tholin_sand |
| `methane_frost` | pale, faintly glassy frost on dark ice | lake shores; slippery (friction like ice) |
| `cryolava_rock` | dark grey-green cryovolcanic rock with frozen flow lines | around cryovolcano fields |
| `liquid_methane` | the fluid's block | see above |

Items: `methane_bucket`, `titan_compass` (creative-only compass like `europa_compass`).
Ores: no new ores (ores live in Neroland Core). Titan generates existing Core ores where they fit.

## Biomes (ids fixed; `nerospace:`)

`titan_dunes` (equatorial tholin dune seas), `titan_methane_seas` (polar seas + shores), `titan_ice_plains`
(mid-latitude ice and frost), `titan_cryovolcanic_fields` (cryolava rock, vents). Hazard/biome tags like Europa's.

## Textures (art pass; paths under `assets/nerospace/textures/`)

- `block/titan_ice.png`, `block/tholin_sand.png`, `block/tholin_sandstone.png`, `block/tholin_sandstone_top.png`,
  `block/methane_frost.png`, `block/cryolava_rock.png`
- `block/methane_still.png` + `.png.mcmeta` (animated 16×N, frametime 2–3), `block/methane_flow.png` + `.png.mcmeta`
  (32×N flow strip like vanilla water flow)
- `item/methane_bucket.png`, `item/titan_compass.png`
- Sky: follow the existing `assets/nerospace/sky/<world>.json` + `textures/sky/` set for Europa — Saturn disc with rings
  (`sky/titan_saturn.png`), a small hazy sun, and whatever haze/overlay textures the sky profile format supports.
  Added by the art pass: `sky/titan_sun.png` (the sun's `texture`), `sky/titan_haze.png` (a `cloudLayer` texture) and
  the square-style variants `sky/square/titan_saturn.png`, `sky/square/titan_sun.png`.
- Generator: `tools/gen_titan_art.py` (Pillow, seeded, additive-only unless `--force`).

## Expanded scope (owner, 2026-11-27): everything Titan is in 2.7.0

### Neroland Core 1.26.0 (owner, 2026-11-27: Core changes are in scope)
Titan's ore lives in Neroland Core, like every other Nero ore:
- `nerolandcore:clathrate_ore` — methane-hydrate ore set in Titan ice (pale grey-blue ice with trapped amber bubbles).
  Drops `nerolandcore:methane_clathrate` (fortune-affected like other raw drops); Silk Touch keeps the block.
- `nerolandcore:methane_clathrate` — the raw drop (a chunk of methane-laden ice).
- Core tags: `c:ores/clathrate`, `c:ores_in_ground/...` per Core's convention, `c:raw_materials/clathrate` (or Core's
  existing naming for raw drops), highlight tags, lang, loot, textures (Core repo; art by the Titan art pass).
- Core does not generate it; Nerospace generates it in `titan_ice` on Titan (as with the other ores that moved to Core).
- Nerospace pins Core 1.26.0. Release order: Core 1.26.0, then Nerospace 2.7.0.
- Nerospace references these by id in data (worldgen, recipes, loot, trades, tags). Java code that needs them looks them
  up by id until the pin bump lands, so Nerospace keeps compiling against 1.25.0 in the meantime.

These replace the earlier Nerospace-side `clathrate_ice` block and `methane_clathrate` item: **do not register those in
Nerospace.**

### Titan resources (planet materials, not ores)
Ores live in Neroland Core and a new ore would force a Core release first, so Titan's resources follow Europa's
precedent (Deuterium Ice is a Nerospace planet block, not an ore):

| id | what | notes |
|---|---|---|
| `nerolandcore:clathrate_ore` (Core) | see "Neroland Core 1.26.0" | Nerospace generates veins in `titan_ice` |
| `nerolandcore:methane_clathrate` (Core) | the raw drop | refines to methane (fluid) in the Fuel Refinery or a machine that already melts/refines items; a clean data hook only |
| `tholin_resin` (item) | sticky orange-brown organic resin | from grinding `tholin_sand` in the Nerosium Grinder (existing grinder recipe format); used in at least one useful recipe (e.g. an insulating component, a Titan building block, or an alternative binder) |
| `tholin_bricks`, `tholin_brick_stairs`, `tholin_brick_slab`, `tholin_brick_wall` | Titan building set from tholin sandstone | stonecutter recipes like Europa's ice bricks |
| `titan_ice_bricks`, `cut_titan_ice` | building set from titan_ice | as Europa's `europa_ice_bricks` / `cut_europa_ice` |

### Creatures (two, plus spawn eggs)
Follow Europa's fauna exactly (`world/planet/europa/entity/*`, `client/*Model`, `EuropaFaunaRules`, spawn rules, spawn eggs,
renderers registered per loader, loot):
- `methane_skimmer` — a flat, long-legged lake glider that skates on the methane surface (like a water-strider niche, own
  design): passive, drops `tholin_resin` occasionally; spawns on `titan_methane_seas` shores/surface.
- `dune_drifter` — a slow, wind-borne puffball/kite creature that drifts low over the tholin dunes in the thick air
  (uses the slow-fall atmosphere): passive, drops a little `methane_clathrate`; spawns in `titan_dunes`.
Textures `textures/entity/titan/methane_skimmer.png`, `textures/entity/titan/dune_drifter.png` (sizes match the model UV
layouts the code pass writes — the code pass records the exact texture size in this file), spawn egg colours in code.

#### Creature UV layouts (code pass, fixed 2026-11-28)

Both sheets are **64x64**, standard box UV (each cube's island is `2*(w+d)` wide and `d+h` tall from its offset).
No `_glow` sheets: both renderers draw without a glow layer.

- `entity/titan/methane_skimmer.png` (64x64): body (0,0) 10x2x14 → island 48x16; head (0,16) 6x2x4 → 20x6;
  dorsal vane (24,16) 8x4x1 → 18x5; leg (0,24) 1x12x1 → 4x13, shared by all four legs; foot pad (8,24) 3x1x3 → 12x4,
  shared by all four pads. Look: dark amber-brown carapace, pale frosted pads, a thin translucent-looking orange vane.
- `entity/titan/dune_drifter.png` (64x64): puff (0,0) 10x10x10 → island 40x20; kite membrane (0,20) 14x1x14 →
  56x15; tendril (0,36) 1x8x1 → 4x9, shared by all three. Look: tholin-orange puffball, a paler banded kite, dark tendrils.

#### Extra textures the code pass needs (appended 2026-11-28)

- `item/methane_skimmer_spawn_egg.png`, `item/dune_drifter_spawn_egg.png` — the spawn eggs use their own item
  textures, like `item/shell_skater_spawn_egg.png` (they are not tinted vanilla eggs).

### Villager culture
A Titan culture for the alien villagers (`village/AlienTrades`, the culture tables and their data files, the culture's
outfit/texture if cultures have one): trades methane buckets, tholin resin, clathrate, Titan building blocks and the
Titan-appropriate suit helmet (Cryo Weave preinstalled, through `SuitTrades.decorate`). Village/structure placement only if
Europa's culture has one; otherwise the culture is reachable the same way other cultures are.

### Terraforming
Like Europa: Titan can be terraformed (surface conversion, warmth) but never becomes breathable. A `TitanTerraform`
mirroring `EuropaTerraform`: tholin dunes settle to soil-like ground, methane lakes stay (they are the world's identity).

### Extra textures (art pass)
Core repo (`../neroland-core`, `common/src/main/resources/assets/nerolandcore/textures/`): `block/clathrate_ore.png`,
`item/methane_clathrate.png` — in Core's existing ore/raw-item style (look at the ores that moved from Nerospace).
Nerospace:
`block/tholin_bricks.png`, `block/titan_ice_bricks.png`, `block/cut_titan_ice.png`,
`item/tholin_resin.png`, `entity/titan/methane_skimmer.png`, `entity/titan/dune_drifter.png`
(entity sheets: wait for the code pass to record the UV size below, or match the default sizes it states).

## Art

All Titan art is drawn by `tools/gen_titan_art.py` (Pillow, numpy for the sky; seeded from the asset name; additive unless `--force`). Edit the script and re-render; do not paint the PNGs by hand. `--out DIR` renders a review copy, `--only block,fluid,item,sky,entity` limits the sections.

- **Palette.** Tholin orange-brown, grey-blue water ice, dark amber methane, pale Saturn gold. No cyan or white ice: that is Europa and Glacira.
- **Blocks.** `titan_ice` is a chunky stone body with hairline fractures and no sparkle. `tholin_sand` is fine grain with a faint diagonal ripple. `tholin_sandstone` is strata of one to three rows with three cross-bedded (sagging) layers, a light cap row and a dark foot row; `tholin_sandstone_top` is the smooth compacted face with a few pits. `methane_frost` is pale frost over dark ice showing through in ragged patches, with a few short diagonal glints. `cryolava_rock` carries three ropy flow lines a tile, each a dark groove under a lit ridge. `tholin_bricks` is four courses of 8x4 bricks, `titan_ice_bricks` two courses of 16x8 sawn blocks, `cut_titan_ice` one bevelled slab with an inset line.
- **Methane.** `methane_still.png` is 16x256: 16 frames of 16x16, `frametime` 3, interpolated (a 48-tick loop). Thin broken ripple crests drift diagonally over broad dark swells. `methane_flow.png` is 32x512: 16 frames of 32x32, `frametime` 2, not interpolated; the pattern repeats every 16 pixels both ways and slides down one pixel a frame. This is the vanilla flow layout, not the 16-wide strip `rocket_fuel_flow.png` uses. Alpha is 196 to 226 of 255, so the fluid must render on the translucent layer; drawn on a solid layer it is opaque and near black.
- **Items.** `methane_bucket` is a steel pail with a dark amber surface. `titan_compass` keeps the destination-compass case and has its own face: orange haze, a cream north arrow and a ringed pivot. `tholin_resin` is a glossy amber-brown drop. `methane_skimmer_spawn_egg` (carapace brown, amber spots) and `dune_drifter_spawn_egg` (puff orange, kite-cream spots) use the family's spawn-egg silhouette.
- **Neroland Core.** The clathrate ore lives in Core, so its two textures are drawn here and written into Core with `--core-out <Core textures folder>` (`--out DIR` puts them in `DIR/core`): `block/clathrate_ore.png` in Core's ore style (fine-grained pale ice host, four amber bubble blebs) and `item/methane_clathrate.png` in Core's raw-item style (a small lump with a rim of its own hue, no ink outline).
- **Sky.** `sky/titan_saturn.png` is 256x256 and carries its own colour, like Jupiter. The globe is only 0.40 of the quad's half-size (Jupiter is 0.92) because the rings reach 0.91, so a body `size` about 2.3 times the disc you want gives that disc. The system leans 12 degrees and the rings open about 15 degrees; limb darkening, the light from the upper left and the ring shadow are baked in. Keep `phases` off and leave out `nightShade` and `limbGlow`: those overlays are cut for a disc that fills the quad and would cover the rings. `sky/titan_sun.png` (128x128, white, tint it in the profile) is a small core in a wide soft bloom with no hard disc. `sky/titan_haze.png` (512x512, tileable both ways, warm grey, alpha 0.22 to 0.75) is a haze deck for `cloudLayer.texture`. `sky/square/` holds the flat variants of Saturn and the sun for the square body style.
- **Hazeborn.** `entity/alien_villager_hazeborn.png` and `_glow` use the shared 64x64 villager layout (head 0,28; body 0,0; shoulder piece 44,0; arm 44,8; leg 44,24). A padded dusk-brown hood with a frost-rimed face opening, amber eyes, a dark breather mask with an amber canister, a haze-orange quilted robe under an insulated yoke, rimed cuffs, hem and boots, and an amber methane lamp as the shoulder piece. The glow sheet holds the eyes, the canister, the belt clasp and the lamp.
- **Creatures.** Both sheets are 64x64 and follow the islands recorded under "Creature UV layouts"; neither has a glow sheet. `entity/titan/methane_skimmer.png`: dark amber-brown carapace with the head end at the top of the body island, a pale centre ridge, cross seams and four amber spots, wide-set pale eyes, an orange ribbed vane, legs that frost over towards the foot and pale frosted pads. `entity/titan/dune_drifter.png`: tholin-orange puff shaded at the corners, pale tufts, two dark eyes on the front face, a paler kite banded in diamonds with dark spars, dark tendrils with amber tips. Every pixel is opaque, so the vane and kite only look thin; they are not translucent.
- **Open.** None of the art has been checked in game.

### Art progress (2026-11-28)

- **Done and viewed** (upscaled contact sheets, tiled 3x3 where it tiles, paper dolls for the skins; nothing seen in game): every texture in the lists above, the two Neroland Core textures (written into `../neroland-core`), the Hazeborn skin and glow, and the two creature skins. The creature sheets were checked against the model islands: every face of every cube is painted and nothing is painted outside an island.
- **Unsure.** The methane flow strip uses 32x32 frames as this spec asks; `rocket_fuel_flow.png` uses 16x16 frames, so check the fluid renderer treats both the same. The methane textures are translucent and need the translucent render layer on every loader. The flow body pattern is a little busy and may want calming once seen moving. `titan_saturn` assumes the profile draws it without phases or night shade (see Sky above). The Dune Drifter's kite and the Skimmer's vane are painted on one-pixel-thick boxes; if either renderer culls back faces they still show from both sides, but check the kite's underside reads from below.

## Out of scope for 2.7.0

Nothing Titan-related is out of scope.

## Progress (paused 2026-11-27)

Code pass, first session. **No source, data or asset file was created or changed yet.** The session went on reading
the codebase and absorbing three scope changes (expanded scope, Core 1.26.0 ore, stable 2.7.0). Everything below is
the plan and the facts found, so the next session can start writing at once.

### Done
- Survey of every Europa touchpoint (Java, data, tests, loaders). See "Touchpoints" below.
- Art check: these textures are already on disk: `block/{titan_ice,tholin_sand,tholin_sandstone,tholin_sandstone_top,
  methane_frost,cryolava_rock,cut_titan_ice,tholin_bricks,titan_ice_bricks,methane_still(+mcmeta),methane_flow(+mcmeta)}`,
  `item/{methane_bucket,tholin_resin,titan_compass}`, `sky/{titan_saturn,titan_sun,titan_haze}`. Not on disk yet:
  `entity/titan/*`, villager culture sheets.

### Partly done
- Nothing is half-written.

### Not started (all of it)
TitanContent/TitanPlanet/TitanNumbers/TitanTerraform, methane fluid on 3 loaders, worldgen, sky, data, creatures,
culture, atmosphere rule, weather, tests, wiki, changelog, handover, smoke.

### Creature texture sizes
Not fixed yet. Planned default: **64x64** for both `entity/titan/methane_skimmer.png` and `entity/titan/dune_drifter.png`,
the same as Europa's Shell Skater. The next session records the exact UV islands here.

### Decisions and facts for the next session
- **Worldgen template:** clone Mars's own noise stack (`noise/mars/*`, `density_function/mars/*`, `noise_settings/mars.json`)
  to `titan/` in base resources **and** in `resources-26.3/` (26.3 uses `amplitude_modifiers`/`base_octave`,
  `gradient`/`left`/`right`, `material_rule`, string block states, an `aquifers` object). Glacira's vanilla router
  would copy the Overworld's terrain shape. Methane seas: `default_fluid` = `nerospace:liquid_methane` with aquifers on
  (base `aquifers_enabled: true` + router `barrier`/`fluid_level_*`/`lava`; 26.3 `aquifers` object like Glacira's).
  Aquifers put lava below Y -54. Accept that or raise the floor. `stonecutter.gradle` `legacyWorldgen` rewrites
  dimension_type/biome/noise_settings for <26.1 automatically. 26.3 also needs overlays for biomes, features
  (`worldgen/feature/`), some placed features, loot tables (`condition` object, `rolls` int) and advancement
  `worlds/titan/block.json` (`match_block`).
- **Core ore:** use `nerolandcore:clathrate_ore` / `nerolandcore:methane_clathrate` by id only (data, plus
  `BuiltInRegistries.ITEM.getOptional(Identifier.parse(..))` in Java). Do not register Nerospace versions. Do not touch
  `gradle.properties`.
- **Fog distance:** the sky profile `fog.start/end` sets colour only; nothing sets fog distance today. Before using the
  `minecraft:visual/fog_start_distance` / `fog_end_distance` environment attributes, check the ids exist on 1.21.11 and
  26.x (scan the client jar with a temporary init-script task). A wrong attribute id breaks the whole dimension type.
- **Terminal velocity:** players move on the client, so a server-side velocity cap does not slow a player's fall. Plan:
  pure `ThickAtmosphereRules` (cap vy at -0.30 b/t, cap fallDistance at 6 blocks). Called every tick from
  `GravityManager.tick` for planet levels with thick air (non-living entities and mobs: velocity; players: fallDistance).
  Skip when `MovementAllowance.active(player)`, when the `SuitFlight.live(player)` mode is not GROUNDED, in fluid,
  on climbables and while elytra-gliding. A client velocity cap for the local player needs a client tick seam (there is
  one per loader: `NerospaceFabricClient`, `NeoForgeClientSetup`, `ForgeClientSetup` client ticks). fallDistance is a
  float before 26.x and a double on 26.x (version guard).
- **Weather:** append `WeatherEvent.METHANE_RAIN`. It is persisted by name, so appending is safe. Exhaustive switches need
  a case in `OxygenHud`, `AmbientParticle`, `client/ui/Glyphs`, `client/ui/PlanetCard` and `WeatherAmbience`. Skip the
  haze storm, which the spec marks optional.
- **Methane fluid:** add `createMethaneSource/createMethaneFlowing` to `platform/FluidFactory`, implement them in
  `FabricFluidFactory` (new `fabric/.../fluid/MethaneFluid` like `RocketFuelFluid`), `NeoForgeFluidFactory` (FluidType
  `methane`, density ~450, viscosity ~300, plus the <1.21 initializeClient branch) and `ForgeFluidFactory` (<26.1 client
  extension). Register client fluid models in `NerospaceFabricClient.registerFluidRendering`,
  `NeoForgeClientSetup.onRegisterFluidModels` / `onRegisterClientExtensions` and `ForgeClientSetup.onBakeFluidModels`.
  Fluids go in `ModFluids` (appended); the block and bucket go in TitanContent.
- **Fuel hooks:** there is no data-driven fuel or refining hook (Refinery and Combustion Generator are hard-coded). Plan:
  a shapeless recipe, 4 `nerolandcore:methane_clathrate` + bucket = `methane_bucket`. Add no Java fuel entry. Guard the
  Fuel Tank pump so it sends only rocket fuel to a rocket: today it pumps whatever fluid a pipe put in the tank.
- **Grinder:** append a `GrinderRows.TITAN` list (`nerospace:tholin_sand` -> `nerospace:tholin_resin`, and the Core
  clathrate ore -> methane clathrate). Iterate it in `GrinderRecipes.all()` and `find()`.
- **Culture:** append `AlienVillager.Planet.TITAN("hazeborn")` (stored by ordinal, so append only), a
  `VillagerCultures.HAZEBORN` culture, `AlienTrades.HAZEBORN` with its table, `AlienBuild` and renderer switch cases.
  `suit/*` may not be edited, so `SuitTrades.decorate` cannot learn the new id. In `AlienTrades.resolve`, pass FROSTBOUND's
  id for the Hazeborn culture so the helmet gets Cryo Weave. Villager sheets
  `entity/alien_villager_hazeborn.png` + `_glow.png` must be added to the art list.
- **Creatures:** both extend `TerraformLivestock`, are registered in TitanContent, and get renderers through
  `GreenxertzCreatureRenderer` from one `TitanEntityRenderers.registerAll` called in `ClientEntityRenderers`. Also needed:
  `ModEntityAttributes`, `ModSpawnPlacements`, `FaunaStats`, `#nerospace:native_fauna`, loot
  `loot_table/entities/*` (+26.3 overlay), spawn eggs in the ModItems spawn-egg list. For the Skimmer, use
  `canStandOnFluid` on methane (check that the signature is the same on all lines).
- **Ordered world lists to append Titan to:** `Planets.ALL`, `api/NerospacePlanets`, `ModDimensions.TITAN_LEVEL`,
  `rocket/Destinations` (TITAN = 9), `RocketTier` Tier 4 list, `TerraformTables`, `StarGuide` (new chapter after
  worlds_europa; freeze test), `WorldsProgress`, `link/WikiLibrary`, `NerospaceConfig` `weather.titan.enabled`,
  `PlanetAccents`, `WeatherAmbience`, `GallerySkyStates`, `NerospaceDemoModule.OUTPOSTS`,
  `GalleryCaptureClientGameTest.SHOTS` (`titan_methane_sea`), `DemoWorldClientGameTest` list, `ModCreativeTab`,
  `ModRegistries` (`TitanContent.init()` after `EuropaContent.init()`), and the tests that pin these lists
  (`PlanetTraitsCompatTest`, `DestinationListTest`, `DestinationGateSyncTest`, `RocketTierDefaultsTest`,
  `PlanetAccentsTest`, `GallerySkyStatesTest`, `ConfigSchemaCompatTest`, `StarGuideLayoutFreezeTest`,
  `StarGuideSnapshotCountTest`, `AlienVillagerPlanetOrdinalTest`, `SkyAssetsTest`, `TerraformTablesTest`).

### Last compile
2026-11-27: `:neoforge:26.3:compileJava :fabric:1.20.1:compileJava` passed (BUILD SUCCESSFUL, 0 errors) on the unchanged
tree, which is this pass's baseline. Nothing from Titan was compiled, because nothing from Titan has been written yet.

### Notes from the art pass for the code pass (2026-11-27)
- Sky: reference `nerospace:textures/sky/titan_sun.png` as the sun (tint it in the profile) and `nerospace:textures/sky/titan_haze.png` as `cloudLayer.texture`.
- Saturn: the globe is 0.40 of the quad's half-size (rings reach 0.91), so the body `size` must be about 2.3× the wanted disc. Keep `phases` off and leave out `nightShade` and `limbGlow` — shading and the ring shadow are baked in.
- Methane flow strip uses 32×32 frames (rocket fuel's is 16×16) — check the fluid renderer copes; methane needs the translucent render layer on every loader or it draws opaque and near black.
- Still to draw: creature skins `entity/titan/methane_skimmer.png`, `entity/titan/dune_drifter.png` (decide whether the renderers want `_glow` sheets like Europa's), and a Titan villager culture skin if cultures have one (Europa's is `alien_villager_brinekin.png` + `_glow`).

## Progress (code pass, 2026-11-28)

Everything in the spec and the expanded scope is written; see `docs/HANDOVER-2.7.0.md` "Titan" for the summary and
`docs/SMOKE-2.7.0.md` "Titan" for the in-game checks. Nothing has been run in game.

- Creature sheets fixed at 64x64; the islands are under "Creature UV layouts". No glow sheets.
- Fog distance lives on the Titan **biomes** (`minecraft:visual/fog_start_distance` 6, `fog_end_distance` 72,
  `sky_fog_end_distance` 96), not the dimension type: `SkyAssetsTest` forbids fog distances in dimension types. The
  three ids were confirmed in the 1.21.11 and 26.3 client jars (`EnvironmentAttributes`).
- Methane translucency: explicit translucent layer on 1.20–1.21.5 (all loaders); none on 1.21.6–1.21.11 (the API
  changed and was not verified); 26.x takes the layer from the sprites.
