# ApexsionsEconomy — Paper 26.2 (Minecraft 26.2)

Plugin ekonomi multi-currency, transfer aman, pasar lelang (*Auction House*) dengan sistem penampungan (*Escrow*), dan sistem barter/trade terintegrasi kerajaan untuk server **Apexsions**.

> **Game Server Domain:** `apexsions.com` (Java SRV → `25089`) · `play.apexsions.com:25089` (Bedrock)
> **Web Platform Domain:** `https://web.apexsions.com`

---

## 🌟 Fitur Utama
- **Multi-Currency Terintegrasi**: Mengelola mata uang `Rupiah` (Rp) dan `Diamond` (💎) secara independen dengan formatting cerdas (`K`, `Jt`, `M`, `T`).
- **Transfer Saldo Cepat (`/pay`)**: GUI daftar kepala pemain online dan pencarian nama via chat.
- **Auction House (`/ah`)**: Jual-beli item aman antar-pemain dengan masa berlaku lelang dan sistem *Escrow Claim*.
- **Sistem Barter & Trade Kerajaan (`/trade`)**:
  - Menyaring pemain sesama kerajaan secara otomatis.
  - Tombol filter toggle untuk melihat seluruh pemain online (Global).
  - Pemungutan biaya transportasi lintas-kerajaan saat konfirmasi transaksi.

---

## 🛠️ Kompilasi & Build
```powershell
# Utama (Cloud Build GitHub Actions, jalankan dari root):
python scripts/cloud_deploy.py trigger ApexsionsEconomy
# Fallback lokal offline:
powershell -ExecutionPolicy Bypass -File .\Minecraft\build.ps1 Economy -Offline
```
Output: GitHub Release `plugins-latest` / `Minecraft/build/libs/ApexsionsEconomy-1.0.0.jar`
