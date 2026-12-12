#!/usr/bin/env python3
"""
Tunnel Bore models: the housing block models, the item models and the drill head spec.

This file is the single source for the Tunnel Bore's geometry. It writes

  * the housing block models  ``models/block/<id>.json`` and ``<id>_active.json`` (static, no drill:
    the drill head is drawn by the block entity renderer),
  * the item models           ``models/block/<id>_item.json`` (housing + a still drill head) and points
    ``items/<id>.json`` at them,
  * the drill head spec       ``docs/design/tunnel-bore-drill.md`` and ``.json`` (what the renderer draws),
  * the Blockbench sources    ``art/blockbench/block/<id>_drill.bbmodel`` (viewing surface, one-way).

The textures come from ``gen_tunnel_bore`` in ``tools/gen_textures.py`` (run it with ``--tunnel-bore``).
Edit the Python, never the generated files. ``--check`` reports drift without writing.

Usage: python3 tools/tunnel_bore_models.py --multiloader [--check]
"""
import base64
import json
import math
import os
import sys
import uuid

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from nerospace_target import REPO_ROOT, src_base

ROOT = src_base()
ASSETS = os.path.join(ROOT, "src/main/resources/assets/nerospace")
MODELS = os.path.join(ASSETS, "models/block")
ITEMS = os.path.join(ASSETS, "items")
TEXTURES = os.path.join(ASSETS, "textures/block")
BB_DIR = os.path.join(REPO_ROOT, "art/blockbench/block")
DOC_DIR = os.path.join(REPO_ROOT, "docs/design")

FACES = ("north", "south", "east", "west", "up", "down")

# ------------------------------------------------------------------ drill sheet layout
# Mirrors the BORE_TILE_* constants in tools/gen_textures.py; change both together.
SHEET_W, SHEET_H = 64, 32          # left 32x32 = master tiles; right 32x32 = their transpose
TILE_FACE = (0, 0, 16, 16)
TILE_BACK = (16, 0, 16, 16)
TILE_SIDE = (0, 16, 16, 4)
TILE_SHAFT = (0, 20, 16, 4)
TILE_TOOTH = (16, 16, 4, 8)
TILE_TIP = (24, 16, 4, 4)
HOT_SHIFT = 4                      # hot (active) copy of TOOTH and TIP: u + 4

# material -> (front tile, side tile, back tile, centred crop on front/back?, has a hot copy?)
MATERIALS = {
    "cutter": (TILE_FACE, TILE_SIDE, TILE_BACK, True, False),
    "shaft": (TILE_SHAFT, TILE_SHAFT, TILE_SHAFT, False, False),
    "tooth": (TILE_TIP, TILE_TOOTH, TILE_BACK, False, True),
    "nose": (TILE_TIP, TILE_TIP, TILE_TIP, False, True),
}

# ------------------------------------------------------------------ tiers
# Spin: degrees per tick at full speed, ticks to spin up, ticks to coast down.
SPIN_DEG_PER_TICK = 18.0
SPIN_UP_TICKS = 10
SPIN_DOWN_TICKS = 30

AXIS = (8.0, 8.0)                  # the spin axis: the Z line through x = 8, y = 8


def _stage(name, side, z0, z1, rz):
    h = side / 2.0
    return {"name": name, "material": "cutter", "from": [8 - h, 8 - h, z0], "to": [8 + h, 8 + h, z1], "rz": rz}


def _teeth(row, r0, r1, width, z0, z1, rz):
    """Four teeth, one on each side of the axis (+x, +y, -x, -y), then turned by rz."""
    w = width / 2.0
    boxes = [
        ("e", [8 + r0, 8 - w, z0], [8 + r1, 8 + w, z1]),
        ("n", [8 - w, 8 + r0, z0], [8 + w, 8 + r1, z1]),
        ("w", [8 - r1, 8 - w, z0], [8 - r0, 8 + w, z1]),
        ("s", [8 - w, 8 - r1, z0], [8 + w, 8 - r0, z1]),
    ]
    return [{"name": "tooth_%s_%s" % (row, k), "material": "tooth", "from": f, "to": t, "rz": rz}
            for (k, f, t) in boxes]


def _shaft():
    return {"name": "shaft", "material": "shaft", "from": [6, 6, -1], "to": [10, 10, 2], "rz": 0}


def _nose(z0, z1, rz):
    return {"name": "nose", "material": "nose", "from": [7, 7, z0], "to": [9, 9, z1], "rz": rz}


TIERS = [
    {
        "id": "tunnel_bore", "label": "Mk I", "tunnel": 3,
        "cubes": [
            _shaft(),
            _stage("stage_a", 8, -3, -1, 0),
            _stage("stage_b", 6, -5, -3, 45),
            _stage("stage_c", 4, -7, -5, 0),
            _nose(-8.5, -7, 45),
        ] + _teeth("a", 4, 6, 2, -3.5, -1.5, 45),
    },
    {
        "id": "tunnel_bore_t2", "label": "Mk II", "tunnel": 5,
        "cubes": [
            _shaft(),
            _stage("stage_a", 10, -4, -1, 0),
            _stage("stage_b", 8, -6, -4, 45),
            _stage("stage_c", 6, -8, -6, 0),
            _stage("stage_d", 4, -10, -8, 45),
            _nose(-11.5, -10, 0),
        ] + _teeth("a", 5.5, 7.5, 3, -4.5, -1.5, 45) + _teeth("b", 4, 6, 2, -6.5, -4.5, 0),
    },
    {
        "id": "tunnel_bore_t3", "label": "Mk III", "tunnel": 7,
        "cubes": [
            _shaft(),
            _stage("stage_a", 12, -4, -1, 0),
            _stage("stage_b", 10, -7, -4, 45),
            _stage("stage_c", 8, -9, -7, 0),
            _stage("stage_d", 6, -11, -9, 45),
            _stage("stage_e", 4, -13, -11, 0),
            _nose(-15, -13, 45),
        ] + _teeth("a", 6.5, 9.0, 3, -4.5, -1.5, 45) + _teeth("b", 5.5, 7.5, 3, -7.5, -4.5, 0)
          + _teeth("c", 4, 6, 2, -9.5, -7.5, 45),
    },
]


# ------------------------------------------------------------------ drill UVs
def _tile(material, which, hot):
    front, side, back, _centred, has_hot = MATERIALS[material]
    t = {"front": front, "side": side, "back": back}[which]
    if hot and has_hot and t in (TILE_TOOTH, TILE_TIP):
        return (t[0] + HOT_SHIFT, t[1], t[2], t[3])
    return t


def drill_face_quads(cube, hot=False):
    """The six faces of a drill cube as the renderer draws them: for each face four vertices (px, block
    space, before the cube's own rz and the spin) and four UVs (px on the 64x32 sheet, master half).
    Vertex order is vanilla's, counter-clockwise seen from outside."""
    x0, y0, z0 = cube["from"]
    x1, y1, z1 = cube["to"]
    w, h, d = x1 - x0, y1 - y0, z1 - z0
    mat = cube["material"]
    centred = MATERIALS[mat][3]
    out = {}
    for which, face in (("front", "north"), ("back", "south")):
        tu, tv, tw, th = _tile(mat, which, hot)
        a = tu + ((tw - w) / 2.0 if centred else 0.0)
        b = tv + ((th - h) / 2.0 if centred else 0.0)
        if face == "north":
            verts = [(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)]
        else:
            verts = [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)]
        out[face] = (verts, [(a, b), (a, b + h), (a + w, b + h), (a + w, b)])
    su, sv, _sw, _sh = _tile(mat, "side", hot)
    # sides: v runs along z from the front edge (z0 -> sv) to the back; u runs across the face
    out["up"] = ([(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)],
                 [(su, sv), (su, sv + d), (su + w, sv + d), (su + w, sv)])
    out["down"] = ([(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)],
                   [(su, sv + d), (su, sv), (su + w, sv), (su + w, sv + d)])
    out["west"] = ([(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)],
                   [(su + h, sv), (su, sv), (su, sv + d), (su + h, sv + d)])
    out["east"] = ([(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)],
                   [(su + h, sv + d), (su, sv + d), (su, sv), (su + h, sv)])
    return out


def _r(v):
    v = round(v, 4)
    return int(v) if v == int(v) else v


def drill_model_faces(cube):
    """The same faces as block-model JSON (uv in 0..16 units of the 64x32 sheet, no UV rotation: the east
    and west faces read the transposed half of the sheet, master pixel (u, v) -> (32 + v, u))."""
    q = drill_face_quads(cube)
    x0, y0, z0 = cube["from"]
    x1, y1, z1 = cube["to"]
    h, d = y1 - y0, z1 - z0
    su, sv, _sw, _sh = _tile(cube["material"], "side", False)

    def box(face):
        us = [p[0] for p in q[face][1]]
        vs = [p[1] for p in q[face][1]]
        (u1, v1), (u2, v2) = q[face][1][0], q[face][1][2]
        assert {u1, u2} == {min(us), max(us)} and {v1, v2} == {min(vs), max(vs)}
        return [u1, v1, u2, v2]

    uv = {f: box(f) for f in ("north", "south", "up", "down")}
    uv["west"] = [32 + sv, su + h, 32 + sv + d, su]
    uv["east"] = [32 + sv + d, su + h, 32 + sv, su]
    return {f: {"uv": [_r(uv[f][0] * 16.0 / SHEET_W), _r(uv[f][1] * 16.0 / SHEET_H),
                       _r(uv[f][2] * 16.0 / SHEET_W), _r(uv[f][3] * 16.0 / SHEET_H)],
                "texture": "#drill"} for f in FACES}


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


# ------------------------------------------------------------------ item model
def _rot(x, y, deg):
    a = math.radians(deg)
    dx, dy = x - AXIS[0], y - AXIS[1]
    return (AXIS[0] + dx * math.cos(a) - dy * math.sin(a), AXIS[1] + dx * math.sin(a) + dy * math.cos(a))


def drill_elements(tier):
    out = []
    for c in tier["cubes"]:
        e = {"name": c["name"], "from": [_r(v) for v in c["from"]], "to": [_r(v) for v in c["to"]]}
        if c["rz"]:
            e["rotation"] = {"origin": [8, 8, 8], "axis": "z", "angle": c["rz"]}
        e["faces"] = drill_model_faces(c)
        out.append(e)
    return out


def _gui_display(tier):
    """Fit the housing plus drill in the inventory slot: vanilla's block view (30, 225), scaled and
    re-centred on the whole silhouette."""
    pts = []
    for c in tier["cubes"]:
        for x in (c["from"][0], c["to"][0]):
            for y in (c["from"][1], c["to"][1]):
                for z in (c["from"][2], c["to"][2]):
                    rx, ry = _rot(x, y, c["rz"])
                    pts.append((rx, ry, z))
    for x in (0, 16):
        for y in (0, 16):
            for z in (0, 16):
                pts.append((x, y, z))
    ry, rx = math.radians(225), math.radians(30)
    sx, sy = [], []
    for (x, y, z) in pts:
        x, y, z = x - 8, y - 8, z - 8
        x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
        y = y * math.cos(rx) - z * math.sin(rx)
        sx.append(x)
        sy.append(y)
    extent = max(max(sx) - min(sx), max(sy) - min(sy))
    scale = round(min(0.625, 15.0 / extent), 3)
    return {"rotation": [30, 225, 0],
            "translation": [round(-(max(sx) + min(sx)) / 2 * scale, 2), round(-(max(sy) + min(sy)) / 2 * scale, 2), 0],
            "scale": [scale, scale, scale]}


def item_model(tier):
    tex = housing_textures(tier["id"], False)
    tex["drill"] = "nerospace:block/%s_drill" % tier["id"]
    return {"parent": "minecraft:block/block", "textures": tex,
            "display": {"gui": _gui_display(tier)},
            "elements": _strip_names(housing_elements() + drill_elements(tier))}


# ------------------------------------------------------------------ spec outputs
def max_radius(tier):
    r = 0.0
    for c in tier["cubes"]:
        for x in (c["from"][0], c["to"][0]):
            for y in (c["from"][1], c["to"][1]):
                r = max(r, math.hypot(x - 8, y - 8))
    return r


def reach(tier):
    return -min(c["from"][2] for c in tier["cubes"])


def spec_json():
    tiers = []
    for t in TIERS:
        cubes = []
        for c in t["cubes"]:
            q = drill_face_quads(c)
            cubes.append({
                "name": c["name"], "material": c["material"], "spins": True,
                "from": [_r(v) for v in c["from"]], "to": [_r(v) for v in c["to"]], "rz": c["rz"],
                "faces": {f: {"verts": [[_r(v) for v in p] for p in q[f][0]],
                              "uv": [[_r(v) for v in p] for p in q[f][1]]} for f in FACES},
            })
        tiers.append({"id": t["id"], "label": t["label"], "texture": "nerospace:textures/block/%s_drill.png" % t["id"],
                      "max_radius_px": round(max_radius(t), 2), "reach_px": _r(reach(t)), "cubes": cubes})
    return {
        "units": "pixels (1/16 block), block space, model faces north: front = -Z",
        "axis": {"x": 8, "y": 8, "along": "z"},
        "sheet": {"width": SHEET_W, "height": SHEET_H,
                  "tiles": {"face": TILE_FACE, "back": TILE_BACK, "side": TILE_SIDE, "shaft": TILE_SHAFT,
                            "tooth": TILE_TOOTH, "tip": TILE_TIP},
                  "hot_shift_u": HOT_SHIFT, "transposed_half_u": 32},
        "spin": {"degrees_per_tick": SPIN_DEG_PER_TICK, "spin_up_ticks": SPIN_UP_TICKS,
                 "spin_down_ticks": SPIN_DOWN_TICKS},
        "tiers": tiers,
    }


def _fmt(v):
    return ("%g" % v)


def spec_markdown():
    L = []
    a = L.append
    a("# Tunnel Bore drill head")
    a("")
    a("Generated by `tools/tunnel_bore_models.py`. Edit the Python, then run it; do not edit this file.")
    a("The same numbers, with every face's vertices and UVs, are in `tunnel-bore-drill.json` beside it.")
    a("")
    a("## What is drawn where")
    a("")
    a("- The **housing** is a static block model (`models/block/<id>.json`, `<id>_active.json`): skid, cap,")
    a("  four corner posts, an inset hull, a tier belt on each side and a bearing collar round a 6x6 shaft")
    a("  hole on the front. It contains no drill. The `active` models swap in `_front_active` (lit collar")
    a("  ring) and `_side_active` (lit heat ports).")
    a("- The **drill head** is drawn by the block entity renderer from the cubes below, with the quarry")
    a("  drill's technique (textured boxes through `RenderTypes.entityCutout`).")
    a("- The **item** uses `models/block/<id>_item.json`: the housing plus the same drill cubes, still.")
    a("")
    a("## Coordinates")
    a("")
    a("- Pixels (1/16 block) in block space. The model faces north like the block model: front = -Z, so the")
    a("  drill is at z < 0. x runs west to east, y up.")
    a("- Spin axis: the Z line through x = 8, y = 8.")
    a("- A cube is `from`/`to` plus `rz`, a fixed turn about the spin axis (0 or 45 degrees) applied to the")
    a("  axis-aligned box. Draw all `rz = 0` cubes in one pose and all `rz = 45` cubes in a second pose.")
    a("- Pose order for the head: translate to the block centre (0.5, 0.5, 0.5), turn about Y for the")
    a("  facing (`Axis.YP.rotationDegrees(180 - facing.toYRot())`: north 0, east -90, south 180, west 90),")
    a("  turn about Z by the spin angle (and by 45 more for the `rz = 45` cubes), scale by 1/16 and")
    a("  translate by (-8, -8, -8) so the cube numbers can be used as they are.")
    a("")
    a("## Motion")
    a("")
    a("- Every cube in the tables spins; nothing the renderer draws is static. The static parts (collar,")
    a("  housing) are the block model.")
    a("- Full speed: **%g degrees per tick** (one turn a second, 60 rpm), the same as the quarry bit."
      % SPIN_DEG_PER_TICK)
    a("  Clockwise seen from the front is suggested; with four-fold symmetry either sense reads the same.")
    a("- Spin up: from rest to full speed over %d ticks (+%g degrees per tick each tick) when `active`"
      % (SPIN_UP_TICKS, SPIN_DEG_PER_TICK / SPIN_UP_TICKS))
    a("  turns true. Spin down: coast to rest over %d ticks (-%g degrees per tick each tick) when it turns"
      % (SPIN_DOWN_TICKS, SPIN_DEG_PER_TICK / SPIN_DOWN_TICKS))
    a("  false. Keep speed and angle on the client (block entity fields advanced once per game tick, like")
    a("  the quarry's `dispX`), and draw `prevAngle + (angle - prevAngle) * partialTick`.")
    a("- While `active`, the `tooth` and `nose` cubes use their hot tiles (u + %d) and full-bright light."
      % HOT_SHIFT)
    a("  Everything else, and those cubes while idle, use the world light of the block in front of the bore")
    a("  (the bore's own position is inside a solid block and reads dark).")
    a("")
    a("## Texture sheet")
    a("")
    a("One sheet per tier, %dx%d: `textures/block/tunnel_bore_drill.png`, `tunnel_bore_t2_drill.png`," % (SHEET_W, SHEET_H))
    a("`tunnel_bore_t3_drill.png` (painted by `gen_tunnel_bore` in `tools/gen_textures.py`). The renderer")
    a("uses only the left 32x32 (the master tiles). The right 32x32 is the transpose of the left, for the")
    a("item model's east and west faces.")
    a("")
    a("| Tile | u | v | w | h | Used for |")
    a("|------|---|---|---|---|----------|")
    for name, t, use in (("face", TILE_FACE, "front (north) face of a `cutter` cube, centred crop"),
                         ("back", TILE_BACK, "back (south) face of a `cutter` cube, centred crop; back of a `tooth`, crop from the tile origin"),
                         ("side", TILE_SIDE, "the four side faces of a `cutter` cube"),
                         ("shaft", TILE_SHAFT, "every face of the `shaft`"),
                         ("tooth", TILE_TOOTH, "the four side faces of a `tooth`; hot copy at u + %d" % HOT_SHIFT),
                         ("tip", TILE_TIP, "front of a `tooth`, every face of the `nose`; hot copy at u + %d" % HOT_SHIFT)):
        a("| %s | %d | %d | %d | %d | %s |" % ((name,) + t + (use,)))
    a("")
    a("UV rule for a cube with size w = x1 - x0, h = y1 - y0, d = z1 - z0 (pixels on the sheet; divide u")
    a("by %d and v by %d for 0..1):" % (SHEET_W, SHEET_H))
    a("")
    a("- **Front (north, z = z0)**: a w x h rectangle of the front tile. `cutter`: centred in the tile")
    a("  (origin u + (16 - w) / 2, v + (16 - h) / 2). Others: from the tile origin. Seen from the front,")
    a("  the rectangle is not mirrored (its left edge is the cube's east edge).")
    a("- **Back (south, z = z1)**: the same with the back tile.")
    a("- **Sides (up, down, east, west)**: the side tile; v = tile v + (z - z0), so the tile's top row is the")
    a("  cube's front edge; u = tile u + (x - x0) on up and down, tile u + (y - y0) on east and west.")
    a("")
    a("## Cubes")
    a("")
    for t in TIERS:
        a("### %s (`%s`, %dx%d tunnel)" % (t["label"], t["id"], t["tunnel"], t["tunnel"]))
        a("")
        a("%d cubes. The head reaches %s px in front of the block and sweeps a radius of %.1f px about the axis."
          % (len(t["cubes"]), _fmt(reach(t)), max_radius(t)))
        a("")
        a("| Cube | Material | From (x, y, z) | To (x, y, z) | rz |")
        a("|------|----------|----------------|--------------|----|")
        for c in t["cubes"]:
            a("| %s | %s | %s | %s | %d |" % (c["name"], c["material"],
                                            ", ".join(_fmt(v) for v in c["from"]),
                                            ", ".join(_fmt(v) for v in c["to"]), c["rz"]))
        a("")
    a("## Tier differences")
    a("")
    a("| | Mk I | Mk II | Mk III |")
    a("|---|---|---|---|")
    a("| Cutter stages | 3 | 4 | 5 |")
    a("| Tooth rows (4 teeth each) | 1 | 2 | 3 |")
    a("| Reach in front of the block | %s px | %s px | %s px |" % tuple(_fmt(reach(t)) for t in TIERS))
    a("| Swept radius | %.1f px | %.1f px | %.1f px |" % tuple(max_radius(t) for t in TIERS))
    a("| Tip colour | red | nerosium purple | gold |")
    a("")
    a("## Notes for the renderer")
    a("")
    a("- The housing model is not a full cube on any side but the top and bottom, so the block needs")
    a("  `noOcclusion()`; without it the faces of neighbouring blocks are culled behind the insets.")
    a("  Collision and outline stay a full cube.")
    a("- The Mk III head sweeps %.1f px from the axis, past the block's own 8 px: widen the NeoForge render"
      % max_radius(TIERS[2]))
    a("  bounding box to the block plus one block in front and one to each side, as the quarry renderer does")
    a("  for its claim. The tunnel floor is level with the bore, so at most %.1f px of a Mk III tooth dips"
      % (max_radius(TIERS[2]) - 8))
    a("  into the floor block as it passes underneath; that part is hidden by the floor.")
    a("- No two faces of different cubes are coplanar and overlapping, so there is no z-fighting to work")
    a("  around: tooth rows start and end half a pixel off the stage faces.")
    a("- Java-ready table per tier, `{x0, y0, z0, x1, y1, z1, rz, material}` with material 0 = cutter,")
    a("  1 = shaft, 2 = tooth, 3 = nose:")
    a("")
    mats = ["cutter", "shaft", "tooth", "nose"]
    for t in TIERS:
        a("```java")
        a("// %s" % t["label"])
        a("private static final float[][] DRILL_T%d = {" % (TIERS.index(t) + 1))
        for c in t["cubes"]:
            a("    {%s, %d, %d}, // %s" % (", ".join(_fmt(v) + "F" for v in c["from"] + c["to"]), c["rz"],
                                         mats.index(c["material"]), c["name"]))
        a("};")
        a("```")
        a("")
    return "\n".join(L).rstrip("\n") + "\n"


# ------------------------------------------------------------------ Blockbench (viewing surface)
def _data_url(path):
    with open(path, "rb") as fh:
        return "data:image/png;base64," + base64.b64encode(fh.read()).decode("ascii")


def bbmodel(tier):
    """Housing (locked group) plus the drill head (group `drill`, pivot on the spin axis). UVs are in a
    64x32 project space; the 16x16 housing textures are stretched over it."""
    tid = tier["id"]
    names = ["front", "side", "top", "bottom", "back", "drill"]
    files = {n: "%s_%s.png" % (tid, n) for n in names}
    ns = uuid.UUID("6f1d0b9e-52c8-4b76-9d0a-2f6f0f1e7a11")
    textures = []
    for i, n in enumerate(names):
        png = os.path.join(TEXTURES, files[n])
        textures.append({
            "name": files[n], "folder": "block", "namespace": "nerospace", "id": str(i),
            "particle": n == "side", "render_mode": "default", "visible": True, "mode": "bitmap", "saved": True,
            "uuid": str(uuid.uuid5(ns, tid + n)),
            "relative_path": "../../../common/src/main/resources/assets/nerospace/textures/block/" + files[n],
            "source": _data_url(png) if os.path.exists(png) else "",
        })
    idx = {"#" + n: i for i, n in enumerate(names)}
    elements, housing_ids, drill_ids = [], [], []

    def add(e, group, scale_u, scale_v):
        uid = str(uuid.uuid5(ns, tid + group + e["name"]))
        rot = e.get("rotation")
        elements.append({
            "name": e["name"], "box_uv": False, "rescale": False, "locked": group == "housing",
            "from": e["from"], "to": e["to"], "autouv": 0, "color": 0 if group == "housing" else 2,
            "origin": [8, 8, 8], "rotation": [0, 0, rot["angle"] if rot else 0],
            "faces": {f: {"uv": [_r(v["uv"][0] * scale_u), _r(v["uv"][1] * scale_v),
                                 _r(v["uv"][2] * scale_u), _r(v["uv"][3] * scale_v)],
                          "texture": idx[v["texture"]]} for f, v in e["faces"].items()},
            "type": "cube", "uuid": uid,
        })
        (housing_ids if group == "housing" else drill_ids).append(uid)

    for e in housing_elements():
        add(e, "housing", SHEET_W / 16.0, SHEET_H / 16.0)
    for e in drill_elements(tier):
        add(e, "drill", SHEET_W / 16.0, SHEET_H / 16.0)

    def group(name, children, locked):
        return {"name": name, "origin": [8, 8, 8], "rotation": [0, 0, 0], "color": 0,
                "uuid": str(uuid.uuid5(ns, tid + "group" + name)), "export": True, "isOpen": True,
                "locked": locked, "visibility": True, "autouv": 0, "children": children}

    return {
        "meta": {"format_version": "4.10", "model_format": "free", "box_uv": False},
        "name": tid + "_drill", "model_identifier": "", "visible_box": [3, 3, 0],
        "variable_placeholders": "", "variable_placeholder_buttons": [], "timeline_setups": [],
        "unhandled_root_fields": {}, "resolution": {"width": SHEET_W, "height": SHEET_H},
        "elements": elements,
        "outliner": [group("housing", housing_ids, True), group("drill", drill_ids, False)],
        "textures": textures,
    }


# ------------------------------------------------------------------ main
def _dump(obj):
    return json.dumps(obj, indent=2) + "\n"


def outputs():
    out = {}
    for t in TIERS:
        tid = t["id"]
        out[os.path.join(MODELS, tid + ".json")] = _dump(housing_model(tid, False))
        out[os.path.join(MODELS, tid + "_active.json")] = _dump(housing_model(tid, True))
        out[os.path.join(MODELS, tid + "_item.json")] = _dump(item_model(t))
        out[os.path.join(ITEMS, tid + ".json")] = _dump(
            {"model": {"type": "minecraft:model", "model": "nerospace:block/%s_item" % tid}})
        out[os.path.join(BB_DIR, tid + "_drill.bbmodel")] = _dump(bbmodel(t))
    out[os.path.join(DOC_DIR, "tunnel-bore-drill.json")] = _dump(spec_json())
    out[os.path.join(DOC_DIR, "tunnel-bore-drill.md")] = spec_markdown()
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
