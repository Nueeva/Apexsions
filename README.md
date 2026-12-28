# Apexsions Ecosystem — Monorepo

Repository monorepo resmi untuk ekosistem **Apexsions**:
- 🎮 **`Minecraft/`**: Plugin suite Minecraft server profesional (Paper 26.2 / Java 21)
- 🌐 **`Website/`**: Portal web, storefront, dan integrasi ekosistem Apexsions

---

## 📂 Struktur Monorepo

```text
Apexsions/
├── Minecraft/             # Seluruh kode sumber, konfigurasi, dan build plugin Minecraft
│   ├── plugins/          # 9 Plugin Suite (ApexsionsCore, Chat, Economy, Battlepass, Shop, Media, CustomEnchants, Crates, Fishing)
│   ├── config/           # Konfigurasi runtime server (AuthMe, BlueMap, MythicMobs, TAB)
│   ├── packs/            # Resource packs & custom scoreboard assets
│   ├── build.ps1         # Smart Turbo Multi-Compiler PowerShell
│   ├── build.gradle      # Gradle root configuration
│   └── DOKUMENTASI.md    # Manual teknis plugin Minecraft
├── Website/               # Aplikasi web portal, store, bridge & theme
├── docs/                  # Hub dokumentasi terpusat
│   ├── placeholders/     # Panduan lengkap PlaceholderAPI per modul plugin
│   ├── archive/          # Arsip historis spesifikasi lama
│   └── *.md              # Manual teknis modul, API & panduan integrasi database
├── .github/workflows/     # GitHub Actions Cloud Build & Raznar staging (build.yml)
├── .agents/               # Custom rules, skills (minecraft-resourcepack-3d, apexsions-web-craft) & workflows untuk Google Antigravity & AI Agents
├── analysis/              # Laporan analisis teknis per-plugin (9 modul)
├── graphify-out/          # Persistent Knowledge Graph (AST lokal, gitignored)
├── scripts/               # Cloud deploy, VPS sync (symlink-safe), panel desktop & RP builders (build_resource_pack.py, build_ui_hud_v55_layer.py, build_ui_hud_v56_layer.py, build_v60_full_hud_and_fixes.py, build_v63_fisch_v3_pack.py, build_v64_brutal_vfx_pack.py)
├── ANALYSIS_REPORT.md     # Ringkasan audit & laporan analisis monorepo
├── CHANGELOG.md           # Riwayat perubahan kronologis & panduan handoff AI/dev
├── DOKUMENTASI.md         # Master Technical Documentation & Ecosystem State
├── HANDOFF.md             # Live production baseline & cross-session continuity
├── GEMINI.md              # AI Agent Development Guidelines
├── AGENTS.md             # Universal Coding Agent Guidelines
├── LORE.md                # Kitab kanon kosmologi & tatanan semesta Apexsions
├── DESIGN.md              # Sistem desain visual (Obsidian, Ivory & Royal Gold)
├── PRODUCT.md             # Blueprint spesifikasi produk portal web
└── README.md             # Dokumentasi ringkas repositori
```

---

---

## ⚡ Panduan Cepat (Quick-Start from Scratch)

### 1. Build & Deploy Suite Plugin Minecraft (`Minecraft/` — Cloud-First)
- **Utama (GitHub Actions — Bebas Lag Laptop & 0 MB Kuota Upload):**
  Push ke `main` otomatis membangun modul yang berubah, menjalankan unit test, memperbarui Release `plugins-latest`, dan mengunggah JAR langsung ke Raznar `/plugins/update/`.
  ```powershell
  python scripts/cloud_deploy.py status
  python scripts/cloud_deploy.py trigger ApexsionsCore
  python scripts/cloud_deploy.py pull ApexsionsCore
  ```
- **Fallback Lokal (khusus offline / debug cepat):**
  ```powershell
  powershell -ExecutionPolicy Bypass -File .\Minecraft\build.ps1 Core -Offline
  ```
  *Output JAR lokal tersimpan di `Minecraft/build/libs/` (gitignored).*

### 2. Menjalankan Portal Web Azuriom (`Website/`)
- **Prasyarat:** PHP 8.2 / 8.3 LTS (`pdo_sqlite`, `pdo_mysql`, `curl`, `mbstring`, `bcmath`), Composer 2, Node.js 20+.
- **Setup Lingkungan Lokal:**
  ```bash
  cd Website
  composer setup
  npm run build
  ```
- **Menjalankan Server Dev:**
  ```bash
  composer dev
  # Atau jalankan standalone:
  php artisan serve
  ```
- **Menjalankan Automated Test Suite:**
  ```bash
  composer test
  # Atau spesifik WebBridge tests:
  php artisan test plugins/apexsions-bridge/tests
  ```

---

## 📦 1. Daftar 9 Plugin Suite Utama (di `Minecraft/plugins/`)

| Plugin | Versi | Status | Package Root Java | Deskripsi & Fokus Utama |
| :--- | :---: | :---: | :--- | :--- |
| **`ApexsionsCore`** | `1.0.0` | ![Active](https://img.shields.io/badge/Status-Active-brightgreen) | `com.apexsions.core.*` | Otoritas Wilayah Kerajaan (*Zenithar*, *Solterra*, *Sylvamoor*), Klaim Tanah (`/claim`) & Upkeep Progresif, Conclave Aetherion, Anti-Griefing/Anti-Xray/Redstone Watchdog, Moderasi Terpusat (`/ban`), Warp GUI, 16 XP Sources, BlueMap Polygons, Kingdom War, Combat Tag, `/rtp`, `/kits`, Armory Senjata (`/weapon`, `/weapon aura`, `59` senjata incl. 3-stage `sin_of_pride`), `HMCCosmetics 2.9.3` native bridge (`69` kosmetik + `8` Full-Set Wardrobe Presets + `Oraxen` armor skins), `/menu` & `/ac portal`, V5.5–V6.1 Custom HUD/`kingdom_hud_v1` artisan sprites & dark containers (`/hud`), V5.6 Native Java RPG UX 7-Zone `ScreenChoreographer`, V6.3 `WorldKioskEngine` SPI, dan V6.2–V6.4 Combat & Multi-Frame 20-FPS VFX (`CMD 6101..6357`, `MythicLibSkillVfxBridge`, 5-input `SkillTier` **5 Forbidden Arts**, PDC-only MMOItems kill tracking, full-3D-aim slashes, real `CooldownMap` ActionBar, SafeZone PvP cancel + `14.0`/`16.0` burst cap). |
| **`ApexsionsChat`** | `1.0.0` | ![Active](https://img.shields.io/badge/Status-Active-brightgreen) | `com.apexsions.chat.*` | Komunikasi Kyori MiniMessage, Channel (*Global*, *Kingdom*, *Staff*), Chat Settings GUI (`/channel settings`), 16 Emoji Pixel-Art (`/emoji`), Pamer Item (`/showitem`), Surat Offline (`/mail`), Chat Games, V5.6 Toast Announcements, dan Moderasi Lapis Tiga dengan Staff Reports GUI. |
| **`ApexsionsEconomy`** | `1.0.0` | ![Active](https://img.shields.io/badge/Status-Active-brightgreen) | `com.apexsions.economy.*` | Multi-Currency (`Rupiah`, `Diamond`), Transfer Cepat (`/pay`), Pasar Lelang (`/ah`) dengan Escrow Claim, dan Barter/Trade 12-Slot dengan Pajak Transportasi Antar-Kerajaan. |
| **`ApexsionsBattlepass`** | `1.0.0` | ![Active](https://img.shields.io/badge/Status-Active-brightgreen) | `com.apexsions.battlepass.*` | 200 Level BattlePass, Season Management, Quests (Daily, Weekly, Monthly), Tingkatan Pass (`CITIZEN`, `SIO`, `EXSIO`), dan Visual Admin GUI Editor 54-Slot (`/abp`). |
| **`ApexsionsShop`** | `1.0.0` | ![Active](https://img.shields.io/badge/Status-Active-brightgreen) | `com.apexsions.shop.*` | Pasar Dinamis 6 Kategori, Rasio Jual Dasar **20%** (Solterra 30%), Diamond Sell-Only (Rp 250), Formula Dinamis Cuaca & Bioma Kerajaan, Price Clamping (85%-120%), Siaran Tren Pasar Berkelanjutan, Pajak Wilayah Per-Kerajaan (Zenithar 18% / Solterra 20% / Sylvamoor 15%), UI Ramah Sentuh/Bedrock, dan GUI Jual Cepat 45-Slot (`/sell`). |
| **`ApexsionsMedia`** | `1.0.0` | ![Active](https://img.shields.io/badge/Status-Active-brightgreen) | `com.apexsions.media.*` | Render Banner/Logo Gambar Multi-Tile Asinkron (PNG/JPG/URL) dengan deteksi ukuran otomatis, Raytrace Line-of-Sight Hover Glowing, Actionbar Tooltips, Replikasi/Pindah Banner (`/media place`, `/media copy`), dan Interaksi Tautan Konfirmasi Web (`[Buka URL]` & `[Salin Clipboard]`). |
| **`ApexsionsCustomEnchants`** | `1.0.0` | ![Active](https://img.shields.io/badge/Status-Active-brightgreen) | `com.apexsions.customenchants.*` | Sistem Custom Enchantment Mewah: Enchanter Gacha Dual-Currency (`/ce`), Toko Buku Spesifik 3x Harga, Mystery & Magic Dust Booster, White & Black Scrolls, Admin Hub (`/ace`), Replika Katalog `/ae admin` (`/ace enchants`), Interactive Item & Armor Set Builder (`/ace create`), dan Tinkerer Coming Soon. |
| **`ApexsionsCrates`** | `1.0.0` | ![Active](https://img.shields.io/badge/Status-Active-brightgreen) | `com.apexsions.crates.*` | Sistem Peti Hadiah Mewah & Kunci Crate: Toko Pembelian Kunci (`/crateshop`), Milestone Progression, Animasi Pembukaan Mewah, dan Integrasi Hadiah Ekonomi / Kit. |
| **`ApexsionsFishing`** | `1.0.0` | ![Active](https://img.shields.io/badge/Status-Active-brightgreen) | `com.apexsions.fishing.*` | Ultimate Fusion Fishing (V5.4–V6.3): `48/48` Pure Roblox Fisch V3 (`CMD 3001–3048`, Water/Lava/Void `128×128`), 15 Joran, 10 Pelampung (`CMD 2101–2110`), Minigame 4-Mode (termasuk QTE `DIRECTION_DANCE`), Hub 3-Tingkat (`/fish`) + Kios Dermaga (`/fish kiosk`), `FishLeapAnimator` (`1.4×–3.2×`), `/fish guide [1..4]` + Web Codex (`/guide/fishing`), Scales, Entropy (`/fish gut`), 6 Entropy Skills, 10 Rod Augments, Delivery/Gear/Traps/Totem, Hybrid Auto-Catch (`/autofish`), `/fishingarea`, Surge & Derby 5-Mode, Fishing Vault (`/vault`), dan Pasar Ikan (`/fish sell`). |

---

## 🌟 2. Fitur Unggulan Setiap Plugin

### 👑 ApexsionsCore
- **✦ The Aetherial Conclave (Dimensi Atas Aetherion)**:
  - Staf dan pengawas tertinggi (*Ancestor, Architect, Overseer, Warden, Herald*) diakui sebagai entitas kosmik dari dimensi atas yang mengawasi tatanan semesta.
  - Dilindungi secara sistemik dari keterikatan faksi fana (Zenithar/Solterra/Sylvamoor) pada `/kingdom choose`, GUI Sumpah Setia, `/ac setregion`, dan Player Inspector.
  - **The Aetherial Conclave Realm Portal (`ConclaveNavigationGUI`)**: Mengetik `/k`, `/kingdom`, atau `/region` oleh staf Conclave otomatis membuka antarmuka portal kosmik 27-slot bergaya cyan-electric untuk teleportasi instan ke Lobby, Ibukota ketiga kerajaan, Terra Interdicta, Targeted RTP, serta Master Admin Hub.
  - **Mortal Incarnation Engine (`MortalEmulationManager`)**: Fitur avatar penyamaran fana staf (`/ac emulate <ZENITHAR|SOLTERRA|SYLVAMOOR|OFF>`) untuk menguji toko kerajaan, buff/debuff, dan perizinan dari sudut pandang warga biasa tanpa merusak data permanen di database.
  - Tampilan profil khusus `✦ Aetherion (Conclave) ✦` dan PlaceholderAPI `%apexsions_kingdom%` -> `AETHERION`.
  - Hak kedaulatan tanah tak terbatas (`∞`), bebas pajak upkeep ($Rp 0/hari$), bypass combat tag saat teleportasi darurat, dan bypass pembatasan TPA Essentials.
- **3 Kerajaan Berdaulat Pasca-Runtuhnya Kekaisaran Sions** *(selaras peta nyata & `LORE.md`)*:
  - **Zenithar** (Timur Laut / Zenith): Penerus Dinasti & Keluarga Kerajaan Sions yang bertahan bersama kavaleri kehormatan di puncak cakrawala (*Buff: Speed +8%, Luck +15%, [Royal Discipline] Damage +6%, [Royal Aegis] 20% Reduksi Damage Masuk, Diskon 30% Pajak Lelang, Bunga Bank +25%, Diskon 15% Blok Toko; Debuff: Kerentanan Racun & Wither +15%, +12% Cepat Lapar, -10% Kecepatan Menambang, Biaya Tempa Anvil +1 EXP*).
  - **Solterra** (Timur / Pesisir Timur): Persekutuan Pesulap Tempur (Magician) & Prajurit Garis Depan tangguh di pesisir & kawah vulkanik cadas (*Buff: High Damage, Critical, Mining Speed; Debuff: -2 HP Darah, Vulnerability, Cepat Lapar*).
  - **Sylvamoor** (Barat): Peradaban Mandiri Kaum Pekerja, Petani, dan Pejuang Rimba di kanopi purba (*Buff: +2 HP Darah, Pertahanan Rimba +15%, Racun Stop di 3 Hati, Drop Rate; Debuff: Mabuk Ketinggian, Kerentanan Api, Reduced PvP*).
- **Two-Line `TextDisplay` Player Nameplate (`NameplateManager`) & MobStack `/kill` Fix**:
  - Nameplate 2 baris di atas kepala pemain menggunakan Paper `TextDisplay` (baris 1: Level + Kerajaan, baris 2: Rank + Nama) dengan kontrol konfigurasi `nameplate.*` di `config.yml`.
  - Perintah `/kill` (`DamageCause.KILL`/`SUICIDE`) menumbangkan seluruh tumpukan MobStack secara tuntas dengan loot & XP berskala.
- **Terra Interdicta (Reruntuhan Kuno Sions)**:
  - Zona bahaya kuno maut berstatus terlarang dengan 11 titik batas poligon permanen.
  - *Hourly Temporal Engine*: Reset otomatis setiap 60 menit memulihkan blok rusak/terubah ke kondisi awal disertai peringatan anomali temporal.
  - Peti relik kuno terkunci rapat dan hanya dapat dibuka menggunakan Sions Key 3-Tier (*Common*, *Elite*, *Boss*).
- **Auto-Respawn Ibukota Kerajaan Terintegrasi BlueMap**:
  - Pemain yang gugur langsung otomatis respawn di titik pusat ibukota kerajaannya (menggantikan fallback default ke Spawn Sanctum).
  - Koordinat sinkron otomatis dengan marker BlueMap (`world.conf`).
  - Dilengkapi in-game manager command `/ac setspawn <kingdom>` dan `/k setspawn <kingdom>` untuk memindahkan spawn seketika.
- **Ultimate Admin Control Panel & Deep Player Inspector (54-Slot GUI)**:
  - Akses penuh administrasi pemain dari GUI: Ubah saldo Rupiah/Diamond, ubah level (1-100) & XP, ganti kerajaan seketika, dan penobatan **👑 Raja Kerajaan (Monarch)** dengan siaran global (dengan proteksi staf Conclave).
  - Quick Tooling: Teleportasi, tarik pemain, inspeksi live inventory & EnderChest, Heal & Feed instan, GameMode switcher (Survival/Creative/Adventure/Spectator), dan Kick sanksi.
- **Sistem Warp GUI Player & Admin Editor GUI**:
  - `/warp` & `/warps`: GUI navigasi 54-slot dengan filter tab kategori (`SERVER`, `RESOURCE`, `EVENT`, `KINGDOM`, `PVP`, `GENERAL`).
  - `/warpmgr` / `/warp admin`: GUI manajemen interaktif admin untuk memperbarui koordinat posisi berdiri, mengubah ikon dari tangan, kategori, delay timer, toggle hidden, dan hapus warp.
- **Perlindungan Teritorial PvP Sesama Kerajaan**:
  - Otomatis membatalkan 100% serangan (Melee, Panah/Trident, Splash Potion, Pet) antar sesama anggota kerajaan saat berada **di dalam wilayah kerajaan sendiri**.
  - Bebas bertarung sesama anggota jika berada di luar wilayah claim (Wilderness / Warzone / Wilayah Musuh).
- **Formula Leveling & 16 Sumber XP**: Mining, Woodcutting, Fishing, Mob Kill, Player Kill, Farming, Anvil, Enchanting, Cooking, Golden Apple, Brewing, Potion Use, Exploration, Chat Game.
- **Hall of Fame & Leaderboard GUI (`/kingdom top`)**: Antarmuka visual 54-slot klasemen peringkat kerajaan dan pemain level tertinggi.
- **Kingdom War Manager (`/ac war`)**: Mode perang resmi antar-kerajaan dengan proteksi penguncian teleportasi di zona perang aktif.
- **PvP Combat Tagging (15 Detik)**: Mencegah combat log dan membatalkan segala bentuk teleportasi (`/tpa`, `/rtp`, `/warp`, `/spawn`, `/lobby`, `/home`) saat sedang bertarung.
- **BlueMap Polygon Integration**: Visualisasi transparan wilayah kerajaan pada peta web real-time.
- **Kingdom-Bounded `/rtp`**: Teleportasi acak aman yang mewajibkan pemain berada di teritori kerajaannya sendiri.
- **Enforcer TPA EssentialsX**: Teleportasi `/tpa` wajib sesama anggota kerajaan dan kedua pemain wajib berada di dalam area kerajaan.
- **Sistem Kit Kerajaan Terintegrasi (`/kits`)**:
  - GUI Pemain 27/54-slot untuk preview isi kit (Klik Kiri) dan klaim langsung (Klik Kanan).
  - Validasi hierarki rank LuckPerms (mengacu pada bobot resmi `ranks.yml`) dan pelacakan cooldown mandiri per kit.
  - GUI Pembuat Kit Admin (`/kits create <id>`): Validasi ketat slot armor (maksimal 1 full set armor kepala hingga kaki; menolak duplikat helm atau armor di slot ekstra).
  - **Armor Set Bonus Berbasis Stat**: Mendukung bonus persentase stat tempur (Bukan efek potion biasa!):
    - `DAMAGE_REDUCTION`: Pengurangan damage masuk (%)
    - `ATTACK_DAMAGE_BOOST`: Peningkatan damage keluar (%)
    - `DODGE_CHANCE`: Peluang menghindari serangan total dengan partikel & suara swoosh (%)
    - `CRITICAL_DAMAGE_BOOST`: Peningkatan kerusakan pukulan kritis (%)
    - `EXTRA_MAX_HEALTH`: Peningkatan atribut hati maksimal
    - `MOVEMENT_SPEED_BOOST`: Peningkatan kecepatan lari/gerak atribut
- **RPG Progresi Stat Karakter (Diminishing Curves)**:
  - Injeksi atribut native Paper (`Attribute.MAX_HEALTH` maks +12 HP $\rightarrow$ total 32 HP / 16 hati pada Lv 100, `Attribute.ATTACK_DAMAGE` maks +1.90 pukulan fisik).
  - Bonus pengali damage monster PvE khusus (skalabilitas hingga maks **+50.0%** pada Lv 100) dan ketahanan alami terhadap serangan monster (maks 10.0%).
- **Unified Combat Pipeline & Smart PvP Normalizer**:
  - Tiga lapis prioritas event (`NORMAL` $\rightarrow$ `HIGH` $\rightarrow$ `HIGHEST`).
  - Pemotongan otomatis kelebihan attack level di atas cap $+0.80$ di sesi PvP.
  - Normalisasi damage masuk defender ber-HP tinggi ke skala $24.0\text{ HP}$ (+4 HP cap) tanpa bug heart-flicker dan bebas risiko double-survivability dengan armor.
  - Bonus PvE ($+50.0\%$) otomatis dinonaktifkan ($0\%$) saat duel sesama pemain / Kingdom War demi menjaga keadilan kompetitif.
- **Ekosistem 6-Tier Monster Progression & Dimensi Penuh**:
  - Tier 1 (Kerajaan Lv 1–5), Tier 2 (Wilderness Lv 5–20 weighted), Tier 3 (Dangerous Wilds Lv 20–40), Tier 4 (Nether Infernal Lv 35–75: Ash Crawler, Molten Titan, Inferno Wraith, Bastion Warmaster), Tier 5 (The End & Sions Lv 65–95+: Void Warped Watcher, Astral Shulker, Sions Legionnaire), dan Tier 6 (Sovereign World Bosses Lv 100: Corrupted Void Sovereign Drake & Emperor Valerius).
- **Pengerasan Privasi Mode Vanish & Integritas Staf**:
  - Supresi otomatis pengumuman achievement/advancement publik saat vanish via `PlayerAdvancementDoneEvent` (Priority `HIGHEST`).
  - Pencegahan pengiriman chat ke channel publik (Global/Kingdom) saat vanish dengan notifikasi privat untuk memakai `/staffchat` (`/sc`).
  - Sinkronisasi status reflektif ke EssentialsX `User.setVanished(boolean)` dan TAB list.
- **Resiliensi Cache Profil Pemain (Zero Level Drop)**:
  - *Synchronous Fallback Loader* `loadOrCreate(uuid, name).join()` di `PlayerListener.onJoin()` dan resolusi proaktif `resolvePlayerData(uuid)` di `LevelManager` menjamin level dan gelar tidak pernah anjlok ke `Lv. 1 Citizen` saat pemain mengalami disconnect dan reconnect kilat.
- **Profil Tempur Real-Time (`/k info` & `/k profile`)**:
  - Lore skull pemain di slot 13 menampilkan ringkasan live Max HP, Base Attack, PvE Mastery (+50.0% Dmg / 10% Resis), dan Fair-Play PvP Profile.
- **Kedaulatan Wilayah Tanah (Sovereign Land Claims) & Upkeep Progresif (`/claim`)**:
  - `/claim`: Klaim wilayah chunk tanah berdaulat yang dinaungi panji kerajaan pemain.
  - `/claim gui`: Antarmuka visual 45-slot untuk mengelola brankas klaim, toggle flag wilayah, dan hierarki peran anggota.
  - **Formula Pajak Progresif**: $\text{Tarif Harian} = 100 \times (1 + (\text{Total Chunks} - 1) \times 0.15)$ untuk mencegah penimbunan tanah kosong liar.
  - **Aliran Kas Kerajaan**: 50% sewa disalurkan ke Kas Kerajaan pemain (`Kingdom Treasury`) dan 50% dibakar dari sirkulasi server (*money sink*).
  - **Masa Tenggang 72 Jam & Auto-Unclaim**: Status menunggak (`GRACE_PERIOD`) memberi waktu 3 hari disertai peringatan suara & judul sebelum klaim disita otomatis menjadi alam liar (*Wilderness*).
  - **Hak Istimewa Kedaulatan Upper Dimension Conclave**: Entitas dimensi atas (`ancestor`, `architect`, `overseer`, `warden`, `herald`) dan pemegang `apexsions.claim.unlimited` menikmati kuota tak terbatas (`∞`), bebas pajak sewa (`Rp 0/hari`), dan kebal dari masa tenggang maupun penyitaan otomatis sesuai kanon `LORE.md`.
  - **Granular Flags & Hierarki Peran**: Kontrol flag (`pvp`, `mob_spawn`, `fire_spread`, `explosions`, `greeting`, `farewell`) dan 4 tingkatan peran (`OWNER`, `MANAGER`, `BUILDER`, `VISITOR`).
  - **Pengepungan Perang Kerajaan (Siege Mode)**: Saat Kingdom War aktif, klaim musuh dapat diserbu jika pemilik atau anggotanya sedang online.
- **Sistem Moderasi Otoritatif Terpusat (Centralized Ban Engine)**:
  - Perintah otoritatif terpadu: `/ban`, `/tempban`, `/unban`, `/pardon`, `/banip`, `/unbanip`, `/checkban`, `/banlist`.
  - Mengeliminasi redundansi EssentialsX ban/kick commands dan memeriksa status sanksi pada level soket jaringan (`AsyncPlayerPreLoginEvent`) sebelum fase login AuthMe.
  - Terintegrasi penuh secara dua arah dengan Web Admin Azuriom (`/admin/players/{id}`) dan dashboard finansial teritorial (`/admin/claims`).
- **3D RPG Armory, Cosmetics & V5.5–V5.6 Native Java RPG UX**:
  - **3D Weapons Armory (`/weapon`) & Combat Stack**: `51` senjata/alat/perisai 3D unik dengan efek tebasan 3D serangan dasar bergaya Brutal Legends & `51` skill unik MythicMobs (`128` skill total aktif bersama `MythicLib 1.7.1`, `MMOItems 6.10.1`, `Oraxen 1.222.1`, `Vulcan 2.9.7.30`, `BetterModel`, `PacketEvents 2.15.0`).
  - **PacketEvents 0ms Cosmetics (`/cosmetics`)**: Tracking sayap mulus mengikuti badan & turun saat jongkok, plus virtual Armor Skin berbasis paket instan (`PlayerArmorChangeEvent`).
  - **Onboarding & Portal Gate**: Hub menit pertama (`/menu`), penguncian portal musiman Nether/End (`/ac portal`), Vote Party (`/vote party`), 7-day WIB Daily Streak (`/daily`), dan kalender event (`/events`).
  - **V5.5 Custom HUD & V5.6 7-Zone `ScreenChoreographer`**: BossBar Kompas 16-sektor, Ribbon Banners, 8 Painted Chest Menus (filler `PAPER` CMD `9901`), menu `/hud` 36-slot (11 toggle preferensi), 6 bingkai tooltip 9-slice (`legendary`, `mythic`, `secret`, `boss`, `arcane`, `royal`), `ActionBarArbiter` (`P4 > P3 > P2 > P1`), zero-disk `NativeToastManager`, `NativeDialogManager` (`/apexdialogcb`), 3D `FloatingCombatTextManager`, `ServerLinksManager` (ESC Pause + `/links`), `ApexsionsAudioManager` (`/music`, `14` audio OGG Vorbis), `/guide`, `/rules`, dan koreografi World Boss (`/ac bossbanner`).
  - **Live Resource Pack Java V5.6**: `https://web.apexsions.com/pack/apexsions-rp-55f7bd90.zip` (`19.52 MB`, SHA-1 `55f7bd900714cd8aa99f53bb91eb5e0a6513f04d`, UUID `dfc6a329-b764-4c23-a7e6-18ee8411b5ae`).
- **Sistem Keamanan Anti-Griefing, Anti-Xray & Redstone Watchdog**:
  - **Proteksi Anti-Griefing**: Membatalkan 100% perusakan/penempatan blok, pembakaran, dan pencurian kontainer oleh non-anggota berizin di wilayah berdaulat.
  - **Anti-Xray Ore Spike Tracker**: Memantau lonjakan penambangan bijih langka ($\ge 8$ bijih per 60 detik) serta reach hack ($> 5.8\text{m}$) dengan siaran alert audio-visual ke meja staf.
  - **Redstone Watchdog Engine**: Membekukan otomatis osilasi sirkuit redstone liar ($> 25$ pulsa per 2 detik) dengan partikel asap dan audio alert demi mempertahankan kestabilan 20 TPS server.

### 💬 ApexsionsChat
- **Interactive Chat ID-Card & Social Profile GUI (27-Slot)**:
  - Klik nama pemain di chat untuk membuka profil sosial: Rincian gelar, rank, kerajaan, level, saldo Rupiah, ping, serta tombol aksi cepat (`/msg`, `/trade`, `/mail send`, `/report`).
- **Staff Reports Investigation & Rapid Action Desk (54-Slot GUI)**:
  - `/reports`: Rincian tiket laporan, teleport ke TKP / posisi terlapor, perubahan status (Reviewing, Resolved, Dismissed), dan eksekusi sanksi 1-klik (Mute 10m, Warn, Kick, Ban 1h).
- **Channel Terisolasi & Preferensi Visual (`/channel settings`)**: Saluran Global, Kerajaan, dan Staf, dilengkapi GUI personal untuk toggle audio mention pings dan pemilihan channel.
- **Showcase Item Modern (`/showitem`)**: Menampilkan item tangan dengan hover tooltip interaktif tanpa kebocoran syntax tag.
- **Surat Offline (`/mail`)**: Mengirim dan membaca pesan untuk pemain yang sedang offline.
- **Chat Games & Siaran**: Mini game tebak kata & matematika berhadiah, serta pengumuman terjadwal.
- **Moderasi Keamanan Lapis Tiga**: Anti-Spam (Levenshtein rate limiter), Anti-Profanity (sensor kata kotor), Anti-Ad (blocker IP/Link), Exploit Blocker, Notifikasi Staf Real-time, dan Staff Reports Resolution GUI (`/reports`).
- **16 Pixel-Art Chat Emojis (`/emoji`) & Toast Announcements (V5.5–V5.6)**: Palet emoji pixel-art dengan cadangan Bedrock/Unicode serta opsi pengumuman berkala berbasis zero-disk advancement toast (`announcements.yml` `delivery: toast`).

### 💰 ApexsionsEconomy
- **Dual Currency Engine**: `Rupiah` (Rp) dan `Diamond` (♦) dengan pemformatan otomatis (`K`, `Jt`, `M`, `T`).
- **Starter Balance Terkalibrasi**: Saldo awal pemain baru diatur stabil sebesar **Rp 1.000** (Rupiah) dan 0 ♦ (Diamond) untuk menjaga daya beli sejak hari pertama.
- **Pasar Lelang (`/ah`)**: Jual-beli item bebas antar-pemain dengan sistem brankas klaim (*Escrow Claim*) untuk mencegah kehilangan item saat inventaris penuh.
- **Barter & Trade Terintegrasi Kerajaan (`/trade`)**:
  - Filter pemain sesama kerajaan secara otomatis.
  - Tombol toggle filter global.
  - Pajak transportasi lintas-kerajaan dipungut otomatis saat konfirmasi transaksi.

### 🎫 ApexsionsBattlepass
- **200 Level Hadiah**: 100 XP fixed per level dengan pewarisan klaim hadiah bertingkat (*Tier Inheritance*).
- **Pool Misi Masif**: 42 Misi Harian, 120 Misi Mingguan, dan 50 Misi Bulanan.
- **Toko Rotasi & Exp-Shop**: Penukaran BP-XP untuk item langka dengan batas pembelian per pemain.
- **Admin Visual Editor 54-Slot (`/abp`)**: Pengaturan reward, item shop, probabilitas kelangkaan, dan level langsung via GUI di dalam game.

### 🛒 ApexsionsShop
- **6 Kategori Lengkap**: `blocks.yml`, `farming.yml`, `food.yml`, `ores.yml`, `mob_drops.yml`, `dyes.yml`.
- **Eksklusivitas Diamond (Sell-Only)**: Pembelian Diamond ditiadakan dari toko (`buy-enabled: false`, hanya bisa dijual seharga Rp 250/butir) demi mewajibkan penambangan di kedalaman `Y < -40` dan perdagangan lelang bebas antar-pemain.
- **Penyesuaian Rasio Jual Bijih Solterra**: `SOLTERRA.ores-sell-ratio` diturunkan dari 65% menjadi **30%** untuk menekan laju inflasi pencetakan uang massal.
- **Stabilisasi Harga Komoditas**: Bebatuan dasar (Cobblestone, Stone, Dirt, Sand) distandarkan ke Rp 0.6 – 1.2/blok dan hasil tani massal (Sugar Cane, Carrot, Wheat) ke Rp 1.5 – 2.0/butir.
- **Harga Dinamis Cuaca & Kerajaan**: Harga berfluktuasi cerdas sesuai hujan/badai dan keunggulan komoditas kerajaan pembeli.
- **Badge Visual Tren Pasar & Dashboard (`/shop trends`)**: Indikator visual langsung pada lore item (`[PASOKAN MELIMPAH]`, `[LANGKA / PERMINTAAN TINGGI]`, `[EFEK CUACA]`, `[DISKON KERAJAAN]`) dan menu tren ekonomi khusus.
- **Price Clamping & Siaran Tren Pasar**: Batas pengaman harga (85% - 120%) dan siaran berkala komoditas BOOM/DIP.
- **Pajak Kerajaan**: Otomatis mengambil tarif pajak wilayah dari `ApexsionsCore` (Zenithar 18%, Solterra 20%, Sylvamoor 15%; fallback 10% jika tidak tersedia) dan disalurkan ke kas perbendaharaan kerajaan pemain.
- **UI Ramah Sentuh & Bedrock**: Kontrol navigasi di baris terbawah inventaris.
- **GUI Jual Cepat 45-Slot (`/sell` & `/sellgui`)**: Drag-and-drop banyak item sekaligus untuk langsung dijual.

### 🖼️ ApexsionsMedia
- **Render Banner Gambar Multi-Tile Async**: Mendukung PNG, JPG, JPEG dari file lokal atau URL web tanpa format ketat (dimensi & link opsional).
- **Penempatan & Kloning Fleksibel**:
  - `/media place <id>`: Memindahkan/memasang template banner ke dinding yang sedang dilihat via Raytracing.
  - `/media copy <idAsal> <idBaru>`: Menduplikasi konfigurasi banner ke instance baru.
  - `/media resize <id> <w> <h>`: Mengubah ukuran tile banner langsung.
- **Raytrace Line-of-Sight Hover Glowing**: Partikel bercahaya border & actionbar tooltip saat crosshair pemain mengarah ke banner.
- **Interaksi URL Fleksibel**: Pilihan mode Chat MiniMessage (`[🌐 BUKA URL]` & `[📋 SALIN LINK]`) atau GUI Konfirmasi 27-slot.
- **100% Vanilla & Bedrock Compatible**: Tanpa mod klien tambahan, didukung penuh oleh Geyser/Floodgate.

### ⚡ ApexsionsCustomEnchants
- **Dual-Currency Enchanter Gacha GUI (`/ce`)**:
  - Gacha buku sihir acak per tier (`SIMPLE`, `UNIQUE`, `ELITE`, `ULTIMATE`, `LEGENDARY`, `FABLED`).
  - Mendukung mata uang **Rupiah** dan **Diamond** via `ApexsionsEconomyAPI`.
  - Tier `HEROIC` dikunci sebagai **Coming Soon** dengan visual interaktif eksklusif.
- **Toko Buku Sihir Spesifik 54-Slot (`/ce shop`)**:
  - Pembelian langsung buku sihir yang diinginkan dengan harga 3x lipat dari gacha acak tier tersebut.
  - Peluang sukses terkalibrasi tetap **50%** di semua tier untuk menjaga stabilitas gameplay.
- **182 Custom Enchantments Lintas 7 Tier**:
  - Efek tempur & utilitas: Bleed, Lifesteal, Vampire, Cleave, Rage, Blind, Paralyze, Disarm, Cactus, Enlightened, Inquisitive, Obsidianshield, Overload, Phoenix, AutoSmelt, Telepathy, MultiArrow, Sniper, Unbreakable, dll.
- **Magic Dust & Protection Scrolls**:
  - **Mystery Dust**: Klik kanan untuk mengungkap Magic Dust atau Failed Secret Dust.
  - **Magic Dust**: Menambah success rate buku sihir (+1% hingga +15%) saat di-drag-and-drop.
  - **White Scroll**: Melindungi item dari kehancuran saat tempaan sihir gagal.
  - **Black Scroll**: Mengekstrak custom enchant dari senjata/armor secara aman menjadi buku sihir.
- **Central Admin Hub GUI (`/ace`)**:
  - Mengetik `/ace` langsung membuka dashboard administrasi utama 45-slot.
  - `/ace enchants`: Replika persis katalog `/ae admin` dari AdvancedEnchantments (45 sihir per halaman, pencarian nama/id, klik kiri untuk mendapatkan buku, klik kanan untuk menempa langsung ke item tangan).
  - `/ace create`: Interactive Builder untuk membuat item kustom (base material, custom enchants, vanilla enchants) sekaligus **Custom Armor Set Bonus** non-kit.
  - `/ace pricing`: Pengaturan harga gacha per tier, toggle Rupiah/Diamond, multiplier toko spesifik, dan peluang sukses buku.
  - `/ce tinkerer`: Antarmuka Tinkerer Kerajaan (Coming Soon).

### 🎁 ApexsionsCrates
- **Crate Keys Official Web & In-Game Shop (`/crateshop`)**:
  - GUI visual 27-slot pembelian kunci peti (Tier Wanderer hingga Sions/Apex).
  - Mendukung pembelian via saldo Rupiah dan Diamond terintegrasi `ApexsionsEconomyAPI`.
- **Luxury Opening Animations & Pity Milestones**:
  - Sistem animasi pembukaan berbasis paket (PacketEvents / ProtocolLib) halus tanpa lag server.
  - Progresi akumulasi pembukaan peti (*Milestone progression*) untuk menjamin reward langka setelah jumlah pembukaan tertentu.
- **Integrasi Penuh Ekosistem Apexsions**:
  - Pemberian hadiah kustom otomatis: Custom Enchants, Battlepass XP, Diamond voucher, dan Kit voucher.

### 🎣 ApexsionsFishing
- **AFK Fishing & Active Reel Engine**:
  - Mode santai AFK fishing dan mekanik tarikan interaktif (*Active Reel*) yang menantang kecepatan reaksi pemain.
- **Rarity & Weight Engine 6-Tier**:
  - Klasifikasi tangkapan: `COMMON`, `UNCOMMON`, `RARE`, `EPIC`, `LEGENDARY`, `SECRET`.
  - Bobot gram realistis per spesies yang mempengaruhi nilai jual pasar secara proporsional.
- **Virtual Bait Quota System (`/fish bait` / `BaitShopGUI`)**:
  - Kuota umpan virtual tersimpan aman di database tanpa memakan ruang tas inventaris.
  - Memberikan bonus peluang gigitan instan dan peluang menangkap ikan langka berbobot raksasa.
- **Native Dialog Admin Rod Creator GUI (`AdminRodCreatorGUI`)**:
  - Pembuatan joran kustom admin berbasis `NativeDialogAdapter` dan antarmuka numerik aman tanpa bug crash anvil.
- **Fishing Vault Storage 54-Slot (`/vault`)**:
  - Brankas penyimpanan tangkapan ikan eksklusif per pemain yang dapat ditingkatkan kapasitasnya (`VaultShopGUI`).
- **Fish Market & Instant Delivery (`/fish sell`)**:
  - Penjualan langsung seluruh isi brankas atau inventaris ke pasar ikan terintegrasi `ApexsionsEconomy` (Rupiah/Diamond).
- **Auto-Catch Rods & Upgrade Engine (`/fish shop`)**:
  - Joran khusus bertingkat dengan durabilitas kustom, percepatan waktu gigitan, dan peluang auto-reel.

---

## 📜 3. Master Command List & Permissions Matrix

### 👑 Modul ApexsionsCore
| Perintah | Alias | Deskripsi | Hak Akses (Permission) | Default |
| :--- | :--- | :--- | :--- | :---: |
| `/admingui` | `/apexadmin`, `/aadmin`, `/aa` | **Master Admin Hub Terpusat** (Dashboard 54-slot seluruh suite) | `apexsions.admin.gui` | `op` |
| `/admingui player <p>`| - | Membuka Deep Player Inspector (Level, Saldo, Kerajaan, Inv) | `apexsions.admin.gui` | `op` |
| `/admingui warp` | - | Pintasan langsung ke Admin Warp Management GUI | `apexsions.admin.gui` | `op` |
| `/admingui economy` | - | Pintasan langsung ke Admin Economy Controls | `apexsions.admin.gui` | `op` |
| `/admingui pass` | - | Pintasan langsung ke BattlePass Visual Editor | `apexsions.admin.gui` | `op` |
| `/admingui shop` | - | Pintasan langsung ke Dashboard Tren Pasar Toko | `apexsions.admin.gui` | `op` |
| `/admingui media` | - | Pintasan langsung ke Media Banner Admin GUI | `apexsions.admin.gui` | `op` |
| `/admingui reload` | - | Me-reload konfigurasi terpusat seluruh suite | `apexsions.admin.gui` | `op` |
| `/lobby` | `/hub` | Teleportasi ke lobi utama server (Multiverse-ready) | `apexsionscore.command.lobby` | `true` |
| `/warp [nama]` | `/warps` | Membuka GUI navigasi warp 54-slot atau teleport langsung | `apexsionscore.command.warp` | `true` |
| `/warpmgr` | `/warpadmin`, `/warp admin` | Membuka Interactive Admin Warp Management GUI | `apexsionscore.warp.admin` | `op` |
| `/warp set <nama> [kat]` | - | Membuat warp baru di lokasi berdiri | `apexsionscore.warp.admin` | `op` |
| `/warp delete <nama>` | `/warp del` | Menghapus warp dari database server | `apexsionscore.warp.admin` | `op` |
| `/kingdom` | `/k`, `/region` | Membuka profil dan status kerajaan pemain | `apexsionscore.command.region` | `true` |
| `/kingdom choose` | `/k select` | Membuka menu pemilihan 3 kerajaan | `apexsionscore.command.region` | `true` |
| `/kingdom top` | `/k leaderboard`| Membuka Hall of Fame & Leaderboard GUI klasemen kerajaan | `apexsionscore.command.level` | `true` |
| `/kingdom setspawn <k>`| `/k setspawn` | Menetapkan titik spawn ibukota kerajaan (Admin) | `apexsionscore.admin` | `op` |
| `/kingdom setking <k> <p>`| - | Menobatkan Raja Tertinggi kerajaan (Admin) | `apexsionscore.admin` | `op` |
| `/kingdom unsetking <k>`| `/kingdom removeking` | Mencabut gelar Raja kerajaan (Admin) | `apexsionscore.admin` | `op` |
| `/level` | `/lvl`, `/profile`, `/exp`, `/rewards` | Membuka GUI progress bar level & hadiah | `apexsionscore.command.level` | `true` |
| `/xpguide` | - | Panduan detail 16 sumber perolehan XP | `apexsionscore.command.level` | `true` |
| `/titles` | `/tags`, `/title`, `/tag` | Membuka Title Vault GUI untuk memasang gelar & badge | `apexsionscore.command.titles` | `true` |
| `/cosmetics` | `/auras`, `/trails`, `/aura`, `/trail` | Membuka Particle Cosmetics GUI (Head Auras, Trails, Kill FX) | `apexsionscore.command.cosmetics` | `true` |
| `/rtp` | `/wild`, `/wilderness`, `/krtp` | Teleportasi acak aman di wilayah kerajaan sendiri | `apexsionscore.command.rtp` | `true` |
| `/ac reload` | `/apexsionscore reload`, `/kc reload` | Memuat ulang seluruh file konfigurasi Core, Ranks & Rewards | `apexsionscore.admin` | `op` |
| `/ac setspawn <kingdom>`| `/ac setcapital` | Menetapkan koordinat spawn ibukota kerajaan di lokasi berdiri | `apexsionscore.admin` | `op` |
| `/ac war start <K1> <K2> [m]`| - | Memulai perang resmi antar kerajaan (Admin) | `apexsionscore.admin` | `op` |
| `/ac war stop` | - | Menghentikan perang kerajaan aktif (Admin) | `apexsionscore.admin` | `op` |
| `/ac war status` | - | Memeriksa status aktif perang kerajaan (Admin) | `apexsionscore.admin` | `op` |
| `/ac setlevel <p> <lvl>`| `/kc setlevel` | Mengatur level pemain langsung (Admin - Online & Offline) | `apexsionscore.admin` | `op` |
| `/ac addxp <p> <amt>` | `/kc addxp` | Menambahkan XP pemain langsung (Admin - Online & Offline) | `apexsionscore.admin` | `op` |
| `/ac setkingdom <p> <k>`| `/kc setk` | Memindahkan kerajaan pemain seketika (Admin) | `apexsionscore.admin` | `op` |
| `/ac setlobby` | `/kc setlobby` | Mengatur titik spawn lobi saat ini (Multiverse-ready) | `apexsionscore.admin` | `op` |
| `/ac info <p>` | `/kc info` | Memeriksa data progresi & kerajaan pemain (Admin) | `apexsionscore.admin` | `op` |
| `/link [pin]` | `/tautkan` | Menautkan akun in-game dengan portal web Azuriom | `apexsionscore.command.link` | `true` |
| `/kits` | `/kit` | Membuka antarmuka kit kerajaan (Preview & Klaim) | `apexsionscore.command.kits` | `true` |
| `/kits preview <id>` | - | Melihat isi item & armor set bonus suatu kit | `apexsionscore.command.kits` | `true` |
| `/kits create <id>` | - | Membuka GUI Pembuat Kit Admin (Validasi 1 full set armor) | `apexsionscore.admin` | `op` |
| `/kits delete <id>` | - | Menghapus kit kerajaan dari sistem | `apexsionscore.admin` | `op` |
| `/kits list` | - | Menampilkan daftar seluruh kit aktif | `apexsionscore.admin` | `op` |
| `/kits resetcd <p> <id>` | - | Mereset cooldown kit pemain tertentu | `apexsionscore.admin` | `op` |
| `/claim` | - | Mengklaim chunk tanah tempat berdiri menjadi wilayah berdaulat | `apexsions.claim.use` | `true` |
| `/claim gui` | `/claim menu` | Membuka antarmuka manajemen wilayah 45-slot (Bank, Flags, Anggota) | `apexsions.claim.use` | `true` |
| `/claim unclaim` | `/unclaim` | Melepas klaim chunk tempat berdiri kembali ke alam liar | `apexsions.claim.use` | `true` |
| `/claim deposit <amt>` | `/claim bank` | Menyetor saldo Rupiah ke brankas wilayah untuk membayar sewa upkeep | `apexsions.claim.use` | `true` |
| `/claim withdraw <amt>` | - | Menarik saldo Rupiah dari brankas wilayah (Khusus Owner) | `apexsions.claim.use` | `true` |
| `/claim add <p>` | `/claim invite` | Mengundang pemain menjadi anggota wilayah | `apexsions.claim.use` | `true` |
| `/claim remove <p>` | `/claim kick` | Menghapus keanggotaan pemain dari wilayah | `apexsions.claim.use` | `true` |
| `/claim role <p> <role>` | - | Mengatur peran anggota (`BUILDER`, `MANAGER`) | `apexsions.claim.use` | `true` |
| `/claim flag <flag> <val>` | - | Mengatur flag wilayah (`pvp`, `mob_spawn`, `explosions`, dll) | `apexsions.claim.use` | `true` |
| `/claim list` | - | Menampilkan daftar seluruh petak wilayah yang dimiliki | `apexsions.claim.use` | `true` |
| `/claim admin` | `/aclaim` | Panel administrasi klaim tanah seluruh server (Admin) | `apexsions.claim.admin` | `op` |
| `/ban <p> [alasan]` | - | Menjatuhkan sanksi ban permanen terpusat ke pemain | `apexsions.ban` | `op` |
| `/tempban <p> <dur> [al]`| - | Menjatuhkan sanksi ban sementara (e.g. 1d, 7d, 30d) | `apexsions.tempban` | `op` |
| `/unban <p>` | `/pardon` | Mencabut sanksi ban pemain terdaftar | `apexsions.unban` | `op` |
| `/banip <ip/p> [alasan]` | - | Menjatuhkan sanksi ban IP terpusat | `apexsions.banip` | `op` |
| `/unbanip <ip>` | `/pardonip` | Mencabut sanksi ban IP | `apexsions.unbanip` | `op` |
| `/checkban <p>` | - | Memeriksa status sanksi aktif, alasan, dan durasi ban pemain | `apexsions.checkban` | `op` |
| `/banlist` | - | Menampilkan daftar riwayat dan pemain yang sedang ter-ban | `apexsions.banlist` | `op` |

### 💬 Modul ApexsionsChat
| Perintah | Alias | Deskripsi | Hak Akses (Permission) | Default |
| :--- | :--- | :--- | :--- | :---: |
| `/channel [settings]` | `/ch` | Mengganti channel obrolan atau buka preferensi GUI | `apexsionschat.channel` | `true` |
| `/channel profile <p>`| - | Membuka antarmuka interaksi profil sosial pemain (ID-Card) | `apexsionschat.channel` | `true` |
| `/g [pesan]` | `/global` | Berbicara di obrolan Global | `apexsionschat.channel.global` | `true` |
| `/kc [pesan]` | `/kchat`, `/kingdomchat` | Berbicara di obrolan Kerajaan | `apexsionschat.channel.kingdom` | `true` |
| `/sc [pesan]` | `/staffchat` | Berbicara di obrolan Staf | `apexsionschat.channel.staff` | `op` |
| `/showitem` | `/item`, `/i`, `/hand` | Memamerkan item di tangan ke obrolan | `apexsionschat.showitem` | `true` |
| `/mail send <p> <pesan>`| - | Mengirim surat offline ke pemain | `apexsionschat.mail` | `true` |
| `/mail read` | `/inbox` | Membaca kotak masuk surat offline | `apexsionschat.mail` | `true` |
| `/mail clear` | - | Menghapus seluruh pesan di kotak masuk | `apexsionschat.mail` | `true` |
| `/report <p> <alasan>`| - | Melaporkan pemain yang melanggar aturan | `apexsionschat.report` | `true` |
| `/reports` | `/reportlist` | Membuka antarmuka resolusi laporan meja staf 54-slot | `apexsionschat.staff.reports` | `op` |
| `/apexsionschat reload`| `/chatadmin reload`, `/acchat reload` | Memuat ulang konfigurasi chat, games & pengumuman (Admin) | `apexsionschat.admin` | `op` |
| `/apexsionschat mute` | `/acchat lock` | Mengunci obrolan global server (Admin) | `apexsionschat.admin` | `op` |
| `/apexsionschat clear`| - | Membersihkan layar obrolan pemain (Admin) | `apexsionschat.admin` | `op` |
| `/apexsionschat game start`| - | Memulai paksa chat game mini-event (Admin) | `apexsionschat.admin` | `op` |
| `/apexsionschat announce`| - | Menyiarkan pengumuman berkala berikutnya instan (Admin) | `apexsionschat.admin` | `op` |

### 💰 Modul ApexsionsEconomy
| Perintah | Alias | Deskripsi | Hak Akses (Permission) | Default |
| :--- | :--- | :--- | :--- | :---: |
| `/economy` | `/eco`, `/bal`, `/uang` | Membuka menu saldo. Mendukung `/eco <give\|take\|set>` (Console & Player) | `apexsionseconomy.use` | `true` |
| `/economy top` | `/bal top`, `/eco leaderboard` | Menampilkan papan peringkat kekayaan server | `apexsionseconomy.use` | `true` |
| `/pay <p> <amt> [curr]` | `/transfer`, `/kirimuang` | Mentransfer uang ke pemain lain | `apexsionseconomy.pay` | `true` |
| `/ah` | `/lelang`, `/auction` | Membuka pasar lelang & brankas escrow | `apexsionseconomy.ah` | `true` |
| `/trade [pemain]` | `/barter`, `/tukar` | Membuka menu barter item & saldo | `apexsionseconomy.trade` | `true` |
| `/trade toggle` | - | Mengaktifkan/menonaktifkan request trade | `apexsionseconomy.trade` | `true` |
| `/ecoadmin reload` | `/apexeconomy reload`, `/adminpay reload` | Memuat ulang konfigurasi ekonomi & mata uang (Admin) | `apexsionseconomy.admin` | `op` |
| `/ecoadmin give <p> <amt> [curr]`| `/eco give` | Menambah saldo Rupiah/Diamond pemain (Admin & Console) | `apexsionseconomy.admin` | `op` |
| `/ecoadmin take <p> <amt> [curr]`| `/eco take` | Mengurangi saldo Rupiah/Diamond pemain (Admin & Console) | `apexsionseconomy.admin` | `op` |
| `/ecoadmin set <p> <amt> [curr]` | `/eco set` | Mengatur saldo Rupiah/Diamond pemain (Admin & Console) | `apexsionseconomy.admin` | `op` |

### 🎫 Modul ApexsionsBattlepass
| Perintah | Alias | Deskripsi | Hak Akses (Permission) | Default |
| :--- | :--- | :--- | :--- | :---: |
| `/bp` | `/battlepass` | Membuka antarmuka 200 level BattlePass | `apexsionsbattlepass.use` | `true` |
| `/bp info` | `/bp stats`, `/bp level`, `/bp progress` | Menampilkan level, pass tertinggi, dan progress XP | `apexsionsbattlepass.use` | `true` |
| `/bp quests` | `/bp quest` | Membuka daftar misi harian/mingguan/bulanan | `apexsionsbattlepass.use` | `true` |
| `/bp rewards` | `/bp pass`, `/bp passes` | Membuka menu klaim hadiah & tingkatan pass | `apexsionsbattlepass.use` | `true` |
| `/bp shop` | `/bp store` | Membuka toko rotasi BattlePass | `apexsionsbattlepass.use` | `true` |
| `/bp season` | - | Memeriksa status & sisa waktu season aktif | `apexsionsbattlepass.use` | `true` |
| `/abp` | `/bpadmin`, `/adminbp` | Membuka panel kontrol visual editor 54-slot | `apexsionsbattlepass.admin` | `op` |
| `/abp reload` | - | Memuat ulang seluruh file konfigurasi BP (Admin) | `apexsionsbattlepass.admin` | `op` |
| `/abp givepass <p> <pass>`| - | Memberikan pass (`citizen`/`sio`/`exsio`) ke pemain (Admin) | `apexsionsbattlepass.admin` | `op` |
| `/abp setlevel <p> <lvl>`| - | Mengatur level BattlePass pemain (Admin) | `apexsionsbattlepass.admin` | `op` |
| `/abp addxp <p> <amt>` | - | Memberikan poin BP-XP ke pemain (Admin) | `apexsionsbattlepass.admin` | `op` |
| `/abp currency <p> <add\|set\|take> <amt>` | `/abp resetrefresh` | Mengelola Battle Coins & refresh kuota toko (Admin) | `apexsionsbattlepass.admin` | `op` |
| `/abp season <...>` | - | Mengelola status & periode season aktif (Admin) | `apexsionsbattlepass.admin` | `op` |
| `/abp reset <p>` | - | Mereset total progresi BattlePass pemain (Admin) | `apexsionsbattlepass.admin` | `op` |

### 🛒 Modul ApexsionsShop
| Perintah | Alias | Deskripsi | Hak Akses (Permission) | Default |
| :--- | :--- | :--- | :--- | :---: |
| `/shop` | `/pasar`, `/toko`, `/store` | Membuka menu utama 6 kategori toko | `apexsionsshop.use` | `true` |
| `/shop trends` | - | Membuka dashboard tren pasar & indikator fluktuasi | `apexsionsshop.use` | `true` |
| `/shop <kategori>` | `/pasar <kat>` | Membuka kategori toko spesifik | `apexsionsshop.use` | `true` |
| `/shop reload` | `/pasar reload` | Memuat ulang kategori & pasar dinamis (Admin) | `apexsionsshop.admin` | `op` |
| `/sell` | `/sellgui`, `/jual` | Membuka GUI jual cepat 45-slot drag-and-drop | `apexsionsshop.sell` | `true` |
| `/sellall` | `/jualsemua` | Menjual seluruh item cocok di inventaris | `apexsionsshop.sell` | `true` |
| `/sellhand` | `/jualtangan` | Menjual item yang sedang dipegang | `apexsionsshop.sell` | `true` |

### 🖼️ Modul ApexsionsMedia
| Perintah | Alias | Deskripsi | Hak Akses (Permission) | Default |
| :--- | :--- | :--- | :--- | :---: |
| `/media create <id> <src> [w] [h] [url] [mode]` | `/banner create` | Memasang banner baru di lokasi target | `apexsionsmedia.admin` | `op` |
| `/media place <id>` | `/banner place`, `/media paste` | Memasang banner ke dinding target via Raytracing | `apexsionsmedia.admin` | `op` |
| `/media copy <idAsal> <idBaru>` | `/banner copy`, `/media clone` | Menduplikasi pengaturan banner ke instance baru | `apexsionsmedia.admin` | `op` |
| `/media move <id>` | `/banner move`, `/media moveto` | Memindahkan lokasi banner yang ada | `apexsionsmedia.admin` | `op` |
| `/media resize <id> <w> <h>` | `/banner resize` | Mengubah ukuran lebar & tinggi banner | `apexsionsmedia.admin` | `op` |
| `/media setlink <id> [url\|none] [mode]` | `/banner setlink` | Mengatur tautan URL interaktif banner | `apexsionsmedia.admin` | `op` |
| `/media delete <id>` | `/banner delete`, `/media remove` | Menghapus banner dan entity terkait | `apexsionsmedia.admin` | `op` |
| `/media list` | `/banner list` | Menampilkan daftar seluruh banner aktif | `apexsionsmedia.admin` | `op` |
| `/media reload` | `/banner reload` | Memuat ulang konfigurasi & render banner | `apexsionsmedia.admin` | `op` |
| `/media gui` | `/media admin`, `/banner gui` | Membuka Interactive Media Admin Management GUI | `apexsionsmedia.admin` | `op` |

### ⚡ Modul ApexsionsCustomEnchants
| Perintah | Alias | Deskripsi | Hak Akses (Permission) | Default |
| :--- | :--- | :--- | :--- | :--- |
| `/ce` | `/customenchants`, `/enchanter` | Membuka Enchanter Gacha Utama (Rupiah/Diamond) | `apexsions.customenchants.use` | `true` |
| `/ce shop` | `/ce toko` | Membuka Toko Buku Sihir Spesifik (3x harga, 50% sukses) | `apexsions.customenchants.use` | `true` |
| `/ce tinkerer` | - | Membuka antarmuka Tinkerer Kerajaan (Coming Soon) | `apexsions.customenchants.use` | `true` |
| `/ace` | `/apexsionscustomenchants`, `/aceadmin` | Membuka Central Admin GUI Hub (Dashboard Terpusat) | `apexsions.admin` | `op` |
| `/ace enchants` | - | Membuka Katalog interaktif custom enchant (45 enchant/page) | `apexsions.admin` | `op` |
| `/ace create` | - | Interactive Item, Custom Enchant, & Armor Set Bonus Builder | `apexsions.admin` | `op` |
| `/ace pricing` | - | Atur harga gacha tier, mata uang, multiplier toko, & odds | `apexsions.admin` | `op` |
| `/ace givebook <p> <enchant> <lvl>` | - | Memberikan buku custom enchant ke pemain | `apexsions.admin` | `op` |
| `/ace givedust <p> <type> [rate]` | - | Memberikan Mystery Dust atau Magic Dust ke pemain | `apexsions.admin` | `op` |
| `/ace givescroll <p> <type>` | - | Memberikan White Scroll atau Black Scroll ke pemain | `apexsions.admin` | `op` |
| `/presets` | `/preset`, `/acepresets` | Membuka menu preset armor & tool set tersimpan | `apexsions.admin` | `op` |
| `/ace reload` | - | Memuat ulang seluruh konfigurasi custom enchants | `apexsions.admin` | `op` |

### 🎁 Modul ApexsionsCrates
| Perintah | Alias | Deskripsi | Hak Akses (Permission) | Default |
| :--- | :--- | :--- | :--- | :--- |
| `/crateshop` | `/keyshop`, `/cratekeyshop` | Membuka Toko Pembelian Crate Keys Resmi Apexsions | `apexsionscrates.command.menu` | `true` |
| `/crateshop admin` | `/crateshop manage` | Membuka GUI admin toko kunci peti | `apexsions.crates.admin` | `op` |
| `/crateshop reload` | - | Memuat ulang konfigurasi toko kunci peti | `apexsions.crates.admin` | `op` |

### 🎣 Modul ApexsionsFishing
| Perintah | Alias | Deskripsi | Hak Akses (Permission) | Default |
| :--- | :--- | :--- | :--- | :---: |
| `/fish` | `/fishing`, `/mancing` | Membuka menu utama perikanan Apexsions | `apexsions.fishing.use` | `true` |
| `/fish bait` | `/fish umpan` | Membuka Toko Kuota Umpan Virtual (`BaitShopGUI`) | `apexsions.fishing.use` | `true` |
| `/fish shop` | `/fish toko` | Membuka katalog & peningkatan joran kustom (`RodShopGUI`) | `apexsions.fishing.use` | `true` |
| `/fish sell` | `/fish jual` | Menjual hasil tangkapan ikan secara instan | `apexsions.fishing.use` | `true` |
| `/fish top` | `/fish leaderboard`, `/fish peringkat` | Papan peringkat nelayan terbaik | `apexsions.fishing.use` | `true` |
| `/vault` | `/fishvault`, `/fvault` | Membuka Brankas Penyimpanan Ikan | `apexsions.fishing.vault` | `true` |
| `/fish creator` | `/fish create` | Membuka Native Dialog Admin Rod Creator GUI | `apexsions.fishing.admin` | `op` |
| `/fish admin` | - | Membuka Admin Hub GUI perikanan | `apexsions.fishing.admin` | `op` |
| `/fish reload` | - | Memuat ulang seluruh konfigurasi perikanan | `apexsions.fishing.admin` | `op` |

### 🔐 Modul Autentikasi Lintas Platform (FastLogin + Floodgate + AuthMe)
| Perintah | Alias | Deskripsi | Hak Akses (Permission) | Default |
| :--- | :--- | :--- | :--- | :---: |
| `/premium` | `/prem`, `/loginfast` | Menandai akun sebagai Java Premium (konfirmasi 2x + 1x kick by-design) | `fastlogin.bukkit.command.premium` | `true` |
| `/cracked <player>` | `/unpremium` | Memulihkan akun terkunci ke login password AuthMe (Staf Warden+) | `fastlogin.bukkit.command.cracked` | `op` |
| `/fldelete <player>` | - | Menghapus profil cache pemain dari FastLogin.db | `fastlogin.bukkit.command.delete` | `op` |

---

## 🛠️ 4. Kompilasi Cloud & Build Otomatis

Gunakan **GitHub Actions Cloud Build** (`.github/workflows/build.yml`) sebagai jalur utama:

```powershell
# 1. Cek status build cloud & server Raznar:
python scripts/cloud_deploy.py status

# 2. Picu build plugin tertentu di cloud GitHub (otomatis staging ke Raznar /plugins/update/):
python scripts/cloud_deploy.py trigger ApexsionsCore
python scripts/cloud_deploy.py trigger changed

# 3. Tarik langsung JAR terbaru dari GitHub Release ke Raznar (0 byte kuota laptop):
python scripts/cloud_deploy.py pull ApexsionsCore

# 4. Fallback kompilasi lokal offline (hanya jika benar-benar diperlukan):
powershell -ExecutionPolicy Bypass -File .\Minecraft\build.ps1 Core -Offline
```

Output build cloud tersedia di GitHub Release `plugins-latest` (dan lokal fallback di `Minecraft/build/libs/<Plugin>-1.0.0.jar`).

---

## 📚 5. Indeks Dokumentasi Lengkap (`docs/`)

Untuk panduan teknis mendalam per modul dan ekosistem, silakan baca dokumentasi di folder `docs/`:
- 👑 [**ApexsionsCore Manual**](docs/APEXSIONS_CORE.md)
- 💬 [**ApexsionsChat Manual**](docs/APEXSIONS_CHAT.md)
- 💰 [**ApexsionsEconomy Manual**](docs/APEXSIONS_ECONOMY.md)
- 🎫 [**ApexsionsBattlepass Manual**](docs/APEXSIONS_BATTLEPASS.md)
- 🛒 [**ApexsionsShop Manual**](docs/APEXSIONS_SHOP.md)
- 🖼️ [**ApexsionsMedia Manual**](docs/APEXSIONS_MEDIA.md)
- ✨ [**ApexsionsCustomEnchants Manual**](docs/APEXSIONS_CUSTOMENCHANTS.md)
- 🎁 [**ApexsionsCrates Manual**](docs/APEXSIONS_CRATES.md)
- 🎣 [**ApexsionsFishing Manual**](docs/APEXSIONS_FISHING.md)
- 🏛️ [**Ecosystem Architecture Guide**](docs/ECOSYSTEM_ARCHITECTURE.md)
- 🔌 [**WebBridge & Platform API Reference**](docs/API.md)
- 🌟 [**PlaceholderAPI Reference Guide**](docs/placeholders/README.md)
- 📜 [**Engineering Rules (AGENTS.md & GEMINI.md)**](GEMINI.md)
- 🗄️ [**PostgreSQL Economy Integration Guide**](docs/ECONOMY_INTEGRATION_POSTGRESQL.md)
- 🗄️ [**PostgreSQL Battlepass Integration Guide**](docs/BATTLEPASS_INTEGRATION_POSTGRESQL.md)
- 🎮 [**Minecraft Plugin Suite Technical Manual**](Minecraft/DOKUMENTASI.md)
- 🛡️ [**Apexsions Admin & Operations Guide**](Website/ADMIN_GUIDE.md)

---

## 🏛️ 6. Lore Agung & Kesinambungan Narasi Dunia Apexsions (The Canonical Lore)

Seluruh sistem gameplay, arsitektur plugin, dan desain ekonomi di server didasarkan pada kesinambungan narasi dunia **Apexsions — The Peak Civilizations**:

### A. Kisah Kehancuran Sions & Eksodus Tiga Peradaban
Di masa purba, seluruh benua bernaung di bawah imperium raksasa yang makmur: **Kekaisaran Kuno Sions**. Kejayaan peradaban ini hancur seketika ketika sang penguasa tertinggi memaksakan pemanfaatan energi terlarang dari dimensi kegelapan (*Dark Dimension*) demi memperkuat bala tentara kekaisaran. Percobaan tersebut merobek batas dimensi (*The Cosmic Rift*), memicu malapetaka kosmis yang meratakan ibukota Sions menjadi puing-puing terkutuk.

Dari reruntuhan tersebut, sisa-sisa penduduk terpecah menjadi tiga peradaban besar dengan karakteristik geografis, kelebihan (*Buff*), dan kelemahan (*Debuff*) unik:

1. **👑 Zenithar (Cakrawala Timur / Zenith Peak)**:
   - **Latar Belakang**: Dinasti bangsawan, keluarga kerajaan Sions yang selamat, dan ordo kavaleri suci yang hijrah ke pegunungan kristal timur.
   - **Filosofi**: Kemuliaan, garis keturunan murni, tata krama, dan benteng pertahanan tak tertembus.
   - **Spesialisasi**: Pusat perbankan, pasar lelang, diskon perbendaharaan istana, dan pertahanan reduksi (*Buff: Speed +8%, Luck +15%, [Royal Discipline] Damage +6%, [Royal Aegis] 20% Reduksi Damage Masuk, Diskon 30% Pajak Lelang, Bunga Bank +25%, Diskon 15% Blok Toko; Debuff: Kerentanan Racun & Wither +15%, +12% Cepat Lapar, -10% Kecepatan Menambang, Biaya Tempa Anvil +1 EXP*).
2. **⚔️ Solterra (Kawah Cadas Vulkanik Selatan)**:
   - **Latar Belakang**: Aliansi magician tempur, alkemis penjinak elemen, dan ksatria perang garis depan yang mendirikan kota di tanah vulkanik dan gurun emas tandus.
   - **Filosofi**: Kekuatan mutlak, disiplin tempur, dan penguasaan api serta sihir destruktif.
   - **Spesialisasi**: Kerusakan kritis tinggi, peleburan bijih ekstrem, dan sihir serang (*Buff: Attack Damage, Critical Hit, Mining Haste; Debuff: -2 HP Darah, Rentan Kerusakan, Cepat Lapar*).
3. **🌿 Sylvamoor (Rimba Belantara Kanopi Barat)**:
   - **Latar Belakang**: Kaum pekerja, penjelajah, pemburu, dan petarung non-magis yang berbaur dengan alam belantara barat kanopi purba.
   - **Filosofi**: Kemandirian, keharmonisan botani, dan kelincahan bertahan hidup.
   - **Spesialisasi**: Vitalitas tinggi, hasil alam melimpah, dan pertahanan alami (*Buff: +2 HP Darah, High Defense, Luck, Foraging Drop Rate; Debuff: Mabuk Ketinggian, Rentan Api*).

---

## ⚔️ 7. Ekosistem PVE: Reruntuhan Kuno Sions & Integrasi MythicMobs Raid

Di pusat alam liar (Wilderness) yang memisahkan ketiga kerajaan, terdapat wilayah tak bertuan yang menyimpan sisa-sisa peradaban masa lalu: **Reruntuhan Kuno Sions** (*The Forbidden Sanctum of Sions*).

1. **PVE Level Scaling di Wilderness**:
   - Seluruh monster di alam liar memiliki level (Lv. 10–30) dengan sistem drop yang memberi poin XP leveling di `ApexsionsCore`.
2. **Penjaga Elit Reruntuhan (Dungeon Encounters)**:
   - **`SionsVoidAssassin` (Lv. 40)**: Pembunuh bayangan dengan kemampuan *ShadowStep* (teleportasi senyap ke belakang punggung pemain).
   - **`SionsRuinSentinel` (Lv. 55)**: Golem raksasa dengan jurus gempa bumi *GroundShatter* dan meriam peledak *VoidMortar*.
   - **`SionsCultistPriest` (Lv. 45)**: Rahib pemuja kegelapan yang memulihkan darah pasukan Sions di sekitarnya.
3. **World Raid Boss: Emperor Valerius, The Void-Touched (Lv. 100)**:
   - Pertarungan 3-Fase dengan indikator bahaya telegraphed di tanah sebelum ledakan void.
   - Fase kebal perisai dimensi (*Invulnerability Shield*) yang memanggil minion pelindung tahta.
   - Fase amarah (*Enrage*) saat HP < 25% yang memicu hujan meteor kegelapan (*Void Cataclysm*).
4. **Relik Kuno & Sirkulasi Ekonomi**:
   - **Pecahan Relik Kuno Sions (`SionsAncientRelic`)** & **Inti Dimensi Gelap (`CorruptedDarkCore`)** menjadi mata uang barang berharga tinggi di pasar lelang (`/ah`) dan toko dinamis.
   - **Senjata Legendaris `ValeriusVoidblade`** & **`CrownOfSions`** menjadi target trofi prestise tertinggi antar-kerajaan.

---

## 🗺️ 8. Master Roadmap & Visi Jangka Panjang Ekosistem Apexsions

Perjalanan pengembangan Apexsions dirancang secara terstruktur melalui 4 fase evolusi peradaban:

```
┌──────────────────────────────────────────────────────────────────────────────────┐
│                           APEXSIONS MASTER ROADMAP                               │
└──────────────────────────────────────────────────────────────────────────────────┘
  [Fase 1: Kedaulatan Teritorial] (STATUS: SELESAI / STABIL)
    ├── 9 Plugin Suite Modular Paper 26.2 / Java 21 LTS
    ├── Batas Wilayah Poligon BlueMap & Proteksi Teritorial PvP
    ├── Progresi Karakter 1-100 & 16 Sumber XP
    ├── Ekonomi Multi-Mata Uang Atomic (Rupiah & Diamond) & Pasar Lelang Escrow
    └── Auto-Respawn Ibukota Kerajaan & Integrasi In-Game Spawn Manager

  [Fase 2: Bencana Dimensi Gelap & World Raids] (STATUS: AKTIF / EKSPANSI)
    ├── Integrasi Dungeon PVE Reruntuhan Kuno Sions via MythicMobs
    ├── Mekanik Bos Multi-Fase dengan Telegraphed Floor Indicators
    ├── Peredaran Relik Sions di Pasar Lelang & Toko Dinamis
    └── Penyesuaian Webstore Checkout Instan WhatsApp Founder/Admin

  [Fase 3: Pengepungan Benteng & Perang Teritorial] (RENCANA JANGKA MENENGAH)
    ├── Fitur Kingdom Castle Siege: Perebutan benteng terluar di Wilderness
    ├── Pajak Teritorial Wilayah Taklukan untuk Kas Perbendaharaan Kerajaan
    ├── Kit Perang Khusus Siege & Perlengkapan Tempur Artileri
    └── Sistem Aliansi Diplomasi Sementara Antar-Dua Kerajaan

  [Fase 4: Sinkronisasi Jaringan Web Terpadu] (STATUS: AKTIF / TEREALISASI)
    ├── WebBridge v1: Sinkronisasi REST API Dua Arah (Minecraft <-> Azuriom Web)
    ├── Sistem Terjemahan Bilingual Menyeluruh (ID 🇮🇩 & EN 🇬🇧) via Engine APX_I18N
    ├── Papan Peringkat Tiga Kerajaan & Dewan Kehormatan Realm (/leaderboard)
    ├── URL Profil Publik Berbasis ID Unik (/player/{uuid}) & 301 Canonical Redirect
    └── Penautan Akun In-Game /link, Klaim Hadiah Harian & Self-Service Profil Web
```

---

## 🌐 9. Platform Web & Integrasi ApexsionsBridge (`Website/`)

Portal web resmi Apexsions dibangun di atas platform **Azuriom** dengan tema khusus (*Custom Theme Apexsions*) dan plugin jembatan kustom **`apexsions-bridge`** yang menghubungkan dunia Minecraft dengan situs web secara langsung.

### A. Fitur Utama Portal Web (`https://web.apexsions.com`):
1. **Beranda & Sistem Kasta Interaktif (`/`)**:
   - Menampilkan Hero visual peradaban, status server Minecraft 26.2, IP server satu-klik salin (`apexsions.com`), tab informasi 3 Kerajaan berdaulat (*Zenithar*, *Solterra*, *Sylvamoor*), dan kartu 11 hierarki kasta resmi (*Ancestor* hingga *Wanderer*) lengkap dengan perk & tombol aksi.
2. **Papan Peringkat Peradaban (`/leaderboard`)**:
   - **Dominasi Tiga Kerajaan**: Statistik langsung total populasi warga dan akumulasi level kekuatan peradaban tiap kerajaan.
   - **Top 10 Level & Pengalaman (EXP)**: Klasemen 10 pengelana dengan level dan XP tertinggi di server.
   - **Top 10 Konglomerat Realm (Saldo)**: Klasemen 10 pemain terkaya berdasarkan saldo Rupiah dan Diamond murni.
   - **Tautan Profil Publik Berbasis ID Unik**: Seluruh nama pemain di leaderboard mengarah ke URL profil publik unik (`/player/{uuid}`).
3. **Inspeksi Profil Publik Pemain (`/player/{identifier}`)**:
   - **Keamanan & Privasi Standar Industri**: URL profil publik menggunakan **UUID resmi Minecraft** (atau ID unik akun) menggantikan format username lama, mencegah *user scraping* dan *enumeration*.
   - **Automatic 301 Canonical Redirect**: Akses ke URL lama (`/player/{username}`) secara otomatis dialihkan (301 Permanent Redirect) ke URL ID unik pemain.
   - **Kartu Karakter 3D Render**: Visualisasi avatar tubuh 3D Minecraft karakter live, badge rank donatur, badge kerajaan, persentase progress bar level/XP, gelar tingkat, UUID, dan status verifikasi akun.
4. **Penautan Akun In-Game (`/link`)**:
   - Pemain mengetik `/link` di dalam server Minecraft untuk mendapatkan kode PIN 6 digit unik.
   - Masukkan PIN di portal web untuk menyinkronkan akun Minecraft dengan akun web secara instan.
5. **Manajemen Mandiri Profil Warga (`/profile`)**:
   - Melihat saldo sinkronisasi (Rupiah & Diamond), status klaim hadiah harian (*Daily Reward*), ubah password akun Minecraft, ubah gelar aktif (*Active Title*), dan pemutusan tautan akun (*Unlink*).
6. **Webstore Donasi & Interactive Storefront (`/shop`)**:
   - **Multi-Axis Filter Engine**: Dual-axis dynamic filtering (Kasta: `Semua`, `Ascendant`, `Archon`, `Sovereign`, `Emperor`, `✦ SIONS ✦` dan Durasi: `Semua`, `Permanen`, `120 Hari`, `30 Hari`), subkategori instan (`Pundi Koin & Booster`, `Battlepass`), bar navigasi atas sinkron (`.apx-store-nav-bar`), counter paket real-time, dan fallback empty-state dengan tombol reset instan.
   - **Checkout WhatsApp & Modal Benefit**: Pengalihan checkout pemesanan otomatis via WhatsApp 2 Founder (`Rifqi`, `Friell`) dengan format data pre-filled, modal rincian benefit berbasis AJAX/Axios, dan integrasi keranjang belanja Azuriom.
7. **Arsip Hukum & Ensiklopedia Wiki (`/rules`, `/terms`, `/privacy`, `/wiki`)**:
   - 4 Pilar aturan server beserta matriks sistem pencegahan aktif (*Levenshtein SpamChecker*, *ProfanityChecker*), syarat transaksi, kebijakan privasi data akun, dan portal fandom ensiklopedia lengkap.
8. **User Management Center & User Dossier 5-Section (`/admin/users`)**:
   - **Executive KPI Cards**: Ringkasan metrik akun total, terverifikasi, tertunda/unverified, pengguna 2FA aktif, akun tersanksi ban, dan total administrator.
   - **Search & Filter Real-Time**: Pencarian instan username/email, filter status akun (`verified`, `unverified`, `2fa`, `banned`, `admin`), web role, dan multi-kolom sorting.
   - **Integrasi Identitas In-Game**: Eager-loading relasi `minecraftAccount` langsung pada tabel daftar akun (IGN, rank in-game, UUID).
   - **User Dossier 5-Section (`/admin/users/{id}/edit`)**: Tata letak terstruktur Identity, Web Roles, Security/Credentials (2FA), Minecraft Server Integration, dan Administrative Audit History.
   - **Proteksi Mandiri Administrator**: Perlindungan backend dari self-deletion dan pencegahan demosi/penghapusan administrator terakhir yang tersisa.
9. **Autentikasi Aman & Password Visibility UX**:
   - **Client-side Eye Toggle**: Tombol visibilitas kata sandi interaktif (`bi-eye` / `bi-eye-slash`) pada form Login, Register, Reset Password, dan Confirm Password tanpa transmisi/penyimpanan plaintext.
   - **Email Verification Gating**: Tautan verifikasi bertanda tangan (*Signed URL*) dengan pembatasan rute via middleware `EnsureEmailIsVerified`.
   - **Login Security & Rate Limiting**: Proteksi percobaan login bertubi-tubi (`throttle:5,1`) dan proteksi *Double-Submit Locking* pada tombol form.
   - **Pemisahan Otoritatif Role vs Rank**: Web Role Azuriom (`Admin`, `Moderator`, `User`) terpisah mutlak dari Minecraft In-Game Rank (`Ancestor` s/d `Wanderer`).

### B. Sistem Terjemahan Bilingual Menyeluruh (ID 🇮🇩 & EN 🇬🇧):
- **Engine JavaScript Klien `APX_I18N`**: Diterapkan di `Website/themes/apexsions/assets/js/app.js` dengan kamus lengkap untuk Bahasa Indonesia (`id`) dan English (`en`).
- **Peralihan Instan Tanpa Reload**: Pengguna dapat mengganti bahasa kapan saja melalui pemilih bahasa (*Language Switcher*) di bilah navigasi atas (Navbar).
- **Penyimpanan Preferensi**: Pilihan bahasa tersimpan otomatis di `localStorage` peramban pengguna.
- **Cakupan 100% Elemen Web**:
  - Navigasi, hero, dan slogan kedaulatan
  - Kartu & perk 12 kasta peradaban (termasuk Tier IV `Duke` — Aetherion Conclave)
  - Profil pengguna, saldo, dan status daily reward
  - Halaman tautkan akun (`/link`) dan instruksi PIN
  - Toko, detail paket, keranjang belanja, dan riwayat transaksi
  - Papan peringkat (`/leaderboard`) & kartu inspeksi profil publik (`/player/{uuid}`)
  - Seluruh pasal aturan server, pencegahan sistem, syarat transaksi, dan kebijakan privasi
  - Halaman vote reward dan artikel warta berita
  - Ensiklopedia wiki (banner portal, topik populer, hasil pencarian, dan artikel)

### C. Kredensial & Server Produksi (Production VPS & Game Server Raznar):
- **Game Server Hosting (Raznar):** Panel `https://console-ptero.raznar.id` (Server ID `3de1ccf2`, Node `GAME-GNL-SGP13`, Runtime live **Paper 26.3** / `java_25_graalvm`)
- **Alamat Koneksi Game:** `apexsions.com` (Java default `25565` & Bedrock default `19132`, tanpa ganti port) · SFTP `game-gnl-sgp13.raznar-server.uk:2022`
- **Origin VPS Web**: Nevacloud Jakarta 02 Public VPS `160.19.166.100` (PHP 8.3-FPM + Nginx + MariaDB 10.11 + Swap 2 GiB)
- **Domain Web Live**: `https://web.apexsions.com` & `https://apexsions.com` (Cloudflare Proxied `A` → `160.19.166.100`)
- **Discord Komunitas Resmi**: `https://discord.gg/4HzntXKYXg`
- **Web Root Directory**: `/var/www/azuriom`
- **Jalur Tema Kustom**: `/var/www/azuriom/themes/apexsions`
- **Jalur Plugin Jembatan**: `/var/www/azuriom/plugins/apexsions-bridge`

### D. WebBridge Delivery Engine & Status Audit Integrasi (14/14 Tests Passed):
- **Multi-Command Execution Engine**:
  - `WebBridgeService` di `ApexsionsCore` mengeksekusi multiple commands secara berurutan pada main Bukkit thread menggunakan splitter regex `[;\n]+`.
  - Mengeliminasi kegagalan parsing pengiriman bundle perintah (misalnya `lp user ... parent add ...` digabung dengan `eco give ...`).
- **Native Tellraw & Alert Interceptor**:
  - Deteksi cerdas sintaks pesan `tellraw <player> <json>` dan `/alert <msg>`.
  - Pesan diparse langsung via Kyori Adventure `GsonComponentSerializer` dan dikirim via Adventure API (`audience.sendMessage()`) disertai efek audio chime notifikasi instan (`ENTITY_EXPERIENCE_ORB_PICKUP`).
  - Penanganan aman pemain offline tanpa menimbulkan runtime exception di console server.
- **Vote Rewards & Idempotensi**:
  - Paket reward vote resmi: **3x Vote Crate Keys** + **Rp 1.000**.
  - Pengecekan status voter terverifikasi dan perlindungan klaim ganda (*idempotency / daily reward cooldown*).
- **Hierarki Pass & Logika Webstore**:
  - Hierarki BattlePass: `Exsio Pass` berkedudukan lebih tinggi dari `Sio Pass` (pemilik Exsio Pass tidak dapat diturunkan ke Sio Pass dan otomatis mendapatkan diskon bila memiliki pass sebelumnya).
  - Isolasi reward uang rank permanen: Uang bonus rank hanya diberikan satu kali saat pertama kali upgrade dan tidak berlipat ganda saat renewal.
  - Pengalihan pemesanan via WhatsApp resmi Founder/Admin dengan format pesan pre-filled otomatis.
- **Keandalan Antrean & Dead-Lettering**:
  - Endpoint antrean diamankan via `DB::transaction()` dengan pessimistic `lockForUpdate()` dan batas sewa (*lease*) 60 detik untuk mencegah race condition / double execution multi-server.
  - Antrean yang tertahan > 7 hari otomatis berstatus `FAILED` (*dead-lettered*) untuk mencegah *head-of-line starvation*.
  - Route `/player/{identifier}` strictly read-only, memitigasi serangan DoS pembuatan akun otomatis via HTTP GET request.
- **Master Automated Test Suite**:
  - 14 skenario pengujian end-to-end terverifikasi lulus 100% (`master_functional_test.js`) mencakup seluruh layer publik, admin panel, database, WebBridge sync, dan responsivitas UI/UX mobile.

### E. Webstore Refinement, Diamond Currency & Server Map Architecture:
1. **Sistem Ekspansi Benefit Tunggal (Single Benefit Expansion)**:
   - Menghilangkan duplikasi tombol (`Lihat Benefit Lengkap` dihapus total, menyisakan satu tombol fungsional `Lihat Semua Benefit` ↔ `Sembunyikan Benefit`).
   - Ekspansi inline mulus (*pure inline CSS transition*, tidak memunculkan modal dialog yang mengganggu flow checkout).
   - Tampilan adaptif responsif: Menampilkan 6 benefit inti di Desktop (`min-width: 768px`) dan maksimal 4 benefit inti di Mobile (`max-width: 767.98px`).
   - Coretan harga normal dan sorotan emas untuk harga upgrade (`Harga Normal Rp ...` dicoret, `Harga Upgrade Rp ...` ditampilkan jelas).
2. **Sistem Mata Uang Premium Resmi: 💎 DIAMOND**:
   - Mata uang resmi peradaban: **💎 Diamond** (menghilangkan seluruh placeholder legacy "Apex Coins" dari web).
   - Nilai konversi resmi: **1 Diamond = Rp 375** (40 Diamond = Rp 15.000).
   - 6 Paket Scalable terdaftar di database & Webstore: 40 💎 (Rp 15k), 80 💎 (Rp 30k), 160 💎 (Rp 60k), 320 💎 (Rp 120k), 640 💎 (Rp 240k), 1.200 💎 (Rp 450k).
   - Eksekusi in-game via `ApexsionsEconomy`: `ecoadmin give {player} {amount} diamond`.
   - Artwork visual kristal Diamond 3D berkualitas tinggi dengan efek radial cyan glow.
3. **Integrasi Peta Real-Time Server (BlueMap — Server Map)**:
   - URL Publik HTTPS: `https://maps.apexsions.com/` (Cloudflare Proxy → Nevacloud `160.19.166.100`; direct node Raznar: `http://play.apexsions.com:10039/`).
   - Tautan menu navigasi Desktop & Mobile Drawer: `🗺 Server Map` (`bi-map`).
   - Section beranda: **Explore Apexsions World** dengan indikator status real-time (`🟢 Map Online` ber-cache 60 detik).
   - Halaman landing terdedikasi: `/server-map` dengan panduan sektor 3 kerajaan, preview interaktif, dan tombol aksi pembuka tab baru dengan atribut keamanan `target="_blank" rel="noopener noreferrer"`.
   - Manajemen Admin Panel di Server Operations (`/admin/server`): Pengaturan Map URL, Toggle Aktifasi, Toggle Navigasi, dan Background Health Check.
4. **Implementasi SEO & Pratinjau Sosial Komprehensif**:
   - **Judul & Deskripsi Khusus**:
     - *Beranda*: `Apexsions - Minecraft Survival & Kingdom Server Indonesia`
     - *Webstore*: `Webstore Apexsions | Rank, Diamond & BattlePass Minecraft`
     - *Server Map*: `Server Map Apexsions | Live Minecraft World Map`
   - **Target Kata Kunci Indonesia**: `Minecraft Indonesia, Minecraft Survival Indonesia, Minecraft SMP Indonesia, Minecraft Server Indonesia, Minecraft Java Bedrock Indonesia, Server Minecraft Survival, Apexsions Minecraft`.
   - **Open Graph & Twitter Card**: Pratinjau gambar sinematik 1200x630 (`og-preview.jpg`) dengan tipografi peradaban emas & obsidian dan kartu `summary_large_image`.
   - **Structured Data JSON-LD**: Skema `Organization` (Apexsions), `WebSite`, dan `VideoGame` / `GameServer` valid.
   - **Technical SEO**: Berkas publik `robots.txt` dengan izin perayapan halaman utama dan proteksi endpoint administratif, serta indeks kanonikal `sitemap.xml`.

---

## 🧠 5. Navigasi Arsitektur Berbasis Knowledge Graph (`graphify`)

Monorepo Apexsions mengintegrasikan **Graphify Knowledge Graph** (`graphify-out/`) yang memetakan seluruh kelas, service, event listener, dan antarmuka web (**18,749 nodes**, **60,547 edges**, **688 communities**, diperbarui 24 Desember 2026).

### Perintah Cepat Pengembang:
- **Visualisasi Interaktif:** `Start-Process "graphify-out/graph.html"` (Buka di browser).
- **Tanya Keterkaitan Komponen:** `graphify query "<nama-fitur/kelas>"`
- **Trace Jalur Dependensi:** `graphify path "<KelasA>" "<KelasB>"`
- **Sinkronisasi Pasca-Coding:** `graphify update .` (Ekstraksi AST lokal, instan, 0 token API).
