# Analisis Kode Statis — ApexsionsEconomy

**Tanggal:** 2026-10-02 · **Metode:** read-only (baca file + grep, tanpa compile) · **Cakupan:** `Minecraft/plugins/ApexsionsEconomy/`
**Statistik:** 70 file Java, 8.452 baris total di `src/main`. **Tidak ada `src/test` sama sekali** (JUnit 5 dideklarasikan di pom tapi 0 test).

## Ringkasan

Plugin ini punya fondasi concurrency yang di atas rata-rata plugin Minecraft (`TransactionLockManager` dengan ordered dual-account locking, UPSERT atomik untuk kas kerajaan). Tapi ada **1 bug race condition kritis yang bisa menduplikasi uang** (double-claim deposito bank), blocking I/O database di main thread, Bukkit API dipanggil dari async thread, ~80% isi `config.yml` tidak pernah dibaca kode (dead config), dependensi mati (HikariCP, PostgreSQL) yang ikut ter-shade ke jar, dan framework GUI/input yang diduplikasi mentah di 6 plugin.

Format temuan: `file:baris — bukti — dampak — rekomendasi`.

---

## 1. God Classes / Oversized

**File >600 baris:** hanya 1.
- `gui/input/NativeDialogAdapter.java:1` — **968 baris**. Bukti: `wc -l` = 968; berisi 3 implementasi dialog via reflection (NightCore, Paper native, Bungee) + ~15 helper statis. Method-methodnya pendek, tapi file ini adalah "adapter 3 backend" yang dicopy-paste ke **6 plugin** (lihat kategori 4). Dampak: setiap perbaikan bug dialog harus diulang 6x. Rekomendasi: pecah per backend (`NightCoreDialogBackend`, `PaperDialogBackend`, `BungeeDialogBackend`) + 1 facade; lalu pindahkan ke modul/shared library (atau ApexsionsCore) agar 1 copy saja.

**Method >80 baris** (terdeteksi via scan brace-matching):
- `gui/AuctionBrowseMenu.java:54` — `initialize()`, **185 baris**. Bukti: membangun seluruh isi inventory (filter, sort, pagination, tombol) dalam 1 method. Rekomendasi: ekstrak `buildFilterRow()`, `buildListingItems()`, `buildPaginationRow()`.
- `trade/gui/TradeMenu.java:43` — `initialize()`, **169 baris**. Rekomendasi: sama — ekstrak builder per seksi (offer grid, tombol konfirmasi, info partner).
- `trade/gui/TradePlayerSelectMenu.java:31` — `initialize()`, **133 baris**. Rekomendasi: ekstrak `buildPlayerHead(Player)`.
- `command/EconomyCommand.java:27` — `onCommand()`, **120 baris**. Rekomendasi: command dispatcher → subcommand handler per aksi (`balance`, `leaderboard`, `bank`, ...).
- `gui/BankDepositMenu.java:33` — `initialize()`, **117 baris**; `gui/PayMenu.java:31` — 113; `gui/EconomyLeaderboardMenu.java:43` — 105; `database/EconomyRepository.java:27` — `init()`, **103 baris** (9x `CREATE TABLE` inline — wajar, tapi bisa dipindah ke file `schema.sql`).
- `gui/AuctionCreateMenu.java:32` — 92; `command/AuctionCommand.java:28` — `onCommand()`, 91; `gui/EconomyMainMenu.java:31` — 97; `gui/MyAuctionsMenu.java:30` — 94.
- `service/AuctionService.java:123` — `buyAuction()`, **84 baris**; `trade/TradeSession.java:152` — `completeTrade()`, **86 baris** (kritis karena berisi logika uang+item — sulit di-test).

**Class dengan >20 field:** tidak ada (terbanyak `AuctionBrowseMenu` ~6 field). Bukan masalah di plugin ini.

---

## 2. Import Malas (fully-qualified inline)

Pola `com.apexsions...` ditulis inline padahal bisa di-import — terkonsentrasi di 2 file:

- `ApexsionsEconomy.java:30-32,49-50,56,60,63,68,80,97,143,197-199` — **14 kejadian**. Bukti: `private com.apexsions.economy.integration.ApexsionsCoreHook coreHook;` dst., padahal class lain di file yang sama sudah di-import normal. Dampak: readability turun, inkonsisten. Rekomendasi: ganti semua dengan import biasa.
- `command/EconomyCommand.java:135,140` — `new com.apexsions.economy.gui.EconomyLeaderboardMenu(...)`, `new com.apexsions.economy.gui.BankDepositMenu(...)`. Rekomendasi: import.
- `gui/EconomyMainMenu.java:82` — `new com.apexsions.economy.trade.gui.TradePlayerSelectMenu(...)`. Rekomendasi: import.
- `service/EconomyLeaderboardService.java:117-118`, `service/PayService.java:47-48` — `com.apexsions.core.api.ApexsionsCoreProvider` inline (2 file × 2 baris). Rekomendasi: import (atau bungkus dalam `coreHook` agar tidak tersebar).
- `util/ChatInputManager.java:69` — `com.apexsions.economy.gui.input.EconomyInputManager.openInput(...)`. Rekomendasi: import.

Catatan: pola yang sama (`java.util.concurrent.CompletableFuture` inline di `api/` package) juga muncul di `ApexsionsEconomyAPI.java:37-39`, `ApexsionsEconomyAPIImpl.java:70-75`, `NoOpApexsionsEconomyAPI.java:66-72` — konsisten di package itu, prioritas rendah.

---

## 3. Dead Code (terverifikasi via grep ke seluruh `Minecraft/plugins/`)

- `trade/TradeSession.java:323,327` — `getOffer1()` / `getOffer2()`. Bukti: hanya muncul di file deklarasinya sendiri; tidak ada pemanggil di 9 plugin. Dampak: API publik menyesatkan. Rekomendasi: hapus (atau pakai di `completeTrade`/`cancelTrade` menggantikan akses field langsung).
- `service/CurrencyService.java:141` — `invalidateCache(UUID)`. Bukti: tidak ada pemanggil di seluruh repo. Dampak: cache saldo tidak pernah di-invalidate → data basi potensial jika dipakai nanti. Rekomendasi: hapus, atau panggil dari `EconomyPlayerListener.onPlayerQuit` (saat ini tidak ada handler quit).
- `database/EconomyRepository.java:50` — tabel `economy_transactions` dibuat di `init()` tapi **tidak pernah di-INSERT** dimanapun. Bukti: grep `economy_transactions` hanya 1 hit (DDL). Dampak: audit trail transaksi mati total — untuk plugin ekonomi ini masalah serius (tidak bisa rekonsiliasi/forensik duplikasi uang). Rekomendasi: tulis setiap mutasi saldo ke tabel ini, atau hapus tabelnya.
- `api/event/AuctionPurchaseEvent.java`, `api/event/PlayerBalanceChangeEvent.java` — **tidak pernah di-fire maupun di-listen** di seluruh repo (hanya file deklarasi). Dampak: API event palsu; integrasi antar-plugin yang mengandalkan event ini tidak akan bekerja. Rekomendasi: fire `PlayerBalanceChangeEvent` di `CurrencyService` setiap mutasi, `AuctionPurchaseEvent` di `buyAuction`; atau hapus.
- `service/AuctionService.java:24` — `playerAuctionsCache` hanya diisi (`:42`, `:114`) dan dibaca (`:304`), **tidak pernah dihapus** saat buy/cancel/expire → `MyAuctionsMenu` menampilkan listing basi (sold/cancelled tetap muncul). Bukti: grep `playerAuctionsCache` hanya 4 hit, tanpa `remove`. Dampak: bug fungsional ringan. Rekomendasi: hapus entri di `buyAuction`, `cancelAuction`, `claimExpiredAuction`, dan expiration task.

Bukan dead code (terverifikasi dipakai): `NoOpApexsionsEconomyAPI` (dipakai `ApexsionsEconomyProvider.java:23` sebagai fallback), `cleanupExpiredAuctions` (dipakai `AuctionCommand`), `AuctionSortMode`/`AuctionCategory` (dipakai `AuctionBrowseMenu`), `getKingdomTreasury`/`depositKingdomTreasury` (dipakai ApexsionsCore, ApexsionsShop).

---

## 4. Duplikasi

**Lintas plugin (kritis):** framework GUI di-copy mentah antar plugin dengan struktur package identik.
- `gui/input/NativeDialogAdapter.java` (968 baris) — ada di **6 plugin** (Economy, Battlepass, Chat, Core, CustomEnchants, Media; Fishing punya varian di `gui/dialog/`). Estimasi ~900 baris duplikat × 6.
- `gui/input/BedrockFormAdapter.java` (115), `AnvilTextInputGUI`, `CustomInputTextGUI` — pola copy yang sama di 6 plugin.
- `gui/core/` (`Gui` 145, `GuiButton` 26, `GuiHolder` 22, `GuiAction` 8, `GuiClickListener` 48), `gui/pagination/Pagination.java` (46), `gui/util/ItemBuilder.java` (83) — duplikat hampir identik antara Economy vs Battlepass (diff hanya 4–46 baris setelah normalisasi nama package; `Pagination`/`GuiButton`/`GuiHolder`/`GuiAction`/`GuiClickListener` praktis identik).
- Rekomendasi: ekstrak ke modul `apexsions-gui` / pindahkan ke ApexsionsCore sebagai API publik (sesuai AGENTS.md §06–§07: jangan akses implementasi internal plugin lain). Ini penghematan terbesar: ribuan baris duplikat hilang.

**Dalam plugin ini:**
- Blok "give item dengan overflow-drop" (6 baris: `addItem` → `dropItemNaturally` loop) identik di 5 tempat: `trade/TradeSession.java:±190` (completeTrade p1), `:±200` (completeTrade p2), `:±240` (cancelTrade p1), `:±255` (cancelTrade p2), `service/AuctionService.java:±185` (buyAuction), `:±245` (cancelAuction), `:±285` (claimExpiredAuction) — total 7 copy. Rekomendasi: `ItemGiveUtil.giveOrDrop(Player, ItemStack)`.
- `service/AuctionService.java:89-101` (`getPlayerListingLimit`) — rantai `if/else` permission rank duplikat polanya dengan `service/BankDepositService.java:71-80` (`getRankReturnMultiplier`). Rekomendasi: `RankPerkResolver` tunggal (rank → multiplier/limit).
- `command/*Command.java` — pola parse `Double.parseDouble` + pesan "Jumlah tidak valid" berulang di `AdminEconomyCommand:60,68,76`, `AuctionCommand:76`, `EconomyCommand:65`. Rekomendasi: `CommandParsers.parseAmount(sender, arg)`.

---

## 5. Test Gaps

`src/test/` **tidak ada** (0 file) padahal `pom.xml` mendeklarasikan JUnit 5 `test` scope. Prioritas test:

1. **`service/CurrencyService.java`** — jantung plugin; `transferAtomic`, `removeBalance` (cek-tolak), `addBalance`. Kasus: transfer konkuren 2 arah (deadlock-freedom), saldo tidak pernah negatif di bawah race 100 thread, `transferAtomic` dengan sender==receiver ditolak.
2. **`service/TransactionLockManager.java`** — `executeWithDualAccountLock` dengan urutan UUID terbalik dari 2 thread (deadlock-freedom), reentrancy.
3. **`service/BankDepositService.java`** — **double-claim race** (kategori 7): dua thread claim deposito yang sama → payout harus tepat 1x (test ini gagal dengan kode sekarang).
4. **`trade/TradeSession.java`** — `completeTrade` dengan saldo berubah di tengah (verifikasi ulang), cancel mengembalikan item utuh.
5. **`service/AuctionService.java`** — `buyAuction` dua pembeli berebut 1 listing (hanya 1 menang), pajak terhitung benar, listing kedaluwarsa tidak bisa dibeli.
6. **`database/EconomyRepository.java`** — butuh test integrasi SQLite (in-memory/SharedCache): round-trip balance, UPSERT treasury atomik.
7. **`util/NumberFormatUtil.java`, `util/ItemSerializer.java`** — murni, mudah di-test (serializer butuh mock Bukkit — pertimbangkan MockBukkit).

Tanpa test kategori 1–3, bug race condition (kategori 7) tidak akan tertangkap.

---

## 6. Error Handling Buruk

- `util/ItemSerializer.java:26,39` — `e.printStackTrace()` di `toBase64`/`fromBase64`. Bukti: 2 kejadian, tanpa logger. Dampak: stack trace ke console tanpa konteks; dan `fromBase64` kemungkinan return null → NPE di pemanggil. Rekomendasi: `plugin.getLogger().log(Level.WARNING, "gagal deserialisasi item", e)` + kembalikan `Optional`/null-object.
- `database/EconomyRepository.java:138` — `catch (SQLException ignored) {}` di `close()`. Dampak: kegagalan tutup koneksi tak terlihat. Rekomendasi: log `Level.FINE`/`WARNING`.
- `gui/input/BedrockFormAdapter.java:104` — `catch (NoSuchMethodException ignored2) {}` (reflection fallback — masih bisa diterima tapi sebaiknya log FINE).
- `gui/input/NativeDialogAdapter.java:42,53,375,457,471` — 5x `catch (Throwable ignored) {}` di blok deteksi reflection. Dampak: jika API dialog berubah, kegagalan diam-diam dan fallback misterius. Rekomendasi: log `Level.FINE` dengan nama class yang gagal.
- `trade/TradeSession.java:±228` — `catch (Throwable ignored) {}` di sekitar `playSound`. Dampak: minor. Rekomendasi: hapus try-catch atau log FINE.
- `service/BankDepositService.java:101` — `catch (Exception ignored) {}` di sekitar `playSound` (di thread async pula — lihat kategori 7).
- Tidak ditemukan `System.out.println`/`System.err` — bagus.

---

## 7. Bug Potensial Khas Bukkit/Paper + Race Condition Ekonomi

### 🔴 KRITIS — Double-claim deposito (duplikasi uang)
- `service/BankDepositService.java:87-108` + `database/EconomyRepository.java:435-447`. Bukti: `claimDeposit` cek `deposit.isClaimed()` pada **objek in-memory** (main thread), lalu `claimBankDeposit` menjalankan `UPDATE economy_bank_deposits SET claimed = 1 WHERE id = ?` **tanpa guard `AND claimed = 0`**. Dua klik/claim konkuren lolos cek in-memory → dua `UPDATE` sukses → `addBalance(expectedReturn)` dieksekusi 2x di dua `thenApply`. Dampak: **pemain bisa menggandakan payout deposito**. Rekomendasi: jadikan atomik — `UPDATE ... SET claimed=1 WHERE id=? AND claimed=0`, cek `executeUpdate() == 1`, dan hanya payout jika 1 baris terpengaruh; bungkus cek+payout dalam satu lock per deposit-id (`executeWithResourceLock`).

### 🟠 Bukkit API dari async thread
- `service/BankDepositService.java:97-103` — `.thenApply` dari `claimBankDeposit` (yang memakai `CompletableFuture.runAsync` = ForkJoinPool) memanggil `player.sendMessage(...)` dan `player.playSound(...)` **di thread pool**, bukan main thread. Bukti: `claimBankDeposit` → `CompletableFuture.runAsync(...)`; continuation tanpa executor = jalan di thread yang sama. Dampak: `playSound` tidak thread-safe → corrupt state / exception; `sendMessage` dari async berisiko. Rekomendasi: `.thenApplyAsync(..., r -> Bukkit.getScheduler().runTask(plugin, ...))` atau pindah notifikasi ke main thread via scheduler.
- `service/AuctionService.java:37-46` — `loadActiveAuctions().thenAccept` jalan di ForkJoinPool; isinya hanya mutasi `ConcurrentHashMap` (aman), tapi pola ini rapuh jika nanti ada sentuhan Bukkit API. Rekomendasi: gunakan `thenAcceptAsync` dengan executor milik plugin atau scheduler Bukkit.

### 🟠 Blocking DB di main thread
- `service/CurrencyService.java:46` — `getBalance()` memanggil `plugin.getRepository().loadBalance(...).join()` saat cache miss. Bukti: `.join()` di dalam `executeWithAccountLock`, dipanggil dari `listener/EconomyPlayerListener.java:22-23` (`onPlayerJoin`) dan semua GUI/command (main thread). Dampak: **setiap player join + setiap cache miss memblokir main thread** menunggu SQLite (melanggar AGENTS.md §09). Rekomendasi: preload async (`loadBalanceAsync`) saat join + `getBalance` hanya baca cache (kembalikan `OptionalDouble`/starting-balance bila miss).

### 🟡 Transfer tidak atomik di PayService
- `service/PayService.java:24,67-80` — method `synchronized` di instance service (lock global untuk semua transfer — bottleneck), lalu `cs.has()` → `cs.removeBalance()` → `cs.addBalance()` sebagai **tiga operasi lock terpisah**, bukan `transferAtomic`. Bukti: `transferAtomic` ada di `CurrencyService` tapi tidak dipakai di sini. Dampak: TOCTOU `has()`→`removeBalance` (untungnya `removeBalance` cek-ulang di dalam lock, jadi tidak bisa negatif — hanya pesan error basi), dan lock global `synchronized` + account-lock = risiko throughput + urutan lock rapuh bila dikombinasikan dengan `TradeSession`. Rekomendasi: pakai `transferAtomic` untuk pokok transfer, hitung pajak terpisah; hapus `synchronized` method-level.

### 🟡 Urutan lock di TradeSession
- `trade/TradeSession.java:152` — `completeTrade()` adalah `synchronized` (monitor session) lalu di dalamnya `executeWithDualAccountLock` + `transferAtomic` (yang re-lock, reentrant — aman). Saat ini tidak ada jalur balik (account-lock → session-monitor), jadi belum deadlock; tapi pola nested monitor+ReentrantLock ini rapuh. Rekomendasi: dokumentasikan hierarki lock (account-lock tidak boleh memegang session-monitor) atau hilangkan `synchronized` dan andalkan resource-lock per session.

### 🟢 Scheduler/listener di onDisable
- `service/AuctionService.java:48` (runTaskTimer), `trade/TradeManager.java:67`, `util/ChatInputManager.java:46` — tidak di-cancel eksplisit di `onDisable`, tapi Bukkit otomatis membatalkan task milik plugin saat disable. Bukan bug; opsional: cancel eksplisit untuk kejelasan.

### Null-safety / config
- `service/AuctionService.java:152` — `getDouble("auction.tax-percent", 5.0)` tanpa validasi negatif; config tidak punya key ini (lihat kategori 8).
- `ApexsionsEconomy.java:112-116` — `reload()` membuat `CurrencyRegistry` baru tapi service yang memegang referensi lama tidak di-refresh; juga `auctionService` tidak reload. Dampak: `/ecoadmin reload`-ish berperilaku setengah.

---

## 8. Magic Values (tidak di config)

Temuan terbesar: **hanya 3 key config yang pernah dibaca** (`database.file`, `auction.tax-percent`, `bank.deposit.max-amount`). Sisanya mati:

- `config.yml` seksi `currencies:` (starting-balance, symbol, color, decimals) — **tidak pernah dibaca**; nilai diduplikasi hardcode di `currency/RupiahCurrency.java:29` (`1000.0`) dan `DiamondCurrency`. Dampak: admin ubah config → tidak ada efek (config bohong).
- `trade:` (`enabled`, `request-timeout-seconds: 60`, `cross-kingdom-transport-fee: 5000.0`) — **tidak pernah dibaca**; fee lintas-kingdom tidak diimplementasikan sama sekali (grep `fee` di trade/service = 0 hit).
- `auction:` (`enabled`, `max-listings-per-player: 10`, `listing-duration-hours: 24`, `listing-fee-percentage: 2.0`) — **tidak pernah dibaca**. Sebagai gantinya limit hardcode di `service/AuctionService.java:89-101` (3/20/14/10/7/4 +3 ZENITHAR) — config `max-listings-per-player: 10` diabaikan. `listing-fee-percentage` tidak dipakai dimanapun (tidak ada listing fee!).
- `database:` (`type: SQLITE`, seluruh `postgresql:`) — tidak dibaca; `EconomyRepository` selalu SQLite via `DriverManager` (lihat kategori 9).
- `service/PayService.java:47-62` — pajak transfer hardcode: default `5.0`, ZENITHAR 6.0, SOLTERRA 8.0, SYLVAMOOR 6.0; nama kingdom hardcode sebagai string.
- `service/AuctionService.java:159` — diskon pajak ZENITHAR `0.70` hardcode; `"ZENITHAR"` hardcode di `:100`, `:161`.
- `service/BankDepositService.java:71-80` — multiplier rank hardcode 3.0/2.0/1.5/1.2 + bonus ZENITHAR `1.25`.
- `trade/gui/TradeMenu.java:238` — `"Slot tawaran trade Anda sudah penuh (maksimal 12 item)!"` — 12 juga hardcode di `TradeOffer.MAX_ITEMS` (cek konsistensinya).
- `service/AuctionService.java:60` — `600L, 600L` (30 detik) dan `trade/TradeManager.java:82` — `100L, 100L` (5 detik): interval scheduler sebaiknya di config.

---

## 9. Build Files (`pom.xml`)

- **Dependensi mati ikut ter-shade**: `HikariCP 6.2.1` dan `postgresql 42.7.5` dideklarasikan **tanpa scope** (compile) tapi **tidak pernah dipakai** — `EconomyRepository` memakai satu `Connection` SQLite via `DriverManager` + `synchronized (dbLock)` (grep `Hikari` = 0 hit). Dampak: jar membengkak (Hikari + Postgres driver ikut di-shade karena shade plugin tanpa konfigurasi), surface CVE sia-sia. Rekomendasi: hapus keduanya; atau jika pool memang diinginkan, pakai HikariCP dan hapus `dbLock`. (`sqlite-jdbc` memang dipakai — pertahankan, tapi beri relocation di shade config.)
- **`system` scope untuk ApexsionsCore** (`pom.xml:115-121`): `systemPath=${project.basedir}/../ApexsionsCore/target/ApexsionsCore-1.0.0.jar`. Dampak: build tidak portabel (gagal di CI/mesin lain tanpa jar itu; Maven deprecated system scope). Rekomendasi: jadikan modul Maven multi-module / install ke repo lokal / `provided` + softdepend.
- **JUnit tanpa test**: `junit-jupiter 5.10.2` scope `test` tapi `src/test/` tidak ada → surefire selalu "no tests". Rekomendasi: tulis test (kategori 5) atau hapus dep.
- `plugin.yml`: `softdepend` mencantumkan `nightcore, NightCore, ExcellentCrates` tetapi **tidak** mencantumkan `Vault`, `PlaceholderAPI`, `ApexsionsCore` yang justru dicek di `onEnable` — risiko load-order (untungnya dicek via `isPluginEnabled`, tapi deklarasi tetap benar). Juga ada typo permission `apexpassionseconomy.*` ("passion") sebagai alias backward-compat — pastikan memang disengaja.
- `api-version: '1.20'` di plugin.yml vs `paper-api 1.21.4` di pom — minor, selaraskan.
- `groupId` `com.apex` vs package `com.apexsions` — inkonsistensi kecil.
- Shade plugin tanpa `<relocations>`: jika nanti shaded lib bentrok dengan plugin lain (mis. dua versi sqlite), tidak ada proteksi. Rekomendasi: tambahkan relocation `org.sqlite` → `com.apexsions.economy.libs.sqlite` (dan untuk Hikari jika dipertahankan).

---

## Skor Kesehatan Kode: **5/10**

Arsitektur concurrency-nya serius dan di atas rata-rata plugin Minecraft (ordered dual-account locking, UPSERT treasury atomik), tetapi **nol test + satu race condition duplikasi uang + config yang sebagian besar bohong + dependensi mati + duplikasi ribuan baris antar-plugin** membuatnya belum layak disebut sehat.
