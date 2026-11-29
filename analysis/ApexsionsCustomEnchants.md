# Analisis Statis — ApexsionsCustomEnchants

> **Tanggal:** 2026-10-02 · **Metode:** read-only (baca file + grep, tanpa compile) ·
> **Cakupan:** `Minecraft/plugins/ApexsionsCustomEnchants/src/main` (+ `pom.xml`, `src/main/resources`)

## Ringkasan

- **53 file Java, 15.871 baris.** Tidak ada `src/test` sama sekali (0 file test).
- 4 file >600 baris; method terpanjang 323 baris (`EnchantEventListener.onEntityDamage`).
- Temuan paling kritis:
  1. **Duplikasi lintas plugin yang masif**: `NativeDialogAdapter` (~1.400 baris), `BedrockFormAdapter`, `CustomInputTextGUI`, dan `PlayerResolver` disalin mentah ke **6–8 plugin** — padahal semua plugin sudah `depend` ke ApexsionsCore.
  2. **Bug async-thread**: `ItemRenameManager.java:92-93` memanggil `player.sendMessage()` + `player.playSound()` langsung dari handler `AsyncChatEvent`.
  3. **~55 `catch` kosong**; yang paling berbahaya menelan kegagalan load `enchantments.yml`/`groups.yml` (hasil: 0 enchant/group tanpa log).
  4. **14 method/field terbukti dead** (0 referensi di seluruh monorepo `Minecraft/plugins/`).
  5. **pom.xml** memakai `system` scope ke JAR sibling (`../ApexsionsCore/target/...`) + dependensi VaultAPI yang tidak dipakai di kode.
- Hal positif: tidak ada `printStackTrace`/`System.out`; `getConfig()` mayoritas memakai default; `getItemMeta()` di registry selalu null-check; map sesi memakai `ConcurrentHashMap`; `onDisable` tanpa cancel manual **bukan bug** (Paper otomatis membatalkan task & unregister listener saat disable).

---

## 1. God classes / oversized

### File >600 baris

**`gui/dialog/ItemEditDialogFlow.java:1585 baris`** — bukti: 13 dialog flow `public static` (openRoot, openCustomEnchants, openVanillaEnchants, openRemoveEnchants, openGlobalArmorSetBonus, openArmorSetBonus, openToolBonus, …) masing-masing 60–150 baris dalam satu class util statis — dampak: perubahan satu dialog berisiko merembet; file sulit di-review — rekomendasi: pecah per fitur menjadi `dialog/CustomEnchantDialogs.java`, `dialog/VanillaEnchantDialogs.java`, `dialog/ArmorSetDialogs.java`, `dialog/ToolBonusDialogs.java`, plus ekstrak helper `DialogFieldBuilders` untuk pola input berulang.

**`gui/input/NativeDialogAdapter.java:1400 baris`** — bukti: adapter dialog Paper/NightCore/Bungee berbasis refleksi dengan ~50 `catch (Throwable ignored)` probe — dampak: duplikasi 6× lintas plugin (lihat §4); logika fallback tersebar — rekomendasi: **pindahkan ke ApexsionsCore** (semua plugin sudah depend ke Core) sebagai `com.apexsions.core.gui.input.NativeDialogAdapter`, lalu hapus copy di tiap plugin.

**`listener/EnchantEventListener.java:1318 baris`** — bukti: 11+ `@EventHandler` + 1 repeating task dalam satu listener; `onEntityDamage` 323 baris (260–582), `onEnchantItem` 147 baris (1103–1249), `onBlockBreak` 124 baris (666–789), `onPlayerFish` 93 baris (940–1032), `scanArmorEnchants` 115 baris (64–178) — dampak: satu class menyentuh combat, block, fishing, anvil, flight, XP — rekomendasi: pecah per domain: `CombatEnchantListener`, `BlockEnchantListener`, `FishingEnchantListener`, `EnchantingTableListener`, `ArmorScanTask` (Runnable terpisah).

**`gui/AdminItemCreatorGUI.java:1233 baris`** — bukti: `buildGUI` 142 baris (175–316), `handleClick` 154 baris (576–729), `autoReadFromItem` 118 baris (758–875); 19 field depth-1 (terbanyak di plugin) — dampak: state creator + rendering + click handling tercampur — rekomendasi: ekstrak `ItemCreatorState` (model data), pisah `handleClick` per section (enchant/vanilla/set/tool), dan `autoReadFromItem` menjadi `ItemStatReader` util.

### Method >80 baris (selain di atas)

- `listener/CustomItemApplyListener.java:37-265` — `onInventoryClick` **229 baris** — bukti: menangani magic dust, book apply, scroll, rename dalam satu method — rekomendasi: pecah per aksi: `handleMagicDustApply`, `handleBookApply`, `handleScrollUse`.
- `commands/AceAdminCommand.java:39-200` — `onCommand` **162 baris** — bukti: switch subcommand + parsing argumen inline — rekomendasi: pola subcommand (`Map<String, SubCommand>`), satu class per subcommand besar.
- `gui/RemoveEnchantsGUI.java:58-213` — `buildGUI` **156 baris** — rekomendasi: ekstrak pembuatan item ikon ke helper.
- `gui/PresetPreviewGUI.java:63-198` — `buildGUI` **136 baris**.
- `gui/SpecificBookShopGUI.java:60-188` — `buildGUI` **129 baris**; `:216-327` — `handleClick` **112 baris**.
- `gui/AceEnchantsCatalogGUI.java:109-235` — `buildGUI` **127 baris**; `:255-358` — `handleClick` **104 baris**.
- `gui/CustomAnvilListener.java:35-162` — `onPrepareAnvil` **128 baris**.
- `gui/ItemModifierGUI.java:76-176` — `buildGUI` **101 baris**; `:178-280` — `handleClick` **103 baris**.
- `gui/ItemLevelPickerGUI.java:57-174` — `buildGUI` **118 baris**; `gui/CustomEnchantPickerGUI.java:60-172` — `buildGUI` **113 baris**; `gui/EnchanterGUI.java:47-151` — `buildGUI` **105 baris**.
- Pola umum GUI: `buildGUI` + `handleClick` raksasa di ~12 class — rekomendasi lintas: buat `AbstractPickerGUI<T>` generik (satu `buildGUI`/`handleClick` berbasis daftar opsi + callback) untuk semua *PickerGUI; dan `GuiSection` untuk AdminItemCreatorGUI.

### Class >20 field

- Tidak ada yang melebihi 20 field menurut hitungan akurat (hanya deklarasi di body class, depth-1). Tertinggi: `AdminItemCreatorGUI` 19 field. (Hitungan kasar awal sempat menandai `NativeDialogAdapter` 32 field — itu salah hitung karena mencakup variabel lokal di dalam method; aktual: 5.)

---

## 2. Import malas (fully-qualified inline)

**`ApexsionsCustomEnchantsPlugin.java`** — bukti: `com.apexsions.customenchants.presets.PresetManager` di :30, :50, :162; `com.apexsions.customenchants.items.ItemRenameManager` di :31, :51, :166; `com.apexsions.customenchants.enchant.EnchantLimitManager` di :32, :44, :170; `com.apexsions.customenchants.listener.*` di :57, :58, :59; `com.apexsions.customenchants.gui.AdminPresetsGUI` di :85; `net.kyori.adventure.text.minimessage.MiniMessage` di :81, :87; `org.bukkit.entity.Player` di :84 — dampak: noise, inkonsisten (class lain di file yang sama di-import normal) — rekomendasi: pindahkan semua ke `import` biasa; tidak ada konflik nama.

**`commands/AceAdminCommand.java:98`** — `new com.apexsions.customenchants.gui.AdminPresetsGUI(...)` — rekomendasi: import biasa.

**`commands/CustomEnchantsCommand.java:53`** — `new com.apexsions.customenchants.gui.ShopCategorySelectGUI(...)` — rekomendasi: import biasa.

**`gui/AceEnchantsCatalogGUI.java:327`** — `com.apexsions.customenchants.gui.input.EnchantsInputManager.openInput(...)` — rekomendasi: import biasa.

**`gui/ItemModifierGUI.java:101`** — `com.apexsions.customenchants.items.ItemLevelRequirement.getRequiredLevel(...)` — rekomendasi: import biasa.

**`items/ItemRenameManager.java:45`** — `com.apexsions.customenchants.gui.input.EnchantsInputManager.openInput(...)` — rekomendasi: import biasa.

**`listener/CustomItemApplyListener.java:329,343`** — `com.apexsions.core.api.ApexsionsCoreAPI`, `com.apexsions.core.api.ApexsionsCoreProvider`, `com.apexsions.core.level.xp.XpSource` — rekomendasi: import biasa.

**`listener/EnchantEventListener.java:1301,1314`** — sama seperti di atas (`ApexsionsCoreAPI`, `ApexsionsCoreProvider`, `XpSource`) — rekomendasi: import biasa.

**`enchant/EnchantLimitManager.java:68`** — `org.bukkit.Bukkit.getPluginManager()` — rekomendasi: import `org.bukkit.Bukkit`.

**`group/EnchantmentGroup.java:98,102,106,107,108,109,110,111`** — `org.bukkit.Color` ×8 — rekomendasi: import `org.bukkit.Color`.

**`gui/CustomEnchantsGUIListener.java:111`** — `org.bukkit.Bukkit.getScheduler()` padahal file tidak meng-import `org.bukkit.Bukkit` — rekomendasi: import biasa.

---

## 3. Dead code (terverifikasi 0 referensi di seluruh `Minecraft/plugins/`)

- `items/EnchantBookManager.java:113,117,121,125` — `getKeyBookEnchant/getKeyBookLevel/getKeyBookSuccess/getKeyBookDestroy` — bukti: hanya definisi, tidak dipanggil di manapun (key dibuat inline di method lain) — rekomendasi: hapus, atau pakai dan hapus duplikat pembuatan key inline.
- `enchant/EnchantmentRegistry.java:309` — `getKeyEnchantsContainer()` — bukti: 0 pemanggil — rekomendasi: hapus.
- `presets/PresetManager.java:114` — `getPreset(String id)` — bukti: 0 pemanggil (kode memakai `getPresets()`) — rekomendasi: hapus atau migrasi pemakaian ke method ini.
- `gui/AdminPresetsGUI.java:158` — `getReturnGUI()` — bukti: 0 pemanggil — rekomendasi: hapus.
- `ApexsionsCustomEnchantsPlugin.java:116` — `getInstance()` — bukti: 0 pemanggil (hit `getInstance()` lain di repo adalah class plugin berbeda) — rekomendasi: hapus static instance bila tak dipakai, atau biarkan bila disiapkan untuk API publik (tandai `@ApiStatus`).
- `ApexsionsCustomEnchantsPlugin.java:158` — `getSpecificBookDestroyChance()` — bukti: 0 pemanggil; getter saudaranya (`getSpecificBookPriceMultiplier`, `getSpecificBookSuccessChance`) dipakai — rekomendasi: hapus atau pakai di logika destroy-chance.
- `items/ItemRenameManager.java:63,67` — `hasActiveSession`, `cancelSession` — bukti: 0 pemanggil (hit di ApexsionsCore/Media adalah class `*ChatInputSessionManager` berbeda) — rekomendasi: hapus.
- `tools/ToolStatType.java:46,58` — `getUnit()`, `getCategory()` — bukti: 0 pemanggil — rekomendasi: hapus, atau pakai di GUI (`getCategory` berguna untuk grouping stat).
- `gui/input/CustomInputTextGUI.java:87,105` — `openNumeric`, `openDouble` — bukti: 0 pemanggil di plugin ini (hit di Core/Fishing adalah class `CustomInputTextGUI`/`FishingInputGUI` milik plugin lain) — rekomendasi: hapus atau pakai (banyak GUI memakai parsing angka manual yang bisa memakai ini).
- `gui/input/BedrockFormAdapter.java:120` — `openItemModifierForm` — bukti: 0 pemanggil — rekomendasi: hapus (kemungkinan sisa refactor ke `ItemEditDialogFlow`).
- `gui/input/NativeDialogAdapter.java:1031` — `showItemModifierDialog` — bukti: 0 pemanggil — rekomendasi: hapus (duplikat konsep dengan `openItemModifierForm` di atas; keduanya sisa refactor).
- `gui/AdminItemCreatorGUI.java:128,136` — `setGlobalSetId`, `setGlobalSetName` — bukti: 0 pemanggil — rekomendasi: hapus.
- `group/EnchantmentGroup.java:38,46,54` — `setDisplayName`, `setColor`, `setIcon` — bukti: 0 pemanggil (field di-set via constructor/load) — rekomendasi: hapus setter tak terpakai.
- `util/PlayerResolver.java:69` — `resolveOffline` — bukti: 0 pemanggil (hanya `resolveOnline` + `completePlayerNames` dipakai di `AceAdminCommand`) — rekomendasi: hapus.

---

## 4. Duplikasi

**Lintas plugin (kritis):**
- `gui/input/NativeDialogAdapter.java` (~1.400 baris) disalin ke **6 plugin**: Battlepass, Chat, Core, CustomEnchants, Economy, Media (+ varian di Fishing: `gui/dialog/NativeDialogAdapter.java`) — bukti: `grep -rln "class NativeDialogAdapter"` — dampak: ~8.400 baris duplikat; bugfix harus diulang 6× — rekomendasi: pindahkan satu copy ke `ApexsionsCore` (`com.apexsions.core.gui.input`), jadikan dependensi resmi (semua plugin sudah `depend: ApexsionsCore` di plugin.yml), hapus copy lain.
- `gui/input/BedrockFormAdapter.java` (330 baris) dan `gui/input/CustomInputTextGUI.java` — pola salin yang sama ke 6 plugin — rekomendasi: sama, konsolidasi ke Core.
- `util/PlayerResolver.java` disalin ke **8 plugin** (Battlepass, Chat, Core, Crates, CustomEnchants, Economy, Fishing, Media; 155–237 baris per copy, total ~1.460 baris) — bukti: 8 path `*/util/PlayerResolver.java` — rekomendasi: satu implementasi di `ApexsionsCore` (`com.apexsions.core.util.PlayerResolver` sudah ada + sudah punya test `PlayerResolverTest`), hapus 7 copy lain.

**Dalam plugin ini:**
- `gui/EnchantLevelPickerGUI.java` ↔ `gui/VanillaLevelPickerGUI.java` — **kemiripan 77%** (difflib) — rekomendasi: `AbstractLevelPickerGUI`.
- `gui/StatValuePickerGUI.java` ↔ `gui/ToolStatValuePickerGUI.java` — **65%** — rekomendasi: satu class dengan parameter tipe stat.
- `gui/CustomEnchantPickerGUI.java` ↔ `gui/VanillaEnchantPickerGUI.java` — **65%** — rekomendasi: `AbstractEnchantPickerGUI<T>`.
- `enchant/EnchantmentRegistry.java:119,148,165,179,192,234` — `new NamespacedKey(plugin, "ce_" + enchant.getId())` diulang 6× — rekomendasi: helper `private NamespacedKey keyFor(CustomEnchant e)`.
- Literal PDC key `"set_name"`, `"set_id"`, `"set_req"`, `"set_stats"`, `"set2_stats"`, `"set4_stats"`, `"set_type"`, `"tool_stats"` tersebar di **5 file** (`AdminItemCreatorGUI`, `ArmorSetBonusPickerGUI`, `PresetPreviewGUI`, `ToolBonusPickerGUI`, `ItemEditDialogFlow`) — bukti: `grep -rln '"set_name"'` — dampak: typo satu huruf = data hilang diam-diam — rekomendasi: class konstanta `ItemKeys` (String atau NamespacedKey factory).

---

## 5. Test gaps

- **Tidak ada `src/test` sama sekali** (0 file). Seluruh 53 class tanpa test.
- Prioritas tertinggi + kasus uji yang disarankan:
  1. `enchant/EnchantmentRegistry` — load `enchantments.yml`: id duplikat, field wajib hilang, tipe data salah; round-trip simpan/baca PDC level.
  2. `enchant/EnchantLimitManager` — `getEnchantLimit(player)`: tiap rank di `getDefaultRankLimit`, override config `enchant-limits.ranks.*`, fallback `enchant-limits.default`, sentinel `-1` → `Integer.MAX_VALUE`.
  3. `items/ItemLevelRequirement` — `getRequiredLevel`: item tanpa PDC, nilai korup (NumberFormat), batas min/max.
  4. `items/EnchantBookManager` — kalkulasi success/destroy chance; cap 100%.
  5. `presets/PresetManager` — save/load preset; preset tidak ada → null handling.
  6. `util/PlayerResolver` — pola test sudah ada di `ApexsionsCore/src/test/.../PlayerResolverTest.java`; port ke sini (atau hapus duplikat per §4 lalu andalkan test Core).
  7. `group/GroupRegistry` + `enchant/CustomEnchant` — parsing warna/ikon grup; `EnchantmentGroup.getBukkitColor` dengan hex invalid (saat ini `catch (Exception ignored)` → fallback switch, perilaku ini justru perlu di-test).

---

## 6. Error handling buruk

- `enchant/EnchantmentRegistry.java:56` — `catch (Exception ignored) {}` saat `saveResource("enchantments.yml")` gagal — bukti: setelah catch, kode lanjut `YamlConfiguration.loadConfiguration(file)` yang tidak ada → **0 enchant ter-load tanpa satu baris log pun** — rekomendasi: `getLogger().warning(...)` + fallback yang eksplisit.
- `group/GroupRegistry.java:43` — pola identik untuk `groups.yml` → **0 group tanpa log** — rekomendasi: sama.
- `enchant/EnchantLimitManager.java:83` — `catch (Throwable ignored) {}` menelan seluruh kegagalan refleksi LuckPerms — bukti: baris 66–83 — dampak: bila API LuckPerms berubah, limit rank diam-diam jatuh ke default tanpa jejak — rekomendasi: catch `ReflectiveOperationException` spesifik + `getLogger().fine/warning`.
- `listener/EnchantEventListener.java:1316` — `catch (Throwable ignored) {}` di sekitar `api.addXp(...)` — dampak: XP enchanting hilang diam-diam saat ApexsionsCore API error — rekomendasi: log warning.
- `listener/CustomItemApplyListener.java:345` — `catch (Throwable ignored) {}` di sekitar `api.addXp(...)` — rekomendasi: sama.
- `commands/AceAdminCommand.java:156`, `enchant/EnchantLimitManager.java:48` — `catch (NumberFormatException ignored) {}` — dampak rendah (fallback parsing) tapi tanpa komentar — rekomendasi: tambah komentar kenapa aman diabaikan.
- `gui/input/NativeDialogAdapter.java` — **~40 `catch (Throwable ignored)`** (:43, :47, :54, :308, :322, :376, :448, :458, :472, :485, :495, :520, :537, :551, :563, :617, :619, :621, :625, :646, :651, :682, :693, :695, :697, :703, :719, :724, :735, :749, :755, :761, :767, :774, :783, :929, :942, …) — bukti: mayoritas probe refleksi API opsional (NightCore/Paper dialog) — dampak: acceptable sebagai feature-probe, tapi menelan juga bug nyata; rekomendasi: batasi ke `ReflectiveOperationException`/`NoSuchMethodException` (seperti `BedrockFormAdapter.java:108,223,319` yang sudah benar memakai `NoSuchMethodException`).
- Positif: tidak ditemukan `e.printStackTrace()`, `System.out.println`, maupun `System.err.println` di seluruh plugin.

---

## 7. Bug potensial khas Bukkit/Paper

- **`items/ItemRenameManager.java:92-93` — BUKTI: di dalam `@EventHandler onChat(AsyncChatEvent)` (baris 83), cabang cancel memanggil `player.sendMessage(...)` dan `player.playSound(player.getLocation(), ...)` langsung di async thread** — dampak: Paper melarang hampir semua Bukkit API dari luar main thread; `playSound`/`sendMessage` dari async berisiko race/corrupt state (dan Paper menandai `AsyncChatEvent` sebagai async) — rekomendasi: bungkus keduanya dalam `Bukkit.getScheduler().runTask(plugin, ...)` seperti yang sudah benar dilakukan di jalur sukses (baris 101).
- `gui/input/CustomInputTextGUI.java:146-168` — handler `AsyncPlayerChatEvent` — status: **aman** (map `pendingChatFallbacks` adalah `ConcurrentHashMap`, dan semua Bukkit API dipindah ke `runTask`); namun map statis tidak pernah dibersihkan saat pemain quit — dampak: entri basi menumpuk bila pemain quit saat sesi input aktif (kecil, tapi pada server ramai terakumulasi) — rekomendasi: tambah `@EventHandler onPlayerQuit` yang me-remove UUID (seperti `ItemRenameManager.java:75` yang sudah benar).
- `ApexsionsCustomEnchantsPlugin.java:101-103` — `onDisable` hanya log, tanpa `cancelTasks` — status: **bukan bug** (Paper otomatis membatalkan semua task & unregister listener milik plugin saat disable); tidak perlu aksi.
- `listener/EnchantEventListener.java:61` — `runTaskTimer(plugin, this::scanArmorEnchants, 20L, 20L)` mengiterasi **semua pemain online tiap detik** + `spawnParticle` + cek PDC armor — dampak: beban main-thread O(pemain) tiap tick; pada 100+ pemain berpotensi menyumbang lag — rekomendasi: cache `Set<UUID>` pemain yang memakai enchant armor-relevan (wings/overload/…), atau naikkan interval dan skip pemain tanpa armor custom.
- `enchant/EnchantLimitManager.java:60,77` — `plugin.getConfig().getInt("enchant-limits.ranks." + r, ...)` dengan `r` dari `player.getName()`/grup LuckPerms tanpa sanitasi — dampak: rendah (hanya lookup key), tapi key config case-sensitive vs `toLowerCase` tidak konsisten di semua cabang — rekomendasi: normalisasi key di satu helper.
- Null-safety umum: baik — `getItemMeta()` selalu null-check di `EnchantmentRegistry` (:114, :146, :177); `CustomItemApplyListener.onInventoryClick` null-check `getCursor()/getCurrentItem()` (:55). Tidak ditemukan pola `getClickedInventory()` tanpa guard di GUI (tidak dipakai).

---

## 8. Magic values

- `enchant/EnchantLimitManager.java:88-96` — `getDefaultRankLimit`: **nama rank + limit hardcode** (`"ancestor"→-1, "sions"→15, "emperor"→11, "sovereign"→8, "archon"→6, "ascendant"→5, default 4`) — dampak: tambah/ubah rank = recompile + redeploy; padahal config `enchant-limits.ranks.*` sudah ada — rekomendasi: pindahkan seluruh tabel ke `config.yml` (`enchant-limits.rank-defaults:`), method hanya jadi lookup.
- `listener/CustomItemApplyListener.java:~75` — cap `curSuccess >= 100` hardcode — rekomendasi: `settings.max-book-success` di config.
- `group/EnchantmentGroup.java:106-111` — RGB warna tier (`200,200,200`, `122,255,80`, …) hardcode di switch — rekomendasi: ke `groups.yml` per grup.
- Literal PDC key (`"set_name"`, `"tool_stats"`, …) di 5 file — lihat §4, rekomendasi `ItemKeys`.
- `listener/EnchantEventListener.java:61` — interval `20L, 20L` hardcode — rekomendasi: `settings.armor-scan-interval-ticks`.
- Permission string `"apexsions.admin"`/`"apexsions.ace.admin"` tersebar di `ApexsionsCustomEnchantsPlugin.java:80`, `AceAdminCommand`, `CustomEnchantsCommand` — rekomendasi: konstanta `Permissions.ADMIN`.
- Positif: `settings.specific-book-price-multiplier/success-chance/destroy-chance` dan `enchanting-table.button-*-chance` sudah di config dengan default di kode — pola ini yang benar, tiru untuk kasus di atas.

---

## 9. Build files (`pom.xml`)

- **Dependensi `system` scope ke JAR sibling** — bukti: `ApexsionsCore` → `${project.basedir}/../ApexsionsCore/target/ApexsionsCore-1.0.0.jar`; `ApexsionsEconomy` → `../ApexsionsEconomy/target/ApexsionsEconomy-1.0.0.jar` — dampak: build gagal bila folder sibling belum di-`package` / nama versi berubah; tidak portable; merusak build reaktor multi-modul — rekomendasi: jadikan modul Maven multi-modul dengan parent pom, atau install ke repo lokal (`mvn install`) lalu dependensi normal `compile`/`provided`.
- **GroupId tidak konsisten**: `com.apexsions.core:ApexsionsCore` vs **`com.apex:ApexsionsEconomy`** — bukti: baris dependensi — dampak: indikasi typo/ketidakseragaman koordinat artifact — rekomendasi: selaraskan ke `com.apexsions.*`.
- **VaultAPI tidak dipakai**: `com.github.MilkBowl:VaultAPI:1.7` (`provided`) — bukti: 0 kemunculan `Vault`/`net.milkbowl` di `src/main` — dampak: noise konfigurasi (scope `provided` jadi tidak membengkakkan JAR, tapi menyesatkan) — rekomendasi: hapus bila memang fallback ekonomi sudah via ApexsionsEconomy; bila dipakai di masa depan, tandai komentar.
- **maven-shade-plugin tanpa relokasi** — bukti: `<configuration>` hanya `createDependencyReducedPom=false`, tanpa `<relocations>` — dampak: saat ini `system` scope tidak ikut di-shade (jadi plugin ini no-op), tapi bila dependensi `compile` ditambahkan kelak, class bisa bentrok dengan plugin lain — rekomendasi: tambah relokasi `com.apexsions.customenchants.libs` atau dokumentasikan bahwa shade disengaja no-op.
- **Repo `sonatype` usang**: `https://oss.sonatype.org/content/repositories/snapshots` (host lama, sudah sunset) — rekomendasi: hapus (tidak ada dependensi snapshot) atau ganti ke `https://central.sonatype.com`.
- Konsisten dan baik: `paper-api 1.21.4-R0.1-SNAPSHOT` + `java.version 21` seragam di semua plugin yang mendefinisikannya (6 plugin); tidak ada dependensi duplikat dalam pom ini.

---

## Skor kesehatan kode: **5/10**

Struktur paket rapi dan config-default/null-check/concurrency dasarnya benar, tapi nol test, duplikasi ribuan baris lintas plugin, puluhan catch yang ditelan diam-diam, dan satu bug async-thread nyata membuatnya belum layak disebut sehat.
