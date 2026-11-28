@extends('layouts.app')

@section('title', 'Apexsions | Minecraft Survival & Kingdom Indonesia')
@section('description', 'Bermain Minecraft Survival di tiga kerajaan Apexsions. Gabung dari Minecraft Java atau Bedrock di apexsions.com:32348.')

@section('content')
@php
    $kingdoms = [
        ['name' => 'Zenithar', 'image' => 'zenithar', 'region' => 'Pegunungan timur'],
        ['name' => 'Solterra', 'image' => 'solterra', 'region' => 'Dataran vulkanik'],
        ['name' => 'Sylvamoor', 'image' => 'sylvamoor', 'region' => 'Hutan barat'],
    ];

    $wikiEnabled = plugins()->isEnabled('wiki');
    $shopEnabled = plugins()->isEnabled('shop');
    $mapEnabled = plugins()->isEnabled('apexsions-bridge')
        && \Azuriom\Plugin\ApexsionsBridge\Services\ServerMapService::isMapEnabled();
@endphp

<div class="apx-front">
    <section class="apx-front-hero" aria-labelledby="home-title">
        <picture class="apx-front-panorama">
            <source media="(max-width: 767px)" srcset="{{ theme_asset('img/home-panorama-mobile.webp') }}">
            <img src="{{ theme_asset('img/home-panorama.webp') }}" width="1376" height="768" fetchpriority="high" alt="">
        </picture>

        <div class="apx-front-wrap apx-front-hero-content">
            <h1 id="home-title" lang="en">The Peak<br>Civilizations</h1>
            <p class="apx-front-lead" data-i18n="home_intro">Survival Minecraft di tiga kerajaan.</p>

            <div class="apx-front-actions">
                <button type="button" class="apx-front-primary" id="apxCopyAddress"
                        data-apx-copy="apexsions.com:32348" data-apx-copy-feedback="home-copy-feedback">
                    <i class="bi bi-copy" aria-hidden="true"></i>
                    <span data-i18n="home_copy_ip">Salin IP</span>
                    <code>apexsions.com:32348</code>
                </button>
                <a class="apx-front-text-link" href="#getting-started">
                    <span data-i18n="home_join_title">Cara bergabung</span>
                    <i class="bi bi-arrow-down" aria-hidden="true"></i>
                </a>
            </div>
            <output class="apx-front-copy-feedback" id="home-copy-feedback" role="status"></output>

            <p class="apx-front-telemetry">
                <span class="apx-front-live">
                    <span class="apx-front-status-dot" id="apxLiveDot" aria-hidden="true"></span>
                    <span id="apxLiveBadge" data-i18n="home_status_pending">Mengecek status</span>
                </span>
                <span id="apxPlayerNumbers" hidden>
                    <span id="apxOnlinePlayers"></span> <span data-i18n="home_status_players">pemain</span>
                </span>
                <span>Java &amp; Bedrock <span id="apxVersion">26.2</span></span>
            </p>
        </div>
    </section>

    <section class="apx-front-wrap apx-front-world" id="civilizations" aria-labelledby="world-title">
        <div class="apx-front-section-head">
            <h2 id="world-title" data-i18n="home_world_title">Tiga kerajaan</h2>
            @if($wikiEnabled)
                <a class="apx-front-text-link" href="{{ route('wiki.show', 'tiga-kerajaan') }}">
                    <span data-i18n="home_world_wiki">Panduan kerajaan</span>
                    <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                </a>
            @endif
        </div>

        <div class="apx-front-kingdoms">
            @foreach($kingdoms as $kingdom)
                <figure class="apx-front-kingdom">
                    <img src="{{ theme_asset('img/home-'.$kingdom['image'].'.webp') }}" width="576" height="416"
                         loading="lazy" decoding="async" alt="">
                    <figcaption>
                        <h3>{{ $kingdom['name'] }}</h3>
                        <span data-i18n="home_region_{{ $kingdom['image'] }}">{{ $kingdom['region'] }}</span>
                    </figcaption>
                </figure>
            @endforeach
        </div>

        @if($mapEnabled)
            <a class="apx-front-map" id="server-map" href="{{ \Azuriom\Plugin\ApexsionsBridge\Services\ServerMapService::getMapUrl() }}"
               target="_blank" rel="noopener noreferrer">
                <i class="bi bi-map" aria-hidden="true"></i>
                <span data-i18n="home_map">Buka peta dunia 3D</span>
                <i class="bi bi-box-arrow-up-right" aria-hidden="true"></i>
            </a>
        @endif

        <details class="apx-front-ranks" id="ranks">
            <summary><span data-i18n="home_rank_title">Hierarki kasta</span><i class="bi bi-chevron-down" aria-hidden="true"></i></summary>
            <ol class="apx-front-rank-list">
                @foreach(['The Ancestor', 'Architect', 'Overseer', 'Warden', 'Herald', 'Wanderer', 'Ascendant', 'Archon', 'Sovereign', 'Emperor', 'Sions'] as $rank)
                    <li>{{ $rank }}</li>
                @endforeach
            </ol>
            @if($wikiEnabled || $shopEnabled)
                <div class="apx-front-actions">
                    @if($wikiEnabled)
                        <a class="apx-front-text-link" href="{{ route('wiki.show', 'hierarki-kasta') }}">
                            <span data-i18n="home_rank_wiki">Panduan kasta</span><i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                        </a>
                    @endif
                    @if($shopEnabled)
                        <a class="apx-front-text-link" href="{{ route('shop.categories.show', 'rank-donatur') }}">
                            <span data-i18n="home_rank_shop">Rank donatur</span><i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                        </a>
                    @endif
                </div>
            @endif
        </details>
    </section>

    <section class="apx-front-join" id="getting-started" aria-labelledby="join-title">
        <div class="apx-front-wrap apx-front-join-layout">
            <div>
                <h2 id="join-title" data-i18n="home_join_title">Cara bergabung</h2>
                <p data-i18n="home_join_intro">Buka daftar server di Minecraft, lalu tambahkan alamat sesuai edisimu.</p>
                @if($wikiEnabled)
                    <a class="apx-front-text-link" href="{{ route('wiki.pages.show', ['panduan-pemula', 'panduan-15-menit-pertama']) }}">
                        <span data-i18n="home_join_guide">Panduan pemula</span>
                        <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                    </a>
                @endif
            </div>
            <div>
                <div class="apx-front-edition">
                    <div>
                        <h3>Java Edition</h3>
                        <code>apexsions.com:32348</code>
                    </div>
                    <button type="button" class="apx-front-copy-button" data-apx-copy="apexsions.com:32348" data-apx-copy-feedback="join-copy-feedback">
                        <i class="bi bi-copy" aria-hidden="true"></i>
                        <span data-i18n="home_copy_java">Salin Java</span>
                    </button>
                </div>
                <div class="apx-front-edition">
                    <div>
                        <h3>Bedrock Edition</h3>
                        <code>apexsions.com</code> <span class="apx-front-port">Port <code>32348</code></span>
                    </div>
                    <button type="button" class="apx-front-copy-button" data-apx-copy="IP: apexsions.com | Port: 32348" data-apx-copy-feedback="join-copy-feedback">
                        <i class="bi bi-copy" aria-hidden="true"></i>
                        <span data-i18n="home_copy_bedrock">Salin Bedrock</span>
                    </button>
                </div>
                <output class="apx-front-copy-feedback" id="join-copy-feedback" role="status"></output>
                <div class="apx-front-account">
                    <p data-i18n-html="home_join_link">Di lobi, ketik <code>/link</code> untuk menautkan akun.</p>
                    @auth
                        @if(plugins()->isEnabled('apexsions-bridge'))
                            <a class="apx-front-text-link" href="{{ route('apexsions-bridge.link.index') }}" data-i18n="nav_link_mc">Tautkan Minecraft</a>
                        @endif
                    @else
                        <a class="apx-front-text-link" href="{{ route('register') }}" data-i18n="nav_register">Daftar</a>
                    @endauth
                </div>
            </div>
        </div>
    </section>
</div>
@endsection
