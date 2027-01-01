# Fuel Tank

<!-- nerospace:render -->
<p align="right"><img src="images/fuel_tank.png" alt="Fuel Tank" width="150" align="right"></p>
<!-- /nerospace:render -->

Stores rocket fuel and auto-fuels a rocket sitting on an adjacent launch pad.

## Overview

The Fuel Tank is the first piece of launch-pad automation: it holds a large buffer of **Rocket Fuel**
and, each tick, pumps it into a rocket standing on a connected **[Rocket Launch Pad](Rocket-Launch-Pad)**
— so you don't have to hand-fill rockets with canisters.

## Obtaining

**Craft** (shaped):

```text
N G N
G C G
N G N
```

`N` = Nerosteel Ingot · `G` = Glass · `C` = Rocket Fuel Canister

## How it works

- **Capacity:** 32,000 mB of rocket fuel.
- **Filling:** right-click with a **Rocket Fuel Bucket** or **Canister** to add fuel (empty bucket is

  returned); a fluid pipe can fill it via the fluid capability. Empty-hand right-click opens the
  **Fuel Tank screen**.

- **Draining:** right-click with an **empty bucket** to take out a **Rocket Fuel Bucket**.

- **Methane:** the tank also stores [Titan](Titan)'s liquid methane, from a **Methane Bucket** or a pipe, and an
  empty bucket takes it back out as a Methane Bucket. A tank holds one fluid at a time, and it **only ever pumps
  rocket fuel into a rocket**: a tank of methane (or of anything else a pipe brought) leaves the rocket alone.

- **Canister auto-feed:** hoppers and [Universal Pipes](Universal-Pipe) can insert **Rocket Fuel

  Canisters** through the tank's item capability — each is converted to **1,000 mB** of fuel on tick.
  Pair it with a [Fuel Refinery](Fuel-Refinery) (or a canister line) for fully automated fuelling.

- **Auto-fuelling:** when a rocket is on an adjacent launch pad, the tank pumps fuel into it. A

  complete **3×3 launch pad** pumps **4× faster** (160 vs 40 mB/tick). On a
  **[Heavy Launch Complex](Launch-Gantry)** (5×5 + gantry) the rate rises to **480 mB/t** (12×),
  filling a Tier 4's 24,000 mB tank in a few seconds. On the optional
  7×7 [Grand Launch Complex](Rocket-Launch-Pad) it is **960 mB/t**.

- **Full automation:** the pad itself also proxies the rocket's **fuel-intake slot** as an item

  capability, so hoppers/[Universal Pipes](Universal-Pipe) can deliver Rocket Fuel Buckets and
  Canisters straight into the rocket — a Fuel Tank + an item line makes launch prep hands-free.

- **Comparator:** emits a redstone signal scaled to its fill level.

## Details

- ID: `nerospace:fuel_tank` · Tool: pickaxe, iron tier · Drops: itself
