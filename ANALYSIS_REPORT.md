# Laporan Analisis Kode Statis — Apexsions Minecraft Plugin Suite

**Tanggal:** 2026-10-02
**Metode:** read-only (baca file + grep, tanpa compile — tidak ada JDK di mesin analisis)
**Cakupan:** `~/workspace/apexsions/Minecraft/plugins/` — 9 plugin Paper (Java 21), ±882 file Java
**Detail per plugin:** `analysis/Apexsions{Core,Chat,Economy,Battlepass,Shop,Media,CustomEnchants,Crates,Fishing}.md`

---

## 1. Ringkasan Eksekutif

| Plugin | File Java | Baris (src/main) | Test | Skor | Alasan satu kalimat |
|---|---|---|---|---|---|
| ApexsionsCore | 250 | ~47.000 | 7 | **5/10** | "God plugin": 35 fitur dalam satu modul, permission 3 prefix, skema DB ganda, dan satu bug threading nyata di siklus pajak. |
| ApexsionsChat | 79 | ~9.000 | 5 | **6/10** | Struktur dan disiplin config/SQL bagus, tapi Bukkit API dipanggil dari thread pool DB di 4 lokasi dan satu class 968 baris di-copy identik ke 7 plugin. |
| ApexsionsEconomy | 70 | ~8.500 | 0 | **5/10** | Fondasi concurrency di atas rata-rata, tapi ada race condition duplikasi uang, nol test, dan ~80% config tidak pernah dibaca. |
| ApexsionsBattlepass | 115 | ~13.600 | 0 | **6/10** | Arsitektur berlapis rapi, tapi ada bug thread-safety, DB query memblokir main thread, potensi infinite loop, dan nol test. |
| ApexsionsShop | 48 | ~4.800 | 4 | **6/10** | Modular dan lifecycle scheduler rapi, tapi ada API key live ter-commit, item bisa lenyap di jalur jual, dan pesan `messages.yml` tidak pernah terbaca. |
| ApexsionsMedia | 34 | ~5.400 | 0 | **5/10** | Modul banner disiplin soal threading, tapi ada bug kritis klaim reward tanpa persist, Bukkit API dari async thread, dan nol test. |
| ApexsionsCustomEnchants | 53 | ~15.900 | 0 | **5/10** | Config-default dan null-check rapi, tapi duplikasi lintas plugin paling parah, ~55 catch kosong, nol test, satu bug async nyata. |
| ApexsionsCrates | 197 | ~21.000 | 0 | **5/10** | Arsitektur NightCore rapi, tapi 3 async task menyentuh Bukkit API secara tidak aman dan nol test untuk 21 ribu baris. |
| ApexsionsFishing | 36 | ~7.000 | 0 | **6/10** | Struktur paket rapi dan threading relatif aman, tapi nol test, duplikasi logika AFK/manual, dan util di-fork ke 8 plugin. |

**Pola masalah terbesar (lintas plugin):**

1. **Duplikasi masif lintas plugin** — `NativeDialogAdapter` (968 baris) byte-identik di 7 plugin (~6.800 baris duplikat); `PlayerResolver` di 8 plugin (~1.460 baris, versi sudah divergen); `AnvilTextInputGUI`, `BedrockFormAdapter`, `CustomInputTextGUI` di 5–6 plugin. Bug yang diperbaiki di satu copy tetap hidup di copy lain.
2. **Bukkit API dari async thread** — ditemukan di 8 dari 9 plugin (callback `CompletableFuture.thenAccept`, `runTaskTimerAsynchronously`, `AsyncChatEvent`). Ini bug runtime nyata: race condition, `ConcurrentModificationException`, potensi crash.
3. **Nol test di 6 dari 9 plugin** — total 16 file test untuk ~882 file sumber (~2%). Modul yang menangani uang (Economy, Shop) praktis tanpa test.
4. **Build tidak reproducible** — `system` scope dengan path relatif ke `../X/target/*.jar` di hampir semua pom; shade tanpa relokasi (konflik classpath antar-plugin); versi JUnit/paper-api tidak konsisten; file `.jar` hasil build ter-commit ke repo.

---
## 2. Temuan Critical (harus diperbaiki sebelum production)

### C-1. Race condition double-claim deposito → duplikasi uang (ApexsionsEconomy)
- **Lokasi:** `Minecraft/plugins/ApexsionsEconomy/service/BankDepositService.java:87-108` + `database/EconomyRepository.java:435-447`
- **Bukti:** `claimDeposit` mengecek `deposit.isClaimed()` pada objek in-memory, lalu `claimBankDeposit` menjalankan `UPDATE economy_bank_deposits SET claimed = 1 WHERE id = ?` **tanpa guard `AND claimed = 0`**. Dua claim konkuren lolos cek in-memory → dua `UPDATE` sukses → `addBalance(expectedReturn)` dieksekusi 2×.
- **Dampak:** pemain bisa menggandakan payout deposito bank — exploit ekonomi langsung.
- **Rekomendasi:** jadikan atomik: `UPDATE ... SET claimed=1 WHERE id=? AND claimed=0`, cek `executeUpdate() == 1`, payout hanya jika 1 baris terpengaruh; bungkus dalam lock per deposit-id. Tulis test race (lihat §6, T-1).

### C-2. API key live ter-commit di repo (ApexsionsShop)
- **Lokasi:** `Minecraft/plugins/ApexsionsShop/resources/config.yml:29` dan default di `sync/WebMarketSyncService.java:38` — nilai `apexsions_bridge_key_live_2026`
- **Bukti:** grep menemukan key live sebagai default kode dan di file config yang ter-version-control.
- **Dampak:** kredensial produksi bocor ke siapa pun yang punya akses repo; key harus dianggap kompromi.
- **Rekomendasi:** rotasi key segera di sisi server; hapus dari repo (termasuk history git bila repo publik); pindahkan ke environment variable/secret manager; jangan pernah commit default live.

### C-3. Item pemain bisa lenyap di 3 jalur jual (ApexsionsShop)
- **Lokasi:** `command/SellCommand.java:87-88` (`sellHand`), `gui/SellGuiMenu.java:145-175` (`processSell`), `gui/QuantitySelectMenu.java:233-234` (`sell`)
- **Bukti:** pola yang sama di ketiganya — item dihapus dari inventori **dulu** (`setItemInMainHand(null)` / `inventory.setItem(slot, null)` / `InventoryUtil.removeItems(...)`), **lalu** `deposit(player, payout)` dipanggil tanpa mengecek return value.
- **Dampak:** jika economy backend gagal/tidak tersedia, item hilang tanpa kompensasi — kehilangan aset pemain.
- **Rekomendasi:** cek `if (!deposit(...))` lalu kembalikan item ke inventori (atau batalkan sebelum menghapus item). Jalur `buy()` sudah benar (cek `withdraw()` dulu) — tiru polanya.

### C-4. Reward dikirim walau klaim gagal tersimpan → klaim berulang (ApexsionsMedia)
- **Lokasi:** `Minecraft/plugins/ApexsionsMedia/creator/service/CreatorManager.java:233-237` + `creator/database/CreatorRepository.java:185`
- **Bukti:** alur `isVideoClaimed(...)` → `saveClaim(claim).thenRun(() -> dispatchRewards(...))`; `saveClaim` menelan exception (termasuk pelanggaran UNIQUE `video_id`) lalu future tetap selesai normal.
- **Dampak:** reward dikirim walau klaim gagal tersimpan → satu video bisa diklaim berulang — exploit reward.
- **Rekomendasi:** `saveClaim` kembalikan `CompletableFuture<Boolean>`; dispatch reward hanya jika true; idealnya `INSERT ... ON CONFLICT(video_id) DO NOTHING` + cek rowcount agar atomik.

### C-5. Infinite loop jika `required-xp: 0` → server hang (ApexsionsBattlepass)
- **Lokasi:** `Minecraft/plugins/ApexsionsBattlepass/progression/BattlePassXpService.java:45`
- **Bukti:** `while (data.getXp() >= reqXp && ...)` — jika admin set `required-xp: 0`, `setXp(xp - 0)` tidak pernah berkurang → loop selamanya di main thread.
- **Dampak:** hang permanen main thread → server mati total, hanya bisa di-recover dengan restart + perbaiki config.
- **Rekomendasi:** guard `if (reqXp <= 0) break;` + validasi config saat load (tolak/abaikan nilai ≤ 0 dengan warning).

### C-6. Tiga async task menyentuh Bukkit API off-thread (ApexsionsCrates)
- **Lokasi:** `crate/CrateManager.java:103` → `playCrateEffects()` (`:771-789`); `hologram/HologramManager.java:44` → `tickHolograms()` (`:150-198`); `key/KeyManager.java:43,54`, `crate/CrateManager.java:83-84,104` (HashMap diiterasi async)
- **Bukti:** `addAsyncTask(this::playCrateEffects, 1L)` tiap tick memanggil `Bukkit.getServer().getOnlinePlayers()`, `player.getLocation()`/`distance()`, `isChunkLoaded()`, `UniParticle.play(...)` (spawn partikel) dari async thread. `tickHolograms` membaca `block.getBoundingBox()`, `world.getPlayers()` dari async. `displayMap`, `keyByIdMap`, `crateByIdMap` adalah `HashMap` biasa yang dibaca/ditulis lintas thread.
- **Dampak:** race condition, `ConcurrentModificationException`, potensi crash/corrupt chunk — risiko nyata, bukan teoretis.
- **Rekomendasi:** jadikan sync task (`addTask`) untuk `playCrateEffects`/`tickHolograms`, atau pisahkan: snapshot data di sync thread → kirim paket partikel saja di async. Ganti semua `HashMap` lintas-thread dengan `ConcurrentHashMap`; flag `dirty` boolean → `AtomicBoolean`/`volatile`.

### C-7. Siklus pajak claim berjalan async sambil memanggil Bukkit API (ApexsionsCore)
- **Lokasi:** `Minecraft/plugins/ApexsionsCore/claim/ClaimManager.java:162` + `:311-440`
- **Bukti:** `Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::processTaxCollectionCycle, …)` menjalankan `processTaxCollectionCycle()` di thread pool, tetapi badannya memanggil `Bukkit.getOfflinePlayer(ownerId)` (`:341,371`), `plugin.getVaultHook().has/withdraw(...)` (`:375-377`), dan `owner.sendMessage(…)` (`:390`) dari thread async.
- **Dampak:** `Player.sendMessage` dari luar main thread = race di chat pipeline; Vault `has/withdraw` belum tentu thread-safe tergantung provider.
- **Rekomendasi:** kalkulasi di async, bungkus semua interaksi pemain/ekonomi dalam `Bukkit.getScheduler().runTask(...)` (pola ini sudah dipakai benar di `BountyManager.sendHunterLeaderboard` `:398-401`).

### C-8. Bukkit API dari callback async `thenAccept` (ApexsionsChat, 4 lokasi)
- **Lokasi:** `command/MailCommand.java:99-116`, `command/ReportCommand.java:95-107` (+ `notifyStaff` `:118-124`), `gui/ReportDetailGUI.java:117,128,139`, `gui/GUIListener.java:124-127`
- **Bukti:** callback `thenAccept` berjalan di thread pool database (`ApexsionsChat-Database-Worker`), memanggil `player.sendMessage`, `playSound`, `closeInventory`, `Bukkit.getOnlinePlayers` secara langsung. (`closeInventory` dari async = inventory desync.)
- **Dampak:** race condition / `ConcurrentModificationException` / perilaku undefined di Paper.
- **Rekomendasi:** bungkus isi callback dengan `Bukkit.getScheduler().runTask(plugin, () -> {...})` seperti yang sudah benar di `RealNameCommand.java:39` dan `MailListGUI.java:36-41`.

### C-9. Bukkit API dari thread pool di jalur uang (ApexsionsEconomy + ApexsionsBattlepass)
- **Lokasi:** `ApexsionsEconomy/service/BankDepositService.java:97-103` (`.thenApply` dari `CompletableFuture.runAsync` memanggil `player.sendMessage`/`playSound`); `ApexsionsBattlepass/expshop/service/ExpShopService.java:85-87,97` (`player.sendMessage` di `thenAccept`); `ApexsionsBattlepass/leaderboard/BattlePassLeaderboardService.java:29,44,76` (`Bukkit.getOfflinePlayers()`/`getOfflinePlayer()` dari async)
- **Bukti:** continuation tanpa executor = jalan di ForkJoinPool, bukan main thread.
- **Dampak:** API tidak thread-safe → corrupt state / exception di jalur transaksi ekonomi.
- **Rekomendasi:** hop ke main thread via `Bukkit.getScheduler().runTask(...)` sebelum menyentuh Bukkit API; untuk leaderboard, snapshot daftar UUID di main thread sebelum query async.

### C-10. Bukkit API dari rantai `CompletableFuture` (ApexsionsMedia)
- **Lokasi:** `creator/service/CreatorManager.java:131-220` (`processVideoSubmission`), `creator/command/CreatorCommand.java:82-192` (`thenAccept`/`thenRun`), `creator/gui/CreatorHubGUI.java:205,216,237` (`unlinkPlatform(...).thenRun(...)`, `startLinking(...).thenAccept(...)`)
- **Bukti:** `player.sendMessage`/`playSound`/sentuhan inventory dari ForkJoinPool di belasan baris.
- **Dampak:** sama — race/corrupt state.
- **Rekomendasi:** bungkus dalam `Bukkit.getScheduler().runTask(plugin, ...)` seperti yang sudah benar di `dispatchRewards` (`:262`).

### C-11. `player.sendMessage` + `playSound` dari `AsyncChatEvent` (ApexsionsCustomEnchants)
- **Lokasi:** `Minecraft/plugins/ApexsionsCustomEnchants/items/ItemRenameManager.java:92-93` (di dalam `@EventHandler onChat(AsyncChatEvent)`, baris 83)
- **Bukti:** cabang cancel memanggil keduanya langsung di async thread, sementara jalur sukses (baris 101) sudah benar dibungkus `runTask`.
- **Dampak:** race/corrupt state di Paper.
- **Rekomendasi:** bungkus keduanya dalam `Bukkit.getScheduler().runTask(plugin, ...)` seperti jalur sukses.

### C-12. Save YAML race: main thread + async thread pada satu `YamlConfiguration` (ApexsionsShop)
- **Lokasi:** `Minecraft/plugins/ApexsionsShop/contract/TradeContractService.java:340-342` (`saveDataAsync`), `:137` (`stop`), `:142` (`rotateContracts`)
- **Bukti:** `saveData()` memutasi satu instance `YamlConfiguration` bersama lalu `dataConfig.save(dataFile)`; dipanggil dari main thread dan async thread bergantian. `YamlConfiguration` tidak thread-safe.
- **Dampak:** `ConcurrentModificationException` atau file `contracts_data.yml` korup/tertulis parsial → progres kontrak pemain hilang.
- **Rekomendasi:** `synchronized` di dalam `saveData()` (via lock object privat), atau snapshot data di main thread lalu tulis file sepenuhnya di async.

### C-13. Skema database didefinisikan dua kali → schema drift (ApexsionsCore)
- **Lokasi:** `Minecraft/plugins/ApexsionsCore/database/DatabaseManager.java:160` (`createTables()`, 168 baris DDL inline) vs `src/main/resources/db/migration/` (V1–V7)
- **Bukti:** dua sumber kebenaran skema; DDL inline sudah menyimpang (contoh `ALTER TABLE players ADD COLUMN claimed_rewards` manual di dalam try) dan dipakai sebagai fallback saat `flyway.migrate()` throw (`:155-156`) serta dipanggil di `:114,137`.
- **Dampak:** migrasi baru di file SQL tidak tercermin di fallback (atau sebaliknya) → skema produksi bisa berbeda tergantung jalur yang terpicu.
- **Rekomendasi:** hapus `createTables()`; kegagalan migrasi = fail-fast dengan pesan jelas, bukan DDL bayangan.

---
## 3. Temuan Major (dampak signifikan, perbaiki segera setelah Critical)

### M-1. Blocking DB di main thread (ApexsionsEconomy + ApexsionsBattlepass)
- **Lokasi:** `ApexsionsEconomy/service/CurrencyService.java:46` (`.join()` saat cache miss, dipicu tiap player join via `listener/EconomyPlayerListener.java:22-23`); `ApexsionsBattlepass/player/PlayerManager.java:30` (`.get(1, TimeUnit.SECONDS)`); `ApexsionsBattlepass/admin/gui/AdminPlayerMenu.java:42` (`.get()` tanpa timeout — `SELECT *` seluruh pemain); `ApexsionsBattlepass/admin/gui/AdminPlayerDetailMenu.java:43` (`.get()` tanpa timeout)
- **Bukti:** query database sinkron di thread server utama; GUI admin bisa freeze server, makin parah seiring data tumbuh.
- **Dampak:** lag/freeze server yang terlihat pemain; melanggar AGENTS.md §09 repo.
- **Rekomendasi:** preload async saat join + `getBalance` hanya baca cache (kembalikan `OptionalDouble`/starting-balance bila miss); GUI admin dibuka dengan placeholder "memuat…" lalu diisi via callback async.

### M-2. Permission memakai 3 prefix berbeda + sisa rename lama (ApexsionsCore, menyebar ke 9 plugin)
- **Lokasi:** 169 `hasPermission("…")` inline di ApexsionsCore — `apexsions.admin` 41×, `apexsionscore.admin` 25×, `apexsions.staff` 14×, dan sisa rename **`kingdomcore.admin` 8×, `kingdomcore.command.*` 5×**; `hasPermission("apexsions.admin")` hardcode di 8 plugin lain
- **Bukti:** hitung unik string permission via grep.
- **Dampak:** admin yang diberi `apexsions.admin` bisa gagal mengakses fitur yang cek `apexsionscore.admin`/`kingdomcore.admin` — bug permission nyata di produksi.
- **Rekomendasi:** satu `Permissions` constants class + standarisasi satu prefix (`apexsions.*`); hapus semua `kingdomcore.*`; ekspos konstanta via `ApexsionsCoreAPI` agar rename tidak memecahkan 9 plugin.

### M-3. Pesan `messages.yml` tidak pernah terbaca (ApexsionsShop)
- **Lokasi:** 25 lookup `plugin.getConfig().getString("messages.<key>", ...)` di `command/SellCommand.java`, `command/ShopAdminCommand.java`, `command/ShopCommand.java`, `gui/QuantitySelectMenu.java`
- **Bukti:** `config.yml` tidak punya section `messages` → semua lookup selalu jatuh ke default hardcoded; kustomisasi pesan di `messages.yml` diabaikan total oleh server owner.
- **Dampak:** fitur kustomisasi pesan mati; admin mengira config dihormati.
- **Rekomendasi:** hapus pola ini, ganti semua dengan `plugin.getConfigManager().getMessage("<key>", "<default>")` (sudah dipakai benar di `SellGuiMenu`).

### M-4. Config "bohong": ~80% key tidak pernah dibaca (ApexsionsEconomy)
- **Lokasi:** `Minecraft/plugins/ApexsionsEconomy/resources/config.yml` vs kode — hanya 3 key yang dibaca (`database.file`, `auction.tax-percent`, `bank.deposit.max-amount`)
- **Bukti:** seksi `currencies:`, `trade:`, `auction:` (limit, fee, durasi), `database.postgresql` tidak pernah dibaca; nilai diduplikasi hardcode (`AuctionService.java:89-101`, `PayService.java:47-62`, `BankDepositService.java:71-80`).
- **Dampak:** admin ubah config → tidak ada efek; kepercayaan terhadap config rusak.
- **Rekomendasi:** baca semua key yang didokumentasikan dari config (dengan default + validasi), atau hapus key mati dari `config.yml` agar tidak menyesatkan.

### M-5. Magic value menimpa config (ApexsionsChat)
- **Lokasi:** `Minecraft/plugins/ApexsionsChat/game/ChatGameManager.java:134` — `(rawXp <= 0 || rawXp == 15) ? 150 : rawXp`
- **Bukti:** komentar "Enforce 150 XP for all chat games"; nilai config `games.math.reward-xp: 15` diam-diam diabaikan dan dipaksa 150.
- **Dampak:** admin mengira config dihormati; perilaku tidak terdokumentasi.
- **Rekomendasi:** hapus override; hormati config apa adanya (atau dokumentasikan bila disengaja).

### M-6. Tabel audit transaksi tidak pernah ditulis (ApexsionsEconomy)
- **Lokasi:** `Minecraft/plugins/ApexsionsEconomy/database/EconomyRepository.java:50`
- **Bukti:** tabel `economy_transactions` dibuat di `init()` tapi grep menunjukkan 0 `INSERT` di seluruh repo.
- **Dampak:** audit trail mati total — untuk plugin ekonomi, tidak bisa rekonsiliasi/forensik duplikasi uang (lihat C-1).
- **Rekomendasi:** tulis setiap mutasi saldo ke tabel ini, atau hapus tabelnya.

### M-7. Kegagalan buat tabel DB ditelan → plugin jalan dengan skema rusak (ApexsionsChat)
- **Lokasi:** `Minecraft/plugins/ApexsionsChat/database/ChatDatabaseManager.java:132` — `catch (SQLException e)` hanya log severe lalu lanjut
- **Bukti:** `createTables()` gagal → plugin tetap enable; semua operasi DB berikutnya gagal beruntun.
- **Dampak:** server berjalan dalam keadaan setengah rusak tanpa sinyal jelas.
- **Rekomendasi:** lempar `RuntimeException` / disable plugin bila tabel gagal dibuat.

### M-8. Kegagalan load YAML ditelan → 0 enchant/group tanpa log (ApexsionsCustomEnchants)
- **Lokasi:** `enchant/EnchantmentRegistry.java:56`, `group/GroupRegistry.java:43` — `catch (Exception ignored) {}` saat `saveResource` gagal
- **Bukti:** setelah catch, kode lanjut `YamlConfiguration.loadConfiguration(file)` yang tidak ada → 0 enchant/group ter-load tanpa satu baris log.
- **Dampak:** server jalan tanpa enchant sama sekali; admin tidak tahu kenapa.
- **Rekomendasi:** `getLogger().warning(...)` + fallback eksplisit; pertimbangkan fail-fast.

### M-9. Kode verifikasi tidak pernah kedaluwarsa (ApexsionsMedia)
- **Lokasi:** `Minecraft/plugins/ApexsionsMedia/creator/service/CreatorManager.java:94-97` vs `:108`
- **Bukti:** `startLinking` set `pendingVerifyExpiry` dari config `verification-code-timeout-minutes`, tapi `verifyLinking` tidak pernah membandingkan waktu → kode berlaku selamanya; config key mati.
- **Dampak:** kode verifikasi bisa dipakai kapan pun — melemahkan verifikasi kepemilikan channel.
- **Rekomendasi:** cek expiry di `verifyLinking`; tolak kode kedaluwarsa dengan pesan.

### M-10. URL video rusak karena spasi literal (ApexsionsMedia)
- **Lokasi:** `Minecraft/plugins/ApexsionsMedia/creator/service/YouTubeService.java:133` — `"https://www.youtube.com/watch?v= " + videoId`
- **Bukti:** spasi setelah `v=`; `.trim()` hanya memangkas ujung → `video_url` tersimpan sebagai `watch?v= abc123…`.
- **Dampak:** link video di database rusak.
- **Rekomendasi:** hapus spasi; tambah test `extractVideoId` (lihat §6, T-8).

### M-11. Network I/O di main thread (ApexsionsMedia)
- **Lokasi:** `Minecraft/plugins/ApexsionsMedia/command/MediaCommand.java:100` — `detectDimensions()` membuka `url.openStream()` tanpa timeout di thread command (main)
- **Bukti:** tidak ada timeout, tidak ada async.
- **Dampak:** server freeze jika URL lambat/mati.
- **Rekomendasi:** jalankan async, kirim pesan "memproses…" dulu, lanjutkan saat selesai; tambah connect/read timeout.

### M-12. Hapus rarity terakhir → `NoSuchElementException` (ApexsionsCrates)
- **Lokasi:** `Minecraft/plugins/ApexsionsCrates/crate/CrateManager.java:287-288,296-308`
- **Bukti:** `getMostCommonRarity()` memakai `.orElseThrow()`; `removeRarity()` memanggilnya setelah menghapus — menghapus rarity terakhir = crash.
- **Dampak:** crash saat admin menghapus rarity satu-satunya via editor.
- **Rekomendasi:** kembalikan `Optional<Rarity>` / null-check + pesan error ke admin.

### M-13. `pool.get(0)` IndexOutOfBounds jika `loot.yml` kosong total (ApexsionsFishing)
- **Lokasi:** `Minecraft/plugins/ApexsionsFishing/service/LootGenerator.java:221` (dalam `generateCatch`, `:160-308`)
- **Bukti:** jika semua tabel loot kosong/rusak, `pool` kosong → `pool.get(0)` throw saat pemain memancing.
- **Dampak:** exception tiap pemain memancing; fitur mati total.
- **Rekomendasi:** guard `if (pool.isEmpty())` → return catch fallback atau batalkan event dengan pesan.

### M-14. Broadcast menyesatkan: klaim pasar palsu (ApexsionsShop)
- **Lokasi:** `Minecraft/plugins/ApexsionsShop/dynamic/MarketBroadcastService.java:25-31`
- **Bukti:** broadcast "Harga jual ore naik +20%", "harga beli makanan lebih murah -15%" — tidak ada multiplier aktual yang berubah; murni flavor text acak tiap 20 menit.
- **Dampak:** pemain mengambil keputusan ekonomi berdasarkan info salah.
- **Rekomendasi:** sinkronkan broadcast dengan `MarketEventService` yang asli, atau tandai jelas sebagai rumor/flavor.

### M-15. Duplikasi lintas-plugin sudah divergen (semua plugin)
- **Lokasi:** `NativeDialogAdapter` (968 baris, byte-identik di 7 plugin; varian 1.400 baris di CustomEnchants, 515 di Fishing — sudah divergen); `PlayerResolver` di 8 plugin (155 vs 201 vs 237 baris — Core punya fitur floodgate/tab-completion yang tidak ada di versi lain); `AnvilTextInputGUI` di 6 plugin; `BedrockFormAdapter`, `CustomInputTextGUI`, paket `gui/input` ±1.300 baris di 5+ plugin; framework GUI paralel di Shop/Battlepass/Economy (`gui/core/` masing-masing)
- **Bukti:** `diff` byte-identical antar copy (Chat vs Core = IDENTICAL); diff antar varian menunjukkan divergensi.
- **Dampak:** ~8.400+ baris duplikat; bug fix harus diulang 6–8×; perilaku tidak konsisten antar plugin (mis. tab-completion).
- **Rekomendasi:** pindahkan satu copy kanonis ke `ApexsionsCore` sebagai API publik (semua plugin sudah `depend: ApexsionsCore`); hapus copy lain. Estimasi penghematan: ribuan baris. (Lihat refactor R-1.)

### M-16. Build tidak reproducible: `system` scope + path relatif (semua plugin)
- **Lokasi:** hampir semua `pom.xml` — contoh `ApexsionsShop/pom.xml:53-66`, `ApexsionsFishing/pom.xml:59-83` (3 system deps), `ApexsionsCrates/pom.xml`, `ApexsionsCustomEnchants/pom.xml`
- **Bukti:** `<scope>system</scope>` + `systemPath=${project.basedir}/../X/target/X-1.0.0.jar` — deprecated di Maven; build gagal di fresh clone/CI sebelum sibling di-`package` manual.
- **Dampak:** tidak bisa build bersih dari clone baru; CI tidak mungkin.
- **Rekomendasi:** parent pom + modul Maven multi-module reactor, atau `mvn install` artifact ke repo lokal lalu scope `provided` normal.

### M-17. Shade tanpa relokasi → konflik classpath antar-plugin (Battlepass, Media, Economy)
- **Lokasi:** `pom.xml` masing-masing (maven-shade-plugin tanpa `<relocations>`); terverifikasi di Media: `com/zaxxer/*`, `com/github/benmanes/*`, `org/sqlite/*`, `org/postgresql/*` ter-shade di package asli
- **Bukti:** beberapa plugin men-shade library yang sama (HikariCP, sqlite-jdbc, postgresql, caffeine).
- **Dampak:** versi class yang dimuat tergantung urutan load plugin — konflik versi yang misterius.
- **Rekomendasi:** tambah relokasi, mis. `com.zaxxer` → `com.apexsions.<plugin>.libs.hikari`.

### M-18. Dependensi mati ikut di-shade (Economy, Battlepass)
- **Lokasi:** `ApexsionsEconomy/pom.xml` (HikariCP 6.2.1, postgresql 42.7.5 — grep `Hikari` = 0 hit di src; repo pakai 1 koneksi SQLite + `synchronized`); `ApexsionsBattlepass/pom.xml` (HikariCP, postgresql — `storage.type` dibaca tapi tidak pernah dicabangkan, hanya SQLite)
- **Dampak:** jar membengkak tanpa guna; surface CVE sia-sia.
- **Rekomendasi:** hapus keduanya; atau pakai HikariCP sungguhan dan hapus `dbLock`.

### M-19. Transfer tidak atomik di `PayService` (ApexsionsEconomy)
- **Lokasi:** `ApexsionsEconomy/service/PayService.java:24,67-80`
- **Bukti:** method `synchronized` (lock global untuk semua transfer — bottleneck), lalu `has()` → `removeBalance()` → `addBalance()` sebagai tiga operasi lock terpisah, bukan `transferAtomic` (padahal `transferAtomic` ada di `CurrencyService`).
- **Dampak:** TOCTOU `has()`→`removeBalance` (tertahan oleh cek-ulang di dalam lock, tapi pesan error bisa basi) + throughput bottleneck.
- **Rekomendasi:** pakai `transferAtomic` untuk pokok transfer; hitung pajak terpisah; hapus `synchronized` method-level.

---

## 4. Temuan Minor
### God classes & method raksasa (ringkasan — detail pemecahan per file ada di laporan per plugin)
- `ApexsionsCore/claim/ClaimManager.java` 1421 baris / 41 field; `ApexsionsCorePlugin.java` 1032 baris (`registerCommands` 346 baris, `onEnable` 287 baris); `integration/web/WebBridgeService.java` 990 baris; `stack/MobStackManager.java` 714; `gui/admin/PlayerInspectorGUI.java` 697 (`handleClick` 261 baris); total 35 method >80 baris di Core.
- `ApexsionsCustomEnchants/gui/dialog/ItemEditDialogFlow.java` 1585 baris; `listener/EnchantEventListener.java` 1318 baris (`onEntityDamage` 323 baris); `gui/AdminItemCreatorGUI.java` 1233 baris; ~20 method >80 baris.
- `ApexsionsCrates/crate/impl/Crate.java` 946 baris (~123 method); `crate/CrateManager.java` 794 baris; `command/BaseCommands.java` 526 baris.
- `ApexsionsBattlepass`: `ABPCommand.onCommand` 186 baris; 15 method `initialize()` GUI admin >80 baris (terparah `AdminRewardLevelEditorMenu` 200 baris).
- `ApexsionsFishing/gui/admin/AdminRodCreatorGUI.java` 584 baris (`handleClick` 251 baris, 30 field); `command/FishCommand.java` 498 baris (`handleZoneCommand` 203 baris); 15 method >80 baris.
- `ApexsionsChat/gui/GUIListener.java` `onInventoryClick` 141 baris; `command/NickCommand.java` `onCommand` 136 baris; `moderation/SpamChecker.java` `check` 130 baris.
- `ApexsionsShop`: 6 method `initialize()` GUI 96–156 baris; `contract/TradeContractService.java` `setupDefaultContracts()` 90 baris (seharusnya `contracts.yml`).
- `ApexsionsMedia/creator/gui/input/NativeDialogAdapter.java` 968 baris (3 method >160 baris); `command/MediaCommand.java` 383 baris.
- `ApexsionsEconomy/gui/AuctionBrowseMenu.java` `initialize()` 185 baris; `trade/gui/TradeMenu.java` 169 baris; `command/EconomyCommand.java` `onCommand()` 120 baris; 15 method >80 baris.
- **Rekomendasi umum:** ekstrak `*LayoutBuilder`/`*ClickHandler` untuk GUI; pola subcommand dispatcher (`Map<String, SubCommand>`) untuk command besar; pecah per domain untuk listener raksasa.

### Import malas (fully-qualified inline) — total ratusan kejadian
- ApexsionsCore: 243 kejadian (180 di `ApexsionsCorePlugin.java` saja — kemungkinan hasil generate/refactor setengah jalan).
- ApexsionsBattlepass: ~40 (terbanyak `PassManager.normalizePassId` 14×, `ApexsionsEconomyProvider` 12× — cocok jadi static import / `EconomyBridge` wrapper).
- ApexsionsCustomEnchants: ~35 di 10 file. ApexsionsFishing: ~30. ApexsionsEconomy: 20+ (terkonsentrasi di `ApexsionsEconomy.java`). ApexsionsShop: 19. ApexsionsCrates: 14. ApexsionsMedia: ~10. ApexsionsChat: 8.
- **Rekomendasi:** ganti dengan import biasa (tidak ada konflik nama yang membenarkan FQCN); aktifkan inspection "fully qualified name" di IDE/checkstyle.

### Dead code terverifikasi (0 referensi se-monorepo)
- Core: `registerBattlePassEventListener()` (hook BattlePass→WebBridge mati total), `applyDisableChannelLimit()` (hack `sun.misc.Unsafe` — berisiko pecah di update Paper), 4 event API tak pernah di-fire (`KingdomWarStartEvent`, `KingdomWarEndEvent`, `PlayerGainXpEvent`, `PlayerLevelUpEvent`), `BountyRepository.loadTargetTotals`, `CaravanManager.getRemainingFormatted`, getter duplikat `getWarManager`/`getKingdomWarManager`.
- Chat: `getChatListener()`, `getDeathListener()`, `@Deprecated AnvilTextInputGUI`, API publik `ApexsionsChatProvider` tanpa konsumen.
- Economy: `TradeSession.getOffer1/2`, `CurrencyService.invalidateCache`, tabel `economy_transactions` tanpa INSERT, 2 event tak pernah di-fire, `playerAuctionsCache` tak pernah dihapus (bug: listing basi di menu).
- Battlepass: `PlaceholderCurrencyProvider` tak pernah di-instantiate.
- Shop: 6 method mati di `SupplyScannerService` (termasuk `countNearbyChestStock` ±30 baris), `TaxService.calculateTaxAmount`, `KingdomCoreHook.isCoreAvailable`, key config `economy.sell-ratio` tak dibaca.
- Media: `getInstance()`, `getCachedProfile()`, 5 setter `MediaBanner`, `openNumeric/openDouble`, seluruh mekanisme sesi `ChatInputSessionManager` (`activeSessions` tak pernah di-`put` — jalur mati total).
- CustomEnchants: 14 method/field (`getKeyBook*` ×4, `getPreset`, `getInstance`, `openItemModifierForm`/`showItemModifierDialog` sisa refactor, dll).
- Crates: `MenuManager` + `@Deprecated CratesMenu`, `CrateUtils.createID()`.
- Fishing: `FishingInputGUI.openDouble()`, `FishingZoneManager.isAfkAllowedAt()`; getter kembar `getVaultStorage()`/`getVaultStorageManager()`, `getAllFishSpecies()`/`getFishTable()`.
- **Rekomendasi:** hapus (atau dokumentasikan sebagai API publik yang disengaja).

### Duplikasi dalam plugin (terpilih)
- Core: 1482 `mm.deserialize` hardcode; pesan "player-only" 7×; pesan "pemain tidak ditemukan" 20×.
- Economy: blok "give item dengan overflow-drop" 7× identik → ekstrak `ItemGiveUtil.giveOrDrop(Player, ItemStack)`; rantai if/else rank duplikat → `RankPerkResolver`.
- Battlepass: `DailyShopMenu`/`WeeklyShopMenu`/`MonthlyShopMenu` ~130 baris identik → satu `PeriodShopMenu(ShopCategory)`; pola try/deposit/catch 3× di `RewardManager:405-431` → `depositWithFallback`.
- Shop: blok setoran pajak ×3 → `EconomyHook.settleKingdomTax`; `getFormattedRemainingTime()` ×2 → `TimeUtil`; broadcast loop ×3 → `BroadcastUtil`; resistensi Solterra ×2.
- Crates: `OpeningUtils.setupEnclosing/setupStorm/setupMystery/setupRoulette` ~80–100 baris struktur identik → builder generik.
- CustomEnchants: `new NamespacedKey(plugin, "ce_" + ...)` 6× → helper; literal PDC key di 5 file → class konstanta `ItemKeys`; 3 pasang PickerGUI 65–77% mirip → abstract base.
- Fishing: logika apply-catch AFK vs manual ~90–120 baris → `CatchRewardService.applyCatch`; pola zone-lookup 3×; 4 Shop GUI bersaudara → `BaseShopGUI`.
- Media: `detectDimensions` vs `loadAndProcessTiles` ~20 baris → `loadImage`; `YouTubeService` vs `TikTokService` builder HTTP ±30 baris → `HttpJsonClient`.

### Error handling buruk (non-kritis)
- `printStackTrace()`: 12× di Crates (`CrateLogger:55`, `CrateManager:212,426`, `DataHandler:80,94,134`, dll); 2× di Economy (`ItemSerializer:26,39`); 2× di Battlepass (`ItemSerializer:26,39`); 2× di Shop (`ShopCommand:68,90`). → ganti `plugin.getLogger().log(Level.WARNING, msg, ex)`.
- `catch (… ignored) {}` / `catch (Throwable ignored)`: ~55 di CustomEnchants (termasuk ~40–50 di `NativeDialogAdapter` — untuk probe refleksi masih dapat dibenarkan, tapi telan juga bug nyata); ~50 satu-baris di Battlepass; belasan di Crates (termasuk `catch (Throwable)`); 8× di Fishing `NativeDialogAdapter`; 5× di Economy `NativeDialogAdapter`; `PlayerCache:22` (Core) catch kosong total; 5× `BountyManager` (Core) — payout bisa gagal diam-diam.
- `System.out.println`: tidak ditemukan di sebagian besar plugin — bagus (kecuali blok debug yang dikomentari di Crates `InventoryOpening:145-147`).

### Magic values (terpilih, selain yang sudah di Major)
- `"rupiah"` hardcode: 38× di 18 file (Battlepass), 6 lokasi (Crates), `reward/xp` (Shop), `contracts` (Shop).
- Angka waktu inline: `86400`, `3600`, `20L * 60L` berserakan (Core); interval scheduler inline (Shop `20*60*20L`, Economy `600L`, Fishing `25L`).
- Tabel rank→limit hardcode (`EnchantLimitManager.getDefaultRankLimit`), RGB tier, PDC key literals (CustomEnchants).
- Nama thread stale `"KingdomCore-DB-Async"` (Core `DatabaseManager:35`) — sisa rename proyek.
- Slot GUI hardcode di banyak GUI (Chat, Media, Fishing) — pindahkan ke config/konstanta bernama.

### Build files — inkonsistensi versi & hygiene
- JUnit: Chat/Core `5.12.0` vs Battlepass/Economy/Shop `5.10.2` vs Crates/CustomEnchants/Fishing/Media tanpa JUnit sama sekali (padahal butuh test).
- paper-api: hardcode `1.21.4-R0.1-SNAPSHOT` (Battlepass/Chat/Core/Crates/Economy) vs `${paper.api.version}` (Shop/CustomEnchants/Fishing) vs `${paper.version}` (Media).
- groupId inkonsisten: `com.apex` vs `com.apexsions.core` vs package `com.apexsions.*`.
- Artefak build ter-commit: `ApexsionsCore-1.0.0.jar`, `ApexsionsShop-1.0.0.jar`, `ApexsionsFishing-1.0.0.jar` di folder plugin → masukkan `*.jar` ke `.gitignore`.
- Core: `pom.xml` + `build.gradle` tidak sinkron (group basi `com.yourserver.apexsionscore`, relokasi shadow beda package, Gradle kehilangan dep BlueMap + Citizens → build via Gradle gagal compile).
- Shop/Media: gson dipakai tapi tidak dideklarasikan di pom (hanya transitif dari paper-api — rapuh).
- Repo `sonatype` usang di beberapa pom; `plugin.yml` Chat: `Essentials` di softdepend tapi dep EssentialsX 0 referensi di kode; Economy `plugin.yml`: typo permission `apexpassionseconomy.*`, `api-version: 1.20` vs paper 1.21.4.
- **Rekomendasi:** parent pom repo dengan `dependencyManagement` (versi paper-api, JUnit, mockito, HikariCP terpusat) — lihat refactor R-12.

---
## 5. Top 15 Refactor Prioritas

Estimasi usaha: **S** = kecil (jam–1 hari), **M** = sedang (1–3 hari), **L** = besar (3+ hari / lintas plugin).

| # | Refactor | Plugin | Usaha | Kenapa prioritas |
|---|---|---|---|---|
| R-1 | Ekstrak modul GUI/input shared ke ApexsionsCore (`NativeDialogAdapter`, `PlayerResolver`, `AnvilTextInputGUI`, `BedrockFormAdapter`, `CustomInputTextGUI`, `gui/core` framework) — hapus 6–8 copy | Semua | **L** | Penghematan terbesar (~8.400+ baris); menghentikan divergensi; semua plugin sudah `depend: ApexsionsCore`. Sesuai AGENTS.md §06–§07. |
| R-2 | Perbaiki double-claim deposito: `UPDATE ... WHERE claimed=0` + cek affected rows (C-1) | Economy | **S** | Bug kritis duplikasi uang; fix kecil, dampak besar. |
| R-3 | Rotasi API key + hapus dari repo/history; pindah ke env/secret (C-2) | Shop | **S** | Kredensial live bocor; makin lama makin berisiko. |
| R-4 | Fix item-loss di 3 jalur jual: cek return `deposit()`, kembalikan item bila gagal (C-3) | Shop | **S** | Kehilangan aset pemain; pola benar sudah ada di `buy()`. |
| R-5 | `saveClaim` → `CompletableFuture<Boolean>` + `ON CONFLICT DO NOTHING` (C-4) | Media | **S** | Exploit klaim reward berulang. |
| R-6 | Guard `reqXp <= 0` + validasi config `required-xp` (C-5) | Battlepass | **S** | Satu baris mencegah server hang total. |
| R-7 | Audit & perbaiki semua Bukkit API dari async thread → bungkus `runTask` (C-6 s.d. C-11) | Semua | **M** | Bug runtime nyata di 8/9 plugin; pola benar sudah ada di tiap plugin sebagai contoh. |
| R-8 | Standarisasi permission: satu prefix `apexsions.*` + `Permissions` constants + ekspos via Core API (M-2) | Core + semua | **M** | Bug permission nyata; rename kini memecahkan 9 plugin. |
| R-9 | Hapus DDL inline `DatabaseManager.createTables()`, pertahankan Flyway saja (C-13) | Core | **S** | Menghilangkan risiko schema drift permanen. |
| R-10 | Perbaiki lookup `messages.*` → `ConfigManager.getMessage()` (M-3) | Shop | **S** | Menghidupkan kembali kustomisasi pesan yang mati total. |
| R-11 | `synchronized` pada `saveData()` TradeContractService (C-12) | Shop | **S** | Mencegah korupsi `contracts_data.yml`. |
| R-12 | Parent pom + modul Maven multi-module; hapus `system` scope; tambah shade `<relocations>`; samakan versi paper-api/JUnit (M-16, M-17) | Semua | **M** | Membuat build reproducible + CI menjadi mungkin; menghilangkan konflik classpath. |
| R-13 | Pecah `ClaimManager` (1421 baris) → `ClaimService` / `ClaimTaxService` / `ClaimProtectionListener` / `ClaimTeleportService` | Core | **L** | God class terbesar di repo; jantung fitur claim + pajak. |
| R-14 | Pecah `EnchantEventListener` (1318 baris, `onEntityDamage` 323 baris) per domain: `CombatEnchantListener`, `BlockEnchantListener`, `FishingEnchantListener`, `EnchantingTableListener`, `ArmorScanTask` | CustomEnchants | **L** | Satu class menyentuh combat/block/fishing/anvil/flight/XP — perubahan berisiko tinggi. |
| R-15 | Hapus dependensi mati (HikariCP/PostgreSQL di Economy & Battlepass; EssentialsX di Chat; VaultAPI di CustomEnchants) (M-18) | Economy, Battlepass, Chat, CustomEnchants | **S** | Mengecilkan jar, menghilangkan surface CVE sia-sia. |

---

## 6. Top 10 Test yang Disarankan Ditambahkan

(6 dari 9 plugin punya 0 test; JUnit sudah dideklarasikan di sebagian pom tapi tidak dipakai.)

| # | Class | Plugin | Kasus uji |
|---|---|---|---|
| T-1 | `service/BankDepositService` | Economy | **Double-claim race**: dua thread claim deposito yang sama → payout tepat 1× (test ini GAGAL dengan kode sekarang — regression test untuk C-1). |
| T-2 | `service/CurrencyService` + `service/TransactionLockManager` | Economy | `transferAtomic` konkuren 2 arah (deadlock-freedom); saldo tidak pernah negatif di bawah race 100 thread; sender==receiver ditolak. |
| T-3 | `creator/service/CreatorManager` | Media | `saveClaim` gagal (UNIQUE violation) → future false dan `dispatchRewards` TIDAK dipanggil (regression test untuk C-4); tier matching di batas (199 vs 200 views). |
| T-4 | `progression/BattlePassXpService` | Battlepass | `checkLevelUp` dengan `requiredXp <= 0` → tidak hang (regression test untuk C-5); multi-level-up sekaligus; XP pas di batas. |
| T-5 | `reward/RewardManager` | Battlepass | `claimReward` idempoten (klaim ganda); pass gating (citizen vs sio vs exsio); level belum tercapai ditolak. |
| T-6 | `dynamic/DynamicPriceCalculator` | Shop | Kombinasi multiplier (weather×kingdom×supply×event); clamping min/max; pajak dipotong dari payout (sell) vs ditambah (buy); rank bonus per permission. |
| T-7 | `contract/TradeContractService` (`deliverItems`) | Shop | Partial delivery; double-claim kontrak yang sudah completed; payout tepat saat quota tercapai. |
| T-8 | `creator/service/YouTubeService` (`extractVideoId`) | Media | Pure function regex: `youtu.be/xxx`, `watch?v=`, `shorts/`, `embed/`, raw 11-char id, URL invalid → null (regression test untuk M-10). |
| T-9 | `claim/ClaimManager` (`processTaxCollectionCycle`) | Core | Klaim overdue → grace period → unclaim; freehold exempt; fallback wallet debit; daftar exempt. |
| T-10 | `service/LootGenerator` (`generateCatch`) | Fishing | Pool kosong → tidak throw (regression test untuk M-13); distribusi kategori mengikuti `category-weights`; harga/berat dalam range min-max. |

**Kandidat berikutnya (prioritas 11–15):** `BountyManager` payout + anti self-claim (Core); `moderation/ModerationEngine` end-to-end per rule (Chat); `trade/TradeSession.completeTrade` dengan saldo berubah di tengah (Economy); `enchant/EnchantmentRegistry` load YAML invalid (CustomEnchants); `crate/CrateManager` rarity logic + `removeRarity` fallback (Crates).

**Catatan testability:** banyak service memegang `Plugin` (Bukkit) langsung sehingga sulit di-unit-test tanpa MockBukkit. Rekomendasi: injeksikan interface config/logger ke service, atau pakai MockBukkit — mockito sudah ada di pom Chat & Core tapi belum dipakai sama sekali.

---

## 7. Catatan Metodologi & Batasan

- Analisis 100% statis (read-only): tidak ada compile, tidak ada eksekusi test, tidak ada runtime Minecraft. Temuan "bug" adalah kandidat kuat berdasarkan pola kode, bukan hasil reproduksi.
- Dead code diverifikasi dengan grep ke seluruh `Minecraft/plugins/` (9 plugin), bukan hanya plugin asal.
- Klaim duplikasi lintas plugin didukung `diff` byte-identical (Chat vs Core `NativeDialogAdapter` = IDENTICAL) dan perbandingan kemiripan (difflib 65–77% untuk pasangan GUI di CustomEnchants).
- Tidak semua `catch (Throwable ignored)` adalah bug — yang berada di jalur probe refleksi (deteksi API opsional) adalah idiom yang dapat diterima; yang ditandai di laporan adalah yang menelan kegagalan fungsional.
- `onDisable` tanpa `cancelTasks`/`unregisterAll` eksplisit **bukan** bug — Bukkit/Paper otomatis membersihkan task & listener milik plugin saat disable (kecuali executor manual seperti `asyncExecutor` di Chat yang sebaiknya `awaitTermination`).
- Estimasi usaha (S/M/L) adalah perkiraan kasar untuk developer yang sudah familiar dengan codebase, belum termasuk testing & review.

---

*Laporan ini dibuat sebagai tahap riset sebelum implementasi. Setiap perbaikan disarankan dikerjakan per temuan (satu PR per temuan Critical/Major) dengan test regression menyertainya.*
