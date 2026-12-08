<div class="d-grid gap-3">
    <!-- Account & Cart Panel -->
    @if($shopUser !== null)
        <div class="apx-panel p-3">
            <div class="d-flex align-items-center gap-3 mb-3">
                <img src="{{ $shopUser->getAvatar(48) }}" class="apx-mc-head" style="width:44px;height:44px;" width="44" height="44" alt="Avatar {{ $shopUser->name }}">
                <div class="overflow-hidden">
                    <div class="fw-bold text-truncate text-main">{{ $shopUser->name }}</div>
                    @if(use_site_money())
                        <div class="small text-gold apx-mono">{{ format_money($shopUser->money) }}</div>
                    @endif
                </div>
            </div>

            <div class="d-grid gap-2">
                <a href="{{ route('shop.cart.index') }}" class="apx-btn apx-btn-gold w-100">
                    <i class="bi bi-cart3" aria-hidden="true"></i>
                    <span data-i18n="shop_cart_title">{{ trans('shop::messages.cart.title') }}</span>
                </a>
                @if(use_site_money())
                    <a href="{{ route('shop.offers.select') }}" class="apx-btn apx-btn-outline w-100">
                        <i class="bi bi-credit-card" aria-hidden="true"></i>
                        <span data-i18n="shop_credit">{{ trans('shop::messages.cart.credit') }}</span>
                    </a>
                @endif
                @if($userHasPayments)
                    <a href="{{ route('shop.profile') }}" class="apx-btn apx-btn-outline w-100">
                        <i class="bi bi-receipt" aria-hidden="true"></i>
                        <span data-i18n="shop_profile_payments">{{ trans('shop::messages.profile.payments') }}</span>
                    </a>
                @endif
                @guest
                    <form action="{{ route('shop.logout') }}" method="POST">
                        @csrf
                        <button type="submit" class="apx-btn apx-btn-outline w-100">
                            <i class="bi bi-box-arrow-right" aria-hidden="true"></i>
                            <span data-i18n="auth_logout">{{ trans('auth.logout') }}</span>
                        </button>
                    </form>
                @endguest
            </div>
        </div>
    @else
        <div class="apx-panel p-3">
            <h2 class="h6 fw-bold mb-1" data-i18n="shop_sidebar_account">Akun Pemain</h2>
            <p class="small text-muted mb-3" data-i18n="shop_sidebar_account_desc">Masuk untuk menyimpan keranjang dan menerima item langsung ke akun Minecraft kamu.</p>
            <a href="{{ route('shop.login') }}" class="apx-btn apx-btn-gold w-100">
                <i class="bi bi-box-arrow-in-right" aria-hidden="true"></i>
                <span data-i18n="nav_login">Masuk</span>
            </a>
        </div>
    @endif

    @if($showStoreLinks ?? true)
        <!-- Category Navigation -->
        <nav class="apx-panel overflow-hidden" aria-label="Kategori Toko">
            <div class="apx-panel-head">
                <h2 class="h6 mb-0">Kategori</h2>
            </div>
            <div class="p-2 d-grid gap-1">
                @if($displayHome)
                    <a href="{{ route('shop.home') }}" class="apx-drawer-link @if($category === null) active @endif">
                        <i class="bi bi-house-door text-gold" aria-hidden="true"></i>
                        <span data-i18n="nav_home">Beranda Toko</span>
                    </a>
                @endif
                @foreach($categories as $subCategory)
                    @php
                        $sideIcon = trim((string) ($subCategory->icon ?? ''));
                        if ($sideIcon === '') {
                            $sideIcon = match ($subCategory->slug) {
                                'rank-donatur' => 'bi bi-award-fill',
                                'battlepass' => 'bi bi-trophy-fill',
                                'diamond' => 'bi bi-gem',
                                default => 'bi bi-tag',
                            };
                        }
                        $sideName = trim(str_replace('💎', '', $subCategory->name));
                    @endphp
                    <a href="{{ route('shop.categories.show', $subCategory) }}" class="apx-drawer-link @if($subCategory->is($category)) active @endif">
                        <i class="{{ $sideIcon }} text-gold" aria-hidden="true"></i>
                        <span>{{ $sideName }}</span>
                    </a>
                    @foreach($subCategory->categories as $cat)
                        <a href="{{ route('shop.categories.show', $cat) }}" class="apx-drawer-link ps-4 @if($cat->is($category)) active @endif">
                            <i class="{{ trim((string) ($cat->icon ?? '')) ?: 'bi bi-chevron-right' }} text-gold" aria-hidden="true"></i>
                            <span>{{ trim(str_replace('💎', '', $cat->name)) }}</span>
                        </a>
                    @endforeach
                @endforeach
            </div>
        </nav>

        <!-- Direct WhatsApp Support -->
        <div class="apx-panel overflow-hidden">
            <div class="apx-panel-head">
                <h2 class="h6 mb-0" data-i18n="shop_sidebar_help">Bantuan Founder</h2>
                <span class="apx-tag apx-tag--online">WhatsApp</span>
            </div>
            <div class="p-3">
                <p class="small text-muted mb-3" data-i18n="shop_sidebar_help_desc">Butuh panduan donasi atau konfirmasi manual? Hubungi Founder resmi:</p>
                <div class="d-grid gap-2">
                    @php
                        $sidebarAdmins = config('services.whatsapp.admins', [
                            ['name' => 'Rifqi', 'number' => '6281212994597', 'role' => 'Founder'],
                            ['name' => 'Friell', 'number' => '6285883161047', 'role' => 'Founder'],
                        ]);
                    @endphp
                    @foreach($sidebarAdmins as $admin)
                        @php $cleanNum = preg_replace('/[^0-9]/', '', $admin['number']); @endphp
                        <a href="https://wa.me/{{ $cleanNum }}?text={{ rawurlencode('Halo Founder ' . $admin['name'] . ' Apexsions, saya ingin konsultasi atau memesan paket Toko.') }}"
                           target="_blank" rel="noopener noreferrer" class="apx-btn apx-btn-outline justify-content-between w-100">
                            <span><i class="bi bi-whatsapp me-1 text-gold" aria-hidden="true"></i> {{ $admin['name'] }}</span>
                            <span class="apx-tag">{{ $admin['role'] ?? 'Founder' }}</span>
                        </a>
                    @endforeach
                </div>
            </div>
        </div>
    @endif

    @if($goal >= 0)
        @php
            $goalProgressRaw = trans_choice('shop::messages.goal.progress', $goal);
            $goalProgressText = str_starts_with($goalProgressRaw, 'shop::') ? ('Target bulanan tercapai ' . min($goal, 100) . '%') : $goalProgressRaw;
            $goalTitleRaw = trans('shop::messages.goal.title');
            $goalTitleText = str_starts_with($goalTitleRaw, 'shop::') ? 'Target Bulanan Server' : $goalTitleRaw;
        @endphp
        <div class="apx-panel overflow-hidden">
            <div class="apx-panel-head">
                <h2 class="h6 mb-0" data-i18n="shop_goal_title">{{ $goalTitleText }}</h2>
                <span class="apx-tag apx-tag--gold">{{ min($goal, 100) }}%</span>
            </div>
            <div class="p-3">
                <div class="apx-progress-track mb-2" role="progressbar" aria-valuenow="{{ $goal }}" aria-valuemin="0" aria-valuemax="100">
                    <div class="apx-progress-fill" style="width: {{ min($goal, 100) }}%;"></div>
                </div>
                <p class="small text-muted mb-0">{{ $goalProgressText }}</p>
            </div>
        </div>
    @endif

    @if($topCustomer !== null)
        <div class="apx-panel overflow-hidden">
            <div class="apx-panel-head">
                <h2 class="h6 mb-0" data-i18n="shop_top_title_header">{{ trans('shop::messages.top.title') }}</h2>
            </div>
            <div class="p-3 d-flex align-items-center gap-3">
                <img class="apx-mc-head" style="width:44px;height:44px;" width="44" height="44" src="{{ $topCustomer->user->getAvatar(44) }}" alt="Avatar {{ $topCustomer->user->name }}">
                <div class="overflow-hidden">
                    <div class="fw-bold text-main text-truncate">{{ $topCustomer->user->name }}</div>
                    @if($displaySidebarAmount)
                        <div class="small text-gold apx-mono fw-bold">{{ $topCustomer->formatPrice() }}</div>
                    @endif
                    <div class="small text-muted" data-i18n="shop_top_title">Pelindung Kerajaan</div>
                </div>
            </div>
        </div>
    @endif

    @if($recentPayments !== null)
        @php
            $recentTitleRaw = trans('shop::messages.recent.title');
            $recentTitleText = str_starts_with($recentTitleRaw, 'shop::') ? 'Transaksi Terbaru' : $recentTitleRaw;
            $recentEmptyRaw = trans('shop::messages.recent.empty');
            $recentEmptyText = str_starts_with($recentEmptyRaw, 'shop::') ? 'Belum ada transaksi terbaru.' : $recentEmptyRaw;
        @endphp
        <div class="apx-panel overflow-hidden">
            <div class="apx-panel-head">
                <h2 class="h6 mb-0" data-i18n="shop_recent_title">{{ $recentTitleText }}</h2>
            </div>
            <div>
                @forelse($recentPayments as $payment)
                    <div class="d-flex align-items-center gap-2 px-3 py-2 border-bottom" style="border-color: var(--apx-border) !important;">
                        <img src="{{ $payment->user->getAvatar(32) }}" class="apx-mc-head" width="32" height="32" alt="">
                        <div class="flex-grow-1 overflow-hidden">
                            <div class="text-truncate fw-bold small text-main">{{ $payment->user->name }}</div>
                            <div class="small text-muted">{{ format_date($payment->created_at) }}</div>
                        </div>
                        @if($displaySidebarAmount)
                            <div class="small text-gold apx-mono fw-bold">{{ $payment->formatPrice() }}</div>
                        @endif
                    </div>
                @empty
                    <div class="text-muted small text-center p-3">{{ $recentEmptyText }}</div>
                @endforelse
            </div>
        </div>
    @endif
</div>
