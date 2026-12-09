# ApexsionsShop 🛒

Plugin Pasar & Toko Dinamis Terintegrasi Kerajaan untuk Apexsions Plugin Suite.

> **Game Server Domain:** `apexsions.com` (Java SRV → `25089`) · `play.apexsions.com:25089` (Bedrock)
> **Web Platform Domain:** `https://web.apexsions.com`

## 🌟 Fitur Utama
- **6 Kategori Lengkap:** `Blocks`, `Makanan`, `Pertanian`, `Ore`, `Mob Drops`, dan `Dyes`.
- **Anti-Inflation Balance:** Rasio harga jual **20% dari harga beli** dengan kurva kenaikan harga yang landai (gap harga mineral langka tetap terjangkau di kisaran ratusan Rupiah).
- **Pasar Dinamis Cuaca:** Pengali harga komoditas berdasarkan cuaca (Cerah, Hujan, Badai Petir).
- **Pasar Regional Kerajaan & Bioma:** Spesialisasi harga masing-masing kerajaan (`Solterra`, `Zenithar`, `Sylvamoor`).
- **Pajak Kerajaan:** Otomatis mengambil tarif pajak wilayah dari `ApexsionsCore` (Zenithar 18%, Solterra 20%, Sylvamoor 15%; fallback default 10% per transaksi).
- **GUI Interaktif & Auto-Fill:** Mendukung beli/jual satuan, stack, custom jumlah, drag-and-drop `/sell`, dan auto-fill slot kosong.

## ⌨️ Perintah
- `/shop` - Membuka menu utama pasar
- `/shop <kategori>` - Membuka kategori tertentu
- `/sell` atau `/sellgui` - Membuka GUI jual cepat (drag & drop)
- `/sellhand` - Menjual item di tangan utama
- `/sellall` - Menjual seluruh item valid di inventori
- `/shop reload` - Memuat ulang seluruh konfigurasi
