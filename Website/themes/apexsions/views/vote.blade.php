@extends('layouts.app')

@section('title', 'Vote Server & Auto-Reward | Apexsions')
@section('description', 'Dukung server Minecraft Apexsions di situs voting resmi dan dapatkan 3x Vote Keys serta Rp 1.000 otomatis ke akun kamu.')

@section('content')
@php
    $activeUsername = $activeUsername ?? (auth()->check() ? (auth()->user()->name ?? '') : '');
    $linkedAccount = $linkedAccount ?? (auth()->check() ? \Azuriom\Plugin\ApexsionsBridge\Models\MinecraftAccount::where('user_id', auth()->id())->first() : null);
    $cooldowns = $cooldowns ?? [];
    $personalHistory = $personalHistory ?? collect();
    $recentVotes = $recentVotes ?? collect();
    $voterStats = $voterStats ?? ['total' => 0, 'this_month' => 0, 'this_week' => 0, 'today' => 0, 'streak' => 0, 'last_voted_at' => null];
    $serverTotalVotes = $serverTotalVotes ?? 0;
    $serverVotesToday = $serverVotesToday ?? 0;
    $serverVotesMonth = $serverVotesMonth ?? 0;

    $siteMeta = [
        'minecraft-mp' => [
            'sub_key' => 'vote_site_mp_sub',
            'sub' => 'Daftar Server Minecraft Global',
            'sprite' => 'trophy.svg',
            'reset_key' => 'vote_cd_24h',
            'reset' => 'Reset 24 Jam',
            'desc_key' => 'vote_site_mp_desc',
            'desc' => 'Berikan suara untuk Apexsions setiap 24 jam. Hadiah langsung dikirim ke in-game begitu suara masuk.',
        ],
        'topg' => [
            'sub_key' => 'vote_site_topg_sub',
            'sub' => 'Peringkat Komunitas Global',
            'sprite' => 'star.svg',
            'reset_key' => 'vote_cd_12h',
            'reset' => 'Reset 12 Jam',
            'desc_key' => 'vote_site_topg_desc',
            'desc' => 'Siklus reset lebih cepat setiap 12 jam sehingga kamu bisa mengumpulkan kunci peti dua kali sehari.',
        ],
        'planetminecraft' => [
            'sub_key' => 'vote_site_pmc_sub',
            'sub' => 'Komunitas Builder & Survival',
            'sprite' => 'compass.svg',
            'reset_key' => 'vote_cd_24h',
            'reset' => 'Reset 24 Jam',
            'desc_key' => 'vote_site_pmc_desc',
            'desc' => 'Bantu menaikkan peringkat Apexsions di direktori komunitas Minecraft global.',
        ],
    ];

    $totalSites = count($sites);
    $completedToday = 0;
    foreach ($sites as $s) {
        $cd = $cooldowns[$s->slug] ?? ['ready' => true];
        if (!($cd['ready'] ?? true)) {
            $completedToday++;
        }
    }
    $fallbackAvatar = theme_asset('img/pixel/shield.svg');
@endphp

<div class="apx-vote-portal"
     data-apx-vote-portal
     data-vote-url="{{ url('/vote') }}"
     data-check-url="{{ url('/vote/check-status') }}"
     data-csrf="{{ csrf_token() }}"
     data-fallback-avatar="{{ $fallbackAvatar }}">

    <nav aria-label="Breadcrumb">
        <ol class="apx-breadcrumb">
            <li><a href="{{ route('home') }}" data-i18n="nav_home">Beranda</a></li>
            <li aria-hidden="true">/</li>
            <li class="text-main fw-semibold" aria-current="page" data-i18n="vote_breadcrumb">Vote Server</li>
        </ol>
    </nav>

    <header class="apx-page-head">
        <div>
            <h1 data-i18n="vote_title">Suarakan Kedaulatan Apexsions</h1>
            <p data-i18n="vote_desc_short">
                Setiap suara sah di situs voting resmi otomatis menghadiahkan 3x Vote Crate Keys dan Rp 1.000 langsung ke inventaris kamu, baik saat online maupun offline.
            </p>
        </div>
        <span class="apx-tag apx-tag--online">
            <i class="bi bi-check-circle-fill" aria-hidden="true"></i>
            <span data-i18n="vote_auto_active">Auto-Reward Aktif</span>
        </span>
    </header>

    <!-- Voter Identity, Daily Progress & Real Stats Panel -->
    <section class="apx-panel mb-4 overflow-hidden" aria-label="Profil Penerima Hadiah Vote">
        <div class="apx-voter-bar">
            <img id="voterAvatar"
                 src="https://mc-heads.net/avatar/{{ $activeUsername ?: 'Steve' }}/56"
                 data-apx-avatar
                 data-fallback="{{ $fallbackAvatar }}"
                 class="apx-mc-head apx-voter-avatar"
                 width="56"
                 height="56"
                 alt="Avatar pemain">

            <div class="apx-voter-identity">
                <div class="apx-voter-label-row">
                    <label for="voterUsername" class="apx-label" data-i18n="vote_recipient">Username Minecraft Penerima Hadiah</label>
                    @if($linkedAccount)
                        <span class="apx-tag apx-tag--online" data-i18n="vote_linked_badge">Akun Tertaut Resmi</span>
                    @endif
                </div>

                <form class="apx-voter-form" data-apx-vote-form>
                    <input type="text"
                           id="voterUsername"
                           name="username"
                           class="apx-input apx-voter-input"
                           placeholder="Masukkan username Minecraft kamu..."
                           data-i18n-placeholder="vote_username_ph"
                           value="{{ $activeUsername ?: '' }}"
                           maxlength="32"
                           autocomplete="username"
                           spellcheck="false"
                           autocapitalize="none"
                           autocorrect="off"
                           enterkeyhint="done">
                    <div class="apx-voter-actions">
                        <button type="submit" class="apx-btn apx-btn-primary apx-btn-tactile">
                            <i class="bi bi-arrow-clockwise" aria-hidden="true"></i>
                            <span data-i18n="vote_btn_update">Perbarui</span>
                        </button>
                        <button type="button" class="apx-btn apx-btn-secondary" data-apx-vote-copy title="Salin username untuk ditempel di situs vote">
                            <i class="bi bi-copy" aria-hidden="true"></i>
                            <span data-i18n="vote_btn_copy_user">Salin</span>
                        </button>
                    </div>
                </form>

                <small class="apx-field-hint" data-i18n="vote_username_hint">Klik Salin lalu tempel persis sama saat voting di situs luar agar hadiah otomatis masuk.</small>
            </div>

            <div class="apx-vote-reward-card">
                <div class="apx-vote-reward-title" data-i18n="vote_reward_per_vote">Hadiah per Suara</div>
                <div class="apx-vote-reward-line">
                    <img src="{{ theme_asset('img/pixel/key.svg') }}" alt="" width="18" height="18" class="apx-pixel-art">
                    <span>3x Vote Crate Keys</span>
                </div>
                <div class="apx-vote-reward-line">
                    <img src="{{ theme_asset('img/pixel/chest.svg') }}" alt="" width="18" height="18" class="apx-pixel-art">
                    <span data-i18n="vote_reward_rupiah">Rp 1.000 Saldo Realm</span>
                </div>
            </div>
        </div>

        @if($totalSites > 0)
            <div class="apx-vote-progress-strip">
                <div class="apx-vote-progress-head">
                    <span data-i18n="vote_daily_progress">Progres Vote Harian</span>
                    <strong class="apx-mono">{{ $completedToday }} / {{ $totalSites }} <span data-i18n="vote_portals_done">Portal Selesai</span></strong>
                </div>
                <progress class="apx-progress apx-progress--online"
                          value="{{ $completedToday }}"
                          max="{{ $totalSites }}"
                          aria-label="Progres vote harian: {{ $completedToday }} dari {{ $totalSites }} portal"></progress>
            </div>
        @endif

        <div class="apx-voter-stats">
            <div class="apx-stat-cell">
                <small data-i18n="vote_stat_total">Total Suara Kamu</small>
                <strong class="text-gold">{{ number_format($voterStats['total']) }}</strong>
            </div>
            <div class="apx-stat-cell">
                <small data-i18n="vote_stat_month">Bulan Ini</small>
                <strong>{{ number_format($voterStats['this_month']) }}</strong>
            </div>
            <div class="apx-stat-cell">
                <small data-i18n="vote_stat_week">Minggu Ini</small>
                <strong>{{ number_format($voterStats['this_week']) }}</strong>
            </div>
            <div class="apx-stat-cell">
                <small data-i18n="vote_stat_today">Hari Ini</small>
                <strong class="apx-stat-online">{{ number_format($voterStats['today']) }}</strong>
            </div>
            <div class="apx-stat-cell">
                <small data-i18n="vote_stat_streak">Streak Harian</small>
                <strong>{{ $voterStats['streak'] }} <span data-i18n="vote_unit_days">Hari</span></strong>
            </div>
        </div>
    </section>

    <!-- Voting Platforms -->
    <section aria-label="Daftar Platform Voting">
        <div class="apx-vote-grid">
            @forelse($sites as $index => $site)
                @php
                    $meta = $siteMeta[$site->slug] ?? [
                        'sub_key' => 'vote_site_default_sub',
                        'sub' => 'Platform Voting Resmi',
                        'sprite' => 'key.svg',
                        'reset_key' => 'vote_cd_24h',
                        'reset' => 'Reset 24 Jam',
                        'desc_key' => 'vote_site_default_desc',
                        'desc' => 'Berikan suara untuk server Apexsions dan terima hadiah otomatis ke akun Minecraft kamu.',
                    ];
                    $cdData = $cooldowns[$site->slug] ?? ['ready' => true, 'human_time' => null];
                    $isReady = $cdData['ready'];
                    $num = str_pad($index + 1, 2, '0', STR_PAD_LEFT);
                @endphp
                <article class="apx-vote-portal-card {{ $isReady ? 'is-ready' : 'is-cooldown' }}" id="card-{{ $site->slug }}">
                    <div class="apx-vote-card-top">
                        <span class="apx-vote-card-index apx-mono">{{ $num }}</span>
                        <div class="apx-vote-card-badges">
                            <span class="apx-vote-reset-pill" data-i18n="{{ $meta['reset_key'] }}">{{ $meta['reset'] }}</span>
                            @if($isReady)
                                <span class="apx-tag apx-tag--online" data-i18n="vote_status_ready">Siap Vote</span>
                            @else
                                <span class="apx-tag apx-tag--warn"><span data-i18n="vote_status_cooldown">Cooldown</span>: {{ $cdData['human_time'] }}</span>
                            @endif
                        </div>
                    </div>

                    <div class="apx-vote-card-head">
                        <span class="apx-vote-portal-icon">
                            <img src="{{ theme_asset('img/pixel/' . $meta['sprite']) }}" alt="" width="28" height="28" class="apx-pixel-art">
                        </span>
                        <div>
                            <h2 class="h5 fw-bold mb-0">{{ $site->name }}</h2>
                            <span class="small text-muted" data-i18n="{{ $meta['sub_key'] }}">{{ $meta['sub'] }}</span>
                        </div>
                    </div>

                    <p class="text-muted small mb-3 flex-grow-1" data-i18n="{{ $meta['desc_key'] }}">{{ $meta['desc'] }}</p>

                    <div class="apx-vote-loot-bar">
                        <img src="{{ theme_asset('img/pixel/key.svg') }}" alt="" width="16" height="16" class="apx-pixel-art">
                        <span><strong class="text-main">3x Vote Keys</strong> + <strong class="apx-lb-rupiah">Rp 1.000</strong> <span data-i18n="vote_auto_suffix">otomatis</span></span>
                    </div>

                    <a href="{{ $site->vote_url }}"
                       target="_blank"
                       rel="noopener noreferrer"
                       class="apx-btn {{ $isReady ? 'apx-btn-primary apx-btn-tactile' : 'apx-btn-secondary' }} w-100"
                       data-apx-vote-open="{{ $site->slug }}">
                        <span>
                            @if($isReady)
                                <span data-i18n="vote_cta_prefix">Beri Suara di</span> {{ $site->name }}
                            @else
                                <span data-i18n="vote_cta_open">Buka</span> {{ $site->name }} (<span data-i18n="vote_status_cooldown">Cooldown</span>)
                            @endif
                        </span>
                        <i class="bi bi-box-arrow-up-right" aria-hidden="true"></i>
                    </a>
                </article>
            @empty
                <div class="apx-panel p-4 text-center" style="grid-column: 1 / -1;">
                    <p class="fw-bold text-main mb-1" data-i18n="vote_empty_sites_title">Belum ada situs voting aktif saat ini.</p>
                    <p class="text-muted small mb-0" data-i18n="vote_empty_sites_desc">Daftar platform sedang disinkronkan oleh pengelola server. Silakan cek kembali beberapa saat lagi.</p>
                </div>
            @endforelse
        </div>
    </section>

    <!-- Personal History & Community Recent Votes -->
    <div class="row g-4 mb-4">
        <div class="col-lg-6">
            <section class="apx-panel h-100 overflow-hidden" aria-labelledby="vote-personal-heading">
                <div class="apx-panel-head">
                    <h2 id="vote-personal-heading" data-i18n="vote_personal_title">Riwayat Suara Kamu</h2>
                    <span class="apx-tag" id="historyUsernameBadge">{{ $activeUsername ?: 'Belum Diisi' }}</span>
                </div>
                <div class="apx-table-wrap" tabindex="0" role="region" aria-labelledby="vote-personal-heading">
                    <table class="apx-table apx-table--vote">
                        <caption class="visually-hidden">Riwayat vote dan status pengiriman hadiah akun kamu</caption>
                        <thead>
                            <tr>
                                <th scope="col" data-i18n="vote_th_platform">Platform</th>
                                <th scope="col" class="apx-col-hide-sm" data-i18n="vote_th_time">Waktu</th>
                                <th scope="col" data-i18n="vote_th_reward">Imbalan</th>
                                <th scope="col" class="apx-col-num" data-i18n="vote_th_status">Status</th>
                            </tr>
                        </thead>
                        <tbody id="personalHistoryTable">
                            @forelse($personalHistory as $vote)
                                <tr>
                                    <td>
                                        <span class="d-block fw-semibold text-main">{{ $vote->site ? $vote->site->name : $vote->site_slug }}</span>
                                        <span class="apx-lb-mobile-pill apx-mono small text-muted">{{ $vote->voted_at->format('d M H:i') }}</span>
                                    </td>
                                    <td class="apx-mono apx-col-hide-sm apx-nowrap">{{ $vote->voted_at->format('d M H:i') }}</td>
                                    <td class="apx-nowrap">3 Keys + Rp 1k</td>
                                    <td class="apx-col-num">
                                        @if($vote->reward_status === 'REWARDED')
                                            <span class="apx-tag apx-tag--online" data-i18n="vote_st_rewarded">Diterima</span>
                                        @elseif($vote->reward_status === 'FAILED')
                                            <span class="apx-tag apx-tag--danger" data-i18n="vote_st_failed">Gagal</span>
                                        @elseif($vote->reward_status === 'PARTIAL')
                                            <span class="apx-tag apx-tag--warn" data-i18n="vote_st_partial">Sebagian</span>
                                        @else
                                            <span class="apx-tag" data-i18n="vote_st_pending">Memproses</span>
                                        @endif
                                    </td>
                                </tr>
                            @empty
                                <tr>
                                    <td colspan="4" class="text-center py-4 text-muted" data-i18n="vote_empty_personal">
                                        Belum ada riwayat suara untuk username ini. Isi username di atas lalu vote di salah satu platform.
                                    </td>
                                </tr>
                            @endforelse
                        </tbody>
                    </table>
                </div>
            </section>
        </div>

        <div class="col-lg-6">
            <section class="apx-panel h-100 overflow-hidden" aria-labelledby="vote-recent-heading">
                <div class="apx-panel-head">
                    <h2 id="vote-recent-heading" data-i18n="vote_recent_title">Suara Warga Terbaru</h2>
                    <span class="apx-tag apx-tag--gold apx-mono">{{ number_format($serverTotalVotes) }} Total &middot; {{ number_format($serverVotesToday) }} <span data-i18n="vote_stat_today">Hari Ini</span></span>
                </div>
                <div class="apx-table-wrap" tabindex="0" role="region" aria-labelledby="vote-recent-heading">
                    <table class="apx-table apx-table--vote">
                        <caption class="visually-hidden">Daftar suara warga server terbaru</caption>
                        <thead>
                            <tr>
                                <th scope="col" data-i18n="vote_th_citizen">Warga</th>
                                <th scope="col" class="apx-col-hide-sm" data-i18n="vote_th_platform">Platform</th>
                                <th scope="col" class="apx-col-hide-sm" data-i18n="vote_th_time">Waktu</th>
                                <th scope="col" class="apx-col-num" data-i18n="vote_th_reward">Imbalan</th>
                            </tr>
                        </thead>
                        <tbody>
                            @forelse($recentVotes as $v)
                                <tr>
                                    <td>
                                        <span class="apx-player-cell">
                                            <img src="https://mc-heads.net/avatar/{{ $v->player_username }}/24"
                                                 data-apx-avatar
                                                 data-fallback="{{ $fallbackAvatar }}"
                                                 width="24"
                                                 height="24"
                                                 class="apx-mc-head apx-mc-head--sm"
                                                 alt=""
                                                 loading="lazy">
                                            <span class="apx-player-meta">
                                                <span class="apx-player-name">{{ $v->player_username }}</span>
                                                <span class="apx-lb-mobile-pill small text-muted">{{ $v->site ? $v->site->name : $v->site_slug }} &middot; {{ $v->voted_at->copy()->locale('id')->diffForHumans() }}</span>
                                            </span>
                                        </span>
                                    </td>
                                    <td class="apx-col-hide-sm">{{ $v->site ? $v->site->name : $v->site_slug }}</td>
                                    <td class="text-muted apx-col-hide-sm apx-nowrap">{{ $v->voted_at->copy()->locale('id')->diffForHumans() }}</td>
                                    <td class="apx-col-num"><span class="apx-tag apx-tag--online apx-nowrap">3 Keys + Rp 1k</span></td>
                                </tr>
                            @empty
                                <tr>
                                    <td colspan="4" class="text-center py-4 text-muted" data-i18n="vote_empty_recent">Belum ada catatan suara hari ini.</td>
                                </tr>
                            @endforelse
                        </tbody>
                    </table>
                </div>
            </section>
        </div>
    </div>

    <!-- Native <details> Troubleshoot Disclosure with Multi-Site Selector -->
    <details class="apx-details">
        <summary>
            <i class="bi bi-question-circle text-gold" aria-hidden="true"></i>
            <span data-i18n="vote_troubleshoot_summary">Hadiah belum masuk atau tertunda dari situs voting? Cek status suara manual</span>
            <i class="bi bi-chevron-down" aria-hidden="true"></i>
        </summary>
        <div class="apx-details-body">
            <p class="mb-3" data-i18n="vote_troubleshoot_desc">
                Situs voting eksternal kadang butuh 1 sampai 3 menit untuk mengirim konfirmasi ke server. Pilih situs tempat kamu vote lalu klik tombol pemeriksaan langsung:
            </p>
            <div class="apx-vote-check-row">
                <label for="voteCheckSite" class="visually-hidden" data-i18n="vote_select_site_label">Pilih platform voting</label>
                <select id="voteCheckSite" class="apx-input apx-select apx-vote-site-select">
                    @forelse($sites as $s)
                        <option value="{{ $s->slug }}">{{ $s->name }}</option>
                    @empty
                        <option value="minecraft-mp">Minecraft-MP</option>
                    @endforelse
                </select>
                <button type="button" class="apx-btn apx-btn-secondary" id="btnCheckStatus" data-apx-vote-check>
                    <i class="bi bi-search" aria-hidden="true"></i>
                    <span data-i18n="vote_btn_check">Cek Status Suara Sekarang</span>
                </button>
                <output id="statusCheckFeedback" class="apx-vote-feedback" role="status"></output>
            </div>
        </div>
    </details>
</div>
@endsection
