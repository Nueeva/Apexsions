# 👑 PlaceholderAPI — ApexsionsCore

> **Plugin:** `ApexsionsCore`  
> **Author:** Antigravity / Apexsions Team  
> **Identifier PAPI:**  
> - `%apexsions_<placeholder>%`  
> - `%apexsionscore_<placeholder>%` *(Dukungan alias ganda)*  

Plugin **ApexsionsCore** merupakan fondasi utama peradaban server Apexsions. Seluruh sistem esensial—mulai dari Leveling, XP, Wilayah Kerajaan (*Kingdom*), Pangkat (*Rank LuckPerms*), Badge Beranimasi, Gelar Adat (*Custom Title*), Deteksi Teritori, Pertarungan (*Combat Tag*), Perang Kerajaan (*Kingdom War*), Statistik Online Kerajaan, hingga Kosmetik—tersedia secara lengkap melalui PlaceholderAPI.

---

## 📊 Daftar Placeholder Lengkap

### 1. Level & Progres Pengalaman (XP)

| Placeholder | Alias Alternatif | Tipe Nilai | Contoh Output | Keterangan Lengkap |
| :--- | :--- | :--- | :--- | :--- |
| `%apexsions_level%` | - | Angka (Integer) | `15` | Level peradaban pemain saat ini. |
| `%apexsions_xp%` | - | Angka (Long) | `4250` | Total XP yang dimiliki pemain pada level saat ini. |
| `%apexsions_req_xp%` | `%apexsions_xp_needed%`<br>`%apexsions_next_xp%` | Angka / Teks | `10000` atau `MAX` | Jumlah XP yang diperlukan untuk mencapai level berikutnya. Menampilkan `MAX` jika sudah level tertinggi. |
| `%apexsions_xp_progressbar%` | `%apexsions_progressbar%` | Visual Bar | `&e████&8░░░░░░` | Batang kemajuan (progress bar 10 segmen). Kuning (`&e`) untuk bagian terisi dan abu-abu (`&8`) untuk sisa. |
| `%apexsions_level_title%` | - | String | `Kesatria Pemula` | Gelar level resmi yang didapatkan sesuai pencapaian level pemain. |
| `%apexsions_level_badge%` | - | MiniMessage | `<gray>Lv. 15</gray>` | Badge level ringkas untuk chat, TAB, atau title. |
| `%apexsions_level_kingdom_badge%` | - | MiniMessage | `<#f5c542>Lv.15</#f5c542>` | Badge level (`Lv.X`) dengan warna khas kerajaan pemain (abu-abu jika belum memilih). |

---

### 2. Wilayah Kerajaan (Kingdom & Territory)

| Placeholder | Alias Alternatif | Tipe Nilai | Contoh Output | Keterangan Lengkap |
| :--- | :--- | :--- | :--- | :--- |
| `%apexsions_region%` | `%apexsions_kingdom%` | ID / Key (String) | `ZENITHAR`, `SOLTERRA`, `SYLVAMOOR`, `NONE` | ID internal kerajaan yang dipilih pemain. Menampilkan `NONE` jika belum memilih. |
| `%apexsions_region_name%` | `%apexsions_kingdom_name%`<br>`%apexsions_kingdom_formatted%` | String | `Zenithar`, `Solterra`, `Sylvamoor`, `Belum Memilih` | Nama tampilan resmi kerajaan pemain. |
| `%apexsions_kingdom_badge%` | - | MiniMessage | `<#f5c542>Zenithar</#f5c542>` | Badge kerajaan dengan warna tunggal khas masing-masing kerajaan. |
| `%apexsions_kingdom_short%` | - | MiniMessage | `<#f5c542>[ZEN]</#f5c542>` | Singkatan 3 huruf kerajaan berwarna (`[ZEN]`, `[SOL]`, `[SYL]`, atau kosong jika belum memilih). |
| `%apexsions_current_territory%` | - | ID / Key | `ZENITHAR` atau `WILDERNESS` | ID wilayah tempat pemain sedang berdiri saat ini. Menampilkan `WILDERNESS` di alam liar. |
| `%apexsions_current_territory_name%` | - | String | `Zenithar` atau `Wilderness` | Nama tampilan wilayah tempat pemain berdiri saat ini. |
| `%apexsions_in_own_territory%` | - | Boolean | `true` atau `false` | Memeriksa apakah pemain sedang berada di dalam wilayah kerajaannya sendiri. |

---

### 3. Pangkat & Animasi Rank (LuckPerms & Rank Animation)

| Placeholder | Alias Alternatif | Tipe Nilai | Contoh Output | Keterangan Lengkap |
| :--- | :--- | :--- | :--- | :--- |
| `%apexsions_rank%` | - | String | `ancestor`, `architect`, `overseer`, `duke`, `warden`, `wanderer` | Nama grup/pangkat LuckPerms murni pemain. |
| `%apexsions_rank_name%` | - | String | `Ancestor`, `Architect`, `Wanderer` | Display name pangkat pemain dari LuckPerms. |
| `%apexsions_rank_display%` | `%apexsions_rank_formatted%` | Legacy Color | `§c§lANCESTOR`, `§7Wanderer` | Tampilan pangkat pemain yang telah diserialisasi ke format warna Minecraft standar. |
| `%apexsions_rank_color%` | - | Hex Color | `#8B0000`, `#00FFFF`, `#808080` | Kode warna Hex resmi dari pangkat pemain. |
| `%apexsions_rank_animated%` | `%apexsions_animated_rank%`<br>`%apexsions_prefix%` | String / MiniMessage | *Animasi bergerak/gradien* | Prefix rank beranimasi dinamis sesuai konfigurasi modul animasi Apexsions. |
| `%apexsions_rank_badge%` | `%apexsions_badge%` | MiniMessage | `<#e53935>Ancestor</#e53935>` | Badge pangkat bersih sesuai palet resmi `IdentityFormatter` (tanpa emoji berlebih). |
| `%apexsions_rank_pill%` | - | MiniMessage | `[ANCESTOR]` | Pill MiniMessage rapi untuk penonton Bedrock / tanpa Resource Pack. |
| `%apexsions_rank_glyph%` | - | Glyph / MiniMessage | `<white>\uE101</white>` / pill | Glyph bitmap `9px` bila pemain memakai Java RP, atau pill fallback otomatis untuk Bedrock/non-pack. |
| `%apexsions_kingdom_glyph%` | - | Glyph | `<white>\uE120</white>` / kosong | Ikon bitmap kerajaan bila pemain memakai Java RP (kosong bila tanpa pack). |

#### Daftar Warna `%apexsions_rank_badge%` Berdasarkan Pangkat:
- **Ancestor**: `#e53935` · **Architect**: `#a855f7` · **Overseer**: `#f59e0b` · **Warden**: `#3b82f6` · **Herald**: `#f43f5e`
- **Sions**: `#22d3ee` · **Emperor**: `#ef4444` · **Sovereign**: `#f59e0b` · **Archon**: `#38bdf8` · **Ascendant**: `#34d399` · **Wanderer**: `#94a3b8`

---

### 4. Identitas Terpadu (`{Title} of {Kingdom}`) & Gelar Adat

| Placeholder | Alias Alternatif | Tipe Nilai | Contoh Output | Keterangan Lengkap |
| :--- | :--- | :--- | :--- | :--- |
| `%apexsions_title_of_kingdom%` | `%apexsions_identity%` | String (Plain) | `Warrior of Zenithar`, `Monarch of Solterra`, `Novice` | Identitas terpadu pemain (`{Title} of {Kingdom}`). Otomatis menampilkan `Monarch of <Kerajaan>` untuk raja dan mengikuti pilihan kerajaan bagi seluruh pemain maupun staf. |
| `%apexsions_title_of_kingdom_formatted%` | `%apexsions_identity_formatted%` | MiniMessage | `<#f5c542>Warrior of Zenithar</#f5c542>` | Identitas terpadu dengan satu palet warna kerajaan (Zenithar `#f5c542`, Solterra `#ef5350`, Sylvamoor `#2ecc71`, Unpledged `#94a3b8`). |
| `%apexsions_active_title%` | `%apexsions_custom_title%` | String | `Monarch of Zenithar` atau `Warrior` | Gelar aktif pemain. |
| `%apexsions_effective_title%` | - | String | `Sultan` atau `Warrior` | Menampilkan gelar `/titles` jika sedang dipakai, atau otomatis fallback ke gelar level pemain. |
| `%apexsions_title_display%` | `%apexsions_active_title_display%` | String | `Warrior` atau `&7-` | Sama seperti di atas, mengembalikan `-` jika belum punya gelar. |
| `%apexsions_title_suffix%` | `%apexsions_active_title_suffix%` | String | ` &8[&fWarrior&8]` atau *(kosong)* | Format akhiran gelar siap tempel. |

---

### 5. Integrasi Saldo Ekonomi Cepat (Cross-Hook ke ApexsionsEconomy)

| Placeholder | Alias Alternatif | Tipe Nilai | Contoh Output | Keterangan Lengkap |
| :--- | :--- | :--- | :--- | :--- |
| `%apexsions_balance_rupiah%` | `%apexsions_economy_balance_rupiah%` | Angka (Double) | `50000` | Saldo Rupiah mentah pemain. |
| `%apexsions_balance_rupiah_formatted%` | `%apexsions_economy_balance_rupiah_formatted%` | String Terformat | `Rp. 50,000` | Saldo Rupiah pemain dengan pemisah ribuan dan simbol `Rp.`. |
| `%apexsions_balance_diamond%` | `%apexsions_economy_balance_diamond%` | Angka (Double) | `125` | Saldo Diamond mentah pemain. |
| `%apexsions_balance_diamond_formatted%` | `%apexsions_economy_balance_diamond_formatted%` | String Terformat | `125 💎` | Saldo Diamond pemain dengan simbol permata `💎`. |

---

### 6. Pertarungan & Perang Kerajaan (Combat Tag & War)

| Placeholder | Tipe Nilai | Contoh Output | Keterangan Lengkap |
| :--- | :--- | :--- | :--- |
| `%apexsions_combat_tagged%` | Boolean | `true` atau `false` | Status apakah pemain sedang berada dalam status pertarungan (*in-combat*). |
| `%apexsions_combat_timer%` | Angka (Detik) | `15` | Sisa waktu (detik) status pertarungan sebelum pemain aman untuk logout/teleport. |
| `%apexsions_war_status%` | Teks Status | `WAR` atau `PEACE` | Status perang antar-kerajaan yang sedang berlangsung. |
| `%apexsions_war_timer%` | Angka (Detik) | `1800` | Sisa durasi perang kerajaan saat ini dalam detik. |

---

### 7. Statistik Pemain & Kerajaan Online

| Placeholder | Alias Alternatif | Tipe Nilai | Contoh Output | Keterangan Lengkap |
| :--- | :--- | :--- | :--- | :--- |
| `%apexsions_online%` | `%apexsions_online_players%`, `%apexsions_server_online%` | Angka | `36` | Jumlah pemain online aktif di server (secara otomatis mengecualikan staf dalam mode vanish). |
| `%apexsions_online_zenithar%` | - | Angka | `12` | Jumlah anggota Kerajaan Zenithar yang sedang online di server (mengecualikan vanish). |
| `%apexsions_online_solterra%` | - | Angka | `9` | Jumlah anggota Kerajaan Solterra yang sedang online di server (mengecualikan vanish). |
| `%apexsions_online_sylvamoor%` | - | Angka | `15` | Jumlah anggota Kerajaan Sylvamoor yang sedang online di server (mengecualikan vanish). |
| `%apexsions_online_kingdom_members%` | - | Angka | `12` | Jumlah anggota online dari kerajaan yang sama dengan pemain (mengecualikan vanish). |
| `%apexsions_staff_online%` | `%apexsions_staffonline%` | Angka | `4` | Jumlah staf yang sedang online (staf vanish otomatis disembunyikan dari non-staf). |
| `%apexsions_vanished%` | `%apexsions_is_vanished%` | Boolean | `true` / `false` | Mengetahui apakah pemain yang diperiksa sedang berada dalam mode vanish. |

---

### 8. Kosmetik Aktif

| Placeholder | Tipe Nilai | Contoh Output | Keterangan Lengkap |
| :--- | :--- | :--- | :--- |
| `%apexsions_cosmetic_aura%` | String | `Flame Spiral` atau `None` | Nama efek aura kosmetik yang sedang dipakai pemain. |
| `%apexsions_cosmetic_trail%` | String | `Golden Dust` atau `None` | Nama jejak partikel (*trail*) yang sedang dipakai pemain. |
| `%apexsions_cosmetic_kill%` | String | `Lightning Strike` atau `None` | Nama efek eliminasi (*kill effect*) yang sedang dipakai pemain. |

---

### 9. Custom HUD & Ikon Mata Uang (V5.5–V5.6 — Auto Fallback Bedrock)

| Placeholder | Tipe Nilai | Output Java RP V5.5–V5.6 | Fallback Bedrock / Tanpa RP | Keterangan Lengkap |
| :--- | :--- | :--- | :--- | :--- |
| `%apexsions_icon_rupiah%` | MiniMessage / Glyph | `<white>\uE420</white>` | `<green>Rp</green>` | Ikon koin emas Rupiah (9×9 px) untuk Scoreboard & pesan ekonomi (mengikuti toggle `/hud`). |
| `%apexsions_icon_diamond%` | MiniMessage / Glyph | `<white>\uE421</white>` | `<aqua>♦</aqua>` | Ikon permata biru Diamond (9×9 px) untuk Scoreboard & pesan ekonomi (mengikuti toggle `/hud`). |
| `%apexsions_icon_entropy%` | MiniMessage / Glyph | `<white>\uE422</white>` | `<light_purple>✦</light_purple>` | Ikon kristal ungu Entropy Fishing (9×9 px) untuk Scoreboard (mengikuti toggle `/hud`). |
| `%apexsions_hud_zone%` | Teks | `Lobby Apexsions`, `Zenithar`, `Alam Liar` | Sama | Nama zona/wilayah aktif yang sedang dipijak pemain di HUD atas. |
| `%apexsions_hud_compass%` | Arah | `N`, `NE`, `E`, `SE`, `S`, `SW`, `W`, `NW` | Sama | Arah mata angin kompas 16-sektor berdasarkan arah hadap pemain. |

---

### 10. Relational Placeholders — Per-Viewer Java RP vs Bedrock (TAB v6.1+)

Gunakan placeholder relasional agar pemain **Java (dengan RP)** melihat badge bitmap `9px` bahkan pada baris pemain Bedrock, sedangkan pemain **Bedrock** tetap melihat pill MiniMessage bersih:

| Relational Placeholder | Alias | Keterangan Lengkap |
| :--- | :--- | :--- |
| `%rel_apexsions_rank_glyph%` | `%rel_apexsions_rank_card%`<br>`%rel_apexsions_rank_badge%` | Merender badge pangkat *target* menyesuaikan status Resource Pack & platform *viewer*. |
| `%rel_apexsions_kingdom_glyph%` | - | Merender ikon bitmap kerajaan *target* jika *viewer* memuat Java RP (kosong untuk Bedrock/non-pack). |

---

## 💡 Contoh Konfigurasi TAB v6.1+

Simpan pada file konfigurasi plugin TAB (`plugins/TAB/config.yml`):

```yaml
tablist-name-formatting:
  default: "%apexsions_title_of_kingdom_formatted% &8· &f%player_name%"
header:
  - "<#f5c542><bold>APEXSIONS</bold></#f5c542>"
  - "&7The Peak Civilizations &8· &fPemain: &a%apexsions_online%"
footer:
  - "&fWilayah: &e%apexsions_current_territory_name% &8· &fStatus: &a%apexsions_war_status%"
  - "&7apexsions.com"
```
