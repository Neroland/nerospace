# Satellites

Put your own satellites into orbit and let them work for you: count the ore below, carry energy across a world without
a single pipe, or warn you before a meteor lands. You run them all from one block, the **Ground Station**.

![A Ground Station between a Relay Receiver and a Relay Uplink, with the four satellite items on the wall](images/ground_station.jpg)

## What you need

1. A **Ground Station**, on any world with open sky, or inside a [Control Room](Shipyard-and-Fuel-Depot#the-control-room).
2. A **[Cargo Pad](Cargo-Pad)** you may use, built up to the full 3x3 and within 32 blocks of the Ground Station, with a
   fuelled **[Cargo Rocket](Cargo-Rocket)** waiting on it.
3. A **satellite**.

Right-click the Ground Station, put the satellite in the slot, pick a world with the arrows and press **Launch**. The
rocket carries it up and comes back to its pad, so you only pay for the fuel. If something is missing, the screen tells
you what.

A Ground Station on the ground reaches the planet it stands on and that planet's moons. One in a powered Control Room
reaches every world you have visited.

## The satellites

![The four satellite items in frames under a row of Mission Displays](images/satellites.jpg)

| Satellite | What it does |
| --- | --- |
| **Survey Satellite** | Counts the ore blocks in each chunk around a point you choose. |
| **Relay Satellite** | Sends energy from your Relay Uplinks to your Relay Receivers. |
| **Watch Satellite** | Tells you about a falling meteor about two minutes before it lands. |

You may have four satellites over each world. A satellite works for 14 Minecraft days, then it burns up and you get a
notice. To keep one going, pick it in the list, put another of the same type in the slot and press **Refuel**: it starts
again with its full time.

Only you see your satellites. Another player who opens the same Ground Station sees their own.

Anybody may open a Ground Station to look. Using the slot, launching, refuelling and moving a survey is for members of the
space station it stands in, or on claimed land for the people the claim lets in.

## Survey

![The Ground Station screen with a finished survey](images/ground_station_screen.jpg)

The map shows one square per chunk, 8 chunks each way from the centre. Brighter squares hold more ore. Hover over a
square to read the count. Move the survey with the four arrows, or press **Scan here** to centre it on the Ground
Station (or on your own Cargo Pad when you look at another world).

A chunk is counted while somebody is near enough to keep it loaded, so walk around to fill in the gaps. A map mod can
show the same counts: see [Map Layers](Map-Layers#ore-survey-field).

## Relay

![A Relay Receiver, a Ground Station and a Relay Uplink](images/relay_dishes.jpg)

Place a **Relay Uplink** where you make energy and a **Relay Receiver** where you need it, both in the same world. With
your Relay Satellite overhead, energy goes from one to the other. No cables, no pipes.

- One satellite sends up to 2,000 FE a tick over all its dishes together.
- Every link loses 10% of the energy, plus 5% for each 100 blocks between the dishes, and never more than 75%.
- Dishes reach 2,000 blocks. You may have 16 dishes in each world.
- Dishes only join up with your own dishes. A dish rests while nobody is near enough to keep it loaded.

## Watch

With a Watch Satellite over a world, you hear about a [meteor](Meteor-Events) up to 120 seconds before it lands, with how
far away and in which direction it will fall. The Ground Station counts down to the impact, and a map mod marks the spot
for you. Nobody else gets the warning. The countdown waits while
nobody is in that world.

## Recipes

All of these are shaped. `N` is a Nerosteel Ingot.

| Item | Pattern | Parts |
| --- | --- | --- |
| Ground Station | `LDL` / `NCN` / `NRN` | `L` Lightning Rod, `D` Daylight Detector, `C` Comparator, `R` Block of Redstone |
| Relay Uplink | `CLC` / `.N.` / `NRN` | `C` Copper Ingot, `L` Lightning Rod, `R` Block of Redstone |
| Relay Receiver | `CAC` / `.N.` / `NRN` | `C` Copper Ingot, `A` Amethyst Shard, `R` Block of Redstone |
| Mission Display (2) | `GGG` / `NSN` | `G` Glass, `S` Glowstone Dust |
| Satellite Frame | `NIN` / `SRS` / `NIN` | `I` Iron Ingot, `S` [Solar Panel](Solar-Panel), `R` Block of Redstone |
| Survey Satellite | `NTN` / `NFN` / `NGN` | `T` Ore Scanner, `F` Satellite Frame, `G` Spyglass |
| Relay Satellite | `NLN` / `NFN` / `NEN` | `L` Lightning Rod, `F` Satellite Frame, `E` Ender Pearl |
| Watch Satellite | `NTN` / `NFN` / `NCN` | `T` Meteor Tracker, `F` Satellite Frame, `C` Clock |

A [Shipyard Fabricator](Shipyard-and-Fuel-Depot#the-shipyard) builds the three satellites for about a quarter less.

## Settings

Server owners can switch satellites off or change every number above: see
[Configuration](Configuration#satellites). While they are off, your satellites rest and keep their place in the list.

## Your data

The world keeps a row for each satellite and dish you own, so it can show them to you and to nobody else. A satellite's
row goes when it burns up, a dish's row when you remove the dish. `/nerospace privacy export` shows you yours, and
`/neroland data eraseme` deletes them. The NeroLink app lists your satellites with the world they are over and the time
they have left, and tells you when one reaches orbit and when one burns up.
