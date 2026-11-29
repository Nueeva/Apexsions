# Analisis Kode Statis — ApexsionsBattlepass

**Tanggal:** 2026-10-02 · **Metode:** read-only (baca file + grep, tanpa compile)
**Skala:** 115 file Java, ~13.598 baris (`src/main`; tidak ada `src/test`)

## Ringkasan

Struktur plugin rapi (paket per fitur: `quest/`, `reward/`, `shop/`, `season/`, `database/`, `gui/`, `api/`), DB diakses async via `CompletableFuture`, dan hampir semua `getConfig()` memakai default. Namun ada **bug thread-safety nyata** (Bukkit API dipanggil dari thread async), **DB query yang memblokir main thread**, **duplikasi masif** (satu paket GUI di-copy-paste byte-identik ke 5+ plugin), **dependensi mati yang ikut di-shade**, dan **nol test** meski JUnit dideklarasikan.

---

## 1. God Classes / Oversized

> Format: file:baris — bukti — dampak — rekomendasi

- `gui/input/NativeDialogAdapter.java` — **968 baris**, satu class. Bukti: method terbesar hanya 51 baris, tapi class menampung deteksi 3 backend dialog (Paper/NightCore/Bungee), reflection builder, dan ~35 blok `catch (Throwable ignored) {}` inline. Dampak: mustahil di-review/di-test per bagian; perubahan 1 backend berisiko merusak 2 lainnya. Rekomendasi: pecah jadi `DialogSupportDetector`, `DialogBuilder` (createDialogType/createActionButton), `ReflectionInvoker` (satu helper `safeInvoke` menggantikan 35 catch inline), `TextValueExtractor`.
- `reward/gui/RewardsMenu.java:64-250` (187 baris, `initialize`) dan `:305-441` (137 baris, `createRewardButton`) — total file 515 baris. Dampak: logic render tercampur logic klaim. Rekomendasi: ekstrak `RewardButtonFactory` + builder terpisah untuk header/footer/pagination.
- `reward/RewardManager.java:32-159` (128 baris, `loadRewards`) — total file 443 baris. Rekomendasi: pisah `RewardConfigLoader` (parsing YAML) dari `RewardClaimService` (eksekusi klaim).
- `quest/manager/QuestManager.java` — 356 baris (load config + progress + listener-callback). Rekomendasi: pisah `QuestConfigLoader` vs `QuestProgressService`.
- `database/SQLiteRepository.java:80-161` (82 baris, `loadPlayerData`) — total 321 baris. Rekomendasi: ekstrak `PlayerDataRowMapper` (mapping ResultSet → PlayerData) agar load/save/loadAll berbagi satu mapper.
- `command/ABPCommand.java:26-211` (186 baris, satu method `onCommand`). Dampak: switch-case raksasa, tiap subcommand tidak bisa di-test terisolasi. Rekomendasi: pola `Map<String, SubCommand>` / satu class per subcommand.
- 15 method `initialize()` GUI admin >80 baris, terparah: `admin/gui/reward/AdminRewardLevelEditorMenu.java:42-241` (200), `admin/gui/reward/AdminRewardItemEditMenu.java:33-223` (191), `admin/gui/AdminPlayerDetailMenu.java:35-213` (179), `admin/gui/shop/AdminShopItemEditorMenu.java:66-238` (173), `admin/gui/AdminShopMenu.java:26-192` (167). Rekomendasi: helper `AdminGuiSections` (tombol back/close/pagination standar) + builder per seksi form.
- `ApexsionsBattlepass.java` — 282 baris, **18 field** (terbanyak di plugin; tidak ada class >20 field). Class ini adalah service-locator manual. Rekomendasi: tetap boleh, tapi pindahkan wiring ke `ServiceRegistry`/factory agar onEnable tidak tumbuh lagi.

## 2. Import Malas (FQCN inline, seharusnya di-import)

- `ApexsionsBattlepass.java:53,54,55,82,83,84,99,123,278,279,280` — `com.apexsions.battlepass.util.ChatInputManager`, `...leaderboard.BattlePassLeaderboardService`, `...shop.refresh.RarityChanceService`, `...api.ApexsionsBattlepassProvider/APIImpl` ditulis fully-qualified padahal satu codebase. Dampak: noise, inkonsisten dengan 23 import normal di file yang sama. Rekomendasi: import biasa.
- `player/PlayerData.java:102,105,115,125,130` — `com.apexsions.battlepass.pass.PassManager.normalizePassId` 5× inline. Rekomendasi: `import static ...PassManager.normalizePassId`.
- `reward/RewardManager.java:133,140,151,235,266,275,295` — pola yang sama (7×). Rekomendasi: static import yang sama.
- `reward/gui/RewardsMenu.java:359,444` — sama (2×). Rekomendasi: static import.
- `quest/manager/QuestManager.java:226,229` — `com.apexsions.core.api.ApexsionsCoreProvider` / `...level.xp.XpSource` inline. Rekomendasi: import biasa.
- `leaderboard/BattlePassLeaderboardService.java:120,121` — `com.apexsions.core.api.ApexsionsCoreProvider` inline 2×.
- `shop/ShopManager.java:207,212`, `shop/gui/DailyShopMenu.java:80`, `WeeklyShopMenu.java:80`, `MonthlyShopMenu.java:80`, `gui/main/BattlePassLeaderboardMenu.java:75,121`, `gui/main/MainMenu.java:41`, `reward/RewardManager.java:406,419,428` — `com.apexsions.economy.api.ApexsionsEconomyProvider` inline (±12×). Rekomendasi: import biasa; pertimbangkan wrapper `EconomyBridge` agar 12 call-site tidak bergantung langsung ke provider eksternal.
- `api/ApexsionsBattlepassAPIImpl.java:66,75` — `com.apexsions.battlepass.pass.PassTier` inline 2×. Rekomendasi: import.
- `command/ABPCommand.java:79,101` — `com.apexsions.battlepass.progression.BattlePassXpService` inline 2×. Rekomendasi: import.
- `util/ChatInputManager.java:69`, `admin/gui/AdminPlayerDetailMenu.java:111`, `admin/gui/AdminQuestMenu.java:108`, `admin/gui/AdminRewardMenu.java:66`, `admin/gui/AdminShopMenu.java:186` — FQCN inline 1× tiap file. Rekomendasi: import biasa.

## 3. Dead Code (terverifikasi via grep ke seluruh `~/workspace/apexsions/Minecraft/plugins/`)

- `expshop/provider/PlaceholderCurrencyProvider.java` — **mati total**: tidak ada `new PlaceholderCurrencyProvider` di repo manapun; `CurrencyProviderRegistry` hanya mendaftarkan `ApexsionsEconomyCurrencyProvider`. Dampak: class + interface method yang tidak pernah dieksekusi. Rekomendasi: hapus, atau daftarkan sebagai fallback bila memang diniatkan.
- Dependensi `HikariCP` (pom.xml) — **mati**: nol import `com.zaxxer` di seluruh `src/`; `SQLiteRepository` memakai `DriverManager.getConnection` mentah. Dampak: jar membengkak, tetap di-shade (lihat §9). Rekomendasi: hapus dari pom, atau pakai sungguhan (connection pool).
- Dependensi `postgresql` JDBC (pom.xml) — **mati**: `storage.type` dibaca di `ApexsionsBattlepass.java:66` tapi tidak pernah dicabangkan; hanya SQLite yang diimplementasikan. Dampak: driver ~1 MB ikut di-shade percuma. Rekomendasi: hapus sampai backend Postgres benar-benar ada.
- Selain itu tidak ditemukan method/field/class mati lain yang signifikan (BedrockFormAdapter, PlayerResolver, ItemSerializer, VaultHook, semua GUI admin — semuanya ter-referensi).

## 4. Duplikasi

- `shop/gui/DailyShopMenu.java` vs `WeeklyShopMenu.java` vs `MonthlyShopMenu.java` — masing-masing **171 baris, ~130 baris identik** (diff hanya nama class, judul GUI, dan tab mana yang bertanda `[✔]`). Bukti: `diff` daily vs weekly hanya beda blok tab-button. Dampak: bug fix di satu menu harus diulang 3×. Rekomendasi: satu class `PeriodShopMenu(ShopCategory category)` + enum untuk label/warna tab.
- **Satu paket `gui/input` di-copy-paste byte-identik ke ≥5 plugin**: `AnvilTextInputGUI` (46 baris), `BedrockFormAdapter` (115), `CustomInputTextGUI` (171; diff vs copy di ApexsionsEconomy/ApexsionsCore hanya 4 baris = nama package), `NativeDialogAdapter` (968). `gui/util/ItemBuilder.java` bahkan **diff 0 baris** vs copy di ApexsionsEconomy. Total ±1.300 baris duplikat per plugin. Dampak: perbaikan dialog/input harus di-patch manual di tiap plugin; copy sudah mulai divergen (lihat di bawah). Rekomendasi: pindahkan ke ApexsionsCore sebagai modul `core-gui-input` yang di-share.
- `NativeDialogAdapter` battlepass vs copy di ApexsionsCustomEnchants (438 baris diff) dan ApexsionsFishing (897 baris diff) — duplikat yang **sudah divergen**, bukti copy-paste evolution. Rekomendasi: samakan dengan versi shared (poin di atas).
- `reward/RewardManager.java:405-431` — pola try/deposit-rupiah/catch/fallback-Vault diulang 3× (case MONEY, CURRENCY-rupiah, CURRENCY-lain). Rekomendasi: helper `depositWithFallback(UUID, currencyId, amount)`.
- ~50 blok `catch (Throwable ignored) {}` satu-baris tersebar (mayoritas di NativeDialogAdapter) — Rekomendasi: satu helper `Reflection.tryInvoke(...)` / `Unchecked.silence(...)`.

## 5. Test Gaps

- **Tidak ada `src/test/` sama sekali** (0 file test) meski `junit-jupiter:5.10.2` scope `test` dideklarasikan di pom. Kelas yang paling butuh test + kasus yang disarankan:
  1. `progression/BattlePassXpService` — `checkLevelUp`: multi-level-up sekaligus, XP pas di batas, `requiredXp <= 0` (infinite loop, lihat §7); `addXp`: akumulasi + persist.
  2. `reward/RewardManager` — `claimReward`: klaim ganda idempoten, pass gating (citizen vs sio vs exsio), level belum tercapai ditolak.
  3. `quest/manager/QuestManager` — `loadQuests`: YAML invalid (entity/material tidak dikenal → fallback aman), `target-entity` null.
  4. `util/TimeUtil` — `parseDateTime`: string kosong/invalid → fallback now; `formatDuration`: 0/detik/menit/jam/hari.
  5. `player/PlayerData` — `addCurrency`/`removeCurrency` (tidak boleh negatif), `normalizePassId` via `PassManager` ("free"→"citizen", "premium"→"sio", null→"citizen").
  6. `shop/refresh/ShopRefreshService` — kalkulasi biaya refresh progresif, reset harian/mingguan/bulanan.
  7. `database/SQLiteRepository` — round-trip save→load memakai SQLite in-memory/file temp (tanpa server).

## 6. Error Handling Buruk

- `util/ItemSerializer.java:26,39` — `e.printStackTrace()` di `toBase64`/`fromBase64`, tanpa logger plugin. Dampak: stack trace ke console tanpa konteks; melanggar aturan repo (§16 AGENTS.md). Rekomendasi: `plugin.getLogger().log(Level.WARNING, "gagal serialize item ...", e)` (perlu akses plugin/logger).
- `catch (Exception ignored) {}` yang menelan kegagalan nyata:
  - `admin/gui/AdminPlayerMenu.java:44` — gagal load DB → GUI admin terbuka **kosong tanpa pesan**; admin mengira tidak ada data. Rekomendasi: tampilkan error ke player + log.
  - `quest/manager/QuestManager.java:280` — `monthlyConfig.save(monthlyFile)` gagal ditelan diam-diam → data quest bulanan bisa hilang tanpa jejak. Rekomendasi: log SEVERE.
  - `database/SQLiteRepository.java:119,258,301` — `SQLException ignored` di migrasi kolom (masih dapat dibenarkan karena `ADD COLUMN` gagal = kolom sudah ada, tapi sebaiknya komentar eksplisit).
  - `shop/ShopManager.java:99`, `pass/PassManager.java:56`, `player/PlayerManager.java:30`, `leaderboard/BattlePassLeaderboardService.java:123,138`, `gui/input/BedrockFormAdapter.java:101,104`, `gui/input/ItemBuilder.java:94`, `shop/gui/DailyShopMenu.java:81` (+ Weekly/Monthly:81) — `catch (Throwable ignored) {}` tanpa log. Rekomendasi: minimal `Level.FINE` untuk yang ekspektasian (fallback refleksi), `WARNING`+ untuk yang tidak.
- Tidak ditemukan `System.out.println`/`System.err` — bagus.

## 7. Bug Potensial Khas Bukkit/Paper

- `expshop/service/ExpShopService.java:85-87` — `player.sendMessage(...)` dipanggil **di dalam `thenAccept`** (thread ForkJoinPool, async) pada path saldo-tidak-cukup. Bukti: hanya path sukses (baris 92-96) yang dibungkus `runTask`. Dampak: Bukkit API tidak thread-safe → race/corrupt chat component, potensi exception async. Rekomendasi: bungkus semua `sendMessage` di callback dengan `Bukkit.getScheduler().runTask(plugin, ...)`.
- `expshop/service/ExpShopService.java:97` — pola sama pada path transaksi-gagal (`player.sendMessage` dari thread async).
- `leaderboard/BattlePassLeaderboardService.java:29` (`thenAccept`) → baris ±44 `Bukkit.getOfflinePlayers()` dan baris ±76 `Bukkit.getOfflinePlayer(uuid)` + `op.getName()`/`op.isOnline()` dieksekusi di **thread async**. Bukti: callback `supplyAsync` tanpa hop ke main thread; hanya penulisan cache yang di-`synchronized`. Dampak: `getOfflinePlayers()`/`getOfflinePlayer()` bukan thread-safe → ConcurrentModificationException / data korup saat refresh leaderboard. Rekomendasi: pindahkan seluruh blok Bukkit-API ke `runTask`, atau snapshot daftar UUID di main thread sebelum query async.
- `player/PlayerManager.java:30` — `repository.loadPlayerData(...).get(1, TimeUnit.SECONDS)` **memblokir main thread** hingga 1 detik saat cache miss; dipanggil dari path GUI/command sinkron. Dampak: server freeze sesaat tiap cache miss. Rekomendasi: jadikan async penuh (callback), atau preload saat join saja.
- `admin/gui/AdminPlayerMenu.java:42` — `.get()` **tanpa timeout di main thread** saat GUI dibuka (query `SELECT *` seluruh pemain). Dampak: GUI admin nge-freeze server; makin parah seiring data tumbuh. Rekomendasi: buka GUI dengan placeholder "memuat…", isi via callback async.
- `admin/gui/AdminPlayerDetailMenu.java:43` — `.get()` tanpa timeout di main thread pada klik. Rekomendasi: sama seperti di atas.
- `progression/BattlePassXpService.java:45` — `while (data.getXp() >= reqXp && ...)` **infinite loop jika `reqXp <= 0`** (admin set `battlepass.default-required-xp: 0` atau `required-xp: 0` per level di rewards.yml; `setXp(xp - 0)` tidak pernah berkurang). Dampak: hang permanen main thread → server mati. Rekomendasi: guard `if (reqXp <= 0) break;` + validasi config saat load.
- Scheduler di `onDisable`: **aman** — task async autosave (`ApexsionsBattlepass.java:108`) dan semua listener otomatis di-cancel/unregister oleh Bukkit saat plugin disable; tidak ada kebocoran. Tidak perlu tindakan.
- `player/listener/PlayerConnectionListener.java:20` — `getCurrentSeason().getId()` tanpa null-check; saat ini aman karena selalu di-set di konstruktor `SeasonManager`, tapi rapuh. Rekomendasi: null-check defensif.

## 8. Magic Values

- `"rupiah"` — **38 kemunculan di 18 file** (provider, shop, reward, leaderboard, GUI). Dampak: ganti id currency = edit 18 file; typo di satu file = bug senyap. Rekomendasi: konstanta `EconomyIds.RUPIAH` / ambil dari config.
- `"diamond"` — `expshop/provider/CurrencyProviderRegistry.java:13` (hardcode registrasi provider). Rekomendasi: daftarkan dari config `expshop.yml`.
- Permission `"apexsionsbattlepass.use"` / `"apexsionsbattlepass.admin"` — `ApexsionsBattlepass.java` (fallback command). Rekomendasi: konstanta `Permissions`.
- Judul GUI dengan color-code inline, mis. `"&8[ &a&lDAILY BATTLE SHOP &8]"` (DailyShopMenu:23; pola sama di semua menu). Rekomendasi: sudah ada `gui.yml` — pindahkan judul ke sana.
- Alias currency `"battle_coins"/"battlecoins"/"coins"` — `reward/RewardManager.java:415`. Rekomendasi: satu `Set<String>` konstanta.
- `"Coins"` di log `ApexsionsBattlepass.java:114` ("... Coins") — kosmetik; pakai `currency.name` dari config.
- `"Asia/Jakarta"`, `"SQLITE"`, `"battlepass.db"` — wajar sebagai default config, bukan masalah.

## 9. Build Files (`pom.xml`)

- **Dependensi tak terpakai ikut di-shade**: `HikariCP:6.2.1` (nol import di kode) dan `postgresql:42.7.5` (backend tidak ada). Bukti: grep `com.zaxxer|org.postgresql` di `src/` = 0 hit. Dampak: jar akhir membengkak (driver Postgres ±1 MB) tanpa guna. Rekomendasi: hapus keduanya; `sqlite-jdbc` dipakai via `DriverManager` jadi tetap perlu (atau sekalian pakai HikariCP sungguhan).
- **maven-shade tanpa `<relocations>`** — `com.zaxxer.*`, `org.xerial.*`, `org.postgresql.*` masuk jar tanpa relokasi; ApexsionsChat/Core/Economy/Media juga men-shade HikariCP/sqlite-jdbc. Dampak: konflik class antar-plugin di classpath server (versi berbeda saling menimpa). Rekomendasi: tambah relokasi, mis. `com.zaxxer` → `com.apexsions.battlepass.libs.hikari`.
- **System-scope ke jar sibling**: `com.apexsions.core:ApexsionsCore:1.0.0` dan `com.apex:ApexsionsEconomy:1.0.0` menunjuk `${project.basedir}/../ApexsionsCore/target/*.jar`. Dampak: build tidak reproducible (harus build manual sibling dulu, path relatif rapuh, gagal di CI). Rekomendasi: jadikan modul Maven reactor / install ke repo lokal / pakai versi rilis.
- **groupId inkonsisten**: plugin ini `com.apex`, dependensi core memakai `com.apexsions.core`, package kode `com.apexsions.*`. Rekomendasi: samakan ke `com.apexsions`.
- **JUnit 5.10.2** (test scope) vs ApexsionsCore/Chat memakai **5.12.0** — tidak ada parent pom / `dependencyManagement`, tiap plugin menentukan versi sendiri. Rekomendasi: parent pom repo dengan versi terpusat (sekalian untuk `paper-api`, yang penamaannya juga inkonsisten: literal `1.21.4-R0.1-SNAPSHOT` vs `${paper.api.version}` vs `${paper.version}` antar plugin).
- Repo `sonatype` (`oss.sonatype.org/.../snapshots`) sudah mati/deprecated — hapus.
- `junit-jupiter` test-scope dideklarasikan tapi **tidak ada satu pun test** — hapus atau (lebih baik) tulis test §5.

---

## Skor Kesehatan Kode: **6/10**

Arsitektur berlapis dan pemisahan paketnya bagus, tapi bug thread-safety (Bukkit API dari async), query DB yang memblokir main thread, duplikasi ribuan baris antar-plugin, dependensi mati yang ikut di-shade, dan nol test menahan skor ini — semuanya bisa diperbaiki tanpa mengubah desain.
