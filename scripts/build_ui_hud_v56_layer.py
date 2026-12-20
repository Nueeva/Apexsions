#!/usr/bin/env python3
"""
Apexsions Master Resource Pack V5.6 — Native Java RPG UX Layer Builder.

Generates a compact delta overlay zip (`--delta-out`) containing:
  1. 6 ornate 9-slice custom item tooltip styles (`assets/apexsions/textures/gui/sprites/tooltip/`):
       - legendary (Imperial Gold & Obsidian Crown)
       - mythic    (Cosmic Amethyst & Starlight)
       - secret    (Abyssal Crimson-Teal Rift)
       - boss      (Forged Blood-Iron Horned)
       - arcane    (Sapphire Rune-Etched)
       - royal     (Highland Emerald & Gilded Trim)
     Each emits `<id>_background.png` + `.mcmeta` and `<id>_frame.png` + `.mcmeta`
     matching Minecraft 1.21.4–26.4+ `minecraft:tooltip_style` (`gui.scaling: nine_slice`).
  2. Upgraded 36-slot painted `/hud` menu (`assets/apexsions/textures/font/ui_hud/ui/menu_hud_27.png`,
     reusing glyph `U+E406` with zero codepoint drift) accommodating all 11 V5.5+V5.6 toggles.
  3. Compact RPG audio pack (`assets/apexsions/sounds.json` + OGG Vorbis via numpy/scipy -> ffmpeg):
       - 9 crisp mono SFX (`stream: false`, ~300 KB total)
       - 5 seamless musical stereo ambient/boss loops (`stream: true`, ~1.2 MB total)
  4. Visual QA contact sheet (`--preview-out`) rendering all 6 stretched 9-slice tooltips
     over dark & bright backdrops plus the upgraded 36-slot `/hud` painted container.
"""

from __future__ import annotations

import argparse
import io
import json
import math
import shutil
import subprocess
import tempfile
import wave
import zipfile
from pathlib import Path
from typing import Dict, List, Optional, Tuple

import numpy as np
from PIL import Image, ImageDraw
from scipy import signal

# Reuse exact V5.5 pixel helpers & font so visual craft matches 100%
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))
import build_ui_hud_v55_layer as v55

RGBA = Tuple[int, int, int, int]


# ---------------------------------------------------------------------------
# 1. 6 Ornate Nine-Slice Tooltip Styles (100x100 sprite, 12px border)
# ---------------------------------------------------------------------------
TOOLTIP_SPECS: Dict[str, Dict] = {
    "legendary": {
        "label": "LEGENDARY · SOLARIS BLADE",
        "sub": "Damage +42  |  Crit +18%",
        "lore": "Senjata tempaan emas kerajaan",
        "bg_top": (26, 20, 10, 240),
        "bg_bot": (14, 10, 6, 244),
        "outer": (92, 58, 12, 255),
        "mid": (218, 168, 42, 255),
        "hi": (255, 232, 124, 255),
        "gem": (255, 198, 48, 255),
        "gem_hi": (255, 252, 210, 255),
        "inner_glow": (255, 208, 72, 60),
    },
    "mythic": {
        "label": "MYTHIC · GALAXY VORTEX",
        "sub": "Skill: Nebula Flurry [Klik Kanan]",
        "lore": "Energi bintang dari luar langit",
        "bg_top": (22, 12, 34, 242),
        "bg_bot": (10, 6, 20, 246),
        "outer": (66, 24, 106, 255),
        "mid": (176, 86, 244, 255),
        "hi": (240, 198, 255, 255),
        "gem": (118, 236, 255, 255),
        "gem_hi": (236, 255, 255, 255),
        "inner_glow": (196, 112, 255, 62),
    },
    "secret": {
        "label": "SECRET · ABYSSAL LEVIATHAN",
        "sub": "Berat: 18.4 kg  |  Tier Rahasia",
        "lore": "Hanya muncul saat arus gelap",
        "bg_top": (10, 24, 30, 242),
        "bg_bot": (16, 8, 18, 246),
        "outer": (22, 64, 72, 255),
        "mid": (46, 214, 198, 255),
        "hi": (174, 255, 246, 255),
        "gem": (255, 68, 104, 255),
        "gem_hi": (255, 206, 218, 255),
        "inner_glow": (52, 224, 204, 58),
    },
    "boss": {
        "label": "BOSS DROP · CROWNSPLITTER",
        "sub": "Loot Apex Boss [Lv.100]",
        "lore": "Besi darah bertanduk kuno",
        "bg_top": (32, 10, 14, 244),
        "bg_bot": (14, 6, 8, 248),
        "outer": (78, 14, 20, 255),
        "mid": (214, 48, 56, 255),
        "hi": (255, 168, 92, 255),
        "gem": (255, 92, 42, 255),
        "gem_hi": (255, 236, 152, 255),
        "inner_glow": (236, 62, 62, 66),
    },
    "arcane": {
        "label": "ARCANE · TOME OF TEMPEST",
        "sub": "Custom Enchant Tier III",
        "lore": "Tempelkan di Anvil ke senjata",
        "bg_top": (10, 20, 38, 242),
        "bg_bot": (8, 12, 24, 246),
        "outer": (22, 52, 102, 255),
        "mid": (64, 168, 248, 255),
        "hi": (196, 238, 255, 255),
        "gem": (122, 224, 255, 255),
        "gem_hi": (244, 254, 255, 255),
        "inner_glow": (88, 188, 255, 58),
    },
    "royal": {
        "label": "ROYAL · APEXSIONS KIT",
        "sub": "Perlengkapan Resmi Kerajaan",
        "lore": "Diberkahi oleh Apexsions",
        "bg_top": (14, 24, 26, 240),
        "bg_bot": (10, 14, 18, 244),
        "outer": (28, 72, 58, 255),
        "mid": (224, 184, 68, 255),
        "hi": (255, 240, 158, 255),
        "gem": (58, 228, 154, 255),
        "gem_hi": (212, 255, 236, 255),
        "inner_glow": (84, 224, 164, 52),
    },
}


def make_nine_slice_mcmeta(size: int = 100, border: int = 12) -> bytes:
    return json.dumps(
        {
            "gui": {
                "scaling": {
                    "type": "nine_slice",
                    "width": size,
                    "height": size,
                    "border": border,
                }
            }
        },
        indent=2,
    ).encode("utf-8")


def _build_tooltip_bg(spec: Dict, size: int = 100) -> Image.Image:
    """Rich translucent obsidian vertical gradient with chamfered corners (no hard black box)."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    t_c = spec["bg_top"]
    b_c = spec["bg_bot"]
    for y in range(2, size - 2):
        frac = (y - 2) / max(1, (size - 5))
        r = int(t_c[0] + (b_c[0] - t_c[0]) * frac)
        g = int(t_c[1] + (b_c[1] - t_c[1]) * frac)
        b = int(t_c[2] + (b_c[2] - t_c[2]) * frac)
        a = int(t_c[3] + (b_c[3] - t_c[3]) * frac)
        x_start = 4 if (y in (2, size - 3)) else (3 if (y in (3, size - 4)) else 2)
        x_end = size - x_start
        for x in range(x_start, x_end):
            # Subtle damask micro-texture inside body
            dlt = 3 if ((x + y) % 8 == 0) else 0
            px[x, y] = (min(255, r + dlt), min(255, g + dlt), min(255, b + dlt), a)
    # Soft inner ambient edge wash along top/bottom inside border
    ig = spec["inner_glow"]
    for i in range(4, size - 4):
        v55.blend_px(px, i, 4, ig)
        v55.blend_px(px, i, 5, (ig[0], ig[1], ig[2], ig[3] // 2))
        v55.blend_px(px, i, size - 5, (ig[0], ig[1], ig[2], ig[3] // 2))
    return img


def _build_tooltip_frame(spec: Dict, size: int = 100) -> Image.Image:
    """
    Ornate 100x100 nine-slice tooltip border (`border=12`) with:
      - Pixel-crisp outer bevel + inner highlight rim
      - Corner filigree diamond gems & gold/colored rivets (untouched by stretching)
      - Perfectly clean repeating center edges (safe at any tooltip width/height!)
    """
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    outer: RGBA = spec["outer"]
    mid: RGBA = spec["mid"]
    hi: RGBA = spec["hi"]
    gem: RGBA = spec["gem"]
    gem_hi: RGBA = spec["gem_hi"]

    # Outer dark outline (inset 1px with chamfered corners)
    d.line([(3, 1), (size - 4, 1)], fill=outer)
    d.line([(3, size - 2), (size - 4, size - 2)], fill=outer)
    d.line([(1, 3), (1, size - 4)], fill=outer)
    d.line([(size - 2, 3), (size - 2, size - 4)], fill=outer)
    for cx, cy in [(2, 2), (size - 3, 2), (2, size - 3), (size - 3, size - 3)]:
        d.point((cx, cy), fill=outer)

    # Metallic mid border (uniform along edges so 9-slice stretches cleanly!)
    d.line([(3, 2), (size - 4, 2)], fill=mid)
    d.line([(3, size - 3), (size - 4, size - 3)], fill=mid)
    d.line([(2, 3), (2, size - 4)], fill=mid)
    d.line([(size - 3, 3), (size - 3, size - 4)], fill=mid)

    # Bright specular inner top/left rim & dark bevel bottom/right
    d.line([(4, 3), (size - 5, 3)], fill=hi)
    d.line([(3, 4), (3, size - 5)], fill=hi)
    d.line([(4, size - 4), (size - 5, size - 4)], fill=outer)
    d.line([(size - 4, 4), (size - 4, size - 5)], fill=outer)

    # Subtle 1px repeating micro-stud line inside top/bottom border (stretches harmoniously)
    px = img.load()
    for x in range(12, size - 12):
        if x % 4 == 0:
            v55.blend_px(px, x, 4, (hi[0], hi[1], hi[2], 70))

    # 4 Ornate Corner Filigree Brackets + Gems (strictly inside 12x12 corner box!)
    for cx, cy, sx, sy in [
        (1, 1, 1, 1),
        (size - 2, 1, -1, 1),
        (1, size - 2, 1, -1),
        (size - 2, size - 2, -1, -1),
    ]:
        # Extended metallic corner wings (up to 10px from corner)
        for i in range(2, 10):
            d.point((cx + i * sx, cy + 1 * sy), fill=hi if i < 6 else mid)
            d.point((cx + 1 * sx, cy + i * sy), fill=hi if i < 6 else mid)
            d.point((cx + i * sx, cy + 2 * sy), fill=mid)
            d.point((cx + 2 * sx, cy + i * sy), fill=mid)
        # Inner corner diagonal clasp
        for dx, dy, col in [
            (3, 3, gem_hi), (4, 3, gem), (3, 4, gem), (4, 4, gem),
            (5, 3, mid), (3, 5, mid), (5, 4, outer), (4, 5, outer),
            (6, 3, hi), (3, 6, hi),
            (2, 2, mid), (1, 1, outer),
        ]:
            d.point((cx + dx * sx, cy + dy * sy), fill=col)
        # Outer micro-crest horn/prong on corner tip
        d.point((cx + 0 * sx, cy + 2 * sy), fill=mid)
        d.point((cx + 2 * sx, cy + 0 * sy), fill=mid)
        d.point((cx + 0 * sx, cy + 1 * sy), fill=hi)
        d.point((cx + 1 * sx, cy + 0 * sy), fill=hi)

    return img


# ---------------------------------------------------------------------------
# 2. Upgraded 36-Slot Painted `/hud` Menu (U+E406, exact 4-row ContainerScreen)
# ---------------------------------------------------------------------------
def make_menu_hud_36() -> Image.Image:
    w, h = 176, 186
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    v55.draw_bevel_box(
        d, (1, 1, w - 2, h - 2),
        (16, 22, 34, 255), (72, 128, 184, 255), (10, 12, 20, 255), (8, 10, 16, 255)
    )
    v55.draw_damask(img, (5, 16, w - 6, 88), (96, 196, 255, 14))
    v55.add_subtle_noise(img, (3, 3, w - 4, h - 4), amp=3)
    d.rectangle([3, 3, w - 4, h - 4], outline=(86, 186, 238, 255))
    v55.draw_corner_filigree(d, w, h, (112, 216, 255, 255), (212, 246, 255, 255))

    # Header Plaque
    v55.draw_bevel_box(d, (20, 4, w - 21, 14), (22, 36, 56, 255), (96, 212, 255, 255), (32, 74, 114, 255))
    v55.draw_px_text(img, w // 2, 6, "PENGATURAN HUD V5.6", (166, 238, 255, 255), scale=1, align="center")

    # Row 0 (y=17..32): Compact subtitle strip
    v55.draw_px_text(img, w // 2, 21, "HUD & VISUAL RPG (11 TOGGLE)", (148, 198, 234, 225), scale=1, align="center")

    # Recessed glass tray holding 2 rows x 7 slots (cols 1..7)
    # Row 1: slots 10..16 (y=35) — 6 V5.5 toggles + Reset Default
    # Row 2: slots 19..25 (y=53) — 5 V5.6 toggles + Musik Info / Tutup
    v55.draw_bevel_box(d, (22, 32, w - 23, 73), (12, 16, 28, 255), (82, 162, 218, 255), (18, 28, 44, 255))
    d.line([(26, 53), (w - 27, 53)], fill=(54, 96, 138, 170))
    for col in range(1, 8):
        # Row 1 (V5.5 Cyan rim)
        glow1 = (248, 204, 82, 180) if col == 7 else None
        v55.draw_slot(img, col, 35, (24, 32, 48, 255), (92, 162, 214, 255), (10, 14, 22, 255), glow=glow1)
        # Row 2 (V5.6 Amethyst-Gold rim for new features; crimson rim for Close col 7)
        if col == 7:
            v55.draw_slot(img, col, 53, (46, 20, 28, 255), (232, 92, 92, 255), (18, 8, 12, 255))
        elif col == 6:
            v55.draw_slot(img, col, 53, (26, 36, 48, 255), (102, 228, 198, 255), (12, 18, 26, 255))
        else:
            v55.draw_slot(img, col, 53, (28, 22, 46, 255), (178, 126, 242, 255), (14, 10, 24, 255))

    # Row 3 footer strip (y=75..88)
    v55.draw_px_text(img, w // 2, 77, "TERSIMPAN OTOMATIS · /MUSIC", (142, 186, 222, 220), scale=1, align="center")

    # Exact vanilla 4-row Player Inventory alignment (inv_y=102, hotbar_y=160)
    v55.draw_matching_player_inventory(
        img, 4, (14, 18, 28, 255), (22, 28, 42, 255), (72, 114, 152, 255), (10, 12, 20, 255),
        (86, 178, 232, 255), (182, 208, 228, 255)
    )
    return v55.wrap_256(img)


# ---------------------------------------------------------------------------
# 3. Synthesized Compact RPG Audio (numpy/scipy -> ffmpeg libvorbis OGG)
# ---------------------------------------------------------------------------
SR = 22050  # Clean crisp audio with ultra-compact Vorbis size


def _encode_ogg(samples: np.ndarray, bitrate_q: str, stereo: bool = False) -> bytes:
    """Encodes float32 [-1, 1] waveform into OGG Vorbis via ffmpeg."""
    samples = np.clip(samples, -0.95, 0.95)
    pcm = (samples * 32767.0).astype("<i2")
    ch = 2 if stereo else 1
    with tempfile.TemporaryDirectory() as td:
        wav_path = Path(td) / "in.wav"
        ogg_path = Path(td) / "out.ogg"
        with wave.open(str(wav_path), "wb") as wf:
            wf.setnchannels(ch)
            wf.setsampwidth(2)
            wf.setframerate(SR)
            wf.writeframes(pcm.tobytes())
        cmd = [
            "ffmpeg", "-y", "-loglevel", "error",
            "-i", str(wav_path),
            "-c:a", "libvorbis",
            "-q:a", bitrate_q,
            "-ar", str(SR),
            "-ac", str(ch),
            str(ogg_path),
        ]
        subprocess.run(cmd, check=True)
        return ogg_path.read_bytes()


def _lp(x: np.ndarray, cutoff_hz: float, order: int = 3) -> np.ndarray:
    b, a = signal.butter(order, min(0.95, cutoff_hz / (SR / 2.0)), btype="low")
    return signal.lfilter(b, a, x)


def _bp(x: np.ndarray, lo_hz: float, hi_hz: float, order: int = 2) -> np.ndarray:
    nyq = SR / 2.0
    b, a = signal.butter(order, [max(0.01, lo_hz / nyq), min(0.95, hi_hz / nyq)], btype="band")
    return signal.lfilter(b, a, x)


def _env_ad(n: int, attack_s: float, decay_pow: float = 2.4) -> np.ndarray:
    t = np.linspace(0, 1, n, endpoint=False)
    a_n = max(1, int(attack_s * SR))
    env = np.ones(n)
    env[:a_n] = np.linspace(0, 1, a_n)
    env[a_n:] = np.power(1.0 - np.linspace(0, 1, n - a_n), decay_pow)
    return env


def _pluck(freq: float, dur_s: float, amp: float = 0.25) -> np.ndarray:
    n = int(dur_s * SR)
    t = np.arange(n) / SR
    wave_s = (
        np.sin(2 * np.pi * freq * t)
        + 0.42 * np.sin(2 * np.pi * 2 * freq * t) * np.exp(-t * 5.0)
        + 0.16 * np.sin(2 * np.pi * 3 * freq * t) * np.exp(-t * 9.0)
    )
    env = _env_ad(n, 0.008, 2.2) * np.exp(-t * 1.4)
    return wave_s * env * amp


def _pad_note(freq: float, dur_s: float, amp: float = 0.10, detune: float = 1.004) -> np.ndarray:
    n = int(dur_s * SR)
    t = np.arange(n) / SR
    w1 = np.sin(2 * np.pi * freq * t) + 0.25 * np.sin(2 * np.pi * 2 * freq * t)
    w2 = np.sin(2 * np.pi * freq * detune * t) + 0.20 * np.sin(2 * np.pi * 2 * freq / detune * t)
    env = np.sin(np.pi * np.linspace(0, 1, n)) ** 0.7
    return _lp(0.5 * (w1 + w2) * env, freq * 3.8) * amp


def _seamless_loop(buf: np.ndarray, xf_s: float = 1.5) -> np.ndarray:
    xf = int(xf_s * SR)
    if len(buf) <= xf * 2:
        return buf
    body = buf[:-xf].copy()
    tail = buf[-xf:]
    alpha = np.linspace(0, 1, xf)
    if buf.ndim == 2:
        alpha = alpha[:, None]
    body[:xf] = body[:xf] * alpha + tail * (1.0 - alpha)
    return body


def _make_slash_sfx(base_lo: float, base_hi: float, pitch_ring: float, dur_s: float = 0.26) -> bytes:
    rng = np.random.default_rng(int(pitch_ring))
    n = int(dur_s * SR)
    t = np.arange(n) / SR
    noise = rng.standard_normal(n)
    whoosh = _bp(noise, base_lo, base_hi, order=2) * _env_ad(n, 0.018, 2.0)
    # Metallic glint sweep
    f_sweep = pitch_ring * (1.35 - 0.65 * (t / dur_s))
    phase = 2 * np.pi * np.cumsum(f_sweep) / SR
    steel = np.sin(phase) * np.exp(-t * 14.0) * 0.28
    # Low punch transient
    punch = np.sin(2 * np.pi * (150 - 95 * (t / dur_s)) * t) * np.exp(-t * 22.0) * 0.35
    out = whoosh * 0.55 + steel + punch
    out /= max(1e-4, np.max(np.abs(out))) / 0.85
    return _encode_ogg(out, "2", stereo=False)


def build_audio_assets() -> Tuple[Dict[str, bytes], Dict]:
    files: Dict[str, bytes] = {}
    sounds_json: Dict = {}

    def register_sfx(name: str, ogg: bytes, rel_path: str) -> None:
        files[f"assets/apexsions/sounds/{rel_path}.ogg"] = ogg
        sounds_json[name] = {"sounds": [{"name": f"apexsions:{rel_path}", "stream": False}]}

    def register_music(name: str, ogg: bytes, rel_path: str) -> None:
        files[f"assets/apexsions/sounds/{rel_path}.ogg"] = ogg
        sounds_json[name] = {"sounds": [{"name": f"apexsions:{rel_path}", "stream": True, "volume": 0.45}]}

    # --- 9 Crisp RPG Mono SFX ---
    register_sfx("sfx.slash_1", _make_slash_sfx(550, 2600, 660, 0.23), "sfx/slash_1")
    register_sfx("sfx.slash_2", _make_slash_sfx(700, 3200, 780, 0.25), "sfx/slash_2")
    register_sfx("sfx.slash_3", _make_slash_sfx(480, 3800, 980, 0.34), "sfx/slash_3")

    # Crit impact: deep bass thud + bright crystal ring
    n = int(0.36 * SR); t = np.arange(n) / SR
    crit = (
        np.sin(2 * np.pi * (190 * np.exp(-t * 9) + 48) * t) * np.exp(-t * 11) * 0.72
        + (_pluck(1174.7, 0.36, 0.28) + _pluck(1760.0, 0.36, 0.22))
        + _bp(np.random.default_rng(7).standard_normal(n), 1800, 5200) * np.exp(-t * 18) * 0.30
    )
    crit /= max(1e-4, np.max(np.abs(crit))) / 0.88
    register_sfx("sfx.crit_impact", _encode_ogg(crit, "2"), "sfx/crit_impact")

    # Toast goal chime (warm RPG triad: D5 -> F#5 -> A5 -> D6)
    n = int(1.05 * SR); tg = np.zeros(n)
    for delay_s, hz, amp in [(0.0, 587.33, 0.26), (0.075, 739.99, 0.25), (0.15, 880.0, 0.28), (0.24, 1174.66, 0.32)]:
        seg = _pluck(hz, 1.05 - delay_s, amp)
        i0 = int(delay_s * SR)
        tg[i0:i0 + len(seg)] += seg
    tg /= max(1e-4, np.max(np.abs(tg))) / 0.80
    register_sfx("sfx.toast_goal", _encode_ogg(tg, "2"), "sfx/toast_goal")

    # Toast boss war horn (deep D2+A2+D3+F3 brass swell)
    n = int(2.2 * SR); t = np.arange(n) / SR
    horn = np.zeros(n)
    for hz, amp in [(73.42, 0.34), (110.0, 0.24), (146.83, 0.26), (174.61, 0.16)]:
        s = signal.sawtooth(2 * np.pi * hz * t) + 0.5 * signal.sawtooth(2 * np.pi * hz * 1.005 * t)
        horn += _lp(s, hz * 5.2, order=3) * amp
    env_h = np.minimum(1.0, t / 0.28) * np.exp(-np.maximum(0, t - 0.55) * 1.35)
    horn *= env_h
    horn /= max(1e-4, np.max(np.abs(horn))) / 0.86
    register_sfx("sfx.toast_boss", _encode_ogg(horn, "2"), "sfx/toast_boss")

    # Dialog open: gentle parchment brush + tiny bell
    n = int(0.32 * SR); t = np.arange(n) / SR
    dlg = _bp(np.random.default_rng(19).standard_normal(n), 900, 3400) * _env_ad(n, 0.04, 2.2) * 0.26
    dlg += _pluck(659.25, 0.32, 0.22) + _pluck(987.77, 0.32, 0.14)
    dlg /= max(1e-4, np.max(np.abs(dlg))) / 0.72
    register_sfx("sfx.dialog_open", _encode_ogg(dlg, "2"), "sfx/dialog_open")

    # Arcane bind: crystalline shimmer arpeggio
    n = int(0.9 * SR); arc = np.zeros(n)
    for d_s, hz in [(0.0, 523.25), (0.05, 659.25), (0.10, 783.99), (0.15, 1046.5), (0.21, 1318.5)]:
        seg = _pluck(hz, 0.9 - d_s, 0.20)
        i0 = int(d_s * SR)
        arc[i0:i0 + len(seg)] += seg
    arc /= max(1e-4, np.max(np.abs(arc))) / 0.80
    register_sfx("sfx.arcane_bind", _encode_ogg(arc, "2"), "sfx/arcane_bind")

    # Coin chime
    n = int(0.48 * SR); coin = np.zeros(n)
    for d_s, hz in [(0.0, 1318.5), (0.065, 1760.0), (0.13, 2093.0)]:
        seg = _pluck(hz, 0.48 - d_s, 0.25)
        i0 = int(d_s * SR)
        coin[i0:i0 + len(seg)] += seg
    coin /= max(1e-4, np.max(np.abs(coin))) / 0.78
    register_sfx("sfx.coin_chime", _encode_ogg(coin, "2"), "sfx/coin_chime")

    # --- 5 Compact Seamless Stereo Music Loops (28s each, Vorbis -q:a 1 ~48-56 kbps) ---
    def synth_ambient_loop(chords: List[Tuple[float, ...]], melody_hz: List[float], tempo_s: float, seed: int, warm_cut: float = 1600.0) -> bytes:
        rng = np.random.default_rng(seed)
        loop_len_s = len(chords) * tempo_s + 1.5
        n_tot = int(loop_len_s * SR)
        left = np.zeros(n_tot)
        right = np.zeros(n_tot)
        for ci, chord in enumerate(chords):
            t0 = int(ci * tempo_s * SR)
            dur = tempo_s + 1.1
            for k, hz in enumerate(chord):
                pan = -0.35 + 0.7 * (k / max(1, len(chord) - 1))
                p = _pad_note(hz, dur, amp=0.075, detune=1.003 + 0.001 * k)
                e = min(n_tot, t0 + len(p))
                left[t0:e] += p[:e - t0] * (1.0 - max(0.0, pan))
                right[t0:e] += p[:e - t0] * (1.0 + min(0.0, pan))
            # Gentle harp/celesta arpeggio notes
            step = tempo_s / 4.0
            for si in range(4):
                mh = melody_hz[(ci * 4 + si) % len(melody_hz)]
                if mh <= 0:
                    continue
                ms = t0 + int(si * step * SR)
                pl = _pluck(mh, min(2.2, loop_len_s - si * step), amp=0.085)
                e = min(n_tot, ms + len(pl))
                g_l = 0.72 + 0.22 * rng.random()
                g_r = 0.72 + 0.22 * rng.random()
                left[ms:e] += pl[:e - ms] * g_l
                right[ms:e] += pl[:e - ms] * g_r
        left = _lp(left, warm_cut, 2)
        right = _lp(right, warm_cut, 2)
        stereo = np.stack([left, right], axis=1)
        stereo = _seamless_loop(stereo, 1.5)
        stereo /= max(1e-4, np.max(np.abs(stereo))) / 0.65
        return _encode_ogg(stereo, "1", stereo=True)

    # 1. Lobby Citadel (D major majestic calm)
    register_music(
        "music.lobby_citadel",
        synth_ambient_loop(
            [(146.83, 220.0, 293.66, 369.99), (110.0, 164.81, 220.0, 277.18),
             (123.47, 185.0, 246.94, 293.66), (98.0, 146.83, 196.0, 293.66)],
            [587.33, 659.25, 739.99, 587.33, 440.0, 554.37, 659.25, 0,
             493.88, 587.33, 739.99, 659.25, 587.33, 493.88, 440.0, 0],
            tempo_s=6.0, seed=101, warm_cut=1700.0
        ),
        "music/lobby_citadel",
    )

    # 2. Zenithar (A Lydian airy sky citadel)
    register_music(
        "music.kingdom_zenithar",
        synth_ambient_loop(
            [(220.0, 277.18, 329.63, 415.30), (185.0, 246.94, 311.13, 369.99),
             (146.83, 220.0, 277.18, 369.99), (164.81, 246.94, 329.63, 415.30)],
            [880.0, 987.77, 1108.73, 0, 739.99, 880.0, 987.77, 830.61,
             659.25, 739.99, 880.0, 0, 830.61, 659.25, 554.37, 0],
            tempo_s=6.0, seed=202, warm_cut=2000.0
        ),
        "music/kingdom_zenithar",
    )

    # 3. Solterra (D Phrygian warm desert gold)
    register_music(
        "music.kingdom_solterra",
        synth_ambient_loop(
            [(146.83, 220.0, 293.66, 369.99), (155.56, 233.08, 293.66, 392.0),
             (130.81, 196.0, 261.63, 329.63), (146.83, 220.0, 293.66, 349.23)],
            [587.33, 622.25, 739.99, 880.0, 783.99, 622.25, 587.33, 0,
             523.25, 587.33, 622.25, 587.33, 440.0, 466.16, 587.33, 0],
            tempo_s=6.0, seed=303, warm_cut=1550.0
        ),
        "music/kingdom_solterra",
    )

    # 4. Sylvamoor (E Dorian mystic forest)
    register_music(
        "music.kingdom_sylvamoor",
        synth_ambient_loop(
            [(164.81, 246.94, 329.63, 392.0), (146.83, 220.0, 293.66, 369.99),
             (130.81, 196.0, 246.94, 329.63), (110.0, 164.81, 220.0, 277.18)],
            [659.25, 739.99, 783.99, 659.25, 587.33, 0, 659.25, 554.37,
             493.88, 587.33, 659.25, 0, 554.37, 493.88, 440.0, 0],
            tempo_s=6.0, seed=404, warm_cut=1650.0
        ),
        "music/kingdom_sylvamoor",
    )

    # 5. World Boss Battle Loop (D minor 136 BPM driving pulse, ~22s loop)
    beat_s = 60.0 / 136.0
    bars = 12
    total_s = bars * 4 * beat_s + 1.5
    nb = int(total_s * SR)
    bl = np.zeros(nb); br = np.zeros(nb)
    roots = [73.42, 73.42, 58.27, 65.41, 73.42, 73.42, 87.31, 65.41, 58.27, 65.41, 82.41, 73.42]
    rng = np.random.default_rng(505)
    for bar in range(bars):
        t_bar = bar * 4 * beat_s
        r_hz = roots[bar]
        # Low orchestral brass pedal
        tb0 = int(t_bar * SR)
        pd = _pad_note(r_hz, 4 * beat_s + 0.3, amp=0.16, detune=1.006)
        ep = min(nb, tb0 + len(pd))
        bl[tb0:ep] += pd[:ep - tb0]
        br[tb0:ep] += pd[:ep - tb0]
        for sub in range(8):
            st = int((t_bar + sub * beat_s * 0.5) * SR)
            # Driving bass ostinato
            ohz = r_hz * (2.0 if sub % 3 == 2 else 1.0)
            b_n = int(beat_s * 0.42 * SR)
            tt = np.arange(b_n) / SR
            osw = _lp(signal.sawtooth(2 * np.pi * ohz * tt), 460.0, 2) * np.exp(-tt * 8.0) * 0.19
            eb = min(nb, st + b_n)
            bl[st:eb] += osw[:eb - st] * (0.95 if sub % 2 == 0 else 0.78)
            br[st:eb] += osw[:eb - st] * (0.78 if sub % 2 == 0 else 0.95)
            # Taiko drum hits on strong beats
            if sub in (0, 3, 6):
                dn = int(0.22 * SR)
                td = np.arange(dn) / SR
                drum = np.sin(2 * np.pi * (115 * np.exp(-td * 14) + 44) * td) * np.exp(-td * 10) * 0.28
                ed = min(nb, st + dn)
                bl[st:ed] += drum[:ed - st]
                br[st:ed] += drum[:ed - st]
            # Tension string stabs every bar
            if sub in (0, 4):
                stab_hz = r_hz * (4.0 if sub == 0 else 4.76)
                pl = _pluck(stab_hz, 0.45, amp=0.08 + 0.02 * rng.random())
                es = min(nb, st + len(pl))
                bl[st:es] += pl[:es - st] * (0.85 if sub == 0 else 0.65)
                br[st:es] += pl[:es - st] * (0.65 if sub == 0 else 0.85)
    boss_st = _seamless_loop(np.stack([_lp(bl, 2200.0, 2), _lp(br, 2200.0, 2)], axis=1), 1.5)
    boss_st /= max(1e-4, np.max(np.abs(boss_st))) / 0.74
    register_music("music.world_boss", _encode_ogg(boss_st, "1", stereo=True), "music/world_boss")

    files["assets/apexsions/sounds.json"] = json.dumps(sounds_json, indent=2).encode("utf-8")
    return files, sounds_json


# ---------------------------------------------------------------------------
# 4. Real Nine-Slice Stretch Helper & Visual QA Contact Sheet
# ---------------------------------------------------------------------------
def stretch_nine_slice(img: Image.Image, target_w: int, target_h: int, b: int = 12) -> Image.Image:
    w, h = img.size
    out = Image.new("RGBA", (target_w, target_h), (0, 0, 0, 0))
    # 4 corners
    out.paste(img.crop((0, 0, b, b)), (0, 0))
    out.paste(img.crop((w - b, 0, w, b)), (target_w - b, 0))
    out.paste(img.crop((0, h - b, b, h)), (0, target_h - b))
    out.paste(img.crop((w - b, h - b, w, h)), (target_w - b, target_h - b))
    # 4 edges
    cw, ch = target_w - 2 * b, target_h - 2 * b
    if cw > 0:
        out.paste(img.crop((b, 0, w - b, b)).resize((cw, b), Image.NEAREST), (b, 0))
        out.paste(img.crop((b, h - b, w - b, h)).resize((cw, b), Image.NEAREST), (b, target_h - b))
    if ch > 0:
        out.paste(img.crop((0, b, b, h - b)).resize((b, ch), Image.NEAREST), (0, b))
        out.paste(img.crop((w - b, b, w, h - b)).resize((b, ch), Image.NEAREST), (target_w - b, b))
    # center
    if cw > 0 and ch > 0:
        out.paste(img.crop((b, b, w - b, h - b)).resize((cw, ch), Image.NEAREST), (b, b))
    return out


def render_v56_audit_sheet(
    tooltips: Dict[str, Tuple[Image.Image, Image.Image]],
    hud_36: Image.Image,
    out_path: Path,
) -> None:
    W, H = 1600, 920
    sheet = Image.new("RGBA", (W, H), (16, 20, 28, 255))
    d = ImageDraw.Draw(sheet)

    # Top title
    v55.draw_px_text(sheet, 28, 18, "APEXSIONS RP V5.6 — 6 NINE-SLICE TOOLTIP FRAMES + 36-SLOT /HUD AUDIT", (255, 224, 96, 255), scale=2)

    # Left area: 6 tooltips stretched to realistic aspect ratio (2x crisp view) on mixed backdrop
    # Draw subtle sky-to-grass backdrop strip behind tooltips to test alpha contrast!
    d.rectangle([20, 56, 1080, H - 24], fill=(28, 42, 62, 255), outline=(66, 82, 112, 255))
    for y in range(57, H - 25):
        t = (y - 57) / (H - 82)
        bg_c = (int(44 + 18 * (1 - t)), int(74 + 34 * (1 - t)), int(102 - 38 * t), 255)
        d.line([(21, y), (1079, y)], fill=bg_c)
    v55.draw_px_text(sheet, 36, 70, "NINE-SLICE TOOLTIP STYLES (STRETCHED REAL 2X OVER SKY/WORLD BACKDROP)", (226, 240, 255, 255), scale=2)

    order = ["legendary", "mythic", "secret", "boss", "arcane", "royal"]
    for idx, key in enumerate(order):
        col = idx % 2
        row = idx // 2
        spec = TOOLTIP_SPECS[key]
        bg_img, fr_img = tooltips[key]
        tw, th = 232, 92  # base Minecraft pixel size -> drawn 2x = 464x184
        sb = stretch_nine_slice(bg_img, tw, th, 12)
        sf = stretch_nine_slice(fr_img, tw, th, 12)
        comp = Image.alpha_composite(sb, sf)
        # Render realistic sample text inside
        v55.draw_px_text(comp, 14, 15, spec["label"], spec["hi"], scale=1)
        v55.draw_px_text(comp, 14, 34, spec["sub"], (236, 242, 252, 255), scale=1)
        v55.draw_px_text(comp, 14, 52, spec["lore"], (186, 198, 218, 235), scale=1)
        v55.draw_px_text(comp, 14, 70, f"STYLE: APEXSIONS:{key.upper()}", spec["gem"], scale=1)
        comp_2x = comp.resize((tw * 2, th * 2), Image.NEAREST)
        x0 = 56 + col * 504
        y0 = 114 + row * 244
        sheet.alpha_composite(comp_2x, (x0, y0))
        v55.draw_px_text(sheet, x0 + 6, y0 - 18, f"apexsions:{key}", spec["hi"], scale=2)

    # Right area: Upgraded 36-slot /hud painted menu (2.5x nearest)
    d.rectangle([1104, 56, W - 20, H - 24], fill=(22, 26, 38, 255), outline=(86, 186, 238, 255))
    v55.draw_px_text(sheet, 1126, 70, "NEW 36-SLOT /HUD (U+E406)", (166, 238, 255, 255), scale=2)
    hud_crop = hud_36.crop((0, 0, 176, 186))
    hud_25 = hud_crop.resize((int(176 * 2.4), int(186 * 2.4)), Image.NEAREST)
    hx = 1104 + ((W - 20 - 1104) - hud_25.width) // 2
    sheet.alpha_composite(hud_25, (hx, 118))

    # Slot legend below /hud
    v55.draw_px_text(sheet, 1126, 594, "ROW 1 (SLOTS 10..16 · V5.5):", (142, 218, 255, 255), scale=2)
    v55.draw_px_text(sheet, 1126, 618, "KOMPAS JAM BANNER RP EMOJI MIN RESET", (212, 228, 244, 255), scale=1)
    v55.draw_px_text(sheet, 1126, 650, "ROW 2 (SLOTS 19..25 · V5.6):", (218, 166, 255, 255), scale=2)
    v55.draw_px_text(sheet, 1126, 674, "DMG3D TOAST COMBO MUSIK DLG INFO TUTUP", (212, 228, 244, 255), scale=1)
    v55.draw_px_text(sheet, 1126, 718, "ANTI-COLLISION GUARANTEES:", (255, 224, 96, 255), scale=2)
    v55.draw_px_text(sheet, 1126, 744, "1. CMD 9901 FILLER SKIPPED BY TOOLTIP", (184, 242, 198, 255), scale=1)
    v55.draw_px_text(sheet, 1126, 764, "2. MAX 2 TOASTS FIFO ABOVE SCOREBOARD", (184, 242, 198, 255), scale=1)
    v55.draw_px_text(sheet, 1126, 784, "3. EXACT 4-ROW VANILLA INV ALIGNMENT", (184, 242, 198, 255), scale=1)
    v55.draw_px_text(sheet, 1126, 804, "4. OGG VORBIS 22KHZ COMPACT STREAMING", (184, 242, 198, 255), scale=1)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.convert("RGB").save(out_path, quality=95)


def main() -> None:
    parser = argparse.ArgumentParser(description="Build Apexsions RP V5.6 Native Java RPG UX Layer")
    parser.add_argument("--delta-out", type=Path, required=True)
    parser.add_argument("--preview-out", type=Path)
    args = parser.parse_args()

    files: Dict[str, bytes] = {}
    tooltips_preview: Dict[str, Tuple[Image.Image, Image.Image]] = {}

    # 1. 6 Tooltip Styles
    mcmeta_bytes = make_nine_slice_mcmeta(100, 12)
    for key, spec in TOOLTIP_SPECS.items():
        bg = _build_tooltip_bg(spec, 100)
        fr = _build_tooltip_frame(spec, 100)
        tooltips_preview[key] = (bg, fr)
        base = f"assets/apexsions/textures/gui/sprites/tooltip/{key}"
        files[f"{base}_background.png"] = v55.img_to_png_bytes(bg)
        files[f"{base}_background.png.mcmeta"] = mcmeta_bytes
        files[f"{base}_frame.png"] = v55.img_to_png_bytes(fr)
        files[f"{base}_frame.png.mcmeta"] = mcmeta_bytes

    # 2. Upgraded 36-Slot `/hud` Menu (overwrites U+E406 texture path with zero codepoint drift)
    hud_36 = make_menu_hud_36()
    files["assets/apexsions/textures/font/ui_hud/ui/menu_hud_27.png"] = v55.img_to_png_bytes(hud_36)

    # 3. Synthesized Compact RPG Audio + sounds.json
    audio_files, sounds_json = build_audio_assets()
    audio_bytes = sum(len(v) for v in audio_files.values())
    files.update(audio_files)

    # 4. Write Delta ZIP
    args.delta_out.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(args.delta_out, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zf:
        for path, content in sorted(files.items()):
            zf.writestr(path, content)
        zf.writestr(
            "_v56_merge_manifest.json",
            json.dumps(
                {
                    "version": "5.6",
                    "tooltip_styles": list(TOOLTIP_SPECS.keys()),
                    "sound_events": list(sounds_json.keys()),
                    "audio_raw_bytes": audio_bytes,
                },
                indent=2,
            ).encode("utf-8"),
        )

    print(
        f"V5.6 delta written: {args.delta_out} "
        f"({args.delta_out.stat().st_size:,} bytes ZIP, {len(files)} assets, "
        f"audio={audio_bytes / 1024:.1f} KB, sounds={len(sounds_json)})"
    )
    for k, v in sorted(audio_files.items()):
        if k.endswith(".ogg"):
            print(f"  {k}: {len(v) / 1024:.1f} KB")

    if args.preview_out:
        render_v56_audit_sheet(tooltips_preview, hud_36, args.preview_out)
        print(f"V5.6 visual audit sheet written: {args.preview_out}")


if __name__ == "__main__":
    main()
