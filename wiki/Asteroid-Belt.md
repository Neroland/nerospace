# Asteroid Belt

Rock hanging in a black void between Mars and Jupiter: no ground, no air and almost no gravity. The place to go for
iridium, for ice that turns into rocket fuel, and for old ships nobody came back for.

![The waystation in the Asteroid Belt](images/asteroid_belt.jpg)

| | |
| --- | --- |
| Dimension | `nerospace:asteroid_belt` |
| Rocket | Tier 3 |
| Gravity | `0.04×` |
| Hazard | Radiation 2 in the sun, 1 in the shadow of a rock |
| Suit | a sealed suit with Rad Lining, or stay in the shade |
| Day | none: the sun never moves |
| Weather | Solar Storm, Debris Stream |
| Place | Between [Mars](Mars) and [Jupiter](Jupiter) |

## Arriving

Your rocket docks at the **waystation**, a rock with a Docking Ring on it and a ridge that keeps the ring in shadow.
It is built when the first rocket arrives and the ring is always there to fly home from.

Jump gently. If you fall out of the bottom of the belt, the waystation pulls you back in, and the fall costs each piece
of a worn suit a quarter of its durability.

Place your own **Docking Ring** outside a claim and it becomes a [free dock](Orbital-Stations), as at the orbital station.

## Sun and shadow

The sun stands still, so every rock has a bright side and a dark side. Stand where a rock within 16 blocks blocks the
sun and the radiation drops from 2 to 1. A **Rad Gauge** in your helmet shows the level and tells you whether you are in the
sun or in shadow, and the NeroLink app shows both too. **Shield Panels** stop radiation too, so a roof of them on the sunny side makes a storm shelter.

## Rock, ice and metal

| Block | Where | Gives |
| --- | --- | --- |
| Asteroid Rock | everywhere | Building stone; four make Asteroid Bricks |
| Asteroid Regolith | the skin of the rocks | Dust to build with |
| Chondrite | patches in the rock | Dark, speckled stone |
| Ferronickel Ore | common | Raw Ferronickel: suit modules, Shield Panels, the harpoon |
| Iridium Ore | deep inside the larger rocks | Raw Iridium |
| Volatile Ice | here and there; everywhere in the **Icy Drift** biome | Volatile Ice Shards |

The ores are Neroland Core blocks, so every Nero mod can use what you bring home.

Volatile Ice Shards make rocket fuel in a [Fuel Refinery](Fuel-Refinery) without blaze powder, melt into a bucket of water,
and feed a [Hydration Module](Hydration-Module). The
[Nerosium Grinder](Nerosium-Grinder) gets two shards from a whole block.

## Drifters

Small rocks float past in straight lines. Most hold raw ferronickel, some are ice, and a few hold iridium. Hit one twelve times
with a pickaxe to break it up. A slow one that bumps into you does 2 damage; one carried by a debris stream does 4.

![Drifters: rock, iridium and ice](images/drifters.jpg)

- **Rock Harpoon.** Fire it at a drifter within 32 blocks and it reels the rock in. Fire it at a large rock and it pulls
  *you* across, where gravity is weak. Use it again to let go.

  ```text
    · · I
    S F ·
    F S ·      I = Iridium Ingot · F = Ferronickel Ingot · S = String
  ```

- **Drift Catcher.** Reels in the drifters within 24 blocks and breaks them down into its nine slots. It holds 40,000 FE,
  uses 40 FE a tick while it works, and rests ten seconds between rocks. Pipes and hoppers can empty it.

  ```text
    I H I
    F D F
    F R F      H = Rock Harpoon · D = Drive Core · R = Block of Redstone
  ```

![Drift Catcher](images/drift_catcher.jpg)

## Derelict ships

Three sizes of dead ship hang between the rocks: **shuttle**, **courier** and **freighter**. Go in through the hatch or a
hole in the hull. The lockers hold salvage, and the engine room holds a **Drive Core**, which you need for a Drift Catcher.

Every wreck carries a **Dead Docking Ring** on its back. Use a **Field Repair Kit** (from Neroland Core) on it and it becomes a working
Docking Ring: a free dock that rockets can choose.

![A derelict ship adrift between the rocks](images/derelict_ship.jpg)

## Suit modules for the belt

Three [suit modules](Suit-Modules) are made for places like this: **Mag Boots** let you walk on a rock as if it were a planet, the
**Manoeuvring Thruster** steers you between them, and the **Rad Gauge** reads the radiation around you.

## Weather

- **Solar Storm:** radiation rises by 1 in the sun for 1.5 to 3 minutes. Put a rock or a Shield Panel between you and the sun.
- **Debris Stream:** for 1 to 2 minutes, fast drifters come in from one side. Get behind something, or let your Drift
  Catchers feast.

Config: `weather.asteroid_belt.enabled` (default on).

## Recipes

| Item | Recipe |
| --- | --- |
| 4 Shield Panels | Ferronickel Ingots in the corners, Asteroid Rock on the sides, a Gold Ingot in the middle |
| Mag Boots, Manoeuvring Thruster, Rad Gauge | see [Suit Modules](Suit-Modules) |

In creative, `/nerospace gallery` builds a belt bay with every block, a derelict shuttle, three drifters and a storm shelter.
