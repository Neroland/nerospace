#!/usr/bin/env python3
"""Generate the solar-system worlds added beside Titan: data, Java planet rows, lang, quests, wiki pages.

The worldgen noise is Titan's pipeline with the planet id, surface blocks and sea level swapped, so each
world is a real solid crust (caves, hills, four biomes) rather than an empty box. Edit this table, then run:

    python3 tools/gen_solar_system.py
    python3 tools/gen_sky_overlays.py

Existing files are overwritten for generated paths (the outputs are owned by this script). Textures (blocks,
compasses, linings, sky discs and planet icons) are painted by tools/gen_solar_art.py, not here.

Each world's ore is Neroland Core's (1.29.0+), like Titan's nerolandcore:clathrate_ore: Nerospace registers no
ore block or item for it and only names it by id (worldgen, terraform table, advancements, quests, Star Guide).
Core owns its block, raw item, loot, tags and art. The raw drop is nerolandcore:raw_<mineral>.
"""
from __future__ import annotations

import json
import os
import shutil
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
COMMON = REPO / "common" / "src" / "main"
RES = COMMON / "resources"
# common/src/main/resources-26.3 sits next to resources
RES263 = COMMON / "resources-26.3"
JAVA = COMMON / "java" / "za" / "co" / "neroland" / "nerospace"
ASSETS = RES / "assets" / "nerospace"

# id, English name, tier, gravity, hazard, archetype, temp band, radiation, day ticks,
# solar (high enough that the day-average clears SolarMath.LEGACY_FLAT 2.0, SolarAverageTest), daylight peak,
# daylight floor, weather event, mean interval, min dur, max dur,
# mining speed, miner tier, salt, colony profile, no atmosphere,
# crust, surface, accent, ore (a Neroland Core block id), bricks,
# map colour, sound, sky zenith/horizon/fog/night zenith/night horizon,
# accent argb, dark argb, sea level, continentalness octave, parent lang or "",
# orbit au, orbit angle turns, pressure, acid, gear words for the wiki.
WORLDS = [
    ("mercury", "Mercury", 3, 0.38, "HEAT", "VOLCANIC", "INFERNAL", 3, 176000, 4.6, 1.0, 0.14,
     "SOLAR_SCORCH", 90000, 3000, 7000, 0.85, 2, "0x4D455243L", "scorched_basin", False,
     "scorched_basalt", "sunbaked_regolith", "caloris_glass", "nerolandcore:cinnabar_ore", "scorched_bricks",
     "TERRACOTTA_ORANGE", "BASALT", "#2A1008", "#E07030", "#C45A28", "#100404", "#3A1408",
     "0xFFE07030", "0xFF6A3018", 12, -7, "", 0.39, 0.12, False, False,
     "Thermal Weave and Rad Lining",
     "A sun-baked iron crust. Days are long and blinding, nights hard and cold, and the open ground is irradiated."),
    ("venus", "Venus", 4, 0.90, "HEAT", "VOLCANIC", "INFERNAL", 1, 243000, 12.0, 0.42, 0.06,
     "ACID_RAIN", 70000, 5000, 11000, 0.6, 3, "0x56454E55L", "acid_shore", True,
     "venus_basalt", "acid_crust", "pyrite_sand", "nerolandcore:tesserite_ore", "pyrite_bricks",
     "COLOR_YELLOW", "STONE", "#6A4010", "#E8C040", "#C48820", "#2A1808", "#4A3010",
     "0xFFE8C040", "0xFF6A4010", 18, -8, "", 0.72, 0.38, False, True,
     "Thermal Weave and Acid Lining",
     "A crushing oven of sulfuric cloud over a basalt crust. Acid rain eats an unlined suit. The air never becomes breathable."),
    ("jupiter", "Jupiter", 4, 1.65, "RADIATION", "GAS_GIANT", "COLD", 3, 10000, 5.3, 0.7, 0.08,
     "BAND_STORM", 50000, 4000, 9000, 0.5, 4, "0x4A555049L", "metallic_deck", True,
     "metallic_hydrogen", "ammonia_cloudstone", "red_spot_stone", "nerolandcore:jovium_ore", "band_bricks",
     "COLOR_ORANGE", "METAL", "#3A2010", "#E09040", "#C06020", "#140808", "#3A2018",
     "0xFFE09040", "0xFF6A2808", 8, -11, "", 2.4, 0.55, True, False,
     "Rad Lining and Pressure Lining",
     "A solid metallic-hydrogen deck under the cloud bands, heavy to walk and washed in magnetospheric radiation. The Great Red Spot is a stone basin."),
    ("saturn", "Saturn", 4, 1.06, "COLD", "GAS_GIANT", "FRIGID", 1, 11000, 6.8, 0.55, 0.06,
     "RING_SNOW", 80000, 4000, 9000, 0.6, 3, "0x53415455L", "ring_plain", True,
     "saturn_ice", "ring_dust_stone", "gold_haze_rock", "nerolandcore:cronium_ore", "ring_bricks",
     "TERRACOTTA_YELLOW", "STONE", "#3A3020", "#E8D090", "#C4A060", "#141008", "#3A3020",
     "0xFFE8D090", "0xFF6A5430", 10, -10, "", 3.3, 0.72, True, False,
     "Cryo Weave and Pressure Lining",
     "A pale gold ice crust. Ring-shadow lanes stripe the ground, and ammonia snow falls in slow sheets."),
    ("uranus", "Uranus", 4, 0.89, "COLD", "GAS_GIANT", "FRIGID", 0, 17200, 9.2, 0.4, 0.05,
     "ICE_SQUALL", 60000, 5000, 10000, 0.55, 4, "0x5552414EL", "ice_giant_crust", True,
     "uranus_ice", "methane_slate", "cyan_cloudstone", "nerolandcore:caelite_ore", "cyan_bricks",
     "COLOR_CYAN", "GLASS", "#103038", "#40E0D0", "#208888", "#041018", "#103038",
     "0xFF40E0D0", "0xFF106060", 14, -9, "", 4.2, 0.08, True, False,
     "Cryo Weave and Pressure Lining",
     "A featureless-looking methane ice giant up close is anything but: tilted seasons, cyan slate, and squalls that sand the crust smooth."),
    ("neptune", "Neptune", 4, 1.14, "COLD", "GAS_GIANT", "FRIGID", 0, 16100, 10.3, 0.35, 0.05,
     "DARK_STORM", 45000, 5000, 12000, 0.5, 4, "0x4E455054L", "wind_crust", True,
     "neptune_ice", "wind_ridge_stone", "dark_storm_basalt", "nerolandcore:abyssite_ore", "storm_bricks",
     "COLOR_BLUE", "DEEPSLATE", "#081028", "#2060E0", "#1840A0", "#040814", "#101830",
     "0xFF2060E0", "0xFF102060", 16, -8, "", 5.0, 0.84, True, False,
     "Cryo Weave and Pressure Lining",
     "The deepest blue ice, cut by wind ridges. Dark storms crawl the crust and the sun is a small hard point."),
    ("pluto", "Pluto", 4, 0.07, "COLD", "FROZEN", "FRIGID", 0, 153000, 16.0, 0.22, 0.04,
     "NITROGEN_SNOW", 100000, 4000, 8000, 0.75, 3, "0x504C5554L", "nitrogen_plain", False,
     "nitrogen_ice", "tholin_frost", "pluto_rock", "nerolandcore:charonite_ore", "nitrogen_bricks",
     "COLOR_LIGHT_BLUE", "GLASS", "#101018", "#C8D0E0", "#8898B0", "#06060C", "#181820",
     "0xFFC8D0E0", "0xFF404858", 6, -6, "", 5.8, 0.22, False, False,
     "Cryo Weave",
     "Frozen nitrogen over a dark tholin rock. Gravity is a suggestion. The sun is a bright star and the snow never melts."),
    ("ganymede", "Ganymede", 4, 0.15, "COLD", "FROZEN", "FRIGID", 2, 172000, 7.4, 0.5, 0.06,
     "RAD_BELT", 80000, 4000, 8000, 0.7, 3, "0x47414E59L", "grooved_ice", False,
     "ganymede_ice", "grooved_terrain", "ganymede_rock", "nerolandcore:ganymedite_ore", "groove_bricks",
     "COLOR_GRAY", "STONE", "#1A1C22", "#C0C8D0", "#808890", "#08080C", "#202028",
     "0xFFC0C8D0", "0xFF404850", 10, -7, "jupiter", 2.55, 0.62, False, False,
     "Cryo Weave and Rad Lining",
     "Jupiter's largest moon: grooved ice lanes and a rockier ancient terrain, still inside the radiation belt."),
    ("callisto", "Callisto", 3, 0.13, "COLD", "BARREN_MOON", "COLD", 0, 400000, 6.7, 0.55, 0.07,
     "CRATER_DUST", 110000, 3000, 7000, 0.8, 2, "0x43414C4CL", "crater_field", False,
     "callisto_ice", "crater_regolith", "callisto_rock", "nerolandcore:callistite_ore", "crater_bricks",
     "COLOR_BROWN", "STONE", "#1A1410", "#A08060", "#6A5040", "#0C0806", "#2A2018",
     "0xFFA08060", "0xFF4A3828", 8, -6, "jupiter", 2.7, 0.33, False, False,
     "a Tier 2 Pathfinder suit (mild cold)",
     "The outermost Galilean moon, outside the worst of the belt: ancient craters, dark ice, and dust that hangs after a strike."),
]


# The stage-3 livestock each world's terraform table seeds (and its Living biome spawns), always an existing
# Nerospace species: the hot worlds take Cindara's strutter, the gas giants Titan's drifter, the outer ice worlds
# Glacira's woolly drift and the Jovian moons Luna's hopper.
FAUNA = {
    "mercury": "ember_strutter", "venus": "ember_strutter",
    "jupiter": "dune_drifter", "saturn": "dune_drifter",
    "uranus": "woolly_drift", "neptune": "woolly_drift", "pluto": "woolly_drift",
    "ganymede": "moon_hopper", "callisto": "moon_hopper",
}


def W(i):
    keys = ("id name tier gravity hazard archetype temp rad day solar peak floor "
            "weather interval dmin dmax mine_speed mine_tier salt colony no_atmo "
            "crust surface accent ore bricks map_color sound zenith horizon fog night_z night_h "
            "accent_argb dark_argb sea octave parent au angle pressure acid gear blurb").split()
    return dict(zip(keys, WORLDS[i]))


def worlds():
    return [W(i) for i in range(len(WORLDS))]


def core_path(w) -> str:
    """The ore's path in Neroland Core, e.g. cinnabar_ore."""
    ns, path = w["ore"].split(":")
    if ns != "nerolandcore" or not path.endswith("_ore"):
        raise SystemExit("ore must be a nerolandcore:<mineral>_ore id: " + w["ore"])
    return path


def mineral(w) -> str:
    """The mineral word, e.g. cinnabar."""
    return core_path(w)[:-len("_ore")]


def raw_item(w) -> str:
    """Core's raw drop for the ore, e.g. nerolandcore:raw_cinnabar."""
    return "nerolandcore:raw_" + mineral(w)


def mineral_name(w) -> str:
    return mineral(w).replace("_", " ").title()


def rewrite(text: str, w: dict) -> str:
    text = text.replace("titan_methane_seas", w["id"] + "_lowlands")
    text = text.replace("titan_cryovolcanic_fields", w["id"] + "_rifts")
    text = text.replace("titan_ice_plains", w["id"] + "_plains")
    text = text.replace("titan_dunes", w["id"] + "_highlands")
    text = text.replace("titan_ice", w["crust"])
    text = text.replace("tholin_sandstone", w["crust"])
    text = text.replace("tholin_sand", w["surface"])
    text = text.replace("methane_frost", w["surface"])
    text = text.replace("cryolava_rock", w["accent"])
    text = text.replace("nerospace:liquid_methane", SEA_FLUID)
    text = text.replace("titan", w["id"])
    text = text.replace('"sea_level": 58', '"sea_level": %d' % w["sea"])
    return text


# Placeholder for the sea block, swapped by sea_fluid() once the settings are parsed.
SEA_FLUID = "nerospace:__sea__"
HOT_SEAS = ("mercury", "venus")


def sea_fluid(text: str, w: dict) -> str:
    """Molten rock pools on the hot worlds, packed ice (it never melts) on the cold ones. Never water."""
    data = json.loads(text)
    hot = w["id"] in HOT_SEAS
    if isinstance(data.get("default_fluid"), dict):
        data["default_fluid"] = ({"Name": "minecraft:lava", "Properties": {"level": "0"}} if hot
                                 else {"Name": "minecraft:packed_ice"})
    else:
        data["default_fluid"] = "minecraft:lava" if hot else "minecraft:packed_ice"
    out = json.dumps(data, indent=2) + "\n"
    if SEA_FLUID in out:
        raise SystemExit("sea placeholder left in noise settings for " + w["id"])
    return out


def copy_tree(src: Path, dst: Path, w: dict) -> None:
    if dst.exists():
        shutil.rmtree(dst)
    for dirpath, _, files in os.walk(src):
        rel = Path(dirpath).relative_to(src)
        out_dir = dst / rel
        out_dir.mkdir(parents=True, exist_ok=True)
        for name in files:
            raw = (Path(dirpath) / name).read_text(encoding="utf-8")
            text = rewrite(raw, w)
            if name == "continentalness.json":
                # Pre-26.3 noise uses firstOctave; the 26.3 overlay uses base_octave.
                text = text.replace('"firstOctave": -9', '"firstOctave": %d' % w["octave"])
                text = text.replace('"base_octave": -9', '"base_octave": %d' % w["octave"])
                if ('"firstOctave": %d' % w["octave"]) not in text and ('"base_octave": %d' % w["octave"]) not in text:
                    raise SystemExit("continentalness octave not applied for " + w["id"])
            (out_dir / name).write_text(text, encoding="utf-8")


def write(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")
    json.loads(text) if path.suffix == ".json" else None


def dim_type(w: dict) -> str:
    return """{
  "ambient_light": 0.0,
  "attributes": {
    "minecraft:gameplay/bed_rule": {
      "can_set_spawn": "always",
      "can_sleep": "always"
    },
    "minecraft:visual/cloud_color": "#00000000",
    "minecraft:visual/fog_color": "%s",
    "minecraft:visual/moon_angle": 155.0,
    "minecraft:visual/sky_color": "%s",
    "minecraft:visual/star_brightness": 0.15,
    "minecraft:visual/sun_angle": 335.0,
    "minecraft:visual/sunrise_sunset_color": "#00000000",
    "minecraft:visual/water_fog_color": "%s"
  },
  "coordinate_scale": 1.0,
  "has_ceiling": false,
  "has_ender_dragon_fight": false,
  "has_fixed_time": true,
  "has_skylight": true,
  "height": 384,
  "infiniburn": "#minecraft:infiniburn_overworld",
  "logical_height": 384,
  "min_y": -64,
  "monster_spawn_block_light_limit": 0,
  "monster_spawn_light_level": {
    "type": "minecraft:uniform",
    "max_inclusive": 7,
    "min_inclusive": 0
  },
  "skybox": "overworld"
}
""" % (w["fog"], w["horizon"], w["night_h"])


# Moons seen from each giant's sky (id, sky texture, size, tint, yaw, pitch). Never the world's own disc.
MOONS_SEEN = {
    "jupiter": [("io", "io", 7.0, "#FFFFFF", 40.0, 22.0),
                ("ganymede", "solar_ganymede", 6.0, "#FFFFFF", -55.0, 34.0),
                ("callisto", "solar_callisto", 4.0, "#FFFFFF", 120.0, 16.0)],
    "saturn": [("titan", "moon_small", 6.0, "#E8A050", -30.0, 24.0),
               ("rhea", "moon_small", 3.5, "#D8D4CC", 70.0, 38.0)],
    "uranus": [("titania", "moon_small", 4.0, "#C8C4C0", 35.0, 30.0),
               ("miranda", "moon_small", 3.0, "#B8B8B8", -80.0, 18.0)],
    "neptune": [("triton", "moon_small", 5.0, "#E8C8C0", -40.0, 28.0)],
}


def sky_json(w: dict) -> str:
    body = ""
    if w["parent"] == "jupiter":
        body = """
  "bodies": [
    {
      "id": "jupiter",
      "texture": "nerospace:textures/sky/jupiter.png",
      "size": 28.0,
      "color": "#FFFFFF",
      "glow": 0.0,
      "fixedAngle": { "yaw": 10.0, "pitch": 42.0 },
      "phases": false,
      "earthshine": 0.0
    }
  ],"""
    elif w["id"] in MOONS_SEEN:
        # A world never shows its own disc: the giants see their moons instead (fixed, tinted small discs).
        rows = []
        for mid, tex, size, color, yaw, pitch in MOONS_SEEN[w["id"]]:
            rows.append("""    {
      "id": "%s",
      "texture": "nerospace:textures/sky/%s.png",
      "size": %.1f,
      "color": "%s",
      "glow": 0.0,
      "fixedAngle": { "yaw": %.1f, "pitch": %.1f },
      "phases": false,
      "earthshine": 0.0
    }""" % (mid, tex, size, color, yaw, pitch))
        body = """
  "bodies": [
""" + ",\n".join(rows) + """
  ],"""
    else:
        body = """
  "bodies": [],"""
    event = w["weather"]
    return """{
  "shaderDimension": "overworld",
  "background": {
    "zenith": "%s",
    "horizon": "%s",
    "nightZenith": "%s",
    "nightHorizon": "%s",
    "blend": "daylight",
    "rampTopDeg": 80.0,
    "rampTexture": "nerospace:textures/sky/horizon_ramp_soft.png"
  },
  "fog": {
    "color": "%s",
    "nightColor": "%s",
    "start": 0.15,
    "end": 0.85
  },
  "stars": {
    "count": %d,
    "brightness": 0.8,
    "alwaysVisible": false,
    "tint": "#FFFFFF",
    "palette": "natural",
    "twinkle": 0.3,
    "sizeScale": 0.8
  },
  "sun": [
    {
      "id": "sol",
      "texture": "nerospace:textures/sky/sun_white.png",
      "size": %.1f,
      "color": "#FFE6C0",
      "glow": 0.5,
      "orbitPeriodDays": 1.0,
      "phaseOffset": 0.0,
      "inclination": 18.0
    }
  ],
  "moons": [],
  %s
  "clouds": "none",
  "horizonHaze": {
    "color": "%s",
    "strength": 0.45,
    "nightColor": "%s",
    "nightStrength": 0.3
  },
  "weatherTints": {
    "%s": {
      "sky": "%s",
      "fog": "%s",
      "strengthAtPeak": 0.55,
      "bodyFade": 0.4,
      "starFade": 0.7,
      "hazeBoost": 0.35,
      "hazeColor": "%s"
    }
  },
  "gradient": [
    { "phase": 0.0, "zenith": "%s", "horizon": "%s", "fog": "%s" },
    { "phase": 0.25, "zenith": "%s", "horizon": "%s", "fog": "%s" },
    { "phase": 0.5, "zenith": "%s", "horizon": "%s", "fog": "%s" },
    { "phase": 0.75, "zenith": "%s", "horizon": "%s", "fog": "%s" }
  ]
}
""" % (
        w["zenith"], w["horizon"], w["night_z"], w["night_h"],
        w["fog"], w["night_h"],
        40 if w["id"] in ("pluto", "callisto", "ganymede", "mercury") else 8,
        14.0 if w["id"] == "mercury" else (3.0 if w["id"] in ("neptune", "pluto", "uranus") else 7.0),
        body,
        w["horizon"], w["night_h"],
        event, w["night_h"], w["fog"], w["horizon"],
        w["night_z"], w["night_h"], w["night_h"],
        w["zenith"], w["horizon"], w["fog"],
        w["zenith"], w["horizon"], w["fog"],
        w["night_z"], w["night_h"], w["night_h"],
    )


def biome(w, suffix, temp, downfall, fog, grass, water, features) -> dict:
    return {
        "attributes": {
            "minecraft:visual/water_fog_color": fog,
            "minecraft:visual/fog_start_distance": 8.0,
            "minecraft:visual/fog_end_distance": 96.0,
            "minecraft:visual/sky_fog_end_distance": 128.0,
        },
        "carvers": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"],
        "downfall": downfall,
        "effects": {"foliage_color": grass, "grass_color": grass, "water_color": water},
        "features": [[], [], [], [], [], [], features, [], [], [], []],
        "has_precipitation": False,
        "spawn_costs": {},
        "spawners": {"ambient": [], "axolotls": [], "creature": [], "misc": [], "monster": [],
                     "underground_water_creature": [], "water_ambient": [], "water_creature": []},
        "temperature": temp,
    }


def biome263(base: dict, where: str) -> str:
    """The 26.3 overlay text, exactly as tools/gen_biome_overlays.py writes it (BiomeOverlay26_3Test checks it)."""
    import sys
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    import gen_biome_overlays
    return json.dumps(gen_biome_overlays.convert(base, where), indent=2, sort_keys=True) + "\n"


def loot(item: str, modern: bool) -> dict:
    if modern:
        return {
            "type": "minecraft:block",
            "pools": [{
                "bonus_rolls": 0,
                "condition": {"type": "minecraft:survives_explosion"},
                "entries": [{"type": "minecraft:item", "name": "nerospace:" + item}],
                "rolls": 1,
            }],
            "random_sequence": "nerospace:blocks/" + item,
        }
    return {
        "type": "minecraft:block",
        "pools": [{
            "bonus_rolls": 0.0,
            "conditions": [{"condition": "minecraft:survives_explosion"}],
            "entries": [{"type": "minecraft:item", "name": "nerospace:" + item}],
            "rolls": 1.0,
        }],
        "random_sequence": "nerospace:blocks/" + item,
    }


def cube(block: str) -> dict:
    return {"parent": "minecraft:block/cube_all", "textures": {"all": "nerospace:block/" + block}}


def blockstate(block: str) -> dict:
    return {"variants": {"": {"model": "nerospace:block/" + block}}}


def item_model_block(block: str) -> dict:
    return {"parent": "nerospace:block/" + block}


def item_def(model: str) -> dict:
    """1.21.4+ item model definition (assets/<ns>/items/<id>.json)."""
    return {"model": {"type": "minecraft:model", "model": "nerospace:" + model}}


def item_model_flat(item: str) -> dict:
    return {"parent": "minecraft:item/generated", "textures": {"layer0": "nerospace:item/" + item}}


def recipe_bricks(w) -> dict:
    return {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "key": {"C": "nerospace:" + w["crust"]},
        "pattern": ["CC", "CC"],
        "result": {"count": 4, "id": "nerospace:" + w["bricks"]},
    }


def recipe_unlock(recipe: str, ingredient: str) -> dict:
    """Same shape tools/gen_recipe_unlocks.py writes. `ingredient` is a full id, a #tag, or a list of ids."""
    return {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_ingredient": {
                "conditions": {"items": [{"items": ingredient}]},
                "trigger": "minecraft:inventory_changed",
            }
        },
        "requirements": [["has_ingredient"]],
        "rewards": {"recipes": ["nerospace:" + recipe]},
    }


def ore_feature(w, modern: bool) -> dict:
    if modern:
        return {
            "type": "minecraft:ore",
            "discard_chance_on_air_exposure": 0.4,
            "size": 7,
            "targets": [{
                "state": w["ore"],
                "target": {"predicate_type": "minecraft:block_match", "block": "nerospace:" + w["crust"]},
            }],
        }
    return {
        "type": "minecraft:ore",
        "config": {
            "discard_chance_on_air_exposure": 0.4,
            "size": 7,
            "targets": [{
                "state": {"Name": w["ore"]},
                "target": {"predicate_type": "minecraft:block_match", "block": "nerospace:" + w["crust"]},
            }],
        },
    }


def placed_ore(w) -> dict:
    return {
        "feature": "nerospace:" + w["id"] + "_ore",
        "placement": [
            {"type": "minecraft:count", "count": 12},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {
                "type": "minecraft:uniform",
                "min_inclusive": {"absolute": -48},
                "max_inclusive": {"absolute": 80},
            }},
            {"type": "minecraft:biome"},
        ],
    }


def java_planet(w) -> str:
    cls = w["name"].replace(" ", "")
    rules = ".terraform(TreeStyle.SPRUCE, null)" if w["temp"] == "FRIGID" else ".terraform(TreeStyle.OAK_BIRCH, null)"
    return f'''package za.co.neroland.nerospace.world.planet.{w["id"]};

import java.util.Optional;

import za.co.neroland.nerospace.api.Hazard;
import za.co.neroland.nerospace.api.PlanetArchetype;
import za.co.neroland.nerospace.api.PlanetTraits;
import za.co.neroland.nerospace.api.TemperatureBand;
import za.co.neroland.nerospace.world.planet.DaylightCurve;
import za.co.neroland.nerospace.world.planet.PlanetDefinition;
import za.co.neroland.nerospace.world.planet.TreeStyle;
import za.co.neroland.nerospace.world.planet.WeatherEvent;
import za.co.neroland.nerospace.world.planet.WeatherParams;

/**
 * {w["name"]} ({{@code nerospace:{w["id"]}}}). {w["blurb"]} Rocket tier {w["tier"]}. Gear: {w["gear"]}.
 */
public final class {cls}Planet extends PlanetDefinition {{

    public static final double PEAK = {w["peak"]};
    public static final double FLOOR = {w["floor"]};
    public static final double PLANET_SOLAR = {w["solar"]};
    public static final WeatherParams WEATHER = new WeatherParams(WeatherEvent.{w["weather"]}, {w["interval"]}L,
            {w["dmin"]}, {w["dmax"]});

    public static final {cls}Planet INSTANCE = new {cls}Planet();

    private {cls}Planet() {{
        super(new Spec(new PlanetTraits(planet("{w["id"]}"), {w["gravity"]}, true, Hazard.{w["hazard"]},
                PlanetArchetype.{w["archetype"]}, TemperatureBand.{w["temp"]}, {w["rad"]}, {w["day"]}L, id("{w["id"]}"),
                Optional.of(biome("terraformed_{w["id"]}_living")), Optional.empty(), id("{w["colony"]}")),
                "{w["id"]}", "{w["name"]}")
                .unlockTier({w["tier"]})
                .salt({w["salt"]})
                .daylight({cls}Planet::daylightAt, PLANET_SOLAR)
                .weather(WEATHER)
                .mining({w["mine_speed"]}, {w["mine_tier"]})
                {rules});
    }}

    static double daylightAt(double phase) {{
        return DaylightCurve.clamp01(Math.max(FLOOR, DaylightCurve.base(phase, 0.06, PEAK)));
    }}
}}
'''


def java_terraform(w) -> str:
    cls = w["name"].replace(" ", "")
    rules = "List.of(Rule.NO_ATMOSPHERE)" if w["no_atmo"] else "List.of()"
    return f'''package za.co.neroland.nerospace.world.planet.{w["id"]};

import static za.co.neroland.nerospace.world.planet.TerraformTable.biome;
import static za.co.neroland.nerospace.world.planet.TerraformTable.core;
import static za.co.neroland.nerospace.world.planet.TerraformTable.mc;
import static za.co.neroland.nerospace.world.planet.TerraformTable.ns;
import static za.co.neroland.nerospace.world.planet.TerraformTable.w;

import java.util.List;
import java.util.Optional;

import za.co.neroland.nerospace.world.planet.TerraformTable;
import za.co.neroland.nerospace.world.planet.TerraformTable.Rule;

/** {w["name"]} terraform table. The crust blocks convert; hydration is water. The ore is Neroland Core's. */
public final class {cls}Terraform {{

    public static final TerraformTable TABLE = new TerraformTable("{w["id"]}",
            biome("terraformed_{w["id"]}_rooted"), biome("terraformed_{w["id"]}_hydrated"),
            biome("terraformed_{w["id"]}_living"),
            mc("coarse_dirt"), mc("dirt"),
            List.of(ns("{w["crust"]}"), ns("{w["surface"]}"), ns("{w["accent"]}")),
            Optional.empty(),
            mc("water"),
            List.of(w(mc("dead_bush"), 70), w(mc("short_dry_grass"), 30)),
            List.of(),
            List.of(ns("{FAUNA[w["id"]]}")),
            List.of(core("{core_path(w)}")),
            Optional.empty(), 0.05,
            mc("white_ash"),
            {rules});

    private {cls}Terraform() {{
    }}
}}
'''


def java_content(rows) -> str:
    fields = []
    items = []
    creative = []
    for w in rows:
        for block, color, sound, strength in (
            (w["crust"], w["map_color"], w["sound"], "1.8F, 6.0F"),
            (w["surface"], w["map_color"], "STONE" if w["sound"] == "BASALT" else w["sound"], "0.6F"),
            (w["accent"], w["map_color"], w["sound"], "1.5F, 6.0F"),
            (w["bricks"], w["map_color"], "STONE", "1.6F, 6.0F"),
        ):
            const = block.upper()
            if "," in strength:
                props = (f'p -> p.mapColor(MapColor.{color}).strength({strength}).requiresCorrectToolForDrops()'
                         f'.sound(SoundType.{sound})')
            else:
                props = (f'p -> p.mapColor(MapColor.{color}).strength({strength}).requiresCorrectToolForDrops()'
                         f'.sound(SoundType.{sound})')
            field = f'public static final RegistryEntry<Block> {const} = block("{block}", Block::new, {props});'
            # Minecraft 26.4 moved the vanilla sound sets to BlockSoundSets.
            fields.append(
                "    //? if >=26.4 {\n"
                f'    {field.replace("SoundType.", "BlockSoundSets.")}\n'
                "    //?} else {\n"
                f"    /*{field}\n"
                "    *///?}")
            items.append(
                f'    public static final RegistryEntry<BlockItem> {const}_ITEM = blockItem("{block}", {const});')
            creative.append(const + "_ITEM")
        cname = w["id"].upper() + "_COMPASS"
        items.append(
            f'    public static final RegistryEntry<Item> {cname} = ModItems.ITEMS.register("{w["id"]}_compass",\n'
            f'            key -> new DestinationCompassItem(new Item.Properties().stacksTo(1).setId(key), '
            f'ModDimensions.{w["id"].upper()}_LEVEL));')
    items.append(
        '    public static final RegistryEntry<Item> ACID_LINING = ModItems.ITEMS.register("acid_lining",\n'
        '            key -> new SuitModuleItem(new Item.Properties().setId(key), SuitIds.ACID_LINING));')
    items.append(
        '    public static final RegistryEntry<Item> PRESSURE_LINING = ModItems.ITEMS.register("pressure_lining",\n'
        '            key -> new SuitModuleItem(new Item.Properties().setId(key), SuitIds.PRESSURE_LINING));')
    compass_join = ", ".join(w["id"].upper() + "_COMPASS.get()" for w in rows)
    creative_join = ", ".join(creative)
    body_fields = "\n".join(fields)
    body_items = "\n".join(items)
    return f'''package za.co.neroland.nerospace.world.planet.solar;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {{
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?}} else {{
/*import net.minecraft.world.level.block.SoundType;
*///?}}
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import za.co.neroland.nerospace.item.DestinationCompassItem;
import za.co.neroland.nerospace.registry.ModBlocks;
import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.registry.ModItems;
import za.co.neroland.nerospace.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerospace.suit.SuitIds;
import za.co.neroland.nerospace.suit.SuitModuleItem;

/**
 * Crust blocks, bricks and compasses for the solar-system worlds. Appended after Titan so earlier raw ids stay put.
 * Each world's ore is Neroland Core's (1.29.0+) and is only named by id, like Titan's clathrate ore.
 */
public final class SolarContent {{

{body_fields}

{body_items}

    private SolarContent() {{
    }}

    private static <B extends Block> RegistryEntry<B> block(String name,
            Function<BlockBehaviour.Properties, B> factory, UnaryOperator<BlockBehaviour.Properties> props) {{
        return ModBlocks.BLOCKS.register(name, (ResourceKey<Block> key) ->
                factory.apply(props.apply(BlockBehaviour.Properties.of().setId(key))));
    }}

    private static RegistryEntry<BlockItem> blockItem(String name, RegistryEntry<? extends Block> block) {{
        return ModItems.ITEMS.register(name, key -> new BlockItem(block.get(), new Item.Properties().setId(key)));
    }}

    public static void init() {{
    }}

    public static List<Supplier<? extends ItemLike>> creativeContents() {{
        return List.of({creative_join});
    }}

    /** The nine destination compasses (the gallery shelves them with the creative-only items). */
    public static List<Item> compasses() {{
        return List.of({compass_join});
    }}
}}
'''


# Textures (block, compass, lining, sky disc and planet icon PNGs) are painted by tools/gen_solar_art.py.


def append_lang(keys: dict) -> None:
    path = ASSETS / "lang" / "en_us.json"
    text = path.read_text(encoding="utf-8")
    current = json.loads(text)
    # Keys this script owns keep their place but take the generated text when it has changed.
    out = []
    for line in text.split("\n"):
        stripped_line = line.strip()
        if stripped_line.startswith('"') and '": ' in stripped_line:
            key = json.loads(stripped_line.split('": ', 1)[0] + '"')
            if key in keys and current.get(key) != keys[key]:
                comma = "," if stripped_line.endswith(",") else ""
                line = "  " + json.dumps(key, ensure_ascii=False) + ": " + json.dumps(keys[key], ensure_ascii=False) + comma
        out.append(line)
    text = "\n".join(out)
    path.write_text(text, encoding="utf-8")
    missing = {k: v for k, v in keys.items() if json.dumps(k) not in text}
    if not missing:
        return
    stripped = text.rstrip()
    if not stripped.endswith("}"):
        raise SystemExit("en_us.json has no closing brace")
    body = stripped[:-1].rstrip()
    if not body.endswith(","):
        body += ","
    lines = ["  " + json.dumps(k, ensure_ascii=False) + ": " + json.dumps(v, ensure_ascii=False)
             for k, v in missing.items()]
    path.write_text(body + "\n" + ",\n".join(lines) + "\n}\n", encoding="utf-8")


def append_values(path: Path, values: list) -> None:
    data = json.loads(path.read_text(encoding="utf-8"))
    have = {v["id"] if isinstance(v, dict) else v for v in data["values"]}
    for v in values:
        if v not in have:
            data["values"].append(v)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def quest(w, kind, icon, prereq, objective, rewards) -> dict:
    q = {
        "title": f"quest.nerospace.worlds_apart.{w['id']}_{kind}.title",
        "description": f"quest.nerospace.worlds_apart.{w['id']}_{kind}.desc",
        "icon": icon,
        "objectives": [objective],
        "rewards": rewards,
        "scope": "player",
    }
    if prereq:
        q["prerequisites"] = [prereq]
    return q


def generate() -> None:
    rows = worlds()
    titan_dim = (RES / "data/nerospace/dimension/titan.json").read_text(encoding="utf-8")
    for tree_name, root in (("resources", RES), ("resources-26.3", RES263)):
        src_den = root / "data/nerospace/worldgen/density_function/titan"
        src_noise = root / "data/nerospace/worldgen/noise/titan"
        src_settings = root / "data/nerospace/worldgen/noise_settings/titan.json"
        if not src_settings.exists():
            continue
        for w in rows:
            copy_tree(src_den, root / "data/nerospace/worldgen/density_function" / w["id"], w)
            copy_tree(src_noise, root / "data/nerospace/worldgen/noise" / w["id"], w)
            settings = sea_fluid(rewrite(src_settings.read_text(encoding="utf-8"), w), w)
            write(root / "data/nerospace/worldgen/noise_settings" / f"{w['id']}.json", settings)
            if tree_name == "resources":
                write(root / "data/nerospace/dimension" / f"{w['id']}.json", rewrite(titan_dim, w))
                write(root / "data/nerospace/dimension_type" / f"{w['id']}.json", dim_type(w))
                write(root / "data/nerospace/worldgen/configured_feature" / f"{w['id']}_ore.json",
                      json.dumps(ore_feature(w, False), indent=2) + "\n")
            else:
                write(root / "data/nerospace/worldgen/feature" / f"{w['id']}_ore.json",
                      json.dumps(ore_feature(w, True), indent=2) + "\n")
            write(root / "data/nerospace/worldgen/placed_feature" / f"{w['id']}_ore_placed.json",
                  json.dumps(placed_ore(w), indent=2) + "\n")

    # Biomes, once, then a 26.3 copy without spawners.
    for w in rows:
        ore = ["nerospace:" + w["id"] + "_ore_placed"]
        specs = [
            ("lowlands", 0.05, 0.0, w["fog"], w["horizon"], w["fog"], ore),
            ("highlands", 0.9, 0.0, w["horizon"], w["zenith"], w["fog"], ore),
            ("plains", 0.4, 0.0, w["night_h"], w["horizon"], w["night_h"], ore),
            ("rifts", 1.6 if w["hazard"] == "HEAT" else -0.2, 0.0, w["fog"], w["horizon"], w["fog"], ore),
        ]
        for suffix, temp, down, fog, grass, water, feats in specs:
            b = biome(w, suffix, temp, down, fog, grass, water, feats)
            write(RES / "data/nerospace/worldgen/biome" / f"{w['id']}_{suffix}.json",
                  json.dumps(b, indent=2) + "\n")
            write(RES263 / "data/nerospace/worldgen/biome" / f"{w['id']}_{suffix}.json",
                  biome263(b, f"nerospace:{w['id']}_{suffix}"))
        for stage, temp, grass in (
            ("rooted", 0.5, "#6a8f4e"),
            ("hydrated", 0.6, "#7aa85a"),
            ("living", 0.7, "#8fbf6a"),
        ):
            b = biome(w, stage, temp, 0.4, "#88a070", grass, "#3a6a88", [])
            b["carvers"] = []
            if stage == "living":
                b["spawners"]["creature"] = [{"type": "nerospace:" + FAUNA[w["id"]], "maxCount": 2,
                                              "minCount": 1, "weight": 6}]
            write(RES / "data/nerospace/worldgen/biome" / f"terraformed_{w['id']}_{stage}.json",
                  json.dumps(b, indent=2) + "\n")
            write(RES263 / "data/nerospace/worldgen/biome" / f"terraformed_{w['id']}_{stage}.json",
                  biome263(b, f"nerospace:terraformed_{w['id']}_{stage}"))

        write(ASSETS / "sky" / f"{w['id']}.json", sky_json(w))
        write(JAVA / "world/planet" / w["id"] / f"{w['name']}Planet.java", java_planet(w))
        write(JAVA / "world/planet" / w["id"] / f"{w['name']}Terraform.java", java_terraform(w))

        for block in (w["crust"], w["surface"], w["accent"], w["bricks"]):
            write(ASSETS / "models/block" / f"{block}.json", json.dumps(cube(block), indent=2) + "\n")
            write(ASSETS / "blockstates" / f"{block}.json", json.dumps(blockstate(block), indent=2) + "\n")
            write(ASSETS / "models/item" / f"{block}.json", json.dumps(item_model_block(block), indent=2) + "\n")
            write(ASSETS / "items" / f"{block}.json", json.dumps(item_def("block/" + block), indent=2) + "\n")
            write(RES / "data/nerospace/loot_table/blocks" / f"{block}.json",
                  json.dumps(loot(block, False), indent=2) + "\n")
            write(RES263 / "data/nerospace/loot_table/blocks" / f"{block}.json",
                  json.dumps(loot(block, True), indent=2) + "\n")
        write(ASSETS / "models/item" / f"{w['id']}_compass.json",
              json.dumps(item_model_flat(w["id"] + "_compass"), indent=2) + "\n")
        write(ASSETS / "items" / f"{w['id']}_compass.json",
              json.dumps(item_def("item/" + w["id"] + "_compass"), indent=2) + "\n")
        write(RES / "data/nerospace/recipe" / f"{w['bricks']}.json",
              json.dumps(recipe_bricks(w), indent=2) + "\n")
        write(RES / "data/nerospace/advancement/recipes/building" / f"{w['bricks']}.json",
              json.dumps(recipe_unlock(w["bricks"], "nerospace:" + w["crust"]), indent=2) + "\n")

        # Arrive + star-guide advancements.
        arrive = {
            "parent": "nerospace:station",
            "criteria": {"reached": {"conditions": {"to": "nerospace:" + w["id"]},
                                     "trigger": "minecraft:changed_dimension"}},
            "requirements": [["reached"]],
            "sends_telemetry_event": False,
        }
        write(RES / "data/nerospace/advancement" / f"{w['id']}.json", json.dumps(arrive, indent=2) + "\n")
        ore_adv = {
            "parent": "nerospace:" + w["id"],
            # Core's raw drop, or the ore block itself when mined with Silk Touch.
            "criteria": {"has_item": {"conditions": {"items": [{"items": [raw_item(w), w["ore"]]}]},
                                       "trigger": "minecraft:inventory_changed"}},
            "requirements": [["has_item"]],
            "sends_telemetry_event": False,
        }
        write(RES / "data/nerospace/advancement/worlds" / w["id"] / "ore.json",
              json.dumps(ore_adv, indent=2) + "\n")
        block_old = {
            "parent": "nerospace:" + w["id"],
            "criteria": {"placed": {"conditions": {"location": [{
                "block": "nerospace:" + w["bricks"],
                "condition": "minecraft:block_state_property"}]},
                "trigger": "minecraft:placed_block"}},
            "requirements": [["placed"]],
            "sends_telemetry_event": False,
        }
        block_new = {
            "parent": "nerospace:" + w["id"],
            "criteria": {"placed": {"conditions": {"location": {
                "type": "minecraft:match_block", "blocks": "nerospace:" + w["bricks"]}},
                "trigger": "minecraft:placed_block"}},
            "requirements": [["placed"]],
            "sends_telemetry_event": False,
        }
        write(RES / "data/nerospace/advancement/worlds" / w["id"] / "block.json",
              json.dumps(block_old, indent=2) + "\n")
        write(RES263 / "data/nerospace/advancement/worlds" / w["id"] / "block.json",
              json.dumps(block_new, indent=2) + "\n")
        impossible = {
            "parent": "nerospace:" + w["id"],
            "criteria": {"granted": {"trigger": "minecraft:impossible"}},
            "requirements": [["granted"]],
            "sends_telemetry_event": False,
        }
        for step in ("weather", "terraform"):
            write(RES / "data/nerospace/advancement/worlds" / w["id"] / f"{step}.json",
                  json.dumps(impossible, indent=2) + "\n")
            write(RES / "data/nerospace/neroland_gates/worlds" / w["id"] / f"{step}.json",
                  json.dumps({"scope": "player", "title": w["name"] + ": " + step.title()}, indent=2) + "\n")

        # Quests (data-only NeroQuests; ignored when that mod is absent).
        land = quest(w, "landfall", "nerospace:" + w["surface"], None,
                     {"type": "neroquests:reach_dimension", "dimension": "nerospace:" + w["id"]},
                     [{"type": "neroquests:xp", "amount": 150},
                      {"type": "neroquests:mod_hook", "gate": "nerospace:hook/worlds_briefing"}])
        pros = quest(w, "prospector", raw_item(w),
                     "nerospace:worlds_apart/" + w["id"] + "_landfall",
                     {"type": "neroquests:collect_item", "item": raw_item(w), "count": 8},
                     [{"type": "neroquests:xp", "amount": 250}])
        wea = quest(w, "weathered", "nerospace:" + w["surface"],
                    "nerospace:worlds_apart/" + w["id"] + "_landfall",
                    {"type": "neroquests:gate_open", "gate": "nerospace:worlds/" + w["id"] + "/weather"},
                    [{"type": "neroquests:xp", "amount": 250}, {"type": "neroquests:currency", "amount": 100}])
        root = quest(w, "rooted", "nerospace:terraformer",
                     "nerospace:worlds_apart/" + w["id"] + "_prospector",
                     {"type": "neroquests:gate_open", "gate": "nerospace:worlds/" + w["id"] + "/terraform"},
                     [{"type": "neroquests:xp", "amount": 400}, {"type": "neroquests:currency", "amount": 200}])
        qdir = RES / "data/nerospace/neroquests/quests/worlds_apart"
        for kind, obj in (("landfall", land), ("prospector", pros), ("weathered", wea), ("rooted", root)):
            write(qdir / f"{w['id']}_{kind}.json", json.dumps(obj, indent=2) + "\n")

        # Textures: tools/gen_solar_art.py.

    write(JAVA / "world/planet/solar/SolarContent.java", java_content(rows))
    write(ASSETS / "models/item/acid_lining.json", json.dumps(item_model_flat("acid_lining"), indent=2) + "\n")
    write(ASSETS / "models/item/pressure_lining.json", json.dumps(item_model_flat("pressure_lining"), indent=2) + "\n")
    for lining in ("acid_lining", "pressure_lining"):
        write(ASSETS / "items" / f"{lining}.json", json.dumps(item_def("item/" + lining), indent=2) + "\n")

    acid_recipe = {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "key": {"C": "#c:gems/cindrite", "N": "nerospace:nerosteel_ingot"},
        "pattern": ["CNC", "NCN", "CNC"],
        "result": {"id": "nerospace:acid_lining"},
    }
    pressure_recipe = {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "key": {"M": "nerospace:meteor_core", "N": "nerospace:nerosteel_ingot"},
        "pattern": ["NMN", "MNM", "NMN"],
        "result": {"id": "nerospace:pressure_lining"},
    }
    write(RES / "data/nerospace/recipe/acid_lining.json", json.dumps(acid_recipe, indent=2) + "\n")
    write(RES / "data/nerospace/recipe/pressure_lining.json", json.dumps(pressure_recipe, indent=2) + "\n")
    write(RES / "data/nerospace/advancement/recipes/equipment/acid_lining.json",
          json.dumps(recipe_unlock("acid_lining", "nerospace:nerosteel_ingot"), indent=2) + "\n")
    write(RES / "data/nerospace/advancement/recipes/equipment/pressure_lining.json",
          json.dumps(recipe_unlock("pressure_lining", ["nerospace:meteor_core", "nerospace:nerosteel_ingot"]), indent=2) + "\n")

    # Chapter layout: append quests under Titan (y = 7).
    chapter_path = RES / "data/nerospace/neroquests/chapters/worlds_apart.json"
    chapter = json.loads(chapter_path.read_text(encoding="utf-8"))
    have = {e["quest"] for e in chapter["quests"]}
    y = 8
    for w in rows:
        for x, kind in enumerate(("landfall", "prospector", "weathered", "rooted")):
            qid = f"nerospace:worlds_apart/{w['id']}_{kind}"
            if qid not in have:
                chapter["quests"].append({"quest": qid, "x": x, "y": y})
        y += 1
    chapter_path.write_text(json.dumps(chapter, indent=2) + "\n", encoding="utf-8")

    blocks = []
    for w in rows:
        # Nerospace's own blocks only: the ores are Neroland Core's, and Core tags them (c:ores, mineable, ...).
        blocks.extend("nerospace:" + b for b in (w["crust"], w["surface"], w["accent"], w["bricks"]))
    append_values(RES / "data/minecraft/tags/block/mineable/pickaxe.json", blocks)
    append_values(RES / "data/minecraft/tags/block/needs_stone_tool.json", blocks)
    # Carvers (caves, canyons) only cut the overworld replaceables; Titan's crust is listed there too.
    append_values(RES / "data/minecraft/tags/block/overworld_carver_replaceables.json",
                  [b for w in rows for b in ("nerospace:" + w["crust"], "nerospace:" + w["surface"],
                                             "nerospace:" + w["accent"])])
    motion = RES263 / "data/minecraft/tags/block/blocks_motion_no_leaves.json"
    if motion.exists():
        append_values(motion, blocks)
    ices = ["nerospace:" + w["crust"] for w in rows if w["crust"].endswith("_ice")]
    append_values(RES / "data/nerospace/tags/block/planet_ices.json", ices)
    append_values(RES / "data/nerospace/tags/item/planet_ices.json", ices)
    append_values(RES / "data/neroland/tags/item/highlight/tools.json",
                  ["nerospace:" + w["id"] + "_compass" for w in rows])

    heat, cold, rad = [], [], []
    for w in rows:
        ids = [f"nerospace:{w['id']}_{s}" for s in ("lowlands", "highlands", "plains", "rifts")]
        if w["hazard"] == "HEAT":
            heat.extend(ids)
        if w["temp"] == "FRIGID" or w["hazard"] == "COLD" and w["id"] != "callisto":
            if w["id"] != "callisto":
                cold.extend(ids)
        if w["rad"] >= 2 or w["hazard"] == "RADIATION":
            rad.extend(ids)
    # callisto stays off the cold tag so its cold is the mild kind a Tier 2 suit stops
    cold = [c for c in cold if not c.startswith("nerospace:callisto")]
    append_values(RES / "data/nerospace/tags/worldgen/biome/hazard/heat.json", heat)
    append_values(RES / "data/nerospace/tags/worldgen/biome/hazard/cold.json", cold)
    append_values(RES / "data/nerospace/tags/worldgen/biome/hazard/radiation.json", rad)

    lang = {}
    weather_names = {
        "SOLAR_SCORCH": "Solar scorch",
        "ACID_RAIN": "Acid rain",
        "BAND_STORM": "Band storm",
        "RING_SNOW": "Ring snow",
        "ICE_SQUALL": "Ice squall",
        "DARK_STORM": "Dark storm",
        "NITROGEN_SNOW": "Nitrogen snow",
        "RAD_BELT": "Radiation belt",
        "CRATER_DUST": "Crater dust",
    }
    for ev, label in weather_names.items():
        lang["hud.nerospace.weather." + ev.lower()] = label
        lang["weather.nerospace." + ev.lower()] = label
    for w in rows:
        lang[f"destination.nerospace.{w['id']}"] = w["name"]
        lang[f"destination.nerospace.{w['id']}.short"] = w["name"][:4]
        lang[f"block.nerospace.{w['crust']}"] = w["name"] + " Crust"
        lang[f"item.nerospace.{w['crust']}"] = w["name"] + " Crust"
        lang[f"block.nerospace.{w['surface']}"] = w["name"] + " Surface"
        lang[f"item.nerospace.{w['surface']}"] = w["name"] + " Surface"
        lang[f"block.nerospace.{w['accent']}"] = w["name"] + " Stone"
        lang[f"item.nerospace.{w['accent']}"] = w["name"] + " Stone"
        lang[f"block.nerospace.{w['bricks']}"] = w["name"] + " Bricks"
        lang[f"item.nerospace.{w['bricks']}"] = w["name"] + " Bricks"
        lang[f"item.nerospace.{w['id']}_compass"] = w["name"] + " Compass"
        for suffix, label in (("lowlands", "Lowlands"), ("highlands", "Highlands"),
                              ("plains", "Plains"), ("rifts", "Rifts"),
                              ("rooted", "Rooted"), ("hydrated", "Hydrated"), ("living", "Living")):
            prefix = "terraformed_" if suffix in ("rooted", "hydrated", "living") else ""
            lang[f"biome.nerospace.{prefix}{w['id']}_{suffix}"] = w["name"] + " " + label
        for n, text in (("1", "The crust takes a first root."), ("2", "Water opens in the crust."),
                        ("3", "A living skin holds."), ("done", "This ground is as alive as it gets.")):
            lang[f"gui.nerospace.terraform_monitor.next.{w['id']}.{n}"] = text
        lang[f"gui.nerospace.star_guide.chapter.worlds_{w['id']}"] = w["name"]
        lang[f"gui.nerospace.star_guide.rail.worlds_{w['id']}"] = w["name"]
        lang[f"gui.nerospace.star_guide.step.worlds_{w['id']}_arrive"] = "Land on " + w["name"]
        lang[f"gui.nerospace.star_guide.step.worlds_{w['id']}_ore"] = "Mine " + mineral_name(w)
        lang[f"gui.nerospace.star_guide.step.worlds_{w['id']}_block"] = "Lay " + w["name"] + " bricks"
        lang[f"gui.nerospace.star_guide.step.worlds_{w['id']}_weather"] = "Weather " + w["name"]
        lang[f"gui.nerospace.star_guide.step.worlds_{w['id']}_terraform"] = "Root " + w["name"]
        lang[f"gui.nerospace.star_guide.step.worlds_{w['id']}_arrive.text"] = (
            "Set foot on " + w["name"] + ". " + w["blurb"])
        lang[f"gui.nerospace.star_guide.step.worlds_{w['id']}_ore.text"] = (
            "Dig into the " + w["name"] + " crust for " + mineral_name(w) + " Ore and carry home Raw "
            + mineral_name(w) + ".")
        lang[f"gui.nerospace.star_guide.step.worlds_{w['id']}_block.text"] = (
            "Build with something only " + w["name"] + " gives you: place " + w["name"] + " Bricks.")
        lang[f"gui.nerospace.star_guide.step.worlds_{w['id']}_weather.text"] = (
            "Stay out under the open sky for two minutes through "
            + w["weather"].replace("_", " ").lower() + " and live.")
        lang[f"gui.nerospace.star_guide.step.worlds_{w['id']}_terraform.text"] = (
            "Stand on ground your Terraformer has settled on " + w["name"] + ".")
        lang[f"advancements.nerospace.{w['id']}.title"] = w["name"]
        lang[f"advancements.nerospace.{w['id']}.description"] = w["blurb"]
        lang[f"quest.nerospace.worlds_apart.{w['id']}_landfall.title"] = w["name"] + " landfall"
        lang[f"quest.nerospace.worlds_apart.{w['id']}_landfall.desc"] = "Set down on " + w["name"] + "."
        lang[f"quest.nerospace.worlds_apart.{w['id']}_prospector.title"] = w["name"] + " prospector"
        lang[f"quest.nerospace.worlds_apart.{w['id']}_prospector.desc"] = (
            "Bring home eight Raw " + mineral_name(w) + " from " + w["name"] + ".")
        lang[f"quest.nerospace.worlds_apart.{w['id']}_weathered.title"] = w["name"] + " weathered"
        lang[f"quest.nerospace.worlds_apart.{w['id']}_weathered.desc"] = "Stand through " + w["name"] + "'s weather."
        lang[f"quest.nerospace.worlds_apart.{w['id']}_rooted.title"] = w["name"] + " rooted"
        lang[f"quest.nerospace.worlds_apart.{w['id']}_rooted.desc"] = "Terraform a patch of " + w["name"] + "."
        lang[f"gui.nerospace.rocket.gear.{w['id']}"] = w["gear"]
        # wiki page
        page = REPO / "wiki" / f"{w['name']}.md"
        page.write_text(wiki_page(w), encoding="utf-8")

    lang["item.nerospace.acid_lining"] = "Acid Lining"
    lang["item.nerospace.acid_lining.tooltip"] = "Lines every Pathfinder piece against Venus acid. Fits with a Thermal Weave."
    lang["item.nerospace.pressure_lining"] = "Pressure Lining"
    lang["item.nerospace.pressure_lining.tooltip"] = "Lines every Pathfinder piece against a gas giant's crush. The Adaptive Weave already carries it."
    lang["gui.nerospace.rocket.map"] = "SOLAR SYSTEM"
    lang["gui.nerospace.rocket.map.moons"] = "Moons"
    lang["gui.nerospace.rocket.gear.need"] = "Needs %s"
    lang["gui.nerospace.rocket.gear.have"] = "Ready: %s"
    lang["gui.nerospace.rocket.gear.tier"] = "Tier %s+ rocket"
    lang["gui.nerospace.rocket.passengers"] = "Passengers aboard"
    lang["entity.nerospace.rocket.passengers_boarded"] = "Living passengers seated: %s"
    lang["entity.nerospace.rocket.passengers_full"] = "No free seat for a passenger"
    lang["entity.nerospace.rocket.passengers_unloaded"] = "Living passengers set down: %s"
    lang["message.nerospace.venus.acid"] = "The acid rain is eating through your suit"
    lang["message.nerospace.crust.pressure"] = "The crust pressure is crushing an unlined suit"
    append_lang(lang)
    print("generated", len(rows), "worlds")


def wiki_page(w) -> str:
    parent = f"Moon of [{w['parent'].title()}]({w['parent'].title()})" if w["parent"] else "Orbits the Sun on its own"
    return f"""# {w['name']}

{w['blurb']}

| | |
| --- | --- |
| Dimension | `nerospace:{w['id']}` |
| Rocket | Tier {w['tier']} |
| Gravity | `{w['gravity']}×` |
| Hazard | {w['hazard'].title()} |
| Suit | {w['gear']} |
| Day | {w['day']} ticks |
| Weather | {w['weather'].replace('_', ' ').title()} |
| Place | {parent} |

The ground is solid. {w['name']}'s stone is `{w['crust']}`, the surface is `{w['surface']}`, and {mineral_name(w)} Ore (`{w['ore']}`, from Neroland Core) generates in the crust and drops Raw {mineral_name(w)}. `{w['bricks']}` craft from four crust blocks. A terraformer can root the ground; {"the air stays unbreathable" if w['no_atmo'] else "a finished patch becomes breathable"}. Living ground is stocked with {FAUNA[w['id']].replace('_', ' ').title()}s.

Pick {w['name']} on the rocket's solar-system map. {"Its parent lists it with the other moons." if w['parent'] else "It is drawn on its own orbit."}

Config: `weather.{w['id']}.enabled` (default on).
"""


if __name__ == "__main__":
    generate()
