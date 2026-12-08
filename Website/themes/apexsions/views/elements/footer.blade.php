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
            <div class="apx-footer-grid">
                <div class="apx-footer-col">
                    <a class="apx-brand-link" href="{{ route('home') }}">
                        <img class="apx-brand-crest" src="{{ theme_asset('img/logo.png') }}" width="32" height="32" alt="">
                        <span class="apx-brand-name">Apexsions</span>
                    </a>
                    <p class="apx-footer-brand-desc" data-i18n="footer_desc">
                        Apexsions adalah server Minecraft Survival &amp; Kerajaan Indonesia di versi 26.2 dengan 3 kerajaan berdaulat, 11 kasta sosial, dan ekonomi dinamis.
                    </p>
                    <button type="button" class="apx-footer-ip-btn" data-apx-copy="apexsions.com:32348"
                            aria-label="Salin alamat server apexsions.com:32348">
                        <i class="bi bi-copy" aria-hidden="true"></i>
                        <span data-apx-copy-label="true">apexsions.com:32348</span>
                    </button>
                </div>

                <div class="apx-footer-col">
                    <h2 data-i18n="footer_col_civ">Jelajahi</h2>
                    <ul class="apx-footer-list">
                        <li><a href="{{ route('home') }}#civilizations" data-i18n="home_world_title">Tiga Kerajaan Berdaulat</a></li>
                        <li><a href="{{ route('home') }}#ranks" data-i18n="home_rank_title">Hierarki 11 Kasta</a></li>
                        @if(plugins()->isEnabled('shop'))
                            <li><a href="{{ route('shop.home') }}" data-i18n="nav_shop">Toko</a></li>
                        @endif
                        <li><a href="{{ url('/leaderboard') }}" data-i18n="nav_leaderboard">Papan Peringkat</a></li>
                        @if(Route::has('apexsions-bridge.feed'))
                            <li><a href="{{ route('apexsions-bridge.feed') }}" data-i18n="nav_feed">Kronik Realm</a></li>
                        @endif
                    </ul>
                </div>

                <div class="apx-footer-col">
                    <h2 data-i18n="footer_col_guides">Panduan &amp; Aturan</h2>
                    <ul class="apx-footer-list">
                        <li><a href="{{ route('home') }}#getting-started" data-i18n="home_join_title">Cara Bergabung</a></li>
                        @if(plugins()->isEnabled('wiki'))
                            <li><a href="{{ route('wiki.index') }}" data-i18n="nav_wiki">Wiki</a></li>
                        @endif
                        <li><a href="{{ route('rules') }}" data-i18n="nav_rules">Peraturan</a></li>
                        @if(Route::has('vote'))
                            <li><a href="{{ route('vote') }}" data-i18n="nav_vote">Vote</a></li>
                        @endif
                    </ul>
                </div>

                <div class="apx-footer-col">
                    <h2 data-i18n="footer_col_community">Komunitas</h2>
                    <ul class="apx-footer-list">
                        <li><a href="https://discord.gg/apexsions" target="_blank" rel="noopener noreferrer">Discord</a></li>
                        <li><a href="https://youtube.com/@apexsions" target="_blank" rel="noopener noreferrer">YouTube</a></li>
                        <li><a href="https://instagram.com/apexsions" target="_blank" rel="noopener noreferrer">Instagram</a></li>
                        <li><a href="https://x.com/apexsions" target="_blank" rel="noopener noreferrer">X (Twitter)</a></li>
                    </ul>
                </div>
            </div>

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
                        <li><a href="#top" data-i18n="footer_top">Kembali ke atas</a></li>
                    </ul>

                    <button type="button" class="apx-motion-toggle" data-apx-motion-toggle aria-pressed="false">
                        <i class="bi bi-pause-fill" aria-hidden="true"></i>
                        <span data-motion-label data-i18n="home_motion_on">Animasi aktif</span>
                    </button>
                </div>
            </div>
        </div>
    </footer>
</div>
