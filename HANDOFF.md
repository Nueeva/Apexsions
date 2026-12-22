# HANDOFF.md — Apexsions Live State & Cross-Session Memory

> **Last Verified:** 2026-12-22 · **Primary Branch:** `main` · **Live Code Commit:** `7e1f171f` (PR #27 + PR #28) · **Brand:** `Apexsions` (`The Peak Civilizations`)
> **Security Rule:** Zero secrets, passwords, or API tokens in this file. Live credentials live strictly on-demand in global skill `apexsions-ops`.

---

## 1. Live Production Baseline (All Verified Active)

| Layer | Live Artifact / Version | Verified Endpoint / Notes |
| :--- | :--- | :--- |
| **Game Server** | **Paper 26.3** (`java_25_graalvm`, `MAX_MEMORY=78`, `8000 MB`) on Raznar `3de1ccf2` (`GAME-GNL-SGP13`) | Join Java & Bedrock via **`apexsions.com`** (default ports `25565` / `19132`, Geyser `v2.12.2+` hybrid NetherNet + WebRTC). Boot verified **`Done (52.315s)!`**, `Geyser Done (4.625s)!`, `RAM 3547.9 MB`, `/plugins/update/` empty, **`0` errors** on all 9 Apexsions, HMCCosmetics, BetterModel, Oraxen & MythicMobs plugins. |
| **Resource Pack (Java V5.9)** | **`apexsions-rp-56d1df33.zip`** (`20,537,717 B`, `19.59 MB`, SHA-1 `56d1df33c02c342dab1488205ced6145ce5b8f67`, `5,899` files) | Hosted on Cloudflare Pages CDN **`https://pack.apexsions.com/apexsions-rp-56d1df33.zip`** (`HTTP 200`, SHA-1 verified); UUID `977565e1-e4b3-470b-9ceb-55347914295b`. Built via `scripts/build_v59_fishing_layer.py`. Adds **V5.9 Ultimate Fishing**: Lava/Void HUD + pulse frames + Rainbow bar + QTE `DIRECTION_DANCE` frame (`U+E343`, `127px`) + 16 3D keys (`U+E350..E35F`) + hearts (`U+E360..E361`), ASCII space fix in `fishing_hud.json`, **5 painted Fishing menus (`U+E450..E454`, clear of `U+E440..E44F` emojis)**, and **17 dual-format item models** (Lava `3037..3042`, Void `3043..3048`, Chum `2005..2007`, Fishfinder `2201`, Fish Trap `2202`). **All 11 official V5.7 rank badges (`U+E101..U+E10B`) preserved unmodified (11/11 byte-identical SHA-256).** |
| **9-Plugin Suite (V5.9 LIVE)** | **`main @ 7e1f171f`** (PR #27 `4d40a994` + PR #28 `7e1f171f`, CI `51013522639` `success`) | `ApexsionsCore` (`103/103` tests, `540 ms`, menu slots `U+E450..E454`, `53` weapons, `HMCCosmeticsBridge` ACTIVE), `ApexsionsFishing` (`61/61` tests, **`48 spesies ikan`** synced live in `loot.yml`, `9` sampah, `6` harta karun, `10` augments, Mode 4 QTE `PlayerInputEvent`, Lava/Void/Multi-Bobber, Spots, Sea Creatures, Leap, 6 Entropy Skills, Prime `1.5x` & Deliveries, Fishfinder + Angler Armor Set, lazy Fish Trap, Fishing Totem, 5-mode Derby, 5 painted GUIs), `ApexsionsBattlepass` (`5/5` tests), `ApexsionsCrates` (`nightcore 2.16.7`, `585 ms`), `ApexsionsEconomy` (`3/3` tests). |
| **Crates Ecosystem (V5.8)** | **`ApexsionsCrates 1.0.0`** + **`nightcore 2.16.7`** (paper-bridge 26.3) | `6` migrated 3D `TRIPWIRE_HOOK` keys (`vote` `8011`, `common` `4002`, `rare` `8001`, `epic` `8003`, `legendary` `8012`, `mythic` `8013`) & `6` crates. `nightcore` item providers registered: `vanilla`, `mmoitems`, `oraxen`. Fixed `mythic.yml` (`Rarity: secret` -> `mythic`) & `common.yml` (`rubber_duck` -> `golden_duck`). |
| **Cosmetics Stack (V5.7)** | **`HMCCosmetics 2.9.3`** (`HMCCosmeticsRemapped-2.9.3.jar`) + **`HibiscusCommons 0.9.4`** (`v26_3_R1`) + **`Oraxen 1.222.1`** | **`65 Cosmetics Successfully Setup`** (`26` Wings/Capes `7001..7026`, `23` Heads `7101..7123`, `16` armor pieces via `oraxen:apex_armor_<set>_<slot>`), `1` Wardrobe (`lobby 0.5 -58.0 0.5`, `transition.enabled: false`), SQLite storage. Oraxen `pack.generation.generate: false` / `dispatch.send: false` (never overrides master RP). `/commands.yml` pins `/cosmetics` -> `apexsionscore:cosmetics`. Opsi 3 `CosmeticDisplayManager` remains auto-fallback. |
| **Native Java RPG UX (V5.6)** | **7-Zone `ScreenChoreographer`** (`ApexsionsCore`) | Includes `TooltipStyleManager` (6 ornate frames: `legendary`, `mythic`, `secret`, `boss`, `arcane`, `royal`; skips `HIDE_TOOLTIP` / CMD `9901`), `ActionBarArbiter` (`P4 > P3 > P2 > P1`), zero-disk `NativeToastManager` (FIFO max-2/2.5s anti-TAB-collision + Bedrock fallback), `NativeDialogManager` + `PacketEventsDialogSender` (Java `>=1.21.6`, single-use `/apexdialogcb`), `FloatingCombatTextManager` (cap 80), `CombatHudService`, `ServerLinksManager` (ESC Pause + `/links`), `ApexsionsAudioManager` (4-level ducking + `/music`), 11-flag `HudPreferenceStore`, 36-slot `/hud`, `/guide`, `/rules`, and `/ac toast|dialog|tooltip|bossbanner`. |
| **Third-Party RPG & 3D Stack** | **`MythicLib 1.7.1`** · **`MMOItems 6.10.1`** · **`MythicMobs 5.14.0`** · **`BetterModel 3.9.0-563`** · **`Oraxen 1.222.1`** · **`Vulcan 2.9.7.30`** · **`PacketEvents 2.15.0`** | **53/53 MMOItems weapons** (incl. `SOULKNIGHT_SWORD` `5085`, `SOULKNIGHT_SPEAR` `5086`) with **zero duplicate combat skills**; **`[MythicMobs] ✓ Loaded 49 mobs.`** (`+8`: Soul Knight 2-phase + Forgotten Terrors mobs) & **`✓ Loaded 193 skills.`** (`+22`, `0` unknown-skill errors); **`[BetterModel] Plugin is loaded. (471 ms)`** (`18` models loaded successfully). `MythicLib/indicators.yml` `damage_indicators.enabled: false`. |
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

- [ ] **Java `1.21.6–26.4+` In-Game Playtest (V5.9 Ultimate Fishing + V5.8):** Rejoin to auto-download RP V5.9 (`977565e1-e4b3-470b-9ceb-55347914295b`); test painted `/fish` (`U+E450`), `/fish skills` (`U+E451`), `/fish delivery` (`U+E452`), `/fish gear` (`U+E453`), `/fish trap` (`U+E454`), `/fish bait` (Chum Baits `2005..2007`), `/fish totem`, `/fish chum give <player> lucky_chum 2`, `/fish derby start 10 BIGGEST_FISH`, Lava/Void casting + QTE `DIRECTION_DANCE` WASD + `Fishfinder` right-click Notice Dialog + `Fish Trap` placement; confirm V5.7 rank badges (`U+E101..U+E10B`) and emojis (`U+E440..U+E44F`) remain intact.
- [ ] **Bedrock / Geyser Playtest:** Confirm zero kicks, clean glass GUIs on `/fish*`, zero PUA/WASD QTE on Bedrock fishing, zero floating `PAPER` items on Java players wearing cosmetics, and readable rank pills.
- [ ] **Optional Content Upgrades:** Place physical Crate chests in lobby & link with `/crates` link tool; swap synthesized `.ogg` loops under `assets/apexsions/sounds/music/` with custom tracks; activate QRIS via `docs/QRIS_PAYMENT_SETUP.md` when merchant credentials exist.

---

## 4. Starting a Fresh Chat Without Amnesia

1. **`agy-memory` Project Blackboard** auto-loads into every new chat in this workspace (`board_read` / `board_post`).
2. Read **`GEMINI.md`** (contract) + this **`HANDOFF.md`** (live state) — only call `search_sessions` when investigating specific past errors or decisions.
3. After any major deploy or decision in a future chat, update both **`HANDOFF.md`** and the **`agy-memory`** Project Blackboard before closing the session.
