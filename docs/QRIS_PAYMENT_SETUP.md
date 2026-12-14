# Panduan Aktivasi QRIS Otomatis — Webstore Apexsions

> **Status Saat Ini:** **Siap pakai (Nonaktif / Deferred).** Checkout live tetap berjalan lewat **WhatsApp Order Routing** sampai akun merchant QRIS terdaftar.

Dokumen ini merangkum konfigurasi siap-pakai di `Website/config/services.php` agar kamu bisa mengaktifkan pembayaran **QRIS Otomatis (Dana, OVO, GoPay, ShopeePay, Mobile Banking)** dalam 10 menit begitu akun merchant sudah jadi.

---

## 1. Pilihan Provider QRIS di Indonesia

| Provider | Biaya QRIS | Syarat Daftar | Cocok Untuk |
| :--- | :--- | :--- | :--- |
| **Tripay** | ~0.7% + Rp 750 | KTP + rekening bank pribadi | Server Minecraft / top-up game (paling simpel, approval cepat) |
| **Pakasir** | ~0.7% (tanpa minimal ribet) | KTP + rekening / e-wallet | Server pemula & transaksi nominal kecil (Rp 5.000–Rp 50.000) |
| **Midtrans** | 0.7% (QRIS) | KTP + NPWP (atau badan usaha) | Skala besar, banyak metode (QRIS + VA + E-Wallet) |

---

## 2. Variabel `.env` di VPS (`/var/www/azuriom/.env`)

Konfigurasi sudah disiapkan di `Website/config/services.php` di bawah blok `services.qris`. Saat akun merchant sudah aktif, tambahkan baris berikut di `.env` VPS (jangan pernah commit key ke GitHub):

### Opsi A — Tripay (Rekomendasi Utama)
```env
QRIS_ENABLED=true
QRIS_PROVIDER=tripay
QRIS_SANDBOX=false
TRIPAY_MERCHANT_CODE=T12345
TRIPAY_API_KEY=your_tripay_api_key
TRIPAY_PRIVATE_KEY=your_tripay_private_key
```

### Opsi B — Midtrans
```env
QRIS_ENABLED=true
QRIS_PROVIDER=midtrans
QRIS_SANDBOX=false
MIDTRANS_MERCHANT_ID=G123456789
MIDTRANS_CLIENT_KEY=Mid-client-xxxxx
MIDTRANS_SERVER_KEY=Mid-server-xxxxx
```

### Opsi C — Pakasir
```env
QRIS_ENABLED=true
QRIS_PROVIDER=pakasir
QRIS_SANDBOX=false
PAKASIR_PROJECT_SLUG=apexsions
PAKASIR_API_KEY=your_pakasir_api_key
```

---

## 3. Perintah Delivery Otomatis Paket Webstore

Semua paket di Webstore Apexsions sudah memakai perintah in-game siap-eksekusi oleh Azuriom AzLink / WebBridge begitu pembayaran QRIS terkonfirmasi `PAID`:

| Kategori | Contoh Paket | Perintah In-Game Otomatis |
| :--- | :--- | :--- |
| **Rank Donatur** | Sovereign Permanen | `lp user {player} parent add sovereign` + bonus saldo |
| **Fishing Surge** | Global Fishing Surge (15 Menit) | `fish surge start 15 {player}` |
| **Crate Keys** | 3x Rare Crate Key | `crates key give {player} rare 3` |
| **Crate Keys** | 3x Epic Crate Key | `crates key give {player} epic 3` |
| **Crate Keys** | 1x Legendary Crate Key | `crates key give {player} legendary 1` |
| **Crate Keys** | 1x Mythic Crate Key | `crates key give {player} mythic 1` |
| **Pelampung 3D** | Black Hole Singularity | `fish bobber give {player} black_hole` |
| **Pelampung 3D** | Crown of Apexsions | `fish bobber give {player} royal_crown` |
| **Pelampung 3D** | Sakura Water Lantern | `fish bobber give {player} sakura_lantern` |
| **Pelampung 3D** | Golden Duck | `fish bobber give {player} golden_duck` |

---

## 4. Langkah Aktivasi Nanti (Setelah Akun Merchant Jadi)

1. Pasang plugin gateway Azuriom sesuai provider (atau aktifkan endpoint callback di `Website/plugins/apexsions-bridge`).
2. Isi kredensial `.env` di `/var/www/azuriom/.env` dengan `QRIS_SANDBOX=true` dulu untuk uji coba nominal Rp 1.000.
3. Pasang URL Callback di dashboard Tripay / Midtrans: `https://web.apexsions.com/shop/payments/notification/<gateway>`.
4. Verifikasi webhook sukses mengeksekusi perintah delivery di Raznar tanpa duplikasi (idempoten).
5. Ubah `QRIS_SANDBOX=false` lalu jalankan `php artisan config:clear && php artisan view:clear` di VPS.
