#!/usr/bin/env python3
"""Build & strictly validate Apexsions Resource Pack V6.4.

Upgrades live V6.3 RP (apexsions-rp-a9f89b73.zip) with:
- Multi-frame 3D animated combat VFX on minecraft:amethyst_shard (CMD 6101..6357)
  sourced from samus2002_WARRIOR_PACK_v1.5 and samus2002_ABYSSION_PACK_v1.3,
  recolored across all 7 WeaponElement palettes with MC 26.3 light_emission: 15.
- 33 unique combat .ogg SFX from Warrior (14), Abyssion (8), and Soul Knight (11)
  under assets/apexsions/sounds/combat/ and registered as apexsions:combat.*.
- 6 Brutal Legends RP fidelity fixes:
  1. Restore full 1,159 elements of bl_ravenous_evo (CMD 5024, no 220-el truncation).
  2. Import missing Zero Wings as cosmetic_wings_zero_brutal (CMD 7027).
  3. Native MC 26.3 light_emission: 15 & shade: false on OptiFine _e emissives.
  4. Calibrate bl_sloth_scepter (CMD 5027) display transforms + emissives.
  5. Restore full 14 elements of cosmetic_head_mystic_eye (CMD 7108) + bold wing scales.
  6. Sculpt 6 original weapons (CMD 5087..5092) & 3 original cosmetics (7028, 7029, 7124)
     — zero password bypass on Maji_cahaya_by_skay(pw).zip.
- Byte-identical preservation of all V6.3 Fisch V3 fish (48/48), 11/11 V5.7 rank badges,
  kingdom_hud sprites, boss_bar/pink_*.png alpha (0,0), overlay_assets_*, and font/default.json.
"""

from __future__ import annotations

import argparse
import colorsys
import hashlib
import io
import json
import math
import os
import re
import uuid
import zipfile
from pathlib import Path
from typing import Dict, List, Optional, Tuple

import numpy as np
from PIL import Image, ImageDraw, ImageFont

SCRATCH = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch"
)
UPLOADED = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\.user_uploaded"
)
DEFAULT_BASE_RP = SCRATCH / "v63_rp_out" / "apexsions-rp-a9f89b73.zip"
DEFAULT_OUT_DIR = SCRATCH / "v64_rp_out"

MAX_CLOUDFLARE_BYTES = 24_500_000
VALID_ANGLES = (-45.0, -22.5, 0.0, 22.5, 45.0)

# Element order & vibrant HSV tint targets (hue in 0..1, sat boost, bright core kept white)
ELEMENTS: List[Tuple[str, float, float]] = [
    ("storm",   0.55, 0.92),  # Electric cyan-blue
    ("solar",   0.09, 0.96),  # Blazing amber-gold
    ("verdant", 0.36, 0.90),  # Emerald jade
    ("void",    0.78, 0.90),  # Deep amethyst-violet
    ("cosmic",  0.71, 0.88),  # Indigo-magenta nebula
    ("crimson", 0.99, 0.95),  # Blood crimson
    ("frost",   0.53, 0.65),  # Glacial ice-cyan
]
ELEMENT_MAP = {k: (h, s) for k, h, s in ELEMENTS}

ELEMENT_RGB = {
    "storm":   ((56, 189, 248),  (224, 242, 254), (14, 116, 144)),
    "solar":   ((249, 115, 22),  (254, 240, 138), (180, 83, 9)),
    "verdant": ((34, 197, 94),   (187, 247, 208), (21, 128, 61)),
    "void":    ((168, 85, 247),  (233, 213, 255), (88, 28, 135)),
    "cosmic":  ((129, 140, 248), (244, 114, 182), (49, 46, 129)),
    "crimson": ((220, 38, 38),   (254, 202, 202), (127, 29, 29)),
    "frost":   ((125, 211, 252), (240, 249, 255), (2, 132, 199)),
}


def find_zip(glob_pat: str) -> Path:
    matches = sorted(UPLOADED.glob(glob_pat))
    if not matches:
        raise FileNotFoundError(f"Source zip not found for pattern: {glob_pat}")
    return matches[0]


def snap_angle(angle: float) -> float:
    return min(VALID_ANGLES, key=lambda a: abs(a - float(angle)))


def clamp_coord(v: float) -> float:
    return round(max(-16.0, min(32.0, float(v))), 4)


def clean_tex_slug(name: str) -> str:
    s = name.lower().replace("-", "_").replace(" ", "_")
    s = re.sub(r"[^a-z0-9_]", "_", s)
    return re.sub(r"_+", "_", s).strip("_")


def png_bytes(img: Image.Image) -> bytes:
    buf = io.BytesIO()
    img.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


def recolor_vfx_png(raw: bytes, target_hue: float, target_sat: float) -> bytes:
    """Luminance-preserving hue shift keeping hot white cores bright and alpha crisp."""
    im = Image.open(io.BytesIO(raw)).convert("RGBA")
    arr = np.array(im, dtype=np.float32)
    r, g, b, a = arr[:, :, 0] / 255.0, arr[:, :, 1] / 255.0, arr[:, :, 2] / 255.0, arr[:, :, 3]
    out = np.zeros_like(arr)
    for y in range(arr.shape[0]):
        for x in range(arr.shape[1]):
            if a[y, x] <= 1.0:
                continue
            _h, s, v = colorsys.rgb_to_hsv(float(r[y, x]), float(g[y, x]), float(b[y, x]))
            # Preserve white-hot inner cores (low sat + high val) while strongly tinting mid/edge bands
            core_keep = max(0.0, min(1.0, (v - 0.86) * 5.0 * (1.0 - s * 1.4)))
            new_s = s * 0.25 + target_sat * 0.75
            new_s = new_s * (1.0 - core_keep * 0.82)
            new_v = min(1.0, v * 1.05 + core_keep * 0.08)
            nr, ng, nb = colorsys.hsv_to_rgb(target_hue, max(0.0, min(1.0, new_s)), new_v)
            out[y, x, 0] = round(nr * 255.0)
            out[y, x, 1] = round(ng * 255.0)
            out[y, x, 2] = round(nb * 255.0)
            out[y, x, 3] = a[y, x]
    return png_bytes(Image.fromarray(out.astype(np.uint8), "RGBA"))


def pick_preferred_entry(z: zipfile.ZipFile, suffix: str) -> str:
    cands = [n for n in z.namelist() if n.endswith(suffix)]
    if not cands:
        raise FileNotFoundError(f"Missing {suffix} in zip {z.filename}")
    # Prefer standalone resourcepack (for players) over legacy ItemsAdder Below 3.3
    for pref in ("resourcepack (for players)/", "ItemsAdder/resource_pack/", "ItemsAdder/contents/"):
        for c in cands:
            if pref in c:
                return c
    return cands[0]


def normalize_model_elements(
    elements: List[dict],
    emissive_all: bool = False,
    emissive_tex_refs: Optional[set] = None,
    shift_xyz: Tuple[float, float, float] = (0.0, 0.0, 0.0),
) -> List[dict]:
    out = []
    sx, sy, sz = shift_xyz
    for el in elements:
        item = dict(el)
        item.pop("color", None)
        fr = [clamp_coord(item["from"][0] + sx), clamp_coord(item["from"][1] + sy), clamp_coord(item["from"][2] + sz)]
        to = [clamp_coord(item["to"][0] + sx), clamp_coord(item["to"][1] + sy), clamp_coord(item["to"][2] + sz)]
        for i in range(3):
            if fr[i] > to[i]:
                fr[i], to[i] = to[i], fr[i]
        item["from"] = fr
        item["to"] = to

        rot = item.get("rotation")
        if rot is not None:
            r = dict(rot)
            r["angle"] = snap_angle(float(r.get("angle", 0.0)))
            if r.get("axis") not in ("x", "y", "z"):
                r["axis"] = "y"
            if "origin" in r and len(r["origin"]) == 3:
                r["origin"] = [
                    round(float(r["origin"][0]) + sx, 4),
                    round(float(r["origin"][1]) + sy, 4),
                    round(float(r["origin"][2]) + sz, 4),
                ]
            if r["angle"] == 0.0:
                item.pop("rotation", None)
            else:
                item["rotation"] = r

        faces = item.get("faces", {})
        is_emissive = emissive_all
        new_faces = {}
        for fn, fd in faces.items():
            fdict = dict(fd)
            tref = fdict.get("texture", "#0")
            if emissive_tex_refs and tref in emissive_tex_refs:
                is_emissive = True
            uv = fdict.get("uv")
            if uv is not None and len(uv) == 4:
                fdict["uv"] = [round(max(0.0, min(16.0, float(u))), 4) for u in uv]
            new_faces[fn] = fdict
        item["faces"] = new_faces
        if is_emissive:
            item["light_emission"] = 15
            item["shade"] = False
        out.append(item)
    return out


def make_display_box(scale: float, rot: List[float] = (0, 0, 0), trans: List[float] = (0, 0, 0)) -> dict:
    return {
        "rotation": list(rot),
        "translation": list(trans),
        "scale": [scale, scale, scale],
    }


def make_cube(
    fr: List[float],
    to: List[float],
    uv_rect: Tuple[float, float, float, float],
    tex_ref: str = "#0",
    rot: Optional[Tuple[str, float, List[float]]] = None,
    emissive: bool = False,
) -> dict:
    u0, v0, u1, v1 = uv_rect
    faces = {
        fn: {"uv": [u0, v0, u1, v1], "texture": tex_ref}
        for fn in ("north", "east", "south", "west", "up", "down")
    }
    el: dict = {"from": [clamp_coord(c) for c in fr], "to": [clamp_coord(c) for c in to], "faces": faces}
    if rot is not None:
        axis, angle, origin = rot
        el["rotation"] = {"axis": axis, "angle": snap_angle(angle), "origin": origin}
    if emissive:
        el["light_emission"] = 15
        el["shade"] = False
    return el


def paint_shaded_atlas_64(
    base_col: Tuple[int, int, int],
    hi_col: Tuple[int, int, int],
    dark_col: Tuple[int, int, int],
    metal_col: Tuple[int, int, int],
    metal_dark: Tuple[int, int, int],
    glow_col: Tuple[int, int, int],
) -> bytes:
    """Create a rich 64x64 4-quadrant pixel-art atlas for sculpted original 3D models.

    UV quadrants (MC 0..16 units):
      Q1 [0,0,8,8]   -> Primary dark metal / armor body with bevels & grain
      Q2 [8,0,16,8]  -> Highlighted elemental blade / wing gradient + specular streaks
      Q3 [0,8,8,16]  -> Pure bright emissive core / rune veins / starlight trim
      Q4 [8,8,16,16] -> Hilt wrap / ornate filigree gold-steel band
    """
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()

    def lerp(c1, c2, t):
        return (
            int(c1[0] + (c2[0] - c1[0]) * t),
            int(c1[1] + (c2[1] - c1[1]) * t),
            int(c1[2] + (c2[2] - c1[2]) * t),
            255,
        )

    # Q1: Dark metallic armor/frame (0..31, 0..31)
    for y in range(32):
        for x in range(32):
            edge = min(x, y, 31 - x, 31 - y)
            stripe = 0.08 if (x + y) % 7 == 0 else (-0.06 if (x * 3 + y * 5) % 11 == 0 else 0.0)
            t = max(0.0, min(1.0, (y / 31.0) * 0.65 + (0.28 if edge < 2 else 0.0) + stripe))
            px[x, y] = lerp(metal_col, metal_dark, t)

    # Q2: Vibrant shaded elemental blade / feather gradient (32..63, 0..31)
    for y in range(32):
        for x in range(32):
            dx = (x - 16) / 16.0
            dy = y / 31.0
            ridge = max(0.0, 1.0 - abs(dx) * 1.4)
            col = lerp(dark_col, base_col, min(1.0, 0.35 + (1.0 - dy) * 0.65))
            if ridge > 0.65 or x in (1, 30):
                col = lerp(col[:3], hi_col, 0.65)
            elif (x - y) % 9 == 0:
                col = lerp(col[:3], hi_col, 0.32)
            px[32 + x, y] = col

    # Q3: Glowing emissive core / rune crystal (0..31, 32..63)
    for y in range(32):
        for x in range(32):
            dist = math.hypot(x - 15.5, y - 15.5) / 22.0
            t = max(0.0, min(1.0, dist))
            col = lerp((255, 255, 255), glow_col, min(1.0, t * 0.85))
            if (x + y) % 8 == 0 or abs(x - y) <= 1:
                col = lerp(col[:3], (255, 255, 255), 0.55)
            px[x, 32 + y] = col

    # Q4: Wrapped hilt / ornate trim bands (32..63, 32..63)
    for y in range(32):
        for x in range(32):
            diag = (x + y) % 6
            if diag < 2:
                px[32 + x, 32 + y] = (*hi_col, 255)
            elif diag == 2:
                px[32 + x, 32 + y] = (*metal_col, 255)
            else:
                px[32 + x, 32 + y] = (*metal_dark, 255)

    return png_bytes(img)


def make_anime_cut_beam_png(core_rgb: Tuple[int, int, int], edge_rgb: Tuple[int, int, int]) -> bytes:
    """Create a razor-sharp anime judgment-cut glow strip (64x16 RGBA)."""
    img = Image.new("RGBA", (64, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        dy = abs(y - 7.5) / 7.5
        for x in range(64):
            dx = abs(x - 31.5) / 31.5
            taper = max(0.0, 1.0 - (dx ** 2.0))
            width_fac = max(0.0, 1.0 - (dy / max(0.06, taper)))
            if width_fac <= 0.0:
                continue
            alpha = int(min(255, (width_fac ** 2.2) * 255))
            white_mix = max(0.0, min(1.0, (width_fac - 0.58) * 2.4))
            r = int(edge_rgb[0] + (core_rgb[0] - edge_rgb[0]) * width_fac)
            g = int(edge_rgb[1] + (core_rgb[1] - edge_rgb[1]) * width_fac)
            b = int(edge_rgb[2] + (core_rgb[2] - edge_rgb[2]) * width_fac)
            r = int(r + (255 - r) * white_mix)
            g = int(g + (255 - g) * white_mix)
            b = int(b + (255 - b) * white_mix)
            px[x, y] = (r, g, b, alpha)
    return png_bytes(img)


def make_plane_cube(
    fr: List[float],
    to: List[float],
    face_axis: str = "z",
    tex_ref: str = "#0",
    rot: Optional[Tuple[str, float, List[float]]] = None,
    emissive: bool = False,
    flip_u: bool = False,
) -> dict:
    """Create a razor-thin textured alpha-cutout plane with crisp full [0..16] UVs."""
    u0, u1 = (16.0, 0.0) if flip_u else (0.0, 16.0)
    if face_axis == "z":
        faces = {
            "north": {"uv": [u1, 0.0, u0, 16.0], "texture": tex_ref},
            "south": {"uv": [u0, 0.0, u1, 16.0], "texture": tex_ref},
        }
    elif face_axis == "y":
        faces = {
            "up":   {"uv": [u0, 0.0, u1, 16.0], "texture": tex_ref},
            "down": {"uv": [u0, 16.0, u1, 0.0], "texture": tex_ref},
        }
    else:
        faces = {
            "east": {"uv": [u0, 0.0, u1, 16.0], "texture": tex_ref},
            "west": {"uv": [u1, 0.0, u0, 16.0], "texture": tex_ref},
        }
    el: dict = {"from": [clamp_coord(c) for c in fr], "to": [clamp_coord(c) for c in to], "faces": faces}
    if rot is not None:
        axis, angle, origin = rot
        el["rotation"] = {"axis": axis, "angle": snap_angle(angle), "origin": origin}
    if emissive:
        el["light_emission"] = 15
        el["shade"] = False
    return el


def paint_feathered_wing_128(
    primary: Tuple[int, int, int],
    secondary: Tuple[int, int, int],
    tip_glow: Tuple[int, int, int],
    outline: Tuple[int, int, int],
    tiers: int = 3,
    style: str = "seraphim",
) -> bytes:
    """Paint one sweeping right-side feathered angel/radiant wing on 128x128 RGBA."""
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    dr = ImageDraw.Draw(img, "RGBA")

    def draw_feather(x0, y0, length, angle_deg, width, col_base, col_tip):
        rad = math.radians(angle_deg)
        dx, dy = math.cos(rad), math.sin(rad)
        nx, ny = -dy, dx
        pts = [
            (x0, y0),
            (x0 + dx * length * 0.45 + nx * width, y0 + dy * length * 0.45 + ny * width),
            (x0 + dx * length, y0 + dy * length),
            (x0 + dx * length * 0.55 - nx * width * 0.72, y0 + dy * length * 0.55 - ny * width * 0.72),
        ]
        dr.polygon(pts, fill=(*col_base, 255), outline=(*outline, 255))
        # Glowing outer half highlight
        mid_x, mid_y = x0 + dx * length * 0.52, y0 + dy * length * 0.52
        tpts = [
            (mid_x + nx * width * 0.55, mid_y + ny * width * 0.55),
            (x0 + dx * length, y0 + dy * length),
            (mid_x - nx * width * 0.4, mid_y - ny * width * 0.4),
        ]
        dr.polygon(tpts, fill=(*col_tip, 255))
        # Crisp shaft line
        dr.line([(x0, y0), (x0 + dx * length * 0.88, y0 + dy * length * 0.88)], fill=(255, 255, 255, 190), width=1)

    if style == "seraphim":
        # Upper arched sweep (big majestic plumes, padded comfortably inside 128x128)
        for i in range(6):
            frac = i / 5.0
            draw_feather(12 + frac * 14, 58 - frac * 10, 82 - frac * 10, -40 + frac * 24, 8.2 - frac * 1.2, primary, tip_glow)
        # Middle broad fan
        for i in range(5):
            frac = i / 4.0
            draw_feather(10 + frac * 10, 64 + frac * 3, 86 - frac * 14, -10 + frac * 32, 8.0 - frac * 1.0, secondary, primary)
        # Lower trailing tier
        if tiers >= 3:
            for i in range(4):
                frac = i / 3.0
                draw_feather(8 + frac * 8, 72 + frac * 6, 62 - frac * 8, 26 + frac * 24, 7.0 - frac * 0.8, primary, tip_glow)
        # Golden shoulder arch crest
        dr.polygon([(6, 68), (18, 38), (38, 26), (52, 32), (26, 54), (14, 78)], fill=(*secondary, 255), outline=(*outline, 255))
        dr.ellipse([6, 52, 24, 70], fill=(*tip_glow, 255), outline=(*outline, 255))
    else:
        # Radiant crystalline solar-cyan light blades fanning from gold core
        for i in range(7):
            frac = i / 6.0
            ang = -52 + frac * 98
            ln = 104 - abs(frac - 0.35) * 42
            c1 = primary if i % 2 == 0 else secondary
            draw_feather(10, 58 + frac * 6, ln, ang, 7.5, c1, tip_glow)
        # Ornate arc frame connecting plume roots
        dr.arc([-24, 22, 68, 114], start=-70, end=58, fill=(*tip_glow, 255), width=5)
        dr.arc([-22, 24, 66, 112], start=-70, end=58, fill=(255, 255, 255, 230), width=2)
        dr.polygon([(2, 54), (18, 42), (26, 58), (14, 72)], fill=(*tip_glow, 255), outline=(*outline, 255))

    return png_bytes(img)


def paint_celestial_halo_128() -> bytes:
    """Paint a delicate ornate golden celestial halo ring with 8-point sun rays (128x128 RGBA)."""
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    dr = ImageDraw.Draw(img, "RGBA")
    cx, cy = 64, 64
    # Outer soft solar glow ring
    dr.ellipse([16, 16, 112, 112], outline=(251, 191, 36, 110), width=9)
    # Crisp ornate double ring
    dr.ellipse([20, 20, 108, 108], outline=(254, 240, 138, 255), width=4)
    dr.ellipse([28, 28, 100, 100], outline=(217, 119, 6, 255), width=2)
    dr.ellipse([32, 32, 96, 96], outline=(255, 255, 255, 245), width=2)
    # 8 delicate cardinal & diagonal starlight spikes
    for i in range(8):
        ang = i * (math.pi / 4.0)
        ln = 62 if i % 2 == 0 else 54
        w = 5 if i % 2 == 0 else 3
        dx, dy = math.cos(ang), math.sin(ang)
        nx, ny = -dy, dx
        pts = [
            (cx + dx * 41 + nx * w, cy + dy * 41 + ny * w),
            (cx + dx * ln, cy + dy * ln),
            (cx + dx * 41 - nx * w, cy + dy * 41 - ny * w),
        ]
        dr.polygon(pts, fill=(254, 249, 195, 255), outline=(217, 119, 6, 255))
    # Tiny inner rune diamonds around ring
    for i in range(12):
        ang = i * (2 * math.pi / 12.0)
        px = cx + math.cos(ang) * 44
        py = cy + math.sin(ang) * 44
        dr.polygon([(px, py - 3), (px + 3, py), (px, py + 3), (px - 3, py)], fill=(255, 255, 255, 255))
    return png_bytes(img)


def paint_weapon_silhouette_64(kind: str) -> bytes:
    """Paint crisp shaded 64x64 pixel-art weapon textures with dark bevels & emissive runes."""
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    dr = ImageDraw.Draw(img, "RGBA")

    if kind == "antares_scythe":
        # Long dark-gold shaft
        dr.rectangle([28, 12, 32, 62], fill=(64, 42, 62, 255), outline=(28, 18, 30, 255))
        dr.line([(30, 14), (30, 60)], fill=(253, 224, 71, 255), width=1)
        # Pommel gem
        dr.polygon([(26, 61), (30, 64), (34, 61), (30, 58)], fill=(251, 113, 133, 255))
        # Sweeping massive crimson-gold crescent scythe blade
        outer = [(28, 12), (42, 4), (56, 8), (62, 22), (56, 36), (48, 22), (38, 16), (26, 18)]
        dr.polygon(outer, fill=(185, 28, 62, 255), outline=(56, 12, 28, 255))
        edge = [(40, 8), (54, 11), (60, 22), (55, 33), (52, 20), (42, 13)]
        dr.polygon(edge, fill=(251, 113, 133, 255))
        dr.line([(42, 8), (54, 11), (59, 22), (55, 33)], fill=(254, 240, 138, 255), width=2)
        # Rear spike + celestial ring behind collar
        dr.polygon([(28, 12), (10, 10), (4, 16), (24, 18)], fill=(71, 56, 82, 255), outline=(28, 18, 30, 255))
        dr.ellipse([18, 2, 42, 26], outline=(253, 224, 71, 235), width=2)
        dr.ellipse([26, 10, 34, 18], fill=(255, 255, 255, 255), outline=(220, 38, 68, 255))

    elif kind == "darkness_blood":
        # Obsidian greatsword with serrated crimson edges & glowing vein
        dr.rectangle([29, 44, 34, 59], fill=(42, 28, 38, 255), outline=(18, 12, 20, 255))
        dr.polygon([(27, 60), (32, 64), (36, 60), (32, 56)], fill=(220, 38, 38, 255))
        # Bat-wing crossguard
        dr.polygon([(12, 40), (22, 44), (42, 44), (52, 40), (46, 48), (32, 49), (18, 48)], fill=(38, 28, 42, 255), outline=(14, 10, 18, 255))
        dr.ellipse([27, 41, 36, 49], fill=(239, 68, 68, 255), outline=(254, 202, 202, 255))
        # Jagged broad blade
        blade = [(32, 2), (39, 12), (43, 10), (40, 20), (45, 24), (40, 31), (42, 42), (22, 42), (24, 31), (19, 24), (24, 20), (21, 10), (25, 12)]
        dr.polygon(blade, fill=(32, 26, 38, 255), outline=(12, 8, 16, 255))
        dr.polygon([(32, 5), (37, 16), (37, 40), (27, 40), (27, 16)], fill=(127, 29, 29, 255))
        dr.line([(32, 6), (32, 40)], fill=(254, 120, 120, 255), width=2)
        dr.line([(32, 8), (32, 36)], fill=(255, 240, 240, 255), width=1)

    elif kind in ("pride_s1", "pride_s2", "pride_s3"):
        stage = int(kind[-1])
        # Hilt & pommel
        dr.rectangle([29, 44, 34, 59], fill=(66, 42, 92, 255), outline=(24, 14, 38, 255))
        dr.ellipse([28, 57, 35, 63], fill=(250, 204, 21, 255), outline=(120, 53, 15, 255))
        # Guard grows grander with stage
        gw = 8 + stage * 5
        dr.polygon([(32 - gw, 42 - stage), (32, 45), (32 + gw, 42 - stage), (32 + gw - 3, 47), (32 - gw + 3, 47)],
                   fill=(234, 179, 8, 255), outline=(113, 63, 18, 255))
        if stage == 3:
            dr.polygon([(12, 35), (20, 41), (18, 46), (8, 42)], fill=(254, 240, 138, 255), outline=(168, 85, 247, 255))
            dr.polygon([(52, 35), (44, 41), (46, 46), (56, 42)], fill=(254, 240, 138, 255), outline=(168, 85, 247, 255))
            dr.ellipse([10, 14, 54, 34], outline=(240, 171, 252, 210), width=2)
        bw = 4 + stage * 2
        dr.polygon([(32, 3), (32 + bw, 15), (32 + bw, 42), (32 - bw, 42), (32 - bw, 15)],
                   fill=(88, 56, 132, 255), outline=(250, 204, 21, 255))
        dr.line([(32, 6), (32, 41)], fill=(240, 171, 252, 255), width=max(1, stage))
        dr.ellipse([28, 40, 36, 48], fill=(216, 180, 254, 255), outline=(254, 249, 195, 255))

    else:  # maji_radiant
        dr.rectangle([29, 44, 34, 59], fill=(241, 245, 249, 255), outline=(148, 163, 184, 255))
        dr.ellipse([28, 57, 35, 63], fill=(251, 191, 36, 255), outline=(180, 83, 9, 255))
        # Sun-winged ivory-gold guard
        dr.polygon([(12, 38), (24, 42), (40, 42), (52, 38), (44, 47), (20, 47)], fill=(251, 191, 36, 255), outline=(180, 83, 9, 255))
        dr.ellipse([24, 36, 40, 50], outline=(254, 240, 138, 255), width=2)
        dr.ellipse([28, 40, 36, 46], fill=(255, 255, 255, 255))
        # Radiant holy blade
        dr.polygon([(32, 2), (38, 14), (38, 42), (26, 42), (26, 14)], fill=(224, 242, 254, 255), outline=(245, 158, 11, 255))
        dr.polygon([(32, 6), (35, 16), (35, 40), (29, 40), (29, 16)], fill=(255, 255, 255, 255))
        dr.line([(32, 4), (32, 40)], fill=(254, 240, 138, 255), width=2)

    return png_bytes(img)


def build_sculpted_weapons_and_cosmetics() -> Tuple[Dict[str, bytes], List[Tuple[int, str]], List[Tuple[int, str]]]:
    """Build 6 textured layered weapons (5087..5092) and 3 feathered/halo cosmetics (7028, 7029, 7124)."""
    new_files: Dict[str, bytes] = {}
    weapon_entries: List[Tuple[int, str]] = []
    cosmetic_entries: List[Tuple[int, str]] = []

    weapon_disp = {
        "thirdperson_righthand": {"rotation": [0, -90, 48], "translation": [0, 3.8, 1.0], "scale": [1.15, 1.15, 1.15]},
        "thirdperson_lefthand":  {"rotation": [0, 90, -48], "translation": [0, 3.8, 1.0], "scale": [1.15, 1.15, 1.15]},
        "firstperson_righthand": {"rotation": [0, -90, 26], "translation": [1.4, 2.2, -1.2], "scale": [0.76, 0.76, 0.76]},
        "firstperson_lefthand":  {"rotation": [0, 90, -26], "translation": [1.4, 2.2, -1.2], "scale": [0.76, 0.76, 0.76]},
        "gui":    {"rotation": [0, 0, -45], "translation": [0, 0, 0], "scale": [0.72, 0.72, 0.72]},
        "ground": {"rotation": [0, 0, -45], "translation": [0, 4.0, 0], "scale": [0.78, 0.78, 0.78]},
        "fixed":  {"rotation": [0, 180, -45], "translation": [0, 0, 0], "scale": [0.95, 0.95, 0.95]},
    }

    def save_layered_weapon(cmd: int, slug: str, kind: str, core_glow: Tuple[int, int, int], span_y: Tuple[float, float] = (-5.0, 29.0)):
        tex_path = f"apexsions:item/v64/{slug}"
        new_files[f"assets/apexsions/textures/item/v64/{slug}.png"] = paint_weapon_silhouette_64(kind)
        glow_path = f"apexsions:item/v64/{slug}_core"
        new_files[f"assets/apexsions/textures/item/v64/{slug}_core.png"] = paint_shaded_atlas_64(
            core_glow, (255, 255, 255), core_glow, (48, 36, 56), (22, 16, 28), core_glow
        )
        y0, y1 = span_y
        # Dual layered crisp silhouette plane + subtle 3D hilt pommel/guard depth + emissive core rib
        elements = [
            make_plane_cube([-5.0, y0, 7.98], [21.0, y1, 8.02], "z", "#0", emissive=False),
            make_plane_cube([-5.2, y0, 8.03], [21.2, y1, 8.07], "z", "#0", emissive=True),
            make_cube([7.1, y0 + 2.0, 7.2], [8.9, y0 + 9.0, 8.8], (0.1, 0.1, 7.9, 7.9), "#1"),
            make_cube([6.5, y0 + 8.6, 6.8], [9.5, y0 + 10.6, 9.2], (0.1, 8.1, 7.9, 15.9), "#1", emissive=True),
        ]
        doc = {
            "textures": {"0": tex_path, "1": glow_path, "particle": tex_path},
            "display": weapon_disp,
            "elements": elements,
        }
        new_files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps(doc, separators=(",", ":")).encode("utf-8")
        weapon_entries.append((cmd, f"apexsions:item/{slug}"))

    save_layered_weapon(5087, "celestial_scythe_antares", "antares_scythe", (251, 113, 133), (-6.0, 29.0))
    save_layered_weapon(5088, "darkness_blood_sword",     "darkness_blood", (239, 68, 68),   (-5.0, 29.0))
    save_layered_weapon(5089, "sin_of_pride_s1",          "pride_s1",       (192, 132, 252), (-4.0, 24.0))
    save_layered_weapon(5090, "sin_of_pride_s2",          "pride_s2",       (216, 180, 254), (-4.5, 27.0))
    save_layered_weapon(5091, "sin_of_pride_s3",          "pride_s3",       (240, 171, 252), (-5.5, 30.5))
    save_layered_weapon(5092, "maji_radiant_blade",       "maji_radiant",   (254, 240, 138), (-4.5, 28.5))

    wing_disp = {
        "head":  {"rotation": [0, 0, 0], "translation": [0, -52.0, 6.2], "scale": [1.55, 1.55, 1.45]},
        "gui":   {"rotation": [10, 160, 0], "translation": [0, -0.5, 0], "scale": [0.44, 0.44, 0.44]},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.68, 0.68, 0.68]},
    }

    # 7028: Seraphim 6-Winged Swept Feathered Wings (2 angled wing planes + central spine gem)
    sera_tex = "apexsions:item/v64/cosmetic_wings_seraphim_brutal"
    new_files["assets/apexsions/textures/item/v64/cosmetic_wings_seraphim_brutal.png"] = paint_feathered_wing_128(
        (251, 191, 36), (248, 250, 252), (254, 249, 195), (146, 64, 14), tiers=3, style="seraphim"
    )
    sera_els = [
        make_plane_cube([8.0, -5.0, 8.0], [29.0, 18.0, 8.0], "z", "#0", rot=("y", -22.5, [8.0, 6.0, 8.0]), emissive=True),
        make_plane_cube([-13.0, -5.0, 8.0], [8.0, 18.0, 8.0], "z", "#0", rot=("y", 22.5, [8.0, 6.0, 8.0]), emissive=True, flip_u=True),
        make_plane_cube([8.0, -2.0, 9.6], [26.0, 15.0, 9.6], "z", "#0", rot=("y", -45.0, [8.0, 6.0, 9.6]), emissive=True),
        make_plane_cube([-10.0, -2.0, 9.6], [8.0, 15.0, 9.6], "z", "#0", rot=("y", 45.0, [8.0, 6.0, 9.6]), emissive=True, flip_u=True),
    ]
    new_files["assets/apexsions/models/item/cosmetic_wings_seraphim_brutal.json"] = json.dumps(
        {"textures": {"0": sera_tex, "particle": sera_tex}, "display": wing_disp, "elements": sera_els}, separators=(",", ":")
    ).encode("utf-8")
    cosmetic_entries.append((7028, "apexsions:item/cosmetic_wings_seraphim_brutal"))

    # 7029: Maji Radiant Crystalline Wings
    maji_w_tex = "apexsions:item/v64/cosmetic_wings_maji_radiant"
    new_files["assets/apexsions/textures/item/v64/cosmetic_wings_maji_radiant.png"] = paint_feathered_wing_128(
        (56, 189, 248), (248, 250, 252), (254, 240, 138), (14, 116, 144), tiers=3, style="radiant"
    )
    maji_w_els = [
        make_plane_cube([8.0, -4.0, 8.0], [28.0, 18.0, 8.0], "z", "#0", rot=("y", -22.5, [8.0, 6.0, 8.0]), emissive=True),
        make_plane_cube([-12.0, -4.0, 8.0], [8.0, 18.0, 8.0], "z", "#0", rot=("y", 22.5, [8.0, 6.0, 8.0]), emissive=True, flip_u=True),
    ]
    new_files["assets/apexsions/models/item/cosmetic_wings_maji_radiant.json"] = json.dumps(
        {"textures": {"0": maji_w_tex, "particle": maji_w_tex}, "display": wing_disp, "elements": maji_w_els}, separators=(",", ":")
    ).encode("utf-8")
    cosmetic_entries.append((7029, "apexsions:item/cosmetic_wings_maji_radiant"))

    # 7124: Maji Radiant Ornate Celestial Halo Ring
    halo_tex = "apexsions:item/v64/cosmetic_head_maji_radiant_halo"
    new_files["assets/apexsions/textures/item/v64/cosmetic_head_maji_radiant_halo.png"] = paint_celestial_halo_128()
    halo_disp = {
        "head":  {"rotation": [0, 0, 0], "translation": [0, 14.5, 0], "scale": [0.95, 0.95, 0.95]},
        "gui":   {"rotation": [28, 20, 0], "translation": [0, -0.5, 0], "scale": [0.76, 0.76, 0.76]},
        "fixed": {"rotation": [90, 0, 0], "translation": [0, 0, 0], "scale": [0.85, 0.85, 0.85]},
    }
    halo_els = [
        make_plane_cube([0.0, 8.0, 0.0], [16.0, 8.0, 16.0], "y", "#0", emissive=True),
        make_plane_cube([1.5, 9.6, 1.5], [14.5, 9.6, 14.5], "y", "#0", rot=("x", 22.5, [8.0, 9.6, 8.0]), emissive=True),
    ]
    new_files["assets/apexsions/models/item/cosmetic_head_maji_radiant_halo.json"] = json.dumps(
        {"textures": {"0": halo_tex, "particle": halo_tex}, "display": halo_disp, "elements": halo_els}, separators=(",", ":")
    ).encode("utf-8")
    cosmetic_entries.append((7124, "apexsions:item/cosmetic_head_maji_radiant_halo"))

    return new_files, weapon_entries, cosmetic_entries


def extract_model_textures_and_build(
    z: zipfile.ZipFile,
    model_path: str,
    target_slug: str,
    el_name: str,
    hue: float,
    sat: float,
    out_files: Dict[str, bytes],
    tex_cache: Dict[Tuple[str, str], str],
    fixed_scale: float = 1.65,
    extra_png_map: Optional[Dict[str, bytes]] = None,
) -> dict:
    """Load a Samus2002 VFX JSON model, recolor its unique textures into el_name palette,
    normalize elements & fixed display transform for ItemDisplay, and emit MC 26.3 JSON."""
    doc = json.loads(z.read(model_path))
    raw_tex = doc.get("textures", {})
    new_tex: Dict[str, str] = {}

    for key, val in raw_tex.items():
        if not isinstance(val, str) or val.startswith("#"):
            continue
        # Resolve texture path inside zip
        t_clean = val.split(":", 1)[1] if ":" in val else val
        t_clean = t_clean.lstrip("./")
        bn = clean_tex_slug(Path(t_clean).stem)
        cache_key = (val, el_name)
        if cache_key in tex_cache:
            new_tex[key] = tex_cache[cache_key]
            continue

        png_data: Optional[bytes] = None
        if extra_png_map and val in extra_png_map:
            png_data = extra_png_map[val]
        else:
            # Find matching .png in zip
            matches = [n for n in z.namelist() if n.endswith(f"textures/{t_clean}.png")]
            if not matches:
                matches = [n for n in z.namelist() if n.endswith(f"/{Path(t_clean).name}.png") and "_e.png" not in n]
            if matches:
                # Prefer non-Below-3.3
                matches.sort(key=lambda s: ("Below version" in s, len(s)))
                png_data = z.read(matches[0])

        if png_data is None:
            raise FileNotFoundError(f"Could not resolve VFX texture '{val}' for {model_path}")

        dest_path = f"assets/apexsions/textures/item/vfx_v64/{el_name}_{bn}.png"
        if dest_path not in out_files:
            out_files[dest_path] = recolor_vfx_png(png_data, hue, sat)
        mc_ref = f"apexsions:item/vfx_v64/{el_name}_{bn}"
        tex_cache[cache_key] = mc_ref
        new_tex[key] = mc_ref

    if "particle" not in new_tex and new_tex:
        new_tex["particle"] = next(iter(new_tex.values()))

    els = normalize_model_elements(doc.get("elements", []), emissive_all=True)
    # Center display.fixed cleanly around [8,8,8]
    out_doc = {
        "textures": new_tex,
        "display": {
            "fixed": make_display_box(fixed_scale),
            "gui": make_display_box(0.55),
        },
        "elements": els,
    }
    model_file = f"assets/apexsions/models/item/vfx_v64/{target_slug}.json"
    out_files[model_file] = json.dumps(out_doc, separators=(",", ":")).encode("utf-8")
    return out_doc


def update_dual_item_dispatch(files: Dict[str, bytes], mat: str, additions: List[Tuple[int, str]]):
    """Merge (cmd, model_id) pairs into BOTH items/<mat>.json and models/item/<mat>.json."""
    item_path = f"assets/minecraft/items/{mat}.json"
    legacy_path = f"assets/minecraft/models/item/{mat}.json"

    add_map = {int(c): f"apexsions:item/{m}" if not m.startswith("apexsions:") else m for c, m in additions}

    # Modern 1.21.4+ / 26.3 range_dispatch
    idoc = json.loads(files[item_path])
    entries = idoc["model"]["entries"]
    by_thr = {int(e["threshold"]): e for e in entries}
    for cmd, mref in add_map.items():
        by_thr[cmd] = {"threshold": cmd, "model": {"type": "minecraft:model", "model": mref}}
    idoc["model"]["entries"] = [by_thr[k] for k in sorted(by_thr)]
    files[item_path] = json.dumps(idoc, separators=(",", ":")).encode("utf-8")

    # Legacy overrides
    if legacy_path in files:
        ldoc = json.loads(files[legacy_path])
        ovs = ldoc.get("overrides", [])
        by_cmd = {int(o["predicate"]["custom_model_data"]): o for o in ovs if "custom_model_data" in o.get("predicate", {})}
        for cmd, mref in add_map.items():
            by_cmd[cmd] = {"predicate": {"custom_model_data": cmd}, "model": mref}
        ldoc["overrides"] = [by_cmd[k] for k in sorted(by_cmd)]
        files[legacy_path] = json.dumps(ldoc, separators=(",", ":")).encode("utf-8")


def render_model_iso(ax, doc: dict, files: Dict[str, bytes], title: str, yaw_deg: float = -40.0, pitch_deg: float = 16.0):
    """Simple crisp matplotlib 3D orthographic box renderer for visual QA spot-checks."""
    from mpl_toolkits.mplot3d.art3d import Poly3DCollection

    yaw = math.radians(yaw_deg)
    pitch = math.radians(pitch_deg)
    cy, sy = math.cos(yaw), math.sin(yaw)
    cp, sp = math.cos(pitch), math.sin(pitch)

    tex_imgs: Dict[str, np.ndarray] = {}
    for k, ref in doc.get("textures", {}).items():
        if not isinstance(ref, str) or ref.startswith("#"):
            continue
        ns, rel = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
        tp = f"assets/{ns}/textures/{rel}.png"
        if tp in files:
            tex_imgs[f"#{k}"] = np.array(Image.open(io.BytesIO(files[tp])).convert("RGBA"))

    polys = []
    colors = []
    all_pts = []
    els = doc.get("elements", [])
    # Cap drawn polygons only for mega 1159-element gluttony preview to keep matplotlib fast
    step = 1 if len(els) <= 300 else max(1, len(els) // 320)
    for el in els[::step]:
        x0, y0, z0 = el["from"]
        x1, y1, z1 = el["to"]
        verts = np.array([
            [x0, y0, z0], [x1, y0, z0], [x1, y1, z0], [x0, y1, z0],
            [x0, y0, z1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1],
        ], dtype=np.float32)
        rot = el.get("rotation")
        if rot and abs(float(rot.get("angle", 0))) > 0.01:
            ang = math.radians(float(rot["angle"]))
            ox, oy, oz = rot.get("origin", [8, 8, 8])
            v = verts - np.array([ox, oy, oz], dtype=np.float32)
            c, s = math.cos(ang), math.sin(ang)
            ax_name = rot["axis"]
            if ax_name == "x":
                M = np.array([[1, 0, 0], [0, c, -s], [0, s, c]], dtype=np.float32)
            elif ax_name == "y":
                M = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]], dtype=np.float32)
            else:
                M = np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]], dtype=np.float32)
            verts = v @ M.T + np.array([ox, oy, oz], dtype=np.float32)
        all_pts.append(verts)
        # Sample face color average
        face_defs = [
            ("north", [0, 1, 2, 3], 0.92),
            ("south", [5, 4, 7, 6], 0.92),
            ("west",  [4, 0, 3, 7], 0.80),
            ("east",  [1, 5, 6, 2], 0.80),
            ("up",    [3, 2, 6, 7], 1.00),
            ("down",  [4, 5, 1, 0], 0.72),
        ]
        faces = el.get("faces", {})
        em = 1.0 if el.get("light_emission", 0) > 0 else 0.9
        for fn, idxs, shade in face_defs:
            fd = faces.get(fn)
            if not fd:
                continue
            tref = fd.get("texture", "#0")
            arr = tex_imgs.get(tref)
            if arr is None:
                continue
            h, w = arr.shape[:2]
            uv = fd.get("uv", [0, 0, 16, 16])
            u0, v0, u1, v1 = [float(x) for x in uv]
            xa, xb = int(max(0, min(w - 1, min(u0, u1) / 16.0 * w))), int(max(1, min(w, max(u0, u1) / 16.0 * w)))
            ya, yb = int(max(0, min(h - 1, min(v0, v1) / 16.0 * h))), int(max(1, min(h, max(v0, v1) / 16.0 * h)))
            patch = arr[ya:max(ya + 1, yb), xa:max(xa + 1, xb)]
            opaque = patch[patch[:, :, 3] > 40]
            if len(opaque) == 0:
                continue
            rgb = opaque[:, :3].mean(axis=0) / 255.0 * min(1.0, shade * em)
            alpha = float(opaque[:, 3].mean() / 255.0)
            # Re-map MC Y-up -> matplotlib Z-up (x, z, y)
            pts = verts[idxs][:, [0, 2, 1]]
            polys.append(pts)
            colors.append((float(rgb[0]), float(rgb[1]), float(rgb[2]), max(0.35, alpha)))

    ax.set_facecolor("#111827")
    if polys:
        coll = Poly3DCollection(polys, facecolors=colors, edgecolors="none", antialiased=False)
        ax.add_collection3d(coll)
    if all_pts:
        cat = np.concatenate(all_pts, axis=0)[:, [0, 2, 1]]
        mid = (cat.min(axis=0) + cat.max(axis=0)) * 0.5
        span = max(8.0, float((cat.max(axis=0) - cat.min(axis=0)).max()) * 0.55)
        ax.set_xlim(mid[0] - span, mid[0] + span)
        ax.set_ylim(mid[1] - span, mid[1] + span)
        ax.set_zlim(mid[2] - span, mid[2] + span)
    ax.view_init(elev=pitch_deg, azim=yaw_deg)
    ax.set_axis_off()
    ax.set_title(title, color="#f8fafc", fontsize=9, fontweight="bold", pad=2)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-rp", type=Path, default=DEFAULT_BASE_RP)
    parser.add_argument("--out-dir", type=Path, default=DEFAULT_OUT_DIR)
    parser.add_argument("--preview-out", type=Path, default=SCRATCH / "v64_vfx_and_models_preview.png")
    args = parser.parse_args()

    if not args.base_rp.exists():
        raise FileNotFoundError(f"Base RP not found: {args.base_rp}")

    print(f"[V6.4] Reading base V6.3 RP: {args.base_rp} ({args.base_rp.stat().st_size:,} B)")
    files: Dict[str, bytes] = {}
    orig_files: Dict[str, bytes] = {}
    with zipfile.ZipFile(args.base_rp) as zb:
        for name in zb.namelist():
            data = zb.read(name)
            files[name] = data
            orig_files[name] = data

    # Source zips
    z_warrior = zipfile.ZipFile(find_zip("*ed28e3ec*.zip"))
    z_abyssion = zipfile.ZipFile(find_zip("*29c575f5*.zip"))
    z_soul = zipfile.ZipFile(find_zip("*6c92f40e*.zip"))
    z_gluttony = zipfile.ZipFile(find_zip("*808366ab*.zip"))
    z_zero = zipfile.ZipFile(find_zip("*06bd9efa*.zip"))
    z_ragnarok = zipfile.ZipFile(find_zip("*a15aa46c*.zip"))

    shard_adds: List[Tuple[int, str]] = []
    sword_adds: List[Tuple[int, str]] = []
    paper_adds: List[Tuple[int, str]] = []
    tex_cache: Dict[Tuple[str, str], str] = {}

    # 1. MULTI-FRAME 3D VFX (CMD 6101..6357)
    print("[V6.4] Importing & recoloring Samus2002 multi-frame 3D VFX...")
    # 6101..6149: 7-frame Slash x 7 elements
    for ei, (el, hue, sat) in enumerate(ELEMENTS):
        base_cmd = 6101 + ei * 7
        use_abyssion = el in ("storm", "void", "cosmic", "frost")
        src_zip = z_abyssion if use_abyssion else z_warrior
        for f in range(1, 8):
            suffix = f"abyssion_water_slash_{f}.json" if use_abyssion else f"warrior_slash_{f}.json"
            mpath = pick_preferred_entry(src_zip, suffix)
            slug = f"slash_{el}_{f}"
            extract_model_textures_and_build(src_zip, mpath, slug, el, hue, sat, files, tex_cache, fixed_scale=1.75)
            shard_adds.append((base_cmd + f - 1, f"vfx_v64/{slug}"))

    # 6151..6185: 5-frame Whirlwind x 7 elements
    for ei, (el, hue, sat) in enumerate(ELEMENTS):
        base_cmd = 6151 + ei * 5
        for f in range(1, 6):
            mpath = pick_preferred_entry(z_warrior, f"whirlwind_{f}.json")
            slug = f"whirlwind_{el}_{f}"
            extract_model_textures_and_build(z_warrior, mpath, slug, el, hue, sat, files, tex_cache, fixed_scale=2.05)
            shard_adds.append((base_cmd + f - 1, f"vfx_v64/{slug}"))

    # 6191..6232: 6-frame Pierce x 7 elements
    for ei, (el, hue, sat) in enumerate(ELEMENTS):
        base_cmd = 6191 + ei * 6
        for f in range(1, 7):
            mpath = pick_preferred_entry(z_warrior, f"warrior_pierce_{f}.json")
            slug = f"pierce_{el}_{f}"
            extract_model_textures_and_build(z_warrior, mpath, slug, el, hue, sat, files, tex_cache, fixed_scale=1.85)
            shard_adds.append((base_cmd + f - 1, f"vfx_v64/{slug}"))

    # 6241..6275: 5-frame Charge x 7 elements
    for ei, (el, hue, sat) in enumerate(ELEMENTS):
        base_cmd = 6241 + ei * 5
        for f in range(1, 6):
            mpath = pick_preferred_entry(z_warrior, f"charge_{f}.json")
            slug = f"charge_{el}_{f}"
            extract_model_textures_and_build(z_warrior, mpath, slug, el, hue, sat, files, tex_cache, fixed_scale=1.9)
            shard_adds.append((base_cmd + f - 1, f"vfx_v64/{slug}"))

    # 6281..6296: 4-frame Judgement Giant Sword (SOLAR, VOID, STORM, CRIMSON)
    for idx, el in enumerate(["solar", "void", "storm", "crimson"]):
        hue, sat = ELEMENT_MAP[el]
        base_cmd = 6281 + idx * 4
        for f in range(1, 5):
            mpath = pick_preferred_entry(z_warrior, f"judgement_sword_{f}.json")
            slug = f"judgement_sword_{el}_{f}"
            extract_model_textures_and_build(z_warrior, mpath, slug, el, hue, sat, files, tex_cache, fixed_scale=2.2)
            shard_adds.append((base_cmd + f - 1, f"vfx_v64/{slug}"))

    # 6301..6304: 4-frame Hexagonal Shield Barrier
    for f in range(1, 5):
        mpath = pick_preferred_entry(z_warrior, f"shield_barrier_{f}.json")
        slug = f"shield_barrier_{f}"
        extract_model_textures_and_build(z_warrior, mpath, slug, "storm", 0.54, 0.85, files, tex_cache, fixed_scale=1.85)
        shard_adds.append((6300 + f, f"vfx_v64/{slug}"))

    # 6311..6325: 3-frame Ground Rune Big (STORM, SOLAR, VOID, CRIMSON, VERDANT)
    for idx, el in enumerate(["storm", "solar", "void", "crimson", "verdant"]):
        hue, sat = ELEMENT_MAP[el]
        base_cmd = 6311 + idx * 3
        for f in range(1, 4):
            mpath = pick_preferred_entry(z_abyssion, f"abyssion_water_rune_big_{f}.json")
            slug = f"ground_rune_{el}_{f}"
            extract_model_textures_and_build(z_abyssion, mpath, slug, el, hue, sat, files, tex_cache, fixed_scale=2.6)
            shard_adds.append((base_cmd + f - 1, f"vfx_v64/{slug}"))

    # 6331..6335: 5-frame Chain Hook
    for f in range(1, 6):
        mpath = pick_preferred_entry(z_warrior, f"chain_hook_{f}.json")
        slug = f"chain_hook_{f}"
        extract_model_textures_and_build(z_warrior, mpath, slug, "crimson", 0.08, 0.35, files, tex_cache, fixed_scale=1.7)
        shard_adds.append((6330 + f, f"vfx_v64/{slug}"))

    # 6341..6343: 3D Tidal Wave (STORM, CRIMSON, VOID)
    wave_png_entry = pick_preferred_entry(z_abyssion, "textures/entity/abyssion_wave.png")
    wave_png_raw = z_abyssion.read(wave_png_entry)
    wave_model_entry = pick_preferred_entry(z_abyssion, "models/abyssion_wave/wave.json")
    for idx, el in enumerate(["storm", "crimson", "void"]):
        hue, sat = ELEMENT_MAP[el]
        slug = f"tidal_wave_{el}"
        extract_model_textures_and_build(
            z_abyssion, wave_model_entry, slug, el, hue, sat, files, tex_cache,
            fixed_scale=2.45,
            extra_png_map={"modelengine:entity/abyssion_wave": wave_png_raw},
        )
        shard_adds.append((6341 + idx, f"vfx_v64/{slug}"))

    # 6351..6357: 7 Elemental Glowing Anime Judgment-Cut Laser Beams
    for ei, (el, _h, _s) in enumerate(ELEMENTS):
        prim, hi, _dk = ELEMENT_RGB[el]
        tex_p = f"assets/apexsions/textures/item/vfx_v64/anime_cut_{el}.png"
        files[tex_p] = make_anime_cut_beam_png(hi, prim)
        mref = f"apexsions:item/vfx_v64/anime_cut_{el}"
        beam_els = [
            make_cube([-16.0, 6.2, 8.0], [32.0, 9.8, 8.0], (0.0, 0.0, 16.0, 16.0), "#0", emissive=True),
            make_cube([-16.0, 8.0, 6.2], [32.0, 8.0, 9.8], (0.0, 0.0, 16.0, 16.0), "#0", emissive=True),
        ]
        mdoc = {
            "textures": {"0": mref, "particle": mref},
            "display": {"fixed": make_display_box(1.95)},
            "elements": beam_els,
        }
        files[f"assets/apexsions/models/item/vfx_v64/anime_cut_{el}.json"] = json.dumps(mdoc, separators=(",", ":")).encode("utf-8")
        shard_adds.append((6351 + ei, f"vfx_v64/anime_cut_{el}"))

    print(f"[V6.4] Added {len(shard_adds)} multi-frame 3D VFX entries (CMD 6101..6357)")

    # 2. 33 COMBAT .OGG SFX -> assets/apexsions/sounds/combat/
    print("[V6.4] Importing 33 combat .ogg SFX...")
    extracted_oggs: set = set()
    for src_zip in (z_warrior, z_abyssion, z_soul):
        seen_in_zip = {}
        for info in src_zip.infolist():
            if info.filename.lower().endswith(".ogg"):
                bn = os.path.basename(info.filename).lower()
                if bn not in seen_in_zip:
                    seen_in_zip[bn] = info.filename
        for bn, fn in sorted(seen_in_zip.items()):
            dest = f"assets/apexsions/sounds/combat/{bn}"
            files[dest] = src_zip.read(fn)
            extracted_oggs.add(bn[:-4])  # stem without .ogg

    sounds_json = json.loads(files["assets/apexsions/sounds.json"])
    combat_defs = {
        "combat.warrior_slash": ["warrior_slash1", "warrior_slash2"],
        "combat.warrior_pierce": ["warrior_pierce"],
        "combat.warrior_charge": ["warrior_charge"],
        "combat.whirlwind": ["whirlwind"],
        "combat.judgement_leap": ["judgement_leap"],
        "combat.judgement_shield": ["judgement_shield_summon"],
        "combat.judgement_smash": ["judgement_smash1", "judgement_smash2"],
        "combat.rampage": ["rampage"],
        "combat.chain": ["chain"],
        "combat.chain_hit": ["chain_hit"],
        "combat.shield_summon": ["shield_summon"],
        "combat.shield_break": ["shield_break"],
        "combat.abyssion_slash": ["abyssion_slash_1", "abyssion_slash_2", "abyssion_slash_3"],
        "combat.abyssion_splash": ["abyssion_splash"],
        "combat.abyssion_splash_big": ["abyssion_splash_big"],
        "combat.abyssion_dash": ["abyssion_water_dash"],
        "combat.abyssion_wave": ["abyssion_wave"],
        "combat.abyssion_ambient": ["abyssion_water_ambient"],
        "combat.soul_swing": ["swing1", "swing2", "swing3", "swing4", "swing5", "swing6"],
        "combat.soul_skill": ["skill"],
        "combat.soul_smash": ["smash1"],
        "combat.soul_stomp": ["stomp"],
        "combat.soul_weaponsmash": ["weaponsmash2"],
        "combat.soul_cloth": ["cloth"],
    }
    for key, stems in combat_defs.items():
        for st in stems:
            if st not in extracted_oggs:
                raise FileNotFoundError(f"Sound stem missing from extracted OGGs: {st}")
        sounds_json[key] = {"sounds": [f"apexsions:combat/{st}" for st in stems]}
    files["assets/apexsions/sounds.json"] = json.dumps(sounds_json, separators=(",", ":")).encode("utf-8")
    print(f"[V6.4] Registered {len(combat_defs)} combat sound events ({len(extracted_oggs)} unique .ogg)")

    # 3. FIX 6 BRUTAL LEGENDS RP FIDELITY DEFECTS
    print("[V6.4] Fixing Brutal Legends RP fidelity defects...")

    # 3a. Restore full 1,159 elements of bl_ravenous_evo (CMD 5024)
    gdoc = json.loads(z_gluttony.read("Sin Of Gluttony Evo/assets/minecraft/optifine/cit/sin_of_gluttony_evo_faithful/gluttony_evo.json"))
    g_tex_map = {
        "1": "apexsions:item/ext/bl_gluttony2/naga_yoku",
        "2": "apexsions:item/ext/bl_gluttony2/jan_ngaku2_anj",
        "3": "apexsions:item/ext/bl_gluttony2/gagang_hd",
        "4": "apexsions:item/ext/bl_gluttony2/animasi1",
        "5": "apexsions:item/ext/bl_gluttony2/animasi2",
        "particle": "apexsions:item/ext/bl_gluttony2/naga_yoku",
    }
    # Verify every target texture actually exists in V6.3 RP
    for tk, tv in g_tex_map.items():
        tp = f"assets/apexsions/textures/{tv.split(':', 1)[1]}.png"
        if tp not in files:
            raise FileNotFoundError(f"Missing texture in base RP for gluttony_evo: {tp}")
    g_els = normalize_model_elements(gdoc["elements"], emissive_tex_refs={"#2", "#4", "#5"})
    assert len(g_els) == 1159, f"Expected 1159 gluttony_evo elements, got {len(g_els)}"
    g_out = {
        "textures": g_tex_map,
        "display": gdoc.get("display", {}),
        "elements": g_els,
    }
    files["assets/apexsions/models/item/bl_ravenous_evo.json"] = json.dumps(g_out, separators=(",", ":")).encode("utf-8")

    # 3b. Import missing Zero Wings -> cosmetic_wings_zero_brutal (CMD 7027)
    zw_doc = json.loads(z_zero.read("assets/minecraft/optifine/cit/wings/model.json"))
    zw_tex = {}
    for k, fn_stem in [("1", "Racing"), ("2", "Manap"), ("3", "texture")]:
        raw = z_zero.read(f"assets/minecraft/optifine/cit/wings/{fn_stem}.png")
        slug = fn_stem.lower()
        files[f"assets/apexsions/textures/item/ext/bl_zero_wings/{slug}.png"] = raw
        zw_tex[k] = f"apexsions:item/ext/bl_zero_wings/{slug}"
    zw_tex["particle"] = zw_tex["3"]
    # Shift X by +4.5 so wing span [-12..19] centers cleanly around player X=8.0 -> [-7.5..23.5]
    zw_els = normalize_model_elements(zw_doc["elements"], emissive_tex_refs={"#1", "#2"}, shift_xyz=(4.5, 0.0, 0.0))
    zw_out = {
        "textures": zw_tex,
        "display": {
            "head": {"rotation": [0, 0, 0], "translation": [0.0, -52.0, 6.2], "scale": [1.55, 1.55, 1.45]},
            "gui":  {"rotation": [12, 160, 0], "translation": [0.0, -0.5, 0.0], "scale": [0.42, 0.42, 0.42]},
            "fixed": {"rotation": [0, 180, 0], "translation": [0.0, 0.0, 0.0], "scale": [0.65, 0.65, 0.65]},
        },
        "elements": zw_els,
    }
    files["assets/apexsions/models/item/cosmetic_wings_zero_brutal.json"] = json.dumps(zw_out, separators=(",", ":")).encode("utf-8")
    paper_adds.append((7027, "cosmetic_wings_zero_brutal"))

    # 3c. Add native MC 26.3 light_emission: 15 & shade: false to existing Brutal Legends models + bolder wing scales
    emissive_patches = [
        ("assets/apexsions/models/item/bl_doombringer_greatsword.json", {"#1", "#3"}, None),
        ("assets/apexsions/models/item/cosmetic_wings_crimson_demon.json", {"#4", "#6"}, {"scale": [1.48, 1.48, 1.35]}),
        ("assets/apexsions/models/item/cosmetic_wings_lucifer_night.json", {"#1", "#2"}, {"scale": [1.62, 1.62, 1.45]}),
        ("assets/apexsions/models/item/cosmetic_cape_sloth_rune.json", {"#3", "#6"}, None),
        ("assets/apexsions/models/item/cosmetic_cape_vel_crimson.json", {"#1", "#2", "#4"}, None),
        ("assets/apexsions/models/item/cosmetic_head_flame_veil.json", {"#2", "#3"}, None),
        ("assets/apexsions/models/item/cosmetic_head_sloth_hat.json", {"#2"}, None),
    ]
    for mpath, em_refs, head_override in emissive_patches:
        d = json.loads(files[mpath])
        d["elements"] = normalize_model_elements(d["elements"], emissive_tex_refs=em_refs)
        if head_override and "display" in d and "head" in d["display"]:
            hd = dict(d["display"]["head"])
            hd.update(head_override)
            d["display"]["head"] = hd
        files[mpath] = json.dumps(d, separators=(",", ":")).encode("utf-8")

    # 3d. Calibrate bl_sloth_scepter (CMD 5027) display blocks + emissive core
    sloth_d = json.loads(files["assets/apexsions/models/item/bl_sloth_scepter.json"])
    sloth_d["elements"] = normalize_model_elements(sloth_d["elements"], emissive_tex_refs={"#5", "#6"})
    sloth_d.setdefault("display", {}).update({
        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [-0.5, 4.0, 1.0], "scale": [0.92, 0.92, 0.92]},
        "thirdperson_lefthand":  {"rotation": [0, 0, 0], "translation": [0.5, 4.0, 1.0], "scale": [0.92, 0.92, 0.92]},
        "firstperson_righthand": {"rotation": [0, -90, 22], "translation": [1.5, 1.6, -1.0], "scale": [0.62, 0.62, 0.62]},
        "gui": {"rotation": [8, -10, 38], "translation": [0.0, -0.5, 0.0], "scale": [0.46, 0.46, 0.46]},
    })
    files["assets/apexsions/models/item/bl_sloth_scepter.json"] = json.dumps(sloth_d, separators=(",", ":")).encode("utf-8")

    # 3e. Restore all 14 elements of cosmetic_head_mystic_eye (CMD 7108) from 1_RagnarokBL eve/model.json
    eve_doc = json.loads(z_ragnarok.read("assets/minecraft/optifine/cit/eve/model.json"))
    eve_tex = {
        "0": "apexsions:item/ext/bl_eve_mask/eve",
        "2": "apexsions:item/ext/bl_eve_mask/telinga",
        "3": "apexsions:item/ext/bl_eve_mask/tanduk",
        "4": "apexsions:item/ext/bl_eve_mask/bawah",
        "particle": "apexsions:item/ext/bl_eve_mask/eve",
    }
    for tk, tv in eve_tex.items():
        tp = f"assets/apexsions/textures/{tv.split(':', 1)[1]}.png"
        if tp not in files:
            raise FileNotFoundError(f"Missing texture in base RP for mystic_eye: {tp}")
    eve_els = normalize_model_elements(eve_doc["elements"])
    assert len(eve_els) == 14, f"Expected 14 eve elements, got {len(eve_els)}"
    eve_out = {
        "textures": eve_tex,
        "display": {
            "head": {"rotation": [0, 0, 0], "translation": [0.0, 3.2, -1.0], "scale": [0.85, 0.85, 0.85]},
            "thirdperson_righthand": {"scale": [0.52, 0.39, 0.65]},
            "gui": {"rotation": [18, 25, 0], "translation": [0.0, -0.8, 0.0], "scale": [0.56, 0.56, 0.56]},
        },
        "elements": eve_els,
    }
    files["assets/apexsions/models/item/cosmetic_head_mystic_eye.json"] = json.dumps(eve_out, separators=(",", ":")).encode("utf-8")

    # 4. SCULPT 6 ORIGINAL WEAPONS (5087..5092) + 3 ORIGINAL COSMETICS (7028, 7029, 7124)
    print("[V6.4] Sculpting 6 original weapons & 3 original cosmetics...")
    sc_files, sc_weapons, sc_cosmetics = build_sculpted_weapons_and_cosmetics()
    files.update(sc_files)
    sword_adds.extend(sc_weapons)
    paper_adds.extend(sc_cosmetics)

    # 5. UPDATE DUAL ITEM DISPATCH
    update_dual_item_dispatch(files, "amethyst_shard", shard_adds)
    update_dual_item_dispatch(files, "netherite_sword", sword_adds)
    update_dual_item_dispatch(files, "paper", paper_adds)

    # 6. STRICT VALIDATION GATES
    print("[V6.4] Running strict RP validation gates...")
    errors = []

    # 6a. Byte-identity assertions on critical V6.3 assets
    preserved_prefixes = (
        "assets/apexsions/textures/font/rank_",
        "assets/apexsions/textures/item/fv3_",
        "assets/minecraft/textures/gui/sprites/boss_bar/pink_",
        "assets/minecraft/font/default.json",
        "overlay_assets_",
    )
    preserved_checked = 0
    for name, orig_bytes in orig_files.items():
        if any(name.startswith(p) for p in preserved_prefixes):
            preserved_checked += 1
            if files.get(name) != orig_bytes:
                errors.append(f"PRESERVED ASSET MUTATED: {name}")
    # Also ensure every existing fish model json is byte-identical
    for name in orig_files:
        if name.startswith("assets/apexsions/models/item/fish_"):
            preserved_checked += 1
            if files.get(name) != orig_files[name]:
                errors.append(f"FISH MODEL MUTATED: {name}")

    # 6b. Validate all newly added/modified model JSONs
    models_to_check = [
        n for n in files
        if (n.startswith("assets/apexsions/models/item/vfx_v64/")
            or n.startswith("assets/apexsions/models/item/cosmetic_wings_zero_brutal")
            or n.startswith("assets/apexsions/models/item/cosmetic_wings_seraphim_brutal")
            or n.startswith("assets/apexsions/models/item/cosmetic_wings_maji_radiant")
            or n.startswith("assets/apexsions/models/item/cosmetic_head_maji_radiant_halo")
            or n in (
                "assets/apexsions/models/item/bl_ravenous_evo.json",
                "assets/apexsions/models/item/bl_sloth_scepter.json",
                "assets/apexsions/models/item/cosmetic_head_mystic_eye.json",
                "assets/apexsions/models/item/celestial_scythe_antares.json",
                "assets/apexsions/models/item/darkness_blood_sword.json",
                "assets/apexsions/models/item/sin_of_pride_s1.json",
                "assets/apexsions/models/item/sin_of_pride_s2.json",
                "assets/apexsions/models/item/sin_of_pride_s3.json",
                "assets/apexsions/models/item/maji_radiant_blade.json",
            ))
    ]
    for mp in models_to_check:
        doc = json.loads(files[mp])
        texs = doc.get("textures", {})
        for tk, tv in texs.items():
            if not isinstance(tv, str) or tv.startswith("#"):
                continue
            ns, rel = tv.split(":", 1) if ":" in tv else ("minecraft", tv)
            tp = f"assets/{ns}/textures/{rel}.png"
            if tp not in files:
                errors.append(f"MISSING TEXTURE {tp} referenced by {mp}")
        for idx, el in enumerate(doc.get("elements", [])):
            for bk in ("from", "to"):
                coords = el.get(bk, [])
                if any(not (-16.0 <= float(c) <= 32.0) for c in coords):
                    errors.append(f"OOB {mp} el[{idx}].{bk}={coords}")
            rot = el.get("rotation")
            if rot and float(rot.get("angle", 0.0)) not in VALID_ANGLES:
                errors.append(f"BAD ANGLE {mp} el[{idx}]={rot}")

    # 6c. Validate sounds.json entries resolve to existing .ogg
    sj_final = json.loads(files["assets/apexsions/sounds.json"])
    for sk, sv in sj_final.items():
        if not sk.startswith("combat."):
            continue
        for sref in sv.get("sounds", []):
            ns, rel = sref.split(":", 1) if ":" in sref else ("minecraft", sref)
            op = f"assets/{ns}/sounds/{rel}.ogg"
            if op not in files:
                errors.append(f"MISSING OGG {op} for {sk}")

    if errors:
        print(f"VALIDATION FAILED ({len(errors)} errors):")
        for e in errors[:20]:
            print("  -", e)
        raise SystemExit(1)

    # 7. WRITE ZIP WITH CONTENT-ADDRESSED SHA-1 FILENAME
    args.out_dir.mkdir(parents=True, exist_ok=True)
    raw_buf = io.BytesIO()
    with zipfile.ZipFile(raw_buf, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zw:
        for name in sorted(files):
            zw.writestr(name, files[name])
    zip_bytes = raw_buf.getvalue()
    sha1 = hashlib.sha1(zip_bytes).hexdigest()
    rp_uuid = str(uuid.uuid5(uuid.NAMESPACE_URL, f"https://pack.apexsions.com/apexsions-rp-{sha1[:8]}.zip"))
    out_zip = args.out_dir / f"apexsions-rp-{sha1[:8]}.zip"
    out_zip.write_bytes(zip_bytes)

    size_ok = len(zip_bytes) < MAX_CLOUDFLARE_BYTES
    print(f"[V6.4] Wrote {out_zip}")
    print(f"       SIZE={len(zip_bytes):,} B ({len(zip_bytes)/1024/1024:.2f} MiB)  CAP_OK={size_ok} (< {MAX_CLOUDFLARE_BYTES:,})")
    print(f"       SHA1={sha1}")
    print(f"       UUID={rp_uuid}")
    print(f"       FILES={len(files)}  MODELS_VALIDATED={len(models_to_check)}  PRESERVED_CHECKED={preserved_checked}  ERRORS=0")

    manifest = {
        "file": out_zip.name,
        "path": str(out_zip),
        "bytes": len(zip_bytes),
        "sha1": sha1,
        "uuid": rp_uuid,
        "files": len(files),
        "shard_vfx_added": len(shard_adds),
        "weapons_added": sword_adds,
        "cosmetics_added": paper_adds,
        "combat_sound_events": len(combat_defs),
        "combat_ogg_count": len(extracted_oggs),
    }
    (args.out_dir / "v64_manifest.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")

    # 8. VISUAL QA PREVIEW SHEET (Pure PIL — zero matplotlib dependency)
    print(f"[V6.4] Rendering visual preview sheet -> {args.preview_out}")
    tex_tiles = [
        ("assets/apexsions/textures/item/v64/cosmetic_wings_seraphim_brutal.png", "Seraphim Wing (7028)"),
        ("assets/apexsions/textures/item/v64/cosmetic_wings_maji_radiant.png", "Maji Wing (7029)"),
        ("assets/apexsions/textures/item/v64/cosmetic_head_maji_radiant_halo.png", "Maji Halo (7124)"),
        ("assets/apexsions/textures/item/v64/celestial_scythe_antares.png", "Antares Scythe (5087)"),
        ("assets/apexsions/textures/item/v64/darkness_blood_sword.png", "Darkness Blood (5088)"),
        ("assets/apexsions/textures/item/v64/sin_of_pride_s1.png", "Pride S1 (5089)"),
        ("assets/apexsions/textures/item/v64/sin_of_pride_s2.png", "Pride S2 (5090)"),
        ("assets/apexsions/textures/item/v64/sin_of_pride_s3.png", "Pride S3 (5091)"),
        ("assets/apexsions/textures/item/v64/maji_radiant_blade.png", "Maji Blade (5092)"),
        ("assets/apexsions/textures/item/vfx_v64/crimson_warrior_slash2.png", "Slash Crimson f2"),
        ("assets/apexsions/textures/item/vfx_v64/storm_water_slash_3.png", "Slash Storm f3"),
        ("assets/apexsions/textures/item/vfx_v64/solar_whirlwind3.png", "Whirlwind Solar f3"),
    ]
    sheet = Image.new("RGBA", (6 * 190, 2 * 210 + 44), (11, 17, 32, 255))
    dr = ImageDraw.Draw(sheet)
    try:
        hfont = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 19)
        lfont = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 13)
    except Exception:
        hfont = lfont = ImageFont.load_default()
    dr.text((14, 10), f"Apexsions V6.4 RP Final Assets  |  {out_zip.name}  ({len(zip_bytes)/1024/1024:.2f} MiB)", fill=(245, 197, 66, 255), font=hfont)
    for i, (tp, label) in enumerate(tex_tiles):
        im = Image.open(io.BytesIO(files[tp])).convert("RGBA").resize((160, 160), Image.NEAREST)
        cx, cy = (i % 6) * 190 + 15, 44 + (i // 6) * 210 + 30
        dr.rectangle([cx - 3, cy - 3, cx + 163, cy + 163], fill=(24, 34, 52, 255), outline=(55, 65, 81, 255))
        sheet.alpha_composite(im, (cx, cy))
        dr.text((cx, cy - 22), label, fill=(248, 250, 252, 255), font=lfont)
    args.preview_out.parent.mkdir(parents=True, exist_ok=True)
    sheet.convert("RGB").save(args.preview_out, optimize=True)
    print(f"[V6.4] Preview saved: {args.preview_out}")

    if not size_ok:
        raise RuntimeError(f"RP zip exceeds Cloudflare cap: {len(zip_bytes)} >= {MAX_CLOUDFLARE_BYTES}")


if __name__ == "__main__":
    main()
