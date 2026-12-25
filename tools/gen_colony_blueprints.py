#!/usr/bin/env python3
"""Generate Nerospace's planetary colony buildings for NeroColonies (mod buildings).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies (1.0.0+) builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``.
Nerospace ships its planetary buildings there: for each of NeroColonies' six planetary colony types a
housing and a works chain (levels II and III, reached as upgrades of NeroColonies' own vanilla-built
level I), a farm (levels I to III) and a landmark, all built from that planet's own blocks. It also ships the
Terraforming Spire (a wonder in four phases) and the Spaceport (three levels any colony type may build), plus the
Spaceport's tending files under ``data/nerospace/nerocolonies/tending/`` (the colony keeps its Fuel Tanks stocked with
Rocket Fuel Canisters). Nerospace never depends on NeroColonies: these are data files, read only when NeroColonies is
installed.

The mod-building purity rule NeroColonies enforces: only ``nerospace:``, ``nerolandcore:`` and
``nerocolonies:`` blocks (plus air); only items of those namespaces as materials; at least one material;
never ``"stage": "founding"``; ``upgrade_to`` only inside ``nerospace``. ``check()`` below applies it and
the structural checks (sizes, floor, a south entrance, a walkable way to every colony block, light, the
level-II colony blocks standing on the same plot cell in level III, display names in ``en_us``).

Coordinates: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where
the entrance is. Layer 0 is the floor. Standard library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "common", "src", "main", "resources", "data", "nerospace", "nerocolonies",
                       "blueprints")
LANG = os.path.join(ROOT, "common", "src", "main", "resources", "assets", "nerospace", "lang", "en_us.json")
TENDING_DIR = os.path.join(ROOT, "common", "src", "main", "resources", "data", "nerospace", "nerocolonies",
                           "tending")
BLOCKSTATES = os.path.join(ROOT, "common", "src", "main", "resources", "assets", "nerospace", "blockstates")
ITEMS = os.path.join(ROOT, "common", "src", "main", "resources", "assets", "nerospace", "items")

AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
HOUSING_LAYERS = 12            # NeroColonies housing blocks must sit below this layer
CLEAR_UP_TO = 5                # unset cells up to this layer are air (clears the level below on upgrade)


def ns(s):
    return "nerospace:" + s


def core(s):
    return "nerolandcore:" + s


def nc(s):
    return "nerocolonies:" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


# --------------------------------------------------------------------------- palettes
# Every block is a registered Nerospace (or Neroland Core / NeroColonies) block with a block item, safe in
# a building: no fluids, no block entities, no hazards, nothing that moves, spreads or turns into another
# block. Lunar Basalt is placed as placed=false (it only sinters when placed=true) and Red Regolith as
# placed=true (placed regolith never drifts). Basalt Column is placed by the colony, never by a player, so
# it never grows.

# Lights hold one fixed level in every state: no random tick, no clock, weather or neighbour rule. Nyxara's
# Void Crystal (10), Cindara's Magma Glass (7) and Greenxertz's Glowcap Block (10) are native; Luna, Mars and
# Glacira have no steady light of their own (Aurora Stone follows the clock), so they use Neroland Core's
# Void Crystal Block (6).
STEADY = core("void_crystal_block")
POD = nc("habitat_pod")
FARM_STATION = nc("farm_station")
HYDRO_STATION = nc("hydroponics_station")
REFINERY = nc("refinery_station")
FABRICATOR = nc("fabricator_station")
TRAY = ns("hydroponics_tray")

PLANETS = {
    "lunar_outpost": dict(
        ground=ns("lunar_basalt[placed=false]"), floor=ns("polished_lunar_basalt"), wall=ns("anorthosite"),
        trim=ns("polished_lunar_basalt"), glass=ns("crater_glass"), window=ns("hull_window"), light=STEADY,
        metal=ns("hull_plating"), accent=core("starsteel_block"), path=ns("regolith")),
    "martian_settlement": dict(
        ground=ns("red_regolith[placed=true]"), floor=ns("martian_sandstone"), wall=ns("martian_sandstone"),
        bands=[ns("martian_sandstone_strata_%d[axis=x]" % i) for i in (1, 2, 3, 4)],
        pillar=ns("basalt_column[segment=0]"), window=ns("hull_window"), light=STEADY,
        metal=ns("nerosteel_block"), accent=core("nero_alloy_block")),
    "cryo_station": dict(
        ground=ns("permafrost"), floor=ns("permafrost"), wall=ns("permafrost"), rib=ns("packed_cryo_ice"),
        glow=ns("aurora_stone"), metal=ns("glacite_block"), window=ns("hull_window"), light=STEADY,
        accent=core("plasma_glass_block")),
    "ember_forge": dict(
        ground=ns("ashstone"), floor=ns("basalt_spire"), wall=ns("ashstone"), pillar=ns("basalt_spire"),
        window=ns("magma_glass"), light=ns("magma_glass"), metal=ns("cindrite_block"),
        accent=ns("nerosteel_block")),
    "canopy_commune": dict(
        ground=ns("xertz_soil"), post=ns("bio_bark_log[axis=y]"), beam_x=ns("bio_bark_log[axis=x]"),
        beam_z=ns("bio_bark_log[axis=z]"), deck=ns("stripped_bio_bark_log[axis=x]"),
        wall=ns("stripped_bio_bark_log[axis=y]"), light=ns("glowcap_block"), window=ns("hull_window"),
        truss=ns("truss[axis=y]"), metal=ns("nerosteel_block"), accent=core("void_crystal_block")),
    "twilight_enclave": dict(
        ground=ns("nyx_stone"), floor=ns("dawnband_stone"), wall=ns("dawnband_stone"), plinth=ns("nyx_stone"),
        window=ns("sunglass_crystal"), crown=ns("twilight_crystal"), prism=ns("nyx_prism"), light=ns("void_crystal"),
        metal=ns("nerosium_block"), accent=core("void_crystal_block")),
}


# --------------------------------------------------------------------------- voxel grid

class B:
    """A voxel grid of a fixed footprint. Unset cells at or below CLEAR_UP_TO are air, above are holes."""

    def __init__(self, n, ground, depth=None):
        self.w = n
        self.d = depth or n
        self.c = {}
        for x in range(self.w):
            for z in range(self.d):
                self.c[(x, 0, z)] = ground

    def inside(self, x, z):
        return 0 <= x < self.w and 0 <= z < self.d

    def set(self, x, y, z, s):
        if not self.inside(x, z) or y < 0:
            raise SystemExit("cell (%d,%d,%d) outside %dx%d" % (x, y, z, self.w, self.d))
        if y == 0 and s == AIR:
            return              # the floor is never cleared
        self.c[(x, y, z)] = s

    def get(self, x, y, z):
        return self.c.get((x, y, z))

    def fill(self, x0, y0, z0, x1, y1, z1, s):
        for x in rng(x0, x1):
            for y in rng(y0, y1):
                for z in rng(z0, z1):
                    self.set(x, y, z, s)

    def clear(self, x0, y0, z0, x1, y1, z1):
        self.fill(x0, y0, z0, x1, y1, z1, AIR)

    def walls(self, x0, z0, x1, z1, y0, y1, s):
        for y in rng(y0, y1):
            for x in rng(x0, x1):
                self.set(x, y, z0, s)
                self.set(x, y, z1, s)
            for z in rng(z0, z1):
                self.set(x0, y, z, s)
                self.set(x1, y, z, s)

    def column(self, x, z, y0, y1, s):
        for y in rng(y0, y1):
            self.set(x, y, z, s)

    def disc(self, cx, cz, r, y, s, only_set=False):
        R = r + 0.4          # not .5: a cell exactly on the radius would leave a one-block nub and a notch
        n = int(math.ceil(R))
        for dx in range(-n, n + 1):
            for dz in range(-n, n + 1):
                if math.hypot(dx, dz) <= R and self.inside(cx + dx, cz + dz):
                    if only_set and (cx + dx, y, cz + dz) in self.c:
                        continue
                    self.set(cx + dx, y, cz + dz, s)

    def cylinder(self, cx, cz, r, y0, y1, s, inner=AIR, rib=None, ribs=8):
        R = r + 0.4          # not .5: a cell exactly on the radius would leave a one-block nub and a notch
        n = int(math.ceil(R))
        for dx in range(-n, n + 1):
            for dz in range(-n, n + 1):
                d = math.hypot(dx, dz)
                if d > R or not self.inside(cx + dx, cz + dz):
                    continue
                if edge2(dx, dz, R):
                    st = rib if (rib and is_rib(dx, dz, ribs)) else s
                elif inner is not None:
                    st = inner
                else:
                    continue
                for y in rng(y0, y1):
                    self.set(cx + dx, y, cz + dz, st)

    def dome(self, cx, cy, cz, r, s, inner=AIR, rib=None, ribs=8, cap=None):
        """Upper hemisphere shell on (cx, cy, cz); ``cap`` replaces the top cell (an oculus)."""
        R = r + 0.4          # not .5: a cell exactly on the radius would leave a one-block nub and a notch
        n = int(math.ceil(R))
        top = None
        for dx in range(-n, n + 1):
            for dz in range(-n, n + 1):
                for dy in range(0, n + 1):
                    d = math.sqrt(dx * dx + dy * dy + dz * dz)
                    if d > R or not self.inside(cx + dx, cz + dz):
                        continue
                    if edge3(dx, dy, dz, R):
                        st = rib if (rib and is_rib(dx, dz, ribs)) else s
                        if dx == 0 and dz == 0:
                            top = cy + dy
                    elif inner is not None:
                        st = inner
                    else:
                        continue
                    self.set(cx + dx, cy + dy, cz + dz, st)
        if cap and top is not None:
            self.set(cx, top, cz, cap)
        return top

    def vault_z(self, cx, r, y0, z0, z1, s, rib=None, rib_every=0, key=None, inner=AIR):
        """Barrel vault along z: a half-cylinder cross-section of radius r on (cx, y0)."""
        R = r + 0.4          # not .5: a cell exactly on the radius would leave a one-block nub and a notch
        n = int(math.ceil(R))
        for z in rng(z0, z1):
            ribbed = rib and rib_every and (z - z0) % rib_every == 0
            for dx in range(-n, n + 1):
                for dy in range(0, n + 1):
                    d = math.hypot(dx, dy)
                    if d > R or not self.inside(cx + dx, z):
                        continue
                    if edge2(dx, dy, R, floor_open=True):
                        st = rib if ribbed else s
                        if key and dx == 0:
                            st = key
                    elif inner is not None:
                        st = inner
                    else:
                        continue
                    self.set(cx + dx, y0 + dy, z, st)

    def vault_top(self, r):
        return int(math.floor(r + 0.4))

    def hang(self, x, y, z, s, reach=12):
        """A ceiling light: the first air cell under the ceiling above (x, y, z), so it never floats."""
        for top in range(y + 1, y + reach + 1):
            here = self.get(x, top, z)
            if here is not None and here != AIR:
                self.set(x, top - 1, z, s)
                return
        self.set(x, y, z, s)

    def opening(self, x0, x1, z0, z1, y0=1, h=2):
        self.clear(x0, y0, z0, x1, y0 + h - 1, z1)


def edge2(a, b, R, floor_open=False):
    """A cell of a disc of radius R is shell when one of its four neighbours lies outside the disc, so the
    ring is closed to anything walking through it (no diagonal gaps). With floor_open, b - 1 below the base
    counts as inside (the vault's cross-section stands on the floor)."""
    for (da, db) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        na, nb = a + da, b + db
        if floor_open and nb < 0:
            continue
        if math.hypot(na, nb) > R:
            return True
    return False


def edge3(dx, dy, dz, R):
    for (a, b, c) in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, 0, 1), (0, 0, -1)):
        if math.sqrt((dx + a) ** 2 + (dy + b) ** 2 + (dz + c) ** 2) > R:
            return True
    return False


def is_rib(dx, dz, ribs):
    if dx == 0 and dz == 0:
        return False
    a = math.atan2(dz, dx)
    step = 2 * math.pi / ribs
    k = round(a / step)
    return abs(a - k * step) < 0.5 / max(1.0, math.hypot(dx, dz)) + 0.02


# --------------------------------------------------------------------------- fit-out
# Colony blocks are placed by south-relative offsets (dx from the centre column, dz rows in from the south
# edge). Level II and level III share the centre column and the south edge in their plot, so the same
# offset is the same plot cell in both: an upgrade never moves a station or a pod.

def at(b, dx, dz):
    return (b.w // 2 + dx, b.d - 1 - dz)


def put(b, dx, y, dz, s):
    x, z = at(b, dx, dz)
    b.set(x, y, z, s)


HOUSING_PODS = {2: [(-2, 4), (2, 4), (-2, 6)], 3: [(-2, 4), (2, 4), (-2, 6), (2, 6), (-2, 8)]}
CANOPY_PODS = {2: [(-2, 6), (2, 6), (-2, 7)], 3: [(-2, 6), (2, 6), (-2, 7), (2, 7), (-3, 8)]}

WORKS_STATIONS = {
    # the type's first job (no research) on level II, its researched job added on level III
    "lunar_outpost": (REFINERY, FABRICATOR),
    "martian_settlement": (HYDRO_STATION, REFINERY),
    "cryo_station": (REFINERY, FABRICATOR),
    "ember_forge": (REFINERY, FABRICATOR),
    "canopy_commune": (FARM_STATION, HYDRO_STATION),
    "twilight_enclave": (REFINERY, FABRICATOR),
}


def fit_housing(b, tier, y=1, pods=None):
    for (dx, dz) in (pods or HOUSING_PODS)[tier]:
        put(b, dx, y, dz, POD)


def fit_works(b, planet, tier, y=1):
    first, second = WORKS_STATIONS[planet]
    put(b, -2, y, 4, first)
    if tier >= 3:
        put(b, 2, y, 4, second)


# --------------------------------------------------------------------------- planet shells
# Each returns nothing; it builds the envelope of an n x n building whose entrance is the centre of the
# south side, with the interior clear (air) at least two blocks high.

def lunar_shell(b, tier, kind, M):
    n = b.w
    c = n // 2
    wall_h = 2 if tier == 2 else 3
    r = c - 0.5
    b.disc(c, c, r, 0, M["floor"])
    b.cylinder(c, c, r, 1, wall_h, M["wall"], rib=M["trim"], ribs=8)
    for (dx, dz) in ((0, -1), (1, 0), (-1, 0), (1, -1), (-1, -1)):
        # windows between the ribs at eye height
        ang = math.atan2(dz, dx)
        x = c + int(round(math.cos(ang) * c))
        z = c + int(round(math.sin(ang) * c))
        if b.get(x, 2, z) == M["wall"]:
            b.set(x, 2, z, M["window"])
    top = b.dome(c, wall_h, c, r, M["wall"], rib=M["trim"], ribs=8, cap=M["glass"])
    # glass ring around the oculus
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        if b.get(c + dx, top - 1, c + dz) not in (None, AIR):
            b.set(c + dx, top - 1, c + dz, M["glass"])
    # airlock: a hull-plated porch on the south side
    z1 = n - 1
    half = 1
    for z in range(c + int(r) - 1, z1 + 1):
        b.set(c - half - 1, 1, z, M["metal"])
        b.set(c + half + 1, 1, z, M["metal"])
        b.set(c - half - 1, 2, z, M["metal"])
        b.set(c + half + 1, 2, z, M["metal"])
        for x in rng(c - half - 1, c + half + 1):
            b.set(x, 3, z, M["metal"])
    b.opening(c - half, c + half, c, z1, 1, 2)
    b.set(c, 3, z1, M["light"])
    # lights inside under the dome
    b.hang(c, top - 1, c, M["light"])
    if tier == 3:
        b.hang(c - 3, wall_h + 1, c, M["light"])
        b.hang(c + 3, wall_h + 1, c, M["light"])
        # an antenna mast on the dome
        b.column(c, c, top + 1, top + 3, ns("truss[axis=y]"))
        b.set(c, top + 4, c, M["accent"])
    if kind == "works":
        # a sinter flue at the back and two regolith hoppers in the corners
        b.column(c, 1, 1, top + 2 if tier == 3 else top, M["trim"])
        for x in (0, n - 1):
            b.column(x, 0, 1, 2 + tier, M["metal"])
            b.set(x, 3 + tier, 0, M["accent"])
    return wall_h


def martian_shell(b, tier, kind, M):
    n = b.w
    c = n // 2
    wall_h = 4 if tier == 2 else 5
    x0, x1, z0, z1 = 1, n - 2, 1, n - 1
    b.fill(x0, 0, z0, x1, 0, z1, M["floor"])
    b.walls(x0, z0, x1, z1, 1, wall_h, M["wall"])
    for i, y in enumerate(range(2, wall_h + 1, 2)):
        band = M["bands"][i % len(M["bands"])]
        for x in rng(x0, x1):
            b.set(x, y, z0, band)
            b.set(x, y, z1, band)
    # buttresses: stepped piers on the east and west walls
    for z in range(z0 + 1, z1, 3):
        for x, out in ((x0, x0 - 1), (x1, x1 + 1)):
            b.column(out, z, 1, wall_h - 1, M["wall"])
        if z + 1 < z1:
            b.set(x0, 2, z + 1, M["window"])
            b.set(x1, 2, z + 1, M["window"])
    # corner pillars of basalt columns, a little proud of the roof
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        b.column(x, z, 1, wall_h + 2, M["pillar"])
    # roof and parapet
    b.fill(x0, wall_h + 1, z0, x1, wall_h + 1, z1, M["wall"])
    for x in rng(x0, x1):
        if (x - x0) % 2 == 0:
            b.set(x, wall_h + 2, z0, M["bands"][0])
            b.set(x, wall_h + 2, z1, M["bands"][0])
    for z in rng(z0, z1):
        if (z - z0) % 2 == 0:
            b.set(x0, wall_h + 2, z, M["bands"][0])
            b.set(x1, wall_h + 2, z, M["bands"][0])
    if tier == 3:
        # a raised clerestory over the middle of the hall
        b.walls(c - 2, z0 + 2, c + 2, z1 - 2, wall_h + 1, wall_h + 3, M["wall"])
        b.clear(c - 1, wall_h + 1, z0 + 3, c + 1, wall_h + 3, z1 - 3)
        for z in range(z0 + 3, z1 - 2, 2):
            b.set(c - 2, wall_h + 2, z, M["window"])
            b.set(c + 2, wall_h + 2, z, M["window"])
        b.fill(c - 2, wall_h + 4, z0 + 2, c + 2, wall_h + 4, z1 - 2, M["wall"])
        b.hang(c, wall_h + 3, c, M["light"])
    # the door: a deep arch in the south wall
    b.opening(c - 1, c + 1, z1, z1, 1, 3 if tier == 3 else 2)
    b.set(c - 2, 1, z1, M["pillar"])
    b.set(c + 2, 1, z1, M["pillar"])
    b.hang(c, wall_h, c, M["light"])
    b.hang(c, wall_h, z0 + 2, M["light"])
    b.hang(c, wall_h, z1 - 2, M["light"])
    if kind == "works":
        # water towers: hull-window tanks on nerosteel legs at the back corners
        for x in (0, n - 1):
            b.column(x, 0, 1, 2, M["metal"])
            b.column(x, 0, 3, 3 + tier, M["window"])
            b.set(x, 4 + tier, 0, M["metal"])
    return wall_h


def cryo_shell(b, tier, kind, M):
    n = b.w
    c = n // 2
    r = c - 0.5
    z0, z1 = 0, n - 1
    b.fill(0, 0, 0, n - 1, 0, n - 1, M["floor"])
    b.vault_z(c, r, 0, z0, z1, M["wall"], rib=M["rib"], rib_every=3, key=M["glow"])
    top = b.vault_top(r)
    # end walls: the north gable in glacite and windows, the south one in permafrost with the door
    for dx in range(-c, c + 1):
        for dy in range(1, top + 1):
            if math.hypot(dx, dy) <= r - 0.5:
                b.set(c + dx, dy, z0, M["metal"] if (dx + dy) % 3 else M["window"])
                b.set(c + dx, dy, z1, M["wall"])
    b.opening(c - 1, c + 1, z1, z1, 1, 3 if tier == 3 else 2)
    b.set(c, 3 if tier == 2 else 4, z1, M["glow"])
    # lights along the keystone
    for z in range(2, n - 1, 4):
        b.hang(c, top - 1, z, M["light"])
    if tier == 3:
        # an aurora lantern turret at the north end
        b.column(c, 1, top + 1, top + 3, M["metal"])
        b.set(c, top + 4, 1, M["glow"])
    if kind == "works":
        # methane stacks on the vault's shoulders
        for x in (c - 3, c + 3):
            h = int(math.sqrt(max(0.0, r * r - 9))) + 1
            b.column(x, 2, h, h + 1 + tier, M["metal"])
            b.set(x, h + 2 + tier, 2, M["accent"])
    return top


def ember_shell(b, tier, kind, M):
    n = b.w
    c = n // 2
    wall_h = 4 if tier == 2 else 5
    x0, x1, z0, z1 = 1, n - 2, 1, n - 1
    b.fill(x0, 0, z0, x1, 0, z1, M["floor"])
    b.walls(x0, z0, x1, z1, 1, wall_h, M["wall"])
    # piers of basalt spire, magma glass between them
    for z in range(z0, z1 + 1, 3):
        b.column(x0, z, 1, wall_h, M["pillar"])
        b.column(x1, z, 1, wall_h, M["pillar"])
        if z + 1 < z1:
            b.set(x0, 2, z + 1, M["window"])
            b.set(x1, 2, z + 1, M["window"])
    for x in (x0, x1):
        b.column(x, z1, 1, wall_h, M["pillar"])
    # a cindrite band and a stepped roof
    for x in rng(x0, x1):
        b.set(x, wall_h, z0, M["metal"])
        b.set(x, wall_h, z1, M["metal"])
    b.fill(x0, wall_h + 1, z0, x1, wall_h + 1, z1, M["wall"])
    b.fill(x0 + 2, wall_h + 2, z0 + 1, x1 - 2, wall_h + 2, z1 - 1, M["pillar"])
    # chimneys
    stacks = [(x0 + 1, z0 + 1), (x1 - 1, z0 + 1)]
    if tier == 3:
        stacks += [(x0 + 1, z1 - 1), (x1 - 1, z1 - 1)]
    top = wall_h + 4 + tier * (2 if kind == "works" else 1)
    for (x, z) in stacks:
        b.column(x, z, wall_h + 1, top, M["pillar"])
        b.set(x, top + 1, z, M["window"])
    if tier == 3:
        # the great flue over the hearth: 3 x 3, hollow, glowing at the top
        for x in rng(c - 1, c + 1):
            for z in rng(z0 + 1, z0 + 3):
                b.column(x, z, wall_h + 2, top + 2, M["pillar"])
        b.set(c, top + 3, z0 + 2, M["window"])
    # hearths: magma glass in the floor, set into the walls' feet
    b.opening(c - 1, c + 1, z1, z1, 1, 3 if tier == 3 else 2)
    b.set(c - 2, 3, z1, M["metal"])
    b.set(c + 2, 3, z1, M["metal"])
    b.hang(c, wall_h, c, M["light"])
    b.hang(c, wall_h, z0 + 1, M["light"])
    if kind == "works":
        # open vats either side of the door
        for x in (0, n - 1):
            b.column(x, z1 - 1, 1, 1 + tier, M["metal"])
            b.set(x, 2 + tier, z1 - 1, M["window"])
    return wall_h


def canopy_shell(b, tier, kind, M):
    """Raised bark platform: a deck on bark posts, a hut on the deck, steps up from the south."""
    n = b.w
    c = n // 2
    deck_y = 4
    x0, x1 = 1, n - 2
    z0, z1 = 1, n - 5           # the deck; the last rows are the steps
    # posts and beams
    posts = [(x, z) for x in (x0, c - 3 if n > 11 else None, c + 3 if n > 11 else None, x1) if x is not None
             for z in (z0, (z0 + z1) // 2, z1)]
    for (x, z) in posts:
        b.column(x, z, 1, deck_y - 1, M["post"])
    b.fill(x0, deck_y, z0, x1, deck_y, z1, M["deck"])
    for x in rng(x0, x1):
        b.set(x, deck_y, z0, M["beam_x"])
        b.set(x, deck_y, z1, M["beam_x"])
    for z in rng(z0, z1):
        b.set(x0, deck_y, z, M["beam_z"])
        b.set(x1, deck_y, z, M["beam_z"])
    # glowcaps under the deck light the ground floor
    for x in (c - 2, c + 2):
        b.set(x, deck_y - 1, (z0 + z1) // 2, M["light"])
    # steps: three wide, one block up per row, from the south edge onto the deck's front beam
    for i, z in enumerate(range(n - 2, z1, -1)):
        for x in rng(c - 1, c + 1):
            b.column(x, z, 1, i + 1, M["post"] if x != c else M["beam_z"])
            b.clear(x, i + 2, z, x, i + 4, z)
    for x in rng(c - 1, c + 1):
        b.set(x, deck_y, z1, M["deck"])
    # the hut
    hx0, hx1 = x0 + 1, x1 - 1
    hz0, hz1 = z0, z1 - 1
    hut_h = 3 if tier == 2 else 4
    b.walls(hx0, hz0, hx1, hz1, deck_y + 1, deck_y + hut_h, M["wall"])
    for (x, z) in ((hx0, hz0), (hx1, hz0), (hx0, hz1), (hx1, hz1)):
        b.column(x, z, deck_y + 1, deck_y + hut_h, M["post"])
    for x in range(hx0 + 2, hx1 - 1, 3):
        b.set(x, deck_y + 2, hz0, M["window"])
    for z in range(hz0 + 2, hz1, 3):
        b.set(hx0, deck_y + 2, z, M["window"])
        b.set(hx1, deck_y + 2, z, M["window"])
    b.opening(c, c, hz1, hz1, deck_y + 1, 2)
    if tier == 3:
        b.opening(c - 1, c + 1, hz1, hz1, deck_y + 1, 2)
    # a stepped bark roof, ridge along x
    ry = deck_y + hut_h + 1
    zz0, zz1 = hz0 - 1, hz1 + 1
    step = 0
    while zz0 + step <= zz1 - step:
        for x in rng(hx0 - 1, hx1 + 1):
            b.set(x, ry + step, zz0 + step, M["beam_x"])
            b.set(x, ry + step, zz1 - step, M["beam_x"])
        if zz0 + step + 1 > zz1 - step - 1:
            break
        if step == 0:
            b.fill(hx0, ry, zz0 + 1, hx1, ry, zz1 - 1, M["deck"])
        step += 1
    for z in rng(hz0 + 1, hz1 - 1):
        if (z - hz0) % 3 == 1:
            b.hang(c, deck_y + 1, z, M["light"])
    if tier == 3:
        # canopy masts: two lookout posts with glowcap lanterns
        for x in (x0, x1):
            b.column(x, z0, deck_y + 1, ry + 3, M["post"])
            b.set(x, ry + 4, z0, M["light"])
    if kind == "works":
        # sap taps: bark troughs on the ground by the posts
        for x in (x0 + 1, x1 - 1):
            b.set(x, 1, z1, M["metal"])
            if tier == 3:
                b.set(x, 2, z1, M["light"])
    return deck_y


def twilight_shell(b, tier, kind, M):
    n = b.w
    c = n // 2
    r = c - 0.5
    h = 6 if tier == 2 else 8
    b.disc(c, c, r, 0, M["floor"])
    b.cylinder(c, c, r, 1, h, M["wall"], rib=M["plinth"], ribs=8)
    # window bands between the ribs
    for y in (2, 3) if tier == 2 else (2, 3, 6):
        for x in range(n):
            for z in range(n):
                if b.get(x, y, z) == M["wall"] and (x + z) % 2 == 0:
                    b.set(x, y, z, M["window"])
    b.disc(c, c, r, h + 1, M["wall"])
    b.disc(c, c, r - 1, h + 1, M["window"])
    # the crown: crystal spikes round the roof
    R = r
    for k in range(8):
        a = k * math.pi / 4
        x = c + int(round(math.cos(a) * (R - 0.5)))
        z = c + int(round(math.sin(a) * (R - 0.5)))
        b.column(x, z, h + 2, h + 2 + (1 if k % 2 else 2) + (1 if tier == 3 else 0), M["crown"])
    if tier == 3:
        # an observation dome of sunglass crystal
        b.dome(c, h + 2, c, 2.5, M["window"], inner=AIR, cap=M["crown"])
    b.opening(c - 1, c + 1, c + int(r) - 1, n - 1, 1, 3 if tier == 3 else 2)
    y = 3 if tier == 2 else 4
    for z in range(n - 1, c, -1):
        if b.get(c, y, z) not in (None, AIR):
            b.set(c, y, z, M["crown"])      # a crystal keystone over the door
            break
    b.hang(c, h, c, M["light"])
    b.hang(c - 3, h, c, M["light"])
    b.hang(c + 3, h, c, M["light"])
    if kind == "works":
        # lens racks: void crystal pylons on the back corners
        for x in (0, n - 1):
            b.column(x, 0, 1, 2 + tier, M["accent"])
            b.set(x, 3 + tier, 0, M["crown"])
    return h


SHELLS = {
    "lunar_outpost": lunar_shell, "martian_settlement": martian_shell, "cryo_station": cryo_shell,
    "ember_forge": ember_shell, "canopy_commune": canopy_shell, "twilight_enclave": twilight_shell,
}


def chain_building(planet, kind, tier):
    M = PLANETS[planet]
    n = 11 if tier == 2 else 15
    b = B(n, M["ground"])
    SHELLS[planet](b, tier, kind, M)
    canopy = planet == "canopy_commune"
    if kind == "housing":
        fit_housing(b, tier, y=5 if canopy else 1, pods=CANOPY_PODS if canopy else None)
    else:
        fit_works(b, planet, tier, y=1)
    return b


# --------------------------------------------------------------------------- farms

FARM_SIZES = {1: 9, 2: 13, 3: 17}


def farm(planet, tier):
    """A hydroponic farm: tray beds under glazing, a farm station by the gate, a planet-styled frame."""
    M = PLANETS[planet]
    n = FARM_SIZES[tier]
    c = n // 2
    b = B(n, M["ground"])
    edge = M.get("wall") if planet != "canopy_commune" else M["post"]
    frame = M.get("pillar") or M.get("trim") or M.get("rib") or M.get("post") or M["metal"]
    if planet == "twilight_enclave":
        frame = M["plinth"]
    floor = M.get("floor") or M["ground"]
    b.fill(1, 0, 1, n - 2, 0, n - 2, floor)
    # a low wall round the beds, a gate in the south side
    b.walls(0, 0, n - 1, n - 1, 1, 1, edge)
    b.opening(c - 1, c + 1, n - 1, n - 1, 1, 2)
    # frame posts every four, carrying the glazing at layer 3
    for x in range(0, n, 4):
        for z in range(0, n, 4):
            if z == n - 1 and abs(x - c) <= 1:
                continue
            b.column(x, z, 1, 3, frame)
            b.set(x, 4, z, M["light"])
    # tray beds in east-west rows, two deep, with an aisle down the middle
    rows = []
    z = 2
    while z + 1 <= n - 5:
        rows.append((z, z + 1))
        z += 3
    for (za, zb) in rows:
        for x in range(2, n - 2):
            if abs(x - c) <= 0:
                continue
            for zz in (za, zb):
                b.set(x, 0, zz, TRAY)
                b.set(x, 3, zz, M["window"])
    # the farm station by the gate, the hydroponics station on level III
    put(b, -2, 1, 2, FARM_STATION)
    if tier == 3:
        put(b, 2, 1, 2, HYDRO_STATION)
    # a planet signature on the back wall
    signature_tower(b, planet, M, tier)
    return b


def signature_tower(b, planet, M, tier):
    n = b.w
    c = n // 2
    h = 3 + tier * 2
    if planet == "lunar_outpost":
        b.dome(c, 1, 1, 1.5, M["glass"], inner=AIR)
        b.set(c, 1, 1, M["light"])
        b.column(c, 0, 1, h, M["trim"])
        b.set(c, h + 1, 0, M["accent"])
    elif planet == "martian_settlement":
        b.column(c, 0, 1, h, M["pillar"])
        b.column(c - 1, 0, 1, h - 2, M["wall"])
        b.column(c + 1, 0, 1, h - 2, M["wall"])
        b.column(c, 0, h + 1, h + 2, M["window"])
        b.set(c, h + 3, 0, M["metal"])
    elif planet == "cryo_station":
        b.column(c, 0, 1, h, M["rib"])
        b.set(c, h + 1, 0, M["glow"])
        b.column(c - 1, 0, 1, h - 2, M["metal"])
        b.column(c + 1, 0, 1, h - 2, M["metal"])
    elif planet == "ember_forge":
        b.column(c, 0, 1, h + 2, M["pillar"])
        b.set(c, h + 3, 0, M["window"])
        b.set(c - 1, 1, 0, M["metal"])
        b.set(c + 1, 1, 0, M["metal"])
    elif planet == "canopy_commune":
        b.column(c, 0, 1, h + 1, M["post"])
        for dx in (-1, 1):
            b.set(c + dx, h, 0, M["beam_x"])
        b.set(c, h + 2, 0, M["light"])
    else:
        b.column(c, 0, 1, h, M["wall"])
        b.column(c, 0, h + 1, h + 2, M["crown"])
        b.set(c - 1, 1, 0, M["plinth"])
        b.set(c + 1, 1, 0, M["plinth"])


# --------------------------------------------------------------------------- landmarks

def landmark_lunar(M):
    n = 21
    c = n // 2
    b = B(n, M["ground"])
    b.disc(c, c, 9.5, 0, M["floor"])
    b.cylinder(c, c, 9.5, 1, 3, M["wall"], rib=M["trim"], ribs=12)
    top = b.dome(c, 3, c, 9.5, M["wall"], rib=M["glass"], ribs=12, cap=M["glass"])
    # a ring gallery of hull windows round the drum
    for x in range(n):
        for z in range(n):
            if b.get(x, 2, z) == M["wall"]:
                b.set(x, 2, z, M["window"])
    # the Earthrise mast: a truss spire through the oculus
    b.column(c, c, 1, top + 8, ns("truss[axis=y]"))
    b.set(c, top + 9, c, M["accent"])
    b.set(c, top + 10, c, M["light"])
    for y in (4, 8, 12):
        b.set(c, y, c - 1, M["light"])
    b.opening(c - 1, c + 1, c + 7, n - 1, 1, 3)
    for z in range(c + 7, n):
        b.set(c - 2, 1, z, M["metal"])
        b.set(c + 2, 1, z, M["metal"])
        for x in rng(c - 2, c + 2):
            b.set(x, 4, z, M["metal"])
    b.set(c, 4, n - 1, M["light"])
    return b


def landmark_martian(M):
    n = 21
    c = n // 2
    b = B(n, M["ground"])
    # three stepped terraces, each banded with strata
    levels = [(1, 5), (4, 4), (7, 4)]
    y = 1
    for i, (inset, h) in enumerate(levels):
        x0, x1, z0, z1 = inset, n - 1 - inset, inset, n - 1 - inset
        b.fill(x0, y, z0, x1, y + h - 1, z1, M["wall"])
        if i == 0:
            b.clear(x0 + 1, y, z0 + 1, x1 - 1, y + h - 2, z1 - 1)
        for xx in rng(x0, x1):
            b.set(xx, y + h - 1, z0, M["bands"][i])
            b.set(xx, y + h - 1, z1, M["bands"][i])
        for zz in rng(z0, z1):
            b.set(x0, y + h - 1, zz, M["bands"][i])
            b.set(x1, y + h - 1, zz, M["bands"][i])
        for (xx, zz) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
            b.column(xx, zz, y, y + h + 1, M["pillar"])
            b.set(xx, y + h + 2, zz, M["light"])
        y += h
    # buttresses on every side of the base
    for k in range(2, n - 2, 4):
        for (xx, zz) in ((0, k), (n - 1, k), (k, 0)):
            b.column(xx, zz, 1, 3, M["wall"])
    # a central storm beacon
    b.column(c, c, y, y + 4, M["pillar"])
    b.set(c, y + 5, c, M["light"])
    b.set(c, y + 6, c, M["accent"])
    # the great door and lights in the base hall
    b.opening(c - 1, c + 1, n - 2, n - 1, 1, 3)
    for (xx, zz) in ((c - 4, c), (c + 4, c), (c, c - 4), (c, c + 4)):
        b.set(xx, 4, zz, M["light"])
    b.fill(c - 2, 1, 4, c + 2, 1, 4, M["window"])
    return b


def landmark_cryo(M):
    n = 21
    c = n // 2
    b = B(n, M["ground"])
    b.fill(0, 0, 0, n - 1, 0, n - 1, M["floor"])
    r = 8.5
    b.vault_z(c, r, 0, 1, n - 2, M["wall"], rib=M["rib"], rib_every=3, key=M["glow"])
    top = b.vault_top(r)
    for dx in range(-c, c + 1):
        for dy in range(1, top + 1):
            if math.hypot(dx, dy) <= r - 0.5:
                b.set(c + dx, dy, 1, M["window"] if (abs(dx) + dy) % 4 == 0 else M["metal"])
                b.set(c + dx, dy, n - 2, M["wall"])
    # glacite towers at the four corners
    for (x, z) in ((1, 0), (n - 2, 0), (1, n - 1), (n - 2, n - 1)):
        b.column(x, z, 1, top + 2, M["metal"])
        b.set(x, top + 3, z, M["glow"])
    # the aurora spire on the ridge
    b.column(c, c, top + 1, top + 7, M["rib"])
    b.column(c, c, top + 8, top + 9, M["glow"])
    b.set(c, top + 10, c, M["accent"])
    for z in range(3, n - 2, 4):
        b.hang(c, top - 1, z, M["light"])
    b.opening(c - 1, c + 1, n - 2, n - 1, 1, 3)
    return b


def landmark_ember(M):
    n = 21
    c = n // 2
    b = B(n, M["ground"])
    wall_h = 6
    x0, x1, z0, z1 = 2, n - 3, 2, n - 1
    b.fill(x0, 0, z0, x1, 0, z1, M["floor"])
    b.walls(x0, z0, x1, z1, 1, wall_h, M["wall"])
    for z in range(z0, z1 + 1, 3):
        b.column(x0, z, 1, wall_h + 1, M["pillar"])
        b.column(x1, z, 1, wall_h + 1, M["pillar"])
        if z + 1 < z1:
            b.set(x0, 3, z + 1, M["window"])
            b.set(x1, 3, z + 1, M["window"])
    for x in rng(x0, x1):
        b.set(x, wall_h, z0, M["metal"])
        b.set(x, wall_h, z1, M["metal"])
    b.fill(x0, wall_h + 1, z0, x1, wall_h + 1, z1, M["wall"])
    # the great chimney: 5 x 5, hollow, banded with magma glass, rising out of the middle
    for y in range(wall_h + 2, 28):
        for x in rng(c - 2, c + 2):
            for z in rng(c - 4, c):
                edge = x in (c - 2, c + 2) or z in (c - 4, c)
                if edge:
                    b.set(x, y, z, M["window"] if y % 5 == 0 else M["pillar"])
    for x in rng(c - 2, c + 2):
        for z in rng(c - 4, c):
            if x in (c - 2, c + 2) or z in (c - 4, c):
                b.set(x, 28, z, M["metal"])
    # four lesser stacks and buttress chimneys
    for (x, z) in ((0, 3), (n - 1, 3), (0, n - 4), (n - 1, n - 4)):
        b.column(x, z, 1, 14, M["pillar"])
        b.set(x, 15, z, M["window"])
        b.column(x + (1 if x == 0 else -1), z, 1, 4, M["wall"])
    # hearth lights and the door
    for (x, z) in ((c - 4, c), (c + 4, c), (c, c + 4), (c, z0 + 2)):
        b.hang(x, wall_h, z, M["light"])
    b.opening(c - 1, c + 1, z1, z1, 1, 4)
    b.set(c, 5, z1, M["metal"])
    return b


def landmark_canopy(M):
    n = 21
    c = n // 2
    b = B(n, M["ground"])
    # a living trunk: a 3 x 3 bark column, open at its foot for a walkway
    for x in rng(c - 1, c + 1):
        for z in rng(c - 1, c + 1):
            b.column(x, z, 1, 24, M["post"])
    b.clear(c - 1, 1, c - 1, c + 1, 2, c + 1)
    b.column(c, c, 1, 2, M["accent"])
    # three decks, each smaller and higher
    for (y, half) in ((5, 9), (11, 7), (17, 5)):
        for x in rng(c - half, c + half):
            for z in rng(c - half, c + half):
                if (x, y, z) not in b.c or b.c[(x, y, z)] == AIR:
                    b.set(x, y, z, M["deck"])
        for x in rng(c - half, c + half):
            b.set(x, y, c - half, M["beam_x"])
            b.set(x, y, c + half, M["beam_x"])
            if (x - c) % 3 == 0:
                b.set(x, y + 1, c - half, M["light"])
                b.set(x, y + 1, c + half, M["light"])
        for z in rng(c - half, c + half):
            b.set(c - half, y, z, M["beam_z"])
            b.set(c + half, y, z, M["beam_z"])
        # bark braces from the deck's corners down to the deck below
        for (x, z) in ((c - half, c - half), (c + half, c - half), (c - half, c + half), (c + half, c + half)):
            b.column(x, z, y - 4 if y > 5 else 1, y - 1, M["post"])
    # truss climbs from the ground to every deck on the south side
    b.column(c, c + 2, 1, 17, M["truss"])
    # the crown of glowcaps on top of the trunk
    b.disc(c, c, 2.5, 25, M["light"])
    b.disc(c, c, 1.5, 26, M["light"])
    b.set(c, 27, c, M["accent"])
    for (x, z) in ((c - 3, c), (c + 3, c)):
        b.set(x, 4, z, M["light"])
    return b


def landmark_twilight(M):
    n = 21
    c = n // 2
    b = B(n, M["ground"])
    b.disc(c, c, 9.5, 0, M["plinth"])
    b.disc(c, c, 8.5, 0, M["floor"])
    # an outer ring of crystal pylons
    for k in range(12):
        a = k * math.pi / 6
        x = c + int(round(math.cos(a) * 9))
        z = c + int(round(math.sin(a) * 9))
        if z >= n - 2 and abs(x - c) <= 2:
            continue
        b.column(x, z, 1, 3 + (k % 3), M["crown"])
    # the tower
    r = 5.5
    h = 20
    b.cylinder(c, c, r, 1, h, M["wall"], rib=M["plinth"], ribs=8)
    for y in range(2, h, 3):
        for x in range(n):
            for z in range(n):
                if b.get(x, y, z) == M["wall"]:
                    b.set(x, y, z, M["window"])
    b.disc(c, c, r, h + 1, M["wall"])
    top = b.dome(c, h + 1, c, 4.5, M["window"], inner=AIR, cap=M["crown"])
    for k in range(8):
        a = k * math.pi / 4
        x = c + int(round(math.cos(a) * 5))
        z = c + int(round(math.sin(a) * 5))
        b.column(x, z, h + 2, h + 4 + (k % 2), M["crown"])
    b.set(c, top + 1, c, M["prism"])
    for y in (4, 9, 14, 19):
        b.set(c, y, c - 4, M["light"])
        if y > 4:
            b.set(c, y, c + 4, M["light"])
    b.opening(c - 1, c + 1, c + 4, n - 1, 1, 3)
    for z in range(c + 5, n):
        b.set(c - 2, 1, z, M["plinth"])
        b.set(c + 2, 1, z, M["plinth"])
    return b


LANDMARKS = {
    "lunar_outpost": ("lunar_earthrise_dome", landmark_lunar, "Earthrise Dome"),
    "martian_settlement": ("martian_red_bastion", landmark_martian, "Red Bastion"),
    "cryo_station": ("cryo_aurora_vault", landmark_cryo, "Aurora Vault"),
    "ember_forge": ("ember_great_chimney", landmark_ember, "Great Chimney"),
    "canopy_commune": ("canopy_crown", landmark_canopy, "Canopy Crown"),
    "twilight_enclave": ("twilight_prism_crown", landmark_twilight, "Prism Crown"),
}


# --------------------------------------------------------------------------- the Terraforming Spire

# NeroColonies 1.0.0+ wonder: one building raised in four phases on one 19 x 19 plot, every phase the upgrade of
# the one before (data/nerospace/nerocolonies/wonders/terraforming_spire.json names them). Built from hull
# metal and Neroland Core alloys, not one planet's stone, so every planetary colony type can raise it. Each
# phase keeps everything the phase before it placed and adds to it, so the footprint never shrinks.
SPIRE = dict(
    ground=ns("hull_plating"), wall=ns("nerosteel_block"), rib=core("starsteel_block"),
    core=core("plasma_glass_block"), frame=core("nero_alloy_block"), window=ns("hull_window"),
    mast=ns("truss[axis=y]"), emitter=ns("void_crystal"), light=core("void_crystal_block"))
SPIRE_N = 19
SPIRE_CORE_TOP = {1: 6, 2: 15, 3: 24, 4: 33}
SPIRE_TYPES = list(PLANETS)
SPIRE_NAMES = {1: "Terraforming Spire, phase 1 of 4: Foundation Ring",
               2: "Terraforming Spire, phase 2 of 4: Core Column",
               3: "Terraforming Spire, phase 3 of 4: Emitter Gallery",
               4: "Terraforming Spire, phase 4 of 4: Crown"}


def spire_annulus(b, c, r_in, r_out, y, s):
    for x in range(b.w):
        for z in range(b.d):
            d = math.hypot(x - c, z - c)
            if r_in < d <= r_out:
                b.set(x, y, z, s)


def terraforming_spire(phase):
    M = SPIRE
    n = SPIRE_N
    c = n // 2
    b = B(n, M["ground"])
    # phase 1: the foundation ring, a roofed walkway round an open court, and the base of the core
    b.cylinder(c, c, 8.5, 1, 3, M["wall"], inner=None, rib=M["rib"], ribs=8)
    for x in range(n):
        for z in range(n):
            if b.get(x, 2, z) == M["wall"] and (x + z) % 3 == 0:
                b.set(x, 2, z, M["window"])
    spire_annulus(b, c, 3.9, 8.9, 4, M["wall"])
    top = SPIRE_CORE_TOP[phase]
    b.cylinder(c, c, 2.5, 1, top, M["core"], rib=M["rib"], ribs=4)
    b.disc(c, c, 2.5, top + 1, M["frame"])
    b.opening(c - 1, c + 1, c + 7, n - 1, 1, 2)       # the south gate through the ring
    b.opening(c, c, c + 2, c + 3, 1, 2)               # the door into the core
    for (x, z) in ((c - 1, n - 1), (c + 1, n - 1)):
        b.set(x, 3, z, M["rib"])                       # the gate's lintel
    if phase >= 2:
        # the core column: four buttresses from the ring roof up the core
        for (dx, dz) in ((4, 0), (-4, 0), (0, -4), (0, 4)):
            b.column(c + dx, c + dz, 5, min(top, 13), M["rib"])
            b.column(c + (dx // 4) * 3, c + (dz // 4) * 3, 5, min(top, 13), M["frame"])
    if phase >= 3:
        # the emitter gallery: a ring platform round the core, its rail and four emitters
        spire_annulus(b, c, 2.9, 5.9, 14, M["frame"])
        spire_annulus(b, c, 4.9, 5.9, 15, M["window"])
        for (dx, dz) in ((4, 4), (-4, 4), (4, -4), (-4, -4)):
            b.set(c + dx, 15, c + dz, M["emitter"])
        for (dx, dz) in ((3, 0), (-3, 0), (0, -3), (0, 3)):
            b.column(c + dx, c + dz, 15, 21, M["rib"])
    if phase >= 4:
        # the crown: a second, narrower gallery and the mast with its emitter head
        spire_annulus(b, c, 2.9, 4.4, 22, M["frame"])
        for (dx, dz) in ((3, 3), (-3, 3), (3, -3), (-3, -3)):
            b.set(c + dx, 23, c + dz, M["emitter"])
        b.column(c, c, top + 2, top + 4, M["mast"])
        b.set(c, top + 5, c, M["emitter"])
        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            b.set(c + dx, top + 5, c + dz, M["core"])
    return b


# --------------------------------------------------------------------------- the Spaceport

# The colony's end of rocket travel: a three-level chain on one plot, open to every colony type (the home world
# included), built from hull metal in the rocket palette (steel with a nerosium-red stripe, ice-cyan glacite
# on the control tower) so no colony needs another planet's stone.
#
# Every pad is a real Nerospace launch pad, laid in the floor layer (y = 0) and formed by geometry alone:
#   level I    a 3 x 3 crew pad (pad tier 2: tier-1 and tier-2 rockets)
#   level II   + a Fuel Tank on the crew pad's south edge, a 3 x 3 cargo bay with a Cargo Pad at its centre
#              and its own Fuel Tank, and a fuel depot (two more Fuel Tanks) under a roof
#   level III  the crew pad grows to 5 x 5 with a Launch Gantry on its north ring (the Heavy Launch Complex,
#              pad tier 4), a control tower, light masts and a blast wall
# The crew pad's plates carry no block entity and no owner. The cargo bay's centre is a Cargo Pad (2.11.0), placed
# without an owner: it registers itself ownerless, and since 2.11.0 an ownerless Cargo Pad on claimed ground can be
# claimed, changed or opened only by a player the claim lets act there (the colony's Owner, Chiefs and Allies), so a
# passer-by cannot take it. Its routes stay the claiming player's choice in the pad's screen; the colony never picks
# one. Its eight neighbours are plain plates, so the bay is a full 3 x 3 (pad tier 2, the cargo minimum).
#
# Cells are given in plot coordinates relative to the south edge: dx from the centre column, dz rows in from
# the south edge. Every level is centred on x and flush with the plot's south edge, as NeroColonies lays an
# upgrade chain out, so one (dx, dz) is one plot cell at every level and a block entity keeps its cell.
PORT = dict(
    ground=ns("hull_plating"), wall=ns("nerosteel_block"), window=ns("hull_window"), truss=ns("truss[axis=y]"),
    stripe=ns("nerosium_block"), cyan=ns("glacite_block"), frame=core("starsteel_block"),
    trim=core("nero_alloy_block"), light=STEADY, pad=ns("rocket_launch_pad"), tank=ns("fuel_tank"),
    refinery=ns("fuel_refinery"),
    gantry=ns("launch_gantry"), cargo=ns("cargo_pad"))
PORT_SIZE = {1: (11, 13), 2: (19, 15), 3: (21, 19)}     # level -> (width, depth)
PORT_SKY = 15                                          # pads and the gantry are clear (air) up to this layer
PORT_NAMES = {1: "Spaceport", 2: "Spaceport II", 3: "Spaceport III"}
# The block-entity blocks a Spaceport places: each keeps its cell and state on every later level.
PORT_REFINERY = (-6, 1, 8)                             # the plot cell (dx, y, dz) of level III's Fuel Refinery
PORT_KEEP = {ns("fuel_tank"), ns("launch_gantry"), ns("cargo_pad"), ns("fuel_refinery")}


def port_crew_pad(level):
    """The crew pad's cells: 3 x 3 on levels I and II, 5 x 5 (the Heavy Launch Complex) on level III."""
    if level < 3:
        return [(dx, dz) for dx in rng(-1, 1) for dz in rng(6, 8)]
    return [(dx, dz) for dx in rng(-2, 2) for dz in rng(6, 10)]


PORT_CARGO_BAY = [(dx, dz) for dx in rng(5, 7) for dz in rng(6, 8)]
PORT_GANTRY = (0, 11)                                  # on the 5 x 5's north ring
PORT_CARGO_PAD = (6, 7)                                # the cargo bay's centre, from level II on


def port_pads(level):
    """Every launch-pad cell of a level, in plot coordinates."""
    return port_crew_pad(level) + (PORT_CARGO_BAY if level >= 2 else [])


def spaceport(level):
    M = PORT
    w, d = PORT_SIZE[level]
    b = B(w, M["ground"], depth=d)

    def P(dx, y, dz, s):
        put(b, dx, y, dz, s)

    def post(dx, dz, h):
        for y in rng(1, h):
            P(dx, y, dz, M["wall"])
        P(dx, h + 1, dz, M["light"])

    half = w // 2
    # a red stripe round the crew pad's ring, on the floor
    pad = set(port_crew_pad(level))
    for dx in rng(-2 if level < 3 else -3, 2 if level < 3 else 3):
        for dz in rng(5, 9 if level < 3 else 11):
            if (dx, dz) not in pad:
                P(dx, 0, dz, M["stripe"])
    # light masts on the apron's corners
    for dx in (-half, half):
        post(dx, 1, 2)
        post(dx, d - 2, 2)
    if level >= 2:
        # the crew pad's Fuel Tank on its south edge (it pumps into a rocket standing on the pad)
        P(0, 0, 5, M["tank"])
        # the cargo bay: a second pad with its own Fuel Tank, ringed by a stripe and lit at its corners
        for dx in rng(4, 8):
            for dz in rng(5, 9):
                if (dx, dz) not in PORT_CARGO_BAY:
                    P(dx, 0, dz, M["stripe"])
        P(6, 0, 5, M["tank"])
        post(8, 4, 1)
        post(8, 10, 1)
        # the fuel depot: a roofed store with two Fuel Tanks, its door on the south side
        x0, x1, z0, z1 = -8, -4, 5, 9
        for dx in rng(x0, x1):
            for dz in rng(z0, z1):
                if dx in (x0, x1) or dz in (z0, z1):
                    for y in rng(1, 3):
                        P(dx, y, dz, M["wall"])
                P(dx, 4, dz, M["trim"] if dx in (x0, x1) or dz in (z0, z1) else M["ground"])
        for dz in (6, 8):
            P(x0, 2, dz, M["window"])
            P(x1, 2, dz, M["window"])
        P(-6, 1, z0, AIR)
        P(-6, 2, z0, AIR)
        P(-7, 1, 8, M["tank"])
        P(-5, 1, 8, M["tank"])
        P(-6, 3, z0, M["stripe"])                   # a red lintel over the door
    if level >= 3:
        # the Launch Gantry on the 5 x 5's north ring makes it a Heavy Launch Complex
        P(PORT_GANTRY[0], 0, PORT_GANTRY[1], M["gantry"])
        # the depot's Fuel Refinery (2.23.0) stands between its two Fuel Tanks and pumps what it makes into both
        P(PORT_REFINERY[0], PORT_REFINERY[1], PORT_REFINERY[2], M["refinery"])
        # the control tower: a stair of truss to a glazed cab, a glacite crown with a beacon
        x0, x1, z0, z1 = -9, -5, 12, 16
        cab = 7
        for dx in rng(x0, x1):
            for dz in rng(z0, z1):
                edge = dx in (x0, x1) or dz in (z0, z1)
                corner = dx in (x0, x1) and dz in (z0, z1)
                if edge:
                    for y in rng(1, cab + 2):
                        P(dx, y, dz, M["frame"] if corner else M["wall"])
                    if not corner:
                        P(dx, cab + 1, dz, M["window"])
                        P(dx, cab + 2, dz, M["window"])
                P(dx, cab, dz, M["wall"] if edge else M["ground"])
                P(dx, cab + 3, dz, M["cyan"])
        P(-7, 1, z0, AIR)
        P(-7, 2, z0, AIR)
        for y in rng(1, cab):
            P(-7, y, 14, M["truss"])                 # the climb through the cab floor
        P(-7, cab + 4, 14, M["trim"])
        P(-7, cab + 5, 14, M["light"])
        # a blast wall along the back, behind the pad, and masts beside the cargo bay
        for dx in rng(-3, 9):
            P(dx, 1, d - 1, M["wall"])
        for dx in (-3, 9):
            post(dx, d - 1, 3)
        post(3, 12, 2)
    # last: the sky over every pad cell and the gantry stays clear, so a rocket can launch straight up
    sky = port_pads(level) + ([PORT_GANTRY] if level >= 3 else [])
    for (dx, dz) in sky:
        for y in rng(1, PORT_SKY):
            P(dx, y, dz, AIR)
    for (dx, dz) in port_crew_pad(level) + (PORT_CARGO_BAY if level >= 2 else []):
        P(dx, 0, dz, M["cargo"] if level >= 2 and (dx, dz) == PORT_CARGO_PAD else M["pad"])
    return b


# --------------------------------------------------------------------------- the Spaceport's tending files

# NeroColonies' machine tending (1.0.0+): the colony's Engineer (or, with none at work, the colony cycle) keeps every
# Fuel Tank the Spaceport placed stocked with Rocket Fuel Canisters from colony storage. A Fuel Tank's one item slot
# takes canisters only, through any face, and never gives anything back (a canister is used up as it fills the tank),
# so there is nothing to take out. The Cargo Pad is not tended: its hold is the owner's cargo and its fuel buffer is
# fluid, and which route it flies stays the owner's choice in its screen.
#
# Since 2.23.0 level III also has a Fuel Refinery between the depot's tanks, tended with Volatile Ice Shards: the one
# carbon that needs no catalyst, so a colony with ice and power makes its own fuel. A building may be named by one
# tending file only and every block a file tends must stand in every building it names, so level III has its own file.
PORT_TANK_RULE = {"block": ns("fuel_tank"),
                  "fuel": [{"item": ns("rocket_fuel_canister"), "keep": 8, "reserve": 0, "face": "side"}],
                  "budget": 16}
PORT_REFINERY_RULE = {"block": ns("fuel_refinery"),
                      "inputs": [{"item": core("volatile_ice_shard"), "keep": 16, "reserve": 0, "face": "side"}],
                      "budget": 16}


def port_tending():
    """Tending file name -> its content."""
    return {
        "spaceport": {"buildings": [ns("spaceport_2")], "machines": [PORT_TANK_RULE]},
        "spaceport_3": {"buildings": [ns("spaceport_3")], "machines": [PORT_TANK_RULE, PORT_REFINERY_RULE]},
    }


def dumps_tending(doc):
    out = ["{", '  "buildings": %s,' % json.dumps(doc["buildings"]), '  "machines": [']
    for j, m in enumerate(doc["machines"]):
        out.append("    {")
        keys = list(m.keys())
        for i, k in enumerate(keys):
            comma = "," if i < len(keys) - 1 else ""
            v = m[k]
            if isinstance(v, list):
                out.append("      %s: [" % json.dumps(k))
                for r, line in enumerate(v):
                    out.append("        %s%s" % (json.dumps(line), "," if r < len(v) - 1 else ""))
                out.append("      ]" + comma)
            else:
                out.append("      %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
        out.append("    }" + ("," if j < len(doc["machines"]) - 1 else ""))
    out.append("  ]")
    out.append("}")
    return "\n".join(out) + "\n"


def check_port_tending(files, docs):
    """The tending files name exactly the Spaceport levels that place Fuel Tanks, each once, and every machine a file
    tends is placed by every building it names."""
    problems = []
    placing = sorted(bid for bid in docs if bid.startswith("spaceport_")
                     and any(block_id(s) == ns("fuel_tank") for s in docs[bid]["palette"].values()))
    named = sorted(b.split(":", 1)[1] for doc in files.values() for b in doc["buildings"])
    if named != placing:
        problems.append("tending names %s, but the Fuel Tanks stand in %s" % (named, placing))
    for doc, rule in [(doc, rule) for doc in files.values() for rule in doc["machines"]]:
        for bid in [b.split(":", 1)[1] for b in doc["buildings"]]:
            if bid not in docs or not any(block_id(s) == rule["block"] for s in docs[bid]["palette"].values()):
                problems.append("tending machine %s is not placed by %s" % (rule["block"], bid))
        if not (rule.get("inputs") or rule.get("fuel") or rule.get("outputs")):
            problems.append("tending machine %s has no line" % rule["block"])
    return problems


# --------------------------------------------------------------------------- the catalogue

# planet -> (housing tier I in NeroColonies, its name), (works tier I, its name), farm id/name
CHAINS = {
    "lunar_outpost": (("lunar_regolith_dome", "Regolith Dome"), ("lunar_sinter_kiln", "Sinter Kiln"),
                      ("lunar_crater_greenhouse", "Crater Greenhouse")),
    "martian_settlement": (("martian_storm_shelter", "Storm Shelter"), ("martian_water_works", "Water Works"),
                           ("martian_dust_garden", "Dust Garden")),
    "cryo_station": (("cryo_habitat", "Cryo Habitat"), ("cryo_methane_plant", "Methane Plant"),
                     ("cryo_thaw_garden", "Thaw Garden")),
    "ember_forge": (("ember_forge_hall", "Forge Hall"), ("ember_sulfur_vats", "Sulfur Vats"),
                    ("ember_ash_garden", "Ash Garden")),
    "canopy_commune": (("canopy_biolab", "Amber Biolab"), ("canopy_sap_platform", "Sap Platform"),
                       ("canopy_glowcap_terrace", "Glowcap Terrace")),
    "twilight_enclave": (("twilight_observatory", "Observatory"), ("twilight_lens_workshop", "Lens Workshop"),
                         ("twilight_dusk_garden", "Dusk Garden")),
}

ROMAN = {1: "", 2: " II", 3: " III"}


def catalogue():
    """Every blueprint: (id, builder, meta, display name)."""
    out = []
    for planet, ((hid, hname), (wid, wname), (fid, fname)) in CHAINS.items():
        types = [planet]
        for tier in (2, 3):
            out.append(("%s_%d" % (hid, tier), lambda p=planet, t=tier: chain_building(p, "housing", t), dict(
                category="housing", stage="growing" if tier == 2 else "thriving", priority=46 + tier, max=1,
                level=tier, upgrade_to=("%s_3" % hid) if tier == 2 else None, roles=["sleep"],
                capacity={"housing": 2 * len(HOUSING_PODS[tier])}, colony_types=types),
                hname + ROMAN[tier]))
            out.append(("%s_%d" % (wid, tier), lambda p=planet, t=tier: chain_building(p, "works", t), dict(
                category="industry", stage="growing" if tier == 2 else "thriving", priority=47 + tier, max=1,
                level=tier, upgrade_to=("%s_3" % wid) if tier == 2 else None,
                capacity={"jobs": 1 if tier == 2 else 2}, colony_types=types,
                research=("nerocolonies:planetary/" + planet) if tier == 3 else None),
                wname + ROMAN[tier]))
        for tier in (1, 2, 3):
            bid = fid if tier == 1 else "%s_%d" % (fid, tier)
            nxt = None if tier == 3 else "%s_%d" % (fid, tier + 1)
            out.append((bid, lambda p=planet, t=tier: farm(p, t), dict(
                category="farm", stage={1: "settled", 2: "growing", 3: "thriving"}[tier], priority=48 + tier,
                max=1, level=tier, upgrade_to=nxt, unlocks=["nerocolonies:farmer"],
                capacity={"jobs": 1 if tier < 3 else 2}, colony_types=types),
                fname + ROMAN[tier]))
        lid, fn, lname = LANDMARKS[planet]
        out.append((lid, lambda p=planet, f=fn: f(PLANETS[p]), dict(
            category="landmark", stage="thriving", priority=110, max=1, level=1, colony_types=types,
            research="nerocolonies:planetary/" + planet), lname))
    for phase in (1, 2, 3, 4):
        out.append(("terraforming_spire_%d" % phase, lambda ph=phase: terraforming_spire(ph), dict(
            category="landmark", stage="thriving", priority=120, max=1, level=phase,
            upgrade_to=("terraforming_spire_%d" % (phase + 1)) if phase < 4 else None,
            colony_types=SPIRE_TYPES, light=SPIRE["light"]), SPIRE_NAMES[phase]))
    for level in (1, 2, 3):
        # no colony_types: every colony may build a Spaceport, the home world's generic colonies included
        out.append(("spaceport_%d" % level, lambda lv=level: spaceport(lv), dict(
            category="civic", stage={1: "settled", 2: "growing", 3: "thriving"}[level], priority=60, max=1,
            level=level, upgrade_to=("spaceport_%d" % (level + 1)) if level < 3 else None,
            colony_types=[], light=PORT["light"], spaceport=True), PORT_NAMES[level]))
    return out


# The NeroColonies level-I blueprints whose upgrade_to names a Nerospace level II (shipped by NeroColonies).
TIER_ONE = {"nerocolonies:planetary/" + h: "nerospace:%s_2" % h
            for chains in CHAINS.values() for h in (chains[0][0], chains[1][0])}


# --------------------------------------------------------------------------- materials

EXACT_PREFIX = ("nerocolonies:",)
EXACT = {ns("void_crystal"), core("void_crystal_block"), ns("glowcap_block"), ns("hydroponics_tray"), ns("nyx_prism"),
         ns("rocket_launch_pad"), ns("fuel_tank"), ns("launch_gantry"), ns("cargo_pad"), ns("fuel_refinery")}


def block_id(state):
    return state.split("[")[0]


def materials_for(states):
    """The bill, as NeroColonies' own generator prices it: colony blocks and lights one for one, bulk
    building blocks at 45 % (rounded up), largest first."""
    counts = {}
    for s in states:
        bid = block_id(s)
        if bid == AIR:
            continue
        counts[bid] = counts.get(bid, 0) + 1
    out = []
    for bid, nb in counts.items():
        exact = bid.startswith(EXACT_PREFIX) or bid in EXACT
        out.append((bid, nb if exact else max(1, int(math.ceil(nb * 0.45)))))
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def to_doc(bid, b, meta):
    H = max(y for (_, y, _) in b.c) + 1
    W, D = b.w, b.d
    grid = {}
    for (x, y, z), s in b.c.items():
        grid[(x, y, z)] = s
    for x in range(W):
        for z in range(D):
            for y in range(1, min(H - 1, CLEAR_UP_TO) + 1):
                grid.setdefault((x, y, z), AIR)
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(H):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.nerospace." + bid, "category": meta["category"], "stage": meta["stage"],
           "priority": meta["priority"], "max": meta["max"], "level": meta.get("level", 1)}
    if meta.get("upgrade_to"):
        doc["upgrade_to"] = "nerospace:" + meta["upgrade_to"]
    if meta.get("unlocks"):
        doc["unlocks"] = list(meta["unlocks"])
    if meta.get("roles"):
        doc["roles"] = list(meta["roles"])
    cap = {"housing": 0, "storage": 0, "jobs": 0}
    cap.update(meta.get("capacity", {}))
    doc["capacity"] = cap
    if meta.get("research"):
        doc["research"] = meta["research"]
    if meta["colony_types"]:
        doc["colony_types"] = list(meta["colony_types"])
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(v for v in grid.values())
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  "materials": [')
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


# --------------------------------------------------------------------------- checks

ALLOWED_NS = ("nerospace", "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
CORE_BLOCKS = {"nero_alloy_block", "starsteel_block", "plasma_glass_block", "void_crystal_block"}
COLONY_BLOCKS = {"habitat_pod", "farm_station", "hydroponics_station", "refinery_station", "fabricator_station"}
# Block light of each steady light. Aurora Stone (clock-lit) and Nyx Prism (flares on a random tick) are
# decoration here and never count.
LIGHTS = {ns("void_crystal"): 10, ns("glowcap_block"): 10, ns("magma_glass"): 7, core("void_crystal_block"): 6,
          core("plasma_glass_block"): 4}
CLIMB = {ns("truss")}
STAGES = ("settled", "growing", "thriving", "metropolis")


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def passable(s):
    return s is None or block_id(s) in MOD_AIR or block_id(s) in CLIMB


def walk(doc):
    """Cells a walker reaches from the south edge: standing cells (x, y, z) with ground below and two clear
    cells, stepping up or down one block, climbing truss."""
    g = grid_of(doc)
    W = len(doc["layers"][0][0])
    D = len(doc["layers"][0])
    H = len(doc["layers"])

    def solid(x, y, z):
        if y < 0:
            return True
        s = g.get((x, y, z))
        return s is not None and block_id(s) not in MOD_AIR

    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1 or y + 1 > H + 1:
            return False
        here = g.get((x, y, z))
        head = g.get((x, y + 1, z))
        if not passable(here) or not passable(head):
            return False
        below = g.get((x, y - 1, z))
        return solid(x, y - 1, z) or (below is not None and block_id(below) in CLIMB) or (
            here is not None and block_id(here) in CLIMB)

    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        here = g.get((x, y, z))
        moves = [(1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1)]
        nxt = []
        for dx, _, dz in moves:
            for dy in (0, 1, -1):
                nxt.append((x + dx, y + dy, z + dz, dy))
        if here is not None and block_id(here) in CLIMB:
            nxt += [(x, y + 1, z, 1), (x, y - 1, z, -1)]
        below = g.get((x, y - 1, z))
        if below is not None and block_id(below) in CLIMB:
            nxt.append((x, y - 1, z, -1))
        for (nx, ny, nz, dy) in nxt:
            if (nx, ny, nz) in seen:
                continue
            if dy == 1 and not passable(g.get((x, y + 2, z))) and not (here and block_id(here) in CLIMB):
                continue
            if stand(nx, ny, nz):
                seen.add((nx, ny, nz))
                q.append((nx, ny, nz))
    return seen, g


def light_at(g, lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance. Occlusion is ignored, so this
    is an upper bound inside a single room; the shells here are open rooms, so it holds in practice."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def dark_cells(doc, seen=None, g=None):
    """Walkable cells under a roof whose feet get no block light (hostile mobs spawn only at block light 0).
    Open-sky cells are left to daylight."""
    if seen is None:
        seen, g = walk(doc)
    lights = [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]
    H = len(doc["layers"])
    out = []
    for (x, y, z) in sorted(seen):
        roofed = any(g.get((x, yy, z)) is not None and block_id(g[(x, yy, z)]) not in MOD_AIR
                     for yy in range(y + 2, H))
        if roofed and light_at(g, lights, x, y, z) < 1:
            out.append((x, y, z))
    return out


def light_up(bid, b, meta, light):
    """Adds lights until no roofed walkable cell is dark, each time at the darkest cell: in the ceiling when
    the room is two high, hung under it when that still reaches the floor, else set into the floor (a tall
    hall or dome)."""
    level = LIGHTS[block_id(light)]
    for _ in range(400):
        doc = to_doc(bid, b, meta)
        seen, g = walk(doc)
        dark = dark_cells(doc, seen, g)
        if not dark:
            return doc
        lights = [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]
        x, y, z = min(dark, key=lambda c: (light_at(g, lights, *c), c))
        at = None
        for top in range(y + 2, len(doc["layers"])):
            here = b.get(x, top, z)
            if here is not None and here != AIR:
                at = top if top == y + 2 else top - 1
                break
        floor = b.get(x, y - 1, z)
        if (at is None or at - y >= level) and floor is not None and floor != AIR \
                and not floor.startswith("nerocolonies:") and block_id(floor) not in CLIMB:
            at = y - 1
        b.set(x, at, z, light)
    raise SystemExit("%s: could not light every roofed cell" % bid)


def check(bid, doc, lang, all_docs):
    problems = []
    pal = doc["palette"]
    layers = doc["layers"]
    H, D, W = len(layers), len(layers[0]), len(layers[0][0])
    if doc.get("stage") not in STAGES:
        problems.append("bad stage %r (never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if W > MAX_W or D > MAX_W or H > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, H, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        nsp, name = b.split(":", 1)
        if b in MOD_AIR:
            continue
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == "nerospace" and not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                                         and os.path.exists(os.path.join(ITEMS, name + ".json"))):
            problems.append("unknown nerospace block or block without an item: %s" % b)
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies" and name not in COLONY_BLOCKS:
            problems.append("unexpected NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith("nerospace:"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td = len(target["layers"][0][0]), len(target["layers"][0])
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if block_id(s) == nc("habitat_pod") and y >= HOUSING_LAYERS:
            problems.append("habitat pod at layer %d" % y)
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    # the south entrance and a way to every colony block
    seen, g = walk(doc)
    dark = dark_cells(doc, seen, g)
    if dark:
        problems.append("%d roofed walkable cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    if not seen:
        problems.append("no south (+Z) entrance")
    else:
        stand_cols = {(x, z) for (x, y, z) in seen}
        if len(stand_cols) < 6:
            problems.append("no walkable interior")
    for (x, y, z), s in g.items():
        if not block_id(s).startswith("nerocolonies:"):
            continue
        near = any((x + dx, y + dy, z + dz) in seen for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                   for dy in (-1, 0, 1))
        if not near:
            problems.append("%s at %d,%d,%d cannot be reached on foot" % (block_id(s), x, y, z))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    if doc.get("research") and not doc["research"].startswith("nerocolonies:planetary/"):
        problems.append("research %s" % doc["research"])
    return problems


def colony_cells(doc, plot_w, plot_d):
    """Every NeroColonies block as a plot cell, the level centred and flush with the plot's south edge."""
    W, D = len(doc["layers"][0][0]), len(doc["layers"][0])
    x0, z0 = (plot_w - W) // 2, plot_d - D
    out = set()
    for (x, y, z), s in grid_of(doc).items():
        if block_id(s).startswith("nerocolonies:"):
            out.add((block_id(s), x + x0, y, z + z0))
    return out


def check_chains(docs):
    problems = []
    for bid, doc in docs.items():
        if doc.get("level", 1) != 2 or not doc.get("upgrade_to"):
            continue
        top = docs[doc["upgrade_to"].split(":", 1)[1]]
        pw, pd = len(top["layers"][0][0]), len(top["layers"][0])
        lower = colony_cells(doc, pw, pd)
        upper = colony_cells(top, pw, pd)
        if not lower <= upper:
            problems.append("%s: colony blocks move in %s: %s" % (bid, doc["upgrade_to"], sorted(lower - upper)))
    return problems


def plot_cells(doc):
    """A blueprint's cells keyed by Spaceport plot coordinates (dx from the centre column, y, dz from the south)."""
    W, D = len(doc["layers"][0][0]), len(doc["layers"][0])
    return {(x - W // 2, y, D - 1 - z): s for (x, y, z), s in grid_of(doc).items()}


def check_spaceport(docs):
    """The Spaceport's own promises: every pad cell and the gantry open to the sky, the pads forming the tiers
    the wiki names (crew 3 x 3, then a 5 x 5 Heavy Launch Complex; a separate 3 x 3 cargo bay with one Cargo Pad
    at its centre, from level II), every Fuel Tank beside a pad or inside the depot, and every block-entity block
    on the same plot cell, in the same state, on every later level."""
    problems = []
    pad, gantry, tank, cargo = ns("rocket_launch_pad"), ns("launch_gantry"), ns("fuel_tank"), ns("cargo_pad")
    for level in (1, 2, 3):
        bid = "spaceport_%d" % level
        doc = docs.get(bid)
        if doc is None:
            problems.append("%s missing" % bid)
            continue
        cells = plot_cells(doc)
        H = len(doc["layers"])
        pads = {(dx, dz) for (dx, y, dz), s in cells.items() if s in (pad, cargo) and y == 0}
        if any(block_id(s) in (pad, cargo) and y != 0 for (dx, y, dz), s in cells.items()):
            problems.append("%s: a pad off the floor layer" % bid)
        # one Cargo Pad, at the cargo bay's centre, from level II; all eight of its neighbours plain plates
        cargo_pads = sorted((dx, dz) for (dx, y, dz), s in cells.items() if block_id(s) == cargo)
        want = [PORT_CARGO_PAD] if level >= 2 else []
        if cargo_pads != want:
            problems.append("%s: Cargo Pads at %s, expected %s" % (bid, cargo_pads, want))
        elif want:
            cx, cz = PORT_CARGO_PAD
            ring = [(cx + a, cz + c) for a in (-1, 0, 1) for c in (-1, 0, 1) if (a, c) != (0, 0)]
            if any(cells.get((x, 0, z)) != pad for (x, z) in ring):
                problems.append("%s: the Cargo Pad is not the centre of a full 3 x 3 of plates" % bid)
        if pads != set(port_pads(level)):
            problems.append("%s: pads %s" % (bid, sorted(pads ^ set(port_pads(level)))))
        sky = set(pads) | {(dx, dz) for (dx, y, dz), s in cells.items() if block_id(s) == gantry}
        for (dx, dz) in sorted(sky):
            for y in range(1, H):
                s = cells.get((dx, y, dz))
                if s is not None and block_id(s) not in MOD_AIR:
                    problems.append("%s: %s above the pad at %d,%d,%d" % (bid, block_id(s), dx, y, dz))
            if any(cells.get((dx, y, dz)) is None for y in range(1, PORT_SKY + 1)):
                problems.append("%s: the sky over %d,%d is not cleared to layer %d" % (bid, dx, dz, PORT_SKY))
        # clusters: the crew pad and the cargo bay never touch, so each is a pad of its own
        crew, bay = set(port_crew_pad(level)), set(PORT_CARGO_BAY) if level >= 2 else set()
        if any((dx + a, dz + c) in bay for (dx, dz) in crew for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            problems.append("%s: the crew pad and the cargo bay touch" % bid)
        gantries = [(dx, dz) for (dx, y, dz), s in cells.items() if block_id(s) == gantry]
        if level == 3:
            ring = {(dx, dz) for dx in rng(-3, 3) for dz in rng(5, 11)} - crew
            if len(gantries) != 1 or gantries[0] not in ring:
                problems.append("%s: no Launch Gantry on the 5 x 5 pad's ring" % bid)
        elif gantries:
            problems.append("%s: a gantry below level III" % bid)
        for (dx, y, dz), s in cells.items():
            if block_id(s) != tank:
                continue
            beside = any((dx + a, dz + c) in pads for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if not (y == 0 and beside) and not (y == 1 and -8 <= dx <= -4 and 5 <= dz <= 9):
                problems.append("%s: a Fuel Tank at %d,%d,%d is neither beside a pad nor in the depot"
                                % (bid, dx, y, dz))
        nxt = docs.get("spaceport_%d" % (level + 1))
        if nxt is not None:
            upper = plot_cells(nxt)
            for p, s in cells.items():
                if block_id(s) in PORT_KEEP and upper.get(p) != s:
                    problems.append("%s: %s at %s is not kept in level %d" % (bid, block_id(s), p, level + 1))
    return problems


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def run_checks(docs):
    lang = load_lang()
    failed = 0
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chains(docs) + check_spaceport(docs):
        print("ERROR %s" % p)
        failed += 1
    return failed


def summary(docs):
    print("%-30s %-9s %-10s %-9s %5s" % ("id", "category", "stage", "WxDxH", "bill"))
    for bid in sorted(docs):
        d = docs[bid]
        L = d["layers"]
        print("%-30s %-9s %-10s %-9s %5d" % (bid, d["category"], d["stage"],
                                            "%dx%dx%d" % (len(L[0][0]), len(L[0]), len(L)),
                                            sum(m["count"] for m in d["materials"])))


EXPECTED = 55                  # 48 planetary buildings, the Terraforming Spire's four phases, the Spaceport's three


def main(argv):
    check_only = "--check" in argv
    built = {}
    names = {}
    for bid, fn, meta, name in catalogue():
        built[bid] = light_up(bid, fn(), meta, meta.get("light") or PLANETS[meta["colony_types"][0]]["light"])
        names["blueprint.nerospace." + bid] = name
    if len(built) != EXPECTED:
        raise SystemExit("expected %d blueprints, built %d" % (EXPECTED, len(built)))
    drift = 0
    tend = port_tending()
    tend_paths = {os.path.join(TENDING_DIR, name + ".json"): dumps_tending(doc) for name, doc in tend.items()}
    if check_only:
        for path, text in tend_paths.items():
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT tending/%s" % os.path.basename(path)[:-5])
                drift += 1
        for bid, doc in built.items():
            path = os.path.join(OUT_DIR, bid + ".json")
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != dumps(doc):
                print("DRIFT %s" % bid)
                drift += 1
        extra = sorted(set(f[:-5] for f in os.listdir(OUT_DIR) if f.endswith(".json")) - set(built))
        for e in extra:
            print("DRIFT %s (no longer generated)" % e)
            drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and f[:-5] not in built:
                os.remove(os.path.join(OUT_DIR, f))
        for bid, doc in built.items():
            with open(os.path.join(OUT_DIR, bid + ".json"), "w", encoding="utf-8", newline="\n") as f:
                f.write(dumps(doc))
        os.makedirs(TENDING_DIR, exist_ok=True)
        for path, text in tend_paths.items():
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints to %s and %d tending files" % (len(built), os.path.relpath(OUT_DIR, ROOT),
                                                                  len(tend_paths)))
    lang = load_lang()
    missing = {k: v for k, v in names.items() if lang.get(k) != v}
    for k, v in sorted(missing.items()):
        print("LANG en_us needs %s: %s" % (json.dumps(k), json.dumps(v)))
    summary(built)
    failed = run_checks(built) + drift + len(missing)
    for p in check_port_tending(tend, built):
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(built), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
