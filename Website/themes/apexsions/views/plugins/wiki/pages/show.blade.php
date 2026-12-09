@extends('layouts.app')

@section('title', $page->title . ' | ' . $page->category->name . ' | Apexsions')

@section('content')
    @include('wiki::partials._header', ['title' => $page->category->name])

    <div class="row g-4" id="wiki">
        <aside class="col-lg-3">
            <div class="mb-3">
                @if($page->category->parent !== null)
                    <a href="{{ route('wiki.show', $page->category->parent) }}" class="apx-btn apx-btn-outline w-100">
                        <i class="bi bi-chevron-left" aria-hidden="true"></i>
                        <span data-i18n="wiki_back_category">Kembali ke Kategori</span>
                    </a>
                @else
                    <a href="{{ route('wiki.index') }}" class="apx-btn apx-btn-outline w-100">
                        <i class="bi bi-chevron-left" aria-hidden="true"></i>
                        <span data-i18n="wiki_all_categories">Semua Kategori Wiki</span>
                    </a>
                @endif
            </div>

            @if(! $page->category->categories->isEmpty())
                <div class="apx-panel overflow-hidden mb-3">
                    <div class="apx-panel-head">
                        <h2 class="h6 mb-0">Subkategori</h2>
                    </div>
                    <div class="p-2 d-grid gap-1">
                        @foreach($page->category->categories as $subCategory)
                            @can('view', $subCategory)
                                <a href="{{ route('wiki.show', [$subCategory]) }}" class="apx-drawer-link">
                                    <i class="{{ $subCategory->icon ?? 'bi bi-folder2' }} text-gold" aria-hidden="true"></i>
                                    <span data-wiki-cat-name="{{ $subCategory->id }}">{{ $subCategory->name }}</span>
                                </a>
                            @endcan
                        @endforeach
                    </div>
                </div>
            @endif

            <nav class="apx-panel overflow-hidden" aria-label="Daftar Artikel Kategori">
                <div class="apx-panel-head">
                    <h2 class="h6 mb-0" data-i18n="wiki_article_list">Daftar Artikel</h2>
                </div>
                <div class="p-2 d-grid gap-1" role="tablist">
                    @foreach($page->category->pages as $catPage)
                        <a href="{{ route('wiki.pages.show', [$page->category, $catPage]) }}"
                           class="apx-drawer-link @if($page->is($catPage)) active @endif"
                           title="{{ $catPage->title }}"
                           onclick="selectWikiPage(this)"
                           data-bs-toggle="tab" data-bs-target="#page-{{ $catPage->id }}" role="tab"
                           aria-controls="page-{{ $catPage->id }}" aria-selected="{{ $page->is($catPage) ? 'true' : 'false' }}">
                            <i class="bi bi-file-earmark-text text-gold" aria-hidden="true"></i>
                            <span data-wiki-title-id="{{ $catPage->id }}">{{ $catPage->title }}</span>
                        </a>
                    @endforeach
                </div>
            </nav>
        </aside>

        <div class="col-lg-9 tab-content">
            @foreach($page->category->pages as $catPage)
                <div class="tab-pane fade @if($page->is($catPage)) show active @endif" id="page-{{ $catPage->id }}" role="tabpanel">
                    <article class="apx-wiki-article-surface">
                        <div class="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-3">
                            <nav aria-label="Breadcrumb">
                                <ol class="apx-breadcrumb mb-0">
                                    <li><a href="{{ route('wiki.index') }}" data-i18n="nav_wiki">Wiki</a></li>
                                    <li aria-hidden="true">/</li>
                                    <li data-wiki-cat-name="{{ $page->category->id }}">{{ $page->category->name }}</li>
                                    <li aria-hidden="true">/</li>
                                    <li class="text-main fw-semibold" aria-current="page" data-wiki-title-id="{{ $catPage->id }}">{{ $catPage->title }}</li>
                                </ol>
                            </nav>

                            <button type="button" class="apx-btn apx-btn-outline" style="min-block-size:38px;padding:0.35rem 0.75rem;font-size:0.82rem;"
                                    data-apx-copy="{{ route('wiki.pages.show', [$page->category, $catPage]) }}">
                                <i class="bi bi-copy" aria-hidden="true"></i>
                                <span data-i18n="wiki_share" data-apx-copy-label="true">Salin Tautan</span>
                            </button>
                        </div>

                        <div class="mb-4 pb-3 border-bottom" style="border-color: var(--apx-border) !important;">
                            <h2 class="h2 fw-bold mb-2" data-wiki-title-id="{{ $catPage->id }}">{{ $catPage->title }}</h2>
                            <div class="d-flex align-items-center flex-wrap gap-2 text-muted small">
                                <span class="apx-tag apx-tag--gold" data-i18n="wiki_official_doc">Panduan Resmi</span>
                                <span class="apx-tag">Paper MC 26.3</span>
                                <span class="apx-tag">~{{ max(1, ceil(str_word_count(strip_tags($catPage->content)) / 180)) }} <span data-i18n="wiki_min_read">menit baca</span></span>
                            </div>
                        </div>

                        <div class="apx-wiki-body" data-wiki-body-id="{{ $catPage->id }}" data-wiki-slug="{{ $catPage->slug }}">
                            {!! \Illuminate\Support\Str::markdown($catPage->content) !!}
                        </div>
                    </article>
                </div>
            @endforeach
        </div>
    </div>
@endsection

@push('scripts')
    <script>
        let currentTitle = @json($page->title);

        function selectWikiPage(element, replaceState = false) {
            const tab = bootstrap.Tab.getOrCreateInstance(element);
            tab.show();

            if (replaceState) {
                window.history.replaceState({}, '', element.href);
            } else {
                window.history.pushState({}, '', element.href);
            }

            document.title = document.title.replace(currentTitle, element.title);
            currentTitle = element.title;
        }

        window.onpopstate = function(e) {
            const target = document.querySelector('[href="' + e.target.location.href + '"]');
            if (target) {
                selectWikiPage(target, true);
            }
        };

        document.addEventListener('DOMContentLoaded', function () {
            document.querySelectorAll('.apx-wiki-body table').forEach(tbl => {
                if (!tbl.classList.contains('apx-table')) {
                    tbl.classList.add('apx-table');
                    const wrap = document.createElement('div');
                    wrap.className = 'apx-table-wrap apx-panel mb-4';
                    wrap.setAttribute('tabindex', '0');
                    tbl.parentNode.insertBefore(wrap, tbl);
                    wrap.appendChild(tbl);
                }
            });

            document.querySelectorAll('.apx-wiki-body pre').forEach(pre => {
                if (pre.parentElement && pre.parentElement.classList.contains('apx-code-block-wrap')) return;
                const wrap = document.createElement('div');
                wrap.className = 'apx-code-block-wrap';
                pre.parentNode.insertBefore(wrap, pre);
                wrap.appendChild(pre);

                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'apx-code-copy-btn';
                btn.innerHTML = '<i class="bi bi-copy me-1" aria-hidden="true"></i> <span data-i18n="wiki_copy_code">Salin</span>';
                btn.addEventListener('click', () => {
                    const code = pre.querySelector('code') ? pre.querySelector('code').innerText : pre.innerText;
                    navigator.clipboard.writeText(code.trim()).then(() => {
                        const isEn = document.documentElement.lang === 'en';
                        btn.innerHTML = `<i class="bi bi-check2 me-1" aria-hidden="true"></i> ${isEn ? 'Copied' : 'Tersalin'}`;
                        setTimeout(() => {
                            btn.innerHTML = `<i class="bi bi-copy me-1" aria-hidden="true"></i> <span>${isEn ? 'Copy' : 'Salin'}</span>`;
                        }, 2000);
                    });
                });
                wrap.appendChild(btn);
            });
        });
    </script>
@endpush
