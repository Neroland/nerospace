# Tunnel Bore

A powered boring machine that digs a straight tunnel sideways, the way it faces. Where the
[Quarry Controller](Quarry-Controller) strips a rectangle down to bedrock, the Tunnel Bore drives a square
tunnel through a hillside or along an ore seam: a mine shaft, a road through a mountain, a passage under a
base.

## Placing it

Place the bore facing the way you want to dig: it bores in the direction you are looking when you place it
(its drill face points that way). The tunnel starts at the block in front of the drill face. Its bottom row
is level with the bore, and the tunnel is centred on the bore left to right, so a Tier 1 bore digs one block
to each side and two blocks up.

A drill head sticks out of the drill face. It spins up while the bore is digging, with its teeth and nose
glowing hot, and coasts to a stop when the bore stops.

Give it power and it starts at once. Open it (use it with an empty hand) to see its power, status, how far
the tunnel has got, its fluid buffer, its module slots and the output slots.

## Tiers

| Tier | Block | Tunnel face | Max length | Module slots | Base speed |
| --- | --- | --- | --- | --- | --- |
| **Tier 1** | Tunnel Bore | 3 × 3 | 32 blocks | 1 | 2 blocks/cycle |
| **Tier 2** | Tunnel Bore Mk II | 5 × 5 | 64 blocks | 2 | 4 blocks/cycle |
| **Tier 3** | Tunnel Bore Mk III | 7 × 7 | 128 blocks | 4 | 8 blocks/cycle |

Each tier's max length is cut to the server setting `tunnelBoreMaxLength` (8 to 128, default 128; see
[Configuration](Configuration)). The tiers use the same speeds and planet rules as the quarry.

## How it digs

- **Slice by slice:** the bore clears the whole face one slice at a time, from the slice nearest the drill
  face outward. Within a slice it goes from the top row down, left to right. It never goes back to a slice
  it has finished.
- **Power:** an internal **200,000 FE** buffer, filled from any side (a [Universal Pipe](Universal-Pipe) from a
  generator or a [Battery](Battery)). Each block costs **40 FE plus 1 FE for every block of depth** (so the
  far end of a long tunnel costs more), lowered by Efficiency modules, never less than 1 FE. If the buffer
  runs dry it pauses ("out of power") and carries on when power returns.
- **Speed:** a Tier 1 bore with no modules digs about 4 blocks a second. Speed modules, the planet and the
  `machineSpeedMultiplier` setting change it; extra power does not.
- **Output:** 12 output slots. The bore pushes what it digs into an adjacent inventory or pipe on its own.
  When the slots are full it pauses ("output buffer full") and never destroys an item.
- **Liquids:** source blocks in the tunnel go into a **16,000 mB** fluid buffer that empties into an adjacent
  tank or pipe, the same as the quarry's: one fluid at a time, and anything that does not fit is destroyed so
  the bore never waits on it. With an [Evaporator Module](Upgrade-Modules) it destroys every liquid and the
  buffer stays empty.
- **Left alone:** air, unbreakable blocks (bedrock) and blocks with a block entity (chests, machines, spawners)
  are skipped and left in place.
- **Finished:** when the tunnel reaches its max length the bore stops and shows "Finished — tunnel complete".
  Breaking a bore drops it with everything in its slots. A bore's progress is kept when the chunk unloads or the
  world reloads.

### Where it stops

| Status | Meaning |
| --- | --- |
| **Boring** | Digging. |
| **Paused — out of power** | Not enough energy for the next block. |
| **Paused — output buffer full** | Empty the output slots, or give it somewhere to push them. |
| **Waiting for chunk** | The next block is in a chunk that is not loaded. The bore never loads a chunk itself; it carries on when someone or something has the chunk loaded. |
| **Stopped — claimed ground** | The next block is in a claim you could not build in when you placed the bore. When you place it, the bore notes which claimed chunks on its path you may work in, and digs only through those; ask the claim's owner for access, then pick the bore up and place it again. |
| **Stopped — world border** | The tunnel has reached the world border. |
| **Needs Tier N here** | This planet needs a higher-tier bore. |
| **Finished — tunnel complete** | The tunnel has reached its max length. |

## Modules

The bore takes the same [Upgrade Modules](Upgrade-Modules) as the quarry: Speed and Efficiency (Neroland
Core's), Fortune, Silk Touch and Evaporator. Tier 1 opens one module slot, Tier 2 two and Tier 3 all four;
the closed slots are shaded in the screen.

## Planets

Like the quarry, the bore works anywhere it has power, but the harsher worlds need a higher tier: Cindara
needs Tier 2 and Glacira Tier 3. A tier too low for the planet shows "Needs Tier N here" and does nothing.
Each planet's page lists the tier it needs.

## Obtaining

**Tunnel Bore** (shaped):

```text
I P I
F R F
I D I
```

`I` = [Nerosteel Ingot](Items) · `P` = Nerosium Pickaxe · `F` = [Frame Casing](Upgrade-Modules) ·
`R` = Block of Redstone · `D` = Diamond

**Tunnel Bore Mk II** (shaped): a Tunnel Bore in the middle with a [Block of Nerosium](Block-of-Nerosium) on
each of its four sides.

```text
  N
N B N
  N
```

**Tunnel Bore Mk III** (shaped): a Tunnel Bore Mk II in the middle with a Block of Gold on each of its four
sides.

```text
  G
G B G
  G
```

## Details

- IDs: `nerospace:tunnel_bore`, `nerospace:tunnel_bore_t2`, `nerospace:tunnel_bore_t3` · Tool: pickaxe, iron
  tier · Drops: itself (plus its buffered items and modules)
- Capabilities: energy **in** (any side); upgrade modules **in** (any side); mined **items out** (any side);
  **fluid out** (any side). Only the output slots can be extracted.
- The bore stores no player data: it does not record who placed it.
- Shown in the creative gallery (`/nerospace gallery`): the three tiers face a stone wall and bore into it.
  Tier 1 digs its whole tunnel; Tiers 2 and 3 have only enough power for part of the wall, then their drills
  coast to a stop.
