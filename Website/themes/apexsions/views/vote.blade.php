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
            'sub' => 'Daftar Server Minecraft Global',
            'icon' => 'bi-trophy-fill',
            'desc' => 'Berikan suara untuk Apexsions setiap 24 jam. Hadiah langsung dikirim ke in-game begitu suara masuk.',
        ],
        'topg' => [
            'sub' => 'Peringkat Komunitas (Reset 12 Jam)',
            'icon' => 'bi-globe-americas',
            'desc' => 'Siklus reset lebih cepat setiap 12 jam sehingga kamu bisa mengumpulkan kunci peti dua kali sehari.',
        ],
        'planetminecraft' => [
            'sub' => 'Komunitas Builder & Survival',
            'icon' => 'bi-compass-fill',
            'desc' => 'Bantu menaikkan peringkat Apexsions di direktori komunitas Minecraft global.',
        ],
    ];
@endphp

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
            <p data-i18n="vote_desc">
                Setiap suara sah di situs voting resmi otomatis menghadiahkan <strong>3x Vote Crate Keys</strong> dan <strong>Rp 1.000</strong> langsung ke inventaris kamu, baik saat online maupun offline.
            </p>
        </div>
        <span class="apx-tag apx-tag--online">Auto-Reward Aktif</span>
    </header>

    <!-- Voter Identity & Real Stats Panel -->
    <section class="apx-panel mb-4 overflow-hidden" aria-label="Profil Penerima Hadiah Vote">
        <div class="apx-voter-bar">
            <img id="voterAvatar" src="https://mc-heads.net/avatar/{{ $activeUsername ?: 'steve' }}/56"
                 class="apx-mc-head" style="width:56px;height:56px;" width="56" height="56" alt="Avatar pemain">

            <div>
                <div class="d-flex align-items-center gap-2 mb-1 flex-wrap">
                    <label for="voterUsername" class="fw-bold small text-main mb-0" data-i18n="vote_recipient">Username Minecraft Penerima Hadiah</label>
                    @if($linkedAccount)
                        <span class="apx-tag apx-tag--online">Akun Tertaut Resmi</span>
                    @endif
                </div>
                <div class="d-flex flex-wrap gap-2" style="max-inline-size: 30rem;">
                    <input type="text" id="voterUsername" class="apx-input flex-grow-1" style="width:auto;"
                           placeholder="Masukkan username Minecraft kamu..." value="{{ $activeUsername ?: '' }}" maxlength="32">
                    <button type="button" class="apx-btn apx-btn-gold" onclick="updateVoterIdentity()">
                        <i class="bi bi-arrow-clockwise" aria-hidden="true"></i> Perbarui
                    </button>
                </div>
                <small class="text-muted d-block mt-1">Masukkan username persis sama saat voting di situs luar agar hadiah otomatis masuk.</small>
            </div>

            <div class="apx-panel p-3" style="background: var(--apx-surface-2);">
                <div class="small fw-bold text-gold mb-1">Hadiah per Suara</div>
                <div class="small text-main">3x Vote Crate Keys</div>
                <div class="small text-main">Rp 1.000 Saldo Realm</div>
            </div>
        </div>

        <div class="apx-voter-stats">
            <div class="apx-stat-cell">
                <small>Total Suara Kamu</small>
                <strong class="text-gold">{{ number_format($voterStats['total']) }}</strong>
            </div>
            <div class="apx-stat-cell">
                <small>Bulan Ini</small>
                <strong>{{ number_format($voterStats['this_month']) }}</strong>
            </div>
            <div class="apx-stat-cell">
                <small>Minggu Ini</small>
                <strong>{{ number_format($voterStats['this_week']) }}</strong>
            </div>
            <div class="apx-stat-cell">
                <small>Hari Ini</small>
                <strong style="color: var(--apx-online);">{{ number_format($voterStats['today']) }}</strong>
            </div>
            <div class="apx-stat-cell">
                <small>Streak Harian</small>
                <strong>{{ $voterStats['streak'] }} Hari</strong>
            </div>
        </div>
    </section>

    <!-- Voting Platforms -->
    <section aria-label="Daftar Platform Voting">
        <div class="apx-vote-grid">
            @forelse($sites as $index => $site)
                @php
                    $meta = $siteMeta[$site->slug] ?? [
                        'sub' => 'Platform Voting Resmi',
                        'icon' => 'bi-patch-check-fill',
                        'desc' => 'Berikan suara untuk server Apexsions dan terima hadiah otomatis ke akun Minecraft kamu.',
                    ];
                    $cdData = $cooldowns[$site->slug] ?? ['ready' => true, 'human_time' => null];
                    $isReady = $cdData['ready'];
                    $num = str_pad($index + 1, 2, '0', STR_PAD_LEFT);
                @endphp
                <article class="apx-vote-portal-card" id="card-{{ $site->slug }}">
                    <div class="d-flex align-items-center justify-content-between mb-3">
                        <span class="apx-mono fw-bold text-gold">{{ $num }}</span>
                        @if($isReady)
                            <span class="apx-tag apx-tag--online">Siap Vote</span>
                        @else
                            <span class="apx-tag apx-tag--warn">Cooldown: {{ $cdData['human_time'] }}</span>
                        @endif
                    </div>

                    <div class="d-flex align-items-center gap-3 mb-2">
                        <span class="apx-wiki-cat-icon">
                            <i class="bi {{ $meta['icon'] }}" aria-hidden="true"></i>
                        </span>
                        <div>
                            <h2 class="h5 fw-bold mb-0">{{ $site->name }}</h2>
                            <span class="small text-muted">{{ $meta['sub'] }}</span>
                        </div>
                    </div>

                    <p class="text-muted small mb-3 flex-grow-1">{{ $meta['desc'] }}</p>

                    <div class="p-2 px-3 rounded mb-3 small" style="background: var(--apx-surface-2); border: 1px solid var(--apx-border);">
                        <strong class="text-main">3x Vote Keys</strong> + <strong style="color: var(--apx-online);">Rp 1.000</strong> otomatis
                    </div>

                    <a href="{{ $site->vote_url }}" target="_blank" rel="noopener noreferrer"
                       class="apx-btn {{ $isReady ? 'apx-btn-gold' : 'apx-btn-outline' }} w-100" onclick="trackVoteClick('{{ $site->slug }}')">
                        <span>{{ $isReady ? 'Beri Suara di ' . $site->name : 'Buka ' . $site->name . ' (Cooldown)' }}</span>
                        <i class="bi bi-box-arrow-up-right" aria-hidden="true"></i>
                    </a>
                </article>
            @empty
                <div class="apx-panel p-4 text-center" style="grid-column: 1 / -1;">
                    <p class="fw-bold text-main mb-1">Belum ada situs voting aktif saat ini.</p>
                    <p class="text-muted small mb-0">Daftar platform sedang disinkronkan oleh pengelola server. Silakan cek kembali beberapa saat lagi.</p>
                </div>
            @endforelse
        </div>
    </section>

    <!-- Personal History & Community Recent Votes -->
    <div class="row g-4 mb-4">
        <div class="col-lg-6">
            <section class="apx-panel h-100 overflow-hidden" aria-labelledby="vote-personal-heading">
                <div class="apx-panel-head">
                    <h2 id="vote-personal-heading">Riwayat Suara Kamu</h2>
                    <span class="apx-tag" id="historyUsernameBadge">{{ $activeUsername ?: 'Belum Diisi' }}</span>
                </div>
                <div class="apx-table-wrap" tabindex="0" role="region" aria-labelledby="vote-personal-heading">
                    <table class="apx-table">
                        <caption class="visually-hidden">Riwayat vote dan status pengiriman hadiah akun kamu</caption>
                        <thead>
                            <tr>
                                <th scope="col">Platform</th>
                                <th scope="col">Waktu</th>
                                <th scope="col">Imbalan</th>
                                <th scope="col">Status</th>
                            </tr>
                        </thead>
                        <tbody id="personalHistoryTable">
                            @forelse($personalHistory as $vote)
                                <tr>
                                    <td>{{ $vote->site ? $vote->site->name : $vote->site_slug }}</td>
                                    <td class="apx-mono">{{ $vote->voted_at->format('d M H:i') }}</td>
                                    <td>3 Keys + Rp 1k</td>
                                    <td>
                                        @if($vote->reward_status === 'REWARDED')
                                            <span class="apx-tag apx-tag--online">Diterima</span>
                                        @elseif($vote->reward_status === 'FAILED')
                                            <span class="apx-tag apx-tag--danger">Gagal</span>
                                        @elseif($vote->reward_status === 'PARTIAL')
                                            <span class="apx-tag apx-tag--warn">Sebagian</span>
                                        @else
                                            <span class="apx-tag">Memproses</span>
                                        @endif
                                    </td>
                                </tr>
                            @empty
                                <tr>
                                    <td colspan="4" class="text-center py-4 text-muted">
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
                    <h2 id="vote-recent-heading">Suara Warga Terbaru</h2>
                    <span class="apx-tag apx-tag--gold apx-mono">{{ number_format($serverTotalVotes) }} Total &middot; {{ number_format($serverVotesToday) }} Hari Ini</span>
                </div>
                <div class="apx-table-wrap" tabindex="0" role="region" aria-labelledby="vote-recent-heading">
                    <table class="apx-table">
                        <caption class="visually-hidden">Daftar suara warga server terbaru</caption>
                        <thead>
                            <tr>
                                <th scope="col">Warga</th>
                                <th scope="col">Platform</th>
                                <th scope="col">Waktu</th>
                                <th scope="col" class="apx-col-num">Imbalan</th>
                            </tr>
                        </thead>
                        <tbody>
                            @forelse($recentVotes as $v)
                                <tr>
                                    <td>
                                        <span class="apx-player-cell">
                                            <img src="https://mc-heads.net/avatar/{{ $v->player_username }}/24" width="24" height="24" style="width:24px;height:24px;" class="apx-mc-head" alt="" loading="lazy">
                                            <span>{{ $v->player_username }}</span>
                                        </span>
                                    </td>
                                    <td>{{ $v->site ? $v->site->name : $v->site_slug }}</td>
                                    <td class="text-muted">{{ $v->voted_at->diffForHumans() }}</td>
                                    <td class="apx-col-num"><span class="apx-tag apx-tag--online">3 Keys + Rp 1k</span></td>
                                </tr>
                            @empty
                                <tr>
                                    <td colspan="4" class="text-center py-4 text-muted">Belum ada catatan suara hari ini.</td>
                                </tr>
                            @endforelse
                        </tbody>
                    </table>
                </div>
            </section>
        </div>
    </div>

    <!-- Native <details> Troubleshoot Disclosure -->
    <details class="apx-details">
        <summary>
            <i class="bi bi-question-circle text-gold" aria-hidden="true"></i>
            <span>Hadiah belum masuk atau tertunda dari situs voting? Cek status suara manual</span>
            <i class="bi bi-chevron-down" aria-hidden="true"></i>
        </summary>
        <div class="apx-details-body">
            <p class="mb-3">
                Situs voting eksternal kadang butuh 1 sampai 3 menit untuk mengirim konfirmasi ke server. Klik tombol di bawah untuk memicu pemeriksaan langsung:
            </p>
            <div class="d-flex flex-wrap align-items-center gap-3">
                <button type="button" class="apx-btn apx-btn-outline" id="btnCheckStatus" onclick="checkVoteStatus()">
                    <i class="bi bi-search" aria-hidden="true"></i> Cek Status Suara Sekarang
                </button>
                <output id="statusCheckFeedback" class="small fw-semibold" role="status"></output>
            </div>
        </div>
    </details>

<script>
document.addEventListener('DOMContentLoaded', () => {
    const savedUser = localStorage.getItem('apx_voter_username');
    const input = document.getElementById('voterUsername');
    if (input && !input.value && savedUser) {
        input.value = savedUser;
        updateVoterAvatar(savedUser);
    }
});

function updateVoterIdentity() {
    const input = document.getElementById('voterUsername');
    const username = input.value.trim();
    if (!username) {
        input.focus();
        return;
    }
    localStorage.setItem('apx_voter_username', username);
    updateVoterAvatar(username);
    const badge = document.getElementById('historyUsernameBadge');
    if (badge) badge.textContent = username;
    window.location.href = `{{ url('/vote') }}?username=${encodeURIComponent(username)}`;
}

function updateVoterAvatar(username) {
    const avatar = document.getElementById('voterAvatar');
    if (avatar && username) {
        avatar.src = `https://mc-heads.net/avatar/${encodeURIComponent(username)}/56`;
    }
}

function trackVoteClick(siteSlug) {
    console.info(`[Vote] Opened voting portal: ${siteSlug}`);
}

async function checkVoteStatus() {
    const input = document.getElementById('voterUsername');
    const username = input.value.trim();
    const feedback = document.getElementById('statusCheckFeedback');
    if (!username) {
        if (feedback) feedback.textContent = 'Isi username Minecraft kamu terlebih dahulu di bagian atas.';
        input.focus();
        return;
    }

    const btn = document.getElementById('btnCheckStatus');
    const originalHtml = btn.innerHTML;
    btn.disabled = true;
    btn.textContent = 'Memeriksa...';
    if (feedback) feedback.textContent = 'Menghubungi platform voting...';

    try {
        const response = await fetch('{{ url("/vote/check-status") }}', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'X-CSRF-TOKEN': '{{ csrf_token() }}',
                'Accept': 'application/json'
            },
            body: JSON.stringify({ username: username, site_slug: 'minecraft-mp' })
        });

        const data = await response.json();
        if (response.ok) {
            feedback.style.color = 'var(--apx-online)';
            feedback.textContent = data.message || 'Suara terverifikasi.';
            if (data.status === 'REWARDED') {
                setTimeout(() => { window.location.reload(); }, 2000);
            }
        } else {
            feedback.style.color = 'var(--apx-warn)';
            feedback.textContent = data.message || 'Status suara belum tersedia.';
        }
    } catch (err) {
        feedback.style.color = 'var(--apx-danger)';
        feedback.textContent = 'Gagal menghubungi server. Silakan coba beberapa saat lagi.';
    } finally {
        btn.disabled = false;
        btn.innerHTML = originalHtml;
    }
}
</script>
@endsection
