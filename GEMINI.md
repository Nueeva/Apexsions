# GEMINI.md — Apexsions Project Baseline & Engineering Contract

> **Repository:** `Nueeva/Apexsions` (Public GitHub) · **Primary Branch:** `main`
> **Brand:** `Apexsions` · **Tagline:** `The Peak Civilizations`
>
> Project-specific baseline, architecture invariants, and operational rules for the Apexsions Minecraft + Azuriom ecosystem. Universal agent rules live in `AGENTS.md` (do not duplicate).

---

## 1. Brand Identity (Strict)

- Official name: **`Apexsions`** | Tagline: **`The Peak Civilizations`**.
- **NEVER** append or misspell the brand (`Apexions`, `Apexsions Network`, `Apexsions SMP`, `Apexsions Kingdom`) in UI titles, web views, plugin names, configs, docs, or logs.

---

## 2. Official 9-Plugin Suite & Per-Plugin Invariants

All plugins live under `Minecraft/plugins/` and are aggregated by `Minecraft/pom.xml`.

| Plugin | Package Root | Core Ownership & Non-Negotiable Invariants |
| :--- | :--- | :--- |
| `ApexsionsCore` | `com.apexsions.core.*` | Kingdoms (`ZENITHAR`, `SOLTERRA`, `SYLVAMOOR`, staff `AETHERION`), progression/XP/levels (1–100), claims, wars, graves, bounties, RTP, mob/item stacking, kits, Paper 26.3 marker-seat poses, floating nameplates, Vote Party (`/vote party`), 7-day WIB Daily Login Streak (`/daily`), DiscordSRV reflection bridge (`/ac discord`), WebBridge, Master Admin Hub, Phase 1 portal gate (`/ac portal`), onboarding hub (`/menu`), Weapons Armory (`/weapon`, `/weapon aura`, `59` weapons incl. 3-stage `sin_of_pride`), `HMCCosmetics 2.9.3` native bridge (`69` cosmetics + `8` Full-Set Wardrobe Presets + `Oraxen` armor skins, auto-fallback `CosmeticDisplayManager`), V5.5–V6.1 Custom HUD Compass/Ribbon Banners/Painted Chest Menus/`kingdom_hud_v1` artisan HUD & dark containers (`/hud`), V5.6 Native Java RPG UX 7-zone `ScreenChoreographer` (`tooltip_style`, `ActionBarArbiter`, `NativeToastManager`, `NativeDialogManager` + `/apexdialogcb`, `FloatingCombatTextManager`, `CombatHudService`, `ServerLinksManager` `/links`, `ApexsionsAudioManager` `/music`, `/guide`, `/rules`, `/ac toast|dialog|tooltip|bossbanner`), V6.2–V6.4 Combat & Multi-Frame VFX Overhaul (`AnimatedVfxSet` CMD `6101..6357`, 20-FPS `spawnFrameSequence`, `MythicLibSkillVfxBridge` 5-input `SkillTier` incl. `SHIFT+LEFT_CLICK` **Forbidden Art** Ultimates & `SNEAK` barrier, 5 Forbidden Arts, Living Passive Weapon Aura, safe PDC-only MMOItems kill tracking, full-3D-aim slashes, zero camera snap, real `CooldownMap` ActionBar, SafeZone PvP cancel + `14.0` melee / `16.0` Forbidden Art burst cap), and V6.3 **`WorldKioskEngine` SPI** (`com.apexsions.core.kiosk.*`: per-player `4×3` virtual `GlowItemFrame` + `512×384` `Graphics2D` `MapCanvas`, `1.21.6+`/`26.3` `DATA_DIRECTION`/`DATA_ITEM`/`DATA_ROTATION` reflection, Java-only `ItemDisplay` preview at `Z=+0.06`, 2-tick raytrace hover, `Shift 2×` exit). Public API via `ApexsionsCoreProvider.get()`. Async HikariCP repositories (`CompletableFuture`). |
| `ApexsionsChat` | `com.apexsions.chat.*` | MiniMessage channels, moderation, mentions, mail, nicknames, social profiles, staff reports, 16 pixel-art chat emojis (`/emoji`), and V5.6 zero-disk toast announcements (`announcements.yml` `delivery: toast`). Always bind user text with `Placeholder.unparsed(...)` / `Placeholder.component(...)`; moderation bypass permissions default `false` (`general.bypass-for-op: false`). |
| `ApexsionsEconomy` | `com.apexsions.economy.*` | Multi-currency (Rupiah & Diamonds), Auction House, escrow, barter, plus V5.6 native confirm dialog & tooltip/toast hooks via `ApexsionsCoreProvider.get()`. Every debit/credit/transfer must be atomic/synchronized in `EconomyRepository`; check kingdoms via `plugin.getApexsionsCoreHook()` with safe fallback. |
| `ApexsionsBattlepass` | `com.apexsions.battlepass.*` | Quests, tiers, rotating shop, `/abp` GUI editor, slimmed JAR (`ApexsionsCore` `<scope>provided</scope>`), plus V5.6 native confirm/toast hooks via `ApexsionsCoreProvider.get()`. Higher passes strictly inherit lower-tier claims (`EXSIO` > `SIO` > `CITIZEN`); `/abp` edits persist immediately to `rewards.yml` and refresh `RewardManager` cache. Exclusive in-game (never added to web leaderboard). |
| `ApexsionsShop` | `com.apexsions.shop.*` | Kingdom Shop, dynamic market trends, Sell GUI, plus V5.6 tooltip/toast hooks via `ApexsionsCoreProvider.get()`. Uses Rupiah via `ApexsionsEconomy`; standard sell ratio = 20% of buy price. |
| `ApexsionsMedia` | `com.apexsions.media.*` | Interactive map banners/logos, raytrace hover glow, URL actions, plus V5.6 toast/dialog hooks via `ApexsionsCoreProvider.get()`. Image download, decoding, 128x128 tiling, and palette mapping run async (`CompletableFuture`); ItemFrame/map canvas mutations run on main thread; 100% vanilla map canvas (Bedrock/Geyser-safe); public API via `ApexsionsMediaProvider.get()`. |
| `ApexsionsCustomEnchants` | `com.apexsions.customenchants.*` | Dual-currency enchanter, custom enchantments, armor sets, tinkerer, plus V5.6 rarity tooltip/toast hooks via `ApexsionsCoreProvider.get()`. Store enchant metadata in `PersistentDataContainer` (`NamespacedKey`), never fragile lore parsing. |
| `ApexsionsCrates` | `com.apexsions.crates.*` | Key Shop, crate opening animations, milestones, pity progression, plus V5.6 rarity tooltip/toast/jackpot hooks via `ApexsionsCoreProvider.get()`. Depends on `nightcore`; soft-depends on `ApexsionsCore`, `ApexsionsEconomy`, `ApexsionsShop`, `ApexsionsBattlepass` (never `ApexsionsMedia`). |
| `ApexsionsFishing` | `com.apexsions.fishing.*` | Ultimate Fusion Fishing (V5.4–V6.3): **48/48 Pure Roblox Fisch V3** custom fish species (`CMD 3001–3048`, `128×128` smooth cel-shaded atlases across Water/Lava/Void), 15 distinct rods, 10 decoupled cosmetic bobbers (`CMD 2101–2110`, `/fish bobber give`), 4-mode minigame HUD (`BAR_BALANCE`, `REEL_TENSION`, `TIMING_ZONE`, QTE `DIRECTION_DANCE`) locking `ActionBarArbiter` P4, 3-tier painted Hub (`U+E450..E454` + `/fish kiosk` Dock Kiosk button at slot `48`), V6.3 **`FishLeapAnimator`** (`1.4×–3.2×` rarity-scaled Java `ItemDisplay` parabolic arcs + Bedrock particle cue + zero-loss quit/shutdown flush), V6.3 **`FishingKioskProvider`** (`/fish kiosk` 4-tab `JORAN`/`UMPAN & CHUM`/`PELAMPUNG`/`PASAR IKAN` via `ApexsionsCoreProvider`), Scales, Entropy (`/fish gut`), 6 Entropy Skills, 10 Rod Augments (`/fish augment`), Delivery/Fishfinder/Angler Gear/Fish Trap/Fishing Totem, 5-mode Derby, `/fish guide [1..4]` + Web Codex (`/guide/fishing`), 3-class Hybrid Auto-Fish (`NATIVE`/`RANK_HYBRID`/`MANUAL_ONLY`, `autofish.bypass` default `false`), F2P Auto-Trash + Sovereign+ Auto-Sell overflow (`apexsions.fishing.autosell.overflow`, protects Legendary/Secret), enchant synergy, `/fishingarea` radius boost + Community Aura, Daily Bounties, Global Surge (`/fish surge`), DiscordSRV rare-catch alerts, V5.6 tooltip/toast/3D catch text hooks, Fishing Vault, Top Angler leaderboard. Soft-depends on `ApexsionsCore`, `ApexsionsEconomy`, `ApexsionsCustomEnchants` (never `ApexsionsMedia`). |

---

## 3. Official Rank Hierarchy (`ranks.yml` Source of Truth)

Do not hardcode rank trees across plugins or invent new ranks without explicit request.

| Tier | Rank | Weight | Role |
| :--- | :--- | ---: | :--- |
| Tier V | `ancestor` | 100 | The Ancestor / Owner / Founder (Apex) |
| Tier IV | `architect` | 95 | Authority / Realm Architect (Equal to Overseer & Duke) |
| Tier IV | `overseer` | 95 | Authority / Integrity & Balance (Equal to Architect & Duke) |
| Tier IV | `duke` | 95 | Authority / Operator & Realm Administration (Pink Tulip `\uE10C`, Equal to Architect & Overseer) |
| Tier III | `warden` | 90 | Head Staff / Admin |
| Tier III | `herald` | 80 | Staff / Moderator / Helper |
| Tier II | `sions` | 70 | Apex Donator / Highest Donator Rank |
| Tier II | `emperor` | 60 | Donator Tier 4 |
| Tier II | `sovereign` | 50 | Donator Tier 3 |
| Tier II | `archon` | 40 | Donator Tier 2 |
| Tier II | `ascendant` | 30 | Donator Tier 1 |
| Tier I | `wanderer` | 10 | Default / New Citizen |

Staff with weight `>= 80` belong to the transcendent **Aetherion Conclave** and are excluded from public competitive leaderboards.

---

## 4. Technology & Live Infrastructure Baseline

### Minecraft Game Server (Raznar)
- **Language & API:** Java `21 LTS`; Maven compile target `io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT` (suite target `Paper 26.2`); live runtime on Raznar: **`Paper 26.3`** on `java_25_graalvm`.
- **Hosting Panel:** Raznar Pterodactyl (`https://console-ptero.raznar.id`, Server ID `3de1ccf2`, Node `GAME-GNL-SGP13`, `8000 MB` RAM container).
- **Connection (Default Ports — Single Root Domain):** Both Java & Bedrock join directly via **`apexsions.com`** (aliases `play.apexsions.com` / `bedrock.apexsions.com`) — Java default `25565/TCP` (DNS SRV -> Raznar `25089` + Nevacloud `160.19.166.100:25565` stream fallback) · Bedrock default `19132` (`Geyser v2.12.2+`, `transport: nethernet`, `mode: hybrid`, `webrtc-port: 0` on Raznar `19221`; Let's Encrypt HTTPS TLS signaling on `160.19.166.100:19132/TCP -> 51.79.163.165:19221` + WebRTC UDP advertised on `160.19.166.100:19132` stream relay & direct `51.79.163.165:19221`).
- **BlueMap 3D:** `https://maps.apexsions.com/` (direct node `:10039`).
- **Official Discord:** `https://discord.gg/4HzntXKYXg`.
- **Live Java Resource Pack (V6.5):** `https://pack.apexsions.com/apexsions-rp-d551fa0d.zip` (`20.82 MiB`, `21,835,795 B`, SHA-1 `d551fa0db3d8da9b4073c70e86d257f9eeac1bd2`, UUID `d4461851-d3a9-528a-a472-dcca40cfc26e`, `6,729` files, `291` OGG audio files incl. `33` pro combat SFX `apexsions:combat.*`, `211` multi-frame VFX models `CMD 6101..6357`, `1,159`-el restored `bl_ravenous_evo`, `Zero Wings`/`Seraphim`/`Maji Radiant` originals, **48/48 Pure Roblox Fisch V3 fish** `128×128`, `16/16` armor icons, **`12/12` official rank badges (`U+E101..U+E10C` incl. `duke` Pink Tulip)**, `13/13` `kingdom_hud_v1` sprites identical, `boss_bar/pink_*` alpha `(0,0)`, CMD `5001..5092` on `netherite_sword`). V6.4 `dbb1033b` retained alongside.
- **Live Third-Party RPG Stack:** `MythicLib 1.7.1`, `MMOItems 6.10.1` (`59` weapons & skills incl. `SHIFT_LEFT_CLICK` Forbidden Arts), `MythicMobs 5.14.0` (`198` skills, `49` mobs incl. `6` World Bosses), `HMCCosmetics 2.9.3` (`69` cosmetics), `Oraxen 1.222.1`, `WorldEdit 7.4.6` (`navigation-wand: minecraft:air`), `nightcore 2.16.7`, `Vulcan 2.9.7.30`, `BetterModel 3.9.0-563` (`18` models), `PacketEvents 2.15.0`.

### Web Platform (Azuriom CMS on Nevacloud Jakarta 02 VPS)
- **Stack:** Azuriom CMS (Laravel 12, PHP `8.3-FPM`, Nginx, **MariaDB 10.11** production DB, `2 GiB` swap).
- **Origin Node:** Nevacloud Jakarta 02 Public VPS `160.19.166.100` (IPv6 `2001:df7:5300:8::335`; `web.apexsions.com`, `www.apexsions.com`, `maps.apexsions.com` Cloudflare Proxied `A`; root `apexsions.com` DNS-only `A 160.19.166.100` with Let's Encrypt TLS on `:443` redirecting 301 -> `https://web.apexsions.com` and `:19132` serving Bedrock signaling).
- **Paths on VPS:** `/var/www/azuriom` (`themes/apexsions`, `public/assets/themes/apexsions`, `plugins/apexsions-bridge`).
- **WebBridge Endpoint:** `https://web.apexsions.com/api/apexsions-bridge/*` (secret key managed strictly in live `config.yml` & VPS `.env` — **NEVER** commit plaintext keys to this public repo).

---

## 5. Cloud-First Build & Deploy Workflow (Zero Laptop Lag)

| Action | Primary Cloud Command (Use This) | Notes |
| :--- | :--- | :--- |
| Auto CI on push/PR | `.github/workflows/build.yml` | Builds only changed plugin(s) (`-pl ... -am`) on 4-core Ubuntu JDK 21 with cached Maven (~40s), runs JUnit 5 tests, updates rolling Release `plugins-latest`, and stages JARs straight to Raznar `/plugins/update/` via encrypted `RAZNAR_*` secrets. |
| Check CI & Raznar status | `python scripts/cloud_deploy.py status` | Inspects latest GitHub Actions runs + Raznar live RAM/CPU/uptime + `/plugins/update/` staged files. |
| Trigger cloud build | `python scripts/cloud_deploy.py trigger [changed\|all\|<Plugin>]` | Dispatches `build.yml` remotely (~2 KB JSON, 0% laptop CPU). |
| Direct Raznar pull | `python scripts/cloud_deploy.py pull [<Plugin>\|all]` | Instructs Raznar Wings (`POST /files/pull`) to pull JAR from Release `plugins-latest` into `/plugins/update/` (0 bytes laptop upload). |
| Sync Website on VPS | `bash scripts/vps_sync_web.sh` (run on VPS `160.19.166.100`) | Sparse-pulls `Website/` directly from GitHub, rsyncs theme/bridge, clears Azuriom caches, reloads PHP-FPM & Nginx. |

- **Local fallback (offline / single-test debug only):**
  - `mvn -f Minecraft/plugins/<Plugin>/pom.xml test -o -Dtest=<TestClass>`
  - `powershell -ExecutionPolicy Bypass -File .\Minecraft\build.ps1 <Plugin> -Offline`
- **NEVER** run full multi-plugin Maven builds (`.\Minecraft\build.ps1 -All` or full `mvn clean package`) on the local laptop when GitHub Actions is available.
- **No Tracked Binary JARs:** `target/` and `**/build/` are gitignored. Never commit compiled `.jar` files to git.

---

## 6. Database Architecture

- **Minecraft Plugins:** HikariCP async pools with SQLite local fallback (`database.db`, active on Raznar when `localhost:5432` is absent) and optional PostgreSQL (`Flyway` migrations). Never drop/reset player data (`XP`, `level`, `region`, `currency`, `graves`, `claims`) during refactors.
- **Azuriom Web Platform:** MariaDB 10.11 (MySQL-compatible) production database on Nevacloud VPS `160.19.166.100`. Clearly state environment boundaries whenever testing locally on SQLite vs production MariaDB/MySQL.

---

## 7. Paper Runtime, MiniMessage & Production Stability Guardrails

1. **Kyori Adventure & MiniMessage Only:** Never use legacy `§`/`&`/`ChatColor` as primary formatting. Escape player-supplied strings with `Placeholder.unparsed(...)`.
2. **Nameplate / Entity Safety:** `NameplateManager` renders floating `TextDisplay` entities tracked via `setTeleportDuration(...)` interpolation (skipping stationary players). **NEVER** call `player.addPassenger(display)` — Paper rejects all `teleport` / `teleportAsync` calls before `PlayerTeleportEvent` fires.
3. **Shutdown (`onDisable`) Safety:** Never schedule Bukkit/async tasks in `onDisable()`. Flush synchronously (`saveCooldownsSync()`, `flushAll()`) and isolate every shutdown step in `safeShutdown(...)`.
4. **Raznar Production Guardrails:**
   - Keep `MAX_MEMORY` at **`75–80%`** (currently `78` = `-Xmx6240M`) so GraalVM, BlueMap, and Voxy have safe native RAM headroom.
   - Keep `WorldEdit/config.yml` bounded (`max-blocks-changed.default: 250000`, `max-radius: 64`) or use **FastAsyncWorldEdit (FAWE)** for large schematic pastes to avoid Paper Watchdog main-thread freezes.
   - Keep unused/typo worlds (`minecraft:loby`) at `auto-load: false` in `Multiverse-Core/worlds.yml`.
   - **NEVER shade-relocate `org.sqlite`** in plugin `pom.xml` files (`sqlite-jdbc` JNI native bindings break with `UnsatisfiedLinkError` if `org.sqlite.*` is relocated).
5. **Player-Facing UX Copy, 7-Zone HUD & Bedrock Parity:**
   - **Zero `"3D"` Player Copy:** Never write redundant `"3D"` labels in player-facing GUI titles, NPC holograms, ribbon banners, item lore, chat messages, or web headings (reserve `"3D"` strictly for internal code, scripts, and technical docs).
   - **7-Zone HUD Coordination:** Route all new actionbars, bossbars, toasts, and dialogs through `ApexsionsCore`'s `ScreenChoreographer`, `ActionBarArbiter`, `NativeToastManager`, and `NativeDialogManager` so overlays never collide with the custom compass or fishing minigame HUD.
   - **Bedrock/Geyser Graceful Parity:** Design a clean Bedrock fallback from day 1 for every custom glyph, HUD, model, or Display Entity mechanic (vanilla text, `Particle.DUST`, or map canvas — zero raw `\uE...` PUA squares or silent missing combat cues).

---

## 8. Web Platform Standards

- **Bilingual (`APX_I18N`):** All UI text uses `data-i18n`, `data-i18n-html`, or `data-i18n-placeholder` with `id`/`en` dictionaries synced between `Website/themes/apexsions/assets/js/app.js` and `Website/public/assets/themes/apexsions/js/app.js` (instant client switch via `localStorage`).
- **UUID Public Profiles:** Public profiles strictly use `/player/{uuid}` (never username slugs) with HTTP 301 redirect from legacy username routes.
- **Public Web Leaderboard (`/leaderboard`):** Strictly **2 tables** (Level & EXP, Rupiah Balance — BattlePass stays exclusively in-game) enforcing 6-layer exclusion (staff weight `>= 80`, OP, Aetherion, admin roles, founder blacklist).
- **Webstore Checkout & Catalog:** Live orders route via authorized **WhatsApp Order Routing** across 4 categories (`rank-donatur`, `battlepass`, `diamond`, `crate-kosmetik`). QRIS auto-payment (`services.qris` in `Website/config/services.php`, guide in `docs/QRIS_PAYMENT_SETUP.md`) remains deferred scaffolding (`QRIS_ENABLED=false`) until merchant credentials are activated.

---

## 9. Knowledge Graph (`graphify-out/`)

Consult `graphify query "<concept>"` / `graphify path "<A>" "<B>"` before broad manual scans, and run `graphify update .` after code changes (local AST-only, zero token cost).

---

## 10. Cross-Session Memory & Continuity (Anti-Amnesia)

- **Start of New Chat:** Check the `agy-memory` Project Blackboard (`board_read`) and `HANDOFF.md` for live production versions, locked user decisions, and open tasks before asking the user to repeat context.
- **End of Major Milestone:** Update `HANDOFF.md` and `agy-memory` (`board_post`, zero secrets) whenever live versions, configs, or architectural decisions change, so new chats stay lean and accurate.
