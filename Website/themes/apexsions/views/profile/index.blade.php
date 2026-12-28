@extends('layouts.app')

@section('title', trans('messages.profile.title'))

@php
    $linkedAccount = class_exists(\Azuriom\Plugin\ApexsionsBridge\Models\MinecraftAccount::class)
        ? \Azuriom\Plugin\ApexsionsBridge\Models\MinecraftAccount::where('user_id', $user->id)
            ->whereNotNull('verified_at')
            ->first()
        : null;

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

    $currentRankKey = strtolower($linkedAccount->rank ?? 'wanderer');
    if (!isset($rankMeta[$currentRankKey])) {
        $currentRankKey = 'wanderer';
    }
    $currentRank = $rankMeta[$currentRankKey];

    $staffRanks = ['ancestor', 'architect', 'overseer', 'duke', 'warden', 'herald'];
    $isStaff = in_array($currentRankKey, $staffRanks, true);

    $kingdomMeta = [
        'ZENITHAR'  => ['slug' => 'zenithar',  'icon' => 'bi-sun-fill',    'name' => 'Zenithar',                 'tag' => 'apx-tag--zenithar'],
        'SOLTERRA'  => ['slug' => 'solterra',  'icon' => 'bi-fire',        'name' => 'Solterra',                 'tag' => 'apx-tag--solterra'],
        'SYLVAMOOR' => ['slug' => 'sylvamoor', 'icon' => 'bi-tree-fill',   'name' => 'Sylvamoor',                'tag' => 'apx-tag--sylvamoor'],
        'AETHERION' => ['slug' => 'aetherion', 'icon' => 'bi-stars',       'name' => 'Aetherion (The Conclave)', 'tag' => 'apx-tag--aetherion'],
        'NONE'      => ['slug' => 'none',      'icon' => 'bi-compass',     'name' => 'Belum Memilih',            'tag' => ''],
    ];
    $currentKingdomKey = strtoupper($linkedAccount->kingdom ?? 'NONE');
    if ($isStaff && ($currentKingdomKey === 'NONE' || empty($currentKingdomKey))) {
        $currentKingdomKey = 'AETHERION';
    }
    $currentKingdom = $kingdomMeta[$currentKingdomKey] ?? $kingdomMeta['NONE'];

    $xpPercent = 0;
    if ($linkedAccount && $linkedAccount->required_xp > 0) {
        $xpPercent = min(100, max(0, round(($linkedAccount->xp / $linkedAccount->required_xp) * 100)));
    }

    $bpXpPercent = 0;
    if ($linkedAccount && ($linkedAccount->battlepass_required_xp ?? 100) > 0) {
        $bpXpPercent = min(100, max(0, round((($linkedAccount->battlepass_xp ?? 0) / $linkedAccount->battlepass_required_xp) * 100)));
    }

    // Daily reward cooldown calculation
    $rewardCacheKey = $linkedAccount ? 'daily_web_reward_' . $linkedAccount->id : null;
    $claimedAt = null;
    if ($linkedAccount) {
        $claimedAt = $linkedAccount->last_daily_reward_at;
        if (!$claimedAt && $rewardCacheKey && cache()->has($rewardCacheKey)) {
            $claimedAtStr = cache()->get($rewardCacheKey);
            $claimedAt = $claimedAtStr ? \Carbon\Carbon::parse($claimedAtStr) : null;
        }
    }
    $nextClaimAt = $claimedAt ? $claimedAt->copy()->addDay() : null;
    $canClaimReward = !$nextClaimAt || $nextClaimAt->isPast();
    $secondsRemaining = (!$canClaimReward && $nextClaimAt) ? (int) max(0, \Carbon\Carbon::now()->diffInSeconds($nextClaimAt, false)) : 0;
    $hoursRemaining = (int) floor($secondsRemaining / 3600);
    $minutesRemaining = (int) floor(($secondsRemaining % 3600) / 60);
    $secsRemaining = (int) ($secondsRemaining % 60);
    $nextClaimFormatted = $nextClaimAt ? $nextClaimAt->timezone('Asia/Jakarta')->format('H:i') : '';

    // Open Security tab automatically if form validation errors exist
    $hasSecurityErrors = $errors->hasAny(['email', 'email_confirm_pass', 'password', 'password_confirm_pass', 'password_confirmation']);
    $hasIngamePassErrors = $errors->has('new_password');

    // Resolve crisp skin URLs for linked player
    $skinId = $linkedAccount ? ($linkedAccount->minecraft_uuid ?: $linkedAccount->minecraft_username) : 'MHF_Steve';
    $isBedrock = $linkedAccount && strtoupper($linkedAccount->edition ?? 'JAVA') === 'BEDROCK';
    $bodyFallbackUrl = $isBedrock
        ? 'https://mc-heads.net/body/MHF_Steve/right'
        : 'https://mc-heads.net/body/' . rawurlencode($skinId) . '/right';
    $skinTextureUrl = $isBedrock
        ? ''
        : 'https://mc-heads.net/skin/' . rawurlencode($skinId);

    $publicProfileId = $linkedAccount ? ($linkedAccount->minecraft_uuid ?: $linkedAccount->id) : null;
@endphp

@if($linkedAccount && !$isBedrock)
    @push('scripts')
        <script src="{{ theme_asset('js/vendor/skinview3d.bundle.js') }}" defer></script>
    @endpush
@endif

@section('content')
<nav aria-label="Breadcrumb">
    <ol class="apx-breadcrumb">
        <li><a href="{{ route('home') }}" data-i18n="nav_home">Beranda</a></li>
        <li aria-hidden="true">/</li>
        <li class="text-main fw-semibold" aria-current="page" data-i18n="profile_title">Profil Pengguna</li>
    </ol>
</nav>

<header class="apx-page-head apx-profile-head">
    <div>
        <h1 data-i18n="profile_title">Profil Pengguna</h1>
        <p data-i18n="profile_sub">Kelola karakter Minecraft, klaim hadiah harian, dan keamanan akun web Anda.</p>
    </div>
    <div class="apx-profile-head-actions">
        <a href="{{ url('/profile') }}" class="apx-btn apx-btn-secondary apx-btn-sm">
            <i class="bi bi-arrow-clockwise" aria-hidden="true"></i>
            <span data-i18n="profile_btn_refresh">Segarkan</span>
        </a>
        <a href="{{ url('/leaderboard') }}" class="apx-btn apx-btn-secondary apx-btn-sm">
            <i class="bi bi-trophy" aria-hidden="true"></i>
            <span data-i18n="profile_btn_leaderboard">Papan Peringkat</span>
        </a>
        @if($linkedAccount)
            <a href="{{ url('/player/' . $publicProfileId) }}" class="apx-btn apx-btn-primary apx-btn-sm">
                <i class="bi bi-person-vcard" aria-hidden="true"></i>
                <span data-i18n="profile_btn_public">Lihat Profil Publik</span>
            </a>
        @endif
    </div>
</header>

<!-- Progressive Disclosure Workspace Tabs: Character vs Account Security -->
<div class="apx-dossier-tabs" role="tablist" aria-label="Navigasi Profil" data-apx-tablist="profile">
    <button type="button"
            class="apx-dossier-tab"
            id="tab-profile-character"
            role="tab"
            aria-selected="{{ $hasSecurityErrors ? 'false' : 'true' }}"
            aria-controls="panel-profile-character"
            tabindex="{{ $hasSecurityErrors ? '-1' : '0' }}">
        <i class="bi bi-person-bounding-box" aria-hidden="true"></i>
        <span data-i18n="profile_tab_character">Karakter &amp; Hadiah</span>
    </button>
    <button type="button"
            class="apx-dossier-tab"
            id="tab-profile-security"
            role="tab"
            aria-selected="{{ $hasSecurityErrors ? 'true' : 'false' }}"
            aria-controls="panel-profile-security"
            tabindex="{{ $hasSecurityErrors ? '0' : '-1' }}">
        <i class="bi bi-shield-lock" aria-hidden="true"></i>
        <span data-i18n="profile_tab_security">Akun &amp; Keamanan</span>
    </button>
</div>

<!-- ==================== TAB 1: CHARACTER DOSSIER & DAILY REWARD ==================== -->
<section id="panel-profile-character" role="tabpanel" aria-labelledby="tab-profile-character" @if($hasSecurityErrors) hidden @endif>
    @if($linkedAccount)
        <article class="apx-dossier-hero apx-dossier-hero--{{ $currentKingdom['slug'] }}">
            <!-- Left Pedestal: Interactive 3D Skin Stage -->
            <div class="apx-dossier-stage-col">
                <div class="apx-skin-stage" data-apx-skin-stage>
                    <div class="apx-skin-aura" aria-hidden="true"></div>
                    <img src="{{ $bodyFallbackUrl }}"
                         alt="{{ $linkedAccount->minecraft_username }}"
                         class="apx-skin-fallback"
                         width="148"
                         height="240"
                         loading="eager"
                         decoding="async"
                         data-fallback-src="{{ theme_asset('img/hero-knight-3d.webp') }}">
                    @if($skinTextureUrl)
                        <canvas class="apx-skin-canvas"
                                data-skin-url="{{ $skinTextureUrl }}"
                                data-skin-name="{{ $linkedAccount->minecraft_username }}"
                                width="240"
                                height="310"
                                aria-label="Model karakter 3D {{ $linkedAccount->minecraft_username }}"></canvas>
                        <span class="apx-skin-hint" data-i18n="profile_skin_drag_hint">Seret untuk memutar</span>
                    @endif
                </div>

                <div class="apx-dossier-rank-row">
                    <span class="apx-rank-chip apx-rank-chip--{{ $currentRankKey }}">
                        <img src="{{ theme_asset('img/pixel/' . $currentRank['sprite']) }}" alt="" width="16" height="16" class="apx-px-icon">
                        <span>{{ $currentRank['label'] }}</span>
                    </span>
                    <span class="apx-tag">{{ strtoupper($linkedAccount->edition ?? 'JAVA') }}</span>
                </div>
            </div>

            <!-- Right Column: Identity, Dual Currencies, Level XP & BattlePass -->
            <div class="apx-dossier-info-col">
                <div class="apx-dossier-identity">
                    <div class="apx-dossier-name-row">
                        <h2>{{ $linkedAccount->minecraft_username }}</h2>
                        @if($linkedAccount->active_title)
                            <span class="apx-tag apx-tag--gold">
                                <i class="bi bi-award-fill" aria-hidden="true"></i>
                                {{ strip_tags($linkedAccount->active_title) }}
                            </span>
                        @endif
                    </div>

                    <div class="apx-dossier-meta-line">
                        <span class="apx-tag {{ $currentKingdom['tag'] }}">
                            <i class="bi {{ $currentKingdom['icon'] }}" aria-hidden="true"></i>
                            @if($currentKingdomKey === 'AETHERION')
                                <span data-i18n="kingdom_aetherion_name">Aetherion (The Conclave)</span>
                            @elseif($currentKingdomKey === 'NONE')
                                <span data-i18n="profile_kingdom_none">Belum Memilih</span>
                            @else
                                <span data-i18n="kingdom_{{ strtolower($currentKingdomKey) }}_name">{{ $currentKingdom['name'] }}</span>
                            @endif
                        </span>
                        @if($linkedAccount->level_title)
                            <span class="apx-dossier-level-title">{{ strip_tags($linkedAccount->level_title) }}</span>
                        @endif
                    </div>
                </div>

                <!-- Dual Currencies KPI Strip -->
                <div class="apx-dossier-kpis">
                    <div class="apx-kpi-card">
                        <div class="apx-kpi-icon">
                            <img src="{{ theme_asset('img/pixel/crown.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                        </div>
                        <div>
                            <span class="apx-kpi-label" data-i18n="profile_balance_rp">Saldo Rupiah</span>
                            <strong class="apx-kpi-value apx-mono">Rp {{ number_format($linkedAccount->balance_rupiah, 0, ',', '.') }}</strong>
                        </div>
                    </div>

                    <div class="apx-kpi-card">
                        <div class="apx-kpi-icon">
                            <img src="{{ theme_asset('img/pixel/item-diamond.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                        </div>
                        <div>
                            <span class="apx-kpi-label" data-i18n="profile_balance_dia">Saldo Diamond</span>
                            <strong class="apx-kpi-value apx-mono">{{ number_format($linkedAccount->balance_diamond, 0, ',', '.') }}</strong>
                        </div>
                    </div>
                </div>

                <!-- Civilization Level & XP Progress -->
                <div class="apx-meter-card">
                    <div class="apx-meter-head">
                        <span class="apx-meter-title">
                            <img src="{{ theme_asset('img/pixel/star.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                            <span data-i18n="profile_core_level_label">Level Peradaban</span>
                            <strong class="apx-mono">{{ $linkedAccount->level }}</strong>
                        </span>
                        <span class="apx-meter-stat apx-mono">
                            {{ number_format($linkedAccount->xp) }} / {{ number_format($linkedAccount->required_xp) }} XP ({{ $xpPercent }}%)
                        </span>
                    </div>
                    <div class="apx-meter-track" role="progressbar" aria-label="Progress Level Peradaban" aria-valuenow="{{ $xpPercent }}" aria-valuemin="0" aria-valuemax="100">
                        <div class="apx-meter-fill apx-meter-fill--gold" style="width: {{ $xpPercent }}%;"></div>
                    </div>
                </div>

                <!-- BattlePass Season Progress -->
                @php
                    $rawPassName = $linkedAccount->battlepass_pass_name;
                    if (!$rawPassName) {
                        $rawPassName = $linkedAccount->battlepass_has_premium ? 'PREMIUM PASS' : 'CITIZEN PASS';
                    }
                    $upperPass = strtoupper(trim($rawPassName));
                    $isExsio = str_contains($upperPass, 'EXSIO');
                    $isSio = !$isExsio && (str_contains($upperPass, 'SIO') || str_contains($upperPass, 'PREMIUM'));
                    $bpSprite = $isExsio ? 'pass-exsio.svg' : ($isSio ? 'pass-sio.svg' : 'shield.svg');
                    $bpToneClass = $isExsio ? 'apx-pass-badge--exsio' : ($isSio ? 'apx-pass-badge--sio' : 'apx-pass-badge--citizen');
                    $bpI18nKey = $isExsio ? 'profile_bp_exsio' : ($isSio ? 'profile_bp_sio' : 'profile_bp_citizen');
                @endphp
                <div class="apx-meter-card">
                    <div class="apx-meter-head">
                        <span class="apx-meter-title">
                            <img src="{{ theme_asset('img/pixel/' . $bpSprite) }}" alt="" width="18" height="18" class="apx-px-icon">
                            <span data-i18n="profile_bp_title">BattlePass: Musim Peradaban</span>
                        </span>
                        <div class="apx-meter-badges">
                            <span class="apx-tag apx-tag--gold">
                                <span data-i18n="profile_bp_tier">Tier</span> {{ $linkedAccount->battlepass_tier ?? 1 }}
                            </span>
                            <span class="apx-pass-badge {{ $bpToneClass }}" data-i18n="{{ $bpI18nKey }}">{{ $upperPass }}</span>
                        </div>
                    </div>
                    <div class="apx-meter-sub">
                        <span data-i18n="profile_bp_xp">Progress Tier Pass</span>
                        <span class="apx-mono">{{ number_format($linkedAccount->battlepass_xp ?? 0) }} / {{ number_format($linkedAccount->battlepass_required_xp ?? 100) }} XP ({{ $bpXpPercent }}%)</span>
                    </div>
                    <div class="apx-meter-track" role="progressbar" aria-label="Progress BattlePass" aria-valuenow="{{ $bpXpPercent }}" aria-valuemin="0" aria-valuemax="100">
                        <div class="apx-meter-fill apx-meter-fill--bp" style="width: {{ $bpXpPercent }}%;"></div>
                    </div>
                    <p class="apx-meter-tip">
                        <i class="bi bi-info-circle" aria-hidden="true"></i>
                        <span data-i18n="profile_bp_sync_tip">Ketik /sync atau /bp in-game untuk update seketika ke web.</span>
                    </p>
                </div>
            </div>
        </article>

        <!-- Action Deck: Daily Reward + Quick Character Controls -->
        <div class="apx-dossier-deck">
            <div class="apx-panel apx-daily-card {{ $canClaimReward ? 'is-ready' : 'is-cooldown' }}">
                <div class="apx-daily-head">
                    <div class="apx-daily-title-wrap">
                        <img src="{{ theme_asset('img/pixel/chest.svg') }}" alt="" width="28" height="28" class="apx-px-icon apx-px-icon--md">
                        <div>
                            <h3 data-i18n="profile_reward_daily">Bonus Harian Web</h3>
                            @if($canClaimReward)
                                <span class="apx-tag apx-tag--online" data-i18n="profile_reward_ready">Siap Diklaim</span>
                            @else
                                <span class="apx-tag" data-i18n="profile_reward_claimed">Sudah Diklaim</span>
                            @endif
                        </div>
                    </div>
                </div>

                @if($canClaimReward)
                    <p class="apx-daily-desc" data-i18n-html="profile_reward_ready_sub">
                        Dapatkan <strong>+Rp 5.000</strong> &amp; <strong>+25 EXP</strong> in-game setiap 24 jam!
                    </p>
                    <form action="{{ url('/profile/minecraft/claim-reward') }}" method="POST">
                        @csrf
                        <button type="submit" class="apx-btn apx-btn-primary apx-btn-tactile w-100">
                            <i class="bi bi-gift-fill" aria-hidden="true"></i>
                            <span data-i18n="profile_reward_btn_claim">Klaim Hadiah Harian</span>
                        </button>
                    </form>
                @else
                    <p class="apx-daily-desc mb-2" data-i18n="profile_reward_next_available">Klaim berikutnya tersedia dalam:</p>
                    <div class="apx-daily-timer apx-mono" id="dailyRewardCountdown" data-seconds="{{ $secondsRemaining }}">
                        {{ sprintf('%02d:%02d:%02d', $hoursRemaining, $minutesRemaining, $secsRemaining) }}
                    </div>
                    <p class="apx-daily-sub">
                        <i class="bi bi-clock-history" aria-hidden="true"></i>
                        <span data-i18n="profile_reward_tomorrow_prefix">Tersedia besok pukul</span>
                        <strong>{{ $nextClaimFormatted }} WIB</strong>
                    </p>
                    <button type="button" class="apx-btn apx-btn-secondary w-100" disabled>
                        <i class="bi bi-hourglass-split" aria-hidden="true"></i>
                        <span data-i18n="profile_reward_btn_cooldown">Sedang Cooldown</span>
                    </button>
                @endif
            </div>

            <div class="apx-panel apx-quick-actions-card">
                <div class="apx-panel-head">
                    <h3 data-i18n="profile_quick_actions_title">Pintasan Karakter</h3>
                    <span class="apx-tag apx-mono">{{ $linkedAccount->minecraft_username }}</span>
                </div>
                <div class="apx-quick-actions-body">
                    <button type="button" class="apx-quick-row" data-apx-dialog-open="apxResetPasswordDialog">
                        <span class="apx-quick-row-main">
                            <i class="bi bi-key-fill" aria-hidden="true"></i>
                            <span>
                                <strong data-i18n="profile_btn_reset_pass">Reset Password In-Game</strong>
                                <small data-i18n="profile_quick_reset_sub">Kirim pembaruan sandi AuthMe langsung ke server.</small>
                            </span>
                        </span>
                        <i class="bi bi-chevron-right" aria-hidden="true"></i>
                    </button>

                    <button type="button" class="apx-quick-row" data-apx-copy="apexsions.com">
                        <span class="apx-quick-row-main">
                            <i class="bi bi-copy" aria-hidden="true"></i>
                            <span>
                                <strong data-i18n="profile_quick_copy_ip">Salin Alamat Server</strong>
                                <small class="apx-mono" data-apx-copy-label="true">apexsions.com</small>
                            </span>
                        </span>
                        <i class="bi bi-clipboard" aria-hidden="true"></i>
                    </button>

                    <a href="{{ url('/link') }}" class="apx-quick-row">
                        <span class="apx-quick-row-main">
                            <i class="bi bi-link-45deg" aria-hidden="true"></i>
                            <span>
                                <strong data-i18n="profile_quick_manage_link">Kelola Tautan Minecraft</strong>
                                <small data-i18n="profile_quick_manage_link_sub">Tautkan edisi Java atau Bedrock tambahan.</small>
                            </span>
                        </span>
                        <i class="bi bi-chevron-right" aria-hidden="true"></i>
                    </a>
                </div>
            </div>
        </div>
    @else
        <!-- Empty Onboarding State When No Minecraft Account Is Linked -->
        <article class="apx-panel apx-unlinked-hero">
            <div class="apx-unlinked-icon">
                <img src="{{ theme_asset('img/pixel/key.svg') }}" alt="" width="44" height="44" class="apx-px-icon">
            </div>
            <h2 data-i18n="profile_unlink_title">Hubungkan Karakter Minecraft Anda</h2>
            <p class="apx-unlinked-desc" data-i18n="profile_unlink_desc">
                Kaitkan akun website Anda dengan server Minecraft Apexsions untuk menampilkan skin 3D, sinkronisasi rank &amp; level otomatis, mengklaim hadiah harian, dan mengelola profil in-game secara langsung.
            </p>
            <ul class="apx-unlinked-perks">
                <li><i class="bi bi-check-circle-fill" aria-hidden="true"></i> <span data-i18n="profile_unlink_p1">Skin 3D interaktif &amp; sinkronisasi kasta otomatis</span></li>
                <li><i class="bi bi-check-circle-fill" aria-hidden="true"></i> <span data-i18n="profile_unlink_p2">Bonus harian +Rp 5.000 &amp; +25 EXP tiap 24 jam</span></li>
                <li><i class="bi bi-check-circle-fill" aria-hidden="true"></i> <span data-i18n="profile_unlink_p3">Reset password AuthMe mandiri dari web</span></li>
            </ul>
            <a href="{{ url('/link') }}" class="apx-btn apx-btn-primary apx-btn-tactile">
                <i class="bi bi-link-45deg" aria-hidden="true"></i>
                <span data-i18n="profile_unlink_btn">Tautkan Akun Minecraft Sekarang</span>
            </a>
        </article>
    @endif
</section>

<!-- ==================== TAB 2: WEBSITE ACCOUNT & SECURITY ==================== -->
<section id="panel-profile-security" role="tabpanel" aria-labelledby="tab-profile-security" @if(!$hasSecurityErrors) hidden @endif>
    <!-- Web Account Summary Strip -->
    <div class="apx-panel apx-web-account-bar">
        <div class="apx-web-account-user">
            <img src="{{ $user->getAvatar(88) }}" class="apx-web-avatar" width="64" height="64" alt="{{ $user->name }}">
            <div>
                <div class="apx-web-name-row">
                    <h2>{{ $user->name }}</h2>
                    <span class="apx-tag" style="{{ $user->role->getBadgeStyle() }}">
                        @if($user->role->icon) <i class="{{ $user->role->icon }}" aria-hidden="true"></i> @endif
                        {{ $user->role->name }}
                    </span>
                </div>
                <div class="apx-web-meta-items">
                    <span><i class="bi bi-calendar3" aria-hidden="true"></i> <span data-i18n="profile_lbl_registered">Terdaftar:</span> <strong>{{ format_date($user->created_at, true) }}</strong></span>
                    <span><i class="bi bi-wallet2" aria-hidden="true"></i> <span data-i18n="profile_lbl_points">Web Points:</span> <strong class="apx-mono">{{ format_money((float) ($user->money ?? 0)) }}</strong></span>
                    <span>
                        <i class="bi bi-shield-check" aria-hidden="true"></i> 2FA:
                        <strong class="{{ $user->hasTwoFactorAuth() ? 'apx-text-online' : 'apx-text-danger' }}">{{ trans_bool($user->hasTwoFactorAuth()) }}</strong>
                    </span>
                </div>
            </div>
        </div>

        @if(! oauth_login())
            <a class="apx-btn apx-btn-secondary apx-btn-sm" href="{{ route('profile.2fa.index') }}">
                <i class="bi bi-shield-lock" aria-hidden="true"></i>
                <span data-i18n="{{ $user->hasTwoFactorAuth() ? 'profile_btn_manage_2fa' : 'profile_btn_enable_2fa' }}">
                    {{ $user->hasTwoFactorAuth() ? 'Kelola 2FA' : 'Aktifkan 2FA' }}
                </span>
            </a>
        @endif
    </div>

    @if(! oauth_login())
        <div class="apx-security-forms-grid">
            <!-- Change Email Form -->
            <div class="apx-panel apx-form-card">
                <h3 id="formEmailHeading">
                    <i class="bi bi-envelope-at" aria-hidden="true"></i>
                    <span data-i18n="profile_title_change_email">Ganti Alamat Email</span>
                </h3>
                <form action="{{ route('profile.email') }}" method="POST" aria-labelledby="formEmailHeading" data-apx-validate-form>
                    @csrf
                    <div class="apx-field">
                        <label class="apx-label" for="emailInput" data-i18n="profile_lbl_new_email">Email Baru</label>
                        <input type="email"
                               class="apx-input @error('email') is-invalid @enderror"
                               id="emailInput"
                               name="email"
                               value="{{ old('email', $user->email) }}"
                               autocomplete="email"
                               autocorrect="off"
                               autocapitalize="none"
                               spellcheck="false"
                               enterkeyhint="next"
                               @error('email') aria-invalid="true" aria-describedby="emailServerError" @enderror
                               required>
                        @error('email')
                            <span id="emailServerError" class="apx-field-error" role="alert">{{ $message }}</span>
                        @enderror
                    </div>

                    <div class="apx-field">
                        <label class="apx-label" for="emailConfirmPassInput" data-i18n="profile_lbl_curr_pass">Password Saat Ini</label>
                        <div class="apx-pw-wrap">
                            <input type="password"
                                   class="apx-input @error('email_confirm_pass') is-invalid @enderror"
                                   id="emailConfirmPassInput"
                                   name="email_confirm_pass"
                                   autocomplete="current-password"
                                   enterkeyhint="done"
                                   @error('email_confirm_pass') aria-invalid="true" aria-describedby="emailPassServerError" @enderror
                                   required>
                            <button type="button" class="apx-pw-toggle" data-apx-pw-toggle="emailConfirmPassInput" aria-pressed="false" aria-label="Tampilkan password">
                                <i class="bi bi-eye" aria-hidden="true"></i>
                            </button>
                        </div>
                        @error('email_confirm_pass')
                            <span id="emailPassServerError" class="apx-field-error" role="alert">{{ $message }}</span>
                        @enderror
                    </div>

                    <button type="submit" class="apx-btn apx-btn-primary w-100">
                        <i class="bi bi-check-lg" aria-hidden="true"></i>
                        <span data-i18n="profile_btn_update_email">Perbarui Email</span>
                    </button>
                </form>
            </div>

            <!-- Change Website Password Form -->
            <div class="apx-panel apx-form-card">
                <h3 id="formPasswordHeading">
                    <i class="bi bi-lock" aria-hidden="true"></i>
                    <span data-i18n="profile_title_change_pass">Ganti Password Web</span>
                </h3>
                <form action="{{ route('profile.password') }}" method="POST" aria-labelledby="formPasswordHeading" data-apx-validate-form>
                    @csrf
                    <div class="apx-field">
                        <label class="apx-label" for="passwordConfirmPassInput" data-i18n="profile_lbl_curr_pass">Password Saat Ini</label>
                        <div class="apx-pw-wrap">
                            <input type="password"
                                   class="apx-input @error('password_confirm_pass') is-invalid @enderror"
                                   id="passwordConfirmPassInput"
                                   name="password_confirm_pass"
                                   autocomplete="current-password"
                                   enterkeyhint="next"
                                   @error('password_confirm_pass') aria-invalid="true" aria-describedby="currPassServerError" @enderror
                                   required>
                            <button type="button" class="apx-pw-toggle" data-apx-pw-toggle="passwordConfirmPassInput" aria-pressed="false" aria-label="Tampilkan password">
                                <i class="bi bi-eye" aria-hidden="true"></i>
                            </button>
                        </div>
                        @error('password_confirm_pass')
                            <span id="currPassServerError" class="apx-field-error" role="alert">{{ $message }}</span>
                        @enderror
                    </div>

                    <div class="apx-field">
                        <label class="apx-label" for="passwordInput" data-i18n="profile_lbl_new_pass">Password Baru</label>
                        <div class="apx-pw-wrap">
                            <input type="password"
                                   class="apx-input @error('password') is-invalid @enderror"
                                   id="passwordInput"
                                   name="password"
                                   autocomplete="new-password"
                                   minlength="8"
                                   enterkeyhint="next"
                                   @error('password') aria-invalid="true" aria-describedby="newPassServerError" @enderror
                                   required>
                            <button type="button" class="apx-pw-toggle" data-apx-pw-toggle="passwordInput" aria-pressed="false" aria-label="Tampilkan password">
                                <i class="bi bi-eye" aria-hidden="true"></i>
                            </button>
                        </div>
                        @error('password')
                            <span id="newPassServerError" class="apx-field-error" role="alert">{{ $message }}</span>
                        @enderror
                    </div>

                    <div class="apx-field">
                        <label class="apx-label" for="confirmPasswordInput" data-i18n="profile_lbl_confirm_pass">Konfirmasi Password Baru</label>
                        <div class="apx-pw-wrap">
                            <input type="password"
                                   class="apx-input"
                                   id="confirmPasswordInput"
                                   name="password_confirmation"
                                   autocomplete="new-password"
                                   minlength="8"
                                   enterkeyhint="done"
                                   required>
                            <button type="button" class="apx-pw-toggle" data-apx-pw-toggle="confirmPasswordInput" aria-pressed="false" aria-label="Tampilkan password">
                                <i class="bi bi-eye" aria-hidden="true"></i>
                            </button>
                        </div>
                    </div>

                    <button type="submit" class="apx-btn apx-btn-primary w-100">
                        <i class="bi bi-check-lg" aria-hidden="true"></i>
                        <span data-i18n="profile_btn_update_pass">Perbarui Password Web</span>
                    </button>
                </form>
            </div>
        </div>
    @endif

    @if($linkedAccount)
        <div class="apx-security-forms-grid apx-mt-block">
            <div class="apx-panel apx-form-card apx-action-panel">
                <div>
                    <h3>
                        <i class="bi bi-shield-lock-fill" aria-hidden="true"></i>
                        <span data-i18n="profile_modal_reset_title">Reset Password In-Game (AuthMe)</span>
                    </h3>
                    <p class="apx-panel-copy" data-i18n="profile_security_authme_desc">
                        Lupa kata sandi login di lobi server? Kirim perintah ganti sandi aman langsung ke karakter <strong>{{ $linkedAccount->minecraft_username }}</strong>.
                    </p>
                </div>
                <button type="button" class="apx-btn apx-btn-secondary" data-apx-dialog-open="apxResetPasswordDialog">
                    <i class="bi bi-key-fill" aria-hidden="true"></i>
                    <span data-i18n="profile_btn_reset_pass">Reset Password In-Game</span>
                </button>
            </div>

            <div class="apx-panel apx-form-card apx-action-panel apx-danger-zone">
                <div>
                    <h3>
                        <i class="bi bi-exclamation-triangle-fill" aria-hidden="true"></i>
                        <span data-i18n="profile_danger_title">Zona Berbahaya</span>
                    </h3>
                    <p class="apx-panel-copy" data-i18n="profile_danger_desc">
                        Melepas tautan akan memutus sinkronisasi profil web dan hadiah harian untuk <strong>{{ $linkedAccount->minecraft_username }}</strong>. Data in-game Anda tetap aman.
                    </p>
                </div>
                <button type="button" class="apx-btn apx-btn-danger" data-apx-dialog-open="apxUnlinkDialog">
                    <i class="bi bi-link-45deg" aria-hidden="true"></i>
                    <span data-i18n="profile_btn_unlink">Putuskan Tautan (Unlink)</span>
                </button>
            </div>
        </div>
    @endif
</section>

<!-- ==================== NATIVE <dialog>: RESET IN-GAME PASSWORD ==================== -->
@if($linkedAccount)
<dialog id="apxResetPasswordDialog"
        class="apx-dialog"
        closedby="any"
        aria-labelledby="apxResetPassTitle"
        @if($hasIngamePassErrors) data-apx-auto-open="true" @endif>
    <div class="apx-dialog-head">
        <h2 id="apxResetPassTitle">
            <i class="bi bi-shield-lock-fill" aria-hidden="true"></i>
            <span data-i18n="profile_modal_reset_title">Reset Password In-Game (AuthMe)</span>
        </h2>
        <button type="button" class="apx-dialog-close" data-apx-dialog-close aria-label="Tutup dialog">
            <i class="bi bi-x-lg" aria-hidden="true"></i>
        </button>
    </div>

    <form action="{{ url('/profile/minecraft/reset-password') }}" method="POST" class="apx-dialog-form" data-apx-validate-form>
        @csrf
        <div class="apx-dialog-body">
            <div class="apx-dialog-notice">
                <i class="bi bi-info-circle-fill" aria-hidden="true"></i>
                <span>
                    <span data-i18n="profile_modal_reset_alert">Perintah reset akan dikirimkan ke server Minecraft untuk akun</span>
                    <strong>{{ $linkedAccount->minecraft_username }}</strong>.
                </span>
            </div>

            <div class="apx-field">
                <label for="newIngamePassword" class="apx-label" data-i18n="profile_modal_lbl_new_pass">Password In-Game Baru</label>
                <span id="ingamePassHint" class="apx-field-hint" data-i18n="profile_modal_pass_hint">Minimal 6 karakter, tanpa spasi.</span>
                <div class="apx-pw-wrap">
                    <input type="password"
                           class="apx-input @error('new_password') is-invalid @enderror"
                           id="newIngamePassword"
                           name="new_password"
                           minlength="6"
                           maxlength="64"
                           autocomplete="new-password"
                           aria-describedby="ingamePassHint"
                           placeholder="Ketik password baru..."
                           data-i18n-placeholder="profile_modal_ph_new_pass"
                           autofocus
                           required>
                    <button type="button" class="apx-pw-toggle" data-apx-pw-toggle="newIngamePassword" aria-pressed="false" aria-label="Tampilkan password">
                        <i class="bi bi-eye" aria-hidden="true"></i>
                    </button>
                </div>
                @error('new_password')
                    <span class="apx-field-error" role="alert">{{ $message }}</span>
                @enderror
            </div>

            <div class="apx-field">
                <label for="confirmIngamePassword" class="apx-label" data-i18n="profile_modal_lbl_confirm_pass">Konfirmasi Password Baru</label>
                <div class="apx-pw-wrap">
                    <input type="password"
                           class="apx-input"
                           id="confirmIngamePassword"
                           name="new_password_confirmation"
                           minlength="6"
                           maxlength="64"
                           autocomplete="new-password"
                           placeholder="Ulangi password baru..."
                           data-i18n-placeholder="profile_modal_ph_confirm_pass"
                           required>
                    <button type="button" class="apx-pw-toggle" data-apx-pw-toggle="confirmIngamePassword" aria-pressed="false" aria-label="Tampilkan password">
                        <i class="bi bi-eye" aria-hidden="true"></i>
                    </button>
                </div>
            </div>
        </div>

        <div class="apx-dialog-foot">
            <button type="button" class="apx-btn apx-btn-secondary" data-apx-dialog-close data-i18n="profile_modal_btn_cancel">Batal</button>
            <button type="submit" class="apx-btn apx-btn-primary">
                <i class="bi bi-check2-circle" aria-hidden="true"></i>
                <span data-i18n="profile_modal_btn_submit">Konfirmasi &amp; Ganti Password</span>
            </button>
        </div>
    </form>
</dialog>

<!-- ==================== NATIVE <dialog>: CONFIRM UNLINK ACCOUNT ==================== -->
<dialog id="apxUnlinkDialog"
        class="apx-dialog apx-dialog--danger"
        closedby="any"
        aria-labelledby="apxUnlinkTitle">
    <div class="apx-dialog-head">
        <h2 id="apxUnlinkTitle">
            <i class="bi bi-exclamation-triangle-fill" aria-hidden="true"></i>
            <span data-i18n="profile_unlink_modal_title">Putuskan Tautan Minecraft?</span>
        </h2>
        <button type="button" class="apx-dialog-close" data-apx-dialog-close aria-label="Tutup dialog">
            <i class="bi bi-x-lg" aria-hidden="true"></i>
        </button>
    </div>

    <div class="apx-dialog-body">
        <p class="mb-0" data-i18n-html="profile_unlink_modal_desc">
            Anda akan melepas karakter <strong>{{ $linkedAccount->minecraft_username }}</strong> dari akun web ini. Anda bisa menautkannya kembali kapan saja lewat halaman <code>/link</code>.
        </p>
    </div>

    <div class="apx-dialog-foot">
        <button type="button" class="apx-btn apx-btn-secondary" data-apx-dialog-close autofocus data-i18n="profile_modal_btn_cancel">Batal</button>
        <form action="{{ url('/profile/minecraft/unlink') }}" method="POST">
            @csrf
            <button type="submit" class="apx-btn apx-btn-danger">
                <i class="bi bi-link-45deg" aria-hidden="true"></i>
                <span data-i18n="profile_unlink_modal_confirm">Ya, Putuskan Tautan</span>
            </button>
        </form>
    </div>
</dialog>
@endif
@endsection
