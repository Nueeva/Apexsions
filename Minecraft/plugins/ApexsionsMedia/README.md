# ApexsionsMedia — Paper 26.2 (Minecraft 26.2)

Plugin render banner, logo, dan visual media interaktif multi-tile in-game berkinerja tinggi dengan line-of-sight raytrace hover glow, actionbar tooltips, replikasi template fleksibel, dan aksi tautan web terkonfirmasi untuk server **Apexsions**.

> **Game Server Domain:** `apexsions.com` (Java SRV → `25089`) · `play.apexsions.com:25089` (Bedrock)
> **Web Platform Domain:** `https://web.apexsions.com`

---

## 🌟 Fitur Utama

- **Render Gambar Asinkron Multi-Tile**: Mendukung format PNG, JPG, JPEG dari file lokal (`plugins/ApexsionsMedia/images/`) atau tautan URL langsung.
- **Deteksi Dimensi Otomatis**: Menyesuaikan resolusi gambar asli ke ukuran ubin secara proporsional jika parameter lebar/tinggi tidak ditentukan.
- **Raytrace Line-of-Sight Hover Glowing**: Menampilkan partikel bercahaya di sekeliling border banner dan tooltip Actionbar saat crosshair pemain mengarah ke banner dalam radius 7 blok.
- **Interaksi Tautan URL Interaktif**:
  - `CHAT_PROMPT`: Pilihan tombol MiniMessage `[🌐 BUKA URL]` dan `[📋 SALIN LINK]`.
  - `GUI_CONFIRM`: Menu dialog 27-slot dengan tombol konfirmasi ramah sentuh.
- **Manajemen Fleksibel dari Game**:
  - `/media place <id>`: Memasang/memindahkan banner ke dinding bidikan via Raytracing.
  - `/media copy <idAsal> <idBaru>`: Menduplikasi konfigurasi banner ke template baru.
  - `/media gui` / `/media admin`: Menu interaktif 54-slot untuk mengelola seluruh banner aktif.
- **100% Vanilla & Bedrock Compatible**: Tanpa mod klien, kompatibel penuh dengan Geyser & Floodgate.

---

## 🛠️ Kompilasi & Build

```powershell
# Utama (Cloud Build GitHub Actions, jalankan dari root):
python scripts/cloud_deploy.py trigger ApexsionsMedia
# Fallback lokal offline:
powershell -ExecutionPolicy Bypass -File .\Minecraft\build.ps1 Media -Offline
```

Output: GitHub Release `plugins-latest` / `Minecraft/build/libs/ApexsionsMedia-1.0.0.jar`.
