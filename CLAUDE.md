# Project context for AI coding agents — nerospace

> Modrinth is temporarily being removed from the upload and is no longer being referenced. Avoid making references to modrinth.

> `AGENTS.md` and `CLAUDE.md` are kept byte-identical; update both together.

## The mod

- **nerospace** — a space-tech Minecraft mod: rockets + tiered launch pads, planets/dimensions
  (Greenxertz, Cindara, Glacira, the Asteroid Belt, orbital Station void), oxygen survival + space/hazard suits, power
  machines (generators, grinder, refinery, fuel tank, oxygen generator, terraformer, hydration),
  universal pipes (energy/fluid/gas/item), quarry, terraforming + meteors, alien village, Star Guide
  progression. Author: **Neroland** (Dario). Repo: github.com/Neroland/nerospace.
- Mod id: **`nerospace`** (matches the registry namespace + every loader manifest). Package root:
  `za.co.neroland.nerospace`.
- Targets **MC 1.20 – 26.4.1** (`mc_versions` in `gradle.properties`: 1.20–1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1)
  on **NeoForge, MinecraftForge/Forge, and Fabric** → **60 cells** (Fabric 21, NeoForge 19 from 1.20.2, Forge 20 without 1.20.5, which has no Forge release).
  **Java 17** for 1.20–1.20.4, **Java 21** for 1.20.5–1.21.11, **Java 25** for 26.x.
  Mappings = official Mojang names (26.x ships de-obfuscated; no Parchment).

## Working with Dario (the developer)

- **Keep responses concise and direct** — minimal verbosity, minimal formatting (he set this preference).
- **POPIA & GDPR**: keep all logging/telemetry/scripts compliant — only public version strings, never
  personal data. (Sentry telemetry is opt-out + scrubbed.)
- **NEVER commit or push automatically.** Leave changes **staged** in the working tree; Dario reviews and
  commits with **native git on his Windows machine — that is the source of truth.** Branches: `main`
  (release), `enhancement/multi-loader-support`, `refactor/post-port-cleanup` (current working branch);
  all pushed to origin. Recovery net if a change goes wrong: `git reset --hard @{u}`.
- **Python = pyenv (pyenv-win).** Repo tools auto-detect via `PYENV`/`PYENV_ROOT`, else
  `~/.pyenv/pyenv-win`; override with `-PpythonCmd=<path>`.

## Repo layout — FLATTENED cross-loader build (post_port.md Phase 2)

- **The build IS the repo root.** `common/` (shared, raw-vanilla source spliced into every node),
  `neoforge/` (ModDevGradle), `forge/` (ForgeGradle), `fabric/` (Fabric Loom). Root build files: `settings.gradle.kts`,
  `stonecutter.gradle.kts` (the REAL root build script — Stonecutter repoints `buildFileName` here; the
  root `build.gradle.kts` is a comment-only file kept for Dependabot), `gradle.properties`, `gradlew`, `gradle/`. Every build script is **Kotlin DSL**
  (`.gradle.kts`); each loader's `build.gradle.kts` is the central script for all of its nodes.
- **Shared build conventions.** The scripts apply the `za.co.neroland.*` convention plugins from
  [neroland-gradle](https://github.com/Neroland/neroland-gradle) (`settings`, `controller`, `neoforge`, `forge`,
  `fabric`) and hold only what Nerospace does differently, through the `neroland { }` extension: the renames, the
  legacy recipe/advancement/worldgen rewrites, armour and equipment assets, loader overlays
  (`<loader>/src/main/resources-<mc>`, `mergeLoaderResources`), the NeroEconomy compat dependency, test
  properties, the 1.20.x mixin additions and the 26.3 gallery capture. Change shared build behaviour in
  neroland-gradle, not here; plugin and loader-tool versions are pinned there.
- **Version/loader axis = Stonecutter.** Each loader×MC is a real node `:<loader>:<mc>`
  (`:fabric:26.1.2 :fabric:26.2 :fabric:26.3 :neoforge:26.1.2 :neoforge:26.2 :neoforge:26.3 :forge:26.1.2 :forge:26.2 :forge:26.3`). `common` is NOT a node — its source is
  spliced via `rootProject.ext.commonJava` / `commonResources`. Dep pins live in `gradle.properties` as
  `*_version_<mc>` keys; `mc_versions` lists every Minecraft line (the per-loader filters come from the `za.co.neroland.settings` plugin).
- **Version-specific code in `common/`.** Non-active nodes run `common/` through Stonecutter (`stonecutterProcessCommon`), so shared code uses the same `//? if >=26.3 {` blocks as the loader `src/` trees. Keep the files in the vcsVersion state, and never put a `*/` inside a disabled block. Datapack files whose format differs by version go in `common/src/main/resources-<mc>/`, which is merged over `common/src/main/resources` for every node at or above `<mc>` (`mergeCommonResources`).
- `legacy/` = the retired **standalone single-loader** project (kept until the port is 120% confirmed;
  NOT built or shipped). The cutover runbook is `post_port.md`.
- Shared at root (do NOT move): `tools/` (generators + the gradle-mcp server), `art/blockbench/`, `docs/`,
  `.github/`.

## Build & verify — gradle MCP ONLY (the agent sandbox cannot decompile)

- A local gradle MCP server (`tools/gradle-mcp/server.js`, MCP server `gradle`) runs `gradlew` natively
  with JDK 25. **`project_dir` = the repo root** (the default; the flattened build lives there).
- Build the cells: `mcp__gradle__gradle_build` tasks `[":neoforge:26.1.2:build", ":neoforge:26.2:build :neoforge:26.3:build",
  ":forge:26.1.2:build", ":forge:26.2:build :forge:26.3:build", ":fabric:26.1.2:build", ":fabric:26.2:build :fabric:26.3:build"]` → poll `mcp__gradle__gradle_status` until `outcome` is
  SUCCESSFUL/FAILED → on failure `mcp__gradle__gradle_log` (grep `\.java:[0-9]+: error`). A compile
  failure returns in ~1 s; a full build longer.
- Static analysis: `mcp__gradle__gradle_analyze` (runs `ecjCheck` = the VS Code Problems panel, via
  `tools/ecj.prefs`). **Baseline: 0 errors, ~25 pre-existing warnings** (nullness on Mojang codec/cap
  generics, redundant `(Fluid)`/`(int)` casts, 4 dead pipe-relay methods, 1 unused import). The task only
  FAILS on errors.
- **ALWAYS verify all 9 cells BUILD SUCCESSFUL + ecjCheck 0 errors before marking a task done.** Never
  sign off on an uncompiled change. The build does NOT validate lang/JSON — validate resource edits with
  `python json.load`.
- Resolving exact 26.x signatures when an `@Override` won't resolve: don't guess — register a temporary
  task that shells `javap` over `configurations.compileClasspath` and `println`s matching lines (run with
  config-cache off, capture the classpath at config time, DRAIN process output before `waitFor` to avoid a
  pipe deadlock, remove the task after). (Found this way: 26.1 merged `interact`/`interactAt` into
  `Entity#interact(Player, InteractionHand, Vec3)`.)

## CRITICAL — git from the agent (the sandbox mount corrupts .git)

- The Cowork sandbox **bash mount mis-reads/writes git internals** (`.git/index`, `packed-refs`): phantom
  detached HEAD, "bad signature", "unterminated line", stale reads. **Do NOT run git through bash.** Large
  bash in-place writes (>~25 KB, e.g. `sed -i`/python) also TRUNCATE files (lang/JSON) — use the Edit/Write
  tools for those.
- **Run native git via a temporary gradle init-script task executed by the gradle MCP** (runs on Dario's
  machine, where git is fine):

  ```groovy
  gradle.rootProject { tasks.register('x') { doLast {
      def p = ['git', /* args */].execute(null, rootProject.projectDir)
      p.waitForProcessOutput(System.out, System.err)   // DRAIN then wait (no deadlock)
  } } }
  ```

  Run it with `mcp__gradle__gradle_build` `tasks:['x']`, `extra_args:['--init-script','<ABS path on the dev
  machine>']` — do NOT add `--console=plain` (the MCP appends it; a duplicate makes gradle print usage).
  Read results from the native gradle log; delete the init script after. `git mv a b c … dir/` moves
  several items into a dir in one command. NEVER `git mv` the running wrapper (`gradle/`) — use an
  independent helper project. If a multi-source `git mv` fails partway, reconcile with `git add -A`.
  File CONTENT writes via Edit/Write DO propagate to disk; it's git metadata + cross-tool read-back that's
  unreliable — trust the native gradle log and Dario's native git over a bash `git status`.

## Conventions (cross-loader)

- **Resources are HAND-AUTHORED in `common/src/main/resources`** — the multiloader does **not** run
  datagen. Recipes/loot/tags/lang/blockstates/models/`items/` are committed JSON; validate with
  `python json.load` after any edit. (Datapack folders are singular: `recipe/`, `loot_table/`.)
- **Platform seams (ServiceLoader, no Architectury).** `common/.../platform/Services.java` loads 8
  services; each loader ships exactly one impl of each plus a `META-INF/services` entry:
  `IPlatformHelper` (name/dev/isModLoaded/isClient/configDir/version + the data-attachment getters/setters
  oxygen / terraformed / terraformStage / starGuideSeen), `EnergyLookup`, `FluidLookup`, `FluidFactory`,
  `GasLookup`, `ItemLookup`, `NetworkPlatform`, `registry.RegistrationProvider$Factory`. `ItemLookup` is
  the newest seam (cross-mod item transfer); `FluidLookup` now falls back to the platform-standard fluid
  handler when a neighbour doesn't answer Nerospace's own cap, and both seams also EXPOSE the standard
  handlers (NeoForge `Capabilities.Fluid/Item.BLOCK`, Fabric `FluidStorage/ItemStorage.SIDED` (Transfer
  API v1), Forge `ForgeCapabilities.FLUID_HANDLER`/`ITEM_HANDLER`) — mod-private cap tried first, so
  Nerospace-to-Nerospace behaviour is unchanged. Gas is deliberately NOT bridged (no cross-mod standard).
  **`common/` is effectively read-only for loader work — reuse the EXACT seams; don't add new common
  interfaces.**
- **Client sends.** NeoForge throws when a payload goes to a server without the mod. `sendToServer` on NeoForge checks
  `hasChannel` first (2.25.1, MC-NEROSPACE-1H), because keys work on any server; keep that check.
- **Fluid lookups ask Core too** (2.25.4): each loader's `FluidLookup` asks `nerospace:fluid`, then Core's `nerolandcore:fluid`
  (the other Nero mods' machines are only there), then the platform standard. Without Core the pipe takes their fluid and never
  gives it back (`pipe/CoreFluidLookupScanTest`). `pipe/PipeShares` spreads a line's contents by each pipe's capacity.
- **Energy blocks are listed by hand on each loader** (2.25.2): a block entity with an `EnergyBuffer` missing from
  `NerospaceFabric`, `NeoForgeCapabilities` (both halves) or `ForgeCapabilities` compiles but never gets power.
  `energy/EnergyRegistrationScanTest` fails on one; `:fabric:26.4.1:testEnergy` checks the suit blocks in the game.
  The launch pad has no block entity (2.25.5): `rocket/RocketPadEnergyProxy` is its energy face, registered on the block on
  Fabric and NeoForge; on Forge and NeoForge below 1.20.3 our lookup hands it to pipes and `RocketPadPower` draws from batteries.
- One RegistrationProvider DeferredRegister setup per content type. Menus are non-extended; renderers
  bake-direct; energy/fluid/gas via `EnergyBuffer`/`FluidTank`/`GasTank` + vanilla `WorldlyContainer`
  (simulate-then-commit, no transfer transactions); cross-loader BERs via
  `client/ClientBlockEntityRenderers.Sink` (NeoForge/Forge `RegisterRenderers` / Fabric `BlockEntityRenderers`).
- **26.x gotchas:** `ContainerData` syncs as 16-bit SHORTS — values >32767 wrap negative on the client
  (sync power as a per-mille ≤1000). `Item.getDescriptionId()` is `final` → BlockItems show the raw key
  unless a mirrored `item.nerospace.<id>` lang alias exists. `level.getDefaultClockTime()` compiles but
  THROWS at runtime where the data-driven clock markers aren't loaded — wrap try-once → permanent
  `getGameTime()` fallback. `net.minecraft.world.inventory.ClickType` is now
  `net.minecraft.world.inventory.ContainerInput` (same constants; `AbstractContainerMenu.clicked` takes it).
  `ItemStack.getItemHolder()` is now `ItemStack.typeHolder()`. NeoForge/Forge debug tasks use
  `-PnerospaceDebug`; Fabric Loom honours Gradle `--debug-jvm` (see IDE section).
- **Mekanism / cross-mod integration is DEFERRED.** Forge itself is supported as the third loader via
  ForgeGradle 7 (`forge_version_26.1.2=26.1.2-64.0.10`, `forge_version_26.2=26.2-65.0.0`), but Mekanism
  integration stays out of scope.

## Assets (textures + models) — generators own the trivial ones

- Generators target the flattened `common` module with `--multiloader` (routed via
  `tools/nerospace_target.py` → `common/src/main/{java,resources}`):
  `python tools/gen_textures.py --multiloader && python tools/gen_bbmodels.py --multiloader`
  (or `./gradlew genAssets`). **ADDITIVE-ONLY** — they skip any asset that already exists (so reruns only
  fill gaps and never clobber edited art; `--force` to deliberately re-render).
- Every registered block/item needs a model + a 16×16 PNG under
  `common/src/main/resources/assets/nerospace/textures/{block,item}/<id>.png`. Don't hand-paint textures
  pixel-by-pixel; let the generators own trivial model JSON. (Non-trivial models — solar housing, pipe
  glass, GUIs, per-node icon `*_item.json` — ARE hand-authored here.)
- **Block textures go through `tools/neroland_style.py`** (2.25.0, Core pin 1.40.0): a generator writes them with
  `save_block`, which finishes a texture once and marks it; `python3 -B tools/neroland_style.py --check` fails on an
  unfinished one. It keeps every pixel's hue and only changes the shading, with one fixed tone curve, so faces and on/off
  states still match. Natural blocks, `alien_*`, masks and see-through textures are left as drawn. Never run a hue change
  over a block. The alien bricks, cracked bricks, tile and pillar are 32x32 and drawn by `gen_alien_set` there
  (`--alien --force` repaints only them). After a texture change, redraw the wiki pictures with `tools/render_blocks.py --multiloader --only <ids>`
  and `tools/gen_quarry_setup_gif.py`.
- **Ores name their rock** (2.25.0): in both `worldgen/configured_feature/` and `resources-26.3/.../worldgen/feature/`, every
  target of an ore that generates in more than one rock sets Core's `host` block state property to the rock it replaces
  (`world/OreHostDataTest`). A new rock for an ore, or new art for a rock, starts in Core (`ore/OreHost`, `gen_textures.py`).
- Creature entity models: `tools/model_sync.py --multiloader` keeps `art/blockbench/entity/<name>.bbmodel` ↔ Java
  `EntityModel.createBodyLayer()` in sync both ways (markers `// model_sync:begin`/`:end`; one cube per
  bone, `bb_y = 24 - java_y`; `./gradlew syncModels`). Edit either side and build to converge.
- **Rocket entity models are SPEC-DRIVEN: `tools/rocket_models.py --multiloader`** (also run by
  `genAssets`). One Python spec per tier (bones with pivots/rotations, cubes tagged by render pass
  hull/glass/glow/plume and by paint material) generates the marker block in
  `client/RocketGeometry.java`, writes `art/blockbench/entity/rocket_t*.bbmodel` ONE-WAY (viewing surface
  only) and paints the 256×256 `textures/entity/rocket_t*.png` sheets (auto-packed UVs, window holes,
  plume gradients). Edit the Python, never the generated Java/bbmodel/PNG; `--check` reports drift. The
  animation (hatch, legs, gimbal, plumes, booster separation, wings, dishes, beacons) is hand-written in
  `client/RocketModel.setupAnim` and addresses bones by the generated names. `RocketEntity.RIDER_EYE_PX`
  must equal the spec's per-tier `eye` lines (the generator verifies).
- Palettes (keep families distinct): nerosium = red/purple; Greenxertz (nerosteel / xertz quartz) =
  green/steel; rockets = steel + per-tier accent (T1 red, T2 nerosium-purple + boosters, T3 gold/green,
  T4 ice-cyan). Editable `.bbmodel` sources in `art/blockbench/{block,item,entity}/`.
- **Colony buildings for NeroColonies are GENERATED: `tools/gen_colony_blueprints.py`** (stdlib only) writes the
  48 mod-building blueprints in `common/src/main/resources/data/nerospace/nerocolonies/blueprints/` and checks them
  (purity: only `nerospace:`/`nerolandcore:`/`nerocolonies:` blocks and items; sizes; full floor; a south
  entrance and a walkable way to every colony block; every roofed walkable cell at block light >= 1 from a
  steady light, Manhattan falloff, the generator adding lights until it holds; level-II colony blocks on the same
  plot cell in level III; `en_us` names). `--check` fails on drift. Edit the Python, never the JSON; then run
  `python3 ../nerocolonies/tools/check_blueprints.py --mod nerospace <that folder>`. Data only: never a
  NeroColonies dependency.
- Branding: `tools/gen_logo.py` → `art/logo/`; in-game mods-list icon
  `common/src/main/resources/nerospace_logo.png` (referenced by `logoFile` in each loader manifest).

## IDE (VS Code) run & debug

- Workspace: **`nerospace.code-workspace`** (single-root `"."`). Import the Stonecutter nodes as **static
  Eclipse projects**: `./gradlew eclipse` (the live Buildship/Loom import fails here, so
  `java.import.gradle.enabled=false`). Re-run `./gradlew eclipse` after dependency changes, then reload VS
  Code. The per-node Eclipse project names are `nerospace-<loader>-<mc>`.
- **Run** a cell: `tasks.json` → "ML: Run <loader> Client - <mc>" (`:<loader>:<mc>:runClient`).
- **Debug** a cell: `launch.json` → "Debug: <cell>" (F5). Its `preLaunchTask` is a background "ML: Debug …"
  task that starts the client suspended on JDWP **:5005**, and VS Code attaches once the JVM is listening.
  - **Fabric** debug uses Gradle `--debug-jvm` (Loom honours it).
  - **NeoForge and Forge** debug tasks pass **`-PnerospaceDebug`**, which makes the loader build script attach
    a gated JDWP agent (`runs { configureEach { if project.hasProperty('nerospaceDebug') ... }}`).
    No effect on normal runs/builds.

## Status & open follow-ups

- **Cross-loader port: COMPLETE + signed off** (5-agent parity audit; gaps ported — recipes, loot, lang,
  tags, ore-gen, comparators, etc.). The current support matrix is 9 cells including Forge. See
  `post_port.md` + `docs/MULTILOADER.md`.
- **post_port.md Phase 1** (retire standalone root → `legacy/`) + **Phase 2** (flatten the multiloader to
  the repo root + fix path refs/CI/IDE) are **DONE and STAGED (not committed)** on
  `refactor/post-port-cleanup`.
- **CI / scripts / docs cleanup: DONE (staged, 2026-06-23).** `.github/scripts/update_deps.py` +
  `.github/workflows/auto-deps.yml` now target the flattened repo-root `gradle.properties` /
  `settings.gradle.kts` (the retired `legacy/` build is no longer auto-bumped); the dead
  `.github/workflows/build.yml` is deleted; the stale `multiloader/` path prose in the root
  `gradle.properties` header + `docs/MULTILOADER*.md` is fixed (README had none).
- **Bespoke O2/hazard HUD: PORTED cross-loader (staged, 2026-06-23).** New cross-loader graphical-HUD
  seam: shared draw in `common/.../client/OxygenHud.java`, registered via NeoForge
  `RegisterGuiLayersEvent` + Fabric `HudElementRegistry` (both functional interfaces taking
  `GuiGraphicsExtractor` + `DeltaTracker`; the 26.x HUD API was javap-verified on NeoForge/Fabric and
  ported to Forge's `AddGuiOverlayLayersEvent` —
  vanilla `LayeredDraw`/`HudRenderCallback` are GONE, the new model is `Hud`/`GuiGraphicsExtractor` +
  Fabric `…rendering.v1.hud.*`). The vanilla air-bubble row is suppressed on airless dims (NeoForge
  `RenderGuiLayerEvent.Pre` cancel `VanillaGuiLayers.AIR_LEVEL` / Fabric
  `replaceElement(VanillaHudElements.AIR_BAR, …)`). `OxygenManager` now exposes public
  `suitTier`/`hazardShield`/`hazardFor`. Needs client runs to confirm the
  on-screen visual (can't be runtime-tested from the agent).**
- **Judgment-call rebalances: KEPT as the deliberate final balance** (Dario's call, 2026-06-23). The
  multiloader's machine base FE values + oxygen drain / suit-tank numbers stay as-is — they differ from the
  retired root by large factors (an intentional retune, not drift). No gameplay change.
- **Neroland Core integration: DONE + STAGED (2026-06-28), both repos.** Nerospace now depends on
  **`nerolandcore`** (sibling repo `../neroland-core`) as a REQUIRED dep loading BEFORE Nerospace. Resolution
  = **Maven Local**: `../neroland-core` gained a `maven-publish` block per loader node (artifacts
  `za.co.neroland.nerolandcore:nerolandcore-<loader>-<mc>:1.0.0`); run `./gradlew publishToMavenLocal` in
  Core, then Nerospace resolves them via `mavenLocal()` (added to the shared `stonecutter.gradle.kts`
  repositories) + per-loader dep + `nerolandcore_version` pin + manifest entries (fabric.mod.json depends,
  neoforge/forge mods.toml required `ordering="AFTER"`). On Fabric this Loom has no `modImplementation`
  (no mappings) → plain `implementation`. Integrations: (1) **Energy** — `NerospaceEnergyStorage extends
  NeroEnergyStorage`; all 12 energy BEs ALSO registered on Core's `nerolandcore:energy` cap per loader
  (additive, `nerospace:energy` kept for back-compat); Nerospace's `platform.EnergyLookup` seam + the 2
  pipe call sites repointed to Core's `EnergyLookup.INSTANCE` so energy crosses mod boundaries (Forge:
  `MachineCaps` also answers Core's `ForgeEnergyLookup.ENERGY`). (2) **Progression** — `StarGuideGrants`
  drives `CoreGates` via `ProgressionGates.tryOpen` (INDUSTRIAL_POWER ← generator advancement,
  REACHED_ORBIT ← `RocketEntity.completeLaunch`, DEEP_SPACE ← far-planet launch / terraform stage 3,
  FIRST_COLONY ← `StationCharterItem.foundFromUi`); one-directional, Star Guide stays authority. (3)
  **Erasure** — `NerospaceCommon.registerDataErasers()` registers a `PlayerDataErasure` eraser
  (StationRegistry.forgetPlayer anonymises ownership; online player oxygen + star-guide-seen reset). (4)
  **Config** — `NerospaceConfig` rewritten onto Core's `ConfigManager`/`ConfigSchema` (same keys → seamless
  migration; balance multipliers server-authoritative, telemetry opt-out client-local; public getter API
  unchanged so no machine touched). (5) **Creative tab** — signature items contributed to Core's shared
  `CoreCreativeTab` (lazy suppliers); Nerospace `c:` material tags already complete. All 9 cells BUILD
  SUCCESSFUL + ecjCheck 0 errors. Needs a dev-client run to confirm cross-mod energy flow + the gates/erase
  commands (not agent-testable). See `wiki/Neroland-Core.md`.
- **Cargo rockets + route API: BUILT 2026-09-27 (staged, not committed), version bumped to 1.3.0.**
  New `route/` package (Cargo Pad block/BE/menu, uncrewed `CargoRocketEntity extends RocketEntity`,
  `RouteRegistry` SavedData `nerospace:cargo_routes` via Core `SavedDataRecovery` — 6/6 stores guarded — with
  `PlayerDataErasure` + `ErasureConformance` test, `CargoFlights` tick driver in all three loaders,
  `CargoFormulas` unit-tested) and the semver-stable `api/route/` package (`RouteApi`, handles,
  `RouteEvents`). Design + schema + config keys: `docs/CARGO-ROCKETS.md`; NeroLogistics binding:
  done in NeroLogistics' `compat/nerospace/NerospaceRouteProvider`; client checklist: `docs/RUNTIME-VERIFICATION.md` (NOT yet run — needs a
  dev client). Star Guide gained a 10th chapter (Freight). Lang: `en_us` + new `en_za`.
- **Planetary colony buildings: WRITTEN 2026-12-04 for 2.8.0 (not yet built).** 48 NeroColonies mod buildings
  (data only, `data/nerospace/nerocolonies/blueprints/`, generated by `tools/gen_colony_blueprints.py`): per
  colony type, levels II and III of a housing chain and a works chain (upgrades of NeroColonies 1.0.0's own
  `planetary/*` level I), a farm (levels I to III) and a landmark, in that planet's blocks. Display names in
  `en_us`; `data/ColonyBlueprintsTest`; wiki `Colony-Buildings.md`. Needs NeroColonies 1.0.0 for the
  upgrades and the `nerocolonies:` blocks inside; an older NeroColonies has no mod buildings and ignores them.
- **Terraforming Spire wonder: WRITTEN 2026-12-04 for 2.9.0 (built on the 26.3 cells and NeoForge 1.21.1, tests and `ecjCheck` green; not run in a client).** Four more mod buildings,
  `terraforming_spire_1..4` (one 19x19 upgrade chain, all six colony types, Thriving), generated by
  `tools/gen_colony_blueprints.py` (now 52), and the NeroColonies 1.0.0 wonder file
  `data/nerospace/nerocolonies/wonders/terraforming_spire.json` (terraform effect: radius 16/32/64/96, oxygen
  relief 0.25/0.5/0.75/1.0). New public API `NerospaceTerraforming.applyTrusted` / `rollbackTrusted` (actorless,
  no claim policy, nothing while the centre chunk is unloaded), used by NeroColonies' wonder overlay.
  `data/ColonyBlueprintsTest` checks the wonder; wiki `Colony-Buildings.md`, `Public-API.md`. Data only:
  still no Java dependency on NeroColonies.
- **Spaceport colony building: 2026-12-04 for 2.10.0.** Three mod buildings, `spaceport_1..3` (one upgrade chain,
  11x13 / 19x15 / 21x19, Settled / Growing / Thriving, no `colony_types`, so every colony type including generic),
  generated by `tools/gen_colony_blueprints.py` (now 55; `check_spaceport` there). Launch-pad plates in the floor
  layer with clear sky above (crew 3x3, then a 5x5 Heavy Launch Complex with a Launch Gantry on level III), a
  separate 3x3 cargo bay, Fuel Tanks beside the pads and in a fuel depot. Fuel Tanks, the gantry and (2.11.0) the
  Cargo Pad keep their plot cell and state on every later level (NeroColonies never replaces a block entity in an
  upgrade). Needs NeroColonies 1.0.0 or later; still no Java dependency on NeroColonies.
- **Colony cargo routes: 2026-12-04 for 2.11.0.** `spaceport_2`/`_3` place one Cargo Pad at the cargo bay's centre
  (plot dx 6, dz 7; `PORT_CARGO_PAD` in the generator, checked by `check_spaceport` and `ColonyBlueprintsTest`),
  placed ownerless (it registers itself unowned on its first tick). Cargo Pads now consult Core's `ClaimChecks`
  through the pure `route/CargoPadAccess` (`CargoPadAccessTest`): on protected ground an unowned pad is claimed or
  changed, and any pad opened, only by a player `ClaimChecks.mayInteract` allows; the owner always passes, so a later claim
  never locks them out. Enforced in `CargoPadBlock` (claim, open, Name Tag) and `CargoPadMenu.clickMenuButton`
  (every button, re-asked per press); refusal key `block.nerospace.cargo_pad.protected`; nothing logged. The colony
  never picks a route. Tending file `data/nerospace/nerocolonies/tending/spaceport.json` (generated by the same
  script, `--check` covers it): the Engineer keeps every Spaceport Fuel Tank stocked with Rocket Fuel Canisters
  (canister slot, in only, nothing comes out); the Cargo Pad is not tended.
- **Core 1.27.0 map answers: 2026-12-05 for 2.12.0** (Core pin 1.27.0, NeroEconomy 0.10.0). In `map/`:
  `NerospaceMapLayers` adds the OWNER line layer `nerospace:cargo_routes` (directed pad-to-pad `MapLine`s, `MapFlow`
  from the pure `RouteFlowRule`: HOLDING = STALLED, any other live flight = FLOWING, else IDLE), `ranges` (the Lifeline
  `nerospace:oxygen`: pure `OxygenReach`, walk 4.317 b/s, warn at `OxygenManager.LOW_PERCENT`, drain from
  `OxygenManager.exposedDrainPerCheck`; safe points = own/member station pads + unowned pads/oxygen sources within 64),
  `system` (the pure `StarChart` table, visited from `NerospaceVisits`, own/member stations as STATION bodies, own
  cross-world routes as links), the field `nerospace:terraform` (0..3, GROWTH; pure `TerraformStageField` over saved
  Terraformer radii + overlay regions, identical for every viewer) and station `MapCard`s (link section `stations`,
  params `station` + `members=omit`, no actions). `NerospaceMapSource` gained `breath`, `oxygenSources`, `routeLegs`,
  `terraformReaches`, `dimensionAvailable`. Tests: `NerospaceMapAnswersTest` + one per pure rule, all layers under
  `MapLayerConformance`. Wiki `Map-Layers.md`. No new store, no NeroMaps dependency.
- **Core shared items: 2026-12-11 for 2.16.0** (Core pin 1.33.0). The Configurator, Speed and Efficiency modules
  and the Sentry test block are Core's (`nerolandcore:configurator`, `:speed_module`, `:efficiency_module`,
  `:sentry_test`); Core's `LegacyIds` converts the old `nerospace:` ids on load. Nerospace no longer registers
  them. `UniversalPipeBlockEntity` is a `ConfiguratorTool.Target`: Core's selected channel maps 1:1 to
  `PipeResourceType` (automatic = ENERGY), sneak opens the pipe panel. `UpgradeModuleItem.typeOf` classifies Core
  SPEED/EFFICIENCY through `UpgradeModules.typeOf` (RANGE/CAPACITY ignored) and Nerospace's own cards (FORTUNE,
  SILK_TOUCH, EVAPORATOR) by item. `nerospace:selected_pipe_type` stays registered only so old stacks load.
  Display renames (ids unchanged): Ore Scanner (`survey_scanner`), Sulfur Dust (`sulfur`), Cargo Parcel
  (`cargo_crate`), Void Crystal Cluster (`void_crystal` block).
- **Deferred:** a shared remote Maven (GitHub Packages) so CI + other contributors resolve Core without a local
  publish (Maven Local is dev-machine-only).

- **Tunnel Bore: 2026-12-11 for 2.17.0.** Sideways mining in `machine/bore/`: `TunnelBoreBlock` (three tiers on
  `MinerTier`), `TunnelBoreBlockEntity`, `TunnelBoreMenu`, `client/TunnelBoreScreen`; pure rules in `BoreGeometry`
  (`BoreGeometryTest`). Shares the quarry's helpers through `machine/quarry/MiningSupport`. Never loads a chunk
  (`hasChunk`), stops at the world border; claims: on placement it records only the claimed chunk keys on its path
  that the placer may interact with (Core `ClaimChecks`), no player id. Config `tunnelBoreMaxLength`. Gallery:
  `buildGalleryTunnelBores`. Wiki `Tunnel-Bore.md`.
  2.18.0 frame ring and mining head: the bore needs a Frame Casing ring (`QUARRY_FRAME`) one block outside the face
  in slice 1 (`BoreGeometry.frameCells`/`frameCell`, 16/24/32), built from slot 0 (layout frame 0, modules 1..4,
  output 5..16; NBT keyed by name, so old saves load and build a ring first), adopted when whole, rechecked every
  20 ticks (`FRAME_INCOMPLETE`), reclaimed on finish, orphaned (crumbles) when the bore is removed
  (`preRemoveSideEffects`). Housing models and item definitions are generated by `tools/tunnel_bore_models.py`
  (`--check`; textures by `tools/gen_textures.py --tunnel-bore`). `client/TunnelBoreRenderer` draws the quarry's
  gantry and drill head through the shared `client/MiningHeadGeometry`, from the depth and cursor synced in the
  update tag every 4 ticks (no player data).

- **Void Shard to Core, breathable air: 2026-12-17 for 2.20.0** (Core pin 1.36.0). `nerospace:void_shard` is no
  longer registered: Void Crystal Clusters drop Core's `nerolandcore:void_crystal_shard`
  (`NyxaraContent.VOID_CRYSTAL_SHARD` is an alias of Core's entry; Core's `LegacyIds` loads the old id as it), and
  every recipe, tag, trade and loot table names Core's shard. `world/NerospaceBreathableAir` is Core's
  `BreathableAirProvider` (registered in `NerospaceCommon.init`): `airless` = the planet trait; `pressureAt` = 15
  off airless worlds or where `OxygenManager.isBreathable(level, pos, ignoredNamespace)` holds, else max(oxygen field,
  contribution pressure without the ignored namespace); `supply`/`withdraw` = `NerospaceOxygen.contribute`/`remove`.
  Never loads a chunk; nothing player-keyed.
- **Suit air top-up: 2026-12-25 for 2.22.0** (Core pin 1.37.4). `api/NerospaceSuits` gains `isSealed`, `oxygen`,
  `oxygenCapacity`, `addOxygen(player, air, simulate)` and `MB_PER_AIR`; the rule is the pure `SuitOxygenMath.accepted`
  and the write is `OxygenManager.addSuitOxygen`. `OxygenManager.tick` sizes the tank with `maxOxygenFor`, so Life
  Support Tanks count everywhere; never size it from `OXYGEN_SUIT_MAX` again.
- **Asteroid Belt: 2026-12-25 for 2.23.0** (Core pin 1.38.0). `world/planet/belt/`: `BeltPlanet` (Tier 3, gravity 0.04, fixed
  sun; below about 0.038 vanilla drops the fall speed to nothing and players hang in the air), `BeltSun` (the shade rule: rock within 16 blocks towards the sun), `BeltWaystation` (built on first arrival, also
  where a fall ends), `DrifterEntity` + pure `DrifterRules`/`BeltDrift` (never saved to a player, capped per level),
  `RockHarpoonItem`/`HarpoonHeadEntity`, `DriftCatcherBlockEntity`, `DerelictShipFeature` (three hulls; the dead ring takes
  Core's Field Repair Kit). Data and lang come from `tools/gen_asteroid_belt.py`, art from `tools/gen_belt_art.py`: edit
  the Python, never the output. The ores, shards, ingots and Field Repair Kit are Core's (its `CoreOres`); never
  register them here. Record gate `nerospace:reached_belt`. No player data is stored. Spaceport III tends a Fuel Refinery
  with Volatile Ice (`tending/spaceport_3.json`). The gallery and demo client captures run on `:fabric:26.4.1`.
- **Satellites and bigger stations: 2026-12-26 for 2.24.0.** `satellite/`: `SatelliteRegistry` (SavedData
  `nerospace:satellites`, owner-keyed: satellites and relay dishes; erased and exported), `SatelliteTicker` (survey, relay,
  watch, expiry; loaded chunks only) over the pure `SatelliteRules`, `SurveyRules`, `RelayRules`, `WatchRules`;
  `GroundReach.setControlRoomRule` is how a station's Control Room widens a Ground Station's reach. The Ground Station stores
  no owner and shows each viewer only their own rows. New station modules SHIPYARD, CONTROL_ROOM and FUEL_DEPOT in
  `world/station/`. Art comes from `tools/gen_satellite_art.py` (`--check`). `command/GroundControlDisplay` builds the shared
  exhibit for the gallery bay and the demo world. Link schema 6 (`satellites` section, owner-only `satellite_launched`
  event): contract in `USING-NEROLINK.md`; bump `SCHEMA_VERSION` and that page together. `:fabric:26.4.1:captureScreens`
  shoots the gallery bay, the modules and every new screen to `build/screen-capture/`; the wiki images come from it.
- **Freight by Cargo Rocket: 2026-12-27 for 2.24.0** (Core pin 1.39.0). `route/freight/`: `CargoPadFreight` is Core's
  `FreightProvider` (`nerospace:cargo_rocket`) over the `FreightYard` seam (`ServerYard` live) and the pure `FreightRules`.
  Goods live only in `FreightStore` (SavedData `nerospace:freight`, Core's `FreightHold`; no player data): never put them on
  a `FlightRecord`. The rocket flies `SatelliteLift.sendRound`, an ownerless empty round trip to its own pad, so the far pad
  need not be free. Usable pads are unowned or public ones, never private (the contract names no player), and a player's
  cargo or flight goes first. Setting `cargoPadFreight`. After a change run `./gradlew :fabric:26.4.1:testFreight` (Core's
  `FreightConformance` with real pads and goods).
- **Deeds and season challenges: 2027-01-01 for 2.26.0** (Core pin 1.42.0). `progression/SpaceDeeds` reports to Core's deeds
  each time: a crewed launch and a landing on a planet (everyone aboard, never a cargo or demo rocket) and a satellite sent
  from a Ground Station. Its ids are a public contract. NeroTrophies' season challenges over them are data in
  `data/nerospace/neroland_seasons/` (`SeasonDataTest`).
- **Packing lists and the 7x7 pad: 2027-01-01 for 2.27.0** (Core pin 1.44.0). `rocket/PackingList` (pure) is the rocket console's Bring
  tab: advice only, never a launch condition, at most `RocketConsoleLayout.BRING_ROWS` rows. `LaunchPadMultiblock.isGrandComplex` is the
  optional 7x7 with a Launch Gantry: still pad tier 4, only the fuelling rates differ (`FuelTankBlockEntity`,
  `LaunchControllerBlockEntity.GRAND` = target 5). No rocket may ever need it. Star Guide chapter `packing` (index 29) reuses
  existing advancements. After a change run `./gradlew :fabric:26.4.1:testLaunchPads` (builds every pad, measures the rates).

## Wiki — keep `wiki/` updated

- This mod has its own **dedicated wiki** in `wiki/` at the repo root: the player- and
  contributor-facing docs for Nerospace (features, blocks/items, machines, progression, recipes, FAQ).
- **Whenever you add, change, or remove a feature, update `wiki/` in the same change** — treat the
  wiki as part of "done"; code without a matching wiki update is incomplete.
- One page per topic; keep `wiki/Home.md` as the index that links every page, with relative links
  between pages. Validate Markdown via the gradle MCP `markdown_check` (honours `.markdownlint.json`).
- The wiki is **per-mod** — document only Nerospace here; cross-mod / ecosystem concepts belong in the
  relevant other mod's own wiki.

## DO NOT

- Commit or push automatically — leave changes staged for Dario.
- Run git through the sandbox bash mount — use the native gradle-init-script technique.
- Edit `common/` for loader-specific work — reuse the existing seams.
- Hand-paint textures or hand-author trivial model JSON — use the generators.

## Translation workflow

English is the source language for new and changed text. Community translations are intended to be contributed through Weblate; other-language translations are not required when implementing a feature. Preserve existing translations. This supersedes older instructions that require translating every change.
