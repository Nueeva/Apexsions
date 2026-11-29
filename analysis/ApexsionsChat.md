# Analisis Statis — ApexsionsChat

**Tanggal:** 2026-10-02 · **Metode:** read-only (baca file + grep, tanpa compile)
**Ruang lingkup:** `Minecraft/plugins/ApexsionsChat/` — 74 file `src/main` (8.966 baris), 5 file `src/test`.

## Ringkasan

Plugin chat/moderation yang strukturnya rapi (paket per fitur: `chat`, `channel`, `moderation`, `database`, `gui`, `nick`, `game`, `integration`), config selalu pakai default, query SQL parameterized, dan scheduler di-cancel di `onDisable`. Namun ada **bug konkurensi nyata**: beberapa callback `CompletableFuture.thenAccept` (yang jalan di thread pool database, BUKAN main thread) memanggil Bukkit API secara langsung (`player.sendMessage`, `playSound`, `closeInventory`, `Bukkit.getOnlinePlayers`). Ada juga class 968 baris yang **byte-identik** di 7 plugin, magic value yang menimpa config (`reward-xp: 15` dipaksa jadi 150), dependency `EssentialsX` yang tidak dipakai sama sekali, dan test hanya menutupi ~5 class util.

---

## 1. God Classes / Oversized

**Temuan: 1 file >600 baris, 8 method >80 baris, 0 class >20 field.**

- `gui/input/NativeDialogAdapter.java:1` — **968 baris** — bukti: reflection shim untuk 3 API dialog (NightCore, Paper, Bungee) dalam satu class — dampak: sulit dirawat, dan (lihat §4) diduplikasi byte-identik ke 7 plugin — rekomendasi: pindahkan ke modul shared (`ApexsionsCore` sebagai API publik, atau library `apexsions-dialog` terpisah); pecah per backend (`NightCoreDialogBackend`, `PaperDialogBackend`, `BungeeDialogBackend`) di balik interface `DialogBackend`.
- `gui/GUIListener.java:25` — `onInventoryClick` **141 baris** (25–165) — bukti: rantai `if (holder instanceof X)` untuk 7 GUI — dampak: setiap GUI baru menambah cabang; risiko salah slot — rekomendasi: pola dispatch — tiap GUI implement `ClickableGUI.handleClick(Player, InventoryClickEvent)`, listener hanya `((ClickableGUI) holder).handleClick(...)`.
- `command/NickCommand.java:33` — `onCommand` **136 baris** (33–168) — bukti: 6+ sub-command (`nama`, `color`, `reset`, `token give`, …) dalam satu method — dampak: sulit diuji per sub-command — rekomendasi: ekstrak `NickSubcommand` interface + class per sub-command (`NickSetCommand`, `NickColorCommand`, `NickTokenCommand`).
- `moderation/SpamChecker.java:36` — `check` **130 baris** (36–165) — bukti: 6 tahap bernomor (mute check, rate limit, min delay, duplicate, caps, repeating chars) — dampak: sulit unit-test per tahap — rekomendasi: pecah jadi `checkTemporaryMute`, `checkRateLimit`, `checkMinDelay`, `checkDuplicates`, `checkCaps`, `checkRepeatingChars`, masing-masing return `Optional<ModerationResult>`.
- `death/DeathMessageFormatter.java:29` — `format` **105 baris** (29–133) — bukti: format pesan + resolve item di tangan + rank dalam satu method — rekomendasi: ekstrak `resolveHeldItemComponent(Player)` dan `resolveRank(Player)`.
- `gui/ReportDetailGUI.java:105` — `handleClick` **100 baris** (105–204) — bukti: 3 blok `thenAccept` hampir identik (lihat §4) — rekomendasi: ekstrak `updateStatusAsync(ReportStatus, Sound, String message)`.
- `command/MailCommand.java:33` — `onCommand` **94 baris** (33–126) — bukti: parsing argumen + cooldown + kirim + callback dalam satu method — rekomendasi: ekstrak `handleSend(Player, String[])` dan `handleRead/clear`.
- `gui/SocialProfileGUI.java:140` — `handleClick` **86 baris** (140–225); `nick/gui/NickColorGUI.java:41` — `open` **85 baris** (41–125) — bukti: pembangunan item GUI per slot inline — rekomendasi: ekstrak builder per seksi (`addProfileSection`, `addColorPalette`).

## 2. Import Malas (fully-qualified inline)

`com.apexsions.chat.*` ditulis inline padahal beda package dan bisa di-import — 8 kejadian:

- `command/ChannelCommand.java:51` — `new com.apexsions.chat.gui.ChatSettingsGUI(plugin, player)` — rekomendasi: `import com.apexsions.chat.gui.ChatSettingsGUI;`
- `command/ChannelCommand.java:58` — `new com.apexsions.chat.gui.SocialProfileGUI(plugin, player, target)` — rekomendasi: import biasa.
- `gui/SocialProfileGUI.java:152,188,206` — `com.apexsions.chat.gui.input.ChatInputGUI.openInput(...)` (3×) — rekomendasi: `import com.apexsions.chat.gui.input.ChatInputGUI;`

Bukan import malas (justru benar tidak di-import karena butuh referensi silang opsional ke plugin lain — biarkan inline):

- `integration/ApexsionsCoreHook.java:119` — `com.apexsions.core.api.PlayerChatProfile` (return type opsional, menghindari hard dependency compile-time ke ApexsionsCore — pola ini disengaja).
- `integration/LuckPermsHook.java:96,98,112,114` — `com.apexsions.core.api.ApexsionsCoreProvider` (4×, pola defensif yang sama — biarkan).

## 3. Dead Code (terverifikasi via grep ke seluruh `Minecraft/plugins/`)

- `ApexsionsChatPlugin.java:270` — `getChatListener()` — bukti: **0 referensi** di seluruh repo — dampak: getter mati, field `chatListener` hanya dipakai internal — rekomendasi: hapus getter (atau Javadoc `@apiNote` bila disiapkan untuk API publik).
- `ApexsionsChatPlugin.java:271` — `getDeathListener()` — bukti: **0 referensi** di seluruh repo — rekomendasi: sama seperti di atas.
- `gui/input/AnvilTextInputGUI.java:1` — class `@Deprecated` 46 baris — bukti: hanya direferensikan oleh file-nya sendiri; tidak pernah di-instantiate — dampak: kode mati yang membingungkan (namanya "Anvil" tapi `getInventory()` return `null`) — rekomendasi: hapus di minor version berikutnya (sudah ada `@Deprecated` + forwarder ke `CustomInputTextGUI`).
- `api/` (provider pattern) — `ApexsionsChatProvider`, `NoOpApexsionsChatAPI`, dan interface `ApexsionsChatAPI` — bukti: **0 konsumen di luar plugin ini** (hanya `register`/`unregister` di `onEnable`/`onDisable`) — dampak: API publik tanpa konsumen; risiko bit-rot — rekomendasi: jangan diperluas dulu; pertimbangkan hapus bila tidak ada roadmap konsumen, atau tambahkan 1 konsumen nyata (mis. ApexsionsCore) agar teruji.

Bukan dead code (lolos verifikasi): `getDatabaseManager()` dipakai `ApexsionsCore/.../WarpManager.java`; `BedrockFormAdapter` dipakai `CustomInputTextGUI`; semua getter hook lain dipakai ≥1 file.

## 4. Duplikasi

- **Kritis — `NativeDialogAdapter.java` (968 baris) byte-identik di 7 plugin** — bukti: `diff` Chat vs Core = IDENTICAL (setelah normalisasi package); ditemukan di `ApexsionsChat`, `ApexsionsCore`, `ApexsionsBattlepass`, `ApexsionsCustomEnchants`, `ApexsionsEconomy`, `ApexsionsFishing`, `ApexsionsMedia` — dampak: ~6.776 baris duplikat; bug fix di satu copy tidak menyebar — rekomendasi: pindahkan ke `ApexsionsCore` sebagai API publik (atau modul `apexsions-dialog` yang di-shade), semua plugin depend ke sana.
- **`AnvilTextInputGUI.java` (46 baris) diduplikasi di 6 plugin** (`ApexsionsChat`, `ApexsionsCore`, `ApexsionsBattlepass`, `ApexsionsCustomEnchants`, `ApexsionsEconomy`, `ApexsionsMedia`) — rekomendasi: ikut dipindah ke modul shared yang sama.
- **Border filler GUI** — `new ItemStack(Material.GRAY_STAINED_GLASS_PANE)` + loop pengisi border diulang di `gui/ChatSettingsGUI.java:99`, `gui/ItemShowcaseGUI.java:48`, `gui/MailDetailGUI.java:110`, `gui/ReportDetailGUI.java:218`, `gui/SocialProfileGUI.java:243` (5×), sementara `MailListGUI`/`ReportListGUI` pakai `createBorderItem` lokal — dampak: inkonsistensi + copy-paste — rekomendasi: tambah `BaseChatGUI.fillBorder(Material)` / `createBorderItem(...)` sekali di `BaseChatGUI` (yang saat ini hanya punya `getInventory()`).
- **Blok `thenAccept` status laporan** — `gui/ReportDetailGUI.java:117,128,139` — bukti: 3 blok ~8 baris nyaris identik (update status → `sendMessage` → `playSound` → `closeInventory`) — rekomendasi: satu method `applyStatusChange(ReportStatus status, Sound sound, String msgKey)`.
- **Pola `loadAndOpen` paginasi** — `gui/MailListGUI.java:32` vs `gui/ReportListGUI.java:32` — bukti: struktur `getPlayerInboxAsync/getOpenReportsAsync → thenAccept → runTask → build → openInventory` sama; diff 70 baris region menunjukkan kemiripan tinggi — rekomendasi: abstract `PaginatedListGUI<T>` di `gui/` dengan `fetchPage()` abstrak.
- **Slot paginasi di `GUIListener`** — `gui/GUIListener.java:53-67` (ReportListGUI) vs `:86-99` (MailListGUI): slot 40=close, 36=prev, 44=next diulang — rekomendasi: `handlePaginationClick(PaginatedListGUI, slot)` terpusat.
- **Default rank `"Wanderer"`** tersebar di `chat/ChatFormatter.java:79,80`, `chat/ChatListener.java:145,220`, `death/DeathMessageFormatter.java:164` — rekomendasi: konstanta `ChatConstants.DEFAULT_RANK` (atau ambil dari config).

## 5. Test Gaps

Test ada (5 file): `GameUnscrambleTest`, `MathExpressionTest` (QuickMathGame), `ProfanityDetectionTest`, `ShowItemTagResolverTest` (ItemShowcaseService), `SpamDetectionTest` — menutupi logika murni di `game/` dan `moderation/`. **Tanpa test:**

| Class | Prioritas | Kasus uji yang disarankan |
|---|---|---|
| `moderation/ModerationEngine.java` | Tinggi | `process()` end-to-end: tiap rule (spam/profanity/ad/hate) → action benar; bypass permission; global mute on/off |
| `chat/ChatFormatter.java` | Tinggi | format dengan/without ApexsionsCore profile; placeholder channel; null-safety saat hook tidak tersedia |
| `chat/MentionParser.java` | Tinggi | parse `@player`, `@all`/`@here` + permission `canUseAllMention`; anti self-mention |
| `channel/ChannelManager.java` + `*Channel` | Sedang | `getPlayerChannel` default; `canSpeak`/`canReceive` per channel; switch channel |
| `game/ChatGameManager.java` | Sedang | `checkAnswer` benar/salah; anti double-claim (`winnerClaimed`); timeout; reward XP |
| `nick/NicknameService.java` | Sedang | validasi panjang/karakter nick; token consume; `findRealName` |
| `database/*Repository.java` | Sedang | round-trip CRUD dengan SQLite in-memory (JUnit + sqlite-jdbc sudah ada di classpath test) |
| `death/DeathMessageFormatter.java` | Rendah | format tiap `DamageCause`; fallback rank |
| `config/ChatConfigManager.java` | Rendah | load default saat file hilang; migrasi legacy path |

Catatan: mockito 5.16.0 sudah di `pom.xml` (scope test) tapi **tidak dipakai** di test mana pun — peluang untuk test `ChatFormatter`/`ModerationEngine` dengan mock `ApexsionsChatPlugin`.

## 6. Error Handling Buruk

- `chat/ChatListener.java:192` — `catch (Exception ignored) {}` — bukti: membungkus `player.playSound(...)` — dampak: rendah (sound gagal = tidak fatal), tapi menghilangkan jejak bila `Sound` enum invalid — rekomendasi: `getLogger().fine(...)` atau validasi enum sekali di config load.
- `chat/MentionParser.java:91` — `catch (Exception ignored) {}` — bukti: sama, `playSound` mention — dampak: rendah — rekomendasi: sama.
- `command/MailCommand.java:111` — `catch (Exception ignored) {}` — bukti: `playSound` notifikasi mail — dampak: rendah — rekomendasi: sama.
- `death/DeathListener.java:42` — `catch (Exception ignored) {}` — bukti: `Sound.valueOf(soundName)` dari config — dampak: **sedang** — typo nama sound di `config.yml` (`sounds.death.sound`) gagal diam-diam selamanya — rekomendasi: validasi `Sound.valueOf` saat config load, log warning sekali.
- `config/ChatConfigManager.java:57` — `catch (Exception ignored) {}` — bukti: fallback `saveResource(legacyPath)` — dampak: sedang — bila kedua save gagal, config hilang tanpa jejak — rekomendasi: `getLogger().warning("Could not save default ...")`.
- `database/ChatDatabaseManager.java:132` — `catch (SQLException e)` hanya `getLogger().severe(...)` lalu lanjut — bukti: `createTables()` gagal → plugin tetap enable dengan skema rusak; semua operasi DB berikutnya gagal — dampak: **tinggi** — rekomendasi: lempar `RuntimeException` / disable plugin bila tabel gagal dibuat.
- `integration/NativeDialogAdapter.java` + `BedrockFormAdapter.java` — `catch (Throwable ignored)` / `catch (Throwable t)` di banyak tempat — bukti: `findClass` menelan semua — dampak: rendah di sini (probing refleksi memang idiomnya), tapi `BedrockFormAdapter.java:73` menelan `Exception` di callback form tanpa log — rekomendasi: minimal `getLogger().fine` di catch non-probing.
- Tidak ditemukan `e.printStackTrace()` / `System.out.println` / `System.err` — bagus.

## 7. Bug Potensial Khas Bukkit/Paper

**Kritis — Bukkit API dari async thread (callback `thenAccept` jalan di `ApexsionsChat-Database-Worker`, bukan main thread):**

- `command/MailCommand.java:99-116` — `thenAccept` memanggil `player.sendMessage(...)`, `target.sendMessage(...)`, `target.playSound(...)`, `target.getLocation()`, `player.getName()` langsung — dampak: race condition / `ConcurrentModificationException` / perilaku undefined di Paper — rekomendasi: bungkus isi callback dengan `Bukkit.getScheduler().runTask(plugin, () -> {...})` seperti yang sudah benar dilakukan di `RealNameCommand.java:39`.
- `command/ReportCommand.java:95-107` — `thenAccept` memanggil `player.sendMessage(...)` dan `notifyStaff(report)`; `notifyStaff` (`ReportCommand.java:118-124`) mengiterasi `Bukkit.getOnlinePlayers()` + `p.hasPermission` + `p.sendMessage` + `p.playSound` + `p.getLocation()` — dampak: sama, kritis — rekomendasi: hop ke main thread dulu.
- `gui/ReportDetailGUI.java:117,128,139` — `thenAccept` memanggil `staff.sendMessage(...)`, `staff.playSound(...)`, `staff.closeInventory()` — dampak: kritis (`closeInventory` dari async = inventory desync) — rekomendasi: `runTask` + cek `staff.isOnline()`.
- `gui/GUIListener.java:124-127` — `thenAccept` memanggil `player.sendMessage(...)` langsung (meski `loadAndOpen` di dalamnya sudah hop ke main dengan benar) — dampak: sedang — rekomendasi: pindahkan `sendMessage` ke dalam `runTask`.

**Sudah benar (pola yang baik, jadikan standar):** `ChatListener.java:183-196` (hop via `runTaskLater` sebelum `sendMessage`/`playSound`), `RealNameCommand.java:39-40`, `MailListGUI.java:36-41`, `ReportListGUI.java:37-42` (hop via `runTask`).

**Perlu verifikasi thread-safety:**

- `chat/ChatListener.java:33` — `onAsyncChat(AsyncChatEvent)` memanggil `KingdomChannel.canSpeak(player)` → `ApexsionsCoreHook.getPlayerRegionKey()` → `ApexsionsCoreAPI.getRegion(uuid)` (plugin lain) — bukti: `channel/KingdomChannel.java:44-51`, `integration/ApexsionsCoreHook.java:79-91` — dampak: tidak diketahui apakah `ApexsionsCoreAPI` thread-safe; bila tidak → race dari async chat thread — rekomendasi: konfirmasi kontrak thread-safety `ApexsionsCoreAPI`, atau cache region per pemain di main thread.
- `game/ChatGameManager.java:141-146` — `Bukkit.broadcast(...)` dipanggil dari `checkAnswer`, yang dipanggil dari `AsyncChatEvent` (`ChatListener.java:35`) — dampak: rendah di Paper modern (Adventure audience thread-safe), tapi `player.getName()` off-main + inkonsisten dengan `grantRewards` yang justru dijaga `Bukkit.isPrimaryThread()` (`ChatGameManager.java:163`) — rekomendasi: seragamkan — pindahkan broadcast ke dalam `runTask` yang sama dengan rewards.
- `nick/NicknameService.java:45-51` — `loadPlayer().thenApply` memanggil `player.getName()` dan `cache.put` di DB thread — dampak: rendah (`ConcurrentHashMap`, nama pemain immutable praktis) — rekomendasi: ambil `player.getName()` sebelum masuk async.

**Scheduler/listener lifecycle — OK:** `onDisable` memanggil `gameManager.stopScheduler()`, `announcementManager.stopScheduler()` (cancel task), `placeholderApiHook.unregister()`, `databaseManager.shutdown()` (`ApexsionsChatPlugin.java:156-170`). Listener tidak perlu di-unregister manual (Bukkit melakukannya saat disable). `asyncExecutor.shutdown()` tanpa `awaitTermination` — minor: tambah `awaitTermination(5, TimeUnit.SECONDS)`.

**Null-safety meragukan:**

- `chat/ChatListener.java:145,220` — `String rank = "<gray>[Wanderer]</gray>";` lalu (kemungkinan) di-overwrite dari `profile` yang bisa null — pola `profile != null ? ... : default` dipakai di `ChatFormatter` (aman), tapi di `ChatListener` perlu cek baris lanjutan tidak ada dereference tanpa guard — rekomendasi: samakan pola dengan `ChatFormatter`.
- `config/ChatConfigManager.java:44-62` — `loadConfig` robust (defaults dari jar + legacy fallback) — baik. Namun bila `saveResource` gagal dua kali (baris 53-57), `YamlConfiguration.loadConfiguration(file)` atas file tidak ada → config kosong tanpa defaults bila `getResource` juga null — edge case, dampak rendah.

## 8. Magic Values (paling berdampak)

- `game/ChatGameManager.java:134` — `final long xp = (rawXp <= 0 || rawXp == 15) ? 150 : rawXp;` — bukti: komentar "Enforce 150 XP for all chat games" — dampak: **tinggi** — nilai config `games.math.reward-xp: 15` / `games.unscramble.reward-xp: 15` (kemungkinan default di `games.yml`) **diam-diam diabaikan** dan dipaksa 150; admin mengira config dihormati — rekomendasi: hapus override; hormati config apa adanya (atau dokumentasikan bila disengaja).
- Default rank `"Wanderer"` tersebar di 4 lokasi (lihat §4) — dampak: sedang — ganti rank default mengharuskan edit 3 file — rekomendasi: konstanta / config `chat.default-rank`.
- Slot GUI hardcode: `ReportDetailGUI` (10=reviewing, 12=resolved, 14=dismissed, 22=back), `GUIListener` (40/38/36/44 paginasi), `MailListGUI.java:33` `pageSize = 21`, `ReportListGUI.java:35` `pageSize = 28` — dampak: sedang — ubah layout = edit banyak file — rekomendasi: pindahkan layout slot ke `config.yml`/`mail.yml`/`reports.yml` atau minimal konstanta bernama per GUI.
- `chat/ChatListener.java:193` — `runTaskLater(..., 40L)` ("2 seconds after join") — dampak: rendah — rekomendasi: config `join-quit-messages.mail-notify-delay-ticks`.
- `database/ChatDatabaseManager.java:60` — `setMaximumPoolSize(1)` SQLite hardcode — dampak: rendah (benar untuk SQLite, tapi tanpa komentar) — rekomendasi: komentar "SQLite = single writer".

## 9. Build Files (`pom.xml`)

- **Dependency mati:** `net.essentialsx:EssentialsX:2.20.1` (scope `provided`) — bukti: 0 referensi `essentials` di `src/main` (case-insensitive) — dampak: noise + waktu resolve; `plugin.yml` juga mencantumkan `Essentials` di `softdepend` — rekomendasi: hapus dari keduanya, atau implementasikan integrasi yang dijanjikan.
- **`system` scope untuk ApexsionsCore** — `pom.xml: ApexsionsCore` memakai `<scope>system</scope>` + `systemPath=${project.basedir}/../ApexsionsCore/target/ApexsionsCore-1.0.0.jar` — dampak: **sedang-tinggi** — deprecated di Maven, build gagal bila jar belum di-`package` manual, tidak reproducible di CI — rekomendasi: install ApexsionsCore ke repo Maven lokal/internal (`mvn install`) lalu pakai scope `provided` normal.
- **Versi JUnit tidak konsisten antar plugin:** ApexsionsChat & ApexsionsCore pakai `5.12.0`, sementara Battlepass/Economy/Shop pakai `5.10.2`; mockito hanya ada di Chat & Core (`5.16.0`) — dampak: rendah, tapi inkonsistensi — rekomendasi: parent pom / BOM untuk `paper-api`, `junit`, `mockito`, `hikari` (hikari untungnya konsisten `6.2.1`).
- **Konvensi versi paper-api ganda:** sebagian plugin hardcode `1.21.4-R0.1-SNAPSHOT`, sebagian pakai property `${paper.api.version}` / `${paper.version}` (Fishing, Media, Shop, CustomEnchants) — dampak: rendah — rekomendasi: samakan ke property di parent pom.
- Shade config benar: HikariCP/sqlite/postgresql/caffeine (default `compile`) di-shade + direlokasi ke `com.apexsions.chat.libs.*` — baik, menghindari konflik antar plugin. Kedua driver DB (sqlite + postgres) memang dipakai (`ChatDatabaseManager` mendukung `database.type: SQLITE/POSTGRESQL`) — bukan bloat.
- `maven.compiler.release=21` + `api-version: '1.21'` di plugin.yml — konsisten dengan target Paper 1.21.4/26.2 yang diklaim.

---

## Skor Kesehatan Kode: **6/10**

Struktur paket dan disiplin config/SQL-nya bagus, tetapi bug konkurensi nyata (Bukkit API dari thread pool database di 4 lokasi), satu class 968 baris yang di-copy-paste identik ke 7 plugin, dan magic value yang diam-diam menimpa config membuat skor tertahan — semuanya bisa diperbaiki tanpa mengubah arsitektur.
