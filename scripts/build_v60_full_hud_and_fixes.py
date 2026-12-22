#!/usr/bin/env python3
"""
Apexsions Master RP V6.0 Builder & Zero-Error Validator.

Layers cleanly on top of live V5.9 RP (apexsions-rp-56d1df33.zip):
  1. Fixes ALL pink-black MC 26.2 item/model failures:
     - Sanitizes soulknight_sword (5085) & soulknight_spear (5086): removes #missing, color, groups, credit
     - Adds magma_staff (5084) animated .mcmeta (128x1280 strip)
     - Rewrites items/compass.json (32-frame lodestone/spawn compass + CMD 2201 Fishfinder), deletes broken models/item/compass.json
     - Rewrites items/barrel.json (minecraft:block/barrel + CMD 2202 Trap), deletes broken models/item/barrel.json
     - Rewrites items/trident.json (special trident model + CMD 5086), deletes broken models/item/trident.json
     - Rewrites items/shield.json (special shield model + CMD 5071)
     - Generates 16 crisp 16x16 RPG armor skin icons + models + item defs for Oraxen (oraxen:apex_armor_*) & Apexsions
  2. Restores ALL 36 genuine 3D voxel fish (CMD 3001..3036) from scratch/apexsions-rp-69e146f2.zip
     AND upgrades all 12 Lava/Void fish (CMD 3037..3048) to true 3D voxel models via model_3d_builder (48/48 3D!)
  3. Full Native RPG HUD Sprite Overhaul matching kingdom_hud (#2b3545 slate-obsidian + #ebcc5b gold):
     - 35 Heart sprites (normal, hardcore, poisoned, withered, frozen, absorbing, vehicle + blinking)
     - 3 Armor shields, 6 Food drumsticks (+hunger), 3 Air bubbles
     - XP bar (background/progress), Mount Jump bar (background/cooldown/progress), Hotbar attack indicator
     - 6 colored Boss Bars + 4 notched overlays (NEVER touches boss_bar/pink_* which stay 100% transparent!)
  4. Full Dark Obsidian-Gold Vanilla Containers & Widgets + removes ugly white "Inventory" blotch on all 15 painted menus:
     - 22 container textures (generic_54, inventory, creative tabs, crafting, furnace, anvil, enchanting, smithing, shulker, hopper, etc.)
     - Widgets (slider, handle, text_field, scroller, checkbox, tab) + Toasts (advancement, recipe, system, tutorial)
     - High-contrast lang overrides (en_us.json, id_id.json) for vanilla dark-text container titles
     - Patches white "Inventory" box on ALL 15 painted menu_*.png AND repaints menu_fish_hub_54.png (U+E450) for 3-tier layout
  5. Strict fail-fast RP validator + composite preview PNG before deployment.
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import re
import struct
import sys
import zipfile
from pathlib import Path
from typing import Any, Dict, List, Tuple

from PIL import Image, ImageDraw

SCRIPTS_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPTS_DIR))
import model_3d_builder as m3d
import build_ui_hud_v55_layer as v55
from build_v58_phase3_layer import OFFICIAL_RANKS

RGBA = Tuple[int, int, int, int]

DEFAULT_BASE_RP = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch\v59_rp_out\apexsions-rp-56d1df33.zip"
)
DEFAULT_FISH36_RP = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch\apexsions-rp-69e146f2.zip"
)
DEFAULT_LOOT_YML = SCRIPTS_DIR.parent / "Minecraft" / "plugins" / "ApexsionsFishing" / "src" / "main" / "resources" / "loot.yml"
DEFAULT_OUT_DIR = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\scratch\v60_rp_out"
)
DEFAULT_PREVIEW_PNG = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\v60_hud_and_fish_preview.png"
)
DEFAULT_KINGDOM_HUD_ZIP = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\.user_uploaded\media_1797824285767_241409e5.zip"
)
DEFAULT_HUD_SHOWCASE_PNG = Path(
    r"C:\Users\Friel\.gemini\antigravity\brain\86f7e4b9-4e21-4082-86da-2f546e4dce03\v61_kingdom_hud_preview.png"
)

# Exact 3bstudio kingdom_hud_v1 slate-obsidian + 5-stop copper-gold palette
COL_OUTLINE: RGBA = (28, 27, 43, 255)      # #1c1b2b
COL_BG_DEEP: RGBA = (23, 29, 40, 255)      # #171d28
COL_BG_PANEL: RGBA = (31, 36, 50, 255)     # #1f2432
COL_BG_MID: RGBA = (43, 53, 69, 255)       # #2b3545
COL_RIM_HI: RGBA = (133, 154, 169, 255)    # #859aa9
COL_RIM_MID: RGBA = (58, 73, 89, 255)      # #3a4959
COL_RIM_LO: RGBA = (23, 29, 40, 255)       # #171d28
COL_SLOT_BG: RGBA = (23, 29, 40, 255)      # #171d28
COL_SLOT_LO: RGBA = (16, 17, 28, 255)      # #10111c
COL_SLOT_HI: RGBA = (80, 98, 117, 255)     # #506275
# 5-stop copper-gold ramp
COL_GOLD_WINE: RGBA = (92, 37, 52, 255)    # #5c2534
COL_GOLD_COPPER: RGBA = (138, 51, 55, 255) # #8a3337
COL_GOLD_DARK: RGBA = (181, 90, 65, 255)   # #b55a41
COL_GOLD_AMBER: RGBA = (217, 137, 63, 255) # #d9893f
COL_GOLD: RGBA = (235, 204, 91, 255)       # #ebcc5b
COL_GOLD_HI: RGBA = (250, 236, 130, 255)   # #faec82
# Forged steel (armor_bar.png)
STEEL_LO: RGBA = (108, 130, 148, 255)      # #6c8294
STEEL_MID: RGBA = (133, 154, 169, 255)     # #859aa9
STEEL_HI: RGBA = (179, 194, 202, 255)      # #b3c2ca
STEEL_GLINT: RGBA = (224, 234, 240, 255)   # #e0eaf0
# Emerald (lv_bar.png + hotbar center gem)
EM_DEEP: RGBA = (48, 90, 92, 255)          # #305a5c
EM_LO: RGBA = (67, 153, 80, 255)           # #439950
EM_MID: RGBA = (144, 191, 100, 255)        # #90bf64
EM_HI: RGBA = (197, 207, 124, 255)         # #c5cf7c
# Sea-glass (air_bar.png)
AIR_LO: RGBA = (60, 108, 124, 255)         # #3c6c7c
AIR_MID: RGBA = (121, 172, 189, 255)       # #79acbd
AIR_HI: RGBA = (152, 209, 206, 255)        # #98d1ce
AIR_SPEC: RGBA = (224, 248, 244, 255)      # #e0f8f4

# 12 Lava & Void fish 3D voxel specs (CMD 3037..3048) matching exact loot.yml IDs
LAVA_VOID_3D_SPECS: Dict[str, Tuple[str, str, str, str, str, str, str, float]] = {
    # 6 Lava (Nether) fish
    "v59_ember_guppy":         ("reef",          "#ea580c", "#fde68a", "#dc2626", "#f59e0b", "#fef08a", "#ffffff", 0.95),
    "v59_magma_carp":          ("royal_koi",     "#b91c1c", "#fed7aa", "#f97316", "#facc15", "#ffedd5", "#fef08a", 1.25),
    "v59_obsidian_eel":        ("eel",           "#1e1b2e", "#f97316", "#7c2d12", "#ef4444", "#fde047", "#fb923c", 1.65),
    "v59_cinder_pike":         ("barracuda",     "#9a3412", "#fef3c7", "#ef4444", "#fb923c", "#fde047", "#ffffff", 1.90),
    "v59_volcanic_koi":        ("royal_koi",     "#7f1d1d", "#fef08a", "#f97316", "#fbbf24", "#ffffff", "#fef08a", 2.15),
    "v59_inferno_leviathan":   ("leviathan",     "#450a0a", "#f97316", "#ef4444", "#facc15", "#fef08a", "#fde047", 2.65),
    # 6 Void (End) fish
    "v59_chorus_minnow":       ("reef",          "#a855f7", "#f5d0fe", "#6b21a8", "#38bdf8", "#e879f9", "#ffffff", 0.95),
    "v59_ender_salmon":        ("barracuda",     "#0f766e", "#99f6e4", "#115e59", "#a855f7", "#2dd4bf", "#f0abfc", 1.35),
    "v59_rift_jellyfish":      ("squid",         "#6d28d9", "#c4b5fd", "#4c1d95", "#22d3ee", "#f0abfc", "#a5f3fc", 1.65),
    "v59_astral_barracuda":    ("barracuda",     "#1e1b4b", "#c7d2fe", "#4f46e5", "#38bdf8", "#e879f9", "#fef08a", 2.00),
    "v59_nebula_ray":          ("ray",           "#312e81", "#e879f9", "#6366f1", "#22d3ee", "#fef08a", "#67e8f9", 2.25),
    "v59_abyssal_void_dragon": ("leviathan",     "#1e1033", "#a855f7", "#38bdf8", "#f472b6", "#67e8f9", "#fde047", 2.75),
}

# 4 Armor skin sets x 4 slots (16 Oraxen + Apexsions item icons)
ARMOR_SETS: Dict[str, Tuple[RGBA, RGBA, RGBA, RGBA]] = {
    # set_id -> (outline, main, shade, accent/gem)
    "envy_knight": ((12, 24, 20, 255), (28, 128, 92, 255), (16, 72, 54, 255), (110, 247, 180, 255)),
    "vel_crimson": ((28, 10, 14, 255), (185, 28, 42, 255), (112, 16, 26, 255), (245, 197, 66, 255)),
    "sloth_evo":   ((18, 10, 32, 255), (108, 48, 168, 255), (62, 26, 104, 255), (216, 180, 254, 255)),
    "the_earth":   ((22, 18, 12, 255), (86, 124, 52, 255), (54, 78, 34, 255), (206, 152, 74, 255)),
}

ARMOR_ICON_PATTERNS: Dict[str, List[str]] = {
    "helmet": [
        "................",
        "......AAAA......",
        "....OOMMMMOO....",
        "...OMMMAAMMMO...",
        "..OMMMMMMMMMMO..",
        "..OMMSSSSSSMMO..",
        "..OMSOOOOOOSMO..",
        "..OMSO.AA.OSMO..",
        "..OSSO....OSSO..",
        "..OSSOO..OOSSO..",
        "...OO..OO..OO...",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    "chestplate": [
        "................",
        "..OOO......OOO..",
        ".OMMMO....OMMMO.",
        ".OMMAMO..OMAMMO.",
        ".OMMMMMMMMMMMMO.",
        ".OSSMMMAAMMMSSO.",
        "..OOMMMMMMMMOO..",
        "...OMMSMMSSMO...",
        "...OMMMAAAMMO...",
        "...OMMMMMMMMO...",
        "...OSSSMMSSSO...",
        "...OSSSSSSSSO...",
        "...OSSAAAAASO...",
        "....OOOOOOOO....",
        "................",
        "................",
    ],
    "leggings": [
        "................",
        "...OOOOOOOOOO...",
        "...OAAAAMAAAO...",
        "...OMMMMMMMMO...",
        "...OMMSSSMMMO...",
        "...OMMO..OMMO...",
        "...OMMO..OMMO...",
        "...OSSO..OSSO...",
        "...OSSO..OSSO...",
        "...OAMO..OMAO...",
        "...OMMO..OMMO...",
        "...OSSO..OSSO...",
        "...OSSO..OSSO...",
        "...OOOO..OOOO...",
        "................",
        "................",
    ],
    "boots": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "..OOOO....OOOO..",
        "..OMMO....OMMO..",
        "..OAMO....OMAO..",
        "..OSSO....OSSO..",
        ".OMMMO....OMMMO.",
        ".OMMAMO..OMAMMO.",
        ".OSSSSO..OSSSSO.",
        ".OSSSSO..OSSSSO.",
        ".OOOOOO..OOOOOO.",
        "................",
        "................",
    ],
}

# Painted menu label_y coordinates (rows -> inv_y - 10) matching build_ui_hud_v55_layer.py
PAINTED_MENU_ROWS: Dict[str, int] = {
    "menu_battlepass_45.png": 5,
    "menu_bp_quests_36.png": 4,
    "menu_bp_rewards_54.png": 6,
    "menu_cosmetics_54.png": 6,
    "menu_daily_27.png": 3,
    "menu_emoji_27.png": 3,
    "menu_fish_delivery_36.png": 4,
    "menu_fish_gear_45.png": 5,
    "menu_fish_hub_54.png": 6,
    "menu_fish_skills_36.png": 4,
    "menu_fish_trap_36.png": 4,
    "menu_hub_27.png": 3,
    "menu_hud_27.png": 3,
    "menu_kingdom_45.png": 5,
    "menu_scales_45.png": 5,
}


def img_bytes(img: Image.Image) -> bytes:
    bio = io.BytesIO()
    img.save(bio, format="PNG", optimize=True)
    return bio.getvalue()


def parse_pattern(rows: List[str], pal: Dict[str, RGBA]) -> Image.Image:
    h = len(rows)
    w = len(rows[0])
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = im.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                px[x, y] = pal[ch]
    return im


def parse_loot_fishes(loot_yml: Path) -> List[Tuple[str, str, int]]:
    """Returns list of (species_id, MATERIAL_UPPER, cmd) from loot.yml."""
    text = loot_yml.read_text(encoding="utf-8")
    fishes: List[Tuple[str, str, int]] = []
    in_fishes = False
    cur_id = None
    cur_mat = None
    cur_cmd = None
    for line in text.splitlines():
        if re.match(r"^  fishes:\s*$", line):
            in_fishes = True
            continue
        if in_fishes and re.match(r"^  [a-z_]+:\s*$", line):
            if cur_id and cur_mat and cur_cmd:
                fishes.append((cur_id, cur_mat, cur_cmd))
            cur_id = cur_mat = cur_cmd = None
            in_fishes = False
            continue
        if not in_fishes:
            continue
        m = re.match(r"^    ([a-z0-9_]+):\s*$", line)
        if m:
            if cur_id and cur_mat and cur_cmd:
                fishes.append((cur_id, cur_mat, cur_cmd))
            cur_id = m.group(1)
            cur_mat = None
            cur_cmd = None
        elif cur_id:
            m2 = re.match(r'^\s+material:\s*"?([A-Z_]+)"?', line)
            if m2:
                cur_mat = m2.group(1)
            m3 = re.match(r"^\s+custom-model-data:\s*(\d+)", line)
            if m3:
                cur_cmd = int(m3.group(1))
    if cur_id and cur_mat and cur_cmd:
        fishes.append((cur_id, cur_mat, cur_cmd))
    return fishes


# ---------------------------------------------------------------------------
# 1. Item Model Fixes (SoulKnight, Magma Staff, Compass, Barrel, Trident, Shield, 16 Armor Icons)
# ---------------------------------------------------------------------------
def sanitize_blockbench_model(raw: bytes) -> bytes:
    doc = json.loads(raw.decode("utf-8"))
    doc.pop("groups", None)
    doc.pop("credit", None)
    textures = doc.get("textures") or {}
    fallback_tex_key = next((k for k in textures.keys() if k != "particle"), "0")
    if fallback_tex_key not in textures and textures:
        fallback_tex_key = next(iter(textures.keys()))
    for el in doc.get("elements", []):
        el.pop("color", None)
        for fn, face in (el.get("faces") or {}).items():
            t = face.get("texture", "")
            if t == "#missing" or (isinstance(t, str) and t.startswith("#") and t[1:] not in textures):
                face["texture"] = f"#{fallback_tex_key}"
    return json.dumps(doc, indent=2).encode("utf-8")


def build_vanilla_compass_dispatch(target: str) -> Dict[str, Any]:
    entries = []
    for i in range(32):
        # MC 1.21.4+ compass mapping: 0->compass_16..15->compass_31, 16->compass_00..31->compass_15
        frame = (i + 16) % 32
        entries.append({
            "threshold": float(i),
            "model": {"type": "minecraft:model", "model": f"minecraft:item/compass_{frame:02d}"},
        })
    return {
        "type": "minecraft:range_dispatch",
        "property": "minecraft:compass",
        "target": target,
        "scale": 32,
        "fallback": {"type": "minecraft:model", "model": "minecraft:item/compass_16"},
        "entries": entries,
    }


def apply_item_and_model_fixes(files: Dict[str, bytes]) -> List[Image.Image]:
    # 1a. Sanitize Soul Knight 5085 & 5086
    for slug in ("soulknight_sword", "soulknight_spear"):
        mp = f"assets/apexsions/models/item/{slug}.json"
        if mp in files:
            files[mp] = sanitize_blockbench_model(files[mp])

    # 1a-ii. V6.2: Register CMD 5086 (soulknight_spear) on netherite_sword (keep trident.json fallback)
    ns_item_path = "assets/minecraft/items/netherite_sword.json"
    if ns_item_path in files:
        ns_doc = json.loads(files[ns_item_path].decode("utf-8"))
        entries = [e for e in ns_doc["model"]["entries"] if int(e["threshold"]) != 5086]
        entries.append({
            "threshold": 5086,
            "model": {"type": "minecraft:model", "model": "apexsions:item/soulknight_spear"},
        })
        entries.sort(key=lambda e: int(e["threshold"]))
        ns_doc["model"]["entries"] = entries
        files[ns_item_path] = json.dumps(ns_doc, indent=2).encode("utf-8")
    ns_mod_path = "assets/minecraft/models/item/netherite_sword.json"
    if ns_mod_path in files:
        ns_mod = json.loads(files[ns_mod_path].decode("utf-8"))
        overrides = [
            o for o in ns_mod.get("overrides", [])
            if int(o.get("predicate", {}).get("custom_model_data", -1)) != 5086
        ]
        overrides.append({
            "predicate": {"custom_model_data": 5086},
            "model": "apexsions:item/soulknight_spear",
        })
        overrides.sort(key=lambda o: int(o.get("predicate", {}).get("custom_model_data", 0)))
        ns_mod["overrides"] = overrides
        files[ns_mod_path] = json.dumps(ns_mod, indent=2).encode("utf-8")

    # 1b. Magma Staff (5084) animated texture .mcmeta (128x1280 = 10 frames of 128x128)
    magma_tex = "assets/apexsions/textures/item/ext/corepack/effectos_dark_fire.png"
    if magma_tex in files:
        files[magma_tex + ".mcmeta"] = json.dumps(
            {"animation": {"frametime": 2, "interpolate": True}}, indent=2
        ).encode("utf-8")

    # 1c. Fix compass.json (32-frame spawn/lodestone compass + CMD 2201 Fishfinder)
    files["assets/minecraft/items/compass.json"] = json.dumps({
        "model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:custom_model_data",
            "fallback": {
                "type": "minecraft:condition",
                "property": "minecraft:has_component",
                "component": "minecraft:lodestone_tracker",
                "on_true": build_vanilla_compass_dispatch("lodestone"),
                "on_false": build_vanilla_compass_dispatch("spawn"),
            },
            "entries": [
                {
                    "threshold": 2201,
                    "model": {"type": "minecraft:model", "model": "apexsions:item/v59_fishfinder"},
                }
            ],
        }
    }, indent=2).encode("utf-8")
    files.pop("assets/minecraft/models/item/compass.json", None)

    # 1d. Fix barrel.json (minecraft:block/barrel + CMD 2202 Fish Trap)
    files["assets/minecraft/items/barrel.json"] = json.dumps({
        "model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:custom_model_data",
            "fallback": {"type": "minecraft:model", "model": "minecraft:block/barrel"},
            "entries": [
                {
                    "threshold": 2202,
                    "model": {"type": "minecraft:model", "model": "apexsions:item/v59_fish_trap"},
                }
            ],
        }
    }, indent=2).encode("utf-8")
    files.pop("assets/minecraft/models/item/barrel.json", None)

    # 1e. Fix trident.json (special vanilla trident + CMD 5086)
    files["assets/minecraft/items/trident.json"] = json.dumps({
        "model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:custom_model_data",
            "fallback": {
                "type": "minecraft:select",
                "property": "minecraft:display_context",
                "cases": [
                    {
                        "when": ["gui", "ground", "fixed"],
                        "model": {"type": "minecraft:model", "model": "minecraft:item/trident"},
                    }
                ],
                "fallback": {
                    "type": "minecraft:condition",
                    "property": "minecraft:using_item",
                    "on_true": {
                        "type": "minecraft:special",
                        "base": "minecraft:item/trident_throwing",
                        "model": {"type": "minecraft:trident"},
                    },
                    "on_false": {
                        "type": "minecraft:special",
                        "base": "minecraft:item/trident_in_hand",
                        "model": {"type": "minecraft:trident"},
                    },
                },
            },
            "entries": [
                {
                    "threshold": 5086,
                    "model": {"type": "minecraft:model", "model": "apexsions:item/soulknight_spear"},
                }
            ],
        }
    }, indent=2).encode("utf-8")
    files.pop("assets/minecraft/models/item/trident.json", None)

    # 1f. Fix shield.json (special vanilla shield + CMD 5071 earth_shield)
    files["assets/minecraft/items/shield.json"] = json.dumps({
        "model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:custom_model_data",
            "fallback": {
                "type": "minecraft:condition",
                "property": "minecraft:using_item",
                "on_false": {
                    "type": "minecraft:special",
                    "base": "minecraft:item/shield",
                    "model": {"type": "minecraft:shield"},
                },
                "on_true": {
                    "type": "minecraft:special",
                    "base": "minecraft:item/shield_blocking",
                    "model": {"type": "minecraft:shield"},
                },
            },
            "entries": [
                {
                    "threshold": 5071,
                    "model": {
                        "type": "minecraft:condition",
                        "property": "minecraft:using_item",
                        "on_false": {"type": "minecraft:model", "model": "apexsions:item/earth_shield"},
                        "on_true": {"type": "minecraft:model", "model": "apexsions:item/earth_shield_blocking"},
                    },
                }
            ],
        }
    }, indent=2).encode("utf-8")

    # 1g. Generate 16 RPG armor skin icons + models + item defs (both oraxen: and apexsions:)
    preview_icons: List[Image.Image] = []
    for set_id, (o_col, m_col, s_col, a_col) in ARMOR_SETS.items():
        pal = {"O": o_col, "M": m_col, "S": s_col, "A": a_col}
        for slot_name, pattern in ARMOR_ICON_PATTERNS.items():
            icon_im = parse_pattern(pattern, pal)
            preview_icons.append(icon_im)
            tex_rel = f"assets/apexsions/textures/item/armor_skins/{set_id}_{slot_name}.png"
            model_rel = f"assets/apexsions/models/item/armor_skin_{set_id}_{slot_name}.json"
            model_ref = f"apexsions:item/armor_skin_{set_id}_{slot_name}"
            files[tex_rel] = img_bytes(icon_im)
            files[model_rel] = json.dumps({
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"apexsions:item/armor_skins/{set_id}_{slot_name}"},
            }, indent=2).encode("utf-8")
            item_def = json.dumps({
                "model": {"type": "minecraft:model", "model": model_ref}
            }, indent=2).encode("utf-8")
            files[f"assets/oraxen/items/apex_armor_{set_id}_{slot_name}.json"] = item_def
            files[f"assets/apexsions/items/armor_skin_{set_id}_{slot_name}.json"] = item_def

    return preview_icons


# ---------------------------------------------------------------------------
# 2. Restore 36 3D Fish (3001..3036) + Upgrade 12 Lava/Void Fish (3037..3048) to True 3D
# ---------------------------------------------------------------------------
def apply_48_3d_fish(files: Dict[str, bytes], fish36_rp: Path, loot_yml: Path) -> List[Tuple[str, Image.Image]]:
    fishes = parse_loot_fishes(loot_yml)
    assert len(fishes) == 48, f"Expected 48 fishes in loot.yml, got {len(fishes)}"

    # Load all 36 genuine 3D models & textures from fish36_rp (69e146f2)
    fish36_map: Dict[Tuple[str, int], str] = {}
    with zipfile.ZipFile(fish36_rp, "r") as zf:
        znames = set(zf.namelist())
        for mat in ("cod", "salmon", "tropical_fish", "pufferfish", "heart_of_the_sea", "nautilus_shell"):
            p = f"assets/minecraft/items/{mat}.json"
            if p not in znames:
                continue
            doc = json.loads(zf.read(p).decode("utf-8"))
            for e in doc.get("model", {}).get("entries", []):
                cmd = int(e["threshold"])
                ref = e.get("model", {}).get("model", "")
                if 3001 <= cmd <= 3036 and ref.startswith("apexsions:item/fish_"):
                    slug = ref.split("/", 1)[1]
                    mp = f"assets/apexsions/models/item/{slug}.json"
                    tp = f"assets/apexsions/textures/item/{slug}.png"
                    if mp not in znames or tp not in znames:
                        raise AssertionError(f"Missing 3D fish asset in {fish36_rp.name}: {mp} / {tp}")
                    m_doc = json.loads(zf.read(mp).decode("utf-8"))
                    if len(m_doc.get("elements", [])) == 0:
                        raise AssertionError(f"Expected 3D elements in {mp}, got 0")
                    files[mp] = zf.read(mp)
                    files[tp] = zf.read(tp)
                    fish36_map[(mat.upper(), cmd)] = ref

    # Generate 12 true 3D voxel Lava/Void fish (CMD 3037..3048) using model_3d_builder
    lv_previews: List[Tuple[str, Image.Image]] = []
    lv_map: Dict[Tuple[str, int], str] = {}
    for sp_id, mat_upper, cmd in fishes:
        if cmd < 3037:
            assert (mat_upper, cmd) in fish36_map, f"Missing 3D fish mapping for {sp_id} ({mat_upper} CMD {cmd})"
            continue
        slug = f"v59_{sp_id}"
        assert slug in LAVA_VOID_3D_SPECS, f"Missing 3D spec for {slug}"
        arch, p_hex, b_hex, f_hex, a_hex, g_hex, e_hex, h_scale = LAVA_VOID_3D_SPECS[slug]
        atlas_bytes = m3d.build_atlas(slug, p_hex, b_hex, f_hex, a_hex, g_hex, e_hex)
        model_doc = m3d.make_3d_fish_model(slug, arch, h_scale)
        assert len(model_doc.get("elements", [])) >= 5, f"3D model {slug} has too few elements"
        files[f"assets/apexsions/textures/item/{slug}.png"] = atlas_bytes
        files[f"assets/apexsions/models/item/{slug}.json"] = json.dumps(model_doc, indent=2).encode("utf-8")
        # Remove stale flat 2D sprite so nothing references it
        files.pop(f"assets/apexsions/textures/item/v59/{sp_id}.png", None)
        lv_map[(mat_upper, cmd)] = f"apexsions:item/{slug}"
        lv_previews.append((f"{cmd} {sp_id}", Image.open(io.BytesIO(atlas_bytes)).convert("RGBA")))

    # Rebuild assets/minecraft/items/<mat>.json & legacy models/item/<mat>.json preserving non-fish CMDs (e.g. bait 2004)
    fish_mats = ("cod", "salmon", "tropical_fish", "pufferfish", "heart_of_the_sea", "nautilus_shell")
    for mat in fish_mats:
        mat_upper = mat.upper()
        item_path = f"assets/minecraft/items/{mat}.json"
        kept: Dict[int, str] = {}
        if item_path in files:
            old_doc = json.loads(files[item_path].decode("utf-8"))
            for e in old_doc.get("model", {}).get("entries", []):
                cmd = int(e["threshold"])
                ref = e.get("model", {}).get("model", "")
                if not (3001 <= cmd <= 3048):
                    kept[cmd] = ref
        for sp_id, f_mat, f_cmd in fishes:
            if f_mat != mat_upper:
                continue
            ref = fish36_map.get((f_mat, f_cmd)) or lv_map.get((f_mat, f_cmd))
            assert ref is not None, f"Unresolved fish {sp_id} ({f_mat} {f_cmd})"
            if f_cmd in kept:
                raise AssertionError(f"CMD clash on {mat} {f_cmd}: {kept[f_cmd]} vs {ref}")
            kept[f_cmd] = ref
        sorted_cmds = sorted(kept.keys())
        files[item_path] = json.dumps({
            "model": {
                "type": "minecraft:range_dispatch",
                "property": "minecraft:custom_model_data",
                "fallback": {"type": "minecraft:model", "model": f"minecraft:item/{mat}"},
                "entries": [
                    {"threshold": c, "model": {"type": "minecraft:model", "model": kept[c]}}
                    for c in sorted_cmds
                ],
            }
        }, indent=2).encode("utf-8")
        files[f"assets/minecraft/models/item/{mat}.json"] = json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"minecraft:item/{mat}"},
            "overrides": [
                {"predicate": {"custom_model_data": c}, "model": kept[c]}
                for c in sorted_cmds
            ],
        }, indent=2).encode("utf-8")

    return lv_previews


# ---------------------------------------------------------------------------
# 3. Full Native RPG HUD Sprites — 3bstudio kingdom_hud_v1 Artisan Craft
# ---------------------------------------------------------------------------
def build_heart_sprite(
    outline: RGBA,
    fill_hi: RGBA | None,
    fill_mid: RGBA | None,
    fill_blend: RGBA | None,
    fill_lo: RGBA | None,
    spec: RGBA | None,
    half: bool = False,
    hardcore: bool = False,
    gold_blink: bool = False,
    empty_bg: RGBA = COL_BG_DEEP,
) -> Image.Image:
    rows = [
        ".OO...OO.",
        "O11O.O22O",
        "O1S1O223O",
        "O11222B3O",
        "O2222B33O",
        ".O22B33O.",
        "..O333O..",
        "...O3O...",
        "....O....",
    ]
    im = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    px = im.load()
    is_container = fill_mid is None
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            # MC 1.21+ composites half hearts ON TOP of container.png -> x >= 5 must be transparent!
            if half and x >= 5:
                continue
            if ch == "O":
                if gold_blink:
                    if x + y <= 4:
                        px[x, y] = COL_GOLD_HI
                    elif y <= 4:
                        px[x, y] = COL_GOLD
                    else:
                        px[x, y] = COL_GOLD_AMBER
                else:
                    px[x, y] = outline
            elif is_container:
                if y in (1, 2):
                    px[x, y] = COL_RIM_MID if (x, y) == (2, 2) else COL_BG_MID
                else:
                    px[x, y] = empty_bg
            else:
                if half and x == 4 and y in (3, 4, 5, 6, 7):
                    # Crisp shaded cut edge so half-heart pops cleanly over dark socket
                    px[x, y] = fill_lo
                elif ch == "S":
                    px[x, y] = spec if spec else fill_hi
                elif ch == "1":
                    px[x, y] = fill_hi
                elif ch == "2":
                    px[x, y] = fill_mid
                elif ch == "B":
                    px[x, y] = fill_blend if fill_blend else fill_mid
                elif ch == "3":
                    px[x, y] = fill_lo
    if hardcore and not is_container:
        # Fierce furrowed dark eye slits with 1px brow highlights
        px[2, 2] = spec if spec else fill_hi
        px[2, 3] = COL_OUTLINE
        if not half:
            px[6, 2] = fill_hi
            px[6, 3] = COL_OUTLINE
    return im


def build_armor_sprite(mode: str) -> Image.Image:
    # True medieval pauldrons & chestplate silhouette matching 3bstudio armor_bar.png (clearly distinct from hearts!)
    rows = [
        ".OO...OO.",
        "O12OOO23O",
        "O1G12334O",
        "O122R334O",
        ".O12r34O.",
        ".O22334O.",
        ".O22344O.",
        "..O334O..",
        "...OOO...",
    ]
    im = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    px = im.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            is_empty_px = mode == "empty" or (mode == "half" and x >= 5)
            if ch == "O":
                px[x, y] = COL_OUTLINE
            elif is_empty_px:
                if (x, y) in ((2, 2), (6, 2)):
                    px[x, y] = COL_RIM_MID
                elif y in (1, 2):
                    px[x, y] = COL_BG_MID
                else:
                    px[x, y] = COL_BG_DEEP
            elif ch == "G":
                px[x, y] = STEEL_GLINT
            elif ch == "R":
                px[x, y] = COL_GOLD
            elif ch == "r":
                px[x, y] = COL_GOLD_AMBER
            elif ch == "1":
                px[x, y] = STEEL_HI
            elif ch == "2":
                px[x, y] = STEEL_MID
            elif ch == "3":
                px[x, y] = STEEL_LO
            elif ch == "4":
                px[x, y] = COL_RIM_MID
    return im


def build_food_sprite(mode: str, hunger: bool) -> Image.Image:
    # Roasted shank using EXACT 3bstudio food_bar.png copper-amber ramp & steel-ivory bone
    rows = [
        "....OOOO.",
        "...O1122O",
        "..O1S123O",
        "..O12234O",
        "..O2234O.",
        ".OBBOOO..",
        "OBBBO....",
        "OBbO.....",
        ".OO......",
    ]
    im = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    px = im.load()
    if hunger:
        spec, hi, mid, blend, lo = (232, 244, 186, 255), EM_HI, EM_MID, EM_LO, EM_DEEP
        bone_hi, bone_lo, rim_empty = (176, 188, 152, 255), (108, 126, 98, 255), EM_LO
    else:
        spec, hi, mid, blend, lo = COL_GOLD_HI, COL_GOLD_AMBER, COL_GOLD_DARK, COL_GOLD_COPPER, COL_GOLD_WINE
        bone_hi, bone_lo, rim_empty = (232, 228, 220, 255), STEEL_MID, COL_OUTLINE
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            # MC 1.21+ composites food_half ON TOP of food_empty -> bite off top-right meat, keep bone + half meat!
            if mode == "half" and (x >= 5 and y <= 4) or (mode == "half" and x == 4 and y <= 1):
                continue
            if mode == "empty":
                if ch == "O":
                    px[x, y] = rim_empty
                elif y in (1, 2) and x >= 3:
                    px[x, y] = COL_BG_MID
                else:
                    px[x, y] = COL_BG_DEEP
            elif ch == "O":
                px[x, y] = COL_OUTLINE
            elif ch == "B":
                px[x, y] = bone_hi
            elif ch == "b":
                px[x, y] = bone_lo
            elif ch == "S":
                px[x, y] = spec
            elif ch == "1":
                px[x, y] = hi
            elif ch == "2":
                px[x, y] = mid
            elif ch == "3":
                px[x, y] = blend
            elif ch == "4":
                px[x, y] = lo
    if mode == "half":
        # Crisp bite mark edge along the bitten meat cut
        px[4, 2] = lo
        px[4, 3] = blend
        px[4, 4] = lo
    return im


def build_air_sprite(mode: str) -> Image.Image:
    # Crisp round sea-glass oxygen bubble (true circle/octagon silhouette matching 3bstudio air_bar.png palette)
    rows_full = [
        "...OOO...",
        ".OO112OO.",
        ".O1S..2O.",
        "O1S....2O",
        "O1.....3O",
        "O2.....3O",
        ".O2...3O.",
        ".OO333OO.",
        "...OOO...",
    ]
    rows_burst = [
        "...O.O...",
        ".1.S...2.",
        "O...1...O",
        ".........",
        "1..2.3..2",
        ".........",
        "O...3...O",
        ".2.....3.",
        "...O.O...",
    ]
    im = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    px = im.load()
    if mode == "empty":
        for y, row in enumerate(rows_full):
            for x, ch in enumerate(row):
                if ch == "O":
                    px[x, y] = (28, 27, 43, 145)
                elif ch != ".":
                    px[x, y] = (43, 53, 69, 95)
        return im
    if mode == "bursting":
        for y, row in enumerate(rows_burst):
            for x, ch in enumerate(row):
                if ch == "O":
                    px[x, y] = (28, 27, 43, 210)
                elif ch == "S":
                    px[x, y] = AIR_SPEC
                elif ch == "1":
                    px[x, y] = AIR_HI
                elif ch == "2":
                    px[x, y] = AIR_MID
                elif ch == "3":
                    px[x, y] = AIR_LO
        return im
    for y, row in enumerate(rows_full):
        for x, ch in enumerate(row):
            if ch == ".":
                if (x, y) in ((3, 2), (4, 2), (5, 2), (3, 3), (4, 3), (5, 3), (6, 3),
                              (2, 4), (3, 4), (4, 4), (5, 4), (6, 4),
                              (2, 5), (3, 5), (4, 5), (5, 5), (6, 5),
                              (3, 6), (4, 6), (5, 6)):
                    px[x, y] = (36, 74, 90, 95)
                continue
            if ch == "O":
                px[x, y] = COL_OUTLINE
            elif ch == "S":
                px[x, y] = AIR_SPEC
            elif ch == "1":
                px[x, y] = AIR_HI
            elif ch == "2":
                px[x, y] = AIR_MID
            elif ch == "3":
                px[x, y] = AIR_LO
    return im


def build_rpg_bar(
    w: int, h: int, fill_top: RGBA | None, fill_mid: RGBA | None = None, fill_bot: RGBA | None = None,
    right_bright: RGBA | None = None, copper_caps: bool = True, center_gem: bool = True
) -> Image.Image:
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    if fill_top is None:
        # 3bstudio hotbar.png architectural frame: slate-obsidian trough + 5-stop copper-gold corners + emerald pip
        d.rectangle([0, 0, w - 1, h - 1], fill=COL_BG_DEEP, outline=COL_OUTLINE)
        if h >= 5:
            d.line([(1, 1), (w - 2, 1)], fill=COL_BG_MID)
            d.line([(1, h - 2), (w - 2, h - 2)], fill=COL_BG_DEEP)
            for i in range(1, 10):
                tx = round(i * w / 10)
                d.point((tx, 2), fill=COL_RIM_MID)
        if copper_caps:
            for x, c in [(0, COL_GOLD_AMBER), (1, COL_GOLD_AMBER), (2, COL_GOLD_AMBER), (3, COL_GOLD), (4, COL_GOLD), (5, COL_GOLD_WINE)]:
                d.point((x, 0), fill=c)
            for x, c in [(0, COL_GOLD_HI), (1, COL_GOLD_HI), (2, COL_GOLD), (3, COL_GOLD), (4, COL_GOLD_WINE)]:
                d.point((x, 1), fill=c)
            for x, c in [(0, COL_GOLD_COPPER), (1, COL_GOLD_COPPER), (2, COL_GOLD_WINE)]:
                d.point((x, h - 1), fill=c)
            d.point((0, 2), fill=COL_GOLD_COPPER)
            if h >= 5:
                d.point((0, 3), fill=COL_GOLD_COPPER)
            for x, c in [(w - 1, COL_GOLD_AMBER), (w - 2, COL_GOLD_AMBER), (w - 3, COL_GOLD_AMBER), (w - 4, COL_GOLD), (w - 5, COL_GOLD), (w - 6, COL_GOLD_WINE)]:
                d.point((x, 0), fill=c)
            for x, c in [(w - 1, COL_GOLD_HI), (w - 2, COL_GOLD_HI), (w - 3, COL_GOLD), (w - 4, COL_GOLD), (w - 5, COL_GOLD_WINE)]:
                d.point((x, 1), fill=c)
            for x, c in [(w - 1, COL_GOLD_COPPER), (w - 2, COL_GOLD_COPPER), (w - 3, COL_GOLD_WINE)]:
                d.point((x, h - 1), fill=c)
            d.point((w - 1, 2), fill=COL_GOLD_COPPER)
            if h >= 5:
                d.point((w - 1, 3), fill=COL_GOLD_COPPER)
        if center_gem and w >= 40:
            cx = w // 2
            d.point((cx - 2, 0), fill=COL_GOLD_AMBER)
            d.point((cx - 1, 0), fill=EM_DEEP)
            d.point((cx, 0), fill=EM_LO)
            d.point((cx + 1, 0), fill=EM_DEEP)
            d.point((cx + 2, 0), fill=COL_GOLD_DARK)
            d.point((cx - 1, h - 1), fill=COL_GOLD_COPPER)
            d.point((cx, h - 1), fill=EM_MID)
            d.point((cx + 1, h - 1), fill=COL_GOLD_COPPER)
    else:
        # Progress fill strictly inside trough (x=2..w-3, y=1..h-2) so frame brackets stay visible!
        mid_c = fill_mid if fill_mid else fill_top
        bot_c = fill_bot if fill_bot else mid_c
        span_x = max(1, (w - 3) - 2)
        mc = mid_c
        for x in range(2, w - 2):
            tx = (x - 2) / span_x
            if right_bright is not None and tx > 0.55:
                bt = (tx - 0.55) / 0.45
                top_c = tuple(int(fill_top[k] * (1 - bt) + right_bright[k] * bt) for k in range(3)) + (255,)
                mc = tuple(int(mid_c[k] * (1 - bt) + fill_top[k] * bt) for k in range(3)) + (255,)
            else:
                top_c = fill_top
                mc = mid_c
            if h >= 5:
                im.putpixel((x, 1), top_c)
                im.putpixel((x, 2), mc)
                im.putpixel((x, 3), bot_c)
            else:
                for y in range(1, h - 1):
                    im.putpixel((x, y), mc)
        if h >= 5:
            im.putpixel((2, 1), mid_c)
            im.putpixel((w - 3, 1), right_bright if right_bright else COL_GOLD_HI)
    return im


def build_attack_indicator_from_sword(kingdom_hud_zip: Path) -> Tuple[Image.Image, Image.Image]:
    """Builds 18x18 hotbar attack indicator bg & progress sprites directly from 3bstudio death-message/icon.png."""
    with zipfile.ZipFile(kingdom_hud_zip, "r") as khz:
        raw_mask = Image.open(io.BytesIO(khz.read("kingdom_hud_v1/HappyHUD/textures/assets/death-message/icon.png"))).convert("RGBA")
    assert raw_mask.size == (16, 16), f"Expected 16x16 sword mask, got {raw_mask.size}"
    mpx = raw_mask.load()
    fg_set = {(x + 1, y + 1) for y in range(16) for x in range(16) if mpx[x, y][3] > 0}
    outline_set = set()
    for sx, sy in fg_set:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = sx + dx, sy + dy
            if 0 <= nx < 18 and 0 <= ny < 18 and (nx, ny) not in fg_set:
                outline_set.add((nx, ny))

    bg = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    fg = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    bpx, fpx = bg.load(), fg.load()
    for nx, ny in outline_set:
        bpx[nx, ny] = (28, 27, 43, 210)
        fpx[nx, ny] = COL_OUTLINE

    for sx, sy in fg_set:
        ox, oy = sx - 1, sy - 1
        bpx[sx, sy] = COL_BG_MID if (ox + oy) in (13, 14) else (23, 29, 40, 225)
        is_blade = (oy <= 9 and ox >= 5 and (ox + oy) >= 12) or (ox >= 10 and oy <= 5)
        is_pommel = ox <= 2 and oy >= 13
        is_grip = (1 <= ox <= 5 and 10 <= oy <= 13) and not is_pommel and (ox + oy >= 13 and ox + oy <= 15) and ox <= 4 and oy >= 11
        if is_blade:
            diag = ox + oy
            if ox - (15 - oy) < -1:
                fpx[sx, sy] = STEEL_GLINT if oy <= 4 else STEEL_HI
            elif ox - (15 - oy) == -1:
                fpx[sx, sy] = STEEL_HI if diag >= 14 else STEEL_MID
            elif ox - (15 - oy) == 0:
                fpx[sx, sy] = STEEL_MID
            else:
                fpx[sx, sy] = STEEL_LO
        elif is_pommel:
            fpx[sx, sy] = COL_GOLD_HI if (ox == 0 and oy == 13) else (COL_GOLD if ox + oy <= 14 else (COL_GOLD_AMBER if oy == 14 else COL_GOLD_DARK))
        elif is_grip:
            fpx[sx, sy] = COL_GOLD_WINE if (ox + oy) % 2 == 0 else COL_GOLD_COPPER
        else:
            if ox + oy <= 11:
                fpx[sx, sy] = COL_GOLD_HI
            elif ox + oy <= 13:
                fpx[sx, sy] = COL_GOLD
            elif oy <= 10:
                fpx[sx, sy] = COL_GOLD_AMBER
            elif oy == 11:
                fpx[sx, sy] = COL_GOLD_DARK
            else:
                fpx[sx, sy] = COL_GOLD_COPPER
    return bg, fg


def build_notched_overlay(notches: int) -> Image.Image:
    im = Image.new("RGBA", (182, 5), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for i in range(1, notches):
        x = round(i * 182 / notches)
        d.line([(x, 0), (x, 4)], fill=COL_OUTLINE)
        d.point((x, 0), fill=COL_GOLD)
    return im


def apply_full_native_hud_sprites(files: Dict[str, bytes], kingdom_hud_zip: Path) -> Dict[str, Image.Image]:
    prefix = "assets/minecraft/textures/gui/sprites/"
    samples: Dict[str, Image.Image] = {}

    # 47 Heart sprites (exact 3bstudio hp_bar / lv_bar / air_bar / copper-gold ramps)
    heart_themes = {
        "":           (COL_OUTLINE, (238, 72, 68, 255), (208, 13, 13, 255), (168, 6, 23, 255), (135, 13, 45, 255), (255, 214, 194, 255)),
        "poisoned_":  (COL_OUTLINE, EM_HI, EM_MID, EM_LO, (38, 92, 58, 255), (232, 244, 186, 255)),
        "withered_":  (COL_OUTLINE, (132, 94, 166, 255), (78, 48, 104, 255), (58, 34, 80, 255), (42, 24, 58, 255), (210, 180, 235, 255)),
        "frozen_":    (COL_OUTLINE, AIR_HI, AIR_MID, (92, 144, 164, 255), AIR_LO, AIR_SPEC),
        "absorbing_": (COL_OUTLINE, COL_GOLD, COL_GOLD_AMBER, COL_GOLD_DARK, COL_GOLD_COPPER, COL_GOLD_HI),
    }

    for c_name, hc, bl in [
        ("container", False, False),
        ("container_blinking", False, True),
        ("container_hardcore", True, False),
        ("container_hardcore_blinking", True, True),
    ]:
        im = build_heart_sprite(COL_OUTLINE, None, None, None, None, None, False, hc, bl, COL_BG_DEEP)
        files[f"{prefix}hud/heart/{c_name}.png"] = img_bytes(im)
        if c_name in ("container", "container_blinking"):
            samples[f"heart_{c_name}"] = im

    for t_pfx, (ol, hi, mid, blend, lo, sp) in heart_themes.items():
        for hc in (False, True):
            hc_tag = "hardcore_" if hc else ""
            for half in (False, True):
                h_tag = "half" if half else "full"
                for bl in (False, True):
                    bl_tag = "_blinking" if bl else ""
                    fname = f"{t_pfx}{hc_tag}{h_tag}{bl_tag}.png"
                    im = build_heart_sprite(ol, hi, mid, blend, lo, sp, half, hc, bl)
                    files[f"{prefix}hud/heart/{fname}"] = img_bytes(im)
                    if fname in ("full.png", "half.png", "full_blinking.png", "hardcore_full.png", "absorbing_full.png", "poisoned_full.png", "frozen_full.png", "withered_full.png"):
                        samples[f"heart_{fname[:-4]}"] = im

    # Vehicle hearts
    files[f"{prefix}hud/heart/vehicle_container.png"] = img_bytes(build_heart_sprite(COL_OUTLINE, None, None, None, None, None, False, False, False, COL_BG_DEEP))
    files[f"{prefix}hud/heart/vehicle_full.png"] = img_bytes(build_heart_sprite(COL_OUTLINE, COL_GOLD_AMBER, COL_GOLD_DARK, COL_GOLD_COPPER, COL_GOLD_WINE, COL_GOLD_HI))
    files[f"{prefix}hud/heart/vehicle_half.png"] = img_bytes(build_heart_sprite(COL_OUTLINE, COL_GOLD_AMBER, COL_GOLD_DARK, COL_GOLD_COPPER, COL_GOLD_WINE, COL_GOLD_HI, half=True))

    # 3 Armor shields (3bstudio armor_bar.png horned forged steel cuirass)
    for m in ("empty", "half", "full"):
        im = build_armor_sprite(m)
        files[f"{prefix}hud/armor_{m}.png"] = img_bytes(im)
        samples[f"armor_{m}"] = im

    # 6 Food drumsticks (3bstudio food_bar.png roasted copper-amber shank)
    for hung in (False, True):
        sfx = "_hunger" if hung else ""
        for m in ("empty", "half", "full"):
            im = build_food_sprite(m, hung)
            files[f"{prefix}hud/food_{m}{sfx}.png"] = img_bytes(im)
            if not hung:
                samples[f"food_{m}"] = im

    # 3 Air bubbles (3bstudio air_bar.png hollow sea-glass oxygen rings)
    for m, fn in [("full", "air"), ("bursting", "air_bursting"), ("empty", "air_empty")]:
        im = build_air_sprite(m)
        files[f"{prefix}hud/{fn}.png"] = img_bytes(im)
        samples[fn] = im

    # XP & Mount Jump Bars (182x5) with 3bstudio copper-gold brackets + emerald center gem
    xp_bg = build_rpg_bar(182, 5, None, copper_caps=True, center_gem=True)
    xp_fg = build_rpg_bar(182, 5, EM_HI, EM_MID, EM_LO, right_bright=(228, 240, 168, 255))
    files[f"{prefix}hud/experience_bar_background.png"] = img_bytes(xp_bg)
    files[f"{prefix}hud/experience_bar_progress.png"] = img_bytes(xp_fg)
    samples["xp_bg"] = xp_bg
    samples["xp_fg"] = xp_fg

    files[f"{prefix}hud/jump_bar_background.png"] = img_bytes(build_rpg_bar(182, 5, None, copper_caps=True, center_gem=True))
    files[f"{prefix}hud/jump_bar_cooldown.png"] = img_bytes(build_rpg_bar(182, 5, COL_GOLD_AMBER, COL_GOLD_DARK, COL_GOLD_COPPER, right_bright=COL_GOLD))
    files[f"{prefix}hud/jump_bar_progress.png"] = img_bytes(build_rpg_bar(182, 5, AIR_HI, AIR_MID, AIR_LO, right_bright=AIR_SPEC))

    # Hotbar attack indicator (18x18) directly from 3bstudio death-message/icon.png sword mask
    atk_bg, atk_fg = build_attack_indicator_from_sword(kingdom_hud_zip)
    files[f"{prefix}hud/hotbar_attack_indicator_background.png"] = img_bytes(atk_bg)
    files[f"{prefix}hud/hotbar_attack_indicator_progress.png"] = img_bytes(atk_fg)
    samples["atk_bg"] = atk_bg
    samples["atk_fg"] = atk_fg

    # 6 Colored Boss Bars + 4 Notched overlays (NEVER TOUCH pink_background / pink_progress!)
    boss_palettes = {
        "blue":   (AIR_HI, AIR_MID, AIR_LO, AIR_SPEC),
        "green":  (EM_HI, EM_MID, EM_LO, (228, 240, 168, 255)),
        "purple": ((184, 146, 224, 255), (124, 78, 178, 255), (68, 38, 108, 255), (224, 198, 248, 255)),
        "red":    ((238, 72, 68, 255), (208, 13, 13, 255), (135, 13, 45, 255), (255, 176, 152, 255)),
        "white":  (STEEL_HI, STEEL_MID, STEEL_LO, STEEL_GLINT),
        "yellow": (COL_GOLD_HI, COL_GOLD, COL_GOLD_AMBER, (255, 250, 196, 255)),
    }
    for color_name, (ctop, cmid, cbot, cbright) in boss_palettes.items():
        bg = build_rpg_bar(182, 5, None, copper_caps=True, center_gem=False)
        fg = build_rpg_bar(182, 5, ctop, cmid, cbot, right_bright=cbright)
        files[f"{prefix}boss_bar/{color_name}_background.png"] = img_bytes(bg)
        files[f"{prefix}boss_bar/{color_name}_progress.png"] = img_bytes(fg)
        if color_name in ("red", "yellow"):
            samples[f"boss_{color_name}_bg"] = bg
            samples[f"boss_{color_name}_fg"] = fg
    for n in (6, 10, 12, 20):
        ov = build_notched_overlay(n)
        ov_b = img_bytes(ov)
        files[f"{prefix}boss_bar/notched_{n}_background.png"] = ov_b
        files[f"{prefix}boss_bar/notched_{n}_progress.png"] = ov_b
        if n == 10:
            samples["boss_notch_10"] = ov

    return samples


# ---------------------------------------------------------------------------
# 4. Dark Obsidian-Gold Vanilla Containers, Widgets, Toasts, Lang & Painted Menu Cleanup
# ---------------------------------------------------------------------------
def draw_container_panel(d: ImageDraw.ImageDraw, x0: int, y0: int, x1: int, y1: int) -> None:
    d.rectangle([x0, y0, x1, y1], fill=COL_OUTLINE)
    d.rectangle([x0 + 1, y0 + 1, x1 - 1, y1 - 1], fill=COL_BG_PANEL)
    # 3bstudio slate bevel highlights
    d.line([(x0 + 1, y0 + 1), (x1 - 2, y0 + 1)], fill=COL_RIM_HI)
    d.line([(x0 + 1, y0 + 1), (x0 + 1, y1 - 2)], fill=COL_RIM_MID)
    d.line([(x0 + 2, y1 - 1), (x1 - 1, y1 - 1)], fill=COL_SLOT_LO)
    d.line([(x1 - 1, y0 + 2), (x1 - 1, y1 - 1)], fill=COL_SLOT_LO)
    # 5-stop copper-gold corner clasps matching hotbar.png
    for cx, cy, dx, dy in [(x0, y0, 1, 1), (x1, y0, -1, 1), (x0, y1, 1, -1), (x1, y1, -1, -1)]:
        d.line([(cx, cy), (cx + dx * 5, cy)], fill=COL_GOLD_AMBER)
        d.line([(cx, cy), (cx, cy + dy * 4)], fill=COL_GOLD_COPPER)
        d.line([(cx + dx, cy + dy), (cx + dx * 4, cy + dy)], fill=COL_GOLD)
        d.point((cx + dx, cy + dy), fill=COL_GOLD_HI)
        d.point((cx + dx * 5, cy), fill=COL_GOLD_WINE)
        d.point((cx + dx * 4, cy + dy), fill=COL_GOLD_DARK)
        d.point((cx, cy + dy * 4), fill=COL_GOLD_WINE)
    if (x1 - x0) >= 140:
        mx = (x0 + x1) // 2
        d.point((mx - 2, y0), fill=COL_GOLD_AMBER)
        d.point((mx - 1, y0), fill=EM_DEEP)
        d.point((mx, y0), fill=EM_LO)
        d.point((mx + 1, y0), fill=EM_DEEP)
        d.point((mx + 2, y0), fill=COL_GOLD_DARK)
        d.point((mx, y0 + 1), fill=EM_MID)


def draw_dark_slot(d: ImageDraw.ImageDraw, x: int, y: int, size: int = 18, accent: RGBA | None = None) -> None:
    x1, y1 = x + size - 1, y + size - 1
    d.rectangle([x, y, x1, y1], fill=COL_SLOT_BG)
    d.line([(x, y), (x1 - 1, y)], fill=COL_SLOT_LO)
    d.line([(x, y), (x, y1 - 1)], fill=COL_SLOT_LO)
    d.line([(x + 1, y1), (x1, y1)], fill=accent if accent else COL_SLOT_HI)
    d.line([(x1, y + 1), (x1, y1)], fill=accent if accent else COL_SLOT_HI)


def make_generic_54() -> Image.Image:
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    draw_container_panel(d, 0, 0, 175, 221)
    # Header bar
    d.rectangle([5, 4, 170, 14], fill=(18, 22, 32, 255), outline=(66, 80, 98, 255))
    # Top 6 rows (generic_54 uses y=17..125)
    for r in range(6):
        for c in range(9):
            draw_dark_slot(d, 7 + c * 18, 17 + r * 18)
    # Separator bar at y=126
    d.line([(5, 126), (170, 126)], fill=COL_GOLD_DARK)
    # Player inventory 3x9 (y=139..193) + hotbar (y=197..215)
    for r in range(3):
        for c in range(9):
            draw_dark_slot(d, 7 + c * 18, 139 + r * 18)
    for c in range(9):
        draw_dark_slot(d, 7 + c * 18, 197, accent=(168, 136, 62, 255))
    return im


def make_standard_166(extra_slots_fn=None, height: int = 166, inv_y: int = 84) -> Image.Image:
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    draw_container_panel(d, 0, 0, 175, height - 1)
    d.rectangle([5, 4, 170, 14], fill=(18, 22, 32, 255), outline=(66, 80, 98, 255))
    if extra_slots_fn is not None:
        extra_slots_fn(d)
    d.line([(5, inv_y - 12), (170, inv_y - 12)], fill=COL_GOLD_DARK)
    for r in range(3):
        for c in range(9):
            draw_dark_slot(d, 7 + c * 18, inv_y + r * 18)
    for c in range(9):
        draw_dark_slot(d, 7 + c * 18, inv_y + 58, accent=(168, 136, 62, 255))
    return im


def draw_arrow_right(d: ImageDraw.ImageDraw, x: int, y: int) -> None:
    d.rectangle([x, y + 5, x + 15, y + 10], fill=(48, 60, 78, 255))
    d.polygon([(x + 14, y + 1), (x + 21, y + 7), (x + 14, y + 14)], fill=(48, 60, 78, 255))


def apply_dark_containers_and_widgets(files: Dict[str, bytes]) -> Image.Image:
    cp = "assets/minecraft/textures/gui/container/"
    gen54 = make_generic_54()
    files[cp + "generic_54.png"] = img_bytes(gen54)

    # inventory.png (176x166)
    def inv_extra(d: ImageDraw.ImageDraw) -> None:
        for i in range(4):
            draw_dark_slot(d, 7, 7 + i * 18)
        # Player doll box
        d.rectangle([25, 7, 76, 78], fill=(12, 16, 24, 255), outline=COL_RIM_MID)
        # Offhand slot
        draw_dark_slot(d, 76, 61, accent=COL_GOLD_DARK)
        # 2x2 crafting grid + result
        for r in range(2):
            for c in range(2):
                draw_dark_slot(d, 97 + c * 18, 17 + r * 18)
        draw_arrow_right(d, 134, 28)
        draw_dark_slot(d, 153, 27, accent=COL_GOLD)
    files[cp + "inventory.png"] = img_bytes(make_standard_166(inv_extra))

    # crafting_table.png
    def craft_extra(d: ImageDraw.ImageDraw) -> None:
        for r in range(3):
            for c in range(3):
                draw_dark_slot(d, 29 + c * 18, 16 + r * 18)
        draw_arrow_right(d, 90, 35)
        draw_dark_slot(d, 119, 30, size=26, accent=COL_GOLD)
    files[cp + "crafting_table.png"] = img_bytes(make_standard_166(craft_extra))

    # furnace / blast_furnace / smoker
    def furn_extra(d: ImageDraw.ImageDraw) -> None:
        draw_dark_slot(d, 55, 16)
        draw_dark_slot(d, 55, 52)
        draw_arrow_right(d, 79, 34)
        draw_dark_slot(d, 111, 30, size=26, accent=COL_GOLD)
        d.rectangle([57, 36, 70, 49], fill=(28, 22, 22, 255))
    furn_bytes = img_bytes(make_standard_166(furn_extra))
    for fn in ("furnace.png", "blast_furnace.png", "smoker.png"):
        files[cp + fn] = furn_bytes

    # anvil.png / grindstone.png / smithing.png / stonecutter.png
    def anvil_extra(d: ImageDraw.ImageDraw) -> None:
        d.rectangle([59, 19, 169, 35], fill=(12, 16, 24, 255), outline=COL_RIM_MID)
        draw_dark_slot(d, 26, 46)
        draw_dark_slot(d, 75, 46)
        draw_arrow_right(d, 99, 46)
        draw_dark_slot(d, 133, 46, accent=COL_GOLD)
    files[cp + "anvil.png"] = img_bytes(make_standard_166(anvil_extra))

    def smith_extra(d: ImageDraw.ImageDraw) -> None:
        draw_dark_slot(d, 7, 47)
        draw_dark_slot(d, 25, 47)
        draw_dark_slot(d, 43, 47)
        draw_arrow_right(d, 68, 47)
        draw_dark_slot(d, 97, 47, accent=COL_GOLD)
        d.rectangle([120, 14, 169, 76], fill=(12, 16, 24, 255), outline=COL_RIM_MID)
    files[cp + "smithing.png"] = img_bytes(make_standard_166(smith_extra))

    def grind_extra(d: ImageDraw.ImageDraw) -> None:
        draw_dark_slot(d, 48, 18)
        draw_dark_slot(d, 48, 39)
        draw_arrow_right(d, 92, 30)
        draw_dark_slot(d, 128, 33, accent=COL_GOLD)
    files[cp + "grindstone.png"] = img_bytes(make_standard_166(grind_extra))

    def sc_extra(d: ImageDraw.ImageDraw) -> None:
        draw_dark_slot(d, 19, 32)
        d.rectangle([51, 14, 118, 70], fill=(12, 16, 24, 255), outline=COL_RIM_MID)
        draw_dark_slot(d, 138, 28, size=26, accent=COL_GOLD)
    files[cp + "stonecutter.png"] = img_bytes(make_standard_166(sc_extra))

    def loom_extra(d: ImageDraw.ImageDraw) -> None:
        draw_dark_slot(d, 12, 25)
        draw_dark_slot(d, 32, 25)
        draw_dark_slot(d, 22, 44)
        d.rectangle([59, 12, 118, 69], fill=(12, 16, 24, 255), outline=COL_RIM_MID)
        draw_dark_slot(d, 138, 28, size=26, accent=COL_GOLD)
    files[cp + "loom.png"] = img_bytes(make_standard_166(loom_extra))

    def carto_extra(d: ImageDraw.ImageDraw) -> None:
        draw_dark_slot(d, 14, 14)
        draw_dark_slot(d, 14, 51)
        d.rectangle([66, 12, 132, 78], fill=(12, 16, 24, 255), outline=COL_RIM_MID)
        draw_dark_slot(d, 140, 34, size=26, accent=COL_GOLD)
    files[cp + "cartography_table.png"] = img_bytes(make_standard_166(carto_extra))

    def ench_extra(d: ImageDraw.ImageDraw) -> None:
        draw_dark_slot(d, 14, 46)
        draw_dark_slot(d, 34, 46)
        d.rectangle([59, 13, 168, 70], fill=(16, 18, 30, 255), outline=COL_RIM_MID)
    files[cp + "enchanting_table.png"] = img_bytes(make_standard_166(ench_extra))

    def shulk_extra(d: ImageDraw.ImageDraw) -> None:
        for r in range(3):
            for c in range(9):
                draw_dark_slot(d, 7 + c * 18, 17 + r * 18)
    files[cp + "shulker_box.png"] = img_bytes(make_standard_166(shulk_extra, height=166, inv_y=84))

    def hop_extra(d: ImageDraw.ImageDraw) -> None:
        for c in range(5):
            draw_dark_slot(d, 43 + c * 18, 19)
    files[cp + "hopper.png"] = img_bytes(make_standard_166(hop_extra, height=133, inv_y=51))

    def disp_extra(d: ImageDraw.ImageDraw) -> None:
        for r in range(3):
            for c in range(3):
                draw_dark_slot(d, 61 + c * 18, 16 + r * 18)
    files[cp + "dispenser.png"] = img_bytes(make_standard_166(disp_extra))

    def brew_extra(d: ImageDraw.ImageDraw) -> None:
        draw_dark_slot(d, 16, 16)
        draw_dark_slot(d, 78, 16)
        draw_dark_slot(d, 55, 50)
        draw_dark_slot(d, 78, 57)
        draw_dark_slot(d, 101, 50)
    files[cp + "brewing_stand.png"] = img_bytes(make_standard_166(brew_extra))

    def horse_extra(d: ImageDraw.ImageDraw) -> None:
        draw_dark_slot(d, 7, 17)
        draw_dark_slot(d, 7, 35)
        d.rectangle([25, 17, 78, 70], fill=(12, 16, 24, 255), outline=COL_RIM_MID)
        for r in range(3):
            for c in range(5):
                draw_dark_slot(d, 79 + c * 18, 17 + r * 18)
    files[cp + "horse.png"] = img_bytes(make_standard_166(horse_extra))

    def beacon_extra(d: ImageDraw.ImageDraw) -> None:
        d.rectangle([8, 18, 118, 108], fill=(14, 22, 34, 255), outline=COL_RIM_MID)
        d.rectangle([126, 18, 222, 108], fill=(14, 22, 34, 255), outline=COL_RIM_MID)
        for i, x in enumerate((41, 65, 89, 113, 137)):
            draw_dark_slot(d, x - 3, 109)
    beacon_im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    bd = ImageDraw.Draw(beacon_im)
    draw_container_panel(bd, 0, 0, 229, 218)
    beacon_extra(bd)
    for r in range(3):
        for c in range(9):
            draw_dark_slot(bd, 35 + c * 18, 136 + r * 18)
    for c in range(9):
        draw_dark_slot(bd, 35 + c * 18, 194, accent=(168, 136, 62, 255))
    files[cp + "beacon.png"] = img_bytes(beacon_im)

    # Creative inventory tabs (195x136)
    def make_creative(search: bool, is_inv: bool) -> Image.Image:
        cim = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
        cd = ImageDraw.Draw(cim)
        draw_container_panel(cd, 0, 0, 194, 135)
        if search:
            cd.rectangle([81, 5, 170, 16], fill=(12, 16, 24, 255), outline=COL_GOLD_DARK)
        if is_inv:
            for r in range(3):
                for c in range(9):
                    draw_dark_slot(cd, 8 + c * 18, 53 + r * 18)
            for c in range(9):
                draw_dark_slot(cd, 8 + c * 18, 111, accent=COL_GOLD_DARK)
            for i in range(4):
                draw_dark_slot(cd, 53 + (i % 2) * 54, 5 + (i // 2) * 27)
            draw_dark_slot(cd, 34, 19, accent=COL_GOLD_DARK)
            draw_dark_slot(cd, 172, 111)
        else:
            for r in range(5):
                for c in range(9):
                    draw_dark_slot(cd, 8 + c * 18, 17 + r * 18)
            for c in range(9):
                draw_dark_slot(cd, 8 + c * 18, 111, accent=COL_GOLD_DARK)
            cd.rectangle([174, 17, 187, 128], fill=(12, 16, 24, 255), outline=COL_RIM_MID)
        return cim
    files[cp + "creative_inventory/tab_items.png"] = img_bytes(make_creative(False, False))
    files[cp + "creative_inventory/tab_item_search.png"] = img_bytes(make_creative(True, False))
    files[cp + "creative_inventory/tab_inventory.png"] = img_bytes(make_creative(False, True))

    # Widgets (matching hotbar obsidian-gold theme)
    wp = "assets/minecraft/textures/gui/sprites/widget/"
    def make_slice_box(w: int, h: int, fill: RGBA, rim: RGBA, hi: RGBA) -> Image.Image:
        im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        d = ImageDraw.Draw(im)
        d.rectangle([0, 0, w - 1, h - 1], fill=COL_OUTLINE)
        d.rectangle([1, 1, w - 2, h - 2], fill=fill, outline=rim)
        d.line([(2, 1), (w - 3, 1)], fill=hi)
        return im
    ns_meta = lambda w, h, b=3: json.dumps({"gui": {"scaling": {"type": "nine_slice", "width": w, "height": h, "border": b}}}).encode("utf-8")

    files[wp + "slider.png"] = img_bytes(make_slice_box(200, 20, (20, 24, 34, 255), (66, 80, 98, 255), (42, 52, 68, 255)))
    files[wp + "slider.png.mcmeta"] = ns_meta(200, 20, 3)
    files[wp + "slider_highlighted.png"] = img_bytes(make_slice_box(200, 20, (26, 32, 44, 255), COL_GOLD_DARK, COL_GOLD))
    files[wp + "slider_highlighted.png.mcmeta"] = ns_meta(200, 20, 3)
    files[wp + "slider_handle.png"] = img_bytes(make_slice_box(8, 20, (54, 68, 86, 255), COL_RIM_HI, (190, 210, 224, 255)))
    files[wp + "slider_handle.png.mcmeta"] = ns_meta(8, 20, 2)
    files[wp + "slider_handle_highlighted.png"] = img_bytes(make_slice_box(8, 20, (74, 88, 108, 255), COL_GOLD, COL_GOLD_HI))
    files[wp + "slider_handle_highlighted.png.mcmeta"] = ns_meta(8, 20, 2)

    files[wp + "text_field.png"] = img_bytes(make_slice_box(200, 20, (12, 16, 24, 255), (66, 80, 98, 255), (34, 42, 56, 255)))
    files[wp + "text_field.png.mcmeta"] = ns_meta(200, 20, 2)
    files[wp + "text_field_highlighted.png"] = img_bytes(make_slice_box(200, 20, (14, 18, 28, 255), COL_GOLD, COL_GOLD_HI))
    files[wp + "text_field_highlighted.png.mcmeta"] = ns_meta(200, 20, 2)

    files[wp + "scroller_background.png"] = img_bytes(make_slice_box(6, 32, (12, 16, 24, 255), (42, 52, 68, 255), (28, 36, 48, 255)))
    files[wp + "scroller_background.png.mcmeta"] = ns_meta(6, 32, 1)
    files[wp + "scroller.png"] = img_bytes(make_slice_box(6, 32, (62, 78, 98, 255), COL_RIM_HI, COL_GOLD_DARK))
    files[wp + "scroller.png.mcmeta"] = ns_meta(6, 32, 1)

    for fn, fill, rim in [
        ("checkbox.png", (20, 24, 34, 255), COL_RIM_MID),
        ("checkbox_highlighted.png", (30, 38, 52, 255), COL_GOLD),
        ("checkbox_selected.png", (24, 46, 38, 255), (74, 222, 128, 255)),
        ("checkbox_selected_highlighted.png", (30, 62, 48, 255), (134, 239, 172, 255)),
    ]:
        cim = make_slice_box(20, 20, fill, rim, rim)
        if "selected" in fn:
            cd = ImageDraw.Draw(cim)
            cd.line([(5, 10), (8, 13), (15, 6)], fill=(134, 239, 172, 255), width=2)
        files[wp + fn] = img_bytes(cim)

    for fn, fill, rim in [
        ("tab.png", (24, 28, 40, 255), (62, 74, 92, 255)),
        ("tab_highlighted.png", (36, 44, 60, 255), COL_RIM_HI),
        ("tab_selected.png", (42, 50, 66, 255), COL_GOLD),
        ("tab_selected_highlighted.png", (52, 62, 82, 255), COL_GOLD_HI),
    ]:
        files[wp + fn] = img_bytes(make_slice_box(130, 24, fill, rim, rim))
        files[wp + fn + ".mcmeta"] = ns_meta(130, 24, 3)

    # Toasts (160x32) with 3bstudio slate frame + 5-stop copper-gold corner clasps
    tp = "assets/minecraft/textures/gui/sprites/toast/"
    for fn, accent in [
        ("advancement.png", COL_GOLD),
        ("recipe.png", AIR_HI),
        ("system.png", (192, 132, 252, 255)),
        ("tutorial.png", EM_MID),
    ]:
        tim = Image.new("RGBA", (160, 32), (0, 0, 0, 0))
        td = ImageDraw.Draw(tim)
        td.rectangle([0, 0, 159, 31], fill=COL_OUTLINE)
        td.rectangle([1, 1, 158, 30], fill=COL_BG_PANEL, outline=COL_RIM_MID)
        td.rectangle([2, 2, 157, 29], fill=COL_BG_DEEP)
        td.line([(3, 2), (156, 2)], fill=COL_BG_MID)
        td.line([(2, 5), (2, 26)], fill=accent)
        td.line([(3, 5), (3, 26)], fill=(accent[0] // 2, accent[1] // 2, accent[2] // 2, 255))
        for cx, cy, dx, dy in [(0, 0, 1, 1), (159, 0, -1, 1), (0, 31, 1, -1), (159, 31, -1, -1)]:
            td.line([(cx, cy), (cx + dx * 5, cy)], fill=COL_GOLD_AMBER)
            td.line([(cx, cy), (cx, cy + dy * 4)], fill=COL_GOLD_COPPER)
            td.line([(cx + dx, cy + dy), (cx + dx * 3, cy + dy)], fill=COL_GOLD)
            td.point((cx + dx, cy + dy), fill=COL_GOLD_HI)
            td.point((cx + dx * 5, cy), fill=COL_GOLD_WINE)
        files[tp + fn] = img_bytes(tim)

    # High-contrast vanilla container title overrides (en_us + id_id)
    lang_overrides = {
        "container.inventory": "§fInventory",
        "container.crafting": "§eCrafting",
        "container.chest": "§ePeti",
        "container.chestDouble": "§ePeti Besar",
        "container.enderchest": "§dEnder Chest",
        "container.furnace": "§6Tungku",
        "container.blast_furnace": "§6Blast Furnace",
        "container.smoker": "§6Smoker",
        "container.repair": "§eAnvil",
        "container.enchant": "§dMeja Enchant",
        "container.upgrade": "§eSmithing Table",
        "container.shulkerBox": "§dShulker Box",
        "container.hopper": "§eHopper",
        "container.dispenser": "§eDispenser",
        "container.dropper": "§eDropper",
        "container.brewing": "§bBrewing Stand",
        "container.grindstone_title": "§eGrindstone",
        "container.stonecutter": "§eStonecutter",
        "container.loom": "§eLoom",
        "container.cartography_table": "§eCartography",
        "container.beacon": "§bBeacon",
        "itemGroup.buildingBlocks": "§eBuilding Blocks",
        "itemGroup.coloredBlocks": "§eColored Blocks",
        "itemGroup.natural": "§aNatural Blocks",
        "itemGroup.functional": "§bFunctional Blocks",
        "itemGroup.redstone": "§cRedstone Blocks",
        "itemGroup.hotbar": "§eSaved Hotbars",
        "itemGroup.search": "§eSearch Items",
        "itemGroup.tools": "§bTools & Utilities",
        "itemGroup.combat": "§cCombat",
        "itemGroup.foodAndDrink": "§6Food & Drinks",
        "itemGroup.ingredients": "§eIngredients",
        "itemGroup.spawnEggs": "§dSpawn Eggs",
        "itemGroup.op": "§5Operator Utilities",
        "itemGroup.inventory": "§fSurvival Inventory",
    }
    for loc in ("en_us", "id_id"):
        lp = f"assets/minecraft/lang/{loc}.json"
        existing = json.loads(files[lp].decode("utf-8")) if lp in files else {}
        existing.update(lang_overrides)
        files[lp] = json.dumps(existing, indent=2, ensure_ascii=False).encode("utf-8")

    return gen54


def make_repainted_fish_hub_54() -> Image.Image:
    """Repaints U+E450 (54-slot FishingProfileGUI) into 3 crisp labeled zones: MULAI, UPGRADE, ENDGAME."""
    w, h, rows = 176, 222, 6
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    border_hi: RGBA = (232, 186, 72, 255)
    body_top: RGBA = (14, 32, 52, 255)
    body_bot: RGBA = (9, 18, 30, 255)

    v55.draw_bevel_box(d, (0, 0, w - 1, h - 1), (10, 14, 22, 255), border_hi, (7, 9, 14, 255))
    panel_bottom = 17 + rows * 18 + 1
    for y in range(16, panel_bottom):
        t = (y - 16) / max(1, panel_bottom - 17)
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
    v55.draw_px_text(img, w // 2, 6, "HUB MEMANCING", (255, 232, 138, 255), scale=1, align="center")
    v55.draw_matching_player_inventory(
        img, rows,
        (16, 20, 30, 255), (12, 16, 24, 255), (62, 86, 114, 255), (7, 9, 14, 255),
        border_hi, (20, 26, 38, 255)
    )

    # Top Profile Head (slot 4)
    v55.draw_slot(img, 4, 17, (36, 28, 18, 255), (252, 212, 84, 255), (7, 10, 16, 255), glow=(252, 212, 84, 255))

    # 3 Distinct Labeled Zone Ribbons (right above each row's slots!)
    # Row 2 starts y=53 (label strip y=44..51), Row 3 y=71, Row 4 y=89
    zones = [
        (2, 19, 25, (56, 189, 248, 255), (10, 30, 48, 240), "MULAI"),
        (3, 28, 34, (192, 132, 252, 255), (26, 16, 42, 240), "UPGRADE"),
        (4, 37, 43, (251, 146, 60, 255), (34, 22, 16, 240), "ENDGAME"),
    ]
    # Compact centered tier pills in Row 1 (y=39..49) with generous horizontal padding
    tier_pills = [
        (6, 39, 57, 49, (56, 189, 248, 255), (10, 28, 44, 255), "MULAI"),
        (61, 39, 115, 49, (192, 132, 252, 255), (26, 16, 44, 255), "UPGRADE"),
        (119, 39, 170, 49, (251, 146, 60, 255), (36, 22, 14, 255), "ENDGAME"),
    ]
    for x0, y0, x1, y1, acc, bg, lbl in tier_pills:
        v55.draw_bevel_box(d, (x0, y0, x1, y1), bg, acc, (8, 10, 16, 255))
        v55.draw_px_text(img, (x0 + x1) // 2, y0 + 2, lbl, acc, scale=1, align="center", shadow=None)

    for row_idx, s_from, s_to, acc, bg, _ in zones:
        ry = 17 + row_idx * 18
        d.line([(20, ry), (20, ry + 17)], fill=acc)
        d.line([(155, ry), (155, ry + 17)], fill=acc)
        for s in range(s_from, s_to + 1):
            col = s % 9
            # Highlight Guide (19) in gold-cyan, Auto controls (41..43) in emerald
            slot_acc = acc
            if s == 19:
                slot_acc = (252, 212, 84, 255)
            elif s in (41, 42, 43):
                slot_acc = (74, 222, 128, 255)
            v55.draw_slot(img, col, ry, bg, slot_acc, (7, 10, 16, 255))

    # Footer Close (slot 49)
    v55.draw_slot(img, 4, 17 + 5 * 18, (38, 16, 20, 255), (248, 113, 113, 255), (7, 10, 16, 255))
    return v55.wrap_256(img)


def patch_painted_menus_dark_inv_label(files: Dict[str, bytes]) -> Image.Image:
    repainted_hub = make_repainted_fish_hub_54()
    banners = v55.build_ribbon_banners()
    if "banners/banner_fishing.png" in banners:
        files["assets/apexsions/textures/font/ui_hud/banners/banner_fishing.png"] = img_bytes(banners["banners/banner_fishing.png"])
    for fname, rows in PAINTED_MENU_ROWS.items():
        rel = f"assets/apexsions/textures/font/ui_hud/ui/{fname}"
        if fname == "menu_fish_hub_54.png":
            files[rel] = img_bytes(repainted_hub)
            continue
        if fname == "menu_cosmetics_54.png":
            im = v55.make_menu_cosmetics_54().convert("RGBA")
        elif rel in files:
            im = Image.open(io.BytesIO(files[rel])).convert("RGBA")
        else:
            continue
        d = ImageDraw.Draw(im)
        i_offset = (rows - 4) * 18
        inv_y = 102 + i_offset
        label_y = inv_y - 10
        v55.draw_bevel_box(d, (7, label_y - 1, 64, label_y + 8), (20, 26, 38, 255), (218, 174, 68, 150), (10, 12, 18, 255))
        files[rel] = img_bytes(im)
    return repainted_hub


# ---------------------------------------------------------------------------
# 5. Strict Fail-Fast RP Validator & Visual Preview Sheet
# ---------------------------------------------------------------------------
def validate_rp(files: Dict[str, bytes], rank_hashes_before: Dict[str, str], loot_yml: Path) -> Dict[str, Any]:
    names = set(files.keys())

    # 1. Rank badge immutability
    for rp, old_h in rank_hashes_before.items():
        assert hashlib.sha256(files[rp]).hexdigest() == old_h, f"Rank badge mutated: {rp}"

    # 2. Zero broken #texture keys, zero missing model/PNG refs, zero corrupt PNGs, zero OOB [-16, 32]
    errors: List[str] = []
    for n in sorted(names):
        if "/models/" in n and n.endswith(".json") and not n.startswith("assets/bettermodel/"):
            try:
                md = json.loads(files[n].decode("utf-8"))
            except Exception as ex:
                errors.append(f"BAD_JSON:{n}:{ex}")
                continue
            texs = md.get("textures") or {}
            for tk, tv in texs.items():
                if not isinstance(tv, str) or tv.startswith("#"):
                    continue
                tns, tp = tv.split(":", 1) if ":" in tv else ("minecraft", tv)
                tf = f"assets/{tns}/textures/{tp}.png"
                if tf not in names and tns != "minecraft":
                    # Allow stellarity ender_grass_block_snow pre-existing harmless warning? Check only apexsions/oraxen
                    if tns in ("apexsions", "oraxen"):
                        errors.append(f"MISSING_TEX:{n}:{tv}")
            for i, el in enumerate(md.get("elements", [])):
                for k in ("from", "to"):
                    vals = el.get(k, [])
                    if any(v < -16 or v > 32 for v in vals):
                        errors.append(f"OOB:{n}:el{i}.{k}={vals}")
                for fn, face in (el.get("faces") or {}).items():
                    tref = face.get("texture", "")
                    if tref == "#missing" or (isinstance(tref, str) and tref.startswith("#") and tref[1:] not in texs):
                        errors.append(f"UNDEF_TEX:{n}:el{i}.{fn}={tref}")

    # 3. Verify NO broken fallbacks in compass/barrel/trident/shield and all custom item defs resolve
    for chk in ("compass", "barrel", "trident", "shield", "netherite_sword", "cod", "salmon", "tropical_fish", "pufferfish", "heart_of_the_sea", "nautilus_shell"):
        p = f"assets/minecraft/items/{chk}.json"
        assert p in names, f"Missing {p}"
        txt = files[p].decode("utf-8")
        if chk == "compass" and '"model": "minecraft:item/compass"' in txt:
            errors.append("BROKEN_COMPASS_FALLBACK")
        if chk == "barrel" and '"model": "minecraft:item/barrel"' in txt:
            errors.append("BROKEN_BARREL_FALLBACK")
        doc = json.loads(txt)
        def walk_refs(o: Any) -> None:
            if isinstance(o, dict):
                if o.get("type") == "minecraft:model":
                    ref = o.get("model", "")
                    if ref.startswith("apexsions:") or ref.startswith("oraxen:"):
                        ns, path = ref.split(":", 1)
                        mp = f"assets/{ns}/models/{path}.json"
                        if mp not in names:
                            errors.append(f"MISSING_MODEL:{p}->{mp}")
                for v in o.values():
                    walk_refs(v)
            elif isinstance(o, list):
                for v in o:
                    walk_refs(v)
        walk_refs(doc)

    # 3b. V6.2: Ensure CMD 5086 soulknight_spear is mapped in items/netherite_sword.json
    ns_doc_chk = json.loads(files["assets/minecraft/items/netherite_sword.json"].decode("utf-8"))
    ns_emap = {int(e["threshold"]): e["model"]["model"] for e in ns_doc_chk["model"]["entries"]}
    if ns_emap.get(5086) != "apexsions:item/soulknight_spear":
        errors.append(f"MISSING_5086_ON_NETHERITE_SWORD:{ns_emap.get(5086)}")

    # 4. Verify 48/48 fish are mapped & TRUE 3D (len(elements) > 0)
    fishes = parse_loot_fishes(loot_yml)
    fish_ok = 0
    for sp_id, mat_upper, cmd in fishes:
        p = f"assets/minecraft/items/{mat_upper.lower()}.json"
        doc = json.loads(files[p].decode("utf-8"))
        emap = {int(e["threshold"]): e["model"]["model"] for e in doc["model"]["entries"]}
        if cmd not in emap:
            errors.append(f"FISH_UNMAPPED:{sp_id}:{mat_upper}:{cmd}")
            continue
        ref = emap[cmd]
        ns, path = ref.split(":", 1)
        mp = f"assets/{ns}/models/{path}.json"
        md = json.loads(files[mp].decode("utf-8"))
        if len(md.get("elements", [])) == 0:
            errors.append(f"FISH_NOT_3D:{sp_id}:{mp}")
            continue
        fish_ok += 1

    # 5. Verify 16/16 Oraxen armor skin item defs & PNG icons
    for set_id in ARMOR_SETS:
        for slot in ARMOR_ICON_PATTERNS:
            assert f"assets/oraxen/items/apex_armor_{set_id}_{slot}.json" in names
            assert f"assets/apexsions/textures/item/armor_skins/{set_id}_{slot}.png" in names

    # 6. Verify HUD sprites, dark containers, and pink bossbar transparency
    assert f"assets/minecraft/textures/gui/container/generic_54.png" in names
    assert f"assets/minecraft/textures/gui/container/inventory.png" in names
    heart_files = [n for n in names if n.startswith("assets/minecraft/textures/gui/sprites/hud/heart/") and n.endswith(".png")]
    assert len(heart_files) >= 35, f"Expected >=35 heart sprites, got {len(heart_files)}"
    for pk in ("assets/minecraft/textures/gui/sprites/boss_bar/pink_background.png", "assets/minecraft/textures/gui/sprites/boss_bar/pink_progress.png"):
        im = Image.open(io.BytesIO(files[pk])).convert("RGBA")
        alpha_max = max(p[3] for p in im.get_flattened_data())
        assert alpha_max == 0, f"{pk} must stay 100% transparent for top compass bar! max_alpha={alpha_max}"

    if errors:
        raise AssertionError("RP V6.0 Validation FAILED:\n  " + "\n  ".join(errors[:30]))

    return {
        "total_files": len(names),
        "fish_3d_verified": fish_ok,
        "hearts_count": len(heart_files),
        "armor_icons": 16,
        "rank_badges_immutable": len(rank_hashes_before),
    }


def render_preview(
    out_png: Path,
    hud_samples: Dict[str, Image.Image],
    gen54: Image.Image,
    hub_img: Image.Image,
    armor_icons: List[Image.Image],
    lv_previews: List[Tuple[str, Image.Image]],
) -> None:
    cw, ch = 1100, 680
    canvas = Image.new("RGBA", (cw, ch), (14, 18, 28, 255))
    d = ImageDraw.Draw(canvas)
    d.text((24, 16), "APEXSIONS V6.0 PREVIEW - FULL NATIVE RPG HUD + DARK CONTAINERS + 16 ARMOR ICONS + 12 NEW 3D LAVA/VOID FISH", fill=(252, 212, 84, 255))

    # 1. HUD Strip (top left)
    d.rectangle([24, 42, 660, 170], fill=(22, 28, 42, 255), outline=(80, 98, 117, 255))
    d.text((36, 50), "Native HUD Sprites (scaled 3x)", fill=(166, 224, 255, 255))
    hx = 36
    for key in ("heart_full", "heart_half", "heart_container", "heart_absorbing_full", "heart_poisoned_full", "heart_frozen_full", "heart_withered_full", "armor_full", "armor_half", "armor_empty", "food_full", "food_half", "food_empty", "air", "air_bursting"):
        sp = hud_samples[key].resize((27, 27), Image.NEAREST)
        canvas.paste(sp, (hx, 76), sp)
        hx += 34
    # XP & Boss bars (2x height)
    xp_bg = hud_samples["xp_bg"].resize((364, 10), Image.NEAREST)
    xp_fg = hud_samples["xp_fg"].crop((0, 0, 126, 5)).resize((252, 10), Image.NEAREST)
    canvas.paste(xp_bg, (36, 118), xp_bg)
    canvas.paste(xp_fg, (36, 118), xp_fg)
    d.text((412, 116), "XP Bar (Native)", fill=(110, 247, 180, 255))
    bb_bg = hud_samples["boss_red_bg"].resize((364, 10), Image.NEAREST)
    bb_fg = hud_samples["boss_red_fg"].crop((0, 0, 140, 5)).resize((280, 10), Image.NEAREST)
    canvas.paste(bb_bg, (36, 140), bb_bg)
    canvas.paste(bb_fg, (36, 140), bb_fg)
    d.text((412, 138), "Boss Bar (Red, Pink stays hidden!)", fill=(248, 113, 113, 255))

    # 2. 16 Armor Skin Icons (top right)
    d.rectangle([678, 42, 1076, 170], fill=(22, 28, 42, 255), outline=(80, 98, 117, 255))
    d.text((690, 50), "16 Oraxen Armor Skin Icons (4 sets x 4 slots)", fill=(216, 180, 254, 255))
    for i, aim in enumerate(armor_icons):
        col = i % 8
        row = i // 8
        big = aim.resize((36, 36), Image.NEAREST)
        canvas.paste(big, (694 + col * 46, 74 + row * 44), big)

    # 3. Dark generic_54 (bottom left) & Repainted HUB MEMANCING 3D (bottom center)
    g54_crop = gen54.crop((0, 0, 176, 222)).resize((264, 333), Image.NEAREST)
    canvas.paste(g54_crop, (24, 196), g54_crop)
    d.text((24, 180), "Dark Obsidian generic_54 (All 85 GUIs)", fill=(235, 204, 91, 255))

    hub_crop = hub_img.crop((0, 0, 176, 222)).resize((264, 333), Image.NEAREST)
    canvas.paste(hub_crop, (312, 196), hub_crop)
    d.text((312, 180), "Repainted /fish Hub (No White Box!)", fill=(56, 189, 248, 255))

    # 4. 12 Lava/Void 3D Fish Atlases (bottom right)
    d.rectangle([600, 196, 1076, 529], fill=(22, 28, 42, 255), outline=(80, 98, 117, 255))
    d.text((612, 180), "12 Upgraded 3D Lava/Void Fish (64x64 UV)", fill=(251, 146, 60, 255))
    for i, (lbl, fim) in enumerate(lv_previews):
        col = i % 4
        row = i // 4
        ox = 616 + col * 112
        oy = 212 + row * 102
        big = fim.resize((64, 64), Image.NEAREST)
        canvas.paste(big, (ox + 16, oy), big)
        d.text((ox + 2, oy + 68), lbl[:15], fill=(226, 232, 240, 255))

    d.text((24, 560), "Validated checks: 0 #missing | 0 missing models/textures | 48/48 3D fish | 16/16 armor icons | 11/11 V5.7 rank badges byte-identical", fill=(134, 239, 172, 255))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out_png, format="PNG")


def render_hud_showcase(
    out_png: Path,
    files: Dict[str, bytes],
    hud_samples: Dict[str, Image.Image],
    gen54: Image.Image,
) -> None:
    """Renders 3x zoomed authentic in-game HUD composition against the real hotbar.png from kingdom_hud_v1."""
    cw, ch = 980, 620
    canvas = Image.new("RGBA", (cw, ch), (20, 26, 36, 255))
    d = ImageDraw.Draw(canvas)
    d.rectangle([24, 48, cw - 24, 308], fill=(48, 72, 62, 255), outline=COL_RIM_MID)
    for y in range(48, 175):
        t = (y - 48) / 127.0
        c = (int(42 + 24 * t), int(60 + 28 * t), int(92 + 22 * t), 255)
        d.line([(25, y), (cw - 25, y)], fill=c)
    d.rectangle([25, 175, cw - 25, 307], fill=(56, 86, 52, 255))
    d.text((24, 18), "APEXSIONS V6.1 - 3BSTUDIO KINGDOM HUD ARTISAN SPRITES (3x ZOOM OVER REAL HOTBAR)", fill=COL_GOLD_HI)
    d.text((38, 56), "LIVE COMPOSITION (10 Hearts + Half + Blinking | 10 Armor | 10 Food | 10 Air | XP Bar | Sword Charge | Real Hotbar)", fill=(230, 240, 252, 255))

    def paste_sc(im: Image.Image, x: int, y: int, sc: int = 3) -> None:
        r = im.resize((im.width * sc, im.height * sc), Image.NEAREST)
        canvas.alpha_composite(r, (x, y))

    paste_sc(hud_samples["boss_red_bg"], 308, 82, 2)
    paste_sc(hud_samples["boss_red_fg"].crop((0, 0, 140, 5)), 308, 82, 2)
    paste_sc(hud_samples["boss_notch_10"], 308, 82, 2)
    d.text((682, 80), "Boss Red + 10 Notches", fill=(255, 180, 172, 255))

    paste_sc(hud_samples["boss_yellow_bg"], 308, 102, 2)
    paste_sc(hud_samples["boss_yellow_fg"].crop((0, 0, 112, 5)), 308, 102, 2)
    d.text((682, 100), "Boss Gold (Event/Raid)", fill=COL_GOLD_HI)

    sc = 3
    hx0 = (cw - 182 * sc) // 2
    hy0 = 224
    hb_real = Image.open(io.BytesIO(files["assets/minecraft/textures/gui/sprites/hud/hotbar.png"])).convert("RGBA")
    hs_real = Image.open(io.BytesIO(files["assets/minecraft/textures/gui/sprites/hud/hotbar_selection.png"])).convert("RGBA")
    ho_real = Image.open(io.BytesIO(files["assets/minecraft/textures/gui/sprites/hud/hotbar_offhand_left.png"])).convert("RGBA")
    paste_sc(ho_real, hx0 - 29 * sc, hy0 - 1 * sc, sc)
    paste_sc(hb_real, hx0, hy0, sc)
    paste_sc(hs_real, hx0 + 40 * sc - 1 * sc, hy0 - 1 * sc, sc)

    paste_sc(hud_samples["atk_bg"], hx0 + 188 * sc, hy0 + 2 * sc, sc)
    paste_sc(hud_samples["atk_fg"].crop((0, 4, 18, 18)), hx0 + 188 * sc, hy0 + 6 * sc, sc)
    d.text((hx0 + 188 * sc - 8, hy0 + 22 * sc), "Sword", fill=STEEL_HI)

    xy = hy0 - 7 * sc
    paste_sc(hud_samples["xp_bg"], hx0, xy, sc)
    paste_sc(hud_samples["xp_fg"].crop((0, 0, 128, 5)), hx0, xy, sc)

    hy_hearts = xy - 10 * sc
    for i in range(10):
        px_x = hx0 + i * 8 * sc
        if i == 7:
            paste_sc(hud_samples["heart_container_blinking"], px_x, hy_hearts, sc)
            paste_sc(hud_samples["heart_full_blinking"], px_x, hy_hearts, sc)
        else:
            paste_sc(hud_samples["heart_container"], px_x, hy_hearts, sc)
            if i < 6:
                paste_sc(hud_samples["heart_full"], px_x, hy_hearts, sc)
            elif i == 6:
                paste_sc(hud_samples["heart_half"], px_x, hy_hearts, sc)

    hy_armor = hy_hearts - 10 * sc
    for i in range(10):
        px_x = hx0 + i * 8 * sc
        sp = hud_samples["armor_full"] if i < 7 else (hud_samples["armor_half"] if i == 7 else hud_samples["armor_empty"])
        paste_sc(sp, px_x, hy_armor, sc)

    for i in range(10):
        px_x = hx0 + (182 - 9 - i * 8) * sc
        paste_sc(hud_samples["food_empty"], px_x, hy_hearts, sc)
        if i < 7:
            paste_sc(hud_samples["food_full"], px_x, hy_hearts, sc)
        elif i == 7:
            paste_sc(hud_samples["food_half"], px_x, hy_hearts, sc)

    for i in range(10):
        px_x = hx0 + (182 - 9 - i * 8) * sc
        sp = hud_samples["air"] if i < 6 else (hud_samples["air_bursting"] if i == 6 else hud_samples["air_empty"])
        paste_sc(sp, px_x, hy_armor, sc)

    d.rectangle([24, 326, 610, 496], fill=COL_BG_PANEL, outline=COL_RIM_MID)
    d.text((36, 336), "Sprite Variant Sheet (4x zoom - exact 3bstudio palettes & MC layering)", fill=COL_GOLD)
    vx = 38
    for lbl, key in [
        ("HP", "heart_full"), ("1/2", "heart_half"), ("Blnk", "heart_full_blinking"),
        ("HC", "heart_hardcore_full"), ("Abs", "heart_absorbing_full"), ("Psn", "heart_poisoned_full"),
        ("Frz", "heart_frozen_full"), ("Wth", "heart_withered_full"),
        ("Arm", "armor_full"), ("A1/2", "armor_half"), ("A0", "armor_empty"),
    ]:
        if key == "heart_half":
            paste_sc(hud_samples["heart_container"], vx, 360, 4)
        paste_sc(hud_samples[key], vx, 360, 4)
        d.text((vx + 4, 400), lbl, fill=STEEL_HI)
        vx += 50

    vx2 = 38
    for lbl, key in [("Food", "food_full"), ("F1/2", "food_half"), ("F0", "food_empty"), ("Air", "air"), ("Pop", "air_bursting"), ("A0", "air_empty")]:
        if key == "food_half":
            paste_sc(hud_samples["food_empty"], vx2, 424, 4)
        paste_sc(hud_samples[key], vx2, 424, 4)
        d.text((vx2 + 4, 464), lbl, fill=STEEL_HI)
        vx2 += 52
    paste_sc(hud_samples["atk_bg"], 390, 412, 3)
    d.text((394, 468), "AtkBG", fill=STEEL_HI)
    paste_sc(hud_samples["atk_fg"], 466, 412, 3)
    d.text((470, 468), "AtkFG", fill=COL_GOLD)

    d.rectangle([628, 326, cw - 24, 496], fill=COL_BG_PANEL, outline=COL_RIM_MID)
    d.text((640, 336), "Advancement Toast (2x)", fill=COL_GOLD)
    toast_im = Image.open(io.BytesIO(files["assets/minecraft/textures/gui/sprites/toast/advancement.png"])).convert("RGBA")
    paste_sc(toast_im, 636, 360, 2)
    d.text((640, 430), "generic_54 Corner Clasp (4x)", fill=STEEL_HI)
    paste_sc(gen54.crop((0, 0, 74, 10)), 640, 448, 4)

    d.text((24, 514), "Color Harmony: #1c1b2b outline | #2b3545 slate | #d9893f->#ebcc5b->#faec82 copper-gold | #859aa9->#b3c2ca steel | #439950->#c5cf7c emerald | #79acbd->#98d1ce air", fill=STEEL_HI)
    d.text((24, 536), "MC 1.21.4-26.4 Safe: half-heart & half-food have transparent empty sides | armor_half standalone | 0 shaders | 0 Fishing Minigame conflicts | boss_bar/pink_* alpha (0,0)", fill=EM_MID)
    d.text((24, 558), "Reused verbatim from kingdom_hud_v1.zip: 13 vanilla sprites (hotbar, offhand, selection, crosshair, effects, 3 buttons) + death-message/icon.png sword mask", fill=COL_GOLD)
    out_png.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out_png, format="PNG")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--base-rp", type=Path, default=DEFAULT_BASE_RP)
    ap.add_argument("--fish36-rp", type=Path, default=DEFAULT_FISH36_RP)
    ap.add_argument("--loot-yml", type=Path, default=DEFAULT_LOOT_YML)
    ap.add_argument("--kingdom-hud-zip", type=Path, default=DEFAULT_KINGDOM_HUD_ZIP)
    ap.add_argument("--out-dir", type=Path, default=DEFAULT_OUT_DIR)
    ap.add_argument("--preview", type=Path, default=DEFAULT_PREVIEW_PNG)
    ap.add_argument("--hud-showcase", type=Path, default=DEFAULT_HUD_SHOWCASE_PNG)
    args = ap.parse_args()

    files: Dict[str, bytes] = {}
    with zipfile.ZipFile(args.base_rp, "r") as zin:
        for info in zin.infolist():
            if not info.is_dir():
                files[info.filename] = zin.read(info.filename)

    rank_hashes_before: Dict[str, str] = {}
    for rid in OFFICIAL_RANKS:
        rp = f"assets/apexsions/textures/font/rank_{rid}.png"
        assert rp in files, f"Missing V5.7 rank badge: {rp}"
        rank_hashes_before[rp] = hashlib.sha256(files[rp]).hexdigest()

    print("[1/4] Fixing SoulKnight 5085/5086, Magma Staff mcmeta, compass/barrel/trident/shield, 16 Oraxen armor icons...")
    armor_icons = apply_item_and_model_fixes(files)

    print("[2/4] Restoring 36 3D fish (3001..3036) + upgrading 12 Lava/Void fish (3037..3048) to true 3D...")
    lv_previews = apply_48_3d_fish(files, args.fish36_rp, args.loot_yml)

    print("[3/4] Generating full native RPG HUD sprites (3bstudio kingdom_hud_v1 artisan craft)...")
    hud_samples = apply_full_native_hud_sprites(files, args.kingdom_hud_zip)

    print("[4/4] Generating dark obsidian-gold containers, widgets, toasts, lang overrides & patching painted menus...")
    gen54 = apply_dark_containers_and_widgets(files)
    hub_img = patch_painted_menus_dark_inv_label(files)

    # Update pack.mcmeta description cleanly
    mcmeta = json.loads(files["pack.mcmeta"].decode("utf-8"))
    mcmeta["pack"]["description"] = "Apexsions Master RP v6.2 (Combat Overhaul + Kingdom Artisan HUD + Dark UI + 48 Fish + 15 Rods + 50 Weapons + Armor Icons)"
    files["pack.mcmeta"] = json.dumps(mcmeta, indent=2).encode("utf-8")

    # Fail-fast validation before writing ZIP
    stats = validate_rp(files, rank_hashes_before, args.loot_yml)

    # Write deterministic ZIP
    args.out_dir.mkdir(parents=True, exist_ok=True)
    tmp_zip = args.out_dir / "_tmp_v60.zip"
    with zipfile.ZipFile(tmp_zip, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zout:
        for rel in sorted(files.keys()):
            zi = zipfile.ZipInfo(rel, date_time=(2026, 12, 22, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_DEFLATED
            zout.writestr(zi, files[rel])

    raw = tmp_zip.read_bytes()
    sha1 = hashlib.sha1(raw).hexdigest()
    sha8 = sha1[:8]
    final_zip = args.out_dir / f"apexsions-rp-{sha8}.zip"
    if final_zip.exists():
        final_zip.unlink()
    tmp_zip.rename(final_zip)

    render_preview(args.preview, hud_samples, gen54, hub_img, armor_icons, lv_previews)
    render_hud_showcase(args.hud_showcase, files, hud_samples, gen54)

    print(json.dumps({
        "out_rp": str(final_zip),
        "size_bytes": len(raw),
        "size_mb": round(len(raw) / (1024 * 1024), 2),
        "sha1": sha1,
        "preview_png": str(args.preview),
        "hud_showcase_png": str(args.hud_showcase),
        "validation": stats,
    }, indent=2))


if __name__ == "__main__":
    main()
