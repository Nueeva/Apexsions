# ApexsionsCore — Comprehensive Technical Manual

Panduan teknis dan operasional lengkap untuk modul **`ApexsionsCore`** (Otoritas Wilayah Kerajaan, Sistem Warp GUI & Admin GUI, Master Admin Hub, Title Vault, Particle Cosmetics, Perlindungan PvP Teritorial, Progresi Karakter, XP Engine, Navigasi BlueMap, Kingdom War, Combat Tag, dan Enforcer TPA EssentialsX).

> **Game Server Domain:** `apexsions.com` (Java `25565` & Bedrock `19132`)
> **Web Platform Domain:** `https://web.apexsions.com`
> **WebBridge Endpoint:** `https://web.apexsions.com/api/apexsions-bridge`

---

## 🏛️ 1. Ikhtisar Modul & Arsitektur

`ApexsionsCore` adalah modul pondasi sentral yang mengatur identitas pemain, pembagian 3 kerajaan besar, sistem progresi berbasis level dan XP, sistem navigasi Warp modern (GUI Player & Admin), Master Admin Hub (`/admingui`), Title Vault (`/titles`), Particle Cosmetics (`/cosmetics`), rendering wilayah pada web-map (BlueMap), manajemen deklarasi perang kerajaan (*Kingdom War*), PvP combat tagging anti-combat log, serta pengamanan teritorial dari eksploitasi teleportasi dan perkelahian internal kerajaan.

```
                                ┌────────────────────────┐
                                │     ApexsionsCore      │
                                │(Kingdom, Level, Ranks) │
                                └───────────┬────────────┘
                                            │
              ┌─────────────────────────────┼─────────────────────────────┐
              ▼                             ▼                             ▼
    ┌───────────────────┐         ┌───────────────────┐         ┌───────────────────┐
    │  3 Kingdom Realms │         │ 16 XP Engine Core │         │  Warp & War Locks │
    │Zenithar / Solterra│         │Leveling, Titles,  │         │Warp GUI & AdminGUI│
    │    Sylvamoor      │         │   Rewards GUI     │         │Territory PvP Lock │
    └───────────────────┘         └───────────────────┘         └───────────────────┘
```

---

## 👑 2. Sistem 3 Kerajaan (Kingdom Realms)

Setiap pemain di server diwajibkan memilih dan berikrar pada salah satu dari 3 Kerajaan:

| Kerajaan | Nuansa Wilayah / Bioma | Keunggulan Komoditas | Warna Wilayah / Tag |
| :--- | :--- | :--- | :--- |
| **Zenithar** | Dataran Tinggi, Pegunungan, & Tambang Kristal | Hasil Tambang & Logam Mulia (*Ores & Ingot*) | `<gold>#FFAA00` |
| **Solterra** | Gurun Pasir Emas, Savanna, & Kota Dagang | Pertanian Panas, Pewarna, & Makanan | `<yellow>#FFFF55` |
| **Sylvamoor** | Hutan Belantara Lebat, Rawa, & Lembah Mistis | Kayu Langka, Mob Drops, & Ramuan | `<green>#55FF55` |

### Fitur Teritorial Kerajaan:
- **BlueMap Polygon Rendering**: Menampilkan batas wilayah poligon kerajaan secara transparan dan estetik di peta web BlueMap.
- **Auto-Respawn Ibukota Kerajaan (`PlayerRespawnEvent`)**: Pemain yang telah bersumpah setia pada kerajaan (*Zenithar*, *Solterra*, *Sylvamoor*) akan otomatis di-respawn di titik pusat ibukota kerajaan masing-masing saat gugur di medan perang/alam liar (menggantikan fallback default ke lobby).
  - Mengambil koordinat `"position"` marker dari konfigurasi BlueMap secara otomatis saat server berjalan.
  - Prioritas tempat tidur (*Bed/Anchor priority*): Secara default pemain dengan kasur aktif tetap respawn di basenya (`spawn.override-bed-spawn: false`). Jika kasur hancur/terhalang atau disetel `override-bed-spawn: true`, pemain selalu dipulangkan ke ibukota.
- **Spawn & Navigasi Kerajaan (`/kingdom`, `/k`)**: Perintah cerdas dua arah tanpa argumen:
  - Pemain yang belum memilih kerajaan otomatis dibukakan antarmuka pemilihan 3 kerajaan (`RegionSelectionGUI`).
  - Pemain yang sudah berikrar kerajaan langsung diteleportasikan ke koordinat ibukota kerajaannya via `RegionTeleportService` disertai audio feedback dan partikel.
- **In-Game Capital Spawn Manager**: Perintah admin `/ac setspawn <kingdom>` dan `/kingdom setspawn <kingdom>` untuk memindahkan titik spawn ibukota secara langsung in-game dengan persistensi SQL dan update `kingdoms.yml`.
- **Integrasi Citizens NPC (Native Command Binding)**: Menggunakan perintah bawaan Citizens (`/npc sel <id>` lalu `/npc cmd add -p k`). Seluruh listener dan custom trait hardcoded ditiadakan untuk menjaga stabilitas klik kanan pemain tanpa konflik plugin.
- **Hall of Fame & Leaderboard GUI (`/kingdom top`)**: Antarmuka visual 54-slot yang menampilkan statistik kerajaan terkuat dan top level pemain.

---

## 🚀 3. Sistem Warp Terpadu (Player GUI & Admin GUI)

Sistem navigasi teleportasi publik server dengan antarmuka grafis modern dan manajemen langsung dari dalam game:

### A. Player Warp Navigation GUI (`/warp`, `/warps`)
- Antarmuka 54-slot dengan tab kategori interaktif di baris atas (`ALL`, `SERVER`, `RESOURCE`, `EVENT`, `KINGDOM`, `PVP`, `GENERAL`).
- Countdown teleportasi visual di Actionbar (default 3 detik) dengan pembatalan instan jika pemain bergerak atau menerima damage.
- Terkunci otomatis jika pemain terkena status **Combat Tag** atau kerajaan sedang dalam **War Aktif**.

### B. Interactive Admin Warp GUI (`/warpmgr`, `/warp admin`)
- **Daftar Seluruh Warp**: Melihat semua warp publik maupun hidden.
- **Pembuatan Warp Seketika**: Membuat warp baru di lokasi koordinat pemain berdiri dengan 1 klik tombol `+ Buat Warp Baru`.
- **Menu Editor Interaktif (`WarpEditorGUI`)**:
  - `⚑ Perbarui Lokasi`: Mengubah titik koordinat warp ke posisi pemain saat ini.
  - `✦ Ubah Ikon`: Menerapkan item di tangan utama pemain menjadi ikon warp.
  - `🏷 Ubah Kategori`: Mengganti kategori warp (`SERVER`, `RESOURCE`, `EVENT`, dll).
  - `⏱ Ubah Delay`: Mengatur delay teleportasi (0s Instan, 3s, 5s, 10s).
  - `👁 Toggle Hidden`: Mengubah status publik / admin-only hidden.
  - `✖ Hapus Warp`: Menghapus warp secara permanen dari database SQLite/PostgreSQL.

---

## 🛡️ 4. Perlindungan PvP Sesama Kerajaan di Dalam Wilayah Claim

- **Pencegahan Friendly-Fire di Dalam Wilayah Kerajaan Sendiri**:
  - Pemain yang berada di kerajaan yang sama **dilarang saling menyerang** saat berada di dalam wilayah claim kerajaan (`KingdomProtectionListener`).
  - Membatalkan 100% semua jenis serangan: **Melee (Pedang/Kapak), Panah/Trident, Splash Potion Beracun/Harmful, dan Serangan Pet**.
  - Mengirimkan notifikasi peringatan halus di Actionbar penyerang: `<red><bold>⚔ PERLINDUNGAN KERAJAAN: </bold><gray>Dilarang menyerang sesama anggota di dalam wilayah kerajaan!</gray></red>`.
- **PvP Bebas di Luar Wilayah**:
  - Jika pertarungan terjadi di luar wilayah claim (Wilderness / Warzone / Wilayah Musuh), pertarungan sesama anggota kerajaan diperbolehkan secara bebas.

---

## ⚔️ 5. Sistem Kingdom War & PvP Combat Tag

### A. Manajemen Perang Kerajaan (`WarManager`)
- Admin dapat mendeklarasikan perang antar-kerajaan dengan durasi khusus: `/ac war start <Kingdom1> <Kingdom2> [durasi_menit]`.
- Selama masa perang aktif:
  - Seluruh siaran publik menampilkan banner permusuhan visual MiniMessage.
  - **Seluruh fitur teleportasi (`/rtp`, `/tpa`, `/warp`, `/spawn`, `/lobby`) dinonaktifkan** di wilayah kerajaan yang sedang berperang untuk mencegah pelarian instan.

### B. PvP Combat Tagging (`CombatTagService`)
- Ketika pemain menyerang atau menerima damage dari pemain lain:
  - Pemain otomatis masuk ke mode **Combat Tag** selama **15 detik**.
  - Teleportasi dibatalkan secara instan jika pemain mencoba melakukan `/tpa`, `/rtp`, `/warp`, `/spawn`, `/lobby`, `/home`.
  - Jika pemain sengaja keluar (*combat log*), karakter langsung dieliminasi secara otomatis dan disiarkan ke seluruh server.

---

## 📈 6. Formula Leveling & 16 Sumber XP

$$\text{XP Dibutuhkan}(L) = \lfloor 100 \times L^{1.5} + (L \times 50) \rfloor$$

### 13 Kategori Perolehan XP:
1. **Mining**, 2. **Mob Kill**, 3. **Woodcutting**, 4. **Fishing**, 5. **Farming**, 6. **Crafting**, 7. **Enchanting**, 8. **Smelting**, 9. **Player Kill**, 10. **Golden Apple**, 11. **Potion Use**, 12. **Exploration**, 13. **Structure Discovery**.

---

## 📜 7. Matriks Perintah & Permissions

| Perintah | Alias | Deskripsi | Permission | Default |
| :--- | :--- | :--- | :--- | :---: |
| `/lobby` | `/hub` | Teleportasi ke lobi pusat server | `apexsionscore.command.lobby` | `true` |
| `/admingui` | `/apexadmin`, `/aadmin`, `/aa` | **Master Admin Hub Terpusat** (Dashboard 54-slot seluruh suite) | `apexsions.admin.gui` | `op` |
| `/warp [nama]` | `/warps` | Membuka GUI navigasi warp atau teleport ke warp tertentu | `apexsionscore.command.warp` | `true` |
| `/warpmgr` | `/warpadmin`, `/warp admin` | Membuka Interactive Admin Warp Management GUI | `apexsionscore.warp.admin` | `op` |
| `/warp set <nama> [kat]` | - | Membuat warp baru di lokasi koordinat berdiri | `apexsionscore.warp.admin` | `op` |
| `/warp delete <nama>` | `/warp del` | Menghapus warp dari database | `apexsionscore.warp.admin` | `op` |
| `/kingdom` | `/k`, `/region`, `/kingdoms` | Membuka profil dan status kerajaan pemain | `apexsionscore.command.region` | `true` |
| `/kingdom choose` | `/k select` | Membuka GUI visual pemilihan 3 kerajaan | `apexsionscore.command.region` | `true` |
| `/kingdom top` | `/k leaderboard` | Membuka GUI Hall of Fame & Leaderboard | `apexsionscore.command.level` | `true` |
| `/kingdom setspawn <k>`| `/k setspawn` | Menetapkan titik spawn ibukota kerajaan (Admin) | `apexsionscore.admin` | `op` |
| `/kingdom setking <k> <p>`| - | Menobatkan Raja Tertinggi kerajaan (Admin) | `apexsionscore.admin` | `op` |
| `/kingdom unsetking <k>`| `/kingdom removeking` | Mencabut gelar Raja dari kerajaan (Admin) | `apexsionscore.admin` | `op` |
| `/level` | `/lvl`, `/profile`, `/rewards`, `/exp` | Membuka GUI progress bar level (1-100) dan reward | `apexsionscore.command.level` | `true` |
| `/xpguide` | - | Panduan detail 16 sumber perolehan XP | `apexsionscore.command.level` | `true` |
| `/titles` | `/tags`, `/title`, `/tag` | Membuka Title Vault GUI untuk memasang gelar & badge | `apexsionscore.command.titles` | `true` |
| `/cosmetics` | `/aura`, `/auras`, `/trail`, `/trails` | Membuka Particle Cosmetics GUI (Auras, Trails, Kill FX) | `apexsionscore.command.cosmetics` | `true` |
| `/rtp` | `/wild`, `/wilderness`, `/krtp` | Teleportasi acak di teritori kerajaan sendiri | `apexsionscore.command.rtp` | `true` |
| `/ac reload` | `/apexsionscore reload`, `/kc reload` | Memuat ulang seluruh konfigurasi Core, Ranks & Rewards | `apexsionscore.admin` | `op` |
| `/ac setspawn <kingdom>`| `/ac setcapital` | Menetapkan koordinat spawn ibukota kerajaan di posisi berdiri | `apexsionscore.admin` | `op` |
| `/ac war start <K1> <K2> [m]`| - | Memulai perang kerajaan resmi | `apexsionscore.admin` | `op` |
| `/ac war stop` | - | Menghentikan perang kerajaan aktif | `apexsionscore.admin` | `op` |
| `/ac war status` | - | Memeriksa status aktif perang kerajaan | `apexsionscore.admin` | `op` |
| `/ac setlevel <p> <lvl>`| `/kc setlevel` | Mengubah level pemain secara langsung | `apexsionscore.admin` | `op` |
| `/ac addxp <p> <amt>` | `/kc addxp` | Menambahkan poin XP ke pemain | `apexsionscore.admin` | `op` |
| `/ac setkingdom <p> <k>`| `/kc setk` | Memindahkan kerajaan pemain secara paksa | `apexsionscore.admin` | `op` |
| `/ac setlobby` | `/kc setlobby` | Mengatur titik spawn lobi saat ini | `apexsionscore.admin` | `op` |
| `/ac info <p>` | `/kc info` | Memeriksa rincian level, XP, dan kerajaan pemain | `apexsionscore.admin` | `op` |
| `/sions [status]` | - | Memeriksa status temporal engine & blok termodifikasi | `apexsionscore.admin.sions` | `op` |
| `/sions set [minY] [maxY]` | `/sions snapshot` | Mengambil snapshot baseline permanen seluruh blok wilayah Sions | `apexsionscore.admin.sions` | `op` |
| `/sions restore` | - | Memulihkan paksa seluruh blok ke baseline seketika | `apexsionscore.admin.sions` | `op` |
| `/sions setkey` | - | Mengubah item di tangan menjadi Kunci Kuno Resmi Sions | `apexsionscore.admin.sions` | `op` |
| `/sions givekey [p] [qty]` | - | Memberikan Kunci Kuno Sions resmi kepada pemain | `apexsionscore.admin.sions` | `op` |
| `/sions bypass` | - | Toggle mode bypass admin (modifikasi tanpa direkam) | `apexsionscore.admin.sions` | `op` |
| `/sions tp` | - | Teleportasi langsung ke titik pusat ibukota Sions | `apexsionscore.admin.sions` | `op` |
| `/menu [compass\|status]` | `/hub` | Menu utama Apexsions & onboarding menit pertama | `apexsions.command.menu` | `true` |
| `/hud [toggle\|minimal\|reset]` | `/hudtoggle`, `/kompas` | Menu lukis 36-slot (11 toggle Custom HUD, Damage 3D, Toast, Musik, Dialog) | `apexsions.hud.use` | `true` |
| `/music [on\|off\|status\|toggle]` | `/musik`, `/bgm` | Kontrol musik latar wilayah & World Boss | - | `true` |
| `/links` | `/web`, `/discord`, `/map`, `/store` | Tautan resmi Apexsions (juga muncul di layar ESC Pause) | - | `true` |
| `/guide` | `/panduan`, `/tutorial` | Dialog panduan cepat memulai petualangan | - | `true` |
| `/rules` | `/aturan` | Dialog ringkasan aturan inti server | - | `true` |
| `/weapon [gui\|info\|evolve\|list\|give]` | `/weapons`, `/senjata`, `/evo` | Armory GUI & manajemen 51 senjata 3D legendaris | `apexsions.command.weapon` | `true` |
| `/daily [claim]` | `/harian`, `/checkin`, `/streak` | Hadiah login harian 7 hari (reset 00:00 WIB) | `apexsions.daily.use` | `true` |
| `/vote [party]` | `/voting`, `/votes` | Dukung server, Vote Keys & Vote Party | - | `true` |
| `/events` | `/event`, `/jadwal` | Kalender Event Live Apexsions | - | `true` |
| `/ac portal` | `/ac phase` | Penguncian musiman portal Nether / End (Fase 1) | `apexsions.admin` | `op` |
| `/ac toast <task\|goal\|challenge> <judul> \| [sub]` | - | Kirim toast global zero-disk (FIFO anti-TAB) | `apexsions.admin` | `op` |
| `/ac dialog <welcome\|events\|rules\|links> [p\|@a]` | - | Buka dialog native Java `>=1.21.6` ke pemain | `apexsions.admin` | `op` |
| `/ac tooltip <legendary\|mythic\|secret\|boss\|arcane\|royal\|clear>` | - | Pasang/hapus bingkai tooltip 9-slice pada item di tangan | `apexsions.admin` | `op` |
| `/ac bossbanner <nama_boss> [subjudul]` | - | Koreografi spawn World Boss lengkap | `apexsions.admin` | `op` |

---

## 🎛️ 8. Master Admin Hub Terpusat (`/admingui`)

- **Dashboard 54-Slot Sentral (`MasterAdminGUI`)**: Menyatukan seluruh modul administrasi plugin dalam satu tampilan intuitif.
- **Header Status Server Real-time**: Memantau RAM server yang sedang terpakai, TPS, jumlah pemain online, pool koneksi database, serta status perang kerajaan.
- **6 Kartu Modul Suite**:
  1. **👑 Core Management**: Sub-menu Warp Manager, Kingdom War Control, dan Lobby Spawn Setup.
  2. **💬 Chat & Reports**: Kotak masuk resolusi tiket laporan pemain staff (`ReportsAdminGUI`).
  3. **💰 Economy & Auction**: Kontrol saldo dan pasar lelang pemain.
  4. **🎫 BattlePass Editor**: Panel visual editor reward, misi, dan seasonal settings (`/abp editor`).
  5. **🛒 Dynamic Shop**: Pasar dinamis, harga komoditas cuaca, dan monitoring inflasi.
  6. **🖼️ Media & Banners**: Daftar banner aktif, teleportasi ke banner, dan replikasi template (`MediaAdminGUI`).
- **Granular Permission & Visual Lock Indicator**: Kartu modul yang tidak diizinkan untuk staf junior akan tetap tampil tetapi terkunci dengan gembok merah (`🔒 TERKUNCI`).
- **Universal Breadcrumb Navigation**: Tombol `⬅ KEMBALI KE ADMIN HUB` (Slot 45) tertanam di seluruh sub-menu admin untuk navigasi bolak-balik tanpa harus mengetik perintah ulang.
- **Tombol Reload Suite Serentak**: Memuat ulang konfigurasi seluruh plugin suite dengan 1 klik tombol Redstone Block.

---

## 🌌 9. Kerajaan Sions (The Secret Civilization) & Hourly Temporal Engine

Wilayah misterius kerajaan keempat yang tersembunyi dari peradaban umum:

1. **Perlindungan Teritorial & Fallback Polygon (`RegionManager`)**:
   - Teritori Sions didefinisikan menggunakan 11 titik poligon presisi (`X: -6119, Y: 92, Z: -3457`, `minY: -64, maxY: 1000`).
   - Melalui `ensureSionsRegion()`, poligon ini didaftarkan otomatis ke memory server, sehingga disembunyikannya marker Sions dari web BlueMap (`world.conf`) tidak membatalkan proteksi dan deteksi in-game.
   - Deteksi perbatasan mengirimkan alert visual: `⚑ Territory: Kerajaan Sions (The Secret Civilization)`.
2. **Hourly Snapshot Temporal Engine (`SionsTemporalService`)**:
   - Berjalan otomatis secara berkala setiap **60 menit (per jam)** untuk mereset seluruh wilayah kembali ke kondisi semula.
   - Pola **Snapshot In-Memory Asli (`putIfAbsent`)**: Menghafal keadaan blok awal (*pristine state*) sebelum dimodifikasi. Modifikasi berulang tidak menimpa blok awal.
   - **Baseline Snapshot Terkompresi (`/sions set`)**: Admin dapat mengunci kondisi awal seluruh struktur Sions ke file biner terkompresi GZIP (`sions_baseline.dat`). Saat server restart atau reset hourly terjadi, blok akan dipulihkan presisi sesuai snapshot baseline ini.
   - Memulihkan blok yang dihancurkan (*break*), diletakkan (*place*), diledakkan TNT/Creeper (*explosion*), terbakar (*fire*), dan mencair/memudar (*fade*).
3. **Anti-Duplikasi Sumber Daya (`prevent-item-drops: true`)**:
   - Blok yang dihancurkan oleh pemain biasa di dalam wilayah Sions tidak menjatuhkan item drop, mencegah eksploitasi grinding ore/mineral sebelum reset temporal berlangsung.
4. **Hierarki 3-Tier Peti Kuno & Segel Wadah (`SionsContainerLockListener`)**:
   - Seluruh container di wilayah Sions terkunci oleh segel gaib kuno berdasarkan 3 tingkatan (tier):
     - **Peti Biasa (`common`)**: Normal Chest & Barrel. Membutuhkan **Kunci Kuno Sions** (`SionsCommonKey`). Peluang drop 15% dari Cecunguk Minions.
     - **Peti Khazanah Ksatria (`elite`)**: Trapped Chest, Dispenser, Dropper, Hopper. Membutuhkan **Kunci Khazanah Ksatria Sions** (`SionsEliteKey`). Peluang drop 35%–50% dari Ksatria & Sentinel Elit.
     - **Peti Tahta Kaisar (`boss`)**: Shulker Box, Ender Chest, Vault. Membutuhkan **Kunci Void Kaisar Valerius** (`SionsBossKey`). Dijamin 100% drop dari Raid Boss Emperor Valerius.
   - Kunci dikonsumsi 1x pakai saat pertama kali membuka peti dalam 1 siklus temporal. Selama siklus 60 menit berjalan, peti yang telah dibuka tetap dapat diakses tanpa mengonsumsi kunci tambahan, lalu terkunci kembali saat reset temporal berlangsung.
5. **Integrasi MythicMobs & Spawner Ekosistem Sions**:
   - **Raid Boss Terkuat (`EmperorValerius` Lv.100)**: Spawner permanen di koordinat `-6089, 93, -3454` dengan cooldown respawn **4 jam (14.400s)**.
   - **Ksatria Elit Sions (`SionsVoidKnight` Lv.50 / Sentinel Lv.55)**: Spawner permanen di barak pertahanan `-6126, 92, -3459` dengan cooldown **30 menit (1.800s)**.
   - **Cecunguk Minions (`SionsLegionnaire`, `SionsVoidCrawler`)**: Otomatis spawn berkala di dalam wilayah teritorial Sions (`sions_ruins_spawns.yml`).
   - **Wilderness Leveled Mobs (Lv.5–15)**: Monster alam liar berlevel ringan (`WildForestStalker`, `WildDuneReaper`, `WildCanyonSavage`) spawn alami di luar zona aman peradaban.
6. **Peringatan Proksimitas Temporal Terarah**:
   - Hitung mundur menjelang anomali temporal (10 menit, 5 menit, 1 menit, dan 10 detik) disiarkan secara khusus kepada pemain yang **berada di dalam teritori Sions** melalui Chat, Actionbar, dan efek audio atmosferik (`BLOCK_BELL_RESONATE`, `BLOCK_CONDUIT_DEACTIVATE`, `BLOCK_END_PORTAL_SPAWN`).
7. **Alat Kelola Admin (`/sions`)**:
   - `/sions status`: Memeriksa status temporal, hitung mundur reset, dan jumlah modifikasi.
   - `/sions set [minY] [maxY]`: Memindai seluruh poligon wilayah Sions dan mengunci kondisi awal struktur ke disk.
   - `/sions restore`: Memicu pemulihan instan darurat tanpa menunggu countdown 60 menit.
   - `/sions setkey [common|elite|boss]`: Mengonversi item di tangan menjadi template kunci tier yang dipilih.
   - `/sions givekey <player> [common|elite|boss] [qty]`: Memberikan kunci Sions sesuai tier kepada pemain target.
   - `/sions bypass`: Mode membangun khusus staf/arsitek agar modifikasi blok permanen dan tidak di-rollback.

---

## 📡 10. Integrasi WebBridge & Pengumuman Global In-Game

Modul `ApexsionsCore` bertindak sebagai agen penerima antrean WebBridge untuk komunikasi asinkron antara portal web dan server game:

1. **Pengumuman Global Admin (`broadcast` / `bc`)**:
   - Perintah siaran dari Web Dashboard (`POST /admin/apexsions/broadcast`) dikirimkan melalui tabel antrean `deliveries` dengan identitas `player_uuid = 'GLOBAL'` dan `player_username = 'ALL_PLAYERS'`.
   - `WebBridgeService` mendeteksi perintah tersebut, mem-parse pesan menggunakan Kyori Adventure `MiniMessage`, memancarkannya ke seluruh pemain di server (`Bukkit.broadcast`), dan memicu efek suara lonceng (`BLOCK_NOTE_BLOCK_BELL`).
2. **Sinkronisasi Karakter Pemain Otomatis (`sync-player`)**:
   - Statistik in-game (Level, XP, Saldo Rupiah/Diamond, Kerajaan, Rank, dan Gelar) dikirimkan secara berkala saat event login, logout, level up, dan mutasi saldo.
   - Portal web Azuriom menyimpan profil karakter pemain in-game bahkan sebelum pemain mendaftarkan atau menautkan akun web (`user_id = null`), memastikan seluruh pemain aktif memiliki laman profil publik yang valid di `/player/{uuid}`.

---

## 🏛️ 11. The Aetherial Conclave, Portal Kosmik & Mode Emulasi Mortal

Sistem ini didesain khusus untuk staf Upper Realm (*The Aetherial Conclave* / Bobot Rank $\ge 80$):

1. **The Aetherial Conclave Realm Portal (`ConclaveNavigationGUI`)**:
   - Mengetik `/k`, `/kingdom`, atau `/region` oleh staf Conclave otomatis membuka antarmuka 27-slot bergaya cyan-electric (`#00f2fe` ke `#4facfe`).
   - Tombol navigasi:
     - **Slot 4**: Teleportasi ke Lobby / The Aether Citadel.
     - **Slot 10, 12, 14**: Ibukota Zenithar, Solterra, dan Sylvamoor dengan aksi ganda ([Klik Kiri] = Teleportasi Spawn Ibukota, [Klik Kanan] = Targeted RTP di teritori kerajaan terkait).
     - **Slot 16**: Teleportasi ke Terra Interdicta (Reruntuhan Kuno Sions).
     - **Slot 19**: Smart Kingdom RTP Dispatcher.
     - **Slot 22**: Simulasi Warga Fana (Mortal Incarnation Mode).
     - **Slot 25**: Jalan pintas ke Master Admin Hub (`/admin`).
2. **Mortal Incarnation Engine (`MortalEmulationManager`)**:
   - Memungkinkan staf mengaktifkan mode penyamaran fana (`/ac emulate <ZENITHAR|SOLTERRA|SYLVAMOOR>`) untuk menguji toko dynamic market, buff/debuff kerajaan, chat faksi, dan izin wilayah dari sudut pandang warga biasa tanpa mengubah data permanen di database (`ranks.yml` dan profil pemain tetap murni Aetherion).
   - `/ac emulate off` mengakhiri penyamaran dan memulihkan status Aetherion.
   - Status penyamaran otomatis dihapus saat staf logout (`PlayerQuitEvent`).
3. **Bypass Hak Khusus Conclave**:
   - Kebal pembatasan Combat Tag 15 detik saat melakukan teleportasi darurat.
   - Bypass pengecekan kesamaan faksi pada EssentialsX TPA dua arah.
   - Klaim tanah staf dicatat sebagai kedutaan `AETHERION` ($Rp 0$ upkeep) dengan bypass izin interaksi dan pembangunan di seluruh teritori mortal.

---

## 🕵️ 12. Pengerasan Privasi Mode Vanish (`VanishListener` & `VanishManager`)

1. **Supresi Siaran Advancement (`PlayerAdvancementDoneEvent`)**:
   - Dipasang listener berprioritas `HIGHEST`.
   - Ketika staf berstatus vanish meraih achievement/advancement (misal `[Rescue Mission]`), `event.message(null)` dipanggil untuk mencegah kebocoran status keberadaan staf ke chat publik server.
2. **Blokir Chat Publik Saat Vanish (`ApexsionsChat/ChatListener`)**:
   - Membatalkan pengiriman pesan ke channel publik (`Global`, `Kingdom`) jika pemain berstatus vanish, disertai panduan privat untuk memakai `/staffchat` (`/sc`) atau mematikan `/vanish`.
3. **Sinkronisasi Reflektif EssentialsX & TAB**:
   - Metode `syncEssentialsVanish` menyinkronkan status pemain secara reflektif ke `User.setVanished(boolean)` EssentialsX saat vanish/unvanish/join, menjamin konsistensi `/seen`, `/list`, tablist, dan placeholder `%essentials_vanished%`.

---

## 🛡️ 13. Resiliensi Cache Data Pemain & Pencegahan Penurunan Level

1. **Synchronous Fallback Loader (`PlayerListener.onJoin`)**:
   - Menangani kasus disconnect dan reconnect cepat (di mana `flush()` telah membersihkan cache RAM sebelum handshake koneksi baru selesai).
   - Memanggil `loadOrCreate(uuid, name).join()` secara sinkron jika cache memori kosong.
2. **Resolusi Mandiri Proaktif (`LevelManager.resolvePlayerData`)**:
   - Jika cache mengalami *cache miss* saat `getLevel()` atau `getLevelTitle()` dipanggil untuk pemain yang sedang online, sistem secara proaktif memuat ulang data dari database, menjamin level dan gelar tidak pernah anjlok ke default `Lv. 1 Citizen`.

---

## 🏰 14. Sistem Kedaulatan Wilayah (Sovereign Land Claiming), Upkeep Progresif & Hak Istimewa Conclave

Sistem proteksi tanah dan chunk kedaulatan (`com.apexsions.core.claim.*`) berbasis `claims.yml`:

1. **Mekanik Dasar Klaim Chunk 16x16 (`/claim`, `/land`)**:
   - Pemain mengklaim teritori dalam satuan chunk penuh ($16 \times 16$ blok dari $Y = -64$ hingga $Y = 320$).
   - Dilengkapi visualisasi partikel batas chunk emas (`/claim info`) dan GUI manajemen interaktif (`/claim gui`).
2. **Kuota Batas Chunk Berdasarkan Hierarki Pangkat (Ranks)**:
   - `wanderer` (Tier I): 4 Chunk
   - `ascendant` (Tier II-1): 8 Chunk
   - `archon` (Tier II-2): 14 Chunk
   - `sovereign` (Tier II-3): 22 Chunk
   - `emperor` (Tier II-4): 32 Chunk
   - `sions` (Tier II-Apex): 50 Chunk
   - `herald` s/d `ancestor` (Tier III - V Staf & Conclave): **Unlimited (999 Chunk)**
3. **Biaya Klaim Awal & Pendanaan Kas Kerajaan**:
   - Pembelian klaim tanah awal dikenakan biaya Rupiah yang secara otomatis dipotong dan disetorkan ke kas perbendaharaan kerajaan pemain via `ApexsionsEconomyAPI.depositKingdomTreasury(...)`.
4. **Upkeep Progresif & Hak Khusus Upper Dimension**:
   - Upkeep ditarik berkala dari saldo pemilik tanah. Jika saldo tidak mencukupi, tanah dilepaskan otomatis secara aman.
   - Entitas *The Aetherial Conclave* (Staf & Admin) dibebaskan dari biaya upkeep ($Rp 0$), tanah dicatat sebagai kedutaan `AETHERION`, dan memiliki izin interaksi (`canInteract`) serta pembangunan (`canBuild`) di seluruh wilayah mortal.
5. **Sistem Kepercayaan (Trust System)**:
   - `/claim trust <player>`: Memberikan akses bangun, buka wadah, dan interaksi pada pemain rekan.
   - `/claim untrust <player>`: Mencabut izin rekan dari seluruh klaim tanah pemain.

---

## 🛡️ 15. Apexsions Security & Anti-Cheat Suite

Sistem keamanan internal terpusat di `ApexsionsCore` (`com.apexsions.core.security.*`) untuk mendeteksi dan memitigasi cheat client modern:

1. **Movement Security Engine (`MovementSecurityListener`)**:
   - **Fly Hack & AirWalk**: Memantau pergerakan vertikal $\Delta y \ge 0$ di udara $> 6$ tick tanpa izin terbang atau status gliding yang sah. Aksi: *Rubberband* instan ke tanah + log peringatan.
   - **Speed Hack & Timer**: Validasi pergeseran horizontal $(\Delta x^2 + \Delta z^2)$ dengan kompensasi ramuan Speed, Soul Speed, dan knockback.
   - **Jesus / WaterWalk**: Mendeteksi gerakan berjalan di atas cairan dengan `onGround = true` tanpa sepatu Frost Walker.
   - **NoFall Spoof**: Server melacak jarak jatuh nyata dan menerapkan damage jatuh independen saat mendarat.
2. **Auth Gatekeeper (`AuthSecurityGateKeeper`)**:
   - Berjalan pada prioritas `LOWEST`: membatalkan seluruh perintah non-auth, pergerakan, buka peti, lempar/ambil item, dan interaksi entitas sebelum pemain terotentikasi di AuthMe.
   - **Staff Brute-Force Protection**: Percobaan login kata sandi salah $\ge 3$ kali pada akun staf (`ancestor` s/d `herald`) memicu pemutusan koneksi instan (*kick*), pemblokiran IP 10 menit, dan siaran darurat ke konsol.
3. **Combat Guard (`CombatSecurityListener`)**:
   - **KillAura Angle Check**: Serangan dengan sudut $> 95^\circ$ antara arah pandang penyerang dan target dibatalkan.
   - **Wall-Hit (Phase Strike)**: Raycast oklusi memblokir pukulan menembus dinding padat.
   - **Reach Limit**: Membatasi jangkauan serangan maksimal $4.2$ blok di mode Survival.
   - **Auto-Clicker Cap**: Membatasi frekuensi serangan maksimal 20 CPS per detik.
4. **Packet Exploit Sanitizer (`PacketExploitListener`)**:
   - Memvalidasi rentang rotasi pitch $[-90.0^\circ, +90.0^\circ]$, menolak paket koordinat `NaN` / `Infinity`.
   - Menolak *Scaffold* (penempatan blok $> 14$ blok/detik) dan *ChestStealer* ($> 12$ klik inventaris/detik).
5. **Matriks Hak Izin Bypass Admin**:
   - `apexsions.bypass.movement`: Pengecualian pemeriksaan Fly/Speed/Jesus.
   - `apexsions.bypass.combat`: Pengecualian batas jangkauan dan sudut serang.
   - `apexsions.bypass.scaffold`: Pengecualian batas penempatan blok.
   - `apexsions.bypass.cheststealer`: Pengecualian batas klik inventaris.

---

## 🛌 16. Subkultur Siklus Tidur (Single-Player Sleep Subsystem)

Sistem tidur lelap terpadu (`com.apexsions.core.sleep.*`) yang dirancang khusus untuk memfasilitasi gameplay multiplayer yang lancar tanpa memaksakan semua pemain online untuk tidur:

1. **Penerapan Native GameRule (`PLAYERS_SLEEPING_PERCENTAGE = 0`)**:
   - Diterapkan secara otomatis ke seluruh dunia bertipe Overworld saat plugin aktif (`onEnable`) dan saat dunia baru dimuat (`WorldLoadEvent`).
   - Pendekatan native Paper ini mempertahankan animasi tidur vanilla (~5 detik berbaring di kasur), sinkronisasi kamera pemain Geyser/Bedrock Edition, dan reset timer insomnisasi *Phantom* secara natural.
2. **Debounce Cooldown & Filter Vanish (`SleepListener`)**:
   - Mendeteksi `PlayerBedEnterEvent` dengan hasil `BedEnterResult.OK`.
   - Mengabaikan pemain yang berstatus vanish (`isVanished`) agar privasi staf tetap terjaga.
   - Menerapkan per-world cooldown debounce (10 detik) untuk mencegah spam siaran chat saat pemain masuk-keluar kasur berulang kali.
3. **Pembersihan Cuaca & Siaran Fajar**:
   - Mendengarkan `TimeSkipEvent` dengan alasan `SkipReason.NIGHT_SKIP`.
   - Menghentikan badai hujan dan petir secara instan saat pagi tiba (`world.setStorm(false)`, `world.setThundering(false)`).
   - Menyiarkan pesan fajar MiniMessage yang menyejukkan hati ke seluruh pemain di dunia terkait.
4. **Konfigurasi Mandiri**:
   - Pengaturan lengkap di `config.yml` (`sleep.*`) dan `messages.yml` (`sleep.broadcast-sleeping`, `sleep.broadcast-morning`).

---

## 🔍 17. Universal Essentials-Style PlayerResolver Engine

Engine utilitas resolusi nama pemain serbaguna (`com.apexsions.core.util.PlayerResolver`) untuk mempermudah pengetikan target pemain di seluruh perintah:

1. **Normalisasi & Pembersihan Titik Bedrock (Dot-Stripping)**:
   - Menghapus awalan `.` secara cerdas dari username pemain Bedrock/Geyser (`.Kingambit` -> `Kingambit`).
   - Memungkinkan pemain Java mengetik `king` untuk merujuk pada `.Kingambit`.
2. **Pencocokan Multi-Tier**:
   - Prioritas 1: Exact Match (peka kapitalisasi).
   - Prioritas 2: Exact Match (tidak peka kapitalisasi & tanpa awalan titik).
   - Prioritas 3: Prefix Match (nama diawali input).
   - Prioritas 4: Fuzzy Substring Match (nama mengandung potongan input).
3. **Pemain Luring Aman (`resolveOffline`)**:
   - Resolusi UUID persis, nama luring persis, atau nama luring tanpa titik dengan lookup teroptimasi dari cache server.
4. **Dual Tab-Completion**:
   - Menyuntikkan dua varian nama bagi pemain Bedrock (`.Player` dan `Player`) pada argumen `<player>` agar pemain mobile maupun PC dapat melakukan autokomplit secara mulus.

---

## 🏷️ 18. Two-Line `TextDisplay` Player Nameplate, MobStack `/kill` Fix & SQLite Fallback

1. **Two-Line `TextDisplay` Player Nameplate (`com.apexsions.core.nameplate.NameplateManager`)**:
   - Menampilkan nameplate dua baris di atas kepala pemain menggunakan entitas `TextDisplay` Paper native melayang (*floating*, bukan passenger agar tidak memblokir `teleportAsync` / `/lobby` / `/mvtp` di Paper): baris pertama menampilkan **Level & Kerajaan**, baris kedua menampilkan **Rank & Nama Pemain**, mengikuti pemain halus via interpolasi `teleportDuration`.
   - Dapat dikonfigurasi lewat blok `nameplate.*` (`enabled`, `refresh-ticks`, `follow-ticks`, `y-offset`) di `config.yml`.
2. **MobStack `/kill` Full-Stack Slay (`com.apexsions.core.stack.MobStackListener`)**:
   - Kematian akibat perintah `/kill` (`DamageCause.KILL` / `SUICIDE`) menumbangkan seluruh tumpukan mob sekaligus dengan loot dan XP yang diskalakan sesuai ukuran stack, bukan sekadar mengurangi 1 dan respawn ulang.
3. **Stabilitas SQLite Fallback & Batas Kerajaan**:
   - Saat PostgreSQL tidak terjangkau (`database.auto-fallback: true`), fallback SQLite mengeksekusi migrasi SQL langsung tanpa terhambat pengecekan versi Flyway, menjaga timestamp data pemain agar tidak ter-reset, serta menegakkan batas TPA dan `/sethome` per kerajaan.

---

## ✨ 19. Armory Senjata (`/weapon`), `HMCCosmetics` Bridge, Kingdom HUD, `WorldKioskEngine` & Combat VFX Overhaul (V5.3–V6.4)

- **Armory Senjata (`/weapon`) & Skill Stack (V6.2–V6.4):** `59` senjata/alat/perisai terintegrasi dengan `MythicLib 1.7.1`, `MMOItems 6.10.1`, dan `MythicMobs 5.14.0` (`198` skill aktif, `49` mob). V6.4 menambahkan `AnimatedVfxSet` (`CMD 6101..6357`), pemutar 20-FPS `spawnFrameSequence`, **5-input `SkillTier`** (`SHIFT+LEFT_CLICK` **5 Forbidden Arts**: `JUDGMENT_CUT_END`, `CELESTIAL_ORBITAL_SANCTUM`, `CATACLYSM_METEOR_BARRAGE`, `ABYSSAL_TIDAL_VORTEX`, `GAIA_SOVEREIGN_PILLAR_STORM`; `SNEAK` barrier), **Living Passive Weapon Aura** (`/weapon aura`, TTL refreshed tiap 4 tick), pelacakan kill PDC-only untuk MMOItems, evolusi 3 tahap `sin_of_pride_s1..s3`, burst cap PvP `14.0` melee / `16.0` Forbidden Art, dan `33` SFX tempur `apexsions:combat.*`.
- **Kosmetik (`/cosmetics`):** Native bridge `HMCCosmetics 2.9.3` (`69` kosmetik incl. `Zero Wings` `7027`, `Seraphim` `7028`, `Maji Radiant` `7029`, `Halo` `7124`, plus `16` skin armor `Oraxen`, `CosmeticDisplayManager` sebagai cadangan otomatis) & **8 Preset Full-Set Wardrobe** (`CosmeticSetWardrobeGUI`).
- **V5.5–V6.1 Custom HUD & Painted Menus:** BossBar kompas 16-sektor, Ribbon Banners, container & sprite artisan `kingdom_hud_v1` (`13/13` identik, `boss_bar/pink_*` alpha `(0,0)`), 5 placeholder PAPI (`%apexsions_icon_rupiah/diamond/entropy%`, `%apexsions_hud_zone/compass%`), dan baris `ENTROPY` di TAB Java/Bedrock.
- **V5.6 7-Zone `ScreenChoreographer` (Zero `PacketEvents` di Luar Core):**
  - `TooltipStyleManager` (6 bingkai 9-slice: `legendary`, `mythic`, `secret`, `boss`, `arcane`, `royal`; melindungi filler CMD `9901`).
  - `ActionBarArbiter` (`P4 > P3 > P2 > P1`) menjaga prioritas minigame memancing & kombo tempur.
  - `NativeToastManager` (zero-disk `UpdateAdvancements`, FIFO maks-2 / 2,5 detik + fallback chat Bedrock).
  - `NativeDialogManager` + `PacketEventsDialogSender` (Java `>=1.21.6`, callback sekali pakai `/apexdialogcb`, `/guide`, `/rules`, konfirmasi tunggal `/kingdom`).
  - `FloatingCombatTextManager` (cap `80`, menggantikan angka abu-abu ganda `MythicLib`), `CombatHudService`, `ServerLinksManager` (ESC Pause + `/links`), `ApexsionsAudioManager` (4-level ducking + `/music`), dan menu `/hud` 36-slot (11 toggle `HudPreferenceStore`).
  - Resource Pack Java V6.5 live: `https://pack.apexsions.com/apexsions-rp-d551fa0d.zip` (`20.82 MiB`, `21,835,795 B`, SHA-1 `d551fa0db3d8da9b4073c70e86d257f9eeac1bd2`, UUID `d4461851-d3a9-528a-a472-dcca40cfc26e`, `6,729` file, `12/12` rank badges `U+E101..U+E10C` incl. Tier IV `duke` Pink Tulip, `291` `.ogg` incl. `33` SFX tempur, `211` model VFX multi-frame, `48/48` ikan Fisch V3 `128×128`).
- **V6.3 `WorldKioskEngine` SPI (`com.apexsions.core.kiosk.*`):**
  - Mesin kios papan peta interaktif per-pemain (`4×3` virtual `GlowItemFrame` + `512×384` async `Graphics2D` `MapCanvas` 5-bit LUT + `diffDirtyTiles`).
  - Isolasi penuh `PacketEvents` di `PacketEventsKioskTransport` (resolusi refleksi `HangingEntity.DATA_DIRECTION` & `ItemFrame.DATA_ITEM`/`DATA_ROTATION` dengan branching `ClientVersion.V_1_21_6`).
  - Preview `ItemDisplay` khusus Java pada `Z=+0.06` di kotak ikon terpisah; pemain Bedrock menerima emblem 2D tajam. Raytrace 2-tick, klik/tap debounce `150 ms`, keluar `Shift 2×` (`450 ms`), dan cleanup sinkron di `onDisable()`. Dibuka lintas-plugin via `ApexsionsCoreProvider.get().openWorldKiosk(...)`.
