<!-- User Auth & Cart Widget -->
@if($shopUser !== null)
    <div class="apx-user-widget">
        <img src="{{ $shopUser->getAvatar(48) }}" class="apx-user-avatar" alt="{{ $shopUser->name }}">
        <div class="flex-grow-1 overflow-hidden">
            <div class="apx-user-name text-truncate">{{ $shopUser->name }}</div>
            @if(use_site_money())
                <div class="small text-warning">
                    <i class="bi bi-wallet2 me-1"></i> {{ format_money($shopUser->money) }}
                </div>
            @endif
        </div>
    </div>

    <div class="d-grid gap-2 mb-4">
        @if(use_site_money())
            <a href="{{ route('shop.offers.select') }}" class="btn btn-apx-outline">
                <i class="bi bi-credit-card"></i> <span data-i18n="shop_credit">{{ trans('shop::messages.cart.credit') }}</span>
            </a>
        @endif

        <a href="{{ route('shop.cart.index') }}" class="btn btn-apx-gold">
            <i class="bi bi-cart3"></i> <span data-i18n="shop_cart_title">{{ trans('shop::messages.cart.title') }}</span>
        </a>

        @if($userHasPayments)
            <a href="{{ route('shop.profile') }}" class="btn btn-apx-outline">
                <i class="bi bi-receipt"></i> <span data-i18n="shop_profile_payments">{{ trans('shop::messages.profile.payments') }}</span>
            </a>
        @endif

        @guest
            <form action="{{ route('shop.logout') }}" method="POST" class="text-center">
                @csrf
                <button type="submit" class="btn btn-secondary w-100 btn-sm">
                    <i class="bi bi-box-arrow-right"></i> <span data-i18n="auth_logout">{{ trans('auth.logout') }}</span>
                </button>
            </form>
        @endguest
    </div>
@else
    <div class="card mb-4 text-center p-3" style="background: var(--apx-bg-surface); border: 1px solid var(--apx-gold-border-subtle); border-radius: var(--apx-radius-md);">
        <div class="mb-2 text-warning fs-3">
            <i class="bi bi-person-badge"></i>
        </div>
        <h5 class="mb-1" style="font-family: 'Cinzel', Georgia, serif;" data-i18n="shop_sidebar_account">Akun Pemain</h5>
        <p class="small text-muted mb-3" style="line-height: 1.5;" data-i18n="shop_sidebar_account_desc">Masuk untuk melihat keranjang dan klaim perk otomatis ke dalam in-game.</p>
        <a href="{{ route('shop.login') }}" class="btn btn-apx-gold">
            <i class="bi bi-box-arrow-in-right me-1" aria-hidden="true"></i> <span data-i18n="nav_login">Masuk</span>
        </a>
    </div>
@endif

@if($showStoreLinks ?? true)
    <!-- Categories Navigation List -->
    <div class="list-group mb-4">
        @if($displayHome)
            <a href="{{ route('shop.home') }}" class="list-group-item @if($category === null) active @endif">
                <i class="bi bi-house-door me-2" aria-hidden="true"></i> <span data-i18n="nav_home">Beranda</span>
            </a>
        @endif

        @foreach($categories as $subCategory)
            <a href="{{ route('shop.categories.show', $subCategory) }}" class="list-group-item @if($subCategory->is($category)) active @endif">
                <i class="{{ $subCategory->icon ?? 'bi bi-tag-fill' }} me-2"></i>
                {{ $subCategory->name }}
            </a>

            @foreach($subCategory->categories as $cat)
                <a href="{{ route('shop.categories.show', $cat) }}" class="list-group-item ps-4 @if($cat->is($category)) active @endif">
                    <i class="{{ $cat->icon ?? 'bi bi-chevron-right' }} me-2"></i>
                    {{ $cat->name }}
                </a>
            @endforeach
        @endforeach
    </div>

    <!-- Direct WhatsApp Helpdesk Widget -->
    <div class="card mb-4" style="background: var(--apx-bg-surface); border: 1px solid var(--apx-gold-border-subtle); border-radius: var(--apx-radius-md);">
        <div class="card-header py-2 px-3 small text-white fw-bold d-flex align-items-center justify-content-between" style="background: rgba(34, 197, 94, 0.08); border-bottom: 1px solid rgba(34, 197, 94, 0.2);">
            <span><i class="bi bi-whatsapp text-success me-1"></i> <span data-i18n="shop_sidebar_help">BANTUAN &amp; FOUNDER</span></span>
            <span class="badge bg-success bg-opacity-25 text-success font-monospace" style="font-size: 0.65rem;">ONLINE</span>
        </div>
        <div class="card-body p-3">
            <p class="small text-muted mb-3" style="font-size: 0.8rem; line-height: 1.4;" data-i18n="shop_sidebar_help_desc">Butuh panduan donasi atau konfirmasi manual? Hubungi salah satu Founder resmi kami:</p>
            <div class="d-grid gap-2">
                @php
                    $sidebarAdmins = config('services.whatsapp.admins', [
                        ['name' => 'Rifqi', 'number' => '6281212994597', 'role' => 'Founder'],
                        ['name' => 'Friell', 'number' => '6285883161047', 'role' => 'Founder'],
                    ]);
                @endphp
                @foreach($sidebarAdmins as $admin)
                    @php
                        $cleanNum = preg_replace('/[^0-9]/', '', $admin['number']);
                    @endphp
                    <a href="https://wa.me/{{ $cleanNum }}?text={{ rawurlencode('Halo Founder ' . $admin['name'] . ' Apexsions, saya ingin konsultasi atau memesan paket Webstore.') }}" target="_blank" rel="noopener noreferrer" class="btn btn-sm btn-outline-success d-flex align-items-center justify-content-between px-2 py-2" style="font-size: 0.8rem;">
                        <span><i class="bi bi-whatsapp me-1"></i> WA {{ $admin['name'] }}</span>
                        <span class="badge bg-secondary bg-opacity-25 text-white font-monospace" style="font-size: 0.65rem;">{{ $admin['role'] ?? 'Founder' }}</span>
                    </a>
                @endforeach
            </div>
        </div>
    </div>
@endif

<!-- Monthly Server Goal Widget -->
@if($goal >= 0)
    <div class="card mb-4" style="background: var(--apx-bg-surface); border: 1px solid var(--apx-gold-border-subtle); border-radius: var(--apx-radius-md);">
        <div class="card-header" style="background: var(--apx-bg-surface-raised); border-bottom: 1px solid var(--apx-border);">
            <i class="bi bi-graph-up text-warning me-1"></i> <span data-i18n="shop_goal_title">{{ trans('shop::messages.goal.title') }}</span>
        </div>
        <div class="card-body">
            <div class="progress mb-2" style="height: 10px; background: var(--apx-bg-deep);">
                <div class="progress-bar progress-bar-striped progress-bar-animated" role="progressbar" aria-valuenow="{{ $goal }}" aria-valuemin="0" aria-valuemax="100" style="width: {{ min($goal, 100) }}%; background: linear-gradient(90deg, #d97706, #fbbf24);"></div>
            </div>

            <p class="card-text text-center small text-muted mb-0">
                {{ trans_choice('shop::messages.goal.progress', $goal) }}
            </p>
        </div>
    </div>
@endif

<!-- Top Donator Widget -->
@if($topCustomer !== null)
    <div class="card mb-4" style="background: var(--apx-bg-surface); border: 1px solid var(--apx-gold-border-subtle); border-radius: var(--apx-radius-md);">
        <div class="card-header" style="background: var(--apx-bg-surface-raised); border-bottom: 1px solid var(--apx-border);">
            <i class="bi bi-trophy-fill text-warning me-1"></i> <span data-i18n="shop_top_title_header">{{ trans('shop::messages.top.title') }}</span>
        </div>
        <div class="card-body d-flex align-items-center gap-3">
            <img class="rounded border border-warning" src="{{ $topCustomer->user->getAvatar(52) }}" alt="{{ $topCustomer->user->name }}" width="52">
            <div>
                <h5 class="mb-0" style="color: #ffffff; font-family: 'Cinzel', Georgia, serif;">{{ $topCustomer->user->name }}</h5>
                @if($displaySidebarAmount)
                    <div class="small text-warning fw-bold">{{ $topCustomer->formatPrice() }}</div>
                @endif
                <div class="small text-muted" data-i18n="shop_top_title">Pelindung Kerajaan</div>
            </div>
        </div>
    </div>
@endif

<!-- Recent Payments Widget -->
@if($recentPayments !== null)
    <div class="card mb-4" style="background: var(--apx-bg-surface); border: 1px solid var(--apx-gold-border-subtle); border-radius: var(--apx-radius-md);">
        <div class="card-header" style="background: var(--apx-bg-surface-raised); border-bottom: 1px solid var(--apx-border);">
            <i class="bi bi-clock-history text-warning me-1"></i> <span data-i18n="shop_recent_title">{{ trans('shop::messages.recent.title') }}</span>
        </div>
        <div class="list-group list-group-flush">
            @forelse($recentPayments as $payment)
                <div class="list-group-item d-flex align-items-center gap-2 px-3 py-2" style="background: var(--apx-bg-surface); border-color: rgba(255, 255, 255, 0.06);">
                    <img src="{{ $payment->user->getAvatar(36) }}" class="rounded" alt="{{ $payment->user->name }}" width="32">
                    <div class="flex-grow-1 overflow-hidden">
                        <div class="text-truncate fw-bold small text-white">{{ $payment->user->name }}</div>
                        <div class="small text-muted" style="font-size: 0.75rem;">
                            {{ format_date($payment->created_at) }}
                        </div>
                    </div>
                    @if($displaySidebarAmount)
                        <div class="small text-warning fw-bold">{{ $payment->formatPrice() }}</div>
                    @endif
                </div>
            @empty
                <div class="list-group-item text-muted small text-center py-3" style="background: var(--apx-bg-surface);">
                    {{ trans('shop::messages.recent.empty') }}
                </div>
            @endforelse
        </div>
    </div>
@endif
