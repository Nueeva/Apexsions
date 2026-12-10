@extends('layouts.app')

@section('title', trans('auth.login') . ' | Apexsions')
@section('description', 'Masuk ke portal resmi Apexsions untuk mengelola profil 3D, menautkan akun Minecraft, klaim bonus harian, dan transaksi toko.')

@section('content')
@php
    $logoVersion = @filemtime(public_path('assets/themes/apexsions/img/logo.png')) ?: '4';
@endphp

    <nav aria-label="Breadcrumb">
        <ol class="apx-breadcrumb">
            <li><a href="{{ route('home') }}" data-i18n="nav_home">Beranda</a></li>
            <li aria-hidden="true">/</li>
            <li class="text-main fw-semibold" aria-current="page" data-i18n="auth_login_title">{{ trans('auth.login') }}</li>
        </ol>
    </nav>

    <section class="apx-auth-stage" aria-labelledby="auth-login-heading">
        <!-- Form Panel First in DOM: Keeps Submit Button Above Mobile Keyboards -->
        <div class="apx-panel apx-auth-panel">
            <header class="apx-auth-panel-head">
                <div class="apx-auth-brand-inline">
                    <img src="{{ theme_asset('img/logo.png') }}&amp;v={{ $logoVersion }}" alt="Apexsions" width="44" height="44" class="apx-auth-logo-sm">
                    <div>
                        <h1 id="auth-login-heading" data-i18n="auth_login_heading">Masuk ke Portal Apexsions</h1>
                        <p data-i18n="auth_login_sub">Gunakan email atau username terdaftar untuk membuka profil dan layanan realm.</p>
                    </div>
                </div>
            </header>

            <form method="POST" action="{{ route('login') }}" id="login-form" data-apx-validate-form data-apx-submit-lock data-loading-text="Memproses...">
                @csrf

                <div class="apx-field">
                    <label class="apx-label" for="email" data-i18n="auth_login_email_label">Email atau Username</label>
                    <input id="email"
                           type="text"
                           class="apx-input @error('email') is-invalid @enderror"
                           name="email"
                           value="{{ old('email') }}"
                           placeholder="nama@email.com atau username"
                           data-i18n-placeholder="auth_login_email_ph"
                           required
                           autocomplete="username"
                           spellcheck="false"
                           autocapitalize="none"
                           autocorrect="off"
                           enterkeyhint="next"
                           autofocus
                           data-error="login-email-error"
                           @error('email') aria-invalid="true" aria-describedby="login-email-server-error" @else aria-invalid="false" @enderror>

                    <div id="login-email-error" class="apx-client-error" data-i18n="auth_err_email_req">Masukkan email atau username akun kamu.</div>
                    @error('email')
                        <div id="login-email-server-error" class="apx-field-error" role="alert">{{ $message }}</div>
                    @enderror
                </div>

                <div class="apx-field">
                    <div class="apx-auth-label-row">
                        <label class="apx-label" for="password" data-i18n="auth_login_pass_label">{{ trans('auth.password') }}</label>
                        @if(Route::has('password.request'))
                            <a class="apx-auth-inline-link" href="{{ route('password.request') }}" data-i18n="auth_forgot_pass">
                                {{ trans('auth.forgot_password') }}
                            </a>
                        @endif
                    </div>
                    <div class="apx-pw-wrap">
                        <input id="password"
                               type="password"
                               class="apx-input @error('password') is-invalid @enderror"
                               name="password"
                               placeholder="Masukkan kata sandi akun"
                               data-i18n-placeholder="auth_login_pass_ph"
                               required
                               autocomplete="current-password"
                               enterkeyhint="done"
                               data-error="login-pass-error"
                               @error('password') aria-invalid="true" aria-describedby="login-pass-server-error" @else aria-invalid="false" @enderror>
                        <button type="button"
                                class="apx-pw-toggle"
                                data-apx-pw-toggle="password"
                                aria-pressed="false"
                                aria-label="Tampilkan password">
                            <i class="bi bi-eye" aria-hidden="true"></i>
                        </button>
                    </div>
                    <div id="login-pass-error" class="apx-client-error" data-i18n="auth_err_pass_req">Kata sandi wajib diisi.</div>
                    @error('password')
                        <div id="login-pass-server-error" class="apx-field-error" role="alert">{{ $message }}</div>
                    @enderror
                </div>

                <label class="apx-check-row" for="remember">
                    <input class="apx-check-input" type="checkbox" name="remember" id="remember" @checked(old('remember'))>
                    <span data-i18n="auth_remember">{{ trans('auth.remember') }}</span>
                </label>

                @includeWhen($captcha, 'elements.captcha', ['center' => true])

                <button type="submit" class="apx-btn apx-btn-primary apx-btn-tactile w-100 mt-3" id="login-submit-btn">
                    <i class="bi bi-box-arrow-in-right" aria-hidden="true"></i>
                    <span data-i18n="auth_login_btn">{{ trans('auth.login') }}</span>
                </button>
            </form>

            <footer class="apx-auth-panel-foot">
                <span data-i18n="auth_login_no_account">Belum memiliki akun?</span>
                <a href="{{ route('register') }}" class="apx-auth-switch-link" data-i18n="auth_login_register_link">Daftar sekarang</a>
            </footer>
        </div>

        <!-- Sovereign Showcase Panel (Left on Desktop, Below Form on Mobile) -->
        <aside class="apx-auth-showcase" aria-label="Keuntungan Akun Apexsions">
            <img src="{{ theme_asset('img/home-panorama.webp') }}" alt="" class="apx-auth-showcase-bg" width="960" height="540" loading="lazy">

            <div class="apx-auth-showcase-body">
                <div class="apx-auth-crest-lockup">
                    <img src="{{ theme_asset('img/logo.png') }}&amp;v={{ $logoVersion }}" alt="Apexsions Crest" width="54" height="54" class="apx-auth-crest-img">
                    <div>
                        <strong class="apx-auth-crest-name">Apexsions</strong>
                        <span class="apx-auth-crest-tag">The Peak Civilizations</span>
                    </div>
                </div>

                <h2 class="apx-auth-showcase-title" data-i18n="auth_showcase_login_title">Satu Akun untuk Web &amp; Realm In-Game</h2>
                <p class="apx-auth-showcase-desc" data-i18n="auth_showcase_login_desc">Tautkan karakter Java atau Bedrock kamu lewat WebBridge resmi dan pantau seluruh progres kerajaan langsung dari browser.</p>

                <ul class="apx-auth-perk-list">
                    <li>
                        <span class="apx-auth-perk-icon">
                            <img src="{{ theme_asset('img/pixel/crown.svg') }}" alt="" width="24" height="24" class="apx-pixel-art">
                        </span>
                        <div>
                            <strong data-i18n="auth_perk_1_title">Profil 3D &amp; Sinkronisasi Kasta</strong>
                            <span data-i18n="auth_perk_1_desc">Tampilkan skin 3D, level, saldo Rupiah, dan status kerajaan secara real-time.</span>
                        </div>
                    </li>
                    <li>
                        <span class="apx-auth-perk-icon">
                            <img src="{{ theme_asset('img/pixel/chest.svg') }}" alt="" width="24" height="24" class="apx-pixel-art">
                        </span>
                        <div>
                            <strong data-i18n="auth_perk_2_title">Hadiah Harian &amp; Auto-Reward Vote</strong>
                            <span data-i18n="auth_perk_2_desc">Klaim +Rp 5.000 &amp; +25 EXP tiap 24 jam plus kunci peti dari halaman vote.</span>
                        </div>
                    </li>
                    <li>
                        <span class="apx-auth-perk-icon">
                            <img src="{{ theme_asset('img/pixel/shield.svg') }}" alt="" width="24" height="24" class="apx-pixel-art">
                        </span>
                        <div>
                            <strong data-i18n="auth_perk_3_title">Kontrol Keamanan AuthMe</strong>
                            <span data-i18n="auth_perk_3_desc">Ganti kata sandi lobi in-game kapan saja langsung dari dashboard keamanan web.</span>
                        </div>
                    </li>
                </ul>

                <div class="apx-auth-connect-box">
                    <div class="apx-auth-connect-row">
                        <span class="apx-auth-connect-label">Java 26.3</span>
                        <button type="button" class="apx-auth-copy-pill" data-apx-copy="apexsions.com">
                            <span class="apx-mono">apexsions.com</span>
                            <i class="bi bi-copy" aria-hidden="true"></i>
                        </button>
                    </div>
                    <div class="apx-auth-connect-row">
                        <span class="apx-auth-connect-label">Bedrock</span>
                        <button type="button" class="apx-auth-copy-pill" data-apx-copy="play.apexsions.com:25089">
                            <span class="apx-mono">play.apexsions.com:25089</span>
                            <i class="bi bi-copy" aria-hidden="true"></i>
                        </button>
                    </div>
                </div>
            </div>
        </aside>
    </section>
@endsection
