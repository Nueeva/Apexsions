# ApexsionsCore — Paper 26.2 (Minecraft 26.2)

Plugin fondasi utama server **Apexsions** yang mengelola sistem 3 Kerajaan (*Zenithar*, *Solterra*, *Sylvamoor*), progresi level pemain & 16 sumber XP, sistem navigasi Warp GUI & Admin Editor, Master Admin Hub (`/admingui`), Title Vault, Particle Cosmetics, perlindungan PvP teritorial kerajaan, Kingdom War, Combat Tagging (15s), dan integrasi BlueMap.

> **Game Server Domain:** `apexsions.com` (Java `25565` & Bedrock `19132`)
> **Web Platform Domain:** `https://web.apexsions.com`

---

## 🌟 Fitur Utama

- **Sistem 3 Kerajaan (*Zenithar*, *Solterra*, *Sylvamoor*)**: Manajemen batas wilayah, BlueMap polygon rendering, NPC spawn teleportasi, dan penentuan gelar kustom per level.
- **Master Admin Hub Terpusat (`/admingui`)**: Dashboard 54-slot untuk memantau server (RAM, TPS, database pool) dan pintasan modul administrasi 9 plugin suite secara terpadu.
- **Deep Player Inspector**: Inspeksi langsung level, saldo, kerajaan, status monarch, live inventory, enderchest, heal, feed, dan gamemode pemain via GUI.
- **Sistem Warp GUI & Admin Editor**:
  - `/warp` & `/warps`: GUI navigasi 54-slot dengan filter tab kategori (`SERVER`, `RESOURCE`, `EVENT`, `KINGDOM`, `PVP`, `GENERAL`).
  - `/warpmgr` / `/warp admin`: GUI manajemen admin interaktif untuk memperbarui koordinat, mengubah ikon dari tangan, kategori, delay timer, toggle hidden, dan hapus warp.
- **Perlindungan PvP Sesama Kerajaan**: Membatalkan 100% serangan (Melee, Panah/Trident, Splash Potion, Pet) antar sesama anggota kerajaan saat berada **di dalam wilayah kerajaan sendiri**.
- **PvP Combat Tagging (15 Detik)**: Mencegah combat logging dan membatalkan segala bentuk teleportasi saat sedang bertarung.
- **Kingdom War Manager (`/ac war`)**: Mode perang resmi antar-kerajaan dengan proteksi penguncian teleportasi di zona perang aktif.
- **Formula Progresi & 16 Sumber XP**: Sistem level non-linear dengan 16 sumber perolehan XP (Mining, Woodcutting, Fishing, Mob Kill, Player Kill, Farming, Anvil, Enchanting, Cooking, Golden Apple, Brewing, Potion Use, Exploration, Chat Game).
- **Title Vault (`/titles`) & Particle Cosmetics (`/cosmetics`)**: GUI untuk melengkapi gelar kehormatan dan efek partikel kosmetik (Head Auras, Footstep Trails, Kill Effects).
- **Kingdom-Bounded `/rtp`**: Teleportasi acak aman yang mewajibkan pemain berada di teritori kerajaannya sendiri.
- **Enforcer TPA EssentialsX**: Membatasi `/tpa` hanya ke sesama anggota kerajaan dan wajib berada di dalam area wilayah teritorial kerajaan.
- **Custom Enchantment Engine (`/enchant`)**: Mendukung level enchant hingga 4x batas vanilla (Sharpness 20, Protection 12, Mending 4) secara aman via command tanpa merusak anvil/meja sihir survival biasa.
- **Armory Senjata (`/weapon`, `/weapon aura`), `HMCCosmetics` Bridge (`/cosmetics`), Kingdom HUD, `WorldKioskEngine` & V6.2–V6.4 Combat VFX Overhaul**: `59` senjata MMOItems (`198` skill `MythicMobs`, 5-input `SkillTier` **5 Forbidden Arts**, `AnimatedVfxSet` 20-FPS `CMD 6101..6357`, PDC-only kill tracking, 3-stage `sin_of_pride`), `MythicLibSkillVfxBridge`, tebasan dasar full-3D-aim tanpa sentak kamera, real `CooldownMap` ActionBar, SafeZone PvP cancel + cap `14.0`/`16.0`, `SOULKNIGHT_SPEAR` (`5086`) pada `NETHERITE_SWORD`, `69` kosmetik (`HMCCosmetics 2.9.3` + `Oraxen` armor skins + **8 Preset Full-Set Wardrobe**), `WorldKioskEngine` SPI (`4×3` virtual `GlowItemFrame`), sprite artisan `kingdom_hud_v1` (`/hud` 36-slot), 7-zone `ScreenChoreographer`, `/menu`, `/guide`, `/rules`, `/ac portal|toast|dialog|tooltip|bossbanner`.
- **Anvil Enhancement Engine**: Menghilangkan batasan "Too Expensive!" (level 40) pada anvil, mendukung biaya level tanpa batas (`cost-cap: 0`), dan menjaga custom enchant dari reset/downgrade.
- **Apexsions Security & Anti-Cheat Suite**: Proteksi native terintegrasi terhadap Fly Hack (rubberband), Speed, Jesus, NoFall, Auth Bypass (pre-login isolation), Staff Account Shield (anti-brute-force), Combat Guard (KillAura angle, wall-hit, reach limiter, auto-clicker), BadPackets (pitch $[-90^\circ, +90^\circ]$ & crash packets), Scaffold, dan ChestStealer.

---

## 🛠️ Kompilasi & Build

Utamakan Cloud Build di GitHub Actions (dari root repositori):
```powershell
python scripts/cloud_deploy.py trigger ApexsionsCore
# Fallback offline lokal:
powershell -ExecutionPolicy Bypass -File .\Minecraft\build.ps1 Core -Offline
```

Output build cloud tersedia di GitHub Release `plugins-latest` (lokal fallback: `Minecraft/build/libs/ApexsionsCore-1.0.0.jar`).
