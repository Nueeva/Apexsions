@extends('layouts.app')

@section('title', 'Toko Apexsions | Rank, Diamond & Battlepass Minecraft')
@section('description', 'Beli Rank Donatur, Battlepass, Diamond, dan booster server untuk akun Minecraft kamu di Toko resmi Apexsions.')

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
    <header class="apx-page-head">
        <div>
            <h1 data-i18n="shop_index_title">Toko Apexsions</h1>
            <p data-i18n="shop_index_sub">Rank donatur, Battle Pass, koin Diamond, dan booster server dengan aktivasi ke akun Minecraft kamu.</p>
        </div>
    </header>

    @php
        $founderAdmins = config('services.whatsapp.admins', []);
    @endphp
    @if(!empty($founderAdmins))
        <div class="apx-store-support-bar">
            <span class="d-inline-flex align-items-center gap-2 fw-bold">
                <i class="bi bi-whatsapp text-gold" aria-hidden="true"></i>
                <span data-i18n="shop_order_whatsapp">Pesan langsung via WhatsApp Founder</span>
            </span>
            <div class="apx-store-support-links">
                @foreach($founderAdmins as $admin)
                    @php
                        $phone = preg_replace('/[^0-9]/', '', $admin['number']);
                    @endphp
                    <a href="https://wa.me/{{ $phone }}?text={{ rawurlencode('Halo ' . $admin['name'] . ', saya ingin bertanya tentang Toko Apexsions.') }}"
                       target="_blank" rel="noopener noreferrer" class="apx-link-inline">
                        {{ $admin['name'] }}
                        <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                    </a>
                @endforeach
            </div>
        </div>
    @endif

    <div class="apx-pay-trust" aria-label="Metode Pembayaran Resmi">
        <span class="fw-semibold" data-i18n="shop_pay_label">Metode Pembayaran Resmi:</span>
        <span class="apx-pay-pill">QRIS</span>
        <span class="apx-pay-pill">Transfer Bank</span>
        <span class="apx-pay-pill">GoPay / OVO / DANA</span>
        <span data-i18n="shop_pay_note">Konfirmasi &amp; aktivasi langsung lewat WhatsApp Founder</span>
    </div>

    @if(isset($categories) && $categories->isNotEmpty())
        <div class="apx-store-cats">
            @foreach($categories as $categoryTile)
                @php
                    $catMeta = match ($categoryTile->slug) {
                        'rank-donatur' => ['sprite' => 'rank-sions', 'tone' => 'sions', 'sub' => 'Ascendant hingga Sions'],
                        'battlepass' => ['sprite' => 'pass-exsio', 'tone' => 'exsio', 'sub' => 'Sio Pass & Exsio Pass 100 Lv'],
                        'diamond' => ['sprite' => 'item-diamond', 'tone' => 'diamond', 'sub' => 'Diamond & EXP Booster 72 Jam'],
                        default => ['sprite' => 'chest', 'tone' => 'gold', 'sub' => 'Paket Resmi Apexsions'],
                    };
                @endphp
                <a class="apx-store-cat-card" href="{{ route('shop.categories.show', $categoryTile) }}">
                    <div class="apx-store-cat-media apx-pkg-spotlight apx-pkg-spotlight--{{ $catMeta['tone'] }}">
                        <img src="{{ theme_asset('img/pixel/'.$catMeta['sprite'].'.svg') }}"
                             alt="Kategori {{ $categoryTile->name }}"
                             width="88" height="88"
                             class="apx-px-icon apx-store-spotlight-sprite"
                             decoding="async">
                    </div>
                    <span class="apx-store-cat-foot">
                        <span>
                            <span class="d-block">{{ trim(str_replace('💎', '', $categoryTile->name)) }}</span>
                            <small class="d-block text-muted fw-normal" style="font-size: 0.78rem;">{{ $catMeta['sub'] }}</small>
                        </span>
                        <i class="bi bi-arrow-up-right text-gold" aria-hidden="true"></i>
                    </span>
                </a>
            @endforeach
        </div>
    @endif

    <div class="row g-4" id="shop">
        <div class="col-lg-9">
            <div class="mb-4">
                <h2 class="h3 fw-bold mb-3" data-i18n="shop_featured_title">Paket Unggulan</h2>

                @php
                    $linkedAccount = auth()->check() ? \Azuriom\Plugin\ApexsionsBridge\Models\MinecraftAccount::where('user_id', auth()->id())->first() : null;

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
                            $pkgSprite = 'chest';
                            $pkgTone = 'gold';
                            $badgeText = null;
                            $badgeTone = 'apx-tag--gold';

                            if (str_contains($packageName, 'sions')) {
                                $pkgSprite = 'rank-sions';
                                $pkgTone = 'sions';
                                $badgeText = 'Permanen';
                            } elseif (str_contains($packageName, 'emperor')) {
                                $pkgSprite = 'rank-emperor';
                                $pkgTone = 'emperor';
                                $badgeText = 'Rank Tier 4';
                            } elseif (str_contains($packageName, 'sovereign')) {
                                $pkgSprite = 'rank-sovereign';
                                $pkgTone = 'sovereign';
                                $badgeText = 'Rank Tier 3';
                            } elseif (str_contains($packageName, 'archon')) {
                                $pkgSprite = 'rank-archon';
                                $pkgTone = 'archon';
                                $badgeText = 'Rank Tier 2';
                            } elseif (str_contains($packageName, 'ascendant')) {
                                $pkgSprite = 'rank-ascendant';
                                $pkgTone = 'ascendant';
                                $badgeText = 'Rank Tier 1';
                            } elseif (str_contains($packageName, 'exsio pass')) {
                                $pkgSprite = 'pass-exsio';
                                $pkgTone = 'exsio';
                                $badgeText = 'Ultimate Pass';
                            } elseif (str_contains($packageName, 'pass')) {
                                $pkgSprite = 'pass-sio';
                                $pkgTone = 'sio';
                                $badgeText = 'Season Pass';
                            } elseif (str_contains($packageName, 'booster')) {
                                $pkgSprite = 'item-booster';
                                $pkgTone = 'booster';
                                $badgeText = 'Booster 72 Jam';
                            } elseif (str_contains($packageName, 'diamond')) {
                                $pkgSprite = 'item-diamond';
                                $pkgTone = 'diamond';
                                $badgeText = 'Currency Resmi';
                            }

                            $adminCustomBadge = setting('apexsions.webstore.pkg_' . $package->id . '.badge');
                            if (!empty($adminCustomBadge)) {
                                $badgeText = $adminCustomBadge;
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
                            <article class="apx-package-card h-100 d-flex flex-column">
                                <div class="apx-package-image-wrap apx-pkg-spotlight apx-pkg-spotlight--{{ $pkgTone }}">
                                    <img class="apx-px-icon apx-pkg-spotlight-sprite"
                                         src="{{ theme_asset('img/pixel/' . $pkgSprite . '.svg') }}"
                                         alt="{{ $package->name }}"
                                         width="88" height="88" loading="lazy" decoding="async">
                                </div>

                                <div class="apx-package-body d-flex flex-column flex-grow-1">
                                    <div class="d-flex align-items-start justify-content-between gap-2 mb-2">
                                        <h3 class="apx-package-title mb-0">{{ $package->name }}</h3>
                                        @if($badgeText)
                                            <span class="apx-tag {{ $badgeTone }}">{{ $badgeText }}</span>
                                        @endif
                                    </div>

                                    <div class="mb-2">
                                        @if($discountInfo['has_discount'])
                                            <span class="apx-package-price-del">Rp {{ number_format($discountInfo['original_price'], 0, ',', '.') }}</span>
                                            <span class="apx-package-price" style="color: var(--apx-online);">Rp {{ number_format($discountInfo['discounted_price'], 0, ',', '.') }}</span>
                                        @elseif($package->isDiscounted())
                                            <span class="apx-package-price-del">{{ shop_format_amount($package->getOriginalPrice()) }}</span>
                                            <span class="apx-package-price">{{ shop_format_amount($package->getPrice()) }}</span>
                                        @else
                                            <span class="apx-package-price">Rp {{ number_format($package->getPrice(), 0, ',', '.') }}</span>
                                        @endif
                                    </div>

                                    @if($discountInfo['has_discount'])
                                        <div class="mb-2">
                                            <span class="apx-tag apx-tag--online">
                                                Hemat Rp {{ number_format($discountInfo['savings'], 0, ',', '.') }} ({{ $discountInfo['discount_percent'] }}% Rank {{ $discountInfo['eligible_rank'] }})
                                            </span>
                                        </div>
                                    @endif

                                    @if($package->short_description)
                                        <p class="text-muted small mb-3">{{ $package->short_description }}</p>
                                    @endif

                                    <ul class="apx-package-perks">
                                        @if(str_contains($packageName, 'sions'))
                                            <li><i class="bi bi-check2 text-gold" aria-hidden="true"></i><span>10 Homes, 20 Lelang, 15 Custom Enchants</span></li>
                                            <li><i class="bi bi-check2 text-gold" aria-hidden="true"></i><span>RTP 50d, Jual +17%, EXP +20%, Bank 3.0x</span></li>
                                            <li><i class="bi bi-check2 text-gold" aria-hidden="true"></i><span>Bonus Rp 300.000 saldo in-game</span></li>
                                        @elseif(str_contains($packageName, 'exsio pass'))
                                            <li><i class="bi bi-check2 text-gold" aria-hidden="true"></i><span>Membuka Sio Pass Penuh (100 Level)</span></li>
                                            <li><i class="bi bi-check2 text-gold" aria-hidden="true"></i><span>Skip langsung +20 Level awal</span></li>
                                            <li><i class="bi bi-check2 text-gold" aria-hidden="true"></i><span>Bonus Rp 50.000 saldo &amp; diskon 15% Rank Sions</span></li>
                                        @elseif(str_contains($packageName, 'booster'))
                                            <li><i class="bi bi-check2 text-gold" aria-hidden="true"></i><span>Pengganda EXP 2x selama 72 jam</span></li>
                                            <li><i class="bi bi-check2 text-gold" aria-hidden="true"></i><span>Berlaku untuk progresi Level &amp; Battlepass</span></li>
                                        @else
                                            <li><i class="bi bi-check2 text-gold" aria-hidden="true"></i><span>Aktivasi otomatis ke akun Minecraft</span></li>
                                            <li><i class="bi bi-check2 text-gold" aria-hidden="true"></i><span>Tercatat resmi pada riwayat akun</span></li>
                                        @endif
                                    </ul>

                                    <div class="mt-auto">
                                        <a href="{{ $primaryWaUrl }}" target="_blank" rel="noopener noreferrer" class="apx-btn apx-btn-wa w-100">
                                            <i class="bi bi-whatsapp" aria-hidden="true"></i>
                                            <span data-i18n="shop_btn_wa">Pesan via WhatsApp</span>
                                        </a>
                                    </div>
                                </div>
                            </article>
                        </div>
                    @empty
                        <div class="col-12">
                            <div class="apx-panel p-4 d-flex flex-wrap align-items-center justify-content-between gap-3">
                                <div>
                                    <p class="mb-1 fw-bold text-main">Pilih kategori di atas untuk melihat daftar lengkap paket.</p>
                                    <p class="text-muted small mb-0">Rank Donatur (Ascendant hingga Sions), Sio Pass / Exsio Pass, serta Diamond &amp; Booster.</p>
                                </div>
                                @if(isset($categories) && $categories->isNotEmpty())
                                    <a href="{{ route('shop.categories.show', $categories->first()) }}" class="apx-btn apx-btn-gold">
                                        Lihat {{ $categories->first()->name }}
                                    </a>
                                @endif
                            </div>
                        </div>
                    @endforelse
                </div>

                <div class="apx-shop-info-grid" aria-label="Jaminan Layanan Toko">
                    <div class="apx-shop-info-card">
                        <img src="{{ theme_asset('img/pixel/star.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                        <div>
                            <h3 data-i18n="shop_g1_title">Aktivasi Instan</h3>
                            <p data-i18n="shop_g1_desc">Sinkronisasi real-time via WebBridge langsung ke akun in-game.</p>
                        </div>
                    </div>
                    <div class="apx-shop-info-card">
                        <img src="{{ theme_asset('img/pixel/crystal.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                        <div>
                            <h3 data-i18n="shop_g2_title">Pembayaran Fleksibel</h3>
                            <p data-i18n="shop_g2_desc">Mendukung QRIS, GoPay, OVO, DANA, ShopeePay, dan Transfer Bank.</p>
                        </div>
                    </div>
                    <div class="apx-shop-info-card">
                        <img src="{{ theme_asset('img/pixel/shield.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                        <div>
                            <h3 data-i18n="shop_g3_title">Terikat UUID Pemain</h3>
                            <p data-i18n="shop_g3_desc">Rank dan item tercatat aman pada UUID Minecraft unik milikmu.</p>
                        </div>
                    </div>
                    <div class="apx-shop-info-card">
                        <img src="{{ theme_asset('img/pixel/crown.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                        <div>
                            <h3 data-i18n="shop_g4_title">Panduan Founder Langsung</h3>
                            <p data-i18n="shop_g4_desc">Konsultasi dan konfirmasi pesanan dibantu langsung oleh Rifqi &amp; Friell.</p>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <aside class="col-lg-3">
            @include('shop::categories._sidebar', ['showStoreLinks' => false])
        </aside>
    </div>

    <div class="modal fade" id="itemModal" tabindex="-1" role="dialog" aria-labelledby="itemModalLabel" aria-hidden="true"></div>
@endsection
