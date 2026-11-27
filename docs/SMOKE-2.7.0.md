# Smoke — 2.7.0-beta.1 Pathfinder Suit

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
- [ ] Survey Scanner sparks on visible ore faces for about 10 seconds, seen only by the wearer.
- [ ] A Spore Filter helmet alone keeps the Greenxertz bloom nausea off inside a breathable base.
- [ ] Nero Mods Demo: the suit row builds between the machine line and the travel pads, the four stands show four different frames, and nothing can knock the stands over.
- [ ] `./gradlew :fabric:26.3:captureGallery` produces `nerospace_gallery_10_pathfinder_suit.png` with all four stands in frame; retune its pose if not.
