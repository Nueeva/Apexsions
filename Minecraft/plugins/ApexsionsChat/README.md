# ApexsionsChat — Paper 26.2 (Minecraft 26.2)

Plugin komunikasi, obrolan interaktif, pamer item, permainan obrolan, dan sistem moderasi keamanan (*AdvancedChat style*) untuk server **Apexsions**.

> **Game Server Domain:** `apexsions.com` (Java `25565` & Bedrock `19132`)
> **Web Platform Domain:** `https://web.apexsions.com`

---

## 🌟 Fitur Utama
- **Channel Terstruktur**: Obrolan Global (`/g`), Kerajaan (`/kc`), dan Staf (`/sc`).
- **Showcase Item Modern**: `/showitem` menampilkan kartu item hover & klik aman berbasis Adventure tanpa kebocoran tag.
- **Surat Offline (*Mail*)**: `/mail` untuk mengirim dan membaca pesan saat pemain sedang offline.
- **Chat Games & Pengumuman**: Game matematika dan unscramble otomatis dengan hadiah uang/item, serta broadcast informasi terjadwal (mendukung V5.6 zero-disk advancement toast via `announcements.yml` `delivery: toast`).
- **16 Pixel-Art Chat Emojis (`/emoji`)**: Palet emoji pixel-art (`apexsionschat.emoji`) untuk pemain Java RP V5.5+ dengan cadangan teks/Unicode bersih bagi Bedrock.
- **Sistem Keamanan & Moderasi Lapis Tiga**:
  - Deteksi Spam: Sliding window rate limit, near-duplicate checking (Levenshtein), dan auto temp-mute.
  - Filter Kata Kotor (*Profanity*) & Toksisitas multi-bahasa.
  - Filter Iklan (*Anti-Ad*): Deteksi IP, domain, dan link Discord non-whitelist.
  - Deteksi Exploit: Mencegah JNDI syntax dan token leaks.
  - Notifikasi Staf (*Staff Alerts*) dan Umpan Balik Suara saat pelanggaran terdeteksi.

---

## 🛠️ Kompilasi & Build
```powershell
# Utama (Cloud Build GitHub Actions, jalankan dari root):
python scripts/cloud_deploy.py trigger ApexsionsChat
# Fallback lokal offline:
powershell -ExecutionPolicy Bypass -File .\Minecraft\build.ps1 Chat -Offline
```
Output: GitHub Release `plugins-latest` / `Minecraft/build/libs/ApexsionsChat-1.0.0.jar`
