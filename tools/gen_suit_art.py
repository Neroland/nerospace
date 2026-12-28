#!/usr/bin/env python3
"""
Pathfinder Suit art generator (worn armour sheets, item icons, Fabricator / Dock blocks, GUI + HUD sheets).

Everything the suit draws is produced here from Nerospace's own palette, so the art can be re-rendered:

* ``textures/entity/equipment/humanoid{,_leggings}/suit{,_mk1..mk4}.png``  64x32 worn sheets, one per frame
  (``suit`` is the Mk I sheet, for the game versions that know one equipment asset only).
* ``equipment/suit_mk1..mk4.json``                                          equipment assets for those sheets.
* ``textures/item/*.png``                                                    16x16 icons: pieces, platings, weaves, modules.
* ``textures/block/suit_fabricator*.png``, ``suit_dock*.png`` + block / item models + Blockbench sources.
* ``textures/gui/suit_fabricator.png`` (256x256, panel 176x166), ``suit_panel.png`` (256x64, 3-slice),
  ``suit_hud.png`` (184x8, one 8x8 icon per module id in ``suit/SuitIds.java`` order, then "unknown").

Deterministic: every noise body is seeded from the md5 of the asset name, so a re-render is byte-identical.
ADDITIVE-ONLY like the other generators: an existing file is kept unless ``--force`` is passed.

Usage
    python3 tools/gen_suit_art.py                 # fill in whatever is missing
    python3 tools/gen_suit_art.py --force         # re-render every suit asset this script owns
    python3 tools/gen_suit_art.py --out DIR       # render the PNGs into DIR instead (review)
    python3 tools/gen_suit_art.py --only item,gui # sections: armor, item, block, gui
"""
import argparse
import hashlib
import json
import os
import random
import sys
import uuid

try:
    from PIL import Image
except ModuleNotFoundError:
    print("gen_suit_art: Pillow not installed; skipping (pip install pillow).")
    sys.exit(0)

HERE = os.path.dirname(os.path.abspath(__file__))
REPO_ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)
import gen_gui_hull as hull  # noqa: E402  (the shared GUI hull painter and its colour tokens)
from neroland_style import save_block  # noqa: E402

ASSETS = os.path.join(REPO_ROOT, "common", "src", "main", "resources", "assets", "nerospace")
BLOCKBENCH = os.path.join(REPO_ROOT, "art", "blockbench", "block")
CLEAR = (0, 0, 0, 0)


def seed_for(name):
    return int(hashlib.md5(name.encode("utf-8")).hexdigest()[:8], 16)


def rgba(c):
    return c if len(c) == 4 else (c[0], c[1], c[2], 255)


def scale(c, k):
    return (max(0, min(255, int(c[0] * k))), max(0, min(255, int(c[1] * k))), max(0, min(255, int(c[2] * k))), 255)


def mix(a, b, t):
    return (int(a[0] + (b[0] - a[0]) * t), int(a[1] + (b[1] - a[1]) * t), int(a[2] + (b[2] - a[2]) * t), 255)


def rect(px, x0, y0, x1, y1, c):
    c = rgba(c)
    for y in range(y0, y1):
        for x in range(x0, x1):
            px[x, y] = c


# --- frames ---------------------------------------------------------------------------------------------
# One ramp per frame. base = three near-equal hull tones (noise body), shade / dark = recesses and soles,
# hi = lit edges, plate = the armour plates, seam / seam_hi = the frame-coloured seams that make a frame
# readable at a glance, visor / visor_hi = helmet glass and its glint, pack = the life-support pack.
FRAMES = {
    # Mk I "Pressure": Nerosteel white-grey hull, olive-steel plates, signal-green seams, cyan glass.
    "mk1": dict(base=[(200, 206, 220), (212, 218, 232), (188, 196, 212)], shade=(132, 142, 164),
                dark=(70, 80, 102), hi=(244, 247, 253), plate=(150, 164, 160), seam=(52, 190, 92),
                seam_hi=(150, 250, 170), visor=(14, 22, 38), visor_hi=(110, 220, 252), pack=(98, 118, 108)),
    # Mk II "Cindrite": ash-grey undersuit, rust plates, ember-orange seams, amber glass.
    "mk2": dict(base=[(96, 84, 80), (106, 93, 88), (86, 75, 72)], shade=(60, 50, 48),
                dark=(34, 26, 24), hi=(170, 146, 132), plate=(176, 78, 36), seam=(255, 132, 36),
                seam_hi=(255, 206, 110), visor=(30, 14, 8), visor_hi=(255, 190, 76), pack=(124, 56, 28)),
    # Mk III "Titanium": pale blue-silver hull, bright plates, blue seams, deep-blue glass.
    "mk3": dict(base=[(176, 196, 218), (188, 206, 226), (166, 186, 210)], shade=(116, 140, 172),
                dark=(64, 86, 122), hi=(236, 244, 253), plate=(214, 228, 242), seam=(48, 138, 224),
                seam_hi=(130, 214, 255), visor=(10, 26, 58), visor_hi=(160, 232, 255), pack=(130, 154, 188)),
    # Mk IV "Voidglass": violet-black glass, purple facets, glowing cyan seams and glass.
    "mk4": dict(base=[(34, 24, 56), (42, 30, 68), (28, 20, 48)], shade=(20, 14, 36),
                dark=(10, 8, 20), hi=(132, 84, 214), plate=(66, 44, 108), seam=(60, 220, 240),
                seam_hi=(200, 252, 255), visor=(6, 34, 50), visor_hi=(120, 240, 255), pack=(52, 36, 90)),
}


def _noise(px, box, base, k, rng):
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        for x in range(x0, x1):
            px[x, y] = scale(rng.choice(base), k)


def _hline(px, x0, x1, y, c):
    rect(px, x0, y, x1, y + 1, c)


def _vline(px, x, y0, y1, c):
    rect(px, x, y0, x + 1, y1, c)


def gen_armor_outer(frame):
    """Layer 1 (helmet, chest + arms, boots) in the vanilla 64x32 armour layout."""
    f = FRAMES[frame]
    img = Image.new("RGBA", (64, 32), CLEAR)
    px = img.load()
    rng = random.Random(seed_for("suit_outer_" + frame))
    base, shade, dark, hi = f["base"], f["shade"], f["dark"], f["hi"]
    plate, seam, seam_hi, visor, visor_hi, pack = (f["plate"], f["seam"], f["seam_hi"], f["visor"],
                                                   f["visor_hi"], f["pack"])

    # ---- helmet: top, bottom, right, front, left, back --------------------------------------------
    _noise(px, (8, 0, 16, 8), base, 1.06, rng)
    _noise(px, (16, 0, 24, 8), base, 0.62, rng)
    _noise(px, (0, 8, 8, 16), base, 0.92, rng)
    _noise(px, (8, 8, 16, 16), base, 1.0, rng)
    _noise(px, (16, 8, 24, 16), base, 0.92, rng)
    _noise(px, (24, 8, 32, 16), base, 0.86, rng)
    # crown: a lit rim and the frame's crest
    rect(px, 8, 0, 16, 1, hi)
    _vline(px, 8, 0, 8, hi)
    if frame == "mk2":
        rect(px, 11, 1, 13, 8, plate)           # rust crest
        _vline(px, 11, 1, 8, scale(plate, 1.2))
    elif frame == "mk4":
        _vline(px, 11, 1, 8, seam)              # glowing centre seam
        _vline(px, 12, 1, 8, seam)
        px[11, 4] = rgba(seam_hi)
        px[12, 3] = rgba(seam_hi)
    else:
        rect(px, 10, 2, 14, 6, plate)           # crown plate
        _hline(px, 10, 14, 2, hi)
        px[11, 4] = rgba(seam)
        px[12, 4] = rgba(seam)
    # neck ring round all four sides
    for (x0, x1) in ((0, 8), (8, 16), (16, 24), (24, 32)):
        _hline(px, x0, x1, 15, dark)
        _hline(px, x0, x1, 14, plate if frame != "mk4" else seam)
    # ear caps (comms)
    for x0 in (2, 18):
        rect(px, x0, 10, x0 + 4, 13, plate)
        rect(px, x0 + 1, 11, x0 + 3, 12, seam)
        _hline(px, x0, x0 + 4, 13, shade)
    # visor per frame (front face x 8..15, y 8..15), wrapping two pixels onto the sides
    if frame == "mk1":
        rect(px, 9, 9, 15, 14, dark)
        rect(px, 9, 10, 15, 13, visor)
        _hline(px, 9, 12, 10, visor_hi)
        px[9, 11] = rgba(visor_hi)
        wrap = (10, 13)
    elif frame == "mk2":
        rect(px, 8, 9, 16, 11, plate)           # brow plate
        _hline(px, 8, 16, 9, scale(plate, 1.25))
        rect(px, 9, 11, 15, 13, visor)
        _hline(px, 9, 11, 11, visor_hi)
        _hline(px, 8, 16, 13, seam)
        px[9, 14] = px[10, 14] = px[13, 14] = px[14, 14] = rgba(dark)   # breather vents
        wrap = (11, 13)
    elif frame == "mk3":
        rect(px, 9, 9, 15, 14, visor)
        px[9, 9] = px[14, 9] = px[9, 13] = px[14, 13] = scale(base[0], 0.8)
        _hline(px, 10, 13, 10, visor_hi)
        px[10, 11] = rgba(visor_hi)
        _hline(px, 10, 14, 14, seam)
        wrap = (10, 13)
    else:
        rect(px, 8, 8, 16, 14, seam)            # glowing glass rim
        rect(px, 9, 9, 15, 14, visor)
        _hline(px, 10, 12, 10, visor_hi)
        px[10, 11] = rgba(visor_hi)
        px[13, 12] = rgba(seam)
        wrap = (9, 14)
    for y in range(wrap[0], wrap[1]):
        px[6, y] = px[7, y] = rgba(visor)       # right face meets the front at x 7
        px[16, y] = px[17, y] = rgba(visor)     # left face meets the front at x 16
    px[7, wrap[0]] = px[16, wrap[0]] = rgba(visor_hi)
    # back of the helmet: vent slats and a seam
    rect(px, 26, 10, 30, 12, dark)
    _hline(px, 26, 30, 10, shade)
    _hline(px, 25, 31, 13, seam)

    # ---- chest: top, bottom, right, front, left, back -----------------------------------------------
    _noise(px, (20, 16, 28, 20), base, 1.04, rng)
    _noise(px, (28, 16, 36, 20), base, 0.62, rng)
    _noise(px, (16, 20, 20, 32), base, 0.9, rng)
    _noise(px, (20, 20, 28, 32), base, 1.0, rng)
    _noise(px, (28, 20, 32, 32), base, 0.9, rng)
    _noise(px, (32, 20, 40, 32), base, 0.86, rng)
    rect(px, 22, 17, 26, 19, dark)              # collar opening
    for (x0, x1) in ((16, 20), (20, 28), (28, 32), (32, 40)):
        _hline(px, x0, x1, 20, plate)           # collar ring
        _hline(px, x0, x1, 30, seam)            # waist seam
        _hline(px, x0, x1, 31, shade)
    if frame == "mk2":
        rect(px, 21, 21, 27, 27, plate)         # rust breastplate
        _hline(px, 21, 27, 21, scale(plate, 1.25))
        _hline(px, 21, 27, 26, scale(plate, 0.7))
    elif frame == "mk3":
        _vline(px, 23, 21, 30, seam)            # centre zip seam
        rect(px, 20, 21, 22, 23, plate)
        rect(px, 26, 21, 28, 23, plate)
    elif frame == "mk4":
        for i in range(4):                      # glowing chevron
            px[20 + i, 26 + i] = rgba(seam)
            px[27 - i, 26 + i] = rgba(seam)
    else:
        _vline(px, 21, 21, 30, seam)            # harness straps
        _vline(px, 26, 21, 30, seam)
    # chest control unit: three status lights in a dark housing
    rect(px, 22, 22, 26, 25, dark)
    px[22, 23] = rgba(seam_hi)
    px[23, 23] = rgba(visor_hi)
    px[24, 23] = rgba((252, 208, 72))
    px[25, 23] = rgba(shade)
    _hline(px, 22, 26, 25, shade)
    # life-support pack on the back: housing outline, two tanks, valve and status light
    rect(px, 33, 21, 39, 30, dark)
    rect(px, 34, 22, 38, 29, pack)
    for x in (34, 36):
        _vline(px, x, 23, 28, scale(pack, 1.35))
        _vline(px, x + 1, 23, 28, scale(pack, 0.75))
    _hline(px, 34, 38, 22, hi if frame != "mk4" else seam)
    px[35, 28] = rgba(seam_hi)
    px[36, 28] = rgba(seam)
    _hline(px, 35, 37, 21, plate)               # valve block
    # under-arm shading on the sides
    for x0 in (16, 28):
        rect(px, x0 + 1, 22, x0 + 3, 26, scale(base[2], 0.8))

    # ---- arm: top, bottom, outer, front, inner, back ------------------------------------------------
    _noise(px, (44, 16, 48, 20), [plate], 1.05, rng)
    _noise(px, (48, 16, 52, 20), base, 0.62, rng)
    _noise(px, (40, 20, 44, 32), base, 0.94, rng)
    _noise(px, (44, 20, 48, 32), base, 1.0, rng)
    _noise(px, (48, 20, 52, 32), base, 0.82, rng)
    _noise(px, (52, 20, 56, 32), base, 0.86, rng)
    _hline(px, 44, 48, 16, scale(plate, 1.2))
    for (x0, k) in ((40, 0.96), (44, 1.0), (48, 0.82), (52, 0.86)):
        rect(px, x0, 20, x0 + 4, 24, scale(plate, k))   # shoulder plate
        _hline(px, x0, x0 + 4, 24, seam)
        _hline(px, x0, x0 + 4, 27, scale(shade, k))     # elbow ring
        _hline(px, x0, x0 + 4, 29, seam)                # cuff seam
        rect(px, x0, 30, x0 + 4, 32, dark)              # glove
    _hline(px, 40, 48, 20, scale(plate, 1.25))
    px[41, 22] = px[42, 22] = rgba(seam_hi)             # shoulder badge

    # ---- boots (the leg box, lower rows only so the leggings show above them) ------------------------
    for (x0, k) in ((0, 0.94), (4, 1.0), (8, 0.84), (12, 0.86)):
        _hline(px, x0, x0 + 4, 26, seam)
        rect(px, x0, 27, x0 + 4, 30, scale(plate, k))
        _hline(px, x0, x0 + 4, 27, scale(plate, k * 1.2))
        _hline(px, x0, x0 + 4, 30, scale(shade, k))
        _hline(px, x0, x0 + 4, 31, dark)
    px[5, 28] = px[6, 28] = rgba(seam)                  # toe light
    rect(px, 8, 16, 12, 20, dark)                       # sole
    px[9, 17] = px[10, 18] = rgba(shade)
    return img


def gen_armor_inner(frame):
    """Layer 2 (leggings): the leg box plus the hip rows of the body box."""
    f = FRAMES[frame]
    img = Image.new("RGBA", (64, 32), CLEAR)
    px = img.load()
    rng = random.Random(seed_for("suit_inner_" + frame))
    base, shade, dark, hi = f["base"], f["shade"], f["dark"], f["hi"]
    plate, seam, seam_hi = f["plate"], f["seam"], f["seam_hi"]
    _noise(px, (4, 16, 8, 20), base, 1.0, rng)
    _noise(px, (8, 16, 12, 20), base, 0.62, rng)
    for (x0, k) in ((0, 0.94), (4, 1.0), (8, 0.82), (12, 0.86)):
        _noise(px, (x0, 20, x0 + 4, 32), base, k, rng)
        rect(px, x0, 21, x0 + 4, 24, scale(plate, k))   # thigh plate
        _hline(px, x0, x0 + 4, 21, scale(plate, k * 1.2))
        _hline(px, x0, x0 + 4, 24, scale(shade, k))
        _hline(px, x0, x0 + 4, 31, dark)
    rect(px, 5, 25, 7, 28, plate)                       # knee pad
    _hline(px, 5, 7, 25, seam)
    _hline(px, 5, 7, 28, shade)
    _vline(px, 1, 20, 31, seam)                         # the frame stripe down the outer leg
    _vline(px, 2, 20, 31, scale(seam, 0.7))
    px[1, 22] = rgba(seam_hi)
    # hips: belt and buckle (body box rows 27..31)
    for (x0, x1, k) in ((16, 20, 0.9), (20, 28, 1.0), (28, 32, 0.9), (32, 40, 0.86)):
        _noise(px, (x0, 27, x1, 32), base, k, rng)
        _hline(px, x0, x1, 27, scale(plate, k * 1.15))
        _hline(px, x0, x1, 28, scale(plate, k * 0.8))
        _hline(px, x0, x1, 31, scale(shade, k))
    rect(px, 23, 27, 25, 29, dark)
    px[23, 27] = rgba(seam_hi)
    px[24, 27] = rgba(seam)
    _hline(px, 34, 38, 29, seam)                        # pack coupling on the back of the belt
    _ = hi
    return img


# --- 16x16 item icons -------------------------------------------------------------------------------------
# Pixel maps: one character per pixel, looked up in PAL. Shared rules for the whole set: a one-pixel INK
# outline, light from the top-left, and one accent family per icon so no two read alike in a slot.
PAL = {
    ".": CLEAR,
    "k": (22, 26, 38), "d": (58, 64, 82), "m": (98, 110, 136), "l": (160, 176, 210), "w": (236, 240, 250),
    "c": (60, 200, 230), "C": (170, 236, 255), "b": (30, 70, 120), "B": (48, 138, 224),
    "o": (255, 132, 36), "O": (255, 206, 110), "r": (212, 52, 26), "x": (150, 70, 40),
    "g": (52, 190, 92), "G": (150, 250, 170), "e": (20, 90, 50),
    "p": (118, 70, 200), "P": (176, 136, 240), "v": (34, 24, 56),
    "y": (252, 208, 72), "Y": (255, 238, 160), "n": (14, 22, 38),
    "t": (188, 206, 226), "T": (232, 242, 252), "u": (116, 140, 172),
}


def icon(rows, pal=None, size=16):
    pal = PAL if pal is None else pal
    assert len(rows) == size, "icon needs %d rows, got %d" % (size, len(rows))
    img = Image.new("RGBA", (size, size), CLEAR)
    px = img.load()
    for y, row in enumerate(rows):
        assert len(row) == size, "row %d is %d wide: %r" % (y, len(row), row)
        for x, ch in enumerate(row):
            px[x, y] = rgba(pal[ch])
    return img


ICONS = {
    # --- the four pieces (Mk I look: white hull, green seams, cyan glass) ---
    "suit_helmet": (
        "................",
        "....kkkkkkkk....",
        "...kwwwwwwllk...",
        "..kwwwwwwwwllk..",
        "..kwkkkkkkkklk..",
        "..kkCCcnnnnnkk..",
        "..kkCnnnnnnnkk..",
        "..kknnnnnnnckk..",
        "..kwkkkkkkkklk..",
        "..kwwwwwwwllmk..",
        "..kggggggggggk..",
        "...kmllllllmk...",
        "...kdmmmmmmdk...",
        "....kkkkkkkk....",
        "................",
        "................"),
    "suit_chestplate": (
        "................",
        "..kkk......kkk..",
        ".kwwlk....kwwlk.",
        ".kwwwlkkkkwwwlk.",
        ".kgwwwwwwwwwwgk.",
        ".kkwwlllllllwkk.",
        "..kwlkkkkkklmk..",
        "..kwlkGcykklmk..",
        "..kwlkkkkkklmk..",
        "..kwwllllllmmk..",
        "..kggggggggggk..",
        "..kwwwwwwwwlmk..",
        "..kmlllllllmdk..",
        "..kkkkkkkkkkkk..",
        "................",
        "................"),
    "suit_leggings": (
        "................",
        "..kkkkkkkkkkkk..",
        "..kggggggggggk..",
        "..kwwwwyywwlmk..",
        "..kwwwwkkwwlmk..",
        "..kwwlk..kwlmk..",
        "..kwwlk..kwlmk..",
        "..kgglk..kggmk..",
        "..kwwlk..kwlmk..",
        "..kwwlk..kwlmk..",
        "..kwwlk..kwlmk..",
        "..kmllk..kmldk..",
        "..kmmdk..kmmdk..",
        "..kkkkk..kkkkk..",
        "................",
        "................"),
    "suit_boots": (
        "................",
        "................",
        "................",
        "................",
        ".kkkkk....kkkkk.",
        ".kwwlk....kwwlk.",
        ".kgggk....kgggk.",
        ".kwwlk....kwwlk.",
        ".kwwlk....kwwlk.",
        ".kwwlkk...kwwlkk",
        ".kwwwlmk..kwwwlk",
        ".kmmmmdk..kmmmdk",
        ".kddddkk..kdddkk",
        ".kkkkkk...kkkkk.",
        "................",
        "................"),
    # --- modules ---
    "life_support_tank": (
        "................",
        "......kkkk......",
        ".....kmllmk.....",
        "......kddk......",
        "....kkkkkkkk....",
        "...kwwwwwwllk...",
        "...kwwwwwwllk...",
        "...kcCccccbbk...",
        "...kccccccbbk...",
        "...kwwwwwwllk...",
        "...kwwwwwwllk...",
        "...kwwwwwwllk...",
        "...kwwwwwlllk...",
        "...kmllllllmk...",
        "....kkkkkkkk....",
        "................"),
    "o2_reclaimer": (
        "................",
        "................",
        "...kkkkkkkk.....",
        "..kggggggggk....",
        "..kgGkkkkkggk...",
        "..kgk.cC.kkgk...",
        "..kgk.Cckkkgkkk.",
        "..kgk..kgggggGk.",
        "..kgk...kgggGk..",
        "..kgk....kgGk...",
        "..kgk.....kk....",
        "..kgkkkkkkkk....",
        "..kgGgggggggk...",
        "...kkkkkkkkkk...",
        "................",
        "................"),
    "power_cell": (
        "................",
        "......kkkk......",
        ".....kyYyyk.....",
        "....kkkkkkkk....",
        "....kdmmmmdk....",
        "....kdGGGgdk....",
        "....kdmmmmdk....",
        "....kdGGGgdk....",
        "....kdmmmmdk....",
        "....kdGGGgdk....",
        "....kdmmmmdk....",
        "....kdeeeedk....",
        "....kdmmmmdk....",
        "....kyyyyyyk....",
        "....kkkkkkkk....",
        "................"),
    "solar_skin": (
        "................",
        "................",
        "kkkkkkkkkkkkkkk.",
        "klllllllllllllk.",
        "klCCBkBBBkBBBlk.",
        "klCBBkBBBkBBblk.",
        "klBBbkBBbkBbblk.",
        "klkkkkkkkkkkklk.",
        "klBBBkBBBkBBBlk.",
        "klBBBkBBbkBBblk.",
        "klBbbkBbbkbbblk.",
        "klllllllllllllk.",
        "kkkkkkkkkkkkkkk.",
        "......kyyk......",
        "......kkkk......",
        "................"),
    "kinetic_shield": (
        "................",
        "..kkkkkkkkkkkk..",
        "..kPPPPPPppppk..",
        "..kPpppppppppk..",
        "..kPppCCCCppvk..",
        "..kPpCkkkkCpvk..",
        "..kPpCkcckCpvk..",
        "..kPpCkcckCpvk..",
        "..kPpCkkkkCpvk..",
        "..kPppCCCCppvk..",
        "...kpppppppvk...",
        "....kppppvvk....",
        ".....kppvvk.....",
        "......kvvk......",
        ".......kk.......",
        "................"),
    "jump_jet": (
        "................",
        ".....kkkkkk.....",
        "....kllllmmk....",
        "....kwllmmdk....",
        "....kkkkkkkk....",
        ".....kmlmdk.....",
        "....kkmlmdkk....",
        "...kmllllmmdk...",
        "..kddddddddddk..",
        "...kkOOOOOOkk...",
        "....roOYYOor....",
        "....roOYYOor....",
        ".....roOOor.....",
        "......roor......",
        ".......rr.......",
        "................"),
    "flight_harness": (
        "................",
        "..kk........kk..",
        ".kllk.kkkk.kllk.",
        ".kwmkkllllkkwmk.",
        ".kwmkmmccmmkwmk.",
        ".kwmkkllllkkwmk.",
        ".klmk.kkkk.klmk.",
        ".klmk......klmk.",
        ".kmdk......kmdk.",
        "kddddk....kddddk",
        ".bCCb......bCCb.",
        ".bcCb......bCcb.",
        "..cc........cc..",
        "..c..........c..",
        "................",
        "................"),
    "night_visor": (
        "................",
        "................",
        "................",
        "..kkkkkkkkkkkk..",
        ".kddddddddddddk.",
        ".kdkkkkddkkkkdk.",
        "kmdkGGgkkGGgkdmk",
        "kmdkGgekkGgekdmk",
        "kmdkgeekkgeekdmk",
        ".kdkkkkddkkkkdk.",
        ".kddddkkkkddddk.",
        "..kkkk....kkkk..",
        "................",
        "................",
        "................",
        "................"),
    "survey_scanner": (
        "................",
        ".....kkkkkk.....",
        "...kkyyyyyykk...",
        "..kyynnnnnnyyk..",
        ".kyynnnCnnnnyyk.",
        ".kynncnCnnnnnyk.",
        ".kynnnnCnnGnnyk.",
        ".kynCCCCcccnnyk.",
        ".kynnnnnnnnnnyk.",
        ".kyynGnnnnnnyyk.",
        "..kyynnnnnnyyk..",
        "...kkyyyyyykk...",
        ".....kkkkkk.....",
        "......kddk......",
        "....kddddddk....",
        "....kkkkkkkk...."),
    "spore_filter": (
        "................",
        "................",
        "....kkkkkkkk....",
        "...kmllllllmk...",
        "..kmkkkkkkkkmk..",
        ".kkmkgegegekmkk.",
        "kdkmkegegegkmkdk",
        "kdkmkgegegekmkdk",
        "kdkmkegegegkmkdk",
        ".kkmkgegegekmkk.",
        "..kmkkkkkkkkmk..",
        "...kmddddddmk...",
        "....kkkkkkkk....",
        "................",
        "................",
        "................"),
    "stride_servos": (
        "................",
        "................",
        ".kkkkkkk........",
        ".kllllmkkkkkkk..",
        ".klmmmmllllllmk.",
        ".kmmyddmmmmmmdk.",
        ".kddddmkkkkkkk..",
        ".kkkkkkk........",
        "................",
        "..o....o....o...",
        "..oo...oo...oo..",
        "..ooO..ooO..ooO.",
        "..oo...oo...oo..",
        "..o....o....o...",
        "................",
        "................"),
    "leap_servos": (
        "................",
        ".......GG.......",
        "......GggG......",
        ".....Ggg.gg.....",
        "....Ggg...gg....",
        ".......GG.......",
        "......GggG......",
        ".....Ggg.gg.....",
        "....Ggg...gg....",
        "................",
        "..kkkkkkkkkkkk..",
        "..kllllllllllk..",
        "..kmmyymmyymmk..",
        "...kddddddddk...",
        "....kkkkkkkk....",
        "................"),
    "shock_absorbers": (
        "................",
        "......kkkk......",
        ".....klwwlk.....",
        ".....kl..mk.....",
        ".....kkllkk.....",
        "......klmk......",
        "....kkkkkkkk....",
        "....krrrrrrk....",
        ".....kxxxxk.....",
        "....krrrrrrk....",
        ".....kxxxxk.....",
        "....krrrrrrk....",
        "....kkkkkkkk....",
        ".....kdmmdk.....",
        ".....kkkkkk.....",
        "................"),
    "glide_fins": (
        "................",
        ".kk.............",
        ".kTk.....kk.....",
        ".kTtk....kTk....",
        ".kTttk...kTtk...",
        ".kTtttk..kTttk..",
        ".kTttttk.kTtttk.",
        ".kTtttuuk.kttuk.",
        ".kTttuuck.ktuck.",
        ".ktuuuccCkkuccCk",
        ".kkkkkkkkk.kkkk.",
        "................",
        "................",
        "................",
        "................",
        "................"),
    "hardpoint": (
        "................",
        "..kkkkkkkkkkkk..",
        "..klllllllllmk..",
        "..klykkkkkkymk..",
        "..klkddddddkmk..",
        "..klkd....dkmk..",
        "..klkd....dkmk..",
        "..klkd....dkmk..",
        "..klkd....dkmk..",
        "..klkddddddkmk..",
        "..klykkkkkkymk..",
        "..kmmmmmmmmmdk..",
        "..kkkkkkkkkkkk..",
        "................",
        "................",
        "................"),
}

# Frame plating: one armour plate, re-coloured per frame; the pips count the mark.
PLATING = (
    "................",
    "....kkkkkkkk....",
    "..kkAAAAAAAAkk..",
    ".kAAABBBBBBBBDk.",
    ".kABBBBBBBBBBDk.",
    ".kABSSSSSSSSBDk.",
    ".kABBBBBBBBBBDk.",
    ".kkBBBBBBBBBBkk.",
    "..kABBBBBBBBDk..",
    "..kAB1B2B3B4Dk..",
    "..kkBBBBBBBBkk..",
    "...kABBBBBBDk...",
    "...kkBBBBDDkk...",
    "....kkDDDDkk....",
    "......kkkk......",
    "................")
PLATING_RAMPS = {
    2: dict(A=(232, 124, 60), B=(176, 78, 36), D=(104, 42, 20), S=(255, 190, 76)),
    3: dict(A=(236, 244, 253), B=(188, 206, 226), D=(116, 140, 172), S=(48, 138, 224)),
    4: dict(A=(132, 84, 214), B=(52, 36, 90), D=(20, 14, 36), S=(60, 220, 240)),
}


def gen_plating(mark):
    ramp = PLATING_RAMPS[mark]
    pal = dict(PAL)
    pal.update(ramp)
    for i in range(1, 5):
        pal[str(i)] = ramp["S"] if i <= mark else ramp["D"]
    return icon(PLATING, pal)


# Weaves: a folded fabric swatch; the thread pattern is the same, the dyes differ.
WEAVE_DYES = {
    "thermal_weave": dict(warp=(212, 52, 26), weft=(255, 132, 36), glint=(255, 206, 110), hem=(120, 30, 16)),
    "cryo_weave": dict(warp=(48, 138, 224), weft=(110, 220, 252), glint=(232, 250, 255), hem=(18, 60, 120)),
    "adaptive_weave": dict(warp=(118, 70, 200), weft=(176, 136, 240), glint=(60, 220, 240), hem=(52, 30, 100)),
}


def gen_weave(name):
    dye = WEAVE_DYES[name]
    ink = PAL["k"]
    img = Image.new("RGBA", (16, 16), CLEAR)
    px = img.load()
    rect(px, 1, 2, 14, 13, ink)                 # top sheet outline
    rect(px, 3, 4, 16, 15, ink)                 # folded under-sheet outline
    rect(px, 4, 12, 15, 14, dye["hem"])
    rect(px, 13, 5, 15, 14, dye["hem"])
    for y in range(3, 12):
        for x in range(2, 13):
            d = (x + y) % 4
            c = dye["weft"] if d == 0 else (dye["warp"] if d != 2 else scale(dye["warp"], 0.8))
            if (x - y) % 8 == 0 and d != 0:
                c = dye["glint"]
            px[x, y] = rgba(c)
    for x in range(2, 13):
        px[x, 3] = rgba(mix(px[x, 3], (255, 255, 255), 0.35))   # lit top edge
        px[x, 11] = rgba(dye["hem"])                            # stitched hem
    if name == "adaptive_weave":                # two-way weave: a warm corner and a cold corner
        for (x, y) in ((2, 4), (3, 5), (4, 4), (3, 3)):
            px[x, y] = rgba((255, 132, 36))
        for (x, y) in ((11, 9), (10, 10), (12, 10), (11, 8)):
            px[x, y] = rgba((110, 220, 252))
    return img


# --- blocks -------------------------------------------------------------------------------------------------
STEEL = [(58, 64, 82), (68, 76, 98), (50, 56, 72)]       # blued hull steel (the machine family's body)
STEEL_L = (160, 176, 210)
STEEL_M = (98, 110, 136)
STEEL_D = (28, 32, 44)
CYAN = (60, 200, 230)
CYAN_L = (170, 236, 255)
CYAN_D = (24, 92, 120)
GOLD = (252, 208, 72)
GOLD_D = (150, 110, 30)


def _steel(name, k=1.0):
    img = Image.new("RGBA", (16, 16), CLEAR)
    px = img.load()
    rng = random.Random(seed_for(name))
    _noise(px, (0, 0, 16, 16), STEEL, k, rng)
    return img, px


def gen_fabricator_side():
    """Cabinet side. The model maps it by height: rows 5-6 are the worktop edge, rows 7-15 the cabinet."""
    img, px = _steel("suit_fabricator")
    rect(px, 0, 0, 16, 5, STEEL_D)                      # above the worktop (only the particle sees it)
    _hline(px, 0, 16, 5, STEEL_L)                       # worktop edge
    _hline(px, 0, 16, 6, STEEL_M)
    _hline(px, 0, 16, 7, STEEL_D)                       # shadow under the lip
    _vline(px, 0, 8, 16, STEEL_M)                       # cabinet frame
    _vline(px, 15, 8, 16, STEEL_D)
    rect(px, 2, 9, 9, 14, STEEL_D)                      # drawer recess
    rect(px, 3, 10, 8, 13, (40, 46, 62))
    _hline(px, 4, 7, 11, STEEL_L)                       # drawer handle
    _hline(px, 3, 8, 13, (30, 34, 48))
    rect(px, 10, 9, 14, 11, STEEL_D)                    # status window
    px[11, 9] = rgba(CYAN_L)
    px[12, 9] = rgba(CYAN)
    px[13, 9] = rgba(CYAN_D)
    px[11, 10] = rgba(CYAN)
    px[12, 10] = rgba(CYAN_D)
    px[13, 10] = rgba(CYAN_D)
    for y in (12, 13):                                  # vent slats
        _hline(px, 10, 14, y, STEEL_D if y == 12 else STEEL_M)
    _hline(px, 0, 16, 15, STEEL_D)                      # kick plate
    px[1, 8] = px[14, 8] = rgba(STEEL_L)                # rivets
    return img


def gen_fabricator_top():
    """Worktop from above: steel deck, a dark work mat with cyan registration marks, bolt holes."""
    img, px = _steel("suit_fabricator_top", 1.12)
    rect(px, 0, 0, 16, 1, STEEL_L)
    _vline(px, 0, 0, 16, STEEL_L)
    _hline(px, 0, 16, 15, STEEL_D)
    _vline(px, 15, 0, 16, STEEL_D)
    rect(px, 2, 2, 14, 9, STEEL_D)                      # work mat (the arm reaches over it)
    rect(px, 3, 3, 13, 8, (16, 22, 34))
    for (x, y) in ((3, 3), (4, 3), (3, 4), (12, 3), (11, 3), (12, 4), (3, 7), (4, 7), (3, 6), (12, 7),
                   (11, 7), (12, 6)):
        px[x, y] = rgba(CYAN)                           # corner registration marks
    px[7, 5] = px[8, 5] = rgba(CYAN_D)                  # centre cross
    px[7, 4] = px[8, 6] = rgba(CYAN_D)
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px[x, y] = rgba(STEEL_D)                        # bolt holes
    rect(px, 5, 10, 11, 14, (44, 50, 66))               # arm turret footprint
    return img


def gen_fabricator_arm():
    """Atlas for the rack and the arm. Regions (x0, y0, x1, y1): strut 0,0-4,16; bar 4,0-16,4;
    joint 4,4-10,10; tool 10,4-16,10; forearm 4,10-16,13; tray 4,13-16,16."""
    img, px = _steel("suit_fabricator_arm")
    for y in range(16):                                 # vertical strut: lit left edge, rivets
        px[0, y] = rgba(STEEL_L)
        px[1, y] = rgba(STEEL_M)
        px[2, y] = rgba(STEEL_M)
        px[3, y] = rgba(STEEL_D)
    for y in (2, 7, 12):
        px[1, y] = rgba(STEEL_D)
    rect(px, 4, 0, 16, 1, STEEL_L)                      # horizontal bar
    rect(px, 4, 1, 16, 3, STEEL_M)
    rect(px, 4, 3, 16, 4, STEEL_D)
    for x in (6, 10, 14):
        px[x, 2] = rgba(STEEL_D)
    rect(px, 4, 4, 10, 10, (40, 46, 62))                # joint housing with a gold pivot
    rect(px, 4, 4, 10, 5, STEEL_M)
    rect(px, 4, 9, 10, 10, STEEL_D)
    rect(px, 6, 6, 8, 8, GOLD)
    px[6, 6] = rgba((255, 238, 160))
    px[7, 7] = rgba(GOLD_D)
    rect(px, 10, 4, 16, 10, STEEL_D)                    # tool head: dark body, cyan emitter
    rect(px, 11, 5, 15, 9, (40, 46, 62))
    rect(px, 12, 6, 14, 8, CYAN)
    px[12, 6] = rgba(CYAN_L)
    px[13, 7] = rgba(CYAN_D)
    rect(px, 4, 10, 16, 11, STEEL_L)                    # forearm
    rect(px, 4, 11, 16, 12, STEEL_M)
    rect(px, 4, 12, 16, 13, STEEL_D)
    for x in (5, 8, 11, 14):
        px[x, 11] = rgba(CYAN_D)
    rect(px, 4, 13, 16, 16, (30, 36, 50))               # parts tray
    px[5, 14] = rgba(GOLD)
    px[8, 14] = rgba(CYAN)
    px[11, 14] = rgba(STEEL_L)
    px[14, 14] = rgba(GOLD_D)
    return img


def gen_dock_side():
    """Dock side: rows 0-1 are the rim, rows 2-15 the plinth with its charge band and power port."""
    img, px = _steel("suit_dock")
    _hline(px, 0, 16, 0, STEEL_L)
    _hline(px, 0, 16, 1, STEEL_M)
    _hline(px, 0, 16, 2, STEEL_D)
    rect(px, 1, 4, 15, 6, STEEL_D)                      # charge band: cyan cells
    for x in range(2, 14, 3):
        px[x, 4] = rgba(CYAN_L)
        px[x + 1, 4] = rgba(CYAN)
        px[x, 5] = rgba(CYAN)
        px[x + 1, 5] = rgba(CYAN_D)
    rect(px, 5, 8, 11, 13, STEEL_D)                     # power port
    rect(px, 6, 9, 10, 12, (16, 22, 34))
    px[7, 10] = px[8, 10] = rgba(GOLD)
    px[7, 11] = px[8, 11] = rgba(GOLD_D)
    for x in (2, 13):                                   # side vents
        _vline(px, x, 8, 13, STEEL_D)
        _vline(px, x + (1 if x == 2 else -1), 8, 13, STEEL_M)
    _hline(px, 0, 16, 14, STEEL_M)
    _hline(px, 0, 16, 15, STEEL_D)
    return img


def gen_dock_top():
    """Dock from above (u = x, v = z): steel rim, dark deck, two gold foot contacts, a cyan emitter line."""
    img, px = _steel("suit_dock_top", 1.15)
    rect(px, 0, 0, 16, 1, STEEL_L)
    _vline(px, 0, 0, 16, STEEL_L)
    _hline(px, 0, 16, 15, STEEL_D)
    _vline(px, 15, 0, 16, STEEL_D)
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px[x, y] = rgba(STEEL_D)
    for (x, y) in ((7, 0), (8, 0), (7, 15), (8, 15), (0, 7), (0, 8), (15, 7), (15, 8)):
        px[x, y] = rgba(CYAN)                           # alignment ticks on the rim
    rect(px, 2, 2, 14, 14, (20, 26, 38))                # deck
    rect(px, 2, 2, 14, 3, STEEL_D)
    _vline(px, 2, 2, 14, STEEL_D)
    for (x0, x1) in ((4, 7), (9, 12)):                  # foot contacts
        rect(px, x0, 5, x1, 11, GOLD_D)
        rect(px, x0, 5, x1, 6, GOLD)
        _vline(px, x0, 5, 11, GOLD)
        px[x0 + 1, 7] = px[x0 + 1, 9] = rgba((255, 238, 160))
    _vline(px, 7, 4, 12, CYAN_D)                        # emitter line between the contacts
    _vline(px, 8, 4, 12, CYAN)
    px[8, 6] = px[8, 9] = rgba(CYAN_L)
    for (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
        px[x, y] = rgba(CYAN_D)
    return img


# Models. An element is (name, from, to, {face: (texture, uv or None)}); uv None = the game's automatic
# UV (the face's own position on the 16x16 sheet), which is what keeps the side sheets height-mapped.
ARM = {"strut": (0, 0, 4, 16), "bar": (4, 0, 16, 4), "joint": (4, 4, 10, 10), "tool": (10, 4, 16, 10),
       "forearm": (4, 10, 16, 13), "tray": (4, 13, 16, 16)}
SIDES = ("north", "south", "west", "east", "up", "down")


def _region_faces(frm, to, region):
    """Every face from one atlas region, clipped to the face's own size so nothing stretches."""
    rx0, ry0, rx1, ry1 = ARM[region]
    dx, dy, dz = to[0] - frm[0], to[1] - frm[1], to[2] - frm[2]
    size = {"north": (dx, dy), "south": (dx, dy), "west": (dz, dy), "east": (dz, dy), "up": (dx, dz),
            "down": (dx, dz)}
    faces = {}
    for side in SIDES:
        w, h = size[side]
        faces[side] = ("#arm", [rx0, ry0, min(rx1, rx0 + w), min(ry1, ry0 + h)])
    return faces


def _part(name, frm, to, region):
    return (name, frm, to, _region_faces(frm, to, region))


FABRICATOR_ELEMENTS = [
    ("cabinet", [0, 0, 0], [16, 11, 16], {"north": ("#side", None), "south": ("#side", None),
                                          "west": ("#side", None), "east": ("#side", None),
                                          "up": ("#top", None), "down": ("#side", None)}),
    _part("rack_post_left", [1, 11, 13], [3, 16, 15], "strut"),
    _part("rack_post_right", [13, 11, 13], [15, 16, 15], "strut"),
    _part("rack_bar", [3, 14, 13], [13, 16, 15], "bar"),
    _part("rack_hook_left", [5, 12, 13.5], [6, 14, 14.5], "joint"),
    _part("rack_hook_right", [10, 12, 13.5], [11, 14, 14.5], "joint"),
    _part("arm_turret", [6, 11, 8], [10, 12, 12], "joint"),
    _part("arm_column", [7, 12, 9], [9, 14, 11], "strut"),
    _part("arm_shoulder", [6.5, 13.5, 8.5], [9.5, 15.5, 11.5], "joint"),
    _part("arm_forearm", [7.25, 14, 3.5], [8.75, 15, 8.5], "forearm"),
    _part("arm_wrist", [7, 12.5, 2], [9, 15, 4], "tool"),
    _part("arm_tip", [7.75, 11.5, 2.75], [8.25, 12.5, 3.25], "tool"),
    _part("parts_tray", [11.5, 11, 9], [14.5, 12, 12], "tray"),
    _part("status_lamp", [1.5, 11, 1.5], [2.5, 12.5, 2.5], "tool"),
]
FABRICATOR_TEXTURES = {"particle": "suit_fabricator", "side": "suit_fabricator", "top": "suit_fabricator_top",
                       "arm": "suit_fabricator_arm"}

_DOCK_SIDE = {"north": ("#side", None), "south": ("#side", None), "west": ("#side", None), "east": ("#side", None),
              "up": ("#top", None), "down": ("#side", None)}
_CONTACT = {s: ("#top", [4, 5, 7, 6]) for s in ("north", "south", "west", "east", "down")}
DOCK_ELEMENTS = [
    ("plinth", [0, 0, 0], [16, 14, 16], dict(_DOCK_SIDE)),
    ("rim_north", [0, 14, 0], [16, 16, 2], dict(_DOCK_SIDE)),
    ("rim_south", [0, 14, 14], [16, 16, 16], dict(_DOCK_SIDE)),
    ("rim_west", [0, 14, 2], [2, 16, 14], dict(_DOCK_SIDE)),
    ("rim_east", [14, 14, 2], [16, 16, 14], dict(_DOCK_SIDE)),
    ("deck", [2, 14, 2], [14, 15, 14], dict(_DOCK_SIDE)),
    ("contact_left", [4, 15, 5], [7, 15.5, 11], dict(_CONTACT, up=("#top", None))),
    ("contact_right", [9, 15, 5], [12, 15.5, 11], dict(_CONTACT, up=("#top", None))),
]
DOCK_TEXTURES = {"particle": "suit_dock", "side": "suit_dock", "top": "suit_dock_top"}


def block_model(elements, textures):
    out = []
    for (name, frm, to, faces) in elements:
        fj = {}
        for side in SIDES:
            tex, uv = faces[side]
            fj[side] = {"texture": tex} if uv is None else {"texture": tex, "uv": uv}
        out.append({"name": name, "from": frm, "to": to, "faces": fj})
    return {"parent": "minecraft:block/block",
            "textures": {k: "nerospace:block/" + v for k, v in textures.items()},
            "elements": out}


def _auto_uv(side, frm, to):
    if side in ("north", "south"):
        return [frm[0], 16 - to[1], to[0], 16 - frm[1]]
    if side in ("west", "east"):
        return [frm[2], 16 - to[1], to[2], 16 - frm[1]]
    return [frm[0], frm[2], to[0], to[2]]


def bbmodel(name, elements, textures):
    """A Blockbench (java_block) source for the same elements. Deterministic ids, textures linked by path."""
    order = [k for k in textures if k != "particle"]
    def uid(tag):
        return str(uuid.UUID(hashlib.md5((name + "/" + tag).encode("utf-8")).hexdigest()))
    els, outliner = [], []
    for (ename, frm, to, faces) in elements:
        fj = {}
        for side in SIDES:
            tex, uv = faces[side]
            fj[side] = {"uv": uv if uv is not None else _auto_uv(side, frm, to), "texture": order.index(tex[1:])}
        els.append({"name": ename, "box_uv": False, "rescale": False, "locked": False,
                    "render_order": "default", "allow_mirror_modeling": True, "from": frm, "to": to,
                    "autouv": 0, "color": 0, "origin": [8, 8, 8], "faces": fj, "type": "cube",
                    "uuid": uid(ename)})
        outliner.append(uid(ename))
    texs = []
    for i, key in enumerate(order):
        tname = textures[key]
        texs.append({"path": "", "name": tname + ".png", "folder": "block", "namespace": "nerospace", "id": str(i),
                     "particle": textures.get("particle") == tname, "render_mode": "default",
                     "render_sides": "auto", "frame_time": 1, "frame_order_type": "loop", "frame_order": "",
                     "frame_interpolate": False, "visible": True, "mode": "link", "saved": True,
                     "uuid": uid("texture/" + tname),
                     "relative_path": "../../../common/src/main/resources/assets/nerospace/textures/block/%s.png"
                                      % tname})
    return {"meta": {"format_version": "4.10", "model_format": "java_block", "box_uv": False}, "name": name,
            "model_identifier": "", "visible_box": [1, 1, 0], "variable_placeholders": "",
            "variable_placeholder_buttons": [], "timeline_setups": [], "unhandled_root_fields": {},
            "resolution": {"width": 16, "height": 16}, "elements": els, "outliner": outliner, "textures": texs}


# --- GUI ------------------------------------------------------------------------------------------------------
GUI_ACCENT = (60, 200, 230, 255)        # #3CC8E6, the Fabricator screen's accent
GUI_ACCENT_D = (40, 90, 130, 255)       # #285A82
PANEL_ACCENT = (84, 212, 106, 255)      # #54D46A, the Suit Panel's accent
PANEL_ACCENT_D = (30, 90, 44, 255)      # #1E5A2C

# 8x8 silhouettes for the Fabricator's piece columns (helmet, chest, legs, boots).
PIECE_GLYPHS = (
    (".####...", "######..", "#....#..", "#....#..", "######..", "######..", ".####...", "........"),
    ("##..##..", "######..", "######..", ".####...", ".####...", ".####...", ".####...", "........"),
    ("######..", "######..", "##..##..", "##..##..", "##..##..", "##..##..", "##..##..", "........"),
    ("........", "##..##..", "##..##..", "##..##..", "##..##..", "###.###.", "###.###.", "........"),
)
CHIP_GLYPH = (".#.#.#..", "######..", "#....#..", "#.##.#..", "#.##.#..", "#....#..", "######..", ".#.#.#..")
BOLT_GLYPH = ("...#....", "..##....", ".##.....", "#####...", "..##....", ".##.....", ".#......", "#.......")

# Fabricator layout, panel-relative. The screen (client/SuitFabricatorScreen) and the menu (suit/SuitFabricatorMenu)
# use the same numbers: a standard 176x166 panel, one work well above the player inventory, and inside it the energy
# gauge on the left, the piece and module sockets in the middle and the three-button column on the right (the
# screen draws the buttons; the sheet only rules off their column).
FAB_W, FAB_H = 176, 166
FAB_WELL = (6, 16, 170, 70)             # x0, y0, x1, y1; the "Inventory" label sits under it at y 72
FAB_SLOTS = ((32, 38), (62, 38))        # piece, then module / weave / lining / plating (item origin)
FAB_GAUGE = (12, 30, 8, 36)             # x, y, w, h of the vertical energy trough the screen fills from the bottom
FAB_BUTTONS = (84, 18, 168, 68)         # the button column the screen fills (x 86, w 80, rows at y 20/36/52)


def gen_gui_fabricator():
    img = hull.gen_gui_hull("suit_fabricator", FAB_W, FAB_H, GUI_ACCENT, GUI_ACCENT_D, header=0,
                            wells=(FAB_WELL,), sockets=FAB_SLOTS)
    px = img.load()
    gx, gy, gw, gh = FAB_GAUGE
    rect(px, gx - 1, gy - 1, gx + gw + 1, gy + gh + 1, hull.GUI_INK)        # gauge trough
    rect(px, gx, gy, gx + gw, gy + gh, hull.GUI_TROUGH)
    _vline(px, gx + gw + 1, gy - 1, gy + gh + 1, hull.GUI_SOCKET_HI)
    for i in range(0, gh + 1, gh // 4):                                      # quarter ticks beside it
        px[gx + gw + 2, min(gy + gh - 1, gy + i)] = GUI_ACCENT_D
    hull.stamp(px, gx, gy - 10, BOLT_GLYPH, GUI_ACCENT)                      # the bolt above the gauge
    # what goes where: a helmet above the piece socket, a chip above the module socket, a plus between them
    (ax, ay), (bx, by) = FAB_SLOTS
    hull.stamp(px, ax + 4, ay - 11, PIECE_GLYPHS[0], hull.GUI_RIVET)
    hull.stamp(px, bx + 4, ay - 11, CHIP_GLYPH, hull.GUI_RIVET)
    mx, my = (ax + 16 + bx) // 2, ay + 8
    _hline(px, mx - 3, mx + 4, my, GUI_ACCENT_D)
    _vline(px, mx, my - 3, my + 4, GUI_ACCENT_D)
    # the button column: a recessed rail with an accent rule down its left edge
    cx0, cy0, cx1, cy1 = FAB_BUTTONS
    rect(px, cx0, cy0, cx1, cy1, hull.GUI_TROUGH)
    _hline(px, cx0, cx1, cy0, hull.GUI_INK)
    _vline(px, cx0, cy0, cy1, GUI_ACCENT_D)
    _hline(px, cx0, cx1, cy1 - 1, hull.GUI_SOCKET_HI)
    _vline(px, cx1 - 1, cy0, cy1, hull.GUI_SOCKET_HI)
    return img


# Suit Panel: a 3-slice column. The screen blits the top cap once, the middle as often as it needs, the
# bottom cap once; the middle carries no feature, so it tiles at any height.
PANEL_W = 236
PANEL_TOP = (0, 24)       # v, height
PANEL_MID = (24, 18)
PANEL_BOTTOM = (42, 8)


def gen_gui_panel():
    img = Image.new("RGBA", (256, 64), CLEAR)
    px = img.load()
    rng = random.Random(seed_for("suit_panel"))
    h = PANEL_TOP[1] + PANEL_MID[1] + PANEL_BOTTOM[1]
    for y in range(h):
        for x in range(PANEL_W):
            px[x, y] = rng.choice(hull.GUI_HULL)
    _vline(px, 0, 0, h, PANEL_ACCENT)
    _vline(px, PANEL_W - 1, 0, h, PANEL_ACCENT_D)
    _vline(px, 1, 0, h, hull.GUI_INK)
    _vline(px, PANEL_W - 2, 0, h, hull.GUI_INK)
    _hline(px, 0, PANEL_W, 0, PANEL_ACCENT)
    _hline(px, 1, PANEL_W - 1, 1, hull.GUI_INK)
    rect(px, 2, 2, PANEL_W - 2, 21, hull.GUI_HEADER)                         # header band (the title)
    _hline(px, 2, PANEL_W - 2, 21, PANEL_ACCENT)
    for (rx, ry) in ((3, 3), (PANEL_W - 5, 3)):
        rect(px, rx, ry, rx + 2, ry + 2, hull.GUI_RIVET)
    hull.stamp(px, 8, 7, PIECE_GLYPHS[0], PANEL_ACCENT_D)
    hull.stamp(px, PANEL_W - 14, 7, PIECE_GLYPHS[0], PANEL_ACCENT_D)
    # the well the rows sit in: from under the header to the bottom cap
    y0, y1 = 23, h - 4
    rect(px, 4, y0, PANEL_W - 4, y1, hull.GUI_WELL)
    _vline(px, 4, y0, y1, hull.GUI_INK)
    _vline(px, PANEL_W - 5, y0, y1, hull.GUI_SOCKET_HI)
    _hline(px, 4, PANEL_W - 4, y0, hull.GUI_INK)
    _hline(px, 4, PANEL_W - 4, y1 - 1, hull.GUI_SOCKET_HI)
    _hline(px, 1, PANEL_W - 1, h - 2, hull.GUI_INK)
    _hline(px, 0, PANEL_W, h - 1, PANEL_ACCENT_D)
    return img


# HUD strip: one 8x8 icon per module id, in the order of suit/SuitIds.java, then the "unknown module" cell.
HUD_ORDER = ("life_support_tank", "o2_reclaimer", "power_cell", "solar_skin", "kinetic_shield", "jump_jet",
             "flight_harness", "eva_thrusters", "hardpoint", "tool_link", "night_visor", "survey_scanner",
             "spore_filter", "uplink_visor", "stride_servos", "leap_servos", "shock_absorbers", "mag_clamps",
             "glide_fins", "mag_boots", "manoeuvring_thruster", "rad_gauge", "unknown")
HUD_ICONS = {
    "life_support_tank": ("..mmm...", ".wwwwl..", ".wwwwl..", ".cCccb..", ".wwwwl..", ".wwwwl..", ".wwwwl..",
                          "..lll..."),
    "o2_reclaimer": ("..gggg..", ".g....g.", ".g.cC...", ".g.Cc.gg", ".g....gg", ".g...ggg", "..gggg..",
                     "........"),
    "power_cell": ("...yy...", "..mmmm..", "..mGGm..", "..mmmm..", "..mGGm..", "..mmmm..", "..mGGm..",
                   "..yyyy.."),
    "solar_skin": ("........", "lllllll.", "lCBlBBl.", "lBBlBbl.", "lllllll.", "lBBlBbl.", "lBblbbl.",
                   "lllllll."),
    "kinetic_shield": ("PPPPPPP.", "PpppppP.", "PpCCCpP.", "PpCcCpP.", "PpCCCpP.", ".PpppP..", "..PpP...",
                       "...P...."),
    "jump_jet": ("..llll..", "..wlmm..", "...lm...", "..llmm..", ".dddddd.", "..OYYO..", "..oOOo..",
                 "...oo..."),
    "flight_harness": ("l......l", "wl.ll.lw", "wllcclmw", "wl.ll.lw", "dd....dd", "CC....CC", "c......c",
                       "........"),
    "eva_thrusters": ("...C....", "...c....", "..mlm...", "Ccllwcc.", "..mlm...", "...c....", "...C....",
                      "........"),
    "hardpoint": ("llllllm.", "ly...ym.", "l.....m.", "l.....m.", "l.....m.", "ly...ym.", "mmmmmmm.",
                  "........"),
    "tool_link": ("........", ".yyy....", "y...y...", "y..yyyy.", ".yyy...y", "...y...y", "....yyy.",
                  "........"),
    "night_visor": ("........", "mmmmmmmm", "mGGmmGGm", "mGemmGem", "mmmmmmmm", ".mm..mm.", "........",
                    "........"),
    "survey_scanner": ("..yyyy..", ".y....y.", "y..C...y", "y..C.G.y", "yCCC...y", "y......y", ".y....y.",
                       "..yyyy.."),
    "spore_filter": ("..mmmm..", ".mgegem.", "mgegegem", "megegegm", "mgegegem", ".megegm.", "..mmmm..",
                     "........"),
    "uplink_visor": ("......C.", ".....c.C", "....l.c.", "dddddd..", "dCCcbd..", "dcbbbd..", "dddddd..",
                     "........"),
    "stride_servos": ("........", "o...o...", "oo..oo..", "ooO.ooO.", "oo..oo..", "o...o...", "llllllm.",
                      "........"),
    "leap_servos": ("...GG...", "..GggG..", ".Gg..gG.", "...GG...", "..GggG..", ".Gg..gG.", "........",
                    ".llllll."),
    "shock_absorbers": ("..lwl...", "...l....", ".rrrrr..", "..xxx...", ".rrrrr..", "..xxx...", ".rrrrr..",
                        "..dmd..."),
    "mag_clamps": ("..rrrr..", ".rrrrrr.", ".rr..rr.", ".rr..rr.", ".rr..rr.", ".ww..ww.", "........",
                   "........"),
    "glide_fins": ("T.......", "Tt......", "Ttt..T..", "Tttt.Tt.", "Ttuu.Ttu", "tuucCuuc", "........",
                   "........"),
    "mag_boots": ("..ll....", "..lm....", "..lm....", "..llll..", ".dllllm.", ".dddddd.", ".rr..rr.",
                  "........"),
    "manoeuvring_thruster": ("O......O", ".o....o.", "..lwwl..", "..wmml..", "..wmml..", "..lllm..", ".o....o.",
                             "O......O"),
    "rad_gauge": ("..mmmm..", ".mYkkYm.", "mYYkkYYm", "mkkwwkkm", "mkkYYkkm", ".mkYYkm.", "..mmmm..",
                  "........"),
    "unknown": ("........", "..llll..", ".l....l.", ".....l..", "....l...", "........", "....l...",
                "........"),
}


def gen_gui_hud():
    img = Image.new("RGBA", (8 * len(HUD_ORDER), 8), CLEAR)
    for i, name in enumerate(HUD_ORDER):
        img.alpha_composite(icon(HUD_ICONS[name], size=8), (i * 8, 0))
    return img


# --- output ---------------------------------------------------------------------------------------------------
def save(img, path, force):
    if os.path.exists(path) and not force:
        print("  keep   %s (exists; --force to overwrite)" % os.path.relpath(path, REPO_ROOT))
        return False
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if os.path.basename(os.path.dirname(path)) == "block":
        save_block(img, path, "nerospace")  # the Neroland block style, applied once and marked
    else:
        img.save(path, optimize=False)
    print("  wrote  %s" % os.path.relpath(path, REPO_ROOT))
    return True


def save_json(doc, path, force):
    if os.path.exists(path) and not force:
        print("  keep   %s (exists; --force to overwrite)" % os.path.relpath(path, REPO_ROOT))
        return False
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(doc, fh, indent=2)
        fh.write("\n")
    print("  wrote  %s" % os.path.relpath(path, REPO_ROOT))
    return True


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--force", action="store_true", help="overwrite the suit assets this script owns")
    ap.add_argument("--out", help="render the PNGs into this directory instead of the mod's assets")
    ap.add_argument("--only", help="comma-separated sections: armor, item, block, gui")
    ap.add_argument("--multiloader", "--common", action="store_true", help="accepted for genAssets; always on")
    args = ap.parse_args(argv)
    only = set(args.only.split(",")) if args.only else {"armor", "item", "block", "gui"}
    force = args.force or bool(args.out)
    tex = args.out if args.out else os.path.join(ASSETS, "textures")

    if "armor" in only:
        print("gen_suit_art: worn sheets")
        for frame in FRAMES:
            for name in ((frame, "suit") if frame == "mk1" else (frame,)):
                asset = "suit" if name == "suit" else "suit_" + frame
                save(gen_armor_outer(frame), os.path.join(tex, "entity", "equipment", "humanoid", asset + ".png"),
                     force)
                save(gen_armor_inner(frame),
                     os.path.join(tex, "entity", "equipment", "humanoid_leggings", asset + ".png"), force)
            if not args.out:
                ref = "nerospace:suit_" + frame
                save_json({"layers": {"humanoid": [{"texture": ref}], "humanoid_leggings": [{"texture": ref}]}},
                          os.path.join(ASSETS, "equipment", "suit_%s.json" % frame), force)
    if "item" in only:
        print("gen_suit_art: item icons")
        for name, rows in ICONS.items():
            save(icon(rows), os.path.join(tex, "item", name + ".png"), force)
        for mark in PLATING_RAMPS:
            save(gen_plating(mark), os.path.join(tex, "item", "frame_plating_mk%d.png" % mark), force)
        for name in WEAVE_DYES:
            save(gen_weave(name), os.path.join(tex, "item", name + ".png"), force)
    if "block" in only:
        print("gen_suit_art: blocks")
        for name, fn in (("suit_fabricator", gen_fabricator_side), ("suit_fabricator_top", gen_fabricator_top),
                         ("suit_fabricator_arm", gen_fabricator_arm), ("suit_dock", gen_dock_side),
                         ("suit_dock_top", gen_dock_top)):
            save(fn(), os.path.join(tex, "block", name + ".png"), force)
        if not args.out:
            for name, elements, textures in (("suit_fabricator", FABRICATOR_ELEMENTS, FABRICATOR_TEXTURES),
                                             ("suit_dock", DOCK_ELEMENTS, DOCK_TEXTURES)):
                save_json(block_model(elements, textures), os.path.join(ASSETS, "models", "block", name + ".json"),
                          force)
                save_json({"parent": "nerospace:block/" + name},
                          os.path.join(ASSETS, "models", "item", name + ".json"), force)
                save_json(bbmodel(name, elements, textures), os.path.join(BLOCKBENCH, name + ".bbmodel"), force)
    if "gui" in only:
        print("gen_suit_art: GUI sheets")
        save(gen_gui_fabricator(), os.path.join(tex, "gui", "suit_fabricator.png"), force)
        save(gen_gui_panel(), os.path.join(tex, "gui", "suit_panel.png"), force)
        save(gen_gui_hud(), os.path.join(tex, "gui", "suit_hud.png"), force)
    print("done")
    return 0


if __name__ == "__main__":
    sys.exit(main())
