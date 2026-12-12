# Upgrade Modules & Frame Casing

The crafting parts and tuning cards for the [Quarry Controller](Quarry-Controller). The modules are a
**cross-machine** system — designed so other machines can use the same cards in the future.

## Frame Casing

The structural material the quarry spends to build its frame ring — **one casing per perimeter
cell** (terrain on the ring is replaced by frame; chests and machines on the ring are left in place). Casings are also **placeable** as
frame blocks, so you can outline a mining area by hand instead of using landmarks; a frame block
broken by a player drops its casing, and a **finished dig returns its standing casings** to the
controller's frame slots.

The [Tunnel Bore](Tunnel-Bore) needs a ring of Frame Casing too: a square one around its tunnel mouth
(16, 24 or 32 casings by tier), built from its frame slot the same way and returned when the tunnel is
finished.

**Craft** (shaped, makes 4):

```text
I I I
I   I
I I I
```

`I` = [Nerosteel Ingot](Items)

## Upgrade Modules

Slot module cards into a machine's module slots to change how it works. A machine counts the modules
across its slots and sums their effects (you can stack several). The **Speed** and **Efficiency** modules
are **Neroland Core's** shared cards (`nerolandcore:speed_module`, `nerolandcore:efficiency_module`, and
anything in the `neroland:upgrades/speed` or `neroland:upgrades/efficiency` tags), the same ones every
Neroland mod's machines take. Fortune, Silk Touch and Evaporator are Nerospace's own. Core's Range and
Capacity modules do nothing in a Nerospace machine, so its module slots do not take them. The [Quarry Controller](Quarry-Controller)
has **1 module slot at Tier 1** (more at higher tiers). Hover over an empty module slot in the
Quarry Controller or the Tunnel Bore to see the list of modules it takes.

| Module | Effect | Notes |
| --- | --- | --- |
| **Speed Module** (Neroland Core) | +50% work speed per module | Capped at ×8. Power alone never speeds a machine up — only Speed modules do (and they don't change the energy cost per block). |
| **Efficiency Module** (Neroland Core) | −15% energy cost per module | Floors at 25% of the base cost. |
| **Fortune Module** | Applies Fortune to mined blocks | Stacks up to Fortune III. |
| **Silk Touch Module** | Mines blocks with Silk Touch | **Overrides** Fortune when present. |
| **Evaporator Module** | Destroys liquids instead of buffering them | Keeps the quarry's fluid buffer empty — nothing to pipe away. |

**Craft** — Speed and Efficiency come from Neroland Core's recipes. Nerospace's modules share one
frame with a signature centre item:

```text
 N
R S R
 N
```

`N` = [Nerosteel Ingot](Items) · `R` = Redstone · `S` = signature:

| Module | Signature `S` |
| --- | --- |
| Fortune | Diamond |
| Silk Touch | Amethyst Shard |
| Evaporator | Blaze Powder |

## Details

- IDs: `nerospace:frame_casing`, `nerospace:fortune_module`, `nerospace:silk_touch_module`,

  `nerospace:evaporator_module`; Speed and Efficiency are `nerolandcore:speed_module` and
  `nerolandcore:efficiency_module`. Old `nerospace:speed_module` and `nerospace:efficiency_module` cards
  become Core's when a world loads.

- Used by: [Quarry Controller](Quarry-Controller) and [Tunnel Bore](Tunnel-Bore)
