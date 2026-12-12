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

Give it power and Frame Casing and it starts work. Open it (use it with an empty hand) to see its power,
status, how far the tunnel has got, its fluid buffer, its frame slot, its module slots and the output slots.

## The frame ring

Like the [Quarry Controller](Quarry-Controller), the bore needs a frame before it digs. The frame is a square
ring of [Frame Casing](Upgrade-Modules) one block outside the tunnel face, standing in the first slice of the
tunnel (the layer of blocks right in front of the drill face). It frames the tunnel mouth.

| Tier | Tunnel face | Ring | Frame Casing |
| --- | --- | --- | --- |
| **Tier 1** | 3 × 3 | 5 × 5 | 16 |
| **Tier 2** | 5 × 5 | 7 × 7 | 24 |
| **Tier 3** | 7 × 7 | 9 × 9 | 32 |

- **Building it:** put Frame Casing in the **frame slot** (top-left of the screen). The bore places the ring
  one casing a second, starting at the top-left corner and going clockwise. Terrain in
  the way is replaced. Chests, machines and other blocks with a block entity, unbreakable blocks (bedrock) and
  the bore itself are left in place, and the ring counts as whole without them. If the frame slot runs dry it
  waits ("needs N Frame Casing") until you add more. A pipe or hopper can feed casings into the frame slot from
  any side; casings never come out through a pipe.
- **Building it by hand:** Frame Casing is placeable. If you build the whole ring yourself before the bore
  needs it, the bore takes it over at once and starts digging.
- **Keeping it whole:** while it digs, the bore checks its ring about once a second. If a casing is broken it
  pauses ("frame incomplete") and puts the missing casings back from its frame slot, then carries on. With no
  casings in the slot it waits until you add some or rebuild the ring by hand.
- **Claims and loaded chunks:** the ring follows the same rules as the tunnel. The bore only builds where you
  could build when you placed it, never loads a chunk, and stops at the world border.
- **Finishing:** when the tunnel is complete the bore takes the standing ring back into its frame slot (anything
  that does not fit drops beside it). If you break a bore whose ring is standing, the ring crumbles on its own,
  each casing dropping as it goes, just like a quarry's frame; a new bore that takes the ring over stops it.
- A bore from before the frame ring was added builds its ring before it digs any further.

## The mining head

While the bore works, a gantry runs from the drill face along the tunnel and a quarry-style drill head travels
on it to the block being dug, spinning while the bore is digging and resting when it stops. The gantry and head
appear only once the frame ring is complete, and disappear while it is broken.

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
- **Finished:** when the tunnel reaches its max length the bore takes its frame ring back and shows "Finished
  — tunnel complete". Breaking a bore drops it with everything in its slots. A bore's progress is kept when the chunk unloads or the
  world reloads.

### Where it stops

| Status | Meaning |
| --- | --- |
| **Building frame ring** | Placing the frame ring from the frame slot. |
| **Needs N Frame Casing** | The frame slot is empty and the ring is not finished; add Frame Casing or finish the ring by hand. |
| **Paused — frame incomplete** | A ring casing was broken. The bore puts it back from its frame slot, or waits for casings. |
| **Boring** | Digging. |
| **Paused — out of power** | Not enough energy for the next block. |
| **Paused — output buffer full** | Empty the output slots, or give it somewhere to push them. |
| **Waiting for chunk** | The next block (or ring cell) is in a chunk that is not loaded. The bore never loads a chunk itself; it carries on when someone or something has the chunk loaded. |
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
- Capabilities: energy **in** (any side); Frame Casing and upgrade modules **in** (any side); mined **items out** (any side);
  **fluid out** (any side). Only the output slots can be extracted.
- The bore stores no player data: it does not record who placed it.
- Shown in the creative gallery (`/nerospace gallery`): the three tiers face a stone wall, each with its frame
  ring already built round its tunnel mouth, and bore into it. Tier 1 digs its whole tunnel; Tiers 2 and 3 have
  only enough power for part of the wall, then their drill heads come to rest.
