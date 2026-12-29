#!/usr/bin/env python3
"""
Solar-system art generator: the blocks, sky bodies, map icons, compasses and suit linings of the nine worlds added
beside Titan (Mercury, Venus, Jupiter, Saturn, Uranus, Neptune, Pluto, Ganymede, Callisto), and their Neroland Core
ores.

Everything is produced here from each world's own palette, so the art can be re-rendered:

* ``textures/block/*.png``   16x16, opaque: per world its crust, surface, accent and bricks (ids below, the same as the
  WORLDS table in tools/gen_solar_system.py).
* ``textures/sky/solar_<id>.png`` (64x64 globe), ``textures/sky/square/solar_<id>.png`` (64x64, the flat square body
  style: the same surface on a hard-edged square, no lighting) and ``textures/gui/planet/<id>.png`` (32x32 icon).
* ``textures/gui/planet/<id>.png`` for the worlds whose sky bodies come from tools/gen_sky_textures.py (section
  ``gui_extra``): home, luna, mars, greenxertz, cindara, glacira, nyxara, europa, titan (32x32 icons in the same
  style), ``station.png`` (32x32, not a globe) and ``sun.png`` (48x48, the only one with soft alpha).
* ``textures/item/<id>_compass.png`` (the destination-compass case with the world's own face), ``acid_lining.png``
  and ``pressure_lining.png`` (the lining-sheet family of rad_lining).
* Neroland Core (``--core-out``): ``block/<ore>.png`` on the world's crust and ``item/<raw>.png`` for cinnabar
  (Mercury), tesserite (Venus), jovium (Jupiter), cronium (Saturn), caelite (Uranus), abyssite (Neptune), charonite
  (Pluto), ganymedite (Ganymede) and callistite (Callisto).

Material identities
    Mercury   charcoal scorched basalt with rust burns, bleached baked regolith, amber impact glass
    Venus     olive-brown basalt stained with sulfur, cracked sulfuric-yellow crust, brassy pyrite sand
    Jupiter   dark bronze metallic deck, cream and ochre cloud bands, a red storm-eye stone
    Saturn    pale gold ice, ring-lane dust stone, amber haze rock
    Uranus    pale cyan ice, teal slate, bright cyan cloudstone
    Neptune   deep blue ice, wind-ridged blue stone, near-black storm basalt
    Pluto     polygonal nitrogen ice, red tholin under frost, dark red-brown rock
    Ganymede  neutral grey ice, grooved lanes, dark rock with bright ice specks
    Callisto  dark dirty-brown ice with frost flecks, cratered regolith, umber rock

Deterministic: every noise body is seeded from the md5 of the asset name and the sky bodies are box-filtered here (no
resampling filter), so a re-render is byte-identical. Standard library and Pillow only.
ADDITIVE-ONLY like the other generators: an existing file is kept unless ``--force`` is passed.

Usage
    python3 tools/gen_solar_art.py                  # fill in whatever is missing (mod and Core)
    python3 tools/gen_solar_art.py --force          # re-render every asset this script owns
    python3 tools/gen_solar_art.py --out DIR        # render everything into DIR instead (review; Core into DIR/core)
    python3 tools/gen_solar_art.py --only block,sky # sections: block, item, sky, gui, gui_extra, core
    python3 tools/gen_solar_art.py --core-out DIR   # Neroland Core's textures folder (default: the sibling checkout
                                                    #   ../neroland-core/common/src/main/resources/assets/nerolandcore/textures)
"""
import argparse
import hashlib
import math
import os
import random
import sys

try:
    from PIL import Image
except ModuleNotFoundError:
    print("gen_solar_art: Pillow not installed; skipping (pip install pillow).")
    sys.exit(0)

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from neroland_style import save_block  # noqa: E402

REPO_ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(REPO_ROOT, "common", "src", "main", "resources", "assets", "nerospace")
CORE_DEFAULT = os.path.join(os.path.dirname(REPO_ROOT), "neroland-core", "common", "src", "main", "resources",
                            "assets", "nerolandcore", "textures")
CLEAR = (0, 0, 0, 0)
S = 16
TAU = 2.0 * math.pi

# id -> (crust, surface, accent, bricks, ore, raw). Block ids match tools/gen_solar_system.py.
WORLDS = {
    "mercury": ("scorched_basalt", "sunbaked_regolith", "caloris_glass", "scorched_bricks", "cinnabar_ore",
                "raw_cinnabar"),
    "venus": ("venus_basalt", "acid_crust", "pyrite_sand", "pyrite_bricks", "tesserite_ore", "raw_tesserite"),
    "jupiter": ("metallic_hydrogen", "ammonia_cloudstone", "red_spot_stone", "band_bricks", "jovium_ore",
                "raw_jovium"),
    "saturn": ("saturn_ice", "ring_dust_stone", "gold_haze_rock", "ring_bricks", "cronium_ore", "raw_cronium"),
    "uranus": ("uranus_ice", "methane_slate", "cyan_cloudstone", "cyan_bricks", "caelite_ore", "raw_caelite"),
    "neptune": ("neptune_ice", "wind_ridge_stone", "dark_storm_basalt", "storm_bricks", "abyssite_ore",
                "raw_abyssite"),
    "pluto": ("nitrogen_ice", "tholin_frost", "pluto_rock", "nitrogen_bricks", "charonite_ore", "raw_charonite"),
    "ganymede": ("ganymede_ice", "grooved_terrain", "ganymede_rock", "groove_bricks", "ganymedite_ore",
                 "raw_ganymedite"),
    "callisto": ("callisto_ice", "crater_regolith", "callisto_rock", "crater_bricks", "callistite_ore",
                 "raw_callistite"),
}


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


def clamp(t, lo=0.0, hi=1.0):
    return lo if t < lo else (hi if t > hi else t)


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


# --- palettes (dark -> light) -------------------------------------------------------------------------------
# Mercury: charcoal basalt burnt rusty, bleached regolith, amber impact glass.
M_BASALT = [(40, 35, 34), (52, 45, 42), (64, 55, 50), (78, 66, 59), (98, 83, 72)]
M_RUST = [(104, 50, 30), (140, 66, 34)]
M_REG = [(150, 118, 94), (170, 136, 108), (188, 154, 124), (204, 172, 142), (224, 196, 168)]
M_GLASS = [(58, 22, 14), (98, 38, 18), (146, 64, 22), (196, 102, 34), (236, 152, 66)]
M_GLINT = (255, 216, 150)
# Venus: olive-brown basalt, sulfuric crust, brassy pyrite.
V_BASALT = [(52, 40, 26), (66, 52, 32), (82, 64, 38), (98, 78, 46), (120, 98, 60)]
V_SULFUR = [(168, 132, 34), (206, 172, 52), (236, 208, 88)]
V_CRUST = [(158, 122, 24), (188, 150, 32), (212, 178, 46), (230, 200, 68), (246, 224, 112)]
V_ETCH = (98, 70, 14)
V_ACID = (170, 186, 54)
V_PYRITE = [(118, 90, 36), (152, 120, 48), (186, 152, 64), (214, 184, 88), (240, 216, 124)]
V_GLINT = (255, 246, 190)
# Jupiter: dark bronze metal deck, cream and ochre cloud, red storm stone.
J_METAL = [(46, 41, 44), (64, 57, 58), (86, 75, 72), (114, 99, 90), (150, 132, 116)]
J_SHEEN = (226, 210, 184)
J_CLOUD = [(168, 118, 74), (198, 150, 100), (224, 190, 142), (240, 220, 184), (250, 240, 220)]
J_RED = [(104, 32, 20), (142, 48, 26), (178, 68, 34), (208, 96, 50), (234, 138, 84)]
# Saturn: pale gold ice, ring-lane dust, amber haze rock.
S_ICE = [(164, 140, 90), (188, 166, 114), (206, 188, 138), (224, 208, 164), (242, 230, 196)]
S_CRACK = (126, 104, 62)
S_RING = [(124, 110, 88), (150, 134, 106), (174, 158, 128), (196, 182, 152), (220, 208, 180)]
S_GAP = (86, 74, 58)
S_HAZE = [(146, 98, 32), (180, 128, 44), (208, 158, 60), (230, 188, 90), (246, 216, 134)]
# Uranus: pale cyan ice, teal slate, bright cyan cloud.
U_ICE = [(112, 182, 192), (140, 202, 210), (166, 220, 224), (192, 234, 236), (222, 247, 247)]
U_CRACK = (72, 142, 156)
U_SLATE = [(30, 70, 80), (40, 88, 98), (52, 106, 116), (68, 126, 134), (94, 152, 158)]
U_CLOUD = [(58, 160, 176), (88, 190, 202), (126, 214, 220), (172, 234, 236), (224, 249, 249)]
# Neptune: deep blue ice, wind-ridged blue stone, storm basalt.
N_ICE = [(16, 36, 100), (24, 52, 128), (34, 70, 158), (48, 92, 188), (80, 128, 218)]
N_CRACK = (8, 20, 64)
N_STONE = [(22, 30, 66), (32, 44, 88), (44, 60, 110), (60, 80, 136), (90, 114, 170)]
N_BASALT = [(10, 13, 28), (15, 20, 40), (22, 29, 56), (32, 42, 76), (48, 62, 104)]
N_FOAM = (152, 184, 232)
# Pluto: nitrogen ice, red tholin, dark red-brown rock.
P_ICE = [(170, 184, 206), (194, 206, 222), (214, 224, 236), (232, 238, 245), (248, 250, 252)]
P_TROUGH = (132, 144, 176)
P_BLUSH = (222, 196, 196)
P_THOLIN = [(92, 42, 34), (120, 56, 42), (146, 72, 52), (172, 92, 66), (198, 118, 88)]
P_ROCK = [(50, 30, 30), (66, 40, 38), (82, 50, 46), (100, 62, 56), (124, 82, 72)]
# Ganymede: neutral grey ice, grooved lanes, dark rock.
G_ICE = [(104, 110, 118), (124, 130, 138), (144, 150, 158), (166, 172, 178), (194, 200, 204)]
G_CRACK = (70, 76, 86)
G_LANE = [(72, 78, 86), (92, 98, 106), (112, 118, 126), (136, 142, 148), (166, 172, 176)]
G_ROCK = [(48, 45, 46), (62, 57, 56), (76, 70, 67), (92, 85, 80), (114, 106, 99)]
G_SPECK = (206, 212, 216)
# Callisto: dark dirty ice, dusty cratered regolith, umber rock.
C_ICE = [(54, 43, 36), (70, 57, 46), (88, 72, 58), (106, 88, 72), (130, 111, 93)]
C_FROST = (198, 190, 176)
C_REG = [(82, 64, 48), (100, 80, 60), (118, 96, 74), (138, 115, 90), (164, 141, 114)]
C_ROCK = [(36, 29, 26), (48, 39, 34), (60, 49, 42), (74, 61, 52), (94, 78, 66)]

# Ores: (dark, body, light, bright, glint). Kept apart from each other and from Core's existing ores.
ORE = {
    "cinnabar": [(104, 14, 12), (172, 28, 20), (224, 50, 28), (255, 104, 62), (255, 188, 156)],      # vermilion
    "tesserite": [(100, 72, 18), (166, 126, 34), (220, 178, 58), (250, 226, 118), (255, 250, 204)],  # brassy gold
    "jovium": [(88, 28, 10), (150, 54, 16), (204, 88, 26), (238, 134, 54), (255, 202, 140)],         # rusty orange
    "cronium": [(120, 84, 24), (190, 150, 58), (236, 204, 104), (255, 238, 168), (255, 252, 228)],   # pale gold
    "caelite": [(6, 62, 70), (14, 122, 124), (36, 186, 176), (126, 238, 222), (236, 255, 250)],      # teal
    "abyssite": [(34, 16, 100), (72, 44, 172), (118, 90, 232), (178, 160, 255), (238, 232, 255)],    # violet-blue
    "charonite": [(112, 26, 64), (190, 58, 104), (238, 106, 146), (255, 172, 196), (255, 236, 242)],  # rose
    "ganymedite": [(40, 46, 58), (80, 90, 106), (124, 136, 152), (182, 192, 204), (240, 244, 248)],   # steel
    "callistite": [(64, 34, 22), (116, 66, 42), (166, 104, 70), (212, 150, 108), (255, 214, 176)],   # copper-brown
}
PATINA = (88, 164, 142)   # callistite's verdigris
INK = (22, 26, 36)
METAL_L, METAL_D = (160, 176, 210), (28, 32, 44)
NEEDLE, NEEDLE_TOP = (240, 240, 250), (220, 220, 230)


# --- block toolkit ------------------------------------------------------------------------------------------
def stone_body(name, ramp, cells=4, grain=0.2, contrast=1.7):
    """A chunky tileable stone body: low-frequency patches picked off ``ramp`` with a little per-pixel grain."""
    rng = random.Random(seed_for(name))
    field = tile_noise(rng, S, S, cells, cells, 3)
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            t = (field[y][x] - 0.5) * contrast + 0.5 + (rng.random() - 0.5) * grain
            px[x, y] = rgba(pick(ramp, clamp(t, 0.0, 0.999)))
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


def pit(px, cx, cy, r, dark, floor, lite):
    """A small crater lit from the top-left: the near wall in shadow, the far wall lit, a dim floor."""
    for dy in range(-r, r + 1):
        for dx in range(-r, r + 1):
            d = math.hypot(dx, dy)
            if d > r + 0.3:
                continue
            s = (dx + dy) / (2.0 * r)
            if d > r - 0.7:
                c = dark if s < -0.2 else (lite if s > 0.2 else floor)
            else:
                c = floor
            px[(cx + dx) % S, (cy + dy) % S] = rgba(c)


def spread(rng, count, gap):
    """``count`` tile positions at least ``gap`` apart (wrapped), so features never clump."""
    pts = []
    tries = 0
    while len(pts) < count and tries < 400:
        tries += 1
        x, y = rng.randrange(S), rng.randrange(S)
        if all(min(abs(x - a), S - abs(x - a)) + min(abs(y - b), S - abs(y - b)) >= gap for a, b in pts):
            pts.append((x, y))
    return pts


def voronoi(rng, count, gap=4):
    """Tileable cells: per pixel (cell index, distance to the nearest seed, margin to the second nearest)."""
    seeds = spread(rng, count, gap)
    out = []
    for y in range(S):
        row = []
        for x in range(S):
            ds = []
            for i, (sx, sy) in enumerate(seeds):
                dx = min(abs(x - sx), S - abs(x - sx))
                dy = min(abs(y - sy), S - abs(y - sy))
                ds.append((math.hypot(dx, dy), i))
            ds.sort()
            row.append((ds[0][1], ds[0][0], ds[1][0] - ds[0][0]))
        out.append(row)
    return out, seeds


def bricks(name, ramp, mortar, bw=8, bh=4, shift=4, tones=(1, 2, 2, 3), course_ramps=None, grain=0.14):
    """Running-bond bricks ``bw`` x ``bh`` (mortar included), alternate courses offset by ``shift``; each brick has
    its own tone, a lit top-left bevel and a shaded bottom-right one. ``course_ramps`` gives a ramp per course.
    Returns (img, rng, faces): ``faces`` lists each brick's face as (x0, y0, w, h), x wrapped."""
    rng = random.Random(seed_for(name))
    img = new_img()
    px = img.load()
    faces = []
    for course in range(S // bh):
        off = shift if course % 2 else 0
        cr = course_ramps[course % len(course_ramps)] if course_ramps else ramp
        tone = {}
        for i in range(S // bw):
            tone[i] = rng.choice(tones)
            faces.append(((i * bw + off) % S, course * bh, bw - 1, bh - 1))
        for y in range(course * bh, course * bh + bh):
            ry = y - course * bh
            for x in range(S):
                bx = (x - off) % S
                rx = bx % bw
                if ry == bh - 1 or rx == bw - 1:
                    px[x, y] = rgba(mortar if rng.random() < 0.85 else shade(mortar, 1.25))
                    continue
                k = tone[bx // bw]
                if ry == 0 or rx == 0:
                    k += 1
                elif ry == bh - 2 or rx == bw - 2:
                    k -= 1
                if rng.random() < grain:
                    k += rng.choice((-1, 1))
                px[x, y] = rgba(cr[max(0, min(len(cr) - 1, k))])
    return img, rng, faces


# --- Mercury ------------------------------------------------------------------------------------------------
def gen_scorched_basalt():
    img, rng = stone_body("scorched_basalt", M_BASALT[:4], cells=4, grain=0.22)
    px = img.load()
    for x, y in spread(rng, 3, 6):                       # rusty burn marks
        for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 1)):
            if rng.random() < 0.8:
                px[(x + dx) % S, (y + dy) % S] = rgba(M_RUST[0] if dx + dy else M_RUST[1])
    pts = spread(rng, 3, 7)
    pit(px, pts[0][0], pts[0][1], 2, M_BASALT[0], M_BASALT[1], M_BASALT[4])
    for x, y in pts[1:]:
        pit(px, x, y, 1, (28, 24, 24), M_BASALT[1], M_BASALT[4])
    return img


def gen_sunbaked_regolith():
    img, rng = stone_body("sunbaked_regolith", M_REG, cells=6, grain=0.3, contrast=1.3)
    px = img.load()
    for x, y in spread(rng, 5, 4):                       # pebbles: a lit grain with its shadow
        px[x, y] = rgba((236, 212, 186))
        px[(x + 1) % S, (y + 1) % S] = rgba((122, 92, 72))
    for x, y in spread(rng, 2, 8):
        pit(px, x, y, 1, (112, 82, 64), M_REG[0], (240, 220, 196))
    return img


def gen_caloris_glass():
    """Impact glass: smooth amber flow bands on a diagonal, conchoidal glints, a few trapped bubbles. No grain."""
    rng = random.Random(seed_for("caloris_glass"))
    swell = tile_noise(rng, S, S, 2, 2, 2)
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            u = (x - y) / 16.0
            t = 0.5 + 0.34 * math.sin(TAU * (u + 0.35 * (swell[y][x] - 0.5))) + 0.16 * math.sin(TAU * 2 * u + 1.3)
            px[x, y] = rgba(pick(M_GLASS, clamp(t, 0.0, 0.999)))
    for x0, y0, n in ((3, 9, 4), (10, 3, 3), (12, 13, 3)):   # conchoidal glints run with the bands
        for i in range(n):
            px[(x0 + i) % S, (y0 + i) % S] = rgba(M_GLINT if i == 1 else M_GLASS[4])
    for x, y in spread(rng, 4, 5):                       # bubbles
        px[x, y] = rgba(M_GLASS[0])
        px[(x - 1) % S, (y - 1) % S] = rgba(M_GLASS[4])
    return img


def gen_scorched_bricks():
    img, rng, faces = bricks("scorched_bricks", M_BASALT, (24, 20, 20), tones=(1, 2, 2, 3))
    px = img.load()
    for x0, y0, w, h in rng.sample(faces, 3):            # burnt faces: a rust lick along the lower edge
        for i in range(rng.randint(2, 4)):
            px[(x0 + 1 + i) % S, y0 + h - 1] = rgba(M_RUST[0] if i % 2 else M_RUST[1])
    return img


# --- Venus --------------------------------------------------------------------------------------------------
def gen_venus_basalt():
    img, rng = stone_body("venus_basalt", V_BASALT[:4], cells=4, grain=0.24)
    px = img.load()
    cracks(px, rng, 1, (36, 27, 18), V_BASALT[4], length=(5, 8))
    for x, y in spread(rng, 4, 5):                       # sulfur blooms
        px[x, y] = rgba(V_SULFUR[1])
        px[(x + 1) % S, y] = rgba(V_SULFUR[0])
        if rng.random() < 0.6:
            px[x, (y - 1) % S] = rgba(V_SULFUR[2])
    return img


def gen_acid_crust():
    """Etched plates: each cell of the crust has its own yellow, the seams are eaten dark, acid pools in the pits."""
    rng = random.Random(seed_for("acid_crust"))
    cells, seeds = voronoi(rng, 7, gap=5)
    tone = [rng.choice((1, 2, 2, 3, 3)) for _ in seeds]
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            i, d, margin = cells[y][x]
            if margin < 1.0:
                c = V_ETCH if rng.random() < 0.85 else V_CRUST[0]
            else:
                k = tone[i] + (1 if d < 1.5 else 0) + (rng.choice((-1, 1)) if rng.random() < 0.12 else 0)
                c = V_CRUST[max(0, min(4, k))]
            px[x, y] = rgba(c)
    for (sx, sy) in seeds[:3]:                           # acid pools on three plates
        px[sx, sy] = rgba(V_ACID)
        px[(sx + 1) % S, sy] = rgba(shade(V_ACID, 0.78))
        px[sx, (sy - 1) % S] = rgba(V_ETCH)
    return img


def gen_pyrite_sand():
    rng = random.Random(seed_for("pyrite_sand"))
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            ripple = math.sin(TAU * (2 * x - y) / 16.0 + 0.7 * math.sin(TAU * x / 16.0))
            t = 0.46 + 0.14 * ripple + (rng.random() - 0.5) * 0.5
            px[x, y] = rgba(pick(V_PYRITE, clamp(t, 0.0, 0.999)))
    for x, y in spread(rng, 6, 4):                       # cubic glints with a shadow
        px[x, y] = rgba(V_GLINT)
        px[(x + 1) % S, (y + 1) % S] = rgba(V_PYRITE[0])
    return img


def gen_pyrite_bricks():
    """Venus basalt bricks; each face carries a couple of pyrite cubes that catch the light."""
    img, rng, faces = bricks("pyrite_bricks", V_BASALT, (32, 24, 16), tones=(1, 2, 2, 3))
    px = img.load()
    for x0, y0, w, h in faces:
        x = (x0 + 1 + rng.randrange(w - 3)) % S
        y = y0 + rng.randrange(h - 1)
        px[x, y] = rgba(V_PYRITE[4])
        px[(x + 1) % S, y] = rgba(V_PYRITE[2])
        if rng.random() < 0.5:
            px[(x0 + w - 2) % S, y0 + 1] = rgba(V_PYRITE[3])
    return img


# --- Jupiter ------------------------------------------------------------------------------------------------
def gen_metallic_hydrogen():
    """A dark bronze-grey metal deck: smooth pooled metal with broken specular runs, each over its own shadow."""
    rng = random.Random(seed_for("metallic_hydrogen"))
    pool = tile_noise(rng, S, S, 3, 3, 2)
    brush = tile_noise(rng, S, S, 2, 8, 2)
    runs = {3: 0.42, 8: 0.56, 12: 0.36}                   # row -> how much of the run is lit
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            yy = (y + int(round(0.7 * math.sin(TAU * x / 16.0 + 1.0)))) % S
            k = 1 + int(pool[y][x] * 2.2)
            c = J_METAL[max(0, min(3, k))]
            if yy in runs:
                lit = brush[yy][x] + 0.25 * math.sin(TAU * (x + 3 * yy) / 16.0)
                c = J_SHEEN if lit > 1.0 - runs[yy] else J_METAL[4] if lit > 0.72 - runs[yy] else J_METAL[3]
            elif (yy - 1) % S in runs:
                c = J_METAL[0]
            elif (yy + 1) % S in runs:
                c = J_METAL[3] if brush[y][x] > 0.5 else J_METAL[2]
            px[x, y] = rgba(c)
    return img


def cloud_bands(name, ramp, rows, amp=1.6, grain=0.1):
    """Wavy horizontal cloud belts: ``rows`` gives a tone per row; the belts sag and their edges scallop."""
    rng = random.Random(seed_for(name))
    curl = tile_noise(rng, S, S, 4, 4, 2)
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            w = y + amp * math.sin(TAU * x / 16.0 + 0.4) + 0.8 * math.sin(TAU * 2 * x / 16.0 + 2.0) \
                + (curl[y][x] - 0.5) * 2.4
            k = rows[int(round(w)) % S]
            if rng.random() < grain:
                k += rng.choice((-1, 1))
            px[x, y] = rgba(ramp[max(0, min(len(ramp) - 1, k))])
    return img, rng


def gen_ammonia_cloudstone():
    img, _ = cloud_bands("ammonia_cloudstone", J_CLOUD, [3, 4, 4, 3, 2, 1, 0, 1, 2, 3, 4, 3, 2, 2, 1, 2])
    return img


def gen_red_spot_stone():
    """Red storm stone: rusty belts with the storm's eye wound into the middle of the tile."""
    img, rng = cloud_bands("red_spot_stone", J_RED, [1, 2, 2, 3, 2, 1, 1, 2, 3, 2, 1, 0, 1, 2, 2, 1], amp=1.2)
    px = img.load()
    for y in range(S):
        for x in range(S):
            dx, dy = (x - 7.5) / 5.2, (y - 7.5) / 3.6
            d = math.hypot(dx, dy)
            if d < 1.0:
                ang = math.atan2(dy, dx)
                k = int(2.5 + 1.9 * math.sin(d * 7.5 - ang * 1.0))
                if d < 0.24:
                    k = 4
                elif d > 0.82:
                    k = 0
                px[x, y] = rgba(J_RED[max(0, min(4, k))])
    return img


def gen_band_bricks():
    """Metal-deck bricks laid in belts: bronze courses alternate with warmer ochre-plated ones."""
    plated = [mix(a, b, 0.42) for a, b in zip(J_METAL, J_CLOUD)]
    img, rng, faces = bricks("band_bricks", J_METAL, (34, 27, 27), tones=(1, 2, 2, 3),
                             course_ramps=[J_METAL, plated])
    px = img.load()
    for x0, y0, w, h in faces:
        if (y0 // 4) % 2 == 0 and rng.random() < 0.6:    # a sheen tick on the bronze courses
            px[(x0 + 2 + rng.randrange(3)) % S, y0 + 1] = rgba(J_SHEEN)
    return img


# --- Saturn -------------------------------------------------------------------------------------------------
def gen_saturn_ice():
    img, rng = stone_body("saturn_ice", S_ICE, cells=4, grain=0.2, contrast=1.5)
    px = img.load()
    cracks(px, rng, 2, S_CRACK, S_ICE[4])
    for x, y in spread(rng, 4, 5):
        px[x, y] = rgba((252, 246, 226))
    return img


def gen_ring_dust_stone():
    """Compacted ring dust: fine curved lanes like the rings seen close, with one dark division."""
    rng = random.Random(seed_for("ring_dust_stone"))
    lanes = [3, 2, 4, 3, 1, 2, 3, -1, 2, 4, 3, 2, 1, 3, 2, 4]   # -1 is the division
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            yy = (y + int(round(1.5 * math.sin(TAU * x / 16.0 + 0.9)))) % S
            k = lanes[yy]
            if k < 0:
                c = S_GAP if rng.random() < 0.85 else S_RING[0]
            else:
                if rng.random() < 0.18:
                    k += rng.choice((-1, 1))
                c = S_RING[max(0, min(4, k))]
            px[x, y] = rgba(c)
    for x, y in spread(rng, 4, 5):                       # ice grains in the dust
        px[x, y] = rgba((238, 230, 208))
    return img


def gen_gold_haze_rock():
    img, rng = stone_body("gold_haze_rock", S_HAZE, cells=3, grain=0.16, contrast=1.9)
    px = img.load()
    for x, y in spread(rng, 3, 6):                       # haze wisps: short pale streaks
        for i in range(rng.randint(3, 4)):
            px[(x + i) % S, y] = rgba((252, 232, 168) if i % 2 == 0 else S_HAZE[4])
    for x, y in spread(rng, 4, 5):
        px[x, y] = rgba(S_HAZE[0])
    return img


def large_blocks(name, ramp, mortar, inner=(2, 4)):
    """Two courses of 16x8 sawn blocks (the lower course offset by half) with a bevel, like titan_ice_bricks."""
    rng = random.Random(seed_for(name))
    body = tile_noise(rng, S, S, 3, 3, 2)
    img = new_img()
    px = img.load()
    for y in range(S):
        course = y // 8
        ry = y % 8
        for x in range(S):
            rx = (x - (0 if course == 0 else 8)) % S
            if ry == 7 or rx == 15:
                px[x, y] = rgba(mortar)
            elif ry == 0 or rx == 0:
                px[x, y] = rgba(ramp[4])
            elif ry == 6 or rx == 14:
                px[x, y] = rgba(ramp[1])
            else:
                px[x, y] = rgba(pick(ramp[inner[0]:inner[1]], body[y][x] + (rng.random() - 0.5) * 0.3))
    return img, rng


def gen_ring_bricks():
    """Sawn Saturn-ice blocks, each engraved with a pair of ring lanes."""
    img, rng = large_blocks("ring_bricks", S_ICE, S_CRACK)
    px = img.load()
    for y in range(S):
        course = y // 8
        ry = y % 8
        for x in range(S):
            rx = (x - (0 if course == 0 else 8)) % S
            if 2 <= rx <= 12:
                if ry == 3:
                    px[x, y] = rgba(S_ICE[0])
                elif ry == 4:
                    px[x, y] = rgba(S_ICE[4])
    return img


# --- Uranus -------------------------------------------------------------------------------------------------
def gen_uranus_ice():
    img, rng = stone_body("uranus_ice", U_ICE[1:], cells=3, grain=0.14, contrast=1.5)
    px = img.load()
    cracks(px, rng, 2, U_CRACK, U_ICE[4], length=(4, 7))
    for x, y in spread(rng, 3, 6):
        px[x, y] = rgba((244, 254, 254))
    return img


def gen_methane_slate():
    """Teal slate: stacked cleavage slabs, each with a lit top edge, a shadow under it and a stepped break."""
    rng = random.Random(seed_for("methane_slate"))
    body = tile_noise(rng, S, S, 4, 4, 2)
    tops = (0, 4, 7, 11)                                  # first row of each slab
    step = {t: rng.randrange(S) for t in tops}
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            best = max(t for t in tops if t <= y)
            lift = 1 if ((x - step[best]) % S) < 7 else 0  # half of each slab sits a row higher
            yy = (y + lift) % S
            slab = max([t for t in tops if t <= yy] or [tops[-1]])
            ry = yy - slab
            if ry == 0:
                c = U_SLATE[4] if rng.random() < 0.8 else U_SLATE[3]
            elif (yy + 1) % S in tops:
                c = U_SLATE[0]
            else:
                c = pick(U_SLATE[1:4], body[y][x] + (rng.random() - 0.5) * 0.25)
            px[x, y] = rgba(c)
    return img


def gen_cyan_cloudstone():
    """Billowed cloudstone: soft lobes lit from the top-left, deep cyan in the folds between them."""
    rng = random.Random(seed_for("cyan_cloudstone"))
    cells, seeds = voronoi(rng, 6, gap=5)
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            i, d, margin = cells[y][x]
            sx, sy = seeds[i]
            dx = (x - sx + S // 2) % S - S // 2
            dy = (y - sy + S // 2) % S - S // 2
            lit = -(dx + dy) / 6.0
            t = 0.62 + 0.3 * lit - 0.07 * d + (rng.random() - 0.5) * 0.12
            if margin < 0.9:
                t = 0.08 if margin < 0.45 else 0.3
            px[x, y] = rgba(pick(U_CLOUD, clamp(t, 0.0, 0.999)))
    return img


def gen_cyan_bricks():
    img, rng, faces = bricks("cyan_bricks", U_ICE, U_CRACK, bw=8, bh=8, shift=4, tones=(1, 2, 2, 3), grain=0.1)
    px = img.load()
    for x0, y0, w, h in faces:                           # a frost glint in each tile's lit corner
        px[(x0 + 2) % S, y0 + 2] = rgba((244, 254, 254))
        px[(x0 + 3) % S, y0 + 2] = rgba(U_ICE[4])
        px[(x0 + 2) % S, y0 + 3] = rgba(U_ICE[4])
    return img


# --- Neptune ------------------------------------------------------------------------------------------------
def gen_neptune_ice():
    img, rng = stone_body("neptune_ice", N_ICE[:4], cells=4, grain=0.2)
    px = img.load()
    cracks(px, rng, 2, N_CRACK, N_ICE[4])
    for x, y in spread(rng, 3, 6):
        px[x, y] = rgba((140, 180, 240))
    return img


def gen_wind_ridge_stone():
    """Wind-cut ridges: crests run on a shallow diagonal, lit on the windward side, shadowed in the lee."""
    rng = random.Random(seed_for("wind_ridge_stone"))
    body = tile_noise(rng, S, S, 4, 4, 2)
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            w = (x + 2 * y + int(round(1.2 * math.sin(TAU * x / 16.0 + 0.5)))) % 8
            if w == 0:
                c = N_STONE[4] if rng.random() < 0.82 else N_STONE[3]
            elif w == 1:
                c = N_STONE[3]
            elif w in (6, 7):
                c = N_STONE[0]
            else:
                c = pick(N_STONE[1:3], body[y][x] + (rng.random() - 0.5) * 0.3)
            px[x, y] = rgba(c)
    return img


def gen_dark_storm_basalt():
    """Near-black basalt with storm eddies frozen into it: curled paler streaks and a little foam."""
    rng = random.Random(seed_for("dark_storm_basalt"))
    body = tile_noise(rng, S, S, 4, 4, 3)
    curl = tile_noise(rng, S, S, 2, 2, 2)
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            w = y + 2.6 * math.sin(TAU * x / 16.0 + 4.0 * (curl[y][x] - 0.5)) + 1.2 * math.sin(TAU * 2 * x / 16.0)
            band = (w % 8.0) / 8.0
            if band < 0.14:
                c = N_BASALT[4] if rng.random() < 0.7 else N_BASALT[3]
            elif band < 0.28:
                c = N_BASALT[3]
            else:
                c = pick(N_BASALT[:3], body[y][x] + (rng.random() - 0.5) * 0.25)
            px[x, y] = rgba(c)
    for x, y in spread(rng, 4, 5):
        px[x, y] = rgba(N_FOAM)
    return img


def gen_storm_bricks():
    img, rng, faces = bricks("storm_bricks", N_ICE, N_CRACK, tones=(1, 2, 2, 3))
    px = img.load()
    for x0, y0, w, h in rng.sample(faces, 3):
        px[(x0 + 2 + rng.randrange(3)) % S, y0 + 1] = rgba((140, 180, 240))
    return img


# --- Pluto --------------------------------------------------------------------------------------------------
def gen_nitrogen_ice():
    """Convection polygons: bright nitrogen cells domed toward their centres, blue troughs between them and a
    blush of tholin where three cells meet."""
    rng = random.Random(seed_for("nitrogen_ice"))
    cells, seeds = voronoi(rng, 6, gap=5)
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            i, d, margin = cells[y][x]
            if margin < 0.8:
                c = P_TROUGH if rng.random() < 0.8 else P_ICE[0]
            elif margin < 1.7:
                c = P_ICE[1]
            else:
                k = 3 if d > 2.2 else 4
                if rng.random() < 0.14:
                    k -= 1
                c = P_ICE[k]
            px[x, y] = rgba(c)
    for y in range(S):                                    # blush at the junctions
        for x in range(S):
            near = [cells[(y + dy) % S][(x + dx) % S][0] for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1))]
            if len(set(near)) >= 3:
                px[x, y] = rgba(P_BLUSH)
    return img


def gen_tholin_frost():
    """Red tholin ground under a broken sheet of nitrogen frost."""
    rng = random.Random(seed_for("tholin_frost"))
    cover = tile_noise(rng, S, S, 4, 4, 3)
    body = tile_noise(rng, S, S, 5, 5, 2)
    frost = [[cover[y][x] + (rng.random() - 0.5) * 0.12 > 0.52 for x in range(S)] for y in range(S)]
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            if frost[y][x]:
                edge = any(not frost[(y + dy) % S][(x + dx) % S] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                c = P_BLUSH if edge and rng.random() < 0.75 else pick(P_ICE[2:], body[y][x])
            else:
                under = frost[(y - 1) % S][x] or frost[y][(x - 1) % S]
                c = P_THOLIN[0] if under else pick(P_THOLIN[1:4], body[y][x] + (rng.random() - 0.5) * 0.4)
            px[x, y] = rgba(c)
    return img


def gen_pluto_rock():
    img, rng = stone_body("pluto_rock", P_ROCK[:4], cells=4, grain=0.24)
    px = img.load()
    cracks(px, rng, 2, (34, 20, 22), P_ROCK[4], length=(5, 8))
    for x, y in spread(rng, 3, 6):
        px[x, y] = rgba(P_THOLIN[3])
    return img


def gen_nitrogen_bricks():
    img, rng = large_blocks("nitrogen_bricks", P_ICE, P_TROUGH)
    px = img.load()
    for course, ox in ((0, 0), (1, 8)):                   # a blush vein across each block
        x, y = (ox + 3) % S, course * 8 + 5
        for i in range(9):
            px[(x + i) % S, y - (1 if 3 <= i <= 6 else 0) - (1 if i == 8 else 0)] = rgba(P_BLUSH)
    return img


# --- Ganymede -----------------------------------------------------------------------------------------------
def gen_ganymede_ice():
    img, rng = stone_body("ganymede_ice", G_ICE, cells=4, grain=0.2, contrast=1.5)
    px = img.load()
    cracks(px, random.Random(seed_for("ganymede_ice/cracks")), 2, G_CRACK, G_ICE[4], length=(5, 8))
    return img


def gen_grooved_terrain():
    """Grooved lanes: sets of parallel ridges swaying across the tile, cut once by a younger cross groove."""
    rng = random.Random(seed_for("grooved_terrain"))
    lanes = [0, 3, 4, 2, 1, 3, 2, 0, 2, 4, 3, 1, 2, 3, 4, 2]
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            xx = (x + int(round(1.6 * math.sin(TAU * y / 16.0 + 0.6)))) % S
            k = lanes[xx]
            if rng.random() < 0.16:
                k += rng.choice((-1, 1))
            px[x, y] = rgba(G_LANE[max(0, min(4, k))])
    for x in range(S):                                    # the cross groove
        y = (11 + int(round(1.2 * math.sin(TAU * x / 16.0)))) % S
        px[x, y] = rgba(G_LANE[0])
        px[x, (y + 1) % S] = rgba(G_LANE[4])
    return img


def gen_ganymede_rock():
    img, rng = stone_body("ganymede_rock", G_ROCK[:4], cells=4, grain=0.26)
    px = img.load()
    cracks(px, rng, 1, (34, 32, 34), G_ROCK[4], length=(5, 8))
    for x, y in spread(rng, 5, 4):                        # ice specks thrown out of young craters
        px[x, y] = rgba(G_SPECK)
        if rng.random() < 0.5:
            px[(x + 1) % S, y] = rgba(G_ICE[2])
    return img


def gen_groove_bricks():
    """Square Ganymede-ice tiles, each scored with two grooves."""
    img, rng, faces = bricks("groove_bricks", G_ICE, G_CRACK, bw=8, bh=8, shift=4, tones=(1, 2, 2), grain=0.1)
    px = img.load()
    for x0, y0, w, h in faces:
        for gy in (2, 4):
            for i in range(1, w - 1):
                px[(x0 + i) % S, y0 + gy] = rgba(G_ICE[0])
                px[(x0 + i) % S, y0 + gy + 1] = rgba(G_ICE[4] if gy == 4 else G_ICE[3])
    return img


# --- Callisto -----------------------------------------------------------------------------------------------
def gen_callisto_ice():
    img, rng = stone_body("callisto_ice", C_ICE[:4], cells=4, grain=0.24)
    px = img.load()
    cracks(px, rng, 1, (36, 28, 24), C_ICE[4], length=(5, 8))
    for x, y in spread(rng, 6, 4):                        # frost flecks
        px[x, y] = rgba(C_FROST)
        if rng.random() < 0.4:
            px[(x + 1) % S, (y + 1) % S] = rgba(C_ICE[4])
    return img


def gen_crater_regolith():
    img, rng = stone_body("crater_regolith", C_REG[:4], cells=6, grain=0.4, contrast=1.3)
    px = img.load()
    pts = spread(rng, 4, 6)
    pit(px, pts[0][0], pts[0][1], 2, C_ROCK[1], C_REG[0], (214, 198, 172))
    for x, y in pts[1:]:
        pit(px, x, y, 1, C_ROCK[1], C_REG[0], (214, 198, 172))
    return img


def gen_callisto_rock():
    img, rng = stone_body("callisto_rock", C_ROCK[:4], cells=4, grain=0.24)
    px = img.load()
    cracks(px, rng, 2, (24, 19, 18), C_ROCK[4], length=(5, 9))
    return img


def gen_crater_bricks():
    img, rng, faces = bricks("crater_bricks", C_ICE, (30, 24, 21), tones=(1, 2, 2, 3))
    px = img.load()
    for x0, y0, w, h in rng.sample(faces, 5):             # pock marks: a shadowed dent with a frosted lip
        x = (x0 + 1 + rng.randrange(w - 3)) % S
        px[x, y0 + 1] = rgba(C_ICE[0])
        px[(x + 1) % S, y0 + 1] = rgba(C_FROST)
    return img


BLOCKS = {
    "scorched_basalt": gen_scorched_basalt, "sunbaked_regolith": gen_sunbaked_regolith,
    "caloris_glass": gen_caloris_glass, "scorched_bricks": gen_scorched_bricks,
    "venus_basalt": gen_venus_basalt, "acid_crust": gen_acid_crust, "pyrite_sand": gen_pyrite_sand,
    "pyrite_bricks": gen_pyrite_bricks,
    "metallic_hydrogen": gen_metallic_hydrogen, "ammonia_cloudstone": gen_ammonia_cloudstone,
    "red_spot_stone": gen_red_spot_stone, "band_bricks": gen_band_bricks,
    "saturn_ice": gen_saturn_ice, "ring_dust_stone": gen_ring_dust_stone, "gold_haze_rock": gen_gold_haze_rock,
    "ring_bricks": gen_ring_bricks,
    "uranus_ice": gen_uranus_ice, "methane_slate": gen_methane_slate, "cyan_cloudstone": gen_cyan_cloudstone,
    "cyan_bricks": gen_cyan_bricks,
    "neptune_ice": gen_neptune_ice, "wind_ridge_stone": gen_wind_ridge_stone,
    "dark_storm_basalt": gen_dark_storm_basalt, "storm_bricks": gen_storm_bricks,
    "nitrogen_ice": gen_nitrogen_ice, "tholin_frost": gen_tholin_frost, "pluto_rock": gen_pluto_rock,
    "nitrogen_bricks": gen_nitrogen_bricks,
    "ganymede_ice": gen_ganymede_ice, "grooved_terrain": gen_grooved_terrain, "ganymede_rock": gen_ganymede_rock,
    "groove_bricks": gen_groove_bricks,
    "callisto_ice": gen_callisto_ice, "crater_regolith": gen_crater_regolith, "callisto_rock": gen_callisto_rock,
    "crater_bricks": gen_crater_bricks,
}
assert set(BLOCKS) == {b for w in WORLDS.values() for b in w[:4]}


# --- Neroland Core ores -------------------------------------------------------------------------------------
# The host is the world's own crust in Core's ore style: a fine-grained body carrying four clusters and a few
# strays. Cluster shapes differ by mineral family so two ores never share a silhouette and a hue.
HOSTS = {
    "cinnabar": M_BASALT[:4], "tesserite": V_BASALT[:4], "jovium": J_METAL[:4], "cronium": S_ICE[:4],
    "caelite": U_ICE[1:], "abyssite": N_ICE[:4], "charonite": P_ICE[:4], "ganymedite": G_ICE[1:],
    "callistite": C_ICE[:4],
}
ORE_SPOTS = ((3, 3), (11, 4), (6, 10), (12, 12))
# Steel on grey ice needs a darker body in the block than in the hand to read at a glance.
ORE_SPECK = {"ganymedite": [(22, 26, 36), (40, 48, 62), (70, 80, 98), (128, 142, 160), (240, 244, 248)]}


def nugget(px, rng, cx, cy, ramp, shadow):
    """A metal nugget: a plus of five with a corner or two, lit from the top-left, with a shadow under it."""
    cells = [(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)] + [c for c in ((1, 1), (-1, -1), (1, -1), (-1, 1))
                                                         if rng.random() < 0.5]
    for dx, dy in cells:
        k = 3 if dx + dy < 0 else (2 if dx + dy == 0 else 1)
        px[(cx + dx) % S, (cy + dy) % S] = rgba(ramp[k])
    px[(cx - 1) % S, (cy - 1) % S] = rgba(ramp[4])
    px[(cx + 1) % S, (cy + 2) % S] = rgba(shadow)
    px[(cx + 2) % S, (cy + 1) % S] = rgba(ramp[0])


def shard(px, rng, cx, cy, ramp, shadow):
    """A crystal: a blade on the rising diagonal with a bright spine, a glint at the tip and a dark keel."""
    flip = rng.choice((1, -1))
    for i in range(-1, 3):
        x, y = cx + flip * i, cy - i
        px[x % S, y % S] = rgba(ramp[3] if i < 2 else ramp[4])
        px[(x + 1) % S, y % S] = rgba(ramp[2] if i < 2 else ramp[3])
        px[(x + 1) % S, (y + 1) % S] = rgba(ramp[1])
    px[(cx - flip) % S, (cy + 2) % S] = rgba(ramp[0])
    px[(cx + 2) % S, (cy + 2) % S] = rgba(shadow)


def tessera(px, rng, cx, cy, ramp, shadow):
    """A cubic crystal: a 2x2 or 3x2 block with a bright top-left face and a dark underside."""
    w = rng.choice((2, 3))
    for dy in range(2):
        for dx in range(w):
            px[(cx + dx) % S, (cy + dy) % S] = rgba(ramp[3 if dy == 0 else 2])
    px[cx % S, cy % S] = rgba(ramp[4])
    for dx in range(w):
        px[(cx + dx + 1) % S, (cy + 2) % S] = rgba(ramp[0])
    px[(cx + w) % S, (cy + 1) % S] = rgba(ramp[1])
    px[(cx + w + 1) % S, (cy + 2) % S] = rgba(shadow)


def drops(px, rng, cx, cy, ramp, shadow):
    """Cinnabar: a bead cluster, each bead a bright pixel over a body pixel."""
    for dx, dy in ((0, 0), (2, 1), (-1, 2), (1, -1))[:rng.choice((3, 4))]:
        x, y = cx + dx, cy + dy
        px[x % S, y % S] = rgba(ramp[3])
        px[(x + 1) % S, y % S] = rgba(ramp[2])
        px[x % S, (y + 1) % S] = rgba(ramp[2])
        px[(x + 1) % S, (y + 1) % S] = rgba(ramp[1])
    px[cx % S, cy % S] = rgba(ramp[4])
    px[(cx + 2) % S, (cy + 3) % S] = rgba(shadow)


ORE_STYLE = {"cinnabar": drops, "tesserite": tessera, "jovium": nugget, "cronium": nugget, "caelite": shard,
             "abyssite": shard, "charonite": shard, "ganymedite": nugget, "callistite": nugget}


def gen_ore(kind):
    host = HOSTS[kind]
    ramp = ORE_SPECK.get(kind, ORE[kind])
    img, rng = stone_body(kind + "_ore", host, cells=6, grain=0.5, contrast=1.4)
    px = img.load()
    shadow = shade(host[0], 0.8)
    for cx, cy in ORE_SPOTS:
        cx, cy = cx + rng.choice((-1, 0, 1)), cy + rng.choice((-1, 0, 1))
        ORE_STYLE[kind](px, rng, cx, cy, ramp, shadow)
    for _ in range(3):                                    # strays
        px[rng.randrange(S), rng.randrange(S)] = rgba(ramp[2])
    if kind == "callistite":
        x, y = ORE_SPOTS[1]
        px[x, (y + 1) % S] = rgba(PATINA)
        px[ORE_SPOTS[2][0] - 1, ORE_SPOTS[2][1]] = rgba(PATINA)
    return img


def lump(rows, ramp, name, spots=(), edge=0.62):
    """Core's raw-item style: a small lump from a 16x16 mask (``#``) with a darker rim of its own hue (no ink
    outline), lit from the top-left."""
    rng = random.Random(seed_for(name))
    mask = [[ch == "#" for ch in row] for row in rows]

    def inside(x, y):
        return 0 <= x < S and 0 <= y < S and mask[y][x]

    img = new_img()
    px = img.load()
    cells = [(x, y) for y in range(S) for x in range(S) if mask[y][x]]
    lo = min(x + y for x, y in cells)
    hi = max(x + y for x, y in cells)
    for x, y in cells:
        if not all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            lit = x + y < (lo + hi) / 2.0 - 1
            px[x, y] = rgba(ramp[1] if lit else shade(ramp[0], edge + 0.2))
            continue
        t = 1.0 - (x + y - lo) / float(hi - lo) + (rng.random() - 0.5) * 0.3
        px[x, y] = rgba(pick(ramp[:4], clamp(t, 0.0, 0.999)))
    for x, y, c in spots:
        px[x, y] = rgba(c)
    return img


LUMP_ROUND = [
    "................", "................", "................", "................",
    "......####......", ".....#######....", "....#########...", "....#########...",
    "....#########...", "....########....", ".....#######....", "......#####.....",
    "................", "................", "................", "................",
]
LUMP_WIDE = [
    "................", "................", "................", "................",
    ".......###......", ".....######.....", "...##########...", "...###########..",
    "...###########..", "....#########...", "....########....", "......####......",
    "................", "................", "................", "................",
]
LUMP_TALL = [
    "................", "................", "................", "......###.......",
    ".....######.....", ".....#######....", "....########....", "....########....",
    "....#########...", ".....########...", ".....#######....", "......#####.....",
    ".......##.......", "................", "................", "................",
]
LUMP_BLOCKY = [
    "................", "................", "................", "................",
    ".....#####......", "....########....", "....#########...", "....#########...",
    "...##########...", "...#########....", "....########....", "....######......",
    "................", "................", "................", "................",
]


def gen_raw_cinnabar():
    r = ORE["cinnabar"]
    spots = [(6, 5, r[4]), (7, 5, r[3]), (6, 6, r[3]), (9, 8, r[3]), (10, 8, r[4]), (7, 9, r[0]), (8, 10, r[0])]
    return lump(LUMP_ROUND, r, "raw_cinnabar", spots)


def gen_raw_tesserite():
    """Brassy cubes grown into each other: square highlights instead of a rounded lump."""
    r = ORE["tesserite"]
    L = {"d": shade(r[0], 0.82), "a": r[0], "b": r[1], "c": r[2], "e": r[3], "g": r[4]}
    return art([
        "................",
        "................",
        "................",
        "......bbbbb.....",
        ".....bgeeecd....",
        "...bbbeeeccd....",
        "..bgeebcccad....",
        "..beecbbbbbbd...",
        "..becccgeeecd...",
        "..bcccaeeeccd...",
        "...dddaecccad...",
        "......acccaad...",
        "......dddddd....",
        "................",
        "................",
        "................",
    ], L)


def gen_raw_jovium():
    r = ORE["jovium"]
    spots = [(6, 6, r[4]), (7, 6, r[3]), (5, 7, r[3]), (9, 7, r[0]), (10, 9, r[3]), (7, 9, r[0]), (8, 9, r[0]),
             (11, 7, r[2])]
    return lump(LUMP_WIDE, r, "raw_jovium", spots)


def gen_raw_cronium():
    r = ORE["cronium"]
    spots = [(7, 4, r[4]), (6, 5, r[4]), (7, 5, r[3]), (6, 6, r[3]), (9, 8, r[4]), (8, 10, r[0]), (10, 10, r[0])]
    return lump(LUMP_TALL, r, "raw_cronium", spots)


def gen_raw_ganymedite():
    r = ORE["ganymedite"]
    spots = [(6, 5, r[4]), (7, 5, r[4]), (5, 6, r[4]), (6, 6, r[3]), (10, 8, r[3]), (8, 9, r[0]), (9, 9, r[0])]
    return lump(LUMP_BLOCKY, r, "raw_ganymedite", spots)


def gen_raw_callistite():
    r = ORE["callistite"]
    spots = [(6, 5, r[4]), (7, 5, r[3]), (6, 6, r[3]), (10, 8, r[3]), (8, 9, PATINA), (9, 9, shade(PATINA, 0.8)),
             (9, 6, PATINA), (7, 10, r[0])]
    return lump(LUMP_ROUND[:4] + LUMP_WIDE[4:], r, "raw_callistite", spots)


def crystal(rows, kind):
    """Core's gem style (glacite, voidglass): faceted, no ink outline, the lit faces left and the keel dark."""
    r = ORE[kind]
    return art(rows, {"w": r[4], "h": r[3], "l": r[2], "m": r[1], "d": r[0], "k": shade(r[0], 0.6)})


def gen_raw_caelite():
    """Twin teal spires."""
    return crystal([
        "................",
        "................",
        ".......w........",
        "......whl.......",
        "......hllm......",
        "......hlmm..w...",
        "......hlmd.hl...",
        "......hlmdhlm...",
        ".....whlmdhmd...",
        ".....hllmdlmd...",
        ".....hlmmdlmd...",
        ".....lmmddmdk...",
        "......mdddkk....",
        ".......kkk......",
        "................",
        "................",
    ], "caelite")


def gen_raw_abyssite():
    """A deep octahedron: a bright girdle between a lit crown and a dark keel."""
    return crystal([
        "................",
        "................",
        "................",
        ".......hw.......",
        "......hhlm......",
        ".....hhllmm.....",
        "....hhlllmmd....",
        "...whhlllmmdd...",
        "...lllmmmmdddk..",
        "....lmmmdddkk...",
        ".....mmdddkk....",
        "......mddkk.....",
        ".......dk.......",
        "................",
        "................",
        "................",
    ], "abyssite")


def gen_raw_charonite():
    """A rose fan: three stubby crystals from one root."""
    return crystal([
        "................",
        "................",
        "........w.......",
        ".......hlm......",
        "...w...hlm...w..",
        "..hlm..hlm..hlm.",
        "..hllm.hlm.hlmd.",
        "...hlm.hlmhlmd..",
        "...hllmhlmlmd...",
        "....hllllmmd....",
        ".....lmmmddk....",
        ".....mmdddk.....",
        "......dddk......",
        "................",
        "................",
        "................",
    ], "charonite")


RAW = {"raw_cinnabar": gen_raw_cinnabar, "raw_tesserite": gen_raw_tesserite, "raw_jovium": gen_raw_jovium,
       "raw_cronium": gen_raw_cronium, "raw_caelite": gen_raw_caelite, "raw_abyssite": gen_raw_abyssite,
       "raw_charonite": gen_raw_charonite, "raw_ganymedite": gen_raw_ganymedite,
       "raw_callistite": gen_raw_callistite}
CORE = {}
for _w in WORLDS.values():
    _kind = _w[4][:-len("_ore")]
    CORE["block/%s.png" % _w[4]] = (lambda k=_kind: gen_ore(k))
    CORE["item/%s.png" % _w[5]] = RAW[_w[5]]


# --- items --------------------------------------------------------------------------------------------------
# The destination-compass case shared by every compass (mars_compass and its siblings): K outline, R ring, F face.
COMPASS_CASE = [
    "................",
    ".....KKKKKK.....",
    "....KKRRRRKK....",
    "...KRRFFFFRRK...",
    "..KRFFFFFFFFRK..",
    ".KKRFFFFFFFFRKK.",
    ".KRFFFFFFFFFFRK.",
    ".KRFFFFFFFFFFRK.",
    ".KRFFFFFFFFFFRK.",
    ".KRFFFFFFFFFFRK.",
    ".KKRFFFFFFFFRKK.",
    "..KRFFFFFFFFRK..",
    "...KRRFFFFRRK...",
    "....KKRRRRKK....",
    ".....KKKKKK.....",
    "................",
]
COMPASS_STAR = ((8, 4), (7, 5), (8, 5), (9, 5), (8, 6))
COMPASS_NEEDLE = ((8, 8), (8, 9), (8, 10), (8, 11))


def face_rows(tones, x, y):
    return tones[max(0, min(len(tones) - 1, y - 3))]


def face_mercury(x, y):
    c = (58, 50, 46) if (x * 7 + y * 3) % 5 else (70, 60, 54)
    if x <= 4:
        c = (176, 80, 30) if x <= 3 else (112, 54, 30)          # the sunward limb glows
    if (x, y) in ((10, 6), (6, 10), (11, 10)):
        c = (30, 26, 26)
    if (x, y) in ((11, 7), (7, 11), (11, 11)):
        c = (104, 90, 78)
    return c


def face_venus(x, y):
    k = (x + 2 * y) // 3 % 3
    return ((132, 96, 22), (164, 124, 30), (190, 150, 44))[k]


def face_jupiter(x, y):
    c = face_rows([(136, 96, 60), (176, 140, 98), (120, 76, 44), (176, 140, 98), (150, 104, 62), (188, 156, 116),
                   (120, 76, 44), (164, 124, 82), (136, 96, 60), (120, 76, 44)], x, y)
    if (x, y) in ((10, 9), (11, 9)):
        c = (198, 66, 34)
    return c


def face_saturn(x, y):
    c = face_rows([(150, 124, 70), (176, 150, 92), (160, 134, 78), (184, 160, 104), (236, 222, 180),
                   (112, 92, 52), (176, 150, 92), (150, 124, 70), (168, 142, 86), (140, 114, 64)], x, y)
    return c


def face_uranus(x, y):
    c = (38, 124, 136) if y >= 8 else (48, 144, 154)
    if x in (5, 6) and 5 <= y <= 10:
        c = (96, 196, 200) if x == 5 else (70, 170, 178)        # the tilted pole cap, side-on
    return c


def face_neptune(x, y):
    c = face_rows([(22, 44, 120), (28, 56, 146), (22, 44, 120), (34, 70, 168), (28, 56, 146), (22, 44, 120),
                   (34, 70, 168), (28, 56, 146), (22, 44, 120), (18, 36, 100)], x, y)
    if (x, y) in ((4, 9), (5, 9), (4, 10)):
        c = (10, 20, 64)
    if (x, y) in ((10, 6), (11, 6), (5, 8)):
        c = (150, 184, 236)
    return c


def face_pluto(x, y):
    c = (116, 84, 70) if (x + y) % 4 else (132, 98, 82)
    if y >= 10 or (y >= 9 and x <= 5):
        c = (84, 46, 38)
    if (x, y) in ((10, 6), (12, 6), (10, 7), (11, 7), (12, 7), (11, 8)):
        c = (226, 220, 214)                                     # the heart
    return c


def face_ganymede(x, y):
    k = (x - y) % 4
    c = ((70, 74, 82), (92, 98, 106), (70, 74, 82), (58, 62, 70))[k]
    if (x, y) in ((10, 9), (5, 6)):
        c = (190, 196, 202)
    return c


def face_callisto(x, y):
    c = (58, 46, 38) if (x * 5 + y * 3) % 4 else (72, 58, 46)
    if (x, y) in ((5, 6), (10, 5), (11, 9), (5, 10), (6, 8), (10, 11)):
        c = (190, 176, 152)
    return c


# world -> (face painter, north-star colour)
COMPASS = {
    "mercury": (face_mercury, (255, 150, 70)),
    "venus": (face_venus, (255, 240, 150)),
    "jupiter": (face_jupiter, (255, 232, 196)),
    "saturn": (face_saturn, (255, 244, 204)),
    "uranus": (face_uranus, (176, 255, 248)),
    "neptune": (face_neptune, (110, 170, 255)),
    "pluto": (face_pluto, (255, 200, 210)),
    "ganymede": (face_ganymede, (214, 226, 240)),
    "callisto": (face_callisto, (232, 190, 140)),
}


def gen_compass(world):
    """The family's compass (outline, steel ring, a north star over a white needle) with the world on its face."""
    face, star = COMPASS[world]
    img = new_img()
    px = img.load()
    for y, row in enumerate(COMPASS_CASE):
        for x, ch in enumerate(row):
            if ch == "K":
                px[x, y] = rgba(METAL_D)
            elif ch == "R":
                px[x, y] = rgba(METAL_L)
            elif ch == "F":
                px[x, y] = rgba(face(x, y))
    for x, y in COMPASS_STAR:
        px[x, y] = rgba(star)
    for i, (x, y) in enumerate(COMPASS_NEEDLE):
        px[x, y] = rgba(NEEDLE_TOP if i == 0 else NEEDLE)
    return img


def x_edge(y):
    """Right-hand (hem) column of the lining sheet on row ``y``: the top rows are cut by the folded corner."""
    return min(12, 10 + (y - 3))


def lining(light, dark, hem, emblem, weave=None):
    """The lining sheet of rad_lining: a woven panel with a lit top-left edge, a hem on the right and bottom, a
    folded corner, and the hazard it stops as an emblem. ``emblem`` maps (x, y) to a colour; ``weave(x, y)`` says
    whether a panel pixel takes the light tone."""
    weave = weave or (lambda x, y: (x * 2 + y * 3) % 5 in (0, 3))
    img = new_img()
    px = img.load()
    for y in range(3, 14):
        for x in range(3, x_edge(y) + 1):
            if y == 13 or x == x_edge(y):
                c = hem
            elif x == 3 or y == 3:
                c = light
            else:
                c = light if weave(x, y) else dark
            px[x, y] = rgba(c)
    for (x, y), c in emblem.items():
        px[x, y] = rgba(c)
    return img


def gen_acid_lining():
    """Acid lining: a sulfur-yellow sealed membrane; a green acid drop beads on it and runs off in two spatters."""
    drop, hi, deep = (74, 164, 44), (226, 255, 170), (32, 96, 30)
    emblem = {(7, 5): deep, (7, 6): drop, (6, 7): deep, (7, 7): hi, (8, 7): drop, (6, 8): drop, (7, 8): drop,
              (8, 8): deep, (6, 9): deep, (7, 9): drop, (8, 9): deep, (7, 10): deep,
              (4, 11): drop, (5, 11): deep, (9, 11): drop, (10, 11): deep}
    return lining((244, 228, 128), (208, 184, 74), (112, 88, 24), emblem)


def gen_pressure_lining():
    """Pressure lining: a steel-blue ribbed bladder with a gold valve ring at its centre and a rivet in each
    corner."""
    gold, gold_d, core, rivet = (246, 210, 112), (176, 132, 52), (30, 44, 84), (236, 244, 252)
    emblem = {(7, 6): gold, (8, 6): gold, (6, 7): gold, (9, 7): gold_d, (6, 8): gold, (9, 8): gold_d,
              (7, 9): gold_d, (8, 9): gold_d, (7, 7): rivet, (8, 7): core, (7, 8): core, (8, 8): core,
              (4, 4): rivet, (4, 12): rivet, (10, 12): rivet, (9, 4): rivet}
    return lining((182, 202, 232), (104, 130, 178), (40, 54, 90), emblem, weave=lambda x, y: y % 2 == 1)


ITEMS = {"acid_lining": gen_acid_lining, "pressure_lining": gen_pressure_lining}
for _id in WORLDS:
    ITEMS[_id + "_compass"] = (lambda w=_id: gen_compass(w))


# --- sky bodies ---------------------------------------------------------------------------------------------
class Noise3(object):
    """Seeded 3D value noise (a hashed lattice, trilinear with a smooth step). Plain Python, so the same on every
    machine."""

    def __init__(self, name):
        rng = random.Random(seed_for(name))
        perm = list(range(256))
        rng.shuffle(perm)
        self.p = perm + perm
        self.v = [rng.random() for _ in range(256)]

    def at(self, x, y, z):
        xf, yf, zf = math.floor(x), math.floor(y), math.floor(z)
        xi, yi, zi = int(xf) & 255, int(yf) & 255, int(zf) & 255
        tx, ty, tz = x - xf, y - yf, z - zf
        tx, ty, tz = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty), tz * tz * (3 - 2 * tz)
        p, v = self.p, self.v
        a, b = p[xi] + yi, p[xi + 1] + yi
        aa, ab, ba, bb = p[a] + zi, p[a + 1] + zi, p[b] + zi, p[b + 1] + zi
        x00 = v[p[aa]] + (v[p[ba]] - v[p[aa]]) * tx
        x10 = v[p[ab]] + (v[p[bb]] - v[p[ab]]) * tx
        x01 = v[p[aa + 1]] + (v[p[ba + 1]] - v[p[aa + 1]]) * tx
        x11 = v[p[ab + 1]] + (v[p[bb + 1]] - v[p[ab + 1]]) * tx
        y0 = x00 + (x10 - x00) * ty
        y1 = x01 + (x11 - x01) * ty
        return y0 + (y1 - y0) * tz

    def fbm(self, x, y, z, octaves=4, gain=0.5):
        tot, amp, out = 0.0, 1.0, 0.0
        for i in range(octaves):
            out += amp * self.at(x + 17.0 * i, y + 31.0 * i, z + 47.0 * i)
            tot += amp
            amp *= gain
            x, y, z = x * 2.0, y * 2.0, z * 2.0
        return out / tot


def hexc(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) / 255.0 for i in (0, 2, 4))


def lerp3(a, b, t):
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)


def mul3(a, k):
    return (a[0] * k, a[1] * k, a[2] * k)


def ramp3(stops, t):
    """Linear ramp through ``stops`` (0..1 colours) at ``t`` in 0..1."""
    t = clamp(t) * (len(stops) - 1)
    i = min(len(stops) - 2, int(t))
    return lerp3(stops[i], stops[i + 1], t - i)


def crater_field(name, count, rmin, rmax, bias=1.6):
    """``count`` craters on the visible hemisphere: (x, y, z, angular radius). Small ones are far more common."""
    rng = random.Random(seed_for(name + "/craters"))
    out = []
    while len(out) < count:
        x, y, z = rng.uniform(-1, 1), rng.uniform(-1, 1), rng.uniform(-0.2, 1)
        n = math.sqrt(x * x + y * y + z * z)
        if n < 0.2 or n > 1.0:
            continue
        out.append((x / n, y / n, z / n, rmin + (rmax - rmin) * rng.random() ** bias))
    return out


def crater_shade(craters, x, y, z, depth=0.34, rim=0.22):
    """Brightness factor of the cratered ground at a point: bowls shaded and lit from the top-left, raised rims."""
    k = 1.0
    for cx, cy, cz, r in craters:
        dx, dy, dz = x - cx, y - cy, z - cz
        d2 = dx * dx + dy * dy + dz * dz
        if d2 > r * r * 1.7:
            continue
        t = math.sqrt(d2) / r
        slope = (dx + dy) / (r * 1.4142)                   # +1 on the wall facing the light
        if t < 0.82:
            k *= 1.0 - depth * (0.45 + 0.55 * (1.0 - t)) + depth * 1.2 * slope * t
        elif t < 1.25:
            w = 1.0 - abs(t - 1.02) / 0.23
            if w > 0:
                k *= 1.0 + rim * w * (0.35 - 0.9 * slope)
    return k


_SURF = {}
STATE_INIT = {}   # world -> fn(st): extra surface state (the map-only worlds further down)
SURFACE_GLOW = {}  # world -> fn(st, x, y, z) -> (colour, amount) or None: light the surface gives off itself


def surf_state(world):
    if world not in _SURF:
        st = {"n": Noise3("solar/" + world)}
        if world == "mercury":
            st["craters"] = crater_field(world, 46, 0.05, 0.30, 2.2)
            st["rays"] = st["craters"][:3]
        elif world == "callisto":
            st["craters"] = crater_field(world, 30, 0.04, 0.16, 2.0)
            st["bright"] = crater_field(world + "/bright", 70, 0.025, 0.075, 1.5)
        elif world == "ganymede":
            st["craters"] = crater_field(world, 18, 0.04, 0.14, 2.0)
            st["bright"] = crater_field(world + "/bright", 7, 0.05, 0.11, 1.0)
        elif world == "pluto":
            st["craters"] = crater_field(world, 14, 0.04, 0.12, 2.0)
        elif world in STATE_INIT:
            STATE_INIT[world](st)
        _SURF[world] = st
    return _SURF[world]


def surf_mercury(st, x, y, z):
    n = st["n"]
    base = ramp3([(0.36, 0.32, 0.29), (0.50, 0.45, 0.41), (0.64, 0.59, 0.54), (0.74, 0.69, 0.63)],
                 n.fbm(x * 2.2 + 3, y * 2.2, z * 2.2, 4) * 1.3 - 0.15)
    warm = n.fbm(x * 1.3 + 9, y * 1.3 + 2, z * 1.3, 2)
    base = lerp3(base, (0.66, 0.50, 0.38), clamp((warm - 0.55) * 1.6))
    k = crater_shade(st["craters"], x, y, z)
    for cx, cy, cz, r in st["rays"]:                         # ray systems of the young craters
        dx, dy, dz = x - cx, y - cy, z - cz
        t = math.sqrt(dx * dx + dy * dy + dz * dz) / r
        if 1.0 < t < 3.4:
            streak = n.fbm(math.atan2(dy, dx) * 5.0, 7.0, r * 40, 2)
            k *= 1.0 + 0.5 * clamp((streak - 0.5) * 4.0) * (1.0 - (t - 1.0) / 2.4)
    return mul3(base, k)


def surf_venus(st, x, y, z):
    n = st["n"]
    lon = math.atan2(x, max(z, 1e-6))
    swirl = n.fbm(x * 1.6 + 5, y * 3.2, z * 1.6, 4) - 0.5
    v = abs(y + 0.06) * 4.2 - 1.3 * math.cos(lon * 0.9) + swirl * 2.6      # the sideways Y of the cloud tops
    t = 0.5 + 0.5 * math.sin(v * 2.4)
    t = t * 0.75 + 0.25 * n.fbm(x * 5, y * 9, z * 5, 3)
    return ramp3([(0.72, 0.52, 0.22), (0.86, 0.68, 0.34), (0.95, 0.83, 0.52), (1.0, 0.94, 0.74)], t)


JUPITER_BANDS = ["#C9B08A", "#E8DCC4", "#B4875E", "#F0E6D2", "#A8704A", "#E2D2B4", "#8E6A50", "#D8C8A8", "#B89A78"]
SATURN_BANDS = ["#B9A06A", "#D9C48F", "#EBDDB0", "#CDB27A", "#F0E4BE", "#D6BE86", "#E6D4A2", "#C4A66E", "#DCC896",
                "#B89A66"]


def banded(st, x, y, z, bands, warp=1.1, detail=0.28):
    n = st["n"]
    lat = math.asin(clamp(y, -1.0, 1.0))
    lon = math.atan2(x, max(z, 1e-6))
    cx, cz = math.cos(lon), math.sin(lon)
    bf = (lat / math.pi + 0.5) * (len(bands) - 1) + (n.fbm(cx * 1.5 + 9, lat * 14, cz * 1.5 + 9, 4) - 0.5) * warp
    bf = clamp(bf, 0.0, len(bands) - 1.001)
    i = int(bf)
    c = lerp3(bands[i], bands[i + 1], bf - i)
    return mul3(c, 1.0 - detail / 2 + detail * n.fbm(cx * 4.5, lat * 40, cz * 4.5, 3)), lat, lon


_JB = [hexc(c) for c in JUPITER_BANDS]
_SB = [hexc(c) for c in SATURN_BANDS]


def surf_jupiter(st, x, y, z):
    c, lat, lon = banded(st, x, y, z, _JB)
    d = math.hypot((lon + 0.5) / 0.36, (lat - 0.38) / 0.15)   # the Great Red Spot
    if d < 1.0:
        m = (1.0 - d) ** 0.6
        c = lerp3(c, (0.74, 0.30, 0.17), m)
        if d < 0.35:
            c = lerp3(c, (0.86, 0.46, 0.28), 0.6)
    return c


def surf_saturn(st, x, y, z):
    return banded(st, x, y, z, _SB, warp=0.45, detail=0.14)[0]


URANUS_AXIS = (0.80, -0.28, 0.53)   # the pole leans toward the viewer: Uranus rolls on its side


def surf_uranus(st, x, y, z):
    n = st["n"]
    a = x * URANUS_AXIS[0] + y * URANUS_AXIS[1] + z * URANUS_AXIS[2]
    lat = math.asin(clamp(a, -1.0, 1.0))
    t = 0.5 + 0.5 * math.sin(lat * 6.5 + (n.fbm(x * 2, y * 2, z * 2, 3) - 0.5) * 0.9)
    c = lerp3((0.52, 0.82, 0.85), (0.66, 0.91, 0.92), t)
    c = lerp3(c, (0.86, 0.97, 0.96), clamp((a - 0.62) / 0.3) * 0.75)       # the bright polar hood
    return lerp3(c, (0.40, 0.72, 0.80), clamp((-a - 0.2) / 0.8) * 0.5)


def surf_neptune(st, x, y, z):
    n = st["n"]
    lat = math.asin(clamp(y, -1.0, 1.0))
    lon = math.atan2(x, max(z, 1e-6))
    t = 0.5 + 0.5 * math.sin(lat * 8.0 + (n.fbm(x * 2 + 4, y * 5, z * 2, 3) - 0.5) * 1.6)
    c = lerp3((0.10, 0.22, 0.62), (0.22, 0.42, 0.86), t)
    c = lerp3(c, (0.30, 0.52, 0.92), clamp(0.5 - abs(lat + 0.1)) * 0.5)
    d = math.hypot((lon + 0.35) / 0.34, (lat - 0.36) / 0.17)  # the Great Dark Spot
    if d < 1.0:
        c = lerp3(c, (0.05, 0.11, 0.38), (1.0 - d) ** 0.5)
    streak = n.fbm(lon * 1.4 + 2, lat * 22.0, 3.0, 3)         # methane cirrus
    for lat0, gain in ((0.20, 1.0), (-0.42, 0.8), (0.62, 0.6)):
        w = clamp(1.0 - abs(lat - lat0 - 0.03 * math.sin(lon * 3)) / 0.05)
        c = lerp3(c, (0.90, 0.95, 1.0), w * gain * clamp((streak - 0.42) * 5.0))
    return c


def heart(a, b):
    """Inside a heart of unit size centred on the origin (``b`` grows upward)."""
    b = b * 1.1 + 0.25
    return (a * a + b * b - 1.0) ** 3 - a * a * b * b * b < 0.0


def surf_pluto(st, x, y, z):
    n = st["n"]
    m = n.fbm(x * 2.4 + 2, y * 2.4, z * 2.4 + 7, 4)
    c = ramp3([(0.52, 0.38, 0.30), (0.68, 0.54, 0.42), (0.80, 0.68, 0.55), (0.88, 0.80, 0.70)], m * 1.4 - 0.2)
    belt = clamp(1.0 - abs(y - 0.42 - 0.12 * math.sin(x * 4)) / 0.26) * clamp((0.25 - x) * 2.5)
    c = lerp3(c, (0.30, 0.14, 0.11), belt * (0.6 + 0.4 * m))                 # the dark whale along the equator
    c = lerp3(c, (0.62, 0.36, 0.28), clamp((-y - 0.62) / 0.25) * 0.8)        # the red polar cap
    k = crater_shade(st["craters"], x, y, z, 0.25, 0.16)
    hx, hy = (x - 0.24) / 0.46, -(y - 0.10) / 0.46
    if heart(hx, hy):                                                        # the nitrogen heart
        ice = lerp3((0.90, 0.88, 0.84), (1.0, 0.98, 0.95), n.fbm(x * 6, y * 6, z * 6, 2))
        return lerp3(ice, (0.80, 0.76, 0.74), clamp(hx * 0.9))
    return mul3(c, k)


def bright_craters(c, bright, x, y, z, colour, halo=2.2):
    for cx, cy, cz, r in bright:
        dx, dy, dz = x - cx, y - cy, z - cz
        d2 = dx * dx + dy * dy + dz * dz
        if d2 < r * r * halo * halo:
            t = math.sqrt(d2) / r
            c = lerp3(c, colour, 1.0 if t < 1.0 else 0.45 * (1.0 - (t - 1.0) / (halo - 1.0)))
    return c


def surf_ganymede(st, x, y, z):
    n = st["n"]
    region = n.fbm(x * 1.7 + 4, y * 1.7 + 1, z * 1.7, 4)
    light = clamp((region - 0.47) * 9.0)                      # young grooved terrain against old dark regions
    dark = lerp3((0.30, 0.27, 0.25), (0.42, 0.39, 0.36), n.fbm(x * 5, y * 5, z * 5, 3))
    g = math.sin((x * 0.8 + y * 0.6 + 0.35 * n.fbm(x * 2, y * 2, z * 2, 2)) * 30.0)
    pale = mul3(lerp3((0.56, 0.56, 0.56), (0.70, 0.71, 0.72), n.fbm(x * 4 + 8, y * 4, z * 4, 3)), 1.0 + 0.09 * g)
    c = mul3(lerp3(dark, pale, light), crater_shade(st["craters"], x, y, z, 0.26, 0.18))
    return bright_craters(c, st["bright"], x, y, z, (0.93, 0.94, 0.95), 2.6)


def surf_callisto(st, x, y, z):
    n = st["n"]
    c = ramp3([(0.21, 0.16, 0.12), (0.31, 0.24, 0.18), (0.40, 0.32, 0.25), (0.47, 0.39, 0.31)],
              n.fbm(x * 2.6 + 6, y * 2.6, z * 2.6 + 3, 4) * 1.4 - 0.2)
    c = mul3(c, crater_shade(st["craters"], x, y, z, 0.28, 0.2))
    vx, vy, vz = -0.36, -0.30, 0.88                           # Valhalla: a pale centre in a train of rings
    d = math.sqrt((x - vx) ** 2 + (y - vy) ** 2 + (z - vz) ** 2)
    if d < 0.62:
        c = lerp3(c, (0.74, 0.66, 0.55), clamp(1.0 - d / 0.17) * 0.85)
        c = mul3(c, 1.0 + 0.16 * math.sin(d * 58.0) * clamp(1.0 - d / 0.62) * clamp(d / 0.15))
    return bright_craters(c, st["bright"], x, y, z, (0.84, 0.78, 0.68), 1.9)


SURFACES = {"mercury": surf_mercury, "venus": surf_venus, "jupiter": surf_jupiter, "saturn": surf_saturn,
            "uranus": surf_uranus, "neptune": surf_neptune, "pluto": surf_pluto, "ganymede": surf_ganymede,
            "callisto": surf_callisto}

# Disc radius as a fraction of the quad's half-size (the square variant keeps the same half-size), the family's 0.8
# for rocky bodies and 0.92 for the giants; Saturn's globe is small because its rings need the rest of the quad.
BODY_RADIUS = {"mercury": 0.8, "venus": 0.8, "jupiter": 0.92, "saturn": 0.40, "uranus": 0.86, "neptune": 0.86,
               "pluto": 0.8, "ganymede": 0.8, "callisto": 0.8}
SATURN_FLATTEN = 0.90     # polar / equatorial radius
SATURN_RING_OPEN = 0.26   # sine of the ring opening angle (about 15 degrees)
SATURN_ROLL_DEG = -12.0   # the whole system leans a little
# Rings in planet radii: (inner, outer, opacity, colour). C ring, B ring, the dark division, A ring.
SATURN_RINGS = [(1.24, 1.52, 0.34, "#8E7B60"), (1.52, 1.95, 0.94, "#ECDDB6"), (1.95, 2.03, 0.08, "#6E6048"),
                (2.03, 2.27, 0.74, "#CDBE9A")]
LIGHT = (-0.42, -0.50, 0.757)   # the baked key light: top-left, mostly frontal
SKY_SIZE = 64
GUI_SIZE = 32


def ring_at(rho):
    """(opacity, colour) of Saturn's ring plane at ``rho`` planet radii."""
    for inner, outer, op, colour in SATURN_RINGS:
        if inner <= rho < outer:
            groove = 0.86 + 0.14 * math.sin(rho * 61.0) * math.sin(rho * 23.0 + 1.0)
            return op * groove, mul3(hexc(colour), 0.9 + 0.1 * groove)
    return 0.0, (0.0, 0.0, 0.0)


def globe_sample(world, u, v, strong):
    """Colour and coverage of a globe at quad coordinates (u, v) in -1..1: the surface, limb darkening and the
    baked key light (``strong`` for the map icon, gentle for the sky body)."""
    radius = BODY_RADIUS[world]
    st = surf_state(world)
    if world == "saturn":
        a = math.radians(SATURN_ROLL_DEG)
        ur = u * math.cos(a) - v * math.sin(a)
        vr = u * math.sin(a) + v * math.cos(a)
        x, y = ur / radius, vr / (radius * SATURN_FLATTEN)
        on_globe = x * x + y * y <= 1.0
        rho = math.hypot(ur, vr / SATURN_RING_OPEN) / radius
        op, rc = ring_at(rho)
        if op > 0.0 and ur > 0.0:                           # the globe's shadow falls across the far ring
            sh = math.hypot((ur - 0.5 * radius) / (radius * 1.4), vr / (radius * 0.20))
            if vr < 0.0 and ur < radius * 2.0 and sh < 1.0:
                rc = mul3(rc, 0.45)
        front = vr > 0.0
        if on_globe:
            z = math.sqrt(1.0 - x * x - y * y)
            c = mul3(surf_saturn(st, x, y, z), shade_globe(x, y, z, strong))
            band = (vr - SATURN_RING_OPEN * math.sqrt(max(0.0, radius * radius * 1.9 - ur * ur))) / radius
            if -0.16 < band < -0.02 and vr > 0:             # the rings' shadow on the cloud tops
                c = mul3(c, 0.62)
            if front and op > 0.0:
                c = lerp3(c, rc, op)
            return c, 1.0
        if op > 0.0:
            return rc, op
        return None, 0.0
    x, y = u / radius, v / radius
    d2 = x * x + y * y
    if d2 > 1.0:
        return None, 0.0
    z = math.sqrt(1.0 - d2)
    c = mul3(SURFACES[world](st, x, y, z), shade_globe(x, y, z, strong))
    if world in SURFACE_GLOW:
        glow = SURFACE_GLOW[world](st, x, y, z)
        if glow is not None:
            c = lerp3(c, glow[0], glow[1])
    return c, 1.0


def shade_globe(x, y, z, strong):
    lam = max(0.0, x * LIGHT[0] + y * LIGHT[1] + z * LIGHT[2])
    limb = 0.45 + 0.55 * z ** 0.6
    if strong:
        return (0.30 + 0.86 * lam ** 0.9) * (0.7 + 0.3 * limb)
    return (0.66 + 0.40 * lam) * limb


SQUARE_REACH = 0.85   # as tools/gen_sky_textures.py flat_square: arc the square's edge midpoints reach on the sphere


def square_sample(world, px_x, px_y, size):
    """The flat square body style: the globe's own surface on a hard-edged square of the disc's half-size (a
    gnomonic projection, no lighting). Saturn keeps its rings as flat bars either side of the square."""
    radius = BODY_RADIUS[world]
    half = max(1, int(round(radius * size / 2.0)))
    lo, hi = size // 2 - half, size // 2 + half
    ix, iy = int(px_x), int(px_y)
    if lo <= ix < hi and lo <= iy < hi:
        sx = (px_x - lo) / half - 1.0
        sy = (px_y - lo) / half - 1.0
        reach = math.tan(SQUARE_REACH)
        gx, gy = sx * reach, sy * reach
        n = math.sqrt(gx * gx + gy * gy + 1.0)
        return SURFACES[world](surf_state(world), gx / n, gy / n, 1.0 / n), 1.0
    if world == "saturn":
        bar = max(1, int(round(half * 0.16)))
        if size // 2 - bar <= iy < size // 2 + bar:
            rho = abs(ix + 0.5 - size / 2.0) / half
            op, rc = ring_at(rho)
            if op > 0.3:
                return rc, 1.0
    return None, 0.0


def render_body(world, size, mode, oversample=4):
    """``mode``: globe (sky), icon (map icon: stronger light, crisp edge) or square. Box-filtered here."""
    img = Image.new("RGBA", (size, size), CLEAR)
    px = img.load()
    half = size / 2.0
    n = 2 if mode == "square" else oversample
    for py in range(size):
        for pxx in range(size):
            r = g = b = cover = 0.0
            for sy in range(n):
                for sx in range(n):
                    fx, fy = pxx + (sx + 0.5) / n, py + (sy + 0.5) / n
                    if mode == "square":
                        c, a = square_sample(world, fx, fy, size)
                    else:
                        c, a = globe_sample(world, (fx - half) / half, (fy - half) / half, mode == "icon")
                    if a > 0.0:
                        r += c[0] * a
                        g += c[1] * a
                        b += c[2] * a
                        cover += a
            if cover <= 0.0:
                continue
            alpha = cover / (n * n)
            if mode == "icon":
                if alpha < 0.5:
                    continue
                alpha = 1.0
            px[pxx, py] = (int(clamp(r / cover) * 255.0 + 0.5), int(clamp(g / cover) * 255.0 + 0.5),
                           int(clamp(b / cover) * 255.0 + 0.5), int(alpha * 255.0 + 0.5))
    return img


SKY = {}
GUI = {}
for _id in WORLDS:
    SKY["solar_%s.png" % _id] = (lambda w=_id: render_body(w, SKY_SIZE, "globe"))
    SKY["square/solar_%s.png" % _id] = (lambda w=_id: render_body(w, SKY_SIZE, "square"))
    GUI["%s.png" % _id] = (lambda w=_id: render_body(w, GUI_SIZE, "icon"))


# --- map icons of the worlds that have no sky body here -----------------------------------------------------
# The rocket console's map needs an icon for every destination and for the sun. These ten worlds get their sky
# bodies from tools/gen_sky_textures.py; here they only get a 32x32 map icon in the family style, from each world's
# own block palette (tools/gen_planet_textures.py) and PlanetAccents. Ids are the destinations' lang ids.
def great_arcs(name, count, width):
    """Random great-circle arcs: (normal, centre, reach, width). A point is on an arc when it is close to the
    circle's plane and within ``reach`` of the arc's centre."""
    rng = random.Random(seed_for(name + "/arcs"))
    out = []
    while len(out) < count:
        n = (rng.uniform(-1, 1), rng.uniform(-1, 1), rng.uniform(-0.5, 0.5))
        c = (rng.uniform(-0.8, 0.8), rng.uniform(-0.8, 0.8), rng.uniform(0.3, 1.0))
        ln = math.sqrt(n[0] ** 2 + n[1] ** 2 + n[2] ** 2)
        lc = math.sqrt(c[0] ** 2 + c[1] ** 2 + c[2] ** 2)
        if ln < 0.3 or lc < 0.3:
            continue
        out.append(((n[0] / ln, n[1] / ln, n[2] / ln), (c[0] / lc, c[1] / lc, c[2] / lc),
                    rng.uniform(0.8, 1.5), width * rng.uniform(0.7, 1.3)))
    return out


def arc_cover(arcs, x, y, z, wobble):
    best = 0.0
    for n, c, reach, width in arcs:
        d = abs(x * n[0] + y * n[1] + z * n[2] + wobble)
        if d >= width:
            continue
        far = math.sqrt((x - c[0]) ** 2 + (y - c[1]) ** 2 + (z - c[2]) ** 2)
        if far < reach:
            best = max(best, (1.0 - d / width) * clamp((reach - far) * 4.0))
    return best


def surf_home(st, x, y, z):
    n = st["n"]
    land = n.fbm(x * 1.5 + 2.0, y * 1.5 + 7.0, z * 1.5, 4)
    sea = ramp3([(0.06, 0.16, 0.44), (0.10, 0.28, 0.62), (0.16, 0.42, 0.76)], (land - 0.2) * 3.0)
    c = sea
    if land > 0.52:
        dry = n.fbm(x * 2.6 + 11, y * 2.6, z * 2.6 + 3, 3) - abs(y) * 0.25
        ground = ramp3([(0.14, 0.42, 0.16), (0.24, 0.56, 0.22), (0.50, 0.58, 0.28), (0.74, 0.64, 0.38)],
                       dry * 1.6 - 0.2)
        c = lerp3(sea, ground, clamp((land - 0.52) * 30.0))
    cap = abs(y) + (n.fbm(x * 4, y * 4, z * 4 + 5, 2) - 0.5) * 0.18
    if cap > 0.86:
        c = lerp3(c, (0.95, 0.97, 1.0), clamp((cap - 0.86) * 14.0))
    cloud = n.fbm(x * 2.2 + y * 1.2 + 30, y * 4.4 + 9, z * 2.2, 4)
    return lerp3(c, (0.96, 0.97, 0.98), clamp((cloud - 0.53) * 6.0) * 0.92)


def surf_luna(st, x, y, z):
    n = st["n"]
    c = ramp3([(0.52, 0.53, 0.54), (0.64, 0.65, 0.66), (0.76, 0.77, 0.78), (0.86, 0.87, 0.88)],
              n.fbm(x * 2.4 + 4, y * 2.4, z * 2.4, 4) * 1.3 - 0.15)
    mare = n.fbm(x * 1.25 + 21, y * 1.25 + 5, z * 1.25, 3)
    c = lerp3(c, (0.30, 0.31, 0.34), clamp((mare - 0.50) * 9.0) * 0.85)      # lunar basalt
    return mul3(c, crater_shade(st["craters"], x, y, z, 0.38, 0.30))


def surf_mars(st, x, y, z):
    n = st["n"]
    c = ramp3([(0.56, 0.24, 0.12), (0.71, 0.33, 0.16), (0.80, 0.42, 0.22), (0.88, 0.60, 0.40)],
              n.fbm(x * 2.2, y * 2.2 + 8, z * 2.2, 4) * 1.3 - 0.15)
    mare = n.fbm(x * 1.5 + 13, y * 1.9 + 3, z * 1.5, 3) - abs(y + 0.15) * 0.18
    c = lerp3(c, (0.26, 0.13, 0.10), clamp((mare - 0.46) * 9.0) * 0.82)      # the dark maria
    c = mul3(c, crater_shade(st["craters"], x, y, z, 0.22, 0.14))
    cap = -y + (n.fbm(x * 5 + 2, y * 5, z * 5, 2) - 0.5) * 0.14
    if cap > 0.80:
        c = lerp3(c, (0.97, 0.94, 0.90), clamp((cap - 0.80) * 16.0))
    if y > 0.90:
        c = lerp3(c, (0.92, 0.86, 0.80), clamp((y - 0.90) * 14.0))
    return c


def surf_greenxertz(st, x, y, z):
    n = st["n"]
    t = n.fbm(x * 2.0 + 3, y * 2.0, z * 2.0, 4)
    c = ramp3([(0.08, 0.26, 0.13), (0.11, 0.38, 0.19), (0.18, 0.56, 0.30), (0.25, 0.75, 0.44), (0.52, 0.90, 0.50)],
              t * 1.5 - 0.25)
    sea = n.fbm(x * 1.6 + 40, y * 1.6 + 9, z * 1.6, 3)
    c = lerp3(c, (0.07, 0.30, 0.36), clamp((sea - 0.56) * 12.0) * 0.9)       # teal seas
    glow = n.fbm(x * 6 + 5, y * 6, z * 6 + 2, 2)
    return lerp3(c, (0.65, 1.0, 0.30), clamp((glow - 0.66) * 9.0) * 0.7)     # glowcap groves


def cindara_crack(st, x, y, z):
    n = st["n"]
    wx = (n.fbm(x * 2.0 + 50, y * 2.0, z * 2.0, 2) - 0.5) * 0.5
    a = abs(n.fbm(x * 2.3 + 7 + wx, y * 2.3 + wx, z * 2.3, 2) - 0.5)
    b = abs(n.fbm(x * 1.7 + 60, y * 1.7 + 31 - wx, z * 1.7 + 9, 2) - 0.5) * 1.5
    return min(a, b)


def surf_cindara(st, x, y, z):
    n = st["n"]
    c = ramp3([(0.22, 0.14, 0.12), (0.33, 0.21, 0.15), (0.45, 0.28, 0.19), (0.56, 0.36, 0.24)],
              n.fbm(x * 3.0, y * 3.0 + 5, z * 3.0, 3) * 1.4 - 0.2)
    e = cindara_crack(st, x, y, z)
    return lerp3(c, (0.62, 0.20, 0.08), clamp(1.0 - e / 0.06) * 0.55)        # scorched edges of the plates


def glow_cindara(st, x, y, z):
    e = cindara_crack(st, x, y, z)
    if e >= 0.04:
        return None
    t = 1.0 - e / 0.04
    return lerp3((1.0, 0.36, 0.10), (1.0, 0.74, 0.36), t), clamp(t * 2.2) * 0.95


def surf_glacira(st, x, y, z):
    n = st["n"]
    t = n.fbm(x * 2.0, y * 2.0, z * 2.0 + 4, 4)
    c = ramp3([(0.12, 0.34, 0.56), (0.20, 0.50, 0.74), (0.42, 0.76, 0.94), (0.76, 0.92, 1.0), (0.96, 0.99, 1.0)],
              t * 1.6 - 0.22)
    cap = abs(y) + (n.fbm(x * 3 + 8, y * 3, z * 3, 3) - 0.5) * 0.45
    c = lerp3(c, (0.97, 0.99, 1.0), clamp((cap - 0.52) * 5.0))               # the ice sheets reach far down
    rift = abs(n.fbm(x * 2.6 + 70, y * 2.6 + 3, z * 2.6, 2) - 0.5)
    return lerp3(c, (0.10, 0.30, 0.54), clamp(1.0 - rift / 0.03) * 0.65 * clamp(1.4 - cap * 1.4))


def nyx_glint(st, x, y, z):
    n = st["n"]
    return n.fbm(x * 4.2 + 3, y * 4.2 + 17, z * 4.2, 2)


def surf_nyxara(st, x, y, z):
    n = st["n"]
    t = n.fbm(x * 2.2 + 2, y * 2.2, z * 2.2, 4)
    c = ramp3([(0.16, 0.11, 0.30), (0.24, 0.16, 0.42), (0.34, 0.19, 0.58), (0.46, 0.25, 0.72), (0.61, 0.36, 0.90)],
              t * 1.5 - 0.22)
    vein = abs(n.fbm(x * 2.8 + 90, y * 2.8, z * 2.8 + 6, 2) - 0.5)
    return lerp3(c, (0.61, 0.36, 0.90), clamp(1.0 - vein / 0.035) * 0.6)     # crystal seams


def glow_nyxara(st, x, y, z):
    g = nyx_glint(st, x, y, z)
    if g <= 0.72:
        return None
    return (0.90, 0.83, 0.98), clamp((g - 0.72) * 16.0) * 0.95               # nyx prisms catching the light


def surf_europa(st, x, y, z):
    n = st["n"]
    c = ramp3([(0.72, 0.70, 0.62), (0.84, 0.82, 0.74), (0.93, 0.91, 0.84), (0.98, 0.97, 0.92)],
              n.fbm(x * 2.0, y * 2.0, z * 2.0 + 6, 4) * 1.4 - 0.15)
    chaos = n.fbm(x * 1.7 + 25, y * 1.7, z * 1.7 + 12, 3)
    c = lerp3(c, (0.70, 0.52, 0.38), clamp((chaos - 0.60) * 7.0) * 0.5)      # chaos terrain
    wob = (n.fbm(x * 3 + 5, y * 3 + 5, z * 3, 2) - 0.5) * 0.10
    line = arc_cover(st["arcs"], x, y, z, wob)
    return lerp3(c, (0.60, 0.32, 0.20), clamp(line * 1.6) * 0.9)             # the lineae


def surf_titan(st, x, y, z):
    n = st["n"]
    band = 0.5 + 0.26 * math.sin(y * 5.2 + 0.6) + (n.fbm(x * 1.2, y * 3.2, z * 1.2 + 1, 3) - 0.5) * 0.5
    c = ramp3([(0.62, 0.36, 0.14), (0.80, 0.52, 0.22), (0.90, 0.64, 0.30), (0.97, 0.78, 0.44)], band)
    c = lerp3(c, (0.50, 0.28, 0.12), clamp((-y - 0.50) * 3.0) * 0.6)         # the dark polar hood
    haze = clamp((0.42 - z) / 0.42)                                          # thick haze: the limb goes soft
    return lerp3(c, (0.86, 0.58, 0.34), haze * 0.75)


def _init_luna(st):
    st["craters"] = crater_field("luna", 34, 0.05, 0.22, 2.0)


def _init_mars(st):
    st["craters"] = crater_field("mars", 12, 0.05, 0.14, 2.0)


def _init_europa(st):
    st["arcs"] = great_arcs("europa", 12, 0.04)


ICON_SURFACES = {"home": surf_home, "luna": surf_luna, "mars": surf_mars, "greenxertz": surf_greenxertz,
                 "cindara": surf_cindara, "glacira": surf_glacira, "nyxara": surf_nyxara, "europa": surf_europa,
                 "titan": surf_titan}
SURFACES.update(ICON_SURFACES)
for _id in ICON_SURFACES:
    BODY_RADIUS[_id] = 0.8
STATE_INIT.update({"luna": _init_luna, "mars": _init_mars, "europa": _init_europa})
SURFACE_GLOW.update({"cindara": glow_cindara, "nyxara": glow_nyxara})

# The Orbital Station is not a globe: a ring on four spokes round a hub, two solar wings on a truss.
ST_STEEL = [(54, 62, 76), (92, 104, 122), (140, 152, 168), (190, 200, 212), (232, 238, 244)]
ST_PANEL = [(20, 44, 96), (34, 74, 150), (64, 118, 204)]
ST_TEAL = [(23, 98, 91), (46, 196, 182), (170, 246, 236)]   # PlanetAccents' station pair and a glint


def render_station(size=32, n=4):
    img = Image.new("RGBA", (size, size), CLEAR)
    px = img.load()
    k = size / 32.0

    def sample(fx, fy):
        x, y = (fx - size / 2.0) / k, (fy - size / 2.0) / k                  # 32-px design space, origin centre
        lit = clamp(0.5 - (x * 0.42 + y * 0.50) / 14.0)                      # the family's top-left key light
        r = math.hypot(x, y)
        if r <= 3.2:                                                         # hub and its window
            return pick(ST_TEAL, 0.45 + lit * 0.5 if r > 1.3 else 0.99)
        if r <= 4.6:
            return pick(ST_STEEL, lit * 0.9 + 0.1)
        if 7.6 <= r <= 10.6:                                                 # habitat ring
            edge = 0.0 if r < 8.3 else (0.25 if r > 9.9 else 0.5)
            return pick(ST_STEEL, clamp(lit * 0.8 + edge * 0.45))
        ax, ay = abs(x), abs(y)
        if 11.6 <= ax <= 15.6 and ay <= 6.4:                                 # solar wings
            if ax < 12.2 or ax > 15.0 or ay > 5.8:
                return ST_STEEL[1]
            if int((y + 6.4) / 2.14) != int((y + 5.9) / 2.14):
                return ST_PANEL[0]
            return ST_PANEL[2] if (x * 0.42 + y * 0.50) < -4.0 else ST_PANEL[1]
        if ay <= 0.9 and r < 11.6:                                           # truss through the hub
            return ST_STEEL[2]
        if ax <= 0.9 and r < 7.6:                                            # the other two spokes
            return ST_STEEL[1]
        return None

    for py in range(size):
        for pxx in range(size):
            acc, cover = [0.0, 0.0, 0.0], 0
            for sy in range(n):
                for sx in range(n):
                    c = sample(pxx + (sx + 0.5) / n, py + (sy + 0.5) / n)
                    if c is not None:
                        acc = [acc[i] + c[i] for i in range(3)]
                        cover += 1
            if cover * 2 >= n * n:
                px[pxx, py] = (int(acc[0] / cover + 0.5), int(acc[1] / cover + 0.5), int(acc[2] / cover + 0.5), 255)
    return img


SUN_SIZE = 48
SUN_DISC = 14.0    # disc radius in texels (a 28 px disc)
SUN_GLOW = 23.0    # the corona has faded to nothing here


def render_sun(size=SUN_SIZE, n=4):
    """The map's sun: a yellow-white disc that warms to orange at the limb, inside a soft corona. The only icon with
    soft alpha."""
    img = Image.new("RGBA", (size, size), CLEAR)
    px = img.load()
    k = size / float(SUN_SIZE)
    core, mid, rim, corona = hexc("#FFFBE0"), hexc("#FFE27A"), hexc("#F09A2C"), hexc("#FFBE5A")
    for py in range(size):
        for pxx in range(size):
            r = g = b = cover = 0.0
            for sy in range(n):
                for sx in range(n):
                    d = math.hypot(pxx + (sx + 0.5) / n - size / 2.0, py + (sy + 0.5) / n - size / 2.0) / k
                    if d <= SUN_DISC:
                        t = d / SUN_DISC
                        c = lerp3(core, mid, clamp(t / 0.80) ** 2.0) if t < 0.80 else lerp3(mid, rim, (t - 0.80) / 0.20)
                        a = 1.0
                    elif d < SUN_GLOW:
                        t = (d - SUN_DISC) / (SUN_GLOW - SUN_DISC)
                        c, a = lerp3(rim, corona, clamp(t * 3.0)), 0.62 * (1.0 - t) ** 2.4
                    else:
                        continue
                    r, g, b, cover = r + c[0] * a, g + c[1] * a, b + c[2] * a, cover + a
            if cover > 0.0:
                alpha = int(cover / (n * n) * 255.0 + 0.5)
                if alpha > 0:
                    px[pxx, py] = (int(clamp(r / cover) * 255.0 + 0.5), int(clamp(g / cover) * 255.0 + 0.5),
                                   int(clamp(b / cover) * 255.0 + 0.5), alpha)
    return img


GUI_EXTRA = {}
for _id in ICON_SURFACES:
    GUI_EXTRA["%s.png" % _id] = (lambda w=_id: render_body(w, GUI_SIZE, "icon"))
GUI_EXTRA["station.png"] = render_station
GUI_EXTRA["sun.png"] = render_sun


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


SECTIONS = ("block", "item", "sky", "gui", "gui_extra", "core")


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--force", action="store_true", help="overwrite the assets this script owns")
    ap.add_argument("--out", help="render into this directory instead of the mod's assets (Core into DIR/core)")
    ap.add_argument("--only", help="comma-separated sections: " + ", ".join(SECTIONS))
    ap.add_argument("--core-out", default=CORE_DEFAULT, help="Neroland Core's textures folder for the ores and raw "
                    "materials (default: the sibling neroland-core checkout; skipped when that folder is missing)")
    ap.add_argument("--multiloader", "--common", action="store_true", help="accepted for genAssets; always on")
    args = ap.parse_args(argv)
    only = set(args.only.split(",")) if args.only else set(SECTIONS)
    unknown = only - set(SECTIONS)
    if unknown:
        ap.error("unknown section(s): " + ", ".join(sorted(unknown)))
    force = args.force or bool(args.out)
    tex = args.out if args.out else os.path.join(ASSETS, "textures")

    if "block" in only:
        print("gen_solar_art: blocks")
        for name, make in BLOCKS.items():
            save(make, os.path.join(tex, "block", name + ".png"), force)
    if "item" in only:
        print("gen_solar_art: items")
        for name, make in ITEMS.items():
            save(make, os.path.join(tex, "item", name + ".png"), force)
    if "sky" in only:
        print("gen_solar_art: sky bodies")
        for name, make in SKY.items():
            save(make, os.path.join(tex, "sky", *name.split("/")), force, optimize=True)
    if "gui" in only:
        print("gen_solar_art: map icons")
        for name, make in GUI.items():
            save(make, os.path.join(tex, "gui", "planet", name), force, optimize=True)
    if "gui_extra" in only:
        print("gen_solar_art: map icons of the other worlds, the station and the sun")
        for name, make in GUI_EXTRA.items():
            save(make, os.path.join(tex, "gui", "planet", name), force, optimize=True)
    if "core" in only:
        core = os.path.join(args.out, "core") if args.out else args.core_out
        if not args.out and not os.path.isdir(core):
            print("gen_solar_art: Neroland Core textures folder not found, skipping (%s)" % core)
        else:
            print("gen_solar_art: Neroland Core textures")
            for name, make in CORE.items():
                save(make, os.path.join(core, *name.split("/")), force, namespace="nerolandcore")
    return 0


if __name__ == "__main__":
    sys.exit(main())
