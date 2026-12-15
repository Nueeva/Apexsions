# HANDOFF.md — Apexsions Live State & Cross-Session Memory

> **Last Verified:** 2026-12-15 · **Primary Branch:** `main` · **Brand:** `Apexsions` (`The Peak Civilizations`)
> **Security Rule:** Zero secrets, passwords, or API tokens in this file. Live credentials live strictly on-demand in global skill `apexsions-ops`.

---

## 1. Live Production Baseline (All Verified Active)

| Layer | Live Artifact / Version | Verified Endpoint / Notes |
| :--- | :--- | :--- |
| **Game Server** | **Paper 26.3** (`java_25_graalvm`, `MAX_MEMORY=78`, `8000 MB`) on Raznar `3de1ccf2` | Join Java & Bedrock via single domain **`apexsions.com`** (default ports `25565` / `19132`, Geyser `v2.12.2+` hybrid NetherNet) |
| **Resource Pack** | **RP v5 Master**: `apexsions-rp-69e146f2.zip` (`16,257,440 B`, SHA-1 `69e146f292483e043510302e5d18e18fe5fe24fd`, `4,822` entries, `0` JSON errors) | Hosted on `https://web.apexsions.com/pack/apexsions-rp-69e146f2.zip` (`HTTP HEAD 200`); merges Stellarity (`1,197` files) + BetterModel Bosses (`2,812` files) + Apexsions V5 (`546` files, `206` `.ogg` sounds): 36 Pixel VFX (`CMD 6001–6036`), 46+ 3D Cosmetics (`CMD 7001–7210`), 31 Legendary/Evo Weapons (`CMD 5001–5054`), 7 Fisch/Galaxy 3D rods (`CMD 1001–1007`), 10 bobbers, 36 fish, 3 Native `1.21.4+` Armor Skins, compact `9px` badges |
| **BetterModel + MythicMobs** | **BetterModel `3.9.0-SNAPSHOT-563`** (Paper `26.3.0`, NMS `V26_R3`) + **MythicMobs `5.14`** (`39 mobs`, `52 skills`, `14 items`, **`0` warnings/errors**) | 6 World Bosses live: LittleRoom **`Oathbreaker` (Lv.95)** & **`CrownSplitter` (Lv.100)** with full `.bbmodel` 3D rigs/animations/SFX + 4 upgraded Kingdom World Bosses (`ZenitharStormGolem`, `SolterraSolarWarden`, `SylvamoorElderWarden`, `AbyssalLeviathanBoss`). Backed up in `Minecraft/server-configs/{BetterModel,MythicMobs}/` |
| **`ApexsionsCore` / `Fishing` / `Crates` V5 Code** | Ready on PR branch **`feat/vfx-weapons-cosmetics-bosses`** (merge/push to `main` triggers auto Cloud CI -> Raznar `/plugins/update/`) | Adds `VfxDisplayManager` (4-layer pixel VFX), `LegendaryWeaponManager` (31 weapons, combo 1-2-3, skills, `/weapon evolve`), `CosmeticDisplayManager` (Paper 26.3 safe 3D Wings/Head + Native `1.21.4+` Armor Skins, 0 `addPassenger`), Tier-7 `Galaxy Astral Rod` (`CMD 1007`), Fishing/Level-Up/Vote-Party/Crate Jackpot VFX hooks |
| **DiscordSRV** | Live & connected (`v1.30.5`, JDA WebSocket ready) | Official Discord `https://discord.gg/4HzntXKYXg`; auto-posts Vote Party, World Bosses, and `SECRET`/`LEGENDARY` fishing catches to `"global"` channel |
| **Webstore (Azuriom)** | Live on Nevacloud Jakarta 02 VPS `160.19.166.100` (`HTTP 200`) | 4 live categories: `rank-donatur` (synced `Auto-Sell saat Penuh` perk & matrix), `battlepass`, `diamond` (includes Global Fishing Surge 15m/30m), `crate-kosmetik` (8 Non-P2W packages: 4 Crate Key bundles + 4 3D Bobbers). Checkout via **WhatsApp Order Routing** |
| **QRIS Auto-Payment** | **Deferred / Disabled (`QRIS_ENABLED=false`)** | Ready-to-activate config block in `Website/config/services.php` + Indonesian setup manual in `docs/QRIS_PAYMENT_SETUP.md` |

---

## 2. Locked Operator Decisions (Do NOT Undo in New Chats)

1. **QRIS stays disabled** until the operator registers a merchant account (Tripay / Midtrans / Pakasir). Keep WhatsApp Order Routing untouched.
2. **Rank Display Hygiene:** Do not display raw rank weights (`10..100`) on public web pages; keep public leaderboard strictly 2 tables (Level/EXP & Rupiah — never BattlePass).
3. **Fishing Balance:** Auto-Trash Junk is free for all players; Auto-Sell on Overflow is `Sovereign+` (`apexsions.fishing.autosell.overflow`, `default: false`) and always protects `LEGENDARY`/`SECRET` catches; `item-stacking.show-single: false` stays off so dropped 3D fish stay visually crisp.
4. **Cloud-First & Safe Restart:** Always compile/test via GitHub Actions (`.github/workflows/build.yml`), never run full multi-plugin Maven builds locally, and always check live SLP player count (`51.79.163.165:25089`) before restarting Raznar.
5. **Untracked Local Folders:** Leave `.impeccable/`, `.wrangler/`, `ai-startup-landing/`, and `temp.bin` untouched unless explicitly requested.

---

## 3. Open Optional Next Steps

- [ ] **Lobby NPCs (In-Game by Operator):** Place 3 `Citizens` + `DecentHolograms` NPCs in Lobby (*Pemandu Kerajaan* `/kingdom` + `/rtp`, *Master Pemancing* `/fish` + `/fishingarea`, *Hadiah Harian & Vote* `/daily` + `/vote`).
- [ ] **MythicMobs Scheduled Spawners (Optional):** If desired, convert manual `/mm mobs spawn <BossID> 1` into timed MythicMobs spawners once arena coordinates in each kingdom are chosen.
- [ ] **Short-Form Promo (TikTok / Reels / Shorts):** Record 20–25s showcase featuring Heaven's Rod + Black Hole 3D bobber + giant 3D fish overhead + Abyssal Leviathan World Boss + single IP `apexsions.com`.
- [ ] **QRIS Activation (Later):** Follow `docs/QRIS_PAYMENT_SETUP.md` once merchant credentials are ready.

---

## 4. Starting a Fresh Chat Without Amnesia

1. **`agy-memory` Project Blackboard** auto-loads into every new chat in this workspace (`board_read` / `board_post`).
2. Read **`GEMINI.md`** (contract) + this **`HANDOFF.md`** (live state) — no need to replay old chat transcripts unless digging into a specific past error (`search_sessions`).
3. After any major deploy or decision in a future chat, update both **`HANDOFF.md`** and the **`agy-memory`** Project Blackboard before closing the session.
