@extends('layouts.app')

@section('title', 'Papan Peringkat Realm | Apexsions')
@section('description', 'Papan peringkat publik Apexsions: Top 10 Level & EXP, Top 10 Saldo Rupiah, dan dominasi tiga kerajaan.')

@php
    $rankLabels = [
        'ancestor' => ['name' => 'Ancestor', 'sprite' => 'crown.svg'],
        'architect' => ['name' => 'Architect', 'sprite' => 'crown.svg'],
        'overseer' => ['name' => 'Overseer', 'sprite' => 'shield.svg'],
        'warden' => ['name' => 'Warden', 'sprite' => 'shield.svg'],
        'herald' => ['name' => 'Herald', 'sprite' => 'shield.svg'],
        'sions' => ['name' => 'Sions', 'sprite' => 'rank-sions.svg'],
        'emperor' => ['name' => 'Emperor', 'sprite' => 'rank-emperor.svg'],
        'sovereign' => ['name' => 'Sovereign', 'sprite' => 'rank-sovereign.svg'],
        'archon' => ['name' => 'Archon', 'sprite' => 'rank-archon.svg'],
        'ascendant' => ['name' => 'Ascendant', 'sprite' => 'rank-ascendant.svg'],
        'wanderer' => ['name' => 'Wanderer', 'sprite' => 'compass.svg'],
    ];

    $kingdomMeta = [
        'ZENITHAR' => ['tag' => 'apx-tag--zenithar', 'icon' => 'bi-sun', 'name' => 'Zenithar', 'img' => 'home-zenithar.webp', 'slug' => 'zenithar'],
        'SOLTERRA' => ['tag' => 'apx-tag--solterra', 'icon' => 'bi-fire', 'name' => 'Solterra', 'img' => 'home-solterra.webp', 'slug' => 'solterra'],
        'SYLVAMOOR' => ['tag' => 'apx-tag--sylvamoor', 'icon' => 'bi-tree', 'name' => 'Sylvamoor', 'img' => 'home-sylvamoor.webp', 'slug' => 'sylvamoor'],
        'NONE' => ['tag' => '', 'icon' => 'bi-compass', 'name' => 'Tanpa Kerajaan', 'img' => null, 'slug' => 'none'],
    ];

    $totalKingdomLevels = 0;
    $leadingKingdomKey = null;
    $maxKingdomLevels = 0;
    foreach ($kingdoms as $kKey => $kData) {
        $lvl = (int) ($kData['total_levels'] ?? 0);
        $totalKingdomLevels += $lvl;
        if ($lvl > $maxKingdomLevels) {
            $maxKingdomLevels = $lvl;
            $leadingKingdomKey = strtoupper($kKey);
        }
    }
    $fallbackAvatar = theme_asset('img/pixel/shield.svg');
@endphp

@section('content')
    <nav aria-label="Breadcrumb">
        <ol class="apx-breadcrumb">
            <li><a href="{{ route('home') }}" data-i18n="nav_home">Beranda</a></li>
            <li aria-hidden="true">/</li>
            <li class="text-main fw-semibold" aria-current="page" data-i18n="nav_leaderboard">Papan Peringkat</li>
        </ol>
    </nav>

    <header class="apx-page-head">
        <div>
            <h1 data-i18n="leaderboard_title">Papan Peringkat Peradaban</h1>
            <p data-i18n="leaderboard_desc">Peringkat warga tertinggi berdasarkan Level &amp; EXP serta Saldo Rupiah. Akun staf dan Aetherion disaring otomatis.</p>
        </div>
        @if(Route::has('apexsions-bridge.feed'))
            <a href="{{ route('apexsions-bridge.feed') }}" class="apx-btn apx-btn-secondary">
                <i class="bi bi-broadcast" aria-hidden="true"></i>
                <span data-i18n="nav_feed">Kronik Realm</span>
            </a>
        @endif
    </header>

    <!-- Three Kingdoms Dominance Summary with Real Kingdom Scenery -->
    <section aria-label="Dominasi Tiga Kerajaan">
        <div class="apx-lb-kingdoms">
            @foreach($kingdoms as $kKey => $kData)
                @php
                    $kUpper = strtoupper($kKey);
                    $km = $kingdomMeta[$kUpper] ?? $kingdomMeta['NONE'];
                    $kLevels = (int) ($kData['total_levels'] ?? 0);
                    $sharePct = $totalKingdomLevels > 0 ? (int) round(($kLevels / $totalKingdomLevels) * 100) : 0;
                    $isLeader = $leadingKingdomKey === $kUpper && $maxKingdomLevels > 0;
                @endphp
                <article class="apx-lb-kingdom-card apx-lb-kingdom-card--{{ $km['slug'] }}{{ $isLeader ? ' is-leading' : '' }}">
                    @if(!empty($km['img']))
                        <img src="{{ theme_asset('img/' . $km['img']) }}" alt="" class="apx-lb-kingdom-bg" width="576" height="416" loading="lazy">
                    @endif
                    <div class="apx-lb-kingdom-top">
                        <div>
                            <h2 class="mb-1" data-i18n="kingdom_{{ strtolower($kKey) }}_name">{{ $kData['name'] }}</h2>
                            <p class="apx-lb-kingdom-tagline">{{ $kData['tagline'] }}</p>
                        </div>
                        <div class="apx-lb-kingdom-badges">
                            <span class="apx-tag {{ $km['tag'] }}">
                                <i class="bi {{ $km['icon'] }}" aria-hidden="true"></i> {{ $km['name'] }}
                            </span>
                            @if($isLeader)
                                <span class="apx-lb-leader-badge">
                                    <img src="{{ theme_asset('img/pixel/crown.svg') }}" alt="" width="14" height="14" class="apx-pixel-art">
                                    <span data-i18n="lb_leading_badge">Memimpin</span>
                                </span>
                            @endif
                        </div>
                    </div>

                    <div class="apx-lb-kingdom-stats">
                        <div>
                            <span class="apx-lb-stat-label" data-i18n="leaderboard_population">Populasi</span>
                            <div class="apx-lb-stat-row">
                                <strong class="apx-lb-stat-val apx-mono">{{ number_format($kData['count']) }}</strong>
                                <small class="apx-lb-stat-unit" data-i18n="leaderboard_citizens">Warga</small>
                            </div>
                        </div>
                        <div>
                            <span class="apx-lb-stat-label" data-i18n="leaderboard_power_level">Total Level</span>
                            <div class="apx-lb-stat-row">
                                <strong class="apx-lb-stat-val apx-lb-stat-val--gold apx-mono">{{ number_format($kLevels) }}</strong>
                                <small class="apx-lb-stat-unit" data-i18n="leaderboard_lv">Lv</small>
                            </div>
                        </div>
                    </div>

                    <div class="apx-lb-share">
                        <div class="apx-lb-share-head">
                            <span data-i18n="lb_dominance_share">Porsi Dominasi Level</span>
                            <strong class="apx-mono">{{ $sharePct }}%</strong>
                        </div>
                        <progress class="apx-progress apx-progress--{{ $km['slug'] }}"
                                  value="{{ $sharePct }}"
                                  max="100"
                                  aria-label="Porsi dominasi level {{ $kData['name'] }}: {{ $sharePct }}%"></progress>
                    </div>
                </article>
            @endforeach
        </div>
    </section>

    <!-- Instant Filter Toolbar (Search Player + Filter Kingdom Across Both Tables) -->
    <div class="apx-panel apx-lb-toolbar" data-apx-lb-filter>
        <div class="apx-lb-search-wrap">
            <i class="bi bi-search" aria-hidden="true"></i>
            <label for="lbQuickSearch" class="visually-hidden" data-i18n="lb_search_label">Cari nama pemain di Top 10</label>
            <input id="lbQuickSearch"
                   type="search"
                   class="apx-input apx-lb-search-input"
                   placeholder="Cari nama pemain di Top 10..."
                   data-i18n-placeholder="lb_search_ph"
                   autocomplete="off"
                   spellcheck="false"
                   enterkeyhint="search"
                   data-apx-lb-search>
        </div>

        <div class="apx-lb-chips" role="group" aria-label="Filter menurut kerajaan">
            <button type="button" class="apx-lb-chip is-active" data-apx-lb-kingdom="ALL" aria-pressed="true" data-i18n="lb_filter_all">Semua</button>
            <button type="button" class="apx-lb-chip" data-apx-lb-kingdom="ZENITHAR" aria-pressed="false">
                <i class="bi bi-sun" aria-hidden="true"></i> Zenithar
            </button>
            <button type="button" class="apx-lb-chip" data-apx-lb-kingdom="SOLTERRA" aria-pressed="false">
                <i class="bi bi-fire" aria-hidden="true"></i> Solterra
            </button>
            <button type="button" class="apx-lb-chip" data-apx-lb-kingdom="SYLVAMOOR" aria-pressed="false">
                <i class="bi bi-tree" aria-hidden="true"></i> Sylvamoor
            </button>
        </div>

        <output id="lbFilterStatus" class="apx-lb-filter-status" role="status"></output>
    </div>

    <!-- Strictly 2 Public Leaderboard Tables: Level & EXP + Rupiah Economy -->
    <div class="row g-4" data-apx-lb-tables>
        <div class="col-lg-6">
            <section class="apx-panel h-100 overflow-hidden" aria-labelledby="lb-level-heading">
                <div class="apx-panel-head">
                    <div class="apx-panel-head-title">
                        <img src="{{ theme_asset('img/pixel/trophy.svg') }}" alt="" width="20" height="20" class="apx-pixel-art">
                        <h2 id="lb-level-heading" data-i18n="leaderboard_top_level_title">Top 10 Level &amp; Pengalaman (EXP)</h2>
                    </div>
                    <span class="apx-tag apx-tag--gold" data-i18n="leaderboard_badge_progression">Progresi</span>
                </div>
                <div class="apx-table-wrap" tabindex="0" role="region" aria-labelledby="lb-level-heading">
                    <table class="apx-table apx-table--lb">
                        <caption class="visually-hidden">Daftar 10 pemain dengan Level dan EXP tertinggi</caption>
                        <thead>
                            <tr>
                                <th scope="col" class="apx-th-rank">#</th>
                                <th scope="col" data-i18n="leaderboard_th_player">Pemain</th>
                                <th scope="col" class="apx-col-hide-sm" data-i18n="leaderboard_th_rank">Kasta</th>
                                <th scope="col" class="apx-col-num" data-i18n="leaderboard_th_level_xp">Level &amp; XP</th>
                            </tr>
                        </thead>
                        <tbody>
                            @forelse($topLevels as $idx => $p)
                                @php
                                    $rKey = strtolower($p->rank ?? 'wanderer');
                                    $rInfo = $rankLabels[$rKey] ?? $rankLabels['wanderer'];
                                    $posClass = $idx < 3 ? 'apx-rank-num--' . ($idx + 1) : '';
                                    $rowClass = $idx < 3 ? 'apx-lb-row--' . ($idx + 1) : '';
                                    $pKingdom = strtoupper($p->kingdom ?? 'NONE');
                                @endphp
                                <tr class="{{ $rowClass }}"
                                    data-apx-lb-row
                                    data-player="{{ strtolower($p->minecraft_username) }}"
                                    data-kingdom="{{ $pKingdom }}">
                                    <td><span class="apx-rank-num {{ $posClass }}">{{ $idx + 1 }}</span></td>
                                    <td>
                                        <a href="{{ url('/player/' . ($p->minecraft_uuid ?: $p->id)) }}" class="apx-player-cell">
                                            <img src="https://mc-heads.net/avatar/{{ $p->minecraft_uuid ?: $p->minecraft_username }}/32"
                                                 data-apx-avatar
                                                 data-fallback="{{ $fallbackAvatar }}"
                                                 alt="" class="apx-mc-head" width="32" height="32" loading="lazy">
                                            <span class="apx-player-meta">
                                                <span class="apx-player-name">{{ $p->minecraft_username }}</span>
                                                @if($p->active_title)
                                                    <span class="apx-player-sub">{{ strip_tags($p->active_title) }}</span>
                                                @endif
                                                <span class="apx-lb-mobile-pill">
                                                    <span class="apx-rank-chip apx-rank-chip--{{ $rKey }} apx-rank-chip--compact">
                                                        <img src="{{ theme_asset('img/pixel/' . $rInfo['sprite']) }}" alt="" width="13" height="13" class="apx-pixel-art">
                                                        <span>{{ $rInfo['name'] }}</span>
                                                    </span>
                                                </span>
                                            </span>
                                        </a>
                                    </td>
                                    <td class="apx-col-hide-sm">
                                        <span class="apx-rank-chip apx-rank-chip--{{ $rKey }} apx-rank-chip--compact">
                                            <img src="{{ theme_asset('img/pixel/' . $rInfo['sprite']) }}" alt="" width="15" height="15" class="apx-pixel-art">
                                            <span>{{ $rInfo['name'] }}</span>
                                        </span>
                                    </td>
                                    <td class="apx-col-num">
                                        <strong class="text-gold apx-mono apx-nowrap">Lv. {{ $p->level }}</strong>
                                        <span class="d-block small text-muted apx-mono apx-nowrap">{{ number_format($p->xp) }} XP</span>
                                    </td>
                                </tr>
                            @empty
                                <tr>
                                    <td colspan="4" class="text-center py-4 text-muted" data-i18n="leaderboard_empty_players">
                                        Belum ada data pemain terverifikasi. Masuk ke server dan ketik <code>/link</code> untuk sinkronisasi progres.
                                    </td>
                                </tr>
                            @endforelse
                            <tr class="apx-lb-no-match" hidden>
                                <td colspan="4" class="text-center py-4 text-muted" data-i18n="lb_no_filter_match">Tidak ada pemain Top 10 yang cocok dengan filter ini.</td>
                            </tr>
                        </tbody>
                    </table>
                </div>
            </section>
        </div>

        <div class="col-lg-6">
            <section class="apx-panel h-100 overflow-hidden" aria-labelledby="lb-eco-heading">
                <div class="apx-panel-head">
                    <div class="apx-panel-head-title">
                        <img src="{{ theme_asset('img/pixel/chest.svg') }}" alt="" width="20" height="20" class="apx-pixel-art">
                        <h2 id="lb-eco-heading" data-i18n="leaderboard_top_balance_title">Top 10 Perbendaharaan Saldo Rupiah</h2>
                    </div>
                    <span class="apx-tag apx-tag--online" data-i18n="leaderboard_badge_economy">Ekonomi</span>
                </div>
                <div class="apx-table-wrap" tabindex="0" role="region" aria-labelledby="lb-eco-heading">
                    <table class="apx-table apx-table--lb">
                        <caption class="visually-hidden">Daftar 10 pemain dengan saldo Rupiah tertinggi</caption>
                        <thead>
                            <tr>
                                <th scope="col" class="apx-th-rank">#</th>
                                <th scope="col" data-i18n="leaderboard_th_player">Pemain</th>
                                <th scope="col" class="apx-col-hide-sm" data-i18n="leaderboard_th_kingdom">Kerajaan</th>
                                <th scope="col" class="apx-col-num" data-i18n="leaderboard_th_wealth">Kekayaan</th>
                            </tr>
                        </thead>
                        <tbody>
                            @forelse($topBalances as $idx => $p)
                                @php
                                    $kKey = strtoupper($p->kingdom ?? 'NONE');
                                    $kInfo = $kingdomMeta[$kKey] ?? $kingdomMeta['NONE'];
                                    $posClass = $idx < 3 ? 'apx-rank-num--' . ($idx + 1) : '';
                                    $rowClass = $idx < 3 ? 'apx-lb-row--' . ($idx + 1) : '';
                                @endphp
                                <tr class="{{ $rowClass }}"
                                    data-apx-lb-row
                                    data-player="{{ strtolower($p->minecraft_username) }}"
                                    data-kingdom="{{ $kKey }}">
                                    <td><span class="apx-rank-num {{ $posClass }}">{{ $idx + 1 }}</span></td>
                                    <td>
                                        <a href="{{ url('/player/' . ($p->minecraft_uuid ?: $p->id)) }}" class="apx-player-cell">
                                            <img src="https://mc-heads.net/avatar/{{ $p->minecraft_uuid ?: $p->minecraft_username }}/32"
                                                 data-apx-avatar
                                                 data-fallback="{{ $fallbackAvatar }}"
                                                 alt="" class="apx-mc-head" width="32" height="32" loading="lazy">
                                            <span class="apx-player-meta">
                                                <span class="apx-player-name">{{ $p->minecraft_username }}</span>
                                                <span class="apx-lb-mobile-pill">
                                                    <span class="apx-tag {{ $kInfo['tag'] }}">
                                                        <i class="bi {{ $kInfo['icon'] }}" aria-hidden="true"></i>
                                                        <span data-i18n="kingdom_{{ strtolower($kKey) }}_name">{{ $kInfo['name'] }}</span>
                                                    </span>
                                                </span>
                                            </span>
                                        </a>
                                    </td>
                                    <td class="apx-col-hide-sm">
                                        <span class="apx-tag {{ $kInfo['tag'] }}">
                                            <i class="bi {{ $kInfo['icon'] }}" aria-hidden="true"></i>
                                            <span data-i18n="kingdom_{{ strtolower($kKey) }}_name">{{ $kInfo['name'] }}</span>
                                        </span>
                                    </td>
                                    <td class="apx-col-num">
                                        <strong class="apx-lb-rupiah apx-mono apx-nowrap">Rp {{ number_format($p->balance_rupiah, 0, ',', '.') }}</strong>
                                        <span class="d-block small text-muted apx-mono apx-nowrap">{{ number_format($p->balance_diamond, 0, ',', '.') }} Diamond</span>
                                    </td>
                                </tr>
                            @empty
                                <tr>
                                    <td colspan="4" class="text-center py-4 text-muted" data-i18n="leaderboard_empty_economy">
                                        Belum ada data saldo pemain yang tercatat dari server game.
                                    </td>
                                </tr>
                            @endforelse
                            <tr class="apx-lb-no-match" hidden>
                                <td colspan="4" class="text-center py-4 text-muted" data-i18n="lb_no_filter_match">Tidak ada pemain Top 10 yang cocok dengan filter ini.</td>
                            </tr>
                        </tbody>
                    </table>
                </div>
            </section>
        </div>
    </div>
@endsection
