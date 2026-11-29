# Analisis Statis — ApexsionsCore

**Tanggal:** 2026-10-02 · **Metode:** read-only (baca file + grep, tanpa compile)
**Cakupan:** `Minecraft/plugins/ApexsionsCore/` — 250 file Java, ~46.998 baris total (`src/main` + `src/test`)

## Ringkasan

ApexsionsCore adalah "god plugin": satu modul menampung ~35 fitur (claim, bounty, caravan, kit, warp, grave, sleep, war, web bridge, dll). Struktur dasarnya sehat (repository async, Flyway, onDisable rapi), tetapi ada masalah nyata: **pajak claim berjalan di thread async sambil memanggil Bukkit API** (risiko race/corruption), **permission memakai 3 prefix berbeda** termasuk sisa rename lama (`kingdomcore.*`), **skema DB didefinisikan dua kali** (Flyway vs DDL inline), **1482 string pesan hardcode**, dead code terverifikasi, dan build ganda Maven+Gradle yang tidak sinkron. Test hampir tidak ada untuk modul kritis.

---

## 1. God Classes / Oversized

Format: file:baris — bukti — dampak — rekomendasi

- `claim/ClaimManager.java:1421` (41 field, method `processTaxCollectionCycle()` 133 baris di `:311`) — bukti: `wc -l` + field scan. Dampak: pajak, proteksi, teleport, ekonomi claim tercampur; perubahan berisiko tinggi. Rekomendasi: pecah jadi `ClaimService` (CRUD), `ClaimTaxService` (siklus pajak + `isTaxExempt`), `ClaimProtectionListener` (sudah ada sebagian — pindahkan logika proteksi ke sana), `ClaimTeleportService`.
- `ApexsionsCorePlugin.java:1032` (33+ field; ~60 jika hitung FQCN; method `registerCommands()` 346 baris di `:552`, `onEnable()` 287 baris di `:190`) — bukti: scan method. Dampak: god object sentral, merge conflict magnet, sulit di-test. Rekomendasi: ekstrak `ModuleRegistry`/`FeatureBootstrapper` per domain (claim, kit, warp, security…), dan `CommandRegistrar` untuk 346 baris registrasi command.
- `integration/web/WebBridgeService.java:990` (method `syncPlayerDataRecord()` 143 baris di `:682`) — bukti: scan method. Dampak: HTTP + parsing JSON + dispatch Bukkit tercampur. Rekomendasi: pecah jadi `WebBridgeHttpClient`, `DeliveryDispatcher`, `PlayerSyncService`.
- `gui/input/NativeDialogAdapter.java:968` — bukti: `wc -l`. Dampak: adapter dialog raksasa sulit dirawat. Rekomendasi: pecah per tipe input (text/confirm/selection) + `DialogSession` terpisah.
- `stack/MobStackManager.java:714`, `gui/admin/PlayerInspectorGUI.java:697` (`handleClick()` 261 baris di `:253`), `claim/ClaimCommand.java:670` (`onCommand()` 186 baris di `:49`), `claim/gui/ClaimGUI.java:611` (`open()` 192 baris di `:56`, `onInventoryClick()` 166 baris di `:428`), `sions/SionsTemporalService.java:608`, `command/AdminCommand.java:608` (`onCommand()` 171 baris di `:34`), `kit/KitAdminCreatorGUI.java:601`, `region/gui/XpGuideGUI.java:596` (`getCategoryEntries()` 232 baris di `:251`), `region/gui/LevelRewardsGUI.java:588`, `caravan/CaravanManager.java:578` — bukti: `wc -l` + scan method (total **35 method >80 baris**). Dampak: GUI `open()/buildGUI()/handleClick()` 120–330 baris per file = logika render + event handling tercampur, nyaris mustahil di-unit-test. Rekomendasi: pola umum untuk semua GUI — ekstrak `*LayoutBuilder` (slot/item) dari `*ClickHandler`; untuk command besar, gunakan subcommand dispatcher (`Map<String, SubCommand>`), contoh `ClaimCommand` sudah punya `handle*` privat yang tinggal didaftarkan ke map.
- `config/ConfigManager.java` 36 field, `database/DatabaseManager.java` (`createTables()` 168 baris di `:160`), `security/MovementSecurityListener.java` (`onPlayerMove()` 170 baris di `:98` — hot path per-tick per-pemain; setiap `if` tambahan di sini = biaya server-wide) — bukti: scan method/field. Rekomendasi: MovementSecurityListener → early-exit + pecah ke checker kecil (`FlyCheck`, `SpeedCheck`) dengan short-circuit; DatabaseManager → hapus DDL inline (lihat kategori 4).

## 2. Import Malas (fully-qualified inline)

243 kejadian `com.apexsions.*` di luar baris `import`/`package`, tersebar di 26 file:

- `ApexsionsCorePlugin.java` — **180 kejadian** (baris 66–182: semua deklarasi field memakai FQCN, cth `:66 private com.apexsions.core.region.gui.ConclaveNavigationGUI conclaveNavigationGUI;`; baris 236–294: semua `new com.apexsions.core.…` dan `registerEvents(new com.apexsions.core.…)`). Dampak: file 1032 baris jadi jauh lebih berisik; kemungkinan besar hasil generate/refactor setengah jalan. Rekomendasi: ganti semua dengan import biasa — tidak ada konflik nama yang membenarkan FQCN di sini.
- `integration/web/WebBridgeService.java` — 11 kejadian; `integration/EconomyBridge.java` — 6; `gui/admin/PlayerInspectorGUI.java` — 5; `bounty/BountyManager.java` — 5; `api/ApexsionsCoreAPI.java` — 4 (cth `:115`, `:120`, `:153`, `:170`); `api/ApexsionsCoreAPIImpl.java` — 5 (cth `:134`, `:199`, `:272`, `:346`); `command/SyncCommand.java` — 3; sisanya 1–2 per file (`KingdomCommand`, `AdminCommand`, `ClaimManager`, `CaravanGUI`, `PlaceholderApiHook`, `LuckPermsHook`, `CoreAdminSubGUI`, `AdminHubListener`, `KingdomInfoGUI`, `KingdomProfileGUI`, `RegionTeleportService`, `KitAdminCreatorGUI`, `BattlePassGivePassGUI`, `TpaRestrictionListener`, `KingdomBuffListener`, `PacketExploitListener`, `NoOpApexsionsCoreAPI`).
- Catatan: `Class.forName("com.apexsions.economy.api.…")` di `ApexsionsCoreAPIImpl.java:199` dan `BountyManager.java:285,304,322,342` adalah string literal refleksi (soft-dependency antar plugin) — wajar, bukan import malas, tapi sebaiknya dipusatkan jadi konstanta.

## 3. Dead Code (terverifikasi via grep seluruh `Minecraft/plugins/`)

- `ApexsionsCorePlugin.java:982` — `private void registerBattlePassEventListener()` tidak pernah dipanggil (private + nol referensi). Dampak: hook BattlePass→WebBridge mati total. Rekomendasi: hapus, atau panggil dari `onEnable()` jika fitur diinginkan.
- `ApexsionsCorePlugin.java:1010` — `private void applyDisableChannelLimit()` tidak pernah dipanggil. Dampak: selain mati, isinya hack `sun.misc.Unsafe` untuk men-patch `PluginMessageBridgeImpl.DISABLE_CHANNEL_LIMIT` — berisiko pecah di update Paper. Rekomendasi: hapus method; jika perlu, cukup `System.setProperty("paper.disableChannelLimit","true")` di dokumentasi startup.
- `api/event/KingdomWarStartEvent.java`, `KingdomWarEndEvent.java`, `PlayerGainXpEvent.java`, `PlayerLevelUpEvent.java` — class event publik yang **tidak pernah di-fire** (`new XEvent`/`callEvent` nol hasil di semua plugin). Dampak: API publik palsu; plugin lain yang listen tidak akan pernah menerima event. Rekomendasi: fire dari `WarManager`/`PlayerDataService`, atau hapus.
- `bounty/BountyRepository.java:192` — `public CompletableFuture<Map<String,Double>> loadTargetTotals(int)` tidak pernah dipanggil. Rekomendasi: hapus.
- `caravan/CaravanManager.java:478` — `public String getRemainingFormatted()` tidak pernah dipanggil. Rekomendasi: hapus.
- `claim/ClaimManager.java:274` — `isFallbackWalletAutoDebit()` tidak pernah dipanggil (field-nya dipakai langsung di `:311+`). Rekomendasi: hapus getter atau pakai konsisten.
- `ApexsionsCorePlugin.java:934-935` — `getWarManager()` dan `getKingdomWarManager()` mengembalikan field yang sama. Rekomendasi: sisakan satu.

## 4. Duplikasi

- **Skema DB ganda (risiko tertinggi):** `database/DatabaseManager.java:160` `createTables()` = 168 baris DDL string inline, dipakai sebagai fallback saat `flyway.migrate()` throw (`:155-156`) dan dipanggil juga di `:114,137`. Sementara `src/main/resources/db/migration/` punya V1–V7 (`V1__create_players.sql` … `V7__create_claim_tax_and_flags.sql`). Bukti: dua sumber kebenaran skema; DDL inline sudah menyimpang (cth `ALTER TABLE players ADD COLUMN claimed_rewards` manual di dalam try). Dampak: schema drift — migrasi baru di file SQL tidak tercermin di fallback, atau sebaliknya. Rekomendasi: hapus `createTables()`; fallback gagal migrasi = fail-fast dengan pesan jelas, bukan DDL bayangan.
- **Pesan "player-only" duplikat:** `"<red>Command ini hanya dapat dijalankan oleh pemain!"` / varian `"Perintah ini hanya dapat digunakan oleh pemain in-game."` muncul 7x di Core (`CrawlCommand`, `LayCommand`, `LinkCommand`, `RankCommand`, `RtpCommand`, `SitCommand`, `WarpCommand`, `KitsCommand`) dan juga di `ApexsionsCrates` + `ApexsionsCustomEnchants`. Rekomendasi: `CommandPreconditions.requirePlayer(sender)` di `util/`.
- **Pesan "pemain tidak ditemukan":** `deserialize("<red>❌ Pemain …` 10x, `deserialize("<red>Pemain '…` 10x. Rekomendasi: `PlayerResolver` sudah ada (`util/`, bahkan sudah ada test-nya) — pindahkan format pesan ke sana.
- **Prefix permission tidak konsisten (169 `hasPermission("…")` inline):** `apexsions.admin` 41x, `apexsionscore.admin` 25x, `apexsions.staff` 14x, dan sisa rename lama **`kingdomcore.admin` 8x, `kingdomcore.command.*` 5x**. Bukti: hitung unik. Dampak: admin yang diberi `apexsions.admin` bisa gagal mengakses fitur yang cek `apexsionscore.admin`/`kingdomcore.admin` — bug permission nyata. Rekomendasi: satu `Permissions` constants class + standarisasi satu prefix (`apexsions.`), hapus semua `kingdomcore.*`.
- **Pola GUI berulang:** 15+ GUI punya `buildGUI()/open()` 120–330 baris + `handleClick()` dengan switch slot manual (`MasterAdminGUI`, `PlayerManagerGUI`, `PlayerInspectorGUI`, `ClaimGUI`, `XpGuideGUI`, `LevelRewardsGUI`, …). Rekomendasi: mini-framework `GuiBuilder` (slot → Supplier<ItemStack>, slot → ClickAction) — pola ini sendiri sudah diisyaratkan oleh `NativeDialogAdapter`.
- **Lintas plugin:** `hasPermission("apexsions.admin")` hardcode di 9 plugin lain (`ApexsionsBattlepass`, `ApexsionsChat`, `ApexsionsCrates`, `ApexsionsCustomEnchants`, `ApexsionsEconomy`, `ApexsionsFishing`, …). Rekomendasi: ekspos konstanta permission via `ApexsionsCoreAPI` agar rename prefix tidak memecahkan 9 plugin.

## 5. Test Gaps

Hanya 7 file test untuk 250 file sumber (`claim/FreeholdClaimTest`, `container/ContainerSortTest`, `grave/GraveSystemTest`, `level/LevelFormulaTest`, `security/AntiCheatTest`, `sleep/SleepManagerTest`, `util/PlayerResolverTest`). Modul tanpa test sama sekali:

- `ClaimManager` — siklus pajak (`processTaxCollectionCycle`, 133 baris, async!) tanpa test. Kasus uji: klaim overdue → grace period → unclaim; freehold exempt; fallback wallet debit; exempt list.
- `BountyManager` — payout bounty = uang pemain; tanpa test. Kasus: place → claim → deactivate; anti self-claim/same-kingdom (`blockSameKingdom`, `sameIp`); leaderboard kosong.
- `DatabaseManager` + migrasi V1–V7 — tanpa test. Kasus: migrasi fresh (H2/SQLite) berhasil; fallback path; shutdown pool.
- `ConfigManager` — 36 field config, defaults tidak di-test. Kasus: tiap getter tanpa file config mengembalikan default non-null.
- `WebBridgeService.pollDeliveries` — parsing JSON + split `;`/newline + dispatch command; tanpa test. Kasus: payload jahat (`command` berisi `op <user>`), status DELIVERED/FAILED.
- `KitManager.saveCooldownsAsync` / `GraveManager` shutdown persist — data-loss path tanpa test.
- Semua `*Command.onCommand` — validasi argumen/permission tanpa test (MockBukkit tersedia via mockito di scope test — belum dipakai).

## 6. Error Handling Buruk

- `cache/PlayerCache.java:22-23` — `catch (Throwable ignored) {}` **kosong total** (menelan kegagalan preload Caffeine tanpa jejak).
- `bounty/BountyManager.java:307,325,346,367,381` — lima `catch (Throwable ignored)` beruntun (refleksi API ekonomi; komentar "fall through to Vault" hanya di satu). Dampak: jika refleksi gagal diam-diam, bounty payout jatuh ke Vault tanpa log — sulit debug kehilangan uang.
- `cache/PlayerCache.java:44,59`, `caravan/CaravanManager.java:109`, `claim/ClaimChunk.java:345,387,391`, `ApexsionsCorePlugin.java:993,1031` (di method dead code) — `catch (… ignored)` tanpa logging.
- `ApexsionsCorePlugin.java:221`, `bounty/BountyManager.java:290`, `cache/PlayerCache.java:41,56` — `catch (Throwable t)` terlalu luas (menelan `Error`/`OutOfMemoryError`).
- `integration/web/WebBridgeService.java:304-308` — `catch (Throwable t)` per sub-command hanya log `t.getMessage()` (tanpa stack trace) — delivery gagal sulit didiagnosis.
- Positif: tidak ditemukan `printStackTrace()` / `System.out.println` / `System.err` di `src/main` — logging konsisten via `getLogger()`.

## 7. Bug Potensial Khas Bukkit/Paper

- **`claim/ClaimManager.java:162` + `:311-440` — BUKTI KUAT async misuse:** `Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::processTaxCollectionCycle, …)` menjalankan `processTaxCollectionCycle()` di thread pool, tetapi badannya memanggil `Bukkit.getOfflinePlayer(ownerId)` (`:341,371`), `plugin.getVaultHook().has/withdraw(...)` (`:375-377`), dan **`owner.sendMessage(…)` (`:390`)** dari thread async. Dampak: `Player.sendMessage` dari luar main thread = race condition / `ConcurrentModificationException` pada chat pipeline; Vault `has/withdraw` belum tentu thread-safe tergantung provider ekonomi. Rekomendasi: lakukan kalkulasi di async, lalu bungkus semua interaksi pemain/ekonomi dalam `Bukkit.getScheduler().runTask(...)` (pola ini sudah dipakai benar di `BountyManager.sendHunterLeaderboard` `:398-401` dan `SionsTemporalService` `:357`).
- **`war/WarManager.java` tidak pernah di-stop:** `ApexsionsCorePlugin.onDisable()` (`:479-536`) memanggil shutdown untuk sions/vanish/webbridge/rank/cosmetics/kingdomBuff/kit/pose/playerData/grave/mobStack/itemStack/caravan/database — tetapi **tidak ada `warManager.stopWar()`**. `warTimerTask` memang auto-cancel oleh Bukkit, namun pemain tidak menerima broadcast/suara "perang berakhir" dan state `warActive` hilang diam-diam saat reload. Rekomendasi: tambah `if (warManager != null && warManager.isWarActive()) warManager.stopWar();`.
- Tidak ada `HandlerList.unregisterAll(this)` / `getScheduler().cancelTasks(this)` eksplisit di `onDisable` — **acceptable** karena Bukkit otomatis membatalkan task & unregister listener milik plugin yang disable; tidak dilaporkan sebagai bug.
- `SionsTemporalService.java:334` — `runTaskAsynchronously` hanya untuk I/O file (GZIP) lalu callback via `runTask` (`:357`) — pola benar, bukan temuan.
- `teleportAsync(...).thenAccept(...)` di `ClaimManager:1227`, `CaravanCommand:117`, `DeathCoordsCommand:110`, `LobbyCommand:44`, `KingdomRtpService:316`, `RegionTeleportService:35` — callback `thenAccept` dari `teleportAsync` berjalan di thread yang menyelesaikan future (bisa async); isinya `player.sendMessage`/`playSound` — Paper mendokumentasikan `teleportAsync` callback boleh menyentuh player, risiko rendah, tapi idealnya tetap bungkus `runTask` untuk konsistensi.
- Null-safety: spot-check `ChatFormatter.java:39-44` dan `ClaimManager.java:216-223` — `Optional.get()` sudah dijaga `isPresent()`. Tidak ditemukan `.get()` tanpa guard pada sampel. `ConfigManager` memakai `contains()` + default untuk pesan sleep (`:381-392`) — pola baik.

## 8. Magic Values

- **1482** pemanggilan `mm.deserialize("…")` / `miniMessage.deserialize("…")` inline — pesan user-facing tersebar di seluruh codebase, tidak ada `messages.yml`/lang service yang dipakai konsisten (hanya sleep yang lewat `ConfigManager`). Contoh prefix `<gold><bold>Apexsions</bold> <dark_gray>»</dark_gray>` di-hardcode di `config/ConfigManager.java:385,392`. Dampak: rebrand/ganti bahasa = edit 1482 titik. Rekomendasi: `MessageService` + `messages.properties`/`messages.yml`.
- **Permission string inline** 169x, 3 prefix (lihat kategori 4) — seharusnya konstanta.
- **Angka waktu inline:** `86400`, `3600` di logika cooldown; `20L * 60L` / `* 60L * 20L` konversi tick berserakan (`ClaimManager:161-162`, `SionsTemporalService:75,278`, `WarManager:93`). Rekomendasi: `TimeUnit` + konstanta bernama (`TAX_CHECK_INTERVAL_TICKS`).
- **Nama thread stale:** `database/DatabaseManager.java:35` thread pool bernama `"KingdomCore-DB-Async"` — sisa rename proyek; bikin bingung saat baca thread dump. Rekomendasi: `"ApexsionsCore-DB"`.
- Kunci config string (`"sleep.clear-weather-on-morning"`, `"sions-temporal.enabled"`, …) — terpusat di `ConfigManager`, pola ini sudah benar; tinggal tambah validasi rentang nilai.

## 9. Build Files

- **Dua sistem build yang tidak sinkron:** `pom.xml` (Maven + shade) dan `build.gradle` (Gradle + shadow) sama-sama di-maintain.
  - `build.gradle` memakai group basi **`com.yourserver.apexsionscore`** (pom: `com.apexsions.core`) — sisa template.
  - Relokasi shadow berbeda: Gradle → `com.yourserver.apexsionscore.libs.*`, Maven → `com.apexsions.core.libs.*`. Dua pipeline menghasilkan package lib berbeda.
  - `build.gradle` **kehilangan dependensi** yang ada di pom: `de.bluecolored:bluemap-api:2.7.3` dan `net.citizensnpcs:citizens-main:2.0.35-SNAPSHOT` (keduanya `provided`) — build via Gradle akan gagal compile modul `integration/BlueMapConfigParser` & caravan NPC.
  - `build.gradle` juga kehilangan repo `bluecolored` & `citizens-repo`.
- **Scope:** Paper API `provided`/`compileOnly` — benar. LuckPerms/Vault/PlaceholderAPI/EssentialsX `provided` — benar.
- **Bloat:** `postgresql` + `sqlite-jdbc` + `h2` semuanya compile-scope dan di-shade ke jar — tiga driver DB dalam satu jar; pastikan ketiganya memang didukung runtime, kalau tidak, kecilkan.
- `maven-compiler-plugin` mendefinisikan `<release>21</release>` sementara properties juga set `maven.compiler.release=21` — redundan, tidak berbahaya.
- **Artefak di repo:** `ApexsionsCore-1.0.0.jar` ter-commit di direktori plugin — seharusnya di `.gitignore`, bukan version control.
- Perbandingan cepat: pola duanya build file ganda juga perlu dicek di plugin lain sebelum menyeragamkan (di luar cakupan file ini).

---

## Skor Kesehatan Kode: **5/10**

Satu kalimat: fondasi arsitekturnya masuk akal (async DB, Flyway, onDisable yang rapi, tanpa `System.out`), tetapi plugin ini menderita "god plugin syndrome" — 47 ribu baris tanpa batas modul yang jelas, permission berantakan tiga prefix, skema DB ganda, dan satu bug threading nyata di siklus pajak — sehingga skor tertahan di tengah: bekerja, tapi mahal dan berisiko untuk diubah.
