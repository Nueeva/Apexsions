package com.apexsions.core.cosmetics;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.cosmetics.condition.*;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.vfx.VfxDisplayManager;
import com.apexsions.core.vfx.VfxModel;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unified 3D Wearable & Particle/Pixel VFX Cosmetics Engine.
 * Manages 19 Wings/Capes, 15 Crowns/Horns/Halos, 3 Native 1.21.4+ Armor Skins,
 * 10 Animated .mcmeta Pixel Auras, plus classic Particle Auras, Trails, and Kill FX.
 */
public class CosmeticsManager implements Listener {

    private final ApexsionsCorePlugin plugin;
    private final Map<String, CosmeticItem> cosmetics = new LinkedHashMap<>();
    private final Map<UUID, Map<CosmeticType, String>> equippedState = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> persistentUnlocks = new ConcurrentHashMap<>();
    private final File stateFile;
    private BukkitTask particleTask;
    private double currentAngle = 0.0;
    private long tickCounter = 0;

    public CosmeticsManager(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
        this.stateFile = new File(plugin.getDataFolder(), "cosmetics-state.yml");
        registerDefaultCosmetics();
        loadState();
    }

    private void registerDefaultCosmetics() {
        // =========================================================================
        // 1. WINGS & CAPES 3D (CMD 7001..7021 — 19 Items, Paper 26.3 Safe)
        // =========================================================================
        regWing("wings_solar_seraphim", 7001, "<gradient:#f59e0b:#fef08a><bold>Solar Seraphim Wings</bold></gradient>",
                "Sayap phoenix 4-lapis Solterra. Aktif: Shift di udara (Phoenix Updraft).", new KingdomCondition("SOLTERRA", 30));
        regWing("wings_storm_valkyrie", 7002, "<gradient:#38bdf8:#e0f2fe><bold>Storm Valkyrie Dragon Wings</bold></gradient>",
                "Sayap naga petir Zenithar. Aktif: Shift di udara (Tempest Gale Dash).", new KingdomCondition("ZENITHAR", 30));
        regWing("wings_sylvamoor_verdant", 7003, "<gradient:#22c55e:#bbf7d0><bold>Sylvamoor Verdant Wings</bold></gradient>",
                "Sayap daun zamrud Sylvamoor. Aktif: Shift di udara (Sylvan Breeze Vault).", new KingdomCondition("SYLVAMOOR", 30));
        regWing("wings_abyssal_rift", 7004, "<gradient:#9333ea:#38bdf8><bold>Abyssal Rift Wings</bold></gradient>",
                "Sayap naga dimensi Abyssal. Aktif: Shift di udara (Rift Phase Blink).", new LevelCondition(65));
        regWing("wings_crimson_demon", 7005, "<gradient:#dc2626:#f97316><bold>Crimson Demon Wings</bold></gradient>",
                "Sayap iblis merah menyala beranimasi (Brutal Legends).", new PermissionCondition(Permissions.COSMETICS_VIP, "Crate / Webstore / Rank VIP"));
        regWing("wings_lucifer_night", 7006, "<gradient:#7e22ce:#e879f9><bold>Lucifer Night Wings</bold></gradient>",
                "Sayap malam ungu gelap bersigil kuno.", new PermissionCondition(Permissions.COSMETICS_VIP, "Crate / Webstore / Rank VIP"));
        regWing("cape_sloth_rune", 7007, "<gradient:#c084fc:#f472b6><bold>Sloth Animated Rune Cape</bold></gradient>",
                "Jubah ungu beranimasi + 3 kubus elemen melayang.", new LevelCondition(45));
        regWing("cape_vel_crimson", 7008, "<gradient:#ef4444:#fb923c><bold>Vel Crimson Royal Robe</bold></gradient>",
                "Jubah ksatria merah menyala dengan animasi bara.", new LevelCondition(40));
        regWing("wings_galaxy_nebula", 7009, "<gradient:#818cf8:#f472b6><bold>Galaxy Nebula Wings</bold></gradient>",
                "Sayap nebula galaksi dengan rune bintang melayang.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmic Crate / Webstore"));
        regWing("cape_galaxy_quiver", 7010, "<gradient:#6366f1:#38bdf8><bold>Galaxy Astral Quiver</bold></gradient>",
                "Tabung panah kosmik untuk pemanah elit.", new LevelCondition(25));

        // 11 Celestial Cosmetics Wings
        regWing("wings_moon_angel", 7011, "<gradient:#93c5fd:#e0e7ff><bold>Moon Angel Wings</bold></gradient>",
                "Sayap malaikat bulan purnama berkilau.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmetic Crate / Webstore"));
        regWing("wings_star_angel", 7012, "<gradient:#c4b5fd:#fef08a><bold>Star Angel Wings</bold></gradient>",
                "Sayap malaikat bintang surgawi.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmetic Crate / Webstore"));
        regWing("wings_night_goddess", 7013, "<gradient:#4f46e5:#c084fc><bold>Night Goddess Wings</bold></gradient>",
                "Sayap dewi malam elegan bertabur bintang.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmetic Crate / Webstore"));
        regWing("wings_star_spirit", 7014, "<gradient:#7dd3fc:#f0f9ff><bold>Star Spirit Wings</bold></gradient>",
                "Sayap roh bintang transparan nan halus.", new LevelCondition(35));
        regWing("wings_amber_butterfly", 7015, "<gradient:#f59e0b:#fde68a><bold>Amber Butterfly Wings</bold></gradient>",
                "Sayap kupu-kupu amber keemasan.", new LevelCondition(20));
        regWing("wings_crystal_butterfly", 7016, "<gradient:#67e8f9:#c4b5fd><bold>Crystal Butterfly Wings</bold></gradient>",
                "Sayap kupu-kupu kristal berkilau.", new LevelCondition(25));
        regWing("wings_neon_butterfly", 7017, "<gradient:#ec4899:#38bdf8><bold>Neon Butterfly Wings</bold></gradient>",
                "Sayap kupu-kupu neon menyala cerah.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmetic Crate / Webstore"));
        regWing("wings_neon_fairy", 7018, "<gradient:#a855f7:#22d3ee><bold>Neon Fairy Wings</bold></gradient>",
                "Sayap peri neon beranimasi cahaya.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmetic Crate / Webstore"));
        regWing("wings_neon_celestial", 7019, "<gradient:#38bdf8:#f472b6><bold>Neon Celestial Wings</bold></gradient>",
                "Sayap energi neon futuristik.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmetic Crate / Webstore"));
        regWing("wings_pearl_butterfly", 7020, "<gradient:#f8fafc:#fbcfe8><bold>Pearl Butterfly Wings</bold></gradient>",
                "Sayap kupu-kupu mutiara putih bersih.", new LevelCondition(15));
        regWing("wings_star_butterfly", 7021, "<gradient:#f472b6:#fde047><bold>Star Butterfly Wings</bold></gradient>",
                "Sayap kupu-kupu bintang merah muda.", new LevelCondition(22));
        // V5.3 Expansion Wings / Back (CMD 7022..7024)
        regWing("wings_the_earth", 7022, "<gradient:#22c55e:#a3e635><bold>Gaia Earth Wings</bold></gradient>",
                "Sayap alam batu-zamrud The Earth. Aktif: Shift di udara (Terra Surge).", new KingdomCondition("SYLVAMOOR", 35));
        regWing("wings_kitsune_tails", 7023, "<gradient:#f97316:#fef08a><bold>Kitsune Nine-Tails</bold></gradient>",
                "Ekor rubah sembilan surgawi. Aktif: Shift di udara (Foxfire Blink).", new PermissionCondition(Permissions.COSMETICS_VIP, "Japanese Crate / Webstore"));
        regWing("wings_samurai_banner", 7024, "<gradient:#dc2626:#fde047><bold>Shogun Samurai Banner</bold></gradient>",
                "Panji perang Sashimono Shogun. Aktif: Shift di udara (Shogun Gale).", new LevelCondition(45));
        // V5.7 Cosmetics-Expansion Curated Back / Wings (CMD 7025..7026)
        regWing("wings_shadow_dragon", 7025, "<gradient:#4c1d95:#38bdf8><bold>Shadow Dragon Wings</bold></gradient>",
                "Sayap naga bayangan (Cosmetics Expansion). Aktif: Shift di udara (Shadow Flap).", new PermissionCondition(Permissions.COSMETICS_VIP, "Boss Crate / Webstore"));
        regWing("wings_cyber_jetpack", 7026, "<gradient:#06b6d4:#e879f9><bold>Cyber Plasma Jetpack</bold></gradient>",
                "Jetpack plasma futuristik beranimasi. Aktif: Shift di udara (Plasma Boost).", new LevelCondition(55));
        // V6.4 Brutal Legends Restored & Original Wings (CMD 7027..7029)
        regWing("wings_zero_brutal", 7027, "<gradient:#6366f1:#38bdf8><bold>Zero Night Wings</bold></gradient>",
                "Sayap malam Zero bercahaya. Aktif: Shift di udara (Zero Rift Surge).", new PermissionCondition(Permissions.COSMETICS_VIP, "Brutal Crate / Webstore"));
        regWing("wings_seraphim_brutal", 7028, "<gradient:#fbbf24:#fef08a><bold>Seraphim Six-Wings</bold></gradient>",
                "Enam sayap emas surgawi berlapis. Aktif: Shift di udara (Seraphim Ascension).", new PermissionCondition(Permissions.COSMETICS_VIP, "Prestige Crate / Webstore"));
        regWing("wings_maji_radiant", 7029, "<gradient:#38bdf8:#fef08a><bold>Maji Radiant Wings</bold></gradient>",
                "Sayap kristal cahaya fajar emas. Aktif: Shift di udara (Radiant Dawn Glide).", new LevelCondition(50));

        // =========================================================================
        // 2. HEAD COSMETICS 3D — CROWNS, HORNS, MASKS & PLANET HALO (CMD 7101..7115)
        // =========================================================================
        regHead("head_solar_halo", 7101, "<gradient:#f59e0b:#fef08a><bold>Solar Sun-Halo Crown</bold></gradient>",
                "Mahkota tanduk emas dengan cincin halo matahari melayang.", new KingdomCondition("SOLTERRA", 25));
        regHead("head_tempest_horns", 7102, "<gradient:#38bdf8:#e0f2fe><bold>Tempest Horn Crown</bold></gradient>",
                "Mahkota ksatria badai bertanduk kristal petir.", new KingdomCondition("ZENITHAR", 25));
        regHead("head_planet_halo", 7103, "<gradient:#f97316:#38bdf8><bold>Orbiting Solar Planet Halo</bold></gradient>",
                "Syal merah & miniatur planet tata surya mengorbit kepala!", new PermissionCondition(Permissions.COSMETICS_VIP, "Prestige Crate / Webstore"));
        regHead("head_crimson_horns", 7104, "<gradient:#dc2626:#f59e0b><bold>Crimson Demon Horns</bold></gradient>",
                "Tanduk iblis merah menyala ala World Boss.", new LevelCondition(50));
        regHead("head_void_antlers", 7105, "<gradient:#6366f1:#c084fc><bold>Void Antler Horns</bold></gradient>",
                "Tanduk kehampaan gelap misterius.", new LevelCondition(50));
        regHead("head_flame_veil", 7106, "<gradient:#ea580c:#fde047><bold>Flame Veil Hood</bold></gradient>",
                "Tudung bertanduk dengan lidah api animasi.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmetic Crate / Webstore"));
        regHead("head_sloth_hat", 7107, "<gradient:#a855f7:#f472b6><bold>Sloth Mystic Hat</bold></gradient>",
                "Topi sihir Sloth dengan aksen rune animasi.", new LevelCondition(35));
        regHead("head_mystic_eye", 7108, "<gradient:#38bdf8:#a78bfa><bold>Mystic Bunny Hood</bold></gradient>",
                "Topi telinga kelinci mistik elegan.", new LevelCondition(20));
        regHead("head_night_goddess_crown", 7109, "<gradient:#fbbf24:#c084fc><bold>Night Goddess Crown</bold></gradient>",
                "Mahkota bulan sabit emas dengan rantai elegan.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmetic Crate / Webstore"));
        regHead("head_star_fairy_crown", 7110, "<gradient:#f472b6:#fef08a><bold>Star Fairy Crown</bold></gradient>",
                "Mahkota peri bintang berkilau.", new LevelCondition(30));
        regHead("head_pearl_diadem", 7111, "<gradient:#e2e8f0:#93c5fd><bold>Pearl Royal Diadem</bold></gradient>",
                "Tiara mutiara bangsawan.", new LevelCondition(18));
        regHead("head_flower_mask", 7112, "<gradient:#4ade80:#f472b6><bold>Blossom Flower Mask</bold></gradient>",
                "Topeng bunga taman surgawi.", new KingdomCondition("SYLVAMOOR", 15));
        regHead("head_flower_mask_high", 7113, "<gradient:#22c55e:#fbbf24><bold>Royal Flower Mask</bold></gradient>",
                "Topeng bunga bertingkat megah.", new KingdomCondition("SYLVAMOOR", 35));
        regHead("head_celestial_veil", 7114, "<gradient:#93c5fd:#f8fafc><bold>Celestial Veil Hat</bold></gradient>",
                "Topi tudung cahaya bintang.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmetic Crate / Webstore"));
        regHead("head_galaxy_helm", 7115, "<gradient:#818cf8:#22d3ee><bold>Galaxy Astral Helm</bold></gradient>",
                "Helm ksatria galaksi.", new PermissionCondition(Permissions.COSMETICS_VIP, "Cosmic Crate / Webstore"));
        // V5.3 Expansion Heads (CMD 7116..7119)
        regHead("head_earth_crown", 7116, "<gradient:#22c55e:#fde047><bold>Gaia Earth Crown</bold></gradient>",
                "Mahkota zamrud purba The Earth.", new KingdomCondition("SYLVAMOOR", 25));
        regHead("head_samurai_kabuto", 7117, "<gradient:#dc2626:#fde047><bold>Shogun Samurai Kabuto</bold></gradient>",
                "Helm perang Kabuto Shogun berlapis emas.", new LevelCondition(40));
        regHead("head_kitsune_mask", 7118, "<gradient:#f97316:#f8fafc><bold>Kitsune Spirit Mask</bold></gradient>",
                "Topeng roh rubah Kitsune legendaris.", new LevelCondition(30));
        regHead("head_oni_horns", 7119, "<gradient:#b91c1c:#fb923c><bold>Crimson Oni Horns</bold></gradient>",
                "Tanduk Oni merah membara.", new LevelCondition(55));
        // V5.7 Cosmetics-Expansion Curated Heads (CMD 7120..7123)
        regHead("head_phantom_king_crown", 7120, "<gradient:#6366f1:#fef08a><bold>Phantom King Crown</bold></gradient>",
                "Mahkota Raja Phantom beranimasi dua lapis.", new PermissionCondition(Permissions.COSMETICS_VIP, "Boss Crate / Webstore"));
        regHead("head_shadow_dragon", 7121, "<gradient:#312e81:#a855f7><bold>Shadow Dragon Helm</bold></gradient>",
                "Helm naga bayangan berasap animasi.", new LevelCondition(60));
        regHead("head_cyber_visor", 7122, "<gradient:#06b6d4:#f472b6><bold>Cyber Holo Visor</bold></gradient>",
                "Visor hologram futuristik beranimasi.", new LevelCondition(42));
        regHead("head_pirate_hat", 7123, "<gradient:#d97706:#fef08a><bold>Corsair Pirate Hat</bold></gradient>",
                "Topi kapten bajak laut bergaya klasik.", new LevelCondition(24));
        // V6.4 Original Radiant Halo (CMD 7124)
        regHead("head_maji_radiant_halo", 7124, "<gradient:#fbbf24:#fef08a><bold>Radiant Solar Halo</bold></gradient>",
                "Halo cahaya matahari bertingkat melayang di atas kepala.", new PermissionCondition(Permissions.COSMETICS_VIP, "Prestige Crate / Webstore"));

        // =========================================================================
        // 3. NATIVE 1.21.4-26.4 ARMOR SKINS (ZERO OPTIFINE, BESPOKE 32x32 ICONS + SET PASSIVES)
        // =========================================================================
        registerCosmetic(new CosmeticItem("armor_envy_knight", CosmeticType.ARMOR_SKIN,
                "<gradient:#10b981:#38bdf8><bold>Skin Armor: Envy Knight</bold></gradient>",
                "Set Pasif Emerald Gale: saat terkena hit, pulih +1.5 hati & perlambat monster sekitar.",
                Material.PAPER, 7151, null, null, "envy_knight",
                new LevelCondition(35), 20));
        registerCosmetic(new CosmeticItem("armor_vel_crimson", CosmeticType.ARMOR_SKIN,
                "<gradient:#dc2626:#f59e0b><bold>Skin Armor: Crimson Sovereign</bold></gradient>",
                "Set Pasif Bloodthirst: kumpulkan 5 pukulan untuk ledakan darah & pulih +2.5 hati.",
                Material.PAPER, 7152, null, null, "vel_crimson",
                new PermissionCondition(Permissions.COSMETICS_VIP, "Crate / Webstore / Rank VIP"), 20));
        registerCosmetic(new CosmeticItem("armor_sloth_evo", CosmeticType.ARMOR_SKIN,
                "<gradient:#a855f7:#f472b6><bold>Skin Armor: Sloth Evolution</bold></gradient>",
                "Set Pasif Dark Matter Aegis: aktifkan Void Shield & dorong monster saat HP <40%.",
                Material.PAPER, 7153, null, null, "sloth_evo",
                new PermissionCondition(Permissions.COSMETICS_VIP, "Crate / Webstore / Rank VIP"), 20));
        registerCosmetic(new CosmeticItem("armor_the_earth", CosmeticType.ARMOR_SKIN,
                "<gradient:#22c55e:#fde047><bold>Skin Armor: The Earth Gaia</bold></gradient>",
                "Set Pasif Gaia Bulwark: perisai daun Resistance I + Thorn Spire + pulih +2 hati saat menerima hit berat.",
                Material.PAPER, 7154, null, null, "the_earth",
                new KingdomCondition("SYLVAMOOR", 35), 20));

        // =========================================================================
        // 4. PIXEL-ART ANIMATED AURAS (effects1.zip .mcmeta) + CLASSIC HEAD AURAS
        // =========================================================================
        regPixelAura("aura_solar_ember", 7201, "<gradient:#f97316:#fef08a><bold>Aura Bara Surya (.mcmeta)</bold></gradient>",
                "Kobaran api piksel animasi mengelilingi tubuhmu.", Particle.FLAME, VfxModel.FIRE_AURA, new KingdomCondition("SOLTERRA", 15));
        regPixelAura("aura_tempest_lightning", 7202, "<gradient:#38bdf8:#e0f2fe><bold>Aura Cincin Petir 40-Frame</bold></gradient>",
                "Cincin petir listrik 40-frame berputar dinamis.", Particle.ELECTRIC_SPARK, VfxModel.LIGHTNING_AURA, new KingdomCondition("ZENITHAR", 15));
        regPixelAura("aura_verdant_thorns", 7203, "<gradient:#22c55e:#bbf7d0><bold>Aura Duri Zamrud</bold></gradient>",
                "Aura alam zamrud berkilau khas Sylvamoor.", Particle.HAPPY_VILLAGER, VfxModel.SPELL_THORNS, new KingdomCondition("SYLVAMOOR", 15));
        regPixelAura("aura_abyssal_void", 7204, "<gradient:#9333ea:#38bdf8><bold>Aura Orb Void Abyssal</bold></gradient>",
                "Bola energi dimensi void mengorbit sekelilingmu.", Particle.PORTAL, VfxModel.ARCANE_ABSORB, new LevelCondition(45));
        regPixelAura("aura_celestial_stars", 7205, "<gradient:#fef08a:#f472b6><bold>Aura Bintang Celestial</bold></gradient>",
                "Ledakan kilau bintang piksel lembut.", Particle.END_ROD, VfxModel.SPARKLE_BURST, new LevelCondition(20));
        regPixelAura("aura_midas_coins", 7206, "<gradient:#facc15:#f59e0b><bold>Aura Koin Emas Royal</bold></gradient>",
                "Semburan koin emas prestisius ala Sultan Apexsions.", Particle.WAX_ON, VfxModel.COIN_BURST, new PermissionCondition(Permissions.COSMETICS_VIP, "Rank VIP / Donatur"));
        regPixelAura("aura_ocean_bubbles", 7207, "<gradient:#06b6d4:#bae6fd><bold>Aura Gelembung Samudra</bold></gradient>",
                "Gelembung laut animasi khas Top Angler /fish.", Particle.BUBBLE_POP, VfxModel.BUBBLE_BURST, new LevelCondition(12));
        regPixelAura("aura_frost_sovereign", 7208, "<gradient:#7dd3fc:#ffffff><bold>Aura Kristal Es</bold></gradient>",
                "Kristal salju piksel melingkari ksatria.", Particle.SNOWFLAKE, VfxModel.SPELL_ICE, new LevelCondition(30));

        // Legacy Particle Auras (100% preserved IDs + bespoke V5.2 32x32 pixel emblem icons 7161..7165)
        registerCosmetic(new CosmeticItem("zenith_halo", CosmeticType.AURA,
                "<gradient:#ffe900:#f39c12><bold>Zenithar Sun Halo</bold></gradient>",
                "Cincin cahaya surya keemasan berputar di atas kepala.",
                Material.PAPER, 7161, Particle.END_ROD, null, null, new KingdomCondition("ZENITHAR", 10), 3));
        registerCosmetic(new CosmeticItem("sol_flame", CosmeticType.AURA,
                "<gradient:#ff4d4d:#c0392b><bold>Solterra Flame Crown</bold></gradient>",
                "Mahkota api abadi yang menyala gagah perkasa.",
                Material.PAPER, 7162, Particle.FLAME, null, null, new KingdomCondition("SOLTERRA", 10), 3));
        registerCosmetic(new CosmeticItem("sylva_blossom", CosmeticType.AURA,
                "<gradient:#87ceeb:#2ecc71><bold>Sylvamoor Petal Breeze</bold></gradient>",
                "Pusaran kelopak bunga sakura dan angin segar alam.",
                Material.PAPER, 7163, Particle.CHERRY_LEAVES, null, null, new KingdomCondition("SYLVAMOOR", 10), 3));
        registerCosmetic(new CosmeticItem("void_orbit", CosmeticType.AURA,
                "<gradient:#9b59b6:#34495e><bold>Void Star Orbit</bold></gradient>",
                "Partikel bintang kehampaan berputar di sekitar kepalamu.",
                Material.PAPER, 7164, Particle.PORTAL, null, null, new LevelCondition(35), 3));
        registerCosmetic(new CosmeticItem("celestial_halo", CosmeticType.AURA,
                "<gradient:#00dfd8:#007adf><bold>Celestial Spark Halo</bold></gradient>",
                "Lingkaran petir kosmik surgawi berenergi tinggi.",
                Material.PAPER, 7165, Particle.ELECTRIC_SPARK, null, null, new LevelCondition(60), 3));

        // =========================================================================
        // 5. FOOTSTEP & SPRINT TRAILS (Bespoke 32x32 winged-boot icons 7171..7175)
        // =========================================================================
        registerCosmetic(new CosmeticItem("flame_step", CosmeticType.TRAIL,
                "<gradient:#ff9f43:#ee5253><bold>Jejak Api Berkobar</bold></gradient>",
                "Meninggalkan jejak bara api & ledakan api saat berlari.",
                Material.PAPER, 7171, Particle.FLAME, VfxModel.FIRE_BURST, null, new LevelCondition(15), 2));
        registerCosmetic(new CosmeticItem("cherry_step", CosmeticType.TRAIL,
                "<gradient:#ff9ff3:#f368e0><bold>Jejak Kelopak Sakura</bold></gradient>",
                "Guguran daun bunga sakura yang elok di setiap jejak langkah.",
                Material.PAPER, 7172, Particle.CHERRY_LEAVES, VfxModel.SPARKLE_BURST, null, new LevelCondition(20), 2));
        registerCosmetic(new CosmeticItem("rune_step", CosmeticType.TRAIL,
                "<gradient:#54a0ff:#5f27cd><bold>Jejak Runic Mystic</bold></gradient>",
                "Huruf rune sihir kuno terpancar di lantai saat berlari.",
                Material.PAPER, 7173, Particle.ENCHANT, VfxModel.ARCANE_ABSORB, null, new LevelCondition(30), 2));
        registerCosmetic(new CosmeticItem("spark_step", CosmeticType.TRAIL,
                "<gradient:#feca57:#ff9f43><bold>Jejak Listrik Kilat</bold></gradient>",
                "Percikan kilat statis berkecepatan tinggi di kakimu.",
                Material.PAPER, 7174, Particle.ELECTRIC_SPARK, VfxModel.LIGHTNING_BURST, null, new LevelCondition(45), 2));
        registerCosmetic(new CosmeticItem("gold_step", CosmeticType.TRAIL,
                "<gradient:#ffeaa7:#fdcb6e><bold>Jejak Kilau Emas VIP</bold></gradient>",
                "Partikel debu emas & semburan koin mengikuti langkahmu.",
                Material.PAPER, 7175, Particle.WAX_ON, VfxModel.COIN_BURST, null, new PermissionCondition(Permissions.COSMETICS_VIP, "Rank VIP / Donatur"), 2));

        // =========================================================================
        // 6. KILL EFFECTS (Bespoke 32x32 kill-emblem icons 7181..7184 + 20FPS bursts)
        // =========================================================================
        registerCosmetic(new CosmeticItem("lightning_kill", CosmeticType.KILL_EFFECT,
                "<gradient:#00d2d3:#54a0ff><bold>Sambaran Petir Kosmetik</bold></gradient>",
                "Petir piksel menyambar lokasi musuh yang kamu kalahkan.",
                Material.PAPER, 7181, Particle.ELECTRIC_SPARK, VfxModel.LIGHTNING_STRIKE, null, new LevelCondition(25), 1));
        registerCosmetic(new CosmeticItem("confetti_kill", CosmeticType.KILL_EFFECT,
                "<gradient:#ff9ff3:#feca57><bold>Ledakan Kembang Api Emas</bold></gradient>",
                "Ledakan bintang & koin emas meriah saat eliminasi musuh.",
                Material.PAPER, 7182, Particle.TOTEM_OF_UNDYING, VfxModel.SPARKLE_BURST, null, new LevelCondition(50), 1));
        registerCosmetic(new CosmeticItem("blood_kill", CosmeticType.KILL_EFFECT,
                "<gradient:#ee5253:#c0392b><bold>Ledakan Nova Ksatria</bold></gradient>",
                "Ledakan api nova meletup dramatis saat musuh tersungkur.",
                Material.PAPER, 7183, Particle.CRIMSON_SPORE, VfxModel.NOVA_EXPLOSION, null, new LevelCondition(70), 1));
        registerCosmetic(new CosmeticItem("void_skull_kill", CosmeticType.KILL_EFFECT,
                "<gradient:#a855f7:#e879f9><bold>Pilar Tengkorak Terkutuk</bold></gradient>",
                "Pilar tengkorak piksel ungu bangkit dari lokasi eliminasi!",
                Material.PAPER, 7184, Particle.PORTAL, VfxModel.VOID_SKULL, null, new PermissionCondition(Permissions.COSMETICS_VIP, "Crate / Boss Drop"), 1));
    }

    private void regWing(String id, int cmd, String name, String desc, UnlockCondition cond) {
        registerCosmetic(new CosmeticItem(id, CosmeticType.WINGS, name, desc, Material.PAPER, cmd, null, null, null, cond, 2));
    }

    private void regHead(String id, int cmd, String name, String desc, UnlockCondition cond) {
        registerCosmetic(new CosmeticItem(id, CosmeticType.HEAD, name, desc, Material.PAPER, cmd, null, null, null, cond, 2));
    }

    private void regPixelAura(String id, int cmd, String name, String desc, Particle fallbackParticle, VfxModel vfx, UnlockCondition cond) {
        registerCosmetic(new CosmeticItem(id, CosmeticType.AURA, name, desc, Material.PAPER, cmd, fallbackParticle, vfx, null, cond, 16));
    }

    public void registerCosmetic(CosmeticItem item) {
        if (item != null) {
            cosmetics.put(item.getId().toLowerCase(Locale.ROOT), item);
        }
    }

    public Optional<CosmeticItem> getCosmetic(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(cosmetics.get(id.toLowerCase(Locale.ROOT)));
    }

    public Collection<CosmeticItem> getAllCosmetics() {
        return Collections.unmodifiableCollection(cosmetics.values());
    }

    public List<CosmeticItem> getCosmeticsByType(CosmeticType type) {
        List<CosmeticItem> list = new ArrayList<>();
        for (CosmeticItem item : cosmetics.values()) {
            if (item.getType() == type) {
                list.add(item);
            }
        }
        return list;
    }

    public void start() {
        stop();
        particleTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickParticles, 10L, 2L);
    }

    public void stop() {
        if (particleTask != null && !particleTask.isCancelled()) {
            particleTask.cancel();
            particleTask = null;
        }
        saveSync();
    }

    private void loadState() {
        if (!stateFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(stateFile);
        ConfigurationSection playersSec = cfg.getConfigurationSection("players");
        if (playersSec == null) return;
        for (String uuidStr : playersSec.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                ConfigurationSection pSec = playersSec.getConfigurationSection(uuidStr);
                if (pSec == null) continue;
                Map<CosmeticType, String> eq = new ConcurrentHashMap<>();
                for (CosmeticType t : CosmeticType.values()) {
                    String v = pSec.getString("equipped." + t.name());
                    if (v != null && !v.isBlank()) eq.put(t, v.toLowerCase(Locale.ROOT));
                }
                if (!eq.isEmpty()) equippedState.put(uuid, eq);
                List<String> unl = pSec.getStringList("unlocked");
                if (!unl.isEmpty()) {
                    Set<String> set = ConcurrentHashMap.newKeySet();
                    for (String s : unl) set.add(s.toLowerCase(Locale.ROOT));
                    persistentUnlocks.put(uuid, set);
                }
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void saveSync() {
        YamlConfiguration cfg = new YamlConfiguration();
        Set<UUID> allUuids = new HashSet<>();
        allUuids.addAll(equippedState.keySet());
        allUuids.addAll(persistentUnlocks.keySet());
        for (UUID uuid : allUuids) {
            String base = "players." + uuid;
            Map<CosmeticType, String> eq = equippedState.get(uuid);
            if (eq != null) {
                for (Map.Entry<CosmeticType, String> e : eq.entrySet()) {
                    if (e.getValue() != null) cfg.set(base + ".equipped." + e.getKey().name(), e.getValue());
                }
            }
            Set<String> unl = persistentUnlocks.get(uuid);
            if (unl != null && !unl.isEmpty()) {
                cfg.set(base + ".unlocked", new ArrayList<>(unl));
            }
        }
        try {
            if (stateFile.getParentFile() != null) stateFile.getParentFile().mkdirs();
            cfg.save(stateFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Gagal menyimpan cosmetics-state.yml: " + ex.getMessage());
        }
    }

    public void unlockCosmetic(UUID uuid, String cosmeticId) {
        if (uuid == null || cosmeticId == null) return;
        String norm = cosmeticId.toLowerCase(Locale.ROOT);
        persistentUnlocks.computeIfAbsent(uuid, k -> ConcurrentHashMap.newKeySet()).add(norm);
        PlayerData data = plugin.getPlayerDataService() != null
                ? plugin.getPlayerDataService().getCached(uuid).orElse(null)
                : null;
        if (data != null) {
            data.unlockCosmetic(norm);
        }
        saveSync();
    }

    public String getActiveCosmeticId(UUID uuid, CosmeticType type) {
        if (uuid == null || type == null) return null;
        Map<CosmeticType, String> eq = equippedState.get(uuid);
        if (eq != null && eq.containsKey(type)) {
            return eq.get(type);
        }
        PlayerData data = plugin.getPlayerDataService() != null
                ? plugin.getPlayerDataService().getCached(uuid).orElse(null)
                : null;
        if (data == null) return null;
        return switch (type) {
            case AURA -> data.getActiveAura();
            case TRAIL -> data.getActiveTrail();
            case KILL_EFFECT -> data.getActiveKillEffect();
            case WINGS -> data.getActiveWings();
            case HEAD -> data.getActiveHead();
            case ARMOR_SKIN -> data.getActiveArmorSkin();
        };
    }

    public CosmeticItem getActiveCosmeticItem(UUID uuid, CosmeticType type) {
        String id = getActiveCosmeticId(uuid, type);
        return id == null ? null : cosmetics.get(id.toLowerCase(Locale.ROOT));
    }

    private void tickParticles() {
        tickCounter++;
        currentAngle += 0.25;
        if (currentAngle > Math.PI * 2) currentAngle = 0.0;
        VfxDisplayManager vfx = plugin.getVfxDisplayManager();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isValid() || player.isDead()) continue;
            if (plugin.getVanishManager() != null && plugin.getVanishManager().isVanished(player)) continue;

            // 1. Tick Head / Pixel Aura (spawn behind player back so face & held weapon remain unobstructed)
            CosmeticItem aura = getActiveCosmeticItem(player.getUniqueId(), CosmeticType.AURA);
            if (aura != null && tickCounter % aura.getIntervalTicks() == 0) {
                if (aura.getVfxModel() != null && vfx != null) {
                    Vector fwd = player.getLocation().getDirection().setY(0);
                    if (fwd.lengthSquared() < 0.001) {
                        fwd = new Vector(0, 0, 1);
                    } else {
                        fwd.normalize();
                    }
                    Location behindBack = player.getLocation().clone().subtract(fwd.multiply(0.48)).add(0, 1.05, 0);
                    vfx.spawnBillboardVfx(behindBack, aura.getVfxModel(), 1.02f, 14, Display.Billboard.CENTER);
                    if (aura.getParticle() != null) {
                        player.getWorld().spawnParticle(aura.getParticle(), behindBack, 3, 0.28, 0.32, 0.28, 0.01);
                    }
                } else if (aura.getParticle() != null) {
                    spawnAuraParticles(player, aura.getParticle());
                }
            }

            // 2. Tick Footstep & Sprint Trail
            CosmeticItem trail = getActiveCosmeticItem(player.getUniqueId(), CosmeticType.TRAIL);
            if (trail != null && (player.getVelocity().lengthSquared() > 0.002 || player.isSprinting())) {
                if (tickCounter % trail.getIntervalTicks() == 0 && trail.getParticle() != null) {
                    player.getWorld().spawnParticle(trail.getParticle(), player.getLocation().add(0, 0.1, 0), 2, 0.15, 0.05, 0.15, 0.02);
                }
                // Crisp effects1 pixel burst behind boots while sprinting (every 8 ticks = 0.4s)
                if (player.isSprinting() && !player.isSneaking() && tickCounter % 8 == 0
                        && trail.getVfxModel() != null && vfx != null) {
                    Location behind = player.getLocation().subtract(player.getLocation().getDirection().setY(0).normalize().multiply(0.55)).add(0, 0.35, 0);
                    vfx.spawnBillboardVfx(behind, trail.getVfxModel(), 0.95f, 10, Display.Billboard.CENTER);
                }
            }
        }
    }

    private void spawnAuraParticles(Player player, Particle particle) {
        Location headLoc = player.getLocation().add(0, 2.15, 0);
        double radius = 0.45;
        double x1 = Math.cos(currentAngle) * radius;
        double z1 = Math.sin(currentAngle) * radius;
        player.getWorld().spawnParticle(particle, headLoc.clone().add(x1, 0, z1), 1, 0, 0, 0, 0);
        player.getWorld().spawnParticle(particle, headLoc.clone().add(-x1, 0, -z1), 1, 0, 0, 0, 0);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        PlayerData data = plugin.getPlayerDataService() != null
                ? plugin.getPlayerDataService().getCached(uuid).orElse(null)
                : null;
        if (data == null) return;
        Set<String> unl = persistentUnlocks.get(uuid);
        if (unl != null) {
            unl.forEach(data::unlockCosmetic);
        }
        Map<CosmeticType, String> eq = equippedState.get(uuid);
        if (eq != null) {
            if (eq.containsKey(CosmeticType.WINGS)) data.setActiveWings(eq.get(CosmeticType.WINGS));
            if (eq.containsKey(CosmeticType.HEAD)) data.setActiveHead(eq.get(CosmeticType.HEAD));
            if (eq.containsKey(CosmeticType.ARMOR_SKIN)) data.setActiveArmorSkin(eq.get(CosmeticType.ARMOR_SKIN));
            if (eq.containsKey(CosmeticType.AURA)) data.setActiveAura(eq.get(CosmeticType.AURA));
            if (eq.containsKey(CosmeticType.TRAIL)) data.setActiveTrail(eq.get(CosmeticType.TRAIL));
            if (eq.containsKey(CosmeticType.KILL_EFFECT)) data.setActiveKillEffect(eq.get(CosmeticType.KILL_EFFECT));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null) return;

        CosmeticItem killFx = getActiveCosmeticItem(killer.getUniqueId(), CosmeticType.KILL_EFFECT);
        if (killFx == null) return;

        Location deathLoc = victim.getLocation();
        VfxDisplayManager vfx = plugin.getVfxDisplayManager();
        if (killFx.getVfxModel() != null && vfx != null) {
            vfx.spawnBillboardVfx(deathLoc.clone().add(0, 1.2, 0), killFx.getVfxModel(), 2.1f, 22, Display.Billboard.CENTER);
        }
        switch (killFx.getId()) {
            case "lightning_kill" -> {
                deathLoc.getWorld().strikeLightningEffect(deathLoc);
                deathLoc.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, deathLoc.clone().add(0, 1, 0), 25, 0.5, 0.5, 0.5, 0.1);
            }
            case "confetti_kill" -> {
                deathLoc.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, deathLoc.clone().add(0, 1, 0), 40, 0.6, 0.8, 0.6, 0.2);
                killer.playSound(killer.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.8f, 1.2f);
            }
            case "blood_kill" -> {
                deathLoc.getWorld().spawnParticle(Particle.CRIMSON_SPORE, deathLoc.clone().add(0, 1, 0), 50, 0.5, 0.7, 0.5, 0.1);
                killer.playSound(killer.getLocation(), Sound.ENTITY_WITHER_HURT, 0.7f, 1.4f);
            }
            default -> {
                if (killFx.getParticle() != null) {
                    deathLoc.getWorld().spawnParticle(killFx.getParticle(), deathLoc.clone().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.05);
                }
            }
        }
    }

    public boolean isCosmeticUnlocked(Player player, CosmeticItem item) {
        if (player == null || item == null) return false;
        if (player.hasPermission(Permissions.ADMIN)) return true;
        Set<String> unl = persistentUnlocks.get(player.getUniqueId());
        if (unl != null && unl.contains(item.getId().toLowerCase(Locale.ROOT))) {
            return true;
        }
        PlayerData data = plugin.getPlayerDataService() != null
                ? plugin.getPlayerDataService().getCached(player.getUniqueId()).orElse(null)
                : null;
        return item.isUnlocked(player, data, plugin);
    }

    public void setCosmetic(Player player, CosmeticItem item) {
        if (player == null || item == null) return;
        UUID uuid = player.getUniqueId();
        equippedState.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>()).put(item.getType(), item.getId().toLowerCase(Locale.ROOT));

        PlayerData data = plugin.getPlayerDataService() != null
                ? plugin.getPlayerDataService().getCached(uuid).orElse(null)
                : null;
        if (data != null) {
            switch (item.getType()) {
                case AURA -> data.setActiveAura(item.getId());
                case TRAIL -> data.setActiveTrail(item.getId());
                case KILL_EFFECT -> data.setActiveKillEffect(item.getId());
                case WINGS -> data.setActiveWings(item.getId());
                case HEAD -> data.setActiveHead(item.getId());
                case ARMOR_SKIN -> data.setActiveArmorSkin(item.getId());
            }
        }

        CosmeticDisplayManager dm = plugin.getCosmeticDisplayManager();
        if (dm != null) {
            if (item.getType() == CosmeticType.WINGS || item.getType() == CosmeticType.HEAD) {
                dm.refreshPlayer(player, getActiveCosmeticItem(uuid, CosmeticType.WINGS), getActiveCosmeticItem(uuid, CosmeticType.HEAD));
            } else if (item.getType() == CosmeticType.ARMOR_SKIN) {
                dm.applyArmorSkin(player, item.getEquipmentAssetId());
            }
        }
        saveSync();
    }

    public void clearCosmetic(Player player, CosmeticType type) {
        if (player == null || type == null) return;
        UUID uuid = player.getUniqueId();
        Map<CosmeticType, String> eq = equippedState.get(uuid);
        if (eq != null) eq.remove(type);

        PlayerData data = plugin.getPlayerDataService() != null
                ? plugin.getPlayerDataService().getCached(uuid).orElse(null)
                : null;
        if (data != null) {
            switch (type) {
                case AURA -> data.setActiveAura(null);
                case TRAIL -> data.setActiveTrail(null);
                case KILL_EFFECT -> data.setActiveKillEffect(null);
                case WINGS -> data.setActiveWings(null);
                case HEAD -> data.setActiveHead(null);
                case ARMOR_SKIN -> data.setActiveArmorSkin(null);
            }
        }

        CosmeticDisplayManager dm = plugin.getCosmeticDisplayManager();
        if (dm != null) {
            if (type == CosmeticType.WINGS || type == CosmeticType.HEAD) {
                dm.refreshPlayer(player, getActiveCosmeticItem(uuid, CosmeticType.WINGS), getActiveCosmeticItem(uuid, CosmeticType.HEAD));
            } else if (type == CosmeticType.ARMOR_SKIN) {
                dm.applyArmorSkin(player, null);
            }
        }
        saveSync();
    }
}
