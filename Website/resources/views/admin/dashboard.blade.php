@extends('admin.layouts.admin')

@section('title', trans('admin.dashboard.title'))

@section('content')
    @if(! $secure)
        <div id="notHttpsAlert" class="alert alert-warning" role="alert">
            <i class="bi bi-exclamation-triangle me-1" aria-hidden="true"></i> {{ trans('admin.dashboard.http') }}
        </div>
        <div id="proxyAlert" class="alert alert-info d-none" role="alert">
            <i class="bi bi-info-circle me-1" aria-hidden="true"></i> {{ trans('admin.dashboard.cloudflare') }}
        </div>
    @endif

    @if(config('mail.default') === 'array')
        <div class="alert alert-warning" role="alert">
            <i class="bi bi-info-circle me-1" aria-hidden="true"></i> @lang('admin.dashboard.emails', ['url' => route('admin.settings.mail')])
        </div>
    @endif

    @if($newVersion !== null)
        <div class="alert alert-info" role="alert">
            <i class="bi bi-plus-lg me-1" aria-hidden="true"></i> {{ trans('admin.dashboard.update', ['version' => $newVersion]) }}.
            <a href="{{ route('admin.update.index') }}">{{ trans('messages.actions.install') }}</a>.
        </div>
    @endif

    @foreach($apiAlerts as $alertLevel => $alertMessage)
        <div class="alert alert-{{ $alertLevel }}" role="alert">
            {!! $alertMessage !!}
        </div>
    @endforeach

    <!-- =========================================================================
         APEXSIONS REALM COMMAND CORE: LIVE SERVER HEALTH & TELEMETRY MONITOR
         ========================================================================= -->
    @php
        $initialStatus = Cache::get('apexsions.server_status') ?? [
            'online' => false,
            'players' => 0,
            'max_players' => 500,
            'player_list' => [],
            'tps' => 20.0,
            'version' => '26.3',
            'ram_used_mb' => 0,
            'ram_max_mb' => 0,
            'free_ram_mb' => 0,
            'uptime_seconds' => 0,
            'loaded_chunks' => 0,
            'entities' => 0,
            'last_heartbeat' => null,
        ];
    @endphp

    <div class="card mb-4 apx-telemetry-card">
        <div class="card-header d-flex flex-wrap align-items-center justify-content-between gap-2 apx-telemetry-header">
            <div class="d-flex align-items-center gap-3">
                <div class="apx-icon-box">
                    <i class="bi bi-cpu-fill text-warning fs-5" aria-hidden="true"></i>
                </div>
                <div>
                    <h2 class="mb-0 apx-telemetry-title">Apexsions Live Monitor</h2>
                    <small class="text-muted">
                        Runtime Paper {{ $initialStatus['version'] ?? '26.3' }} &middot; <code class="text-warning">apexsions.com</code> (<code class="text-warning">play.apexsions.com:25089</code>)
                    </small>
                </div>
            </div>

            <div class="d-flex flex-wrap align-items-center gap-2">
                <span id="realmLiveStatusBadge" class="badge {{ ($initialStatus['online'] ?? false) ? 'bg-success' : 'bg-danger' }} px-3 py-2">
                    <i class="bi bi-circle-fill me-1" style="font-size: 0.58rem;" aria-hidden="true"></i>
                    <span id="realmLiveStatusText">{{ ($initialStatus['online'] ?? false) ? 'REALM ONLINE' : 'SERVER OFFLINE' }}</span>
                </span>
                <span id="realmLiveUptimeBadge" class="badge bg-secondary px-3 py-2">
                    <i class="bi bi-stopwatch me-1" aria-hidden="true"></i>
                    <span id="realmLiveUptimeText">Uptime: --</span>
                </span>
                <a href="{{ route('apexsions-bridge.admin.server.console') }}" class="btn btn-sm btn-outline-secondary">
                    <i class="bi bi-terminal-fill me-1" aria-hidden="true"></i> Console
                </a>
                <button type="button" class="btn btn-sm btn-outline-primary" id="btnRefreshTelemetry" title="Perbarui Data Realtime">
                    <i class="bi bi-arrow-clockwise me-1" id="refreshIcon" aria-hidden="true"></i> Perbarui
                </button>
            </div>
        </div>

        <div class="card-body">
            <!-- 4 Core Metric Gauges -->
            <div class="row g-3 mb-4">
                <div class="col-sm-6 col-xl-3">
                    <div class="h-100 apx-gauge-card">
                        <div class="d-flex justify-content-between align-items-center mb-2">
                            <span class="apx-gauge-label">Tick Stability</span>
                            <i class="bi bi-speedometer2 text-warning" aria-hidden="true"></i>
                        </div>
                        <div class="d-flex align-items-baseline gap-2">
                            <span class="fs-2 apx-gauge-val" id="gaugeTps">{{ number_format($initialStatus['tps'] ?? 20.0, 1) }}</span>
                            <small class="text-muted apx-mono">TPS</small>
                        </div>
                        <div class="progress apx-progress-thin mt-2">
                            <div id="gaugeTpsBar" class="progress-bar bg-success" role="progressbar" style="width: 100%;" aria-label="TPS"></div>
                        </div>
                        <small class="d-block mt-2 text-muted" id="gaugeTpsLabel">
                            Stabilitas Engine: 100% (Target: 20.0)
                        </small>
                    </div>
                </div>

                <div class="col-sm-6 col-xl-3">
                    <div class="h-100 apx-gauge-card">
                        <div class="d-flex justify-content-between align-items-center mb-2">
                            <span class="apx-gauge-label">Alokasi RAM JVM</span>
                            <i class="bi bi-memory text-info" aria-hidden="true"></i>
                        </div>
                        <div class="d-flex align-items-baseline gap-2">
                            <span class="fs-2 apx-gauge-val" id="gaugeRam">{{ $initialStatus['ram_used_mb'] ?? 0 }} MB</span>
                        </div>
                        <div class="progress apx-progress-thin mt-2">
                            <div id="gaugeRamBar" class="progress-bar bg-info" role="progressbar" style="width: 25%;" aria-label="RAM"></div>
                        </div>
                        <small class="d-block mt-2 text-muted" id="gaugeRamLabel">
                            Batas Alokasi: {{ $initialStatus['ram_max_mb'] ?? 0 }} MB
                        </small>
                    </div>
                </div>

                <div class="col-sm-6 col-xl-3">
                    <div class="h-100 apx-gauge-card">
                        <div class="d-flex justify-content-between align-items-center mb-2">
                            <span class="apx-gauge-label">Aktivitas Dunia</span>
                            <i class="bi bi-boxes text-success" aria-hidden="true"></i>
                        </div>
                        <div class="d-flex align-items-baseline gap-2">
                            <span class="fs-2 apx-gauge-val" id="gaugeChunks">{{ $initialStatus['loaded_chunks'] ?? 0 }}</span>
                            <small class="text-muted apx-mono">Chunks</small>
                        </div>
                        <div class="progress apx-progress-thin mt-2">
                            <div class="progress-bar bg-success" role="progressbar" style="width: 50%;" aria-label="Chunks"></div>
                        </div>
                        <small class="d-block mt-2 text-muted" id="gaugeEntitiesLabel">
                            Entitas Aktif: {{ $initialStatus['entities'] ?? 0 }} entitas
                        </small>
                    </div>
                </div>

                <div class="col-sm-6 col-xl-3">
                    <div class="h-100 apx-gauge-card">
                        <div class="d-flex justify-content-between align-items-center mb-2">
                            <span class="apx-gauge-label">Populasi Online</span>
                            <i class="bi bi-people text-warning" aria-hidden="true"></i>
                        </div>
                        <div class="d-flex align-items-baseline gap-2">
                            <span class="fs-2 apx-gauge-val" id="gaugePlayers">{{ $initialStatus['players'] ?? 0 }} <span class="fs-6 text-muted">/ {{ $initialStatus['max_players'] ?? 500 }}</span></span>
                        </div>
                        <div class="progress apx-progress-thin mt-2">
                            <div id="gaugePlayersBar" class="progress-bar bg-warning" role="progressbar" style="width: 5%;" aria-label="Online Players"></div>
                        </div>
                        <small class="d-block mt-2 text-muted" id="gaugePlayersLabel">
                            Kapasitas Realm: {{ $initialStatus['max_players'] ?? 500 }} Slot
                        </small>
                    </div>
                </div>
            </div>

            <!-- Player Roster & Broadcast Deck -->
            <div class="row g-3">
                <div class="col-lg-7">
                    <div class="h-100 apx-roster-box">
                        <div class="d-flex align-items-center justify-content-between mb-3">
                            <h3 class="mb-0 apx-box-heading">
                                <i class="bi bi-person-lines-fill me-2 text-warning" aria-hidden="true"></i>
                                Pemain Sedang Online
                            </h3>
                            <span class="badge bg-secondary" id="rosterCountBadge">0 Pemain</span>
                        </div>

                        <div id="onlinePlayersContainer" class="d-flex flex-wrap gap-2 align-items-center" style="min-height: 46px;">
                            <div class="py-2 text-center text-muted w-100 small" id="emptyPlayersNotice">
                                <i class="bi bi-moon-stars me-1" aria-hidden="true"></i> Belum ada pemain yang online saat ini.
                            </div>
                        </div>
                    </div>
                </div>

                <div class="col-lg-5">
                    <div class="h-100 d-flex flex-column justify-content-between apx-broadcast-box">
                        <div>
                            <h3 class="mb-1 apx-box-heading">
                                <i class="bi bi-megaphone-fill me-2 text-warning" aria-hidden="true"></i>
                                Broadcast Global In-game
                            </h3>
                            <p class="text-muted small mb-3">
                                Pancarkan pengumuman resmi langsung ke seluruh pemain yang online di server Minecraft.
                            </p>
                            <form id="formAdminBroadcast">
                                @csrf
                                <label for="broadcastMessageInput" class="visually-hidden">Pesan pengumuman in-game</label>
                                <div class="input-group">
                                    <input type="text" id="broadcastMessageInput" class="form-control" placeholder="Tulis pengumuman resmi server..." maxlength="250" required>
                                    <button class="btn btn-primary" type="submit" id="btnSubmitBroadcast">
                                        <i class="bi bi-send-fill me-1" aria-hidden="true"></i> Kirim
                                    </button>
                                </div>
                            </form>
                        </div>
                        <div id="broadcastFeedback" class="small mt-2 d-none" role="status" aria-live="polite"></div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <!-- =========================================================================
         HOST & BACKEND HEALTH DECK
         ========================================================================= -->
    @php
        $phpVersion = PHP_VERSION;
        $osInfo = php_uname('s') . ' ' . php_uname('r');
        $memUsageMb = round(memory_get_usage(true) / 1024 / 1024, 1);
        $diskFreeGb = function_exists('disk_free_space') ? round(@disk_free_space(base_path()) / 1024 / 1024 / 1024, 1) : null;
        $diskTotalGb = function_exists('disk_total_space') ? round(@disk_total_space(base_path()) / 1024 / 1024 / 1024, 1) : null;
        $diskPercent = ($diskFreeGb && $diskTotalGb && $diskTotalGb > 0) ? round((($diskTotalGb - $diskFreeGb) / $diskTotalGb) * 100) : null;
        $dbDriver = config('database.default', 'mysql');
        $dbConnected = true;
        try {
            \DB::connection()->getPdo();
        } catch (\Throwable $e) {
            $dbConnected = false;
        }
        $pendingDeliveries = 0;
        if (\Illuminate\Support\Facades\Schema::hasTable('apexsions_pending_deliveries')) {
            $pendingDeliveries = \Illuminate\Support\Facades\DB::table('apexsions_pending_deliveries')->where('status', 'PENDING')->count();
        }
    @endphp

    <div class="row g-3 mb-4">
        <div class="col-sm-6 col-xl-3">
            <div class="card h-100 mb-0">
                <div class="card-body">
                    <div class="d-flex justify-content-between align-items-center mb-2">
                        <span class="apx-gauge-label">Platform Runtime</span>
                        <i class="bi bi-terminal-fill text-warning" aria-hidden="true"></i>
                    </div>
                    <div class="fs-4 apx-gauge-val mb-1">PHP {{ $phpVersion }}</div>
                    <small class="text-muted text-truncate d-block" title="{{ $osInfo }}">
                        <i class="bi bi-hdd me-1" aria-hidden="true"></i>{{ $osInfo }}
                    </small>
                </div>
            </div>
        </div>

        <div class="col-sm-6 col-xl-3">
            <div class="card h-100 mb-0">
                <div class="card-body">
                    <div class="d-flex justify-content-between align-items-center mb-2">
                        <span class="apx-gauge-label">Host Disk &amp; RAM</span>
                        <i class="bi bi-pie-chart-fill text-info" aria-hidden="true"></i>
                    </div>
                    <div class="d-flex align-items-baseline gap-2 mb-1">
                        <span class="fs-4 apx-gauge-val">{{ $diskPercent !== null ? $diskPercent . '%' : 'N/A' }}</span>
                        <small class="text-muted">Storage Used</small>
                    </div>
                    @if($diskPercent !== null)
                        <div class="progress apx-progress-thin mb-1">
                            <div class="progress-bar {{ $diskPercent > 85 ? 'bg-danger' : ($diskPercent > 70 ? 'bg-warning' : 'bg-info') }}" style="width: {{ $diskPercent }}%;"></div>
                        </div>
                        <small class="text-muted d-block">Free {{ $diskFreeGb }} / {{ $diskTotalGb }} GB &middot; RAM {{ $memUsageMb }} MB</small>
                    @else
                        <small class="text-muted d-block">RAM Allocated: {{ $memUsageMb }} MB</small>
                    @endif
                </div>
            </div>
        </div>

        <div class="col-sm-6 col-xl-3">
            <div class="card h-100 mb-0">
                <div class="card-body">
                    <div class="d-flex justify-content-between align-items-center mb-2">
                        <span class="apx-gauge-label">Database Health</span>
                        <i class="bi bi-database-fill text-success" aria-hidden="true"></i>
                    </div>
                    <div class="d-flex align-items-center gap-2 mb-2">
                        <span class="badge {{ $dbConnected ? 'bg-success' : 'bg-danger' }}">
                            {{ $dbConnected ? 'CONNECTED' : 'DISCONNECTED' }}
                        </span>
                        <span class="text-muted small apx-mono text-uppercase">{{ $dbDriver }}</span>
                    </div>
                    <small class="text-muted d-block">Koneksi PDO aktif &amp; stabil</small>
                </div>
            </div>
        </div>

        <div class="col-sm-6 col-xl-3">
            <div class="card h-100 mb-0">
                <div class="card-body">
                    <div class="d-flex justify-content-between align-items-center mb-2">
                        <span class="apx-gauge-label">WebBridge Queue</span>
                        <i class="bi bi-arrow-repeat text-warning" aria-hidden="true"></i>
                    </div>
                    <div class="d-flex align-items-baseline gap-2 mb-1">
                        <span class="fs-4 apx-gauge-val">{{ $pendingDeliveries }}</span>
                        <small class="text-muted">Pending Sync</small>
                    </div>
                    <small class="text-muted d-block">
                        @if($pendingDeliveries === 0)
                            <i class="bi bi-check2-circle text-success me-1" aria-hidden="true"></i>Semua antrean sinkron
                        @else
                            <i class="bi bi-clock-history text-warning me-1" aria-hidden="true"></i>Menunggu eksekusi server
                        @endif
                    </small>
                </div>
            </div>
        </div>
    </div>

    <!-- Platform Overview KPI Row -->
    <div class="row g-3 mb-4">
        <div class="col-sm-6 col-xl-3">
            <div class="card h-100 mb-0">
                <div class="card-body">
                    <div class="d-flex justify-content-between align-items-start mb-2">
                        <span class="apx-gauge-label">{{ trans('admin.dashboard.users') }}</span>
                        <div class="stat"><i class="bi bi-people" aria-hidden="true"></i></div>
                    </div>
                    <div class="fs-2 apx-kpi-num">{{ number_format($userCount) }}</div>
                </div>
            </div>
        </div>

        <div class="col-sm-6 col-xl-3">
            <div class="card h-100 mb-0">
                <div class="card-body">
                    <div class="d-flex justify-content-between align-items-start mb-2">
                        <span class="apx-gauge-label">{{ trans('admin.dashboard.posts') }}</span>
                        <div class="stat"><i class="bi bi-newspaper" aria-hidden="true"></i></div>
                    </div>
                    <div class="fs-2 apx-kpi-num">{{ number_format($postCount) }}</div>
                </div>
            </div>
        </div>

        <div class="col-sm-6 col-xl-3">
            <div class="card h-100 mb-0">
                <div class="card-body">
                    <div class="d-flex justify-content-between align-items-start mb-2">
                        <span class="apx-gauge-label">{{ trans('admin.dashboard.pages') }}</span>
                        <div class="stat"><i class="bi bi-file-earmark" aria-hidden="true"></i></div>
                    </div>
                    <div class="fs-2 apx-kpi-num">{{ number_format($pageCount) }}</div>
                </div>
            </div>
        </div>

        <div class="col-sm-6 col-xl-3">
            <div class="card h-100 mb-0">
                <div class="card-body">
                    <div class="d-flex justify-content-between align-items-start mb-2">
                        <span class="apx-gauge-label">{{ trans('admin.dashboard.images') }}</span>
                        <div class="stat"><i class="bi bi-image" aria-hidden="true"></i></div>
                    </div>
                    <div class="fs-2 apx-kpi-num">{{ number_format($imageCount) }}</div>
                </div>
            </div>
        </div>

        @foreach($cards ?? [] as $card)
            <div class="col-sm-6 col-xl-3">
                <div class="card h-100 mb-0">
                    <div class="card-body">
                        <div class="d-flex justify-content-between align-items-start mb-2">
                            <span class="apx-gauge-label">{{ $card['name'] }}</span>
                            <div class="stat"><i class="{{ $card['icon'] }}" aria-hidden="true"></i></div>
                        </div>
                        <div class="fs-2 apx-kpi-num">{{ $card['value'] }}</div>
                    </div>
                </div>
            </div>
        @endforeach
    </div>

    <!-- Analytics Charts Row -->
    <div class="row g-3">
        <div class="col-xl-8 col-lg-7">
            <div class="card flex-fill w-100 h-100 mb-0">
                <div class="card-header d-flex flex-wrap align-items-center justify-content-between gap-2">
                    <h2 class="card-title mb-0">{{ trans('admin.dashboard.recent_users') }}</h2>
                    <ul class="nav nav-pills flex-nowrap gap-1" id="pills-tab" role="tablist">
                        <li class="nav-item" role="presentation">
                            <a class="nav-link active py-1 px-3 text-nowrap" id="monthlyChartTab" data-bs-toggle="pill" href="#monthlyChart" role="tab" aria-controls="monthlyChart" aria-selected="true">
                                {{ trans('messages.range.months') }}
                            </a>
                        </li>
                        <li class="nav-item" role="presentation">
                            <a class="nav-link py-1 px-3 text-nowrap" id="dailyChartTab" data-bs-toggle="pill" href="#dailyChart" role="tab" aria-controls="dailyChart" aria-selected="false">
                                {{ trans('messages.range.days') }}
                            </a>
                        </li>
                    </ul>
                </div>
                <div class="card-body">
                    <div class="tab-content">
                        <div class="tab-pane fade show active" id="monthlyChart" role="tabpanel" aria-labelledby="monthlyChartTab">
                            <div class="chart">
                                <canvas id="newUsersPerMonthsChart"></canvas>
                            </div>
                        </div>
                        <div class="tab-pane fade" id="dailyChart" role="tabpanel" aria-labelledby="dailyChartTab">
                            <div class="chart">
                                <canvas id="newUsersPerDaysChart"></canvas>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <div class="col-xl-4 col-lg-5">
            <div class="card h-100 mb-0">
                <div class="card-header">
                    <h2 class="card-title mb-0">{{ trans('admin.dashboard.active_users') }}</h2>
                </div>
                <div class="card-body">
                    <div class="chart-pie pt-2 pb-2">
                        <canvas id="activeUsersChart"></canvas>
                    </div>
                    <div class="mt-3 text-center small text-muted d-flex flex-wrap justify-content-center gap-2">
                        <span>
                            <i class="bi bi-circle-fill" style="color: #3B82F6;" aria-hidden="true"></i> {{ now()->subDay()->longAbsoluteDiffForHumans() }}
                        </span>
                        <span>
                            <i class="bi bi-circle-fill" style="color: #22C55E;" aria-hidden="true"></i> {{ now()->subWeek()->longAbsoluteDiffForHumans() }}
                        </span>
                        <span>
                            <i class="bi bi-circle-fill" style="color: #0EA5E9;" aria-hidden="true"></i> {{ now()->subMonth()->longAbsoluteDiffForHumans() }}
                        </span>
                        <span>
                            <i class="bi bi-circle-fill" style="color: #F59E0B;" aria-hidden="true"></i> + {{ now()->subMonth()->longAbsoluteDiffForHumans() }}
                        </span>
                    </div>
                </div>
            </div>
        </div>
    </div>
@endsection

@push('footer-scripts')
    <script src="{{ asset('vendor/chart.js/chart.umd.js') }}"></script>
    <script src="{{ asset('admin/js/charts.js') }}"></script>
    <script>
        createLineChart('newUsersPerMonthsChart', @json($newUsersPerMonths), '{{ trans('admin.dashboard.recent_users') }}');
        createLineChart('newUsersPerDaysChart', @json($newUsersPerDays), '{{ trans('admin.dashboard.recent_users') }}');
        createPieChart('activeUsersChart', @json($activeUsers));
    </script>

    @if(! $secure)
        <script>
            if (window.location.protocol === 'https:') {
                document.getElementById('notHttpsAlert')?.classList.add('d-none');
                document.getElementById('proxyAlert')?.classList.remove('d-none');
            }
        </script>
    @endif

    <script>
        (function() {
            const escHtml = (str) => String(str ?? '')
                .replace(/&/g, '&amp;')
                .replace(/</g, '&lt;')
                .replace(/>/g, '&gt;')
                .replace(/"/g, '&quot;')
                .replace(/'/g, '&#39;');

            function formatUptime(seconds) {
                if (!seconds || seconds <= 0) return 'Uptime: --';
                const d = Math.floor(seconds / 86400);
                const h = Math.floor((seconds % 86400) / 3600);
                const m = Math.floor((seconds % 3600) / 60);
                const s = seconds % 60;
                if (d > 0) return `Uptime: ${d}h ${h}j ${m}m`;
                if (h > 0) return `Uptime: ${h}j ${m}m ${s}d`;
                return `Uptime: ${m}m ${s}d`;
            }

            async function fetchTelemetry() {
                const refreshIcon = document.getElementById('refreshIcon');
                if (refreshIcon) refreshIcon.classList.add('spin-animation');

                try {
                    const res = await fetch('{{ url('/api/apexsions-bridge/status') }}', {
                        headers: { 'Accept': 'application/json' }
                    });
                    if (!res.ok) throw new Error('Status HTTP ' + res.status);
                    const data = await res.json();

                    const isOnline = data.online === true;

                    const statusBadge = document.getElementById('realmLiveStatusBadge');
                    const statusText = document.getElementById('realmLiveStatusText');
                    if (statusBadge && statusText) {
                        statusBadge.className = isOnline ? 'badge bg-success px-3 py-2' : 'badge bg-danger px-3 py-2';
                        statusText.textContent = isOnline ? 'REALM ONLINE' : 'SERVER OFFLINE';
                    }

                    const uptimeText = document.getElementById('realmLiveUptimeText');
                    if (uptimeText) {
                        uptimeText.textContent = isOnline ? formatUptime(data.uptime_seconds) : 'Uptime: Offline';
                    }

                    const tps = typeof data.tps === 'number' ? data.tps : 20.0;
                    const gaugeTps = document.getElementById('gaugeTps');
                    const gaugeTpsBar = document.getElementById('gaugeTpsBar');
                    const gaugeTpsLabel = document.getElementById('gaugeTpsLabel');
                    if (gaugeTps) gaugeTps.textContent = isOnline ? tps.toFixed(1) : '0.0';
                    if (gaugeTpsBar) {
                        const pct = isOnline ? Math.min(100, Math.round((tps / 20.0) * 100)) : 0;
                        gaugeTpsBar.style.width = pct + '%';
                        gaugeTpsBar.className = tps >= 19.5 ? 'progress-bar bg-success' : (tps >= 17.0 ? 'progress-bar bg-warning' : 'progress-bar bg-danger');
                    }
                    if (gaugeTpsLabel) {
                        const stability = isOnline ? Math.min(100, Math.round((tps / 20.0) * 100)) : 0;
                        gaugeTpsLabel.textContent = isOnline ? `Stabilitas Engine: ${stability}% (Target: 20.0)` : 'Server offline / tidak terhubung';
                    }

                    const ramUsed = data.ram_used_mb || 0;
                    const ramMax = data.ram_max_mb || 1;
                    const gaugeRam = document.getElementById('gaugeRam');
                    const gaugeRamBar = document.getElementById('gaugeRamBar');
                    const gaugeRamLabel = document.getElementById('gaugeRamLabel');
                    if (gaugeRam) gaugeRam.textContent = `${ramUsed} MB`;
                    if (gaugeRamBar && ramMax > 0) {
                        const ramPct = Math.min(100, Math.round((ramUsed / ramMax) * 100));
                        gaugeRamBar.style.width = (isOnline ? ramPct : 0) + '%';
                    }
                    if (gaugeRamLabel) {
                        gaugeRamLabel.textContent = isOnline && ramMax > 1 ? `Batas: ${ramMax} MB (Sisa: ${data.free_ram_mb || 0} MB)` : 'Batas Alokasi: --';
                    }

                    const gaugeChunks = document.getElementById('gaugeChunks');
                    const gaugeEntitiesLabel = document.getElementById('gaugeEntitiesLabel');
                    if (gaugeChunks) gaugeChunks.textContent = isOnline ? (data.loaded_chunks || 0) : '0';
                    if (gaugeEntitiesLabel) {
                        gaugeEntitiesLabel.textContent = isOnline ? `Entitas Aktif: ${data.entities || 0} entitas` : 'Entitas Aktif: 0 entitas';
                    }

                    const count = data.players || 0;
                    const maxP = data.max_players || 500;
                    const gaugePlayers = document.getElementById('gaugePlayers');
                    const gaugePlayersBar = document.getElementById('gaugePlayersBar');
                    if (gaugePlayers) gaugePlayers.innerHTML = `${count} <span class="fs-6 text-muted">/ ${maxP}</span>`;
                    if (gaugePlayersBar) {
                        const pPct = Math.min(100, Math.round((count / maxP) * 100));
                        gaugePlayersBar.style.width = pPct + '%';
                    }

                    const rosterContainer = document.getElementById('onlinePlayersContainer');
                    const rosterCountBadge = document.getElementById('rosterCountBadge');
                    if (rosterCountBadge) rosterCountBadge.textContent = `${count} Pemain`;

                    if (rosterContainer) {
                        const list = data.player_list || [];
                        if (list.length === 0) {
                            rosterContainer.innerHTML = '<div class="py-2 text-center text-muted w-100 small"><i class="bi bi-moon-stars me-1"></i> Belum ada pemain yang online saat ini.</div>';
                        } else {
                            rosterContainer.innerHTML = list.map(p => {
                                const name = typeof p === 'string' ? p : (p.name || 'Player');
                                const uuid = typeof p === 'object' && p.uuid ? p.uuid : '';
                                const ping = typeof p === 'object' && p.ping !== undefined ? p.ping : null;
                                const profileUrl = uuid ? `{{ url('/player') }}/${encodeURIComponent(uuid)}` : '#';
                                return `
                                    <a href="${profileUrl}" class="d-inline-flex align-items-center gap-2 px-3 py-1 apx-roster-pill">
                                        <img src="https://mc-heads.net/avatar/${encodeURIComponent(name)}/22" alt="${escHtml(name)}" class="rounded" width="22" height="22">
                                        <span class="fw-bold small">${escHtml(name)}</span>
                                        ${ping !== null ? `<span class="badge ${ping < 80 ? 'bg-success' : (ping < 180 ? 'bg-warning' : 'bg-danger')}" style="font-size: 0.65rem; padding: 2px 5px;">${Number(ping)}ms</span>` : ''}
                                    </a>
                                `;
                            }).join('');
                        }
                    }

                } catch (e) {
                    console.warn('[Telemetry] Error fetching status:', e);
                } finally {
                    if (refreshIcon) {
                        setTimeout(() => refreshIcon.classList.remove('spin-animation'), 600);
                    }
                }
            }

            const btnRefresh = document.getElementById('btnRefreshTelemetry');
            if (btnRefresh) {
                btnRefresh.addEventListener('click', () => fetchTelemetry());
            }

            const formBroadcast = document.getElementById('formAdminBroadcast');
            if (formBroadcast) {
                formBroadcast.addEventListener('submit', async function(e) {
                    e.preventDefault();
                    const input = document.getElementById('broadcastMessageInput');
                    const btnSubmit = document.getElementById('btnSubmitBroadcast');
                    const feedback = document.getElementById('broadcastFeedback');
                    const msg = input ? input.value.trim() : '';

                    if (!msg) return;

                    btnSubmit.disabled = true;
                    btnSubmit.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span> Mengirim...';
                    feedback.className = 'small mt-2 d-none';

                    try {
                        const token = document.querySelector('meta[name="csrf-token"]')?.getAttribute('content');
                        const res = await fetch('{{ url('/admin/apexsions/broadcast') }}', {
                            method: 'POST',
                            headers: {
                                'Content-Type': 'application/json',
                                'Accept': 'application/json',
                                'X-CSRF-TOKEN': token
                            },
                            body: JSON.stringify({ message: msg })
                        });

                        const data = await res.json();
                        if (!res.ok) throw new Error(data.message || 'Gagal mengirim pengumuman.');

                        feedback.className = 'small mt-2 alert alert-success py-1 px-2 mb-0';
                        feedback.innerHTML = '<i class="bi bi-check-circle-fill me-1"></i> Pengumuman berhasil dipancarkan ke server Minecraft.';
                        input.value = '';
                        setTimeout(() => feedback.classList.add('d-none'), 5000);
                    } catch (err) {
                        feedback.className = 'small mt-2 alert alert-danger py-1 px-2 mb-0';
                        feedback.innerHTML = '<i class="bi bi-exclamation-octagon-fill me-1"></i> ' + escHtml(err.message);
                    } finally {
                        btnSubmit.disabled = false;
                        btnSubmit.innerHTML = '<i class="bi bi-send-fill me-1"></i> Kirim';
                    }
                });
            }

            fetchTelemetry();
            setInterval(fetchTelemetry, 15000);
        })();
    </script>
    <style>
        .spin-animation { animation: apxSpin 0.8s linear infinite; }
        @keyframes apxSpin { 100% { transform: rotate(360deg); } }
    </style>
@endpush
