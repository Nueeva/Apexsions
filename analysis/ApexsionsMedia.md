# Analisis Kode Statis — ApexsionsMedia

**Tanggal:** 2026-10-02 · **Metode:** read-only (baca file + grep, tanpa compile) · **Cakupan:** `Minecraft/plugins/ApexsionsMedia/`, 34 file Java, 5.426 baris, `src/test` kosong.

## Ringkasan

Plugin ini terstruktur rapi (paket `banner`, `creator`, `engine`, `gui`, `api`) dan bagian banner cukup disiplin soal threading (operasi world selalu via `Bukkit.getScheduler().runTask`). Tidak ada `printStackTrace`/`System.out`, SQL memakai prepared statement, dan versi dependency konsisten antar plugin.

Namun ada **3 bug fungsional nyata**, **1 god class 968 baris**, **duplikasi masif lintas plugin** (input-GUI stack disalin ke ±7 plugin), **0 test**, dan **shade tanpa relocation** yang berisiko konflik classpath di server multi-plugin.

---

## 1. God classes / oversized

**`creator/gui/input/NativeDialogAdapter.java:1` — 968 baris — bukti:** 1 file berisi 3 backend dialog lengkap via reflection (NightCore/Paper/Bungee). Method >80 baris: `showNightCoreInput` :111–294 (~184 baris), `showPaperInput` :329–505 (~177 baris), `showBungeeInput` :792–953 (~162 baris). **Dampak:** hampir mustahil di-review/di-debug; perubahan 1 backend berisiko merusak 2 lainnya. **Rekomendasi:** pecah menjadi interface `DialogBackend` + `NightCoreDialogBackend` / `PaperDialogBackend` / `BungeeDialogBackend`, dan `DialogReflectionUtil` untuk helper reflection (`createTextInput`, `fillParameters`, dll). `NativeDialogAdapter` tinggal dispatcher ~80 baris.

**`command/MediaCommand.java:1` — 383 baris — bukti:** 9 handler subcommand + tab-complete dalam 1 class. **Dampak:** sedang. **Rekomendasi:** ekstrak tiap subcommand ke class `MediaSubcommand` (map `String -> handler`) atau minimal pecah handler besar ke file terpisah.

**`creator/command/CreatorCommand.java:33` — `onCommand` 178 baris (33–211) — bukti:** switch 7 cabang, tiap cabang inline. **Dampak:** sulit ditest; logika `admin` bercampur logika user. **Rekomendasi:** `CreatorAdminCommand` terpisah + handler per subcommand.

**`creator/gui/CreatorHubGUI.java:57` — `render()` 120 baris (57–177); :179 `handleClick()` 88 baris (179–267).** **Rekomendasi:** ekstrak builder item (`CreatorGuiItems`) dan pecah `handleClick` per slot.

**`creator/service/CreatorManager.java:147` — `processVideoSubmission` 114 baris (147–261).** **Rekomendasi:** ekstrak pipeline: `checkOwnership`, `checkAge`, `checkHashtag`, `findMatchingTier`, `grantRewards`.

**`creator/service/YouTubeService.java:53` — `validateVideo` 94 baris (53–147).** **Rekomendasi:** ekstrak `parseVideoResponse(JsonObject)`.

Tidak ada class dengan >20 field (maks: `MediaBanner` 13 field) — aman.

## 2. Import malas (FQN inline padahal bisa di-import)

- `ApexsionsMediaPlugin.java:65` — `com.apexsions.media.api.ApexsionsMediaProvider.register(new com.apexsions.media.api.ApexsionsMediaAPIImpl(this));`
- `ApexsionsMediaPlugin.java:78` — `com.apexsions.media.api.ApexsionsMediaProvider.unregister();`
- `command/MediaCommand.java:54` — `new com.apexsions.media.gui.MediaAdminGUI(plugin, p).open();`
- `creator/session/ChatInputSessionManager.java:34` — `com.apexsions.media.creator.gui.input.MediaInputManager.openInput(`
- `listener/MediaInteractListener.java:153` — `instanceof com.apexsions.media.gui.MediaAdminGUI adminGUI`
- Bonus (non-apexsions, pola sama): `engine/ImageRenderer.java:27` — `com.github.benmanes.caffeine.cache.RemovalCause.values();`; `NativeDialogAdapter.java` memakai `java.lang.reflect.Array`, `org.bukkit.event.Listener`, `org.bukkit.plugin.EventExecutor`, `org.bukkit.event.HandlerList` secara inline.

**Dampak:** rendah (gaya). **Rekomendasi:** tambahkan import biasa; untuk `ImageRenderer`, blok try/catch `RemovalCause.values()` tampaknya sisa hack classloading — hapus jika tidak perlu.

## 3. Dead code (terverifikasi 0 referensi di seluruh `Minecraft/plugins/`)

- `ApexsionsMediaPlugin.java:92` — `getInstance()` + field `instance` statis: **0 pemanggil**. Instance disimpan/dinull-kan tanpa guna.
- `creator/service/CreatorManager.java:86` — `getCachedProfile(UUID)`: 0 pemanggil.
- `creator/service/CreatorManager.java:305,309` — `getYouTubeService()`, `getTikTokService()`: 0 pemanggil.
- `engine/ImageRenderer.java:165,169` — `CustomMapRenderer.resetForPlayer()`, `resetAll()`: 0 pemanggil. **Akibatnya `renderedPlayers` tidak pernah dibersihkan → tumbuh tanpa batas (lihat §7).**
- `banner/MediaBanner.java` — setter mati: `setWorldName`, `setX`, `setZ`, `setSource`, `setFacing` (0 pemanggil); `getLocation()` juga 0 pemanggil di src.
- `creator/gui/input/CustomInputTextGUI.java` — kedua konstruktor + method instance `open()`: 0× `new CustomInputTextGUI` di repo.
- `creator/gui/input/CustomInputTextGUI.java:87,105` — `openNumeric()`, `openDouble()`: 0 pemanggil.
- `creator/gui/input/MediaInputManager.java:11` — overload `openInput(..., boolean numericOnly, ...)`: 0 pemanggil **dan mengabaikan parameter `numericOnly`** (seharusnya merute ke `openNumeric`).
- `creator/gui/input/AnvilTextInputGUI.java` — `@Deprecated`, 0 pemakaian; `getInventory()` return `null` (NPE jika pernah dipakai sebagai holder).
- `creator/session/ChatInputSessionManager.java` — `activeSessions` **tidak pernah di-`put`** (0 hasil grep): `hasActiveSession()` selalu false, `handleChatInput()` tak pernah terpanggil, mekanisme expiry/sesi mati total. Class ini hanya pass-through ke `MediaInputManager`. `CreatorEventListener.onAsyncChat` (:26) adalah jalur mati.
- Unused import: `creator/command/CreatorCommand.java:8` (`org.bukkit.Bukkit`), `creator/service/TikTokService.java:18` (`java.util.regex.Matcher`).

**Rekomendasi:** hapus yang mati; untuk `ChatInputSessionManager` pilih salah satu: perbaiki (isi `activeSessions` + enforce expiry) atau hapus dan pakai `CustomInputTextGUI` langsung.

## 4. Duplikasi

- **Duplikasi lintas plugin (terbesar):** stack input-GUI (`AnvilTextInputGUI`, `CustomInputTextGUI`, `BedrockFormAdapter`, `NativeDialogAdapter` 968 baris, `*InputManager`) disalin hampir identik ke ±7 plugin (Battlepass, Chat, Core, CustomEnchants, Economy, Fishing, Media). `PlayerResolver` (Media: 155 baris) ada di 8 plugin. **Dampak:** bug diperbaiki di 1 plugin tetap hidup di 7 lainnya. **Rekomendasi:** ekstrak ke modul/shared library (mis. `ApexsionsCore` API atau plugin `ApexsionsLib`): satu `DialogService` + satu `PlayerResolver`.
- `engine/ImageRenderer.java:42` vs `:73` — `detectDimensions` dan `loadAndProcessTiles` menduplikasi ~20 baris logika load URL-vs-file. **Rekomendasi:** `private BufferedImage loadImage(String source, File dataFolder)`.
- `creator/service/YouTubeService.java` vs `TikTokService.java` — builder `HttpClient`, pola `sendAsync`/`exceptionally` duplikat ±30 baris. **Rekomendasi:** `HttpJsonClient` bersama.
- `banner/MediaBannerManager.java:322` `getBanners()` vs `:326` `getAllBanners()` — duplikat trivial; API memakai keduanya.
- `banner/MediaBannerManager.initDatabase` vs `creator/database/CreatorRepository.initDatabase` — setup Hikari duplikat. **Rekomendasi:** `DatabaseFactory`.
- `command/MediaCommand.filter()` vs `creator/command/CreatorCommand.filter()` — helper tab-complete identik. **Rekomendasi:** `CommandUtils`.

## 5. Test gaps

`src/test` **tidak ada sama sekali** (0 file). Yang paling butuh test, berurutan:

1. `YouTubeService.extractVideoId` — pure function regex; kasus: `youtu.be/xxx`, `watch?v=`, `shorts/`, `embed/`, raw 11-char id, URL invalid → null.
2. `CreatorManager` tier matching — batas: 199 vs 200 views untuk tier bronze; pilih tier tertinggi yang eligible.
3. `MediaBanner.getBoundingBox` — matematika murni per `BlockFace` (NORTH/SOUTH/WEST/EAST).
4. `ImageRenderer` tile splitting — pure `java.awt`; tanpa server.
5. `CreatorRepository` — SQLite file sementara; kasus: save→load roundtrip, klaim ganda `video_id` UNIQUE.
6. MiniMessage escaping — judul video YouTube/TikTok yang mengandung `<tag>` tidak boleh diinterpretasi (lihat §7).

## 6. Error handling

Kabar baik: tidak ada `printStackTrace`/`System.out`; `MediaBannerManager`/`CreatorRepository` log via `plugin.getLogger().severe` dengan konteks. Masalah:

- `creator/gui/input/NativeDialogAdapter.java` — ±15× `catch (Throwable ignored) {}`. Untuk deteksi fitur (:42,:46,:53) wajar; tapi :246, :391, :442, :500 menelan error **di jalur handling respons dialog** → buta saat debug. **Rekomendasi:** log `Level.FINE` minimal di jalur non-deteksi.
- `engine/ImageRenderer.java:42` — `detectDimensions` menelan semua exception → return 1×1 diam-diam; `MediaCommand` lalu membuat banner 1×1 tanpa tahu URL/file bermasalah. **Rekomendasi:** kembalikan `Optional<Dimension>` / lempar dengan pesan.
- `command/MediaCommand.java:117,254` — `catch (IllegalArgumentException ignored) {}`: mode klik invalid diam-diam jadi default; user tidak diberi tahu. **Rekomendasi:** kirim pesan "mode tidak valid".
- `creator/database/CreatorRepository.java:185` — `saveClaim` menelan exception (termasuk pelanggaran UNIQUE) lalu future selesai normal → pemanggil mengira klaim tersimpan (lihat bug kritis §7).

## 7. Bug potensial khas Bukkit/Paper

**KRITIS — reward tanpa persist:** `CreatorManager.java:233-237` — alur `isVideoClaimed(...)` → `saveClaim(claim).thenRun(() -> dispatchRewards(...))`. `saveClaim` menelan exception (duplikat `video_id`, `dataSource` null) dan future tetap sukses → **reward dikirim walau klaim gagal tersimpan → video bisa diklaim berulang**. **Rekomendasi:** `saveClaim` kembalikan `CompletableFuture<Boolean>`; hanya dispatch jika true; idealnya `INSERT ... ON CONFLICT(video_id) DO NOTHING` + cek rowcount agar atomik.

**KRITIS — Bukkit API dari async thread:** `CreatorManager.processVideoSubmission` memanggil `player.sendMessage`/`player.playSound` di dalam rantai `CompletableFuture` (ForkJoinPool), mis. baris :131, :139, :145, :158, :164, :172, :177, :185, :190, :196, :202–204, :213, :220. Pola sama di `CreatorCommand.java` (`thenAccept`/`thenRun`: :82–86, :96–99, :118–124, :141–147, :175–177, :189–192) dan `CreatorHubGUI.java` (`unlinkPlatform(...).thenRun(...)` :205, `startLinking(...).thenAccept(...)` :216+, :237+ menyentuh player + `loadAndBuild()`). Player/Inventory API tidak thread-safe. **Rekomendasi:** bungkus semua sentuhan Bukkit dalam `Bukkit.getScheduler().runTask(plugin, ...)` seperti yang sudah benar dilakukan di `dispatchRewards` (:262).

**TINGGI — expiry kode verifikasi tidak pernah ditegakkan:** `CreatorManager.startLinking` (:94–97) set `pendingVerifyExpiry` dari config `verification-code-timeout-minutes`, tapi `verifyLinking` (:108) tidak pernah membandingkan waktu → kode berlaku selamanya. Config key mati.

**TINGGI — URL video rusak:** `YouTubeService.java:133` — `"https://www.youtube.com/watch?v= " + videoId` (spasi literal setelah `v=`), lalu `.trim()` hanya memangkas ujung → `video_url` tersimpan sebagai `watch?v= abc123…` (spasi di tengah). **Rekomendasi:** hapus spasi.

**TINGGI — I/O jaringan di main thread:** `MediaCommand.java:100` — `detectDimensions()` membuka `url.openStream()` (tanpa timeout) di thread command (main) → server freeze jika URL lambat/mati. **Rekomendasi:** jalankan async, kirim pesan "memproses…" dulu, lanjutkan saat selesai.

**SEDANG:**
- `ImageRenderer.java:73` — `url.openStream()` tanpa connect/read timeout di thread async; bisa menggantung selamanya dan menghabiskan common pool. **Rekomendasi:** `URLConnection` dengan timeout 10 dtk + batas ukuran.
- `NativeDialogAdapter.java:940` — `dummyListener` untuk dialog Bungee hanya di-unregister saat input diterima; jika pemain quit/menutup dialog, listener bocor permanen. **Rekomendasi:** unregister juga di `PlayerQuitEvent`/timeout.
- `MediaInteractListener.java:72-77,104-113` — `banner.getId()` dan `link` (input admin) diinterpolasi mentah ke `MiniMessage.deserialize` → injeksi tag; `ClickEvent.openUrl(link)` tanpa validasi skema. **Rekomendasi:** escape via `MiniMessage.escapeTags()` / batasi ke `http(s)://`.
- `MediaBannerManager.java:79-101` — satu baris DB korup (`BlockFace.valueOf`/`ClickMode.valueOf` gagal) melempar di dalam loop → outer catch menggagalkan **seluruh** load banner. **Rekomendasi:** try/catch per baris.
- TikTok linking (`CreatorManager.java:122-128`) otomatis "terverifikasi" tanpa bukti kepemilikan, sementara YouTube wajib kode di deskripsi channel — model trust tidak konsisten (keputusan desain, tapi perlu disadari).
- `YouTubeService.java:160` — `forHandle=` + handle tanpa URL-encode → handle berkarakter khusus merusak URL.

**RENDAH:**
- `MediaRaytraceService.tick()` (:43-52) membaca 5–6 key config per pemain per tick (tiap 3 tick) — cache di field + reload.
- `ImageRenderer.CustomMapRenderer.renderedPlayers` tak pernah dibersihkan (reset methods mati, §3) — set UUID tumbuh per tile per pemain.
- `MediaInteractListener.cooldowns` (:35) tak pernah dievakuasi.
- Config key yang didokumentasikan tapi tidak dibaca kode: `raytrace.particles.count`, `raytrace.particles.offset`, `interaction.default-mode`, `interaction.sound-feedback`, `interaction.sound-name`, `database.sqlite.file`, `creator.enabled`, `creator.youtube.enabled`, `creator.tiktok.enabled`.
- `onDisable` sudah benar (stop raytrace, shutdown banner/creator, scheduler+listener otomatis dibersihkan Bukkit). Namun `CustomInputTextGUI.pendingChatFallbacks`/`listenerRegistered` statis menyimpan referensi plugin lama saat reload.

## 8. Magic values

Paling berdampak:
- `MediaCommand.java:104-105,272-276` + `ImageRenderer.java` — batas 10×10 tile dan 128 px/tile hardcode di 3 tempat (duplikasi antar file).
- `CreatorManager.java:94` — `"APEX-" + (1000 + new Random().nextInt(9000))` — format/panjang kode verifikasi hardcode.
- `MediaInteractListener.java:88` — default cooldown `2L` detik (ada di config, tapi default tersebar).
- `MediaCommand.java:104,282` — literal `"none"/"null"/"clear"/"remove"` sebagai sentinel hapus link (duplikasi logika di 2 handler).
- `CreatorManager.java:228` — `UUID.randomUUID().toString().substring(0, 12)` — panjang claim-id arbitrer.
- Permission string duplikat literal: `"apexsionsmedia.admin"` (`MediaCommand.java:33`), `"apexsionsmedia.interact"` (`MediaInteractListener.java:79`) — jadikan konstanta.
- `plugin.yml` — usage `/media` hanya mencantumkan `<create|delete|list|info|setlink|reload>`, padahal ada `place/copy/moveto/resize/admin/link`.

## 9. Build files (`pom.xml`)

- **Gson dipakai tapi tidak dideklarasikan:** `YouTubeService`/`TikTokService` import `com.google.gson.*`, tapi pom tidak mencantumkan gson — resolve hanya via transitif (rapuh; bisa hilang saat dependency lain update). **Rekomendasi:** tambahkan `com.google.code.gson:gson` eksplisit.
- **Shade tanpa relocation (masalah terbesar build):** `maven-shade-plugin` tanpa `<relocations>` — verifikasi isi jar: `com/zaxxer/*` (88 entri), `com/github/benmanes/*`, `org/sqlite/*`, `org/postgresql/*` ter-shade di package asli. Semua plugin Apexsions me-shade lib yang sama → konflik classpath di server (versi dimuat tergantung urutan plugin). **Rekomendasi:** relocate ke `com.apexsions.media.libs.*`.
- Versi dependency **konsisten** antar plugin (HikariCP 6.2.1, sqlite-jdbc 3.49.1.0, postgresql 42.7.5, caffeine 3.2.0, paper-api 1.21.4) — bagus.
- Repo `sonatype` snapshots dideklarasikan tapi tidak ada dependency snapshot — bisa dihapus.
- `postgresql` + `sqlite-jdbc` selalu di-shade walau hanya satu backend dipakai — jar bloat; pertimbangkan scope/profil.

---

## Skor kesehatan kode: **5/10**

Struktur paket dan kehati-hatian threading di modul banner sudah baik, tetapi ada bug kritis logika klaim (reward tanpa persist), nol test, satu god class 968 baris, dan duplikasi masif lintas plugin yang membuat setiap perbaikan harus diulang 7 kali.
