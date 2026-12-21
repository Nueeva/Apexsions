#!/usr/bin/env python3
"""
Apexsions Master VFX, Legendary Weapons, 3D Cosmetics & Audio Pack Layer Builder (V5 Hybrid Powerhouse).

Layers cleanly on top of the base Apexsions-RP (built by build_resource_pack.py + build_custom_fish_pack.py):
  - Preserves 100% of existing fonts, rank badges, 6 Fisch rods, 4 baits, 10 bobbers, 36 3D fish, keys,
    dual fishing_hook.png paths (1.21.4 + 26.1+), and Stellarity overlays.
  - Adds:
      * 4 Original Apexsions V5 Signature Kingdom Weapons (Base CMD 5001..5004 + Awakened .mcmeta Aura CMD 5011..5014)
      * 12 Converted Brutal Legends F4 / EBT Animated 3D Weapons (CIT -> Vanilla CMD 5021..5032, 0% OptiFine!)
      * Full Galaxy Weapon, Tool & Tier-7 Mythic Fishing Rod Set (CMD 1007 + _cast, 5041..5054)
      * 44 3D Cosmetics on minecraft:paper (19 Wings/Capes CMD 7001..7021, 15 Crowns/Horns/Halos CMD 7101..7115,
        10 Animated Pixel Auras CMD 7201..7210)
      * 3 Native Minecraft 1.21.4-26.4 Custom Armor Skins (assets/apexsions/equipment/*.json, 0% OptiFine!)
      * 36 Multi-Layer Pixel-Art Combat & Ecosystem VFX Models on minecraft:amethyst_shard (CMD 6001..6036),
        combining 128px hard-edged 3D curved slashes, 3D ground shatter shards, and 24 compiled effects1.zip
        frame-by-frame .mcmeta (20 FPS) pixel animations!
      * 52 LittleRoom Oathbreaker & CrownSplitter AAA OGG sound effects + sounds.json!
  - Enforces strict Minecraft 1.21.4-26.4 validation (lowercase paths, valid rotation snaps, zero missing
    model/texture/sound references, zero duplicate CustomModelData thresholds, texture max-width 256px optimization).
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import math
import re
import sys
import zipfile
from pathlib import Path
from typing import Any, Callable, Dict, List, Optional, Tuple

import numpy as np
from PIL import Image, ImageDraw

_SCRIPT_DIR = str(Path(__file__).resolve().parent)
if _SCRIPT_DIR not in sys.path:
    sys.path.insert(0, _SCRIPT_DIR)

from weapon_3d_sculptor import (
    build_3d_skill_props,
    build_bespoke_cosmetic_icons,
    build_hybrid_3d_kingdom_weapon,
)

STD_ANGLES = (-45.0, -22.5, 0.0, 22.5, 45.0)
VALID_PATH_RE = re.compile(r"^[a-z0-9/._-]+$")
HEAD_DISPLAY_UNIT = 0.625 / 16.0  # Exact blocks per model unit for ItemDisplayTransform.HEAD


# ==============================================================================
# 1. PIXEL-ART EXTRACTION & OPTIMIZATION HELPERS
# ==============================================================================

def sanitize_slug(raw: str) -> str:
    s = raw.lower().replace(" ", "_").replace("-", "_")
    s = re.sub(r"[^a-z0-9_]", "_", s)
    s = re.sub(r"_+", "_", s).strip("_")
    return s or "tex"


def img_to_png_bytes(img: Image.Image) -> bytes:
    buf = io.BytesIO()
    img.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


def snap_angle(angle: float) -> float:
    return min(STD_ANGLES, key=lambda a: abs(a - float(angle)))


def extract_v5_sprite_from_jpg(
    jpg_path: Path,
    grid_n: int = 128,
    strict_magenta: bool = False,
    pad_px: int = 2,
    center_canvas: bool = True,
) -> Image.Image:
    """
    Extracts exact native pixel-art sprite from a 1024x1024 JPEG on #FF00FF magenta.
    Uses median of the inner block core to strip 100% of JPEG DCT ringing.
    strict_magenta=True protects deep violet/purple weapon crystals & Abyssal wing membranes.
    """
    arr = np.asarray(Image.open(jpg_path).convert("RGB"), dtype=np.float32)
    pitch = max(1, arr.shape[0] // grid_n)
    c0 = max(1, pitch // 4) if pitch >= 4 else 0
    c1 = max(c0 + 1, pitch - c0) if pitch >= 4 else pitch
    cells = arr[: grid_n * pitch, : grid_n * pitch].reshape(grid_n, pitch, grid_n, pitch, 3)[:, c0:c1, :, c0:c1, :]
    grid = np.median(cells, axis=(1, 3))

    r, g, b = grid[:, :, 0], grid[:, :, 1], grid[:, :, 2]
    min_rb = np.minimum(r, b)
    mag_excess = min_rb - g

    if strict_magenta:
        # Protects deep violet crystals & rift membranes while cleanly keying #FF00FF (including membrane holes!)
        is_mag = (r > 190) & (b > 190) & (g < 88) & (mag_excess > 125)
    else:
        is_mag = (r > 130) & (b > 130) & (g < 125) & (mag_excess > 52)

    padded = np.pad(is_mag, 1, mode="constant", constant_values=True)
    adj_mag = padded[:-2, 1:-1] | padded[2:, 1:-1] | padded[1:-1, :-2] | padded[1:-1, 2:]
    fringe_thresh = 75 if strict_magenta else 35
    fringe_drop = (~is_mag) & adj_mag & (mag_excess > fringe_thresh) & (min_rb > 155)
    transparent = is_mag | fringe_drop

    # Remove isolated 1-pixel orphan dust specks
    p_op = np.pad(~transparent, 1, mode="constant", constant_values=False)
    nbrs = (
        p_op[:-2, :-2].astype(int) + p_op[:-2, 1:-1].astype(int) + p_op[:-2, 2:].astype(int)
        + p_op[1:-1, :-2].astype(int) + p_op[1:-1, 2:].astype(int)
        + p_op[2:, :-2].astype(int) + p_op[2:, 1:-1].astype(int) + p_op[2:, 2:].astype(int)
    )
    transparent |= (~transparent) & (nbrs == 0)

    # Despill dark outline pixels adjacent to transparency
    p2 = np.pad(transparent, 1, mode="constant", constant_values=True)
    adj_t = p2[:-2, 1:-1] | p2[2:, 1:-1] | p2[1:-1, :-2] | p2[1:-1, 2:]
    despill_thresh = 55 if strict_magenta else 18
    despill = (~transparent) & adj_t & (mag_excess > despill_thresh)
    out_rgb = grid.copy()
    if np.any(despill):
        neutral = g[despill] + 10.0
        out_rgb[despill, 0] = np.minimum(r[despill], neutral)
        out_rgb[despill, 2] = np.minimum(b[despill], neutral)

    alpha = np.where(transparent, 0, 255).astype(np.uint8)
    rgba = np.dstack([np.clip(np.round(out_rgb), 0, 255).astype(np.uint8), alpha])

    if center_canvas:
        ys, xs = np.nonzero(alpha > 0)
        if len(ys) > 0:
            y0, y1 = int(ys.min()), int(ys.max())
            x0, x1 = int(xs.min()), int(xs.max())
            crop = rgba[y0 : y1 + 1, x0 : x1 + 1]
            ch, cw = crop.shape[:2]
            if cw <= grid_n - 2 * pad_px and ch <= grid_n - 2 * pad_px:
                canvas = np.zeros((grid_n, grid_n, 4), dtype=np.uint8)
                ox = (grid_n - cw) // 2
                oy = (grid_n - ch) // 2
                canvas[oy : oy + ch, ox : ox + cw] = crop
                return Image.fromarray(canvas, "RGBA")
    return Image.fromarray(rgba, "RGBA")


def extract_pixel_slash_128(jpg_path: Path, palette: str) -> Image.Image:
    """Extracts crisp 128x128 hard-edged pixel-art slash crescent in 4 Kingdom palettes."""
    arr = np.asarray(Image.open(jpg_path).convert("RGB"), dtype=np.float32)
    cells = arr.reshape(128, 8, 128, 8, 3)[:, 2:6, :, 2:6, :]
    grid = np.median(cells, axis=(1, 3))
    peak = grid.max(axis=2)
    luma = grid[:, :, 0] * 0.30 + grid[:, :, 1] * 0.59 + grid[:, :, 2] * 0.11
    active = peak > 42.0

    if palette == "fire":
        out_rgb = grid.copy()
    else:
        out_rgb = np.zeros_like(grid)
        pal_map = {
            "storm":   ((255, 255, 255), (186, 248, 255), (56, 189, 248), (29, 78, 216)),
            "verdant": ((240, 253, 244), (134, 239, 172), (34, 197, 94),  (20, 83, 45)),
            "void":    ((245, 208, 254), (192, 132, 252), (126, 34, 206), (49, 16, 86)),
        }
        c0, c1, c2, c3 = pal_map[palette]
        out_rgb[active & (luma >= 218)] = c0
        out_rgb[active & (luma >= 152) & (luma < 218)] = c1
        out_rgb[active & (luma >= 96) & (luma < 152)] = c2
        out_rgb[active & (luma < 96)] = c3

    alpha = np.where(active, 255, 0).astype(np.uint8)
    return Image.fromarray(np.dstack([np.clip(np.round(out_rgb), 0, 255).astype(np.uint8), alpha]), "RGBA")


def optimize_texture_bytes(raw_png: bytes, has_mcmeta: bool, max_frame_w: int = 256) -> bytes:
    """
    Shrinks bloated HD CIT textures (e.g. 1280x6400 = 2.7 MB!) cleanly down to <=256px wide
    while preserving EXACT vertical .mcmeta animation frame count and crisp alpha!
    """
    im = Image.open(io.BytesIO(raw_png)).convert("RGBA")
    w, h = im.size
    if w <= max_frame_w and (not has_mcmeta or w <= max_frame_w):
        return img_to_png_bytes(im)

    if has_mcmeta and h >= w and (h % w == 0):
        n_frames = h // w
        new_w = max_frame_w
        new_h = new_w * n_frames
        resized = im.resize((new_w, new_h), Image.Resampling.LANCZOS)
        return img_to_png_bytes(resized)

    scale = max_frame_w / float(w)
    new_w = max(16, int(round(w * scale)))
    new_h = max(16, int(round(h * scale)))
    resized = im.resize((new_w, new_h), Image.Resampling.LANCZOS)
    return img_to_png_bytes(resized)


def pad_square_frame(im: Image.Image) -> Image.Image:
    w, h = im.size
    side = ((max(w, h) + 15) // 16) * 16
    sq = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    sq.paste(im, ((side - w) // 2, (side - h) // 2), im)
    return sq


# ==============================================================================
# 2. PROCEDURAL PIXEL-ART HELPERS FOR V5 FISSURES, SHARDS & CROWNS
# ==============================================================================

def make_pixel_fissure(core_rgb, mid_rgb, dark_rgb) -> Image.Image:
    S = 64
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = im.load()
    cx, cy = 31.5, 31.5
    for y in range(S):
        for x in range(S):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            if 26.2 <= r <= 28.2:
                px[x, y] = (*mid_rgb, 245)
            elif 22.8 <= r <= 24.0 and int((ang + math.pi) / (2 * math.pi) * 32) % 2 == 0:
                px[x, y] = (*core_rgb, 235)
            if 3.0 <= r <= 26.5:
                for spoke in range(8):
                    sa = (spoke / 8.0) * 2.0 * math.pi + 0.18 * math.sin(r * 0.45 + spoke * 2.1)
                    da = abs((ang - sa + math.pi) % (2 * math.pi) - math.pi)
                    if da * r < (1.25 - r / 38.0):
                        px[x, y] = (*core_rgb, 255) if r < 14.0 else (*mid_rgb, 235)
                        break
                    elif da * r < (2.1 - r / 32.0):
                        px[x, y] = (*dark_rgb, 210)
            if r <= 4.5:
                px[x, y] = (*core_rgb, 250)
    return im


def make_shard_tex(base_rgb, edge_rgb) -> Image.Image:
    im = Image.new("RGBA", (16, 16), (*base_rgb, 255))
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, 15, 15], outline=(10, 12, 18, 255), width=1)
    d.rectangle([1, 1, 14, 2], fill=(*edge_rgb, 255))
    for i in range(3, 13, 2):
        d.point((i, i), fill=(*edge_rgb, 255))
        d.point((i + 1, i), fill=(*edge_rgb, 200))
    return im


# ==============================================================================
# 3. V5 MODEL JSON BUILDERS (WEAPONS, AWAKENED, WINGS, CROWNS, CURVED SLASH, SHATTER)
# ==============================================================================

def make_v5_handheld_base_json(tex_ref: str, scale_3p: float = 1.85) -> Dict[str, Any]:
    return {
        "parent": "minecraft:item/handheld",
        "textures": {"layer0": tex_ref},
        "display": {
            "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0.0, 7.2, 1.5], "scale": [scale_3p, scale_3p, 1.0]},
            "thirdperson_lefthand":  {"rotation": [0, 90, -55], "translation": [0.0, 7.2, 1.5], "scale": [scale_3p, scale_3p, 1.0]},
            "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 4.0, 1.13], "scale": [1.32, 1.32, 0.9]},
            "firstperson_lefthand":  {"rotation": [0, 90, -25], "translation": [1.13, 4.0, 1.13], "scale": [1.32, 1.32, 0.9]},
            "ground":                {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.85, 0.85, 0.85]},
            "gui":                   {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
        },
    }


def make_v5_awakened_weapon_json(weapon_tex: str, aura_tex: str, gem_tex: str, scale_3p: float = 1.92) -> Dict[str, Any]:
    """
    Brutal-Legends-style Awakened Weapon:
    Crisp 128x128 weapon blade plane + crossed animated .mcmeta elemental aura planes + 3D floating rune crystals!
    All textures MUST live under apexsions:item/... for Minecraft 1.21.11/26.1/26.2+ items atlas compatibility.
    """
    s3 = round(scale_3p, 3)
    gem_faces = {f: {"uv": [0, 0, 16, 16], "texture": "#gem"} for f in ("north", "south", "east", "west", "up", "down")}
    return {
        "gui_light": "front",
        "textures": {"blade": weapon_tex, "aura": aura_tex, "gem": gem_tex, "particle": weapon_tex},
        "elements": [
            # Main crisp 128x128 weapon plane (thin 0.5-unit core)
            {
                "from": [0.0, 0.0, 7.75], "to": [16.0, 16.0, 8.25], "shade": True,
                "faces": {
                    "north": {"uv": [16, 0, 0, 16], "texture": "#blade"},
                    "south": {"uv": [0, 0, 16, 16], "texture": "#blade"},
                },
            },
            # Crossed animated .mcmeta elemental aura wraps along upper diagonal blade!
            {
                "from": [5.5, 5.5, 8.85], "to": [15.5, 15.5, 8.90], "shade": False,
                "rotation": {"origin": [10.5, 10.5, 8.85], "axis": "y", "angle": 22.5},
                "faces": {
                    "north": {"uv": [0, 0, 16, 16], "texture": "#aura"},
                    "south": {"uv": [0, 0, 16, 16], "texture": "#aura"},
                },
            },
            {
                "from": [5.5, 5.5, 7.10], "to": [15.5, 15.5, 7.15], "shade": False,
                "rotation": {"origin": [10.5, 10.5, 7.12], "axis": "y", "angle": -22.5},
                "faces": {
                    "north": {"uv": [0, 0, 16, 16], "texture": "#aura"},
                    "south": {"uv": [0, 0, 16, 16], "texture": "#aura"},
                },
            },
            # 3 Floating glowing 3D crystal runes orbiting the blade collar!
            {
                "from": [7.0, 11.2, 9.6], "to": [8.1, 12.6, 10.7], "shade": False,
                "rotation": {"origin": [7.55, 11.9, 10.15], "axis": "z", "angle": 45.0},
                "faces": gem_faces,
            },
            {
                "from": [11.4, 7.0, 5.3], "to": [12.5, 8.4, 6.4], "shade": False,
                "rotation": {"origin": [11.95, 7.7, 5.85], "axis": "z", "angle": -45.0},
                "faces": gem_faces,
            },
            {
                "from": [13.2, 13.0, 9.4], "to": [14.3, 14.4, 10.5], "shade": False,
                "rotation": {"origin": [13.75, 13.7, 9.95], "axis": "y", "angle": 45.0},
                "faces": gem_faces,
            },
        ],
        "display": {
            "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0.0, 7.5, 1.5], "scale": [s3, s3, 1.05]},
            "thirdperson_lefthand":  {"rotation": [0, 90, -55], "translation": [0.0, 7.5, 1.5], "scale": [s3, s3, 1.05]},
            "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 4.2, 1.13], "scale": [1.35, 1.35, 0.95]},
            "firstperson_lefthand":  {"rotation": [0, 90, -25], "translation": [1.13, 4.2, 1.13], "scale": [1.35, 1.35, 0.95]},
            "ground":                {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.9, 0.9, 0.9]},
            "gui":                   {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
        },
    }


def make_v5_wing_json(wing_tex: str, aura_tex: Optional[str] = None) -> Dict[str, Any]:
    """4-layer angled 3D wings + optional animated wingtip aura, strictly inside [-16, 32] & 22.5/45 deg!"""
    textures = {"0": wing_tex, "particle": wing_tex}
    els: List[Dict[str, Any]] = []
    for side in (-1, 1):
        u0, u1 = (0, 16) if side == 1 else (16, 0)
        x0, x1 = (8.5, 29.0) if side == 1 else (-13.0, 7.5)
        els.append({
            "from": [x0, -2.0, 10.5], "to": [x1, 18.5, 10.6], "shade": False,
            "rotation": {"origin": [8.0, 8.0, 10.5], "axis": "y", "angle": side * -22.5},
            "faces": {
                "north": {"uv": [u0, 0, u1, 16], "texture": "#0"},
                "south": {"uv": [u0, 0, u1, 16], "texture": "#0"},
            },
        })
        x0b, x1b = (8.5, 23.0) if side == 1 else (-7.0, 7.5)
        els.append({
            "from": [x0b, -4.5, 12.0], "to": [x1b, 11.5, 12.1], "shade": False,
            "rotation": {"origin": [8.0, 6.0, 12.0], "axis": "y", "angle": side * -45.0},
            "faces": {
                "north": {"uv": [u0, 0, u1, 16], "texture": "#0"},
                "south": {"uv": [u0, 0, u1, 16], "texture": "#0"},
            },
        })
        if aura_tex:
            textures["aura"] = aura_tex
            ax0, ax1 = (17.5, 26.5) if side == 1 else (-10.5, -1.5)
            els.append({
                "from": [ax0, 6.0, 13.0], "to": [ax1, 15.0, 13.1], "shade": False,
                "rotation": {"origin": [8.0, 10.0, 13.0], "axis": "y", "angle": side * -22.5},
                "faces": {
                    "north": {"uv": [0, 0, 16, 16], "texture": "#aura"},
                    "south": {"uv": [0, 0, 16, 16], "texture": "#aura"},
                },
            })
    return {
        "gui_light": "front",
        "textures": textures,
        "elements": els,
        "display": {
            "head": {"rotation": [0, 0, 0], "translation": [0.0, -14.0, 8.5], "scale": [1.85, 1.85, 1.85]},
            "fixed": {"rotation": [0, 0, 0], "translation": [0.0, 0.0, 0.0], "scale": [1.5, 1.5, 1.5]},
            "gui": {"rotation": [12, 160, 0], "translation": [0.0, -1.0, 0.0], "scale": [0.46, 0.46, 0.46]},
        },
    }


def make_v5_crown_json(base_tex: str, gem_tex: str, with_halo: bool = True) -> Dict[str, Any]:
    """3D sculpted Royal Crown + Sweeping Horns + optional Floating Sun Halo (strictly vanilla bounds)."""
    cf = {f: {"uv": [0, 0, 16, 16], "texture": "#0"} for f in ("north", "south", "east", "west", "up", "down")}
    gf = {f: {"uv": [0, 0, 16, 16], "texture": "#1"} for f in ("north", "south", "east", "west", "up", "down")}
    els = [
        {"from": [2.5, 10.5, 2.5],  "to": [13.5, 12.2, 3.6],  "faces": cf},
        {"from": [2.5, 10.5, 12.4], "to": [13.5, 12.2, 13.5], "faces": cf},
        {"from": [2.5, 10.5, 3.6],  "to": [3.6, 12.2, 12.4],  "faces": cf},
        {"from": [12.4, 10.5, 3.6], "to": [13.5, 12.2, 12.4], "faces": cf},
        # Center spire & glowing gem
        {"from": [7.0, 12.2, 2.5],  "to": [9.0, 15.8, 3.6],   "faces": cf},
        {"from": [7.1, 12.0, 2.0],  "to": [8.9, 14.0, 2.8],   "shade": False, "faces": gf},
        # Sweeping Twin Horns
        {"from": [1.8, 11.5, 6.8],  "to": [3.4, 17.5, 8.4],   "rotation": {"origin": [2.6, 11.5, 7.6], "axis": "z", "angle": 22.5}, "faces": cf},
        {"from": [12.6, 11.5, 6.8], "to": [14.2, 17.5, 8.4],  "rotation": {"origin": [13.4, 11.5, 7.6], "axis": "z", "angle": -22.5}, "faces": cf},
        {"from": [0.2, 16.5, 7.0],  "to": [1.6, 20.5, 8.4],   "shade": False, "rotation": {"origin": [1.0, 16.5, 7.7], "axis": "z", "angle": 22.5}, "faces": gf},
        {"from": [14.4, 16.5, 7.0], "to": [15.8, 20.5, 8.4],  "shade": False, "rotation": {"origin": [15.0, 16.5, 7.7], "axis": "z", "angle": -22.5}, "faces": gf},
    ]
    if with_halo:
        for i in range(8):
            a = math.radians(i * 45)
            hx = round(8.0 + math.cos(a) * 6.0, 2)
            hy = round(14.5 + math.sin(a) * 6.0, 2)
            els.append({"from": [hx - 0.7, hy - 0.7, 13.8], "to": [hx + 0.7, hy + 0.7, 14.8], "shade": False, "faces": gf})
    return {
        "gui_light": "front",
        "textures": {"0": base_tex, "1": gem_tex, "particle": base_tex},
        "elements": els,
        "display": {
            "head": {"rotation": [0, 0, 0], "translation": [0.0, 4.5, 0.0], "scale": [1.15, 1.15, 1.15]},
            "fixed": {"rotation": [0, 0, 0], "translation": [0.0, 0.0, 0.0], "scale": [1.2, 1.2, 1.2]},
            "gui": {"rotation": [18, 25, 0], "translation": [0.0, -2.0, 0.0], "scale": [0.85, 0.85, 0.85]},
        },
    }


def make_curved_slash_vfx_json(tex_ref: str) -> Dict[str, Any]:
    """6-segment 3D curved diagonal slash ribbon for vanilla ItemDisplay (strictly [-16, 32] & std angles)."""
    els = []
    angles = (-22.5, -22.5, 0.0, 0.0, 22.5, 22.5)
    for i in range(6):
        t0, t1 = i / 6.0, (i + 1) / 6.0
        tm = (t0 + t1) * 0.5
        cx = -10.0 + tm * 36.0
        cz = 8.0 + math.sin(tm * math.pi) * 8.5
        seg_w = 6.4
        u0, u1 = round(t0 * 16.0, 2), round(t1 * 16.0, 2)
        els.append({
            "from": [round(max(-15.5, cx - seg_w * 0.5), 2), -10.0, round(cz - 0.05, 2)],
            "to": [round(min(31.5, cx + seg_w * 0.5), 2), 26.0, round(cz + 0.05, 2)],
            "shade": False,
            "rotation": {"origin": [round(cx, 2), 8.0, round(cz, 2)], "axis": "y", "angle": angles[i]},
            "faces": {
                "north": {"uv": [u0, 0, u1, 16], "texture": "#0"},
                "south": {"uv": [u0, 0, u1, 16], "texture": "#0"},
            },
        })
    return {"textures": {"0": tex_ref, "particle": tex_ref}, "elements": els}


def make_flat_vfx_billboard_json(
    tex_ref: str,
    horizontal: bool = False,
    crossed: bool = False,
    gui_scale: Optional[float] = None,
) -> Dict[str, Any]:
    """Fullbright thin VFX ItemDisplay model (single plane, ground plane, or crossed 3D volume)."""
    if horizontal:
        els = [{
            "from": [-14.0, 7.95, -14.0], "to": [30.0, 8.05, 30.0], "shade": False,
            "faces": {
                "up": {"uv": [0, 0, 16, 16], "texture": "#0"},
                "down": {"uv": [0, 0, 16, 16], "texture": "#0"},
            },
        }]
    elif crossed:
        els = [
            {
                "from": [-12.0, -12.0, 7.95], "to": [28.0, 28.0, 8.05], "shade": False,
                "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#0"}, "south": {"uv": [0, 0, 16, 16], "texture": "#0"}},
            },
            {
                "from": [7.95, -12.0, -12.0], "to": [8.05, 28.0, 28.0], "shade": False,
                "faces": {"east": {"uv": [0, 0, 16, 16], "texture": "#0"}, "west": {"uv": [0, 0, 16, 16], "texture": "#0"}},
            },
        ]
    else:
        els = [{
            "from": [-12.0, -12.0, 7.95], "to": [28.0, 28.0, 8.05], "shade": False,
            "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#0"}, "south": {"uv": [0, 0, 16, 16], "texture": "#0"}},
        }]
    doc: Dict[str, Any] = {"textures": {"0": tex_ref, "particle": tex_ref}, "elements": els}
    if gui_scale is not None:
        gs = round(gui_scale, 3)
        doc["gui_light"] = "front"
        doc["display"] = {
            "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [gs, gs, gs]},
            "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
        }
    return doc


def make_ground_shatter_vfx_json(fissure_tex: str, shard_tex: str) -> Dict[str, Any]:
    """LittleRoom CrownSplitter-inspired 3D rising shattered rock slabs + glowing pixel ground crack."""
    sf = {f: {"uv": [0, 0, 16, 16], "texture": "#1"} for f in ("north", "south", "east", "west", "up", "down")}
    els: List[Dict[str, Any]] = [
        {
            "from": [-14.0, 0.2, -14.0], "to": [30.0, 0.3, 30.0], "shade": False,
            "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#0"}, "down": {"uv": [0, 0, 16, 16], "texture": "#0"}},
        },
    ]
    placements = [
        (16.0, 8.0,  22.5, "z", 4.5, 9.5, 2.5),
        (-2.0, 8.0, -22.5, "z", 4.5, 8.8, 2.5),
        (8.0, 16.0, -22.5, "x", 4.2, 9.2, 2.4),
        (8.0, -2.0,  22.5, "x", 4.2, 8.5, 2.4),
        (15.0, 15.0, 22.5, "z", 3.6, 7.2, 2.2),
        (0.0,  0.0, -22.5, "z", 3.6, 7.6, 2.2),
    ]
    for cx, cz, ang, axis, sw, sh, sd in placements:
        els.append({
            "from": [round(cx - sw * 0.5, 2), 0.0, round(cz - sd * 0.5, 2)],
            "to":   [round(cx + sw * 0.5, 2), round(sh, 2), round(cz + sd * 0.5, 2)],
            "rotation": {"origin": [cx, 0.0, cz], "axis": axis, "angle": ang},
            "faces": sf,
        })
    return {"textures": {"0": fissure_tex, "1": shard_tex, "particle": shard_tex}, "elements": els}


# ==============================================================================
# 4. UNIVERSAL CIT / ITEMSADDER / GALAXY -> VANILLA 1.21.4-26.4 CONVERTER
# ==============================================================================

def import_external_json_model(
    zf: zipfile.ZipFile,
    json_member: str,
    out_model_slug: str,
    tex_namespace_dir: str,
    files: Dict[str, bytes],
    max_elements: int = 240,
    max_frame_w: int = 256,
    override_display: Optional[Dict[str, Any]] = None,
    post_transform: Optional[Callable[[Dict[str, Any]], None]] = None,
) -> str:
    """
    Imports an external Blockbench/CIT/ItemsAdder JSON model into assets/apexsions/models/item/<out_model_slug>.json:
      - Sanitizes & lowercases ALL texture references and filenames (critical for Minecraft 1.21.4+!)
      - Preserves .png.mcmeta animated texture strips while resizing bloated >256px textures!
      - Snaps any non-standard rotation angles to {-45, -22.5, 0, 22.5, 45} and clamps coordinates inside [-16, 32]!
      - Safely thins extreme >max_elements CIT models (like 1159-element Gluttony Evo) proportionally if needed.
    """
    names = zf.namelist()
    names_set = set(names)
    png_members = [n for n in names if n.lower().endswith(".png")]
    jdir = str(Path(json_member).parent).replace("\\", "/")

    raw = json.loads(zf.read(json_member).decode("utf-8", errors="ignore"))
    new_textures: Dict[str, str] = {}

    for tkey, tval in raw.get("textures", {}).items():
        if not isinstance(tval, str):
            continue
        if tval.startswith("#"):
            new_textures[tkey] = tval
            continue

        clean = tval.split(":")[-1].lstrip("./")
        base_stem = clean.split("/")[-1]
        chosen: Optional[str] = None

        # Priority 1: Exact path match inside same directory
        for cand in png_members:
            c_low = cand.lower()
            if jdir.lower() in c_low and (c_low.endswith("/" + clean.lower() + ".png") or c_low.endswith("/" + base_stem.lower() + ".png")):
                chosen = cand
                break
        # Priority 2: Path suffix match anywhere in zip
        if not chosen:
            for cand in png_members:
                c_low = cand.lower()
                if c_low.endswith("/" + clean.lower() + ".png") or c_low.endswith("/" + base_stem.lower() + ".png"):
                    chosen = cand
                    break
        # Priority 3: Basename stem match
        if not chosen:
            for cand in png_members:
                if Path(cand).stem.lower() == base_stem.lower():
                    chosen = cand
                    break

        if not chosen:
            # Skip unresolvable particle slot (we will re-bind particle to first valid texture!)
            continue

        tex_slug = sanitize_slug(Path(chosen).stem)
        # MUST live under textures/item/... so Minecraft 1.21.11 / 26.1 / 26.2+ items atlas stitches it natively!
        rel_tex = f"item/ext/{tex_namespace_dir}/{tex_slug}"
        png_dest = f"assets/apexsions/textures/{rel_tex}.png"
        mcmeta_src = chosen + ".mcmeta"
        has_mcmeta = mcmeta_src in names_set

        if png_dest not in files:
            files[png_dest] = optimize_texture_bytes(zf.read(chosen), has_mcmeta, max_frame_w=max_frame_w)
            if has_mcmeta:
                try:
                    meta_obj = json.loads(zf.read(mcmeta_src).decode("utf-8", errors="ignore"))
                    files[png_dest + ".mcmeta"] = json.dumps(meta_obj, indent=2).encode("utf-8")
                except Exception:
                    files[png_dest + ".mcmeta"] = json.dumps({"animation": {"frametime": 2}}, indent=2).encode("utf-8")

        new_textures[tkey] = f"apexsions:{rel_tex}"

    # Ensure valid particle & remap any broken face texture keys
    valid_keys = [k for k, v in new_textures.items() if not v.startswith("#")]
    if not valid_keys:
        raise ValueError(f"No resolvable textures found for {json_member}")
    if "particle" not in new_textures or (new_textures["particle"].startswith("#") and new_textures["particle"][1:] not in new_textures):
        new_textures["particle"] = new_textures[valid_keys[0]]

    raw_els = raw.get("elements", [])
    if len(raw_els) > max_elements:
        # Uniform stride sampling preserves silhouette evenly while capping FPS impact!
        step = len(raw_els) / float(max_elements)
        raw_els = [raw_els[int(i * step)] for i in range(max_elements)]

    # Detect whether the entire external model was authored in 32x32 UV space (e.g. sayap_ubi) vs isolated outlier UVs
    all_uv_vals = [
        float(c)
        for el in raw_els
        for fd in (el.get("faces") or {}).values()
        if isinstance(fd, dict) and isinstance(fd.get("uv"), list)
        for c in fd["uv"]
    ]
    model_uv_divisor = 1.0
    if all_uv_vals:
        s_uv = sorted(all_uv_vals)
        p95_uv = s_uv[int(len(s_uv) * 0.95)]
        if p95_uv > 16.0:
            # Whole model uses oversized UV grid (e.g. 0..32 -> divide by 2.0)
            model_uv_divisor = max(2.0, math.ceil(p95_uv / 16.0))

    clean_els: List[Dict[str, Any]] = []
    for el in raw_els:
        e2 = dict(el)
        if "from" in e2 and "to" in e2:
            raw_f = [max(-16.0, min(32.0, float(v))) for v in e2["from"]]
            raw_t = [max(-16.0, min(32.0, float(v))) for v in e2["to"]]
            # Guarantee from[i] <= to[i] (prevents Minecraft 26.x strict element bounds rejection)
            e2["from"] = [round(min(raw_f[i], raw_t[i]), 3) for i in range(3)]
            e2["to"] = [round(max(raw_f[i], raw_t[i]), 3) for i in range(3)]
            if e2["from"] == e2["to"]:
                continue
        if "rotation" in e2 and isinstance(e2["rotation"], dict):
            rot = dict(e2["rotation"])
            origin = rot.get("origin", [8.0, 8.0, 8.0])
            if isinstance(origin, list) and len(origin) == 3:
                origin = [round(float(v), 3) for v in origin]
            else:
                origin = [8.0, 8.0, 8.0]
            if any(k in rot for k in ("x", "y", "z")):
                # Convert 1.21.11+ multi-axis {x,y,z} rotation to universal 1.21.4-26.4 single-axis rotation
                axes = {ax: float(rot.get(ax, 0.0)) for ax in ("x", "y", "z")}
                dom_ax = max(axes, key=lambda ax: abs(axes[ax]))
                snapped = snap_angle(axes[dom_ax])
                if snapped == 0.0:
                    e2.pop("rotation", None)
                else:
                    e2["rotation"] = {"origin": origin, "axis": dom_ax, "angle": snapped}
            elif "angle" in rot and "axis" in rot and rot["axis"] in ("x", "y", "z"):
                snapped = snap_angle(float(rot["angle"]))
                new_rot: Dict[str, Any] = {"origin": origin, "axis": rot["axis"], "angle": snapped}
                if rot.get("rescale"):
                    new_rot["rescale"] = True
                e2["rotation"] = new_rot
            else:
                e2.pop("rotation", None)
        faces = {}
        for fn, fd in (e2.get("faces") or {}).items():
            if fn not in ("north", "south", "east", "west", "up", "down") or not isinstance(fd, dict):
                continue
            f2 = dict(fd)
            tk = str(f2.get("texture", "")).lstrip("#")
            if tk not in new_textures:
                f2["texture"] = "#" + valid_keys[0]
            if "uv" in f2 and isinstance(f2["uv"], list) and len(f2["uv"]) == 4:
                uv_vals = [float(c) / model_uv_divisor for c in f2["uv"]]
                # Rescale isolated extreme face UVs (e.g. animated strip uv=464 in bl_doombringer) cleanly into [0, 16]
                f_max = max(uv_vals)
                if f_max > 16.0:
                    face_div = f_max / 16.0
                    uv_vals = [c / face_div for c in uv_vals]
                f2["uv"] = [round(max(0.0, min(16.0, c)), 4) for c in uv_vals]
            if "rotation" in f2:
                try:
                    frot = int(round(float(f2["rotation"]) / 90.0) * 90) % 360
                    f2["rotation"] = frot
                except Exception:
                    f2.pop("rotation", None)
            faces[fn] = f2
        if not faces:
            continue
        e2["faces"] = faces
        clean_els.append(e2)

    out_model: Dict[str, Any] = {
        "textures": new_textures,
        "elements": clean_els,
    }
    if "texture_size" in raw:
        out_model["texture_size"] = raw["texture_size"]
    if "gui_light" in raw:
        out_model["gui_light"] = raw["gui_light"]
    raw_disp = dict(raw.get("display", {}))
    if override_display:
        raw_disp.update(override_display)
    valid_disp_keys = {
        "thirdperson_righthand", "thirdperson_lefthand",
        "firstperson_righthand", "firstperson_lefthand",
        "gui", "head", "ground", "fixed", "on_shelf",
    }
    disp: Dict[str, Any] = {}
    for dk, dv in raw_disp.items():
        if dk not in valid_disp_keys or not isinstance(dv, dict):
            continue
        d2: Dict[str, Any] = {}
        if isinstance(dv.get("rotation"), list) and len(dv["rotation"]) == 3:
            d2["rotation"] = [round(float(v), 3) for v in dv["rotation"]]
        if isinstance(dv.get("translation"), list) and len(dv["translation"]) == 3:
            d2["translation"] = [round(max(-80.0, min(80.0, float(v))), 3) for v in dv["translation"]]
        if isinstance(dv.get("scale"), list) and len(dv["scale"]) == 3:
            d2["scale"] = [round(max(-4.0, min(4.0, float(v))), 3) for v in dv["scale"]]
        if d2:
            disp[dk] = d2
    if disp:
        out_model["display"] = disp

    if post_transform is not None:
        post_transform(out_model)

    dest_model = f"assets/apexsions/models/item/{out_model_slug}.json"
    files[dest_model] = json.dumps(out_model, indent=2).encode("utf-8")
    return f"apexsions:item/{out_model_slug}"


# ==============================================================================
# 5. EFFECTS1.ZIP ANIMATED .MCMETA COMPILER (24 CURATED RPG PIXEL ANIMATIONS)
# ==============================================================================

EFFECTS1_CURATED: List[Tuple[int, str, str, int, bool, bool]] = [
    # (CMD, slug, zip_folder_prefix, frametime, horizontal_plane, crossed_3d)
    (6013, "vfx_impact_cross_orange",  "effects/PNG/Impacts/stylized_impact_001/stylized_impact_001_large_orange/", 1, False, False),
    (6014, "vfx_impact_cross_blue",    "effects/PNG/Impacts/stylized_impact_001/stylized_impact_001_large_blue/",   1, False, False),
    (6015, "vfx_impact_cross_green",   "effects/PNG/Impacts/stylized_impact_001/stylized_impact_001_large_green/",  1, False, False),
    (6016, "vfx_impact_cross_violet",  "effects/PNG/Impacts/stylized_impact_001/stylized_impact_001_large_violet/", 1, False, False),
    (6017, "vfx_impact_slash_orange",  "effects/PNG/Impacts/directional_impact_002/directional_impact_002_large_orange/", 1, False, False),
    (6018, "vfx_impact_cleave_yellow", "effects/PNG/Impacts/directional_impact_003/directional_impact_003_large_yellow/", 1, False, False),
    (6019, "vfx_impact_cleave_blue",   "effects/PNG/Impacts/directional_impact_003/directional_impact_003_large_blue/",   1, False, False),
    (6020, "vfx_impact_parry_white",   "effects/PNG/Impacts/symmetrical_impact_002/symmetrical_impact_002_large_blue/",   1, False, False),
    (6021, "vfx_lightning_strike",     "effects/PNG/Lightning/lightning_strike_001/lightning_strike_001_large_blue/",     1, False, True),
    (6022, "vfx_lightning_aura",       "effects/PNG/Lightning/lightning_aura_001/lightning_aura_001_large_blue/",         1, False, False),
    (6023, "vfx_lightning_burst",      "effects/PNG/Lightning/lightning_burst_001/lightning_burst_001_large_blue/",       1, False, False),
    (6024, "vfx_fire_aura",            "effects/PNG/Fire/fire_looping_003A/fire_looping_003A_large_orange/",              2, False, False),
    (6025, "vfx_fire_burst",           "effects/PNG/Fire/directional_fire_burst_001/directional_fire_burst_001_large_orange/", 1, False, False),
    (6026, "vfx_nova_explosion",       "effects/PNG/Explosions/epic_explosion_001/epic_explosion_001_large_orange/",      1, False, True),
    (6027, "vfx_void_skull",           "effects/PNG/Fantasy Spells/spell_death_002/spell_death_002_large_violet/",        1, False, True),
    (6028, "vfx_arcane_absorb",        "effects/PNG/Fantasy Spells/spell_absorb_001/spell_absorb_001_large_blue/",        1, False, False),
    (6029, "vfx_spell_thorns",         "effects/PNG/Fantasy Spells/spell_thorns_001/spell_thorns_001_large_green/",       1, False, True),
    (6030, "vfx_spell_heal",           "effects/PNG/Fantasy Spells/spell_heal_001/spell_heal_001_large_green/",           1, False, False),
    (6031, "vfx_spell_defense",        "effects/PNG/Fantasy Spells/spell_defense_up_001/spell_defense_up_001_large_yellow/", 1, False, False),
    (6032, "vfx_spell_forge",          "effects/PNG/Fantasy Spells/spell_forge_001/spell_forge_001_large_orange/",        1, False, True),
    (6033, "vfx_spell_ice",            "effects/PNG/Fantasy Spells/spell_ice_001/spell_ice_001_large_blue/",              1, False, True),
    (6034, "vfx_bubble_burst",         "effects/PNG/Magic Bursts/round_bubble_burst_001/round_bubble_burst_001_large_blue/", 1, False, False),
    (6035, "vfx_coin_burst",           "effects/PNG/Magic Bursts/directional_coin_burst_001/directional_coin_burst_001_large_yellow/", 1, False, False),
    (6036, "vfx_sparkle_burst",        "effects/PNG/Magic Bursts/round_sparkle_burst_001/round_sparkle_burst_001_large_yellow/", 1, False, False),
    # V5.2: 16 New Choreographed Skill Animations (SkillVfxModel CMD 6037..6052 — all paths verified verbatim in effects1.zip)
    (6037, "vfx_lightning_pillar",      "effects/PNG/Lightning/lightning_strike_002A/lightning_strike_002A_large_blue/",             1, False, True),
    (6038, "vfx_lightning_pillar_gold", "effects/PNG/Lightning/lightning_strike_003A/lightning_strike_003A_large_yellow/",           1, False, True),
    (6039, "vfx_warp_portal_violet",    "effects/PNG/Sci-fi/scifi_warp_001/scifi_warp_001_large_violet/",                            1, False, False),
    (6040, "vfx_warp_portal_cyan",      "effects/PNG/Sci-fi/scifi_warp_002/scifi_warp_002_large_blue/",                              1, False, False),
    (6041, "vfx_charge_ring_violet",    "effects/PNG/Sci-fi/scifi_charge_up_001/scifi_charge_up_001_large_violet/",                  1, False, False),
    (6042, "vfx_charge_ring_gold",      "effects/PNG/Sci-fi/scifi_charge_up_003/scifi_charge_up_003_large_orange/",                  1, False, False),
    (6043, "vfx_explosion_crimson",     "effects/PNG/Explosions/stylized_explosion_001/stylized_explosion_001_large_red/",           1, False, True),
    (6044, "vfx_explosion_cosmic",      "effects/PNG/Explosions/stylized_explosion_003/stylized_explosion_003_large_violet/",        1, False, True),
    (6045, "vfx_explosion_solar",       "effects/PNG/Explosions/stylized_explosion_005/stylized_explosion_005_large_yellow/",        1, False, True),
    (6046, "vfx_fire_wave",             "effects/PNG/Fire/directional_fire_burst_002/directional_fire_burst_002_large_orange/",      1, False, False),
    (6047, "vfx_death_mark",            "effects/PNG/Fantasy Spells/spell_death_001/spell_death_001_large_violet/",                  1, False, False),
    (6048, "vfx_reaper_seal",           "effects/PNG/Fantasy Spells/spell_death_003/spell_death_003_large_violet/",                  1, False, True),
    (6049, "vfx_buff_attack",           "effects/PNG/Fantasy Spells/spell_attack_up_001/spell_attack_up_001_large_orange/",          1, False, False),
    (6050, "vfx_buff_haste",            "effects/PNG/Fantasy Spells/spell_haste_001/spell_haste_001_large_blue/",                    1, False, False),
    (6051, "vfx_blood_splatter",        "effects/PNG/Splatters/burst_splatter_001/burst_splatter_001_large_red/",                    1, False, False),
    (6052, "vfx_radiant_burst",         "effects/PNG/Magic Bursts/round_light_burst_001/round_light_burst_001_large_yellow/",        1, False, False),
]


# ==============================================================================
# 5B. MATHEMATICAL COSMETIC WORLD-BOUNDS CALIBRATOR (15 HEAD + 19 WINGS/CAPES)
# ==============================================================================

def compute_rotated_head_world_bounds(doc: Dict[str, Any], entity_y_off: float) -> Optional[Dict[str, float]]:
    """
    Computes exact world-space bounding box of an ItemDisplay(HEAD) model after applying
    display.head rotation (XYZ), scale, translation, and ItemDisplay HEAD base factor (0.625/16).
    """
    els = doc.get("elements") or []
    if not els:
        return None
    xs = [float(v) for e in els for v in (e["from"][0], e["to"][0])]
    ys = [float(v) for e in els for v in (e["from"][1], e["to"][1])]
    zs = [float(v) for e in els for v in (e["from"][2], e["to"][2])]
    head = (doc.get("display") or {}).get("head") or {}
    rx, ry, rz = [math.radians(float(a)) for a in head.get("rotation", [0.0, 0.0, 0.0])]
    tx, ty, tz = [float(v) for v in head.get("translation", [0.0, 0.0, 0.0])]
    sx, sy, sz = [float(v) for v in head.get("scale", [1.0, 1.0, 1.0])]

    cx, sx_r = math.cos(rx), math.sin(rx)
    cy, sy_r = math.cos(ry), math.sin(ry)
    cz, sz_r = math.cos(rz), math.sin(rz)

    corners = []
    for x in (min(xs), max(xs)):
        for y in (min(ys), max(ys)):
            for z in (min(zs), max(zs)):
                px, py, pz = (x - 8.0) * sx, (y - 8.0) * sy, (z - 8.0) * sz
                # Apply Rz -> Ry -> Rx (Minecraft ItemTransform XYZ convention)
                px1 = px * cz - py * sz_r
                py1 = px * sz_r + py * cz
                pz1 = pz
                px2 = px1 * cy + pz1 * sy_r
                py2 = py1
                pz2 = -px1 * sy_r + pz1 * cy
                px3 = px2
                py3 = py2 * cx - pz2 * sx_r
                pz3 = py2 * sx_r + pz2 * cx
                corners.append((
                    (px3 + tx) * HEAD_DISPLAY_UNIT,
                    entity_y_off + (py3 + ty) * HEAD_DISPLAY_UNIT,
                    (pz3 + tz) * HEAD_DISPLAY_UNIT,
                ))

    wx = [c[0] for c in corners]
    wy = [c[1] for c in corners]
    wz = [c[2] for c in corners]
    return {
        "min_x": min(wx), "max_x": max(wx), "width": max(wx) - min(wx),
        "min_y": min(wy), "max_y": max(wy), "height": max(wy) - min(wy),
        "min_z": min(wz), "max_z": max(wz), "depth": max(wz) - min(wz),
    }


def normalize_cosmetic_model_bytes(slug: str, raw_json_bytes: bytes) -> bytes:
    """
    Calibrates 15 Head Cosmetics (CMD 7101..7115) & 19 Wings/Capes (CMD 7001..7021) so:
      - Zero oversized crowns/veils swallowing player faces (target width 0.62..1.05 blocks)
      - Mystic Bunny Hood (head_mystic_eye) trims extreme chest drape below y=-2.0
      - Zero giant ground-clipping Brutal Legends wings (Lucifer/Crimson scaled cleanly to ~2.2-2.55 blocks)
      - Every cosmetic has a well-centered display.gui icon transform.
    """
    doc = json.loads(raw_json_bytes.decode("utf-8"))
    els = doc.get("elements") or []
    if not els:
        return raw_json_bytes

    if slug == "cosmetic_head_mystic_eye":
        trimmed = [e for e in els if float(e["to"][1]) >= 2.0 and float(e["from"][1]) >= -3.0]
        if len(trimmed) >= 4:
            els = trimmed
            doc["elements"] = els

    xs = [float(v) for e in els for v in (e["from"][0], e["to"][0])]
    ys = [float(v) for e in els for v in (e["from"][1], e["to"][1])]
    zs = [float(v) for e in els for v in (e["from"][2], e["to"][2])]
    bw = max(1.0, max(xs) - min(xs))
    bh = max(1.0, max(ys) - min(ys))
    bd = max(1.0, max(zs) - min(zs))
    cy = (min(ys) + max(ys)) * 0.5

    disp = doc.setdefault("display", {})
    doc["gui_light"] = "front"

    # Models authored natively for HMCCosmetics (Backpack ArmorStand HEAD / Player HEAD):
    # NEVER clobber their exact author display.head rotation, translation, or scale!
    HMCCOSMETICS_NATIVE_PRESERVE = {
        "cosmetic_wings_the_earth",
        "cosmetic_head_earth_crown",
        "cosmetic_wings_kitsune_tails",
        "cosmetic_wings_samurai_banner",
        "cosmetic_head_samurai_kabuto",
        "cosmetic_head_kitsune_mask",
        "cosmetic_head_oni_horns",
        "cosmetic_wings_shadow_dragon",
        "cosmetic_wings_cyber_jetpack",
        "cosmetic_head_phantom_king_crown",
        "cosmetic_head_shadow_dragon",
        "cosmetic_head_cyber_visor",
        "cosmetic_head_pirate_hat",
    }

    # Player HEAD equipment slot calibration (real player head sits around y=1.42..1.92, pivot y=1.62)
    HEAD_PROFILES: Dict[str, Tuple[float, float, float, Optional[List[float]]]] = {
        "cosmetic_head_night_goddess_crown": (0.68, 1.72, 0.0, [0.0, 0.0, 0.0]),
        "cosmetic_head_star_fairy_crown":    (0.70, 1.72, 0.0, [0.0, 0.0, 0.0]),
        "cosmetic_head_celestial_veil":      (0.66, 1.56, 0.0, [0.0, 0.0, 0.0]),
        "cosmetic_head_mystic_eye":          (0.62, 1.52, -1.0, [0.0, 0.0, 0.0]),
        "cosmetic_head_pearl_diadem":        (0.60, 1.72, 0.0, [0.0, 0.0, 0.0]),
        "cosmetic_head_flower_mask":         (0.60, 1.48, -2.5, [0.0, 0.0, 0.0]),
        "cosmetic_head_flower_mask_high":    (0.64, 1.52, -2.5, [0.0, 0.0, 0.0]),
        "cosmetic_head_galaxy_helm":         (0.64, 1.42, 0.0, [0.0, 0.0, 0.0]),
        "cosmetic_head_planet_halo":         (0.80, 1.68, 0.0, [0.0, 0.0, 0.0]),
        "cosmetic_head_sloth_hat":           (0.70, 1.68, 0.0, [0.0, -90.0, 0.0]),
        "cosmetic_head_crimson_horns":       (0.70, 1.68, 0.0, None),
        "cosmetic_head_void_antlers":        (0.78, 1.68, 0.0, [0.0, 0.0, 0.0]),
        "cosmetic_head_flame_veil":          (0.72, 1.60, 0.0, [0.0, 0.0, 0.0]),
        "cosmetic_crown_solar_halo":         (0.66, 1.68, 0.0, [0.0, 0.0, 0.0]),
        "cosmetic_crown_tempest_horns":      (0.66, 1.70, 0.0, [0.0, 0.0, 0.0]),
    }

    # Wings/Capes calibrated specifically for HMCCosmetics Backpack ArmorStand HEAD (y=3.2375 -> torso back y~1.20)
    # Every override uses positive Z (+4..+9 behind torso) and compact width <=2.25 blocks.
    WING_OVERRIDES: Dict[str, Dict[str, Any]] = {
        "cosmetic_wings_lucifer_night": {
            "rotation": [0.0, 0.0, 0.0],
            "translation": [0.0, -52.0, 6.2],
            "scale": [1.35, 1.35, 1.25],
        },
        "cosmetic_wings_crimson_demon": {
            "rotation": [0.0, 0.0, 0.0],
            "translation": [0.0, -55.0, 6.0],
            "scale": [1.22, 1.22, 1.22],
        },
        "cosmetic_cape_sloth_rune": {
            "rotation": [180.0, -90.0, 180.0],
            "translation": [0.0, -56.0, 5.5],
            "scale": [0.85, 0.85, 0.85],
        },
        "cosmetic_cape_vel_crimson": {
            "rotation": [0.0, 0.0, 0.0],
            "translation": [0.0, -57.0, 5.2],
            "scale": [0.88, 0.84, 0.88],
        },
        "cosmetic_wings_galaxy_nebula": {
            "rotation": [90.0, 90.0, -80.0],
            "translation": [0.0, -58.5, 6.0],
            "scale": [1.15, 1.15, 1.15],
        },
        "cosmetic_cape_galaxy_quiver": {
            "rotation": [143.4, 86.57, -143.3],
            "translation": [-0.5, -52.5, 5.2],
            "scale": [0.72, 0.72, 0.72],
        },
    }

    if slug in HMCCOSMETICS_NATIVE_PRESERVE:
        # Preserve original author display.head verbatim (only add gui icon below if missing)
        pass
    elif slug in HEAD_PROFILES:
        target_w, target_bot_y, z_off, rot_ov = HEAD_PROFILES[slug]
        existing_head = disp.get("head") or {}
        rot = rot_ov if rot_ov is not None else existing_head.get("rotation", [0.0, 0.0, 0.0])
        raw_span = max(bw, bd) if abs(rot[1]) > 45.0 else bw
        sc = round(max(0.32, min(2.4, target_w / (raw_span * HEAD_DISPLAY_UNIT))), 3)
        tmp = {"elements": els, "display": {"head": {"rotation": rot, "translation": [0.0, 0.0, 0.0], "scale": [sc, sc, sc]}}}
        wb = compute_rotated_head_world_bounds(tmp, entity_y_off=1.62)
        if wb:
            cx_w = (wb["min_x"] + wb["max_x"]) * 0.5
            tx = max(-24.0, min(24.0, round(-cx_w / HEAD_DISPLAY_UNIT, 2)))
            ty = max(-24.0, min(24.0, round((target_bot_y - wb["min_y"]) / HEAD_DISPLAY_UNIT, 2)))
            disp["head"] = {
                "rotation": [round(float(v), 2) for v in rot],
                "translation": [tx, ty, round(z_off, 2)],
                "scale": [sc, sc, sc],
            }
    elif slug in WING_OVERRIDES:
        disp["head"] = WING_OVERRIDES[slug]
    elif slug.startswith("cosmetic_wings_") or slug.startswith("cosmetic_cape_"):
        # Calibrate V5 original & Celestial wings onto HMCCosmetics Backpack ArmorStand HEAD (y=3.2375)
        h_disp = dict(disp.get("head") or {"rotation": [0, 0, 0], "translation": [0, 0, 6.0], "scale": [1.5, 1.5, 1.5]})
        sc_list = list(h_disp.get("scale", [1.0, 1.0, 1.0]))
        tr_list = list(h_disp.get("translation", [0.0, 0.0, 6.0]))
        tmp0 = {"elements": els, "display": {"head": {"rotation": h_disp.get("rotation", [0, 0, 0]), "translation": [0.0, 0.0, 0.0], "scale": sc_list}}}
        wb0 = compute_rotated_head_world_bounds(tmp0, entity_y_off=3.2375)
        if wb0:
            if wb0["width"] > 2.25:
                fac = 2.15 / wb0["width"]
                sc_list = [round(v * fac, 3) for v in sc_list]
                h_disp["scale"] = sc_list
            tmp1 = {"elements": els, "display": {"head": {"rotation": h_disp.get("rotation", [0, 0, 0]), "translation": [0.0, 0.0, 0.0], "scale": sc_list}}}
            wb1 = compute_rotated_head_world_bounds(tmp1, entity_y_off=3.2375)
            if wb1:
                cy_w = (wb1["min_y"] + wb1["max_y"]) * 0.5
                target_cy = 1.24  # shoulder-blade height on player back
                ty = max(-80.0, min(24.0, round((target_cy - cy_w) / HEAD_DISPLAY_UNIT, 2)))
                tr_list[0] = round(max(-24.0, min(24.0, -((wb1["min_x"] + wb1["max_x"]) * 0.5) / HEAD_DISPLAY_UNIT)), 2)
                tr_list[1] = ty
                # Ensure wings sit BEHIND player back (positive Z in ItemDisplay/HEAD space)
                tr_list[2] = round(max(4.5, min(10.0, abs(float(tr_list[2])) if float(tr_list[2]) != 0 else 6.0)), 2)
                h_disp["translation"] = tr_list
        disp["head"] = h_disp

    max_dim = max(bw, bh, bd)
    if slug == "cosmetic_head_kitsune_mask":
        # Painted fox face points toward -Z; rotate 175 deg so GUI faces straight at the player!
        disp["gui"] = {"rotation": [12.0, 175.0, 0.0], "translation": [0.0, 1.2, 0.0], "scale": [0.86, 0.86, 0.86]}
    elif slug == "cosmetic_head_earth_crown":
        disp["gui"] = {"rotation": [18.0, 115.0, 0.0], "translation": [0.0, 4.5, 0.0], "scale": [1.65, 1.65, 1.65]}
    elif slug == "cosmetic_wings_the_earth":
        disp["gui"] = {"rotation": [15.0, 72.0, 0.0], "translation": [0.0, -1.5, 0.0], "scale": [0.44, 0.44, 0.44]}
    elif "gui" not in disp or slug in HEAD_PROFILES or slug in WING_OVERRIDES:
        gui_sc = round(max(0.28, min(0.88, 13.5 / max_dim)), 3)
        ty_gui = round((8.0 - cy) * gui_sc * 0.45, 2)
        disp["gui"] = {
            "rotation": [18, 155, 0] if (slug.startswith("cosmetic_wings_") or slug.startswith("cosmetic_cape_")) else [18, 25, 0],
            "translation": [0.0, max(-6.0, min(6.0, ty_gui)), 0.0],
            "scale": [gui_sc, gui_sc, gui_sc],
        }

    return json.dumps(doc, indent=2).encode("utf-8")


def compile_effects1(effects_zip: Path, files: Dict[str, bytes], vfx_entries: List[Tuple[int, str]]) -> Dict[str, str]:
    """Compiles 24 effects1.zip animations into lightweight vertical .png + .png.mcmeta strips."""
    tex_refs: Dict[str, str] = {}
    with zipfile.ZipFile(effects_zip) as zf:
        names = zf.namelist()
        for cmd, slug, pref, ft, horiz, crossed in EFFECTS1_CURATED:
            seq = sorted(n for n in names if n.startswith(pref) and n.endswith(".png"))
            if not seq:
                parent = "/".join(pref.split("/")[:4]) + "/"
                cands = sorted(n for n in names if n.startswith(parent) and "_large_" in n and n.endswith(".png"))
                if cands:
                    fdir = str(Path(cands[0]).parent).replace("\\", "/") + "/"
                    seq = [c for c in cands if c.startswith(fdir)]
            if not seq:
                continue

            frames = [pad_square_frame(Image.open(io.BytesIO(zf.read(p))).convert("RGBA")) for p in seq]
            side = frames[0].width
            strip = Image.new("RGBA", (side, side * len(frames)), (0, 0, 0, 0))
            for i, fr in enumerate(frames):
                strip.paste(fr, (0, i * side))

            tex_rel = f"item/vfx/{slug}"
            files[f"assets/apexsions/textures/{tex_rel}.png"] = img_to_png_bytes(strip)
            files[f"assets/apexsions/textures/{tex_rel}.png.mcmeta"] = json.dumps(
                {"animation": {"frametime": ft, "interpolate": False}}, indent=2
            ).encode("utf-8")
            tex_refs[slug] = f"apexsions:{tex_rel}"

            mod = make_flat_vfx_billboard_json(f"apexsions:{tex_rel}", horizontal=horiz, crossed=crossed)
            files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps(mod, indent=2).encode("utf-8")
            vfx_entries.append((cmd, slug))
    return tex_refs


# ==============================================================================
# 6. MAIN MASTER LAYER PACK BUILDER & VALIDATOR
# ==============================================================================

def merge_range_dispatch(
    files: Dict[str, bytes],
    material: str,
    new_entries: List[Tuple[int, str]],
    parent_legacy: str = "minecraft:item/generated",
    fallback_obj: Optional[Dict[str, Any]] = None,
) -> None:
    """Safely merges new (CMD, model_name) entries into BOTH 1.21.4+ items/*.json and legacy models/item/*.json,
    preserving any existing complex (condition/select/range_dispatch) threshold entries."""
    existing_entries: Dict[int, Dict[str, Any]] = {}
    existing_fallback: Optional[Dict[str, Any]] = None
    item_path = f"assets/minecraft/items/{material}.json"
    if item_path in files:
        doc = json.loads(files[item_path].decode("utf-8"))
        existing_fallback = doc.get("model", {}).get("fallback")
        for e in doc.get("model", {}).get("entries", []):
            existing_entries[int(e["threshold"])] = e["model"]

    for cmd, model_name in new_entries:
        ref = model_name if ":" in model_name else f"apexsions:item/{model_name}"
        if cmd in existing_entries:
            prev_ref = existing_entries[cmd].get("model") if isinstance(existing_entries[cmd], dict) else None
            if prev_ref != ref:
                raise ValueError(f"CMD collision on {material} threshold {cmd}: {existing_entries[cmd]} vs {ref}")
        existing_entries[cmd] = {"type": "minecraft:model", "model": ref}

    sorted_items = sorted(existing_entries.items(), key=lambda x: x[0])
    chosen_fb = fallback_obj or existing_fallback or {"type": "minecraft:model", "model": f"minecraft:item/{material}"}
    files[item_path] = json.dumps({
        "model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:custom_model_data",
            "fallback": chosen_fb,
            "entries": [
                {"threshold": cmd, "model": m_obj}
                for cmd, m_obj in sorted_items
            ],
        }
    }, indent=2).encode("utf-8")

    # Preserve complex legacy overrides (e.g., pulling/blocking) while adding simple ones
    legacy_path = f"assets/minecraft/models/item/{material}.json"
    legacy_ov: List[Dict[str, Any]] = []
    if legacy_path in files:
        try:
            legacy_ov = list(json.loads(files[legacy_path].decode("utf-8")).get("overrides", []))
        except Exception:
            legacy_ov = []
    new_cmds = {cmd for cmd, _ in new_entries}
    legacy_ov = [o for o in legacy_ov if o.get("predicate", {}).get("custom_model_data") not in new_cmds]
    for cmd, model_name in sorted(new_entries, key=lambda x: x[0]):
        ref = model_name if ":" in model_name else f"apexsions:item/{model_name}"
        legacy_ov.append({"predicate": {"custom_model_data": cmd}, "model": ref})
    legacy_ov.sort(key=lambda o: (o.get("predicate", {}).get("custom_model_data", 0), len(o.get("predicate", {}))))
    if material not in ("shield", "chest"):
        files[legacy_path] = json.dumps({
            "parent": parent_legacy,
            "textures": {"layer0": f"minecraft:item/{material}"},
            "overrides": legacy_ov,
        }, indent=2).encode("utf-8")


def merge_complex_item_entry(
    files: Dict[str, bytes],
    material: str,
    cmd: int,
    model_obj: Dict[str, Any],
    legacy_overrides: List[Dict[str, Any]],
    fallback_obj: Optional[Dict[str, Any]] = None,
    parent_legacy: str = "minecraft:item/generated",
) -> None:
    """Merges a complex 1.21.4+ composite item model (bow pulling, crossbow charge, shield blocking) into items/*.json."""
    item_path = f"assets/minecraft/items/{material}.json"
    existing_entries: Dict[int, Dict[str, Any]] = {}
    existing_fb: Optional[Dict[str, Any]] = None
    if item_path in files:
        doc = json.loads(files[item_path].decode("utf-8"))
        existing_fb = doc.get("model", {}).get("fallback")
        for e in doc.get("model", {}).get("entries", []):
            existing_entries[int(e["threshold"])] = e["model"]

    existing_entries[cmd] = model_obj
    sorted_items = sorted(existing_entries.items(), key=lambda x: x[0])
    chosen_fb = fallback_obj or existing_fb or {"type": "minecraft:model", "model": f"minecraft:item/{material}"}
    files[item_path] = json.dumps({
        "model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:custom_model_data",
            "fallback": chosen_fb,
            "entries": [{"threshold": k, "model": v} for k, v in sorted_items],
        }
    }, indent=2).encode("utf-8")

    if material not in ("shield", "chest"):
        legacy_path = f"assets/minecraft/models/item/{material}.json"
        ov: List[Dict[str, Any]] = []
        if legacy_path in files:
            try:
                ov = list(json.loads(files[legacy_path].decode("utf-8")).get("overrides", []))
            except Exception:
                ov = []
        ov = [o for o in ov if o.get("predicate", {}).get("custom_model_data") != cmd]
        ov.extend(legacy_overrides)
        ov.sort(key=lambda o: (o.get("predicate", {}).get("custom_model_data", 0), len(o.get("predicate", {}))))
        files[legacy_path] = json.dumps({
            "parent": parent_legacy,
            "textures": {"layer0": f"minecraft:item/{material}"},
            "overrides": ov,
        }, indent=2).encode("utf-8")


def _collect_item_model_refs(node: Any, out: List[str]) -> None:
    if not isinstance(node, dict):
        return
    t = node.get("type")
    if t == "minecraft:model" and isinstance(node.get("model"), str):
        out.append(node["model"])
    elif t == "minecraft:condition":
        _collect_item_model_refs(node.get("on_true"), out)
        _collect_item_model_refs(node.get("on_false"), out)
    elif t == "minecraft:select":
        for c in node.get("cases", []):
            _collect_item_model_refs(c.get("model"), out)
        _collect_item_model_refs(node.get("fallback"), out)
    elif t == "minecraft:range_dispatch":
        for e in node.get("entries", []):
            _collect_item_model_refs(e.get("model"), out)
        _collect_item_model_refs(node.get("fallback"), out)


def merge_fishing_rod_entry(files: Dict[str, bytes], cmd: int, idle_ref: str, cast_ref: str) -> None:
    item_path = "assets/minecraft/items/fishing_rod.json"
    legacy_path = "assets/minecraft/models/item/fishing_rod.json"

    doc = json.loads(files[item_path].decode("utf-8"))
    entries = [e for e in doc["model"]["entries"] if int(e["threshold"]) != cmd]
    entries.append({
        "threshold": cmd,
        "model": {
            "type": "minecraft:condition",
            "property": "minecraft:fishing_rod/cast",
            "on_true": {"type": "minecraft:model", "model": cast_ref},
            "on_false": {"type": "minecraft:model", "model": idle_ref},
        },
    })
    entries.sort(key=lambda e: int(e["threshold"]))
    doc["model"]["entries"] = entries
    files[item_path] = json.dumps(doc, indent=2).encode("utf-8")

    leg = json.loads(files[legacy_path].decode("utf-8"))
    ov = [o for o in leg.get("overrides", []) if o.get("predicate", {}).get("custom_model_data") != cmd]
    ov.append({"predicate": {"custom_model_data": cmd}, "model": idle_ref})
    ov.append({"predicate": {"custom_model_data": cmd, "cast": 1}, "model": cast_ref})
    leg["overrides"] = ov
    files[legacy_path] = json.dumps(leg, indent=2).encode("utf-8")


def validate_pack(files: Dict[str, bytes]) -> Dict[str, Any]:
    """Strict pre-deploy integrity gate: zero broken JSONs, refs, uppercase paths, or missing sounds."""
    errors: List[str] = []
    model_count = 0
    tex_count = 0
    ogg_count = 0

    for rel in files:
        if rel.startswith("assets/"):
            if not VALID_PATH_RE.match(rel):
                errors.append(f"Invalid uppercase/illegal asset path: {rel}")
        if rel.endswith(".png"):
            tex_count += 1
        elif rel.endswith(".ogg"):
            ogg_count += 1

    # Verify every JSON & internal model/texture ref under apexsions:
    for rel, raw in files.items():
        if not rel.endswith(".json"):
            continue
        try:
            doc = json.loads(raw.decode("utf-8"))
        except Exception as e:
            errors.append(f"Corrupt JSON {rel}: {e}")
            continue

        if rel.startswith("assets/apexsions/models/"):
            model_count += 1
            for tk, tv in doc.get("textures", {}).items():
                if isinstance(tv, str) and tv.startswith("apexsions:"):
                    sub = tv.split(":", 1)[1]
                    if rel.startswith("assets/apexsions/models/item/") and not sub.startswith("item/"):
                        errors.append(f"Non-item-atlas texture {tv} in {rel} (breaks Minecraft 1.21.11/26.x items atlas)")
                    tp = f"assets/apexsions/textures/{sub}.png"
                    if tp not in files:
                        errors.append(f"Missing texture {tp} referenced by {rel}")
            for ei, el in enumerate(doc.get("elements") or []):
                f0, t0 = el.get("from", [0, 0, 0]), el.get("to", [0, 0, 0])
                for ax in range(3):
                    if f0[ax] > t0[ax]:
                        errors.append(f"Inverted bounds in {rel} el[{ei}] axis {ax}: {f0[ax]} > {t0[ax]}")
                    if f0[ax] < -16.0 or t0[ax] > 32.0:
                        errors.append(f"Out-of-bounds in {rel} el[{ei}] axis {ax}: {f0[ax]}..{t0[ax]}")
                rot = el.get("rotation")
                if isinstance(rot, dict):
                    if any(k in rot for k in ("x", "y", "z")):
                        errors.append(f"Multi-axis xyz rotation in {rel} el[{ei}]: {rot}")
                    elif rot.get("axis") not in ("x", "y", "z") or float(rot.get("angle", 999)) not in STD_ANGLES:
                        errors.append(f"Invalid rotation in {rel} el[{ei}]: {rot}")
                faces = el.get("faces") or {}
                if not faces:
                    errors.append(f"Empty faces in {rel} el[{ei}]")
                for fk, fv in faces.items():
                    uv = fv.get("uv")
                    if uv and (len(uv) != 4 or any(c < 0.0 or c > 16.0 for c in uv)):
                        errors.append(f"Out-of-range UV in {rel} el[{ei}].{fk}: {uv}")
                    frot = fv.get("rotation")
                    if frot is not None and frot not in (0, 90, 180, 270):
                        errors.append(f"Invalid face rotation in {rel} el[{ei}].{fk}: {frot}")
            for dk, dv in (doc.get("display") or {}).items():
                sc = dv.get("scale")
                if sc and any(abs(v) > 4.0 for v in sc):
                    errors.append(f"Display scale > 4 in {rel} {dk}: {sc}")
                tr = dv.get("translation")
                if tr and any(abs(v) > 80.0 for v in tr):
                    errors.append(f"Display translation > 80 in {rel} {dk}: {tr}")
            # V5.7 Hard Cosmetic World-Bounds Gate (Player HEAD y=1.62; HMCCosmetics Backpack ArmorStand HEAD y=3.2375)
            base_name = Path(rel).stem
            native_preserve = {
                "cosmetic_wings_the_earth",
                "cosmetic_head_earth_crown",
                "cosmetic_wings_kitsune_tails",
                "cosmetic_wings_samurai_banner",
                "cosmetic_head_samurai_kabuto",
                "cosmetic_head_kitsune_mask",
                "cosmetic_head_oni_horns",
                "cosmetic_wings_shadow_dragon",
                "cosmetic_wings_cyber_jetpack",
                "cosmetic_head_phantom_king_crown",
                "cosmetic_head_shadow_dragon",
                "cosmetic_head_cyber_visor",
                "cosmetic_head_pirate_hat",
            }
            if base_name in native_preserve:
                # Author-calibrated HMCCosmetics transforms preserved verbatim
                pass
            elif base_name.startswith("cosmetic_head_") or base_name.startswith("cosmetic_crown_"):
                wb = compute_rotated_head_world_bounds(doc, entity_y_off=1.62)
                if wb and wb["width"] > 1.35:
                    errors.append(f"Oversized head cosmetic {base_name}: world width={wb['width']:.2f}m > 1.35m")
            elif base_name.startswith("cosmetic_wings_") or base_name.startswith("cosmetic_cape_"):
                wb = compute_rotated_head_world_bounds(doc, entity_y_off=3.2375)
                if wb:
                    if wb["width"] > 2.90:
                        errors.append(f"Oversized wing cosmetic {base_name}: world width={wb['width']:.2f}m > 2.90m")
                    if wb["min_y"] < -0.15:
                        errors.append(f"Ground-clipping wing cosmetic {base_name}: min_y={wb['min_y']:.2f}m < -0.15m")
        elif rel.startswith("assets/minecraft/items/"):
            seen_t = set()
            for entry in doc.get("model", {}).get("entries", []):
                t = int(entry["threshold"])
                if t in seen_t:
                    errors.append(f"Duplicate CMD {t} in {rel}")
                seen_t.add(t)
                refs: List[str] = []
                _collect_item_model_refs(entry.get("model"), refs)
                for ref in refs:
                    if ref.startswith("apexsions:"):
                        mp = f"assets/apexsions/models/{ref.split(':', 1)[1]}.json"
                        if mp not in files:
                            errors.append(f"Missing model {mp} referenced by {rel}")
        elif rel.endswith("sounds.json"):
            ns = rel.split("/")[1]
            # Only enforce bundled .ogg existence for custom namespaces (vanilla minecraft/stellarity reference client-JAR sounds)
            if ns in ("apexsions", "littleroom_oathbreaker", "littleroom_crownsplitter", "bettermodel"):
                for ev, cfg in doc.items():
                    for s in cfg.get("sounds", []):
                        sname = s["name"] if isinstance(s, dict) else s
                        if ":" in sname:
                            sns, sp = sname.split(":", 1)
                        else:
                            sns, sp = ns, sname
                        if sns == "minecraft":
                            continue
                        ogg_p = f"assets/{sns}/sounds/{sp}.ogg"
                        if ogg_p not in files:
                            errors.append(f"Missing sound {ogg_p} referenced by {rel}:{ev}")

    if errors:
        raise RuntimeError(f"Resource pack validation FAILED ({len(errors)} errors):\n" + "\n".join(errors[:25]))
    return {"models": model_count, "textures": tex_count, "sounds": ogg_count, "errors": 0}


def build_master_layer(
    in_rp: Path,
    out_rp: Path,
    v5_assets_dir: Path,
    raw_v5_dir: Optional[Path],
    packs_dir: Optional[Path],
    effects_zip: Optional[Path],
    littleroom_dir: Optional[Path],
) -> Dict[str, Any]:
    files: Dict[str, bytes] = {}
    with zipfile.ZipFile(in_rp, "r") as zin:
        for name in zin.namelist():
            if not name.endswith("/"):
                files[name] = zin.read(name)

    v5_assets_dir.mkdir(parents=True, exist_ok=True)

    # ------------------------------------------------------------------
    # STEP 1: EXTRACT & PERSIST REPRODUCIBLE V5 ORIGINAL ASSETS IN REPO
    # ------------------------------------------------------------------
    v5_raw_map = [
        ("stormbreaker_greatsword.png", "stormbreaker_greatsword_1797334952195.jpg", 128, False, True),
        ("solarflare_scythe.png",       "solarflare_scythe_sprite_1797334883441.jpg", 128, False, True),
        ("sylvan_fang_halberd.png",     "sylvan_fang_halberd_sprite_1797340556250.jpg", 128, False, True),
        ("abyssal_sovereign_trident.png","abyssal_sovereign_trident_1797340570679.jpg", 128, True, True),
        ("wing_solar_seraphim.png",     "solar_seraphim_wing_1797339031186.jpg", 256, False, False),
        ("wing_storm_valkyrie.png",     "storm_valkyrie_wing_1797339034237.jpg", 256, False, False),
        ("wing_sylvamoor_verdant.png",  "sylvamoor_verdant_wing_1797340657425.jpg", 256, False, False),
        ("wing_abyssal_rift.png",       "abyssal_rift_wing_1797340662209.jpg", 256, True, False),
    ]
    if raw_v5_dir and raw_v5_dir.exists():
        for out_fn, src_fn, gn, strict_m, center_c in v5_raw_map:
            src_p = raw_v5_dir / src_fn
            dest_p = v5_assets_dir / out_fn
            if src_p.exists():
                im = extract_v5_sprite_from_jpg(src_p, grid_n=gn, strict_magenta=strict_m, center_canvas=center_c)
                im.save(dest_p, format="PNG", optimize=True)
        slash_src = raw_v5_dir / "pixel_sword_slash_arc_vfx_1797339035532.jpg"
        if slash_src.exists():
            for pal in ("fire", "storm", "verdant", "void"):
                extract_pixel_slash_128(slash_src, pal).save(v5_assets_dir / f"slash_pixel_{pal}.png", format="PNG", optimize=True)

    # Track all new CustomModelData entries by base material
    by_mat: Dict[str, List[Tuple[int, str]]] = {}
    vfx_entries: List[Tuple[int, str]] = []
    cosmetic_entries: List[Tuple[int, str]] = []

    # ------------------------------------------------------------------
    # STEP 2: COMPILE 24 EFFECTS1.ZIP .MCMETA PIXEL ANIMATIONS (CMD 6013..6036)
    # ------------------------------------------------------------------
    eff_refs: Dict[str, str] = {}
    if effects_zip and effects_zip.exists():
        eff_refs = compile_effects1(effects_zip, files, vfx_entries)

    # ------------------------------------------------------------------
    # STEP 3: V5 PIXEL SLASHES, GROUND FISSURES & 3D SHATTER SHARDS (CMD 6001..6012)
    # ------------------------------------------------------------------
    pal_defs = [
        (0, "fire",    (254, 240, 138), (249, 115, 22), (124, 45, 18), (30, 24, 28)),
        (1, "storm",   (224, 242, 254), (56, 189, 248), (30, 58, 138), (24, 34, 52)),
        (2, "verdant", (220, 252, 231), (34, 197, 94),  (20, 83, 45),  (22, 34, 26)),
        (3, "void",    (245, 208, 254), (168, 85, 247), (59, 7, 100),  (20, 14, 32)),
    ]
    shard_tex_refs: Dict[str, str] = {}
    for idx, pal, c_core, c_mid, c_dark, s_base in pal_defs:
        sl_p = v5_assets_dir / f"slash_pixel_{pal}.png"
        if sl_p.exists():
            files[f"assets/apexsions/textures/item/vfx/slash_{pal}.png"] = sl_p.read_bytes()
            files[f"assets/apexsions/models/item/vfx_slash_{pal}.json"] = json.dumps(
                make_curved_slash_vfx_json(f"apexsions:item/vfx/slash_{pal}"), indent=2
            ).encode("utf-8")
            vfx_entries.append((6001 + idx, f"vfx_slash_{pal}"))

        fis_im = make_pixel_fissure(c_core, c_mid, c_dark)
        sh_im = make_shard_tex(s_base, c_mid)
        fis_ref = f"apexsions:item/vfx/fissure_{pal}"
        sh_ref = f"apexsions:item/vfx/shard_{pal}"
        shard_tex_refs[pal] = sh_ref
        files[f"assets/apexsions/textures/item/vfx/fissure_{pal}.png"] = img_to_png_bytes(fis_im)
        files[f"assets/apexsions/textures/item/vfx/shard_{pal}.png"] = img_to_png_bytes(sh_im)

        files[f"assets/apexsions/models/item/vfx_fissure_{pal}.json"] = json.dumps(
            make_flat_vfx_billboard_json(fis_ref, horizontal=True), indent=2
        ).encode("utf-8")
        vfx_entries.append((6005 + idx, f"vfx_fissure_{pal}"))

        files[f"assets/apexsions/models/item/vfx_shatter_{pal}.json"] = json.dumps(
            make_ground_shatter_vfx_json(fis_ref, sh_ref), indent=2
        ).encode("utf-8")
        vfx_entries.append((6009 + idx, f"vfx_shatter_{pal}"))

    # Gem & crown textures (under textures/item/vfx/ for native 1.21.11/26.x items atlas!)
    files["assets/apexsions/textures/item/vfx/crown_obsidian.png"] = img_to_png_bytes(make_shard_tex((30, 32, 44), (234, 179, 8)))
    files["assets/apexsions/textures/item/vfx/gem_solar.png"] = img_to_png_bytes(make_shard_tex((249, 115, 22), (254, 249, 195)))
    files["assets/apexsions/textures/item/vfx/gem_storm.png"] = img_to_png_bytes(make_shard_tex((56, 189, 248), (224, 242, 254)))
    files["assets/apexsions/textures/item/vfx/gem_verdant.png"] = img_to_png_bytes(make_shard_tex((34, 197, 94), (220, 252, 231)))
    files["assets/apexsions/textures/item/vfx/gem_void.png"] = img_to_png_bytes(make_shard_tex((168, 85, 247), (245, 208, 254)))

    # ------------------------------------------------------------------
    # STEP 3B: 8 SCULPTED 3D SKILL PROP MODELS (CMD 6053..6060)
    # ------------------------------------------------------------------
    skill_prop_entries = build_3d_skill_props(files)
    vfx_entries.extend(skill_prop_entries)

    # ------------------------------------------------------------------
    # STEP 4: 4 ORIGINAL V5.2 HYBRID-3D KINGDOM WEAPONS (BASE 5001..5004 & AWAKENED 5011..5014)
    # ------------------------------------------------------------------
    v5_weapons = [
        (5001, 5011, "stormbreaker_greatsword", "vfx_lightning_aura"),
        (5002, 5012, "solarflare_scythe",       "vfx_fire_aura"),
        (5003, 5013, "sylvan_fang_halberd",     "vfx_spell_thorns"),
        (5004, 5014, "abyssal_sovereign_trident","vfx_arcane_absorb"),
    ]
    for base_cmd, awak_cmd, slug, aura_slug in v5_weapons:
        sp = v5_assets_dir / f"{slug}.png"
        if not sp.exists():
            continue
        b_slug, b_doc = build_hybrid_3d_kingdom_weapon(slug, sp, None, awakened=False, files=files)
        files[f"assets/apexsions/models/item/{b_slug}.json"] = json.dumps(b_doc, indent=2).encode("utf-8")
        by_mat.setdefault("netherite_sword", []).append((base_cmd, b_slug))

        aura_ref = eff_refs.get(aura_slug)
        a_slug, a_doc = build_hybrid_3d_kingdom_weapon(slug, sp, aura_ref, awakened=True, files=files)
        files[f"assets/apexsions/models/item/{a_slug}.json"] = json.dumps(a_doc, indent=2).encode("utf-8")
        by_mat.setdefault("netherite_sword", []).append((awak_cmd, a_slug))

    # ------------------------------------------------------------------
    # STEP 5: 4 ORIGINAL V5 3D WINGS (7001..7004) + 2 SCULPTED CROWNS (7101..7102)
    # ------------------------------------------------------------------
    v5_wings = [
        (7001, "cosmetic_wings_solar_seraphim",   "wing_solar_seraphim.png",   "vfx_fire_aura"),
        (7002, "cosmetic_wings_storm_valkyrie",   "wing_storm_valkyrie.png",   "vfx_lightning_aura"),
        (7003, "cosmetic_wings_sylvamoor_verdant","wing_sylvamoor_verdant.png","vfx_sparkle_burst"),
        (7004, "cosmetic_wings_abyssal_rift",     "wing_abyssal_rift.png",     "vfx_arcane_absorb"),
    ]
    for cmd, slug, fn, aura_slug in v5_wings:
        wp = v5_assets_dir / fn
        if not wp.exists():
            continue
        tref = f"apexsions:item/cosmetics/{slug}"
        files[f"assets/apexsions/textures/item/cosmetics/{slug}.png"] = wp.read_bytes()
        files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps(
            make_v5_wing_json(tref, eff_refs.get(aura_slug)), indent=2
        ).encode("utf-8")
        cosmetic_entries.append((cmd, slug))

    # 2 V5 Sculpted Crowns
    files["assets/apexsions/models/item/cosmetic_crown_solar_halo.json"] = json.dumps(
        make_v5_crown_json("apexsions:item/vfx/crown_obsidian", "apexsions:item/vfx/gem_solar", with_halo=True), indent=2
    ).encode("utf-8")
    cosmetic_entries.append((7101, "cosmetic_crown_solar_halo"))

    files["assets/apexsions/models/item/cosmetic_crown_tempest_horns.json"] = json.dumps(
        make_v5_crown_json("apexsions:item/vfx/crown_obsidian", "apexsions:item/vfx/gem_storm", with_halo=False), indent=2
    ).encode("utf-8")
    cosmetic_entries.append((7102, "cosmetic_crown_tempest_horns"))

    # 10 Animated Pixel Aura Cosmetics on paper (CMD 7201..7210)
    aura_cosmetic_map = [
        (7201, "cosmetic_aura_solar_ember",      "vfx_fire_aura"),
        (7202, "cosmetic_aura_tempest_lightning","vfx_lightning_aura"),
        (7203, "cosmetic_aura_verdant_thorns",   "vfx_spell_thorns"),
        (7204, "cosmetic_aura_abyssal_void",     "vfx_arcane_absorb"),
        (7205, "cosmetic_aura_celestial_stars",  "vfx_sparkle_burst"),
        (7206, "cosmetic_aura_midas_coins",      "vfx_coin_burst"),
        (7207, "cosmetic_aura_ocean_bubbles",    "vfx_bubble_burst"),
        (7208, "cosmetic_aura_frost_sovereign",  "vfx_spell_ice"),
        (7209, "cosmetic_aura_healing_bloom",    "vfx_spell_heal"),
        (7210, "cosmetic_aura_royal_shield",     "vfx_spell_defense"),
    ]
    for cmd, slug, eff_slug in aura_cosmetic_map:
        if eff_slug in eff_refs:
            files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps(
                make_flat_vfx_billboard_json(eff_refs[eff_slug], horizontal=False, gui_scale=0.42), indent=2
            ).encode("utf-8")
            cosmetic_entries.append((cmd, slug))

    # ------------------------------------------------------------------
    # STEP 6: IMPORT ALL 11 EXTERNAL USER PACKS (BRUTAL LEGENDS F4 + CELESTIAL + GALAXY)
    # ------------------------------------------------------------------
    imported_counts = {
        "bl_weapons": 0, "bl_cosmetics": 0, "celestial": 0, "galaxy": 0, "armor_skins": 0,
        "v53_rods": 0, "v53_baits": 0, "v53_earth": 0, "v53_japanese": 0, "v53_corepack": 0, "v53_crates": 0,
    }
    armor_layer1_map: Dict[str, Optional[bytes]] = {}
    if packs_dir and packs_dir.exists():
        def find_zip(substr: str) -> Optional[Path]:
            for p in packs_dir.glob("*.zip"):
                if substr.lower() in p.name.lower():
                    return p
            return None

        # Map exact uploaded filenames (supports both original names and media_* uploaded names!)
        pack_zips = {
            "ubi":      find_zip("a10b44c5") or find_zip("UbiBrutalLegends"),
            "zero":     find_zip("06bd9efa") or find_zip("ZeroBrutalLegends"),
            "ragnarok": find_zip("a15aa46c") or find_zip("1_RagnarokBL"),
            "gluttony": find_zip("808366ab") or find_zip("Sin_Of_Gluttony"),
            "ajul":     find_zip("096aec6c") or find_zip("AjulBrutalLegends"),
            "maji":     find_zip("e32170c4") or find_zip("SenjataMaji"),
            "lucifier": find_zip("1a4babde") or find_zip("Sayap_Lucifier"),
            "vel":      find_zip("231f4d43") or find_zip("FULL_SET_VEL"),
            "sloth":    find_zip("cf344a2e") or find_zip("SLOTH_EVOLUTION"),
            "celestial":find_zip("a2923999") or find_zip("Celestial_Cosmetics"),
            "galaxy":   find_zip("0e11ae4b") or find_zip("3f9ecf27") or find_zip("Galaxy_Weapon"),
            # V5.3 Grand Expansion Packs
            "earth":    find_zip("956fef41") or find_zip("the_earth"),
            "japanese": find_zip("9648dfcd") or find_zip("japanese_legends"),
            "corepack": find_zip("17824d77") or find_zip("CorePack"),
            "ec_vol1":  find_zip("94e944cd") or find_zip("ec_fishing_rods_vol1"),
            "ec_vol2":  find_zip("4f4b84d7") or find_zip("ec_fishing_rods_vol2"),
            "ec_vol3":  find_zip("5c9b58b1") or find_zip("ec_fishing_rods_vol3"),
            "fishpack": find_zip("d851514a") or find_zip("fishing_pack"),
            # V5.7 Cosmetics-Expansion Pack
            "cosmetics_expansion": find_zip("bbbaacf3") or find_zip("Cosmetics-Expansion"),
        }

        # 6a. 12 Brutal Legends F4 / EBT Weapons (CMD 5021..5032)
        bl_weapons = [
            ("ubi",      "assets/minecraft/optifine/cit/doombringer_greatsword/ezzz.json", "bl_doombringer_greatsword", "bl_doombringer", "netherite_sword", 5021),
            ("zero",     "assets/minecraft/optifine/cit/pride/pridepurple.json",           "bl_blade_of_pride",         "bl_pride",       "netherite_sword", 5022),
            ("ragnarok", "assets/minecraft/optifine/cit/eve_gluttony/model.json",          "bl_gluttony_fang",          "bl_gluttony1",   "netherite_sword", 5023),
            ("gluttony", "Sin Of Gluttony Evo/assets/minecraft/optifine/cit/sin_of_gluttony_evo_faithful/gluttony_evo.json", "bl_ravenous_evo", "bl_gluttony2", "netherite_sword", 5024),
            ("ragnarok", "assets/minecraft/optifine/cit/dio_envy/model.json",              "bl_envious_bow",            "bl_envy1",       "bow",             5025),
            ("ajul",     "assets/minecraft/optifine/cit/envy/evo.json",                    "bl_envy_crossbow_evo",      "bl_envy2",       "crossbow",        5026),
            ("sloth",    "assets/minecraft/optifine/cit/sloth/sloth.json",                 "bl_sloth_scepter",          "bl_sloth",       "netherite_sword", 5027),
            ("vel",      "assets/minecraft/optifine/cit/glds/glds.json",                   "bl_crimson_gladius",        "bl_vel_glds",    "netherite_sword", 5028),
            ("maji",     "assets/minecraft/optifine/cit/senjata_maji/wip.json",            "bl_radiant_gauntlet",       "bl_maji",        "netherite_sword", 5029),
            ("ragnarok", "assets/minecraft/optifine/cit/yuki_greed/model.json",            "bl_avarice_greed",          "bl_greed",       "netherite_sword", 5030),
            ("ragnarok", "assets/minecraft/optifine/cit/riviel_warth/model.json",          "bl_wrath_cleaver",          "bl_wrath",       "netherite_sword", 5031),
            ("ragnarok", "assets/minecraft/optifine/cit/edib_pride/model.json",            "bl_imperial_pride",         "bl_edib",        "netherite_sword", 5032),
        ]
        for pk, jm, slug, ns_dir, mat, cmd in bl_weapons:
            zp = pack_zips.get(pk)
            if not zp:
                continue
            with zipfile.ZipFile(zp) as zf:
                if jm in zf.namelist():
                    import_external_json_model(zf, jm, slug, ns_dir, files, max_elements=220, max_frame_w=256)
                    by_mat.setdefault(mat, []).append((cmd, slug))
                    imported_counts["bl_weapons"] += 1

        # 6b. Brutal Legends F4 / EBT Wings, Capes, Horns, Masks, Orbiting Planet Halo!
        bl_cosmetics = [
            ("ubi",      "assets/minecraft/optifine/cit/sayap_ubi/model.json",           "cosmetic_wings_crimson_demon", "bl_sayap_ubi",    7005),
            ("lucifier", "assets/minecraft/optifine/cit/mask/ragnarok/sayap peppey/model.json", "cosmetic_wings_lucifer_night", "bl_sayap_lucifer", 7006),
            ("sloth",    "assets/minecraft/optifine/cit/jubah/jubah.json",               "cosmetic_cape_sloth_rune",     "bl_jubah_sloth",  7007),
            ("vel",      "assets/minecraft/optifine/cit/robe/vel.json",                  "cosmetic_cape_vel_crimson",    "bl_robe_vel",     7008),
            ("ajul",     "assets/minecraft/optifine/cit/cosmetic/model.json",            "cosmetic_head_planet_halo",    "bl_ajul_planet",  7103),
            ("ubi",      "assets/minecraft/optifine/cit/tanduk_ubi/model_tanduk.json",   "cosmetic_head_crimson_horns",  "bl_tanduk_ubi",   7104),
            ("zero",     "assets/minecraft/optifine/cit/zero/zer.json",                  "cosmetic_head_void_antlers",   "bl_zero_horn",    7105),
            ("vel",      "assets/minecraft/optifine/cit/hat/veil.json",                  "cosmetic_head_flame_veil",     "bl_vel_veil",     7106),
            ("sloth",    "assets/minecraft/optifine/cit/hat/hat.json",                   "cosmetic_head_sloth_hat",      "bl_sloth_hat",    7107),
            ("ragnarok", "assets/minecraft/optifine/cit/eve/model.json",                 "cosmetic_head_mystic_eye",     "bl_eve_mask",     7108),
        ]
        for pk, jm, slug, ns_dir, cmd in bl_cosmetics:
            zp = pack_zips.get(pk)
            if not zp:
                continue
            with zipfile.ZipFile(zp) as zf:
                if jm in zf.namelist():
                    import_external_json_model(zf, jm, slug, ns_dir, files, max_elements=220, max_frame_w=256)
                    cosmetic_entries.append((cmd, slug))
                    imported_counts["bl_cosmetics"] += 1

        # 6c. 3 Native 1.21.4-26.4 Armor Skins (assets/apexsions/equipment/*.json — ZERO OptiFine!)
        armor_defs = [
            ("ajul",  "envy_knight",  "assets/minecraft/optifine/cit/armor_envy/rasya_armor_layer_1.png", "assets/minecraft/optifine/cit/armor_envy/rasya_armor_layer_2.png"),
            ("vel",   "vel_crimson",  "assets/minecraft/optifine/cit/armor/vel_armor_layer_1.png",        "assets/minecraft/optifine/cit/armor/vel_armor_layer_2.png"),
            ("sloth", "sloth_evo",    "assets/minecraft/optifine/cit/armor/sloth_armor_layer_1.png",      "assets/minecraft/optifine/cit/armor/sloth_armor_layer_2.png"),
        ]
        for pk, aid, l1, l2 in armor_defs:
            zp = pack_zips.get(pk)
            if not zp:
                continue
            with zipfile.ZipFile(zp) as zf:
                if l1 in zf.namelist() and l2 in zf.namelist():
                    # Crisp NEAREST resize of oversized 1024x512/512x256 armor sheets down to 256x128 for fast download
                    l1_im = Image.open(io.BytesIO(zf.read(l1))).convert("RGBA")
                    l2_im = Image.open(io.BytesIO(zf.read(l2))).convert("RGBA")
                    if l1_im.width > 256:
                        l1_im = l1_im.resize((256, 128), Image.Resampling.NEAREST)
                    if l2_im.width > 256:
                        l2_im = l2_im.resize((256, 128), Image.Resampling.NEAREST)
                    l1_bytes = img_to_png_bytes(l1_im)
                    l2_bytes = img_to_png_bytes(l2_im)
                    armor_layer1_map[aid] = l1_bytes
                    files[f"assets/apexsions/textures/entity/equipment/humanoid/{aid}.png"] = l1_bytes
                    files[f"assets/apexsions/textures/entity/equipment/humanoid_leggings/{aid}.png"] = l2_bytes
                    files[f"assets/apexsions/textures/entity/equipment/humanoid_baby/{aid}.png"] = l1_bytes
                    files[f"assets/apexsions/equipment/{aid}.json"] = json.dumps({
                        "layers": {
                            "humanoid": [{"texture": f"apexsions:{aid}"}],
                            "humanoid_leggings": [{"texture": f"apexsions:{aid}"}],
                            "humanoid_baby": [{"texture": f"apexsions:{aid}"}],
                        }
                    }, indent=2).encode("utf-8")
                    imported_counts["armor_skins"] += 1

        # 6d. Celestial Cosmetics (11 Wings CMD 7011..7021 + 6 Headpieces CMD 7109..7114 = 17 Models!)
        cel_zp = pack_zips.get("celestial")
        if cel_zp:
            cel_prefix = "Stardust_Cosmetics/ItemsAdder/contents/stardust/resourcepack/assets/stardust/models/cosmetics/"
            cel_wings = [
                (7011, "wings/moon_angel_wings.json",        "cosmetic_wings_moon_angel"),
                (7012, "wings/star_angel_wings.json",        "cosmetic_wings_star_angel"),
                (7013, "wings/night_goddess_wings.json",     "cosmetic_wings_night_goddess"),
                (7014, "wings/star_spirit_wings.json",       "cosmetic_wings_star_spirit"),
                (7015, "wings/amber_butterfly_wings.json",   "cosmetic_wings_amber_butterfly"),
                (7016, "wings/crystal_butterfly_wings.json", "cosmetic_wings_crystal_butterfly"),
                (7017, "wings/neon_butterfly_wings.json",    "cosmetic_wings_neon_butterfly"),
                (7018, "wings/neon_fairy_wings.json",        "cosmetic_wings_neon_fairy"),
                (7019, "wings/neon_wings.json",              "cosmetic_wings_neon_celestial"),
                (7020, "wings/pearl_butterfly_wings.json",   "cosmetic_wings_pearl_butterfly"),
                (7021, "wings/star_butterfly_wings.json",    "cosmetic_wings_star_butterfly"),
            ]
            cel_heads = [
                (7109, "head/night_goddess_crown.json", "cosmetic_head_night_goddess_crown"),
                (7110, "head/star_fairy_crown.json",    "cosmetic_head_star_fairy_crown"),
                (7111, "head/pearl_diadem.json",        "cosmetic_head_pearl_diadem"),
                (7112, "head/flower_mask.json",         "cosmetic_head_flower_mask"),
                (7113, "head/flower_mask_high.json",    "cosmetic_head_flower_mask_high"),
                (7114, "head/veil_hat.json",            "cosmetic_head_celestial_veil"),
            ]
            with zipfile.ZipFile(cel_zp) as zf:
                for cmd, rel_j, slug in cel_wings + cel_heads:
                    jm = cel_prefix + rel_j
                    if jm in zf.namelist():
                        import_external_json_model(zf, jm, slug, "celestial", files, max_elements=220, max_frame_w=256)
                        cosmetic_entries.append((cmd, slug))
                        imported_counts["celestial"] += 1

        # 6e. Galaxy Weapon, Tool, Cosmetics & Tier-7 Mythic Fishing Rod (CMD 1007, 5041..5054, 7009..7010, 7115)
        gal_zp = pack_zips.get("galaxy")
        if gal_zp:
            gal_pref = "Galaxy Weapon & Tool Pack/resource_pack/assets/galaxy_set/models/galaxy_set/"
            with zipfile.ZipFile(gal_zp) as zf:
                # Tier-7 Mythic Fishing Rod (CMD 1007 + cast!)
                if (gal_pref + "fishing_rod.json") in zf.namelist() and (gal_pref + "fishing_rod_cast.json") in zf.namelist():
                    idle_r = import_external_json_model(zf, gal_pref + "fishing_rod.json", "rod_galaxy_astral", "galaxy", files)
                    cast_r = import_external_json_model(zf, gal_pref + "fishing_rod_cast.json", "rod_galaxy_astral_cast", "galaxy", files)
                    merge_fishing_rod_entry(files, 1007, idle_r, cast_r)
                    imported_counts["galaxy"] += 1

                gal_weapons = [
                    ("sword.json",   "galaxy_sword",   "netherite_sword",   5041),
                    ("hammer.json",  "galaxy_hammer",  "netherite_sword",   5042),
                    ("claws.json",   "galaxy_claws",   "netherite_sword",   5043),
                    ("sickle.json",  "galaxy_sickle",  "netherite_sword",   5044),
                    ("mace.json",    "galaxy_mace",    "netherite_sword",   5045),
                    ("wand.json",    "galaxy_wand",    "netherite_sword",   5046),
                    ("bow.json",     "galaxy_bow",     "bow",               5047),
                    ("pickaxe.json", "galaxy_pickaxe", "netherite_pickaxe", 5051),
                    ("axe.json",     "galaxy_axe",     "netherite_axe",     5052),
                    ("shovel.json",  "galaxy_shovel",  "netherite_shovel",  5053),
                    ("hoe.json",     "galaxy_hoe",     "netherite_hoe",     5054),
                ]
                for jf, slug, mat, cmd in gal_weapons:
                    jm = gal_pref + jf
                    if jm in zf.namelist():
                        import_external_json_model(zf, jm, slug, "galaxy", files)
                        by_mat.setdefault(mat, []).append((cmd, slug))
                        imported_counts["galaxy"] += 1

                for jf, slug, cmd in [("wings.json", "cosmetic_wings_galaxy_nebula", 7009), ("quiver.json", "cosmetic_cape_galaxy_quiver", 7010), ("helmet.json", "cosmetic_head_galaxy_helm", 7115)]:
                    jm = gal_pref + jf
                    if jm in zf.namelist():
                        import_external_json_model(zf, jm, slug, "galaxy", files)
                        cosmetic_entries.append((cmd, slug))
                        imported_counts["galaxy"] += 1

                # V5.3 Galaxy Extras: Astral Dagger (5076) + Galaxy Crate Key (8003) & Chest (8004)
                if (gal_pref + "knife.json") in zf.namelist():
                    import_external_json_model(zf, gal_pref + "knife.json", "galaxy_dagger", "galaxy", files)
                    by_mat.setdefault("netherite_sword", []).append((5076, "galaxy_dagger"))
                    imported_counts["galaxy"] += 1
                if (gal_pref + "key.json") in zf.namelist():
                    import_external_json_model(zf, gal_pref + "key.json", "crate_key_galaxy", "galaxy", files)
                    by_mat.setdefault("tripwire_hook", []).append((8003, "crate_key_galaxy"))
                    imported_counts["v53_crates"] += 1
                if (gal_pref + "chest.json") in zf.namelist():
                    import_external_json_model(zf, gal_pref + "chest.json", "crate_chest_galaxy", "galaxy", files)
                    by_mat.setdefault("chest", []).append((8004, "crate_chest_galaxy"))
                    imported_counts["v53_crates"] += 1

        # ------------------------------------------------------------------
        # 6f. V5.3 FISHING 3D OVERHAUL (13 EC RODS + THE EARTH ROD = 14 NEW/UPGRADED RODS + 4 BAIT LURES)
        # ------------------------------------------------------------------
        def _strip_archangel_cast_line(doc: Dict[str, Any]) -> None:
            # Removes static white vertical line planes & static bobber cube left in archangel_fishing_rod_cast.json
            cleaned = []
            for el in doc.get("elements", []):
                f, t = el["from"], el["to"]
                if f[1] >= 10.5 and t[2] >= 9.5 and ((t[1] - f[1]) >= 15.0 or f[2] >= 9.9):
                    continue
                cleaned.append(el)
            if len(cleaned) >= 20:
                doc["elements"] = cleaned

        def _sync_stellar_idle_scale(doc: Dict[str, Any]) -> None:
            # Syncs missing thirdperson scale [1.287, 1.287, 1.287] from stellar_fishing_rod_cast.json
            disp = doc.setdefault("display", {})
            for hand in ("thirdperson_righthand", "thirdperson_lefthand"):
                if hand in disp and "scale" not in disp[hand]:
                    disp[hand]["scale"] = [1.287, 1.287, 1.287]

        ec_rods = [
            # Upgrade 6 legacy rods (CMD 1001..1006 — keep Galaxy 1007 100% untouched!)
            ("ec_vol3", "ec_fishing_rods_vol3/models/forest",        1001, "rod_forest_steady",     None, None),
            ("ec_vol1", "ec_fishing_rods_vol1/models/valkyrie",      1002, "rod_valkyrie_fortune",  None, None),
            ("ec_vol1", "ec_fishing_rods_vol1/models/auselly",       1003, "rod_auselly_trident",   None, None),
            ("ec_vol2", "ec_fishing_rods_vol2/models/blaze",         1004, "rod_blaze_depths",      None, None),
            ("ec_vol2", "ec_fishing_rods_vol2/models/darkworld",     1005, "rod_darkworld_destiny", None, None),
            ("ec_vol1", "ec_fishing_rods_vol1/models/archangel",     1006, "rod_archangel_heavens", None, _strip_archangel_cast_line),
            # 7 EC Expansion rods (CMD 1008, 1010..1015; 1009 is The Earth rod below!)
            ("ec_vol3", "ec_fishing_rods_vol3/models/terra",         1008, "rod_solterra_sunfire",  None, None),
            ("ec_vol1", "ec_fishing_rods_vol1/models/mystic",        1010, "rod_jade_mystic",       None, None),
            ("ec_vol2", "ec_fishing_rods_vol2/models/emissary",      1011, "rod_emerald_emissary",  None, None),
            ("ec_vol1", "ec_fishing_rods_vol1/models/stellar",       1012, "rod_stellar_nebula",    _sync_stellar_idle_scale, None),
            ("ec_vol3", "ec_fishing_rods_vol3/models/rose",          1013, "rod_crimson_rose",      None, None),
            ("ec_vol3", "ec_fishing_rods_vol3/models/wukong",        1014, "rod_wukong_imperial",   None, None),
            ("ec_vol3", "ec_fishing_rods_vol3/models/dragonic_born", 1015, "rod_dragonic_born",     None, None),
        ]
        for pk, base_prefix, cmd, slug, idle_hook, cast_hook in ec_rods:
            zp = pack_zips.get(pk)
            if not zp:
                continue
            with zipfile.ZipFile(zp) as zf:
                ij = f"{base_prefix}_fishing_rod.json"
                cj = f"{base_prefix}_fishing_rod_cast.json"
                if ij in zf.namelist() and cj in zf.namelist():
                    idle_r = import_external_json_model(zf, ij, slug, "ec_rods", files, post_transform=idle_hook)
                    cast_r = import_external_json_model(zf, cj, f"{slug}_cast", "ec_rods", files, post_transform=cast_hook)
                    merge_fishing_rod_entry(files, cmd, idle_r, cast_r)
                    imported_counts["v53_rods"] += 1

        # 4 Progressive Rarity Lure Icons from fishing_pack.zip (replaces bait_starter..bait_ocean_master CMD 2001..2004)
        fp_zp = pack_zips.get("fishpack")
        if fp_zp:
            bait_lure_map = [
                ("bait_starter",      "common_fishing_bait.png"),
                ("bait_standard",     "rare_fishing_bait.png"),
                ("bait_expert",       "epic_fishing_bait.png"),
                ("bait_ocean_master", "legendary_fishing_bait.png"),
            ]
            with zipfile.ZipFile(fp_zp) as zf:
                fp_names = zf.namelist()
                for model_slug, png_fn in bait_lure_map:
                    hits = [n for n in fp_names if n.endswith("/textures/item/" + png_fn)]
                    if not hits:
                        hits = [n for n in fp_names if n.endswith("/" + png_fn)]
                    if hits:
                        tex_rel = f"item/fishing/lure_{model_slug}"
                        files[f"assets/apexsions/textures/{tex_rel}.png"] = zf.read(hits[0])
                        files[f"assets/apexsions/models/item/{model_slug}.json"] = json.dumps({
                            "parent": "minecraft:item/generated",
                            "textures": {"layer0": f"apexsions:{tex_rel}"},
                        }, indent=2).encode("utf-8")
                        imported_counts["v53_baits"] += 1

        # ------------------------------------------------------------------
        # 6g. V5.3 FULL THE EARTH SET (Nexo 1.21.2+: 15 Weapons/Tools/Shield + Rod 1009 + 2 Cosmetics + 4th Armor + 2 Crates)
        # ------------------------------------------------------------------
        earth_zp = pack_zips.get("earth")
        if earth_zp:
            epref = "Nexo Setup (1.21.2+)/pack/models/the_earth/"
            with zipfile.ZipFile(earth_zp) as zf:
                enames = set(zf.namelist())

                # Fishing Rod (CMD 1009 + cast!)
                if (epref + "fishing_rod.json") in enames and (epref + "fishing_rod_cast.json") in enames:
                    idle_r = import_external_json_model(zf, epref + "fishing_rod.json", "rod_verdant_earth", "the_earth", files)
                    cast_r = import_external_json_model(zf, epref + "fishing_rod_cast.json", "rod_verdant_earth_cast", "the_earth", files)
                    merge_fishing_rod_entry(files, 1009, idle_r, cast_r)
                    imported_counts["v53_rods"] += 1

                # 8 Melee / Staff Weapons (CMD 5061..5068)
                earth_melee = [
                    ("sword.json",        "earth_greatsword", "netherite_sword", 5061),
                    ("rapier_sword.json", "earth_rapier",     "netherite_sword", 5062),
                    ("dagger.json",       "earth_dagger",     "netherite_sword", 5063),
                    ("scythe.json",       "earth_scythe",     "netherite_sword", 5064),
                    ("spear.json",        "earth_spear",      "netherite_sword", 5065),
                    ("trident.json",      "earth_trident",    "netherite_sword", 5066),
                    ("hammer.json",       "earth_hammer",     "netherite_sword", 5067),
                    ("staff.json",        "earth_staff",      "netherite_sword", 5068),
                ]
                for jf, slug, mat, cmd in earth_melee:
                    if (epref + jf) in enames:
                        import_external_json_model(zf, epref + jf, slug, "the_earth", files)
                        by_mat.setdefault(mat, []).append((cmd, slug))
                        imported_counts["v53_earth"] += 1

                # 4 Tools (CMD 5072..5075 — fix Nexo stretched gui.scale [4, 0.7, 0.7] -> [0.7, 0.7, 0.7]!)
                def _fix_earth_tool_gui(doc: Dict[str, Any]) -> None:
                    gui = doc.get("display", {}).get("gui")
                    if isinstance(gui, dict) and isinstance(gui.get("scale"), list) and gui["scale"][0] > 1.5:
                        gui["scale"] = [0.7, 0.7, 0.7]

                earth_tools = [
                    ("pickaxe.json", "earth_pickaxe", "netherite_pickaxe", 5072),
                    ("axe.json",     "earth_axe",     "netherite_axe",     5073),
                    ("shovel.json",  "earth_shovel",  "netherite_shovel",  5074),
                    ("hoe.json",     "earth_hoe",     "netherite_hoe",     5075),
                ]
                for jf, slug, mat, cmd in earth_tools:
                    if (epref + jf) in enames:
                        import_external_json_model(zf, epref + jf, slug, "the_earth", files, post_transform=_fix_earth_tool_gui)
                        by_mat.setdefault(mat, []).append((cmd, slug))
                        imported_counts["v53_earth"] += 1

                # Bow (CMD 5069 — 4-stage pulling 1.21.4+ composite!)
                if all((epref + f) in enames for f in ("bow.json", "bow_0.json", "bow_1.json", "bow_2.json")):
                    r_idle = import_external_json_model(zf, epref + "bow.json", "earth_bow", "the_earth", files)
                    r_p0 = import_external_json_model(zf, epref + "bow_0.json", "earth_bow_0", "the_earth", files)
                    r_p1 = import_external_json_model(zf, epref + "bow_1.json", "earth_bow_1", "the_earth", files)
                    r_p2 = import_external_json_model(zf, epref + "bow_2.json", "earth_bow_2", "the_earth", files)
                    merge_complex_item_entry(
                        files, "bow", 5069,
                        model_obj={
                            "type": "minecraft:condition",
                            "property": "minecraft:using_item",
                            "on_false": {"type": "minecraft:model", "model": r_idle},
                            "on_true": {
                                "type": "minecraft:range_dispatch",
                                "property": "minecraft:use_duration",
                                "scale": 0.05,
                                "fallback": {"type": "minecraft:model", "model": r_p0},
                                "entries": [
                                    {"threshold": 0.65, "model": {"type": "minecraft:model", "model": r_p1}},
                                    {"threshold": 0.9,  "model": {"type": "minecraft:model", "model": r_p2}},
                                ],
                            },
                        },
                        legacy_overrides=[
                            {"predicate": {"custom_model_data": 5069}, "model": r_idle},
                            {"predicate": {"custom_model_data": 5069, "pulling": 1}, "model": r_p0},
                            {"predicate": {"custom_model_data": 5069, "pulling": 1, "pull": 0.65}, "model": r_p1},
                            {"predicate": {"custom_model_data": 5069, "pulling": 1, "pull": 0.9}, "model": r_p2},
                        ],
                    )
                    imported_counts["v53_earth"] += 1

                # Crossbow (CMD 5070 — 5-stage pulling + charged 1.21.4+ composite!)
                if all((epref + f) in enames for f in ("crossbow.json", "crossbow_0.json", "crossbow_1.json", "crossbow_2.json", "crossbow_charged.json")):
                    rc_idle = import_external_json_model(zf, epref + "crossbow.json", "earth_crossbow", "the_earth", files)
                    rc_p0 = import_external_json_model(zf, epref + "crossbow_0.json", "earth_crossbow_0", "the_earth", files)
                    rc_p1 = import_external_json_model(zf, epref + "crossbow_1.json", "earth_crossbow_1", "the_earth", files)
                    rc_p2 = import_external_json_model(zf, epref + "crossbow_2.json", "earth_crossbow_2", "the_earth", files)
                    rc_ch = import_external_json_model(zf, epref + "crossbow_charged.json", "earth_crossbow_charged", "the_earth", files)
                    merge_complex_item_entry(
                        files, "crossbow", 5070,
                        model_obj={
                            "type": "minecraft:select",
                            "property": "minecraft:charge_type",
                            "cases": [
                                {"when": "arrow",  "model": {"type": "minecraft:model", "model": rc_ch}},
                                {"when": "rocket", "model": {"type": "minecraft:model", "model": rc_ch}},
                            ],
                            "fallback": {
                                "type": "minecraft:condition",
                                "property": "minecraft:using_item",
                                "on_false": {"type": "minecraft:model", "model": rc_idle},
                                "on_true": {
                                    "type": "minecraft:range_dispatch",
                                    "property": "minecraft:crossbow/pull",
                                    "fallback": {"type": "minecraft:model", "model": rc_p0},
                                    "entries": [
                                        {"threshold": 0.58, "model": {"type": "minecraft:model", "model": rc_p1}},
                                        {"threshold": 1.0,  "model": {"type": "minecraft:model", "model": rc_p2}},
                                    ],
                                },
                            },
                        },
                        legacy_overrides=[
                            {"predicate": {"custom_model_data": 5070}, "model": rc_idle},
                            {"predicate": {"custom_model_data": 5070, "pulling": 1}, "model": rc_p0},
                            {"predicate": {"custom_model_data": 5070, "pulling": 1, "pull": 0.58}, "model": rc_p1},
                            {"predicate": {"custom_model_data": 5070, "pulling": 1, "pull": 1.0}, "model": rc_p2},
                            {"predicate": {"custom_model_data": 5070, "charged": 1}, "model": rc_ch},
                        ],
                    )
                    imported_counts["v53_earth"] += 1

                # Shield (CMD 5071 — idle + blocking + safe vanilla minecraft:special shield fallback!)
                if (epref + "shield.json") in enames and (epref + "shield_blocking.json") in enames:
                    rs_idle = import_external_json_model(zf, epref + "shield.json", "earth_shield", "the_earth", files)
                    rs_blk = import_external_json_model(zf, epref + "shield_blocking.json", "earth_shield_blocking", "the_earth", files)
                    merge_complex_item_entry(
                        files, "shield", 5071,
                        model_obj={
                            "type": "minecraft:condition",
                            "property": "minecraft:using_item",
                            "on_false": {"type": "minecraft:model", "model": rs_idle},
                            "on_true":  {"type": "minecraft:model", "model": rs_blk},
                        },
                        legacy_overrides=[],
                        fallback_obj={
                            "type": "minecraft:condition",
                            "property": "minecraft:using_item",
                            "on_false": {"type": "minecraft:special", "base": "minecraft:item/shield", "model": {"type": "minecraft:shield"}},
                            "on_true":  {"type": "minecraft:special", "base": "minecraft:item/shield_blocking", "model": {"type": "minecraft:shield"}},
                        },
                    )
                    imported_counts["v53_earth"] += 1

                # The Earth Cosmetics: Wings (7022) + Crown (7116)
                if (epref + "wing.json") in enames:
                    import_external_json_model(zf, epref + "wing.json", "cosmetic_wings_the_earth", "the_earth", files)
                    cosmetic_entries.append((7022, "cosmetic_wings_the_earth"))
                    imported_counts["v53_earth"] += 1
                if (epref + "hat.json") in enames:
                    import_external_json_model(zf, epref + "hat.json", "cosmetic_head_earth_crown", "the_earth", files)
                    cosmetic_entries.append((7116, "cosmetic_head_earth_crown"))
                    imported_counts["v53_earth"] += 1

                # The Earth 4th Native 1.21.4-26.4 Armor Skin (equipment/the_earth.json — 0 OptiFine!)
                ea1 = "Nexo Setup (1.21.2+)/pack/textures/the_earth/armors/the_earth_armor_layer_1.png"
                ea2 = "Nexo Setup (1.21.2+)/pack/textures/the_earth/armors/the_earth_armor_layer_2.png"
                if ea1 in enames and ea2 in enames:
                    l1_b = zf.read(ea1)
                    armor_layer1_map["the_earth"] = l1_b
                    files["assets/apexsions/textures/entity/equipment/humanoid/the_earth.png"] = l1_b
                    files["assets/apexsions/textures/entity/equipment/humanoid_leggings/the_earth.png"] = zf.read(ea2)
                    files["assets/apexsions/textures/entity/equipment/humanoid_baby/the_earth.png"] = l1_b
                    files["assets/apexsions/equipment/the_earth.json"] = json.dumps({
                        "layers": {
                            "humanoid": [{"texture": "apexsions:the_earth"}],
                            "humanoid_leggings": [{"texture": "apexsions:the_earth"}],
                            "humanoid_baby": [{"texture": "apexsions:the_earth"}],
                        }
                    }, indent=2).encode("utf-8")
                    imported_counts["armor_skins"] += 1

                # The Earth Crate Key (8001) & Chest (8002)
                if (epref + "key.json") in enames:
                    import_external_json_model(zf, epref + "key.json", "crate_key_earth", "the_earth", files)
                    by_mat.setdefault("tripwire_hook", []).append((8001, "crate_key_earth"))
                    imported_counts["v53_crates"] += 1
                if (epref + "chest.json") in enames:
                    import_external_json_model(zf, epref + "chest.json", "crate_chest_earth", "the_earth", files)
                    by_mat.setdefault("chest", []).append((8002, "crate_chest_earth"))
                    imported_counts["v53_crates"] += 1

        # ------------------------------------------------------------------
        # 6h. V5.3 JAPANESE LEGENDS CURATED (3 Weapons 5081..5083 + 2 Back 7023..7024 + 3 Heads 7117..7119)
        # ------------------------------------------------------------------
        jp_zp = pack_zips.get("japanese")
        if jp_zp:
            jpref = "ItemsAdder/contents/japanese_legends/resourcepack/assets/japanese_legends/models/"

            def _clean_oni_horns(doc: Dict[str, Any]) -> None:
                # Strips degenerate zero-area faces on thin horn planes (prevents 1px stray edge artifact!)
                for el in doc.get("elements", []):
                    f, t = el["from"], el["to"]
                    if abs(t[0] - f[0]) < 1e-4:
                        for fk in ("north", "south", "up", "down"):
                            el.get("faces", {}).pop(fk, None)

            with zipfile.ZipFile(jp_zp) as zf:
                jnames = set(zf.namelist())
                for jf, slug, cmd in [
                    ("samurai_katana.json",  "samurai_katana",  5081),
                    ("kitsune_shakujo.json", "kitsune_shakujo", 5082),
                    ("oni_bat.json",         "oni_kanabo",      5083),
                ]:
                    if (jpref + jf) in jnames:
                        import_external_json_model(zf, jpref + jf, slug, "japanese_legends", files)
                        by_mat.setdefault("netherite_sword", []).append((cmd, slug))
                        imported_counts["v53_japanese"] += 1

                for jf, slug, cmd, hook in [
                    ("kitsune_tails.json", "cosmetic_wings_kitsune_tails",  7023, None),
                    ("samurai_back.json",  "cosmetic_wings_samurai_banner", 7024, None),
                    ("samurai_hat.json",   "cosmetic_head_samurai_kabuto",  7117, None),
                    ("kitsune_mask.json",  "cosmetic_head_kitsune_mask",    7118, None),
                    ("oni_horns.json",     "cosmetic_head_oni_horns",       7119, _clean_oni_horns),
                ]:
                    if (jpref + jf) in jnames:
                        import_external_json_model(zf, jpref + jf, slug, "japanese_legends", files, post_transform=hook)
                        cosmetic_entries.append((cmd, slug))
                        imported_counts["v53_japanese"] += 1

        # ------------------------------------------------------------------
        # 6i. V5.3 COREPACK-V27 CURATED (Sole A-Tier Weapon: Magma Staff CMD 5084)
        # ------------------------------------------------------------------
        cp_zp = pack_zips.get("corepack")
        if cp_zp:
            cp_magma = "CorePack-v27/MyCorePack/assets/minecraft/models/staff/magma_staff.json"
            with zipfile.ZipFile(cp_zp) as zf:
                if cp_magma in zf.namelist():
                    import_external_json_model(zf, cp_magma, "magma_staff", "corepack", files)
                    by_mat.setdefault("netherite_sword", []).append((5084, "magma_staff"))
                    imported_counts["v53_corepack"] += 1

        # ------------------------------------------------------------------
        # 6j. V5.7 COSMETICS-EXPANSION CURATED (2 Back 7025..7026 + 4 Heads 7120..7123)
        # ------------------------------------------------------------------
        ce_zp = pack_zips.get("cosmetics_expansion")
        if ce_zp:
            ce_pref = "Oraxen Configs/Oraxen/pack/models/cosmetic_expansion_v1/"
            ce_items = [
                (7025, "shadow_dragon_wings.json", "cosmetic_wings_shadow_dragon"),
                (7026, "cyber_jetpack.json",       "cosmetic_wings_cyber_jetpack"),
                (7120, "phantom_king_crown.json",  "cosmetic_head_phantom_king_crown"),
                (7121, "shadow_dragon.json",       "cosmetic_head_shadow_dragon"),
                (7122, "cyber_visor.json",         "cosmetic_head_cyber_visor"),
                (7123, "pirate_hat.json",          "cosmetic_head_pirate_hat"),
            ]
            with zipfile.ZipFile(ce_zp) as zf:
                cenames = set(zf.namelist())
                for cmd, jf, slug in ce_items:
                    jm = ce_pref + jf
                    if jm in cenames:
                        import_external_json_model(zf, jm, slug, "cosmetics_exp", files, max_elements=240, max_frame_w=256)
                        cosmetic_entries.append((cmd, slug))
                        imported_counts["v57_cosmetics_exp"] = imported_counts.get("v57_cosmetics_exp", 0) + 1

    # ------------------------------------------------------------------
    # STEP 7: MERGE LITTLEROOM OATHBREAKER & CROWNSPLITTER 52 OGG SOUNDS
    # ------------------------------------------------------------------
    sounds_added = 0
    if littleroom_dir and littleroom_dir.exists():
        decoder = json.JSONDecoder()
        for ns in ("littleroom_oathbreaker", "littleroom_crownsplitter"):
            for sjson_p in littleroom_dir.rglob(f"{ns}/sounds.json"):
                ns_dir = sjson_p.parent
                raw_txt = sjson_p.read_text(encoding="utf-8-sig", errors="ignore").lstrip()
                parsed_sounds, _ = decoder.raw_decode(raw_txt)
                files[f"assets/{ns}/sounds.json"] = json.dumps(parsed_sounds, indent=2).encode("utf-8")
                for ogg in ns_dir.rglob("*.ogg"):
                    rel = ogg.relative_to(ns_dir).as_posix()
                    files[f"assets/{ns}/{rel}"] = ogg.read_bytes()
                    sounds_added += 1

    # ------------------------------------------------------------------
    # STEP 7B: 17 BESPOKE GUI ICONS (7151..7184) & COSMETIC WORLD-BOUNDS CALIBRATION
    # ------------------------------------------------------------------
    cosmetic_entries.extend(build_bespoke_cosmetic_icons(files, armor_layer1_map))

    for _cmd, c_slug in cosmetic_entries:
        if c_slug.startswith(("cosmetic_head_", "cosmetic_crown_", "cosmetic_wings_", "cosmetic_cape_")):
            mp = f"assets/apexsions/models/item/{c_slug}.json"
            if mp in files:
                files[mp] = normalize_cosmetic_model_bytes(c_slug, files[mp])

    # ------------------------------------------------------------------
    # STEP 8: EMIT DUAL 1.21.4+ items/*.json AND LEGACY models/item/*.json
    # ------------------------------------------------------------------
    if vfx_entries:
        by_mat.setdefault("amethyst_shard", []).extend(vfx_entries)
    if cosmetic_entries:
        by_mat.setdefault("paper", []).extend(cosmetic_entries)

    for mat, entries in by_mat.items():
        parent_leg = "minecraft:item/handheld" if any(k in mat for k in ("sword", "pickaxe", "axe", "shovel", "hoe")) else "minecraft:item/generated"
        fb_obj = None
        if mat == "chest":
            fb_obj = {
                "type": "minecraft:special",
                "base": "minecraft:item/chest",
                "model": {"type": "minecraft:chest", "texture": "minecraft:normal"},
            }
        merge_range_dispatch(files, mat, entries, parent_legacy=parent_leg, fallback_obj=fb_obj)

    # ------------------------------------------------------------------
    # STEP 9: STRICT VALIDATION GATE + DETERMINISTIC ZIP OUTPUT
    # ------------------------------------------------------------------
    val = validate_pack(files)

    out_rp.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out_rp, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zout:
        for rel in sorted(files.keys()):
            zi = zipfile.ZipInfo(rel, date_time=(2026, 12, 15, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_DEFLATED
            zout.writestr(zi, files[rel])

    raw_bytes = out_rp.read_bytes()
    return {
        "out_rp": str(out_rp),
        "size_bytes": len(raw_bytes),
        "size_mb": round(len(raw_bytes) / (1024 * 1024), 2),
        "sha1": hashlib.sha1(raw_bytes).hexdigest(),
        "total_files": len(files),
        "validation": val,
        "vfx_models": len(vfx_entries),
        "cosmetic_models": len(cosmetic_entries),
        "weapon_models": sum(len(v) for k, v in by_mat.items() if k not in ("amethyst_shard", "paper")),
        "littleroom_sounds": sounds_added,
        "imported": imported_counts,
    }


def main():
    p = argparse.ArgumentParser(description="Build Apexsions V5 Master VFX, Weapons, Cosmetics & Boss Audio Resource Pack Layer")
    p.add_argument("--in-rp", required=True, help="Input base Apexsions-RP.zip (after build_resource_pack + build_custom_fish_pack)")
    p.add_argument("--out-rp", required=True, help="Output Master Apexsions-RP.zip")
    p.add_argument("--v5-assets", default="Minecraft/resourcepack-assets/v5", help="Version-controlled extracted V5 pixel-art PNG folder")
    p.add_argument("--raw-v5-dir", default=None, help="Optional folder with raw 1024x1024 generated V5 JPGs to refresh --v5-assets")
    p.add_argument("--packs-dir", default=None, help="Optional folder containing external reference pack ZIPs (BL F4, Celestial, Galaxy)")
    p.add_argument("--effects-zip", default=None, help="Optional path to effects1.zip (Super Pixel Effects Gigapack)")
    p.add_argument("--littleroom-dir", default=None, help="Optional folder containing extracted LittleRoom Oathbreaker & CrownSplitter sounds")
    args = p.parse_args()

    summary = build_master_layer(
        in_rp=Path(args.in_rp),
        out_rp=Path(args.out_rp),
        v5_assets_dir=Path(args.v5_assets),
        raw_v5_dir=Path(args.raw_v5_dir) if args.raw_v5_dir else None,
        packs_dir=Path(args.packs_dir) if args.packs_dir else None,
        effects_zip=Path(args.effects_zip) if args.effects_zip else None,
        littleroom_dir=Path(args.littleroom_dir) if args.littleroom_dir else None,
    )
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
