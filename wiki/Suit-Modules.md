# Suit modules

Modules are installed only at the [Suit Fabricator](Suit-Fabricator). Switch an installed module on or off with the **Suit Panel** key (V by default, rebindable in Controls); you cannot swap modules in the field. A newly installed module starts switched on.

A module works from the piece it sits in, and only while you wear a full suit that is not breached (the Spore Filter is the one exception). Weaves and linings are the exception that needs all four pieces to carry the same one. See [Pathfinder Suit](Oxygen-Suit).

| Module | Piece | From | What it does |
|---|---|---|---|
| Life Support Tank | chest | Mk I | +450 air. Two copies. No energy. |
| O₂ Reclaimer | chest | Mk II | Suited oxygen drain ×0.67 each, never below half. Two copies. No energy. |
| Power Cell | chest | Mk II | +50% battery each. Two copies. |
| Solar Skin | chest | Mk II | Charges in sunlight. |
| Kinetic Shield | chest | Mk III | Absorbs up to 4 damage a hit, 400 FE a point. Off while breached. |
| Jump-Jet | chest | Mk III | A short hover. Heat-limited. |
| Flight Harness | chest | Mk IV | Sustained flight, after deep space. Replaces the Jump-Jet. |
| Night Visor | helmet | Mk I | Night vision, 1 FE a tick. |
| Survey Scanner | helmet | Mk II | Fire it from the Suit Panel: 500 FE, then a cooldown. Marks world-generated ore near you with sparks for 10 seconds and names the nearest one on the action bar. Not chests, not blocks you placed. |
| Spore Filter | helmet | Mk I | Keeps out the Greenxertz spore bloom with just the helmet on. It is the only module that works without the rest of the suit. No energy. |
| Stride Servos | legs | Mk II | Faster while sprinting. |
| Leap Servos | legs | Mk II | A higher jump, scaled by gravity. |
| Shock Absorbers | boots | Mk I | Less fall damage. Two copies remove it. |
| Glide Fins | boots | Mk II | Slow fall, toggled. |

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
| Survey Scanner | `C G C` over `N R N` |
| Spore Filter | Xertz Fibre over `N` |
| Stride Servos | `C _ C` over `N R N` |
| Leap Servos | `C`, Slime Ball, `C` over `N _ N` |
| Shock Absorbers | `N _ N` over `_ N _` |
| Glide Fins | Phantom Membrane, gap, Phantom Membrane over `C N C` |

The Hardpoint is registered and does nothing. It is not crafted and does not appear in the creative tab. Later milestones add an EVA thruster, mag clamps, a tool link and a pressure lining as more of these modules, not as new armour.

## Flight

Hover (Jump-Jet) and flight (Flight Harness) spend more energy in higher gravity, and never less than a quarter of the Earth rate, so the Moon is not free. The last 3% of the battery lowers you to the ground and stops flight until you recharge.

`suit.flight.dimensionMode` is `all`, `nerospace_only` or `none` (default `all`). `suit.flight.dimensionDenylist` adds more dimensions. A station can refuse flight inside its own box. Taking damage from another player locks flight for `suit.flight.combatLockTicks` (default 60).
