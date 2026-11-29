# Analisis Kode Statis — ApexsionsFishing

**Tanggal:** 2026-10-02 · **Metode:** read-only (baca file + grep, tanpa compile)
**Cakupan:** `Minecraft/plugins/ApexsionsFishing/` — 36 file Java di `src/main`, 0 file test, 7 file resources yml.

## Ringkasan

Plugin terstruktur rapi per paket (`command`, `gui`, `service`, `listener`, `model`, `integration`, `util`) dengan config yang konsisten punya default. Masalah utama: **tidak ada satu pun test**, satu god class GUI 584 baris dengan method 251 baris, duplikasi logika catch-application antara `AFKFishingService` dan `FishingListener` (~120 baris logika kembar), util class di-copy-paste ke ~8 plugin lain (bukan reuse dari ApexsionsCore), ~30 kejadian fully-qualified name inline, dan beberapa exception ditelan diam-diam (`catch (Throwable ignored)`). Tidak ditemukan scheduler leak atau pemanggilan Bukkit API dari async thread yang jelas — threading relatif aman.

---

## 1. God classes / oversized

**File >600 baris:** tidak ada (terbesar 584). **Class dengan >20 field:** 1. **Method >80 baris:** 15.

| File | Baris | Temuan |
|---|---|---|
| `gui/admin/AdminRodCreatorGUI.java` | 584 | `handleClick` 251 baris (L272–522), `render` 149 baris (L102–250), 30 field |
| `command/FishCommand.java` | 498 | `onCommand` 173 baris (L43–215), `handleZoneCommand` 203 baris (L217–419) |
| `gui/dialog/NativeDialogAdapter.java` | 515 | adapter refleksi; kohesif tapi besar |
| `gui/FishingVaultGUI.java` | 442 | `renderNavigationBar` 103 baris (L105–207) |
| `service/LootGenerator.java` | 364 | `generateCatch` 149 baris (L160–308) |
| `service/AFKFishingService.java` | 344 | `performAutoCatch` 196 baris (L139–334), `registerCast` 86 baris (L31–116) |
| `gui/FishSellGUI.java` | 319 | — |
| `gui/VaultShopGUI.java` | 254 | `render` 93 baris (L59–151) |
| `listener/FishingListener.java` | 161 | `onPlayerFish` 100 baris (L28–127) |
| `listener/RodAnvilMergeListener.java` | 135 | `onPrepareAnvil` 102 baris (L33–134) |
| `gui/admin/FishingAdminHubGUI.java` | 220 | `render` 108 baris (L56–163) |
| `gui/profile/FishingProfileGUI.java` | 217 | `render` 103 baris (L63–165) |
| `gui/dialog/BedrockFormAdapter.java` | 154 | `openInputForm` 90 baris (L64–153) |
| `gui/profile/FishingJournalGUI.java` | 165 | `render` 88 baris (L52–139) |

- **Bukti:** `AdminRodCreatorGUI.java:272` `handleClick` = 251 baris (switch 11+ case, tiap case membuka dialog input + callback). **Dampak:** sulit di-test/di-debug; perubahan satu slot berisiko merusak slot lain. **Rekomendasi:** pecah per grup aksi menjadi handler class terpisah (`RodStatsEditHandler`, `RodPriceEditHandler`, `RodEnchantEditHandler`, `RodIdentityEditHandler`), dan pakai `FishingRodData` sebagai backing bean (sekarang state diduplikasi sebagai field primitif di GUI).
- **Bukti:** `FishCommand.java:217` `handleZoneCommand` = 203 baris (switch 7+ aksi: gui/wand/list/create/delete/info). **Dampak:** command God; penambahan subcommand memperpanjang method raksasa. **Rekomendasi:** ekstrak `ZoneCommandHandler` (dan pisahkan tiap aksi ke method/handler class di paket `command/zone/`).
- **Bukti:** `AFKFishingService.java:139` `performAutoCatch` = 196 baris (10 tahap berlabel komentar). **Dampak:** logika hadiah tercampur dengan efek suara/partikel/durability/recast. **Rekomendasi:** ekstrak `CatchRewardApplier` (dipakai bersama dengan `FishingListener`, lihat kategori 4) dan `RodDurabilityHandler`.
- **Bukti:** `LootGenerator.java:160` `generateCatch` = 149 baris; blok perhitungan bobot luck/zone ditulis 2x identik dalam method yang sama (L~206–220 dan L~224–238). **Dampak:** bug fix di satu blok mudah lupa di blok kedua. **Rekomendasi:** ekstrak `private double boostedWeight(FishingLootItem, double luckBonus, FishingZone zone)`.

---

## 2. Import malas (fully-qualified inline)

~30 kejadian `com.apexsions` (dan `org.bukkit`/`java.util`) ditulis inline padahal bisa di-import. File:baris:

- `ApexsionsFishing.java:40, 58, 83, 124` — `com.apexsions.fishing.service.FishingZoneManager` (field, constructor, getter); `:141` `java.io.File` inline di `saveResourceIfNotExists`.
- `command/FishCommand.java:169, 231` (`BaitShopGUI`, `FishingZoneListGUI`), `:235, 260, 270, 272` (`WorldEditHook` ×4), `:484` (`FishingZone::getName`); `:276` `com.sk89q.worldedit.IncompleteRegionException` di catch.
- `gui/FishSellGUI.java:252, 253, 284, 285` — `com.apexsions.economy.api.ApexsionsEconomyProvider` (duplikat di dua method).
- `gui/FishingGUIListener.java:45, 47` — `instanceof com.apexsions.fishing.gui.admin.FishingZoneListGUI` / `dialog.NumericAdjusterGUI`.
- `gui/RodShopGUI.java:156, 160` dan `gui/VaultShopGUI.java:200, 204` — `ApexsionsEconomyProvider` inline (sementara `ApexsionsEconomyAPI` sudah di-import di baris yang sama!).
- `gui/admin/FishingAdminHubGUI.java:132, 183` — `WorldEditHook`, `BaitShopGUI`.
- `listener/FishingListener.java:101, 104` — `com.apexsions.fishing.model.CatchType` (2x).
- `service/AFKFishingService.java:264, 268` — `CatchType`; plus `:275` `org.bukkit.inventory.meta.ItemMeta`, `:276, 285` `org.bukkit.inventory.meta.Damageable`, `:277` `org.bukkit.enchantments.Enchantment`, `:280` `java.util.concurrent.ThreadLocalRandom` — semuanya inline padahal file sudah meng-import `org.bukkit.*` lain.
- `service/LootGenerator.java:160` — parameter `com.apexsions.fishing.model.FishingZone`.
- `service/VaultStorageManager.java:235, 236` — `com.apexsions.core.api.ApexsionsCoreProvider`.
- `model/FishingZone.java:163` — `org.bukkit.Server` di signature `getCenter`.

**Dampak:** noise visual, inkonsistensi (campur import + FQCN di file yang sama). **Rekomendasi:** ganti semua dengan import biasa; aktifkan checkstyle/IDE inspection "fully qualified name".

---

## 3. Dead code (terverifikasi via grep ke seluruh `Minecraft/plugins/`)

- `gui/dialog/FishingInputGUI.java:113` — `public static void openDouble(...)` **tidak pernah dipanggil di repo manapun** (semua hasil `openDouble` lain milik class `CustomInputTextGUI` di plugin lain). **Dampak:** API publik mati membingungkan. **Rekomendasi:** hapus, atau pakai untuk menggantikan `openNumeric` di `AdminRodCreatorGUI` untuk field double (harga).
- `service/FishingZoneManager.java:131` — `public boolean isAfkAllowedAt(Location)` **hanya ada deklarasinya sendiri**; tidak ada pemanggil di seluruh repo. **Dampak:** logika `require-zone` tidak pernah dipakai. **Rekomendasi:** hapus, atau wire ke `AFKFishingService.registerCast` (cek izin AFK sebelum mulai task).
- Duplikat getter (bukan dead, tapi redundan — keduanya dipakai di tempat berbeda, bikin bingung mana yang kanonis):
  - `ApexsionsFishing.java:112` `getVaultStorageManager()` vs `:116` `getVaultStorage()` — return field yang sama.
  - `service/LootGenerator.java` `getAllFishSpecies()` vs `getFishTable()` — return list yang sama (`FishingJournalGUI:64` & `FishingAdminHubGUI:91` pakai yang pertama, `FishingPlaceholderExpansion:81` pakai yang kedua).
- **Rekomendasi:** deprecate satu dari tiap pasangan, arahkan semua pemanggil ke satu nama.

---

## 4. Duplikasi

- **Catch-application logic kembar AFK vs manual** — `service/AFKFishingService.java:139-334` (`performAutoCatch`) vs `listener/FishingListener.java:78-127` (case `CAUGHT_FISH`). Keduanya menduplikasi: (a) zone lookup dengan fallback hook→player (`AFKFishingService:214-217`, `FishingListener:57-60`, `FishingListener:81-84` — pola ini muncul **3x**), (b) pemanggilan `recordCatch` identik, (c) action bar per `CatchType`, (d) broadcast secret/legendary (dengan teks sedikit beda: "Pemancing tangguh" vs "Pemancing"). Perkiraan **~90–120 baris logika duplikat**. **Rekomendasi:** ekstrak `service/CatchRewardService.applyCatch(Player, CatchResult, @Nullable FishingZone, boolean isAuto)` dipakai kedua jalur; selisih angka XP bonus (3x vs 5x) jadikan parameter/config.
- **Shop GUI bersaudara** — `RodShopGUI` (203), `BaitShopGUI` (206), `VaultShopGUI` (254), `FishSellGUI` (319): pola identik (field `plugin/player/inventory/mm`, `slotToX` map, `render()` mengisi item + border, `handleClick` via `FishingGUIListener`). **Rekomendasi:** abstract `BaseShopGUI` dengan template method `renderItems()`/`onBuyClick()`.
- **Util class di-copy ke 7–8 plugin** (pelanggaran prinsip reuse AGENTS.md §06): `util/PlayerResolver.java` ada di Fishing, Core, Economy, Chat, Battlepass, CustomEnchants, Crates, Media; `gui/dialog/BedrockFormAdapter.java` ada di 8 plugin; `CustomInputTextGUI` di 6 plugin. Lebih parah: implementasi **divergen** — `PlayerResolver` versi Fishing (154 baris, sederhana) vs versi Core (lebih kaya: UUID check, vanish-aware completion). **Dampak:** bug fix di satu copy tidak menular; perilaku tab-completion beda antar plugin. **Rekomendasi:** hapus copy lokal, depend ke `ApexsionsCore` (`com.apexsions.core.util.PlayerResolver`, `com.apexsions.core.gui.input.*`) — plugin ini sudah softdepend ke ApexsionsCore.
- Duplikat kecil: `FishSellGUI.java:252-253` vs `:284-285` — blok deposit `ApexsionsEconomyProvider` identik di dua method (~4 baris ×2); ekstrak `depositRevenue(Player, double)`.

---

## 5. Test gaps

- `src/test` **tidak ada sama sekali** (0 file). Plugin lain punya contoh: `ApexsionsCore` (7 test class), `ApexsionsChat` (5), `ApexsionsShop` (4). `pom.xml` bahkan tidak mendeklarasikan JUnit/Mockito.
- **Class paling butuh test + kasus yang disarankan:**
  1. `service/LootGenerator.java` — `generateCatch`: distribusi kategori mengikuti `category-weights`; pool kosong → tidak throw (saat ini `pool.get(0)` IndexOutOfBounds jika semua tabel kosong); `FishRarity.fromString` fallback; harga/berat dalam range min-max.
  2. `model/FishingZone.java` — `contains()`: batas inklusif min/max, world berbeda → false, lokasi null → false; `getCenter()` world null → null.
  3. `service/FishingZoneManager.java` — `createZone`/`deleteZone` case-insensitive; `getZoneAt` memilih zona yang benar saat overlap.
  4. `model/PlayerFishingStats.java` — `recordCatch` update total/terberat/personal-best; `consumeVirtualBait` tidak minus.
  5. `service/VaultStorageManager.java` — round-trip save/load YAML halaman vault (butuh mock Bukkit `ItemStack`/`YamlConfiguration`).
  6. `util/PlayerResolver.java` — sebaiknya dihapus (lihat §4), bukan di-test.
- **Rekomendasi:** tiru pola `ApexsionsCore/src/test` (JUnit 5 + Mockito + `Bukkit` mock statis bila perlu), mulai dari `LootGenerator` dan `FishingZone` yang murni logika tanpa Bukkit API.

---

## 6. Error handling buruk

- `ApexsionsFishing.java:135` — `catch (Throwable ignored) {}` di `getPlayerCoreLevel` menelan **termasuk Error**; jika `ApexsionsCoreProvider.get()` rusak, fallback diam-diam ke `player.getLevel()`. **Rekomendasi:** catch `Exception`, log `getLogger().warning` sekali (throttle), baru fallback.
- `gui/dialog/NativeDialogAdapter.java:43, 54, 181, 190, 313, 318, 337, 342` — 8× `catch (Throwable ignored)` di sekitar pemanggilan refleksi Nightcore/Paper dialog API. Refleksi memang defensif, tapi **tanpa log** kegagalan dialog tidak terdiagnosis. **Rekomendasi:** log `FINE`-level dengan nama method yang gagal.
- `gui/dialog/BedrockFormAdapter.java:45` — `catch (Throwable ignored)` serupa.
- `command/FishCommand.java:55, 81, 90, 286, 289` — 5× `catch (NumberFormatException ignored)` saat parse argumen; nilai salah **diam-diam memakai default sebelumnya** (mis. `rateMult` tetap 1.5 tanpa pesan). **Rekomendasi:** kirim pesan "angka tidak valid" ke player.
- `service/VaultStorageManager.java:76, 93` — `catch (NumberFormatException ignored)` saat load YAML korup: diam-diam skip slot. Dapat diterima untuk data korup, tapi sebaiknya log `warning` dengan nama file.
- `System.out.println` / `System.err` / `printStackTrace`: **tidak ditemukan** — bagus.

---

## 7. Bug potensial khas Bukkit/Paper

- `integration/FishingPlaceholderExpansion.java:88-115` — `onRequest` memanggil `player.getPlayer().getLocation()` untuk placeholder `zone_*`. PlaceholderAPI dapat memanggil `onRequest` dari **async thread** (terutama dari chat plugin async); akses `Player#getLocation()` di luar main thread melanggar kontrak thread Bukkit. **Dampak:** rendah–sedang (race/visibility). **Rekomendasi:** cache lokasi terakhir per player via `PlayerMoveEvent`, atau dokumentasikan dan batasi ke pemanggil sync.
- `service/LootGenerator.java:31` — `private final SimpleDateFormat dateFormat` sebagai field. `SimpleDateFormat` **tidak thread-safe**; aman selama `generateCatch` hanya dipanggil dari main thread (saat ini benar: dipicu `PlayerFishEvent`/scheduler sync). **Dampak:** rendah selama tidak ada yang memanggil dari async. **Rekomendasi:** ganti `DateTimeFormatter` (immutable, thread-safe).
- `service/AFKFishingService.java:319-332` — task auto-recast `runTaskLater(..., 25L)` **tidak didaftarkan ke `activeTasks`**, jadi `cancelCast`/`cancelAllTasks` tidak membatalkannya. Praktis aman karena Bukkit otomatis membatalkan task plugin saat disable, dan lambda mengecek `player.isOnline()` + rod masih dipegang. **Rekomendasi:** daftarkan ke `activeTasks` agar konsisten.
- Scheduler di `onDisable` (`ApexsionsFishing.java:94-102`): `cancelAllTasks()` + `saveAll()` dipanggil — **tidak ada leak**. Listener di-unregister otomatis oleh Bukkit saat disable — OK.
- NPE/config: `LootGenerator.reload()` defensif (semua `getString/getDouble` pakai default; `Material.matchMaterial` null → fallback). **Satu lubang:** jika `loot.fishes` kosong/rusak total, `generateCatch` → `pool.get(0)` pada list kosong → `IndexOutOfBoundsException` saat pemain memancing (`service/LootGenerator.java:221`). **Rekomendasi:** guard `if (pool.isEmpty())` → return catch fallback atau batalkan event.
- `command/FishCommand.java:296-303` — `createZone` menerima `rateMult`/`rarityMult` tanpa validasi rentang (negatif/nol/NaN bisa merusak perhitungan loot). **Rekomendasi:** clamp ke rentang wajar (mis. 0.1–10) dengan pesan ke admin.

---

## 8. Magic values

- `integration/FishingPlaceholderExpansion.java:69` — `case "vault_max_pages": return "30";` hardcode padahal konstanta `PlayerVaultData.MAX_PAGES = 30` (`model/PlayerVaultData.java:14`) sudah ada.
- `service/AFKFishingService.java:332` — `}, 25L); // 1.25s recast` delay recast hardcode; seharusnya `settings.afk-fishing.recast-delay-ticks` di config.
- `listener/FishingListener.java:88` vs `service/AFKFishingService.java:220` — bonus XP zona `Math.round(5 * (xp-1))` vs `Math.round(3 * (xp-1))`; angka 5/3 tidak bernama dan tidak konsisten antar jalur.
- `command/FishCommand.java:284, 287` — default `rateMult = 1.5`, `rarityMult = 1.5` dan `:301-302` `weightMultiplier 1.2`, `xpMultiplier 1.5` hardcode di command; seharusnya default di `config.yml` (`settings.zones.defaults.*`).
- `gui/admin/AdminRodCreatorGUI.java:42-45` — default rod baru (`catchSpeedSeconds=15`, `minLevel=10`, `priceRupiah=250000`, `priceDiamond=100`, `luckBonus=0.20`, `weightBonus=0.15`) hardcode di field; pindahkan ke `config.yml` (`settings.rod-creator.defaults.*`).
- `service/LootGenerator.java:46-48` — `cfgWeightFish=55.0` dkk memang di-load dari `loot.yml` dengan default — pola ini sudah benar, jadikan contoh untuk yang di atas.
- String MiniMessage gradient `<gradient:#00c6ff:#0072ff>` diulang di ~15 file sebagai identitas visual; ekstrak ke konstanta `Messages.PREFIX` / config `messages.prefix`.

---

## 9. Build files (`pom.xml`)

- **Scope `system` ×3** (L59–83): `ApexsionsCore`, `ApexsionsEconomy`, `ApexsionsCustomEnchants` memakai `<scope>system</scope>` + `systemPath=${project.basedir}/../X/target/X-1.0.0.jar`. **Dampak:** build gagal di fresh clone/CI sebelum ketiga plugin itu di-`package` manual; scope `system` deprecated dan jar-nya tidak terbawa shading secara portabel. **Rekomendasi:** install ketiga artifact ke repo lokal (`mvn install:install-file`) lalu pakai scope `provided` biasa, atau jadikan modul Maven multi-module.
- **Tidak ada dependency test** (JUnit/Mockito) — konsisten dengan tidak adanya `src/test`.
- `maven-shade-plugin` tanpa `<relocations>` — saat ini aman karena tidak ada compile-scope lib yang di-shade, tapi rapuh jika nanti ada.
- `<resources><filtering>true</filtering>` — filtering Maven aktif untuk semua yml; berisiko merusak sintaks `${...}` bila suatu hari dipakai di pesan MiniMessage. **Rekomendasi:** batasi filtering ke `plugin.yml` saja (untuk substitusi versi).
- **Artefak generated di-commit:** `ApexsionsFishing-1.0.0.jar` ada di root folder plugin — melanggar AGENTS.md §27. **Rekomendasi:** hapus dari VCS, tambahkan `*.jar` ke `.gitignore` (kecuali yang disengaja).
- Konsistensi versi antar plugin: `paper-api 1.21.4-R0.1-SNAPSHOT`, `java 21`, `placeholderapi 2.11.6` — **konsisten** di semua pom yang dicek (Fishing/Core/Economy/Battlepass). Tidak ada dependency duplikat di pom ini.

---

## Skor kesehatan kode: **6/10**

Struktur paket dan config-with-defaults rapi serta tidak ada bug threading/scheduler yang fatal, tetapi nol test, satu god class GUI, duplikasi logika antar jalur AFK/manual, util yang di-fork ke 8 plugin, dan exception yang ditelan diam-diam membuat skor tertahan di tengah.
