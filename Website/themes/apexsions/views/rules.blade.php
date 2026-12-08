@extends('layouts.app')

@section('title', 'Peraturan Server & Sistem Pencegahan | Apexsions')
@section('description', 'Peraturan resmi server Minecraft Apexsions: tata krama chat, integritas gameplay, etika perang kerajaan, perlindungan wilayah, dan matriks sanksi.')

@section('content')
    <nav aria-label="Breadcrumb">
        <ol class="apx-breadcrumb">
            <li><a href="{{ route('home') }}" data-i18n="nav_home">Beranda</a></li>
            <li aria-hidden="true">/</li>
            <li class="text-main fw-semibold" aria-current="page" data-i18n="rules_breadcrumb">Peraturan Server</li>
        </ol>
    </nav>

    <header class="apx-page-head">
        <div>
            <h1 data-i18n="rules_header_title">Peraturan Resmi Peradaban Apexsions</h1>
            <p data-i18n-html="rules_header_desc">
                Demi menjaga kompetisi yang adil dan kenyamanan seluruh pemain, setiap warga terikat oleh aturan berikut. Seluruh pasal didukung oleh <strong>sistem pencegahan otomatis server</strong> dan audit staf.
            </p>
        </div>
    </header>

    <nav class="apx-jump-nav" aria-label="Navigasi Bagian Peraturan">
        <a href="#pillar-chat" class="apx-btn apx-btn-outline" data-i18n="rules_nav_chat">I. Chat &amp; Sosial</a>
        <a href="#pillar-gameplay" class="apx-btn apx-btn-outline" data-i18n="rules_nav_gameplay">II. Gameplay &amp; Fair Play</a>
        <a href="#pillar-ethics" class="apx-btn apx-btn-outline" data-i18n="rules_nav_ethics">III. Etika &amp; Integritas</a>
        <a href="#pillar-security" class="apx-btn apx-btn-outline" data-i18n="rules_nav_security">IV. Keamanan &amp; Hukum</a>
        <a href="#pillar-sanctions" class="apx-btn apx-btn-outline" data-i18n="rules_nav_sanctions">Matriks Sanksi</a>
    </nav>

    <!-- Pillar I -->
    <section class="apx-panel apx-rule-block overflow-hidden" id="pillar-chat" aria-labelledby="p1-heading">
        <div class="apx-panel-head">
            <h2 id="p1-heading" data-i18n="rules_p1_title">I. Aturan Komunikasi &amp; Etika Chat</h2>
            <span class="apx-tag" data-i18n="rules_p1_tag">Bagian Pertama</span>
        </div>
        <div class="apx-rule-list">
            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r1_1_title">1. Spam, Flood &amp; Huruf Kapital Berlebihan</h3>
                    <span class="apx-tag apx-tag--warn" data-i18n="rules_s_mute">Sanksi: Mute</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r1_1_desc">Dilarang mengirim pesan berulang dalam tempo cepat, memenuhi chat dengan simbol kosong, atau memakai Caps-Lock berlebihan yang mengganggu pemain lain.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r1_1_prev">Modul <code>SpamChecker</code> menerapkan batas 3 pesan per 4 detik (jeda 1,2 detik), deteksi kemiripan Levenshtein 80%, serta peredam otomatis Caps-Lock.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r1_2_title">2. Bahasa Kasar, Provokasi &amp; Konten Tidak Pantas</h3>
                    <span class="apx-tag apx-tag--warn" data-i18n="rules_s_warn_mute">Sanksi: Peringatan / Mute</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r1_2_desc">Dilarang memakai makian vulgar, percakapan seksual eksplisit, atau provokasi toksik di chat global, chat kerajaan, maupun pesan pribadi.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r1_2_prev"><code>ProfanityChecker</code> dengan normalisasi leetspeak menyensor kata terlarang secara otomatis sebelum tampil di layar publik.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r1_3_title">3. Bullying, Perilaku Toksik &amp; Pelecehan Personal</h3>
                    <span class="apx-tag apx-tag--danger" data-i18n-html="rules_s_mute_tempban">Sanksi: Mute &middot; Temp Ban</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r1_3_desc">Dilarang mengintimidasi atau melecehkan warga lain secara personal. Rivalitas antar-kerajaan tetap berada dalam koridor permainan.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r1_3_prev">Perintah <code>/report &lt;player&gt; &lt;alasan&gt;</code> membekukan 50 baris chat terakhir ke antrean <code>StaffReportsDesk</code> tanpa celah manipulasi tangkapan layar.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r1_4_title">4. Ujaran Kebencian &amp; Pelecehan SARA / Keluarga</h3>
                    <span class="apx-tag apx-tag--danger" data-i18n="rules_s_perm_ban">Sanksi: Permanent Ban</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r1_4_desc">Dilarang tanpa pengecualian melontarkan ujaran kebencian SARA, menistakan simbol negara, atau menghina keluarga pemain lain.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r1_4_prev"><code>HateSpeechChecker</code> memblokir pesan secara instan, mengirim peringatan prioritas ke staf, dan menghentikan akses chat pelanggar.</div>
                </div>
            </article>
        </div>
    </section>

    <!-- Pillar II -->
    <section class="apx-panel apx-rule-block overflow-hidden" id="pillar-gameplay" aria-labelledby="p2-heading">
        <div class="apx-panel-head">
            <h2 id="p2-heading" data-i18n="rules_p2_title">II. Gameplay, Integritas Wilayah &amp; Fair Play</h2>
            <span class="apx-tag" data-i18n="rules_p2_tag">Bagian Kedua</span>
        </div>
        <div class="apx-rule-list">
            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r2_1_title">1. Cheat, Hack Client &amp; Modifikasi Ilegal</h3>
                    <span class="apx-tag apx-tag--danger" data-i18n="rules_s_perm_ban">Sanksi: Permanent Ban</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r2_1_desc">Dilarang memakai X-Ray (mod atau texture pack), Baritone, Litematica Printer otomatis, Auto-Clicker, Killaura, Fly, Speed, atau free-cam tidak resmi.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r2_1_prev">Anti-Xray native menyamarkan ore bawah tanah, membatasi raytrace dan CPS, serta mendeteksi anomali paket pergerakan server-side.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r2_2_title">2. Eksploitasi Bug, Glitch &amp; Duplikasi Item</h3>
                    <span class="apx-tag apx-tag--danger" data-i18n-html="rules_s_rollback_permban">Sanksi: Rollback &middot; Permanent Ban</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r2_2_desc">Dilarang memanfaatkan celah Minecraft atau plugin untuk menggandakan item maupun saldo Rupiah. Laporkan bug yang ditemukan ke staf.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r2_2_prev"><code>ApexsionsEconomy</code> menjalankan transaksi atomik ACID dengan lock per-transaksi agar item dan saldo tidak bisa digandakan.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r2_3_title">3. Griefing &amp; Pencurian di Luar Perang Resmi</h3>
                    <span class="apx-tag apx-tag--danger" data-i18n-html="rules_s_rollback_tempban">Sanksi: Rollback Wilayah &middot; Temp Ban</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r2_3_desc">Dilarang merusak atau mencuri di wilayah klaim kerajaan maupun rumah warga lain tanpa izin, kecuali saat jadwal resmi Kingdom War berlangsung.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r2_3_prev"><code>ClaimProtectionListener</code> (<code>/claim</code>, <code>/trust</code>, <code>/claim info</code>) membatalkan otomatis bongkar blok, cairan, dan buka peti oleh pemain luar.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r2_4_title">4. Eksploitasi Redstone &amp; Mesin Lag</h3>
                    <span class="apx-tag apx-tag--warn" data-i18n-html="rules_s_confiscate_tempban">Sanksi: Sita Mesin &middot; Temp Ban</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r2_4_desc">Dilarang membangun clock loop redstone tanpa saklar pemutus atau rangkaian yang sengaja menurunkan TPS server.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r2_4_prev">Redstone Watchdog membekukan otomatis sirkuit loop yang melewati batas frekuensi per tick demi kestabilan 20 TPS.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r2_5_title">5. Combat Logging (Keluar Saat Bertarung)</h3>
                    <span class="apx-tag apx-tag--warn" data-i18n-html="rules_s_death_drop">Sanksi: Kematian Otomatis &middot; Drop Item</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r2_5_desc">Dilarang sengaja keluar dari server saat sedang dalam pertarungan PvP aktif untuk menghindari kematian atau kehilangan barang.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r2_5_prev"><code>CombatTag</code> mengunci status tempur 15 detik; disconnect saat aktif langsung mengeksekusi karakter dan menjatuhkan inventory.</div>
                </div>
            </article>
        </div>
    </section>

    <!-- Pillar III -->
    <section class="apx-panel apx-rule-block overflow-hidden" id="pillar-ethics" aria-labelledby="p3-heading">
        <div class="apx-panel-head">
            <h2 id="p3-heading" data-i18n="rules_p3_title">III. Etika, Integritas Akun &amp; Staf</h2>
            <span class="apx-tag" data-i18n="rules_p3_tag">Bagian Ketiga</span>
        </div>
        <div class="apx-rule-list">
            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r3_1_title">1. Berbohong ke Staf &amp; Ban Evasion</h3>
                    <span class="apx-tag apx-tag--danger" data-i18n="rules_s_blacklist">Sanksi: Blacklist Permanen</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r3_1_desc">Dilarang memalsukan bukti laporan atau memakai akun alternatif untuk bermain saat akun utama sedang dihukum.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r3_1_prev">Pemeriksaan UUID dan jejak koneksi IP mendeteksi keterkaitan akun alternatif dan menolak akses secara otomatis.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r3_2_title">2. Batasan Multi-Akun (Alt Accounts)</h3>
                    <span class="apx-tag apx-tag--warn" data-i18n="rules_s_freeze_alt">Sanksi: Pembekuan Akun Alt</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r3_2_desc">Maksimal 2 akun Minecraft pribadi per pemain. Dilarang memakai akun alt untuk menimbun starter kit, manipulasi vote, atau lelang.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r3_2_prev">Protokol <code>/link</code> membatasi satu akun Minecraft terverifikasi per akun portal web.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r3_3_title">3. Penyamaran Identitas Staf</h3>
                    <span class="apx-tag apx-tag--danger" data-i18n-html="rules_s_mute_tempban">Sanksi: Mute &middot; Temp Ban</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r3_3_desc">Dilarang meniru nama, prefix, atau berpura-pura menjadi staf (Ancestor, Architect, Overseer, Warden, Herald) untuk menipu pemain lain.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r3_3_prev"><code>ranks.yml</code> memblokir perubahan <code>/nick</code> yang mengandung kata kunci kasta staf.</div>
                </div>
            </article>
        </div>
    </section>

    <!-- Pillar IV -->
    <section class="apx-panel apx-rule-block overflow-hidden" id="pillar-security" aria-labelledby="p4-heading">
        <div class="apx-panel-head">
            <h2 id="p4-heading" data-i18n="rules_p4_title">IV. Keamanan, Iklan &amp; Kepatuhan Hukum</h2>
            <span class="apx-tag" data-i18n="rules_p4_tag">Bagian Keempat</span>
        </div>
        <div class="apx-rule-list">
            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r4_1_title">1. Promosi Server Luar Tanpa Izin</h3>
                    <span class="apx-tag apx-tag--danger" data-i18n-html="rules_s_perm_mute_ban">Sanksi: Mute Permanen &middot; Ban</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r4_1_desc">Dilarang menyebarkan IP server Minecraft lain, link Discord luar, atau promosi komersial tanpa persetujuan pengelola.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r4_1_prev"><code>AdvertisementChecker</code> memindai alamat IPv4, domain, dan undangan Discord luar secara real-time lalu membatalkan pesan.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r4_2_title">2. Doxxing &amp; Ancaman Serangan Siber</h3>
                    <span class="apx-tag apx-tag--danger" data-i18n-html="rules_s_perm_ban_legal">Sanksi: Permanent Ban &middot; Hukum</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r4_2_desc">Dilarang menyebarkan data pribadi orang lain tanpa izin maupun melontarkan ancaman DDoS dan eksploitasi jaringan.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r4_2_prev">Infrastruktur Apexsions memakai enkripsi TLS, isolasi kredensial, dan proteksi mitigasi DDoS.</div>
                </div>
            </article>

            <article class="apx-rule-row">
                <div class="apx-rule-row-head">
                    <h3 data-i18n="rules_r4_3_title">3. Penipuan Transaksi Uang Riil &amp; Pelanggaran UU ITE</h3>
                    <span class="apx-tag apx-tag--danger" data-i18n="rules_s_perm_ban">Sanksi: Permanent Ban</span>
                </div>
                <p class="mb-0 text-muted" data-i18n="rules_r4_3_desc">Dilarang keras melakukan penipuan transaksi uang riil, jual-beli akun curian, atau transaksi pasar gelap di luar Toko resmi Apexsions.</p>
                <div class="apx-rule-prev">
                    <div class="apx-rule-prev-label"><i class="bi bi-shield-check" aria-hidden="true"></i> <span data-i18n="rules_prevention_title">Pencegahan Sistem Aktif</span></div>
                    <div data-i18n="rules_r4_3_prev">Seluruh pesanan resmi tercatat di log audit Toko dengan pengiriman terverifikasi ke akun Minecraft pembeli.</div>
                </div>
            </article>
        </div>
    </section>

    <!-- Sanctions Matrix -->
    <section class="apx-panel apx-rule-block overflow-hidden" id="pillar-sanctions" aria-labelledby="sanctions-heading">
        <div class="apx-panel-head">
            <h2 id="sanctions-heading" data-i18n="rules_sanction_title">Matriks Tingkatan Sanksi &amp; Eskalasi</h2>
            <span class="apx-tag apx-tag--gold" data-i18n="rules_sanction_tag">Standar Yurisdiksi</span>
        </div>
        <div class="apx-table-wrap" tabindex="0" role="region" aria-labelledby="sanctions-heading">
            <table class="apx-table">
                <caption class="visually-hidden">Matriks tingkatan sanksi dari Tingkat I sampai Tingkat IV</caption>
                <thead>
                    <tr>
                        <th scope="col" style="width: 18%;" data-i18n="rules_th_level">Tingkat</th>
                        <th scope="col" style="width: 42%;" data-i18n="rules_th_type">Jenis Pelanggaran</th>
                        <th scope="col" style="width: 40%;" data-i18n="rules_th_action">Tindakan Penegakan</th>
                    </tr>
                </thead>
                <tbody>
                    <tr>
                        <td><span class="apx-tag" data-i18n="rules_t1_badge">Tingkat I</span></td>
                        <td data-i18n="rules_t1_type">Spam ringan, Caps-Lock berlebihan, pelanggaran format chat.</td>
                        <td data-i18n="rules_t1_action">Peringatan tertulis dan mute otomatis 15 sampai 60 detik oleh sistem.</td>
                    </tr>
                    <tr>
                        <td><span class="apx-tag apx-tag--warn" data-i18n="rules_t2_badge">Tingkat II</span></td>
                        <td data-i18n="rules_t2_type">Toksisitas berulang, provokasi vulgar, redstone lag ringan.</td>
                        <td data-i18n="rules_t2_action">Mute 1 sampai 24 jam, kick dari server, dan pembersihan mesin lag.</td>
                    </tr>
                    <tr>
                        <td><span class="apx-tag apx-tag--danger" data-i18n="rules_t3_badge">Tingkat III</span></td>
                        <td data-i18n="rules_t3_type">Griefing wilayah, pelecehan berat, combat logging berulang, promosi server lain.</td>
                        <td data-i18n="rules_t3_action">Temp Ban 3 sampai 14 hari serta rollback kerusakan wilayah.</td>
                    </tr>
                    <tr>
                        <td><span class="apx-tag apx-tag--danger" data-i18n="rules_t4_badge">Tingkat IV</span></td>
                        <td data-i18n="rules_t4_type">Hack client, duplikasi item, doxxing, SARA ekstrem, penipuan, ban evasion.</td>
                        <td data-i18n="rules_t4_action">Permanent Ban, blacklist IP/UUID, dan penyitaan aset in-game.</td>
                    </tr>
                </tbody>
            </table>
        </div>
    </section>

    <!-- Appeal Callout -->
    <section class="apx-panel p-4 d-flex flex-wrap align-items-center justify-content-between gap-3">
        <div>
            <h2 class="h4 fw-bold mb-1" data-i18n="rules_appeal_title">Merasa Mendapat Sanksi yang Kurang Tepat?</h2>
            <p class="text-muted mb-0" data-i18n="rules_appeal_desc">Ajukan banding resmi dengan bukti kronologis melalui meja tiket staf di Discord resmi Apexsions.</p>
        </div>
        <a href="https://discord.gg/apexsions" target="_blank" rel="noopener noreferrer" class="apx-btn apx-btn-gold">
            <i class="bi bi-discord" aria-hidden="true"></i>
            <span data-i18n="rules_appeal_btn">Buka Tiket Banding</span>
        </a>
    </section>
@endsection
