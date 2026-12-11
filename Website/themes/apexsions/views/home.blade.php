@extends('layouts.app')

@section('title', 'Apexsions | Server Minecraft Survival & Kerajaan Indonesia')
@section('description', 'Bermain Minecraft Survival Java & Bedrock 26.3 di tiga kerajaan Apexsions (Zenithar, Solterra, Sylvamoor) dengan 11 kasta sosial dan ekonomi Rupiah. Gabung di apexsions.com (Bedrock: play.apexsions.com, Port 19132).')

@push('scripts')
    <script src="{{ theme_asset('js/vendor/skinview3d.bundle.js') }}" defer></script>
@endpush

@section('content')
@php
    $kingdoms = [
        [
            'id' => 'zenithar',
            'name' => 'Zenithar',
            'sprite' => 'crown.svg',
            'tagClass' => 'apx-tag--zenithar',
            'regionKey' => 'home_region_zenithar',
            'region' => 'Timur · Pajak 18%',
            'image' => 'home-zenithar.webp',
            'capital' => 'Solarium Spire Citadel',
            'coords' => '-3028, 64, -5597',
            'summary' => 'Monarki pegunungan timur yang menguasai perbankan kerajaan, bursa lelang, dan diplomasi perdagangan lintas benua.',
            'buffs' => [
                '+8% Speed & +15% Luck',
                'Royal Aegis (-20% Damage)',
                'Diskon 30% pajak lelang (/ah)',
                'Bunga bank +25% · Pajak 18%',
            ],
            'tradeoff' => 'Kelemahan seimbang: +15% rentan Racun & Wither, +12% rasa lapar, -10% kecepatan menambang, dan biaya Anvil +1 Lv.',
        ],
        [
            'id' => 'solterra',
            'name' => 'Solterra',
            'sprite' => 'sword.svg',
            'tagClass' => 'apx-tag--solterra',
            'regionKey' => 'home_region_solterra',
            'region' => 'Selatan · Pajak 20%',
            'image' => 'home-solterra.webp',
            'capital' => 'Ignis Bastion Fortress',
            'coords' => '-5843, 65, 889',
            'summary' => 'Meritokrasi tempur di cadas vulkanik selatan yang mendominasi tambang logam berat, penempaan senjata, dan perang wilayah.',
            'buffs' => [
                '+15% Total Damage & +10% Crit',
                '+10% Mining Speed & +2% Defense',
                'Rasio jual hasil tambang 30%',
                'Tarif pajak toko 20%',
            ],
            'tradeoff' => 'Kelemahan seimbang: -2 Max HP (total 9 hati), +8% damage diterima, +7% lebih cepat lapar, dan lahan tanam cepat kering.',
        ],
        [
            'id' => 'sylvamoor',
            'name' => 'Sylvamoor',
            'sprite' => 'heart.svg',
            'tagClass' => 'apx-tag--sylvamoor',
            'regionKey' => 'home_region_sylvamoor',
            'region' => 'Barat · Pajak 15%',
            'image' => 'home-sylvamoor.webp',
            'capital' => 'Eldergrove Sanctuary',
            'coords' => '-9666, 64, -4812',
            'summary' => 'Konfederasi agraris di hutan kanopi barat dengan tarif pajak terendah, ketahanan hidup tertinggi, dan lumbung pangan benua.',
            'buffs' => [
                '+2 Max HP (11 hati) & +15% Defense',
                'Racun berhenti di 3 hati',
                '+10% Panen, +12% Luck & +7% Drop',
                'Tarif pajak terendah 15%',
            ],
            'tradeoff' => 'Kelemahan seimbang: -10% PvP Damage, -10% Mining Speed, +15% damage api, dan mabuk ketinggian di atas Y 110.',
        ],
    ];

    $casteGroups = [
        'patrons' => [
            'labelKey' => 'home_caste_tab_patrons',
            'label' => 'Donatur (5)',
            'items' => [
                ['prefix' => '[Sions]', 'tier' => 'Tier II · Apex Donator', 'weight' => 70, 'color' => '#38BDF8', 'perks' => '10 Homes, 20 Lelang, 15 Custom Enchants, Bank 3.0x, Jual +17%, EXP +20%, bonus Rp 300.000.'],
                ['prefix' => '[Emperor]', 'tier' => 'Tier II · Donator 4', 'weight' => 60, 'color' => '#FCA5A5', 'perks' => '7 Homes, 14 Lelang, 11 Custom Enchants, Bank 2.0x, Jual +12%, EXP +14%, bonus Rp 180.000.'],
                ['prefix' => '[Sovereign]', 'tier' => 'Tier II · Donator 3', 'weight' => 50, 'color' => '#F5B841', 'perks' => '5 Homes, 10 Lelang, 8 Custom Enchants, Bank 1.5x, Jual +8%, akses /nick, bonus Rp 120.000.'],
                ['prefix' => '[Archon]', 'tier' => 'Tier II · Donator 2', 'weight' => 40, 'color' => '#93C5FD', 'perks' => '4 Homes, 7 Lelang, 6 Custom Enchants, Bank 1.2x, Jual +5%, EXP +8%, bonus Rp 80.000.'],
                ['prefix' => '[Ascendant]', 'tier' => 'Tier II · Donator 1', 'weight' => 30, 'color' => '#86EFAC', 'perks' => '3 Homes, 4 Lelang, 5 Custom Enchants, Jual +3%, EXP +5%, kit pemula, bonus Rp 50.000.'],
            ],
        ],
        'conclave' => [
            'labelKey' => 'home_caste_tab_conclave',
            'label' => 'Staf (5)',
            'items' => [
                ['prefix' => '[Ancestor]', 'tier' => 'Tier V · Founder', 'weight' => 100, 'color' => '#FCA5A5', 'perks' => 'Pemilik dan perancang utama hukum dunia, siklus musim 120 hari, dan arah pengembangan.'],
                ['prefix' => '[Architect]', 'tier' => 'Tier IV · Otoritas', 'weight' => 95, 'color' => '#D8B4FE', 'perks' => 'Arsitektur dunia, pembangunan ibukota kerajaan, dungeon, dan stabilitas teknis plugin.'],
                ['prefix' => '[Overseer]', 'tier' => 'Tier IV · Otoritas', 'weight' => 95, 'color' => '#F5B841', 'perks' => 'Audit keseimbangan ekonomi, inspeksi celah anomali, dan integritas kompetisi.'],
                ['prefix' => '[Warden]', 'tier' => 'Tier III · Head Staff', 'weight' => 90, 'color' => '#93C5FD', 'perks' => 'Penegakan peraturan server, penanganan tiket banding, dan koordinasi moderasi.'],
                ['prefix' => '[Herald]', 'tier' => 'Tier III · Moderator', 'weight' => 80, 'color' => '#FDA4AF', 'perks' => 'Pembimbing warga baru, moderasi obrolan harian, dan dukungan komunitas Discord.'],
            ],
        ],
        'foundation' => [
            'labelKey' => 'home_caste_tab_foundation',
            'label' => 'Warga (1)',
            'items' => [
                ['prefix' => '[Wanderer]', 'tier' => 'Tier I · Default', 'weight' => 10, 'color' => '#CBD5E1', 'perks' => 'Kasta awal seluruh pemain baru. Bebas pilih kerajaan, /k claim, /ah, /ce, dan naik level hingga Lv. 100.'],
            ],
        ],
    ];

    $wikiEnabled = plugins()->isEnabled('wiki');
    $shopEnabled = plugins()->isEnabled('shop');
    $mapEnabled = plugins()->isEnabled('apexsions-bridge')
        && \Azuriom\Plugin\ApexsionsBridge\Services\ServerMapService::isMapEnabled();

    $newsItems = [];
    if (isset($posts) && $posts->isNotEmpty()) {
        foreach ($posts->take(4) as $post) {
            $newsItems[] = [
                'title' => $post->title,
                'summary' => $post->description ?: \Illuminate\Support\Str::limit(strip_tags($post->content), 140),
                'url' => route('posts.show', $post),
                'image' => $post->hasImage() ? $post->imageUrl() : theme_asset('img/home-panorama.webp'),
                'tag' => $post->is_pinned ? 'Sorotan' : 'Berita',
                'date' => $post->published_at ? $post->published_at->format('d M Y') : 'Musim I',
            ];
        }
    }

    if (count($newsItems) === 0) {
        $newsItems = [
            [
                'title' => 'Panduan 15 Menit Pertama di Paper 26.3',
                'summary' => 'Langkah cepat mengambil /kit starter, memilih kerajaan pertama, melindungi wilayah dengan /k claim, dan mulai berdagang di pasar dinamis.',
                'url' => $wikiEnabled ? route('wiki.pages.show', ['panduan-pemula', 'panduan-15-menit-pertama']) : route('rules'),
                'image' => theme_asset('img/home-panorama.webp'),
                'tag' => 'Panduan Utama',
                'date' => 'Musim I · 26.3',
            ],
            [
                'title' => 'Sio Pass & Misi Musim 120 Hari',
                'summary' => 'Selesaikan misi harian dan mingguan untuk membuka 100 tingkat hadiah di jalur gratis maupun premium.',
                'url' => $shopEnabled ? route('shop.home') : route('home'),
                'image' => theme_asset('img/home-solterra.webp'),
                'tag' => 'Battle Pass',
                'date' => 'Ekonomi & Progresi',
            ],
            [
                'title' => '182 Custom Enchants & Smart PvP Normalizer',
                'summary' => 'Tujuh tier sihir tempaan di /ce dengan sistem penyeimbang duel agar pertarungan tetap ditentukan oleh taktik.',
                'url' => $wikiEnabled ? route('wiki.index') : route('rules'),
                'image' => theme_asset('img/home-zenithar.webp'),
                'tag' => 'Sistem Tempur',
                'date' => 'Paper 26.3',
            ],
            [
                'title' => 'Papan Peringkat Level & Perbendaharaan Rupiah',
                'summary' => 'Pantau sepuluh warga dengan EXP dan saldo tertinggi lintas tiga kerajaan secara terbuka tanpa akun staf.',
                'url' => url('/leaderboard'),
                'image' => theme_asset('img/home-sylvamoor.webp'),
                'tag' => 'Kompetisi',
                'date' => 'Live WebBridge',
            ],
        ];
    }

    $featuredNews = $newsItems[0];
    $secondaryNews = array_slice($newsItems, 1, 3);
@endphp

<!-- 1. Original Apexsions Asymmetric Hero + 3-Kingdom Trio Diorama & 60fps Canvas Embers (Zero Eyebrow Pill) -->
<section class="apx-rpg-hero" aria-labelledby="home-title">
    <div class="apx-hero-backdrop" aria-hidden="true">
        <img src="{{ theme_asset('img/home-panorama.webp') }}" width="1376" height="768" alt="">
    </div>

    <canvas class="apx-ember-canvas" aria-hidden="true"></canvas>

    <div class="apx-wrap">
        <div class="apx-hero-grid">
            <div class="apx-hero-copy">
                <h1 id="home-title">
                    Apexsions
                    <span class="apx-hero-sub-line" lang="en">The Peak Civilizations</span>
                </h1>

                <p class="apx-hero-desc" data-i18n="home_intro">
                    Survival Minecraft Java &amp; Bedrock 26.3 di tiga kerajaan berdaulat dengan 11 kasta sosial, ekonomi Rupiah &amp; Diamond, serta musim 120 hari.
                </p>

                <div class="apx-hero-btns">
                    <button type="button" class="apx-btn apx-btn-primary apx-btn-tactile" id="apxCopyAddress"
                            data-apx-copy="apexsions.com" data-apx-copy-feedback="home-copy-feedback">
                        <img src="{{ theme_asset('img/pixel/sword.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                        <span data-i18n="home_copy_ip" data-apx-copy-label="true">Salin IP</span>
                        <code class="ms-1">apexsions.com</code>
                    </button>

                    <a class="apx-btn apx-btn-outline apx-btn-tactile-outline" href="#getting-started">
                        <span data-i18n="home_join_title">Cara Bergabung</span>
                        <i class="bi bi-arrow-right" aria-hidden="true"></i>
                    </a>
                </div>

                <!-- Clean Unadorned Inline Live Server Telemetry (Zero Pill Clutter) -->
                <div class="apx-hero-telemetry" aria-label="Status Server Minecraft Apexsions">
                    <span class="apx-status-dot" id="apxLiveDot" aria-hidden="true"></span>
                    <span id="apxLiveBadge" data-i18n="home_status_pending">Mengecek status</span>
                    <span id="apxPlayerNumbers" hidden>&middot; <strong id="apxOnlinePlayers"></strong> <span data-i18n="home_status_players">pemain</span></span>
                    <span class="apx-ping-bars" role="img" aria-label="Sinyal server">
                        <span></span><span></span><span></span><span></span><span></span>
                    </span>
                    <span aria-hidden="true">&middot;</span>
                    <span>Java &amp; Bedrock <span id="apxVersion">26.3</span></span>
                    <span aria-hidden="true">&middot;</span>
                    <a class="apx-link-inline" style="min-block-size: 32px;" href="https://discord.gg/4HzntXKYXg" target="_blank" rel="noopener noreferrer">
                        <i class="bi bi-discord" aria-hidden="true"></i>
                        <span>Discord</span>
                    </a>
                </div>

                <output class="apx-copy-feedback" id="home-copy-feedback" role="status"></output>
            </div>

            <!-- 3-Kingdom RPG Hero Trio Diorama Stage with Spring Mouse Parallax -->
            <div class="apx-trio-stage" aria-label="Tiga karakter perwakilan kerajaan Apexsions">
                <div class="apx-trio-aura" aria-hidden="true"></div>
                <div class="apx-trio-ground" aria-hidden="true"></div>

                <img src="{{ theme_asset('img/pixel/crown.svg') }}" alt="" width="36" height="36" class="apx-orbit-sprite apx-orbit-sprite--1" data-parallax-depth="2.2" aria-hidden="true">
                <img src="{{ theme_asset('img/pixel/sword.svg') }}" alt="" width="36" height="36" class="apx-orbit-sprite apx-orbit-sprite--2" data-parallax-depth="2.5" aria-hidden="true">
                <img src="{{ theme_asset('img/pixel/chest.svg') }}" alt="" width="36" height="36" class="apx-orbit-sprite apx-orbit-sprite--3" data-parallax-depth="1.9" aria-hidden="true">
                <img src="{{ theme_asset('img/pixel/crystal.svg') }}" alt="" width="36" height="36" class="apx-orbit-sprite apx-orbit-sprite--4" data-parallax-depth="2.1" aria-hidden="true">

                <div class="apx-trio-layer apx-trio-layer--left" data-parallax-depth="0.9">
                    <img src="{{ theme_asset('img/hero-mage-3d.webp') }}" width="464" height="825" fetchpriority="high"
                         class="apx-trio-char" alt="Penjelajah sihir Sylvamoor">
                </div>

                <div class="apx-trio-layer apx-trio-layer--right" data-parallax-depth="1.05">
                    <img src="{{ theme_asset('img/hero-samurai-3d.webp') }}" width="454" height="828" fetchpriority="high"
                         class="apx-trio-char" alt="Prajurit zirah Solterra">
                </div>

                <div class="apx-trio-layer apx-trio-layer--center" data-parallax-depth="1.5">
                    <div class="apx-trio-center-box">
                        <img src="{{ theme_asset('img/hero-knight-3d.webp') }}" width="454" height="825" fetchpriority="high"
                             class="apx-trio-char apx-trio-fallback" alt="Ksatria kerajaan Zenithar">
                        <canvas class="apx-webgl-paladin"
                                data-skin-url="{{ theme_asset('img/skins/paladin.png') }}"
                                width="320" height="440"
                                aria-label="Karakter 3D Ksatria Paladin interaktif yang bisa diputar"></canvas>
                        <span class="apx-trio-hint" aria-hidden="true">Geser untuk putar</span>
                    </div>
                </div>
            </div>
        </div>
    </div>
</section>

<!-- 2-Layer Parallax Mountain Peaks Horizon ("The Peak Civilizations" Signature Divider) -->
<div class="apx-peaks-divider apx-peaks--to-realm" aria-hidden="true">
    <svg class="apx-peak-back" data-scroll-peak="-26" viewBox="0 0 1440 96" preserveAspectRatio="none" focusable="false">
        <path fill="currentColor" d="M0,96 L0,62 L130,30 L245,56 L410,14 L560,52 L735,20 L910,58 L1085,10 L1255,48 L1380,26 L1440,46 L1440,96 Z"></path>
    </svg>
    <svg class="apx-peak-front" viewBox="0 0 1440 96" preserveAspectRatio="none" focusable="false">
        <path fill="currentColor" d="M0,96 L0,76 L115,48 L225,70 L370,22 L505,66 L665,34 L820,74 L985,18 L1150,62 L1310,36 L1440,68 L1440,96 Z"></path>
        <path class="apx-peak-rim" d="M0,76 L115,48 L225,70 L370,22 L505,66 L665,34 L820,74 L985,18 L1150,62 L1310,36 L1440,68"></path>
    </svg>
</div>

<!-- 2. Kingdom-Adaptive Showcase Band (Dynamic Aura Morph + Faction Particles + Clip-Path Curtain) -->
<section class="apx-realm-band" id="civilizations" data-active-kingdom="zenithar" aria-labelledby="world-title">
    <canvas class="apx-realm-particles" aria-hidden="true"></canvas>
    <div class="apx-wrap">
        <div class="apx-realm-head" data-apx-reveal>
            <h2 id="world-title">
                <span data-i18n="home_world_lead_a">Satu Dunia.</span>
                <span class="apx-realm-head-accent" data-i18n="home_world_lead_b">Tiga Kedaulatan.</span>
            </h2>
            <p data-i18n="home_world_desc">
                Setiap kerajaan punya ibukota, tarif pajak toko, buff pasif, dan kelemahan seimbang yang saling bergantung secara ekonomi.
            </p>
        </div>

        <div class="apx-mode-tabs" role="tablist" aria-label="Pilih Kerajaan Apexsions" data-apx-tablist="kingdoms">
            @foreach($kingdoms as $idx => $k)
                <button type="button" class="apx-mode-tab" role="tab"
                        id="tab-{{ $k['id'] }}"
                        data-kingdom="{{ $k['id'] }}"
                        aria-controls="panel-{{ $k['id'] }}"
                        aria-selected="{{ $idx === 0 ? 'true' : 'false' }}"
                        tabindex="{{ $idx === 0 ? '0' : '-1' }}">
                    <span class="apx-mode-tab-left">
                        <img src="{{ theme_asset('img/pixel/' . $k['sprite']) }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                        <span>{{ $k['name'] }}</span>
                    </span>
                    <span class="apx-tag {{ $k['tagClass'] }}">{{ $k['region'] }}</span>
                </button>
            @endforeach
        </div>

        <div class="apx-realm-card" data-apx-reveal style="--reveal-delay: 50ms;">
            @foreach($kingdoms as $idx => $k)
                <div class="apx-kingdom-stage" role="tabpanel" id="panel-{{ $k['id'] }}"
                     aria-labelledby="tab-{{ $k['id'] }}" @if($idx !== 0) hidden @endif>
                    <figure class="apx-kingdom-visual">
                        <img src="{{ theme_asset('img/' . $k['image']) }}" width="576" height="416"
                             loading="{{ $idx === 0 ? 'eager' : 'lazy' }}" decoding="async"
                             alt="Ibukota kerajaan {{ $k['name'] }} ({{ $k['capital'] }})">
                        <figcaption class="apx-kingdom-caption-chip">
                            <span>{{ $k['capital'] }}</span>
                            <code>{{ $k['coords'] }}</code>
                        </figcaption>
                    </figure>

                    <div class="apx-kingdom-copy">
                        <div class="mb-2">
                            <span class="apx-tag {{ $k['tagClass'] }}" data-i18n="{{ $k['regionKey'] }}">{{ $k['region'] }}</span>
                        </div>
                        <h3>{{ $k['name'] }}</h3>
                        <p>{{ $k['summary'] }}</p>

                        <ul class="apx-inline-checks">
                            @foreach($k['buffs'] as $b)
                                <li><i class="bi bi-check2" aria-hidden="true"></i>{{ $b }}</li>
                            @endforeach
                        </ul>

                        <p class="apx-tradeoff-note">{{ $k['tradeoff'] }}</p>

                        <div class="d-flex flex-wrap gap-3">
                            @if($mapEnabled)
                                <a class="apx-link-inline" id="server-map" href="{{ \Azuriom\Plugin\ApexsionsBridge\Services\ServerMapService::getMapUrl() }}"
                                   target="_blank" rel="noopener noreferrer">
                                    <span data-i18n="home_map">Buka peta dunia 3D</span>
                                    <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                                </a>
                            @endif
                            @if($wikiEnabled)
                                <a class="apx-link-inline" href="{{ route('wiki.show', 'tiga-kerajaan') }}">
                                    <span data-i18n="home_world_wiki">Baca panduan kerajaan</span>
                                    <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                                </a>
                            @endif
                        </div>
                    </div>
                </div>
            @endforeach
        </div>

        <!-- 3D Tilt & Specular Glare World Gallery (Swipeable Scroll-Snap on Mobile) -->
        <div class="apx-stagger-gallery" aria-label="Galeri Bentang Alam Apexsions" data-apx-reveal style="--reveal-delay: 100ms;">
            <figure class="apx-gallery-tile apx-tilt-card">
                <img src="{{ theme_asset('img/home-panorama.webp') }}" width="1376" height="768" loading="lazy" decoding="async"
                     alt="Pelabuhan kerajaan, jembatan batu, dan benteng utama dunia Apexsions">
                <figcaption>Gerbang Pelabuhan Utama</figcaption>
            </figure>
            <figure class="apx-gallery-tile apx-tilt-card">
                <img src="{{ theme_asset('img/home-zenithar.webp') }}" width="576" height="416" loading="lazy" decoding="async"
                     alt="Menara Solarium Spire Citadel di kerajaan Zenithar">
                <figcaption>Zenithar &middot; Solarium Spire</figcaption>
            </figure>
            <figure class="apx-gallery-tile apx-tilt-card">
                <img src="{{ theme_asset('img/home-solterra.webp') }}" width="576" height="416" loading="lazy" decoding="async"
                     alt="Benteng Ignis Bastion di cadas vulkanik Solterra">
                <figcaption>Solterra &middot; Ignis Bastion</figcaption>
            </figure>
            <figure class="apx-gallery-tile apx-tilt-card">
                <img src="{{ theme_asset('img/home-sylvamoor.webp') }}" width="576" height="416" loading="lazy" decoding="async"
                     alt="Pemukiman rimba kanopi Eldergrove Sanctuary di Sylvamoor">
                <figcaption>Sylvamoor &middot; Eldergrove</figcaption>
            </figure>
        </div>
    </div>
</section>

<!-- 2-Layer Parallax Mountain Peaks Descent back to Editorial Canvas -->
<div class="apx-peaks-divider apx-peaks--from-realm" aria-hidden="true">
    <svg class="apx-peak-back" data-scroll-peak="24" viewBox="0 0 1440 96" preserveAspectRatio="none" focusable="false">
        <path fill="currentColor" d="M0,96 L0,52 L170,22 L335,58 L520,16 L690,54 L880,24 L1060,60 L1240,18 L1440,56 L1440,96 Z"></path>
    </svg>
    <svg class="apx-peak-front" viewBox="0 0 1440 96" preserveAspectRatio="none" focusable="false">
        <path fill="currentColor" d="M0,96 L0,68 L155,34 L310,72 L485,26 L655,66 L835,32 L1015,74 L1200,24 L1355,64 L1440,48 L1440,96 Z"></path>
        <path class="apx-peak-rim" d="M0,68 L155,34 L310,72 L485,26 L655,66 L835,32 L1015,74 L1200,24 L1355,64 L1440,48"></path>
    </svg>
</div>

<!-- 3. Borderless 3-Pillar Feature Strip -->
<section aria-label="Sistem Inti Paper 26.3">
    <div class="apx-wrap">
        <div class="apx-pillars-strip" data-apx-reveal>
            <div class="apx-pillar-item">
                <img src="{{ theme_asset('img/pixel/crown.svg') }}" alt="" width="32" height="32" class="apx-px-icon apx-px-icon--lg">
                <div>
                    <h2 data-i18n="home_pillar1_title">Ekonomi Rupiah &amp; Diamond</h2>
                    <p data-i18n="home_pillar1_desc">Pasar dinamis berbasis pasokan, lelang 24 jam (/ah), dan barter escrow bebas duplikasi.</p>
                </div>
            </div>

            <div class="apx-pillar-item">
                <img src="{{ theme_asset('img/pixel/sword.svg') }}" alt="" width="32" height="32" class="apx-px-icon apx-px-icon--lg">
                <div>
                    <h2 data-i18n="home_pillar2_title">182 Custom Enchants</h2>
                    <p data-i18n="home_pillar2_desc">Tujuh tier sihir (/ce), bonus set armor, dan Smart PvP Normalizer berbasis skill.</p>
                </div>
            </div>

            <div class="apx-pillar-item">
                <img src="{{ theme_asset('img/pixel/chest.svg') }}" alt="" width="32" height="32" class="apx-px-icon apx-px-icon--lg">
                <div>
                    <h2 data-i18n="home_pillar3_title">Fishing &amp; Crates Pity</h2>
                    <p data-i18n="home_pillar3_desc">Active Reel 6 kelangkaan, Fishing Vault 1.620 slot, dan peti hadiah dengan proteksi pity.</p>
                </div>
            </div>
        </div>
    </div>
</section>

<!-- 4. Fresh From The Server: 1+3 Asymmetric Magazine Editorial Grid -->
<section class="apx-section" aria-labelledby="news-title">
    <div class="apx-wrap">
        <div class="apx-two-tone-head" data-apx-reveal>
            <div>
                <h2 id="news-title" data-i18n="home_news_title">Kabar dari server.</h2>
                <p class="apx-two-tone-aside mt-2" data-i18n="home_news_sub">Pembaruan terbaru, acara musim, dan panduan inti peradaban.</p>
            </div>
            @if(Route::has('posts.index'))
                <a class="apx-link-inline" href="{{ route('posts.index') }}">
                    <span data-i18n="home_news_all">Semua pengumuman</span>
                    <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                </a>
            @elseif($wikiEnabled)
                <a class="apx-link-inline" href="{{ route('wiki.index') }}">
                    <span data-i18n="nav_wiki">Wiki</span>
                    <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                </a>
            @endif
        </div>

        <div class="apx-news-grid" data-apx-reveal style="--reveal-delay: 50ms;">
            <article class="apx-news-featured">
                <a class="apx-news-featured-media apx-tilt-card" href="{{ $featuredNews['url'] }}">
                    <img src="{{ $featuredNews['image'] }}" width="1376" height="768" loading="lazy" decoding="async"
                         alt="{{ $featuredNews['title'] }}">
                </a>
                <div class="apx-news-meta">
                    <span class="apx-tag apx-tag--gold">{{ $featuredNews['tag'] }}</span>
                    <span>{{ $featuredNews['date'] }}</span>
                </div>
                <h3><a href="{{ $featuredNews['url'] }}">{{ $featuredNews['title'] }}</a></h3>
                <p>{{ $featuredNews['summary'] }}</p>
            </article>

            <div class="apx-news-stack">
                @foreach($secondaryNews as $item)
                    <article class="apx-news-row">
                        <div>
                            <div class="apx-news-meta">
                                <span class="apx-tag">{{ $item['tag'] }}</span>
                                <span>{{ $item['date'] }}</span>
                            </div>
                            <h3><a href="{{ $item['url'] }}">{{ $item['title'] }}</a></h3>
                            <p>{{ $item['summary'] }}</p>
                        </div>
                        <a href="{{ $item['url'] }}" aria-label="{{ $item['title'] }}">
                            <img src="{{ $item['image'] }}" width="92" height="92" loading="lazy" decoding="async"
                                 class="apx-news-thumb" alt="">
                        </a>
                    </article>
                @endforeach
            </div>
        </div>
    </div>
</section>

<!-- 5. Clean 11-Caste Ladder with Authentic Minecraft Chat Prefix Chips -->
<section class="apx-section" id="ranks" aria-labelledby="ranks-title">
    <div class="apx-wrap">
        <div class="apx-two-tone-head" data-apx-reveal>
            <h2 id="ranks-title">
                <span data-i18n="home_rank_lead_a">Tatanan Kasta.</span>
                <span class="apx-two-tone-muted" data-i18n="home_rank_lead_b">Dari Wanderer hingga Puncak.</span>
            </h2>

            <div class="d-flex flex-wrap align-items-center gap-3">
                <div class="apx-segmented" role="tablist" aria-label="Kelompok Kasta" data-apx-tablist="castes">
                    @foreach($casteGroups as $gKey => $group)
                        <button type="button" class="apx-seg-btn" role="tab"
                                id="tab-caste-{{ $gKey }}"
                                aria-controls="panel-caste-{{ $gKey }}"
                                aria-selected="{{ $loop->first ? 'true' : 'false' }}"
                                tabindex="{{ $loop->first ? '0' : '-1' }}"
                                data-i18n="{{ $group['labelKey'] }}">
                            {{ $group['label'] }}
                        </button>
                    @endforeach
                </div>

                @if($shopEnabled)
                    <a class="apx-link-inline" href="{{ route('shop.categories.show', 'rank-donatur') }}">
                        <span data-i18n="home_rank_shop">Lihat di Toko</span>
                        <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                    </a>
                @endif
            </div>
        </div>

        @foreach($casteGroups as $gKey => $group)
            <div class="apx-caste-ladder" role="tabpanel" id="panel-caste-{{ $gKey }}"
                 aria-labelledby="tab-caste-{{ $gKey }}" @if(!$loop->first) hidden @endif data-apx-reveal>
                @foreach($group['items'] as $rank)
                    <div class="apx-caste-row">
                        <div>
                            <span class="apx-prefix-chip" style="color: {{ $rank['color'] }};">
                                <span class="apx-caste-dot" style="background: {{ $rank['color'] }};" aria-hidden="true"></span>
                                <span>{{ $rank['prefix'] }}</span>
                            </span>
                            <span class="apx-caste-tier">{{ $rank['tier'] }}</span>
                        </div>
                        <p class="apx-caste-perks">{{ $rank['perks'] }}</p>
                        <span class="apx-caste-weight">Bobot {{ $rank['weight'] }}</span>
                    </div>
                @endforeach
            </div>
        @endforeach
    </div>
</section>

<!-- 6. Original Apexsions Radiant Gold Closing Command Banner -->
<section class="apx-cta-banner-section" id="getting-started" aria-labelledby="join-title">
    <div class="apx-wrap">
        <div class="apx-cta-banner" data-apx-reveal>
            <div>
                <h2 id="join-title" data-i18n="home_cta_title">Petualanganmu dimulai di sini.</h2>
                <p data-i18n="home_cta_sub">
                    Siapkan perlengkapanmu, pilih kerajaan, dan bangun wilayah bersama pemain lain di Paper 26.3.
                </p>
                <div class="d-flex flex-wrap align-items-center gap-3">
                    @if($wikiEnabled)
                        <a class="apx-banner-dark-link" href="{{ route('wiki.pages.show', ['panduan-pemula', 'panduan-15-menit-pertama']) }}">
                            <span data-i18n="home_join_guide">Panduan 15 Menit</span>
                            <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                        </a>
                    @endif
                    @auth
                        @if(plugins()->isEnabled('apexsions-bridge'))
                            <a class="apx-banner-dark-link" href="{{ route('apexsions-bridge.link.index') }}">
                                <span data-i18n="nav_link_mc">Tautkan Minecraft</span>
                                <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                            </a>
                        @endif
                    @else
                        <a class="apx-banner-dark-link" href="{{ route('register') }}">
                            <span data-i18n="nav_register">Daftar</span>
                            <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                        </a>
                    @endauth
                </div>
            </div>

            <div>
                <span class="apx-banner-label" data-i18n="home_cta_ip_label">Salin alamat server (Java &amp; Bedrock 26.3)</span>
                <button type="button" class="apx-banner-copy-box"
                        data-apx-copy="apexsions.com" data-apx-copy-feedback="join-copy-feedback">
                    <span data-apx-copy-label="true">apexsions.com</span>
                    <i class="bi bi-copy" aria-hidden="true"></i>
                </button>

                <div class="apx-banner-bedrock-row">
                    <span>Bedrock: IP <strong>play.apexsions.com</strong> &middot; Port <code>19132</code> (Default)</span>
                    <button type="button" class="apx-banner-bedrock-btn"
                            data-apx-copy="IP: play.apexsions.com | Port: 19132" data-apx-copy-feedback="join-copy-feedback">
                        <i class="bi bi-copy" aria-hidden="true"></i>
                        <span data-i18n="home_copy_bedrock" data-apx-copy-label="true">Salin Bedrock</span>
                    </button>
                </div>

                <div class="apx-banner-steps">
                    <span data-i18n="home_cta_step1">1. Salin IP</span>
                    <span aria-hidden="true">&rarr;</span>
                    <span data-i18n="home_cta_step2">2. Buka Minecraft 26.3</span>
                    <span aria-hidden="true">&rarr;</span>
                    <span data-i18n="home_cta_step3">3. Tambah Server</span>
                </div>

                <output class="apx-banner-feedback" id="join-copy-feedback" role="status"></output>
            </div>
        </div>
    </div>
</section>
@endsection
