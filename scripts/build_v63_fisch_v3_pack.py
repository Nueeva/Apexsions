#!/usr/bin/env python3
"""Build & strictly validate Apexsions Resource Pack V6.3 (48/48 Fisch V3 Fish).

Layers all 48 approved Pure Roblox Fisch V3 models & 128x128 RGBA atlases onto
the live V6.2 base pack while preserving every non-fish asset byte-identically:
- 11/11 V5.7 rank badges (assets/apexsions/textures/font/rank_*.png)
- All kingdom_hud_v1 sprites & transparent boss_bar/pink_*.png
- CMD 5086 netherite_sword weapon mapping
- 14 OGG SFX/BGM tracks, overlay_assets_*, and font/default.json
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import sys
import uuid
import zipfile
from pathlib import Path
from typing import Dict, List, Optional, Tuple

import numpy as np
import yaml
from PIL import Image, ImageDraw, ImageFont

DEFAULT_BASE_RP = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch\v60_rp_out\apexsions-rp-7a8d16d8.zip"
)
DEFAULT_FISCH_DIR = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch\fisch_v3_models"
)
DEFAULT_LOOT_YML = (
    Path(__file__).resolve().parent.parent
    / "Minecraft"
    / "plugins"
    / "ApexsionsFishing"
    / "src"
    / "main"
    / "resources"
    / "loot.yml"
)
DEFAULT_OUT_DIR = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch\v63_rp_out"
)
SCRATCH_RENDER_DIR = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch"
)

VALID_ANGLES = {-45.0, -22.5, 0.0, 22.5, 45.0}
MAX_CLOUDFLARE_BYTES = 24_500_000
SPOTCHECK_IDS = [
    ("river_gudgeon", -56.0, 14.0),
    ("anemone_clownfish", -54.0, 14.0),
    ("blacktip_reef_shark", -64.0, 12.0),
    ("royal_kohaku_koi", -54.0, 16.0),
    ("inferno_leviathan", -56.0, 16.0),
    ("abyssal_void_dragon", -58.0, 18.0),
]


def sanitize_and_validate_model(doc: dict, fish_id: str) -> dict:
    clean = dict(doc)
    clean.pop("credit", None)
    clean.pop("groups", None)
    clean["texture_size"] = [128, 128]
    tex_key = f"apexsions:item/fv3_{fish_id}"
    clean["textures"] = {"0": tex_key, "particle": tex_key}

    elements = clean.get("elements")
    if not isinstance(elements, list) or not elements:
        raise ValueError(f"{fish_id}: model has no elements")

    sanitized_els: List[dict] = []
    for idx, el in enumerate(elements):
        item = dict(el)
        item.pop("color", None)
        for bound_key in ("from", "to"):
            coords = item.get(bound_key)
            if not isinstance(coords, list) or len(coords) != 3:
                raise ValueError(f"{fish_id} el[{idx}].{bound_key} invalid: {coords}")
            for v in coords:
                if not (-16.0 <= float(v) <= 32.0):
                    raise ValueError(f"{fish_id} el[{idx}].{bound_key} out of [-16,32]: {coords}")
        for d in range(3):
            if float(item["from"][d]) > float(item["to"][d]):
                raise ValueError(f"{fish_id} el[{idx}] inverted bounds: {item['from']} > {item['to']}")
        rot = item.get("rotation")
        if rot is not None:
            ang = float(rot.get("angle", 0.0))
            if ang not in VALID_ANGLES:
                raise ValueError(f"{fish_id} el[{idx}] invalid rotation angle: {ang}")
            if rot.get("axis") not in ("x", "y", "z"):
                raise ValueError(f"{fish_id} el[{idx}] invalid rotation axis: {rot.get('axis')}")
        faces = item.get("faces", {})
        if not faces:
            raise ValueError(f"{fish_id} el[{idx}] has no faces")
        for fn, fd in faces.items():
            tref = fd.get("texture", "")
            if tref != "#0" or "missing" in tref.lower():
                raise ValueError(f"{fish_id} el[{idx}].{fn} invalid texture ref: {tref}")
            uv = fd.get("uv", [])
            if len(uv) != 4 or any(not (0.0 <= float(u) <= 16.0) for u in uv):
                raise ValueError(f"{fish_id} el[{idx}].{fn} invalid uv: {uv}")
        sanitized_els.append(item)
    clean["elements"] = sanitized_els
    return clean


def verify_png_bytes(raw: bytes, expected_size: Optional[Tuple[int, int]] = None, label: str = "") -> Image.Image:
    im = Image.open(io.BytesIO(raw)).convert("RGBA")
    if expected_size is not None and im.size != expected_size:
        raise ValueError(f"{label}: expected PNG {expected_size}, got {im.size}")
    return im


def check_item_dispatch(files: Dict[str, bytes], mat: str, expected_cmd: int) -> str:
    item_path = f"assets/minecraft/items/{mat}.json"
    if item_path not in files:
        raise ValueError(f"Missing item definition: {item_path}")
    doc = json.loads(files[item_path].decode("utf-8"))
    entries = doc.get("model", {}).get("entries", [])
    for entry in entries:
        if int(entry.get("threshold", -1)) == expected_cmd:
            ref = entry.get("model", {}).get("model", "")
            if not ref or ":" not in ref:
                raise ValueError(f"{item_path} CMD {expected_cmd} has invalid model ref: {ref}")
            return ref
    raise ValueError(f"{item_path} missing range_dispatch entry for CMD {expected_cmd}")


def render_spotcheck(zip_path: Path, loot_fishes: dict, out_png: Path) -> None:
    sys.path.insert(0, str(SCRATCH_RENDER_DIR))
    import render_48_fish_preview as r48  # noqa: E402

    cols, rows = 3, 2
    cw, ch = 360, 240
    canvas = Image.new("RGBA", (cols * cw + 40, rows * ch + 90), (11, 15, 25, 255))
    draw = ImageDraw.Draw(canvas)
    try:
        font_title = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 22)
        font_card = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 14)
        font_meta = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 12)
    except Exception:
        font_title = font_card = font_meta = ImageFont.load_default()

    draw.text((22, 18), "RP V6.3 Packed-Zip Spot Check (6 Tier Fisch V3)", fill=(244, 239, 230, 255), font=font_title)
    draw.text((22, 48), f"Source: {zip_path.name}", fill=(148, 163, 184, 255), font=font_meta)

    tex_cache: Dict[str, Optional[np.ndarray]] = {}
    with zipfile.ZipFile(zip_path, "r") as z:
        item_maps: Dict[Tuple[str, int], str] = {}
        for mat in ("cod", "salmon", "tropical_fish", "pufferfish", "heart_of_the_sea", "nautilus_shell"):
            p = f"assets/minecraft/items/{mat}.json"
            if p in z.namelist():
                doc = json.loads(z.read(p).decode("utf-8"))
                for e in doc.get("model", {}).get("entries", []):
                    item_maps[(mat, int(e["threshold"]))] = e["model"]["model"]

        for idx, (fid, yaw, pitch) in enumerate(SPOTCHECK_IDS):
            info = loot_fishes[fid]
            mat = str(info.get("material", "COD")).lower()
            cmd = int(info["custom-model-data"])
            rar = str(info.get("rarity", "COMMON")).upper()
            ref = item_maps[(mat, cmd)]
            ns, mp = ref.split(":", 1)
            md = json.loads(z.read(f"assets/{ns}/models/{mp}.json").decode("utf-8"))
            im = r48.render_model(md, z, tex_cache, vw=320, vh=176, yaw_deg=yaw, pitch_deg=pitch, pad_frac=0.08)
            px = int(np.sum(np.array(im)[:, :, 3] >= 128))
            assert px > 3500, f"Spotcheck {fid} rendered too few pixels: {px}"

            col = idx % cols
            row = idx // cols
            x0 = 20 + col * cw + 6
            y0 = 76 + row * ch + 6
            draw.rounded_rectangle([x0, y0, x0 + cw - 12, y0 + ch - 12], radius=10, fill=(20, 26, 39, 255), outline=(64, 80, 108, 255), width=2)
            canvas.alpha_composite(im, (x0 + 14, y0 + 28))
            draw.text((x0 + 12, y0 + 8), f"{fid} ({rar})", fill=(244, 239, 230, 255), font=font_card)
            draw.text((x0 + 12, y0 + ch - 36), f"CMD {cmd} · {len(md['elements'])} els · {px} px", fill=(148, 163, 184, 255), font=font_meta)

    out_png.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out_png)
    print(f"SPOTCHECK_PNG={out_png} ({canvas.width}x{canvas.height})")


def main() -> None:
    parser = argparse.ArgumentParser(description="Build Apexsions Resource Pack V6.3 (48/48 Fisch V3)")
    parser.add_argument("--base-rp", type=Path, default=DEFAULT_BASE_RP)
    parser.add_argument("--fisch-dir", type=Path, default=DEFAULT_FISCH_DIR)
    parser.add_argument("--loot-yml", type=Path, default=DEFAULT_LOOT_YML)
    parser.add_argument("--out-dir", type=Path, default=DEFAULT_OUT_DIR)
    parser.add_argument("--verify-render", type=Path, default=None)
    args = parser.parse_args()

    if not args.base_rp.is_file():
        raise FileNotFoundError(f"Base RP not found: {args.base_rp}")
    manifest_path = args.fisch_dir / "manifest.json"
    if not manifest_path.is_file():
        raise FileNotFoundError(f"Fisch V3 manifest not found: {manifest_path}")
    if not args.loot_yml.is_file():
        raise FileNotFoundError(f"loot.yml not found: {args.loot_yml}")

    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    if len(manifest) != 48:
        raise ValueError(f"Expected 48 entries in manifest.json, got {len(manifest)}")

    # 1. Load V6.2 base pack
    files: Dict[str, bytes] = {}
    with zipfile.ZipFile(args.base_rp, "r") as z_base:
        for name in z_base.namelist():
            if not name.endswith("/"):
                files[name] = z_base.read(name)

    baseline_ranks = {
        k: v for k, v in files.items() if k.startswith("assets/apexsions/textures/font/rank_") and k.endswith(".png")
    }
    baseline_hud = {
        k: v for k, v in files.items() if k.startswith("assets/minecraft/textures/gui/sprites/hud/") and k.endswith(".png")
    }
    baseline_ogg = [k for k in files if k.lower().endswith(".ogg")]
    baseline_overlays = [k for k in files if k.startswith("overlay_assets_")]

    if len(baseline_ranks) != 11:
        raise ValueError(f"Expected 11 V5.7 rank badges in base RP, got {len(baseline_ranks)}")

    # 2. Overlay 48/48 Fisch V3 models & 128x128 RGBA atlases onto exact live model paths
    replaced_models = 0
    for entry in manifest:
        fid = str(entry["fish_id"])
        model_ref = str(entry["live_rp_model_ref"])
        ns, rel_model = model_ref.split(":", 1)
        model_file = args.fisch_dir / str(entry["new_model_file"])
        atlas_file = args.fisch_dir / str(entry["new_atlas_file"])

        raw_png = atlas_file.read_bytes()
        verify_png_bytes(raw_png, (128, 128), label=atlas_file.name)
        tex_zip_path = f"assets/apexsions/textures/item/fv3_{fid}.png"
        files[tex_zip_path] = raw_png

        raw_doc = json.loads(model_file.read_text(encoding="utf-8"))
        clean_doc = sanitize_and_validate_model(raw_doc, fid)
        model_zip_path = f"assets/{ns}/models/{rel_model}.json"
        files[model_zip_path] = json.dumps(clean_doc, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
        replaced_models += 1

    # 3. Strict Fail-Fast Validation
    loot_fishes = yaml.safe_load(args.loot_yml.read_text(encoding="utf-8"))["loot"]["fishes"]
    if len(loot_fishes) != 48:
        raise ValueError(f"Expected 48 fishes in loot.yml, got {len(loot_fishes)}")

    for fid, finfo in loot_fishes.items():
        mat = str(finfo.get("material", "COD")).lower()
        cmd = int(finfo["custom-model-data"])
        model_ref = check_item_dispatch(files, mat, cmd)
        ns, rel_model = model_ref.split(":", 1)
        mpath = f"assets/{ns}/models/{rel_model}.json"
        if mpath not in files:
            raise ValueError(f"{fid}: missing packed model {mpath}")
        mdoc = json.loads(files[mpath].decode("utf-8"))
        for tk in ("0", "particle"):
            tref = mdoc.get("textures", {}).get(tk, "")
            if not tref.startswith("apexsions:item/fv3_"):
                raise ValueError(f"{fid}: model {mpath} texture[{tk}] is not Fisch V3: {tref}")
            tns, trel = tref.split(":", 1)
            tpath = f"assets/{tns}/textures/{trel}.png"
            if tpath not in files:
                raise ValueError(f"{fid}: missing atlas texture {tpath}")
            verify_png_bytes(files[tpath], (128, 128), label=tpath)

    # Immutable rank badges & HUD sprites
    for k, orig in baseline_ranks.items():
        if files.get(k) != orig:
            raise ValueError(f"Rank badge mutated: {k}")
    for k, orig in baseline_hud.items():
        if files.get(k) != orig:
            raise ValueError(f"HUD sprite mutated: {k}")

    # Transparent pink boss bar guard
    for pink in (
        "assets/minecraft/textures/gui/sprites/boss_bar/pink_background.png",
        "assets/minecraft/textures/gui/sprites/boss_bar/pink_progress.png",
    ):
        if pink not in files:
            raise ValueError(f"Missing {pink}")
        arr = np.array(verify_png_bytes(files[pink], label=pink))
        if int(arr[:, :, 3].max()) != 0:
            raise ValueError(f"{pink} is not transparent (max alpha={arr[:, :, 3].max()})")

    # CMD 5086 netherite_sword, OGG count, overlays, font JSON
    check_item_dispatch(files, "netherite_sword", 5086)
    final_ogg = [k for k in files if k.lower().endswith(".ogg")]
    if len(final_ogg) != len(baseline_ogg):
        raise ValueError(f"OGG count mismatch: {len(final_ogg)} != {len(baseline_ogg)}")
    final_overlays = [k for k in files if k.startswith("overlay_assets_")]
    if len(final_overlays) != len(baseline_overlays):
        raise ValueError(f"Overlay asset mismatch: {len(final_overlays)} != {len(baseline_overlays)}")
    json.loads(files["assets/minecraft/font/default.json"].decode("utf-8"))

    # 4. Write deterministic zip & verify Cloudflare Pages size cap
    bio = io.BytesIO()
    with zipfile.ZipFile(bio, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as z_out:
        for rel in sorted(files.keys()):
            zi = zipfile.ZipInfo(rel, date_time=(2026, 12, 23, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_DEFLATED
            z_out.writestr(zi, files[rel])
    zip_bytes = bio.getvalue()
    if len(zip_bytes) >= MAX_CLOUDFLARE_BYTES:
        raise ValueError(f"Pack zip exceeds Cloudflare Pages cap: {len(zip_bytes):,} >= {MAX_CLOUDFLARE_BYTES:,}")

    sha1 = hashlib.sha1(zip_bytes).hexdigest()
    pack_name = f"apexsions-rp-{sha1[:8]}.zip"
    pack_uuid = str(uuid.uuid5(uuid.NAMESPACE_URL, f"https://pack.apexsions.com/{pack_name}"))

    args.out_dir.mkdir(parents=True, exist_ok=True)
    out_zip = args.out_dir / pack_name
    out_zip.write_bytes(zip_bytes)

    if args.verify_render is not None:
        render_spotcheck(out_zip, loot_fishes, args.verify_render)

    print(f"V63_PACK_FILE={out_zip}")
    print(f"V63_PACK_NAME={pack_name}")
    print(f"V63_BYTES={len(zip_bytes)}")
    print(f"V63_SHA1={sha1}")
    print(f"V63_UUID={pack_uuid}")
    print(f"V63_TOTAL_FILES={len(files)}")
    print(f"V63_OGG_COUNT={len(final_ogg)}")
    print(f"VERIFIED_V63_RP={replaced_models}/48 ERRORS=0")


if __name__ == "__main__":
    main()
