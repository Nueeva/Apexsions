# HANDOFF.md — Apexsions Live State & Cross-Session Memory

> **Last Verified:** 2026-12-15 · **Primary Branch:** `main` · **Brand:** `Apexsions` (`The Peak Civilizations`)
> **Security Rule:** Zero secrets, passwords, or API tokens in this file. Live credentials live strictly on-demand in global skill `apexsions-ops`.

---

## 1. Live Production Baseline (All Verified Active)

| Layer | Live Artifact / Version | Verified Endpoint / Notes |
| :--- | :--- | :--- |
| **Game Server** | **Paper 26.3** (`java_25_graalvm`, `MAX_MEMORY=78`, `8000 MB`) on Raznar `3de1ccf2` | Join Java & Bedrock via single domain **`apexsions.com`** (default ports `25565` / `19132`, Geyser `v2.12.2+` hybrid NetherNet) |
| **Resource Pack** | **RP v9c**: `apexsions-rp-b290c104.zip` (`5,557,430 B`, SHA-1 `b290c104a02f433ffb3f712aaac095a16339e094`) | Hosted on `https://web.apexsions.com/pack/apexsions-rp-b290c104.zip`; includes 6 distinct 3D Fisch rods, 10 decoupled 3D bobbers (`CMD 2101–2110`), 36 custom 3D fish (`CMD 3001–3036`), compact `9px` rank badges, Stellarity preserved |
| **`ApexsionsCore`** | Live swapped (`24,215,798 B`, `63/63` JUnit 5 PASS) | Kingdoms, Levels 1–100, Claims, Wars, Graves, Paper 26.3 `Marker=true` seat PoseManager (`floorY+0.02` / `blockY+0.52`), Vote Party (`/vote party`), 7-day WIB Daily Login Streak (`/daily`), DiscordSRV reflection bridge (`/ac discord`) |
| **`ApexsionsFishing`** | Live swapped (`349,220 B`, `41/41` JUnit 5 PASS) | 36 3D fish, 6 3D rods, 10 3D bobbers (`/fish bobber`, console `/fish bobber give <player> <id>`), 3-class Hybrid Auto-Fish, F2P Auto-Trash + Sovereign+ Auto-Sell overflow (`apexsions.fishing.autosell.overflow`, protects Legendary/Secret), `/fishingarea` boost, Derby, Surge, DiscordSRV rare-catch alerts |
| **MythicMobs 5.x** | Live on Raznar (`33 mobs`, `36 skills`, `14 items`, `0` reload errors) | 4 World Bosses: `ZenitharStormGolem` (Lv.65), `SolterraSolarWarden` (Lv.75), `SylvamoorElderWarden` (Lv.70), `AbyssalLeviathanBoss` (Lv.90 -> triggers Global Fishing Surge 5m on death). Backed up in `Minecraft/server-configs/MythicMobs/` |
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
