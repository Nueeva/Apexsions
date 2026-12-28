@extends('layouts.app')

@section('title', 'Karakter: ' . $account->minecraft_username)

@php
    $rankMeta = [
        'ancestor'  => ['label' => 'ANCESTOR',  'sprite' => 'crown.svg'],
        'architect' => ['label' => 'ARCHITECT', 'sprite' => 'crystal.svg'],
        'overseer'  => ['label' => 'OVERSEER',  'sprite' => 'star.svg'],
        'duke'      => ['label' => 'DUKE',      'sprite' => 'flower.svg'],
        'warden'    => ['label' => 'WARDEN',    'sprite' => 'shield.svg'],
        'herald'    => ['label' => 'HERALD',    'sprite' => 'book.svg'],
        'sions'     => ['label' => 'SIONS',     'sprite' => 'rank-sions.svg'],
        'emperor'   => ['label' => 'EMPEROR',   'sprite' => 'rank-emperor.svg'],
        'sovereign' => ['label' => 'SOVEREIGN', 'sprite' => 'rank-sovereign.svg'],
        'archon'    => ['label' => 'ARCHON',    'sprite' => 'rank-archon.svg'],
        'ascendant' => ['label' => 'ASCENDANT', 'sprite' => 'rank-ascendant.svg'],
        'wanderer'  => ['label' => 'WANDERER',  'sprite' => 'compass.svg'],
    ];

    $currentRankKey = strtolower($account->rank ?? 'wanderer');
    if (!isset($rankMeta[$currentRankKey])) {
        $currentRankKey = 'wanderer';
    }
    $currentRank = $rankMeta[$currentRankKey];

    $staffRanks = ['ancestor', 'architect', 'overseer', 'duke', 'warden', 'herald'];
    $isStaff = in_array($currentRankKey, $staffRanks, true);

    $kingdomMeta = [
        'ZENITHAR'  => ['slug' => 'zenithar',  'icon' => 'bi-sun-fill',  'name' => 'Zenithar',                 'tag' => 'apx-tag--zenithar'],
        'SOLTERRA'  => ['slug' => 'solterra',  'icon' => 'bi-fire',      'name' => 'Solterra',                 'tag' => 'apx-tag--solterra'],
        'SYLVAMOOR' => ['slug' => 'sylvamoor', 'icon' => 'bi-tree-fill', 'name' => 'Sylvamoor',                'tag' => 'apx-tag--sylvamoor'],
        'AETHERION' => ['slug' => 'aetherion', 'icon' => 'bi-stars',     'name' => 'Aetherion (The Conclave)', 'tag' => 'apx-tag--aetherion'],
        'NONE'      => ['slug' => 'none',      'icon' => 'bi-compass',   'name' => 'Belum Memilih',            'tag' => ''],
    ];
    $currentKingdomKey = strtoupper($account->kingdom ?? 'NONE');
    if ($isStaff && ($currentKingdomKey === 'NONE' || empty($currentKingdomKey))) {
        $currentKingdomKey = 'AETHERION';
    }
    $currentKingdom = $kingdomMeta[$currentKingdomKey] ?? $kingdomMeta['NONE'];

    $xpPercent = 0;
    if ($account->required_xp > 0) {
        $xpPercent = min(100, max(0, round(($account->xp / $account->required_xp) * 100)));
    }

    $isBedrock = strtoupper($account->edition ?? 'JAVA') === 'BEDROCK';
    $resolvedBodyUrl = $avatarBody ?? ('https://mc-heads.net/body/' . rawurlencode($account->minecraft_uuid ?: $account->minecraft_username) . '/right');
    $skinTextureUrl = '';
    if (preg_match('#mc-heads\.net/body/([^/]+)#', $resolvedBodyUrl, $m)) {
        $skinTextureUrl = 'https://mc-heads.net/skin/' . $m[1];
    }

    $isOwner = auth()->check() && auth()->id() === $account->user_id;
    $canSeeDeath = auth()->check()
        && ($isOwner || (auth()->user()->role && auth()->user()->role->power >= 80))
        && !empty($account->last_death_location)
        && is_array($account->last_death_location);
@endphp

@if($skinTextureUrl)
    @push('scripts')
        <script src="{{ theme_asset('js/vendor/skinview3d.bundle.js') }}" defer></script>
    @endpush
@endif

@section('content')
<nav aria-label="Breadcrumb">
    <ol class="apx-breadcrumb">
        <li><a href="{{ route('home') }}" data-i18n="nav_home">Beranda</a></li>
        <li aria-hidden="true">/</li>
        <li><a href="{{ url('/leaderboard') }}" data-i18n="profile_btn_leaderboard">Papan Peringkat</a></li>
        <li aria-hidden="true">/</li>
        <li class="text-main fw-semibold" aria-current="page">{{ $account->minecraft_username }}</li>
    </ol>
</nav>

<div class="apx-pub-topbar">
    <a href="{{ url('/leaderboard') }}" class="apx-btn apx-btn-secondary apx-btn-sm">
        <i class="bi bi-arrow-left" aria-hidden="true"></i>
        <span data-i18n="profile_pub_back">Kembali ke Papan Peringkat</span>
    </a>
    <div class="apx-profile-head-actions">
        <button type="button" class="apx-btn apx-btn-secondary apx-btn-sm" data-apx-copy="{{ url()->current() }}">
            <i class="bi bi-share" aria-hidden="true"></i>
            <span data-apx-copy-label="true" data-i18n="profile_pub_share">Salin Tautan Profil</span>
        </button>
        @if($isOwner)
            <a href="{{ url('/profile') }}" class="apx-btn apx-btn-primary apx-btn-sm">
                <i class="bi bi-sliders" aria-hidden="true"></i>
                <span data-i18n="profile_pub_manage">Kelola Profil</span>
            </a>
        @endif
    </div>
</div>

<!-- Public Character Dossier Card -->
<article class="apx-dossier-hero apx-dossier-hero--{{ $currentKingdom['slug'] }}">
    <!-- Left Pedestal: Interactive 3D Skin Stage -->
    <div class="apx-dossier-stage-col">
        <div class="apx-skin-stage" data-apx-skin-stage>
            <div class="apx-skin-aura" aria-hidden="true"></div>
            <img src="{{ $resolvedBodyUrl }}"
                 alt="{{ $account->minecraft_username }}"
                 class="apx-skin-fallback"
                 width="148"
                 height="240"
                 loading="eager"
                 decoding="async"
                 data-fallback-src="{{ theme_asset('img/hero-knight-3d.webp') }}">
            @if($skinTextureUrl)
                <canvas class="apx-skin-canvas"
                        data-skin-url="{{ $skinTextureUrl }}"
                        data-skin-name="{{ $account->minecraft_username }}"
                        width="240"
                        height="310"
                        aria-label="Model karakter 3D {{ $account->minecraft_username }}"></canvas>
                <span class="apx-skin-hint" data-i18n="profile_skin_drag_hint">Seret untuk memutar</span>
            @endif
        </div>

        <div class="apx-dossier-rank-row">
            <span class="apx-rank-chip apx-rank-chip--{{ $currentRankKey }}">
                <img src="{{ theme_asset('img/pixel/' . $currentRank['sprite']) }}" alt="" width="16" height="16" class="apx-px-icon">
                <span>{{ $currentRank['label'] }}</span>
            </span>
            <span class="apx-tag">
                <i class="bi {{ $isBedrock ? 'bi-phone' : 'bi-pc-display' }}" aria-hidden="true"></i>
                {{ $isBedrock ? 'Bedrock' : 'Java' }}
            </span>
        </div>
    </div>

    <!-- Right Column: Identity, Progression, Economy & Metadata -->
    <div class="apx-dossier-info-col">
        <div class="apx-dossier-identity">
            <div class="apx-dossier-name-row">
                <h1>{{ $account->minecraft_username }}</h1>
                @if($account->active_title)
                    <span class="apx-tag apx-tag--gold">
                        <i class="bi bi-award-fill" aria-hidden="true"></i>
                        {{ strip_tags($account->active_title) }}
                    </span>
                @endif
            </div>

            <div class="apx-dossier-meta-line">
                <span class="apx-tag {{ $currentKingdom['tag'] }}">
                    <i class="bi {{ $currentKingdom['icon'] }}" aria-hidden="true"></i>
                    @if($currentKingdomKey === 'AETHERION')
                        <span data-i18n="kingdom_aetherion_name">Aetherion (The Conclave)</span>
                    @elseif($currentKingdomKey === 'NONE')
                        <span data-i18n="kingdom_none_name">Belum Memilih</span>
                    @else
                        <span data-i18n="profile_pub_kingdom_prefix">Kerajaan</span>
                        <span data-i18n="kingdom_{{ strtolower($currentKingdomKey) }}_name">{{ $currentKingdom['name'] }}</span>
                    @endif
                </span>
                @if($account->verified_at)
                    <span class="apx-tag apx-tag--online">
                        <i class="bi bi-patch-check-fill" aria-hidden="true"></i>
                        <span data-i18n="profile_pub_verified">Terverifikasi Resmi</span>
                    </span>
                @else
                    <span class="apx-tag apx-tag--warn">
                        <i class="bi bi-shield" aria-hidden="true"></i>
                        <span data-i18n="profile_pub_unlinked">Karakter In-Game</span>
                    </span>
                @endif
            </div>
        </div>

        <!-- Civilization Level & XP Progress -->
        <div class="apx-meter-card">
            <div class="apx-meter-head">
                <span class="apx-meter-title">
                    <img src="{{ theme_asset('img/pixel/star.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                    <span data-i18n="profile_core_level_label">Level Peradaban</span>
                    <strong class="apx-mono">{{ $account->level }}</strong>
                </span>
                <span class="apx-meter-stat apx-mono">
                    {{ number_format($account->xp) }} / {{ number_format($account->required_xp) }} XP ({{ $xpPercent }}%)
                </span>
            </div>
            <div class="apx-meter-track" role="progressbar" aria-label="Progress Level Peradaban" aria-valuenow="{{ $xpPercent }}" aria-valuemin="0" aria-valuemax="100">
                <div class="apx-meter-fill apx-meter-fill--gold" style="width: {{ $xpPercent }}%;"></div>
            </div>
        </div>

        <!-- Dual Economy KPIs -->
        <div class="apx-dossier-kpis">
            <div class="apx-kpi-card">
                <div class="apx-kpi-icon">
                    <img src="{{ theme_asset('img/pixel/crown.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                </div>
                <div>
                    <span class="apx-kpi-label" data-i18n="profile_balance_rp">Saldo Rupiah</span>
                    <strong class="apx-kpi-value apx-mono">Rp {{ number_format($account->balance_rupiah, 0, ',', '.') }}</strong>
                </div>
            </div>

            <div class="apx-kpi-card">
                <div class="apx-kpi-icon">
                    <img src="{{ theme_asset('img/pixel/item-diamond.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                </div>
                <div>
                    <span class="apx-kpi-label" data-i18n="profile_balance_dia">Saldo Diamond</span>
                    <strong class="apx-kpi-value apx-mono">{{ number_format($account->balance_diamond, 0, ',', '.') }}</strong>
                </div>
            </div>
        </div>

        <!-- Detailed Metadata Grid -->
        <dl class="apx-pub-meta-grid">
            <div class="apx-pub-meta-cell">
                <dt data-i18n="profile_pub_tier_title">Gelar Tingkat</dt>
                <dd>
                    @if($account->level_title)
                        {{ strip_tags($account->level_title) }}
                    @else
                        <span data-i18n="profile_pub_default_title">Pengelana Awal</span>
                    @endif
                </dd>
            </div>
            <div class="apx-pub-meta-cell">
                <dt data-i18n="profile_pub_last_seen">Terakhir Aktif</dt>
                <dd>{{ $account->last_seen_at ? $account->last_seen_at->copy()->locale('id')->diffForHumans() : 'Baru Saja' }}</dd>
            </div>
            <div class="apx-pub-meta-cell">
                <dt data-i18n="profile_pub_uuid">Minecraft UUID</dt>
                <dd class="apx-mono apx-uuid-cell">
                    <span>{{ $account->minecraft_uuid ?: '-' }}</span>
                    @if($account->minecraft_uuid)
                        <button type="button" class="apx-icon-copy-btn" data-apx-copy="{{ $account->minecraft_uuid }}" aria-label="Salin UUID">
                            <i class="bi bi-copy" aria-hidden="true"></i>
                        </button>
                    @endif
                </dd>
            </div>
            <div class="apx-pub-meta-cell">
                <dt data-i18n="profile_pub_status">Status Akun</dt>
                <dd>
                    @if($account->verified_at)
                        <span class="apx-text-online" data-i18n="profile_pub_verified">Terverifikasi Resmi</span>
                    @else
                        <span data-i18n="profile_pub_unlinked">Karakter In-Game</span>
                        <small class="apx-claim-hint" data-i18n="profile_pub_claim_hint">Ketik /link di Minecraft untuk klaim web</small>
                    @endif
                </dd>
            </div>
        </dl>
    </div>
</article>

@if($canSeeDeath)
    @php
        $death = $account->last_death_location;
        $dWorld = $death['world'] ?? 'world';
        $dX = (int) ($death['x'] ?? 0);
        $dY = (int) ($death['y'] ?? 64);
        $dZ = (int) ($death['z'] ?? 0);
        $dCause = $death['death_cause'] ?? 'Tidak diketahui';
        $dTime = $death['death_time'] ?? null;
        $configuredMap = (string) config('apexsions-bridge.map_url', 'https://maps.apexsions.com');
        $blueMapBase = (empty($configuredMap) || str_contains($configuredMap, ':32076'))
            ? 'https://maps.apexsions.com'
            : rtrim($configuredMap, '/');
        $blueMapUrl = "{$blueMapBase}/#{$dWorld}:{$dX}:{$dY}:{$dZ}:500:0:0:0:0:perspective";
        $coordString = "{$dX} {$dY} {$dZ}";
    @endphp
    <section class="apx-panel apx-death-card" aria-labelledby="apxDeathTitle">
        <div class="apx-death-head">
            <div class="apx-death-title-wrap">
                <span class="apx-death-icon" aria-hidden="true"><i class="bi bi-compass-fill"></i></span>
                <div>
                    <h2 id="apxDeathTitle" data-i18n="profile_death_title">Titik Kematian Terakhir (Privat)</h2>
                    <p data-i18n="profile_death_sub">Hanya dapat dilihat oleh pemilik akun &amp; staf</p>
                </div>
            </div>
            <span class="apx-tag apx-tag--danger">
                <i class="bi bi-lock-fill" aria-hidden="true"></i>
                <span data-i18n="profile_death_private_badge">Khusus Pemilik Akun</span>
            </span>
        </div>

        <div class="apx-death-grid">
            <div class="apx-death-cell">
                <span class="apx-death-label" data-i18n="profile_death_dim">Dimensi</span>
                <strong class="apx-mono">{{ $dWorld }}</strong>
            </div>
            <div class="apx-death-cell">
                <span class="apx-death-label" data-i18n="profile_death_coords">Koordinat Terakhir</span>
                <strong class="apx-mono">X: {{ $dX }} &middot; Y: {{ $dY }} &middot; Z: {{ $dZ }}</strong>
            </div>
            <div class="apx-death-cell">
                <span class="apx-death-label" data-i18n="profile_death_cause">Penyebab Kematian</span>
                <strong class="apx-text-danger">{{ $dCause }}</strong>
            </div>
            <div class="apx-death-cell">
                <span class="apx-death-label" data-i18n="profile_death_time">Waktu Kejadian</span>
                <strong>{{ $dTime ? \Carbon\Carbon::parse($dTime)->locale('id')->diffForHumans() . ' (' . \Carbon\Carbon::parse($dTime)->timezone('Asia/Jakarta')->format('d M Y H:i') . ' WIB)' : 'Sesi Terakhir' }}</strong>
            </div>
        </div>

        <div class="apx-death-actions">
            <a href="{{ $blueMapUrl }}" target="_blank" rel="noopener noreferrer" class="apx-btn apx-btn-primary apx-btn-sm">
                <i class="bi bi-map-fill" aria-hidden="true"></i>
                <span data-i18n="profile_death_bluemap_btn">Buka di Peta 3D BlueMap</span>
            </a>
            <button type="button" class="apx-btn apx-btn-secondary apx-btn-sm" data-apx-copy="{{ $coordString }}">
                <i class="bi bi-copy" aria-hidden="true"></i>
                <span data-apx-copy-label="true" data-i18n="profile_death_copy_coords">Salin Koordinat</span>
            </button>
        </div>
    </section>
@endif
@endsection
