# Multi-Developer Collaboration & GitHub Sync Protocol

Aturan ini wajib ditaati oleh AI Agent untuk workspace Apexsions:

1. **Selalu Sinkronisasi GitHub Terlebih Dahulu (Git Fetch & Pull)**:
   - Sebelum menganalisis atau mengubah source code / konfigurasi apa pun, AI Agent harus selalu menjalankan:
     ```powershell
     git fetch origin
     git log HEAD..origin/main --oneline
     ```
   - Jika terdapat commit baru dari developer lain atau owner di GitHub (`origin/main`), AI Agent **wajib langsung menarik perubahan terbaru** (`git pull --ff-only origin main`) dan menerapkannya ke proyek di dalam root workspace.
   - Jangan pernah membuat asumsi atau menulis kode di atas branch yang tertinggal (*stale branch*).

2. **Isolasi Workspace Ketat (Strict Workspace Isolation)**:
   - DILARANG KERAS mengakses, memodifikasi, atau menyalin file ke direktori mana pun di luar repository/project root.
   - Seluruh source code, config, dan file binary JAR (`build/libs/`, `plugins/`) hanya dikelola di dalam workspace repository root.

3. **Git Safety & Pull Request Mandate (Pencabutan Auto-Push ke Main)**:
   - **DILARANG KERAS push langsung ke branch `main` atau `master`.**
   - Setiap tugas wajib dikerjakan pada branch khusus (`audit/YYYY-MM-roundN`, `feat/...`, `fix/...`) dan diserahkan melalui Pull Request (PR).
   - Seluruh mandate lama yang menyuruh auto-push ke branch main **RESMI DICABUT dan DIGANTI**.
   - Pengecualian hanya jika user secara eksplisit memberikan instruksi tertulis "push ke main" di pesan pada sesi saat itu.
   - Sebelum mengajukan PR atau commit, periksa kembali apakah ada commit baru yang masuk dari developer lain selama proses pengerjaan (`git fetch origin`) untuk mencegah konflik.

4. **Integritas Kode & Arsitektur**:
   - Mematuhi seluruh standar di `GEMINI.md` dan `AGENTS.md`.
   - Menjaga modularitas 9 plugin di dalam folder `plugins/` (`ApexsionsCore`, `ApexsionsChat`, `ApexsionsEconomy`, `ApexsionsBattlepass`, `ApexsionsShop`, `ApexsionsMedia`, `ApexsionsCrates`, `ApexsionsCustomEnchants`, `ApexsionsFishing`).
   - Menggunakan Kyori Adventure + MiniMessage, Paper 26.2 API, Java 21, dan HikariCP async.
   - Mengikuti **Cloud-First Build & Pull Rule**: gunakan GitHub Actions (`.github/workflows/build.yml` + `scripts/cloud_deploy.py`) untuk build/test/staging JAR ke Raznar dan `scripts/vps_sync_web.sh` untuk tarik `Website/` ke VPS agar tidak membebani laptop dan kuota lokal (fallback lokal `.\Minecraft\build.ps1 <PluginName> -Offline` hanya bila offline/debug spesifik).

5. **Validasi Sebelum Deploy ke Produksi (No Trial-and-Error on Live Server)**:
   - DILARANG KERAS melakukan trial-and-error, eksperimen arsitektur, atau live-debugging langsung di server remote / VPS production.
   - Validasi web (`php -l`, autoloader, route) dilakukan lokal sebelum push; validasi plugin Minecraft dijalankan lewat CI GitHub Actions (unit test + Maven package) sebelum staging ke `/plugins/update/`.
   - Deployment ke VPS (`scripts/vps_sync_web.sh`) atau restart Raznar hanya dilakukan sebagai langkah akhir *clean deployment* saat tidak mengganggu pemain aktif.

6. **Integritas Brand & Nama Server (Strict Brand Identity)**:
   - Nama resmi server adalah murni **Apexsions** (bukan `Apexsions Network`, `Apexsions Kingdom`, `Apexsions SMP`, dll).
   - Tagline resmi server adalah **The Peak Civilizations**.
   - DILARANG KERAS menambahkan embel-embel atau variasi kata buatan pada nama brand server di dalam kode, template UI/Blade, pesan chat, konfigurasi, maupun dokumentasi.

7. **Stabilitas Runtime Paper & Shutdown Safety**:
   - **Dilarang `player.addPassenger(...)` untuk nameplate/kosmetik:** Memblokir semua `teleport`/`teleportAsync` (`/lobby`, `/mvtp`, `/tpa`, `/home`) di Paper. Wajib pakai floating `TextDisplay` + `setTeleportDuration(...)`.
   - **Dilarang schedule task Bukkit/async di `onDisable()`:** Memicu `IllegalPluginAccessException` dan menggagalkan flush data/penutupan HikariCP. Wajib flush sinkron + bungkus setiap shutdown step dengan `safeShutdown(...)`.
