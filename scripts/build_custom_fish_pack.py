#!/usr/bin/env python3
"""Generate 36 unique 3D custom fish models/atlases and patch Apexsions-RP.zip.

Each fish species gets its own 3D silhouette, custom palette, Java 1.21.4+/26.3
range_dispatch item model, legacy CustomModelData override, and crisp 64x64 UV atlas
while preserving all non-fish assets in the base Apexsions-RP.zip.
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
import model_3d_builder as m3d

RGBA = Tuple[int, int, int, int]

# Rich 3D Archetype & Palette mapping for all 36 Custom Non-Vanilla Fish Species
# tex_name -> (archetype, primary, belly, fin, accent, glow, eye, hand_scale)
FISH_3D_SPECS: Dict[str, Tuple[str, str, str, str, str, str, str, float]] = {
    "fish_river_gudgeon":       ("reef",          "#84a98c", "#f1f5f9", "#64748b", "#d9f99d", "#bef264", "#fef08a", 0.95),
    "fish_pond_carp":           ("royal_koi",     "#d97706", "#fef3c7", "#f97316", "#fbbf24", "#fde047", "#ffffff", 1.05),
    "fish_swamp_catfish":       ("catfish",       "#57534e", "#d6d3d1", "#78716c", "#44403c", "#facc15", "#ef4444", 1.15),
    "fish_moonlight_anchovy":   ("reef",          "#60a5fa", "#f8fafc", "#93c5fd", "#2563eb", "#e0f2fe", "#ffffff", 0.85),
    "fish_crimson_snapper":     ("royal_koi",     "#dc2626", "#fecdd3", "#fb7185", "#ef4444", "#fde047", "#fef08a", 1.15),
    "fish_coral_mandarin":      ("reef",          "#0284c7", "#bae6fd", "#f97316", "#facc15", "#22d3ee", "#ffffff", 0.95),
    "fish_spined_porcupine":     ("puffer",        "#16a34a", "#ecfccb", "#4ade80", "#eab308", "#bef264", "#fef08a", 1.05),
    "fish_lake_bass":           ("royal_koi",     "#65a30d", "#ecfccb", "#3f6212", "#84cc16", "#d9f99d", "#fef08a", 1.20),
    "fish_bluefin_tuna":        ("swordfish",     "#1e3a8a", "#e2e8f0", "#38bdf8", "#0284c7", "#7dd3fc", "#ffffff", 1.50),
    "fish_golden_stingray":     ("ray",           "#ca8a04", "#fef9c3", "#f59e0b", "#713f12", "#fde047", "#ffffff", 1.55),
    "fish_abyssal_lantern":     ("lantern",       "#0e7490", "#164e63", "#06b6d4", "#1e3a8a", "#67e8f9", "#a5f3fc", 1.65),
    "fish_swordfish":           ("swordfish",     "#0369a1", "#e0f2fe", "#22d3ee", "#0c4a6e", "#facc15", "#ffffff", 1.90),
    "fish_ancient_arapaima":    ("swordfish",     "#7f1d1d", "#f5d0c5", "#ef4444", "#f59e0b", "#fca5a5", "#fde047", 2.00),
    "fish_crystal_dragonet":    ("dragonet",      "#7e22ce", "#e9d5ff", "#a855f7", "#38bdf8", "#e879f9", "#67e8f9", 1.85),
    "fish_megalodon_pup":       ("shark",         "#334155", "#f1f5f9", "#475569", "#1e293b", "#f43f5e", "#ef4444", 2.45),
    "fish_kraken_tentacle":     ("kraken",        "#4c1d95", "#cbd5e1", "#7c3aed", "#be123c", "#f472b6", "#fde047", 2.45),
    "fish_leviathan_core":      ("leviathan",     "#4c1d95", "#e2e8f0", "#9333ea", "#ec4899", "#fde047", "#38bdf8", 2.60),
    "fish_aetherion_koi":       ("celestial_koi", "#0284c7", "#ffffff", "#f472b6", "#facc15", "#fde047", "#67e8f9", 2.40),
    # === EXPANSION (3019..3036) ===
    "fish_silver_milkfish":     ("reef",          "#cbd5e1", "#f8fafc", "#64748b", "#38bdf8", "#e2e8f0", "#fef08a", 1.15),
    "fish_moss_gourami":        ("reef",          "#4d7c0f", "#bef264", "#365314", "#84cc16", "#ecfccb", "#fef08a", 1.20),
    "fish_coastal_mackerel":    ("barracuda",     "#0284c7", "#e0f2fe", "#1e3a8a", "#38bdf8", "#bae6fd", "#ffffff", 1.20),
    "fish_sand_mullet":         ("reef",          "#d6b081", "#fef3c7", "#92400e", "#f59e0b", "#fde68a", "#fef08a", 1.15),
    "fish_golden_pomfret":      ("reef",          "#f59e0b", "#fef9c3", "#b45309", "#facc15", "#ffffff", "#ffffff", 1.35),
    "fish_anemone_clownfish":   ("reef",          "#ea580c", "#ffffff", "#7c2d12", "#fb923c", "#ffedd5", "#fef08a", 1.10),
    "fish_azure_stingray":      ("ray",           "#0369a1", "#bae6fd", "#0c4a6e", "#38bdf8", "#7dd3fc", "#ffffff", 1.70),
    "fish_reef_squid":          ("squid",         "#db2777", "#fbcfe8", "#831843", "#f472b6", "#fdf2f8", "#fef08a", 1.45),
    "fish_blacktip_reef_shark": ("shark",         "#64748b", "#f1f5f9", "#0f172a", "#334155", "#94a3b8", "#fef08a", 2.05),
    "fish_lightning_barracuda": ("barracuda",     "#0ea5e9", "#e0f2fe", "#0369a1", "#facc15", "#fef08a", "#fde047", 1.90),
    "fish_royal_kohaku_koi":    ("royal_koi",     "#f8fafc", "#ef4444", "#dc2626", "#f59e0b", "#fee2e2", "#fde047", 1.75),
    "fish_abyssal_electric_eel":("eel",           "#1e1b4b", "#38bdf8", "#312e81", "#facc15", "#22d3ee", "#fde047", 2.15),
    "fish_giant_napoleon_wrasse":("goliath",      "#0d9488", "#99f6e4", "#115e59", "#2dd4bf", "#5eead4", "#fef08a", 2.25),
    "fish_ancient_coelacanth":  ("goliath",       "#1e3a8a", "#93c5fd", "#172554", "#60a5fa", "#dbeafe", "#67e8f9", 2.20),
    "fish_ocean_hammerhead":    ("hammerhead",    "#334155", "#e2e8f0", "#0f172a", "#0284c7", "#38bdf8", "#fde047", 2.45),
    "fish_crystal_narwhal":     ("narwhal",       "#0284c7", "#e0f2fe", "#0369a1", "#67e8f9", "#ffffff", "#67e8f9", 2.50),
    "fish_solterra_sea_dragon": ("leviathan",     "#b91c1c", "#fde047", "#7f1d1d", "#f97316", "#fef08a", "#fde047", 2.55),
    "fish_abyssal_kraken_king": ("squid",         "#3b0764", "#f472b6", "#1e1b4b", "#c084fc", "#f5c542", "#f5c542", 2.60),
}


def hex_rgba(h: str) -> RGBA:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


# 36 Custom Non-Vanilla 3D Fish Species (CMD 3001..3036)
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

    # === 18 NEW EXPANSION SPECIES (CMD 3019..3036) ===
    ("cod",            3019, "fish_silver_milkfish",       {"P": "#cbd5e1", "B": "#f8fafc", "F": "#64748b", "A": "#38bdf8", "G": "#e2e8f0"}, []),
    ("cod",            3020, "fish_moss_gourami",          {"P": "#4d7c0f", "B": "#bef264", "F": "#365314", "A": "#84cc16", "G": "#ecfccb"}, []),
    ("salmon",         3021, "fish_coastal_mackerel",      {"P": "#0284c7", "B": "#e0f2fe", "F": "#1e3a8a", "A": "#38bdf8", "G": "#bae6fd"}, []),
    ("cod",            3022, "fish_sand_mullet",           {"P": "#d6b081", "B": "#fef3c7", "F": "#92400e", "A": "#f59e0b", "G": "#fde68a"}, []),
    ("tropical_fish",  3023, "fish_golden_pomfret",        {"P": "#f59e0b", "B": "#fef9c3", "F": "#b45309", "A": "#facc15", "G": "#ffffff"}, []),
    ("tropical_fish",  3024, "fish_anemone_clownfish",     {"P": "#ea580c", "B": "#ffffff", "F": "#7c2d12", "A": "#fb923c", "G": "#ffedd5"}, []),
    ("salmon",         3025, "fish_azure_stingray",        {"P": "#0369a1", "B": "#bae6fd", "F": "#0c4a6e", "A": "#38bdf8", "G": "#7dd3fc"}, []),
    ("tropical_fish",  3026, "fish_reef_squid",            {"P": "#db2777", "B": "#fbcfe8", "F": "#831843", "A": "#f472b6", "G": "#fdf2f8"}, []),
    ("cod",            3027, "fish_blacktip_reef_shark",   {"P": "#64748b", "B": "#f1f5f9", "F": "#0f172a", "A": "#334155", "G": "#94a3b8"}, []),
    ("salmon",         3028, "fish_lightning_barracuda",   {"P": "#0ea5e9", "B": "#e0f2fe", "F": "#0369a1", "A": "#facc15", "G": "#fef08a"}, []),
    ("tropical_fish",  3029, "fish_royal_kohaku_koi",      {"P": "#f8fafc", "B": "#ef4444", "F": "#dc2626", "A": "#f59e0b", "G": "#fee2e2"}, []),
    ("salmon",         3030, "fish_abyssal_electric_eel",  {"P": "#1e1b4b", "B": "#38bdf8", "F": "#312e81", "A": "#facc15", "G": "#22d3ee"}, []),
    ("tropical_fish",  3031, "fish_giant_napoleon_wrasse", {"P": "#0d9488", "B": "#99f6e4", "F": "#115e59", "A": "#2dd4bf", "G": "#5eead4"}, []),
    ("cod",            3032, "fish_ancient_coelacanth",    {"P": "#1e3a8a", "B": "#93c5fd", "F": "#172554", "A": "#60a5fa", "G": "#dbeafe"}, []),
    ("cod",            3033, "fish_ocean_hammerhead",      {"P": "#334155", "B": "#e2e8f0", "F": "#0f172a", "A": "#0284c7", "G": "#38bdf8"}, []),
    ("salmon",         3034, "fish_crystal_narwhal",       {"P": "#0284c7", "B": "#e0f2fe", "F": "#0369a1", "A": "#67e8f9", "G": "#ffffff"}, []),
    ("tropical_fish",  3035, "fish_solterra_sea_dragon",   {"P": "#b91c1c", "B": "#fde047", "F": "#7f1d1d", "A": "#f97316", "G": "#fef08a"}, []),
    ("nautilus_shell", 3036, "fish_abyssal_kraken_king",   {"P": "#3b0764", "B": "#f472b6", "F": "#1e1b4b", "A": "#c084fc", "G": "#f5c542"}, []),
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

    cols_n = 6
    rows_n = max(1, (len(FISH_DEFS) + cols_n - 1) // cols_n)
    cw, ch = 132, 96
    prev = Image.new("RGBA", (cols_n * cw, rows_n * ch), (18, 22, 32, 255))
    d = ImageDraw.Draw(prev)

    by_material: Dict[str, List[Tuple[int, str]]] = {m: list(v) for m, v in non_fish_entries.items()}
    seen_cmds = set()

    for idx, (mat, cmd, tex_name, pal, grid) in enumerate(FISH_DEFS):
        if cmd in seen_cmds:
            raise ValueError(f"Duplicate custom model data: {cmd}")
        seen_cmds.add(cmd)
        arch, p_hex, b_hex, f_hex, a_hex, g_hex, e_hex, h_scale = FISH_3D_SPECS[tex_name]
        atlas_bytes = m3d.build_atlas(tex_name, p_hex, b_hex, f_hex, a_hex, g_hex, e_hex)
        model_doc = m3d.make_3d_fish_model(tex_name, arch, h_scale)
        files[f"assets/apexsions/textures/item/{tex_name}.png"] = atlas_bytes
        files[f"assets/apexsions/models/item/{tex_name}.json"] = json.dumps(model_doc, indent=2).encode("utf-8")
        by_material.setdefault(mat, []).append((cmd, tex_name))

        col = idx % cols_n
        row = idx // cols_n
        ox, oy = col * cw, row * ch
        d.rectangle([ox + 3, oy + 3, ox + cw - 4, oy + ch - 4], outline=(62, 74, 98, 255), fill=(28, 34, 48, 255))
        atlas_im = Image.open(io.BytesIO(atlas_bytes))
        big = atlas_im.resize((64, 64), Image.NEAREST)
        prev.paste(big, (ox + (cw - 64) // 2, oy + 6), big)
        d.text((ox + 8, oy + 76), f"{cmd} {tex_name[5:21]}", fill=(230, 238, 250, 255))

    if preview_png is not None:
        preview_png.parent.mkdir(parents=True, exist_ok=True)
        prev.save(preview_png, format="PNG")

    for mat, entries in by_material.items():
        entries.sort(key=lambda x: x[0])
        thresholds = [cmd for cmd, _ in entries]
        if len(thresholds) != len(set(thresholds)):
            raise ValueError(f"Duplicate CustomModelData threshold in {mat}: {thresholds}")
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
    p = argparse.ArgumentParser(description="Build 36 custom 3D fish models into Apexsions-RP.zip")
    p.add_argument("--in-rp", required=True)
    p.add_argument("--out-rp", required=True)
    p.add_argument("--preview", default=None)
    args = p.parse_args()
    summary = build_fish_pack(Path(args.in_rp), Path(args.out_rp), Path(args.preview) if args.preview else None)
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
