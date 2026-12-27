# Cargo Pad

The **Cargo Pad** is the endpoint of an automated supply line: a launch-pad plate with a 27-slot hold,
a pipe-fed fuel buffer and a route selector. Build one where goods leave, one where they should land,
put a [Cargo Rocket](Cargo-Rocket) on the first, and cargo flies between them with nobody at either pad.

## Recipe

Nerosteel ingots around a [Cargo Hull](Cargo-Rocket) on top, two [Rocket Launch Pads](Rocket-Launch-Pad)
either side of a Block of Nerosium in the middle, nerosteel along the bottom. It sits on the Greenxertz
material ladder, after the Tier 2 rocket.

## Building the pad

A Cargo Pad **is** a launch pad block. Build the usual complete **3×3** pad around it (the Cargo Pad may be
any cell of the square) — a cargo rocket needs a Tier 2 formation, the same gate a Tier 2 crewed rocket
has. Right-click the pad with an empty hand while sneaking to read the tier it forms.

- An adjacent **[Fuel Tank](Fuel-Tank)** pumps into the docked cargo rocket exactly as it does for crewed
  rockets. Alternatively pipe rocket fuel straight into the Cargo Pad: its fuel buffer (16,000 mB by
  default) accepts rocket fuel only and is pumped into the rocket at 80 mB/tick.
- **[Universal Pipes](Universal-Pipe)** connect to every face. The hold uses Neroland Core's side
  configuration (the STORAGE preset — every face is in/out), so pipes push cargo in at the origin and
  pull delivered cargo out at the destination; basic and advanced [pipe filters](Pipe-Filters-and-Upgrades)
  work unchanged. Use the [Configurator](Configurator) to make a face input- or output-only.
- The hold has 27 slots; the server's `cargoPadSlots` setting (default 18) decides how many are usable.
  Locked slots are drawn darker in the GUI.

## Ownership

Placing a Cargo Pad makes you its owner. Only the owner (or anyone, while a pad is unowned) can change
its destination, schedule and flags; anyone may still put items in through the GUI or pipes. Other
players can route cargo **to** your pad only if you mark it **Public** in the GUI. A Name Tag renames
the pad; the name is what other players see in their destination list.

A pad with no owner (one a colony built, or one whose owner's data was erased) is claimed by right-clicking
it with an empty hand while sneaking.

Founded [orbital stations](Station-Charter) count as destinations too: a flight to a station lands on a
Cargo Pad placed within six blocks of the station's landing pad.

### Claimed land

Since 2.11.0 a Cargo Pad respects land claims: a claims mod that answers Neroland Core's land-protection
checks, such as a NeroColonies colony claim. On claimed ground:

- An unowned pad can be claimed only by a player the claim lets build there. On a colony's land that is
  the colony's Owner, Chiefs and Allies (and server operators).
- Opening the pad's screen (the hold and the Launch button) and changing an unowned pad need the same
  leave.
- The pad's owner is never locked out: a claim drawn round a pad later does not stop its owner opening
  or changing it.

Anyone else sees "This Cargo Pad stands on claimed land you may not use". Off claimed land, or with no
claims mod, nothing changes.

## The GUI

Right-click the pad (or its rocket) with an empty hand.

| Control | Meaning |
| --- | --- |
| `<` `>` `x` | Cycle through the pads you may ship to (your own, ones shared with you, public pads, your stations), or clear the destination. |
| Schedule | **Manual** (the Launch button only), **launch when full** (every usable slot holds something), or **every N min** (`-`/`+` change N). |
| Buffer / Rocket gauges | Fuel in the pad's buffer and in the docked rocket. |
| Trip line | The quote for what is in the hold right now: fuel the rocket must hold and the flight time. |
| Return empty | After unloading, the rocket flies back empty to this pad instead of staying at the destination. The return fuel is charged at launch. |
| Public / Private | Whether other players may route cargo here. |
| Launch | Lights when a fuelled cargo rocket is docked, a destination is set and the hold is not empty. |
| Status line | The verdict of the last launch attempt, then the state of the last flight (in transit with a countdown, holding, delivered, crated). |

## Flight, arrival and holding

Travel time and fuel come from the planet registry (see the [Public API](Public-API) for the formula):
a flight takes at least a minute, longer across dimensions and between heavy worlds; fuel grows with
the payload and the origin's gravity. Nothing is rendered in transit — the flight is a server-side
timer that **survives a server restart**.

On arrival the rocket materialises on the destination pad and unloads one stack every two ticks so pipes
keep up. If the destination is not loaded, the flight waits — Nerospace never loads a chunk to deliver.
If the destination pad is gone, another rocket is docked on it, or its hold is full, the flight
**holds** and retries every 30 seconds (`cargoHoldRetrySeconds`); after 30 minutes of holding
(`cargoHoldTimeoutMinutes`) the remaining cargo is dropped as a **Cargo Parcel** item at the destination
position. Cargo is never deleted. Right-click a crate to unpack it.

Comparator output follows the hold's fill level.

## Freight for other mods

Since 2.24.0 other mods can send goods by Cargo Rocket too. NeroColonies, for example, can ship goods from one of your
colonies to another. There is nothing to set up on the pad itself:

1. Put a Cargo Pad in each colony, inside its claim. A [Spaceport](Colony-Buildings#the-cargo-bays-cargo-pad) of level II
   or higher already has one.
2. Stand a fuelled [Cargo Rocket](Cargo-Rocket) on the pad the goods leave from, on a full 3×3 pad. To ship both ways,
   give each pad its own rocket.

The rocket takes off with the goods, sets them down at the other pad and flies home empty. The fuel for both ways is
burned at launch. The far pad may be busy or empty, because the rocket never stays there. Time passes even when nobody is
near, but a rocket takes off only while its own pad is loaded.

**Which pads are used.** Only a pad with **no owner**, or one its owner has marked **Public**. A request for freight does
not say which player is behind it, so Nerospace cannot check whether a private pad's owner would agree. A private pad is
never used, not even when it stands on the colony's land or is shared with the colony's owner. If you claimed your
Spaceport's pad, mark it Public to let the colony ship from it.

**Your own cargo goes first.** Freight leaves the rocket alone while anything lies in the pad's hold, while one of your
flights is on its way to that pad, or while another Cargo Pad on the same launch pad is private. A rocket out on a freight
run is back after one round trip, and its pad is kept free for it until then.

**Nothing gets lost.** The goods are kept safe from the moment they are handed over until they are collected, whatever
happens to the rocket, the pads or the server. Goods that cannot be flown go back to the sender:

- when no rocket could take them within an hour of play (three Minecraft days);
- when no usable pad is left at either end;
- when the server turns `cargoPadFreight` off while they wait.

Freight costs fuel only. The optional NeroEconomy launch fee is not charged, because no player is launching.

In a creative world, `/nerospace gallery` builds a ready-made freight line (two routed pads, a fuelled
rocket, a loaded hold) north of the rocket row — open pad A and press Launch to watch a delivery.

## Privacy

The pad stores its owner's UUID, and optionally the UUIDs of players the owner shared it with, in the
world save only. `/neroland data eraseme` removes your routes, unlinks your pads (they stay as shared
world content), takes you off every access list and detaches you from your flights — the cargo itself
is still delivered or crated. Freight for other mods stores goods, places and times, never a player. Nothing here is logged or sent anywhere. See `PRIVACY.md`.

---

See also: [Cargo Rocket](Cargo-Rocket), [Rocket Launch Pad](Rocket-Launch-Pad), [Fuel Tank](Fuel-Tank),
[Universal Pipe](Universal-Pipe), [Configuration](Configuration).
