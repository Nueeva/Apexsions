# 💬 PlaceholderAPI — ApexsionsChat

> **Plugin:** `ApexsionsChat`  
> **Author:** Antigravity / Apexsions  
> **Identifier PAPI:** `%apexsionschat_<placeholder>%`  

Plugin **ApexsionsChat** mengatur sistem perpesanan berformat MiniMessage, manajemen saluran obrolan (*Chat Channels: Global, Kingdom, Staff*), profil sosial peradaban, sistem persuratan (*Mailbox*), serta meja laporan moderasi (*Staff Reports Desk*). Seluruh placeholder bersifat **non-blocking** (data DB di-cache secara async 15 detik, tanpa `.join()` di main thread).

---

## 📊 Daftar Placeholder Lengkap

| Placeholder | Tipe Nilai | Contoh Output | Keterangan Lengkap |
| :--- | :--- | :--- | :--- |
| `%apexsionschat_channel%` | String | `Global`, `Kingdom`, `Staff` | Nama saluran obrolan yang sedang aktif digunakan oleh pemain. Default: `Global`. |
| `%apexsionschat_unread_mail%` | Angka (Integer) | `3` atau `0` | Jumlah surat (*mail*) belum dibaca di `/mail` (cached async 15 detik). |
| `%apexsionschat_open_reports%` | Angka (Integer) | `2` atau `0` | Jumlah laporan pelanggaran (`/reports`) berstatus terbuka (cached async 15 detik). |

---

## 💡 Contoh Penggunaan di Server

### 1. Format TAB Khusus Staf:
```yaml
staff-header:
  - "&c&lSTAFF DESK &8| &fChannel: &e%apexsionschat_channel%"
  - "&fLaporan Terbuka: &e%apexsionschat_open_reports% Menunggu Penanganan &8(Ketik &c/report list&8)"
```

### 2. Notifikasi Actionbar / Title Saat Join:
Jika pemain memiliki surat belum terbaca, Anda dapat menampilkan pemberitahuan dinamis (misal menggunakan ConditionalEvents atau DeluxeMenus):
```yaml
# Menampilkan pemberitahuan surat baru
message: "&eKamu memiliki &6%apexsionschat_unread_mail% &esurat baru yang belum dibaca! Ketik &f/mail read &euntuk membuka."
```

### 3. Format Prefix Chat (Chat Layout):
```text
[&e%apexsionschat_channel%&r] %apexsions_rank_badge% %player_name%: %message%
```
