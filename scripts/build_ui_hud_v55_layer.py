#!/usr/bin/env python3
"""
Apexsions Master Resource Pack V5.5 — Custom HUD & Painted Menus Layer Builder.

Generates all V5.5 pixel-art UI textures, dedicated `apexsions:ui_hud` font
(U+E400..U+E4FF + native Mojang space shifts U+F100..U+F118), non-destructive
`minecraft:default` additions (3 currency micro-icons + 16 chat emojis),
transparent `BossBar.Color.PINK` textures (so custom HUD bars float cleanly
without obscuring real red/purple/yellow boss health bars), and invisible GUI
filler item (`minecraft:paper` CMD 9901).

Can output:
  1. A tiny (<250 KB) delta overlay zip (`--delta-out`) for 20-second VPS merge
     onto the live V5.4 Master Resource Pack.
  2. A merged local zip when `--base-rp` is provided.
  3. A mandatory full visual QA verification sheet (`--preview-out`) rendering
     every generated panel, compass frame, ribbon banner, currency icon, and emoji.
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import math
import zipfile
from pathlib import Path
from typing import Dict, List, Optional, Tuple

from PIL import Image, ImageDraw

# ---------------------------------------------------------------------------
# Crisp 5x7 Pixel Bitmap Font (baked cleanly into painted headers & banners)
# ---------------------------------------------------------------------------
FONT_5X7: Dict[str, List[str]] = {
    "A": ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    "B": ["11110", "10001", "10001", "11110", "10001", "10001", "11110"],
    "C": ["01111", "10000", "10000", "10000", "10000", "10000", "01111"],
    "D": ["11110", "10001", "10001", "10001", "10001", "10001", "11110"],
    "E": ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
    "F": ["11111", "10000", "10000", "11110", "10000", "10000", "10000"],
    "G": ["01111", "10000", "10000", "10111", "10001", "10001", "01111"],
    "H": ["10001", "10001", "10001", "11111", "10001", "10001", "10001"],
    "I": ["111", "010", "010", "010", "010", "010", "111"],
    "J": ["00111", "00010", "00010", "00010", "10010", "10010", "01100"],
    "K": ["10001", "10010", "10100", "11000", "10100", "10010", "10001"],
    "L": ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    "M": ["10001", "11011", "10101", "10101", "10001", "10001", "10001"],
    "N": ["10001", "11001", "10101", "10011", "10001", "10001", "10001"],
    "O": ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    "P": ["11110", "10001", "10001", "11110", "10000", "10000", "10000"],
    "Q": ["01110", "10001", "10001", "10001", "10101", "10010", "01101"],
    "R": ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
    "S": ["01111", "10000", "10000", "01110", "00001", "00001", "11110"],
    "T": ["11111", "00100", "00100", "00100", "00100", "00100", "00100"],
    "U": ["10001", "10001", "10001", "10001", "10001", "10001", "01110"],
    "V": ["10001", "10001", "10001", "10001", "10001", "01010", "00100"],
    "W": ["10001", "10001", "10001", "10101", "10101", "11011", "10001"],
    "X": ["10001", "10001", "01010", "00100", "01010", "10001", "10001"],
    "Y": ["10001", "10001", "01010", "00100", "00100", "00100", "00100"],
    "Z": ["11111", "00001", "00010", "00100", "01000", "10000", "11111"],
    "0": ["01110", "10011", "10101", "10101", "11001", "10001", "01110"],
    "1": ["010", "110", "010", "010", "010", "010", "111"],
    "2": ["01110", "10001", "00001", "00110", "01000", "10000", "11111"],
    "3": ["11110", "00001", "00001", "01110", "00001", "00001", "11110"],
    "4": ["10010", "10010", "10010", "11111", "00010", "00010", "00010"],
    "5": ["11111", "10000", "11110", "00001", "00001", "10001", "01110"],
    "6": ["01110", "10000", "11110", "10001", "10001", "10001", "01110"],
    "7": ["11111", "00001", "00010", "00100", "01000", "01000", "01000"],
    "8": ["01110", "10001", "10001", "01110", "10001", "10001", "01110"],
    "9": ["01110", "10001", "10001", "01111", "00001", "00001", "01110"],
    ":": ["0", "1", "0", "0", "0", "1", "0"],
    ".": ["0", "0", "0", "0", "0", "0", "1"],
    "-": ["000", "000", "000", "111", "000", "000", "000"],
    "=": ["0000", "0000", "1111", "0000", "1111", "0000", "0000"],
    "/": ["0001", "0001", "0010", "0010", "0100", "1000", "1000"],
    "&": ["01100", "10010", "10100", "01000", "10101", "10010", "01101"],
    "!": ["1", "1", "1", "1", "1", "0", "1"],
    "·": ["0", "0", "0", "1", "0", "0", "0"],
    "✦": ["00100", "01110", "11111", "01110", "00100", "00000", "00000"],
    " ": ["000", "000", "000", "000", "000", "000", "000"],
}

SPACE_ADVANCES: Dict[str, int] = {
    "\uF100": -1,
    "\uF101": -2,
    "\uF102": -4,
    "\uF103": -8,
    "\uF104": -16,
    "\uF105": -32,
    "\uF106": -64,
    "\uF107": -128,
    "\uF108": -256,
    "\uF110": 1,
    "\uF111": 2,
    "\uF112": 4,
    "\uF113": 8,
    "\uF114": 16,
    "\uF115": 32,
    "\uF116": 64,
    "\uF117": 128,
    "\uF118": 256,
}


def blend_px(px, x: int, y: int, c: Tuple[int, int, int, int]) -> None:
    if c[3] >= 255:
        px[x, y] = c
        return
    if c[3] <= 0:
        return
    bg = px[x, y]
    a = c[3] / 255.0
    inv = 1.0 - a
    px[x, y] = (
        int(c[0] * a + bg[0] * inv),
        int(c[1] * a + bg[1] * inv),
        int(c[2] * a + bg[2] * inv),
        min(255, int(c[3] + bg[3] * inv)),
    )


def measure_px_text(text: str, scale: int = 1) -> int:
    w = 0
    for ch in text.upper():
        g = FONT_5X7.get(ch, FONT_5X7[" "])
        w += (len(g[0]) + 1) * scale
    return max(0, w - scale)


def draw_px_text(
    img: Image.Image,
    x: int,
    y: int,
    text: str,
    color: Tuple[int, int, int, int],
    scale: int = 1,
    shadow: Optional[Tuple[int, int, int, int]] = (14, 14, 20, 225),
    align: str = "left",
) -> None:
    tw = measure_px_text(text, scale)
    if align == "center":
        x = int(x - tw // 2)
    elif align == "right":
        x = int(x - tw)
    px = img.load()
    iw, ih = img.size
    cx = x
    for ch in text.upper():
        glyph = FONT_5X7.get(ch, FONT_5X7[" "])
        gw = len(glyph[0])
        if shadow is not None:
            for gy, row in enumerate(glyph):
                for gx, bit in enumerate(row):
                    if bit == "1":
                        for dy in range(scale):
                            for dx in range(scale):
                                tx, ty = cx + gx * scale + dx + scale, y + gy * scale + dy + scale
                                if 0 <= tx < iw and 0 <= ty < ih:
                                    blend_px(px, tx, ty, shadow)
        for gy, row in enumerate(glyph):
            for gx, bit in enumerate(row):
                if bit == "1":
                    for dy in range(scale):
                        for dx in range(scale):
                            tx, ty = cx + gx * scale + dx, y + gy * scale + dy
                            if 0 <= tx < iw and 0 <= ty < ih:
                                blend_px(px, tx, ty, color)
        cx += (gw + 1) * scale


def parse_sprite(rows: List[str], palette: Dict[str, Tuple[int, int, int, int]]) -> Image.Image:
    h = len(rows)
    w = max(len(r) for r in rows)
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = im.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in palette:
                px[x, y] = palette[ch]
    return im


def draw_bevel_box(
    d: ImageDraw.ImageDraw,
    box: Tuple[int, int, int, int],
    fill: Tuple[int, int, int, int],
    hi: Tuple[int, int, int, int],
    lo: Tuple[int, int, int, int],
    outline: Optional[Tuple[int, int, int, int]] = None,
) -> None:
    x0, y0, x1, y1 = box
    d.rectangle([x0, y0, x1, y1], fill=fill)
    d.line([(x0, y0), (x1, y0)], fill=hi)
    d.line([(x0, y0), (x0, y1)], fill=hi)
    d.line([(x0, y1), (x1, y1)], fill=lo)
    d.line([(x1, y0), (x1, y1)], fill=lo)
    if outline:
        d.rectangle([x0 - 1, y0 - 1, x1 + 1, y1 + 1], outline=outline)


def add_subtle_noise(img: Image.Image, box: Tuple[int, int, int, int], amp: int = 4) -> None:
    px = img.load()
    x0, y0, x1, y1 = box
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h = ((x * 73856093) ^ (y * 19349663)) & 0xFF
            delta = int(((h / 255.0) - 0.5) * 2 * amp)
            px[x, y] = (
                max(0, min(255, r + delta)),
                max(0, min(255, g + delta)),
                max(0, min(255, b + delta)),
                a,
            )


def draw_damask(img: Image.Image, box: Tuple[int, int, int, int], tint: Tuple[int, int, int, int]) -> None:
    px = img.load()
    x0, y0, x1, y1 = box
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if ((x + y) % 8 == 0) or ((x - y) % 8 == 0):
                blend_px(px, x, y, tint)


def draw_corner_filigree(d: ImageDraw.ImageDraw, w: int, h: int, gold: Tuple[int, int, int, int], hi: Tuple[int, int, int, int]) -> None:
    for cx, cy, sx, sy in [(2, 2, 1, 1), (w - 3, 2, -1, 1), (2, h - 3, 1, -1), (w - 3, h - 3, -1, -1)]:
        for i in range(7):
            d.point((cx + i * sx, cy), fill=gold)
            d.point((cx, cy + i * sy), fill=gold)
        d.point((cx + sx, cy + sy), fill=hi)
        d.point((cx + 2 * sx, cy + sy), fill=gold)
        d.point((cx + sx, cy + 2 * sy), fill=gold)


def draw_slot(
    img: Image.Image,
    col: int,
    row_y: int,
    bg: Tuple[int, int, int, int],
    rim_hi: Tuple[int, int, int, int],
    rim_lo: Tuple[int, int, int, int],
    glow: Optional[Tuple[int, int, int, int]] = None,
) -> None:
    d = ImageDraw.Draw(img)
    x0 = 7 + col * 18
    y0 = row_y
    x1 = x0 + 17
    y1 = y0 + 17
    if glow:
        d.rectangle([x0 - 1, y0 - 1, x1 + 1, y1 + 1], outline=glow)
    d.rectangle([x0, y0, x1, y1], fill=bg)
    d.line([(x0, y0), (x1, y0)], fill=rim_lo)
    d.line([(x0, y0), (x0, y1)], fill=rim_lo)
    d.line([(x0 + 1, y1), (x1, y1)], fill=rim_hi)
    d.line([(x1, y0 + 1), (x1, y1)], fill=rim_hi)


def draw_matching_player_inventory(
    img: Image.Image,
    rows: int,
    panel_bg: Tuple[int, int, int, int],
    slot_bg: Tuple[int, int, int, int],
    slot_hi: Tuple[int, int, int, int],
    slot_lo: Tuple[int, int, int, int],
    trim: Tuple[int, int, int, int],
    label_strip: Tuple[int, int, int, int],
) -> None:
    """
    Paints the lower Player Inventory (3x9) and Hotbar (1x9) aligned pixel-for-pixel
    with Minecraft's ChestMenu coordinates so ZERO ugly vanilla grey chest peeks out.
    Also paints a clean high-contrast nameplate strip behind vanilla's #404040 'Inventory' label!
    """
    d = ImageDraw.Draw(img)
    w = 176
    # Vanilla ChestMenu math:
    # rows=3 -> total H=166, inv_label_y=72, inv_y=84, hotbar_y=142
    # rows=5 -> total H=202, inv_label_y=108, inv_y=120, hotbar_y=178
    # rows=6 -> total H=222, inv_label_y=128, inv_y=138, hotbar_y=196
    i_offset = (rows - 4) * 18
    inv_y = 102 + i_offset  # 84 (3r), 120 (5r), 138 (6r)
    hotbar_y = 160 + i_offset  # 142 (3r), 178 (5r), 196 (6r)
    label_y = inv_y - 10  # Exact vanilla ContainerScreen inventoryLabelY = (114 + rows*18) - 94
    divider_y = 17 + rows * 18 + 1

    # Crisp horizontal metallic separator between custom top GUI and lower inventory tray
    d.line([(5, divider_y), (w - 6, divider_y)], fill=trim)
    d.line([(5, divider_y + 1), (w - 6, divider_y + 1)], fill=(10, 10, 14, 255))

    # Subtle recessed lower tray backdrop
    d.rectangle([5, divider_y + 2, w - 6, hotbar_y + 21], fill=panel_bg)

    # Clean dark recessed nameplate strip behind vanilla's 'Inventory' label (themed via lang override in V6.0)
    draw_bevel_box(d, (7, label_y - 1, 64, label_y + 8), (20, 26, 38, 255), (218, 174, 68, 150), (10, 12, 18, 255))

    # 3x9 Player Inventory Slots
    for r in range(3):
        for c in range(9):
            draw_slot(img, c, inv_y + r * 18, slot_bg, slot_hi, slot_lo)

    # 1x9 Hotbar Slots (slightly highlighted trim)
    for c in range(9):
        draw_slot(img, c, hotbar_y, slot_bg, trim, slot_lo)


def wrap_256(panel: Image.Image) -> Image.Image:
    """Places 176xH chest texture at (0, 0) inside a 256x256 RGBA canvas (height=256, ascent=13)."""
    out = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    out.paste(panel, (0, 0))
    return out


# ---------------------------------------------------------------------------
# 8 Full-Container Painted Chest Menus (Exact 1:1 Slot Alignment)
# ---------------------------------------------------------------------------
def build_emblems() -> Dict[str, Image.Image]:
    return {
        "zenithar": parse_sprite(
            [
                "......y......",
                "..y...y...y..",
                "...y.YYY.y...",
                "....YYWYY....",
                "...YYWWWYY...",
                "yy.YWWWWWYY.y",
                "...YYWWWYY...",
                "....YYWYY....",
                "...y.YYY.y...",
                "..y...y...y..",
                "......y......",
            ],
            {"y": (214, 154, 34, 255), "Y": (255, 218, 72, 255), "W": (255, 250, 198, 255)},
        ),
        "solterra": parse_sprite(
            [
                "......R......",
                ".....ROR.....",
                "....ROOOR....",
                "...ROOYOOR...",
                "..ROOYYYOOR..",
                "..ROYYWYYOR..",
                "..ROYYWYYOR..",
                "...ROYYYOR...",
                "....ROOOR....",
                ".....RRR.....",
                "......r......",
            ],
            {"r": (146, 24, 28, 255), "R": (236, 56, 48, 255), "O": (255, 134, 38, 255), "Y": (255, 224, 82, 255), "W": (255, 252, 214, 255)},
        ),
        "sylvamoor": parse_sprite(
            [
                "......C......",
                ".....CLC.....",
                "....CLWLC....",
                "...CLWWWLC...",
                "..CCLWcWLCC..",
                ".CLWWcCcWWLC.",
                "..CCLWcWLCC..",
                "...CCLLLCC...",
                "....CCCCC....",
                ".....cCc.....",
                "......c......",
            ],
            {"c": (36, 138, 196, 255), "C": (72, 204, 248, 255), "L": (152, 244, 255, 255), "W": (236, 255, 255, 255)},
        ),
        "fish": parse_sprite(
            [
                "....ooooo....",
                "..ooCCBBBoo..",
                ".oCCBBWWBBBo.",
                "oOCCBBWKWBBBo",
                "oOCCBBBBBBBBo",
                ".oOOCCCCCCBo.",
                "..ooOOOOOOo..",
                "....oooooo...",
            ],
            {"o": (16, 42, 74, 255), "C": (96, 238, 255, 255), "B": (34, 154, 224, 255), "O": (255, 166, 48, 255), "W": (255, 255, 255, 255), "K": (18, 24, 34, 255)},
        ),
    }


def make_menu_hub_27() -> Image.Image:
    w, h = 176, 168
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_bevel_box(d, (1, 1, w - 2, h - 2), (22, 22, 34, 255), (76, 70, 98, 255), (10, 10, 16, 255), (8, 8, 12, 255))
    draw_damask(img, (5, 5, w - 6, 70), (255, 214, 112, 14))
    add_subtle_noise(img, (3, 3, w - 4, h - 4), amp=3)
    d.rectangle([3, 3, w - 4, h - 4], outline=(196, 152, 48, 255))
    draw_corner_filigree(d, w, h, (246, 202, 74, 255), (255, 246, 178, 255))

    # Top Header Crest + Tagline
    draw_bevel_box(d, (20, 4, w - 21, 15), (38, 28, 52, 255), (252, 210, 82, 255), (124, 84, 20, 255))
    draw_px_text(img, w // 2, 6, "✦ APEXSIONS HUB ✦", (255, 228, 108, 255), scale=1, align="center")
    d.line([(10, 23), (18, 23)], fill=(176, 134, 44, 210))
    d.line([(w - 18, 23), (w - 10, 23)], fill=(176, 134, 44, 210))
    draw_px_text(img, w // 2, 20, "THE PEAK CIVILIZATIONS", (184, 168, 214, 215), scale=1, align="center")

    # Row 2: 7-slot Royal Bar (slots 10..16 => y=35)
    draw_bevel_box(d, (22, 32, w - 23, 55), (16, 16, 26, 255), (176, 134, 46, 255), (42, 32, 18, 255))
    for col in range(1, 8):
        glow = (255, 214, 72, 255) if col == 1 else ((86, 236, 132, 255) if col == 6 else None)
        draw_slot(img, col, 35, (28, 28, 42, 255), (104, 92, 128, 255), (12, 12, 18, 255), glow=glow)

    # Row 3 Utility Dock (slots 21, 22, 23 => y=53)
    d.line([(12, 61), (54, 61)], fill=(116, 92, 42, 200))
    d.line([(122, 61), (w - 12, 61)], fill=(116, 92, 42, 200))
    draw_bevel_box(d, (58, 51, 117, 71), (20, 22, 34, 255), (178, 138, 52, 255), (46, 36, 20, 255))
    for col in (3, 4, 5):
        draw_slot(img, col, 53, (28, 30, 42, 255), (96, 94, 118, 255), (14, 14, 20, 255))

    draw_matching_player_inventory(
        img, 3, (17, 17, 26, 255), (26, 26, 38, 255), (86, 78, 108, 255), (11, 11, 16, 255),
        (178, 138, 48, 255), (192, 184, 162, 255)
    )
    return wrap_256(img)


def make_menu_kingdom_45(emblems: Dict[str, Image.Image]) -> Image.Image:
    w, h = 176, 204
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_bevel_box(d, (1, 1, w - 2, h - 2), (20, 22, 32, 255), (72, 78, 102, 255), (10, 10, 16, 255), (8, 8, 12, 255))
    draw_damask(img, (12, 16, w - 13, 106), (196, 174, 126, 12))
    add_subtle_noise(img, (3, 3, w - 4, h - 4), amp=3)
    for px0 in (5, w - 13):
        draw_bevel_box(d, (px0, 16, px0 + 7, 105), (52, 56, 74, 255), (104, 112, 142, 255), (28, 30, 42, 255))
        d.rectangle([px0 - 1, 16, px0 + 8, 19], fill=(226, 184, 68, 255))
        d.rectangle([px0 - 1, 102, px0 + 8, 105], fill=(226, 184, 68, 255))
    d.rectangle([3, 3, w - 4, h - 4], outline=(194, 156, 62, 255))
    draw_corner_filigree(d, w, h, (242, 198, 78, 255), (255, 246, 176, 255))

    draw_bevel_box(d, (22, 4, w - 23, 14), (32, 28, 46, 255), (242, 202, 82, 255), (112, 82, 24, 255))
    draw_px_text(img, w // 2, 6, "PILIH KERAJAAN", (255, 228, 112, 255), scale=1, align="center")

    # 3 Tall Royal Banners centered over real slots 20 (col 2, row 2 => y=53), 22 (col 4), 24 (col 6)
    banners = [
        (2, "ZEN", "zenithar", (72, 52, 18, 255), (118, 86, 28, 255), (248, 206, 68, 255), (255, 232, 104, 255), 86),
        (4, "SOL", "solterra", (76, 22, 24, 255), (126, 36, 36, 255), (244, 84, 72, 255), (255, 142, 126, 255), 70),
        (6, "SYL", "sylvamoor", (18, 52, 76, 255), (30, 92, 130, 255), (92, 214, 248, 255), (154, 242, 255, 255), 86),
    ]
    for col, short_name, emb_key, body, hi, trim, tc, by1 in banners:
        cx = 7 + col * 18 + 9
        bx0, bx1, by0 = cx - 16, cx + 15, 20
        if by1 > 75:
            d.rectangle([bx0, by0, bx1, by1 - 6], fill=body)
            d.polygon([(bx0, by1 - 6), (bx0, by1), (cx, by1 - 7), (bx1, by1), (bx1, by1 - 6)], fill=body)
            d.line([(bx0, by1), (cx, by1 - 7), (bx1, by1)], fill=trim)
        else:
            d.rectangle([bx0, by0, bx1, by1], fill=body)
            d.line([(bx0, by1), (bx1, by1)], fill=trim)
        d.rectangle([bx0 + 4, by0 + 3, bx1 - 4, by0 + 17], fill=hi)
        d.rectangle([bx0 - 2, by0 - 2, bx1 + 2, by0], fill=trim)
        d.line([(bx0, by0), (bx0, by1)], fill=trim)
        d.line([(bx1, by0), (bx1, by1)], fill=trim)
        emb = emblems[emb_key]
        img.alpha_composite(emb, (cx - emb.width // 2, by0 + 5))
        draw_px_text(img, cx, by0 + 21, short_name, tc, scale=1, align="center")
        draw_slot(img, col, 53, (18, 20, 28, 255), trim, (10, 10, 16, 255), glow=trim)

    # Bottom Center Pedestal: Slot 31 (col 4, y=71) & Slot 40 (col 4, y=89)
    draw_bevel_box(d, (7 + 4 * 18 - 3, 70, 7 + 4 * 18 + 20, 107), (26, 28, 42, 255), (186, 152, 72, 255), (36, 32, 24, 255))
    draw_slot(img, 4, 71, (26, 32, 46, 255), (120, 204, 138, 255), (12, 16, 22, 255))
    draw_slot(img, 4, 89, (36, 24, 28, 255), (192, 84, 84, 255), (16, 10, 12, 255))
    draw_px_text(img, 43, 94, "TIMUR", (248, 214, 96, 225), scale=1, align="center")
    draw_px_text(img, 133, 94, "BARAT", (128, 226, 255, 225), scale=1, align="center")

    draw_matching_player_inventory(
        img, 5, (16, 18, 28, 255), (26, 28, 40, 255), (84, 92, 118, 255), (10, 12, 18, 255),
        (182, 148, 62, 255), (194, 188, 170, 255)
    )
    return wrap_256(img)


def make_menu_daily_27() -> Image.Image:
    w, h = 176, 168
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_bevel_box(d, (1, 1, w - 2, h - 2), (76, 48, 26, 255), (138, 92, 50, 255), (42, 24, 12, 255), (26, 14, 8, 255))
    add_subtle_noise(img, (2, 2, w - 3, h - 3), amp=5)
    draw_bevel_box(d, (5, 14, w - 6, 71), (214, 188, 138, 255), (242, 222, 178, 255), (154, 124, 78, 255))
    add_subtle_noise(img, (6, 15, w - 7, 70), amp=4)
    for sx in range(8, w - 8, 4):
        d.point((sx, 16), fill=(168, 136, 86, 255))
    for rx, ry in [(4, 4), (w - 5, 4), (4, h - 5), (w - 5, h - 5)]:
        d.rectangle([rx - 1, ry - 1, rx + 1, ry + 1], fill=(246, 202, 74, 255))

    draw_px_text(img, 10, 5, "HADIAH HARIAN", (255, 228, 116, 255), scale=1)
    draw_px_text(img, w - 10, 5, "7 HARI", (248, 214, 142, 255), scale=1, align="right")

    # Slot 4 (col 4, y=17): Brass Clock Medallion
    d.line([(46, 25), (76, 25)], fill=(164, 126, 68, 255))
    d.line([(100, 25), (130, 25)], fill=(164, 126, 68, 255))
    draw_bevel_box(d, (7 + 4 * 18 - 2, 16, 7 + 4 * 18 + 19, 36), (92, 58, 24, 255), (252, 212, 82, 255), (54, 32, 12, 255))
    draw_slot(img, 4, 17, (66, 44, 22, 255), (242, 198, 86, 255), (36, 22, 10, 255))

    # Row 2: 7 Days (slots 10..16 => y=35)
    for idx in range(7):
        col = idx + 1
        if idx < 6:
            lx = 7 + col * 18 + 17
            d.line([(lx, 44), (lx + 1, 44)], fill=(154, 116, 58, 255))
        if idx == 6:
            draw_slot(img, col, 35, (118, 66, 22, 255), (255, 232, 108, 255), (68, 34, 10, 255), glow=(255, 196, 42, 255))
        else:
            draw_slot(img, col, 35, (186, 160, 114, 255), (226, 206, 164, 255), (128, 102, 64, 255))

    # Row 3 Slot 22 (col 4, y=53): Claim Emerald Ribbon
    draw_bevel_box(d, (38, 53, 137, 70), (34, 96, 52, 255), (104, 234, 138, 255), (18, 54, 28, 255))
    draw_slot(img, 4, 53, (22, 70, 36, 255), (132, 248, 158, 255), (12, 40, 20, 255), glow=(132, 248, 158, 255))
    draw_px_text(img, 58, 58, "KLAIM", (226, 255, 232, 255), scale=1, align="center")
    draw_px_text(img, 118, 58, "STREAK", (255, 236, 128, 255), scale=1, align="center")

    draw_matching_player_inventory(
        img, 3, (62, 38, 20, 255), (84, 54, 30, 255), (146, 102, 58, 255), (42, 24, 12, 255),
        (216, 174, 72, 255), (222, 198, 152, 255)
    )
    return wrap_256(img)


def make_menu_scales_45(emblems: Dict[str, Image.Image]) -> Image.Image:
    w, h = 176, 204
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_bevel_box(d, (1, 1, w - 2, h - 2), (96, 62, 34, 255), (150, 102, 56, 255), (54, 32, 16, 255), (28, 16, 8, 255))
    add_subtle_noise(img, (2, 2, w - 3, h - 3), amp=6)
    draw_bevel_box(d, (5, 15, w - 6, 106), (18, 48, 76, 255), (12, 32, 54, 255), (42, 112, 158, 255))
    for y in range(17, 105):
        t = (y - 17) / 88.0
        col = (int(22 - 10 * t), int(64 - 28 * t), int(102 - 36 * t), 255)
        d.line([(6, y), (w - 7, y)], fill=col)
    for x in range(6, w - 6):
        wy = 22 + int(round(math.sin(x * 0.24) * 1.4))
        d.point((x, wy), fill=(82, 192, 238, 190))

    # Wooden pier pilings & warm lanterns
    for px0 in (7, w - 13):
        draw_bevel_box(d, (px0, 26, px0 + 5, 88), (86, 54, 28, 255), (126, 84, 46, 255), (46, 28, 14, 255))
        lx = px0 + (7 if px0 < 20 else -3)
        d.rectangle([lx, 30, lx + 2, 34], fill=(255, 214, 78, 255))
        d.point((lx + 1, 32), fill=(255, 252, 210, 255))
    for rx, ry in [(3, 3), (w - 4, 3), (3, h - 4), (w - 4, h - 4)]:
        d.rectangle([rx - 1, ry - 1, rx + 1, ry + 1], fill=(246, 202, 74, 255))

    draw_bevel_box(d, (26, 4, w - 27, 14), (62, 38, 18, 255), (242, 198, 78, 255), (38, 22, 10, 255))
    draw_px_text(img, w // 2, 6, "TIMBANGAN IKAN", (255, 232, 134, 255), scale=1, align="center")

    # Leaping fish flanking center pedestal
    lf = emblems["fish"]
    rf = lf.transpose(Image.FLIP_LEFT_RIGHT)
    img.alpha_composite(lf, (38, 29))
    img.alpha_composite(rf, (125, 29))

    # Brass Scale Beam + rail at y=58
    cx = 7 + 4 * 18 + 9
    d.line([(cx - 32, 43), (cx + 32, 43)], fill=(238, 192, 68, 255), width=2)
    d.line([(cx, 54), (cx, 58)], fill=(238, 192, 68, 255), width=2)
    d.line([(7 + 1 * 18 + 9, 58), (7 + 7 * 18 + 9, 58)], fill=(214, 168, 56, 255), width=2)

    # Slot 13 Center Fish Pedestal (col 4, y=35)
    draw_bevel_box(d, (cx - 12, 32, cx + 11, 55), (56, 36, 18, 255), (252, 216, 92, 255), (34, 20, 10, 255))
    draw_slot(img, 4, 35, (14, 34, 56, 255), (102, 214, 248, 255), (8, 18, 32, 255), glow=(255, 216, 82, 255))

    # 4 Risk Tiers (Slots 28, 30, 32, 34 => cols 1, 3, 5, 7, y=71)
    for col, mult, glow in [
        (1, "1.4X", (88, 242, 134, 255)),
        (3, "1.8X", (255, 224, 86, 255)),
        (5, "2.5X", (255, 148, 62, 255)),
        (7, "4.0X", (255, 86, 102, 255)),
    ]:
        px_c = 7 + col * 18 + 9
        d.line([(px_c, 58), (px_c, 71)], fill=glow, width=2)
        d.rectangle([px_c - 11, 60, px_c + 11, 69], fill=(10, 24, 42, 245), outline=glow)
        draw_px_text(img, px_c, 62, mult, glow, scale=1, align="center", shadow=None)
        draw_slot(img, col, 71, (16, 32, 52, 255), glow, (8, 16, 28, 255), glow=glow)

    # Bottom wooden dock bar (Slots 36, 40, 44 => cols 0, 4, 8, y=89)
    draw_bevel_box(d, (5, 88, w - 6, 106), (68, 44, 24, 255), (122, 82, 44, 255), (38, 22, 10, 255))
    for col in (0, 4, 8):
        draw_slot(img, col, 89, (44, 28, 16, 255), (146, 104, 58, 255), (24, 14, 8, 255))

    draw_matching_player_inventory(
        img, 5, (14, 34, 54, 255), (20, 46, 72, 255), (72, 142, 184, 255), (8, 20, 34, 255),
        (214, 168, 66, 255), (178, 208, 226, 255)
    )
    return wrap_256(img)


def make_menu_cosmetics_54() -> Image.Image:
    w, h = 176, 222
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_bevel_box(d, (1, 1, w - 2, h - 2), (20, 18, 32, 255), (86, 64, 134, 255), (10, 8, 18, 255), (8, 6, 14, 255))
    draw_damask(img, (5, 16, w - 6, 125), (178, 128, 255, 14))
    add_subtle_noise(img, (3, 3, w - 4, h - 4), amp=3)
    d.rectangle([3, 3, w - 4, h - 4], outline=(152, 104, 238, 255))
    draw_corner_filigree(d, w, h, (198, 136, 255, 255), (240, 212, 255, 255))

    draw_bevel_box(d, (20, 4, w - 21, 14), (34, 24, 54, 255), (198, 138, 255, 255), (84, 48, 136, 255))
    draw_px_text(img, w // 2, 6, "LEMARI KOSMETIK 3D", (238, 208, 255, 255), scale=1, align="center")

    # Row 1: 6 Tabs (cols 1,2,3, 5,6,7) + Slot 4 Loadout Avatar (y=17)
    for col in (1, 2, 3, 5, 6, 7):
        draw_slot(img, col, 17, (30, 26, 48, 255), (126, 98, 178, 255), (16, 12, 28, 255))
    draw_slot(img, 4, 17, (44, 30, 74, 255), (236, 186, 255, 255), (22, 14, 42, 255), glow=(214, 142, 255, 255))

    draw_px_text(img, w // 2, 39, "✦ KOLEKSI KOSMETIK ✦", (248, 214, 112, 235), scale=1, align="center")

    # Velvet Showcase Frame (Rows 3 & 4 => y=53 and y=71, cols 1..7)
    draw_bevel_box(d, (21, 49, w - 22, 92), (14, 12, 24, 255), (136, 94, 208, 255), (38, 24, 68, 255))
    for ry in (53, 71):
        for col in range(1, 8):
            draw_slot(img, col, ry, (24, 20, 38, 255), (96, 80, 140, 255), (12, 10, 20, 255))

    # Row 6 Footer (y=107, cols 1, 3, 5, 7)
    draw_bevel_box(d, (20, 104, w - 21, 124), (26, 22, 42, 255), (126, 94, 184, 255), (14, 10, 24, 255))
    for col in (1, 3, 5, 7):
        draw_slot(img, col, 107, (32, 26, 52, 255), (118, 96, 166, 255), (16, 12, 26, 255))

    draw_matching_player_inventory(
        img, 6, (16, 14, 26, 255), (24, 20, 38, 255), (96, 78, 138, 255), (10, 8, 18, 255),
        (166, 118, 238, 255), (204, 192, 226, 255)
    )
    return wrap_256(img)


def make_menu_battlepass_45() -> Image.Image:
    w, h = 176, 204
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_bevel_box(d, (1, 1, w - 2, h - 2), (26, 16, 40, 255), (128, 86, 174, 255), (14, 8, 24, 255), (10, 6, 16, 255))
    draw_damask(img, (12, 15, w - 13, 105), (242, 196, 86, 14))
    add_subtle_noise(img, (3, 3, w - 4, h - 4), amp=3)
    for px0 in (4, w - 12):
        draw_bevel_box(d, (px0, 15, px0 + 7, 105), (156, 112, 34, 255), (252, 214, 88, 255), (86, 56, 14, 255))
    d.rectangle([3, 3, w - 4, h - 4], outline=(232, 182, 58, 255))
    draw_corner_filigree(d, w, h, (252, 214, 78, 255), (255, 248, 186, 255))

    draw_bevel_box(d, (20, 4, w - 21, 14), (56, 28, 86, 255), (252, 214, 78, 255), (118, 78, 20, 255))
    draw_px_text(img, w // 2, 6, "APEXSIONS BATTLEPASS", (255, 228, 108, 255), scale=1, align="center")

    cx = 7 + 4 * 18 + 9
    d.line([(7 + 1 * 18 + 9, 62), (7 + 7 * 18 + 9, 62)], fill=(196, 148, 52, 195), width=1)
    d.line([(cx, 53), (cx, 72)], fill=(196, 148, 52, 195), width=1)

    # Slot 13 Hero Medallion (col 4, y=35)
    draw_bevel_box(d, (cx - 32, 32, cx + 31, 52), (48, 26, 78, 255), (252, 214, 82, 255), (96, 62, 18, 255))
    draw_slot(img, 4, 35, (32, 18, 54, 255), (255, 224, 96, 255), (16, 10, 30, 255), glow=(255, 214, 72, 255))
    draw_px_text(img, cx - 22, 39, "S1", (255, 226, 98, 255), scale=1, align="center")
    draw_px_text(img, cx + 22, 39, "BP", (166, 242, 255, 255), scale=1, align="center")

    # Row 3 Guild Pedestals (Slots 19, 21, 23, 25 => cols 1, 3, 5, 7, y=53)
    for col, glow in [
        (1, (112, 234, 255, 255)),
        (3, (104, 242, 134, 255)),
        (5, (255, 118, 118, 255)),
        (7, (255, 214, 84, 255)),
    ]:
        draw_slot(img, col, 53, (36, 22, 58, 255), glow, (18, 10, 30, 255), glow=glow)

    # Slot 31 Leaderboard (y=71) & Slot 40 Close (y=89)
    draw_slot(img, 4, 71, (46, 30, 68, 255), (255, 222, 88, 255), (22, 12, 34, 255), glow=(255, 216, 78, 255))
    draw_slot(img, 4, 89, (46, 20, 32, 255), (218, 86, 86, 255), (22, 10, 14, 255))

    draw_matching_player_inventory(
        img, 5, (20, 12, 32, 255), (30, 18, 48, 255), (112, 78, 154, 255), (12, 6, 20, 255),
        (216, 172, 58, 255), (214, 198, 224, 255)
    )
    return wrap_256(img)


def make_menu_hud_27() -> Image.Image:
    w, h = 176, 168
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_bevel_box(d, (1, 1, w - 2, h - 2), (18, 24, 36, 255), (72, 124, 178, 255), (10, 12, 20, 255), (8, 10, 16, 255))
    draw_damask(img, (5, 16, w - 6, 70), (96, 196, 255, 14))
    add_subtle_noise(img, (3, 3, w - 4, h - 4), amp=3)
    d.rectangle([3, 3, w - 4, h - 4], outline=(86, 186, 238, 255))
    draw_corner_filigree(d, w, h, (112, 216, 255, 255), (212, 246, 255, 255))

    draw_bevel_box(d, (24, 4, w - 25, 14), (24, 36, 56, 255), (96, 212, 255, 255), (32, 74, 114, 255))
    draw_px_text(img, w // 2, 6, "PENGATURAN HUD", (166, 238, 255, 255), scale=1, align="center")
    draw_px_text(img, w // 2, 21, "KLIK UNTUK NYALA / MATI", (142, 186, 222, 220), scale=1, align="center")

    # Row 2: 6 Toggles (slots 10..15) + Close (slot 16) => y=35
    draw_bevel_box(d, (22, 32, w - 23, 55), (14, 18, 30, 255), (82, 162, 218, 255), (18, 28, 44, 255))
    for col in range(1, 8):
        draw_slot(img, col, 35, (24, 30, 46, 255), (88, 142, 188, 255), (12, 16, 24, 255))
    draw_px_text(img, w // 2, 60, "TERSIMPAN OTOMATIS", (142, 186, 222, 220), scale=1, align="center")

    draw_matching_player_inventory(
        img, 3, (14, 18, 28, 255), (22, 28, 42, 255), (72, 114, 152, 255), (10, 12, 20, 255),
        (86, 178, 232, 255), (182, 208, 228, 255)
    )
    return wrap_256(img)


def make_menu_emoji_27() -> Image.Image:
    w, h = 176, 168
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_bevel_box(d, (1, 1, w - 2, h - 2), (24, 20, 38, 255), (128, 92, 184, 255), (12, 10, 20, 255), (8, 6, 14, 255))
    draw_damask(img, (5, 16, w - 6, 70), (214, 156, 255, 14))
    d.rectangle([3, 3, w - 4, h - 4], outline=(188, 126, 248, 255))
    draw_corner_filigree(d, w, h, (232, 178, 255, 255), (255, 234, 255, 255))

    draw_bevel_box(d, (22, 4, w - 23, 14), (42, 24, 64, 255), (218, 156, 255, 255), (96, 52, 142, 255))
    draw_px_text(img, w // 2, 6, "PALET EMOJI CHAT", (244, 214, 255, 255), scale=1, align="center")

    # 16 Emoji slots across Rows 1 & 2 (cols 0..7, y=17 & y=35) + Close at slot 22 (col 4, y=53)
    for ry in (17, 35):
        for col in range(0, 8):
            draw_slot(img, col, ry, (30, 24, 48, 255), (126, 94, 176, 255), (14, 10, 24, 255))
    draw_slot(img, 8, 17, (36, 28, 56, 255), (248, 210, 86, 255), (16, 12, 28, 255))
    draw_slot(img, 8, 35, (36, 28, 56, 255), (248, 210, 86, 255), (16, 12, 28, 255))
    draw_slot(img, 4, 53, (44, 22, 32, 255), (218, 86, 86, 255), (18, 10, 14, 255))
    draw_px_text(img, 36, 59, "KLIK", (214, 186, 244, 225), scale=1, align="center")
    draw_px_text(img, 140, 59, "CHAT", (214, 186, 244, 225), scale=1, align="center")

    draw_matching_player_inventory(
        img, 3, (18, 14, 30, 255), (28, 22, 44, 255), (108, 84, 152, 255), (10, 8, 18, 255),
        (182, 126, 238, 255), (208, 194, 228, 255)
    )
    return wrap_256(img)


# ---------------------------------------------------------------------------
# 16 Smooth Pre-Rendered RPG Compass Frames (136x18 px, U+E410..U+E41F)
# ---------------------------------------------------------------------------
def build_compass_frames() -> List[Tuple[str, Image.Image]]:
    """
    16 compass headings (0 = N, 1 = NNE, 2 = NE, ..., 15 = NNW).
    Fixed width 136x18 px guarantees ZERO horizontal jitter when player turns head!
    """
    labels = ["N", "·", "NE", "·", "E", "·", "SE", "·", "S", "·", "SW", "·", "W", "·", "NW", "·"]
    frames: List[Tuple[str, Image.Image]] = []
    w, h = 136, 18
    cx = w // 2
    step_px = 26  # pixels between each 22.5-degree tick

    for idx in range(16):
        img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        draw_bevel_box(d, (1, 2, w - 2, h - 3), (14, 16, 26, 236), (236, 192, 72, 255), (96, 68, 18, 255), (8, 8, 14, 255))

        # Draw visible ticks within [-2, +2] steps around current heading
        for offset in (-2, -1, 0, 1, 2):
            ti = (idx + offset) % 16
            lbl = labels[ti]
            tx = cx + offset * step_px
            if lbl == "·":
                d.line([(tx, 7), (tx, 10)], fill=(122, 136, 166, 255))
            else:
                if offset == 0:
                    col = (255, 228, 82, 255)
                elif len(lbl) == 1:
                    col = (224, 234, 252, 255)
                else:
                    col = (168, 182, 210, 255)
                draw_px_text(img, tx, 5, lbl, col, scale=1, align="center")

        # Golden center reticle markers top & bottom
        d.polygon([(cx - 3, 0), (cx + 3, 0), (cx, 3)], fill=(255, 232, 92, 255))
        d.polygon([(cx - 3, h - 1), (cx + 3, h - 1), (cx, h - 4)], fill=(255, 232, 92, 255))
        frames.append((f"hud/compass_{idx:02d}.png", img))
    return frames


# ---------------------------------------------------------------------------
# 5 HUD Micro-Icons (11x11) + 3 Currency Micro-Icons (9x9)
# ---------------------------------------------------------------------------
def build_hud_icons() -> Dict[str, Image.Image]:
    icons: Dict[str, Image.Image] = {}
    icons["hud/icon_sun.png"] = parse_sprite(
        [
            ".....y.....",
            "..y..y..y..",
            "...yYYYy...",
            "..yYWWWYy..",
            "yyYWWWWWYyy",
            "..yYWWWYy..",
            "...yYYYy...",
            "..y..y..y..",
            ".....y.....",
            "...........",
            "...........",
        ],
        {"y": (244, 168, 36, 255), "Y": (255, 218, 72, 255), "W": (255, 252, 198, 255)},
    )
    icons["hud/icon_moon.png"] = parse_sprite(
        [
            "....oooo...",
            "..ooCCCCo..",
            ".oCCWWWoo..",
            ".oCWWoo....",
            "oCWWo......",
            "oCWWo......",
            ".oCWWoo....",
            ".oCCWWWoo..",
            "..ooCCCCo..",
            "....oooo...",
            "...........",
        ],
        {"o": (32, 46, 86, 255), "C": (146, 206, 255, 255), "W": (232, 246, 255, 255)},
    )
    icons["hud/icon_rain.png"] = parse_sprite(
        [
            "...ooooo...",
            "..oGGGGGo..",
            ".oGGGGGGo..",
            "oGGGGGGGGo.",
            ".oooooooo..",
            "..C..C..C..",
            ".C..C..C...",
            "....C..C...",
            "..C....C...",
            "...........",
            "...........",
        ],
        {"o": (46, 56, 74, 255), "G": (176, 192, 216, 255), "C": (82, 196, 255, 255)},
    )
    icons["hud/icon_storm.png"] = parse_sprite(
        [
            "...ooooo...",
            "..odddddo..",
            ".oddddddo..",
            "oddddddddo.",
            ".oooooooo..",
            "....YYY....",
            "...YYY.....",
            "....YYY....",
            "...YY......",
            "..Y........",
            "...........",
        ],
        {"o": (26, 30, 44, 255), "d": (92, 102, 128, 255), "Y": (255, 224, 72, 255)},
    )
    icons["hud/icon_crest.png"] = parse_sprite(
        [
            "....ooo....",
            "...oYYYo...",
            "..oYWWYo...",
            ".oYCCCCYo..",
            "oYCCWWCCYo.",
            "oYCCWWCCYo.",
            ".oYCCCCYo..",
            "..oYYYYo...",
            "...oooo....",
            "...........",
            "...........",
        ],
        {"o": (62, 42, 12, 255), "Y": (255, 214, 72, 255), "C": (118, 226, 255, 255), "W": (248, 252, 255, 255)},
    )
    # 3 Currency Micro-Icons (9x9)
    icons["hud/cur_rupiah.png"] = parse_sprite(
        [
            "..ooooo..",
            ".oYYYYYo.",
            "oYLLyYYYo",
            "oYLyYyYYo",
            "oYLLyYYYo",
            "oYLyYyYYo",
            "oYyyYYyyo",
            ".oyyyyyo.",
            "..ooooo..",
        ],
        {"o": (88, 52, 8, 255), "Y": (255, 212, 58, 255), "L": (255, 246, 178, 255), "y": (204, 138, 18, 255)},
    )
    icons["hud/cur_diamond.png"] = parse_sprite(
        [
            "..ooooo..",
            ".oLLCCCo.",
            "oLLWWCCCo",
            "oLCCddCCo",
            ".oCCdddCo",
            "..oCddCo.",
            "...oCCo..",
            "....oo...",
            ".........",
        ],
        {"o": (12, 62, 88, 255), "W": (235, 255, 255, 255), "L": (146, 248, 255, 255), "C": (48, 212, 242, 255), "d": (22, 136, 178, 255)},
    )
    icons["hud/cur_entropy.png"] = parse_sprite(
        [
            "...ooo...",
            "..oPLPo..",
            ".oPWWPPo.",
            "oPPWPPPdo",
            "oPPPPPddo",
            ".oPPPddo.",
            "..oPddo..",
            "...ooo...",
            ".........",
        ],
        {"o": (46, 14, 78, 255), "W": (252, 224, 255, 255), "L": (232, 162, 255, 255), "P": (182, 86, 255, 255), "d": (118, 38, 198, 255)},
    )
    return icons


# ---------------------------------------------------------------------------
# 7 Wide Pixel-Art Ribbon Banners (192x32 px, height=16, ascent=12 for 4x Title)
# ---------------------------------------------------------------------------
def build_ribbon_banners() -> Dict[str, Image.Image]:
    specs = [
        ("banners/banner_zenithar.png", "KERAJAAN ZENITHAR", "SOLARIUM SPIRE", (26, 20, 34, 242), (168, 114, 24, 240), (252, 212, 76, 255), (255, 232, 108, 255)),
        ("banners/banner_solterra.png", "KERAJAAN SOLTERRA", "IGNIS BASTION", (34, 14, 20, 242), (156, 32, 34, 240), (248, 86, 74, 255), (255, 142, 128, 255)),
        ("banners/banner_sylvamoor.png", "KERAJAAN SYLVAMOOR", "ELDERGROVE", (14, 28, 42, 242), (28, 102, 148, 240), (96, 218, 252, 255), (162, 242, 255, 255)),
        ("banners/banner_sions.png", "TERRA INTERDICTA", "ZONA TERLARANG", (28, 12, 38, 242), (126, 36, 168, 240), (214, 112, 255, 255), (242, 186, 255, 255)),
        ("banners/banner_lobby.png", "LOBBY APEXSIONS", "SAFEZONE UTAMA", (20, 24, 38, 242), (76, 98, 152, 240), (246, 204, 82, 255), (255, 236, 156, 255)),
        ("banners/banner_fishing.png", "AREA MEMANCING 3D", "BOOST KOMUNITAS", (14, 34, 52, 242), (32, 116, 164, 240), (96, 224, 255, 255), (178, 246, 255, 255)),
        ("banners/banner_boss.png", "WORLD BOSS MUNCUL!", "SERBU ARENA BOSS", (36, 10, 18, 242), (152, 20, 34, 240), (252, 72, 82, 255), (255, 134, 134, 255)),
    ]
    out: Dict[str, Image.Image] = {}
    w, h = 192, 32
    for rel, line1, line2, body, tail, trim, tc in specs:
        img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        # Swallowtail ends
        d.polygon([(0, 7), (14, 7), (14, 25), (0, 25), (7, 16)], fill=tail)
        d.polygon([(w - 1, 7), (w - 15, 7), (w - 15, 25), (w - 1, 25), (w - 8, 16)], fill=tail)
        draw_bevel_box(d, (12, 3, w - 13, h - 4), body, trim, (tail[0] // 2, tail[1] // 2, tail[2] // 2, 255), (10, 8, 14, 255))
        d.rectangle([15, 6, w - 16, h - 7], outline=(trim[0], trim[1], trim[2], 175))
        for gx in (24, w - 25):
            d.polygon([(gx, 12), (gx + 3, 15), (gx, 18), (gx - 3, 15)], fill=trim)
        draw_px_text(img, w // 2, 8, line1, tc, scale=1, align="center")
        draw_px_text(img, w // 2, 18, line2, (224, 232, 246, 240), scale=1, align="center")
        out[rel] = img
    return out


# ---------------------------------------------------------------------------
# 16 Chat Emojis (12x10 px, U+E440..U+E44F)
# ---------------------------------------------------------------------------
def build_chat_emojis() -> List[Tuple[str, str, Image.Image]]:
    p = parse_sprite
    return [
        ("emojis/em_00_gg.png", ":gg:", p([
            "oooooooooooo", "oYYYYYYYYYYo", "oYKKKYYKKKYo", "oYKYYYYKYYYo", "oYKYYKYKYYKo",
            "oYKYYKYKYYKo", "oYKKKYYKKKYo", "oYYYYYYYYYYo", "oyyyyyyyyyyo", "oooooooooooo",
        ], {"o": (72, 42, 8, 255), "Y": (255, 216, 68, 255), "y": (214, 152, 24, 255), "K": (42, 24, 8, 255)})),
        ("emojis/em_01_fire.png", ":fire:", p([
            ".....oo.....", "....oRRo....", "...oROORo...", "..oROYYORo..", ".oROYYYYORo.",
            ".oROYYWYORo.", ".oROYYWYORo.", "..oROYYORo..", "...oROORo...", "....oooo....",
        ], {"o": (78, 18, 10, 255), "R": (236, 56, 36, 255), "O": (255, 138, 28, 255), "Y": (255, 226, 76, 255), "W": (255, 252, 214, 255)})),
        ("emojis/em_02_crown.png", ":crown:", p([
            ".....oo.....", ".oo.oYYo.oo.", "oYYooYYooYYo", "oYyyYYYYyyYo", "oYYYYCCYYYYo",
            "oYRRYYYYRRYo", "oYYYYYYYYYYo", "oyyyyyyyyyyo", ".oooooooooo.", "............",
        ], {"o": (82, 46, 8, 255), "Y": (255, 218, 72, 255), "y": (212, 148, 24, 255), "C": (88, 238, 255, 255), "R": (244, 52, 68, 255)})),
        ("emojis/em_03_star.png", ":star:", p([
            ".....oo.....", "....oYYo....", "....oYWo....", "ooooYYYYoooo", "oYYYYWWYYYYo",
            ".ooYYYYYYoo.", "..oYYYYYYo..", ".oYYooooYYo.", ".oo......oo.", "............",
        ], {"o": (94, 58, 10, 255), "Y": (255, 214, 54, 255), "W": (255, 252, 200, 255)})),
        ("emojis/em_04_heart.png", ":heart:", p([
            "..ooo..ooo..", ".oRRRoRRRo..", "oRWWWRRRRRo.", "oRWRRRRRRRo.", "oRRRRRRRRRo.",
            ".oRRRRRRRo..", "..oRRRRRo...", "...oRRRo....", "....oRo.....", ".....o......",
        ], {"o": (88, 12, 24, 255), "R": (244, 52, 82, 255), "W": (255, 188, 202, 255)})),
        ("emojis/em_05_skull.png", ":skull:", p([
            "..oooooooo..", ".oWWWWWWWWo.", "oWWWWWWWWWWo", "oWWKKWWKKWWo", "oWWKKWWKKWWo",
            "oWWWWKKWWWWo", ".oWWWWWWWWo.", "..oWKWKWKo..", "..oooooooo..", "............",
        ], {"o": (34, 38, 48, 255), "W": (236, 242, 250, 255), "K": (26, 30, 40, 255)})),
        ("emojis/em_06_sword.png", ":sword:", p([
            "........ooo.", ".......oCLo.", "......oCLo..", ".....oCLo...", "..oooCLo....",
            ".oYYoCo.....", "..oBYYo.....", ".oBbooo.....", "oYo.........", "oo..........",
        ], {"o": (22, 28, 42, 255), "C": (72, 214, 252, 255), "L": (200, 250, 255, 255), "Y": (250, 206, 68, 255), "B": (146, 94, 46, 255), "b": (96, 58, 26, 255)})),
        ("emojis/em_07_fish.png", ":fish:", p([
            "....oooo....", "..ooCCBBoo..", ".oCCWKBbBBo.", "oOCCBBBBBoOo", "oOCCBBBBBoOo",
            ".oOOCCCCBBo.", "..ooOOOOoo..", "....oooo....", "............", "............",
        ], {"o": (16, 44, 78, 255), "C": (96, 238, 255, 255), "B": (34, 154, 224, 255), "b": (24, 118, 184, 255), "O": (255, 166, 48, 255), "W": (255, 255, 255, 255), "K": (18, 24, 34, 255)})),
        ("emojis/em_08_coin.png", ":coin:", p([
            "...oooooo...", ".ooYYYYYYoo.", "oYYLLyYYYYYo", "oYYLyYyYYYYo", "oYYLLyYYYYYo",
            "oYYLyYyYYYYo", "oYYyyYYYYyyo", ".ooyyyyyyoo.", "...oooooo...", "............",
        ], {"o": (88, 52, 8, 255), "Y": (255, 214, 58, 255), "L": (255, 248, 182, 255), "y": (204, 138, 18, 255)})),
        ("emojis/em_09_diamond.png", ":diamond:", p([
            "..oooooooo..", ".oLLCCCCCCo.", "oLLWWCCCCCCo", "oLCCCCddCCCo", ".oCCCddddCo.",
            "..oCCdddCo..", "...oCddCo...", "....oCCo....", ".....oo.....", "............",
        ], {"o": (12, 62, 88, 255), "W": (238, 255, 255, 255), "L": (146, 248, 255, 255), "C": (48, 212, 242, 255), "d": (22, 136, 178, 255)})),
        ("emojis/em_10_check.png", ":check:", p([
            ".........oo.", "........oGLo", ".......oGLo.", ".oo...oGLo..", "oGLo.oGLo...",
            ".oGLoGLo....", "..oGLLo.....", "...oGo......", "....o.......", "............",
        ], {"o": (14, 68, 28, 255), "G": (48, 218, 96, 255), "L": (152, 255, 178, 255)})),
        ("emojis/em_11_cross.png", ":cross:", p([
            ".oo......oo.", "oRRo....oRRo", ".oRRo..oRRo.", "..oRRoRRo...", "...oRRRo....",
            "..oRRoRRo...", ".oRRo..oRRo.", "oRRo....oRRo", ".oo......oo.", "............",
        ], {"o": (88, 14, 18, 255), "R": (244, 62, 68, 255)})),
        ("emojis/em_12_laugh.png", ":laugh:", p([
            "..oooooooo..", ".oYYYYYYYYo.", "oYKYYKKYYKYo", "oYKKYYYYKKYo", "oYYYYYYYYYYo",
            "oYYWWWWWWYYo", "oYYWKKKKWYYo", ".oYYWWWWYYo.", "..oooooooo..", "............",
        ], {"o": (88, 52, 8, 255), "Y": (255, 218, 68, 255), "K": (42, 28, 14, 255), "W": (255, 255, 255, 255)})),
        ("emojis/em_13_cry.png", ":cry:", p([
            "..oooooooo..", ".oYYYYYYYYo.", "oYYKKYYKKYYo", "oYYCCYYCCYYo", "oYYCCYYCCYYo",
            "oYYYYKKYYYYo", "oYYYKYYKYYYo", ".oYYYYYYYYo.", "..oooooooo..", "............",
        ], {"o": (88, 52, 8, 255), "Y": (255, 218, 68, 255), "K": (42, 28, 14, 255), "C": (76, 198, 255, 255)})),
        ("emojis/em_14_wave.png", ":wave:", p([
            "....oo.oo...", "..ooYYoYYo..", ".oYYoYoYYo..", ".oYYYYYYYYo.", "oYYYYYYYYYo.",
            "oYYyYYYYYYo.", ".oYYYYYYYo..", "..oYYYYYo...", "...ooooo....", "............",
        ], {"o": (94, 58, 16, 255), "Y": (255, 214, 118, 255), "y": (228, 166, 74, 255)})),
        ("emojis/em_15_apex.png", ":apex:", p([
            ".....oo.....", "....oYYo....", "...oYWWYo...", "..oYCCCCYo..", ".oYCCWWCCYo.",
            "oYCCWWWWCCYo", "oYYCCCCCCYYo", ".ooYYYYYYoo.", "...oooooo...", "............",
        ], {"o": (48, 28, 72, 255), "Y": (255, 212, 68, 255), "C": (132, 118, 255, 255), "W": (244, 248, 255, 255)})),
    ]


def img_to_png_bytes(img: Image.Image) -> bytes:
    buf = io.BytesIO()
    img.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


def build_all_v55_assets() -> Tuple[Dict[str, bytes], List[Dict], List[Dict], Dict[str, Image.Image]]:
    """
    Returns:
      - files: dict of zip_path -> bytes (all textures, item model, bossbar transparent PNGs)
      - ui_hud_providers: font providers for assets/apexsions/font/ui_hud.json
      - default_append_providers: providers to append non-destructively to assets/minecraft/font/default.json
      - images_for_preview: dict of label -> Image for visual QA sheet
    """
    emblems = build_emblems()
    files: Dict[str, bytes] = {}
    images_for_preview: Dict[str, Image.Image] = {}

    ui_hud_providers: List[Dict] = [{"type": "space", "advances": SPACE_ADVANCES}]
    default_append_providers: List[Dict] = []

    def add_glyph(codepoint: int, rel_tex: str, img: Image.Image, height: int, ascent: int, also_default: bool = False) -> None:
        zip_path = f"assets/apexsions/textures/font/ui_hud/{rel_tex}"
        files[zip_path] = img_to_png_bytes(img)
        images_for_preview[rel_tex] = img
        prov = {
            "type": "bitmap",
            "file": f"apexsions:font/ui_hud/{rel_tex}",
            "height": height,
            "ascent": ascent,
            "chars": [chr(codepoint)],
        }
        assert ascent <= height, f"Minecraft rejects ascent {ascent} > height {height} for {rel_tex}"
        ui_hud_providers.append(prov)
        if also_default:
            default_append_providers.append(prov)

    # 1. 8 Full-Container Painted Chest Menus (U+E400..U+E407, height=256, ascent=13)
    add_glyph(0xE400, "ui/menu_hub_27.png", make_menu_hub_27(), 256, 13)
    add_glyph(0xE401, "ui/menu_kingdom_45.png", make_menu_kingdom_45(emblems), 256, 13)
    add_glyph(0xE402, "ui/menu_daily_27.png", make_menu_daily_27(), 256, 13)
    add_glyph(0xE403, "ui/menu_scales_45.png", make_menu_scales_45(emblems), 256, 13)
    add_glyph(0xE404, "ui/menu_cosmetics_54.png", make_menu_cosmetics_54(), 256, 13)
    add_glyph(0xE405, "ui/menu_battlepass_45.png", make_menu_battlepass_45(), 256, 13)
    add_glyph(0xE406, "ui/menu_hud_27.png", make_menu_hud_27(), 256, 13)
    add_glyph(0xE407, "ui/menu_emoji_27.png", make_menu_emoji_27(), 256, 13)

    # 2. 5 HUD Micro-Icons (U+E408..U+E40C) + 3 Currency Micro-Icons (U+E420..U+E422, also in default.json!)
    hud_icons = build_hud_icons()
    for cp, rel in [
        (0xE408, "hud/icon_sun.png"),
        (0xE409, "hud/icon_moon.png"),
        (0xE40A, "hud/icon_rain.png"),
        (0xE40B, "hud/icon_storm.png"),
        (0xE40C, "hud/icon_crest.png"),
    ]:
        add_glyph(cp, rel, hud_icons[rel], 10, 9, also_default=False)

    for cp, rel in [
        (0xE420, "hud/cur_rupiah.png"),
        (0xE421, "hud/cur_diamond.png"),
        (0xE422, "hud/cur_entropy.png"),
    ]:
        add_glyph(cp, rel, hud_icons[rel], 9, 8, also_default=True)

    # 3. 16 RPG Compass Frames (U+E410..U+E41F, height=14, ascent=10)
    for idx, (rel, cimg) in enumerate(build_compass_frames()):
        add_glyph(0xE410 + idx, rel, cimg, 14, 10, also_default=False)

    # 4. 7 Ribbon Banners (U+E430..U+E436, 192x32, height=16, ascent=12 for 4x Title screen)
    banners = build_ribbon_banners()
    for idx, rel in enumerate([
        "banners/banner_zenithar.png",
        "banners/banner_solterra.png",
        "banners/banner_sylvamoor.png",
        "banners/banner_sions.png",
        "banners/banner_lobby.png",
        "banners/banner_fishing.png",
        "banners/banner_boss.png",
    ]):
        add_glyph(0xE430 + idx, rel, banners[rel], 16, 12, also_default=False)

    # 5. 16 Chat Emojis (U+E440..U+E44F, also in minecraft:default for universal chat/TAB!)
    for idx, (rel, _code, eimg) in enumerate(build_chat_emojis()):
        add_glyph(0xE440 + idx, rel, eimg, 10, 8, also_default=True)

    # 6. Dedicated font JSON: assets/apexsions/font/ui_hud.json
    files["assets/apexsions/font/ui_hud.json"] = json.dumps(
        {"providers": ui_hud_providers}, indent=2, ensure_ascii=False
    ).encode("utf-8")

    # 7. Transparent BossBar.Color.PINK textures (182x5 alpha=0) so HUD BossBar has ZERO pink line!
    empty_bar = img_to_png_bytes(Image.new("RGBA", (182, 5), (0, 0, 0, 0)))
    files["assets/minecraft/textures/gui/sprites/boss_bar/pink_background.png"] = empty_bar
    files["assets/minecraft/textures/gui/sprites/boss_bar/pink_progress.png"] = empty_bar

    # 8. Invisible GUI filler item (`minecraft:paper` CMD 9901 -> `apexsions:item/ui_invisible_filler`)
    empty_16 = img_to_png_bytes(Image.new("RGBA", (16, 16), (0, 0, 0, 0)))
    files["assets/apexsions/textures/item/ui_invisible_filler.png"] = empty_16
    files["assets/apexsions/models/item/ui_invisible_filler.json"] = json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": "apexsions:item/ui_invisible_filler"}},
        indent=2,
    ).encode("utf-8")

    return files, ui_hud_providers, default_append_providers, images_for_preview


def merge_default_font(existing_bytes: bytes, append_providers: List[Dict]) -> bytes:
    data = json.loads(existing_bytes.decode("utf-8"))
    existing_files = {p.get("file") for p in data.get("providers", []) if isinstance(p, dict)}
    for prov in append_providers:
        if prov["file"] not in existing_files:
            data.setdefault("providers", []).append(prov)
    return json.dumps(data, indent=2, ensure_ascii=False).encode("utf-8")


def merge_paper_items(existing_bytes: bytes) -> bytes:
    data = json.loads(existing_bytes.decode("utf-8"))
    entries = data.get("model", {}).get("entries", [])
    if not any(isinstance(e, dict) and e.get("threshold") == 9901 for e in entries):
        entries.append({
            "threshold": 9901,
            "model": {"type": "minecraft:model", "model": "apexsions:item/ui_invisible_filler"},
        })
        entries.sort(key=lambda e: e.get("threshold", 0))
    return json.dumps(data, indent=2, ensure_ascii=False).encode("utf-8")


def render_audit_sheet(images: Dict[str, Image.Image], out_path: Path) -> None:
    """Renders a crisp nearest-neighbor contact sheet of every real generated V5.5 texture."""
    W, H = 1880, 1440
    sheet = Image.new("RGBA", (W, H), (14, 17, 25, 255))
    d = ImageDraw.Draw(sheet)

    draw_px_text(sheet, 24, 16, "APEXSIONS RP V5.5 — REAL GENERATED TEXTURES VISUAL AUDIT", (255, 224, 96, 255), scale=2)

    # Section 1: 8 Full-Container Painted Menus (2 rows x 4 cols, 2x NEAREST -> 352xH)
    menus = [
        ("ui/menu_hub_27.png", 168, "/MENU (27)"),
        ("ui/menu_kingdom_45.png", 204, "/KINGDOM (45)"),
        ("ui/menu_daily_27.png", 168, "/DAILY (27)"),
        ("ui/menu_scales_45.png", 204, "/FISH SCALES (45)"),
        ("ui/menu_cosmetics_54.png", 222, "/COSMETICS (54)"),
        ("ui/menu_battlepass_45.png", 204, "/BP (45)"),
        ("ui/menu_hud_27.png", 168, "/HUD (27)"),
        ("ui/menu_emoji_27.png", 168, "/EMOJI (27)"),
    ]
    for idx, (rel, mh, label) in enumerate(menus):
        col = idx % 4
        row = idx // 4
        x0 = 24 + col * 462
        y0 = 54 + row * 468
        d.rectangle([x0 - 4, y0 - 4, x0 + 446, y0 + 452], fill=(22, 26, 38, 255), outline=(64, 76, 108, 255))
        draw_px_text(sheet, x0 + 6, y0 + 4, label, (166, 232, 255, 255), scale=2)
        crop = images[rel].crop((0, 0, 176, mh)).resize((176 * 2, mh * 2), Image.NEAREST)
        sheet.alpha_composite(crop, (x0 + (442 - crop.width) // 2, y0 + 26))

    # Section 2 (Bottom-Left): Sample Compass Frames (N, NE, E, S, W) + Icons
    y_bot = 1004
    d.rectangle([20, y_bot - 4, 910, H - 18], fill=(22, 26, 38, 255), outline=(64, 76, 108, 255))
    draw_px_text(sheet, 32, y_bot + 6, "COMPASS FRAMES (16 TOTAL) + HUD & CURRENCY ICONS", (255, 224, 96, 255), scale=2)
    for idx, fi in enumerate([0, 2, 4, 8, 12]):
        cimg = images[f"hud/compass_{fi:02d}.png"].resize((136 * 2, 18 * 2), Image.NEAREST)
        cx = 32 + (idx % 3) * 288
        cy = y_bot + 36 + (idx // 3) * 48
        sheet.alpha_composite(cimg, (cx, cy))

    # HUD + Currency icons row
    icon_keys = [
        "hud/icon_sun.png", "hud/icon_moon.png", "hud/icon_rain.png", "hud/icon_storm.png", "hud/icon_crest.png",
        "hud/cur_rupiah.png", "hud/cur_diamond.png", "hud/cur_entropy.png",
    ]
    for idx, ik in enumerate(icon_keys):
        ii = images[ik]
        s = ii.resize((ii.width * 4, ii.height * 4), Image.NEAREST)
        sheet.alpha_composite(s, (34 + idx * 56, y_bot + 148))

    # 16 Chat Emojis row (2x8)
    for idx in range(16):
        ek = [k for k in images if k.startswith(f"emojis/em_{idx:02d}_")][0]
        ei = images[ek].resize((12 * 4, 10 * 4), Image.NEAREST)
        sheet.alpha_composite(ei, (34 + (idx % 8) * 106, y_bot + 218 + (idx // 8) * 56))

    # Section 3 (Bottom-Right): All 7 Ribbon Banners (2x NEAREST -> 384x64)
    d.rectangle([932, y_bot - 4, W - 20, H - 18], fill=(22, 26, 38, 255), outline=(64, 76, 108, 255))
    draw_px_text(sheet, 946, y_bot + 6, "7 PIXEL-ART RIBBON BANNERS (192X32 -> 2X)", (255, 162, 146, 255), scale=2)
    banner_keys = [
        "banners/banner_zenithar.png", "banners/banner_solterra.png", "banners/banner_sylvamoor.png",
        "banners/banner_sions.png", "banners/banner_lobby.png", "banners/banner_fishing.png", "banners/banner_boss.png",
    ]
    for idx, bk in enumerate(banner_keys):
        bi = images[bk].resize((192 * 2, 32 * 2), Image.NEAREST)
        bx = 946 + (idx % 2) * 412
        by = y_bot + 36 + (idx // 2) * 82
        sheet.alpha_composite(bi, (bx, by))

    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.convert("RGB").save(out_path, quality=95)


def main() -> None:
    parser = argparse.ArgumentParser(description="Build Apexsions RP V5.5 Custom HUD & Painted Menus Layer")
    parser.add_argument("--delta-out", type=Path, help="Write standalone delta overlay zip (<250 KB) for fast VPS merge")
    parser.add_argument("--base-rp", type=Path, help="Optional local base RP zip to merge into a full output zip")
    parser.add_argument("--full-out", type=Path, help="Output path for merged full RP zip (requires --base-rp)")
    parser.add_argument("--preview-out", type=Path, help="Output path for visual audit contact sheet PNG")
    args = parser.parse_args()

    files, _ui_hud, default_append, images = build_all_v55_assets()

    if args.delta_out:
        args.delta_out.parent.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(args.delta_out, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zf:
            for path, content in sorted(files.items()):
                zf.writestr(path, content)
            # Include merge metadata manifest for VPS merge script
            zf.writestr(
                "_v55_merge_manifest.json",
                json.dumps(
                    {
                        "version": "5.5",
                        "default_font_append": default_append,
                        "paper_cmd_entry": {
                            "threshold": 9901,
                            "model": {"type": "minecraft:model", "model": "apexsions:item/ui_invisible_filler"},
                        },
                    },
                    indent=2,
                    ensure_ascii=False,
                ).encode("utf-8"),
            )
        print(f"Delta overlay written: {args.delta_out} ({args.delta_out.stat().st_size:,} bytes, {len(files)} assets)")

    if args.base_rp and args.full_out:
        args.full_out.parent.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(args.base_rp, "r") as src, zipfile.ZipFile(
            args.full_out, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6
        ) as dst:
            written = set()
            for item in src.infolist():
                name = item.filename
                if name in files:
                    continue
                raw = src.read(name)
                if name == "assets/minecraft/font/default.json":
                    raw = merge_default_font(raw, default_append)
                elif name == "assets/minecraft/items/paper.json":
                    raw = merge_paper_items(raw)
                dst.writestr(name, raw)
                written.add(name)
            for path, content in sorted(files.items()):
                if path not in written:
                    dst.writestr(path, content)
        sha1 = hashlib.sha1(args.full_out.read_bytes()).hexdigest()
        print(f"Merged full RP written: {args.full_out} ({args.full_out.stat().st_size:,} bytes, SHA-1: {sha1})")

    if args.preview_out:
        render_audit_sheet(images, args.preview_out)
        print(f"Visual audit sheet written: {args.preview_out}")


if __name__ == "__main__":
    main()
