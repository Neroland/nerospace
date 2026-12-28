#!/usr/bin/env python3
"""
Asteroid Belt art generator: the belt's rock, the derelict ship's hull, the belt gear, the drifting rocks and the
map and sky art of the Asteroid Belt.

Everything is produced here, textures and the model JSON that goes with them, so the art can be re-rendered:

* ``textures/block/*.png`` 16x16 (animated ones are vertical strips with a ``.png.mcmeta``), with their
  ``blockstates/``, ``models/block/``, ``models/item/`` and ``items/`` JSON (section ``block``; the JSON is skipped
  with ``--out``):
  asteroid_rock, asteroid_regolith, chondrite, asteroid_bricks, shield_panel (+ ``_top``), derelict_plating,
  derelict_deck, derelict_window, derelict_lamp (+ ``_top``), derelict_hatch (+ ``_edge``), drive_core
  (``_cage``, ``_plate``, ``_rotor``, ``_rotor_top``), derelict_docking_ring (+ ``_edge``, ``_corner``, ``_side``)
  and drift_catcher (``_side``, ``_top``, ``_arm``, ``_lamp``, ``_lamp_on``).
* ``textures/item/*.png`` (section ``item``): mag_boots, manoeuvring_thruster and rad_gauge in the suit-module
  family of tools/gen_suit_art.py, asteroid_belt_compass in the destination-compass family of
  tools/gen_solar_art.py, and rock_harpoon (the sheet of the 3D ``models/item/rock_harpoon.json``).
* ``textures/gui/planet/asteroid_belt.png`` (32x32), ``textures/sky/solar_asteroid_belt.png`` and
  ``textures/sky/square/solar_asteroid_belt.png`` (64x64): three rocks, not a globe (sections ``gui``, ``sky``).
* ``textures/gui/drift_catcher.png``: the Drift Catcher's panel, a member of tools/gen_gui_hull.py's family
  (section ``gui``).
* ``textures/entity/drifter.png``, ``drifter_iridium.png``, ``drifter_ice.png`` (128x128: one sheet, three rock
  shapes, see DRIFTER_SHAPES and client/DrifterModel.java) and ``harpoon_head.png`` (32x32, HARPOON_HEAD and
  client/HarpoonHeadModel.java) (section ``entity``).

The three new suit HUD icons (mag_boots, manoeuvring_thruster, rad_gauge) live in tools/gen_suit_art.py with the
rest of ``suit_hud.png``.

Material identities
    Belt rock   warm grey-brown stone (#3A322C, #6E6258, #A3937F) with ochre dust (#D8A858)
    Chondrite   near-black matrix with round pale and gold chondrules
    Shield      crinkled gold foil in overlapping sheets, held in a bevelled lead frame
    Derelict    cold weathered blue-grey steel: rust streaks, scorched edges, faded orange stripes, dying teal lights
    Belt gear   steel with ochre and orange accents

Deterministic: every noise body is seeded from the md5 of the asset name and nothing is resampled with a filter, so a
re-render is byte-identical. Standard library and Pillow only.
ADDITIVE-ONLY like the other generators: an existing file is kept unless ``--force`` is passed.

Usage
    python3 tools/gen_belt_art.py                   # fill in whatever is missing
    python3 tools/gen_belt_art.py --force           # re-render every asset this script owns
    python3 tools/gen_belt_art.py --out DIR         # render the textures into DIR instead (review; no JSON)
    python3 tools/gen_belt_art.py --only block,item # sections: block, item, gui, sky, entity
"""
import argparse
import json
import math
import os
import random
import sys

try:
    from PIL import Image
except ModuleNotFoundError:
    print("gen_belt_art: Pillow not installed; skipping (pip install pillow).")
    sys.exit(0)

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_gui_hull as hull  # noqa: E402
import gen_solar_art as sol  # noqa: E402
import gen_suit_art as suit  # noqa: E402
from neroland_style import save_block  # noqa: E402
from gen_solar_art import (CLEAR, Noise3, clamp, mix, new_img, pick, rgba, seed_for, shade, spread,  # noqa: E402
                           stone_body, tile_noise, voronoi)

REPO_ROOT = sol.REPO_ROOT
ASSETS = sol.ASSETS
S = 16
NS = "nerospace:"

# --- palettes (dark -> light) -------------------------------------------------------------------------------
ROCK = [(42, 36, 32), (58, 50, 44), (74, 65, 57), (92, 81, 71), (110, 98, 88), (136, 122, 106), (163, 147, 127)]
OCHRE = [(132, 92, 40), (176, 128, 58), (216, 168, 88), (242, 208, 136)]
CHON = [(19, 17, 20), (26, 23, 26), (34, 30, 32), (45, 40, 40)]
CHON_PALE = [(116, 108, 96), (176, 166, 144), (222, 212, 190)]
GOLD = [(104, 70, 26), (146, 102, 38), (188, 138, 58), (216, 168, 88), (240, 204, 128), (255, 238, 184)]
LEAD = [(34, 38, 48), (52, 58, 70), (74, 82, 96), (100, 110, 126), (132, 142, 158)]
STEEL = [(26, 31, 39), (40, 49, 59), (56, 68, 80), (76, 90, 103), (100, 115, 128), (130, 144, 154), (164, 176, 182)]
RUST = [(70, 38, 26), (106, 56, 32), (142, 80, 42), (176, 106, 58)]
SCORCH = [(12, 12, 15), (20, 20, 24), (30, 31, 36)]
STRIPE = [(120, 78, 48), (164, 104, 54), (196, 128, 62)]       # the faded hazard orange
TEAL = [(18, 46, 48), (30, 84, 82), (52, 138, 128), (86, 196, 178), (170, 246, 232)]
VIOLET = [(30, 16, 56), (62, 34, 112), (104, 62, 178), (150, 104, 232), (206, 176, 255)]
GEAR = [(28, 32, 42), (52, 60, 74), (84, 96, 114), (122, 136, 156), (168, 182, 200), (222, 230, 240)]
ORANGE = [(150, 70, 22), (216, 110, 30), (255, 150, 52)]
INK = (16, 18, 24)
VOID = (8, 9, 12)


def rng_for(name):
    return random.Random(seed_for(name))


def put(px, x, y, c, a=255):
    """Wrapped pixel write, so a feature that runs off one edge comes back on the other and the tile stays seamless."""
    px[x % S, y % S] = rgba(c, a)


def blend(px, x, y, c, t):
    x, y = x % S, y % S
    px[x, y] = rgba(mix(px[x, y][:3], c, t))


def body(name, ramp, cells=4, grain=0.2, contrast=1.6, w=S, h=S):
    """A noise body of any size picked off ``ramp`` (``stone_body`` for sheets that are not 16x16)."""
    rng = rng_for(name)
    field = tile_noise(rng, w, h, cells, cells, 3)
    img = new_img(w, h)
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = (field[y][x] - 0.5) * contrast + 0.5 + (rng.random() - 0.5) * grain
            px[x, y] = rgba(pick(ramp, clamp(t, 0.0, 0.999)))
    return img, rng


def strip(frames):
    """Animation frames stacked into the vertical strip Minecraft reads."""
    w, h = frames[0].size
    out = new_img(w, h * len(frames))
    for i, f in enumerate(frames):
        out.paste(f, (0, i * h))
    return out


# --- belt rock ----------------------------------------------------------------------------------------------
def gen_asteroid_rock():
    """The terrain rock: a calm, low-contrast body (it covers whole asteroids), a few shallow scarps that catch the
    key light, two pin pits and a grain of ochre. Nothing in it is big enough to be spotted repeating."""
    img, rng = stone_body("asteroid_rock", ROCK[1:5], cells=4, grain=0.2, contrast=1.15)
    px = img.load()
    for x, y in spread(rng, 4, 6):
        n = rng.randint(2, 3)
        for i in range(n):
            put(px, x + i, y - (i // 2), ROCK[5])
            put(px, x + i, y - (i // 2) + 1, ROCK[1])
    for x, y in spread(rng, 2, 7):
        put(px, x, y, ROCK[0])
        put(px, x + 1, y + 1, ROCK[5])
    x, y = spread(rng, 1, 8)[0]
    put(px, x, y, OCHRE[0])
    return img


def gen_asteroid_regolith():
    """Pebbly dust: a pale powder bed, rounded pebbles lit from the top-left with a shadow under them, ochre grit."""
    img, rng = stone_body("asteroid_regolith", [ROCK[3], ROCK[4], ROCK[4], ROCK[5]], cells=5, grain=0.5, contrast=1.2)
    px = img.load()
    for i, (x, y) in enumerate(spread(rng, 7, 4)):
        w, h = rng.choice(((2, 2), (3, 2), (2, 2), (3, 3)))
        tone = rng.choice((2, 3))
        for dy in range(h):
            for dx in range(w):
                if (w, h) == (3, 3) and (dx, dy) in ((0, 0), (2, 0), (0, 2), (2, 2)):
                    continue
                c = ROCK[tone + 1]
                if dy == 0 or dx == 0:
                    c = ROCK[min(6, tone + 3)]
                if dy == h - 1 and dx == w - 1:
                    c = ROCK[tone]
                put(px, x + dx, y + dy, c)
        for dx in range(1, w + 1):
            put(px, x + dx, y + h, ROCK[1])
        put(px, x + w, y + h - 1, ROCK[2])
    for x, y in spread(rng, 6, 3):
        put(px, x, y, OCHRE[rng.choice((1, 2, 2))])
    for x, y in spread(rng, 5, 3):
        put(px, x, y, ROCK[6])
    return img


def chondrule(px, x, y, r, ramp, dark):
    """A round inclusion: lit top-left, toned bottom-right, a dark rim pixel under it."""
    if r == 0:
        put(px, x, y, ramp[1])
        return
    cells = ((0, 0), (1, 0), (0, 1), (1, 1)) if r == 1 else \
        ((1, 0), (0, 1), (1, 1), (2, 1), (1, 2), (0, 0), (2, 0), (0, 2), (2, 2))
    size = 2 if r == 1 else 3
    for dx, dy in cells:
        if r == 2 and (dx, dy) in ((0, 0), (2, 0), (0, 2), (2, 2)):
            put(px, x + dx, y + dy, mix(ramp[0], dark, 0.45))
            continue
        k = 2 if dx + dy == 0 or (r == 2 and (dx, dy) in ((1, 0), (0, 1))) else (0 if dx + dy >= size + (r - 1) else 1)
        put(px, x + dx, y + dy, ramp[k])
    put(px, x + size, y + size, dark)


def gen_chondrite():
    """Near-black matrix studded with round chondrules, pale and gold, and pin flecks of metal."""
    img, rng = stone_body("chondrite", CHON, cells=4, grain=0.35, contrast=1.5)
    px = img.load()
    gold = [OCHRE[0], OCHRE[2], OCHRE[3]]
    for i, (x, y) in enumerate(spread(rng, 8, 5)):
        ramp = gold if i % 3 == 1 else CHON_PALE
        chondrule(px, x, y, (2, 1, 1, 2, 1, 0, 1, 0)[i % 8], ramp, CHON[0])
    for x, y in spread(rng, 6, 3):
        if px[x, y][:3] in CHON:
            put(px, x, y, rng.choice((CHON_PALE[0], OCHRE[0], (74, 70, 72))))
    return img


def gen_asteroid_bricks():
    """Large cut blocks, two courses of 16x8 in running bond: sawn faces with a drafted margin, a chondrule or two
    left showing in the cut, a chipped corner, ochre dust packed into the joints."""
    rng = rng_for("asteroid_bricks")
    field = tile_noise(rng, S, S, 4, 4, 2)
    img = new_img()
    px = img.load()
    for y in range(S):
        course, ry = y // 8, y % 8
        for x in range(S):
            rx = (x - (0 if course == 0 else 8)) % S
            if ry == 7 or rx == 15:
                c = ROCK[0] if rng.random() < 0.72 else OCHRE[0]
            elif ry == 0 or rx == 0:
                c = ROCK[5] if (rx + ry) % 7 else ROCK[6]
            elif ry == 6 or rx == 14:
                c = ROCK[1]
            elif ry == 1 or rx == 1 or ry == 5 or rx == 13:
                c = ROCK[3]                                        # the drafted margin
            else:
                t = field[y][x] + (rng.random() - 0.5) * 0.25
                c = ROCK[2] if t < 0.5 else ROCK[3]
                if (rx + ry * 3) % 9 == 0:
                    c = ROCK[4]                                    # saw marks
            px[x, y] = rgba(c)
    chondrule(px, 5, 2, 1, CHON_PALE, ROCK[1])
    chondrule(px, 1, 11, 1, [OCHRE[0], OCHRE[2], OCHRE[3]], ROCK[1])
    put(px, 11, 3, CHON_PALE[1])
    put(px, 13, 12, OCHRE[1])
    for x, y, c in ((14, 6, ROCK[0]), (13, 6, ROCK[0]), (14, 5, ROCK[1]), (7, 8, ROCK[0]), (6, 8, ROCK[1])):
        put(px, x, y, c)                                           # chipped corners
    return img


# --- shield panel -------------------------------------------------------------------------------------------
def lead_frame(px, rng, x0=0, y0=0, x1=S, y1=S):
    """A two-pixel bevelled lead frame: lit outer top-left, shaded bottom-right, a dark inner lip."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            d = min(x - x0, y - y0, x1 - 1 - x, y1 - 1 - y)
            if d > 1:
                continue
            tl = (x - x0 == d and x - x0 <= y - y0 and x - x0 < y1 - 1 - y) or \
                 (y - y0 == d and y - y0 <= x - x0 and y - y0 < x1 - 1 - x)
            if d == 0:
                c = LEAD[4] if tl else LEAD[1]
            else:
                c = LEAD[3] if tl else LEAD[2]
            if rng.random() < 0.12:
                c = shade(c, 0.92)
            px[x, y] = rgba(c)


def gen_shield_panel():
    """Side: three overlapping sheets of crinkled gold foil in a bevelled lead frame, pinned by lead studs."""
    rng = rng_for("shield_panel")
    img = new_img()
    px = img.load()
    crinkle = tile_noise(rng, S, S, 8, 8, 2)
    for y in range(2, 14):
        sheet = (y - 2) // 4
        ry = (y - 2) % 4
        for x in range(2, 14):
            ridge = (x + y * 2 + sheet * 5) % 6
            t = crinkle[y][x]
            k = 3
            if ridge == 0:
                k = 5
            elif ridge == 1:
                k = 4
            elif ridge == 4:
                k = 2
            if t > 0.62:
                k = min(5, k + 1)
            elif t < 0.36:
                k = max(1, k - 1)
            if ry == 0:
                k = min(5, k + 1)                                  # the sheet's lit upper fold
            if ry == 3:
                k = 1 if (x + sheet) % 5 else 0                    # the overlap's shadow
            px[x, y] = rgba(GOLD[k])
    lead_frame(px, rng)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        px[x, y] = rgba(LEAD[4])
        px[x + 1 if x < 8 else x - 1, y] = rgba(LEAD[1])
    return img


def gen_shield_panel_top():
    """End: the lead backing plate, cross-seamed, with a square of foil let into the middle."""
    rng = rng_for("shield_panel_top")
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            c = LEAD[2] if rng.random() < 0.8 else LEAD[3]
            if x in (7, 8) or y in (7, 8):
                c = LEAD[1] if x == 8 or y == 8 else LEAD[3]
            px[x, y] = rgba(c)
    lead_frame(px, rng)
    for y in range(5, 11):
        for x in range(5, 11):
            edge = x in (5, 10) or y in (5, 10)
            if edge:
                c = LEAD[4] if (x == 5 or y == 5) and not (x == 10 or y == 10) else LEAD[0]
            else:
                c = GOLD[(5, 3, 4, 2, 4, 3)[(x + y * 2) % 6]]
            px[x, y] = rgba(c)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        px[x, y] = rgba(LEAD[4])
    return img


# --- derelict hull ------------------------------------------------------------------------------------------
def steel_body(name, lo=2, hi=4, cells=3, grain=0.3, w=S, h=S, ramp=STEEL):
    return body(name, ramp[lo:hi + 1], cells=cells, grain=grain, contrast=1.1, w=w, h=h)


def rust_run(px, rng, x, y, n, w=S, h=S, wrap=True):
    """A rust streak weeping down from (x, y): strongest at the source, thinning as it runs."""
    for i in range(n):
        yy = y + i
        if not wrap and yy >= h:
            break
        t = i / float(max(1, n - 1))
        c = RUST[2] if i == 0 else (RUST[1] if t < 0.6 else RUST[0])
        cur = px[x % w, yy % h][:3]
        px[x % w, yy % h] = rgba(mix(cur, c, 0.85 - 0.45 * t))
        if i > 0 and i < n - 1 and rng.random() < 0.3:
            sx = (x + rng.choice((-1, 1))) % w
            px[sx, yy % h] = rgba(mix(px[sx, yy % h][:3], RUST[0], 0.4))


def scorch(px, cx, cy, r, w=S, h=S, wrap=True, strength=1.0):
    """A soot burn: black at the heart, feathering out over the metal."""
    R = int(math.ceil(r))
    for dy in range(-R, R + 1):
        for dx in range(-R, R + 1):
            d = math.hypot(dx, dy)
            if d > r:
                continue
            x, y = cx + dx, cy + dy
            if wrap:
                x, y = x % w, y % h
            elif not (0 <= x < w and 0 <= y < h):
                continue
            t = clamp(1.0 - d / r) * strength
            k = t * 0.95 if (dx * 3 + dy * 5) % 4 else t * 0.7
            px[x, y] = rgba(mix(px[x, y][:3], SCORCH[0] if t > 0.6 else SCORCH[1], clamp(k)))


def rivet(px, x, y):
    put(px, x, y, STEEL[6])
    put(px, x + 1, y + 1, STEEL[0])


def hazard(x, y, phase=0):
    """Is (x, y) on an orange bar of a 45-degree hazard stripe (bars three wide, six apart)?"""
    return (x + y + phase) % 6 < 3


def gen_derelict_plating():
    """Hull plate gone cold: three staggered plates (a full-width seam and two offset butt joints), rivets that weep
    rust, a hazard band worn down to chips, a scorched corner and one status light that has nearly died."""
    img, rng = steel_body("derelict_plating", 3, 4, cells=3, grain=0.16)
    px = img.load()
    for x in range(S):                                             # the long seam
        put(px, x, 8, STEEL[1])
        put(px, x, 9, STEEL[5])
        put(px, x, 7, STEEL[2])
    for y in range(0, 8):                                          # upper butt joint
        put(px, 11, y, STEEL[1])
        put(px, 12, y, STEEL[5])
    for y in range(10, 16):                                        # lower butt joint
        put(px, 4, y, STEEL[1])
        put(px, 5, y, STEEL[5])
    worn = (4, 5, 9, 14)
    for y in range(2, 5):                                          # what is left of the hazard band
        for x in range(0, 11):
            if hazard(x, y) and (x not in worn or y == 3):
                put(px, x, y, STRIPE[2] if y == 2 else (STRIPE[1] if x % 4 else STRIPE[0]))
    for x, y in ((13, 1), (13, 5), (1, 11), (9, 11), (14, 11)):
        rivet(px, x, y)
    rust_run(px, rng, 14, 6, 2)
    rust_run(px, rng, 9, 12, 4)
    rust_run(px, rng, 2, 9, 3)
    scorch(px, 0, 15, 3.4, strength=0.85)
    put(px, 7, 13, TEAL[1])                                        # a status light, nearly out
    put(px, 8, 13, TEAL[3])
    put(px, 6, 13, STEEL[1])
    put(px, 9, 13, STEEL[1])
    put(px, 7, 14, STEEL[1])
    put(px, 8, 14, STEEL[1])
    put(px, 7, 12, STEEL[6])
    put(px, 8, 12, STEEL[6])
    return img


def gen_derelict_deck():
    """Deck grating: slotted bars in a worn frame, the void dark through the slots, one bar bent out of line, rust
    on the cross ribs and the ghost of orange edge marking."""
    rng = rng_for("derelict_deck")
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            edge = min(x, y, S - 1 - x, S - 1 - y)
            if edge == 0:
                c = STEEL[4] if (x == 0 or y == 0) and x != S - 1 and y != S - 1 else STEEL[1]
            else:
                ry = (y - 1) % 3
                rib = x in (5, 10)
                if rib:
                    c = STEEL[4] if ry != 2 else STEEL[2]
                elif ry == 0:
                    c = STEEL[5]
                elif ry == 1:
                    c = STEEL[3]
                else:
                    c = VOID if rng.random() < 0.8 else SCORCH[1]
                if rng.random() < 0.1 and ry != 2:
                    c = shade(c, 0.88)
            px[x, y] = rgba(c)
    for x in range(11, 15):                                        # a bar knocked down into its slot
        px[x, 7] = rgba(VOID)
        px[x, 8] = rgba(STEEL[4])
        px[x, 9] = rgba(STEEL[2])
    px[11, 7] = rgba(STEEL[3])
    for x, y in ((5, 2), (5, 3), (10, 11), (10, 12), (10, 13), (5, 9), (2, 5), (3, 5), (13, 14)):
        px[x, y] = rgba(mix(px[x, y][:3], RUST[2], 0.75))
    for x, y in ((6, 3), (9, 12), (5, 10)):
        px[x, y] = rgba(mix(px[x, y][:3], RUST[0], 0.6))
    for i in (0, 1, 2, 4, 5, 9, 10, 13, 14):                       # edge marking, mostly rubbed off
        px[i, 0] = rgba(mix(px[i, 0][:3], STRIPE[1], 0.8))
    for i in (2, 3, 7, 8, 12):
        px[i, 15] = rgba(mix(px[i, 15][:3], STRIPE[0], 0.7))
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
        px[x, y] = rgba(STEEL[6] if (x, y) == (0, 0) else STEEL[2])
    return img


def gen_derelict_window():
    """A viewport that has seen an impact: a rusted steel frame, dim tinted glass, frost creeping in from the
    corners, cracks running out from a punched-through hole. The glass is partly transparent and the hole fully."""
    rng = rng_for("derelict_window")
    img = new_img()
    px = img.load()
    frost = tile_noise(rng, S, S, 5, 5, 2)
    hx, hy = 10, 6
    for y in range(S):
        for x in range(S):
            edge = min(x, y, S - 1 - x, S - 1 - y)
            if edge == 0:
                c = STEEL[4] if (x == 0 or y == 0) and x != S - 1 and y != S - 1 else STEEL[1]
                px[x, y] = rgba(c)
            elif edge == 1:
                c = STEEL[2] if (x == 1 or y == 1) and x != S - 2 and y != S - 2 else STEEL[5]
                px[x, y] = rgba(c)
            else:
                corner = max(abs(x - 7.5), abs(y - 7.5)) / 6.0 + (frost[y][x] - 0.5) * 0.9
                glass = (34, 62, 72) if (x - y) % 7 else (60, 96, 104)
                if corner > 0.98:
                    px[x, y] = rgba((214, 230, 236), 232)
                elif corner > 0.80:
                    px[x, y] = rgba((150, 184, 196), 170)
                else:
                    px[x, y] = rgba(glass, 96)
    cracks = (((1, -1), 4), ((-1, 0), 6), ((0, 1), 6), ((1, 1), 3), ((-1, -1), 3), ((-1, 1), 5))
    for (dx, dy), n in cracks:
        x, y = hx, hy
        for i in range(n):
            x, y = x + dx, y + dy
            if i % 3 == 2:
                x += rng.choice((0, 1)) if dy else 0
                y += rng.choice((0, 1)) if dx and not dy else 0
            if 2 <= x <= 13 and 2 <= y <= 13:
                px[x, y] = rgba((226, 240, 244), 240)
    for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0)):
        px[hx + dx, hy + dy] = CLEAR
    px[hx + 1, hy + 1] = rgba((226, 240, 244), 240)
    px[hx - 1, hy - 1] = rgba((226, 240, 244), 240)
    for x, y in ((3, 0), (3, 1), (12, 14), (12, 15), (0, 9), (1, 9)):
        px[x, y] = rgba(mix(px[x, y][:3], RUST[2], 0.7))
    px[3, 2] = rgba(RUST[1], 200)
    return img


LAMP_SEGMENTS = ((2, 5), (7, 10), (12, 13))   # x ranges of the three tube segments; the last is the dead one


def lamp_frame(levels, name="derelict_lamp"):
    """One frame of the strip lamp: ``levels`` gives each live segment's brightness (0 off .. 4 full)."""
    img, rng = steel_body(name, 1, 3, cells=3, grain=0.25)
    px = img.load()
    for x in range(S):
        px[x, 0] = rgba(STEEL[5])
        px[x, 15] = rgba(STEEL[0])
        px[x, 4] = rgba(STEEL[0])
        px[x, 11] = rgba(STEEL[5])
    for y in range(S):
        px[0, y] = rgba(STEEL[4] if y else STEEL[5])
        px[15, y] = rgba(STEEL[0])
    for y in range(5, 11):                                         # the recessed trough
        for x in range(1, 15):
            px[x, y] = rgba(SCORCH[1] if y in (5, 10) else SCORCH[2])
    lit = list(levels) + [0]
    for i, (x0, x1) in enumerate(LAMP_SEGMENTS):
        k = lit[i]
        for x in range(x0, x1 + 1):
            if k == 0:
                core, rim = TEAL[0], SCORCH[2]
            else:
                core, rim = TEAL[min(4, k)], TEAL[max(0, k - 2)]
            px[x, 7] = rgba(core)
            px[x, 8] = rgba(core if k < 4 else mix(core, (255, 255, 255), 0.35))
            px[x, 6] = rgba(rim)
            px[x, 9] = rgba(rim)
        if k >= 3:                                                 # spill onto the trough walls
            for x in range(x0, x1 + 1):
                px[x, 5] = rgba(mix(SCORCH[1], TEAL[1], 0.6))
                px[x, 10] = rgba(mix(SCORCH[1], TEAL[1], 0.6))
    for x in (6, 11):                                              # tube brackets
        for y in range(5, 11):
            px[x, y] = rgba(STEEL[4] if y < 8 else STEEL[2])
    px[13, 7] = rgba(SCORCH[0])                                    # the dead segment is cracked
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        px[x, y] = rgba(STEEL[6])
        px[x + 1, y + 1] = rgba(STEEL[0])
    rust_run(px, rng, 9, 11, 4, wrap=False)
    rust_run(px, rng, 4, 12, 3, wrap=False)
    return img


LAMP_FRAMES = ((1, 1), (4, 4), (0, 0), (2, 4), (3, 1))
# (frame, ticks): a tired tube: long dim stretches, a stutter, a surge, a dropout.
LAMP_SEQUENCE = ((0, 34), (1, 2), (0, 3), (1, 1), (2, 5), (3, 16), (1, 3), (4, 22), (2, 2), (1, 2), (0, 18),
                 (4, 2), (1, 6), (0, 9), (2, 1))


def gen_derelict_lamp():
    return strip([lamp_frame(f) for f in LAMP_FRAMES])


def gen_derelict_lamp_top():
    """The lamp's housing cap: a ribbed heat sink between two end plates."""
    img, rng = steel_body("derelict_lamp_top", 2, 3, cells=3, grain=0.2)
    px = img.load()
    for y in range(S):
        for x in range(S):
            edge = min(x, y, S - 1 - x, S - 1 - y)
            if edge == 0:
                px[x, y] = rgba(STEEL[5] if (x == 0 or y == 0) and x != 15 and y != 15 else STEEL[0])
            elif 3 <= x <= 12 and 2 <= y <= 13:
                px[x, y] = rgba((STEEL[5], STEEL[3], SCORCH[2])[(y - 2) % 3])
    for x, y in ((1, 1), (13, 1), (1, 13), (13, 13)):
        px[x, y] = rgba(STEEL[6])
        px[x + 1, y + 1] = rgba(STEEL[0])
    rust_run(px, rng, 8, 3, 4, wrap=False)
    scorch(px, 12, 12, 2.5, wrap=False, strength=0.8)
    return img


def gen_derelict_hatch():
    """The hatch seen face on, as one picture: the frame's jambs (x 0-1, 14-15) and thin rails (y 0, 15) around two
    shutter leaves that meet on a toothed seam at x 8. Each leaf has a recessed panel of hazard chevrons worn thin, a
    lock boss sits over the seam with a dying light, rust weeps from the panel corners and soot lies along the sill.
    The model cuts its faces out of this."""
    img, rng = steel_body("derelict_hatch", 3, 4, cells=4, grain=0.2)
    px = img.load()
    for y in range(1, 15):
        for x in range(2, 14):
            left = x < 8
            lx = x - 2 if left else 13 - x                         # 0 at the jamb, 5 at the seam
            c = STEEL[4] if rng.random() < 0.8 else STEEL[3]
            if y == 1:
                c = STEEL[6]
            elif y == 14:
                c = STEEL[2]
            if 1 <= lx <= 4 and 3 <= y <= 12:                      # the recessed panel
                if lx == 1 or y == 3:
                    c = STEEL[1]
                elif y == 12:
                    c = STEEL[5]
                else:
                    c = STEEL[2]
                    if (lx + y) % 4 < 2:
                        c = STRIPE[2] if rng.random() < 0.72 else (STRIPE[0] if rng.random() < 0.5 else STEEL[2])
            px[x, y] = rgba(c)
    for y in range(1, 15):                                         # the toothed seam
        sx = 7 + ((y - 1) // 3) % 2
        px[sx, y] = rgba(SCORCH[0])
        if sx == 7:
            px[8, y] = rgba(STEEL[5])
        else:
            px[7, y] = rgba(STEEL[3])
    for y in range(6, 10):                                         # lock boss
        for x in range(6, 10):
            rim = x in (6, 9) or y in (6, 9)
            c = STEEL[1] if rim else SCORCH[1]
            if rim and (x == 6 or y == 6) and not (x == 9 or y == 9):
                c = STEEL[6]
            px[x, y] = rgba(c)
    px[7, 7] = rgba(TEAL[3])
    px[8, 7] = rgba(TEAL[1])
    px[7, 8] = rgba(TEAL[1])
    px[8, 8] = rgba(TEAL[0])
    for y in range(S):                                             # jambs
        for x in (0, 1, 14, 15):
            c = STEEL[5] if x in (0, 14) else STEEL[2]
            if y % 5 == 2:
                c = STEEL[6] if x in (0, 14) else STEEL[0]
            px[x, y] = rgba(c)
    for x in range(2, 14):                                         # rails
        px[x, 0] = rgba(STEEL[5] if x % 4 else STEEL[6])
        px[x, 15] = rgba(STEEL[1])
    rust_run(px, rng, 3, 12, 3, wrap=False)
    rust_run(px, rng, 12, 12, 3, wrap=False)
    rust_run(px, rng, 10, 1, 3, wrap=False)
    rust_run(px, rng, 14, 3, 5, wrap=False)
    for x in range(2, 14):
        t = 0.8 if x in (4, 5, 6, 10, 11) else 0.35
        px[x, 14] = rgba(mix(px[x, 14][:3], SCORCH[0], t))
        if x in (5, 10):
            px[x, 13] = rgba(mix(px[x, 13][:3], SCORCH[0], 0.5))
    return img


def gen_derelict_hatch_edge():
    """The frame's other faces and the leaves' edges: a channel beam with a guide slot down the middle (the leaves run
    in it), bolt heads, a faded hazard collar at each end and rust in the slot."""
    img, rng = steel_body("derelict_hatch_edge", 2, 4, cells=4, grain=0.25)
    px = img.load()
    for y in range(S):
        for x in range(S):
            if x in (7, 8):
                px[x, y] = rgba(SCORCH[0] if x == 7 else SCORCH[2])
            elif x in (6, 9):
                px[x, y] = rgba(STEEL[1] if x == 6 else STEEL[6])
            elif x in (0, 5):
                px[x, y] = rgba(STEEL[5])
            elif x in (4, 15):
                px[x, y] = rgba(STEEL[1])
            if y in (1, 2, 13, 14) and x not in (6, 7, 8, 9) and hazard(x, y) and rng.random() < 0.75:
                px[x, y] = rgba(STRIPE[1] if y in (1, 13) else STRIPE[0])
    for y in (5, 10):
        for x in (2, 12):
            px[x, y] = rgba(STEEL[6])
            px[x + 1, y + 1] = rgba(STEEL[0])
    rust_run(px, rng, 8, 3, 5, wrap=False)
    rust_run(px, rng, 7, 9, 4, wrap=False)
    rust_run(px, rng, 11, 6, 4, wrap=False)
    scorch(px, 3, 15, 2.6, wrap=False, strength=0.8)
    return img


# --- drive core ---------------------------------------------------------------------------------------------
def gen_drive_core_cage():
    """The cage seen from the side: corner posts (x 0-1, 14-15) and the top and bottom rails (y 0-1, 14-15) of a
    containment frame, heat-blued where the rotor's light falls on it. The model cuts posts and rails out of this."""
    img, rng = steel_body("drive_core_cage", 2, 4, cells=4, grain=0.25)
    px = img.load()
    for y in range(S):
        for x in range(S):
            post = x in (0, 1, 14, 15)
            rail = y in (0, 1, 14, 15)
            if not (post or rail):
                px[x, y] = rgba(SCORCH[1] if (x + y) % 2 else SCORCH[2])
                continue
            if post:
                c = STEEL[5] if x in (0, 14) else STEEL[2]
                if y % 4 == 1:
                    c = STEEL[6] if x in (0, 14) else STEEL[1]
            else:
                c = STEEL[5] if y in (0, 14) else STEEL[2]
                if x % 4 == 1:
                    c = STEEL[6] if y in (0, 14) else STEEL[1]
            if post and rail:
                c = STEEL[4]
            px[x, y] = rgba(c)
    for x, y in ((0, 0), (14, 0), (0, 14), (14, 14)):              # corner gussets with an ochre bolt
        px[x, y] = rgba(STEEL[6])
        px[x + 1, y] = rgba(STEEL[4])
        px[x, y + 1] = rgba(STEEL[4])
        px[x + 1, y + 1] = rgba(OCHRE[2])
    for y in range(4, 12):                                         # the glow's stain on the posts' inner faces
        px[1, y] = rgba(mix(px[1, y][:3], TEAL[2], 0.45))
        px[14, y] = rgba(mix(px[14, y][:3], VIOLET[2], 0.45))
    rust_run(px, rng, 15, 3, 4, wrap=False)
    rust_run(px, rng, 0, 9, 3, wrap=False)
    scorch(px, 9, 15, 2.4, wrap=False, strength=0.7)
    return img


def gen_drive_core_plate():
    """The cage's end plate from above: a framed deck with radial cooling slots around the rotor's bearing."""
    img, rng = steel_body("drive_core_plate", 2, 3, cells=3, grain=0.2)
    px = img.load()
    for y in range(S):
        for x in range(S):
            edge = min(x, y, S - 1 - x, S - 1 - y)
            r = math.hypot(x - 7.5, y - 7.5)
            if edge == 0:
                px[x, y] = rgba(STEEL[5] if (x == 0 or y == 0) and x != 15 and y != 15 else STEEL[1])
            elif edge == 1:
                px[x, y] = rgba(STEEL[2] if (x == 1 or y == 1) and x != 14 and y != 14 else STEEL[4])
            elif r < 1.6:
                px[x, y] = rgba(TEAL[2] if r > 0.9 else TEAL[3])
            elif r < 2.9:
                px[x, y] = rgba(STEEL[0])
            elif r < 3.9:
                px[x, y] = rgba(STEEL[5] if x + y < 15 else STEEL[3])
            elif r < 6.4 and (abs(x - 7.5) < 1 or abs(y - 7.5) < 1 or abs(abs(x - 7.5) - abs(y - 7.5)) < 0.6):
                px[x, y] = rgba(SCORCH[0])
    for x, y in ((0, 0), (14, 0), (0, 14), (14, 14)):
        px[x + 1, y + 1] = rgba(OCHRE[2])
    for x, y in ((3, 12), (4, 12), (3, 11)):
        px[x, y] = rgba(mix(px[x, y][:3], RUST[2], 0.7))
    return img


ROTOR_FRAMES = 8
ROTOR_BAND = (TEAL[4], TEAL[3], TEAL[2], VIOLET[2], VIOLET[1], VIOLET[0], VIOLET[1], VIOLET[3])


def rotor_frame(f):
    """The rotor's skin: a two-start helix of plasma, teal on violet, wound round the shaft. Each frame moves it one
    texel sideways, which reads as the rotor turning once the four faces show the same band."""
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            k = (x + f + y // 2) % 8
            c = ROTOR_BAND[k]
            if k == 0 and y % 4 == 1:
                c = (240, 255, 250)
            if y in (0, 15):
                c = mix(c, VIOLET[0], 0.6)
            px[x, y] = rgba(c)
    return img


def gen_drive_core_rotor():
    return strip([rotor_frame(f) for f in range(ROTOR_FRAMES)])


def rotor_top_frame(f):
    """The rotor end on: two spiral arms turning about a white-hot hub."""
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            v = math.cos(2.0 * math.atan2(dy, dx) + r * 0.75 - f * sol.TAU / ROTOR_FRAMES)
            if r < 1.5:
                c = (240, 255, 250)
            elif r < 2.6:
                c = TEAL[4] if v > -0.2 else TEAL[3]
            elif v > 0.72:
                c = TEAL[4] if r < 5.5 else TEAL[3]
            elif v > 0.25:
                c = TEAL[2]
            elif v > -0.35:
                c = VIOLET[2]
            elif v > -0.8:
                c = VIOLET[1]
            else:
                c = VIOLET[0]
            if r > 7.6:
                c = mix(c, VIOLET[0], 0.7)
            px[x, y] = rgba(c)
    return img


def gen_drive_core_rotor_top():
    return strip([rotor_top_frame(f) for f in range(ROTOR_FRAMES)])


# --- derelict docking ring ----------------------------------------------------------------------------------
def dead_plate(name):
    """The ring's dead deck plate: quartered plating with seams, shared by all four textures."""
    img, rng = steel_body(name, 3, 4, cells=3, grain=0.18)
    px = img.load()
    for i in range(S):
        px[i, 8] = rgba(STEEL[1])
        px[i, 9] = rgba(STEEL[5])
        px[8, i] = rgba(STEEL[1])
        if i not in (8, 9):
            px[9, i] = rgba(STEEL[5])
    return img, px, rng


def hazard_band(px, rng, cells, wear):
    """Faded hazard stripes over ``cells``; ``wear`` is the share rubbed back to bare, scuffed metal."""
    for x, y in cells:
        if rng.random() < wear:
            px[x, y] = rgba(STEEL[2] if rng.random() < 0.5 else STEEL[3])
        elif hazard(x, y):
            px[x, y] = rgba(STRIPE[1] if rng.random() < 0.7 else STRIPE[2])
        else:
            px[x, y] = rgba(SCORCH[2] if rng.random() < 0.8 else STEEL[1])


def gen_derelict_docking_ring():
    """Centre plate: the guide lens is smashed and black with one shard still faintly lit, a blast has burnt out
    from it, the hazard border is rubbed through and a gouge runs to the corner."""
    img, px, rng = dead_plate("derelict_docking_ring")
    border = [(x, y) for y in range(S) for x in range(S) if min(x, y, S - 1 - x, S - 1 - y) < 2]
    hazard_band(px, rng, border, 0.3)
    scorch(px, 8, 8, 6.5, wrap=False, strength=0.9)
    for y in range(5, 11):
        for x in range(5, 11):
            rim = x in (5, 10) or y in (5, 10)
            if rim and (x, y) not in ((5, 5), (10, 5), (5, 10), (10, 10)):
                px[x, y] = rgba(STEEL[5] if (x == 5 or y == 5) else STEEL[1])
            elif not rim:
                px[x, y] = rgba(SCORCH[0] if (x + y) % 3 else SCORCH[2])
    for x, y in ((6, 6), (7, 7), (8, 7), (9, 6), (7, 8), (6, 9)):  # cracks across the dead lens
        px[x, y] = rgba(STEEL[3])
    px[8, 8] = rgba(TEAL[2])
    px[9, 8] = rgba(TEAL[1])
    px[8, 9] = rgba(TEAL[1])
    for i in range(5):                                             # the gouge
        px[11 + i, 11 + i] = rgba(SCORCH[0])
        if 12 + i < S:
            px[12 + i, 11 + i] = rgba(STEEL[6])
    px[3, 4] = rgba(RUST[2])
    px[3, 5] = rgba(RUST[1])
    px[12, 3] = rgba(RUST[2])
    return img


def gen_derelict_docking_ring_edge():
    """Edge plate: the hazard band along the outer (top) side, with a length torn away and soot round the tear."""
    img, px, rng = dead_plate("derelict_docking_ring_edge")
    hazard_band(px, rng, [(x, y) for y in range(3) for x in range(S)], 0.22)
    for x in range(S):
        px[x, 3] = rgba(STEEL[1])
    for x, y in ((9, 0), (10, 0), (11, 0), (12, 0), (10, 1), (11, 1), (12, 1), (11, 2)):
        px[x, y] = rgba(VOID)                                      # the tear: you see the dark under the plate
    px[9, 1] = rgba(STEEL[6])
    px[10, 2] = rgba(STEEL[6])
    px[12, 2] = rgba(STEEL[6])
    scorch(px, 11, 3, 3.2, wrap=False, strength=0.75)
    for x, y in ((2, 6), (13, 12), (5, 12)):
        rivet(px, x, y)
    rust_run(px, rng, 2, 7, 4, wrap=False)
    rust_run(px, rng, 13, 13, 3, wrap=False)
    rust_run(px, rng, 6, 4, 3, wrap=False)
    return img


def gen_derelict_docking_ring_corner():
    """Corner plate: hazard bands down the two outer sides (top and left), the corner itself bitten off and burnt."""
    img, px, rng = dead_plate("derelict_docking_ring_corner")
    cells = [(x, y) for y in range(S) for x in range(S) if x < 3 or y < 3]
    hazard_band(px, rng, cells, 0.25)
    for i in range(3, S):
        px[i, 3] = rgba(STEEL[1])
        px[3, i] = rgba(STEEL[1])
    for y in range(5):
        for x in range(5 - y):
            px[x, y] = rgba(VOID)                                  # the bitten corner
    for i in range(5):
        x, y = 5 - i, i
        if 0 <= x < S:
            px[x, y] = rgba(STEEL[6])
    scorch(px, 4, 4, 4.0, wrap=False, strength=0.7)
    for y in range(5):
        for x in range(5 - y):
            px[x, y] = rgba(VOID)
    for x, y in ((12, 6), (6, 12), (12, 12)):
        rivet(px, x, y)
    rust_run(px, rng, 12, 7, 4, wrap=False)
    rust_run(px, rng, 6, 13, 3, wrap=False)
    return img


def gen_derelict_docking_ring_side():
    """The plate's rim (the model shows the bottom three rows): a chamfered lip, bolt holes, rust and soot."""
    img, rng = steel_body("derelict_docking_ring_side", 2, 4, cells=4, grain=0.25)
    px = img.load()
    for y in range(S):
        for x in range(S):
            ry = y % 3 if y < 12 else y - 13
            if y == 12:
                c = STEEL[1]
            elif ry == 0:
                c = STEEL[5] if x % 4 else STEEL[6]
            elif ry == 1:
                c = STEEL[3] if x % 4 != 2 else SCORCH[0]
            else:
                c = STEEL[1]
            px[x, y] = rgba(c)
    for x in (3, 4, 9, 13):
        px[x, 14] = rgba(RUST[2])
        px[x, 15] = rgba(RUST[1])
    for x in (6, 7, 8):
        px[x, 13] = rgba(mix(px[x, 13][:3], SCORCH[0], 0.7))
        px[x, 14] = rgba(mix(px[x, 14][:3], SCORCH[0], 0.6))
    return img


# --- drift catcher ------------------------------------------------------------------------------------------
def gear_frame(px, x0, y0, x1, y1, lo=1, hi=4):
    """A one-pixel bevel round a rectangle: lit top and left, shaded bottom and right."""
    for x in range(x0, x1):
        px[x, y0] = rgba(GEAR[hi])
        px[x, y1 - 1] = rgba(GEAR[lo])
    for y in range(y0, y1):
        px[x0, y] = rgba(GEAR[hi])
        px[x1 - 1, y] = rgba(GEAR[lo])
    px[x1 - 1, y0] = rgba(GEAR[2])
    px[x0, y1 - 1] = rgba(GEAR[2])


def gen_drift_catcher_side():
    """The machine's flank. Bottom three rows: the base plate, an ochre kick stripe with orange wear marks. Rows 11-12:
    the deck above it, vented. The rest (the hopper and housing sides): ribbed casing with an ochre data plate."""
    img, rng = body("drift_catcher_side", GEAR[2:4], cells=3, grain=0.2, contrast=1.0)
    px = img.load()
    for y in range(0, 11):                                         # ribbed casing
        for x in range(S):
            c = GEAR[3] if y % 3 else GEAR[1]
            if y % 3 == 1:
                c = GEAR[4]
            px[x, y] = rgba(c)
    gear_frame(px, 0, 0, S, 11)
    for y in range(3, 7):                                          # data plate
        for x in range(4, 12):
            c = OCHRE[2]
            if y == 3:
                c = OCHRE[3]
            elif y == 6:
                c = OCHRE[0]
            elif (x, y) in ((5, 4), (6, 4), (7, 4), (9, 4), (5, 5), (7, 5), (8, 5), (10, 5)):
                c = INK
            px[x, y] = rgba(c)
    for y in (11, 12):                                             # the deck's edge, vented
        for x in range(S):
            c = GEAR[4] if y == 11 else GEAR[2]
            if y == 12 and 3 <= x <= 12 and x % 2:
                c = INK
            px[x, y] = rgba(c)
    for x in range(S):                                             # the base plate
        px[x, 13] = rgba(GEAR[5] if x % 5 else GEAR[4])
        px[x, 14] = rgba(OCHRE[2] if hazard(x, 0) else GEAR[0])
        px[x, 15] = rgba(GEAR[1])
    for x in (0, 15):
        px[x, 13] = rgba(GEAR[3])
        px[x, 14] = rgba(GEAR[2])
    px[6, 14] = rgba(ORANGE[1])
    px[12, 14] = rgba(ORANGE[1])
    return img


def gen_drift_catcher_top():
    """The machine from above: the base plate's bevelled rim with ochre corner chevrons, the raised deck (x, y 2-13)
    with hinge sockets on the west, east and south sides, an orange arrow to the hopper on the north, and the
    turntable ring the column stands on."""
    img, rng = body("drift_catcher_top", GEAR[2:4], cells=3, grain=0.2, contrast=1.0)
    px = img.load()
    gear_frame(px, 0, 0, S, S, 1, 5)
    for i in range(1, 15):
        px[i, 1] = rgba(GEAR[2])
        px[i, 14] = rgba(GEAR[2])
        px[1, i] = rgba(GEAR[2])
        px[14, i] = rgba(GEAR[2])
    for cx, cy, sx, sy in ((1, 1, 1, 1), (14, 1, -1, 1), (1, 14, 1, -1), (14, 14, -1, -1)):
        px[cx, cy] = rgba(OCHRE[2])
        px[cx + sx, cy] = rgba(OCHRE[2])
        px[cx, cy + sy] = rgba(OCHRE[2])
        px[cx + 2 * sx, cy] = rgba(OCHRE[0])
        px[cx, cy + 2 * sy] = rgba(OCHRE[0])
    gear_frame(px, 2, 2, 14, 14, 1, 5)
    for y in range(3, 13):
        for x in range(3, 13):
            r = math.hypot(x - 7.5, y - 7.5)
            c = GEAR[3] if (x + y) % 2 else GEAR[2]               # tread plate
            if 3.4 <= r < 4.4:
                c = GEAR[0]
            elif r < 3.4:
                c = GEAR[4] if x + y < 15 else GEAR[2]
            if r < 1.6:
                c = OCHRE[2] if r > 0.8 else OCHRE[3]
            px[x, y] = rgba(c)
    for hx, hy in ((3, 7), (11, 7), (7, 11)):                      # hinge sockets
        for dy in range(2):
            for dx in range(2):
                px[hx + dx, hy + dy] = rgba(INK)
    px[7, 3] = rgba(ORANGE[2])                                     # the arrow to the hopper
    px[8, 3] = rgba(ORANGE[2])
    px[7, 4] = rgba(ORANGE[1])
    px[8, 4] = rgba(ORANGE[1])
    px[6, 4] = rgba(ORANGE[0])
    px[9, 4] = rgba(ORANGE[0])
    return img


# Regions of the arm sheet, (u0, v0, u1, v1) in texels; the models below address them by name.
ARM_BEAM = (0, 0, 2, 16)
ARM_INNER = (2, 0, 4, 16)
ARM_COLUMN = (4, 0, 10, 6)
ARM_CAP = (10, 0, 16, 6)
ARM_KNUCKLE = (4, 6, 8, 10)
ARM_PAD = (8, 6, 12, 10)
ARM_PLATE = (12, 6, 16, 10)
ARM_BIN = (4, 10, 10, 14)
ARM_GRILLE = (10, 10, 16, 16)
ARM_STRIP = (4, 14, 10, 16)


def gen_drift_catcher_arm():
    """One sheet for the moving parts: the arm beam and its inner face with the ram, the column and its cap, the
    hinge knuckle, the grip pad, a plain plate, the hopper's front, its grille and a trim strip."""
    img = new_img()
    px = img.load()
    for y in range(S):                                             # beam, outer face
        px[0, y] = rgba(GEAR[5] if y % 4 else GEAR[4])
        px[1, y] = rgba(GEAR[3] if y % 4 else GEAR[2])
        if y in (2, 3, 12, 13):
            px[0, y] = rgba(OCHRE[3] if y in (2, 12) else OCHRE[2])
            px[1, y] = rgba(OCHRE[2] if y in (2, 12) else OCHRE[0])
        px[2, y] = rgba(GEAR[2])                                   # beam, inner face: the ram
        px[3, y] = rgba(GEAR[1])
        if 4 <= y <= 11:
            px[2, y] = rgba(GEAR[5] if y < 8 else GEAR[4])
            px[3, y] = rgba(INK)
        if y in (3, 12):
            px[2, y] = rgba(ORANGE[1])
            px[3, y] = rgba(ORANGE[0])
    for y in range(0, 6):                                          # column: a ribbed turret with an orange ring
        for x in range(4, 10):
            c = (GEAR[5], GEAR[4], GEAR[3], GEAR[3], GEAR[2], GEAR[1])[x - 4]
            if y == 1:
                c = (ORANGE[2], ORANGE[2], ORANGE[1], ORANGE[1], ORANGE[0], ORANGE[0])[x - 4]
            elif y in (0, 2):
                c = shade(c, 0.7)
            elif y == 4:
                c = shade(c, 0.82)
            px[x, y] = rgba(c)
    for y in range(0, 6):                                          # cap: a collar round the emitter's seat
        for x in range(10, 16):
            r = math.hypot(x - 12.5, y - 2.5)
            c = GEAR[4] if (x - 10) + y < 5 else GEAR[2]
            if r < 2.3:
                c = INK
            if r < 1.3:
                c = OCHRE[1]
            px[x, y] = rgba(c)
    gear_frame(px, 10, 0, 16, 6, 1, 5)
    knuckle = ("1554", "5cC3", "5C13", "4331")                     # hinge knuckle: a round head bolt on a boss
    pad = ("kkkk", "2o2o", "k2k2", "oOoO")                         # grip pad: teeth, orange wear tips
    plate = ("5444", "4332", "4332", "3221")
    for j in range(4):
        for i in range(4):
            px[4 + i, 6 + j] = rgba(_gear_char(knuckle[j][i]))
            px[8 + i, 6 + j] = rgba(_gear_char(pad[j][i]))
            px[12 + i, 6 + j] = rgba(_gear_char(plate[j][i]))
    binf = ("555554", "4kkkk2", "4k33k2", "3OoOo1")                 # hopper front: a slot over a hazard sill
    strip_ = ("5c5c54", "211112")
    for j in range(4):
        for i in range(6):
            px[4 + i, 10 + j] = rgba(_gear_char(binf[j][i]))
    for j in range(2):
        for i in range(6):
            px[4 + i, 14 + j] = rgba(_gear_char(strip_[j][i]))
    for y in range(10, 16):                                        # grille: the hopper's open top
        for x in range(10, 16):
            edge = x in (10, 15) or y in (10, 15)
            c = GEAR[4] if edge and (x == 10 or y == 10) else (GEAR[1] if edge else (INK if (x + y) % 2 else GEAR[2]))
            px[x, y] = rgba(c)
    return img


def _gear_char(ch):
    if ch.isdigit():
        return GEAR[int(ch)]
    return {"k": INK, "c": OCHRE[2], "C": OCHRE[3], "o": ORANGE[1], "O": ORANGE[2]}[ch]


def lamp_tile(core, rim, glass, glint=None):
    """The catcher's lamp glass: a lens in a dark bezel. Small parts take a corner of it, the emitter the whole."""
    img = new_img()
    px = img.load()
    for y in range(S):
        for x in range(S):
            r = math.hypot(x - 7.5, y - 7.5)
            edge = min(x, y, S - 1 - x, S - 1 - y)
            if edge == 0:
                c = INK
            elif r < 3.0:
                c = core
            elif r < 5.6:
                c = rim
            else:
                c = glass
            if (x + y) % 4 == 0 and edge > 0 and r >= 3.0:
                c = shade(c, 0.86)
            px[x, y] = rgba(c)
    if glint:
        for x, y in ((5, 5), (6, 5), (5, 6), (4, 4)):
            px[x, y] = rgba(glint)
    return img


def gen_drift_catcher_lamp():
    return lamp_tile((70, 50, 30), (52, 40, 28), (36, 30, 26), (110, 86, 54))


LAMP_ON_FRAMES = ((1.0, 0.0), (0.92, 0.25), (0.8, 0.6), (0.92, 0.25))


def gen_drift_catcher_lamp_on():
    """Lit: an amber lens that breathes (four frames, blended by the game)."""
    frames = []
    for k, _ in LAMP_ON_FRAMES:
        core = mix((255, 236, 170), (255, 250, 224), k)
        rim = shade((255, 176, 64), 0.72 + 0.28 * k)
        glass = shade((204, 120, 34), 0.7 + 0.3 * k)
        frames.append(lamp_tile(core, rim, glass, (255, 255, 240)))
    return strip(frames)


BLOCKS = {
    "asteroid_rock": gen_asteroid_rock, "asteroid_regolith": gen_asteroid_regolith, "chondrite": gen_chondrite,
    "asteroid_bricks": gen_asteroid_bricks, "shield_panel": gen_shield_panel, "shield_panel_top": gen_shield_panel_top,
    "derelict_plating": gen_derelict_plating, "derelict_deck": gen_derelict_deck,
    "derelict_window": gen_derelict_window, "derelict_lamp": gen_derelict_lamp,
    "derelict_lamp_top": gen_derelict_lamp_top, "derelict_hatch": gen_derelict_hatch,
    "derelict_hatch_edge": gen_derelict_hatch_edge, "drive_core_cage": gen_drive_core_cage,
    "drive_core_plate": gen_drive_core_plate, "drive_core_rotor": gen_drive_core_rotor,
    "drive_core_rotor_top": gen_drive_core_rotor_top, "derelict_docking_ring": gen_derelict_docking_ring,
    "derelict_docking_ring_edge": gen_derelict_docking_ring_edge,
    "derelict_docking_ring_corner": gen_derelict_docking_ring_corner,
    "derelict_docking_ring_side": gen_derelict_docking_ring_side, "drift_catcher_side": gen_drift_catcher_side,
    "drift_catcher_top": gen_drift_catcher_top, "drift_catcher_arm": gen_drift_catcher_arm,
    "drift_catcher_lamp": gen_drift_catcher_lamp, "drift_catcher_lamp_on": gen_drift_catcher_lamp_on,
}


def lamp_meta():
    return {"animation": {"frames": [{"index": i, "time": t} for i, t in LAMP_SEQUENCE]}}


# texture -> its .png.mcmeta
BLOCK_META = {
    "derelict_lamp": lamp_meta,
    "drive_core_rotor": lambda: {"animation": {"frametime": 2}},
    "drive_core_rotor_top": lambda: {"animation": {"frametime": 2}},
    "drift_catcher_lamp_on": lambda: {"animation": {"frametime": 8, "interpolate": True}},
}


# --- models -------------------------------------------------------------------------------------------------
SIDES = ("north", "south", "west", "east", "up", "down")
GROUPS = {"all": SIDES, "sides": ("north", "south", "west", "east"), "ns": ("north", "south"),
          "we": ("west", "east"), "ud": ("up", "down")}


def box(name, frm, to, faces, rot=None, shade_=True):
    """One model element. ``faces`` maps a face name or a group (all, sides, ns, we, ud) to ``(texture key, uv)``
    or ``(texture key, uv, cullface)``; a later entry overrides an earlier one, and ``None`` leaves the face out.
    ``uv`` is (u0, v0, u1, v1) or None for Minecraft's own projection. ``rot`` is (axis, angle, origin)."""
    out = {}
    for key, spec in faces.items():
        for side in GROUPS.get(key, (key,)):
            if spec is None:
                out.pop(side, None)
                continue
            f = {"texture": "#" + spec[0]}
            if spec[1] is not None:
                f["uv"] = list(spec[1])
            if len(spec) > 2:
                f["cullface"] = spec[2]
            out[side] = f
    el = {"name": name, "from": list(frm), "to": list(to)}
    if rot:
        el["rotation"] = {"angle": rot[1], "axis": rot[0], "origin": list(rot[2])}
    if not shade_:
        el["shade"] = False
    el["faces"] = {s: out[s] for s in SIDES if s in out}
    return el


def model(textures, elements, display=None, parent="minecraft:block/block"):
    doc = {"parent": parent, "textures": {k: NS + v for k, v in textures.items()}, "elements": elements}
    if display:
        doc["display"] = display
    return doc


def cube_all(tex):
    return {"parent": "minecraft:block/cube_all", "textures": {"all": NS + "block/" + tex}}


def cube_column(side, end):
    return {"parent": "minecraft:block/cube_column", "textures": {"end": NS + "block/" + end,
                                                                  "side": NS + "block/" + side}}


# The hatch, authored for axis=z (you walk through it along z): the frame is a 16x16 ring, six deep (z 5..11); the
# two leaves are two deep (z 7..9) and slide apart sideways into the jambs.
HATCH_Z0, HATCH_Z1 = 5, 11
LEAF_Z0, LEAF_Z1 = 7, 9


def hatch_elements(is_open):
    e = "edge"
    els = [
        box("jamb_west", (0, 0, HATCH_Z0), (2, 16, HATCH_Z1),
            {"north": ("face", (14, 0, 16, 16)), "south": ("face", (0, 0, 2, 16)),
             "west": (e, (5, 0, 11, 16), "west"), "east": (e, (5, 0, 11, 16)),
             "up": (e, (5, 0, 11, 2), "up"), "down": (e, (5, 14, 11, 16), "down")}),
        box("jamb_east", (14, 0, HATCH_Z0), (16, 16, HATCH_Z1),
            {"north": ("face", (0, 0, 2, 16)), "south": ("face", (14, 0, 16, 16)),
             "west": (e, (5, 0, 11, 16)), "east": (e, (5, 0, 11, 16), "east"),
             "up": (e, (5, 0, 11, 2), "up"), "down": (e, (5, 14, 11, 16), "down")}),
        box("sill", (2, 0, HATCH_Z0), (14, 1, HATCH_Z1),
            {"north": ("face", (2, 15, 14, 16)), "south": ("face", (2, 15, 14, 16)),
             "up": (e, (2, 5, 14, 11)), "down": (e, (2, 5, 14, 11), "down")}),
        box("lintel", (2, 15, HATCH_Z0), (14, 16, HATCH_Z1),
            {"north": ("face", (2, 0, 14, 1)), "south": ("face", (2, 0, 14, 1)),
             "up": (e, (2, 5, 14, 11), "up"), "down": (e, (2, 5, 14, 11))}),
    ]
    if is_open:
        # Retracted: one texel of each leaf still shows beside its jamb, its toothed edge towards the opening.
        els.append(box("leaf_west", (2, 1, LEAF_Z0), (3, 15, LEAF_Z1),
                       {"north": ("face", (8, 1, 9, 15)), "south": ("face", (7, 1, 8, 15)),
                        "east": (e, (7, 1, 9, 15)), "up": (e, (6, 0, 7, 2)), "down": (e, (6, 0, 7, 2))}))
        els.append(box("leaf_east", (13, 1, LEAF_Z0), (14, 15, LEAF_Z1),
                       {"north": ("face", (7, 1, 8, 15)), "south": ("face", (8, 1, 9, 15)),
                        "west": (e, (7, 1, 9, 15)), "up": (e, (9, 0, 10, 2)), "down": (e, (9, 0, 10, 2))}))
    else:
        els.append(box("leaf_west", (2, 1, LEAF_Z0), (8, 15, LEAF_Z1),
                       {"north": ("face", (8, 1, 14, 15)), "south": ("face", (2, 1, 8, 15))}))
        els.append(box("leaf_east", (8, 1, LEAF_Z0), (14, 15, LEAF_Z1),
                       {"north": ("face", (2, 1, 8, 15)), "south": ("face", (8, 1, 14, 15))}))
    return els


HATCH_TEXTURES = {"particle": "block/derelict_hatch_edge", "face": "block/derelict_hatch",
                  "edge": "block/derelict_hatch_edge"}


def drive_core_elements():
    cage, plate, rotor, top = "cage", "plate", "rotor", "rotor_top"
    els = [
        box("floor", (0, 0, 0), (16, 2, 16),
            {"sides": (cage, (0, 14, 16, 16)), "up": (plate, None), "down": (plate, None, "down"),
             "north": (cage, (0, 14, 16, 16), "north"), "south": (cage, (0, 14, 16, 16), "south"),
             "west": (cage, (0, 14, 16, 16), "west"), "east": (cage, (0, 14, 16, 16), "east")}),
    ]
    for nm, x0, z0 in (("post_nw", 0, 0), ("post_ne", 14, 0), ("post_sw", 0, 14), ("post_se", 14, 14)):
        els.append(box(nm, (x0, 2, z0), (x0 + 2, 14, z0 + 2), {"sides": (cage, (0, 2, 2, 14))}))
    for nm, frm, to in (("rail_n", (0, 14, 0), (16, 16, 2)), ("rail_s", (0, 14, 14), (16, 16, 16))):
        els.append(box(nm, frm, to, {"ns": (cage, (0, 0, 16, 2)), "we": (cage, (0, 0, 2, 2)),
                                     "up": (plate, None, "up"), "down": (plate, None)}))
    for nm, frm, to in (("rail_w", (0, 14, 2), (2, 16, 14)), ("rail_e", (14, 14, 2), (16, 16, 14))):
        els.append(box(nm, frm, to, {"we": (cage, (2, 0, 14, 2)), "up": (plate, None, "up"), "down": (plate, None)}))
    # The rotor: a shaft from floor to the open top with a wide flywheel round its middle. Unshaded: it is the light.
    els.append(box("rotor_shaft", (5, 2, 5), (11, 15, 11),
                   {"sides": (rotor, (5, 1, 11, 14)), "up": (top, (3, 3, 13, 13))}, shade_=False))
    els.append(box("rotor_flywheel", (3, 6, 3), (13, 10, 13),
                   {"sides": (rotor, (3, 6, 13, 10)), "up": (top, None), "down": (top, None)}, shade_=False))
    els.append(box("bearing", (4, 2, 4), (12, 3, 12), {"sides": (cage, (2, 14, 10, 15)), "up": (plate, (4, 4, 12, 12))}))
    return els


DRIVE_CORE_TEXTURES = {"particle": "block/drive_core_cage", "cage": "block/drive_core_cage",
                       "plate": "block/drive_core_plate", "rotor": "block/drive_core_rotor",
                       "rotor_top": "block/drive_core_rotor_top"}


def _arm(side, is_open):
    """The elements of one claw arm. ``side`` is west, east or south; the arm is built for west (it sits at low x and
    folds about the z axis) and mirrored or turned to the others."""
    def place(frm, to):
        (x0, y0, z0), (x1, y1, z1) = frm, to
        if side == "west":
            return (x0, y0, z0), (x1, y1, z1)
        if side == "east":
            return (16 - x1, y0, z0), (16 - x0, y1, z1)
        return (z0, y0, 16 - x1), (z1, y1, 16 - x0)                # south: x -> z

    def pivot(o):
        x, y, z = o
        if side == "west":
            return ("z", 45, (x, y, z))
        if side == "east":
            return ("z", -45, (16 - x, y, z))
        return ("x", 45, (z, y, 16 - x))

    beam = {"sides": ("arm", ARM_BEAM), "ud": ("arm", (0, 0, 2, 2))}
    inner_face = {"west": "east", "east": "west", "south": "north"}[side]
    beam[inner_face] = ("arm", ARM_INNER)
    knuckle = {"all": ("arm", ARM_KNUCKLE)}
    pad = {"all": ("arm", ARM_PAD)}
    els = [box("hinge_" + side, *place((1, 5, 6.5), (4, 8, 9.5)), knuckle)]
    if not is_open:
        # Folded: the beam stands upright, the claw lies in over the column and its pad hangs down.
        els.append(box("arm_" + side, *place((1.5, 8, 7), (3.5, 14, 9)), beam))
        els.append(box("elbow_" + side, *place((1, 12.5, 6.5), (4, 15.5, 9.5)), knuckle))
        els.append(box("claw_" + side, *place((4, 13, 7), (7, 15, 9)), {"all": ("arm", (0, 4, 2, 7)),
                                                                        "ud": ("arm", (0, 4, 2, 7))}))
        els.append(box("pad_" + side, *place((5.5, 11.5, 7), (7, 13, 9)), pad))
    else:
        # Spread: the beam leans out at 45 degrees from the hinge; the claw stands up from its end and hooks back in.
        els.append(box("arm_" + side, *place((1.5, 6.5, 7), (3.5, 15.5, 9)), beam, rot=pivot((2.5, 6.5, 8))))
        els.append(box("elbow_" + side, *place((-5.4, 11.3, 6.5), (-2.4, 14.3, 9.5)), knuckle))
        els.append(box("claw_" + side, *place((-4.9, 14.3, 7), (-2.9, 19, 9)), {"sides": ("arm", (0, 0, 2, 5)),
                                                                                "ud": ("arm", (0, 0, 2, 2))}))
        els.append(box("pad_" + side, *place((-2.9, 17.5, 7), (-0.9, 19, 9)), pad))
    return els


def drift_catcher_elements(is_open):
    lamp = "lamp"
    els = [
        box("base", (0, 0, 0), (16, 3, 16),
            {"north": ("side", (0, 13, 16, 16), "north"), "south": ("side", (0, 13, 16, 16), "south"),
             "west": ("side", (0, 13, 16, 16), "west"), "east": ("side", (0, 13, 16, 16), "east"),
             "up": ("top", None), "down": ("top", None, "down")}),
        box("deck", (2, 3, 2), (14, 5, 14), {"sides": ("side", (2, 11, 14, 13)), "up": ("top", (2, 2, 14, 14))}),
        box("column", (5, 5, 5), (11, 10, 11), {"sides": ("arm", (4, 0, 10, 5)), "up": ("arm", ARM_CAP)}),
        # The hopper on the front (north): what the arms bring in is dropped here.
        box("hopper", (5, 5, 1), (11, 9, 5),
            {"north": ("arm", ARM_BIN), "west": ("side", (4, 7, 8, 11)), "east": ("side", (8, 7, 12, 11)),
             "south": ("arm", ARM_PLATE), "up": ("arm", (10, 10, 16, 14))}),
        box("hopper_lip", (4.5, 8.5, 0.5), (11.5, 9.5, 1.5), {"all": ("arm", ARM_STRIP), "we": ("arm", (4, 14, 5, 15))}),
    ]
    top = 12 if is_open else 11
    els.append(box("emitter", (6, 10, 6), (10, top, 10),
                   {"sides": (lamp, (4, 6, 12, 6 + 2 * (top - 10))), "up": (lamp, (3, 3, 13, 13))}, shade_=not is_open))
    for nm, x, z in (("lamp_nw", 2.5, 2.5), ("lamp_ne", 12.5, 2.5), ("lamp_sw", 2.5, 12.5), ("lamp_se", 12.5, 12.5)):
        els.append(box(nm, (x, 5, z), (x + 1, 5.5, z + 1), {"all": (lamp, (5, 5, 9, 9))}, shade_=not is_open))
    for side in ("west", "east", "south"):
        els.extend(_arm(side, is_open))
    return els


def catcher_textures(is_open):
    return {"particle": "block/drift_catcher_side", "side": "block/drift_catcher_side",
            "top": "block/drift_catcher_top", "arm": "block/drift_catcher_arm",
            "lamp": "block/drift_catcher_lamp_on" if is_open else "block/drift_catcher_lamp"}


def ring_model(top):
    return {"parent": NS + "block/docking_ring_plate",
            "textures": {"top": NS + "block/" + top, "side": NS + "block/derelict_docking_ring_side"}}


# models/block/<name>.json
BLOCK_MODELS = {
    "asteroid_rock": lambda: cube_all("asteroid_rock"),
    "asteroid_regolith": lambda: cube_all("asteroid_regolith"),
    "chondrite": lambda: cube_all("chondrite"),
    "asteroid_bricks": lambda: cube_all("asteroid_bricks"),
    "shield_panel": lambda: cube_column("shield_panel", "shield_panel_top"),
    "derelict_plating": lambda: cube_all("derelict_plating"),
    "derelict_deck": lambda: cube_all("derelict_deck"),
    "derelict_window": lambda: cube_all("derelict_window"),
    "derelict_lamp": lambda: cube_column("derelict_lamp", "derelict_lamp_top"),
    "derelict_hatch_closed": lambda: model(HATCH_TEXTURES, hatch_elements(False)),
    "derelict_hatch_open": lambda: model(HATCH_TEXTURES, hatch_elements(True)),
    "drive_core": lambda: model(DRIVE_CORE_TEXTURES, drive_core_elements()),
    "derelict_docking_ring": lambda: ring_model("derelict_docking_ring"),
    "derelict_docking_ring_edge": lambda: ring_model("derelict_docking_ring_edge"),
    "derelict_docking_ring_corner": lambda: ring_model("derelict_docking_ring_corner"),
    "drift_catcher": lambda: model(catcher_textures(False), drift_catcher_elements(False)),
    "drift_catcher_open": lambda: model(catcher_textures(True), drift_catcher_elements(True)),
}


def variants(pairs):
    out = {}
    for key, name, y in pairs:
        v = {"model": NS + "block/" + name}
        if y:
            v["y"] = y
        out[key] = v
    return {"variants": out}


def random_turns(name):
    """Four copies of the model turned about y, picked per position: the rock never shows a repeat."""
    return {"variants": {"": [dict({"model": NS + "block/" + name}, **({"y": y} if y else {})) for y in
                              (0, 90, 180, 270)]}}


def simple_state(name):
    return {"variants": {"": {"model": NS + "block/" + name}}}


def ring_state():
    pairs = [("part=center", "derelict_docking_ring", 0)]
    for part, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        pairs.append(("part=" + part, "derelict_docking_ring_edge", y))
    for part, y in (("north_west", 0), ("north_east", 90), ("south_east", 180), ("south_west", 270)):
        pairs.append(("part=" + part, "derelict_docking_ring_corner", y))
    return variants(pairs)


def catcher_state():
    pairs = []
    for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        pairs.append(("facing=%s,open=false" % facing, "drift_catcher", y))
        pairs.append(("facing=%s,open=true" % facing, "drift_catcher_open", y))
    return variants(pairs)


BLOCKSTATES = {
    "asteroid_rock": lambda: random_turns("asteroid_rock"),
    "asteroid_regolith": lambda: random_turns("asteroid_regolith"),
    "chondrite": lambda: simple_state("chondrite"),
    "asteroid_bricks": lambda: simple_state("asteroid_bricks"),
    "shield_panel": lambda: simple_state("shield_panel"),
    "derelict_plating": lambda: simple_state("derelict_plating"),
    "derelict_deck": lambda: simple_state("derelict_deck"),
    "derelict_window": lambda: simple_state("derelict_window"),
    "derelict_lamp": lambda: simple_state("derelict_lamp"),
    "derelict_hatch": lambda: variants((("axis=x,open=false", "derelict_hatch_closed", 90),
                                        ("axis=x,open=true", "derelict_hatch_open", 90),
                                        ("axis=z,open=false", "derelict_hatch_closed", 0),
                                        ("axis=z,open=true", "derelict_hatch_open", 0))),
    "drive_core": lambda: simple_state("drive_core"),
    "derelict_docking_ring": ring_state,
    "drift_catcher": catcher_state,
}

# block id -> the block model its item shows (the closed hatch, the folded catcher, the ring's centre plate)
BLOCK_ITEMS = {b: b for b in BLOCKSTATES}
BLOCK_ITEMS["derelict_hatch"] = "derelict_hatch_closed"


# --- items --------------------------------------------------------------------------------------------------
# The suit-module palette of tools/gen_suit_art.py with the belt gear's ochre added.
PAL = dict(suit.PAL)
PAL.update({"h": OCHRE[2], "H": OCHRE[3], "j": OCHRE[0]})

ICONS = {
    # Boots with magnet plates let into the sole and the field they hold on with.
    "mag_boots": (
        "................",
        "....kkkkk.......",
        "....kwllk.......",
        "....klmmk.......",
        "....khhjk.......",
        "....klmmk.......",
        "....klmmkkk.....",
        "....klmmmllkk...",
        "....kwlmmmmllk..",
        "....klmmmmmmmk..",
        "...kkkkkkkkkkkk.",
        "...khhkddkhhkdk.",
        "...kkkkkkkkkkkk.",
        "....c..c.c..c...",
        ".....cc...cc....",
        "................"),
    # A cold-gas pod: the bottle, and a tee of two opposed nozzles puffing either way.
    "manoeuvring_thruster": (
        "................",
        ".......kk.......",
        "......kwlk......",
        ".w..kkklmkkk..w.",
        "wCCkdlmmmmldkCCw",
        ".w..kkkdmkkk..w.",
        "......kmmk......",
        "....kkkkkkkk....",
        "...kwllllllmk...",
        "...klHhhhhhjk...",
        "...klmmmmmmmk...",
        "...klmmoOmmmk...",
        "...klmmmmmmdk...",
        "...kmmmmmmddk...",
        "....kkkkkkkk....",
        "................"),
    # A dosimeter: the dial runs green to red and the needle is already in the orange.
    "rad_gauge": (
        "................",
        "..kkkkkkkkkkkk..",
        "..kHhhhhhhhhjk..",
        "..khkkkkkkkkjk..",
        "..khkgGyOorkjk..",
        "..khkennnwnkjk..",
        "..khknnnwnnkjk..",
        "..khknnwnnnkjk..",
        "..khkkkkkkkkjk..",
        "..khhhhhhhhhjk..",
        "..khokhdkdkhjk..",
        "..khhhhdkdkhjk..",
        "..kjjjjjjjjjjk..",
        "...kkkkkkkkkk...",
        "................",
        "................"),
}

BELT_SPACE = (20, 18, 28)
BELT_STAR = (255, 214, 140)
_BELT_FACE = {
    (4, 6): ROCK[5], (5, 6): ROCK[4], (4, 7): ROCK[4], (5, 7): ROCK[3], (6, 7): ROCK[2], (4, 8): ROCK[3],
    (5, 8): ROCK[2], (6, 8): ROCK[1], (5, 9): ROCK[1],                                   # the big rock
    (10, 5): ROCK[6], (11, 5): ROCK[4], (10, 6): ROCK[4], (11, 6): ROCK[2],              # its neighbour
    (10, 9): ROCK[5], (11, 10): ROCK[3], (10, 10): ROCK[2],                              # a small one
    (6, 11): ROCK[4], (11, 8): OCHRE[2], (6, 4): OCHRE[1], (9, 11): OCHRE[0],            # grit and gold dust
}


def face_belt(x, y):
    return _BELT_FACE.get((x, y), BELT_SPACE)


def gen_asteroid_belt_compass():
    """The family's compass with the belt on its face: three rocks and a little gold dust on a dark field."""
    sol.COMPASS["asteroid_belt"] = (face_belt, BELT_STAR)
    try:
        return sol.gen_compass("asteroid_belt")
    finally:
        del sol.COMPASS["asteroid_belt"]


# The harpoon's 32x32 sheet. Regions are (u0, v0, u1, v1) in texels; one texel is one model unit.
HP = {
    "rec_side": (0, 0, 8, 4), "rec_top": (8, 0, 11, 8), "rec_bottom": (11, 0, 14, 8), "rec_end": (14, 0, 17, 4),
    "barrel_side": (0, 4, 7, 6), "barrel_top": (17, 0, 19, 7), "tank_side": (0, 6, 5, 8), "tank_top": (19, 0, 21, 5),
    "tank_end": (14, 4, 16, 6), "collar_side": (21, 0, 23, 3), "collar_end": (23, 0, 26, 3),
    "collar_top": (26, 0, 29, 2), "grip_side": (0, 8, 2, 12), "grip_front": (2, 8, 4, 12), "grip_end": (4, 8, 6, 10),
    "stock_side": (6, 8, 9, 11), "stock_top": (9, 8, 11, 11), "butt": (11, 8, 14, 13), "butt_side": (14, 8, 15, 13),
    "spool_face": (0, 13, 5, 18), "spool_cable": (5, 13, 7, 16), "spool_edge": (7, 13, 8, 18),
    "knob": (8, 13, 9, 14), "cable": (9, 13, 10, 14), "orange": (10, 13, 11, 14), "bore": (11, 13, 12, 14),
    "shaft": (0, 19, 3, 20), "blade": (3, 19, 5, 23), "point": (5, 19, 7, 21), "barb": (7, 19, 11, 21),
    "steel": (11, 19, 12, 20), "edge": (12, 19, 13, 20),
}


def gen_rock_harpoon():
    """The Rock Harpoon's sheet: a steel launcher with an ochre gas bottle and trim, a rubber grip, a side reel wound
    with ochre line, orange sights and trigger, and the bright barbed head."""
    img = new_img(32, 32)
    px = img.load()

    def fill(key, fn):
        x0, y0, x1, y1 = HP[key]
        for y in range(y0, y1):
            for x in range(x0, x1):
                px[x, y] = rgba(fn(x - x0, y - y0, x1 - x0, y1 - y0))

    def metal(lo=2, hi=4):
        return lambda x, y, w, h: GEAR[hi] if y == 0 else (GEAR[lo - 1] if y == h - 1 else GEAR[lo + (1 if (x + y) % 5 == 0 else 0)])

    def rec_side(x, y, w, h):
        c = metal(2, 4)(x, y, w, h)
        if y == 1 and 1 <= x <= 5:
            c = OCHRE[3] if x < 5 else OCHRE[1]                    # the trim stripe
        if y == 2 and 1 <= x <= 5:
            c = OCHRE[1] if x % 2 else OCHRE[0]
        if (x, y) in ((6, 1), (6, 2)):
            c = INK                                                # ejection port
        if (x, y) == (7, 2):
            c = GEAR[5]
        return c

    fill("rec_side", rec_side)
    fill("rec_top", lambda x, y, w, h: GEAR[4] if x == 0 else (GEAR[2] if x == 2 else (INK if y in (2, 4) else GEAR[3])))
    fill("rec_bottom", lambda x, y, w, h: GEAR[1] if x != 1 else GEAR[2])
    fill("rec_end", lambda x, y, w, h: GEAR[2] if (x, y) != (1, 1) else OCHRE[2])
    fill("barrel_side", lambda x, y, w, h: (ORANGE[1] if x in (1, 5) else GEAR[5]) if y == 0 else
         (ORANGE[0] if x in (1, 5) else GEAR[2]))
    fill("barrel_top", lambda x, y, w, h: (ORANGE[2] if y in (1, 5) else GEAR[4]) if x == 0 else
         (ORANGE[1] if y in (1, 5) else GEAR[3]))
    fill("tank_side", lambda x, y, w, h: (GEAR[4] if x in (0, 4) else (OCHRE[3] if y == 0 else OCHRE[1])))
    fill("tank_top", lambda x, y, w, h: (GEAR[3] if y in (0, 4) else (OCHRE[2] if x == 0 else OCHRE[0])))
    fill("tank_end", lambda x, y, w, h: GEAR[3] if (x, y) != (0, 0) else GEAR[5])
    fill("collar_side", lambda x, y, w, h: (GEAR[1], OCHRE[2], GEAR[1])[y] if x == 0 else (GEAR[0], OCHRE[0], GEAR[0])[y])
    fill("collar_end", lambda x, y, w, h: INK if (x, y) == (1, 1) else (GEAR[4] if x + y < 2 else GEAR[2]))
    fill("collar_top", lambda x, y, w, h: GEAR[3] if y == 0 else GEAR[1])
    fill("grip_side", lambda x, y, w, h: (GEAR[1] if x == 0 else GEAR[0]) if y % 2 else INK)
    fill("grip_front", lambda x, y, w, h: GEAR[1] if y % 2 else GEAR[0])
    fill("grip_end", lambda x, y, w, h: GEAR[0])
    fill("stock_side", lambda x, y, w, h: GEAR[3] if y == 0 else (GEAR[1] if y == 2 else (OCHRE[1] if x == 1 else GEAR[2])))
    fill("stock_top", lambda x, y, w, h: GEAR[4] if x == 0 else GEAR[2])
    fill("butt", lambda x, y, w, h: GEAR[0] if 0 < y < 4 and x == 1 else GEAR[1])
    fill("butt_side", lambda x, y, w, h: GEAR[1])

    def spool_face(x, y, w, h):
        r = math.hypot(x - 2, y - 2)
        if r < 0.5:
            return ORANGE[1]                                       # the crank's boss
        if r < 1.6:
            return OCHRE[3] if (x + y) % 2 == 0 else OCHRE[1]      # line showing between the spokes
        return GEAR[4] if x + y < 4 else GEAR[2]

    fill("spool_face", spool_face)
    fill("spool_cable", lambda x, y, w, h: (OCHRE[3], OCHRE[1], OCHRE[2])[y] if x == 0 else (OCHRE[2], OCHRE[0], OCHRE[1])[y])
    fill("spool_edge", lambda x, y, w, h: GEAR[4] if y < 2 else GEAR[2])
    fill("knob", lambda x, y, w, h: ORANGE[1])
    fill("cable", lambda x, y, w, h: OCHRE[2])
    fill("orange", lambda x, y, w, h: ORANGE[2])
    fill("bore", lambda x, y, w, h: INK)
    fill("shaft", lambda x, y, w, h: GEAR[5] if x != 1 else OCHRE[2])
    fill("blade", lambda x, y, w, h: GEAR[5] if y in (0, 3) and x == 1 else (GEAR[4] if x == 0 else GEAR[3]))
    fill("point", lambda x, y, w, h: GEAR[5] if y == 0 else GEAR[4])
    fill("barb", lambda x, y, w, h: (ORANGE[1] if x in (0, 3) else GEAR[5]) if y == 0 else (GEAR[5] if x in (0, 3) else GEAR[3]))
    fill("steel", lambda x, y, w, h: GEAR[4])
    fill("edge", lambda x, y, w, h: GEAR[5])
    return img


def hp(key):
    x0, y0, x1, y1 = HP[key]
    return (x0 / 2.0, y0 / 2.0, x1 / 2.0, y1 / 2.0)


def harpoon_elements(loaded):
    """The launcher points north (-z): barrel forward, grip down and back, the reel on its left (west) side."""
    t = "sheet"
    steel = (t, hp("steel"))
    els = [
        box("receiver", (6.5, 6, 6), (9.5, 10, 14),
            {"we": (t, hp("rec_side")), "up": (t, hp("rec_top")), "down": (t, hp("rec_bottom")),
             "ns": (t, hp("rec_end"))}),
        box("barrel", (7, 7.5, -1), (9, 9.5, 6),
            {"we": (t, hp("barrel_side")), "ud": (t, hp("barrel_top")), "north": (t, hp("tank_end"))}),
        box("muzzle", (6.5, 7, -3), (9.5, 10, -1),
            {"we": (t, hp("collar_side")), "ns": (t, hp("collar_end")), "ud": (t, hp("collar_top"))}),
        box("gas_bottle", (7, 5.5, 0), (9, 7.5, 5),
            {"we": (t, hp("tank_side")), "ud": (t, hp("tank_top")), "ns": (t, hp("tank_end"))}),
        box("grip", (7, 2, 10), (9, 6.5, 12),
            {"we": (t, hp("grip_side")), "ns": (t, hp("grip_front")), "ud": (t, hp("grip_end"))},
            rot=("x", 22.5, (8, 6, 11))),
        box("trigger", (7.5, 4.5, 8.5), (8.5, 6, 9), {"all": (t, hp("orange"))}),
        box("trigger_guard", (7.5, 4, 7.5), (8.5, 4.5, 10.5), {"all": steel}),
        box("stock", (7, 6.5, 14), (9, 9.5, 17),
            {"we": (t, hp("stock_side")), "ud": (t, hp("stock_top")), "south": (t, hp("rec_end"))}),
        box("butt", (6.5, 5, 17), (9.5, 10, 18),
            {"ns": (t, hp("butt")), "we": (t, hp("butt_side")), "ud": (t, hp("butt_side"))}),
        box("rear_sight", (7.5, 10, 12), (8.5, 11, 13), {"all": (t, hp("orange"))}),
        box("front_sight", (7.5, 9.5, 0), (8.5, 10.5, 1), {"all": (t, hp("orange"))}),
        box("reel_outer", (3, 5.5, 7.5), (3.5, 10.5, 12.5),
            {"we": (t, hp("spool_face")), "ns": (t, hp("spool_edge")), "ud": (t, hp("spool_edge"))}),
        box("reel_drum", (3.5, 6.5, 8.5), (6, 9.5, 11.5), {"all": (t, hp("spool_cable"))}),
        box("reel_inner", (6, 5.5, 7.5), (6.5, 10.5, 12.5),
            {"we": (t, hp("spool_face")), "ns": (t, hp("spool_edge")), "ud": (t, hp("spool_edge"))}),
        box("crank", (2, 7.5, 9.5), (3, 8.5, 10.5), {"all": (t, hp("knob"))}),
        box("line", (6, 8.25, -3), (6.5, 8.75, 8), {"all": (t, hp("cable"))}),
    ]
    if loaded:
        els += [
            box("head_shaft", (7.5, 8, -6), (8.5, 9, -3), {"we": (t, hp("shaft")), "ud": (t, hp("shaft"))}),
            box("head_blade", (7.75, 6.5, -8), (8.25, 10.5, -6),
                {"we": (t, hp("blade")), "ns": (t, hp("edge")), "ud": (t, hp("edge"))}),
            box("head_barbs", (6, 8.25, -8), (10, 8.75, -6.5),
                {"ud": (t, hp("barb")), "ns": (t, hp("edge")), "we": (t, hp("edge"))}),
            box("head_point", (7.5, 7.5, -10), (8.5, 9.5, -8),
                {"we": (t, hp("point")), "ud": (t, hp("steel")), "north": (t, hp("edge"))}),
        ]
    else:
        els.append(box("bore", (7.5, 8, -3.05), (8.5, 9, -3), {"north": (t, hp("bore"))}))
    return els


# Barrel forward out of the hand; the icon shows the left side (the reel) with the muzzle up and to the left.
HARPOON_DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2.5, 1.5], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 2.5, 1.5], "scale": [0.8, 0.8, 0.8]},
    "firstperson_righthand": {"rotation": [0, -4, 0], "translation": [1.5, 3.25, -1.5], "scale": [0.9, 0.9, 0.9]},
    "firstperson_lefthand": {"rotation": [0, 4, 0], "translation": [1.5, 3.25, -1.5], "scale": [0.9, 0.9, 0.9]},
    "gui": {"rotation": [90, 58, -90], "translation": [-2.5, -2.5, 0], "scale": [0.9, 0.9, 0.9]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, -90, 0], "translation": [-2.5, 0, 0], "scale": [0.8, 0.8, 0.8]},
    "head": {"rotation": [0, 0, 0], "translation": [0, 8, 0], "scale": [1, 1, 1]},
}


def harpoon_model(loaded):
    doc = model({"particle": "item/rock_harpoon", "sheet": "item/rock_harpoon"}, harpoon_elements(loaded),
                display=HARPOON_DISPLAY, parent=None)
    del doc["parent"]
    doc = {"texture_size": [32, 32], **doc}
    return doc


ITEMS = {name: (lambda rows=rows: suit.icon(rows, PAL)) for name, rows in ICONS.items()}
ITEMS["asteroid_belt_compass"] = gen_asteroid_belt_compass
ITEMS["rock_harpoon"] = gen_rock_harpoon
FLAT_ITEMS = ("mag_boots", "manoeuvring_thruster", "rad_gauge", "asteroid_belt_compass")


# --- map icon and sky body ----------------------------------------------------------------------------------
# The belt is not a globe: its icon and sky body are a cluster of three rocks, in the 64-texel design space of the sky
# bodies. (centre x, centre y, radius, seed phase): the big one low and left, its neighbour up and right, a small one
# below that.
BELT_ROCKS = ((25.0, 35.0, 17.5, 0.0), (46.0, 20.5, 9.5, 2.1), (49.0, 44.0, 6.0, 4.4))
BELT_CHIPS = ((12.0, 13.0, 1.6), (56.0, 32.5, 1.3), (37.0, 54.5, 1.7), (33.0, 9.0, 1.1))
BELT_LIGHT = sol.LIGHT
_BELT_NOISE = {}


def _f3(c):
    return (c[0] / 255.0, c[1] / 255.0, c[2] / 255.0)


BELT_RAMP = [_f3(ROCK[1]), _f3(ROCK[2]), _f3(ROCK[4]), _f3(ROCK[5]), _f3(ROCK[6])]


def _belt_noise():
    if "n" not in _BELT_NOISE:
        _BELT_NOISE["n"] = Noise3("asteroid_belt/body")
    return _BELT_NOISE["n"]


def rock_outline(i, theta, r):
    """The rock's radius towards ``theta``: a lumpy, faceted outline, the same every render."""
    ph = BELT_ROCKS[i][3]
    return r * (1.0 + 0.13 * math.sin(2.0 * theta + ph) + 0.09 * math.sin(3.0 * theta + 1.7 * ph + 0.6)
                + 0.05 * math.sin(5.0 * theta + 2.3 * ph + 1.1) + 0.035 * math.sin(9.0 * theta + ph))


def rock_albedo(i, nx, ny, nz):
    """Unlit colour of a point on rock ``i`` (nx, ny, nz on its unit sphere): mottled stone, dark pits, gold dust."""
    n = _belt_noise()
    o = 11.0 * i
    t = n.fbm(nx * 2.1 + o, ny * 2.1 + o, nz * 2.1 + o, 4)
    c = sol.ramp3(BELT_RAMP, clamp((t - 0.28) / 0.46))
    pits = n.fbm(nx * 5.5 + o + 40.0, ny * 5.5 + o, nz * 5.5 + o, 2)
    if pits < 0.36:
        c = sol.lerp3(c, _f3(ROCK[0]), clamp((0.36 - pits) / 0.10) * 0.8)
    dust = n.fbm(nx * 3.4 + o, ny * 3.4 + o + 80.0, nz * 3.4 + o, 3)
    if dust > 0.60:
        c = sol.lerp3(c, _f3(OCHRE[2]), clamp((dust - 0.60) / 0.12) * 0.75)
    return c


def belt_sample(x, y, lit, k_light):
    """The colour at design-space (x, y), or None in open space."""
    for i, (cx, cy, r, _) in enumerate(BELT_ROCKS):
        dx, dy = x - cx, y - cy
        d = math.hypot(dx, dy)
        if d > r * 1.35:
            continue
        rr = rock_outline(i, math.atan2(dy, dx), r)
        if d >= rr:
            continue
        ux, uy = dx / rr, dy / rr
        uz = math.sqrt(max(0.0, 1.0 - ux * ux - uy * uy))
        c = rock_albedo(i, ux, uy, uz)
        if not lit:
            return c
        n = _belt_noise()
        bump = 0.9
        bx = (n.fbm(ux * 3.0 + 5.0 + i, uy * 3.0, uz * 3.0, 3) - 0.5) * bump
        by = (n.fbm(ux * 3.0, uy * 3.0 + 9.0 + i, uz * 3.0, 3) - 0.5) * bump
        lx, ly, lz = ux + bx, uy + by, uz
        ln = math.sqrt(lx * lx + ly * ly + lz * lz) or 1.0
        diff = max(0.0, (lx * BELT_LIGHT[0] + ly * BELT_LIGHT[1] + lz * BELT_LIGHT[2]) / ln)
        k = 0.30 + k_light * diff
        k = math.floor(k * 5.0 + 0.5) / 5.0 * 0.6 + k * 0.4          # a little faceting: rock, not a ball
        return sol.mul3(c, k)
    for cx, cy, r in BELT_CHIPS:
        if math.hypot(x - cx, y - cy) < r:
            c = _f3(ROCK[5] if (x - cx) + (y - cy) < 0 else ROCK[2])
            return sol.lerp3(c, _f3(OCHRE[2]), 0.25) if lit else c
    return None


def belt_square_sample(x, y):
    """The flat square body style: each rock a hard-edged square of its own unlit surface, each chip a small one."""
    for i, (cx, cy, r, _) in enumerate(BELT_ROCKS):
        h = r * 0.86
        dx, dy = x - cx, y - cy
        if abs(dx) <= h and abs(dy) <= h:
            ux, uy = dx / h * 0.72, dy / h * 0.72
            return rock_albedo(i, ux, uy, math.sqrt(max(0.0, 1.0 - ux * ux - uy * uy)))
    for cx, cy, r in BELT_CHIPS:
        if abs(x - cx) <= r and abs(y - cy) <= r:
            return _f3(ROCK[4])
    return None


def render_belt(size, mode, oversample=4):
    """``mode``: globe (the sky body: soft edge), icon (the map icon: stronger light, crisp edge) or square.
    Box-filtered here like tools/gen_solar_art.py's bodies."""
    img = Image.new("RGBA", (size, size), CLEAR)
    px = img.load()
    k = 64.0 / size
    n = 2 if mode == "square" else oversample
    for py in range(size):
        for pxx in range(size):
            acc, cover = [0.0, 0.0, 0.0], 0
            for sy in range(n):
                for sx in range(n):
                    x, y = (pxx + (sx + 0.5) / n) * k, (py + (sy + 0.5) / n) * k
                    c = belt_square_sample(x, y) if mode == "square" else \
                        belt_sample(x, y, True, 1.05 if mode == "icon" else 0.92)
                    if c is not None:
                        acc = [acc[j] + c[j] for j in range(3)]
                        cover += 1
            if cover == 0:
                continue
            alpha = cover / float(n * n)
            if mode != "globe":
                if alpha < 0.5:
                    continue
                alpha = 1.0
            px[pxx, py] = (int(clamp(acc[0] / cover) * 255.0 + 0.5), int(clamp(acc[1] / cover) * 255.0 + 0.5),
                           int(clamp(acc[2] / cover) * 255.0 + 0.5), int(alpha * 255.0 + 0.5))
    return img


SKY = {"solar_asteroid_belt.png": lambda: render_belt(64, "globe"),
       "square/solar_asteroid_belt.png": lambda: render_belt(64, "square")}

# The Drift Catcher's screen, in the panel family of tools/gen_gui_hull.py: the standard well, a row of nine catch
# slots (items at 8 + 18c, 52) under the gauges the screen draws itself, the player inventory in its usual place.
CATCHER_PANEL = dict(name="drift_catcher", w=176, h=166, accent="#D8A858", accent_d="#6E4A1E",
                     wells=((6, 18, 170, 71),), sockets=tuple((7 + 18 * c, 51) for c in range(9)),
                     inventory=(8, 84))


def gen_gui_drift_catcher():
    p = dict(CATCHER_PANEL)
    return hull.gen_gui_hull(p.pop("name"), p.pop("w"), p.pop("h"), p.pop("accent"), p.pop("accent_d"), **p)


GUI = {"planet/asteroid_belt.png": lambda: render_belt(32, "icon"), "drift_catcher.png": gen_gui_drift_catcher}


# --- entities -----------------------------------------------------------------------------------------------
# The drifting rocks. One 128x128 sheet holds three shapes, each a handful of boxes: (name, (x, y, z), (w, h, d),
# pivot, rotation in degrees). Box corners are relative to the pivot. client/DrifterModel.java builds the same boxes
# at the texture offsets pack_boxes() gives them, so change the two together.
DRIFTER_SHAPES = (
    ("lump", (
        ("core", (-6, -5, -6), (12, 10, 12), (0, 0, 0), (0, 0, 0)),
        ("shoulder", (-4, -4, -4), (8, 8, 8), (5, -3, 2), (22, 34, 12)),
        ("flank", (-4, -3, -5), (7, 6, 9), (-6, 3, -2), (-18, 16, 28)),
        ("foot", (-3, -3, -3), (6, 7, 6), (1, 6, 4), (28, -24, 0)),
        ("crown", (-5, -2, -4), (9, 5, 7), (-2, -7, 1), (12, 44, -16)),
        ("nose", (-3, -3, -3), (5, 5, 5), (3, 2, -8), (34, 12, 22)),
        ("chip", (-2, -2, -2), (4, 4, 4), (-8, -3, 6), (40, 30, 10)),
    )),
    ("shard", (
        ("spine", (-8, -4, -4), (16, 7, 8), (0, 0, 0), (0, 0, 8)),
        ("tip", (-4, -3, -3), (9, 5, 6), (10, -2, 0), (10, -14, 20)),
        ("tail", (-4, -2, -3), (8, 4, 5), (-10, 2, 1), (-8, 18, -14)),
        ("ridge", (-5, -2, -2), (10, 3, 4), (1, -5, -1), (14, 6, 12)),
        ("keel", (-3, -2, -2), (7, 4, 5), (-3, 4, 1), (-20, -10, 4)),
        ("fin", (-2, -3, -1), (5, 6, 3), (4, 1, 4), (16, 30, -24)),
        ("splinter", (-2, -2, -2), (4, 3, 3), (-5, -2, -4), (30, 40, 18)),
    )),
    ("twin", (
        ("left", (-5, -5, -5), (10, 10, 10), (-6, 0, 0), (12, 18, 6)),
        ("right", (-4, -5, -4), (9, 9, 9), (6, 1, 0), (-16, -12, 10)),
        ("neck", (-2, -2, -2), (4, 4, 4), (0, 1, 0), (0, 40, 30)),
        ("left_cap", (-3, -2, -3), (6, 5, 6), (-8, -5, 2), (24, 30, -18)),
        ("left_heel", (-2, -3, -3), (5, 6, 5), (-9, 4, -3), (-22, 14, 26)),
        ("right_brow", (-3, -2, -3), (6, 4, 6), (8, -4, -2), (18, -32, 14)),
        ("right_spur", (-2, -2, -3), (5, 4, 6), (9, 4, 3), (-28, 20, -12)),
        ("crumb", (-1, -1, -1), (3, 3, 3), (0, -5, 3), (35, 20, 45)),
    )),
)
DRIFTER_SHEET = 128

# The harpoon head: it flies point first along +z, the eyelet the line ties to at the back.
HARPOON_HEAD = (
    ("shaft", (-1, -1, -3), (2, 2, 6), (0, 0, 0), (0, 0, 0)),
    ("point", (-1, -1, 3), (2, 2, 2), (0, 0, 0), (0, 0, 45)),
    ("tip", (-0.5, -0.5, 5), (1, 1, 2), (0, 0, 0), (0, 0, 45)),
    ("barb_left", (0, -0.5, -4), (1, 1, 4), (1, 0, 4), (0, 28, 0)),
    ("barb_right", (-1, -0.5, -4), (1, 1, 4), (-1, 0, 4), (0, -28, 0)),
    ("barb_up", (-0.5, -1, -4), (1, 1, 4), (0, -1, 4), (28, 0, 0)),
    ("barb_down", (-0.5, 0, -4), (1, 1, 4), (0, 1, 4), (-28, 0, 0)),
    ("eye_top", (-0.5, -2, -6), (1, 1, 3), (0, 0, 0), (0, 0, 0)),
    ("eye_bottom", (-0.5, 1, -6), (1, 1, 3), (0, 0, 0), (0, 0, 0)),
    ("eye_back", (-0.5, -1, -6), (1, 2, 1), (0, 0, 0), (0, 0, 0)),
)
HARPOON_SHEET = 32


def pack_boxes(boxes, sheet, x0=0, y0=0):
    """Shelf-packs the boxes' texture layouts (2(w+d) wide, d+h tall, Minecraft's box unwrap) in order. Returns
    ([(u, v)], the y under the last shelf)."""
    out = []
    x, y, shelf = x0, y0, 0
    for (_, _, (w, h, d), _, _) in boxes:
        tw, th = int(2 * (w + d)), int(d + h)
        if x + tw > sheet:
            x, y, shelf = x0, y + shelf + 1, 0
        out.append((x, y))
        x += tw + 1
        shelf = max(shelf, th)
    return out, y + shelf + 1


def drifter_layout():
    """[(shape name, [(box, (u, v))])] for the three shapes, stacked down the sheet."""
    out, y = [], 0
    for name, boxes in DRIFTER_SHAPES:
        offs, y = pack_boxes(boxes, DRIFTER_SHEET, 0, y)
        out.append((name, list(zip(boxes, offs))))
    assert y <= DRIFTER_SHEET, "drifter sheet overflow"
    return out


def box_faces(u, v, w, h, d):
    """The six face rectangles (x, y, w, h) of a box unwrapped at (u, v): top, bottom, then the four sides."""
    w, h, d = int(w), int(h), int(d)
    return (("top", u + d, v, w, d), ("bottom", u + d + w, v, w, d), ("side", u, v + d, d, h),
            ("front", u + d, v + d, w, h), ("side", u + d + w, v + d, d, h), ("front", u + d + w + d, v + d, w, h))


DRIFTER_KINDS = {
    # ramp, fleck painter key
    "drifter": dict(ramp=ROCK[1:6]),
    "drifter_iridium": dict(ramp=[(36, 34, 40), (50, 47, 54), (66, 62, 70), (84, 80, 88), (106, 102, 110)]),
    "drifter_ice": dict(ramp=[(86, 132, 184), (122, 170, 216), (160, 204, 238), (200, 230, 248), (236, 248, 255)]),
}
FERRO = [(96, 104, 112), (176, 186, 194), (238, 242, 246)]
IRIDIUM = [(150, 132, 220), (226, 230, 244), (255, 255, 255), (132, 226, 208)]
ICE_CRACK = (48, 92, 150)


def gen_drifter(kind):
    """One drifter sheet. Every face of every box is painted as its own facet: a noise body, a lit top-left edge and
    a shaded bottom-right one (so the boxes read as broken rock, not as crates), then the ore.
    drifter: plain rock with glints of ferronickel. drifter_iridium: dark rock veined with bright iridium that
    shows lilac and mint. drifter_ice: blue-white volatile ice with dark fractures and rock still showing through."""
    spec = DRIFTER_KINDS[kind]
    ramp = spec["ramp"]
    size = DRIFTER_SHEET
    rng = rng_for(kind)
    field = tile_noise(rng, size, size, 16, 16, 3)
    rockf = tile_noise(rng, size, size, 10, 10, 2)
    img = new_img(size, size)
    px = img.load()
    for _, boxes in drifter_layout():
        for (name, _, (w, h, d), _, _), (u, v) in boxes:
            for face, fx, fy, fw, fh in box_faces(u, v, w, h, d):
                tone = {"top": 0.10, "bottom": -0.14, "side": -0.04, "front": 0.02}[face]
                for y in range(fy, fy + fh):
                    for x in range(fx, fx + fw):
                        t = (field[y][x] - 0.5) * 1.5 + 0.5 + tone + (rng.random() - 0.5) * 0.16
                        if x == fx or y == fy:
                            t += 0.16
                        if x == fx + fw - 1 or y == fy + fh - 1:
                            t -= 0.2
                        c = pick(ramp, clamp(t, 0.0, 0.999))
                        if kind == "drifter_ice" and rockf[y][x] > 0.66:
                            c = pick(ROCK[1:5], clamp(t, 0.0, 0.999))        # rock showing through the ice
                        if name in ("neck",):
                            c = shade(c, 0.55)                               # the crack between the twins
                        px[x, y] = rgba(c)
                area = fw * fh
                if kind == "drifter":
                    for _ in range(max(1, area // 26)):
                        x, y = fx + rng.randrange(fw), fy + rng.randrange(fh)
                        px[x, y] = rgba(FERRO[1])
                        if x + 1 < fx + fw and rng.random() < 0.6:
                            px[x + 1, y] = rgba(FERRO[2])
                        if y + 1 < fy + fh:
                            px[x, y + 1] = rgba(FERRO[0])
                    if area > 40 and rng.random() < 0.5:
                        x, y = fx + rng.randrange(fw), fy + rng.randrange(fh)
                        px[x, y] = rgba(OCHRE[1])
                elif kind == "drifter_iridium":
                    for _ in range(max(1, area // 34)):
                        x, y = fx + rng.randrange(fw), fy + rng.randrange(fh)
                        dx, dy = rng.choice(((1, 0), (1, 1), (0, 1), (1, -1)))
                        for i in range(rng.randint(2, 4)):
                            xx, yy = x + dx * i, y + dy * i
                            if fx <= xx < fx + fw and fy <= yy < fy + fh:
                                px[xx, yy] = rgba(IRIDIUM[2] if i == 1 else IRIDIUM[1])
                                if fy <= yy + 1 < fy + fh and rng.random() < 0.7:
                                    px[xx, yy + 1] = rgba(IRIDIUM[0] if (xx + yy) % 2 else IRIDIUM[3])
                else:
                    for _ in range(max(1, area // 40)):
                        x, y = fx + rng.randrange(fw), fy + rng.randrange(fh)
                        dx, dy = rng.choice(((1, 1), (1, -1), (1, 0), (0, 1)))
                        for i in range(rng.randint(3, 6)):
                            xx, yy = x + dx * i, y + dy * i
                            if rng.random() < 0.3:
                                yy += 1
                            if fx <= xx < fx + fw and fy <= yy < fy + fh:
                                px[xx, yy] = rgba(ICE_CRACK)
                    for _ in range(max(1, area // 30)):
                        x, y = fx + rng.randrange(fw), fy + rng.randrange(fh)
                        px[x, y] = rgba((255, 255, 255))
    return img


def gen_harpoon_head():
    """The flying head: bright steel, an ochre binding where the line is tied in, orange on the barbs' edges."""
    img = new_img(HARPOON_SHEET, HARPOON_SHEET)
    px = img.load()
    offs, bottom = pack_boxes(HARPOON_HEAD, HARPOON_SHEET)
    assert bottom <= HARPOON_SHEET, "harpoon head sheet overflow"
    for (name, _, (w, h, d), _, _), (u, v) in zip(HARPOON_HEAD, offs):
        for face, fx, fy, fw, fh in box_faces(u, v, w, h, d):
            for y in range(fy, fy + fh):
                for x in range(fx, fx + fw):
                    c = GEAR[4] if face in ("top", "front") else GEAR[3]
                    if x == fx and y == fy:
                        c = GEAR[5]
                    if name == "shaft" and face != "top" and face != "bottom" and y - fy in (0, 1) and face in ("front", "side"):
                        c = GEAR[4] if (x - fx) % 2 else GEAR[3]
                    if name == "shaft" and face in ("top", "bottom") and y - fy in (0, 1):
                        c = OCHRE[2] if y - fy == 0 else OCHRE[0]           # the binding, at the eyelet end
                    if name in ("point", "tip"):
                        c = GEAR[5] if (x + y) % 2 == 0 else GEAR[4]
                    if name.startswith("barb") and (y == fy + fh - 1 or (face in ("top", "bottom") and y == fy)):
                        c = ORANGE[1]
                    if name.startswith("eye"):
                        c = GEAR[2] if (x + y) % 2 else GEAR[3]
                    px[x, y] = rgba(c)
    return img


ENTITY = {"drifter.png": lambda: gen_drifter("drifter"), "drifter_iridium.png": lambda: gen_drifter("drifter_iridium"),
          "drifter_ice.png": lambda: gen_drifter("drifter_ice"), "harpoon_head.png": gen_harpoon_head}


# --- output -------------------------------------------------------------------------------------------------
def rel(path):
    try:
        return os.path.relpath(path, REPO_ROOT)
    except ValueError:
        return path


def save(make, path, force, optimize=False):
    if os.path.exists(path) and not force:
        print("  keep   %s (exists; --force to overwrite)" % rel(path))
        return False
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if os.path.basename(os.path.dirname(path)) == "block":
        save_block(make(), path, "nerospace")  # the Neroland block style, applied once and marked
    else:
        make().save(path, optimize=optimize)
    print("  wrote  %s" % rel(path))
    return True


def save_json(make, path, force):
    if os.path.exists(path) and not force:
        print("  keep   %s (exists; --force to overwrite)" % rel(path))
        return False
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(make(), f, indent=2)
        f.write("\n")
    print("  wrote  %s" % rel(path))
    return True


def item_definition(model_ref):
    return {"model": {"type": "minecraft:model", "model": model_ref}}


SECTIONS = ("block", "item", "gui", "sky", "entity")


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--force", action="store_true", help="overwrite the assets this script owns")
    ap.add_argument("--out", help="render the textures into this directory instead of the mod's assets (no JSON)")
    ap.add_argument("--only", help="comma-separated sections: " + ", ".join(SECTIONS))
    ap.add_argument("--multiloader", "--common", action="store_true", help="accepted for genAssets; always on")
    args = ap.parse_args(argv)
    only = set(args.only.split(",")) if args.only else set(SECTIONS)
    unknown = only - set(SECTIONS)
    if unknown:
        ap.error("unknown section(s): " + ", ".join(sorted(unknown)))
    force = args.force or bool(args.out)
    tex = args.out if args.out else os.path.join(ASSETS, "textures")
    data = not args.out

    if "block" in only:
        print("gen_belt_art: blocks")
        for name, make in BLOCKS.items():
            path = os.path.join(tex, "block", name + ".png")
            save(make, path, force)
            if name in BLOCK_META:
                save_json(BLOCK_META[name], path + ".mcmeta", force)
        if data:
            for name, make in BLOCK_MODELS.items():
                save_json(make, os.path.join(ASSETS, "models", "block", name + ".json"), force)
            for name, make in BLOCKSTATES.items():
                save_json(make, os.path.join(ASSETS, "blockstates", name + ".json"), force)
            for name, shown in BLOCK_ITEMS.items():
                ref = NS + "block/" + shown
                save_json(lambda ref=ref: {"parent": ref}, os.path.join(ASSETS, "models", "item", name + ".json"),
                          force)
                save_json(lambda ref=ref: item_definition(ref), os.path.join(ASSETS, "items", name + ".json"), force)
    if "item" in only:
        print("gen_belt_art: items")
        for name, make in ITEMS.items():
            save(make, os.path.join(tex, "item", name + ".png"), force)
        if data:
            for name in FLAT_ITEMS:
                save_json(lambda name=name: {"parent": "minecraft:item/generated",
                                             "textures": {"layer0": NS + "item/" + name}},
                          os.path.join(ASSETS, "models", "item", name + ".json"), force)
                save_json(lambda name=name: item_definition(NS + "item/" + name),
                          os.path.join(ASSETS, "items", name + ".json"), force)
            save_json(lambda: harpoon_model(True), os.path.join(ASSETS, "models", "item", "rock_harpoon.json"), force)
            save_json(lambda: item_definition(NS + "item/rock_harpoon"),
                      os.path.join(ASSETS, "items", "rock_harpoon.json"), force)
    if "gui" in only:
        print("gen_belt_art: map icon and the Drift Catcher's screen")
        for name, make in GUI.items():
            save(make, os.path.join(tex, "gui", *name.split("/")), force, optimize=True)
    if "sky" in only:
        print("gen_belt_art: sky body")
        for name, make in SKY.items():
            save(make, os.path.join(tex, "sky", *name.split("/")), force, optimize=True)
    if "entity" in only:
        print("gen_belt_art: drifters and the harpoon head")
        for name, make in ENTITY.items():
            save(make, os.path.join(tex, "entity", name), force)
    return 0


if __name__ == "__main__":
    sys.exit(main())
