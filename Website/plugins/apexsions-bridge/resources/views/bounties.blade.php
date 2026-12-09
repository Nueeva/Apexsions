@extends('layouts.app')

@section('title', 'Papan Buronan | Apexsions')

@section('content')
    <header class="apx-page-head">
        <div>
            <h1 data-i18n="bounty_title">Papan Buronan</h1>
            <p data-i18n="bounty_desc">Daftar target buronan aktif di server. Kalahkan target di dalam game untuk mengklaim total hadiah Rupiah yang terkumpul.</p>
        </div>
        <a href="{{ route('apexsions-bridge.feed') }}" class="apx-btn apx-btn-outline">
            <i class="bi bi-broadcast" aria-hidden="true"></i>
            <span data-i18n="bounty_to_feed">Lihat Kronik Realm</span>
        </a>
    </header>

    <div class="row g-3 mb-4">
        <div class="col-md-6">
            <div class="apx-panel p-3 h-100">
                <span class="small text-muted d-block" data-i18n="bounty_total_pool">Total Hadiah Beredar</span>
                <strong class="h3 fw-bold apx-mono text-gold mb-0">Rp {{ number_format($totalPool, 0, ',', '.') }}</strong>
            </div>
        </div>
        <div class="col-md-6">
            <div class="apx-panel p-3 h-100">
                <span class="small text-muted d-block" data-i18n="bounty_active_targets">Target Aktif</span>
                <strong class="h3 fw-bold apx-mono text-main mb-0">{{ $bounties->count() }}</strong>
                @if($lastSyncedAt)
                    <div class="text-muted small mt-1" data-i18n="bounty_synced">Terakhir disinkron {{ $lastSyncedAt->diffForHumans() }}</div>
                @endif
            </div>
        </div>
    </div>

    <section class="apx-panel overflow-hidden" aria-label="Daftar Target Buronan">
        @forelse($bounties as $index => $bounty)
            @php
                $isBedrockTarget = str_starts_with($bounty->target_uuid, '00000000-0000-0000-');
            @endphp
            <div class="d-flex align-items-center gap-3 px-4 py-3 border-bottom" style="border-color: var(--apx-border) !important;">
                <span class="apx-rank-num {{ $index < 3 ? 'apx-rank-num--' . ($index + 1) : '' }}">{{ $index + 1 }}</span>
                <img src="{{ $isBedrockTarget ? 'https://mc-heads.net/avatar/MHF_Steve/36' : 'https://mc-heads.net/avatar/'.$bounty->target_uuid.'/36' }}"
                     alt="" class="apx-mc-head" width="36" height="36" style="width:36px;height:36px;" loading="lazy">
                <div class="flex-grow-1">
                    <div class="text-main fw-bold">{{ $bounty->target_name }}</div>
                    <div class="text-muted small">{{ $bounty->contributor_count }} pemburu menaruh hadiah</div>
                </div>
                <div class="text-end apx-mono fw-bold text-gold">Rp {{ number_format($bounty->total_amount, 0, ',', '.') }}</div>
            </div>
        @empty
            <div class="text-center p-5" data-i18n="bounty_empty">
                <p class="fw-bold text-main mb-1">Belum ada target buronan aktif.</p>
                <p class="text-muted small mb-0">Pasang hadiah di dalam server dengan perintah <code>/bounty add &lt;pemain&gt; &lt;jumlah&gt;</code>.</p>
            </div>
        @endforelse
    </section>
@endsection
