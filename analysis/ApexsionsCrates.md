# Analisis Statis — ApexsionsCrates

- **Tanggal:** 2026-10-02 (read-only, tidak compile)
- **Ukuran:** 197 file Java, **20.982 baris** kode di `src/main` (tidak ada `src/test`)
- **Stack:** Paper 1.21.4 API, Java 21, NightCore 2.16.4 (`NightPlugin`), ProtocolLib/packetevents untuk hologram paket

## Ringkasan

Plugin ini matang secara arsitektur (NightCore managers, registry, API publik untuk addon, dialog editor), tetapi punya **masalah thread-safety serius**: tiga manager menjalankan Bukkit API dari async thread (`addAsyncTask`), termasuk spawn partikel dan baca world/chunk — ini risiko crash/CME nyata, bukan sekadar gaya kode. Ditambah: 2 god class >790 baris, dead code (menu lama tak terpakai), duplikasi lintas-plugin besar (`PlayerResolver` disalin ke 8 plugin), 12× `printStackTrace()`, banyak `catch (… ignored) {}`, 0 test, dan `pom.xml` memakai `system` scope + groupId inkonsisten.

**Skor kesehatan kode: 5/10** — fitur lengkap dan lifecycle opening sudah benar, tapi bug thread-safety async dan tidak adanya test menahan skor.

---

## 1. God classes / oversized

- `crate/impl/Crate.java:946 baris` — **Bukti:** ~30 field (baris 62–101), ~123 method, method `load(FileConfig)` ~133 baris (baris 124–257) berisi migrasi config multi-versi. **Dampak:** class mencampur model data + I/O config + migrasi + preview + hologram + efek + permission. Perubahan kecil berisiko merembet. **Rekomendasi:** pecah jadi `Crate` (model murni), `CrateConfigIO` (load/save), `CrateMigration` (blok `_dataver`/backup), `CrateDisplay` (hologram/efek/preview settings).
- `crate/CrateManager.java:794 baris` — **Bukti:** registry crate + rarity + block-link + opening + efek + shop hooks dalam satu manager; `openCrate()` ~71 baris. **Dampak:** sulit di-test, tanggung jawab ganda. **Rekomendasi:** pecah jadi `CrateRegistry` (map load/save), `RarityManager`, `CrateOpeningService` (open/preview), sisakan orkestrasi di manager.
- `command/BaseCommands.java:526 baris`, `load()` ~148 baris (baris 40–188) — **Bukti:** satu method membangun seluruh pohon command literal. **Dampak:** rawan konflik merge, susah dibaca. **Rekomendasi:** ekstraksi per cabang seperti pola `buildKeyManage()` yang sudah ada (mis. `buildCrateBranch()`, `buildKeyBranch()`, `buildAdminBranch()`).
- `opening/OpeningUtils.java:458 baris` — **Bukti:** `setupEnclosing()` ~107 baris, `setupStorm()` ~103 baris, pola `Map<String,WeightedItem<NightItem>>` + `SpinnerBuilder.animationBuilder()` berulang. **Dampak:** lihat kategori 4 (duplikasi). **Rekomendasi:** helper `animationFrames(Material...)` / builder generik untuk frame animasi.
- `editor/crate/CrateOptionsMenu.java:415 baris`, `onPrepare()` ~217 baris — **Bukti:** satu method membangun semua tombol editor. **Dampak:** editor sulit diperluas. **Rekomendasi:** ekstraksi builder per seksi (item, preview, opening, hologram, effect, milestones).

## 2. Import malas (fully-qualified inline)

Semua di bawah ini bisa jadi `import` biasa:

- `CratesPlugin.java:156` — `new com.apexsions.crates.command.ApexsionsCratesCommand(this, node, aliases)` → import `ApexsionsCratesCommand`.
- `command/BaseCommands.java:176` — `this.plugin instanceof com.apexsions.crates.ApexsionsCratesPlugin apexCrates` → import.
- `command/BaseCommands.java:177` — `new com.apexsions.crates.shop.gui.CrateKeyShopGUI(apexCrates, player)` → import.
- `dialog/generic/GenericNameDialog.java:76` — `com.apexsions.crates.util.CrateUtils.applyDisplayName(meta, name)` → import `CrateUtils`.
- `integration/ApexsionsIntegrationListener.java:29,30` — `com.apexsions.core.ApexsionsCorePlugin.getInstance()` (2×) → import.
- `shop/CrateKeyShopManager.java:169,213` — `bp instanceof com.apexsions.battlepass.ApexsionsBattlepass abp` (2×) → import.
- `crate/cost/entry/impl/EcoCostEntry.java:62` — `com.apexsions.economy.currency.Currency apexCurr` → import `Currency`.
- `crate/cost/type/impl/EcoCostType.java:46,58,68` — `com.apexsions.economy.api.ApexsionsEconomyProvider` (3×) → import.
- `crate/reward/impl/CommandReward.java:91,97` — `com.apexsions.economy.api.ApexsionsEconomyProvider` (2×) → import.
- `dialog/cost/CurrencyCostOptionsDialog.java:69,70` — `com.apexsions.economy.api.ApexsionsEconomyProvider` + `com.apexsions.economy.currency.Currency` → import keduanya.

**Dampak:** rendah (readability), tapi 14 kejadian menunjukkan pola; sebagian terjadi karena menghindari tabrakan nama dengan class lokal — kalau itu alasannya, beri komentar. **Rekomendasi:** pindahkan semua ke import; jalankan `mvn organize-imports`/IDE cleanup.

## 3. Dead code (terverifikasi via grep seluruh `~/workspace/apexsions/Minecraft/plugins/`)

- `menu/MenuManager.java` (~70 baris) — **Bukti:** tidak pernah di-instantiate; satu-satunya referensi adalah baris komentar `CratesPlugin.java:129` (`//if (this.menuManager != null) this.menuManager.shutdown();`). Juga `CratesAPI.java:65-66` hanya komentar. **Dampak:** kode mati + kebingungan arsitektur (ada dua sistem menu). **Rekomendasi:** hapus file + `menu/impl/CratesMenu.java` + komentar terkait.
- `menu/impl/CratesMenu.java` (~120 baris, `@Deprecated`) — **Bukti:** hanya direferensikan `MenuManager`. **Rekomendasi:** hapus bersama MenuManager.
- `util/CrateUtils.java:159` `createID(String)` — **Bukti:** 0 referensi di seluruh repo (bahkan internal tidak dipakai; `parseComponent` dipakai internal baris 127,137 jadi bukan dead). **Rekomendasi:** hapus, atau pindahkan ke API util bila memang untuk addon eksternal.
- `opening/inventory/InventoryOpening.java:145-147` — **Bukti:** blok `System.out.println` yang dikomentari (debug sisa). **Rekomendasi:** hapus.
- Catatan (bukan dead, by-design): method publik `CratesAPI` (`getCrateManager()`, dll.) tidak dipakai internal — itu API untuk addon eksternal, biarkan.

## 4. Duplikasi

- **Lintas plugin (besar):** `util/PlayerResolver.java` disalin ke **8 plugin** (Battlepass, Chat, Core, Crates, CustomEnchants, Economy, Fishing, Media) — total **1.460 baris**, dan versinya sudah *divergen* (155 vs 201 vs 237 baris; Core punya fitur floodgate/tab-completion yang tidak ada di versi Crates). **Dampak:** bug fix di satu copy tidak menjalar; perilaku tab-completion tidak konsisten antar plugin. **Rekomendasi:** pindahkan implementasi kanonis ke `ApexsionsCore` (dependensi yang sudah ada), hapus 7 copy, pertahankan satu versi.
- **Lintas plugin (sedang):** `ChatInputManager` (Battlepass+Economy), `ItemSerializer` (Battlepass+Economy), `ColorUtil` (Battlepass+Economy+Core/kit+CustomEnchants/items). **Rekomendasi:** sama — konsolidasi ke ApexsionsCore.
- **Dalam plugin:** `OpeningUtils.setupEnclosing()` / `setupStorm()` / `setupMystery()` / `setupRoulette()` — **Bukti:** masing-masing membangun `Map<String, WeightedItem<NightItem>>` per frame via `getWeighted(Material.X, 100D)` lalu `SpinnerBuilder.animationBuilder()`, ~80–100 baris per method dengan struktur identik. **Rekomendasi:** ekstraksi `private static Map<String,WeightedItem<NightItem>> frames(Object... materialPairs)` + builder generik `animationProvider(...)`.
- **Dalam plugin (perlu verifikasi ringan):** menu editor `CrateOptionsMenu` / `RewardOptionsMenu` / `RewardListMenu` / `KeyOptionsMenu` berbagi pola tombol inspect/toggle — kandidat template method di base class editor.

## 5. Test gaps

- **Bukti:** `src/test` tidak ada sama sekali — 0 test untuk 20.982 baris.
- **Prioritas tertinggi + kasus uji yang disarankan:**
  1. `Crate.load()`/migrasi config (`crate/impl/Crate.java:124+`) — uji migrasi `_dataver`, rename key lama (`Item`→`ItemProvider`, `Preview_Config`→`Preview.*`), backup file `.backup535`. Murni file I/O, mudah di-test dengan JUnit + temp dir.
  2. `CrateManager` rarity logic — `getMostCommonRarity()`, `removeRarity()` fallback (lihat bug kategori 7: hapus rarity terakhir → `NoSuchElementException`).
  3. `util/pos/WorldPos` — `serialize()`/`deserialize()` round-trip, input malformed (`split.length < 4`).
  4. `crate/reward/RewardFactory` — pemilihan reward by weight/rarity (deterministik dengan seed).
  5. `util/PlayerResolver` — partial match, prefix Bedrock `.`, offline lookup aman.
  6. `crate/cost/*` — `EcoCostEntry`/`KeyCostEntry` math (canAfford/withdraw) dengan mock economy.
- **Rekomendasi:** mulai dengan JUnit 5 + Mockito untuk 5 class di atas; target awal 40–60 test menutup logika murni tanpa server.

## 6. Error handling buruk

`printStackTrace()` (12 kejadian — seharusnya via `plugin.getLogger()`/`plugin.error()`):
- `CrateLogger.java:55`, `crate/CrateManager.java:212,426`, `crate/cost/Cost.java:54`, `crate/impl/Crate.java:138`, `data/DataHandler.java:80,94,134`, `data/DataQueries.java:39,56`, `key/KeyManager.java:82,125`

Exception ditelan diam-diam (`catch (… ignored) {}`):
- `command/ApexsionsCratesCommand.java:244` — `catch (Exception ignored) {}` di `tabComplete` fallback; minimal log di level FINE.
- `crate/reward/impl/CommandReward.java:99` — `catch (Exception ignored) {}` saat parse `ecoadmin give`; kalau parse gagal, command dijalankan mentah via console — **perilaku fallback berbahaya**, log warning + skip.
- `shop/CrateKeyShopManager.java:154,179` — `catch (Exception ignored) {}`; baris 173 — `catch (Throwable ignored) {}` (menelan Error juga).
- `util/CrateUtils.java:90` — `catch (Exception ignored) {}`; baris 130,142 — `catch (Throwable ignored) {}`.
- `integration/ApexsionsIntegrationListener.java:48,58,74,79` — 4× `catch (Exception ignored) {}` di integrasi combat-tag; kegagalan integrasi jadi tak terlihat.
- `shop/KeyShopEntry.java:95` — `catch (NumberFormatException ignored) {}` (harga config invalid diam-diam jadi default).

**Dampak:** sedang–tinggi — 12 stack trace tak terstruktur + belasan exception hilang menyulitkan debugging produksi. **Rekomendasi:** ganti `printStackTrace()` → `plugin.getLogger().log(Level.WARNING, msg, ex)`; untuk catch-swallow tambahkan `plugin.debug(...)`/warning; `catch (Throwable)` → persempit ke `Exception`.

## 7. Bug potensial khas Bukkit/Paper

**Kritis — Bukkit API dari async thread:**
- `crate/CrateManager.java:103` — `this.addAsyncTask(this::playCrateEffects, 1L)` menjalankan tiap tick di **async thread**, dan `playCrateEffects()` (baris 771–789) memanggil: `Bukkit.getServer().getOnlinePlayers()` (`util/CrateUtils.java:38`), `player.getLocation()`/`distance()` (`CrateUtils.java:44-49`), `worldPos.isChunkLoaded()`/`toLocation()` (`util/pos/WorldPos.java`), dan `UniParticle.play(player, …)` di semua `crate/effect/impl/*.java` (spawn partikel). **Dampak:** akses world/entity/chunk off-thread = race condition, CME, potensi crash/corrupt chunk. **Rekomendasi:** jadikan sync task (`addTask`), atau pisahkan: baca data di sync → kirim paket partikel saja di async.
- `hologram/HologramManager.java:44` — `this.addAsyncTask(this::tickHolograms, …)` → `render()` (baris 150–198) memanggil `blockPosition.getWorld()`, `toBlock()`, `block.getBoundingBox()`, `world.getPlayers()`, `CrateUtils.isInEffectRange()` (baca `player.getLocation()`) dari async. Paket hologram-nya sendiri (ProtocolLib/packetevents) aman, tapi **pembacaan block/world/player tidak**. **Dampak:** sama — race/CME. **Rekomendasi:** tick di sync thread, atau snapshot lokasi di sync lalu kirim paket di async.
- `hologram/HologramManager.java:30,36` — `displayMap` adalah `HashMap` biasa yang dibaca/ditulis dari async `tickHolograms` **dan** handler sync (`discard()`, `toggleBlockHologram()`, `onShutdown()` baris 50–51). **Dampak:** race HashMap → infinite loop/CME. **Rekomendasi:** ganti `ConcurrentHashMap`.
- `key/KeyManager.java:43,54` — `keyByIdMap` = `HashMap`, diiterasi `saveKeys()` di **async** (baris 54) sementara `loadKeys()`/`removeKey()` memutasinya di main thread. **Dampak:** `ConcurrentModificationException` periodik. **Rekomendasi:** `ConcurrentHashMap` (seperti `DataManager` yang sudah benar di baris 31–32).
- `crate/CrateManager.java:83-84,104` — pola sama: `crateByIdMap`/`rarityByIdMap` = `HashMap` + `addAsyncTask(this::saveCrates, …)`. **Rekomendasi:** `ConcurrentHashMap`.
- `key/CrateKey.java:35,72-75,100` & `crate/impl/Crate.java:101` — flag `dirty` boolean biasa: `saveIfDirty()` set `false` di async, setter set `true` di main → *lost update* (perubahan bisa tidak tersimpan). **Rekomendasi:** `AtomicBoolean`/`volatile` atau sinkronkan save.

**Bug logika nyata:**
- `crate/CrateManager.java:287-288,296-308` — `getMostCommonRarity()` memakai `.orElseThrow()`; `removeRarity()` memanggilnya **setelah** menghapus — menghapus rarity terakhir → `NoSuchElementException` (crash saat admin hapus rarity satu-satunya). **Rekomendasi:** kembalikan `Optional<Rarity>` / null-check + pesan error ke admin.
- `crate/CrateManager.java:196`, `key/KeyManager.java:69` — `Strings.varStyle(…).orElseThrow()` dengan komentar `// TODO Handle` — nama file tak valid → crash saat load. **Rekomendasi:** log warning + skip file.

**Sudah benar (tidak perlu diubah):**
- Animasi opening: `OpeningManager.java:45` memakai sync `addTask(this::tickOpenings, 1L)`; `onShutdown()` (baris 48–53) menghentikan semua opening; `InventoryOpening.onStop()` (baris 102–110) menutup inventory pemain. Listener via NightCore `addListener` di-unregister oleh framework. Tidak ada scheduler yang bocor di `disable()`.

## 8. Magic values

- `"rupiah"` hardcode di 6 lokasi: `crate/cost/type/impl/EcoCostType.java:58,68`, `crate/cost/entry/impl/EcoCostEntry.java:103`, `dialog/cost/CurrencyCostOptionsDialog.java:80`, `dialog/reward/CurrencyRewardDialog.java:79,86,155`. **Dampak:** ganti mata uang default = edit 6 file. **Rekomendasi:** konstanta `EconomyConstants.DEFAULT_CURRENCY_ID` atau ambil dari `ApexsionsEconomyProvider`.
- `crate/impl/Crate.java:130-133` — `"_dataver"`, `600`, `"/backups"`, `".backup535"` inline di logika migrasi. **Rekomendasi:** konstanta `MIGRATION_VERSION`, `BACKUP_SUFFIX`.
- `opening/OpeningUtils.java` — `setWinSlots(new int[]{22})`, `{49}`, `MenuType.GENERIC_9X5/9X6`, weight `100D` berulang. **Dampak:** sedang — provider bawaan memang code-defined, tapi slot dan weight sebaiknya named constant per provider.
- Sudah baik: `CrateUtils.REWARD_ITEMS_LIMIT = 27`, seluruh `ConfigValue` dengan default di `config/Config.java`.

## 9. Build files (`pom.xml`)

- **`system` scope untuk dependensi antar-plugin** (ApexsionsCore/Economy/Shop/Battlepass via `${project.basedir}/../X/target/X-1.0.0.jar`). **Dampak:** build tidak reproducible/portabel — gagal di CI atau mesin lain tanpa `target/` tetangga; `system` scope deprecated. **Rekomendasi:** jadikan modul Maven reactor di parent pom monorepo, atau publish ke repo internal dan pakai scope `provided`.
- **groupId inkonsisten dalam satu pom:** `com.apexsions.core:ApexsionsCore` vs `com.apex:ApexsionsEconomy`, `com.apex:ApexsionsShop`, `com.apex:ApexsionsBattlepass`. **Rekomendasi:** samakan ke `com.apexsions.*`.
- **Versi paper-api hardcode** `1.21.4-R0.1-SNAPSHOT` sementara plugin lain (CustomEnchants, Fishing, Shop, Media) memakai properti `${paper.api.version}`/`${paper.version}`. **Rekomendasi:** parent pom dengan `<properties>` versi terpusat untuk seluruh 9 plugin.
- Repository `spigot-repo` (snapshots) tidak diperlukan untuk paper-api (sudah ada `papermc` repo) — hapus untuk mempercepat resolusi.
- `<defaultGoal>clean package</defaultGoal>` tidak lazim tapi tidak merusak.
- Konsisten positif: `placeholderapi 2.11.6` dan paper `1.21.4` sama di semua plugin yang hardcode; semua scope `provided` sudah benar.

---

## Skor: 5/10

Arsitektur dan lifecycle (NightCore managers, registry, API addon, shutdown opening) rapi, tetapi tiga async-task menyentuh Bukkit API secara tidak aman, tidak ada satu pun test untuk 21 ribu baris kode, dan duplikasi lintas-plugin sudah divergen — kombinasi yang membuat bug produksi sulit dilacak dan perbaikan sulit menyebar.
