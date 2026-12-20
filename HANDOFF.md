# HANDOFF.md — Apexsions Live State & Cross-Session Memory

> **Last Verified:** 2026-12-20 · **Primary Branch:** `main` · **Live Code Commit:** `a906e848` (PR #19) · **Brand:** `Apexsions` (`The Peak Civilizations`)
> **Security Rule:** Zero secrets, passwords, or API tokens in this file. Live credentials live strictly on-demand in global skill `apexsions-ops`.

---

## 1. Live Production Baseline (All Verified Active)

| Layer | Live Artifact / Version | Verified Endpoint / Notes |
| :--- | :--- | :--- |
| **Game Server** | **Paper 26.3** (`java_25_graalvm`, `MAX_MEMORY=78`, `8000 MB`) on Raznar `3de1ccf2` (`GAME-GNL-SGP13`) | Join Java & Bedrock via **`apexsions.com`** (default ports `25565` / `19132`, Geyser `v2.12.2+` hybrid NetherNet + WebRTC). Boot verified **`Done (51.416s)!`**, `Geyser Done (4.342s)!`, `RAM 3593.3 MB`, `/plugins/update/` empty, **`0` error/exception lines**. |
| **Resource Pack (Java V5.6)** | **`apexsions-rp-55f7bd90.zip`** (`19,520,269 B`, SHA-1 `55f7bd900714cd8aa99f53bb91eb5e0a6513f04d`, `5,379` files) | Hosted on `https://web.apexsions.com/pack/apexsions-rp-55f7bd90.zip` (`HTTP 200`); UUID `dfc6a329-b764-4c23-a7e6-18ee8411b5ae`. Includes **`56` `ui_hud` providers**, **`72` `paper.json` entries**, **`14` synthesized OGG Vorbis SFX/BGM tracks** (9 mono SFX + 5 stereo loops), 6 nine-slice `minecraft:tooltip_style` frames, and upgraded 36-slot `/hud` painted frame (`U+E406`). Built via `scripts/build_resource_pack.py` + `build_ui_hud_v55_layer.py` + `build_ui_hud_v56_layer.py`. |
| **9-Plugin Suite (V5.6 LIVE)** | **`main @ a906e848`** (PR #19, Cloud CI Run #94/#95 **`201/201` JUnit 5 PASS**) | `ApexsionsCore` (`24.54 MB`, `102` tests), `ApexsionsFishing` (`415 KB`, `50` tests), `ApexsionsChat` (`17.07 MB`, `23` tests), `ApexsionsShop` (`27.79 MB`, `12` tests), `ApexsionsMedia` (`27.62 MB`, `6` tests), `ApexsionsBattlepass` (`14.70 MB` slimmed via `<scope>provided</scope>`, `5` tests), `ApexsionsEconomy` (`27.65 MB`, `3` tests), `ApexsionsCustomEnchants` (`28.01 MB`), `ApexsionsCrates` (`635 KB`). All 8 sibling plugins wired via `ApexsionsCoreProvider.get()` (zero `PacketEvents` coupling outside `Core`). |
| **Native Java RPG UX (V5.6)** | **7-Zone `ScreenChoreographer`** (`ApexsionsCore`) | Includes `TooltipStyleManager` (6 ornate frames: `legendary`, `mythic`, `secret`, `boss`, `arcane`, `royal`; skips `HIDE_TOOLTIP` / CMD `9901`), `ActionBarArbiter` (`P4 > P3 > P2 > P1`), zero-disk `NativeToastManager` (FIFO max-2/2.5s anti-TAB-collision + Bedrock fallback), `NativeDialogManager` + `PacketEventsDialogSender` (Java `>=1.21.6`, single-use `/apexdialogcb`), `FloatingCombatTextManager` (cap 80), `CombatHudService`, `ServerLinksManager` (ESC Pause + `/links`), `ApexsionsAudioManager` (4-level ducking + `/music`), 11-flag `HudPreferenceStore`, 36-slot `/hud`, `/guide`, `/rules`, and `/ac toast|dialog|tooltip|bossbanner`. |
| **Third-Party RPG & 3D Stack** | **`MythicLib 1.7.1`** · **`MMOItems 6.10.1`** · **`MythicMobs`** · **`Oraxen 1.222.1`** · **`Vulcan 2.9.7.30`** · **`BetterModel`** · **`PacketEvents 2.15.0`** | **51 unique 3D weapons & skills** with Brutal Legends 3D basic-attack slash VFX; **`128` MythicMobs skills loaded** (`0` errors); **6 World Bosses** wired to `/ac bossbanner` on `~onSpawn`; `MythicLib/indicators.yml` set to `damage_indicators.enabled: false` (replaced cleanly by `FloatingCombatTextManager`). |
| **Bedrock 3D Boss Bridge** | **`GeyserModelEngine 1.0.10`** + **`GeyserUtils`** + `generated_pack.zip` | 6 converted LittleRoom `.bbmodel` rigs (`oathbreaker*`, `crownsplitter*`) via `scripts/convert_bbmodel_to_geyser.py`. Per-viewer adaptive badges (`%rel_apexsions_rank_glyph%`): `9px` bitmap for Java RP viewers, clean MiniMessage rank pills for Bedrock. |
| **Lobby NPCs, TAB & DiscordSRV** | **`Citizens` (`3 NPCs`)** + **`TAB 6.2.1`** + **`DiscordSRV v1.30.5`** | TAB `bossbar.enabled: false`, scoreboard currency micro-icons (`%apexsions_icon_rupiah/diamond/entropy%`) + `ENTROPY` row (15 lines Java/Bedrock). Discord `https://discord.gg/4HzntXKYXg` receives World Boss, Vote Party & rare-catch alerts. |
| **Webstore (Azuriom)** | Live on Nevacloud Jakarta 02 VPS `160.19.166.100` (`HTTP 200`, synced at `0b0d5fd6`) | 4 live categories (`rank-donatur`, `battlepass`, `diamond`, `crate-kosmetik`), **WhatsApp Order Routing** live, **`QRIS_ENABLED=false`** (scaffold in `Website/config/services.php` + `docs/QRIS_PAYMENT_SETUP.md`). |
| **Knowledge Graph** | `graphify-out/` (`17,838` nodes, `56,949` edges) | Updated `2026-12-20` (local AST-only, gitignored). |

---

## 2. Locked Operator Decisions (Do NOT Undo in New Chats)

1. **QRIS stays disabled** until the operator registers a merchant account (Tripay / Midtrans / Pakasir). Keep WhatsApp Order Routing untouched.
2. **Rank Display Hygiene:** Do not display raw rank weights (`10..100`) on public web pages; keep public leaderboard strictly 2 tables (Level/EXP & Rupiah — never BattlePass). Keep Bedrock viewers on clean styled MiniMessage rank pills (do NOT re-upload oversized `1024x1024` `glyph_E1.png` packs to Geyser).
3. **Minecraft `26.1+` Texture Atlas Invariant:** Every custom Java item/weapon/cosmetic/VFX texture MUST live under `assets/apexsions/textures/item/...` so `atlases/items.json` stitches it cleanly.
4. **Fishing Balance:** Auto-Trash Junk is free for all players; Auto-Sell on Overflow is `Sovereign+` (`apexsions.fishing.autosell.overflow`, `default: false`) and always protects `LEGENDARY`/`SECRET` catches; `item-stacking.show-single: false` stays off so dropped 3D fish stay crisp.
5. **Cloud-First & Safe Restart:** Always compile/test via GitHub Actions (`.github/workflows/build.yml`), never run full multi-plugin Maven builds locally, and always check live SLP player count (`51.79.163.165:25089`) before restarting Raznar.
6. **Zero `PacketEvents` Outside Core & Invisible Fillers:** All 8 sibling plugins MUST call `ApexsionsCoreProvider.get()` for V5.6 UX hooks. Painted-menu fillers (`PAPER` CMD `9901` / `HIDE_TOOLTIP`) MUST never receive `tooltip_style`.
7. **Untracked Local Folders:** Leave `.impeccable/`, `.wrangler/`, `ai-startup-landing/`, and `temp.bin` untouched unless explicitly requested.

---

## 3. Open Next Steps (Playtest & Optional Backlog)

- [ ] **Java `1.21.6–26.4+` In-Game Playtest:** Rejoin to download RP V5.6 (`dfc6a329-b764-4c23-a7e6-18ee8411b5ae`); check `ESC -> Server Links` (`/links`), 36-slot `/hud` (11 toggles + Reset + `/music off|on`), 6 tooltip frames on rarity items vs invisible CMD `9901` fillers, 3D floating damage numbers (no duplicate gray MythicLib text) + Combo `● ● ●` across 51 weapons, native dialogs (`/kingdom`, `/ah`, `/bp`, `/guide`, `/rules`, `/ac toast|dialog|tooltip`), World Boss spawn choreography (`/mm mobs spawn crownsplitter 1`), and Ultimate Fusion Fishing minigame lock/flush + Legendary/Secret 3D catch text.
- [ ] **Bedrock / Geyser Playtest:** Verify zero kicks, clean 3D damage numbers, and graceful chat/chest-GUI fallbacks for Toasts & Dialogs.
- [ ] **Optional Content Upgrades:** Swap synthesized `.ogg` loops under `assets/apexsions/sounds/music/` with custom tracks; wire Boss Drop Tables (`CrownSplitter`, `Oathbreaker`) to MMOItems 3D weapons; wire 3D Crate Key CMDs (`8001..8004`) into `ApexsionsCrates`; activate QRIS via `docs/QRIS_PAYMENT_SETUP.md` when merchant credentials exist.

---

## 4. Starting a Fresh Chat Without Amnesia

1. **`agy-memory` Project Blackboard** auto-loads into every new chat in this workspace (`board_read` / `board_post`).
2. Read **`GEMINI.md`** (contract) + this **`HANDOFF.md`** (live state) — only call `search_sessions` when investigating specific past errors or decisions.
3. After any major deploy or decision in a future chat, update both **`HANDOFF.md`** and the **`agy-memory`** Project Blackboard before closing the session.
