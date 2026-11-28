@extends('layouts.app')

@section('title', 'Webstore Apexsions | Rank, Diamond & BattlePass Minecraft')
@section('description', 'Beli Rank, Diamond, BattlePass, dan berbagai item premium untuk mendukung perjalananmu di server Minecraft Apexsions.')

@push('scripts')
    <script>
        (function() {
            function initIndexModals() {
                document.querySelectorAll('[data-package-url]').forEach(function (el) {
                    if (el.dataset.boundClick) return;
                    el.dataset.boundClick = 'true';
                    el.addEventListener('click', function (ev) {
                        ev.preventDefault();
                        const url = el.getAttribute('data-package-url');
                        if (!url) return;

                        if (typeof axios !== 'undefined') {
                            axios.get(url).then(function (response) {
                                const itemModal = document.getElementById('itemModal');
                                if (itemModal) {
                                    itemModal.innerHTML = response.data;
                                    if (typeof bootstrap !== 'undefined') {
                                        bootstrap.Modal.getOrCreateInstance(itemModal).show();
                                    }
                                }
                            }).catch(function (error) {
                                if (typeof createAlert === 'function') {
                                    createAlert('danger', error, true);
                                } else {
                                    alert('Gagal memuat rincian paket: ' + error);
                                }
                            });
                        }
                    });
                });
            }

            if (document.readyState === 'loading') {
                document.addEventListener('DOMContentLoaded', initIndexModals);
            } else {
                initIndexModals();
            }
        })();
    </script>
@endpush

@section('content')
    <header class="apx-front-page-heading">
        <h1 data-i18n="shop_index_title">Toko Apexsions</h1>
        <p data-i18n="shop_index_sub">Rank donatur, Battle Pass, koin, dan booster.</p>
    </header>

    @php
        $founderAdmins = config('services.whatsapp.admins', []);
    @endphp
    <div class="apx-front-store-support">
        <span><i class="bi bi-whatsapp" aria-hidden="true"></i> <span data-i18n="shop_order_whatsapp">Pesan via WhatsApp</span></span>
        <div>
            @foreach($founderAdmins as $admin)
                @php
                    $phone = preg_replace('/[^0-9]/', '', $admin['number']);
                @endphp
                <a href="https://wa.me/{{ $phone }}?text={{ rawurlencode('Halo ' . $admin['name'] . ', saya ingin bertanya tentang Toko Apexsions.') }}"
                   target="_blank" rel="noopener noreferrer" class="apx-front-text-link">
                    {{ $admin['name'] }} <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                </a>
            @endforeach
        </div>
    </div>

    @if(isset($categories) && $categories->isNotEmpty())
        <div class="apx-front-store-categories">
            @foreach($categories as $categoryTile)
                @php
                    $art = match ($categoryTile->slug) {
                        'rank-donatur' => 'catalog-ranks.webp',
                        'battlepass' => 'catalog-battle-pass.webp',
                        'diamond' => 'catalog-boosters.webp',
                        default => null,
                    };
                @endphp
                <a class="apx-front-store-category" href="{{ route('shop.categories.show', $categoryTile) }}">
                    @if($art)
                        <img src="{{ theme_asset('img/'.$art) }}" alt="" width="640" height="380" decoding="async">
                    @else
                        <i class="{{ $categoryTile->icon ?? 'bi bi-box-seam' }}" aria-hidden="true"></i>
                    @endif
                    <span class="apx-front-store-category-label">
                        {{ $categoryTile->name }}
                        <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                    </span>
                </a>
            @endforeach
        </div>
    @endif

    <div class="row g-4" id="shop">
        <div class="col-lg-9">
            <!-- Featured Packages Grid -->
            <div class="mb-5">
                <div class="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-3">
                    <div>
                        <h2 class="apx-front-store-featured" data-i18n="shop_featured_title">Paket unggulan</h2>
                    </div>
                </div>

                @php
                    $linkedAccount = auth()->check() ? \Azuriom\Plugin\ApexsionsBridge\Models\MinecraftAccount::where('user_id', auth()->id())->first() : null;

                    // Collect featured packages from Webstore Manager settings or fallback
                    $featuredPackages = collect();
                    if (isset($categories)) {
                        foreach ($categories as $cat) {
                            foreach ($cat->packages as $pkg) {
                                if (setting('apexsions.webstore.pkg_' . $pkg->id . '.is_featured', '0') === '1') {
                                    $pkg->setRelation('category', $cat);
                                    $featuredPackages->push($pkg);
                                }
                            }
                        }
                    }

                    // Fallback to default featured packages if none explicitly chosen
                    if ($featuredPackages->isEmpty() && isset($categories)) {
                        foreach ($categories as $cat) {
                            foreach ($cat->packages as $pkg) {
                                $pName = strtolower($pkg->name);
                                if ((str_contains($pName, 'sions') && str_contains($pName, 'permanen')) || str_contains($pName, 'exsio pass') || str_contains($pName, 'xp booster')) {
                                    $pkg->setRelation('category', $cat);
                                    $featuredPackages->push($pkg);
                                }
                            }
                        }
                    }
                    $featuredPackages = $featuredPackages->take(6);
                @endphp

                <div class="row g-4">
                    @forelse($featuredPackages as $package)
                        @php
                            $packageName = strtolower($package->name);
                            $pkgCategory = $package->category;
                            $defaultImage = null;
                            $fallbackIcon = 'bi bi-gem';
                            $cardModifierClass = '';
                            $rankCrest = null;
                            $badgeText = null;
                            $badgeClass = '';

                            $isTrial30 = str_contains($packageName, '30 hari') || str_contains($packageName, 'trial 30');
                            $isTrial120 = str_contains($packageName, '120 hari') || str_contains($packageName, 'trial 120') || str_contains($packageName, '90 hari') || str_contains($packageName, 'trial 90');
                            $isTrial = $isTrial30 || $isTrial120 || str_contains($packageName, 'trial');
                            $isPermanent = str_contains($packageName, 'permanen');

                            if (str_contains($packageName, 'sions')) {
                                $cardModifierClass = 'apx-pkg-sions';
                                $defaultImage = theme_asset('img/package-sions.jpg');
                                $rankCrest = theme_asset('img/ranks/rank-sions.png');
                                $badgeText = 'PERMANEN';
                                $badgeClass = 'apx-badge-perm';
                            } elseif (str_contains($packageName, 'exsio pass')) {
                                $cardModifierClass = 'apx-pkg-exsio-pass';
                                $defaultImage = theme_asset('img/package-exsio-pass.jpg');
                                $fallbackIcon = 'bi bi-award-fill';
                                $badgeText = 'ULTIMATE PASS';
                                $badgeClass = 'bg-primary text-white border border-info';
                            } elseif (str_contains($packageName, 'pass')) {
                                $cardModifierClass = 'apx-pkg-sio-pass';
                                $defaultImage = theme_asset('img/package-sio-pass.jpg');
                                $fallbackIcon = 'bi bi-trophy-fill';
                                $badgeText = 'SEASON PASS';
                                $badgeClass = 'bg-warning text-dark border border-warning';
                            } elseif (str_contains($packageName, 'booster')) {
                                $fallbackIcon = 'bi bi-lightning-charge-fill';
                                $badgeText = 'BOOSTER 72J';
                                $badgeClass = 'bg-warning text-dark';
                            }

                            // Custom badge from Webstore Manager
                            $adminCustomBadge = setting('apexsions.webstore.pkg_' . $package->id . '.badge');
                            if (!empty($adminCustomBadge)) {
                                $badgeText = $adminCustomBadge;
                                $badgeClass = 'bg-warning text-dark fw-bold border border-warning shadow-sm';
                            }

                            $discountInfo = \Azuriom\Plugin\ApexsionsBridge\Services\BattlepassDiscountService::calculateDiscount(
                                $linkedAccount,
                                $package,
                                (float) $package->getPrice()
                            );

                            $customWaAdmin = setting('apexsions.webstore.pkg_' . $package->id . '.wa_admin');
                            if (!empty($customWaAdmin)) {
                                $primaryCleanNum = preg_replace('/[^0-9]/', '', $customWaAdmin);
                            } else {
                                $primaryAdmin = $founderAdmins[0] ?? ['name' => 'Rifqi', 'number' => '6281212994597'];
                                $primaryCleanNum = preg_replace('/[^0-9]/', '', $primaryAdmin['number']);
                            }

                            $customWaTemplate = setting('apexsions.webstore.pkg_' . $package->id . '.wa_template');
                            if (!empty($customWaTemplate)) {
                                $waEffectivePrice = $discountInfo['has_discount'] ? $discountInfo['discounted_price'] : (float)$package->getPrice();
                                $waMessage = str_replace(
                                    ['{package}', '{price}', '{player}'],
                                    [$package->name, 'Rp ' . number_format($waEffectivePrice, 0, ',', '.'), $linkedAccount->player_name ?? 'Player'],
                                    $customWaTemplate
                                );
                            } else {
                                $waMessage = $discountInfo['whatsapp_message'];
                            }
                            $primaryWaUrl = 'https://wa.me/' . $primaryCleanNum . '?text=' . rawurlencode($waMessage);
                        @endphp

                        <div class="col-md-6 col-xl-4">
                            <div class="apx-package-card h-100 d-flex flex-column {{ $cardModifierClass }}">
                                <div class="apx-package-image-wrap position-relative">
                                    <div class="apx-package-top-bar d-flex justify-content-between align-items-center w-100">
                                        <div class="d-flex align-items-center gap-2">
                                            @if($rankCrest)
                                                <img class="apx-rank-crest-icon" src="{{ $rankCrest }}" alt="Crest" loading="lazy">
                                            @endif
                                            @if(str_contains($packageName, 'sions'))
                                                <span class="apx-rank-tier-tag">SIONS</span>
                                            @endif
                                        </div>

                                        <div>
                                            @if($badgeText)
                                                <span class="apx-package-badge {{ $badgeClass }}">
                                                    @if($isPermanent)
                                                        <i class="bi bi-patch-check-fill me-1"></i>
                                                    @else
                                                        <i class="bi bi-star-fill me-1"></i>
                                                    @endif
                                                    {{ $badgeText }}
                                                </span>
                                            @endif
                                        </div>
                                    </div>

                                    @php
                                        $effectiveImage = $package->hasImage() ? $package->imageUrl() : $defaultImage;
                                    @endphp

                                    @if($effectiveImage)
                                        <img class="apx-package-image" src="{{ $effectiveImage }}" alt="{{ $package->name }}" loading="lazy" onerror="this.onerror=null; @if($defaultImage) this.src='{{ $defaultImage }}'; @else this.style.display='none'; @endif">
                                    @else
                                        <div class="d-flex align-items-center justify-content-center w-100 h-100" style="background: rgba(245, 158, 11, 0.08); color: var(--apx-gold); font-size: 2.2rem;">
                                            <i class="{{ $fallbackIcon }}"></i>
                                        </div>
                                    @endif
                                    <div class="apx-package-image-overlay"></div>
                                </div>

                                <div class="apx-package-body d-flex flex-column flex-grow-1">
                                    <h3 class="apx-package-title">{{ $package->name }}</h3>

                                    <div class="apx-package-price-wrap mb-2">
                                        @if($discountInfo['has_discount'])
                                            <span class="apx-package-price-del">Rp {{ number_format($discountInfo['original_price'], 0, ',', '.') }}</span>
                                            <span class="apx-package-price text-success">Rp {{ number_format($discountInfo['discounted_price'], 0, ',', '.') }}</span>
                                        @elseif($package->isDiscounted())
                                            <span class="apx-package-price-del">{{ shop_format_amount($package->getOriginalPrice()) }}</span>
                                            <span class="apx-package-price">{{ shop_format_amount($package->getPrice()) }}</span>
                                        @else
                                            <span class="apx-package-price">Rp {{ number_format($package->getPrice(), 0, ',', '.') }}</span>
                                        @endif
                                    </div>

                                    @if($discountInfo['has_discount'])
                                        <div class="mb-2">
                                            <span class="apx-discount-chip">
                                                <i class="bi bi-tag-fill"></i> Hemat Rp {{ number_format($discountInfo['savings'], 0, ',', '.') }} (Diskon {{ $discountInfo['discount_percent'] }}% Rank {{ $discountInfo['eligible_rank'] }})
                                            </span>
                                        </div>
                                    @endif

                                    @if($package->short_description)
                                        <p class="text-muted small mb-3 flex-grow-1" style="line-height: 1.6;">
                                            {{ $package->short_description }}
                                        </p>
                                    @endif

                                    <ul class="apx-package-perks mb-3">
                                        @if(str_contains($packageName, 'sions'))
                                            <li><i class="bi bi-house-door-fill text-warning"></i><span class="text-light">10 Homes • 20 Lelang • 15 Custom Enchants</span></li>
                                            <li><i class="bi bi-clock-history text-warning"></i><span class="text-light">RTP 50s • Jual +17% • EXP +20% • Bank 3.0x</span></li>
                                            <li><i class="bi bi-currency-dollar text-warning"></i><span class="text-warning fw-bold">Bonus Tunai: Rp 300.000 Server Money</span></li>
                                            <li><i class="bi bi-palette-fill text-warning"></i><span class="text-light">/nick: Bebas Semua Warna &amp; Gradien</span></li>
                                        @elseif(str_contains($packageName, 'exsio pass'))
                                            <li><i class="bi bi-check2-circle text-info"></i><span class="text-light fw-bold">Otomatis Membuka Sio Pass Penuh (100 Level)</span></li>
                                            <li><i class="bi bi-lightning-charge-fill text-warning"></i><span class="text-light">Instan Skip +20 Level Awal Battlepass</span></li>
                                            <li><i class="bi bi-cash text-success"></i><span class="text-light">Bonus Tunai Rp 50.000 Saldo In-game</span></li>
                                            <li><i class="bi bi-percent text-info"></i><span class="text-light">Diskon 15% untuk Pemegang Rank Sions</span></li>
                                        @elseif(str_contains($packageName, 'booster'))
                                            <li><i class="bi bi-check2-circle text-warning"></i><span class="text-light">Pengganda Pengalaman 2x Lipat</span></li>
                                            <li><i class="bi bi-check2-circle text-warning"></i><span class="text-light">Durasi Penuh 72 Jam Real-Time</span></li>
                                            <li><i class="bi bi-check2-circle text-warning"></i><span class="text-light">Berlaku untuk Leveling &amp; Pass</span></li>
                                        @else
                                            <li><i class="bi bi-check2-circle text-warning"></i><span class="text-light">Aktivasi Otomatis via Akun Minecraft</span></li>
                                            <li><i class="bi bi-shield-check text-warning"></i><span class="text-light">Dukungan Transaksi Aman &amp; Terverifikasi</span></li>
                                        @endif
                                    </ul>

                                    <div class="apx-package-footer mt-auto d-flex flex-column gap-2">
                                        <a href="{{ $primaryWaUrl }}" target="_blank" rel="noopener noreferrer" class="btn btn-apx-wa w-100 py-2">
                                            <i class="bi bi-whatsapp me-1"></i> <span data-i18n="shop_btn_wa">Pesan Cepat via WhatsApp</span>
                                        </a>
                                    </div>
                                </div>
                            </div>
                        </div>
                    @empty
                        <div class="col-12">
                            <div class="alert alert-secondary text-center py-4">
                                <i class="bi bi-info-circle fs-3 d-block mb-2 text-warning"></i>
                                <div>Belum ada paket unggulan yang ditampilkan. Silakan jelajahi kategori di atas.</div>
                            </div>
                        </div>
                    @endforelse
                </div>
            </div>

        </div>
        <aside class="col-lg-3 apx-shop-sidebar">
            @include('shop::categories._sidebar', ['showStoreLinks' => false])
        </aside>
    </div>

    <!-- Package Detail / Purchase Modal -->
    <div class="modal fade" id="itemModal" tabindex="-1" role="dialog" aria-labelledby="itemModalLabel" aria-hidden="true"></div>
@endsection
