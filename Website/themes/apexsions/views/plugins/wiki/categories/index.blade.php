@extends('layouts.app')

@section('title', trans('wiki::messages.title') . ' | Apexsions')

@section('content')
    @include('wiki::partials._header', ['title' => 'Wiki'])

    <ul class="apx-front-wiki-grid" id="wiki">
        @forelse($categories as $category)
            <li>
                <a href="{{ route('wiki.show', $category) }}" class="apx-front-wiki-category">
                    <i class="{{ $category->icon ?? 'bi bi-journal-text' }}" aria-hidden="true"></i>
                    <span class="apx-front-wiki-name" data-wiki-cat-name="{{ $category->id }}">{{ $category->name }}</span>
                    <span class="apx-front-wiki-count">
                        {{ $category->pages->count() }} <span data-i18n="wiki_index_article_count">artikel</span>
                    </span>
                    <i class="bi bi-arrow-up-right" aria-hidden="true"></i>
                </a>
            </li>
        @empty
            <li data-i18n="wiki_index_empty">Belum ada kategori.</li>
        @endforelse
    </ul>
@endsection
