@extends('layouts.app')

@section('title', 'Papan Peringkat Realm | Apexsions')
@section('description', 'Papan peringkat publik Apexsions: Top 10 Level & EXP, Top 10 Saldo Rupiah, dan dominasi tiga kerajaan.')

@php
    $rankLabels = [
        'ancestor' => ['name' => 'Ancestor', 'tone' => 'apx-tag--danger'],
        'architect' => ['name' => 'Architect', 'tone' => 'apx-tag--gold'],
        'overseer' => ['name' => 'Overseer', 'tone' => 'apx-tag--gold'],
        'duke' => ['name' => 'Duke', 'tone' => 'apx-tag--gold'],
        'warden' => ['name' => 'Warden', 'tone' => 'apx-tag--warn'],
        'herald' => ['name' => 'Herald', 'tone' => 'apx-tag--warn'],
        'sions' => ['name' => 'Sions', 'tone' => 'apx-tag--gold'],
        'emperor' => ['name' => 'Emperor', 'tone' => 'apx-tag--gold'],
        'sovereign' => ['name' => 'Sovereign', 'tone' => 'apx-tag--gold'],
        'archon' => ['name' => 'Archon', 'tone' => 'apx-tag--zenithar'],
        'ascendant' => ['name' => 'Ascendant', 'tone' => 'apx-tag--sylvamoor'],
        'wanderer' => ['name' => 'Wanderer', 'tone' => ''],
    ];

    $kingdomMeta = [
        'ZENITHAR' => ['tag' => 'apx-tag--zenithar', 'icon' => 'bi-sun', 'name' => 'Zenithar', 'img' => 'home-zenithar.webp'],
        'SOLTERRA' => ['tag' => 'apx-tag--solterra', 'icon' => 'bi-fire', 'name' => 'Solterra', 'img' => 'home-solterra.webp'],
        'SYLVAMOOR' => ['tag' => 'apx-tag--sylvamoor', 'icon' => 'bi-tree', 'name' => 'Sylvamoor', 'img' => 'home-sylvamoor.webp'],
        'NONE' => ['tag' => '', 'icon' => 'bi-compass', 'name' => 'Tanpa Kerajaan', 'img' => null],
    ];
@endphp

@section('content')
    <header class="apx-page-head">
        <div>
            <h1 data-i18n="leaderboard_title">Papan Peringkat Peradaban</h1>
            <p data-i18n="leaderboard_desc">Peringkat warga tertinggi berdasarkan Level &amp; EXP serta Saldo Rupiah. Akun staf dan Aetherion disaring otomatis.</p>
        </div>
        @if(Route::has('apexsions-bridge.feed'))
            <a href="{{ route('apexsions-bridge.feed') }}" class="apx-btn apx-btn-outline">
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
                @endphp
                <article class="apx-lb-kingdom-card">
                    @if(!empty($km['img']))
                        <img src="{{ theme_asset('img/' . $km['img']) }}" alt="" class="apx-lb-kingdom-bg" width="576" height="416" loading="lazy">
                    @endif
                    <div class="apx-lb-kingdom-top">
                        <div>
                            <h2 class="mb-1" data-i18n="kingdom_{{ strtolower($kKey) }}_name">{{ $kData['name'] }}</h2>
                            <p class="small mb-0" style="color: #D2CBBF;">{{ $kData['tagline'] }}</p>
                        </div>
                        <span class="apx-tag {{ $km['tag'] }}">
                            <i class="bi {{ $km['icon'] }}" aria-hidden="true"></i> {{ $km['name'] }}
                        </span>
                    </div>

                    <div class="apx-lb-kingdom-stats">
                        <div>
                            <span class="small d-block" style="color: #A5AFC0;" data-i18n="leaderboard_population">Populasi</span>
                            <strong class="h5 fw-bold apx-mono text-white mb-0">{{ number_format($kData['count']) }}</strong>
                            <small style="color: #A5AFC0;" data-i18n="leaderboard_citizens">Warga</small>
                        </div>
                        <div>
                            <span class="small d-block" style="color: #A5AFC0;" data-i18n="leaderboard_power_level">Total Level</span>
                            <strong class="h5 fw-bold apx-mono" style="color: #E5C285;" >{{ number_format($kData['total_levels']) }}</strong>
                            <small style="color: #A5AFC0;" data-i18n="leaderboard_lv">Lv</small>
                        </div>
                    </div>
                </article>
            @endforeach
        </div>
    </section>

    <!-- Strictly 2 Public Leaderboard Tables: Level & EXP + Rupiah Economy -->
    <div class="row g-4">
        <div class="col-lg-6">
            <section class="apx-panel h-100 overflow-hidden" aria-labelledby="lb-level-heading">
                <div class="apx-panel-head">
                    <h2 id="lb-level-heading" data-i18n="leaderboard_top_level_title">Top 10 Level &amp; Pengalaman (EXP)</h2>
                    <span class="apx-tag apx-tag--gold" data-i18n="leaderboard_badge_progression">Progresi</span>
                </div>
                <div class="apx-table-wrap" tabindex="0" role="region" aria-labelledby="lb-level-heading">
                    <table class="apx-table">
                        <caption class="visually-hidden">Daftar 10 pemain dengan Level dan EXP tertinggi</caption>
                        <thead>
                            <tr>
                                <th scope="col" style="width: 56px;">#</th>
                                <th scope="col" data-i18n="leaderboard_th_player">Pemain</th>
                                <th scope="col" data-i18n="leaderboard_th_rank">Kasta</th>
                                <th scope="col" class="apx-col-num" data-i18n="leaderboard_th_level_xp">Level &amp; XP</th>
                            </tr>
                        </thead>
                        <tbody>
                            @forelse($topLevels as $idx => $p)
                                @php
                                    $rKey = strtolower($p->rank ?? 'wanderer');
                                    $rInfo = $rankLabels[$rKey] ?? $rankLabels['wanderer'];
                                    $posClass = $idx < 3 ? 'apx-rank-num--' . ($idx + 1) : '';
                                @endphp
                                <tr>
                                    <td><span class="apx-rank-num {{ $posClass }}">{{ $idx + 1 }}</span></td>
                                    <td>
                                        <a href="{{ url('/player/' . ($p->minecraft_uuid ?: $p->id)) }}" class="apx-player-cell">
                                            <img src="https://mc-heads.net/avatar/{{ $p->minecraft_uuid ?: $p->minecraft_username }}/32"
                                                 alt="" class="apx-mc-head" width="32" height="32" loading="lazy">
                                            <span>
                                                <span class="d-block">{{ $p->minecraft_username }}</span>
                                                @if($p->active_title)
                                                    <span class="d-block small text-muted fw-normal">{{ strip_tags($p->active_title) }}</span>
                                                @endif
                                            </span>
                                        </a>
                                    </td>
                                    <td><span class="apx-tag {{ $rInfo['tone'] }}">{{ $rInfo['name'] }}</span></td>
                                    <td class="apx-col-num">
                                        <strong class="text-gold apx-mono">Lv. {{ $p->level }}</strong>
                                        <span class="d-block small text-muted apx-mono">{{ number_format($p->xp) }} XP</span>
                                    </td>
                                </tr>
                            @empty
                                <tr>
                                    <td colspan="4" class="text-center py-4 text-muted" data-i18n="leaderboard_empty_players">
                                        Belum ada data pemain terverifikasi. Masuk ke server dan ketik <code>/link</code> untuk sinkronisasi progres.
                                    </td>
                                </tr>
                            @endforelse
                        </tbody>
                    </table>
                </div>
            </section>
        </div>

        <div class="col-lg-6">
            <section class="apx-panel h-100 overflow-hidden" aria-labelledby="lb-eco-heading">
                <div class="apx-panel-head">
                    <h2 id="lb-eco-heading" data-i18n="leaderboard_top_balance_title">Top 10 Perbendaharaan Saldo Rupiah</h2>
                    <span class="apx-tag apx-tag--online" data-i18n="leaderboard_badge_economy">Ekonomi</span>
                </div>
                <div class="apx-table-wrap" tabindex="0" role="region" aria-labelledby="lb-eco-heading">
                    <table class="apx-table">
                        <caption class="visually-hidden">Daftar 10 pemain dengan saldo Rupiah tertinggi</caption>
                        <thead>
                            <tr>
                                <th scope="col" style="width: 56px;">#</th>
                                <th scope="col" data-i18n="leaderboard_th_player">Pemain</th>
                                <th scope="col" data-i18n="leaderboard_th_kingdom">Kerajaan</th>
                                <th scope="col" class="apx-col-num" data-i18n="leaderboard_th_wealth">Kekayaan</th>
                            </tr>
                        </thead>
                        <tbody>
                            @forelse($topBalances as $idx => $p)
                                @php
                                    $kKey = strtoupper($p->kingdom ?? 'NONE');
                                    $kInfo = $kingdomMeta[$kKey] ?? $kingdomMeta['NONE'];
                                    $posClass = $idx < 3 ? 'apx-rank-num--' . ($idx + 1) : '';
                                @endphp
                                <tr>
                                    <td><span class="apx-rank-num {{ $posClass }}">{{ $idx + 1 }}</span></td>
                                    <td>
                                        <a href="{{ url('/player/' . ($p->minecraft_uuid ?: $p->id)) }}" class="apx-player-cell">
                                            <img src="https://mc-heads.net/avatar/{{ $p->minecraft_uuid ?: $p->minecraft_username }}/32"
                                                 alt="" class="apx-mc-head" width="32" height="32" loading="lazy">
                                            <span>{{ $p->minecraft_username }}</span>
                                        </a>
                                    </td>
                                    <td>
                                        <span class="apx-tag {{ $kInfo['tag'] }}">
                                            <i class="bi {{ $kInfo['icon'] }}" aria-hidden="true"></i>
                                            <span data-i18n="kingdom_{{ strtolower($kKey) }}_name">{{ $kInfo['name'] }}</span>
                                        </span>
                                    </td>
                                    <td class="apx-col-num">
                                        <strong class="apx-mono" style="color: var(--apx-online);">Rp {{ number_format($p->balance_rupiah, 0, ',', '.') }}</strong>
                                        <span class="d-block small text-muted apx-mono">{{ number_format($p->balance_diamond, 0, ',', '.') }} Diamond</span>
                                    </td>
                                </tr>
                            @empty
                                <tr>
                                    <td colspan="4" class="text-center py-4 text-muted" data-i18n="leaderboard_empty_economy">
                                        Belum ada data saldo pemain yang tercatat dari server game.
                                    </td>
                                </tr>
                            @endforelse
                        </tbody>
                    </table>
                </div>
            </section>
        </div>
    </div>
@endsection
