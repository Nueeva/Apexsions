<div class="apx-footer-shell">
    <div class="apx-peaks-divider apx-peaks-divider--compact apx-peaks--to-footer" aria-hidden="true">
        <svg class="apx-peak-back" data-scroll-peak="-18" viewBox="0 0 1440 72" preserveAspectRatio="none" focusable="false">
            <path fill="currentColor" d="M0,72 L0,46 L190,18 L385,48 L600,14 L815,46 L1040,16 L1255,44 L1440,24 L1440,72 Z"></path>
        </svg>
        <svg class="apx-peak-front" viewBox="0 0 1440 72" preserveAspectRatio="none" focusable="false">
            <path fill="currentColor" d="M0,72 L0,54 L165,26 L345,54 L560,20 L765,52 L980,22 L1190,50 L1355,28 L1440,48 L1440,72 Z"></path>
            <path class="apx-peak-rim" d="M0,54 L165,26 L345,54 L560,20 L765,52 L980,22 L1190,50 L1355,28 L1440,48"></path>
        </svg>
    </div>

    <footer class="apx-footer">
        <div class="apx-wrap">
            <!-- Architectural Command Deck (Non-Generic 2-Zone RPG Footer) -->
            <div class="apx-ft-deck">
                <!-- Left: Server Gateway Ticket -->
                <div class="apx-ft-gateway">
                    <div class="apx-ft-brand-row">
                        <a class="apx-brand-link" href="{{ route('home') }}">
                            <img class="apx-brand-crest" src="{{ theme_asset('img/logo.png') }}" width="34" height="34" alt="">
                            <span>
                                <span class="apx-brand-name d-block">Apexsions</span>
                                <span class="apx-ft-tagline">The Peak Civilizations</span>
                            </span>
                        </a>
                    </div>

                    <button type="button" class="apx-ft-ticket" data-apx-copy="apexsions.com:32348"
                            aria-label="Salin alamat server apexsions.com:32348">
                        <span class="apx-ft-ticket-top">
                            <span class="d-inline-flex align-items-center gap-2">
                                <span class="apx-status-dot" data-apx-live-dot="true" aria-hidden="true"></span>
                                <span>Java &amp; Bedrock 26.2</span>
                            </span>
                            <span class="apx-ft-ticket-live">
                                <span data-apx-live-count="true">--</span> online
                            </span>
                        </span>
                        <span class="apx-ft-ticket-ip">
                            <span data-apx-copy-label="true">apexsions.com:32348</span>
                            <i class="bi bi-copy" aria-hidden="true"></i>
                        </span>
                    </button>
                </div>

                <!-- Right: 3-Kingdom Quick Compass + Clean Single-Row Portal Rail -->
                <div class="apx-ft-atlas">
                    <div class="apx-ft-kingdoms" aria-label="Pintasan Tiga Kerajaan">
                        <a class="apx-ft-k-card apx-ft-k-card--zenithar" href="{{ route('home') }}#civilizations" data-apx-jump-kingdom="zenithar">
                            <img src="{{ theme_asset('img/pixel/crown.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                            <span>
                                <strong>Zenithar</strong>
                                <small>Timur &middot; 18%</small>
                            </span>
                        </a>
                        <a class="apx-ft-k-card apx-ft-k-card--solterra" href="{{ route('home') }}#civilizations" data-apx-jump-kingdom="solterra">
                            <img src="{{ theme_asset('img/pixel/sword.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                            <span>
                                <strong>Solterra</strong>
                                <small>Selatan &middot; 20%</small>
                            </span>
                        </a>
                        <a class="apx-ft-k-card apx-ft-k-card--sylvamoor" href="{{ route('home') }}#civilizations" data-apx-jump-kingdom="sylvamoor">
                            <img src="{{ theme_asset('img/pixel/heart.svg') }}" alt="" width="24" height="24" class="apx-px-icon apx-px-icon--md">
                            <span>
                                <strong>Sylvamoor</strong>
                                <small>Barat &middot; 15%</small>
                            </span>
                        </a>
                    </div>

                    <nav class="apx-ft-rail" aria-label="Tautan Cepat Portal">
                        @if(plugins()->isEnabled('shop'))
                            <a href="{{ route('shop.home') }}" data-i18n="nav_shop">Toko</a>
                        @endif
                        <a href="{{ url('/leaderboard') }}" data-i18n="nav_leaderboard">Papan Peringkat</a>
                        @if(Route::has('apexsions-bridge.feed'))
                            <a href="{{ route('apexsions-bridge.feed') }}" data-i18n="nav_feed">Kronik Realm</a>
                        @endif
                        @if(plugins()->isEnabled('wiki'))
                            <a href="{{ route('wiki.index') }}" data-i18n="nav_wiki">Wiki</a>
                        @endif
                        <a href="{{ route('rules') }}" data-i18n="nav_rules">Peraturan</a>
                        @if(Route::has('vote'))
                            <a href="{{ route('vote') }}" data-i18n="nav_vote">Vote</a>
                        @endif
                        <a href="{{ route('home') }}#getting-started" data-i18n="home_join_title">Cara Bergabung</a>
                    </nav>
                </div>
            </div>

            <!-- Monumental Full-Bleed Architectural Wordmark with Cursor Light Reveal -->
            <div class="apx-ft-monument" aria-hidden="true">
                <span>APEXSIONS</span>
            </div>

            <!-- Compact Utility & Legal Strip -->
            <div class="apx-footer-bottom">
                <div>
                    <div>&copy; {{ date('Y') }} Apexsions. The Peak Civilizations.</div>
                    <p class="apx-mojang-note" data-i18n="footer_mojang">
                        Bukan produk resmi Minecraft. Tidak disetujui oleh atau berafiliasi dengan Mojang maupun Microsoft.
                    </p>
                </div>

                <div class="apx-footer-bottom-right">
                    <ul class="apx-footer-legal-links">
                        <li><a href="{{ route('terms') }}" data-i18n="footer_terms">Syarat &amp; Ketentuan</a></li>
                        <li><a href="{{ route('privacy') }}" data-i18n="footer_privacy">Kebijakan Privasi</a></li>
                    </ul>

                    <div class="apx-ft-socials" aria-label="Media Sosial Apexsions">
                        <a href="https://discord.gg/apexsions" target="_blank" rel="noopener noreferrer" aria-label="Discord"><i class="bi bi-discord" aria-hidden="true"></i></a>
                        <a href="https://youtube.com/@apexsions" target="_blank" rel="noopener noreferrer" aria-label="YouTube"><i class="bi bi-youtube" aria-hidden="true"></i></a>
                        <a href="https://instagram.com/apexsions" target="_blank" rel="noopener noreferrer" aria-label="Instagram"><i class="bi bi-instagram" aria-hidden="true"></i></a>
                        <a href="https://x.com/apexsions" target="_blank" rel="noopener noreferrer" aria-label="X"><i class="bi bi-twitter-x" aria-hidden="true"></i></a>
                    </div>

                    <button type="button" class="apx-motion-toggle" data-apx-motion-toggle aria-pressed="false">
                        <i class="bi bi-pause-fill" aria-hidden="true"></i>
                        <span data-motion-label data-i18n="home_motion_on">Animasi aktif</span>
                    </button>

                    <a href="#top" class="apx-ft-top-btn" aria-label="Kembali ke atas" title="Kembali ke atas">
                        <i class="bi bi-arrow-up" aria-hidden="true"></i>
                    </a>
                </div>
            </div>
        </div>
    </footer>
</div>
