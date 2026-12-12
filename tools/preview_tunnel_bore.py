#!/usr/bin/env python3
"""
Preview renders of the Tunnel Bore: the housing block model (read from the model JSON) plus the drill
head (built from the spec in tools/tunnel_bore_models.py, the way the renderer draws it), textured with
the real PNGs. A small orthographic software renderer with a depth buffer; needs Pillow and numpy.

Usage: python3 tools/preview_tunnel_bore.py --multiloader [--out <dir>]
Default output: build/previews/tunnel-bore/ under the repo root.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import tunnel_bore_models as tbm
from nerospace_target import REPO_ROOT

BG = (16, 17, 22)
BG_DARK = (7, 7, 10)
LIGHT = np.array([-0.30, 0.80, -0.52])
LIGHT = LIGHT / np.linalg.norm(LIGHT)

# vanilla's vertex order per face; vertex i takes UV corner i of (u1,v1) (u1,v2) (u2,v2) (u2,v1)
def _box_face_verts(f, t, face):
    x0, y0, z0 = f
    x1, y1, z1 = t
    return {
        "down": [(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)],
        "up": [(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)],
        "north": [(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)],
        "south": [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
        "west": [(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)],
        "east": [(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)],
    }[face]


def _rz(points, deg, origin=(8.0, 8.0)):
    if not deg:
        return [tuple(p) for p in points]
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    out = []
    for (x, y, z) in points:
        dx, dy = x - origin[0], y - origin[1]
        out.append((origin[0] + dx * c - dy * s, origin[1] + dx * s + dy * c, z))
    return out


_tex_cache = {}


def _texture(ref):
    """'nerospace:block/foo' -> RGBA array."""
    if ref not in _tex_cache:
        name = ref.split(":", 1)[1]
        path = os.path.join(tbm.ASSETS, "textures", name + ".png")
        _tex_cache[ref] = np.asarray(Image.open(path).convert("RGBA")).astype(np.float32)
    return _tex_cache[ref]


def model_quads(model, spin=0.0, emissive=False):
    """Quads of a block-model JSON: (verts[4], uv[4] in texels, texture array, emissive)."""
    quads = []
    textures = model["textures"]
    for e in model["elements"]:
        rot = e.get("rotation")
        for face, fd in e["faces"].items():
            tex = _texture(textures[fd["texture"][1:]])
            th, tw = tex.shape[0], tex.shape[1]
            u1, v1, u2, v2 = fd["uv"]
            uv = [(u1, v1), (u1, v2), (u2, v2), (u2, v1)]
            uv = [(u * tw / 16.0, v * th / 16.0) for (u, v) in uv]
            verts = _box_face_verts(e["from"], e["to"], face)
            is_drill = fd["texture"] == "#drill"
            if rot:
                assert rot["axis"] == "z"
                verts = _rz(verts, rot["angle"], rot["origin"][:2])
            if is_drill and spin:
                verts = _rz(verts, spin)
            quads.append((verts, uv, tex, emissive))
    return quads


def drill_quads(tier, spin=0.0, hot=False):
    """The drill head as the block entity renderer draws it (master tiles, hot tiles while active)."""
    tex = _texture("nerospace:block/%s_drill" % tier["id"])
    quads = []
    for c in tier["cubes"]:
        faces = tbm.drill_face_quads(c, hot)
        glow = hot and tbm.MATERIALS[c["material"]][4]
        for face in tbm.FACES:
            verts, uv = faces[face]
            quads.append((_rz(verts, c["rz"] + spin), uv, tex, glow))
    return quads


class Canvas:
    def __init__(self, w, h, bg):
        self.w, self.h = w, h
        self.rgb = np.empty((h, w, 3), np.float32)
        self.rgb[:] = bg
        self.depth = np.full((h, w), -1e9, np.float32)

    def image(self):
        return Image.fromarray(np.clip(self.rgb, 0, 255).astype(np.uint8), "RGB")


def view_matrix(yaw, pitch):
    ry, rx = math.radians(yaw), math.radians(pitch)
    my = np.array([[math.cos(ry), 0, math.sin(ry)], [0, 1, 0], [-math.sin(ry), 0, math.cos(ry)]])
    mx = np.array([[1, 0, 0], [0, math.cos(rx), -math.sin(rx)], [0, math.sin(rx), math.cos(rx)]])
    return mx @ my


def draw(canvas, quads, view, scale, cx, cy, ambient=0.42, offset=(0.0, 0.0, 0.0)):
    """Orthographic, camera on +Z of view space looking back; x right, y up. cx, cy = screen position of
    the block centre (8, 8, 8)."""
    off = np.array(offset)
    for verts, uv, tex, emissive in quads:
        p = (np.array(verts, dtype=np.float64) - 8.0 + off) @ view.T
        sx = cx + p[:, 0] * scale
        sy = cy - p[:, 1] * scale
        sz = p[:, 2]
        e1 = np.array([sx[1] - sx[0], sy[1] - sy[0]])
        e2 = np.array([sx[3] - sx[0], sy[3] - sy[0]])
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-9:
            continue
        w0 = np.array(verts[1]) - np.array(verts[0])
        w1 = np.array(verts[3]) - np.array(verts[0])
        n = np.cross(w0, w1)
        n = n / (np.linalg.norm(n) or 1.0)
        nv = view @ n
        if nv[2] <= 1e-6:               # back face
            continue
        shade = 1.0 if emissive else ambient + (1.0 - ambient) * max(0.0, float(n @ LIGHT)) ** 0.8
        x0 = max(0, int(math.floor(sx.min())))
        x1 = min(canvas.w, int(math.ceil(sx.max())) + 1)
        y0 = max(0, int(math.floor(sy.min())))
        y1 = min(canvas.h, int(math.ceil(sy.max())) + 1)
        if x0 >= x1 or y0 >= y1:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
        dx, dy = gx - sx[0], gy - sy[0]
        s = (dx * e2[1] - dy * e2[0]) / det
        t = (e1[0] * dy - e1[1] * dx) / det
        inside = (s >= 0) & (s <= 1) & (t >= 0) & (t <= 1)
        z = sz[0] + s * (sz[1] - sz[0]) + t * (sz[3] - sz[0])
        region_d = canvas.depth[y0:y1, x0:x1]
        mask = inside & (z > region_d + 1e-4)
        if not mask.any():
            continue
        uv = np.array(uv, dtype=np.float64)
        u = uv[0, 0] + s * (uv[1, 0] - uv[0, 0]) + t * (uv[3, 0] - uv[0, 0])
        v = uv[0, 1] + s * (uv[1, 1] - uv[0, 1]) + t * (uv[3, 1] - uv[0, 1])
        ulo, uhi = uv[:, 0].min(), uv[:, 0].max()
        vlo, vhi = uv[:, 1].min(), uv[:, 1].max()
        ui = np.clip(np.floor(np.clip(u, ulo + 1e-3, uhi - 1e-3)), 0, tex.shape[1] - 1).astype(int)
        vi = np.clip(np.floor(np.clip(v, vlo + 1e-3, vhi - 1e-3)), 0, tex.shape[0] - 1).astype(int)
        texel = tex[vi, ui]
        mask &= texel[..., 3] > 16
        region = canvas.rgb[y0:y1, x0:x1]
        region[mask] = texel[..., :3][mask] * shade
        region_d[mask] = z[mask]


def load_model(name):
    with open(os.path.join(tbm.MODELS, name + ".json"), encoding="utf-8") as fh:
        return json.load(fh)


def bore_quads(tier, active, spin):
    housing = load_model(tier["id"] + ("_active" if active else ""))
    return model_quads(housing) + drill_quads(tier, spin=spin, hot=active)


def floor_quads(x_min, x_max, z_min=-32, z_max=16):
    """A dark tunnel floor under the line-up (16 px tiles at y = 0), so the scale reads."""
    quads = []
    stone = np.zeros((16, 16, 4), np.float32)
    rng = np.random.default_rng(7)
    stone[..., :3] = 34 + rng.integers(0, 3, (16, 16, 1)) * 7
    stone[..., 3] = 255
    stone[0, :, :3] = 22
    stone[:, 0, :3] = 22
    for x in range(x_min, x_max, 16):
        for z in range(z_min, z_max, 16):
            verts = [(x, 0, z), (x, 0, z + 16), (x + 16, 0, z + 16), (x + 16, 0, z)]
            quads.append((verts, [(0, 0), (0, 16), (16, 16), (16, 0)], stone, False))
    return quads


def label(img, text, x, y, colour=(200, 206, 222)):
    ImageDraw.Draw(img).text((x, y), text, fill=colour)


def render_single(tier, active, spin, yaw=215, pitch=24, scale=22, size=(620, 560)):
    c = Canvas(size[0], size[1], BG_DARK if active else BG)
    view = view_matrix(yaw, pitch)
    draw(c, bore_quads(tier, active, spin), view, scale, size[0] * 0.44, size[1] * 0.52,
         ambient=0.30 if active else 0.42)
    img = c.image()
    label(img, "%s  %s  drill at %d deg" % (tier["label"], "active" if active else "idle", spin), 10, 8)
    return img


def render_lineup(active, spin, yaw=215, pitch=24, scale=15, spacing=30):
    w, h = 1500, 560
    c = Canvas(w, h, BG_DARK if active else BG)
    view = view_matrix(yaw, pitch)
    n = len(tbm.TIERS)
    amb = 0.30 if active else 0.42
    # the bores stand along the screen's horizontal (a diagonal in the world), Mk I on the left
    ax, az = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cy = h * 0.50
    draw(c, floor_quads(-96, 96, -96, 96), view, scale, w / 2, cy, ambient=amb, offset=(8.0, 0.0, 8.0))
    for i, tier in enumerate(tbm.TIERS):
        d = (i - (n - 1) / 2.0) * spacing
        ox, oz = 16 * round(d * ax / 16.0), 16 * round(d * az / 16.0)     # on the block grid
        draw(c, bore_quads(tier, active, spin), view, scale, w / 2, cy, ambient=amb, offset=(ox, 0.0, oz))
    img = c.image()
    label(img, "Tunnel Bore  Mk I / Mk II / Mk III  -  %s, drill at %d deg" % ("active" if active else "idle", spin),
          12, 10)
    return img


def render_views(tier):
    """Front, side and rear-quarter views of one tier, idle."""
    quads = bore_quads(tier, False, 0)
    img = Image.new("RGB", (1500, 480), BG)
    for (x, yaw, pitch, scale, amb) in ((0, 180, 0, 20, 0.8),      # straight on to the front
                                        (500, 270, 0, 18, 0.95),   # east side, front to the right
                                        (1000, 35, 24, 16, 0.42)):  # rear quarter
        c = Canvas(500, 480, BG)
        draw(c, quads, view_matrix(yaw, pitch), scale, 250 - (70 if yaw == 270 else 0), 250, ambient=amb)
        img.paste(c.image(), (x, 0))
    label(img, "%s  front / side / rear quarter" % tier["label"], 10, 8)
    return img


def render_items():
    """The item models as the inventory draws them (their own gui display transform)."""
    cell, pad = 192, 24
    img = Image.new("RGB", (len(tbm.TIERS) * (cell + pad) + pad, cell + 2 * pad + 14), BG)
    for i, tier in enumerate(tbm.TIERS):
        model = load_model(tier["id"] + "_item")
        gui = model["display"]["gui"]
        c = Canvas(cell, cell, (40, 42, 52))
        view = view_matrix(gui["rotation"][1], gui["rotation"][0])
        px = cell / 16.0
        draw(c, model_quads(model), view, gui["scale"][0] * px,
             cell / 2 + gui["translation"][0] * px, cell / 2 - gui["translation"][1] * px, ambient=0.5)
        img.paste(c.image(), (pad + i * (cell + pad), pad + 14))
    label(img, "item models (gui display)", 10, 8)
    return img


def main():
    out = os.path.join(REPO_ROOT, "build", "previews", "tunnel-bore")
    if "--out" in sys.argv:
        out = sys.argv[sys.argv.index("--out") + 1]
    os.makedirs(out, exist_ok=True)

    def save(img, name):
        path = os.path.join(out, name)
        img.save(path)
        print("wrote", path)

    save(render_lineup(False, 0), "lineup_idle.png")
    save(render_lineup(True, 45), "lineup_active.png")
    for tier in tbm.TIERS:
        save(render_single(tier, False, 0), tier["id"] + "_idle.png")
        save(render_single(tier, True, 45), tier["id"] + "_active.png")
        save(render_views(tier), tier["id"] + "_views.png")
    save(render_items(), "items.png")
    # spin strip: Mk III at 0 / 15 / 30 / 45 / 60 / 75 degrees
    frames = [render_single(tbm.TIERS[2], True, a, scale=14, size=(360, 330)) for a in range(0, 90, 15)]
    strip = Image.new("RGB", (360 * len(frames), 330), BG_DARK)
    for i, f in enumerate(frames):
        strip.paste(f, (360 * i, 0))
    save(strip, "spin_strip_mk3.png")


if __name__ == "__main__":
    main()
