# Colony Buildings

Since 2.8.0 Nerospace ships **planetary colony buildings** for the NeroColonies mod: bigger homes,
works, farms and a landmark for colonies founded on Nerospace's planets, each built from that planet's
own blocks. Since 2.9.0 it adds the Terraforming Spire wonder, since 2.10.0 a
[Spaceport](#the-spaceport) any colony can build, and since 2.11.0 the Spaceport has a Cargo Pad and keeps
its own Fuel Tanks fuelled. They are data files only. Without NeroColonies they do
nothing, and Nerospace never needs NeroColonies to run.

You need **NeroColonies 1.0.0 or later**. That version builds levels I of the six planetary building
pairs and upgrades them into the levels Nerospace adds.

## Which colonies get them

A colony founded on one of these worlds has the matching colony type, and only that type sees the
buildings for it:

| World | Colony type | Built from |
| --- | --- | --- |
| [Luna](Luna) | Lunar Outpost | anorthosite, polished lunar basalt, crater glass, hull plating |
| [Mars](Mars) | Martian Settlement | martian sandstone and its strata, basalt columns, nerosteel |
| [Glacira](Glacira) | Cryo Station | permafrost, packed cryo ice, aurora stone, glacite |
| [Cindara](Cindara) | Ember Forge | ashstone, basalt spires, magma glass, cindrite |
| [Greenxertz](Greenxertz) | Canopy Commune | bio-bark logs, xertz soil, glowcaps |
| [Nyxara](Nyxara) | Twilight Enclave | dawnband stone, nyx stone, sunglass and twilight crystal |

Europa, Titan and the [orbital stations](Orbital-Stations) have no colony type, so a colony there
builds no planetary buildings. Hull windows, trusses and a few Neroland Core blocks (Starsteel, Nero Alloy,
Plasma Glass and Void Crystal blocks) appear across all six.

### Lighting

Every roofed floor cell a Neran can stand on gets some block light, so hostile mobs cannot spawn indoors.
Each building uses one light that never changes or goes out on its own:

| Colony type | Light | Level |
| --- | --- | --- |
| Lunar Outpost, Martian Settlement, Cryo Station | Void Crystal Block (Neroland Core) | 6 |
| Ember Forge | Magma Glass | 7 |
| Canopy Commune | Glowcap Block | 10 |
| Twilight Enclave | Void Crystal Cluster | 10 |

Low rooms have lights in or under the ceiling. Tall halls and domes have lights set into the floor.

## The buildings

Each colony type gets four chains:

| Chain | Levels | What it does |
| --- | --- | --- |
| Living quarters | II (11 × 11), III (15 × 15) | Upgrades the type's first NeroColonies building into housing: 3 habitat pods, then 5 |
| Works | II (11 × 11), III (15 × 15) | Upgrades the type's industry building. Level II holds the station for the type's first job, level III adds the station for its researched job |
| Farm | I (9 × 9), II (13 × 13), III (17 × 17) | Hydroponic beds under glazing, a Farm Station by the gate and, on level III, a Hydroponics Station. It teaches the farmer trade |
| Landmark | one level, 21 × 21 | The type's monument, after the type's research |

| Type | Living quarters | Works | Farm | Landmark |
| --- | --- | --- | --- | --- |
| Lunar Outpost | Regolith Dome II, III | Sinter Kiln II, III | Crater Greenhouse | Earthrise Dome |
| Martian Settlement | Storm Shelter II, III | Water Works II, III | Dust Garden | Red Bastion |
| Cryo Station | Cryo Habitat II, III | Methane Plant II, III | Thaw Garden | Aurora Vault |
| Ember Forge | Forge Hall II, III | Sulfur Vats II, III | Ash Garden | Great Chimney |
| Canopy Commune | Amber Biolab II, III | Sap Platform II, III | Glowcap Terrace | Canopy Crown |
| Twilight Enclave | Observatory II, III | Lens Workshop II, III | Dusk Garden | Prism Crown |

Level II needs a Growing colony and level III a Thriving one; the farm's level I needs a Settled
colony. Every building has its entrance on its south side, is lit, and has a two-block-high way in to
every pod and station.

## The Terraforming Spire

Since 2.9.0 Nerospace also ships a **wonder** for NeroColonies 1.0.0 or later: the Terraforming Spire, a
tower raised in four phases on one 19 × 19 plot. Any of the six planetary colony types may raise one, once
the colony is Thriving, and a colony has at most one. It is built from hull plating, nerosteel, hull
windows and trusses with Neroland Core's Starsteel, Nero Alloy, Plasma Glass and Void Crystal blocks, so
no colony needs another planet's stone. Void Crystal Blocks light it, and Void Crystal Clusters crown its
emitters.

| Phase | Building | Size | What the colony gets when it stands |
| --- | --- | --- | --- |
| 1 | Foundation Ring | 19 × 19, 8 high | A terraform overlay out to 16 blocks; a quarter less oxygen needed |
| 2 | Core Column | 19 × 19, 17 high | Overlay out to 32 blocks; half the oxygen |
| 3 | Emitter Gallery | 19 × 19, 26 high | Overlay out to 64 blocks; a quarter of the oxygen |
| 4 | Crown | 19 × 19, 39 high | Overlay out to 96 blocks; no oxygen needed at all |

Each phase is the upgrade of the one before, built only when its whole bill is in the colony's storage,
and each costs more than the last. The overlay spreads a few blocks every colony cycle while the Spire's
chunk is loaded. It changes the terraform stage Nerospace reports for that ground; it places and breaks no blocks. It stays inside the
colony's claim unless the server lets it reach further, never enters another colony's claim, and is rolled
back if the Spire is lost or the colony is dissolved.

Without NeroColonies the Spire does nothing. A NeroColonies older than 1.0.0 has neither wonders nor mod
buildings and ignores the Spire's files.

## The Spaceport

Since 2.10.0 every colony, of any type and on any world including the Overworld, can build a **Spaceport**:
the colony's end of rocket travel, in three levels on one plot. It is built from hull plating, nerosteel,
hull windows, nerosium and glacite with Neroland Core's Starsteel, Nero Alloy and Void Crystal blocks, and lit
by Void Crystal Blocks.

| Level | Size | Colony stage | What it adds |
| --- | --- | --- | --- |
| Spaceport | 11 × 13 | Settled | A landing apron with a 3 × 3 crew pad ringed in nerosium, and light masts |
| Spaceport II | 19 × 15 | Growing | A [Fuel Tank](Fuel-Tank) beside the crew pad; a separate 3 × 3 cargo bay with a [Cargo Pad](Cargo-Pad) at its centre and its own Fuel Tank; a roofed fuel depot with two more Fuel Tanks |
| Spaceport III | 21 × 19 | Thriving | The crew pad grows to 5 × 5 with a [Launch Gantry](Launch-Gantry) on its north edge; a control tower with a truss climb to a glazed cab; light masts and a blast wall; a [Fuel Refinery](Fuel-Refinery) in the fuel depot (since 2.23.0) |

The pads are ordinary [Rocket Launch Pad](Rocket-Launch-Pad) plates set into the floor, so they work like
any pad you build yourself (see [Launch Pad Build Guide](Launch-Pad-Build-Guide)):

- The crew pad is a full 3 × 3 (pad tier 2) on the first two levels, and a Heavy Launch Complex (pad tier 4)
  on level III.
- The cargo bay is a pad of its own, with a gap between it and the crew pad, so a rocket on one never
  blocks the other.
- A Fuel Tank beside a pad pumps into the rocket standing on it, faster on a full 3 × 3 and fastest on the
  Heavy Launch Complex. Since 2.11.0 the colony keeps every Spaceport Fuel Tank stocked with
  [Rocket Fuel Canisters](#keeping-the-tanks-fuelled) from its storage; you can also fill them by pipe.
- Nothing is ever built above a pad or the gantry, and the sky over them is cleared when the Spaceport goes
  up, so a rocket always has a straight way up.

### The cargo bay's Cargo Pad

Since 2.11.0 the colony builds a [Cargo Pad](Cargo-Pad) in the middle of the cargo bay, from level II, so the
bay is a [Cargo Rocket](Cargo-Rocket) endpoint as soon as it stands. The pad is built without an owner:

1. The colony's Owner, a Chief or an Ally right-clicks it with an empty hand while sneaking to claim it.
   It stands on the colony's land, so nobody else can claim it, open it or change it
   (see [Cargo Pad: Claimed land](Cargo-Pad#claimed-land)).
2. The player who claimed it picks its destination and schedule in its screen, like any Cargo Pad. The
   colony never chooses a route or a destination, and it places no rockets: bring your own
   Cargo Rocket.

The colony never replaces or repairs over a block that stores contents (a block entity, like a machine), so
the Cargo Pad, the Fuel Tanks and the gantry stand on the same spots on every level and the upgrade to level
III keeps them, contents, owner and route included.

A Spaceport II finished before 2.11.0 keeps the plain plate in the middle of its cargo bay: the colony does
not rebuild a finished level, and it never repairs over a block that is not the one its plan expects. The
upgrade to Spaceport III lays the Cargo Pad there, or you can place one yourself. A Cargo Pad you placed in the
bay under 2.10.0 stays yours and stays where it is.

Since 2.24.0 colonies can also ship their own goods by rocket. Leave the pad unclaimed, or mark it **Public**, and stand a
fuelled Cargo Rocket on it: see [Freight for other mods](Cargo-Pad#freight-for-other-mods). This needs a NeroColonies
version that sends freight.

### Keeping the tanks fuelled

Spaceport II and III ship a NeroColonies tending file: the colony's **Engineer** (or, when no Engineer is at
work, the colony cycle) puts **Rocket Fuel Canisters** from colony storage into every Fuel Tank the Spaceport
built, keeping up to 8 in each tank's slot. A tank burns a canister into 1,000 mB of rocket fuel whenever it
has room, and nothing comes back out. Keep canisters in the colony's storage and the tanks stay full. The
colony tends only the tanks its own Spaceport built, never one you place yourself, and never the Cargo
Pad's hold.

Since 2.23.0 Spaceport III also refines its own fuel: the Engineer keeps the depot's [Fuel Refinery](Fuel-Refinery)
stocked with **Volatile Ice Shards** from the [Asteroid Belt](Asteroid-Belt), and the refinery fills the tanks beside
it. It needs power, from the colony or from you.

Without NeroColonies the Spaceport's files do nothing.

## How a colony builds them

- **Only from storage.** A colony builds these only when the whole bill of materials is in its
  storage, block for block, in the planet's own blocks. Mine and craft them on the planet, or bring them
  with a [Cargo Rocket](Cargo-Rocket). Nothing is built from scrap or substitutes.
- **Upgrades in place.** The level-I building's plot is set aside for level III from the start, and
  the habitat pods and work stations of level II stand on the same spots in level III.
- **Never in the way.** These buildings are never a stage requirement and never hold up the colony's
  other building.

The planet blocks used are all safe in a building: nothing that spreads, burns, poisons or changes on
its own. Lunar basalt is placed so it never sinters, red regolith so it never drifts, and basalt
columns so they never grow.

## Things to know

- The farm's hydroponic trays are scenery in a colony: Nerans work the farm through its stations, not
  by planting the trays. A tray still grows crops for you if you plant one yourself under a hull
  window inside an oxygen field.
- Removing Nerospace removes these buildings from colonies: NeroColonies forgets them and leaves what
  stands as a ruin. Removing NeroColonies leaves Nerospace unchanged.
- Glowcap blocks and crater glass drop only with Silk Touch, so collect them that way for a colony's
  bill.

## For pack makers

The buildings live in `data/nerospace/nerocolonies/blueprints/` and the Spire's wonder file in
`data/nerospace/nerocolonies/wonders/`. The buildings are generated by `tools/gen_colony_blueprints.py` in
the Nerospace source, which also checks them; a datapack can override any of them by id like any other
data file.

## See also

- [Mod Compatibility](Mod-Compatibility): what Nerospace shares with the other mods in a pack
- [Cargo Rocket](Cargo-Rocket): moving building blocks to a planet
