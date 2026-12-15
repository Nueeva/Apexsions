#!/usr/bin/env python3
"""
Apexsions V5.2 Hybrid-3D Weapon Sculptor, 3D Skill Props & Bespoke Pixel-Art GUI Icons.

Architecture:
  1. 4 Original Kingdom Weapons (Base CMD 5001..5004 + Awakened CMD 5011..5014):
     Uses the verified AAA Blockbench Hybrid-3D recipe of Galaxy Sword/Sickle & Blade of Pride:
       - Solid sculpted 3D core (wrapped grip, pommel, winged crossguard/collar, beveled blade spine)
       - High-res 128px hand-painted V5 silhouette rotated upright (+45 deg CCW) onto vertical YZ plane
         (+Y up, -Z forward, west=[0,0,16,16], east=[16,0,0,16], matching galaxy_sickle el[7] 1:1!)
       - Awakened Stage 2 adds dual flanking .mcmeta animated energy layers hugging the blade
         + glowing core socket (ZERO floating cubes, NEVER vertically inverted!).
  2. 8 Sculpted 3D Skill Props (CMD 6053..6060 on minecraft:amethyst_shard):
     Magic circles (gold/void), falling meteors (fire/cosmic), falling sky sword,
     rising ice spike, rising emerald thorn spire, and spinning black-hole singularity vortex.
  3. 17 Bespoke 32x32 Pixel-Art GUI Icons (CMD 7151..7184 on minecraft:paper):
     3 Armor Skin Chestplates sampled from real layer_1.png palettes + 5 Legacy Auras + 5 Trails + 4 Kill FX.

All generated textures live strictly under assets/apexsions/textures/item/... for Minecraft 1.21.11/26.1/26.2+ items atlas.
All coordinates strictly inside [-16, 32], from[i] <= to[i], single-axis rotations in {-45, -22.5, 0, 22.5, 45}, UV in [0, 16].
"""

from __future__ import annotations

import io
import json
import math
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

import numpy as np
from PIL import Image, ImageDraw

STD_ANGLES = (-45.0, -22.5, 0.0, 22.5, 45.0)


def _png_bytes(img: Image.Image) -> bytes:
    buf = io.BytesIO()
    img.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


def _clamp_box(f: Tuple[float, float, float], t: Tuple[float, float, float]) -> Tuple[List[float], List[float]]:
    f_out = [round(max(-16.0, min(32.0, min(f[i], t[i]))), 3) for i in range(3)]
    t_out = [round(max(-16.0, min(32.0, max(f[i], t[i]))), 3) for i in range(3)]
    return f_out, t_out


def _box(
    f: Tuple[float, float, float],
    t: Tuple[float, float, float],
    tex_key: str,
    uv: Tuple[float, float, float, float] = (0.0, 0.0, 16.0, 16.0),
    rot: Optional[Tuple[Tuple[float, float, float], str, float]] = None,
    shade: bool = True,
) -> Dict[str, Any]:
    fb, tb = _clamp_box(f, t)
    u0, v0, u1, v1 = [round(max(0.0, min(16.0, float(c))), 3) for c in uv]
    faces = {
        fn: {"uv": [u0, v0, u1, v1], "texture": f"#{tex_key}"}
        for fn in ("north", "south", "east", "west", "up", "down")
    }
    el: Dict[str, Any] = {"from": fb, "to": tb, "shade": shade, "faces": faces}
    if rot is not None:
        orig, axis, ang = rot
        snapped = min(STD_ANGLES, key=lambda a: abs(a - float(ang)))
        if snapped != 0.0 and axis in ("x", "y", "z"):
            el["rotation"] = {
                "origin": [round(float(v), 3) for v in orig],
                "axis": axis,
                "angle": snapped,
            }
    return el


def _yz_plane(
    x: float,
    y0: float,
    y1: float,
    z0: float,
    z1: float,
    tex_key: str,
    thickness: float = 0.06,
    shade: bool = True,
    rot: Optional[Tuple[Tuple[float, float, float], str, float]] = None,
) -> Dict[str, Any]:
    """
    Vertical YZ plane matching galaxy_sickle el[7] UV direction 1:1:
      - west (-X normal): uv [0, 0, 16, 16] -> image left (x=0) points to -Z (FORWARD!)
      - east (+X normal): uv [16, 0, 0, 16] -> image left (x=0) ALSO points to -Z (FORWARD!)
    """
    half = max(0.02, thickness * 0.5)
    fb, tb = _clamp_box((x - half, y0, z0), (x + half, y1, z1))
    el: Dict[str, Any] = {
        "from": fb,
        "to": tb,
        "shade": shade,
        "faces": {
            "west": {"uv": [0, 0, 16, 16], "texture": f"#{tex_key}"},
            "east": {"uv": [16, 0, 0, 16], "texture": f"#{tex_key}"},
        },
    }
    if rot is not None:
        orig, axis, ang = rot
        snapped = min(STD_ANGLES, key=lambda a: abs(a - float(ang)))
        if snapped != 0.0 and axis in ("x", "y", "z"):
            el["rotation"] = {"origin": [round(float(v), 3) for v in orig], "axis": axis, "angle": snapped}
    return el


# ==============================================================================
# 1. SPRITE ROTATION TO VERTICAL YZ ORIENTATION (+Y UP, -Z FORWARD = IMAGE LEFT)
# ==============================================================================

def rotate_v5_sprite_vertical(src_png: Path, face_left: bool = False, size: int = 128) -> Image.Image:
    """
    Converts a bottom-left->top-right diagonal 128x128 weapon PNG into a crisp vertical PNG:
      - Hilt sits cleanly at bottom (y ~ size - 4)
      - Blade tip / head sits cleanly at top (y ~ 4)
      - If face_left=True (scythe hook / halberd axe), ensures the heavy upper head extends LEFT (x < size/2)
        so on our YZ plane (west=[0,0,16,16], east=[16,0,0,16]) it points strictly FORWARD (-Z)!
    """
    im = Image.open(src_png).convert("RGBA")
    # PIL rotate(+45) is counter-clockwise: Top-Right moves straight to Top-Center, Bottom-Left to Bottom-Center!
    rot = im.rotate(45.0, resample=Image.Resampling.NEAREST, expand=True)
    arr = np.asarray(rot)
    alpha = arr[:, :, 3] > 20
    ys, xs = np.nonzero(alpha)
    if len(ys) == 0:
        return im.resize((size, size), Image.Resampling.NEAREST)

    y0, y1 = int(ys.min()), int(ys.max())
    x0, x1 = int(xs.min()), int(xs.max())
    crop = rot.crop((x0, y0, x1 + 1, y1 + 1))

    # Scale cleanly to fit inside (size - 8) preserving exact 1:1 aspect ratio
    cw, ch = crop.size
    target = size - 6
    scale = min(target / float(cw), target / float(ch))
    nw = max(8, int(round(cw * scale)))
    nh = max(8, int(round(ch * scale)))
    resized = crop.resize((nw, nh), Image.Resampling.NEAREST)

    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ox = (size - nw) // 2
    oy = size - 3 - nh  # Anchor hilt/pommel consistently near bottom of canvas!
    canvas.paste(resized, (ox, max(2, oy)), resized)

    if face_left:
        # Check center of mass of upper 45% (the scythe hook / halberd axe head)
        c_arr = np.asarray(canvas)
        upper = c_arr[: int(size * 0.48), :, 3] > 20
        uy, ux = np.nonzero(upper)
        if len(ux) > 0 and float(ux.mean()) > (size * 0.5):
            canvas = canvas.transpose(Image.Transpose.FLIP_LEFT_RIGHT)

    return canvas


def _shade_rgb(rgb: Tuple[int, int, int], factor: float) -> Tuple[int, int, int]:
    return (
        max(0, min(255, int(round(rgb[0] * factor)))),
        max(0, min(255, int(round(rgb[1] * factor)))),
        max(0, min(255, int(round(rgb[2] * factor)))),
    )


def make_weapon_parts_texture(
    grip_rgb: Tuple[int, int, int],
    trim_rgb: Tuple[int, int, int],
    spine_rgb: Tuple[int, int, int],
    gem_rgb: Tuple[int, int, int],
    gem_core_rgb: Tuple[int, int, int],
) -> Image.Image:
    """
    Generates a crisp 64x64 4-quadrant shaded pixel-art texture sheet for solid 3D weapon parts:
      - Q0 [0..8, 0..8]   : Wrapped leather/ribbed grip
      - Q1 [8..16, 0..8]  : Forged ornate metal/gold trim (pommel, crossguard, collar)
      - Q2 [0..8, 8..16]  : Beveled central blade spine/metal rib
      - Q3 [8..16, 8..16] : Faceted glowing core crystal with dark bezel
    """
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 255))
    px = im.load()

    # Q0 (0..31, 0..31): Diagonal wrapped leather grip with stitching & shading
    for y in range(32):
        for x in range(32):
            band = (x + y * 2) % 8
            edge_shade = 0.72 if (x < 3 or x > 28) else (1.14 if 10 <= x <= 18 else 0.96)
            if band == 0:
                c = _shade_rgb(grip_rgb, 0.55)
            elif band == 1:
                c = _shade_rgb(grip_rgb, 1.25 * edge_shade)
            else:
                c = _shade_rgb(grip_rgb, edge_shade)
            px[x, y] = (*c, 255)

    # Q1 (32..63, 0..31): Forged ornate metallic guard/trim with bevel border & rivets
    for y in range(32):
        for x in range(32):
            if x == 0 or y == 0 or x == 31 or y == 31:
                c = _shade_rgb(trim_rgb, 0.42)
            elif x == 1 or y == 1 or x == 2 or y == 2:
                c = _shade_rgb(trim_rgb, 1.32)
            elif x >= 29 or y >= 29:
                c = _shade_rgb(trim_rgb, 0.65)
            else:
                diag = 1.0 + 0.14 * math.sin((x + y) * 0.35)
                c = _shade_rgb(trim_rgb, diag)
                if (x in (6, 25) and y in (6, 25)):
                    c = _shade_rgb(trim_rgb, 1.42)
            px[32 + x, y] = (*c, 255)

    # Q2 (0..31, 32..63): Central blade bevel spine (bright center ridge, cool dark bevel)
    for y in range(32):
        for x in range(32):
            dist = abs(x - 15.5) / 15.5
            if x == 0 or x == 31 or y == 0 or y == 31:
                c = _shade_rgb(spine_rgb, 0.48)
            elif dist < 0.22:
                c = _shade_rgb(spine_rgb, 1.35)
            elif dist < 0.55:
                c = _shade_rgb(spine_rgb, 1.05)
            else:
                c = _shade_rgb(spine_rgb, 0.72)
            if y % 6 == 0 and dist < 0.35:
                c = _shade_rgb(gem_rgb, 1.05)
            px[x, 32 + y] = (*c, 255)

    # Q3 (32..63, 32..63): Faceted glowing crystal gem with dark metallic socket frame
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if x < 2 or y < 2 or x > 29 or y > 29:
                c = _shade_rgb(trim_rgb, 0.45)
            elif d < 5.5:
                c = gem_core_rgb
            elif d < 10.5:
                t = (d - 5.5) / 5.0
                c = tuple(int(gem_core_rgb[i] * (1 - t) + gem_rgb[i] * t) for i in range(3))
            else:
                c = _shade_rgb(gem_rgb, 0.68)
            if 9 <= x <= 12 and 9 <= y <= 12:
                c = (255, 255, 255)
            px[32 + x, 32 + y] = (*c, 255)

    return im


# ==============================================================================
# 2. HYBRID-3D KINGDOM WEAPONS BUILDER (GALAXY / BLADE OF PRIDE ARCHITECTURE)
# ==============================================================================

KINGDOM_WEAPON_SPECS = {
    "stormbreaker_greatsword": {
        "face_left": False,
        "grip": (36, 48, 72),
        "trim": (228, 178, 56),
        "spine": (84, 154, 214),
        "gem": (56, 189, 248),
        "gem_core": (224, 248, 255),
        "kind": "greatsword",
    },
    "solarflare_scythe": {
        "face_left": True,
        "grip": (52, 28, 24),
        "trim": (240, 168, 38),
        "spine": (196, 68, 28),
        "gem": (249, 115, 22),
        "gem_core": (254, 249, 195),
        "kind": "scythe",
    },
    "sylvan_fang_halberd": {
        "face_left": True,
        "grip": (68, 48, 30),
        "trim": (184, 150, 72),
        "spine": (38, 128, 74),
        "gem": (34, 197, 94),
        "gem_core": (220, 252, 231),
        "kind": "halberd",
    },
    "abyssal_sovereign_trident": {
        "face_left": False,
        "grip": (28, 24, 48),
        "trim": (118, 92, 178),
        "spine": (54, 112, 148),
        "gem": (147, 51, 234),
        "gem_core": (165, 243, 252),
        "kind": "trident",
    },
}

UV_GRIP = (0.0, 0.0, 8.0, 8.0)
UV_TRIM = (8.0, 0.0, 16.0, 8.0)
UV_SPINE = (0.0, 8.0, 8.0, 16.0)
UV_GEM = (8.0, 8.0, 16.0, 16.0)


def build_hybrid_3d_kingdom_weapon(
    slug: str,
    src_png: Path,
    aura_tex_ref: Optional[str],
    awakened: bool,
    files: Dict[str, bytes],
) -> Tuple[str, Dict[str, Any]]:
    """
    Builds a true Hybrid-3D Blockbench model (Galaxy Sword/Sickle & Blade of Pride architecture):
      - Solid sculpted 3D hilt, pommel, crossguard/collar, and central beveled blade spine
      - Vertical 3-layer high-res 128px YZ blade silhouette (+Y up, -Z forward, ZERO vertical inversion!)
      - Optional Awakened Stage 2 flanking animated .mcmeta aura wraps + glowing core socket (ZERO floating cubes!)
    """
    spec = KINGDOM_WEAPON_SPECS[slug]
    kind = spec["kind"]

    # 1. Persist vertical YZ blade sprite & 64x64 3D shaded parts texture under textures/item/weapons_3d/
    vert_rel = f"item/weapons_3d/{slug}_vert"
    parts_rel = f"item/weapons_3d/{slug}_parts"
    vert_path = f"assets/apexsions/textures/{vert_rel}.png"
    parts_path = f"assets/apexsions/textures/{parts_rel}.png"

    if vert_path not in files:
        vert_im = rotate_v5_sprite_vertical(src_png, face_left=spec["face_left"], size=128)
        files[vert_path] = _png_bytes(vert_im)
    if parts_path not in files:
        parts_im = make_weapon_parts_texture(
            spec["grip"], spec["trim"], spec["spine"], spec["gem"], spec["gem_core"]
        )
        files[parts_path] = _png_bytes(parts_im)

    textures: Dict[str, str] = {
        "blade": f"apexsions:{vert_rel}",
        "parts": f"apexsions:{parts_rel}",
        "particle": f"apexsions:{vert_rel}",
    }
    if awakened and aura_tex_ref:
        textures["aura"] = aura_tex_ref

    els: List[Dict[str, Any]] = []

    # --- A. 3-Layer High-Res Vertical YZ Blade Silhouette (Y = -12..32, Z = -14..30 -> 44x44 aspect 1:1!) ---
    els.append(_yz_plane(8.00, -12.0, 32.0, -14.0, 30.0, "blade", thickness=0.14, shade=True))
    els.append(_yz_plane(7.80, -12.0, 32.0, -14.0, 30.0, "blade", thickness=0.06, shade=True))
    els.append(_yz_plane(8.20, -12.0, 32.0, -14.0, 30.0, "blade", thickness=0.06, shade=True))

    # --- B. Solid Sculpted 3D Hilt, Grip Rings & Pommel (matching Galaxy Sword/Sickle exact grip center) ---
    # Main solid grip shaft (centered right in the player's hand at X=8, Y=0..8, Z=8!)
    els.append(_box((7.1, -6.5, 7.1), (8.9, 8.2, 8.9), "parts", UV_GRIP))
    # 3 sculpted leather/metal grip collar rings
    for ry in (-4.5, -0.5, 3.8):
        els.append(_box((6.85, ry, 6.85), (9.15, ry + 1.1, 9.15), "parts", UV_TRIM))
    # Weighted 3D Pommel + bottom crystal cap
    els.append(_box((6.3, -9.8, 6.3), (9.7, -6.5, 9.7), "parts", UV_TRIM))
    els.append(_box((6.8, -11.4, 6.8), (9.2, -9.6, 9.2), "parts", UV_GEM,
                    rot=((8.0, -10.5, 8.0), "x", 45.0), shade=False))

    # --- C. Weapon-Specific Sculpted 3D Crossguard / Collar / Beveled Blade Spine ---
    core_tex = "aura" if (awakened and aura_tex_ref) else "parts"
    core_uv = (0.0, 0.0, 16.0, 16.0) if (awakened and aura_tex_ref) else UV_GEM

    if kind == "greatsword":
        # Heavy winged 3D crossguard + diamond socket + stepped central greatsword spine
        els.append(_box((6.1, 7.4, 3.2), (9.9, 9.8, 12.8), "parts", UV_TRIM))
        els.append(_box((6.5, 8.6, 0.4), (9.5, 11.2, 4.2), "parts", UV_TRIM,
                        rot=((8.0, 9.0, 3.5), "x", -22.5)))
        els.append(_box((6.5, 8.6, 11.8), (9.5, 11.2, 15.6), "parts", UV_TRIM,
                        rot=((8.0, 9.0, 12.5), "x", 22.5)))
        # Raised 3D diamond core crystal inside crossguard
        els.append(_box((5.7, 7.2, 6.4), (10.3, 10.6, 9.6), core_tex, core_uv,
                        rot=((8.0, 8.9, 8.0), "x", 45.0), shade=False))
        # Multi-tier 3D beveled central fuller spine running up blade
        els.append(_box((7.25, 9.8, 6.4), (8.75, 24.5, 9.6), "parts", UV_SPINE))
        els.append(_box((7.45, 24.5, 6.9), (8.55, 29.5, 9.1), "parts", UV_SPINE))
        els.append(_box((7.60, 10.5, 7.25), (8.40, 26.5, 8.75), core_tex, core_uv, shade=False))
        # Sculpted flanking blade bevel shoulders
        els.append(_box((7.55, 11.0, 5.2), (8.45, 23.0, 6.5), "parts", UV_SPINE))
        els.append(_box((7.55, 11.0, 9.5), (8.45, 23.0, 10.8), "parts", UV_SPINE))

    elif kind == "scythe":
        # Tall reinforced polearm shaft + sun-collar + swept forward curved 3D scythe spine (-Z!)
        els.append(_box((7.15, 8.2, 7.15), (8.85, 23.8, 8.85), "parts", UV_GRIP))
        for ry in (12.0, 17.5):
            els.append(_box((6.85, ry, 6.85), (9.15, ry + 1.2, 9.15), "parts", UV_TRIM))
        # Ornate 3D sun-collar socket at top of shaft
        els.append(_box((6.1, 21.8, 5.6), (9.9, 26.4, 11.2), "parts", UV_TRIM))
        els.append(_box((5.7, 22.6, 6.6), (10.3, 25.8, 9.8), core_tex, core_uv,
                        rot=((8.0, 24.2, 8.2), "x", 45.0), shade=False))
        # Rear dragon-fin counter-spike (+Z)
        els.append(_box((7.2, 23.2, 10.5), (8.8, 25.4, 15.2), "parts", UV_TRIM,
                        rot=((8.0, 24.2, 10.8), "x", 22.5)))
        # Stepped 3D curved scythe spine arching FORWARD (-Z) and curving downward!
        els.append(_box((7.25, 23.8, 0.5), (8.75, 26.4, 7.2), "parts", UV_SPINE))
        els.append(_box((7.35, 21.6, -5.6), (8.65, 24.4, 1.2), "parts", UV_SPINE,
                        rot=((8.0, 24.0, 0.8), "x", -22.5)))
        els.append(_box((7.50, 16.5, -10.4), (8.50, 22.0, -4.6), "parts", UV_SPINE,
                        rot=((8.0, 21.5, -5.2), "x", -45.0)))

    elif kind == "halberd":
        # Tall bronze-root polearm shaft + emerald axe socket + forward bearded axe spine (-Z) + rear fang (+Z) + top spear!
        els.append(_box((7.15, 8.2, 7.15), (8.85, 23.5, 8.85), "parts", UV_GRIP))
        for ry in (11.5, 16.5):
            els.append(_box((6.85, ry, 6.85), (9.15, ry + 1.1, 9.15), "parts", UV_TRIM))
        # Ornate 3D halberd head collar
        els.append(_box((6.1, 18.8, 6.0), (9.9, 24.6, 10.4), "parts", UV_TRIM))
        els.append(_box((5.7, 20.0, 6.7), (10.3, 23.4, 9.7), core_tex, core_uv,
                        rot=((8.0, 21.7, 8.2), "x", 45.0), shade=False))
        # Forward 3D crescent bearded axe blade core (-Z)
        els.append(_box((7.3, 18.2, 0.4), (8.7, 24.2, 6.4), "parts", UV_SPINE))
        els.append(_box((7.45, 15.8, -3.2), (8.55, 25.4, 1.2), "parts", UV_SPINE))
        # Rear armor-piercing wolf-fang pick (+Z)
        els.append(_box((7.3, 20.6, 10.2), (8.7, 22.8, 15.6), "parts", UV_TRIM,
                        rot=((8.0, 21.7, 10.5), "x", -22.5)))
        # Top 3D diamond spearhead spire
        els.append(_box((7.25, 24.6, 6.7), (8.75, 29.8, 9.3), "parts", UV_SPINE))
        els.append(_box((7.55, 29.5, 7.3), (8.45, 31.8, 8.7), "parts", UV_GEM, shade=False))

    else:  # trident
        # Banded abyssal shaft + 3D crown fork crossbar + 3 beveled 3D trident prongs + singularity core!
        els.append(_box((7.15, 8.2, 7.15), (8.85, 18.5, 8.85), "parts", UV_GRIP))
        for ry in (11.2, 15.2):
            els.append(_box((6.85, ry, 6.85), (9.15, ry + 1.1, 9.15), "parts", UV_TRIM))
        # Sculpted 3D crown fork crossbar
        els.append(_box((6.1, 17.6, 2.2), (9.9, 20.6, 13.8), "parts", UV_TRIM))
        # Central abyssal singularity crystal nestled inside the fork socket!
        els.append(_box((5.7, 18.6, 6.4), (10.3, 22.2, 9.6), core_tex, core_uv,
                        rot=((8.0, 20.4, 8.0), "x", 45.0), shade=False))
        # Center tall beveled lance prong
        els.append(_box((7.25, 20.6, 6.8), (8.75, 28.8, 9.2), "parts", UV_SPINE))
        els.append(_box((7.50, 28.5, 7.3), (8.50, 31.8, 8.7), "parts", UV_GEM, shade=False))
        # Front (-Z) and Rear (+Z) twin jagged outer prongs
        els.append(_box((7.35, 19.8, 1.4), (8.65, 27.6, 3.6), "parts", UV_SPINE,
                        rot=((8.0, 20.0, 2.5), "x", -22.5)))
        els.append(_box((7.35, 19.8, 12.4), (8.65, 27.6, 14.6), "parts", UV_SPINE,
                        rot=((8.0, 20.0, 13.5), "x", 22.5)))

    # --- D. Awakened Stage 2: Dual Flanking Animated .mcmeta Aura Wraps (Blade of Pride / Galaxy Style — ZERO Floating Cubes!) ---
    if awakened and aura_tex_ref:
        ay0, ay1, az0, az1 = (11.0, 30.5, 1.5, 14.5) if kind in ("greatsword", "trident") else (12.5, 29.5, -10.5, 13.5)
        els.append(_yz_plane(7.38, ay0, ay1, az0, az1, "aura", thickness=0.05, shade=False))
        els.append(_yz_plane(8.62, ay0, ay1, az0, az1, "aura", thickness=0.05, shade=False))

    # --- E. Calibrated Display Transforms (exact Galaxy Sword / Galaxy Sickle vertical standard) ---
    s3 = 0.88 if awakened else 0.84
    model_doc: Dict[str, Any] = {
        "gui_light": "front",
        "textures": textures,
        "elements": els,
        "display": {
            "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0.0, 2.5, 1.5], "scale": [s3, s3, s3]},
            "thirdperson_lefthand":  {"rotation": [0, 0, 0], "translation": [0.0, 2.5, 1.5], "scale": [s3, s3, s3]},
            "firstperson_righthand": {"rotation": [-10, -5, 4], "translation": [1.5, 2.5, 0.5], "scale": [0.58, 0.58, 0.58]},
            "firstperson_lefthand":  {"rotation": [-10, -5, 4], "translation": [1.5, 2.5, 0.5], "scale": [0.58, 0.58, 0.58]},
            "ground":                {"rotation": [0, 0, 45], "translation": [0.0, 3.0, 0.0], "scale": [0.42, 0.42, 0.42]},
            "gui":                   {"rotation": [0, -90, 45], "translation": [0.0, -1.2, 0.0], "scale": [0.36, 0.36, 0.36]},
            "fixed":                 {"rotation": [0, -90, 0], "translation": [0.0, -1.0, 0.0], "scale": [0.48, 0.48, 0.48]},
        },
    }
    out_slug = f"{slug}_awakened" if awakened else slug
    return out_slug, model_doc


# ==============================================================================
# 3. 8 SCULPTED 3D SKILL PROP MODELS (CMD 6053..6060 on minecraft:amethyst_shard)
# ==============================================================================

def _make_magic_circle_tex(core_rgb: Tuple[int, int, int], mid_rgb: Tuple[int, int, int], outer_rgb: Tuple[int, int, int]) -> Image.Image:
    S = 64
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = im.load()
    cx, cy = 31.5, 31.5
    for y in range(S):
        for x in range(S):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            # Outer double arcane ring with rune notches
            if 28.0 <= r <= 30.2:
                px[x, y] = (*outer_rgb, 245)
            elif 24.5 <= r <= 26.2 and int((ang + math.pi) / (2 * math.pi) * 24) % 2 == 0:
                px[x, y] = (*core_rgb, 245)
            elif 19.5 <= r <= 21.0:
                px[x, y] = (*mid_rgb, 235)
            elif 9.5 <= r <= 11.0:
                px[x, y] = (*core_rgb, 245)
            # 6-point hexagram rune spokes
            if 10.5 <= r <= 28.0:
                for k in range(6):
                    a0 = k * math.pi / 3.0
                    a1 = ((k + 2) % 6) * math.pi / 3.0
                    x0, y0 = math.cos(a0) * 27.5, math.sin(a0) * 27.5
                    x1, y1 = math.cos(a1) * 27.5, math.sin(a1) * 27.5
                    vx, vy = x1 - x0, y1 - y0
                    l2 = vx * vx + vy * vy
                    t = max(0.0, min(1.0, ((dx - x0) * vx + (dy - y0) * vy) / l2))
                    dist = math.hypot(dx - (x0 + t * vx), dy - (y0 + t * vy))
                    if dist <= 1.05:
                        px[x, y] = (*core_rgb, 250) if dist <= 0.6 else (*mid_rgb, 220)
                        break
            if r <= 3.8:
                px[x, y] = (*core_rgb, 255)
    return im


def _make_vortex_disk_tex(core_rgb: Tuple[int, int, int], mid_rgb: Tuple[int, int, int], dark_rgb: Tuple[int, int, int]) -> Image.Image:
    S = 64
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = im.load()
    cx, cy = 31.5, 31.5
    for y in range(S):
        for x in range(S):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            if 7.5 <= r <= 30.5:
                swirl = math.sin(ang * 3.0 + r * 0.42)
                if r <= 12.0:
                    px[x, y] = (*core_rgb, 250)
                elif swirl > 0.15:
                    px[x, y] = (*mid_rgb, 235)
                elif swirl > -0.35:
                    px[x, y] = (*dark_rgb, 210)
    return im


def _make_faceted_prop_tex(base_rgb: Tuple[int, int, int], edge_rgb: Tuple[int, int, int], vein_rgb: Tuple[int, int, int]) -> Image.Image:
    im = Image.new("RGBA", (32, 32), (*base_rgb, 255))
    px = im.load()
    for y in range(32):
        for x in range(32):
            if x == 0 or y == 0 or x == 31 or y == 31:
                px[x, y] = (*_shade_rgb(base_rgb, 0.45), 255)
            elif x <= 2 or y <= 2:
                px[x, y] = (*edge_rgb, 255)
            elif (x + y) % 9 == 0 or abs(x - y) <= 1:
                px[x, y] = (*vein_rgb, 255)
            else:
                n = 0.88 + 0.18 * math.sin(x * 0.6) * math.cos(y * 0.5)
                px[x, y] = (*_shade_rgb(base_rgb, n), 255)
    return im


def build_3d_skill_props(files: Dict[str, bytes]) -> List[Tuple[int, str]]:
    """Builds all 8 custom sculpted 3D Skill Props (CMD 6053..6060) under textures/item/vfx/."""
    entries: List[Tuple[int, str]] = []

    def emit(cmd: int, slug: str, model_doc: Dict[str, Any]) -> None:
        files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps(model_doc, indent=2).encode("utf-8")
        entries.append((cmd, slug))

    # 6053 & 6054: 2-Layer Arcane Magic Circles (Gold & Void)
    for cmd, slug, cols in [
        (6053, "vfx_3d_magic_circle_gold", ((254, 249, 195), (250, 204, 21), (234, 88, 12))),
        (6054, "vfx_3d_magic_circle_void", ((224, 242, 254), (168, 85, 247), (76, 29, 149))),
    ]:
        trel = f"item/vfx/{slug}"
        files[f"assets/apexsions/textures/{trel}.png"] = _png_bytes(_make_magic_circle_tex(*cols))
        els = [
            {
                "from": [-15.0, 7.85, -15.0], "to": [31.0, 7.95, 31.0], "shade": False,
                "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#0"}, "down": {"uv": [0, 0, 16, 16], "texture": "#0"}},
            },
            {
                "from": [-11.0, 8.25, -11.0], "to": [27.0, 8.35, 27.0], "shade": False,
                "rotation": {"origin": [8.0, 8.3, 8.0], "axis": "y", "angle": 22.5},
                "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#0"}, "down": {"uv": [0, 0, 16, 16], "texture": "#0"}},
            },
        ]
        emit(cmd, slug, {"textures": {"0": f"apexsions:{trel}", "particle": f"apexsions:{trel}"}, "elements": els})

    # 6055 & 6056: 3D Polyhedral Falling Meteors (Fire & Cosmic)
    for cmd, slug, crust, edge, core in [
        (6055, "vfx_3d_meteor_fire",   (42, 22, 24), (249, 115, 22), (254, 240, 138)),
        (6056, "vfx_3d_meteor_cosmic", (28, 22, 54), (168, 85, 247), (103, 232, 249)),
    ]:
        t_crust = f"item/vfx/{slug}_crust"
        t_core = f"item/vfx/{slug}_core"
        files[f"assets/apexsions/textures/{t_crust}.png"] = _png_bytes(_make_faceted_prop_tex(crust, edge, edge))
        files[f"assets/apexsions/textures/{t_core}.png"] = _png_bytes(_make_faceted_prop_tex(edge, core, core))
        els = [
            # Glowing molten/cosmic core
            _box((2.5, 2.5, 2.5), (13.5, 13.5, 13.5), "core", shade=False),
            # Angled polyhedral outer rock armor slabs
            _box((1.5, 1.5, 1.5), (14.5, 14.5, 14.5), "crust", rot=((8, 8, 8), "y", 45.0), shade=False),
            _box((2.0, 1.0, 2.0), (14.0, 15.0, 14.0), "crust", rot=((8, 8, 8), "x", 22.5), shade=False),
            _box((2.0, 1.0, 2.0), (14.0, 15.0, 14.0), "crust", rot=((8, 8, 8), "z", -22.5), shade=False),
            # Trailing flame/comet spikes pointing upward (+Y)
            _box((4.5, 12.5, 4.5), (11.5, 21.5, 11.5), "core", rot=((8, 16, 8), "y", 45.0), shade=False),
            _box((6.0, 18.0, 6.0), (10.0, 27.5, 10.0), "core", shade=False),
        ]
        emit(cmd, slug, {
            "textures": {"crust": f"apexsions:{t_crust}", "core": f"apexsions:{t_core}", "particle": f"apexsions:{t_core}"},
            "elements": els,
        })

    # 6057: Giant 3D Falling Sky Sword (pointing straight DOWN -Y for Sky Sword Rain!)
    t_sw_blade = "item/vfx/vfx_3d_falling_sword_blade"
    t_sw_hilt = "item/vfx/vfx_3d_falling_sword_hilt"
    files[f"assets/apexsions/textures/{t_sw_blade}.png"] = _png_bytes(_make_faceted_prop_tex((56, 189, 248), (224, 248, 255), (255, 255, 255)))
    files[f"assets/apexsions/textures/{t_sw_hilt}.png"] = _png_bytes(_make_faceted_prop_tex((234, 179, 8), (254, 240, 138), (120, 80, 18)))
    els_sword = [
        # Sharp tapered blade pointing DOWN to Y=-15
        _box((6.8, -14.8, 6.8), (9.2, -9.5, 9.2), "blade", rot=((8, -12, 8), "y", 45.0), shade=False),
        _box((6.2, -9.8, 5.4), (9.8, 15.5, 10.6), "blade", shade=False),
        _box((7.3, -12.5, 4.2), (8.7, 15.5, 11.8), "blade", shade=False),
        # Winged golden crossguard at top (Y=15.5..19.0)
        _box((5.2, 15.5, 0.5), (10.8, 18.8, 15.5), "hilt", shade=False),
        _box((6.0, 17.0, -3.5), (10.0, 20.5, 2.0), "hilt", rot=((8, 17.5, 1.0), "x", 22.5), shade=False),
        _box((6.0, 17.0, 14.0), (10.0, 20.5, 19.5), "hilt", rot=((8, 17.5, 15.0), "x", -22.5), shade=False),
        # Grip & glowing pommel at Y=19..30
        _box((6.8, 18.8, 6.8), (9.2, 27.5, 9.2), "hilt", shade=False),
        _box((5.8, 27.2, 5.8), (10.2, 31.2, 10.2), "blade", rot=((8, 29.2, 8), "y", 45.0), shade=False),
    ]
    emit(6057, "vfx_3d_falling_sword", {
        "textures": {"blade": f"apexsions:{t_sw_blade}", "hilt": f"apexsions:{t_sw_hilt}", "particle": f"apexsions:{t_sw_blade}"},
        "elements": els_sword,
    })

    # 6058: Rising 3D Jagged Ice Spike Pillar
    t_ice = "item/vfx/vfx_3d_ice_spike"
    files[f"assets/apexsions/textures/{t_ice}.png"] = _png_bytes(_make_faceted_prop_tex((56, 189, 248), (224, 248, 255), (186, 230, 253)))
    els_ice = [
        _box((3.5, 0.0, 3.5), (12.5, 11.0, 12.5), "0", rot=((8, 5, 8), "y", 45.0), shade=False),
        _box((4.8, 9.5, 4.8), (11.2, 21.0, 11.2), "0", rot=((8, 15, 8), "y", 22.5), shade=False),
        _box((6.2, 19.5, 6.2), (9.8, 30.8, 9.8), "0", shade=False),
        _box((1.5, 0.0, 5.0), (6.5, 13.5, 10.5), "0", rot=((4, 0, 8), "z", 22.5), shade=False),
        _box((9.5, 0.0, 5.0), (14.5, 12.5, 10.5), "0", rot=((12, 0, 8), "z", -22.5), shade=False),
        _box((5.0, 0.0, 1.5), (10.5, 11.5, 6.5), "0", rot=((8, 0, 4), "x", -22.5), shade=False),
    ]
    emit(6058, "vfx_3d_ice_spike", {"textures": {"0": f"apexsions:{t_ice}", "particle": f"apexsions:{t_ice}"}, "elements": els_ice})

    # 6059: Rising 3D Emerald Thorn Spire
    t_thorn = "item/vfx/vfx_3d_thorn_spire"
    t_leaf = "item/vfx/vfx_3d_thorn_glow"
    files[f"assets/apexsions/textures/{t_thorn}.png"] = _png_bytes(_make_faceted_prop_tex((22, 78, 44), (34, 197, 94), (16, 48, 28)))
    files[f"assets/apexsions/textures/{t_leaf}.png"] = _png_bytes(_make_faceted_prop_tex((34, 197, 94), (187, 247, 208), (220, 252, 231)))
    els_thorn = [
        _box((4.0, 0.0, 4.0), (12.0, 12.0, 12.0), "bark", rot=((8, 6, 8), "y", 22.5)),
        _box((5.2, 10.5, 5.2), (10.8, 22.0, 10.8), "bark", rot=((8, 16, 8), "y", -22.5)),
        _box((6.5, 20.5, 6.5), (9.5, 31.0, 9.5), "glow", shade=False),
        # Protruding glowing emerald thorn barbs
        _box((1.5, 6.0, 6.8), (6.0, 11.5, 9.2), "glow", rot=((5, 8, 8), "z", 45.0), shade=False),
        _box((10.0, 11.0, 6.8), (14.5, 16.5, 9.2), "glow", rot=((11, 13, 8), "z", -45.0), shade=False),
        _box((6.8, 15.5, 1.5), (9.2, 21.0, 6.0), "glow", rot=((8, 18, 5), "x", -45.0), shade=False),
        _box((6.8, 18.0, 10.0), (9.2, 23.5, 14.5), "glow", rot=((8, 20, 11), "x", 45.0), shade=False),
    ]
    emit(6059, "vfx_3d_thorn_spire", {
        "textures": {"bark": f"apexsions:{t_thorn}", "glow": f"apexsions:{t_leaf}", "particle": f"apexsions:{t_leaf}"},
        "elements": els_thorn,
    })

    # 6060: 3D Spinning Black Hole Singularity Vortex
    t_bh_core = "item/vfx/vfx_3d_vortex_core"
    t_bh_ring = "item/vfx/vfx_3d_vortex_disk"
    files[f"assets/apexsions/textures/{t_bh_core}.png"] = _png_bytes(_make_faceted_prop_tex((10, 6, 20), (147, 51, 234), (56, 189, 248)))
    files[f"assets/apexsions/textures/{t_bh_ring}.png"] = _png_bytes(_make_vortex_disk_tex((224, 242, 254), (168, 85, 247), (59, 7, 100)))
    els_bh = [
        _box((4.5, 4.5, 4.5), (11.5, 11.5, 11.5), "core", shade=False),
        _box((5.2, 5.2, 5.2), (10.8, 10.8, 10.8), "core", rot=((8, 8, 8), "y", 45.0), shade=False),
        {
            "from": [-14.0, 7.9, -14.0], "to": [30.0, 8.1, 30.0], "shade": False,
            "rotation": {"origin": [8.0, 8.0, 8.0], "axis": "x", "angle": 22.5},
            "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#ring"}, "down": {"uv": [0, 0, 16, 16], "texture": "#ring"}},
        },
        {
            "from": [-11.0, 7.9, -11.0], "to": [27.0, 8.1, 27.0], "shade": False,
            "rotation": {"origin": [8.0, 8.0, 8.0], "axis": "z", "angle": -22.5},
            "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#ring"}, "down": {"uv": [0, 0, 16, 16], "texture": "#ring"}},
        },
    ]
    emit(6060, "vfx_3d_vortex_ring", {
        "textures": {"core": f"apexsions:{t_bh_core}", "ring": f"apexsions:{t_bh_ring}", "particle": f"apexsions:{t_bh_ring}"},
        "elements": els_bh,
    })

    return entries


# ==============================================================================
# 4. 17 BESPOKE 32x32 PIXEL-ART GUI ICONS (CMD 7151..7184 on minecraft:paper)
# ==============================================================================

def sample_armor_palette(layer1_bytes: Optional[bytes], fallback: Tuple[Tuple[int, int, int], Tuple[int, int, int], Tuple[int, int, int]]) -> Tuple[Tuple[int, int, int], Tuple[int, int, int], Tuple[int, int, int]]:
    """Extracts (primary, trim, accent) RGB from a humanoid armor layer_1.png torso region."""
    if not layer1_bytes:
        return fallback
    try:
        im = Image.open(io.BytesIO(layer1_bytes)).convert("RGBA")
        w, h = im.size
        # Humanoid torso chestplate occupies roughly x=[16..40]/64, y=[16..32]/32
        box = (int(w * 16 / 64), int(h * 16 / 32), int(w * 40 / 64), int(h * 31 / 32))
        crop = np.asarray(im.crop(box))
        opaque = crop[crop[:, :, 3] > 180][:, :3]
        if len(opaque) < 16:
            return fallback
        luma = opaque[:, 0] * 0.30 + opaque[:, 1] * 0.59 + opaque[:, 2] * 0.11
        sat = opaque.max(axis=1).astype(float) - opaque.min(axis=1).astype(float)
        # Mid-body primary
        primary = tuple(int(v) for v in np.median(opaque[(luma >= np.percentile(luma, 25)) & (luma <= np.percentile(luma, 75))], axis=0))
        # Bright metallic trim
        bright = opaque[luma >= np.percentile(luma, 80)]
        trim = tuple(int(v) for v in np.median(bright, axis=0)) if len(bright) > 0 else fallback[1]
        # Most vivid saturated gem/accent
        vivid = opaque[sat >= np.percentile(sat, 85)]
        accent = tuple(int(v) for v in np.median(vivid, axis=0)) if len(vivid) > 0 else fallback[2]
        return primary, trim, accent
    except Exception:
        return fallback


def draw_chestplate_icon(primary: Tuple[int, int, int], trim: Tuple[int, int, int], accent: Tuple[int, int, int]) -> Image.Image:
    """Crisp 32x32 RPG armored cuirass icon with pauldrons, metallic shading, central crest, and dark outline."""
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    dark = _shade_rgb(primary, 0.35)
    mid = primary
    hi = _shade_rgb(primary, 1.32)
    outline = (14, 16, 22, 255)

    # Silhouette mask (pauldrons + chestplate + waist tasset)
    polys = [
        [(3, 6), (11, 4), (13, 8), (19, 8), (21, 4), (29, 6), (29, 15), (24, 16), (24, 27), (16, 29), (8, 27), (8, 16), (3, 15)],
    ]
    d.polygon(polys[0], fill=(*mid, 255), outline=outline)
    # Pauldron top trim plates
    d.rectangle([4, 6, 11, 13], fill=(*trim, 255), outline=outline)
    d.rectangle([20, 6, 27, 13], fill=(*trim, 255), outline=outline)
    d.line([(5, 7), (10, 7)], fill=(*_shade_rgb(trim, 1.35), 255))
    d.line([(21, 7), (26, 7)], fill=(*_shade_rgb(trim, 1.35), 255))
    # Chest bevel plates
    d.rectangle([9, 10, 22, 25], fill=(*mid, 255))
    d.rectangle([10, 10, 14, 24], fill=(*hi, 255))
    d.rectangle([18, 10, 22, 24], fill=(*dark, 255))
    # Metallic V-trim & belt
    d.line([(9, 11), (16, 17), (22, 11)], fill=(*trim, 255), width=2)
    d.rectangle([8, 22, 23, 24], fill=(*trim, 255))
    # Glowing core emblem gem on sternum
    d.polygon([(16, 12), (19, 15), (16, 19), (13, 15)], fill=(*accent, 255), outline=outline)
    d.point((15, 14), fill=(255, 255, 255, 255))
    d.point((16, 14), fill=(255, 255, 255, 255))
    return im


def draw_aura_emblem_icon(c_core: Tuple[int, int, int], c_ring: Tuple[int, int, int], style: str) -> Image.Image:
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = im.load()
    cx, cy = 15.5, 15.5
    for y in range(32):
        for x in range(32):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            if style == "sun" and (9.0 <= r <= 12.2 or (r <= 14.5 and abs(math.sin(ang * 4)) < 0.25)):
                px[x, y] = (*c_core, 255) if r < 10.6 else (*c_ring, 255)
            elif style == "flame" and (8.5 <= r <= 12.5 or (dy < 2 and r < 14.2 and abs(dx) < 8 - dy * 0.4)):
                px[x, y] = (*c_core, 255) if r < 10.0 else (*c_ring, 255)
            elif style == "petal":
                petal = 10.5 + 3.2 * math.sin(ang * 5.0)
                if 4.5 <= r <= petal:
                    px[x, y] = (*c_core, 255) if r < 8.5 else (*c_ring, 255)
            elif style == "void":
                if 9.2 <= r <= 12.4 or r <= 4.2:
                    px[x, y] = (*c_ring, 255) if r > 6 else (*c_core, 255)
                elif abs(dx) <= 1.2 and r <= 14.5 or abs(dy) <= 1.2 and r <= 14.5:
                    px[x, y] = (*c_core, 240)
            elif style == "spark":
                if 8.5 <= r <= 11.8:
                    px[x, y] = (*c_ring, 255)
                if (abs(dx) <= 1.5 and r <= 14.5) or (abs(dy) <= 1.5 and r <= 14.5) or (abs(abs(dx) - abs(dy)) <= 1.1 and r <= 11.5):
                    px[x, y] = (*c_core, 255)
    # Crisp 1px dark outline
    arr = np.array(im, copy=True)
    op = arr[:, :, 3] > 0
    pad = np.pad(op, 1, mode="constant", constant_values=False)
    nbr = pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]
    border = (~op) & nbr
    arr[border] = [16, 18, 26, 255]
    return Image.fromarray(arr, "RGBA")


def draw_trail_boot_icon(boot_rgb: Tuple[int, int, int], spark_rgb: Tuple[int, int, int]) -> Image.Image:
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    ol = (14, 16, 22, 255)
    # Stylized RPG winged boot on right + elemental trail streaks behind left
    d.polygon([(14, 8), (22, 8), (22, 19), (28, 21), (28, 26), (12, 26), (12, 19), (14, 17)], fill=(*boot_rgb, 255), outline=ol)
    d.rectangle([15, 9, 21, 12], fill=(*_shade_rgb(boot_rgb, 1.35), 255))
    d.rectangle([13, 24, 27, 26], fill=(*_shade_rgb(boot_rgb, 0.45), 255))
    # Wing flare at ankle
    d.polygon([(14, 12), (8, 9), (10, 14), (14, 16)], fill=(*spark_rgb, 255), outline=ol)
    # Elemental speed streaks & sparks behind boot
    for sx, sy, w in [(3, 18, 7), (5, 22, 6), (2, 25, 8)]:
        d.rectangle([sx, sy, sx + w, sy + 1], fill=(*spark_rgb, 255))
    for px0, py0 in [(5, 14), (8, 20), (4, 27)]:
        d.rectangle([px0, py0, px0 + 1, py0 + 1], fill=(255, 255, 255, 255))
    return im


def draw_kill_fx_icon(c_core: Tuple[int, int, int], c_edge: Tuple[int, int, int], kind: str) -> Image.Image:
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    ol = (14, 16, 22, 255)
    if kind == "lightning":
        d.polygon([(19, 3), (9, 16), (16, 16), (12, 29), (24, 14), (17, 14)], fill=(*c_edge, 255), outline=ol)
        d.polygon([(18, 6), (12, 15), (17, 15), (14, 25), (21, 15), (16, 15)], fill=(*c_core, 255))
    elif kind == "firework":
        for ang_deg in range(0, 360, 45):
            a = math.radians(ang_deg)
            x1, y1 = int(16 + math.cos(a) * 12), int(16 + math.sin(a) * 12)
            d.line([(16, 16), (x1, y1)], fill=(*c_edge, 255), width=2)
            d.rectangle([x1 - 1, y1 - 1, x1 + 1, y1 + 1], fill=(*c_core, 255))
        d.ellipse([11, 11, 21, 21], fill=(*c_core, 255), outline=ol)
    elif kind == "nova":
        d.ellipse([5, 5, 27, 27], fill=(*c_edge, 255), outline=ol)
        d.ellipse([9, 9, 23, 23], fill=(*c_core, 255))
        for ang_deg in range(0, 360, 60):
            a = math.radians(ang_deg)
            x1, y1 = int(16 + math.cos(a) * 14), int(16 + math.sin(a) * 14)
            d.line([(16, 16), (x1, y1)], fill=(255, 255, 255, 255), width=1)
    else:  # skull
        d.rounded_rectangle([7, 5, 25, 21], radius=5, fill=(*c_edge, 255), outline=ol)
        d.rectangle([10, 20, 22, 27], fill=(*c_edge, 255), outline=ol)
        d.rectangle([10, 11, 14, 15], fill=(*c_core, 255))
        d.rectangle([18, 11, 22, 15], fill=(*c_core, 255))
        d.rectangle([15, 16, 17, 19], fill=ol)
        for tx in (12, 16, 20):
            d.line([(tx, 22), (tx, 26)], fill=ol)
    return im


def build_bespoke_cosmetic_icons(
    files: Dict[str, bytes],
    armor_layer1_map: Dict[str, Optional[bytes]],
) -> List[Tuple[int, str]]:
    """Generates all 17 bespoke 32x32 pixel-art GUI icons (CMD 7151..7184) under textures/item/cosmetics/."""
    entries: List[Tuple[int, str]] = []

    def emit_icon(cmd: int, slug: str, img: Image.Image) -> None:
        trel = f"item/cosmetics/{slug}"
        files[f"assets/apexsions/textures/{trel}.png"] = _png_bytes(img)
        files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"apexsions:{trel}"},
        }, indent=2).encode("utf-8")
        entries.append((cmd, slug))

    # 7151..7153: 3 Armor Skin Chestplate Icons sampled directly from layer_1.png
    armor_fallbacks = [
        (7151, "cosmetic_icon_armor_envy",    "envy_knight", ((20, 122, 92),  (160, 214, 210), (34, 211, 238))),
        (7152, "cosmetic_icon_armor_crimson", "vel_crimson", ((148, 26, 36),  (234, 179, 52),  (249, 115, 22))),
        (7153, "cosmetic_icon_armor_sloth",   "sloth_evo",   ((88, 36, 138),  (196, 164, 234), (244, 114, 182))),
    ]
    for cmd, slug, aid, fb in armor_fallbacks:
        p, tr, ac = sample_armor_palette(armor_layer1_map.get(aid), fb)
        emit_icon(cmd, slug, draw_chestplate_icon(p, tr, ac))

    # 7161..7165: 5 Legacy Aura Emblem Icons
    for cmd, slug, c_core, c_ring, st in [
        (7161, "cosmetic_icon_aura_zenith_halo",    (254, 249, 195), (245, 158, 11),  "sun"),
        (7162, "cosmetic_icon_aura_sol_flame",      (254, 240, 138), (220, 38, 38),   "flame"),
        (7163, "cosmetic_icon_aura_sylva_blossom",  (251, 207, 232), (34, 197, 94),   "petal"),
        (7164, "cosmetic_icon_aura_void_orbit",     (224, 242, 254), (147, 51, 234),  "void"),
        (7165, "cosmetic_icon_aura_celestial_halo", (224, 248, 255), (14, 165, 233),  "spark"),
    ]:
        emit_icon(cmd, slug, draw_aura_emblem_icon(c_core, c_ring, st))

    # 7171..7175: 5 Trail Boot/Spark Icons
    for cmd, slug, b_rgb, s_rgb in [
        (7171, "cosmetic_icon_trail_flame",  (180, 48, 28),  (251, 146, 60)),
        (7172, "cosmetic_icon_trail_cherry", (168, 56, 118), (249, 168, 212)),
        (7173, "cosmetic_icon_trail_rune",   (56, 78, 178),  (125, 211, 252)),
        (7174, "cosmetic_icon_trail_spark",  (202, 138, 16), (254, 240, 138)),
        (7175, "cosmetic_icon_trail_gold",   (234, 179, 8),  (254, 249, 195)),
    ]:
        emit_icon(cmd, slug, draw_trail_boot_icon(b_rgb, s_rgb))

    # 7181..7184: 4 Kill Effect Emblem Icons
    for cmd, slug, c_core, c_edge, kind in [
        (7181, "cosmetic_icon_kill_lightning", (224, 248, 255), (14, 165, 233), "lightning"),
        (7182, "cosmetic_icon_kill_confetti",  (254, 240, 138), (244, 114, 182),"firework"),
        (7183, "cosmetic_icon_kill_nova",      (254, 215, 170), (220, 38, 38),  "nova"),
        (7184, "cosmetic_icon_kill_void_skull",(245, 208, 254), (126, 34, 206), "skull"),
    ]:
        emit_icon(cmd, slug, draw_kill_fx_icon(c_core, c_edge, kind))

    return entries
