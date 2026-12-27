# Using NeroLink

Nerospace registers a link module with Neroland Core's `NeroLinkRegistry`. The **NeroLink** bridge mod serves it to the
NeroLink app; without the bridge the module is registered but nobody reads it. Nerospace needs no NeroLink classes: it
depends only on Core's `link` API. Registration is guarded, so a link problem never stops the mod loading.

- **Module id:** `nerospace`, schema **6**.
- **Scope:** every section answers for the requesting player only. Another player's station, satellite, pad or progress
  looks exactly like one that does not exist, and operator status is not honoured.
- **Stores:** none. Each answer is read from the world when it is asked for.
- **Switch:** `linkModuleEnabled=false` in `config/nerospace.properties` turns the whole module off.
- **Requires:** the Core version pinned in `gradle.properties`.

## Snapshot sections

Every section but `wiki` starts with `schema_version` and `player_online`.

| Section | Contents |
|---|---|
| `rockets` | While online: rockets, pads and the player's own rovers within 128 blocks, with fuel, oxygen, power and pad readiness. |
| `stations` | Stations the player owns or belongs to (see below), plus `registry_used`, `registry_capacity` and `registry_full`. Param `members=omit` leaves the member list out. |
| `planets` | Every world's traits, and which ones the player has reached. |
| `life_support` | The player's own oxygen, suit, hazards, radiation and weather. |
| `star_guide` | The player's own Star Guide progress. |
| `route` | The player's own Cargo Pads and cargo flights. |
| `satellites` | The player's own satellites (see below). Works offline too. |
| `wiki` | The bundled wiki: an index, or one page with param `page`. The same for everybody. |

### `satellites`

New in schema 6 (2.24.0). It never holds a position: not where the satellite was launched, not where a survey is centred
and no relay dishes.

```json
{
  "schema_version": 6,
  "player_online": true,
  "count": 2,
  "limit_per_world": 4,
  "satellites": [
    {
      "id": 7,
      "type": "SURVEY",
      "state": "WORKING",
      "ticks_remaining": 288000,
      "minutes_remaining": 240,
      "dimension": "nerospace:asteroid_belt",
      "planet": "nerospace:asteroid_belt",
      "world": "Asteroid Belt"
    },
    {
      "id": 9,
      "type": "WATCH",
      "state": "WORKING",
      "ticks_remaining": 12000,
      "minutes_remaining": 10,
      "dimension": "minecraft:overworld",
      "world": "Overworld"
    }
  ]
}
```

| Field | Meaning |
|---|---|
| `count` | Rows in `satellites`. |
| `limit_per_world` | How many satellites one player may have over each world (`satellitesPerPlayer`). |
| `id` | The satellite's number. It stays the same until the satellite burns up. |
| `type` | `SURVEY`, `RELAY` or `WATCH`. |
| `state` | `WORKING`, or `PAUSED` while the server has satellites switched off. |
| `ticks_remaining` | Game ticks until it burns up, never below 0. |
| `minutes_remaining` | The same in real minutes at 20 ticks a second, rounded up. |
| `dimension` | The world it is over, as a dimension id. |
| `planet` | That world's planet id. Left out for a world that is not a Nerospace planet, such as the Overworld. |
| `world` | A plain English name for the world, made from its id. |

### `stations`

Each row has `slot`, `name`, `dimension`, `center`, `is_owner`, `role`, `class`, `founded_at`, `docking`, `modules`,
`pressurised`, `power` and `members` (player ids, only for people who share the station). A module is
`{"kind": "SHIPYARD", "index": 0, "enabled": true}`. Schema 6 adds the kinds `SHIPYARD`, `CONTROL_ROOM` and `FUEL_DEPOT`:
show a kind you do not know by its name instead of dropping it.

## Actions

| Action | Params | Result |
|---|---|---|
| `rename_station` | `station` (one of your own slots), `name` | The station with its new name. Owner only, and the owner must be online. |
| `acknowledge_alert` | `alert` | `{schema_version, alert, acked}` |

There is no action to launch or refuel a satellite. That takes a rocket, fuel and somebody at a Ground Station.

## Events

| Topic | Sent to | Payload |
|---|---|---|
| `oxygen_low` | That player | `oxygen`, `oxygen_max`, `oxygen_percent`, `dimension`, `airless`, `suit_tier` |
| `rocket_landed` | That player | `dimension`, `planet`, `tier`, `tier_level`, `fuel_remaining`, `oxygen_reserve`, position |
| `satellite_launched` | The satellite's owner | `type`, `dimension`, `planet`, `world`, `refuelled` |
| `satellite_burned_up` | The satellite's owner | `type`, `dimension`, `planet`, `world` |
| `station_state` | Everybody | `station` (slot number), `dimension`, `state` |

Each payload also has `schema_version` and `timestamp`. `satellite_launched` is sent when the rocket sets off with a
satellite, and with `"refuelled": true` when it carries one up to renew a satellite already there:

```json
{
  "schema_version": 6,
  "type": "RELAY",
  "dimension": "nerospace:mars",
  "planet": "nerospace:mars",
  "world": "Mars",
  "refuelled": false,
  "timestamp": 1798300800000
}
```

`satellite_burned_up` is sent once when a satellite's time is over, whether or not its owner is online. It has the same
fields without `refuelled`.

## Changing the module

- Bump `NerospaceLinkModule.SCHEMA_VERSION` whenever a section's shape changes, and update this page and `PRIVACY.md`.
- `link/SatelliteSnapshotTest` checks the satellites section's shape and that it holds no position and no player id.
