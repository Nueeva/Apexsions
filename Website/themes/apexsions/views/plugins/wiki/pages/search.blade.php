@extends('layouts.app')

@section('title', trans('wiki::messages.search.results') . ' | Apexsions')

@section('content')
    @include('wiki::partials._header', ['title' => trans('wiki::messages.search.results'), 'search' => request('q')])

    <div id="wiki">
        <div class="d-flex align-items-center justify-content-between mb-4 flex-wrap gap-2">
            <p class="text-muted mb-0">
                Hasil pencarian untuk <strong class="text-main">"{{ request('q') }}"</strong>
                @if(isset($pages))
                    ({{ $pages->total() }} artikel ditemukan)
                @endif
            </p>
            <a href="{{ route('wiki.index') }}" class="apx-btn apx-btn-outline">
                <i class="bi bi-arrow-left" aria-hidden="true"></i>
                <span data-i18n="wiki_back_index">Kembali ke Indeks Wiki</span>
            </a>
        </div>

        <div class="d-grid gap-3">
            @forelse($pages as $page)
                @can('view', $page->category)
                    <article class="apx-panel p-4">
                        <div class="mb-2">
                            <span class="apx-tag apx-tag--gold">
                                <i class="{{ $page->category->icon ?? 'bi bi-folder2' }}" aria-hidden="true"></i>
                                {{ $page->category->name }}
                            </span>
                        </div>

                        <h2 class="h4 fw-bold mb-2">
                            <a href="{{ route('wiki.pages.show', [$page->category, $page]) }}" class="text-main text-decoration-none">
                                {{ $page->title }}
                            </a>
                        </h2>

                        <p class="text-muted mb-3">{{ Str::limit(strip_tags($page->content), 240) }}</p>

                        <a href="{{ route('wiki.pages.show', [$page->category, $page]) }}" class="apx-link-inline">
                            <span data-i18n="wiki_open_guide">Buka Panduan Lengkap</span>
                            <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                        </a>
                    </article>
                @endcan
            @empty
                <div class="apx-panel p-5 text-center">
                    <h2 class="h4 fw-bold mb-2" data-i18n="wiki_no_results">Tidak Ada Hasil Ditemukan</h2>
                    <p class="text-muted mb-4">
                        Tidak ada artikel yang cocok dengan kata kunci <strong>"{{ request('q') }}"</strong>. Coba cari istilah seperti <em>kerajaan</em>, <em>enchant</em>, <em>perintah</em>, atau <em>level</em>.
                    </p>
                    <a href="{{ route('wiki.index') }}" class="apx-btn apx-btn-gold" data-i18n="wiki_all_categories">
                        Jelajahi Seluruh Kategori
                    </a>
                </div>
            @endforelse
        </div>

        <div class="mt-4">
            {{ $pages->withQueryString()->links() }}
        </div>
    </div>
@endsection
