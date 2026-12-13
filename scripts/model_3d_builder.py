#!/usr/bin/env python3
"""
Apexsions 3D Voxel Model & 64x64 UV Texture Atlas Generator.
Generates vanilla Minecraft 1.21.4 - 26.3 valid Blockbench-style multi-cuboid
JSON models + 64x64 pixel-art multi-tile UV textures for:
  - 6 Roblox Fisch-inspired 3D Custom Fishing Rods (idle + cast)
  - 4 3D Bait Lures & Tackle Crates
  - 36 Distinct 3D Multi-Part Fish Models (with trophy hand scales)
"""

from __future__ import annotations

import hashlib
import io
import json
import random
from typing import Dict, List, Tuple
from PIL import Image

RGBA = Tuple[int, int, int, int]
VALID_ANGLES = {-45, -22.5, 0, 22.5, 45, -45.0, -22.5, 0.0, 22.5, 45.0}


def hex_rgba(hex_str: str, alpha: int = 255) -> RGBA:
    h = hex_str.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


def clamp_col(r: int, g: int, b: int, a: int = 255) -> RGBA:
    return (max(0, min(255, r)), max(0, min(255, g)), max(0, min(255, b)), a)


def mix(c1: RGBA, c2: RGBA, t: float) -> RGBA:
    return clamp_col(
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
        int(c1[3] + (c2[3] - c1[3]) * t),
    )


def shade(c: RGBA, factor: float) -> RGBA:
    return clamp_col(int(c[0] * factor), int(c[1] * factor), int(c[2] * factor), c[3])


def tint(c: RGBA, amt: float) -> RGBA:
    return mix(c, (255, 255, 255, c[3]), amt)


def _img_bytes(img: Image.Image) -> bytes:
    bio = io.BytesIO()
    img.save(bio, format="PNG", optimize=True)
    return bio.getvalue()


# ------------------------------------------------------------------------------
# 4x4 16x16 Swatch Grid (64x64 PNG Atlas -> UV cell = [col*4, row*4, (col+1)*4, (row+1)*4])
# ------------------------------------------------------------------------------
CELL_SCALES = (0, 0)       # Fish top/side dorsal scales
CELL_BELLY = (1, 0)        # Pale ribbed underbelly scales
CELL_FIN = (2, 0)          # Striated translucent-feel fin rays
CELL_DARK = (3, 0)         # Deep outline / back ridge / shadow armor
CELL_EYE = (0, 1)          # Crisp eye + pupil + specular glint + gill arc
CELL_TEETH = (1, 1)        # Jaw serrated ivory teeth on dark gum
CELL_GLOW = (2, 1)         # Luminous faceted gem / lantern / halo
CELL_STRIPE = (3, 1)       # Accent pattern / spots / gold markings
CELL_WOOD = (0, 2)         # Rod shaft wood/carbon grain
CELL_WRAP = (1, 2)         # Rod grip braided wrap
CELL_METAL = (2, 2)        # Gold / Brass / Titanium trim
CELL_CRYSTAL = (3, 2)      # Jewel core / prismatic shard
CELL_WING = (0, 3)         # Feathered angel wing / bone crest
CELL_TACKLE = (1, 3)       # Woven tackle crate / cork
CELL_WORM = (2, 3)         # Segmented bait / glowing core
CELL_GLASS = (3, 3)        # Glass bottle / water highlights


def cell_uv(cell: Tuple[int, int]) -> List[float]:
    c, r = cell
    return [c * 4.0 + 0.1, r * 4.0 + 0.1, (c + 1) * 4.0 - 0.1, (r + 1) * 4.0 - 0.1]


def _paint_tile(atlas: Image.Image, cell: Tuple[int, int], fn):
    px = atlas.load()
    ox, oy = cell[0] * 16, cell[1] * 16
    for y in range(16):
        for x in range(16):
            px[ox + x, oy + y] = fn(x, y)


def build_atlas(
    seed_key: str,
    primary: str,
    belly: str,
    fin: str,
    accent: str,
    glow: str = "#38bdf8",
    eye_col: str = "#fef08a",
) -> bytes:
    """Build a richly shaded 64x64 procedural UV atlas (no flat plastic boxes)."""
    atlas = Image.new("RGBA", (64, 64), (0, 0, 0, 255))
    rng = random.Random(int(hashlib.md5(seed_key.encode()).hexdigest()[:8], 16))
    p = hex_rgba(primary)
    b = hex_rgba(belly)
    f = hex_rgba(fin)
    a = hex_rgba(accent)
    g = hex_rgba(glow)
    eye = hex_rgba(eye_col)
    dark = shade(p, 0.42)

    # Cell (0,0): Staggered overlapping fish/metal scales
    def scales_fn(x, y):
        row = y // 4
        sx = (x + (row % 2) * 2) % 4
        sy = y % 4
        if sy == 3 or sx == 3:
            return shade(p, 0.78)
        if sy == 0 and sx in (1, 2):
            return tint(p, 0.22)
        n = rng.uniform(-0.06, 0.08)
        return tint(p, n) if n > 0 else shade(p, 1.0 + n)

    _paint_tile(atlas, CELL_SCALES, scales_fn)

    # Cell (1,0): Ribbed underbelly
    _paint_tile(atlas, CELL_BELLY, lambda x, y: tint(b, 0.14) if (x % 4 == 0 or y % 4 == 0) else (shade(b, 0.90) if y > 12 else b))

    # Cell (2,0): Ribbed radial fin rays with darker base -> brighter tip
    _paint_tile(atlas, CELL_FIN, lambda x, y: mix(shade(f, 0.68), tint(f, 0.30), x / 15.0) if (y % 3 != 0) else shade(f, 0.52))

    # Cell (3,0): Dark dorsal armor / keel ridge
    _paint_tile(atlas, CELL_DARK, lambda x, y: tint(dark, 0.16) if ((x + y) % 5 == 0) else (shade(dark, 0.85) if y % 4 == 0 else dark))

    # Cell (0,1): Crisp Eye + Specular glint + Gill edge
    def eye_fn(x, y):
        dx, dy = x - 6.5, y - 6.5
        d2 = dx * dx + dy * dy
        if d2 <= 4.5:
            if x in (5, 6) and y in (5, 6):
                return (255, 255, 255, 255)
            return (10, 14, 24, 255)
        if d2 <= 12.0:
            return eye
        if x >= 13 and 3 <= y <= 12:
            return shade(p, 0.55)
        return scales_fn(x, y)

    _paint_tile(atlas, CELL_EYE, eye_fn)

    # Cell (1,1): Jagged ivory shark/monster jaw + crimson gum
    def teeth_fn(x, y):
        if y < 6:
            return (127, 29, 29, 255)
        if (x % 4 in (1, 2)) and y < 12:
            return (248, 250, 252, 255) if y < 10 else (203, 213, 225, 255)
        return (30, 12, 20, 255)

    _paint_tile(atlas, CELL_TEETH, teeth_fn)

    # Cell (2,1): Luminous gem/lantern core
    def glow_fn(x, y):
        dist = abs(x - 7.5) + abs(y - 7.5)
        if dist < 4:
            return tint(g, 0.65)
        if dist < 8:
            return g
        return shade(g, 0.72)

    _paint_tile(atlas, CELL_GLOW, glow_fn)

    # Cell (3,1): Striped / mottled royal markings
    _paint_tile(atlas, CELL_STRIPE, lambda x, y: tint(a, 0.20) if ((x + y) % 6 < 3) else shade(p, 0.85))

    # Cell (0,2): Crafted Rod Shaft grain
    _paint_tile(atlas, CELL_WOOD, lambda x, y: shade(p, 0.80) if (x % 4 == 0 and y % 2 == 0) else (tint(p, 0.14) if x % 4 == 2 else p))

    # Cell (1,2): Diamond braided rod handle grip
    _paint_tile(atlas, CELL_WRAP, lambda x, y: tint(a, 0.25) if (x + y) % 4 == 0 or (x - y) % 4 == 0 else shade(a, 0.68))

    # Cell (2,2): Brushed metal / 24k gold trim
    _paint_tile(atlas, CELL_METAL, lambda x, y: tint(b, 0.45) if abs(x - y) <= 1 else (shade(b, 0.75) if (x + y) > 20 else b))

    # Cell (3,2): Crystalline faceted mineral
    _paint_tile(atlas, CELL_CRYSTAL, lambda x, y: tint(f, 0.48) if (x < 6 and y < 6) else (shade(f, 0.68) if (x > 10 or y > 10) else f))

    # Cell (0,3): Feathered wing / ivory crest
    _paint_tile(atlas, CELL_WING, lambda x, y: (248, 250, 252, 255) if (x + y) % 3 != 0 else (203, 213, 225, 255))

    # Cell (1,3): Woven crate / cork pattern
    _paint_tile(atlas, CELL_TACKLE, lambda x, y: shade(a, 0.74) if (x % 4 == 0 or y % 4 == 0) else tint(a, 0.12))

    # Cell (2,3): Worm / crimson bait ring
    _paint_tile(atlas, CELL_WORM, lambda x, y: shade(g, 0.72) if y % 4 == 0 else tint(g, 0.18))

    # Cell (3,3): Frosted cyan glass rim
    _paint_tile(atlas, CELL_GLASS, lambda x, y: (224, 242, 254, 255) if (x in (0, 15) or y in (0, 15) or abs(x - y) == 10) else (125, 211, 252, 255))

    return _img_bytes(atlas)


def _box(
    frm: Tuple[float, float, float],
    to: Tuple[float, float, float],
    uv_all: Tuple[int, int] = CELL_SCALES,
    faces_uv: Dict[str, Tuple[int, int]] | None = None,
    rot: Tuple[float, str, Tuple[float, float, float]] | None = None,
    shade_flag: bool = True,
) -> dict:
    # Clamp strictly into Mojang vanilla [-16, 32] element cube limits
    c_from = [round(max(-16.0, min(32.0, v)), 3) for v in frm]
    c_to = [round(max(-16.0, min(32.0, v)), 3) for v in to]
    f_map = {}
    default_uv = cell_uv(uv_all)
    for face in ("north", "south", "east", "west", "up", "down"):
        chosen = faces_uv.get(face, uv_all) if faces_uv else uv_all
        f_map[face] = {"uv": cell_uv(chosen) if chosen != uv_all else default_uv, "texture": "#0"}
    el = {"from": c_from, "to": c_to, "shade": shade_flag, "faces": f_map}
    if rot is not None:
        angle, axis, origin = rot
        assert angle in VALID_ANGLES, f"Illegal JSON model angle {angle}; must be in {VALID_ANGLES}"
        assert axis in ("x", "y", "z")
        el["rotation"] = {"angle": angle, "axis": axis, "origin": [round(v, 3) for v in origin]}
    return el


def validate_model_json(doc: dict):
    for i, el in enumerate(doc.get("elements", [])):
        for k in ("from", "to"):
            for v in el[k]:
                assert -16.0 <= v <= 32.0, f"Element {i} {k} out of [-16,32]: {el[k]}"
        if "rotation" in el:
            assert el["rotation"]["angle"] in VALID_ANGLES, f"Invalid rotation angle in element {i}"
    return doc


# ==============================================================================
# 36 FISH ARCHETYPE BUILDERS (Multi-Part Sculpted 3D Voxel Geometries)
# ==============================================================================
def _fish_display(hand_scale: float, hand_y: float = 2.0, gui_scale: float = 0.62) -> dict:
    return {
        "thirdperson_righthand": {
            "rotation": [0, 90, 0],
            "translation": [0, hand_y, 1.5],
            "scale": [hand_scale, hand_scale, hand_scale],
        },
        "thirdperson_lefthand": {
            "rotation": [0, -90, 0],
            "translation": [0, hand_y, 1.5],
            "scale": [hand_scale, hand_scale, hand_scale],
        },
        "firstperson_righthand": {
            "rotation": [5, 75, -10],
            "translation": [2.5, 1.5, 0],
            "scale": [min(1.35, hand_scale * 0.72), min(1.35, hand_scale * 0.72), min(1.35, hand_scale * 0.72)],
        },
        "firstperson_lefthand": {
            "rotation": [5, -75, 10],
            "translation": [2.5, 1.5, 0],
            "scale": [min(1.35, hand_scale * 0.72), min(1.35, hand_scale * 0.72), min(1.35, hand_scale * 0.72)],
        },
        "ground": {
            "rotation": [0, 0, 90],
            "translation": [0, 2.5, 0],
            "scale": [min(1.5, hand_scale * 0.75), min(1.5, hand_scale * 0.75), min(1.5, hand_scale * 0.75)],
        },
        "gui": {
            "rotation": [24, 135, 0],
            "translation": [0, -0.5, 0],
            "scale": [gui_scale, gui_scale, gui_scale],
        },
        "fixed": {
            "rotation": [0, 90, 0],
            "translation": [0, 0, -1],
            "scale": [min(2.2, hand_scale * 0.95), min(2.2, hand_scale * 0.95), min(2.2, hand_scale * 0.95)],
        },
    }


def make_3d_fish_model(tex_name: str, archetype: str, hand_scale: float) -> dict:
    els: List[dict] = []

    if archetype == "shark":
        # Fierce Great White / Megalodon Pup with roaring jaws, high dorsal, forked tail
        # Head upper snout & skull
        els.append(_box((4.5, 7.2, -3.5), (11.5, 12.2, 3.5), CELL_SCALES, {"east": CELL_EYE, "west": CELL_EYE, "down": CELL_TEETH}))
        els.append(_box((5.2, 8.2, -6.5), (10.8, 11.4, -3.5), CELL_SCALES, {"down": CELL_TEETH}))
        # Hinged open lower jaw with serrated ivory teeth
        els.append(_box((5.0, 4.2, -5.0), (11.0, 6.2, 3.2), CELL_BELLY, {"up": CELL_TEETH}, rot=(-22.5, "x", (8, 5.8, 3))))
        # Gills dark ridge & Broad mid torpedo torso
        els.append(_box((3.8, 5.4, 3.5), (12.2, 13.0, 11.5), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_DARK}))
        els.append(_box((4.6, 6.2, 11.5), (11.4, 12.2, 17.5), CELL_SCALES, {"down": CELL_BELLY}))
        els.append(_box((5.8, 7.2, 17.5), (10.2, 11.0, 22.0), CELL_DARK))
        # High Shark Dorsal Fin + Secondary dorsal
        els.append(_box((7.4, 12.6, 5.5), (8.6, 20.5, 11.5), CELL_DARK, rot=(-22.5, "x", (8, 13, 8))))
        els.append(_box((7.6, 11.6, 15.0), (8.4, 14.8, 17.8), CELL_FIN, rot=(-22.5, "x", (8, 12, 16))))
        # Sweeping Pectoral Wing Fins
        els.append(_box((-3.5, 5.6, 5.0), (4.2, 6.8, 10.5), CELL_FIN, rot=(22.5, "z", (4, 6.2, 7.5))))
        els.append(_box((11.8, 5.6, 5.0), (19.5, 6.8, 10.5), CELL_FIN, rot=(-22.5, "z", (12, 6.2, 7.5))))
        # Asymmetric Forked Shark Caudal Tail
        els.append(_box((7.3, 9.5, 20.5), (8.7, 17.8, 25.5), CELL_FIN, rot=(-22.5, "x", (8, 10, 21.5))))
        els.append(_box((7.4, 2.8, 20.5), (8.6, 8.8, 24.5), CELL_FIN, rot=(22.5, "x", (8, 8.5, 21.5))))
        gui_s = 0.48
    elif archetype in ("leviathan", "kraken", "lantern", "dragonet"):
        # Multi-segment undulating S-curve Sea Serpent / Leviathan / Kraken / Lantern
        # Horned Sea Dragon Head
        els.append(_box((4.2, 6.5, -5.5), (11.8, 12.2, 2.5), CELL_DARK, {"east": CELL_EYE, "west": CELL_EYE, "up": CELL_STRIPE}))
        els.append(_box((4.8, 4.2, -5.0), (11.2, 6.2, 2.0), CELL_BELLY, {"up": CELL_TEETH}, rot=(-22.5, "x", (8, 5.5, 1.5))))
        # Crown Horns / Crest
        els.append(_box((3.2, 11.8, -1.5), (4.8, 16.5, 2.5), CELL_GLOW, rot=(-22.5, "x", (4, 12, 0.5))))
        els.append(_box((11.2, 11.8, -1.5), (12.8, 16.5, 2.5), CELL_GLOW, rot=(-22.5, "x", (12, 12, 0.5))))
        # Undulating articulated body coils (shifting left-right + up-down smoothly!)
        els.append(_box((4.6, 6.0, 2.5), (11.4, 11.8, 8.5), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((6.0, 7.2, 8.0), (12.4, 12.4, 14.0), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_DARK}, rot=(22.5, "y", (8, 9, 11))))
        els.append(_box((3.6, 6.2, 13.5), (9.8, 11.2, 19.5), CELL_SCALES, {"down": CELL_BELLY}, rot=(-22.5, "y", (7, 8.5, 16))))
        els.append(_box((5.2, 6.8, 19.0), (10.4, 10.8, 25.0), CELL_DARK, {"up": CELL_GLOW}))
        # Dorsal spines / ribbon fins along coils
        els.append(_box((7.4, 11.5, 3.0), (8.6, 15.8, 8.0), CELL_FIN, rot=(-22.5, "x", (8, 12, 5))))
        els.append(_box((8.6, 12.2, 9.0), (9.8, 16.8, 13.5), CELL_GLOW, rot=(-22.5, "x", (9, 12.5, 11))))
        els.append(_box((6.2, 11.0, 14.5), (7.4, 15.2, 19.0), CELL_FIN, rot=(-22.5, "x", (7, 11.5, 16.5))))
        # Sweeping serpentine fan tail
        els.append(_box((7.3, 4.5, 24.5), (8.7, 13.5, 30.5), CELL_FIN))
        if archetype == "lantern":
            # Deep-sea angler esca stalk curving ahead of snout + bright glowing bulb
            els.append(_box((7.4, 12.0, -7.5), (8.6, 15.5, -2.5), CELL_DARK, rot=(45.0, "x", (8, 12, -3))))
            els.append(_box((6.5, 8.5, -10.5), (9.5, 11.5, -7.5), CELL_GLOW, shade_flag=False))
        elif archetype == "kraken":
            # Writhing side tentacles
            els.append(_box((-0.5, 4.5, 3.5), (4.2, 6.5, 16.5), CELL_STRIPE, rot=(22.5, "y", (4, 5.5, 4))))
            els.append(_box((11.8, 4.5, 3.5), (16.5, 6.5, 16.5), CELL_STRIPE, rot=(-22.5, "y", (12, 5.5, 4))))
        elif archetype == "dragonet":
            # Amethyst crystal dorsal wings
            els.append(_box((-1.5, 8.5, 5.5), (4.5, 12.0, 12.5), CELL_CRYSTAL, rot=(22.5, "z", (4, 9, 8))))
            els.append(_box((11.5, 8.5, 5.5), (17.5, 12.0, 12.5), CELL_CRYSTAL, rot=(-22.5, "z", (12, 9, 8))))
        gui_s = 0.44
    elif archetype == "swordfish":
        # Sleek Swordfish / Bluefin / Arapaima with spear snout or armored plate + tall sail dorsal
        els.append(_box((5.2, 6.2, -1.0), (10.8, 11.5, 4.5), CELL_SCALES, {"east": CELL_EYE, "west": CELL_EYE, "down": CELL_BELLY}))
        els.append(_box((7.2, 8.0, -10.0), (8.8, 9.4, -1.0), CELL_DARK))  # Razor rostrum spear
        els.append(_box((4.4, 5.5, 4.5), (11.6, 12.2, 12.5), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((5.4, 6.4, 12.5), (10.6, 11.0, 18.0), CELL_SCALES, {"down": CELL_BELLY}))
        els.append(_box((6.5, 7.2, 18.0), (9.5, 10.2, 21.5), CELL_DARK))
        # High sweeping dorsal sailfin + scythe pectorals + crescent tail
        els.append(_box((7.5, 11.8, 5.0), (8.5, 19.5, 12.0), CELL_FIN, rot=(-22.5, "x", (8, 12, 8))))
        els.append(_box((0.0, 5.8, 5.5), (4.6, 7.0, 10.0), CELL_FIN, rot=(22.5, "z", (4.5, 6.2, 7.5))))
        els.append(_box((11.4, 5.8, 5.5), (16.0, 7.0, 10.0), CELL_FIN, rot=(-22.5, "z", (11.5, 6.2, 7.5))))
        els.append(_box((7.4, 8.8, 20.5), (8.6, 16.5, 25.0), CELL_FIN, rot=(-22.5, "x", (8, 9, 21.5))))
        els.append(_box((7.4, 2.2, 20.5), (8.6, 8.8, 25.0), CELL_FIN, rot=(22.5, "x", (8, 8.5, 21.5))))
        gui_s = 0.46
    elif archetype in ("royal_koi", "celestial_koi"):
        # Royal Koi with flowing layered veil fins + barbels (+ floating gold halo for Celestial Koi!)
        els.append(_box((5.0, 6.0, 0.0), (11.0, 11.4, 5.5), CELL_STRIPE, {"east": CELL_EYE, "west": CELL_EYE, "down": CELL_BELLY}))
        els.append(_box((4.4, 5.4, 5.5), (11.6, 12.0, 12.5), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((5.4, 6.2, 12.5), (10.6, 10.8, 17.5), CELL_STRIPE, {"down": CELL_BELLY}))
        # Whisker barbels
        els.append(_box((4.2, 5.4, -2.5), (5.0, 6.4, 0.5), CELL_GLOW, rot=(22.5, "y", (4.8, 6.0, 0))))
        els.append(_box((11.0, 5.4, -2.5), (11.8, 6.4, 0.5), CELL_GLOW, rot=(-22.5, "y", (11.2, 6.0, 0))))
        # Flowing veil dorsal + wide graceful pectorals + double veil ribbon tail
        els.append(_box((7.5, 11.8, 5.5), (8.5, 16.2, 14.5), CELL_FIN, rot=(-22.5, "x", (8, 12, 8))))
        els.append(_box((0.0, 5.4, 5.5), (4.6, 6.6, 11.5), CELL_FIN, rot=(22.5, "z", (4.5, 6.0, 7.5))))
        els.append(_box((11.4, 5.4, 5.5), (16.0, 6.6, 11.5), CELL_FIN, rot=(-22.5, "z", (11.5, 6.0, 7.5))))
        els.append(_box((6.5, 7.2, 17.0), (9.5, 14.8, 25.0), CELL_FIN, rot=(-22.5, "x", (8, 8.5, 17.5))))
        els.append(_box((6.5, 2.5, 17.0), (9.5, 9.0, 25.0), CELL_FIN, rot=(22.5, "x", (8, 8.2, 17.5))))
        if archetype == "celestial_koi":
            # Floating golden Halo crown above head
            els.append(_box((4.5, 14.5, 0.5), (11.5, 15.8, 2.0), CELL_METAL, shade_flag=False))
            els.append(_box((4.5, 14.5, 5.5), (11.5, 15.8, 7.0), CELL_METAL, shade_flag=False))
            els.append(_box((4.5, 14.5, 2.0), (6.0, 15.8, 5.5), CELL_METAL, shade_flag=False))
            els.append(_box((10.0, 14.5, 2.0), (11.5, 15.8, 5.5), CELL_METAL, shade_flag=False))
        gui_s = 0.52
    elif archetype == "ray":
        # Golden Stingray wide manta wings + barbed whip tail
        els.append(_box((5.2, 6.5, 0.5), (10.8, 9.8, 13.5), CELL_SCALES, {"east": CELL_EYE, "west": CELL_EYE, "down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((-2.5, 7.0, 2.5), (5.5, 8.4, 12.0), CELL_FIN, {"up": CELL_STRIPE}, rot=(22.5, "y", (5.2, 7.6, 5))))
        els.append(_box((10.5, 7.0, 2.5), (18.5, 8.4, 12.0), CELL_FIN, {"up": CELL_STRIPE}, rot=(-22.5, "y", (10.8, 7.6, 5))))
        els.append(_box((7.3, 7.3, 13.5), (8.7, 8.5, 27.5), CELL_DARK))  # Whip tail
        els.append(_box((7.0, 7.6, 20.5), (9.0, 8.8, 23.0), CELL_GLOW))  # Poison barb
        gui_s = 0.52
    elif archetype == "puffer":
        # Spined Porcupinefish round armored sphere with jutting 3D spines
        els.append(_box((3.5, 4.0, 3.5), (12.5, 12.8, 13.5), CELL_SCALES, {"east": CELL_EYE, "west": CELL_EYE, "down": CELL_BELLY}))
        els.append(_box((5.2, 6.0, 1.5), (10.8, 10.5, 3.5), CELL_STRIPE, {"east": CELL_EYE, "west": CELL_EYE}))
        els.append(_box((7.4, 7.0, 13.5), (8.6, 10.5, 18.0), CELL_FIN))
        # Protruding spines on all 4 sides
        for sx, sy, sz in [(2.0, 9.5, 6.5), (12.5, 9.5, 6.5), (2.0, 6.0, 10.5), (12.5, 6.0, 10.5)]:
            els.append(_box((sx, sy, sz), (sx + 1.8, sy + 1.2, sz + 1.2), CELL_WING))
        for tx, ty, tz in [(5.5, 12.8, 6.0), (9.5, 12.8, 9.5), (6.5, 2.2, 8.0), (9.5, 2.2, 6.0)]:
            els.append(_box((tx, ty, tz), (tx + 1.2, ty + 2.0, tz + 1.2), CELL_WING))
        gui_s = 0.65
    elif archetype == "squid":
        # Sculpted Cephalopod Mantle + Diamond Fins + 2 Large Glowing Eyes + 6 Trailing 3D Tentacles
        # Tapered mantle apex -> sculpted bulging hood -> rim collar
        els.append(_box((6.4, 7.6, -9.0), (9.6, 10.8, -5.5), CELL_DARK, {"up": CELL_STRIPE, "down": CELL_BELLY}))
        els.append(_box((5.2, 6.6, -5.5), (10.8, 12.0, -0.5), CELL_SCALES, {"up": CELL_STRIPE, "down": CELL_BELLY}))
        els.append(_box((4.4, 5.8, -0.5), (11.6, 12.6, 6.5), CELL_SCALES, {"up": CELL_STRIPE, "down": CELL_BELLY, "north": CELL_DARK}))
        els.append(_box((4.0, 5.4, 6.0), (12.0, 12.2, 8.2), CELL_DARK, {"up": CELL_STRIPE, "down": CELL_BELLY}))
        # Twin diamond arrow mantle fins near apex + luminous dorsal bioluminescence
        els.append(_box((-0.5, 8.6, -6.5), (5.6, 9.8, -0.5), CELL_FIN, {"up": CELL_STRIPE}, rot=(22.5, "y", (5.4, 9.2, -5.0))))
        els.append(_box((10.4, 8.6, -6.5), (16.5, 9.8, -0.5), CELL_FIN, {"up": CELL_STRIPE}, rot=(-22.5, "y", (10.6, 9.2, -5.0))))
        els.append(_box((6.8, 12.4, -3.5), (9.2, 13.4, 4.5), CELL_GLOW, shade_flag=False))
        # Head collar + beak mouth + 2 Large Glowing 3D Eyes
        els.append(_box((4.8, 5.8, 8.0), (11.2, 11.4, 12.6), CELL_DARK, {"up": CELL_STRIPE, "down": CELL_BELLY}))
        els.append(_box((6.8, 5.2, 11.5), (9.2, 6.8, 13.4), CELL_TEETH))
        els.append(_box((3.4, 7.0, 8.6), (5.2, 10.6, 12.2), CELL_DARK, {"west": CELL_EYE}))
        els.append(_box((3.0, 7.6, 9.2), (3.8, 10.0, 11.6), CELL_GLOW, {"west": CELL_EYE}, shade_flag=False))
        els.append(_box((10.8, 7.0, 8.6), (12.6, 10.6, 12.2), CELL_DARK, {"east": CELL_EYE}))
        els.append(_box((12.2, 7.6, 9.2), (13.0, 10.0, 11.6), CELL_GLOW, {"east": CELL_EYE}, shade_flag=False))
        # 6 Trailing 3D Tentacles fanning in a 3D hexagonal bouquet (+ glowing hunting clubs)
        els.append(_box((3.8, 7.4, 12.2), (5.4, 9.0, 25.0), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}, rot=(22.5, "y", (5.2, 8.2, 12.5))))
        els.append(_box((10.6, 7.4, 12.2), (12.2, 9.0, 25.0), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}, rot=(-22.5, "y", (10.8, 8.2, 12.5))))
        els.append(_box((5.6, 9.4, 12.2), (7.2, 11.0, 24.5), CELL_STRIPE, {"down": CELL_BELLY}, rot=(22.5, "x", (6.5, 10.2, 12.5))))
        els.append(_box((8.8, 9.4, 12.2), (10.4, 11.0, 24.5), CELL_STRIPE, {"down": CELL_BELLY}, rot=(22.5, "x", (9.5, 10.2, 12.5))))
        els.append(_box((5.6, 6.0, 12.2), (7.2, 7.6, 26.5), CELL_SCALES, {"down": CELL_GLOW, "up": CELL_STRIPE}, rot=(-22.5, "x", (6.5, 6.8, 12.5))))
        els.append(_box((5.2, 5.6, 26.0), (7.6, 8.0, 29.5), CELL_GLOW, {"up": CELL_STRIPE}, rot=(-22.5, "x", (6.5, 6.8, 12.5)), shade_flag=False))
        els.append(_box((8.8, 6.0, 12.2), (10.4, 7.6, 26.5), CELL_SCALES, {"down": CELL_GLOW, "up": CELL_STRIPE}, rot=(-22.5, "x", (9.5, 6.8, 12.5))))
        els.append(_box((8.4, 5.6, 26.0), (10.8, 8.0, 29.5), CELL_GLOW, {"up": CELL_STRIPE}, rot=(-22.5, "x", (9.5, 6.8, 12.5)), shade_flag=False))
        gui_s = 0.44
    elif archetype == "hammerhead":
        # Fierce Shark Body + Unmistakable Wide T-Shaped Cephalofoil Hammerhead Bar with Outer-Tip Eyes
        els.append(_box((5.4, 7.2, -2.5), (10.6, 11.4, 3.5), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_DARK}))
        els.append(_box((-4.0, 8.0, -6.8), (20.0, 10.6, -2.2), CELL_SCALES, {"up": CELL_DARK, "down": CELL_BELLY, "north": CELL_STRIPE}))
        # Outer cephalofoil hammer tips with lateral eyes
        els.append(_box((-5.6, 7.8, -6.4), (-3.8, 10.8, -2.6), CELL_DARK, {"west": CELL_EYE, "north": CELL_EYE, "down": CELL_BELLY}))
        els.append(_box((-6.0, 8.4, -5.6), (-5.4, 10.2, -3.4), CELL_EYE, {"west": CELL_EYE}))
        els.append(_box((19.8, 7.8, -6.4), (21.6, 10.8, -2.6), CELL_DARK, {"east": CELL_EYE, "north": CELL_EYE, "down": CELL_BELLY}))
        els.append(_box((21.4, 8.4, -5.6), (22.0, 10.2, -3.4), CELL_EYE, {"east": CELL_EYE}))
        # Underslung serrated jaw
        els.append(_box((5.4, 6.2, -3.2), (10.6, 7.4, 2.8), CELL_TEETH))
        els.append(_box((5.6, 4.4, -2.8), (10.4, 6.2, 3.0), CELL_BELLY, {"up": CELL_TEETH}, rot=(-22.5, "x", (8.0, 5.8, 2.8))))
        # Muscular shark torso + tall sickle dorsal + sweeping pectorals + forked tail
        els.append(_box((4.0, 5.6, 3.5), (12.0, 13.0, 11.5), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_DARK}))
        els.append(_box((4.8, 6.4, 11.5), (11.2, 12.0, 17.5), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((6.0, 7.4, 17.5), (10.0, 10.8, 22.5), CELL_DARK, {"down": CELL_BELLY}))
        els.append(_box((7.4, 12.6, 5.0), (8.6, 21.8, 11.0), CELL_DARK, {"east": CELL_FIN, "west": CELL_FIN}, rot=(-22.5, "x", (8.0, 12.8, 7.5))))
        els.append(_box((7.6, 11.4, 15.2), (8.4, 14.8, 18.0), CELL_FIN, rot=(-22.5, "x", (8.0, 11.8, 16.5))))
        els.append(_box((-3.2, 5.6, 5.2), (4.4, 6.8, 10.6), CELL_FIN, {"up": CELL_DARK}, rot=(22.5, "z", (4.2, 6.2, 7.8))))
        els.append(_box((11.6, 5.6, 5.2), (19.2, 6.8, 10.6), CELL_FIN, {"up": CELL_DARK}, rot=(-22.5, "z", (11.8, 6.2, 7.8))))
        els.append(_box((7.3, 9.6, 21.0), (8.7, 19.2, 26.2), CELL_FIN, {"up": CELL_DARK}, rot=(-22.5, "x", (8.0, 10.0, 22.0))))
        els.append(_box((7.4, 3.0, 21.0), (8.6, 8.8, 24.8), CELL_FIN, rot=(22.5, "x", (8.0, 8.5, 22.0))))
        gui_s = 0.44
    elif archetype == "narwhal":
        # Sleek Glacial Whale Body + Long Spiraling Crystalline Horn Spear (-Z) + Horizontal Flukes
        # Spiraling crystalline horn spear protruding forward
        els.append(_box((7.0, 8.4, -3.5), (9.0, 10.4, -1.0), CELL_METAL, shade_flag=False))
        els.append(_box((7.2, 8.6, -7.2), (8.8, 10.2, -3.2), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.35, 8.75, -10.8), (8.65, 10.05, -6.8), CELL_GLOW, {"north": CELL_CRYSTAL}, rot=(45.0, "z", (8.0, 9.4, -8.8)), shade_flag=False))
        els.append(_box((7.5, 8.9, -13.6), (8.5, 9.9, -10.4), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.65, 9.05, -15.6), (8.35, 9.75, -13.2), CELL_GLOW, rot=(45.0, "z", (8.0, 9.4, -14.4)), shade_flag=False))
        # Rounded whale melon head + smooth whale torso + frost dorsal ridge
        els.append(_box((4.6, 6.2, -1.5), (11.4, 12.6, 5.2), CELL_SCALES, {"east": CELL_EYE, "west": CELL_EYE, "down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((5.2, 5.4, -1.2), (10.8, 6.6, 5.0), CELL_BELLY))
        els.append(_box((3.8, 5.2, 5.2), (12.2, 13.4, 14.0), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((7.2, 13.0, 7.0), (8.8, 14.4, 14.5), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((4.8, 6.0, 14.0), (11.2, 12.0, 20.0), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((6.0, 7.0, 20.0), (10.0, 10.6, 25.0), CELL_DARK, {"down": CELL_BELLY}))
        # Curved whale flippers + horizontal butterfly whale tail flukes
        els.append(_box((0.0, 5.8, 5.8), (4.4, 7.0, 10.5), CELL_FIN, {"up": CELL_DARK}, rot=(22.5, "z", (4.2, 6.4, 8.0))))
        els.append(_box((11.6, 5.8, 5.8), (16.0, 7.0, 10.5), CELL_FIN, {"up": CELL_DARK}, rot=(-22.5, "z", (11.8, 6.4, 8.0))))
        els.append(_box((0.8, 8.0, 23.8), (8.0, 9.4, 29.4), CELL_FIN, {"up": CELL_CRYSTAL, "down": CELL_BELLY}, rot=(22.5, "y", (7.8, 8.7, 25.0))))
        els.append(_box((8.0, 8.0, 23.8), (15.2, 9.4, 29.4), CELL_FIN, {"up": CELL_CRYSTAL, "down": CELL_BELLY}, rot=(-22.5, "y", (8.2, 8.7, 25.0))))
        gui_s = 0.42
    elif archetype == "eel":
        # Elongated Undulating Glowing Electric Serpent Body with Dorsal Crackling Lightning Fins
        els.append(_box((5.8, 7.2, -8.5), (10.2, 10.8, -1.5), CELL_DARK, {"east": CELL_EYE, "west": CELL_EYE, "up": CELL_STRIPE}))
        els.append(_box((6.1, 5.5, -8.0), (9.9, 7.0, -2.0), CELL_BELLY, {"up": CELL_TEETH}, rot=(-22.5, "x", (8.0, 6.8, -2.2))))
        els.append(_box((5.2, 7.8, -5.0), (5.9, 9.2, -1.5), CELL_GLOW, shade_flag=False))
        els.append(_box((10.1, 7.8, -5.0), (10.8, 9.2, -1.5), CELL_GLOW, shade_flag=False))
        # Sinusoidal undulating 5-coil electric serpent torso
        els.append(_box((6.0, 6.8, -1.8), (10.4, 10.8, 4.4), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}, rot=(22.5, "y", (8.0, 8.8, 1.0))))
        els.append(_box((5.0, 7.4, 4.0), (9.4, 11.4, 10.6), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_DARK}, rot=(-22.5, "y", (7.2, 9.4, 7.2))))
        els.append(_box((6.6, 6.6, 10.2), (10.8, 10.4, 16.8), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}, rot=(22.5, "y", (8.6, 8.5, 13.5))))
        els.append(_box((5.6, 7.2, 16.4), (9.4, 10.6, 22.8), CELL_DARK, {"down": CELL_BELLY, "up": CELL_STRIPE}, rot=(-22.5, "y", (7.5, 8.9, 19.6))))
        els.append(_box((6.6, 7.5, 22.4), (9.2, 10.1, 29.8), CELL_FIN, {"up": CELL_GLOW}, rot=(22.5, "y", (7.9, 8.8, 25.0))))
        # Crackling dorsal lightning fins + ventral electric ribbon + side spark arcs
        els.append(_box((7.6, 10.6, -0.5), (8.4, 15.0, 3.5), CELL_GLOW, rot=(-22.5, "x", (8.0, 10.8, 1.5)), shade_flag=False))
        els.append(_box((6.6, 11.2, 5.2), (7.4, 16.2, 9.6), CELL_GLOW, rot=(22.5, "x", (7.0, 11.4, 7.4)), shade_flag=False))
        els.append(_box((8.2, 10.2, 11.4), (9.0, 15.2, 15.8), CELL_GLOW, rot=(-22.5, "x", (8.6, 10.4, 13.6)), shade_flag=False))
        els.append(_box((7.0, 10.4, 17.5), (7.8, 14.4, 21.8), CELL_GLOW, rot=(22.5, "x", (7.4, 10.6, 19.6)), shade_flag=False))
        els.append(_box((7.4, 4.6, 4.0), (8.6, 7.2, 15.5), CELL_FIN, {"down": CELL_GLOW}))
        els.append(_box((7.5, 5.2, 15.5), (8.5, 7.6, 26.0), CELL_GLOW, shade_flag=False))
        els.append(_box((3.4, 8.8, 6.2), (5.0, 10.0, 8.8), CELL_GLOW, rot=(45.0, "z", (4.2, 9.4, 7.5)), shade_flag=False))
        els.append(_box((11.0, 8.0, 12.2), (12.6, 9.2, 14.8), CELL_GLOW, rot=(-45.0, "z", (11.8, 8.6, 13.5)), shade_flag=False))
        gui_s = 0.43
    elif archetype == "barracuda":
        # Razor-Slender Predatory Pike/Barracuda with Jutting Underbite Jaw & Forked Swift Tail
        els.append(_box((6.1, 8.0, -8.5), (9.9, 10.4, -1.5), CELL_SCALES, {"down": CELL_TEETH, "up": CELL_DARK}))
        els.append(_box((6.3, 6.4, -10.2), (9.7, 7.9, -1.5), CELL_BELLY, {"up": CELL_TEETH}))
        els.append(_box((5.6, 6.8, -1.5), (10.4, 11.2, 4.0), CELL_SCALES, {"east": CELL_EYE, "west": CELL_EYE, "down": CELL_BELLY, "up": CELL_DARK}))
        els.append(_box((5.4, 6.6, 4.0), (10.6, 11.4, 13.0), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((6.0, 7.2, 13.0), (10.0, 10.8, 20.5), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((6.8, 7.9, 20.5), (9.2, 10.1, 24.5), CELL_DARK))
        # Dual rear-set dorsal & anal fins + swept scythe pectorals + deeply forked swift V-tail
        els.append(_box((7.6, 11.2, 6.5), (8.4, 14.4, 10.8), CELL_FIN, rot=(-22.5, "x", (8.0, 11.4, 8.5))))
        els.append(_box((7.6, 10.6, 14.8), (8.4, 14.0, 19.2), CELL_FIN, {"up": CELL_GLOW}, rot=(-22.5, "x", (8.0, 10.8, 17.0))))
        els.append(_box((7.6, 4.4, 14.8), (8.4, 7.4, 19.2), CELL_FIN, rot=(22.5, "x", (8.0, 7.2, 17.0))))
        els.append(_box((1.8, 6.8, 4.8), (5.6, 7.7, 8.8), CELL_FIN, rot=(22.5, "z", (5.4, 7.2, 6.8))))
        els.append(_box((10.4, 6.8, 4.8), (14.2, 7.7, 8.8), CELL_FIN, rot=(-22.5, "z", (10.6, 7.2, 6.8))))
        els.append(_box((7.5, 9.2, 23.2), (8.5, 16.4, 28.4), CELL_FIN, {"up": CELL_GLOW}, rot=(-45.0, "x", (8.0, 9.5, 24.0))))
        els.append(_box((7.5, 1.8, 23.2), (8.5, 8.8, 28.4), CELL_FIN, {"down": CELL_GLOW}, rot=(45.0, "x", (8.0, 8.5, 24.0))))
        gui_s = 0.45
    elif archetype == "goliath":
        # Massive Chunky Royal Napoleon Wrasse / Ancient Coelacanth with Forehead Hump & Armored Lobe Fins
        els.append(_box((4.4, 10.8, -5.2), (11.6, 15.8, 3.2), CELL_STRIPE, {"up": CELL_DARK, "north": CELL_STRIPE}))
        els.append(_box((3.8, 5.2, -4.5), (12.2, 11.4, 3.8), CELL_SCALES, {"east": CELL_EYE, "west": CELL_EYE, "down": CELL_BELLY}))
        els.append(_box((5.0, 5.8, -6.8), (11.0, 8.8, -4.4), CELL_BELLY, {"up": CELL_STRIPE, "north": CELL_DARK}))
        els.append(_box((3.0, 3.8, 3.8), (13.0, 14.6, 13.0), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_DARK}))
        els.append(_box((5.2, 14.2, 3.2), (10.8, 15.6, 12.2), CELL_DARK, {"up": CELL_STRIPE}))
        els.append(_box((4.0, 4.8, 13.0), (12.0, 13.4, 19.5), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((5.4, 6.2, 19.5), (10.6, 11.8, 24.0), CELL_DARK, {"up": CELL_STRIPE, "down": CELL_BELLY}))
        # Long royal dorsal crest + armored lobe pectorals + pelvic/anal lobes + 3-tier diphycercal tail
        els.append(_box((7.2, 14.8, 5.5), (8.8, 19.4, 16.5), CELL_FIN, {"up": CELL_GLOW}, rot=(-22.5, "x", (8.0, 15.0, 10.0))))
        els.append(_box((1.4, 6.0, 4.8), (3.4, 8.2, 8.2), CELL_DARK, rot=(22.5, "z", (3.2, 7.0, 6.5))))
        els.append(_box((-2.2, 5.2, 5.0), (2.0, 8.4, 11.2), CELL_FIN, {"up": CELL_STRIPE}, rot=(22.5, "z", (3.2, 7.0, 6.5))))
        els.append(_box((12.6, 6.0, 4.8), (14.6, 8.2, 8.2), CELL_DARK, rot=(-22.5, "z", (12.8, 7.0, 6.5))))
        els.append(_box((14.0, 5.2, 5.0), (18.2, 8.4, 11.2), CELL_FIN, {"up": CELL_STRIPE}, rot=(-22.5, "z", (12.8, 7.0, 6.5))))
        els.append(_box((4.2, 1.8, 9.5), (5.8, 4.6, 14.5), CELL_FIN, {"down": CELL_DARK}, rot=(22.5, "z", (5.0, 4.2, 12.0))))
        els.append(_box((10.2, 1.8, 9.5), (11.8, 4.6, 14.5), CELL_FIN, {"down": CELL_DARK}, rot=(-22.5, "z", (11.0, 4.2, 12.0))))
        els.append(_box((7.2, 2.2, 15.2), (8.8, 6.2, 20.4), CELL_FIN, rot=(22.5, "x", (8.0, 5.6, 17.5))))
        els.append(_box((7.1, 9.2, 23.2), (8.9, 15.8, 29.0), CELL_FIN, {"up": CELL_STRIPE}, rot=(-22.5, "x", (8.0, 9.5, 24.0))))
        els.append(_box((7.0, 7.4, 23.6), (9.0, 10.6, 30.2), CELL_STRIPE, {"east": CELL_GLOW, "west": CELL_GLOW}))
        els.append(_box((7.1, 2.6, 23.2), (8.9, 8.8, 29.0), CELL_FIN, {"down": CELL_STRIPE}, rot=(22.5, "x", (8.0, 8.5, 24.0))))
        gui_s = 0.44
    else:
        # Crisp multi-part Reef/River fish + optional catfish barbels
        els.append(_box((5.5, 6.0, 2.0), (10.5, 10.8, 6.5), CELL_SCALES, {"east": CELL_EYE, "west": CELL_EYE, "down": CELL_BELLY}))
        els.append(_box((5.0, 5.5, 6.5), (11.0, 11.4, 12.5), CELL_SCALES, {"down": CELL_BELLY, "up": CELL_STRIPE}))
        els.append(_box((6.2, 6.4, 12.5), (9.8, 10.2, 16.5), CELL_STRIPE))
        els.append(_box((7.5, 11.2, 6.5), (8.5, 14.5, 11.8), CELL_FIN, rot=(-22.5, "x", (8, 11.4, 7))))
        els.append(_box((2.0, 6.2, 6.8), (5.2, 7.2, 10.0), CELL_FIN, rot=(22.5, "z", (5, 6.6, 8))))
        els.append(_box((10.8, 6.2, 6.8), (14.0, 7.2, 10.0), CELL_FIN, rot=(-22.5, "z", (11, 6.6, 8))))
        els.append(_box((7.4, 5.2, 16.2), (8.6, 11.4, 21.0), CELL_FIN))
        if archetype == "catfish":
            els.append(_box((3.2, 5.4, 0.5), (5.5, 6.2, 2.5), CELL_GLOW, rot=(22.5, "y", (5.5, 5.8, 2))))
            els.append(_box((10.5, 5.4, 0.5), (12.8, 6.2, 2.5), CELL_GLOW, rot=(-22.5, "y", (10.5, 5.8, 2))))
        gui_s = 0.66

    doc = {
        "texture_size": [64, 64],
        "textures": {"0": f"apexsions:item/{tex_name}", "particle": f"apexsions:item/{tex_name}"},
        "elements": els,
        "display": _fish_display(hand_scale, hand_y=3.5 if hand_scale >= 2.0 else 1.5, gui_scale=gui_s),
    }
    return validate_model_json(doc)


# ==============================================================================
# 6 ROBLOX FISCH-INSPIRED 3D FISHING RODS (Compact Uncropped First-Person Silhouettes)
# ==============================================================================
def make_3d_rod_model(tex_name: str, style: str, cast: bool = False) -> dict:
    """
    Sculpts 6 unmistakable Roblox Fisch-inspired 3D fishing rods tightly framed within
    y=0..16 so the ENTIRE rod, signature ornament, and cast tip stay visible on screen.
    """
    els: List[dict] = []

    # Compact Handle & Pommel (y=0..4.5, anchored cleanly at hand grip)
    els.append(_box((7.1, -0.4, 7.1), (8.9, 0.8, 8.9), CELL_METAL))            # Pommel cap
    els.append(_box((7.2, 0.8, 7.2), (8.8, 4.4, 8.8), CELL_WRAP))              # Braided grip
    els.append(_box((6.9, 4.4, 6.9), (9.1, 5.4, 9.1), CELL_METAL))             # Foregrip collar

    # Side-mounted 3D Reel Housing
    els.append(_box((6.8, 3.2, 5.2), (9.2, 5.0, 7.2), CELL_METAL))
    els.append(_box((6.3, 3.5, 5.5), (9.7, 4.7, 6.9), CELL_CRYSTAL))

    # Tapered Forward-Arched Shaft (compact y=5.2..15.2 so tip NEVER clips off screen!)
    els.append(_box((7.35, 5.2, 7.35), (8.65, 10.2, 8.65), CELL_WOOD, rot=(-22.5, "x", (8, 5.4, 8.0))))
    els.append(_box((7.5, 9.4, 5.0), (8.5, 14.2, 6.0), CELL_WOOD, rot=(-22.5, "x", (8, 9.6, 5.6))))
    els.append(_box((7.65, 13.0, 2.8), (8.35, 16.5, 3.5), CELL_METAL, rot=(-45.0, "x", (8, 13.4, 3.2))))

    # Eye guides along the curve
    els.append(_box((7.7, 8.8, 5.4), (8.3, 9.5, 6.3), CELL_METAL))
    els.append(_box((7.75, 12.6, 3.2), (8.25, 13.3, 4.1), CELL_METAL))

    # Signature Fisch Geometry placed cleanly in y=5..15 (100% visible in 1st-person + GUI!)
    if style == "trident":
        # Atlantean Trident Rod: wide royal-gold crossbar + 3 sweeping aquamarine trident prongs!
        els.append(_box((3.8, 8.0, 5.2), (12.2, 9.2, 6.4), CELL_METAL, rot=(-22.5, "x", (8, 8.6, 5.8))))
        els.append(_box((6.9, 7.8, 4.8), (9.1, 9.8, 6.8), CELL_CRYSTAL, shade_flag=False))
        # Left, Center, Right sweeping Trident blades
        els.append(_box((3.8, 9.0, 4.2), (5.0, 15.0, 5.4), CELL_METAL, rot=(-22.5, "x", (4.4, 9.0, 4.8))))
        els.append(_box((11.0, 9.0, 4.2), (12.2, 15.0, 5.4), CELL_METAL, rot=(-22.5, "x", (11.6, 9.0, 4.8))))
        els.append(_box((7.3, 9.2, 3.8), (8.7, 16.2, 5.0), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "x", (8, 9.2, 4.4))))
        # Trident side barbs
        els.append(_box((2.8, 12.0, 3.4), (4.0, 13.4, 4.4), CELL_CRYSTAL, rot=(22.5, "z", (4.0, 12.6, 3.9))))
        els.append(_box((12.0, 12.0, 3.4), (13.2, 13.4, 4.4), CELL_CRYSTAL, rot=(-22.5, "z", (12.0, 12.6, 3.9))))
    elif style == "depths":
        # Rod of the Depths: Abyssal spiky obsidian tail + curved bone ribs cradling a HUGE glowing purple Spirit Core!
        els.append(_box((6.5, 4.2, 8.8), (9.5, 5.4, 10.2), CELL_DARK))
        els.append(_box((4.4, 7.0, 5.0), (5.9, 13.0, 6.6), CELL_WING, rot=(22.5, "z", (5.8, 7.4, 5.8))))
        els.append(_box((10.1, 7.0, 5.0), (11.6, 13.0, 6.6), CELL_WING, rot=(-22.5, "z", (10.2, 7.4, 5.8))))
        els.append(_box((5.2, 12.2, 3.8), (6.8, 13.8, 5.4), CELL_WING, rot=(-22.5, "z", (6.0, 13.0, 4.6))))
        els.append(_box((9.2, 12.2, 3.8), (10.8, 13.8, 5.4), CELL_WING, rot=(22.5, "z", (10.0, 13.0, 4.6))))
        els.append(_box((6.4, 9.2, 3.8), (9.6, 12.4, 7.0), CELL_GLOW, shade_flag=False))
    elif style == "destiny":
        # Destiny Rod: Big feathered Angel Wings spreading horizontally + gleaming 24k Gold Halo ring in upper center!
        els.append(_box((1.2, 5.2, 6.6), (7.0, 8.8, 8.0), CELL_WING, rot=(22.5, "z", (7.0, 6.0, 7.3))))
        els.append(_box((9.0, 5.2, 6.6), (14.8, 8.8, 8.0), CELL_WING, rot=(-22.5, "z", (9.0, 6.0, 7.3))))
        els.append(_box((2.4, 8.4, 6.0), (6.6, 10.4, 7.2), CELL_WING, rot=(22.5, "z", (6.6, 8.8, 6.6))))
        els.append(_box((9.4, 8.4, 6.0), (13.6, 10.4, 7.2), CELL_WING, rot=(-22.5, "z", (9.4, 8.8, 6.6))))
        # Golden Halo Ring cleanly encircling upper shaft (y=11.4..12.2)
        els.append(_box((4.6, 11.4, 2.8), (11.4, 12.3, 3.8), CELL_METAL, shade_flag=False))
        els.append(_box((4.6, 11.4, 7.2), (11.4, 12.3, 8.2), CELL_METAL, shade_flag=False))
        els.append(_box((4.6, 11.4, 3.8), (5.6, 12.3, 7.2), CELL_METAL, shade_flag=False))
        els.append(_box((10.4, 11.4, 3.8), (11.4, 12.3, 7.2), CELL_METAL, shade_flag=False))
    elif style == "heavens":
        # Heaven's Rod: Celestial double frost-gold wings + diamond starburst crown + hanging glowing star orb!
        els.append(_box((2.4, 5.4, 6.8), (7.2, 7.4, 8.6), CELL_CRYSTAL, rot=(22.5, "z", (7.0, 6.2, 7.7))))
        els.append(_box((8.8, 5.4, 6.8), (13.6, 7.4, 8.6), CELL_CRYSTAL, rot=(-22.5, "z", (9.0, 6.2, 7.7))))
        els.append(_box((4.8, 12.0, 3.4), (11.2, 13.0, 4.4), CELL_METAL, shade_flag=False))
        els.append(_box((7.1, 13.2, 0.2), (8.9, 15.6, 2.0), CELL_GLOW, shade_flag=False))
        els.append(_box((6.5, 13.8, 0.6), (9.5, 14.8, 1.6), CELL_CRYSTAL, shade_flag=False))
    elif style == "lucky":
        # Fortune Gilded Rod: Oversized 4-leaf Golden Clover emblem & twin coin flanges on mid-shaft!
        els.append(_box((5.0, 6.6, 6.2), (11.0, 8.0, 7.6), CELL_METAL))
        els.append(_box((5.2, 8.2, 5.0), (7.6, 10.6, 6.2), CELL_GLOW, shade_flag=False))
        els.append(_box((8.4, 8.2, 5.0), (10.8, 10.6, 6.2), CELL_GLOW, shade_flag=False))
        els.append(_box((6.6, 9.8, 4.4), (9.4, 12.2, 5.6), CELL_METAL))
        els.append(_box((7.3, 13.4, 1.0), (8.7, 15.0, 2.4), CELL_GLOW, shade_flag=False))
    else:
        # Steady Craft Rod: Large spoked brass wheel reel attached on side of oak grip!
        els.append(_box((5.0, 2.6, 4.6), (6.6, 6.0, 8.0), CELL_METAL))
        els.append(_box((4.6, 3.6, 5.6), (5.2, 5.0, 7.0), CELL_CRYSTAL))
        els.append(_box((7.3, 13.4, 1.2), (8.7, 14.4, 2.6), CELL_METAL))

    # Hanging line + bobber (idle) OR taut shimmering forward cast thread stub (cast)
    if not cast:
        els.append(_box((7.85, 8.8, -0.4), (8.15, 15.0, -0.1), CELL_WING))       # Hanging line
        els.append(_box((7.1, 7.2, -1.1), (8.9, 8.8, 0.7), CELL_GLOW, shade_flag=False))  # Glowing top half
        els.append(_box((7.2, 6.0, -1.0), (8.8, 7.2, 0.6), CELL_WING))           # White lower half
        els.append(_box((7.6, 5.0, -0.5), (8.4, 6.0, 0.1), CELL_METAL))          # Gold hook
    else:
        els.append(_box((7.85, 13.8, -2.5), (8.15, 15.4, 1.2), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "x", (8, 14.8, 1.2))))

    doc = {
        "texture_size": [64, 64],
        "textures": {"0": f"apexsions:item/{tex_name}", "particle": f"apexsions:item/{tex_name}"},
        "elements": els,
        "display": {
            "thirdperson_righthand": {"rotation": [36, 0, 0], "translation": [0, 3.0, 1.5], "scale": [0.95, 0.95, 0.95]},
            "thirdperson_lefthand": {"rotation": [36, 0, 0], "translation": [0, 3.0, 1.5], "scale": [0.95, 0.95, 0.95]},
            "firstperson_righthand": {"rotation": [-12, -10, 12], "translation": [1.8, -0.2, -1.2], "scale": [0.60, 0.60, 0.60]},
            "firstperson_lefthand": {"rotation": [-12, 10, -12], "translation": [1.8, -0.2, -1.2], "scale": [0.60, 0.60, 0.60]},
            "ground": {"rotation": [0, 0, 45], "translation": [0, 3.5, 0], "scale": [0.75, 0.75, 0.75]},
            "gui": {"rotation": [18, 225, -14], "translation": [0.2, -1.2, 0], "scale": [0.74, 0.74, 0.74]},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, -1.5, 0], "scale": [0.85, 0.85, 0.85]},
        },
    }
    return validate_model_json(doc)


# ==============================================================================
# 4 3D BAIT LURES (Tackle Basket, Luminous Jar, Prismarine Magnet, Truffle Orb)
# ==============================================================================
def make_3d_bait_model(tex_name: str, style: str) -> dict:
    els: List[dict] = []
    if style == "crate":
        # Woven tackle basket with segmented wriggling bait inside + brass clasp
        els.append(_box((3.0, 1.0, 3.0), (13.0, 8.0, 13.0), CELL_TACKLE))
        els.append(_box((2.5, 8.0, 2.5), (13.5, 9.8, 13.5), CELL_WOOD))
        els.append(_box((7.0, 6.2, 2.2), (9.0, 9.2, 3.2), CELL_METAL))
        els.append(_box((4.5, 9.8, 5.0), (11.5, 11.8, 7.2), CELL_WORM))
        els.append(_box((5.5, 11.2, 7.5), (10.5, 13.2, 10.0), CELL_WORM, rot=(22.5, "y", (8, 12, 8.5))))
    elif style == "jar":
        # Frosted glass lure jar + cork stopper + glowing coral core inside
        els.append(_box((4.0, 1.0, 4.0), (12.0, 10.5, 12.0), CELL_GLASS))
        els.append(_box((5.2, 2.2, 5.2), (10.8, 8.8, 10.8), CELL_GLOW, shade_flag=False))
        els.append(_box((5.0, 10.5, 5.0), (11.0, 12.0, 11.0), CELL_METAL))
        els.append(_box((5.8, 12.0, 5.8), (10.2, 14.5, 10.2), CELL_TACKLE))
    elif style == "shard":
        # Prismarine magnet crystal cluster with amber glow ring
        els.append(_box((6.0, 1.5, 6.0), (10.0, 13.5, 10.0), CELL_CRYSTAL))
        els.append(_box((3.5, 3.0, 5.5), (6.5, 10.0, 8.5), CELL_CRYSTAL, rot=(22.5, "z", (6.0, 5.0, 7.0))))
        els.append(_box((9.5, 3.0, 7.5), (12.5, 10.5, 10.5), CELL_CRYSTAL, rot=(-22.5, "z", (10.0, 5.0, 9.0))))
        els.append(_box((4.8, 5.5, 4.8), (11.2, 7.2, 11.2), CELL_METAL))
    else:
        # Abyssal Truffle Heart Lure with dark obsidian cradle + glowing pearl sphere
        els.append(_box((5.0, 3.5, 5.0), (11.0, 9.5, 11.0), CELL_GLOW, shade_flag=False))
        els.append(_box((3.5, 1.5, 3.5), (5.5, 11.0, 5.5), CELL_DARK, rot=(22.5, "z", (4.5, 2.0, 4.5))))
        els.append(_box((10.5, 1.5, 3.5), (12.5, 11.0, 5.5), CELL_DARK, rot=(-22.5, "z", (11.5, 2.0, 4.5))))
        els.append(_box((3.5, 1.5, 10.5), (5.5, 11.0, 12.5), CELL_DARK, rot=(22.5, "z", (4.5, 2.0, 11.5))))
        els.append(_box((10.5, 1.5, 10.5), (12.5, 11.0, 12.5), CELL_DARK, rot=(-22.5, "z", (11.5, 2.0, 11.5))))

    doc = {
        "texture_size": [64, 64],
        "textures": {"0": f"apexsions:item/{tex_name}", "particle": f"apexsions:item/{tex_name}"},
        "elements": els,
        "display": {
            "thirdperson_righthand": {"rotation": [15, 25, 0], "translation": [0, 2.5, 0], "scale": [0.55, 0.55, 0.55]},
            "thirdperson_lefthand": {"rotation": [15, 25, 0], "translation": [0, 2.5, 0], "scale": [0.55, 0.55, 0.55]},
            "firstperson_righthand": {"rotation": [0, 35, 0], "translation": [0, 2.0, 0], "scale": [0.55, 0.55, 0.55]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2.5, 0], "scale": [0.5, 0.5, 0.5]},
            "gui": {"rotation": [28, 135, 0], "translation": [0, -0.5, 0], "scale": [0.85, 0.85, 0.85]},
            "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
        },
    }
    return validate_model_json(doc)
