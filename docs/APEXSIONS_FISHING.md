# ApexsionsFishing — Technical Manual

Panduan teknis dan operasional untuk modul **`ApexsionsFishing`** pada ekosistem **Apexsions — The Peak Civilizations**.

> **Game Server:** `apexsions.com` (Java `25565` · Bedrock `19132`)  
> **Web Platform:** `https://web.apexsions.com`  
> **Target Runtime:** Paper 26.2 compile / **Paper 26.3 live** (Java 21 LTS)

---

## 1. Ikhtisar Arsitektur (Ultimate Fusion Fishing V5.4–V6.3)

`ApexsionsFishing` menyediakan pengalaman **Ultimate Fusion Fishing**: memancing manual dengan **Minigame HUD Pixel-Art 4-Mode** (`BAR_BALANCE`, `REEL_TENSION`, `TIMING_ZONE`, QTE `DIRECTION_DANCE`) yang mengunci `ActionBarArbiter` P4, **3-class Hybrid Auto-Catch** (`NATIVE`, `RANK_HYBRID`, `MANUAL_ONLY`), **`48` spesies Pure Roblox Fisch V3** (`CMD 3001–3048`, Water/Lava/Void `128×128`), **`15` joran**, **`10` pelampung kosmetik** (`CMD 2101–2110`), Hub 3-tingkat berlukis + **Kios Dermaga (`/fish kiosk`)**, **`FishLeapAnimator` (`1.4×–3.2×`)**, panduan **`/fish guide [1..4]` + Web Codex (`/guide/fishing`)**, **Scales** (`/fish scales`), mata uang **Entropy** (`/fish gut`), **6 Entropy Skills**, **10 Rod Augments** (`/fish augment`), Delivery/Fishfinder/Angler Gear/Fish Trap/Fishing Totem, Daily Bounties (`/fish bounty`), Global Surge (`/fish surge`), turnamen Derby 5-mode (`/fish derby`), Fishing Vault 1–30 halaman, integrasi zona WorldEdit + Community Aura, F2P Auto-Trash + Sovereign+ Auto-Sell overflow, serta integrasi V5.6 (6 bingkai tooltip rarity, toast tangkapan langka, dan floating catch text via `ApexsionsCoreProvider.get()`).

---

## 2. Tabel Spesies & Rarity 6-Tier (`loot.yml` — `48` Spesies Pure Roblox Fisch V3)

Katalog V5.9–V6.3 memuat **`48` spesies ikan Pure Roblox Fisch V3 (`CMD 3001–3048`, Water/Lava/Void `128×128`)** lintas 6 tier rarity (`COMMON`, `UNCOMMON`, `RARE`, `EPIC`, `LEGENDARY`, `SECRET`) berbasis distribusi bobot Gaussian. Setiap lemparan menggulung kategori loot bawaan (`55%` Ikan, `30%` Sampah Laut, `15%` Harta Karun) yang dimodifikasi oleh keberuntungan pancingan, augment joran, dan zona memancing. Harta karun berupa `ENCHANTED_BOOK`, `FISHING_ROD`, dan `BOW` otomatis dibekali enchantment vanilla valid.

*(15 spesies inti klasik di bawah tetap menjadi tulang punggung katalog, dilengkapi 33 spesies ekspansi Air/Lava/Void di `loot.yml` — total `48` spesies):*

| Tier | Spesies (`loot.yml`) | Rentang Bobot Normal | Harga Dasar (`base-price`) |
| :--- | :--- | :---: | :---: |
| **COMMON** | Ikan Kod Atlantik, Ikan Karper Danau, Ikan Lele Rawa | 0.5 – 6.5 kg | Rp 60 – Rp 110 |
| **UNCOMMON** | Ikan Salmon Merah, Ikan Badut Terumbu, Ikan Buntal Karang, Ikan Bass Muara | 0.2 – 12.0 kg | Rp 180 – Rp 350 |
| **RARE** | Tuna Sirip Biru, Ikan Pari Emas | 10.0 – 65.0 kg | Rp 950 – Rp 1.350 |
| **EPIC** | Ikan Todak Samudra, Arapaima Sungai Tua | 40.0 – 220.0 kg | Rp 3.400 – Rp 4.600 |
| **LEGENDARY** | Megalodon Muda, Ikan Bayangan Palung | 150.0 – 800.0 kg | Rp 19.000 – Rp 26.000 |
| **SECRET** | Inti Leviathan, Koi Aetherion | 500.0 – 2.000.0 kg | Rp 160.000 – Rp 200.000 |

- **Proteksi Ikan Koleksi:** Ikan hasil tangkapan khusus (`CatchType.FISH`) dilindungi dari konsumsi tidak sengaja (`PlayerItemConsumeEvent`) dan crafting (`PrepareItemCraftEvent` / `CraftItemEvent`, misalnya mencegah crafting Conduit dari item Secret).
- **Siaran Tangkapan:** Hanya tangkapan **Secret** yang diumumkan ke server (1 baris bersih) dengan efek suara lokal dalam radius 24 blok. Tangkapan **Legendary** menampilkan notifikasi personal kepada pemancing.

---

## 3. Formula Harga Jual Ikan (`LootGenerator.calculateFishPrice`)

Harga jual dihitung dengan **satu pengali bobot** (tanpa pengali ganda tier):

$$\text{Harga Final} = \text{round}\left(\text{basePrice} \times \left(1.0 + 0.5 \times \text{clamp}(r, 0, 1) + b_{\text{crit}}\right)\right)$$

dengan:
- $r = \dfrac{\text{weight} - \text{minWeight}}{\max(0.01,\; \text{maxWeight} - \text{minWeight})}$
- $b_{\text{crit}} = 0.25$ jika $\text{weight} > \text{maxWeight}$ (tangkapan berat kritis, batas maksimum total `1.75x` dari `base-price`; misalnya Koi Aetherion maks `Rp 350.000`), atau $0$ jika dalam rentang normal (`1.0x` – `1.5x`).

Penjualan melalui `/fish sell` menyalurkan pendapatan dalam mata uang **Rupiah** via `ApexsionsEconomyAPI.deposit(uuid, "rupiah", totalRevenue)`. Ketersediaan ekonomi dan setoran diverifikasi terlebih dahulu sebelum ikan dihapus dari kotak jual/inventori. Fitur **Jual Cepat** hanya memindai slot inventori utama (`0..35`) sehingga ikan trofi di offhand tetap aman.

---

## 4. Pancingan, Hybrid Auto-Catch, Pelampung, Entropy & 10 Augment

### Ekspansi Katalog V5.3–V6.3 (`rods.yml`, `baits.yml`, & Cosmetics)
- **`15` Joran (Fisch-Inspired):** Terbagi ke dalam **3 kelas Hybrid Auto-Catch**:
  - `NATIVE`: Selalu mendukung Auto-Catch (termasuk `standard_autocatch` & `lucky_autocatch`).
  - `RANK_HYBRID`: Membuka Auto-Catch bertahap berdasarkan rank (`Trident Rod` `Ascendant+`, `Rod of the Depths` `Archon+`, `Galaxy Astral Rod` `Emperor+`).
  - `MANUAL_ONLY`: Khusus minigame manual (`apexsions.fishing.autofish.bypass`, `default: false` termasuk OP).
- **`10` Pelampung Kosmetik (`CMD 2101–2110`):** Terpisah dari joran, dibuka/diberikan via `/fish bobber give`, terisolasi aman untuk Bedrock.
- **Minigame HUD Pixel-Art 4-Mode (V5.4–V5.9):** `BAR_BALANCE`, `REEL_TENSION`, `TIMING_ZONE`, dan QTE `DIRECTION_DANCE` dengan penguncian `ActionBarArbiter` P4 (menunda banner wilayah dan toast non-kritis hingga tangkapan selesai).
- **Scales, Entropy, 6 Entropy Skills & 10 Rod Augments (V5.4–V5.9):** Timbang/evaluasi ikan (`/fish scales`), potong ikan menjadi **Entropy** (`/fish gut`), buka **6 Entropy Skills**, lalu pasang hingga **10 Augment Joran** (`/fish augment`).
- **Auto-Trash & Overflow Auto-Sell:** Auto-Trash sampah laut gratis untuk semua pemain; Auto-Sell saat Inventori + Vault penuh khusus `Sovereign+` (`apexsions.fishing.autosell.overflow`, selalu melindungi tangkapan `LEGENDARY`/`SECRET`).
- **Event & Misi:** Daily Bounties (`/fish bounty`), Global Fishing Surge (`/fish surge`), turnamen Derby 5-mode (`/fish derby`), dan alert DiscordSRV untuk tangkapan langka.
- **Upgrade V6.3 (Fisch V3, FishLeap Sinematik & Kios Dermaga):**
  - **`48/48` Spesies Fisch V3 (`CMD 3001–3048`):** Seluruh atlas & model ikan Air/Lava/Void diganti ke paket `128×128` cel-shaded mulus di RP V6.3 (`apexsions-rp-a9f89b73.zip`); RP V6.4 (`apexsions-rp-dbb1033b.zip`) mempertahankan seluruh aset `48/48` Fisch V3 identik byte-per-byte.
  - **`FishLeapAnimator` (`1.4×–3.2×`):** Lompatan tangkapan berbasis `ItemDisplay` khusus Java (`COMMON`/`UNCOMMON` `1.4×`, `RARE` `1.8×`, `EPIC` `2.2×`, `LEGENDARY` `2.8×`, `SECRET` `3.2×`, `14–18` tick parabola), partikel & suara habitat untuk Bedrock, serta flush sinkron saat quit/shutdown (`shutdownSync()`).
  - **Kios Dermaga (`/fish kiosk`):** Implementasi `FishingKioskProvider` di atas `WorldKioskEngine` SPI `ApexsionsCore` (`4` tab: `JORAN`, `UMPAN & CHUM`, `PELAMPUNG`, `PASAR IKAN`, penjualan atomik slot `0..35` melindungi offhand, tombol akses cepat slot `48` di `/fish`).

### Katalog Pancingan Auto-Catch Inti (`rods.yml`)
| ID | Nama | Mode | Jeda | Bonus | Min Level | Ketahanan | Harga |
| :--- | :--- | :---: | :---: | :--- | :---: | :---: | :--- |
| `standard_autocatch` | Pancingan Auto-Catch | Auto-Catch | 20 detik | - | Level 1 | Unbreakable | Rp 25.000 / 50 Diamond |
| `lucky_autocatch` | Pancingan Auto-Catch Beruntung | Auto-Catch | 15 detik | +25% Luck, +20% Bobot | Level 15 | Unbreakable | Rp 95.000 / 180 Diamond |

- **Umpan Virtual (`baits.yml`):** Saldo kuota virtual terpotong 1 setiap kali tangkapan Auto-Catch berhasil (pancingan manual tidak membutuhkan umpan):
  - `starter`: 50 kuota — Rp 1.500 / 3 Diamond
  - `standard`: 200 kuota — Rp 5.000 / 10 Diamond
  - `expert`: 500 kuota — Rp 11.000 / 22 Diamond
  - `ocean_master`: 1.000 kuota — Rp 20.000 / 40 Diamond
- **Keamanan AFK Fishing:** Memvalidasi kedalaman blok `Material.WATER` asli (bukan lava), syarat level (`apexsions.fishing.bypasslevel`), aturan zona di lokasi pelampung, dan membatalkan timer aktif maupun auto-recast saat berpindah slot, teleport, ganti dunia, mati, atau klik inventori pada slot pancingan.
- **Progresi XP (`ApexsionsCore`):** Tangkapan AFK memberikan XP `XpSource.FISHING` (5–120 XP sesuai kelangkaan, dikali `xpMultiplier` zona), sedangkan tangkapan manual menambahkan bonus XP kelangkaan & zona di atas XP dasar `ApexsionsCore`.
- **Keamanan Anvil (`RodAnvilMergeListener`):** Hanya mengizinkan penggabungan pancingan kustom dengan `FISHING_ROD` lain atau `ENCHANTED_BOOK` ber-enchantment legal pancingan (`LURE`, `LUCK_OF_THE_SEA`, `UNBREAKING`, `MENDING`, `VANISHING_CURSE`), menghormati hasil `ApexsionsCustomEnchants` tanpa menimpa PDC/lore, menyalin flag `unbreakable` & `CustomModelData`, serta menyanitasi rename teks polos (`Component.text`).

---

## 5. Fishing Vault Multi-Halaman (`/vault`)

- **Kapasitas:** 1 hingga 30 halaman (`settings.vault.max-pages`), masing-masing 45 slot penyimpanan + 9 tombol navigasi (GUI 54 slot).
- **Ekspansi (`vault-prices.yml`):**
  - Halaman 1: Gratis bawaan.
  - Halaman 2–5 (`rupiah-page-limit: 5`): Rupiah atau Diamond (`Rp 15.000`–`Rp 80.000` / `30`–`160` Diamond).
  - Halaman 6–30: Khusus Diamond (`200`–`2.000` Diamond). Mendukung klik kiri/tap langsung untuk pemain Bedrock.
- **Keamanan & Penyimpanan:** Memblokir `SWAP_OFFHAND` (`F`), mengunci sesi brankas agar tidak dibuka bersamaan oleh 2 pengguna, menyuntikkan auto-deposit langsung ke GUI yang sedang terbuka agar tidak tertimpa saat ditutup, menyimpan YAML secara asynchronous ter-debounce, serta melakukan sinkronisasi penuh (`vaultCache` ∪ `statsCache`) saat shutdown.

---

## 6. Dukungan Bedrock / Geyser

- Semua toko (`RodShopGUI`, `BaitShopGUI`, `VaultShopGUI`) memiliki tombol **Mode Bayar (Rupiah / Diamond)** sehingga pemain Bedrock cukup melakukan tap untuk memilih mata uang maupun membeli halaman Diamond-only (6–30).
- Input admin (`AdminRodCreatorGUI`) memakai urutan prioritas: Floodgate/Cumulus CustomForm → NightCore Dialog → `NumericAdjusterGUI` (lengkap dengan tombol ketik via chat dan penanganan tutup GUI) & fallback input chat aman.

---

## 7. Papan Peringkat Top Angler (`/fish top`)

- Snapshot papan peringkat (Tangkapan Terberat, Total Bobot, Total Ikan) dan ranking pemain (`%apexsionsfishing_top_angler_rank%`) diperbarui secara asynchronous setiap 60 detik tanpa memblokir main thread.
- Akun staf, OP, dan entitas Aetherion disaring keluar melalui `ApexsionsCoreAPI.isLeaderboardExempt(uuid)` dan fallback pengecekan operator/permission.

---

## 8. Matriks Perintah & Permissions

| Perintah | Alias | Deskripsi | Konsol | Permission | Default |
| :--- | :--- | :--- | :---: | :--- | :---: |
| `/fish` | `/fishing`, `/mancing` | Membuka Profil & Hub Memancing (dilengkapi tombol Kios Dermaga di slot `48`) | Tidak | `apexsions.fishing.use` | `true` |
| `/fish kiosk` | `/fish kios`, `/fish dermaga`, `/fish booth` | Membuka Kios Dermaga interaktif 4-tab (fallback otomatis ke `/fish` jika transport nonaktif) | Tidak | `apexsions.fishing.use` | `true` |
| `/fishingarea` | `/fisharea`, `/areamancing` | Teleport langsung ke lokasi Fishing Area | Tidak | `apexsions.fishing.area` | `true` |
| `/fishingarea set` | `/fishingarea sethere` | Menetapkan koordinat Fishing Area di lokasi admin berdiri | Tidak | `apexsions.fishing.admin` | `op` |
| `/fishingarea set <x> <y> <z> [world] [yaw] [pitch]` | - | Menetapkan koordinat Fishing Area langsung via chat/konsol | Ya | `apexsions.fishing.admin` | `op` |
| `/fishingarea info` / `unset` | - | Melihat atau menghapus koordinat Fishing Area aktif | Ya | `apexsions.fishing.area` / `admin` | `true` / `op` |
| `/vault [halaman]` | `/fishvault`, `/fvault` | Membuka Brankas Memancing | Tidak | `apexsions.fishing.vault` | `true` |
| `/fish vault [pemain\|hal]` | `/fish brankas` | Membuka brankas pribadi atau milik pemain (Admin) | Tidak | `apexsions.fishing.vault` | `true` |
| `/fish shop` | `/fish toko` | Membuka Toko Pancingan Resmi | Tidak | `apexsions.fishing.use` | `true` |
| `/fish vaultshop` | `/fish belibrankas` | Membuka Toko Ekspansi Brankas | Tidak | `apexsions.fishing.use` | `true` |
| `/fish sell` | `/fish jual` | Membuka Pasar Jual Ikan | Tidak | `apexsions.fishing.use` | `true` |
| `/fish top` | `/fish leaderboard`, `/fish peringkat` | Membuka Papan Peringkat Top Angler | Tidak | `apexsions.fishing.use` | `true` |
| `/fish journal` | `/fish pedia`, `/fish jurnal` | Membuka Jurnal Spesies Ikan | Tidak | `apexsions.fishing.use` | `true` |
| `/fish bait` | `/fish umpan` | Membuka Toko Kuota Umpan Virtual | Tidak | `apexsions.fishing.use` | `true` |
| `/autofish` | `/afish`, `/togglefish`, `/autofishing` | Toggle mode Auto-Catch pribadi | Tidak | `apexsions.fishing.use` | `true` |
| `/fish scales` | `/fish timbang`, `/fish evaluator` | Evaluasi skala & bobot hasil tangkapan | Tidak | `apexsions.fishing.use` | `true` |
| `/fish gut` | `/fish potong`, `/fish entropy` | Konversi ikan menjadi Fishing Entropy | Tidak | `apexsions.fishing.use` | `true` |
| `/fish augment` | `/fish augments`, `/fish socket` | Memasang 8 socket Augment pada joran 3D | Tidak | `apexsions.fishing.use` | `true` |
| `/fish bounty` | `/fish bounties`, `/fish orders`, `/fish misi` | Pesanan & misi harian memancing | Tidak | `apexsions.fishing.use` | `true` |
| `/fish bobber` | `/fish pelampung`, `/fish lure` | Memilih / memberi 10 pelampung kosmetik 3D (`give`/`unlock` admin) | `give`: Ya | `apexsions.fishing.use` / `admin` | `true` / `op` |
| `/fish surge` | `/fish frenzy` | Mengelola event Global Fishing Surge | Ya | `apexsions.fishing.admin` | `op` |
| `/fish derby` | `/fish lomba`, `/fish turnamen` | Mengelola turnamen Fishing Derby | Ya | `apexsions.fishing.admin` | `op` |
| `/fish trash` / `autosell` | `/fish autotrash`, `/fish jualotomatis` | Toggle F2P Auto-Trash / Sovereign+ Auto-Sell overflow | Tidak | `use` / `autosell.overflow` | `true` / `false` |
| `/fish bait <give\|set\|take> <pemain> <jml>` | `/fish umpan ...` | Mengelola saldo umpan virtual pemain | Ya | `apexsions.fishing.admin` | `op` |
| `/fish give <pemain> <rod_id>` | - | Memberikan pancingan katalog ke pemain | Ya | `apexsions.fishing.admin` | `op` |
| `/fish zone <subcmd>` | `/fish area` | Mengelola Zona Memancing WorldEdit (`gui`, `wand`, `list`, `create`, `delete`, `info`, `tp`, `set`) | Tidak | `apexsions.fishing.admin` | `op` |
| `/fish admin` | - | Membuka Panel Admin Hub Memancing | Tidak | `apexsions.fishing.admin` | `op` |
| `/fish creator` | `/fish create` | Membuka Admin Rod Creator GUI | Tidak | `apexsions.fishing.admin` | `op` |
| `/fish reload` | - | Memuat ulang semua konfigurasi & cache leaderboard | Ya | `apexsions.fishing.admin` | `op` |

Permission tambahan (`plugin.yml`):
- `apexsions.fishing.bypasslevel` (`default: op`) — Mengabaikan syarat minimal level saat membeli atau memakai pancingan kustom.
- `apexsions.fishing.autofish.trident` / `.depths` / `.galaxy` / `.hybrid` (`default: op`) — Akses kelas `RANK_HYBRID` (Ascendant / Archon / Emperor+).
- `apexsions.fishing.autofish.bypass` (`default: false`) — Override `MANUAL_ONLY` (default `false` termasuk OP).
- `apexsions.fishing.bait.save.10..50` & `apexsions.fishing.speed.10..25` (`default: false`) — Perk hemat umpan & percepatan AFK per rank.
- `apexsions.fishing.autosell.overflow` (`default: false`) — Auto-Sell saat Inventori & Vault penuh (Sovereign+, melindungi `LEGENDARY`/`SECRET`).
