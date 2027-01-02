# Star Guide

<!-- nerospace:render -->
<p align="right"><img src="images/star_guide.gif" alt="Star Guide" width="150" align="right"></p>
<!-- /nerospace:render -->

The in-game progression guide — a pedestal, a book, and a live quest tree.

## Overview

The Star Guide is Nerospace's built-in tutorial and progression tracker: an interactive tree of
**10 chapters and 45 steps**, from your first nerosium ore to an automated interplanetary supply line.
Completion is tracked per player through the mod's **advancement tree**, so the guide is always
live — finish something anywhere and the tree lights up.

## Obtaining

**Star Guide Book** (shapeless): **Book + Raw Nerosium** — available minutes into a playthrough.
A **Nerosium Ore** or **Deepslate Nerosium Ore** block also works in place of the Raw Nerosium.

**Star Guide** pedestal (shaped):

```text
. R .
. P .
S S S
```

`R` = Raw Nerosium (or a Nerosium Ore block) · `P` = any Planks · `S` = Cobblestone

## How it works

- **Read anywhere:** right-click with the **Star Guide Book** in hand to open the guide GUI.
- **Pedestal:** right-click the empty pedestal with the book to install it (lectern-style; breaking

  the pedestal or sneak-right-clicking pops the book back out). An installed pedestal projects a
  rotating **hologram of your next goal**, and right-clicking it opens the same GUI.

- **The tree:** chapters cover **Nerosium → Machines → Power Grid → Rocketry → New Worlds →

  [Mining](Quarry-Controller) → Surviving Vacuum → Terraforming → Meteor Events →
  [Freight](Cargo-Pad)**. Completed steps pulse; each step
  carries guide text telling you exactly what to do next.

- **Mining chapter:** the quarry automation track — [Quarry Landmark](Quarry-Landmark) →

  [Frame Casing](Upgrade-Modules) → [Quarry Controller](Quarry-Controller) →
  [Upgrade Modules](Upgrade-Modules). Gated behind nerosteel (Greenxertz), since the frame is built
  from it.

- **Comparator:** the pedestal emits a signal when a book is installed.

## Details

- IDs: `nerospace:star_guide` (block) · `nerospace:star_guide_book` (item)

## Worlds chapters (2.0)

Each world has its own chapter after Freight: **Worlds: Luna, Mars, Cindara, Glacira, Greenxertz, Nyxara,
Europa and Titan**.
Every one has five steps: land there, mine its ore, build with a block only that world gives you, weather its
storm (on the Moon, its night) for two minutes under open sky, and root your first terraformed ground. Your
progress in the older chapters is untouched.

**Worlds: Europa** (2.4.0): land on Europa, mine Deuterium Ice for a shard, place Cut Europa
Ice, last two minutes under the open sky through a **plume fall or a radiation storm** (either one counts; under
the ice shell there is no weather), and stand on ice your Terraformer has softened. See [Europa](Europa).

**Worlds: Titan** (2.7.0): land on Titan, mine Clathrate Ore for a Methane Clathrate, place
Tholin Bricks, last two minutes under the open sky through methane rain, and stand on ground your Terraformer has
settled. See [Titan](Titan).

**Asteroid Belt** (2.23.0) has eight steps: dock at the waystation, pick up a Volatile Ice Shard, fit Mag Boots, find
iridium, reel in a drifter with a Rock Harpoon, take a Drive Core from a derelict ship, bring a dead Docking Ring back to
life, and build a Drift Catcher. See [Asteroid Belt](Asteroid-Belt).

**Packing** (2.27.0) has three steps on what to take along: for a first flight, for moving into your own station, and for a
base on a world without air. Each is ticked off when you make that trip. The **Bring** tab on the
[rocket screen](Rockets#what-to-bring) has the same advice for the trip you picked.

With NeroQuests installed, the **Worlds Apart** quest chapter follows the same journey with a four-quest line
for each world.

## Precursors chapter (with NeroRuins)

When the server also runs **NeroRuins**, one more chapter appears at the end of the rail: **Precursors**. It follows
the Precursor Trail, the path the Halcyon expedition left across the solar system, one step per world in the order
the trail leads you:

| Step | Where to look |
| --- | --- |
| The Severed Hull | Luna: the torn section of the Halcyon Ark |
| Distress on Mars | Mars: the wreck behind the old distress signal |
| Ash over the Meridian | Cindara: the crashed *Meridian* |
| The Lattice Citadel | Nyxara: the citadel of latticework |
| Under the Ice | Europa: the lost colony's citadel |
| Haze over Titan | Titan: the Survey lab above the dunes |
| The Edge of the Charts | Pluto: the vault where the expedition began |
| Origin | Open the origin vault and claim its relic |

A step lights up when NeroRuins records that you reached that point of the trail, so the chapter always matches your
NeroRuins progress. The chapter only reads that progress: it never locks a rocket, planet or recipe, and the rest of
the Star Guide is unchanged. Without NeroRuins the chapter is not shown and does not count toward your totals. See
[NeroRuins](NeroRuins) for the rest of the integration.
