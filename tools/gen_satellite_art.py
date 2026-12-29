#!/usr/bin/env python3
"""
Satellite and station-yard art generator: the Ground Station, the two relay dishes, the Shipyard Fabricator, the
Fuel Depot Tank, the Mission Display and the four satellite items.

Everything is produced here, textures and the JSON that goes with them, so the art can be re-rendered:

* ``textures/block/*.png`` 16x16 (``mission_display.png`` is a vertical strip with a ``.png.mcmeta``)
* ``models/block/*.json``: multi-element models, authored facing north, every element inside the block and every
  rotation a 22.5 degree step about one axis, so they load on Minecraft 1.20 as well as 26.x
* ``blockstates/*.json``, ``models/item/*.json`` (the lines below 1.21.4) and ``items/*.json`` (1.21.4 and newer)
* ``textures/item/*.png`` 16x16: satellite_frame, survey_satellite, relay_satellite, watch_satellite

Block states
    ground_station, relay_uplink, relay_receiver, shipyard_fabricator   facing (north, east, south, west) x lit
    mission_display                                                     facing
    fuel_depot_tank                                                     level 0..4

Material identities (the station's and the rockets' hull palette)
    Hull steel  cool grey-violet plate (#3E4054, #9E9EB0, #F0F0FA) with ice-cyan fittings (#3CBEDC, #AAF0FF)
    Gunmetal    dark blue frame and truss (#1C202C, #444C62)
    Dish        pale ice-white petals on a gunmetal back
    Accents     survey amber (#FF9E24), relay green (#34BE5C), watch red (#E0506A), rocket fuel orange (#F28C1E)

Deterministic: every noise body is seeded from the md5 of the asset name and nothing is resampled with a filter, so a
re-render is byte-identical. Standard library and Pillow only (``--preview`` also needs numpy).
ADDITIVE-ONLY like the other generators: an existing file is kept unless ``--force`` is passed.

Usage
    python3 tools/gen_satellite_art.py                # fill in whatever is missing
    python3 tools/gen_satellite_art.py --force        # re-render every asset this script owns
    python3 tools/gen_satellite_art.py --check        # exit 1 if a committed file differs from what would be written
    python3 tools/gen_satellite_art.py --preview DIR  # contact sheets of the textures and the models (review only)
"""
import argparse
import hashlib
import io
import json
import math
import os
import random
import sys
import tempfile

try:
    from PIL import Image
except ModuleNotFoundError:
    print("gen_satellite_art: Pillow not installed; skipping (pip install pillow).")
    sys.exit(0)

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from neroland_style import is_finished, save_block  # noqa: E402

REPO_ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(REPO_ROOT, "common", "src", "main", "resources", "assets", "nerospace")
S = 16
NS = "nerospace:"
CLEAR = (0, 0, 0, 0)

# --- palettes (dark -> light) -------------------------------------------------------------------------------
STEEL = [(62, 64, 84), (70, 70, 86), (118, 118, 136), (146, 146, 164), (158, 158, 176), (176, 176, 192),
         (232, 232, 244)]
GUN = [(16, 18, 24), (28, 32, 44), (46, 52, 68), (68, 76, 98), (82, 92, 118), (122, 136, 156)]
ICE = [(24, 96, 120), (60, 190, 220), (110, 220, 252), (170, 240, 255), (242, 252, 255)]
PANEL = [(20, 44, 92), (34, 78, 150), (48, 138, 224), (110, 220, 252)]     # solar cells
AMBER = [(120, 54, 12), (210, 96, 16), (255, 158, 36), (255, 222, 128)]
GREEN = [(16, 62, 34), (26, 116, 58), (52, 190, 92), (120, 244, 140), (214, 255, 220)]
RED = [(84, 20, 36), (150, 34, 54), (224, 80, 106), (255, 154, 164)]
FUEL = [(150, 62, 10), (210, 96, 16), (242, 140, 30), (255, 190, 76), (255, 238, 160)]
HAZARD = [(40, 36, 30), (224, 170, 40), (255, 212, 84)]
SCREEN = [(8, 12, 22), (12, 22, 40), (18, 36, 62), (26, 58, 92)]
WHITE = (242, 252, 255)


def seed_for(name):
    return int(hashlib.md5(name.encode("utf-8")).hexdigest()[:8], 16)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def rgba(c, a=255):
    return c if len(c) == 4 else (c[0], c[1], c[2], a)


def new_img(w=S, h=S):
    return Image.new("RGBA", (w, h), CLEAR)


class Tex:
    """A 16x16 (or taller) canvas with the few strokes these sheets are made of."""

    def __init__(self, name, w=S, h=S):
        self.img = new_img(w, h)
        self.px = self.img.load()
        self.w, self.h = w, h
        self.rng = random.Random(seed_for(name))

    def put(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[x, y] = rgba(c)

    def get(self, x, y):
        return self.px[x, y][:3]

    def rect(self, x0, y0, x1, y1, c):
        """Filled rectangle, x1 and y1 exclusive."""
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.put(x, y, c)

    def plate(self, x0, y0, x1, y1, tones, weights=None):
        """A flat plate with a quiet grain: each pixel one of ``tones``, as on the station's hull."""
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.put(x, y, self.rng.choices(tones, weights)[0])

    def frame(self, x0, y0, x1, y1, hi, lo):
        """A one pixel bevel: light on the top and left edge, dark on the bottom and right."""
        for x in range(x0, x1):
            self.put(x, y0, hi)
            self.put(x, y1 - 1, lo)
        for y in range(y0, y1):
            self.put(x0, y, hi)
            self.put(x1 - 1, y, lo)

    def hline(self, x0, x1, y, c):
        self.rect(x0, y, x1, y + 1, c)

    def vline(self, x, y0, y1, c):
        self.rect(x, y0, x + 1, y1, c)

    def tint(self, x, y, c, t):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[x, y] = rgba(mix(self.px[x, y][:3], c, t))


HULL = [STEEL[3], STEEL[4], STEEL[5]]
HULL_W = [3, 4, 3]
DARK = [GUN[1], GUN[2], GUN[2]]
DARK_W = [2, 3, 2]


def hull_panel(t, x0, y0, x1, y1, rivets=True):
    """One bevelled hull panel with ice-cyan rivets in its corners."""
    t.plate(x0, y0, x1, y1, HULL, HULL_W)
    t.frame(x0, y0, x1, y1, STEEL[6], STEEL[1])
    if rivets and x1 - x0 >= 5 and y1 - y0 >= 5:
        for x, y in ((x0 + 1, y0 + 1), (x1 - 2, y0 + 1), (x0 + 1, y1 - 2), (x1 - 2, y1 - 2)):
            t.put(x, y, ICE[1])


def vents(t, x0, y0, x1, y1):
    for y in range(y0, y1, 2):
        t.hline(x0, x1, y, GUN[1])
        if y + 1 < y1:
            t.hline(x0, x1, y + 1, STEEL[2])


def hazard(t, x0, y0, x1, y1, phase=0):
    for y in range(y0, y1):
        for x in range(x0, x1):
            t.put(x, y, HAZARD[1] if ((x + y + phase) // 2) % 2 == 0 else HAZARD[0])


# --- ground station -----------------------------------------------------------------------------------------
def gen_ground_station_side():
    """Rows read bottom up like the block: plinth (14..16), desk (8..14), rack (5..8), mast and beacon above."""
    t = Tex("ground_station_side")
    t.plate(0, 0, 16, 16, HULL, HULL_W)
    # rows 0..5: mast, dish yoke and whip (small parts sample here)
    t.plate(0, 0, 16, 5, DARK, DARK_W)
    for x in range(0, 16, 4):
        t.vline(x, 0, 5, GUN[3])
    t.hline(0, 16, 0, GUN[4])
    # rows 5..8: the rack behind the desk
    hull_panel(t, 0, 5, 16, 8, rivets=False)
    for x in (2, 5, 8, 11, 14):
        t.put(x, 6, ICE[1] if x in (2, 11) else GUN[2])
    # rows 8..14: the desk, two panels with a vent each
    hull_panel(t, 0, 8, 8, 14)
    hull_panel(t, 8, 8, 16, 14)
    vents(t, 3, 10, 6, 12)
    vents(t, 11, 10, 14, 12)
    # rows 14..16: the plinth
    t.rect(0, 14, 16, 16, GUN[2])
    t.hline(0, 16, 14, GUN[4])
    for x in (1, 5, 10, 14):
        t.put(x, 15, ICE[1])
    return t.img


def gen_ground_station_top():
    t = Tex("ground_station_top")
    t.plate(0, 0, 16, 16, DARK, DARK_W)
    t.frame(0, 0, 16, 16, GUN[4], GUN[0])
    # the rack's lid sits over rows 8..16
    hull_panel(t, 1, 8, 15, 16)
    t.hline(2, 14, 11, STEEL[1])
    for x in (3, 4, 12, 13):
        t.put(x, 13, ICE[1])
    # in front of the desk, the plinth shows a cyan guide line
    t.hline(2, 14, 2, ICE[0])
    t.put(2, 2, ICE[1])
    t.put(13, 2, ICE[1])
    return t.img


def console(on):
    """The sloped desk top, sampled at x 1..15, z 1..8: a wide map screen, a row of keys and three status lamps."""
    t = Tex("ground_station_console")
    t.plate(0, 0, 16, 16, DARK, DARK_W)
    t.frame(1, 1, 15, 8, GUN[4], GUN[0])
    bg = SCREEN[2] if on else SCREEN[0]
    t.rect(2, 2, 11, 5, bg)
    if on:
        # a planet limb, an orbit track and the satellite on it
        for x, y in ((2, 4), (3, 4), (4, 4), (2, 3)):
            t.put(x, y, ICE[0])
        for x, y in ((3, 3), (4, 3), (5, 2), (6, 2), (7, 2), (8, 3), (9, 3), (10, 4)):
            t.put(x, y, ICE[1])
        t.put(7, 2, WHITE)
        t.put(9, 4, AMBER[2])
    else:
        t.put(3, 3, SCREEN[2])
        t.put(4, 3, SCREEN[2])
    # status lamps, one for each kind of satellite
    for i, ramp in enumerate((AMBER, GREEN, RED)):
        t.put(12, 2 + i, ramp[2] if on else ramp[0])
        t.put(13, 2 + i, ramp[3] if on else ramp[0])
    # keys
    for x in range(2, 14):
        t.put(x, 6, STEEL[5] if x % 2 == 0 else STEEL[2])
    t.put(12, 6, ICE[2] if on else ICE[0])
    t.put(13, 6, ICE[2] if on else ICE[0])
    return t.img


def dish_top():
    """The dish from above, concentric about the middle of the sheet: pale petals, gunmetal ribs and a hub."""
    t = Tex("satellite_dish")
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = max(abs(dx), abs(dy))
            ring = int(r) // 2
            base = (STEEL[6], (214, 222, 236), STEEL[5], (206, 214, 230))[ring % 4]
            t.put(x, y, base)
            if abs(abs(dx) - abs(dy)) < 0.6 and r > 1.5:
                t.put(x, y, STEEL[3])
    for i in range(16):
        for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
            t.put(x, y, WHITE)
    t.rect(6, 6, 10, 10, GUN[2])
    t.frame(6, 6, 10, 10, GUN[4], GUN[1])
    t.rect(7, 7, 9, 9, ICE[1])
    t.put(7, 7, ICE[3])
    return t.img


def dish_back():
    t = Tex("satellite_dish_back")
    t.plate(0, 0, 16, 16, DARK, DARK_W)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            if abs(abs(dx) - abs(dy)) < 0.6 or min(abs(dx), abs(dy)) < 0.6:
                t.put(x, y, GUN[3])
            if int(max(abs(dx), abs(dy))) in (3, 7):
                t.put(x, y, GUN[4])
    t.rect(6, 6, 10, 10, GUN[3])
    t.frame(6, 6, 10, 10, GUN[5], GUN[1])
    return t.img


# --- relay dishes -------------------------------------------------------------------------------------------
def relay_side(kind, on):
    """The pedestal sheet. Rows bottom up: foot (14..16), step (13), column and control box (7..13), yoke (6), and
    above it the mast parts: the uplink's emitter, or the receiver's couplers."""
    up = kind == "uplink"
    t = Tex("relay_%s_side" % kind)
    t.plate(0, 0, 16, 16, DARK, DARK_W)
    glow = GREEN[3] if on else GREEN[1]
    core = GREEN[4] if on else GREEN[2]
    dim = GREEN[2] if on else GREEN[0]
    # rows 0..6
    if up:
        # the emitter mast: a ribbed spike with a glowing tip (columns 6..10)
        t.rect(6, 0, 10, 2, core)
        t.put(6, 0, glow)
        t.put(9, 1, glow)
        t.rect(6, 2, 10, 3, GUN[4])
        for y in range(3, 6):
            t.rect(6, y, 10, y + 1, STEEL[5] if y % 2 else STEEL[3])
            t.put(6, y, STEEL[6])
            t.put(9, y, STEEL[1])
        # collar ring seen from the side
        t.rect(0, 0, 5, 2, GUN[3])
        t.hline(0, 5, 0, GUN[5])
        t.rect(11, 0, 16, 2, GUN[3])
        t.hline(11, 16, 0, GUN[5])
    else:
        # the receiver's collector: a short horn with a green catch ring, and coupler coils either side
        t.rect(6, 2, 10, 6, STEEL[3])
        t.vline(6, 2, 6, STEEL[5])
        t.vline(9, 2, 6, STEEL[1])
        t.rect(6, 0, 10, 2, dim)
        t.hline(6, 10, 1, glow)
        for x0 in (0, 11):
            t.rect(x0, 0, x0 + 5, 6, GUN[3])
            t.frame(x0, 0, x0 + 5, 6, GUN[5], GUN[1])
            for y in (2, 4):
                t.hline(x0 + 1, x0 + 4, y, AMBER[3] if on else AMBER[1])
                t.put(x0 + 1, y, AMBER[2] if on else AMBER[0])
    # row 6: yoke
    t.rect(0, 6, 16, 7, GUN[3])
    t.hline(0, 16, 6, GUN[4])
    for x in (2, 13):
        t.put(x, 6, ICE[1])
    # rows 7..13: the column, a hull panel with the direction chevrons
    hull_panel(t, 4, 7, 12, 13, rivets=False)
    t.rect(5, 7, 11, 13, GUN[1])
    t.frame(5, 7, 11, 13, GUN[0], GUN[3])
    for y, c in ((9, glow), (12, dim)) if up else ((9, dim), (12, glow)):
        near, far = (y - 1, y) if up else (y, y - 1)
        t.put(7, near, c)
        t.put(8, near, c)
        t.put(6, far, c)
        t.put(9, far, c)
    # the control box either side of the column in the sheet
    for x0 in (0, 12):
        t.rect(x0, 8, x0 + 4, 13, GUN[2])
        t.frame(x0, 8, x0 + 4, 13, GUN[4], GUN[0])
        t.put(x0 + 1, 10, core)
        t.put(x0 + 2, 10, ICE[1] if on else ICE[0])
        t.put(x0 + 1, 11, GUN[4])
        t.put(x0 + 2, 11, GUN[4])
    # row 13: step
    t.rect(0, 13, 16, 14, STEEL[2])
    t.hline(0, 16, 13, STEEL[4])
    # rows 14..16: the foot with a green service stripe
    t.rect(0, 14, 16, 16, GUN[2])
    t.hline(0, 16, 14, GUN[4])
    for x in range(1, 15):
        if (x // 2) % 2 == (0 if up else 1):
            t.put(x, 15, glow if x in (6, 7, 8, 9) else dim)
    t.put(0, 15, GUN[1])
    t.put(15, 15, GUN[1])
    return t.img


def gen_relay_base_top():
    t = Tex("relay_base_top")
    t.plate(0, 0, 16, 16, DARK, DARK_W)
    t.frame(1, 1, 15, 15, GUN[4], GUN[0])
    hull_panel(t, 3, 3, 13, 13)
    t.rect(5, 5, 11, 11, GUN[2])
    t.frame(5, 5, 11, 11, GUN[1], GUN[4])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        t.put(x, y, GREEN[2])
    return t.img


# --- shipyard fabricator ------------------------------------------------------------------------------------
def gen_fabricator_side():
    """Rows bottom up: the bed with its hazard band (11..16), then the gantry posts' lattice (0..11)."""
    t = Tex("shipyard_fabricator_side")
    t.plate(0, 0, 16, 16, DARK, DARK_W)
    # lattice: uprights at both edges of each 4 pixel bay with a diagonal between
    for x0 in range(0, 16, 4):
        t.vline(x0, 0, 11, STEEL[5])
        t.vline(x0 + 3, 0, 11, STEEL[2])
        for y in range(0, 11):
            t.put(x0 + 1 + (y % 2), y, STEEL[4] if (y // 2) % 2 == 0 else GUN[1])
    for y in (0, 5, 10):
        t.hline(0, 16, y, STEEL[3])
    # the bed
    hull_panel(t, 0, 11, 16, 16, rivets=False)
    hazard(t, 1, 12, 15, 14)
    t.hline(1, 15, 14, GUN[2])
    for x in (2, 7, 8, 13):
        t.put(x, 14, ICE[1])
    return t.img


def fabricator_front(on):
    """The bed's north face (rows 11..16): a build readout, two keys and a short hazard band."""
    t = Tex("shipyard_fabricator_front")
    t.img.paste(gen_fabricator_side())
    hull_panel(t, 0, 11, 16, 16, rivets=False)
    hazard(t, 1, 12, 4, 15)
    hazard(t, 12, 12, 15, 15, phase=2)
    t.rect(5, 12, 11, 15, SCREEN[2] if on else SCREEN[0])
    t.frame(4, 11, 12, 16, GUN[4], GUN[1])
    t.rect(5, 12, 11, 15, SCREEN[2] if on else SCREEN[0])
    if on:
        # a little rocket outline being filled in, and a progress bar
        t.put(6, 13, ICE[1])
        t.put(7, 12, ICE[2])
        t.put(7, 13, ICE[3])
        t.put(8, 13, ICE[1])
        t.hline(5, 9, 14, GREEN[3])
        t.hline(9, 11, 14, GREEN[0])
        t.put(10, 12, AMBER[2])
    else:
        t.hline(5, 11, 14, SCREEN[1])
    return t.img


def fabricator_top(on):
    """From above: the build plate's grid in the front two thirds, the gantry's beam and carriage behind it."""
    t = Tex("shipyard_fabricator_top")
    t.plate(0, 0, 16, 16, HULL, HULL_W)
    t.frame(0, 0, 16, 16, STEEL[6], STEEL[1])
    # build plate, z 1..11
    t.rect(2, 1, 14, 11, GUN[1])
    line = ICE[1] if on else ICE[0]
    for x in range(2, 14):
        for y in range(1, 11):
            if (x - 2) % 3 == 0 or (y - 1) % 3 == 0:
                t.put(x, y, line if on else GUN[3])
    t.frame(2, 1, 14, 11, GUN[4], GUN[0])
    if on:
        for x, y in ((5, 4), (8, 4), (11, 4), (5, 7), (8, 7), (11, 7)):
            t.put(x, y, ICE[3])
    # behind the plate: the beam's lid
    t.rect(1, 12, 15, 16, GUN[2])
    t.hline(1, 15, 12, GUN[4])
    t.hline(1, 15, 14, HAZARD[1])
    for x in range(1, 15, 2):
        t.put(x, 14, HAZARD[0])
    return t.img


def gen_fabricator_arm():
    """The beam and the arm: a yellow safety rail on gunmetal, an ice-cyan cable run, bolted ends."""
    t = Tex("shipyard_fabricator_arm")
    t.plate(0, 0, 16, 16, [STEEL[3], STEEL[4], STEEL[5]], HULL_W)
    for y0 in (0, 8):
        t.hline(0, 16, y0, STEEL[6])
        t.hline(0, 16, y0 + 1, HAZARD[2])
        t.hline(0, 16, y0 + 2, HAZARD[1])
        for x in range(0, 16, 4):
            t.put(x, y0 + 1, HAZARD[0])
            t.put(x, y0 + 2, HAZARD[0])
        t.hline(0, 16, y0 + 3, GUN[1])
        t.hline(0, 16, y0 + 5, ICE[0])
        for x in range(1, 16, 3):
            t.put(x, y0 + 5, ICE[1])
        t.hline(0, 16, y0 + 7, STEEL[1])
    return t.img


def fabricator_head(on):
    """Carriage, tool head, nozzle and the work on the plate, each in its own patch of the sheet.
    carriage 0..8 x 0..8, tool head 8..16 x 0..8, nozzle 0..4 x 8..12, arc 4..8 x 8..12, work 0..16 x 12..16
    (side 12..14, top 8..16 x 8..12)."""
    t = Tex("shipyard_fabricator_head")
    t.plate(0, 0, 16, 16, DARK, DARK_W)
    # carriage
    t.frame(0, 0, 8, 8, GUN[4], GUN[0])
    t.rect(2, 2, 6, 6, STEEL[2])
    t.frame(2, 2, 6, 6, STEEL[5], STEEL[1])
    t.put(3, 3, ICE[2] if on else ICE[0])
    t.put(4, 4, ICE[1] if on else ICE[0])
    # tool head
    t.rect(8, 0, 16, 8, GUN[2])
    t.frame(8, 0, 16, 8, GUN[5], GUN[0])
    t.hline(9, 15, 2, HAZARD[1])
    t.hline(9, 15, 5, GUN[4])
    t.put(10, 6, AMBER[3] if on else AMBER[0])
    t.put(13, 6, ICE[2] if on else ICE[0])
    # nozzle
    t.rect(0, 8, 4, 12, STEEL[2])
    t.vline(0, 8, 12, STEEL[5])
    t.vline(3, 8, 12, STEEL[1])
    t.hline(0, 4, 11, AMBER[2] if on else GUN[4])
    # arc
    if on:
        t.rect(4, 8, 8, 12, FUEL[3])
        t.rect(5, 9, 7, 11, WHITE)
        t.put(4, 8, FUEL[2])
        t.put(7, 11, FUEL[2])
    else:
        t.rect(4, 8, 8, 12, GUN[3])
        t.rect(5, 9, 7, 11, GUN[1])
    # the work: a hull section, seen from above (8..16 x 8..12) and from the side (0..16 x 12..14)
    t.plate(8, 8, 16, 12, HULL, HULL_W)
    t.frame(8, 8, 16, 12, STEEL[6], STEEL[1])
    seam = FUEL[4] if on else STEEL[1]
    t.hline(9, 15, 10, seam)
    if on:
        t.put(12, 10, WHITE)
        t.put(11, 9, FUEL[3])
    t.put(9, 9, ICE[1])
    t.put(14, 9, ICE[1])
    t.plate(0, 12, 16, 14, HULL, HULL_W)
    t.hline(0, 16, 12, STEEL[6])
    t.hline(0, 16, 13, STEEL[1])
    for x in (2, 7, 12):
        t.put(x, 13, seam)
    t.rect(0, 14, 16, 16, GUN[2])
    return t.img


# --- fuel depot tank ----------------------------------------------------------------------------------------
def gen_tank_side():
    """The shell. The stepped body shows columns 5..11 in front, 3..5 and 11..13 a step back and 1..3 and 13..15
    behind that, so the sheet is shaded by column and the three steps read as one round tank. Bottom up: skid
    (15), lower dome, belly between two fuel-orange bands, upper dome, valve (0)."""
    t = Tex("fuel_depot_tank_side")
    lit = [(222, 228, 240), (232, 236, 246), STEEL[6]]
    mid = [(190, 194, 210), (200, 204, 220), (208, 212, 228)]
    dim = [STEEL[4], (166, 168, 186), STEEL[5]]
    for x in range(16):
        e = min(x, 15 - x)
        tones = dim if e < 3 else (mid if e < 5 else lit)
        t.plate(x, 0, x + 1, 16, tones, [3, 4, 3])
    t.vline(6, 2, 14, WHITE)
    for x in (0, 15):
        t.vline(x, 0, 16, STEEL[2])
    # domes: a darker course at the top and bottom of the shell
    for y in (2, 13):
        for x in range(16):
            t.tint(x, y, STEEL[1], 0.35)
    # bands: gunmetal strap with a fuel-orange line
    for y0 in (4, 10):
        t.hline(0, 16, y0, GUN[3])
        t.hline(0, 16, y0 + 1, FUEL[2])
        for x in range(16):
            e = min(x, 15 - x)
            if e < 3:
                t.put(x, y0 + 1, FUEL[0])
                t.put(x, y0, GUN[1])
            elif e < 5:
                t.put(x, y0 + 1, FUEL[1])
                t.put(x, y0, GUN[2])
        t.put(6, y0 + 1, FUEL[4])
        t.put(6, y0, GUN[5])
    # valve row and skid rows
    t.hline(0, 16, 0, GUN[3])
    t.hline(0, 16, 1, GUN[2])
    t.hline(0, 16, 14, GUN[3])
    t.hline(0, 16, 15, GUN[1])
    for x in (2, 7, 8, 13):
        t.put(x, 15, FUEL[2] if x in (7, 8) else ICE[1])
    return t.img


def gen_tank_top():
    t = Tex("fuel_depot_tank_top")
    shell = [(206, 214, 230), (222, 228, 240), STEEL[6]]
    t.plate(0, 0, 16, 16, DARK, DARK_W)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = math.hypot(dx, dy)
            if d < 7.6:
                t.put(x, y, t.rng.choices(shell, [3, 4, 3])[0])
                if d > 6.4:
                    t.tint(x, y, STEEL[2], 0.5)
                elif 4.2 < d < 5.2:
                    t.put(x, y, STEEL[3])
    # valve wheel
    t.rect(5, 5, 11, 11, GUN[2])
    t.frame(5, 5, 11, 11, GUN[4], GUN[0])
    t.rect(7, 7, 9, 9, FUEL[2])
    t.put(7, 7, FUEL[4])
    for x, y in ((6, 6), (9, 6), (6, 9), (9, 9)):
        t.put(x, y, GUN[5])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        t.put(x, y, ICE[1])
    return t.img


def tank_gauge(level):
    """The sight glass (columns 6..10, rows 3..13): four cells that fill from the bottom, ``level`` of them lit."""
    t = Tex("fuel_depot_tank_gauge")
    t.plate(0, 0, 16, 16, DARK, DARK_W)
    t.rect(6, 3, 10, 13, GUN[1])
    t.frame(6, 3, 10, 13, GUN[5], GUN[0])
    for cell in range(4):
        y0 = 10 - cell * 2
        full = cell < level
        top = cell == level - 1
        for y in (y0, y0 + 1):
            if full:
                t.put(7, y, FUEL[4] if (top and y == y0) else FUEL[3])
                t.put(8, y, FUEL[2] if y == y0 else FUEL[1])
            else:
                t.put(7, y, SCREEN[3] if y == y0 else SCREEN[1])
                t.put(8, y, SCREEN[1])
    # tick marks on the frame
    for y in (4, 6, 8, 10, 12):
        t.put(9, y, STEEL[5])
    # the housing's own sides and ends sample the rest of the sheet
    t.rect(0, 0, 6, 16, GUN[2])
    t.vline(0, 0, 16, GUN[4])
    t.rect(10, 0, 16, 16, GUN[2])
    t.vline(15, 0, 16, GUN[0])
    return t.img


# --- mission display ----------------------------------------------------------------------------------------
DISPLAY_FRAMES = 8
ORBIT = ((3, 9), (4, 7), (6, 5), (8, 4), (10, 4), (12, 5), (13, 7), (13, 9))


def display_frame(f):
    """One frame of the wall screen (seen at 1..15): a planet limb, an orbit with a satellite going round, the three
    satellite lamps and a small signal graph. Adjacent screens share the thin bezel, so a wall reads as one."""
    t = Tex("mission_display_%d" % f)
    t.rect(0, 0, 16, 16, SCREEN[1])
    # grid
    for i in range(1, 15):
        if i % 4 == 2:
            t.vline(i, 1, 15, SCREEN[2])
            t.hline(1, 15, i, SCREEN[2])
    # planet limb, bottom left
    for y in range(8, 15):
        for x in range(1, 9):
            d = math.hypot(x - 2.5, y - 13.5)
            if d < 4.3:
                t.put(x, y, ICE[0] if d < 3.4 else ICE[1])
    t.put(3, 12, PANEL[1])
    t.put(2, 13, PANEL[1])
    t.put(4, 13, GREEN[1])
    # orbit track and the satellite
    for i, (x, y) in enumerate(ORBIT):
        t.put(x, y, SCREEN[3])
    x, y = ORBIT[f % len(ORBIT)]
    t.put(x, y, WHITE)
    px, py = ORBIT[(f - 1) % len(ORBIT)]
    t.put(px, py, ICE[1])
    # satellite lamps, top left: survey, relay, watch
    for i, ramp in enumerate((AMBER, GREEN, RED)):
        blink = (f + i * 3) % DISPLAY_FRAMES < 6
        t.put(2 + i * 2, 2, ramp[3] if blink else ramp[1])
    # signal graph, bottom right
    heights = (2, 3, 1, 4, 2, 3)
    for i in range(5):
        h = heights[(i + f) % len(heights)]
        for k in range(h):
            t.put(10 + i, 13 - k, GREEN[2] if k < h - 1 else GREEN[3])
    t.hline(10, 15, 14, SCREEN[3])
    # scan line
    sy = 1 + (f * 2) % 14
    for sx in range(1, 15):
        t.tint(sx, sy, ICE[2], 0.12)
    return t.img


def gen_mission_display():
    out = new_img(S, S * DISPLAY_FRAMES)
    for f in range(DISPLAY_FRAMES):
        out.paste(display_frame(f), (0, f * S))
    return out


def gen_mission_display_frame():
    """Bezel and back: gunmetal with a cyan power lamp bottom right and mounting bolts on the back."""
    t = Tex("mission_display_frame")
    t.plate(0, 0, 16, 16, DARK, DARK_W)
    t.frame(0, 0, 16, 16, GUN[4], GUN[0])
    t.frame(1, 1, 15, 15, GUN[1], GUN[3])
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        t.put(x, y, STEEL[3])
    t.rect(6, 6, 10, 10, GUN[3])
    t.frame(6, 6, 10, 10, GUN[4], GUN[1])
    t.put(13, 15, ICE[1])
    t.put(14, 15, ICE[3])
    return t.img


# --- items --------------------------------------------------------------------------------------------------
def art(rows, legend):
    assert len(rows) == S and all(len(r) == S for r in rows), "art rows must be 16x16"
    img = new_img()
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                px[x, y] = rgba(legend[ch])
    return img


BASE_LEGEND = {
    "o": STEEL[0], "d": STEEL[1], "s": STEEL[4], "l": STEEL[5], "w": STEEL[6], "g": GUN[2], "k": GUN[1],
    "c": ICE[1], "C": ICE[3], "p": PANEL[1], "P": PANEL[2], "q": PANEL[0], "Q": PANEL[3],
    "y": HAZARD[1],
}


def legend(accent):
    out = dict(BASE_LEGEND)
    out.update({"a": accent[1], "A": accent[2], "h": accent[3], "x": accent[0]})
    return out


def gen_satellite_frame():
    """The bare bus: an open truss with folded wing stubs and an empty payload bay."""
    return art([
        "................",
        "......oooo......",
        ".....owlldo.....",
        "....os.kk.do....",
        "...ol.k..k.so...",
        ".oodskcggckldoo.",
        ".oqo.kg..gk.oqo.",
        ".oPdkg....gkdPo.",
        ".oPdkg....gkdPo.",
        ".oqo.kg..gk.oqo.",
        ".oodlkcggcksdoo.",
        "...os.k..k.do...",
        "....ol.kk.do....",
        ".....osssdo.....",
        "......oooo......",
        "................",
    ], legend(AMBER))


def satellite(accent, payload, extra=None):
    """A finished satellite: the same bus with its wings out; ``payload`` rows (6 wide) fill the bay and ``extra``
    replaces whole rows (row number -> row) to give each kind its own outline."""
    rows = [
        "................",
        "......oooo......",
        ".....owllso.....",
        "ooo.owllssdo.ooo",
        "oPqoowssssdooPqo",
        "oPPdl%%%%%%sdPPo",
        "oQPol%%%%%%doQPo",
        "oPPdl%%%%%%sdPPo",
        "oPPdl%%%%%%sdPPo",
        "oQPol%%%%%%doQPo",
        "oPPds%%%%%%ddPPo",
        "oPqoossssddooPqo",
        "ooo.ossssddo.ooo",
        ".....osdddo.....",
        "......oooo......",
        "................",
    ]
    out = []
    it = iter(payload)
    for r in rows:
        out.append(r.replace("%%%%%%", next(it)) if "%%%%%%" in r else r)
    for y, r in (extra or {}).items():
        out[y] = r
    return art(out, legend(accent))


def gen_survey_satellite():
    # an amber lens in a dark housing
    return satellite(AMBER, ["kkkkkk", "kxaaxk", "kaAhak", "kaAAak", "kxaaxk", "kkkkkk"],
                     {13: ".....osdddo.....", 14: "......okko......", 15: "......oaAo......"})


def gen_relay_satellite():
    # a white dish with a green feed
    return satellite(GREEN, ["gwwwwg", "wwllww", "wlAhlw", "wlaAlw", "wwllww", "gwwwwg"],
                     {0: "....ow....wo....", 1: ".....owwwwo.....", 2: ".....owAAso....."})


def gen_watch_satellite():
    # a red scanning eye behind a cross-hair
    return satellite(RED, ["kkckkk", "kaAAak", "cAhwAc", "kAwhAk", "kaAAak", "kkkckk"],
                     {0: ".........oho....", 1: "......ooooAo....", 14: "....oAoooo......", 15: "....oho........."})


# --- models -------------------------------------------------------------------------------------------------
SIDES = ("north", "south", "west", "east", "up", "down")
EDGE = {"north": (2, 0, 0.0), "south": (2, 1, 16.0), "west": (0, 0, 0.0), "east": (0, 1, 16.0),
        "up": (1, 1, 16.0), "down": (1, 0, 0.0)}


def _c(v):
    return max(0.0, min(16.0, v))


def auto_uv(side, f, t):
    """Minecraft's own projection, written out so the models do not depend on it."""
    x0, y0, z0 = f
    x1, y1, z1 = t
    if side == "north":
        uv = (16 - x1, 16 - y1, 16 - x0, 16 - y0)
    elif side == "south":
        uv = (x0, 16 - y1, x1, 16 - y0)
    elif side == "west":
        uv = (z0, 16 - y1, z1, 16 - y0)
    elif side == "east":
        uv = (16 - z1, 16 - y1, 16 - z0, 16 - y0)
    elif side == "up":
        uv = (x0, z0, x1, z1)
    else:
        uv = (x0, 16 - z1, x1, 16 - z0)
    return [num(_c(v)) for v in uv]


def num(v):
    v = round(float(v), 4)
    return int(v) if v == int(v) else v


def box(name, frm, to, tex, faces=None, rot=None, shade=True, omit=""):
    """One element. ``tex`` is the texture key of every face; ``faces`` overrides a side with a key, a
    ``(key, uv)`` pair or None (no face). ``omit`` is a string of side initials to leave out (``d`` = down ...).
    A face that lies on the block's boundary gets its cullface, unless the element is rotated."""
    faces = faces or {}
    out = {}
    for side in SIDES:
        if side[0] in omit:
            continue
        spec = faces.get(side, tex)
        if spec is None:
            continue
        key, uv = (spec, None) if isinstance(spec, str) else spec
        face = {"texture": "#" + key, "uv": [num(v) for v in uv] if uv else auto_uv(side, frm, to)}
        axis, end, edge = EDGE[side]
        if not rot and (frm, to)[end][axis] == edge:
            face["cullface"] = side
        out[side] = face
    el = {"name": name, "from": [num(v) for v in frm], "to": [num(v) for v in to]}
    if rot:
        el["rotation"] = {"angle": rot[1], "axis": rot[0], "origin": [num(v) for v in rot[2]]}
    if not shade:
        el["shade"] = False
    el["faces"] = out
    return el


def model(textures, elements, particle, display=None):
    tex = {"particle": NS + "block/" + particle}
    tex.update({k: NS + "block/" + v for k, v in textures.items()})
    doc = {"parent": "minecraft:block/block", "textures": tex, "elements": elements}
    if display:
        doc["display"] = display
    return doc


def dish(cx, y0, cz, r, rot=None, top="dish", back="back", feed=None, feed_len=3):
    """A stepped parabolic dish opening upwards, centred on (cx, cz) with its hub at ``y0``: a hub plate, then
    rings that each sit a step higher and have their corners cut, and a raised lip, so the bowl reads from any
    side. ``r`` is the half width (4, 5 or 6). A feed stands on a post in the middle. ``rot`` tilts every part."""
    els = []
    rim = (top, (0, 0, 16, 1))

    def part(name, x0, ya, z0, x1, yb, z1):
        f, t = (cx + x0, y0 + ya, cz + z0), (cx + x1, y0 + yb, cz + z1)
        uvt = (8 + x0, 8 + z0, 8 + x1, 8 + z1)
        uvd = (8 + x0, 8 - z1, 8 + x1, 8 - z0)
        els.append(box(name, f, t, top, {"up": (top, uvt), "down": (back, uvd), "north": rim, "south": rim,
                                         "west": rim, "east": rim}, rot=rot))

    def ring(name, inner, outer, ya, yb, span, corner=0):
        part(name + "_n", -span, ya, -outer, span, yb, -inner)
        part(name + "_s", -span, ya, inner, span, yb, outer)
        part(name + "_w", -outer, ya, -span, -inner, yb, span)
        part(name + "_e", inner, ya, -span, outer, yb, span)
        if corner:
            for sx in (-1, 1):
                for sz in (-1, 1):
                    x0, x1 = sorted((sx * span, sx * (span + corner)))
                    z0, z1 = sorted((sz * span, sz * (span + corner)))
                    part(name + "_c", x0, ya, z0, x1, yb, z1)

    part("dish_hub", -2, 0, -2, 2, 1, 2)
    if r == 4:
        ring("dish_ring", 2, 4, 1, 2, 2, corner=1)
        ring("dish_lip", 3, 4, 2, 3, 2)
        top_y = 1
    elif r == 5:
        ring("dish_ring", 2, 4, 1, 2, 2, corner=2)
        ring("dish_outer", 4, 5, 2, 3, 3)
        ring("dish_lip", 4, 5, 3, 3.5, 3)
        top_y = 1
    else:
        ring("dish_ring", 2, 4, 1, 2, 2, corner=2)
        ring("dish_outer", 4, 6, 2, 3, 4, corner=1)
        ring("dish_lip", 5, 6, 3, 4, 4)
        top_y = 1
    if feed:
        key, post_uv, tip_uv = feed
        els.append(box("feed_post", (cx - 0.5, y0 + top_y, cz - 0.5), (cx + 0.5, y0 + top_y + feed_len, cz + 0.5),
                       key, {s: (key, post_uv) for s in SIDES}, rot=rot, omit="ud"))
        els.append(box("feed_tip", (cx - 1, y0 + top_y + feed_len, cz - 1),
                       (cx + 1, y0 + top_y + feed_len + 1, cz + 1), key, {s: (key, tip_uv) for s in SIDES},
                       rot=rot, shade=False))
    return els


def ground_station(on):
    side, top = "side", "top"
    scr = "console"
    tilt = ("x", -22.5, (8, 8.5, 7.5))
    dish_rot = ("x", -22.5, (10.5, 12, 12))
    els = [
        box("plinth", (0, 0, 0), (16, 2, 16), side, {"up": top, "down": top}),
        box("desk_back", (1, 2, 8), (15, 8, 16), side, omit="ud"),
        box("desk_leg_w", (1, 2, 3), (5, 8, 8), side, {"south": None}, omit="ud"),
        box("desk_leg_e", (11, 2, 3), (15, 8, 8), side, {"south": None}, omit="ud"),
        box("console", (1, 8.5, 1.5), (15, 10, 7.5), side,
            {"up": (scr, (1, 1, 15, 8)), "down": (side, (1, 0, 15, 5)), "north": (side, (1, 6, 15, 7.5)),
             "south": (side, (1, 6, 15, 7.5)), "west": (side, (0, 6, 6, 7.5)), "east": (side, (0, 6, 6, 7.5))},
            rot=tilt, shade=on is False),
        box("rack", (1, 8, 8), (15, 11, 16), side, {"up": top}, omit="d"),
        box("mast", (9.5, 11, 11), (11.5, 12, 13), side, {s: (side, (4, 1, 6, 2)) for s in SIDES}, omit="ud"),
        box("beacon_base", (2, 11, 11), (5, 12, 14), side, {s: (side, (0, 1, 3, 2)) for s in SIDES}, omit="d"),
        box("beacon_whip", (3, 12, 12), (4, 16, 13), side, {s: (side, (4, 0, 5, 4)) for s in SIDES}, omit="ud"),
        box("beacon_lamp", (2.5, 14, 11.5), (4.5, 15, 13.5), scr,
            {s: (scr, (12, 2, 14, 3)) for s in SIDES}, shade=False),
    ]
    els += dish(10.5, 12, 12, 4, rot=dish_rot, feed=(scr, (12, 6, 13, 7), (12, 6, 14, 7)), feed_len=3)
    tex = {"side": "ground_station_side", "top": "ground_station_top",
           "console": "ground_station_console_on" if on else "ground_station_console",
           "dish": "satellite_dish", "back": "satellite_dish_back"}
    return model(tex, els, "ground_station_side")


def relay(kind, on):
    side = "side"
    up = kind == "uplink"
    els = [
        box("foot", (1, 0, 1), (15, 2, 15), side, {"up": "top", "down": "top"}),
        box("step", (3, 2, 3), (13, 3, 13), side, {"up": "top"}, omit="d"),
        box("column", (5, 3, 5), (11, 9, 11), side,
            {s: (side, (5, 7, 11, 13)) for s in ("north", "south", "west", "east")}, omit="ud"),
        box("yoke", (4, 9, 4), (12, 10, 12), side,
            {"north": (side, (4, 6, 12, 7)), "south": (side, (4, 6, 12, 7)), "west": (side, (4, 6, 12, 7)),
             "east": (side, (4, 6, 12, 7)), "up": "top", "down": "top"}),
    ]
    cb = {"west": (side, (13, 8, 16, 13)), "east": (side, (13, 8, 16, 13)), "up": (side, (0, 6, 4, 7))}
    if up:
        els.append(box("control_box", (6, 3, 2), (10, 8, 5), side,
                       dict(cb, north=(side, (0, 8, 4, 13)), south=None), omit="d"))
    else:
        els.append(box("control_box", (6, 3, 11), (10, 8, 14), side,
                       dict(cb, south=(side, (0, 8, 4, 13)), north=None), omit="d"))
    if up:
        # the dish looks straight up and carries a tall emitter
        els += dish(8, 10, 8, 6)
        els += [
            box("emitter_collar", (6, 11, 6), (10, 12, 10), side,
                {s: (side, (0, 0, 4, 1)) for s in SIDES}, omit="d"),
            box("emitter", (7, 12, 7), (9, 15, 9), side, {s: (side, (6, 3, 8, 6)) for s in SIDES}, omit="ud"),
            box("emitter_tip", (7, 15, 7), (9, 16, 9), side, {s: (side, (6, 0, 8, 1)) for s in SIDES},
                shade=False),
            box("emitter_halo", (6, 14, 6), (10, 14.5, 10), side, {s: (side, (6, 0, 10, 0.5)) for s in SIDES},
                shade=False),
        ]
    else:
        # the dish is tipped 45 degrees towards the front and catches the beam in a short horn; couplers hand the
        # power on at both sides of the foot
        rot = ("x", -45, (8, 11.5, 8))
        els += dish(8, 10, 8, 5, rot=rot, feed=(side, (6, 2, 7, 5), (6, 0, 8, 1)), feed_len=3)
        els += [
            box("coupler_w", (0, 2, 6), (3, 5, 10), side,
                {"north": (side, (0, 0, 3, 3)), "south": (side, (2, 0, 5, 3)), "west": (side, (0, 1, 4, 4)),
                 "east": None, "up": (side, (0, 0, 3, 4))}, omit="d"),
            box("coupler_e", (13, 2, 6), (16, 5, 10), side,
                {"north": (side, (2, 0, 5, 3)), "south": (side, (0, 0, 3, 3)), "east": (side, (0, 1, 4, 4)),
                 "west": None, "up": (side, (0, 0, 3, 4))}, omit="d"),
        ]
    name = "relay_%s_side" % kind
    tex = {"side": name + ("_on" if on else ""), "top": "relay_base_top", "dish": "satellite_dish",
           "back": "satellite_dish_back"}
    return model(tex, els, name)


def fabricator(on, centred=False):
    side, arm, head = "side", "arm", "head"
    els = [
        box("bed", (0, 0, 0), (16, 5, 16), side, {"north": "front", "up": "top", "down": "top"}),
        box("plate", (2, 5, 1), (14, 6, 11), "top",
            {s: ("top", (2, 1, 14, 2)) for s in ("north", "south", "west", "east")}, omit="d", shade=not on),
        box("post_w", (1, 5, 12), (4, 14, 15), side, omit="ud"),
        box("post_e", (12, 5, 12), (15, 14, 15), side, omit="ud"),
        box("beam", (0, 13, 11.5), (16, 16, 15.5), arm,
            {"north": (arm, (0, 0, 16, 3)), "south": (arm, (0, 0, 16, 3)), "up": (arm, (0, 4, 16, 8)),
             "down": (arm, (0, 4, 16, 8)), "west": (arm, (0, 0, 4, 3)), "east": (arm, (0, 0, 4, 3))}),
        box("brace_w", (3.5, 9.5, 13), (8.5, 10.5, 14), arm,
            {s: (arm, (0, 7, 5, 8)) for s in SIDES}, rot=("z", 45, (4, 10, 13.5))),
        box("brace_e", (7.5, 9.5, 13), (12.5, 10.5, 14), arm,
            {s: (arm, (0, 7, 5, 8)) for s in SIDES}, rot=("z", -45, (12, 10, 13.5))),
        box("carriage", (6, 12.5, 10.5), (10, 16, 11.5), head,
            {"north": (head, (2, 2, 6, 5.5)), "up": (head, (0, 0, 4, 1)), "down": (head, (0, 0, 4, 1)),
             "west": (head, (0, 0, 1, 3.5)), "east": (head, (0, 0, 1, 3.5)), "south": None}),
        box("arm", (7, 13, 3), (9, 15, 10.5), arm,
            {"west": (arm, (0, 8, 7.5, 10)), "east": (arm, (0, 8, 7.5, 10)), "up": (arm, (0, 9, 2, 16)),
             "down": (arm, (0, 11, 2, 16)), "north": (arm, (0, 8, 2, 10)), "south": None}),
        box("tool_head", (6, 9, 2), (10, 13, 6), head,
            {s: (head, (10, 1, 14, 5)) for s in ("north", "south", "west", "east")} |
            {"up": (head, (9, 3, 13, 7)), "down": (head, (9, 3, 13, 7))}),
        box("nozzle", (7, 7.5, 3), (9, 9, 5), head, {s: (head, (1, 8, 3, 9.5)) for s in SIDES}, omit="u"),
        box("arc", (7, 7, 3), (9, 7.5, 5), head,
            {s: (head, (5, 9, 7, 9.5)) for s in ("north", "south", "west", "east")} |
            {"down": (head, (5, 9, 7, 11)), "up": None}, shade=False),
        box("work", (5, 6, 2), (11, 7, 6), head,
            {s: (head, (1, 12, 7, 13)) for s in ("north", "south")} |
            {s: (head, (1, 12, 5, 13)) for s in ("west", "east")} | {"up": (head, (9, 8, 15, 12))},
            omit="d", shade=not on),
    ]
    tex = {"side": "shipyard_fabricator_side", "front": "shipyard_fabricator_front" + ("_on" if on else ""),
           "top": "shipyard_fabricator_top" + ("_on" if on else ""), "arm": "shipyard_fabricator_arm",
           "head": "shipyard_fabricator_head" + ("_on" if on else "")}
    return model(tex, els, "shipyard_fabricator_side")


def tank(level):
    side, top, g = "side", "top", "gauge"
    els = [
        box("skid", (1, 0, 1), (15, 1, 15), side, {"up": top, "down": top}),
        box("neck", (5, 1, 5), (11, 2, 11), side, omit="ud"),
        box("shoulder", (4, 2, 4), (12, 14, 12), side, {"up": top, "down": top}),
        box("core", (3, 3, 3), (13, 13, 13), side, {"up": top, "down": top}),
        box("belly_x", (1, 4, 5), (15, 12, 11), side, {"up": top, "down": top}),
        box("belly_z", (5, 4, 1), (11, 12, 15), side, {"up": top, "down": top}),
        box("valve", (6, 14, 6), (10, 16, 10), side,
            {s: (side, (6, 0, 10, 2)) for s in ("north", "south", "west", "east")} | {"up": top}, omit="d"),
    ]
    # a sight glass on each face, so the level reads from every side of a cluster
    glass = (g, (6, 3, 10, 13))
    edge = (g, (0, 3, 1, 13))
    lid = (g, (1, 0, 5, 1))
    els += [
        box("gauge_n", (6, 3, 0), (10, 13, 1), g, {"north": glass, "south": None, "west": edge, "east": edge,
                                                   "up": lid, "down": lid}, shade=False),
        box("gauge_s", (6, 3, 15), (10, 13, 16), g, {"south": glass, "north": None, "west": edge, "east": edge,
                                                     "up": lid, "down": lid}, shade=False),
        box("gauge_w", (0, 3, 6), (1, 13, 10), g, {"west": glass, "east": None, "north": edge, "south": edge,
                                                   "up": lid, "down": lid}, shade=False),
        box("gauge_e", (15, 3, 6), (16, 13, 10), g, {"east": glass, "west": None, "north": edge, "south": edge,
                                                     "up": lid, "down": lid}, shade=False),
    ]
    tex = {"side": "fuel_depot_tank_side", "top": "fuel_depot_tank_top", "gauge": "fuel_depot_tank_gauge_%d" % level}
    return model(tex, els, "fuel_depot_tank_side")


def mission_display(item=False):
    """Two pixels thin against the block behind (south, for facing north). The item copy sits in the middle of the
    block so it turns about its own centre in the hand and in a frame."""
    z = 7 if item else 14
    fr, sc = "frame", "screen"
    strip = lambda u0, v0, u1, v1: (fr, (u0, v0, u1, v1))  # noqa: E731
    els = [
        box("back", (0, 0, z + 1), (16, 16, z + 2), fr, {"north": None}),
        box("bezel_top", (0, 15, z), (16, 16, z + 1), fr,
            {"north": strip(0, 0, 16, 1), "up": strip(0, 0, 16, 1), "down": strip(0, 1, 16, 2),
             "west": strip(0, 0, 1, 1), "east": strip(0, 0, 1, 1), "south": None}),
        box("bezel_bottom", (0, 0, z), (16, 1, z + 1), fr,
            {"north": strip(0, 15, 16, 16), "up": strip(0, 1, 16, 2), "down": strip(0, 15, 16, 16),
             "west": strip(0, 15, 1, 16), "east": strip(0, 15, 1, 16), "south": None}),
        box("bezel_west", (15, 1, z), (16, 15, z + 1), fr,
            {"north": strip(0, 1, 1, 15), "west": strip(1, 1, 2, 15), "east": strip(0, 1, 1, 15), "south": None,
             "up": None, "down": None}),
        box("bezel_east", (0, 1, z), (1, 15, z + 1), fr,
            {"north": strip(15, 1, 16, 15), "east": strip(14, 1, 15, 15), "west": strip(15, 1, 16, 15),
             "south": None, "up": None, "down": None}),
        box("screen", (1, 1, z + 0.5), (15, 15, z + 1), sc,
            {"north": (sc, (1, 1, 15, 15)), "south": None, "west": None, "east": None, "up": None, "down": None},
            shade=False),
    ]
    display = None
    if item:
        display = {
            "gui": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
            "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]},
            "thirdperson_righthand": {"rotation": [75, 180, 0], "translation": [0, 2.5, 1],
                                      "scale": [0.45, 0.45, 0.45]},
            "thirdperson_lefthand": {"rotation": [75, 180, 0], "translation": [0, 2.5, 1],
                                     "scale": [0.45, 0.45, 0.45]},
            "firstperson_righthand": {"rotation": [0, 200, 0], "translation": [0, 2, 0],
                                      "scale": [0.5, 0.5, 0.5]},
            "firstperson_lefthand": {"rotation": [0, 160, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
        }
    return model({"frame": "mission_display_frame", "screen": "mission_display"}, els, "mission_display_frame",
                 display)


# --- blockstates --------------------------------------------------------------------------------------------
FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def variants(pairs):
    out = {}
    for key, name, y in pairs:
        v = {"model": NS + "block/" + name}
        if y:
            v["y"] = y
        out[key] = v
    return {"variants": out}


def facing_lit(name):
    pairs = []
    for facing, y in FACINGS:
        pairs.append(("facing=%s,lit=false" % facing, name, y))
        pairs.append(("facing=%s,lit=true" % facing, name + "_on", y))
    return variants(pairs)


# --- what this script owns ----------------------------------------------------------------------------------
BLOCK_TEX = {
    "ground_station_side": gen_ground_station_side,
    "ground_station_top": gen_ground_station_top,
    "ground_station_console": lambda: console(False),
    "ground_station_console_on": lambda: console(True),
    "satellite_dish": dish_top,
    "satellite_dish_back": dish_back,
    "relay_uplink_side": lambda: relay_side("uplink", False),
    "relay_uplink_side_on": lambda: relay_side("uplink", True),
    "relay_receiver_side": lambda: relay_side("receiver", False),
    "relay_receiver_side_on": lambda: relay_side("receiver", True),
    "relay_base_top": gen_relay_base_top,
    "shipyard_fabricator_side": gen_fabricator_side,
    "shipyard_fabricator_front": lambda: fabricator_front(False),
    "shipyard_fabricator_front_on": lambda: fabricator_front(True),
    "shipyard_fabricator_top": lambda: fabricator_top(False),
    "shipyard_fabricator_top_on": lambda: fabricator_top(True),
    "shipyard_fabricator_arm": gen_fabricator_arm,
    "shipyard_fabricator_head": lambda: fabricator_head(False),
    "shipyard_fabricator_head_on": lambda: fabricator_head(True),
    "fuel_depot_tank_side": gen_tank_side,
    "fuel_depot_tank_top": gen_tank_top,
    "fuel_depot_tank_gauge_0": lambda: tank_gauge(0),
    "fuel_depot_tank_gauge_1": lambda: tank_gauge(1),
    "fuel_depot_tank_gauge_2": lambda: tank_gauge(2),
    "fuel_depot_tank_gauge_3": lambda: tank_gauge(3),
    "fuel_depot_tank_gauge_4": lambda: tank_gauge(4),
    "mission_display": gen_mission_display,
    "mission_display_frame": gen_mission_display_frame,
}
BLOCK_META = {
    "mission_display": lambda: {"animation": {"frametime": 6}},
}
ITEM_TEX = {
    "satellite_frame": gen_satellite_frame,
    "survey_satellite": gen_survey_satellite,
    "relay_satellite": gen_relay_satellite,
    "watch_satellite": gen_watch_satellite,
}
BLOCK_MODELS = {
    "ground_station": lambda: ground_station(False),
    "ground_station_on": lambda: ground_station(True),
    "relay_uplink": lambda: relay("uplink", False),
    "relay_uplink_on": lambda: relay("uplink", True),
    "relay_receiver": lambda: relay("receiver", False),
    "relay_receiver_on": lambda: relay("receiver", True),
    "shipyard_fabricator": lambda: fabricator(False),
    "shipyard_fabricator_on": lambda: fabricator(True),
    "fuel_depot_tank_0": lambda: tank(0),
    "fuel_depot_tank_1": lambda: tank(1),
    "fuel_depot_tank_2": lambda: tank(2),
    "fuel_depot_tank_3": lambda: tank(3),
    "fuel_depot_tank_4": lambda: tank(4),
    "mission_display": lambda: mission_display(False),
    "mission_display_item": lambda: mission_display(True),
}
BLOCKSTATES = {
    "ground_station": lambda: facing_lit("ground_station"),
    "relay_uplink": lambda: facing_lit("relay_uplink"),
    "relay_receiver": lambda: facing_lit("relay_receiver"),
    "shipyard_fabricator": lambda: facing_lit("shipyard_fabricator"),
    "fuel_depot_tank": lambda: variants([("level=%d" % n, "fuel_depot_tank_%d" % n, 0) for n in range(5)]),
    "mission_display": lambda: variants([("facing=" + f, "mission_display", y) for f, y in FACINGS]),
}
# block item -> the block model it shows
BLOCK_ITEMS = {
    "ground_station": "ground_station",
    "relay_uplink": "relay_uplink",
    "relay_receiver": "relay_receiver",
    "shipyard_fabricator": "shipyard_fabricator",
    "fuel_depot_tank": "fuel_depot_tank_0",
    "mission_display": "mission_display_item",
}


def png_bytes(img):
    buf = io.BytesIO()
    img.save(buf, format="PNG")
    return buf.getvalue()


def block_png_bytes(img, name):
    """The bytes of a block texture in the Neroland block style, as save_block writes them."""
    with tempfile.TemporaryDirectory() as tmp:
        path = os.path.join(tmp, name + ".png")
        save_block(img, path, "nerospace")
        with open(path, "rb") as fh:
            return fh.read()


def same_file(rel, have, data):
    """True when the file on disk is what would be written. A PNG is compared by its pixels and its style mark,
    because its bytes also depend on the zlib build."""
    if have is None or have == data:
        return have is not None
    if not rel.endswith(".png"):
        return False
    with Image.open(io.BytesIO(have)) as a, Image.open(io.BytesIO(data)) as b:
        return (is_finished(a) == is_finished(b) and a.size == b.size
                and a.convert("RGBA").tobytes() == b.convert("RGBA").tobytes())


def json_bytes(doc):
    return (json.dumps(doc, indent=2) + "\n").encode("utf-8")


def outputs():
    """Every file this script owns: path relative to the assets folder -> a function returning its bytes."""
    out = {}
    for name, make in BLOCK_TEX.items():
        out["textures/block/%s.png" % name] = lambda make=make, name=name: block_png_bytes(make(), name)
    for name, make in BLOCK_META.items():
        out["textures/block/%s.png.mcmeta" % name] = lambda make=make: json_bytes(make())
    for name, make in ITEM_TEX.items():
        out["textures/item/%s.png" % name] = lambda make=make: png_bytes(make())
        out["models/item/%s.json" % name] = lambda name=name: json_bytes(
            {"parent": "minecraft:item/generated", "textures": {"layer0": NS + "item/" + name}})
        out["items/%s.json" % name] = lambda name=name: json_bytes(
            {"model": {"type": "minecraft:model", "model": NS + "item/" + name}})
    for name, make in BLOCK_MODELS.items():
        out["models/block/%s.json" % name] = lambda make=make: json_bytes(make())
    for name, make in BLOCKSTATES.items():
        out["blockstates/%s.json" % name] = lambda make=make: json_bytes(make())
    for name, shown in BLOCK_ITEMS.items():
        ref = NS + "block/" + shown
        out["models/item/%s.json" % name] = lambda ref=ref: json_bytes({"parent": ref})
        out["items/%s.json" % name] = lambda ref=ref: json_bytes({"model": {"type": "minecraft:model", "model": ref}})
    return out


def validate():
    """The rules Minecraft 1.20 holds a model to, checked on what would be written."""
    problems = []
    for name, make in BLOCK_MODELS.items():
        doc = make()
        keys = set(doc["textures"])
        if "particle" not in keys:
            problems.append("%s: no particle texture" % name)
        for ref in doc["textures"].values():
            tex = ref.split(":", 1)[1]
            if tex.split("/", 1)[1] not in BLOCK_TEX:
                problems.append("%s: texture %s is not generated here" % (name, ref))
        for el in doc["elements"]:
            for v in el["from"] + el["to"]:
                if not -16 <= v <= 32:
                    problems.append("%s/%s: outside -16..32" % (name, el["name"]))
            if any(a > b for a, b in zip(el["from"], el["to"])):
                problems.append("%s/%s: from is past to" % (name, el["name"]))
            r = el.get("rotation")
            if r and (r["angle"] not in (-45, -22.5, 0, 22.5, 45) or r["axis"] not in "xyz"):
                problems.append("%s/%s: rotation %s" % (name, el["name"], r))
            if not el["faces"]:
                problems.append("%s/%s: no faces" % (name, el["name"]))
            for side, face in el["faces"].items():
                if face["texture"][1:] not in keys:
                    problems.append("%s/%s/%s: unknown texture key" % (name, el["name"], side))
                if any(not 0 <= v <= 16 for v in face["uv"]):
                    problems.append("%s/%s/%s: uv outside 0..16" % (name, el["name"], side))
    for name, make in BLOCKSTATES.items():
        for v in make()["variants"].values():
            if v["model"].split("/", 1)[1] not in BLOCK_MODELS:
                problems.append("blockstate %s: model %s is not generated here" % (name, v["model"]))
    return problems


# --- preview (review only; needs numpy) ---------------------------------------------------------------------
FACE_QUADS = {
    # side -> (origin, u end, v end) picked from (x0|x1, y0|y1, z0|z1), as the face is seen from outside
    "north": ((1, 1, 0), (0, 1, 0), (1, 0, 0)),
    "south": ((0, 1, 1), (1, 1, 1), (0, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 0)),
    "east": ((1, 1, 1), (1, 1, 0), (1, 0, 1)),
    "up": ((0, 1, 0), (1, 1, 0), (0, 1, 1)),
    "down": ((0, 0, 1), (1, 0, 1), (0, 0, 0)),
}
NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0),
           "down": (0, -1, 0)}


def _rot(p, axis, deg, origin=(0, 0, 0)):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    x, y, z = (p[i] - origin[i] for i in range(3))
    if axis == "x":
        y, z = y * c - z * s, y * s + z * c
    elif axis == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + origin[0], y + origin[1], z + origin[2])


def render_model(doc, images, yaw, size=288, scale=11.0, pitch=30.0, frame=0):
    """An orthographic picture of a model with a depth buffer: element rotations, uv, cutout and face shade."""
    import numpy as np
    col = np.zeros((size, size, 4), dtype=np.uint8)
    depth = np.full((size, size), -1e9)
    ys, xs = np.mgrid[0:size, 0:size]
    xs = xs + 0.5
    ys = ys + 0.5

    def view(p):
        q = _rot((p[0] - 8, p[1] - 8, p[2] - 8), "y", yaw)
        q = _rot(q, "x", pitch)
        return (size / 2 + q[0] * scale, size / 2 - q[1] * scale, q[2])

    for el in doc["elements"]:
        f, t = el["from"], el["to"]
        r = el.get("rotation")
        for side, face in el["faces"].items():
            pts = []
            for sel in FACE_QUADS[side]:
                p = tuple((f, t)[sel[i]][i] for i in range(3))
                if r:
                    p = _rot(p, r["axis"], r["angle"], r["origin"])
                pts.append(view(p))
            n = NORMALS[side]
            if r:
                n = _rot(n, r["axis"], r["angle"])
            vn = _rot(_rot(n, "y", yaw), "x", pitch)
            if vn[2] <= 1e-6:
                continue
            if el.get("shade", True):
                lit = n[0] * n[0] * 0.6 + n[2] * n[2] * 0.8 + n[1] * n[1] * (1.0 if n[1] > 0 else 0.5)
            else:
                lit = 1.0
            o, u, v = pts
            ux, uy, vx, vy = u[0] - o[0], u[1] - o[1], v[0] - o[0], v[1] - o[1]
            det = ux * vy - uy * vx
            if abs(det) < 1e-9:
                continue
            dx, dy = xs - o[0], ys - o[1]
            a = (dx * vy - dy * vx) / det
            b = (ux * dy - uy * dx) / det
            inside = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
            z = o[2] + a * (u[2] - o[2]) + b * (v[2] - o[2])
            img = images[doc["textures"][face["texture"][1:]]]
            fr = img.shape[0] // img.shape[1]
            tex = img[(frame % fr) * img.shape[1]:(frame % fr + 1) * img.shape[1]]
            u0, v0, u1, v1 = face["uv"]
            k = tex.shape[1] / 16.0
            tu = np.clip(((u0 + a * (u1 - u0)) * k).astype(int), 0, tex.shape[1] - 1)
            tv = np.clip(((v0 + b * (v1 - v0)) * k).astype(int), 0, tex.shape[0] - 1)
            texel = tex[tv, tu]
            hit = inside & (z > depth) & (texel[..., 3] > 0)
            shaded = texel.astype(float)
            shaded[..., :3] *= lit
            col[hit] = shaded[hit].astype(np.uint8)
            depth[hit] = z[hit]
    return Image.fromarray(col, "RGBA")


def preview(out_dir):
    import numpy as np
    from PIL import ImageDraw
    os.makedirs(out_dir, exist_ok=True)
    bg = (30, 32, 42, 255)
    tex_imgs = {}
    for name, make in BLOCK_TEX.items():
        tex_imgs[NS + "block/" + name] = make().convert("RGBA")
    arrays = {k: np.array(v) for k, v in tex_imgs.items()}

    # textures at 8x
    tiles = [("block/" + n, make().convert("RGBA")) for n, make in BLOCK_TEX.items()]
    tiles += [("item/" + n, make().convert("RGBA")) for n, make in ITEM_TEX.items()]
    cols, cell = 8, 150
    rows = (len(tiles) + cols - 1) // cols
    sheet_t = Image.new("RGBA", (cols * cell, rows * cell), bg)
    d = ImageDraw.Draw(sheet_t)
    for i, (label, img) in enumerate(tiles):
        img = img.crop((0, 0, 16, 16)).resize((128, 128), Image.NEAREST)
        x, y = (i % cols) * cell + 11, (i // cols) * cell + 4
        sheet_t.paste(img, (x, y), img)
        d.text((x, y + 130), label.replace("block/", "").replace("shipyard_", "")[:24], fill=(220, 226, 240, 255))
    sheet_t.save(os.path.join(out_dir, "textures.png"))

    # models from two angles (front right, back left)
    names = list(BLOCK_MODELS)
    cell = 288
    sheet_m = Image.new("RGBA", (4 * cell, ((len(names) + 1) // 2) * cell), bg)
    d = ImageDraw.Draw(sheet_m)
    for i, name in enumerate(names):
        doc = BLOCK_MODELS[name]()
        for j, yaw in enumerate((225.0, 45.0)):
            img = render_model(doc, arrays, yaw, size=cell)
            x, y = ((i % 2) * 2 + j) * cell, (i // 2) * cell
            sheet_m.paste(img, (x, y), img)
            d.text((x + 6, y + 4), "%s  %s" % (name, ("front", "back")[j]), fill=(220, 226, 240, 255))
    sheet_m.save(os.path.join(out_dir, "models.png"))

    sheet = Image.new("RGBA", (max(sheet_t.width, sheet_m.width), sheet_t.height + sheet_m.height), bg)
    sheet.paste(sheet_t, (0, 0))
    sheet.paste(sheet_m, (0, sheet_t.height))
    sheet.save(os.path.join(out_dir, "sheet.png"))
    print("gen_satellite_art: previews in %s (textures.png, models.png, sheet.png)" % out_dir)


# --- output -------------------------------------------------------------------------------------------------
def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--force", action="store_true", help="overwrite the assets this script owns")
    ap.add_argument("--check", action="store_true", help="write nothing; exit 1 if a file is missing or differs")
    ap.add_argument("--preview", metavar="DIR", help="render contact sheets into DIR (writes no asset)")
    ap.add_argument("--multiloader", "--common", action="store_true", help="accepted for genAssets; always on")
    args = ap.parse_args(argv)

    problems = validate()
    for p in problems:
        print("  invalid  %s" % p)
    if problems:
        return 1
    if args.preview:
        preview(args.preview)
        return 0

    drift = 0
    for rel, make in sorted(outputs().items()):
        path = os.path.join(ASSETS, *rel.split("/"))
        data = make()
        have = None
        if os.path.exists(path):
            with open(path, "rb") as f:
                have = f.read()
        if args.check:
            if not same_file(rel, have, data):
                drift += 1
                print("  %s  %s" % ("missing" if have is None else "differs", rel))
            continue
        if have is not None and not args.force:
            if not same_file(rel, have, data):
                print("  keep   %s (differs; --force to overwrite)" % rel)
            continue
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "wb") as f:
            f.write(data)
        print("  wrote  %s" % rel)
    if args.check:
        print("gen_satellite_art: %d file(s) checked, %d out of date" % (len(outputs()), drift))
        return 1 if drift else 0
    return 0


if __name__ == "__main__":
    sys.exit(main())
