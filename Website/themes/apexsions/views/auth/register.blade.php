@extends('layouts.app')

@section('title', trans('auth.register') . ' | Apexsions')
@section('description', 'Buat akun portal resmi Apexsions untuk menautkan karakter Minecraft Java & Bedrock, klaim bonus harian, dan mengakses toko resmi.')

@section('content')
@php
    $logoVersion = @filemtime(public_path('assets/themes/apexsions/img/logo.png')) ?: '4';
@endphp

    <nav aria-label="Breadcrumb">
        <ol class="apx-breadcrumb">
            <li><a href="{{ route('home') }}" data-i18n="nav_home">Beranda</a></li>
            <li aria-hidden="true">/</li>
            <li class="text-main fw-semibold" aria-current="page" data-i18n="auth_reg_title">{{ trans('auth.register') }}</li>
        </ol>
    </nav>

    <section class="apx-auth-stage" aria-labelledby="auth-register-heading">
        <!-- Form Panel First in DOM: Keeps Submit Button Accessible Above Mobile Keyboards -->
        <div class="apx-panel apx-auth-panel">
            <header class="apx-auth-panel-head">
                <div class="apx-auth-brand-inline">
                    <img src="{{ theme_asset('img/logo.png') }}&amp;v={{ $logoVersion }}" alt="Apexsions" width="44" height="44" class="apx-auth-logo-sm">
                    <div>
                        <h1 id="auth-register-heading" data-i18n="auth_reg_heading">Buat Akun Warga Apexsions</h1>
                        <p data-i18n="auth_reg_sub">Gunakan nickname Minecraft kamu agar penautan /link berjalan lebih cepat.</p>
                    </div>
                </div>
            </header>

            <ol class="apx-auth-steps" aria-label="Tahapan Pendaftaran">
                <li class="is-active" aria-current="step">
                    <span class="apx-auth-step-dot">1</span>
                    <span data-i18n="auth_step_1">Data Akun</span>
                </li>
                <li>
                    <span class="apx-auth-step-dot">2</span>
                    <span data-i18n="auth_step_2">Tautkan /link</span>
                </li>
                <li>
                    <span class="apx-auth-step-dot">3</span>
                    <span data-i18n="auth_step_3">Mulai Main</span>
                </li>
            </ol>

            <form method="POST" action="{{ route('register') }}" id="register-form" data-apx-validate-form data-apx-submit-lock data-loading-text="Memproses Registrasi...">
                @csrf

                <div class="apx-field">
                    <label class="apx-label" for="name" data-i18n="auth_reg_name_label">{{ trans('auth.name') }}</label>
                    <span id="reg-name-hint" class="apx-field-hint" data-i18n="auth_reg_name_hint">Samakan dengan nickname Minecraft Java atau Bedrock kamu.</span>
                    <input id="name"
                           type="text"
                           class="apx-input @error('name') is-invalid @enderror"
                           name="name"
                           value="{{ old('name') }}"
                           placeholder="Nickname in-game Minecraft kamu"
                           data-i18n-placeholder="auth_reg_ign_ph"
                           required
                           minlength="3"
                           maxlength="25"
                           autocomplete="username"
                           spellcheck="false"
                           autocapitalize="none"
                           autocorrect="off"
                           enterkeyhint="next"
                           autofocus
                           aria-describedby="reg-name-hint"
                           data-error="reg-name-error"
                           @error('name') aria-invalid="true" @else aria-invalid="false" @enderror>

                    <div id="reg-name-error" class="apx-client-error" data-i18n="auth_err_name_req">Isi nama akun minimal 3 karakter.</div>
                    @error('name')
                        <div class="apx-field-error" role="alert">{{ $message }}</div>
                    @enderror
                </div>

                <div class="apx-field">
                    <label class="apx-label" for="email" data-i18n="auth_reg_email_label">{{ trans('auth.email') }}</label>
                    <input id="email"
                           type="email"
                           class="apx-input @error('email') is-invalid @enderror"
                           name="email"
                           value="{{ old('email') }}"
                           placeholder="nama@email.com"
                           data-i18n-placeholder="auth_reg_email_ph"
                           required
                           autocomplete="email"
                           spellcheck="false"
                           enterkeyhint="next"
                           data-error="reg-email-error"
                           @error('email') aria-invalid="true" @else aria-invalid="false" @enderror>

                    <div id="reg-email-error" class="apx-client-error" data-i18n="auth_err_email_fmt">Masukkan alamat email yang valid, contoh: kamu@email.com.</div>
                    @error('email')
                        <div class="apx-field-error" role="alert">{{ $message }}</div>
                    @enderror
                </div>

                <div class="apx-field">
                    <label class="apx-label" for="password" data-i18n="auth_reg_pass_label">{{ trans('auth.password') }}</label>
                    <span id="reg-pass-hint" class="apx-field-hint" data-i18n="auth_reg_pass_hint">Minimal 8 karakter. Disarankan memakai kombinasi huruf dan angka.</span>
                    <div class="apx-pw-wrap">
                        <input id="password"
                               type="password"
                               class="apx-input @error('password') is-invalid @enderror"
                               name="password"
                               placeholder="Minimal 8 karakter"
                               data-i18n-placeholder="auth_reg_pass_ph"
                               required
                               minlength="8"
                               autocomplete="new-password"
                               enterkeyhint="next"
                               aria-describedby="reg-pass-hint"
                               data-error="reg-pass-error"
                               @error('password') aria-invalid="true" @else aria-invalid="false" @enderror>
                        <button type="button"
                                class="apx-pw-toggle"
                                data-apx-pw-toggle="password"
                                aria-pressed="false"
                                aria-label="Tampilkan password">
                            <i class="bi bi-eye" aria-hidden="true"></i>
                        </button>
                    </div>
                    <div id="reg-pass-error" class="apx-client-error" data-i18n="auth_err_pass_min">Kata sandi harus terdiri dari minimal 8 karakter.</div>
                    @error('password')
                        <div class="apx-field-error" role="alert">{{ $message }}</div>
                    @enderror
                </div>

                <div class="apx-field">
                    <label class="apx-label" for="password-confirm" data-i18n="auth_reg_confirm_label">{{ trans('auth.confirm_password') }}</label>
                    <div class="apx-pw-wrap">
                        <input id="password-confirm"
                               type="password"
                               class="apx-input"
                               name="password_confirmation"
                               placeholder="Ulangi kata sandi"
                               data-i18n-placeholder="auth_reg_confirm_ph"
                               required
                               minlength="8"
                               autocomplete="new-password"
                               enterkeyhint="done"
                               data-apx-match-target="password"
                               data-error="reg-confirm-error"
                               aria-invalid="false">
                        <button type="button"
                                class="apx-pw-toggle"
                                data-apx-pw-toggle="password-confirm"
                                aria-pressed="false"
                                aria-label="Tampilkan konfirmasi password">
                            <i class="bi bi-eye" aria-hidden="true"></i>
                        </button>
                    </div>
                    <div id="reg-confirm-error" class="apx-client-error" data-i18n="auth_err_pass_match">Konfirmasi kata sandi harus sama persis.</div>
                </div>

                @if($registerConditions !== null)
                    <div class="apx-field">
                        <label class="apx-check-row" for="conditions">
                            <input class="apx-check-input @error('conditions') is-invalid @enderror" type="checkbox" name="conditions" id="conditions" required @checked(old('conditions'))>
                            <span>{{ $registerConditions }}</span>
                        </label>
                        @error('conditions')
                            <div class="apx-field-error" role="alert">{{ $message }}</div>
                        @enderror
                    </div>
                @endif

                @include('elements.captcha', ['center' => true])

                <button type="submit" class="apx-btn apx-btn-primary apx-btn-tactile w-100 mt-3" id="register-submit-btn">
                    <i class="bi bi-check2-circle" aria-hidden="true"></i>
                    <span data-i18n="auth_reg_btn">{{ trans('auth.register') }}</span>
                </button>
            </form>

            <footer class="apx-auth-panel-foot">
                <span data-i18n="auth_reg_has_account">Sudah memiliki akun?</span>
                <a href="{{ route('login') }}" class="apx-auth-switch-link" data-i18n="auth_reg_login_link">Masuk sekarang</a>
            </footer>
        </div>

        <!-- Sovereign Showcase Panel (Left on Desktop, Below Form on Mobile) -->
        <aside class="apx-auth-showcase" aria-label="Panduan Mulai di Apexsions">
            <img src="{{ theme_asset('img/home-panorama.webp') }}" alt="" class="apx-auth-showcase-bg" width="960" height="540" loading="lazy">

            <div class="apx-auth-showcase-body">
                <div class="apx-auth-crest-lockup">
                    <img src="{{ theme_asset('img/logo.png') }}&amp;v={{ $logoVersion }}" alt="Apexsions Crest" width="54" height="54" class="apx-auth-crest-img">
                    <div>
                        <strong class="apx-auth-crest-name">Apexsions</strong>
                        <span class="apx-auth-crest-tag">The Peak Civilizations</span>
                    </div>
                </div>

                <h2 class="apx-auth-showcase-title" data-i18n="auth_showcase_reg_title">Mulai Perjalanan di Tiga Kerajaan</h2>
                <p class="apx-auth-showcase-desc" data-i18n="auth_showcase_reg_desc">Setelah mendaftar, buka halaman /link untuk menyambungkan karakter Minecraft kamu dalam waktu kurang dari satu menit.</p>

                <ul class="apx-auth-perk-list">
                    <li>
                        <span class="apx-auth-perk-icon">
                            <img src="{{ theme_asset('img/pixel/compass.svg') }}" alt="" width="24" height="24" class="apx-pixel-art">
                        </span>
                        <div>
                            <strong data-i18n="auth_reg_perk_1_title">Dukungan Java &amp; Bedrock</strong>
                            <span data-i18n="auth_reg_perk_1_desc">Satu akun web bisa menautkan 1 karakter Java dan 1 karakter Bedrock sekaligus.</span>
                        </div>
                    </li>
                    <li>
                        <span class="apx-auth-perk-icon">
                            <img src="{{ theme_asset('img/pixel/trophy.svg') }}" alt="" width="24" height="24" class="apx-pixel-art">
                        </span>
                        <div>
                            <strong data-i18n="auth_reg_perk_2_title">Papan Peringkat &amp; Profil Publik</strong>
                            <span data-i18n="auth_reg_perk_2_desc">Tampilkan gelar, kasta, dan peringkat realm kamu di halaman profil UUID resmi.</span>
                        </div>
                    </li>
                    <li>
                        <span class="apx-auth-perk-icon">
                            <img src="{{ theme_asset('img/pixel/key.svg') }}" alt="" width="24" height="24" class="apx-pixel-art">
                        </span>
                        <div>
                            <strong data-i18n="auth_reg_perk_3_title">Auto-Reward Vote &amp; Toko Resmi</strong>
                            <span data-i18n="auth_reg_perk_3_desc">Semua hadiah vote dan paket toko terkirim otomatis bahkan saat kamu offline.</span>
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
