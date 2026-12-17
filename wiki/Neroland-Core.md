# Neroland Core

Nerospace is built on **Neroland Core** (mod id `nerolandcore`), the shared foundation library for the
Neroland mod ecosystem. Core is a **required dependency** — it must be installed alongside Nerospace and
loads first. Modpacks and servers running Nerospace need both jars (for the matching Minecraft version
and loader); the launcher will refuse to start Nerospace without a compatible `nerolandcore` `1.0`–`2.0`.

Building on Core means Nerospace no longer reinvents the systems every Neroland mod shares. In practice
that gives you four things.

Core also now provides the **shared storage blocks** — the [Battery](Battery), [Fluid Tank](Fluid-Tank),
[Gas Tank](Gas-Tank), [Item Store](Item-Store), and [Trash Can](Trash-Can) (the first four with their
[Creative](Creative-Source-Blocks) variants) moved out of Nerospace into Core as of `nerolandcore` 1.1.0,
so every Neroland mod uses one set of endpoints. They craft and behave as before, and Nerospace's
[Universal Pipe](Universal-Pipe) still connects to them (still voiding into the Trash Can through the
compat bridge).

Since Core 1.33.0 the **[Configurator](Configurator)** and the **Speed** and **Efficiency**
[Upgrade Modules](Upgrade-Modules) are Core's too (`nerolandcore:configurator`, `nerolandcore:speed_module`,
`nerolandcore:efficiency_module`): one wrench and one set of module cards for every Neroland mod. Old Nerospace
Configurators and modules in a world turn into Core's when the world loads.

## One power network across mods

Every Nerospace generator, battery, machine and pipe now exposes its energy on Core's shared
`nerolandcore:energy` capability, and Nerospace pipes read neighbours through Core's lookup. So a
Nerospace [Universal Pipe](Universal-Pipe) can carry power straight into another Neroland mod's machine,
and another mod's cable can feed a Nerospace machine — it is one continuous network, not separate grids
that stop at the mod boundary. Nerospace's own internal energy still works exactly as before; this only
adds cross-mod reach.

## Shared progression milestones

As you progress, Nerospace quietly opens Core's ecosystem-wide **progression gates** so other Neroland
mods can react to where you are in the journey: building your first generator opens *Industrial Power*,
your first rocket launch opens *Reached Orbit*, founding a station with a [Station Charter](Station-Charter)
opens *First Colony*, and reaching a far planet or terraforming a world to life opens *Deep Space*. This
is one-directional — Nerospace drives the shared gates but still paces itself by the [Star Guide](Star-Guide),
which remains the authority on your Nerospace progress. You can inspect the shared gates in-game with
`/neroland gate list`.

## Shared meteor materials

Grinding a **[Meteor Rock](Meteor-Rock)** in the **[Nerosium Grinder](Nerosium-Grinder)** reads Core's
ecosystem-wide **Meteor Material Registry** (Core `1.2.0`+). Every Neroland mod declares its grindable
materials into Core once — with a rarity tier, a [progression gate](#shared-progression-milestones) and an
optional planet binding — and the grinder resolves a weighted-random output from that live aggregate. So
the meteor pool grows automatically with whatever Neroland mods are installed, no grinder changes needed.

Nerospace is the registry's first consumer: it contributes its raw materials and per-planet signature
ores (Xertz Quartz and Raw Nerosteel on Greenxertz, Cindrite on Cindara, Glacite on Glacira, plus Alien
Fragments / Tech Scrap and the exotic Alien Core), and it supplies Core's *planet-lookup* seam so the
resolver knows which planet a grind happens on (and applies the planet-bias multiplier). The registry
stores **only item metadata — no player data**; the grind's operator is used by UUID for gate context
only and is never logged (POPIA/GDPR). Inspect the live pool with `/neroland meteor list`.

## One privacy / data-erasure path

Nerospace registers its player-keyed data with Core's shared erasure hook, so a single
`/neroland data eraseme` (or an admin's `/neroland data erase <uuid>`, or Core's inactivity retention
sweep) clears your Nerospace data too — your station ownership is unlinked (the station itself stays as
shared world content), your [Cargo Pad](Cargo-Pad) routes are removed and your pads and flights
unlinked (cargo in the air is still delivered), and your oxygen and Star-Guide state reset. In keeping with POPIA/GDPR, Nerospace
keys this data only by player UUID and never logs your identity. See `PRIVACY.md` for the full picture.

## One config-reload command and a shared tab

Nerospace's [configuration](Configuration) is now managed by Core: it lives in `config/nerospace.properties`
and reloads live with `/neroland config reload`, and the gameplay-balance multipliers are
server-authoritative (a client uses the server's values when connected). The anonymous-telemetry opt-out
stays a personal, per-client choice that a server can never override.

Finally, Nerospace's signature materials and key items also appear in Core's shared **Neroland** creative
tab, so a pack with several Neroland mods shows one organised tab — while Nerospace's full catalogue still
lives in its own dedicated Nerospace tab.

## Breathable air across mods

Neroland Core 1.36.0 has one question every mod can ask: "is the air here breathable?" Nerospace answers it for
its worlds. Its airless planets, moons and the [Orbital Station](Orbital-Stations) are airless, and the same places
a player can breathe there are breathable to other mods too: terraformed ground, an
[Oxygen Generator](Oxygen-Generator)'s field, the area around a launch pad, pod or dock, and oxygen other mods
contribute. Any other dimension has air.

Another mod's oxygen machine can supply air through Core as well. Nerospace keeps that supply as an ordinary
oxygen contribution (at most 64 blocks across, at most an hour before it must be refreshed), so, for example,
NeroColonies' **Colony Oxygen Generator** makes the air around a colony on a Nerospace world breathable for players.
A supply is named after the machine, never a player, and nothing about you is stored.

## Shared materials

The **Void Crystal Shard** that a [Nyxara](Nyxara) Void Crystal Cluster drops (mined without Silk Touch) is
Neroland Core's (`nerolandcore:void_crystal_shard`), the same Void Crystal material other Neroland mods use. Until
Nerospace 2.20.0 it was Nerospace's own Void Shard; Core turns old Void Shards into its shard when a world loads.

## Shared space biome tags

Neroland Core keeps two biome tags that other mods use to find off-Earth ground: `neroland:space/planet_biomes`
(every off-Earth surface, moons included) and `neroland:space/moon_biomes`. Nerospace adds its own worlds to both,
so a mod that places structures or creatures "on any planet" also finds Nerospace's newer worlds:

| Tag | Nerospace biomes added |
| --- | --- |
| `neroland:space/moon_biomes` | every biome of [Luna](Luna), [Europa](Europa), [Titan](Titan), [Ganymede](Ganymede) and [Callisto](Callisto) |
| `neroland:space/planet_biomes` | every biome of [Mars](Mars), [Cindara](Cindara), [Glacira](Glacira), [Greenxertz](Greenxertz), [Nyxara](Nyxara), [Mercury](Mercury), [Venus](Venus), [Jupiter](Jupiter), [Saturn](Saturn), [Uranus](Uranus), [Neptune](Neptune) and [Pluto](Pluto) (Core's planet tag already includes the moon tag) |

The gas giants are flown as a solid crust, so their biomes count as ground like any other planet's. Terraformed
biomes and the [Orbital Station](Orbital-Stations) void are not added. The entries are optional, so the tags stay
valid with any Core version.

## Nero Mods Demo exhibit

Neroland Core 1.20.0 can create a **Nero Mods Demo** world from the singleplayer world list (Minecraft 26.3).
Nerospace adds its own exhibit there: every rocket tier standing on the launch pad it needs, a small working
machine line (generator to grinder, a fuel refinery filling a Fuel Tank, solar power and an Oxygen Generator), and
a row of travel plates. Step on a plate to visit a small outpost on Luna, Mars, Cindara, Glacira, Greenxertz,
Nyxara, Europa (held under its noon eclipse) or the Orbital Station, each held in that world's signature sky; step on the plate behind you to return to
the hub. Nothing about you is stored.

---

See also: [Configuration](Configuration), [Star Guide](Star-Guide), [Universal Pipe](Universal-Pipe),
[Station Charter](Station-Charter).
