#!/usr/bin/env python3
"""
Apexsions RP V6.5 Builder — Adds Tier IV Duke Pink Tulip Rank Badge (U+E10C) on top of V6.4.

Preserves byte-identical:
- All 11/11 V5.7 official rank badges (U+E101..U+E10B)
- All 48/48 Pure Roblox Fisch V3 fish (CMD 3001..3048)
- All 211 V6.4 multi-frame 3D VFX models (CMD 6101..6357)
- All 33 pro combat SFX + all 291 .ogg audio files
- All 13/13 kingdom_hud_v1 sprites & boss_bar/pink_* alpha (0,0)
- All overlay_assets_* folders & Stellarity font providers

Generates:
- <out-dir>/apexsions-rp-<sha8>.zip (and retains previous live base zip alongside for dual-version rollout)
- <preview-out> 4x NEAREST contact sheet of all 12 official rank badges on a dark chat backdrop
"""
from __future__ import annotations

import argparse
import hashlib
import io
import json
import os
import shutil
import sys
import urllib.request
import uuid
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw

REPO_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(REPO_ROOT / "scripts"))
import build_resource_pack as brp  # noqa: E402

BASE_URL = "https://pack.apexsions.com/apexsions-rp-dbb1033b.zip"
BASE_SHA1 = "dbb1033b3211a4cfc8f5f48d897846ddb54ad2a4"
MAX_PAGES_BYTES = 24_500_000

IMMUTABLE_PREFIXES = (
    "assets/apexsions/textures/font/rank_ancestor.png",
    "assets/apexsions/textures/font/rank_architect.png",
    "assets/apexsions/textures/font/rank_overseer.png",
    "assets/apexsions/textures/font/rank_warden.png",
    "assets/apexsions/textures/font/rank_herald.png",
    "assets/apexsions/textures/font/rank_sions.png",
    "assets/apexsions/textures/font/rank_emperor.png",
    "assets/apexsions/textures/font/rank_sovereign.png",
    "assets/apexsions/textures/font/rank_archon.png",
    "assets/apexsions/textures/font/rank_ascendant.png",
    "assets/apexsions/textures/font/rank_wanderer.png",
    "assets/minecraft/textures/gui/sprites/boss_bar/pink_background.png",
    "assets/minecraft/textures/gui/sprites/boss_bar/pink_progress.png",
)


def sha1_bytes(data: bytes) -> str:
    return hashlib.sha1(data).hexdigest()


def ensure_base_zip(cache_path: Path) -> bytes:
    if cache_path.exists():
        data = cache_path.read_bytes()
        if sha1_bytes(data) == BASE_SHA1:
            return data
    cache_path.parent.mkdir(parents=True, exist_ok=True)
    req = urllib.request.Request(BASE_URL, headers={"User-Agent": "Mozilla/5.0"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        data = resp.read()
    actual = sha1_bytes(data)
    assert actual == BASE_SHA1, f"Base SHA-1 mismatch: {actual} != {BASE_SHA1}"
    cache_path.write_bytes(data)
    return data


def render_preview(badge_pngs: dict[str, bytes], out_path: Path) -> None:
    scale = 3
    pad = 16
    row_h = 22 * scale + 12
    width = 820
    height = pad * 2 + 34 + len(brp.RANK_SPECS) * row_h
    canvas = Image.new("RGBA", (width, height), (20, 22, 30, 255))
    draw = ImageDraw.Draw(canvas)
    draw.text((pad, pad), "Apexsions V6.5 - 12 Official Rank Badges (3x NEAREST, U+E101..U+E10C)", fill=(245, 197, 66, 255))

    y = pad + 34
    for key, ch, label, primary, accent, icon_key, ornate, muted in brp.RANK_SPECS:
        code = f"U+{ord(ch):04X}"
        img = Image.open(io.BytesIO(badge_pngs[key])).convert("RGBA")
        up = img.resize((img.width * scale, img.height * scale), Image.Resampling.NEAREST)
        draw.rectangle((pad, y - 4, width - pad, y + up.height + 4), fill=(30, 33, 45, 255), outline=(56, 62, 82, 255))
        draw.text((pad + 10, y + up.height // 2 - 5), f"{code}  {key:<10}", fill=(203, 213, 225, 255))
        canvas.alpha_composite(up, (pad + 170, y))
        draw.text((width - pad - 140, y + up.height // 2 - 5), f"({img.width}x{img.height}px)" + ("  NEW" if key == "duke" else ""), fill=(244, 114, 182, 255) if key == "duke" else (148, 163, 184, 255))
        y += row_h

    out_path.parent.mkdir(parents=True, exist_ok=True)
    canvas.convert("RGB").save(out_path, optimize=True)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--cache-base", required=True)
    parser.add_argument("--out-dir", required=True)
    parser.add_argument("--preview-out", required=True)
    args = parser.parse_args()

    cache_path = Path(args.cache_base)
    out_dir = Path(args.out_dir)
    preview_out = Path(args.preview_out)

    base_bytes = ensure_base_zip(cache_path)
    base_entries: dict[str, bytes] = {}
    with zipfile.ZipFile(io.BytesIO(base_bytes), "r") as zin:
        for info in zin.infolist():
            if not info.is_dir():
                base_entries[info.filename] = zin.read(info.filename)

    # Check V6.4 base invariants
    old_badge_hashes = {p: sha1_bytes(base_entries[p]) for p in IMMUTABLE_PREFIXES}
    old_fish_hashes = {
        k: sha1_bytes(v) for k, v in base_entries.items()
        if k.startswith("assets/apexsions/textures/item/fish_") or k.startswith("assets/apexsions/models/item/fish_")
    }
    old_hud_hashes = {
        k: sha1_bytes(v) for k, v in base_entries.items()
        if "kingdom_hud" in k or k.startswith("overlay_assets_")
    }
    assert len(old_fish_hashes) >= 48, f"Unexpectedly few fish assets: {len(old_fish_hashes)}"

    # Generate rank_duke.png using exact build_resource_pack.py routine (same 2px trailing spacer + height 9, ascent 8)
    duke_spec = [s for s in brp.RANK_SPECS if s[0] == "duke"][0]
    _, duke_ch, duke_label, duke_primary, duke_accent, duke_icon, duke_ornate, duke_muted = duke_spec
    duke_img = brp.make_rank_badge(duke_label, duke_primary, duke_accent, duke_icon, ornate=duke_ornate, muted=duke_muted)
    buf = io.BytesIO()
    duke_img.save(buf, format="PNG", optimize=True)
    duke_png = buf.getvalue()

    # Copy base entries cleanly and inject duke texture + font provider
    out_entries = dict(base_entries)
    duke_tex_path = "assets/apexsions/textures/font/rank_duke.png"
    out_entries[duke_tex_path] = duke_png

    font_json_path = "assets/minecraft/font/default.json"
    font_data = json.loads(out_entries[font_json_path].decode("utf-8"))
    providers = font_data["providers"]

    # Remove any prior rank_duke entry to stay idempotent
    providers = [p for p in providers if p.get("file") != "apexsions:font/rank_duke.png"]
    duke_provider = {
        "type": "bitmap",
        "file": "apexsions:font/rank_duke.png",
        "ascent": 8,
        "height": 9,
        "chars": [duke_ch],
    }
    inserted = False
    for idx, prov in enumerate(providers):
        if prov.get("file") == "apexsions:font/rank_overseer.png":
            providers.insert(idx + 1, duke_provider)
            inserted = True
            break
    if not inserted:
        providers.append(duke_provider)
    font_data["providers"] = providers
    out_entries[font_json_path] = json.dumps(font_data, ensure_ascii=False, indent=2).encode("utf-8")

    # Verify byte-identity of all locked V6.4 assets
    for p, expected_hash in old_badge_hashes.items():
        assert sha1_bytes(out_entries[p]) == expected_hash, f"Immutable badge mutated: {p}"
    for p, expected_hash in old_fish_hashes.items():
        assert sha1_bytes(out_entries[p]) == expected_hash, f"Immutable fish mutated: {p}"
    for p, expected_hash in old_hud_hashes.items():
        assert sha1_bytes(out_entries[p]) == expected_hash, f"Immutable HUD/overlay mutated: {p}"

    # Verify pink bossbar stays 100% transparent (alpha 0)
    for bb in (
        "assets/minecraft/textures/gui/sprites/boss_bar/pink_background.png",
        "assets/minecraft/textures/gui/sprites/boss_bar/pink_progress.png",
    ):
        bb_img = Image.open(io.BytesIO(out_entries[bb])).convert("RGBA")
        alpha_ext = bb_img.getchannel("A").getextrema()
        assert alpha_ext == (0, 0), f"Bossbar {bb} alpha not (0,0): {alpha_ext}"

    # Deterministic zip build
    zbuf = io.BytesIO()
    with zipfile.ZipFile(zbuf, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zout:
        for name in sorted(out_entries.keys()):
            zi = zipfile.ZipInfo(name, date_time=(2026, 12, 28, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_DEFLATED
            zi.external_attr = 0o644 << 16
            zout.writestr(zi, out_entries[name])
    zip_bytes = zbuf.getvalue()
    assert len(zip_bytes) < MAX_PAGES_BYTES, f"Pack zip exceeds cap: {len(zip_bytes)} >= {MAX_PAGES_BYTES}"

    new_sha1 = sha1_bytes(zip_bytes)
    new_sha8 = new_sha1[:8]
    new_uuid = str(uuid.uuid5(uuid.NAMESPACE_URL, f"https://pack.apexsions.com/apexsions-rp-{new_sha8}.zip"))
    new_name = f"apexsions-rp-{new_sha8}.zip"

    if out_dir.exists():
        shutil.rmtree(out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    # Dual-version rollout: retain previous live V6.4 zip alongside V6.5
    (out_dir / "apexsions-rp-dbb1033b.zip").write_bytes(base_bytes)
    (out_dir / new_name).write_bytes(zip_bytes)

    badge_pngs = {
        key: out_entries[f"assets/apexsions/textures/font/rank_{key}.png"]
        for key, *_ in brp.RANK_SPECS
    }
    render_preview(badge_pngs, preview_out)

    print(f"V6.5 PACK BUILT OK")
    print(f"FILE={new_name}")
    print(f"URL=https://pack.apexsions.com/{new_name}")
    print(f"BYTES={len(zip_bytes)}")
    print(f"MIB={len(zip_bytes) / (1024 * 1024):.2f}")
    print(f"SHA1={new_sha1}")
    print(f"UUID={new_uuid}")
    print(f"FILES={len(out_entries)}")
    print(f"DUKE_TEX_SIZE={duke_img.width}x{duke_img.height}px ({len(duke_png)} B)")
    print(f"IMMUTABLE_BADGES=11/11 OK | IMMUTABLE_FISH={len(old_fish_hashes)} OK | PREVIEW={preview_out}")


if __name__ == "__main__":
    main()
