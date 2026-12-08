<header>
    <nav class="apx-navbar" aria-label="Navigasi Utama">
        <div class="apx-wrap apx-nav-inner">
            <a class="apx-brand-link" href="{{ route('home') }}">
                <img src="{{ theme_asset('img/logo.png') }}" alt="" class="apx-brand-crest" width="32" height="32">
                <span class="apx-brand-name">Apexsions</span>
            </a>

            <!-- Desktop Primary Navigation with 16x16 Pixel-Art Minecraft Sprites -->
            <ul class="apx-nav-links d-none d-xl-flex">
                <li>
                    <a class="apx-nav-item-link @if(request()->routeIs('home') && !request()->has('page')) active @endif"
                       href="{{ route('home') }}">
                        <img src="{{ theme_asset('img/pixel/home.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                        <span data-i18n="nav_home">Beranda</span>
                    </a>
                </li>

                @if(plugins()->isEnabled('shop'))
                    <li>
                        <a class="apx-nav-item-link apx-nav-item-store @if(request()->is('shop*')) active @endif"
                           href="{{ route('shop.home') }}">
                            <img src="{{ theme_asset('img/pixel/store.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                            <span data-i18n="nav_shop">Toko</span>
                        </a>
                    </li>
                @endif

                <li class="dropdown">
                    <button class="apx-nav-item-link dropdown-toggle border-0 bg-transparent @if(request()->is('leaderboard*') || request()->is('feed*') || request()->is('bounties*')) active @endif"
                            type="button" id="apxRealmDropdown" data-bs-toggle="dropdown" aria-expanded="false">
                        <img src="{{ theme_asset('img/pixel/compass.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                        <span data-i18n="nav_realm">Dunia</span>
                    </button>
                    <ul class="dropdown-menu apx-nav-dropdown" aria-labelledby="apxRealmDropdown">
                        <li>
                            <a class="dropdown-item @if(request()->is('leaderboard*')) active @endif" href="{{ url('/leaderboard') }}">
                                <img src="{{ theme_asset('img/pixel/trophy.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                                <span data-i18n="nav_leaderboard">Papan Peringkat</span>
                            </a>
                        </li>
                        @if(Route::has('apexsions-bridge.feed'))
                            <li>
                                <a class="dropdown-item @if(request()->is('feed*')) active @endif" href="{{ route('apexsions-bridge.feed') }}">
                                    <img src="{{ theme_asset('img/pixel/book.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                                    <span data-i18n="nav_feed">Kronik Realm</span>
                                </a>
                            </li>
                        @endif
                        @if(Route::has('apexsions-bridge.bounties'))
                            <li>
                                <a class="dropdown-item @if(request()->is('bounties*')) active @endif" href="{{ route('apexsions-bridge.bounties') }}">
                                    <img src="{{ theme_asset('img/pixel/sword.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                                    <span data-i18n="nav_bounties">Papan Buronan</span>
                                </a>
                            </li>
                        @endif
                        @if(plugins()->isEnabled('apexsions-bridge') && \Azuriom\Plugin\ApexsionsBridge\Services\ServerMapService::isMapEnabled() && \Azuriom\Plugin\ApexsionsBridge\Services\ServerMapService::isNavigationVisible())
                            <li>
                                <a class="dropdown-item" href="{{ route('apexsions-bridge.server-map') }}" target="_blank" rel="noopener noreferrer">
                                    <img src="{{ theme_asset('img/pixel/map.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                                    <span data-i18n="nav_map">Atlas Realm</span>
                                </a>
                            </li>
                        @endif
                    </ul>
                </li>

                @if(plugins()->isEnabled('wiki'))
                    <li>
                        <a class="apx-nav-item-link @if(request()->is('wiki*')) active @endif"
                           href="{{ route('wiki.index') }}">
                            <img src="{{ theme_asset('img/pixel/book.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                            <span data-i18n="nav_wiki">Wiki</span>
                        </a>
                    </li>
                @endif

                <li>
                    <a class="apx-nav-item-link @if(request()->routeIs('rules') || request()->is('rules*')) active @endif"
                       href="{{ route('rules') }}">
                        <img src="{{ theme_asset('img/pixel/shield.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                        <span data-i18n="nav_rules">Peraturan</span>
                    </a>
                </li>

                @if(Route::has('vote'))
                    <li>
                        <a class="apx-nav-item-link @if(request()->routeIs('vote') || request()->is('vote*')) active @endif"
                           href="{{ route('vote') }}">
                            <img src="{{ theme_asset('img/pixel/star.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                            <span data-i18n="nav_vote">Vote</span>
                        </a>
                    </li>
                @endif
            </ul>

            <!-- Desktop Utility Controls (Persistent Copy-IP + Live Players, Theme, Lang, Account) -->
            <div class="apx-nav-actions d-none d-xl-flex">
                <button type="button" class="apx-nav-ip-pill" data-apx-copy="apexsions.com:32348"
                        aria-label="Salin alamat server apexsions.com:32348">
                    <i class="bi bi-copy" aria-hidden="true"></i>
                    <span data-apx-copy-label="true">apexsions.com:32348</span>
                    <span class="apx-nav-ip-count" title="Status Server">
                        <span class="apx-status-dot" data-apx-live-dot="true" aria-hidden="true"></span>
                        <span data-apx-live-count="true">--</span>
                    </span>
                </button>

                <button class="apx-icon-btn apx-theme-toggle" type="button" aria-label="Ganti Tema Gelap atau Terang" title="Ganti Tema">
                    <i class="bi bi-moon-stars-fill apx-theme-icon-dark" aria-hidden="true"></i>
                    <i class="bi bi-sun-fill apx-theme-icon-light d-none" aria-hidden="true"></i>
                </button>

                <div class="dropdown">
                    <button class="apx-icon-btn dropdown-toggle" type="button" id="apxLangDropdown"
                            data-bs-toggle="dropdown" aria-expanded="false" aria-label="Pilih Bahasa">
                        <span class="apx-lang-current-label">ID</span>
                    </button>
                    <ul class="dropdown-menu dropdown-menu-end apx-nav-dropdown" aria-labelledby="apxLangDropdown">
                        <li>
                            <button type="button" class="dropdown-item justify-content-between apx-lang-choice active" data-apx-lang="id">
                                <span>Bahasa Indonesia</span>
                                <i class="bi bi-check2 text-gold apx-lang-active-check" data-lang-check="id" aria-hidden="true"></i>
                            </button>
                        </li>
                        <li>
                            <button type="button" class="dropdown-item justify-content-between apx-lang-choice" data-apx-lang="en">
                                <span>English</span>
                                <i class="bi bi-check2 text-gold apx-lang-active-check d-none" data-lang-check="en" aria-hidden="true"></i>
                            </button>
                        </li>
                    </ul>
                </div>

                @if(plugins()->isEnabled('shop') && Route::has('shop.cart.index') && request()->is('shop*'))
                    <a href="{{ route('shop.cart.index') }}" class="apx-icon-btn" aria-label="Keranjang Belanja" title="Keranjang Belanja">
                        <i class="bi bi-cart3" aria-hidden="true"></i>
                    </a>
                @endif

                @auth
                    <div class="dropdown">
                        <button class="apx-icon-btn dropdown-toggle" type="button" data-bs-toggle="dropdown" aria-expanded="false">
                            <img src="{{ auth()->user()->getAvatar(24) }}" alt="" width="24" height="24" class="apx-mc-head" style="width:24px;height:24px;">
                            <span>{{ auth()->user()->name }}</span>
                        </button>
                        <ul class="dropdown-menu dropdown-menu-end apx-nav-dropdown">
                            <li><a class="dropdown-item" href="{{ route('profile.index') }}"><i class="bi bi-person" aria-hidden="true"></i> <span data-i18n="nav_profile">Profil Pemain</span></a></li>
                            @if(plugins()->isEnabled('apexsions-bridge'))
                                <li><a class="dropdown-item" href="{{ route('apexsions-bridge.link.index') }}"><i class="bi bi-controller" aria-hidden="true"></i> <span data-i18n="nav_link_mc">Tautkan Minecraft</span></a></li>
                            @endif
                            @if(plugins()->isEnabled('shop') && Route::has('shop.payments.index'))
                                <li><a class="dropdown-item" href="{{ route('shop.payments.index') }}"><i class="bi bi-receipt" aria-hidden="true"></i> <span data-i18n="nav_order_history">Riwayat Belanja</span></a></li>
                            @endif
                            @can('admin-access')
                                <li><hr class="dropdown-divider"></li>
                                <li><a class="dropdown-item text-gold fw-bold" href="{{ route('admin.dashboard') }}"><i class="bi bi-speedometer2" aria-hidden="true"></i> <span data-i18n="nav_admin_panel">Admin Panel</span></a></li>
                            @endcan
                            <li><hr class="dropdown-divider"></li>
                            <li>
                                <form action="{{ route('logout') }}" method="POST">
                                    @csrf
                                    <button type="submit" class="dropdown-item text-danger"><i class="bi bi-box-arrow-right" aria-hidden="true"></i> <span data-i18n="nav_logout">Keluar</span></button>
                                </form>
                            </li>
                        </ul>
                    </div>
                @else
                    <a href="{{ route('login') }}" class="apx-nav-login-btn">
                        <img src="{{ theme_asset('img/pixel/key.svg') }}" alt="" width="16" height="16" class="apx-px-icon" style="width:16px;height:16px;">
                        <span data-i18n="nav_login">Masuk</span>
                    </a>
                @endauth
            </div>

            <!-- Mobile Controls (Labeled Menu button + Theme Toggle, >= 44px targets) -->
            <div class="d-flex d-xl-none align-items-center gap-2">
                <button class="apx-icon-btn apx-theme-toggle" type="button" aria-label="Ganti Tema">
                    <i class="bi bi-moon-stars-fill apx-theme-icon-dark" aria-hidden="true"></i>
                    <i class="bi bi-sun-fill apx-theme-icon-light d-none" aria-hidden="true"></i>
                </button>

                <button class="apx-mobile-menu-trigger" type="button" data-bs-toggle="offcanvas"
                        data-bs-target="#apxMobileDrawer" aria-controls="apxMobileDrawer" aria-label="Buka Menu Navigasi">
                    <i class="bi bi-list fs-5" aria-hidden="true"></i>
                    <span data-i18n="nav_menu">Menu</span>
                </button>
            </div>
        </div>
    </nav>
</header>

<!-- Mobile Navigation Drawer -->
<div class="offcanvas offcanvas-end apx-offcanvas-drawer" tabindex="-1" id="apxMobileDrawer" aria-labelledby="apxMobileDrawerLabel">
    <div class="offcanvas-header border-bottom" style="border-color: var(--apx-border) !important;">
        <div class="d-flex align-items-center gap-2" id="apxMobileDrawerLabel">
            <img src="{{ theme_asset('img/logo.png') }}" alt="" width="30" height="30" class="apx-brand-crest" style="width:30px;height:30px;">
            <span class="apx-brand-name">Apexsions</span>
        </div>
        <button type="button" class="btn-close" data-bs-dismiss="offcanvas" aria-label="Tutup Menu"></button>
    </div>

    <div class="offcanvas-body d-flex flex-column justify-content-between gap-3">
        <div>
            <button type="button" class="apx-nav-ip-pill w-100 justify-content-between mb-3"
                    data-apx-copy="apexsions.com:32348" aria-label="Salin alamat server apexsions.com:32348">
                <span class="d-inline-flex align-items-center gap-2">
                    <i class="bi bi-copy" aria-hidden="true"></i>
                    <span data-apx-copy-label="true">apexsions.com:32348</span>
                </span>
                <span class="apx-nav-ip-count">
                    <span class="apx-status-dot" data-apx-live-dot="true" aria-hidden="true"></span>
                    <span data-apx-live-count="true">--</span>
                </span>
            </button>

            <nav aria-label="Navigasi Mobile">
                <ul class="list-unstyled d-grid gap-1 mb-3">
                    <li>
                        <a class="apx-drawer-link @if(request()->routeIs('home')) active @endif" href="{{ route('home') }}">
                            <img src="{{ theme_asset('img/pixel/home.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                            <span data-i18n="nav_home">Beranda</span>
                        </a>
                    </li>
                    @if(plugins()->isEnabled('shop'))
                        <li>
                            <a class="apx-drawer-link @if(request()->is('shop*')) active @endif" href="{{ route('shop.home') }}">
                                <img src="{{ theme_asset('img/pixel/store.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                                <span data-i18n="nav_shop">Toko</span>
                            </a>
                        </li>
                    @endif
                    <li>
                        <a class="apx-drawer-link @if(request()->is('leaderboard*')) active @endif" href="{{ url('/leaderboard') }}">
                            <img src="{{ theme_asset('img/pixel/trophy.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                            <span data-i18n="nav_leaderboard">Papan Peringkat</span>
                        </a>
                    </li>
                    @if(Route::has('apexsions-bridge.feed'))
                        <li>
                            <a class="apx-drawer-link @if(request()->is('feed*')) active @endif" href="{{ route('apexsions-bridge.feed') }}">
                                <img src="{{ theme_asset('img/pixel/book.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                                <span data-i18n="nav_feed">Kronik Realm</span>
                            </a>
                        </li>
                    @endif
                    @if(Route::has('apexsions-bridge.bounties'))
                        <li>
                            <a class="apx-drawer-link @if(request()->is('bounties*')) active @endif" href="{{ route('apexsions-bridge.bounties') }}">
                                <img src="{{ theme_asset('img/pixel/sword.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                                <span data-i18n="nav_bounties">Papan Buronan</span>
                            </a>
                        </li>
                    @endif
                    @if(plugins()->isEnabled('wiki'))
                        <li>
                            <a class="apx-drawer-link @if(request()->is('wiki*')) active @endif" href="{{ route('wiki.index') }}">
                                <img src="{{ theme_asset('img/pixel/book.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                                <span data-i18n="nav_wiki">Wiki</span>
                            </a>
                        </li>
                    @endif
                    <li>
                        <a class="apx-drawer-link @if(request()->routeIs('rules')) active @endif" href="{{ route('rules') }}">
                            <img src="{{ theme_asset('img/pixel/shield.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                            <span data-i18n="nav_rules">Peraturan</span>
                        </a>
                    </li>
                    @if(Route::has('vote'))
                        <li>
                            <a class="apx-drawer-link @if(request()->routeIs('vote')) active @endif" href="{{ route('vote') }}">
                                <img src="{{ theme_asset('img/pixel/star.svg') }}" alt="" width="18" height="18" class="apx-px-icon">
                                <span data-i18n="nav_vote">Vote</span>
                            </a>
                        </li>
                    @endif
                </ul>
            </nav>
        </div>

        <div class="pt-3 border-top d-grid gap-2" style="border-color: var(--apx-border) !important;">
            <div class="d-flex align-items-center justify-content-between">
                <span class="small fw-semibold">Bahasa</span>
                <div class="d-flex gap-1" role="group" aria-label="Pilih Bahasa">
                    <button type="button" class="apx-icon-btn apx-lang-choice active" data-apx-lang="id">ID</button>
                    <button type="button" class="apx-icon-btn apx-lang-choice" data-apx-lang="en">EN</button>
                </div>
            </div>

            <a href="https://discord.gg/apexsions" target="_blank" rel="noopener noreferrer" class="apx-btn apx-btn-outline w-100">
                <i class="bi bi-discord" aria-hidden="true"></i> Discord
            </a>

            @auth
                <a href="{{ route('profile.index') }}" class="apx-btn apx-btn-gold w-100" data-i18n="nav_profile">Profil Pemain</a>
                <form action="{{ route('logout') }}" method="POST">
                    @csrf
                    <button type="submit" class="apx-btn apx-btn-outline w-100 text-danger" data-i18n="nav_logout">Keluar</button>
                </form>
            @else
                <div class="d-grid gap-2" style="grid-template-columns: 1fr 1fr;">
                    <a href="{{ route('login') }}" class="apx-btn apx-btn-outline" data-i18n="nav_login">Masuk</a>
                    <a href="{{ route('register') }}" class="apx-btn apx-btn-gold" data-i18n="nav_register">Daftar</a>
                </div>
            @endauth
        </div>
    </div>
</div>
