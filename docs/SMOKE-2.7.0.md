# Smoke — 2.7.0 Pathfinder Suit

Runtime checks for a scratch dedicated server and the owner's render client. None were executed in the agent session (no Minecraft client or server was run). The unit tests that cover the same rules are named next to each row. Run the server rows on at least one 1.20.x cell (NBT items), one 1.21.x cell and 26.3.

## Server

- [ ] Load a 2.6.0 world. A worn Tier 1, Tier 2, Thermal and Cryo suit protects as before on the first tick, then becomes the Pathfinder piece with the same protection. `HazardParityTest`, `LegacySuitConversionTest`.
- [ ] A suit in a chest, on an armour stand, on a zombie, and in a villager trade is unchanged until a player takes it. The trade result converts in the buyer's inventory.
- [ ] Cindara heat with Thermal Weave on all four pieces deals no extra oxygen drain. Glacira frigid cold needs Cryo Weave. Mars mild cold is stopped by Mk II with no weave. Radiation needs Rad Lining on all four. `HazardParityTest`.
- [ ] Crafting table: a Tier 1 or Mk I piece + 4 Cindrite gives a Mk II piece with its enchantments and name. A Mk II piece + 4 Cindrite/Glacite gets the Thermal/Cryo Weave. An already-woven piece is refused. `SuitUpgradeRulesTest`.
- [ ] Suit Fabricator: install, remove, plate Mk I → Mk II, convert a legacy piece, charge a chest from a powered side. A newly installed module starts switched on.
- [ ] Suit Dock and a Core item charger both add charge that is still there after 20 seconds of flying (no lost charge). `SuitEnergyLedgerTest`.
- [ ] Suit Panel (default V): every installed module is listed per piece; toggling works; the Survey Scanner pulse costs 500 FE, respects the cooldown and reports ore from world generation only. `SuitModuleMathTest`, `SuitScannerPrivacyTest`.
- [ ] Night Visor without flicker; Stride Servos speed while sprinting; Leap Servos +1.5 blocks at 1 g and less on Mars/Luna; Shock Absorbers halve / remove fall damage; Glide Fins slow fall; Kinetic Shield absorbs up to 4 per hit and never absorbs fall, heat, cold or radiation.
- [ ] Jump-Jet hover on the Overworld, Mars, Luna and the station, inside and outside a Gravity Deck.
- [ ] Flight Harness only after deep space, only at Mk IV: double-tap jump engages, sneak descends, sprint boosts, Suit Brake (default Z) stops. Fail-safe descent at 3% battery. Combat lock after player damage.
- [ ] `suit.flight.dimensionMode=none` and a station with suit flight denied both refuse flight.
- [ ] A flying suited player is not kicked on a dedicated server. An unsuited player hovering or moving too fast still is. `MovementAllowanceTest`; the mixin is `require = 0`, so check the log for a failed injection on each loader.
- [ ] A lined new suit is in `#nerospace:suits/radiation_capable` and carries `nerospace:rad_lining` (NeroPower shielding, if installed).
- [ ] A 2.6.0 client is refused by a 2.7.0 server with the channel-version screen (protocol 3).

## Render client (owner)

- [ ] Suit Fabricator GUI and Suit Panel at GUI scale 2, 3 and 4.
- [ ] Worn suit texture on Fabric, Forge and NeoForge. One sheet in this build (`suit`), not a different sheet per frame.
- [ ] HUD: energy bar under the oxygen bar, `MK` badge and module squares left of the hotbar, flight block (heat, height, gravity) only while flying; `hud.suitEnergyBar`, `hud.suitModuleIcons`, `hud.suitScale` work.
- [ ] Jet plume with and without a shader pack, for yourself and for another player in view.
- [ ] Each frame's worn sheet on 1.21.4+ (Mk I–IV look different); 1.20.x/1.21.1 shows the Mk I sheet for every frame.
- [ ] Armour bar: Mk I 19 points, Mk II+ 22 points for a full set; a breached piece shows no armour.
- [ ] Survey Scanner key (default B, listed under Controls > Nerospace, no clash with V/Z or vanilla): pressing it with a Mk II+ full suit and a switched-on scanner fires a pulse (500 FE, cooldown); ore behind stone gets a coloured outline through walls for about 10 seconds, blinking out at the end, gone once mined, on a level change or on leaving; a second player sees nothing. With no scanner / incomplete suit / breached helmet / scanner off / cooling down / low power the action bar says which. `suit.scanner.outline=false` shows sparks instead. Check on 26.3 (all three loaders) and on one 1.20.1 and one 1.21.1 client. `SuitScannerKeyTest`, `SuitScanPayloadTest`.
- [ ] A Spore Filter helmet alone keeps the Greenxertz bloom nausea off inside a breathable base.
- [ ] Hover each suit module, the three weaves, the Rad Lining, the three Frame Platings and the Hardpoint (creative search or `/give`): 2 to 4 grey lines, no raw `item.nerospace.*.tooltip` keys, the Suit Panel key shows your binding (`[V]` by default; rebind it and the tooltip follows). Open the Suit Panel with modules fitted and hover a module name and its On/Off button: the same text, wrapped. Check at GUI scale 2 and 4 on 1.20.1, 1.21.x and 26.3. `SuitModuleTooltipTest`.
- [ ] Nero Mods Demo: the suit row builds between the machine line and the travel pads, the four stands show four different frames, and nothing can knock the stands over.
- [ ] `./gradlew :fabric:26.3:captureGallery` produces `nerospace_gallery_10_pathfinder_suit.png` with all four stands in frame; retune its pose if not.
- [ ] `/nerospace gallery` (creative, flat ground): north-west of where you stand, the old suit row has a second row one step south with an endless battery, a Suit Fabricator and a Suit Dock under a label, then four stands named Pathfinder Mk I to Mk IV, each showing a different frame. The stands cannot be knocked over, `/nerospace gallery clear` removes them, and the item wall no longer shows the four suit pieces.
- [ ] The item wall's Creative Travel Devices group shows the Titan Compass with the other compasses, with the tools highlight border; using it sends you to Titan and using it on Titan brings you back. Landing on a methane sea puts you in the methane (as other compasses do on water); swim out.
- [ ] Crafting (survival, recipe book): picking up titanium, voidglass, Cindrite, a Life Support Tank, a Solar Panel, a Jump-Jet or a Phantom Membrane unlocks the matching new suit recipes. Each of the thirteen new suit recipes crafts its part, and the Fabricator installs it only on its frame (Mk II, III or IV). `SurvivalSources270Test` checks every 2.7.0 suit and Titan item has a recipe, drop or grinder row.

## Titan

None of these rows were run in the agent session. The unit tests that cover the same rules are named next to each row. Run the server rows on at least one 1.20.x cell, one 1.21.x cell (1.21.11 for the fog attributes) and 26.3.

### Server

- [ ] A 2.6.0 world loads unchanged, and a Tier 4 rocket lists Titan after Europa (the destination index is 9). Launch there and land near the centre. `TitanWorldTest`, `RocketTierDefaultsTest`.
- [ ] The world generates on each Minecraft line with no worldgen error in the log: dunes, ice plains, cryovolcanic fields and methane seas below Y 58 with Methane Frost shores, small methane lakes, Clathrate Ore veins in Titan Ice, caves. Watch for aquifer lava below Y -54, which is accepted.
- [ ] Frigid cold on the natural ground: a full Cryo or Adaptive Weave suit keeps it out, and a Mk II suit without a weave does not. On terraformed ground a Tier 2 class suit is enough. `HazardParityTest` (shared rules).
- [ ] Jumping off a 40-block cliff in the open air deals at most 3 damage unarmoured. A mob and a dropped item fall slowly. In methane, on a ladder and with an elytra the fall is normal. `ThickAtmosphereRulesTest`.
- [ ] Jump-Jet hover and Flight Harness flight on Titan behave as on Europa. The descent is not slowed while the suit reports a flight mode. Glide Fins still open.
- [ ] Swimming in methane without Cryo/Adaptive Weave fills the freeze meter and then deals freeze damage; with the weave nothing happens. A Methane Skimmer and a Dune Drifter in methane are never chilled. Methane puts out a burning player. `MethaneRulesTest`.
- [ ] Methane Bucket places a source that flows fast and does not spread new sources. A Universal Pipe moves methane into a Fuel Tank; a bucket takes it back out as a Methane Bucket. A Fuel Tank holding methane never fuels a rocket on its pad.
- [ ] `/nerospace weather titan start` starts methane rain (ash-grey drops, darker sky); `weather.titan.enabled=false` stops it. Two minutes in the open through it open the `worlds/titan/weather` gate and the Star Guide step.
- [ ] Grinder: Tholin Sand gives Tholin Resin; Clathrate Ore gives Methane Clathrate. Crafting: Tholin Sandstone, Tholin Bricks (both recipes), stairs, slab (a double slab drops two on 26.3 as well), wall, Cut Titan Ice, Titan Ice Bricks, 4 clathrate + bucket = Methane Bucket. Every stonecutter row. `TitanWorldTest`.
- [ ] Methane Skimmers spawn on the sea shores and float on methane; Dune Drifters spawn on the dunes and drift down slowly. Both breed (resin / clathrate) and drop their loot.
- [ ] Hazeborn hamlets appear on the dunes and ice plains in new chunks, built in Tholin Bricks, sandstone, cryolava and cut ice. Their tier-3 helmet carries Cryo Weave. `HazebornTradesTest`.
- [ ] Terraforming: Rooted turns dunes, frost, cryolava and ice into coarse dirt and dirt; Hydrated opens methane springs; Living stocks Dune Drifters. The ground is never breathable. `TitanWorldTest`, `AtmosphereRulesTest`.
- [ ] Star Guide chapter 17 *Worlds: Titan* (five steps); advancements; NeroQuests *Worlds Apart* row 7; gates `worlds/titan/terraform` and `weather`. `StarGuideLayoutFreezeTest`.
- [ ] Companion link: each planet row carries `thick_atmosphere`, true only for Titan.

### Render client (owner)

- [ ] Sky on the 26.x cells: orange haze, no stars, Saturn with rings in the south-south-west (yaw 20, pitch 38), a small hazy sun, the haze cloud deck, and a darker sky in methane rain. 1.21.x shows the colours only.
- [ ] Fog: short and warm orange on 1.21.11 and 26.x (biome `fog_start/end_distance` 6/72). Older lines keep vanilla fog distance with the orange colour.
- [ ] Methane renders translucent and amber with its own still and flow sprites on Fabric, Forge and NeoForge. 1.20–1.21.5 use an explicit translucent layer; **1.21.6–1.21.11 have no explicit layer and may draw it opaque**; 26.x takes the layer from the sprites.
- [ ] Every Titan block, the stairs, slab and wall models, the bucket, resin and compass icons. Spawn egg icons (`item/methane_skimmer_spawn_egg.png`, `item/dune_drifter_spawn_egg.png`) were missing when the code pass finished.
- [ ] Methane Skimmer and Dune Drifter models and skins (64x64 sheets); the Hazeborn skin and glow.
- [ ] Nero Mods Demo: a ninth travel pad, the first of a second row three blocks south of the others, leads to the Titan `methane_sea` outpost.
- [ ] `./gradlew :fabric:26.3:captureGallery` produces `nerospace_gallery_11_titan_methane_sea.png`: a methane lake with a ragged frost shoreline and tholin beaches running south-south-west into the haze, Saturn above it. Check no methane flows out of the lake, the far end and the sides of the staged ground do not show a cut cliff, and retune its pose if not.
