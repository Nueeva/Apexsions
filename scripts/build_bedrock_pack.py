#!/usr/bin/env python3
"""
Apexsions Bedrock Resource Pack Builder (GeyserMC / Bedrock Edition).
Generates Apexsions-Bedrock-RP.mcpack containing font/glyph_E1.png so Bedrock
players see the exact same Royal Civilization Pixel-Craft Rank Cards, Kingdom
Emblems, and Chat Channel Badges as Java Edition.

Grid layout (16x16 tiles of 64x64 px = 1024x1024 px):
  - 0xE101..0xE10B : Compact 1-tile square Rank Crests (fallback safety)
  - 0xE111..0xE114 : 4 Kingdom Emblems (Zenithar, Solterra, Sylvamoor, Aetherion)
  - 0xE121..0xE123 : 3 Chat Channel Micro-Badges (G, K, S)
  - 0xE140..0xE17F : Multi-tile Full-Width Pixel-Art Rank Cards for all 11 ranks
"""

import json
import math
import sys
import zipfile
from pathlib import Path
from PIL import Image

# Import badge generators from the master Java RP builder (single source of truth)
SCRIPTS_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPTS_DIR))
import build_resource_pack as jrp

TILE = 16
GRID = 16
SHEET_SIZE = TILE * GRID  # 256 x 256 (standard 1x Bedrock glyph_E1.png line height!)

# Deterministic UUIDs for Apexsions Bedrock Resource Pack
HEADER_UUID = "a4e51001-b3d0-4c9a-9f11-202612150001"
MODULE_UUID = "a4e51001-b3d0-4c9a-9f11-202612150002"


def paste_tile(sheet: Image.Image, codepoint: int, tile_img: Image.Image) -> None:
    low = codepoint & 0xFF
    row = (low >> 4) & 0x0F
    col = low & 0x0F
    sheet.paste(tile_img, (col * TILE, row * TILE))


def build_glyph_e1() -> tuple[Image.Image, dict[str, str]]:
    sheet = Image.new("RGBA", (SHEET_SIZE, SHEET_SIZE), (0, 0, 0, 0))
    bedrock_rank_sequences: dict[str, str] = {}

    # 1. Place Kingdom Emblems (0xE111..0xE114)
    for key, ch, primary, accent in jrp.KINGDOM_SPECS:
        cp = ord(ch)
        emblem = jrp.make_kingdom_emblem(key, primary, accent)
        scaled = emblem.resize((TILE, TILE), Image.Resampling.NEAREST)
        paste_tile(sheet, cp, scaled)

    # 2. Place Channel Badges (0xE121..0xE123)
    for key, ch, letter, hex_col in jrp.CHANNEL_SPECS:
        cp = ord(ch)
        badge = jrp.make_channel_pill(letter, hex_col)
        # Crop trailing 2px Java spacer and center vertically inside 64x64
        w_crop = max(1, badge.width - 2)
        cropped = badge.crop((0, 0, w_crop, badge.height))
        scale = min(TILE // cropped.width, (TILE - 8) // cropped.height)
        scale = max(1, scale)
        resized = cropped.resize((cropped.width * scale, cropped.height * scale), Image.Resampling.NEAREST)
        tile = Image.new("RGBA", (TILE, TILE), (0, 0, 0, 0))
        y_off = (TILE - resized.height) // 2
        tile.paste(resized, (0, y_off))
        paste_tile(sheet, cp, tile)

    # 3. Place Full-Width Multi-Tile Rank Cards (starting at 0xE140)
    next_cp = 0xE140
    for key, java_ch, label, primary, accent, icon_key, ornate, muted in jrp.RANK_SPECS:
        # 3a. Also place a centered square icon crest at the original Java codepoint (0xE101..0xE10B)
        #     as safety fallback in case any plugin emits the single char to Bedrock.
        badge_raw = jrp.make_rank_badge(label, primary, accent, icon_key, ornate=ornate, muted=muted)
        # badge_raw is 2x-retina (22px tall); downsample 0.5x -> 11px tall inside standard 16px Bedrock cell
        # so glyphs match standard 1x Bedrock chat line height instead of rendering 4x oversized!
        badge_clean = badge_raw.crop((0, 0, max(1, badge_raw.width - 4), badge_raw.height))

        sw = max(1, badge_clean.width // 2)
        sh = max(1, min(TILE, badge_clean.height // 2))
        scaled_badge = badge_clean.resize((sw, sh), Image.Resampling.NEAREST)
        y_off = max(0, (TILE - sh) // 2)

        num_tiles = math.ceil(sw / TILE)
        seq_chars = []
        for idx in range(num_tiles):
            x0 = idx * TILE
            x1 = min(sw, x0 + TILE)
            slice_w = x1 - x0
            tile = Image.new("RGBA", (TILE, TILE), (0, 0, 0, 0))
            chunk = scaled_badge.crop((x0, 0, x1, sh))
            tile.paste(chunk, (0, y_off))
            paste_tile(sheet, next_cp, tile)
            seq_chars.append(chr(next_cp))
            next_cp += 1

        bedrock_rank_sequences[key] = "".join(seq_chars)

        # Put first tile (left crest) at 0xE101..0xE10B too so single-char is never blank
        first_tile = Image.new("RGBA", (TILE, TILE), (0, 0, 0, 0))
        first_chunk = scaled_badge.crop((0, 0, min(sw, TILE), sh))
        first_tile.paste(first_chunk, (0, y_off))
        paste_tile(sheet, ord(java_ch), first_tile)

    assert next_cp <= 0xE1FF, f"Exceeded glyph_E1.png capacity: {hex(next_cp)}"
    return sheet, bedrock_rank_sequences


def build_mcpack(out_path: Path) -> dict[str, str]:
    sheet, seqs = build_glyph_e1()

    # Create a clean 128x128 pack icon from the Ancestor crown badge
    icon = Image.new("RGBA", (128, 128), (13, 18, 31, 255))
    emblem = jrp.make_kingdom_emblem("zenithar", "#f5c542", "#fef08a").resize((96, 96), Image.Resampling.NEAREST)
    icon.paste(emblem, (16, 16), emblem)

    manifest = {
        "format_version": 2,
        "header": {
            "name": "Apexsions Official Bedrock UI",
            "description": "Royal Civilization Rank Cards & Kingdom Badges for Apexsions (Bedrock Edition).",
            "uuid": HEADER_UUID,
            "version": [1, 0, 0],
            "min_engine_version": [1, 20, 0],
        },
        "modules": [
            {
                "type": "resources",
                "uuid": MODULE_UUID,
                "version": [1, 0, 0],
            }
        ],
    }

    out_path.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out_path, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("manifest.json", json.dumps(manifest, indent=2))
        import io
        buf_sheet = io.BytesIO()
        sheet.save(buf_sheet, format="PNG")
        zf.writestr("font/glyph_E1.png", buf_sheet.getvalue())

        buf_icon = io.BytesIO()
        icon.save(buf_icon, format="PNG")
        zf.writestr("pack_icon.png", buf_icon.getvalue())

    print(f"Built {out_path} ({out_path.stat().st_size:,} bytes)")
    for k, s in seqs.items():
        hexes = "".join(f"\\u{ord(c):04X}" for c in s)
        print(f"  {k:10s} -> {len(s)} tiles : {hexes}")
    return seqs


if __name__ == "__main__":
    out = SCRIPTS_DIR.parent / "Minecraft" / "resourcepack" / "Apexsions-Bedrock-RP.mcpack"
    build_mcpack(out)
