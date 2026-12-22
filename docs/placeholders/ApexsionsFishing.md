# PlaceholderAPI — ApexsionsFishing

> **Plugin:** `ApexsionsFishing`  
> **Author:** Nueeva / Apexsions  
> **Identifier PAPI:** `%apexsionsfishing_<placeholder>%`

Seluruh placeholder `ApexsionsFishing` bersifat **non-blocking** dan **thread-safe**: data statistik, brankas, peringkat, serta zona lokasi dibaca langsung dari cache memori (tanpa akses disk sinkron atau panggilan `Player#getLocation()` dari thread async). Nama spesies dan nama zona otomatis dibersihkan dari tag MiniMessage menjadi teks polos agar aman untuk TAB, Scoreboard, dan hologram.

---

## Daftar Placeholder Lengkap

| Placeholder | Alias | Tipe Nilai | Contoh Output | Keterangan |
| :--- | :--- | :--- | :--- | :--- |
| `%apexsionsfishing_caught_total%` | `total_caught` | Integer | `342` | Total ekor ikan yang telah ditangkap pemain. |
| `%apexsionsfishing_heaviest_weight%` | - | String | `145.8 kg` | Bobot ikan terberat yang pernah ditangkap pemain. |
| `%apexsionsfishing_heaviest_fish%` | - | String (Plain) | `Koi Aetherion` | Nama spesies ikan terberat pemain (tanpa tag MiniMessage). |
| `%apexsionsfishing_vault_pages%` | `vault_unlocked_pages` | Integer | `4` | Jumlah halaman Fishing Vault yang telah terbuka. |
| `%apexsionsfishing_vault_max_pages%` | - | Integer | `30` | Batas maksimum halaman brankas sesuai `config.yml` (`settings.vault.max-pages`). |
| `%apexsionsfishing_bait_count%` | `virtual_bait` | Integer | `250` | Sisa kuota umpan virtual aktif milik pemain. |
| `%apexsionsfishing_entropy%` | - | Integer | `1450` | Saldo Fishing Entropy milik pemain (dari tangkapan & `/fish gut`, dipakai di `/fish augment`). |
| `%apexsionsfishing_autofish%` | `auto_fishing` | Boolean | `true` / `false` | Status toggle Auto-Catch pribadi pemain (`/autofish` / `/fish toggle`). |
| `%apexsionsfishing_journal_discovered%` | - | Integer | `11` | Jumlah spesies unik yang sudah tercatat di Jurnal Ikan pemain. |
| `%apexsionsfishing_journal_total%` | - | Integer | `48` | Total seluruh spesies ikan (Water/Lava/Void) yang terdaftar di `loot.yml`. |
| `%apexsionsfishing_top_angler_rank%` | - | String | `#3` atau `Unranked` | Peringkat pemain di papan skor Top Angler (diambil dari cache async 60 detik, staf/OP disaring keluar). |
| `%apexsionsfishing_in_zone%` | - | Boolean | `true` / `false` | Status apakah pemain sedang berada di dalam Zona Memancing resmi. |
| `%apexsionsfishing_zone_name%` | - | String (Plain) | `Danau Spawn` atau `-` | Nama tampilan zona memancing saat ini (tanpa tag MiniMessage). |
| `%apexsionsfishing_zone_id%` | - | String | `danau_spawn` atau `-` | ID teknis zona memancing saat ini. |
| `%apexsionsfishing_zone_rate%` | - | Decimal | `1.5` | Pengganda kecepatan sambaran ikan di zona saat ini (`1.0` di luar zona). |
| `%apexsionsfishing_zone_rarity%` | - | Decimal | `1.5` | Pengganda peluang ikan langka di zona saat ini (`1.0` di luar zona). |
| `%apexsionsfishing_zone_afk%` | - | Boolean | `true` / `false` | Status izin AFK Fishing di zona saat ini. |
| `%apexsionsfishing_bait_save%` | - | String | `30%` | Persentase Hemat Umpan Auto-Catch berdasarkan Rank pemain (`Ascendant` 10% s/d `Sions` 50%). |
| `%apexsionsfishing_autofish_speed%` | - | String | `15%` | Persentase percepatan jeda AFK Auto-Catch berdasarkan Rank pemain (`Archon` 10% s/d `Sions` 25%). |
| `%apexsionsfishing_autofish_tier%` | - | String | `Hybrid Penuh (Umum + Trident + Depths)` | Ringkasan kelas akses Hybrid Auto-Catch milik pemain. |
| `%apexsionsfishing_combo%` | - | Integer | `7` | Jumlah streak tangkapan Minigame Manual berturut-turut saat ini (maks 10x). |
| `%apexsionsfishing_pity%` | - | Integer | `18` | Jumlah tangkapan non-langka berturut-turut (di atas 15 memicu bonus Pity Rare+). |
| `%apexsionsfishing_surge_active%` | - | Boolean | `true` / `false` | Status aktif tidaknya event Global Fishing Surge server-wide. |
| `%apexsionsfishing_derby_active%` | - | Boolean | `true` / `false` | Status aktif tidaknya turnamen Fishing Derby. |

---

## Contoh Penggunaan di Scoreboard / TAB

```yaml
lines:
  - "<#38bdf8><bold>APEXSIONS FISHING</bold></#38bdf8>"
  - "<gray>Tangkapan:</gray> <yellow>%apexsionsfishing_caught_total% ekor</yellow>"
  - "<gray>Rekor:</gray> <gold>%apexsionsfishing_heaviest_weight%</gold> <dark_gray>(%apexsionsfishing_heaviest_fish%)</dark_gray>"
  - "<gray>Peringkat:</gray> <aqua>%apexsionsfishing_top_angler_rank%</aqua>"
  - "<gray>Brankas:</gray> <green>%apexsionsfishing_vault_pages%/%apexsionsfishing_vault_max_pages% hal</green>"
  - "<gray>Umpan:</gray> <gold>%apexsionsfishing_bait_count% kuota</gold>"
  - "<gray>Jurnal:</gray> <light_purple>%apexsionsfishing_journal_discovered%/%apexsionsfishing_journal_total%</light_purple>"
```
