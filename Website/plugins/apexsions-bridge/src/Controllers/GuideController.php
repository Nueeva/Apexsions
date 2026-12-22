<?php

namespace Azuriom\Plugin\ApexsionsBridge\Controllers;

use Azuriom\Http\Controllers\Controller;
use Illuminate\Contracts\View\View;
use Illuminate\Http\RedirectResponse;

class GuideController extends Controller
{
    public function index(): RedirectResponse
    {
        return redirect()->route('apexsions-bridge.guide.fishing');
    }

    /**
     * Interactive visual Codex for Apexsions V6.0 Fishing (48 3D fish, 15 3D rods,
     * 4 minigames, 6 Entropy skills, 10 augments, Angler Armor Set & 3-block Totem).
     */
    public function fishing(): View
    {
        $fishes = [
            // WATER (36)
            ['id'=>'river_gudgeon','name'=>'Ikan Wader Perak','env'=>'WATER','rarity'=>'COMMON','price'=>65,'wmin'=>0.3,'wmax'=>2.2,'time'=>'ANY','cmd'=>3009],
            ['id'=>'pond_carp','name'=>'Ikan Karper Danau','env'=>'WATER','rarity'=>'COMMON','price'=>85,'wmin'=>1.0,'wmax'=>5.0,'time'=>'ANY','cmd'=>3010],
            ['id'=>'swamp_catfish','name'=>'Ikan Lele Rawa','env'=>'WATER','rarity'=>'COMMON','price'=>110,'wmin'=>1.2,'wmax'=>6.5,'time'=>'ANY','cmd'=>3011],
            ['id'=>'moonlight_anchovy','name'=>'Ikan Teri Bulan','env'=>'WATER','rarity'=>'COMMON','price'=>75,'wmin'=>0.2,'wmax'=>1.5,'time'=>'NIGHT','cmd'=>3012],
            ['id'=>'silver_milkfish','name'=>'Ikan Bandeng Perak','env'=>'WATER','rarity'=>'COMMON','price'=>75,'wmin'=>0.6,'wmax'=>3.5,'time'=>'ANY','cmd'=>3019],
            ['id'=>'moss_gourami','name'=>'Ikan Gurame Lumut','env'=>'WATER','rarity'=>'COMMON','price'=>95,'wmin'=>1.2,'wmax'=>5.5,'time'=>'ANY','cmd'=>3020],
            ['id'=>'coastal_mackerel','name'=>'Ikan Kembung Pesisir','env'=>'WATER','rarity'=>'COMMON','price'=>80,'wmin'=>0.4,'wmax'=>2.4,'time'=>'ANY','cmd'=>3021],
            ['id'=>'sand_mullet','name'=>'Ikan Belanak Pasir','env'=>'WATER','rarity'=>'COMMON','price'=>90,'wmin'=>0.5,'wmax'=>3.0,'time'=>'ANY','cmd'=>3022],
            ['id'=>'crimson_snapper','name'=>'Kakap Merah Karang','env'=>'WATER','rarity'=>'UNCOMMON','price'=>195,'wmin'=>1.8,'wmax'=>8.5,'time'=>'ANY','cmd'=>3014],
            ['id'=>'coral_mandarin','name'=>'Ikan Mandarin Karang','env'=>'WATER','rarity'=>'UNCOMMON','price'=>210,'wmin'=>0.3,'wmax'=>2.5,'time'=>'ANY','cmd'=>3006],
            ['id'=>'spined_porcupinefish','name'=>'Ikan Landak Laut','env'=>'WATER','rarity'=>'UNCOMMON','price'=>270,'wmin'=>0.8,'wmax'=>3.5,'time'=>'ANY','cmd'=>3013],
            ['id'=>'lake_bass','name'=>'Ikan Baramundi Muara','env'=>'WATER','rarity'=>'UNCOMMON','price'=>340,'wmin'=>3.5,'wmax'=>12.0,'time'=>'ANY','cmd'=>3015],
            ['id'=>'golden_pomfret','name'=>'Bawal Emas Nusantara','env'=>'WATER','rarity'=>'UNCOMMON','price'=>230,'wmin'=>1.5,'wmax'=>6.8,'time'=>'ANY','cmd'=>3023],
            ['id'=>'anemone_clownfish','name'=>'Ikan Badut Anemon','env'=>'WATER','rarity'=>'UNCOMMON','price'=>200,'wmin'=>0.2,'wmax'=>1.4,'time'=>'ANY','cmd'=>3024],
            ['id'=>'azure_stingray','name'=>'Pari Biru Terumbu','env'=>'WATER','rarity'=>'UNCOMMON','price'=>310,'wmin'=>4.5,'wmax'=>18.0,'time'=>'ANY','cmd'=>3025],
            ['id'=>'reef_squid','name'=>'Cumi Karang Merah','env'=>'WATER','rarity'=>'UNCOMMON','price'=>285,'wmin'=>1.0,'wmax'=>5.2,'time'=>'NIGHT','cmd'=>3026],
            ['id'=>'bluefin_tuna','name'=>'Tuna Sirip Biru','env'=>'WATER','rarity'=>'RARE','price'=>950,'wmin'=>15.0,'wmax'=>65.0,'time'=>'ANY','cmd'=>3002],
            ['id'=>'golden_stingray','name'=>'Ikan Pari Emas','env'=>'WATER','rarity'=>'RARE','price'=>1350,'wmin'=>10.0,'wmax'=>45.0,'time'=>'ANY','cmd'=>3003],
            ['id'=>'abyssal_lantern','name'=>'Ikan Lentera Palung','env'=>'WATER','rarity'=>'RARE','price'=>1650,'wmin'=>6.0,'wmax'=>28.0,'time'=>'NIGHT','cmd'=>3005],
            ['id'=>'blacktip_reef_shark','name'=>'Hiu Sirip Hitam','env'=>'WATER','rarity'=>'RARE','price'=>1250,'wmin'=>25.0,'wmax'=>95.0,'time'=>'ANY','cmd'=>3027],
            ['id'=>'lightning_barracuda','name'=>'Barakuda Petir','env'=>'WATER','rarity'=>'RARE','price'=>1450,'wmin'=>12.0,'wmax'=>48.0,'time'=>'ANY','cmd'=>3028],
            ['id'=>'royal_kohaku_koi','name'=>'Koi Kohaku Kerajaan','env'=>'WATER','rarity'=>'RARE','price'=>1550,'wmin'=>4.0,'wmax'=>18.0,'time'=>'ANY','cmd'=>3029],
            ['id'=>'swordfish','name'=>'Ikan Todak Samudra','env'=>'WATER','rarity'=>'EPIC','price'=>3400,'wmin'=>40.0,'wmax'=>140.0,'time'=>'ANY','cmd'=>3004],
            ['id'=>'ancient_arapaima','name'=>'Arapaima Sungai Tua','env'=>'WATER','rarity'=>'EPIC','price'=>4600,'wmin'=>60.0,'wmax'=>220.0,'time'=>'ANY','cmd'=>3001],
            ['id'=>'crystal_dragonet','name'=>'Ikan Naga Kristal','env'=>'WATER','rarity'=>'EPIC','price'=>5200,'wmin'=>35.0,'wmax'=>110.0,'time'=>'ANY','cmd'=>3016],
            ['id'=>'abyssal_electric_eel','name'=>'Belut Listrik Palung','env'=>'WATER','rarity'=>'EPIC','price'=>4100,'wmin'=>22.0,'wmax'=>85.0,'time'=>'NIGHT','cmd'=>3030],
            ['id'=>'giant_napoleon_wrasse','name'=>'Ikan Napoleon Raksasa','env'=>'WATER','rarity'=>'EPIC','price'=>4800,'wmin'=>55.0,'wmax'=>190.0,'time'=>'ANY','cmd'=>3031],
            ['id'=>'ancient_coelacanth','name'=>'Coelacanth Purba','env'=>'WATER','rarity'=>'EPIC','price'=>5500,'wmin'=>45.0,'wmax'=>135.0,'time'=>'NIGHT','cmd'=>3032],
            ['id'=>'megalodon_pup','name'=>'Megalodon Muda','env'=>'WATER','rarity'=>'LEGENDARY','price'=>19000,'wmin'=>150.0,'wmax'=>550.0,'time'=>'ANY','cmd'=>3017],
            ['id'=>'kraken_tentacle_fish','name'=>'Ikan Bayangan Palung','env'=>'WATER','rarity'=>'LEGENDARY','price'=>26000,'wmin'=>200.0,'wmax'=>800.0,'time'=>'ANY','cmd'=>3018],
            ['id'=>'ocean_hammerhead','name'=>'Hiu Martil Samudra','env'=>'WATER','rarity'=>'LEGENDARY','price'=>22500,'wmin'=>180.0,'wmax'=>620.0,'time'=>'ANY','cmd'=>3033],
            ['id'=>'crystal_narwhal','name'=>'Narwhal Tanduk Kristal','env'=>'WATER','rarity'=>'LEGENDARY','price'=>25000,'wmin'=>220.0,'wmax'=>750.0,'time'=>'ANY','cmd'=>3034],
            ['id'=>'solterra_sea_dragon','name'=>'Naga Laut Solterra','env'=>'WATER','rarity'=>'LEGENDARY','price'=>28500,'wmin'=>190.0,'wmax'=>680.0,'time'=>'ANY','cmd'=>3035],
            ['id'=>'leviathan_essence','name'=>'Inti Leviathan','env'=>'WATER','rarity'=>'SECRET','price'=>160000,'wmin'=>500.0,'wmax'=>1600.0,'time'=>'ANY','cmd'=>3007],
            ['id'=>'celestial_aether_koi','name'=>'Koi Aetherion','env'=>'WATER','rarity'=>'SECRET','price'=>200000,'wmin'=>600.0,'wmax'=>2000.0,'time'=>'ANY','cmd'=>3008],
            ['id'=>'abyssal_kraken_king','name'=>'Raja Kraken Palung','env'=>'WATER','rarity'=>'SECRET','price'=>220000,'wmin'=>650.0,'wmax'=>2200.0,'time'=>'NIGHT','cmd'=>3036],
            // LAVA (6)
            ['id'=>'ember_guppy','name'=>'Guppy Bara','env'=>'LAVA','rarity'=>'COMMON','price'=>110,'wmin'=>0.4,'wmax'=>2.0,'time'=>'ANY','cmd'=>3037],
            ['id'=>'magma_carp','name'=>'Karpus Magma','env'=>'LAVA','rarity'=>'UNCOMMON','price'=>380,'wmin'=>2.0,'wmax'=>9.0,'time'=>'ANY','cmd'=>3038],
            ['id'=>'obsidian_eel','name'=>'Belut Obsidian','env'=>'LAVA','rarity'=>'RARE','price'=>1850,'wmin'=>6.0,'wmax'=>24.0,'time'=>'ANY','cmd'=>3039],
            ['id'=>'cinder_pike','name'=>'Pike Abu Pijar','env'=>'LAVA','rarity'=>'EPIC','price'=>7600,'wmin'=>18.0,'wmax'=>68.0,'time'=>'ANY','cmd'=>3040],
            ['id'=>'volcanic_koi','name'=>'Koi Vulkanik','env'=>'LAVA','rarity'=>'LEGENDARY','price'=>32000,'wmin'=>80.0,'wmax'=>280.0,'time'=>'ANY','cmd'=>3041],
            ['id'=>'inferno_leviathan','name'=>'Leviathan Inferno','env'=>'LAVA','rarity'=>'SECRET','price'=>215000,'wmin'=>550.0,'wmax'=>1800.0,'time'=>'ANY','cmd'=>3042],
            // VOID (6)
            ['id'=>'chorus_minnow','name'=>'Minnow Chorus','env'=>'VOID','rarity'=>'COMMON','price'=>160,'wmin'=>0.3,'wmax'=>1.8,'time'=>'ANY','cmd'=>3043],
            ['id'=>'ender_salmon','name'=>'Salmon Ender','env'=>'VOID','rarity'=>'UNCOMMON','price'=>540,'wmin'=>2.5,'wmax'=>10.5,'time'=>'ANY','cmd'=>3044],
            ['id'=>'rift_jellyfish','name'=>'Ubur-Ubur Retakan','env'=>'VOID','rarity'=>'RARE','price'=>2600,'wmin'=>5.0,'wmax'=>20.0,'time'=>'ANY','cmd'=>3045],
            ['id'=>'astral_barracuda','name'=>'Barakuda Astral','env'=>'VOID','rarity'=>'EPIC','price'=>9800,'wmin'=>22.0,'wmax'=>85.0,'time'=>'ANY','cmd'=>3046],
            ['id'=>'nebula_ray','name'=>'Pari Nebula','env'=>'VOID','rarity'=>'LEGENDARY','price'=>42000,'wmin'=>120.0,'wmax'=>420.0,'time'=>'ANY','cmd'=>3047],
            ['id'=>'abyssal_void_dragon','name'=>'Naga Void Abyssal','env'=>'VOID','rarity'=>'SECRET','price'=>260000,'wmin'=>700.0,'wmax'=>2400.0,'time'=>'ANY','cmd'=>3048],
        ];

        $rods = [
            ['id'=>'standard_autocatch','name'=>'Steady Craft Rod','rp'=>25000,'dm'=>50,'lvl'=>1,'luck'=>0,'weight'=>0,'mode'=>'NATIVE','passive'=>'NONE'],
            ['id'=>'trident_rod','name'=>'Trident Rod','rp'=>160000,'dm'=>300,'lvl'=>10,'luck'=>45,'weight'=>25,'mode'=>'RANK_HYBRID','passive'=>'ATLANTEAN_SLASH'],
            ['id'=>'lucky_autocatch','name'=>'Fortune Gilded Rod','rp'=>95000,'dm'=>180,'lvl'=>15,'luck'=>25,'weight'=>20,'mode'=>'NATIVE','passive'=>'NONE'],
            ['id'=>'solterra_sunfire_rod','name'=>'Solterra Sunfire Rod','rp'=>260000,'dm'=>480,'lvl'=>20,'luck'=>50,'weight'=>30,'mode'=>'RANK_HYBRID','passive'=>'SOLAR_FLARE'],
            ['id'=>'rod_of_the_depths','name'=>'Rod of the Depths','rp'=>380000,'dm'=>700,'lvl'=>25,'luck'=>55,'weight'=>40,'mode'=>'RANK_HYBRID','passive'=>'SHADOW_ECHO'],
            ['id'=>'jade_mystic_rod','name'=>'Jade Mystic Rod','rp'=>420000,'dm'=>760,'lvl'=>28,'luck'=>60,'weight'=>35,'mode'=>'RANK_HYBRID','passive'=>'JADE_SERENITY'],
            ['id'=>'verdant_earth_rod','name'=>'Verdant Earth Rod','rp'=>440000,'dm'=>800,'lvl'=>30,'luck'=>65,'weight'=>45,'mode'=>'RANK_HYBRID','passive'=>'VERDANT_BLOOM'],
            ['id'=>'destiny_rod','name'=>'Destiny Rod','rp'=>520000,'dm'=>950,'lvl'=>35,'luck'=>80,'weight'=>30,'mode'=>'MANUAL_ONLY','passive'=>'SHINY_PRISM'],
            ['id'=>'crimson_rose_rod','name'=>'Crimson Rose Rod','rp'=>590000,'dm'=>1050,'lvl'=>38,'luck'=>88,'weight'=>38,'mode'=>'MANUAL_ONLY','passive'=>'PETAL_CHARM'],
            ['id'=>'emerald_emissary_rod','name'=>'Emerald Emissary Rod','rp'=>640000,'dm'=>1150,'lvl'=>40,'luck'=>85,'weight'=>42,'mode'=>'RANK_HYBRID','passive'=>'TOXIC_SURGE'],
            ['id'=>'heavens_rod','name'=>"Heaven's Rod",'rp'=>950000,'dm'=>1650,'lvl'=>50,'luck'=>110,'weight'=>55,'mode'=>'MANUAL_ONLY','passive'=>'HEAVENLY_BLESSING'],
            ['id'=>'stellar_nebula_rod','name'=>'Stellar Nebula Rod','rp'=>1150000,'dm'=>1950,'lvl'=>55,'luck'=>120,'weight'=>58,'mode'=>'RANK_HYBRID','passive'=>'STELLAR_TIDE'],
            ['id'=>'galaxy_astral_rod','name'=>'Galaxy Astral Rod','rp'=>1450000,'dm'=>2400,'lvl'=>65,'luck'=>135,'weight'=>65,'mode'=>'RANK_HYBRID','passive'=>'ASTRAL_VORTEX'],
            ['id'=>'wukong_imperial_rod','name'=>'Wukong Imperial Rod','rp'=>1750000,'dm'=>2900,'lvl'=>70,'luck'=>145,'weight'=>72,'mode'=>'MANUAL_ONLY','passive'=>'MONKEY_KING_LUCK'],
            ['id'=>'dragonic_born_rod','name'=>'Dragonic Born Rod','rp'=>2450000,'dm'=>3900,'lvl'=>80,'luck'=>165,'weight'=>85,'mode'=>'MANUAL_ONLY','passive'=>'DRAGON_FURY'],
        ];

        $skills = [
            ['name'=>'Pemancing Ulung','cost'=>250,'effect'=>'+5% Core XP / level (maks +25%)','desc'=>'Meningkatkan perolehan Core XP dari setiap ikan.'],
            ['name'=>'Pemburu Harta','cost'=>350,'effect'=>'+4% Luck / level (maks +20%)','desc'=>'Menaikkan peluang ikan langka & peti harta karun.'],
            ['name'=>'Tangkapan Raksasa','cost'=>300,'effect'=>'+4% Bobot / level (maks +20%)','desc'=>'Memperbesar bobot alami ikan & nilai jual.'],
            ['name'=>'Pemanen Entropy','cost'=>350,'effect'=>'+8% Entropy / level (maks +40%)','desc'=>'Memaksimalkan panen Entropy per tangkapan.'],
            ['name'=>'Tangan Cekatan','cost'=>300,'effect'=>'-4% Waktu Tunggu / level (maks -20%)','desc'=>'Mempercepat sambaran di Air, Lava & Void.'],
            ['name'=>'Mata Pedagang','cost'=>400,'effect'=>'+4% Harga Jual / level (maks +20%)','desc'=>'Menjual ikan lebih mahal di pasar /fish sell.'],
        ];

        $augments = [
            ['name'=>'Solar Rage','cost'=>350,'effect'=>'+18% Luck di Siang Cerah'],
            ['name'=>'Call of the Storm','cost'=>400,'effect'=>'+25% Luck saat Hujan / Badai'],
            ['name'=>'Precision Cutting','cost'=>350,'effect'=>'+30% Bonus Entropy'],
            ['name'=>'Hot Spot','cost'=>450,'effect'=>'+20% Bobot Ikan'],
            ['name'=>'Master Angler','cost'=>500,'effect'=>'+6% Control & +10% Resilience'],
            ['name'=>'Trophy Hunter','cost'=>650,'effect'=>'+15% Peluang Rare–Secret'],
            ['name'=>'Swift Line','cost'=>450,'effect'=>'-15% Waktu Tunggu Gigitan'],
            ['name'=>'Tidal Greed','cost'=>600,'effect'=>'+15% Nilai Jual Ikan'],
            ['name'=>'Twin Cast','cost'=>700,'effect'=>'+1–2 Kail Ganda (Multi-Bobber)'],
            ['name'=>'Abyssal Call','cost'=>650,'effect'=>'+12% Sea Creature & +18% Lava/Void Luck'],
        ];

        return view('apexsions-bridge::fishing-guide', [
            'fishes' => $fishes,
            'rods' => $rods,
            'skills' => $skills,
            'augments' => $augments,
        ]);
    }
}
