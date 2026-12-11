# Apexsions Admin Dashboard — Official Admin & Operations Guide

> **Platform:** Apexsions Minecraft Server (Paper 26.2 / Java 21 LTS)
> **Web Platform:** Azuriom (PHP 8.2 / Laravel 12)
> **Brand:** `Apexsions`
> **Tagline:** *The Peak Civilizations*

---

## 1. Project Overview

Apexsions Admin Dashboard adalah sistem kontrol dan pemantauan terpadu untuk ekosistem server Minecraft **Apexsions**. Sistem ini dibangun dengan pendekatan *security-first*, mengintegrasikan data game server secara nyata melalui antrean sinkronisasi dua arah (**WebBridge**) dan suite custom plugin tanpa overengineering.

Dashboard ini ditujukan khusus untuk operasional staf dan administrator:
- Memantau kesehatan server secara nyata (TPS, RAM, disk, latensi antrean bridge).
- Memantau dan mengelola pemain menggunakan identitas authoritatif UUID.
- Melacak transaksi ekonomi multi-currency (Rupiah & Diamonds) secara auditabel.
- Mengelola laporan dan sanksi pemain dengan integrasi log in-game.
- Memantau kesehatan modul plugin custom serta mengesahkan instruksi aman (*Safe Actions*).
- Menginvestigasi anomali dan insiden dengan korelasi event otomatis.
- Mendistribusikan notifikasi insiden kritis dengan proteksi anti-spam dan Approval Gate.

---

## 2. Admin Dashboard Features

### A. Core Operations
1. **Executive Dashboard (`/admin/dashboard`):**
   - Ringkasan pemain online, TPS saat ini, antrean bridge, dan insiden terbuka.
   - Shortcut investigasi dan status operasional real-time.

2. **Player Management 360 (`/admin/players`):**
   - Pencarian pemain berdasarkan UUID, username, atau kingdom.
   - Halaman detail komprehensif: level, kingdom, saldo ganda, status verifikasi, riwayat sanksi, riwayat transaksi, dan aksi administratif yang aman.

3. **Moderation Center (`/admin/moderation` & `/admin/reports`):**
   - Manajemen laporan pemain dengan bukti terlampir.
   - Manajemen hukuman aktif (Ban, Mute, Warn, Kick) dengan rekam jejak staf penindak.

4. **Economy Operations & Market Control (`/admin/economy` & `/admin/market`):**
   - Ledger transaksi transparan dengan filter sender, receiver, tipe, dan mata uang.
   - Pemantau lelang (Auction House) dan saldo perbendaharaan Kingdom.
   - Penyesuaian saldo terotorisasi via template command bridge.

5. **Server Operations (`/admin/server`):**
   - Telemetri real-time: TPS, penggunaan RAM, CPU, dan status pemeliharaan (Maintenance Mode).
   - Tindakan pemeliharaan aman dengan konfirmasi admin dan perekaman audit.

6. **Custom Plugin Registry & Control (`/admin/custom-plugins`):**
   - Pendaftaran dan status kesehatan 9 suite plugin Apexsions.
   - Matriks kapabilitas dan eksekusi aksi aman (*Safe Actions*) berbasis whitelist.

7. **Intelligence & Incident Center (`/admin/incidents` & `/admin/intelligence`):**
   - Deteksi anomali berbasis aturan (Rule-based detection) tanpa AI palsu.
   - Korelasi event dan timeline investigasi staf.

8. **Notification & Automation Hub (`/admin/notifications` & `/admin/automation`):**
   - Penanganan notifikasi insiden dengan deduplikasi dan cooldown anti-spam.
   - Approval Gate untuk instruksi otomatis berisiko (misal: reload modul degradasi).

9. **Unified Audit Log (`/admin/audit-logs`):**
   - Rekam jejak seluruh mutasi dan aksi staf, tidak dapat diubah (immutable trail).

10. **Territory Claims & Bounties (`/admin/claims` & `/admin/bounties`):**
    - Administrasi klaim tanah kerajaan (`/claim`), unclaim darurat, setoran upkeep, dan pemungutan pajak wilayah.
    - Pengawasan kontrak buronan aktif (`/bounty`) dengan kemampuan pembatalan admin.

11. **Kingdom Wars & BattlePass (`/admin/kingdoms` & `/admin/battlepass`):**
    - Manajemen deklarasi perang kerajaan, penobatan Raja Kerajaan (Monarch), dan perbendaharaan.
    - Pengelolaan season BattlePass, penyerahan pass, dan penyesuaian level/progress.

12. **Crates & Broadcast Hub (`/admin/crates` & `/admin/broadcast`):**
    - Manajemen kunci peti hadiah (Key Dispenser) dan reload konfigurasi crates.
    - Siaran darurat server real-time (Actionbar, Title, BossBar) dan toggle mode Lockdown.

13. **User Management Center (`/admin/users`):**
    - **Executive KPI Summary Cards**: Agregasi metrik real-time mencakup total akun terdaftar, akun terverifikasi, akun tertunda (unverified), pengguna dengan 2FA aktif, akun dalam penangguhan/ban, dan jumlah akun administrator.
    - **Live Search & Granular Filter**: Pencarian cepat berbasis username dan email, penyaringan berdasarkan status akun (`all`, `verified`, `unverified`, `2fa`, `banned`, `admin`), web role, dan pengurutan multi-kolom (`newest`, `oldest`, `name`, `last_login`).
    - **Integrasi Identitas Minecraft**: Eager loading relasi `minecraftAccount` (`minecraft_accounts` table) langsung pada daftar pengguna, menampilkan IGN in-game, rank in-game, dan copyable UUID.
    - **5-Section User Dossier (`/admin/users/{id}/edit`)**:
      1. *Identity*: Avatar, User ID, Username, Email, Tanggal Registrasi, dan UUID in-game.
      2. *Account Status & Roles*: Pengaturan Web Role, status verifikasi email, dan status sanksi (Ban/Suspension).
      3. *Security & Credentials*: Trigger reset kata sandi, status autentikasi dua faktor (2FA), dan riwayat aktivitas terakhir.
      4. *Minecraft Server Integration*: Panel data pemain terkait (IGN, in-game rank, Level & XP, serta tautan cepat ke `/admin/players/{uuid}`).
      5. *Administrative Audit History*: Catatan riwayat aksi staf dan riwayat sanksi akun.
    - **Administrator Self-Protection**: Kebijakan proteksi mutlak yang mencegah administrator menghapus akunnya sendiri atau mendemosi/menghapus akun administrator terakhir yang tersisa (mengembalikan respon 403 Forbidden aman).

14. **Webstore Product & Banner Manager (`/admin/webstore`):**
    - **Pusat Manajemen Produk Terpadu**: Mengelola seluruh paket di semua kategori (Rank Kasta Donatur, Battlepass Musiman, Pundi Koin & Booster) dalam satu antarmuka terpusat.
    - **Manajemen Visual & Banner (16:9)**: Unggah file banner kustom langsung ke storage publik dengan live preview, atau pilih langsung dari galeri preset grafis resmi server (`package-sions.jpg`, `package-emperor.jpg`, `package-exsio-pass.jpg`, dll.).
    - **Tag Tampilan & Promo Kustom**: Atur pita badge khusus (e.g. "HOT DEAL", "BEST VALUE", "POPULER") dan toggle sorotan beranda ("Featured on Store Home").
    - **Pricing & WhatsApp Routing**: Konfigurasi harga satuan, diskon promo, penentuan Founder penerima chat order WhatsApp (Rifqi, Friell, Favian), dan kustomisasi template pesan WhatsApp.
    - **In-Game Command Triggers**: Edit daftar baris perintah konsol in-game Minecraft yang otomatis dieksekusi saat paket dikirimkan ke pemain.
    - **Ketersediaan & Limit Akun**: Toggle status aktif (`is_enabled`) dan batas kuota pembelian per akun.

---

## 3. Custom Plugin Integration

Setiap plugin custom Apexsions terhubung melalui antrean WebBridge:

| Plugin Name | Purpose | Data Available | Safe Actions Available |
| :--- | :--- | :--- | :--- |
| **ApexsionsCore** | Core kingdom, level, rank, RTP, combat tag | Level, XP, Kingdom, Rank, Region | `core.reload`, `core.rtp_reset`, `core.sync_ranks` |
| **ApexsionsChat** | Chat channels, profile hub, moderation desk | Chat channels, player reports, mutes | `chat.clear`, `chat.reload` |
| **ApexsionsEconomy** | Multi-currency (Rupiah/Diamonds), Auction | Balances, ledger transactions, auctions | `eco.reload`, `eco.purge_expired_auctions` |
| **ApexsionsBattlepass** | Quests, passes, rotating shops | Pass tier, active pass, quest stats | `bp.reload`, `bp.season_sync` |
| **ApexsionsShop** | Dynamic markets, sell GUI, kingdom shop | Market prices, taxes, categories | `shop.reload`, `shop.rebalance_markets` |
| **ApexsionsMedia** | Interactive banner, raytrace glow, logo | Media displays, interactive banners | `media.reload` |
| **ApexsionsCustomEnchants** | Dual-currency enchanter, armor sets, scrolls | Custom enchants, armor stat sets | `enchants.reload` |
| **ApexsionsCrates** | Key shop, opening animation, milestone rewards | Crate keys, pity progression | `crates.reload` |
| **ApexsionsFishing** | AFK & active reel engine, vault, fish markets | Fishing catches, vault storage, bait | `fishing.reload` |

---

## 4. Granular Permissions Overview

Sistem hak akses membatasi operasional berdasarkan peran administratif:

| Permission Node | Keterangan |
| :--- | :--- |
| `apexsions.admin` | Hak akses master penuh ke seluruh sistem Apexsions |
| `apexsions.players.view` | Melihat daftar dan profil 360 pemain |
| `apexsions.players.manage` | Melakukan tindakan administratif pada pemain |
| `apexsions.moderation.view` | Melihat laporan dan hukuman |
| `apexsions.moderation.manage` | Menindak laporan dan menerbitkan hukuman |
| `apexsions.economy.view` | Memeriksa transaksi dan data lelang |
| `apexsions.economy.manage` | Melakukan intervensi ekonomi aman |
| `apexsions.server.view` | Memantau telemetri server |
| `apexsions.server.manage` | Mengaktifkan mode pemeliharaan dan aksi server |
| `apexsions.plugins.view` | Memeriksa matriks plugin dan kapabilitas |
| `apexsions.plugins.manage` | Menjalankan aksi plugin terdaftar |
| `apexsions.incidents.view` | Membaca berkas insiden dan korelasi event |
| `apexsions.incidents.manage` | Mengubah status insiden dan mencatat investigasi |
| `apexsions.notifications.view` | Melihat pusat notifikasi |
| `apexsions.notifications.manage` | Melakukan acknowledgement notifikasi |
| `apexsions.automation.view` | Melihat riwayat eksekusi otomasi |
| `apexsions.automation.manage` | Memberikan persetujuan (*approval*) atau penolakan |
| `apexsions.audit.view` | Memeriksa rekam jejak Unified Audit Log |
| `admin.users.read` | Melihat daftar pengguna dan inspeksi User Dossier 5-section |
| `admin.users.update` | Memperbarui peran (role), status verifikasi, dan kata sandi |
| `admin.users.ban` | Menangguhkan (suspend/ban) atau mencabut sanksi pengguna |
| `admin.users.delete` | Menghapus akun pengguna (dilindungi proteksi self-deletion) |

---

## 5. Authentication & Security Architecture

Sistem autentikasi dan keamanan pengguna dibangun di atas prinsip ketat:

### A. Password Visibility UX (Eye Toggle)
- Form **Login**, **Register**, **Password Reset**, dan **Confirm Password** dilengkapi tombol toggle visibilitas kata sandi interaktif (`bi-eye` / `bi-eye-slash`).
- Beroperasi murni pada *client-side DOM* (`type="password"` $\leftrightarrow$ `type="text"`) tanpa merekam, menyimpan plaintext, atau mengirimkan string sandi ke endpoint tambahan.
- Ramah aksesibilitas (lengkap dengan atribut dinamis `aria-label` untuk screen reader) serta sepenuhnya kompatibel dengan pengelola kata sandi peramban (Bitwarden, 1Password, Chrome Autofill).
- Dilengkapi proteksi *Double-Submit Locking* yang menonaktifkan tombol submit dan menampilkan spinner indikator pemrosesan saat formulir dikirim.

### B. Registration & Email Verification Lifecycle
1. **Pendaftaran**: Validasi username unik, email unik, dan panjang sandi minimal 8 karakter.
2. **Status Akun Awal**: Akun dibuat dengan status `email_verified_at = null` (Pending/Unverified).
3. **Penerbitan Tautan Terverifikasi**: Tautan verifikasi bertanda tangan kriptografis (*Signed URL*) dibuat dengan masa kedaluwarsa 60 menit.
4. **Enforcement Middleware**: Middleware `EnsureEmailIsVerified` membatasi akun belum terverifikasi dari rute penting webstore dan portal profil.
5. **Aktivasi Akun**: Akses tautan menandai `email_verified_at = now()`, mengaktifkan akun secara penuh.

### C. Pemisahan Tegas Web Role vs In-Game Minecraft Rank
- **Azuriom Web Role** (`Admin`, `Moderator`, `User`) mengatur hak akses dashboard web dan manajemen portal.
- **Minecraft In-Game Rank** (`Ancestor` [100], `Architect` [95], `Overseer` [95], `Warden` [90], `Herald` [80], `Sions` [70], `Emperor` [60], `Sovereign` [50], `Archon` [40], `Ascendant` [30], `Wanderer` [10]) mengatur hak akses in-game LuckPerms dan peradaban.
- Keduanya dipisahkan secara authoritatif untuk mencegah eskalasi hak istimewa (*Privilege Escalation*).

---

## 6. Deployment Requirements

- **Domain Web Platform:** `https://web.apexsions.com` (Nevacloud Jakarta 02 Public VPS `160.19.166.100` via Cloudflare Proxy)
- **Domain Server Game:** Java `apexsions.com` (SRV → `25089`) / Bedrock `play.apexsions.com:25089` · Panel Raznar `https://console-ptero.raznar.id` (`3de1ccf2`) · BlueMap `https://maps.apexsions.com/` (node `:10039`) · Discord `https://discord.gg/4HzntXKYXg`
- **PHP Version:** PHP 8.2 atau 8.3 LTS (dengan ekstensi `pdo_sqlite`, `pdo_mysql`, `curl`, `mbstring`, `xml`, `bcmath`).
- **Web Server:** Nginx dengan PHP-FPM (`php8.2-fpm`).
- **Framework:** Azuriom v1.1+ (Laravel 12).
- **Minecraft Server:** Paper API 26.2 / Java 21 LTS (runtime live Raznar: Paper 26.3) dengan plugin `ApexsionsCore` & `WebBridge`.

### Directory Permissions:
```bash
chown -R www-data:www-data /var/www/azuriom/plugins/apexsions-bridge
chown -R www-data:www-data /var/www/azuriom/themes/apexsions
chown -R www-data:www-data /var/www/azuriom/storage /var/www/azuriom/bootstrap/cache
chmod -R 775 /var/www/azuriom/storage /var/www/azuriom/bootstrap/cache
```

---

## 7. Queue Requirements

Notifikasi Discord Webhook dan tugas background diproses secara asinkron untuk menjaga latensi dashboard tetap di bawah 100ms.

Jalankan worker antrean melalui systemd (`/etc/systemd/system/azuriom-worker.service`):
```ini
[Unit]
Description=Azuriom Queue Worker
After=network.target

[Service]
User=www-data
Group=www-data
Restart=always
ExecStart=/usr/bin/php /var/www/azuriom/artisan queue:work --sleep=3 --tries=3 --max-time=3600

[Install]
WantedBy=multi-user.target
```

---

## 8. Scheduler Requirements

Pastikan cronjob Laravel aktif pada server VPS produksi:
```bash
# Tambahkan ke crontab www-data (crontab -u www-data -e)
* * * * * cd /var/www/azuriom && php artisan schedule:run >> /dev/null 2>&1
```

Jadwal pembersihan otomatis yang dikelola:
- `apexsions:clean-events`: Membersihkan event normal lebih dari 30 hari (Daily).
- `apexsions:clean-notifications`: Membersihkan notifikasi terselesaikan lebih dari 60 hari (Weekly).
- `apexsions:process-notifications`: Memproses retry notifikasi gagal setiap 5 menit.

---

## 9. Troubleshooting

| Gejala | Kemungkinan Penyebab | Tindakan Penyelesaian |
| :--- | :--- | :--- |
| **HTTP 500 / Permission Denied di `/admin/users` atau rute lain** | Perintah CLI (seeder/artisan) dijalankan sebagai `root`, menciptakan folder cache `storage/framework/cache/data/` milik `root:root` (0755) sehingga tidak bisa ditulis oleh PHP-FPM (`www-data`). | Jalankan `chown -R www-data:www-data /var/www/azuriom/storage /var/www/azuriom/bootstrap/cache` dan `chmod -R 775 /var/www/azuriom/storage /var/www/azuriom/bootstrap/cache`. |
| **Aksi Bridge Berstatus PENDING lama** | Minecraft Server offline atau task WebBridge in-game belum fetch antrean | Periksa koneksi Minecraft Server dan pastikan `ApexsionsCore` aktif dan token sinkronisasi cocok di `config.yml`. |
| **Notifikasi Discord Tidak Terkirim** | URL webhook belum dikonfigurasi atau diblokir SSRF filter | Periksa URL webhook di pengaturan; pastikan hanya menggunakan domain resmi `discord.com` atau `discordapp.com`. |
| **Error 403 Saat Eksekusi Aksi** | Staf tidak memiliki permission granular yang dibutuhkan | Berikan role atau permission spesifik pada akun pengguna via panel Admin Roles. |
| **Tampilan CSS/JS Belum Terbarui** | Browser atau Laravel view cache masih menyimpan versi lama | Jalankan `php artisan view:clear` dan `php artisan cache:clear` di root web server. |

---

## 10. Backup Recommendations

Lakukan pencadangan rutin harian:
1. **Database:**
   ```bash
   # Jika menggunakan SQLite:
   sqlite3 /var/www/azuriom/database/database.sqlite ".backup '/var/backups/azuriom/db_$(date +%F).sqlite'"
   # Jika menggunakan MySQL/MariaDB:
   mysqldump -u root azuriom > /var/backups/azuriom/db_$(date +%F).sql
   ```
2. **File Konfigurasi & Storage:**
   ```bash
   tar -czf /var/backups/azuriom/storage_$(date +%F).tar.gz /var/www/azuriom/storage /var/www/azuriom/.env
   ```

---

## 11. Rank & Webstore Management Center (`/admin/ranks`)

Pusat kendali kasta (Rank), penetapan harga dinamis, hierarki benefit server, serta audit transaksi terpadu:
1. **Rank Configurations & Pricing (`/admin/ranks` & `/admin/ranks/{rank_key}/edit`):**
   - Mengatur nama display, badge, gambar crest, status keaktifan, dan bobot (`weight`) hierarki.
   - Mengatur harga Trial 30 Hari, Trial 120 Hari, Permanent, dan Override Harga Upgrade.
   - Mengatur batas benefit in-game: Max Homes (2–10), Max Auction Listings (3–20), Max Custom Enchants (4–15), RTP Cooldown (50s–150s), Shop Sell Bonus (+3% s.d. +17%), EXP Gain Bonus (+5% s.d. +20%), dan Pengali Bunga Deposito Bank (1.0x s.d. 3.0x).
2. **Permanent Rank Upgrade Engine:**
   - Memungkinkan pemain pemegang rank Permanent untuk meningkatkan status kastanya ke tingkat yang lebih tinggi dengan membayar selisih harga secara otomatis ($Target - Current$) atau tarif khusus admin.
   - Perlindungan anti-abuse: Rank Trial dilarang melakukan upgrade, mencegah downgrade, dan menolak klaim uang ganda.
3. **Trial Retention on Expiry:**
   - Pemain dengan rank permanent yang mencoba trial tier di atasnya akan secara otomatis dikembalikan ke rank permanent sebelumnya saat durasi trial berakhir, bukan di-reset ke Wanderer.
4. **Webstore Settings & Dynamic WhatsApp Ordering (`/admin/ranks/settings`):**
   - Konfigurasi nomor WhatsApp Admin (otomatis fallback ke nomor Founder).
   - Kustomisasi pesan template WhatsApp untuk pembelian normal, upgrade rank, dan pembelian BattlePass dengan diskon akun (Emperor 10%, Sions 15%).
5. **Purchase & Upgrade Audit History (`/admin/ranks/purchases`):**
   - Rekam jejak seluruh transaksi pembelian rank dan upgrade, mencakup UUID pemain, status upgrade, rank asal, harga normal, diskon, jumlah yang dibayar, metode pembayaran, serta status pengiriman in-game.
6. **Webstore Storefront Architecture & Multi-Axis Interactive Filter Engine:**
   - **Dual-Axis Interactive Filtering (Kasta & Durasi):**
     - **Baris 1 — Kategori Kasta (`data-rank-filter`):** `[Semua Kasta]`, `[Ascendant]` (Hijau Emerald), `[Archon]` (Cyan), `[Sovereign]` (Biru Royal), `[Emperor]` (Merah Crimson), dan `[✦ SIONS ✦]` (Emas-Ungu Pinnacle). Dilengkapi tombol pintas loncat ke Matriks Benefit (`#matrix`).
      - **Baris 2 — Durasi Aktif (`data-duration-filter`):** `[Semua Durasi]`, `[Permanen]`, `[Trial 120 Hari]`, dan `[Trial 30 Hari]`.
     - **Real-Time Dynamic Matching:** Logika filter di sisi klien mengevaluasi kedua sumbu secara bersamaan ($Kasta \land Durasi$), memperbarui status `.active` seketika, dan memperbarui counter paket aktif (`Menampilkan X paket`).
   - **Subcategory Filters for Other Categories:**
      - **Pundi Koin & Booster:** Filter instan `[Semua Paket]`, `[💎 Diamond]`, dan `[Booster Server ⚡]`.
     - **Battlepass Musiman:** Filter instan `[Semua Pass]`, `[Sio Pass 🏆]`, dan `[Exsio Pass 👑]`.
   - **Top Store Navigation Bar (`.apx-store-nav-bar`):**
     - Menyediakan tombol *Beranda Toko* (`shop.home`) beserta seluruh kategori aktif lengkap dengan ikon Bootstrap dan badge jumlah paket (`packages_count`), mempertahankan status aktif (`.active`) secara dinamis.
   - **Interactive Empty-State & Instant Reset (`#apxFilterEmptyState`):**
     - Jika kombinasi kasta dan durasi tidak memiliki paket yang sesuai, antarmuka otomatis menampilkan card informatif dengan tombol **"Reset Semua Filter"** yang mengembalikan status filter ke default (`all`) dalam satu klik.
   - **Robust Script Stack Lifecycle Architecture:**
     - Mengintegrasikan `@push('scripts')` dengan fallback `@stack('footer-scripts')` pada layout master (`layouts/app.blade.php`), memastikan seluruh event listener (filter, expand perks, modal axios `[data-package-url]`) terpasang secara handal baik pada `DOMContentLoaded` maupun saat DOM telah selesai dimuat (*immediate execution*).
    - **Zero-Collision Flexbox Header (`.apx-package-top-bar`):** Lambang crest kasta dan teks tier ditempatkan pada sisi kiri dan label badge durasi ringkas (`PERMANEN`, `TRIAL 120H`, `TRIAL 30H`, `UPGRADE`, `DIMILIKI`) di sisi kanan dalam baris terpisah dengan `justify-content-between`, menjamin tidak ada tumpang tindih elemen visual pada seluruh resolusi desktop maupun layar seluler.
   - **2x2 Core Spec Micro-Grid (`.apx-spec-grid`):** Menyajikan batas operasional utama (/sethome, slot /ah lelang, custom enchants, dan cooldown /rtp) dalam micro-pills 2x2 yang padat dan terstruktur rapi.
   - **Clean Action Footer:** Mereduksi redundansi tombol kontak founder di dalam setiap card menjadi 1 CTA utama (`Pesan via WhatsApp` / `Upgrade via WA` / `Sudah Dimiliki`) dengan efek glow emas dan 1 tombol rincian modal (`Rincian & Benefit Lengkap`), menghilangkan tumpukan tombol bertumpuk yang sebelumnya memicu tabrakan visual vertikal.

---

## 12. WebBridge Delivery Engine & Integrasi Audit Fungsional

Arsitektur sinkronisasi dan antrean eksekusi perintah WebBridge (`apexsions-bridge` $\leftrightarrow$ `ApexsionsCore`):

### A. Multi-Command Execution Engine
- **Pemisah Perintah Bersih (`\n`)**: Perintah compound (seperti penetapan parent LuckPerms dan permission flags) dikirimkan dari `RankService.php` dengan pemisah baris baru (`\n`).
- **Regex Splitter In-Game (`[;\n]+`)**: `WebBridgeService.java` di server Minecraft memecah perintah majemuk menggunakan regex `[;\n]+` dan mengeksekusi setiap instruksi secara sekuensial pada Bukkit main-thread.
- **Pencegahan Error Titik Koma**: Menghilangkan kegagalan konsol Minecraft akibat karakter titik koma (`;`) yang sebelumnya memicu penolakan argumen dari LuckPerms dan menyebabkan status antrean tertahan `FAILED`/`PENDING`.

### B. Native Tellraw & Alert Pemain (`DISPATCH_ALERT`)
- **Deserializer Kyori Adventure**: Mengintersepsi perintah `tellraw <player> <json>` dan `minecraft:tellraw <player> <json>` via Kyori Adventure `GsonComponentSerializer`.
- **Feedback Pemain Online**: Komponen pesan dikirim langsung ke chat pemain aktif disertai sound chime (`Sound.BLOCK_NOTE_BLOCK_CHIME`).
- **Graceful Offline Acknowledgment**: Jika pemain target offline saat pengiriman, sistem mencatat log diagnostik tanpa menggagalkan pengiriman (`status: DELIVERED`), mencegah kebuntuan antrean eksekusi.

### C. Sistem Vote & Civic Rewards
- **Alur Pengiriman 3 Komponen**:
  1. `crates key give <player> vote 3` (3x Vote Crate Keys)
  2. `ecoadmin give <player> 1000 rupiah` (Saldo Tunai Rp 1.000)
  3. `minecraft:tellraw <player> <json>` (Pesan apresiasi resmi)
- **Proteksi Idempotensi**: Menggunakan hash SHA-256 (`VOTE_{site}_{player}_{Y-m-d_H}`) dalam transaksi database atomik untuk mencegah eksploitasi reward ganda.
- **Konsol Administrasi (`/admin/votes`)**: Audit riwayat vote, status klaim reward, tombol uji coba ulang (`retry`), dan sakelar aktif/nonaktif situs vote.

### D. Diskon BattlePass & Hirarki Kasta
- **Diskon Terverifikasi**: Diskon 10% untuk pemegang Emperor Permanent dan 15% untuk Sions Permanent dihitung server-side sebelum membentuk link WhatsApp.
- **Hirarki Exsio Pass**: Akun dengan Exsio Pass secara otomatis memiliki akses dan hak klaim reward untuk seluruh tingkatan Sio Pass dan Citizen Pass (`PlayerData.java`).
- **Isolasi Reward Uang Permanen**: Reward uang tunai permanen (misal Sions Rp 300.000, Emperor Rp 180.000) bersifat terisolasi dan non-kumulatif, dilindungi oleh unique constraint tabel `apexsions_rank_rewards_claimed`.

---

## 13. Operasional Autentikasi & SOP Pemulihan Akun Terkunci (/cracked)

Panduan operasional bagi jajaran staf (Warden, Overseer, Architect, Ancestor) untuk menangani sistem autentikasi dual-platform dan tiket pemulihan akun:

### A. Alur Kerja Sistem Autentikasi
1. **Pemain Java Premium Original:**
   - Mengetik `/premium` 2× untuk verifikasi. Dikeluarkan dari server 1× (*by-design*).
   - Setelah masuk kembali, pemain tidak perlu memasukkan kata sandi AuthMe selamanya.
2. **Pemain Bedrock Edition:**
   - Mengetik `/register <pass> <pass>` **persis 1× saat join pertama kali**.
   - Seterusnya login otomatis via enkripsi sesi Xbox Live Floodgate.
3. **Pemain Java Launcher Crack:**
   - Tetap menggunakan kata sandi AuthMe (`/login <password>`) seperti biasa.
   - Terlindungi dari penguncian akun oleh pengaturan `autoRegister: false`.

### B. SOP Penanganan Tiket: Pemain Crack Terkunci Akibat Salah Ketik `/premium`
* **Gejala / Laporan Pemain:**
  Pemain crack melaporkan gagal masuk ke server dengan pesan kick:
  `[Apexsions] Sesi tidak valid (gagal verifikasi Mojang). Jika kamu memakai launcher crack, akunmu terkunci. Hubungi staf Discord untuk pemulihan.`
* **Penyebab:**
  Pemain launcher crack mengabaikan peringatan dan mengetik `/premium` sebanyak dua kali. FastLogin kemudian mencoba memvalidasi sesi enkripsi ke Mojang dan menolak koneksi karena akun bukan Minecraft berbayar resmi.
* **Langkah Pemulihan Staf (Turnaround Time: < 30 Detik):**
  1. Verifikasi bahwa pelapor adalah pemilik sah akun (cek riwayat pendaftaran tiket/Discord).
  2. Buka konsol server atau jalankan perintah langsung di in-game chat (Staf Warden/Overseer):
     ```text
     /cracked <player>
     ```
  3. FastLogin akan mencabut flag premium di `FastLogin.db` dan merespons:
     `[Apexsions] Status premium dicabut. Silakan login kembali dengan kata sandi AuthMe.`
  4. Beritahukan pemain untuk mencoba login kembali. Seluruh saldo, inventori, dan level karakter tetap 100% aman di offline UUID.

### C. Matriks Izin Staf untuk FastLogin
- `fastlogin.bukkit.command.cracked`: Diberikan otomatis ke grup `warden`, `overseer`, `architect`, dan `ancestor` untuk memulihkan akun anggota komunitas.
- Pemain Bedrock dicegah menjalankan perintah `/premium` melalui negasi izin LuckPerms `context[origin=bedrock]`.
