# Analisis Kode Statis — ApexsionsShop

**Tanggal:** 2026-10-02 · **Metode:** read-only (baca file + grep, tanpa compile)
**Cakupan:** `Minecraft/plugins/ApexsionsShop/` — 48 file Java, ±4.797 baris (`src/main`), 4 file test (`src/test`)

## Ringkasan

Plugin ini terstruktur cukup rapi: tanggung jawab terpisah per service (harga, supply, event, kontrak, sync web), semua `BukkitTask` berulang di-cancel di `onDisable`, dan tidak ada file >600 baris. Namun ada **tiga masalah serius**: (1) **API key live ter-commit di repo** (`config.yml` + default di kode), (2) **25 lookup pesan `messages.*` yang selalu gagal** karena `config.yml` tidak punya section `messages` — pesan kustom di `messages.yml` tidak pernah dipakai, (3) **risiko kehilangan item** di 3 jalur penjualan: item dihapus dari inventori dulu, lalu `deposit()` yang return-nya diabaikan — kalau economy backend gagal, item lenyap. Ditambah race pada save YAML async, duplikasi logic, dan test yang hanya menyentuh POJO.

---

## 1. God Classes / Oversized

Tidak ada file >600 baris (terbesar: `TradeContractService.java` 343 baris) dan tidak ada class dengan >20 field. Tetapi ada **method >80 baris** — semuanya GUI `initialize()` plus satu setup data:

| Lokasi | Method | Baris | Rekomendasi pemecahan |
|---|---|---|---|
| `gui/MarketTrendsMenu.java:36` | `initialize()` | ±156 | Pecah jadi `buildHeader()`, `buildEventCard()`, `buildTrendRows()`, `buildNavigation()` |
| `gui/QuantitySelectMenu.java:35` | `initialize()` | ±121 | Pecah jadi `buildPreviewCard()`, `buildBuyButtons()`, `buildSellButtons()`, `buildNavigation()` |
| `gui/CategoryShopMenu.java:50` | `initialize()` | ±109 | Pecah jadi `buildCategoryHeader()`, `buildItemGrid(page)`, `buildPagination()` |
| `gui/ShopMainMenu.java:32` | `initialize()` | ±102 | Pecah per section: `buildKingdomCards()`, `buildUtilityButtons()`, `buildNavigation()` |
| `gui/TradeContractsMenu.java:27` | `initialize()` | ±96 | Pecah jadi `buildHeader()`, `buildContractList()`, `buildFooter()` |
| `contract/TradeContractService.java:64` | `setupDefaultContracts()` | 90 | **Pindahkan seluruh daftar kontrak ke config** (`contracts.yml`); method ini cukup `loadContractsFromConfig()`. Ini juga menyelesaikan magic values kategori 8. |

Pola umum: tiap `initialize()` membangun 4–5 section GUI berurutan. Rekomendasi konkret: ekstrak tiap section jadi private method `buildXxx()` 15–30 baris, dan pindahkan pembuatan tombol beli/jual yang berulang ke builder helper di `gui/core/` (mis. `ShopButtonFactory.buyButton(...)`).

## 2. Import Malas (fully-qualified inline)

Ditemukan **19 kejadian** penulisan FQCN inline padahal bisa di-import:

- `ApexsionsShop.java:34, 44, 53, 82, 88, 117, 141, 161, 169, 267, 272` — `com.apexsions.shop.config.ConfigManager` (4×), `com.apexsions.shop.sync.WebMarketSyncService` (3×), `com.apexsions.shop.api.ApexsionsShopProvider` (2×), `com.apexsions.shop.integration.ShopPlaceholderExpansion`, `com.apexsions.shop.gui.TradeContractsMenu`, `com.apexsions.shop.gui.MarketTrendsMenu`. — **Dampak:** readability turun, file main class terlihat berantakan. **Rekomendasi:** tambahkan 6 import biasa; tidak ada konflik nama.
- `api/ApexsionsShopAPIImpl.java:78, 83` — `com.apexsions.shop.gui.TradeContractsMenu`, `com.apexsions.shop.gui.MarketTrendsMenu`.
- `command/ShopCommand.java:47, 52, 74` — `com.apexsions.shop.gui.TradeContractsMenu`, `com.apexsions.shop.gui.MarketTrendsMenu`, `com.apexsions.shop.gui.AdminKingdomShopSelectorGUI`.
- `dynamic/DynamicPriceCalculator.java:68, 118` — `com.apexsions.shop.category.ShopCategory` (2×).
- `gui/QuantitySelectMenu.java:193, 241` — `org.bukkit.Bukkit` + `com.apexsions.shop.api.event.KingdomTaxCollectEvent` (2× tiap baris).
- `gui/SellGuiMenu.java:184` — `org.bukkit.Bukkit` + `com.apexsions.shop.api.event.KingdomTaxCollectEvent`.
- `gui/ShopMainMenu.java:132` — `com.apexsions.shop.gui.navigation.CloseButton`.
- `integration/KingdomCoreHook.java:45` (`org.bukkit.Location` di signature `getKingdomAtLocation`), `:69` (`com.apexsions.core.level.xp.XpSource.SHOP_TRANSACTION`).

**Rekomendasi:** ganti semua dengan import normal. Tidak ada satupun yang berisiko tabrakan nama.

## 3. Dead Code (terverifikasi via grep ke seluruh `Minecraft/plugins/`)

| Lokasi | Simbol | Bukti tidak dipakai |
|---|---|---|
| `dynamic/SupplyScannerService.java:73-74` | `recordSale(Material, int)` overload | Tidak ada caller; semua pemanggil memakai versi 3-arg |
| `dynamic/SupplyScannerService.java:87-88` | `recordPurchase(Material, int)` overload | Tidak ada caller |
| `dynamic/SupplyScannerService.java:97` | `getSupplySellMultiplier(ShopItem, Player, int)` | Tidak ada caller |
| `dynamic/SupplyScannerService.java:104-106` | `getSupplySellMultiplier(ShopItem)` | Tidak ada caller |
| `dynamic/SupplyScannerService.java:238-244` | `getRecentMarketVolume(...)` (2 overload) | Tidak ada caller |
| `dynamic/SupplyScannerService.java:249-279` | `countNearbyChestStock(...)` | Tidak ada caller (±30 baris scan chest mati) |
| `integration/KingdomCoreHook.java:59` | `isCoreAvailable()` | Tidak ada caller |
| `config/ConfigManager.java:66-68` | `getMainConfig()` | Tidak dipakai di plugin ini (hanya class lain bernama sama di ApexsionsChat) |
| `config/ConfigManager.java:93-95` | `getRawMessage(...)` | Tidak ada caller |
| `dynamic/TaxService.java:27-33` | `calculateTaxAmount(...)` (2 overload) | Tidak ada caller |
| `ApexsionsShop.java:164-166` | `getMarketBroadcastService()` | Tidak ada caller |
| `resources/config.yml` | key `economy.sell-ratio: 0.20` | Tidak ada kode yang membaca `economy.sell-ratio`; `ShopItem` hardcode `0.20` di konstruktor |
| `dynamic/DynamicPriceCalculator.java` | konstruktor `PriceResult` 10-param (backward-compat) | Hanya dipakai test; tidak ada caller di `src/main` |

**Rekomendasi:** hapus semuanya kecuali konstruktor `PriceResult` 10-param (pertahankan untuk kompatibilitas API eksternal, atau tandai `@Deprecated`). `countNearbyChestStock` adalah kandidat terbesar (±30 baris + import `BlockState/Chest/Location` yang bisa ikut dibersihkan).

## 4. Duplikasi

**a) Blok setoran pajak kerajaan — 3 salinan identik (±4 baris tiap salinan).**
- `gui/QuantitySelectMenu.java:191-194` dan `:239-242` — `if (result.taxAmount() > 0 && !kingdomKey.equalsIgnoreCase("NONE")) { depositKingdomTreasury(...); callEvent(new KingdomTaxCollectEvent(...)); }`
- `gui/SellGuiMenu.java:182-185` — varian `totalTax`.
- **Dampak:** perubahan aturan pajak (mis. syarat kingdom) harus diedit 3 tempat; sudah terbukti divergen (SellGuiMenu menambah null-check yang dua lainnya tidak punya).
- **Rekomendasi:** ekstrak ke `EconomyHook.settleKingdomTax(Player player, String kingdomKey, double taxAmount)` dan panggil dari ketiga tempat.

**b) `getFormattedRemainingTime()` — 2 salinan hampir identik (±12 baris).**
- `contract/TradeContractService.java:274-285` dan `dynamic/event/MarketEventService.java:112-122` (format `%02dj %02dm %02dd`, logika jam/menit/detik sama persis).
- **Rekomendasi:** pindahkan ke `util/TimeUtil.formatDurationHMS(long totalSeconds)`.

**c) Loop broadcast ke semua pemain — 3 salinan.**
- `contract/TradeContractService.java:148-151`, `dynamic/event/MarketEventService.java:74-78`, `dynamic/MarketBroadcastService.java:50-53` — pola `for (Player p : Bukkit.getOnlinePlayers()) { sendMessage(...); playSound(...); }`.
- **Rekomendasi:** `util/BroadcastUtil.broadcastMessageWithSound(Component msg, Sound sound, float vol, float pitch)`.

**d) Blok resistensi Solterra-Ores — 2 salinan.**
- `dynamic/DynamicPriceCalculator.java:68-70` (buy) dan `:118-121` (sell): `supplyMult = 1.00 - ((1.00 - supplyMult) * 0.40);` dengan guard kingdom+category identik.
- **Rekomendasi:** `private double applySolterraOresResistance(String kingdom, ShopItem item, double supplyMult)`.

**e) Lookup pesan rusak — 25 pengulangan pola yang sama di 4 file.**
- `command/SellCommand.java`, `command/ShopAdminCommand.java`, `command/ShopCommand.java`, `gui/QuantitySelectMenu.java` mengulang `plugin.getConfig().getString("messages.prefix", "") + plugin.getConfig().getString("messages.<key>", "<default>")`.
- Selain duplikasi, pola ini **fungsional rusak** (lihat kategori 7, poin NPE/config): `config.yml` tidak punya section `messages`, jadi selalu jatuh ke default hardcoded dan pesan di `messages.yml` tidak pernah terbaca. **Rekomendasi:** hapus pola ini sepenuhnya, ganti semua dengan `plugin.getConfigManager().getMessage("<key>", "<default>")` (sudah dipakai benar di `SellGuiMenu` dan sebagian `QuantitySelectMenu`).

**f) Lintas plugin: framework GUI paralel.**
- `ApexsionsShop` punya `gui/core/` (`ShopGui`, `ShopGuiButton`, `ShopGuiListener`, `ShopGuiHolder`, `ShopItemBuilder`); `ApexsionsBattlepass` punya `gui/core/` (`Gui`, `GuiButton`, `GuiAction`, `GuiClickListener`, `GuiHolder`) + `gui/util/ItemBuilder`; `ApexsionsEconomy` punya `gui/core/` (`Gui`, `GuiAction`) + `gui/util/ItemBuilder`.
- **Dampak:** 3 implementasi framework GUI untuk masalah yang sama; bugfix/improvement di satu plugin tidak menular.
- **Rekomendasi (jangka menengah):** ekstrak satu modul GUI kit bersama (mis. di `ApexsionsCore` atau modul `apexsions-gui` tersendiri) — sesuai aturan AGENTS.md repo ("Reuse → Extend → Create").

## 5. Test Gaps

`src/test` hanya berisi 4 file, semuanya test POJO/record tanpa logika bisnis:
- `PriceResultTest` — konstruktor record (11-param & backward-compat).
- `MarketEventTest` — enum multiplier.
- `TradeContractTest` — getter model.
- `RegionalMarketElasticityTest` — (perlu cek isi, tapi tidak menyentuh service).

**Yang tidak ter-cover padahal paling berisiko:**

| Class | Kenapa penting | Kasus uji yang disarankan |
|---|---|---|
| `dynamic/DynamicPriceCalculator` | Inti ekonomi: salah hitung = duplikasi uang / harga rusak | buy/sell dengan kombinasi multiplier (weather×kingdom×supply×event), clamping min/max, tax dipotong dari payout (sell) vs ditambah (buy), rank bonus per permission |
| `dynamic/SupplyScannerService` | Elastisitas pasar; overflow `Integer` pada volume | `getSupplySellMultiplier` di atas/di bawah threshold, `getNetVolume` blending 70/30, `decayMarketVolume` menyusut ke 0, merge negatif |
| `contract/TradeContractService.deliverItems` | Transaksi bernilai uang | partial delivery, double-claim (sudah completed), item tidak cukup, payout tepat saat quota tercapai |
| `sync/WebMarketSyncService` | Menulis ulang `markets.yml` dari JSON eksternal | parsing `updateMarketsConfig`/`updateCategoriesConfig`: key snake_case→kebab-case, item tak dikenal di-skip, file tak ada = no-op |
| `config/ConfigManager` | Semua service bergantung padanya | `load()` dengan file hilang (fallback default), `getMessage` prefix, merge defaults |
| `util/InventoryUtil` | Dipakai semua jalur jual | `countItems`, `removeItems` partial stack, `hasEnoughSpace` |

**Catatan:** service-service di atas butuh `ApexsionsShop` (Bukkit). Agar bisa di-unit-test tanpa MockBukkit, rekomendasinya adalah **refactor ekstraksi logika murni** (mis. kalkulasi multiplier tanpa `plugin.getConfigManager()`) atau injeksikan interface config. Saat ini arsitekturnya membuat testing hampir mustahil tanpa server — itu sendiri temuan.

## 6. Error Handling Buruk

- `command/ShopCommand.java:68, 90` — `t.printStackTrace()` setelah `catch (Throwable t)` membuka GUI. **Dampak:** stack trace ke console tanpa konteks logger (tanpa timestamp/level terstruktur). **Rekomendasi:** `plugin.getLogger().log(Level.SEVERE, "gagal membuka ShopMainMenu", t)`.
- `command/ShopCommand.java:66, 88` — `catch (Throwable t)` terlalu luas (menangkap `Error` seperti `OutOfMemoryError`). **Rekomendasi:** `catch (Exception e)`.
- `integration/KingdomCoreHook.java:36, 55, 71, 82` — `catch (Throwable ignored) {}` (4×). Memang disengaja agar tahan saat ApexsionsCore absen (`NoClassDefFoundError`), tapi **menelan juga bug nyata** (mis. NPE di `api.getPlayerRegionKey`). **Rekomendasi:** tangkap `LinkageError | Exception` dan log sekali di level FINE: `catch (LinkageError | RuntimeException e) { log.fine(...) }`.
- `contract/TradeContractService.java:304, 314` — `catch (Exception ignored) {}` saat parsing `contracts_data.yml`. **Dampak:** file data korup → progres pemain hilang diam-diam. **Rekomendasi:** log warning berisi UUID + key yang gagal parse.
- `config/ConfigManager.java:59` — `catch (Exception ignored) {}` pada fallback `saveResource("markets.yml")`. Minor; log FINE.
- `sync/WebMarketSyncService.java:87-91` — `catch (Exception e)` hanya log `Level.FINE` ("Gagal mem-fetch…"). **Dampak:** kegagalan sync berulang tidak terlihat di log normal. **Rekomendasi:** naikkan ke WARNING dengan throttle (mis. log warning max 1× per jam).
- Tidak ditemukan `System.out/err.println` — bagus.

## 7. Bug Potensial Khas Bukkit/Paper

### 7a. RACE — `saveData()` YAML tidak thread-safe dipanggil dari 2 thread
- `contract/TradeContractService.java:340-342` — `saveDataAsync()` menjadwalkan `this::saveData` di **async thread**, sementara `saveData()` yang sama dipanggil langsung di **main thread** dari `stop()` (`:137`) dan `rotateContracts()` (`:142`).
- **Bukti:** `saveData()` memutasi field `dataConfig` (satu instance `YamlConfiguration` bersama) lalu `dataConfig.save(dataFile)`. `YamlConfiguration` tidak thread-safe.
- **Dampak:** `ConcurrentModificationException`, atau file `contracts_data.yml` korup/tertulis parcial → progres & kontrak completed pemain hilang.
- **Rekomendasi:** jadikan `saveData()` `synchronized`, atau salin snapshot data ke map lokal di main thread lalu tulis file sepenuhnya di async; paling sederhana: `private final Object saveLock = new Object()` + `synchronized (saveLock)` di dalam `saveData()`.

### 7b. ITEM LOSS — return value `deposit()` diabaikan di 3 jalur jual
- `command/SellCommand.java:87-88` (`sellHand`): `setItemInMainHand(null)` **lalu** `deposit(player, payout)` tanpa cek hasil.
- `gui/SellGuiMenu.java:145-175` (`processSell`): semua slot valid di-clear (`inventory.setItem(slot, null)`) **lalu** `deposit(player, totalPayout)` tanpa cek hasil.
- `gui/QuantitySelectMenu.java:233-234` (`sell`): `InventoryUtil.removeItems(...)` **lalu** `deposit(player, payout)` tanpa cek hasil.
- **Dampak:** jika economy backend tidak tersedia/gagal (Vault tak ada provider, ApexsionsEconomy error), `deposit()` return `false` tapi item sudah hilang → **item pemain lenyap tanpa kompensasi**.
- **Rekomendasi:** cek `if (!deposit(...))` → kembalikan item ke inventori pemain (atau batalkan sebelum menghapus item). Jalur `buy()` sudah benar (cek `withdraw()` dulu) — tiru polanya.

### 7c. Async → Bukkit API
- `command/ShopAdminCommand.java:53-60` — `syncAsync().thenAccept(success -> sender.sendMessage(...))` berjalan di **ForkJoinPool thread**, memanggil `sender.sendMessage()` (Adventure audience — praktis aman, tapi di luar kontrak thread Bukkit).
- **Rekomendasi:** bungkus dengan `Bukkit.getScheduler().runTask(plugin, () -> sender.sendMessage(...))`.
- `sync/WebMarketSyncService.java:78-82` — `Bukkit.getScheduler().runTask(...)` untuk reload sudah benar; penulisan file YAML dilakukan di thread async (I/O) — sudah benar.

### 7d. Scheduler / listener lifecycle — OK
Semua task berulang (`SupplyScannerService`, `MarketBroadcastService`, `MarketEventService`, `TradeContractService`) di-cancel di `onDisable()` via `stop()`. `ShopGuiListener` stateless; Bukkit otomatis unregister listener saat disable. Satu-satunya future yang tak terlacak adalah one-shot `runTaskLaterAsynchronously(... syncAsync ...)` di `ApexsionsShop.java:82-85` — fire-and-forget, risiko kecil.

### 7e. Config tanpa default / NPE risk
- **Pesan rusak (fungsional):** 25 lookup `plugin.getConfig().getString("messages.<key>", ...)` di `SellCommand`, `ShopAdminCommand`, `ShopCommand`, `QuantitySelectMenu` **tidak pernah membaca `messages.yml`** karena `config.yml` tidak memiliki section `messages`. Akibatnya kustomisasi pesan (prefix, buy-success, sell-success, not-enough-money, dll.) diabaikan server owner. Lihat kategori 4e untuk fix.
- `contract/TradeContractService.java:297` — `dataConfig.getConfigurationSection("progress." + uuidStr).getKeys(false)` tanpa null-check; jika section hilang/rusak → NPE yang lalu ditelan `catch (Exception ignored)` (`:304`) sehingga data pemain korup tanpa jejak. **Rekomendasi:** null-check + log warning.
- `gui/QuantitySelectMenu.java:85` — `maxAffordable` dihitung **sekali saat GUI dibuka** dari `buy1`/`balance` yang bisa basi saat tombol diklik; `buy()` me-recheck `has()` jadi aman dari overspend, tapi label "BELI MAKSIMAL (Nx)" bisa menyesatkan. Minor.

### 7f. Broadcast menyesatkan (integritas ekonomi)
- `dynamic/MarketBroadcastService.java:25-31` — `MARKET_TRENDS` berisi klaim palsu: "Harga jual ore naik +20%", "harga beli makanan lebih murah -15%". Tidak ada multiplier aktual yang berubah saat broadcast ini tayang (murni flavor text acak tiap 20 menit).
- **Dampak:** pemain mengambil keputusan ekonomi berdasarkan info yang salah. **Rekomendasi:** sinkronkan broadcast dengan `MarketEventService` yang asli, atau tandai jelas sebagai rumor/flavor.

## 8. Magic Values

| Lokasi | Nilai | Seharusnya |
|---|---|---|
| `sync/WebMarketSyncService.java:38` + `resources/config.yml:29` | **API key live `apexsions_bridge_key_live_2026` sebagai default + ter-commit di repo** | **KRITIS/keamanan:** rotasi key segera, pindahkan ke env/secret, jangan commit default live |
| `contract/TradeContractService.java:64-127` | Seluruh katalog kontrak: reward `4500.0/6000.0/7500.0/...`, XP `250/350/400/...`, jumlah `64/32/48` | Pindah ke `contracts.yml` agar bisa diubah tanpa rebuild |
| `dynamic/DynamicPriceCalculator.java:158-162` | Rank sell bonus `1.17/1.12/1.08/1.05/1.03` + string permission | Config: `rank-sell-bonus.<rank>: <multiplier>` |
| `dynamic/DynamicPriceCalculator.java:68-70, 118-121` | Faktor resistensi `0.40` (Solterra ores) | `supply-market.solterra-ores-resistance: 0.40` |
| `integration/KingdomCoreHook.java:89-94` | Fallback pajak `ZENITHAR 18.0 / SOLTERRA 20.0 / SYLVAMOOR 15.0 / default 10.0` | Sudah ada fallback config (`kingdoms.<K>.tax-percent`); pindahkan literal ke `markets.yml` sebagai default terdokumentasi |
| `dynamic/WeatherPriceService.java:32-34` | `getBuyMultiplier` CLEAR+FARMING hardcode `1.10` | Tidak konsisten: sisi sell memakai config (`weather.clear.farming-sell-multiplier`); samakan ke config |
| `dynamic/SupplyScannerService.java:204` | Bobot blending `0.70/0.30` (regional vs global) | `supply-market.regional-weight: 0.70` |
| `dynamic/SupplyScannerService.java:216, 227` | Threshold sisa `> 10` di decay | `supply-market.decay-minimum-volume: 10` |
| `gui/QuantitySelectMenu.java:61, 105, 191` | Jumlah beli `{1,16,32,64}`, XP `min(20, max(1, total/1000))` | `gui.buy-amounts: [1,16,32,64]`, `xp.per-rupiah: 1000`, `xp.max-per-transaction: 20` |
| `dynamic/MarketBroadcastService.java:44` | Interval `20*60*20L` ticks inline | Sudah ada pola config interval di service lain; samakan |
| `resources/config.yml` | `economy.sell-ratio: 0.20` tidak dibaca kode | Hapus dari config atau pakai (lihat dead code) |

## 9. Build Files (`pom.xml`)

1. **Dependency `system` scope dengan path relatif rapuh** — `pom.xml:53-66`: `ApexsionsCore` dan `ApexsionsEconomy` memakai `<scope>system</scope>` + `<systemPath>${project.basedir}/../ApexsionsCore/target/ApexsionsCore-1.0.0.jar</systemPath>`. **Dampak:** build gagal jika artifact belum di-`package` manual, path pecah di CI/IDE, dan system-scope **tidak ikut di-shade** (diperlakukan seperti provided). **Rekomendasi:** install kedua artifact ke repo Maven lokal (`mvn install`) atau jadikan multi-module reactor; ganti scope system → compile/provided biasa.
2. **Gson dipakai tapi tidak dideklarasikan** — `sync/WebMarketSyncService.java:4-6` import `com.google.gson.*`, tapi tidak ada `<dependency>` gson di pom manapun (`grep -l gson */pom.xml` kosong). Kompilasi hanya lolos karena gson transitif dari `paper-api` (provided) dan runtime mengandalkan gson yang di-bundle Paper. **Dampak:** rapuh terhadap upgrade Paper; IDE/CI tanpa transitive bisa gagal. **Rekomendasi:** deklarasikan eksplisit `<scope>provided</scope>` (atau shaded jika perlu).
3. **Inkonsistensi property versi antar plugin** — `ApexsionsShop`/`ApexsionsCustomEnchants`/`ApexsionsFishing` memakai `${paper.api.version}`, `ApexsionsBattlepass`/`ApexsionsChat`/`ApexsionsCore`/`ApexsionsCrates`/`ApexsionsEconomy` hardcode inline, `ApexsionsMedia` memakai `${paper.version}` (nama property berbeda). Nilai saat ini sama (`1.21.4-R0.1-SNAPSHOT`) jadi belum pecah, tapi bump versi berikutnya rawan ke-skip. **Rekomendasi:** samakan ke satu property `${paper.api.version}` di semua pom (atau parent pom).
4. **JUnit tidak konsisten** — `ApexsionsShop`/`ApexsionsBattlepass`/`ApexsionsEconomy`: `5.10.2`; `ApexsionsChat`/`ApexsionsCore`: `5.12.0`; `ApexsionsCrates`/`ApexsionsCustomEnchants`/`ApexsionsFishing`/`ApexsionsMedia`: tanpa junit sama sekali. **Rekomendasi:** samakan versi (5.12.0) dan tambahkan ke semua modul.
5. **Artefak build ter-commit** — `ApexsionsShop-1.0.0.jar` ada di root folder plugin. **Rekomendasi:** masukkan `*.jar` ke `.gitignore`.
6. **Minor:** `<resources><filtering>true</filtering></resources>` tanpa placeholder di resources — filtering tak perlu; `maven-shade-plugin` tanpa konfigurasi relokasi (OK karena tidak ada lib compile-scope yang di-shade saat ini, tapi akan jadi masalah saat dependensi compile ditambahkan).

---

## Skor Kesehatan Kode: **6/10**

Struktur modular dan lifecycle scheduler-nya rapi (semua task di-cancel, tidak ada god class), tetapi ada secret live yang ter-commit, pesan `messages.yml` yang tidak pernah terbaca karena lookup salah, dan tiga jalur jual yang bisa menghilangkan item pemain saat deposit gagal — ketiganya harus diperbaiki sebelum dianggap production-ready.
