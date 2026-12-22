@extends('layouts.app')

@section('title', 'Codex Memancing 3D | Apexsions')

@section('content')
    <header class="apx-page-head">
        <div>
            <h1 data-i18n="fg_title">Codex Memancing 3D</h1>
            <p data-i18n="fg_desc">Panduan visual ringkas untuk 48 spesies ikan 3D (Air, Lava & Void), 15 joran, 4 mode minigame, Skill Entropy, Augment, Gear Nelayan, dan Totem.</p>
        </div>
        <a href="{{ route('apexsions-bridge.leaderboard') }}" class="apx-btn apx-btn-outline">
            <i class="bi bi-trophy" aria-hidden="true"></i>
            <span data-i18n="fg_btn_lb">Papan Peringkat</span>
        </a>
    </header>

    {{-- 4-Step Beginner Onboarding Flow --}}
    <section class="row g-3 mb-4" aria-label="Alur Pemula">
        <div class="col-6 col-lg-3">
            <div class="apx-panel p-3 h-100">
                <div class="small fw-bold text-gold mb-1" data-i18n="fg_step1_tag">LANGKAH 1/4</div>
                <div class="fw-bold text-main mb-1" data-i18n="fg_step1_t">Ambil Joran & Ke Kolam</div>
                <div class="small text-muted" data-i18n="fg_step1_d">Beli joran pertama di <code>/fish shop</code> lalu teleport ke kolam lewat <code>/fishingarea</code>.</div>
            </div>
        </div>
        <div class="col-6 col-lg-3">
            <div class="apx-panel p-3 h-100">
                <div class="small fw-bold text-info mb-1" data-i18n="fg_step2_tag">LANGKAH 2/4</div>
                <div class="fw-bold text-main mb-1" data-i18n="fg_step2_t">Lempar & Main Minigame</div>
                <div class="small text-muted" data-i18n="fg_step2_d">Tunggu cipratan air/lava/void lalu selesaikan 1 dari 4 minigame pixel-art (atau <code>/autofish</code>).</div>
            </div>
        </div>
        <div class="col-6 col-lg-3">
            <div class="apx-panel p-3 h-100">
                <div class="small fw-bold" style="color:#c084fc;" data-i18n="fg_step3_tag">LANGKAH 3/4</div>
                <div class="fw-bold text-main mb-1" data-i18n="fg_step3_t">Jual atau Panen Entropy</div>
                <div class="small text-muted" data-i18n="fg_step3_d">Tukar ikan menjadi Rupiah di <code>/fish sell</code> atau potong menjadi Entropy di <code>/fish gut</code>.</div>
            </div>
        </div>
        <div class="col-6 col-lg-3">
            <div class="apx-panel p-3 h-100">
                <div class="small fw-bold text-success mb-1" data-i18n="fg_step4_tag">LANGKAH 4/4</div>
                <div class="fw-bold text-main mb-1" data-i18n="fg_step4_t">Upgrade & Endgame</div>
                <div class="small text-muted" data-i18n="fg_step4_d">Naikkan 6 skill (<code>/fish skills</code>), pasang Augment, bangun Totem & kejar ikan <code>Primadona 1.5x</code>.</div>
            </div>
        </div>
    </section>

    {{-- 4 Minigame Modes --}}
    <section class="apx-panel p-4 mb-4">
        <h2 class="h5 fw-bold text-main mb-3" data-i18n="fg_mg_title">4 Mode Minigame Pixel-Art</h2>
        <div class="row g-3">
            <div class="col-12 col-md-6 col-xl-3">
                <div class="p-3 rounded h-100" style="background: rgba(56,189,248,0.08); border: 1px solid rgba(56,189,248,0.28);">
                    <div class="fw-bold text-info mb-1">1. Bar Balance</div>
                    <p class="small text-muted mb-0" data-i18n="fg_mg_1">Klik/tahan agar ikon ikan tetap berada di dalam kotak biru sampai bilah progres penuh.</p>
                </div>
            </div>
            <div class="col-12 col-md-6 col-xl-3">
                <div class="p-3 rounded h-100" style="background: rgba(248,113,113,0.08); border: 1px solid rgba(248,113,113,0.28);">
                    <div class="fw-bold text-danger mb-1">2. Reel Tension</div>
                    <p class="small text-muted mb-0" data-i18n="fg_mg_2">Tarik saat tali hijau, lepas saat memerah supaya senar tidak putus.</p>
                </div>
            </div>
            <div class="col-12 col-md-6 col-xl-3">
                <div class="p-3 rounded h-100" style="background: rgba(74,222,128,0.08); border: 1px solid rgba(74,222,128,0.28);">
                    <div class="fw-bold text-success mb-1">3. Timing Zone</div>
                    <p class="small text-muted mb-0" data-i18n="fg_mg_3">Klik kanan tepat ketika jarum penunjuk melintasi area hijau/emas.</p>
                </div>
            </div>
            <div class="col-12 col-md-6 col-xl-3">
                <div class="p-3 rounded h-100" style="background: rgba(192,132,252,0.08); border: 1px solid rgba(192,132,252,0.28);">
                    <div class="fw-bold mb-1" style="color:#c084fc;">4. Direction Dance</div>
                    <p class="small text-muted mb-0" data-i18n="fg_mg_4">Ikuti urutan tombol arah <code>W A S D</code> yang muncul di atas hotbar (khusus Lava/Void).</p>
                </div>
            </div>
        </div>
    </section>

    {{-- Filterable 48 3D Fish Codex --}}
    <section class="apx-panel p-4 mb-4">
        <div class="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
            <div>
                <h2 class="h5 fw-bold text-main mb-0" data-i18n="fg_fish_title">Katalog 48 Ikan 3D</h2>
                <div class="small text-muted" id="apx-fish-count">48 / 48 spesies ditampilkan</div>
            </div>
            <div class="d-flex flex-wrap gap-2">
                <button type="button" class="apx-btn apx-btn-sm apx-fish-env active" data-env="ALL" data-i18n="fg_env_all">Semua (48)</button>
                <button type="button" class="apx-btn apx-btn-sm apx-btn-outline apx-fish-env" data-env="WATER">Air (36)</button>
                <button type="button" class="apx-btn apx-btn-sm apx-btn-outline apx-fish-env" data-env="LAVA">Lava (6)</button>
                <button type="button" class="apx-btn apx-btn-sm apx-btn-outline apx-fish-env" data-env="VOID">Void (6)</button>
            </div>
        </div>

        <div class="row g-2 mb-3">
            <div class="col-12 col-md-7">
                <input type="search" id="apx-fish-search" class="form-control form-control-sm" placeholder="Cari nama ikan atau ID..." data-i18n-placeholder="fg_search_ph">
            </div>
            <div class="col-12 col-md-5">
                <select id="apx-fish-rarity" class="form-select form-select-sm" aria-label="Filter Rarity">
                    <option value="ALL">Semua Rarity</option>
                    <option value="COMMON">Common</option>
                    <option value="UNCOMMON">Uncommon</option>
                    <option value="RARE">Rare</option>
                    <option value="EPIC">Epic</option>
                    <option value="LEGENDARY">Legendary</option>
                    <option value="SECRET">Secret</option>
                </select>
            </div>
        </div>

        <div class="table-responsive">
            <table class="table table-sm align-middle mb-0" id="apx-fish-table">
                <thead>
                    <tr class="text-muted small">
                        <th>Spesies</th>
                        <th>Perairan</th>
                        <th>Rarity</th>
                        <th class="text-end">Rentang Bobot</th>
                        <th class="text-end">Harga Dasar</th>
                        <th class="text-center">Waktu</th>
                    </tr>
                </thead>
                <tbody>
                    @foreach($fishes as $f)
                        @php
                            $rColor = match($f['rarity']) {
                                'UNCOMMON' => '#4ade80',
                                'RARE' => '#38bdf8',
                                'EPIC' => '#c084fc',
                                'LEGENDARY' => '#facc15',
                                'SECRET' => '#f43f5e',
                                default => '#cbd5e1',
                            };
                            $eLabel = match($f['env']) {
                                'LAVA' => 'Lava',
                                'VOID' => 'Void',
                                default => 'Air',
                            };
                        @endphp
                        <tr data-env="{{ $f['env'] }}" data-rarity="{{ $f['rarity'] }}" data-search="{{ strtolower($f['name'] . ' ' . $f['id']) }}">
                            <td class="fw-bold text-main">{{ $f['name'] }} <span class="text-muted small fw-normal">(#{{ $f['cmd'] }})</span></td>
                            <td><span class="badge bg-secondary-subtle text-main">{{ $eLabel }}</span></td>
                            <td><span class="fw-bold small" style="color: {{ $rColor }};">{{ $f['rarity'] }}</span></td>
                            <td class="text-end apx-mono small text-muted">{{ $f['wmin'] }}–{{ $f['wmax'] }} kg</td>
                            <td class="text-end apx-mono fw-bold text-gold">Rp {{ number_format($f['price'], 0, ',', '.') }}</td>
                            <td class="text-center small text-muted">{{ $f['time'] === 'NIGHT' ? 'Malam' : 'Bebas' }}</td>
                        </tr>
                    @endforeach
                </tbody>
            </table>
        </div>
    </section>

    {{-- Rods, Skills, Augments & Endgame Totem --}}
    <div class="row g-4 mb-4">
        <div class="col-12 col-xl-7">
            <section class="apx-panel p-4 h-100">
                <h2 class="h5 fw-bold text-main mb-3" data-i18n="fg_rods_title">15 Joran 3D Resmi (/fish shop)</h2>
                <div class="table-responsive">
                    <table class="table table-sm align-middle mb-0">
                        <thead>
                            <tr class="text-muted small">
                                <th>Joran</th>
                                <th class="text-center">Lv</th>
                                <th class="text-end">Luck</th>
                                <th class="text-end">Bobot</th>
                                <th class="text-end">Harga</th>
                                <th>Mode</th>
                            </tr>
                        </thead>
                        <tbody>
                            @foreach($rods as $r)
                                <tr>
                                    <td class="fw-bold text-main">{{ $r['name'] }}</td>
                                    <td class="text-center apx-mono small">{{ $r['lvl'] }}</td>
                                    <td class="text-end apx-mono small text-success">+{{ $r['luck'] }}%</td>
                                    <td class="text-end apx-mono small text-info">+{{ $r['weight'] }}%</td>
                                    <td class="text-end apx-mono small text-gold">Rp {{ number_format($r['rp'], 0, ',', '.') }}</td>
                                    <td class="small text-muted">{{ $r['mode'] === 'NATIVE' ? 'Auto' : ($r['mode'] === 'MANUAL_ONLY' ? 'Manual' : 'Hybrid') }}</td>
                                </tr>
                            @endforeach
                        </tbody>
                    </table>
                </div>
            </section>
        </div>
        <div class="col-12 col-xl-5">
            <section class="apx-panel p-4 mb-4">
                <h2 class="h5 fw-bold text-main mb-3" data-i18n="fg_totem_title">Resep Fishing Totem (3 Blok)</h2>
                <div class="d-flex flex-column align-items-center gap-1 p-3 rounded mb-2" style="background: rgba(15,23,42,0.45); border: 1px solid var(--apx-border);">
                    <div class="px-3 py-2 rounded fw-bold small text-center" style="width:260px; background:#0ea5e9; color:#0b1220;">ATAS · Lantern / Soul Lantern / Beacon</div>
                    <div class="px-3 py-2 rounded fw-bold small text-center" style="width:260px; background:#0f766e; color:#f8fafc;">TENGAH · Prismarine / Sea Lantern</div>
                    <div class="px-3 py-2 rounded fw-bold small text-center" style="width:260px; background:#ca8a04; color:#0b1220;">BAWAH · Gold / Diamond Block</div>
                </div>
                <p class="small text-muted mb-0" data-i18n="fg_totem_desc">Tumpuk 3 blok vertikal dekat kolam, lalu <strong>Shift + Klik Kanan</strong> memakai pancingan untuk aura Luck & Bobot 15 menit (radius 16 blok).</p>
            </section>

            <section class="apx-panel p-4">
                <h2 class="h5 fw-bold text-main mb-2" data-i18n="fg_gear_title">Gear & Set Armor Nelayan (/fish gear)</h2>
                <ul class="small text-muted ps-3 mb-0">
                    <li><strong>Fishfinder Radar (CMP 2201):</strong> Pindai bioma, Spot Chum, Totem, Surge & ikan Primadona 1.5x.</li>
                    <li><strong>Perangkap Ikan (BRR 2202):</strong> Taruh di Air/Lava untuk tangkapan pasif 0-lag (<code>/fish trap</code>).</li>
                    <li><strong>2 pcs Angler:</strong> +8% Luck, +5% Bobot</li>
                    <li><strong>3 pcs Angler:</strong> +15% Luck, +10% Bobot, +10% Entropy</li>
                    <li><strong>4 pcs Angler:</strong> +25% Luck, +18% Bobot, +20% Entropy, +15% XP</li>
                </ul>
            </section>
        </div>
    </div>

    <div class="row g-4">
        <div class="col-12 col-lg-6">
            <section class="apx-panel p-4 h-100">
                <h2 class="h5 fw-bold text-main mb-3" data-i18n="fg_skills_title">6 Skill Pasif Entropy (/fish skills)</h2>
                <div class="d-flex flex-column gap-2">
                    @foreach($skills as $s)
                        <div class="d-flex justify-content-between align-items-start gap-2 pb-2 border-bottom" style="border-color: var(--apx-border) !important;">
                            <div>
                                <div class="fw-bold text-main small">{{ $s['name'] }}</div>
                                <div class="small text-muted">{{ $s['desc'] }}</div>
                            </div>
                            <span class="badge bg-primary-subtle text-info text-nowrap">{{ $s['effect'] }}</span>
                        </div>
                    @endforeach
                </div>
            </section>
        </div>
        <div class="col-12 col-lg-6">
            <section class="apx-panel p-4 h-100">
                <h2 class="h5 fw-bold text-main mb-3" data-i18n="fg_aug_title">10 Batu Augment Joran (/fish augment)</h2>
                <p class="small text-muted mb-2">Pasang hingga <strong>3 batu unik</strong> pada setiap joran menggunakan Entropy.</p>
                <div class="row g-2">
                    @foreach($augments as $a)
                        <div class="col-12 col-sm-6">
                            <div class="p-2 rounded h-100" style="border: 1px solid var(--apx-border);">
                                <div class="fw-bold text-main small">{{ $a['name'] }} <span class="text-muted fw-normal">({{ $a['cost'] }} Ent)</span></div>
                                <div class="small text-muted">{{ $a['effect'] }}</div>
                            </div>
                        </div>
                    @endforeach
                </div>
            </section>
        </div>
    </div>

    <script>
        (() => {
            let envFilter = 'ALL';
            const rows = Array.from(document.querySelectorAll('#apx-fish-table tbody tr'));
            const searchEl = document.getElementById('apx-fish-search');
            const rarityEl = document.getElementById('apx-fish-rarity');
            const countEl = document.getElementById('apx-fish-count');
            const envBtns = Array.from(document.querySelectorAll('.apx-fish-env'));

            function applyFilters() {
                const q = (searchEl?.value || '').trim().toLowerCase();
                const rar = rarityEl?.value || 'ALL';
                let visible = 0;
                for (const row of rows) {
                    const matchEnv = envFilter === 'ALL' || row.dataset.env === envFilter;
                    const matchRar = rar === 'ALL' || row.dataset.rarity === rar;
                    const matchQ = !q || (row.dataset.search || '').includes(q);
                    const show = matchEnv && matchRar && matchQ;
                    row.style.display = show ? '' : 'none';
                    if (show) visible++;
                }
                if (countEl) {
                    countEl.textContent = `${visible} / ${rows.length} spesies ditampilkan`;
                }
            }

            for (const btn of envBtns) {
                btn.addEventListener('click', () => {
                    envFilter = btn.dataset.env || 'ALL';
                    for (const b of envBtns) {
                        const active = b === btn;
                        b.classList.toggle('active', active);
                        b.classList.toggle('apx-btn-outline', !active);
                    }
                    applyFilters();
                });
            }
            searchEl?.addEventListener('input', applyFilters);
            rarityEl?.addEventListener('change', applyFilters);
        })();
    </script>
@endsection
