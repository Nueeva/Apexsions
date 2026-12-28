@extends('layouts.app')

@section('title', 'Peraturan Server | Apexsions')
@section('description', 'Peraturan resmi server Minecraft Apexsions: panduan singkat boleh dan dilarang, 15 pasal aturan interaktif dengan pencarian, serta matriks eskalasi sanksi.')

@section('content')
@php
    $ruleSections = [
        [
            'id' => 'chat',
            'num' => 'I',
            'titleKey' => 'rules_p1_title',
            'title' => 'Chat & Sosial',
            'sprite' => 'book.svg',
            'items' => [
                [
                    'code' => '1.1',
                    'slug' => 'rule-1-1',
                    'severity' => 'light',
                    'badgeTone' => 'apx-tag--warn',
                    'badgeKey' => 'rules_s_mute',
                    'badge' => 'Mute',
                    'titleKey' => 'rules_r1_1_title',
                    'title' => 'Spam, Flood & Caps-Lock Berlebihan',
                    'descKey' => 'rules_r1_1_desc',
                    'desc' => 'Dilarang mengirim pesan berulang cepat, memenuhi chat dengan simbol kosong, atau memakai Caps-Lock terus-menerus.',
                    'prevKey' => 'rules_r1_1_prev',
                    'prev' => 'SpamChecker membatasi maksimal 3 pesan per 4 detik (jeda 1,2 dtk), deteksi kemiripan 80%, dan meredam Caps-Lock otomatis.',
                    'keywords' => 'spam flood caps chat pesan berulang',
                ],
                [
                    'code' => '1.2',
                    'slug' => 'rule-1-2',
                    'severity' => 'light',
                    'badgeTone' => 'apx-tag--warn',
                    'badgeKey' => 'rules_s_warn_mute',
                    'badge' => 'Peringatan / Mute',
                    'titleKey' => 'rules_r1_2_title',
                    'title' => 'Bahasa Kasar, Provokasi & Konten NSFW',
                    'descKey' => 'rules_r1_2_desc',
                    'desc' => 'Dilarang memakai makian vulgar, konten seksual eksplisit, atau provokasi toksik di chat global, kerajaan, maupun /tell.',
                    'prevKey' => 'rules_r1_2_prev',
                    'prev' => 'ProfanityChecker dengan normalisasi leetspeak otomatis menyensor kata terlarang sebelum tampil di layar publik.',
                    'keywords' => 'kasar toksik toxic vulgar nsfw kata kotor provokasi',
                ],
                [
                    'code' => '1.3',
                    'slug' => 'rule-1-3',
                    'severity' => 'medium',
                    'badgeTone' => 'apx-tag--danger',
                    'badgeKey' => 'rules_s_mute_tempban',
                    'badge' => 'Mute · Temp Ban',
                    'titleKey' => 'rules_r1_3_title',
                    'title' => 'Bullying & Pelecehan Personal',
                    'descKey' => 'rules_r1_3_desc',
                    'desc' => 'Dilarang mengintimidasi atau merundung pemain secara personal. Rivalitas kerajaan tetap sebatas roleplay in-game.',
                    'prevKey' => 'rules_r1_3_prev',
                    'prev' => 'Perintah /report <player> <alasan> membekukan 50 baris chat terakhir langsung ke antrean staf tanpa celah edit bukti.',
                    'keywords' => 'bully bullying pelecehan intimidasi report',
                ],
                [
                    'code' => '1.4',
                    'slug' => 'rule-1-4',
                    'severity' => 'severe',
                    'badgeTone' => 'apx-tag--danger',
                    'badgeKey' => 'rules_s_perm_ban',
                    'badge' => 'Permanent Ban',
                    'titleKey' => 'rules_r1_4_title',
                    'title' => 'Ujaran Kebencian, SARA & Penghinaan Keluarga',
                    'descKey' => 'rules_r1_4_desc',
                    'desc' => 'Nol toleransi untuk ujaran kebencian SARA, penistaan simbol negara, atau penghinaan terhadap keluarga pemain lain.',
                    'prevKey' => 'rules_r1_4_prev',
                    'prev' => 'HateSpeechChecker langsung memblokir pesan, membisukan pelanggar seketika, dan mengirim alert prioritas ke staf.',
                    'keywords' => 'sara rasis agama keluarga kebencian hate speech',
                ],
            ],
        ],
        [
            'id' => 'gameplay',
            'num' => 'II',
            'titleKey' => 'rules_p2_title',
            'title' => 'Gameplay & Fair Play',
            'sprite' => 'sword.svg',
            'items' => [
                [
                    'code' => '2.1',
                    'slug' => 'rule-2-1',
                    'severity' => 'severe',
                    'badgeTone' => 'apx-tag--danger',
                    'badgeKey' => 'rules_s_perm_ban',
                    'badge' => 'Permanent Ban',
                    'titleKey' => 'rules_r2_1_title',
                    'title' => 'Cheat, Hack Client & Mod Ilegal',
                    'descKey' => 'rules_r2_1_desc',
                    'desc' => 'Dilarang memakai X-Ray (mod/resource pack), Baritone, Litematica Auto-Printer, Auto-Clicker, Killaura, Fly, Speed, atau freecam tak resmi.',
                    'prevKey' => 'rules_r2_1_prev',
                    'prev' => 'Anti-Xray mode 2 menyamarkan ore server-side, membatasi jangkauan raytrace 5,8m, serta memantau lonjakan tambang ore.',
                    'keywords' => 'cheat hack xray x-ray baritone litematica autoclicker killaura fly mod',
                ],
                [
                    'code' => '2.2',
                    'slug' => 'rule-2-2',
                    'severity' => 'severe',
                    'badgeTone' => 'apx-tag--danger',
                    'badgeKey' => 'rules_s_rollback_permban',
                    'badge' => 'Rollback · Permanent Ban',
                    'titleKey' => 'rules_r2_2_title',
                    'title' => 'Eksploitasi Bug & Duplikasi Item / Saldo',
                    'descKey' => 'rules_r2_2_desc',
                    'desc' => 'Dilarang memanfaatkan bug Minecraft atau plugin untuk menggandakan barang maupun saldo Rupiah. Segera laporkan bug ke staf.',
                    'prevKey' => 'rules_r2_2_prev',
                    'prev' => 'ApexsionsEconomy menerapkan transaksi atomik ACID dengan penguncian state agar saldo dan item mustahil terduplikasi.',
                    'keywords' => 'bug glitch dupe duplikasi exploit saldo rupiah',
                ],
                [
                    'code' => '2.3',
                    'slug' => 'rule-2-3',
                    'severity' => 'medium',
                    'badgeTone' => 'apx-tag--danger',
                    'badgeKey' => 'rules_s_rollback_tempban',
                    'badge' => 'Rollback · Temp Ban',
                    'titleKey' => 'rules_r2_3_title',
                    'title' => 'Griefing & Pencurian di Luar Perang Resmi',
                    'descKey' => 'rules_r2_3_desc',
                    'desc' => 'Dilarang merusak atau mencuri di lahan klaim rumah maupun wilayah kerajaan lain tanpa izin, kecuali saat jadwal resmi Kingdom War.',
                    'prevKey' => 'rules_r2_3_prev',
                    'prev' => 'Sistem klaim (/claim, /trust, /claim info) otomatis membatalkan bongkar blok, tuang cairan, dan buka peti oleh orang luar.',
                    'keywords' => 'grief griefing curi maling claim klaim war perang rumah',
                ],
                [
                    'code' => '2.4',
                    'slug' => 'rule-2-4',
                    'severity' => 'medium',
                    'badgeTone' => 'apx-tag--warn',
                    'badgeKey' => 'rules_s_confiscate_tempban',
                    'badge' => 'Sita Mesin · Temp Ban',
                    'titleKey' => 'rules_r2_4_title',
                    'title' => 'Redstone Loop & Mesin Lag',
                    'descKey' => 'rules_r2_4_desc',
                    'desc' => 'Dilarang membuat clock redstone tanpa saklar pemutus atau mesin masif yang sengaja menurunkan TPS server.',
                    'prevKey' => 'rules_r2_4_prev',
                    'prev' => 'Redstone Watchdog otomatis membekukan sirkuit berdetik berlebih demi menjaga server tetap stabil di 20 TPS.',
                    'keywords' => 'redstone lag tps mesin clock farm',
                ],
                [
                    'code' => '2.5',
                    'slug' => 'rule-2-5',
                    'severity' => 'light',
                    'badgeTone' => 'apx-tag--warn',
                    'badgeKey' => 'rules_s_death_drop',
                    'badge' => 'Mati Otomatis · Drop Item',
                    'titleKey' => 'rules_r2_5_title',
                    'title' => 'Combat Logging (Kabur Saat PvP)',
                    'descKey' => 'rules_r2_5_desc',
                    'desc' => 'Dilarang sengaja keluar dari server (disconnect / Alt+F4) saat sedang dalam pertarungan PvP aktif.',
                    'prevKey' => 'rules_r2_5_prev',
                    'prev' => 'CombatTag mengunci status tempur selama 15 detik; keluar saat aktif langsung mengeksekusi karakter dan menjatuhkan inventory.',
                    'keywords' => 'combat log disconnect pvp kabur keluar alt f4',
                ],
            ],
        ],
        [
            'id' => 'ethics',
            'num' => 'III',
            'titleKey' => 'rules_p3_title',
            'title' => 'Akun & Staf',
            'sprite' => 'crown.svg',
            'items' => [
                [
                    'code' => '3.1',
                    'slug' => 'rule-3-1',
                    'severity' => 'severe',
                    'badgeTone' => 'apx-tag--danger',
                    'badgeKey' => 'rules_s_blacklist',
                    'badge' => 'Blacklist Permanen',
                    'titleKey' => 'rules_r3_1_title',
                    'title' => 'Berbohong ke Staf & Ban Evasion',
                    'descKey' => 'rules_r3_1_desc',
                    'desc' => 'Dilarang memalsukan bukti laporan atau memakai akun alternatif untuk bermain saat akun utama sedang menjalani sanksi.',
                    'prevKey' => 'rules_r3_1_prev',
                    'prev' => 'Pemeriksaan UUID dan jejak koneksi IP otomatis mendeteksi akun terkait sanksi aktif dan menolak login.',
                    'keywords' => 'bohong staf ban evasion alt akun palsu bukti',
                ],
                [
                    'code' => '3.2',
                    'slug' => 'rule-3-2',
                    'severity' => 'light',
                    'badgeTone' => 'apx-tag--warn',
                    'badgeKey' => 'rules_s_freeze_alt',
                    'badge' => 'Bekukan Akun Alt',
                    'titleKey' => 'rules_r3_2_title',
                    'title' => 'Batas Multi-Akun (Maksimal 2 Alt)',
                    'descKey' => 'rules_r3_2_desc',
                    'desc' => 'Setiap pemain maksimal memiliki 2 akun pribadi. Dilarang memakai alt untuk menimbun starter kit, manipulasi vote, atau lelang.',
                    'prevKey' => 'rules_r3_2_prev',
                    'prev' => 'Protokol /link membatasi satu akun Minecraft terverifikasi per akun portal web untuk pemerataan hadiah.',
                    'keywords' => 'alt multi akun ganda dua akun starter kit vote',
                ],
                [
                    'code' => '3.3',
                    'slug' => 'rule-3-3',
                    'severity' => 'medium',
                    'badgeTone' => 'apx-tag--danger',
                    'badgeKey' => 'rules_s_mute_tempban',
                    'badge' => 'Mute · Temp Ban',
                    'titleKey' => 'rules_r3_3_title',
                    'title' => 'Penyamaran Identitas Staf',
                    'descKey' => 'rules_r3_3_desc',
                    'desc' => 'Dilarang meniru nama, prefix, atau mengaku sebagai staf (Ancestor, Architect, Overseer, Duke, Warden, Herald) untuk menipu warga.',
                    'prevKey' => 'rules_r3_3_prev',
                    'prev' => 'ranks.yml otomatis memblokir perubahan /nick yang memakai kata kunci kasta staf.',
                    'keywords' => 'staf staff admin menyamar nick prefix palsu',
                ],
            ],
        ],
        [
            'id' => 'security',
            'num' => 'IV',
            'titleKey' => 'rules_p4_title',
            'title' => 'Keamanan & Hukum',
            'sprite' => 'shield.svg',
            'items' => [
                [
                    'code' => '4.1',
                    'slug' => 'rule-4-1',
                    'severity' => 'medium',
                    'badgeTone' => 'apx-tag--danger',
                    'badgeKey' => 'rules_s_perm_mute_ban',
                    'badge' => 'Mute Permanen · Ban',
                    'titleKey' => 'rules_r4_1_title',
                    'title' => 'Promosi Server Luar Tanpa Izin',
                    'descKey' => 'rules_r4_1_desc',
                    'desc' => 'Dilarang menyebarkan IP server Minecraft lain, tautan Discord luar, atau iklan komersial tanpa izin pengelola.',
                    'prevKey' => 'rules_r4_1_prev',
                    'prev' => 'AdvertisementChecker memindai IPv4, domain, dan undangan Discord luar secara real-time lalu membatalkan pengiriman.',
                    'keywords' => 'promosi iklan ip server lain discord link',
                ],
                [
                    'code' => '4.2',
                    'slug' => 'rule-4-2',
                    'severity' => 'severe',
                    'badgeTone' => 'apx-tag--danger',
                    'badgeKey' => 'rules_s_perm_ban_legal',
                    'badge' => 'Permanent Ban · Hukum',
                    'titleKey' => 'rules_r4_2_title',
                    'title' => 'Doxxing & Ancaman Serangan Siber',
                    'descKey' => 'rules_r4_2_desc',
                    'desc' => 'Dilarang keras menyebarkan data pribadi orang lain tanpa izin maupun mengancam serangan DDoS atau peretasan jaringan.',
                    'prevKey' => 'rules_r4_2_prev',
                    'prev' => 'Infrastruktur Apexsions memakai mitigasi DDoS, enkripsi TLS, dan isolasi kredensial pemain.',
                    'keywords' => 'doxx doxxing privasi ddos hack siber data pribadi',
                ],
                [
                    'code' => '4.3',
                    'slug' => 'rule-4-3',
                    'severity' => 'severe',
                    'badgeTone' => 'apx-tag--danger',
                    'badgeKey' => 'rules_s_perm_ban',
                    'badge' => 'Permanent Ban',
                    'titleKey' => 'rules_r4_3_title',
                    'title' => 'Penipuan Transaksi Uang Riil & UU ITE',
                    'descKey' => 'rules_r4_3_desc',
                    'desc' => 'Dilarang melakukan penipuan uang riil, jual-beli akun curian, atau transaksi pasar gelap di luar Toko resmi Apexsions.',
                    'prevKey' => 'rules_r4_3_prev',
                    'prev' => 'Transaksi resmi hanya lewat Toko web.apexsions.com & WhatsApp Founder terverifikasi dengan catatan audit permanen.',
                    'keywords' => 'penipuan scam rmt uang riil akun curian blackmarket toko',
                ],
            ],
        ],
    ];
@endphp

<nav aria-label="Breadcrumb">
    <ol class="apx-breadcrumb">
        <li><a href="{{ route('home') }}" data-i18n="nav_home">Beranda</a></li>
        <li aria-hidden="true">/</li>
        <li class="text-main fw-semibold" aria-current="page" data-i18n="rules_breadcrumb">Peraturan Server</li>
    </ol>
</nav>

<header class="apx-page-head apx-rules-head">
    <div>
        <h1 data-i18n="rules_header_title">Peraturan Server Apexsions</h1>
        <p data-i18n="rules_header_desc">
            Ringkas, tegas, dan berlaku sama untuk semua warga maupun donatur di Java &amp; Bedrock.
        </p>
    </div>
    <div class="apx-rules-meta-strip">
        <span><strong>15</strong> Pasal</span>
        <span aria-hidden="true">&middot;</span>
        <span><strong>4</strong> Kategori</span>
        <span aria-hidden="true">&middot;</span>
        <span>Auto-Guard 24/7</span>
    </div>
</header>

<!-- 10-Second Allowed vs Instant-Ban Quick Cheatsheet -->
<section class="apx-rules-tldr" aria-label="Ringkasan Cepat Boleh dan Dilarang">
    <div class="apx-tldr-card apx-tldr-card--ok">
        <div class="apx-tldr-head">
            <i class="bi bi-check-circle-fill" aria-hidden="true"></i>
            <h2 data-i18n="rules_tldr_ok_title">Diizinkan di Server</h2>
        </div>
        <ul>
            <li data-i18n-html="rules_tldr_ok_1">Mod performa &amp; visual: <code>OptiFine</code>, <code>Sodium</code>, <code>Iris</code>, <code>ReplayMod</code>, serta <code>Litematica</code> (hanya tampilan, tanpa auto-printer).</li>
            <li data-i18n-html="rules_tldr_ok_2">Maksimal <code>2 akun pribadi</code> per pemain (tidak dipakai menimbun kit atau memanipulasi vote).</li>
            <li data-i18n-html="rules_tldr_ok_3">PvP dan serangan wilayah resmi saat jadwal <code>Kingdom War</code> berlangsung.</li>
        </ul>
    </div>

    <div class="apx-tldr-card apx-tldr-card--ban">
        <div class="apx-tldr-head">
            <i class="bi bi-slash-circle-fill" aria-hidden="true"></i>
            <h2 data-i18n="rules_tldr_ban_title">Langsung Ban Permanen</h2>
        </div>
        <ul>
            <li data-i18n-html="rules_tldr_ban_1"><code>X-Ray</code> (mod/texture pack), <code>Baritone</code>, <code>Killaura</code>, <code>Fly</code>, <code>Auto-Clicker</code>, dan <code>Freecam</code> tak resmi.</li>
            <li data-i18n-html="rules_tldr_ban_2">Duplikasi item/saldo Rupiah, eksploitasi bug, serta <code>Ban Evasion</code> memakai akun alt.</li>
            <li data-i18n-html="rules_tldr_ban_3">Ujaran kebencian SARA, penghinaan keluarga, doxxing, ancaman DDoS, dan penipuan uang riil.</li>
        </ul>
    </div>
</section>

<!-- 2-Column Interactive Rules Codex -->
<div class="apx-rules-layout" data-apx-rules-codex>
    <!-- Left Sticky Command Rail -->
    <aside class="apx-rules-rail" aria-label="Filter dan Navigasi Peraturan">
        <div class="apx-rules-search-wrap">
            <label for="apxRulesSearch" class="visually-hidden">Cari pasal peraturan</label>
            <i class="bi bi-search" aria-hidden="true"></i>
            <input type="search" id="apxRulesSearch" class="apx-input apx-rules-search-input"
                   placeholder="Cari aturan (mis. X-Ray, alt, grief)..."
                   data-i18n-placeholder="rules_search_ph" autocomplete="off">
        </div>

        <div class="apx-rules-rail-group">
            <span class="apx-rules-rail-label" data-i18n="rules_filter_cat">Kategori</span>
            <div class="apx-rules-cat-list" role="tablist" aria-label="Filter Kategori Peraturan">
                <button type="button" class="apx-rules-cat-btn is-active" data-rule-cat="all" aria-pressed="true">
                    <span data-i18n="rules_cat_all">Semua Pasal</span>
                    <span class="apx-rules-count">15</span>
                </button>
                @foreach($ruleSections as $sec)
                    <button type="button" class="apx-rules-cat-btn" data-rule-cat="{{ $sec['id'] }}" aria-pressed="false">
                        <span class="d-inline-flex align-items-center gap-2">
                            <img src="{{ theme_asset('img/pixel/' . $sec['sprite']) }}" alt="" width="16" height="16" class="apx-px-icon" style="width:16px;height:16px;">
                            <span>{{ $sec['num'] }}. {{ $sec['title'] }}</span>
                        </span>
                        <span class="apx-rules-count">{{ count($sec['items']) }}</span>
                    </button>
                @endforeach
            </div>
        </div>

        <div class="apx-rules-rail-group">
            <span class="apx-rules-rail-label" data-i18n="rules_filter_sev">Tingkat Sanksi</span>
            <div class="apx-rules-sev-row">
                <button type="button" class="apx-rules-sev-pill is-active" data-rule-sev="all" aria-pressed="true">Semua</button>
                <button type="button" class="apx-rules-sev-pill" data-rule-sev="severe" aria-pressed="false">Permanent Ban</button>
                <button type="button" class="apx-rules-sev-pill" data-rule-sev="medium" aria-pressed="false">Temp Ban</button>
                <button type="button" class="apx-rules-sev-pill" data-rule-sev="light" aria-pressed="false">Mute / Ringan</button>
            </div>
        </div>

        <div class="apx-rules-help-box">
            <div class="apx-rules-help-title" data-i18n="rules_quick_report_title">Lihat Pelanggaran?</div>
            <p class="small text-muted mb-2" data-i18n="rules_quick_report_desc">Laporkan langsung di in-game agar 50 baris chat otomatis terekam staf:</p>
            <button type="button" class="apx-rules-cmd-btn w-100 mb-2" data-apx-copy="/report <player> <alasan>">
                <code data-apx-copy-label="true">/report &lt;player&gt; &lt;alasan&gt;</code>
                <i class="bi bi-copy" aria-hidden="true"></i>
            </button>
            <div class="d-flex flex-column gap-2">
                <a href="#pillar-sanctions" class="apx-link-inline" style="min-block-size: 34px; font-size: 0.84rem;">
                    <i class="bi bi-layers" aria-hidden="true"></i>
                    <span data-i18n="rules_nav_sanctions">Lihat Matriks Sanksi</span>
                </a>
                <a href="https://discord.gg/4HzntXKYXg" target="_blank" rel="noopener noreferrer" class="apx-btn apx-btn-gold w-100" style="min-block-size: 40px; font-size: 0.84rem;">
                    <i class="bi bi-discord" aria-hidden="true"></i>
                    <span data-i18n="rules_appeal_btn">Buka Tiket Banding</span>
                </a>
            </div>
        </div>
    </aside>

    <!-- Right Scannable Rulebook Content -->
    <div class="apx-rules-main">
        <div class="apx-rules-toolbar">
            <span class="apx-rules-status" id="apxRulesStatus">Menampilkan <strong>15</strong> dari 15 pasal</span>
            <button type="button" class="apx-rules-reset-link" id="apxRulesResetTop" hidden>Reset filter</button>
        </div>

        @foreach($ruleSections as $sec)
            <section class="apx-rule-group" id="pillar-{{ $sec['id'] }}" data-rule-group="{{ $sec['id'] }}" aria-labelledby="heading-{{ $sec['id'] }}">
                <div class="apx-rule-group-head">
                    <img src="{{ theme_asset('img/pixel/' . $sec['sprite']) }}" alt="" width="22" height="22" class="apx-px-icon">
                    <h2 id="heading-{{ $sec['id'] }}" data-i18n="{{ $sec['titleKey'] }}">{{ $sec['num'] }}. {{ $sec['title'] }}</h2>
                </div>

                <div class="apx-rule-stack">
                    @foreach($sec['items'] as $rule)
                        <article class="apx-rule-card"
                                 id="{{ $rule['slug'] }}"
                                 data-rule-item
                                 data-cat="{{ $sec['id'] }}"
                                 data-sev="{{ $rule['severity'] }}"
                                 data-search="{{ strtolower($rule['code'] . ' ' . $rule['title'] . ' ' . $rule['desc'] . ' ' . $rule['keywords']) }}">
                            <div class="apx-rule-card-top">
                                <div class="apx-rule-card-title-wrap">
                                    <span class="apx-rule-code">&sect;{{ $rule['code'] }}</span>
                                    <h3 data-i18n="{{ $rule['titleKey'] }}">{{ $rule['title'] }}</h3>
                                </div>
                                <div class="apx-rule-card-actions">
                                    <span class="apx-tag {{ $rule['badgeTone'] }}" data-i18n-html="{{ $rule['badgeKey'] }}">{{ $rule['badge'] }}</span>
                                    <button type="button" class="apx-rule-share-btn"
                                            data-apx-share-rule="{{ $rule['slug'] }}"
                                            aria-label="Salin tautan pasal {{ $rule['code'] }}"
                                            title="Salin tautan pasal">
                                        <i class="bi bi-link-45deg" aria-hidden="true"></i>
                                    </button>
                                </div>
                            </div>

                            <p class="apx-rule-card-desc" data-i18n="{{ $rule['descKey'] }}">{{ $rule['desc'] }}</p>

                            <details class="apx-rule-shield">
                                <summary>
                                    <i class="bi bi-shield-check" aria-hidden="true"></i>
                                    <span data-i18n="rules_prevention_title">Proteksi otomatis server</span>
                                    <i class="bi bi-chevron-down ms-auto" aria-hidden="true"></i>
                                </summary>
                                <p data-i18n="{{ $rule['prevKey'] }}">{{ $rule['prev'] }}</p>
                            </details>
                        </article>
                    @endforeach
                </div>
            </section>
        @endforeach

        <!-- Empty Search Result State -->
        <div class="apx-panel p-4 text-center" id="apxRulesEmpty" hidden>
            <p class="fw-bold text-main mb-1">Tidak ada pasal yang cocok dengan pencarianmu.</p>
            <p class="small text-muted mb-3">Coba kata kunci lain seperti <code>X-Ray</code>, <code>alt</code>, <code>grief</code>, atau <code>combat</code>.</p>
            <button type="button" class="apx-btn apx-btn-outline" id="apxRulesResetBtn">Tampilkan Semua Pasal</button>
        </div>

        <!-- Visual 4-Tier Escalation Ladder -->
        <section class="apx-escalation-section" id="pillar-sanctions" aria-labelledby="sanctions-heading">
            <div class="apx-rule-group-head mb-3">
                <img src="{{ theme_asset('img/pixel/trophy.svg') }}" alt="" width="22" height="22" class="apx-px-icon">
                <h2 id="sanctions-heading" data-i18n="rules_sanction_title">Matriks Eskalasi Sanksi</h2>
            </div>

            <div class="apx-escalation-grid">
                <div class="apx-esc-card apx-esc-card--t1">
                    <div class="apx-esc-head">
                        <span class="apx-tag" data-i18n="rules_t1_badge">Tingkat I</span>
                        <span class="apx-esc-label">Ringan</span>
                    </div>
                    <p class="apx-esc-type" data-i18n="rules_t1_type">Spam ringan, Caps-Lock berlebihan, pelanggaran format chat.</p>
                    <div class="apx-esc-action" data-i18n="rules_t1_action">Peringatan tertulis &middot; Mute otomatis 15–60 detik.</div>
                </div>

                <div class="apx-esc-card apx-esc-card--t2">
                    <div class="apx-esc-head">
                        <span class="apx-tag apx-tag--warn" data-i18n="rules_t2_badge">Tingkat II</span>
                        <span class="apx-esc-label">Sedang</span>
                    </div>
                    <p class="apx-esc-type" data-i18n="rules_t2_type">Toksisitas berulang, provokasi vulgar, redstone lag ringan.</p>
                    <div class="apx-esc-action" data-i18n="rules_t2_action">Mute 1–24 jam &middot; Kick &middot; Pembersihan mesin lag.</div>
                </div>

                <div class="apx-esc-card apx-esc-card--t3">
                    <div class="apx-esc-head">
                        <span class="apx-tag apx-tag--danger" data-i18n="rules_t3_badge">Tingkat III</span>
                        <span class="apx-esc-label">Berat</span>
                    </div>
                    <p class="apx-esc-type" data-i18n="rules_t3_type">Griefing wilayah, pelecehan berat, combat log berulang, promosi server lain.</p>
                    <div class="apx-esc-action" data-i18n="rules_t3_action">Temp Ban 3–14 hari &middot; Rollback kerusakan wilayah.</div>
                </div>

                <div class="apx-esc-card apx-esc-card--t4">
                    <div class="apx-esc-head">
                        <span class="apx-tag apx-tag--danger" data-i18n="rules_t4_badge">Tingkat IV</span>
                        <span class="apx-esc-label">Kritis</span>
                    </div>
                    <p class="apx-esc-type" data-i18n="rules_t4_type">Hack client, duplikasi item, doxxing, SARA ekstrem, penipuan, ban evasion.</p>
                    <div class="apx-esc-action" data-i18n="rules_t4_action">Permanent Ban &middot; Blacklist IP/UUID &middot; Sita seluruh aset.</div>
                </div>
            </div>
        </section>

        <!-- Clean Appeal Strip -->
        <section class="apx-rules-appeal">
            <div>
                <h2 data-i18n="rules_appeal_title">Merasa Sanksi Kurang Tepat?</h2>
                <p data-i18n="rules_appeal_desc">Ajukan banding resmi dengan bukti kronologis melalui tiket staf di Discord resmi Apexsions.</p>
            </div>
            <a href="https://discord.gg/4HzntXKYXg" target="_blank" rel="noopener noreferrer" class="apx-btn apx-btn-gold">
                <i class="bi bi-discord" aria-hidden="true"></i>
                <span data-i18n="rules_appeal_btn">Buka Tiket Banding</span>
            </a>
        </section>
    </div>
</div>
@endsection
