# ApexsionsFishing

> **Brand:** `Apexsions` — `The Peak Civilizations`  
> **Game Server:** `apexsions.com` (Java `25565` · Bedrock `19132`)  
> **Web Platform:** `https://web.apexsions.com`  
> **Target Runtime:** Paper 26.2 compile / **Paper 26.3 live** (Java 21 LTS)

Modul memancing resmi untuk **Apexsions** (**Ultimate Fusion Fishing V5.4–V6.3**). Mencakup memancing manual dengan **Minigame HUD 4-Mode** (`BAR_BALANCE`, `REEL_TENSION`, `TIMING_ZONE`, QTE `DIRECTION_DANCE`), **3-class Hybrid Auto-Catch** (`/autofish`), **`48/48` Pure Roblox Fisch V3** (`CMD 3001–3048`, Water/Lava/Void `128×128`), **`15` joran**, **`10` pelampung kosmetik** (`CMD 2101–2110`), Hub 3-tingkat (`U+E450..E454`) + **Kios Dermaga (`/fish kiosk`)**, **`FishLeapAnimator` (`1.4×–3.2×`)**, panduan `/fish guide [1..4]` + Web Codex `/guide/fishing`, **Scales**, **Entropy** (`/fish gut`), **6 Entropy Skills**, **10 Rod Augments** (`/fish augment`), Delivery, Fishfinder & Angler Armor Set, Fish Trap, Fishing Totem, Daily Bounties, Global Surge, Derby 5-mode, Fishing Vault hingga 30 halaman, dan Top Angler leaderboard.

---

## Fitur Utama

- **AFK Auto-Catch & Memancing Manual:** Joran Auto-Catch menarik kail secara otomatis dengan konsumsi 1 kuota umpan virtual per tangkapan, memvalidasi kedalaman `Material.WATER` asli, dan memberikan XP progresi `ApexsionsCore` (`XpSource.FISHING`).
- **Rarity & Weight Engine 6-Tier (`loot.yml`):** `48` spesies ikan (`CMD 3001–3048` di Water/Lava/Void) dengan bobot distribusi Gaussian, harga jual satu-pengali (`1.0x`–`1.5x` normal, maks `1.75x` bobot kritis), dan proteksi terhadap konsumsi/crafting tidak sengaja.
- **Ultimate Fusion Mechanics (V5.4–V6.3):** Minigame HUD 4-mode (termasuk QTE `DIRECTION_DANCE`, mengunci `ActionBarArbiter` P4), Hub 3-tingkat + **Kios Dermaga (`/fish kiosk`)**, **`FishLeapAnimator` (`1.4×–3.2×` parabola Java + partikel/suara Bedrock)**, `/fish guide [1..4]`, Web Codex `/guide/fishing`, Scales (`/fish scales`), Entropy (`/fish gut`), 6 Entropy Skills, 10 Rod Augments (`/fish augment`), 10 pelampung kosmetik (`/fish bobber`), Delivery, Fishfinder (`2201`), Angler Armor Set, Fish Trap (`2202`), Fishing Totem, Daily Bounties (`/fish bounty`), Surge (`/fish surge`), Derby 5-mode (`/fish derby`), F2P Auto-Trash + Sovereign+ Auto-Sell overflow, serta integrasi V5.6 (tooltip rarity, toast tangkapan langka, & floating catch text).
- **Fishing Vault (`/vault`):** Penyimpanan 1–30 halaman (45 slot/halaman) khusus barang memancing dengan proteksi `SWAP_OFFHAND`, penguncian sesi ganda, sinkronisasi auto-deposit live, dan penyimpanan YAML asynchronous.
- **Toko Ramah Bedrock (`/fish shop`, `/fish bait`, `/fish vaultshop`):** Dilengkapi tombol ganti mode pembayaran (Rupiah/Diamond) dan dukungan tap langsung pada halaman Diamond-only (6–30).
- **Zona Memancing WorldEdit (`/fish zone`):** Area kuboid bervolume 64-bit (`long`) dengan pengaturan izin AFK serta pengganda Rate, Rarity, Weight, dan XP.
- **Top Angler (`/fish top`):** Papan peringkat ter-cache async setiap 60 detik dengan penyaringan otomatis akun staf/OP/Aetherion.

---

## Ringkasan Perintah & Permissions

| Perintah | Deskripsi | Konsol | Permission | Default |
| :--- | :--- | :---: | :--- | :---: |
| `/fish` / `/autofish` | Menu Hub 54-slot & toggle mode Auto-Catch | Tidak | `apexsions.fishing.use` | `true` |
| `/fish scales` / `gut` / `augment` / `bounty` / `bobber` | Scales, Entropy, 10 Rod Augments, Daily Bounties, & Pelampung Kosmetik | `bobber give`: Ya | `use` / `admin` | `true` / `op` |
| `/fish kiosk` / `guide [1..4]` | Kios Dermaga (`4` tab via `WorldKioskEngine`) & panduan 4-bab | Tidak | `apexsions.fishing.use` | `true` |
| `/fish surge` / `derby` | Event Global Fishing Surge & turnamen Derby | Ya | `apexsions.fishing.admin` | `op` |
| `/fishingarea` | Teleport ke Fishing Area (`set`/`info`/`unset` admin) | `set <xyz>`: Ya | `area` / `admin` | `true` / `op` |
| `/vault [hal]` | Membuka Fishing Vault | Tidak | `apexsions.fishing.vault` | `true` |
| `/fish shop` / `bait` / `vaultshop` / `sell` | Toko pancingan, umpan, brankas, dan jual ikan | Tidak | `apexsions.fishing.use` | `true` |
| `/fish top` / `journal` | Papan peringkat & jurnal spesies ikan | Tidak | `apexsions.fishing.use` | `true` |
| `/fish give <pemain> <rod_id>` | Memberikan pancingan katalog | Ya | `apexsions.fishing.admin` | `op` |
| `/fish bait <give\|set\|take> <pemain> <jml>` | Mengelola kuota umpan pemain | Ya | `apexsions.fishing.admin` | `op` |
| `/fish zone <subcmd>` | Manajemen zona memancing WorldEdit | Tidak | `apexsions.fishing.admin` | `op` |
| `/fish admin` / `creator` / `reload` | Panel admin, Rod Creator, dan reload | `reload`: Ya | `apexsions.fishing.admin` | `op` |

Permission tambahan: `apexsions.fishing.bypasslevel` (`default: op`).

---

## Dependensi (Softdepend / Provided)

- `ApexsionsCore` — Level, progresi `XpSource.FISHING`, dan pengecualian leaderboard staf.
- `ApexsionsEconomy` — Transaksi Rupiah & Diamond (penjualan ikan & seluruh toko).
- `ApexsionsCustomEnchants` — Kompatibilitas penggabungan Anvil pancingan.
- `PlaceholderAPI` — Ekspansi `%apexsionsfishing_*%` (lihat `docs/placeholders/ApexsionsFishing.md`).
- `WorldEdit` — Seleksi kuboid zona memancing.
