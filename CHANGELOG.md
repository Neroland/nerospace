# Changelog

All notable changes to **Nerospace** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [2.27.0] - 2027-01-01

### Added

- The rocket screen has a **Bring** list next to what a world needs: what to pack for the chosen trip, ticked off against
  your inventory, with the reason for each item when you point at it. It counts the Rocket Fuel Canisters you need to
  fly home. It is only advice and never stops a launch.
- A **Packing** chapter in the Star Guide: what to take on a first flight, to a new station and to an airless world.
- The **Grand Launch Complex**, an optional 7x7 launch pad with a Launch Gantry. It launches the same rockets as the 5x5
  Heavy Launch Complex, but a Fuel Tank and a Launch Controller fill the rocket twice as fast. Every pad you have
  already built keeps working, and no rocket needs the bigger one.
- The Launch Controller builds the 7x7 too, and its tier buttons say what each pad is.
- `/nerospace gallery` shows a Grand Launch Complex.

### Changed

- Needs Neroland Core 1.44.0.

### Fixed

- A launch pad bigger than 5x5 counts as a Heavy Launch Complex wherever its Launch Gantry stands on the edge. Before, it
  depended on which part of the pad the game looked at first.

## [2.26.0] - 2027-01-01

### Added

- Rocket launches, landings on other worlds and satellites count towards NeroTrophies' Trophy Seasons: three season
  challenges.

### Changed

- Needs Neroland Core 1.42.0.

## [2.25.5] - 2027-01-01

### Fixed

- A rocket takes power at its launch pad. Batteries and Universal Pipes beside or under any block of the pad now charge
  the docked rocket, as they already did for fuel and oxygen. Until now only a Launch Controller could.

### Changed

- The rocket screen's power gauge says where the power comes from, and that a launch doesn't need it.
- Builds against the latest NeoForge for Minecraft 26.1.2, 26.2, 26.3 and 26.4.1.

## [2.25.4] - 2027-01-01

### Fixed

- Universal Pipes carry fluids to and from the machines of the other Neroland mods. A NeroAgriculture Bioreactor
  emptied its Nutrient into the pipes, but the pipes never gave it to the Grow Beds, so it seemed to disappear.
  Nutrient that is still in your pipes flows to the beds by itself after the update.
- A pipe line no longer loses fluid or gas where pipes with Capacity Upgrades meet pipes without them.
- What a pipe line holds is saved for every pipe, also where the line crosses into another chunk.

## [2.25.3] - 2026-12-31

### Fixed

- The Ground Station opens again in places where it has no world to work on, such as the Nether or a space station
  without a Control Room. It did nothing there; now its screen says what is missing.
- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

### Changed

- Builds against the latest NeoForge for Minecraft 26.4.1.

## [2.25.2] - 2026-12-31

### Fixed

- The Suit Fabricator and the Suit Dock take power again. Batteries, generators and Universal Pipes next to them did
  nothing, on every Minecraft version and mod loader.
- A Solar Wing gives its power to a rover parked beside it, and to pipes and machines that draw power by themselves.

## [2.25.1] - 2026-12-30

### Fixed

- Pressing the Survey Scanner key on a server without NeroSpace no longer crashes the game on NeoForge.
- NeoForge servers no longer send NeroSpace data to players who joined without the mod.
- Crash reports no longer blame NeroSpace when another mod stops the game from loading.

### Changed

- Requires Neroland Core 1.41.1.
- Builds against NeroEconomy 0.16.0 and the latest Forge versions.

## [2.25.0] - 2026-12-28

### Changed

- Block textures have new shading and are a little brighter. Every block keeps its own colours.
- Alien Bricks, Cracked Alien Bricks, Alien Tile and the Alien Pillar are redrawn in more detail: raised bricks with lit
  and shaded edges, real cracks and chipped corners, floor slabs with an engraved square, and a fluted pillar in the same
  teal as the rest.
- Most natural blocks (rock, ice, soil, sand, crystals, lichen, logs and vines), see-through glass, the Alien Lamp and the
  Alien Crystal Block look the same as before.
- The block pictures in the wiki show the new shading.
- Ores match the rock they are in. Nerosteel deep down shows deepslate, Nerosium on the Moon shows anorthosite or lunar
  basalt, Hematite in martian sandstone shows its layers, and so on for every ore that generates in more than one rock.
  This needs newly generated chunks: ores that are already in your world keep the look they had, and so do ores you place.
- Requires Neroland Core 1.40.0.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check`).
- For contributors: the alien bricks, tile and pillar are drawn by `tools/gen_textures.py` (`--alien --force` repaints only
  them), and `tools/render_blocks.py` now shows a 32x32 texture whole.
- For contributors: the Run, Debug and Server tasks in the workspace now build the Neroland mods they need before the game
  starts, through `tools/launch.py`, and the Fabric jars Gradle asks for whichever loader you start. They also cover
  Minecraft 26.4.1.

## [2.24.0] - 2026-12-26

### Added

- **Satellites.** Craft a Satellite Frame, give it a payload and launch it with a Cargo Rocket, which flies home again
  afterwards. A satellite works for 14 Minecraft days, and you can refuel it before it burns up.
  - The **Survey Satellite** counts the ore in every chunk around a point you pick and draws it as a map.
  - The **Relay Satellite** carries energy from your **Relay Uplinks** to your **Relay Receivers**, with no cables.
  - The **Watch Satellite** warns you about two minutes before a meteor lands, and tells you where.
- The **Ground Station**, the one block you run them all from. On the ground it reaches its own planet and moons.
- Three new station modules. The **Shipyard** builds rockets, Cargo Rockets and satellites for about a quarter less
  material. The **Control Room** reaches your satellites over every world you have visited. The **Fuel Depot** stores
  rocket fuel in tanks that join up, and refuels the rockets docked at your station by itself.
- **Mission Displays**, wall screens for your control room.
- With a map mod, your ore surveys are a map field, and your Watch Satellite marks where the next meteor will fall.
- The NeroLink app can list your satellites, and hears when one reaches orbit or burns up.
- A ground control bay in the gallery and in the Nero Mods Demo world, and wiki pages for satellites and the new modules.
- **Freight by Cargo Rocket.** Other mods, such as NeroColonies, can send goods between Cargo Pads that are public or have
  no owner. The docked rocket carries them over and flies home, your own cargo always goes first, and goods that cannot be
  flown come back (`cargoPadFreight`).
- Ten server settings for satellites, and three for the Shipyard and the Fuel Depot.

### Changed

- The Star Chart now shows every world: Mercury, Venus, Uranus, Neptune, Pluto, Ganymede and Callisto have joined it.
- Minecraft 1.21.1 on NeoForge is built against NeoForge 21.1.269.
- Requires Neroland Core 1.39.0.

### Fixed

- The Asteroid Belt has its name on the Star Chart.
- The Suit Dock and the Suit Fabricator drop themselves when you break them on Minecraft 26.3 and newer.

## [2.23.1] - 2026-12-26

### Changed

- The **Flight Harness** works as soon as it is fitted to a full Mk IV suit. It no longer waits until you have reached
  deep space.
- Requires Neroland Core 1.38.1.

### Fixed

- Crash reports caused by another mod's broken mixin are no longer sent as Nerospace's.

## [2.23.0] - 2026-12-25

### Added

- **The Asteroid Belt**, a Tier 3 destination between Mars and Jupiter: floating rock in a black void, almost no gravity,
  and a sun that never moves. Stand in a rock's shadow to take less radiation. Rockets dock at a waystation, and falling
  out of the belt brings you back there at the cost of some suit durability.
- Three ores to mine there: Ferronickel, Iridium and Volatile Ice, with an Icy Drift biome full of ice. They are Neroland
  Core items, so every Nero mod can use them.
- **Drifters**, small rocks that float past carrying metal or ice. Reel them in with the new **Rock Harpoon**, which also
  pulls you across to larger rocks, or let the powered **Drift Catcher** collect them.
- **Derelict ships** in three sizes, with salvage in the lockers, a Drive Core in the engine room and a dead Docking Ring
  you can bring back to life with a Field Repair Kit.
- Three suit modules: **Mag Boots**, the **Manoeuvring Thruster** and the **Rad Gauge**.
- **Shield Panels**, which keep a Solar Storm's radiation off you.
- Two kinds of belt weather: the Solar Storm and the Debris Stream (`weather.asteroid_belt.enabled`).
- Volatile Ice Shards refine into rocket fuel without blaze powder, melt into a bucket of water and feed the Hydration
  Module.
- Colony Spaceport III has its own Fuel Refinery, and the colony's Engineer keeps it stocked with Volatile Ice Shards.
- The NeroLink app can show each world's radiation, the radiation and weather around you, whether a rock is shading you
  in the belt, and which nearby pads are Docking Rings.
- A Star Guide chapter, a gallery bay, an outpost in the Nero Mods Demo world and a wiki page for the belt.

### Fixed

- Minecraft 26.3 and newer: rockets, rovers and falling meteors no longer show a white outline.

### Changed

- Requires Neroland Core 1.38.0.

## [2.22.0] - 2026-12-25

### Added

- Other mods can top up a worn suit's air. `NerospaceSuits` in the public API gains `isSealed`, `oxygen`,
  `oxygenCapacity`, `addOxygen` and the `MB_PER_AIR` rate. A suit takes air only while it is a full, unbreached set, and
  never more than it can hold.

### Fixed

- Life Support Tanks now give the extra air they promise. The suit's air was always filled to the size of a suit
  without tanks, so a fitted tank changed nothing outside a rocket landing.

### Changed

- Requires Neroland Core 1.37.4.
- Dependencies: NeroEconomy 0.15.0.
- Rewritten store page description: shorter, current, with a first-hour guide.

## [2.21.1] - 2026-12-24

### Fixed

- Forge 26.4 and 26.4.1: the game no longer crashes on launch with "missing corresponding provider registration" for
  one of this mod's particles.
- Minecraft 1.21.1 and 1.21.3: about 120 blocks are no longer shown as the purple and black missing texture in the
  inventory, in hand and in recipe screens.

### Changed

- Crash reports name two tags differently (`mc_side` and `build`), because Sentry reserves the old names. They carry
  the same values as before.
- Requires Neroland Core 1.37.1.
- Dependencies: NeoForge 26.4.1.5-beta, Forge 1.20.6-50.2.17, 1.21.1-52.1.22, 1.21.11-61.2.6, 26.1.2-64.1.8,
  26.2-65.1.10, 26.3-66.1.13 and 26.4.1-68.0.2, Fabric API 0.170.0 for 26.3 and 0.170.1 for 26.4.1, NeroEconomy 0.14.0.
- Updated the Neroland build plugins to 0.6.1.

## [2.21.0] - 2026-12-20

### Added

- Minecraft 26.4.1 on NeoForge, Fabric and Forge.

### Changed

- The Minecraft 26.4 builds now declare 26.4 only; 26.4.1 has its own builds.
- Requires Neroland Core 1.37.0.
- Updated NeoForge for 26.4 to 26.4.0.34-beta.
- Updated the Neroland build plugins to 0.6.0.

## [2.20.2] - 2026-12-20

### Fixed

- Fabric 26.4: Nerospace no longer crashes at startup with "Could not execute entrypoint stage 'main'" (a
  NullPointerException on `ModFluids.ROCKET_FUEL` in `ModBlocks`). Building the rocket fuel and liquid methane fluids
  named their world blocks directly, which started block registration before the fluids existed. The fluids now look
  their blocks up only when they need them.

### Changed

- Dependencies: Neroland Core 1.36.1, NeroEconomy 0.13.3 and Forge 26.4-67.0.8 for the Forge 26.4 cell.

## [2.20.1] - 2026-12-20

### Fixed

- Forge: Nerospace no longer puts an item handler on other mods' inventories. It used to wrap every block entity that
  is a vanilla inventory, and a block entity whose inventory reads its own item handler then looped back into that
  wrapper until the server ran out of stack (MC-NEROSPACE-1D). Only Nerospace's own machines get Nerospace's item
  handler now; other mods' inventories keep the item handlers their own mods give them.
- The gallery capture harness (`/nsgallery`) now posts its "screenshot saved" message on the client thread. It was
  posted from the thread that wrote the file, which could fail with "Close the existing render pass before performing
  additional commands" (MC-NEROSPACE-1E).

## [2.20.0] - 2026-12-17

### Added

- Nerospace answers Neroland Core's breathable-air contract (Core 1.36.0). Other mods ask Core whether the air on a
  Nerospace world is breathable and get the same answer a player's lungs do: Nerospace's airless planets are airless,
  and terraformed ground, oxygen fields, launch pads, pods, docks and contributed oxygen are breathable. Their oxygen
  machines supply air through Core, which Nerospace stores as an ordinary external oxygen contribution (same bounds,
  same expiry), so NeroColonies' Colony Oxygen Generator makes breathable air for players on a Nerospace world. A mod
  can leave its own supplies out of the question to ask whether there is air it did not make. Nothing is stored per
  player.

### Changed

- The Void Shard moved to Neroland Core as the Void Crystal Shard (`nerolandcore:void_crystal_shard`). Void Crystal
  Clusters mined without Silk Touch drop Core's shard, four of them still craft a cluster, Create crushing yields it,
  and the Duskborn trade takes it. Old `nerospace:void_shard` stacks load as Core's shard. The `c:gems`,
  `c:gems/void` and `nerospace:planet_crystals` tags list Core's shard. The Void Crystal Cluster block is unchanged.
- Dependencies: Neroland Core 1.36.0.

## [2.19.3] - 2026-12-15

### Fixed

- Forge: when another mod stops the game loading before Nerospace's fluids are registered, the client no longer
  crashes while baking the rocket fuel and methane models (MC-NEROSPACE-1C). Forge's loading-error screen now shows
  the real cause.

### Changed

- Dependencies: NeoForge 26.4.0.34-beta, Forge 26.4-67.0.5.

## [2.19.2] - 2026-12-14

### Fixed

- Forge (Minecraft 1.21.1 and newer): Nerospace's mixins were never loaded, because Forge reads mixin configs only
  from the jar manifest and the jar named them only in `mods.toml`. Pulsing the Survey Scanner with the outline on
  crashed the game (MC-NEROSPACE-1A), and every other change Nerospace makes through a mixin was missing on Forge.
  The jar now names its mixin configs in the manifest. Forge 1.20.6 is unchanged.
- The Survey Scanner falls back to sparks instead of crashing the client tick if its outline accessors are ever
  missing.
- Cargo routes: one unreadable entry in the saved cargo network (for example a stack of an item from a removed mod
  aboard a flight) no longer fails the whole store on load (MC-NEROLAND-CORE-V). The unreadable pad, route, flight
  or cargo stack is skipped and everything else loads. The file format is unchanged.
- Crash reports: a crash caused by another mod's mixin naming a class its own dependency does not have (for example
  a Valkyrien Skies addon built for a different Valkyrien Skies) is no longer reported as a Nerospace crash
  (MC-NEROSPACE-1B).

### Changed

- Dependencies: Neroland Core 1.35.2, NeroEconomy 0.13.2 (optional).

## [2.19.1] - 2026-12-14

### Changed

- Build: Gradle 9.9.4 and the Neroland convention plugins 0.5.0 (Stonecutter 0.10.1, Fabric Loom 1.20.2,
  ForgeGradle 7.0.42).
- Dependencies: NeoForge 26.4.0.31-beta, Forge 26.2-65.1.8, Neroland Core 1.35.1, Fabric API 0.155.5+26.1.2, Fabric
  API 0.161.2+26.2, Fabric API 0.169.4+26.3, Fabric API 0.169.4+26.4, Sentry 8.68.0.
- CI: every GitHub Action now follows its latest major tag, so fixes and minor updates arrive without a change here.
- Tooling: markdownlint 0.42.2 for the local Gradle helper server.

## [2.19.0] - 2026-12-12

### Added

- Hovering an empty module slot now shows what it accepts. The Quarry Controller's and the Tunnel Bore's module
  slots list Speed, Efficiency, Fortune, Silk Touch and Evaporator Modules (a Tunnel Bore slot its tier has not
  opened says so). The Terraformer's upgrade slot lists Nerosteel Ingot and Cindrite and which tier each gives.

### Changed

- Requires Neroland Core 1.35.0.
- Dependency updates: NeoForge 26.4.0.24-beta for Minecraft 26.4.

## [2.18.0] - 2026-12-12

### Added

- The Tunnel Bore needs a frame ring, like the Quarry Controller: a square of Frame Casing one block outside the
  tunnel face, in the first slice in front of the drill face (16 casings for Tier 1, 24 for Tier 2, 32 for Tier 3).
  The bore has a frame slot (top-left of its screen) and builds the ring from it one casing a second before it
  digs. A ring built by hand is taken over at once. If a casing is broken while it digs,
  the bore pauses ("frame incomplete") and rebuilds it from the frame slot. A finished bore takes its ring back
  into the frame slot; a broken bore's ring crumbles like a quarry's frame. Pipes and hoppers can feed Frame
  Casing into the frame slot; it never comes out through a pipe. New statuses: "Building frame ring", "Needs N
  Frame Casing" and "Paused — frame incomplete". The bore's tooltip names the casing count.

### Changed

- The Tunnel Bore's mining head now looks and moves like the quarry's: a gantry runs from the drill face along
  the tunnel, and the quarry's drill head travels on it to the block being dug, easing between blocks and
  spinning while the bore digs. The gantry and head appear only once the frame ring is complete. The bore sends its depth and position in the slice to nearby players for this,
  as the quarry does; nothing about players is sent. The fixed drill head from 2.17.1 is gone, and the bore's
  item now shows the housing.
- The bore's screen keeps the frame slot on its own at the top left and moves the module slots to the top right,
  behind a divider. Saved bores keep their modules and output; a bore that was mid-tunnel builds its frame ring before it
  carries on.
- The quarry's screen matches: its four Frame Casing sockets sit on the left and its module sockets on the right,
  behind a divider, and the module sockets a tier does not open are shaded. (Its drawn sockets no longer sit off
  from the real slots.)
- The `/nerospace gallery` places each Tunnel Bore with its frame ring already built.
- The Star Guide's Frame Casing entry mentions the Tunnel Bore.

## [2.17.1] - 2026-12-12

### Added

- The Tunnel Bore has a drill head on its drill face, drawn per tier (more cutter stages and tooth rows on the
  Mk II and Mk III). It spins up while the bore digs, its teeth and nose glow hot, and it coasts to rest when the
  bore stops. The spin is client-side only; nothing new is saved or synced.

### Changed

- The Tunnel Bore blocks no longer hide the faces of neighbouring blocks (the housing is not a full cube).
- The `/nerospace gallery` gives the Mk II and Mk III bores a part charge, so all three drills are seen spinning;
  the longer tunnels stop inside the stone wall.
- NeroEconomy compatibility is built against NeroEconomy 0.13.1.

## [2.17.0] - 2026-12-11

### Added

- **Tunnel Bore**, a new mining machine that digs sideways. Place it facing the way you want to dig and power it:
  it bores a straight square tunnel from its drill face, slice by slice, and pushes what it digs into an adjacent
  inventory. Three tiers: the Tunnel Bore (3x3 face, up to 32 blocks), the Mk II (5x5, 64 blocks) and the Mk III
  (7x7, 128 blocks), with 1, 2 and 4 module slots and the quarry's speeds. Each block costs 40 FE plus 1 FE per
  block of depth, so long tunnels cost more. It takes the quarry's upgrade modules and collects or evaporates
  liquids like the quarry. Cindara needs a Mk II and Glacira a Mk III.
- The bore never loads a chunk (it waits for the next chunk to be loaded), stops at the world border, leaves
  bedrock and blocks with a block entity in place, and digs into a claim only where the player who placed it may
  build. It stores no player data: only which claimed chunks on its path were allowed.
- New server setting `tunnelBoreMaxLength` (8 to 128, default 128) caps every tier's tunnel length.
- The `/nerospace gallery` shows the three bores facing into a stone wall, the Tier 1 bore powered and digging.

### Changed

- The quarry's mining helpers (harvest tool, drop handling, output ejection, liquid handling) moved into a shared
  `MiningSupport` class used by the quarry and the bore; the quarry behaves as before.

## [2.16.1] - 2026-12-11

### Fixed

- Fabric 26.4: the game crashed while creating or loading a world, because some `/nerospace` commands (`gallery`,
  `gravity`, `station` and `privacy`) used a check that Minecraft 26.4 no longer accepts. Those commands now check
  that they were run by a player when they run, and tell anyone else they are for players only.

### Changed

- Dependencies: Neroland Core 1.34.0, NeoForge 26.4.0.21-beta, Forge 26.4-67.0.4, NeroEconomy 0.13.0 (optional).

## [2.16.0] - 2026-12-11

### Changed

- The Configurator is now Neroland Core's (`nerolandcore:configurator`), the one wrench every Neroland mod shares.
  Universal Pipes answer it directly: right-click a pipe face cycles its I/O mode for the layer selected on the
  Configurator, and sneak-right-click opens the pipe's configuration panel, as before. Right-click in the air cycles
  the selected layer (Automatic, Items, Fluids, Gas, Power); Automatic edits a pipe's energy layer, the old
  Nerospace Configurator's default. Nerospace's own Configurator, its recipe and its recipe unlock are gone.
- The Speed and Efficiency upgrade modules are now Neroland Core's (`nerolandcore:speed_module`,
  `nerolandcore:efficiency_module`). Every Nerospace module slot (the Quarry Controller's) takes them, and anything
  in the `neroland:upgrades/speed` or `neroland:upgrades/efficiency` tags, with the same effects. Core's Range and
  Capacity modules do nothing in a Nerospace machine, so the slots do not take them. Fortune, Silk Touch and
  Evaporator stay Nerospace's.
- Nerospace's hidden `nerospace:sentry_test` block is gone; Neroland Core's `nerolandcore:sentry_test` replaces it.
- Existing worlds convert automatically: Neroland Core turns `nerospace:configurator`, `nerospace:speed_module`,
  `nerospace:efficiency_module` and `nerospace:sentry_test` into their `nerolandcore:` counterparts when a world
  loads. The old Configurator's `nerospace:selected_pipe_type` component is still registered so old stacks load.
- Renamed (ids unchanged): the Survey Scanner suit module is now the **Ore Scanner**, Sulfur is **Sulfur Dust**
  (still in `c:dusts/sulfur`), the Cargo Crate item is the **Cargo Parcel**, and the Void Crystal block is the
  **Void Crystal Cluster**.
- The `/nerospace gallery` item wall shows Core's Configurator and Speed and Efficiency modules among the tools.
- Dependencies: Neroland Core 1.33.0 (required; was 1.32.0).
- Build: the main development target is now Minecraft 26.4 (settings plugin 0.4.0); older lines are backports.

## [2.15.2] - 2026-12-11

### Fixed

- NeoForge 26.4: the game no longer crashes at startup on current NeoForge 26.4 builds. NeoForge renamed its HUD
  layer classes (gui layers became hud layers) during the 26.4 beta, and the oxygen and hazard HUD gauge, and the
  hook that hides the vanilla air bubbles on airless planets, were registered through the old names.

### Changed

- Dependencies: NeoForge 26.4.0.16-beta, Forge 26.4-67.0.2, NeroEconomy 0.12.1.

## [2.15.1] - 2026-12-10

### Fixed

- Minecraft 26.4: creating a world no longer hangs on "Preparing for world creation". Minecraft 26.4 replaced the
  `interpolated` density function with `upscale` and dropped the noise settings' `default_block`, so 44 planet
  density functions failed to load and took world creation down with them. The 26.4 build now ships its own
  copies: `upscale` with the same cell sizes and linear interpolation, and each planet's material rule ending in
  the block that used to be its default. Older Minecraft versions are unchanged.
- Minecraft 26.4: commands no longer crash command setup, which also stopped world creation. Minecraft 26.4
  accepts only its own command argument types; NeroSpace's commands now use Neroland Core's `CommandArguments`,
  which picks the right type for each Minecraft version.
  Tab completion goes through `CommandArguments.suggest` too, since 26.4 also rejects Brigadier's own suggestion
  providers.
- Minecraft 26.4: the `c:rocket_fuel` fluid tag no longer names the flowing fluid, which 26.4 folded into the
  source fluid, so the tag loads again.

### Changed

- Dependencies: Neroland Core 1.32.0.
- Store page: the NeroLink app is out of beta, so the description now links to the app instead of the beta sign-up.

## [2.15.0] - 2026-12-10

### Added

- **Precursors chapter** in the Star Guide, shown when NeroRuins is installed. It follows NeroRuins' Precursor Trail
  across Luna, Mars, Cindara, Nyxara, Europa, Titan and Pluto, reading the trail's record gates.
- Ancient Ruins hold a NeroRuins Starlog Shard when NeroRuins is installed (config `precursorShards`, on by default).
- Every Nerospace planet and moon biome joins Neroland Core's shared `neroland:space/planet_biomes` and
  `neroland:space/moon_biomes` tags, so other mods' space content reaches the whole solar system.

### Changed

- Builds on the 2.14.2 dependency set (Neroland Core 1.31.1, NeroEconomy 0.12.0).

## [2.14.2] - 2026-12-10

### Fixed

- Crash reporting could crash the game: when another mod logged an error whose exception chain loops back on
  itself, the log listener followed the loop until the stack overflowed and the log call threw. It now walks each
  chain once, stops after 64 exceptions, and never lets its own failure reach the code that was logging.
- The check that skips other mods' mixin failures stops after 32 causes, so a looping cause chain cannot hang it.
- Forge: joining a server that does not run Nerospace or Neroland Core could crash the game when you landed from a
  fall or when the creative inventory refreshed, because that server has none of their items. Grav Striders now
  simply do nothing there, and the Nerospace creative tabs leave out the items the server does not have.

### Changed

- Dependencies: Neroland Core 1.31.1.

## [2.14.1] - 2026-12-10

### Fixed

- Universal Pipes can be crafted again. The Suit Fabricator used the same recipe (eight Nerosteel Ingots around one
  glass), so that grid always gave a Suit Fabricator. The pipe recipe is unchanged; the Suit Fabricator now takes a
  crafting table in the centre and the glass on the top row (Nerosteel, glass, Nerosteel / Nerosteel, crafting table,
  Nerosteel / three Nerosteel). A new test fails the build if two crafting recipes ever share a grid again.

### Changed

- Dependencies: NeroEconomy 0.12.0 (optional).

## [2.14.0] - 2026-12-08

### Added

- Minecraft 26.4 on NeoForge, Fabric and Forge.
- The code is updated for the Minecraft 26.4 API (block sound sets, menu slot sections, the new screen, command permission and client registry calls). On 26.4 the planets use the vanilla sky for now; the custom planet skies return in a later release.
- On 26.4 Greenxertz keeps the vanilla overworld's new sky occluder setting, so it still matches the overworld exactly apart from its colours.

### Changed

- Dependencies: Forge 26.4-67.0.0, NeoForge 26.4.0.4-beta, Fabric API 0.169.3+26.4, Neroland Core 1.31.0, Forge 26.2-65.1.7, Forge 26.3-66.1.11, JEI 19.76.1.484 (1.21.1), JEI 27.55.0.122
  (1.21.11), JEI 29.54.0.123 (26.1.2), JEI 31.25.0.136 (26.3), NeroEconomy 0.11.0, the Neroland convention plugins
  0.3.0.

## [2.13.0] - 2026-12-06

### Added

- **The Solar System.** Nine more worlds to fly to: Mercury, Venus, Jupiter, Saturn, Uranus, Neptune, Pluto,
  Ganymede and Callisto, each with its own crust and surface blocks, an ore, weather, a Destination Compass and Star
  Guide steps. Hot worlds have lava seas and the cold ones frozen seas. Venus needs an Acid Lining and the giants a
  Pressure Lining. The nine ores live in Neroland Core 1.29.0 and drop raw materials there: Cinnabar (Mercury),
  Tesserite (Venus), Jovium (Jupiter), Cronium (Saturn), Caelite (Uranus), Abyssite (Neptune), Charonite (Pluto),
  Ganymedite (Ganymede) and Callistite (Callisto). Nerospace generates them in each world's crust, and the
  prospector quests and Star Guide steps ask for the raw material.
- **Skies.** Each new world has its own sky, and the giants' moons hang over
  them (Io, Ganymede and Callisto over Jupiter, Titan and Rhea over Saturn, Titania and Miranda over Uranus, Triton
  over Neptune), with Jupiter over Ganymede and Callisto.
- **Living ground on the new worlds.** Terraformed solar worlds seed livestock at the Living stage: Ember Strutters
  on Mercury and Venus, Dune Drifters on Jupiter and Saturn, Woolly Drifts on Uranus, Neptune and Pluto, and Moon
  Hoppers on Ganymede and Callisto.
- **Gallery.** `/nerospace gallery` shows the new worlds' blocks, compasses and linings, and now also every
  Neroland Core ore and raw material whose home is Nerospace, the nine solar ores included.
- **Rocket console.** The rocket screen is redesigned around a solar-system map: the sun, orbit rings and every
  world's icon, with moons and the station near their parent, a selection reticle, a course line and hover details.
  The destination card lists gravity, hazard, storms and a requirements checklist, and no text is cut off.
- **Living passengers.** A leashed animal can ride along in a rocket. One seat stays free for a pilot, sneak-using
  the rocket with no lead in hand sets the animals down, and an animal that cannot make the trip is left safely at
  the pad.

### Changed

- Neroland Core 1.29.0 is now the minimum (the solar ores live there).

## [2.12.0] - 2026-12-05

### Added

- **Map answers for Neroland Core 1.27.0.** A map mod (such as NeroMaps) can now draw five more things from
  Nerospace, each scoped to the player looking at the map:
  - **Lifeline.** On an airless world, an online player sees how far their suit's oxygen will carry them on foot
    (walking pace, from their current tank and their real drain, suit, hazards and reclaimers included), a warning
    ring where the tank reaches 20%, and up to four nearest places to refill: their own and shared stations' pads,
    and launch pads and oxygen sources near them. Nothing in creative, spectator or a rocket.
  - **Star Chart.** The Sol, Xertz, Red Giant, Glacira and Nyxara systems with their planets and moons, each marked
    visited from the player's own visit record; a player's own and shared stations orbit Earth, and their own
    cross-world cargo routes link the bodies. A world the server has turned off is left out.
  - **Cargo routes.** A route's owner sees it as a directed line from pad to pad on the map, coloured by state:
    flowing (a rocket is on its way), idle, or stalled (a rocket is holding).
  - **Terraform stage field.** `nerospace:terraform`, stage 0 to 3 per chunk (rooted, hydrated, living), from the
    Terraformers' saved radii and terraform regions, the same for every player.
  - **Station cards.** A station marker opens the player's own `stations` link section for that station, with no
    crew list and no actions.
- New pure rules with their own unit tests: `OxygenReach`, `RouteFlowRule`, `TerraformStageField`, `StarChart`; the
  map layers are also run through Core's `MapLayerConformance`.
- English text for the cargo-route layer, the route states, the Lifeline, the terraform field and every chart body.
- New wiki page: Map Layers.
- **Create compatibility (optional, data only).** Crushing Wheel recipes for Methane Ice, Deuterium Ice, Oxidant
  Ice, Sulfur Crust and Perchlorate Crust (their usual drop, 75% one more and 75% an Experience Nugget), Raw
  Nerosium to Nerosium Dust, and Twilight Crystal, Crazed Crystal, Mirror Crystal, Nyx Prism, Nyx Crystal Cluster,
  Shard Drift, Void Crystal and Frost Crystal Cluster back to their shards; Millstone recipes for Ashstone to Ash
  Dust and Tube Mat to Glowstone Dust. Launch pads, the Launch Controller and Gantry, Docking Rings, Landing Pods,
  Cargo Pads, the Station Core, the Terraformer, the Quarry Controller and Frame, Solar Panels and the Village Core are
  tagged `create:non_movable`, so a contraption cannot carry them away from the world data that
  records their position. Every file loads only when Create is installed (Forge 1.20.1, Fabric 1.20.1, NeoForge
  1.21.1); Nerospace does not depend on Create. New wiki page: Create Compatibility.

### Changed

- Neroland Core 1.27.0 and NeroEconomy 0.10.0 (optional) are the compiled versions.
- The link module's `stations` section accepts `members=omit`, which leaves the crew list out of each row (the
  station card uses it); without it the section is unchanged.
- Loader patch updates: NeoForge 21.1.268 (1.21.1), 26.1.2.130, 26.2.0.95 and 26.3.0.119; Forge 66.1.9 (26.3); Fabric API 0.92.13 (1.20.1), 0.116.19 (1.21.1), 0.141.7 (1.21.11), 0.155.4 (26.1.2),
  0.161.1 (26.2) and 0.169.0 (26.3).

## [2.11.0] - 2026-12-04

### Added

- **A Cargo Pad in the Spaceport's cargo bay.** Spaceport II and III now build a Cargo Pad at the centre of the
  3 x 3 cargo bay, its eight neighbours plain launch-pad plates, so the bay is a Cargo Rocket endpoint as soon as it
  stands. The pad is built without an owner; the colony's Owner, a Chief or an Ally claims it (sneak + empty hand)
  and picks its route and schedule in its screen as with any Cargo Pad. The colony never chooses a route and places
  no rockets. Like the Fuel Tanks and the gantry, the pad keeps its plot cell on every later level, so the upgrade to
  level III keeps its contents, owner and route. A Spaceport II finished under 2.10.0 keeps its plain plate there
  until the upgrade to level III lays the pad.
- **The colony keeps the Spaceport's Fuel Tanks fuelled.** A NeroColonies tending file,
  `data/nerospace/nerocolonies/tending/spaceport.json`, has the colony's Engineer (or the colony cycle, when no
  Engineer is at work) keep every Fuel Tank the Spaceport built stocked with up to 8 Rocket Fuel Canisters from
  colony storage. Nothing is taken out of the tanks, and the Cargo Pad is not tended. Data only; needs NeroColonies
  1.0.0 or later. Nerospace still never depends on NeroColonies.
- English text for the new claimed-land refusal.
- `tools/gen_colony_blueprints.py` builds the Cargo Pad and the tending file and checks that there is exactly one
  Cargo Pad, at the cargo bay's centre, from level II on, that it keeps its plot cell, and that the tending file
  names exactly the levels with Fuel Tanks (`--check` covers both). The unit tests check the same.

### Changed

- **Cargo Pads respect land claims.** On ground a claims mod protects through Neroland Core's land-protection
  checks (a NeroColonies colony claim, for one), an unowned Cargo Pad can be claimed or changed, and any Cargo Pad
  opened (its hold and Launch button), only by its owner or a player the claim lets act there; others see "This
  Cargo Pad stands on claimed land you may not use". A pad's owner is never locked out by a claim drawn round it
  later. Off claimed land, or with no claims mod, nothing changes. The rule is the new pure `CargoPadAccess`, with
  its own unit tests.

## [2.10.0] - 2026-12-04

### Added

- **The Spaceport, a colony building for NeroColonies.** Three levels, `spaceport_1` to `spaceport_3`, each the
  upgrade of the one before on one plot, open to every colony type including colonies on the home world. Level I
  (11 x 13, Settled) is a landing apron with a 3 x 3 crew pad. Level II (19 x 15, Growing) adds a Fuel Tank beside
  the crew pad, a separate 3 x 3 cargo bay with its own Fuel Tank and a roofed fuel depot holding two more. Level
  III (21 x 19, Thriving) grows the crew pad to 5 x 5 with a Launch Gantry on its ring, a Heavy Launch Complex,
  and adds a control tower, light masts and a blast wall. The pads are ordinary launch-pad plates in the floor
  with clear sky above them, so they form pad tiers like any hand-built pad. The colony never places a Cargo Pad:
  the owner swaps a cargo-bay plate for a Cargo Pad of their own, which the colony then leaves in place. Built from
  hull plating, nerosteel, hull windows, nerosium and glacite with Neroland Core's Starsteel, Nero Alloy and Void
  Crystal blocks. Data only; needs NeroColonies 1.0.0 or later. Nerospace still never depends on NeroColonies.
- English names for the three Spaceport levels.
- `tools/gen_colony_blueprints.py` builds the Spaceport (55 buildings in all) and checks that its pads and the
  gantry are open to the sky, that the pads form the tiers above and that every Fuel Tank and the gantry keep
  their plot cell on every later level. The unit test checks the same.

## [2.9.0] - 2026-12-04

### Added

- **The Terraforming Spire, a NeroColonies wonder.** Four colony buildings, `terraforming_spire_1` to
  `terraforming_spire_4` (Foundation Ring, Core Column, Emitter Gallery, Crown), each the upgrade of the one
  before on one 19 x 19 plot, and the wonder file `data/nerospace/nerocolonies/wonders/terraforming_spire.json`.
  Any planetary colony type may raise it once the colony is Thriving. Each completed phase pushes a terraform
  overlay out from the Spire (16, 32, 64, then 96 blocks, inside the colony's claim unless the server allows
  more) and lifts a quarter more of the colony's oxygen demand, all of it once the Crown stands. Data only;
  needs NeroColonies 1.0.0 or later. Nerospace still never depends on NeroColonies.
- **Trusted terraform overlays in the public API.** `NerospaceTerraforming.applyTrusted(level, request)` and
  `rollbackTrusted(level, regionId)`: the actorless calls for a server-side system that governs its own
  ground (NeroColonies' wonders). They skip the claim policy, so the caller is responsible for where the
  region reaches. `applyTrusted` does nothing while the centre's chunk is unloaded.
- English names for the four Spire phases and the wonder.
- `tools/gen_colony_blueprints.py` builds the Spire (52 buildings in all), and the unit test checks the
  wonder file and the phase chain.

## [2.8.0] - 2026-12-04

### Added

- **Planetary colony buildings for NeroColonies.** 48 colony buildings under
  `data/nerospace/nerocolonies/blueprints/`, built from each planet's own blocks. For each of the six planetary
  colony types (Luna, Mars, Glacira, Cindara, Greenxertz, Nyxara): levels II and III of a living-quarters chain
  and a works chain, upgrading NeroColonies' own level-I planetary buildings; a hydroponic farm in three levels;
  and a landmark. They are data only and need NeroColonies 1.0.0 or later; Nerospace still never depends on
  NeroColonies. See the wiki page Colony Buildings.
- English display names for the 48 buildings.
- `tools/gen_colony_blueprints.py` generates and checks the buildings (`--check` reports drift), and a unit test
  checks them against NeroColonies' mod-building rules. Every roofed floor cell a Neran can stand on gets some
  block light from a light that never goes out on its own.

### Not in this release

- Translations other than English for the building names (other languages fall back to English).
- The hydroponic trays in the farms are scenery for Nerans: a colony works its farm through the stations.

## [2.7.2] - 2026-12-03

### Changed

- Build: the Gradle scripts use neroland-gradle 0.2.0. Maven Central dependencies are fetched through Google's
  mirror first, so release builds stall less often when Maven Central is slow (`-Pneroland.centralMirror=false`
  turns the mirror off).
- Build: the shared plugins now know which JEI Fabric artifacts exist for each Minecraft line, so the
  `jei_fabric_<mc>=false` overrides in `gradle.properties` are gone.
- The GitHub wiki copy of each page now opens with a link to the same page on nerolandmc.net (wiki publish workflow only; the mod is unchanged).

## [2.7.1] - 2026-12-02

### Changed

- Build: the Gradle scripts now apply the shared Neroland convention plugins (`za.co.neroland.*`, neroland-gradle
  0.1.0) and keep only what Nerospace does differently. The jars' contents are unchanged apart from the fixes below.

### Fixed

- Fabric: the 26.x jars now require Java 25, the version they are compiled for (they declared Java 21).
- Build: a comment-only root `build.gradle.kts` is back so Dependabot's Gradle updates work again; Gradle never
  evaluates it.

## [2.7.0] - 2026-11-27

Client and server must run the same version.

### Added

- **One Pathfinder Suit** replaces the Tier 1, Tier 2, Thermal and Cryo suits. Four pieces (`suit_helmet`, `suit_chestplate`, `suit_leggings`, `suit_boots`) upgrade by frame (Mk I to Mk IV) and take weaves, linings and modules.
- Frames: Mk I (Nerosteel, today's Tier 1 armour, 50,000 FE), Mk II (Cindrite, today's Tier 2, one weave and one lining, 100,000 FE), Mk III (titanium, +1 toughness, two linings, 250,000 FE), Mk IV (voidglass, +2 toughness, flight, 500,000 FE). The whole set uses the lowest frame you are wearing.
- Weaves and linings shield only when all four pieces carry them. Thermal Weave keeps out heat, Cryo Weave keeps out cold including frigid cold, Adaptive Weave (Mk IV) keeps out both, and the existing Rad Lining keeps out radiation.
- Modules include a life-support tank, an oxygen reclaimer, a power cell, a solar skin, a kinetic shield, a jump-jet, a flight harness, a night visor, a survey scanner, a spore filter, stride and leap servos, shock absorbers and glide fins. Breathing and hazard shielding never use energy.
- The **Suit Fabricator** installs modules, applies frame plating, converts an old piece and charges the chest from a Core energy input (all faces set to input). The **Suit Dock** is a charging plinth: stand on it and it charges the suit you are wearing.
- Flight: the Jump-Jet hovers in short bursts from Mk III. The Flight Harness (Mk IV, after you have reached deep space) flies. Cost scales with local gravity and never drops below a quarter of Earth. The last 3% of the battery is a controlled descent. A server can limit dimensions, and a station can refuse flight inside its box.
- An old suit still protects exactly as it did. The first time you hold or wear it, it becomes the matching Pathfinder piece and keeps its enchantments, name, trim and remaining durability. It starts with an empty battery. Pieces breach instead of breaking.
- The **Suit Panel** key (V by default) lists every module in the suit you are wearing so you can switch each one on or off and fire the Survey Scanner. **Suit Brake** (Z by default) stops flight. Both can be rebound in Controls. A module you install starts switched on.
- **Survey Scanner key** (B by default, rebindable in Controls) fires the scanner without opening the Suit Panel. Its marks are now coloured outlines around each ore that show through walls for 10 seconds (client setting `suit.scanner.outline`, `false` for sparks), and a pulse that cannot fire says why on the action bar.
- The HUD shows the suit's energy under the oxygen bar, its frame (`MK II`), a square per module (bright when on), and while flying the jet heat, your height above ground and the local gravity.
- Module effects: Night Visor (night vision without flicker), Stride Servos (faster sprinting), Leap Servos (1.5 blocks higher jumps, less in low gravity), Shock Absorbers (half fall damage each, none with two), Glide Fins (slow fall), Kinetic Shield (absorbs up to 4 damage per hit from mobs, projectiles and explosions), Survey Scanner (a pulse that outlines the nearest naturally generated ores for 10 seconds and names the nearest one), Spore Filter (keeps the Greenxertz spore bloom out with just the helmet on).
- Each frame looks different when worn (Minecraft 1.21.4 and newer), and jets leave a plume while you hover or fly.
- New server settings under `suit.*` (legacy conversion, battery and energy use, flight, scanner, solar skin, fabricator and dock charge rates, enchanting) and client settings `particles.jet.perPlayerPerTick`, `hud.suitEnergyBar`, `hud.suitModuleIcons`, `hud.suitScale`.
- **Titan**, a Tier 4 world (Saturn's largest moon, after Europa): tholin dunes, ice plains, cryovolcanic fields and polar seas of liquid methane under a thick orange haze, with a dim ringed Saturn and a small hazy sun. Gravity 0.14, no breathable air, frigid cold everywhere (Cryo or Adaptive Weave), no radiation. A 192,000-tick day.
- Titan's **thick air**: in the open air nothing falls faster than 0.3 blocks a tick and a fall builds up at most 6 blocks of fall distance, so a long drop deals at most 3 damage. It steps aside while the Pathfinder Suit hovers or flies, and on the ground, in fluids, with an elytra or creative flight and on ladders.
- **Methane rain**, Titan's weather (server setting `weather.titan.enabled`).
- **Liquid methane** (`nerospace:methane`) on every loader, with a Methane Bucket. Universal Pipes move it and Fuel Tanks store it. Swimming in it freezes you, anywhere, unless you wear a full Cryo or Adaptive Weave suit.
- Titan blocks: Titan Ice, Tholin Sand (falls), Tholin Sandstone, Methane Frost (slippery), Cryolava Rock, Tholin Bricks with stairs, slab and wall, Titan Ice Bricks and Cut Titan Ice, with crafting and stonecutter recipes. Titan generates Neroland Core's Clathrate Ore in its ice.
- Tholin Resin, ground from Tholin Sand in the Nerosium Grinder (which also grinds Clathrate Ore); with Tholin Sand it crafts Tholin Bricks. Four Methane Clathrate and a bucket craft a Methane Bucket.
- Two Titan creatures with spawn eggs: the **Methane Skimmer**, which floats on the methane seas, and the **Dune Drifter**, which rides the thick air over the dunes.
- The **Hazeborn**, Titan's villagers, in hamlets on the dunes and ice plains. They trade methane, resin, clathrate, Titan blocks and a cold helmet with Cryo Weave.
- Titan terraforming: the dunes settle into soil, methane springs open and a cold steppe takes hold. The air never becomes breathable and the methane seas stay.
- A **Worlds: Titan** Star Guide chapter, advancements, four Worlds Apart quests (with NeroQuests), the Titan Compass (creative), a Titan stop in the Nero Mods Demo world, the gallery sky states `saturn`, `methane_sea` and `methane_rain`, and a `titan_methane_sea` gallery shot.
- Companion apps: each planet row in the link snapshot gains `thick_atmosphere` (additive, no schema change).
- `/nerospace gallery` now shows the Pathfinder Suit: a row of Mk I to Mk IV on stands, each fitted for its world, beside a powered Suit Fabricator and a Suit Dock, one row south of the old suits. The suit pieces leave the item wall. The Titan Compass joins the other compasses in the item wall's creative group and in the tools highlight tag.
- Crafting recipes, each unlocked when you pick up its key material, for every suit part that had none: Mk III Frame Plating (titanium), Mk IV Frame Plating (voidglass), Adaptive Weave (Thermal and Cryo Weave with voidglass), O₂ Reclaimer, Power Cell, Solar Skin, Survey Scanner, Stride Servos, Leap Servos and Glide Fins (Mk II, Cindrite), Kinetic Shield and Jump-Jet (Mk III, titanium), and Flight Harness (Mk IV, a Jump-Jet with voidglass). The other 2.7.0 suit and Titan recipes now unlock the same way. The Hardpoint and the Titan Compass still have no recipe.
- Hover text explains each suit module, weave, lining and frame plating: what it does, which piece it fits, the lowest frame, how many fit, its energy cost and whether the Suit Panel switches it. The Suit Panel shows the same text when you hover a module's row.

### Changed

- The sixteen old `oxygen_suit_*` items stay in the game so old worlds load. They leave the creative tab. Their recipes now make or upgrade the Pathfinder Suit at a crafting table, and an upgraded piece keeps its enchantments, name and modules. Guide steps keep their ids.
- Mk II and later frames now give the armour the frame table promises (Mk II = the old Tier 2 suit), so a converted Tier 2, Thermal or Cryo suit keeps its armour. A breached piece gives no armour until repaired.
- A flying suited player is no longer treated as flying illegally by the server. Vanilla's checks stay as they are for everyone else.
- Requires Neroland Core 1.26.0 or newer.
- A Fuel Tank only pumps rocket fuel into a rocket. A tank that a pipe filled with another fluid (now including methane) no longer feeds that fluid to a rocket as fuel, and an empty bucket only takes out rocket fuel or methane.
- Build: every Gradle script is now Kotlin DSL (`settings.gradle.kts`, `stonecutter.gradle.kts` and each loader's `build.gradle.kts`). The conversion is one to one: the jars, their contents and the build tasks are unchanged. The unused root `build.gradle` is gone.

### Fixed

- **A launch whose destination is not loaded no longer destroys the rocket.** The climb stops, the hull returns to the pad with its fuel, the crew stays seated, and chat says the destination is not available.
- **Missing world-clock markers no longer crash the sky or the solar panels.** On 26.x, Greenxertz and the other vanilla-time worlds fall back to the game clock after the first failure, and stay there.
- **Planets do less work each tick, with the same result.** Gravity corrections cover only entities that are actually ticking. Oxygen-field updates are sent when that player's view changes. Checking whether you can breathe no longer loads chunks.
- **Hovering a gauge shows its amount.** The oxygen bar and the weather cells now name themselves and their fill.
- **A grown Basalt Column no longer multiplies with Silk Touch** ([#45](https://github.com/Neroland/nerospace/issues/45)). Only the bottom block drops the item; the three grown blocks above it drop nothing, whatever the tool.
- A missing cargo pad, an unreadable saved value and a storage-block alias that did not apply are now logged once instead of failing silently. The config file text lists every fuel and energy scale.

## [2.6.0] - 2026-11-27

### Added

- Minecraft 1.21.3, 26.1 and 26.1.1 on NeoForge, Forge and Fabric, and Minecraft 1.20.2 and 1.20.3 on NeoForge,
  with Neroland Core 1.25.0 or newer. Nerospace now ships 54 jars, the same versions as Neroland Core.
- Minecraft 1.21.3 has no JEI release, so that version has no JEI recipe pages. On 1.21.3 the oxygen suits use the
  1.21.3 equipment model location.
- On NeoForge 1.20.2, Nerospace keeps oxygen, Star Guide progress and terraformed chunks in capabilities, as the Forge
  builds do, because that NeoForge version has no data attachments. Pipes still reach Rocket Launch Pads there.

### Changed

- Every Nerospace ore, and the raw material it drops, moved to Neroland Core 1.25.0 under `nerolandcore:`
  ids: Nerosium, Deepslate Nerosium, Nerosteel, Xertz Quartz, Amber Sap, Ilmenite, Cheese, Hematite,
  Cindrite, Glacite, Voidglass, Brine Salt, Vent Sulfide and Europium Ore, the Block of Raw Nerosium,
  and Raw Nerosium, Raw Nerosteel, Xertz Quartz, Amber Sap, Raw Ilmenite, Moon Cheese, Raw Hematite,
  Cindrite, Glacite, Voidglass, Brine Salt, Raw Vent Sulfide and Raw Europium. Nerospace still generates
  them on the same planets, and its recipes, loot, trades, quests, advancements and machines use the Core
  ids. Old worlds load the old `nerospace:` ids as the Core ones.
- Hematite's drop magnet and the Europa ores' wet-seam drops now attach to Core's ore blocks, so they apply
  only while Nerospace is installed.
- Requires Neroland Core 1.25.0 or newer.

## [2.5.1]

### Added

- Minecraft 1.20.5 on NeoForge 20.5.21-beta, with Neroland Core 1.24.0 or newer.

- Universal Pipes connect to adjacent NeroLogistics ducts for items and fluids and to Energy
  Cables for energy. Set the two sides for the direction you want resources to flow.
- Right-click a Universal Pipe with an empty hand to see recent pipe-network delivery in NE/t.
  Sneak-use a Configurator on a Combustion Generator, Passive Generator or Solar Panel to see its
  recent energy production.

### Changed

- Configurators from NeroLogistics and NeroTech can open the Universal Pipe configuration panel
  and cycle a face's mode on the selected resource layer. The Nerospace Configurator can also
  configure NeroLogistics conduits and basic NeroTech machine faces.
- Requires Neroland Core 1.24.0 or a newer 1.x release.

## [2.5.0] - 2026-11-26

### Added

- Fabric builds for every Minecraft release from 1.20 through 1.20.6.
- Forge builds for Minecraft 1.20, 1.20.1, 1.20.2, 1.20.3, 1.20.4 and 1.20.6.
- NeoForge builds for Minecraft 1.20.4 and 1.20.6.
- The Forge 1.20.1 jar passed dedicated-server testing on the legacy NeoForge fork (47.1.106).

### Changed

- Requires Neroland Core 1.23.0 or a newer 1.x release.

## [2.4.2] - 2026-11-26

### Added

- **Data export through Neroland Core:** `/neroland data exportme` (Core 1.20.1+) now includes the same document
  as `/nerospace privacy export`, for online and offline players (offline: without oxygen and Star Guide).

### Changed

- Requires Neroland Core **1.20.1**.

### Fixed

- **Crash reports from Nerospace were silently dropped** whenever another mod (Nero or not) initialised Sentry
  after it: every mod shares one bundled Sentry hub and each `Sentry.init` replaced the last. Nerospace now reports
  through its own isolated Sentry client and scopes and never touches the global hub. Same opt-out, filtering,
  scrubbing, sampling and handled-exception fingerprints as before.

## [2.4.1] - 2026-11-26

### Added

- New shared tags so other mods can use Nerospace materials without naming each item: `c:ores/titanium` and `c:raw_materials/titanium` (ilmenite), `c:dusts/nerosium`, `c:raw_materials/europium`, `c:gems/frost`, `c:gems/methane`, `c:gems/void`, `c:gems/gravity`, `c:gems/amber`, `c:ores/helium3`, `c:dusts/rust`, `c:dusts/perchlorate`, the fluid tag `c:rocket_fuel`, and `nerospace:planet_crystals`, `nerospace:planet_ices`, `nerospace:gas_canisters` (with `/helium3`, `/deuterium` and `/rocket_fuel`), `nerospace:radioactive` and `nerospace:suits/radiation_capable`.
- `NerospaceSuits` in the API: whether a suit piece can be lined against radiation, whether it is lined, and how many lined pieces a player wears.
- Deuterium Cells, Vent Sulfide Ore, Deuterium Ice, Oxidant Ice and Brine Salt Ore now show the material highlight border.
- Five new player milestones other mods (trophies, quests) can react to: your first launch as pilot, a crewed launch, driving a rover, building a station module, and weathering the trial on every world.

## [2.4.0] - 2026-11-21

### Changed

- Hovering a gauge now shows what it is, how much, and the rate.

- Transitioning to stable versions: the alpha/beta label is dropped from the version number, so this release is **2.4.0** (previously 2.4.0-beta.1). Nothing else changes with the version label.

## [2.4.0-beta.1] - 2026-11-21

Client and server must run the same version.

### Added

- Europa, a new Tier 4 world: an ice moon under a giant Jupiter that never moves, with an eclipse every noon. Fly there with a Tier 4 rocket from the Heavy Launch Complex.
- Europa has three layers: a cracked ice surface (ice plains, chaos terrain, rust-red lineae and penitente fields), a thick ice shell with brine pockets, and a dark hidden ocean with hydrothermal vent fields on its floor.
- Europa's hazards change by layer: the open surface is frigid and irradiated (a Rad-Lined Cryo Suit), the cold under the ice is milder (any Tier 2 suit), and an active vent keeps the cold away. Shading ice over your head blocks the surface radiation.
- Two kinds of Europa weather: plume falls of slow glittering ice, and radiation storms around noon that raise the surface radiation. The server setting `weather.europa.enabled` switches both.
- New Europa blocks and items that feed the tech chain: Deuterium Cells for the Combustion Generator and rocket fuel, Oxidant Crystals for oxygen in the Fuel Refinery, Brine Salt for Perchlorate Oxidiser, and Vent Sulfide for copper and sulfur, plus melting ice, grippy cut ice, bricks and vent basalt for building.
- Three Europa creatures: the glowing Lantern Drifter in the ocean, the Vent Ray circling the vents, and the Shell Skater gliding over the ice.
- The Brinekin, Europa's villagers, who trade from under-ice habitats at sea level.
- Terraforming Europa opens a shallow sea on top of the ice instead of making the air breathable: you still need oxygen, but no longer a Cryo Suit.
- Jupiter's cloud bands drift slowly in Europa's sky (a still picture on `sky.quality = lite`). Shader packs get their End look on Europa too.
- A Star Guide chapter, advancements and NeroQuests quests for Europa, and a Habitats map layer that shows alien village cores near you.
- The planet sky (Earth over the Moon, the Moon and Earth from the station, Phobos, Deimos and Earth as a bright star over Mars, and each Nero world's own sky) now draws on Fabric, Forge and NeoForge for Minecraft 26.1.2, 26.2 and 26.3. Before, only NeoForge 26.3 drew it. The 1.21.x versions keep the plain sky colours.
- Shader pack support through Iris (Fabric and NeoForge). With a shader pack on, the station, Luna, Mars, Nyxara, Cindara and Glacira ask the pack for its End look, so space no longer gets a blue sky and the pack's clouds no longer appear over the Moon. A pack that supports a Nerospace world itself always wins. Some packs hide what mods draw in the End sky; see the new Shaders wiki page.
- New client settings `shaders.dimensionCompat` (`auto` or `off`) and `shaders.drawPlanetSky` (`true` or `false`). Both apply straight away.
- New client setting `sky.bodyStyle`: set it to `square` to draw the sun, moons and planets as flat, vanilla-style squares with the same detailed surfaces as the round globes (the default).
- A burst of flame and smoke at the engine bells at the moment of lift-off, bigger on higher tiers. It follows your Particles video setting.
- New server setting `rockets.ascentHeight` (default 96, range 24 to 256): how many blocks a rocket climbs before it leaves for its destination.
- `/nerospace gallery` now has a launch demo (use the rocket to watch the lift-off flames and the full climb; it lands back on its pad and flies nowhere) and a glass sea tank with Europa's Lantern Drifter and Vent Ray. The Brine Bucket now sits with the tools on the item wall.

### Changed

- Rockets now climb about 96 blocks before the transfer, four times the old 24, and the climb takes a little longer (about 8 seconds). The trip is still a transfer, not a flight through thousands of blocks. Keep the sky above the pad clear for the whole climb.
- A crewed launch now reserves oxygen for the whole, longer climb.

### Fixed

- Under water, in lava or in powder snow on a planet, stars, the sun, moons and planets no longer show through the water. No sky draws while the fog is up, so you see only the fog, and the sky returns when you surface.

## [2.3.1] - 2026-11-17

### Added

- An exhibit for Neroland Core's Nero Mods Demo world (Minecraft 26.3): every rocket tier on the pad it needs, a small working machine line, and travel plates to a viewing outpost on each Nerospace world, held in that world's signature sky, with a plate back to the hub. It records nothing about the player.

### Dependencies

- Updated Neroland Core from 1.19.0 to 1.20.0 (demo worlds API).

## [2.3.0] - 2026-11-17

### Added

- A full Oxygen Suit now works under water in any dimension: it breathes from the suit tank, and the air bubbles show how much is left (about two and a half minutes). Normal drowning starts once the tank is empty. Turn it off with `suit.underwaterRebreather`.
- Short messages above the hotbar tell you when your breathing changes: breathable air, on your suit tank, no suit, an incomplete suit (with how many pieces you are wearing), low oxygen and an empty tank. Turn them off with `suit.statusMessages`.

### Fixed

- On Nerospace worlds, standing under water inside an oxygen bubble no longer lets you breathe. Water now counts as exposed, so your tank drains.
- The Star Guide no longer says the Tier 2 suit doubles your air. Every full suit holds the same amount.

## [2.2.1] - 2026-11-16

### Added

- Map layers for Neroland Core's map API (drawn by NeroMaps and the companion app): your own and member stations, the cargo pads you own or are on the access list of, public and unowned pads and landed empty rockets within 64 blocks of you, terraformed land near you as an area, and a badge on each world you have visited. Nothing shows another player's name, and nothing out of range is listed.

### Dependencies

- Updated Neroland Core from 1.17.0 to 1.19.0 (map layer API).
- Updated NeroEconomy from 0.5.0-beta.1 to 0.5.1-beta.1.
- Updated Fabric Loader from 0.19.5 to 0.20.1.
- Updated Fabric API (Minecraft 1.21.1) from 0.116.17+1.21.1 to 0.116.18+1.21.1.
- Updated Fabric API (Minecraft 26.3) from 0.162.0+26.3 to 0.166.2+26.3.
- Updated NeoForge (Minecraft 1.21.1) from 21.1.265 to 21.1.266.
- Updated NeoForge (Minecraft 26.1.2) from 26.1.2.116 to 26.1.2.126.
- Updated NeoForge (Minecraft 26.2) from 26.2.0.90 to 26.2.0.93.
- Updated NeoForge (Minecraft 26.3) from 26.3.0.76 to 26.3.0.103.
- Updated Forge (Minecraft 1.21.1) from 1.21.1-52.1.20 to 1.21.1-52.1.21.
- Updated Forge (Minecraft 1.21.11) from 1.21.11-61.2.4 to 1.21.11-61.2.5.
- Updated Forge (Minecraft 26.1.2) from 26.1.2-64.1.4 to 26.1.2-64.1.6.
- Updated Forge (Minecraft 26.2) from 26.2-65.1.4 to 26.2-65.1.6.
- Updated Forge (Minecraft 26.3) from 26.3-66.0.11 to 26.3-66.1.8.
- Updated JEI (Minecraft 1.21.1) from 19.70.0.468 to 19.70.0.469.
- Updated JEI (Minecraft 1.21.11) from 27.54.0.115 to 27.54.0.116.
- Updated JEI (Minecraft 26.1.2) from 29.47.0.109 to 29.53.0.115.
- Updated JEI (Minecraft 26.2) from 30.42.0.236 to 30.48.0.244.
- Updated JEI (Minecraft 26.3) from 31.12.0.65 to 31.17.0.113.
- Updated the EMI port for Minecraft 26.3 to build+62 on Fabric and NeoForge.
- Updated Stonecutter from 0.9.8 to 0.10.
- Updated the Gradle distribution from 9.8.1 to 9.9.1.
- Updated the Sentry Java SDK from 8.60.0 to 8.64.0.

## [2.2.0] - 2026-11-14

### Fixed

- **Fabric startup crash on Minecraft 1.21.11.** Nerospace now uses the fog renderer signature for each
  Minecraft version, so the client can start and planets keep their custom fog colours.

## [2.1.1-beta.1] - 2026-11-14

A fix release. **Client and server must both run 2.1.1:** this release cannot join a 2.1.0 server or host a 2.1.0
client. On NeoForge and Forge the join is refused at login with a version message.

### Fixed

- **Mismatched client and server versions now get a clear message instead of a disconnect mid-game** (NeoForge and
  Forge). A 2.1 client could join a 2.0 server, because both announced the same network version, and was then
  kicked with "Failed to decode packet" as soon as the server sent its station list. Nerospace now announces a new
  network version, so the loader refuses the join at login and names the mismatch. Client and server must run the
  same Nerospace release; Fabric has no such check, so keep both sides on the same version there too.

## [2.1.0-beta.1] - 2026-11-08

Fly with friends, put your station where you want it, and drive around Mars. This update answers player
feedback on 2.0: rockets now go to the station you choose, you can found a station where you stand, up to four
players share one rocket, and there is a Mars Rover. Back up your world before updating, as always.

### Fixed

- **Forge 1.21.4 crash on launch (`NoClassDefFoundError: AddGuiOverlayLayersEvent`).** The Forge jars accepted
  any Forge build of the same major, but the oxygen HUD uses an event Forge added partway through each line, so
  early builds such as Forge 54.1.2 crashed while constructing the mod. Each Forge jar now requires at least the
  Forge build it was compiled against (1.21.4: Forge 54.1.22 or later), so an older Forge shows a clear "update
  Forge" message instead.
- **Crash reports no longer blame Nerospace for a broken Fabric pack.** When another mod breaks Fabric start-up
  in a way that makes many mods fail identically (for example a frozen entity-attribute registry), Nerospace's
  opt-out crash reporting no longer sends that report, since nothing in Nerospace caused it. A Nerospace failure
  that differs from the others is still reported.
- **The Launch Controller always sent rockets to the shared platform at 0,64,0.** It had no way to pick a
  station or pad, so every launch from it went to the origin platform, however many stations you had founded.
  It now has the same **Dock at** / **Land at** choice as the rocket's own console.
- **Escape did not close the Station Charter on Minecraft 26.3.** Minecraft 26.3 reports keys differently, so the
  charter screen ignored Escape and you could not back out of founding a station. Escape closes it again.

### Added

- **Dock at / Land at lists on both consoles.** The small cycle button next to the dock is now a clearly labelled
  row that opens a scrollable list: pick with the mouse, the wheel, or Up/Down and Enter. Each entry says whether
  the station is *yours*, one you are a *member* of, *public*, a *free dock* or the *origin*, and pads on your
  current world show their distance. If the server refuses a choice, an amber notice says why.
- **Your own station is the default.** A new rocket, a switch to the Orbital Station, or opening either console
  picks the first station you own, then the first you are a member of, then the shared platform. Once you pick a
  dock yourself (the origin included) it sticks, and a tier upgrade never resets it.
- **Arrival messages say where and why.** Docking always names the place. If your choice could not be used (the
  dock is gone, the station switched to members only mid-flight, you had no Station Charter, or the registry is
  full) the reason comes first and you dock at the shared platform.
- **Station lists refresh on their own** when you found, rename or abandon a station and when you arrive in the
  station dimension: no relog needed.
- **Found a station where you stand.** Use a Station Charter in the station dimension and the station is placed
  under your feet. The naming screen has **Build starter structure** (on by default); turn it off to get just your
  claim and a Docking Ring and build the rest yourself.
- **Placement rules.** A placed station must be at least 512 blocks from every other station and from the shared
  platform on each axis, and within 30,000 blocks of 0,0; its floor stays between Y 64 and Y 256. If it can't be
  placed you're told why ("Too close to …", "Too far from the origin", "registry full") and **your charter is
  kept**. Charters used anywhere else work as before.
- Blocks on a placed station (Solar Wings, hydroponics, grinder ownership) belong to that station: the station
  lookup now measures both axes from the nearest station centre instead of only the X band used by the old grid.
- **Free docks.** A Docking Ring placed in the station dimension outside every station's claim becomes a
  destination in the Dock at list for rockets within 2,048 blocks. Anvil-rename the ring to name it. Free docks
  have no owner; use a charter if you want members and a members-only policy.
- **Crewed rockets: up to four players.** Every tier seats four. Right-click a rocket to open its console and press
  **Take seat** to board; nobody can put you in a rocket but you. Pressing Launch on an empty rocket still makes you
  the pilot.
- **The pilot is in charge.** The first player aboard is the pilot: only they can launch or change the destination,
  dock or pad. Their Station Charter, Deep Space progress and NeroEconomy launch fee (charged once per flight) are
  the ones that count. Every crew member has their own launch cooldown, so riding along doesn't skip yours.
- **Everyone travels.** The whole crew flies, rides the descent, steps out beside the rocket and gets their own
  arrival message, Star Guide progress and first-visit record. Crew sit two by two inside the hull.
- **Wider hulls.** Every rocket cabin is one pixel wider per side (14 px on tiers 1–3, 16 px on tier 4, with wider
  windows and a matching nose and skirt) so four seated crew fit inside the wall. Same silhouettes, same hitbox and
  pads; the cargo rocket shares the tier-2 hull and widens with it.
- **Shared oxygen.** With two or more aboard on a flight to or from an airless world, the rocket needs onboard
  oxygen for every seat; the consoles show **CREW n/4 · O₂ FOR n**. Leftover oxygen is shared out on arrival.
- **Drop-outs are safe.** If the pilot disconnects mid-flight, the next player aboard lands the rocket (without
  spending their charter). A crew member who disconnects mid-flight rejoins beside the rocket, not in the sky.
  Members-only stations check the pilot; non-member crew arrive as visitors.
- **Mars Rover.** A six-wheeled electric buggy with two seats (driver and passenger), a 9-slot cargo bay and a
  40,000 FE battery. It drives on solid ground in any world, rolls faster and hops higher in low gravity, climbs one
  block at most, and can't fly or swim. Your suit still matters while you drive.
- **Driving it.** Right-click to get in (the first aboard drives), sneak + right-click to open the cargo bay, sneak
  + punch to pack it up (owner only, everyone out first; cargo spills, the item keeps its charge). Park it next to
  any Neroland Core energy block, such as a Battery or a station Solar Wing, to charge it. Each player can have up
  to four rovers out at once.
- **Building one.** Craft Rover Parts from Raw Hematite, Iron and Redstone, then the Mars Rover from Hull Plating, a
  Chest, Rover Parts and a Perchlorate Oxidiser at a normal crafting table. About half of the Rover Wrecks on Mars
  now hold a **Rover Chassis** in their salvage chest, a much cheaper shortcut.
- Rover sounds (motor, idle, horn, place, pack up) with subtitles.
- New quest/progress signal for crewed launches (a head count only).
- Config (server): `rockets.maxCrew`, `stations.minSpacing`, `stations.maxRadius`, `stations.freeDockRadius`,
  `rover.capacity`, `rover.maxPerPlayer`, `rover.drainPerTick`, `rover.chargeRate`. See the wiki's Configuration
  page.
- NeroLink: the rockets section shows each rocket's crew count and the rovers you own nearby.
- New wiki page *Mars Rover*; *Rockets*, *Orbital Stations*, *Landing Pads*, *Launch Controller*, *Station
  Charter*, *Getting Started* and *Configuration* updated.

### Changed

- The platform at 0,64,0 is now called **Shared platform (origin)** so nobody mistakes it for "the mod's
  station". It still belongs to nobody.
- If a station switches to members only while you are flying there and you aren't a member, the pilot is now sent
  to the shared platform with a message instead of docking as a visitor.

### Privacy

- Free docks never send their position to other players: an unnamed ring is listed as *Free dock N* with a
  rounded distance only. The ring records no builder.
- Crew are not recorded: no flight log, no names in messages ("a crew member" is still cooling down) and only a
  count in NeroLink and quests.
- A rover remembers only who placed it, to decide who may pack it up; `/neroland data eraseme` clears that, also
  for rovers in unloaded chunks the next time they load. A placed station's centre is tied to you only while you
  own it. `PRIVACY.md` lists every new item, and the privacy export includes your loaded rovers.

### Compatibility

- **Client and server must both run 2.1.0-beta.1.** The network format changed (station, pad and dock lists, rocket
  screen data), so a 2.0 client cannot join a 2.1 server or the reverse.
- Worlds from 2.0 load unchanged; every new saved value is optional. A rocket parked at the origin in 2.0 picks
  up your own station once, the first time you open its console. Requires Neroland Core 1.17.0 or newer.
- On Minecraft 1.21.1 the Mars Rover drives and steers normally but cannot hop or sound its horn, because that version
  gives the server no way to read the driver's jump key.

## [2.0.0-beta.1] - 2026-11-04

The first 2.0 beta combines the planets and stations rework with the subsequent compatibility and visual changes. It is a test build: planet performance and sky rendering still need work, and Nyxara auroras are not currently visible in the NeoForge 26.3 client. Back up worlds before testing.

### Added

- **Richer planet skies** (the NeoForge 26.3 renderer is still being verified). Folding, drifting **aurora curtains** with
  scrolling rays on Glacira (green to teal, with a rose fringe in diamond dust), over Nyxara's Nightside (violet and
  cyan) and, for about a minute after a dust storm clears, faintly over Mars; a pink spore shimmer round the
  Greenxertz horizon during a bloom. Set pieces: Earth on Luna with a blue rim, true phases and city lights on its
  night side; Mars' **blue sunset** and Phobos and Deimos with phases; Cindara's eclipse **corona and diamond ring**;
  Glacira's 22° halo and sun dogs; Nyxara's flare ray fans, a
  crystal-refracted arc in the band and two nebulae; the station's homeworld below to the east, its night side dark
  with city lights that fade as it turns to day, the sun rising through its rim. Everywhere: natural-colour stars
  (smaller, twinkling where there is air), shooting stars, a softer horizon gradient, and weather that fades in and
  out instead of popping. New client settings `sky.aurora`, `sky.shootingStars` and `sky.quality` (`full` / `lite`).

- `/nerospace gallery sky` (operators): holds a world's sky in a showcase state for screenshots. `gallery sky` lists
  every world and its states; `gallery sky <planet> <state>` sets that world's clock to the state's time and holds it,
  and starts its weather at full strength or clears it, for everyone on that world at once; add `here` to be moved to
  a viewing spot on that world; `gallery sky reset [<planet>]` lets the clock run again and clears the weather. Tab
  completion offers only the chosen world's states (for example `earthrise` on Luna, `dust_storm` and `blue_sunset` on
  Mars, `eclipse` on Cindara, `aurora` on Glacira, `galaxy_side` and `flare` on Nyxara, `planet_night` on the station).
- **Nyxara is now a glassy crystal world.** Each region floors with its own crystal over Nyx Stone (stone shows on
  cliffs): sun-bleached **Sunglass Crystal** with **Crazed Crystal** patches and loose **Shard Drift** on the Dayside;
  violet **Twilight Crystal** with **Rose Crystal**, **Crystal Spire** forests (some tipped with a **Nyx Prism**),
  **Nyx Crystal Clusters** and geode hollows with **Budding Nyx Crystal** in the Twilight Band; dark **Smoke Crystal**
  and flat **Mirror Crystal** lakes on the Nightside. Eleven new blocks and the **Crystal Shard**, each with its own
  trick: Sunglass overhead lowers ambient radiation by one, Crazed Crystal shatters under a fall from 3+ blocks (and
  halves the fall damage), Shard Drift cuts bare feet, Twilight Crystal glows with the sky light it soaks up, Rose
  Crystal lights up where you walk, Smoke Crystal silences footsteps and vibrations, Mirror Crystal glows under the
  Nightside sky, Budding Nyx Crystal grows clusters (faster in a flare), a full cluster gives a pickaxe two shards
  (one by hand), spires chime when struck, and a Nyx Prism blazes in a flare and casts a beam that doubles the flare's
  radiation bump. Recipes: 4 Crystal Shards make a Twilight Crystal; 8 shards around a Voidglass make a Nyx Prism; 2
  shards and a glass block make 2 Mirror Crystals. Crystal Shards carry the Neroland Core materials slot highlight.
  Nyxara crystal blocks and clusters have translucent facets; Void Crystal pulses gently and Smoke and Mirror Crystal
  highlights animate. Ore rates, the Twilight Band,
  Duskborn villages and Dawnband flares are unchanged. Italian and Chinese names are provisional.
- **Sleep through a planet's night.** On Luna, Mars, Cindara and Glacira a bed works in the planet's own night; once
  enough players on that world are asleep (the `players_sleeping_percentage` game rule, counted per world) its clock
  jumps to sunrise and the day count goes up by one. On Nyxara you can sleep only on the Nightside (you rest, nothing
  is skipped: the sun never moves); the band and the Dayside refuse. The station never sleeps. Every bed still sets
  your respawn point and none explodes. Greenxertz keeps the Overworld's own night skip. Sleeping never ends planet
  weather, a frozen clock (`/nerospace clock freeze`, `/nerospace gallery sky`) lets you rest without skipping the
  night, and vanilla's `advance_time` rule has no say on a planet. Italian and Chinese messages are provisional.

### Changed

- The world fog on planets now follows the sky: time of day, weather, the eclipse and (on Nyxara) where you stand, on
  every loader and Minecraft version (before, only the 26.3 NeoForge sky followed it); with Night Vision the usual
  brightened fog stays. Ambient particles and weather sounds now ease in and out with the sky.
  `/nerospace gallery sky ... here` faces each set piece.
- `/nerospace clock <planet> set` now always moves a planet's clock forward to the next time it reads that phase
  (setting an earlier phase starts the next day) instead of sometimes back into the same day.
- The wiki now says where open water freezes (Luna, Mars, Glacira, the Nyxara Nightside and the station) and what
  that does to sugar cane farms.

### Compatibility and publishing updates

#### Changed

- Release uploads now target CurseForge and GitHub Releases only.
- Removed automatic project description and gallery uploads.
- Renamed the website overview source to `art/description.md` and refreshed public documentation links.

#### Fixed

- **Minecraft 1.21.x**: the planets and the station now load on every 1.21.x build (their world data is converted to
  each version's format when the mod is built), and the radiation-lining upgrades for oxygen suits now load on 1.21.1
  and 1.21.4.
- Planet skies on Minecraft 1.21.1 to 1.21.10 are simpler, because those versions can't show everything: each planet
  keeps its sky and fog colours and its fixed sun position, but sunrise colours, star brightness and cloud colours are
  the game's defaults (clouds are white on 1.21.1–1.21.5 and disabled on 1.21.8 and later),
  Nyxara's moon sits opposite its sun, and the station's sky uses the game's default colour. On 1.21.11 only the
  faint Greenxertz ambient light tint is missing.

### Planets and stations

The planets and stations update: three new worlds (Luna, Mars and Nyxara), every world rebuilt with its own blocks,
ores, biomes, sky, clock, weather and terraforming, and orbital stations that grow into habitats. See the wiki page
*Upgrading to 2.0* before updating a 1.x world. Nerospace 2.0 also runs on Minecraft 1.21.x.

#### Compatibility

- **The alpha is intended to preserve existing worlds, but migration still needs runtime verification.** Every block, item,
  dimension and saved-data id from 1.6.0 keeps its id; saved stations, pads, rockets, terraformers,
  oxygen fields, routes, Star Guide progress and config files load unchanged. Back up your world before
  upgrading, as always.
- **Requires Neroland Core 1.17.0 or newer.** Client and server must run the same Nerospace version: 2.0 adds
  network messages and Rocket screen data that a 1.x client does not understand.
- **Old terrain is never rewritten.** Chunks already generated on Greenxertz, Cindara and Glacira keep their terrain;
  only newly generated chunks use the new worldgen, so a visible seam between old and new terrain is expected.
  Greenxertz and Glacira keep their 1.x terrain shape so the land lines up across the seam; new Cindara land has its
  own shape.
- **Greenxertz keeps its real day/night cycle.** Its new dimension type is an exact copy of the Overworld's: days
  still last 20 minutes, beds still skip the night, raids still come after dark and mobs still spawn by real
  darkness. Nerosteel and Xertz Quartz generate at the same rate as before, and existing villages, Village Cores,
  oxygen fields and pads carry on unchanged. Hamlets, Ruins and Mega-Cities keep generating where they always did.
- **Rockets:** destination numbers are append-only (Luna, Mars and Nyxara take 5, 6 and 7), every rocket tier keeps
  its 1.x destinations and its 1.x default selection, and a rocket saved mid-flight still lands where it was going.
  Tiers only gain destinations: each tier now also reaches every destination of the tiers below it.
  A rocket saved in 1.6.0 on its way to found a new station is honoured once without a charter.
- **Landing pads** registered in 1.6.0 load as launch pads and learn their centre and front the first time a rocket
  lands on them (their position never changes). Rocket and pad saves only gain optional fields.
- **Stations:** every 1.6.0 station loads as a **Waystation** with no members, no modules and its owner unchanged.
  The original room is recorded as the module "Core (original)" the first time it loads in 2.0, is never rebuilt or
  touched, and gets breathable air if nothing already supplies it. A Waystation has one more route than before
  (9), so every migrated station can hold one extra cargo route. Station saves only gain optional fields.
- **Terraformers** already running on Glacira carry on from their current stage exactly as before. Ground terraformed
  before 2.0 keeps its old biome; only ground a Terraformer reaches from now on takes the new per-world biomes.
  Permafrost only exists in newly generated land.
- **Villagers keep their species:** a villager from 1.6.0 stays Xertz, Ember-kin or Frostbound, and the Xertz trade
  table and reputation tiers are unchanged. **Village Cores no longer store the owner's name:** a claimed core keeps
  its owner, and the display name 1.x saved beside it is dropped the next time the core's chunk saves.
- **Config:** all 24 existing keys keep their names and defaults; new keys are added with safe defaults.
- **New saved data** (`nerospace:planet_clock`, `nerospace:planet_weather`, `nerospace:nyxara_band`) is per planet,
  holds no player data and starts fresh on an upgraded world. Nyxara stores its Twilight Band width with the world, so
  a later config edit never moves the band in an existing world.
- **Erasure covers old and new data alike.** `/neroland data eraseme` (and an operator's `/neroland data erase`)
  still clears everything Nerospace kept in 1.x, and now also removes you from every station's member list and drops
  your launch cooldown. A world saved by 1.6.0 needs nothing done to it.
- **For mod authors:** the public API only grows. `PlanetTraits` keeps its 1.x constructor and accessors and gains
  archetype, temperature band, radiation, day length, sky profile, terraform target, villager culture and colony
  profile; `Hazard` gains `RADIATION` at the end (treat unknown hazard names as "no hazard");
  `NerospacePlanets.all()` keeps the 1.x order and appends the new worlds; `NerospacePlanets.hazardAt(level, pos)`
  gives the hazard at an exact spot. `StationInfo` keeps its 1.x constructor and gains `stationClass()`;
  `routeCapacity()` now follows the class (Waystation 9, Trade 10, Research and Industrial 8).

#### Added

#### Minecraft 1.21.x builds

- **Nerospace now also ships for Minecraft 1.21.x**, next to 26.1.2, 26.2 and 26.3: builds for Minecraft 1.21.1, 1.21.4,
  1.21.5, 1.21.8 (also runs on 1.21.7), 1.21.10 (also runs on 1.21.9) and 1.21.11, each on NeoForge, Forge and Fabric.
  These builds need Java 21 (the 26.x builds keep Java 25). Worlds, items and progression are the same as on 26.x.
- On Minecraft 1.21.x a few optional extras are not available, because the mod or game feature they rely on does
  not exist there:
  - **EMI recipe pages** are not included on 1.21.4 to 1.21.11 (EMI has no build for these Minecraft versions).
    JEI pages work.
  - **Fabric on 1.21.1 to 1.21.5**: the oxygen gauge is shown, but vanilla's air bubbles are not hidden on airless worlds.

#### New worlds

- **Luna** (Tier 1): a grey, airless moon with three regions (Lunar Highlands, Lunar Maria and Crater Field) and a
  day of about 28 Overworld days.
  - **Regolith** keeps your footprints until something disturbs them and puffs when you land on it.
  - **Lunar Basalt**, the most blast-resistant stone in the mod; placed in Luna sunlight it slowly sinters into
    **Polished Lunar Basalt** (also stonecuttable).
  - **Anorthosite**: a 3×3 bed directly under a solar panel adds 25 % output.
  - **Crater Glass**: sparkling translucent glass; a light source touching it shines one level brighter through it.
  - **Ilmenite Ore** → Raw Ilmenite → **Titanium Ingot**; **Helium-3 Pocket** → Helium-3 Canister (mine it with Silk
    Touch or next to a Gas Tank, or half of it leaks).
  - Something else, somewhere in the craters.
- **Mars** (Tier 2): a cold desert world with a 24.6-hour sol and three biomes: Martian Dunes, Martian Canyons and the
  Martian Polar Cap. No open water until you terraform it.
  - **Red Regolith** drifts one block downwind during dust storms (capped per chunk; placed blocks never move).
  - **Martian Sandstone** with four stonecutter **Strata** variants that follow the direction you place them.
  - **Hematite Ore** (drops fly to you with an iron or better tool); Raw Hematite smelts into iron or crafts into
    **Rust Pigment** (and red dye).
  - **Perchlorate Crust** poisons anyone on it without sealed boots and drops Perchlorate Oxidiser.
  - **Dry Ice** freezes adjacent water once and fumes away next to bright light; **Basalt Column** grows into a
    pillar up to four blocks high.
  - **Dust Devil Pits** release **Dust Devils** in dust storms: spinning vortices that toss loose items, never break
    blocks or hurt players, and vanish when the storm ends.
  - **Rover Wrecks** with salvage chests, each watched by a **Salvage Drone** that trades rover parts for Raw
    Hematite (one price list for everyone, limited stock that restocks once a day, no record of who traded), and
    **Derelict Habitats**. Mars has no villagers.
- **Nyxara** (Tier 4, needs Deep Space progress before launch): a tidally locked world with the sun fixed on the
  western horizon and a galaxy in the east. The land is split by longitude into a scorched **Dayside** (west), a
  habitable **Twilight Band** around the landing point and a frozen **Nightside** (east). The band is 2 048 blocks wide
  by default (`nyxara.twilightBandWidth`, 512–16 384).
  - **Nyx Stone**: block light near it fades two levels faster (config `blocks.nyxStoneLightAbsorb`).
  - **Dawnband Stone** glows during a flare and keeps the cold away within four blocks.
  - **Shadow Lichen** creeps over dark Nightside caves and withers in a flare; shear it for Night Fibre.
  - **Void Crystal** glows and bends beams (`#nerospace:beam_refractors`); **Voidglass Ore** → Voidglass →
    **Voidglass Lens**.
  - **Gravity Shard Block**: lifts anything in the column above it into a slow upward drift; breaks into nine Gravity
    Shards.
- **Cindara** gets its own terrain and three biomes: the Cindara Ash Wastes (the original biome), the **Ember Plains**
  (lava pools, about 50 % more Cindrite) and the **Sulfur Vents**.
  - **Ashstone** (mines instantly, drops Ash Dust), **Ember-Cracked Ashstone** (burns without heat-rated boots;
    water quenches it), **Basalt Spire**, **Magma Glass** (glowing glass lava cannot destroy), **Ash Layer**.
  - **Sulfur Crust**, the new ore: 2 to 4 Sulfur; two Sulfur and a coal or charcoal make two Gunpowder.
  - Cindrite keeps its old rate everywhere, and new Cindara land has the usual deep copper and iron ore veins.
- **Glacira** gets its own terrain and three biomes: the Glacira Ice Plains (the original biome), the **Methane
  Shore** and the **Glacira Spires**. Low gravity covers all three.
  - **Permafrost** (only a Terraformer's final stage thaws it), **Packed Cryo-Ice** (never melts), **Aurora Stone**
    (lights up only during Glacira's night), **Frozen Geyser** (launches you about seven blocks up, no fall damage).
  - **Frost Crystal Cluster** grows one stage each time diamond dust ends; drops Frost Shards.
  - **Methane Ice** explodes if a flame comes within two blocks (no block damage by default,
    `blocks.methaneIceBreaksBlocks`); its Methane Crystals burn in the Combustion Generator (2 400 ticks) and make
    torches.
- **Greenxertz** gets its own surface and three biomes: the **Greenxertz Canopy** (the original biome), the
  **Fungal Depths** and the **Spore Marsh**.
  - **Xertz Soil**, **Spore Moss** (spreads over Xertz Soil; makes you queasy without a sealed helmet), **Glowcap
    Fungus** (bone meal grows a **Giant Glowcap**), **Bio-Bark Log** (sleep near a stripped log to heal),
    **Xertz Vine** (Xertz Fibre → string), **Spore Pod** and throwable **Spore Bombs**, **Amber Sap Ore**.
- Luna, Mars, Nyxara and Cindara each have their own terrain shape: their hills no longer line up with the
  Overworld's (or each other's).
- **Planets creative tab:** every planet's blocks and drops, planet by planet (Luna, Mars, Cindara, Glacira,
  Greenxertz, then Nyxara); machines stay in the main tab.

#### Clocks, weather and skies

- **Planet clocks.** Every planet has its own day: Luna about 28 Overworld days, Mars a 24.6-hour sol, Cindara two
  days with an eclipse, Glacira three days with long twilights; Nyxara and the station are fixed. Greenxertz keeps its
  real day. Clocks drive the sky, the HUD and solar panels; they never change block or sky light. Operators:
  `/nerospace clock <planet> [get|set <phase>|freeze|thaw]`; config `clock.enabled`.
- **Planet weather.** Dust storms on Mars (radiation outdoors, dimmer sun, drifting regolith, dust devils), ash fall
  on Cindara (ash layers and ember strikes, at most one near each player every five seconds,
  `weather.emberStrikeIntervalTicks`), diamond dust on Glacira (freezes exposed water, grows frost crystals), spore
  blooms on Greenxertz (nausea outside a full suit or oxygen field) and flares on Nyxara (radiation, glowing Dawnband
  Stone, withering lichen). Luna and the station stay clear. Weather is decided by the server and keeps running on
  loaded planets with nobody there. Operators: `/nerospace weather <planet> [get|start [intensity]|clear]`. Config:
  `weather.enabled`, `weather.frequencyMultiplier`, `weather.durationMultiplier`, `weather.particleBudget` and
  `weather.<planet>.enabled`.
- **Planet skies.** Earth rising over Luna, the butterscotch Martian day with a blue sunset and Phobos racing across
  it, Cindara's red giant and its eclipse, Glacira's pale sun, two moons and auroras, Greenxertz's twin suns, Nyxara's
  pinned sunset on one side and a galaxy on the other, and the homeworld turning below your station. Full skies are
  drawn on NeoForge for Minecraft 26.3; every other version shows each world's sky colours.
- **Particles and ambience.** Dust, ash, spores, diamond dust, embers and nebula motes drift around you under open
  sky and thicken in storms (client settings `particles.*`). Each planet and the station has its own ambient sound,
  with weather loops and a flare chime.

#### Hazards and the Rad Lining

- **Radiation** joins heat and cold. Mars dust storms and all of Nyxara are irradiated. Unprotected, radiation drains
  your suit four times as fast and, from level 2 upwards, hurts you outside a breathable zone (harder on the Nightside
  or under a flare).
- **Rad Lining**: craft it from Regolith, Raw Hematite and a Titanium Ingot, then add it to a Tier 2, Thermal or
  Cryo suit piece at a smithing table with one more Titanium Ingot. The piece keeps its id, tier and heat or cold
  shield; a full set of four lined pieces keeps radiation out. Luna and the station never need it.
- Where several hazards meet you need every matching protection: Nyxara's Nightside is irradiated and freezing (a
  Rad-Lined Cryo Suit, or Rad Lining beside a flaring Dawnband Stone), the Dayside irradiated and hot. Mars is cold
  throughout, but any full Tier 2, Thermal or Cryo suit keeps that cold out; the Martian Polar Cap, Glacira and the
  Nightside are frigid and need the Cryo Suit, as Glacira always has. The HUD warns about the hazard that would hurt
  you next, and each planet card names the suit that world asks for (Luna and the station never ask for the Rad
  Lining).

#### Terraforming, life and villages

- **Every world terraforms its own way**, with its own Rooted, Hydrated and Living biomes, soil, ground cover, ore
  seeds and livestock. Luna grows a **Lunar Meadow** whose edge shimmers; Mars gets a **Red Steppe** and its first
  open water, one spring per chunk; Cindara keeps its savanna; Glacira keeps its tundra (Permafrost thaws at the last
  stage); Greenxertz becomes a **Xertz Garden**; Nyxara grows a **Twilight Grove** that only roots in the Twilight
  Band. The station has no ground, so the Terraformer refuses there.
- **The Terraformer and Terraform Monitor say why** a Terraformer refuses (no ground; outside the Twilight Band), and it
  spends no energy. The Monitor shows what the next stage will plant on this world.
- **New life on terraformed worlds:** the **Moon Hopper** on Luna's meadow, herds of **Dust Striders** on the Red
  Steppe and **Dusk Moths** in Nyxara's grove wherever no lamp lights the ground. Each has a spawn egg and a small
  drop (Regolith, Rust Pigment, Night Fibre), and none is harmed by its home planet.
- **Villager cultures:** the Xertz of Greenxertz (unchanged), the stocky **Ember-kin** of Cindara, the fur-wrapped
  **Frostbound** of Glacira and the tall **Duskborn** of Nyxara's Twilight Band, each with its own trade table,
  favourite gift, building style and glowing markings. A culture sells only the helmet of its world's protective suit
  until you reach its highest trust tier.
- **Settlements on every villager world:** Hamlets and Ruins on Cindara, Glacira and in the Nyxara Twilight Band, built
  in each culture's materials; Mega-Cities on Greenxertz and in the Twilight Band. New chunks only.

#### Stations

- **Station Console.** Right-clicking a Station Core opens a four-tab console: Overview (class, modules, power,
  oxygen, members, routes), Members, Docking and Build. Anyone can look; only the owner, members and operators see the
  member list.
- **Station classes:** Waystation (+1 route), Research (timed progress 25 % faster aboard, unlocks the Observatory),
  Industrial (Solar Wings +50 %, hydroponics at half speed) and Trade (+2 routes, a market node for economy mods). The
  owner may change class once per in-game day.
- **Station members:** the owner adds up to 16 members from the players online; members can use the station (docking,
  module power switches) but not rebuild or rename it, and can leave at any time. Docking can be limited to members; a
  members-only station is not listed to anyone else. Members can send a visitor's rocket home once it has stood
  riderless on the dock for ten minutes; the owner's and members' own rockets are never sent, nothing is sent while a
  visitor is still on the station, and everyone on the station is told when rockets leave.
- **Station modules**, built from the console with materials from your inventory: Habitat Ring, Docking Ring, Solar
  Wing, Hydroponics Bay, Gravity Deck and Observatory, up to eight. A second build only repairs missing blocks, for
  free, and a build never replaces a block you placed. Airtight modules come with their own oxygen.
- **Station blocks:** Hull Plating and Hull Window (airtight, from Luna's titanium), Truss (climbable; sneak-place to
  lay a run of up to eight), Solar Wing (twice a Tier 2 panel, station only), Gravity Plate (normal gravity above it),
  Hydroponics Tray (crops grow under a Hull Window inside oxygen, no water needed) and the Observatory's Telescope
  (previews locked worlds; Void Crystals above it extend the view).
- Server settings `stations.maxMembers` (16) and `stations.maxModules` (8) can lower the limits.
- Operators can manage any station; each operator action is logged with the station's slot and the action only.
- NeroLink: the stations section includes stations you are a member of, with class, modules, docking, pressurised
  modules, power and the member list (owner and members only).
- NeroLink: a public `wiki` section serves the bundled Nerospace wiki pages in the companion app. The pages are the
  same for every player and carry no personal data.

#### Rockets and landing

- **Rockets land centred, every time.** A rocket picks the pad you chose, else the pad it launched from, else a pad
  with the same name as your launch pad, else the nearest pad (within 2 048 blocks), else a **Landing Pod**, and stands
  in the middle of the pad facing its front. A pad with a rocket already on it is skipped. Landings only read the pads
  they could use and the area around the landing spot.
- **Descent animation:** arriving rockets appear 48 blocks up and come down with their engines firing, raising dust
  on touchdown; you stay seated until the rocket has landed. If the pad is broken during the descent, the rocket
  steers to the next spot.
- **Docking Ring:** a 3×3 landing plate that registers itself as a landing spot when placed. Stations prefer it for
  arrivals; any rocket tier can take off from it. New stations are built with one; existing stations keep their pad.
- **Landing Pods check their site:** a flat solid 5×5 with room above, no fluids, leaves, ice or magma, no
  structure, and a distance from other players' stations, private cargo pads, terraform regions other mods register
  and other pads. The
  search widens to 24 blocks (`landing.podSearchRadius`) before building a platform in the air; pods stay at least
  32 blocks apart and an empty one nearby is reused.
- **Launch cooldown:** a rider can launch once every five seconds; a launch inside that window is refused before any
  NeroEconomy launch fee is charged.
- **Rocket screen:** destinations are a scrollable list of planet cards (gravity, hazard and suit, weather, clock and
  the pad you will land on), with a larger card for the selected destination. Worlds still behind Deep Space
  clearance show why they are locked. Select with a click, the mouse wheel or Up/Down/Enter.

#### Progression, quests and integration

- **Fuel Refinery: two new inputs.** A Perchlorate Oxidiser slot adds 15 % to every batch it covers (one oxidiser
  covers four buckets), and a Raw Ilmenite line refines each Raw Ilmenite into a Titanium Ingot plus oxygen, pushed
  into an adjacent Gas Tank or gas pipe. Existing refineries keep their contents and settings.
- **Worlds chapters in the Star Guide**, one per world (Luna, Mars, Cindara, Glacira, Greenxertz, Nyxara): land,
  mine the local ore, build with a block only that world gives you, weather its storm (on Luna, its night) for two
  minutes under open sky, and root your first terraformed ground. Your progress in the earlier chapters is untouched.
- **Quest pack: Worlds Apart.** With NeroQuests installed, a new chapter gives every world its own four-quest line.
- **Server caps** for the new spreading, drifting, growing and exploding blocks: `blocks.sporeMossCap`,
  `blocks.shadowLichenCap`, `blocks.regolithDriftCap`, `blocks.ashLayerCap`, `blocks.frostCrystalCap`,
  `blocks.dawnbandCap`, `blocks.gravityOverrideCap` and `blocks.methaneChainCap` lower (never raise) the per-chunk
  limits.
- **New block tags for datapacks:** `nerospace:airtight`, `nerospace:lightning_safe`, `nerospace:hydration_immune`,
  `nerospace:xertz_rootable`, `nerospace:beam_refractors` and `nerospace:lava_immune`; mods that build beams can use
  the `api.optics.BeamRefraction` helper.
- **For mod authors:** three anonymous threshold channels on Neroland Core (`nerospace:planet_first_visit`,
  `nerospace:weather_survived`, `nerospace:station_module_built`; the scope is a planet or a module kind, never a
  player), a `nerospace:hook/worlds_briefing` quest hook, and player record gates
  `nerospace:worlds/<planet>/weather` and `nerospace:worlds/<planet>/terraform`.
- **Luna, Mars and Nyxara Compasses**: creative-only travel compasses for the new worlds, like the Station,
  Greenxertz, Cindara and Glacira ones (no recipe). The Nyxara Compass sets you down in the twilight band.

#### Changed

- Now requires Neroland Core 1.17.0 or later.
- **Rocket reach is cumulative.** A rocket reaches every destination of its own tier and the tiers below it, so Tier 2
  to 4 rockets fly to Luna and Tier 3 and 4 rockets to Mars. Nyxara still needs Deep Space progress. Each tier's
  pre-selected destination is unchanged.
- **Solar panels on planets follow the planet's day.** A panel peaks at that planet's noon, dips at night and in a
  Mars dust storm, and over a full day gives at least the old constant double rate on every planet (peaks are higher
  to make up for the nights). The station stays a constant double rate. Set `solar.clockDriven=false` to restore the
  old constant output.
- **Founding a station from a rocket now uses a Station Charter**, taken when you arrive (never at launch). Without
  one you dock at the origin platform and get a message; "New Station" is hidden in the dock list while you carry no
  charter.
- Rockets no longer land at the coordinates you launched from on another world; with no pad to use they look for a pod
  site near the planet's arrival area or near your old home pad.
- **Landing Pods now hold the arriving rocket instead of a kit.** The rocket you flew (with its leftover fuel) stands
  on the pod, ready to fly again, rather than being packed into the pod as an item and fuel canisters.
- **Screens and HUD refresh.** The Star Guide has a scrolling chapter list with the Worlds chapters by planet name,
  bonus steps marked with a star, a progress counter and scrollable guide text. The Station Console lines up its rows,
  shows one Build row per module with its cost (missing materials in red) and pad cards on the Docking tab. The Launch
  Controller uses icons for its pads, wall, gantry and hub gauges and `◀ name ▶` destination arrows. Long labels are
  shortened with "…" and shown in full in a tooltip. The HUD adds icons to its status lines, a weather line with an
  intensity bar, a Geiger icon and a planet clock dial that shows sunrise on the right and noon at the top, and names
  the phase for two seconds when it changes, including Cindara's *Eclipse*, Luna's *Earthrise* and Glacira's
  *Twilight* (client options `hud.clockDial`, `hud.clockDialScale`, `hud.weatherLine`).
- **Planet art pass:** new skins for the Ember-kin, Frostbound, Duskborn and the Dust Strider, models for the Moon
  Hopper, Dusk Moth and Salvage Drone, a violet Gravity Shard block, readable Luna footprints, a deeper Dust Devil pit,
  spawn eggs for the new creatures and a Rad Lining icon.
- Gravity, hazards, terraform results, villagers, quarry speed and meteor showers now come from each planet's
  definition; the three original planets and the station behave as before.
- The gallery backdrop dimension and the orbital station no longer count as planet surfaces for meteor material
  weighting.
- A pad you name-tag on a station keeps its name.

#### Fixed

- A rocket no longer lands on top of a rocket parked on a pad whose area had not finished loading: it steers to the
  next spot during the descent, or sets down on a Landing Pod nearby.
- "Send visitor rockets home" no longer strands a visitor: it does nothing while a player who is not the owner, a
  member or an operator is on the station, and tells everyone on the station when rockets are sent.
- Pressing Launch (rocket screen or Launch Controller) while someone else is seated in the rocket no longer launches
  them; only the seated player can launch an occupied rocket.
- On Forge, the jar now embeds Sentry 8.60.0, like the NeoForge and Fabric jars (it embedded 8.45.0).
- On Minecraft 26.3, clicking a destination in the Rocket screen or the Launch Controller works again (left clicks were
  ignored, so the destination never changed).
- The Rocket screen and the Launch Controller now show Nyxara as locked until you have deep-space clearance. Before,
  it looked selectable, the pick was refused with "the rocket kept its course", and the rocket flew to its previous
  destination. When a pick is refused, both screens now give the server's reason.
- In creative mode, Core progression gates no longer block choosing or launching to a destination. Survival,
  adventure and spectator players still need clearance.
- On Minecraft 26.3, Nerospace blocks are now recognised by terrain height checks: rain and snow stop on modded ground,
  mobs spawn at the right height, and ores placed by height generate again.
- On Minecraft 26.3, creatures and alien villagers spawn on Nerospace planets again (26.3 had been ignoring every
  Nerospace biome's spawn list).
- Crafting recipes now unlock in the recipe book the first time a player picks up one of their ingredients.
- The shared origin platform at the orbital station is no longer rebuilt on every arrival, so changes players make to
  it are kept.
- Mega-Cities are now always built whole. A city whose centre fell near a chunk edge lost part of its wall and plaza
  (and logged a "far chunk" error for each lost block); cities are now centred on their chunk. Only newly generated
  cities change.

#### Privacy

- **`/nerospace privacy export`**: any player can see everything Nerospace stores about them (planets reached,
  stations owned and station memberships, Village Cores, Cargo Pads, routes and cargo flights, oxygen, Star Guide
  markers and reputation with loaded Alien Villagers) as JSON shown only to them. Nothing about another player is
  included.
- **Village Cores no longer store the owner's name**; chat shows the owner's name only while they are online
  ("another player" otherwise).
- **Village Cores in unloaded areas are now reached by erasure, even after a restart.** Nerospace keeps a small index
  of where claimed Village Cores are (a new world file, `nerospace:village_cores`), holding each owner only as a salted
  one-way hash (pseudonymised, not anonymous: the server can recognise a known player's hash). When a player is erased,
  a core whose chunk is not loaded becomes a position-only "clear on next load" entry; the core is unclaimed the moment
  it loads and the entry is deleted. Only for an erased player who had visited a planet with villages, the hash is
  kept as an erasure key for 30 days (at most 256 keys), to clear a 1.x core that has not loaded since the update. If
  any of these bounded lists fills up, the server log shows a count-only warning.
- **Alien Villager reputation in unloaded areas is now erased after a restart too.** A villager that loads after its
  chunk sat unloaded through an erasure drops the erased player's reputation as it loads, using that same 30-day
  erasure key; no new data is stored for it.
- Erasure now also removes you from every station's member list and drops your launch cooldown. Station members are
  stored by account id only, never by name, and members of a station can see each other.
- Removing a station with `/nerospace station remove` no longer broadcasts the result to operators, so the server log
  no longer records the player's name next to the station's name.
- `PRIVACY.md` lists every store, including the ones that hold no personal data.

## [1.6.0] - 2026-10-23

### Changed

- **Rockets rebuilt as detailed, animated hulls.** Every tier is a new model: a stepped nose cone,
  plated hull with tier livery and numeral, an engine bell you can see into, raked tail fins, four
  landing legs, a boarding hatch with a ladder, navigation beacons and a strobe. Each tier adds to the
  last — Tier 2 gains twin strap-on boosters and a spinning radar dish, Tier 3 a main bell ringed by
  four verniers, fold-out solar wings, a scanning dish boom and a panoramic canopy, Tier 4 a wide
  five-engine core with four boosters, grid fins, heavy legs and the tallest nose.
- **The cockpit is real.** The window band is cut out of the hull and glazed from the inside with tinted
  glass; behind it is a lit cabin liner with a console, screen, ceiling lamp and wall strips. The rider's
  eyes sit exactly on the window band of their tier, so you look out through the glass in first person
  and onlookers see the lit cockpit (and, while the hatch is open, straight in through the doorway).
- **Launch animations.** On the pad the hatch stands open while nobody is aboard, dishes turn or scan,
  beacons blink and solar wings stand deployed; fuelled hulls vent a little vapour. On launch the hatch
  seals, additive exhaust plumes bloom and flicker under every bell, the hull shudders, a pad cloud rolls
  outward, wings and the dish boom fold in; during the climb the landing legs sweep up along the hull,
  the bells gimbal, grid fins deploy and the boosters cut off and fall away past two-thirds of the ascent.
- Rockets are now lit by the world (hull and glass) with only lamps, beacons and exhaust full-bright, so
  they no longer glow at night. Visual scales are now 1.5 / 1.8 / 2.1 / 2.4 (cargo 1.9); the hull is
  culled on its visual envelope, so a tall rocket no longer vanishes when its small hitbox leaves view.

### Internal

- Rocket geometry, Blockbench files and texture sheets are generated from one spec,
  `tools/rocket_models.py` (also run by `genAssets`); the hand-mirrored 128×128 painter and the
  `RocketT2Model`/`RocketT3Model`/`RocketT4Model` classes are gone, and `model_sync.py` no longer
  tracks the rockets. Client runtime checks: `docs/RUNTIME-VERIFICATION.md` → "Rocket visuals".

## [1.5.7] - 2026-10-20

### Changed

- **Internal: saved-data crash recovery now comes from Neroland Core.** Nerospace's own copy of the
  corrupt-save guard was removed and all of its saved data (meteor events, planet visits, launch pads,
  stations, oxygen fields and contributions, terraformers and terraform overlays) now uses the shared
  guard that ships in Neroland Core 1.15.0, as cargo routes already did. Existing last-known-good
  backup files keep the same names and are still used. The shared guard also catches save files that
  load silently empty or half-read, restoring the backup instead of overwriting it. Nothing changes
  in gameplay.

## [1.5.6] - 2026-10-20

### Fixed

- **Opening the Launch Controller no longer crashes the game** (MC-NEROSPACE-X). In 1.5.5 the build
  screen tried to show the tier of the pad in place before the client had room for it, so opening the
  console crashed with "Rendering screen". The screen now opens normally and shows the built tier.

## [1.5.5] - 2026-10-19

### Changed

- **Hand-built launch pads now say when they're ready.** Placing the block that completes a pad tier
  (a single pad, the last pad of a 3×3, the 16th Station Wall of the ring, or the Launch Gantry of a
  Heavy Launch Complex) shows "✔ Launch pad ready: Tier N — place a rocket" above the hotbar with a
  chime and particles, so it's clear the only step left is to place a rocket. Placements that don't
  complete a tier stay silent.
- **Clearer launch pad report.** Right-clicking a pad with an empty hand now gives three short,
  colour-coded lines: the tier (in bold gold) and block count, a green "✔ Ready — place a rocket" line
  while no rocket is docked, and a muted gray hint for the next tier.
- **The Launch Controller follows pads built by hand.** It now reads the formation in front of it and
  raises its selected tier to match, instead of staying on whatever tier was last picked in its menu.
  Its build screen also shows the tier of the pad in place.

## [1.5.4] - 2026-10-18

### Fixed

- **Breaking a Launch Controller no longer deletes the building materials inside it.** The Launch
  Pads, Station Wall and Launch Gantry blocks loaded into its slots now drop as items when any part of
  the console is broken, alongside the controller itself.
- **Ores drop their raw material again on Minecraft 26.3** (NeoForge, Fabric and Forge). Mining Nerosium
  (and Deepslate Nerosium), Nerosteel, Xertz Quartz, Cindrite or Glacite ore with a normal pickaxe dropped
  the ore block itself, as if the pickaxe had Silk Touch. Minecraft 26.3 changed the loot-table file
  format and silently ignored the old Silk Touch check, so the "drop the ore block" branch always won.
  The 26.3 builds now ship every Nerospace loot table in the new format: ores drop raw materials and gems
  (with Fortune), Silk Touch still gives the ore block, and creature drops and explosion rules work as
  intended. 26.1.2 and 26.2 were not affected.
- **Forge: no more client crash loop from the Meteor Tracker readout** (MC-NEROSPACE-W). When the Forge
  client's item registry no longer held Nerospace's items (for example after joining a server that does
  not run Nerospace), the Meteor Tracker check threw on every client tick. Registry entries can now be
  checked for presence on every loader, and the readout simply stays quiet while the item is absent.
- **An older JEI no longer crashes the recipe screen** (MC-NEROSPACE-V, follow-up to MC-NEROSPACE-T).
  The Nerosium Grinder, Fuel Refinery and Combustion Generator pages now show without their energy/time
  readout, instead of crashing, if the installed JEI lacks a widget method this build uses. Each jar also
  declares the oldest JEI it supports for its Minecraft line (26.1.2: 29.5.0.24, 26.2: 30.0.0.1,
  26.3: 31.0.0.3). JEI is still optional; only a JEI older than that is refused at launch.
- The Tier 2 and Tier 3 Solar Panels now need an iron pickaxe or better to drop, the same as the
  basic Solar Panel.

## [1.5.2] - 2026-10-18

### Fixed

- **Every silk-touched ore can be smelted.** Nerosteel, Xertz Quartz, Cindrite and Glacite ore blocks now
  smelt and blast into their ingot or gem, like Nerosium ore already did. Before, only the Nerosium
  Grinder could process them.
- **Nerosteel, Cindrite and Glacite blocks can be uncrafted** back into 9 ingots or gems, matching the
  Nerosium blocks.
- **The Star Guide Book and Star Guide pedestal accept a Nerosium Ore block** (stone or deepslate) as
  well as Raw Nerosium, so a player holding only ore blocks is never locked out of the guide.

### Documentation

- New wiki pages **Getting Started** (a plain step-by-step progression guide) and **Powering Machines**.
- Wiki corrected against the code: machines need a generator (the Nerosium Grinder never self-charged),
  generator, oxygen, pipe and solar numbers, launch fuel costs, launch-pad sizes per rocket tier, and
  configuration keys that no longer exist.

## [1.5.1] - 2026-10-17

### Fixed

- **Nerosium ore smelts again.** Silk-Touched `nerosium_ore` and `deepslate_nerosium_ore` (including
  blocks mined by a quarry fitted with a Silk Touch module) had no furnace or blast-furnace recipe, so
  they could not be turned into Nerosium ingots. The recipes were lost when the sources moved into the
  `common` module and are now restored.
- **Nerosium storage blocks can be uncrafted.** A Nerosium block crafts back into 9 Nerosium ingots and a
  block of raw Nerosium back into 9 raw Nerosium; both reverse recipes were lost in the same move.
- Nerosium ore is tagged `c:ores/nerosium` (item and block) like the other Nerospace ores, so mods that
  look ores up by common tag can find it.

## [1.5.0] - 2026-10-11

Quest-book content and the small progression signals behind it. Requires **Neroland Core 1.15.0**.
Nothing here depends on NeroQuests: the quest pack is plain data inside the jar and simply stays
dormant when NeroQuests is not installed.

### Added

- **Quest pack.** Ships a NeroQuests quest pack — chapter `nerospace:starfarers_log` "Starfarer's Log",
  19 quests — that appears in the quest book when NeroQuests is installed; inert otherwise, no
  dependency. The chapter walks the whole arc from the first Nerosium ingot through orbit, the planets,
  colonies, freight and terraforming, including one shared "world log" quest for a hundred deliveries.
- **Record gates.** Three player-scope Neroland Core gates — `nerospace:first_freight`,
  `nerospace:terraformed_ground` and `nerospace:living_world` — are opened beside the matching Star
  Guide advancements. `first_freight` uses Core's offline-capable overload, so an owner who logged off
  while their flight was in the air still gets the milestone. They have no `requires` and gate nothing.
- **World freight log.** The cargo-route store keeps one world-wide count of delivered flights (a plain
  number, tied to no pad or player) and publishes a `nerospace:cargo_delivered` threshold crossing on
  Core's bus at 1, 10, 100 and 1000 deliveries. Its scope is the destination dimension id only.
- **Hook gates.** Two player-scope record gates other mods may open to hand a player an effect:
  `nerospace:hook/reveal_star_guide_page` sends the player a hint naming their next Star Guide step
  (nothing is awarded), and `nerospace:hook/oxygen_top_up` refills the personal / suit tank to its normal
  maximum once. Each is applied on the server thread, or on the player's next login if they were
  offline, and the gate is closed again so it can be re-armed.

### Changed

- Neroland Core floor raised to 1.15.0 (the gate and threshold APIs above).

### Fixed

- The rocket screen's pad-destination button had two conflicting `gui.nerospace.rocket.pad` lang entries;
  it now reads `Land: <pad name>` as the screen intends.

Privacy: no new per-player data is stored by Nerospace — player-scope gates live in Neroland Core's gate
store, which Core's privacy notice covers — and no UUID is logged; see [PRIVACY.md](PRIVACY.md).

## [1.4.0] - 2026-10-11

Optional economy hooks for servers running **NeroEconomy** 0.3.0-beta.1 or later. Everything is off by
default: with NeroEconomy absent, or with the new amounts left at `0`, Nerospace behaves exactly as in
1.3.1.

### Added

- **First-visit reward** (`economyFirstVisitReward`). A player's first arrival at each planet can pay a
  one-off credit bonus from NeroEconomy's Reserve, within its daily payout limits. A refused reward
  (Reserve short, budget spent) tells the player why and is not retried.
- **Launch fee** (`economyLaunchFee`). Charged to the pilot of a crewed rocket or the requester of a cargo
  flight once every other launch check has passed; a player who cannot pay is refused the launch.
- **Docking fee** (`economyDockingFee`). Charged on top of the launch fee for flights bound for an orbital
  station. If the launch fee is refused afterwards, the docking fee is handed back.
- **`FlightRequestResult.Denial.CANNOT_PAY`**, appended to the public route API (existing ordinals are
  unchanged). The Cargo Pad shows it as *Cannot pay the flight fee*.

### Changed

- NeroEconomy is declared as an optional dependency (Fabric `suggests`, NeoForge `optional`, Forge
  `mandatory = false`) and compiled against `compileOnly`; it is never bundled or required.
- The planet-visit store keeps one world-wide counter of first visits (no player data), used to give
  each reward a unique, non-identifying request key. Older saves load unchanged.

Privacy: no new per-player data is stored, and no UUID is logged or put in a request key — see
[PRIVACY.md](PRIVACY.md).

## [1.3.1] - 2026-10-01

### Fixed

- **Each jar now refuses to load on the next Minecraft line.** The NeoForge, Forge and Fabric metadata
  declared only a minimum Minecraft version, so a jar built for one line (e.g. 26.2) would load on the
  next (26.3) and crash at runtime on a changed method signature. Every build now caps its range at the
  next minor line (26.1.2 → `<26.2`, 26.2 → `<26.3`, 26.3 → `<26.4`), so the loader shows a clear
  version mismatch instead.

### Changed

- **Recovered saved data no longer reports as a crash** (MC-NEROSPACE-S). When a corrupt `.dat` is
  recovered from backup or restarted fresh, the handled report is now sent before the error is logged,
  so the handled event wins the per-session de-duplication instead of an unhandled duplicate.
- **Registration failures on NeoForge and Forge are reported at their source** (MC-NEROSPACE-R / -8).
  A block or item whose constructor throws during registration is now captured with its real exception
  before being rethrown, instead of surfacing only as the follow-on "Trying to access unbound value"
  errors that named the victim rather than the cause. Loading fails exactly as before.

Crash reports stay anonymous and opt-out (`telemetryEnabled = false`); see [PRIVACY.md](PRIVACY.md).

## [1.3.0] - 2026-09-27

Cargo rockets and Cargo Pads, with a public route API for NeroLogistics.

### Added

- **Cargo rockets and Cargo Pads** (`docs/CARGO-ROCKETS.md`). A **Cargo Pad** is a launch-pad plate with
  a 27-slot hold (18 usable by default), a pipe-fed rocket-fuel buffer and a route selector; it is a cell
  of an ordinary 3×3 pad, so the existing tier validation, Fuel Tank pumping and Launch Controller layout
  all apply unchanged. An uncrewed **Cargo Rocket** (new Cargo Hull intermediate; recipes on the Greenxertz
  ladder behind the Tier 2 rocket) carries the hold to another Cargo Pad or a founded station in any
  Nerospace dimension. Flights are server-side timers derived from the planet registry (time from the
  gravity of both ends and whether a dimension boundary is crossed; fuel from payload mass and origin
  gravity — one class, unit-tested), consume rocket fuel, survive a server restart, never load a chunk to
  deliver, hold and retry when the destination is missing or occupied, and after a timeout drop the
  remaining manifest as a **Cargo Crate** item rather than losing it. Schedules: manual, launch-when-full,
  launch every N minutes; per-route **Return empty** flies the hull home. Universal Pipes and their filters
  work on every face of the pad through Core's side configuration.
- **Public route API** `za.co.neroland.nerospace.api.route` (semver-stable, additive; the existing
  `NerospaceRoutes` facade is untouched): `RouteApi` (pads visible to a player, quotes, flight requests,
  flight queries, cancel), `PadHandle`/`RouteHandle`/`FlightHandle` snapshots, `FlightState`,
  `ScheduleMode`, `RouteQuote`, `FlightRequest`/`FlightRequestResult`, and the `RouteEvents` bus
  (`PadRegistered`, `PadUnregistered`, `FlightDeparted`, `FlightArrived`, `FlightHeld`, `FlightDropped`).
  Shaped for NeroLogistics' `RouteProvider`/`ShipmentManager` seams — see
  `docs/CARGO-ROCKETS.md`.
- **Star Guide chapter "Freight"** (Cargo Pad → Cargo Rocket → first unattended delivery, code-granted).
- NeroLink module section **`route`**: the requester's own Cargo Pads and cargo flights, by owner UUID only.
- Config (Core-managed, server-authoritative): `cargoPadSlots`, `cargoFuelCapacity`,
  `cargoTravelTimeMultiplier`, `cargoHoldRetrySeconds`, `cargoHoldTimeoutMinutes`,
  `cargoFlightRetentionDays`, `cargoMaxFlightsPerOwner`, `cargoMaxPads`.
- `en_za` language file (the new strings; everything else falls back to `en_us`).
- `/nerospace gallery` gains a **Freight** exhibit north of the rocket row: two routed Cargo Pads on 3×3
  footprints, pad A with a fuelled Cargo Rocket, a loaded hold, a Fuel Tank and a rocket-fuel pipe into
  its buffer, pad B with an extraction pipe into a chest — open A and press Launch.

### Privacy

- One new store, `nerospace:cargo_routes`, guarded by Neroland Core's `SavedDataRecovery` (Nerospace is
  now 6/6) and registered with `PlayerDataErasure`: erasure removes the player's routes, anonymises their
  pads and flights, drops them from pad access lists and rewrites the backup at once; in-flight cargo is
  delivered or crated, never deleted. Completed flight records are pruned after `cargoFlightRetentionDays`
  in-game days. Verified with Core's `ErasureConformance` harness in the unit tests. Logs and telemetry
  breadcrumbs carry flight ids only. `PRIVACY.md` lists the store.

## [1.2.0] - 2026-09-24

EMI support for the Nerospace machine pages, and its JEI pages now show on Fabric.

### Added

- **EMI support.** The Nerosium Grinder, Fuel Refinery and Combustion Generator pages that JEI already
  had now come from a native EMI plugin too. Official EMI has no Minecraft 26.x release, so this targets
  the community EMI Unofficial Port (Unstable) on NeoForge and Fabric; that port has no Forge build. With
  JEI and EMI both installed, the pages show once. EMI stays optional.

### Fixed

- **JEI pages now appear on Fabric.** JEI on Fabric only loads plugins listed under the `jei_mod_plugin`
  entrypoint and ignores the `@JeiPlugin` annotation, so Nerospace's grinding, refining and combustion
  fuel pages never showed there. NeoForge was not affected.

## [1.1.1] - 2026-09-24

Gas interop with NeroTech through the Universal Pipe, plus three crash-report fixes. Pair it with
NeroTech 0.2.1-beta.1 so both mods use the same oxygen.

### Fixed

- **Universal Pipe gas layer now works with NeroTech and every Neroland Core gas** (Neroland/nerotech#9).
  The gas buffer is Neroland Core's id-keyed store instead of Nerospace's oxygen-only enum, so a line
  can carry hydrogen and any other Neroland gas. The pipe now finds a neighbour's gas storage through
  Core's shared `nerolandcore:gas` capability first, then through Nerospace's own `nerospace:gas`.
  NeroTech's Electrolyzer, Chemical Processor and Gas Turbine now connect and exchange gas, and a Core
  Gas Tank holding a gas other than oxygen no longer looks empty to the pipe. Per-face side-config gating
  on Nerospace machines is unchanged, because those machines are only registered on `nerospace:gas`.
- The pipe is now also exposed on `nerolandcore:gas` on NeoForge, Forge and Fabric, so NeroTech machines
  can push into it and pull from it directly. The existing `nerospace:gas` exposure is kept.
- One oxygen across the ecosystem: `nerotech:oxygen` (NeroTech's old id) is read as `nerospace:oxygen`
  by the pipe and by Nerospace's oxygen consumers, so oxygen that NeroTech stored in a Core Gas Tank
  feeds airlocks and the Launch Controller. A tank that still holds the old id keeps accepting oxygen.
- Gas stream colour follows the carried gas: cyan for oxygen, pale blue for hydrogen, grey for
  anything else. The empty-hand pipe readout names the gas.
- Existing pipes keep their gas: the old `Gas` save value (`"oxygen"`/`"empty"`) is migrated to the
  full id on load.
- **Gravity no longer loads chunks from the server tick.** The terraformed-ground check read the chunk
  with a blocking load. For an entity on a chunk edge that nested load ran other chunk work mid-tick and,
  with C2ME, crashed the entity-section manager (`ConcurrentModificationException`). Gravity now reads
  only already-loaded chunks and skips entities whose chunk is not ready yet.
- **JEI Fuel Refinery page no longer fails on NeoForge.** When JEI starts before the rocket fuel's
  registry data is ready, the output slot shows the Rocket Fuel Bucket instead of throwing
  "Components not bound yet" and dropping the whole category.
- **Crash reporting ignores errors Nerospace did not cause:** exceptions thrown inside another mod's own
  code (for example a recipe viewer building a Nerospace mob while its own config is not loaded), and
  vanilla's "Invalid block entity" message for saved data whose block was replaced. Nothing else changes
  about what is sent.

## [1.1.0] - 2026-09-20

Minecraft **26.3** support, plus one advancement fix.

### Added

- **Minecraft 26.3** as a new Stonecutter node on every loader — NeoForge `26.3.0.7-beta`,
  Forge `26.3-66.0.2` and Fabric (fabric-api `0.161.0+26.3`, NeoForm `26.3-1`) — built alongside
  26.1.2 and 26.2, so every release now ships **nine** loader × version jars.

### Changed

- VS Code run/debug configurations (`.vscode/launch.json`, `.vscode/tasks.json`) gain the three
  26.3 cells; the "Build all" task now builds all nine.
- CI (`multiloader.yml`, `publish.yml`) builds, attaches and publishes the 26.3 jars.
- Requires **Neroland Core 1.13.0** (was `1.10.0`) — the first Core release with a 26.3
  build. The loader range still derives from the pin (`[${nerolandcore_version},2.0)`).
- JEI pins moved to the newest published builds on each Minecraft version: `29.40.0.101` (26.1.2), `30.35.0.223` (26.2) and `31.3.0.18` (26.3). Compile-time API only — JEI remains a soft dependency and the shipped jar gains no hard requirement. The `compat/jei` plugin compiles unchanged against all three.
- Now ships the `nerolandcore:battery`, `nerolandcore:fluid_tank`, `nerolandcore:gas_tank` and `nerolandcore:item_store` recipes (moved here from Neroland Core, ids unchanged). They are keyed on `c:ingots/nerosium` and `c:ingots/nerosteel`, which Nerospace owns — keeping them in Core made a Core-without-Nerospace world fail to load on 26.3, where recipes are a datapack registry and a missing ingredient tag is fatal.

### 26.3 port notes

- Block classes build their codecs through Core's `BlockCodecs` (26.3 removed block-type codecs); `codec()` is kept without `@Override` so one source compiles on every version.
- 26.3 API differences are handled with Stonecutter blocks: `PoseStack#rotate` (was `mulPose`), the new `Prediction` argument on `drop` / `placeItemBackInInventory`, `setPermanentlyInvulnerable`, and similar renames.
- Worldgen: Hamlet, Ruin and Mega-City implement 26.3's data-driven `Feature` interface; their codecs are registered in `FEATURE_TYPE`, and the ore and structure features ship as `worldgen/feature/*.json` in the `resources-26.3` overlay. The `configured_feature` JSON stays in place for 26.1.2 / 26.2.
- Falling meteors and rockets use `LinearInterpolationHandler` on 26.3, where `Entity` owns interpolation.
- Fixed: the *New Life* guide advancement never loaded, because its entity predicate used the legacy `type` key. It now uses `minecraft:entity_type`, with a 26.3 variant in the overlay.
- Build: the shared `common/` Java source is now preprocessed by Stonecutter for every non-active node (`stonecutterProcessCommon`), so common code can carry `//? if >=26.3 {` blocks, and `common/src/main/resources-<mc>` overlay folders are merged over the shared resources for matching nodes (`mergeCommonResources`). The active node still compiles the raw `common/` folder.
- Build plugins aligned with Neroland Core: ModDevGradle `2.0.147` (the older 2.0.141 cannot set up NeoForge 26.3), ForgeGradle `7.0.40`, Stonecutter `0.9.8`.

## [1.0.4] - 2026-08-31

### Added

- **`welcomeMessageEnabled` config key** (default `true`). Set it to `false` in
  `config/nerospace.properties` to suppress the two-line welcome — the Star Guide Book prompt and the
  feedback link — that Nerospace posts in chat when a player joins the world. Server-authoritative and
  re-read on every join, so `/neroland config reload` applies it without a restart.

## [1.0.3] - 2026-08-30

Additive patch: a new public API package, no breaking change to any existing type.

### Added

**Cross-mod fluid and item interoperability**

- Nerospace now speaks the **platform-standard fluid and item handlers** on all three loaders, both as
  a provider and as a consumer: `Capabilities.Fluid.BLOCK` / `Capabilities.Item.BLOCK` on NeoForge,
  `FluidStorage.SIDED` / `ItemStorage.SIDED` (Fabric Transfer API v1) on Fabric, and
  `ForgeCapabilities.FLUID_HANDLER` / `ForgeCapabilities.ITEM_HANDLER` on Forge. Until now the
  Universal Pipe and every Nerospace tank and machine spoke only Nerospace's own mod-private
  capabilities plus vanilla `Container`, so a pipe simply refused to grow an arm toward another mod's
  tank or machine — which made the Fluid Tank hard to use as anything but a Nerospace-only endpoint.
- In play: a **Universal Pipe** now connects to, pulls from and pushes into another mod's fluid tanks,
  item machines and pipes, and **another mod's pipes can pull fluid or items straight out of** a Fluid
  Tank, Fuel Tank, Fuel Refinery, Quarry Controller, Launch Controller or Universal Pipe. Every block
  that already offered fluid on Nerospace's own capability now offers it on the standard one as well;
  the mod-private path is still tried first, so Nerospace-to-Nerospace behaviour is unchanged.
- **Per-face I/O modes and filters apply to foreign neighbours** exactly as they do to Nerospace ones —
  a face disabled in the side config looks shut to another mod's pipe too. This adds reach without
  giving up any control over what moves where.
- **Gas is deliberately not bridged.** There is no cross-mod standard for it, and Nerospace's oxygen is
  not a fluid, so the gas layer stays on Nerospace's own capability and Neroland Core's. Nothing about
  it changes.
- Worth stating plainly: this makes Nerospace speak the standard APIs. Whether any *particular* other
  mod interoperates still depends on that mod using them too.
- **One deliberate exception: the Rocket Launch Pad.** The pad's fluid connection is a one-way sink
  into a docked rocket — it can be filled but never drained — and the standard handlers are
  transactional, meaning another mod may insert and then roll back as a routine way of asking "how
  much would you take?". A sink cannot honour that rollback, so the pad is reachable through
  Nerospace's own pipes only. Fuel a rocket from another mod by piping into a **Fuel Tank** beside the
  pad, which auto-fuels as before.
- New platform seam `za.co.neroland.nerospace.platform.ItemLookup` alongside the existing
  `EnergyLookup` / `FluidLookup` / `GasLookup`, with exactly one implementation and a
  `META-INF/services` entry per loader cell. `FluidLookup` now falls back to the platform-standard
  handler when a neighbour does not answer Nerospace's own.

**Evaporator Module (`nerospace:evaporator_module`)**

- A new upgrade-module card for the Quarry Controller's module slot. With one installed the quarry
  **destroys liquids on sight** instead of buffering them at all, so its fluid tank stays empty and
  there is nothing to pipe away. Use it for a dig you know will hit water or lava and whose fluid you
  do not want; leave the slot for another card when you would rather keep what it collects.
- Crafted with the same shape and cost as the other module cards — Nerosteel Ingots and Redstone around
  a signature centre item, here **Blaze Powder**.
- Its texture is placeholder art for now.

### Changed

**The quarry no longer stops for liquid**

- The Quarry Controller's fluid handling is now best-effort instead of all-or-nothing: it buffers what
  fits in its **16,000 mB** tank and **destroys the rest** as it digs, so a dig that reaches an ocean or
  a lava lake keeps going rather than waiting for somewhere to put the fluid.
- It clears at most **64 source blocks per mining tick**, so a large body of water drains steadily over
  a few seconds instead of disappearing in one spike — and a single tick's work stays bounded.
- Buffered fluid still auto-ejects into any adjacent fluid store, which — per the interop change above
  — now includes other mods' tanks and pipes.
- The `fluid_full` pause reason is retired: nothing raises it any more. The **output buffer** still
  pauses the dig when it cannot fit a drop, so mined *items* are never voided.

### Fixed

**A quarry over water used to stall for good**

- The Quarry Controller paused with reason `fluid_full` the moment its 16,000 mB buffer filled — which
  is **16 source blocks** — or the moment it met a second fluid type, and it resumed only if something
  drained the tank. A dig that reached a lake or an aquifer therefore stopped dead and stayed stopped
  with everything else about it healthy. It now never stalls on liquid (see above).

**Public integration API (`za.co.neroland.nerospace.api`)**

- `NerospaceEnvironment.at(level, pos)` returns an immutable `EnvironmentSnapshot` — atmosphere,
  hazard, gravity, oxygen (0-15), terraforming stage (0-3) and breathability — so another mod can ask
  what a position is like without touching Nerospace's internal managers. It fails closed to a vacuum
  snapshot on unloaded chunks and never forces a chunk to load or generate.
- `NerospaceVisits` + `PlanetVisitEvents` answer "has this player ever reached Cindara?" and fire once
  on a genuine first visit. This is the half no amount of live event listening can reconstruct for a
  mod installed after the fact.
- `NerospaceOxygen` accepts bounded, expiring external oxygen contributions (max radius 64, strength
  15, one hour), keyed by a caller-owned source id, so another mod's life support can feed Nerospace's
  breathability and environment answers.
- `NerospaceTerraforming` applies and rolls back reversible regional overlays that change what
  Nerospace *reports* without rewriting a single block. **Denies every mutation until the server
  installs a `TerraformClaimPolicy`** — an unauthenticated regional environment override would be a
  griefing tool. Each region records the physical chunk stage underneath it, so a rollback restores
  that baseline rather than erasing real progress.

### Changed

- Breathability now also honours an active terraforming overlay and external oxygen contributions,
  alongside the existing terraformed-chunk flag, oxygen field and launch-pad safe radius.

### Privacy

- Planet visits are the only new player-keyed store: a UUID and a set of planet ids, with no
  timestamps, coordinates or movement trail. It is registered with Neroland Core's shared
  `PlayerDataErasure` hook and, like station ownership, an erasure request is pushed into the
  saved-data backup file immediately rather than at the next periodic pass.
- Oxygen contributions and terraforming overlays record no player at all. Their ids are caller-owned
  and are documented as never permitted to encode player identity, because Nerospace persists them
  verbatim.

## [1.0.2] - 2026-08-10

### Added

**NeroLink companion module (`za.co.neroland.nerospace.link`)**

- Nerospace now registers a module with Neroland Core's link registry, so the NeroLink companion
  bridge serves it instead of reporting `nerospace: absent`. Schema v1.
- Five read-only sections: `rockets` (tier, fuel, oxygen, power, launch readiness + nearby launch-pad
  tiers), `stations` (the stations **you** own, plus registry capacity as plain counts), `planets`
  (gravity / airless / hazard, plus which worlds you have reached), `life_support` (your oxygen tank,
  suit tier and hazard shield) and `star_guide` (your chapter/step progress and next step).
- Two deliberately conservative actions: `rename_station` (owner-gated, online-required, runs the same
  server-side path as the in-game naming console) and `acknowledge_alert`. **Nothing** in the module
  can launch a rocket, move a player or edit the world from a phone.
- Three live events: `oxygen_low` and `rocket_landed` (owner-scoped), and a deliberately anaemic
  `station_state` broadcast carrying only a slot number, a dimension and a state word.
- New config key `linkModuleEnabled` (default `true`, server-authoritative) switches the whole module
  off; it is re-checked on every snapshot, action and publish, so `/neroland config reload` applies
  immediately.
- **Privacy:** every section is filtered by the requesting player's UUID. No other player's station,
  oxygen value or Star Guide step can appear in a response; ownership of other players is never
  emitted, not even as a name. Operator status is deliberately not honoured. Rockets and launch pads
  have no owner in Nerospace, so that section reports only what you could already see from where you
  stand (a 128-block radius around you, while online) rather than a server-wide roster.

**Per-loader Maven artifacts published to GitHub Packages**

- The release workflow now publishes all six `nerospace-<loader>-<mc>` artifacts after the build, so
  sibling Nero mods can compile against `za.co.neroland.nerospace.api` from a remote repository
  instead of reaching Nerospace by reflection.

**Marker-less quarry setup (frame outline)**

- The quarry area can now be defined **without landmarks**: outline a closed rectangle with
  hand-placed **Frame Casing** (it is now a placeable block item that places `quarry_frame`)
  and put the Quarry Controller beside it — the controller detects the complete perimeter
  (same plane, same size limits as the landmark path) and starts mining inside it immediately.
  The landmark flow is unchanged.
- The GUI now shows *why* the quarry is paused ("Paused — frame incomplete / out of power /
  output buffer full / fluid buffer full / out of Frame Casing / wrong planet").

**Public cargo-rocket route API (`za.co.neroland.nerospace.api`)**

- New semver-stable route surface for logistics consumers (NeroLogistics' `RouteProvider` seam):
  - `NerospaceRoutes` — static lookup facade: `endpoints()` (Home + Orbital Station + the three
    moons, stable order), `endpoint`/`isEndpoint`, `route(from, to)`, `routesFrom(from)`, and
    `isOpen(...)` liveness checks against loaded dimensions.
  - `RouteEndpoint` — immutable endpoint record (dimension key, display name, optional `PlanetId`).
  - `CargoRoute` — immutable directed route record carrying the minimum rocket tier (1–4), the
    per-launch fuel cost in millibuckets (the same cross-dimension launch cost a crewed rocket
    pays, `fuelCost`-config-scaled at query time), and a canonical transit duration in ticks
    (`TRANSIT_TICKS_PER_STEP` per step of separation in the destination order).
- Read-only and player-data-free; the internals (`rocket.Destinations`, `rocket.RocketTravel`,
  `rocket.RocketTier`) remain internal.

**Meteor Tracker is now craftable (survival)**

- New shaped recipe: a vanilla **Compass** with **Nerosteel Ingots** above and below and
  **Redstone Dust** at the sides. The tracker was previously creative-only. (The four
  destination compasses remain creative-only pending a rework.)

**Optional Energized Power interop declared**

- All three loader manifests now declare **Energized Power** as an optional/suggested
  dependency with `AFTER` load ordering, so its capabilities and `c:` tags are ready
  before Nerospace loads when it is installed. Nerospace stays fully independent of it.

### Fixed

**A refused GUI no longer reports as a successful one (MC-NEROSPACE-J)**

- The `MenuOpener` guard already stopped a Bukkit/Paper hybrid from taking the server thread down when
  a plugin choked on a modded item during `InventoryOpenEvent` — but 21 of its 22 call sites discarded
  the result and returned `InteractionResult.SUCCESS` regardless. They now return the new
  `MenuOpener.openOrConsume`, which reports `CONSUME` on a refusal. `FAIL` would be wrong: it does not
  consume the action, so the interaction would fall through to the held item and the player would place
  a block against the machine they were trying to open.
- An **Alien Villager whose trade screen was refused stayed locked forever.** `startTrading` set the
  trading player before opening, and nothing cleared it when the open failed — so the villager was
  flagged as busy with a player who had no window, and neither they nor anyone else could trade with it
  again. It is now released on refusal.
- Handled-failure telemetry was applying its `handled` / `source` tags through a scope that never
  reached the event, so every report arrived unlabelled, at error level, in its own new issue. The tags
  now land, the level is `WARNING` (a guard caught it; the server carried on), and reports are
  fingerprinted by guard **and** operation so hybrid noise collapses into one issue without swallowing
  a genuine bug in one of our own menus.
- **Privacy:** the guard's log line and telemetry payload identified the menu by its *rendered* title,
  which for a renamed Alien Villager is text a player typed on a name tag. It now sends the translation
  key or the provider class name, never player-authored text.

**Right-to-erasure now reaches Alien Villager reputation (POPIA/GDPR)**

- Each Alien Villager keeps a `UUID -> reputation` map in its own entity NBT — an undeclared **fourth**
  per-player store that Nerospace's Core erasure hook never touched, so an erased player's UUID could
  sit in villager NBT indefinitely. The eraser (now `data.NerospaceErasure`) sweeps every **loaded**
  level and drops the entry, and a villager whose chunk loads later in the same server session has the
  entry stripped as it reads its NBT. The residual gap — a villager in a chunk never visited again
  after a server restart — is documented in code rather than papered over; deliberately no persistent
  suppression list, because storing the very UUID we were asked to forget, forever, would be worse.
- The eraser's comment claiming an offline player's attachment data "resets to defaults on its own"
  was **wrong**: both `oxygen` and `star_guide_seen` are declared `serialize(...)` with `copyOnDeath()`
  and persist in the player's save file. The comment now states the real limitation, and an erasure
  that lands while a player is offline is completed the next time they log in during the same session.

**Machine blocks now drop themselves when mined**

- Several blocks used `requiresCorrectToolForDrops` but were missing from the
  `minecraft:mineable/pickaxe` tag, so **no tool ever counted as correct and they dropped
  nothing**: Fuel Tank, Fuel Refinery, Oxygen Generator, Terraformer, Hydration Module,
  Terraform Monitor, Star Guide, Solar Panel (all tiers), Quarry Controller, Rocket Launch
  Pad, Launch Gantry, Village Core (plus Meteor Core, Launch Controller and its filler for
  mining-speed parity). All are now pickaxe-mineable; loot-table-dropping ones also need an
  iron tool, matching the other machines. Solar Panel T2/T3 keep their one-item multiblock
  drop from code (their loot tables are now empty to prevent a duplicate drop).

### Changed

**Neroland Core dependency floor raised to 1.10.0**

- `nerolandcore_version` moves from `1.4.0` to `1.10.0` (six minors of drift). Core's V1 API is frozen
  and every minor in that range is additive-only, so no Nerospace code changed. The loader dependency
  ranges are derived from this single property — `[1.10.0,2.0)` for NeoForge/Forge and
  `>=1.10.0 <2.0.0` for Fabric — so an out-of-date Core is now refused at load time instead of
  crashing later at registration.

**Quarry frame lifecycle**

- **Breaking a frame block now drops a Frame Casing**, and the quarry notices the broken ring:
  it rebuilds the gap from its casing stock, or pauses with "frame incomplete" until the
  player patches the ring by hand or inserts casings into the frame slots.
- **A finished dig dismantles its frame**: the standing frame blocks are removed and their
  casings returned to the controller's frame slots (spilled at the controller if the slots
  overflow). Breaking the controller still drops everything it holds.
- **Breaking the controller mid-dig no longer silently deletes the frame.** The orphaned frame
  blocks now *decay*: each one crumbles (break effect, **dropping its Frame Casing** — the same
  drop as mining it yourself) at its own random moment, the ring slowly dissolving block by
  block over roughly the next 30 seconds to 4 minutes (tunable via the new
  `quarryFrameDecayTicks` config key). Placing a new controller beside a still-complete
  orphaned ring re-adopts it and stops the decay.

**Storage blocks moved to Neroland Core**

- The **Battery**, **Fluid Tank**, **Gas Tank**, **Item Store**, and **Trash Can** (the first
  four with their **Creative** variants) now ship in the shared **Neroland Core** library
  instead of Nerospace. Their ids changed from `nerospace:*` to `nerolandcore:battery`,
  `nerolandcore:fluid_tank`, `nerolandcore:gas_tank`, `nerolandcore:item_store`,
  `nerolandcore:trash_can` (and `nerolandcore:creative_*`), so every Neroland mod now shares one
  set of storage endpoints. They craft and behave exactly as before.
- Bumped the required **Neroland Core** dependency to **1.1.0** (the release that adds these
  blocks and the generic fluid/gas storage APIs; the Trash Can also brings Core's first menu
  type and client screen).
- The **Universal Pipe** still interoperates with all of these blocks — it bridges Core's
  `nerolandcore:fluid` / `nerolandcore:gas` (and energy / item) capabilities onto Nerospace's
  own `nerospace:fluid` / `nerospace:gas` lookups, so existing pipe networks keep working
  (including voiding into the Trash Can).

**Generators now push power directly (no cables needed)**

- The **Combustion Generator**, **Passive Generator**, and **Solar Panel** now default
  their energy **auto-eject to ON**: they push power into adjacent receivers every tick —
  machines, batteries, pipes, and (via Neroland Core 1.3.2's Forge-Energy fallback)
  third-party FE blocks. Auto-eject can still be toggled off per machine in the
  side-config UI.

**Quarry pacing rebalance**

- The quarry's mining interval increased from 8 to 10 ticks — a modest slow-down to
  rebalance throughput against its power draw.

**Neroland Core dependency bumped to 1.3.2**

- Brings the standard **Forge-Energy fallback** in Core's energy lookup: the **Universal
  Pipe** now connects to and transfers with third-party FE cables and machines (e.g.
  **Energized Power**) on NeoForge and Forge, and Core's **Battery pushes power into
  adjacent blocks** without cables. See Neroland Core's changelog for details.

### Build & CI

- New **auto-assign** workflow: the maintainer is assigned to newly opened issues and PRs
  (including forked PRs via a limited, API-only `pull_request_target`).
- `publish.yml` release-note extraction now tries the exact version section first, falls
  back to `[Unreleased]`, and only uses the placeholder when neither exists.

### Migration note (existing worlds)

- **Block-id aliases preserve existing placements.** Blocks already placed as
  `nerospace:battery`, `nerospace:fluid_tank`, `nerospace:gas_tank`,
  `nerospace:item_store`, or `nerospace:trash_can` (and `creative_*`) are remapped to
  the matching `nerolandcore:` block on load:
  - **Forge** — via Forge's `MissingMappingsEvent` (fully supported).
  - **NeoForge / Fabric** — modern NeoForge removed that event and Fabric never had
    one, so a small, strictly-scoped mixin remaps these ids at the registry
    lookup instead. It is `require = 0` (best-effort): if it can't apply on a given
    version it safely no-ops rather than crashing. **Verify on your save after
    updating**; if a placed block ever drops, break and re-place it with the
    Neroland Core variant — **items and stored contents are unaffected** regardless.

## [1.0.0-beta.1] - 2026-06-27

First public **beta** of Nerospace — and the first **multi-loader** build. Nerospace now runs on
**NeoForge, Forge, and Fabric**, across **Minecraft 26.1.2 and 26.2** (the alpha was NeoForge 26.1.2
only). Each download is published tagged with its exact loader + game version. This release carries the
full 1.0.0 alpha feature set (reproduced below) plus everything added since. Expect balance changes
before the stable release; please report issues on the
[tracker](https://github.com/Neroland/nerospace/issues).

### Added since 1.0.0-alpha.1

**Wider platform support**

- Now available on **NeoForge, Forge, and Fabric** for **Minecraft 26.1.2 and 26.2** — six builds in
  all, each one a self-contained jar tagged for its exact loader and game version on CurseForge and GitHub.

**Rocket return & the Launch Controller**

- The new **Launch Controller** block turns a launch pad into a full launch hub: a holographic preview
  of the docked rocket, powered operation, board-and-launch from the console, and clearer pad/fuel
  status feedback.
- **Rockets now come home** — return pads, arrival sites, and a return-travel system let you fly back
  from any world, with a named launch-pad registry so destinations and return points stay put.
- **Rockets carry oxygen life-support in flight**, and a launch pad can sink gas to keep the cabin
  breathable during ascent.
- **Founded stations gained ownership controls** — rename, claim ownership, and decommission your
  stations, with return-pad travel between them.

**Planetary gravity**

- Each world now has its own **gravity**. The Orbital Station is near-weightless, **Glacira** is a
  floaty low-gravity moon, **Greenxertz** is light, and **Cindara** sits closer to normal — so movement,
  jump height, and falling all feel different from planet to planet. Gravity affects everything: you,
  mobs, dropped items, arrows, falling blocks, and incoming meteors (which descend more slowly on
  low-gravity worlds). Individual biomes can carry a lighter or heavier pull than their planet's baseline,
  and **terraforming a planet restores normal, Earth-like gravity** to the ground you reclaim.
- New config option **`gravityMultiplier`** (`config/nerospace.properties`, range 0.1–10, default 1.0):
  a global scale on all gravity — set it below 1 for an even floatier game, or above 1 for a heavier one.
- Creative/op debug command **`/nerospace gravity`** reports the gravity in effect where you're standing
  (value, source, and your current gravity stat) for tuning and bug reports.

### Changed since 1.0.0-alpha.1

- Expanded anonymous crash-reporting context and tracing coverage (still opt-out, still scrubbed of
  personal data — see [PRIVACY.md](PRIVACY.md)).

### Full feature set (carried from 1.0.0-alpha.1)

**Materials & machines**

- Nerosium ore (stone + deepslate) with the full chain: raw → ingot, dust, storage blocks,
  and the nerosium pickaxe.
- The **Nerosium Grinder** — powered ore-doubling via nerosium dust.
- Planetary materials with their own chains: **Nerosteel** and **Xertz Quartz** (Greenxertz),
  **Cindrite** (Cindara), **Glacite** (Glacira).
- Generators: **Combustion Generator** (burns fuel) and **Passive Generator** (trickle charge).
- The **Fuel Refinery** — turns coal + blaze powder + energy into pipeable rocket fuel.
- Common `c:` tags on all ores/ingots/dusts/gems/storage blocks, and tag-based recipe inputs,
  for clean cross-mod and recipe-viewer compatibility.

**Logistics**

- The **Universal Pipe** — energy, fluids, gas, and items in one tube, with per-face ×
  per-layer modes, visible travelling items, and coloured flow streams.
- The **Configurator** tool + pipe config panel, item filters, and speed/capacity upgrades.
- Storage endpoints: Battery, Fluid Tank, Gas Tank, Item Store (+ creative endless variants).
- Loader-native capabilities exposed on every sensible block face (hopper/pipe automation works
  everywhere, including feeding rockets through the launch pad).

**Rockets & travel**

- Four rocket tiers with per-tier models: **Tier 1** (Orbital Station) → **Tier 2**
  (+ Greenxertz) → **Tier 3** (+ Cindara) → **Tier 4** (+ Glacira).
- The **3×3 Launch Pad** with formation gating, plus the **Heavy Launch Complex** — a 5×5 pad
  with a **Launch Gantry** (right-click to board) that Tier 4 requires and Tier 3 accepts as
  an alternative to its Station Wall ring.
- The **Fuel Tank** pad module — auto-fuels the deployed rocket (up to 480 mB/t on a Heavy
  complex), with canister auto-feed.
- A rocket UI with painted panel, segmented fuel gauge, trajectory arc, and destination cycling.

**Dimensions**

- **Greenxertz** — a green planet with its own ores and creatures.
- **Cindara** — a volcanic moon with a heat hazard.
- **Glacira** — a frozen moon with a cold hazard.
- The **Orbital Station** — and **player-founded stations**: rename a **Station Charter** in an
  anvil, fly there, and found your own named station anchored by a **Station Core** (up to 64
  stations per world, selectable as rocket destinations).

**Oxygen & survival**

- Airless dimensions with a per-block **oxygen field**: sealed rooms fill, leaks drain,
  doors/trapdoors/glass count as boundaries.
- The **Oxygen Generator** — grid-powered electrolysis producing pipeable O₂ — plus airlock
  refilling from Gas Tanks.
- The **Oxygen Suit** in two tiers, plus hazard variants: the **Thermal Suit** (Cindara heat)
  and **Cryo Suit** (Glacira cold) — unprotected exposure quadruples oxygen drain.
- An O₂ HUD gauge with suit/hazard badges.

**Terraforming**

- The **Terraformer** — expanding terrain conversion with staged maturation:
  **Rooted → Hydrated → Living**, including a water cycle fed by the **Hydration Module**
  (glacite), per-planet mature biomes with real weather, and the **Terraform Monitor** readout.
- Three breedable livestock species on terraformed ground: **Meadow Loper**, **Ember Strutter**,
  **Woolly Drift** (food + fleece drops).

**Creatures**

- Native mobs with bespoke models, animations, and glow layers: Xertz Stalker, Quartz Crawler,
  Greenling (Greenxertz), Cinder Stalker (Cindara), Frost Strider (Glacira).

**Progression & polish**

- The **Star Guide** — a pedestal block + guidebook opening an interactive 7-chapter
  progression tree (31 steps), backed by a full advancement tree.
- A creative `/nerospace gallery` showcase command with live demos of every system.
- Bespoke art across the board: shaped machine models, per-tier rocket geometry, per-creature
  textures, animated GUI gauges, fluid/gas visuals.
- Config: five clamped multiplier keys (`oxygenDrain`, `oxygenCapacity`, `energyRate`,
  `fuelCost`, `machineSpeed`) over internal base values — modpack-friendly tuning.
- Optional, anonymous crash reporting (Sentry, EU servers) with full disclosure in
  [PRIVACY.md](PRIVACY.md) and a `telemetryEnabled = false` opt-out.

## [1.0.0-alpha.1] - 2026-06-15

First public **alpha** of Nerospace, for Minecraft 26.1.2 on NeoForge. This pre-release carries
the full 1.0.0 feature set (see below) for early testing — expect rough edges and balance changes
before the stable release. Please report issues on the
[tracker](https://github.com/Neroland/nerospace/issues).

### Added

**Materials & machines**

- Nerosium ore (stone + deepslate) with the full chain: raw → ingot, dust, storage blocks,
  and the nerosium pickaxe.
- The **Nerosium Grinder** — powered ore-doubling via nerosium dust.
- Planetary materials with their own chains: **Nerosteel** and **Xertz Quartz** (Greenxertz),
  **Cindrite** (Cindara), **Glacite** (Glacira).
- Generators: **Combustion Generator** (burns fuel) and **Passive Generator** (trickle charge).
- The **Fuel Refinery** — turns coal + blaze powder + energy into pipeable rocket fuel.
- Common `c:` tags on all ores/ingots/dusts/gems/storage blocks, and tag-based recipe inputs,
  for clean cross-mod and recipe-viewer compatibility.

**Logistics**

- The **Universal Pipe** — energy, fluids, gas, and items in one tube, with per-face ×
  per-layer modes, visible travelling items, and coloured flow streams.
- The **Configurator** tool + pipe config panel, item filters, and speed/capacity upgrades.
- Storage endpoints: Battery, Fluid Tank, Gas Tank, Item Store (+ creative endless variants).
- NeoForge capabilities exposed on every sensible block face (hopper/pipe automation works
  everywhere, including feeding rockets through the launch pad).

**Rockets & travel**

- Four rocket tiers with per-tier models: **Tier 1** (Orbital Station) → **Tier 2**
  (+ Greenxertz) → **Tier 3** (+ Cindara) → **Tier 4** (+ Glacira).
- The **3×3 Launch Pad** with formation gating, plus the **Heavy Launch Complex** — a 5×5 pad
  with a **Launch Gantry** (right-click to board) that Tier 4 requires and Tier 3 accepts as
  an alternative to its Station Wall ring.
- The **Fuel Tank** pad module — auto-fuels the deployed rocket (up to 480 mB/t on a Heavy
  complex), with canister auto-feed.
- A rocket UI with painted panel, segmented fuel gauge, trajectory arc, and destination cycling.

**Dimensions**

- **Greenxertz** — a green planet with its own ores and creatures.
- **Cindara** — a volcanic moon with a heat hazard.
- **Glacira** — a frozen moon with a cold hazard.
- The **Orbital Station** — and **player-founded stations**: rename a **Station Charter** in an
  anvil, fly there, and found your own named station anchored by a **Station Core** (up to 64
  stations per world, selectable as rocket destinations).

**Oxygen & survival**

- Airless dimensions with a per-block **oxygen field**: sealed rooms fill, leaks drain,
  doors/trapdoors/glass count as boundaries.
- The **Oxygen Generator** — grid-powered electrolysis producing pipeable O₂ — plus airlock
  refilling from Gas Tanks.
- The **Oxygen Suit** in two tiers, plus hazard variants: the **Thermal Suit** (Cindara heat)
  and **Cryo Suit** (Glacira cold) — unprotected exposure quadruples oxygen drain.
- An O₂ HUD gauge with suit/hazard badges.

**Terraforming**

- The **Terraformer** — expanding terrain conversion with staged maturation:
  **Rooted → Hydrated → Living**, including a water cycle fed by the **Hydration Module**
  (glacite), per-planet mature biomes with real weather, and the **Terraform Monitor** readout.
- Three breedable livestock species on terraformed ground: **Meadow Loper**, **Ember Strutter**,
  **Woolly Drift** (food + fleece drops).

**Creatures**

- Native mobs with bespoke models, animations, and glow layers: Xertz Stalker, Quartz Crawler,
  Greenling (Greenxertz), Cinder Stalker (Cindara), Frost Strider (Glacira).

**Progression & polish**

- The **Star Guide** — a pedestal block + guidebook opening an interactive 7-chapter
  progression tree (31 steps), backed by a full advancement tree.
- A creative `/nerospace gallery` showcase command with live demos of every system.
- Bespoke art across the board: shaped machine models, per-tier rocket geometry, per-creature
  textures, animated GUI gauges, fluid/gas visuals.
- Config: five clamped multiplier keys (`oxygenDrain`, `oxygenCapacity`, `energyRate`,
  `fuelCost`, `machineSpeed`) over internal base values — modpack-friendly tuning.
- Optional, anonymous crash reporting (Sentry, EU servers) with full disclosure in
  [PRIVACY.md](PRIVACY.md) and a `telemetryEnabled = false` opt-out.

[1.0.0-beta.1]: https://github.com/Neroland/nerospace/releases/tag/v1.0.0-beta.1
[1.0.0-alpha.1]: https://github.com/Neroland/nerospace/releases/tag/v1.0.0-alpha.1
