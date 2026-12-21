#!/usr/bin/env python3
"""
Apexsions Master Resource Pack V5.8 — Phase 3 Bonus Integration Layer.

Integrates curated, non-conflicting assets from 6 bonus packs onto the live V5.7 RP:
  1. BetterModel 3.9 fresh build.zip (18 models: 6 existing + 12 new)
  2. Soul_Knight_pack.zip (11 torotoro OGGs + 2 3D boss-drop weapons: 5085/5086)
  3. ForgottenTerrorsFULL_V1.zip (~24 curated combat OGGs under apexsions:ft.*)
  4. CrateKeys-models.zip (3 3D keys on tripwire_hook: 8011/8012/8013)
  5. Jeqo-Battle-Pass-UI.zip (8 crisp 16x16 icons on paper 9910..9917)
     + 2 custom dark-obsidian/gold painted BattlePass frames (U+E40D, U+E40E)
  6. kingdom_hud_v1.zip (STRICTLY 13 verified visible vanilla HUD/widget sprites;
     ZERO blank hide PNGs, ZERO shaders, ZERO unicode_page_*.png)
  7. beautiful_ranks.zip (Upgraded crisp 22px pill badges for the 11 official Apexsions
     ranks ONLY, preserving codepoints U+E101..U+E10B)
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import shutil
import sys
import zipfile
from pathlib import Path
from typing import Dict, List, Tuple

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
import build_ui_hud_v55_layer as v55

RGBA = Tuple[int, int, int, int]

# Strictly the 13 verified visible sprites from kingdom_hud_v1 (NO blank hide sprites!)
KINGDOM_VISIBLE_SPRITES = [
    "hud/hotbar.png",
    "hud/hotbar_selection.png",
    "hud/hotbar_offhand_left.png",
    "hud/hotbar_offhand_right.png",
    "hud/crosshair.png",
    "hud/crosshair_attack_indicator_background.png",
    "hud/crosshair_attack_indicator_full.png",
    "hud/crosshair_attack_indicator_progress.png",
    "hud/effect_background.png",
    "hud/effect_background_ambient.png",
    "widget/button.png",
    "widget/button_highlighted.png",
    "widget/button_disabled.png",
]

# Curated Forgotten Terrors combat OGGs (compact, high-impact only -> ~420 KB total)
FT_CURATED_SOUNDS: Dict[str, List[str]] = {
    "ft.brute.frenzy": ["corruptedbrute/frenzy1.ogg", "corruptedbrute/frenzy2.ogg"],
    "ft.brute.hurt":   ["corruptedbrute/hurt1.ogg", "corruptedbrute/hurt3.ogg"],
    "ft.brute.death":  ["corruptedbrute/death1.ogg"],
    "ft.brute.slam":   ["spell:fallenhero/slam1.ogg", "spell:fallenhero/slam2.ogg"],
    "ft.prowler.frenzy": ["corruptedprowler/frenzy1.ogg", "corruptedprowler/frenzy2.ogg"],
    "ft.prowler.hurt":   ["corruptedprowler/hurt1.ogg", "corruptedprowler/hurt2.ogg"],
    "ft.prowler.death":  ["corruptedprowler/death1.ogg"],
    "ft.prowler.slash":  ["fallenhero/slashhit1.ogg", "fallenhero/slashhitb1.ogg"],
    "ft.puker.charge":   ["corruptedpuker/puke_charge1.ogg", "corruptedpuker/puke_charge2.ogg"],
    "ft.puker.throw":    ["corruptedpuker/puke_throw1.ogg", "corruptedpuker/puke_throw2.ogg"],
    "ft.puker.acid_hit": ["corruptedpuker/cpacid_hit1.ogg", "corruptedpuker/cpacid_hit2.ogg"],
    "ft.puker.vomit":    ["corruptedpuker/vomit1.ogg"],
    "ft.puker.hurt":     ["corruptedpuker/hurt1.ogg", "corruptedpuker/hurt2.ogg"],
    "ft.puker.death":    ["corruptedpuker/death1.ogg"],
    "ft.heavy.windup":   ["fallenhero/attackwindup1.ogg", "fallenhero/attackwindup2.ogg"],
    "ft.heavy.reaper":   ["spell:fallenhero/attack4reaper1.ogg"],
}

# Jeqo BattlePass 16x16 icons -> paper CMD 9910..9917
JEQO_ICONS: List[Tuple[int, str]] = [
    (9910, "questbook"),
    (9911, "questbook_gray"),
    (9912, "reward_claimed"),
    (9913, "reward_unclaimed"),
    (9914, "reward_locked_gray"),
    (9915, "reward_locked_green"),
    (9916, "lock"),
    (9917, "unlock"),
]

# Official 11 Apexsions ranks -> (display_label, beautiful_ranks bg_png, icon_png)
RANK_SPECS: List[Tuple[str, str, str, str]] = [
    ("ancestor",  "ANCESTOR",  "Gradient color backgrounds/gradien_1.png",  "icons/owner_icon.png"),
    ("architect", "ARCHITECT", "Gradient color backgrounds/gradien_5.png",  "icons/dev_icon.png"),
    ("overseer",  "OVERSEER",  "Gradient color backgrounds/gradien_13.png", "icons/admin_icon.png"),
    ("warden",    "WARDEN",    "Gradient color backgrounds/gradien_10.png", "icons/manager_icon.png"),
    ("herald",    "HERALD",    "Gradient color backgrounds/gradien_7.png",  "icons/mod_icon.png"),
    ("sions",     "SIONS",     "Gradient color backgrounds/gradien_2.png",  "icons/mvp_plus_icon.png"),
    ("emperor",   "EMPEROR",   "Gradient color backgrounds/gradien_3.png",  "icons/vip_plus_icon.png"),
    ("sovereign", "SOVEREIGN", "Gradient color backgrounds/gradien_11.png", "icons/mvp_icon.png"),
    ("archon",    "ARCHON",    "Gradient color backgrounds/gradien_14.png", "icons/builder_icon.png"),
    ("ascendant", "ASCENDANT", "Gradient color backgrounds/gradien_9.png",  "icons/helper_icon.png"),
    ("wanderer",  "WANDERER",  "Simple color backgounds/backround_12.png",  "icons/player_icon.png"),
]


def merge_range_item(files: Dict[str, bytes], mat: str, additions: List[Tuple[int, str]], fallback_model: str, parent_legacy: str) -> None:
    modern_path = f"assets/minecraft/items/{mat}.json"
    if modern_path in files:
        doc = json.loads(files[modern_path].decode("utf-8"))
        entries = doc.setdefault("model", {}).setdefault("entries", [])
    else:
        doc = {
            "model": {
                "type": "minecraft:range_dispatch",
                "property": "minecraft:custom_model_data",
                "fallback": {"type": "minecraft:model", "model": fallback_model},
                "entries": [],
            }
        }
        entries = doc["model"]["entries"]
    emap = {int(e["threshold"]): e for e in entries}
    for cmd, model_ref in additions:
        if cmd in emap:
            raise RuntimeError(f"CMD collision in {modern_path}: {cmd} already mapped to {emap[cmd]}")
        emap[cmd] = {"threshold": cmd, "model": {"type": "minecraft:model", "model": model_ref}}
    doc["model"]["entries"] = [emap[k] for k in sorted(emap.keys())]
    files[modern_path] = json.dumps(doc, indent=2).encode("utf-8")

    leg_path = f"assets/minecraft/models/item/{mat}.json"
    if leg_path in files:
        leg = json.loads(files[leg_path].decode("utf-8"))
        ovs = leg.setdefault("overrides", [])
    else:
        leg = {"parent": parent_legacy, "textures": {"layer0": fallback_model}, "overrides": []}
        ovs = leg["overrides"]
    omap = {int(o["predicate"]["custom_model_data"]): o for o in ovs if "custom_model_data" in o.get("predicate", {})}
    for cmd, model_ref in additions:
        omap[cmd] = {"predicate": {"custom_model_data": cmd}, "model": model_ref}
    leg["overrides"] = [omap[k] for k in sorted(omap.keys())]
    files[leg_path] = json.dumps(leg, indent=2).encode("utf-8")


def draw_bp_slot(d: ImageDraw.ImageDraw, x: int, y: int, accent: RGBA, bg: RGBA = (14, 16, 26, 255)) -> None:
    d.rectangle((x, y, x + 17, y + 17), fill=bg, outline=(52, 58, 82, 255))
    d.rectangle((x + 1, y + 1, x + 16, y + 1), fill=accent)


def make_menu_bp_rewards_54() -> Image.Image:
    """6-row (176x222) dark-obsidian & gold painted frame matching RewardsMenu.java exact slots."""
    w, h = 176, 222
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    v55.draw_bevel_box(d, (1, 1, w - 2, h - 2), (18, 20, 32, 255), (104, 88, 56, 255), (9, 10, 16, 255), (6, 6, 10, 255))
    # Header bar
    v55.draw_bevel_box(d, (5, 4, w - 6, 16), (34, 28, 22, 255), (218, 174, 68, 255), (12, 10, 8, 255), (10, 8, 6, 255))
    hdr_t = "APEXSIONS BATTLEPASS"
    hdr_w = sum((len(v55.FONT_5X7.get(ch, v55.FONT_5X7[" "])[0]) + 1) for ch in hdr_t) - 1
    v55.draw_px_text(img, (w - hdr_w) // 2, 7, hdr_t, (255, 226, 128, 255), scale=1)

    # Row 0 (top bar: y=18..35)
    for col in range(9):
        sx = 7 + col * 18
        if col in (0, 4, 8):
            draw_bp_slot(d, sx, 18, (238, 192, 82, 255), (26, 24, 38, 255))
        else:
            d.rectangle((sx, 18, sx + 17, 35), fill=(15, 17, 27, 255))

    # Row 1: EXSIO track (y=36) — royal purple/gold
    v55.draw_bevel_box(d, (6, 36, w - 7, 53), (38, 20, 48, 255), (186, 112, 255, 255), (18, 10, 24, 255), (10, 6, 14, 255))
    for col in range(9):
        sx = 7 + col * 18
        draw_bp_slot(d, sx, 36, (216, 134, 255, 255) if col == 0 else (126, 78, 164, 255), (24, 14, 32, 255))

    # Row 2: SIO track (y=54) — imperial gold
    v55.draw_bevel_box(d, (6, 54, w - 7, 71), (42, 32, 16, 255), (245, 197, 66, 255), (20, 14, 8, 255), (12, 8, 4, 255))
    for col in range(9):
        sx = 7 + col * 18
        draw_bp_slot(d, sx, 54, (255, 214, 92, 255) if col == 0 else (168, 132, 48, 255), (28, 22, 12, 255))

    # Row 3: LEVEL progress bar strip (y=72)
    v55.draw_bevel_box(d, (6, 72, w - 7, 89), (14, 22, 32, 255), (72, 152, 204, 255), (8, 12, 18, 255), (6, 8, 14, 255))
    for col in range(9):
        sx = 7 + col * 18
        draw_bp_slot(d, sx, 72, (98, 202, 255, 255) if col == 0 else (46, 98, 138, 255), (12, 18, 28, 255))

    # Row 4: CITIZEN track (y=90) — emerald
    v55.draw_bevel_box(d, (6, 90, w - 7, 107), (16, 36, 28, 255), (68, 204, 136, 255), (8, 18, 14, 255), (6, 12, 10, 255))
    for col in range(9):
        sx = 7 + col * 18
        draw_bp_slot(d, sx, 90, (96, 232, 164, 255) if col == 0 else (46, 136, 96, 255), (12, 26, 20, 255))

    # Row 5: Navigation (y=108)
    for col in range(9):
        sx = 7 + col * 18
        if col in (0, 3, 4, 5, 8):
            draw_bp_slot(d, sx, 108, (218, 174, 68, 255), (22, 24, 36, 255))
        else:
            d.rectangle((sx, 108, sx + 17, 125), fill=(15, 17, 27, 255))

    v55.draw_matching_player_inventory(
        img, 6, (18, 20, 32, 255), (14, 16, 26, 255), (72, 68, 92, 255), (8, 9, 14, 255),
        (218, 174, 68, 255), (206, 212, 228, 255)
    )
    return v55.wrap_256(img)


def make_menu_bp_quests_36() -> Image.Image:
    """4-row (176x186) dark-obsidian & gold painted frame matching QuestMainMenu.java (slots 11, 13, 15, 31)."""
    w, h = 176, 186
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    v55.draw_bevel_box(d, (1, 1, w - 2, h - 2), (18, 20, 32, 255), (96, 86, 62, 255), (9, 10, 16, 255), (6, 6, 10, 255))
    v55.draw_bevel_box(d, (5, 4, w - 6, 16), (26, 30, 42, 255), (112, 224, 168, 255), (10, 14, 18, 255), (8, 10, 14, 255))
    qhdr = "BATTLEPASS QUESTS"
    qhdr_w = sum((len(v55.FONT_5X7.get(ch, v55.FONT_5X7[" "])[0]) + 1) for ch in qhdr) - 1
    v55.draw_px_text(img, (w - qhdr_w) // 2, 7, qhdr, (180, 250, 210, 255), scale=1)

    # 3 Pillar cards centered tightly over slots 11 (x=43..60), 13 (x=79..96), 15 (x=115..132)
    for cx, title, border, fill in [
        (36,  "DAY",  (74, 222, 128, 255),  (16, 32, 24, 255)),
        (72,  "WEEK", (250, 204, 21, 255),  (34, 28, 14, 255)),
        (108, "MNTH", (192, 132, 252, 255), (28, 18, 38, 255)),
    ]:
        v55.draw_bevel_box(d, (cx, 22, cx + 31, 64), fill, border, (10, 10, 16, 255), (6, 6, 10, 255))
        draw_bp_slot(d, cx + 7, 36, border, (12, 14, 22, 255))
        tw = sum((len(v55.FONT_5X7.get(ch, v55.FONT_5X7[" "])[0]) + 1) for ch in title) - 1
        v55.draw_px_text(img, cx + (32 - tw) // 2, 26, title, border, scale=1)

    # Back button slot 31 (x=79, y=71)
    draw_bp_slot(d, 79, 71, (248, 113, 113, 255), (32, 16, 18, 255))
    v55.draw_matching_player_inventory(
        img, 4, (18, 20, 32, 255), (14, 16, 26, 255), (72, 82, 108, 255), (8, 9, 14, 255),
        (112, 224, 168, 255), (206, 212, 228, 255)
    )
    return v55.wrap_256(img)


def render_rank_badge_v58(label: str, bg_img: Image.Image, icon_img: Image.Image) -> Image.Image:
    """Renders crisp 22px-tall rank pill inspired by beautiful_ranks (gradient pill + boxed icon + bold outlined text)."""
    H = 22
    icon_box = 20
    # Measure bold pixel text width using v55.FONT_5X7 at scale=2
    text_w = sum((len(v55.FONT_5X7.get(ch, v55.FONT_5X7[" "])[0]) + 1) * 2 for ch in label) - 2
    total_w = max(94, icon_box + 8 + text_w + 10)
    # Round to even width
    if total_w % 2 == 1:
        total_w += 1

    # Crop right pill section of beautiful_ranks gradient bg (x>=16 of 82x14 avoids the seam) and stretch cleanly
    bw, bh = bg_img.size
    pill_src = bg_img.convert("RGBA").crop((max(16, bw // 5), 0, bw, bh)).resize((total_w - icon_box - 2, H), Image.NEAREST)
    icon_bg_src = bg_img.convert("RGBA").crop((0, 0, min(14, bw // 5), bh)).resize((icon_box, H), Image.NEAREST)

    badge = Image.new("RGBA", (total_w, H), (0, 0, 0, 0))
    badge.alpha_composite(icon_bg_src, (0, 0))
    badge.alpha_composite(pill_src, (icon_box + 2, 0))

    # Crisp 1px dark outer bevel & subtle bottom shade so text pops over bright gradients
    d = ImageDraw.Draw(badge)
    d.rectangle((0, 0, icon_box - 1, H - 1), outline=(10, 12, 18, 255))
    d.rectangle((icon_box + 2, 0, total_w - 1, H - 1), outline=(10, 12, 18, 255))
    shade = Image.new("RGBA", (total_w - icon_box - 4, H - 2), (0, 0, 0, 58))
    badge.alpha_composite(shade, (icon_box + 3, 1))
    # Clear 2px top highlight on pill for crisp glass polish
    d.line((icon_box + 3, 1, total_w - 2, 1), fill=(255, 255, 255, 72))

    # Center crisp icon inside left box (16x16 or 14x14 NEAREST)
    ic = icon_img.convert("RGBA")
    bbox = ic.getbbox()
    if bbox:
        ic = ic.crop(bbox)
    iw, ih = ic.size
    scale_ic = min(14 / max(1, iw), 14 / max(1, ih))
    ic_sz = (max(1, int(round(iw * scale_ic))), max(1, int(round(ih * scale_ic))))
    ic_r = ic.resize(ic_sz, Image.NEAREST)
    badge.alpha_composite(ic_r, ((icon_box - ic_sz[0]) // 2, (H - ic_sz[1]) // 2))

    # Crisp bold outlined white text centered in pill area
    tx = icon_box + 2 + ((total_w - icon_box - 2) - text_w) // 2 + 1
    ty = 4
    # Dark 1px shadow/outline for instant readability on every gradient
    for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1), (1, 1)):
        v55.draw_px_text(badge, tx + ox, ty + oy, label, (14, 16, 24, 240), scale=2)
    v55.draw_px_text(badge, tx, ty, label, (255, 255, 255, 255), scale=2)
    return badge


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--base-rp", type=Path, required=True)
    ap.add_argument("--bettermodel-zip", type=Path, required=True)
    ap.add_argument("--uploads-dir", type=Path, required=True)
    ap.add_argument("--out-dir", type=Path, required=True)
    ap.add_argument("--preview-out", type=Path, required=True)
    args = ap.parse_args()

    files: Dict[str, bytes] = {}
    with zipfile.ZipFile(args.base_rp) as z:
        for info in z.infolist():
            if not info.is_dir():
                files[info.filename] = z.read(info.filename)

    # 1. Replace assets/bettermodel/ cleanly with fresh 18-model build.zip
    old_bm = [k for k in files if k.startswith("assets/bettermodel/")]
    for k in old_bm:
        del files[k]
    new_bm_count = 0
    with zipfile.ZipFile(args.bettermodel_zip) as zbm:
        for info in zbm.infolist():
            if info.is_dir():
                continue
            if info.filename.startswith("assets/bettermodel/"):
                files[info.filename] = zbm.read(info.filename)
                new_bm_count += 1
    print(f"[1/6] BetterModel refreshed: -{len(old_bm)} old -> +{new_bm_count} new files")

    # 2. Soul_Knight_pack (11 OGGs under torotoro namespace + 2 boss-drop weapons 5085/5086)
    sk_zip = args.uploads_dir / "media_1797824285817_6c92f40e.zip"
    sk_ogg = 0
    with zipfile.ZipFile(sk_zip) as z:
        for n in z.namelist():
            if n.endswith(".ogg") and "toro_weaponsounds/" in n:
                fn = Path(n).name
                files[f"assets/torotoro/sounds/toro_weaponsounds/{fn}"] = z.read(n)
                sk_ogg += 1
        sj = json.loads(z.read("Soul_Knight_pack/soulknight_resourcepack/assets/torotoro/sounds.json").decode("utf-8"))
        # Prefix with torotoro: so client resolves inside assets/torotoro/sounds/
        for ev, obj in sj.items():
            ns_sounds = []
            for s in obj.get("sounds", []):
                if isinstance(s, str):
                    ns_sounds.append(s if ":" in s else f"torotoro:{s}")
                else:
                    s2 = dict(s)
                    if ":" not in s2["name"]:
                        s2["name"] = f"torotoro:{s2['name']}"
                    ns_sounds.append(s2)
            obj["sounds"] = ns_sounds
        files["assets/torotoro/sounds.json"] = json.dumps(sj, indent=2).encode("utf-8")
        # Copy texture strictly under textures/item/ (MC 26.1+ atlas invariant!)
        files["assets/apexsions/textures/item/ext/soulknight/knight.png"] = z.read(
            "Soul_Knight_pack/soulknight_resourcepack/assets/minecraft/textures/toro/knight.png"
        )
        for jname, slug in [("soulknight_sword.json", "soulknight_sword"), ("soulknight_spear.json", "soulknight_spear")]:
            mdoc = json.loads(z.read(f"Soul_Knight_pack/soulknight_resourcepack/assets/minecraft/models/toro/{jname}").decode("utf-8"))
            mdoc["textures"] = {"0": "apexsions:item/ext/soulknight/knight", "particle": "apexsions:item/ext/soulknight/knight"}
            files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps(mdoc, indent=2).encode("utf-8")
    merge_range_item(files, "netherite_sword", [(5085, "apexsions:item/soulknight_sword")], "minecraft:item/netherite_sword", "minecraft:item/handheld")
    merge_range_item(files, "trident", [(5086, "apexsions:item/soulknight_spear")], "minecraft:item/trident", "minecraft:item/handheld")
    print(f"[2/6] Soul Knight: +{sk_ogg} torotoro OGGs + weapons 5085 (netherite_sword) & 5086 (trident)")

    # 3. ForgottenTerrorsFULL_V1 (curated combat OGGs under apexsions:ft.*)
    ft_zip = args.uploads_dir / "media_1797824285789_13ffa885.zip"
    apx_sounds = json.loads(files.get("assets/apexsions/sounds.json", b"{}").decode("utf-8"))
    ft_ogg_bytes = 0
    ft_ogg_count = 0
    with zipfile.ZipFile(ft_zip) as z:
        prefix_mobs = "ForgottenTerrorsFULL_V1/A00_forgottenterrors/assets/minecraft/sounds/custom/mobs/"
        prefix_spell = "ForgottenTerrorsFULL_V1/A00_forgottenterrors/assets/minecraft/sounds/custom/spell/"
        for ev, rels in FT_CURATED_SOUNDS.items():
            ev_list = []
            for rel in rels:
                if rel.startswith("spell:"):
                    sub = rel[len("spell:"):]
                    src = prefix_spell + sub
                    dst_rel = f"ft/spell_{sub}"
                else:
                    src = prefix_mobs + rel
                    dst_rel = f"ft/{rel}"
                if src not in z.namelist():
                    raise RuntimeError(f"Missing FT OGG: {src}")
                raw = z.read(src)
                files[f"assets/apexsions/sounds/{dst_rel}"] = raw
                ev_list.append({"name": f"apexsions:{dst_rel[:-4]}", "stream": False})
                ft_ogg_bytes += len(raw)
                ft_ogg_count += 1
            apx_sounds[ev] = {"sounds": ev_list}
    files["assets/apexsions/sounds.json"] = json.dumps(apx_sounds, indent=2).encode("utf-8")
    print(f"[3/6] Forgotten Terrors: +{ft_ogg_count} curated combat OGGs ({ft_ogg_bytes/1024:.1f} KB, {len(FT_CURATED_SOUNDS)} events)")

    # 4. CrateKeys-models (3D keys on tripwire_hook CMDs 8011/8012/8013 — zero clash with 8001/8003!)
    ck_zip = args.uploads_dir / "media_1797824285651_55b849bd.zip"
    with zipfile.ZipFile(ck_zip) as z:
        ck_entries = []
        for cmd, src_stem, slug in [(8011, "votekey", "crate_key_vote_3d"), (8012, "legendarykey", "crate_key_legendary_3d"), (8013, "mythickey", "crate_key_mythic_3d")]:
            files[f"assets/apexsions/textures/item/ext/cratekeys/{src_stem}.png"] = z.read(f"{src_stem}.png")
            mdoc = json.loads(z.read(f"{src_stem}.json").decode("utf-8"))
            mdoc["textures"] = {"0": f"apexsions:item/ext/cratekeys/{src_stem}", "particle": f"apexsions:item/ext/cratekeys/{src_stem}"}
            files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps(mdoc, indent=2).encode("utf-8")
            ck_entries.append((cmd, f"apexsions:item/{slug}"))
    merge_range_item(files, "tripwire_hook", ck_entries, "minecraft:item/tripwire_hook", "minecraft:item/generated")
    print(f"[4/6] CrateKeys: added 3D keys 8011/8012/8013 on tripwire_hook")

    # 5. Jeqo BattlePass 8 crisp icons (PAPER 9910..9917) + 2 Apexsions painted frames (U+E40D, U+E40E)
    jq_zip = args.uploads_dir / "media_1797824285734_4daf13f5.zip"
    jq_entries = []
    with zipfile.ZipFile(jq_zip) as z:
        jp = "Jeqo - Battle Pass UI/Battle Pass UI [1.19 Resource Pack]/assets/minecraft/textures/jeqo/battlepass/"
        for cmd, icon_name in JEQO_ICONS:
            files[f"assets/apexsions/textures/item/ui_bp/{icon_name}.png"] = z.read(f"{jp}{icon_name}.png")
            files[f"assets/apexsions/models/item/bp_icon_{icon_name}.json"] = json.dumps({
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"apexsions:item/ui_bp/{icon_name}"},
            }, indent=2).encode("utf-8")
            jq_entries.append((cmd, f"apexsions:item/bp_icon_{icon_name}"))
    merge_range_item(files, "paper", jq_entries, "minecraft:item/paper", "minecraft:item/generated")

    bp_rewards_img = make_menu_bp_rewards_54()
    bp_quests_img = make_menu_bp_quests_36()
    files["assets/apexsions/textures/font/ui_hud/ui/menu_bp_rewards_54.png"] = v55.img_to_png_bytes(bp_rewards_img)
    files["assets/apexsions/textures/font/ui_hud/ui/menu_bp_quests_36.png"] = v55.img_to_png_bytes(bp_quests_img)
    ui_font = json.loads(files["assets/apexsions/font/ui_hud.json"].decode("utf-8"))
    provs = [p for p in ui_font["providers"] if p.get("chars") not in (["\ue40d"], ["\ue40e"])]
    provs.append({"type": "bitmap", "file": "apexsions:font/ui_hud/ui/menu_bp_rewards_54.png", "height": 256, "ascent": 13, "chars": ["\ue40d"]})
    provs.append({"type": "bitmap", "file": "apexsions:font/ui_hud/ui/menu_bp_quests_36.png", "height": 256, "ascent": 13, "chars": ["\ue40e"]})
    ui_font["providers"] = provs
    files["assets/apexsions/font/ui_hud.json"] = json.dumps(ui_font, indent=2, ensure_ascii=False).encode("utf-8")
    print("[5/6] BattlePass UI: 8 Jeqo icons (9910..9917) + 2 painted frames (U+E40D, U+E40E)")

    # 6A. kingdom_hud_v1: STRICTLY 13 verified visible sprites (zero blanks, zero shaders, zero unicode pages)
    kh_zip = args.uploads_dir / "media_1797824285767_241409e5.zip"
    copied_kh = 0
    with zipfile.ZipFile(kh_zip) as z:
        kp = "kingdom_hud_v1/HappyHUD/pack/minecraft/textures/gui/sprites/"
        for rel in KINGDOM_VISIBLE_SPRITES:
            raw = z.read(kp + rel)
            im = Image.open(io.BytesIO(raw)).convert("RGBA")
            assert im.getchannel("A").getextrema()[1] > 0, f"Blank sprite rejected: {rel}"
            files[f"assets/minecraft/textures/gui/sprites/{rel}"] = raw
            copied_kh += 1
    assert copied_kh == 13

    # 6B. beautiful_ranks: Upgrade ONLY the 11 official Apexsions rank badges (preserving U+E101..U+E10B!)
    br_zip = args.uploads_dir / "media_1797824285836_5f95ff9b.zip"
    upgraded_ranks: List[Tuple[str, Image.Image]] = []
    with zipfile.ZipFile(br_zip) as z:
        bp = "beautiful_ranks/Images assets/"
        for rid, label, bg_rel, icon_rel in RANK_SPECS:
            bg_im = Image.open(io.BytesIO(z.read(bp + bg_rel)))
            ic_im = Image.open(io.BytesIO(z.read(bp + icon_rel)))
            badge = render_rank_badge_v58(label, bg_im, ic_im)
            files[f"assets/apexsions/textures/font/rank_{rid}.png"] = v55.img_to_png_bytes(badge)
            upgraded_ranks.append((rid, badge))
    print(f"[6/6] kingdom_hud_v1: {copied_kh} visible sprites | beautiful_ranks: {len(upgraded_ranks)} official rank badges upgraded")

    # Visual QA preview contact sheet
    sheet = Image.new("RGBA", (1180, 760), (20, 22, 32, 255))
    sd = ImageDraw.Draw(sheet)
    sd.text((20, 10), "APEXSIONS V5.8 PREVIEW — Painted BP Frames (2x) + 11 Upgraded Rank Badges (2x)", fill=(255, 220, 110, 255))
    sheet.alpha_composite(bp_rewards_img.crop((0, 0, 176, 222)).resize((352, 444), Image.NEAREST), (20, 34))
    sd.text((20, 482), "U+E40D menu_bp_rewards_54 (6-row EXSIO/SIO/LVL/CITIZEN)", fill=(210, 220, 240, 255))
    sheet.alpha_composite(bp_quests_img.crop((0, 0, 176, 186)).resize((352, 372), Image.NEAREST), (400, 34))
    sd.text((400, 412), "U+E40E menu_bp_quests_36 (Daily/Weekly/Monthly)", fill=(210, 220, 240, 255))
    # 8 Jeqo icons
    sd.text((790, 34), "Jeqo BP Icons (9910..9917 @ 3x)", fill=(160, 240, 190, 255))
    for i, (cmd, iname) in enumerate(JEQO_ICONS):
        im_ic = Image.open(io.BytesIO(files[f"assets/apexsions/textures/item/ui_bp/{iname}.png"])).convert("RGBA").resize((48, 48), Image.NEAREST)
        sheet.alpha_composite(im_ic, (790 + (i % 4) * 92, 60 + (i // 4) * 86))
        sd.text((790 + (i % 4) * 92, 112 + (i // 4) * 86), f"{cmd}\n{iname[:10]}", fill=(200, 210, 230, 255))
    # 11 upgraded rank badges @ 2x
    sd.text((20, 515), "11 Official Apexsions Rank Badges (2x NEAREST, U+E101..U+E10B preserved)", fill=(255, 190, 230, 255))
    for i, (rid, b_im) in enumerate(upgraded_ranks):
        b2 = b_im.resize((b_im.width * 2, b_im.height * 2), Image.NEAREST)
        x = 20 + (i % 3) * 380
        y = 542 + (i // 3) * 52
        sheet.alpha_composite(b2, (x, y))
        sd.text((x + b2.width + 8, y + 14), rid, fill=(190, 200, 220, 255))
    args.preview_out.parent.mkdir(parents=True, exist_ok=True)
    sheet.convert("RGB").save(args.preview_out, quality=94)

    # Hard Validation Gate
    dupes = 0
    for k, v in files.items():
        if k.startswith("assets/minecraft/items/") and k.endswith(".json"):
            doc = json.loads(v.decode("utf-8"))
            ts = [int(e["threshold"]) for e in doc.get("model", {}).get("entries", [])]
            if len(ts) != len(set(ts)):
                dupes += 1
    assert dupes == 0, f"Duplicate CMDs found in {dupes} items/*.json files!"
    assert not any(k.startswith("assets/minecraft/shaders/core/rendertype_text") for k in files), "Forbidden kingdom_hud shader leak!"
    assert not any("unicode_page_" in k for k in files), "Forbidden unicode_page leak!"

    paper_ts = {int(e["threshold"]) for e in json.loads(files["assets/minecraft/items/paper.json"].decode("utf-8"))["model"]["entries"]}
    hook_ts = {int(e["threshold"]) for e in json.loads(files["assets/minecraft/items/tripwire_hook.json"].decode("utf-8"))["model"]["entries"]}
    sw_ts = {int(e["threshold"]) for e in json.loads(files["assets/minecraft/items/netherite_sword.json"].decode("utf-8"))["model"]["entries"]}
    tr_ts = {int(e["threshold"]) for e in json.loads(files["assets/minecraft/items/trident.json"].decode("utf-8"))["model"]["entries"]}
    assert 9901 in paper_ts and all(c in paper_ts for c in range(9910, 9918))
    assert all(c in hook_ts for c in (8001, 8003, 8011, 8012, 8013))
    assert 5085 in sw_ts and 5086 in tr_ts

    # Write deterministic ZIP
    tmp = args.out_dir / "rp_v58_tmp.zip"
    args.out_dir.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(tmp, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zout:
        for rel in sorted(files.keys()):
            zi = zipfile.ZipInfo(rel, date_time=(2026, 12, 21, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_DEFLATED
            zout.writestr(zi, files[rel])
    raw = tmp.read_bytes()
    sha1 = hashlib.sha1(raw).hexdigest()
    sha8 = sha1[:8]
    final = args.out_dir / f"apexsions-rp-{sha8}.zip"
    shutil.move(str(tmp), str(final))
    print("V5.8 FINAL AUDIT:", json.dumps({
        "file": str(final),
        "size_bytes": len(raw),
        "size_mb": round(len(raw) / (1024 * 1024), 2),
        "sha1": sha1,
        "sha8": sha8,
        "total_files": len(files),
        "dupes": dupes,
        "under_24_5mb": len(raw) < 24_500_000,
    }, indent=2))
    assert len(raw) < 24_500_000, f"RP V5.8 exceeded 24.5 MB Cloudflare Pages safety limit: {len(raw):,} B"


if __name__ == "__main__":
    main()
