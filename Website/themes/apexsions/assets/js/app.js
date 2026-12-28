// ==========================================================================
// Apexsions Bilingual Internationalization Engine (ID / EN)
// ==========================================================================
const APX_I18N = {
    id: {
        // Navigation
        nav_home: 'Beranda',
        wiki_index_search: 'Cari di wiki',
        wiki_index_article_count: 'artikel',
        wiki_index_empty: 'Belum ada kategori.',
        home_skip: 'Lewati ke konten utama',
        home_intro: 'Survival Minecraft Java & Bedrock 26.3 di tiga kerajaan berdaulat dengan 12 kasta sosial, ekonomi Rupiah & Diamond, serta musim 120 hari.',
        home_copy_ip: 'Salin IP',
        home_copy_java: 'Salin Java',
        home_copy_bedrock: 'Salin Bedrock',
        home_copy_done: 'Alamat disalin ke papan klip.',
        home_copy_btn_done: 'Tersalin',
        home_copy_error: 'Gagal menyalin. Salin alamat secara manual.',
        home_status_pending: 'Mengecek status',
        home_status_online: 'Server online',
        home_status_offline: 'Server offline',
        home_status_unknown: 'Status belum tersedia',
        home_status_players: 'pemain aktif',
        home_dock_discord_title: 'Komunitas Discord',
        home_dock_discord_sub: 'Cari klan, pantau jadwal perang, dan hubungi staf.',
        home_dock_map_title: 'Peta Dunia 3D Live',
        home_dock_map_sub: 'Lihat batas 3 kerajaan & pemukiman lewat BlueMap.',
        home_dock_guide_title: 'Panduan 15 Menit Pertama',
        home_dock_guide_sub: 'Urutan /kit starter, /rtp, pilih kerajaan, hingga /sell.',
        home_world_title: 'Tiga Kerajaan Berdaulat',
        home_world_desc: 'Setiap kerajaan punya ibukota, tarif pajak toko, buff pasif, dan kelemahan seimbang yang saling bergantung secara ekonomi.',
        home_world_wiki: 'Baca panduan kerajaan',
        home_region_zenithar: 'Monarki & Perbankan (Timur)',
        home_region_solterra: 'Industri & Tempur (Selatan)',
        home_region_sylvamoor: 'Agraris & Kanopi (Barat)',
        home_k_capital: 'Ibukota',
        home_k_tax: 'Pajak Toko',
        home_k_passive: 'Pasif Unik',
        home_k_trade: 'Ekspor Utama',
        home_k_buffs: 'Keunggulan Nyata',
        home_k_debuffs: 'Kelemahan Seimbang',
        home_sys_title: 'Sistem Dunia & 12 Kasta Sosial',
        home_sys_desc: 'Progresi karakter berjalan dari Wanderer hingga puncak peradaban, didukung 9 modul plugin buatan khusus di Paper 26.3.',
        home_sys_eco_title: 'Ekonomi Atomik Rupiah & Diamond',
        home_sys_eco_desc: 'Harga pasar dinamis mengikuti pasokan pemain, lelang 24 jam (/ah), dan barter escrow (/trade) bebas duplikasi.',
        home_sys_ce_title: '182 Custom Enchants & Fishing',
        home_sys_ce_desc: '7 tingkat sihir (/ce), bonus set armor, normalizer PvP berbasis skill, serta ekosistem pancing berbobot Gauss.',
        home_sys_season_title: 'Musim 120 Hari & Perang Nexus',
        home_sys_season_desc: 'Klaim chunk (/k claim), perang pengepungan terjadwal, dan kalender 3 musim per tahun agar ekonomi tetap segar.',
        home_caste_tab_patrons: 'Donatur (5)',
        home_caste_tab_conclave: 'Staf (6)',
        home_caste_tab_foundation: 'Warga (1)',
        caste_term_perm: 'Permanen',
        caste_term_perm_badge: 'Bonus Penuh',
        caste_term_120d: '120 Hari',
        caste_term_30d: '30 Hari',
        caste_view_cards: 'Tampilan Kartu',
        caste_view_table: 'Tabel Perbandingan',
        caste_sub_permanent: 'Seumur hidup · Bonus penuh aktif',
        caste_sub_120d: 'Trial 120 Hari · 1 Season penuh',
        caste_sub_30d: 'Trial 30 Hari · Uji coba kasta',
        caste_pill_permanent: 'Permanen',
        caste_pill_120d: '120 Hari',
        caste_pill_30d: '30 Hari',
        caste_perm_active: 'Termasuk di paket Permanen',
        caste_perm_locked: 'Tersedia khusus paket Permanen',
        caste_stat_homes: 'Homes',
        caste_stat_auctions: 'Lelang',
        caste_stat_enchants: 'Enchants',
        caste_stat_bank: 'Bunga Bank',
        caste_stat_exp: 'Bonus EXP',
        caste_sions_badge: 'Kasta Donatur Puncak',
        caste_sions_lead: 'Kasta donatur tertinggi dengan akses penuh seluruh kit, BattlePass musiman gratis, dan bonus pancing maksimal.',
        caste_sions_p1: 'Jual +17% · EXP +20% · RTP 50 detik',
        caste_sions_p2: 'Hybrid Auto-Fish penuh · Hemat Umpan 50% · Cepat AFK +25%',
        caste_sions_p3: '/craft · /anvil · /smithing · /repair · /feed · /hat · /ec',
        caste_sions_perm1: 'Gratis Sio + Exsio Pass musim ini & diskon 15% musim depan',
        caste_sions_perm2: 'Bonus saldo Rp 300.000 + seluruh 5 Kit (/kits)',
        caste_sions_perm3: 'Nickname GUI (/nick) dengan warna & gradien penuh',
        caste_cta_sions: 'Pilih Sions di Toko',
        caste_cta_emperor: 'Pilih Emperor',
        caste_cta_sovereign: 'Pilih Sovereign',
        caste_cta_archon: 'Pilih Archon',
        caste_cta_ascendant: 'Pilih Ascendant',
        caste_emp_p1: 'Jual +12% · EXP +14% · RTP 1m 10d',
        caste_emp_p2: 'Auto-Fish penuh · 40% Hemat Umpan · +20% Cepat AFK',
        caste_emp_p3: '/repair, /feed (5m), /hat, /anvil, /smithing, /craft, /ec',
        caste_emp_perm: 'Gratis Sio Pass (+10% diskon), /nick warna, 4 Kit & Rp 180rb',
        caste_sov_p1: 'Jual +8% · EXP +10% · RTP 1m 35d',
        caste_sov_p2: 'Auto-Fish penuh · 30% Hemat Umpan · +15% Cepat AFK',
        caste_sov_p3: '/craft, /anvil, /smithing & /enderchest portabel',
        caste_sov_perm: 'Akses /nick GUI, 3 Kit (Sovereign s/d Ascendant) & Rp 120rb',
        caste_arc_p1: 'Jual +5% · EXP +8% · RTP 2 menit',
        caste_arc_p2: 'Auto-Catch Trident & Depths · 20% Hemat Umpan · +10% AFK',
        caste_arc_p3: 'Utilitas /craft & /enderchest (/ec) di mana saja',
        caste_arc_perm: 'Kit Archon + Ascendant berkala & bonus saldo Rp 80rb',
        caste_asc_p1: 'Jual +3% · EXP +5% · RTP 2m 15d',
        caste_asc_p2: 'Buka Auto-Catch Trident Rod + 10% Hemat Umpan',
        caste_asc_p3: 'Prefix hijau zamrud di chat, tab & papan nama',
        caste_asc_perm: 'Kit Ascendant berkala (/kits) & bonus saldo Rp 50rb',
        caste_tbl_caption_permanent: 'Perbandingan 5 Kasta Donatur (Paket Permanen)',
        caste_tbl_caption_120d: 'Perbandingan 5 Kasta Donatur (Trial 120 Hari)',
        caste_tbl_caption_30d: 'Perbandingan 5 Kasta Donatur (Trial 30 Hari)',
        caste_tbl_feature: 'Fitur & Benefit',
        caste_tbl_price: 'Harga Paket',
        caste_tbl_homes: 'Maksimal Homes',
        caste_tbl_ah: 'Slot Lelang (/ah)',
        caste_tbl_ce: 'Custom Enchants / Item',
        caste_tbl_bank: 'Bunga Bank (/bank)',
        caste_tbl_eco: 'Bonus Jual & EXP',
        caste_tbl_rtp: 'Cooldown RTP',
        caste_tbl_fish: 'Hybrid Auto-Fish',
        caste_tbl_util: 'Utilitas Portabel',
        caste_tbl_nick: 'Nickname (/nick)*',
        caste_tbl_bp: 'Bonus BattlePass*',
        caste_tbl_kit: 'Bonus Saldo & Kit*',
        caste_tbl_note: '* Khusus pembelian paket Permanen (seumur hidup). Paket Trial 30 & 120 Hari tidak menyertakan bonus satu kali, Kit permanen, atau BattlePass gratis.',
        caste_val_std: 'Standar',
        caste_val_no: 'Tidak',
        caste_rtp_sions: '50 dtk',
        caste_rtp_emp: '1m 10d',
        caste_rtp_sov: '1m 35d',
        caste_rtp_arc: '2 mnt',
        caste_rtp_asc: '2m 15d',
        caste_fish_sions: 'Penuh · 50% Umpan · +25% AFK',
        caste_fish_emp: 'Penuh · 40% Umpan · +20% AFK',
        caste_fish_sov: 'Penuh · 30% Umpan · +15% AFK',
        caste_fish_arc: 'Trident & Depths · 20% Umpan · +10% AFK',
        caste_fish_asc: 'Trident Rod · 10% Umpan',
        caste_nick_sions: 'Warna & Gradien*',
        caste_nick_emp: 'Warna Solid*',
        caste_nick_sov: 'Nama Samaran*',
        caste_bp_sions: 'Gratis Sio+Exsio & 15% Off*',
        caste_bp_emp: 'Gratis Sio & 10% Off*',
        caste_kit_sions: 'Rp 300rb · 5 Kit*',
        caste_kit_emp: 'Rp 180rb · 4 Kit*',
        caste_kit_sov: 'Rp 120rb · 3 Kit*',
        caste_kit_arc: 'Rp 80rb · 2 Kit*',
        caste_kit_asc: 'Rp 50rb · 1 Kit*',
        caste_staff_conclave_badge: 'Aetherion Conclave',
        caste_staff_mod_badge: 'Tim Moderasi',
        caste_staff_ancestor_desc: 'Pemilik dan perancang utama hukum dunia, siklus musim 120 hari, serta arah pengembangan.',
        caste_staff_architect_desc: 'Arsitektur dunia, pembangunan ibukota kerajaan, dungeon, dan stabilitas teknis plugin.',
        caste_staff_overseer_desc: 'Audit keseimbangan ekonomi, inspeksi celah anomali, dan integritas kompetisi.',
        caste_staff_duke_desc: 'Operator dan pengawasan administrasi realm bersama Dewan Otoritas.',
        caste_staff_warden_desc: 'Penegakan peraturan server, penanganan tiket banding, dan koordinasi moderasi.',
        caste_staff_herald_desc: 'Pembimbing warga baru, moderasi obrolan harian, dan dukungan komunitas Discord.',
        caste_citizen_badge: 'Gratis Bawaan',
        caste_citizen_title: 'Kasta Awal Semua Pemain',
        caste_citizen_desc: 'Setiap warga baru langsung mendapatkan akses penuh ke inti permainan Apexsions tanpa biaya, dari memilih kerajaan hingga mendaki Level 100.',
        caste_citizen_p1: 'Bebas pilih 3 Kerajaan (Zenithar, Solterra, Sylvamoor)',
        caste_citizen_p2: 'Klaim wilayah (/k claim), Lelang (/ah) & Custom Enchants (/ce)',
        caste_citizen_p3: 'Progresi Level 1 sampai 100, BattlePass gratis & 48 Ikan',
        caste_citizen_p4: 'Dukungan penuh Java & Bedrock 26.3 lewat port default',
        home_map: 'Buka peta dunia 3D',
        home_rank_title: 'Hierarki 12 Kasta',
        home_rank_wiki: 'Panduan kasta lengkap',
        home_rank_shop: 'Lihat di Toko',
        home_join_title: 'Cara Bergabung',
        home_join_intro: 'Buka menu Multiplayer di Minecraft 26.3 (Java atau Bedrock terbaru), lalu tambahkan alamat server sesuai edisimu.',
        home_join_guide: 'Panduan 15 Menit',
        home_join_link: 'Di lobi, ketik <code>/link</code> untuk menautkan akun Minecraft ke portal web.',
        home_news_title: 'Kabar dari server.',
        home_news_sub: 'Pembaruan terbaru, acara musim, dan panduan inti peradaban.',
        home_news_all: 'Semua pengumuman',
        home_world_lead_a: 'Satu Dunia.',
        home_world_lead_b: 'Tiga Kedaulatan.',
        home_rank_lead_a: 'Tatanan Kasta.',
        home_rank_lead_b: 'Dari Wanderer hingga Puncak.',
        home_hero_discord: 'Gabung Discord',
        home_hero_compat: 'Java & Bedrock 26.3 · Default Port',
        home_pillar1_title: 'Ekonomi Rupiah & Diamond',
        home_pillar1_desc: 'Pasar dinamis berbasis pasokan, lelang 24 jam (/ah), dan barter escrow bebas duplikasi.',
        home_pillar2_title: '182 Custom Enchants',
        home_pillar2_desc: 'Tujuh tier sihir (/ce), bonus set armor, dan Smart PvP Normalizer berbasis skill.',
        home_pillar3_title: 'Fishing & Crates Pity',
        home_pillar3_desc: '48 spesies ikan, Minigame Fisch, Hybrid Auto-Fish, Fishing Vault 1.620 slot, dan peti hadiah pity.',
        home_cta_title: 'Petualanganmu dimulai di sini.',
        home_cta_sub: 'Siapkan perlengkapanmu, pilih kerajaan, dan bangun wilayah bersama pemain lain di Paper 26.3.',
        home_cta_ip_label: 'Salin alamat server (Java & Bedrock 26.3)',
        home_cta_step1: '1. Salin IP',
        home_cta_step2: '2. Buka Minecraft 26.3',
        home_cta_step3: '3. Tambah Server',
        home_motion_on: 'Animasi aktif',
        home_motion_off: 'Animasi mati',
        shop_pay_label: 'Metode Pembayaran Resmi:',
        shop_pay_note: 'Konfirmasi & aktivasi langsung lewat WhatsApp Founder',
        nav_menu: 'Menu',
        footer_mojang: 'Bukan produk resmi Minecraft. Tidak disetujui oleh atau berafiliasi dengan Mojang maupun Microsoft.',
        footer_top: 'Kembali ke atas',
        nav_civilizations: 'Peradaban',
        nav_gameplay: 'Gameplay',
        nav_leaderboard: 'Leaderboard',
        nav_realm: 'Dunia',
        nav_feed: 'Kronik Realm',
        nav_bounties: 'Papan Buronan',
        nav_map: 'Atlas Realm',
        nav_shop: 'Toko',
        nav_more: 'Lainnya',
        nav_wiki: 'Wiki',
        nav_wiki_sub: 'Mekanisme sistem, kasta & penempaan',
        nav_rules: 'Peraturan',
        nav_rules_sub: 'Tata tertib dan etika kedaulatan realm',
        nav_vote: 'Vote',
        nav_vote_sub: 'Vote harian & raih hadiah in-game',
        nav_server_map: 'Server Map',
        nav_discord: 'Discord',
        nav_btn_discord: 'Discord',
        shop_perks_show_all: 'Lihat Semua Benefit',
        shop_perks_hide: 'Sembunyikan Benefit',
        fg_title: 'Codex Memancing',
        fg_desc: 'Panduan visual ringkas untuk 48 spesies ikan (Air, Lava & Void), 15 joran, 4 mode minigame, Skill Entropy, Augment, Gear Nelayan, dan Totem.',
        fg_btn_lb: 'Papan Peringkat',
        fg_step1_tag: 'LANGKAH 1/4',
        fg_step1_t: 'Ambil Joran & Ke Kolam',
        fg_step1_d: 'Beli joran pertama di /fish shop lalu teleport ke kolam lewat /fishingarea.',
        fg_step2_tag: 'LANGKAH 2/4',
        fg_step2_t: 'Lempar & Main Minigame',
        fg_step2_d: 'Tunggu cipratan air/lava/void lalu selesaikan 1 dari 4 minigame pixel-art (atau /autofish).',
        fg_step3_tag: 'LANGKAH 3/4',
        fg_step3_t: 'Jual atau Panen Entropy',
        fg_step3_d: 'Tukar ikan menjadi Rupiah di /fish sell atau potong menjadi Entropy di /fish gut.',
        fg_step4_tag: 'LANGKAH 4/4',
        fg_step4_t: 'Upgrade & Endgame',
        fg_step4_d: 'Naikkan 6 skill (/fish skills), pasang Augment, bangun Totem & kejar ikan Primadona 1.5x.',
        fg_mg_title: '4 Mode Minigame Pixel-Art',
        fg_mg_1: 'Klik/tahan agar ikon ikan tetap berada di dalam kotak biru sampai bilah progres penuh.',
        fg_mg_2: 'Tarik saat tali hijau, lepas saat memerah supaya senar tidak putus.',
        fg_mg_3: 'Klik kanan tepat ketika jarum penunjuk melintasi area hijau/emas.',
        fg_mg_4: 'Ikuti urutan tombol arah W A S D yang muncul di atas hotbar (khusus Lava/Void).',
        fg_fish_title: 'Katalog 48 Ikan',
        fg_env_all: 'Semua (48)',
        fg_search_ph: 'Cari nama ikan atau ID...',
        fg_rods_title: '15 Joran Resmi (/fish shop)',
        fg_totem_title: 'Resep Fishing Totem (3 Blok)',
        fg_totem_desc: 'Tumpuk 3 blok vertikal dekat kolam, lalu Shift + Klik Kanan memakai pancingan untuk aura Luck & Bobot 15 menit (radius 16 blok).',
        fg_gear_title: 'Gear & Set Armor Nelayan (/fish gear)',
        fg_skills_title: '6 Skill Pasif Entropy (/fish skills)',
        fg_aug_title: '10 Batu Augment Joran (/fish augment)',
        nav_features: 'Fitur',
        nav_login: 'Masuk',
        nav_register: 'Daftar',
        nav_acc_registered: 'AKUN TERDAFTAR',
        nav_profile: 'Profil Pemain',
        nav_link_mc: 'Tautkan Minecraft',
        nav_order_history: 'Riwayat Belanja',
        nav_admin_panel: 'Admin Panel',
        nav_logout: 'Keluar',

        // Admin Market
        admin_market_title: 'Kingdom Market & Shop Admin',
        admin_market_subtitle: 'Kendali terpusat perbankan komoditas, tarif pajak 3 kerajaan, kurva saturasi pasokan, dan katalog item in-game.',
        admin_market_sync_btn: 'Sinkronkan ke Game Server',
        admin_market_reset_btn: 'Reset ke Standar Seimbang',
        admin_market_total_items: 'Total Komoditas',
        admin_market_avg_ratio: 'Rata-Rata Rasio Jual',
        admin_market_taxes: 'Tarif Pajak Kerajaan',
        admin_market_bridge_status: 'WebBridge Status',
        tab_kingdoms: 'Tiga Kerajaan & Pajak',
        tab_dynamics: 'Pasar Dinamis & Cuaca',
        tab_catalog: 'Katalog Item & Harga',
        tab_sync: 'Sinkronisasi & API',

        // Hero
        hero_brand_mark: 'APEXSIONS • SERVER MINECRAFT INDONESIA',
        hero_axis_foundation: 'FONDASI',
        hero_axis_nobles: 'BANGSAWAN',
        hero_axis_admin: 'ADMINISTRASI',
        hero_axis_authority: 'OTORITAS',
        hero_axis_apex: 'PUNCAK',
        hero_headline: 'The Peak Civilizations',
        hero_subtext: 'Dua belas kasta sosial, tiga pilihan kerajaan, dan dunia survival yang dibangun langsung oleh para pemain.',
        hero_btn_explore: 'JELAJAHI KERAJAAN',
        hero_btn_guide: 'PANDUAN MASUK',
        hero_ip_label: 'SERVER IP',
        hero_status_online: 'SERVER ONLINE',
        hero_status_offline: 'SERVER OFFLINE',
        hero_status_ready: 'Gerbang Terbuka • Siap Menjelajah',
        hero_status_resting: 'Dunia Sedang Beristirahat',
        hero_status_maintenance: 'Sedang Pemeliharaan',
        hero_status_crossplay_ready: 'Java & Bedrock Siap',
        hero_citizens: 'Warga',
        // Server Map Section (Tactical Cartography & Sovereign Atlas)
        map_kicker: 'PETA 3D LIVE',
        map_title: 'Jelajahi Dunia Apexsions dalam 3D',
        map_lead: 'Lihat seluruh dunia Apexsions secara real-time lewat BlueMap 3D. Pantau wilayah kerajaan, pemukiman warga, dan aktivitas pemain langsung dari browser.',
        map_status_online: 'ATLAS ONLINE',
        map_status_standby: 'ATLAS STANDBY',
        map_feat_persp_title: 'Navigasi Bebas 360°',
        map_feat_persp_desc: 'Rotasi bebas, sudut isometrik, dan inspeksi detail kontur dunia.',
        map_feat_track_title: 'Posisi Pemain Live',
        map_feat_track_desc: 'Pantau koordinat dan posisi pemain yang sedang online secara real-time.',
        map_feat_bounds_title: 'Wilayah 3 Kerajaan',
        map_feat_bounds_desc: 'Visualisasi batas wilayah Zenithar, Solterra, dan Sylvamoor.',
        map_btn_open: 'Buka Peta 3D BlueMap',
        map_tab_note: 'Buka BlueMap Full Screen di Tab Baru',
        map_viewport_tag: 'BLUEMAP 3D // LIVE',
        map_viewport_title: 'Peta 3D Tiga Kerajaan',
        map_viewport_prompt: 'BUKA PETA LAYAR PENUH',
        map_telemetry_center: 'PUSAT TIGA KERAJAAN',
        map_hud_scope: 'STATUS MAP: AKTIF',

        // World & Lore
        world_kicker: 'LORE & TIGA KERAJAAN',
        world_title: 'Runtuhnya Kekaisaran Sions & Eksodus Tiga Kerajaan',
        world_lead: 'Dahulu kala, satu peradaban tunggal yang mahaluas, <strong>Kekaisaran Sions</strong>, menaungi seluruh benua Apexsions. Kehancuran tiba ketika sang kaisar terakhir memprakarsai <em>Operasi Tabula Obscura</em> dan membuka celah ke <strong>Dimensi Kegelapan Umbra</strong> demi membebaskan manusia dari pengawasan Aetherion. Ledakan <em>Dark Rift</em> menenggelamkan ibukota menjadi <strong>Laut Interdicta</strong> dan memicu <em>Eksodus Akbar</em> ke tiga penjuru: <strong>Zenithar</strong> (Timur Laut), <strong>Solterra</strong> (Timur), dan <strong>Sylvamoor</strong> (Barat). Kini pada <strong>Fase 1</strong>, <em>Aetherial Conclave</em> menyegel gerbang Nether (<em>Cinder Veil</em>) dan The End (<em>Fractured Edge</em>) hingga tiga kerajaan cukup kuat menahan <strong>Void Corrosion</strong> dan kebangkitan celah Umbra.',

        // Kingdoms
        label_characteristics: 'Karakteristik Wilayah',
        label_buffs: 'Buff Kondisi Sejarah',
        label_debuffs: 'Debuff Kondisi Fisik',
        zenithar_type: 'TERITORI TIMUR • DINASTI KERAJAAN',
        zenithar_badge: 'TIMUR',
        zenithar_desc: 'Dipimpin oleh keluarga dinasti dan pengawal elit Kekaisaran Sions yang berhasil mempertahankan diri dari malapetaka, mengungsi ke timur menuju puncak cakrawala (Zenith). Menjunjung tinggi kemurnian tata krama istana, kavaleri suci, dan kubah menara langit.',
        zenithar_spec1: 'Puncak Cakrawala & Solarium Spire Citadel',
        zenithar_spec2: 'Penambangan Emas Murni & Arsitektur Megah',
        zenithar_buffs: '<span class="text-success fw-semibold">+8% Speed</span>, <span class="text-success fw-semibold">+15% Luck</span>, <span class="text-success fw-semibold">[Royal Discipline] +6% All Damage</span>, <span class="text-success fw-semibold">[Royal Aegis] 20% Reduksi Damage Masuk</span>, <span class="text-success fw-semibold">Diskon 30% Pajak Lelang &amp; Bunga Bank +25%</span>.',
        zenithar_debuffs: '<span class="apx-debuff-text fw-semibold">+15% Kerentanan Racun &amp; Wither</span>, <span class="apx-debuff-text fw-semibold">+12% Cepat Lapar</span>, <span class="apx-debuff-text fw-semibold">-10% Kecepatan Menambang</span>, biaya tempa anvil sedikit lebih mahal (+1 Level EXP).',
        zenithar_link: 'Pelajari Kerajaan Zenithar',

        solterra_type: 'TERITORI SELATAN • MAGICIAN & VETERAN',
        solterra_badge: 'SELATAN',
        solterra_desc: 'Dibentuk oleh para pesulap tempur agung (arcanists) serta prajurit garis depan terkuat bekas legiun Sions yang bermigrasi ke wilayah selatan. Memadukan kedahsyatan sihir elemen api dengan kekuatan fisik brutal tanpa ampun untuk menaklukkan alam yang mematikan.',
        solterra_spec1: 'Cadas Vulkanik, Kawah Lahar & Ignis Bastion',
        solterra_spec2: 'Penempaan Senjata Berat & Nilai Jual Ore Tinggi',
        solterra_buffs: '<span class="text-success fw-semibold">[Battle Momentum] +15% Total Damage</span>, <span class="text-success fw-semibold">+10% Critical Damage</span>, <span class="text-success fw-semibold">+10% Mining Speed</span>, <span class="text-success fw-semibold">Rasio Jual Ore Tinggi (30%)</span>.',
        solterra_debuffs: '<span class="apx-debuff-text fw-semibold">-2 HP Maksimal (9 Hati)</span>, <span class="apx-debuff-text fw-semibold">+8% Damage Masuk</span>, <span class="apx-debuff-text fw-semibold">+7% Cepat Lapar</span>, lahan pertanian cepat kering di tanah cadas.',
        solterra_link: 'Pelajari Kerajaan Solterra',

        sylvamoor_type: 'TERITORI BARAT • PEKERJA & PEJUANG RIMBA',
        sylvamoor_badge: 'BARAT',
        sylvamoor_desc: 'Dibangun oleh kaum pekerja, pembangun, petani lumbung, serta prajurit garda rakyat (pengguna sihir alam dasar dan prajurit non-sihir) yang mengungsi ke belantara rimba barat. Mengisolasi diri dari ambisi kekuasaan dan hidup selaras menjaga kelestarian Pohon Dunia.',
        sylvamoor_spec1: 'Rimba Kanopi Purba, Samudra Kristal & Eldergrove',
        sylvamoor_spec2: 'Lumbung Agrikultur, Alkemis Herbal & Pangan',
        sylvamoor_buffs: '<span class="text-success fw-semibold">[Nature\'s Blessing] +2 HP Maksimal (11 Hati)</span>, <span class="text-success fw-semibold">+12% Luck</span>, <span class="text-success fw-semibold">+7% Extra Mob Drop</span>, <span class="text-success fw-semibold">Defense Rimba (+15%)</span>, <span class="text-success fw-semibold">Racun Berhenti di 3 Hati</span>, <span class="text-success fw-semibold">Kelembapan Lahan Abadi</span>.',
        sylvamoor_debuffs: '<span class="apx-debuff-text fw-semibold">Mabuk Ketinggian di Y > 110</span> (Hunger/Weakness), <span class="apx-debuff-text fw-semibold">+15% Damage Terbakar Api</span>, <span class="apx-debuff-text fw-semibold">-10% Serangan PvP & Mining</span>.',
        sylvamoor_link: 'Pelajari Kerajaan Sylvamoor',

        // Ledger
        ledger_title_war: 'Perjanjian Kedaulatan & Kingdom War',
        ledger_badge_war: 'DEKRIT REALM',
        ledger_desc_war: 'Setiap warga bebas memilih baiat kepada satu kerajaan. Pertahankan perbatasan teritori, bangun benteng pertahanan, dan rebut supremasi pada Kingdom War mingguan.',
        ledger_link_war: 'Dekrit Kedaulatan Kerajaan',
        ledger_title_econ: 'Ekonomi Pasar Terbuka & Escrow',
        ledger_badge_econ: 'DUAL-CURRENCY',
        ledger_desc_econ: 'Sistem transaksi ganda Rupiah (Rp) dan Diamond 💎. Kuasai pasar dinamis berbasis supply-demand (/shop), lelang aman Escrow, dan pertukaran barter langsung lintas kerajaan.',
        ledger_link_econ: 'Mekanisme Pasar & Escrow',
        ledger_link_econ_shop: 'Kunjungi Toko Peradaban',
        ledger_title_ench: 'Sistem Penempaan & 182 Enchants',
        ledger_badge_ench: '7 TIER KEKUATAN',
        ledger_desc_ench: 'Tujuh tingkatan custom enchants melalui Alchemist dan Tinkerer, dipadukan dengan set bonus armor legendaris yang seimbang dan teruji untuk pertempuran kedaulatan.',
        ledger_link_ench: 'Ensiklopedia Penempaan',
        realm_tag: 'ARSIP WILAYAH REALM',
        realm_title: 'BENTANG ALAM PERADABAN',
        realm_sub: 'Dari benteng ibukota yang kokoh hingga hamparan alam liar yang menanti untuk ditaklukkan.',

        // Caste Hierarchy
        caste_kicker: 'SISTEM RANK & KASTA',
        caste_title: 'Hierarki 12 Kasta Apexsions',
        caste_lead: 'Dari pemain baru (Wanderer) hingga jajaran founder, setiap rank memiliki weight, batas klaim wilayah, dan hak istimewa tersendiri di server.',
        caste_filter_all: 'SEMUA KASTA (11)',
        caste_filter_apex: 'PUNCAK LELUHUR (1)',
        caste_filter_authority: 'DEWAN OTORITAS (2)',
        caste_filter_staff: 'ADMINISTRASI & STAF (2)',
        caste_filter_nobles: 'ORDO BANGSAWAN (5)',
        caste_filter_pioneers: 'WARGA BARU (1)',
        caste_tab_authority: 'Founder & Otoritas (3)',
        caste_tab_nobles: 'Rank Donatur (5)',
        caste_tab_staff: 'Staf & Moderator (2)',
        caste_tab_foundation: 'Warga Baru (1)',
        dock_civ: 'Kerajaan',
        dock_map: 'Peta 3D',
        dock_ranks: 'Kasta',
        dock_join: 'Cara Masuk',

        // Onboarding
        step_kicker: 'PANDUAN PEMULA',
        step_title: 'Cara Masuk ke Server Apexsions',
        step_lead: 'Tiga langkah mudah untuk mulai bermain di Java Edition maupun Bedrock Edition.',
        step1_phase: 'LANGKAH 1',
        step1_title: 'Klien Minecraft 26.3',
        step1_desc: 'Gunakan Minecraft versi resmi atau launcher pilihanmu pada versi <strong>26.3</strong>. Mendukung penuh koneksi <strong>Java Edition &amp; Bedrock Edition</strong>.',
        step1_meta: 'Java & Bedrock Crossplay',
        step2_phase: 'LANGKAH 2',
        step2_title: 'Alamat Server & Port',
        step2_desc: 'Buka menu Multiplayer dan masukkan alamat server <code>apexsions.com</code> (Java Port <code>25565</code> &amp; Bedrock Port <code>19132</code> — keduanya port default, tanpa perlu ganti port). Alias <code>play.apexsions.com</code> juga aktif.',
        step2_copy_java: 'Salin Java • apexsions.com',
        step2_copy_bedrock: 'Salin Bedrock • apexsions.com (19132)',
        step3_phase: 'LANGKAH 3',
        step3_title: 'Tautkan Akun (/link)',
        step3_desc: 'Setelah berada di lobi server, ketik perintah <code>/link</code> untuk menerima kode verifikasi guna menautkan akun dengan portal web.',
        step3_btn_link: 'Buka Portal Tautkan',
        step3_registered: 'Akun Anda Terdaftar',
        step3_btn_register: 'Daftar Akun Web',
        guide_callout_badge: 'PANDUAN KILAT PEMAIN BARU',
        guide_callout_title: 'Baru Pertama Kali Masuk ke Server?',
        guide_callout_desc: 'Pelajari panduan 15 menit pertama: cara mengambil starter kit, memilih kerajaan, klaim lahan rumah, hingga mencari uang Rupiah pertama.',
        guide_callout_btn: 'Buka Panduan 15 Menit',

        // Footer
        footer_desc: 'Apexsions adalah server Minecraft Survival & Kingdom Indonesia di versi 26.3 dengan 3 kerajaan unik, ekonomi dinamis, dan sistem kasta kompetitif.',
        footer_subline: 'MINECRAFT 26.3 • SURVIVAL & KINGDOM',
        footer_col_civ: 'Jelajahi',
        footer_col_guides: 'Panduan & Aturan',
        footer_col_community: 'Komunitas',
        footer_three_kingdoms: 'Tiga Kerajaan',
        footer_caste_hierarchy: 'Hierarki Kasta',
        footer_wiki_archive: 'Arsip Wiki',
        footer_vote_support: 'Dukung Vote',
        footer_how_to_join: 'Cara Bergabung',
        footer_encyclopedia: 'Ensiklopedia Pemain',
        footer_official_rules: 'Peraturan Resmi',
        footer_terms_trans: 'Ketentuan Transaksi',
        footer_help_center: 'Pusat Bantuan',
        footer_copyright: 'Apexsions. Seluruh hak cipta dilindungi.',
        footer_sub_copyright: 'Dibangun bersama komunitas, untuk peradaban yang berdaulat.',
        footer_terms: 'Syarat & Ketentuan',
        footer_privacy: 'Kebijakan Privasi',
        footer_contact: 'Kontak',
        // Rules Page (Concise Scannable Codex)
        rules_breadcrumb: 'Peraturan Server',
        rules_header_title: 'Peraturan Server Apexsions',
        rules_header_desc: 'Ringkas, tegas, dan berlaku sama untuk semua warga maupun donatur di Java & Bedrock.',
        rules_tldr_ok_title: 'Diizinkan di Server',
        rules_tldr_ok_1: 'Mod performa & visual: <code>OptiFine</code>, <code>Sodium</code>, <code>Iris</code>, <code>ReplayMod</code>, serta <code>Litematica</code> (hanya tampilan, tanpa auto-printer).',
        rules_tldr_ok_2: 'Maksimal <code>2 akun pribadi</code> per pemain (tidak dipakai menimbun kit atau memanipulasi vote).',
        rules_tldr_ok_3: 'PvP dan serangan wilayah resmi saat jadwal <code>Kingdom War</code> berlangsung.',
        rules_tldr_ban_title: 'Langsung Ban Permanen',
        rules_tldr_ban_1: '<code>X-Ray</code> (mod/texture pack), <code>Baritone</code>, <code>Killaura</code>, <code>Fly</code>, <code>Auto-Clicker</code>, dan <code>Freecam</code> tak resmi.',
        rules_tldr_ban_2: 'Duplikasi item/saldo Rupiah, eksploitasi bug, serta <code>Ban Evasion</code> memakai akun alt.',
        rules_tldr_ban_3: 'Ujaran kebencian SARA, penghinaan keluarga, doxxing, ancaman DDoS, dan penipuan uang riil.',
        rules_search_ph: 'Cari aturan (mis. X-Ray, alt, grief)...',
        rules_filter_cat: 'Kategori',
        rules_cat_all: 'Semua Pasal',
        rules_filter_sev: 'Tingkat Sanksi',
        rules_quick_report_title: 'Lihat Pelanggaran?',
        rules_quick_report_desc: 'Laporkan langsung di in-game agar 50 baris chat otomatis terekam staf:',
        rules_nav_sanctions: 'Lihat Matriks Sanksi',
        rules_prevention_title: 'Proteksi otomatis server',
        rules_p1_title: 'I. Chat & Sosial',
        rules_r1_1_title: 'Spam, Flood & Caps-Lock Berlebihan',
        rules_r1_1_desc: 'Dilarang mengirim pesan berulang cepat, memenuhi chat dengan simbol kosong, atau memakai Caps-Lock terus-menerus.',
        rules_r1_1_prev: 'SpamChecker membatasi maksimal 3 pesan per 4 detik (jeda 1,2 dtk), deteksi kemiripan 80%, dan meredam Caps-Lock otomatis.',
        rules_r1_2_title: 'Bahasa Kasar, Provokasi & Konten NSFW',
        rules_r1_2_desc: 'Dilarang memakai makian vulgar, konten seksual eksplisit, atau provokasi toksik di chat global, kerajaan, maupun /tell.',
        rules_r1_2_prev: 'ProfanityChecker dengan normalisasi leetspeak otomatis menyensor kata terlarang sebelum tampil di layar publik.',
        rules_r1_3_title: 'Bullying & Pelecehan Personal',
        rules_r1_3_desc: 'Dilarang mengintimidasi atau merundung pemain secara personal. Rivalitas kerajaan tetap sebatas roleplay in-game.',
        rules_r1_3_prev: 'Perintah /report <player> <alasan> membekukan 50 baris chat terakhir langsung ke antrean staf tanpa celah edit bukti.',
        rules_r1_4_title: 'Ujaran Kebencian, SARA & Penghinaan Keluarga',
        rules_r1_4_desc: 'Nol toleransi untuk ujaran kebencian SARA, penistaan simbol negara, atau penghinaan terhadap keluarga pemain lain.',
        rules_r1_4_prev: 'HateSpeechChecker langsung memblokir pesan, membisukan pelanggar seketika, dan mengirim alert prioritas ke staf.',
        rules_p2_title: 'II. Gameplay & Fair Play',
        rules_r2_1_title: 'Cheat, Hack Client & Mod Ilegal',
        rules_r2_1_desc: 'Dilarang memakai X-Ray (mod/resource pack), Baritone, Litematica Auto-Printer, Auto-Clicker, Killaura, Fly, Speed, atau freecam tak resmi.',
        rules_r2_1_prev: 'Anti-Xray mode 2 menyamarkan ore server-side, membatasi jangkauan raytrace 5,8m, serta memantau lonjakan tambang ore.',
        rules_r2_2_title: 'Eksploitasi Bug & Duplikasi Item / Saldo',
        rules_r2_2_desc: 'Dilarang memanfaatkan bug Minecraft atau plugin untuk menggandakan barang maupun saldo Rupiah. Segera laporkan bug ke staf.',
        rules_r2_2_prev: 'ApexsionsEconomy menerapkan transaksi atomik ACID dengan penguncian state agar saldo dan item mustahil terduplikasi.',
        rules_r2_3_title: 'Griefing & Pencurian di Luar Perang Resmi',
        rules_r2_3_desc: 'Dilarang merusak atau mencuri di lahan klaim rumah maupun wilayah kerajaan lain tanpa izin, kecuali saat jadwal resmi Kingdom War.',
        rules_r2_3_prev: 'Sistem klaim (/claim, /trust, /claim info) otomatis membatalkan bongkar blok, tuang cairan, dan buka peti oleh orang luar.',
        rules_r2_4_title: 'Redstone Loop & Mesin Lag',
        rules_r2_4_desc: 'Dilarang membuat clock redstone tanpa saklar pemutus atau mesin masif yang sengaja menurunkan TPS server.',
        rules_r2_4_prev: 'Redstone Watchdog otomatis membekukan sirkuit berdetik berlebih demi menjaga server tetap stabil di 20 TPS.',
        rules_r2_5_title: 'Combat Logging (Kabur Saat PvP)',
        rules_r2_5_desc: 'Dilarang sengaja keluar dari server (disconnect / Alt+F4) saat sedang dalam pertarungan PvP aktif.',
        rules_r2_5_prev: 'CombatTag mengunci status tempur selama 15 detik; keluar saat aktif langsung mengeksekusi karakter dan menjatuhkan inventory.',
        rules_p3_title: 'III. Akun & Staf',
        rules_r3_1_title: 'Berbohong ke Staf & Ban Evasion',
        rules_r3_1_desc: 'Dilarang memalsukan bukti laporan atau memakai akun alternatif untuk bermain saat akun utama sedang menjalani sanksi.',
        rules_r3_1_prev: 'Pemeriksaan UUID dan jejak koneksi IP otomatis mendeteksi akun terkait sanksi aktif dan menolak login.',
        rules_r3_2_title: 'Batas Multi-Akun (Maksimal 2 Alt)',
        rules_r3_2_desc: 'Setiap pemain maksimal memiliki 2 akun pribadi. Dilarang memakai alt untuk menimbun starter kit, manipulasi vote, atau lelang.',
        rules_r3_2_prev: 'Protokol /link membatasi satu akun Minecraft terverifikasi per akun portal web untuk pemerataan hadiah.',
        rules_r3_3_title: 'Penyamaran Identitas Staf',
        rules_r3_3_desc: 'Dilarang meniru nama, prefix, atau mengaku sebagai staf (Ancestor, Architect, Overseer, Duke, Warden, Herald) untuk menipu warga.',
        rules_r3_3_prev: 'ranks.yml otomatis memblokir perubahan /nick yang memakai kata kunci kasta staf.',
        rules_p4_title: 'IV. Keamanan & Hukum',
        rules_r4_1_title: 'Promosi Server Luar Tanpa Izin',
        rules_r4_1_desc: 'Dilarang menyebarkan IP server Minecraft lain, tautan Discord luar, atau iklan komersial tanpa izin pengelola.',
        rules_r4_1_prev: 'AdvertisementChecker memindai IPv4, domain, dan undangan Discord luar secara real-time lalu membatalkan pengiriman.',
        rules_r4_2_title: 'Doxxing & Ancaman Serangan Siber',
        rules_r4_2_desc: 'Dilarang keras menyebarkan data pribadi orang lain tanpa izin maupun mengancam serangan DDoS atau peretasan jaringan.',
        rules_r4_2_prev: 'Infrastruktur Apexsions memakai mitigasi DDoS, enkripsi TLS, dan isolasi kredensial pemain.',
        rules_r4_3_title: 'Penipuan Transaksi Uang Riil & UU ITE',
        rules_r4_3_desc: 'Dilarang melakukan penipuan uang riil, jual-beli akun curian, atau transaksi pasar gelap di luar Toko resmi Apexsions.',
        rules_r4_3_prev: 'Transaksi resmi hanya lewat Toko web.apexsions.com & WhatsApp Founder terverifikasi dengan catatan audit permanen.',
        rules_sanction_title: 'Matriks Eskalasi Sanksi',
        rules_t1_badge: 'Tingkat I',
        rules_t1_type: 'Spam ringan, Caps-Lock berlebihan, pelanggaran format chat.',
        rules_t1_action: 'Peringatan tertulis · Mute otomatis 15–60 detik.',
        rules_t2_badge: 'Tingkat II',
        rules_t2_type: 'Toksisitas berulang, provokasi vulgar, redstone lag ringan.',
        rules_t2_action: 'Mute 1–24 jam · Kick · Pembersihan mesin lag.',
        rules_t3_badge: 'Tingkat III',
        rules_t3_type: 'Griefing wilayah, pelecehan berat, combat log berulang, promosi server lain.',
        rules_t3_action: 'Temp Ban 3–14 hari · Rollback kerusakan wilayah.',
        rules_t4_badge: 'Tingkat IV',
        rules_t4_type: 'Hack client, duplikasi item, doxxing, SARA ekstrem, penipuan, ban evasion.',
        rules_t4_action: 'Permanent Ban · Blacklist IP/UUID · Sita seluruh aset.',
        rules_appeal_title: 'Merasa Sanksi Kurang Tepat?',
        rules_appeal_desc: 'Ajukan banding resmi dengan bukti kronologis melalui tiket staf di Discord resmi Apexsions.',
        rules_appeal_btn: 'Buka Tiket Banding',

        // Vote Page
        vote_breadcrumb: 'Bilik Suara (Vote)',
        vote_kicker: 'DUKUNGAN REALM & BILIK SUARA',
        vote_title: 'Suarakan Kedaulatan Apexsions',
        vote_desc: 'Setiap suara yang Anda berikan memperluas jangkauan peradaban Apexsions ke seluruh penjuru dunia. Sebagai wujud terima kasih, para tetua kerajaan menganugerahi hadiah pusaka, kunci peti langka, dan akselerasi progres untuk setiap suara sah.',
        vote_cd_24h: 'Cooldown 24 Jam',
        vote_cd_12h: 'Cooldown 12 Jam',
        vote_top_servers: 'Daftar Server Teratas',
        vote_global_ranks: 'Peringkat Server Dunia',
        vote_creative_hub: 'Komunitas Kreatif Global',
        vote_p1_desc: 'Dukung peradaban di daftar server Minecraft paling bergengsi. Suara Anda menaikkan peringkat realm di mata komunitas global.',
        vote_p2_desc: 'Pilihan voting dengan jeda reset lebih cepat (12 jam). Berikan suara dua kali sehari untuk memaksimalkan perolehan kunci peti.',
        vote_p3_desc: 'Sentra kreasi arsitektur dan skin Minecraft terbesar. Perkuat reputasi peradaban Apexsions di kancah internasional.',
        vote_instant_rewards: 'Imbalan Langsung:',
        vote_btn_now: 'Beri Suara Sekarang',
        vote_guide_kicker: 'TATA CARA KLAIM HADIAH',
        vote_guide_title: 'Tiga Langkah Mengklaim Hadiah di Dalam Game',
        vote_guide_desc: 'Sistem WebBridge Apexsions menyinkronkan data pemilih secara otomatis setiap detik.',
        vote_s1_badge: 'Nama Akun Akurat',
        vote_s1_title: 'Masukkan Username Minecraft',
        vote_s1_desc: 'Saat membuka halaman voting salah satu platform di atas, masukkan username Minecraft Anda secara persis (case-sensitive) tanpa spasi tambahan.',
        vote_s2_badge: 'Kirimkan Suara',
        vote_s2_title: 'Selesaikan Verifikasi Suara',
        vote_s2_desc: 'Selesaikan captcha pada situs voting dan tekan tombol kirim (Vote). Situs akan mengonfirmasi bahwa suara Anda telah tercatat sah.',
        vote_s3_badge: 'Klaim Otomatis',
        vote_s3_title: 'Pemberian Hadiah Instan',
        vote_s3_desc: 'Jika sedang online di server, hadiah langsung masuk ke tas Anda. Jika sedang offline, ketik perintah /claim atau /vote saat login.',
        vote_honor_badge: 'PAPAN KEHORMATAN BULANAN',
        vote_honor_reset: 'RESET SETIAP TGL 1',
        vote_honor_title: 'Penghargaan Voter Terbanyak',
        vote_honor_desc: 'Warga yang paling setia mengumandangkan nama peradaban Apexsions setiap bulan akan dianugerahi gelar kehormatan dan paket pusaka eksklusif oleh dewan kerajaan:',
        vote_top1_title: 'JUARA I • MAHKOTA KEDAULATAN',
        vote_top1_desc: 'Gelar [✦ TOP VOTER ✦] (30 Hari) + 3x Golden Keys + Rp 100.000',
        vote_top2_title: 'JUARA II • KESATRIA UTUSAN',
        vote_top2_desc: '2x Golden Keys + Rp 50.000 Uang Realm + 500 XP Pass',
        vote_top3_title: 'JUARA III • PEJUANG SUARA',
        vote_top3_desc: '1x Golden Key + Rp 25.000 Uang Realm + 250 XP Pass',
        vote_cta_kicker: 'GERBANG REALM SIAP MENYAMBUT',
        vote_cta_title: 'Masuk & Rasakan Kemakmurannya',
        vote_cta_desc: 'Setelah memberikan suara, sambungkan klien Anda ke dunia Apexsions untuk segera membuka peti keberuntungan di pelataran spawn utama.',
        vote_back_home: 'Kembali ke Beranda',
        vote_join_discord: 'Gabung Discord Komunitas',

        // Terms Page
        terms_breadcrumb: 'Syarat & Ketentuan',
        terms_kicker: 'KETENTUAN HUKUM & TRANSAKSI',
        terms_title: 'Syarat & Ketentuan Layanan Webstore',
        terms_desc: 'Dokumen ini mengatur hak, kewajiban, tata cara transaksi donasi, dan perolehan barang virtual di dalam ekosistem server Minecraft Apexsions. Dengan melakukan transaksi pada webstore, Anda menyetujui seluruh klausul di bawah ini.',
        terms_doc_version: 'VERSI DOKUMEN: 2026.2',
        terms_doc_updated: 'DIPERBARUI: 6 SEPTEMBER 2026',
        terms_art1_title: 'Sifat Produk Virtual & Pengiriman Instan',
        terms_art1_sub: 'Ketentuan Pengiriman Barang Digital Non-Fisik',
        terms_art1_desc: 'Seluruh item, kasta donatur (Sions, Emperor, Sovereign, Archon, Ascendant), Battlepass, kunci peti pusaka, kosmetik, serta saldo mata uang yang tertera di webstore Apexsions adalah barang/jasa virtual digital. Tidak ada barang berwujud fisik yang dikirimkan ke alamat Anda.',
        terms_art1_li1: 'Pesanan diproses dan dikirimkan secara instan melalui sistem sinkronisasi otomatis WebBridgeService segera setelah status pembayaran dikonfirmasi.',
        terms_art1_li2: 'Pastikan username Minecraft yang Anda masukkan saat checkout persis sama dengan akun di dalam game. Kesalahan pengetikan nama akun di luar tanggung jawab sistem otomatis.',
        terms_art2_title: 'Kanal Pembayaran Resmi & Verifikasi',
        terms_art2_sub: 'Saluran Transaksi Terverifikasi Manajemen',
        terms_art2_desc: 'Transaksi resmi hanya dilayani melalui webstore portal web.apexsions.com dan konfirmasi langsung ke WhatsApp Founder/Admin resmi Apexsions:',
        terms_art2_warn: 'Manajemen tidak pernah meminta password akun Minecraft Anda dan tidak bertanggung jawab atas transaksi yang dilakukan di luar nomor resmi di atas.',
        terms_art3_title: 'Kebijakan Pengembalian Dana & Anti-Chargeback',
        terms_art3_sub: 'Klausul Final Transaksi & Penegakan Integritas',
        terms_art3_desc: 'Karena manfaat produk virtual langsung diterapkan secara permanen atau berkala ke akun in-game, seluruh transaksi bersifat final dan tidak dapat dibatalkan atau dikembalikan (No Refund).',
        terms_art3_li1: 'Tindakan penarikan dana sepihak (chargeback, dispute, atau klaim fraud bank palsu) dianggap sebagai pelanggaran integritas berat dan akan memicu pemblokiran permanen (Blacklist IP & Akun) dari seluruh layanan server.',
        terms_art3_li2: 'Apabila terjadi kendala sistem di mana paket belum terkirim setelah 15 menit pasca-pembayaran berhasil, warga wajib membuka tiket investigasi di Discord resmi dengan melampirkan invoice transfer.',
        terms_art4_title: 'Kepatuhan Hukum & Batasan Hak Donatur',
        terms_art4_sub: 'Donasi Bukan Merupakan Kekebalan Hukum (Immunity)',
        terms_art4_desc: 'Kepemilikan kasta donatur adalah bentuk apresiasi dan kontribusi sukarela warga terhadap pembiayaan infrastruktur peladen. Kasta donatur tidak memberikan kekebalan hukum dari Peraturan Resmi Apexsions.',
        terms_art4_desc2: 'Donatur yang terbukti melanggar aturan berat (penggunaan cheat/klien ilegal, duplikasi ekonomi, exploit sistem, perundungan siber) tetap dikenai sanksi banned/mute sesuai matriks sanksi peradaban tanpa adanya kompensasi pengembalian dana.',
        terms_art5_title: 'Kesesuaian Minecraft Commercial Usage Guidelines (EULA)',
        terms_art5_sub: 'Kepatuhan Standar Mojang Studios & Microsoft',
        terms_art5_desc: 'Apexsions adalah peladen independen yang beroperasi selaras dengan Minecraft Commercial Usage Guidelines. Apexsions tidak berafiliasi dengan Mojang Studios atau Microsoft Corporation. Seluruh nama brand dan hak cipta terdaftar Minecraft adalah milik masing-masing pemiliknya.',
        terms_link_privacy: 'Baca Kebijakan Privasi & Perlindungan Data →',
        terms_link_rules: 'Baca Peraturan Lengkap Server',

        // Privacy Page
        privacy_breadcrumb: 'Kebijakan Privasi',
        privacy_kicker: 'KEBIJAKAN PRIVASI & PERLINDUNGAN DATA',
        privacy_title: 'Privasi & Keamanan Data Warga',
        privacy_desc: 'Apexsions memegang teguh integritas kedaulatan data warganya. Kami hanya menghimpun data yang esensial untuk sinkronisasi permainan, pengiriman paket webstore, dan perlindungan keamanan server dari ancaman siber.',
        privacy_doc_version: 'VERSI DOKUMEN: 2026.2',
        privacy_doc_updated: 'DIPERBARUI: 6 SEPTEMBER 2026',
        privacy_art1_title: 'Informasi yang Kami Himpun',
        privacy_art1_sub: 'Data Esensial untuk Menjalankan Ekosistem Peradaban',
        privacy_art1_desc: 'Saat Anda mendaftarkan diri, menautkan akun dengan perintah /link, atau bermain di dalam realm, sistem kami mencatat informasi berikut:',
        privacy_art1_li1: 'Identitas Karakter Minecraft: Nama pengguna (Username) dan nomor pengidentifikasi unik (UUID) resmi dari Mojang atau Floodgate (Bedrock).',
        privacy_art1_li2: 'Kredensial Akun Web: Alamat surel (email) aktif dan kata sandi yang telah dienkripsi secara satu arah dengan algoritma bcrypt berstandar industri.',
        privacy_art1_li3: 'Data Telemetri Jaringan: Alamat Protokol Internet (IP) dan catatan waktu login untuk mendeteksi upaya peretasan, serangan DDoS, serta pencegahan multi-akun ilegal (ban evasion).',
        privacy_art2_title: 'Tujuan & Pemanfaatan Data',
        privacy_art2_sub: 'Optimalisasi Layanan & Integritas Permainan',
        privacy_art2_desc: 'Data warga diolah secara ketat untuk keperluan operasional teknis berikut:',
        privacy_art2_li1: 'Mengonfirmasi dan mendistribusikan kasta donatur, kunci peti pusaka, serta koin yang dipesan melalui webstore secara otomatis via WebBridgeService.',
        privacy_art2_li2: 'Menjaga tatanan sosial server dari pemain toksik, cheater, dan pelaku duplikasi melalui sistem audit log staf terpusat.',
        privacy_art2_li3: 'Mengirimkan notifikasi pemulihan kata sandi atau pengumuman penting seputar pemeliharaan peradaban ke email terdaftar.',
        privacy_art3_title: 'Keamanan Finansial & Transaksi',
        privacy_art3_sub: 'Nol Penyimpanan Informasi Finansial Sensitif',
        privacy_art3_desc: 'Apexsions tidak pernah menyimpan nomor kartu kredit, debit, kode CVV, atau sandi perbankan Anda di server kami. Seluruh proses checkout dialihkan ke saluran pembayaran resmi terlisensi (Midtrans Gateway) atau konfirmasi manual WhatsApp founder berizin resmi dengan enkripsi TLS end-to-end.',
        privacy_art4_title: 'Kerahasiaan Mutlak Tanpa Pihak Ketiga',
        privacy_art4_sub: 'Komitmen Perlindungan Privasi Komunitas',
        privacy_art4_desc: 'Kami tidak pernah dan tidak akan pernah menjual, menyewakan, atau membagikan data identitas pribadi warga kepada pihak ketiga manapun untuk tujuan iklan atau pemasaran. Informasi hanya dapat dibuka apabila terdapat instruksi berkekuatan hukum resmi dari otoritas penegak hukum yang berwenang.',
        privacy_art5_title: 'Hak Warga atas Pengendalian Akun',
        privacy_art5_sub: 'Otentikasi Dua Faktor (2FA) & Penghapusan Data',
        privacy_art5_desc: 'Setiap warga memiliki hak penuh untuk mengakses riwayat akun, memperbarui email, mengaktifkan fitur perlindungan otentikasi dua faktor (2FA), atau meminta penghapusan akun secara permanen melalui Pengaturan Profil.',
        privacy_link_terms: 'Baca Syarat & Ketentuan Layanan Webstore →',
        privacy_link_rules: 'Baca Peraturan Lengkap Server',

        // Shop & Cart
        shop_kicker: 'TRANSAKSI RESMI PERADABAN',
        shop_hero_sub: 'Tingkatkan kasta, kedaulatan, dan supremasi peradabanmu di realm Apexsions dengan mandat resmi, kit berkala, serta perolehan sumber daya terpercaya.',
        shop_wa_title: 'Pemesanan Langsung & Terverifikasi via WhatsApp Founder',
        shop_wa_badge: 'AKTIVASI CEPAT',
        shop_wa_desc: 'Pilih paket yang diinginkan lalu hubungi salah satu dari 2 Founder resmi kami: Rifqi atau Friell. Pesanan diproses aman, transparan, dan langsung aktif ke in-game.',
        shop_btn_wa: 'Pesan Cepat via WhatsApp',
        shop_btn_details: 'Rincian & Benefit Lengkap',
        shop_choose_founder: 'Pilih Founder:',
        shop_direct_order: 'Pesan Langsung',
        shop_sidebar_account: 'Akun Pemain',
        shop_sidebar_account_desc: 'Masuk untuk melihat keranjang dan klaim perk otomatis ke dalam in-game.',
        shop_sidebar_help: 'BANTUAN & FOUNDER',
        shop_sidebar_help_desc: 'Butuh panduan donasi atau konfirmasi manual? Hubungi salah satu Founder resmi kami:',
        cart_kicker: 'KERANJANG BELANJA PERADABAN',
        cart_hero_sub: 'Periksa rincian pesanan paket kedaulatan Anda sebelum melanjutkan ke proses pembayaran atau aktivasi via WhatsApp.',
        cart_wa_title: 'Mau Aktivasi Instan Tanpa Antre?',
        cart_wa_desc: 'Anda dapat langsung konfirmasi dan pesan melalui WhatsApp ke 2 Founder resmi: Rifqi atau Friell.',

        // Wiki
        wiki_badge: 'ENSIKLOPEDIA & PANDUAN',
        wiki_portal_badge: 'ARSIP RESMI REALM',
        wiki_runtime_ver: '• Versi Runtime Minecraft 26.3',
        wiki_portal_title: 'Pusat Pengetahuan & Sejarah Peradaban Puncak',
        wiki_portal_desc: 'Selamat datang di ensiklopedia resmi Apexsions. Temukan dokumentasi lengkap tentang 3 Kerajaan berdaulat, 12 hierarki kasta resmi, 182 Custom Enchants beserta efek set bonus armor, sistem undian Crates, ekosistem bahari Fishing, sistem tempur RPG, panduan pasar dinamis, serta peta jalan dari pengelana menjadi penguasa wilayah.',
        wiki_popular_label: 'Topik Populer:',
        wiki_stat_categories: 'Kategori Utama',
        wiki_stat_articles: 'Artikel Terinci',
        wiki_stat_castes: 'Kasta Resmi',
        wiki_stat_enchants: 'Custom Enchants',
        wiki_search_placeholder: 'Cari topik atau perintah...',
        wiki_back_index: 'Kembali ke Indeks Wiki',
        wiki_open_guide: 'Buka Panduan Lengkap',
        wiki_no_results: 'Tidak Ada Hasil Ditemukan',
        wiki_all_categories: 'Jelajahi Seluruh Kategori',
        // Legal and Rules Additions
        legal_article_word: 'PASAL',
        rules_prevention_title: 'Proteksi otomatis server',
        rules_s_mute: 'Sanksi: Mute',
        rules_s_warn_mute: 'Sanksi: Peringatan / Mute',
        rules_s_mute_tempban: 'Sanksi: Mute &bull; Temp Ban',
        rules_s_perm_ban: 'Sanksi: Permanent Ban',
        rules_s_rollback_permban: 'Sanksi: Rollback Data &bull; Permanent Ban',
        rules_s_rollback_tempban: 'Sanksi: Rollback Wilayah &bull; Temp Ban',
        rules_s_confiscate_tempban: 'Sanksi: Sita Mesin &bull; Temp Ban',
        rules_s_death_drop: 'Sanksi: Kematian Otomatis &bull; Drop Item',
        rules_s_blacklist: 'Sanksi: Blacklist Permanen',
        rules_s_freeze_alt: 'Sanksi: Pembekuan Akun Alt',
        rules_s_perm_mute_ban: 'Sanksi: Mute Permanen &bull; Banned',
        rules_s_perm_ban_legal: 'Sanksi: Permanent Ban &bull; Hukum Pidana',

        // Wiki Show & Navigation Additions
        wiki_back_category: 'Kembali ke Kategori',
        wiki_article_list: 'DAFTAR ARTIKEL',
        wiki_share: 'Bagikan',
        wiki_official_doc: 'Dokumen Resmi Apexsions',
        wiki_min_read: 'menit baca',
        wiki_copy_code: 'Salin',
        wiki_open_encyclopedia: 'Buka Ensiklopedia',

        // Posts / News Articles
        posts_breadcrumb: 'Warta & Artikel',
        posts_header_kicker: 'WARTA & DOKUMEN RESMI',
        posts_header_title: 'Warta & Artikel Peradaban',
        posts_header_desc: 'Ikuti seluruh rilis fitur terbaru, catatan pembaruan server, berita perang kerajaan, serta artikel komunitas resmi Apexsions.',
        posts_search_placeholder: 'Cari warta atau artikel...',
        posts_empty_title: 'Belum Ada Warta Diterbitkan',
        posts_empty_desc: 'Seluruh dokumentasi dan panduan mekanik dapat Anda pelajari secara mendalam melalui portal Ensiklopedia Wiki resmi.',
        posts_read_more: 'Baca Artikel',
        posts_back: 'Kembali ke Daftar Artikel',
        posts_comments_title: 'Komentar & Diskusi Warga',
        posts_leave_comment: 'Tulis Komentar',
        posts_comment_placeholder: 'Sampaikan pandangan Anda dengan sopan...',
        posts_send_comment: 'Kirim Komentar',
        posts_guest_comment: 'Silakan masuk ke akun untuk berpartisipasi dalam diskusi.',

        // Caste System (Home Page)
        caste_t5_roman: 'TINGKAT V',
        caste_t5_name: 'PUNCAK LELUHUR',
        caste_ancestor_badge: 'TAHTA TERTINGGI',
        caste_ancestor_desc: 'Pendiri mutlak dan penjaga kedaulatan utama realm Apexsions. Memegang mandat kedaulatan tertinggi atas tatanan dunia dan kelangsungan peradaban.',
        caste_ancestor_p1: 'Mandat tertinggi tatanan hukum server',
        caste_ancestor_p2: 'Kekuasaan penuh dewan kehormatan',
        caste_ancestor_p3: 'Akses tak terbatas seluruh teritori',
        caste_ancestor_p4: 'Imunitas mutlak kedaulatan realm',
        caste_btn_mandate: 'Mandat Leluhur',

        caste_t4_roman: 'TINGKAT IV',
        caste_t4_name: 'DEWAN OTORITAS',
        caste_architect_badge: 'OTORITAS REALM',
        caste_architect_desc: 'Perancang lanskap dunia dan pembangun megastruktur agung kerajaan. Mengatur tata ruang geografis dan keajaiban arsitektur antar-kerajaan.',
        caste_architect_p1: 'Pengawas konstruksi teritori kerajaan',
        caste_architect_p2: 'Izin intervensi tata kota peradaban',
        caste_architect_p3: 'Hak istimewa penjelajahan alam liar',
        caste_architect_p4: 'Dewan pertimbangan arsitektur realm',
        caste_btn_role: 'Peran Otoritas',

        caste_overseer_badge: 'INTEGRITAS REALM',
        caste_overseer_desc: 'Pengawas keadilan, keseimbangan ekonomi, dan penegak hukum peradaban. Menjaga integritas server dari kecurangan dan penyimpangan tatanan.',
        caste_overseer_p1: 'Audit transaksi ekonomi dan pasar',
        caste_overseer_p2: 'Penyelidikan sengketa wilayah kerajaan',
        caste_overseer_p3: 'Penegakan hukum dan sanksi pelanggaran',
        caste_overseer_p4: 'Otoritas investigasi staf dan warga',
        caste_duke_badge: 'TATA KELOLA REALM',
        caste_duke_desc: 'Operator dan pengawas administrasi realm yang menjaga kelancaran operasional harian, koordinasi staf, serta pelayanan warga bersama Dewan Otoritas.',
        caste_duke_p1: 'Pengawasan operasional harian realm',
        caste_duke_p2: 'Administrasi layanan & koordinasi warga',
        caste_duke_p3: 'Harmonisasi agenda antar-kerajaan',
        caste_duke_p4: 'Otoritas operator di Dewan Otoritas',

        caste_t3_roman: 'TINGKAT III',
        caste_t3_name: 'ADMINISTRASI & STAF',
        caste_warden_badge: 'KEPALA STAF',
        caste_warden_desc: 'Panglima penjaga ketertiban sipil dan koordinator operasional staf. Menangani eskalasi laporan warga dan memimpin pengamanan wilayah netral.',
        caste_warden_p1: 'Koordinator operasional moderasi',
        caste_warden_p2: 'Penanganan banding sanksi warga',
        caste_warden_p3: 'Pengawasan perdamaian zona netral',
        caste_warden_p4: 'Manajemen laporan tiket Discord',

        caste_herald_badge: 'MODERATOR REALM',
        caste_herald_desc: 'Penyambung lidah peradaban, pemandu warga baru, dan penengah komunikasi chat. Memastikan interaksi antarwarga berlangsung damai dan beradab.',
        caste_herald_p1: 'Moderasi aktif saluran chat publik',
        caste_herald_p2: 'Bimbingan dan panduan warga baru',
        caste_herald_p3: 'Mediasi perselisihan ringan antarpemain',
        caste_herald_p4: 'Pemberian sanksi peringatan dan mute',

        caste_t2_roman: 'TINGKAT II',
        caste_t2_name: 'ORDO BANGSAWAN (DONATUR)',
        caste_sions_desc: 'Gelar kehormatan tertinggi bagi penyokong kedaulatan utama realm. Menikmati hak istimewa terlengkap, akses wilayah eksklusif, dan wibawa tanpa tanding.',
        caste_sions_p4: 'Prefiks bergengsi & efek kosmetik spesial',
        caste_btn_webstore_small: 'Webstore',

        caste_emperor_badge: 'BANGSAWAN TIER 4',
        caste_emperor_desc: 'Penguasa tanah luas dengan pengaruh militer dan ekonomi yang disegani. Memiliki keleluasaan ekspansi wilayah dan fasilitas logistik superior.',
        caste_emperor_p1: 'Akses 7x Set Home & Virtual Chest',
        caste_emperor_p2: 'Kunci Peti Relic & Diamond mingguan',
        caste_emperor_p3: 'Kit perlengkapan tempur Emperor berkala',
        caste_emperor_p4: 'Akses perintah perbaikan peralatan (/repair)',

        caste_sovereign_badge: 'BANGSAWAN TIER 3',
        caste_sovereign_desc: 'Bangsawan berwibawa penyokong kemakmuran pasar dan benteng pertahanan. Menikmati kenyamanan utilitas portabel dan akselerasi progres.',
        caste_sovereign_p1: 'Akses 5x Set Home & Workbench portabel',
        caste_sovereign_p2: 'Kunci Peti Emas & bonus uang mingguan',
        caste_sovereign_p3: 'Kit armor Sovereign berkualitas tinggi',
        caste_sovereign_p4: 'Diskon biaya transaksi pasar lelang',

        caste_archon_badge: 'BANGSAWAN TIER 2',
        caste_archon_desc: 'Kesatria terpandang dan tuan tanah yang dihormati di seantero negeri. Didukung berbagai kemudahan hidup dan efisiensi penempaan.',
        caste_archon_p1: 'Akses 3x Set Home & Anvil portabel',
        caste_archon_p2: 'Kunci Peti Pusaka mingguan',
        caste_archon_p3: 'Kit senjata Archon tempaan khusus',
        caste_archon_p4: 'Batas penyimpanan item lebih lapang',

        caste_ascendant_badge: 'BANGSAWAN TIER 1',
        caste_ascendant_desc: 'Langkah pertama memasuki lingkaran bangsawan terhormat peradaban. Memberikan percepatan awal yang berharga bagi warga ambisius.',
        caste_ascendant_p1: 'Akses 2x Set Home & Furnace portabel',
        caste_ascendant_p2: 'Bonus saldo Rupiah dan Diamond awal',
        caste_ascendant_p3: 'Kit pemula Ascendant lengkap',
        caste_ascendant_p4: 'Prefiks hijau cerah pembeda identitas',

        caste_t1_roman: 'TINGKAT I',
        caste_t1_name: 'FONDASI PERADABAN',
        caste_wanderer_badge: 'DEFAULT / SEMUA WARGA',
        caste_wanderer_desc: 'Pondasi utama masyarakat Apexsions. Setiap warga memulai perjalanannya dari sini: bebas memilih kerajaan, mengolah tanah, berdagang di pasar bebas, dan meniti tangga kemuliaan.',
        caste_wanderer_p1: 'Hak memilih 1 dari 3 kerajaan berdaulat',
        caste_wanderer_p2: 'Akses 1x Set Home & perlindungan klaim tanah',
        caste_wanderer_p3: 'Partisipasi penuh dalam ekonomi & Kingdom War',
        caste_wanderer_p4: 'Akses starter kit inisiasi (/kit starter)',
        caste_btn_join: 'Cara Bergabung',
        caste_btn_full_guide: 'Buka Panduan Lengkap Kasta',
        caste_btn_webstore: 'Kunjungi Webstore Resmi',

        // Profile Page
        profile_title: 'Profil Pengguna',
        profile_sub: 'Kelola karakter Minecraft, klaim hadiah harian, dan keamanan akun web Anda.',
        profile_btn_refresh: 'Segarkan',
        profile_btn_leaderboard: 'Papan Peringkat',
        profile_btn_public: 'Lihat Profil Publik',
        profile_tab_character: 'Karakter & Hadiah',
        profile_tab_security: 'Akun & Keamanan',
        profile_skin_drag_hint: 'Seret untuk memutar',
        profile_core_level_label: 'Level Peradaban',
        profile_core_xp_label: 'Exp Karakter',
        profile_bp_sync_tip: 'Ketik /sync atau /bp in-game untuk update seketika ke web.',
        profile_quick_actions_title: 'Pintasan Karakter',
        profile_quick_reset_sub: 'Kirim pembaruan sandi AuthMe langsung ke server.',
        profile_quick_copy_ip: 'Salin Alamat Server',
        profile_quick_manage_link: 'Kelola Tautan Minecraft',
        profile_quick_manage_link_sub: 'Tautkan edisi Java atau Bedrock tambahan.',
        profile_unlink_p1: 'Skin 3D interaktif & sinkronisasi kasta otomatis',
        profile_unlink_p2: 'Bonus harian +Rp 5.000 & +25 EXP tiap 24 jam',
        profile_unlink_p3: 'Reset password AuthMe mandiri dari web',
        profile_security_authme_desc: 'Lupa kata sandi login di lobi server? Kirim perintah ganti sandi aman langsung ke karakter Minecraft Anda.',
        profile_danger_title: 'Zona Berbahaya',
        profile_danger_desc: 'Melepas tautan memutus sinkronisasi profil web dan hadiah harian. Data in-game Anda tetap aman.',
        profile_modal_pass_hint: 'Minimal 6 karakter, tanpa spasi.',
        profile_unlink_modal_title: 'Putuskan Tautan Minecraft?',
        profile_unlink_modal_desc: 'Anda akan melepas karakter Minecraft dari akun web ini. Anda bisa menautkannya kembali kapan saja lewat halaman <code>/link</code>.',
        profile_unlink_modal_confirm: 'Ya, Putuskan Tautan',
        profile_pub_share: 'Salin Tautan Profil',
        profile_pub_manage: 'Kelola Profil',
        profile_death_copy_coords: 'Salin Koordinat',
        profile_kingdom_label: 'Kerajaan Faksi:',
        profile_kingdom_none: 'Belum Memilih',
        profile_balance_rp: 'Saldo Rupiah:',
        profile_balance_dia: 'Diamond:',
        profile_balance_coins: 'Apex Coins:',
        profile_bp_title: 'Musim Peradaban (BattlePass)',
        profile_bp_tier: 'Tier',
        profile_bp_premium: 'PREMIUM PASS',
        profile_bp_free: 'FREE PASS',
        profile_bp_exsio: 'EXSIO PASS',
        profile_bp_sio: 'SIO PASS',
        profile_bp_citizen: 'CITIZEN PASS',
        profile_bp_xp: 'Progress Musim:',
        profile_reward_daily: 'Hadiah Harian',
        profile_reward_ready: 'Siap Diklaim',
        profile_reward_ready_sub: 'Dapatkan <strong>+Rp 5.000</strong> & <strong>+25 EXP</strong> in-game setiap 24 jam!',
        profile_reward_btn_claim: 'Klaim Hadiah Harian',
        profile_reward_claimed: 'Sudah Diklaim',
        profile_reward_next_available: 'Klaim berikutnya tersedia dalam:',
        profile_reward_tomorrow_prefix: 'Tersedia besok pukul',
        profile_reward_btn_cooldown: 'Sedang Cooldown',
        profile_btn_reset_pass: 'Reset Password In-Game',
        profile_btn_unlink: 'Putuskan Tautan (Unlink)',
        profile_unlink_title: 'Hubungkan Karakter Minecraft Anda',
        profile_unlink_desc: 'Kaitkan akun website Anda dengan server Minecraft Apexsions untuk menampilkan skin 3D, sinkronisasi rank & level otomatis, mengklaim hadiah harian, dan mengelola profil in-game secara langsung.',
        profile_unlink_btn: 'Tautkan Akun Minecraft Sekarang',
        profile_lbl_registered: 'Terdaftar:',
        profile_lbl_points: 'Web Points:',
        profile_btn_manage_2fa: 'Kelola 2FA',
        profile_btn_enable_2fa: 'Aktifkan 2FA',
        profile_title_change_email: 'Ganti Alamat Email',
        profile_lbl_new_email: 'Email Baru',
        profile_lbl_curr_pass: 'Password Saat Ini',
        profile_btn_update_email: 'Perbarui Email',
        profile_title_change_pass: 'Ganti Password Web',
        profile_lbl_new_pass: 'Password Baru',
        profile_lbl_confirm_pass: 'Konfirmasi Password Baru',
        profile_btn_update_pass: 'Perbarui Password Web',
        profile_modal_reset_title: 'Reset Password In-Game (AuthMe)',
        profile_modal_reset_alert: 'Perintah reset akan dikirimkan ke server Minecraft untuk akun',
        profile_modal_lbl_new_pass: 'Password In-Game Baru (Minimal 6 karakter)',
        profile_modal_ph_new_pass: 'Ketik password baru...',
        profile_modal_lbl_confirm_pass: 'Konfirmasi Password Baru',
        profile_modal_ph_confirm_pass: 'Ulangi password baru...',
        profile_modal_btn_cancel: 'Batal',
        profile_modal_btn_submit: 'Konfirmasi & Ganti Password',

        // Account Link Page
        link_header_title: 'Tautkan Akun Minecraft',
        link_header_sub: 'Hubungkan akun Java Edition atau Bedrock Edition untuk sinkronisasi rank, hadiah harian, dan profil 3D.',
        link_back_profile: 'Kembali ke Profil',
        link_step1_title: 'Pilih Edisi & Username',
        link_step1_sub: 'Java Edition atau Bedrock',
        link_step2_title: 'Ambil Kode PIN 6 Digit',
        link_step2_sub: 'Berlaku selama 5 menit',
        link_step3_title: 'Jalankan /link di Server',
        link_step3_sub: 'Verifikasi otomatis seketika',
        link_pin_success_title: 'Kode PIN Verifikasi Siap Dipakai',
        link_pin_success_sub: 'Masuk ke server Minecraft Apexsions dan jalankan perintah berikut dalam waktu <strong>5 menit</strong>:',
        link_pin_copy: 'Salin Perintah',
        link_pin_target_user: 'Username target:',
        link_pin_valid_until: 'Berlaku hingga:',
        link_connected_title: 'Akun Terhubung Saat Ini',
        link_empty_text: 'Belum ada akun Minecraft yang ditautkan ke akun web ini.',
        link_badge_verified: 'Terverifikasi',
        link_badge_pending: 'Menunggu /link',
        link_btn_unlink: 'Lepas',
        link_form_title: 'Tautkan Akun Baru',
        link_form_sub: 'Pilih platform yang Anda gunakan saat bermain di Apexsions, lalu masukkan username in-game persis seperti di dalam server.',
        link_lbl_username: 'Minecraft Username',
        link_ph_username: 'Contoh: Steve atau .Steve',
        link_floodgate_hint: '3 sampai 32 karakter (huruf, angka, garis bawah). Pemain Bedrock boleh memakai prefix titik (.) atau bintang (*).',
        link_lbl_edition: 'Edisi Minecraft',
        link_opt_java: 'PC / Mac / Linux',
        link_opt_bedrock: 'HP / Console / Windows',
        link_btn_get_pin: 'Dapatkan Kode PIN Verifikasi',
        link_tips_title: 'Catatan Penautan',
        link_tip_1: 'Satu akun web dapat menautkan maksimal 1 akun Java Edition dan 1 akun Bedrock Edition.',
        link_tip_2: 'PIN berlaku 5 menit. Jika habis, cukup klik tombol buat PIN lagi.',
        link_tip_server: 'Alamat server Java & Bedrock:',
        link_unlink_modal_title: 'Lepas Tautan Minecraft?',
        link_unlink_modal_prefix: 'Yakin ingin melepas akun',
        link_unlink_modal_suffix: 'dari akun portal web ini? Anda bisa menautkannya kembali kapan saja.',

        // Webstore & Shop
        shop_pkg_subtitle: 'Webstore Resmi Apexsions • Transaksi Langsung & Aman',
        shop_pkg_wa_title: 'Pesan Langsung via WhatsApp Founder:',
        shop_pkg_wa_note: 'Pilih salah satu Founder untuk memulai chat WhatsApp dengan data pesanan Anda yang telah terisi secara otomatis:',
        shop_founder_role: 'Founder',
        shop_btn_close: 'Tutup',
        shop_btn_order_now: 'Pesan Cepat Sekarang',
        shop_badge_3days: '3 Hari',
        shop_badge_perm: 'Permanen',
        shop_sions_p1: 'Prefiks [✦ SIONS] & Chat Gradien',
        shop_sions_p2: 'Akses 10x Set Home & Fly di Klaim',
        shop_sions_p3: 'Kunci Peti Mythic & Golden Mingguan',
        shop_sions_p4: 'Prioritas Masuk Saat Penuh & Kit Apex',
        shop_emperor_p1: 'Prefiks [⚔ EMPEROR] & Chat Merah',
        shop_emperor_p2: 'Akses 7x Set Home & Virtual Chest',
        shop_emperor_p3: 'Kunci Peti Relic & Diamond Mingguan',
        shop_emperor_p4: 'Kit Perlengkapan Emperor & Emote',
        shop_sovereign_p1: 'Prefiks [⚜ SOVEREIGN] & Chat Emas',
        shop_sovereign_p2: 'Akses 5x Set Home & Workbench Portabel',
        shop_sovereign_p3: 'Kunci Peti Emas & Uang Tunai Mingguan',
        shop_sovereign_p4: 'Kit Armor Sovereign & Efek Partikel',
        shop_archon_p1: 'Prefiks [💎 ARCHON] & Chat Biru Laut',
        shop_archon_p2: 'Akses 3x Set Home & Anvil Portabel',
        shop_archon_p3: 'Kunci Peti Pusaka Mingguan',
        shop_archon_p4: 'Kit Senjata Archon & Diskon Toko',
        shop_ascendant_p1: 'Prefiks [☘ ASCENDANT] & Chat Hijau',
        shop_ascendant_p2: 'Akses 2x Set Home & Furnace Portabel',
        shop_ascendant_p3: 'Bonus Saldo Uang Awal',
        shop_ascendant_p4: 'Kit Pemula Ascendant',
        shop_vippass_p1: 'Buka Jalur Hadiah VIP Musiman',
        shop_vippass_p2: 'Kosmetik Jubah & Partikel Sayap Eksklusif',
        shop_vippass_p3: 'Akselerasi EXP Quest Battlepass +25%',
        shop_vippass_p4: 'Kunci Peti Legendaris Tiap 10 Level',
        shop_prempass_p1: 'Akses Penuh Jalur Hadiah Premium',
        shop_prempass_p2: 'Kosmetik Title & Banner Spesial',
        shop_prempass_p3: 'Akselerasi EXP Quest Battlepass +50%',
        shop_prempass_p4: 'Kunci Peti Mythic & Skin Eksklusif',
        shop_fallback_p1: 'Paket Resmi Webstore Apexsions',
        shop_fallback_p2: 'Aktivasi Otomatis & Terverifikasi',
        shop_fallback_p3: 'Dukungan Teknis Penuh dari Founder',
        shop_hist_kicker: '<i class="bi bi-receipt"></i> RIWAYAT TRANSAKSI RESMI',
        shop_hist_sub: 'Arsip catatan transaksi, perolehan kasta donatur, dan langganan resmi peradaban akun Anda.',
        shop_hist_empty: 'Belum ada riwayat transaksi tercatat untuk akun Anda.',
        shop_btn_back: 'Kembali ke Toko',
        shop_top_title: 'Pelindung Kerajaan',
        shop_top_title_header: 'Donatur Teratas',
        shop_recent_title: 'Pembayaran Terkini',
        shop_goal_title: 'Target Donasi Server',
        shop_credit: 'Isi Saldo',
        shop_cart_title: 'Keranjang',
        shop_profile_payments: 'Riwayat Transaksi',
        shop_th_price: 'Harga',
        shop_th_type: 'Tipe',
        shop_th_status: 'Status',
        shop_th_payment_id: 'ID Transaksi',
        shop_th_date: 'Tanggal',
        shop_purchases_title: 'Riwayat Pembelian',
        shop_subscriptions_title: 'Riwayat Langganan',
        cart_total_pay: 'TOTAL PEMBAYARAN:',
        cart_th_name: 'Nama',
        cart_th_price: 'Harga',
        cart_th_total: 'Total',
        cart_th_quantity: 'Jumlah',
        cart_th_action: 'Aksi',
        cart_btn_update: 'Perbarui',
        cart_btn_clear: 'Kosongkan Keranjang',
        cart_btn_back: 'Kembali',
        cart_btn_checkout: 'Lanjutkan ke Pembayaran',

        // Auth
        auth_login_title: 'Masuk',
        auth_login_email_label: 'Alamat Email',
        auth_login_email_ph: 'nama@email.com atau username',
        auth_login_pass_label: 'Kata Sandi',
        auth_login_pass_ph: 'Masukkan kata sandi akun',
        auth_remember: 'Ingat saya',
        auth_forgot_pass: 'Lupa kata sandi?',
        auth_login_btn: 'Masuk',
        auth_login_no_account: 'Belum memiliki akun?',
        auth_login_register_link: 'Daftar sekarang',
        auth_reg_title: 'Daftar',
        auth_reg_name_label: 'Nama / IGN',
        auth_reg_ign_ph: 'Nickname in-game Minecraft Anda',
        auth_reg_email_label: 'Alamat Email',
        auth_reg_email_ph: 'Alamat email aktif',
        auth_reg_pass_label: 'Kata Sandi',
        auth_reg_pass_ph: 'Minimal 8 karakter',
        auth_reg_confirm_label: 'Konfirmasi Kata Sandi',
        auth_reg_confirm_ph: 'Ulangi kata sandi',
        auth_reg_btn: 'Daftar',
        auth_reg_has_account: 'Sudah memiliki akun?',
        auth_reg_login_link: 'Masuk sekarang',
        auth_logout: 'Keluar',

        // Vote Rewards
        vote_r_crate_key: '1x Kunci Peti Pusaka (Vote Key)',
        vote_r_bp_250: '+250 Battlepass XP',
        vote_r_bp_200: '+200 Battlepass XP',
        vote_r_bp_300: '+300 Battlepass XP',
        vote_r_balance_10k: 'Rp 10.000 Saldo Peradaban',
        vote_r_diamond_3: '3x Diamond Murni Kerajaan',
        vote_r_bottle_mystic: '1x Botol Penempaan Mistis',

        // Posts
        posts_likes: 'Menyukai',

        // Leaderboard
        leaderboard_kicker: 'DEWAN KEHORMATAN APEXSIONS',
        leaderboard_title: 'Papan Peringkat Peradaban',
        leaderboard_desc: 'Catatan kejayaan pengembara terhebat, kekayaan konglomerat kerajaan, dan dominasi faksi Tiga Kerajaan di seluruh realm Apexsions.',
        leaderboard_population: 'Populasi:',
        leaderboard_citizens: 'Warga',
        leaderboard_power_level: 'Kekuatan Level:',
        leaderboard_lv: 'Lv',
        leaderboard_top_level_title: 'Top 10 Level & Pengalaman (EXP)',
        leaderboard_badge_progression: 'Progresi',
        leaderboard_top_balance_title: 'Top 10 Konglomerat Realm (Saldo)',
        leaderboard_badge_economy: 'Ekonomi',
        leaderboard_th_player: 'Pemain',
        leaderboard_th_rank: 'Rank',
        leaderboard_th_level_xp: 'Level & XP',
        leaderboard_th_kingdom: 'Kerajaan',
        leaderboard_th_wealth: 'Kekayaan',
        leaderboard_empty_players: 'Belum ada data pemain terverifikasi.',
        leaderboard_empty_economy: 'Belum ada data kekayaan pemain.',
        // Public Profile & Kingdoms
        profile_pub_back: 'Kembali ke Papan Peringkat',
        profile_pub_kingdom_prefix: 'Kerajaan',
        profile_pub_level_badge: 'Level',
        profile_pub_tier_title: 'Gelar Tingkat:',
        profile_pub_default_title: 'Pengelana Awal',
        profile_pub_last_seen: 'Terakhir Aktif:',
        profile_pub_uuid: 'Minecraft UUID:',
        profile_pub_status: 'Status Akun:',
        profile_pub_verified: 'Terverifikasi Resmi',
        profile_pub_unlinked: 'Karakter In-Game',
        profile_pub_claim_hint: 'Ketik /link di Minecraft untuk klaim web',
        kingdom_zenithar_name: 'Zenithar',
        kingdom_solterra_name: 'Solterra',
        kingdom_sylvamoor_name: 'Sylvamoor',
        kingdom_aetherion_name: 'Aetherion (The Conclave)',
        kingdom_none_name: 'Tanpa Kerajaan',
        profile_death_title: 'Titik Kematian Terakhir (Privat)',
        profile_death_sub: 'Hanya dapat dilihat oleh pemilik akun & staf',
        profile_death_private_badge: 'Khusus Pemilik Akun',
        profile_death_dim: 'Dimensi',
        profile_death_coords: 'Koordinat Terakhir',
        profile_death_cause: 'Penyebab Kematian',
        profile_death_time: 'Waktu Kejadian',
        profile_death_bluemap_btn: 'Buka di Peta 3D BlueMap',

        // Profile & BattlePass
        profile_title: 'Profil Pengguna',
        profile_sub: 'Kelola informasi akun website dan karakter in-game Apexsions Anda.',
        profile_btn_refresh: 'Segarkan',
        profile_btn_leaderboard: 'Papan Peringkat',
        profile_btn_public: 'Lihat Profil Publik',
        profile_kingdom_label: 'Kerajaan Faksi:',
        profile_kingdom_none: 'Belum Memilih',
        profile_core_level_label: 'Level Peradaban',
        profile_core_xp_label: 'Exp Karakter',
        profile_balance_rp: 'Saldo Rupiah:',
        profile_balance_dia: 'Diamond:',
        profile_balance_coins: 'Apex Coins:',
        profile_bp_title: 'BattlePass: Musim Peradaban',
        profile_bp_tier: 'Tier',
        profile_bp_premium: 'PREMIUM PASS',
        profile_bp_free: 'FREE PASS',
        profile_bp_xp: 'Progress Tier Pass',
        profile_bp_sync_tip: 'Ketik /sync atau /bp in-game untuk update seketika ke web.',
        profile_reward_daily: 'Hadiah Harian',
        profile_reward_ready: 'Siap Diklaim',
        profile_reward_ready_sub: 'Dapatkan <strong>+Rp 5.000</strong> & <strong>+25 EXP</strong> in-game setiap 24 jam!',
        profile_reward_btn_claim: 'Klaim Hadiah Harian',
        profile_reward_claimed: 'Sudah Diklaim',
        profile_reward_next_available: 'Klaim berikutnya tersedia dalam:',

        // Shop Webstore Keys
        shop_kicker: 'TRANSAKSI RESMI PERADABAN',
        shop_index_title: 'Toko Apexsions',
        shop_index_sub: 'Rank donatur, Battle Pass, koin, dan booster.',
        shop_order_whatsapp: 'Pesan via WhatsApp',
        shop_nav_home: 'Beranda Toko',
        shop_wa_title: 'Pemesanan Langsung & Terverifikasi via WhatsApp Founder',
        shop_wa_badge: 'AKTIVASI CEPAT',
        shop_wa_desc: 'Pilih paket yang diinginkan lalu hubungi salah satu dari 2 Founder resmi kami: <strong class="text-white">Rifqi</strong> atau <strong class="text-white">Friell</strong>. Pesanan diproses aman, transparan, dan langsung aktif ke in-game.',
        shop_hub_badge: 'LOGISTIK REALM • APEXSIONS',
        shop_hub_title: 'Pusat Perbekalan & Kehormatan Peradaban',
        shop_hub_desc: 'Pilih kategori di bawah atau jelajahi paket unggulan. Setiap kontribusi langsung dialokasikan untuk pemeliharaan server berkecepatan tinggi dan otomatis aktif ke akun Minecraft kamu.',
        shop_btn_explore: 'Mulai Jelajahi Katalog',
        shop_btn_guide: 'Bimbingan Transaksi',
        shop_featured_title: 'Paket unggulan',
        shop_featured_sub: 'Pilihan terfavorit para kaisar dan penguasa peradaban Apexsions.',
        shop_badge_3days: '3 HARI AKTIF',
        shop_badge_perm: 'PERMANEN',
        shop_sions_p1: 'Prefix Mahkota ✦ SIONS ✦',
        shop_sions_p2: 'Seluruh Kit + Kit Sions Eksklusif',
        shop_sions_p3: 'Pesan Broadcast Masuk Server Megah',
        shop_sions_p4: '+15 Batas Klaim Wilayah Kerajaan',
        shop_prempass_p1: 'Buka Jalur Emas 100 Level Hadiah',
        shop_prempass_p2: 'Akses Quests Harian & Mingguan',
        shop_prempass_p3: '+25% Pengganda Perolehan EXP Pass',
        shop_prempass_p4: 'Diskon Toko Berputar /abp shop',
        shop_fallback_p1: 'Aktivasi Otomatis via Akun Minecraft',
        shop_fallback_p2: 'Dukungan Transaksi Aman & Terverifikasi',
        shop_choose_founder: 'Pilih Founder:',
        shop_direct_order: 'Pesan Langsung',
        shop_btn_wa: 'Pesan Cepat via WhatsApp',
        shop_btn_details: 'Rincian & Benefit Lengkap',
        shop_guarantee_title: 'Jaminan & Transparansi Layanan Webstore',
        shop_g1_title: 'Aktivasi Instan',
        shop_g1_desc: 'Sinkronisasi real-time via WebBridge in-game tanpa jeda.',
        shop_g2_title: 'Pembayaran Fleksibel',
        shop_g2_desc: 'Mendukung QRIS, GoPay, OVO, DANA, ShopeePay, & Bank Transfer.',
        shop_g3_title: 'Terikat UUID Pemain',
        shop_g3_desc: 'Perk dan donasi tersimpan aman pada identitas unik akun Minecraft Anda.',
        shop_g4_title: 'Bimbingan Founder Langsung',
        shop_g4_desc: 'Konsultasi dan bantuan transaksi langsung ditangani oleh Rifqi & Friell.',
        shop_steps_title: '4 Langkah Mudah Berbelanja di Webstore Apexsions',
        shop_step1_title: '1. Pilih Paket',
        shop_step1_desc: 'Pilih kasta rank, battlepass, atau booster yang Anda perlukan dari katalog.',
        shop_step2_title: '2. Konfirmasi Akun',
        shop_step2_desc: 'Pastikan Username Minecraft (IGN) telah sesuai dan terdaftar di server.',
        shop_step3_title: '3. Chat Founder via WA',
        shop_step3_desc: 'Dapatkan nomor rekening/QRIS resmi dari Founder Rifqi atau Friell.',
        shop_step4_title: '4. Nikmati Keuntungan',
        shop_step4_desc: 'Login ke Minecraft, perk langsung aktif dan siap digunakan!',
    },
    en: {
        // Navigation
        nav_home: 'Home',
        wiki_index_search: 'Search the wiki',
        wiki_index_article_count: 'articles',
        wiki_index_empty: 'No categories yet.',
        home_skip: 'Skip to main content',
        home_intro: 'Minecraft Java & Bedrock 26.3 survival across three sovereign kingdoms with 12 social castes, Rupiah & Diamond economy, and 120-day seasons.',
        home_copy_ip: 'Copy IP',
        home_copy_java: 'Copy Java',
        home_copy_bedrock: 'Copy Bedrock',
        home_copy_done: 'Address copied to clipboard.',
        home_copy_btn_done: 'Copied',
        home_copy_error: 'Could not copy. Select and copy the address manually.',
        home_status_pending: 'Checking status',
        home_status_online: 'Server online',
        home_status_offline: 'Server offline',
        home_status_unknown: 'Status unavailable',
        home_status_players: 'players online',
        home_dock_discord_title: 'Discord Community',
        home_dock_discord_sub: 'Find allies, track siege schedules, and reach staff.',
        home_dock_map_title: 'Live 3D World Map',
        home_dock_map_sub: 'Inspect kingdom borders and towns on BlueMap.',
        home_dock_guide_title: 'First 15 Minutes Guide',
        home_dock_guide_sub: 'Step-by-step /kit starter, /rtp, kingdom pledge, and /sell.',
        home_world_title: 'Three Sovereign Kingdoms',
        home_world_desc: 'Each realm has its own capital, shop tax rate, passive buffs, and balanced weaknesses tied into an interdependent economy.',
        home_world_wiki: 'Read kingdom guide',
        home_region_zenithar: 'Monarchy & Banking (East)',
        home_region_solterra: 'Industry & Combat (South)',
        home_region_sylvamoor: 'Agrarian & Canopy (West)',
        home_k_capital: 'Capital',
        home_k_tax: 'Shop Tax',
        home_k_passive: 'Unique Passive',
        home_k_trade: 'Primary Exports',
        home_k_buffs: 'Active Buffs',
        home_k_debuffs: 'Balanced Weaknesses',
        home_sys_title: 'World Systems & 12 Social Castes',
        home_sys_desc: 'Progress from Wanderer to the top of the realm, powered by 9 custom Paper 26.3 plugins.',
        home_sys_eco_title: 'Atomic Rupiah & Diamond Economy',
        home_sys_eco_desc: 'Supply-demand market pricing, 24h auction house (/ah), and escrow-protected barter (/trade).',
        home_sys_ce_title: '182 Custom Enchants & Fishing',
        home_sys_ce_desc: '7 enchant tiers (/ce), armor set bonuses, skill-first PvP normalizer, and Gaussian-weight fishing.',
        home_sys_season_title: '120-Day Seasons & Nexus Wars',
        home_sys_season_desc: 'Chunk claims (/k claim), scheduled siege windows, and 3 seasonal chronicles per year.',
        home_caste_tab_patrons: 'Donators (5)',
        home_caste_tab_conclave: 'Staff (6)',
        home_caste_tab_foundation: 'Citizen (1)',
        caste_term_perm: 'Permanent',
        caste_term_perm_badge: 'Full Perks',
        caste_term_120d: '120 Days',
        caste_term_30d: '30 Days',
        caste_view_cards: 'Card View',
        caste_view_table: 'Compare Table',
        caste_sub_permanent: 'Lifetime access · Full bonuses unlocked',
        caste_sub_120d: '120-Day Trial · 1 full season',
        caste_sub_30d: '30-Day Trial · Starter trial',
        caste_pill_permanent: 'Permanent',
        caste_pill_120d: '120 Days',
        caste_pill_30d: '30 Days',
        caste_perm_active: 'Included in Permanent',
        caste_perm_locked: 'Permanent package only',
        caste_stat_homes: 'Homes',
        caste_stat_auctions: 'Auctions',
        caste_stat_enchants: 'Enchants',
        caste_stat_bank: 'Bank Rate',
        caste_stat_exp: 'EXP Boost',
        caste_sions_badge: 'Apex Donator Rank',
        caste_sions_lead: 'The pinnacle donator caste with all 5 kits, free seasonal BattlePass passes, and top fishing perks.',
        caste_sions_p1: 'Sell +17% · EXP +20% · 50s RTP',
        caste_sions_p2: 'Full Hybrid Auto-Fish · 50% Bait Save · +25% AFK Speed',
        caste_sions_p3: '/craft · /anvil · /smithing · /repair · /feed · /hat · /ec',
        caste_sions_perm1: 'Free Sio + Exsio Pass this season & 15% off future seasons',
        caste_sions_perm2: 'Rp 300,000 bonus balance + all 5 Kits (/kits)',
        caste_sions_perm3: 'Full Nickname GUI (/nick) with colors & gradients',
        caste_cta_sions: 'Get Sions in Store',
        caste_cta_emperor: 'Choose Emperor',
        caste_cta_sovereign: 'Choose Sovereign',
        caste_cta_archon: 'Choose Archon',
        caste_cta_ascendant: 'Choose Ascendant',
        caste_emp_p1: 'Sell +12% · EXP +14% · 1m 10s RTP',
        caste_emp_p2: 'Full Auto-Fish · 40% Bait Save · +20% AFK Speed',
        caste_emp_p3: '/repair, /feed (5m), /hat, /anvil, /smithing, /craft, /ec',
        caste_emp_perm: 'Free Sio Pass (+10% off), /nick colors, 4 Kits & Rp 180k',
        caste_sov_p1: 'Sell +8% · EXP +10% · 1m 35s RTP',
        caste_sov_p2: 'Full Auto-Fish · 30% Bait Save · +15% AFK Speed',
        caste_sov_p3: 'Portable /craft, /anvil, /smithing & /enderchest',
        caste_sov_perm: '/nick GUI access, 3 Kits (Sovereign to Ascendant) & Rp 120k',
        caste_arc_p1: 'Sell +5% · EXP +8% · 2m RTP',
        caste_arc_p2: 'Trident & Depths Auto-Catch · 20% Bait Save · +10% AFK',
        caste_arc_p3: 'Portable /craft & /enderchest (/ec) anywhere',
        caste_arc_perm: 'Recurring Archon + Ascendant Kits & Rp 80k bonus',
        caste_asc_p1: 'Sell +3% · EXP +5% · 2m 15s RTP',
        caste_asc_p2: 'Unlocks Trident Rod Auto-Catch + 10% Bait Save',
        caste_asc_p3: 'Emerald badge in chat, tab list & floating nameplate',
        caste_asc_perm: 'Recurring Ascendant Kit (/kits) & Rp 50k bonus',
        caste_tbl_caption_permanent: '5 Donator Castes Comparison (Permanent)',
        caste_tbl_caption_120d: '5 Donator Castes Comparison (120-Day Trial)',
        caste_tbl_caption_30d: '5 Donator Castes Comparison (30-Day Trial)',
        caste_tbl_feature: 'Features & Perks',
        caste_tbl_price: 'Package Price',
        caste_tbl_homes: 'Max Homes',
        caste_tbl_ah: 'Auction Slots (/ah)',
        caste_tbl_ce: 'Custom Enchants / Item',
        caste_tbl_bank: 'Bank Interest (/bank)',
        caste_tbl_eco: 'Sell & EXP Bonus',
        caste_tbl_rtp: 'RTP Cooldown',
        caste_tbl_fish: 'Hybrid Auto-Fish',
        caste_tbl_util: 'Portable Utilities',
        caste_tbl_nick: 'Nickname (/nick)*',
        caste_tbl_bp: 'BattlePass Bonus*',
        caste_tbl_kit: 'Bonus Balance & Kits*',
        caste_tbl_note: '* Exclusive to Permanent (lifetime) packages. 30-day & 120-day Trials exclude one-time cash bonuses, permanent Kits, and free BattlePass.',
        caste_val_std: 'Standard',
        caste_val_no: 'None',
        caste_rtp_sions: '50s',
        caste_rtp_emp: '1m 10s',
        caste_rtp_sov: '1m 35s',
        caste_rtp_arc: '2m',
        caste_rtp_asc: '2m 15s',
        caste_fish_sions: 'Full · 50% Bait Save · +25% AFK',
        caste_fish_emp: 'Full · 40% Bait Save · +20% AFK',
        caste_fish_sov: 'Full · 30% Bait Save · +15% AFK',
        caste_fish_arc: 'Trident & Depths · 20% Bait Save · +10% AFK',
        caste_fish_asc: 'Trident Rod · 10% Bait Save',
        caste_nick_sions: 'Colors & Gradients*',
        caste_nick_emp: 'Solid Colors*',
        caste_nick_sov: 'Alias Only*',
        caste_bp_sions: 'Free Sio+Exsio & 15% Off*',
        caste_bp_emp: 'Free Sio & 10% Off*',
        caste_kit_sions: 'Rp 300k · 5 Kits*',
        caste_kit_emp: 'Rp 180k · 4 Kits*',
        caste_kit_sov: 'Rp 120k · 3 Kits*',
        caste_kit_arc: 'Rp 80k · 2 Kits*',
        caste_kit_asc: 'Rp 50k · 1 Kit*',
        caste_staff_conclave_badge: 'Aetherion Conclave',
        caste_staff_mod_badge: 'Moderation Team',
        caste_staff_ancestor_desc: 'Founder and chief architect of world laws, 120-day seasons, and long-term roadmap.',
        caste_staff_architect_desc: 'World architecture, kingdom capitals, dungeon builds, and core plugin engineering.',
        caste_staff_overseer_desc: 'Economy balance audits, exploit investigation, and competitive integrity.',
        caste_staff_duke_desc: 'Realm operator and administrative oversight alongside the Authority Council.',
        caste_staff_warden_desc: 'Rule enforcement, appeal ticket resolution, and moderation leadership.',
        caste_staff_herald_desc: 'Newcomer guidance, daily chat moderation, and Discord community support.',
        caste_citizen_badge: 'Included Free',
        caste_citizen_title: 'Starting Caste for Every Player',
        caste_citizen_desc: 'Every newcomer immediately unlocks the full Apexsions survival core for free, from choosing a kingdom to climbing Level 100.',
        caste_citizen_p1: 'Free choice of 3 Kingdoms (Zenithar, Solterra, Sylvamoor)',
        caste_citizen_p2: 'Territory claims (/k claim), Auction (/ah) & Custom Enchants (/ce)',
        caste_citizen_p3: 'Level 1 to 100 progression, free BattlePass track & 48 Fish',
        caste_citizen_p4: 'Full Java & Bedrock 26.3 support via default ports',
        home_map: 'Open 3D world map',
        home_rank_title: '11-Caste Hierarchy',
        home_rank_wiki: 'Full caste guide',
        home_rank_shop: 'View in Store',
        home_join_title: 'How to Join',
        home_join_intro: 'Open Multiplayer in Minecraft 26.3 (Java or latest Bedrock) and add the server address for your edition.',
        home_join_guide: '15-Minute Guide',
        home_join_link: 'In the lobby, run <code>/link</code> to sync your Minecraft account with the portal.',
        home_news_title: 'Fresh from the server.',
        home_news_sub: 'Latest updates, seasonal events, and core realm guides.',
        home_news_all: 'All announcements',
        home_world_lead_a: 'One World.',
        home_world_lead_b: 'Three Sovereignties.',
        home_rank_lead_a: 'Caste Order.',
        home_rank_lead_b: 'From Wanderer to Apex.',
        home_hero_discord: 'Join Discord',
        home_hero_compat: 'Java & Bedrock 26.3 · Default Port',
        home_pillar1_title: 'Rupiah & Diamond Economy',
        home_pillar1_desc: 'Supply-driven market pricing, 24h auction house (/ah), and dupe-proof escrow barter.',
        home_pillar2_title: '182 Custom Enchants',
        home_pillar2_desc: 'Seven enchantment tiers (/ce), armor set bonuses, and skill-first Smart PvP Normalizer.',
        home_pillar3_title: 'Fishing & Pity Crates',
        home_pillar3_desc: '48 fish species, Fisch Minigame, Hybrid Auto-Fish, 1,620-slot Fishing Vault, and pity crates.',
        home_cta_title: 'Your next adventure starts here.',
        home_cta_sub: 'Pick your kingdom, claim territory, and trade across the realm on Paper 26.3.',
        home_cta_ip_label: 'Copy server address (Java & Bedrock 26.3)',
        home_cta_step1: '1. Copy IP',
        home_cta_step2: '2. Open Minecraft 26.3',
        home_cta_step3: '3. Add Server',
        home_motion_on: 'Animations on',
        home_motion_off: 'Animations off',
        shop_pay_label: 'Official Payment Methods:',
        shop_pay_note: 'Direct confirmation & activation via WhatsApp Founder',
        nav_menu: 'Menu',
        footer_mojang: 'Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.',
        footer_top: 'Back to top',
        nav_civilizations: 'Civilizations',
        nav_gameplay: 'Gameplay',
        nav_leaderboard: 'Leaderboard',
        nav_realm: 'World',
        nav_feed: 'Realm Chronicles',
        nav_bounties: 'Bounty Board',
        nav_map: 'Realm Atlas',
        nav_shop: 'Store',
        nav_more: 'More',
        nav_wiki: 'Wiki',
        nav_wiki_sub: 'Game mechanics, castes & forging',
        nav_rules: 'Rules',
        nav_rules_sub: 'Code of conduct & realm sovereignty',
        nav_vote: 'Vote',
        nav_vote_sub: 'Daily voting & in-game rewards',
        nav_server_map: 'Server Map',
        nav_discord: 'Discord',
        nav_btn_discord: 'Discord',
        shop_perks_show_all: 'View All Benefits',
        shop_perks_hide: 'Hide Benefits',
        fg_title: 'Fishing Codex',
        fg_desc: 'Visual guide for 48 fish species (Water, Lava & Void), 15 rods, 4 minigames, Entropy skills, augments, angler gear, and the 3-block totem.',
        fg_btn_lb: 'Leaderboard',
        fg_step1_tag: 'STEP 1/4',
        fg_step1_t: 'Get a Rod & Visit Pond',
        fg_step1_d: 'Buy your first rod at /fish shop then teleport to the pond via /fishingarea.',
        fg_step2_tag: 'STEP 2/4',
        fg_step2_t: 'Cast & Play Minigame',
        fg_step2_d: 'Wait for a splash in water, lava, or void then beat 1 of 4 pixel-art minigames (or /autofish).',
        fg_step3_tag: 'STEP 3/4',
        fg_step3_t: 'Sell or Harvest Entropy',
        fg_step3_d: 'Trade fish for Rupiah at /fish sell or gut them into Entropy at /fish gut.',
        fg_step4_tag: 'STEP 4/4',
        fg_step4_t: 'Upgrade & Endgame',
        fg_step4_d: 'Level 6 skills (/fish skills), socket augments, build a totem & hunt 1.5x Prime fish.',
        fg_mg_title: '4 Pixel-Art Minigame Modes',
        fg_mg_1: 'Click/hold to keep the fish icon inside the blue bar until progress fills up.',
        fg_mg_2: 'Reel when green, release when red so the line does not snap.',
        fg_mg_3: 'Right-click right as the needle passes through the green/gold zone.',
        fg_mg_4: 'Match the W A S D arrow sequence shown above your hotbar (Lava/Void).',
        fg_fish_title: '48 Fish Catalog',
        fg_env_all: 'All (48)',
        fg_search_ph: 'Search fish name or ID...',
        fg_rods_title: '15 Official Rods (/fish shop)',
        fg_totem_title: 'Fishing Totem Recipe (3 Blocks)',
        fg_totem_desc: 'Stack 3 blocks vertically near a pond, then Shift + Right-Click with a rod for a 15-minute Luck & Weight aura (16-block radius).',
        fg_gear_title: 'Gear & Angler Armor Set (/fish gear)',
        fg_skills_title: '6 Passive Entropy Skills (/fish skills)',
        fg_aug_title: '10 Rod Augment Stones (/fish augment)',
        nav_features: 'Features',
        nav_login: 'Login',
        nav_register: 'Register',
        nav_acc_registered: 'REGISTERED ACCOUNT',
        nav_profile: 'Player Profile',
        nav_link_mc: 'Link Minecraft',
        nav_order_history: 'Purchase History',
        nav_admin_panel: 'Admin Panel',
        nav_logout: 'Logout',

        // Admin Market
        admin_market_title: 'Kingdom Market & Shop Admin',
        admin_market_subtitle: 'Centralized control for commodity banking, 3-kingdom taxes, supply saturation curves, and in-game item catalog.',
        admin_market_sync_btn: 'Sync to Game Server',
        admin_market_reset_btn: 'Reset to Balanced Defaults',
        admin_market_total_items: 'Total Commodities',
        admin_market_avg_ratio: 'Average Sell Ratio',
        admin_market_taxes: 'Kingdom Tax Rates',
        admin_market_bridge_status: 'WebBridge Status',
        tab_kingdoms: 'Three Kingdoms & Taxes',
        tab_dynamics: 'Dynamic Market & Weather',
        tab_catalog: 'Item Catalog & Pricing',
        tab_sync: 'Sync & API',

        // Hero
        hero_brand_mark: 'APEXSIONS • MINECRAFT SERVER INDONESIA',
        hero_axis_foundation: 'FOUNDATION',
        hero_axis_nobles: 'NOBILITY',
        hero_axis_admin: 'ADMINISTRATION',
        hero_axis_authority: 'AUTHORITY',
        hero_axis_apex: 'THE APEX',
        hero_headline: 'The Peak Civilizations',
        hero_subtext: 'Twelve social castes, three distinct kingdoms, and a survival world shaped directly by its players.',
        hero_btn_explore: 'EXPLORE KINGDOMS',
        hero_btn_guide: 'HOW TO JOIN',
        hero_ip_label: 'SERVER IP',
        hero_status_online: 'SERVER ONLINE',
        hero_status_offline: 'SERVER OFFLINE',
        hero_status_ready: 'Gates Open • Ready to Explore',
        hero_status_resting: 'Realm is Resting',
        hero_status_maintenance: 'Under Maintenance',
        hero_status_crossplay_ready: 'Java & Bedrock Ready',
        hero_citizens: 'Citizens',
        hero_copied: 'Copied!',

        // Server Map Section (Tactical Cartography & Sovereign Atlas)
        map_kicker: 'LIVE 3D MAP',
        map_title: 'Explore The Apexsions World in 3D',
        map_lead: 'View the world of Apexsions in real-time via interactive 3D BlueMap. Observe kingdom territories, player settlements, and server activity directly from your browser.',
        map_status_online: 'ATLAS ONLINE',
        map_status_standby: 'ATLAS STANDBY',
        map_feat_persp_title: 'Unconstrained 360° View',
        map_feat_persp_desc: '360° orbital rotation, isometric angles, and detailed block-level terrain inspection.',
        map_feat_track_title: 'Live Player Tracking',
        map_feat_track_desc: 'Track live player coordinates and online movements in real-time across the world.',
        map_feat_bounds_title: 'Three Kingdom Borders',
        map_feat_bounds_desc: 'Clear boundary outlines for Zenithar, Solterra, and Sylvamoor territories.',
        map_btn_open: 'Open BlueMap 3D',
        map_tab_note: 'Open Full Screen BlueMap in New Tab',
        map_viewport_tag: 'BLUEMAP 3D // LIVE',
        map_viewport_title: 'Atlas of the Three Kingdoms',
        map_viewport_prompt: 'EXPLORE FULLSCREEN MAP',
        map_telemetry_center: 'REALM CORE CONFLUENCE',
        map_hud_scope: 'MAP STATUS: ACTIVE',

        // World & Lore
        world_kicker: 'LORE & THREE KINGDOMS',
        world_title: 'Fall of the Sions Empire & Exodus of the Three Kingdoms',
        world_lead: 'Long ago, a single vast civilization, the <strong>Sions Empire</strong>, united the entire continent of Apexsions. Ruin arrived when the final emperor launched <em>Operation Tabula Obscura</em>, tearing open a rift to the <strong>Umbra Dark Dimension</strong> to break free from Aetherion\'s oversight. The <em>Dark Rift</em> sank the capital into the <strong>Sea of Interdicta</strong> and sparked the <em>Great Exodus</em> of <strong>Zenithar</strong> (Northeast), <strong>Solterra</strong> (East), and <strong>Sylvamoor</strong> (West). In <strong>Phase 1</strong>, the <em>Aetherial Conclave</em> seals both the Nether (<em>Cinder Veil</em>) and The End (<em>Fractured Edge</em>) until the three realms grow strong enough to withstand <strong>Void Corrosion</strong> and the awakening Umbra rifts.',

        // Kingdoms
        label_characteristics: 'Territory Characteristics',
        label_buffs: 'Historical Lore Buffs',
        label_debuffs: 'Physical Debuffs',
        zenithar_type: 'EASTERN TERRITORY • ROYAL DYNASTY',
        zenithar_badge: 'EAST',
        zenithar_desc: 'Led by the royal dynasty and elite imperial guards of the Sions Empire who survived the catastrophe, fleeing eastward toward the celestial zenith. Upholding palace etiquette, sacred cavalry, and skyward spire citadels.',
        zenithar_spec1: 'Celestial Horizon & Solarium Spire Citadel',
        zenithar_spec2: 'Pure Gold Extraction & Grand Architectural Marvels',
        zenithar_buffs: '<span class="text-success fw-semibold">+8% Speed</span>, <span class="text-success fw-semibold">+15% Luck</span>, <span class="text-success fw-semibold">[Royal Discipline] +6% All Damage</span>, <span class="text-success fw-semibold">[Royal Aegis] 20% Damage Reduction</span>, <span class="text-success fw-semibold">30% Auction Tax Discount &amp; +25% Bank Yield</span>.',
        zenithar_debuffs: '<span class="apx-debuff-text fw-semibold">+15% Poison &amp; Wither Vulnerability</span>, <span class="apx-debuff-text fw-semibold">+12% Hunger Exhaustion</span>, <span class="apx-debuff-text fw-semibold">-10% Mining Speed</span>, anvil repairing costs slightly more (+1 Level EXP).',
        zenithar_link: 'Learn About Zenithar',

        solterra_type: 'SOUTHERN TERRITORY • MAGICIANS & VETERANS',
        solterra_badge: 'SOUTH',
        solterra_desc: 'Founded by supreme battle arcanists and the mightiest front-line veterans of the former Sions legions who migrated south. Blending explosive fire-element sorcery with brutal physical prowess to master a deadly volcanic frontier.',
        solterra_spec1: 'Volcanic Crags, Magma Calderas & Ignis Bastion',
        solterra_spec2: 'Heavy Weapon Forging & High Ore Sell Ratios',
        solterra_buffs: '<span class="text-success fw-semibold">[Battle Momentum] +15% Total Damage</span>, <span class="text-success fw-semibold">+10% Critical Damage</span>, <span class="text-success fw-semibold">+10% Mining Speed</span>, <span class="text-success fw-semibold">High Ore Sell Ratio (30%)</span>.',
        solterra_debuffs: '<span class="apx-debuff-text fw-semibold">-2 Max HP (9 Hearts)</span>, <span class="apx-debuff-text fw-semibold">+8% Incoming Damage</span>, <span class="apx-debuff-text fw-semibold">+7% Faster Hunger</span>, farmland dries rapidly on arid stone.',
        solterra_link: 'Learn About Solterra',

        sylvamoor_type: 'WESTERN TERRITORY • WORKERS & WILDWOOD RANGERS',
        sylvamoor_badge: 'WEST',
        sylvamoor_desc: 'Constructed by laborers, master builders, agrarian farmers, and populist rangers who retreated into the deep western canopy. Isolating themselves from imperial power struggles to live in balance with the Great World Tree.',
        sylvamoor_spec1: 'Ancient Canopy Wildwoods, Crystal Seas & Eldergrove',
        sylvamoor_spec2: 'Agrarian Granaries, Herbal Alchemy & Sustainable Food',
        sylvamoor_buffs: '<span class="text-success fw-semibold">[Nature\'s Blessing] +2 Max HP (11 Hearts)</span>, <span class="text-success fw-semibold">+12% Luck</span>, <span class="text-success fw-semibold">+7% Extra Mob Drops</span>, <span class="text-success fw-semibold">Forest Defense (+15%)</span>, <span class="text-success fw-semibold">Poison Threshold at 3 Hearts</span>, <span class="text-success fw-semibold">Eternal Soil Hydration</span>.',
        sylvamoor_debuffs: '<span class="apx-debuff-text fw-semibold">Altitude Sickness at Y > 110</span> (Hunger/Weakness), <span class="apx-debuff-text fw-semibold">+15% Burn Damage</span>, <span class="apx-debuff-text fw-semibold">-10% PvP Damage & Mining Speed</span>.',
        sylvamoor_link: 'Learn About Sylvamoor',

        // Ledger
        ledger_title_war: 'Sovereign Treaties & Kingdom Wars',
        ledger_badge_war: 'REALM DECREE',
        ledger_desc_war: 'Every citizen pledges allegiance to one kingdom. Defend borderlands, fortify bastions, and seize supremacy in weekly Kingdom Wars.',
        ledger_link_war: 'Kingdom Sovereignty Decree',
        ledger_title_econ: 'Open Market Economy & Escrow',
        ledger_badge_econ: 'DUAL-CURRENCY',
        ledger_desc_econ: 'Dual currency economy featuring Rupiah (Rp) and Diamonds 💎. Master dynamic supply-demand markets (/shop), secure Escrow auctions, and direct cross-kingdom barter trades.',
        ledger_link_econ: 'Market & Escrow Mechanics',
        ledger_link_econ_shop: 'Visit Civilization Store',
        ledger_title_ench: 'Forging Mastery & 182 Custom Enchants',
        ledger_badge_ench: '7 POWER TIERS',
        ledger_desc_ench: 'Seven tiers of custom enchantments via Alchemists and Tinkerers, combined with balanced legendary armor set bonuses tuned for sovereign combat.',
        ledger_link_ench: 'Forging Encyclopedia',
        realm_tag: 'REALM TERRITORY ARCHIVE',
        realm_title: 'CIVILIZATION LANDSCAPES',
        realm_sub: 'From stalwart capital fortresses to untamed wilderness waiting to be conquered.',

        // Caste Hierarchy
        caste_kicker: 'RANK & CASTE SYSTEM',
        caste_title: '12 Caste Hierarchy of Apexsions',
        caste_lead: 'From new citizens (Wanderer) to ancestral founders, each rank features distinct weight, land claim limits, and server privileges.',
        caste_filter_all: 'ALL CASTES (11)',
        caste_filter_apex: 'ANCESTRAL APEX (1)',
        caste_filter_authority: 'COUNCIL OF AUTHORITY (2)',
        caste_filter_staff: 'ADMINISTRATION & STAFF (2)',
        caste_filter_nobles: 'DONATOR ORDERS (5)',
        caste_filter_pioneers: 'NEW CITIZENS (1)',
        caste_tab_authority: 'Founders & Authority (3)',
        caste_tab_nobles: 'Donator Ranks (5)',
        caste_tab_staff: 'Staff & Moderators (2)',
        caste_tab_foundation: 'New Citizens (1)',
        dock_civ: 'Kingdoms',
        dock_map: '3D Map',
        dock_ranks: 'Castes & Ranks',
        dock_join: 'How to Join',

        // Onboarding
        step_kicker: 'BEGINNER GUIDE',
        step_title: 'How to Join Apexsions',
        step_lead: 'Three simple steps to start playing on Java Edition or Bedrock Edition.',
        step1_phase: 'STEP 1',
        step1_title: 'Minecraft Client 26.3',
        step1_desc: 'Launch official Minecraft or your client of choice on version <strong>26.3</strong>. Full cross-play support for both <strong>Java Edition &amp; Bedrock Edition</strong>.',
        step1_meta: 'Java & Bedrock Crossplay',
        step2_phase: 'STEP 2',
        step2_title: 'Server Address & Port',
        step2_desc: 'Navigate to Multiplayer and connect to <code>apexsions.com</code> (Java default Port <code>25565</code> &amp; Bedrock default Port <code>19132</code> — no custom port needed). Alias <code>play.apexsions.com</code> is also active.',
        step2_copy_java: 'Copy Java • apexsions.com',
        step2_copy_bedrock: 'Copy Bedrock • apexsions.com (19132)',
        step3_phase: 'STEP 3',
        step3_title: 'Link Account (/link)',
        step3_desc: 'Once inside the server lobby, type <code>/link</code> to receive your verification code to link your account to the web portal.',
        step3_btn_link: 'Open Linking Portal',
        step3_registered: 'Your Account is Registered',
        step3_btn_register: 'Register Web Account',
        guide_callout_badge: 'QUICK STARTER GUIDE',
        guide_callout_title: 'First Time Joining the Server?',
        guide_callout_desc: 'Read the 15-minute starter guide: how to claim starter kits, choose a kingdom, protect your land, and earn your first coins.',
        guide_callout_btn: 'Open 15-Minute Guide',

        // Footer
        footer_desc: 'Apexsions is an Indonesian Minecraft Survival & Kingdom server on version 26.3 with 3 unique kingdoms, dynamic economy, and competitive castes.',
        footer_subline: 'MINECRAFT 26.3 • SURVIVAL & KINGDOM',
        footer_col_civ: 'Explore',
        footer_col_guides: 'Guides & Rules',
        footer_col_community: 'Community',
        footer_three_kingdoms: 'Three Kingdoms',
        footer_caste_hierarchy: 'Caste Hierarchy',
        footer_wiki_archive: 'Wiki Archives',
        footer_vote_support: 'Vote Support',
        footer_how_to_join: 'How to Join',
        footer_encyclopedia: 'Player Encyclopedia',
        footer_official_rules: 'Official Rules',
        footer_terms_trans: 'Transaction Terms',
        footer_help_center: 'Help Center',
        footer_copyright: 'Apexsions. All rights reserved.',
        footer_sub_copyright: 'Built with the community, for a sovereign civilization.',
        footer_terms: 'Terms of Service',
        footer_privacy: 'Privacy Policy',
        footer_contact: 'Contact',

        // Rules Page (Concise Scannable Codex)
        rules_breadcrumb: 'Server Rules',
        rules_header_title: 'Apexsions Server Rules',
        rules_header_desc: 'Clear, direct, and enforced equally for every citizen and donor on Java & Bedrock.',
        rules_tldr_ok_title: 'Allowed on Server',
        rules_tldr_ok_1: 'Performance & visual mods: <code>OptiFine</code>, <code>Sodium</code>, <code>Iris</code>, <code>ReplayMod</code>, and <code>Litematica</code> (viewer only, no auto-printer).',
        rules_tldr_ok_2: 'Up to <code>2 personal accounts</code> per player (no kit hoarding or vote manipulation).',
        rules_tldr_ok_3: 'Official PvP and fortress sieges during scheduled <code>Kingdom War</code> windows.',
        rules_tldr_ban_title: 'Instant Permanent Ban',
        rules_tldr_ban_1: '<code>X-Ray</code> (mods/texture packs), <code>Baritone</code>, <code>Killaura</code>, <code>Fly</code>, <code>Auto-Clicker</code>, and unapproved <code>Freecam</code>.',
        rules_tldr_ban_2: 'Item/Rupiah duplication, bug exploitation, and <code>Ban Evasion</code> using alt accounts.',
        rules_tldr_ban_3: 'Hate speech, family harassment, doxxing, DDoS threats, and real-money fraud.',
        rules_search_ph: 'Search rules (e.g. X-Ray, alt, grief)...',
        rules_filter_cat: 'Category',
        rules_cat_all: 'All Rules',
        rules_filter_sev: 'Penalty Tier',
        rules_quick_report_title: 'Spot a Violation?',
        rules_quick_report_desc: 'Report directly in-game so the last 50 chat lines are frozen for staff:',
        rules_nav_sanctions: 'View Sanction Matrix',
        rules_prevention_title: 'Automated server protection',
        rules_p1_title: 'I. Chat & Social',
        rules_r1_1_title: 'Spam, Flood & Excessive Caps',
        rules_r1_1_desc: 'Rapidly repeating messages, flooding empty symbols, or spamming Caps-Lock is forbidden.',
        rules_r1_1_prev: 'SpamChecker enforces max 3 messages per 4s (1.2s cooldown), 80% similarity filtering, and automatic Caps dampening.',
        rules_r1_2_title: 'Profanity, Provocation & NSFW Content',
        rules_r1_2_desc: 'Vulgar insults, explicit sexual content, or toxic baiting across global, kingdom, or /tell channels is prohibited.',
        rules_r1_2_prev: 'ProfanityChecker with leetspeak normalization censors restricted terms before they reach public chat.',
        rules_r1_3_title: 'Bullying & Personal Harassment',
        rules_r1_3_desc: 'Intimidating or personally harassing players is forbidden. Kingdom rivalries stay strictly in-game.',
        rules_r1_3_prev: 'Running /report <player> <reason> snapshots the last 50 chat lines straight into the staff queue.',
        rules_r1_4_title: 'Hate Speech & Family Insults',
        rules_r1_4_desc: 'Zero tolerance for racial, religious, national, or personal family hate speech without exception.',
        rules_r1_4_prev: 'HateSpeechChecker blocks messages instantly, mutes offenders, and pushes priority alerts to staff.',
        rules_p2_title: 'II. Gameplay & Fair Play',
        rules_r2_1_title: 'Cheats, Hacked Clients & Illegal Mods',
        rules_r2_1_desc: 'X-Ray (mods or texture packs), Baritone, Litematica Auto-Printer, Auto-Clicker, Killaura, Fly, Speed, and unapproved freecam are banned.',
        rules_r2_1_prev: 'Paper Anti-Xray mode 2 hides ores server-side, enforces 5.8m reach bounds, and tracks ore-mining anomalies.',
        rules_r2_2_title: 'Bug Exploits & Duplication',
        rules_r2_2_desc: 'Exploiting Minecraft or plugin bugs to duplicate items or currency is forbidden. Report bugs to staff.',
        rules_r2_2_prev: 'ApexsionsEconomy runs ACID atomic locks on every transfer so items and balances cannot be duplicated.',
        rules_r2_3_title: 'Griefing & Theft Outside Official Wars',
        rules_r2_3_desc: 'Destroying or looting claimed homes or kingdom land without permission is forbidden outside Kingdom War schedules.',
        rules_r2_3_prev: 'Land claims (/claim, /trust, /claim info) block outsider breaking, placing, fluids, and container access automatically.',
        rules_r2_4_title: 'Redstone Loops & Lag Machines',
        rules_r2_4_desc: 'Building unthrottled redstone clocks or massive contraptions meant to drop server TPS is forbidden.',
        rules_r2_4_prev: 'Redstone Watchdog automatically freezes excessive tick loops to maintain a steady 20 TPS.',
        rules_r2_5_title: 'Combat Logging',
        rules_r2_5_desc: 'Disconnecting or Alt+F4 quitting during active PvP combat to avoid death is forbidden.',
        rules_r2_5_prev: 'CombatTag locks PvP for 15 seconds; logging out kills your character instantly and drops inventory.',
        rules_p3_title: 'III. Accounts & Staff',
        rules_r3_1_title: 'Lying to Staff & Ban Evasion',
        rules_r3_1_desc: 'Forging evidence or using alternate accounts to play during an active ban results in permanent blacklisting.',
        rules_r3_1_prev: 'UUID and IP telemetry automatically detect alt accounts linked to active bans and block login.',
        rules_r3_2_title: 'Multi-Account Limit (Max 2 Alts)',
        rules_r3_2_desc: 'Each player may own at most 2 personal accounts. No using alts to hoard kits, rig votes, or manipulate auctions.',
        rules_r3_2_prev: 'Web /link binds one verified Minecraft account per portal profile to keep rewards fair.',
        rules_r3_3_title: 'Staff Impersonation',
        rules_r3_3_desc: 'Mimicking staff names, prefixes, or roles (Ancestor, Architect, Overseer, Duke, Warden, Herald) to deceive players is forbidden.',
        rules_r3_3_prev: 'ranks.yml blocks /nick values containing protected staff rank titles.',
        rules_p4_title: 'IV. Security & Law',
        rules_r4_1_title: 'Unauthorized External Advertising',
        rules_r4_1_desc: 'Sharing external Minecraft IPs, Discord invites, or commercial ads without permission is prohibited.',
        rules_r4_1_prev: 'AdvertisementChecker scans IPv4s, domains, and external Discord invites in real time and drops them.',
        rules_r4_2_title: 'Doxxing & Cyber Threats',
        rules_r4_2_desc: 'Leaking private personal details without consent or issuing DDoS/network attack threats is strictly forbidden.',
        rules_r4_2_prev: 'Apexsions infrastructure runs DDoS mitigation, TLS encryption, and strict credential isolation.',
        rules_r4_3_title: 'Real-Money Fraud & Black Market',
        rules_r4_3_desc: 'Real-money scams, trading stolen accounts, or off-platform black-market trades outside our official Store are banned.',
        rules_r4_3_prev: 'Official store purchases are logged with immutable audit trails and verified fulfillment.',
        rules_sanction_title: 'Sanction Escalation Matrix',
        rules_t1_badge: 'Tier I',
        rules_t1_type: 'Minor spam, excessive Caps-Lock, chat format violations.',
        rules_t1_action: 'Warning · Automated 15–60 second mute.',
        rules_t2_badge: 'Tier II',
        rules_t2_type: 'Repeated toxicity, vulgar baiting, minor redstone lag.',
        rules_t2_action: '1–24 hour mute · Kick · Lag contraption cleared.',
        rules_t3_badge: 'Tier III',
        rules_t3_type: 'Territory griefing, severe harassment, repeated combat logging, advertising.',
        rules_t3_action: '3–14 day Temp Ban · Full claim rollback.',
        rules_t4_badge: 'Tier IV',
        rules_t4_type: 'Hacked clients, duping, doxxing, hate speech, fraud, ban evasion.',
        rules_t4_action: 'Permanent Ban · IP/UUID Blacklist · Asset forfeiture.',
        rules_appeal_title: 'Believe a Sanction Was Unfair?',
        rules_appeal_desc: 'Submit an official appeal with chronological evidence via our Discord staff ticket desk.',
        rules_appeal_btn: 'Open Appeal Ticket',

        // Vote Page
        vote_breadcrumb: 'Ballot Box (Vote)',
        vote_kicker: 'REALM SUPPORT & BALLOT BOX',
        vote_title: 'Cast Your Vote for Apexsions',
        vote_desc: 'Every vote you cast expands the reach of Apexsions across the Minecraft universe. In gratitude, royal elders bestow relic rewards, crate keys, and progression boosts for each verified ballot.',
        vote_cd_24h: '24h Cooldown',
        vote_cd_12h: '12h Cooldown',
        vote_top_servers: 'Top Server Directory',
        vote_global_ranks: 'Global Server Rankings',
        vote_creative_hub: 'Global Creative Community',
        vote_p1_desc: 'Support the realm on Minecraft\'s premier server list. Elevate the civilization\'s standing in the international community.',
        vote_p2_desc: 'Faster 12-hour voting cycle. Vote twice a day to double your key rewards and progression boosts.',
        vote_p3_desc: 'The world\'s largest Minecraft creative hub. Bolster Apexsions\' presence among builders and architects.',
        vote_instant_rewards: 'Instant Perks:',
        vote_btn_now: 'Vote Now',
        vote_guide_kicker: 'HOW TO CLAIM REWARDS',
        vote_guide_title: 'Three Steps to Claim In-Game Rewards',
        vote_guide_desc: 'The Apexsions WebBridge synchronizes voter payloads automatically in real-time.',
        vote_s1_badge: 'Accurate Username',
        vote_s1_title: 'Enter Minecraft Username',
        vote_s1_desc: 'When voting on any platform above, enter your exact case-sensitive Minecraft in-game username without extra spaces.',
        vote_s2_badge: 'Cast Ballot',
        vote_s2_title: 'Complete Vote Verification',
        vote_s2_desc: 'Solve the security captcha and click Vote. The platform will record your ballot as valid.',
        vote_s3_badge: 'Instant Delivery',
        vote_s3_title: 'Receive In-Game Perks',
        vote_s3_desc: 'If online, rewards are delivered to your inventory immediately. If offline, type /claim or /vote upon logging in.',
        vote_honor_badge: 'MONTHLY HONOR ROLL',
        vote_honor_reset: 'RESETS ON 1ST OF MONTH',
        vote_honor_title: 'Top Monthly Voter Honors',
        vote_honor_desc: 'Citizens who consistently proclaim the Apexsions name each month receive exclusive prestige titles and relic bundles from the sovereign council:',
        vote_top1_title: '1ST PLACE • SOVEREIGN CROWN',
        vote_top1_desc: '[✦ TOP VOTER ✦] Title (30 Days) + 3x Golden Keys + Rp 100,000',
        vote_top2_title: '2ND PLACE • REALM KNIGHT',
        vote_top2_desc: '2x Golden Keys + Rp 50,000 Realm Coins + 500 Pass XP',
        vote_top3_title: '3RD PLACE • BALLOT WARRIOR',
        vote_top3_desc: '1x Golden Key + Rp 25,000 Realm Coins + 250 Pass XP',
        vote_cta_kicker: 'THE REALM GATES AWAIT',
        vote_cta_title: 'Connect & Claim Your Prosperity',
        vote_cta_desc: 'After casting your ballot, join the realm of Apexsions to open your reward crates at the central spawn plaza.',
        vote_back_home: 'Return Home',
        vote_join_discord: 'Join Community Discord',

        // Terms Page
        terms_breadcrumb: 'Terms of Service',
        terms_kicker: 'LEGAL & TRANSACTION TERMS',
        terms_title: 'Webstore Terms of Service',
        terms_desc: 'This agreement governs donor rights, purchase workflows, and virtual asset acquisition within the Apexsions server ecosystem. By purchasing on this webstore, you accept all clauses below.',
        terms_doc_version: 'DOCUMENT VERSION: 2026.2',
        terms_doc_updated: 'LAST UPDATED: SEPTEMBER 6, 2026',
        terms_art1_title: 'Virtual Products & Instant Delivery',
        terms_art1_sub: 'Digital Non-Physical Fulfillment Policy',
        terms_art1_desc: 'All ranks (Sions, Emperor, Sovereign, Archon, Ascendant), Battlepasses, crate keys, cosmetics, and currency balances sold on Apexsions are intangible digital goods. No physical items will be shipped to your address.',
        terms_art1_li1: 'Orders are fulfilled instantly via our automated WebBridgeService immediately after payment verification.',
        terms_art1_li2: 'Ensure your entered Minecraft username exactly matches your in-game identity. Typos are not the responsibility of the automated fulfillment pipeline.',
        terms_art2_title: 'Official Payment Channels & Verification',
        terms_art2_sub: 'Management-Verified Payment Outlets',
        terms_art2_desc: 'Official transactions are exclusively processed via web.apexsions.com and direct verification with official Apexsions Founders on WhatsApp:',
        terms_art2_warn: 'Staff will never ask for your Minecraft password and cannot guarantee transactions conducted outside our official numbers.',
        terms_art3_title: 'No-Refund Policy & Anti-Chargeback',
        terms_art3_sub: 'Final Transaction Clause & Integrity Enforcement',
        terms_art3_desc: 'Because virtual benefits are immediately applied to player accounts, all purchases are strictly final, non-refundable, and non-reversible.',
        terms_art3_li1: 'Unilateral chargebacks, disputes, or fraudulent bank claims result in an immediate and irreversible permanent blacklist of IP and associated accounts.',
        terms_art3_li2: 'If perks are not delivered within 15 minutes of confirmed payment, please open an investigation ticket on Discord with your payment receipt.',
        terms_art4_title: 'Legal Compliance & Donor Rights Limits',
        terms_art4_sub: 'Donations Do Not Grant Legal Immunity',
        terms_art4_desc: 'Possession of a donor rank is an expression of voluntary appreciation and contribution towards server infrastructure costs. Donor ranks do not grant immunity from Official Apexsions Regulations.',
        terms_art4_desc2: 'Donors found guilty of severe rule violations (cheating/hacked clients, economy duplication, system exploits, cyberbullying) remain subject to ban/mute penalties according to the sanction matrix without any refund compensation.',
        terms_art5_title: 'Minecraft Commercial Usage Guidelines Compliance (EULA)',
        terms_art5_sub: 'Mojang Studios & Microsoft Compliance Standards',
        terms_art5_desc: 'Apexsions is an independent server operating in compliance with the Minecraft Commercial Usage Guidelines. Apexsions is not affiliated with Mojang Studios or Microsoft Corporation. All Minecraft trademarks and registered copyrights belong to their respective owners.',
        terms_link_privacy: 'Read Privacy Policy & Data Protection →',
        terms_link_rules: 'Read Complete Server Rules',

        // Privacy Page
        privacy_breadcrumb: 'Privacy Policy',
        privacy_kicker: 'PRIVACY POLICY & DATA PROTECTION',
        privacy_title: 'Citizen Privacy & Data Protection',
        privacy_desc: 'Apexsions upholds data sovereignty. We collect only data strictly necessary for gameplay synchronization, webstore fulfillment, and cybersecurity defense.',
        privacy_doc_version: 'DOCUMENT VERSION: 2026.2',
        privacy_doc_updated: 'LAST UPDATED: SEPTEMBER 6, 2026',
        privacy_art1_title: 'Information We Collect',
        privacy_art1_sub: 'Essential Data for Realm Operation',
        privacy_art1_desc: 'When you register, link your account with /link, or connect to the realm, our systems process:',
        privacy_art1_li1: 'Minecraft Identity: Player username and authoritative UUID issued by Mojang or Floodgate (Bedrock).',
        privacy_art1_li2: 'Web Credentials: Email address and one-way hashed passwords using industry-standard bcrypt.',
        privacy_art1_li3: 'Network Telemetry: IP addresses and session timestamps to mitigate DDoS attacks and enforce ban policies.',
        privacy_art2_title: 'Purpose & Usage of Data',
        privacy_art2_sub: 'Service Optimization & Fair Play',
        privacy_art2_desc: 'Citizen data is processed strictly for operational workflows:',
        privacy_art2_li1: 'Confirming and distributing purchased donor ranks, keys, and coins automatically via WebBridgeService.',
        privacy_art2_li2: 'Safeguarding server integrity against toxic behavior, cheaters, and item duplication via centralized staff audit logs.',
        privacy_art2_li3: 'Transmitting password recovery notifications or critical maintenance announcements to verified email addresses.',
        privacy_art3_title: 'Financial & Transaction Security',
        privacy_art3_sub: 'Zero Storage of Sensitive Financial Data',
        privacy_art3_desc: 'Apexsions never stores credit/debit card numbers, CVVs, or banking PINs. All checkouts are processed via licensed gateways or encrypted WhatsApp founder channels.',
        privacy_art4_title: 'Absolute Confidentiality & No Third Parties',
        privacy_art4_sub: 'Commitment to Community Privacy Protection',
        privacy_art4_desc: 'We never and will never sell, rent, or share citizens\' personal data with any third parties for advertising or marketing purposes. Information may only be disclosed upon a lawful subpoena from authorized law enforcement authorities.',
        privacy_art5_title: 'Citizen Rights to Account Control',
        privacy_art5_sub: 'Two-Factor Authentication (2FA) & Data Deletion',
        privacy_art5_desc: 'Every citizen has the full right to view account history, update email, enable Two-Factor Authentication (2FA), or request permanent data deletion via Profile Settings.',
        privacy_link_terms: 'Read Webstore Terms of Service →',
        privacy_link_rules: 'Read Complete Server Rules',

        // Shop & Cart
        shop_kicker: 'OFFICIAL REALM TRANSACTION',
        shop_hero_sub: 'Elevate your caste, sovereign influence, and authority across Apexsions with official donor mandates, periodic kits, and trusted resources.',
        shop_wa_title: 'Direct & Verified Orders via Founder WhatsApp',
        shop_wa_badge: 'FAST ACTIVATION',
        shop_wa_desc: 'Select your desired package and contact either of our 2 official Founders: Rifqi or Friell. Orders are processed securely, transparently, and fulfilled instantly in-game.',
        shop_btn_wa: 'Quick Order via WhatsApp',
        shop_btn_details: 'Details & Full Perks',
        shop_choose_founder: 'Choose Founder:',
        shop_direct_order: 'Direct Order',
        shop_sidebar_account: 'Player Account',
        shop_sidebar_account_desc: 'Sign in to access your shopping cart and automatically claim perks in-game.',
        shop_sidebar_help: 'SUPPORT & FOUNDERS',
        shop_sidebar_help_desc: 'Need purchase guidance or manual confirmation? Contact our official Founders:',
        cart_kicker: 'REALM SHOPPING CART',
        cart_hero_sub: 'Review your order summary before proceeding to payment or direct WhatsApp activation.',
        cart_wa_title: 'Want Instant Activation Without Queues?',
        cart_wa_desc: 'You can immediately verify and order via WhatsApp directly with Founders: Rifqi or Friell.',

        // Wiki
        wiki_badge: 'ENCYCLOPEDIA & GUIDES',
        wiki_portal_badge: 'OFFICIAL REALM ARCHIVES',
        wiki_runtime_ver: '• Minecraft 26.3 Runtime Version',
        wiki_portal_title: 'Center of Knowledge & Peak Civilizations Lore',
        wiki_portal_desc: 'Welcome to the official Apexsions encyclopedia. Explore comprehensive archives on 3 sovereign Kingdoms, 12 official castes, 182 Custom Enchants with armor set bonus effects, Crates lottery systems, Marine Fishing ecosystems, RPG combat normalizers, dynamic market guides, and the roadmap from wanderer to territorial lord.',
        wiki_popular_label: 'Popular Topics:',
        wiki_stat_categories: 'Primary Categories',
        wiki_stat_articles: 'Detailed Articles',
        wiki_stat_castes: 'Official Castes',
        wiki_stat_enchants: 'Custom Enchants',
        wiki_search_placeholder: 'Search topics, commands, or guides...',
        wiki_back_index: 'Return to Wiki Index',
        wiki_open_guide: 'Read Full Guide',
        wiki_no_results: 'No Results Found',
        wiki_all_categories: 'Browse All Categories',
        // Legal and Rules Additions
        legal_article_word: 'ARTICLE',
        rules_prevention_title: 'ACTIVE SYSTEM PREVENTION MECHANISM:',
        rules_s_mute: 'Sanction: Mute',
        rules_s_warn_mute: 'Sanction: Warning / Mute',
        rules_s_mute_tempban: 'Sanction: Mute &bull; Temp Ban',
        rules_s_perm_ban: 'Sanction: Permanent Ban',
        rules_s_rollback_permban: 'Sanction: Data Rollback &bull; Permanent Ban',
        rules_s_rollback_tempban: 'Sanction: Region Rollback &bull; Temp Ban',
        rules_s_confiscate_tempban: 'Sanction: Machine Confiscation &bull; Temp Ban',
        rules_s_death_drop: 'Sanction: Auto-Death &bull; Drop Inventory',
        rules_s_blacklist: 'Sanction: Permanent Blacklist',
        rules_s_freeze_alt: 'Sanction: Alt Account Freeze',
        rules_s_perm_mute_ban: 'Sanction: Permanent Mute &bull; Banned',
        rules_s_perm_ban_legal: 'Sanction: Permanent Ban &bull; Criminal Prosecution',

        // Wiki Show & Navigation Additions
        wiki_back_category: 'Back to Category',
        wiki_article_list: 'ARTICLE LIST',
        wiki_share: 'Share',
        wiki_official_doc: 'Apexsions Official Document',
        wiki_min_read: 'min read',
        wiki_copy_code: 'Copy',
        wiki_open_encyclopedia: 'Open Encyclopedia',

        // Posts / News Articles
        posts_breadcrumb: 'Dispatches & Articles',
        posts_header_kicker: 'OFFICIAL DISPATCHES & ARTICLES',
        posts_header_title: 'Civilization Dispatches & Articles',
        posts_header_desc: 'Follow all recent feature releases, server patch notes, kingdom war chronicles, and official Apexsions community articles.',
        posts_search_placeholder: 'Search dispatches or articles...',
        posts_empty_title: 'No Dispatches Published Yet',
        posts_empty_desc: 'You can explore all server documentation, mechanical guides, and lore via our official Wiki Encyclopedia.',
        posts_read_more: 'Read Article',
        posts_back: 'Return to Articles List',
        posts_comments_title: 'Citizen Discussions & Comments',
        posts_leave_comment: 'Leave a Comment',
        posts_comment_placeholder: 'Share your respectful thoughts...',
        posts_send_comment: 'Post Comment',
        posts_guest_comment: 'Please sign in to participate in discussions.',

        // Caste System (Home Page)
        caste_t5_roman: 'TIER V',
        caste_t5_name: 'ANCESTRAL APEX',
        caste_ancestor_badge: 'SUPREME THRONE',
        caste_ancestor_desc: 'Absolute founder and primary sovereign guardian of the Apexsions realm. Holds supreme sovereign mandate over world order and civilization continuity.',
        caste_ancestor_p1: 'Supreme mandate over server legal order',
        caste_ancestor_p2: 'Full power of the honor council',
        caste_ancestor_p3: 'Unrestricted access to all territories',
        caste_ancestor_p4: 'Absolute realm sovereignty immunity',
        caste_btn_mandate: 'Ancestral Mandate',

        caste_t4_roman: 'TIER IV',
        caste_t4_name: 'COUNCIL OF AUTHORITY',
        caste_architect_badge: 'REALM AUTHORITY',
        caste_architect_desc: 'World landscape designers and builders of grand kingdom megastructures. Oversees geographical layout and architectural wonders between kingdoms.',
        caste_architect_p1: 'Kingdom territory construction overseer',
        caste_architect_p2: 'Urban planning intervention permits',
        caste_architect_p3: 'Wilderness exploration privileges',
        caste_architect_p4: 'Realm architectural advisory council',
        caste_btn_role: 'Authority Role',

        caste_overseer_badge: 'REALM INTEGRITY',
        caste_overseer_desc: 'Guardian of justice, economic balance, and civilization law enforcer. Safeguards server integrity from cheating and disruption of order.',
        caste_overseer_p1: 'Audit economic transactions and markets',
        caste_overseer_p2: 'Investigate kingdom territory disputes',
        caste_overseer_p3: 'Enforce laws and infraction sanctions',
        caste_overseer_p4: 'Investigative authority over staff and citizens',
        caste_duke_badge: 'REALM STEWARDSHIP',
        caste_duke_desc: 'Realm operator and administrative steward ensuring smooth daily operations, staff coordination, and citizen services alongside the Authority Council.',
        caste_duke_p1: 'Daily realm operational oversight',
        caste_duke_p2: 'Citizen services & administrative care',
        caste_duke_p3: 'Cross-kingdom agenda coordination',
        caste_duke_p4: 'Operator seat on the Authority Council',

        caste_t3_roman: 'TIER III',
        caste_t3_name: 'ADMINISTRATION & STAFF',
        caste_warden_badge: 'HEAD OF STAFF',
        caste_warden_desc: 'Commander of civil order and staff operations coordinator. Resolves citizen report escalations and directs neutral territory security.',
        caste_warden_p1: 'Operational moderation coordinator',
        caste_warden_p2: 'Review citizen penalty appeals',
        caste_warden_p3: 'Maintain peace in neutral zones',
        caste_warden_p4: 'Manage Discord support ticket queues',

        caste_herald_badge: 'REALM MODERATOR',
        caste_herald_desc: 'Voice of the realm, guide for newcomers, and chat mediator. Ensures communication among citizens remains peaceful and civilized.',
        caste_herald_p1: 'Active moderation of public chat channels',
        caste_herald_p2: 'Guidance and onboarding for new citizens',
        caste_herald_p3: 'Mediate minor player disputes',
        caste_herald_p4: 'Issue formal warnings and mute penalties',

        caste_t2_roman: 'TIER II',
        caste_t2_name: 'ORDER OF NOBLES (DONATORS)',
        caste_sions_desc: 'Highest honor for primary benefactors of realm sovereignty. Enjoys complete privileges, exclusive territory access, and unmatched prestige.',
        caste_sions_p4: 'Prestige prefix & special cosmetic trails',
        caste_btn_webstore_small: 'Webstore',

        caste_emperor_badge: 'TIER 4 NOBLE',
        caste_emperor_desc: 'Ruler of vast domains with formidable military and economic prestige. Enjoys territorial expansion leeway and superior logistical amenities.',
        caste_emperor_p1: '7x Set Homes & Virtual Chest access',
        caste_emperor_p2: 'Weekly Relic & Diamond Crate Keys',
        caste_emperor_p3: 'Periodic Emperor combat gear kits',
        caste_emperor_p4: 'On-demand equipment repair (/repair)',

        caste_sovereign_badge: 'TIER 3 NOBLE',
        caste_sovereign_desc: 'Prestigious aristocrat supporting market prosperity and border fortifications. Enjoys portable crafting utilities and swift progression.',
        caste_sovereign_p1: '5x Set Homes & Portable Workbench',
        caste_sovereign_p2: 'Weekly Gold Crate Key & bonus coins',
        caste_sovereign_p3: 'High-grade Sovereign armor kits',
        caste_sovereign_p4: 'Reduced auction house transaction fees',

        caste_archon_badge: 'TIER 2 NOBLE',
        caste_archon_desc: 'Respected knight and landowner across the realm. Supported by daily conveniences and enhanced forging efficiency.',
        caste_archon_p1: '3x Set Homes & Portable Anvil',
        caste_archon_p2: 'Weekly Relic Crate Key',
        caste_archon_p3: 'Specially forged Archon weapon kits',
        caste_archon_p4: 'Expanded storage limits',

        caste_ascendant_badge: 'TIER 1 NOBLE',
        caste_ascendant_desc: 'The initial step into the esteemed circle of realm nobility. Provides valuable acceleration for ambitious citizens.',
        caste_ascendant_p1: '2x Set Homes & Portable Furnace',
        caste_ascendant_p2: 'Initial Rupiah & Diamond bonus coins',
        caste_ascendant_p3: 'Complete Ascendant starter gear kit',
        caste_ascendant_p4: 'Vibrant emerald prefix distinction',

        caste_t1_roman: 'TIER I',
        caste_t1_name: 'CIVILIZATION FOUNDATION',
        caste_wanderer_badge: 'DEFAULT / ALL CITIZENS',
        caste_wanderer_desc: 'The bedrock of Apexsions society. Every citizen begins their journey here: free to pledge to any kingdom, harvest the land, trade in open markets, and ascend the ladder of prestige.',
        caste_wanderer_p1: 'Right to pledge to 1 of 3 sovereign kingdoms',
        caste_wanderer_p2: '1x Set Home & land claim protection',
        caste_wanderer_p3: 'Full participation in economy & Kingdom Wars',
        caste_wanderer_p4: 'Access to beginner initiation kits (/kit starter)',
        caste_btn_join: 'How to Join',
        caste_btn_full_guide: 'Open Full Caste Guide',
        caste_btn_webstore: 'Visit Official Webstore',

        // Profile Page
        profile_title: 'User Profile',
        profile_sub: 'Manage your website account details and Apexsions in-game character.',
        profile_btn_leaderboard: 'Leaderboard',
        profile_btn_public: 'View Public Profile',
        profile_kingdom_label: 'Pledged Kingdom:',
        profile_kingdom_none: 'None Chosen',
        profile_balance_rp: 'Rupiah Balance:',
        profile_balance_dia: 'Diamond:',
        profile_balance_coins: 'Apex Coins:',
        profile_bp_title: 'Civilization Season (BattlePass)',
        profile_bp_tier: 'Tier',
        profile_bp_premium: 'PREMIUM PASS',
        profile_bp_free: 'FREE PASS',
        profile_bp_exsio: 'EXSIO PASS',
        profile_bp_sio: 'SIO PASS',
        profile_bp_citizen: 'CITIZEN PASS',
        profile_bp_xp: 'Season Progress:',
        profile_reward_daily: 'Daily Reward',
        profile_reward_ready: 'Ready to Claim',
        profile_reward_ready_sub: 'Receive <strong>+Rp 5,000</strong> & <strong>+25 EXP</strong> in-game every 24 hours!',
        profile_reward_btn_claim: 'Claim Daily Reward',
        profile_reward_claimed: 'Claimed',
        profile_reward_next_available: 'Next claim available in:',
        profile_reward_tomorrow_prefix: 'Available tomorrow at',
        profile_reward_btn_cooldown: 'On Cooldown',
        profile_btn_reset_pass: 'Reset In-Game Password',
        profile_btn_unlink: 'Unlink Account',
        profile_unlink_title: 'Link Your Minecraft Character',
        profile_unlink_desc: 'Link your website account with Apexsions Minecraft server to showcase your 3D skin, sync rank & level automatically, claim daily rewards, and manage your in-game profile.',
        profile_unlink_btn: 'Link Minecraft Account Now',
        profile_lbl_registered: 'Registered:',
        profile_lbl_points: 'Web Points:',
        profile_btn_manage_2fa: 'Manage 2FA',
        profile_btn_enable_2fa: 'Enable 2FA',
        profile_title_change_email: 'Change Email Address',
        profile_lbl_new_email: 'New Email',
        profile_lbl_curr_pass: 'Current Password',
        profile_btn_update_email: 'Update Email',
        profile_title_change_pass: 'Change Web Password',
        profile_lbl_new_pass: 'New Password',
        profile_lbl_confirm_pass: 'Confirm New Password',
        profile_btn_update_pass: 'Update Web Password',
        profile_modal_reset_title: 'Reset In-Game Password (AuthMe)',
        profile_modal_reset_alert: 'A password reset command will be dispatched to the Minecraft server for account',
        profile_modal_lbl_new_pass: 'New In-Game Password (Min 6 characters)',
        profile_modal_ph_new_pass: 'Enter new password...',
        profile_modal_lbl_confirm_pass: 'Confirm New Password',
        profile_modal_ph_confirm_pass: 'Re-enter new password...',
        profile_modal_btn_cancel: 'Cancel',
        profile_modal_btn_submit: 'Confirm & Change Password',

        // Account Link Page
        link_header_title: 'Link Minecraft Account',
        link_header_sub: 'Connect your Java Edition or Bedrock Edition account for rank sync, daily rewards, and 3D profile.',
        link_back_profile: 'Back to Profile',
        link_step1_title: 'Choose Edition & Username',
        link_step1_sub: 'Java Edition or Bedrock',
        link_step2_title: 'Generate 6-Digit PIN',
        link_step2_sub: 'Valid for 5 minutes',
        link_step3_title: 'Run /link In-Game',
        link_step3_sub: 'Verified automatically',
        link_pin_success_title: 'Verification PIN Ready',
        link_pin_success_sub: 'Join Apexsions Minecraft server and run the following command within <strong>5 minutes</strong>:',
        link_pin_copy: 'Copy Command',
        link_pin_target_user: 'Target username:',
        link_pin_valid_until: 'Valid until:',
        link_connected_title: 'Currently Linked Accounts',
        link_empty_text: 'No Minecraft account is currently linked to this web account.',
        link_badge_verified: 'Verified',
        link_badge_pending: 'Waiting for /link',
        link_btn_unlink: 'Unlink',
        link_form_title: 'Link New Account',
        link_form_sub: 'Choose the edition you play on Apexsions, then enter your exact in-game username.',
        link_lbl_username: 'Minecraft Username',
        link_ph_username: 'Example: Steve or .Steve',
        link_floodgate_hint: '3 to 32 characters (letters, numbers, underscores). Bedrock players may include a dot (.) or asterisk (*) prefix.',
        link_lbl_edition: 'Minecraft Edition',
        link_opt_java: 'PC / Mac / Linux',
        link_opt_bedrock: 'Mobile / Console / Windows',
        link_btn_get_pin: 'Generate Verification PIN',
        link_tips_title: 'Linking Notes',
        link_tip_1: 'Each web account can link up to 1 Java Edition and 1 Bedrock Edition account.',
        link_tip_2: 'PINs expire after 5 minutes. Generate a new one anytime if expired.',
        link_tip_server: 'Java & Bedrock server address:',
        link_unlink_modal_title: 'Unlink Minecraft Account?',
        link_unlink_modal_prefix: 'Are you sure you want to unlink',
        link_unlink_modal_suffix: 'from this web portal account? You can re-link anytime.',
        profile_tab_character: 'Character & Rewards',
        profile_tab_security: 'Account & Security',
        profile_skin_drag_hint: 'Drag to rotate',
        profile_quick_actions_title: 'Character Shortcuts',
        profile_quick_reset_sub: 'Send an AuthMe password update directly to the server.',
        profile_quick_copy_ip: 'Copy Server Address',
        profile_quick_manage_link: 'Manage Minecraft Links',
        profile_quick_manage_link_sub: 'Link an additional Java or Bedrock edition.',
        profile_unlink_p1: 'Interactive 3D skin & automatic caste sync',
        profile_unlink_p2: 'Daily +Rp 5,000 & +25 EXP bonus every 24h',
        profile_unlink_p3: 'Self-service AuthMe password reset from web',
        profile_security_authme_desc: 'Forgot your lobby login password? Send a secure password update straight to your Minecraft character.',
        profile_danger_title: 'Danger Zone',
        profile_danger_desc: 'Unlinking disconnects web profile sync and daily rewards. Your in-game progress remains safe.',
        profile_modal_pass_hint: 'Minimum 6 characters, no spaces.',
        profile_unlink_modal_title: 'Unlink Minecraft Account?',
        profile_unlink_modal_desc: 'You are about to detach your Minecraft character from this web account. You can link it again anytime on <code>/link</code>.',
        profile_unlink_modal_confirm: 'Yes, Unlink Account',
        profile_pub_share: 'Copy Profile Link',
        profile_pub_manage: 'Manage Profile',
        profile_death_copy_coords: 'Copy Coordinates',

        // Webstore & Shop
        shop_pkg_subtitle: 'Apexsions Official Webstore • Direct & Secure Transactions',
        shop_pkg_wa_title: 'Direct Order via Founder WhatsApp:',
        shop_pkg_wa_note: 'Choose a Founder to start a WhatsApp chat with your pre-filled order details:',
        shop_founder_role: 'Founder',
        shop_btn_close: 'Close',
        shop_btn_order_now: 'Order Fast Now',
        shop_badge_3days: '3 Days',
        shop_badge_perm: 'Permanent',
        shop_sions_p1: 'Prefix [✦ SIONS] & Gradient Chat',
        shop_sions_p2: '10x Set Homes & Claim Flying privileges',
        shop_sions_p3: 'Weekly Mythic & Golden Crate Keys',
        shop_sions_p4: 'Priority Queue & Apex Gear Kit',
        shop_emperor_p1: 'Prefix [⚔ EMPEROR] & Crimson Chat',
        shop_emperor_p2: '7x Set Homes & Virtual Chest',
        shop_emperor_p3: 'Weekly Relic & Diamond Crate Keys',
        shop_emperor_p4: 'Emperor Gear Kit & Emotes',
        shop_sovereign_p1: 'Prefix [⚜ SOVEREIGN] & Golden Chat',
        shop_sovereign_p2: '5x Set Homes & Portable Workbench',
        shop_sovereign_p3: 'Weekly Gold Crate Key & Bonus Coins',
        shop_sovereign_p4: 'Sovereign Armor Kit & Particle Trail',
        shop_archon_p1: 'Prefix [💎 ARCHON] & Cyan Chat',
        shop_archon_p2: '3x Set Homes & Portable Anvil',
        shop_archon_p3: 'Weekly Relic Crate Key',
        shop_archon_p4: 'Archon Weapon Kit & Shop Discount',
        shop_ascendant_p1: 'Prefix [☘ ASCENDANT] & Emerald Chat',
        shop_ascendant_p2: '2x Set Homes & Portable Furnace',
        shop_ascendant_p3: 'Starter Currency Bonus',
        shop_ascendant_p4: 'Ascendant Starter Gear Kit',
        shop_vippass_p1: 'Unlock Seasonal VIP Reward Track',
        shop_vippass_p2: 'Exclusive Cloak & Wing Particles',
        shop_vippass_p3: '+25% Quest Battlepass EXP Boost',
        shop_vippass_p4: 'Legendary Crate Key Every 10 Levels',
        shop_prempass_p1: 'Full Access to Premium Track',
        shop_prempass_p2: 'Special Title & Banner Cosmetics',
        shop_prempass_p3: '+50% Quest Battlepass EXP Boost',
        shop_prempass_p4: 'Mythic Crate Key & Exclusive Skins',
        shop_fallback_p1: 'Apexsions Official Webstore Package',
        shop_fallback_p2: 'Automatic & Verified Activation',
        shop_fallback_p3: 'Full Technical Support from Founders',
        shop_hist_kicker: '<i class="bi bi-receipt"></i> OFFICIAL TRANSACTION HISTORY',
        shop_hist_sub: 'Archive of transaction records, acquired donor ranks, and official subscriptions of your account.',
        shop_hist_empty: 'No transaction history recorded for your account yet.',
        shop_btn_back: 'Back to Store',
        shop_top_title: 'Realm Protector',
        shop_top_title_header: 'Top Donator',
        shop_recent_title: 'Recent Payments',
        shop_goal_title: 'Server Donation Goal',
        shop_credit: 'Add Balance',
        shop_cart_title: 'Cart',
        shop_profile_payments: 'Purchase History',
        shop_th_price: 'Price',
        shop_th_type: 'Type',
        shop_th_status: 'Status',
        shop_th_payment_id: 'Transaction ID',
        shop_th_date: 'Date',
        shop_purchases_title: 'Purchase History',
        shop_subscriptions_title: 'Subscription History',
        cart_total_pay: 'TOTAL PAYMENT:',
        cart_th_name: 'Name',
        cart_th_price: 'Price',
        cart_th_total: 'Total',
        cart_th_quantity: 'Quantity',
        cart_th_action: 'Action',
        cart_btn_update: 'Update',
        cart_btn_clear: 'Clear Cart',
        cart_btn_back: 'Back',
        cart_btn_checkout: 'Proceed to Checkout',

        // Auth
        auth_login_title: 'Login',
        auth_login_email_label: 'Email Address',
        auth_login_email_ph: 'name@email.com or username',
        auth_login_pass_label: 'Password',
        auth_login_pass_ph: 'Enter account password',
        auth_remember: 'Remember me',
        auth_forgot_pass: 'Forgot password?',
        auth_login_btn: 'Login',
        auth_login_no_account: 'Don\'t have an account?',
        auth_login_register_link: 'Register now',
        auth_reg_title: 'Register',
        auth_reg_name_label: 'Name / IGN',
        auth_reg_ign_ph: 'Your in-game Minecraft nickname',
        auth_reg_email_label: 'Email Address',
        auth_reg_email_ph: 'Active email address',
        auth_reg_pass_label: 'Password',
        auth_reg_pass_ph: 'Min. 8 characters',
        auth_reg_confirm_label: 'Confirm Password',
        auth_reg_confirm_ph: 'Re-enter password',
        auth_reg_btn: 'Register',
        auth_reg_has_account: 'Already have an account?',
        auth_reg_login_link: 'Sign in now',
        auth_logout: 'Logout',

        // Vote Rewards
        vote_r_crate_key: '1x Relic Crate Key (Vote Key)',
        vote_r_bp_250: '+250 Battlepass XP',
        vote_r_bp_200: '+200 Battlepass XP',
        vote_r_bp_300: '+300 Battlepass XP',
        vote_r_balance_10k: 'Rp 10,000 Realm Balance',
        vote_r_diamond_3: '3x Pure Realm Diamonds',
        vote_r_bottle_mystic: '1x Mystic Forging Bottle',

        // Posts
        posts_likes: 'Likes',

        // Leaderboard
        leaderboard_kicker: 'APEXSIONS HALL OF FAME',
        leaderboard_title: 'Civilization Leaderboard',
        leaderboard_desc: 'Hall of records celebrating the greatest adventurers, conglomerate wealth, and Three Kingdoms faction dominance across Apexsions.',
        leaderboard_population: 'Population:',
        leaderboard_citizens: 'Citizens',
        leaderboard_power_level: 'Total Power:',
        leaderboard_lv: 'Lv',
        leaderboard_top_level_title: 'Top 10 Level & Experience (EXP)',
        leaderboard_badge_progression: 'Progression',
        leaderboard_top_balance_title: 'Top 10 Realm Conglomerates (Balance)',
        leaderboard_badge_economy: 'Economy',
        leaderboard_th_player: 'Player',
        leaderboard_th_rank: 'Rank',
        leaderboard_th_level_xp: 'Level & XP',
        leaderboard_th_kingdom: 'Kingdom',
        leaderboard_th_wealth: 'Wealth',
        leaderboard_empty_players: 'No verified player data recorded yet.',
        leaderboard_empty_economy: 'No player wealth data recorded yet.',
        // Public Profile & Kingdoms
        profile_pub_back: 'Back to Leaderboards',
        profile_pub_kingdom_prefix: 'Kingdom',
        profile_pub_level_badge: 'Level',
        profile_pub_tier_title: 'Tier Title:',
        profile_pub_default_title: 'Initial Wanderer',
        profile_pub_last_seen: 'Last Seen:',
        profile_pub_uuid: 'Minecraft UUID:',
        profile_pub_status: 'Account Status:',
        profile_pub_verified: 'Officially Verified',
        profile_pub_unlinked: 'In-Game Character',
        profile_pub_claim_hint: 'Type /link in Minecraft to claim on web',
        kingdom_zenithar_name: 'Zenithar',
        kingdom_solterra_name: 'Solterra',
        kingdom_sylvamoor_name: 'Sylvamoor',
        kingdom_aetherion_name: 'Aetherion (The Conclave)',
        kingdom_none_name: 'No Kingdom',
        profile_death_title: 'Last Death Coordinates (Private)',
        profile_death_sub: 'Only visible to account owner & staff',
        profile_death_private_badge: 'Account Owner Only',
        profile_death_dim: 'Dimension',
        profile_death_coords: 'Last Coordinates',
        profile_death_cause: 'Death Cause',
        profile_death_time: 'Incident Time',
        profile_death_bluemap_btn: 'Open in BlueMap 3D',

        // Profile & BattlePass
        profile_title: 'User Profile',
        profile_sub: 'Manage your website account and Apexsions in-game character information.',
        profile_btn_refresh: 'Refresh',
        profile_btn_leaderboard: 'Leaderboards',
        profile_btn_public: 'View Public Profile',
        profile_kingdom_label: 'Kingdom Faction:',
        profile_kingdom_none: 'Not Chosen Yet',
        profile_core_level_label: 'Civilization Level',
        profile_core_xp_label: 'Character EXP',
        profile_balance_rp: 'Rupiah Balance:',
        profile_balance_dia: 'Diamond:',
        profile_balance_coins: 'Apex Coins:',
        profile_bp_title: 'BattlePass: Season of Civilizations',
        profile_bp_tier: 'Tier',
        profile_bp_premium: 'PREMIUM PASS',
        profile_bp_free: 'FREE PASS',
        profile_bp_xp: 'Pass Tier Progress',
        profile_bp_sync_tip: 'Type /sync or /bp in-game to update instantly to web.',
        profile_reward_daily: 'Daily Reward',
        profile_reward_ready: 'Ready to Claim',
        profile_reward_ready_sub: 'Receive <strong>+Rp 5,000</strong> & <strong>+25 EXP</strong> in-game every 24 hours!',
        profile_reward_btn_claim: 'Claim Daily Reward',
        profile_reward_claimed: 'Already Claimed',
        profile_reward_next_available: 'Next claim available in:',

        // Shop Webstore Keys
        shop_kicker: 'OFFICIAL CIVILIZATION STORE',
        shop_index_title: 'Apexsions Store',
        shop_index_sub: 'Donor ranks, Battle Pass, coins, and boosters.',
        shop_order_whatsapp: 'Order on WhatsApp',
        shop_nav_home: 'Store Home',
        shop_wa_title: 'Direct & Verified Order via WhatsApp Founder',
        shop_wa_badge: 'FAST ACTIVATION',
        shop_wa_desc: 'Select your desired package and reach out directly to one of our 2 official Founders: <strong class="text-white">Rifqi</strong> or <strong class="text-white">Friell</strong>. Orders are processed securely, transparently, and activated in-game.',
        shop_hub_badge: 'REALM LOGISTICS • APEXSIONS',
        shop_hub_title: 'Citadel Depot & Civilization Honor',
        shop_hub_desc: 'Select a category below or explore featured packages. Every contribution directly funds high-performance server hosting and activates automatically on your Minecraft account.',
        shop_btn_explore: 'Start Exploring Catalog',
        shop_btn_guide: 'Order Guidance',
        shop_featured_title: 'Featured packages',
        shop_featured_sub: 'Top favorites among emperors and rulers of Apexsions.',
        shop_badge_3days: '3 DAYS ACTIVE',
        shop_badge_perm: 'PERMANENT',
        shop_sions_p1: 'Crown Prefix ✦ SIONS ✦',
        shop_sions_p2: 'All Kits + Exclusive Sions Kit',
        shop_sions_p3: 'Majestic Server Join Broadcast',
        shop_sions_p4: '+15 Kingdom Land Claim Limit',
        shop_prempass_p1: 'Unlock Golden Track with 100 Tiers of Rewards',
        shop_prempass_p2: 'Access Daily & Weekly Quests',
        shop_prempass_p3: '+25% Pass EXP Gain Multiplier',
        shop_prempass_p4: 'Discounts in Rotating Shop /abp shop',
        shop_fallback_p1: 'Automatic In-Game Account Activation',
        shop_fallback_p2: 'Secure & Verified Transaction Support',
        shop_choose_founder: 'Choose Founder:',
        shop_direct_order: 'Direct Order',
        shop_btn_wa: 'Quick Order via WhatsApp',
        shop_btn_details: 'Full Details & Benefits',
        shop_guarantee_title: 'Webstore Service Guarantees & Transparency',
        shop_g1_title: 'Instant Activation',
        shop_g1_desc: 'Real-time synchronization via in-game WebBridge without delay.',
        shop_g2_title: 'Flexible Payments',
        shop_g2_desc: 'Supports QRIS, GoPay, OVO, DANA, ShopeePay, & Bank Transfer.',
        shop_g3_title: 'Bound to Player UUID',
        shop_g3_desc: 'Perks and donations are securely bound to your unique Minecraft UUID.',
        shop_g4_title: 'Direct Founder Guidance',
        shop_g4_desc: 'Consultation and order assistance handled directly by Rifqi & Friell.',
        shop_steps_title: '4 Easy Steps to Order on Apexsions Webstore',
        shop_step1_title: '1. Select Package',
        shop_step1_desc: 'Choose your desired caste rank, battlepass, or booster from the catalog.',
        shop_step2_title: '2. Confirm Account',
        shop_step2_desc: 'Ensure your Minecraft Username (IGN) is accurate and registered in-game.',
        shop_step3_title: '3. Chat Founder on WA',
        shop_step3_desc: 'Receive official bank/QRIS transfer instructions from Founder Rifqi or Friell.',
        shop_step4_title: '4. Enjoy Perks',
        shop_step4_desc: 'Join the Minecraft server, your perks activate within seconds!',
    }
};

document.addEventListener('DOMContentLoaded', () => {
    // 1. Bilingual Internationalization Engine
    const initLanguageSwitcher = () => {
        const langChoices = document.querySelectorAll('.apx-lang-choice');
        const langLabelEl = document.querySelector('.apx-lang-current-label');
        const langChecks = document.querySelectorAll('.apx-lang-active-check');

        const applyLocale = (lang) => {
            const targetLang = (lang === 'en' ? 'en' : 'id');
            const dict = APX_I18N[targetLang];
            if (!dict) return;

            document.documentElement.setAttribute('lang', targetLang);

            if (langLabelEl) {
                langLabelEl.textContent = targetLang.toUpperCase();
            }

            langChoices.forEach(choice => {
                const isTarget = choice.getAttribute('data-apx-lang') === targetLang;
                choice.classList.toggle('active', isTarget);
            });

            langChecks.forEach(check => {
                const isTarget = check.getAttribute('data-lang-check') === targetLang;
                check.classList.toggle('d-none', !isTarget);
            });

            document.querySelectorAll('[data-i18n]').forEach(el => {
                const key = el.getAttribute('data-i18n');
                if (dict[key]) {
                    el.textContent = dict[key];
                }
            });

            document.querySelectorAll('[data-i18n-html]').forEach(el => {
                const key = el.getAttribute('data-i18n-html');
                if (dict[key]) {
                    el.innerHTML = dict[key];
                }
            });

            document.querySelectorAll('[data-i18n-placeholder]').forEach(el => {
                const key = el.getAttribute('data-i18n-placeholder');
                if (dict[key]) {
                    el.setAttribute('placeholder', dict[key]);
                }
            });

            
            // Translate Wiki Dynamic Content
            if (typeof WIKI_DATA !== 'undefined') {
                document.querySelectorAll('[data-wiki-cat-name]').forEach(el => {
                    const name = el.dataset.wikiSourceName ?? el.textContent.trim();
                    const category = Object.values(WIKI_DATA.categories).find(entry => entry.id === name);
                    el.dataset.wikiSourceName = name;
                    if (category) {
                        el.textContent = category[targetLang];
                    }
                });

                document.querySelectorAll('[data-wiki-cat-desc]').forEach(el => {
                    const catId = el.getAttribute('data-wiki-cat-desc');
                    if (WIKI_DATA.categories[catId]) {
                        const k = targetLang === 'en' ? 'desc_en' : 'desc_id';
                        el.textContent = WIKI_DATA.categories[catId][k] || el.textContent;
                    }
                });

                document.querySelectorAll('[data-wiki-header-title]').forEach(el => {
                    for (const catId in WIKI_DATA.categories) {
                        const cat = WIKI_DATA.categories[catId];
                        if (el.textContent.trim() === cat.id || el.textContent.trim() === cat.en) {
                            el.textContent = cat[targetLang];
                            break;
                        }
                    }
                });

                document.querySelectorAll('[data-wiki-title-id]').forEach(el => {
                    const pageId = el.getAttribute('data-wiki-title-id');
                    if (WIKI_DATA.pages[pageId]) {
                        el.textContent = WIKI_DATA.pages[pageId][targetLang] || el.textContent;
                    }
                });

                document.querySelectorAll('[data-wiki-more-articles]').forEach(el => {
                    const count = el.getAttribute('data-count') || '0';
                    el.textContent = targetLang === 'en' ? `+${count} more articles...` : `+${count} artikel lainnya...`;
                });

                document.querySelectorAll('[data-wiki-body-id]').forEach(el => {
                    const pageId = el.getAttribute('data-wiki-body-id');
                    if (!el.hasAttribute('data-original-html')) {
                        el.setAttribute('data-original-html', el.innerHTML);
                    }
                    if (targetLang === 'en' && WIKI_DATA.bodies && WIKI_DATA.bodies[pageId]) {
                        el.innerHTML = WIKI_DATA.bodies[pageId];
                    } else if (targetLang === 'id') {
                        el.innerHTML = el.getAttribute('data-original-html');
                    }
                });
            }

            try {
                localStorage.setItem('apx_locale', targetLang);
                document.cookie = `apx_locale=${targetLang};path=/;max-age=31536000;SameSite=Lax`;
            } catch (e) {}

            document.dispatchEvent(new CustomEvent('apx:locale-changed', { detail: { lang: targetLang } }));
        };

        langChoices.forEach(choice => {
            choice.addEventListener('click', (e) => {
                e.preventDefault();
                const lang = choice.getAttribute('data-apx-lang');
                applyLocale(lang);
            });
        });

        let initialLang = 'id';
        try {
            const saved = localStorage.getItem('apx_locale');
            if (saved && (saved === 'en' || saved === 'id')) {
                initialLang = saved;
            }
        } catch (e) {}

        applyLocale(initialLang);
    };

    initLanguageSwitcher();

    // ==========================================================================
    // 1.1 Apexsions Dual-Theme Engine (Solar & Lunar Radial Wave Transition)
    // ==========================================================================
    const initThemeSwitcher = () => {
        const themeToggles = document.querySelectorAll('.apx-theme-toggle');

        const applyTheme = (theme) => {
            document.documentElement.setAttribute('data-bs-theme', theme);
            if (document.body) {
                document.body.setAttribute('data-bs-theme', theme);
            }
            const schemeMeta = document.querySelector('meta[name="color-scheme"]');
            if (schemeMeta) {
                schemeMeta.setAttribute('content', theme);
            }

            document.querySelectorAll('.apx-theme-icon-dark').forEach(icon => {
                icon.classList.toggle('d-none', theme === 'light');
            });
            document.querySelectorAll('.apx-theme-icon-light').forEach(icon => {
                icon.classList.toggle('d-none', theme === 'dark');
            });
            document.querySelectorAll('.apx-theme-text').forEach(el => {
                el.textContent = theme === 'dark' ? 'Dark Mode' : 'Light Mode';
            });

            try {
                localStorage.setItem('apx_theme', theme);
                document.cookie = `apx_theme=${theme};path=/;max-age=31536000;SameSite=Lax`;
            } catch (e) {}
        };

        const toggleThemeWithAnimation = (e) => {
            if (e) {
                e.preventDefault();
            }
            const current = document.documentElement.getAttribute('data-bs-theme') || 'dark';
            const target = current === 'dark' ? 'light' : 'dark';

            // 1. Micro-Interaction: Button Icon Spin & Spring Scale
            const btn = e ? e.currentTarget : null;
            if (btn) {
                btn.classList.add('apx-theme-spinning');
                setTimeout(() => btn.classList.remove('apx-theme-spinning'), 500);
            }

            // 2. Respect Accessibility: Reduced Motion Check
            const isReducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

            // 3. Fallback for browsers without View Transitions API or when motion is reduced
            if (!document.startViewTransition || isReducedMotion) {
                if (document.body && !isReducedMotion) {
                    document.body.classList.add('apx-theme-transitioning');
                    applyTheme(target);
                    setTimeout(() => document.body.classList.remove('apx-theme-transitioning'), 400);
                } else {
                    applyTheme(target);
                }
                return;
            }

            // 4. View Transitions API: Radial Wave Originating from Click/Button Center
            const rect = btn ? btn.getBoundingClientRect() : { left: window.innerWidth / 2, top: 0, width: 0, height: 0 };
            const x = (e && typeof e.clientX === 'number' && e.clientX > 0) ? e.clientX : (rect.left + rect.width / 2);
            const y = (e && typeof e.clientY === 'number' && e.clientY > 0) ? e.clientY : (rect.top + rect.height / 2);

            const endRadius = Math.hypot(
                Math.max(x, window.innerWidth - x),
                Math.max(y, window.innerHeight - y)
            );

            document.documentElement.style.setProperty('--apx-theme-x', `${x}px`);
            document.documentElement.style.setProperty('--apx-theme-y', `${y}px`);
            document.documentElement.style.setProperty('--apx-theme-radius', `${endRadius}px`);
            document.documentElement.setAttribute('data-theme-transition', 'active');

            const transition = document.startViewTransition(() => {
                applyTheme(target);
            });

            transition.ready.then(() => {
                try {
                    document.documentElement.animate(
                        {
                            clipPath: [
                                `circle(0px at ${x}px ${y}px)`,
                                `circle(${endRadius}px at ${x}px ${y}px)`
                            ]
                        },
                        {
                            duration: 460,
                            easing: 'cubic-bezier(0.16, 1, 0.3, 1)',
                            pseudoElement: '::view-transition-new(root)'
                        }
                    );
                } catch (animErr) {
                    // CSS @keyframes fallback will run automatically if pseudoElement animate fails
                }
            }).catch(() => {});

            transition.finished.finally(() => {
                document.documentElement.removeAttribute('data-theme-transition');
            });
        };

        themeToggles.forEach(btn => {
            btn.addEventListener('click', toggleThemeWithAnimation);
        });

        let currentTheme = 'dark';
        try {
            const saved = localStorage.getItem('apx_theme');
            if (saved === 'dark' || saved === 'light') {
                currentTheme = saved;
            }
        } catch (e) {}

        applyTheme(currentTheme);
    };

    initThemeSwitcher();

    // ==========================================================================
    // 1.2 Password Visibility Toggle with WCAG Accessibility
    // ==========================================================================
    window.togglePasswordVisibility = function(inputId, btn) {
        const input = (inputId && document.getElementById(inputId)) || 
                      (btn && btn.closest('.input-group') ? btn.closest('.input-group').querySelector('input') : null);
        if (!input) return;
        const icon = btn ? btn.querySelector('i') : null;

        if (input.type === 'password') {
            input.type = 'text';
            if (icon) {
                icon.classList.remove('bi-eye');
                icon.classList.add('bi-eye-slash');
            }
            if (btn) {
                btn.setAttribute('aria-label', 'Sembunyikan kata sandi');
                btn.setAttribute('title', 'Sembunyikan kata sandi');
            }
        } else {
            input.type = 'password';
            if (icon) {
                icon.classList.remove('bi-eye-slash');
                icon.classList.add('bi-eye');
            }
            if (btn) {
                btn.setAttribute('aria-label', 'Tampilkan kata sandi');
                btn.setAttribute('title', 'Tampilkan kata sandi');
            }
        }
    };

    const initPasswordToggles = () => {
        document.querySelectorAll('.apx-password-toggle:not([onclick])').forEach(btn => {
            btn.addEventListener('click', (e) => {
                e.preventDefault();
                const group = btn.closest('.input-group');
                const input = group ? group.querySelector('input') : null;
                const inputId = input ? input.id : null;
                window.togglePasswordVisibility(inputId, btn);
            });
        });
    };

    initPasswordToggles();

    // ==========================================================================
    // 1.3 Webstore Expandable Perks
    // ==========================================================================
    const initPerkExpanders = () => {
        document.querySelectorAll('[data-apx-toggle-perks]').forEach(btn => {
            if (btn.dataset.boundPerks) return;
            btn.dataset.boundPerks = 'true';
            const targetId = btn.getAttribute('data-apx-toggle-perks');
            const targetList = targetId ? document.getElementById(targetId) : null;
            if (!targetList || !targetList.querySelector('.apx-perk-extra')) {
                btn.hidden = true;
                return;
            }
            btn.addEventListener('click', (e) => {
                e.preventDefault();
                const isExpanded = targetList.classList.toggle('is-expanded');
                btn.setAttribute('aria-expanded', isExpanded ? 'true' : 'false');
                const icon = btn.querySelector('i');
                const textSpan = btn.querySelector('.apx-toggle-perks-text');
                const currentLang = document.documentElement.getAttribute('lang') || 'id';

                if (isExpanded) {
                    if (icon) icon.className = 'bi bi-chevron-up ms-1';
                    if (textSpan) textSpan.textContent = (currentLang === 'en') ? 'Hide Benefits' : 'Sembunyikan Benefit';
                } else {
                    if (icon) icon.className = 'bi bi-chevron-down ms-1';
                    if (textSpan) textSpan.textContent = (currentLang === 'en') ? 'View All Benefits' : 'Lihat Semua Benefit';
                }
            });
        });
    };

    initPerkExpanders();

    const setLocalizedText = (element, key) => {
        const dictionary = APX_I18N[document.documentElement.lang] ?? APX_I18N.id;
        element.dataset.i18n = key;
        element.textContent = dictionary[key];
    };

    document.querySelectorAll('button[data-apx-copy]').forEach(button => {
        const feedbackId = button.dataset.apxCopyFeedback;
        const feedback = feedbackId ? document.getElementById(feedbackId) : null;
        let resetTimer = null;

        button.addEventListener('click', async () => {
            if (feedback) feedback.textContent = '';
            let ok = true;
            try {
                await navigator.clipboard.writeText(button.dataset.apxCopy);
            } catch {
                try {
                    const ta = document.createElement('textarea');
                    ta.value = button.dataset.apxCopy;
                    ta.style.position = 'fixed';
                    ta.style.opacity = '0';
                    document.body.appendChild(ta);
                    ta.select();
                    ok = document.execCommand('copy');
                    ta.remove();
                } catch {
                    ok = false;
                }
            }

            const key = ok ? 'home_copy_done' : 'home_copy_error';
            if (feedback) setLocalizedText(feedback, key);

            if (ok) {
                const icon = button.querySelector('.bi-copy, .bi-check2');
                const labelEl = button.querySelector('[data-apx-copy-label]');
                const dict = APX_I18N[document.documentElement.lang] ?? APX_I18N.id;

                button.dataset.copied = 'true';
                if (typeof window.apxSpawnCopySparks === 'function') {
                    window.apxSpawnCopySparks(button);
                }
                if (typeof window.apxShowToast === 'function') {
                    window.apxShowToast(dict.home_copy_done || 'Disalin ke papan klip.');
                }
                if (icon) {
                    icon.classList.remove('bi-copy');
                    icon.classList.add('bi-check2');
                }
                if (labelEl) {
                    if (!labelEl.dataset.origKey && labelEl.dataset.i18n) {
                        labelEl.dataset.origKey = labelEl.dataset.i18n;
                    } else if (!labelEl.dataset.origText) {
                        labelEl.dataset.origText = labelEl.textContent;
                    }
                    labelEl.textContent = dict.home_copy_btn_done || 'Tersalin';
                }

                clearTimeout(resetTimer);
                resetTimer = setTimeout(() => {
                    delete button.dataset.copied;
                    if (icon) {
                        icon.classList.remove('bi-check2');
                        icon.classList.add('bi-copy');
                    }
                    if (labelEl) {
                        if (labelEl.dataset.origKey) {
                            const currDict = APX_I18N[document.documentElement.lang] ?? APX_I18N.id;
                            labelEl.textContent = currDict[labelEl.dataset.origKey] || labelEl.textContent;
                        } else if (labelEl.dataset.origText) {
                            labelEl.textContent = labelEl.dataset.origText;
                        }
                    }
                }, 2200);
            }
        });
    });

    // Accessible Tab Groups (3-Kingdom Switcher & 11-Caste Order Tabs)
    const initApxTabGroups = () => {
        document.querySelectorAll('[data-apx-tablist]').forEach(tablist => {
            const tabs = Array.from(tablist.querySelectorAll('[role="tab"]'));
            if (!tabs.length) return;

            const activateTab = (targetTab, focusIt = false) => {
                tabs.forEach(tab => {
                    const isSelected = tab === targetTab;
                    tab.setAttribute('aria-selected', isSelected ? 'true' : 'false');
                    tab.setAttribute('tabindex', isSelected ? '0' : '-1');
                    const panelId = tab.getAttribute('aria-controls');
                    const panel = panelId ? document.getElementById(panelId) : null;
                    if (panel) {
                        panel.hidden = !isSelected;
                    }
                });
                if (focusIt) targetTab.focus();
            };

            tabs.forEach((tab, idx) => {
                tab.addEventListener('click', () => activateTab(tab, false));
                tab.addEventListener('keydown', (e) => {
                    let nextIdx = null;
                    if (e.key === 'ArrowRight') nextIdx = (idx + 1) % tabs.length;
                    else if (e.key === 'ArrowLeft') nextIdx = (idx - 1 + tabs.length) % tabs.length;
                    else if (e.key === 'Home') nextIdx = 0;
                    else if (e.key === 'End') nextIdx = tabs.length - 1;
                    if (nextIdx !== null) {
                        e.preventDefault();
                        activateTab(tabs[nextIdx], true);
                    }
                });
            });
        });
    };
    initApxTabGroups();

    // Caste Showcase Controls (Billing Term Radiogroup & Card/Table View Toggle)
    const initCasteShowcase = () => {
        const root = document.querySelector('[data-apx-caste-root]');
        if (!root) return;

        const termButtons = Array.from(root.querySelectorAll('[data-caste-term-btn]'));
        const viewButtons = Array.from(root.querySelectorAll('[data-caste-view-btn]'));
        const panes = Array.from(root.querySelectorAll('[data-caste-pane]'));

        const getDict = () => {
            const lang = document.documentElement.lang === 'en' ? 'en' : 'id';
            return (typeof APX_I18N !== 'undefined' && APX_I18N[lang]) ? APX_I18N[lang] : {};
        };

        const applyTerm = (term, focusBtn = false) => {
            root.setAttribute('data-caste-term', term);
            const dict = getDict();

            termButtons.forEach(btn => {
                const isSelected = btn.getAttribute('data-caste-term-btn') === term;
                btn.setAttribute('aria-checked', isSelected ? 'true' : 'false');
                btn.setAttribute('tabindex', isSelected ? '0' : '-1');
                if (isSelected && focusBtn) btn.focus();
            });

            const priceAttr = term === '120d' ? 'data-price-120d' : (term === '30d' ? 'data-price-30d' : 'data-price-permanent');
            root.querySelectorAll('[data-caste-price]').forEach(el => {
                const nextPrice = el.getAttribute(priceAttr);
                if (nextPrice) el.textContent = nextPrice;
            });

            const pillKey = `caste_pill_${term}`;
            const subKey = `caste_sub_${term}`;
            const permKey = term === 'permanent' ? 'caste_perm_active' : 'caste_perm_locked';
            const capKey = `caste_tbl_caption_${term}`;

            root.querySelectorAll('[data-caste-term-pill]').forEach(el => {
                el.setAttribute('data-i18n', pillKey);
                if (dict[pillKey]) el.textContent = dict[pillKey];
            });
            root.querySelectorAll('[data-caste-term-sub]').forEach(el => {
                el.setAttribute('data-i18n', subKey);
                if (dict[subKey]) el.textContent = dict[subKey];
            });
            root.querySelectorAll('[data-caste-perm-status]').forEach(el => {
                el.setAttribute('data-i18n', permKey);
                if (dict[permKey]) el.textContent = dict[permKey];
            });
            root.querySelectorAll('[data-caste-table-caption]').forEach(el => {
                el.setAttribute('data-i18n', capKey);
                if (dict[capKey]) el.textContent = dict[capKey];
            });
        };

        const applyView = (view) => {
            root.setAttribute('data-caste-view', view);
            viewButtons.forEach(btn => {
                const isSelected = btn.getAttribute('data-caste-view-btn') === view;
                btn.setAttribute('aria-pressed', isSelected ? 'true' : 'false');
            });
            panes.forEach(pane => {
                pane.hidden = pane.getAttribute('data-caste-pane') !== view;
            });
        };

        termButtons.forEach((btn, idx) => {
            btn.addEventListener('click', () => applyTerm(btn.getAttribute('data-caste-term-btn') || 'permanent', false));
            btn.addEventListener('keydown', (e) => {
                let nextIdx = null;
                if (e.key === 'ArrowRight' || e.key === 'ArrowDown') nextIdx = (idx + 1) % termButtons.length;
                else if (e.key === 'ArrowLeft' || e.key === 'ArrowUp') nextIdx = (idx - 1 + termButtons.length) % termButtons.length;
                else if (e.key === 'Home') nextIdx = 0;
                else if (e.key === 'End') nextIdx = termButtons.length - 1;
                if (nextIdx !== null) {
                    e.preventDefault();
                    applyTerm(termButtons[nextIdx].getAttribute('data-caste-term-btn') || 'permanent', true);
                }
            });
        });

        viewButtons.forEach(btn => {
            btn.addEventListener('click', () => applyView(btn.getAttribute('data-caste-view-btn') || 'cards'));
        });

        applyTerm(root.getAttribute('data-caste-term') || 'permanent', false);
        applyView(root.getAttribute('data-caste-view') || 'cards');
    };
    initCasteShowcase();

    // 2. High-Performance Number Counter Ticker (Odometer Roll)
    const animateCounter = (el, target, duration = 1200) => {
        if (!el) return;
        if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
            el.textContent = target;
            return;
        }
        const rawText = el.textContent.replace(/[^0-9]/g, '');
        const start = parseInt(rawText, 10) || 0;
        if (start === target) {
            el.textContent = target;
            return;
        }
        const startTime = performance.now();
        const step = (currentTime) => {
            const elapsed = currentTime - startTime;
            const progress = Math.min(elapsed / duration, 1);
            // easeOutCubic curve
            const ease = 1 - Math.pow(1 - progress, 3);
            const current = Math.round(start + (target - start) * ease);
            el.textContent = current;
            if (progress < 1) {
                requestAnimationFrame(step);
            } else {
                el.textContent = target;
            }
        };
        requestAnimationFrame(step);
    };

    const initHomeServerStatus = () => {
        const badge = document.getElementById('apxLiveBadge');
        const navCounters = document.querySelectorAll('[data-apx-live-count]');
        const liveDots = document.querySelectorAll('[data-apx-live-dot], #apxLiveDot');
        if (!badge && !navCounters.length) return;

        const version = document.getElementById('apxVersion');
        const playerNumbers = document.getElementById('apxPlayerNumbers');
        const players = document.getElementById('apxOnlinePlayers');

        const requestStatus = async (url) => {
            const response = await fetch(url, { signal: AbortSignal.timeout(6000) });
            if (!response.ok) throw new Error('Server status request failed');
            const status = await response.json();
            if (typeof status?.online !== 'boolean') throw new Error('Invalid server status');
            return status;
        };

        const refresh = async () => {
            let status;
            try {
                status = await requestStatus('/api/apexsions-bridge/status');
            } catch {
                try {
                    const fallback = await requestStatus('https://api.mcstatus.io/v2/status/java/apexsions.com');
                    status = { online: fallback.online, players: fallback.players?.online, version: fallback.version?.name_clean };
                } catch {
                    status = null;
                }
            }

            const state = status === null ? 'unknown' : status.online ? 'online' : 'offline';
            if (badge) setLocalizedText(badge, 'home_status_' + state);
            liveDots.forEach(d => { d.dataset.state = state; });

            const hasCount = state === 'online' && Number.isInteger(status.players);
            if (playerNumbers && players) {
                playerNumbers.hidden = !hasCount;
                players.textContent = hasCount ? status.players : '';
            }
            navCounters.forEach(el => {
                if (hasCount) {
                    el.textContent = String(status.players);
                } else if (state === 'online') {
                    el.textContent = 'ON';
                } else if (state === 'offline') {
                    el.textContent = 'OFF';
                } else {
                    el.textContent = '--';
                }
            });
            if (status?.version && version) version.textContent = status.version;

            setTimeout(refresh, 30000);
        };

        refresh();
    };
    initHomeServerStatus();

    // 6. Interactive Rank Hierarchy Filter Fallback
    const rankPills = document.querySelectorAll('[data-rank-filter]');
    const rankCards = document.querySelectorAll('[data-rank-category]');
    if (rankPills.length > 0 && rankCards.length > 0) {
        rankPills.forEach(pill => {
            pill.addEventListener('click', () => {
                rankPills.forEach(p => {
                    p.classList.remove('active');
                    p.setAttribute('aria-selected', 'false');
                });
                pill.classList.add('active');
                pill.setAttribute('aria-selected', 'true');

                const filter = pill.getAttribute('data-rank-filter');
                rankCards.forEach(card => {
                    if (filter === 'all' || card.getAttribute('data-rank-category') === filter) {
                        card.style.display = '';
                    } else {
                        card.style.display = 'none';
                    }
                });
            });
        });
    }

    // Scroll-aware floating sky navbar on homepage
    const navEl = document.querySelector('.apx-navbar');
    if (navEl && document.body.classList.contains('apx-is-home')) {
        const syncNavScroll = () => {
            navEl.classList.toggle('is-scrolled', window.scrollY > 48);
        };
        syncNavScroll();
        window.addEventListener('scroll', syncNavScroll, { passive: true });
    }

    // Motion Pause Toggle (Voltraz footer pill + R-39 accessibility control)
    const initMotionToggle = () => {
        const toggles = document.querySelectorAll('[data-apx-motion-toggle]');
        if (!toggles.length) return;

        const applyMotion = (paused) => {
            document.body.classList.toggle('apx-no-motion', paused);
            if (window.apxPaladinViewer && window.apxPaladinViewer.animation) {
                window.apxPaladinViewer.animation.paused = paused;
            }
            if (Array.isArray(window.apxSkinViewers)) {
                window.apxSkinViewers.forEach(v => {
                    if (v && v.animation) v.animation.paused = paused;
                });
            }
            toggles.forEach(btn => {
                btn.setAttribute('aria-pressed', paused ? 'true' : 'false');
                const icon = btn.querySelector('i');
                const label = btn.querySelector('[data-motion-label]');
                if (icon) icon.className = paused ? 'bi bi-play-fill' : 'bi bi-pause-fill';
                if (label) {
                    const dict = APX_I18N[document.documentElement.lang] ?? APX_I18N.id;
                    const key = paused ? 'home_motion_off' : 'home_motion_on';
                    label.dataset.i18n = key;
                    label.textContent = dict[key] || (paused ? 'Animasi mati' : 'Animasi aktif');
                }
            });
            try { localStorage.setItem('apx_motion_paused', paused ? '1' : '0'); } catch (e) {}
        };

        let isPaused = false;
        try { isPaused = localStorage.getItem('apx_motion_paused') === '1'; } catch (e) {}
        applyMotion(isPaused);

        toggles.forEach(btn => {
            btn.addEventListener('click', () => {
                applyMotion(!document.body.classList.contains('apx-no-motion'));
            });
        });
    };
    initMotionToggle();

    const prefersReducedMotion = () => (
        document.body.classList.contains('apx-no-motion') ||
        (window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches)
    );

    // 1. Copy-IP Golden Pixel Spark Burst + Global Tactile Toast
    let toastEl = null;
    let toastTimer = null;
    window.apxShowToast = (msg) => {
        if (!toastEl) {
            toastEl = document.createElement('div');
            toastEl.className = 'apx-copy-toast';
            toastEl.setAttribute('role', 'status');
            toastEl.setAttribute('aria-live', 'polite');
            toastEl.innerHTML = '<i class="bi bi-check-circle-fill" aria-hidden="true"></i><span></span>';
            document.body.appendChild(toastEl);
        }
        toastEl.querySelector('span').textContent = msg;
        toastEl.classList.add('is-visible');
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => toastEl.classList.remove('is-visible'), 2200);
    };

    window.apxSpawnCopySparks = (button) => {
        if (prefersReducedMotion() || !button || !button.animate) return;
        const rect = button.getBoundingClientRect();
        const cx = rect.left + rect.width / 2;
        const cy = rect.top + rect.height / 2;
        const colors = ['#F5B841', '#FFE08A', '#4ADE80', '#FFFFFF'];
        for (let i = 0; i < 10; i++) {
            const spark = document.createElement('span');
            const size = 4 + (i % 3) * 2;
            const angle = (Math.PI * 2 * i) / 10 + (Math.random() * 0.4 - 0.2);
            const dist = 34 + Math.random() * 34;
            spark.style.cssText = `position:fixed;left:${cx}px;top:${cy}px;width:${size}px;height:${size}px;background:${colors[i % colors.length]};border-radius:1px;pointer-events:none;z-index:9999;`;
            document.body.appendChild(spark);
            const anim = spark.animate([
                { transform: 'translate(-50%,-50%) scale(1)', opacity: 1 },
                { transform: `translate(calc(-50% + ${Math.cos(angle) * dist}px), calc(-50% + ${Math.sin(angle) * dist - 12}px)) scale(0.4)`, opacity: 0 }
            ], { duration: 480, easing: 'cubic-bezier(0.23, 1, 0.32, 1)', fill: 'forwards' });
            anim.onfinish = () => spark.remove();
        }
    };

    // 2. Interactive 60fps Canvas Golden Ember Field in Hero (Auto-Pauses on Hidden Tab / Motion Off)
    const initHeroEmbers = () => {
        const canvas = document.querySelector('.apx-ember-canvas');
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        if (!ctx) return;

        let w = 0, h = 0, rafId = null;
        const pointer = { x: -999, y: -999 };
        const particles = Array.from({ length: 34 }, () => ({
            x: Math.random(),
            y: Math.random(),
            size: 2.5 + Math.random() * 3.5,
            vy: 0.18 + Math.random() * 0.36,
            phase: Math.random() * Math.PI * 2,
            alpha: 0.28 + Math.random() * 0.52,
        }));

        const resize = () => {
            const rect = canvas.getBoundingClientRect();
            const dpr = Math.min(window.devicePixelRatio || 1, 2);
            w = rect.width;
            h = rect.height;
            canvas.width = Math.max(1, Math.floor(w * dpr));
            canvas.height = Math.max(1, Math.floor(h * dpr));
            ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
        };
        resize();
        window.addEventListener('resize', resize, { passive: true });

        const hero = canvas.closest('.apx-rpg-hero');
        if (hero && window.matchMedia('(hover: hover) and (pointer: fine)').matches) {
            hero.addEventListener('pointermove', (e) => {
                const r = canvas.getBoundingClientRect();
                pointer.x = e.clientX - r.left;
                pointer.y = e.clientY - r.top;
            }, { passive: true });
            hero.addEventListener('pointerleave', () => { pointer.x = -999; pointer.y = -999; }, { passive: true });
        }

        const tick = (t) => {
            if (document.hidden || prefersReducedMotion()) {
                ctx.clearRect(0, 0, w, h);
                rafId = requestAnimationFrame(tick);
                return;
            }
            ctx.clearRect(0, 0, w, h);
            const isLight = document.documentElement.getAttribute('data-bs-theme') === 'light';
            for (const p of particles) {
                p.y -= (p.vy / Math.max(h, 400));
                if (p.y < -0.04) { p.y = 1.04; p.x = Math.random(); }
                let px = p.x * w + Math.sin(t * 0.001 + p.phase) * 14;
                let py = p.y * h;
                const dx = px - pointer.x;
                const dy = py - pointer.y;
                const dist = Math.hypot(dx, dy);
                if (dist > 0 && dist < 110) {
                    const push = (1 - dist / 110) * 16;
                    px += (dx / dist) * push;
                    py += (dy / dist) * push;
                }
                const fade = Math.sin(Math.max(0, Math.min(1, p.y)) * Math.PI);
                ctx.fillStyle = isLight
                    ? `rgba(180, 114, 12, ${(p.alpha * fade * 0.55).toFixed(3)})`
                    : `rgba(245, 184, 65, ${(p.alpha * fade).toFixed(3)})`;
                ctx.fillRect(Math.round(px), Math.round(py), p.size, p.size);
            }
            rafId = requestAnimationFrame(tick);
        };
        rafId = requestAnimationFrame(tick);
    };
    initHeroEmbers();

    // 3. Spring-Damped 3-Layer Mouse Parallax on Hero Trio Diorama (Desktop pointer: fine)
    const initHeroParallax = () => {
        if (!window.matchMedia || !window.matchMedia('(hover: hover) and (pointer: fine)').matches) return;
        const hero = document.querySelector('.apx-rpg-hero');
        const layers = Array.from(document.querySelectorAll('[data-parallax-depth]'));
        if (!hero || !layers.length) return;

        let tx = 0, ty = 0, cx = 0, cy = 0;
        hero.addEventListener('pointermove', (e) => {
            if (prefersReducedMotion()) return;
            const r = hero.getBoundingClientRect();
            tx = ((e.clientX - r.left) / r.width - 0.5) * 2;
            ty = ((e.clientY - r.top) / r.height - 0.5) * 2;
        }, { passive: true });
        hero.addEventListener('pointerleave', () => { tx = 0; ty = 0; }, { passive: true });

        const step = () => {
            if (prefersReducedMotion()) {
                layers.forEach(el => { el.style.transform = ''; });
            } else {
                cx += (tx - cx) * 0.085;
                cy += (ty - cy) * 0.085;
                layers.forEach(el => {
                    const d = parseFloat(el.getAttribute('data-parallax-depth')) || 1;
                    el.style.transform = `translate3d(${(cx * d * 10).toFixed(2)}px, ${(cy * d * 6).toFixed(2)}px, 0)`;
                });
            }
            requestAnimationFrame(step);
        };
        requestAnimationFrame(step);
    };
    initHeroParallax();

    // 4. Kingdom-Adaptive Aura Morph + Clip-Path Curtain + Sliding Tab Indicator
    const initKingdomAura = () => {
        const band = document.getElementById('civilizations');
        if (!band) return;
        const tablist = band.querySelector('[data-apx-tablist="kingdoms"]');
        let slider = null;
        if (tablist) {
            slider = document.createElement('span');
            slider.className = 'apx-tab-slider';
            slider.setAttribute('aria-hidden', 'true');
            tablist.classList.add('has-slider');
            tablist.appendChild(slider);
        }

        const positionSlider = (tabEl) => {
            if (!slider || !tabEl || !tablist) return;
            const listRect = tablist.getBoundingClientRect();
            const tabRect = tabEl.getBoundingClientRect();
            if (tabRect.width <= 0 || listRect.width <= 0) return;
            const x = tabRect.left - listRect.left;
            const y = tabRect.bottom - listRect.bottom;
            slider.style.width = `${tabRect.width}px`;
            slider.style.transform = `translate3d(${x.toFixed(1)}px, ${y.toFixed(1)}px, 0)`;
        };

        const activeInit = band.querySelector('[data-kingdom][aria-selected="true"]');
        if (activeInit) requestAnimationFrame(() => positionSlider(activeInit));
        window.addEventListener('resize', () => {
            const curr = band.querySelector('[data-kingdom][aria-selected="true"]');
            if (curr) positionSlider(curr);
        }, { passive: true });

        band.querySelectorAll('[data-kingdom]').forEach(tab => {
            tab.addEventListener('click', () => {
                const k = tab.getAttribute('data-kingdom');
                if (k) {
                    band.setAttribute('data-active-kingdom', k);
                    if (typeof window.apxSetRealmFaction === 'function') {
                        window.apxSetRealmFaction(k);
                    }
                }
                positionSlider(tab);
                const panelId = tab.getAttribute('aria-controls');
                const panel = panelId ? document.getElementById(panelId) : null;
                if (panel && !prefersReducedMotion()) {
                    const img = panel.querySelector('.apx-kingdom-visual img');
                    if (img && img.animate) {
                        img.animate([
                            { clipPath: 'inset(0 0 18% 0)', transform: 'scale(1.04)', opacity: 0.7 },
                            { clipPath: 'inset(0 0 0 0)', transform: 'scale(1)', opacity: 1 }
                        ], { duration: 360, easing: 'cubic-bezier(0.23, 1, 0.32, 1)' });
                    }
                }
            });
        });
    };
    initKingdomAura();

    // 4b. Faction-Adaptive Canvas Particles in #civilizations (Zenithar / Solterra / Sylvamoor)
    const initRealmParticles = () => {
        const canvas = document.querySelector('.apx-realm-particles');
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        if (!ctx) return;

        let w = 0, h = 0;
        let faction = (document.getElementById('civilizations')?.getAttribute('data-active-kingdom')) || 'zenithar';
        window.apxSetRealmFaction = (k) => { faction = k || 'zenithar'; };

        const dots = Array.from({ length: 30 }, () => ({
            x: Math.random(),
            y: Math.random(),
            size: 2.5 + Math.random() * 3,
            speed: 0.14 + Math.random() * 0.28,
            phase: Math.random() * Math.PI * 2,
            alpha: 0.26 + Math.random() * 0.48,
        }));

        const resize = () => {
            const r = canvas.getBoundingClientRect();
            const dpr = Math.min(window.devicePixelRatio || 1, 2);
            w = r.width;
            h = r.height;
            canvas.width = Math.max(1, Math.floor(w * dpr));
            canvas.height = Math.max(1, Math.floor(h * dpr));
            ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
        };
        resize();
        window.addEventListener('resize', resize, { passive: true });

        const tick = (t) => {
            if (document.hidden || prefersReducedMotion()) {
                ctx.clearRect(0, 0, w, h);
                requestAnimationFrame(tick);
                return;
            }
            ctx.clearRect(0, 0, w, h);
            for (const d of dots) {
                if (faction === 'solterra') {
                    // Volcanic forge embers rising upward
                    d.y -= (d.speed * 1.35) / Math.max(h, 420);
                    if (d.y < -0.04) { d.y = 1.04; d.x = Math.random(); }
                    const px = d.x * w + Math.sin(t * 0.002 + d.phase) * 16;
                    const py = d.y * h;
                    const fade = Math.sin(Math.max(0, Math.min(1, d.y)) * Math.PI);
                    ctx.fillStyle = `rgba(251, 146, 60, ${(d.alpha * fade).toFixed(3)})`;
                    ctx.fillRect(Math.round(px), Math.round(py), d.size, d.size);
                } else if (faction === 'sylvamoor') {
                    // Forest canopy fireflies gently orbiting
                    const px = (d.x * w + Math.sin(t * 0.0008 + d.phase) * 26 + w) % Math.max(w, 1);
                    const py = (d.y * h + Math.cos(t * 0.001 + d.phase * 1.4) * 18 + h) % Math.max(h, 1);
                    const pulse = 0.4 + 0.6 * (0.5 + 0.5 * Math.sin(t * 0.003 + d.phase));
                    ctx.fillStyle = `rgba(74, 222, 128, ${(d.alpha * pulse).toFixed(3)})`;
                    ctx.fillRect(Math.round(px), Math.round(py), d.size + 1, d.size + 1);
                } else {
                    // Zenithar celestial sapphire-gold snow/starlight drifting down
                    d.y += (d.speed * 0.85) / Math.max(h, 420);
                    if (d.y > 1.04) { d.y = -0.04; d.x = Math.random(); }
                    const px = d.x * w + Math.sin(t * 0.0009 + d.phase) * 14;
                    const py = d.y * h;
                    const fade = Math.sin(Math.max(0, Math.min(1, d.y)) * Math.PI);
                    const isGold = d.phase > Math.PI;
                    ctx.fillStyle = isGold
                        ? `rgba(245, 184, 65, ${(d.alpha * fade * 0.85).toFixed(3)})`
                        : `rgba(147, 197, 253, ${(d.alpha * fade).toFixed(3)})`;
                    ctx.fillRect(Math.round(px), Math.round(py), d.size, d.size);
                }
            }
            requestAnimationFrame(tick);
        };
        requestAnimationFrame(tick);
    };
    initRealmParticles();

    // 4c. Real-Time Interactive WebGL 3D Minecraft Paladin (skinview3d + Instant Fallback)
    const initWebGLPaladin = () => {
        const canvas = document.querySelector('.apx-webgl-paladin');
        if (!canvas || typeof window.skinview3d === 'undefined') return;
        const box = canvas.closest('.apx-trio-center-box');
        const skinUrl = canvas.getAttribute('data-skin-url');
        if (!box || !skinUrl) return;

        try {
            const rect = canvas.getBoundingClientRect();
            const width = Math.max(180, Math.round(rect.width || 280));
            const height = Math.max(260, Math.round(rect.height || 400));
            const viewer = new window.skinview3d.SkinViewer({
                canvas,
                width,
                height,
                skin: skinUrl,
                zoom: 0.88,
                fov: 38,
                preserveDrawingBuffer: true
            });

            viewer.background = null;
            viewer.controls.enableZoom = false;
            viewer.controls.enablePan = false;
            viewer.controls.enableRotate = true;
            viewer.controls.enableDamping = true;
            viewer.controls.dampingFactor = 0.08;
            // Lock vertical polar angle so user can smoothly inspect horizontally without ever flipping upside down
            viewer.controls.minPolarAngle = Math.PI * 0.43;
            viewer.controls.maxPolarAngle = Math.PI * 0.55;
            viewer.autoRotate = false;

            const hero = canvas.closest('.apx-rpg-hero');
            const pointerLook = { targetY: 0, targetX: 0, curY: 0, curX: 0, active: false };
            if (hero && window.matchMedia('(hover: hover) and (pointer: fine)').matches) {
                hero.addEventListener('pointermove', (e) => {
                    if (prefersReducedMotion()) return;
                    const r = hero.getBoundingClientRect();
                    pointerLook.targetY = ((e.clientX - r.left) / r.width - 0.64) * 0.62;
                    pointerLook.targetX = ((e.clientY - r.top) / r.height - 0.45) * 0.28;
                    pointerLook.active = true;
                }, { passive: true });
                hero.addEventListener('pointerleave', () => {
                    pointerLook.targetY = 0;
                    pointerLook.targetX = 0;
                    pointerLook.active = false;
                }, { passive: true });
            }

            let isUserDragging = false;
            let resumeAutoAt = 0;
            viewer.controls.addEventListener('start', () => { isUserDragging = true; });
            viewer.controls.addEventListener('end', () => {
                isUserDragging = false;
                resumeAutoAt = performance.now() + 1800;
            });

            const smoothstep = (e0, e1, x) => {
                const v = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
                return v * v * (3 - 2 * v);
            };
            const lerp = (a, b, k) => a + (b - a) * k;

            // Custom 4-Phase Automatic Choreographed Hero Animation (Guard -> Stride & Pan -> Royal Wave -> Settle)
            class ApexsionsHeroAnimation extends window.skinview3d.PlayerAnimation {
                animate(player) {
                    const skin = player.skin;
                    if (!skin) return;
                    const t = this.progress;
                    const cycle = t % 14;

                    // Phase weights with smooth overlapping transitions (zero robotic jumps)
                    const strideW = smoothstep(4.2, 5.0, cycle) * (1 - smoothstep(8.4, 9.2, cycle));
                    const waveW = smoothstep(9.1, 9.8, cycle) * (1 - smoothstep(11.6, 12.4, cycle));
                    const guardW = Math.max(0, 1 - strideW - waveW);

                    // 1. Subtle breathing & stride step bob
                    const breath = Math.sin(t * 2.3) * 0.35;
                    const stepBob = Math.abs(Math.sin(t * 6.0)) * 0.55 * strideW;
                    player.position.y = breath * (1 - strideW * 0.4) + stepBob;

                    // 2. Legs (heroic planted stance -> rhythmic patrol march)
                    const legSwing = Math.sin(t * 6.0) * 0.62 * strideW;
                    skin.leftLeg.rotation.x = lerp(skin.leftLeg.rotation.x, legSwing + 0.05 * guardW, 0.16);
                    skin.rightLeg.rotation.x = lerp(skin.rightLeg.rotation.x, -legSwing - 0.05 * guardW, 0.16);
                    skin.leftLeg.rotation.z = lerp(skin.leftLeg.rotation.z, 0.03 * guardW, 0.14);
                    skin.rightLeg.rotation.z = lerp(skin.rightLeg.rotation.z, -0.03 * guardW, 0.14);

                    // 3. Left arm (guard balance -> patrol counter-swing)
                    const leftArmX = (-Math.sin(t * 6.0) * 0.54) * strideW + (0.14 + Math.sin(t * 2.3) * 0.04) * guardW + 0.1 * waveW;
                    const leftArmZ = 0.09 + Math.cos(t * 2.3) * 0.035;
                    skin.leftArm.rotation.x = lerp(skin.leftArm.rotation.x, leftArmX, 0.16);
                    skin.leftArm.rotation.z = lerp(skin.leftArm.rotation.z, leftArmZ, 0.16);

                    // 4. Right arm (heroic guard salute -> patrol swing -> warm wave greeting!)
                    const guardArmX = -0.34 + Math.sin(t * 2.3 + 0.6) * 0.05;
                    const strideArmX = Math.sin(t * 6.0) * 0.54;
                    const waveArmX = -2.42;
                    const rightArmX = guardArmX * guardW + strideArmX * strideW + waveArmX * waveW;
                    const rightArmZ = (-0.10 - Math.cos(t * 2.3) * 0.03) * (1 - waveW) + (-0.26 + Math.sin(t * 10.5) * 0.34) * waveW;
                    skin.rightArm.rotation.x = lerp(skin.rightArm.rotation.x, rightArmX, 0.18);
                    skin.rightArm.rotation.z = lerp(skin.rightArm.rotation.z, rightArmZ, 0.18);

                    // 5. Torso counter-twist + automatic gentle showcase yaw (pauses while user drags)
                    skin.body.rotation.y = lerp(skin.body.rotation.y, Math.sin(t * 6.0) * 0.08 * strideW, 0.15);
                    if (!isUserDragging && performance.now() > resumeAutoAt) {
                        const targetYaw = 0.22 + Math.sin(t * 0.45) * 0.34 * (1 - waveW * 0.7);
                        player.rotation.y = lerp(player.rotation.y, targetYaw, 0.035);
                    }

                    // 6. Head tracking (cursor look blended with friendly wave tilt & horizon scan)
                    const autoHeadY = Math.sin(t * 0.85) * 0.22 * (1 - waveW);
                    const autoHeadX = -0.04 + Math.sin(t * 1.4) * 0.05;
                    const wantHeadY = pointerLook.active ? pointerLook.targetY : autoHeadY;
                    const wantHeadX = pointerLook.active ? pointerLook.targetX : autoHeadX;
                    pointerLook.curY = lerp(pointerLook.curY, wantHeadY, 0.1);
                    pointerLook.curX = lerp(pointerLook.curX, wantHeadX, 0.1);
                    skin.head.rotation.y = pointerLook.curY;
                    skin.head.rotation.x = pointerLook.curX;
                    skin.head.rotation.z = lerp(skin.head.rotation.z, 0.11 * waveW, 0.14);

                    if (player.cape) {
                        player.cape.rotation.x = 0.16 + Math.sin(t * 2.5) * 0.04 + 0.18 * strideW;
                    }
                }
            }

            const heroAnim = new ApexsionsHeroAnimation();
            viewer.animation = heroAnim;
            viewer.animation.paused = prefersReducedMotion();
            window.apxPaladinViewer = viewer;

            // Show WebGL cleanly after skin loads; keep crisp WebP fallback if anything errors
            Promise.resolve(viewer.loadSkin(skinUrl, { model: 'classic' })).then(() => {
                viewer.render();
                requestAnimationFrame(() => {
                    box.classList.add('is-webgl-live');
                });
            }).catch(() => {});

            window.addEventListener('resize', () => {
                const r = canvas.getBoundingClientRect();
                if (r.width > 0 && r.height > 0) {
                    viewer.setSize(Math.round(r.width), Math.round(r.height));
                }
            }, { passive: true });
        } catch (err) {
            // Leave static WebP fallback visible seamlessly if WebGL unavailable
        }
    };
    initWebGLPaladin();

    // 4d. Sliding Golden Indicator on Desktop Navbar
    const initNavbarSlider = () => {
        if (!window.matchMedia || !window.matchMedia('(hover: hover) and (pointer: fine)').matches) return;
        const navList = document.querySelector('.apx-nav-links');
        if (!navList) return;
        const items = Array.from(navList.querySelectorAll('.apx-nav-item-link'));
        if (!items.length) return;

        const bar = document.createElement('span');
        bar.className = 'apx-nav-slider';
        bar.setAttribute('aria-hidden', 'true');
        navList.appendChild(bar);

        const moveTo = (el) => {
            if (!el) { bar.style.opacity = '0'; return; }
            const lr = navList.getBoundingClientRect();
            const er = el.getBoundingClientRect();
            if (er.width <= 0) return;
            bar.style.width = `${er.width}px`;
            bar.style.transform = `translate3d(${(er.left - lr.left).toFixed(1)}px, 0, 0)`;
            bar.style.opacity = '1';
        };

        const activeLink = navList.querySelector('.apx-nav-item-link.active');
        if (activeLink) requestAnimationFrame(() => moveTo(activeLink));
        items.forEach(item => item.addEventListener('pointerenter', () => moveTo(item)));
        navList.addEventListener('pointerleave', () => moveTo(activeLink || null));
    };
    initNavbarSlider();

    // 4e. Cursor Spotlight on 11-Caste Cards + Scroll Parallax on 2-Layer Mountain Peaks
    const initCasteSpotlight = () => {
        if (!window.matchMedia || !window.matchMedia('(hover: hover) and (pointer: fine)').matches) return;
        document.querySelectorAll('.apx-caste-featured, .apx-caste-card, .apx-caste-staff-card, .apx-caste-citizen-card').forEach(card => {
            card.addEventListener('pointermove', (e) => {
                if (prefersReducedMotion()) return;
                const r = card.getBoundingClientRect();
                card.style.setProperty('--cx', `${(e.clientX - r.left).toFixed(1)}px`);
                card.style.setProperty('--cy', `${(e.clientY - r.top).toFixed(1)}px`);
            }, { passive: true });
        });
    };
    initCasteSpotlight();

    const initPeakScrollParallax = () => {
        const peaks = Array.from(document.querySelectorAll('[data-scroll-peak]'));
        if (!peaks.length) return;
        let ticking = false;
        const update = () => {
            ticking = false;
            if (prefersReducedMotion()) {
                peaks.forEach(el => { el.style.transform = ''; });
                return;
            }
            const vh = window.innerHeight || 800;
            peaks.forEach(el => {
                const r = el.getBoundingClientRect();
                if (r.bottom < -100 || r.top > vh + 100) return;
                const progress = (r.top + r.height / 2 - vh / 2) / vh;
                const shift = progress * (parseFloat(el.getAttribute('data-scroll-peak')) || 22);
                el.style.transform = `translate3d(${shift.toFixed(1)}px, ${(Math.abs(shift) * 0.16).toFixed(1)}px, 0)`;
            });
        };
        window.addEventListener('scroll', () => {
            if (!ticking) { ticking = true; requestAnimationFrame(update); }
        }, { passive: true });
        update();
    };
    initPeakScrollParallax();

    // Footer 3-Kingdom Jump Cards -> auto-activate clicked kingdom tab on home
    document.querySelectorAll('[data-apx-jump-kingdom]').forEach(link => {
        link.addEventListener('click', () => {
            const k = link.getAttribute('data-apx-jump-kingdom');
            const tab = k ? document.getElementById(`tab-${k}`) : null;
            if (tab) tab.click();
        });
    });

    // Interactive Rules Codex (Live Search, Category & Severity Filters, Direct Share Anchor)
    const initRulesCodex = () => {
        const root = document.querySelector('[data-apx-rules-codex]');
        if (!root) return;
        const searchInput = document.getElementById('apxRulesSearch');
        const catBtns = Array.from(root.querySelectorAll('[data-rule-cat]'));
        const sevBtns = Array.from(root.querySelectorAll('[data-rule-sev]'));
        const groups = Array.from(root.querySelectorAll('[data-rule-group]'));
        const cards = Array.from(root.querySelectorAll('[data-rule-item]'));
        const statusEl = document.getElementById('apxRulesStatus');
        const emptyEl = document.getElementById('apxRulesEmpty');
        const resetTop = document.getElementById('apxRulesResetTop');
        const resetBtn = document.getElementById('apxRulesResetBtn');

        let activeCat = 'all';
        let activeSev = 'all';

        const applyFilters = () => {
            const q = (searchInput ? searchInput.value : '').trim().toLowerCase();
            let visible = 0;

            cards.forEach(card => {
                const matchCat = activeCat === 'all' || card.dataset.cat === activeCat;
                const matchSev = activeSev === 'all' || card.dataset.sev === activeSev;
                const hay = (card.dataset.search || '') + ' ' + card.textContent.toLowerCase();
                const matchQ = !q || hay.includes(q);
                const show = matchCat && matchSev && matchQ;
                card.hidden = !show;
                if (show) visible++;
            });

            groups.forEach(grp => {
                const hasVisible = Array.from(grp.querySelectorAll('[data-rule-item]')).some(c => !c.hidden);
                grp.hidden = !hasVisible;
            });

            if (statusEl) {
                const isEn = document.documentElement.lang === 'en';
                statusEl.innerHTML = isEn
                    ? `Showing <strong>${visible}</strong> of ${cards.length} rules`
                    : `Menampilkan <strong>${visible}</strong> dari ${cards.length} pasal`;
            }
            if (emptyEl) emptyEl.hidden = visible > 0;
            const hasActiveFilter = activeCat !== 'all' || activeSev !== 'all' || q.length > 0;
            if (resetTop) resetTop.hidden = !hasActiveFilter;
        };

        const resetAll = () => {
            activeCat = 'all';
            activeSev = 'all';
            if (searchInput) searchInput.value = '';
            catBtns.forEach(b => {
                const on = b.dataset.ruleCat === 'all';
                b.classList.toggle('is-active', on);
                b.setAttribute('aria-pressed', on ? 'true' : 'false');
            });
            sevBtns.forEach(b => {
                const on = b.dataset.ruleSev === 'all';
                b.classList.toggle('is-active', on);
                b.setAttribute('aria-pressed', on ? 'true' : 'false');
            });
            applyFilters();
        };

        catBtns.forEach(btn => {
            btn.addEventListener('click', () => {
                activeCat = btn.dataset.ruleCat || 'all';
                catBtns.forEach(b => {
                    const on = b === btn;
                    b.classList.toggle('is-active', on);
                    b.setAttribute('aria-pressed', on ? 'true' : 'false');
                });
                applyFilters();
            });
        });

        sevBtns.forEach(btn => {
            btn.addEventListener('click', () => {
                activeSev = btn.dataset.ruleSev || 'all';
                sevBtns.forEach(b => {
                    const on = b === btn;
                    b.classList.toggle('is-active', on);
                    b.setAttribute('aria-pressed', on ? 'true' : 'false');
                });
                applyFilters();
            });
        });

        if (searchInput) searchInput.addEventListener('input', applyFilters);
        if (resetTop) resetTop.addEventListener('click', resetAll);
        if (resetBtn) resetBtn.addEventListener('click', resetAll);

        // Copy direct rule link (#rule-2-1) with checkmark feedback
        root.querySelectorAll('[data-apx-share-rule]').forEach(btn => {
            btn.addEventListener('click', async () => {
                const slug = btn.getAttribute('data-apx-share-rule');
                const url = `${window.location.origin}${window.location.pathname}#${slug}`;
                try { await navigator.clipboard.writeText(url); } catch {}
                if (window.history && window.history.replaceState) {
                    window.history.replaceState(null, '', `#${slug}`);
                }
                const icon = btn.querySelector('i');
                btn.dataset.copied = 'true';
                if (icon) icon.className = 'bi bi-check2';
                if (typeof window.apxShowToast === 'function') {
                    const isEn = document.documentElement.lang === 'en';
                    window.apxShowToast(isEn ? 'Rule link copied.' : 'Tautan pasal disalin.');
                }
                setTimeout(() => {
                    delete btn.dataset.copied;
                    if (icon) icon.className = 'bi bi-link-45deg';
                }, 1800);
            });
        });

        // Highlight rule when opened directly via #rule-x-y hash
        const hashId = window.location.hash ? window.location.hash.slice(1) : '';
        if (hashId) {
            const target = document.getElementById(hashId);
            if (target && target.classList.contains('apx-rule-card')) {
                target.classList.add('is-highlighted');
                const details = target.querySelector('details');
                if (details) details.open = true;
                setTimeout(() => target.classList.remove('is-highlighted'), 3500);
            }
        }
    };
    initRulesCodex();

    // 4f. Interactive 3D Profile & Public Character Skin Viewer (Locked Polar Angle + Graceful Fallback)
    const initProfileSkinViewers = () => {
        document.querySelectorAll('.apx-skin-fallback[data-fallback-src]').forEach(img => {
            img.addEventListener('error', () => {
                const fb = img.getAttribute('data-fallback-src');
                if (fb && img.src !== fb) {
                    img.src = fb;
                }
            }, { once: true });
        });

        const stages = document.querySelectorAll('[data-apx-skin-stage]');
        if (!stages.length || typeof window.skinview3d === 'undefined') return;
        window.apxSkinViewers = window.apxSkinViewers || [];

        const lerp = (a, b, k) => a + (b - a) * k;
        const smoothstep = (e0, e1, x) => {
            const v = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
            return v * v * (3 - 2 * v);
        };

        stages.forEach(stage => {
            const canvas = stage.querySelector('.apx-skin-canvas[data-skin-url]');
            if (!canvas) return;
            const skinUrl = canvas.getAttribute('data-skin-url');
            if (!skinUrl) return;

            try {
                const rect = stage.getBoundingClientRect();
                const width = Math.max(200, Math.round(rect.width || 240));
                const height = Math.max(240, Math.round(rect.height || 270));
                const viewer = new window.skinview3d.SkinViewer({
                    canvas,
                    width,
                    height,
                    zoom: 0.86,
                    fov: 38,
                    preserveDrawingBuffer: true
                });

                viewer.background = null;
                viewer.controls.enableZoom = false;
                viewer.controls.enablePan = false;
                viewer.controls.enableRotate = true;
                viewer.controls.enableDamping = true;
                viewer.controls.dampingFactor = 0.08;
                viewer.controls.minPolarAngle = Math.PI * 0.43;
                viewer.controls.maxPolarAngle = Math.PI * 0.55;
                viewer.autoRotate = false;

                let isDragging = false;
                let resumeAt = 0;
                viewer.controls.addEventListener('start', () => { isDragging = true; });
                viewer.controls.addEventListener('end', () => {
                    isDragging = false;
                    resumeAt = performance.now() + 1800;
                });

                class ApexsionsProfileAnimation extends window.skinview3d.PlayerAnimation {
                    animate(player) {
                        const skin = player.skin;
                        if (!skin) return;
                        const t = this.progress;
                        const cycle = t % 12;
                        const waveW = smoothstep(7.5, 8.2, cycle) * (1 - smoothstep(10.0, 10.7, cycle));

                        player.position.y = Math.sin(t * 2.1) * 0.3;
                        skin.leftArm.rotation.x = lerp(skin.leftArm.rotation.x, 0.1 + Math.sin(t * 2.1) * 0.04, 0.14);
                        skin.leftArm.rotation.z = 0.08 + Math.cos(t * 2.1) * 0.03;

                        const rightArmX = (-0.22 + Math.sin(t * 2.1 + 0.5) * 0.05) * (1 - waveW) + (-2.35) * waveW;
                        const rightArmZ = (-0.09 - Math.cos(t * 2.1) * 0.03) * (1 - waveW) + (-0.25 + Math.sin(t * 10.0) * 0.3) * waveW;
                        skin.rightArm.rotation.x = lerp(skin.rightArm.rotation.x, rightArmX, 0.16);
                        skin.rightArm.rotation.z = lerp(skin.rightArm.rotation.z, rightArmZ, 0.16);

                        skin.head.rotation.y = Math.sin(t * 0.75) * 0.2 * (1 - waveW * 0.6);
                        skin.head.rotation.x = -0.03 + Math.sin(t * 1.2) * 0.04;
                        skin.head.rotation.z = lerp(skin.head.rotation.z, 0.09 * waveW, 0.14);

                        if (!isDragging && performance.now() > resumeAt) {
                            player.rotation.y = lerp(player.rotation.y, 0.25 + Math.sin(t * 0.4) * 0.3, 0.03);
                        }
                    }
                }

                viewer.animation = new ApexsionsProfileAnimation();
                viewer.animation.paused = prefersReducedMotion();
                window.apxSkinViewers.push(viewer);

                const skinName = (canvas.getAttribute('data-skin-name') || '').replace(/^[.*]+/, '');
                const skinFallbacks = [skinUrl];
                if (skinName) {
                    skinFallbacks.push(`https://minotar.net/skin/${encodeURIComponent(skinName)}`);
                }
                skinFallbacks.push('https://mc-heads.net/skin/MHF_Steve');

                const tryLoadSkin = async (urls) => {
                    for (const url of urls) {
                        if (!url) continue;
                        try {
                            await Promise.resolve(viewer.loadSkin(url));
                            viewer.render();
                            requestAnimationFrame(() => stage.classList.add('is-webgl-live'));
                            return;
                        } catch {
                            // Try next CORS-safe skin source
                        }
                    }
                };
                tryLoadSkin(skinFallbacks);

                window.addEventListener('resize', () => {
                    const r = stage.getBoundingClientRect();
                    if (r.width > 0 && r.height > 0) {
                        viewer.setSize(Math.round(r.width), Math.round(r.height));
                    }
                }, { passive: true });
            } catch (err) {
                // Keep crisp static body PNG fallback seamlessly visible
            }
        });
    };
    initProfileSkinViewers();

    // 4g. Native <dialog> Modals + Cross-Browser Light-Dismiss Fallback
    const initNativeDialogs = () => {
        document.querySelectorAll('[data-apx-dialog-open]').forEach(btn => {
            btn.addEventListener('click', () => {
                const id = btn.getAttribute('data-apx-dialog-open');
                const dlg = id ? document.getElementById(id) : null;
                if (dlg && typeof dlg.showModal === 'function' && !dlg.open) {
                    dlg.showModal();
                }
            });
        });

        document.querySelectorAll('[data-apx-dialog-close]').forEach(btn => {
            btn.addEventListener('click', () => {
                const dlg = btn.closest('dialog');
                if (dlg && dlg.open) dlg.close();
            });
        });

        // Dynamic unlink dialog on /link
        const linkDialog = document.getElementById('apxLinkUnlinkDialog');
        const linkForm = document.getElementById('apxLinkUnlinkForm');
        const linkTarget = document.getElementById('apxLinkUnlinkTarget');
        if (linkDialog && linkForm && linkTarget) {
            document.querySelectorAll('[data-apx-unlink-open]').forEach(btn => {
                btn.addEventListener('click', () => {
                    linkForm.setAttribute('action', btn.getAttribute('data-unlink-action') || '#');
                    linkTarget.textContent = btn.getAttribute('data-unlink-name') || '-';
                    if (!linkDialog.open && typeof linkDialog.showModal === 'function') {
                        linkDialog.showModal();
                    }
                });
            });
        }

        // Auto-open dialogs flagged by server validation errors
        document.querySelectorAll('dialog[data-apx-auto-open="true"]').forEach(dlg => {
            if (!dlg.open && typeof dlg.showModal === 'function') {
                dlg.showModal();
            }
        });

        // Progressive fallback for browsers lacking native closedby="any"
        if (typeof HTMLDialogElement !== 'undefined' && !('closedBy' in HTMLDialogElement.prototype)) {
            const isOutside = (e, dialog) => {
                const r = dialog.getBoundingClientRect();
                return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
            };
            document.querySelectorAll('dialog[closedby="any"]').forEach(dialog => {
                let pressedOutside = false;
                dialog.addEventListener('pointerdown', (e) => { pressedOutside = isOutside(e, dialog); });
                dialog.addEventListener('pointerup', (e) => {
                    if (pressedOutside && isOutside(e, dialog) && dialog.open) dialog.close();
                });
            });
        }
    };
    initNativeDialogs();

    // 4h. Accessible Password Visibility Toggles + Post-Interaction ARIA Validation Sync
    const initProfileForms = () => {
        document.querySelectorAll('[data-apx-pw-toggle]').forEach(btn => {
            btn.addEventListener('click', () => {
                const targetId = btn.getAttribute('data-apx-pw-toggle');
                const input = targetId ? document.getElementById(targetId) : null;
                if (!input) return;
                const showing = input.type === 'text';
                input.type = showing ? 'password' : 'text';
                btn.setAttribute('aria-pressed', showing ? 'false' : 'true');
                const isEn = document.documentElement.lang === 'en';
                btn.setAttribute('aria-label', showing
                    ? (isEn ? 'Show password' : 'Tampilkan password')
                    : (isEn ? 'Hide password' : 'Sembunyikan password'));
                const icon = btn.querySelector('i');
                if (icon) icon.className = showing ? 'bi bi-eye' : 'bi bi-eye-slash';
            });
        });

        // Edition hint helper on /link
        const linkForm = document.querySelector('[data-apx-link-form]');
        if (linkForm) {
            const userInput = linkForm.querySelector('#usernameInput');
            linkForm.querySelectorAll('input[name="edition"]').forEach(radio => {
                radio.addEventListener('change', () => {
                    if (!userInput) return;
                    const isEn = document.documentElement.lang === 'en';
                    userInput.placeholder = radio.value === 'BEDROCK'
                        ? (isEn ? 'Example: .Steve or Steve' : 'Contoh: .Steve atau Steve')
                        : (isEn ? 'Example: Steve' : 'Contoh: Steve');
                });
            });
        }

        // Sync aria-invalid after blur/submit (avoid premature red errors while typing)
        document.querySelectorAll('[data-apx-validate-form]').forEach(form => {
            const syncField = (el) => {
                if (!el.matches || !el.matches('input, select, textarea')) return;
                const invalid = el.matches(':user-invalid') || el.classList.contains('is-invalid');
                el.setAttribute('aria-invalid', invalid ? 'true' : 'false');
            };
            form.addEventListener('blur', (e) => syncField(e.target), true);
            form.addEventListener('input', (e) => {
                if (e.target.classList) e.target.classList.remove('is-invalid');
                syncField(e.target);
            });
            form.addEventListener('invalid', (e) => {
                e.target.setAttribute('aria-invalid', 'true');
            }, true);
        });
    };
    initProfileForms();

    // 4i. Live Countdowns (Daily Reward HH:MM:SS + Link PIN MM:SS)
    const initProfileCountdowns = () => {
        const dailyEl = document.getElementById('dailyRewardCountdown');
        if (dailyEl) {
            let secs = parseInt(dailyEl.getAttribute('data-seconds'), 10) || 0;
            const fmtHMS = (n) => {
                if (n <= 0) return '00:00:00';
                const h = Math.floor(n / 3600);
                const m = Math.floor((n % 3600) / 60);
                const s = n % 60;
                return [h, m, s].map(v => String(v).padStart(2, '0')).join(':');
            };
            if (secs > 0) {
                const timer = setInterval(() => {
                    secs--;
                    if (secs <= 0) {
                        clearInterval(timer);
                        dailyEl.textContent = '00:00:00';
                        setTimeout(() => window.location.reload(), 1000);
                    } else {
                        dailyEl.textContent = fmtHMS(secs);
                    }
                }, 1000);
            }
        }

        const pinWrap = document.getElementById('apxPinCountdown');
        if (pinWrap) {
            const span = pinWrap.querySelector('span');
            let secs = parseInt(pinWrap.getAttribute('data-seconds'), 10) || 0;
            if (span && secs > 0) {
                const timer = setInterval(() => {
                    secs--;
                    if (secs <= 0) {
                        clearInterval(timer);
                        span.textContent = '00:00';
                    } else {
                        const m = Math.floor(secs / 60);
                        const s = secs % 60;
                        span.textContent = `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
                    }
                }, 1000);
            }
        }
    };
    initProfileCountdowns();

    // 5. Tactile 3D Perspective Tilt + Specular Glare on Gallery Tiles (Desktop only)
    const initCardTilt = () => {
        if (!window.matchMedia || !window.matchMedia('(hover: hover) and (pointer: fine)').matches) return;
        document.querySelectorAll('.apx-tilt-card').forEach(card => {
            card.addEventListener('pointermove', (e) => {
                if (prefersReducedMotion()) return;
                const r = card.getBoundingClientRect();
                const px = (e.clientX - r.left) / r.width;
                const py = (e.clientY - r.top) / r.height;
                const rx = (0.5 - py) * 7;
                const ry = (px - 0.5) * 7;
                card.style.setProperty('--gx', `${(px * 100).toFixed(1)}%`);
                card.style.setProperty('--gy', `${(py * 100).toFixed(1)}%`);
                card.style.transform = `perspective(760px) rotateX(${rx.toFixed(2)}deg) rotateY(${ry.toFixed(2)}deg) translateY(-4px)`;
            }, { passive: true });
            card.addEventListener('pointerleave', () => {
                card.style.transform = '';
            }, { passive: true });
        });
    };
    initCardTilt();

    // 6. Choreographed Scroll-Triggered Section Reveals (Non-Hiding WAAPI, Zero Blank Gaps)
    const initScrollChoreography = () => {
        const nodes = Array.from(document.querySelectorAll('[data-apx-reveal]'));
        if (!nodes.length || prefersReducedMotion() || typeof IntersectionObserver === 'undefined') return;
        const seen = new WeakSet();
        const io = new IntersectionObserver((entries) => {
            entries.forEach(entry => {
                if (!entry.isIntersecting || seen.has(entry.target)) return;
                seen.add(entry.target);
                io.unobserve(entry.target);
                if (prefersReducedMotion() || !entry.target.animate) return;
                entry.target.animate([
                    { opacity: 0.78, transform: 'translateY(14px)' },
                    { opacity: 1, transform: 'translateY(0)' }
                ], { duration: 280, easing: 'cubic-bezier(0.23, 1, 0.32, 1)' });
            });
        }, { threshold: 0.08, rootMargin: '0px 0px -24px 0px' });
        nodes.forEach(el => io.observe(el));
    };
    initScrollChoreography();

    // 5. Ensure any legacy scroll-reveal markers remain visible without hiding content
    document.querySelectorAll('.apx-scroll-reveal').forEach(el => {
        el.classList.add('is-revealed');
    });

    // 7. Live Number Ticker for Viewport Counters
    const initNumberTicker = () => {
        const counterElements = document.querySelectorAll('[data-counter-target]');
        if (!counterElements.length) return;

        const rollCounter = (el) => {
            const target = parseInt(el.getAttribute('data-counter-target'), 10) || 0;
            animateCounter(el, target, 1400);
        };

        if (!('IntersectionObserver' in window)) {
            counterElements.forEach(rollCounter);
            return;
        }

        const observer = new IntersectionObserver((entries, obs) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    rollCounter(entry.target);
                    obs.unobserve(entry.target);
                }
            });
        }, { threshold: 0.1 });

        counterElements.forEach(el => observer.observe(el));
    };

    initNumberTicker();
});


// ==========================================================================
// Apexsions Bilingual Wiki Data & English Body Content
// ==========================================================================
const WIKI_DATA = {
    categories: {
        '1': { id: 'Panduan Pemula & Perintah', en: 'Beginner Guides & Commands', desc_id: 'Pelajari seluk-beluk panduan pemula & perintah, aturan wilayah, dan panduan mekanik server Apexsions.', desc_en: 'Master beginner guides, foundational commands, kingdom rules, and core gameplay mechanics.' },
        '2': { id: 'Tiga Kerajaan & Kedaulatan', en: 'Three Kingdoms & Sovereignty', desc_id: 'Pelajari seluk-beluk tiga kerajaan & kedaulatan, aturan wilayah, dan panduan mekanik server Apexsions.', desc_en: 'Explore the 3 sovereign realms, ancient historical lore, territorial nexus claims, and war protocols.' },
        '3': { id: 'Ekonomi & Perdagangan', en: 'Economy & Commerce', desc_id: 'Pelajari seluk-beluk ekonomi & perdagangan, aturan wilayah, dan panduan mekanik server Apexsions.', desc_en: 'Discover atomic currency exchange, dynamic markets, auction houses, and barter escrow mechanics.' },
        '4': { id: 'Custom Enchants & Kits', en: 'Custom Enchants & Kits', desc_id: 'Pelajari seluk-beluk custom enchants & kits, aturan wilayah, dan panduan mekanik server Apexsions.', desc_en: 'Inspect 182 custom enchantments across 7 tiers, magic scrolls, dust, and native class armor set bonuses.' },
        '5': { id: 'Battlepass & Komunikasi', en: 'Battlepass & Communication', desc_id: 'Pelajari seluk-beluk battlepass & komunikasi, aturan wilayah, dan panduan mekanik server Apexsions.', desc_en: 'Understand 100-tier seasonal quest lines, EXP rotating shops, chat channels, and community reporting desk.' },
        '6': { id: 'Hierarki Kasta Resmi', en: 'Official Caste Hierarchy', desc_id: 'Pelajari seluk-beluk hierarki kasta resmi, aturan wilayah, dan panduan mekanik server Apexsions.', desc_en: 'Learn the 5-tier social structure, 12 official castes, and 10 spiritual sequence pathways.' },
        '7': { id: 'Peti Karun & Undian (Crates)', en: 'Crates & Mystery Lottery', desc_id: 'Pelajari seluk-beluk peti karun & undian (crates), aturan wilayah, dan panduan mekanik server Apexsions.', desc_en: 'Explore zero-lag virtual packet crates, persistent pity systems, dual-currency key shops, and guaranteed milestone rewards.' },
        '8': { id: 'Ekosistem Bahari & Pemancingan', en: 'Marine Ecosystem & Fishing', desc_id: 'Pelajari 48 spesies ikan, Minigame Fisch, Hybrid Auto-Fish 3 kelas, Boost /fishingarea + Aura Komunitas, Pesanan Harian, Derby, dan Global Fishing Surge.', desc_en: 'Master 48 fish species, Fisch minigame, 3-class Hybrid Auto-Fish, /fishingarea Community Aura, Daily Bounties, Derby tournaments, Global Fishing Surge, and Fishing Vaults.' },
        '9': { id: 'Sistem Tempur RPG & Kedaulatan', en: 'RPG Combat & Realm Sovereignty', desc_id: 'Pelajari seluk-beluk sistem tempur RPG & kedaulatan, aturan wilayah, dan panduan mekanik server Apexsions.', desc_en: 'Discover the Smart PvP Normalizer, 6-tier monster scaling, single-player sleep engine, auto-login, and watchdog security architecture.' }
    },
    pages: {
        '1': { id: 'Panduan 15 Menit Pertama Warga Baru (Zero-to-Hero Roadmap)', en: 'First 15 Minutes Guide for New Citizens (Zero-to-Hero Roadmap)' },
        '2': { id: 'Cara Bergabung ke Server Apexsions', en: 'How to Join Apexsions Server' },
        '3': { id: 'Daftar Perintah Resmi Server (Commands Cheat Sheet)', en: 'Official Server Commands Cheat Sheet' },
        '4': { id: 'Sistem Progresi Level 1–100 & Gelar Peradaban', en: 'Level 1–100 Progression System & Civilization Titles' },
        '5': { id: 'Babad Sejarah: Runtuhnya Kekaisaran Sions & Eksodus Akbar (The Fall of Sions)', en: 'Historical Lore: Fall of the Sions Empire & The Great Exodus' },
        '6': { id: 'Ensiklopedia 3 Kerajaan Berdaulat & Kondisi Wilayah', en: 'Encyclopedia of 3 Sovereign Kingdoms & Regional Traits' },
        '7': { id: 'Klaim Wilayah Kerajaan & Proteksi Nexus', en: 'Kingdom Territory Claims & Nexus Protection' },
        '8': { id: 'Perang Kerajaan, Siege & Combat Tag', en: 'Kingdom Wars, Sieges & Combat Tag System' },
        '9': { id: 'Sistem Mata Uang: Rupiah (Rp) & Diamond (💎)', en: 'Currency System: Rupiah (Rp) & Diamond (💎)' },
        '10': { id: 'Pasar Dinamis (Dynamic Market /shop & /sell)', en: 'Dynamic Market (/shop & /sell)' },
        '11': { id: 'Pasar Lelang (/ah) & Barter Escrow (/trade)', en: 'Auction House (/ah) & Barter Escrow (/trade)' },
        '12': { id: 'Strategi Kemakmuran: Panduan Menjadi Saudagar Sukses', en: 'Prosperity Strategy: Merchant Success Guide' },
        '13': { id: '182 Custom Enchantments & 7 Tingkatan Tier', en: '182 Custom Enchantments & 7 Tier Ranks' },
        '14': { id: 'Gulungan Sihir (Scrolls), Magic Dust & Scrambler', en: 'Magic Scrolls, Magic Dust & Scrambler' },
        '15': { id: 'Sistem Native Kits & Bonus Set Armor Berbasis Stat', en: 'Native Kits System & Stat-Based Armor Set Bonuses' },
        '16': { id: 'Panduan Meta Build Sihir & Sinergi Persenjataan', en: 'Meta Sorcery Builds & Weapon Synergy Guide' },
        '17': { id: 'Battlepass Musiman: Quests & EXP Shop', en: 'Seasonal Battlepass: Quests & EXP Shop' },
        '18': { id: 'Kanal Chat, Kingdom Tags & Layanan Pelaporan', en: 'Chat Channels, Kingdom Tags & Staff Reports Desk' },
        '19': { id: 'Etika Komunitas, Roleplay & Kode Kehormatan Peradaban', en: 'Community Ethics, Roleplay & Civilization Code of Honor' },
        '20': { id: 'Struktur 5 Tingkat & 12 Kasta Resmi Apexsions', en: '5-Tier Structure & 12 Official Castes of Apexsions' },
        '21': { id: 'Jalur Kenaikan Spiritual: 10 Urutan Kehormatan (Sequence Pathways)', en: 'Spiritual Ascension: 10 Sequence Pathways' },
        '22': { id: 'Panduan Peti Hadiah (Crates), Animasi Virtual & Pity System', en: 'Crates Guide: Virtual Packet Animations & Pity Protection' },
        '23': { id: 'Toko Kunci Dual-Currency (/crateshop) & Milestone Rewards', en: 'Dual-Currency Key Shop (/crateshop) & Milestone Rewards' },
        '24': { id: 'Ekosistem Pemancingan Apexsions: Active Reel, Zona AFK & Formula Bobot Gauss', en: 'Apexsions Fishing: Active Reel, AFK Sanctuaries & Gaussian Weight Formula' },
        '25': { id: 'Fishing Vault (/vault), Toko Joran Kustom & Bursa Ikan Dinamis', en: 'Fishing Vault (/vault), Custom Rod Shop & Dynamic Fish Delivery' },
        '26': { id: 'Sistem Tempur RPG: Smart PvP Normalizer & Ekosistem 6-Tier Monster', en: 'RPG Combat System: Smart PvP Normalizer & 6-Tier Monster Ecosystem' },
        '27': { id: 'Mekanik Kedaulatan: Single-Player Sleep, Autentikasi /premium & Keamanan Anti-Exploit', en: 'Realm Mechanics: Single-Player Sleep, /premium Auth & Anti-Exploit Security' }
    },
    bodies: {
        '1': `<h1>First 15 Minutes Guide: From Wanderer to Sovereign Citizen</h1>
<p>Welcome to <strong>Apexsions: The Peak Civilizations</strong>! You might feel the vastness of this kingdom universe is overwhelming at first glance. Fear not! Simply follow this 15-minute roadmap to become self-sufficient, establish your first shelter, and earn your initial Rupiah:</p>
<hr>
<h3>⏱ Minutes 0–2: Arrival at Spawn &amp; Open Guide Compass (<code>/menu</code>)</h3>
<ol>
<li>You will materialize at the grand court of <strong>Spawn Nexus</strong> and automatically receive the <strong>Apexsions Guide Compass</strong> in hotbar slot 9.</li>
<li>Right-click the compass or type <code>/menu</code> (or <code>/guide</code>) to open the <strong>Main Hub GUI</strong> — one-click access to Kingdoms, Land Claims, Shop/AH, Fishing, Daily Rewards, and Cosmetics with zero command memorization!</li>
<li>Claim your starter gear via <code>/kits</code> and collect your Day 1 streak reward in <code>/daily</code>.</li>
</ol>
<hr>
<h3>⏱ Minutes 2–5: Swear Allegiance to a Kingdom (<code>/k</code>)</h3>
<p>In Apexsions, your power multiplies upon joining one of the Three Sovereign Kingdoms. Click <strong>Choose Kingdom</strong> in <code>/menu</code> or type <code>/k</code>:</p>
<ul>
<li>☀️ <strong>Zenithar (Northeast · Celestial Horizon):</strong> Realm of nobility, banking, and duelists. Grants <code>+8%</code> Speed, <code>+15%</code> Luck, <code>+6%</code> Damage, <strong>Royal Aegis</strong> (<code>-20%</code> incoming damage), and 30% AH tax discount.</li>
<li>🔥 <strong>Solterra (East · Volcanic Crags):</strong> Tailored for aggressive combat and heavy mining. Grants <code>+15%</code> Damage, <code>+10%</code> Crit Damage, <code>+10%</code> Mining Speed, and 30% Ore Sell Ratio.</li>
<li>🌿 <strong>Sylvamoor (West · Ancient Canopy):</strong> Perfect for survival, agrarians, and anglers. Grants <code>+2</code> Max HP (11 Hearts), <code>+15%</code> Forest Defense, poison cap at 3 hearts, and Eternal Soil Hydration.</li>
</ul>
<hr>
<h3>⏱ Minutes 5–8: Teleport to Kingdom Wilderness (<code>/rtp</code>)</h3>
<ol>
<li>Click <strong>Wilderness RTP</strong> in <code>/menu</code> or type <code>/rtp</code> to land safely inside your sworn kingdom's territory.</li>
<li><strong>Phase 1 Seal Notice:</strong> During Phase 1 (<em>Triarch Dawn</em>), portals to the <strong>Nether (<em>Cinder Veil</em>)</strong> and <strong>The End (<em>Fractured Edge</em>)</strong> are sealed by the Aetherial Conclave so all three kingdoms build their Overworld foundations before dimensional phases unlock.</li>
</ol>
<hr>
<h3>⏱ Minutes 8–12: Plant Your Home Banner (/sethome)</h3>
<ol>
<li>Harvest several wood logs and construct a Crafting Table.</li>
<li>Build a temporary shelter to protect against nocturnal threats.</li>
<li>Lock your outpost coordinates by typing:
<div class="apx-code-block-wrap"><pre><code>/sethome home</code></pre></div></li>
<li>Whenever lost in the wilderness or returning from an expedition, simply type <code>/home home</code> to return instantly.</li>
</ol>
<hr>
<h3>⏱ Minutes 12–15: Earn Your First Rupiah at the Market (/sell)</h3>
<ol>
<li>Gather surplus logs, coal, or raw iron nearby.</li>
<li>Open the quick selling portal via:
<div class="apx-code-block-wrap"><pre><code>/sell</code></pre></div></li>
<li>Deposit items you wish to sell into the merchant basket. Your Rupiah (<code>Rp</code>) balance updates instantly!</li>
<li>Check your financial treasury anytime with <code>/balance</code> or <code>/money</code>.</li>
</ol>
<hr>
<h3>🚀 Next Steps: Journey to the Pinnacle</h3>
<ul>
<li><strong>Advance Character Level:</strong> Mine precious ores and defeat monsters to progress from Level 1 to 100 and unlock prestigious <strong>Sequence Titles</strong>.</li>
<li><strong>Claim Sovereign Territory:</strong> Once your treasury permits, utilize <code>/k claim</code> to secure your civilization lands from raiding and griefing.</li>
<li><strong>Explore the Sorcery Altar:</strong> Access <code>/ce</code> or <code>/enchanter</code> to empower your armaments with 182 custom enchantments!</li>
</ul>`,

        '2': `<h1>How to Join Apexsions Server</h1>
<p>Apexsions is a high-performance modular Minecraft civilization server supporting both <strong>Java Edition</strong> and <strong>Bedrock Edition</strong> players concurrently via cross-platform Geyser technology.</p>
<hr>
<h3>Server Connection Information</h3>
<div class="table-responsive mb-4"><table class="table fandom-stat-table">
<thead><tr><th>Platform</th><th>Host / IP Address</th><th>Port</th><th>Minecraft Version</th></tr></thead>
<tbody>
<tr><td><strong>Java Edition</strong> (PC / Mac / Linux)</td><td><code>apexsions.com</code></td><td><code>25565</code> (Default)</td><td><strong>26.3</strong> (Paper API)</td></tr>
<tr><td><strong>Bedrock Edition</strong> (Mobile / Win10 / Console)</td><td><code>apexsions.com</code></td><td><strong><code>19132</code></strong> (Default)</td><td>Latest Bedrock Version</td></tr>
</tbody>
</table></div>
<hr>
<h3>Quick Connection Steps</h3>
<ol>
<li><strong>Launch Minecraft:</strong> Ensure you are running Minecraft <strong>26.3</strong> (Java Edition) or the latest Bedrock release.</li>
<li><strong>Multiplayer Menu:</strong> Click <strong>Add Server</strong>.</li>
<li><strong>Enter Credentials:</strong>
<ul>
<li><strong>Server Name:</strong> Apexsions</li>
<li><strong>Server Address (Java &amp; Bedrock):</strong> <code>apexsions.com</code> <em>(or alias <code>play.apexsions.com</code>)</em></li>
<li><em>(Java uses default port <code>25565</code>; Bedrock uses default port <code>19132</code>)</em></li>
</ul></li>
<li><strong>Join Realm:</strong> Click <strong>Join Server</strong>. You will be welcomed at the central civilization plaza.</li>
<li><strong>Claim Equipment:</strong> Use <code>/kit starter</code> to immediately embark on your journey.</li>
</ol>
<hr>
<h3>Account Web Integration</h3>
<p>For transaction security, auction history, and seasonal rewards:</p>
<ul>
<li>Visit the official portal: <a href="https://web.apexsions.com" class="text-gold">web.apexsions.com</a>.</li>
<li>Use the <code>/link</code> command in-game when prompted to synchronize your identity with the web platform.</li>
</ul>`,

        '3': `<h1>Official Server Commands Cheat Sheet</h1>
<p>All official commands operate safely under the Apexsions plugin suite. Use this quick reference guide for effortless navigation:</p>
<hr>
<h3>1. Navigation &amp; Basic Exploration</h3>
<ul>
<li><code>/menu</code> (aliases <code>/hub</code>, <code>/guide</code>, <code>/panduan</code>) — Open the Java &amp; Bedrock 1-click Main Hub (use <code>/menu compass</code> to reclaim your Guide Compass or <code>/menu status</code> to inspect active world phase).</li>
<li><code>/daily</code> &amp; <code>/events</code> — Claim 7-day WIB login streak rewards and view the Live Event Calendar.</li>
<li><code>/spawn</code> or <code>/lobby</code> — Teleport back to the primary civilization hub.</li>
<li><code>/rtp</code> — Randomly teleport into safe wilderness inside your kingdom territory.</li>
<li><code>/claim</code> — Open the Sovereign Land Claim GUI to protect builds and chests.</li>
<li><code>/grave</code> &amp; <code>/deathcoords</code> — Recover death loot from your tombstone and check last death coordinates.</li>
<li><code>/cosmetics</code>, <code>/titles</code>, <code>/weapon</code> — Access cosmetics wardrobe, prestige titles, and legendary weapon evolutions.</li>
<li><code>/sethome &lt;name&gt;</code> — Set coordinates for your personal outpost.</li>
<li><code>/home &lt;name&gt;</code> — Teleport back to your marked home waypoint.</li>
<li><code>/tpa &lt;player&gt;</code> — Send a friendly teleport request to another citizen.</li>
<li><code>/tpaccept</code> — Accept incoming teleport requests.</li>
</ul>
<hr>
<h3>2. Kingdoms &amp; Territorial Sovereignty (<code>ApexsionsCore</code>)</h3>
<ul>
<li><code>/kingdom</code> or <code>/k</code> — Open the Three Sovereign Kingdoms interface.</li>
<li><code>/k info [name]</code> — Inspect capital status, active buffs, and kingdom leadership.</li>
<li><code>/k claim</code> — Claim a 16x16 block chunk in the name of your kingdom.</li>
<li><code>/k map</code> — Display a real-time territorial boundary radar.</li>
<li><code>/k deposit &lt;amount&gt;</code> — Deposit Rupiah into your kingdom nexus treasury.</li>
</ul>
<hr>
<h3>3. Economy &amp; Trade (<code>ApexsionsEconomy</code> &amp; <code>ApexsionsShop</code>)</h3>
<ul>
<li><code>/money</code> or <code>/balance</code> or <code>/bal</code> — Inspect dual balances (Rupiah <code>Rp</code> &amp; Diamond <code>💎</code>).</li>
<li><code>/pay &lt;player&gt; &lt;amount&gt;</code> — Transfer Rupiah securely to another player.</li>
<li><code>/trade &lt;player&gt;</code> — Open a two-way barter window secured by atomic escrow.</li>
<li><code>/ah</code> — Browse the 24-hour Auction House.</li>
<li><code>/ah sell &lt;price&gt;</code> — List held item on the auction marketplace.</li>
<li><code>/shop</code> — Open the Dynamic Market catalog.</li>
<li><code>/sell</code> — Sell raw ores, crops, or mob drops instantaneously.</li>
</ul>
<hr>
<h3>4. Armaments, Kits &amp; Sorcery</h3>
<ul>
<li><code>/kits</code> or <code>/kit</code> — Open periodic gear kits interface.</li>
<li><code>/kit preview &lt;name&gt;</code> — Preview kit contents and armor set stat bonuses.</li>
<li><code>/enchanter</code> or <code>/ce</code> — Open the 182 Custom Enchantments forge altar.</li>
</ul>
<hr>
<h3>5. Battlepass &amp; Communications</h3>
<ul>
<li><code>/abp</code> — Open seasonal Battlepass progression dashboard.</li>
<li><code>/abp quests</code> — View active daily and weekly quest objectives.</li>
<li><code>/ch g</code> — Switch to Global Chat channel.</li>
<li><code>/ch k</code> — Switch to Kingdom Chat channel (internal secrecy).</li>
<li><code>/mail send &lt;player&gt; &lt;message&gt;</code> — Send offline messages to other players.</li>
<li><code>/report &lt;player&gt; &lt;reason&gt;</code> — Report suspicious behavior to the staff desk.</li>
</ul>`,

        '4': `<h1>Level 1–100 Progression System &amp; Civilization Titles</h1>
<p>The progression architecture in <code>ApexsionsCore</code> rewards citizen dedication in building civilization. Progression spans <strong>Level 1 through Level 100</strong>, paired with dynamic honorific titles bound to your sworn allegiance.</p>
<hr>
<h3>Experience (XP) Sources</h3>
<ol>
<li><strong>Mining:</strong> Extracting coal, pure gold, diamonds, and ancient debris yields abundant civilization XP.</li>
<li><strong>Combat:</strong> Slaying monsters, repelling pillager raids, and slaying dungeon bosses.</li>
<li><strong>Agrarian Cultivation:</strong> Harvesting wheat, carrots, sugarcane, and nether wart on kingdom scales.</li>
<li><strong>Construction &amp; Sovereignty:</strong> Donating resources to kingdom nexuses and defending borders.</li>
</ol>
<hr>
<h3>Honorific Titles by Kingdom (Every 10 Levels)</h3>
<p>Upon reaching milestone tiers, your chat prefix automatically elevates:</p>
<div class="table-responsive mb-4"><table class="table fandom-stat-table">
<thead><tr><th>Tier</th><th>Zenithar (Solar)</th><th>Solterra (Crimson)</th><th>Sylvamoor (Azure)</th></tr></thead>
<tbody>
<tr><td><strong>Lv. 1–10</strong></td><td>Acolyte of Zenith</td><td>Dune Wanderer</td><td>Sylvan Citizen</td></tr>
<tr><td><strong>Lv. 11–20</strong></td><td>Celestial Scout</td><td>Sun Scout</td><td>Grove Keeper</td></tr>
<tr><td><strong>Lv. 21–30</strong></td><td>Sky Warden</td><td>Terra Blade</td><td>Forest Warden</td></tr>
<tr><td><strong>Lv. 31–40</strong></td><td>Astral Knight</td><td>Solar Knight</td><td>Wild Knight</td></tr>
<tr><td><strong>Lv. 41–50</strong></td><td>Apex Templar</td><td>Flame Vanguard</td><td>Nature Commander</td></tr>
<tr><td><strong>Lv. 51–60</strong></td><td>Star Commander</td><td>Dune Warlord</td><td>Druidic Lord</td></tr>
<tr><td><strong>Lv. 61–70</strong></td><td>Solaris Archon</td><td>Solaris Champion</td><td>Verdant Archon</td></tr>
<tr><td><strong>Lv. 71–80</strong></td><td>⚡ High Celestial ⚡</td><td>🔥 Sun Sovereign 🔥</td><td>🌿 Elder Guardian 🌿</td></tr>
<tr><td><strong>Lv. 81–90</strong></td><td>👑 Zenith Paragon 👑</td><td>⚔ Solterra Overlord ⚔</td><td>⚜ Sylvan Sovereign ⚜</td></tr>
<tr><td><strong>Lv. 91–100</strong></td><td>✦ EMPEROR OF ZENITHAR ✦</td><td>✦ LORD OF SOLTERRA ✦</td><td>✦ AVATAR OF SYLVAMOOR ✦</td></tr>
</tbody>
</table></div>
<hr>
<h3>Milestone Chest Rewards (/rewards)</h3>
<p>At every 10th level, claim an exclusive relic chest via <code>/rewards</code> containing:</p>
<ul>
<li>Server Rupiah and Pure Diamonds.</li>
<li>Legendary &amp; Fabled Custom Enchantment tomes.</li>
<li>Rare Crate Keys &amp; Auction tax reduction vouchers.</li>
</ul>`,

        '5': `<h1>Historical Lore: Fall of the Sions Empire &amp; The Great Exodus</h1>
<blockquote><em>"Long ago, one banner sheltered the whole firmament. But when pride breached the gates of the Dark Dimension to breed an undefeatable legion, our ancestral lands collapsed into the abyss of oblivion."</em><br>— <strong>Sacred Realm Archives, Chronicles of Sions, Book I: Canto of Ruin</strong></blockquote>
<hr>
<h3>The Golden Era of the Sions Empire</h3>
<p>Centuries ago, the entirety of Apexsions was united under a single boundless imperium: the <strong>Sions Empire</strong>. No perimeter walls divided the provinces; civilization flourished in architectural splendor, economic abundance, and pristine legal harmony.</p>
<p>Throughout its history, the empire upheld one sacred decree: <strong>never delve into dark sorcery or forbidden dimensions</strong>. The Sions people relied purely on engineering marvels, elemental natural magic, and chivalric discipline.</p>
<hr>
<h3>Forbidden Ambition &amp; The Dark Dimension Cataclysm</h3>
<p>Peace was shattered by the hubris of the last emperor. Obsessed with perpetual expansion, the sovereign secretly instructed royal scholars to pierce reality's fabric and unseal the <strong>Dark Dimension</strong> to infuse dark vitality into imperial soldiers.</p>
<p>Having never adapted to dark energy, the rift erupted into a cosmic dark vortex (<em>The Dark Rift Cataclysm</em>). The heavens ruptured, the ancestral capital shattered into dust, and the Sions throne dissolved in a single catastrophic night.</p>
<hr>
<h3>The Great Exodus in Three Directions</h3>
<p>From the apocalyptic ash, survivors rallied and fled toward three compass directions, giving birth to the <strong>Three Sovereign Kingdoms</strong>:</p>
<h4>1. Zenithar (Eastward / Zenith) — Royal Dynasty &amp; Elite Cavalry</h4>
<p>Those who held the inner palace—the <strong>Royal Bloodline</strong> and imperial honor guard—fled east toward high mountain crags and the celestial horizon (<em>Zenith</em>). They built the <em>Solarium Spire Citadel</em>, preserving court etiquette and royal cavalry discipline.</p>
<h4>2. Sylvamoor (Westward) — Laborers, Agrarians &amp; Rangers</h4>
<p>The workforce—builders, stone artisans, agrarians, and ranger militias—escaped west. Renouncing imperial hubris, they settled in the primordial ancient canopy and crystal seas, founding <em>Eldergrove Sanctuary</em> to live in sacred harmony with the World Tree.</p>
<h4>3. Solterra (Southward) — Battle Mages &amp; Front-Line Veterans</h4>
<p>The supreme battle arcanists and hardened frontline veterans migrated south into volcanic calderas and arid canyons. There, they erected <em>Ignis Bastion Fortress</em>, fusing flame sorcery with brutal martial prowess to conquer a deadly frontier.</p>
<hr>
<h3>The Central Epicenter Mystery (Terra Interdicta)</h3>
<p>In the exact center of the continent lies the colossal sunken ruins of the old imperial palace beneath the <strong>Sea of Interdicta</strong>. Veiled in dimensional anomalies, it holds legendary treasures guarded by <strong>Emperor Valerius (Raid Boss Lv. 100)</strong> and mutated legions exposed to eternal dark energy.</p>
<hr>
<h3>Four Dimensions, Conclave Seals &amp; Awakening Umbra Rifts (Season I — 4 Phases)</h3>
<p>To prevent a second Sions catastrophe, the <strong>Aetherial Conclave</strong> unlocks outer dimensions across four structured phases during the 120-day season:</p>
<ol>
<li><strong>Phase 1 — <em>Triarch Dawn</em> (Overworld · Sealed Gates):</strong> Portals to the <strong>Nether (<em>Cinder Veil</em>)</strong> and <strong>The End (<em>Fractured Edge</em>)</strong> are sealed by the Conclave while the three kingdoms establish capitals, trade routes, fishing, and Overworld raids.</li>
<li><strong>Phase 2 — <em>Cinder Veil</em> (Nether Unsealed):</strong> The volcanic buffer layer opens. Citizens battle Tier 4 infernal threats to harvest rare materials needed to forge the <strong>Void Ward</strong> enchantment and <strong>Aegis Stabilizer</strong> relic.</li>
<li><strong>Phase 3 — <em>Fractured Edge &amp; Umbra Rising</em> (The End &amp; Corrosion):</strong> Energy leaking through ancient Strongholds inflicts <strong>Void Corrosion</strong> on unprotected mortals. Defeating the <em>Corrupted Void Sovereign Drake</em> fractures the outer ward, causing creeping <strong>Umbra</strong> rifts to expand into the wilderness — rallying citizens to brew <strong>Aetherial Draught</strong> and perform the <strong>Ritual of Equilibrium</strong>.</li>
<li><strong>Phase 4 — <em>The Second Rift</em> (Umbra Dimension):</strong> The main rift into <strong>Umbra</strong> opens at Terra Interdicta for the season-ending coalition raid.</li>
</ol>`,

        '6': `<h1>Encyclopedia of 3 Sovereign Kingdoms &amp; Territorial Conditions</h1>
<div class="table-responsive mb-4"><table class="table fandom-stat-table">
<thead><tr><th>Kingdom</th><th>Direction</th><th>Capital</th><th>Tax</th><th>Primary Attribute Buffs</th></tr></thead>
<tbody>
<tr><td><strong class="text-warning">Zenithar</strong></td><td>East</td><td>Solarium Spire Citadel</td><td>18%</td><td>+8% Speed, +15% Luck, +6% Damage, Royal Aegis (20% DMG Red.)</td></tr>
<tr><td><strong class="text-danger">Solterra</strong></td><td>South</td><td>Ignis Bastion Fortress</td><td>20%</td><td>+15% All Damage, +10% Crit Damage, +10% Mining Speed, 30% Ore Sell Ratio</td></tr>
<tr><td><strong class="text-success">Sylvamoor</strong></td><td>West</td><td>Eldergrove Sanctuary</td><td>15%</td><td>+2 Max HP (11 Hearts), +12% Luck, +7% Mob Drops, +15% Forest Defense</td></tr>
</tbody>
</table></div>
<hr>
<h3>1. Zenithar (Celestial Horizon &amp; Solar Realm)</h3>
<ul>
<li><strong>Founders:</strong> Imperial dynasty survivors &amp; elite palace cavalry.</li>
<li><strong>Capital:</strong> Solarium Spire Citadel <code>world (-3028, 64, -5597)</code></li>
<li><strong>Official Buffs:</strong> +8% Movement Speed, +15% Luck, [Royal Discipline] +6% Damage, [Royal Aegis] 20% Incoming Damage Reduction, 30% Auction Tax Discount &amp; +25% Bank Yield, 15% Kingdom Shop Building Blocks Discount.</li>
<li><strong>Debuffs:</strong> +15% Poison &amp; Wither Vulnerability (Damage &amp; Duration), +12% Faster Hunger depletion, -10% Mining Speed, Anvil repair costs +1 Level EXP.</li>
</ul>
<hr>
<h3>2. Solterra (Crimson Earth &amp; Volcanic Empire)</h3>
<ul>
<li><strong>Founders:</strong> Master combat arcanists &amp; front-line military veterans.</li>
<li><strong>Capital:</strong> Ignis Bastion Fortress <code>world (-5843, 65, 889)</code></li>
<li><strong>Official Buffs:</strong> [Battle Momentum] +15% Total Damage, +10% Crit Damage, +2% Defense, +10% Mining Speed, High Ore Selling Ratio (30%).</li>
<li><strong>Debuffs:</strong> -2 Max HP (9 Hearts total), +8% Incoming Damage, +7% Faster Hunger depletion, Farmland dries rapidly on arid terrain.</li>
</ul>
<hr>
<h3>3. Sylvamoor (Ancient Canopy &amp; Crystal Ocean Realm)</h3>
<ul>
<li><strong>Founders:</strong> Working class builders, agrarians, and wildwood rangers.</li>
<li><strong>Capital:</strong> Eldergrove Sanctuary <code>world (-9666, 64, -4812)</code></li>
<li><strong>Official Buffs:</strong> [Nature's Blessing] +2 Max HP (11 Hearts total), +12% Luck, +7% Extra Mob Drops, Forest Defense (+15%), [Forest Grace] Poison threshold at 3 Hearts, Eternal Soil Hydration.</li>
<li><strong>Debuffs:</strong> Altitude Sickness at Y > 110 (Hunger/Weakness), +15% Fire Burn Vulnerability, -10% Mining Speed, -10% PvP Damage &amp; -5% PvE Damage.</li>
</ul>`,

        '7': `<h1>Kingdom Territory Claims &amp; Nexus Protection</h1>
<p>Territorial sovereignty in Apexsions is safeguarded by <code>ApexsionsCore</code>. Citizens can officially stake claims to preserve their structures, farms, and storage against griefing and unauthorized intrusion.</p>
<hr>
<h3>How to Claim Territory</h3>
<ol>
<li>Navigate to the unowned chunk (16x16 blocks from bedrock to sky) you wish to claim.</li>
<li>Verify territorial boundaries with:
<div class="apx-code-block-wrap"><pre><code>/k map</code></pre></div></li>
<li>Claim the chunk for your kingdom:
<div class="apx-code-block-wrap"><pre><code>/k claim</code></pre></div></li>
<li>Each chunk requires a small initial fee from your personal Rupiah balance, which contributes to the kingdom treasury.</li>
</ol>
<hr>
<h3>The Kingdom Nexus</h3>
<p>Each kingdom capital houses an invincible <strong>Nexus Core</strong>. Citizens can deposit funds using <code>/k deposit &lt;amount&gt;</code> to upgrade kingdom-wide infrastructure, territorial shields, and wartime defensive arrays.</p>`,

        '8': `<h1>Kingdom Wars, Sieges &amp; Combat Tag System</h1>
<p>When diplomatic negotiations collapse, warfare ignites across borders under strictly enforced protocols.</p>
<hr>
<h3>Wartime Protocols &amp; Sieges</h3>
<ul>
<li><strong>Scheduled Sieges:</strong> Battles occur during declared wartime windows to ensure fair competition.</li>
<li><strong>Nexus Vulnerability:</strong> Attackers must breach outer defensive fortifications before channeling siege energy into enemy nexus obelisks.</li>
<li><strong>Territory Conquest:</strong> Victorious kingdoms claim contested frontier chunks and collect reparations.</li>
</ul>
<hr>
<h3>Combat Tag System</h3>
<p>During active combat against other citizens:</p>
<ul>
<li>Your status locks into <strong>Combat Tag</strong> for 15 seconds.</li>
<li>Teleportation commands (<code>/spawn</code>, <code>/home</code>, <code>/rtp</code>) are disabled.</li>
<li><strong>Combat Logging Penalty:</strong> Disconnecting while tagged results in instant character death, dropping your complete inventory at logout coordinates.</li>
</ul>`,

        '9': `<h1>Currency System: Rupiah (Rp) &amp; Diamond (💎)</h1>
<p>Apexsions utilizes a robust dual-currency economy backed by atomic ACID transactions in <code>ApexsionsEconomy</code>.</p>
<hr>
<h3>The Two Currencies</h3>
<ol>
<li><strong>Rupiah (<code>Rp</code>) — Fiat Sovereign Balance:</strong> Primary trading currency used for server shops (<code>/shop</code>), quick selling (<code>/sell</code>), kingdom taxes, and auction bidding.</li>
<li><strong>Diamonds (<code>💎</code>) — Material Hard Currency:</strong> Pure physical gemstones used for high-tier crafting, elite bartering, and ancient relic exchanges.</li>
</ol>
<hr>
<h3>Checking Balances &amp; Transfers</h3>
<ul>
<li><code>/balance</code> or <code>/money</code> — View both currency balances simultaneously.</li>
<li><code>/pay &lt;player&gt; &lt;amount&gt;</code> — Transfer Rupiah with cryptographic safety.</li>
</ul>`,

        '10': `<h1>Dynamic Market (/shop &amp; /sell)</h1>
<p>The economy in <code>ApexsionsShop</code> employs dynamic supply-demand pricing to ensure market vitality and prevent inflation.</p>
<hr>
<h3>How Dynamic Pricing Works</h3>
<ul>
<li><strong>Heavy Influx (Over-supply):</strong> If citizens flood the market with one item (e.g., cobblestone or iron), its buy/sell value gradually dips.</li>
<li><strong>Scarcity (High Demand):</strong> As supply drops, purchasing prices and selling rewards automatically appreciate.</li>
<li><strong>Regional Selling Buff:</strong> Solterra citizens enjoy a permanent 30% ore sale value on minerals (above the 20% standard baseline) due to their industrial heritage.</li>
</ul>`,

        '11': `<h1>Auction House (/ah) &amp; Barter Escrow (/trade)</h1>
<p>Peer-to-peer commerce is protected against theft and deceit through automated escrow systems.</p>
<hr>
<h3>Auction House (/ah)</h3>
<ul>
<li><code>/ah</code> — Browse all citizen listings sorted by price, category, and rarity.</li>
<li><code>/ah sell &lt;price&gt;</code> — List your held item for global purchase. Listings remain active for 24 hours.</li>
</ul>
<hr>
<h3>Barter Escrow (/trade)</h3>
<ul>
<li>Initiate secure trade: <code>/trade &lt;player&gt;</code>.</li>
<li>Both players lock items into the trading matrix.</li>
<li>Both parties must confirm the trade twice. If inventory space is insufficient, items safely return to original owners.</li>
</ul>`,

        '12': `<h1>Prosperity Strategy: Merchant Success Guide</h1>
<p>Mastering commerce is the most reliable pathway to royal nobility in Apexsions.</p>
<hr>
<h3>Proven Strategies for New Merchants</h3>
<ol>
<li><strong>Specialize by Kingdom Buff:</strong> Sylvamoor citizens should dominate food and crop markets; Solterra citizens should focus on raw mineral smelting.</li>
<li><strong>Monitor Market Price Swings:</strong> Sell mined ores when global inventory dips to capture peak multipliers.</li>
<li><strong>Enchanted Armaments Trade:</strong> Forge custom-enchanted weapons and armor sets to sell at high premiums on <code>/ah</code>.</li>
</ol>`,

        '13': `<h1>182 Custom Enchantments &amp; 7 Tier Ranks</h1>
<p>Apexsions features an expansive library of 182 custom enchantments categorized across 7 balanced tiers.</p>
<hr>
<h3>The 7 Enchantment Ranks</h3>
<div class="table-responsive mb-4"><table class="table fandom-stat-table">
<thead><tr><th>Tier</th><th>Color Code</th><th>Nature &amp; Rarity</th></tr></thead>
<tbody>
<tr><td><strong>Tier I: Simple</strong></td><td>Gray</td><td>Basic utilities, minor stat upgrades, quality of life.</td></tr>
<tr><td><strong>Tier II: Unique</strong></td><td>Green</td><td>Specialized environmental adaptations and tool buffs.</td></tr>
<tr><td><strong>Tier III: Elite</strong></td><td>Aqua</td><td>Potent combat enhancements and mobility skills.</td></tr>
<tr><td><strong>Tier IV: Ultimate</strong></td><td>Gold</td><td>Major combat abilities and defensive auras.</td></tr>
<tr><td><strong>Tier V: Legendary</strong></td><td>Orange</td><td>Devastating combat spells and passive regeneration.</td></tr>
<tr><td><strong>Tier VI: Fabled</strong></td><td>Red</td><td>Cataclysmic spell effects and rare set triggers.</td></tr>
<tr><td><strong>Tier VII: Mythic</strong></td><td>Purple</td><td>God-tier relics with game-altering cosmic abilities.</td></tr>
</tbody>
</table></div>
<p>Open the enchanting altar anytime via <code>/ce</code> or <code>/enchanter</code>.</p>`,

        '14': `<h1>Magic Scrolls, Magic Dust &amp; Scrambler</h1>
<p>Safely manage and optimize your custom enchantments using magical alchemy items:</p>
<ul>
<li><strong>Magic Dust:</strong> Increases success rate percentage on enchantment tomes.</li>
<li><strong>White Scrolls:</strong> Protects your weapon or armor piece from breaking if an enchantment fails.</li>
<li><strong>Black Scrolls:</strong> Extracts a random custom enchantment from an item into an applicable book.</li>
<li><strong>Scrambler:</strong> Randomizes the success and destroy chances of an enchantment book.</li>
</ul>`,

        '15': `<h1>Native Kits System &amp; Stat-Based Armor Set Bonuses</h1>
<p>Donator ranks and leveling milestones grant access to comprehensive gear kits (<code>/kits</code>).</p>
<hr>
<h3>Armor Set Bonuses</h3>
<p>Wearing a full cohesive armor set (Helmet, Chestplate, Leggings, Boots) activates passive combat synergies:</p>
<ul>
<li><strong>Knight Set:</strong> +10% Resistance against physical damage.</li>
<li><strong>Arcane Set:</strong> +15% Spell critical chance and reduced cooldowns.</li>
<li><strong>Ranger Set:</strong> +20% Arrow velocity and perpetual Swiftness II.</li>
</ul>`,

        '16': `<h1>Meta Sorcery Builds &amp; Weapon Synergy Guide</h1>
<p>Combine custom enchantments strategically to construct dominant PvP and PvE configurations:</p>
<ul>
<li><strong>Vampiric Berserker:</strong> Combine <em>Lifesteal V</em>, <em>Rage VI</em>, and <em>Bleed IV</em> for overwhelming sustained melee DPS.</li>
<li><strong>Impenetrable Bastion:</strong> Stack <em>Overload V</em> (+Max Health), <em>Armored IV</em>, and <em>Enlighted IV</em> for near-invulnerable defense.</li>
<li><strong>Phantom Archer:</strong> Utilize <em>Sniper V</em>, <em>Piercing IV</em>, and <em>Venom IV</em> to neutralize opponents from extreme range.</li>
</ul>`,

        '17': `<h1>Seasonal Battlepass: Quests &amp; EXP Shop</h1>
<p>Every season brings 100 tiers of progression in <code>ApexsionsBattlepass</code> with free and premium pathways.</p>
<hr>
<h3>Quests &amp; EXP Points</h3>
<ul>
<li><code>/abp quests</code> — Complete daily farming, mining, and monster hunting objectives.</li>
<li><strong>EXP Shop:</strong> Spend Battlepass points in rotating weekly storefronts for cosmetic particle trails, titles, and exclusive crate keys.</li>
</ul>`,

        '18': `<h1>Chat Channels, Kingdom Tags &amp; Staff Reports Desk</h1>
<p>The communication network in <code>ApexsionsChat</code> keeps public interaction orderly and vibrant.</p>
<hr>
<h3>Chat Channels</h3>
<ul>
<li><code>/ch g</code> — Global Chat (Visible realm-wide to all citizens).</li>
<li><code>/ch k</code> — Kingdom Chat (Encrypted to citizens of your realm).</li>
<li><code>/mail send &lt;player&gt; &lt;msg&gt;</code> — Deliver messages to offline citizens.</li>
</ul>
<hr>
<h3>Staff Reporting Desk (/report)</h3>
<p>Witness rule infractions? Type <code>/report &lt;player&gt; &lt;reason&gt;</code> to snapshot the last 50 lines of chat and player coordinates directly to active moderators.</p>`,

        '19': `<h1>Community Ethics, Roleplay &amp; Civilization Code of Honor</h1>
<p>Apexsions thrives on healthy competition, immersion, and mutual respect.</p>
<ul>
<li><strong>Distinguish Roleplay from Personal Hostility:</strong> Kingdom rivalries should remain in-character. Harassment or toxicity is strictly penalized.</li>
<li><strong>Fair Competition:</strong> Exploiting unintended game bugs or client modifications is forbidden.</li>
<li><strong>Support New Citizens:</strong> Guiding newcomers strengthens your kingdom's workforce and global standing.</li>
</ul>`,

        '20': `<h1>5-Tier Structure &amp; 12 Official Castes of Apexsions</h1>
<p>The social structure is divided into 5 authoritative tiers governed by <code>ranks.yml</code>:</p>
<div class="table-responsive mb-4"><table class="table fandom-stat-table">
<thead><tr><th>Tier</th><th>Rank</th><th>Role &amp; Core Perks</th></tr></thead>
<tbody>
<tr><td>Tier V</td><td><code>ancestor</code></td><td>The Ancestor / Founder (World laws, 120-day season direction)</td></tr>
<tr><td>Tier IV</td><td><code>architect</code></td><td>Realm Architect / World building &amp; technical stability</td></tr>
<tr><td>Tier IV</td><td><code>overseer</code></td><td>Integrity, Economy Balance &amp; Competitive Audit</td></tr>
<tr><td>Tier IV</td><td><code>duke</code></td><td>Operator &amp; Realm Administration Oversight</td></tr>
<tr><td>Tier III</td><td><code>warden</code></td><td>Head Staff / Enforcement &amp; Appeal Coordination</td></tr>
<tr><td>Tier III</td><td><code>herald</code></td><td>Staff Moderator &amp; Newcomer Guide</td></tr>
<tr><td>Tier II</td><td><code>sions</code></td><td>Apex Donator (10 Homes, 20 Auctions, 15 Custom Enchants, 3.0x Bank, Full Auto-Fish +50% Bait Save, Permanent Free Sio+Exsio Pass &amp; 5 Kits)</td></tr>
<tr><td>Tier II</td><td><code>emperor</code></td><td>Donator Tier 4 (7 Homes, 14 Auctions, 11 Custom Enchants, 2.0x Bank, Full Auto-Fish +40% Bait Save, Permanent Free Sio Pass &amp; 4 Kits)</td></tr>
<tr><td>Tier II</td><td><code>sovereign</code></td><td>Donator Tier 3 (5 Homes, 10 Auctions, 8 Custom Enchants, 1.5x Bank, Full Auto-Fish +30% Bait Save, Permanent /nick GUI &amp; 3 Kits)</td></tr>
<tr><td>Tier II</td><td><code>archon</code></td><td>Donator Tier 2 (4 Homes, 7 Auctions, 6 Custom Enchants, 1.2x Bank, Trident &amp; Depths Auto-Catch +20% Bait Save, Permanent 2 Kits)</td></tr>
<tr><td>Tier II</td><td><code>ascendant</code></td><td>Donator Tier 1 (3 Homes, 4 Auctions, 5 Custom Enchants, Trident Auto-Catch +10% Bait Save, Permanent Ascendant Kit)</td></tr>
<tr><td>Tier I</td><td><code>wanderer</code></td><td>Default Starting Citizen (Included Free: 3 Kingdoms, /k claim, /ah, /ce, Level 1–100)</td></tr>
</tbody>
</table></div>`,

        '21': `<h1>Spiritual Ascension: 10 Sequence Pathways</h1>
<p>Beyond material rank, citizens may ascend through 10 Sequence Pathways by achieving in-game milestones:</p>
<ol>
<li><strong>Sequence 9:</strong> The Seeker — Exploration of all 3 kingdom capitals.</li>
<li><strong>Sequence 8:</strong> The Artisan — Crafting 100 masterwork armaments.</li>
<li><strong>Sequence 7:</strong> The Tactician — Leading 10 successful kingdom skirmishes.</li>
<li><strong>Sequence 6:</strong> The Alchemist — Synthesizing 50 custom magic scrolls.</li>
<li><strong>Sequence 5:</strong> The Arbiter — Resolving territorial disputes honorably.</li>
<li><strong>Sequence 4:</strong> The Warlord — Inflicting over 100,000 damage in official wars.</li>
<li><strong>Sequence 3:</strong> The Grand Architect — Contributing 1,000,000 Rp to nexus upgrades.</li>
<li><strong>Sequence 2:</strong> The Archon — Reaching Level 100 with flawless honor.</li>
<li><strong>Sequence 1:</strong> The Sovereign Vanguard — Holding highest seasonal Battlepass rank.</li>
<li><strong>Sequence 0:</strong> The Ascended Divinity — The legendary champion of the civilization.</li>
</ol>`,

        '22': `<h1>Crates Guide: Virtual Packet Animations & Pity Protection</h1>
<p><strong>ApexsionsCrates</strong> is the official treasure and lottery module within the Apexsions ecosystem. It delivers high-probability rewards, ultra-lightweight packet-based client animations, and persistent bad-luck protection.</p>
<hr>
<h3>Zero-Lag Virtual Packet Architecture</h3>
<ul>
<li><strong>PacketEvents &amp; ProtocolLib Manipulation:</strong> Entire opening roulette animations and spinning prize displays are transmitted directly as virtual display entities to the client connection.</li>
<li><strong>Zero Server Load:</strong> These virtual entities are never registered to the server world entity tracker, allowing dozens of simultaneous crate unboxings without affecting server MSPT (maintaining a locked 20.0 TPS).</li>
<li><strong>Dynamic Holograms:</strong> In-world crate blocks display real-time holographic titles, rarity tiers, and personal key balances.</li>
<li><strong>Dramatic Audio-Visuals:</strong> Experience authentic roulette tick sound cues decelerating smoothly before locking onto winning loot.</li>
</ul>
<hr>
<h3>Persistent Bad-Luck Protection (Pity System)</h3>
<ul>
<li><strong>UUID-Indexed Data:</strong> Every opening is tracked permanently per player UUID in the database.</li>
<li><strong>Guaranteed Pity Threshold:</strong> Should a citizen not hit a Legendary or Apex reward within a set number of attempts, the system guarantees a top-tier item drop on the subsequent opening!</li>
<li><strong>Diverse Reward Classes:</strong> Mythic enchanted weapons (ApexsionsCustomEnchants), direct fiat and diamond deposits (ApexsionsEconomyAPI), seasonal pass EXP (ApexsionsBattlepass), and higher-tier crate keys.</li>
</ul>`,

        '23': `<h1>Dual-Currency Key Shop (/crateshop) & Milestone Rewards</h1>
<p>To preserve competitive fairness across all player tiers, crate keys can be earned via active gameplay, civilization milestones, or purchased through the integrated dual-currency store.</p>
<hr>
<h3>Dual-Currency Key Shop (/crateshop)</h3>
<ul>
<li><strong>Access Command:</strong> Open the interactive purchasing menu via:
<div class="apx-code-block-wrap"><pre><code>/crateshop</code></pre></div></li>
<li><strong>Two Economic Pathways:</strong>
  <ul>
    <li><strong>Standard Keys (Rupiah):</strong> Daily and Adventurer keys are purchasable using currency earned from mining and harvesting (<strong>Rupiah</strong>).</li>
    <li><strong>Elite &amp; Mystic Keys (Diamond):</strong> High-tier crates (Celestial, Mythic, Ancient) are purchasable using <strong>Diamond (💎)</strong>.</li>
  </ul>
</li>
<li><strong>Atomic Safety:</strong> All transactions are executed through <code>ApexsionsEconomyAPI</code> atomic locks, preventing double-spending and guaranteeing immediate inventory delivery.</li>
</ul>
<hr>
<h3>Cumulative Milestone Rewards</h3>
<ul>
<li>Citizens accumulate lifetime opening counts (e.g. 10x, 25x, 50x, 100x crate openings).</li>
<li>Milestone tiers yield free bonus rewards claimable anytime via <code>/crate</code> without consuming keys!</li>
</ul>`,

        '24': `<h1>Apexsions Fishing: Active Reel, AFK Sanctuaries & Gaussian Weight Formula</h1>
<p><strong>ApexsionsFishing</strong> introduces an authentic, immersive angling ecosystem featuring <strong>48 custom fish species</strong>, the interactive <strong>Fisch Minigame</strong> (Active Reel), <strong>3-class Hybrid Auto-Fish</strong>, <strong><code>/fishingarea</code> Boost + Community Aura</strong>, <strong>Daily Bounties (<code>/fish bounty</code>)</strong>, <strong>Derby Tournaments (<code>/fish derby</code>)</strong>, and <strong>Global Fishing Surge</strong>.</p>
<hr>
<h3>Fisch Minigame (Active Reel) vs <code>/fishingarea</code> Boost &amp; Community Aura</h3>
<ol>
<li><strong>Fisch Minigame (Active Reel):</strong> Players participate in an interactive line-tension minigame powered by rod Control &amp; Resilience stats. Keeping the catch bar locked yields faster reels, bonus EXP, rod passive triggers, and higher chances of trophy weights and rare mutations.</li>
<li><strong><code>/fishingarea</code> Boost &amp; Community Aura:</strong> Teleport directly to the WorldEdit-protected sanctuary via <code>/fishingarea</code> to fish safely from mobs while activating Area Boost and stacking Community Aura luck bonuses whenever players fish together.</li>
</ol>
<hr>
<h3>6-Tier Rarity &amp; Gaussian Weight Distribution</h3>
<p>Each fish caught bears an authentic species identity, catch biome, and realistic weight generated via Gaussian distribution curves:</p>
<div class="table-responsive mb-4"><table class="table fandom-stat-table">
<thead><tr><th>Rarity Tier</th><th>Catch Chance</th><th>Weight Range</th><th>Notable Species</th></tr></thead>
<tbody>
<tr><td><strong>COMMON</strong></td><td>35% - 20%</td><td>0.5 – 6.5 kg</td><td>Swamp Catfish, Pond Tilapia, Golden Carp</td></tr>
<tr><td><strong>UNCOMMON</strong></td><td>15% - 8%</td><td>2.0 – 9.0 kg</td><td>Red Snapper, Milkfish, Wild River Salmon</td></tr>
<tr><td><strong>RARE</strong></td><td>4.5% - 3.5%</td><td>10.0 – 50.0 kg</td><td>Bluefin Tuna, Giant Coral Grouper</td></tr>
<tr><td><strong>EPIC</strong></td><td>1.8% - 1.2%</td><td>40.0 – 220.0 kg</td><td>Solar Manta Ray, Blue Marlin, Barracuda</td></tr>
<tr><td><strong>LEGENDARY</strong></td><td>0.4% - 0.25%</td><td>150.0 – 800.0 kg</td><td>Coastal Juvenile Kraken, Baby Megalodon</td></tr>
<tr><td><strong>SECRET</strong></td><td>0.05% - 0.03%</td><td>500.0 – 2,000.0 kg</td><td>Primordial Sions Leviathan, Abyssal Monarch</td></tr>
</tbody>
</table></div>
<hr>
<h3>Weight-Appreciation Sell Value</h3>
<p>Fish valuation scales exponentially with physical size. Specimens approaching the maximum species threshold yield up to <strong>+50% bonus revenue</strong> upon delivery at the fish market!</p>`,

        '25': `<h1>Fishing Vault (/vault), Custom Rod Shop & Dynamic Fish Delivery</h1>
<p>Master anglers are outfitted with specialized storage infrastructure, magical auto-reeling rods, and dedicated civilization seafood exchanges.</p>
<hr>
<h3>Massive Fishing Vault Storage (/vault)</h3>
<ul>
<li><strong>30-Page Capacity:</strong> Each page provides 54 slots, offering a combined storage volume of up to <strong>1,620 fish specimens</strong>.</li>
<li><strong>Strict Validation Filter:</strong> Only accepts authentic Apexsions fish catches to preserve vault integrity and avoid clutter.</li>
<li><strong>Dual-Currency Page Unlocks (/fish vaultshop):</strong> Pages 2–5 unlocked with Rupiah; Pages 6–30 unlocked with Diamonds.</li>
</ul>
<hr>
<h3>Custom Rods &amp; 3-Class Hybrid Auto-Fish (<code>/fish shop</code> &amp; <code>/autofish</code>)</h3>
<ul>
<li><strong>48 Fish Species &amp; Fisch Minigame:</strong> All rods support all 48 custom fish species and the interactive Fisch tension minigame for bonus progression, weight, and mutations.</li>
<li><strong>Class 1 — Open Auto-Catch (All Players):</strong> <code>Steady Craft Rod</code> &amp; <code>Fortune Gilded Rod</code> support both Auto-Catch (<code>/autofish</code>) and Manual mode for every player using virtual bait quotas.</li>
<li><strong>Class 2 — Hybrid Rank Unlocks:</strong> <code>Trident Rod</code> unlocks Auto-Catch at <strong>Ascendant</strong> (+10% Bait Save), and <code>Rod of the Depths</code> unlocks Auto-Catch at <strong>Archon</strong> (+20% Bait Save &amp; +10% AFK Speed). <strong>Sovereign</strong> (+30% / +15%), <strong>Emperor</strong> (+40% / +20%), and <strong>Sions</strong> (+50% / +25%) enjoy full Hybrid Auto-Fish perks.</li>
<li><strong>Class 3 — Prestige Manual Fisch:</strong> <code>Destiny Rod</code> and <code>Heaven's Rod</code> remain pure active-skill Fisch rods with the widest control bars and signature mutation passives.</li>
</ul>
<hr>
<h3><code>/fishingarea</code> Community Aura, Daily Bounties, Derby &amp; Global Fishing Surge</h3>
<ul>
<li><strong><code>/fishingarea</code> Boost &amp; Community Aura:</strong> Fishing together inside <code>/fishingarea</code> grants Area Boost and cooperative Community Aura luck bonuses for everyone present.</li>
<li><strong>Daily Bounties (<code>/fish bounty</code>):</strong> Complete rotating daily species orders to earn bonus Rupiah, EXP, and angler progression.</li>
<li><strong>Derby Tournaments (<code>/fish derby</code>):</strong> Compete in scheduled server fishing derbies for heaviest catch trophies, podium ranks, and exclusive rewards.</li>
<li><strong>Global Fishing Surge:</strong> Non-P2W community booster (15m &amp; 30m Webstore packages) activating <strong>2x Luck</strong>, <strong>1.5x Weight</strong>, and <strong>1.5x Treasure/Book</strong> server-wide with global sponsor credit broadcast!</li>
<li><strong>Virtual Bait System (<code>/fish bait</code>) &amp; Top Angler (<code>/fish top</code>):</strong> Store virtual baits cleanly without inventory clutter and climb the 6-layer staff-exempt Top Angler leaderboard.</li>
</ul>`,

        '26': `<h1>RPG Combat System: Smart PvP Normalizer & 6-Tier Monster Ecosystem</h1>
<p>Apexsions implements a <strong>Unified Combat Engine</strong> featuring a mathematically balanced <strong>Smart PvP Normalizer</strong> and a <strong>6-Tier Dynamic Monster Progression</strong> system.</p>
<hr>
<h3>Smart PvP Normalizer (Skill-First Dual Balance)</h3>
<ul>
<li><strong>Dynamic Compression Ratio:</strong> During player-versus-player duels, the system compresses extreme damage and defense disparities from high-tier custom enchantments.</li>
<li><strong>Prevents One-Hit Kills:</strong> Ensures battles are determined by tactical strafing, parrying, weapon cooldown timing, and terrain positioning rather than pure gear imbalance.</li>
<li><strong>100% Uncompressed PvE:</strong> Against world bosses, wilderness monsters, and Raid Boss Valerius, your armaments operate at full 100% uncompressed power!</li>
</ul>
<hr>
<h3>6-Tier Dynamic Monster Scaling</h3>
<ul>
<li><strong>Tier 1: COMMON (1.0x):</strong> Vanilla standard nocturnal mobs.</li>
<li><strong>Tier 2: UNCOMMON (1.5x):</strong> Ash aura, heightened agility, iron-plated defense.</li>
<li><strong>Tier 3: RARE (2.5x):</strong> Blue flame aura, venomous strikes, heavy knockback.</li>
<li><strong>Tier 4: ELITE (4.0x):</strong> Lightning aura, minion summoners, arrow-deflective shielding.</li>
<li><strong>Tier 5: MYTHIC (7.0x):</strong> Golden aura regional mini-bosses with earthquake shockwaves.</li>
<li><strong>Tier 6: PRIMORDIAL (15.0x):</strong> Umbra void anomalies executing armor-bypassing true damage.</li>
</ul>
<p>Inspect your comprehensive attribute breakdown anytime via <code>/k profile</code>!</p>`,

        '27': `<h1>Realm Mechanics: Single-Player Sleep, /premium Auth & Anti-Exploit Security</h1>
<p>Server quality of life and rock-solid authoritative security are foundational pillars of the Apexsions ecosystem.</p>
<hr>
<h3>Single-Player Sleep Engine</h3>
<ul>
<li><strong>One Citizen Sleeps:</strong> Just one player resting in bed initiates a server-wide broadcast and smoothly transitions the world to dawn.</li>
<li><strong>Weather Normalization:</strong> Active downpours and lightning storms are instantly cleared to radiant daylight.</li>
</ul>
<hr>
<h3>Zero-Friction Auto-Login (/premium)</h3>
<ul>
<li>Original Minecraft accounts (Java &amp; Bedrock) can enable instant cryptographic verification via:
<div class="apx-code-block-wrap"><pre><code>/premium</code></pre></div></li>
<li>Features a 2-step verification protocol followed by a 1x kick by-design to bind official Mojang/Microsoft UUIDs, completely eliminating password prompts on future logins.</li>
</ul>
<hr>
<h3>Authoritative Server Security Suite</h3>
<ol>
<li><strong>ClaimProtectionListener:</strong> Uncompromising anti-griefing and container theft protection across claimed territories.</li>
<li><strong>Anti-Xray Mining Tracker:</strong> Statistical spike analysis identifying illicit ore-tracking texture packs.</li>
<li><strong>Redstone Watchdog:</strong> Automatically detects and suspends rapid redstone clock loops before server TPS is impacted.</li>
<li><strong>Movement &amp; Combat Guard:</strong> Comprehensive mitigation against fly hacks, reach exploitation, killaura, and malicious packet injection.</li>
</ol>`
    }
};
