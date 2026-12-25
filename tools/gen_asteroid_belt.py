#!/usr/bin/env python3
"""Generate the Asteroid Belt's data files: dimension, terrain noise, biomes, ores, sky, loot, recipes, tags, lang.

The terrain is one 3D density function: large rock islands and small pebbles hanging in a void, about 8 % solid.
Three formats of the noise settings are written: the base (up to 26.2), the 26.3 overlay and the 26.4 overlay.

    python3 tools/gen_asteroid_belt.py
    python3 tools/gen_asteroid_belt.py --check     # fails when a file differs from what this script writes

Textures and models are painted by tools/gen_belt_art.py. The ores are Neroland Core's; only their placement is here.
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import gen_solar_system as solar  # noqa: E402
from gen_planet_noise import noise_263  # noqa: E402

MAIN = solar.COMMON
RES = solar.RES
RES263 = solar.RES263
RES264 = MAIN / "resources-26.4"
BELT = "asteroid_belt"
MIN_Y = 0
HEIGHT = 256
ROCK = "nerospace:asteroid_rock"
CHECK = "--check" in sys.argv[1:]
DRIFT: list[str] = []


def write(path: Path, data) -> None:
    text = data if isinstance(data, str) else json.dumps(data, indent=2) + "\n"
    if CHECK:
        if not path.exists() or path.read_text(encoding="utf-8") != text:
            DRIFT.append(str(path.relative_to(solar.REPO)))
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def ns(root: Path, path: str) -> Path:
    return root / "data" / "nerospace" / path


# --- Terrain ------------------------------------------------------------------------------------------------------

# Two scales of rock and a rough skin. Amplitudes, scales and thresholds were calibrated together: 7 to 8 % of the
# space is solid, a 512-block square holds several hundred rocks with a median width of 12 blocks, and the largest
# islands reach 100 to 200 blocks.
NOISES = {
    "islands": {"firstOctave": -7, "amplitudes": [1.0, 1.0, 0.5, 0.25]},
    "detail": {"firstOctave": -4, "amplitudes": [1.0, 0.5]},
    "pebbles": {"firstOctave": -5, "amplitudes": [1.0, 1.0]},
    "temperature": {"firstOctave": -9, "amplitudes": [1.0]},
}


def noise(name: str, xz: float, y: float) -> dict:
    return {"type": "minecraft:noise", "noise": f"nerospace:{BELT}/{name}", "xz_scale": xz, "y_scale": y}


def gradient(modern: bool, y0: int, y1: int, v0: float, v1: float) -> dict:
    if modern:
        return {"type": "minecraft:gradient", "axis": "y", "from_coordinate": y0, "from_value": v0,
                "to_coordinate": y1, "to_value": v1}
    return {"type": "minecraft:y_clamped_gradient", "from_value": v0, "from_y": y0, "to_value": v1, "to_y": y1}


def density(version: str) -> dict:
    modern = version != "base"
    left, right = ("left", "right") if modern else ("argument1", "argument2")

    def op(kind: str, a, b) -> dict:
        return {"type": "minecraft:" + kind, left: a, right: b}

    islands = op("add", -0.47, op("add", noise("islands", 1.7, 2.2), op("mul", 0.1, noise("detail", 1.0, 1.0))))
    pebbles = op("add", -0.6, noise("pebbles", 1.0, 1.0))
    # No rock touches the bottom or the top of the world, so nothing is cut off flat.
    fade = op("add", gradient(modern, 0, 24, -1.0, 0.0), gradient(modern, 224, 256, 0.0, -1.0))
    raw = op("add", fade, op("max", islands, pebbles))
    if version == "base":
        return {"type": "minecraft:squeeze", "argument": {"type": "minecraft:interpolated", "argument": raw}}
    if version == "26.3":
        cells = {"type": "minecraft:interpolated", "cell_size_xz": 4, "cell_size_y": 4, "input": raw}
    else:
        axis = {"cell_size": 4, "mode": "interpolate_linear"}
        cells = {"type": "minecraft:upscale", "input": raw, "x": axis, "y": axis, "z": axis}
    return op("add", {"type": "minecraft:squeeze", "input": cells}, {"type": "minecraft:beardifier"})


def surface(version: str) -> dict:
    def block(name: str) -> dict:
        return {"type": "minecraft:block", "result_state": {"Name": name} if version == "base" else name}

    rules = [{
        "type": "minecraft:condition",
        "if_true": {"type": "minecraft:stone_depth", "add_surface_depth": False, "offset": 0,
                    "secondary_depth_range": 0, "surface_type": "floor"},
        "then_run": block("nerospace:asteroid_regolith"),
    }]
    if version == "26.4":
        rules.append(block(ROCK))  # 26.4 has no default block any more
    return {"type": "minecraft:sequence", "sequence": rules}


def noise_settings(version: str) -> dict:
    temperature = noise("temperature", 1.0, 0.0)
    if version == "base":
        router = {key: 0.0 for key in ("barrier", "continents", "depth", "erosion")}
        router["final_density"] = density(version)
        router.update({key: 0.0 for key in ("fluid_level_floodedness", "fluid_level_spread", "lava",
                                            "preliminary_surface_level", "ridges")})
        router["temperature"] = temperature
        router.update({key: 0.0 for key in ("vegetation", "vein_gap", "vein_ridged", "vein_toggle")})
        return {
            "aquifers_enabled": False,
            "default_block": {"Name": ROCK},
            "default_fluid": {"Name": "minecraft:air"},
            "disable_mob_generation": False,
            "legacy_random_source": False,
            "noise": {"height": HEIGHT, "min_y": MIN_Y, "size_horizontal": 1, "size_vertical": 1},
            "noise_router": router,
            "ore_veins_enabled": False,
            "sea_level": MIN_Y,
            "spawn_target": [],
            "surface_rule": surface(version),
        }
    out = {
        "default_block": ROCK,
        "default_fluid": "minecraft:air",
        "disable_mob_generation": False,
        "legacy_random_source": False,
        "material_rule": surface(version),
        "noise": {"height": HEIGHT, "min_y": MIN_Y},
        "noise_router": {
            "chunk_surface_level": 0.0, "continents": 0.0, "depth": 0.0, "erosion": 0.0,
            "final_density": density(version), "ridges": 0.0, "temperature": temperature, "vegetation": 0.0,
        },
        "sea_level": MIN_Y,
        "spawn_target": [],
    }
    if version == "26.4":
        del out["default_block"]
    return out


def dimension() -> dict:
    def entry(name: str, low: float, high: float) -> dict:
        full = [-2.0, 2.0]
        return {"biome": "nerospace:" + name, "parameters": {
            "temperature": [low, high], "humidity": full, "continentalness": full, "erosion": full,
            "weirdness": full, "depth": 0.0, "offset": 0.0}}

    return {"type": "nerospace:" + BELT, "generator": {
        "type": "minecraft:noise",
        "biome_source": {"type": "minecraft:multi_noise", "biomes": [
            entry(BELT, -2.0, 0.25), entry("icy_drift", 0.25, 2.0)]},
        "settings": "nerospace:" + BELT}}


def dimension_type() -> dict:
    data = json.loads(ns(RES, "dimension_type/space.json").read_text(encoding="utf-8"))
    data["height"] = HEIGHT
    data["logical_height"] = HEIGHT
    data["min_y"] = MIN_Y
    return data


# --- Biomes and features ------------------------------------------------------------------------------------------

# id: block, vein size, chance to skip a block that touches air
VEINS = {
    "asteroid_chondrite": ("nerospace:chondrite", 40, 0.0),
    "asteroid_ferronickel": ("nerolandcore:ferronickel_ore", 9, 0.0),
    "asteroid_iridium": ("nerolandcore:iridium_ore", 5, 0.5),
    "asteroid_volatile_ice": ("nerolandcore:volatile_ice", 14, 0.0),
}
# placed id: vein, tries per chunk. Only a twelfth of the space is rock, so the counts look high.
PLACED = {
    "asteroid_chondrite_placed": ("asteroid_chondrite", 12),
    "asteroid_ferronickel_placed": ("asteroid_ferronickel", 30),
    "asteroid_iridium_placed": ("asteroid_iridium", 14),
    "asteroid_volatile_ice_placed": ("asteroid_volatile_ice", 8),
    "icy_drift_volatile_ice_placed": ("asteroid_volatile_ice", 40),
}
COMMON_VEINS = ["asteroid_chondrite_placed", "asteroid_ferronickel_placed", "asteroid_iridium_placed"]
BIOMES = {
    BELT: ("asteroid_volatile_ice_placed", "#8C8378"),
    "icy_drift": ("icy_drift_volatile_ice_placed", "#9FC4D6"),
}


def vein(row: tuple, modern: bool) -> dict:
    block, size, discard = row
    config = {
        "discard_chance_on_air_exposure": discard,
        "size": size,
        "targets": [{
            "state": block if modern else {"Name": block},
            "target": {"predicate_type": "minecraft:block_match", "block": ROCK},
        }],
    }
    return {"type": "minecraft:ore", **config} if modern else {"type": "minecraft:ore", "config": config}


def placed(feature: str, count: int, low: int, high: int) -> dict:
    return {"feature": "nerospace:" + feature, "placement": [
        {"type": "minecraft:count", "count": count},
        {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {
            "type": "minecraft:uniform", "min_inclusive": {"absolute": low}, "max_inclusive": {"absolute": high}}},
        {"type": "minecraft:biome"},
    ]}


def biome(name: str) -> dict:
    ice, tint = BIOMES[name]
    veins = ["nerospace:" + v for v in COMMON_VEINS + [ice]]
    out = solar.biome(None, name, -0.5, 0.0, "#0A0A10", tint, "#8FD8E8", veins)
    out["carvers"] = []
    out["features"][4] = ["nerospace:derelict_ship_placed"]
    del out["attributes"]["minecraft:visual/fog_start_distance"]
    del out["attributes"]["minecraft:visual/fog_end_distance"]
    del out["attributes"]["minecraft:visual/sky_fog_end_distance"]
    return out


# --- Sky ----------------------------------------------------------------------------------------------------------

def sky() -> dict:
    """The station's black sky with the sun nailed in place (BeltSun reads the same two angles in Java)."""
    data = json.loads((solar.ASSETS / "sky" / "station.json").read_text(encoding="utf-8"))
    sun = data["sun"][0]
    sun.update({"size": 5.0, "orbitPeriodDays": 0.0, "fixedAngle": {"yaw": 270.0, "pitch": 35.0}})
    data["moons"] = []
    data["bodies"] = [{
        "id": "jupiter",
        "texture": "nerospace:textures/sky/solar_jupiter.png",
        "size": 7.0,
        "color": "#FFFFFF",
        "glow": 0.0,
        "orbitPeriodDays": 0.0,
        "phaseOffset": 0.0,
        "inclination": 0.0,
        "fixedAngle": {"yaw": 95.0, "pitch": 24.0},
    }]
    data["stars"].update({"count": 3000, "brightness": 1.0})
    data["galaxy"].update({"opacity": 0.45, "yaw": 20.0, "pitch": 35.0})
    data["decals"] = [d for d in data["decals"] if d["id"] != "limb_sunrise"]
    data["weatherTints"] = {
        "FLARE": {"color": "#FFC46A", "strength": 0.25},
        "DEBRIS_STREAM": {"color": "#8C8378", "strength": 0.18},
    }
    data.pop("terminatorScroll", None)
    data["shootingStars"].update({"ratePerMinute": 3.0, "minPitch": -40.0})
    return data


# --- Loot, recipes, advancements ----------------------------------------------------------------------------------

DROPS_SELF = [
    "asteroid_rock", "asteroid_regolith", "chondrite", "asteroid_bricks", "shield_panel", "derelict_plating",
    "derelict_deck", "derelict_window", "derelict_lamp", "derelict_hatch", "drive_core", "drift_catcher",
]

FN = "#c:ingots/ferronickel"
IR = "#c:ingots/iridium"
TI = "#c:ingots/titanium"
# id: (category, pattern, key, count, ingredient that unlocks it, result or None for the id itself)
RECIPES = {
    "asteroid_bricks": ("building", ["RR", "RR"], {"R": ROCK}, 4, ROCK, None),
    "shield_panel": ("building", ["FRF", "RGR", "FRF"], {"F": FN, "R": ROCK, "G": "#c:ingots/gold"}, 4, FN, None),
    "derelict_plating": ("building", ["FF", "FF"], {"F": FN}, 4, FN, None),
    "derelict_deck": ("building", ["PP", "PP"], {"P": "nerospace:derelict_plating"}, 4,
                      "nerospace:derelict_plating", None),
    "derelict_window": ("building", ["PGP", "GGG", "PGP"],
                        {"P": "nerospace:derelict_plating", "G": "minecraft:glass"}, 5,
                        "nerospace:derelict_plating", None),
    "derelict_lamp": ("building", [" P ", "PGP", " P "],
                      {"P": "nerospace:derelict_plating", "G": "minecraft:glowstone_dust"}, 2,
                      "nerospace:derelict_plating", None),
    "derelict_hatch": ("building", ["PP", "PR", "PP"],
                       {"P": "nerospace:derelict_plating", "R": "minecraft:redstone"}, 2,
                       "nerospace:derelict_plating", None),
    "mag_boots": ("equipment", ["F F", "NRN"],
                  {"F": FN, "N": "#c:ingots/nerosteel", "R": "minecraft:redstone_block"}, 1, FN, None),
    "manoeuvring_thruster": ("equipment", ["TFT", "FBF", "I I"],
                             {"T": TI, "F": FN, "B": "minecraft:blaze_powder", "I": IR}, 1, IR, None),
    "rad_gauge": ("equipment", [" F ", "GQG", " R "],
                  {"F": FN, "G": "minecraft:glass_pane", "Q": "minecraft:quartz", "R": "minecraft:redstone"}, 1, FN,
                  None),
    "rock_harpoon": ("equipment", ["  I", "SF ", "FS "],
                     {"I": IR, "F": FN, "S": "minecraft:string"}, 1, IR, None),
    "drift_catcher": ("misc", ["IHI", "FDF", "FRF"],
                      {"I": IR, "H": "nerospace:rock_harpoon", "F": FN, "D": "nerospace:drive_core",
                       "R": "minecraft:redstone_block"}, 1, "nerospace:drive_core", None),
    "water_bucket_from_volatile_ice": ("misc", ["VVV", "VBV", "VVV"],
                                       {"V": "nerolandcore:volatile_ice_shard", "B": "minecraft:bucket"}, 1,
                                       "nerolandcore:volatile_ice_shard", "minecraft:water_bucket"),
}


def recipe(name: str) -> dict:
    category, pattern, key, count, _, result = RECIPES[name]
    return {"type": "minecraft:crafting_shaped", "category": category, "key": key, "pattern": pattern,
            "result": {"count": count, "id": result or "nerospace:" + name}}


def granted(parent: str) -> dict:
    return {"parent": parent, "criteria": {"granted": {"trigger": "minecraft:impossible"}},
            "requirements": [["granted"]], "sends_telemetry_event": False}


def reached() -> dict:
    return {"parent": "nerospace:station",
            "criteria": {"reached": {"conditions": {"to": "nerospace:" + BELT},
                                     "trigger": "minecraft:changed_dimension"}},
            "requirements": [["reached"]], "sends_telemetry_event": False}


def has_item(*items: str) -> dict:
    return {"parent": "nerospace:" + BELT,
            "criteria": {"has_item": {"conditions": {"items": [{"items": list(items)}]},
                                      "trigger": "minecraft:inventory_changed"}},
            "requirements": [["has_item"]], "sends_telemetry_event": False}


ADVANCEMENTS = {
    BELT: reached(),
    f"worlds/{BELT}/ice": has_item("nerolandcore:volatile_ice_shard", "nerolandcore:volatile_ice"),
    f"worlds/{BELT}/iridium": has_item("nerolandcore:raw_iridium", "nerolandcore:iridium_ore"),
    f"worlds/{BELT}/boots": has_item("nerospace:mag_boots"),
    f"worlds/{BELT}/harpoon": granted("nerospace:" + BELT),
    f"worlds/{BELT}/core": has_item("nerospace:drive_core"),
    f"worlds/{BELT}/dock": granted("nerospace:" + BELT),
    f"worlds/{BELT}/catcher": granted("nerospace:" + BELT),
}

# --- Tags ---------------------------------------------------------------------------------------------------------

HULL = ["nerospace:derelict_plating", "nerospace:derelict_deck", "nerospace:derelict_window",
        "nerospace:derelict_lamp", "nerospace:derelict_hatch"]
MACHINES = ["nerospace:drive_core", "nerospace:drift_catcher", "nerospace:derelict_docking_ring"]
STONES = [ROCK, "nerospace:chondrite", "nerospace:asteroid_bricks"]
TAGS = {
    "minecraft/tags/block/mineable/pickaxe": STONES + ["nerospace:shield_panel"] + HULL + MACHINES,
    "minecraft/tags/block/mineable/shovel": ["nerospace:asteroid_regolith"],
    "minecraft/tags/block/needs_stone_tool": ["nerospace:shield_panel", "nerospace:drive_core"],
    "nerospace/tags/block/radiation_shade": ["nerospace:shield_panel"],
    "nerospace/tags/block/airtight": ["nerospace:shield_panel"] + HULL[:4],
    "nerospace/tags/block/oxygen_sealing": ["nerospace:shield_panel"] + HULL[:4],
    "nerospace/tags/item/hydration_input": ["nerolandcore:volatile_ice_shard"],
    "neroland/tags/item/highlight/tools": ["nerospace:asteroid_belt_compass", "nerospace:rock_harpoon"],
}


def new_tag(values: list, optional: bool = False) -> dict:
    return {"replace": False, "values": [{"id": v, "required": False} for v in values] if optional else values}


SOLID = ["asteroid_rock", "asteroid_regolith", "chondrite", "asteroid_bricks", "shield_panel", "derelict_plating",
         "derelict_deck", "derelict_window", "derelict_lamp", "derelict_hatch", "drive_core", "derelict_docking_ring",
         "drift_catcher"]


def add_to_tag(path: Path, values: list) -> None:
    if not path.exists():
        write(path, new_tag(values))
        return
    data = json.loads(path.read_text(encoding="utf-8"))
    have = {v["id"] if isinstance(v, dict) else v for v in data["values"]}
    missing = [v for v in values if v not in have]
    if not missing:
        return
    if CHECK:
        DRIFT.append(str(path.relative_to(solar.REPO)))
        return
    data["values"].extend(missing)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


# --- NeroRuins ----------------------------------------------------------------------------------------------------

RUINS_PALETTE = {
    "minecraft:polished_andesite": "nerospace:asteroid_bricks",
    "minecraft:smooth_stone": "nerospace:asteroid_bricks",
    "minecraft:polished_tuff": "nerospace:asteroid_rock",
    "minecraft:mossy_stone_bricks": "nerospace:asteroid_rock",
    "minecraft:polished_deepslate": "nerospace:chondrite",
    "minecraft:deepslate_tiles": "nerospace:chondrite",
    "minecraft:smooth_red_sandstone": "nerospace:asteroid_rock",
    "minecraft:coarse_dirt": "nerospace:asteroid_regolith",
    "minecraft:gravel": "nerospace:asteroid_regolith",
    "minecraft:podzol": "nerospace:asteroid_regolith",
}

# --- English ------------------------------------------------------------------------------------------------------


def both(name: str, text: str) -> dict:
    return {"block.nerospace." + name: text, "item.nerospace." + name: text}


LANG = {
    f"destination.nerospace.{BELT}": "Asteroid Belt",
    f"destination.nerospace.{BELT}.short": "Belt",
    **both("asteroid_rock", "Asteroid Rock"),
    **both("asteroid_regolith", "Asteroid Regolith"),
    **both("chondrite", "Chondrite"),
    **both("asteroid_bricks", "Asteroid Bricks"),
    **both("shield_panel", "Shield Panel"),
    **both("derelict_plating", "Derelict Plating"),
    **both("derelict_deck", "Derelict Deck"),
    **both("derelict_window", "Derelict Window"),
    **both("derelict_lamp", "Derelict Lamp"),
    **both("derelict_hatch", "Derelict Hatch"),
    **both("drive_core", "Drive Core"),
    **both("derelict_docking_ring", "Dead Docking Ring"),
    **both("drift_catcher", "Drift Catcher"),
    "item.nerospace.asteroid_belt_compass": "Asteroid Belt Compass",
    "item.nerospace.mag_boots": "Mag Boots",
    "item.nerospace.mag_boots.tooltip": "Walk normally where gravity is weak",
    "item.nerospace.mag_boots.tooltip.2": "2 FE per tick while they hold you down",
    "item.nerospace.manoeuvring_thruster": "Manoeuvring Thruster",
    "item.nerospace.manoeuvring_thruster.tooltip": "Off the ground: sprint to fly where you look, jump up, sneak down",
    "item.nerospace.manoeuvring_thruster.tooltip.2": "10 FE per tick, only where gravity is weak",
    "item.nerospace.rad_gauge": "Rad Gauge",
    "item.nerospace.rad_gauge.tooltip": "Shows the radiation around you",
    "item.nerospace.rad_gauge.tooltip.2": "In the Asteroid Belt it also tells you when a rock shades you",
    "item.nerospace.rock_harpoon": "Rock Harpoon",
    "item.nerospace.rock_harpoon.tooltip": "Reels in a drifting rock, or pulls you to a big one",
    "item.nerospace.rock_harpoon.tooltip.2": "Use to fire, use again to let go",
    "block.nerospace.shield_panel.tooltip": "Blocks radiation from the sky",
    "block.nerospace.derelict_docking_ring.repair": "Dead. A Field Repair Kit would bring it back.",
    "subtitles.nerospace.drifter.hit": "Rock is struck",
    "subtitles.nerospace.drifter.break": "Rock breaks apart",
    "subtitles.nerospace.rock_harpoon.latch": "Harpoon latches on",
    "subtitles.nerospace.rock_harpoon.release": "Harpoon lets go",
    "entity.nerospace.drifter": "Drifter",
    "entity.nerospace.harpoon_head": "Harpoon Head",
    "death.attack.nerospace.drifter": "%1$s was struck by a drifting rock",
    "death.attack.nerospace.drifter.player": "%1$s was struck by a drifting rock while fighting %2$s",
    f"biome.nerospace.{BELT}": "Asteroid Belt",
    "biome.nerospace.icy_drift": "Icy Drift",
    "hud.nerospace.rad_gauge": "Radiation %s",
    "hud.nerospace.rad_gauge.shade": "Radiation %s, in shadow",
    "hud.nerospace.rad_gauge.sun": "Radiation %s, in the sun",
    "hud.nerospace.weather.debris_stream": "Debris stream",
    "weather.nerospace.debris_stream": "Debris Stream",
    "message.nerospace.belt.rescued": "You fell out of the belt. The waystation pulled you in.",
    "message.nerospace.belt.rescued_suit": "You fell out of the belt. The waystation pulled you in, but your suit is damaged.",
    "message.nerospace.harpoon.snapped": "The line snapped",
    "container.nerospace.drift_catcher": "Drift Catcher",
    "gui.nerospace.drift_catcher.idle": "Waiting for a rock",
    "gui.nerospace.drift_catcher.pulling": "Reeling in a rock",
    "gui.nerospace.drift_catcher.no_power": "Not enough power",
    "gui.nerospace.drift_catcher.full": "No room left",
    f"gui.nerospace.rocket.gear.{BELT}": "a sealed suit with Rad Lining, or a rock between you and the sun",
    "command.nerospace.gallery.label.asteroid_belt": "Asteroid Belt: rock, dust and the three belt ores",
    "command.nerospace.gallery.label.derelict_ship": "Derelict shuttle: its Docking Ring can be repaired",
    "command.nerospace.gallery.label.drifters": "Drifters: rock, iridium and ice",
    "command.nerospace.gallery.label.drift_catcher": "Drift Catcher",
    "command.nerospace.gallery.label.shield_shelter": "Shield Panel storm shelter",
    "demo.nerospace.label.belt_ores": "Asteroid Belt ores",
    "demo.nerospace.label.drifters": "Drifters: rock, iridium and ice",
    "demo.nerospace.label.drift_catcher": "Drift Catcher",
    "demo.nerospace.label.sky.rock_field": "The waystation in the rock field",
    "demo.nerospace.guide.1": "Rockets, life support and ten worlds to visit",
    f"advancements.nerospace.{BELT}.title": "Asteroid Belt",
    f"advancements.nerospace.{BELT}.description": "A black void full of floating rock between Mars and Jupiter.",
    "gui.nerospace.star_guide.chapter.asteroid_belt": "Asteroid Belt",
    "gui.nerospace.star_guide.rail.asteroid_belt": "Belt",
}
STEPS = {
    "belt_arrive": ("Between Two Worlds", "Fly a Tier 3 rocket to the Asteroid Belt. You dock at a small waystation. "
                    "Gravity is almost nothing, so jump gently, and keep a rock between you and the sun: its shadow is "
                    "the only shelter from the radiation."),
    "belt_ice": ("Drink the Rocks", "Pale blue Volatile Ice hides in the belt's rock and fills the icy drifts. Its shards "
                 "fill a bucket with water, feed a Hydration Module, and refine into rocket fuel."),
    "belt_boots": ("Both Feet Down", "Fit Mag Boots in a suit and walk on any rock as if it were a planet. Add a "
                   "Manoeuvring Thruster to cross the gaps."),
    "belt_iridium": ("Rare Metal", "Iridium is scarce everywhere but here. Look for it deep inside the larger rocks and "
                     "bring some raw iridium home."),
    "belt_harpoon": ("Gone Fishing", "Small rocks drift past in straight lines. Fire a Rock Harpoon at one and reel it in, "
                     "then break it up with a pickaxe."),
    "belt_core": ("Dead Freighters", "Old ships hang between the rocks. Board one through its hatch, search the lockers "
                  "and take the Drive Core from the engine room."),
    "belt_dock": ("Lights On", "Every wreck still has a docking ring on its back. Use a Field Repair Kit on it and it becomes "
                  "a landing node of your own."),
    "belt_catcher": ("Let Them Come", "Build a Drift Catcher around a Drive Core and give it power. It reels in every rock "
                     "that drifts within 24 blocks and breaks it down for you."),
}
for step, (title, text) in STEPS.items():
    LANG["gui.nerospace.star_guide.step." + step] = title
    LANG["gui.nerospace.star_guide.step." + step + ".text"] = text


def generate() -> None:
    write(ns(RES, f"dimension/{BELT}.json"), dimension())
    write(ns(RES, f"dimension_type/{BELT}.json"), dimension_type())
    write(ns(RES, f"worldgen/noise_settings/{BELT}.json"), noise_settings("base"))
    write(ns(RES263, f"worldgen/noise_settings/{BELT}.json"), noise_settings("26.3"))
    write(ns(RES264, f"worldgen/noise_settings/{BELT}.json"), noise_settings("26.4"))
    for name, row in NOISES.items():
        write(ns(RES, f"worldgen/noise/{BELT}/{name}.json"), row)
        write(ns(RES263, f"worldgen/noise/{BELT}/{name}.json"), noise_263(row))
    for name in BIOMES:
        base = biome(name)
        write(ns(RES, f"worldgen/biome/{name}.json"), base)
        write(ns(RES263, f"worldgen/biome/{name}.json"), solar.biome263(base, name))
    for name, row in VEINS.items():
        write(ns(RES, f"worldgen/configured_feature/{name}.json"), vein(row, False))
        write(ns(RES263, f"worldgen/feature/{name}.json"), vein(row, True))
    for name, (feature, count) in PLACED.items():
        write(ns(RES, f"worldgen/placed_feature/{name}.json"), placed(feature, count, MIN_Y, HEIGHT - 1))
    write(ns(RES, "worldgen/configured_feature/derelict_ship.json"), {"type": "nerospace:derelict_ship", "config": {}})
    write(ns(RES263, "worldgen/feature/derelict_ship.json"), {"type": "nerospace:derelict_ship"})
    write(ns(RES, "worldgen/placed_feature/derelict_ship_placed.json"), placed("derelict_ship", 1, 60, 190))

    write(ns(RES, "damage_type/drifter.json"), {
        "message_id": "nerospace.drifter", "exhaustion": 0.1,
        "scaling": "when_caused_by_living_non_player", "effects": "hurt"})

    write(solar.ASSETS / "sky" / f"{BELT}.json", sky())

    for block in DROPS_SELF:
        write(ns(RES, f"loot_table/blocks/{block}.json"), solar.loot(block, False))
        write(ns(RES263, f"loot_table/blocks/{block}.json"), solar.loot(block, True))
    for name, (category, _, _, _, unlock, _) in RECIPES.items():
        write(ns(RES, f"recipe/{name}.json"), recipe(name))
        write(ns(RES, f"advancement/recipes/{category}/{name}.json"), solar.recipe_unlock(name, unlock))
    for name, data in ADVANCEMENTS.items():
        write(ns(RES, f"advancement/{name}.json"), data)
    write(ns(RES, "neroland_gates/reached_belt.json"), {"scope": "player", "title": "Reached the Asteroid Belt"})

    for path, values in TAGS.items():
        add_to_tag(RES / "data" / (path + ".json"), values)
    # Every solid block, for the 26.3 heightmap; the ring is a machine that contraptions must leave alone.
    add_to_tag(RES263 / "data/minecraft/tags/block/blocks_motion_no_leaves.json", [f"nerospace:{b}" for b in SOLID])
    add_to_tag(RES / "data/create/tags/block/non_movable.json",
               ["nerospace:derelict_docking_ring", "nerospace:drift_catcher"])
    write(ns(RES, "tags/block/belt_rock.json"), new_tag([
        ROCK, "nerospace:asteroid_regolith", "nerospace:chondrite", "nerolandcore:ferronickel_ore",
        "nerolandcore:iridium_ore", "nerolandcore:volatile_ice"]))
    write(RES / "data" / "neroland" / "tags" / "worldgen" / "biome" / "space" / "asteroid_biomes.json",
          new_tag(["nerospace:" + b for b in BIOMES], optional=True))
    write(ns(RES, f"neroruins/host_palettes/{BELT}.json"),
          {"dimension": "nerospace:" + BELT, "blocks": RUINS_PALETTE})

    if CHECK:
        lang = json.loads((solar.ASSETS / "lang" / "en_us.json").read_text(encoding="utf-8"))
        DRIFT.extend("en_us.json: " + k for k, v in LANG.items() if lang.get(k) != v)
    else:
        solar.append_lang(LANG)


if __name__ == "__main__":
    generate()
    if DRIFT:
        print("Out of date:\n  " + "\n  ".join(DRIFT))
        raise SystemExit(1)
    print("Asteroid Belt data is up to date." if CHECK else "Asteroid Belt data written.")
