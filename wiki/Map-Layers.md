# Map Layers

Nerospace offers its places to a map mod (such as NeroMaps) through [Neroland Core](Neroland-Core)'s map layers.
Nerospace draws nothing itself and needs no map mod: without one, none of this appears and nothing else changes.

Everything below is worked out for the player looking at the map. You never see another player's stations, routes,
crew or position, and nothing here is a list of every base on the server.

## Layers

| Layer | What you see |
| --- | --- |
| **Stations** | Your own stations and the stations you are a member of. |
| **Launch pads** | Your own [Cargo Pads](Cargo-Pad) and the ones you have been given access to. |
| **Pads nearby** | Public Cargo Pads and launch pads within 64 blocks of you. |
| **Parked rockets** | Rockets standing within 64 blocks of you. |
| **Terraformed land** | Terraformed ground near you, by stage. |
| **Habitats** | Alien village cores within 64 blocks of you in your own world. |
| **Cargo routes** | Your own [Cargo Pad](Cargo-Pad) routes, as lines (see below). Only the route's owner sees them. |

## Cargo routes

Each of your routes is drawn as an arrow from its sending pad to its receiving pad, when both are in the world you
are looking at. Its colour shows its state:

| State | Colour | Meaning |
| --- | --- | --- |
| Flowing | blue | A [Cargo Rocket](Cargo-Rocket) on this route is on its way. |
| Idle | grey | Nothing is flying on this route right now. |
| Stalled | orange | A Cargo Rocket on this route is holding and cannot go on. |

A route between two worlds, or to one of your stations, is drawn on the Star Chart instead.

## Lifeline

On an airless world the map can show how far your oxygen will carry you on foot:

- **Reach**: how far you can walk (at normal walking pace, 4.317 blocks a second) before your tank runs dry, from what
  is in your tank now and how fast it drains for you: your [suit](Oxygen-Suit), the world's hazards and any
  O2 reclaimers count.
- **Warning ring**: where your tank reaches 20%, the point the oxygen HUD turns to a warning.
- **Safe points**: up to four of the nearest places to breathe again: the pads of your own and shared stations, and
  launch pads and oxygen sources within 64 blocks of you.

It shows only for you, only while you are online and in that world, and not in creative, in spectator or inside a
rocket. On a world with air there is no Lifeline.

## Star Chart

The chart shows the systems you can fly to: Sol (Earth and its Moon, Mars, and Jupiter and Saturn with
[Europa](Europa) and [Titan](Titan)), the twin suns of [Greenxertz](Greenxertz), the red giant of
[Cindara](Cindara), the pale sun of [Glacira](Glacira) and the sun of [Nyxara](Nyxara).

- A world is marked **visited** once you have been there (Earth always is).
- A world the server has turned off is left out.
- Your own stations and the stations you are a member of orbit Earth.
- Your own cargo routes between worlds, or to one of your stations, link the bodies, with their state as above.

Another player sees their own stations and routes, never yours.

## Ore survey field

The field `nerospace:survey_ores` colours each chunk by how many ore blocks a [Survey Satellite](Satellites#survey)
counted in it. You see only the chunks your own satellites have surveyed.

## Meteor alerts

When you have a [Watch Satellite](Satellites#watch) over a world, the map marks where the next meteor there will fall
and takes the mark away afterwards. Only the satellite's owner sees it.

## Terraform stage field

The field `nerospace:terraform` colours each chunk by its [terraforming](Terraformer) stage, from 0 (untouched) to 3:

| Stage | Name |
| --- | --- |
| 1 | Rooted |
| 2 | Hydrated |
| 3 | Living |

It comes from the Terraformers' saved reach and from terraform regions, so it is the same for every player and does not
depend on who is nearby. Untouched chunks are left blank.

## Station cards

Clicking one of your station markers opens a card with that station's details, taken from the companion link's
`stations` section for that one station. The card never lists the station's crew, and it has no buttons that change
anything.
