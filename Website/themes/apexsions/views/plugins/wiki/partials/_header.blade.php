<header class="apx-front-page-heading apx-front-wiki-heading">
    <h1 data-wiki-header-title="true">{{ $title }}</h1>
    <form action="{{ route('wiki.search') }}" method="GET" role="search">
        <label class="visually-hidden" for="searchInput" data-i18n="wiki_index_search">Cari di wiki</label>
        <div class="input-group">
            <input type="search" class="form-control" id="searchInput" name="q" value="{{ $search ?? '' }}"
                   placeholder="Cari topik atau perintah..." data-i18n-placeholder="wiki_search_placeholder" required>
            <button type="submit" class="apx-front-copy-button">
                <i class="bi bi-search" aria-hidden="true"></i>
                <span class="visually-hidden" data-i18n="wiki_index_search">Cari di wiki</span>
            </button>
        </div>
    </form>
</header>
