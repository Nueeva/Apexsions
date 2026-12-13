#!/usr/bin/env python3
"""
Apexsions 3D Voxel Model & 64x64 UV Texture Atlas Generator.
Generates vanilla Minecraft 1.21.4 - 26.3 valid Blockbench-style multi-cuboid
JSON models + 64x64 pixel-art multi-tile UV textures for:
  - 6 Roblox Fisch-inspired 3D Custom Fishing Rods (idle + cast)
  - 4 3D Bait Lures & Tackle Crates
  - 18 Distinct 3D Multi-Part Fish Models (with trophy hand scales)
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
# 18 FISH ARCHETYPE BUILDERS (Multi-Part Sculpted 3D Voxel Geometries)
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
# 6 ROBLOX FISCH-INSPIRED 3D FISHING RODS (Idle + Cast)
# ==============================================================================
def make_3d_rod_model(tex_name: str, style: str, cast: bool = False) -> dict:
    """Sculpts a 3D multi-part Blockbench-style Roblox Fisch fishing rod."""
    els: List[dict] = []

    # Lower Handle & Pommel (anchored around x=8, z=8, y=-1..6)
    els.append(_box((7.0, -1.5, 7.0), (9.0, 0.0, 9.0), CELL_METAL))            # Pommel cap
    els.append(_box((7.1, 0.0, 7.1), (8.9, 5.5, 8.9), CELL_WRAP))              # Braided handle grip
    els.append(_box((6.9, 5.5, 6.9), (9.1, 6.8, 9.1), CELL_METAL))             # Foregrip collar

    # 3D Reel Housing protruding cleanly forward (-Z)
    els.append(_box((6.8, 4.0, 5.0), (9.2, 6.4, 7.1), CELL_METAL))
    els.append(_box((6.3, 4.4, 5.4), (9.7, 6.0, 6.7), CELL_CRYSTAL))           # Gem / spool drum

    # Tapered forward-curved arched Rod Shaft (3 articulated segments curving toward -Z)
    els.append(_box((7.3, 6.6, 7.2), (8.7, 13.5, 8.6), CELL_WOOD, rot=(-22.5, "x", (8, 6.8, 7.9))))
    els.append(_box((7.45, 12.2, 4.3), (8.55, 19.2, 5.5), CELL_WOOD, rot=(-22.5, "x", (8, 12.6, 5.0))))
    els.append(_box((7.6, 17.8, 1.4), (8.4, 24.5, 2.3), CELL_METAL, rot=(-45.0, "x", (8, 18.2, 2.0))))

    # Eye line guides along shaft
    els.append(_box((7.7, 11.2, 4.8), (8.3, 12.0, 5.8), CELL_METAL))
    els.append(_box((7.75, 16.5, 1.8), (8.25, 17.3, 2.8), CELL_METAL))

    # Signature Fisch Style Ornament Sculptures!
    if style == "trident":
        # Atlantean Trident Rod: 3-pronged golden fork at upper shaft + gem collar
        els.append(_box((6.4, 15.0, 1.6), (9.6, 16.2, 3.0), CELL_METAL, rot=(-22.5, "x", (8, 15.6, 2.3))))
        els.append(_box((5.2, 15.4, 0.2), (6.4, 21.8, 1.6), CELL_METAL, rot=(-22.5, "x", (5.8, 15.6, 1.0))))
        els.append(_box((9.6, 15.4, 0.2), (10.8, 21.8, 1.6), CELL_METAL, rot=(-22.5, "x", (10.2, 15.6, 1.0))))
        els.append(_box((7.4, 15.2, 0.5), (8.6, 23.0, 1.7), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "x", (8, 15.6, 1.0))))
    elif style == "depths":
        # Rod of the Depths: Curved obsidian bone horns embracing a floating purple Soul Crystal
        els.append(_box((5.0, 11.0, 4.0), (6.5, 17.0, 5.6), CELL_WING, rot=(22.5, "z", (6.5, 11.5, 4.8))))
        els.append(_box((9.5, 11.0, 4.0), (11.0, 17.0, 5.6), CELL_WING, rot=(-22.5, "z", (9.5, 11.5, 4.8))))
        els.append(_box((6.8, 13.8, 3.2), (9.2, 16.4, 5.6), CELL_GLOW, shade_flag=False))
    elif style == "destiny":
        # Destiny Rod: Ivory diamond handle + twin white Angel Wings + floating Golden Halo!
        els.append(_box((2.2, 5.8, 7.3), (7.0, 10.5, 8.7), CELL_WING, rot=(22.5, "z", (7.0, 6.5, 8.0))))
        els.append(_box((9.0, 5.8, 7.3), (13.8, 10.5, 8.7), CELL_WING, rot=(-22.5, "z", (9.0, 6.5, 8.0))))
        # Golden Halo Ring circling mid-shaft
        els.append(_box((5.2, 14.5, 2.2), (10.8, 15.4, 3.2), CELL_METAL, shade_flag=False))
        els.append(_box((5.2, 14.5, 6.2), (10.8, 15.4, 7.2), CELL_METAL, shade_flag=False))
        els.append(_box((5.2, 14.5, 3.2), (6.2, 15.4, 6.2), CELL_METAL, shade_flag=False))
        els.append(_box((9.8, 14.5, 3.2), (10.8, 15.4, 6.2), CELL_METAL, shade_flag=False))
    elif style == "heavens":
        # Heaven's Rod: Alpine ice crossguard wings + glowing sky runes + crystal crown tip
        els.append(_box((3.2, 6.5, 7.0), (7.2, 8.6, 9.0), CELL_CRYSTAL, rot=(22.5, "z", (7.0, 7.2, 8.0))))
        els.append(_box((8.8, 6.5, 7.0), (12.8, 8.6, 9.0), CELL_CRYSTAL, rot=(-22.5, "z", (9.0, 7.2, 8.0))))
        els.append(_box((7.1, 18.8, -0.5), (8.9, 21.8, 1.5), CELL_GLOW, shade_flag=False))
    elif style == "lucky":
        # Fortune Gilded Rod: twin golden clover flanges + glowing emerald reel
        els.append(_box((5.6, 6.2, 7.3), (10.4, 7.6, 8.7), CELL_METAL))
        els.append(_box((7.3, 19.0, -0.4), (8.7, 20.4, 1.0), CELL_GLOW, shade_flag=False))
    else:
        # Steady Craft Rod: heavy brass gear wheel reel accent
        els.append(_box((6.2, 4.2, 4.8), (6.8, 6.2, 7.0), CELL_METAL))

    # Hanging fishing line + 3D bobber lure when NOT cast
    if not cast:
        els.append(_box((7.85, 13.0, -3.2), (8.15, 22.0, -2.9), CELL_WING))       # Crisp white line
        els.append(_box((7.1, 11.4, -3.9), (8.9, 13.0, -2.1), CELL_GLOW))         # Glowing bobber top
        els.append(_box((7.2, 10.2, -3.8), (8.8, 11.4, -2.2), CELL_WING))         # Bobber base
        els.append(_box((7.6, 9.2, -3.3), (8.4, 10.2, -2.7), CELL_METAL))         # Hook curve

    doc = {
        "texture_size": [64, 64],
        "textures": {"0": f"apexsions:item/{tex_name}", "particle": f"apexsions:item/{tex_name}"},
        "elements": els,
        "display": {
            "thirdperson_righthand": {"rotation": [42, 0, 0], "translation": [0, 2.5, 2.0], "scale": [0.95, 0.95, 0.95]},
            "thirdperson_lefthand": {"rotation": [42, 0, 0], "translation": [0, 2.5, 2.0], "scale": [0.95, 0.95, 0.95]},
            "firstperson_righthand": {"rotation": [30, -8, -4], "translation": [2.2, 1.8, 0.5], "scale": [0.85, 0.85, 0.85]},
            "firstperson_lefthand": {"rotation": [30, 8, 4], "translation": [2.2, 1.8, 0.5], "scale": [0.85, 0.85, 0.85]},
            "ground": {"rotation": [0, 0, 45], "translation": [0, 3.5, 0], "scale": [0.7, 0.7, 0.7]},
            "gui": {"rotation": [28, 225, 0], "translation": [-1.0, -2.2, 0], "scale": [0.56, 0.56, 0.56]},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, -2.0, 0], "scale": [0.8, 0.8, 0.8]},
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
