@extends('layouts.app')

@section('title', trans('wiki::messages.title') . ' | Apexsions')

@section('content')
    @include('wiki::partials._header', ['title' => 'Wiki Apexsions'])

    <ul class="apx-wiki-grid" id="wiki">
        @forelse($categories as $category)
            <li>
                <a href="{{ route('wiki.show', $category) }}" class="apx-wiki-cat-link">
                    <span class="apx-wiki-cat-icon">
                        <i class="{{ $category->icon ?? 'bi bi-journal-text' }}" aria-hidden="true"></i>
                    </span>
                    <span>
                        <span class="apx-wiki-cat-title" data-wiki-cat-name="{{ $category->id }}">{{ $category->name }}</span>
                        <span class="apx-wiki-cat-count">
                            {{ $category->pages->count() }} <span data-i18n="wiki_index_article_count">artikel</span>
                        </span>
                    </span>
                    <i class="bi bi-arrow-up-right text-gold" aria-hidden="true"></i>
                </a>
            </li>
        @empty
            <li class="apx-panel p-4 text-muted" data-i18n="wiki_index_empty">Belum ada kategori panduan tersedia.</li>
        @endforelse
    </ul>

    <section class="apx-panel mt-4 overflow-hidden" aria-labelledby="wiki-quick-cmds">
        <div class="apx-panel-head">
            <h2 id="wiki-quick-cmds">Perintah Cepat Warga Baru</h2>
            <span class="apx-tag apx-tag--gold">Paper 26.3</span>
        </div>
        <div class="apx-table-wrap" tabindex="0" role="region" aria-labelledby="wiki-quick-cmds">
            <table class="apx-table">
                <caption class="visually-hidden">Daftar perintah utama server Minecraft Apexsions</caption>
                <thead>
                    <tr>
                        <th scope="col">Perintah</th>
                        <th scope="col">Fungsi di Dalam Game</th>
                    </tr>
                </thead>
                <tbody>
                    <tr><td><code>/kit starter</code></td><td>Ambil peralatan awal, makanan, dan buku panduan saat pertama masuk lobi.</td></tr>
                    <tr><td><code>/rtp</code></td><td>Teleportasi acak ke alam liar yang aman untuk mulai membangun wilayah.</td></tr>
                    <tr><td><code>/k</code> &amp; <code>/k claim</code></td><td>Pilih salah satu dari 3 kerajaan (Zenithar, Solterra, Sylvamoor) lalu klaim chunk 16x16.</td></tr>
                    <tr><td><code>/sell</code> &amp; <code>/ah</code></td><td>Jual hasil tambang/panen ke pasar dinamis atau lelang item selama 24 jam.</td></tr>
                    <tr><td><code>/ce</code> &amp; <code>/abp</code></td><td>Buka altar 182 Custom Enchants atau pantau progres misi Battlepass musiman.</td></tr>
                    <tr><td><code>/link</code></td><td>Hubungkan akun Minecraft Java/Bedrock ke portal web untuk sinkronisasi peringkat &amp; toko.</td></tr>
                </tbody>
            </table>
        </div>
    </section>
@endsection
