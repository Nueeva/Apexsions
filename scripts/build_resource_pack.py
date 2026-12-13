#!/usr/bin/env python3
"""
Apexsions Official Resource Pack Builder (Royal Civilization Pixel-Craft).

Generates a deterministic, zero-blur Java + Bedrock-bridge compatible resource pack
(Minecraft 1.21.4 - 26.3, pack_format 46 + supported_formats 34..99) containing:
  - 11 Royal Civilization Pixel-Craft Rank Badges (\\uE101 - \\uE10B)
  - 4 Kingdom Emblem Crests (\\uE111 - \\uE114)
  - 3 Chat Channel Micro-Badges (\\uE121 - \\uE123)
  - 4 HUD & Economy Micro-Icons (\\uE131 - \\uE134)
  - Negative-space font glyphs (\\uF801 - \\uF80C)
  - 6 Royal Civilization GUI Header Banners (\\uE201 - \\uE206)
  - 16x16 Custom Pixel-Art Item Textures + Dual 1.21.4+/26.3 items/ & legacy overrides:
      * 5 Fishing Rods (CMD 1001..1005) + cast variants
      * 4 Bait Lures (CMD 2001..2004)
      * 6 Rare/Mythic Fish (CMD 3001..3006)
      * 6 Crate Keys (CMD 4001..4006)
  - 3 Synthesized OGG mono UI sound effects (ui.click, ui.rank_up, ui.rare_catch)

Usage:
  python scripts/build_resource_pack.py --out <output.zip> [--preview <preview.png>]
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import math
import shutil
import struct
import subprocess
import sys
import tempfile
import wave
import zipfile
from pathlib import Path
from typing import Dict, List, Tuple

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
import model_3d_builder as m3d

RGBA = Tuple[int, int, int, int]

# ==============================================================================
# 1. CHUNKY BOLD 5x7 / 6x7 UPPERCASE PIXEL FONT (2px stems, ultra-legible!)
# ==============================================================================
PIXEL_FONT: Dict[str, List[str]] = {
    "A": [".####.", "##..##", "##..##", "######", "##..##", "##..##", "##..##"],
    "B": ["####.", "##.##", "##.##", "####.", "##.##", "##.##", "####."],
    "C": [".####", "##...", "##...", "##...", "##...", "##...", ".####"],
    "D": ["####.", "##.##", "##.##", "##.##", "##.##", "##.##", "####."],
    "E": ["#####", "##...", "##...", "####.", "##...", "##...", "#####"],
    "F": ["#####", "##...", "##...", "####.", "##...", "##...", "##..."],
    "G": [".#####", "##....", "##....", "##.###", "##..##", "##..##", ".#####"],
    "H": ["##..##", "##..##", "##..##", "######", "##..##", "##..##", "##..##"],
    "I": ["####", ".##.", ".##.", ".##.", ".##.", ".##.", "####"],
    "J": ["...##", "...##", "...##", "...##", "##.##", "##.##", ".###."],
    "K": ["##..##", "##.##.", "####..", "###...", "####..", "##.##.", "##..##"],
    "L": ["##...", "##...", "##...", "##...", "##...", "##...", "#####"],
    "M": ["##...##", "###.###", "#######", "##.#.##", "##...##", "##...##", "##...##"],
    "N": ["##..##", "###.##", "######", "##.###", "##..##", "##..##", "##..##"],
    "O": [".####.", "##..##", "##..##", "##..##", "##..##", "##..##", ".####."],
    "P": ["####.", "##.##", "##.##", "####.", "##...", "##...", "##..."],
    "Q": [".####.", "##..##", "##..##", "##..##", "##.###", ".####.", "....##"],
    "R": ["####..", "##.##.", "##.##.", "####..", "##.##.", "##..##", "##..##"],
    "S": [".####", "##...", "##...", ".###.", "...##", "...##", "####."],
    "T": ["######", "..##..", "..##..", "..##..", "..##..", "..##..", "..##.."],
    "U": ["##..##", "##..##", "##..##", "##..##", "##..##", "##..##", ".####."],
    "V": ["##..##", "##..##", "##..##", "##..##", ".####.", ".####.", "..##.."],
    "W": ["##...##", "##...##", "##...##", "##.#.##", "#######", "###.###", "##...##"],
    "X": ["##..##", ".####.", "..##..", "..##..", "..##..", ".####.", "##..##"],
    "Y": ["##..##", "##..##", ".####.", "..##..", "..##..", "..##..", "..##.."],
    "Z": ["#####", "...##", "..##.", ".##..", "##...", "##...", "#####"],
    "0": [".####.", "##..##", "##..##", "##..##", "##..##", "##..##", ".####."],
    "1": ["..##.", "####.", "..##.", "..##.", "..##.", "..##.", "#####"],
    "2": [".####.", "##..##", "....##", "..###.", ".##...", "##....", "######"],
    "3": ["#####.", "....##", "..###.", "....##", "....##", "##..##", ".####."],
    "4": ["##..##", "##..##", "##..##", "######", "....##", "....##", "....##"],
    "5": ["######", "##....", "#####.", "....##", "....##", "##..##", ".####."],
    "6": [".####.", "##....", "#####.", "##..##", "##..##", "##..##", ".####."],
    "7": ["######", "....##", "...##.", "..##..", "..##..", "..##..", "..##.."],
    "8": [".####.", "##..##", "##..##", ".####.", "##..##", "##..##", ".####."],
    "9": [".####.", "##..##", "##..##", ".#####", "....##", "....##", ".####."],
    " ": ["...", "...", "...", "...", "...", "...", "..."],
    "-": ["....", "....", "....", "####", "....", "....", "...."],
    ".": ["...", "...", "...", "...", "...", "##.", "##."],
}

# 7x7 Hand-crafted micro-icons for Royal Civilization Pixel-Craft badges
# Legend: '.' = transparent, '1' = primary accent, '2' = bright highlight/gold, '3' = dark shade/gem
MICRO_ICONS: Dict[str, List[str]] = {
    "crown": [
        ".......",
        "2..2..2",
        "2.222.2",
        "2212122",
        "2121212",
        "2222222",
        ".33333.",
    ],
    "compass": [
        "...2...",
        "..212..",
        ".21312.",
        "2132312",
        ".21312.",
        "..212..",
        "...2...",
    ],
    "eye": [
        ".......",
        "..222..",
        ".21112.",
        "2132312",
        ".21112.",
        "..222..",
        ".......",
    ],
    "shield": [
        ".22222.",
        "2112112",
        "2122212",
        "2112112",
        ".21112.",
        "..212..",
        "...2...",
    ],
    "banner": [
        ".22222.",
        ".21212.",
        ".21112.",
        ".21212.",
        ".21.12.",
        ".2...2.",
        ".......",
    ],
    "crystal": [
        "...2...",
        "..222..",
        ".21212.",
        "2122212",
        ".21112.",
        "..212..",
        "...2...",
    ],
    "diadem": [
        ".......",
        "...2...",
        "2.212.2",
        "2212122",
        ".22222.",
        ".31113.",
        ".......",
    ],
    "star": [
        "...2...",
        "...2...",
        "..212..",
        "2212122",
        "..212..",
        "...2...",
        "...2...",
    ],
    "laurel": [
        ".......",
        "..2.2..",
        ".21.12.",
        ".21.12.",
        "..212..",
        "...2...",
        ".......",
    ],
    "wanderer": [
        ".......",
        "...1...",
        "..121..",
        ".12121.",
        "..121..",
        "...1...",
        ".......",
    ],
}


def hex_rgba(hex_str: str, alpha: int = 255) -> RGBA:
    h = hex_str.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


def blend(c1: RGBA, c2: RGBA, t: float) -> RGBA:
    return (
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
        int(c1[3] + (c2[3] - c1[3]) * t),
    )


def darken(c: RGBA, factor: float) -> RGBA:
    return (max(0, int(c[0] * factor)), max(0, int(c[1] * factor)), max(0, int(c[2] * factor)), c[3])


def lighten(c: RGBA, factor: float) -> RGBA:
    return (
        min(255, int(c[0] + (255 - c[0]) * factor)),
        min(255, int(c[1] + (255 - c[1]) * factor)),
        min(255, int(c[2] + (255 - c[2]) * factor)),
        c[3],
    )


def measure_text(text: str) -> int:
    w = 0
    for idx, ch in enumerate(text.upper()):
        glyph = PIXEL_FONT.get(ch, PIXEL_FONT[" "])
        w += len(glyph[0])
        if idx < len(text) - 1:
            w += 1
    return w


def draw_pixel_text(img: Image.Image, x: int, y: int, text: str, fg: RGBA, shadow: RGBA | None = None):
    px = img.load()
    cx = x
    for ch in text.upper():
        glyph = PIXEL_FONT.get(ch, PIXEL_FONT[" "])
        gw = len(glyph[0])
        for ry, row in enumerate(glyph):
            for rx, cell in enumerate(row):
                if cell == "#":
                    if shadow and 0 <= cx + rx < img.width and 0 <= y + ry + 1 < img.height:
                        px[cx + rx, y + ry + 1] = shadow
        for ry, row in enumerate(glyph):
            for rx, cell in enumerate(row):
                if cell == "#":
                    if 0 <= cx + rx < img.width and 0 <= y + ry < img.height:
                        px[cx + rx, y + ry] = fg
        cx += gw + 1


def draw_micro_icon(img: Image.Image, x: int, y: int, icon_key: str, primary: RGBA, highlight: RGBA, shade: RGBA):
    pattern = MICRO_ICONS[icon_key]
    px = img.load()
    for ry, row in enumerate(pattern):
        for rx, cell in enumerate(row):
            if cell == ".":
                continue
            col = primary if cell == "1" else (highlight if cell == "2" else shade)
            if 0 <= x + rx < img.width and 0 <= y + ry < img.height:
                px[x + rx, y + ry] = col


def make_rank_badge(
    label: str,
    primary_hex: str,
    accent_hex: str,
    icon_key: str | None,
    ornate: bool = False,
    muted: bool = False,
) -> Image.Image:
    """
    Generates a compact, line-aligned 2x-retina badge (22px -> height: 9, ascent: 8)
    matching vanilla chat line height so consecutive lines never touch, plus an
    invisible 2px right advance spacer so badges never collide with adjacent '[Lv.X]'.
    """
    primary = hex_rgba(primary_hex)
    accent = hex_rgba(accent_hex)
    text_w = measure_text(label)
    icon_space = 9 if icon_key else 0
    pad_l = 3
    pad_r = 3
    badge_w = pad_l + icon_space + text_w + pad_r
    gap_px = 2
    w = badge_w + gap_px
    h = 11

    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()

    # Deep high-contrast charcoal slate body so chunky bright text pops cleanly
    bg_top = blend(hex_rgba("#0d121f"), darken(primary, 0.25), 0.38 if not muted else 0.12)
    bg_bot = blend(hex_rgba("#060912"), darken(primary, 0.18), 0.28 if not muted else 0.08)
    border_outer = primary if not muted else hex_rgba("#475569")
    bevel_top = lighten(accent, 0.35) if ornate else lighten(primary, 0.25)
    bevel_bot = darken(primary, 0.45) if not muted else hex_rgba("#1e293b")

    for y in range(h):
        for x in range(badge_w):
            if (x == 0 or x == badge_w - 1) and (y == 0 or y == h - 1):
                continue
            is_border = (x == 0 or x == badge_w - 1 or y == 0 or y == h - 1)
            if is_border:
                if y == 0:
                    t = abs((x / max(1, badge_w - 1)) - 0.5) * 2.0
                    px[x, y] = blend(bevel_top, border_outer, 0.35 if ornate else 0.65) if t < 0.78 else border_outer
                elif y == h - 1:
                    px[x, y] = darken(border_outer, 0.65)
                else:
                    px[x, y] = darken(border_outer, 0.85)
            else:
                if y == 1:
                    px[x, y] = blend(bg_top, bevel_top, 0.28 if ornate else 0.15)
                elif y == h - 2:
                    px[x, y] = blend(bg_bot, bevel_bot, 0.30)
                else:
                    t = (y - 1) / max(1, h - 3)
                    px[x, y] = blend(bg_top, bg_bot, t)

    if ornate:
        glint = lighten(accent, 0.48)
        px[1, 1] = glint
        px[badge_w - 2, 1] = glint
        px[1, h - 2] = darken(accent, 0.70)
        px[badge_w - 2, h - 2] = darken(accent, 0.70)

    text_x = pad_l
    if icon_key:
        draw_micro_icon(
            img,
            x=pad_l - 1,
            y=2,
            icon_key=icon_key,
            primary=lighten(primary, 0.15),
            highlight=lighten(accent, 0.42),
            shade=darken(primary, 0.50),
        )
        text_x += icon_space

    # Crisp pure-white uppercase 5x7 bold glyphs with dark drop shadow
    fg = hex_rgba("#ffffff") if not muted else hex_rgba("#e2e8f0")
    shadow = (4, 6, 12, 250)
    draw_pixel_text(img, text_x, 2, label, fg, shadow)

    # Tiny alpha=2 pixel on far-right bottom corner keeps BitmapProvider right gap intact without visible artifact
    px[w - 1, h - 1] = (0, 0, 0, 2)

    # Upscale 2x nearest-neighbor so bitmap renders razor-sharp at compact height=9
    return img.resize((w * 2, h * 2), resample=Image.NEAREST)


def make_kingdom_emblem(kind: str, primary_hex: str, accent_hex: str) -> Image.Image:
    """11x11px pixel-art Kingdom Crest shield."""
    img = Image.new("RGBA", (11, 11), (0, 0, 0, 0))
    px = img.load()
    p = hex_rgba(primary_hex)
    a = hex_rgba(accent_hex)
    bg = darken(p, 0.22)
    border = lighten(a, 0.20)
    shade = darken(p, 0.50)

    shield_mask = [
        ".#########.",
        "###########",
        "###########",
        "###########",
        "###########",
        "###########",
        ".#########.",
        "..#######..",
        "...#####...",
        "....###....",
        ".....#.....",
    ]
    for y, row in enumerate(shield_mask):
        for x, ch in enumerate(row):
            if ch != "#":
                continue
            # Check edge
            edge = False
            for dx, dy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
                nx, ny = x + dx, y + dy
                if not (0 <= nx < 11 and 0 <= ny < 11) or shield_mask[ny][nx] != "#":
                    edge = True
                    break
            px[x, y] = border if (edge and y < 5) else (shade if edge else bg)

    # Inner motif
    motifs = {
        "zenithar": [
            ".....2.....",
            "....212....",
            "....212....",
            "...21212...",
            "...21212...",
            "....222....",
            ".....2.....",
        ],
        "solterra": [
            "....2.2....",
            "..2.111.2..",
            "...12221...",
            "..1222221..",
            "...12221...",
            "..2.111.2..",
            "....2.2....",
        ],
        "sylvamoor": [
            ".....2.....",
            "....212....",
            "...21212...",
            "...21212...",
            "....212....",
            ".....2.....",
            "....2......",
        ],
        "aetherion": [
            ".....2.....",
            ".....2.....",
            "...2.1.2...",
            "..2122212..",
            "...2.1.2...",
            ".....2.....",
            ".....2.....",
        ],
    }
    for ry, row in enumerate(motifs[kind]):
        for rx, ch in enumerate(row):
            if ch == "1":
                px[rx, ry + 1] = p
            elif ch == "2":
                px[rx, ry + 1] = lighten(a, 0.35)
    return img


def make_channel_pill(letter: str, hex_col: str) -> Image.Image:
    return make_rank_badge(letter, hex_col, hex_col, icon_key=None, ornate=False, muted=False)


def make_hud_icon(kind: str) -> Image.Image:
    img = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    px = img.load()
    if kind == "coin":
        pat = [
            "..22222..",
            ".2112212.",
            "212211112",
            "212112112",
            "212221112",
            "212111112",
            "211111312",
            ".2333332.",
            "..33333..",
        ]
        cols = {"1": hex_rgba("#f5c542"), "2": hex_rgba("#fef08a"), "3": hex_rgba("#b45309")}
    elif kind == "diamond":
        pat = [
            "....2....",
            "...222...",
            "..21212..",
            ".2122212.",
            "211222112",
            ".2111132.",
            "..21132..",
            "...232...",
            "....3....",
        ]
        cols = {"1": hex_rgba("#22d3ee"), "2": hex_rgba("#cffafe"), "3": hex_rgba("#0e7490")}
    elif kind == "star":
        pat = [
            "....2....",
            "....2....",
            "...212...",
            "..21212..",
            "221222122",
            "..21212..",
            "...212...",
            "....3....",
            "....3....",
        ]
        cols = {"1": hex_rgba("#f5c542"), "2": hex_rgba("#fef9c3"), "3": hex_rgba("#ca8a04")}
    else:  # online dot
        pat = [
            ".........",
            "...333...",
            "..31213..",
            ".3122213.",
            ".3122113.",
            ".3111113.",
            "..31113..",
            "...333...",
            ".........",
        ]
        cols = {"1": hex_rgba("#22c55e"), "2": hex_rgba("#bbf7d0"), "3": hex_rgba("#14532d")}
    for y, row in enumerate(pat):
        for x, ch in enumerate(row):
            if ch in cols:
                px[x, y] = cols[ch]
    return img


def make_gui_banner(title: str, accent_hex: str) -> Image.Image:
    """168x15px crisp Royal Civilization GUI title banner glyph with 5x7 bold letters."""
    w, h = 168, 15
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    accent = hex_rgba(accent_hex)
    gold = hex_rgba("#f5c542")
    bg_t = hex_rgba("#121724", 245)
    bg_b = hex_rgba("#0b0f18", 245)
    border = darken(gold, 0.72)

    for y in range(h):
        for x in range(w):
            if (x in (0, w - 1) and y in (0, h - 1)):
                continue
            if x == 0 or x == w - 1 or y == 0 or y == h - 1:
                px[x, y] = lighten(gold, 0.25) if y == 0 else border
            elif y == 1:
                px[x, y] = blend(bg_t, accent, 0.25)
            elif y == h - 2:
                px[x, y] = blend(bg_b, accent, 0.18)
            else:
                px[x, y] = blend(bg_t, bg_b, y / h)

    for cx in (6, w - 7):
        px[cx, 7] = lighten(gold, 0.4)
        for dx, dy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
            px[cx + dx, 7 + dy] = accent

    tw = measure_text(title)
    draw_pixel_text(img, (w - tw) // 2, 4, title, hex_rgba("#fef3c7"), hex_rgba("#090b10"))
    return img.resize((w * 2, h * 2), resample=Image.NEAREST)


# ==============================================================================
# 2. 16x16 PIXEL-ART CUSTOM ITEM TEXTURES (Fishing Rods, Baits, Fish, Crate Keys)
# ==============================================================================
def make_fishing_rod_tex(shaft_hex: str, wrap_hex: str, gem_hex: str, cast: bool = False) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    shaft = hex_rgba(shaft_hex)
    shaft_hi = lighten(shaft, 0.30)
    shaft_lo = darken(shaft, 0.62)
    wrap = hex_rgba(wrap_hex)
    gem = hex_rgba(gem_hex)
    gem_hi = lighten(gem, 0.45)
    line = hex_rgba("#e2e8f0", 220)
    hook = hex_rgba("#cbd5e1")

    # Diagonal ornate rod from bottom-left (2,13) to top-right (12,3)
    coords = [(2, 13), (3, 12), (4, 11), (5, 10), (6, 9), (7, 8), (8, 7), (9, 6), (10, 5), (11, 4), (12, 3)]
    for i, (x, y) in enumerate(coords):
        col = wrap if i in (1, 2, 6, 9) else (gem if i == 10 else shaft)
        px[x, y] = col
        if x + 1 < 16:
            px[x + 1, y] = shaft_lo if i not in (1, 2, 10) else darken(col, 0.65)
        if y - 1 >= 0 and i > 0:
            px[x, y - 1] = shaft_hi if i != 10 else gem_hi

    # Pommel gem + reel housing
    px[1, 14] = gem
    px[2, 14] = darken(gem, 0.6)
    px[4, 12] = gem_hi
    px[5, 12] = gem
    px[5, 11] = darken(gem, 0.65)

    # Fishing line & hook (hanging if not cast, short angled tip if cast)
    if not cast:
        for y in range(4, 12):
            px[13, y] = line
        px[13, 12] = hook
        px[12, 13] = hook
        px[11, 12] = gem_hi
    else:
        px[13, 2] = line
        px[14, 2] = line
    return img


def make_bait_tex(main_hex: str, glow_hex: str, shape: str) -> Image.Image:
    """
    Rich, unmistakable 16x16 pixel-art Fishing Bait icons (full slot silhouette with glass/metal
    rims, luminous core, and hook/cork details so baits pop clearly in /fishing & /fish bait GUIs).
    """
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    m = hex_rgba(main_hex)
    hi = lighten(hex_rgba(glow_hex), 0.30)
    lo = darken(m, 0.55)
    out = hex_rgba("#0f172a")
    cork = hex_rgba("#d97706")
    cork_hi = hex_rgba("#fcd34d")
    glass = hex_rgba("#e2e8f0", 230)
    gold = hex_rgba("#f5c542")

    if shape == "lure":
        # Vibrant Royal Bait Jar with glowing bait inside + cork stopper
        pat = [
            "......4444......",
            ".....465564.....",
            "......4444......",
            "....44777744....",
            "...4712221174...",
            "..471222211374..",
            "..471221111374..",
            "..471111211374..",
            "..471111113374..",
            "..473111133374..",
            "...4733333374...",
            "....44777744....",
            ".....488884.....",
            "......4444......",
            "................",
            "................",
        ]
    elif shape == "orb":
        # Mystic Ocean Master Pearl Lure cradled in golden filigree prongs
        pat = [
            "......4884......",
            ".....482284.....",
            "....48122184....",
            "...4812222184...",
            "..481222211184..",
            "..481221111384..",
            "..481111113384..",
            "..483111133384..",
            "...4833333384...",
            "....48833884....",
            ".....448844.....",
            "......4774......",
            ".....47..74.....",
            ".....44..44.....",
            "................",
            "................",
        ]
    else:  # shard / golden spinner lure with feather tail
        pat = [
            ".......44.......",
            "......4884......",
            ".....482284.....",
            "....48222184....",
            "...4822111184...",
            "..481211113384..",
            "...4811113384...",
            "....48113384....",
            ".....483384.....",
            "......4884......",
            ".....474474.....",
            "....47244274....",
            "...4724..4274...",
            "...444....444...",
            "................",
            "................",
        ]
    cols = {"1": m, "2": hi, "3": lo, "4": out, "5": cork, "6": cork_hi, "7": glass, "8": gold}
    for y, row in enumerate(pat):
        for x, ch in enumerate(row):
            if ch in cols:
                px[x, y] = cols[ch]
    return img


def make_fish_tex(body_hex: str, fin_hex: str, accent_hex: str) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    body = hex_rgba(body_hex)
    body_hi = lighten(body, 0.30)
    body_lo = darken(body, 0.60)
    fin = hex_rgba(fin_hex)
    acc = hex_rgba(accent_hex)
    eye = hex_rgba("#090b10")
    eye_hi = hex_rgba("#ffffff")

    pat = [
        "................",
        "................",
        ".......444......",
        "......44244.....",
        ".....222222.....",
        "..4.22111122....",
        ".442213111112...",
        ".4421111311562..",
        ".4421111111112..",
        "..4.331111333...",
        ".....333333.....",
        "......4434......",
        ".......44.......",
        "................",
        "................",
        "................",
    ]
    cols = {"1": body, "2": body_hi, "3": body_lo, "4": fin, "5": eye, "6": eye_hi}
    for y, row in enumerate(pat):
        for x, ch in enumerate(row):
            if ch in cols:
                px[x, y] = cols[ch]
    # Add dorsal shimmer
    px[7, 6] = acc
    px[9, 7] = acc
    return img


def make_crate_key_tex(metal_hex: str, gem_hex: str) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    m = hex_rgba(metal_hex)
    m_hi = lighten(m, 0.35)
    m_lo = darken(m, 0.55)
    g = hex_rgba(gem_hex)
    g_hi = lighten(g, 0.45)

    pat = [
        "................",
        ".........2222...",
        "........211112..",
        "........214512..",
        "........214412..",
        "........211113..",
        "........22333...",
        ".......213......",
        "......213.......",
        ".....213........",
        "....213.........",
        "...21332........",
        "..213.3.........",
        "..332........... ",
        "....3...........",
        "................",
    ]
    cols = {"1": m, "2": m_hi, "3": m_lo, "4": g, "5": g_hi}
    for y, row in enumerate(pat):
        for x, ch in enumerate(row[:16]):
            if ch in cols:
                px[x, y] = cols[ch]
    return img


# ==============================================================================
# 3. SYNTHESIZED OGG UI SOUND EFFECTS (Clean mono Vorbis, < 15 KB each)
# ==============================================================================
def synth_ogg(notes: List[Tuple[float, float, float]], out_ogg: Path):
    """Synthesizes clean gentle bell/chime tones to mono WAV then encodes OGG via ffmpeg."""
    sr = 22050
    total_dur = max(start + dur for _, start, dur in notes) + 0.05
    n_samples = int(sr * total_dur)
    buf = [0.0] * n_samples

    for freq, start, dur in notes:
        i0 = int(start * sr)
        n = int(dur * sr)
        for i in range(n):
            idx = i0 + i
            if idx >= n_samples:
                break
            t = i / sr
            # Soft attack + exponential chime decay
            env = min(1.0, t / 0.008) * math.exp(-t * (5.5 / max(0.05, dur)))
            # Fundamental + gentle harmonic overtone
            val = (0.72 * math.sin(2 * math.pi * freq * t) + 0.28 * math.sin(2 * math.pi * freq * 2.0 * t)) * env * 0.42
            buf[idx] += val

    peak = max((abs(v) for v in buf), default=1.0)
    scale = 0.85 / peak if peak > 0.85 else 1.0

    with tempfile.TemporaryDirectory() as td:
        wav_path = Path(td) / "tmp.wav"
        with wave.open(str(wav_path), "wb") as wf:
            wf.setnchannels(1)
            wf.setsampwidth(2)
            wf.setframerate(sr)
            frames = bytearray()
            for v in buf:
                s = max(-32767, min(32767, int(v * scale * 32767)))
                frames.extend(struct.pack("<h", s))
            wf.writeframes(bytes(frames))

        ffmpeg_bin = shutil.which("ffmpeg")
        if not ffmpeg_bin:
            raise RuntimeError("ffmpeg not found on PATH; required for OGG sound encoding.")
        subprocess.run(
            [ffmpeg_bin, "-y", "-loglevel", "error", "-i", str(wav_path), "-c:a", "libvorbis", "-q:a", "3", str(out_ogg)],
            check=True,
        )


# ==============================================================================
# 4. MASTER PACK ASSEMBLY
# ==============================================================================
RANK_SPECS = [
    # (key, unicode_hex, label, primary_hex, accent_hex, icon_key, ornate, muted)
    ("ancestor",  "\uE101", "ANCESTOR",  "#e53935", "#f5c542", "crown",    True,  False),
    ("architect", "\uE102", "ARCHITECT", "#a855f7", "#e9d5ff", "compass",  True,  False),
    ("overseer",  "\uE103", "OVERSEER",  "#f59e0b", "#fef08a", "eye",      True,  False),
    ("warden",    "\uE104", "WARDEN",    "#3b82f6", "#bfdbfe", "shield",   True,  False),
    ("herald",    "\uE105", "HERALD",    "#f43f5e", "#fecdd3", "banner",   True,  False),
    ("sions",     "\uE106", "SIONS",     "#22d3ee", "#f5c542", "crystal",  True,  False),
    ("emperor",   "\uE107", "EMPEROR",   "#ef4444", "#f5c542", "crown",    True,  False),
    ("sovereign", "\uE108", "SOVEREIGN", "#f59e0b", "#fde68a", "diadem",   True,  False),
    ("archon",    "\uE109", "ARCHON",    "#38bdf8", "#bae6fd", "star",     False, False),
    ("ascendant", "\uE10A", "ASCENDANT", "#34d399", "#a7f3d0", "laurel",   False, False),
    ("wanderer",  "\uE10B", "WANDERER",  "#64748b", "#94a3b8", None,       False, True),
]

KINGDOM_SPECS = [
    ("zenithar",  "\uE111", "#f5c542", "#fef08a"),
    ("solterra",  "\uE112", "#ef5350", "#fca5a5"),
    ("sylvamoor", "\uE113", "#2ecc71", "#a7f3d0"),
    ("aetherion", "\uE114", "#38bdf8", "#e0f2fe"),
]

CHANNEL_SPECS = [
    ("global",  "\uE121", "G", "#38bdf8"),
    ("kingdom", "\uE122", "K", "#f5c542"),
    ("staff",   "\uE123", "S", "#ef4444"),
]

HUD_SPECS = [
    ("coin",    "\uE131"),
    ("diamond", "\uE132"),
    ("star",    "\uE133"),
    ("online",  "\uE134"),
]

GUI_SPECS = [
    ("kingdom",    "\uE201", "KINGDOM HUB",    "#f5c542"),
    ("fishing",    "\uE202", "FISHING MARKET", "#38bdf8"),
    ("shop",       "\uE203", "ROYAL SHOP",     "#2ecc71"),
    ("battlepass", "\uE204", "BATTLEPASS",     "#a855f7"),
    ("crates",     "\uE205", "CRATES VAULT",   "#f59e0b"),
    ("cosmetics",  "\uE206", "COSMETICS",      "#f43f5e"),
]

ROD_SPECS = [
    # (cmd, tex_name, style, primary_shaft, belly_metal, fin_crystal, accent_wrap, glow)
    (1001, "rod_standard_autocatch", "steady",  "#8b5a2b", "#d97706", "#38bdf8", "#1e3a8a", "#bae6fd"),
    (1002, "rod_lucky_autocatch",    "lucky",   "#991b1b", "#f5c542", "#22c55e", "#78350f", "#fef08a"),
    (1003, "rod_trident",            "trident", "#0f766e", "#f59e0b", "#22d3ee", "#134e4a", "#67e8f9"),
    (1004, "rod_of_the_depths",      "depths",  "#1e1b4b", "#94a3b8", "#c084fc", "#4c1d95", "#e879f9"),
    (1005, "rod_destiny",            "destiny", "#e2e8f0", "#facc15", "#38bdf8", "#1e293b", "#fef9c3"),
    (1006, "rod_heavens",            "heavens", "#e0f2fe", "#f5c542", "#38bdf8", "#0284c7", "#ffffff"),
]

BAIT_SPECS = [
    # (vanilla_mat, cmd, tex_name, style, primary, glow, accent)
    ("string",           2001, "bait_starter",      "crate", "#b45309", "#f43f5e", "#92400e"),
    ("glow_berries",     2002, "bait_standard",     "jar",   "#0284c7", "#38bdf8", "#bae6fd"),
    ("prismarine_shard", 2003, "bait_expert",       "shard", "#0d9488", "#f5c542", "#5eead4"),
    ("heart_of_the_sea", 2004, "bait_ocean_master", "orb",   "#3b0764", "#e879f9", "#a855f7"),
]

# 10 Fisch-style 3D Cosmetic Bobbers (clay_ball CMD 2101..2110 — zero collision with rods/fish/baits/keys)
BOBBER_SPECS = [
    # (cmd, tex_name, style, primary, metal, crystal, accent, glow)
    (2101, "bobber_aqua_orb",      "aqua_orb",      "#0f172a", "#f5c542", "#22d3ee", "#1e3a8a", "#a5f3fc"),
    (2102, "bobber_clover_coin",   "clover_coin",   "#991b1b", "#f5c542", "#22c55e", "#78350f", "#fef08a"),
    (2103, "bobber_atlantean",     "atlantean",     "#0f766e", "#f59e0b", "#22d3ee", "#134e4a", "#67e8f9"),
    (2104, "bobber_ghost_lantern", "ghost_lantern", "#1e1b4b", "#94a3b8", "#c084fc", "#4c1d95", "#e879f9"),
    (2105, "bobber_halo_pearl",    "halo_pearl",    "#e2e8f0", "#facc15", "#38bdf8", "#1e293b", "#fef9c3"),
    (2106, "bobber_frost_star",    "frost_star",    "#e0f2fe", "#f5c542", "#38bdf8", "#0284c7", "#ffffff"),
    (2107, "bobber_black_hole",    "black_hole",    "#020617", "#f97316", "#a855f7", "#3b0764", "#fb923c"),
    (2108, "bobber_royal_crown",   "royal_crown",   "#7f1d1d", "#f5c542", "#22d3ee", "#991b1b", "#fef08a"),
    (2109, "bobber_sakura_lantern","sakura_lantern","#4a2511", "#f5c542", "#f472b6", "#3b1d0a", "#fbcfe8"),
    (2110, "bobber_golden_duck",   "golden_duck",   "#d97706", "#facc15", "#38bdf8", "#92400e", "#f97316"),
]

FISH_SPECS = [
    ("cod",              3001, "fish_golden_koi",       "#f5c542", "#fb923c", "#fef08a"),
    ("cod",              3002, "fish_abyssal_lantern",  "#1e3a8a", "#22d3ee", "#a5f3fc"),
    ("salmon",           3003, "fish_crimson_snapper",  "#ef4444", "#fb7185", "#fde68a"),
    ("salmon",           3004, "fish_celestial_arowana","#38bdf8", "#a855f7", "#e0f2fe"),
    ("tropical_fish",    3005, "fish_void_leviathan",   "#6d28d9", "#c084fc", "#f43f5e"),
    ("tropical_fish",    3006, "fish_sions_marlin",     "#06b6d4", "#f5c542", "#ffffff"),
    ("heart_of_the_sea", 3007, "fish_leviathan_core",   "#8b5cf6", "#ec4899", "#f5c542"),
    ("nautilus_shell",   3008, "fish_aetherion_koi",    "#38bdf8", "#ec4899", "#ffffff"),
]

KEY_SPECS = [
    (4001, "key_vote",      "#94a3b8", "#22c55e"),
    (4002, "key_common",    "#cbd5e1", "#94a3b8"),
    (4003, "key_rare",      "#38bdf8", "#0284c7"),
    (4004, "key_epic",      "#a855f7", "#e879f9"),
    (4005, "key_legendary", "#f5c542", "#ef4444"),
    (4006, "key_mythic",    "#22d3ee", "#f5c542"),
]


def img_to_png_bytes(img: Image.Image) -> bytes:
    bio = io.BytesIO()
    img.save(bio, format="PNG", optimize=True)
    return bio.getvalue()


def make_fishing_hook_entity_tex() -> Image.Image:
    """16x16 luminous golden-aqua custom bobber lure entity texture (replaces vanilla red-white bobber)."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    gold_hi = hex_rgba("#fef08a")
    gold = hex_rgba("#f5c542")
    aqua_hi = hex_rgba("#a5f3fc")
    aqua = hex_rgba("#22d3ee")
    cyan_mid = hex_rgba("#0284c7")
    navy_rim = hex_rgba("#0f172a")
    steel = hex_rgba("#e2e8f0")

    # Golden top eyelet loop
    for x in (7, 8):
        px[x, 1] = gold
        px[x, 2] = gold_hi

    # Luminous Aqua-Gold Orb Bobber (y=3..10, x=4..11)
    rows = [
        (3, 6, 9, navy_rim, gold_hi),
        (4, 5, 10, gold, aqua_hi),
        (5, 4, 11, navy_rim, aqua),
        (6, 4, 11, navy_rim, aqua),
        (7, 4, 11, navy_rim, cyan_mid),
        (8, 4, 11, navy_rim, gold),
        (9, 5, 10, navy_rim, gold_hi),
        (10, 6, 9, navy_rim, navy_rim),
    ]
    for y, x0, x1, edge_col, fill_col in rows:
        for x in range(x0, x1 + 1):
            is_edge = (x == x0 or x == x1 or y in (3, 10))
            px[x, y] = edge_col if is_edge else fill_col
    px[6, 5] = (255, 255, 255, 255)
    px[6, 6] = aqua_hi

    # Curved steel hook underneath
    for x, y in [(7, 11), (8, 11), (8, 12), (8, 13), (7, 14), (6, 14), (5, 13), (5, 12)]:
        px[x, y] = steel if y < 14 else gold_hi
    px[5, 11] = aqua_hi
    return img


def make_pack_icon() -> Image.Image:
    """64x64 crisp Apexsions pack.png emblem."""
    img = Image.new("RGBA", (64, 64), hex_rgba("#0b0f19"))
    d = ImageDraw.Draw(img)
    gold = hex_rgba("#f5c542")
    gold_hi = hex_rgba("#fef08a")
    gold_lo = hex_rgba("#92400e")
    cyan = hex_rgba("#22d3ee")
    d.rectangle([2, 2, 61, 61], outline=gold_lo, width=2)
    d.rectangle([5, 5, 58, 58], outline=gold, width=1)
    # Stylized 'A' Peak crest
    d.polygon([(32, 12), (50, 48), (42, 48), (32, 26), (22, 48), (14, 48)], fill=gold, outline=gold_hi)
    d.rectangle([24, 38, 40, 42], fill=gold_hi)
    # Peak crystal
    d.polygon([(32, 6), (36, 11), (32, 16), (28, 11)], fill=cyan)
    return img


def build_pack(out_zip: Path, preview_png: Path | None = None) -> dict:
    files: Dict[str, bytes] = {}
    font_providers: List[dict] = []

    # Negative space provider (standard Minecraft shift glyphs)
    font_providers.append({
        "type": "space",
        "advances": {
            "\uF801": -1,
            "\uF802": -2,
            "\uF804": -4,
            "\uF808": -8,
            "\uF809": -16,
            "\uF80A": -32,
            "\uF80B": -64,
            "\uF80C": -128,
            "\uF821": 1,
            "\uF822": 2,
            "\uF824": 4,
            "\uF828": 8,
        },
    })

    preview_items: List[Tuple[str, Image.Image]] = []

    # 1. Rank Badges (compact height=9, ascent=8 aligns cleanly with 9px chat lines without touching)
    for key, ch, label, p_hex, a_hex, icon, ornate, muted in RANK_SPECS:
        img = make_rank_badge(label, p_hex, a_hex, icon, ornate=ornate, muted=muted)
        tex_rel = f"apexsions:font/rank_{key}.png"
        files[f"assets/apexsions/textures/font/rank_{key}.png"] = img_to_png_bytes(img)
        font_providers.append({
            "type": "bitmap",
            "file": tex_rel,
            "ascent": 8,
            "height": 9,
            "chars": [ch],
        })
        preview_items.append((f"rank_{key}", img))

    # 2. Kingdom Emblems
    for key, ch, p_hex, a_hex in KINGDOM_SPECS:
        img = make_kingdom_emblem(key, p_hex, a_hex)
        tex_rel = f"apexsions:font/kingdom_{key}.png"
        files[f"assets/apexsions/textures/font/kingdom_{key}.png"] = img_to_png_bytes(img)
        font_providers.append({
            "type": "bitmap",
            "file": tex_rel,
            "ascent": 9,
            "height": 10,
            "chars": [ch],
        })
        preview_items.append((f"kingdom_{key}", img))

    # 3. Channel Pills
    for key, ch, letter, col_hex in CHANNEL_SPECS:
        img = make_channel_pill(letter, col_hex)
        tex_rel = f"apexsions:font/channel_{key}.png"
        files[f"assets/apexsions/textures/font/channel_{key}.png"] = img_to_png_bytes(img)
        font_providers.append({
            "type": "bitmap",
            "file": tex_rel,
            "ascent": 9,
            "height": 11,
            "chars": [ch],
        })
        preview_items.append((f"channel_{key}", img))

    # 4. HUD Icons
    for key, ch in HUD_SPECS:
        img = make_hud_icon(key)
        tex_rel = f"apexsions:font/hud_{key}.png"
        files[f"assets/apexsions/textures/font/hud_{key}.png"] = img_to_png_bytes(img)
        font_providers.append({
            "type": "bitmap",
            "file": tex_rel,
            "ascent": 8,
            "height": 9,
            "chars": [ch],
        })
        preview_items.append((f"hud_{key}", img))

    # 5. GUI Banners
    for key, ch, title, col_hex in GUI_SPECS:
        img = make_gui_banner(title, col_hex)
        tex_rel = f"apexsions:font/gui_{key}.png"
        files[f"assets/apexsions/textures/font/gui_{key}.png"] = img_to_png_bytes(img)
        font_providers.append({
            "type": "bitmap",
            "file": tex_rel,
            "ascent": 12,
            "height": 14,
            "chars": [ch],
        })
        preview_items.append((f"gui_{key}", img))

    font_json = json.dumps({"providers": font_providers}, indent=2, ensure_ascii=False).encode("utf-8")
    files["assets/minecraft/font/default.json"] = font_json
    files["assets/apexsions/font/default.json"] = font_json

    # 6. Custom 3D Item Models & 64x64 UV Textures
    # 6a. 6 Roblox Fisch-Inspired 3D Fishing Rods (idle + cast)
    rod_entries_modern = []
    rod_overrides_legacy = []
    for cmd, name, style, s_hex, metal_hex, crys_hex, w_hex, glow_hex in ROD_SPECS:
        atlas_bytes = m3d.build_atlas(name, s_hex, metal_hex, crys_hex, w_hex, glow_hex)
        files[f"assets/apexsions/textures/item/{name}.png"] = atlas_bytes
        files[f"assets/apexsions/textures/item/{name}_cast.png"] = atlas_bytes
        files[f"assets/apexsions/models/item/{name}.json"] = json.dumps(
            m3d.make_3d_rod_model(name, style, cast=False), indent=2
        ).encode("utf-8")
        files[f"assets/apexsions/models/item/{name}_cast.json"] = json.dumps(
            m3d.make_3d_rod_model(name, style, cast=True), indent=2
        ).encode("utf-8")
        rod_entries_modern.append({
            "threshold": cmd,
            "model": {
                "type": "minecraft:condition",
                "property": "minecraft:fishing_rod/cast",
                "on_true": {"type": "minecraft:model", "model": f"apexsions:item/{name}_cast"},
                "on_false": {"type": "minecraft:model", "model": f"apexsions:item/{name}"},
            },
        })
        rod_overrides_legacy.append({"predicate": {"custom_model_data": cmd}, "model": f"apexsions:item/{name}"})
        rod_overrides_legacy.append({"predicate": {"custom_model_data": cmd, "cast": 1}, "model": f"apexsions:item/{name}_cast"})
        preview_items.append((name, Image.open(io.BytesIO(atlas_bytes))))

    files["assets/minecraft/items/fishing_rod.json"] = json.dumps({
        "model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:custom_model_data",
            "fallback": {
                "type": "minecraft:condition",
                "property": "minecraft:fishing_rod/cast",
                "on_true": {"type": "minecraft:model", "model": "minecraft:item/fishing_rod_cast"},
                "on_false": {"type": "minecraft:model", "model": "minecraft:item/fishing_rod"},
            },
            "entries": rod_entries_modern,
        }
    }, indent=2).encode("utf-8")
    files["assets/minecraft/models/item/fishing_rod.json"] = json.dumps({
        "parent": "minecraft:item/handheld_rod",
        "textures": {"layer0": "minecraft:item/fishing_rod"},
        "overrides": [{"predicate": {"cast": 1}, "model": "minecraft:item/fishing_rod_cast"}] + rod_overrides_legacy,
    }, indent=2).encode("utf-8")

    by_material: Dict[str, List[Tuple[int, str]]] = {}

    # 6b. 3D Sculpted Baits
    for mat, cmd, name, style, p_hex, g_hex, a_hex in BAIT_SPECS:
        atlas_bytes = m3d.build_atlas(name, p_hex, "#fef3c7", g_hex, a_hex, g_hex)
        files[f"assets/apexsions/textures/item/{name}.png"] = atlas_bytes
        files[f"assets/apexsions/models/item/{name}.json"] = json.dumps(
            m3d.make_3d_bait_model(name, style), indent=2
        ).encode("utf-8")
        by_material.setdefault(mat, []).append((cmd, name))
        preview_items.append((name, Image.open(io.BytesIO(atlas_bytes))))

    # 6b2. 10 Sculpted 3D Fisch-Style Cosmetic Bobbers (clay_ball CMD 2101..2110)
    for cmd, name, style, p_hex, m_hex, c_hex, a_hex, g_hex in BOBBER_SPECS:
        atlas_bytes = m3d.build_atlas(name, p_hex, m_hex, c_hex, a_hex, g_hex)
        files[f"assets/apexsions/textures/item/{name}.png"] = atlas_bytes
        files[f"assets/apexsions/models/item/{name}.json"] = json.dumps(
            m3d.make_3d_bobber_model(name, style), indent=2
        ).encode("utf-8")
        by_material.setdefault("clay_ball", []).append((cmd, name))
        preview_items.append((name, Image.open(io.BytesIO(atlas_bytes))))

    # 6c. Fish
    for mat, cmd, name, b_hex, f_hex, a_hex in FISH_SPECS:
        img = make_fish_tex(b_hex, f_hex, a_hex)
        files[f"assets/apexsions/textures/item/{name}.png"] = img_to_png_bytes(img)
        files[f"assets/apexsions/models/item/{name}.json"] = json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"apexsions:item/{name}"},
        }, indent=2).encode("utf-8")
        by_material.setdefault(mat, []).append((cmd, name))
        preview_items.append((name, img))

    # 6d. Crate Keys (tripwire_hook)
    for cmd, name, m_hex, g_hex in KEY_SPECS:
        img = make_crate_key_tex(m_hex, g_hex)
        files[f"assets/apexsions/textures/item/{name}.png"] = img_to_png_bytes(img)
        files[f"assets/apexsions/models/item/{name}.json"] = json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"apexsions:item/{name}"},
        }, indent=2).encode("utf-8")
        by_material.setdefault("tripwire_hook", []).append((cmd, name))
        preview_items.append((name, img))

    for mat, entries in by_material.items():
        entries.sort(key=lambda x: x[0])
        files[f"assets/minecraft/items/{mat}.json"] = json.dumps({
            "model": {
                "type": "minecraft:range_dispatch",
                "property": "minecraft:custom_model_data",
                "fallback": {"type": "minecraft:model", "model": f"minecraft:item/{mat}"},
                "entries": [
                    {"threshold": cmd, "model": {"type": "minecraft:model", "model": f"apexsions:item/{name}"}}
                    for cmd, name in entries
                ],
            }
        }, indent=2).encode("utf-8")
        files[f"assets/minecraft/models/item/{mat}.json"] = json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"minecraft:item/{mat}"},
            "overrides": [
                {"predicate": {"custom_model_data": cmd}, "model": f"apexsions:item/{name}"}
                for cmd, name in entries
            ],
        }, indent=2).encode("utf-8")

    # 7. Synthesized UI Sound Effects (OGG mono)
    with tempfile.TemporaryDirectory() as td:
        td_path = Path(td)
        sound_defs = {
            "ui_click": [(880.0, 0.0, 0.06), (1318.5, 0.015, 0.055)],
            "ui_rank_up": [(523.25, 0.0, 0.16), (659.25, 0.09, 0.18), (783.99, 0.18, 0.22), (1046.5, 0.27, 0.28)],
            "ui_rare_catch": [(659.25, 0.0, 0.14), (987.77, 0.08, 0.18), (1318.5, 0.16, 0.25)],
        }
        for s_name, notes in sound_defs.items():
            ogg_p = td_path / f"{s_name}.ogg"
            synth_ogg(notes, ogg_p)
            files[f"assets/apexsions/sounds/ui/{s_name}.ogg"] = ogg_p.read_bytes()

    files["assets/apexsions/sounds.json"] = json.dumps({
        "ui.click": {"sounds": [{"name": "apexsions:ui/ui_click", "volume": 0.65}]},
        "ui.rank_up": {"sounds": [{"name": "apexsions:ui/ui_rank_up", "volume": 0.85}]},
        "ui.rare_catch": {"sounds": [{"name": "apexsions:ui/ui_rare_catch", "volume": 0.85}]},
    }, indent=2).encode("utf-8")

    hook_png = img_to_png_bytes(make_fishing_hook_entity_tex())
    # Dual-path bobber entity texture: 1.21.4..1.21.11 (entity/) AND 26.1..26.4+ (entity/fishing/)
    files["assets/minecraft/textures/entity/fishing_hook.png"] = hook_png
    files["assets/minecraft/textures/entity/fishing/fishing_hook.png"] = hook_png

    # 8. pack.mcmeta & pack.png (1.21.4 - 26.3+ dual compatibility)
    files["pack.mcmeta"] = json.dumps({
        "pack": {
            "pack_format": 46,
            "supported_formats": {"min_inclusive": 34, "max_inclusive": 99},
            "min_format": 34,
            "max_format": 99,
            "description": "§6§lAPEXSIONS §8· §7The Peak Civilizations",
        }
    }, indent=2, ensure_ascii=False).encode("utf-8")
    files["pack.png"] = img_to_png_bytes(make_pack_icon())

    # Write deterministic ZIP
    out_zip.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out_zip, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zf:
        for rel in sorted(files.keys()):
            zi = zipfile.ZipInfo(rel, date_time=(2026, 12, 11, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_DEFLATED
            zf.writestr(zi, files[rel])

    raw_zip = out_zip.read_bytes()
    sha1 = hashlib.sha1(raw_zip).hexdigest()

    # Optional crisp sprite-sheet preview
    if preview_png is not None:
        sheet = Image.new("RGBA", (1100, 1200), hex_rgba("#0d1117"))
        y_cursor = 14
        x_cursor = 14
        row_h = 0
        for name, im in preview_items:
            scale = 2 if im.height >= 20 else 4
            sw, sh = im.width * scale, im.height * scale
            if x_cursor + sw + 16 > sheet.width:
                x_cursor = 14
                y_cursor += row_h + 14
                row_h = 0
            if y_cursor + sh + 16 > sheet.height:
                new_sheet = Image.new("RGBA", (sheet.width, y_cursor + sh + 32), hex_rgba("#0d1117"))
                new_sheet.paste(sheet, (0, 0))
                sheet = new_sheet
            zoomed = im.resize((sw, sh), resample=Image.NEAREST)
            sheet.paste(zoomed, (x_cursor, y_cursor), zoomed)
            x_cursor += sw + 14
            row_h = max(row_h, sh)
        preview_png.parent.mkdir(parents=True, exist_ok=True)
        sheet.save(preview_png, format="PNG")

    return {
        "path": str(out_zip),
        "size_bytes": len(raw_zip),
        "sha1": sha1,
        "file_count": len(files),
        "glyph_count": len(RANK_SPECS) + len(KINGDOM_SPECS) + len(CHANNEL_SPECS) + len(HUD_SPECS) + len(GUI_SPECS),
        "item_textures": len(ROD_SPECS) * 2 + len(BAIT_SPECS) + len(BOBBER_SPECS) + len(FISH_SPECS) + len(KEY_SPECS),
    }


def main():
    parser = argparse.ArgumentParser(description="Build Apexsions Official Resource Pack")
    parser.add_argument("--out", default="dist/Apexsions-RP.zip", help="Output ZIP path")
    parser.add_argument("--preview", default=None, help="Optional 4x zoomed sprite-sheet preview PNG path")
    args = parser.parse_args()
    summary = build_pack(Path(args.out), Path(args.preview) if args.preview else None)
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
