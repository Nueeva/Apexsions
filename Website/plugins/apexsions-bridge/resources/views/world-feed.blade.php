@extends('layouts.app')

@section('title', 'Kronik Realm | Apexsions')

@section('content')
    <header class="apx-page-head">
        <div>
            <h1 data-i18n="chronicles_title">Kronik Peradaban</h1>
            <p data-i18n="chronicles_desc">Catatan peristiwa langsung dari server Minecraft: perang kerajaan, klaim buronan, dan pencapaian warga.</p>
        </div>
        <div class="d-flex flex-wrap gap-2">
            <a href="{{ route('apexsions-bridge.leaderboard') }}" class="apx-btn apx-btn-outline">
                <i class="bi bi-trophy" aria-hidden="true"></i>
                <span data-i18n="chronicles_to_leaderboard">Papan Peringkat</span>
            </a>
            @if(Route::has('apexsions-bridge.bounties'))
                <a href="{{ route('apexsions-bridge.bounties') }}" class="apx-btn apx-btn-outline">
                    <i class="bi bi-crosshair" aria-hidden="true"></i>
                    <span data-i18n="nav_bounties">Papan Buronan</span>
                </a>
            @endif
        </div>
    </header>

    <section class="apx-panel overflow-hidden" aria-label="Daftar Peristiwa Realm">
        @forelse($events as $event)
            @php
                $message = $event->metadata['message'] ?? null;
                $iconClass = match ($event->event_type) {
                    'PLAYER_KILL' => 'bi-shield-exclamation',
                    'BOUNTY_CLAIMED' => 'bi-crosshair',
                    'KINGDOM_WAR' => 'bi-flag-fill',
                    'BOSS_KILL' => 'bi-award-fill',
                    'WONDER_COMPLETED' => 'bi-building',
                    default => 'bi-broadcast',
                };
                $tagTone = match ($event->severity) {
                    'CRITICAL' => 'apx-tag--danger',
                    'HIGH' => 'apx-tag--warn',
                    'MEDIUM', 'LOW' => 'apx-tag--online',
                    default => '',
                };
            @endphp
            <div class="d-flex align-items-start gap-3 px-4 py-3 border-bottom" style="border-color: var(--apx-border) !important;">
                <span class="apx-wiki-cat-icon flex-shrink-0" style="inline-size:38px;block-size:38px;font-size:1rem;">
                    <i class="bi {{ $iconClass }}" aria-hidden="true"></i>
                </span>
                <div class="flex-grow-1">
                    <div class="text-main fw-semibold">{{ $message ?: $event->event_type }}</div>
                    <div class="text-muted small">{{ $event->occurred_at?->diffForHumans() ?? 'baru saja' }}</div>
                </div>
                <span class="apx-tag {{ $tagTone }}">{{ $event->event_type }}</span>
            </div>
        @empty
            <div class="text-center p-5">
                <p class="fw-bold text-main mb-1" data-i18n="chronicles_empty">Belum ada peristiwa realm yang tercatat.</p>
                <p class="text-muted small mb-0">Kronik akan terisi otomatis saat terjadi perang kerajaan, klaim bounty, atau boss kill di server.</p>
            </div>
        @endforelse
    </section>
@endsection
