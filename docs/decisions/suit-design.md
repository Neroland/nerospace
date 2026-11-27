# Pathfinder Suit — design (Milestone S)

Locked by the owner on 2026-11-22. Ids stay `suit_*`. Display name is Pathfinder Suit. Version is 2.7.0-beta.1 (2.6.0 shipped the multi-version builds first). All four pieces must carry a weave or lining. Flight defaults to every dimension and a server can restrict it. Flight needs Mk IV and Core `DEEP_SPACE`. Old suits convert on first hold or wear. A piece breaches and never breaks. Numbers are the brief's first pass. Charging is the Fabricator, Core `ItemEnergyLookup`, the Solar Skin, and the Suit Dock.

## Slot data

Rules live in `SuitSlotRules` and can be overlaid from `data/nerospace/suit_modules/*.json`. A broken file logs one line (the exception class only) and the built-in catalogue stays. Unknown module ids already saved on a stack are kept and shown as "Unknown module".

Weaves: Thermal (Mk II), Cryo (Mk II), Adaptive (Mk IV). They exclude each other. Linings: Rad Lining (Mk II), and `nerospace:pressure_lining` reserved for the later acid lining. Modules are listed on the wiki page Suit Modules. Hardpoint, EVA thrusters, tool link, mag clamps and the uplink visor are inert or data-only and have no recipe.

## Payloads

Not registered in this build. The server reads an input bitmask held on the in-memory flight state. A later pass should add `SuitStatusPayload`, `SuitTogglePayload` and `SuitInputPayload` on the existing `ModNetwork` lists, rate-limited by `SuitRateLimit` (20 per 20 ticks, excess counted as an int).

## Migration

`LegacySuitConversion` is the mapping table. `SuitProtection` classifies four slots the same way for a legacy set, the view of that set, and the converted set. `HazardParityTest` is the gate. Conversion replaces a stack in the player inventory on the server tick, keeps the count, and does not run for stacks that are not legacy ids.

## Privacy

No new saved store. The station flag `suit_flight_denied` is an optional boolean on the existing station entry and defaults to false, so an older station loads with flight allowed. In-memory maps are `WeakHashMap`s keyed by the player object.

## Space Programme amendments for the owner to apply

- The EVA pack and mag boots should be born as the EVA Thrusters and Mag Clamps modules on this suit, reusing `MovementAllowance`.
- The pressure lining should be a lining module (`nerospace:pressure_lining` is reserved).
- Liveries: `suit_loadout` already has `livery_color` and `livery_pattern`. A later livery pass can fill them. This tree has no livery palette yet.

## Review

Reviewed against the brief's balance, griefing, save, performance and privacy rules while the code was written. No open MAJOR in the design itself. Residual risks are listed in `docs/HANDOVER-2.7.0.md` and are implementation gaps (movement mixin, custom crafting serializer, payload registration), not undecided design.

## Art

All Pathfinder art is drawn by `tools/gen_suit_art.py` (Pillow, seeded from the asset name, additive unless `--force`). Edit the script and re-render; do not paint the PNGs by hand. `--out DIR` renders a review copy, `--only armor,item,block,gui` limits the sections.

- **Frames.** One ramp per frame in `FRAMES`: Mk I Pressure is a white-grey Nerosteel hull with green seams and cyan glass, Mk II Cindrite is ash grey with rust plates and ember seams, Mk III Titanium is pale blue-silver with blue seams, Mk IV Voidglass is violet-black with glowing cyan seams and a full-face visor. Each frame also has its own visor shape and chest detail, so the frames differ by silhouette as well as colour. Every sheet shows the visor, the chest control unit, the life-support pack on the back and the frame stripe down the leg.
- **Worn sheets.** `suit_mk1` to `suit_mk4` in `textures/entity/equipment/humanoid` and `humanoid_leggings` (64x32, the vanilla armour layout), with `equipment/suit_mk1.json` to `suit_mk4.json`. `suit` is the Mk I sheet, for the game versions that know one equipment asset. Boots paint only the lower leg rows so the leggings show above them.
- **Icons.** 16x16, one-pixel ink outline, light from the top-left, one accent family per icon. The pieces use the Mk I look. The three platings share one plate and count the mark in pips. The three weaves share one swatch and differ by dye. Rad Lining is older art and is not drawn by this script.
- **Blocks.** The Suit Fabricator is a cabinet and worktop with a parts rack and a jointed arm (`suit_fabricator`, `_top`, `_arm`). The Suit Dock is a floor plinth with a recessed deck, two foot contacts and an emitter line (`suit_dock`, `_top`); it stays full height because the block's collision is a full cube. Models and the Blockbench sources in `art/blockbench/block/` come from the same element lists in the script.
- **Screens.** `gui/suit_fabricator.png` is the shared machine hull with sockets at 26,35 and 62,35, the energy trough at 80,20 (52x6) and four piece columns at x 88, 108, 128, 148 (y 30, 16x20). `gui/suit_panel.png` is a 236-wide three-slice column: top cap v 0 (24 high), tiling middle v 24 (18 high), bottom cap v 42 (8 high). `gui/suit_hud.png` is a strip of 8x8 icons, one per module id in the order of `SuitIds`, then one for an unknown module; the HUD tints it white when the module is on and dim when it is off.
- **Open.** The Fabricator model is not a full cube, so the block should be registered with `noOcclusion()`; until then a block placed against its upper part shows a culled face. None of the art has been checked in game.
