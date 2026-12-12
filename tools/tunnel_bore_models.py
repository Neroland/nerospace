#!/usr/bin/env python3
"""
Tunnel Bore models: the housing block models and the item definitions.

This file is the single source for the Tunnel Bore's block geometry. It writes

  * the housing block models  ``models/block/<id>.json`` and ``<id>_active.json``,
  * the item definitions      ``items/<id>.json``, which show the housing (the idle block model).

The bore's working machinery (the gantry on the frame ring and the travelling drill head) is drawn by the block
entity renderer with the quarry's geometry, so no model here carries it. The textures come from ``gen_tunnel_bore``
in ``tools/gen_textures.py`` (run it with ``--tunnel-bore``). Edit the Python, never the generated files.
``--check`` reports drift without writing.

Usage: python3 tools/tunnel_bore_models.py --multiloader [--check]
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from nerospace_target import REPO_ROOT, src_base

ROOT = src_base()
ASSETS = os.path.join(ROOT, "src/main/resources/assets/nerospace")
MODELS = os.path.join(ASSETS, "models/block")
ITEMS = os.path.join(ASSETS, "items")

FACES = ("north", "south", "east", "west", "up", "down")

TIER_IDS = ("tunnel_bore", "tunnel_bore_t2", "tunnel_bore_t3")


def _r(v):
    v = round(v, 4)
    return int(v) if v == int(v) else v


# ------------------------------------------------------------------ housing (block model)
def _pos_uv(face, f, t):
    """Position-mapped UV: every housing face samples its view texture where it sits on the block."""
    x0, y0, z0 = f
    x1, y1, z1 = t
    return {
        "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0],
        "south": [x0, 16 - y1, x1, 16 - y0],
        "west": [z0, 16 - y1, z1, 16 - y0],
        "east": [z1, 16 - y1, z0, 16 - y0],          # mirrored on purpose: u = z on both sides
        "up": [x0, z0, x1, z1],
        "down": [x0, 16 - z1, x1, 16 - z0],
    }[face]


_VIEW = {"north": "#front", "south": "#back", "east": "#side", "west": "#side", "up": "#top", "down": "#bottom"}
_EDGE = {"north": (2, 0), "south": (2, 16), "west": (0, 0), "east": (0, 16), "down": (1, 0), "up": (1, 16)}


def _el(name, f, t, faces=FACES, tex=None):
    out = {"name": name, "from": list(f), "to": list(t), "faces": {}}
    for face in faces:
        entry = {"uv": [_r(v) for v in _pos_uv(face, f, t)], "texture": (tex or {}).get(face, _VIEW[face])}
        axis, edge = _EDGE[face]
        if (t if edge else f)[axis] == edge:
            entry["cullface"] = face
        out["faces"][face] = entry
    return out


def housing_elements():
    dark = {f: "#bottom" for f in ("south", "east", "west", "up", "down")}
    sides = ("north", "south", "east", "west")
    return [
        _el("skid", (0, 0, 0), (16, 3, 16)),
        _el("cap", (0, 13, 0), (16, 16, 16)),
        _el("hull", (1, 3, 2), (15, 13, 15), sides),
        _el("post_front_west", (0, 3, 0), (2, 13, 2), sides),
        _el("post_front_east", (14, 3, 0), (16, 13, 2), sides),
        _el("post_back_west", (0, 3, 14), (2, 13, 16), sides),
        _el("post_back_east", (14, 3, 14), (16, 13, 16), sides),
        _el("belt_west", (0, 7, 2), (1, 9, 14), ("west", "up", "down")),
        _el("belt_east", (15, 7, 2), (16, 9, 14), ("east", "up", "down")),
        # bearing collar: four bars round a 6x6 shaft hole (x, y 5..11), 2 px proud of the hull
        _el("collar_top", (3, 11, 0), (13, 13, 2), ("north", "down", "east", "west"), dark),
        _el("collar_bottom", (3, 3, 0), (13, 5, 2), ("north", "up", "east", "west"), dark),
        _el("collar_west", (3, 5, 0), (5, 11, 2), ("north", "east", "west"), dark),
        _el("collar_east", (11, 5, 0), (13, 11, 2), ("north", "east", "west"), dark),
    ]


def housing_textures(tid, active):
    p = "nerospace:block/" + tid
    return {
        "front": p + ("_front_active" if active else "_front"),
        "side": p + ("_side_active" if active else "_side"),
        "top": p + "_top",
        "bottom": p + "_bottom",
        "back": p + "_back",
        "particle": p + "_side",
    }


def _strip_names(elements):
    return [{k: v for k, v in e.items() if k != "name"} for e in elements]


def housing_model(tid, active):
    return {"parent": "minecraft:block/block", "textures": housing_textures(tid, active),
            "elements": _strip_names(housing_elements())}


# ------------------------------------------------------------------ main
def _dump(obj):
    return json.dumps(obj, indent=2) + "\n"


def outputs():
    out = {}
    for tid in TIER_IDS:
        out[os.path.join(MODELS, tid + ".json")] = _dump(housing_model(tid, False))
        out[os.path.join(MODELS, tid + "_active.json")] = _dump(housing_model(tid, True))
        out[os.path.join(ITEMS, tid + ".json")] = _dump(
            {"model": {"type": "minecraft:model", "model": "nerospace:block/%s" % tid}})
    return out


def main():
    check = "--check" in sys.argv
    drift = 0
    for path, text in outputs().items():
        old = None
        if os.path.exists(path):
            with open(path, encoding="utf-8") as fh:
                old = fh.read()
        rel = os.path.relpath(path, REPO_ROOT)
        if old == text:
            continue
        if check:
            print("drift", rel)
            drift += 1
        else:
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w", encoding="utf-8", newline="\n") as fh:
                fh.write(text)
            print("wrote", rel)
    if check and drift:
        sys.exit(1)
    print("tunnel_bore_models: %s" % ("up to date" if not drift else "done"))


if __name__ == "__main__":
    main()
