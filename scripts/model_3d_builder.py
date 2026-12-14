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

    # Cell (0,0): Refined smooth staggered overlapping scales (soft contrast, zero noisy grid)
    def scales_fn(x, y):
        row = y // 4
        sx = (x + (row % 2) * 2) % 4
        sy = y % 4
        grad = mix(shade(p, 0.88), tint(p, 0.10), y / 15.0)
        if sy == 3 and sx in (0, 3):
            return shade(grad, 0.90)
        if sy == 0 and sx in (1, 2):
            return tint(grad, 0.14)
        n = rng.uniform(-0.03, 0.04)
        return tint(grad, n) if n > 0 else shade(grad, 1.0 + n)

    _paint_tile(atlas, CELL_SCALES, scales_fn)

    # Cell (1,0): Soft pearl ribbed underbelly
    _paint_tile(atlas, CELL_BELLY, lambda x, y: tint(b, 0.10) if (y % 4 == 0) else (shade(b, 0.93) if y > 12 else b))

    # Cell (2,0): Sleek translucent-feel radial fin rays with smooth root-to-tip gradient
    _paint_tile(atlas, CELL_FIN, lambda x, y: mix(shade(f, 0.80), tint(f, 0.24), x / 15.0) if (y % 4 != 0) else shade(f, 0.68))

    # Cell (3,0): Deep satin dorsal ridge / sleek dark armor
    _paint_tile(atlas, CELL_DARK, lambda x, y: tint(dark, 0.10) if (y in (2, 3) and x % 3 == 0) else mix(shade(dark, 0.86), tint(dark, 0.08), y / 15.0))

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

    # Cell (3,1): Smooth organic iridescent lateral shimmer (replaces harsh diagonal zebra blocks)
    def stripe_fn(x, y):
        t = 0.22 + 0.38 * (0.5 + 0.5 * ((x % 8) / 7.0)) * (1.0 - abs(y - 7.5) / 10.0)
        base_col = mix(p, a, max(0.0, min(1.0, t)))
        if y in (6, 7) and (x % 4 in (1, 2)):
            return tint(base_col, 0.14)
        if y % 4 == 3:
            return shade(base_col, 0.92)
        return base_col

    _paint_tile(atlas, CELL_STRIPE, stripe_fn)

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
    """
    Roblox Fisch-inspired 3D fish presentation:
      - Small/medium fish (hand_scale <= 1.35): held cleanly forward in hand (0.55x..0.88x, zero torso clipping).
      - Large/monster trophy fish (hand_scale > 1.35): hoisted proudly OVERHEAD (1.05x..1.62x) so the player's
        face & body stay 100% unobstructed underneath!
      - Dropped on ground: upright natural swimming posture (rotation [0, 0, 0], compact 0.42x..0.65x).
    """
    ground_s = round(min(0.65, max(0.42, 0.34 + hand_scale * 0.12)), 2)

    if hand_scale <= 1.35:
        tp_s = round(max(0.55, min(0.88, 0.55 + (hand_scale - 0.85) * 0.66)), 2)
        fp_s = round(min(0.72, tp_s * 0.82), 2)
        tp_right = {"rotation": [0, 18, 0], "translation": [0.0, 2.2, 4.2], "scale": [tp_s, tp_s, tp_s]}
        tp_left = {"rotation": [0, -18, 0], "translation": [0.0, 2.2, 4.2], "scale": [tp_s, tp_s, tp_s]}
        fp_right = {"rotation": [6, 74, -8], "translation": [2.6, 1.4, 0.2], "scale": [fp_s, fp_s, fp_s]}
        fp_left = {"rotation": [6, -74, 8], "translation": [2.6, 1.4, 0.2], "scale": [fp_s, fp_s, fp_s]}
    else:
        # Roblox Fisch overhead trophy flex! Scale capped cleanly at 1.62x, lifted over player's head.
        tp_s = round(min(1.62, 1.02 + (hand_scale - 1.35) * 0.48), 2)
        lift_y = round(16.0 + (tp_s - 1.0) * 4.8, 2)
        fp_s = round(min(0.84, 0.58 + (tp_s - 1.0) * 0.40), 2)
        tp_right = {"rotation": [0, 90, 0], "translation": [-5.0, lift_y, 1.0], "scale": [tp_s, tp_s, tp_s]}
        tp_left = {"rotation": [0, -90, 0], "translation": [-5.0, lift_y, 1.0], "scale": [tp_s, tp_s, tp_s]}
        fp_right = {"rotation": [6, 76, -8], "translation": [3.2, 1.0, -0.5], "scale": [fp_s, fp_s, fp_s]}
        fp_left = {"rotation": [6, -76, 8], "translation": [3.2, 1.0, -0.5], "scale": [fp_s, fp_s, fp_s]}

    fixed_s = round(min(1.55, max(0.75, tp_s * 0.92)), 2)
    return {
        "thirdperson_righthand": tp_right,
        "thirdperson_lefthand": tp_left,
        "firstperson_righthand": fp_right,
        "firstperson_lefthand": fp_left,
        "ground": {
            "rotation": [0, 0, 0],
            "translation": [0, 2.2, 0],
            "scale": [ground_s, ground_s, ground_s],
        },
        "gui": {
            "rotation": [24, 135, 0],
            "translation": [0, -0.5, 0],
            "scale": [gui_scale, gui_scale, gui_scale],
        },
        "fixed": {
            "rotation": [0, 90, 0],
            "translation": [0, 0, -1],
            "scale": [fixed_s, fixed_s, fixed_s],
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
# 6 ROBLOX FISCH-INSPIRED 3D FISHING RODS (Long Upright Heroic Silhouettes)
# ==============================================================================
def make_3d_rod_model(tex_name: str, style: str, cast: bool = False) -> dict:
    """
    Sculpts 6 long, upright, completely distinct Roblox Fisch-inspired 3D fishing rods
    spanning y=-6.0..31.8 (37.8 units!) with each rod's signature ornament cleanly framed
    at y=4.5..12.0 and an unobstructed 20-unit tapered fishing pole rising straight up
    before a gentle whippy tip arc (-22.5 deg) meeting the vanilla cast line origin.
    """
    els: List[dict] = []
    tip_xyz = (8.0, 31.2, 4.4)

    if style == "steady":
        # 1. STEADY CRAFT ROD: Long bamboo-oak pole + spoked brass crank reel + copper guides
        els.append(_box((6.9, -6.0, 6.9), (9.1, -4.4, 9.1), CELL_METAL))              # Heavy brass butt cap
        els.append(_box((7.1, -4.4, 7.1), (8.9, 3.2, 8.9), CELL_TACKLE))              # Extended cork grip
        els.append(_box((6.8, 3.2, 6.8), (9.2, 4.4, 9.2), CELL_METAL))                # Brass reel seat collar
        # Spoked brass mechanical drum reel mounted at y=4.4..9.0
        els.append(_box((3.0, 4.4, 5.4), (6.6, 8.8, 9.4), CELL_METAL))                # Drum wheel frame
        els.append(_box((2.2, 5.2, 6.2), (3.2, 8.0, 8.6), CELL_WOOD))                 # Inner wooden spool
        els.append(_box((1.2, 6.1, 7.0), (2.4, 7.1, 8.0), CELL_CRYSTAL))              # Crank handle knob
        els.append(_box((6.6, 5.8, 6.6), (7.6, 7.4, 8.2), CELL_DARK))                 # Reel axle bridge
        # Lower pole + turquoise tension ring
        els.append(_box((7.25, 4.4, 7.2), (8.75, 11.4, 8.7), CELL_WOOD))
        els.append(_box((6.95, 9.8, 6.9), (9.05, 11.0, 8.9), CELL_CRYSTAL, shade_flag=False))
        # Long unobstructed tapered upper fishing pole (y=11.4..31.6)
        els.append(_box((7.42, 11.4, 7.25), (8.58, 18.4, 8.35), CELL_WOOD))
        els.append(_box((7.54, 18.4, 7.35), (8.46, 24.8, 8.25), CELL_WOOD))
        els.append(_box((7.65, 24.4, 7.35), (8.35, 31.6, 8.05), CELL_METAL, rot=(-22.5, "x", (8.0, 24.6, 7.7))))
        # Golden line-guide rings along pole
        els.append(_box((7.55, 16.0, 6.5), (8.45, 16.9, 8.4), CELL_METAL))
        els.append(_box((7.55, 22.8, 6.5), (8.45, 23.6, 8.3), CELL_METAL))
        els.append(_box((7.48, 30.5, 4.1), (8.52, 31.7, 5.3), CELL_METAL))
        tip_xyz = (8.0, 31.1, 4.5)

    elif style == "lucky":
        # 2. FORTUNE GILDED ROD: Crimson-gold scepter + 4-Leaf Emerald Clover + long gilded whip pole
        els.append(_box((6.8, -6.0, 6.8), (9.2, -4.2, 9.2), CELL_METAL))
        els.append(_box((7.1, -4.2, 7.1), (8.9, 3.0, 8.9), CELL_WRAP))                # Crimson velvet grip
        els.append(_box((6.4, 3.0, 6.4), (9.6, 4.2, 9.6), CELL_METAL))                # Gilded guard
        els.append(_box((7.2, 4.2, 7.2), (8.8, 9.0, 8.8), CELL_WOOD))
        # Twin hanging golden coin medallions
        els.append(_box((3.8, 4.8, 7.3), (5.8, 6.8, 8.3), CELL_METAL, shade_flag=False))
        els.append(_box((10.2, 4.8, 7.3), (12.2, 6.8, 8.3), CELL_METAL, shade_flag=False))
        # Crisp 4-Leaf Emerald Clover Crown at y=6.6..12.2
        els.append(_box((6.9, 8.2, 6.6), (9.1, 10.4, 8.8), CELL_METAL, shade_flag=False))
        els.append(_box((3.4, 9.6, 6.9), (7.4, 12.2, 8.3), CELL_CRYSTAL, shade_flag=False, rot=(22.5, "z", (7.0, 9.8, 7.6))))
        els.append(_box((8.6, 9.6, 6.9), (12.6, 12.2, 8.3), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "z", (9.0, 9.8, 7.6))))
        els.append(_box((3.6, 6.6, 7.0), (7.4, 8.9, 8.3), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "z", (7.0, 8.5, 7.6))))
        els.append(_box((8.6, 6.6, 7.0), (12.4, 8.9, 8.3), CELL_CRYSTAL, shade_flag=False, rot=(22.5, "z", (9.0, 8.5, 7.6))))
        # Long sleek crimson-gold upper fishing pole (y=10.4..31.6)
        els.append(_box((7.42, 10.4, 7.2), (8.58, 18.2, 8.3), CELL_WOOD))
        els.append(_box((7.52, 18.2, 7.3), (8.48, 24.8, 8.2), CELL_METAL, shade_flag=False))
        els.append(_box((7.62, 24.4, 7.3), (8.38, 31.6, 8.05), CELL_METAL, shade_flag=False, rot=(-22.5, "x", (8.0, 24.6, 7.7))))
        els.append(_box((7.45, 16.4, 6.6), (8.55, 17.3, 8.4), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.48, 23.0, 6.6), (8.52, 23.8, 8.3), CELL_METAL, shade_flag=False))
        els.append(_box((7.45, 30.5, 4.1), (8.55, 31.7, 5.3), CELL_GLOW, shade_flag=False))
        tip_xyz = (8.0, 31.1, 4.5)

    elif style == "trident":
        # 3. TRIDENT ROD: Atlantean Poseidon Three-Pronged Spear + tall central crystal ocean spear-pole
        els.append(_box((6.8, -6.0, 6.8), (9.2, -4.2, 9.2), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.2, -4.2, 7.2), (8.8, 3.2, 8.8), CELL_WRAP))
        els.append(_box((7.1, 3.2, 7.1), (8.9, 7.4, 8.9), CELL_WOOD))
        # Wide Golden Trident Crossbar (y=6.6..8.2)
        els.append(_box((2.2, 6.6, 6.9), (13.8, 8.1, 8.7), CELL_METAL))
        els.append(_box((6.6, 6.0, 6.3), (9.4, 8.8, 9.1), CELL_GLOW, shade_flag=False))
        # Left & Right Sweeping Barbed Trident Prongs (y=8.0..15.6)
        els.append(_box((2.2, 8.0, 6.9), (3.6, 15.6, 8.3), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((0.8, 11.4, 7.0), (2.4, 13.0, 8.2), CELL_METAL, rot=(22.5, "z", (2.4, 12.2, 7.6))))
        els.append(_box((12.4, 8.0, 6.9), (13.8, 15.6, 8.3), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((13.6, 11.4, 7.0), (15.2, 13.0, 8.2), CELL_METAL, rot=(-22.5, "z", (13.6, 12.2, 7.6))))
        # Long Master Center Poseidon Spear-Pole rising straight to y=24.8, flexing gently to y=31.8!
        els.append(_box((7.25, 8.6, 7.0), (8.75, 18.6, 8.5), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((6.5, 15.6, 6.7), (9.5, 17.0, 8.7), CELL_METAL))
        els.append(_box((7.48, 18.6, 7.2), (8.52, 24.8, 8.2), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.58, 24.4, 7.3), (8.42, 31.8, 8.1), CELL_GLOW, shade_flag=False, rot=(-22.5, "x", (8.0, 24.6, 7.7))))
        els.append(_box((7.45, 30.6, 4.0), (8.55, 31.8, 5.2), CELL_GLOW, shade_flag=False))
        tip_xyz = (8.0, 31.2, 4.4)

    elif style == "depths":
        # 4. ROD OF THE DEPTHS: Jagged obsidian spine + ivory ribcage talons cradling magenta Spirit Orb + long reaper pole
        els.append(_box((6.8, -6.0, 7.4), (9.2, -4.0, 10.0), CELL_DARK))
        els.append(_box((7.2, -4.0, 7.2), (8.8, 3.0, 8.8), CELL_DARK))
        els.append(_box((7.1, 3.0, 7.2), (8.9, 7.4, 9.0), CELL_DARK))
        # Dorsal bone spikes on lower spine
        els.append(_box((7.5, 3.8, 8.9), (8.5, 5.0, 11.2), CELL_WING))
        els.append(_box((7.5, 6.2, 8.9), (8.5, 7.4, 11.2), CELL_WING))
        # Ivory Ribcage Claw Cradle at y=6.6..12.2
        els.append(_box((3.4, 6.6, 6.8), (5.0, 11.8, 8.4), CELL_WING, rot=(22.5, "z", (4.8, 7.0, 7.6))))
        els.append(_box((11.0, 6.6, 6.8), (12.6, 11.8, 8.4), CELL_WING, rot=(-22.5, "z", (11.2, 7.0, 7.6))))
        els.append(_box((4.2, 11.0, 6.2), (6.4, 12.6, 7.8), CELL_WING, rot=(-22.5, "z", (5.2, 11.8, 7.0))))
        els.append(_box((9.6, 11.0, 6.2), (11.8, 12.6, 7.8), CELL_WING, rot=(22.5, "z", (10.8, 11.8, 7.0))))
        # Floating Neon-Magenta Spirit Core + 2 spectral wisps
        els.append(_box((6.0, 7.6, 5.8), (10.0, 11.6, 9.6), CELL_GLOW, shade_flag=False))
        els.append(_box((2.2, 10.2, 5.6), (3.5, 11.6, 6.9), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((12.5, 10.2, 5.6), (13.8, 11.6, 6.9), CELL_CRYSTAL, shade_flag=False))
        # Long obsidian-violet reaper pole rising cleanly from y=11.4 to y=31.6!
        els.append(_box((7.38, 11.4, 7.15), (8.62, 18.6, 8.35), CELL_DARK))
        els.append(_box((7.50, 18.6, 7.25), (8.50, 24.8, 8.25), CELL_WRAP))
        els.append(_box((7.60, 24.4, 7.3), (8.40, 31.6, 8.05), CELL_WRAP, rot=(-22.5, "x", (8.0, 24.6, 7.7))))
        els.append(_box((7.45, 16.6, 6.6), (8.55, 17.6, 8.5), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.48, 22.8, 6.6), (8.52, 23.7, 8.4), CELL_WING))
        els.append(_box((7.45, 30.5, 4.1), (8.55, 31.7, 5.3), CELL_GLOW, shade_flag=False))
        tip_xyz = (8.0, 31.1, 4.5)

    elif style == "destiny":
        # 5. DESTINY ROD: Angelic Ivory-Gold Lyre + Sweeping Angel Wings + Floating Golden Halo + Long Seraphic Pole
        els.append(_box((7.0, -6.0, 7.0), (9.0, -4.4, 9.0), CELL_METAL))
        els.append(_box((7.3, -4.4, 7.3), (8.7, 2.8, 8.7), CELL_WRAP))
        els.append(_box((7.2, 2.8, 7.2), (8.8, 7.0, 8.8), CELL_WING))
        # Twin-Lyre golden branches + core pearl
        els.append(_box((5.8, 6.2, 7.1), (7.0, 10.6, 8.2), CELL_METAL, rot=(22.5, "z", (7.0, 6.4, 7.6))))
        els.append(_box((9.0, 6.2, 7.1), (10.2, 10.6, 8.2), CELL_METAL, rot=(-22.5, "z", (9.0, 6.4, 7.6))))
        els.append(_box((6.8, 7.4, 6.4), (9.2, 10.0, 8.8), CELL_CRYSTAL, shade_flag=False))
        # Sweeping Layered White Angel Wings at y=6.8..11.2
        els.append(_box((-1.0, 7.0, 7.0), (6.4, 9.8, 8.2), CELL_WING, rot=(22.5, "z", (6.2, 7.8, 7.6))))
        els.append(_box((9.6, 7.0, 7.0), (17.0, 9.8, 8.2), CELL_WING, rot=(-22.5, "z", (9.8, 7.8, 7.6))))
        els.append(_box((0.6, 9.4, 6.4), (6.0, 11.4, 7.4), CELL_WING, rot=(22.5, "z", (5.8, 9.8, 6.9))))
        els.append(_box((10.0, 9.4, 6.4), (15.4, 11.4, 7.4), CELL_WING, rot=(-22.5, "z", (10.2, 9.8, 6.9))))
        # Floating 24k Golden Halo Ring encircling shaft at y=11.8..12.8
        els.append(_box((4.6, 11.8, 4.6), (11.4, 12.8, 5.6), CELL_METAL, shade_flag=False))
        els.append(_box((4.6, 11.8, 9.6), (11.4, 12.8, 10.6), CELL_METAL, shade_flag=False))
        els.append(_box((4.6, 11.8, 5.6), (5.6, 12.8, 9.6), CELL_METAL, shade_flag=False))
        els.append(_box((10.4, 11.8, 5.6), (11.4, 12.8, 9.6), CELL_METAL, shade_flag=False))
        # Long graceful ivory-gold seraphic pole rising cleanly through & high above Halo (y=10.0..31.6)
        els.append(_box((7.42, 10.0, 7.15), (8.58, 18.6, 8.25), CELL_WING))
        els.append(_box((7.52, 18.6, 7.25), (8.48, 24.8, 8.2), CELL_METAL, shade_flag=False))
        els.append(_box((7.62, 24.4, 7.3), (8.38, 31.6, 8.05), CELL_METAL, shade_flag=False, rot=(-22.5, "x", (8.0, 24.6, 7.7))))
        els.append(_box((7.45, 17.6, 6.6), (8.55, 18.4, 8.4), CELL_METAL, shade_flag=False))
        els.append(_box((7.48, 23.2, 6.6), (8.52, 24.0, 8.3), CELL_METAL, shade_flag=False))
        els.append(_box((7.45, 30.5, 4.1), (8.55, 31.7, 5.3), CELL_GLOW, shade_flag=False))
        tip_xyz = (8.0, 31.1, 4.5)

    else:
        # 6. HEAVEN'S ROD: Glacial Hex-Scepter + 8-Point Celestial Starburst + 4 Orbiting Prisms + LONG Glacial Spire Pole!
        els.append(_box((6.7, -6.0, 6.7), (9.3, -4.0, 9.3), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.1, -4.0, 7.1), (8.9, 2.8, 8.9), CELL_WRAP))
        els.append(_box((6.95, 2.8, 6.95), (9.05, 7.4, 9.05), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((6.4, 4.6, 6.4), (9.6, 5.7, 9.6), CELL_METAL, shade_flag=False))
        # Crisp 8-Point Celestial Starburst Crown framed cleanly at y=6.2..12.6 (compact so upper pole shines!)
        els.append(_box((2.4, 8.7, 7.0), (13.6, 10.1, 8.2), CELL_METAL, shade_flag=False))
        els.append(_box((7.2, 6.2, 6.8), (8.8, 12.6, 8.4), CELL_METAL, shade_flag=False))
        els.append(_box((3.8, 8.8, 7.1), (12.2, 10.0, 8.1), CELL_GLOW, shade_flag=False, rot=(45.0, "z", (8.0, 9.4, 7.6))))
        els.append(_box((3.8, 8.8, 7.1), (12.2, 10.0, 8.1), CELL_GLOW, shade_flag=False, rot=(-45.0, "z", (8.0, 9.4, 7.6))))
        els.append(_box((6.4, 7.8, 6.2), (9.6, 11.0, 9.0), CELL_GLOW, shade_flag=False))
        # 4 Detached Levitating Frost-Diamond Prisms orbiting starburst
        els.append(_box((2.4, 11.2, 6.6), (3.9, 12.8, 8.1), CELL_CRYSTAL, shade_flag=False, rot=(45.0, "z", (3.1, 12.0, 7.3))))
        els.append(_box((12.1, 11.2, 6.6), (13.6, 12.8, 8.1), CELL_CRYSTAL, shade_flag=False, rot=(-45.0, "z", (12.8, 12.0, 7.3))))
        els.append(_box((2.8, 6.0, 6.8), (4.2, 7.4, 8.2), CELL_CRYSTAL, shade_flag=False, rot=(45.0, "z", (3.5, 6.7, 7.5))))
        els.append(_box((11.8, 6.0, 6.8), (13.2, 7.4, 8.2), CELL_CRYSTAL, shade_flag=False, rot=(-45.0, "z", (12.5, 6.7, 7.5))))
        # LONG UNOBSTRUCTED GLACIAL CRYSTAL POLE rising proudly from y=12.4 to y=31.8!
        els.append(_box((7.38, 12.4, 7.1), (8.62, 19.0, 8.3), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.50, 19.0, 7.2), (8.50, 24.8, 8.2), CELL_GLOW, shade_flag=False))
        els.append(_box((7.60, 24.4, 7.3), (8.40, 31.8, 8.1), CELL_GLOW, shade_flag=False, rot=(-22.5, "x", (8.0, 24.6, 7.7))))
        # Golden crystal line-guide rings along upper pole
        els.append(_box((7.35, 16.8, 6.5), (8.65, 17.7, 8.5), CELL_METAL, shade_flag=False))
        els.append(_box((7.42, 23.0, 6.6), (8.58, 23.9, 8.4), CELL_METAL, shade_flag=False))
        els.append(_box((7.42, 30.6, 4.0), (8.58, 31.8, 5.2), CELL_METAL, shade_flag=False))
        tip_xyz = (8.0, 31.2, 4.4)

    tx, ty, tz = tip_xyz
    # Idle: crisp hanging fishing line + themed mini bobber. Cast: clean glowing tip ring so vanilla line flows seamlessly
    if not cast:
        els.append(_box((tx - 0.16, ty - 9.0, tz - 0.6), (tx + 0.16, ty, tz - 0.28), CELL_WING))
        els.append(_box((tx - 0.85, ty - 10.5, tz - 1.3), (tx + 0.85, ty - 9.0, tz + 0.4), CELL_GLOW, shade_flag=False))
        els.append(_box((tx - 0.75, ty - 11.5, tz - 1.2), (tx + 0.75, ty - 10.5, tz + 0.3), CELL_METAL))
        els.append(_box((tx - 0.35, ty - 12.3, tz - 0.8), (tx + 0.35, ty - 11.5, tz - 0.1), CELL_CRYSTAL))
    else:
        els.append(_box((tx - 0.55, ty - 0.55, tz - 0.55), (tx + 0.55, ty + 0.55, tz + 0.55), CELL_GLOW, shade_flag=False))

    doc = {
        "texture_size": [64, 64],
        "textures": {"0": f"apexsions:item/{tex_name}", "particle": f"apexsions:item/{tex_name}"},
        "elements": els,
        "display": {
            "thirdperson_righthand": {"rotation": [-46, 0, 0], "translation": [0, 5.4, -3.2], "scale": [0.68, 0.68, 0.68]},
            "thirdperson_lefthand": {"rotation": [-46, 0, 0], "translation": [0, 5.4, -3.2], "scale": [0.68, 0.68, 0.68]},
            "firstperson_righthand": {"rotation": [-10, -16, 2], "translation": [2.6, -2.4, -2.6], "scale": [0.52, 0.52, 0.52]},
            "firstperson_lefthand": {"rotation": [-10, 16, -2], "translation": [2.6, -2.4, -2.6], "scale": [0.52, 0.52, 0.52]},
            "ground": {"rotation": [0, 0, 45], "translation": [0, 3.5, 0], "scale": [0.52, 0.52, 0.52]},
            "gui": {"rotation": [16, 215, -18], "translation": [0.4, -3.6, 0], "scale": [0.42, 0.42, 0.42]},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, -3.5, 0], "scale": [0.52, 0.52, 0.52]},
        },
    }
    return validate_model_json(doc)


# ==============================================================================
# 10 SCULPTED 3D FISCH-STYLE COSMETIC BOBBERS (Mounted via Paper ItemDisplay)
# ==============================================================================
def make_3d_bobber_model(tex_name: str, style: str) -> dict:
    """
    Sculpts 10 dramatic 3D cosmetic bobbers (floating buoys) centered around (8, 8, 8)
    so ItemDisplay rotation spins smoothly in-place on the water surface — including
    the iconic Black Hole Singularity, Sakura Lantern, Golden Duck, and Royal Crown!
    """
    els: List[dict] = []

    if style == "black_hole":
        # 1. BLACK HOLE SINGULARITY (Sleek & Proportioned): Pitch-black Event Horizon + photon ring + dual tilted accretion rings + compact polar jets
        els.append(_box((5.2, 5.2, 5.2), (10.8, 10.8, 10.8), CELL_DARK, shade_flag=False))    # Pitch-black Event Horizon
        # Glowing golden-amber photon ring hugging the event horizon
        els.append(_box((4.7, 7.5, 4.7), (11.3, 8.5, 5.4), CELL_METAL, shade_flag=False))
        els.append(_box((4.7, 7.5, 10.6), (11.3, 8.5, 11.3), CELL_METAL, shade_flag=False))
        els.append(_box((4.7, 7.5, 5.4), (5.4, 8.5, 10.6), CELL_METAL, shade_flag=False))
        els.append(_box((10.6, 7.5, 5.4), (11.3, 8.5, 10.6), CELL_METAL, shade_flag=False))
        # Inner blazing amber accretion ring (tilted 22.5 deg)
        els.append(_box((2.4, 7.4, 2.4), (13.6, 8.6, 4.0), CELL_GLOW, shade_flag=False, rot=(22.5, "z", (8, 8, 8))))
        els.append(_box((2.4, 7.4, 12.0), (13.6, 8.6, 13.6), CELL_GLOW, shade_flag=False, rot=(22.5, "z", (8, 8, 8))))
        els.append(_box((2.4, 7.4, 4.0), (4.0, 8.6, 12.0), CELL_GLOW, shade_flag=False, rot=(22.5, "z", (8, 8, 8))))
        els.append(_box((12.0, 7.4, 4.0), (13.6, 8.6, 12.0), CELL_GLOW, shade_flag=False, rot=(22.5, "z", (8, 8, 8))))
        # Outer luminous purple gravity-lensing ring (counter-tilted -22.5 deg, compact 13.2u span)
        els.append(_box((1.4, 7.6, 1.4), (14.6, 8.4, 2.6), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "x", (8, 8, 8))))
        els.append(_box((1.4, 7.6, 13.4), (14.6, 8.4, 14.6), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "x", (8, 8, 8))))
        els.append(_box((1.4, 7.6, 2.6), (2.6, 8.4, 13.4), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "x", (8, 8, 8))))
        els.append(_box((13.4, 7.6, 2.6), (14.6, 8.4, 13.4), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "x", (8, 8, 8))))
        # Compact polar relativistic plasma jets (up & down)
        els.append(_box((7.3, 10.8, 7.3), (8.7, 14.0, 8.7), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.3, 2.0, 7.3), (8.7, 5.2, 8.7), CELL_CRYSTAL, shade_flag=False))

    elif style == "golden_duck":
        # 2. GOLDEN DUCK (Iconic Fisch Ducky!): Plump golden duck body, head, orange beak, raised wings & tail!
        els.append(_box((4.0, 4.0, 3.0), (12.0, 9.0, 13.0), CELL_METAL))                      # Body
        els.append(_box((5.2, 8.8, 2.5), (10.8, 14.0, 8.0), CELL_METAL))                      # Head
        els.append(_box((5.0, 11.2, 3.8), (11.0, 12.6, 5.2), CELL_DARK))                      # Eyes strip
        els.append(_box((6.2, 9.6, 0.0), (9.8, 11.2, 2.6), CELL_GLOW, shade_flag=False))      # Orange beak
        els.append(_box((2.4, 5.6, 5.0), (4.2, 8.6, 11.2), CELL_WOOD, rot=(22.5, "z", (4.0, 7.0, 8.0))))
        els.append(_box((11.8, 5.6, 5.0), (13.6, 8.6, 11.2), CELL_WOOD, rot=(-22.5, "z", (12.0, 7.0, 8.0))))
        els.append(_box((6.4, 7.2, 12.6), (9.6, 10.6, 15.2), CELL_METAL, rot=(22.5, "x", (8, 8.0, 13.0))))  # Cute tail

    elif style == "sakura_lantern":
        # 3. SAKURA WATER LANTERN: Traditional wooden lotus float + glowing pink paper lantern + roof cap!
        els.append(_box((2.5, 3.5, 2.5), (13.5, 5.2, 13.5), CELL_WOOD))                       # Floating base
        els.append(_box((4.5, 5.2, 4.5), (11.5, 13.0, 11.5), CELL_GLOW, shade_flag=False))    # Glowing sakura paper core
        # Corner dark-wood lantern posts
        for px in (4.0, 11.0):
            for pz in (4.0, 11.0):
                els.append(_box((px, 5.0, pz), (px + 1.0, 13.4, pz + 1.0), CELL_DARK))
        els.append(_box((2.8, 13.2, 2.8), (13.2, 14.6, 13.2), CELL_DARK))                     # Eaves roof
        els.append(_box((5.0, 14.6, 5.0), (11.0, 16.0, 11.0), CELL_METAL))                    # Gold finial

    elif style == "royal_crown":
        # 4. CROWN OF APEXSIONS: Jeweled 24k Gold Royal Crown with crimson velvet dome & cyan gem spikes!
        els.append(_box((3.0, 5.0, 3.0), (13.0, 8.6, 13.0), CELL_METAL, shade_flag=False))    # Crown base band
        els.append(_box((4.2, 6.2, 4.2), (11.8, 11.2, 11.8), CELL_WRAP))                      # Crimson velvet dome
        for sx, sz in [(3.0, 3.0), (11.0, 3.0), (3.0, 11.0), (11.0, 11.0), (7.0, 2.8), (7.0, 11.2), (2.8, 7.0), (11.2, 7.0)]:
            els.append(_box((sx, 8.6, sz), (sx + 2.0, 12.6, sz + 2.0), CELL_METAL, shade_flag=False))
        els.append(_box((6.5, 11.4, 6.5), (9.5, 14.6, 9.5), CELL_CRYSTAL, shade_flag=False))  # Peak diamond

    elif style == "ghost_lantern":
        # 5. ABYSSAL GHOST LANTERN: Curved bone cage trapping a glowing neon-magenta spirit flame!
        els.append(_box((5.4, 5.4, 5.4), (10.6, 10.6, 10.6), CELL_GLOW, shade_flag=False))
        els.append(_box((3.4, 3.2, 3.4), (5.0, 12.8, 5.0), CELL_WING))
        els.append(_box((11.0, 3.2, 3.4), (12.6, 12.8, 5.0), CELL_WING))
        els.append(_box((3.4, 3.2, 11.0), (5.0, 12.8, 12.6), CELL_WING))
        els.append(_box((11.0, 3.2, 11.0), (12.6, 12.8, 12.6), CELL_WING))
        els.append(_box((3.2, 12.6, 3.2), (12.8, 14.0, 12.8), CELL_DARK))
        els.append(_box((3.2, 2.0, 3.2), (12.8, 3.4, 12.8), CELL_DARK))

    elif style == "halo_pearl":
        # 6. SERAPHIC HALO PEARL: Radiant pearl sphere surrounded by miniature feathered wings & golden halo!
        els.append(_box((5.2, 5.2, 5.2), (10.8, 10.8, 10.8), CELL_GLOW, shade_flag=False))
        els.append(_box((0.5, 6.6, 7.0), (5.2, 9.8, 9.0), CELL_WING, rot=(22.5, "z", (5.0, 8.0, 8.0))))
        els.append(_box((10.8, 6.6, 7.0), (15.5, 9.8, 9.0), CELL_WING, rot=(-22.5, "z", (11.0, 8.0, 8.0))))
        els.append(_box((4.0, 12.4, 4.0), (12.0, 13.6, 5.2), CELL_METAL, shade_flag=False))
        els.append(_box((4.0, 12.4, 10.8), (12.0, 13.6, 12.0), CELL_METAL, shade_flag=False))
        els.append(_box((4.0, 12.4, 5.2), (5.2, 13.6, 10.8), CELL_METAL, shade_flag=False))
        els.append(_box((10.8, 12.4, 5.2), (12.0, 13.6, 10.8), CELL_METAL, shade_flag=False))

    elif style == "frost_star":
        # 7. CELESTIAL FROST STAR: Spinning 3D 6-axis crystalline diamond star!
        els.append(_box((5.8, 5.8, 5.8), (10.2, 10.2, 10.2), CELL_GLOW, shade_flag=False))
        els.append(_box((1.5, 7.0, 7.0), (14.5, 9.0, 9.0), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.0, 1.5, 7.0), (9.0, 14.5, 9.0), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((7.0, 7.0, 1.5), (9.0, 9.0, 14.5), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((3.2, 7.2, 7.2), (12.8, 8.8, 8.8), CELL_METAL, shade_flag=False, rot=(45.0, "z", (8, 8, 8))))
        els.append(_box((3.2, 7.2, 7.2), (12.8, 8.8, 8.8), CELL_METAL, shade_flag=False, rot=(-45.0, "z", (8, 8, 8))))

    elif style == "atlantean":
        # 8. ATLANTEAN COMPASS BUOY: Spinning prismarine ring + glowing sea-pearl + 4 gold compass tips!
        els.append(_box((5.6, 5.6, 5.6), (10.4, 10.4, 10.4), CELL_GLOW, shade_flag=False))
        els.append(_box((2.0, 7.0, 6.6), (14.0, 9.0, 9.4), CELL_METAL, shade_flag=False))
        els.append(_box((6.6, 7.0, 2.0), (9.4, 9.0, 14.0), CELL_METAL, shade_flag=False))
        els.append(_box((6.8, 2.5, 6.8), (9.2, 13.5, 9.2), CELL_CRYSTAL, shade_flag=False))

    elif style == "clover_coin":
        # 9. LUCKY CLOVER COIN: Glowing 3D 4-leaf emerald clover framed in 24k gold!
        els.append(_box((6.5, 6.5, 6.5), (9.5, 9.5, 9.5), CELL_METAL, shade_flag=False))
        els.append(_box((2.5, 8.2, 6.6), (7.2, 12.8, 9.4), CELL_CRYSTAL, shade_flag=False, rot=(22.5, "z", (7.0, 8.5, 8.0))))
        els.append(_box((8.8, 8.2, 6.6), (13.5, 12.8, 9.4), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "z", (9.0, 8.5, 8.0))))
        els.append(_box((2.5, 3.2, 6.6), (7.2, 7.8, 9.4), CELL_CRYSTAL, shade_flag=False, rot=(-22.5, "z", (7.0, 7.5, 8.0))))
        els.append(_box((8.8, 3.2, 6.6), (13.5, 7.8, 9.4), CELL_CRYSTAL, shade_flag=False, rot=(22.5, "z", (9.0, 7.5, 8.0))))

    else:
        # 10. CLASSIC AQUA-GOLD ORB BUOY (Steady Craft / Default)
        els.append(_box((4.8, 5.2, 4.8), (11.2, 11.6, 11.2), CELL_CRYSTAL, shade_flag=False))
        els.append(_box((4.4, 7.4, 4.4), (11.6, 9.2, 11.6), CELL_METAL, shade_flag=False))
        els.append(_box((7.0, 11.6, 7.0), (9.0, 14.2, 9.0), CELL_GLOW, shade_flag=False))
        els.append(_box((6.6, 2.8, 6.6), (9.4, 5.2, 9.4), CELL_DARK))

    doc = {
        "texture_size": [64, 64],
        "textures": {"0": f"apexsions:item/{tex_name}", "particle": f"apexsions:item/{tex_name}"},
        "elements": els,
        "display": {
            "thirdperson_righthand": {"rotation": [15, 25, 0], "translation": [0, 2.0, 0], "scale": [0.45, 0.45, 0.45]},
            "firstperson_righthand": {"rotation": [0, 35, 0], "translation": [0, 2.0, 0], "scale": [0.45, 0.45, 0.45]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2.0, 0], "scale": [0.55, 0.55, 0.55]},
            "gui": {"rotation": [24, 135, 0], "translation": [0, -0.5, 0], "scale": [0.82, 0.82, 0.82]},
            "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.62, 0.62, 0.62]},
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
