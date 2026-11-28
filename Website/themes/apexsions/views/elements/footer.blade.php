<footer class="apx-front-footer">
    <div class="apx-front-wrap">
        <div class="apx-front-footer-top">
            <a class="apx-navbar-brand" href="{{ route('home') }}">
                <img class="apx-front-crest" src="{{ theme_asset('img/logo.png') }}" width="34" height="34" alt="" loading="lazy">
                <span class="apx-brand-title">Apexsions</span>
            </a>

            <ul class="apx-front-footer-links">
                <li><a href="{{ route('home') }}#getting-started" data-i18n="home_join_title">Cara bergabung</a></li>
                <li><a href="{{ route('home') }}#civilizations" data-i18n="home_world_title">Tiga kerajaan</a></li>
                <li><a href="{{ route('home') }}#ranks" data-i18n="home_rank_title">Hierarki kasta</a></li>
                @if(plugins()->isEnabled('shop'))
                    <li><a href="{{ route('shop.home') }}" data-i18n="nav_shop">Toko</a></li>
                @endif
                @if(plugins()->isEnabled('wiki'))
                    <li><a href="{{ route('wiki.index') }}" data-i18n="nav_wiki">Wiki</a></li>
                @endif
                <li><a href="{{ route('rules') }}" data-i18n="nav_rules">Peraturan</a></li>
                <li><a href="{{ route('vote') }}" data-i18n="nav_vote">Vote</a></li>
            </ul>

            <ul class="apx-front-social">
                <li><a href="https://discord.gg/apexsions" target="_blank" rel="noopener noreferrer" aria-label="Discord"><i class="bi bi-discord" aria-hidden="true"></i></a></li>
                <li><a href="https://youtube.com/@apexsions" target="_blank" rel="noopener noreferrer" aria-label="YouTube"><i class="bi bi-youtube" aria-hidden="true"></i></a></li>
                <li><a href="https://instagram.com/apexsions" target="_blank" rel="noopener noreferrer" aria-label="Instagram"><i class="bi bi-instagram" aria-hidden="true"></i></a></li>
                <li><a href="https://x.com/apexsions" target="_blank" rel="noopener noreferrer" aria-label="X"><i class="bi bi-twitter-x" aria-hidden="true"></i></a></li>
            </ul>
        </div>

        <div class="apx-front-footer-bottom">
            <small>&copy; {{ date('Y') }} Apexsions</small>
            <ul class="apx-front-footer-links">
                <li><a href="{{ route('terms') }}" data-i18n="footer_terms">Syarat &amp; ketentuan</a></li>
                <li><a href="{{ route('privacy') }}" data-i18n="footer_privacy">Kebijakan privasi</a></li>
            </ul>
        </div>
    </div>
</footer>
