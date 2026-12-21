# HANDOFF.md — Apexsions Live State & Cross-Session Memory

> **Last Verified:** 2026-12-21 · **Primary Branch:** `main` · **Live Code Commit:** `b2ddec7d` (PR #21) · **Brand:** `Apexsions` (`The Peak Civilizations`)
> **Security Rule:** Zero secrets, passwords, or API tokens in this file. Live credentials live strictly on-demand in global skill `apexsions-ops`.

---

## 1. Live Production Baseline (All Verified Active)

| Layer | Live Artifact / Version | Verified Endpoint / Notes |
| :--- | :--- | :--- |
| **Game Server** | **Paper 26.3** (`java_25_graalvm`, `MAX_MEMORY=78`, `8000 MB`) on Raznar `3de1ccf2` (`GAME-GNL-SGP13`) | Join Java & Bedrock via **`apexsions.com`** (default ports `25565` / `19132`, Geyser `v2.12.2+` hybrid NetherNet + WebRTC). Boot verified **`Done (50.263s)!`**, `Geyser Done (4.257s)!`, `RAM 3553.9 MB`, `/plugins/update/` empty, **`0` errors** on all Apexsions/HMC/Oraxen/MM plugins. |
| **Resource Pack (Java V5.7)** | **`apexsions-rp-f6e9d8de.zip`** (`19,374,018 B`, SHA-1 `f6e9d8de6f27d98c15b3c0b73be7ba910d631268`, `5,405` files) | Hosted on Cloudflare Pages CDN **`https://pack.apexsions.com/apexsions-rp-f6e9d8de.zip`** (`HTTP 200`, SHA-1 verified); UUID `33751e41-cb09-4546-82d2-0ebfaddbca03`. Adds 6 curated `Cosmetics-Expansion` items (`7025`, `7026`, `7120..7123`), HMCCosmetics-calibrated head/wing transforms, `humanoid_baby` on all 4 armor JSONs, 12 armor PNGs resized to `256x128`, CMD `9901` invisible filler, `56` LittleRoom OGGs, `17` Apexsions OGGs, V5.5 `default.json` glyphs, and V5.6 6 tooltips + 36-slot `/hud`. |
| **9-Plugin Suite (V5.7 LIVE)** | **`main @ b2ddec7d`** (PR #21, `ApexsionsCore` `103/103` JUnit 5 PASS, `main` Run `50725475556` `success`) | `ApexsionsCore` (`24.55 MB`, `103` tests) hot-swapped with **`HMCCosmeticsBridge`** ACTIVE + Bedrock zero-paper filter + unified `/weapon` -> `MMOItems`. Sibling 8 plugins unchanged from V5.6 (`a906e848`, wired via `ApexsionsCoreProvider.get()`). |
| **Cosmetics Stack (V5.7)** | **`HMCCosmetics 2.9.3`** (`HMCCosmeticsRemapped-2.9.3.jar`) + **`HibiscusCommons 0.9.4`** (`v26_3_R1`) + **`Oraxen 1.222.1`** | **`65 Cosmetics Successfully Setup`** (`26` Wings/Capes `7001..7026`, `23` Heads `7101..7123`, `16` armor pieces via `oraxen:apex_armor_<set>_<slot>`), `1` Wardrobe (`lobby 0.5 -58.0 0.5`, `transition.enabled: false`), SQLite storage. Oraxen `pack.generation.generate: false` / `dispatch.send: false` (never overrides master RP). `/commands.yml` pins `/cosmetics` -> `apexsionscore:cosmetics`. Opsi 3 `CosmeticDisplayManager` remains auto-fallback. |
| **Native Java RPG UX (V5.6)** | **7-Zone `ScreenChoreographer`** (`ApexsionsCore`) | Includes `TooltipStyleManager` (6 ornate frames: `legendary`, `mythic`, `secret`, `boss`, `arcane`, `royal`; skips `HIDE_TOOLTIP` / CMD `9901`), `ActionBarArbiter` (`P4 > P3 > P2 > P1`), zero-disk `NativeToastManager` (FIFO max-2/2.5s anti-TAB-collision + Bedrock fallback), `NativeDialogManager` + `PacketEventsDialogSender` (Java `>=1.21.6`, single-use `/apexdialogcb`), `FloatingCombatTextManager` (cap 80), `CombatHudService`, `ServerLinksManager` (ESC Pause + `/links`), `ApexsionsAudioManager` (4-level ducking + `/music`), 11-flag `HudPreferenceStore`, 36-slot `/hud`, `/guide`, `/rules`, and `/ac toast|dialog|tooltip|bossbanner`. |
| **Third-Party RPG & 3D Stack** | **`MythicLib 1.7.1`** · **`MMOItems 6.10.1`** · **`MythicMobs`** · **`Oraxen 1.222.1`** · **`Vulcan 2.9.7.30`** · **`BetterModel`** · **`PacketEvents 2.15.0`** | **51/51 MMOItems weapons** mapped in `LegendaryWeaponManager.MMOITEMS_MAP` with **zero duplicate combat skills** (`42` unique Primary + `43` unique `SHIFT_RIGHT_CLICK` + `4` distinct Tool utilities); **`[MythicMobs] ✓ Loaded 171 skills.`** (`+43` new `Apx_*` skills, `94` MythicLib skills, `0` unknown-skill errors); **6 World Bosses** wired to `/ac bossbanner` on `~onSpawn`; `MythicLib/indicators.yml` `damage_indicators.enabled: false`. |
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
