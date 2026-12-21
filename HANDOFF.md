# HANDOFF.md — Apexsions Live State & Cross-Session Memory

> **Last Verified:** 2026-12-21 · **Primary Branch:** `main` · **Live Code Commit:** `3e649ca3` (PR #23 + PR #24) · **Brand:** `Apexsions` (`The Peak Civilizations`)
> **Security Rule:** Zero secrets, passwords, or API tokens in this file. Live credentials live strictly on-demand in global skill `apexsions-ops`.

---

## 1. Live Production Baseline (All Verified Active)

| Layer | Live Artifact / Version | Verified Endpoint / Notes |
| :--- | :--- | :--- |
| **Game Server** | **Paper 26.3** (`java_25_graalvm`, `MAX_MEMORY=78`, `8000 MB`) on Raznar `3de1ccf2` (`GAME-GNL-SGP13`) | Join Java & Bedrock via **`apexsions.com`** (default ports `25565` / `19132`, Geyser `v2.12.2+` hybrid NetherNet + WebRTC). Boot verified **`Done (50.440s)!`**, `Geyser Done (3.881s)!`, `RAM 3536.8 MB`, `/plugins/update/` empty, **`0` errors** on all 9 Apexsions, HMCCosmetics, BetterModel, Oraxen & MythicMobs plugins (only pre-existing `[Essentials]` 26.3 banner). |
| **Resource Pack (Java V5.8)** | **`apexsions-rp-fb0546d3.zip`** (`20,469,102 B`, `19.52 MB`, SHA-1 `fb0546d3363ca3e4f2aaaa5f21a917d7a7c6c110`, `5,821` files) | Hosted on Cloudflare Pages CDN **`https://pack.apexsions.com/apexsions-rp-fb0546d3.zip`** (`HTTP 200`, CF cache purged, SHA-1 verified); UUID `432d0fd7-13a9-4a43-b1bb-83ca023b2ec9`. Built via `scripts/build_v58_phase3_layer.py`. Adds **18 BetterModel 3.9 rigs** (`3,149` zipped files), **Soul Knight** 2-phase boss & weapons (`5085..5086`), **Forgotten Terrors** mobs, **CrateKeys** 3D models (`8011..8013`), **2 painted BattlePass frames** (`U+E40D`/`U+E40E`) + **8 Jeqo icons** (`9910..9917`), **13 verified visible `kingdom_hud_v1` vanilla sprites** (zero blank HappyHUD hides/shaders), and **11 bold outlined `beautiful_ranks`-styled official Apexsions rank badges** (`U+E101..U+E10B`). Retains all V5.7/V5.6 assets. |
| **9-Plugin Suite (V5.8 LIVE)** | **`main @ 3e649ca3`** (PR #23 `c4b7c32f` + PR #24 `3e649ca3`, CI `50732296111` `success`) | `ApexsionsCore` (`103/103` tests, `53` weapons, BP frames `U+E40D`/`U+E40E`, `HMCCosmeticsBridge` ACTIVE), `ApexsionsBattlepass` (`5/5` tests, painted rewards/quests menus + Jeqo icons `9910..9917`), `ApexsionsCrates` (`nightcore 2.16.7` `AdaptedItemCodec` migration, **`6` keys**, **`6` crates**, **`6` shop entries**, **`7` rarities**, **`8` openings**, `481 ms`, `0` warnings/errors), `ApexsionsEconomy` (`3/3` tests). Remaining 5 plugins wired via `ApexsionsCoreProvider.get()`. |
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

- [ ] **Java `1.21.6–26.4+` In-Game Playtest (V5.8):** Rejoin to auto-download RP V5.8 (`432d0fd7-13a9-4a43-b1bb-83ca023b2ec9`); test `/mm mobs spawn toro_knight_horse 1`, `corrupted_brute`, `corrupted_prowler`, `corrupted_puker`; inspect `/weapon` (`SOULKNIGHT_SWORD` `5085`, `SOULKNIGHT_SPEAR` `5086` + 4 skills); check `/bp` painted dark-obsidian/gold frames (`U+E40D`/`U+E40E`) & Jeqo icons (`9910..9917`); test `/crates` & `/crateshop` & 3D keys (`vote`, `common`, `rare`, `epic`, `legendary`, `mythic` CMDs `8011/4002/8001/8003/8012/8013`); check `/cosmetics` (HMCCosmetics + Wardrobe slot 49) and 11 new `beautiful_ranks`-styled rank badges + 13 `kingdom_hud_v1` vanilla sprites.
- [ ] **Bedrock / Geyser Playtest:** Confirm zero kicks, zero floating `PAPER` items on Java players wearing cosmetics, clean vanilla GUIs on `/bp` & `/crates`, and readable rank pills.
- [ ] **Optional Content Upgrades:** Place physical Crate chests in lobby & link with `/crates` link tool; swap synthesized `.ogg` loops under `assets/apexsions/sounds/music/` with custom tracks; activate QRIS via `docs/QRIS_PAYMENT_SETUP.md` when merchant credentials exist.

---

## 4. Starting a Fresh Chat Without Amnesia

1. **`agy-memory` Project Blackboard** auto-loads into every new chat in this workspace (`board_read` / `board_post`).
2. Read **`GEMINI.md`** (contract) + this **`HANDOFF.md`** (live state) — only call `search_sessions` when investigating specific past errors or decisions.
3. After any major deploy or decision in a future chat, update both **`HANDOFF.md`** and the **`agy-memory`** Project Blackboard before closing the session.
