# Create Compatibility

Nerospace ships optional recipes and a contraption tag for the [Create](https://github.com/Creators-of-Create/Create)
mod. They are plain data: Nerospace does not depend on Create, and nothing here loads unless Create is installed.
Without Create the files are skipped silently.

Create itself is available for **Forge 1.20.1**, **Fabric 1.20.1** (Create Fabric) and **NeoForge 1.21.1**, so
these recipes work on those three versions of Nerospace. On every other Minecraft version they simply never load.

## Crushing Wheels

Ore-like ices and crusts give their usual drop, a 75% chance of one more and a 75% chance of an Experience Nugget,
the same numbers Create uses for vanilla ores.

| Input | Output |
| --- | --- |
| Methane Ice | 1 Methane Crystal, 75% +1, 75% Experience Nugget |
| Deuterium Ice | 1 Deuterium Shard, 75% +1, 75% Experience Nugget |
| Oxidant Ice | 1 Oxidant Crystal, 75% +1, 75% Experience Nugget |
| Sulfur Crust | 2 Sulfur Dust, 75% +1, 75% Experience Nugget |
| Perchlorate Crust | 1 Perchlorate Oxidiser, 75% +1, 75% Experience Nugget |
| Raw Nerosium | 1 Nerosium Dust, 75% Experience Nugget |

Crystals break back into shards:

| Input | Output |
| --- | --- |
| Twilight Crystal | 3 Crystal Shards, 50% +1 |
| Crazed Crystal | 1 Crystal Shard, 50% +1 |
| Mirror Crystal | 1 Crystal Shard |
| Nyx Prism | 2 Crystal Shards |
| Nyx Crystal Cluster | 1 Crystal Shard, 50% +1 |
| Shard Drift | 1 Crystal Shard |
| Void Crystal Cluster | 3 Void Crystal Shards (Neroland Core), 50% +1 |
| Frost Crystal Cluster | 2 Frost Shards, 50% +1 |

The [Nerosium Grinder](Nerosium-Grinder) still gives more Nerosium Dust per Raw Nerosium than Create does.

## Millstone

| Input | Output |
| --- | --- |
| Ashstone | 2 Ash Dust |
| Tube Mat | 1 Glowstone Dust |

The Nerosium, Nerosteel and other ores themselves come from [Neroland Core](Neroland-Core), which carries their
Create recipes.

## Contraptions

These blocks are tagged `create:non_movable`, so a Create contraption leaves them in place. Each one keeps its
position in world data or belongs to a structure checked block by block, and moving it would break that link:

- [Rocket Launch Pad](Rocket-Launch-Pad), [Launch Controller](Launch-Controller) and [Launch Gantry](Launch-Gantry)
- Docking Ring and Landing Pod ([Landing Pads](Landing-Pads))
- [Cargo Pad](Cargo-Pad)
- [Station Core](Station-Core)
- [Terraformer](Terraformer)
- [Quarry Controller](Quarry-Controller) and its Quarry Frame
- [Solar Panel](Solar-Panel), all three tiers
- [Village Core](Village-Core)

Every other Nerospace block, machines and pipes included, can ride a contraption as usual.
