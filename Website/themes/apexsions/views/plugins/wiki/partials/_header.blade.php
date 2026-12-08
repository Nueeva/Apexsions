<header class="apx-page-head">
    <div>
        <h1 data-wiki-header-title="true">{{ $title }}</h1>
        <p data-i18n="nav_wiki_sub">Panduan mekanisme server, tiga kerajaan, ekonomi, 182 custom enchants, dan daftar perintah.</p>
    </div>

    <form action="{{ route('wiki.search') }}" method="GET" role="search" class="apx-wiki-search-form">
        <label class="visually-hidden" for="searchInput" data-i18n="wiki_index_search">Cari di wiki</label>
        <input type="search" class="apx-input" id="searchInput" name="q" value="{{ $search ?? '' }}"
               placeholder="Cari topik atau perintah (/k, /ce, /ah)..." data-i18n-placeholder="wiki_search_placeholder" required>
        <button type="submit" class="apx-btn apx-btn-gold" aria-label="Cari di wiki">
            <i class="bi bi-search" aria-hidden="true"></i>
        </button>
    </form>
</header>
