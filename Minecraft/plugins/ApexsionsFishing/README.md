# ApexsionsFishing

> **Brand:** `Apexsions` — `The Peak Civilizations`  
> **Game Server:** `apexsions.com` (Java `25565` · Bedrock `19132`)  
> **Web Platform:** `https://web.apexsions.com`  
> **Target Runtime:** Paper 26.2+ (Java 21 LTS)

Modul memancing resmi untuk **Apexsions**. Mencakup memancing manual & AFK Auto-Catch, 15 spesies ikan 6-tier (`COMMON` hingga `SECRET`), Fishing Vault hingga 30 halaman, pasar jual ikan, toko pancingan & kuota umpan virtual (Java & Bedrock), zona memancing WorldEdit, progresi XP `ApexsionsCore`, serta papan peringkat Top Angler.

---

## Fitur Utama

- **AFK Auto-Catch & Memancing Manual:** Joran Auto-Catch menarik kail secara otomatis dengan konsumsi 1 kuota umpan virtual per tangkapan, memvalidasi kedalaman `Material.WATER` asli, dan memberikan XP progresi `ApexsionsCore` (`XpSource.FISHING`).
- **Rarity & Weight Engine 6-Tier (`loot.yml`):** 15 spesies ikan dengan bobot distribusi Gaussian, harga jual satu-pengali (`1.0x`–`1.5x` normal, maks `1.75x` bobot kritis), dan proteksi terhadap konsumsi/crafting tidak sengaja.
- **Fishing Vault (`/vault`):** Penyimpanan 1–30 halaman (45 slot/halaman) khusus barang memancing dengan proteksi `SWAP_OFFHAND`, penguncian sesi ganda, sinkronisasi auto-deposit live, dan penyimpanan YAML asynchronous.
- **Toko Ramah Bedrock (`/fish shop`, `/fish bait`, `/fish vaultshop`):** Dilengkapi tombol ganti mode pembayaran (Rupiah/Diamond) dan dukungan tap langsung pada halaman Diamond-only (6–30).
- **Zona Memancing WorldEdit (`/fish zone`):** Area kuboid bervolume 64-bit (`long`) dengan pengaturan izin AFK serta pengganda Rate, Rarity, Weight, dan XP.
- **Top Angler (`/fish top`):** Papan peringkat ter-cache async setiap 60 detik dengan penyaringan otomatis akun staf/OP/Aetherion.

---

## Ringkasan Perintah & Permissions

| Perintah | Deskripsi | Konsol | Permission | Default |
| :--- | :--- | :---: | :--- | :---: |
| `/fish` | Menu utama & profil memancing | Tidak | `apexsions.fishing.use` | `true` |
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
