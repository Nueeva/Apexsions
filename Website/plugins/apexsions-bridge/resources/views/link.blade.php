@extends('layouts.app')

@section('title', 'Tautkan Akun Minecraft')

@php
    $pinData = session('success_pin');
    $hasVerified = $accounts->contains(fn ($a) => $a->isVerified());
    $step1State = ($pinData || $hasVerified) ? 'done' : 'active';
    $step2State = $pinData ? 'done' : ($hasVerified ? 'done' : 'todo');
    $step3State = $pinData ? 'active' : ($hasVerified ? 'done' : 'todo');

    $pinSecondsLeft = 0;
    if ($pinData && !empty($pinData['expires_at'])) {
        try {
            $pinSecondsLeft = (int) max(0, \Illuminate\Support\Carbon::now()->diffInSeconds(\Illuminate\Support\Carbon::parse($pinData['expires_at']), false));
        } catch (\Throwable $e) {
            $pinSecondsLeft = 300;
        }
    }
    $pinMins = (int) floor($pinSecondsLeft / 60);
    $pinSecs = (int) ($pinSecondsLeft % 60);
    $selectedEdition = old('edition', 'JAVA');
@endphp

@section('content')
<nav aria-label="Breadcrumb">
    <ol class="apx-breadcrumb">
        <li><a href="{{ route('home') }}" data-i18n="nav_home">Beranda</a></li>
        <li aria-hidden="true">/</li>
        <li><a href="{{ url('/profile') }}" data-i18n="profile_title">Profil Pengguna</a></li>
        <li aria-hidden="true">/</li>
        <li class="text-main fw-semibold" aria-current="page" data-i18n="link_header_title">Tautkan Akun Minecraft</li>
    </ol>
</nav>

<header class="apx-page-head apx-profile-head">
    <div>
        <h1 data-i18n="link_header_title">Tautkan Akun Minecraft</h1>
        <p data-i18n="link_header_sub">Hubungkan akun Java Edition atau Bedrock Edition untuk sinkronisasi rank, hadiah harian, dan profil 3D.</p>
    </div>
    <div class="apx-profile-head-actions">
        <a href="{{ url('/profile') }}" class="apx-btn apx-btn-secondary apx-btn-sm">
            <i class="bi bi-arrow-left" aria-hidden="true"></i>
            <span data-i18n="link_back_profile">Kembali ke Profil</span>
        </a>
    </div>
</header>

<!-- Visual 3-Step Linking Stepper -->
<nav aria-label="Langkah Penautan Akun" class="apx-link-stepper">
    <ol class="apx-stepper-list">
        <li class="apx-step-item is-{{ $step1State }}" @if($step1State === 'active') aria-current="step" @endif>
            <span class="apx-step-num" aria-hidden="true">
                @if($step1State === 'done') <i class="bi bi-check-lg"></i> @else 1 @endif
            </span>
            <div>
                <strong data-i18n="link_step1_title">Pilih Edisi &amp; Username</strong>
                <span data-i18n="link_step1_sub">Java Edition atau Bedrock</span>
            </div>
        </li>
        <li class="apx-step-item is-{{ $step2State }}" @if($step2State === 'active') aria-current="step" @endif>
            <span class="apx-step-num" aria-hidden="true">
                @if($step2State === 'done') <i class="bi bi-check-lg"></i> @else 2 @endif
            </span>
            <div>
                <strong data-i18n="link_step2_title">Ambil Kode PIN 6 Digit</strong>
                <span data-i18n="link_step2_sub">Berlaku selama 5 menit</span>
            </div>
        </li>
        <li class="apx-step-item is-{{ $step3State }}" @if($step3State === 'active') aria-current="step" @endif>
            <span class="apx-step-num" aria-hidden="true">
                @if($step3State === 'done') <i class="bi bi-check-lg"></i> @else 3 @endif
            </span>
            <div>
                <strong data-i18n="link_step3_title">Jalankan /link di Server</strong>
                <span data-i18n="link_step3_sub">Verifikasi otomatis seketika</span>
            </div>
        </li>
    </ol>
</nav>

<!-- Active PIN Command Card -->
@if($pinData)
    <section class="apx-pin-banner" aria-labelledby="apxPinBannerTitle">
        <div class="apx-pin-banner-head">
            <div class="apx-pin-title-group">
                <img src="{{ theme_asset('img/pixel/key.svg') }}" alt="" width="30" height="30" class="apx-px-icon apx-px-icon--md">
                <div>
                    <h2 id="apxPinBannerTitle" data-i18n="link_pin_success_title">Kode PIN Verifikasi Siap Dipakai</h2>
                    <p data-i18n-html="link_pin_success_sub">
                        Masuk ke server Minecraft Apexsions dan jalankan perintah berikut dalam waktu <strong>5 menit</strong>:
                    </p>
                </div>
            </div>
            <span class="apx-tag apx-tag--gold apx-mono" id="apxPinCountdown" data-seconds="{{ $pinSecondsLeft }}">
                <i class="bi bi-clock" aria-hidden="true"></i>
                <span>{{ sprintf('%02d:%02d', $pinMins, $pinSecs) }}</span>
            </span>
        </div>

        <div class="apx-pin-cmd-row">
            <code class="apx-pin-code">/link {{ $pinData['code'] }}</code>
            <button type="button"
                    class="apx-btn apx-btn-primary apx-btn-tactile"
                    data-apx-copy="/link {{ $pinData['code'] }}">
                <i class="bi bi-copy" aria-hidden="true"></i>
                <span data-apx-copy-label="true" data-i18n="link_pin_copy">Salin Perintah</span>
            </button>
        </div>

        <div class="apx-pin-meta">
            <span>
                <span data-i18n="link_pin_target_user">Username target:</span>
                <strong>{{ $pinData['username'] }}</strong>
            </span>
            <span class="apx-pin-sep" aria-hidden="true">&middot;</span>
            <span>
                <span data-i18n="link_pin_valid_until">Berlaku hingga:</span>
                <span class="apx-mono">{{ $pinData['expires_at'] }}</span>
            </span>
            <span class="apx-pin-sep" aria-hidden="true">&middot;</span>
            <button type="button" class="apx-inline-copy-btn" data-apx-copy="apexsions.com:32348">
                <i class="bi bi-copy" aria-hidden="true"></i>
                <span data-apx-copy-label="true">apexsions.com:32348</span>
            </button>
        </div>
    </section>
@endif

<!-- 2-Column Main Workspace -->
<div class="apx-link-grid">
    <!-- Left Column: Link New Account Form -->
    <section class="apx-panel apx-form-card" aria-labelledby="linkFormHeading">
        <div class="apx-form-card-head">
            <h2 id="linkFormHeading" data-i18n="link_form_title">Tautkan Akun Baru</h2>
            <p data-i18n="link_form_sub">Pilih platform yang Anda gunakan saat bermain di Apexsions, lalu masukkan username in-game persis seperti di dalam server.</p>
        </div>

        <form action="{{ route('apexsions-bridge.link.pin') }}" method="POST" aria-labelledby="linkFormHeading" data-apx-link-form data-apx-validate-form>
            @csrf

            <fieldset class="apx-edition-fieldset">
                <legend class="apx-label" data-i18n="link_lbl_edition">Edisi Minecraft</legend>
                <div class="apx-edition-grid">
                    <div class="apx-edition-option">
                        <input class="visually-hidden"
                               type="radio"
                               name="edition"
                               id="editionJava"
                               value="JAVA"
                               @checked($selectedEdition !== 'BEDROCK')>
                        <label class="apx-edition-card" for="editionJava">
                            <span class="apx-edition-icon"><i class="bi bi-pc-display" aria-hidden="true"></i></span>
                            <span class="apx-edition-copy">
                                <strong>Java Edition</strong>
                                <small data-i18n="link_opt_java">PC / Mac / Linux</small>
                            </span>
                            <span class="apx-edition-check" aria-hidden="true"><i class="bi bi-check-circle-fill"></i></span>
                        </label>
                    </div>

                    <div class="apx-edition-option">
                        <input class="visually-hidden"
                               type="radio"
                               name="edition"
                               id="editionBedrock"
                               value="BEDROCK"
                               @checked($selectedEdition === 'BEDROCK')>
                        <label class="apx-edition-card" for="editionBedrock">
                            <span class="apx-edition-icon"><i class="bi bi-phone" aria-hidden="true"></i></span>
                            <span class="apx-edition-copy">
                                <strong>Bedrock Edition</strong>
                                <small data-i18n="link_opt_bedrock">HP / Console / Windows</small>
                            </span>
                            <span class="apx-edition-check" aria-hidden="true"><i class="bi bi-check-circle-fill"></i></span>
                        </label>
                    </div>
                </div>
                @error('edition')
                    <span class="apx-field-error" role="alert">{{ $message }}</span>
                @enderror
            </fieldset>

            <div class="apx-field">
                <label for="usernameInput" class="apx-label" data-i18n="link_lbl_username">Minecraft Username</label>
                <span id="usernameFormatHint" class="apx-field-hint" data-i18n="link_floodgate_hint">
                    3 sampai 32 karakter (huruf, angka, garis bawah). Pemain Bedrock boleh memakai prefix titik (.) atau bintang (*).
                </span>
                <input type="text"
                       name="username"
                       id="usernameInput"
                       class="apx-input @error('username') is-invalid @enderror"
                       value="{{ old('username') }}"
                       minlength="3"
                       maxlength="32"
                       pattern="[a-zA-Z0-9_.*]+"
                       autocomplete="username"
                       autocorrect="off"
                       autocapitalize="none"
                       spellcheck="false"
                       enterkeyhint="done"
                       aria-describedby="usernameFormatHint"
                       @error('username') aria-invalid="true" @enderror
                       placeholder="Contoh: Steve atau .Steve"
                       data-i18n-placeholder="link_ph_username"
                       required>
                @error('username')
                    <span class="apx-field-error" role="alert">{{ $message }}</span>
                @enderror
            </div>

            <button type="submit" class="apx-btn apx-btn-primary apx-btn-tactile w-100">
                <i class="bi bi-key-fill" aria-hidden="true"></i>
                <span data-i18n="link_btn_get_pin">Dapatkan Kode PIN Verifikasi</span>
            </button>
        </form>
    </section>

    <!-- Right Column: Connected Accounts + Quick Guide -->
    <aside class="apx-link-side" aria-label="Status Akun Terhubung">
        <div class="apx-panel">
            <div class="apx-panel-head">
                <h2 data-i18n="link_connected_title">Akun Terhubung Saat Ini</h2>
                <span class="apx-tag apx-mono">{{ $accounts->count() }} / 2</span>
            </div>

            <div class="apx-linked-list-wrap">
                @if($accounts->isEmpty())
                    <div class="apx-linked-empty">
                        <i class="bi bi-person-plus" aria-hidden="true"></i>
                        <p data-i18n="link_empty_text">Belum ada akun Minecraft yang ditautkan ke akun web ini.</p>
                    </div>
                @else
                    <ul class="apx-linked-list">
                        @foreach($accounts as $acc)
                            @php
                                $accIsBedrock = strtoupper($acc->edition ?? 'JAVA') === 'BEDROCK';
                                $avatarId = (!$accIsBedrock && ($acc->minecraft_uuid || $acc->minecraft_username))
                                    ? ($acc->minecraft_uuid ?: $acc->minecraft_username)
                                    : 'MHF_Steve';
                            @endphp
                            <li class="apx-linked-item">
                                <div class="apx-linked-user">
                                    <img src="https://mc-heads.net/avatar/{{ rawurlencode($avatarId) }}/48"
                                         alt="{{ $acc->minecraft_username }}"
                                         class="apx-linked-avatar"
                                         width="44"
                                         height="44"
                                         loading="lazy"
                                         decoding="async">
                                    <div>
                                        <div class="apx-linked-name">{{ $acc->minecraft_username }}</div>
                                        <div class="apx-linked-badges">
                                            @if($acc->isVerified())
                                                <span class="apx-tag apx-tag--online">
                                                    <i class="bi bi-check2" aria-hidden="true"></i>
                                                    <span data-i18n="link_badge_verified">Terverifikasi</span>
                                                </span>
                                            @else
                                                <span class="apx-tag apx-tag--warn">
                                                    <i class="bi bi-hourglass-split" aria-hidden="true"></i>
                                                    <span data-i18n="link_badge_pending">Menunggu /link</span>
                                                </span>
                                            @endif
                                            <span class="apx-tag">{{ $accIsBedrock ? 'Bedrock Edition' : 'Java Edition' }}</span>
                                        </div>
                                    </div>
                                </div>

                                <button type="button"
                                        class="apx-btn apx-btn-danger apx-btn-sm"
                                        data-apx-unlink-open
                                        data-unlink-action="{{ route('apexsions-bridge.link.unlink', $acc) }}"
                                        data-unlink-name="{{ $acc->minecraft_username }}">
                                    <i class="bi bi-trash" aria-hidden="true"></i>
                                    <span data-i18n="link_btn_unlink">Lepas</span>
                                </button>
                            </li>
                        @endforeach
                    </ul>
                @endif
            </div>
        </div>

        <div class="apx-panel apx-link-tips">
            <h3 data-i18n="link_tips_title">Catatan Penautan</h3>
            <ul>
                <li data-i18n="link_tip_1">Satu akun web dapat menautkan maksimal 1 akun Java Edition dan 1 akun Bedrock Edition.</li>
                <li data-i18n="link_tip_2">PIN berlaku 5 menit. Jika habis, cukup klik tombol buat PIN lagi.</li>
                <li>
                    <span data-i18n="link_tip_server">Alamat server Java &amp; Bedrock:</span>
                    <button type="button" class="apx-inline-copy-btn" data-apx-copy="apexsions.com:32348">
                        <code data-apx-copy-label="true">apexsions.com:32348</code>
                        <i class="bi bi-copy" aria-hidden="true"></i>
                    </button>
                </li>
            </ul>
        </div>
    </aside>
</div>

<!-- Native <dialog> for Safe Unlink Confirmation -->
<dialog id="apxLinkUnlinkDialog" class="apx-dialog apx-dialog--danger" closedby="any" aria-labelledby="apxLinkUnlinkTitle">
    <div class="apx-dialog-head">
        <h2 id="apxLinkUnlinkTitle">
            <i class="bi bi-exclamation-triangle-fill" aria-hidden="true"></i>
            <span data-i18n="link_unlink_modal_title">Lepas Tautan Minecraft?</span>
        </h2>
        <button type="button" class="apx-dialog-close" data-apx-dialog-close aria-label="Tutup dialog">
            <i class="bi bi-x-lg" aria-hidden="true"></i>
        </button>
    </div>

    <div class="apx-dialog-body">
        <p class="mb-0">
            <span data-i18n="link_unlink_modal_prefix">Yakin ingin melepas akun</span>
            <strong id="apxLinkUnlinkTarget">-</strong>
            <span data-i18n="link_unlink_modal_suffix">dari akun portal web ini? Anda bisa menautkannya kembali kapan saja.</span>
        </p>
    </div>

    <div class="apx-dialog-foot">
        <button type="button" class="apx-btn apx-btn-secondary" data-apx-dialog-close autofocus data-i18n="profile_modal_btn_cancel">Batal</button>
        <form id="apxLinkUnlinkForm" action="#" method="POST">
            @csrf
            @method('DELETE')
            <button type="submit" class="apx-btn apx-btn-danger">
                <i class="bi bi-trash" aria-hidden="true"></i>
                <span data-i18n="link_btn_unlink">Lepas</span>
            </button>
        </form>
    </div>
</dialog>
@endsection
