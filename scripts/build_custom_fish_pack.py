#!/usr/bin/env python3
"""Generate 18 unique 16x16 2D pixel-art custom fish sprites and patch Apexsions-RP.zip.

Each fish species gets its own silhouette, custom palette, Java 1.21.4+/26.3
range_dispatch item model, legacy CustomModelData override, and crisp PNG texture
while preserving all non-fish assets in the base Apexsions-RP.zip.
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import zipfile
from pathlib import Path
from typing import Dict, List, Tuple

from PIL import Image, ImageDraw

RGBA = Tuple[int, int, int, int]


def hex_rgba(h: str) -> RGBA:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


# 18 Brand-New & Custom Non-Vanilla 16x16 2D Pixel-Art Fish Sprites
# (vanilla_material, custom_model_data, texture_id, palette_dict, 16x16 grid)
FISH_DEFS: List[Tuple[str, int, str, Dict[str, str], List[str]]] = [
    # === COMMON ===
    ("cod", 3009, "fish_river_gudgeon", {
        "O": "#1e293b", "H": "#d9f99d", "B": "#84a98c", "S": "#52796f",
        "L": "#f1f5f9", "F": "#64748b", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        "................",
        "................",
        "........OOO.....",
        ".......OFFO.....",
        "...O..OHHBBBO...",
        "..OFOOBBHHHBBBO.",
        ".OFOOHBLLLLBBWEO",
        ".OFOOBBLLLLBBBBO",
        "..OFOOSSLLLSSSO.",
        "...O..OSSSSSO...",
        "........OFFO....",
        "........OOO.....",
        "................",
        "................",
        "................",
    ]),
    ("cod", 3010, "fish_pond_carp", {
        "O": "#3b1d0a", "H": "#fbbf24", "B": "#d97706", "S": "#92400e",
        "L": "#fef3c7", "F": "#f97316", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        "................",
        ".......OOOO.....",
        "......OFFFFO....",
        ".OO..OHHHHHBO...",
        "OFFOOHBBHBHBBO..",
        "OFFFOBHLHLLHBBEO",
        ".OFFOBHLLLLLLBWO",
        ".OFFOBBLLLLLLBO.",
        "OFFOOSBSSSSSSO..",
        ".OO..OSSSSFFO...",
        ".......OOOOFO...",
        "..........OO....",
        "................",
        "................",
        "................",
    ]),
    ("cod", 3011, "fish_swamp_catfish", {
        "O": "#0f172a", "H": "#65a30d", "B": "#3f6212", "S": "#1a2e05",
        "A": "#a3e635", "F": "#4d7c0f", "E": "#fde047", "K": "#cbd5e1",
    }, [
        "................",
        "................",
        "................",
        ".......OOO......",
        "..OO..OFFFO.....",
        ".OFFOOHBBBBBBO..",
        ".OFFFOBBABBBEBO.",
        "OFFFFOBBBBBBBBBO",
        ".OFFFOBBSSSSBBKO",
        ".OFFOOSBSSSSO.KO",
        "..OO..OSSSSO..K.",
        "........OFFO..K.",
        "........OOO.....",
        "................",
        "................",
        "................",
    ]),
    ("cod", 3012, "fish_moonlight_anchovy", {
        "O": "#1e3a8a", "H": "#e0f2fe", "B": "#7dd3fc", "S": "#0284c7",
        "L": "#f8fafc", "F": "#38bdf8", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        "................",
        "................",
        "................",
        ".OO....OOO......",
        "OFO...OHHHO.....",
        ".OFO.OBHHHBBBO..",
        "..OFOBHLLLLLBBEO",
        "..OFOBBLLLLLLBWO",
        ".OFO.OSSSSSSSO..",
        "OFO...OFFFO.....",
        ".OO....OOO......",
        "................",
        "................",
        "................",
        "................",
    ]),

    # === UNCOMMON ===
    ("tropical_fish", 3006, "fish_coral_mandarin", {
        "O": "#1e1b4b", "H": "#22d3ee", "B": "#0284c7", "S": "#1d4ed8",
        "A": "#f97316", "G": "#facc15", "F": "#fb923c", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        "......OOOO......",
        ".....OFGGFO.....",
        "..OO.OAABAAO....",
        ".OFOOHABBBAAO...",
        "OAFBOHBAAABBBEO.",
        "OAFBOHBAABBBAWO.",
        ".OAFOOHABFFAAO..",
        "..OO.OSABFFSO...",
        "......OFFGFFO...",
        ".......OOOOO....",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]),
    ("pufferfish", 3013, "fish_spined_porcupine", {
        "O": "#132a13", "H": "#5eead4", "B": "#14b8a6", "S": "#0f766e",
        "L": "#fef08a", "P": "#fcd34d", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        ".....P..P..P....",
        "....POOOOOOP....",
        "..POOHBBBBBHOP..",
        ".POOHBBLLBBBHOP.",
        "POOHBBLLLLLBWEOP",
        ".OOHBBLPLLLBWWOP",
        "POOBBBLLLLLBBBO.",
        ".POOSBBBBBBBSSOP",
        "..POOOSSSSSSOOP.",
        "....POOOOOOOP...",
        ".....P..P..P....",
        "................",
        "................",
        "................",
        "................",
    ]),
    ("salmon", 3014, "fish_crimson_snapper", {
        "O": "#450a0a", "H": "#fb7185", "B": "#dc2626", "S": "#991b1b",
        "L": "#fecdd3", "G": "#fbbf24", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        "......O.O.O.....",
        ".....OGGGGGGO...",
        "..OOOHBBBBBBBO..",
        ".OBBOHBBBGBBBEO.",
        "OBBBOBBBGGBBBWO.",
        ".OBBOBLLBBBBBBO.",
        ".OBBOBLLLLBGBO..",
        "..OOOSLLLLSSO...",
        ".....OSSGGSSO...",
        "......OGGGO.....",
        ".......OOO......",
        "................",
        "................",
        "................",
        "................",
    ]),
    ("salmon", 3015, "fish_lake_bass", {
        "O": "#14281d", "H": "#a3e635", "B": "#4d7c0f", "D": "#365314",
        "L": "#ecfccb", "F": "#65a30d", "S": "#1a2e05", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        "................",
        ".....OOOOOO.....",
        "....OFFFFFFO....",
        ".OOOHBDBDBDBBO..",
        "OFFOBDBDBDBBBEO.",
        "OFFOBHBBBBBBBWO.",
        ".OFFOBLLLLLLBBO.",
        ".OFFOSLLLLLSSO..",
        "..OO.OSSFFSSO...",
        "......OFFFO.....",
        ".......OOO......",
        "................",
        "................",
        "................",
        "................",
    ]),

    # === RARE ===
    ("cod", 3002, "fish_bluefin_tuna", {
        "O": "#082f49", "H": "#38bdf8", "B": "#1d4ed8", "S": "#1e3a8a",
        "L": "#e2e8f0", "Y": "#facc15", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        ".......OYO......",
        "......OYYO......",
        ".OO..OHHHBBO....",
        "OBBOOHHBBBBBBBO.",
        ".OBBOHBBBBBBBWEO",
        "..OBOBLLLLLLLLBO",
        "..OBOSLLLLLLLLBO",
        ".OBBOOSSLLLLSSO.",
        ".OO...OYOYOSSO..",
        ".......O.O......",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]),
    ("salmon", 3003, "fish_golden_stingray", {
        "O": "#451a03", "H": "#fef08a", "B": "#f59e0b", "S": "#b45309",
        "A": "#78350f", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        ".........OOOO...",
        ".......OOHHHBO..",
        ".....OOHBBABBO..",
        "....OHBBABBWEO..",
        "...OHBBBBBBWBO..",
        "..OHBBBBABBBBO..",
        "...OSBBBBBBBO...",
        "....OOSBBBSSO...",
        "...OAO.OSSO.....",
        "..OAO...........",
        ".OAO............",
        "OAO.............",
        "OO..............",
        "................",
        "................",
    ]),
    ("tropical_fish", 3005, "fish_abyssal_lantern", {
        "O": "#090d16", "H": "#3b82f6", "B": "#1e3a8a", "S": "#172554",
        "C": "#22d3ee", "G": "#ecfeff", "T": "#f8fafc", "F": "#2563eb", "E": "#38bdf8",
    }, [
        "............OOO.",
        "...........OHHCO",
        "..........OH.CGO",
        ".........OH..CCO",
        ".....OOOOHO.....",
        "...OOHBBBBO.....",
        "..OOHBBBBBEO....",
        ".OFOBBBBBBBTO...",
        ".OFOBSSSSSTTO...",
        "..OFOSSSSSTTOO..",
        "...O.OSSSSSO....",
        "......OOOOO.....",
        "................",
        "................",
        "................",
        "................",
    ]),

    # === EPIC ===
    ("salmon", 3004, "fish_swordfish", {
        "O": "#1e1b4b", "H": "#60a5fa", "B": "#2563eb", "S": "#1e3a8a",
        "L": "#f1f5f9", "A": "#e2e8f0", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        "................",
        ".......OOO......",
        "......OHHHO.....",
        ".OO...OHBBO.....",
        "OBBO.OHBBBBO....",
        ".OBOOBBBBBBBEOOO",
        "..OOBLLLLLLBWAAA",
        ".OBOSSLLLSSOOOO.",
        "OBBO..OSSO......",
        ".OO....OO.......",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]),
    ("cod", 3001, "fish_ancient_arapaima", {
        "O": "#1a2e05", "H": "#a3e635", "B": "#4d7c0f", "S": "#365314",
        "R": "#ef4444", "G": "#fbbf24", "E": "#090d16", "W": "#ffffff",
    }, [
        "................",
        "................",
        "......OOOOOO....",
        ".OO..OHHBBBBO...",
        "ORROOHBBBBBGBBO.",
        "ORRROBRBRBBBBBEO",
        "ORRRORRBRBBBBWBO",
        ".ORROORRRGGGGSO.",
        "..OO.OSSSSSSO...",
        ".......OOOO.....",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]),
    ("tropical_fish", 3016, "fish_crystal_dragonet", {
        "O": "#2e1065", "H": "#f0abfc", "B": "#a855f7", "C": "#67e8f9",
        "F": "#38bdf8", "W": "#ffffff", "S": "#6b21a8", "E": "#090d16",
    }, [
        "......O...O.....",
        ".....OCO.OCO....",
        "....OCHHCHCHO...",
        ".OO.OHBBBBBBBO..",
        "OCFOOHBCBCBBBEO.",
        ".OCFOBBCCCCBBWO.",
        "OCFOOSBBBBBBBO..",
        ".OO..OSSSSCSO...",
        "......OCOCOCO...",
        ".......O...O....",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]),

    # === LEGENDARY ===
    ("cod", 3017, "fish_megalodon_pup", {
        "O": "#0f172a", "H": "#94a3b8", "B": "#475569", "S": "#334155",
        "L": "#f8fafc", "G": "#1e293b", "E": "#ef4444", "T": "#ffffff",
    }, [
        ".......OO.......",
        "......OHBO......",
        ".....OHBBBO.....",
        ".OO..OBBBBBO....",
        "OBBOOHBBBBBBBO..",
        ".OBOOBBGBGBBBEO.",
        "..OOOBBBBBBBBBO.",
        "..OBOLLLLLLLTTO.",
        ".OBBOOSSLLLLTO..",
        ".OO....OSSSSO...",
        "........OBO.....",
        ".........O......",
        "................",
        "................",
        "................",
        "................",
    ]),
    ("salmon", 3018, "fish_kraken_tentacle", {
        "O": "#1f0910", "H": "#f43f5e", "B": "#9f1239", "S": "#4c0519",
        "G": "#fbbf24", "P": "#a855f7", "E": "#fef08a",
    }, [
        "........OOOO....",
        "......OOBBBBO...",
        ".....OBHHBBBBBO.",
        "....OBBBBBBEBEO.",
        "...OBBBBBBBBBOO.",
        "..OPBBSSSSBBO...",
        ".OPO.OSBSSO.....",
        "OPO..OPOPO......",
        ".O..OPO.OPO.....",
        "...OPO...OPO....",
        "..OPO.....O.....",
        "..OO............",
        "................",
        "................",
        "................",
        "................",
    ]),

    # === SECRET ===
    ("heart_of_the_sea", 3007, "fish_leviathan_core", {
        "O": "#1e0a3c", "H": "#e879f9", "B": "#9333ea", "S": "#581c87",
        "G": "#fde047", "Y": "#f59e0b", "W": "#ffffff", "C": "#22d3ee", "E": "#38bdf8",
    }, [
        ".....OOOOOO.....",
        "...OOHHHHHBO....",
        "..OHBBOOOOBBBO..",
        ".OHBBO.OGYOOBEO.",
        ".OBBO.OGWGYOOBO.",
        ".OBBO.OGYYYOOBO.",
        ".OBBSO.OYYOOBO..",
        "..OSBSOOOOOBBO..",
        "...OOSBBBBBSO...",
        "....OOHCCCHOO...",
        "...OHCCCO.OCCO..",
        "....OOOO...OO...",
        "................",
        "................",
        "................",
        "................",
    ]),
    ("nautilus_shell", 3008, "fish_aetherion_koi", {
        "O": "#0c4a6e", "H": "#a5f3fc", "B": "#38bdf8", "P": "#f472b6",
        "S": "#0284c7", "G": "#fde047", "W": "#ffffff", "F": "#f9a8d4", "E": "#090d16",
    }, [
        "......OOOO......",
        ".....OGGGGO.....",
        "...OOFPPPPFO....",
        ".OOFOBHHHHBBO...",
        "OFFOBHHWWWWBBEO.",
        "OFPOBHWWPPWWBWO.",
        ".OFPOOBBPPPPBBO.",
        "..OFO.OSSSSFFFO.",
        ".OO...OFFPFFO...",
        "......OOO..OO...",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]),
]


def img_to_png_bytes(img: Image.Image) -> bytes:
    bio = io.BytesIO()
    img.save(bio, format="PNG", optimize=True)
    return bio.getvalue()


def build_fish_pack(in_rp: Path, out_rp: Path, preview_png: Path | None = None) -> dict:
    files: Dict[str, bytes] = {}
    with zipfile.ZipFile(in_rp, "r") as zin:
        for name in zin.namelist():
            if name.startswith("assets/apexsions/textures/item/fish_") or name.startswith("assets/apexsions/models/item/fish_"):
                continue
            files[name] = zin.read(name)

    non_fish_entries: Dict[str, List[Tuple[int, str]]] = {}
    for mat in ["cod", "salmon", "tropical_fish", "pufferfish", "heart_of_the_sea", "nautilus_shell"]:
        item_path = f"assets/minecraft/items/{mat}.json"
        kept: List[Tuple[int, str]] = []
        if item_path in files:
            doc = json.loads(files[item_path].decode("utf-8"))
            for e in doc.get("model", {}).get("entries", []):
                m = e.get("model", {}).get("model", "")
                if not m.startswith("apexsions:item/fish_"):
                    kept.append((int(e["threshold"]), m.split("/", 1)[1]))
        non_fish_entries[mat] = kept

    cols_n, rows_n = 6, 3
    cw, ch = 132, 96
    prev = Image.new("RGBA", (cols_n * cw, rows_n * ch), (18, 22, 32, 255))
    d = ImageDraw.Draw(prev)

    by_material: Dict[str, List[Tuple[int, str]]] = {m: list(v) for m, v in non_fish_entries.items()}
    seen_cmds = set()

    for idx, (mat, cmd, tex_name, pal, grid) in enumerate(FISH_DEFS):
        if cmd in seen_cmds:
            raise ValueError(f"Duplicate custom model data: {cmd}")
        seen_cmds.add(cmd)
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        px = img.load()
        assert len(grid) == 16, f"{tex_name} rows={len(grid)}"
        for y, row in enumerate(grid):
            assert len(row) == 16, f"{tex_name} row {y} len={len(row)}"
            for x, ch_k in enumerate(row):
                if ch_k != ".":
                    px[x, y] = hex_rgba(pal[ch_k])
        files[f"assets/apexsions/textures/item/{tex_name}.png"] = img_to_png_bytes(img)
        files[f"assets/apexsions/models/item/{tex_name}.json"] = json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"apexsions:item/{tex_name}"},
        }, indent=2).encode("utf-8")
        by_material.setdefault(mat, []).append((cmd, tex_name))

        col = idx % cols_n
        row = idx // cols_n
        ox, oy = col * cw, row * ch
        d.rectangle([ox + 3, oy + 3, ox + cw - 4, oy + ch - 4], outline=(62, 74, 98, 255), fill=(28, 34, 48, 255))
        big = img.resize((64, 64), Image.NEAREST)
        prev.paste(big, (ox + (cw - 64) // 2, oy + 6), big)
        d.text((ox + 8, oy + 76), f"{cmd} {tex_name[5:21]}", fill=(230, 238, 250, 255))

    if preview_png is not None:
        preview_png.parent.mkdir(parents=True, exist_ok=True)
        prev.save(preview_png, format="PNG")

    for mat, entries in by_material.items():
        entries.sort(key=lambda x: x[0])
        files[f"assets/minecraft/items/{mat}.json"] = json.dumps({
            "model": {
                "type": "minecraft:range_dispatch",
                "property": "minecraft:custom_model_data",
                "fallback": {"type": "minecraft:model", "model": f"minecraft:item/{mat}"},
                "entries": [
                    {"threshold": cmd, "model": {"type": "minecraft:model", "model": f"apexsions:item/{tex_name}"}}
                    for cmd, tex_name in entries
                ],
            }
        }, indent=2).encode("utf-8")
        files[f"assets/minecraft/models/item/{mat}.json"] = json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"minecraft:item/{mat}"},
            "overrides": [
                {"predicate": {"custom_model_data": cmd}, "model": f"apexsions:item/{tex_name}"}
                for cmd, tex_name in entries
            ],
        }, indent=2).encode("utf-8")

    out_rp.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out_rp, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zout:
        for rel in sorted(files.keys()):
            zi = zipfile.ZipInfo(rel, date_time=(2026, 12, 13, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_DEFLATED
            zout.writestr(zi, files[rel])

    raw = out_rp.read_bytes()
    return {
        "out_rp": str(out_rp),
        "size_bytes": len(raw),
        "sha1": hashlib.sha1(raw).hexdigest(),
        "fish_count": len(FISH_DEFS),
    }


def main():
    p = argparse.ArgumentParser(description="Build 18 custom 2D fish sprites into Apexsions-RP.zip")
    p.add_argument("--in-rp", required=True)
    p.add_argument("--out-rp", required=True)
    p.add_argument("--preview", default=None)
    args = p.parse_args()
    summary = build_fish_pack(Path(args.in_rp), Path(args.out_rp), Path(args.preview) if args.preview else None)
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
