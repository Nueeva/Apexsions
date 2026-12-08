<!DOCTYPE html>
<html lang="{{ str_replace('_', '-', app()->getLocale()) }}" data-bs-theme="dark">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="color-scheme" content="dark">
    <meta name="csrf-token" content="{{ csrf_token() }}">

    <script>
        (function() {
            try {
                var t = localStorage.getItem('apx_theme');
                if (t !== 'light' && t !== 'dark') {
                    t = 'dark';
                }
                document.documentElement.setAttribute('data-bs-theme', t);
                var m = document.querySelector('meta[name="color-scheme"]');
                if (m) m.setAttribute('content', t);
            } catch (e) {}
        })();
    </script>

    @php
        $site = 'Apexsions';
        $rawTitle = trim($__env->yieldContent('title'));
        $isHome = request()->routeIs('home') || empty($rawTitle) || $rawTitle === 'Beranda' || $rawTitle === 'Home';

        if ($isHome) {
            $pageTitle = 'Apexsions | Server Minecraft Survival & Kerajaan Indonesia';
        } elseif (str_contains($rawTitle, 'Apexsions')) {
            $pageTitle = $rawTitle;
        } else {
            $pageTitle = $rawTitle . ' | ' . $site;
        }

        $defaultDesc = 'Apexsions adalah server Minecraft Survival Java & Bedrock 26.2 Indonesia dengan tiga kerajaan berdaulat, 11 kasta sosial, ekonomi Rupiah & Diamond, Battlepass, dan perang wilayah.';
        $rawDesc = trim($__env->yieldContent('description'));
        if (empty($rawDesc) || $rawDesc === 'The Peak Civilizations' || $rawDesc === setting('description')) {
            $metaDesc = $defaultDesc;
        } else {
            $metaDesc = $rawDesc;
        }

        $canonicalBase = 'https://web.apexsions.com';
        $pathInfo = request()->getPathInfo();
        $canonicalUrl = $canonicalBase . ($pathInfo === '/' ? '' : $pathInfo);
    @endphp

    <title>{{ $pageTitle }}</title>

    <meta name="description" content="{{ $metaDesc }}">
    <meta name="keywords" content="Apexsions, Server Minecraft Indonesia, Minecraft Survival Indonesia, Minecraft Java Bedrock Indonesia, Minecraft 26.2">
    <meta name="author" content="Apexsions">
    <meta name="robots" content="index, follow">
    <meta name="theme-color" content="#0A0D12">
    <link rel="canonical" href="{{ $canonicalUrl }}">

    <!-- Open Graph & Social Cards -->
    <meta property="og:site_name" content="Apexsions">
    <meta property="og:title" content="{{ $pageTitle }}">
    <meta property="og:description" content="{{ $metaDesc }}">
    <meta property="og:type" content="website">
    <meta property="og:url" content="{{ $canonicalUrl }}">
    <meta property="og:image" content="{{ theme_asset('img/banner-celestial-night.png') }}&amp;v={{ @filemtime(public_path('assets/themes/apexsions/img/banner-celestial-night.png')) ?: '4' }}">
    <meta property="og:image:width" content="1200">
    <meta property="og:image:height" content="630">
    <meta property="og:image:alt" content="Apexsions: The Peak Civilizations">
    <meta property="og:locale" content="id_ID">
    <meta property="og:locale:alternate" content="en_US">

    <!-- Twitter Card -->
    <meta name="twitter:card" content="summary_large_image">
    <meta name="twitter:site" content="@Apexsions">
    <meta name="twitter:title" content="{{ $pageTitle }}">
    <meta name="twitter:description" content="{{ $metaDesc }}">
    <meta name="twitter:image" content="{{ theme_asset('img/banner-celestial-night.png') }}&amp;v={{ @filemtime(public_path('assets/themes/apexsions/img/banner-celestial-night.png')) ?: '4' }}">
    <link rel="shortcut icon" href="{{ theme_asset('img/favicon.ico') }}&amp;v=3">

    <!-- Structured Data (Verified real facts only) -->
    <script type="application/ld+json">
    {
        "@@context": "https://schema.org",
        "@@graph": [
            {
                "@@type": "Organization",
                "@@id": "{{ $canonicalBase }}/#organization",
                "name": "Apexsions",
                "url": "{{ $canonicalBase }}",
                "logo": "{{ theme_asset('img/logo.png') }}",
                "description": "Apexsions: The Peak Civilizations. Server Minecraft Survival Java & Bedrock 26.2 Indonesia.",
                "sameAs": [
                    "https://discord.gg/apexsions",
                    "https://minecraft-mp.com/server/363636/"
                ]
            },
            {
                "@@type": "WebSite",
                "@@id": "{{ $canonicalBase }}/#website",
                "url": "{{ $canonicalBase }}",
                "name": "Apexsions",
                "description": "Apexsions: The Peak Civilizations",
                "publisher": {
                    "@@id": "{{ $canonicalBase }}/#organization"
                },
                "inLanguage": ["id", "en"]
            },
            {
                "@@type": "VideoGame",
                "@@id": "{{ $canonicalBase }}/#game",
                "name": "Apexsions: The Peak Civilizations",
                "description": "Server Minecraft Survival Kerajaan dengan 3 kerajaan berdaulat (Zenithar, Solterra, Sylvamoor), 11 kasta sosial, ekonomi Rupiah & Diamond, dan perang wilayah.",
                "genre": ["Survival", "Role-playing", "Sandbox", "Multiplayer"],
                "gamePlatform": ["Java Edition 26.2", "Bedrock Edition"],
                "url": "{{ $canonicalBase }}",
                "image": "{{ theme_asset('img/banner-celestial-night.png') }}",
                "publisher": {
                    "@@id": "{{ $canonicalBase }}/#organization"
                }
            }
        ]
    }
    </script>

    <!-- Google Fonts: Bricolage Grotesque (Clean Modern Display), Manrope (Body), Chivo Mono (IP/Tabular Data) -->
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Bricolage+Grotesque:wght@600;700;800&family=Chivo+Mono:wght@500;600&family=Manrope:wght@400;500;600;700&display=swap" rel="stylesheet">

    <!-- Bootstrap 5 CSS & Icons -->
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">

    <!-- Apexsions Unified Theme CSS -->
    <link rel="stylesheet" href="{{ theme_asset('css/style.css') }}&amp;v={{ @filemtime(public_path('assets/themes/apexsions/css/style.css')) ?: '2' }}">
    <link rel="stylesheet" href="{{ theme_asset('css/front.css') }}&amp;v={{ @filemtime(public_path('assets/themes/apexsions/css/front.css')) ?: '2' }}">
    @stack('styles')
</head>
<body class="apx-body {{ request()->routeIs('home') ? 'apx-is-home' : 'apx-is-subpage' }}" id="top">
    <a href="#main-content" class="apx-skip-link" data-i18n="home_skip">Lewati ke konten utama</a>

    @include('elements.navbar')

    <main class="flex-grow-1" id="main-content" tabindex="-1">
        <div id="status-message"></div>

        @if(request()->routeIs('home'))
            @if(session('success'))
                <div class="apx-wrap mt-3">
                    <div class="alert alert-success alert-dismissible fade show" role="alert">
                        <i class="bi bi-check-circle-fill me-2" aria-hidden="true"></i> {{ session('success') }}
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Tutup"></button>
                    </div>
                </div>
            @endif

            @if(session('error'))
                <div class="apx-wrap mt-3">
                    <div class="alert alert-danger alert-dismissible fade show" role="alert">
                        <i class="bi bi-exclamation-octagon-fill me-2" aria-hidden="true"></i> {{ session('error') }}
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Tutup"></button>
                    </div>
                </div>
            @endif

            @yield('content')
        @else
            <div class="apx-wrap apx-main-inner">
                @if(session('success'))
                    <div class="alert alert-success alert-dismissible fade show mb-4" role="alert">
                        <i class="bi bi-check-circle-fill me-2" aria-hidden="true"></i> {{ session('success') }}
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Tutup"></button>
                    </div>
                @endif

                @if(session('error'))
                    <div class="alert alert-danger alert-dismissible fade show mb-4" role="alert">
                        <i class="bi bi-exclamation-octagon-fill me-2" aria-hidden="true"></i> {{ session('error') }}
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Tutup"></button>
                    </div>
                @endif

                @yield('content')
            </div>
        @endif
    </main>

    @include('elements.footer')

    <!-- Bootstrap JS & Apexsions Runtime -->
    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js" defer></script>
    <script src="{{ theme_asset('js/app.js') }}&amp;v={{ @filemtime(public_path('assets/themes/apexsions/js/app.js')) ?: '2' }}" defer></script>
    @stack('scripts')
    @stack('footer-scripts')
</body>
</html>
