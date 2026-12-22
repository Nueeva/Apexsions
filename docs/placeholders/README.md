# 🌟 Panduan Lengkap PlaceholderAPI — Apexsions Plugin Suite

> **Server:** Apexsions  
> **Tagline:** *The Peak Civilizations*  
> **Target Runtime:** Paper 26.2 compile / **Paper 26.3 live** (Java 21 LTS)
> **Framework:** PlaceholderAPI (PAPI) v2.11.x  

Selamat datang di direktori dokumentasi resmi **PlaceholderAPI (PAPI)** untuk seluruh modul plugin dalam ekosistem **Apexsions**. Direktori ini menyajikan daftar placeholder terlengkap, format nilai, contoh output di dalam server, dan contoh integrasi pada TAB, Scoreboard, Hologram, Actionbar, serta Menu GUI.

---

## 📂 Daftar Berkas Dokumentasi per Plugin

Klik tautan berkas di bawah untuk membuka dokumentasi mendalam masing-masing plugin:

| Berkas Dokumentasi | Plugin Target | Identifier PAPI | Ringkasan Fungsi Placeholder |
| :--- | :--- | :--- | :--- |
| [ApexsionsCore.md](./ApexsionsCore.md) | **ApexsionsCore** | `%apexsions_*%`<br>`%apexsionscore_*%`<br>`%rel_apexsions_*%` | Level, XP, Progress Bar, Kerajaan (Kingdom/Region), Rank LuckPerms beranimasi, Badge per-viewer (`rank_glyph`/`rank_pill` & relational `%rel_apexsions_rank_glyph%`), Custom HUD & Ikon Mata Uang (`icon_rupiah/diamond/entropy`, `hud_zone`, `hud_compass`), Territory, Combat Tag, War, Online counts, dan Kosmetik. |
| [ApexsionsEconomy.md](./ApexsionsEconomy.md) | **ApexsionsEconomy** | `%apexsionseconomy_*%` | Multi-Currency (`rupiah` = `Rp.`, `diamond` = `💎`), saldo mentah, saldo terformat, dan total lelang aktif di Auction House. |
| [ApexsionsBattlepass.md](./ApexsionsBattlepass.md) | **ApexsionsBattlepass** | `%apexsionsbattlepass_*%` | Level Battlepass, XP, Required XP, Battle Coins mentah & terformat (`🪙`), Persentase Progres, Progress Bar visual, Tipe Pass (`CITIZEN`/`SIO`/`EXSIO`), Season aktif, dan sisa waktu season. |
| [ApexsionsChat.md](./ApexsionsChat.md) | **ApexsionsChat** | `%apexsionschat_*%` | Channel obrolan aktif pemain (`Global`, `Staff`, `Kingdom`), jumlah surat/mail belum terbaca di kotak pos, dan jumlah laporan (`open_reports`) staf. |
| [ApexsionsCrates.md](./ApexsionsCrates.md) | **ApexsionsCrates** | `%apexsionscrates_*%` | Kunci crate per ID, pembukaan tersedia, total openings, sisa cooldown pembukaan, milestone crate berikutnya, hadiah milestone, pembuka terakhir, hadiah terakhir rolled, serta placeholder internal konfigurasi. |
| [ApexsionsShop.md](./ApexsionsShop.md) | **ApexsionsShop** | `%apexsionsshop_*%` | Tarif pajak pasar kerajaan (`tax_rate`), pajak murni, total item terdaftar, jumlah kategori toko, serta kondisi cuaca dinamis pengubah harga pasar. |
| [ApexsionsMedia.md](./ApexsionsMedia.md) | **ApexsionsMedia** | Status & Integrasi | Integrasi banner interaktif, raytrace hover glow, URL action links, serta konsumsi placeholder PAPI dalam metadata banner. |
| [ApexsionsCustomEnchants.md](./ApexsionsCustomEnchants.md) | **ApexsionsCustomEnchants** | Status & Integrasi | Status integrasi placeholder untuk sistem custom enchantment, trigger set perlengkapan, dan lore item. |
| [ApexsionsFishing.md](./ApexsionsFishing.md) | **ApexsionsFishing** | `%apexsionsfishing_*%` | Statistik tangkapan `48` spesies ikan (Water/Lava/Void), jurnal, brankas, umpan virtual, **Entropy**, **Combo**, **Pity**, status **Global Surge** & **Derby**, zona memancing, tier Auto-Fish, dan rank Top Angler. |

---

## ⚡ Standar Penulisan Format Mata Uang di Apexsions

Sesuai dengan regulasi dan arsitektur resmi server **Apexsions**, seluruh penulisan mata uang wajib mematuhi standar simbol berikut:

1. **Rupiah (Mata Uang Utama / Ekonomi Standar)**:
   - Simbol/Prefix: `Rp.`
   - Contoh Output: `Rp. 25,000`
2. **Diamond (Mata Uang Premium / Hard Currency)**:
   - Simbol/Suffix: `💎`
   - Contoh Output: `150 💎`
3. **Battle Coins (Mata Uang Musiman Battlepass)**:
   - Simbol/Suffix: `🪙`
   - Contoh Output: `500 🪙`

---

## 🛠 Panduan Instalasi & Penggunaan

1. **Pastikan PlaceholderAPI terpasang:**  
   Unduh dan letakkan plugin `PlaceholderAPI-2.11.x.jar` di dalam folder `plugins/` server Minecraft Anda.
2. **Pasang Plugin Apexsions:**  
   Seluruh plugin Apexsions (`ApexsionsCore`, `ApexsionsEconomy`, dll.) akan secara otomatis mendeteksi dan mendaftarkan ekspansinya ke PlaceholderAPI saat server menyala (*onEnable*).
3. **Reload Konfigurasi:**  
   Jika Anda mengubah konfigurasi scoreboard, TAB, atau hologram, jalankan:
   ```text
   /papi reload
   /tab reload
   /dh reload
   ```
4. **Verifikasi Placeholder di Dalam Game:**  
   Gunakan perintah bawaan PAPI untuk menguji apakah placeholder berjalan semestinya:
   ```text
   /papi parse me %apexsions_level%
   /papi parse me %apexsionseconomy_rupiah_formatted%
   /papi parse me %apexsionsbattlepass_coins_formatted%
   ```

---

## 📌 Contoh Integrasi Papan Skor (Scoreboard)

Berikut adalah contoh implementasi pada plugin scoreboard (misal: TitleManager / TAB / Scoreboard-r):

```yaml
title: "<gradient:#FFD700:#FFA500><bold>APEXSIONS</bold></gradient>"
lines:
  - "&7&m---------------------"
  - "&fNama: &e%player_name%"
  - "&fPangkat: %apexsions_rank_badge%"
  - "&fKerajaan: %apexsions_kingdom_badge%"
  - "&7&m---------------------"
  - "&6Level: &f%apexsions_level% &7(%apexsions_xp_progressbar%&7)"
  - "&6Rupiah: &a%apexsionseconomy_rupiah_formatted%"
  - "&bDiamond: &f%apexsionseconomy_diamond_formatted%"
  - "&ePass Coins: &f%apexsionsbattlepass_coins_formatted%"
  - "&7&m---------------------"
  - "&fWilayah: &b%apexsions_current_territory_name%"
  - "&fStatus Perang: &c%apexsions_war_status%"
  - "&7&m---------------------"
  - "&eapexsions.com"
```
