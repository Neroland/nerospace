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
- **Items.** `methane_bucket` is a steel pail with a dark amber surface. `titan_compass` keeps the destination-compass case and has its own face: orange haze, a cream north arrow and a ringed pivot. `tholin_resin` is a glossy amber-brown drop.
- **Neroland Core.** The clathrate ore lives in Core, so its two textures are drawn here and written into Core with `--core-out <Core textures folder>` (`--out DIR` puts them in `DIR/core`): `block/clathrate_ore.png` in Core's ore style (fine-grained pale ice host, four amber bubble blebs) and `item/methane_clathrate.png` in Core's raw-item style (a small lump with a rim of its own hue, no ink outline).
- **Sky.** `sky/titan_saturn.png` is 256x256 and carries its own colour, like Jupiter. The globe is only 0.40 of the quad's half-size (Jupiter is 0.92) because the rings reach 0.91, so a body `size` about 2.3 times the disc you want gives that disc. The system leans 12 degrees and the rings open about 15 degrees; limb darkening, the light from the upper left and the ring shadow are baked in. Keep `phases` off and leave out `nightShade` and `limbGlow`: those overlays are cut for a disc that fills the quad and would cover the rings. `sky/titan_sun.png` (128x128, white, tint it in the profile) is a small core in a wide soft bloom with no hard disc. `sky/titan_haze.png` (512x512, tileable both ways, warm grey, alpha 0.22 to 0.75) is a haze deck for `cloudLayer.texture`. `sky/square/` holds the flat variants of Saturn and the sun for the square body style.
- **Open.** None of the art has been checked in game.

## Out of scope for 2.7.0

Nothing Titan-related is out of scope.
