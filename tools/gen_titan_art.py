#!/usr/bin/env python3
"""
Titan art generator (Nerospace 2.7.0): blocks, the methane fluid strips, items, sky textures and creature skins.

Everything Titan draws is produced here from Nerospace's own palette, so the art can be re-rendered:

* ``textures/block/*.png``   16x16: titan_ice, tholin_sand, tholin_sandstone(+_top), methane_frost, cryolava_rock,
  tholin_bricks, titan_ice_bricks, cut_titan_ice.
* ``textures/block/methane_still.png`` (16x256, 16 frames) and ``methane_flow.png`` (32x512, 16 frames) with their
  ``.png.mcmeta`` animation files.
* ``textures/item/*.png``    16x16: methane_bucket, titan_compass, tholin_resin, the two creature spawn eggs.
* Neroland Core (``--core-out``): ``block/clathrate_ore.png`` and ``item/methane_clathrate.png``, drawn here because
  the ore is Titan's but lives in Core.
* ``textures/sky/titan_saturn.png`` (256x256), ``titan_sun.png`` (128x128), ``titan_haze.png`` (512x512) and the flat
  ``textures/sky/square/titan_saturn.png`` / ``titan_sun.png`` variants for the square body style.
* ``textures/entity/alien_villager_hazeborn.png`` + ``_glow`` (the Titan villager culture, on the shared 64x64
  villager layout) and ``textures/entity/titan/methane_skimmer.png`` / ``dune_drifter.png`` (sheet size and UVs
  follow the models).

Palette: Titan = tholin orange-brown, grey-blue water ice, dark amber methane, pale Saturn gold.

Deterministic: every noise body is seeded from the md5 of the asset name, so a re-render is byte-identical.
ADDITIVE-ONLY like the other generators: an existing file is kept unless ``--force`` is passed.

Usage
    python3 tools/gen_titan_art.py                  # fill in whatever is missing
    python3 tools/gen_titan_art.py --force          # re-render every Titan asset this script owns
    python3 tools/gen_titan_art.py --out DIR        # render everything into DIR instead (review)
    python3 tools/gen_titan_art.py --only block,sky # sections: block, fluid, item, sky, entity, core
    python3 tools/gen_titan_art.py --core-out DIR   # also write Neroland Core's clathrate_ore / methane_clathrate
                                                    #   into Core's textures folder (DIR)
"""
import argparse
import hashlib
import json
import math
import os
import random
import sys

try:
    from PIL import Image
except ModuleNotFoundError:
    print("gen_titan_art: Pillow not installed; skipping (pip install pillow).")
    sys.exit(0)

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from neroland_style import save_block  # noqa: E402

REPO_ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(REPO_ROOT, "common", "src", "main", "resources", "assets", "nerospace")
CLEAR = (0, 0, 0, 0)
S = 16
TAU = 2.0 * math.pi


def seed_for(name):
    return int(hashlib.md5(name.encode("utf-8")).hexdigest()[:8], 16)


def rgba(c, a=255):
    return c if len(c) == 4 else (c[0], c[1], c[2], a)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def shade(c, k):
    return tuple(max(0, min(255, int(round(v * k)))) for v in c[:3])


def smooth(t):
    return t * t * (3.0 - 2.0 * t)


def tile_noise(rng, w, h, cx, cy, octaves=3, gain=0.5):
    """Value noise that tiles over ``w`` x ``h``: ``cx`` x ``cy`` lattice cells in the first octave. Returns rows of
    floats in 0..1."""
    out = [[0.0] * w for _ in range(h)]
    amp, tot = 1.0, 0.0
    for _ in range(octaves):
        lat = [[rng.random() for _ in range(cx)] for _ in range(cy)]
        for y in range(h):
            fy = y * cy / float(h)
            y0 = int(fy) % cy
            ty = smooth(fy - int(fy))
            y1 = (y0 + 1) % cy
            for x in range(w):
                fx = x * cx / float(w)
                x0 = int(fx) % cx
                tx = smooth(fx - int(fx))
                x1 = (x0 + 1) % cx
                top = lat[y0][x0] * (1 - tx) + lat[y0][x1] * tx
                bot = lat[y1][x0] * (1 - tx) + lat[y1][x1] * tx
                out[y][x] += amp * (top * (1 - ty) + bot * ty)
        tot += amp
        amp *= gain
        cx, cy = min(w, cx * 2), min(h, cy * 2)
    return [[v / tot for v in row] for row in out]


def pick(ramp, t):
    return ramp[max(0, min(len(ramp) - 1, int(t * len(ramp))))]


def new_img(w=S, h=S):
    return Image.new("RGBA", (w, h), CLEAR)


def art(rows, legend):
    """ASCII art -> image: one character per pixel, ``.`` is clear."""
    assert len(rows) == S and all(len(r) == S for r in rows), "art rows must be 16x16"
    img = new_img()
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                px[x, y] = rgba(legend[ch])
    return img


# --- palette ------------------------------------------------------------------------------------------------
# Water-ice crust: grey-blue, stony. dark -> light.
ICE = [(66, 80, 98), (84, 100, 118), (96, 112, 130), (108, 124, 142), (128, 144, 160)]
ICE_CRACK = (48, 60, 78)
# Clathrate host ice: the same family, paler.
PALE_ICE = [(118, 138, 156), (136, 156, 172), (150, 170, 184), (166, 184, 196), (190, 206, 214)]
# Tholin: orange-brown organics. dark -> light.
THOLIN = [(136, 76, 34), (160, 92, 42), (176, 104, 48), (190, 118, 58), (206, 136, 74)]
THOLIN_INK = (92, 48, 22)
# Frost over dark ice.
FROST = [(176, 196, 208), (204, 220, 228), (228, 238, 242)]
FROST_EDGE = (112, 138, 156)
DARK_ICE = [(52, 68, 88), (66, 84, 104)]
# Cryovolcanic rock: dark grey-green.
CRYO = [(42, 50, 46), (52, 62, 56), (62, 74, 66)]
CRYO_GROOVE = (26, 32, 30)
CRYO_RIDGE = (88, 104, 92)
# Liquid methane: dark, slightly amber. dark -> glint.
METHANE = [(28, 19, 11), (40, 27, 14), (54, 36, 17), (72, 48, 21), (98, 67, 29), (140, 100, 46)]
METHANE_ALPHA = [196, 198, 200, 204, 212, 226]
# Trapped methane / resin amber.
AMBER = [(132, 78, 28), (198, 132, 48), (236, 180, 84), (252, 224, 150)]
INK = (22, 26, 36)
STEEL_L, STEEL_M, STEEL_D, STEEL_H = (204, 210, 226), (140, 148, 170), (84, 92, 114), (158, 160, 180)
METAL_L, METAL_D = (160, 176, 210), (28, 32, 44)
GOLD = (250, 226, 160)


# --- blocks -------------------------------------------------------------------------------------------------
def stone_body(name, ramp, cells=4, grain=0.2):
    """A chunky tileable stone body: low-frequency patches picked off ``ramp`` with a little per-pixel grain."""
    rng = random.Random(seed_for(name))
    field = tile_noise(rng, S, S, cells, cells, 3)
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            t = (field[y][x] - 0.5) * 1.7 + 0.5 + (rng.random() - 0.5) * grain
            px[x, y] = rgba(pick(ramp, max(0.0, min(0.999, t))))
    return img, rng


def cracks(px, rng, count, dark, lip, length=(6, 10)):
    """Hairline fractures: a dark groove with a lit lip on the side facing away from the top-left light."""
    for _ in range(count):
        x, y = rng.randrange(S), rng.randrange(S)
        dx, dy = rng.choice([(1, 1), (1, -1), (1, 0), (0, 1)])
        for _ in range(rng.randint(*length)):
            px[x % S, y % S] = rgba(dark)
            px[(x + 1) % S, (y + 1) % S] = rgba(lip)
            if rng.random() < 0.35:
                x += rng.choice((0, 1))
                y += rng.choice((-1, 0, 1))
            else:
                x, y = x + dx, y + dy


def gen_titan_ice():
    img, rng = stone_body("titan_ice", ICE, cells=4, grain=0.22)
    cracks(img.load(), rng, 2, ICE_CRACK, ICE[4])
    return img


def gen_tholin_sand():
    rng = random.Random(seed_for("tholin_sand"))
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            ripple = math.sin(TAU * (x + 2 * y) / 16.0 * 2.0 + 0.6 * math.sin(TAU * y / 16.0))
            t = 0.5 + 0.13 * ripple + (rng.random() - 0.5) * 0.55
            px[x, y] = rgba(pick(THOLIN[1:], max(0.0, min(0.999, t))))
    for _ in range(7):
        px[rng.randrange(S), rng.randrange(S)] = rgba(THOLIN[0])
    for _ in range(4):
        px[rng.randrange(S), rng.randrange(S)] = rgba((222, 156, 94))
    return img


def gen_tholin_sandstone():
    """Side: compacted layers. Row tones come in strata of one to three rows; two strata are cross-bedded (wavy)."""
    rng = random.Random(seed_for("tholin_sandstone"))
    tones = [3, 2, 2, 1, 3, 3, 2, 0, 2, 2, 3, 1, 1, 2, 3, 2]   # one ramp index per row, top to bottom
    wavy = {3: 1.3, 7: 1.0, 11: 1.6}                             # rows that sag: amplitude in pixels
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            row = y
            for wy, amp in wavy.items():
                off = int(round(amp * math.sin(TAU * x / 16.0 + wy)))
                if y == wy + off:
                    row = wy
                elif y == wy and off != 0:
                    row = wy - 1 if off > 0 else wy + 1
            k = tones[row % S]
            if rng.random() < 0.16:
                k = max(0, min(4, k + rng.choice((-1, 1))))
            px[x, y] = rgba(THOLIN[k])
    for x in range(S):
        px[x, 0] = rgba(THOLIN[4] if rng.random() < 0.8 else THOLIN[3])
        px[x, 15] = rgba(THOLIN[0] if rng.random() < 0.75 else THOLIN[1])
    return img


def gen_tholin_sandstone_top():
    img, rng = stone_body("tholin_sandstone_top", THOLIN[2:], cells=3, grain=0.3)
    px = img.load()
    for _ in range(5):
        x, y = rng.randrange(S), rng.randrange(S)
        px[x, y] = rgba(THOLIN[0])
        px[(x + 1) % S, (y + 1) % S] = rgba(THOLIN[4])
    return img


def gen_methane_frost():
    rng = random.Random(seed_for("methane_frost"))
    cover = tile_noise(rng, S, S, 4, 4, 3)
    body = tile_noise(rng, S, S, 5, 5, 2)
    frost = [[cover[y][x] + (rng.random() - 0.5) * 0.14 > 0.36 for x in range(S)] for y in range(S)]
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            if frost[y][x]:
                edge = any(not frost[(y + dy) % S][(x + dx) % S] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                c = FROST_EDGE if edge and rng.random() < 0.7 else pick(FROST, body[y][x] + (rng.random() - 0.5) * 0.25)
            else:
                c = DARK_ICE[1] if rng.random() < 0.45 else DARK_ICE[0]
            px[x, y] = rgba(c)
    for _ in range(4):   # faint glassy glints: short diagonal streaks on the frost
        x, y = rng.randrange(S), rng.randrange(S)
        for i in range(rng.randint(2, 3)):
            if frost[(y - i) % S][(x + i) % S]:
                px[(x + i) % S, (y - i) % S] = rgba((244, 250, 252))
    return img


def gen_cryolava_rock():
    """Ropy frozen flow: dark grooves that sag across the tile, each with a lit ridge above it."""
    rng = random.Random(seed_for("cryolava_rock"))
    body = tile_noise(rng, S, S, 4, 4, 3)
    lines = (2, 7, 13)
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            w = y + 2.0 * math.sin(TAU * x / 16.0 + 0.8) + 1.0 * math.sin(TAU * 2 * x / 16.0 + 2.1)
            k = int(round(w)) % S
            if k in lines:
                c = CRYO_GROOVE
            elif (k + 1) % S in lines:
                c = CRYO_RIDGE if rng.random() < 0.7 else CRYO[2]
            else:
                c = pick(CRYO, body[y][x] + (rng.random() - 0.5) * 0.22)
            px[x, y] = rgba(c)
    for _ in range(4):   # vesicles
        x, y = rng.randrange(S), rng.randrange(S)
        px[x, y] = rgba(CRYO_GROOVE)
    return img


def gen_clathrate_ore():
    """Neroland Core's clathrate ore, in Core's ore style: a fine-grained host (pale grey-blue ice) carrying a few
    blebs, here amber methane bubbles lit from the top-left with a shadow pixel under each."""
    img, rng = stone_body("clathrate_ore", PALE_ICE[:4], cells=6, grain=0.5)
    px = img.load()
    for cx, cy in ((3, 3), (11, 4), (6, 10), (12, 12)):
        cx, cy = cx + rng.choice((-1, 0, 1)), cy + rng.choice((-1, 0, 1))
        cells = [(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)] + [c for c in ((1, 1), (-1, -1), (1, -1), (-1, 1))
                                                             if rng.random() < 0.5]
        for dx, dy in cells:
            k = 3 if dx + dy < 0 else (2 if dx + dy == 0 else 1)
            px[(cx + dx) % S, (cy + dy) % S] = rgba(AMBER[k])
        px[(cx + 1) % S, (cy + 2) % S] = rgba(PALE_ICE[0])
        px[(cx + 2) % S, (cy + 1) % S] = rgba(AMBER[0])
    for _ in range(3):   # stray single bubbles
        px[rng.randrange(S), rng.randrange(S)] = rgba(AMBER[1])
    return img


def gen_tholin_bricks():
    """Four courses of 8x4 bricks, alternate courses offset by half a brick."""
    rng = random.Random(seed_for("tholin_bricks"))
    img = new_img()
    px = img.load()
    for course in range(4):
        shift = 0 if course % 2 == 0 else 4
        tone = {}
        for y in range(course * 4, course * 4 + 4):
            ry = y - course * 4
            for x in range(S):
                bx = (x - shift) % S
                brick = bx // 8
                rx = bx % 8
                if ry == 3 or rx == 7:
                    px[x, y] = rgba(THOLIN_INK if rng.random() < 0.85 else THOLIN[0])
                    continue
                k = tone.setdefault(brick, rng.choice((1, 2, 2, 3)))
                if ry == 0 or rx == 0:
                    k += 1
                elif ry == 2 or rx == 6:
                    k -= 1
                if rng.random() < 0.14:
                    k += rng.choice((-1, 1))
                px[x, y] = rgba(THOLIN[max(0, min(4, k))])
    return img


def gen_titan_ice_bricks():
    """Two courses of 16x8 ice blocks (the lower course offset by half), sawn faces with a bevel."""
    rng = random.Random(seed_for("titan_ice_bricks"))
    body = tile_noise(rng, S, S, 3, 3, 2)
    img = new_img()
    px = img.load()
    for y in range(S):
        course = y // 8
        ry = y % 8
        for x in range(S):
            rx = (x - (0 if course == 0 else 8)) % S
            if ry == 7 or rx == 15:
                px[x, y] = rgba(ICE_CRACK)
            elif ry == 0 or rx == 0:
                px[x, y] = rgba(ICE[4])
            elif ry == 6 or rx == 14:
                px[x, y] = rgba(ICE[1])
            else:
                px[x, y] = rgba(pick(ICE[2:4], body[y][x] + (rng.random() - 0.5) * 0.3))
    return img


def gen_cut_titan_ice():
    """One sawn slab: bevelled frame, an inset line and a smooth face."""
    rng = random.Random(seed_for("cut_titan_ice"))
    body = tile_noise(rng, S, S, 2, 2, 2)
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            if x == 15 or y == 15:
                c = ICE[0]
            elif x == 0 or y == 0:
                c = ICE[4]
            elif (x == 13 or y == 13) and 2 <= x <= 13 and 2 <= y <= 13:
                c = ICE[4]
            elif (x == 2 or y == 2) and 2 <= x <= 13 and 2 <= y <= 13:
                c = ICE[1]
            else:
                c = pick(ICE[2:4], body[y][x] + (rng.random() - 0.5) * 0.16)
            px[x, y] = rgba(c)
    for i in range(3):   # a faint saw mark, not a shine
        px[5 + i, 9 - i] = rgba(ICE[4])
    return img


BLOCKS = {
    "titan_ice": gen_titan_ice, "tholin_sand": gen_tholin_sand, "tholin_sandstone": gen_tholin_sandstone,
    "tholin_sandstone_top": gen_tholin_sandstone_top, "methane_frost": gen_methane_frost,
    "cryolava_rock": gen_cryolava_rock, "tholin_bricks": gen_tholin_bricks,
    "titan_ice_bricks": gen_titan_ice_bricks, "cut_titan_ice": gen_cut_titan_ice,
}


# --- methane fluid ------------------------------------------------------------------------------------------
STILL_FRAMES = 16
STILL_FRAMETIME = 3
FLOW_FRAMES = 16
FLOW_FRAMETIME = 2
def methane_px(line, body):
    """``line`` 0..1 is how close the pixel sits to a ripple crest, ``body`` -1..1 the slow swell under it. A glassy
    liquid shows its ripples as thin broken lines over broad dark swells, with no grain."""
    if line > 0.80:
        k = 5
    elif line > 0.50:
        k = 4
    elif line > 0.24:
        k = 3
    else:
        k = 0 if body < -0.45 else (1 if body < 0.35 else 2)
    return rgba(METHANE[k], METHANE_ALPHA[k])


def still_px(x, y, t):
    """Two ripple crests a tile run diagonally and drift one tile a loop; every term is a whole number of cycles
    across the 16 pixels and across the loop, so the tile and the animation both close."""
    u, v = x / 16.0, y / 16.0
    phase = u + 2 * v + t + 0.11 * math.sin(TAU * (2 * u - v - t))
    crest = 1.0 - min(1.0, abs(math.sin(math.pi * 2 * phase)) * 3.2)
    broken = 0.5 + 0.5 * math.sin(TAU * (u - v + t) + 1.0)
    body = (math.sin(TAU * (u + v - t)) + 0.6 * math.sin(TAU * (u - 2 * v + t) + 2.0)) / 1.6
    return methane_px(crest * (0.25 + 0.75 * broken), body)


def flow_px(x, y):
    """The same surface pulled into streaks: two wavering crests a tile run down the flow."""
    u, v = x / 16.0, y / 16.0
    phase = u + 0.13 * math.sin(TAU * v) + 0.06 * math.sin(TAU * (2 * v + u) + 1.3)
    crest = 1.0 - min(1.0, abs(math.sin(math.pi * 2 * phase)) * 3.2)
    broken = 0.5 + 0.5 * math.sin(TAU * (v + u) + 0.4)
    body = (math.sin(TAU * (2 * u + v)) + 0.6 * math.sin(TAU * (u - v) + 2.0)) / 1.6
    return methane_px(crest * (0.25 + 0.75 * broken), body)


def gen_methane_still():
    strip = Image.new("RGBA", (S, S * STILL_FRAMES), CLEAR)
    px = strip.load()
    for f in range(STILL_FRAMES):
        for y in range(S):
            for x in range(S):
                px[x, f * S + y] = still_px(x, y, f / float(STILL_FRAMES))
    return strip


def gen_methane_flow():
    """32x32 frames. The pattern repeats every 16 pixels both ways (the game samples half a flow sprite) and slides
    down one pixel a frame, so 16 frames close the loop."""
    size = 2 * S
    strip = Image.new("RGBA", (size, size * FLOW_FRAMES), CLEAR)
    px = strip.load()
    for f in range(FLOW_FRAMES):
        for y in range(size):
            for x in range(size):
                px[x, f * size + y] = flow_px(x, y - f)
    return strip


def mcmeta(frametime, interpolate):
    anim = {"frametime": frametime}
    if interpolate:
        anim["interpolate"] = True
    return {"animation": anim}


# --- items --------------------------------------------------------------------------------------------------
def gen_methane_bucket():
    legend = {"o": INK, "h": STEEL_H, "L": STEEL_L, "M": STEEL_M, "D": STEEL_D, "a": METHANE[4], "b": AMBER[0],
              "g": AMBER[1], "f": FROST[1]}
    return art([
        "................",
        "......hhhh......",
        "....hh....hh....",
        "...h........h...",
        "..oooooooooooo..",
        "..oLLLLLLLLLDo..",
        "..oLabbgbaabDo..",
        "...oLaaaaaaDo...",
        "...oLMMMMMMDo...",
        "...oLfMMMMMDo...",
        "...oLfMMMMMDo...",
        "....oLMMMMDo....",
        "....oLMMMMDo....",
        "....oLDDDDDo....",
        ".....oooooo.....",
        "................",
    ], legend)


def gen_titan_compass():
    """The destination-compass case with Titan's own face: orange haze, a cream north arrow, a ringed pivot."""
    img = new_img()
    px = img.load()
    haze = [(226, 150, 74), (214, 134, 62), (198, 118, 52), (178, 100, 44), (156, 84, 38)]
    for y in range(S):
        for x in range(S):
            d = ((x - 8 + 0.5) ** 2 + (y - 8 + 0.5) ** 2) ** 0.5
            if d <= 7:
                if d > 6:
                    px[x, y] = rgba(METAL_D)
                elif d > 5:
                    px[x, y] = rgba(METAL_L)
                else:
                    px[x, y] = rgba(haze[max(0, min(4, (y - 3) // 2))])
    for x, y in ((8, 3), (8, 4), (7, 4), (9, 4), (8, 5), (8, 6)):   # north arrow
        px[x, y] = rgba(GOLD)
    for x, y in ((8, 10), (8, 11), (8, 12)):
        px[x, y] = rgba((74, 40, 20))
    for x, y in ((4, 10), (5, 9), (6, 9), (9, 7), (10, 7), (11, 6)):   # the tilted ring through the pivot
        px[x, y] = rgba((255, 240, 204))
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        px[x, y] = rgba((240, 204, 124))
    px[8, 8] = rgba((196, 150, 84))
    return img


def lump(rows, ramp, name, spots=(), edge=0.45):
    """An outlined, top-left-lit lump from a 16x16 mask (``#``): ink outline, ramp by diagonal, optional spots."""
    rng = random.Random(seed_for(name))
    mask = [[ch == "#" for ch in row] for row in rows]
    inside = lambda x, y: 0 <= x < S and 0 <= y < S and mask[y][x]
    img = new_img()
    px = img.load()
    cells = [(x, y) for y in range(S) for x in range(S) if mask[y][x]]
    lo = min(x + y for x, y in cells)
    hi = max(x + y for x, y in cells)
    for x, y in cells:
        if not all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            px[x, y] = rgba(shade(ramp[0], edge))
            continue
        t = 1.0 - (x + y - lo) / float(hi - lo) + (rng.random() - 0.5) * 0.22
        px[x, y] = rgba(pick(ramp, max(0.0, min(0.999, t))))
    for x, y, c in spots:
        px[x, y] = rgba(c)
    return img


def gen_methane_clathrate():
    """Neroland Core's raw clathrate, in Core's raw-item style: a small lump with a darker rim of its own hue (no
    ink outline), lit from the top-left; the amber bubbles are the methane."""
    rows = [
        "................",
        "................",
        "................",
        "......####......",
        ".....#######....",
        "....########....",
        "...##########...",
        "...##########...",
        "...##########...",
        "...#########....",
        "....########....",
        "....#######.....",
        "......####......",
        "................",
        "................",
        "................",
    ]
    spots = [(6, 6, AMBER[3]), (7, 6, AMBER[2]), (6, 7, AMBER[1]), (7, 7, AMBER[0]),
             (9, 9, AMBER[2]), (10, 9, AMBER[1]), (9, 10, AMBER[0]), (10, 6, AMBER[1]), (5, 9, AMBER[1]),
             (6, 4, (236, 244, 248)), (7, 4, (236, 244, 248)), (5, 5, (236, 244, 248))]
    return lump(rows, PALE_ICE, "methane_clathrate", spots, edge=0.62)


def gen_tholin_resin():
    rows = [
        "................",
        "................",
        ".......##.......",
        "......####......",
        ".....######.....",
        "....########....",
        "...##########...",
        "...##########...",
        "..############..",
        "..############..",
        "..############..",
        "...##########...",
        "....########....",
        "......####......",
        "................",
        "................",
    ]
    resin = [(104, 52, 20), (144, 78, 28), (182, 106, 40), (212, 138, 58), (236, 172, 88)]
    spots = [(6, 5, (255, 226, 160)), (5, 6, (255, 226, 160)), (5, 7, (246, 196, 116)), (9, 10, resin[3]),
             (10, 9, resin[3])]
    return lump(rows, resin, "tholin_resin", spots)


# The family's spawn-egg silhouette (tools/gen_textures.py _EGG_ROWS): row -> first and last column.
EGG_ROWS = {2: (7, 9), 3: (6, 10), 4: (6, 10), 5: (5, 11), 6: (5, 11), 7: (4, 12), 8: (4, 12), 9: (4, 12),
            10: (4, 12), 11: (4, 12), 12: (5, 11), 13: (5, 11), 14: (6, 10)}


def spawn_egg(name, base, spot, outline):
    """A spawn egg in the family style: base-coloured egg, accent spots, dark outline, top-left highlight."""
    rng = random.Random(seed_for(name))
    img = new_img()
    px = img.load()
    for y, (x0, x1) in EGG_ROWS.items():
        for x in range(x0, x1 + 1):
            edge = x in (x0, x1) or y - 1 not in EGG_ROWS or y + 1 not in EGG_ROWS
            px[x, y] = rgba(outline if edge else (spot if rng.random() < 0.32 else base))
    for x, y in ((7, 4), (8, 4), (6, 5)):
        px[x, y] = rgba(tuple(min(255, v + 40) for v in px[x, y][:3]))
    return img


ITEMS = {"methane_bucket": gen_methane_bucket, "titan_compass": gen_titan_compass, "tholin_resin": gen_tholin_resin,
         # carapace brown with amber spots; puff orange with kite-cream spots
         "methane_skimmer_spawn_egg": lambda: spawn_egg("methane_skimmer_spawn_egg", (78, 48, 24), (214, 150, 60),
                                                        (38, 22, 12)),
         "dune_drifter_spawn_egg": lambda: spawn_egg("dune_drifter_spawn_egg", (190, 118, 58), (238, 196, 138),
                                                     (92, 48, 22))}
# The clathrate ore and its raw chunk are Neroland Core content: --core-out writes them into Core's texture folder.
CORE = {"block/clathrate_ore.png": gen_clathrate_ore, "item/methane_clathrate.png": gen_methane_clathrate}


# --- sky ----------------------------------------------------------------------------------------------------
# Saturn carries its own colour (like Jupiter and Earth: the surface is the identity); the sun and the haze deck are
# luminance-first, so the sky profile tints them.
SATURN_SIZE = 256
SATURN_RADIUS = 0.40      # equatorial radius as a fraction of the quad's half-size (the rings need the rest)
SATURN_FLATTEN = 0.90     # polar / equatorial radius
SATURN_RING_OPEN = 0.26   # sine of the ring opening angle (about 15 degrees)
SATURN_ROLL_DEG = -12.0   # the whole system leans a little
SATURN_BANDS = ["#B9A06A", "#D9C48F", "#EBDDB0", "#CDB27A", "#F0E4BE", "#D6BE86", "#E6D4A2", "#C4A66E", "#DCC896",
                "#B89A66"]
# Rings in planet radii: (inner, outer, opacity, colour). C ring, B ring, the dark division, A ring.
SATURN_RINGS = [(1.24, 1.52, 0.30, "#8E7B60"), (1.52, 1.95, 0.92, "#ECDDB6"), (1.95, 2.03, 0.08, "#6E6048"),
                (2.03, 2.27, 0.70, "#CDBE9A")]


def _np():
    import numpy as np
    return np


def hexc(h):
    h = h.lstrip("#")
    return [int(h[i:i + 2], 16) / 255.0 for i in (0, 2, 4)]


def soft_noise(rng, size, base, octaves=4, gain=0.5, stretch=1.0):
    """Smooth 0..1 noise ``size`` x ``size``: random lattices blown up bicubically and summed. Not tileable."""
    np = _np()
    out = np.zeros((size, size), dtype=np.float32)
    amp, tot, f = 1.0, 0.0, base
    for _ in range(octaves):
        lat = (rng.random((max(2, int(f * stretch)), max(2, int(f)))) * 255).astype(np.uint8)
        out += amp * np.asarray(Image.fromarray(lat, "L").resize((size, size), Image.BICUBIC), dtype=np.float32) / 255.0
        tot += amp
        amp *= gain
        f *= 2
    return out / tot


def tile_field(rng, size, fx, fy, octaves=5, gain=0.55):
    """Smooth 0..1 noise that tiles on both axes: ``fx`` x ``fy`` lattice cells in the first octave."""
    np = _np()
    out = np.zeros((size, size), dtype=np.float32)
    amp, tot = 1.0, 0.0
    for _ in range(octaves):
        lat = rng.random((fy, fx)).astype(np.float32)
        xs = np.arange(size, dtype=np.float32) * fx / size
        ys = np.arange(size, dtype=np.float32) * fy / size
        x0, y0 = np.floor(xs).astype(int), np.floor(ys).astype(int)
        tx, ty = xs - x0, ys - y0
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        x1, y1 = (x0 + 1) % fx, (y0 + 1) % fy
        top = lat[y0][:, x0] * (1 - tx)[None, :] + lat[y0][:, x1] * tx[None, :]
        bot = lat[y1][:, x0] * (1 - tx)[None, :] + lat[y1][:, x1] * tx[None, :]
        out += amp * (top * (1 - ty)[:, None] + bot * ty[:, None])
        tot += amp
        amp *= gain
        fx, fy = fx * 2, fy * 2
    return out / tot


def to_image(rgb, alpha):
    np = _np()
    arr = np.concatenate([np.clip(rgb, 0, 1), np.clip(alpha, 0, 1)[..., None]], axis=-1)
    return Image.fromarray((arr * 255.0 + 0.5).astype(np.uint8), "RGBA")


def _grid(size):
    np = _np()
    ys, xs = np.mgrid[0:size, 0:size].astype(np.float32)
    c = (size - 1) / 2.0
    return (xs - c) / c, (ys - c) / c


def _ring_profile(rho, rng):
    """Opacity and colour of the ring plane at radius ``rho`` (planet radii), with fine ringlets."""
    np = _np()
    grooves = np.asarray(Image.fromarray((rng.random((1, 96)) * 255).astype(np.uint8), "L")
                         .resize((512, 1), Image.BILINEAR), dtype=np.float32)[0] / 255.0
    idx = np.clip(((rho - 1.2) / 1.1 * 511).astype(int), 0, 511)
    groove = 0.72 + 0.28 * grooves[idx]
    tau = np.zeros_like(rho)
    col = np.zeros(rho.shape + (3,), dtype=np.float32)
    for inner, outer, op, colour in SATURN_RINGS:
        edge = np.clip((rho - inner) / 0.025, 0, 1) * np.clip((outer - rho) / 0.025, 0, 1)
        tau = np.maximum(tau, edge * op)
        col = np.where(((rho >= inner) & (rho < outer))[..., None], np.asarray(hexc(colour), dtype=np.float32), col)
    gap = np.clip(np.abs(rho - 2.19) / 0.012, 0, 1)   # the thin gap near the outer edge
    return tau * groove * (0.35 + 0.65 * gap), col * (0.86 + 0.14 * groove)[..., None]


def gen_saturn(name="titan_saturn", out_size=SATURN_SIZE, oversample=3):
    """Saturn from Titan: a pale-gold banded, slightly flattened globe inside open rings. The back of the rings
    passes behind the globe, the front crosses it and drops a thin shadow on the cloud tops."""
    np = _np()
    size = out_size * oversample   # the rings are a fraction of a pixel thick at the top and bottom of their arc
    rng = np.random.default_rng(seed_for(name))
    u, v = _grid(size)
    th = math.radians(SATURN_ROLL_DEG)
    ur = u * math.cos(th) + v * math.sin(th)
    vr = -u * math.sin(th) + v * math.cos(th)
    rp = SATURN_RADIUS
    sx, sy = ur / rp, vr / (rp * SATURN_FLATTEN)
    e = np.sqrt(sx * sx + sy * sy)
    sz = np.sqrt(np.clip(1 - e * e, 0, 1))
    tilt = math.asin(SATURN_RING_OPEN)
    lat = np.arcsin(np.clip(sy * math.cos(tilt) - sz * math.sin(tilt), -1, 1))
    warp = soft_noise(rng, size, 3, 4, stretch=3.0) - 0.5
    pal = np.asarray([hexc(c) for c in SATURN_BANDS], dtype=np.float32)
    bf = np.clip((lat / math.pi + 0.5) * (len(pal) - 1) * 1.25 - 1.1 + warp * 0.5, 0, len(pal) - 1.001)
    i0 = np.floor(bf).astype(int)
    f = (bf - i0)[..., None]
    globe = pal[i0] * (1 - f) + pal[i0 + 1] * f
    globe *= (0.93 + 0.14 * soft_noise(rng, size, 10, 3, stretch=4.0))[..., None]
    globe *= (0.36 + 0.64 * np.clip(sz, 0, 1) ** 0.55)[..., None]                       # limb darkening
    globe *= np.clip(1.0 - 0.16 * (sx * 0.7 + sy * 0.5), 0.75, 1.15)[..., None]          # lit from the upper left
    globe_a = np.clip((1 - e) * rp * size / 2, 0, 1)

    rho = np.sqrt(sx * sx + (vr / (rp * SATURN_RING_OPEN)) ** 2)
    tau, ring_rgb = _ring_profile(rho, rng)
    ring_rgb = ring_rgb * np.clip(1.0 - 0.10 * sx, 0.85, 1.12)[..., None]
    # the ring shadow: the front arc again, a little higher up the globe
    rho_s = np.sqrt(sx * sx + ((vr + 0.045) / (rp * SATURN_RING_OPEN)) ** 2)
    tau_s, _ = _ring_profile(rho_s, np.random.default_rng(seed_for(name)))
    globe *= (1.0 - 0.45 * tau_s * (vr + 0.045 > 0))[..., None]

    back = tau * (vr <= 0)
    front = tau * (vr > 0)
    # back ring, then the globe over it, then the front ring over both (premultiplied "over")
    rgb = ring_rgb * back[..., None]
    a = back
    rgb = globe * globe_a[..., None] + rgb * (1 - globe_a)[..., None]
    a = globe_a + a * (1 - globe_a)
    rgb = ring_rgb * front[..., None] + rgb * (1 - front)[..., None]
    a = front + a * (1 - front)
    # average down premultiplied, then back to straight alpha (clear pixels keep a ring tone, so blur has no fringe)
    small = np.asarray(to_image(rgb, a).resize((out_size, out_size), Image.BOX), dtype=np.float32) / 255.0
    rgb, a = small[..., :3], small[..., 3]
    fill = np.asarray(hexc("#D8C8A0"), dtype=np.float32)
    rgb = np.where(a[..., None] > 1e-3, rgb / np.maximum(a, 1e-3)[..., None], fill)
    return to_image(rgb, a)


def gen_saturn_square(name="titan_saturn", size=SATURN_SIZE):
    """The flat variant for the square body style: a banded square with the rings as a bar across it."""
    np = _np()
    u, v = _grid(size)
    rp = SATURN_RADIUS
    pal = np.asarray([hexc(c) for c in SATURN_BANDS], dtype=np.float32)
    k = np.clip(((v / rp) * 0.5 + 0.5) * len(pal), 0, len(pal) - 1).astype(int)
    rgb = pal[k]
    body = (np.abs(u) <= rp) & (np.abs(v) <= rp)
    a = body.astype(np.float32)
    rho = np.abs(u) / rp
    bar = (np.abs(v - rp * 0.18) <= rp * 0.11) & (rho <= 2.27)
    for inner, outer, op, colour in SATURN_RINGS:
        zone = bar & (rho >= inner) & (rho < outer) & (op > 0.2)
        rgb = np.where(zone[..., None], np.asarray(hexc(colour), dtype=np.float32), rgb)
        a = np.where(zone, 1.0, a)
    front = bar & (rho < 1.0)
    rgb = np.where(front[..., None], np.asarray(hexc("#ECDDB6"), dtype=np.float32), rgb)
    shadow = body & (np.abs(v - rp * 0.18 + rp * 0.2) <= rp * 0.06)
    rgb = np.where(shadow[..., None], rgb * 0.62, rgb)
    return to_image(rgb, a)


def gen_sun(name="titan_sun", size=128):
    """The sun through the haze: no hard disc, a small bright core in a wide soft bloom."""
    np = _np()
    rng = np.random.default_rng(seed_for(name))
    u, v = _grid(size)
    r = np.sqrt(u * u + v * v)
    core = np.exp(-(r / 0.15) ** 2)
    bloom = 0.42 * np.exp(-(r / 0.48) ** 2)
    veil = 0.16 * np.clip(1 - r, 0, 1) ** 1.5
    mottle = 0.8 + 0.4 * soft_noise(rng, size, 5, 3)
    a = (1 - (1 - core * 0.96) * (1 - np.clip((bloom + veil) * mottle, 0, 1))) * np.clip((1 - r) / 0.12, 0, 1)
    return to_image(np.ones((size, size, 3), dtype=np.float32), a)


def gen_sun_square(name="titan_sun", size=128):
    np = _np()
    rng = np.random.default_rng(seed_for(name + "_square"))
    u, v = _grid(size)
    inside = ((np.abs(u) <= 0.22) & (np.abs(v) <= 0.22)).astype(np.float32)
    lum = 0.92 + 0.08 * soft_noise(rng, size, 12, 2)
    return to_image(np.stack([lum] * 3, axis=-1), inside)


def gen_haze(name="titan_haze", size=512):
    """The haze deck for ``cloudLayer``: long soft banks, tileable both ways. Neutral warm grey so the profile tints
    it; alpha is coverage and never opens into clear holes the way a broken cloud deck does."""
    np = _np()
    rng = np.random.default_rng(seed_for(name))
    banks = tile_field(rng, size, 3, 9)
    wisps = tile_field(rng, size, 5, 24, octaves=4)
    cover = np.clip((banks - 0.34) / 0.36, 0, 1)
    cover = cover * cover * (3 - 2 * cover)
    a = (0.26 + 0.52 * cover) * (0.82 + 0.18 * wisps)
    lum = 0.74 + 0.26 * (0.6 * banks + 0.4 * wisps)
    return to_image(np.stack([lum, lum * 0.97, lum * 0.92], axis=-1), a)


SKY = {"titan_saturn.png": gen_saturn, "titan_sun.png": gen_sun, "titan_haze.png": gen_haze,
       "square/titan_saturn.png": gen_saturn_square, "square/titan_sun.png": gen_sun_square}


# --- creature and villager skins ----------------------------------------------------------------------------
def faces(u, v, w, h, d):
    """Box UV: {face: (x, y, width, height)} for a cube of size w x h x d at texOffs(u, v). Face names follow the
    texture layout ('front' is the -Z face), the same convention as tools/gen_entity_skins.py."""
    w, h, d = int(math.ceil(w)), int(math.ceil(h)), int(math.ceil(d))
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


SIDES = ("front", "back", "left", "right")


class Sheet:
    """An entity sheet plus its glow twin: anything painted with ``glow=True`` is copied to the glow sheet."""

    def __init__(self, name, w=64, h=64):
        self.w, self.h = w, h
        self.img = Image.new("RGBA", (w, h), CLEAR)
        self.px = self.img.load()
        self.glow = Image.new("RGBA", (w, h), CLEAR)
        self.gpx = self.glow.load()
        self.rng = random.Random(seed_for(name))

    def put(self, x, y, c, glow=False):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[x, y] = rgba(c)
            if glow:
                self.gpx[x, y] = rgba(c)

    def rect(self, r, c, glow=False):
        x, y, w, h = r
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                self.put(xx, yy, c, glow)

    def dot(self, r, dx, dy, c, glow=False):
        if 0 <= dx < r[2] and 0 <= dy < r[3]:
            self.put(r[0] + dx, r[1] + dy, c, glow)

    def hline(self, r, row, c, glow=False, x0=0, x1=None):
        row = row if row >= 0 else r[3] + row
        for dx in range(x0, r[2] if x1 is None else x1):
            self.dot(r, dx, row, c, glow)

    def vline(self, r, col, c, glow=False, y0=0, y1=None):
        col = col if col >= 0 else r[2] + col
        for dy in range(y0, r[3] if y1 is None else y1):
            self.dot(r, col, dy, c, glow)

    def noise(self, r, palette, grain=0.4):
        """Speckle a face: the first colour dominates, the rest break it up."""
        x, y, w, h = r
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                self.put(xx, yy, self.rng.choice(palette) if self.rng.random() < grain else palette[0])

    def cube(self, u, v, w, h, d, palette, grain=0.4, light=None, dark=None):
        """Paint all six faces of a box: lit top, shadowed underside, a lit top row and a dark foot row on the sides."""
        f = faces(u, v, w, h, d)
        light = light or shade(palette[0], 1.22)
        dark = dark or shade(palette[0], 0.66)
        for name, r in f.items():
            if name == "top":
                self.noise(r, [mix(palette[0], light, 0.45)] + list(palette[1:]), grain * 0.6)
            elif name == "bottom":
                self.noise(r, [mix(palette[0], dark, 0.55)] + list(palette[1:]), grain * 0.6)
            else:
                self.noise(r, list(palette), grain)
                if r[3] > 2:
                    for dx in range(r[2]):
                        self.put(r[0] + dx, r[1], mix(self.px[r[0] + dx, r[1]][:3], light, 0.4))
                        self.put(r[0] + dx, r[1] + r[3] - 1, mix(self.px[r[0] + dx, r[1] + r[3] - 1][:3], dark, 0.5))
        return f


# The alien villager sheet (64x64), the islands every culture skin shares (tools/gen_entity_skins.py VILLAGER).
VILLAGER = dict(head=(0, 28, 8, 8, 8), body=(0, 0, 8, 12, 4), crystal=(44, 0, 2, 5, 2), arm=(44, 8, 2, 11, 4),
                leg=(44, 24, 3, 10, 4))
# Hazeborn: haze-orange robe over dusk-brown insulation, frost-rimed seams, an amber breather.
HAZE = dict(skin=(138, 116, 104), skin_d=(108, 88, 80), skin_l=(166, 144, 130),
            robe=(198, 120, 54), robe_d=(160, 90, 40), robe_l=(224, 152, 84),
            dusk=(98, 60, 38), dusk_d=(70, 42, 28), dusk_l=(126, 82, 52),
            rime=(214, 228, 234), rime_d=(160, 184, 198), gear=(52, 46, 48), gear_l=(88, 80, 82),
            amber=(244, 170, 60), amber_l=(255, 222, 140), amber_d=(176, 104, 34))


def hazeborn():
    """Titan's villager culture. Padded dusk-brown hood with a frost-rimed face opening, amber eyes, a dark breather
    mask with an amber canister, haze-orange quilted robe under an insulated yoke, rimed cuffs, hem and boots, and
    an amber methane lamp on the shoulder. Glow sheet: eyes, breather canister, belt clasp, lamp."""
    sh = Sheet("alien_villager_hazeborn")
    P = HAZE
    quilt = [P["dusk"], P["dusk_d"], P["dusk_l"]]
    robe = [P["robe"], P["robe_d"], P["robe_l"]]
    # head: the hood covers everything but the face
    head = sh.cube(*VILLAGER["head"], quilt, grain=0.35, light=P["dusk_l"], dark=P["dusk_d"])
    for name in ("top", "left", "right", "back"):
        r = head[name]
        for dy in range(2, r[3], 3):          # quilting seams
            sh.hline(r, dy, P["dusk_d"])
        for _ in range(3):                     # frost flecks
            sh.dot(r, sh.rng.randrange(r[2]), sh.rng.randrange(r[3]), P["rime_d"])
    sh.hline(head["top"], -1, P["rime"])       # rime along the hood's front edge
    f = head["front"]
    sh.rect((f[0] + 1, f[1] + 1, 6, 7), P["skin"])
    sh.noise((f[0] + 1, f[1] + 1, 6, 4), [P["skin"], P["skin_d"], P["skin_l"]], 0.35)
    sh.hline(f, 0, P["rime"])
    sh.vline(f, 0, P["rime_d"], y0=1)
    sh.vline(f, -1, P["rime_d"], y0=1)
    sh.dot(f, 0, 1, P["rime"])
    sh.dot(f, 7, 1, P["rime"])
    sh.hline(f, 2, P["skin_d"], x0=1, x1=7)   # brow shadow
    for ex in (1, 5):                          # amber eyes, two wide, in dark sockets
        sh.dot(f, ex, 3, P["amber"], glow=True)
        sh.dot(f, ex + 1, 3, P["amber_l"], glow=True)
    sh.rect((f[0] + 1, f[1] + 5, 6, 3), P["gear"])   # breather mask
    sh.hline(f, 5, P["gear_l"], x0=1, x1=7)
    sh.dot(f, 3, 6, P["amber_l"], glow=True)          # canister
    sh.dot(f, 4, 6, P["amber"], glow=True)
    sh.dot(f, 3, 7, P["amber"], glow=True)
    sh.dot(f, 4, 7, P["amber_d"], glow=True)
    sh.dot(f, 1, 6, P["gear_l"])
    sh.dot(f, 6, 6, P["gear_l"])
    for name in ("left", "right"):             # mask strap round the hood
        sh.hline(head[name], 6, P["gear"])
    sh.hline(head["back"], 6, P["gear"])
    # body: quilted robe, insulated yoke, belt, rimed hem
    body = sh.cube(*VILLAGER["body"], robe, grain=0.4, light=P["robe_l"], dark=P["robe_d"])
    for name in SIDES:
        r = body[name]
        sh.rect((r[0], r[1], r[2], 3), P["dusk"])
        sh.noise((r[0], r[1], r[2], 3), quilt, 0.4)
        sh.hline(r, 3, P["rime"])
        for dx in range(0, r[2], 2):
            sh.dot(r, dx, 3, P["rime_d"])
        for dx in range(1, r[2], 3):           # robe quilting: short vertical stitches
            sh.vline(r, dx, P["robe_d"], y0=4, y1=7)
            sh.vline(r, dx, P["robe_d"], y0=9, y1=10)
        sh.hline(r, 7, P["gear"])
        sh.hline(r, 8, P["dusk_d"])
        sh.hline(r, -2, P["rime_d"])
        sh.hline(r, -1, P["rime"])
    r = body["front"]
    sh.dot(r, 3, 7, P["amber_l"], glow=True)   # belt clasp
    sh.dot(r, 4, 7, P["amber"], glow=True)
    sh.vline(r, 2, P["gear_l"], y0=0, y1=3)    # breather hose down to the yoke
    sh.rect(body["top"], P["dusk_l"])
    sh.noise(body["top"], [P["dusk_l"], P["dusk"], P["rime_d"]], 0.3)
    # arms: insulated sleeves, an orange band, rimed cuffs, dark mitts
    arm = sh.cube(*VILLAGER["arm"], quilt, grain=0.35, light=P["dusk_l"], dark=P["dusk_d"])
    for name in SIDES:
        r = arm[name]
        sh.hline(r, 3, P["robe"])
        sh.hline(r, 4, P["robe_d"])
        sh.hline(r, 8, P["rime"])
        sh.rect((r[0], r[1] + 9, r[2], 2), P["gear"])
        sh.hline(r, 9, P["gear_l"])
    sh.rect(arm["bottom"], P["gear"])
    # legs: dusk-brown wraps, dark boots with a rime line
    leg = sh.cube(*VILLAGER["leg"], [P["dusk_d"], P["dusk"], P["dusk_d"]], grain=0.3, light=P["dusk"],
                  dark=shade(P["dusk_d"], 0.7))
    for name in SIDES:
        r = leg[name]
        sh.hline(r, 0, P["robe_d"])
        sh.rect((r[0], r[1] + r[3] - 3, r[2], 3), P["gear"])
        sh.hline(r, -3, P["rime"])
        sh.hline(r, -1, shade(P["gear"], 0.7))
    sh.rect(leg["bottom"], shade(P["gear"], 0.7))
    # shoulder lamp: a dark cage round an amber methane flame
    lamp = sh.cube(*VILLAGER["crystal"], [P["gear"], P["gear_l"]], grain=0.3)
    for name in SIDES:
        r = lamp[name]
        sh.dot(r, 0, 1, P["amber_l"], glow=True)
        sh.dot(r, 1, 1, P["amber"], glow=True)
        sh.dot(r, 0, 2, P["amber"], glow=True)
        sh.dot(r, 1, 2, P["amber_d"], glow=True)
        sh.hline(r, 4, P["rime_d"])
    sh.rect(lamp["top"], P["amber_l"], glow=True)
    return sh


# Titan creatures. Islands as the models declare them (world/planet/titan/client/*Model.java), both sheets 64x64.
SKIMMER = dict(body=(0, 0, 10, 2, 14), head=(0, 16, 6, 2, 4), vane=(24, 16, 8, 4, 1), leg=(0, 24, 1, 12, 1),
               pad=(8, 24, 3, 1, 3))
DRIFTER = dict(puff=(0, 0, 10, 10, 10), kite=(0, 20, 14, 1, 14), tendril=(0, 36, 1, 8, 1))
SHELL = dict(base=(78, 48, 24), dark=(54, 32, 18), light=(104, 66, 30), ridge=(150, 98, 40), spot=(214, 150, 60),
             eye=(250, 226, 160), vane=(226, 140, 62), vane_l=(246, 184, 104), rib=(140, 78, 32))
PUFF = dict(base=(190, 118, 58), dark=(160, 92, 42), light=(212, 142, 80), tuft=(236, 176, 112), deep=(124, 70, 32),
            kite=(238, 196, 138), band=(214, 152, 90), spar=(112, 64, 30), limb=(58, 36, 22), eye=(34, 22, 16))


def methane_skimmer():
    """Methane Skimmer: a flat dark amber-brown carapace (head end at the top of the island) with a pale centre
    ridge, cross seams and two amber spots, a small head with wide-set pale eyes, an orange ribbed dorsal vane,
    thin dark legs that frost over towards the foot, and pale frosted pads."""
    sh = Sheet("methane_skimmer")
    P = SHELL
    shell = [P["base"], P["dark"], P["light"]]
    body = sh.cube(*SKIMMER["body"], shell, grain=0.35, light=P["light"], dark=P["dark"])
    top = body["top"]
    for dy in range(top[3]):
        for dx in range(top[2]):
            ex, ey = (dx - 4.5) / 5.6, (dy - 6.5) / 7.8
            if ex * ex + ey * ey > 1.0:             # shade the corners so the slab reads as an oval
                sh.dot(top, dx, dy, P["dark"])
    for dy in (3, 6, 9, 12):                         # cross seams
        sh.hline(top, dy, P["dark"], x0=1, x1=9)
    sh.vline(top, 4, P["ridge"], y0=1, y1=13)        # centre ridge, two wide
    sh.vline(top, 5, shade(P["ridge"], 0.82), y0=1, y1=13)
    for dx, dy in ((2, 4), (7, 4), (2, 10), (7, 10)):
        sh.dot(top, dx, dy, P["spot"])
    sh.rect(body["bottom"], P["dark"])
    for name in SIDES:                               # a rime line where the shell meets the liquid
        sh.hline(body[name], -1, FROST[0])
        for dx in range(0, body[name][2], 3):
            sh.dot(body[name], dx, 1, FROST_EDGE)
    head = sh.cube(*SKIMMER["head"], shell, grain=0.3, light=P["light"], dark=P["dark"])
    sh.hline(head["top"], 0, P["light"])
    sh.vline(head["top"], 2, P["ridge"], y0=1)
    sh.vline(head["top"], 3, shade(P["ridge"], 0.82), y0=1)
    f = head["front"]
    sh.rect(f, P["dark"])
    sh.dot(f, 0, 0, P["eye"])
    sh.dot(f, 5, 0, P["eye"])
    sh.dot(f, 0, 1, P["spot"])
    sh.dot(f, 5, 1, P["spot"])
    sh.hline(f, 1, P["base"], x0=2, x1=4)
    for name in ("left", "right"):
        sh.dot(head[name], 0 if name == "right" else head[name][2] - 1, 0, P["eye"])
    vane = faces(*SKIMMER["vane"])
    for name in ("front", "back"):
        r = vane[name]
        for dy in range(r[3]):
            for dx in range(r[2]):
                sh.dot(r, dx, dy, mix(P["vane_l"], P["vane"], dy / 3.0))
        for dx in (0, 2, 5, 7):                      # ribs
            sh.vline(r, dx, P["rib"])
        sh.hline(r, 0, P["vane_l"], x0=1, x1=7)
        sh.hline(r, 3, P["rib"])
    for name in ("left", "right", "top", "bottom"):
        sh.rect(vane[name], P["rib"])
    leg = sh.cube(*SKIMMER["leg"], [P["dark"], P["base"]], grain=0.3)
    for name in SIDES:
        r = leg[name]
        sh.dot(r, 0, 0, P["light"])
        sh.dot(r, 0, 6, P["ridge"])                  # knee
        sh.dot(r, 0, 9, FROST_EDGE)
        sh.dot(r, 0, 10, FROST[0])
        sh.dot(r, 0, 11, FROST[1])
    sh.rect(leg["top"], P["light"])
    sh.rect(leg["bottom"], FROST[1])
    pad = sh.cube(*SKIMMER["pad"], [FROST[1], FROST[0], FROST[2]], grain=0.45, light=FROST[2], dark=FROST_EDGE)
    sh.dot(pad["top"], 1, 1, P["base"])              # where the leg meets the pad
    sh.rect(pad["bottom"], FROST_EDGE)
    sh.dot(pad["bottom"], 1, 1, AMBER[1])
    for name in SIDES:
        sh.rect(pad[name], FROST[0])
    return sh


def dune_drifter():
    """Dune Drifter: a tholin-orange puffball, shaded at the corners so the cube reads round, with pale tufts and
    two small dark eyes; a paler kite membrane banded in diamonds with dark spars; dark tendrils with amber tips."""
    sh = Sheet("dune_drifter")
    P = PUFF
    puff = sh.cube(*DRIFTER["puff"], [P["base"], P["dark"], P["light"]], grain=0.5, light=P["light"], dark=P["dark"])
    for name, r in puff.items():
        for dy in range(r[3]):
            for dx in range(r[2]):
                ex, ey = (dx - 4.5) / 5.0, (dy - 4.5) / 5.0
                d = ex * ex + ey * ey
                if d > 1.45:
                    sh.dot(r, dx, dy, P["deep"])
                elif d > 1.05 and sh.rng.random() < 0.7:
                    sh.dot(r, dx, dy, P["dark"])
        for _ in range(6):                           # tufts
            dx, dy = sh.rng.randrange(1, 9), sh.rng.randrange(1, 9)
            sh.dot(r, dx, dy, P["tuft"])
            sh.dot(r, dx, dy + 1, P["light"])
    f = puff["front"]
    for ex in (2, 6):                                # eyes: two wide, a glint on the inner pixel
        sh.dot(f, ex, 4, P["eye"])
        sh.dot(f, ex + 1, 4, P["eye"])
        sh.dot(f, ex, 5, P["eye"])
        sh.dot(f, ex + 1, 5, P["eye"])
        sh.dot(f, ex, 4, GOLD)
    top = puff["top"]
    sh.rect((top[0] + 4, top[1] + 4, 2, 2), P["spar"])   # the stalk up to the kite
    bot = puff["bottom"]
    for dy in range(bot[3]):
        for dx in range(bot[2]):
            if sh.px[bot[0] + dx, bot[1] + dy][:3] not in (P["deep"],):
                sh.dot(bot, dx, dy, mix(sh.px[bot[0] + dx, bot[1] + dy][:3], P["deep"], 0.35))
    kite = faces(*DRIFTER["kite"])
    for name in ("top", "bottom"):
        r = kite[name]
        for dy in range(14):
            for dx in range(14):
                ring = int(abs(dx - 6.5) + abs(dy - 6.5))
                c = P["band"] if ring % 4 >= 2 else P["kite"]
                if name == "bottom":
                    c = shade(c, 0.86)
                if sh.rng.random() < 0.12:
                    c = shade(c, 0.94)
                sh.dot(r, dx, dy, c)
        for i in range(14):                          # spars: the cross and the rim
            for dx, dy in ((6, i), (7, i), (i, 6), (i, 7)):
                sh.dot(r, dx, dy, P["spar"] if (dx in (6, 7) and dy in (6, 7)) or i % 2 == 0 else shade(P["spar"], 1.25))
        for i in range(14):
            for dx, dy in ((i, 0), (i, 13), (0, i), (13, i)):
                sh.dot(r, dx, dy, shade(P["band"], 0.8))
    for name in SIDES:
        sh.rect(kite[name], shade(P["band"], 0.8))
        for dx in range(0, kite[name][2], 3):
            sh.dot(kite[name], dx, 0, P["spar"])
    ten = sh.cube(*DRIFTER["tendril"], [P["limb"], shade(P["limb"], 1.35)], grain=0.3)
    for name in SIDES:
        r = ten[name]
        sh.dot(r, 0, 0, P["deep"])
        sh.dot(r, 0, 3, shade(P["limb"], 1.6))
        sh.dot(r, 0, 6, AMBER[1])
        sh.dot(r, 0, 7, AMBER[2])
    sh.rect(ten["top"], P["deep"])
    sh.rect(ten["bottom"], AMBER[2])
    return sh


# name -> (painter, sub-folder under textures/entity, glow sheet?)
ENTITIES = {
    "alien_villager_hazeborn": (hazeborn, "", True),
    "methane_skimmer": (methane_skimmer, "titan", False),
    "dune_drifter": (dune_drifter, "titan", False),
}


# --- output -------------------------------------------------------------------------------------------------
def rel(path):
    try:
        return os.path.relpath(path, REPO_ROOT)
    except ValueError:
        return path


def save(make, path, force, optimize=False, namespace="nerospace"):
    if os.path.exists(path) and not force:
        print("  keep   %s (exists; --force to overwrite)" % rel(path))
        return False
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if os.path.basename(os.path.dirname(path)) == "block":
        save_block(make(), path, namespace)  # the Neroland block style, applied once and marked
    else:
        make().save(path, optimize=optimize)
    print("  wrote  %s" % rel(path))
    return True


def save_json(doc, path, force):
    if os.path.exists(path) and not force:
        print("  keep   %s (exists; --force to overwrite)" % rel(path))
        return False
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(doc, fh, indent=2)
        fh.write("\n")
    print("  wrote  %s" % rel(path))
    return True


SECTIONS = ("block", "fluid", "item", "sky", "entity", "core")


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--force", action="store_true", help="overwrite the Titan assets this script owns")
    ap.add_argument("--out", help="render into this directory instead of the mod's assets")
    ap.add_argument("--only", help="comma-separated sections: " + ", ".join(SECTIONS))
    ap.add_argument("--core-out", help="write the Neroland Core textures (clathrate ore, raw clathrate) into this "
                    "textures folder, e.g. ../neroland-core/common/src/main/resources/assets/nerolandcore/textures; "
                    "with --out they go to DIR/core instead")
    ap.add_argument("--multiloader", "--common", action="store_true", help="accepted for genAssets; always on")
    args = ap.parse_args(argv)
    only = set(args.only.split(",")) if args.only else set(SECTIONS)
    unknown = only - set(SECTIONS)
    if unknown:
        ap.error("unknown section(s): " + ", ".join(sorted(unknown)))
    force = args.force or bool(args.out)
    tex = args.out if args.out else os.path.join(ASSETS, "textures")

    if "block" in only:
        print("gen_titan_art: blocks")
        for name, make in BLOCKS.items():
            save(make, os.path.join(tex, "block", name + ".png"), force)
    if "fluid" in only:
        print("gen_titan_art: methane fluid")
        save(gen_methane_still, os.path.join(tex, "block", "methane_still.png"), force)
        save_json(mcmeta(STILL_FRAMETIME, True), os.path.join(tex, "block", "methane_still.png.mcmeta"), force)
        save(gen_methane_flow, os.path.join(tex, "block", "methane_flow.png"), force)
        save_json(mcmeta(FLOW_FRAMETIME, False), os.path.join(tex, "block", "methane_flow.png.mcmeta"), force)
    if "item" in only:
        print("gen_titan_art: items")
        for name, make in ITEMS.items():
            save(make, os.path.join(tex, "item", name + ".png"), force)
    if "sky" in only:
        try:
            _np()
        except ModuleNotFoundError:
            print("gen_titan_art: numpy not installed; skipping the sky textures (pip install numpy).")
        else:
            print("gen_titan_art: sky")
            for name, make in SKY.items():
                save(make, os.path.join(tex, "sky", *name.split("/")), force, optimize=True)
    core = os.path.join(args.out, "core") if args.out else args.core_out
    if core and (not args.only or "core" in only):
        print("gen_titan_art: Neroland Core textures")
        for name, make in CORE.items():
            save(make, os.path.join(core, *name.split("/")), force, namespace="nerolandcore")
    if "entity" in only:
        print("gen_titan_art: creature skins")
        for name, (paint, folder, has_glow) in ENTITIES.items():
            base = os.path.join(tex, "entity", folder, name) if folder else os.path.join(tex, "entity", name)
            save(lambda: paint().img, base + ".png", force)
            if has_glow:
                save(lambda: paint().glow, base + "_glow.png", force)
    return 0


if __name__ == "__main__":
    sys.exit(main())
