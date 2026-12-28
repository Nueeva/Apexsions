@extends('layouts.app')

@section('title', 'Apexsions | Server Minecraft Survival & Kerajaan Indonesia')
@section('description', 'Bermain Minecraft Survival Java & Bedrock 26.3 di tiga kerajaan Apexsions (Zenithar, Solterra, Sylvamoor) dengan 12 kasta sosial dan ekonomi Rupiah. Gabung langsung di apexsions.com (Java 25565 / Bedrock 19132).')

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

    $shopEnabled = plugins()->isEnabled('shop');
    $wikiEnabled = plugins()->isEnabled('wiki');
    $rankShopUrl = $shopEnabled ? route('shop.categories.show', 'rank-donatur') : null;
    $starterGuideUrl = $wikiEnabled ? route('wiki.pages.show', ['panduan-pemula', 'panduan-15-menit-pertama']) : route('rules');

    $renderRankIcon = static function (string $icon): string {
        return match ($icon) {
            'crystal' => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M10 2.2 16 7.4 10 17.8 4 7.4 10 2.2Z"/><path d="M4 7.4h12M10 2.2l-2.3 5.2L10 17.8l2.3-10.4L10 2.2Z"/></svg>',
            'crown' => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 15.2h14l1-8.4-4.2 3.3L10 4.5 6.2 10.1 2 6.8l1 8.4Z"/><path d="M4 17.5h12"/></svg>',
            'diadem' => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M10 3.2c1.5 2.4 2.4 4.2 2.4 5.9a2.4 2.4 0 1 1-4.8 0c0-1.7.9-3.5 2.4-5.9Z"/><path d="M3.2 11.4c2.2 0 4.2 1.2 5.4 3.1M16.8 11.4c-2.2 0-4.2 1.2-5.4 3.1M5.5 16.5h9"/></svg>',
            'star' => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m10 2.4 2.2 5.1 5.4.5-4.1 3.6 1.2 5.3-4.7-2.8-4.7 2.8 1.2-5.3L2.4 8l5.4-.5L10 2.4Z"/></svg>',
            'laurel' => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15.8 4.2C10.5 4.3 6.2 8.1 5.6 14.4c5.8-.5 10.1-4.6 10.2-10.2Z"/><path d="M4.2 15.8 11 9"/></svg>',
            'compass' => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="10" cy="10" r="7.5"/><path d="m13.3 6.7-2.1 5.4-4.5 1.2 2.1-5.4 4.5-1.2Z"/></svg>',
            'eye' => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M2.2 10s3-5.2 7.8-5.2 7.8 5.2 7.8 5.2-3 5.2-7.8 5.2S2.2 10 2.2 10Z"/><circle cx="10" cy="10" r="2.3"/></svg>',
'flower' => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M10 11v7"/><path d="M10 14c-2.8 0-4.2-1.4-4.2-3.2 2.2 0 3.6.9 4.2 3.2Z"/><path d="M10 14c2.8 0 4.2-1.4 4.2-3.2-2.2 0-3.6.9-4.2 3.2Z"/><path d="M6.2 7.8C6.2 5.4 7.7 3.2 10 2.4c2.3.8 3.8 3 3.8 5.4a3.8 3.8 0 0 1-7.6 0Z"/></svg>',
            'shield' => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M10 2.4 16.5 5v4.6c0 4.1-2.8 6.9-6.5 8.1-3.7-1.2-6.5-4-6.5-8.1V5L10 2.4Z"/><path d="m7.5 10.1 1.7 1.7 3.5-3.6"/></svg>',
            'banner' => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 3v14M5 4h10l-2.2 3.5L15 11H5"/></svg>',
            default => '<svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 15.5 10 4.5l6 11-6-2.8-6 2.8Z"/></svg>',
        };
    };

    $patronRanks = [
        [
            'id' => 'sions',
            'name' => 'Sions',
            'tier' => 'Tier II · Apex Donator',
            'icon' => 'crystal',
            'featured' => true,
            'prices' => ['permanent' => 'Rp 800.000', '120d' => 'Rp 550.000', '30d' => 'Rp 225.000'],
            'stats' => [
                ['val' => '10', 'labelKey' => 'caste_stat_homes', 'label' => 'Homes'],
                ['val' => '20', 'labelKey' => 'caste_stat_auctions', 'label' => 'Lelang'],
                ['val' => '15', 'labelKey' => 'caste_stat_enchants', 'label' => 'Enchants'],
                ['val' => '3.0x', 'labelKey' => 'caste_stat_bank', 'label' => 'Bunga Bank'],
            ],
            'perks' => [
                ['key' => 'caste_sions_p1', 'text' => 'Jual +17% · EXP +20% · RTP 50 detik'],
                ['key' => 'caste_sions_p2', 'text' => 'Hybrid Auto-Fish penuh · Hemat Umpan 50% · Cepat AFK +25%'],
                ['key' => 'caste_sions_p3', 'text' => '/craft · /anvil · /smithing · /repair · /feed · /hat · /ec'],
            ],
            'permPerks' => [
                ['key' => 'caste_sions_perm1', 'text' => 'Gratis Sio + Exsio Pass musim ini & diskon 15% musim depan'],
                ['key' => 'caste_sions_perm2', 'text' => 'Bonus saldo Rp 300.000 + seluruh 5 Kit (/kits)'],
                ['key' => 'caste_sions_perm3', 'text' => 'Nickname GUI (/nick) dengan warna & gradien penuh'],
            ],
            'ctaKey' => 'caste_cta_sions',
            'ctaLabel' => 'Pilih Sions di Toko',
            'table' => [
                'homes' => '10',
                'ah' => '20',
                'ce' => '15',
                'bank' => '3.0x',
                'eco' => '+17% / +20%',
                'rtpKey' => 'caste_rtp_sions', 'rtp' => '50 dtk',
                'fishKey' => 'caste_fish_sions', 'fish' => 'Penuh · 50% Umpan · +25% AFK',
                'util' => '/craft, /anvil, /smithing, /repair, /feed, /hat, /ec',
                'nickKey' => 'caste_nick_sions', 'nick' => 'Warna & Gradien*',
                'bpKey' => 'caste_bp_sions', 'bp' => 'Gratis Sio+Exsio & 15% Off*',
                'kitKey' => 'caste_kit_sions', 'kit' => 'Rp 300rb · 5 Kit*',
            ],
        ],
        [
            'id' => 'emperor',
            'name' => 'Emperor',
            'tier' => 'Tier II · Donator 4',
            'icon' => 'crown',
            'featured' => false,
            'prices' => ['permanent' => 'Rp 450.000', '120d' => 'Rp 320.000', '30d' => 'Rp 135.000'],
            'stats' => [
                ['val' => '7', 'labelKey' => 'caste_stat_homes', 'label' => 'Homes'],
                ['val' => '14', 'labelKey' => 'caste_stat_auctions', 'label' => 'Lelang'],
                ['val' => '11', 'labelKey' => 'caste_stat_enchants', 'label' => 'Enchants'],
                ['val' => '2.0x', 'labelKey' => 'caste_stat_bank', 'label' => 'Bunga Bank'],
            ],
            'perks' => [
                ['key' => 'caste_emp_p1', 'text' => 'Jual +12% · EXP +14% · RTP 1m 10d'],
                ['key' => 'caste_emp_p2', 'text' => 'Auto-Fish penuh · 40% Hemat Umpan · +20% Cepat AFK'],
                ['key' => 'caste_emp_p3', 'text' => '/repair, /feed (5m), /hat, /anvil, /smithing, /craft, /ec'],
            ],
            'permLine' => ['key' => 'caste_emp_perm', 'text' => 'Gratis Sio Pass (+10% diskon), /nick warna, 4 Kit & Rp 180rb'],
            'ctaKey' => 'caste_cta_emperor',
            'ctaLabel' => 'Pilih Emperor',
            'table' => [
                'homes' => '7',
                'ah' => '14',
                'ce' => '11',
                'bank' => '2.0x',
                'eco' => '+12% / +14%',
                'rtpKey' => 'caste_rtp_emp', 'rtp' => '1m 10d',
                'fishKey' => 'caste_fish_emp', 'fish' => 'Penuh · 40% Umpan · +20% AFK',
                'util' => '/craft, /anvil, /smithing, /repair, /feed, /hat, /ec',
                'nickKey' => 'caste_nick_emp', 'nick' => 'Warna Solid*',
                'bpKey' => 'caste_bp_emp', 'bp' => 'Gratis Sio & 10% Off*',
                'kitKey' => 'caste_kit_emp', 'kit' => 'Rp 180rb · 4 Kit*',
            ],
        ],
        [
            'id' => 'sovereign',
            'name' => 'Sovereign',
            'tier' => 'Tier II · Donator 3',
            'icon' => 'diadem',
            'featured' => false,
            'prices' => ['permanent' => 'Rp 250.000', '120d' => 'Rp 180.000', '30d' => 'Rp 75.000'],
            'stats' => [
                ['val' => '5', 'labelKey' => 'caste_stat_homes', 'label' => 'Homes'],
                ['val' => '10', 'labelKey' => 'caste_stat_auctions', 'label' => 'Lelang'],
                ['val' => '8', 'labelKey' => 'caste_stat_enchants', 'label' => 'Enchants'],
                ['val' => '1.5x', 'labelKey' => 'caste_stat_bank', 'label' => 'Bunga Bank'],
            ],
            'perks' => [
                ['key' => 'caste_sov_p1', 'text' => 'Jual +8% · EXP +10% · RTP 1m 35d'],
                ['key' => 'caste_sov_p2', 'text' => 'Auto-Fish penuh · 30% Hemat Umpan · +15% Cepat AFK'],
                ['key' => 'caste_sov_p3', 'text' => '/craft, /anvil, /smithing & /enderchest portabel'],
            ],
            'permLine' => ['key' => 'caste_sov_perm', 'text' => 'Akses /nick GUI, 3 Kit (Sovereign s/d Ascendant) & Rp 120rb'],
            'ctaKey' => 'caste_cta_sovereign',
            'ctaLabel' => 'Pilih Sovereign',
            'table' => [
                'homes' => '5',
                'ah' => '10',
                'ce' => '8',
                'bank' => '1.5x',
                'eco' => '+8% / +10%',
                'rtpKey' => 'caste_rtp_sov', 'rtp' => '1m 35d',
                'fishKey' => 'caste_fish_sov', 'fish' => 'Penuh · 30% Umpan · +15% AFK',
                'util' => '/craft, /anvil, /smithing, /ec',
                'nickKey' => 'caste_nick_sov', 'nick' => 'Nama Samaran*',
                'bpKey' => null, 'bp' => null,
                'kitKey' => 'caste_kit_sov', 'kit' => 'Rp 120rb · 3 Kit*',
            ],
        ],
        [
            'id' => 'archon',
            'name' => 'Archon',
            'tier' => 'Tier II · Donator 2',
            'icon' => 'star',
            'featured' => false,
            'prices' => ['permanent' => 'Rp 135.000', '120d' => 'Rp 95.000', '30d' => 'Rp 40.000'],
            'stats' => [
                ['val' => '4', 'labelKey' => 'caste_stat_homes', 'label' => 'Homes'],
                ['val' => '7', 'labelKey' => 'caste_stat_auctions', 'label' => 'Lelang'],
                ['val' => '6', 'labelKey' => 'caste_stat_enchants', 'label' => 'Enchants'],
                ['val' => '1.2x', 'labelKey' => 'caste_stat_bank', 'label' => 'Bunga Bank'],
            ],
            'perks' => [
                ['key' => 'caste_arc_p1', 'text' => 'Jual +5% · EXP +8% · RTP 2 menit'],
                ['key' => 'caste_arc_p2', 'text' => 'Auto-Catch Trident & Depths · 20% Hemat Umpan · +10% AFK'],
                ['key' => 'caste_arc_p3', 'text' => 'Utilitas /craft & /enderchest (/ec) di mana saja'],
            ],
            'permLine' => ['key' => 'caste_arc_perm', 'text' => 'Kit Archon + Ascendant berkala & bonus saldo Rp 80rb'],
            'ctaKey' => 'caste_cta_archon',
            'ctaLabel' => 'Pilih Archon',
            'table' => [
                'homes' => '4',
                'ah' => '7',
                'ce' => '6',
                'bank' => '1.2x',
                'eco' => '+5% / +8%',
                'rtpKey' => 'caste_rtp_arc', 'rtp' => '2 mnt',
                'fishKey' => 'caste_fish_arc', 'fish' => 'Trident & Depths · 20% Umpan · +10% AFK',
                'util' => '/craft, /ec',
                'nickKey' => null, 'nick' => null,
                'bpKey' => null, 'bp' => null,
                'kitKey' => 'caste_kit_arc', 'kit' => 'Rp 80rb · 2 Kit*',
            ],
        ],
        [
            'id' => 'ascendant',
            'name' => 'Ascendant',
            'tier' => 'Tier II · Donator 1',
            'icon' => 'laurel',
            'featured' => false,
            'prices' => ['permanent' => 'Rp 65.000', '120d' => 'Rp 45.000', '30d' => 'Rp 20.000'],
            'stats' => [
                ['val' => '3', 'labelKey' => 'caste_stat_homes', 'label' => 'Homes'],
                ['val' => '4', 'labelKey' => 'caste_stat_auctions', 'label' => 'Lelang'],
                ['val' => '5', 'labelKey' => 'caste_stat_enchants', 'label' => 'Enchants'],
                ['val' => '+5%', 'labelKey' => 'caste_stat_exp', 'label' => 'Bonus EXP'],
            ],
            'perks' => [
                ['key' => 'caste_asc_p1', 'text' => 'Jual +3% · EXP +5% · RTP 2m 15d'],
                ['key' => 'caste_asc_p2', 'text' => 'Buka Auto-Catch Trident Rod + 10% Hemat Umpan'],
                ['key' => 'caste_asc_p3', 'text' => 'Prefix hijau zamrud di chat, tab & papan nama'],
            ],
            'permLine' => ['key' => 'caste_asc_perm', 'text' => 'Kit Ascendant berkala (/kits) & bonus saldo Rp 50rb'],
            'ctaKey' => 'caste_cta_ascendant',
            'ctaLabel' => 'Pilih Ascendant',
            'table' => [
                'homes' => '3',
                'ah' => '4',
                'ce' => '5',
                'bank' => null,
                'eco' => '+3% / +5%',
                'rtpKey' => 'caste_rtp_asc', 'rtp' => '2m 15d',
                'fishKey' => 'caste_fish_asc', 'fish' => 'Trident Rod · 10% Umpan',
                'util' => null,
                'nickKey' => null, 'nick' => null,
                'bpKey' => null, 'bp' => null,
                'kitKey' => 'caste_kit_asc', 'kit' => 'Rp 50rb · 1 Kit*',
            ],
        ],
    ];

    $staffRanks = [
        [
            'id' => 'ancestor',
            'name' => 'Ancestor',
            'tier' => 'Tier V · Founder',
            'icon' => 'crown',
            'badgeKey' => 'caste_staff_conclave_badge',
            'badge' => 'Aetherion Conclave',
            'descKey' => 'caste_staff_ancestor_desc',
            'desc' => 'Pemilik dan perancang utama hukum dunia, siklus musim 120 hari, serta arah pengembangan.',
        ],
        [
            'id' => 'architect',
            'name' => 'Architect',
            'tier' => 'Tier IV · Otoritas',
            'icon' => 'compass',
            'badgeKey' => 'caste_staff_conclave_badge',
            'badge' => 'Aetherion Conclave',
            'descKey' => 'caste_staff_architect_desc',
            'desc' => 'Arsitektur dunia, pembangunan ibukota kerajaan, dungeon, dan stabilitas teknis plugin.',
        ],
        [
            'id' => 'overseer',
            'name' => 'Overseer',
            'tier' => 'Tier IV · Otoritas',
            'icon' => 'eye',
            'badgeKey' => 'caste_staff_conclave_badge',
            'badge' => 'Aetherion Conclave',
            'descKey' => 'caste_staff_overseer_desc',
            'desc' => 'Audit keseimbangan ekonomi, inspeksi celah anomali, dan integritas kompetisi.',
        ],
        [
            'id' => 'duke',
            'name' => 'Duke',
            'tier' => 'Tier IV · Otoritas',
            'icon' => 'flower',
            'badgeKey' => 'caste_staff_conclave_badge',
            'badge' => 'Aetherion Conclave',
            'descKey' => 'caste_staff_duke_desc',
            'desc' => 'Operator dan pengawasan administrasi realm bersama Dewan Otoritas.',
        ],
        [
            'id' => 'warden',
            'name' => 'Warden',
            'tier' => 'Tier III · Head Staff',
            'icon' => 'shield',
            'badgeKey' => 'caste_staff_mod_badge',
            'badge' => 'Tim Moderasi',
            'descKey' => 'caste_staff_warden_desc',
            'desc' => 'Penegakan peraturan server, penanganan tiket banding, dan koordinasi moderasi.',
        ],
        [
            'id' => 'herald',
            'name' => 'Herald',
            'tier' => 'Tier III · Moderator',
            'icon' => 'banner',
            'badgeKey' => 'caste_staff_mod_badge',
            'badge' => 'Tim Moderasi',
            'descKey' => 'caste_staff_herald_desc',
            'desc' => 'Pembimbing warga baru, moderasi obrolan harian, dan dukungan komunitas Discord.',
        ],
    ];

    $casteTabs = [
        'patrons' => ['labelKey' => 'home_caste_tab_patrons', 'label' => 'Donatur (5)'],
        'conclave' => ['labelKey' => 'home_caste_tab_conclave', 'label' => 'Staf (6)'],
        'foundation' => ['labelKey' => 'home_caste_tab_foundation', 'label' => 'Warga (1)'],
    ];

    $sionsRank = $patronRanks[0];
    $otherPatrons = array_slice($patronRanks, 1);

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
                    Survival Minecraft Java &amp; Bedrock 26.3 di tiga kerajaan berdaulat dengan 12 kasta sosial, ekonomi Rupiah &amp; Diamond, serta musim 120 hari.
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

<!-- 5. Redesigned 11-Caste Showcase: Sions Apex Banner, 2x2 Donator Grid, Billing Toggle & Comparison Matrix -->
<section class="apx-section" id="ranks" aria-labelledby="ranks-title" data-apx-caste-root data-caste-term="permanent" data-caste-view="cards">
    <div class="apx-wrap">
        <div class="apx-two-tone-head" data-apx-reveal>
            <h2 id="ranks-title">
                <span data-i18n="home_rank_lead_a">Tatanan Kasta.</span>
                <span class="apx-two-tone-muted" data-i18n="home_rank_lead_b">Dari Wanderer hingga Puncak.</span>
            </h2>

            <div class="apx-caste-head-actions">
                <div class="apx-segmented apx-caste-tablist" role="tablist" aria-label="Kelompok Kasta" data-apx-tablist="castes">
                    @foreach($casteTabs as $gKey => $tabMeta)
                        <button type="button" class="apx-seg-btn" role="tab"
                                id="tab-caste-{{ $gKey }}"
                                aria-controls="panel-caste-{{ $gKey }}"
                                aria-selected="{{ $loop->first ? 'true' : 'false' }}"
                                tabindex="{{ $loop->first ? '0' : '-1' }}"
                                data-i18n="{{ $tabMeta['labelKey'] }}">
                            {{ $tabMeta['label'] }}
                        </button>
                    @endforeach
                </div>

                @if($rankShopUrl)
                    <a class="apx-link-inline" href="{{ $rankShopUrl }}">
                        <span data-i18n="home_rank_shop">Lihat di Toko</span>
                        <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                    </a>
                @endif
            </div>
        </div>

        <!-- TAB 1: DONATUR (5) -->
        <div class="apx-caste-panel" role="tabpanel" id="panel-caste-patrons" aria-labelledby="tab-caste-patrons" data-apx-reveal>
            <div class="apx-caste-toolbar">
                <div class="apx-caste-term-group" role="radiogroup" aria-label="Pilih durasi paket">
                    <button type="button" class="apx-caste-term-btn" role="radio" aria-checked="true" data-caste-term-btn="permanent">
                        <span data-i18n="caste_term_perm">Permanen</span>
                        <span class="apx-caste-term-tag" data-i18n="caste_term_perm_badge">Bonus Penuh</span>
                    </button>
                    <button type="button" class="apx-caste-term-btn" role="radio" aria-checked="false" data-caste-term-btn="120d">
                        <span data-i18n="caste_term_120d">120 Hari</span>
                    </button>
                    <button type="button" class="apx-caste-term-btn" role="radio" aria-checked="false" data-caste-term-btn="30d">
                        <span data-i18n="caste_term_30d">30 Hari</span>
                    </button>
                </div>

                <div class="apx-caste-view-group" role="group" aria-label="Mode tampilan kasta">
                    <button type="button" class="apx-caste-view-btn" aria-pressed="true" data-caste-view-btn="cards">
                        <svg viewBox="0 0 18 18" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                            <rect x="2" y="2" width="14" height="5" rx="1.5"/>
                            <rect x="2" y="9.5" width="6" height="6.5" rx="1.5"/>
                            <rect x="10" y="9.5" width="6" height="6.5" rx="1.5"/>
                        </svg>
                        <span data-i18n="caste_view_cards">Tampilan Kartu</span>
                    </button>
                    <button type="button" class="apx-caste-view-btn" aria-pressed="false" data-caste-view-btn="table">
                        <svg viewBox="0 0 18 18" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                            <rect x="2" y="2.5" width="14" height="13" rx="1.5"/>
                            <path d="M2 7h14M7 7v8.5M12 7v8.5"/>
                        </svg>
                        <span data-i18n="caste_view_table">Tabel Perbandingan</span>
                    </button>
                </div>
            </div>

            <!-- View A: Sions Featured Apex Banner + 2x2 Donator Grid -->
            <div class="apx-caste-cards-pane" data-caste-pane="cards">
                <!-- Featured Apex Banner: SIONS -->
                <article class="apx-caste-featured apx-rank--sions">
                    <div class="apx-caste-featured-main">
                        <div class="apx-caste-id-row">
                            <span class="apx-rank-emblem">{!! $renderRankIcon($sionsRank['icon']) !!}</span>
                            <div>
                                <div class="apx-caste-name-line">
                                    <h3 class="apx-caste-name">{{ $sionsRank['name'] }}</h3>
                                    <span class="apx-caste-apex-pill" data-i18n="caste_sions_badge">Kasta Donatur Puncak</span>
                                </div>
                                <span class="apx-caste-tier-label">{{ $sionsRank['tier'] }}</span>
                            </div>
                        </div>

                        <p class="apx-caste-lead" data-i18n="caste_sions_lead">
                            Kasta donatur tertinggi dengan akses penuh seluruh kit, BattlePass musiman gratis, dan bonus pancing maksimal.
                        </p>

                        <div class="apx-caste-stat-strip">
                            @foreach($sionsRank['stats'] as $stat)
                                <div class="apx-caste-stat">
                                    <strong>{{ $stat['val'] }}</strong>
                                    <span data-i18n="{{ $stat['labelKey'] }}">{{ $stat['label'] }}</span>
                                </div>
                            @endforeach
                        </div>

                        <ul class="apx-caste-perk-list">
                            @foreach($sionsRank['perks'] as $perk)
                                <li>
                                    <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m3.5 8.2 3 3 6-6.5"/></svg>
                                    <span data-i18n="{{ $perk['key'] }}">{{ $perk['text'] }}</span>
                                </li>
                            @endforeach
                        </ul>
                    </div>

                    <div class="apx-caste-featured-aside">
                        <div class="apx-caste-price-box">
                            <div class="apx-caste-price-row">
                                <span class="apx-caste-price"
                                      data-caste-price
                                      data-price-permanent="{{ $sionsRank['prices']['permanent'] }}"
                                      data-price-120d="{{ $sionsRank['prices']['120d'] }}"
                                      data-price-30d="{{ $sionsRank['prices']['30d'] }}">
                                    {{ $sionsRank['prices']['permanent'] }}
                                </span>
                                <span class="apx-caste-term-pill" data-caste-term-pill data-i18n="caste_pill_permanent">Permanen</span>
                            </div>
                            <p class="apx-caste-price-sub" data-caste-term-sub data-i18n="caste_sub_permanent">
                                Seumur hidup · Bonus penuh aktif
                            </p>

                            <div class="apx-caste-perm-box" data-caste-perm-block>
                                <span class="apx-caste-perm-status" data-caste-perm-status data-i18n="caste_perm_active">Termasuk di paket Permanen</span>
                                <ul class="apx-caste-perm-list">
                                    @foreach($sionsRank['permPerks'] as $pPerk)
                                        <li data-i18n="{{ $pPerk['key'] }}">{{ $pPerk['text'] }}</li>
                                    @endforeach
                                </ul>
                            </div>

                            @if($rankShopUrl)
                                <a class="apx-caste-cta apx-caste-cta--primary" href="{{ $rankShopUrl }}">
                                    <span data-i18n="{{ $sionsRank['ctaKey'] }}">{{ $sionsRank['ctaLabel'] }}</span>
                                    <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                                </a>
                            @endif
                        </div>
                    </div>
                </article>

                <!-- 2x2 Donator Grid: EMPEROR, SOVEREIGN, ARCHON, ASCENDANT -->
                <div class="apx-caste-grid">
                    @foreach($otherPatrons as $rank)
                        <article class="apx-caste-card apx-rank--{{ $rank['id'] }}">
                            <div class="apx-caste-card-head">
                                <div class="apx-caste-id-row">
                                    <span class="apx-rank-emblem">{!! $renderRankIcon($rank['icon']) !!}</span>
                                    <div>
                                        <h3 class="apx-caste-name">{{ $rank['name'] }}</h3>
                                        <span class="apx-caste-tier-label">{{ $rank['tier'] }}</span>
                                    </div>
                                </div>

                                <div class="apx-caste-card-pricing">
                                    <span class="apx-caste-price"
                                          data-caste-price
                                          data-price-permanent="{{ $rank['prices']['permanent'] }}"
                                          data-price-120d="{{ $rank['prices']['120d'] }}"
                                          data-price-30d="{{ $rank['prices']['30d'] }}">
                                        {{ $rank['prices']['permanent'] }}
                                    </span>
                                    <span class="apx-caste-card-term" data-caste-term-pill data-i18n="caste_pill_permanent">Permanen</span>
                                </div>
                            </div>

                            <div class="apx-caste-stat-strip apx-caste-stat-strip--compact">
                                @foreach($rank['stats'] as $stat)
                                    <div class="apx-caste-stat">
                                        <strong>{{ $stat['val'] }}</strong>
                                        <span data-i18n="{{ $stat['labelKey'] }}">{{ $stat['label'] }}</span>
                                    </div>
                                @endforeach
                            </div>

                            <ul class="apx-caste-perk-list">
                                @foreach($rank['perks'] as $perk)
                                    <li>
                                        <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m3.5 8.2 3 3 6-6.5"/></svg>
                                        <span data-i18n="{{ $perk['key'] }}">{{ $perk['text'] }}</span>
                                    </li>
                                @endforeach
                            </ul>

                            <div class="apx-caste-perm-inline" data-caste-perm-block>
                                <span class="apx-caste-perm-status" data-caste-perm-status data-i18n="caste_perm_active">Termasuk di paket Permanen</span>
                                <p data-i18n="{{ $rank['permLine']['key'] }}">{{ $rank['permLine']['text'] }}</p>
                            </div>

                            @if($rankShopUrl)
                                <div class="apx-caste-card-foot">
                                    <a class="apx-caste-cta" href="{{ $rankShopUrl }}">
                                        <span data-i18n="{{ $rank['ctaKey'] }}">{{ $rank['ctaLabel'] }}</span>
                                        <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                                    </a>
                                </div>
                            @endif
                        </article>
                    @endforeach
                </div>
            </div>

            <!-- View B: Semantic Sticky Comparison Table -->
            <div class="apx-caste-table-pane" data-caste-pane="table" hidden>
                <div tabindex="0" role="region" aria-labelledby="caste-compare-caption" class="apx-caste-table-wrap">
                    <table class="apx-caste-table">
                        <caption id="caste-compare-caption" data-caste-table-caption data-i18n="caste_tbl_caption_permanent">
                            Perbandingan 5 Kasta Donatur (Paket Permanen)
                        </caption>
                        <thead>
                            <tr>
                                <th scope="col" data-i18n="caste_tbl_feature">Fitur &amp; Benefit</th>
                                @foreach($patronRanks as $rank)
                                    <th scope="col" class="apx-caste-col--{{ $rank['id'] }}">
                                        <span class="apx-caste-th-badge apx-rank--{{ $rank['id'] }}">
                                            <span class="apx-caste-th-icon">{!! $renderRankIcon($rank['icon']) !!}</span>
                                            <span>{{ $rank['name'] }}</span>
                                        </span>
                                    </th>
                                @endforeach
                            </tr>
                        </thead>
                        <tbody>
                            <tr class="apx-caste-tr-price">
                                <th scope="row" data-i18n="caste_tbl_price">Harga Paket</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }}">
                                        <strong class="apx-caste-tbl-price"
                                                data-caste-price
                                                data-price-permanent="{{ $rank['prices']['permanent'] }}"
                                                data-price-120d="{{ $rank['prices']['120d'] }}"
                                                data-price-30d="{{ $rank['prices']['30d'] }}">
                                            {{ $rank['prices']['permanent'] }}
                                        </strong>
                                    </td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_homes">Maksimal Homes</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }} apx-num">{{ $rank['table']['homes'] }}</td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_ah">Slot Lelang (/ah)</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }} apx-num">{{ $rank['table']['ah'] }}</td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_ce">Custom Enchants / Item</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }} apx-num">{{ $rank['table']['ce'] }}</td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_bank">Bunga Bank (/bank)</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }} apx-num">
                                        @if($rank['table']['bank'])
                                            {{ $rank['table']['bank'] }}
                                        @else
                                            <span class="apx-caste-muted-val" data-i18n="caste_val_std">Standar</span>
                                        @endif
                                    </td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_eco">Bonus Jual &amp; EXP</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }} apx-num">{{ $rank['table']['eco'] }}</td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_rtp">Cooldown RTP</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }} apx-num" data-i18n="{{ $rank['table']['rtpKey'] }}">{{ $rank['table']['rtp'] }}</td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_fish">Hybrid Auto-Fish</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }}" data-i18n="{{ $rank['table']['fishKey'] }}">{{ $rank['table']['fish'] }}</td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_util">Utilitas Portabel</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }}">
                                        @if($rank['table']['util'])
                                            <code>{{ $rank['table']['util'] }}</code>
                                        @else
                                            <span class="apx-caste-muted-val" data-i18n="caste_val_std">Standar</span>
                                        @endif
                                    </td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_nick">Nickname (/nick)*</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }}">
                                        @if($rank['table']['nick'])
                                            <span data-i18n="{{ $rank['table']['nickKey'] }}">{{ $rank['table']['nick'] }}</span>
                                        @else
                                            <span class="apx-caste-muted-val" data-i18n="caste_val_no">Tidak</span>
                                        @endif
                                    </td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_bp">Bonus BattlePass*</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }}">
                                        @if($rank['table']['bp'])
                                            <span data-i18n="{{ $rank['table']['bpKey'] }}">{{ $rank['table']['bp'] }}</span>
                                        @else
                                            <span class="apx-caste-muted-val" data-i18n="caste_val_no">Tidak</span>
                                        @endif
                                    </td>
                                @endforeach
                            </tr>
                            <tr>
                                <th scope="row" data-i18n="caste_tbl_kit">Bonus Saldo &amp; Kit*</th>
                                @foreach($patronRanks as $rank)
                                    <td class="apx-caste-col--{{ $rank['id'] }}" data-i18n="{{ $rank['table']['kitKey'] }}">{{ $rank['table']['kit'] }}</td>
                                @endforeach
                            </tr>
                        </tbody>
                    </table>
                </div>

                <div class="apx-caste-table-foot">
                    <p data-i18n="caste_tbl_note">
                        * Khusus pembelian paket Permanen (seumur hidup). Paket Trial 30 &amp; 120 Hari tidak menyertakan bonus satu kali, Kit permanen, atau BattlePass gratis.
                    </p>
                    @if($rankShopUrl)
                        <a class="apx-caste-cta apx-caste-cta--primary" href="{{ $rankShopUrl }}">
                            <span data-i18n="home_rank_shop">Lihat di Toko</span>
                            <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                        </a>
                    @endif
                </div>
            </div>
        </div>

        <!-- TAB 2: STAF (6) -->
        <div class="apx-caste-panel" role="tabpanel" id="panel-caste-conclave" aria-labelledby="tab-caste-conclave" hidden data-apx-reveal>
            <div class="apx-caste-staff-grid">
                @foreach($staffRanks as $staff)
                    <article class="apx-caste-staff-card apx-rank--{{ $staff['id'] }}">
                        <div class="apx-caste-staff-head">
                            <div class="apx-caste-id-row">
                                <span class="apx-rank-emblem">{!! $renderRankIcon($staff['icon']) !!}</span>
                                <div>
                                    <h3 class="apx-caste-name">{{ $staff['name'] }}</h3>
                                    <span class="apx-caste-tier-label">{{ $staff['tier'] }}</span>
                                </div>
                            </div>
                            <span class="apx-caste-role-pill" data-i18n="{{ $staff['badgeKey'] }}">{{ $staff['badge'] }}</span>
                        </div>
                        <p class="apx-caste-staff-desc" data-i18n="{{ $staff['descKey'] }}">{{ $staff['desc'] }}</p>
                    </article>
                @endforeach
            </div>
        </div>

        <!-- TAB 3: WARGA (1) -->
        <div class="apx-caste-panel" role="tabpanel" id="panel-caste-foundation" aria-labelledby="tab-caste-foundation" hidden data-apx-reveal>
            <article class="apx-caste-citizen-card apx-rank--wanderer">
                <div class="apx-caste-citizen-main">
                    <div class="apx-caste-id-row">
                        <span class="apx-rank-emblem">{!! $renderRankIcon('wanderer') !!}</span>
                        <div>
                            <div class="apx-caste-name-line">
                                <h3 class="apx-caste-name">Wanderer</h3>
                                <span class="apx-caste-free-pill" data-i18n="caste_citizen_badge">Gratis Bawaan</span>
                            </div>
                            <span class="apx-caste-tier-label" data-i18n="caste_citizen_title">Kasta Awal Semua Pemain</span>
                        </div>
                    </div>

                    <p class="apx-caste-lead" data-i18n="caste_citizen_desc">
                        Setiap warga baru langsung mendapatkan akses penuh ke inti permainan Apexsions tanpa biaya, dari memilih kerajaan hingga mendaki Level 100.
                    </p>

                    <ul class="apx-caste-perk-list apx-caste-perk-list--two-col">
                        <li>
                            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m3.5 8.2 3 3 6-6.5"/></svg>
                            <span data-i18n="caste_citizen_p1">Bebas pilih 3 Kerajaan (Zenithar, Solterra, Sylvamoor)</span>
                        </li>
                        <li>
                            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m3.5 8.2 3 3 6-6.5"/></svg>
                            <span data-i18n="caste_citizen_p2">Klaim wilayah (/k claim), Lelang (/ah) &amp; Custom Enchants (/ce)</span>
                        </li>
                        <li>
                            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m3.5 8.2 3 3 6-6.5"/></svg>
                            <span data-i18n="caste_citizen_p3">Progresi Level 1 sampai 100, BattlePass gratis &amp; 36 Ikan 3D</span>
                        </li>
                        <li>
                            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m3.5 8.2 3 3 6-6.5"/></svg>
                            <span data-i18n="caste_citizen_p4">Dukungan penuh Java &amp; Bedrock 26.3 lewat port default</span>
                        </li>
                    </ul>
                </div>

                <div class="apx-caste-citizen-actions">
                    <button type="button" class="apx-caste-cta apx-caste-cta--primary"
                            data-apx-copy="apexsions.com" data-apx-copy-feedback="join-copy-feedback">
                        <span data-apx-copy-label="true">Salin IP: apexsions.com</span>
                        <i class="bi bi-copy" aria-hidden="true"></i>
                    </button>
                    <a class="apx-caste-cta" href="{{ $starterGuideUrl }}">
                        <span data-i18n="home_join_guide">Panduan 15 Menit</span>
                        <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                    </a>
                </div>
            </article>
        </div>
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
                    <span>Bedrock: IP <strong>apexsions.com</strong> &middot; Port <code>19132</code> (Default)</span>
                    <button type="button" class="apx-banner-bedrock-btn"
                            data-apx-copy="IP: apexsions.com | Port: 19132" data-apx-copy-feedback="join-copy-feedback">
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
