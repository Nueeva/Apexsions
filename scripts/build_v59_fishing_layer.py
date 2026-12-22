#!/usr/bin/env python3
"""
Apexsions Master Resource Pack V5.9 — Ultimate Fishing Fusion Layer Builder.

Cleanly layers onto the live V5.8 RP (which preserves the 11 official V5.7 rank badges):
  1. `apexsions:fishing_hud`:
       - Adds ASCII space `" ": 4` (fixes missing-space boxes between QTE hearts / icons)
       - Adds Lava/Void Balance + Pulse + Tension bars (`U+E30D..E30F`, `U+E341..E34A`)
       - Adds Lava/Void fish + struggle frames (`U+E318..E31F`)
       - Adds Mode 4 DIRECTION_DANCE QTE Obsidian-Gold frame (`U+E343`, 127px),
         16 3D directional keycaps (`U+E350..E35F`, 19px), and 2 hearts (`U+E360..E361`)
  2. `apexsions:ui_hud`:
       - Adds 5 painted chest menu frames at `U+E450..E454`
         (strictly clear of `U+E440..E44F` chat emojis!)
  3. 17 dual-format item models (`items/*.json` + `models/item/*.json`):
       - 6 Lava fish (COD/SALMON CMD 3037..3042)
       - 6 Void fish (COD/SALMON CMD 3043..3048)
       - 3 Chum Baits (GLOW_BERRIES CMD 2005..2007)
       - Fishfinder Radar (COMPASS CMD 2201)
       - Fish Trap (BARREL CMD 2202)
  4. Hard validation gates: exact rank-badge SHA-256 preservation, zero PUA duplicates,
     zero CMD duplicates, exact BitmapProvider advance widths matching FishingHudRenderer.java,
     and full visual QA contact sheet (`v59_rp_qa_sheet.png`).
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import sys
import zipfile
from pathlib import Path
from typing import Dict, List, Tuple

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
import build_ui_hud_v55_layer as v55
from build_v58_phase3_layer import OFFICIAL_RANKS, merge_range_item

RGBA = Tuple[int, int, int, int]

DEFAULT_BASE_RP = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch\v58_rp_out\apexsions-rp-34c18ee0.zip"
)
DEFAULT_INFINITE_ZIP = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\.user_uploaded\media_1797926082393_80d967fb.zip"
)
DEFAULT_SPRITE_DIR = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch\v59_hud_sprites"
)
DEFAULT_OUT_DIR = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch\v59_rp_out"
)


def img_bytes(im: Image.Image) -> bytes:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return buf.getvalue()


def mc_advance(im: Image.Image, height: int) -> int:
    bb = im.getbbox()
    raw_w = bb[2] if bb else im.width
    return int(0.5 + raw_w * (height / im.height)) + 1


def stretch_raft_9slice(src_36: Image.Image, target_w: int) -> Image.Image:
    """9-slices the active bar band (y=37..55) preserving crisp 4px endcaps."""
    out = Image.new("RGBA", (target_w, src_36.height), (0, 0, 0, 0))
    band = src_36.crop((0, 37, 36, 55))
    cap = 4
    left = band.crop((0, 0, cap, 18))
    right = band.crop((36 - cap, 0, 36, 18))
    mid = band.crop((cap, 0, 36 - cap, 18)).resize((target_w - cap * 2, 18), Image.NEAREST)
    out.alpha_composite(left, (0, 37))
    out.alpha_composite(mid, (cap, 37))
    out.alpha_composite(right, (target_w - cap, 37))
    return out


def make_struggle_fish(base_30: Image.Image, spark_col: RGBA) -> Image.Image:
    im = base_30.copy()
    px = im.load()
    w, h = im.size
    for x in range(w):
        for y in range(h):
            r, g, b, a = px[x, y]
            if a > 0:
                px[x, y] = (
                    min(255, int(r * 0.72 + spark_col[0] * 0.28)),
                    min(255, int(g * 0.72 + spark_col[1] * 0.28)),
                    min(255, int(b * 0.72 + spark_col[2] * 0.28)),
                    a,
                )
    return im


def make_qte_frame() -> Image.Image:
    """126px opaque bounding box inside 128x32 PNG => exact MC advance 127px."""
    im = Image.new("RGBA", (128, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # Outer obsidian bezel x=0..125 (bbox right = 126 => adv=127)
    v55.draw_bevel_box(d, (0, 2, 125, 29), (16, 14, 24, 248), (242, 198, 78, 255), (10, 8, 16, 255))
    d.rectangle([2, 4, 123, 27], outline=(168, 128, 42, 255), fill=(10, 10, 18, 248))
    # Corner gold rivets
    for rx, ry in [(1, 3), (124, 3), (1, 28), (124, 28)]:
        im.putpixel((rx, ry), (255, 232, 138, 255))
    return im


ARROW_MASKS: Dict[int, List[str]] = {
    0: [  # UP
        "0001000",
        "0011100",
        "0111110",
        "1101011",
        "0001000",
        "0001000",
        "0001000",
    ],
    1: [  # LEFT
        "0001000",
        "0011000",
        "0110000",
        "1111111",
        "0110000",
        "0011000",
        "0001000",
    ],
    2: [  # DOWN
        "0001000",
        "0001000",
        "0001000",
        "1101011",
        "0111110",
        "0011100",
        "0001000",
    ],
    3: [  # RIGHT
        "0001000",
        "0001100",
        "0000110",
        "1111111",
        "0000110",
        "0001100",
        "0001000",
    ],
}

KEY_STATE_PALETTE: Dict[int, Tuple[RGBA, RGBA, RGBA, RGBA]] = {
    # (fill, hi, lo, arrow)
    0: ((20, 62, 42, 255), (74, 222, 128, 255), (10, 32, 22, 255), (134, 239, 172, 255)),   # DONE
    1: ((84, 58, 16, 255), (253, 224, 71, 255), (130, 88, 18, 255), (255, 250, 200, 255)),  # CURRENT
    2: ((26, 28, 42, 255), (96, 106, 138, 255), (12, 14, 22, 255), (190, 200, 224, 255)),   # UPCOMING
    3: ((92, 22, 28, 255), (248, 113, 113, 255), (46, 10, 14, 255), (255, 206, 206, 255)),  # WRONG
}


def make_qte_keycap(dir_idx: int, state_idx: int) -> Image.Image:
    """18x18 opaque keycap => exact MC advance 19px."""
    im = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    fill, hi, lo, arr = KEY_STATE_PALETTE[state_idx]
    v55.draw_bevel_box(d, (0, 0, 17, 17), fill, hi, lo)
    d.rectangle([1, 1, 16, 16], outline=lo)
    d.line([(1, 1), (16, 1)], fill=hi)
    d.line([(1, 1), (1, 16)], fill=hi)
    mask = ARROW_MASKS[dir_idx]
    ox, oy = 5, 5
    for my, row in enumerate(mask):
        for mx, bit in enumerate(row):
            if bit == "1":
                im.putpixel((ox + mx + 1, oy + my + 1), (10, 10, 16, 190))
                im.putpixel((ox + mx, oy + my), arr)
    return im


def make_heart(full: bool) -> Image.Image:
    rows = [
        ".RR.RR.",
        "RFFRFFR",
        "RFFFFFR",
        "RFFFFFR",
        ".RFFFR.",
        "..RFR..",
        "...R...",
    ]
    pal = (
        {"R": (110, 14, 24, 255), "F": (244, 63, 94, 255)}
        if full
        else {"R": (72, 76, 94, 255), "F": (28, 30, 42, 255)}
    )
    im = Image.new("RGBA", (11, 11), (0, 0, 0, 0))
    px = im.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                px[x + 2, y + 2] = pal[ch]
    if full:
        px[4, 3] = (255, 200, 214, 255)
    return im


def draw_ocean_panel_base(w: int, h: int, rows: int, border_hi: RGBA, body_top: RGBA, body_bot: RGBA, title: str, title_col: RGBA) -> Tuple[Image.Image, ImageDraw.ImageDraw]:
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    v55.draw_bevel_box(d, (1, 1, w - 2, h - 2), body_top, border_hi, (8, 10, 16, 255), (5, 6, 10, 255))
    panel_bottom = 17 + rows * 18 + 2
    for y in range(16, panel_bottom):
        t = (y - 16) / max(1, panel_bottom - 16)
        c = (
            int(body_top[0] * (1 - t) + body_bot[0] * t),
            int(body_top[1] * (1 - t) + body_bot[1] * t),
            int(body_top[2] * (1 - t) + body_bot[2] * t),
            255,
        )
        d.line([(4, y), (w - 5, y)], fill=c)
    v55.add_subtle_noise(img, (4, 16, w - 5, panel_bottom - 1), amp=4)
    v55.draw_corner_filigree(d, w, h, border_hi, (255, 240, 180, 255))
    v55.draw_bevel_box(d, (16, 4, w - 17, 14), (16, 22, 34, 255), border_hi, (8, 10, 14, 255))
    v55.draw_px_text(img, w // 2, 6, title, title_col, scale=1, align="center")
    v55.draw_matching_player_inventory(
        img, rows,
        (16, 20, 30, 255), (12, 16, 24, 255), (62, 86, 114, 255), (7, 9, 14, 255),
        border_hi, (206, 222, 236, 255)
    )
    return img, d


def paint_slot_at(img: Image.Image, slot: int, accent: RGBA, bg: RGBA = (14, 20, 32, 255), glow: RGBA | None = None) -> None:
    row = slot // 9
    col = slot % 9
    v55.draw_slot(img, col, 17 + row * 18, bg, accent, (7, 10, 16, 255), glow=glow)


def make_menu_fish_hub_54() -> Image.Image:
    """U+E450: 54-slot FishingProfileGUI matching slots 4, 19..25, 28..34, 37..43, 49."""
    img, d = draw_ocean_panel_base(
        176, 222, 6, (232, 186, 72, 255), (14, 32, 52, 255), (9, 18, 30, 255),
        "HUB MEMANCING 3D", (255, 232, 138, 255)
    )
    paint_slot_at(img, 4, (252, 212, 84, 255), (36, 28, 18, 255), glow=(252, 212, 84, 255))
    # Unified Row 2..4 inner chamber (slots 19..25, 28..34, 37..43 => x=25..150, y=53..106)
    v55.draw_bevel_box(d, (22, 50, 153, 109), (10, 22, 36, 220), (56, 189, 248, 255), (8, 14, 24, 255))
    for s in range(19, 26):
        paint_slot_at(img, s, (56, 189, 248, 255))
    for s in range(28, 35):
        paint_slot_at(img, s, (96, 165, 250, 255))
    for s, acc in [
        (37, (192, 132, 252, 255)),
        (38, (250, 204, 21, 255)),
        (39, (120, 144, 156, 255)),
        (40, (56, 189, 248, 255)),
        (41, (245, 197, 66, 255)),
        (42, (251, 146, 60, 255)),
        (43, (74, 222, 128, 255)),
    ]:
        paint_slot_at(img, s, acc, (16, 16, 28, 255))
    paint_slot_at(img, 49, (248, 113, 113, 255), (38, 16, 20, 255))
    return v55.wrap_256(img)


def make_menu_fish_skills_36() -> Image.Image:
    """U+E451: 36-slot FishingSkillsGUI matching slots 4, 11/13/15, 20/22/24, 31."""
    img, d = draw_ocean_panel_base(
        176, 186, 4, (192, 132, 252, 255), (26, 16, 44, 255), (12, 10, 24, 255),
        "SKILL ENTROPY", (236, 200, 255, 255)
    )
    paint_slot_at(img, 4, (216, 164, 255, 255), (42, 22, 66, 255), glow=(192, 132, 252, 255))
    for s in (11, 13, 15, 20, 22, 24):
        paint_slot_at(img, s, (216, 164, 255, 255), (24, 16, 38, 255), glow=(142, 74, 212, 200))
    paint_slot_at(img, 31, (248, 113, 113, 255), (36, 16, 22, 255))
    return v55.wrap_256(img)


def make_menu_fish_delivery_36() -> Image.Image:
    """U+E452: 36-slot FishingDeliveryGUI matching slots 4, 11/13/15, 20/22/24, 31."""
    img, d = draw_ocean_panel_base(
        176, 186, 4, (250, 204, 21, 255), (36, 28, 16, 255), (16, 14, 12, 255),
        "PRIMADONA & KONTRAK", (255, 232, 132, 255)
    )
    paint_slot_at(img, 4, (252, 214, 84, 255), (48, 34, 16, 255))
    for s in (11, 15):
        col = s % 9
        cx = 7 + col * 18 + 9
        d.rectangle([cx - 11, 26, cx + 11, 33], fill=(56, 36, 12, 245), outline=(250, 204, 21, 255))
        v55.draw_px_text(img, cx, 27, "1.5X", (255, 236, 118, 255), scale=1, align="center", shadow=None)
        paint_slot_at(img, s, (250, 204, 21, 255), (42, 30, 14, 255), glow=(250, 204, 21, 255))
    paint_slot_at(img, 13, (255, 224, 112, 255), (52, 36, 14, 255))
    for s in (20, 22, 24):
        paint_slot_at(img, s, (56, 189, 248, 255), (14, 26, 42, 255))
    paint_slot_at(img, 31, (248, 113, 113, 255), (36, 16, 20, 255))
    return v55.wrap_256(img)


def make_menu_fish_gear_45() -> Image.Image:
    """U+E453: 45-slot FishingGearGUI matching slots 4, 19/21/23/25, 29/31/33, 40."""
    img, d = draw_ocean_panel_base(
        176, 204, 5, (56, 189, 248, 255), (14, 28, 44, 255), (10, 16, 26, 255),
        "GEAR & FISHFINDER", (166, 236, 255, 255)
    )
    paint_slot_at(img, 4, (56, 189, 248, 255), (18, 36, 56, 255))
    v55.draw_bevel_box(d, (22, 50, 153, 73), (10, 22, 36, 200), (56, 189, 248, 255), (8, 14, 24, 255))
    for s in (19, 21, 23, 25):
        paint_slot_at(img, s, (103, 232, 249, 255), (14, 28, 46, 255))
    for s, acc in [(29, (56, 189, 248, 255)), (31, (250, 204, 21, 255)), (33, (251, 146, 60, 255))]:
        paint_slot_at(img, s, acc, (18, 22, 34, 255), glow=acc)
    paint_slot_at(img, 40, (248, 113, 113, 255), (36, 16, 20, 255))
    return v55.wrap_256(img)


def make_menu_fish_trap_36() -> Image.Image:
    """U+E454: 36-slot FishingTrapGUI matching slots 4, 10/12/14/16, 22, 29, 31."""
    img, d = draw_ocean_panel_base(
        176, 186, 4, (251, 146, 60, 255), (38, 26, 18, 255), (14, 26, 36, 255),
        "PERANGKAP IKAN", (255, 214, 148, 255)
    )
    paint_slot_at(img, 4, (251, 146, 60, 255), (44, 28, 16, 255))
    for s in (10, 12, 14, 16):
        paint_slot_at(img, s, (56, 189, 248, 255), (14, 30, 44, 255))
    paint_slot_at(img, 22, (74, 222, 128, 255), (14, 38, 24, 255), glow=(74, 222, 128, 255))
    paint_slot_at(img, 29, (56, 189, 248, 255), (14, 26, 40, 255))
    paint_slot_at(img, 31, (248, 113, 113, 255), (36, 16, 20, 255))
    return v55.wrap_256(img)


def draw_pixel_fish(body: RGBA, fin: RGBA, belly: RGBA, eye: RGBA, outline: RGBA, exotic_glow: RGBA | None = None) -> Image.Image:
    """Crisp 16x16 stylized pixel-art fish sprite."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    rows = [
        "................",
        "......OOOO......",
        ".....OFFFFO.....",
        "....OOFFOO.OO...",
        "...OBBBBBBOFO...",
        ".OOOBBBBBBBFOO..",
        "OBBBEBBBBBBFFFO.",
        "OBBBBBBBBBBFFFO.",
        "OBBBLLLLLLBBFO..",
        ".OOLLLLLLBOFO...",
        "...OLLLLOO.OO...",
        "....OFOO........",
        ".....OO.........",
        "................",
        "................",
        "................",
    ]
    pal = {"O": outline, "B": body, "F": fin, "L": belly, "E": eye}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                px[x, y] = pal[ch]
    if exotic_glow:
        px[7, 6] = exotic_glow
        px[9, 5] = exotic_glow
        px[5, 7] = exotic_glow
    return im


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--base-rp", type=Path, default=DEFAULT_BASE_RP)
    ap.add_argument("--infinite-zip", type=Path, default=DEFAULT_INFINITE_ZIP)
    ap.add_argument("--sprite-dir", type=Path, default=DEFAULT_SPRITE_DIR)
    ap.add_argument("--out-dir", type=Path, default=DEFAULT_OUT_DIR)
    args = ap.parse_args()

    files: Dict[str, bytes] = {}
    with zipfile.ZipFile(args.base_rp, "r") as z:
        for info in z.infolist():
            if not info.is_dir():
                files[info.filename] = z.read(info.filename)

    # Snapshot exact SHA-256 of all 11 official V5.7 rank badges BEFORE editing anything
    rank_hashes_before: Dict[str, str] = {}
    for rid in OFFICIAL_RANKS:
        rp = f"assets/apexsions/textures/font/rank_{rid}.png"
        assert rp in files, f"Missing V5.7 rank badge in base RP: {rp}"
        rank_hashes_before[rp] = hashlib.sha256(files[rp]).hexdigest()

    # 1. Layer fishing_hud.json V5.9 glyphs + ASCII space fix
    fh = json.loads(files["assets/apexsions/font/fishing_hud.json"].decode("utf-8"))
    fh["providers"][0]["advances"][" "] = 4

    new_fh_glyphs: List[Tuple[str, str, int, int, int]] = []  # (char, rel_tex, height, ascent, expected_adv)

    def reg_fh(ch: str, rel: str, im: Image.Image, height: int, ascent: int, expected_adv: int | None = None) -> None:
        files[f"assets/apexsions/textures/font/fishing/{rel}"] = img_bytes(im)
        adv = mc_advance(im, height)
        if expected_adv is not None:
            assert adv == expected_adv, f"Advance mismatch for {hex(ord(ch))} ({rel}): got {adv}, expected {expected_adv}"
        new_fh_glyphs.append((ch, rel, height, ascent, adv))

    def load_sp(name: str) -> Image.Image:
        return Image.open(args.sprite_dir / name).convert("RGBA")

    lava_bar_raft = load_sp("bar_lava_raft.png")
    lava_bar_pulse = load_sp("bar_lava_raft_pulse.png")
    lava_bar_tens = load_sp("bar_lava_tension.png")
    void_bar_raft = load_sp("bar_void_raft.png")
    void_bar_pulse = load_sp("bar_void_raft_pulse.png")
    void_bar_tens = load_sp("bar_void_tension.png")
    lava_raft_norm = load_sp("raft_lava_normal.png")
    void_raft_norm = load_sp("raft_void_normal.png")
    lava_fish = load_sp("fish_lava.png")
    void_fish = load_sp("fish_void.png")

    reg_fh("\uE30D", "bars/bar_lava_raft.png", lava_bar_raft, 128, 48, 164)
    reg_fh("\uE30E", "bars/bar_lava_tension.png", lava_bar_tens, 128, 48, 223)
    reg_fh("\uE30F", "bars/bar_void_raft.png", void_bar_raft, 128, 48, 164)
    reg_fh("\uE341", "bars/bar_lava_raft_pulse.png", lava_bar_pulse, 128, 48, 164)
    reg_fh("\uE342", "bars/bar_void_tension.png", void_bar_tens, 128, 48, 223)
    reg_fh("\uE344", "bars/bar_void_raft_pulse.png", void_bar_pulse, 128, 48, 164)

    reg_fh("\uE345", "bars/raft_lava_easy.png", stretch_raft_9slice(lava_raft_norm, 45), 128, 48, 46)
    reg_fh("\uE346", "bars/raft_lava_normal.png", lava_raft_norm, 128, 48, 37)
    reg_fh("\uE347", "bars/raft_lava_hard.png", stretch_raft_9slice(lava_raft_norm, 27), 128, 48, 28)
    reg_fh("\uE348", "bars/raft_void_easy.png", stretch_raft_9slice(void_raft_norm, 45), 128, 48, 46)
    reg_fh("\uE349", "bars/raft_void_normal.png", void_raft_norm, 128, 48, 37)
    reg_fh("\uE34A", "bars/raft_void_hard.png", stretch_raft_9slice(void_raft_norm, 27), 128, 48, 28)

    lava_strug = make_struggle_fish(lava_fish, (255, 240, 175, 255))
    void_strug = make_struggle_fish(void_fish, (216, 180, 254, 255))
    reg_fh("\uE318", "bars/fish_lava.png", lava_fish, 9, 6, 15)
    reg_fh("\uE319", "bars/fish_lava_struggle.png", lava_strug, 9, 8, 15)
    reg_fh("\uE31A", "bars/fish_lava_struggle.png", lava_strug, 9, 6, 15)
    reg_fh("\uE31B", "bars/fish_lava_struggle.png", lava_strug, 9, 4, 15)
    reg_fh("\uE31C", "bars/fish_void.png", void_fish, 9, 6, 15)
    reg_fh("\uE31D", "bars/fish_void_struggle.png", void_strug, 9, 8, 15)
    reg_fh("\uE31E", "bars/fish_void_struggle.png", void_strug, 9, 6, 15)
    reg_fh("\uE31F", "bars/fish_void_struggle.png", void_strug, 9, 4, 15)

    qte_frame = make_qte_frame()
    reg_fh("\uE343", "bars/bar_qte_frame.png", qte_frame, 32, 18, 127)
    qte_keys: Dict[Tuple[int, int], Image.Image] = {}
    for d_idx in range(4):
        for s_idx in range(4):
            cp = 0xE350 + d_idx * 4 + s_idx
            kim = make_qte_keycap(d_idx, s_idx)
            qte_keys[(d_idx, s_idx)] = kim
            reg_fh(chr(cp), f"bars/qte_key_{d_idx}_{s_idx}.png", kim, 18, 11, 19)

    heart_full = make_heart(True)
    heart_empty = make_heart(False)
    reg_fh("\uE360", "icons/qte_heart_full.png", heart_full, 11, 10)
    reg_fh("\uE361", "icons/qte_heart_empty.png", heart_empty, 11, 10)

    replace_fh_chars = {g[0] for g in new_fh_glyphs}
    fh_provs = [p for p in fh["providers"] if not (p.get("type") == "bitmap" and any(c in replace_fh_chars for row in p.get("chars", []) for c in row))]
    for ch, rel, h, asc, _ in new_fh_glyphs:
        fh_provs.append({
            "type": "bitmap",
            "file": f"apexsions:font/fishing/{rel}",
            "height": h,
            "ascent": asc,
            "chars": [ch],
        })
    fh["providers"] = fh_provs
    files["assets/apexsions/font/fishing_hud.json"] = (json.dumps(fh, indent=2, ensure_ascii=False) + "\n").encode("utf-8")

    # 2. Layer 5 painted fishing chest menus into ui_hud.json at U+E450..U+E454
    ui = json.loads(files["assets/apexsions/font/ui_hud.json"].decode("utf-8"))
    menus = [
        ("\uE450", "menu_fish_hub_54.png", make_menu_fish_hub_54()),
        ("\uE451", "menu_fish_skills_36.png", make_menu_fish_skills_36()),
        ("\uE452", "menu_fish_delivery_36.png", make_menu_fish_delivery_36()),
        ("\uE453", "menu_fish_gear_45.png", make_menu_fish_gear_45()),
        ("\uE454", "menu_fish_trap_36.png", make_menu_fish_trap_36()),
    ]
    menu_chars = {m[0] for m in menus}
    ui_provs = [p for p in ui["providers"] if not (p.get("type") == "bitmap" and any(c in menu_chars for row in p.get("chars", []) for c in row))]
    for ch, fname, im in menus:
        files[f"assets/apexsions/textures/font/ui_hud/ui/{fname}"] = img_bytes(im)
        ui_provs.append({
            "type": "bitmap",
            "file": f"apexsions:font/ui_hud/ui/{fname}",
            "height": 256,
            "ascent": 13,
            "chars": [ch],
        })
    ui["providers"] = ui_provs
    files["assets/apexsions/font/ui_hud.json"] = (json.dumps(ui, indent=2, ensure_ascii=False) + "\n").encode("utf-8")

    # 3. Extract InfiniteFishing item sprites + craft 17 dual-format item models
    inf_sprites: Dict[str, bytes] = {}
    with zipfile.ZipFile(args.infinite_zip, "r") as outer:
        rp_data = outer.read("InfiniteFishing Resource Pack.zip")
        with zipfile.ZipFile(io.BytesIO(rp_data), "r") as inner:
            for key, src in [
                ("nice_bait", "assets/infinitefishing/textures/item/bait/nice_bait.png"),
                ("wild_bait", "assets/infinitefishing/textures/item/bait/wild_bait.png"),
                ("magnetic_bait", "assets/infinitefishing/textures/item/bait/magnetic_bait.png"),
                ("fishfinder", "assets/infinitefishing/textures/item/util/fishfinder.png"),
                ("void_salmon", "assets/infinitefishing/textures/item/fish/salmon_void_fish.png"),
                ("void_silver", "assets/infinitefishing/textures/item/fish/salmon_void_fish_silver_star.png"),
                ("void_gold", "assets/infinitefishing/textures/item/fish/salmon_void_fish_golden_star.png"),
                ("void_amethyst", "assets/infinitefishing/textures/item/fish/salmon_void_fish_amethyst_star.png"),
                ("radioactive", "assets/infinitefishing/textures/item/fish/radioactive_fish.png"),
            ]:
                inf_sprites[key] = inner.read(src)

    def add_item_texture(slug: str, raw: bytes) -> str:
        files[f"assets/apexsions/textures/item/v59/{slug}.png"] = raw
        files[f"assets/apexsions/models/item/v59_{slug}.json"] = json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"apexsions:item/v59/{slug}"},
        }, indent=2).encode("utf-8")
        return f"apexsions:item/v59_{slug}"

    lava_defs = [
        ("cod", 3037, "ember_guppy", draw_pixel_fish((251, 146, 60, 255), (239, 68, 68, 255), (254, 215, 170, 255), (255, 255, 220, 255), (76, 22, 10, 255))),
        ("salmon", 3038, "magma_carp", draw_pixel_fish((234, 88, 12, 255), (250, 204, 21, 255), (124, 45, 18, 255), (255, 240, 150, 255), (60, 16, 8, 255), (255, 232, 92, 255))),
        ("cod", 3039, "obsidian_eel", draw_pixel_fish((58, 28, 92, 255), (168, 85, 247, 255), (28, 16, 42, 255), (251, 146, 60, 255), (16, 8, 24, 255), (249, 115, 22, 255))),
        ("salmon", 3040, "cinder_pike", draw_pixel_fish((185, 28, 28, 255), (251, 146, 60, 255), (96, 24, 24, 255), (254, 240, 138, 255), (48, 8, 8, 255), (253, 224, 71, 255))),
        ("cod", 3041, "volcanic_koi", draw_pixel_fish((245, 158, 11, 255), (220, 38, 38, 255), (255, 237, 213, 255), (255, 255, 255, 255), (68, 20, 6, 255), (255, 250, 190, 255))),
        ("salmon", 3042, "inferno_leviathan", draw_pixel_fish((153, 27, 27, 255), (250, 204, 21, 255), (249, 115, 22, 255), (255, 255, 200, 255), (40, 6, 6, 255), (255, 240, 120, 255))),
    ]
    void_defs = [
        ("cod", 3043, "chorus_minnow", draw_pixel_fish((168, 85, 247, 255), (232, 121, 249, 255), (88, 28, 135, 255), (56, 189, 248, 255), (28, 10, 44, 255))),
        ("salmon", 3044, "ender_salmon", Image.open(io.BytesIO(inf_sprites["void_salmon"])).convert("RGBA")),
        ("cod", 3045, "rift_jellyfish", Image.open(io.BytesIO(inf_sprites["radioactive"])).convert("RGBA")),
        ("salmon", 3046, "astral_barracuda", Image.open(io.BytesIO(inf_sprites["void_silver"])).convert("RGBA")),
        ("cod", 3047, "nebula_ray", Image.open(io.BytesIO(inf_sprites["void_amethyst"])).convert("RGBA")),
        ("salmon", 3048, "abyssal_void_dragon", Image.open(io.BytesIO(inf_sprites["void_gold"])).convert("RGBA")),
    ]

    cod_adds: List[Tuple[int, str]] = []
    salmon_adds: List[Tuple[int, str]] = []
    qa_items: List[Tuple[str, Image.Image]] = []
    for mat, cmd, slug, im in lava_defs + void_defs:
        ref = add_item_texture(slug, img_bytes(im))
        (cod_adds if mat == "cod" else salmon_adds).append((cmd, ref))
        qa_items.append((f"{cmd} {slug}", im))

    chum_adds: List[Tuple[int, str]] = []
    for cmd, slug, src_key in [
        (2005, "lucky_chum", "nice_bait"),
        (2006, "frenzy_chum", "wild_bait"),
        (2007, "abyssal_chum", "magnetic_bait"),
    ]:
        im = Image.open(io.BytesIO(inf_sprites[src_key])).convert("RGBA")
        chum_adds.append((cmd, add_item_texture(slug, img_bytes(im))))
        qa_items.append((f"{cmd} {slug}", im))

    ff_im = Image.open(io.BytesIO(inf_sprites["fishfinder"])).convert("RGBA")
    ff_ref = add_item_texture("fishfinder", img_bytes(ff_im))
    qa_items.append(("2201 fishfinder", ff_im))

    trap_im = load_sp("trap_icon.png")
    trap_ref = add_item_texture("fish_trap", img_bytes(trap_im))
    qa_items.append(("2202 fish_trap", trap_im))

    merge_range_item(files, "cod", cod_adds, "minecraft:item/cod", "minecraft:item/generated")
    merge_range_item(files, "salmon", salmon_adds, "minecraft:item/salmon", "minecraft:item/generated")
    merge_range_item(files, "glow_berries", chum_adds, "minecraft:item/glow_berries", "minecraft:item/generated")
    merge_range_item(files, "compass", [(2201, ff_ref)], "minecraft:item/compass", "minecraft:item/generated")
    merge_range_item(files, "barrel", [(2202, trap_ref)], "minecraft:item/barrel", "minecraft:item/generated")

    # 4. Hard Validation Gates
    for fname in ("assets/apexsions/font/ui_hud.json", "assets/apexsions/font/fishing_hud.json"):
        doc = json.loads(files[fname].decode("utf-8"))
        seen_cp = set()
        for p in doc["providers"]:
            if p.get("type") == "bitmap":
                ns, rel = p["file"].split(":", 1)
                assert f"assets/{ns}/textures/{rel}" in files, f"Missing font texture {p['file']} in {fname}"
                for row in p.get("chars", []):
                    for ch in row:
                        assert ch not in seen_cp, f"Duplicate codepoint U+{ord(ch):04X} in {fname}!"
                        seen_cp.add(ch)
    for rp, h_before in rank_hashes_before.items():
        assert hashlib.sha256(files[rp]).hexdigest() == h_before, f"Rank badge corrupted: {rp}"
    for k, v in files.items():
        if k.startswith("assets/minecraft/items/") and k.endswith(".json"):
            doc = json.loads(v.decode("utf-8"))
            ts = [int(e["threshold"]) for e in doc.get("model", {}).get("entries", [])]
            assert len(ts) == len(set(ts)), f"Duplicate CMD in {k}"

    # 5. Write V5.9 ZIP
    args.out_dir.mkdir(parents=True, exist_ok=True)
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as dst:
        for path in sorted(files.keys()):
            dst.writestr(path, files[path])
    raw_zip = buf.getvalue()
    sha1 = hashlib.sha1(raw_zip).hexdigest()
    out_zip = args.out_dir / f"apexsions-rp-{sha1[:8]}.zip"
    out_zip.write_bytes(raw_zip)

    # 6. Render Visual QA Contact Sheet
    sheet = Image.new("RGBA", (1280, 920), (16, 20, 30, 255))
    sd = ImageDraw.Draw(sheet)
    sd.text((20, 10), f"APEXSIONS RP V5.9 QA SHEET - {out_zip.name} ({len(raw_zip)/1024/1024:.2f} MB, {len(files)} files)", fill=(255, 224, 120, 255))
    # 5 painted frames
    crops = [(176, 222), (176, 186), (176, 186), (176, 204), (176, 186)]
    labels = ["U+E450 fish_hub 54", "U+E451 fish_skills 36", "U+E452 fish_delivery 36", "U+E453 fish_gear 45", "U+E454 fish_trap 36"]
    x_cur = 20
    for (ch, _, im), (cw, chh), lbl in zip(menus, crops, labels):
        scaled = im.crop((0, 0, cw, chh)).resize((230, int(chh * 230 / cw)), Image.NEAREST)
        sheet.alpha_composite(scaled, (x_cur, 36))
        sd.text((x_cur, 36 + scaled.height + 4), lbl, fill=(190, 215, 240, 255))
        x_cur += 248

    # QTE frame + sample keys + hearts
    sd.text((20, 360), "QTE DIRECTION_DANCE (U+E343 127px + 5x19px keys + hearts)", fill=(255, 214, 102, 255))
    sheet.alpha_composite(qte_frame.resize((256, 64), Image.NEAREST), (20, 384))
    for i, (di, si) in enumerate([(0, 0), (1, 1), (2, 2), (3, 2), (0, 3)]):
        sheet.alpha_composite(qte_keys[(di, si)].resize((36, 36), Image.NEAREST), (36 + i * 46, 398))
    sheet.alpha_composite(heart_full.resize((33, 33), Image.NEAREST), (296, 398))
    sheet.alpha_composite(heart_full.resize((33, 33), Image.NEAREST), (334, 398))
    sheet.alpha_composite(heart_empty.resize((33, 33), Image.NEAREST), (372, 398))

    # Lava/Void bars preview
    sheet.alpha_composite(lava_bar_raft.crop((0, 24, 166, 68)).resize((332, 88), Image.NEAREST), (430, 376))
    sheet.alpha_composite(void_bar_raft.crop((0, 24, 166, 68)).resize((332, 88), Image.NEAREST), (800, 376))
    sd.text((430, 360), "LAVA RAFT BAR (164px)", fill=(251, 146, 60, 255))
    sd.text((800, 360), "VOID RAFT BAR (164px)", fill=(192, 132, 252, 255))

    # 17 new item sprites @ 3x
    sd.text((20, 488), "17 NEW ITEMS (Lava 3037..3042, Void 3043..3048, Chum 2005..2007, Fishfinder 2201, Trap 2202)", fill=(120, 232, 255, 255))
    for i, (lbl, im) in enumerate(qa_items):
        ix = 20 + (i % 6) * 206
        iy = 514 + (i // 6) * 86
        sheet.alpha_composite(im.resize((48, 48), Image.NEAREST), (ix, iy))
        sd.text((ix + 56, iy + 16), lbl, fill=(210, 224, 240, 255))

    # 11 preserved V5.7 rank badges check strip
    sd.text((20, 774), "11 PRESERVED V5.7 OFFICIAL RANK BADGES (byte-for-byte SHA-256 identical)", fill=(255, 190, 225, 255))
    for i, rid in enumerate(OFFICIAL_RANKS):
        bim = Image.open(io.BytesIO(files[f"assets/apexsions/textures/font/rank_{rid}.png"])).convert("RGBA")
        b2 = bim.resize((bim.width * 2, bim.height * 2), Image.NEAREST)
        bx = 20 + (i % 4) * 308
        by = 800 + (i // 4) * 38
        sheet.alpha_composite(b2, (bx, by))

    qa_png = args.out_dir / "v59_rp_qa_sheet.png"
    sheet.convert("RGB").save(qa_png, quality=94)

    print(f"V5.9 BUILT OK: {out_zip}")
    print(f"  QA Sheet  : {qa_png}")
    print(f"  Files     : {len(files)}")
    print(f"  Size      : {len(raw_zip):,} bytes ({len(raw_zip)/1024/1024:.2f} MB)")
    print(f"  SHA-1     : {sha1}")
    print(f"  Ranks OK  : {len(rank_hashes_before)}/11 byte-identical")


if __name__ == "__main__":
    main()
