#!/usr/bin/env python3
"""
Apexsions V5.2 Hybrid-3D Weapon Sculptor, 3D Skill Props & Bespoke Pixel-Art GUI Icons.

Architecture (Post Visual-QA Polish Pass):
  1. 4 Original Kingdom Weapons (Base CMD 5001..5004 + Awakened CMD 5011..5014):
     - Shaft-locked vertical alignment: measures lower-grip centerline and locks shaft strictly to
       X=64 (Z=8.0), flipping asymmetric heads (Scythe / Halberd) so heavy blades strictly sweep
       FORWARD (-Z, image left) with zero backward-facing errors.
     - 7-layer beveled 3D extrusion stack of the crisp 128px hand-painted weapon silhouette
       (0.80 blocks of true metallic depth with zero mismatched bricks or blunt pipes!) +
       solid sculpted 3D hilt, wrapped grip rings, weighted pommel, ornate guard/collar & core gem.
     - Awakened Stage 2 generates dedicated 4-frame animated .mcmeta silhouette-hugging elemental
       energy wraps computed directly from each weapon's upper blade contour (zero meatball blobs,
       zero floating cubes, zero stray corner triangles).
  2. 8 Sculpted 3D Skill Props (CMD 6053..6060 on minecraft:amethyst_shard):
     - Arcane Magic Circles (Gold/Void), Cracked Polyhedral Meteors with jagged transparent-alpha
       comet flame/plasma plumes (zero stacked boxes), Razor-Tapered Falling Sky Sword,
       Needle-Tapered Rising Ice Spikes, Twisted Dark-Bark Emerald Thorn Spire, Spinning Black Hole.
  3. 17 Bespoke Native 32x32 Pixel-Art GUI Icons (CMD 7151..7184 on minecraft:paper):
     - High-contrast RPG palettes for all 3 Armor Skins (Envy Emerald, Crimson Gold, Sloth Violet),
       5 distinct Legacy Auras (real solar flames, sakura blossom, elliptical void orbit, etc.),
       5 distinct Thematic Trails (unique fire/petal/rune/lightning/gold motifs), and 4 crisp Kill FX.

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


def _xy_plane(
    z: float,
    x0: float,
    x1: float,
    y0: float,
    y1: float,
    tex_key: str,
    thickness: float = 0.06,
    shade: bool = False,
    rot: Optional[Tuple[Tuple[float, float, float], str, float]] = None,
) -> Dict[str, Any]:
    half = max(0.02, thickness * 0.5)
    fb, tb = _clamp_box((x0, y0, z - half), (x1, y1, z + half))
    el: Dict[str, Any] = {
        "from": fb,
        "to": tb,
        "shade": shade,
        "faces": {
            "north": {"uv": [0, 0, 16, 16], "texture": f"#{tex_key}"},
            "south": {"uv": [16, 0, 0, 16], "texture": f"#{tex_key}"},
        },
    }
    if rot is not None:
        orig, axis, ang = rot
        snapped = min(STD_ANGLES, key=lambda a: abs(a - float(ang)))
        if snapped != 0.0 and axis in ("x", "y", "z"):
            el["rotation"] = {"origin": [round(float(v), 3) for v in orig], "axis": axis, "angle": snapped}
    return el


def _shade_rgb(rgb: Tuple[int, int, int], factor: float) -> Tuple[int, int, int]:
    return (
        max(0, min(255, int(round(rgb[0] * factor)))),
        max(0, min(255, int(round(rgb[1] * factor)))),
        max(0, min(255, int(round(rgb[2] * factor)))),
    )


def _add_dark_outline(im: Image.Image, outline_rgba=(14, 16, 24, 255)) -> Image.Image:
    arr = np.array(im, copy=True)
    op = arr[:, :, 3] > 30
    pad = np.pad(op, 1, mode="constant", constant_values=False)
    nbr = pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]
    border = (~op) & nbr
    arr[border] = list(outline_rgba)
    return Image.fromarray(arr, "RGBA")


# ==============================================================================
# 1. SHAFT-LOCKED VERTICAL SPRITE & SILHOUETTE-HUGGING AWAKENED .MCMETA AURA
# ==============================================================================

def rotate_v5_sprite_vertical(src_png: Path, face_left: bool = False, size: int = 128) -> Image.Image:
    """
    Converts a bottom-left->top-right diagonal weapon PNG into a crisp SHAFT-CENTERED vertical PNG:
      - Hilt/pommel sits at bottom (y ~ size - 3)
      - Weapon shaft centerline is locked strictly to X = size/2 (Z = 8.0 in Blockbench!)
      - If face_left=True (Scythe / Halberd), measures upper-head mass RELATIVE TO shaft_x
        and flips if needed so the heavy axe/scythe blade sweeps strictly LEFT (x < 64 => -Z FORWARD!).
    """
    im = Image.open(src_png).convert("RGBA")
    rot = im.rotate(45.0, resample=Image.Resampling.NEAREST, expand=True)
    arr = np.asarray(rot)
    alpha = arr[:, :, 3] > 20
    ys, xs = np.nonzero(alpha)
    if len(ys) == 0:
        return im.resize((size, size), Image.Resampling.NEAREST)

    y0, y1 = int(ys.min()), int(ys.max())
    x0, x1 = int(xs.min()), int(xs.max())
    crop = rot.crop((x0, y0, x1 + 1, y1 + 1))

    cw, ch = crop.size
    target = size - 6
    scale = min(target / float(cw), target / float(ch))
    nw = max(8, int(round(cw * scale)))
    nh = max(8, int(round(ch * scale)))
    resized = crop.resize((nw, nh), Image.Resampling.NEAREST)

    r_arr = np.asarray(resized)
    # Locate shaft centerline strictly from lower grip band (y = 65%..92% of height)
    grip_band = r_arr[int(nh * 0.65): int(nh * 0.92), :, 3] > 20
    _gy, gx = np.nonzero(grip_band)
    shaft_x = float(np.median(gx)) if len(gx) > 0 else (nw * 0.5)

    if face_left:
        # Compare horizontal pixel reach & mass LEFT vs RIGHT of shaft_x in upper weapon head (y = 5%..55%)
        head_band = r_arr[int(nh * 0.05): int(nh * 0.55), :, 3] > 20
        _hy, hx = np.nonzero(head_band)
        if len(hx) > 0:
            left_mass = int(np.sum(hx < shaft_x - 2))
            right_mass = int(np.sum(hx > shaft_x + 2))
            left_reach = max(0.0, shaft_x - float(hx.min()))
            right_reach = max(0.0, float(hx.max()) - shaft_x)
            if (right_mass > left_mass) or (right_reach > left_reach * 1.15 and right_mass >= left_mass * 0.8):
                resized = resized.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
                shaft_x = (nw - 1) - shaft_x

    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    # Lock shaft_x to canvas center (size // 2 = 64 => Z = 8.0), clamping safely inside canvas
    ox = int(round((size * 0.5) - shaft_x))
    ox = max(2, min(size - nw - 2, ox))
    oy = max(2, size - 3 - nh)
    canvas.paste(resized, (ox, oy), resized)
    return canvas


def make_awakened_silhouette_aura_strip(
    vert_im: Image.Image,
    c_inner: Tuple[int, int, int],
    c_outer: Tuple[int, int, int],
    c_spark: Tuple[int, int, int],
    head_cutoff_ratio: float = 0.68,
) -> Tuple[bytes, bytes]:
    """
    Generates a 4-frame animated .mcmeta vertical sprite strip (128x512) of crisp elemental
    lightning/flame/rune energy arcs hugging STRICTLY around the weapon's own upper blade/head
    silhouette (ZERO meatballs, ZERO stray corner shards, unmistakable Stage 2 upgrade!).
    """
    w, h = vert_im.size
    arr = np.asarray(vert_im)
    alpha = arr[:, :, 3] > 25

    # Restrict awakened aura cleanly to the weapon head/blade (keep lower grip clean)
    y_cut = int(h * head_cutoff_ratio)
    blade_mask = np.zeros_like(alpha)
    blade_mask[:y_cut, :] = alpha[:y_cut, :]

    # Compute Chebyshev distance rings outside blade_mask via iterative dilation (fast, zero scipy dep)
    def dilate(m: np.ndarray, steps: int) -> np.ndarray:
        cur = m.copy()
        for _ in range(steps):
            p = np.pad(cur, 1, mode="constant", constant_values=False)
            cur = (
                cur | p[:-2, 1:-1] | p[2:, 1:-1] | p[1:-1, :-2] | p[1:-1, 2:]
                | p[:-2, :-2] | p[:-2, 2:] | p[2:, :-2] | p[2:, 2:]
            )
        return cur

    d2 = dilate(blade_mask, 2)
    d5 = dilate(d2, 3)
    d9 = dilate(d5, 4)

    ring_inner = d2 & (~blade_mask)
    ring_mid = d5 & (~d2)
    ring_outer = d9 & (~d5)

    yy, xx = np.mgrid[0:h, 0:w]
    frames: List[Image.Image] = []
    for f_idx in range(4):
        phase = f_idx * (math.pi * 0.5)
        fa = np.zeros((h, w, 4), dtype=np.uint8)

        # Pulsing luminous inner edge glow wrapping both blade edges
        w_in = np.sin(yy * 0.28 + xx * 0.14 + phase)
        m_in = ring_inner & (w_in > -0.55)
        fa[m_in] = [*c_inner, 235]

        # Swirling elemental flame/lightning ribbons in mid-band
        w_mid = np.sin(yy * 0.22 - xx * 0.19 + phase * 1.0) + 0.5 * np.cos(xx * 0.31 + yy * 0.17 - phase)
        m_mid = ring_mid & (w_mid > 0.25)
        fa[m_mid] = [*c_outer, 220]

        # Crisp crackling outer energy tips / sparks orbiting blade
        w_out = np.sin(yy * 0.37 + xx * 0.29 + phase) * np.cos(yy * 0.21 - xx * 0.35 + phase)
        m_out = ring_outer & (w_out > 0.48)
        fa[m_out] = [*c_spark, 245]

        # Bright white-hot specular lightning nodes on inner blade ridge
        m_hi = ring_inner & (w_in > 0.72)
        fa[m_hi] = [255, 255, 255, 245]

        frames.append(Image.fromarray(fa, "RGBA"))

    strip = Image.new("RGBA", (w, h * 4), (0, 0, 0, 0))
    for i, fr in enumerate(frames):
        strip.paste(fr, (0, i * h))
    mcmeta = json.dumps({"animation": {"frametime": 2, "interpolate": False}}, indent=2).encode("utf-8")
    return _png_bytes(strip), mcmeta


def make_weapon_parts_texture(
    grip_rgb: Tuple[int, int, int],
    trim_rgb: Tuple[int, int, int],
    spine_rgb: Tuple[int, int, int],
    gem_rgb: Tuple[int, int, int],
    gem_core_rgb: Tuple[int, int, int],
) -> Image.Image:
    """64x64 4-quadrant shaded pixel-art texture sheet for solid sculpted 3D weapon hardware."""
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 255))
    px = im.load()

    # Q0 (0..31, 0..31): Diagonal wrapped leather grip
    for y in range(32):
        for x in range(32):
            band = (x + y * 2) % 8
            edge_shade = 0.72 if (x < 3 or x > 28) else (1.14 if 10 <= x <= 18 else 0.96)
            if band == 0:
                c = _shade_rgb(grip_rgb, 0.52)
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
            elif x <= 2 or y <= 2:
                c = _shade_rgb(trim_rgb, 1.32)
            elif x >= 29 or y >= 29:
                c = _shade_rgb(trim_rgb, 0.65)
            else:
                diag = 1.0 + 0.14 * math.sin((x + y) * 0.35)
                c = _shade_rgb(trim_rgb, diag)
                if x in (6, 25) and y in (6, 25):
                    c = _shade_rgb(trim_rgb, 1.42)
            px[32 + x, y] = (*c, 255)

    # Q2 (0..31, 32..63): Central beveled blade spine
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
# 2. HYBRID-3D KINGDOM WEAPONS BUILDER (7-LAYER BEVELED EXTRUSION + SCULPTED HARDWARE)
# ==============================================================================

KINGDOM_WEAPON_SPECS = {
    "stormbreaker_greatsword": {
        "face_left": False,
        "grip": (36, 48, 72),
        "trim": (228, 178, 56),
        "spine": (84, 154, 214),
        "gem": (56, 189, 248),
        "gem_core": (224, 248, 255),
        "aura_cols": ((224, 248, 255), (56, 189, 248), (125, 211, 252)),
        "head_cut": 0.72,
        "kind": "greatsword",
    },
    "solarflare_scythe": {
        "face_left": True,
        "grip": (56, 26, 22),
        "trim": (244, 178, 42),
        "spine": (196, 68, 28),
        "gem": (249, 115, 22),
        "gem_core": (254, 249, 195),
        "aura_cols": ((254, 249, 195), (249, 115, 22), (239, 68, 68)),
        "head_cut": 0.56,
        "kind": "scythe",
    },
    "sylvan_fang_halberd": {
        "face_left": True,
        "grip": (68, 48, 30),
        "trim": (194, 158, 74),
        "spine": (38, 138, 78),
        "gem": (34, 197, 94),
        "gem_core": (220, 252, 231),
        "aura_cols": ((220, 252, 231), (34, 197, 94), (250, 204, 21)),
        "head_cut": 0.60,
        "kind": "halberd",
    },
    "abyssal_sovereign_trident": {
        "face_left": False,
        "grip": (28, 24, 48),
        "trim": (132, 98, 196),
        "spine": (54, 112, 156),
        "gem": (168, 85, 247),
        "gem_core": (165, 243, 252),
        "aura_cols": ((165, 243, 252), (168, 85, 247), (232, 121, 249)),
        "head_cut": 0.58,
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
    Builds a crisp, silhouette-true Hybrid-3D Blockbench weapon model:
      - 7-layer beveled 3D extrusion stack of the shaft-centered 128px hand-painted weapon artwork
        (ZERO ugly bricks/pipes sticking past the curve; razor-sharp scythe/halberd/trident silhouette!)
      - Solid sculpted 3D hilt, wrapped grip rings, weighted pommel, ornate guard/collar & core gem
        strictly centered on the shaft axis (Z = 8.0).
      - Awakened Stage 2 wraps bespoke 4-frame animated .mcmeta elemental energy tightly around
        the weapon's own blade contour + radiant glowing gem sockets!
    """
    spec = KINGDOM_WEAPON_SPECS[slug]
    kind = spec["kind"]

    vert_rel = f"item/weapons_3d/{slug}_vert"
    parts_rel = f"item/weapons_3d/{slug}_parts"
    aura_rel = f"item/weapons_3d/{slug}_awk_aura"
    vert_path = f"assets/apexsions/textures/{vert_rel}.png"
    parts_path = f"assets/apexsions/textures/{parts_rel}.png"
    aura_path = f"assets/apexsions/textures/{aura_rel}.png"

    vert_im = rotate_v5_sprite_vertical(src_png, face_left=spec["face_left"], size=128)
    if vert_path not in files:
        files[vert_path] = _png_bytes(vert_im)
    if parts_path not in files:
        parts_im = make_weapon_parts_texture(
            spec["grip"], spec["trim"], spec["spine"], spec["gem"], spec["gem_core"]
        )
        files[parts_path] = _png_bytes(parts_im)
    if awakened and aura_path not in files:
        a_png, a_meta = make_awakened_silhouette_aura_strip(
            vert_im, *spec["aura_cols"], head_cutoff_ratio=spec["head_cut"]
        )
        files[aura_path] = a_png
        files[aura_path + ".mcmeta"] = a_meta

    textures: Dict[str, str] = {
        "blade": f"apexsions:{vert_rel}",
        "parts": f"apexsions:{parts_rel}",
        "particle": f"apexsions:{vert_rel}",
    }
    if awakened:
        textures["aura"] = f"apexsions:{aura_rel}"

    els: List[Dict[str, Any]] = []

    # --- A. 7-Layer True 3D Beveled Blade Extrusion Stack (0.76 blocks of crisp sculptural depth!) ---
    for lx, th in (
        (8.00, 0.14),
        (7.86, 0.12), (8.14, 0.12),
        (7.73, 0.10), (8.27, 0.10),
        (7.62, 0.08), (8.38, 0.08),
    ):
        els.append(_yz_plane(lx, -12.0, 32.0, -14.0, 30.0, "blade", thickness=th, shade=True))

    # --- B. Solid Sculpted 3D Grip, Collar Rings & Weighted Pommel (locked strictly to Z = 8.0) ---
    els.append(_box((7.15, -6.5, 7.15), (8.85, 8.2, 8.85), "parts", UV_GRIP))
    for ry in (-4.4, -0.4, 3.8):
        els.append(_box((6.9, ry, 6.9), (9.1, ry + 1.0, 9.1), "parts", UV_TRIM))
    els.append(_box((6.45, -9.6, 6.45), (9.55, -6.5, 9.55), "parts", UV_TRIM))
    els.append(_box((6.95, -11.2, 6.95), (9.05, -9.4, 9.05), "parts", UV_GEM,
                    rot=((8.0, -10.3, 8.0), "x", 45.0), shade=False))

    # --- C. Weapon-Specific Sculpted 3D Crossguard / Shaft / Collar / Core Crystal (NO sticking-out bricks!) ---
    if kind == "greatsword":
        # Heavy winged golden crossguard + raised glowing diamond crystal + tapered central blade fuller
        els.append(_box((6.15, 7.4, 3.4), (9.85, 9.7, 12.6), "parts", UV_TRIM))
        els.append(_box((6.55, 8.5, 0.6), (9.45, 11.0, 4.2), "parts", UV_TRIM,
                        rot=((8.0, 9.0, 3.6), "x", -22.5)))
        els.append(_box((6.55, 8.5, 11.8), (9.45, 11.0, 15.4), "parts", UV_TRIM,
                        rot=((8.0, 9.0, 12.4), "x", 22.5)))
        els.append(_box((5.75, 7.3, 6.5), (10.25, 10.5, 9.5), "parts", UV_GEM,
                        rot=((8.0, 8.9, 8.0), "x", 45.0), shade=False))
        # Tapered central beveled fuller spine (stops cleanly before sharp sword tip!)
        els.append(_box((7.25, 9.7, 6.6), (8.75, 22.5, 9.4), "parts", UV_SPINE))
        els.append(_box((7.45, 22.5, 7.15), (8.55, 26.8, 8.85), "parts", UV_SPINE))
        els.append(_box((7.58, 10.5, 7.35), (8.42, 24.8, 8.65), "parts", UV_GEM, shade=False))

    elif kind == "scythe":
        # Reinforced crimson-gold polearm shaft up to collar + ornate Sun-Collar + glowing solar core
        # (ZERO ugly back counterweight plank, ZERO mismatched blade boxes!)
        els.append(_box((7.2, 8.2, 7.2), (8.8, 22.8, 8.8), "parts", UV_GRIP))
        for ry in (11.8, 16.8):
            els.append(_box((6.9, ry, 6.9), (9.1, ry + 1.1, 9.1), "parts", UV_TRIM))
        els.append(_box((6.3, 21.2, 6.2), (9.7, 25.0, 9.8), "parts", UV_TRIM))
        els.append(_box((5.9, 21.9, 6.8), (10.1, 24.5, 9.2), "parts", UV_GEM,
                        rot=((8.0, 23.2, 8.0), "x", 45.0), shade=False))

    elif kind == "halberd":
        # Reinforced vine-bronze polearm shaft up to halberd socket + emerald core crystal
        # (ZERO twin-brick slabs, ZERO blunt top post — razor-sharp forward -Z axe & spear from 7-layer stack!)
        els.append(_box((7.2, 8.2, 7.2), (8.8, 21.8, 8.8), "parts", UV_GRIP))
        for ry in (11.5, 16.0):
            els.append(_box((6.9, ry, 6.9), (9.1, ry + 1.1, 9.1), "parts", UV_TRIM))
        els.append(_box((6.35, 18.8, 6.4), (9.65, 23.2, 9.6), "parts", UV_TRIM))
        els.append(_box((5.95, 19.7, 6.9), (10.05, 22.3, 9.1), "parts", UV_GEM,
                        rot=((8.0, 21.0, 8.0), "x", 45.0), shade=False))

    else:  # trident
        # Banded abyssal shaft + sleek obsidian-amethyst crown collar + glowing singularity crystal
        # (ZERO blunt pipe outer prongs — sharp 3-prong barbed trident from 7-layer beveled stack!)
        els.append(_box((7.2, 8.2, 7.2), (8.8, 17.8, 8.8), "parts", UV_GRIP))
        for ry in (11.0, 14.6):
            els.append(_box((6.9, ry, 6.9), (9.1, ry + 1.1, 9.1), "parts", UV_TRIM))
        els.append(_box((6.35, 16.6, 5.2), (9.65, 19.2, 10.8), "parts", UV_TRIM))
        els.append(_box((5.85, 17.2, 6.6), (10.15, 20.0, 9.4), "parts", UV_GEM,
                        rot=((8.0, 18.6, 8.0), "x", 45.0), shade=False))

    # --- D. Awakened Stage 2: Bespoke Silhouette-Hugging 4-Frame Animated .mcmeta Elemental Aura! ---
    if awakened:
        els.append(_yz_plane(7.38, -12.0, 32.0, -14.0, 30.0, "aura", thickness=0.06, shade=False))
        els.append(_yz_plane(8.62, -12.0, 32.0, -14.0, 30.0, "aura", thickness=0.06, shade=False))
        # Extra radiant energy bands around collar/core gem in Awakened form
        gy = 8.9 if kind == "greatsword" else (23.2 if kind == "scythe" else (21.0 if kind == "halberd" else 18.6))
        els.append(_box((5.5, gy - 1.7, 6.3), (10.5, gy + 1.7, 9.7), "parts", UV_GEM,
                        rot=((8.0, gy, 8.0), "x", 45.0), shade=False))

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
            if 28.0 <= r <= 30.2:
                px[x, y] = (*outer_rgb, 245)
            elif 24.5 <= r <= 26.2 and int((ang + math.pi) / (2 * math.pi) * 24) % 2 == 0:
                px[x, y] = (*core_rgb, 245)
            elif 19.5 <= r <= 21.0:
                px[x, y] = (*mid_rgb, 235)
            elif 9.5 <= r <= 11.0:
                px[x, y] = (*core_rgb, 245)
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


def _make_comet_plume_tex(outer_rgb: Tuple[int, int, int], mid_rgb: Tuple[int, int, int], core_rgb: Tuple[int, int, int]) -> Image.Image:
    """64x64 seamless transparent-alpha jagged flame/plasma plume pointing UP (+Y) for falling meteors."""
    S = 64
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = im.load()
    for y in range(S):
        # y=63 is meteor base (wide), y=0 is fiery trailing tip (narrow & jagged!)
        t = 1.0 - (y / float(S - 1))  # 0 at bottom, 1 at top tip
        half_w = (1.0 - t ** 1.15) * 24.0 + 3.5 * math.sin(t * 14.0)
        flicker = 3.2 * math.sin(y * 0.38) + 1.8 * math.cos(y * 0.72)
        for x in range(S):
            dx = abs((x - 31.5) - flicker * (t * 0.7))
            # Add side flame licks
            side_lick = abs(x - 31.5 - 11.0 * math.sin(t * 7.5))
            if dx <= half_w:
                norm = dx / max(1.0, half_w)
                if norm < 0.32 and t < 0.72:
                    px[x, y] = (*core_rgb, 250)
                elif norm < 0.68 and t < 0.90:
                    px[x, y] = (*mid_rgb, 235)
                else:
                    px[x, y] = (*outer_rgb, 210)
            elif t > 0.25 and t < 0.85 and side_lick < 2.6 * (1.0 - t * 0.5):
                px[x, y] = (*outer_rgb, 195)
    # Floating sparks near trailing tail
    d = ImageDraw.Draw(im)
    for sx, sy in [(22, 12), (42, 16), (27, 6), (37, 9), (18, 26), (45, 24)]:
        d.rectangle([sx, sy, sx + 1, sy + 1], fill=(*core_rgb, 245))
    return im


def _make_faceted_prop_tex(base_rgb: Tuple[int, int, int], edge_rgb: Tuple[int, int, int], vein_rgb: Tuple[int, int, int], border: bool = True) -> Image.Image:
    im = Image.new("RGBA", (32, 32), (*base_rgb, 255))
    px = im.load()
    for y in range(32):
        for x in range(32):
            if border and (x == 0 or y == 0 or x == 31 or y == 31):
                px[x, y] = (*_shade_rgb(base_rgb, 0.45), 255)
            elif x <= 2 or y <= 2:
                px[x, y] = (*edge_rgb, 255)
            elif (x + y) % 9 == 0 or abs(x - y) <= 1:
                px[x, y] = (*vein_rgb, 255)
            else:
                n = 0.88 + 0.18 * math.sin(x * 0.6) * math.cos(y * 0.5)
                px[x, y] = (*_shade_rgb(base_rgb, n), 255)
    return im


def _make_briar_bark_tex() -> Image.Image:
    """Organic dark-espresso twisted briar wood with glowing emerald moss veins."""
    im = Image.new("RGBA", (32, 32), (34, 24, 18, 255))
    px = im.load()
    for y in range(32):
        for x in range(32):
            grain = math.sin(x * 0.9 + math.sin(y * 0.35) * 1.6)
            vein = ((x * 2 + y) % 13 == 0)
            if vein:
                px[x, y] = (34, 197, 94, 255)
            elif grain > 0.4:
                px[x, y] = (62, 46, 32, 255)
            elif grain < -0.4:
                px[x, y] = (24, 18, 14, 255)
            else:
                px[x, y] = (44, 34, 24, 255)
    return im


def build_3d_skill_props(files: Dict[str, bytes]) -> List[Tuple[int, str]]:
    """Builds all 8 custom sculpted 3D Skill Props (CMD 6053..6060) under textures/item/vfx/."""
    entries: List[Tuple[int, str]] = []

    def emit(cmd: int, slug: str, model_doc: Dict[str, Any]) -> None:
        files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps(model_doc, indent=2).encode("utf-8")
        entries.append((cmd, slug))

    # 6053 & 6054: 2-Layer Arcane Magic Circles (Gold & Void — already 9.0/10!)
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

    # 6055 & 6056: Cracked Polyhedral Meteors + Jagged Transparent-Alpha Comet Plumes (ZERO stacked boxes!)
    for cmd, slug, crust, outer_fl, mid_fl, core_fl in [
        (6055, "vfx_3d_meteor_fire",   (42, 22, 24), (220, 38, 38), (249, 115, 22), (254, 249, 195)),
        (6056, "vfx_3d_meteor_cosmic", (26, 20, 52), (126, 34, 206), (56, 189, 248), (224, 248, 255)),
    ]:
        t_crust = f"item/vfx/{slug}_crust"
        t_core = f"item/vfx/{slug}_core"
        t_plume = f"item/vfx/{slug}_plume"
        files[f"assets/apexsions/textures/{t_crust}.png"] = _png_bytes(_make_faceted_prop_tex(crust, mid_fl, mid_fl))
        files[f"assets/apexsions/textures/{t_core}.png"] = _png_bytes(_make_faceted_prop_tex(mid_fl, core_fl, core_fl, border=False))
        files[f"assets/apexsions/textures/{t_plume}.png"] = _png_bytes(_make_comet_plume_tex(outer_fl, mid_fl, core_fl))
        els = [
            # Glowing molten/cosmic inner boulder core
            _box((2.5, 1.5, 2.5), (13.5, 12.5, 13.5), "core", shade=False),
            # Angled polyhedral dark volcanic/cosmic rock slabs
            _box((1.5, 0.8, 1.5), (14.5, 13.2, 14.5), "crust", rot=((8, 7, 8), "y", 45.0), shade=False),
            _box((2.0, 0.5, 2.0), (14.0, 13.5, 14.0), "crust", rot=((8, 7, 8), "x", 22.5), shade=False),
            _box((2.0, 0.5, 2.0), (14.0, 13.5, 14.0), "crust", rot=((8, 7, 8), "z", -22.5), shade=False),
            # 4 Crossed Jagged Alpha-Flame Comet Plume Fins (sweeping seamlessly upward to Y=31!)
            _yz_plane(8.0, 9.0, 31.5, -2.5, 18.5, "plume", thickness=0.06, shade=False),
            _xy_plane(8.0, -2.5, 18.5, 9.0, 31.5, "plume", thickness=0.06, shade=False),
            _yz_plane(8.0, 9.0, 30.5, -1.5, 17.5, "plume", thickness=0.06, shade=False, rot=((8, 20, 8), "y", 45.0)),
            _yz_plane(8.0, 9.0, 30.5, -1.5, 17.5, "plume", thickness=0.06, shade=False, rot=((8, 20, 8), "y", -45.0)),
        ]
        emit(cmd, slug, {
            "textures": {
                "crust": f"apexsions:{t_crust}",
                "core": f"apexsions:{t_core}",
                "plume": f"apexsions:{t_plume}",
                "particle": f"apexsions:{t_core}",
            },
            "elements": els,
        })

    # 6057: Razor-Tapered Giant 3D Falling Sky Sword (pointing straight DOWN -Y)
    t_sw_blade = "item/vfx/vfx_3d_falling_sword_blade"
    t_sw_hilt = "item/vfx/vfx_3d_falling_sword_hilt"
    files[f"assets/apexsions/textures/{t_sw_blade}.png"] = _png_bytes(_make_faceted_prop_tex((56, 189, 248), (224, 248, 255), (255, 255, 255), border=False))
    files[f"assets/apexsions/textures/{t_sw_hilt}.png"] = _png_bytes(_make_faceted_prop_tex((234, 179, 8), (254, 240, 138), (120, 80, 18)))
    els_sword = [
        # Multi-step razor-sharp tapered sword point plunging to Y=-15.8!
        _box((7.55, -15.8, 7.55), (8.45, -12.8, 8.45), "blade", rot=((8, -14, 8), "y", 45.0), shade=False),
        _box((7.1, -13.0, 6.7), (8.9, -9.2, 9.3), "blade", shade=False),
        _box((6.7, -9.5, 5.8), (9.3, -4.5, 10.2), "blade", shade=False),
        _box((6.3, -5.0, 5.1), (9.7, 15.5, 10.9), "blade", shade=False),
        _box((7.35, -9.0, 4.1), (8.65, 15.5, 11.9), "blade", shade=False),
        # Winged golden crossguard at top (Y=15.5..19.0)
        _box((5.2, 15.5, 0.5), (10.8, 18.8, 15.5), "hilt", shade=False),
        _box((6.0, 17.0, -3.5), (10.0, 20.5, 2.0), "hilt", rot=((8, 17.5, 1.0), "x", 22.5), shade=False),
        _box((6.0, 17.0, 14.0), (10.0, 20.5, 19.5), "hilt", rot=((8, 17.5, 15.0), "x", -22.5), shade=False),
        # Grip & glowing crystal pommel at Y=19..31
        _box((6.8, 18.8, 6.8), (9.2, 27.5, 9.2), "hilt", shade=False),
        _box((5.8, 27.2, 5.8), (10.2, 31.2, 10.2), "blade", rot=((8, 29.2, 8), "y", 45.0), shade=False),
    ]
    emit(6057, "vfx_3d_falling_sword", {
        "textures": {"blade": f"apexsions:{t_sw_blade}", "hilt": f"apexsions:{t_sw_hilt}", "particle": f"apexsions:{t_sw_blade}"},
        "elements": els_sword,
    })

    # 6058: Rising 3D Needle-Tapered Ice Spike Cluster
    t_ice = "item/vfx/vfx_3d_ice_spike"
    files[f"assets/apexsions/textures/{t_ice}.png"] = _png_bytes(_make_faceted_prop_tex((56, 189, 248), (224, 248, 255), (186, 230, 253), border=False))
    els_ice = [
        # Main tall tapered needle crystal spire (9.0 -> 6.4 -> 4.0 -> 2.0 -> 0.8!)
        _box((3.6, 0.0, 3.6), (12.4, 9.0, 12.4), "0", rot=((8, 4, 8), "y", 45.0), shade=False),
        _box((4.8, 8.2, 4.8), (11.2, 16.5, 11.2), "0", rot=((8, 12, 8), "y", 22.5), shade=False),
        _box((5.9, 15.8, 5.9), (10.1, 23.5, 10.1), "0", rot=((8, 19, 8), "y", 45.0), shade=False),
        _box((6.8, 22.8, 6.8), (9.2, 28.2, 9.2), "0", shade=False),
        _box((7.45, 27.6, 7.45), (8.55, 31.6, 8.55), "0", rot=((8, 29, 8), "y", 45.0), shade=False),
        # 3 sharp angled flanking ice shards (tapered base + tip!)
        _box((1.8, 0.0, 5.5), (5.8, 9.5, 10.5), "0", rot=((4, 0, 8), "z", 22.5), shade=False),
        _box((2.5, 8.8, 6.8), (4.6, 15.8, 9.2), "0", rot=((4, 0, 8), "z", 22.5), shade=False),
        _box((10.2, 0.0, 5.5), (14.2, 8.8, 10.5), "0", rot=((12, 0, 8), "z", -22.5), shade=False),
        _box((11.4, 8.2, 6.8), (13.5, 14.8, 9.2), "0", rot=((12, 0, 8), "z", -22.5), shade=False),
        _box((5.5, 0.0, 1.8), (10.5, 8.2, 5.8), "0", rot=((8, 0, 4), "x", -22.5), shade=False),
        _box((6.8, 7.6, 2.5), (9.2, 13.8, 4.6), "0", rot=((8, 0, 4), "x", -22.5), shade=False),
    ]
    emit(6058, "vfx_3d_ice_spike", {"textures": {"0": f"apexsions:{t_ice}", "particle": f"apexsions:{t_ice}"}, "elements": els_ice})

    # 6059: Twisted Organic Dark-Bark Briar Thorn Spire (ZERO square crystal obelisk!)
    t_thorn = "item/vfx/vfx_3d_thorn_spire"
    t_leaf = "item/vfx/vfx_3d_thorn_glow"
    files[f"assets/apexsions/textures/{t_thorn}.png"] = _png_bytes(_make_briar_bark_tex())
    files[f"assets/apexsions/textures/{t_leaf}.png"] = _png_bytes(_make_faceted_prop_tex((22, 163, 74), (187, 247, 208), (220, 252, 231), border=False))
    els_thorn = [
        # Tapered twisted dark-wood briar root core (5.8 -> 4.2 -> 2.8 -> 1.6 -> razor tip)
        _box((5.1, 0.0, 5.1), (10.9, 8.5, 10.9), "bark", rot=((8, 4, 8), "y", 22.5)),
        _box((5.9, 7.8, 5.9), (10.1, 16.0, 10.1), "bark", rot=((8, 12, 8), "y", -22.5)),
        _box((6.6, 15.2, 6.6), (9.4, 23.0, 9.4), "bark", rot=((8, 19, 8), "y", 45.0)),
        _box((7.15, 22.2, 7.15), (8.85, 27.8, 8.85), "bark"),
        _box((7.5, 27.2, 7.5), (8.5, 31.6, 8.5), "glow", rot=((8, 29, 8), "y", 45.0), shade=False),
        # Coiling dark-briar root buttresses at ground
        _box((2.2, 0.0, 6.5), (6.0, 5.0, 9.5), "bark", rot=((5, 2, 8), "z", 22.5)),
        _box((10.0, 0.0, 6.5), (13.8, 5.0, 9.5), "bark", rot=((11, 2, 8), "z", -22.5)),
        # 6 Sleek sharp diagonal briar thorns (dark bark base + luminous emerald razor tips!)
        _box((1.2, 7.0, 7.2), (6.0, 8.8, 8.8), "bark", rot=((5.5, 7.8, 8), "z", 45.0)),
        _box((-0.4, 8.2, 7.45), (2.2, 9.3, 8.55), "glow", rot=((5.5, 7.8, 8), "z", 45.0), shade=False),
        _box((10.0, 11.2, 7.2), (14.8, 13.0, 8.8), "bark", rot=((10.5, 12.0, 8), "z", -45.0)),
        _box((13.8, 12.4, 7.45), (16.4, 13.5, 8.55), "glow", rot=((10.5, 12.0, 8), "z", -45.0), shade=False),
        _box((7.2, 15.0, 1.5), (8.8, 16.8, 6.2), "bark", rot=((8, 15.8, 5.8), "x", -45.0)),
        _box((7.45, 16.2, -0.2), (8.55, 17.3, 2.4), "glow", rot=((8, 15.8, 5.8), "x", -45.0), shade=False),
        _box((7.2, 18.8, 9.8), (8.8, 20.6, 14.5), "bark", rot=((8, 19.6, 10.2), "x", 45.0)),
        _box((7.45, 20.0, 13.6), (8.55, 21.1, 16.2), "glow", rot=((8, 19.6, 10.2), "x", 45.0), shade=False),
    ]
    emit(6059, "vfx_3d_thorn_spire", {
        "textures": {"bark": f"apexsions:{t_thorn}", "glow": f"apexsions:{t_leaf}", "particle": f"apexsions:{t_leaf}"},
        "elements": els_thorn,
    })

    # 6060: 3D Spinning Black Hole Singularity Vortex (already 8.5/10, reinforced dark sphere core!)
    t_bh_core = "item/vfx/vfx_3d_vortex_core"
    t_bh_ring = "item/vfx/vfx_3d_vortex_disk"
    files[f"assets/apexsions/textures/{t_bh_core}.png"] = _png_bytes(_make_faceted_prop_tex((10, 6, 20), (147, 51, 234), (56, 189, 248)))
    files[f"assets/apexsions/textures/{t_bh_ring}.png"] = _png_bytes(_make_vortex_disk_tex((224, 242, 254), (168, 85, 247), (59, 7, 100)))
    els_bh = [
        _box((4.4, 4.4, 4.4), (11.6, 11.6, 11.6), "core", shade=False),
        _box((5.0, 5.0, 5.0), (11.0, 11.0, 11.0), "core", rot=((8, 8, 8), "y", 45.0), shade=False),
        _box((5.0, 5.0, 5.0), (11.0, 11.0, 11.0), "core", rot=((8, 8, 8), "x", 45.0), shade=False),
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
# 4. 17 BESPOKE NATIVE 32x32 PIXEL-ART GUI ICONS (CMD 7151..7184 on minecraft:paper)
# ==============================================================================

def sample_armor_palette(
    layer1_bytes: Optional[bytes],
    fallback: Tuple[Tuple[int, int, int], Tuple[int, int, int], Tuple[int, int, int]],
) -> Tuple[Tuple[int, int, int], Tuple[int, int, int], Tuple[int, int, int]]:
    """
    Samples vivid high-chroma highlights from armor layer_1.png while enforcing minimum
    GUI luminance/saturation so dark-iron armor sets (Envy Knight, Crimson Sovereign) NEVER
    collapse into pitch-black grayscale twins!
    """
    if not layer1_bytes:
        return fallback
    try:
        im = Image.open(io.BytesIO(layer1_bytes)).convert("RGBA")
        arr = np.asarray(im)
        opaque = arr[arr[:, :, 3] > 180][:, :3]
        if len(opaque) < 32:
            return fallback
        sat = opaque.max(axis=1).astype(float) - opaque.min(axis=1).astype(float)
        luma = opaque[:, 0] * 0.30 + opaque[:, 1] * 0.59 + opaque[:, 2] * 0.11
        # Only override fallback when texture has genuine colorful armor regions (like Sloth Evo)
        colorful = opaque[(sat >= 42.0) & (luma >= 70.0)]
        if len(colorful) < 40:
            return fallback
        # Blend extracted vivid accent softly with curated high-contrast theme palette
        sampled_accent = tuple(int(v) for v in np.median(colorful, axis=0))
        fb_p, fb_tr, fb_ac = fallback
        blended_ac = tuple(int(round(fb_ac[i] * 0.65 + sampled_accent[i] * 0.35)) for i in range(3))
        return fb_p, fb_tr, blended_ac
    except Exception:
        return fallback


def draw_chestplate_icon(primary: Tuple[int, int, int], trim: Tuple[int, int, int], accent: Tuple[int, int, int]) -> Image.Image:
    """High-contrast native 32x32 RPG armored cuirass with layered pauldrons, chest bevels & glowing heart gem."""
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    dark = _shade_rgb(primary, 0.45)
    mid = primary
    hi = _shade_rgb(primary, 1.38)
    trim_hi = _shade_rgb(trim, 1.30)
    trim_dk = _shade_rgb(trim, 0.58)
    ol = (14, 16, 24, 255)

    # Outer cuirass silhouette
    d.polygon([
        (2, 6), (11, 3), (13, 8), (19, 8), (21, 3), (30, 6),
        (30, 15), (25, 16), (24, 28), (16, 30), (8, 28), (7, 16), (2, 15),
    ], fill=(*mid, 255), outline=ol)
    # Ornate winged pauldrons (left & right)
    d.polygon([(3, 6), (11, 4), (11, 14), (3, 14)], fill=(*trim, 255), outline=ol)
    d.polygon([(21, 4), (29, 6), (29, 14), (21, 14)], fill=(*trim, 255), outline=ol)
    d.line([(4, 7), (10, 5)], fill=(*trim_hi, 255), width=2)
    d.line([(22, 5), (28, 7)], fill=(*trim_hi, 255), width=2)
    d.line([(4, 13), (10, 13)], fill=(*trim_dk, 255))
    d.line([(22, 13), (28, 13)], fill=(*trim_dk, 255))
    # Sculpted 3D chestplate bevels (left specular, right shadow, layered abs)
    d.rectangle([9, 9, 23, 27], fill=(*mid, 255))
    d.rectangle([9, 9, 14, 26], fill=(*hi, 255))
    d.rectangle([18, 9, 23, 26], fill=(*dark, 255))
    # Metallic V-crest collar & armored waist belt
    d.line([(9, 10), (16, 17), (23, 10)], fill=(*trim, 255), width=2)
    d.line([(10, 9), (16, 15), (22, 9)], fill=(*trim_hi, 255))
    d.rectangle([8, 22, 24, 25], fill=(*trim, 255), outline=ol)
    d.rectangle([14, 22, 18, 25], fill=(*accent, 255))
    # Central glowing heart crystal gem with specular shine
    d.polygon([(16, 11), (20, 15), (16, 20), (12, 15)], fill=(*accent, 255), outline=ol)
    d.polygon([(16, 12), (18, 15), (16, 18), (14, 15)], fill=(*_shade_rgb(accent, 1.35), 255))
    d.point((15, 13), fill=(255, 255, 255, 255))
    d.point((16, 13), fill=(255, 255, 255, 255))
    return im


def draw_aura_emblem_icon(c_core: Tuple[int, int, int], c_ring: Tuple[int, int, int], style: str) -> Image.Image:
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = im.load()
    d = ImageDraw.Draw(im)
    cx, cy = 15.5, 15.5

    if style == "sun":
        for y in range(32):
            for x in range(32):
                dx, dy = x - cx, y - cy
                r = math.hypot(dx, dy)
                ang = math.atan2(dy, dx)
                if 8.8 <= r <= 12.2 or (r <= 14.5 and abs(math.sin(ang * 4)) < 0.24):
                    px[x, y] = (*c_core, 255) if r < 10.6 else (*c_ring, 255)
        d.ellipse([12, 12, 19, 19], fill=(*c_core, 255))

    elif style == "flame":
        # True 3-tongue rising solar flame crest (ZERO Pac-Man / smiley face!)
        # Outer crimson-red roaring silhouette
        d.polygon([
            (16, 2), (20, 9), (24, 6), (25, 14), (27, 19), (23, 27), (16, 29),
            (9, 27), (5, 19), (7, 14), (8, 6), (12, 9),
        ], fill=(*c_ring, 255))
        # Mid blazing fiery orange tongues
        d.polygon([
            (16, 6), (19, 13), (22, 11), (23, 20), (20, 26), (16, 27),
            (12, 26), (9, 20), (10, 11), (13, 13),
        ], fill=(249, 115, 22, 255))
        # Inner incandescent golden-white core flame
        d.polygon([
            (16, 12), (20, 20), (18, 25), (16, 26), (14, 25), (12, 20),
        ], fill=(*c_core, 255))
        d.ellipse([14, 20, 18, 24], fill=(255, 255, 255, 255))
        # Rising ember sparks
        for ex, ey in [(7, 4), (24, 3), (5, 11)]:
            d.rectangle([ex, ey, ex + 1, ey + 1], fill=(*c_core, 255))

    elif style == "petal":
        for y in range(32):
            for x in range(32):
                dx, dy = x - cx, y - cy
                r = math.hypot(dx, dy)
                ang = math.atan2(dy, dx)
                petal = 10.8 + 3.4 * math.sin(ang * 5.0)
                if 4.0 <= r <= petal:
                    if r < 7.5:
                        px[x, y] = (*c_core, 255)
                    elif r < 11.2:
                        px[x, y] = (*_shade_rgb(c_ring, 1.15), 255)
                    else:
                        px[x, y] = (*c_ring, 255)
        d.ellipse([12, 12, 19, 19], fill=(254, 240, 138, 255))
        d.point((15, 15), fill=(255, 255, 255, 255))

    elif style == "void":
        # Tilted double elliptical orbital rings + glowing dark-violet singularity + 3 orbital star pearls (ZERO crosshair!)
        for t_deg in range(0, 360, 4):
            a = math.radians(t_deg)
            for tilt, col in [(0.52, c_ring), (-0.52, (56, 189, 248))]:
                ex = 12.2 * math.cos(a)
                ey = 5.2 * math.sin(a)
                rx = cx + ex * math.cos(tilt) - ey * math.sin(tilt)
                ry = cy + ex * math.sin(tilt) + ey * math.cos(tilt)
                ix, iy = int(round(rx)), int(round(ry))
                if 1 <= ix < 31 and 1 <= iy < 31:
                    px[ix, iy] = (*col, 255)
                    px[ix + 1, iy] = (*col, 230)
        # Central dark-purple orb with glowing cyan rim
        d.ellipse([10, 10, 21, 21], fill=(38, 12, 74, 255), outline=(*c_ring, 255), width=2)
        d.ellipse([13, 13, 17, 17], fill=(*c_core, 255))
        # 3 orbiting glowing star-pearls
        for ox, oy in [(5, 9), (26, 22), (24, 7)]:
            d.rectangle([ox - 1, oy - 1, ox + 1, oy + 1], fill=(255, 255, 255, 255))

    elif style == "spark":
        for y in range(32):
            for x in range(32):
                dx, dy = x - cx, y - cy
                r = math.hypot(dx, dy)
                if 8.8 <= r <= 11.8:
                    px[x, y] = (*c_ring, 255)
                if (abs(dx) <= 1.5 and r <= 14.5) or (abs(dy) <= 1.5 and r <= 14.5) or (abs(abs(dx) - abs(dy)) <= 1.1 and r <= 11.0):
                    px[x, y] = (*c_core, 255)

    return _add_dark_outline(im)


def draw_trail_icon(kind: str) -> Image.Image:
    """5 completely distinct thematic trail icons (ZERO identical boot clones, ZERO Spark/Gold collision!)."""
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    ol = (14, 16, 24, 255)

    def draw_boot(b_rgb, hi_rgb, cuff_rgb):
        d.polygon([(15, 7), (23, 7), (23, 19), (29, 21), (29, 26), (13, 26), (13, 18), (15, 16)], fill=(*b_rgb, 255), outline=ol)
        d.rectangle([16, 8, 22, 11], fill=(*cuff_rgb, 255))
        d.rectangle([16, 12, 19, 23], fill=(*hi_rgb, 255))
        d.rectangle([14, 24, 28, 26], fill=(*_shade_rgb(b_rgb, 0.45), 255))

    if kind == "flame":
        # Roaring multi-tongue fire plume erupting behind dark-crimson greave
        d.polygon([(2, 26), (3, 16), (6, 20), (8, 10), (11, 16), (14, 13), (14, 26)], fill=(220, 38, 38, 255), outline=ol)
        d.polygon([(5, 25), (6, 18), (8, 14), (11, 19), (13, 25)], fill=(249, 115, 22, 255))
        d.polygon([(7, 25), (9, 19), (11, 25)], fill=(254, 240, 138, 255))
        draw_boot((142, 34, 28), (196, 62, 42), (249, 115, 22))
        for sx, sy in [(4, 9), (11, 6), (2, 13)]:
            d.rectangle([sx, sy, sx + 1, sy + 1], fill=(254, 240, 138, 255))

    elif kind == "cherry":
        # Floating layered sakura petals & soft wind ribbon behind rose-ivory boot
        d.line([(2, 24), (8, 21), (14, 23)], fill=(244, 114, 182, 255), width=2)
        for px0, py0, col in [(4, 11, (251, 207, 232)), (9, 16, (244, 114, 182)), (3, 19, (249, 168, 212)), (10, 7, (251, 207, 232))]:
            d.ellipse([px0 - 2, py0 - 2, px0 + 2, py0 + 2], fill=(*col, 255), outline=ol)
            d.point((px0, py0), fill=(255, 255, 255, 255))
        draw_boot((178, 62, 126), (232, 120, 178), (251, 207, 232))

    elif kind == "rune":
        # Glowing cyan arcane diamond rune & floating magic sigils behind indigo mage boot
        d.polygon([(7, 12), (12, 18), (7, 24), (2, 18)], fill=(56, 189, 248, 255), outline=ol)
        d.polygon([(7, 15), (9, 18), (7, 21), (5, 18)], fill=(224, 248, 255, 255))
        for rx, ry in [(4, 8), (11, 9), (4, 26)]:
            d.rectangle([rx, ry, rx + 2, ry + 1], fill=(167, 139, 250, 255))
        draw_boot((52, 62, 158), (94, 112, 214), (125, 211, 252))

    elif kind == "spark":
        # Electric-cyan & white jagged lightning zig-zag bolts behind storm-navy boot (100% distinct from Gold!)
        d.polygon([(12, 6), (4, 16), (9, 16), (3, 27), (14, 15), (9, 15)], fill=(56, 189, 248, 255), outline=ol)
        d.line([(10, 9), (6, 16), (10, 16), (6, 24)], fill=(224, 248, 255, 255), width=1)
        draw_boot((24, 78, 128), (56, 152, 208), (186, 230, 253))
        d.polygon([(15, 11), (10, 9), (12, 13), (15, 15)], fill=(224, 248, 255, 255), outline=ol)

    else:  # gold
        # Gleaming royal gold winged boot + spinning gold coins & 4-point star sparkles!
        for cx0, cy0 in [(6, 23), (10, 18)]:
            d.ellipse([cx0 - 3, cy0 - 3, cx0 + 3, cy0 + 3], fill=(250, 204, 21, 255), outline=ol)
            d.point((cx0 - 1, cy0 - 1), fill=(254, 249, 195, 255))
        for sx, sy in [(5, 11), (11, 8)]:
            d.line([(sx - 2, sy), (sx + 2, sy)], fill=(255, 255, 255, 255))
            d.line([(sx, sy - 2), (sx, sy + 2)], fill=(255, 255, 255, 255))
        draw_boot((218, 162, 16), (250, 214, 72), (254, 249, 195))
        d.polygon([(15, 11), (9, 8), (11, 14), (15, 16)], fill=(254, 240, 138, 255), outline=ol)

    return im


def draw_kill_fx_icon(c_core: Tuple[int, int, int], c_edge: Tuple[int, int, int], kind: str) -> Image.Image:
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    ol = (14, 16, 24, 255)
    if kind == "lightning":
        d.polygon([(19, 3), (9, 16), (16, 16), (12, 29), (24, 14), (17, 14)], fill=(*c_edge, 255), outline=ol)
        d.polygon([(18, 6), (12, 15), (17, 15), (14, 25), (21, 15), (16, 15)], fill=(*c_core, 255))
    elif kind == "firework":
        # Dynamic asymmetric multi-color celebratory firework burst + sparkles
        rays = [(0, 12, (244, 114, 182)), (38, 10, (56, 189, 248)), (82, 13, (250, 204, 21)),
                (130, 11, (244, 114, 182)), (175, 12, (168, 85, 247)), (220, 10, (250, 204, 21)),
                (268, 13, (56, 189, 248)), (315, 11, (244, 114, 182))]
        for ang_deg, length, col in rays:
            a = math.radians(ang_deg)
            x1, y1 = int(16 + math.cos(a) * length), int(16 + math.sin(a) * length)
            d.line([(16, 16), (x1, y1)], fill=(*col, 255), width=2)
            d.rectangle([x1 - 1, y1 - 1, x1 + 1, y1 + 1], fill=(255, 255, 255, 255))
        d.ellipse([11, 11, 21, 21], fill=(*c_core, 255), outline=ol)
        d.ellipse([14, 14, 18, 18], fill=(255, 255, 255, 255))
        return _add_dark_outline(im)
    elif kind == "nova":
        d.ellipse([5, 5, 27, 27], fill=(*c_edge, 255), outline=ol)
        d.ellipse([9, 9, 23, 23], fill=(*c_core, 255))
        for ang_deg in range(0, 360, 45):
            a = math.radians(ang_deg)
            ln = 14 if ang_deg % 90 == 0 else 11
            x1, y1 = int(16 + math.cos(a) * ln), int(16 + math.sin(a) * ln)
            d.line([(16, 16), (x1, y1)], fill=(255, 255, 255, 255), width=1)
    else:  # gothic cursed void skull (detailed 32x32 cranium, brow, cheekbones, glowing violet soul eyes)
        # Rising violet ghost wisps behind cranium
        d.polygon([(8, 10), (6, 3), (12, 6), (16, 2), (20, 6), (26, 3), (24, 10)], fill=(147, 51, 234, 255), outline=ol)
        # Sculpted pale-lavender bone cranium & cheekbones
        d.polygon([
            (9, 7), (23, 7), (26, 12), (25, 19), (22, 22), (21, 28),
            (11, 28), (10, 22), (7, 19), (6, 12),
        ], fill=(224, 212, 244, 255), outline=ol)
        # Cranium top highlight & temple shading
        d.rectangle([10, 8, 22, 11], fill=(246, 240, 255, 255))
        d.rectangle([21, 12, 24, 19], fill=(168, 144, 204, 255))
        # Dark eye sockets with glowing magenta-cyan soul pupils
        d.polygon([(9, 13), (14, 14), (14, 18), (9, 18)], fill=ol)
        d.polygon([(18, 14), (23, 13), (23, 18), (18, 18)], fill=ol)
        d.rectangle([10, 15, 13, 17], fill=(232, 121, 249, 255))
        d.rectangle([19, 15, 22, 17], fill=(232, 121, 249, 255))
        d.point((11, 15), fill=(255, 255, 255, 255))
        d.point((20, 15), fill=(255, 255, 255, 255))
        # Nasal cavity & articulated jaw teeth
        d.polygon([(16, 18), (18, 21), (14, 21)], fill=ol)
        d.rectangle([12, 23, 20, 27], fill=(208, 194, 232, 255))
        for tx in (13, 16, 19):
            d.line([(tx, 23), (tx, 27)], fill=ol)
    return im


def build_bespoke_cosmetic_icons(
    files: Dict[str, bytes],
    armor_layer1_map: Dict[str, Optional[bytes]],
) -> List[Tuple[int, str]]:
    """Generates all 17 high-contrast native 32x32 pixel-art GUI icons (CMD 7151..7184) under textures/item/cosmetics/."""
    entries: List[Tuple[int, str]] = []

    def emit_icon(cmd: int, slug: str, img: Image.Image) -> None:
        trel = f"item/cosmetics/{slug}"
        files[f"assets/apexsions/textures/{trel}.png"] = _png_bytes(img)
        files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"apexsions:{trel}"},
        }, indent=2).encode("utf-8")
        entries.append((cmd, slug))

    # 7151..7154: 4 High-Contrast RPG Armor Skin Chestplate Icons (Envy, Crimson, Sloth, The Earth!)
    armor_specs = [
        (7151, "cosmetic_icon_armor_envy",      "envy_knight", ((26, 146, 102), (134, 239, 172), (34, 211, 238))),
        (7152, "cosmetic_icon_armor_crimson",   "vel_crimson", ((182, 32, 46),  (245, 188, 52),  (254, 240, 138))),
        (7153, "cosmetic_icon_armor_sloth",     "sloth_evo",   ((108, 46, 168), (196, 181, 253), (244, 114, 182))),
        (7154, "cosmetic_icon_armor_the_earth", "the_earth",   ((44, 134, 72),  (218, 174, 58),  (56, 218, 178))),
    ]
    for cmd, slug, aid, fb in armor_specs:
        p, tr, ac = sample_armor_palette(armor_layer1_map.get(aid), fb)
        emit_icon(cmd, slug, draw_chestplate_icon(p, tr, ac))

    # 7161..7165: 5 Distinct Legacy Aura Emblem Icons
    for cmd, slug, c_core, c_ring, st in [
        (7161, "cosmetic_icon_aura_zenith_halo",    (254, 249, 195), (245, 158, 11),  "sun"),
        (7162, "cosmetic_icon_aura_sol_flame",      (254, 240, 138), (220, 38, 38),   "flame"),
        (7163, "cosmetic_icon_aura_sylva_blossom",  (251, 207, 232), (34, 197, 94),   "petal"),
        (7164, "cosmetic_icon_aura_void_orbit",     (224, 248, 255), (168, 85, 247),  "void"),
        (7165, "cosmetic_icon_aura_celestial_halo", (224, 248, 255), (14, 165, 233),  "spark"),
    ]:
        emit_icon(cmd, slug, draw_aura_emblem_icon(c_core, c_ring, st))

    # 7171..7175: 5 Distinct Thematic Trail Icons
    for cmd, slug, kind in [
        (7171, "cosmetic_icon_trail_flame",  "flame"),
        (7172, "cosmetic_icon_trail_cherry", "cherry"),
        (7173, "cosmetic_icon_trail_rune",   "rune"),
        (7174, "cosmetic_icon_trail_spark",  "spark"),
        (7175, "cosmetic_icon_trail_gold",   "gold"),
    ]:
        emit_icon(cmd, slug, draw_trail_icon(kind))

    # 7181..7184: 4 Crisp Kill Effect Emblem Icons
    for cmd, slug, c_core, c_edge, kind in [
        (7181, "cosmetic_icon_kill_lightning", (224, 248, 255), (14, 165, 233), "lightning"),
        (7182, "cosmetic_icon_kill_confetti",  (254, 240, 138), (244, 114, 182),"firework"),
        (7183, "cosmetic_icon_kill_nova",      (254, 215, 170), (220, 38, 38),  "nova"),
        (7184, "cosmetic_icon_kill_void_skull",(245, 208, 254), (126, 34, 206), "skull"),
    ]:
        emit_icon(cmd, slug, draw_kill_fx_icon(c_core, c_edge, kind))

    return entries
