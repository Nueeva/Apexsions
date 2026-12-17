<?php

/**
 * Apexsions Website — Master Minecraft Systems Seeder
 * Synchronizes Wiki categories, Wiki articles, Shop categories, and Shop packages
 * with the authoritative configuration of the Apexsions Minecraft server suite.
 */

require __DIR__ . '/../vendor/autoload.php';
$app = require_once __DIR__ . '/../bootstrap/app.php';
$kernel = $app->make(Illuminate\Contracts\Console\Kernel::class);
$kernel->bootstrap();

use Illuminate\Support\Facades\DB;
use Illuminate\Support\Carbon;

echo "==========================================================\n";
echo "   APEXSIONS — SYNCHRONIZING WEBSITE WITH MINECRAFT SERVER \n";
echo "==========================================================\n\n";

$now = Carbon::now();

// --------------------------------------------------------------------------
// 1. SHOP CATEGORIES & PACKAGES
// --------------------------------------------------------------------------
echo "[1/4] Synchronizing Shop Categories...\n";

$driver = DB::getDriverName();
if ($driver === 'sqlite') {
    DB::statement('PRAGMA foreign_keys = OFF;');
} else {
    DB::statement('SET FOREIGN_KEY_CHECKS=0;');
}

DB::table('shop_packages')->truncate();
DB::table('shop_categories')->truncate();

$shopCategories = [
    [
        'id' => 1,
        'name' => 'Rank Kasta Donatur',
        'slug' => 'rank-donatur',
        'icon' => 'bi bi-crown',
        'description' => 'Tingkatkan kasta dan kejayaan peradabanmu di realm Apexsions dengan benefit eksklusif, kit berkala, dan kasta permanen.',
        'position' => 1,
        'parent_id' => null,
        'cumulate_purchases' => false,
        'is_enabled' => true,
        'single_purchase' => false,
        'cumulate_strict' => false,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'id' => 2,
        'name' => 'Battlepass Musiman',
        'slug' => 'battlepass',
        'icon' => 'bi bi-trophy',
        'description' => 'Buka akses penuh ke 100 level jalur hadiah musiman, quests mingguan berlimpah, dan kosmetik langka.',
        'position' => 2,
        'parent_id' => null,
        'cumulate_purchases' => false,
        'is_enabled' => true,
        'single_purchase' => false,
        'cumulate_strict' => false,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'id' => 3,
        'name' => '💎 Diamond',
        'slug' => 'diamond',
        'icon' => 'bi bi-gem',
        'description' => 'Mata uang premium resmi peradaban Apexsions untuk transaksi eksklusif, kosmetik langka, dan item bergengsi (Rp 375/Diamond).',
        'position' => 3,
        'parent_id' => null,
        'cumulate_purchases' => false,
        'is_enabled' => true,
        'single_purchase' => false,
        'cumulate_strict' => false,
        'created_at' => $now,
        'updated_at' => $now,
    ],
];

foreach ($shopCategories as $cat) {
    DB::table('shop_categories')->insert($cat);
    echo "  -> Category added: {$cat['name']}\n";
}

echo "\n[2/4] Synchronizing Shop Packages...\n";

$shopPackages = [
    // =========================================================================
    // 1. ASCENDANT
    // =========================================================================
    [
        'category_id' => 1,
        'name' => 'Ascendant (Trial 30 Hari)',
        'short_description' => 'Awal pendakian peradaban. Paket Trial 30 Hari dengan bonus ekonomi dan limit esensial.',
        'description' => "### Hak Istimewa Kasta Ascendant (Trial 30 Hari)\n" .
            "- **Prefix Chat & Tab:** `[☘ ASCENDANT]` dengan warna hijau zamrud berkilau.\n" .
            "- **Maksimal Homes:** 3 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 4 Barang aktif di Auction House (`/ah` / `/lelang`).\n" .
            "- **Batas Custom Enchants:** Maksimal 5 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 2 Menit 15 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +3% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +5% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Hybrid Auto-Fish:** Buka Auto-Catch Trident Rod + 10% Hemat Umpan.\n" .
            "- **Masa Aktif:** 30 Hari (Berbatas Waktu).\n" .
            "- *Catatan:* Paket Trial tidak memperoleh Kit Permanen atau Uang Reward Satu Kali.",
        'position' => 1,
        'image' => 'package-ascendant.jpg',
        'price' => 20000,
        'commands' => json_encode(['lp user {player} parent addtemp ascendant 30d', 'lp user {player} permission settemp apexsions.rank.trial true 30d']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'name' => 'Ascendant (Trial 120 Hari)',
        'short_description' => 'Paket Trial 120 Hari (1 Season Penuh) Ascendant dengan diskon hemat untuk warga aktif peradaban.',
        'description' => "### Hak Istimewa Kasta Ascendant (Trial 120 Hari)\n" .
            "- **Mencakup:** Seluruh keuntungan kasta Ascendant Trial.\n" .
            "- **Maksimal Homes:** 3 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 4 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 5 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 2 Menit 15 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +3% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +5% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Hybrid Auto-Fish:** Buka Auto-Catch Trident Rod + 10% Hemat Umpan.\n" .
            "- **Masa Aktif:** 120 Hari (4 Bulan Penuh / 1 Season).",
        'position' => 2,
        'image' => 'package-ascendant.jpg',
        'price' => 45000,
        'commands' => json_encode(['lp user {player} parent addtemp ascendant 120d', 'lp user {player} permission settemp apexsions.rank.trial true 120d']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'name' => 'Ascendant (Permanen)',
        'short_description' => 'Kasta Ascendant seumur hidup dengan Kit Ascendant eksklusif dan saldo awal Rp 50.000.',
        'description' => "### Hak Istimewa Kasta Ascendant (PERMANEN)\n" .
            "- **Durasi:** Permanen Seumur Hidup (Tanpa Batas Waktu).\n" .
            "- **Mencakup:** SELURUH benefit Ascendant Trial.\n" .
            "- **Bonus Uang Satu Kali:** Rp 50.000 Saldo Server (Diberikan sekali, anti-duplikasi).\n" .
            "- **Akses Kit Eksklusif:** Ascendant Kit berkala (`/kits`).\n" .
            "- **Maksimal Homes:** 3 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 4 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 5 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 2 Menit 15 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +3% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +5% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Hybrid Auto-Fish:** Buka Auto-Catch Trident Rod + 10% Hemat Umpan.",
        'position' => 3,
        'image' => 'package-ascendant.jpg',
        'price' => 65000,
        'commands' => json_encode(['lp user {player} parent set ascendant', 'lp user {player} permission set apexsions.rank.permanent true', 'eco give {player} 50000']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // 2. ARCHON
    // =========================================================================
    [
        'category_id' => 1,
        'name' => 'Archon (Trial 30 Hari)',
        'short_description' => 'Kasta bangsawan agung Trial 30 Hari dengan perintah utilitas /craft, /enderchest, dan multiplier bank.',
        'description' => "### Hak Istimewa Kasta Archon (Trial 30 Hari)\n" .
            "- **Prefix Chat & Tab:** `[💎 ARCHON]` dengan gradien cyan kristal berkilau.\n" .
            "- **Maksimal Homes:** 4 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 7 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 6 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 2 Menit (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +5% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +8% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 1.2x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft` (Portable Workbench), `/enderchest` (`/ec`).\n" .
            "- **Hybrid Auto-Fish:** Buka Auto-Catch Trident & Rod of the Depths + 20% Hemat Umpan + 10% Cepat AFK.\n" .
            "- **Masa Aktif:** 30 Hari.",
        'position' => 4,
        'image' => 'package-archon.jpg',
        'price' => 40000,
        'commands' => json_encode(['lp user {player} parent addtemp archon 30d', 'lp user {player} permission settemp apexsions.rank.trial true 30d']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'name' => 'Archon (Trial 120 Hari)',
        'short_description' => 'Paket 120 Hari Archon dengan seluruh utilitas craft, enderchest, dan bunga bank 1.2x.',
        'description' => "### Hak Istimewa Kasta Archon (Trial 120 Hari)\n" .
            "- **Mencakup:** Seluruh keuntungan kasta Archon Trial.\n" .
            "- **Maksimal Homes:** 4 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 7 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 6 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 2 Menit (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +5% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +8% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 1.2x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/enderchest`.\n" .
            "- **Hybrid Auto-Fish:** Buka Auto-Catch Trident & Rod of the Depths + 20% Hemat Umpan + 10% Cepat AFK.\n" .
            "- **Masa Aktif:** 120 Hari (4 Bulan Penuh / 1 Season).",
        'position' => 5,
        'image' => 'package-archon.jpg',
        'price' => 95000,
        'commands' => json_encode(['lp user {player} parent addtemp archon 120d', 'lp user {player} permission settemp apexsions.rank.trial true 120d']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'name' => 'Archon (Permanen)',
        'short_description' => 'Archon Seumur Hidup! Termasuk Kit Archon, Kit Ascendant, dan bonus uang Rp 80.000.',
        'description' => "### Hak Istimewa Kasta Archon (PERMANEN)\n" .
            "- **Durasi:** Permanen Seumur Hidup.\n" .
            "- **Mencakup:** SELURUH keuntungan Archon Trial.\n" .
            "- **Bonus Uang Satu Kali:** Rp 80.000 Saldo Server (Diberikan sekali, anti-duplikasi).\n" .
            "- **Hierarki Kit:** Akses ke Archon Kit + Ascendant Kit (`/kits`).\n" .
            "- **Maksimal Homes:** 4 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 7 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 6 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 2 Menit (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +5% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +8% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 1.2x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/enderchest`.\n" .
            "- **Hybrid Auto-Fish:** Buka Auto-Catch Trident & Rod of the Depths + 20% Hemat Umpan + 10% Cepat AFK.",
        'position' => 6,
        'image' => 'package-archon.jpg',
        'price' => 135000,
        'commands' => json_encode(['lp user {player} parent set archon', 'lp user {player} permission set apexsions.rank.permanent true', 'eco give {player} 80000']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // 3. SOVEREIGN
    // =========================================================================
    [
        'category_id' => 1,
        'name' => 'Sovereign (Trial 30 Hari)',
        'short_description' => 'Penguasa kerajaan Trial 30 Hari dengan /anvil, /smithing, dan bunga bank 1.5x.',
        'description' => "### Hak Istimewa Kasta Sovereign (Trial 30 Hari)\n" .
            "- **Prefix Chat & Tab:** `[⚜ SOVEREIGN]` dengan gradien emas kemilau kerajaan.\n" .
            "- **Maksimal Homes:** 5 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 10 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 8 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 1 Menit 35 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +8% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +10% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 1.5x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/anvil`, `/smithing`, `/enderchest`.\n" .
            "- **Pemancingan:** Hybrid Auto-Fish penuh + 30% Hemat Umpan + 15% Cepat AFK.\n" .
            "- **Masa Aktif:** 30 Hari.",
        'position' => 7,
        'image' => 'package-sovereign.jpg',
        'price' => 75000,
        'commands' => json_encode(['lp user {player} parent addtemp sovereign 30d', 'lp user {player} permission settemp apexsions.rank.trial true 30d']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'name' => 'Sovereign (Trial 120 Hari)',
        'short_description' => 'Paket 120 Hari Sovereign dengan batas 5 homes, 10 lelang, dan 8 custom enchants.',
        'description' => "### Hak Istimewa Kasta Sovereign (Trial 120 Hari)\n" .
            "- **Mencakup:** Seluruh keuntungan kasta Sovereign Trial.\n" .
            "- **Maksimal Homes:** 5 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 10 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 8 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 1 Menit 35 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +8% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +10% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 1.5x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/anvil`, `/smithing`, `/enderchest`.\n" .
            "- **Pemancingan:** Hybrid Auto-Fish penuh + 30% Hemat Umpan + 15% Cepat AFK.\n" .
            "- **Masa Aktif:** 120 Hari (4 Bulan Penuh / 1 Season).",
        'position' => 8,
        'image' => 'package-sovereign.jpg',
        'price' => 180000,
        'commands' => json_encode(['lp user {player} parent addtemp sovereign 120d', 'lp user {player} permission settemp apexsions.rank.trial true 120d']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'name' => 'Sovereign (Permanen)',
        'short_description' => 'Sovereign Seumur Hidup! Termasuk Nickname GUI, Kit Sovereign/Archon/Ascendant, dan uang Rp 120.000.',
        'description' => "### Hak Istimewa Kasta Sovereign (PERMANEN)\n" .
            "- **Durasi:** Permanen Seumur Hidup.\n" .
            "- **Mencakup:** SELURUH keuntungan Sovereign Trial.\n" .
            "- **Bonus Uang Satu Kali:** Rp 120.000 Saldo Server (Diberikan sekali, anti-duplikasi).\n" .
            "- **Fitur Nickname:** Akses Nickname GUI (`/nick`). Dapat menggunakan nama samaran (Tanpa edit warna).\n" .
            "- **Hierarki Kit:** Akses ke Sovereign Kit + Archon Kit + Ascendant Kit (`/kits`).\n" .
            "- **Maksimal Homes:** 5 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 10 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 8 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 1 Menit 35 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +8% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +10% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 1.5x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/anvil`, `/smithing`, `/enderchest`.\n" .
            "- **Pemancingan:** Hybrid Auto-Fish penuh + 30% Hemat Umpan + 15% Cepat AFK.",
        'position' => 9,
        'image' => 'package-sovereign.jpg',
        'price' => 250000,
        'commands' => json_encode(['lp user {player} parent set sovereign', 'lp user {player} permission set apexsions.rank.permanent true', 'eco give {player} 120000']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // 4. EMPEROR
    // =========================================================================
    [
        'category_id' => 1,
        'name' => 'Emperor (Trial 30 Hari)',
        'short_description' => 'Kaisar perang agung Trial 30 Hari dengan /repair, /feed (5m cd), /hat, dan bunga bank 2.0x.',
        'description' => "### Hak Istimewa Kasta Emperor (Trial 30 Hari)\n" .
            "- **Prefix Chat & Tab:** `[⚔ EMPEROR]` dengan gradien merah rubi membara.\n" .
            "- **Maksimal Homes:** 7 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 14 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 11 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 1 Menit 10 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +12% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +14% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 2.0x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/anvil`, `/smithing`, `/repair`, `/feed` (Cooldown 5 Menit), `/hat`, `/enderchest`.\n" .
            "- **Pemancingan:** Hybrid Auto-Fish penuh + 40% Hemat Umpan + 20% Cepat AFK.\n" .
            "- **Masa Aktif:** 30 Hari.",
        'position' => 10,
        'image' => 'package-emperor.jpg',
        'price' => 135000,
        'commands' => json_encode(['lp user {player} parent addtemp emperor 30d', 'lp user {player} permission settemp apexsions.rank.trial true 30d']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'name' => 'Emperor (Trial 120 Hari)',
        'short_description' => 'Paket 120 Hari Emperor dengan 7 homes, 14 lelang, 11 enchants, dan bunga bank 2.0x.',
        'description' => "### Hak Istimewa Kasta Emperor (Trial 120 Hari)\n" .
            "- **Mencakup:** Seluruh keuntungan kasta Emperor Trial.\n" .
            "- **Maksimal Homes:** 7 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 14 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 11 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 1 Menit 10 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +12% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +14% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 2.0x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/anvil`, `/smithing`, `/repair`, `/feed`, `/hat`, `/enderchest`.\n" .
            "- **Pemancingan:** Hybrid Auto-Fish penuh + 40% Hemat Umpan + 20% Cepat AFK.\n" .
            "- **Masa Aktif:** 120 Hari (4 Bulan Penuh / 1 Season).",
        'position' => 11,
        'image' => 'package-emperor.jpg',
        'price' => 320000,
        'commands' => json_encode(['lp user {player} parent addtemp emperor 120d', 'lp user {player} permission settemp apexsions.rank.trial true 120d']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'name' => 'Emperor (Permanen)',
        'short_description' => 'Emperor Seumur Hidup! Gratis Sio Pass musim ini, diskon 10% musim depan, Kit Emperor s/d Ascendant, dan uang Rp 180.000.',
        'description' => "### Hak Istimewa Kasta Emperor (PERMANEN)\n" .
            "- **Durasi:** Permanen Seumur Hidup.\n" .
            "- **Mencakup:** SELURUH keuntungan Emperor Trial.\n" .
            "- **Bonus Uang Satu Kali:** Rp 180.000 Saldo Server (Diberikan sekali, anti-duplikasi).\n" .
            "- **Keistimewaan BattlePass:**\n" .
            "  - **Musim Berjalan:** Gratis Membuka Akses **Sio Pass** di musim aktif saat ini!\n" .
            "  - **Musim Mendatang:** Diskon Khusus **10%** untuk setiap pembelian Sio Pass musim baru.\n" .
            "- **Fitur Nickname:** Akses Nickname GUI (`/nick`) dengan kustomisasi warna solid (Gradien tidak diizinkan).\n" .
            "- **Hierarki Kit:** Akses ke Emperor Kit + Sovereign Kit + Archon Kit + Ascendant Kit (`/kits`).\n" .
            "- **Maksimal Homes:** 7 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 14 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 11 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** 1 Menit 10 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +12% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +14% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 2.0x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/anvil`, `/smithing`, `/repair`, `/feed` (Cooldown 5 Menit), `/hat`, `/enderchest`.\n" .
            "- **Pemancingan:** Hybrid Auto-Fish penuh + 40% Hemat Umpan + 20% Cepat AFK.",
        'position' => 12,
        'image' => 'package-emperor.jpg',
        'price' => 450000,
        'commands' => json_encode(['lp user {player} parent set emperor', 'lp user {player} permission set apexsions.rank.permanent true', 'abp pass grant {player} sio', 'eco give {player} 180000']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // 5. SIONS
    // =========================================================================
    [
        'category_id' => 1,
        'name' => 'Sions (Trial 30 Hari)',
        'short_description' => 'Puncak peradaban Trial 30 Hari dengan 10 homes, 20 lelang, 15 enchants, RTP 50s, dan bunga bank 3.0x.',
        'description' => "### Hak Istimewa Kasta Sions (Trial 30 Hari)\n" .
            "- **Prefix Chat & Tab:** `[✦ SIONS ✦]` dengan gradien Cyan-Emas Ultra Elegan.\n" .
            "- **Maksimal Homes:** 10 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 20 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 15 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** Hanya 50 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +17% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +20% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 3.0x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/anvil`, `/smithing`, `/repair`, `/feed` (Cooldown 3 Menit), `/hat`, `/enderchest`.\n" .
            "- **Pemancingan:** Hybrid Auto-Fish penuh + 50% Hemat Umpan + 25% Cepat AFK.\n" .
            "- **Masa Aktif:** 30 Hari.",
        'position' => 13,
        'image' => 'package-sions.jpg',
        'price' => 225000,
        'commands' => json_encode(['lp user {player} parent addtemp sions 30d', 'lp user {player} permission settemp apexsions.rank.trial true 30d']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'name' => 'Sions (Trial 120 Hari)',
        'short_description' => 'Paket 120 Hari Sions: Pengalaman puncak kasta peradaban Apexsions.',
        'description' => "### Hak Istimewa Kasta Sions (Trial 120 Hari)\n" .
            "- **Mencakup:** Seluruh keuntungan kasta Sions Trial.\n" .
            "- **Maksimal Homes:** 10 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 20 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 15 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** Hanya 50 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +17% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +20% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 3.0x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/anvil`, `/smithing`, `/repair`, `/feed` (Cooldown 3 Menit), `/hat`, `/enderchest`.\n" .
            "- **Pemancingan:** Hybrid Auto-Fish penuh + 50% Hemat Umpan + 25% Cepat AFK.\n" .
            "- **Masa Aktif:** 120 Hari (4 Bulan Penuh / 1 Season).",
        'position' => 14,
        'image' => 'package-sions.jpg',
        'price' => 550000,
        'commands' => json_encode(['lp user {player} parent addtemp sions 120d', 'lp user {player} permission settemp apexsions.rank.trial true 120d']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'name' => 'Sions (Permanen)',
        'short_description' => 'Status Puncak Apexsions! Buka Sio & Exsio Pass musim ini, diskon 15% musim depan, seluruh Kit, dan uang Rp 300.000.',
        'description' => "### Hak Istimewa Kasta Sions (PERMANEN - PUNCAK DONATUR)\n" .
            "- **Durasi:** Permanen Seumur Hidup.\n" .
            "- **Mencakup:** SELURUH keuntungan Sions Trial dan semua tingkatan kasta di bawahnya.\n" .
            "- **Bonus Uang Satu Kali:** Rp 300.000 Saldo Server (Diberikan sekali, anti-duplikasi).\n" .
            "- **Keistimewaan BattlePass:**\n" .
            "  - **Musim Berjalan:** Gratis Membuka Akses **Sio Pass + Exsio Pass** musim ini!\n" .
            "  - **Musim Mendatang:** Diskon Eksklusif **15%** untuk pembelian Sio Pass dan Exsio Pass setiap musim baru.\n" .
            "- **Fitur Nickname:** Akses Penuh Nickname GUI (`/nick`) dengan seluruh pilihan warna dan gradien animasi.\n" .
            "- **Hierarki Kit Penuh:** Akses ke Sions Kit + Emperor Kit + Sovereign Kit + Archon Kit + Ascendant Kit (`/kits`).\n" .
            "- **Maksimal Homes:** 10 Homes (`/sethome`).\n" .
            "- **Batas Listing Lelang:** 20 Barang aktif di Auction House (`/ah`).\n" .
            "- **Batas Custom Enchants:** Maksimal 15 Sihir Kustom per item.\n" .
            "- **Cooldown RTP:** Hanya 50 Detik (`/rtp` / `/tpr`).\n" .
            "- **Bonus Jual Shop:** +17% Harga jual komoditas di Toko Kerajaan (`/shop`).\n" .
            "- **Bonus EXP Level:** +20% Pengganda kenaikan EXP Level Karakter.\n" .
            "- **Imbal Hasil Deposito Bank:** 3.0x Multiplier Bunga Bank (`/bank`).\n" .
            "- **Perintah Utilitas:** `/craft`, `/anvil`, `/smithing`, `/repair`, `/feed` (Cooldown 3 Menit), `/hat`, `/enderchest`.\n" .
            "- **Pemancingan:** Hybrid Auto-Fish penuh + 50% Hemat Umpan + 25% Cepat AFK.",
        'position' => 15,
        'image' => 'package-sions.jpg',
        'price' => 800000,
        'commands' => json_encode(['lp user {player} parent set sions', 'lp user {player} permission set apexsions.rank.permanent true', 'abp pass grant {player} exsio', 'abp pass grant {player} sio', 'eco give {player} 300000']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // 6. BATTLEPASS MUSIMAN
    // =========================================================================
    [
        'category_id' => 2,
        'name' => 'Sio Pass',
        'short_description' => 'Akses 100 level jalur hadiah musiman Sio Pass dan quests mingguan eksklusif.',
        'description' => "### Hak Istimewa Sio Pass (Civilization Battlepass Season)\n" .
            "- **Akses 100 Level Premium:** Membuka seluruh tier hadiah jalur emas (Gold Track) level 1 s/d 100.\n" .
            "- **Quests Eksklusif:** Akses ke Quests Harian & Mingguan berhadiah Apex Coins serta material langka.\n" .
            "- **EXP Boost:** Pengganda perolehan EXP Pass sebesar +25% dari setiap aktivitas peradaban.\n" .
            "- **Akses EXP Shop:** Hak berbelanja di Rotating EXP Shop dengan penawaran diskon musiman (`/abp`).\n" .
            "- **Perlindungan Akun:** Diskon otomatis server-side untuk pemegang rank Emperor (10%) & Sions (15%).",
        'position' => 1,
        'image' => 'package-sio-pass.jpg',
        'price' => 45000,
        'commands' => json_encode(['abp pass grant {player} sio']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 2,
        'name' => 'Exsio Pass',
        'short_description' => 'Tier tertinggi! Membeli Exsio Pass otomatis membuka Sio Pass + 20 Level Skip dan Kosmetik Mitos.',
        'description' => "### Hak Istimewa Exsio Pass (Ultimate Battlepass Season)\n" .
            "> **PENTING:** Membeli Exsio Pass otomatis membuka **Sio Pass** dan seluruh keuntungannya!\n\n" .
            "- **Termasuk Sio Pass Penuh:** Membuka seluruh 100 tier hadiah jalur emas Sio Pass.\n" .
            "- **Instan Level Skip:** Langsung melompat +20 Level BattlePass awal secara instan.\n" .
            "- **Kosmetik Mitos Musiman:** Sayap Kosmetik Eksklusif, Partikel Aura Mitos, dan Gelar Chat Unik.\n" .
            "- **Bonus Tunai Langsung:** Tambahan Rp 50.000 saldo in-game dan Crate Keys langsung ke inventory.\n" .
            "- **Perlindungan Akun:** Diskon otomatis server-side 15% untuk pemegang rank Sions Permanen.",
        'position' => 2,
        'image' => 'package-exsio-pass.jpg',
        'price' => 85000,
        'commands' => json_encode(['abp pass grant {player} exsio', 'abp pass grant {player} sio', 'abp level add {player} 20', 'eco give {player} 50000']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // 7. PAKET DIAMOND PREMIUM RESMI (1 Diamond = Rp 375)
    // =========================================================================
    [
        'category_id' => 3,
        'name' => '40 Diamond 💎',
        'short_description' => 'Paket Starter 40 Diamond premium untuk peradaban Apexsions.',
        'description' => "### 💎 40 Diamond Premium Apexsions\n" .
            "- **Mata Uang:** Diamond resmi server Apexsions (ApexsionsEconomy).\n" .
            "- **Jumlah:** 40 💎 Diamond.\n" .
            "- **Rasio Resmi:** Rp 375 per Diamond.\n" .
            "- **Penggunaan:** Transaksi premium, kosmetik eksklusif, auction premium, dan lelang pasar bebas.\n" .
            "- **Aktivasi:** Otomatis ditambahkan ke saldo in-game via delivery daemon.",
        'position' => 1,
        'image' => 'package-diamond-40.jpg',
        'price' => 15000,
        'commands' => json_encode(['ecoadmin give {player} 40 diamond']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'name' => '80 Diamond 💎',
        'short_description' => 'Paket Hemat 80 Diamond untuk transaksi peradaban dan perlengkapan.',
        'description' => "### 💎 80 Diamond Premium Apexsions\n" .
            "- **Mata Uang:** Diamond resmi server Apexsions (ApexsionsEconomy).\n" .
            "- **Jumlah:** 80 💎 Diamond.\n" .
            "- **Rasio Resmi:** Rp 375 per Diamond.\n" .
            "- **Penggunaan:** Transaksi premium, kosmetik eksklusif, auction premium, dan lelang pasar bebas.\n" .
            "- **Aktivasi:** Otomatis ditambahkan ke saldo in-game via delivery daemon.",
        'position' => 2,
        'image' => 'package-diamond-80.jpg',
        'price' => 30000,
        'commands' => json_encode(['ecoadmin give {player} 80 diamond']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'name' => '160 Diamond 💎',
        'short_description' => 'Paket Ksatria 160 Diamond untuk dominasi ekonomi peradaban.',
        'description' => "### 💎 160 Diamond Premium Apexsions\n" .
            "- **Mata Uang:** Diamond resmi server Apexsions (ApexsionsEconomy).\n" .
            "- **Jumlah:** 160 💎 Diamond.\n" .
            "- **Rasio Resmi:** Rp 375 per Diamond.\n" .
            "- **Penggunaan:** Transaksi premium, kosmetik eksklusif, auction premium, dan lelang pasar bebas.\n" .
            "- **Aktivasi:** Otomatis ditambahkan ke saldo in-game via delivery daemon.",
        'position' => 3,
        'image' => 'package-diamond-160.jpg',
        'price' => 60000,
        'commands' => json_encode(['ecoadmin give {player} 160 diamond']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'name' => '320 Diamond 💎',
        'short_description' => 'Paket Bangsawan 320 Diamond untuk ekspansi kerajaan dan lelang.',
        'description' => "### 💎 320 Diamond Premium Apexsions\n" .
            "- **Mata Uang:** Diamond resmi server Apexsions (ApexsionsEconomy).\n" .
            "- **Jumlah:** 320 💎 Diamond.\n" .
            "- **Rasio Resmi:** Rp 375 per Diamond.\n" .
            "- **Penggunaan:** Transaksi premium, kosmetik eksklusif, auction premium, dan lelang pasar bebas.\n" .
            "- **Aktivasi:** Otomatis ditambahkan ke saldo in-game via delivery daemon.",
        'position' => 4,
        'image' => 'package-diamond-320.jpg',
        'price' => 120000,
        'commands' => json_encode(['ecoadmin give {player} 320 diamond']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'name' => '640 Diamond 💎',
        'short_description' => 'Paket Kaisar 640 Diamond untuk dominasi ekonomi dan prestise tinggi.',
        'description' => "### 💎 640 Diamond Premium Apexsions\n" .
            "- **Mata Uang:** Diamond resmi server Apexsions (ApexsionsEconomy).\n" .
            "- **Jumlah:** 640 💎 Diamond.\n" .
            "- **Rasio Resmi:** Rp 375 per Diamond.\n" .
            "- **Penggunaan:** Transaksi premium, kosmetik eksklusif, auction premium, dan lelang pasar bebas.\n" .
            "- **Aktivasi:** Otomatis ditambahkan ke saldo in-game via delivery daemon.",
        'position' => 5,
        'image' => 'package-diamond-640.jpg',
        'price' => 240000,
        'commands' => json_encode(['ecoadmin give {player} 640 diamond']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'name' => '1.200 Diamond 💎',
        'short_description' => 'Paket Sultan 1.200 Diamond terlengkap untuk menguasai pasar ekonomi Apexsions.',
        'description' => "### 💎 1.200 Diamond Premium Apexsions\n" .
            "- **Mata Uang:** Diamond resmi server Apexsions (ApexsionsEconomy).\n" .
            "- **Jumlah:** 1.200 💎 Diamond.\n" .
            "- **Rasio Resmi:** Rp 375 per Diamond.\n" .
            "- **Penggunaan:** Transaksi premium, kosmetik eksklusif, auction premium, dan lelang pasar bebas.\n" .
            "- **Aktivasi:** Otomatis ditambahkan ke saldo in-game via delivery daemon.",
        'position' => 6,
        'image' => 'package-diamond-1200.jpg',
        'price' => 450000,
        'commands' => json_encode(['ecoadmin give {player} 1200 diamond']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'name' => 'XP Booster 2x (3 Hari)',
        'short_description' => 'Pengganda perolehan XP 2x lipat selama 72 jam penuh.',
        'description' => "Menggandakan seluruh perolehan XP (Leveling dan Battlepass) sebesar 200% selama 72 jam berturut-turut di seluruh server.",
        'position' => 7,
        'image' => null,
        'price' => 15000,
        'commands' => json_encode(['apexbooster give {player} xp 2 72h']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'name' => 'Economy Booster 1.5x (3 Hari)',
        'short_description' => 'Tingkatkan penghasilan Rupiah penjualan barang sebesar +50% selama 3 hari.',
        'description' => "Meningkatkan perolehan Rupiah dari hasil penjualan barang di `/sell` dan reward aktivitas sebesar +50% selama 72 jam.",
        'position' => 5,
        'image' => null,
        'price' => 20000,
        'commands' => json_encode(['apexbooster give {player} eco 1.5 72h']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'name' => 'Global Fishing Surge (15 Menit)',
        'short_description' => 'Booster komunitas non-P2W! Aktifkan 2x Luck, 1.5x Weight, dan 1.5x Treasure/Book server-wide selama 15 menit.',
        'description' => "### Global Fishing Surge — 15 Menit (Booster Komunitas Non-P2W)\n" .
            "- **Efek Server-Wide:** Mengaktifkan **2x Luck**, **1.5x Weight**, dan **1.5x Treasure/Book** bagi **seluruh pemain online** di server Apexsions.\n" .
            "- **Durasi Aktif:** 15 Menit penuh (otomatis memperpanjang durasi jika Surge sedang berjalan).\n" .
            "- **Kredit Donatur:** Siaran pengumuman (*broadcast*) global menampilkan nama akunmu sebagai sponsor Surge komunitas.\n" .
            "- **Adil & Non-P2W:** Semua warga — dari Wanderer hingga veteran — ikut menikmati pesta tangkapan ikan langka bersama.\n" .
            "- **Aktivasi:** Otomatis aktif di dalam game via delivery daemon.",
        'position' => 9,
        'image' => null,
        'price' => 15000,
        'commands' => json_encode(['fish surge start 15 {player}']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'name' => 'Global Fishing Surge (30 Menit)',
        'short_description' => 'Booster komunitas non-P2W hemat! Aktifkan 2x Luck, 1.5x Weight, dan 1.5x Treasure/Book server-wide selama 30 menit.',
        'description' => "### Global Fishing Surge — 30 Menit (Booster Komunitas Non-P2W)\n" .
            "- **Efek Server-Wide:** Mengaktifkan **2x Luck**, **1.5x Weight**, dan **1.5x Treasure/Book** bagi **seluruh pemain online** di server Apexsions.\n" .
            "- **Durasi Aktif:** 30 Menit penuh (lebih hemat dibanding paket 15 menit; durasi otomatis menumpuk bila Surge sedang berjalan).\n" .
            "- **Kredit Donatur:** Siaran pengumuman (*broadcast*) global menampilkan nama akunmu sebagai sponsor Surge komunitas.\n" .
            "- **Adil & Non-P2W:** Seluruh pemain di realm ikut merasakan panen ikan langka dan harta karun tanpa ketimpangan kompetitif.\n" .
            "- **Aktivasi:** Otomatis aktif di dalam game via delivery daemon.",
        'position' => 10,
        'image' => null,
        'price' => 25000,
        'commands' => json_encode(['fish surge start 30 {player}']),
        'has_quantity' => false,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
];

foreach ($shopPackages as $pkg) {
    DB::table('shop_packages')->insert($pkg);
    echo "  -> Package added: {$pkg['name']} (Rp " . number_format($pkg['price'], 0, ',', '.') . ")\n";
}

// --------------------------------------------------------------------------
// 2. WIKI CATEGORIES & PAGES
// --------------------------------------------------------------------------
echo "\n[3/4] Synchronizing Wiki Categories...\n";

DB::table('wiki_pages')->truncate();
DB::table('wiki_categories')->truncate();

$wikiCategories = [
    [
        'id' => 1,
        'icon' => 'bi bi-compass',
        'name' => 'Panduan Pemula & Perintah',
        'slug' => 'panduan-pemula',
        'position' => 1,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'id' => 2,
        'icon' => 'bi bi-shield-shaded',
        'name' => 'Tiga Kerajaan & Kedaulatan',
        'slug' => 'tiga-kerajaan',
        'position' => 2,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'id' => 3,
        'icon' => 'bi bi-coin',
        'name' => 'Ekonomi & Perdagangan',
        'slug' => 'ekonomi-perdagangan',
        'position' => 3,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'id' => 4,
        'icon' => 'bi bi-magic',
        'name' => 'Custom Enchants & Kits',
        'slug' => 'enchants-dan-kits',
        'position' => 4,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'id' => 5,
        'icon' => 'bi bi-trophy',
        'name' => 'Battlepass & Komunikasi',
        'slug' => 'battlepass-komunikasi',
        'position' => 5,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'id' => 6,
        'icon' => 'bi bi-crown',
        'name' => 'Hierarki Kasta Resmi',
        'slug' => 'hierarki-kasta',
        'position' => 6,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'id' => 7,
        'icon' => 'bi bi-box2-heart',
        'name' => 'Peti Karun & Undian (Crates)',
        'slug' => 'peti-karun-crates',
        'position' => 7,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'id' => 8,
        'icon' => 'bi bi-water',
        'name' => 'Ekosistem Bahari & Pemancingan',
        'slug' => 'pemancingan-fishing',
        'position' => 8,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'id' => 9,
        'icon' => 'bi bi-shield-check',
        'name' => 'Sistem Tempur RPG & Kedaulatan',
        'slug' => 'tempur-rpg-kedaulatan',
        'position' => 9,
        'is_enabled' => true,
        'created_at' => $now,
        'updated_at' => $now,
    ],
];

foreach ($wikiCategories as $cat) {
    DB::table('wiki_categories')->insert($cat);
    echo "  -> Category added: {$cat['name']}\n";
}

echo "\n[4/4] Synchronizing Wiki Detailed Articles...\n";

$wikiPages = [
    // =========================================================================
    // KATEGORI 1: PANDUAN PEMULA & PERINTAH (Cat ID: 1)
    // =========================================================================
    [
        'category_id' => 1,
        'position' => 1,
        'title' => 'Panduan 15 Menit Pertama Warga Baru (Zero-to-Hero Roadmap)',
        'slug' => 'panduan-15-menit-pertama',
        'content' => <<<MARKDOWN
# Panduan 15 Menit Pertama: Dari Pengelana Menjadi Warga Berdaulat

Selamat datang di **Apexsions: The Peak Civilizations**! Anda mungkin merasa semesta kerajaan ini begitu luas dan megah hingga bingung harus mulai dari mana. Jangan khawatir! Cukup ikuti peta jalan 15 menit berikut untuk langsung mandiri, memiliki rumah, dan mulai menghasilkan pundi-pundi Rupiah pertama Anda:

---

### ⏱ Menit 0–2: Tiba di Spawn & Buka Kompas Panduan (`/menu`)
1. Anda akan mendarat di pelataran agung **Spawn Nexus** dan otomatis menerima **Kompas Panduan Apexsions** di hotbar (slot 9).
2. Klik kanan kompas atau ketik `/menu` (bisa juga `/panduan`) untuk membuka **Menu Utama** — semua fitur (Kerajaan, Klaim, Toko, Memancing 3D, Hadiah Harian, Kosmetik) cukup 1 klik tanpa perlu hafal command!
3. Jangan lupa klaim bekal awal lewat tombol **Kit Awal (`/kits`)** dan ambil hadiah login hari pertama di **`/daily`**.

---

### ⏱ Menit 2–5: Menentukan Sumpah Kerajaan (`/k`)
Di Apexsions, kekuatan Anda berlipat ganda saat bergabung dengan salah satu dari Tiga Kerajaan Berdaulat. Klik ikon **Pilih Kerajaan** di `/menu` atau ketik `/k`:
- ☀️ **Zenithar (Puncak Cakrawala · Timur Laut):** Cocok untuk saudagar & duelist. Buff `+8%` Speed, `+15%` Luck, `+6%` Damage, **Royal Aegis** (`-20%` Damage masuk), diskon `30%` pajak lelang & bunga bank `+25%`.
- 🔥 **Solterra (Cadas Api · Timur):** Cocok untuk pejuang tempur & penambang berat. Buff `+15%` Total Damage, `+10%` Critical Damage, `+10%` Mining Speed, dan rasio jual ore tinggi (`30%`).
- 🌿 **Sylvamoor (Rimba Purba · Barat):** Cocok untuk bertahan hidup, petani, & pemancing. Buff `+2 HP` (11 Hati), `+15%` Defense Rimba, racun berhenti di 3 hati, `+12%` Luck, dan lahan anti-kering.

*Pilihlah kerajaan yang paling sesuai dengan gaya bermain favorit Anda!*

---

### ⏱ Menit 5–8: Menuju Alam Bebas Wilayah Kerajaan (`/rtp`)
1. Setelah bersumpah setia, jangan menghabiskan waktu berjalan kaki ratusan blok dari ibukota!
2. Klik **Jelajah Alam Liar** di `/menu` atau ketik:
   ```text
   /rtp
   ```
3. Sistem `ApexsionsCore` otomatis mencarikan koordinat aman tepat di dalam wilayah kerajaan pilihan Anda.

> **Catatan Fase 1 (Segel Conclave):** Pada awal musim (Fase 1), gerbang menuju **Nether (*Cinder Veil*)** dan **The End (*Fractured Edge*)** disegel sementara oleh Aetherial Conclave agar seluruh kerajaan fokus membangun fondasi di Overworld terlebih dahulu sebelum segel dibuka bertahap pada Fase 2–4.

---

### ⏱ Menit 8–12: Tancapkan Panji Rumah Pertama Anda (/sethome)
1. Kumpulkan beberapa blok kayu pohon dan buatlah meja kerja (*Crafting Table*).
2. Bangun tempat berteduh sementara untuk melindungi diri dari monster malam.
3. Kunci koordinat markas Anda dengan mengetik:
   ```text
   /sethome rumah
   ```
4. Kapan pun Anda tersesat di alam liar atau selesai berpetualang, cukup ketik `/home rumah` untuk kembali seketika.

---

### ⏱ Menit 12–15: Menghasilkan Rupiah Pertama di Pasar (/sell)
1. Tebang kayu ekstra atau tambang batubara/besi di sekitar Anda.
2. Buka antarmuka penjualan kilat dengan perintah:
   ```text
   /sell
   ```
3. Masukkan item yang ingin dijual ke dalam keranjang. Saldo Rupiah (`Rp`) Anda akan bertambah secara instan!
4. Cek kekayaan Anda kapan saja dengan mengetik `/balance` atau `/money`.

---

### 🚀 Langkah Selanjutnya: Menuju Puncak Kejayaan
- **Tingkatkan Level Karakter:** Tambang bijih mulia dan lawan monster untuk menaikkan level 1–100 dan membuka **Gelar Sequence** bergengsi.
- **Klaim Wilayah Permanen:** Setelah kas Anda cukup, gunakan `/k claim` untuk mengunci tanah peradaban Anda dari segala bentuk penjarahan.
- **Jelajahi Altar Sihir:** Buka `/ce` atau `/enchanter` untuk memperkuat senjata Anda dengan 182 sihir Custom Enchantments!
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'position' => 2,
        'title' => 'Cara Bergabung ke Server Apexsions',
        'slug' => 'cara-bergabung',
        'content' => <<<MARKDOWN
# Cara Bergabung ke Server Apexsions

Apexsions adalah server peradaban Minecraft modular berarsitektur tinggi yang mendukung pemain **Java Edition** dan **Bedrock Edition** secara bersamaan (*Cross-Platform Geyser*).

---

### Informasi Alamat Server Resmi (Koneksi)

| Platform | Alamat Host / Domain | Port Server | Versi Runtime Minecraft |
| :--- | :--- | :--- | :--- |
| **Java Edition** (PC / Mac / Linux) | `apexsions.com` | **`25565`** (Default) | **26.3** (Paper API) |
| **Bedrock Edition** (Android / iOS / Win10 / Console) | `apexsions.com` | **`19132`** (Default) | Versi Bedrock Terbaru |

---

### Langkah Mudah Menghubungkan Client

1. **Buka Minecraft Client:** Pastikan Anda menggunakan versi Minecraft **26.3** (Java Edition) atau Bedrock versi terbaru.
2. **Pilih Menu Multiplayer:** Klik tombol **Add Server** (Tambah Server).
3. **Masukkan Data Server Resmi:**
   - **Server Name:** Apexsions
   - **Server Address (Java & Bedrock):** `apexsions.com`
   - **Port:** Biarkan default (**`25565`** untuk Java, **`19132`** untuk Bedrock) tanpa perlu mengganti port.
4. **Masuk ke Dunia:** Klik **Join Server**. Anda akan disambut di Spawn Nexus peradaban utama.
5. **Klaim Bekal Awal:** Gunakan perintah `/kit starter` untuk langsung menerima perlengkapan dasar, perkakas perintis, dan buku panduan kerajaan.

---

### Autentikasi Tanpa Hambatan (/premium)
Untuk kenyamanan maksimal dan perlindungan identitas akun:
- **Akun Original Java & Bedrock:** Anda dapat mengaktifkan fitur autentikasi otomatis (*Zero-Friction Auto-Login*) menggunakan perintah `/premium`.
- Sistem menerapkan alur konfirmasi keamanan dua tahap dengan peringatan resiko, lalu melakukan **1x Kick By-Design** untuk mendaftarkan UUID otentik Anda secara permanen ke server otentikasi resmi Mojang / Microsoft.
- Setelah login ulang, Anda tidak perlu lagi mengetik kata sandi secara manual setiap kali bergabung ke server!

---

### Tampilan Bersih Khusus Bedrock (Bedrock Clean Scoreboard)
- Bagi pemain mobile dan console yang terhubung via Geyser-Spigot, server secara otomatis mengaktifkan pack scoreboard adaptif yang bersih dari artefak visual font kustom PC, memberikan kenyamanan antarmuka layar sentuh tanpa gangguan.

---

### Integrasi Web Platform & Profil Publik
- Akses portal web resmi peradaban di: [https://web.apexsions.com](https://web.apexsions.com).
- Profil publik pemain terlindungi dan dapat diakses menggunakan ID unik resmi: `https://web.apexsions.com/player/{uuid}`.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'position' => 3,
        'title' => 'Daftar Perintah Resmi Server (Commands Cheat Sheet)',
        'slug' => 'daftar-perintah-resmi',
        'content' => <<<MARKDOWN
# Daftar Perintah Resmi Server (Commands Cheat Sheet)

Seluruh perintah resmi terdaftar aktif dan aman di bawah 9 plugin modular ekosistem Apexsions. Server dilengkapi **Universal Essentials-Style PlayerResolver**, sehingga seluruh perintah yang membutuhkan target pemain (seperti transfer uang, kirim surat, atau barter) mendukung pencarian nama pemain online maupun offline dengan auto-completion tab cerdas!

---

### 1. Navigasi, Kenyamanan & Kedaulatan Dasar
- `/menu` (alias `/hub`, `/panduan`, `/guide`) — Membuka Menu Utama 1-klik ramah Java & Bedrock (gunakan `/menu compass` untuk mengambil ulang Kompas Panduan, atau `/menu status` untuk cek fase dunia).
- `/daily` — Mengklaim hadiah login harian bertingkat 7 hari (reset 00:00 WIB).
- `/events` — Membuka Kalender Event Live (Vote Party, Caravan, War, Fishing, Boss).
- `/spawn` atau `/lobby` — Teleportasi kembali ke titik pusat Spawn Nexus peradaban utama.
- `/rtp` — Teleportasi acak ke alam liar (*Wilderness*) yang aman di dalam wilayah kerajaanmu.
- `/claim` — Membuka GUI klaim lahan aman (16x16 blok) untuk melindungi bangunan dan peti.
- `/grave` & `/deathcoords` — Mengambil kembali item dari nisan kematian dan melacak koordinat kematian terakhir.
- `/cosmetics`, `/titles`, `/weapon` — Membuka lemari kosmetik 3D/VFX, gelar kehormatan, dan evolusi senjata legendaris.
- `/sethome <nama>` — Menandai koordinat rumah atau markas pribadi Anda.
- `/home <nama>` — Teleportasi kembali ke titik rumah yang telah ditandai.
- `/tpa <player>` — Mengirimkan permintaan teleportasi ramah ke pemain lain.
- `/tpaccept` — Menerima permintaan teleportasi yang masuk.
- `/sleep` — Melewatkan malam secara instan dengan siklus tidur tunggal (*Single-Player Sleep Engine*). Cukup 1 pemain yang tidur untuk mengubah malam menjadi pagi dan mereset badai!
- `/premium` — Mengaktifkan mode auto-login instan bagi pemilik akun Minecraft Original.

---

### 2. Kerajaan & Kedaulatan Wilayah (`ApexsionsCore`)
- `/kingdom` atau `/k` — Membuka GUI pemilihan dan status Tiga Kerajaan Berdaulat.
- `/k info [nama]` — Melihat status ibukota, buff aktif, dan raja kerajaan.
- `/k profile [player]` — Membuka profil RPG komprehensif, atribut tempur (HP, Defense, Strength, Speed, Crit), dan gelar kehormatan pemain.
- `/k claim` — Mengklaim chunk wilayah (16x16 blok) atas nama kerajaan Anda.
- `/k map` — Melihat radar wilayah dan perbatasan kerajaan di sekeliling Anda.
- `/k deposit <jumlah>` — Menyetorkan Rupiah ke kas perbendaharaan nexus kerajaan guna membayar pajak pemeliharaan wilayah (*upkeep*).

---

### 3. Ekonomi & Perdagangan (`ApexsionsEconomy` & `ApexsionsShop`)
- `/money` atau `/balance` atau `/bal` — Memeriksa saldo dompet ganda (Rupiah `Rp` & Diamond `💎`).
- `/pay <player> <jumlah>` — Mentransfer Rupiah secara instan dan aman ke pemain lain (mendukung pencarian pemain offline).
- `/trade <player>` — Membuka antarmuka barter dua arah yang dilindungi sistem escrow anti-scam.
- `/ah` — Membuka Pasar Lelang (Auction House) 24 jam.
- `/ah sell <harga>` — Mendaftarkan item yang sedang dipegang ke pasar lelang.
- `/shop` — Membuka katalog Toko Pasar Dinamis (*Dynamic Market*) dan Kontrak Dagang Kerajaan (*Royal Trade Contracts*).
- `/sell` — Menjual hasil tambang, panen, mob drop, atau ikan secara instan dengan harga dinamis.

---

### 4. Perlengkapan, Kit & Sihir (`ApexsionsCore` & `ApexsionsCustomEnchants`)
- `/kits` atau `/kit` — Membuka GUI daftar kit perlengkapan berkala Anda.
- `/kit preview <nama>` — Melihat pratinjau isi perlengkapan dan efek set bonus armor.
- `/enchanter` atau `/ce` — Membuka altar penempaan 182 Custom Enchantments (7 tingkatan kasta sihir).
- `/tinkerer` — Mengorbankan peralatan sihir bekas untuk ditukarkan menjadi serbuk rahasia (*Secret Dust*).

---

### 5. Peti Karun & Hadiah Undian (`ApexsionsCrates`)
- `/crateshop` atau `/keyshop` — Membuka Toko Kunci Peti Dual-Currency GUI (Rupiah & Diamond).
- `/crate` — Melihat daftar peti hadiah, status kunci virtual, dan progresi jaminan *Pity*.
- `/crate open <id>` — Membuka peti hadiah pilihan secara langsung.
- `/crate preview <id>` — Memeriksa daftar item hadiah, persentase peluang drop rate, dan tier kelangkaan.

---

### 6. Ekosistem Bahari & Pemancingan (`ApexsionsFishing`)
- `/fish` atau `/mancing` — Membuka Menu Utama Peradaban Memancing Apexsions.
- `/fishingarea` — Teleport cepat ke zona pemancingan komunitas dengan Boost Area & Aura Komunitas.
- `/autofish` — Menyalakan atau mematikan mode Hybrid Auto-Fish pada joran yang mendukung.
- `/vault` atau `/fishvault` — Membuka Fishing Vault (brankas ikan khusus hingga 30 halaman).
- `/fish shop` — Membuka Toko Joran Kustom (Auto-Catch, Hybrid Unlock Rank, & Prestise Manual Fisch).
- `/fish vaultshop` — Membuka Toko Pembelian & Peningkatan Halaman Brankas Ikan.
- `/fish sell` — Membuka Antarmuka Penjualan Ikan & Fish Delivery Market.
- `/fish bounty` — Melihat dan menyelesaikan Pesanan Harian ikan berhadiah Rupiah & EXP bonus.
- `/fish derby` — Memantau status, peringkat, dan hadiah Turnamen Derby pemancingan server.
- `/fish top` — Melihat Papan Peringkat Nelayan Terbaik (*Top Angler Leaderboard*).
- `/fish journal` — Membuka ensiklopedia 36 spesies ikan 3D dan rekor berat tangkapan Anda.
- `/fish bait` — Membuka Toko Kuota Umpan Virtual untuk memancing ikan langka.

---

### 7. Battlepass & Komunikasi (`ApexsionsBattlepass` & `ApexsionsChat`)
- `/abp` — Membuka antarmuka utama progres Battlepass musiman (100 tier hadiah).
- `/abp quests` — Memeriksa daftar misi harian dan mingguan Anda.
- `/abp shop` — Membuka Toko EXP Berputar mingguan.
- `/ch g` — Beralih ke Kanal Chat Global.
- `/ch k` — Beralih ke Kanal Chat Kerajaan (rahasia internal sesama warga).
- `/mail send <player> <pesan>` — Mengirimkan surat offline ke pemain lain.
- `/report <player> <alasan>` — Melaporkan indikasi kecurangan ke meja piket staf pengawas.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 1,
        'position' => 4,
        'title' => 'Sistem Progresi Level 1–100 & Gelar Peradaban',
        'slug' => 'progresi-level-dan-gelar',
        'content' => <<<MARKDOWN
# Sistem Progresi Level 1–100 & Gelar Peradaban

Sistem progresi level di Apexsions (`ApexsionsCore`) dirancang untuk menghargai setiap dedikasi pemain dalam membangun peradaban. Level pemain berjalan dari **Level 1 hingga Level 100**, dilengkapi dengan sistem gelar dinamis yang terikat pada kerajaan yang Anda bela, formula progresi atribut RPG, serta sistem penyeimbang pertempuran pintar (*Smart PvP Normalizer*).

---

### Sumber Perolehan Experience (XP)
1. **Pertambangan (Mining):** Menambang batu bara, tembaga, besi, emas murni, diamond, dan ancient debris memberikan limpahan XP peradaban.
2. **Pertempuran (Slaying):** Mengalahkan monster malam, raid pillager, serta boss monster di alam liar.
3. **Agraris (Farming):** Memanen gandum, wortel, tebu, dan nether wart dalam skala kerajaan.
4. **Ekosistem Bahari (Fishing):** Menangkap aneka ragam spesies ikan dari bioma air dan zona AFK peradaban.
5. **Pembangunan & Kedaulatan:** Menyetorkan sumber daya ke nexus kerajaan dan memenangkan pertempuran wilayah.

---

### Formula Progresi Atribut RPG & Diminishing Returns
Setiap kali level Anda naik, atribut tempur karakter Anda akan bertumbuh secara otomatis:
- **Health (Maksimal HP):** HP = 20.0 + (Level × 0.2). Pada Level 100, pemain mencapai 40 HP (20 bar Hati penuh).
- **Defense (Ketahanan Zirah):** Mengurangi persentase damage masuk menggunakan formula kurva saturasi non-linear: Reduksi = Defense / (Defense + 100). Mencegah efek kebal mutlak yang merusak sportivitas pertempuran.
- **Strength (Kekuatan Pukulan Fisik):** Meningkatkan base melee damage sebesar +0.5% per level.
- **Speed (Kelincahan Manuver):** Speed = 0.10 + (Level × 0.0005), memberikan peningkatan mobilitas tanpa memicu false-positive sistem anti-cheat.
- **Crit Chance & Crit Damage:** Peluang serangan kritikal ekstra yang dibatasi oleh batas atas aman (*soft cap*).
- **Prinsip Diminishing Returns:** Pertumbuhan stat tetap stabil namun kurva efisiensi melandai di level tinggi, menjamin pemain baru tetap memiliki peluang kompetitif melawan pemain veteran.

---

### Gelar Kehormatan Berdasarkan Kerajaan (Tiap 10 Level)

Setiap mencapai tonggak level baru, gelar kehormatan pada chat prefix Anda akan berevolusi secara otomatis:

| Level Tier | Gelar Zenithar (Solar) | Gelar Solterra (Crimson) | Gelar Sylvamoor (Azure) |
| :--- | :--- | :--- | :--- |
| **Lv. 1–10** | Acolyte of Zenith | Dune Wanderer | Sylvan Citizen |
| **Lv. 11–20** | Celestial Scout | Sun Scout | Grove Keeper |
| **Lv. 21–30** | Sky Warden | Terra Blade | Forest Warden |
| **Lv. 31–40** | Astral Knight | Solar Knight | Wild Knight |
| **Lv. 41–50** | Apex Templar | Flame Vanguard | Nature Commander |
| **Lv. 51–60** | Star Commander | Dune Warlord | Druidic Lord |
| **Lv. 61–70** | Solaris Archon | Solaris Champion | Verdant Archon |
| **Lv. 71–80** | ⚡ High Celestial ⚡ | 🔥 Sun Sovereign 🔥 | 🌿 Elder Guardian 🌿 |
| **Lv. 81–90** | 👑 Zenith Paragon 👑 | ⚔ Solterra Overlord ⚔ | ⚜ Sylvan Sovereign ⚜ |
| **Lv. 91–100** | ✦ EMPEROR OF ZENITHAR ✦ | ✦ LORD OF SOLTERRA ✦ | ✦ AVATAR OF SYLVAMOOR ✦ |

---

### Hadiah Milestone Level (/rewards)
Setiap kelipatan 10 level, Anda dapat mengklaim peti pusaka eksklusif melalui perintah `/rewards` yang berisi:
- Koin Rupiah Server dan Diamond murni.
- Buku Custom Enchantment tingkat Legendary & Fabled.
- Crate Keys langka & Voucher potongan pasar lelang.
- Cek profil atribut lengkap Anda kapan saja melalui perintah `/k profile`!
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // KATEGORI 2: TIGA KERAJAAN & KEDAULATAN (Cat ID: 2)
    // =========================================================================
    [
        'category_id' => 2,
        'position' => 1,
        'title' => 'Babad Sejarah: Runtuhnya Kekaisaran Sions & Eksodus Akbar (The Fall of Sions)',
        'slug' => 'babad-sejarah-tiga-mahkota',
        'content' => <<<MARKDOWN
# Babad Sejarah: Runtuhnya Kekaisaran Sions & Eksodus Akbar

> *"Dahulu kala, satu panji menaungi seluruh cakrawala. Namun ketika kecongkakan membuka celah ke dimensi kehampaan demi ambisi membebaskan diri dari ketergantungan kosmik, tanah leluhur runtuh ke dalam badai kehancuran. Dari kepulan abu Sions, bangsa fana membangun peradaban baru di bawah tatapan dewan abadi para penjaga cakrawala."*<br>
> — **Arsip Kosmik Aetherion, Kitab Babad Sions, Fragmen I: Canto Kehampaan**

---

### Kosmologi Tiga Lapis Realitas (The Three Layers of Reality)
Alam semesta Apexsions bertumpu pada keseimbangan tiga lapis realitas:
1. **Aetherion (Alam Atas / Absolute Order):** Dimensi keteraturan mutlak yang dihuni oleh The Aetherial Conclave (*Ancestor, Architect, Overseer, Warden, Herald*). Mereka tidak campur tangan dalam peperangan fana, melainkan menjaga stabilitas hukum semesta dan menjatuhkan anomali korupsi realitas.
2. **Benua Apexsions (Alam Fana / Equilibrium):** Dunia tempat manusia hidup, menambang, bercocok tanam, mendirikan kota, dan mengibarkan panji kedaulatan.
3. **Umbra (Dimensi Kegelapan / Absolute Chaos):** Jurang kehampaan purba tanpa bentuk. Energi Umbra sangat korosif dan menghancurkan apa pun yang disentuhnya.

---

### Era Keemasan Kekaisaran Sions (The Ancient Empire of Sions)
Berabad-abad silam, seluruh bentang alam benua Apexsions disatukan di bawah satu imperium tunggal yang mahaluas: **Kekaisaran Sions**. Tidak ada tembok pembatas antar-provinsi; peradaban berada pada puncak kejayaan, kemakmuran ekonomi, kemegahan arsitektur istana, dan ketertiban hukum yang harmonis.

Sepanjang sejarah berdirinya, Kekaisaran Sions memegang teguh satu hukum suci yang diwariskan turun-temurun: **dilarang keras menyentuh ilmu hitam maupun kekuatan gelap**. Bangsa Sions hidup murni mengandalkan ilmu keteknikan, sihir elemen alam, dan disiplin ksatria.

---

### Tragedi Kaisar Terakhir & Bencana Celah Umbra (The Dark Rift Cataclysm)
Namun, kedamaian abadi tersebut runtuh oleh ambisi sang Kaisar terakhir — bukan ketamakan, melainkan **The Promethean Hubris**. Para astronom dan arcanist Sions mendeteksi bahwa peradaban mereka diamati secara intensif oleh entitas-entitas dari dimensi atas (*Aetherion*). Dihantui ketakutan bahwa umat manusia selamanya hanya akan menjadi bidak kosmik, sang Kaisar memprakarsai proyek rahasia **Operasi Tabula Obscura**: memanfaatkan gelombang energi kehampaan dari Umbra — **The Void Resonance** — sebagai bahan bakar mandiri untuk membebaskan manusia dari ketergantungan kosmik.

Namun energi Umbra yang liar tidak dapat diikat oleh bejana buatan manusia. Pada malam ritual akbar aktivasi bejana fusi, segel pembatas dimensi hancur dan **The Dark Rift** terbuka lebar. Badai radiasi kehampaan menyapu ibukota dalam hitungan menit; istana emas amblas dan tenggelam ke dalam jurang, legiun dan warga ibukota bermutasi menjadi *The Corrupted Legion*, dan Kekaisaran Sions musnah dalam satu malam kelam. Sang Kaisar sendiri tertelan kutukan kehampaan dan menjadi entitas bayangan abadi di reruntuhan istana yang tenggelam. Dalam hitungan hari, air laut menerobos kawah amblas itu dan menelannya — episentrum bencana kini adalah **Laut Interdicta**, perairan dangkal di jantung benua tempat reruntuhan ibukota terbaring di bawah permukaan.

---

### Eksodus Akbar ke Tiga Penjuru Mata Angin (The Great Exodus)
Dari kepulan abu malapetaka itu, para penyintas yang tercerai-berai mengorganisasi diri dan melarikan diri ke tiga penjuru mata angin, melahirkan **Tiga Kerajaan Berdaulat** yang tegak hingga hari ini:

#### 1. Zenithar (Arah Timur Laut / Zenith) — Dinasti Kerajaan & Kavaleri Elit
Pihak yang berhasil mempertahankan diri di pusat istana adalah **keluarga dinasti kerajaan (Royal Bloodline)** bersama korps pengawal kehormatan kekaisaran. Membawa serta pusaka mahkota, kitab hukum tata krama, dan emas perbendaharaan, mereka bergerak ke **Arah Timur Laut** menuju punggungan puncak pegunungan bersalju cakrawala (*Zenith*). Di sana, mereka mendirikan *Solarium Spire Citadel*, memulihkan martabat kekaisaran, dan mengasah pasif **[Royal Discipline]** untuk menjaga kemurnian tata krama istana.

#### 2. Sylvamoor (Arah Barat) — Kaum Pekerja, Petani & Pembela Hayati
Penyintas yang bergerak ke **Arah Barat** adalah golongan rakyat pekerja keras: para buruh konstruksi, pengrajin batu, arsitek lapangan, dan petani lumbung kekaisaran, didampingi oleh prajurit garda rakyat (gabungan prajurit yang menguasai sihir alam dasar dan prajurit non-sihir yang tangguh). Menolak ambisi takhta yang telah menghancurkan tanah air mereka, mereka memasuki rimba kanopi purba dan pesisir samudra kristal, mendirikan *Eldergrove Sanctuary* dan menerima **[Nature's Blessing]** untuk hidup berdampingan selaras dengan alam dan Pohon Dunia.

#### 3. Solterra (Arah Timur, Pesisir Badlands) — Veteran Legiun & Pesulap Tempur
Kelompok yang mengarah ke **Arah Timur** adalah para prajurit veteran garis depan terkuat bekas legiun Sions bersama para **pesulap tempur agung (Magicians/Arcanists)**. Mereka sengaja menantang wilayah ekstrem di pesisir timur Laut Interdicta: badlands dan mesa membara, ngarai cadas, dan kaldera lahar tepi laut. Di sana mereka membangun benteng obsidian *Ignis Bastion Fortress*, menyulut pasif **[Battle Momentum]** yang memadukan kedahsyatan sihir elemen api dengan kekuatan fisik brutal tanpa ampun.

---

### Misteri Reruntuhan Terra Interdicta & Raid Boss Kaisar Valerius
Di jantung benua, di bawah perairan **Laut Interdicta** (episentrum purba di sekitar koordinat `X: 0, Z: 0`, kini tenggelam), terbentang zona terlarang: **Terra Interdicta** (Reruntuhan Episentrum Sions). Reruntuhan ibukota terbaring di dasar laut dangkal itu, diselimuti kabut anomali kegelapan, dan menolak klaim wilayah biasa.

Di kedalaman reruntuhan ini, bersemayam **Raid Boss Lv. 100: Valerius — Sang Kaisar Terakhir**, wujud bayangan terkutuk dari kaisar terakhir Sions. Menumbangkan Valerius menjamin drop **Kunci Void Kaisar (SionsBossKey)** untuk membuka peti shulker tahta purba, serta berpeluang menjatuhkan pedang pusaka dewa **ValeriusVoidblade** dan **Mahkota Dinasti Sions (CrownOfSions)**.

---

### Empat Dimensi, Segel Conclave & Kebangkitan Celah Umbra (Peta 4 Fase Season I)
Untuk mencegah tragedi Sions terulang, **The Aetherial Conclave** menetapkan pembukaan dimensi secara bertahap sepanjang siklus 120 hari Season I:

1. **Fase 1 — *Triarch Dawn* (Overworld · Segel Aktif):** Gerbang menuju **Nether (*The Cinder Veil*)** dan **The End (*The Fractured Edge*)** disegel sementara oleh Conclave. Ketiga kerajaan membangun ibukota, ekonomi, memancing 3D, serta menaklukkan ancaman Overworld & Terra Interdicta.
2. **Fase 2 — *Cinder Veil* (Nether Terbuka):** Segel lapisan kerak bawah terbuka. Pengelana menantang monster infernal Tier 4 demi mengumpulkan bahan langka penempaan sihir pelindung **Void Ward** dan relik **Aegis Stabilizer**.
3. **Fase 3 — *Fractured Edge & Umbra Rising* (The End & Korosi):** Kebocoran energi Umbra di sekitar Stronghold dan The End memancarkan kutukan **Void Corrosion** (*Korosi Kehampaan*) yang menggerogoti raga fana tanpa pelindung. Begitu *Corrupted Void Sovereign Drake* ditumbangkan, penyangga terluar realitas melemah dan celah-celah **Umbra** mulai melebar di alam liar benua — menuntut warga meracik penawar (**Aetherial Draught** & **Ritual of Equilibrium**).
4. **Fase 4 — *The Second Rift* (Dimensi Umbra):** Gerbang utama menuju ranah entropi **Umbra** terbuka penuh di Terra Interdicta sebagai klimaks pertempuran koalisi tiga kerajaan di penghujung musim.

---

### Ikrar Sumpah Warga Baru
Kini, setiap pengelana baru (*Wanderer*) yang menginjakkan kaki di tanah Apexsions harus memilih jalannya: Apakah Anda akan menjunjung martabat dinasti di **Zenithar**, menaklukkan cadas api di **Solterra**, atau merengkuh kedamaian rimba di **Sylvamoor**? Klik kanan **Kompas Panduan (`/menu`)** atau ketik `/k` di dalam game untuk mengikat sumpah!
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 2,
        'position' => 2,
        'title' => 'Ensiklopedia 3 Kerajaan Berdaulat & Kondisi Wilayah',
        'slug' => 'tiga-kerajaan-berdaulat',
        'content' => <<<MARKDOWN
# Ensiklopedia Tiga Kerajaan Berdaulat & Kondisi Wilayah

<div class="fandom-infobox">
    <div class="fandom-infobox-header">
        <h4 class="fandom-infobox-title">TIGA KERAJAAN BERDAULAT</h4>
        <div class="fandom-infobox-subtitle">Penerus Eksodus Kekaisaran Sions</div>
    </div>
    <div class="fandom-infobox-image">
        <img src="/assets/themes/apexsions/img/realm-showcase.jpg" alt="Bentang Alam Tiga Kerajaan Apexsions">
    </div>
    <table class="fandom-infobox-table">
        <tr><td class="fandom-infobox-label">Kerajaan 1</td><td class="fandom-infobox-value"><strong style="color: #fde047;">Zenithar</strong> (Arah Timur Laut • Dinasti Kerajaan Sions)</td></tr>
        <tr><td class="fandom-infobox-label">Kerajaan 2</td><td class="fandom-infobox-value"><strong style="color: #f87171;">Solterra</strong> (Arah Timur • Meritokrasi Militer &amp; Industri)</td></tr>
        <tr><td class="fandom-infobox-label">Kerajaan 3</td><td class="fandom-infobox-value"><strong style="color: #4ade80;">Sylvamoor</strong> (Arah Barat • Pekerja &amp; Pejuang Rimba)</td></tr>
        <tr><td class="fandom-infobox-label">Perairan Tengah</td><td class="fandom-infobox-value"><strong>Laut Interdicta</strong> (Terra Interdicta — reruntuhan Sions yang tenggelam)</td></tr>
        <tr><td class="fandom-infobox-label">Perintah Pilih</td><td class="fandom-infobox-value"><code>/k</code> atau <code>/kingdom choose</code></td></tr>
        <tr><td class="fandom-infobox-label">Pajak Wilayah</td><td class="fandom-infobox-value">Zenithar: 18% • Solterra: 20% • Sylvamoor: 15%</td></tr>
        <tr><td class="fandom-infobox-label">Biaya Perdagangan</td><td class="fandom-infobox-value">Internal: Bebas Pajak • Lintas Kerajaan: Dikenakan Tarif Transportasi</td></tr>
    </table>
</div>

Di Apexsions, tanah air terbagi menjadi tiga kerajaan otonom yang lahir dari Eksodus Akbar pasca runtuhnya Kekaisaran Sions. Setiap kerajaan memiliki fisiologi wilayah, filosofi peradaban, serta **Buff dan Debuff** resmi yang aktif secara otomatis di dalam game (`ApexsionsCore`).

---

### 1. Zenithar (Celestial & Solar Realm — Teritori Timur Laut)
*Penerus garis keturunan dinasti kekaisaran yang mempertahankan relik suci, pusat perbankan, dan menara peradaban di puncak langit cakrawala.*

- **Asal-Usul Eksodus:** Dinasti & keluarga kerajaan Sions serta kavaleri pengawal kehormatan istana yang melarikan diri ke arah Timur Laut.
- **Ibukota:** Solarium Spire Citadel
- **Koordinat Ibukota:** `world (3555, 64, -3765)`
- **Bioma Khas:** Sky Plains, High Peaks, Jagged Peaks
- **Gelar Raja Tertinggi:** *Monarch of the Sun* (Gelar Tertinggi Pemain: *✦ EMPEROR OF ZENITHAR ✦*)
- **Pajak Kas Wilayah:** 18% (Kas Pertahanan Solarium Spire & Pemeliharaan Nexus)
- **Karakteristik & Buff Resmi (In-Game):**
  - `+8%` Kecepatan Gerak (*Speed Boost*) — Kelincahan kavaleri elit istana.
  - `+15%` Keberuntungan (*Luck Boost*) — Berkah dinasti matahari & hoki jarahan harta karun.
  - **[Royal Discipline]** `+6%` Total Serangan & `+6%` Pertahanan Diri — Disiplin taktik pedang dan zirah emas istana.
  - `-25%` Reduksi Serangan Critical Musuh (*Aegis of the Sun*) — Perisai anti-crit mutlak peredam gaya tempur Solterra.
  - **Hak Istimewa Finansial:** Diskon 50% Pajak Lelang (`/ah`), Bunga Deposito Bank Pasif **+35%** (`/bank`), dan Diskon 15% Pembelian Blok Bangunan Megah di `/shop`.
- **Kelemahan & Debuff Fisik (In-Game):**
  - `+7%` Damage & Durasi Efek Racun (*Poison Vulnerability*) — Fisik bangsawan steril tidak kebal terhadap racun liar.
  - Biaya Tempa Anvil Sedikit Lebih Mahal (+1 Level EXP) — Penempaan barang mewah istana membutuhkan keahlian dan energi ekstra.

---

### 2. Solterra (Crimson Earth & Fire Empire — Teritori Timur, Pesisir Laut Interdicta)
*Kekaisaran perang perkasa bermahkotakan kaldera lahar tepi laut, mesa membara, dan ngarai cadas di pesisir timur Laut Interdicta.*

- **Asal-Usul Eksodus:** Para pesulap tempur agung (arcanists) serta prajurit veteran garis depan terkuat bekas legiun Sions yang bermigrasi ke arah Timur, ke pesisir badlands di tepi Laut Interdicta.
- **Ibukota:** Ignis Bastion Fortress
- **Koordinat Ibukota:** `world (1260, 64, -1590)`
- **Bioma Khas:** Desert, Badlands / Mesa, Savanna Plateau
- **Gelar Raja Tertinggi:** *Warlord of the Dunes* (Gelar Tertinggi Pemain: *✦ LORD OF SOLTERRA ✦*)
- **Pajak Kas Wilayah:** 20%
- **Karakteristik & Buff Resmi (In-Game):**
  - **[Battle Momentum]** `+15%` Total Serangan & `+10%` Serangan Kritis (*Critical Damage*) — Kedahsyatan sihir penghancur dan kekuatan fisik brutal.
  - `+10%` Kecepatan Menambang (*Mining Speed Boost*) — Pengalaman memecah cadas vulkanik dan obsidian.
  - `+2%` Pertahanan Diri (*Defense*).
  - Nilai Jual Ore Tinggi (Rasio jual bijih tambang stabil di 30% harga beli, di atas standar 20%) — Pusat penempaan senjata berat.
- **Kelemahan & Debuff Fisik (In-Game):**
  - `-2 HP` Maksimal Darah (Total 9 Hati) — Efek samping luka sihir panas dan kebiasaan bertarung tanpa armor pelindung penuh.
  - `+8%` Total Damage Diterima (*Damage Vulnerability*) — Kecerobohan agresif dalam duel.
  - `+7%` Laju Pengurangan Hunger Bar (*Exhaustion Rate*) — Suhu gurun yang membakar menguras kalori lebih cepat.
  - Tanaman & lahan pertanian lebih cepat mengering di tanah cadas.

---

### 3. Sylvamoor (Azure Crystal & Ocean Realm — Teritori Barat)
*Kerajaan suaka mandiri di tengah belantara kanopi purba, pohon dunia mistis, dan samudra kristal biru.*

- **Asal-Usul Eksodus:** Kaum buruh pekerja, pembangun, petani lumbung, serta prajurit garda rakyat (sihir alam dan non-sihir) yang mengungsi ke arah Barat.
- **Ibukota:** Eldergrove Sanctuary
- **Koordinat Ibukota:** `world (-4035, 64, 2610)`
- **Bioma Khas:** Old Growth Taiga, Jungle, Warm Ocean
- **Gelar Raja Tertinggi:** *Guardian of the World Tree* (Gelar Tertinggi Pemain: *✦ AVATAR OF SYLVAMOOR ✦*)
- **Pajak Kas Wilayah:** 15% (Sistem gotong-royong swadaya masyarakat)
- **Karakteristik & Buff Resmi (In-Game):**
  - **[Nature's Blessing]** `+2 HP` Maksimal Darah (Total 11 Hati) & `+12%` Keberuntungan (*Luck Boost*) — Daya tahan prima dan keselarasan dengan alam.
  - `+7%` Peluang Ekstra Drop Monster (*Mob Drop Rate*) — Keahlian membedah anatomi hasil buruan rimba.
  - `+8% Defense & 5% Reduksi Damage Masuk (~12.6% Total Defense)` — Perlindungan kulit pohon purba.
  - `-5%` Damage & Durasi Racun (*Poison Resistance*) — Penguasaan alkemi herbal dan penawar alami.
  - Kelembapan lahan pertanian dan tanaman selalu stabil (tidak pernah mengering).
- **Kelemahan & Debuff Fisik (In-Game):**
  - Mabuk Ketinggian di `Y > 110` (Efek Hunger & Weakness Ringan) — Terbiasa berdiam di bawah kanopi rindang lembah.
  - `+15%` Kerusakan Terbakar (Api, Lava, Magma) — Kelemahan mutlak serat alam terhadap elemen panas.
  - `-10%` Kecepatan Menambang — Kurang terlatih mengekstraksi batuan keras bawah tanah.
  - `-10%` Serangan ke Pemain (PvP) & `-5%` Serangan ke Monster (PvE) — Jiwa komunal damai dan persenjataan bertani.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 2,
        'position' => 3,
        'title' => 'Klaim Wilayah Kerajaan & Proteksi Nexus',
        'slug' => 'klaim-wilayah-dan-nexus',
        'content' => <<<MARKDOWN
# Klaim Wilayah Kerajaan & Proteksi Nexus

Setiap jengkal tanah di Apexsions dilindungi oleh sistem kedaulatan tanah mutlak (`ApexsionsCore`). Pemain dapat memperluas wilayah pemukiman mereka, membentuk persekutuan megah, dan melindunginya dari kehancuran maupun penjarahan liar.

---

### Cara Mengklaim Wilayah Baru
1. Berdirilah di chunk (area 16x16 blok) yang belum dimiliki oleh pemain atau kerajaan lain.
2. Gunakan perintah resmi:
   ```text
   /k claim
   ```
3. Pastikan kas pribadi Anda memiliki saldo Rupiah yang mencukupi untuk biaya klaim awal.
4. Periksa radar perbatasan wilayah di sekeliling Anda secara visual dengan perintah `/k map`.

---

### Sistem Proteksi & Otoritas Chunk Mutlak
Setelah chunk diklaim atas nama kerajaan Anda:
- Pemain dari kerajaan lain **dilarang keras** menghancurkan blok (*break*), menaruh blok (*place*), membuka peti (*container*), maupun menggunakan pintu dan tuas redstone.
- Seluruh ledakan Creeper, TNT liar, dan bola api Ghast otomatis dinetralisir sehingga tidak merusak konstruksi bangunan di dalam chunk yang terproteksi.
- Hewan ternak, kuda perang, dan tanaman pertanian Anda aman dari pencurian dan injakan.

---

### Brankas Wilayah & Formula Pajak Pemeliharaan (Upkeep Economy)
Untuk menjaga keseimbangan dunia dan mencegah penimbunan tanah tak terpakai:
- **Biaya Pemeliharaan Harian (Upkeep):** Setiap chunk yang diklaim membutuhkan biaya pemeliharaan berkala yang ditarik otomatis dari brankas perbendaharaan wilayah kerajaan.
- **Setor Kas Wilayah:** Seluruh warga dapat menyetor dana ke brankas wilayah menggunakan perintah:
  ```text
  /k deposit <jumlah>
  ```
- **Masa Tenggang 72 Jam (Grace Period):** Jika kas perbendaharaan wilayah habis, chunk tidak langsung hilang, melainkan memasuki masa tenggang darurat 72 jam. Notifikasi darurat akan disiarkan kepada seluruh pemilik wilayah saat login.
- **Penyitaan Otomatis (Auto-Unclaim):** Jika dalam waktu 72 jam kas tidak diisi ulang, proteksi chunk akan dilepaskan secara otomatis ke alam liar (*Wilderness*).

---

### Pembagian Peran & Flags Granular
Pemimpin wilayah dapat mengatur izin akses secara mendalam melalui menu pengaturan wilayah:
- Menentukan peran anggota: *Leader, Co-Leader, Officer, Member, Recruit*.
- Mengaktifkan atau menonaktifkan izin spesifik: akses peti bersama, izin bertani, izin memancing, dan interaksi tuas.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 2,
        'position' => 4,
        'title' => 'Perang Kerajaan, Siege & Combat Tag',
        'slug' => 'perang-kerajaan-dan-combat-tag',
        'content' => <<<MARKDOWN
# Perang Kerajaan, Siege & Combat Tag

Untuk menjaga keadilan dan mencegah kecurangan saat pertempuran PvP antar-peradaban, server memberlakukan sistem **Kingdom War** dan **Combat Tag** yang ketat.

---

### Sistem Combat Tag (Anti-Combat Log)
Setiap kali Anda memberikan serangan atau menerima serangan dari pemain lain:
- Status **COMBAT TAG AKTIF** selama **15 Detik**.
- Anda **DILARANG** melakukan perintah teleportasi (`/spawn`, `/home`, `/tpa`).
- Anda **DILARANG** membuka peti lelang (`/ah`) atau toko (`/shop`).
- **Hukuman Disconnect:** Jika Anda sengaja keluar dari permainan (*Force Close / Alt+F4 / Disconnect*) saat Combat Tag masih aktif, karakter Anda akan **mati seketika**, seluruh inventory Anda berhamburan di tanah, dan musuh dinyatakan sebagai pemenang duel!

---

### Siege & Penaklukan Wilayah (Kingdom War)
1. **Jadwal Siege Terjadwal:** Perang perebutan wilayah hanya dapat dideklarasikan pada jadwal server resmi demi memastikan kedua pihak memiliki pasukan pembela.
2. **Penyerbuan Nexus:** Pasukan penyerang harus menghancurkan Crystal Shield di titik klaim musuh sebelum dapat mengklaim hak atas tanah tersebut.
3. **Pampasan Perang:** Kerajaan pemenang akan memperoleh 25% dari saldo kas nexus kerajaan yang kalah.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // KATEGORI 3: EKONOMI & PERDAGANGAN (Cat ID: 3)
    // =========================================================================
    [
        'category_id' => 3,
        'position' => 1,
        'title' => 'Sistem Mata Uang: Rupiah (Rp) & Diamond (💎)',
        'slug' => 'sistem-mata-uang',
        'content' => <<<MARKDOWN
# Sistem Mata Uang: Rupiah (Rp) & Diamond (💎)

Ekosistem ekonomi di Apexsions (`ApexsionsEconomy`) menggunakan arsitektur **Dual-Currency** dengan proteksi transaksi ACID (*Atomic, Consistent, Isolated, Durable*). Hal ini menjamin tidak akan pernah terjadi duplikasi uang, kehilangan saldo, maupun saldo bernilai negatif.

---

### Dua Mata Uang Resmi Server

| Mata Uang | Simbol | Sifat Mata Uang | Cara Memperoleh | Penggunaan Utama |
| :--- | :---: | :--- | :--- | :--- |
| **Rupiah** | `Rp` | Uang sirkulasi fiat harian | Menjual hasil tambang/panen di `/shop`, reward misi, gaji kerajaan | Pembelian item pasar dinamis, klaim wilayah, pajak nexus, barter |
| **Diamond** | `💎` | Logam mulia bernilai tinggi | Menambang diamond ore di kedalaman Y < 0, reward event khusus | Membeli Custom Enchants kasta atas (Legendary & Fabled), item langka |

---

### Saldo Awal Pemain Baru
Setiap warga perintis yang baru pertama kali bergabung secara otomatis menerima:
- **Rp 1.000 (Rupiah)** sebagai modal awal membeli perkakas dan bibit pertanian.
- Saldo dapat dicek kapan saja dengan perintah `/money` atau `/balance`.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'position' => 2,
        'title' => 'Pasar Dinamis (Dynamic Market /shop & /sell)',
        'slug' => 'pasar-dinamis',
        'content' => <<<MARKDOWN
# Pasar Dinamis (Dynamic Market /shop & /sell)

Toko server di Apexsions (`ApexsionsShop`) digerakkan oleh algoritma **Supply and Demand** real-time dengan elastisitas harga terkalibrasi, siklus peristiwa makroekonomi (*Macroeconomic Event Cycles*), serta sistem Kontrak Dagang Kerajaan (*Royal Trade Contracts*).

---

### Kategori Komoditas Pasar Dinamis
1. **Blocks (Bahan Bangunan):** Batu, deepslate, kayu hutan, kaca, terracotta, prisma laut.
2. **Farming (Hasil Pertanian):** Gandum, kentang, wortel, melon, labu, tebu, nether wart.
3. **Mob Drops (Hasil Berburu):** Rotten flesh, tulang, benang, gunpowder, ender pearl, slime ball.
4. **Ores (Hasil Tambang):** Batubara, tembaga, besi, emas murni, redstone, lapis lazuli, diamond.
5. **Dyes (Pewarna Alami):** Aneka ragam pewarna alami untuk tekstil dan dekorasi.
6. **Food (Bahan Pangan):** Roti gandum, steak sapi matang, golden carrot bernutrisi tinggi.

---

### Mekanisme Fluktuasi Harga & Elastisitas Seimbang
- **Depresiasi Pasokan Berlebih:** Jika banyak pemain menjual satu komoditas secara massal (misalnya puluhan ribu kentang), algoritma pasar secara bertahap menurunkan harga beli server untuk komoditas tersebut.
- **Apresiasi Kelangkaan:** Jika permintaan tinggi dan stok menipis, harga akan naik secara wajar untuk merangsang produksi komoditas tersebut oleh para petani dan penambang.
- **Balanced Elasticity:** Elastisitas harga dirancang agar harga komoditas tidak pernah jatuh ke angka nol, sehingga pemula selalu mendapatkan keuntungan yang adil atas kerja keras mereka.

---

### Siklus Peristiwa Makroekonomi (Market Event Cycles)
Secara berkala, pasar peradaban mengalami peristiwa ekonomi musiman yang diumumkan ke seluruh server:
- **Demam Emas (Gold Rush):** Nilai jual bijih emas dan tambang melonjak hingga +35%.
- **Paceklik Panen (Agricultural Drought):** Permintaan hasil pertanian melonjak tinggi dengan harga tebus premium.
- **Ekspansi Arsitektur (Building Boom):** Potongan harga pembelian material blok bangunan di `/shop`.
- Pantau tren pasar terkini melalui menu **Tren Pasar** di dalam antarmuka `/shop`!

---

### Kontrak Dagang Kerajaan (Royal Trade Contracts)
Warga kerajaan yang ambisius dapat mengambil kontrak pasokan berskala besar:
- Setiap kontrak menetapkan target jumlah komoditas (misal: 10.000 batang tebu atau 2.500 batang besi) dan batas waktu penyelesaian.
- Menyelesaikan kontrak memberikan pembayaran premi devisa di atas harga pasar reguler serta poin kemakmuran untuk kerajaan Anda!
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'position' => 3,
        'title' => 'Pasar Lelang (/ah) & Barter Escrow (/trade)',
        'slug' => 'pasar-lelang-dan-barter',
        'content' => <<<MARKDOWN
# Pasar Lelang (/ah) & Barter Escrow (/trade)

Perdagangan antar-pemain di Apexsions difasilitasi oleh dua sistem mandiri yang aman dan terlindungi dari segala bentuk penipuan (*scam*).

---

### 1. Pasar Lelang (Auction House /ah)
- Buka antarmuka lelang dengan perintah `/ah`.
- Untuk menjual item yang sedang Anda pegang: ketik `/ah sell <harga>`.
- Item akan tayang di etalase pasar selama **24 Jam**.
- Server mengenakan biaya administrasi pendaftaran lelang sebesar **2%** yang dipotong otomatis saat barang laku terjual.
- Setiap pemain memiliki kuota maksimal hingga **10 slot penjualan aktif** secara bersamaan.

---

### 2. Barter Window Escrow (/trade <player>)
- Kirimkan ajakan barter ke pemain yang berada dalam jarak pandang: `/trade <nama_pemain>`.
- Antarmuka GUI dua sisi akan terbuka. Masukkan item atau ketik nominal Rupiah yang ingin ditukarkan.
- Kedua belah pihak wajib mengklik tombol **KUNCI TAWARAN**, dilanjutkan dengan tombol **SETUJU FINAL**.
- Sistem escrow menjamin item dan uang bertukar secara instan pada detik yang sama tanpa ada risiko barang dicuri.

---

### Kebijakan Tarif Transportasi Lintas Kerajaan
- **Sesama Warga Kerajaan (Same-Kingdom):** Bebas biaya administrasi perdagangan (**GRATIS / Rp 0**).
- **Perdagangan Lintas Kerajaan Berbeda (Cross-Kingdom):** Dikenakan tarif transportasi resmi sebesar **Rp 5.000** kepada kedua belah pihak sebagai kompensasi bea cukai perbatasan peradaban.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 3,
        'position' => 4,
        'title' => 'Strategi Kemakmuran: Panduan Menjadi Saudagar Sukses',
        'slug' => 'strategi-kemakmuran',
        'content' => <<<MARKDOWN
# Strategi Kemakmuran: Panduan Menjadi Saudagar Sukses

Menjadi kaya raya di Apexsions bukanlah mimpi kosong. Banyak pemain pemula terjebak hanya dengan menggali batu biasa. Berikut adalah 4 rahasia para taipan ekonomi Apexsions dalam melipatgandakan kekayaan dari nol:

---

### 1. Eksploitasi Rute Tambang Dalam (Y: -58)
- Gali hingga kedalaman `Y: -53` hingga `Y: -58` untuk memaksimalkan peluang menemukan Diamond Ore dan Deepslate Gold Ore.
- **Wajib Gunakan Sihir:** Usahakan segera memiliki beliung ber-enchant `Fortune III` atau sihir kustom `Trench` & `Telepathy` agar hasil tambang berlipat 3x dan langsung masuk ke kantong.

---

### 2. Sinergi Pertanian Otomatis Sylvamoor
- Jika Anda memilih kerajaan **Sylvamoor**, Anda memiliki buff alami `+20%` hasil panen.
- Buat ladang tebu atau labu otomatis berskala 4 chunk.
- Jual hasil panen secara berkala menggunakan perintah `/sell`. Ini adalah sumber pendapatan pasif paling stabil!

---

### 3. Seni "Market Timing" di Pasar Dinamis (/shop)
- **Jangan Jual Massal saat Harga Jeblok:** Jika harga gandum sedang jatuh karena ada pemain lain yang baru menjual 50 peti gandum, simpan stok Anda di dalam peti.
- Tunggu beberapa jam hingga algoritma pasar kembali menaikkan harga dasar, barulah jual seluruh stok simpanan Anda untuk keuntungan maksimal!

---

### 4. Flipping Buku Sihir di Auction House (/ah)
- Banyak pemain baru yang membutuhkan uang cepat menjual buku kustom `Ultimate` atau `Legendary` di bawah harga pasar di `/ah`.
- Beli buku murah tersebut, lalu jual kembali dengan harga normal atau simpan untuk meracik senjata dewa Anda sendiri. Selisih keuntungan bisa mencapai ratusan ribu Rupiah!
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // KATEGORI 4: CUSTOM ENCHANTS & KITS (Cat ID: 4)
    // =========================================================================
    [
        'category_id' => 4,
        'position' => 1,
        'title' => '182 Custom Enchantments & 7 Tingkatan Tier',
        'slug' => 'custom-enchantments',
        'content' => <<<MARKDOWN
# 182 Custom Enchantments & 7 Tingkatan Tier

<div class="fandom-infobox">
    <div class="fandom-infobox-header">
        <h4 class="fandom-infobox-title">ALTAR PENEMPAAN</h4>
        <div class="fandom-infobox-subtitle">ApexsionsCustomEnchants</div>
    </div>
    <div class="fandom-infobox-image">
        <img src="/assets/themes/apexsions/img/package-sovereign.jpg" alt="Altar Sihir Apexsions">
    </div>
    <table class="fandom-infobox-table">
        <tr><td class="fandom-infobox-label">Total Sihir</td><td class="fandom-infobox-value">182 Enchantments Kustom</td></tr>
        <tr><td class="fandom-infobox-label">Tingkatan Tier</td><td class="fandom-infobox-value">7 Kasta (Simple s/d Heroic)</td></tr>
        <tr><td class="fandom-infobox-label">Akses Altar</td><td class="fandom-infobox-value"><code>/enchanter</code> atau <code>/ce</code></td></tr>
        <tr><td class="fandom-infobox-label">Editor Native</td><td class="fandom-infobox-value"><code>/ace create</code> (Paper Dialog)</td></tr>
        <tr><td class="fandom-infobox-label">Perlindungan</td><td class="fandom-infobox-value">White Scroll, Magic Dust</td></tr>
        <tr><td class="fandom-infobox-label">Target Gear</td><td class="fandom-infobox-value">Pedang, Armor, Busur, Alat Tambang</td></tr>
    </table>
</div>

`ApexsionsCustomEnchants` menghadirkan sistem sihir persenjataan tercanggih dengan **182 Enchantments kustom** yang terbagi ke dalam **7 Tingkatan Kasta Sihir**.

---

### Daftar 7 Tingkatan Tier Sihir & Biaya

| Tier Sihir | Ikon Representasi | Mata Uang | Biaya Per Buku | Status |
| :--- | :---: | :---: | :---: | :---: |
| **SIMPLE** | Coal (Batubara) | Rupiah | **Rp 15.000** | Aktif |
| **UNIQUE** | Copper Ingot | Rupiah | **Rp 35.000** | Aktif |
| **ELITE** | Iron Ingot | Rupiah | **Rp 75.000** | Aktif |
| **ULTIMATE** | Gold Ingot | Rupiah | **Rp 150.000** | Aktif |
| **LEGENDARY** | Emerald | Diamond | **25 💎** | Aktif |
| **FABLED** | Netherite Ingot | Diamond | **50 💎** | Aktif |
| **HEROIC (God Tier)** | Nether Star | Diamond | **100 💎** | Segera Hadir |

---

### Cara Mendapatkan & Menerapkan Buku Sihir
1. Buka antarmuka altar sihir dengan perintah `/enchanter` atau `/ce`.
2. Pilih tier buku yang Anda inginkan sesuai kesiapan kas Rupiah atau Diamond Anda.
3. Anda akan menerima sebuah **Enchantment Book** dengan dua persentase krusial:
   - **Success Rate (%):** Peluang sihir berhasil menyatu dengan perkakas Anda.
   - **Destroy Rate (%):** Risiko perkakas hancur berkeping-keping jika proses penempaan gagal!
4. Untuk menerapkan sihir: seret dan jatuhkan (*drag and drop*) buku tersebut ke atas senjata atau armor Anda di dalam inventory.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 4,
        'position' => 2,
        'title' => 'Gulungan Sihir (Scrolls), Magic Dust & Scrambler',
        'slug' => 'scrolls-dan-magic-dust',
        'content' => <<<MARKDOWN
# Gulungan Sihir (Scrolls), Magic Dust & Scrambler

Untuk meminimalkan risiko kehancuran perlengkapan berharga saat penempaan sihir, para alkemis Apexsions menciptakan aneka gulungan pelindung dan serbuk sihir:

---

### 1. Magic Dust (Serbuk Sihir)
- **Fungsi:** Meningkatkan **Success Rate** buku sihir Anda.
- **Cara Pakai:** Seret serbuk Magic Dust dan jatuhkan ke atas buku sihir yang ingin Anda tingkatkan peluang keberhasilannya sebelum ditempa.

---

### 2. White Scroll (Gulungan Suci Pelindung)
- **Fungsi:** Mencegah kehancuran item berharga!
- **Mekanisme:** Jika Anda menempelkan White Scroll pada senjata atau armor, item tersebut akan mendapatkan tanda `[PROTECTED]`. Jika proses enchant di kemudian hari gagal, item Anda **tidak akan hancur**, melainkan hanya White Scroll-nya saja yang terpakai.

---

### 3. Black Scroll (Gulungan Pencabut Sihir)
- **Fungsi:** Mencabut satu enchant acak dari perlengkapan Anda dan mengembalikannya ke dalam bentuk buku sihir dengan tingkat keberhasilan 100%.

---

### 4. Transmog Scroll (Gulungan Penata Lore)
- **Fungsi:** Mengatur ulang tata letak tulisan enchant pada perkakas Anda menjadi rapi berurutan angka Romawi, serta menambahkan penghitung korban (*Kill Tracker*) yang prestisius.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 4,
        'position' => 3,
        'title' => 'Sistem Native Kits & Bonus Set Armor Berbasis Stat',
        'slug' => 'kits-dan-set-bonuses',
        'content' => <<<MARKDOWN
# Sistem Native Kits & Bonus Set Armor Berbasis Stat

Di samping sihir individual, sistem perlengkapan Apexsions (`ApexsionsCore`) dilengkapi dengan **Native Kits Engine** dan **Stat-based Armor Set Bonuses**.

---

### Perintah Akses Perlengkapan
- `/kits` atau `/kit` — Membuka antarmuka visual daftar kit Anda.
- `/kit preview <nama>` — Memeriksa isi peti, senjata, dan efek set armor sebelum mengklaim.
- Setiap kit memiliki waktu cooldown berkala (harian, mingguan, hingga bulanan).

---

### 6 Tipe Bonus Set Armor Peradaban

Saat Anda mengenakan 4 potong armor (Helm, Chestplate, Leggings, Boots) dari satu set perlengkapan yang sama, kekuatan pasif set bonus akan aktif secara otomatis:

1. **🛡 DAMAGE REDUCTION (-15% s/d -25%):** Mengurangi persentase seluruh kerusakan yang Anda terima dari serangan fisik dan proyektil musuh.
2. **⚔ ATTACK BOOST (+20% s/d +35%):** Meningkatkan daya hancur serangan senjata jarak dekat Anda secara signifikan.
3. **💨 DODGE CHANCE (+10% s/d +20%):** Peluang alami untuk menghindar sepenuhnya dari serangan musuh tanpa menerima damage sedikitpun.
4. **⚡ CRITICAL STRIKE (+25% s/d +50%):** Melipatgandakan kerusakan saat Anda mendaratkan serangan kritikal.
5. **❤ EXTRA MAX HEALTH (+6 HP s/d +14 HP):** Menambahkan bar nyawa ekstra (3 hingga 7 hati tambahan) secara permanen selama set armor dikenakan.
6. **⚡ SPEED BOOST (+15% s/d +30%):** Meningkatkan kelincahan manuver dan kecepatan gerak berlari Anda di medan pertempuran.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 4,
        'position' => 4,
        'title' => 'Panduan Meta Build Sihir & Sinergi Persenjataan',
        'slug' => 'panduan-meta-build-sihir',
        'content' => <<<MARKDOWN
# Panduan Meta Build Sihir & Sinergi Persenjataan

Memasuki kancah pertempuran peradaban tanpa strategi penempaan sihir adalah tindakan ceroboh. Berikut adalah 4 racikan build sihir (*custom enchantment metas*) terkuat yang telah teruji di arena perang Apexsions:

---

### 🛡 Build 1: "The Immortal Citadel" (Tank Utama / Pelindung Nexus)
- **Fokus:** Daya tahan ekstrem terhadap serangan fisik keroyokan dan ledakan siege.
- **Komposisi Armor:** Full Netherite dengan bonus set **Damage Reduction (-25%)**.
- **Kombinasi Enchant Wajib:**
  - `Overload III` — Menambahkan 4 bar hati ekstra permanen.
  - `Aegis IV` — Menyerap 30% burst damage pertama yang masuk.
  - `Enlighted III` — Meregenerasi darah saat terkena pukulan musuh.
  - `Armored IV` — Mengurangi damage dari pedang ber-enchant tajam.

---

### ⚔ Build 2: "The Crimson Executioner" (PvP Duelist / High Burst)
- **Fokus:** Melumpuhkan musuh dalam hitungan detik melalui kerusakan kritikal beruntun.
- **Komposisi Armor:** Attack Boost Set (+35%).
- **Kombinasi Enchant Senjata (Pedang Netherite):**
  - `Rage VI` — Setiap serangan berturut-turut meningkatkan damage hingga +50%.
  - `Double Strike IV` — Peluang 25% memicu dua tebasan dalam satu klik.
  - `Bleed V` — Memberikan efek pendarahan yang mengabaikan armor lawan.
  - `Lifesteal III` — Menyerap darah musuh untuk menyembuhkan diri sendiri.

---

### 💨 Build 3: "The Phantom Striker" (Assassin / Speed & Evasion)
- **Fokus:** Kecepatan manuver tinggi, menghindar dari serangan, dan membutakan lawan.
- **Komposisi Armor:** Dodge Chance Set (+20%) + Speed Boost Boots.
- **Kombinasi Enchant Wajib:**
  - `Gears III` & `Springs III` — Kecepatan lari dan lompatan ekstra tinggi.
  - `Blind IV` — Peluang membutakan pandangan musuh saat menyerang.
  - `Inquisitive IV` — Mendapatkan bonus XP berlipat saat menumbangkan lawan.

---

### ⛏ Build 4: "The Deep Excavator" (Pencetak Kekayaan Tambang)
- **Fokus:** Menggali ribuan blok dalam hitungan menit untuk mendominasi pasar tambang.
- **Komposisi Beliung:** Netherite Pickaxe.
- **Kombinasi Enchant Wajib:**
  - `Trench III` — Menggali area 3x3 blok sekaligus dalam satu ayunan!
  - `Explosive III` — Memicu ledakan mikro yang merontokkan batuan tanpa merusak ore.
  - `Telepathy I` — Seluruh hasil tambang langsung masuk ke inventory (anti-curi).
  - `Experience V` — Menggandakan perolehan orb XP dari setiap batu yang hancur.

*Peringatan Alkemis: Selalu tempelkan White Scroll pada perkakas utama Anda sebelum mengaplikasikan sihir tingkat Fabled!*
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // KATEGORI 5: BATTLEPASS & KOMUNIKASI (Cat ID: 5)
    // =========================================================================
    [
        'category_id' => 5,
        'position' => 1,
        'title' => 'Battlepass Musiman: Quests & EXP Shop',
        'slug' => 'battlepass-musiman',
        'content' => <<<MARKDOWN
# Battlepass Musiman: Quests & EXP Shop

`ApexsionsBattlepass` adalah sistem musim petualangan yang menghadirkan tantangan berhadiah sepanjang 100 tingkatan level reward.

---

### Tiga Tingkatan Pass Musiman
1. **Free Pass:** Terbuka secara otomatis dan gratis untuk seluruh pemain baru (`Wanderer`). Berisi suplai makanan, uang saku Rupiah, dan material tambang standar.
2. **Premium Pass:** Tersedia di Webstore atau dibeli in-game (`/abp buy`). Membuka akses ke jalur emas dengan reward senjata tajam, koin Apex Coins, dan enchant books tingkat tinggi.
3. **VIP Pass:** Jalur donatur tertinggi dengan bonus instan 20 level skip, jubah kosmetik eksklusif musim, serta akses prioritas penawaran toko.

---

### Misi Harian & Mingguan (Quests)
Buka menu misi dengan perintah `/abp quests`:
- **Daily Quests:** Misi ringan harian seperti menebang 100 kayu, menambang 50 besi, atau membunuh 20 zombie.
- **Weekly Quests:** Tantangan komunal mingguan berskala besar seperti mengalahkan Boss Warden, memenangkan perang wilayah, atau menyetor hasil panen ke kas kerajaan.

---

### Toko EXP Berputar (Rotating EXP Shop)
EXP ekstra yang Anda kumpulkan dari misi Battlepass dapat dibelanjakan di menu `/abp shop`. Barang yang ditawarkan berganti secara otomatis setiap pekan, mulai dari serbuk sihir hingga voucher diskon toko peradaban.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 5,
        'position' => 2,
        'title' => 'Kanal Chat, Kingdom Tags & Layanan Pelaporan',
        'slug' => 'kanal-chat-dan-laporan',
        'content' => <<<MARKDOWN
# Kanal Chat, Kingdom Tags & Layanan Pelaporan

Sistem komunikasi di Apexsions (`ApexsionsChat`) menggunakan format komponen Adventure MiniMessage modern yang rapi, informatif, dan bebas spam.

---

### Tiga Saluran Kanal Chat Resmi
- **Global Channel (`/ch g`):** Pesan Anda terbaca oleh seluruh pemain yang sedang online di seluruh dunia server.
- **Kingdom Channel (`/ch k`):** Saluran khusus internal kerajaan. Pesan hanya dapat dibaca oleh rekan satu kerajaan Anda untuk merancang strategi perang atau diplomasi.
- **Staff Channel (`/ch s`):** Kanal tertutup khusus para penjaga ketertiban (Herald, Warden, Overseer, Architect, dan Ancestor).

---

### Format Tampilan Chat Modern
Setiap pesan di chatroom menampilkan identitas lengkap peradaban Anda:
```text
[G] [Lv. 45 Apex Templar] [⚜ SOVEREIGN] [✦ ZENITHAR] PlayerName ➔ Pesan Anda
```

---

### Layanan Surat Pribadi & Laporan Kecurangan
- **Kirim Surat Offline:** `/mail send <player> <pesan>` — Mengirimkan pesan kepada teman yang sedang offline. Surat akan terbaca saat mereka login berikutnya.
- **Laporkan Pelanggaran:** `/report <player> <alasan>` — Mengirimkan laporan instan ke meja piket staf jika menemukan indikasi penggunaan cheat ilegal, griefing di luar aturan war, atau pelanggaran tata tertib server.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 5,
        'position' => 3,
        'title' => 'Etika Komunitas, Roleplay & Kode Kehormatan Peradaban',
        'slug' => 'etika-dan-kode-kehormatan',
        'content' => <<<MARKDOWN
# Etika Komunitas, Roleplay & Kode Kehormatan Peradaban

Apexsions dibangun di atas fondasi kehormatan, sportivitas, dan persahabatan antar-pemain. Untuk menjaga agar suasana permainan tetap seru dan beradab, setiap warga wajib mematuhi kode kehormatan berikut:

---

### 1. Integritas Permainan & Larangan Cheat
- Dilarang keras menggunakan client pihak ketiga yang memberikan keuntungan curang (*X-Ray, Auto-Clicker, Fly Hack, Speed Hack, Killaura, Baritone*).
- Sistem pendeteksi otomatis dan staf pengawas (*Overseer*) berhak memberikan sanksi blokir permanen tanpa peringatan bagi pelaku kecurangan.

---

### 2. Aturan Kedaulatan & Anti-Griefing
- Bangunan di dalam chunk terproteksi haram diganggu.
- Penyerbuan wilayah hanya sah jika dilakukan dalam kerangka mekanisme resmi **Kingdom War**.
- Dilarang membuat jebakan portal (*portal trap*) atau jebakan teleportasi mematikan (*TP-trapping*).

---

### 3. Etika Berkomunikasi & Bebas Toksisitas
- Kanal publik adalah ruang bersama. Dilarang menyebarkan ujaran kebencian, pelecehan personal, pornografi, maupun provokasi berbau SARA.
- Bersikaplah ramah dan bantu pemain baru yang baru tiba di server.

---

### 4. Semangat Roleplay Kerajaan
- Rivalitas antar-kerajaan (Zenithar vs Solterra vs Sylvamoor) adalah bumbu roleplay yang seru di dalam game.
- Nikmati persaingan ini dengan kepala dingin dan jiwa ksatria. Jadikan perang sebagai ajang unjuk ketangkasan, bukan permusuhan di dunia nyata!
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // KATEGORI 6: HIERARKI KASTA RESMI (Cat ID: 6)
    // =========================================================================
    [
        'category_id' => 6,
        'position' => 1,
        'title' => 'Struktur 5 Tingkat & 11 Kasta Resmi Apexsions',
        'slug' => 'hierarki-kasta',
        'content' => <<<MARKDOWN
# Struktur 5 Tingkat & 11 Kasta Resmi Apexsions

<div class="fandom-infobox">
    <div class="fandom-infobox-header">
        <h4 class="fandom-infobox-title">HIERARKI KASTA</h4>
        <div class="fandom-infobox-subtitle">ranks.yml • Sumber Kebenaran Resmi</div>
    </div>
    <div class="fandom-infobox-image">
        <img src="/assets/themes/apexsions/img/package-archon.jpg" alt="Hierarki Kasta Apexsions">
    </div>
    <table class="fandom-infobox-table">
        <tr><td class="fandom-infobox-label">Tier Tertinggi</td><td class="fandom-infobox-value"><strong style="color: #fde047;">Tier V: Ancestor</strong></td></tr>
        <tr><td class="fandom-infobox-label">Tier Otoritas</td><td class="fandom-infobox-value">Architect &amp; Overseer (Setara)</td></tr>
        <tr><td class="fandom-infobox-label">Tier Administrasi</td><td class="fandom-infobox-value">Warden &amp; Herald</td></tr>
        <tr><td class="fandom-infobox-label">Tier Donatur</td><td class="fandom-infobox-value">Sions, Emperor, Sovereign, Archon, Ascendant</td></tr>
        <tr><td class="fandom-infobox-label">Kasta Default</td><td class="fandom-infobox-value">Wanderer (Gratis Bawaan)</td></tr>
        <tr><td class="fandom-infobox-label">Sistem Izin</td><td class="fandom-infobox-value">LuckPerms Native Vault Sync</td></tr>
    </table>
</div>

Sumber kebenaran hierarki (`ranks.yml`) membagi peradaban Apexsions ke dalam **5 Tingkat & 11 Kasta Resmi** yang memiliki peran, wewenang, dan hak istimewa masing-masing:

---

| Tingkat Hierarki | Kasta | Peran & Hak Istimewa Utama | Status Hak |
| :--- | :--- | :--- | :--- |
| **Tingkat V: Puncak** | **THE ANCESTOR** | Pemilik, pencipta hukum dunia, siklus musim 120 hari, dan arah pengembangan Apexsions. | Pemilik Tunggal (Owner) |
| **Tingkat IV: Otoritas** | **ARCHITECT** | Perancang tata ruang, pembangunan ibukota kerajaan, dungeon, dan stabilitas teknis plugin. | Dewan Otoritas (Setara) |
| **Tingkat IV: Otoritas** | **OVERSEER** | Pengawas kedaulatan, audit integritas ekonomi pasar, dan keseimbangan kompetisi. | Dewan Otoritas (Setara) |
| **Tingkat III: Administrasi** | **WARDEN** | Kepala staf administrasi, penanganan tiket banding, dan koordinasi moderasi server. | Staf Administrator |
| **Tingkat III: Administrasi** | **HERALD** | Pemandu warga baru, moderasi obrolan harian, dan dukungan komunitas Discord. | Staf Moderator / Helper |
| **Tingkat II: Donatur** | **SIONS** | Puncak donatur: 10 Homes, 20 Lelang, 15 Custom Enchants, Bank 3.0x, Jual +17%, EXP +20%, Auto-Fish penuh (+50% Hemat Umpan, +25% AFK), dan paket Permanen dengan Gratis Sio + Exsio Pass, 5 Kit, serta saldo Rp 300.000. | Kasta Donatur Puncak (Apex Tier) |
| **Tingkat II: Donatur** | **EMPEROR** | 7 Homes, 14 Lelang, 11 Custom Enchants, Bank 2.0x, Jual +12%, EXP +14%, `/repair`, `/feed`, `/hat`, Auto-Fish penuh (+40% Hemat Umpan, +20% AFK), dan paket Permanen dengan Gratis Sio Pass, 4 Kit, serta saldo Rp 180.000. | Kasta Donatur Tier 4 |
| **Tingkat II: Donatur** | **SOVEREIGN** | 5 Homes, 10 Lelang, 8 Custom Enchants, Bank 1.5x, Jual +8%, EXP +10%, `/anvil`, `/smithing`, Auto-Fish penuh (+30% Hemat Umpan, +15% AFK), dan paket Permanen dengan `/nick`, 3 Kit, serta saldo Rp 120.000. | Kasta Donatur Tier 3 |
| **Tingkat II: Donatur** | **ARCHON** | 4 Homes, 7 Lelang, 6 Custom Enchants, Bank 1.2x, Jual +5%, EXP +8%, `/craft`, `/ec`, Auto-Catch Trident & Rod of the Depths (+20% Hemat Umpan, +10% AFK), dan paket Permanen dengan 2 Kit serta saldo Rp 80.000. | Kasta Donatur Tier 2 |
| **Tingkat II: Donatur** | **ASCENDANT** | 3 Homes, 4 Lelang, 5 Custom Enchants, Jual +3%, EXP +5%, Auto-Catch Trident Rod (+10% Hemat Umpan), dan paket Permanen dengan Kit Ascendant serta saldo Rp 50.000. | Kasta Donatur Tier 1 |
| **Tingkat I: Fondasi** | **WANDERER** | Warga perintis baru dengan akses penuh 3 kerajaan, `/k claim`, `/ah`, `/ce`, dan progresi Level 1 sampai 100. | Kasta Default (Gratis Bawaan) |

---

### Integritas Kasta & Sinkronisasi LuckPerms
Seluruh kasta donatur dan staf dikelola secara terpusat dan otomatis melalui sinkronisasi native **LuckPerms**, sehingga setiap pembelian paket di Webstore akan mengaktifkan kasta Anda di server dalam hitungan detik tanpa perlu restart server.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 6,
        'position' => 2,
        'title' => 'Jalur Kenaikan Spiritual: 10 Urutan Kehormatan (Sequence Pathways)',
        'slug' => 'jalur-kenaikan-spiritual',
        'content' => <<<MARKDOWN
# Jalur Kenaikan Spiritual: 10 Urutan Kehormatan (Sequence Pathways)

> *"Tingkat kekuatan bukanlah sekadar angka di atas kepalamu, melainkan tahapan metamorfosis jiwa dari debu fana menuju kemuliaan Ilahi."*<br>
> — **Kanon Kenaikan Spiritual Apexsions**

Di Apexsions, sistem level 1–100 mengadopsi konsep **Sequence Pathways** yang terinspirasi dari sastra fantasi peradaban. Grinding XP bukan sekadar menaikkan stat, melainkan perjalanan mendaki 10 Urutan Spiritual yang mengubah identitas, gelar prefix, dan takdir peran Anda di medan peradaban:

---

### ☀️ Jalur Penguasa Surya (Zenithar Pathway — The Sun & Heavens)
Bagi mereka yang meniti jalan ketertiban arcanum dan kejayaan langit:
- **Urutan 10: Acolyte of Zenith (Lv. 1–10)** — Murid perintis yang baru merasakan sentuhan pertama kehangatan surya.
- **Urutan 9: Celestial Scout (Lv. 11–20)** — Pengintai langit yang memetakan jurang dan tebing puncak tertinggi.
- **Urutan 8: Sky Warden (Lv. 21–30)** — Penjaga menara pengawas cakrawala dari serbuan makhluk kegelapan.
- **Urutan 7: Astral Knight (Lv. 31–40)** — Ksatria berpedang cahaya bintang pelindung kaum tertindas.
- **Urutan 6: Apex Templar (Lv. 41–50)** — Pendekar suci penjaga kuil kristal matahari yang kebal racun batin.
- **Urutan 5: Star Commander (Lv. 51–60)** — Panglima armada langit yang memegang panji cahaya matahari terbit.
- **Urutan 4: Solaris Archon (Lv. 61–70)** — Wujud setengah dewa yang mampu mengalirkan radiasi surya ke dalam senjatanya.
- **Urutan 3: ⚡ High Celestial ⚡ (Lv. 71–80)** — Pengendali petir dan badai langit yang mampu mengubah arah pertempuran.
- **Urutan 2: 👑 Zenith Paragon 👑 (Lv. 81–90)** — Teladan sempurna peradaban surya bertahtakan cahaya keemasan murni.
- **Urutan 1: ✦ EMPEROR OF ZENITHAR ✦ (Lv. 91–100)** — Sang Kaisar Dirgantara, penguasa mutlak seluruh cakrawala Apexsions!

---

### 🔥 Jalur Panglima Bara (Solterra Pathway — The Fire & Iron)
Bagi mereka yang memilih jalan darah, disiplin besi, dan pengorbanan tanpa batas:
- **Urutan 10: Dune Wanderer (Lv. 1–10)** — Pengelana pasir bertelanjang kaki yang tahan haus di padang tandus.
- **Urutan 9: Sun Scout (Lv. 11–20)** — Penjejak jejak musuh di bawah terik matahari yang membakar kulit.
- **Urutan 8: Terra Blade (Lv. 21–30)** — Pendekar tangguh bersenjatakan pedang tempaan batu vulkanik purba.
- **Urutan 7: Solar Knight (Lv. 31–40)** — Ksatria lapis baja merah yang kebal terhadap siraman magma cair.
- **Urutan 6: Flame Vanguard (Lv. 41–50)** — Pasukan pelopor yang mendobrak gerbang benteng musuh dengan amukan api.
- **Urutan 5: Dune Warlord (Lv. 51–60)** — Jenderal padang pasir yang disegani, penguasa tambang obsidian merah.
- **Urutan 4: Solaris Champion (Lv. 61–70)** — Juara arena tanding yang mampu membelah kobaran api dengan tangan kosong.
- **Urutan 3: 🔥 Sun Sovereign 🔥 (Lv. 71–80)** — Penguasa lahar dan letusan gunung yang menyulap pasir menjadi kaca.
- **Urutan 2: ⚔ Solterra Overlord ⚔* (Lv. 81–90)** — Panglima perang agung yang memegang komando mutlak legiun besi.
- **Urutan 1: ✦ LORD OF SOLTERRA ✦ (Lv. 91–100)** — Penguasa Abadi Tanah Merah, perwujudan kekuatan api primordial!

---

### 🌿 Jalur Penjaga Hayati (Sylvamoor Pathway — The Emerald Life)
Bagi mereka yang menyatu dengan denyut pohon purba, kesembuhan, dan samudra:
- **Urutan 10: Sylvan Citizen (Lv. 1–10)** — Warga rimba pemetik daun pertama dan penabur benih kehidupan.
- **Urutan 9: Grove Keeper (Lv. 11–20)** — Penjaga kebun obat dan perawat bibit pohon dunia yang rapuh.
- **Urutan 8: Forest Warden (Lv. 21–30)** — Pembela satwa liar dan penjaga tapal batas hutan dari penebangan liar.
- **Urutan 7: Wild Knight (Lv. 31–40)** — Ksatria berzirah kayu besi purba yang bersenjatakan duri kristal laut.
- **Urutan 6: Nature Commander (Lv. 41–50)** — Komandan pasukan rimba dan pawang binatang purba alam liar.
- **Urutan 5: Druidic Lord (Lv. 51–60)** — Tetua peramu sihir kehidupan yang mampu menyembuhkan luka fatal kawan.
- **Urutan 4: Verdant Archon (Lv. 61–70)** — Wujud mistis yang mampu memanggil akar bumi raksasa untuk membelenggu musuh.
- **Urutan 3: 🌿 Elder Guardian 🌿 (Lv. 71–80)** — Pelindung suci jantung Pohon Dunia (*The World Tree*).
- **Urutan 2: ⚜ Sylvan Sovereign ⚜ (Lv. 81–90)** — Penguasa seluruh hutan zamrud dan samudra kristal tak bertepi.
- **Urutan 1: ✦ AVATAR OF SYLVAMOOR ✦ (Lv. 91–100)** — Inkarnasi Dewi Kehidupan, penguasa denyut nadi semesta ciptaan!

---

### Upacara Kenaikan Urutan & Hadiah (/rewards)
Setiap kali Anda menembus batas urutan berikutnya (kelipatan 10 level):
1. Prefix kehormatan Anda di obrolan chat akan berevolusi secara otomatis.
2. Segera ketik `/rewards` untuk membuka peti pusaka yang berisi Rupiah, Diamond, dan gulungan sihir langka sebagai bekal pendakian spiritual Anda berikutnya!
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    // =========================================================================
    // KATEGORI 7: PETI KARUN & UNDIAN (CRATES) (Cat ID: 7)
    // =========================================================================
    [
        'category_id' => 7,
        'position' => 1,
        'title' => 'Panduan Peti Hadiah (Crates), Animasi Virtual & Pity System',
        'slug' => 'peti-hadiah-crates-dan-pity',
        'content' => <<<MARKDOWN
# Panduan Peti Hadiah (Crates), Animasi Virtual & Pity System

<div class="fandom-infobox">
    <div class="fandom-infobox-header">
        <h4 class="fandom-infobox-title">PETI HADIAH PERADABAN</h4>
        <div class="fandom-infobox-subtitle">ApexsionsCrates • Packet Engine</div>
    </div>
    <div class="fandom-infobox-image">
        <img src="/assets/themes/apexsions/img/package-sions.jpg" alt="Peti Hadiah Apexsions">
    </div>
    <table class="fandom-infobox-table">
        <tr><td class="fandom-infobox-label">Modul Resmi</td><td class="fandom-infobox-value">ApexsionsCrates</td></tr>
        <tr><td class="fandom-infobox-label">Teknologi Animasi</td><td class="fandom-infobox-value">Virtual Display Entities (PacketEvents)</td></tr>
        <tr><td class="fandom-infobox-label">Dampak Performa</td><td class="fandom-infobox-value">Zero-Lag (Tidak Membebani MSPT Server)</td></tr>
        <tr><td class="fandom-infobox-label">Perlindungan Nasib</td><td class="fandom-infobox-value">Persistent Pity System (Jaminan Drop)</td></tr>
        <tr><td class="fandom-infobox-label">Toko Kunci</td><td class="fandom-infobox-value"><code>/crateshop</code> (Rupiah &amp; Diamond)</td></tr>
        <tr><td class="fandom-infobox-label">Antarmuka Menu</td><td class="fandom-infobox-value"><code>/crate</code> atau <code>/crates</code></td></tr>
    </table>
</div>

`ApexsionsCrates` adalah sistem peti hadiah dan undian resmi dalam ekosistem **Apexsions — The Peak Civilizations**. Modul ini menyediakan sistem hadiah berbobot probabilitas tinggi, animasi pembukaan virtual berbasis manipulasi paket klien yang sangat ringan, serta jaminan perlindungan nasib (*Bad-Luck Protection Pity System*).

---

### Teknologi Animasi Virtual Berbasis Paket (Zero-Lag Display)
- **Manipulasi Paket Klien (PacketEvents & ProtocolLib):** Seluruh animasi pembukaan peti dan roda putar item dikirimkan langsung sebagai entitas display virtual ke koneksi klien pemain.
- **MSPT Bebas Beban:** Entitas ini sama sekali tidak terdaftar ke dalam pelacak entitas dunia server (*world entity tracker*). Ratusan pemain dapat membuka peti secara bersamaan tanpa menyebabkan lag server atau penurunan TPS (tetap stabil di 20.0 TPS).
- **Hologram Interaktif:** Setiap blok peti fisik di dunia nyata dihiasi hologram dinamis yang menampilkan nama peti, tier kelangkaan, dan jumlah kunci virtual yang Anda miliki.
- **Audio-Visual Realistis:** Dilengkapi efek suara roda roulette (*roulette tick*) yang melambat secara dramatis sebelum menetap pada item hadiah kemenangan Anda!

---

### Sistem Pity (Bad-Luck Protection) & Jaminan Hadiah
Salah satu inovasi terbesar di Apexsions adalah penghapusan frustrasi pemain melalui **Sistem Pity Persisten**:
- **Pencatatan Akumulatif Database:** Setiap pembukaan peti disimpan secara persisten di database berdasarkan UUID akun pemain.
- **Ambang Batas Jaminan (Pity Threshold):** Jika pemain belum mendapatkan hadiah kelas *Legendary* atau *Apex* setelah sejumlah pembukaan tertentu, sistem secara otomatis menjamin drop hadiah tingkat tertinggi pada tarikan berikutnya!
- **Hadiah Multi-Tipe:**
  - Senjata dewa ber-enchant langka (`ApexsionsCustomEnchants`).
  - Setoran saldo langsung (Rupiah & Diamond) via `ApexsionsEconomyAPI`.
  - Poin EXP dan tiket level skip (`ApexsionsBattlepass`).
  - Kunci peti tingkat lebih tinggi.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 7,
        'position' => 2,
        'title' => 'Toko Kunci Dual-Currency (/crateshop) & Milestone Rewards',
        'slug' => 'toko-kunci-dan-milestone',
        'content' => <<<MARKDOWN
# Toko Kunci Dual-Currency (/crateshop) & Milestone Rewards

Untuk memberikan akses keadilan bagi seluruh pemain, kunci peti di Apexsions dapat diperoleh melalui gameplay aktif, misi peradaban, maupun dibeli melalui Toko Kunci Dual-Currency terintegrasi.

---

### Toko Kunci Dual-Currency (/crateshop)
- **Akses Toko:** Ketik perintah:
  ```text
  /crateshop
  ```
- **Dua Jalur Pembayaran:**
  - **Kunci Standar (Rupiah):** Kunci peti harian dan peti petualang dapat dibeli menggunakan mata uang hasil panen dan tambang (**Rupiah**).
  - **Kunci Elit & Mistis (Diamond):** Kunci peti berkasta tinggi (*Celestial, Mythic, Ancient*) dapat dibeli menggunakan **Diamond (💎)**.
- **Transaksi Atomik Aman:** Seluruh pembelian kunci dieksekusi melalui transaksi atomik perbankan `ApexsionsEconomyAPI`, memastikan saldo tidak pernah terpotong ganda dan kunci selalu masuk ke dompet virtual Anda secara instan.

---

### Sistem Hadiah Pencapaian (Milestone Rewards)
Di samping hadiah langsung dari dalam peti, pemain yang setia membuka peti akan menerima **Milestone Rewards** tambahan:
- **Akumulasi Buka Peti:** Setiap kali total pembukaan peti Anda mencapai angka tonggak sejarah (misalnya 10x, 25x, 50x, 100x pembukaan).
- **Klaim Tanpa Mengurangi Kunci:** Buka menu `/crate` dan klik tab **Milestones** untuk mengklaim hadiah pencapaian Anda secara cuma-cuma!
- **Hadiah Milestone:** Berisi item kosmetik eksklusif, gelar chat kehormatan langka, dan kunci peti legendaris.

---

### Matriks Perintah Peti Hadiah
| Perintah | Deskripsi | Hak Akses |
| :--- | :--- | :---: |
| `/crateshop` | Membuka Toko Kunci Peti Dual-Currency GUI | Seluruh Pemain |
| `/crate` | Melihat katalog peti, status kunci, dan tab Milestone | Seluruh Pemain |
| `/crate open <id>` | Membuka peti hadiah pilihan secara instan | Seluruh Pemain |
| `/crate preview <id>` | Melihat pratinjau isi hadiah dan persentase drop rate | Seluruh Pemain |
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // KATEGORI 8: EKOSISTEM BAHARI & PEMANCINGAN (FISHING) (Cat ID: 8)
    // =========================================================================
    [
        'category_id' => 8,
        'position' => 1,
        'title' => 'Ekosistem Pemancingan Apexsions: Active Reel, Zona AFK & Formula Bobot Gauss',
        'slug' => 'ekosistem-pemancingan-active-afk',
        'content' => <<<MARKDOWN
# Ekosistem Pemancingan Apexsions: Active Reel, Zona AFK & Formula Bobot Gauss

<div class="fandom-infobox">
    <div class="fandom-infobox-header">
        <h4 class="fandom-infobox-title">EKOSISTEM BAHARI</h4>
        <div class="fandom-infobox-subtitle">ApexsionsFishing • Dynamic Weight</div>
    </div>
    <div class="fandom-infobox-image">
        <img src="/assets/themes/apexsions/img/realm-sylvamoor.jpg" alt="Ekosistem Pemancingan Apexsions">
    </div>
    <table class="fandom-infobox-table">
        <tr><td class="fandom-infobox-label">Modul Resmi</td><td class="fandom-infobox-value">ApexsionsFishing</td></tr>
        <tr><td class="fandom-infobox-label">Katalog Spesies</td><td class="fandom-infobox-value">36 Spesies Ikan 3D (6 Kasta Rarity)</td></tr>
        <tr><td class="fandom-infobox-label">Distribusi Berat</td><td class="fandom-infobox-value">Kurva Gauss (0.5 kg s/d 2.000 kg)</td></tr>
        <tr><td class="fandom-infobox-label">Mekanik Utama</td><td class="fandom-infobox-value">Minigame Fisch &amp; Hybrid Auto-Fish 3 Kelas</td></tr>
        <tr><td class="fandom-infobox-label">Zona &amp; Event</td><td class="fandom-infobox-value"><code>/fishingarea</code>, <code>/fish bounty</code>, <code>/fish derby</code>, Surge</td></tr>
        <tr><td class="fandom-infobox-label">Brankas Ikan</td><td class="fandom-infobox-value"><code>/vault</code> (Hingga 30 Halaman)</td></tr>
        <tr><td class="fandom-infobox-label">Perintah Utama</td><td class="fandom-infobox-value"><code>/fish</code>, <code>/mancing</code>, <code>/autofish</code></td></tr>
    </table>
</div>

`ApexsionsFishing` adalah modul peradaban memancing komprehensif yang dirancang untuk **Apexsions — The Peak Civilizations**. Modul ini menghadirkan **36 spesies ikan 3D** dengan mekanik **Minigame Fisch** (*Active Reel*), **Hybrid Auto-Fish 3 kelas**, **Boost `/fishingarea` + Aura Komunitas**, **Pesanan Harian (`/fish bounty`)**, **Turnamen Derby (`/fish derby`)**, **Global Fishing Surge**, brankas ikan khusus, serta papan peringkat nelayan terbaik (*Top Angler*).

---

### Minigame Fisch (Active Reel) vs Boost `/fishingarea` + Aura Komunitas
1. **Minigame Fisch (Active Reel Engine):**
   - Saat pelampung kail disambar ikan, pemain memasuki minigame tarikan senar interaktif bergaya Fisch dengan indikator kontrol dan ketahanan joran (*Control* & *Resilience*).
   - Ketepatan menjaga posisi tangkapan di zona hijau menghasilkan tarikan lebih cepat, bonus EXP, pemicu pasif joran, serta peluang bobot trofi dan mutasi langka lebih tinggi.
2. **Boost `/fishingarea` & Aura Komunitas:**
   - Gunakan `/fishingarea` untuk berpindah langsung ke zona pemancingan resmi berproteksi WorldEdit yang aman dari gangguan monster malam.
   - Memancing di `/fishingarea` mengaktifkan **Boost Area** sekaligus **Aura Komunitas** — semakin ramai pemain memancing bersama di zona ini, bonus Luck dan peluang tangkapan bersama semakin meningkat!

---

### 6-Tier Kelangkaan Ikan & Kurva Bobot Gauss (Gaussian Curve)
Setiap spesimen ikan yang berhasil ditarik memiliki identitas unik berupa nama spesies, bioma penangkapan, dan berat badan spesimen (kg) yang dihitung secara matematis menggunakan kurva distribusi Gauss:

| Tier Kelangkaan | Peluang Relatif | Rentang Bobot Spesimen | Contoh Spesies Ikan Peradaban |
| :--- | :---: | :---: | :--- |
| **COMMON** | 35.0% - 20.0% | 0.5 - 6.5 kg | Lele Rawa, Mujair Kolam, Ikan Mas, Nila Kali |
| **UNCOMMON** | 15.0% - 8.0% | 2.0 - 9.0 kg | Kakap Merah, Bandeng Laut, Salmon Liar Arus Deras |
| **RARE** | 4.5% - 3.5% | 10.0 - 50.0 kg | Tuna Sirip Biru Samudra, Kerapu Karang Raksasa |
| **EPIC** | 1.8% - 1.2% | 40.0 - 220.0 kg | Pari Emas Surya, Marlin Biru, Barakuda Pemburu |
| **LEGENDARY** | 0.4% - 0.25% | 150.0 - 800.0 kg | Kraken Muda Pesisir, Megalodon Bayi, Naga Air Danau |
| **SECRET** | 0.05% - 0.03% | 500.0 - 2.000.0 kg | Leviathan Purbakala Sions, Abyssal Monarch |

---

### Formula Penjualan Ikan & Apresiasi Bobot Spesimen
Nilai jual ikan di pasar peradaban sangat bergantung pada bobot fisik spesimen yang Anda tangkap:

`Harga Jual Final = Base Price × [1 + ((Weight - Min Weight) / (Max Weight - Min Weight)) × 0.5] × Rod Bonus`

- **Apresiasi Bobot Hingga +50%:** Ikan dengan berat mendekati rekor maksimal bernilai hingga 50% lebih mahal dibanding spesimen kecil dari spesies yang sama!
- **Pencairan Atomik:** Hasil penjualan ikan disalurkan langsung ke rekening Rupiah Anda via `ApexsionsEconomyAPI`.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 8,
        'position' => 2,
        'title' => 'Fishing Vault (/vault), Toko Joran Kustom & Bursa Ikan Dinamis',
        'slug' => 'fishing-vault-dan-bursa-ikan',
        'content' => <<<MARKDOWN
# Fishing Vault (/vault), Toko Joran Kustom & Bursa Ikan Dinamis

Sebagai nelayan profesional di Apexsions, Anda dilengkapi fasilitas penyimpanan masif, toko peralatan memancing canggih, dan bursa penjualan hasil tangkapan.

---

### Fishing Vault Storage Multi-Halaman (/vault)
- **Kapasitas Masif:** Mendukung hingga **30 Halaman** penyimpanan brankas khusus, di mana setiap halaman berkapasitas 54 slot (total hingga 1.620 slot penyimpanan ikan!).
- **Filter Validasi Ketat (Fishing-Only Validation):** Untuk menjaga kebersihan data dan mencegah brankas dijadikan gudang perkakas umum, Fishing Vault **hanya menerima item tangkapan ikan resmi** Apexsions. Blok bangunan, senjata, dan armor vanilla otomatis ditolak saat dipindahkan.
- **Skema Buka Kunci Halaman Dual-Currency (`/fish vaultshop`):**
  - **Halaman 2 s/d 5:** Dibuka menggunakan koin **Rupiah** (biaya berjenjang Rp 25.000 s/d Rp 200.000).
  - **Halaman 6 s/d 30:** Dibuka menggunakan **Diamond (💎)** (biaya berjenjang 25 💎 s/d 500 💎).

---

### Toko Joran Kustom & Hybrid Auto-Fish 3 Kelas (`/fish shop` & `/autofish`)
- Buka katalog joran dengan perintah `/fish shop` dan aktifkan/matikan mode otomatis kapan saja lewat `/autofish`.
- **36 Spesies Ikan 3D & Minigame Fisch:** Semua joran kompatibel dengan 36 spesies ikan 3D kustom serta minigame tarikan senar Fisch untuk bonus progres, bobot, dan mutasi.
- **Hybrid Auto-Fish 3 Kelas (Adil & Terukur):**
  1. **Kelas Auto-Catch Terbuka (Semua Pemain):** `Steady Craft Rod` & `Fortune Gilded Rod` langsung mendukung Auto-Catch dan Mode Manual untuk seluruh pemain (termasuk Wanderer) memakai kuota umpan virtual.
  2. **Kelas Hybrid Unlock Rank:** `Trident Rod` membuka Auto-Catch mulai kasta **Ascendant** (+10% Hemat Umpan), sedangkan `Rod of the Depths` membuka Auto-Catch mulai kasta **Archon** (+20% Hemat Umpan & +10% Cepat AFK). Kasta **Sovereign** (+30% Hemat Umpan / +15% Cepat AFK), **Emperor** (+40% / +20%), dan **Sions** (+50% / +25%) menikmati Hybrid Auto-Fish penuh.
  3. **Kelas Prestise Manual Fisch:** `Destiny Rod` dan `Heaven's Rod` berfokus pada permainan aktif Minigame Fisch dengan kontrol bar terlebar dan pasif mutasi khusus agar puncak performa tetap berbasis skill.

---

### Boost `/fishingarea` + Aura Komunitas, Pesanan Harian, Derby & Global Fishing Surge
- **Boost `/fishingarea` & Aura Komunitas:** Memancing bersama di zona `/fishingarea` memicu Boost Area dan Aura Komunitas yang meningkatkan keberuntungan tangkapan bagi seluruh pemancing di lokasi.
- **Pesanan Harian (`/fish bounty`):** Selesaikan kontrak pesanan spesies ikan harian untuk mengklaim hadiah bonus Rupiah, EXP, dan progres nelayan ekstra.
- **Turnamen Derby (`/fish derby`):** Ikuti kompetisi pemancingan berkala untuk memperebutkan trofi tangkapan terberat, peringkat tertinggi, dan hadiah eksklusif.
- **Global Fishing Surge:** Booster komunitas non-P2W (tersedia di Webstore dalam paket 15 Menit & 30 Menit) yang mengaktifkan **2x Luck**, **1.5x Weight**, dan **1.5x Treasure/Book** untuk **seluruh server** beserta siaran kredit nama sponsor!

---

### Kuota Umpan Virtual (Bait System /fish bait)
- Simpan umpan Anda secara digital tanpa memenuhi slot tas inventaris!
- Beli kuota umpan virtual melalui menu `/fish bait`. Setiap lemparan kail dengan umpan aktif melipatgandakan peluang menangkap ikan tier Rare, Epic, Legendary, hingga Secret.

---

### Papan Peringkat Top Angler & Kebijakan Pengecualian Staf
- Cek nelayan terhebat di server melalui perintah:
  ```text
  /fish top
  ```
- **Kebijakan Pengecualian 6-Lapis (Leaderboard Exemption):** Sesuai protokol integritas, seluruh akun staf (bobot ≥ 80), operator (OP), dan entitas Conclave otomatis dikecualikan dari papan peringkat, menjamin trofi nelayan sejati murni diraih oleh warga komunitas!
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],

    // =========================================================================
    // KATEGORI 9: SISTEM TEMPUR RPG & KEDAULATAN (Cat ID: 9)
    // =========================================================================
    [
        'category_id' => 9,
        'position' => 1,
        'title' => 'Sistem Tempur RPG: Smart PvP Normalizer & Ekosistem 6-Tier Monster',
        'slug' => 'sistem-tempur-rpg-dan-monster',
        'content' => <<<MARKDOWN
# Sistem Tempur RPG: Smart PvP Normalizer & Ekosistem 6-Tier Monster

<div class="fandom-infobox">
    <div class="fandom-infobox-header">
        <h4 class="fandom-infobox-title">SISTEM TEMPUR RPG</h4>
        <div class="fandom-infobox-subtitle">Unified Combat Engine • Smart Normalizer</div>
    </div>
    <div class="fandom-infobox-image">
        <img src="/assets/themes/apexsions/img/package-emperor.jpg" alt="Sistem Tempur RPG Apexsions">
    </div>
    <table class="fandom-infobox-table">
        <tr><td class="fandom-infobox-label">Engine Tempur</td><td class="fandom-infobox-value">Unified Combat Engine (ApexsionsCore)</td></tr>
        <tr><td class="fandom-infobox-label">Penyeimbang Duel</td><td class="fandom-infobox-value">Smart PvP Normalizer (Dynamic Compression)</td></tr>
        <tr><td class="fandom-infobox-label">Tingkatan Monster</td><td class="fandom-infobox-value">6 Tier Ekosistem (Common s/d Primordial)</td></tr>
        <tr><td class="fandom-infobox-label">Atribut Tempur</td><td class="fandom-infobox-value">Health, Defense, Strength, Speed, Crit</td></tr>
        <tr><td class="fandom-infobox-label">Pemeriksaan Profil</td><td class="fandom-infobox-value"><code>/k profile</code> atau <code>/k info</code></td></tr>
    </table>
</div>

Untuk menghadirkan pertempuran peradaban yang seru, mendalam, dan bebas dari fenomena *pay-to-win* yang merusak, Apexsions menerapkan **Unified Combat Engine** dengan sistem **Smart PvP Normalizer** dan **Ekosistem 6-Tier Monster**.

---

### Smart PvP Normalizer (Keadilan Duel Antar-Pemain)
Banyak server RPG mengalami kegagalan di mana pemain donatur atau pemain lama dapat membunuh pemain lain dalam 1 kali tebasan (*one-hit kill*), membuat pemain baru merasa frustrasi dan meninggalkan pertempuran.

Apexsions mengatasi masalah ini secara elegan:
1. **Dynamic Compression Ratio:** Saat dua pemain bertarung dalam mode PvP, sistem secara cerdas mengompresi selisih damage dan defense berlebih dari Custom Enchants kasta tinggi.
2. **Kemenangan Berbasis Skill:** Duel antar-pemain tetap ditentukan oleh kemampuan gerak lincah (*strafing*), ketepatan waktu ayunan pedang (*attack timing*), pemanfaatan medan tempur, serta koordinasi regu.
3. **Kepuasan PvE Tetap Terjaga:** Kompresi ini **hanya berlaku pada duel antar-pemain (PvP)**. Saat melawan monster, dungeon boss, dan raid boss Valerius di alam liar (PvE), kekuatan penuh zirah dan senjata Anda bekerja 100% tanpa pemotongan!

---

### Ekosistem Monster 6-Tier & Dynamic Scaling
Monster malam di alam liar dan gua tambang terdalam bukan sekadar zombie biasa. Mereka terbagi ke dalam **6 Tingkatan Kasta Ekosistem**:

| Tier Monster | Penanda Visual / Aura | Skala Kekuatan | Ciri Khas & Perilaku Tempur |
| :--- | :--- | :---: | :--- |
| **Tier 1: COMMON** | Tanpa Aura Partikel | 1.0x | Monster standar vanilla dengan pergerakan normal. |
| **Tier 2: UNCOMMON** | Partikel Percikan Abu | 1.5x | Kecepatan lari meningkat dan memiliki perisai zirah besi. |
| **Tier 3: RARE** | Partikel Api Biru | 2.5x | Serangan menimbulkan efek racun dan knockback kuat. |
| **Tier 4: ELITE** | Partikel Petir Ungu | 4.0x | Mampu memanggil anak buah (*minions*) dan kebal panah proyektil. |
| **Tier 5: MYTHIC** | Partikel Aura Keemasan | 7.0x | Mini-boss wilayah dengan ledakan gempa dan regenerasi nyawa. |
| **Tier 6: PRIMORDIAL** | Kabut Kegelapan Umbra | 15.0x | Monster anomali purba dengan serangan pengabaian armor (*true damage*). |

---

### Pengecekan Profil RPG Mandiri (/k profile)
Pemain dapat memeriksa seluruh rincian atribut tempur, bonus kerajaan aktif, status set armor, serta akumulasi level progres peradaban melalui antarmuka grafis modern:
```text
/k profile [player]
```
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],
    [
        'category_id' => 9,
        'position' => 2,
        'title' => 'Mekanik Kedaulatan: Single-Player Sleep, Autentikasi /premium & Keamanan Anti-Exploit',
        'slug' => 'mekanik-kedaulatan-dan-keamanan',
        'content' => <<<MARKDOWN
# Mekanik Kedaulatan: Single-Player Sleep, Autentikasi /premium & Keamanan Anti-Exploit

Kualitas hidup (*Quality of Life*) dan keamanan berintegritas tinggi adalah prioritas fundamental dalam pengembangan ekosistem Apexsions.

---

### Subkultur Siklus Tidur (Single-Player Sleep Engine)
- **Cukup 1 Pemain Tidur:** Di server publik biasa, seluruh pemain yang sedang online wajib tidur bersamaan agar malam terlewati—hal yang mustahil tercapai pada server berpopulasi aktif.
- **Transisi Halus Sinematik:** Di Apexsions, saat salah satu warga merebahkan diri di atas ranjang:
  - Seluruh server menerima siaran pesan sinematik:
    ```text
    [Apexsions] PlayerName sedang tidur. Melewati malam menuju fajar...
    ```
  - Waktu dunia beralih secara halus ke pagi hari.
  - Hujan lebat dan badai petir otomatis dihentikan menjadi cuaca cerah benderang!

---

### Autentikasi Cerdas Tanpa Hambatan (/premium)
Bagi pemain yang menggunakan akun Minecraft Original (baik Java Edition maupun Bedrock Edition via Microsoft):
- Ketik perintah di lobi:
  ```text
  /premium
  ```
- **Prosedur Konfirmasi 2-Tahap:** Sistem akan menampilkan peringatan keamanan resmi untuk memastikan nama akun Anda benar-benar terdaftar di Mojang/Microsoft.
- **1x Kick By-Design:** Server akan memutuskan sambungan Anda sekali saja untuk mendaftarkan enkripsi UUID resmi ke sistem autentikasi FastLogin.
- **Bebas Password Selamanya:** Pada sesi login berikutnya, koneksi Anda diverifikasi secara kriptografis di latar belakang. Anda tidak perlu lagi repot mengetik `/login`!

---

### Universal Essentials-Style PlayerResolver
- Seluruh perintah di 9 plugin ekosistem Apexsions (`/pay`, `/trade`, `/mail`, `/report`, `/bounty`, `/k profile`, `/crate key`, dll.) kini ditenagai oleh **Universal PlayerResolver**.
- Memungkinkan pemain mengetik nama teman secara fleksibel, mendukung auto-completion tab instan untuk pemain online maupun pemain yang sedang offline.

---

### Sistem Keamanan Otoritatif Server (Watchdog & Anti-Exploit)
Server dilindungi oleh serangkaian penjaga keamanan otomatis tanpa kompromi:
1. **ClaimProtectionListener:** Perlindungan anti-griefing mutlak atas seluruh teritori berdaulat dan proteksi peti brankas.
2. **Anti-Xray Ore Mining Spike Tracker:** Menganalisis rasio galian bijih tambang berharga secara statistik untuk mendeteksi penggunaan texture pack X-Ray ilegal.
3. **Redstone Watchdog Listener:** Mendeteksi dan melumpuhkan osilasi mesin clock redstone cepat (*rapid loop*) yang berpotensi membebani kinerja CPU server.
4. **Movement & Combat Security Gatekeeper:** Mencegah eksploitasi fly hack, speed hack, reach hacking, killaura, serta packet injection berbahaya.
MARKDOWN
        ,
        'created_at' => $now,
        'updated_at' => $now,
    ],

];

foreach ($wikiPages as $p) {
    DB::table('wiki_pages')->insert($p);
    echo "  -> Article added: {$p['title']} (Cat ID: {$p['category_id']})\n";
}

if ($driver === 'sqlite') {
    DB::statement('PRAGMA foreign_keys = ON;');
} else {
    DB::statement('SET FOREIGN_KEY_CHECKS=1;');
}

echo "\n==========================================================\n";
echo "   SYNCHRONIZATION COMPLETED SUCCESSFULLY! \n";
echo "==========================================================\n";
