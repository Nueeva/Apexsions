# HANDOFF.md — Apexsions Live State & Cross-Session Memory

> **Last Verified:** 2026-12-15 · **Primary Branch:** `main` · **Brand:** `Apexsions` (`The Peak Civilizations`)
> **Security Rule:** Zero secrets, passwords, or API tokens in this file. Live credentials live strictly on-demand in global skill `apexsions-ops`.

---

## 1. Live Production Baseline (All Verified Active)

| Layer | Live Artifact / Version | Verified Endpoint / Notes |
| :--- | :--- | :--- |
| **Game Server** | **Paper 26.3** (`java_25_graalvm`, `MAX_MEMORY=78`, `8000 MB`) on Raznar `3de1ccf2` | Join Java & Bedrock via single domain **`apexsions.com`** (default ports `25565` / `19132`, Geyser `v2.12.2-b1333` hybrid NetherNet). Boot verified `Done (47.671s)!`, `/plugins/update/` empty, `0` plugin errors. |
| **Resource Pack (Java V5.1)** | **`apexsions-rp-054e8a2f.zip`** (`16,260,576 B`, SHA-1 `054e8a2fa99735187b7de5c8ae9e47fec05188e5`, `4,822` entries, `3,679` JSONs, `0` errors) | Hosted on `https://web.apexsions.com/pack/apexsions-rp-054e8a2f.zip` (`HTTP HEAD 200`); `resource-pack-id=7c0251a2-2546-41a3-a706-9cb95bdfb429`. ALL V5 textures live under `assets/apexsions/textures/item/` for Minecraft `1.21.11 / 26.1 / 26.2+` `atlases/items.json`; all 45 geometry/UV/rotation anomalies sanitized (`183` models, `77` `.mcmeta`, `0` errors). |
| **Bedrock 3D Boss Bridge** | **`GeyserModelEngine 1.0.10`** + **`GeyserUtils 1.0-SNAPSHOT`** + **`GeyserModelEngineExtension 1.0.10`** + `generated_pack.zip` (`465,644 B`) | Auto-hooked `BetterModel` (`Using BetterModel handler!`) + `Floodgate` + `PacketEvents 2.15.0`. All **6** converted LittleRoom `.bbmodel` rigs (`oathbreaker`, `oathbreaker_minion`, `oathbreaker_slashfx`, `oathbreaker_ghostsword`, `crownsplitter`, `crownsplitter_groundbreak`) registered in GeyserUtils (`Defined 6 entities`) & packed into `generated_pack.zip` (`auto-load: true`). `scripts/convert_bbmodel_to_geyser.py` reusable for future `.bbmodel` bosses. |
| **Bedrock UI, TAB & Badges** | **Per-Viewer Adaptive Badges** (`ApexsionsCore` + `ApexsionsChat` + `ApexsionsFishing` + `ApexsionsEconomy` + `TAB 6.2.1`) | Java RP viewers see crisp `9px` bitmap rank badges (including on Bedrock players in TAB via `%rel_apexsions_rank_glyph%`); Bedrock viewers see styled MiniMessage rank pills (`[ANCESTOR]`, `[Wanderer]`) & clean text nameplates (`Apexsions-Bedrock-RP.mcpack` removed from `/plugins/Geyser-Spigot/packs/`). Full per-viewer rank badges live across `/vanish`, `/ac info`, `/profile`, `/kingdom top`, `/kingdom setking`, `/level`, bounties, vote party, death messages, chat hover, `/realname`, `/mail`, quiz, fishing rare catches, derby, `/fish top`, and `/baltop`. |
| **BetterModel + MythicMobs** | **BetterModel `3.9.0-SNAPSHOT-563`** (`V26_R3`, `381ms`) + **MythicMobs `5.14`** (`52 skills`, `14 items`, **`0` errors**) | 6 World Bosses live (`Oathbreaker` Lv.95, `CrownSplitter` Lv.100 with Bedrock-safe `✦` BossBar icon, + 4 Kingdom World Bosses). Live smoke spawn & clean removal verified (`0` exceptions). |
| **Plugin Suite (`main`)** | **`main @ 20792268`** (PR #9 merged, Cloud CI Run #64 **135/135 JUnit 5 PASS**) | `ApexsionsCore` (`71/71`), `ApexsionsEconomy` (`3/3`), `ApexsionsChat` (`20/20`), `ApexsionsFishing` (`41/41`), `ApexsionsCustomEnchants` compiled; all 4 changed JARs hot-swapped live on Raznar. |
| **Lobby NPCs & DiscordSRV** | **`Citizens` (`3 NPCs` loaded)** + **`DiscordSRV v1.30.5`** (JDA active) | 3 Lobby NPCs active; Discord `https://discord.gg/4HzntXKYXg` receives live World Boss, Vote Party, and rare-catch alerts. |
| **Webstore (Azuriom)** | Live on Nevacloud Jakarta 02 VPS `160.19.166.100` (`HTTP 200`) | 4 live categories (`rank-donatur`, `battlepass`, `diamond`, `crate-kosmetik`), **WhatsApp Order Routing** live, **`QRIS_ENABLED=false`** (scaffold in `Website/config/services.php` + `docs/QRIS_PAYMENT_SETUP.md`). |

---

## 2. Locked Operator Decisions (Do NOT Undo in New Chats)

1. **QRIS stays disabled** until the operator registers a merchant account (Tripay / Midtrans / Pakasir). Keep WhatsApp Order Routing untouched.
2. **Rank Display Hygiene:** Do not display raw rank weights (`10..100`) on public web pages; keep public leaderboard strictly 2 tables (Level/EXP & Rupiah — never BattlePass). Keep Bedrock viewers on clean styled MiniMessage rank pills (do NOT re-upload oversized `1024x1024` `glyph_E1.png` packs to Geyser).
3. **Minecraft `26.1+` Texture Atlas Invariant:** Every custom Java item/weapon/cosmetic/VFX texture MUST live under `assets/apexsions/textures/item/...` so `atlases/items.json` stitches it cleanly (never `textures/cosmetics/` or `textures/vfx/` directly).
4. **Fishing Balance:** Auto-Trash Junk is free for all players; Auto-Sell on Overflow is `Sovereign+` (`apexsions.fishing.autosell.overflow`, `default: false`) and always protects `LEGENDARY`/`SECRET` catches; `item-stacking.show-single: false` stays off so dropped 3D fish stay visually crisp.
5. **Cloud-First & Safe Restart:** Always compile/test via GitHub Actions (`.github/workflows/build.yml`), never run full multi-plugin Maven builds locally, and always check live SLP player count (`51.79.163.165:25089`) before restarting Raznar.
6. **Untracked Local Folders:** Leave `.impeccable/`, `.wrangler/`, `ai-startup-landing/`, and `temp.bin` untouched unless explicitly requested.

---

## 3. Open Optional Next Steps

- [ ] **In-Game Visual Playtest (Java + Bedrock):** Rejoin on Java (downloads `apexsions-rp-054e8a2f.zip`) and Bedrock (downloads `GeyserModelEngine` `generated_pack.zip`) to verify V5 cosmetics/weapons, TAB/scoreboard/chat/command badges, and 3D animated `Oathbreaker` / `CrownSplitter` bosses on Bedrock.
- [ ] **MythicMobs Scheduled Spawners (Optional):** Convert manual `/mm mobs spawn <BossID> 1` into timed MythicMobs spawners once arena coordinates in each kingdom are chosen.
- [ ] **Short-Form Promo (TikTok / Reels / Shorts):** Record 20–25s showcase featuring 3D cosmetics/weapons + Fishing 3D + `Oathbreaker`/`CrownSplitter` cross-play boss fight + single IP `apexsions.com`.
- [ ] **QRIS Activation (Later):** Follow `docs/QRIS_PAYMENT_SETUP.md` once merchant credentials are ready.

---

## 4. Starting a Fresh Chat Without Amnesia

1. **`agy-memory` Project Blackboard** auto-loads into every new chat in this workspace (`board_read` / `board_post`).
2. Read **`GEMINI.md`** (contract) + this **`HANDOFF.md`** (live state) — no need to replay old chat transcripts unless digging into a specific past error (`search_sessions`).
3. After any major deploy or decision in a future chat, update both **`HANDOFF.md`** and the **`agy-memory`** Project Blackboard before closing the session.
