#!/usr/bin/env python3
"""
Apexsions Master Resource Pack V5.4 Fishing Pixel-Art HUD Layer Builder.

Cleanly layers the dedicated `apexsions:fishing_hud` font & pixel-art sprites
(wooden-gold minigame bars, color timing bars, anchor pointer, raft slider zones,
animated fisherman strain/progress meter, key prompt icons, and evaluator UI frame)
on top of the live V5.3 Master Resource Pack without touching Stellarity, rank badges,
3D rods, 3D fish, 3D weapons, 3D cosmetics, or LittleRoom audio.

Uses native Minecraft 1.19-26.4 `"type": "space"` binary pixel shifts (`\uF100..\uF118`)
for 1-pixel accurate cursor positioning and renders a simulated HUD verification PNG
prior to CDN deployment.
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import math
import zipfile
from pathlib import Path
from typing import Dict, List, Tuple

from PIL import Image, ImageDraw

DEFAULT_BASE_RP = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch\apexsions-rp-d4ebf694.zip"
)
DEFAULT_INFINITE_ZIP = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\.user_uploaded\media_1797751127420_89a9001e.zip"
)
DEFAULT_OUT_DIR = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch"
)

# Exact source PNG paths inside InfiniteFishing Resource Pack.zip -> target paths under assets/apexsions/textures/font/fishing/
SPRITE_COPY_MAP: Dict[str, str] = {
    # Bars
    "assets/infinitefishing/textures/font/bars/bar10.png": "bars/bar10.png",
    "assets/infinitefishing/textures/font/bars/bar11.png": "bars/bar11.png",
    "assets/infinitefishing/textures/font/bars/bar_color_1.png": "bars/bar_color_1.png",
    "assets/infinitefishing/textures/font/bars/bar_color_2.png": "bars/bar_color_2.png",
    "assets/infinitefishing/textures/font/bars/bar_color_3.png": "bars/bar_color_3.png",
    "assets/infinitefishing/textures/font/bars/bar_color_4.png": "bars/bar_color_4.png",
    "assets/infinitefishing/textures/font/bars/bar_color_5.png": "bars/bar_color_5.png",
    "assets/infinitefishing/textures/font/bars/bar_color_6.png": "bars/bar_color_6.png",
    "assets/infinitefishing/textures/font/bars/bar_color_7.png": "bars/bar_color_7.png",
    "assets/infinitefishing/textures/font/bars/bar_color_8.png": "bars/bar_color_8.png",
    "assets/infinitefishing/textures/font/bars/bar_color_9.png": "bars/bar_color_9.png",
    "assets/infinitefishing/textures/font/bars/bar_color_rainbow.png": "bars/bar_color_rainbow.png",
    "assets/infinitefishing/textures/font/bars/pointer.png": "bars/pointer.png",
    "assets/infinitefishing/textures/font/bars/fish_icon.png": "bars/fish_icon.png",
    "assets/infinitefishing/textures/font/bars/struggling_fish_icon.png": "bars/struggling_fish_icon.png",
    "assets/infinitefishing/textures/font/bars/judgment_area_easy.png": "bars/judgment_area_easy.png",
    "assets/infinitefishing/textures/font/bars/judgment_area_normal.png": "bars/judgment_area_normal.png",
    "assets/infinitefishing/textures/font/bars/judgment_area_hard.png": "bars/judgment_area_hard.png",
    # Icons (strain 1..9, progress 6..9, control prompts)
    "assets/infinitefishing/textures/font/icons/strain_1.png": "icons/strain_1.png",
    "assets/infinitefishing/textures/font/icons/strain_2.png": "icons/strain_2.png",
    "assets/infinitefishing/textures/font/icons/strain_3.png": "icons/strain_3.png",
    "assets/infinitefishing/textures/font/icons/strain_4.png": "icons/strain_4.png",
    "assets/infinitefishing/textures/font/icons/strain_5.png": "icons/strain_5.png",
    "assets/infinitefishing/textures/font/icons/strain_6.png": "icons/strain_6.png",
    "assets/infinitefishing/textures/font/icons/strain_7.png": "icons/strain_7.png",
    "assets/infinitefishing/textures/font/icons/strain_8.png": "icons/strain_8.png",
    "assets/infinitefishing/textures/font/icons/strain_9.png": "icons/strain_9.png",
    "assets/infinitefishing/textures/font/icons/progress_6.png": "icons/progress_6.png",
    "assets/infinitefishing/textures/font/icons/progress_7.png": "icons/progress_7.png",
    "assets/infinitefishing/textures/font/icons/progress_8.png": "icons/progress_8.png",
    "assets/infinitefishing/textures/font/icons/progress_9.png": "icons/progress_9.png",
    "assets/infinitefishing/textures/font/icons/left_click.png": "icons/left_click.png",
    "assets/infinitefishing/textures/font/icons/right_click.png": "icons/right_click.png",
    "assets/infinitefishing/textures/font/icons/shift.png": "icons/shift.png",
    "assets/infinitefishing/textures/font/icons/space.png": "icons/space.png",
    "assets/infinitefishing/textures/font/icons/barrier.png": "icons/barrier.png",
    # Custom UI frame
    "assets/infinitefishing/textures/font/ui/evaluator.png": "ui/evaluator.png",
}

# Canonical glyph specifications: (unicode_char, relative_texture_path, height, ascent)
GLYPH_SPECS: List[Tuple[str, str, int, int]] = [
    # Bars (exact proven InfiniteFishing/CustomFishing baseline: height=128, ascent=48)
    ("\uE301", "bars/bar10.png", 128, 48),
    ("\uE302", "bars/bar11.png", 128, 48),
    ("\uE303", "bars/bar_color_1.png", 128, 48),
    ("\uE304", "bars/bar_color_2.png", 128, 48),
    ("\uE305", "bars/bar_color_3.png", 128, 48),
    ("\uE306", "bars/bar_color_4.png", 128, 48),
    ("\uE307", "bars/bar_color_5.png", 128, 48),
    ("\uE308", "bars/bar_color_6.png", 128, 48),
    ("\uE309", "bars/bar_color_7.png", 128, 48),
    ("\uE30A", "bars/bar_color_8.png", 128, 48),
    ("\uE30B", "bars/bar_color_9.png", 128, 48),
    ("\uE30C", "bars/bar_color_rainbow.png", 128, 48),
    # Overlays (center aligned inside bar cavity y=37..55 when bar baseline is ascent=48)
    ("\uE310", "bars/pointer.png", 30, 22),
    ("\uE311", "bars/fish_icon.png", 9, 6),
    ("\uE312", "bars/struggling_fish_icon.png", 9, 8),
    ("\uE313", "bars/struggling_fish_icon.png", 9, 6),
    ("\uE314", "bars/struggling_fish_icon.png", 9, 4),
    ("\uE315", "bars/judgment_area_easy.png", 128, 48),
    ("\uE316", "bars/judgment_area_normal.png", 128, 48),
    ("\uE317", "bars/judgment_area_hard.png", 128, 48),
    # Fisherman Strain & Progress frames (for Title 4x display)
    ("\uE320", "icons/strain_1.png", 14, 13),
    ("\uE321", "icons/strain_2.png", 14, 13),
    ("\uE322", "icons/strain_3.png", 14, 13),
    ("\uE323", "icons/strain_4.png", 14, 13),
    ("\uE324", "icons/strain_5.png", 14, 13),
    ("\uE325", "icons/strain_6.png", 14, 13),
    ("\uE326", "icons/strain_7.png", 14, 13),
    ("\uE327", "icons/strain_8.png", 14, 13),
    ("\uE328", "icons/strain_9.png", 14, 13),
    ("\uE329", "icons/progress_6.png", 14, 13),
    ("\uE32A", "icons/progress_7.png", 14, 13),
    ("\uE32B", "icons/progress_8.png", 14, 13),
    ("\uE32C", "icons/progress_9.png", 14, 13),
    # Control prompt icons (for ActionBar 1x display)
    ("\uE330", "icons/left_click.png", 10, 9),
    ("\uE331", "icons/right_click.png", 10, 9),
    ("\uE332", "icons/shift.png", 9, 8),
    ("\uE333", "icons/space.png", 9, 8),
    ("\uE334", "icons/barrier.png", 10, 9),
    # Custom Scales / Evaluator GUI Frame
    ("\uE340", "ui/evaluator.png", 256, 40),
]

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


def encode_px_shift(px: int) -> str:
    """Encodes an exact signed pixel cursor shift using binary space glyphs."""
    if px == 0:
        return ""
    neg = px < 0
    rem = abs(px)
    out: List[str] = []
    for bit in range(8, -1, -1):
        val = 1 << bit
        while rem >= val:
            out.append(chr((0xF100 if neg else 0xF110) + bit))
            rem -= val
    return "".join(out)


def build_font_json() -> dict:
    providers: List[dict] = [{"type": "space", "advances": SPACE_ADVANCES}]
    for ch, rel_path, height, ascent in GLYPH_SPECS:
        providers.append(
            {
                "type": "bitmap",
                "file": f"apexsions:font/fishing/{rel_path}",
                "height": height,
                "ascent": ascent,
                "chars": [ch],
            }
        )
    return {"providers": providers}


def simulate_hud_preview(textures: Dict[str, bytes], out_png: Path) -> None:
    """
    Simulates Minecraft's exact BitmapProvider cursor advance & baseline math to visually
    verify all 3 minigame HUD modes before publishing the resource pack.
    """
    glyph_map = {ch: (rel, h, a) for ch, rel, h, a in GLYPH_SPECS}
    loaded_imgs = {rel: Image.open(io.BytesIO(raw)).convert("RGBA") for rel, raw in textures.items()}

    def glyph_advance(ch: str) -> int:
        if ch in SPACE_ADVANCES:
            return SPACE_ADVANCES[ch]
        rel, h, _ = glyph_map[ch]
        im = loaded_imgs[rel]
        bb = im.getbbox()
        raw_w = bb[2] if bb else im.width
        scale = h / im.height
        return int(0.5 + raw_w * scale) + 1

    def render_sequence(canvas: Image.Image, seq: str, origin_x: int, baseline_y: int, zoom: int = 2) -> None:
        cursor = 0
        for ch in seq:
            if ch in SPACE_ADVANCES:
                cursor += SPACE_ADVANCES[ch]
                continue
            rel, h, a = glyph_map[ch]
            im = loaded_imgs[rel]
            scale = (h / im.height) * zoom
            rw = max(1, int(round(im.width * scale)))
            rh = max(1, int(round(im.height * scale)))
            scaled = im.resize((rw, rh), Image.NEAREST)
            draw_x = origin_x + cursor * zoom
            draw_y = baseline_y - int(round(a * zoom))
            canvas.alpha_composite(scaled, (draw_x, draw_y))
            cursor += glyph_advance(ch)

    # Exact advances computed directly from textures (must match FishingHudRenderer.java constants!)
    adv_bar10 = glyph_advance("\uE301")   # 164
    adv_bar11 = glyph_advance("\uE302")   # 223
    adv_color1 = glyph_advance("\uE303")  # 185
    adv_raft = glyph_advance("\uE316")    # 37
    adv_fish = glyph_advance("\uE311")    # 15
    adv_ptr = glyph_advance("\uE310")     # 6
    print(
        f"VERIFIED_ADVANCES: bar10={adv_bar10}, bar11={adv_bar11}, color1={adv_color1}, "
        f"raft_easy={glyph_advance(chr(0xE315))}, raft_norm={adv_raft}, raft_hard={glyph_advance(chr(0xE317))}, "
        f"fish={adv_fish}, pointer={adv_ptr}"
    )

    canvas = Image.new("RGBA", (980, 620), (22, 27, 38, 255))
    draw = ImageDraw.Draw(canvas)

    # 1. Mode 1: BALANCE_RAFT (bar10 + judgment_area_normal + fish_icon + progress_7 in title)
    draw.text((24, 18), "MODE 1: BALANCE_RAFT (Fisch Raft + Swimming Fish + Fisherman Progress)", fill=(130, 215, 255, 255))
    render_sequence(canvas, "\uE32A", 430, 108, zoom=3)
    raft_x = 68  # left edge of raft inside bar10 (10..153)
    fish_x = 80  # left edge of fish inside bar10
    seq1 = (
        "\uE301"
        + encode_px_shift(-adv_bar10 + raft_x)
        + "\uE316"
        + encode_px_shift(-(raft_x + adv_raft) + fish_x)
        + "\uE311"
        + encode_px_shift(adv_bar10 - (fish_x + adv_fish))
    )
    render_sequence(canvas, seq1, 300, 170, zoom=2)

    # 2. Mode 2: TIMING_ANCHOR (bar_color_1 + swinging anchor pointer + progress_8)
    draw.text((24, 215), "MODE 2: TIMING_ANCHOR (Color Zone Bar + Swinging Anchor Pointer)", fill=(250, 210, 90, 255))
    render_sequence(canvas, "\uE32B", 430, 305, zoom=3)
    ptr_x = 89  # dead center of green zone (84..99) on bar_color_1
    seq2 = (
        "\uE303"
        + encode_px_shift(-adv_color1 + ptr_x)
        + "\uE310"
        + encode_px_shift(adv_color1 - (ptr_x + adv_ptr))
    )
    render_sequence(canvas, seq2, 280, 368, zoom=2)

    # 3. Mode 3: TENSION_PULL (bar11 + struggling fish + strain_8 red warning!)
    draw.text((24, 415), "MODE 3: TENSION_PULL (Finish-Line Bar + Struggling Fish + Strain Meter)", fill=(255, 130, 130, 255))
    render_sequence(canvas, "\uE327", 430, 505, zoom=3)
    t_fish_x = 110  # pulling left toward finish line at x=20
    seq3 = (
        "\uE302"
        + encode_px_shift(-adv_bar11 + t_fish_x)
        + "\uE312"
        + encode_px_shift(adv_bar11 - (t_fish_x + adv_fish))
    )
    render_sequence(canvas, seq3, 240, 568, zoom=2)

    out_png.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out_png)
    print(f"Saved simulated HUD verification PNG -> {out_png}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Build Master RP V5.4 with Fishing Pixel-Art HUD")
    parser.add_argument("--base-zip", type=Path, default=DEFAULT_BASE_RP)
    parser.add_argument("--infinite-zip", type=Path, default=DEFAULT_INFINITE_ZIP)
    parser.add_argument("--out-dir", type=Path, default=DEFAULT_OUT_DIR)
    args = parser.parse_args()

    if not args.base_zip.exists():
        raise FileNotFoundError(f"Base RP not found: {args.base_zip}")
    if not args.infinite_zip.exists():
        raise FileNotFoundError(f"InfiniteFishing ZIP not found: {args.infinite_zip}")

    # 1. Extract pixel-art PNGs from InfiniteFishing Resource Pack.zip
    extracted_textures: Dict[str, bytes] = {}
    with zipfile.ZipFile(args.infinite_zip, "r") as outer:
        rp_bytes = outer.read("InfiniteFishing Resource Pack.zip")
        with zipfile.ZipFile(io.BytesIO(rp_bytes), "r") as inner:
            for src_path, rel_target in SPRITE_COPY_MAP.items():
                if src_path not in inner.namelist():
                    raise FileNotFoundError(f"Missing texture in InfiniteFishing RP: {src_path}")
                extracted_textures[rel_target] = inner.read(src_path)

    # 2. Simulate & save visual verification PNG
    preview_png = args.out_dir / "v54_fishing_hud_preview.png"
    simulate_hud_preview(extracted_textures, preview_png)

    # 3. Merge cleanly onto Base RP V5.3 -> new V5.4 content-addressed ZIP
    font_json_bytes = (json.dumps(build_font_json(), indent=2, ensure_ascii=False) + "\n").encode("utf-8")
    new_entries: Dict[str, bytes] = {
        "assets/apexsions/font/fishing_hud.json": font_json_bytes,
    }
    for rel_target, png_bytes in extracted_textures.items():
        new_entries[f"assets/apexsions/textures/font/fishing/{rel_target}"] = png_bytes

    buf = io.BytesIO()
    preserved = 0
    with zipfile.ZipFile(args.base_zip, "r") as src, zipfile.ZipFile(buf, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as dst:
        for info in src.infolist():
            if info.filename in new_entries:
                continue
            dst.writestr(info, src.read(info.filename))
            preserved += 1
        for path, raw in sorted(new_entries.items()):
            dst.writestr(path, raw)

    final_bytes = buf.getvalue()
    sha1 = hashlib.sha1(final_bytes).hexdigest()
    out_zip = args.out_dir / f"apexsions-rp-{sha1[:8]}.zip"
    out_zip.write_bytes(final_bytes)

    # 4. Validate zero broken font references inside output zip
    with zipfile.ZipFile(out_zip, "r") as vz:
        all_names = set(vz.namelist())
        fdoc = json.loads(vz.read("assets/apexsions/font/fishing_hud.json").decode("utf-8"))
        for prov in fdoc["providers"]:
            if prov["type"] == "bitmap":
                ns, p = prov["file"].split(":", 1)
                expected = f"assets/{ns}/textures/{p}"
                assert expected in all_names, f"Missing font texture: {expected}"
        assert "assets/minecraft/textures/entity/fishing_hook.png" in all_names, "Missing legacy fishing_hook.png"
        assert "assets/minecraft/textures/entity/fishing/fishing_hook.png" in all_names, "Missing 26.1+ fishing_hook.png"

    print(f"V5.4 BUILT OK: {out_zip}")
    print(f"  Preserved entries : {preserved}")
    print(f"  Added HUD entries : {len(new_entries)}")
    print(f"  Size              : {len(final_bytes):,} bytes")
    print(f"  SHA-1             : {sha1}")


if __name__ == "__main__":
    main()
