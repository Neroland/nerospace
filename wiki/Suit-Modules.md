# Suit modules

Modules are installed only at the [Suit Fabricator](Suit-Fabricator). You cannot swap modules in the field. Hover any module, weave, lining or plating item, or a module's row in the Suit Panel, to see what it does, where it fits and what it costs.

The **Suit Panel** key (V by default, rebindable in Controls) lists every module in the suit you are wearing with an on/off switch. A newly installed module starts switched on. Most modules only work while switched on. Six work whenever they are fitted and ignore the switch: the Life Support Tank, O₂ Reclaimer, Power Cell, Solar Skin, Jump-Jet and Flight Harness.

A module works from the piece it sits in, and only while you wear a full suit and that piece is not breached. The Spore Filter is the one exception: it works in a helmet on its own. Weaves and linings work the other way round: they shield you only when all four pieces carry the same one. See [Pathfinder Suit](Oxygen-Suit).

Energy costs below are at the default `suit.energyUseMultiplier` of 1. A server can scale every cost with it, or set it to 0 to make modules free. Battery sizes scale with `suit.energyCapacityMultiplier`.

| Module | Piece | From | What it does |
|---|---|---|---|
| Life Support Tank | chest | Mk I | +450 air. Two copies. No energy. Always on. |
| O₂ Reclaimer | chest | Mk II | Suited oxygen use ×0.67 each, never below half. Two copies. No energy. Always on. |
| Power Cell | chest | Mk II | +50% battery each. Two copies. Always on. |
| Solar Skin | chest | Mk II | 2 FE a tick under open sky, day or night. Always on. |
| Kinetic Shield | chest | Mk III | Absorbs up to 4 damage a hit from mobs, players, projectiles and blasts, 400 FE a point. Off while the chest is breached. |
| Jump-Jet | chest | Mk III | Hover upward in short bursts, 40 FE a tick. Heat-limited. Always on. |
| Flight Harness | chest | Mk IV | Sustained flight, after deep space. Cannot be fitted with the Jump-Jet. Always on. |
| Manoeuvring Thruster | chest | Mk I | Steers you through weak gravity: sprint pushes you where you look, jump up, sneak down. 10 FE a tick. |
| Night Visor | helmet | Mk I | Night vision, 1 FE a tick. |
| Ore Scanner | helmet | Mk II | Fire it with the Ore Scanner key (B by default) or from the Suit Panel: 500 FE, then a cooldown. Outlines world-generated ore near you through walls, coloured by ore, for 10 seconds and names the nearest one on the action bar. Not chests, not blocks you placed. |
| Rad Gauge | helmet | Mk I | Shows the radiation around you, and in the Asteroid Belt whether you stand in the sun or in shadow. No energy. |
| Spore Filter | helmet | Mk I | Keeps out the Greenxertz spore bloom with just the helmet on. It is the only module that works without the rest of the suit. No energy. |
| Stride Servos | legs | Mk II | Walk and sprint 20% faster. 4 FE a tick while sprinting. |
| Leap Servos | legs | Mk II | Jumps go 1.5 blocks higher at any gravity, 200 FE a jump. |
| Shock Absorbers | boots | Mk I | Half fall damage each, none with two. 50 FE per heart absorbed. |
| Glide Fins | boots | Mk II | Slow fall once you start falling. Hold sneak to drop. No energy. |
| Mag Boots | boots | Mk I | Hold you to the ground where gravity is weak, so you walk instead of floating. 2 FE a tick while they hold. |

"From" is the lowest frame of the piece the module is fitted to. "Two copies" means two of that module can sit in the same piece; every other module fits once. How many modules a piece holds depends on its frame: one at Mk I, two at Mk II and Mk III (three in a Mk III chest), three at Mk IV.

## Life Support Tank

Each tank adds 450 air to the 900 a full suit holds, so two make 1,800 (both scale with the server's oxygen capacity setting). It needs the full suit sealed and the chest unbreached. It uses no energy and works whenever it is fitted.

## O₂ Reclaimer

Each Reclaimer multiplies the air a sealed suit uses by 0.67. Two would make 0.45, so the total is held at half. It uses no energy and works whenever it is fitted. An unshielded hazard still multiplies your air use by 4 on top. The suit uses air in whole units, so at the default oxygen drain setting one Reclaimer already reaches the saving that two give; the second one only helps when a server raises the drain.

## Power Cell

Each cell adds half the frame's own battery: a Mk II chest goes from 100,000 FE to 150,000 with one cell and 200,000 with two; a Mk IV chest reaches 1,000,000 FE with two. It works whenever it is fitted, breached or not.

## Solar Skin

Adds 2 FE a tick (the server setting `suit.solarSkinRate`) while you stand under open sky, day or night, and the suit is sealed with the chest unbreached. It never charges past full.

## Kinetic Shield

Takes up to 4 damage off each hit (`suit.kineticShield.maxAbsorbPerHit`) from something moving: a mob or player, a projectile or an explosion. Each point absorbed costs 400 FE, so a full 4-point block costs 1,600 FE. With less charge it absorbs what the battery pays for. It never touches fall damage (that is the Shock Absorbers' job), heat, cold, radiation, suffocation or damage that ignores invulnerability (such as the void), and it does nothing during the short invulnerability after a hit. It switches off while the chest is breached. Switch it from the Suit Panel.

## Jump-Jet

Jump, then hold jump in the air to climb. A burst lasts at most 3 seconds (`suit.hover.maxBurstTicks`, 60 ticks) and costs 40 FE a tick while you climb, scaled by local gravity and never less than a quarter of that, so the Moon is not free. Heat builds while you thrust, faster on hot worlds and slower on cold ones, and the jet stops climbing at full heat until it cools. All four pieces must be at least Mk III, since the set uses the lowest frame you wear. It works whenever it is fitted. It cannot be fitted alongside the Flight Harness, which replaces it.

## Flight Harness

Double-tap jump to fly. You move where you look at 0.6 blocks a tick (`suit.flight.maxSpeed`), sprint to boost to 1.6 times that, hold jump to climb and sneak to descend. **Suit Brake** (Z by default) stops. Holding jump without double-tapping hovers like the Jump-Jet. Flight costs 60 FE a tick, 120 while boosting and 40 while hovering, all scaled by gravity as above. It needs all four pieces at Mk IV and works only once you have reached deep space: travel to a far planet by rocket, or terraform a world to its living stage. It works whenever it is fitted and cannot share the chest with a Jump-Jet.

## Night Visor

Steady night vision that does not flicker as it runs out, for 1 FE a tick. Switch it off and the night vision it gave goes with it.

## Ore Scanner

Press the **Ore Scanner** key (**B** by default; rebind it under Controls, Nerospace) or **Pulse Ore Scanner** in the Suit Panel. A pulse costs 500 FE and the scanner then recharges for 5 seconds (`suit.scanner.cooldownTicks`). It looks for ore within 32 blocks (`suit.scanner.radius`) in loaded chunks, outlines up to the 24 nearest for 10 seconds, visible through stone and coloured by ore (diamond cyan, gold yellow, redstone red and so on), which only you can see, and tells you on the action bar how many it found, the nearest one's name, its distance and direction, and whether it is above or below you. It reads only ore blocks from world generation: never chests or other containers, never a block someone placed. The outlines blink for the last two seconds before they go, and an outline disappears as soon as you mine its ore. Prefer sparks? Set the client setting `suit.scanner.outline` to `false`. The scanner must be switched on, and the Pulse button appears only while one is fitted. If a pulse cannot fire, the action bar says why: no scanner in your helmet, not the full suit, helmet breached, scanner switched off, still recharging (with the seconds left) or not enough suit power. The ore positions go only to you and are kept nowhere.

## Spore Filter

During a spore bloom on Greenxertz the air makes you nauseous unless you are sealed. A helmet carrying a switched-on Spore Filter keeps the bloom out on its own, with no other pieces worn. The helmet must not be breached. It uses no energy.

## Stride Servos

Walk and sprint 20% faster while switched on. Walking is free as long as the battery holds some charge; sprinting costs 4 FE a tick, and the bonus drops away when the battery cannot pay.

## Leap Servos

Every jump goes 1.5 blocks higher than a plain jump at that gravity. In low gravity your jump is already high, so the boost shrinks with it rather than multiplying it, and below 0.05 g there is nothing to push against and it does nothing. Each boosted jump costs 200 FE. It does not fire while a jet or the harness is flying you.

## Shock Absorbers

Each switched-on Shock Absorber takes half of your fall damage, and two take all of it. Absorbing costs 50 FE per heart (25 FE per damage point); with less charge it takes only what the battery pays for.

## Glide Fins

Once you have fallen more than a block, the fins give you slow falling. Hold sneak to drop normally. They stay shut in water, while you fly in creative and while a jet or the harness is flying you. No energy.

## Mag Boots

Below half of Earth's gravity, Mag Boots pull you down to the block under your feet (up to two blocks away) and let you walk and jump as on a planet. They
cost 2 FE a tick while they hold you.

## Manoeuvring Thruster

Off the ground, hold **sprint** to push yourself where you look, **jump** to rise and **sneak** to sink. It costs 10 FE a
tick, and you keep drifting when you let go. It works only below half of Earth's gravity, such as in the
[Asteroid Belt](Asteroid-Belt), on the [Moon](Luna) or at an [Orbital Station](Orbital-Stations).

## Rad Gauge

Shows the radiation level where you stand. In the Asteroid Belt it also tells you whether a rock is shading you.

## Energy reserve

When the chest carries a Jump-Jet or Flight Harness, the last 3% of the battery (`suit.flight.failsafeReservePercent`) is kept for a controlled descent: no other module may draw it. Without a flight module the other modules can run the battery flat. Breathing and hazard shielding never use energy.

## Weaves, linings and plating

**Weaves** go on any piece from Mk II. A piece holds one weave, and a weave shields you only when all four pieces carry the same one. **Clear Weave** at the Fabricator strips it, and the weave is not returned.

- **Thermal Weave** (Mk II): keeps out heat.
- **Cryo Weave** (Mk II): keeps out all cold, including frigid cold.
- **Adaptive Weave** (Mk IV): keeps out heat and all cold.

A full Mk II or higher suit with no weave already keeps out cold that is not frigid.

**Linings** go on any piece from Mk II: one at Mk II, two from Mk III, never the same lining twice on a piece. There is no Fabricator button to take a lining out.

- **Rad Lining** (Mk II): keeps out radiation when all four pieces carry it.

**Frame Plating** raises a piece one frame at a time at the Fabricator, keeping everything installed: Mk II plating takes a Mk I piece to Mk II, Mk III plating a Mk II piece to Mk III, Mk IV plating a Mk III piece to Mk IV. See the frame table in [Pathfinder Suit](Oxygen-Suit) for what each frame adds.

## Recipes

Every module, weave and plating is crafted at a crafting table. A recipe unlocks when you pick up its key material. `N` Nerosteel Ingot, `C` Cindrite, `T` Titanium Ingot, `V` Voidglass, `G` Glass, `R` Redstone.

| Part | Recipe |
|---|---|
| Mk II / Mk III / Mk IV Frame Plating | four `C` / `T` / `V` in a diamond |
| Thermal / Cryo Weave | four Cindrite / Glacite in the corners around `N` |
| Adaptive Weave | Thermal Weave, `N`, Cryo Weave in a row, `V` above and below |
| Life Support Tank | four `N` around `G` |
| O₂ Reclaimer | `N`, Life Support Tank, `N` in a row, `C` above and below |
| Power Cell | `N` in the corners, `R` on the sides, `C` in the middle |
| Solar Skin | three `G` over `C`, Solar Panel, `C` |
| Kinetic Shield | `T R T` / `T G T` / ` T ` |
| Jump-Jet | `T _ T` over Rocket Fuel Canister, `R`, Rocket Fuel Canister |
| Flight Harness | `V`, Jump-Jet, `V` over `V N V` |
| Night Visor | three `G` over `N` |
| Ore Scanner | `C G C` over `N R N` |
| Spore Filter | Xertz Fibre over `N` |
| Stride Servos | `C _ C` over `N R N` |
| Leap Servos | `C`, Slime Ball, `C` over `N _ N` |
| Shock Absorbers | `N _ N` over `_ N _` |
| Glide Fins | Phantom Membrane, gap, Phantom Membrane over `C N C` |
| Mag Boots | `F _ F` over `N`, Block of Redstone, `N` (`F` = Ferronickel Ingot) |
| Manoeuvring Thruster | `T F T` over `F`, Blaze Powder, `F` over `I _ I` (`I` = Iridium Ingot) |
| Rad Gauge | `F` over Glass Pane, Quartz, Glass Pane over `R` |

The Hardpoint is registered and does nothing. It is not crafted and does not appear in the creative tab. 

## Flight

Hover (Jump-Jet) and flight (Flight Harness) spend more energy in higher gravity, and never less than a quarter of the Earth rate, so the Moon is not free. The last 3% of the battery lowers you to the ground and stops flight until you recharge.

`suit.flight.dimensionMode` is `all`, `nerospace_only` or `none` (default `all`). `suit.flight.dimensionDenylist` adds more dimensions. A station can refuse flight inside its own box. Taking damage from another player locks flight for `suit.flight.combatLockTicks` (default 60).
