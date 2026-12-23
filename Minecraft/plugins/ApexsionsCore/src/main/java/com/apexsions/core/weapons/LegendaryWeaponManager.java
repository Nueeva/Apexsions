package com.apexsions.core.weapons;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.ApexsionsCoreAPI;
import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.ui.ActionBarArbiter;
import com.apexsions.core.vfx.VfxDisplayManager;
import com.apexsions.core.vfx.VfxModel;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Unified Legendary Weapons, Evolution & 4-Layer Combat VFX Engine for ApexsionsCore.
 *
 * Implements the complete mapped combat & condition matrix:
 * - Normal Combo 1 -> 2 -> 3 X-Slash Finisher (1.3s combo window)
 * - Critical Hit / Backstab anime cross-impact burst
 * - Skill 1 (Right-Click Active) & Skill 2 (Shift + Right-Click Ultimate for Stage 2+)
 * - Evolution Ceremony (Stage 1 Base -> Stage 2 Awakened with live .mcmeta aura models)
 * - Kill Counter PDC tracking + Kill Burst VFX
 * - Low HP (<35%) Passive Awakening Shield/Heal
 * - Shield Parry shockwave & knockback
 */
public class LegendaryWeaponManager implements Listener {

    public static final long COMBO_WINDOW_MS = 1300L;
    public static final long LOW_HP_COOLDOWN_MS = 45_000L;
    public static final long FORBIDDEN_ART_COOLDOWN_MS = 42_000L;
    public static final float MIN_MELEE_COMBO_COOLDOWN = 0.55f;
    public static final float MIN_AIR_SWING_COOLDOWN = 0.70f;
    public static final double MAX_PVP_MELEE_DAMAGE = 14.0;

    private static volatile boolean mythicLibChecked = false;
    private static volatile java.lang.reflect.Method mythicNbtGet = null;
    private static volatile java.lang.reflect.Method mythicNbtHasType = null;

    private final ApexsionsCorePlugin plugin;
    private final VfxDisplayManager vfx;
    private final WeaponSkillEngine skillEngine;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final NamespacedKey keyWeaponId;
    private final NamespacedKey keyWeaponKills;
    private final NamespacedKey keyWeaponStage;
    private final NamespacedKey keyArrowWeaponId;
    private final NamespacedKey keyArrowUltimate;
    private final NamespacedKey keyArrowVisualOnly;

    private final Map<String, LegendaryWeaponDef> registry = new LinkedHashMap<>();
    private final Map<UUID, ComboState> combos = new ConcurrentHashMap<>();
    private final Map<UUID, Long> airSwingCooldowns = new ConcurrentHashMap<>();
    private final Map<String, Long> skillCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lowHpCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> killFxCooldowns = new ConcurrentHashMap<>();
    private final Set<UUID> auraDisabledPlayers = ConcurrentHashMap.newKeySet();
    private final Map<UUID, List<org.bukkit.entity.ItemDisplay>> livingAuraDisplays = new ConcurrentHashMap<>();
    private org.bukkit.scheduler.BukkitTask livingAuraTask;
    private long auraTick = 0L;

    private record ComboState(int step, long lastHitMs) {}

    public LegendaryWeaponManager(ApexsionsCorePlugin plugin, VfxDisplayManager vfx) {
        this.plugin = plugin;
        this.vfx = vfx;
        this.skillEngine = new WeaponSkillEngine(plugin, vfx);
        this.keyWeaponId = new NamespacedKey(plugin, "weapon_id");
        this.keyWeaponKills = new NamespacedKey(plugin, "weapon_kills");
        this.keyWeaponStage = new NamespacedKey(plugin, "weapon_stage");
        this.keyArrowWeaponId = new NamespacedKey(plugin, "arrow_weapon_id");
        this.keyArrowUltimate = new NamespacedKey(plugin, "arrow_weapon_ult");
        this.keyArrowVisualOnly = new NamespacedKey(plugin, "arrow_weapon_visual");
        registerDefaultWeapons();
    }

    public WeaponSkillEngine getSkillEngine() {
        return skillEngine;
    }

    public void start() {
        stop();
        livingAuraTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickLivingWeaponAuras, 12L, 4L);
    }

    public void stop() {
        if (livingAuraTask != null && !livingAuraTask.isCancelled()) {
            livingAuraTask.cancel();
            livingAuraTask = null;
        }
        clearAllLivingAuras();
        skillEngine.stop();
        combos.clear();
        airSwingCooldowns.clear();
        skillCooldowns.clear();
        lowHpCooldowns.clear();
        killFxCooldowns.clear();
    }

    public boolean toggleLivingAura(UUID playerId) {
        if (auraDisabledPlayers.remove(playerId)) {
            return true;
        }
        auraDisabledPlayers.add(playerId);
        removeLivingAura(playerId);
        return false;
    }

    private void removeLivingAura(UUID playerId) {
        List<org.bukkit.entity.ItemDisplay> old = livingAuraDisplays.remove(playerId);
        if (old != null) {
            for (org.bukkit.entity.ItemDisplay d : old) {
                vfx.removeTrackedDisplay(d);
            }
        }
    }

    private void clearAllLivingAuras() {
        for (List<org.bukkit.entity.ItemDisplay> list : livingAuraDisplays.values()) {
            for (org.bukkit.entity.ItemDisplay d : list) {
                vfx.removeTrackedDisplay(d);
            }
        }
        livingAuraDisplays.clear();
    }

    private void tickLivingWeaponAuras() {
        if (!plugin.isEnabled()) return;
        auraTick += 4L;
        Set<UUID> seen = new HashSet<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.isOnline() || p.isDead() || p.getGameMode() == org.bukkit.GameMode.SPECTATOR) continue;
            UUID uid = p.getUniqueId();
            if (auraDisabledPlayers.contains(uid)) continue;
            LegendaryWeaponDef def = identifyWeaponForVisualCombat(p.getInventory().getItemInMainHand()).orElse(null);
            if (def == null || def.stage() < 2 || def.bonusDamage() <= 0.0) continue;
            seen.add(uid);

            int desired = def.stage() >= 3 ? 3 : 2;
            List<org.bukkit.entity.ItemDisplay> orbs = livingAuraDisplays.computeIfAbsent(uid, k -> new ArrayList<>());
            orbs.removeIf(d -> d == null || !d.isValid() || d.isDead());

            ItemStack orbStack = com.apexsions.core.vfx.AnimatedVfxSet.createShardItem(
                    com.apexsions.core.vfx.AnimatedVfxSet.groundRuneFrames(def.element())[0]);
            while (orbs.size() < desired) {
                org.bukkit.entity.ItemDisplay spawned = vfx.spawnTrackedOrbitDisplay(
                        p.getLocation().add(0, 1.15, 0), orbStack, 0.34f, 4, 40);
                if (spawned == null) break;
                orbs.add(spawned);
            }
            while (orbs.size() > desired) {
                vfx.removeTrackedDisplay(orbs.remove(orbs.size() - 1));
            }

            double spin = auraTick * 0.14;
            Location base = p.getLocation();
            for (int i = 0; i < orbs.size(); i++) {
                org.bukkit.entity.ItemDisplay d = orbs.get(i);
                if (!d.isValid() || d.isDead()) continue;
                vfx.refreshDisplayTtl(d, 40);
                double ang = spin + (2.0 * Math.PI * i) / orbs.size();
                double bob = Math.sin(auraTick * 0.12 + i * 1.4) * 0.16;
                Location target = base.clone().add(Math.cos(ang) * 1.05, 1.18 + bob, Math.sin(ang) * 1.05);
                target.setYaw((float) Math.toDegrees(-ang));
                d.teleport(target);
            }
            if (auraTick % 8L == 0L) {
                p.getWorld().spawnParticle(Particle.DUST,
                        base.getX() + Math.cos(spin) * 1.05, base.getY() + 1.18, base.getZ() + Math.sin(spin) * 1.05,
                        1, 0.04, 0.04, 0.04, 0, WeaponSkillEngine.elementDust(def.element(), 0.75f));
            }
        }
        // Clean up players who stopped holding Stage 2+/3 weapons or logged out
        livingAuraDisplays.keySet().removeIf(uid -> {
            if (!seen.contains(uid)) {
                List<org.bukkit.entity.ItemDisplay> list = livingAuraDisplays.get(uid);
                if (list != null) {
                    for (org.bukkit.entity.ItemDisplay d : list) vfx.removeTrackedDisplay(d);
                }
                return true;
            }
            return false;
        });
    }

    private void registerDefaultWeapons() {
        // --- 4 APEXSIONS V5 SIGNATURE KINGDOM WEAPONS (BASE -> AWAKENED) ---
        reg(new LegendaryWeaponDef("stormbreaker", "<gradient:#38bdf8:#e0f2fe><bold>Stormbreaker Greatsword</bold></gradient>",
                Material.NETHERITE_SWORD, 5001, WeaponElement.STORM, 1, "stormbreaker_awakened", 40, 250, 2.0,
                "Tempest Wave", 9, "Thunder Sovereign", 28, "Pedang petir Kerajaan Zenithar · Stage 1 Base"));
        reg(new LegendaryWeaponDef("stormbreaker_awakened", "<gradient:#0ea5e9:#fef08a><bold>Stormbreaker [Awakened]</bold></gradient>",
                Material.NETHERITE_SWORD, 5011, WeaponElement.STORM, 2, null, 0, 0, 4.0,
                "Tempest Wave", 8, "Thunder Sovereign", 26, "Pedang petir terbangkit dengan aura kilat 40-frame"));

        reg(new LegendaryWeaponDef("solarflare_scythe", "<gradient:#f59e0b:#fef08a><bold>Solarflare Scythe</bold></gradient>",
                Material.NETHERITE_SWORD, 5002, WeaponElement.SOLAR, 1, "solarflare_scythe_awakened", 40, 250, 2.0,
                "Solar Cleave", 9, "Solar Nova", 28, "Sabit surya Kerajaan Solterra · Stage 1 Base"));
        reg(new LegendaryWeaponDef("solarflare_scythe_awakened", "<gradient:#ea580c:#fef08a><bold>Solarflare Scythe [Awakened]</bold></gradient>",
                Material.NETHERITE_SWORD, 5012, WeaponElement.SOLAR, 2, null, 0, 0, 4.0,
                "Solar Cleave", 8, "Solar Nova", 26, "Sabit surya terbangkit dengan kobaran api .mcmeta"));

        reg(new LegendaryWeaponDef("sylvan_fang_halberd", "<gradient:#22c55e:#bbf7d0><bold>Sylvan Fang Halberd</bold></gradient>",
                Material.NETHERITE_SWORD, 5003, WeaponElement.VERDANT, 1, "sylvan_fang_halberd_awakened", 40, 250, 2.0,
                "Emerald Thorns", 9, "Verdant Sanctuary", 30, "Tombak zamrud Kerajaan Sylvamoor · Stage 1 Base"));
        reg(new LegendaryWeaponDef("sylvan_fang_halberd_awakened", "<gradient:#16a34a:#fef08a><bold>Sylvan Fang [Awakened]</bold></gradient>",
                Material.NETHERITE_SWORD, 5013, WeaponElement.VERDANT, 2, null, 0, 0, 4.0,
                "Emerald Thorns", 8, "Verdant Sanctuary", 28, "Tombak zamrud terbangkit dengan lentera akar kuno"));

        reg(new LegendaryWeaponDef("abyssal_trident", "<gradient:#a855f7:#38bdf8><bold>Abyssal Sovereign Trident</bold></gradient>",
                Material.NETHERITE_SWORD, 5004, WeaponElement.VOID, 1, "abyssal_trident_awakened", 55, 400, 2.5,
                "Void Pierce", 10, "Cursed Rift Execution", 32, "Trisula kehampaan Abyssal · Stage 1 Base"));
        reg(new LegendaryWeaponDef("abyssal_trident_awakened", "<gradient:#9333ea:#67e8f9><bold>Abyssal Trident [Awakened]</bold></gradient>",
                Material.NETHERITE_SWORD, 5014, WeaponElement.VOID, 2, null, 0, 0, 4.5,
                "Void Pierce", 9, "Cursed Rift Execution", 30, "Trisula Abyssal terbangkit dengan inti singularitas"));

        // --- 12 BRUTAL LEGENDS F4 & EBT ANIMATED 3D WEAPONS (CMD 5021..5032) ---
        reg(new LegendaryWeaponDef("doombringer_greatsword", "<gradient:#dc2626:#f59e0b><bold>Doombringer Greatsword</bold></gradient>",
                Material.NETHERITE_SWORD, 5021, WeaponElement.CRIMSON, 3, null, 0, 0, 5.0,
                "Satan Strike", 9, "Wrath Cataclysm", 30, "Drop Boss CrownSplitter · Bilah api tengkorak animasi"));
        reg(new LegendaryWeaponDef("blade_of_pride", "<gradient:#9333ea:#e879f9><bold>Blade of Pride (4/4)</bold></gradient>",
                Material.NETHERITE_SWORD, 5022, WeaponElement.VOID, 3, null, 0, 0, 5.0,
                "Shadow Dash Slash", 8, "Void Dominion", 28, "Drop Boss Oathbreaker · Katana aura gelap animasi"));
        reg(new LegendaryWeaponDef("gluttony_fang", "<gradient:#3b82f6:#a855f7><bold>Gluttony Fang</bold></gradient>",
                Material.NETHERITE_SWORD, 5023, WeaponElement.VOID, 1, "ravenous_evo", 45, 350, 2.0,
                "Essence Devour", 10, "Ravenous Feast", 30, "Stage 1 Gluttony · Serap 12% HP musuh"));
        reg(new LegendaryWeaponDef("ravenous_evo", "<gradient:#06b6d4:#6366f1><bold>Dagger of Ravenous [Evo]</bold></gradient>",
                Material.NETHERITE_SWORD, 5024, WeaponElement.VOID, 2, null, 0, 0, 4.5,
                "Essence Devour", 8, "Ravenous Feast", 26, "Evolusi penuh Gluttony dengan rune biru animasi"));
        reg(new LegendaryWeaponDef("envious_bow", "<gradient:#10b981:#38bdf8><bold>Envious Whisper Bow</bold></gradient>",
                Material.BOW, 5025, WeaponElement.STORM, 1, "envy_crossbow_evo", 45, 300, 1.5,
                "Snipersight Volley", 9, "Envy Storm", 28, "Stage 1 Busur Envy · Tembakan kilat cepat"));
        reg(new LegendaryWeaponDef("envy_crossbow_evo", "<gradient:#22d3ee:#a855f7><bold>Envy Crossbow [Evo]</bold></gradient>",
                Material.CROSSBOW, 5026, WeaponElement.STORM, 2, null, 0, 0, 3.5,
                "Snipersight Volley", 8, "Envy Storm", 26, "Evolusi penuh Crossbow Envy beranimasi"));
        reg(new LegendaryWeaponDef("sloth_scepter", "<gradient:#c084fc:#f472b6><bold>Sloth's Lament Scepter</bold></gradient>",
                Material.NETHERITE_SWORD, 5027, WeaponElement.FROST, 2, null, 0, 0, 3.5,
                "Frozen Lament", 10, "Sloth Domain", 30, "Tongkat evolusi Sloth · Bekukan & perlambat area"));
        reg(new LegendaryWeaponDef("crimson_gladius", "<gradient:#ef4444:#fda4af><bold>Crimson Gladius Prime</bold></gradient>",
                Material.NETHERITE_SWORD, 5028, WeaponElement.CRIMSON, 2, null, 0, 0, 3.5,
                "Bloodburst Cleave", 8, "Crimson Execution", 26, "Pedang Gladiator Perang Kerajaan · Aura crimson"));
        reg(new LegendaryWeaponDef("radiant_gauntlet", "<gradient:#fde047:#fb923c><bold>Radiant Light Gauntlet</bold></gradient>",
                Material.NETHERITE_SWORD, 5029, WeaponElement.SOLAR, 2, null, 0, 0, 3.5,
                "Judgement Punch", 8, "Solar Impact", 26, "Sarung tangan cahaya kuno · Pukulan gelombang kejut"));
        reg(new LegendaryWeaponDef("avarice_greed", "<gradient:#facc15:#4ade80><bold>Avarice Blade (Greed)</bold></gradient>",
                Material.NETHERITE_SWORD, 5030, WeaponElement.VERDANT, 2, null, 0, 0, 3.0,
                "Midas Slash", 10, "Golden Vault", 28, "Bilah keserakahan · Ledakan koin emas saat menebas"));
        reg(new LegendaryWeaponDef("wrath_cleaver", "<gradient:#dc2626:#fb7185><bold>Wrath Cleaver</bold></gradient>",
                Material.NETHERITE_SWORD, 5031, WeaponElement.CRIMSON, 2, null, 0, 0, 4.0,
                "Executioner Cut", 9, "Blood Shatter", 28, "Bonus damage besar ke musuh darah <30%"));
        reg(new LegendaryWeaponDef("imperial_pride", "<gradient:#e2e8f0:#a78bfa><bold>Imperial Pride Sword</bold></gradient>",
                Material.NETHERITE_SWORD, 5032, WeaponElement.COSMIC, 2, null, 0, 0, 3.5,
                "Royal Parry Slash", 8, "Sovereign Judgement", 26, "Pedang kehormatan kerajaan · Tajam & elegan"));

        // --- GALAXY COSMIC SET (CMD 5041..5054) ---
        reg(new LegendaryWeaponDef("galaxy_sword", "<gradient:#818cf8:#f472b6><bold>Galaxy Astral Sword</bold></gradient>",
                Material.NETHERITE_SWORD, 5041, WeaponElement.COSMIC, 2, null, 0, 0, 3.5,
                "Starfall Cut", 9, "Cosmic Meteor", 30, "Pedang bintang galaksi · Memanggil meteor kosmik"));
        reg(new LegendaryWeaponDef("galaxy_hammer", "<gradient:#818cf8:#38bdf8><bold>Galaxy Gravity Hammer</bold></gradient>",
                Material.NETHERITE_SWORD, 5042, WeaponElement.COSMIC, 2, null, 0, 0, 4.0,
                "Gravity Slam", 10, "Supernova Crater", 30, "Palu gravitasi kosmik · Hancurkan tanah sekitar"));
        reg(new LegendaryWeaponDef("galaxy_claws", "<gradient:#c084fc:#f472b6><bold>Galaxy Nebula Claws</bold></gradient>",
                Material.NETHERITE_SWORD, 5043, WeaponElement.COSMIC, 2, null, 0, 0, 3.0,
                "Nebula Flurry", 7, "Astral Shred", 24, "Cakar cepat kosmik dengan combo tebasan kilat"));
        reg(new LegendaryWeaponDef("galaxy_sickle", "<gradient:#6366f1:#22d3ee><bold>Galaxy Eclipse Sickle</bold></gradient>",
                Material.NETHERITE_SWORD, 5044, WeaponElement.COSMIC, 2, null, 0, 0, 3.5,
                "Eclipse Reap", 9, "Event Horizon", 28, "Sabit gerhana galaksi · Tarik & tebas musuh"));
        reg(new LegendaryWeaponDef("galaxy_mace", "<gradient:#a78bfa:#fbbf24><bold>Galaxy Star Mace</bold></gradient>",
                Material.NETHERITE_SWORD, 5045, WeaponElement.COSMIC, 2, null, 0, 0, 4.0,
                "Starburst Crush", 10, "Orbital Crash", 30, "Gada bintang jatuh dengan dentuman area"));
        reg(new LegendaryWeaponDef("galaxy_wand", "<gradient:#38bdf8:#f472b6><bold>Galaxy Arcane Wand</bold></gradient>",
                Material.NETHERITE_SWORD, 5046, WeaponElement.COSMIC, 2, null, 0, 0, 2.5,
                "Starlight Bolt", 7, "Celestial Nova", 26, "Tongkat sihir galaksi jarak menengah"));
        reg(new LegendaryWeaponDef("galaxy_bow", "<gradient:#818cf8:#22d3ee><bold>Galaxy Starlight Bow</bold></gradient>",
                Material.BOW, 5047, WeaponElement.COSMIC, 2, null, 0, 0, 2.5,
                "Star Volley", 8, "Meteor Rain", 28, "Busur cahaya bintang beranimasi"));
        reg(new LegendaryWeaponDef("galaxy_pickaxe", "<gradient:#818cf8:#f472b6><bold>Galaxy Astral Pickaxe</bold></gradient>",
                Material.NETHERITE_PICKAXE, 5051, WeaponElement.COSMIC, 1, null, 0, 0, 0.0,
                "Starlight Spark", 12, "Astral Pulse", 30, "Skin Tool Kosmetik Non-P2W · Galaxy Set"));
        reg(new LegendaryWeaponDef("galaxy_axe", "<gradient:#818cf8:#f472b6><bold>Galaxy Astral Axe</bold></gradient>",
                Material.NETHERITE_AXE, 5052, WeaponElement.COSMIC, 1, null, 0, 0, 0.0,
                "Starlight Cleave", 12, "Astral Pulse", 30, "Skin Tool Kosmetik Non-P2W · Galaxy Set"));
        reg(new LegendaryWeaponDef("galaxy_shovel", "<gradient:#818cf8:#f472b6><bold>Galaxy Astral Shovel</bold></gradient>",
                Material.NETHERITE_SHOVEL, 5053, WeaponElement.COSMIC, 1, null, 0, 0, 0.0,
                "Starlight Dig", 12, "Astral Pulse", 30, "Skin Tool Kosmetik Non-P2W · Galaxy Set"));
        reg(new LegendaryWeaponDef("galaxy_hoe", "<gradient:#818cf8:#f472b6><bold>Galaxy Astral Hoe</bold></gradient>",
                Material.NETHERITE_HOE, 5054, WeaponElement.COSMIC, 1, null, 0, 0, 0.0,
                "Starlight Bloom", 12, "Astral Pulse", 30, "Skin Tool Kosmetik Non-P2W · Galaxy Set"));

        // --- V5.3 FULL THE EARTH SET (CMD 5061..5075) ---
        reg(new LegendaryWeaponDef("earth_greatsword", "<gradient:#22c55e:#a3e635><bold>Gaia Earth Greatsword</bold></gradient>",
                Material.NETHERITE_SWORD, 5061, WeaponElement.VERDANT, 2, null, 0, 0, 3.8,
                "Verdant Cleave", 9, "Gaia Pillar Domain", 28, "Pedang besar batu zamrud The Earth · Set Sylvamoor"));
        reg(new LegendaryWeaponDef("earth_rapier", "<gradient:#4ade80:#22d3ee><bold>Gaia Verdant Rapier</bold></gradient>",
                Material.NETHERITE_SWORD, 5062, WeaponElement.VERDANT, 2, null, 0, 0, 3.2,
                "Bramble Lunge", 8, "Emerald Cyclone", 25, "Rapier lincah berbilah kristal zamrud"));
        reg(new LegendaryWeaponDef("earth_dagger", "<gradient:#16a34a:#86efac><bold>Gaia Thorn Dagger</bold></gradient>",
                Material.NETHERITE_SWORD, 5063, WeaponElement.VERDANT, 2, null, 0, 0, 3.0,
                "Vine Shadow Step", 7, "Emerald Blade Rain", 24, "Belati cepat berlapis lumut kristal"));
        reg(new LegendaryWeaponDef("earth_scythe", "<gradient:#15803d:#4ade80><bold>Gaia Harvest Scythe</bold></gradient>",
                Material.NETHERITE_SWORD, 5064, WeaponElement.VERDANT, 2, null, 0, 0, 3.8,
                "Root Whirlwind", 9, "Overgrowth Sanctuary", 28, "Sabit purba penuai akar & duri zamrud"));
        reg(new LegendaryWeaponDef("earth_spear", "<gradient:#22c55e:#fde047><bold>Gaia Sovereign Spear</bold></gradient>",
                Material.NETHERITE_SWORD, 5065, WeaponElement.VERDANT, 2, null, 0, 0, 3.5,
                "Spear Dash", 8, "Thorn Sky Rain", 26, "Tombak panjang penembus zirah bumi"));
        reg(new LegendaryWeaponDef("earth_trident", "<gradient:#10b981:#38bdf8><bold>Gaia Primal Trident</bold></gradient>",
                Material.NETHERITE_SWORD, 5066, WeaponElement.VERDANT, 2, null, 0, 0, 3.8,
                "Primal Wave", 9, "Earthbound Spire", 28, "Trisula alam zamrud dengan kristal cyan"));
        reg(new LegendaryWeaponDef("earth_hammer", "<gradient:#65a30d:#ca8a04><bold>Gaia Tectonic Hammer</bold></gradient>",
                Material.NETHERITE_SWORD, 5067, WeaponElement.VERDANT, 2, null, 0, 0, 4.2,
                "Tectonic Slam", 10, "Earthquake Crater", 30, "Palu tektonik pemecah tanah berdaya kejut"));
        reg(new LegendaryWeaponDef("earth_staff", "<gradient:#22c55e:#67e8f9><bold>Gaia Druid Staff</bold></gradient>",
                Material.NETHERITE_SWORD, 5068, WeaponElement.VERDANT, 2, null, 0, 0, 3.0,
                "Verdant Volley", 8, "Ancient Grove Domain", 26, "Tongkat sihir druid pengendali akar kuno"));
        reg(new LegendaryWeaponDef("earth_bow", "<gradient:#22c55e:#a3e635><bold>Gaia Verdant Bow</bold></gradient>",
                Material.BOW, 5069, WeaponElement.VERDANT, 2, null, 0, 0, 2.5,
                "Thorn Arrow Volley", 8, "Emerald Pillar Storm", 28, "Busur 4-tahap The Earth · Panah duri"));
        reg(new LegendaryWeaponDef("earth_crossbow", "<gradient:#16a34a:#22d3ee><bold>Gaia Rune Crossbow</bold></gradient>",
                Material.CROSSBOW, 5070, WeaponElement.VERDANT, 2, null, 0, 0, 3.0,
                "Verdant Bolt Burst", 8, "Sky Thorn Barrage", 28, "Crossbow 5-tahap The Earth · Muatan rune"));
        reg(new LegendaryWeaponDef("earth_shield", "<gradient:#15803d:#fde047><bold>Gaia Bastion Shield</bold></gradient>",
                Material.SHIELD, 5071, WeaponElement.VERDANT, 2, null, 0, 0, 0.0,
                "Emerald Parry", 6, "Gaia Aegis", 20, "Perisai The Earth · Parry duri zamrud saat menangkis"));
        reg(new LegendaryWeaponDef("earth_pickaxe", "<gradient:#22c55e:#86efac><bold>Gaia Earth Pickaxe</bold></gradient>",
                Material.NETHERITE_PICKAXE, 5072, WeaponElement.VERDANT, 1, null, 0, 0, 0.0,
                "Verdant Spark", 12, "Earth Pulse", 30, "Skin Tool Kosmetik Non-P2W · The Earth Set"));
        reg(new LegendaryWeaponDef("earth_axe", "<gradient:#22c55e:#86efac><bold>Gaia Earth Axe</bold></gradient>",
                Material.NETHERITE_AXE, 5073, WeaponElement.VERDANT, 1, null, 0, 0, 0.0,
                "Verdant Cleave", 12, "Earth Pulse", 30, "Skin Tool Kosmetik Non-P2W · The Earth Set"));
        reg(new LegendaryWeaponDef("earth_shovel", "<gradient:#22c55e:#86efac><bold>Gaia Earth Shovel</bold></gradient>",
                Material.NETHERITE_SHOVEL, 5074, WeaponElement.VERDANT, 1, null, 0, 0, 0.0,
                "Verdant Dig", 12, "Earth Pulse", 30, "Skin Tool Kosmetik Non-P2W · The Earth Set"));
        reg(new LegendaryWeaponDef("earth_hoe", "<gradient:#22c55e:#86efac><bold>Gaia Earth Hoe</bold></gradient>",
                Material.NETHERITE_HOE, 5075, WeaponElement.VERDANT, 1, null, 0, 0, 0.0,
                "Verdant Bloom", 12, "Earth Pulse", 30, "Skin Tool Kosmetik Non-P2W · The Earth Set"));

        // --- V5.3 GALAXY ASTRAL DAGGER (CMD 5076) ---
        reg(new LegendaryWeaponDef("galaxy_dagger", "<gradient:#818cf8:#22d3ee><bold>Galaxy Astral Dagger</bold></gradient>",
                Material.NETHERITE_SWORD, 5076, WeaponElement.COSMIC, 2, null, 0, 0, 3.2,
                "Astral Blink Cut", 7, "Singularity Horizon", 26, "Belati kosmik Galaxy Set · Tanda Starmarked meledak"));

        // --- V5.3 JAPANESE LEGENDS CURATED WEAPONS (CMD 5081..5083) ---
        reg(new LegendaryWeaponDef("samurai_katana", "<gradient:#ef4444:#fde047><bold>Shogun Crimson Katana</bold></gradient>",
                Material.NETHERITE_SWORD, 5081, WeaponElement.CRIMSON, 2, null, 0, 0, 3.8,
                "Iaijutsu Flash", 8, "Thousand Petal Slash", 26, "Katana Shogun · Menumpuk Hemorrhage Bleed 5x"));
        reg(new LegendaryWeaponDef("kitsune_shakujo", "<gradient:#f97316:#fef08a><bold>Kitsune Spirit Shakujo</bold></gradient>",
                Material.NETHERITE_SWORD, 5082, WeaponElement.SOLAR, 2, null, 0, 0, 3.4,
                "Foxfire Volley", 8, "Nine-Tail Meteor", 28, "Tongkat biksu Kitsune · Semburan api rubah surgawi"));
        reg(new LegendaryWeaponDef("oni_kanabo", "<gradient:#b91c1c:#fb923c><bold>Oni War Kanabo</bold></gradient>",
                Material.NETHERITE_SWORD, 5083, WeaponElement.CRIMSON, 2, null, 0, 0, 4.4,
                "Demon Earthshaker", 10, "Oni Cataclysm", 30, "Gada perang Oni · Eksekusi ekstra ke musuh HP <30%"));

        // --- V5.3 COREPACK-V27 CURATED (CMD 5084) ---
        reg(new LegendaryWeaponDef("magma_staff", "<gradient:#ea580c:#facc15><bold>Obsidian Magma Staff</bold></gradient>",
                Material.NETHERITE_SWORD, 5084, WeaponElement.SOLAR, 2, null, 0, 0, 3.6,
                "Magma Orb Volley", 9, "Volcanic Meteor", 28, "Tongkat obsidian-lava terukir · Hujan meteor vulkanik"));

        // --- V5.8 SOUL KNIGHT BOSS DROP WEAPONS (CMD 5085..5086) ---
        reg(new LegendaryWeaponDef("soulknight_sword", "<gradient:#06b6d4:#e0f2fe><bold>Soul Knight Greatsword</bold></gradient>",
                Material.NETHERITE_SWORD, 5085, WeaponElement.VOID, 2, null, 0, 0, 4.2,
                "Soul Cleave", 8, "Spectral Judgement", 24, "Pedang roh Soul Knight · Tebasan jiwa & aura kehampaan"));
        reg(new LegendaryWeaponDef("soulknight_spear", "<gradient:#38bdf8:#a78bfa><bold>Soul Knight Lance</bold></gradient>",
                Material.NETHERITE_SWORD, 5086, WeaponElement.STORM, 2, null, 0, 0, 3.9,
                "Phantom Impale", 9, "Cavalry Charge", 22, "Tombak kavaleri Soul Knight · Tusukan & serbuan berkuda"));

        // --- V6.4 BRUTAL LEGENDS PLAYLIST ORIGINALS (CMD 5087..5092) ---
        reg(new LegendaryWeaponDef("celestial_scythe_antares", "<gradient:#e11d48:#fde047><bold>Celestial Scythe of Antares</bold></gradient>",
                Material.NETHERITE_SWORD, 5087, WeaponElement.CRIMSON, 3, null, 0, 0, 4.8,
                "Crimson Crescent Reap", 8, "Starlight Chain Harvest", 22, "Sabit sabit langit Antares · Tebasan & tarikan rantai"));
        reg(new LegendaryWeaponDef("darkness_blood_sword", "<gradient:#991b1b:#f87171><bold>Darkness Blood Sword</bold></gradient>",
                Material.NETHERITE_SWORD, 5088, WeaponElement.CRIMSON, 3, null, 0, 0, 4.9,
                "Crimson Tide", 8, "Bloody Cataclysm", 24, "Pedang darah obsidian · Gelombang merah & serapan jiwa"));
        reg(new LegendaryWeaponDef("sin_of_pride_s1", "<gradient:#eab308:#c084fc><bold>Sin of Pride [Stage 1]</bold></gradient>",
                Material.NETHERITE_SWORD, 5089, WeaponElement.COSMIC, 1, "sin_of_pride_s2", 35, 150, 2.5,
                "Royal Thrust", 9, "Imperial Sky Rain", 26, "Tahap 1 Pedang Kesombongan · Siap berevolusi 3 tahap"));
        reg(new LegendaryWeaponDef("sin_of_pride_s2", "<gradient:#f59e0b:#e879f9><bold>Sin of Pride [Stage 2]</bold></gradient>",
                Material.NETHERITE_SWORD, 5090, WeaponElement.COSMIC, 2, "sin_of_pride_s3", 55, 350, 4.0,
                "Sovereign Dash", 8, "Imperial Sky Rain", 24, "Tahap 2 Pedang Kesombongan · Membuka Forbidden Art"));
        reg(new LegendaryWeaponDef("sin_of_pride_s3", "<gradient:#fde047:#f0abfc><bold>Sin of Pride [Apex]</bold></gradient>",
                Material.NETHERITE_SWORD, 5091, WeaponElement.COSMIC, 3, null, 0, 0, 5.2,
                "Sovereign Crescent", 8, "Crown Singularity", 24, "Tahap Puncak Sin of Pride · Aura mahkota melayang"));
        reg(new LegendaryWeaponDef("maji_radiant_blade", "<gradient:#fbbf24:#fef9c3><bold>Maji Radiant Blade</bold></gradient>",
                Material.NETHERITE_SWORD, 5092, WeaponElement.SOLAR, 2, null, 0, 0, 4.3,
                "Solar Wave Cut", 8, "Dawn Judgement", 22, "Pedang cahaya fajar suci · Pancaran sinar matahari"));
    }

    private void reg(LegendaryWeaponDef def) {
        registry.put(def.id().toLowerCase(Locale.ROOT), def);
    }

    public Optional<LegendaryWeaponDef> getWeaponDef(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(registry.get(id.toLowerCase(Locale.ROOT)));
    }

    public Collection<LegendaryWeaponDef> getAllWeapons() {
        return Collections.unmodifiableCollection(registry.values());
    }

    /**
     * Pure testable guard: any item managed by MMOItems must bypass legacy ApexsionsCore
     * weapon skills/damage/lore mutations so skills never double-fire on shared CustomModelData.
     */
    public static boolean shouldSkipLegacyWeaponHandling(boolean isMmoItem) {
        return isMmoItem;
    }

    /**
     * Detects whether an ItemStack is managed by MMOItems via cached reflection on MythicLib's
     * {@code NBTItem#hasType()}. Returns {@code false} safely when MythicLib is not installed
     * or when running inside unit tests without a live Bukkit server.
     */
    public static boolean isMmoItemsItem(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        try {
            if (Bukkit.getServer() == null || !Bukkit.getPluginManager().isPluginEnabled("MythicLib")) {
                return false;
            }
            if (!mythicLibChecked) {
                synchronized (LegendaryWeaponManager.class) {
                    if (!mythicLibChecked) {
                        try {
                            Class<?> nbtClass = Class.forName("io.lumine.mythic.lib.api.item.NBTItem");
                            mythicNbtGet = nbtClass.getMethod("get", ItemStack.class);
                            mythicNbtHasType = nbtClass.getMethod("hasType");
                        } catch (Throwable ignored) {
                            mythicNbtGet = null;
                            mythicNbtHasType = null;
                        } finally {
                            mythicLibChecked = true;
                        }
                    }
                }
            }
            java.lang.reflect.Method getMethod = mythicNbtGet;
            java.lang.reflect.Method hasTypeMethod = mythicNbtHasType;
            if (getMethod == null || hasTypeMethod == null) {
                return false;
            }
            Object nbtItem = getMethod.invoke(null, item);
            return nbtItem != null && Boolean.TRUE.equals(hasTypeMethod.invoke(nbtItem));
        } catch (Throwable ignored) {
            return false;
        }
    }

    public Optional<LegendaryWeaponDef> identifyWeapon(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return Optional.empty();
        }
        if (shouldSkipLegacyWeaponHandling(isMmoItemsItem(item))) {
            return Optional.empty();
        }
        return identifyWeaponForVisualCombat(item);
    }

    /**
     * Identifies any registered 3D weapon by PDC or CustomModelData — INCLUDING MMOItems weapons —
     * strictly for Brutal-Legends-style basic-attack 3D slash combos, air swing arcs, and kill VFX
     * (without triggering duplicate legacy Right-Click skills or extra damage on MMOItems weapons).
     */
    public Optional<LegendaryWeaponDef> identifyWeaponForVisualCombat(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return Optional.empty();
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return Optional.empty();
        String id = meta.getPersistentDataContainer().get(keyWeaponId, PersistentDataType.STRING);
        if (id != null) {
            return getWeaponDef(id);
        }
        if (meta.hasCustomModelData()) {
            int cmd = meta.getCustomModelData();
            for (LegendaryWeaponDef def : registry.values()) {
                if (def.material() == item.getType() && def.customModelData() == cmd) {
                    return Optional.of(def);
                }
            }
        }
        return Optional.empty();
    }

    public int getWeaponKills(ItemStack item) {
        if (item == null || !item.hasItemMeta() || item.getItemMeta() == null) return 0;
        return item.getItemMeta().getPersistentDataContainer().getOrDefault(keyWeaponKills, PersistentDataType.INTEGER, 0);
    }

    public record MmoItemRef(String type, String id) {}

    private static final Map<String, MmoItemRef> MMOITEMS_MAP = Map.ofEntries(
            Map.entry("stormbreaker", new MmoItemRef("GREATSWORD", "STORMBREAKER")),
            Map.entry("stormbreaker_awakened", new MmoItemRef("GREATSWORD", "STORMBREAKER_AWAKENED")),
            Map.entry("solarflare_scythe", new MmoItemRef("SWORD", "SOLARFLARE_SCYTHE")),
            Map.entry("solarflare_scythe_awakened", new MmoItemRef("SWORD", "SOLARFLARE_SCYTHE_AWAKENED")),
            Map.entry("sylvan_fang_halberd", new MmoItemRef("HALBERD", "SYLVAN_FANG_HALBERD")),
            Map.entry("sylvan_fang_halberd_awakened", new MmoItemRef("HALBERD", "SYLVAN_FANG_HALBERD_AWAKENED")),
            Map.entry("abyssal_trident", new MmoItemRef("SPEAR", "ABYSSAL_TRIDENT")),
            Map.entry("abyssal_trident_awakened", new MmoItemRef("SPEAR", "ABYSSAL_TRIDENT_AWAKENED")),
            Map.entry("doombringer_greatsword", new MmoItemRef("GREATSWORD", "DOOMBRINGER_GREATSWORD")),
            Map.entry("blade_of_pride", new MmoItemRef("SWORD", "BLADE_OF_PRIDE")),
            Map.entry("gluttony_fang", new MmoItemRef("DAGGER", "GLUTTONY_FANG")),
            Map.entry("ravenous_evo", new MmoItemRef("DAGGER", "RAVENOUS_EVO")),
            Map.entry("envious_bow", new MmoItemRef("BOW", "ENVIOUS_BOW")),
            Map.entry("envy_crossbow_evo", new MmoItemRef("CROSSBOW", "ENVY_CROSSBOW_EVO")),
            Map.entry("sloth_scepter", new MmoItemRef("STAFF", "SLOTH_SCEPTER")),
            Map.entry("crimson_gladius", new MmoItemRef("SWORD", "CRIMSON_GLADIUS")),
            Map.entry("radiant_gauntlet", new MmoItemRef("GAUNTLET", "RADIANT_GAUNTLET")),
            Map.entry("avarice_greed", new MmoItemRef("SWORD", "AVARICE_GREED")),
            Map.entry("wrath_cleaver", new MmoItemRef("GREATSWORD", "WRATH_CLEAVER")),
            Map.entry("imperial_pride", new MmoItemRef("SWORD", "IMPERIAL_PRIDE")),
            Map.entry("galaxy_sword", new MmoItemRef("SWORD", "GALAXY_SWORD")),
            Map.entry("galaxy_hammer", new MmoItemRef("HAMMER", "GALAXY_HAMMER")),
            Map.entry("galaxy_claws", new MmoItemRef("SWORD", "GALAXY_CLAWS")),
            Map.entry("galaxy_sickle", new MmoItemRef("HALBERD", "GALAXY_SICKLE")),
            Map.entry("galaxy_mace", new MmoItemRef("HAMMER", "GALAXY_MACE")),
            Map.entry("galaxy_wand", new MmoItemRef("WAND", "GALAXY_WAND")),
            Map.entry("galaxy_bow", new MmoItemRef("BOW", "GALAXY_BOW")),
            Map.entry("galaxy_pickaxe", new MmoItemRef("TOOL", "GALAXY_PICKAXE")),
            Map.entry("galaxy_axe", new MmoItemRef("TOOL", "GALAXY_AXE")),
            Map.entry("galaxy_shovel", new MmoItemRef("TOOL", "GALAXY_SHOVEL")),
            Map.entry("galaxy_hoe", new MmoItemRef("TOOL", "GALAXY_HOE")),
            Map.entry("earth_greatsword", new MmoItemRef("GREATSWORD", "EARTH_GREATSWORD")),
            Map.entry("earth_rapier", new MmoItemRef("SWORD", "EARTH_RAPIER")),
            Map.entry("earth_dagger", new MmoItemRef("DAGGER", "EARTH_DAGGER")),
            Map.entry("earth_scythe", new MmoItemRef("HALBERD", "EARTH_SCYTHE")),
            Map.entry("earth_spear", new MmoItemRef("SPEAR", "EARTH_SPEAR")),
            Map.entry("earth_trident", new MmoItemRef("SPEAR", "EARTH_TRIDENT")),
            Map.entry("earth_hammer", new MmoItemRef("HAMMER", "EARTH_HAMMER")),
            Map.entry("earth_staff", new MmoItemRef("STAFF", "EARTH_STAFF")),
            Map.entry("earth_bow", new MmoItemRef("BOW", "EARTH_BOW")),
            Map.entry("earth_crossbow", new MmoItemRef("CROSSBOW", "EARTH_CROSSBOW")),
            Map.entry("earth_shield", new MmoItemRef("SHIELD", "EARTH_SHIELD")),
            Map.entry("earth_pickaxe", new MmoItemRef("TOOL", "EARTH_PICKAXE")),
            Map.entry("earth_axe", new MmoItemRef("TOOL", "EARTH_AXE")),
            Map.entry("earth_shovel", new MmoItemRef("TOOL", "EARTH_SHOVEL")),
            Map.entry("earth_hoe", new MmoItemRef("TOOL", "EARTH_HOE")),
            Map.entry("galaxy_dagger", new MmoItemRef("DAGGER", "GALAXY_DAGGER")),
            Map.entry("samurai_katana", new MmoItemRef("KATANA", "SAMURAI_KATANA")),
            Map.entry("kitsune_shakujo", new MmoItemRef("STAFF", "KITSUNE_SHAKUJO")),
            Map.entry("oni_kanabo", new MmoItemRef("HAMMER", "ONI_KANABO")),
            Map.entry("magma_staff", new MmoItemRef("STAFF", "MAGMA_STAFF")),
            Map.entry("soulknight_sword", new MmoItemRef("SWORD", "SOULKNIGHT_SWORD")),
            Map.entry("soulknight_spear", new MmoItemRef("SPEAR", "SOULKNIGHT_SPEAR")),
            Map.entry("celestial_scythe_antares", new MmoItemRef("HALBERD", "CELESTIAL_SCYTHE_ANTARES")),
            Map.entry("darkness_blood_sword", new MmoItemRef("GREATSWORD", "DARKNESS_BLOOD_SWORD")),
            Map.entry("sin_of_pride_s1", new MmoItemRef("SWORD", "SIN_OF_PRIDE_S1")),
            Map.entry("sin_of_pride_s2", new MmoItemRef("SWORD", "SIN_OF_PRIDE_S2")),
            Map.entry("sin_of_pride_s3", new MmoItemRef("GREATSWORD", "SIN_OF_PRIDE_S3")),
            Map.entry("maji_radiant_blade", new MmoItemRef("SWORD", "MAJI_RADIANT_BLADE"))
    );

    public static Optional<MmoItemRef> resolveMmoItemsTarget(String weaponId) {
        if (weaponId == null || weaponId.isBlank()) return Optional.empty();
        return Optional.ofNullable(MMOITEMS_MAP.get(weaponId.trim().toLowerCase(Locale.ROOT)));
    }

    /**
     * Unified weapon dispenser: fetches the real MMOItems weapon (with unique MythicMobs
     * Right-Click & Shift+Right-Click skills) via reflection whenever MMOItems is enabled,
     * falling back to legacy ApexsionsCore weapon items only if MMOItems is unavailable.
     */
    public ItemStack createBestWeaponItem(String id) {
        MmoItemRef ref = resolveMmoItemsTarget(id).orElse(null);
        if (ref != null) {
            try {
                if (Bukkit.getServer() != null && Bukkit.getPluginManager().isPluginEnabled("MMOItems")) {
                    Class<?> mmoClass = Class.forName("net.Indyuce.mmoitems.MMOItems");
                    Object mmoPlugin = mmoClass.getField("plugin").get(null);
                    Class<?> typeClass = Class.forName("net.Indyuce.mmoitems.api.Type");
                    Object typeObj = typeClass.getMethod("get", String.class).invoke(null, ref.type());
                    if (typeObj != null) {
                        Object result = mmoClass.getMethod("getItem", typeClass, String.class)
                                .invoke(mmoPlugin, typeObj, ref.id());
                        if (result instanceof ItemStack stack && !stack.getType().isAir()) {
                            return stack;
                        }
                    }
                }
            } catch (Throwable t) {
                plugin.getLogger().warning("[Weapons] MMOItems lookup failed for " + id + " (" + t.getMessage() + "), using Core fallback.");
            }
        }
        return createWeaponItem(id);
    }

    public ItemStack createWeaponItem(String id) {
        LegendaryWeaponDef def = getWeaponDef(id).orElse(null);
        if (def == null) return null;
        ItemStack stack = new ItemStack(def.material());
        applyWeaponMetadata(stack, def, 0);
        return stack;
    }

    private void applyWeaponMetadata(ItemStack stack, LegendaryWeaponDef def, int kills) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return;
        meta.displayName(mm.deserialize("<!i>" + def.displayName()));
        meta.setCustomModelData(def.customModelData());
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keyWeaponId, PersistentDataType.STRING, def.id());
        pdc.set(keyWeaponKills, PersistentDataType.INTEGER, Math.max(0, kills));
        pdc.set(keyWeaponStage, PersistentDataType.INTEGER, def.stage());

        List<Component> lore = new ArrayList<>();
        lore.add(mm.deserialize("<!i><gray>" + def.loreSubtitle() + "</gray>"));
        lore.add(Component.empty());
        lore.add(mm.deserialize("<!i><#f5c542>Elemen:</#f5c542> <white>" + def.element().name() + "</white> <dark_gray>·</dark_gray> <#f5c542>Tahap:</#f5c542> <aqua>Stage " + def.stage() + "</aqua>"));
        if (def.bonusDamage() > 0) {
            lore.add(mm.deserialize("<!i><#f5c542>Bonus Serangan:</#f5c542> <red>+" + String.format(Locale.US, "%.1f", def.bonusDamage()) + " DMG</red>"));
        }
        lore.add(mm.deserialize("<!i><yellow>Klik Kanan:</yellow> <white>" + def.skill1Name() + "</white> <gray>(" + def.skill1CooldownSec() + " dtk)</gray>"));
        if (def.hasUltimateUnlocked()) {
            lore.add(mm.deserialize("<!i><gold>Shift + Klik Kanan:</gold> <white>" + def.skill2Name() + "</white> <gray>(" + def.skill2CooldownSec() + " dtk)</gray>"));
        } else if (def.canEvolve()) {
            lore.add(mm.deserialize("<!i><dark_gray>Ultimate terkunci hingga Evolusi Stage 2</dark_gray>"));
        }
        if (def.canEvolve()) {
            lore.add(Component.empty());
            lore.add(mm.deserialize("<!i><light_purple>Progres Evolusi:</light_purple> <white>" + kills + " / " + def.requiredEvoKills() + " Kill</white> <gray>(Min Lv." + def.requiredEvoLevel() + ")</gray>"));
            lore.add(mm.deserialize("<!i><gray>Ketik <white>/weapon evolve</white> saat syarat terpenuhi.</gray>"));
        }
        meta.lore(lore);
        stack.setItemMeta(meta);
    }

    // --- Pure Testable Helpers ---

    public static int computeNextComboStep(int previousStep, long elapsedMs) {
        if (elapsedMs < 0 || elapsedMs > COMBO_WINDOW_MS) {
            return 1;
        }
        return (previousStep % 3) + 1;
    }

    public static boolean isEvolutionEligible(LegendaryWeaponDef def, int playerLevel, int weaponKills, boolean adminBypass) {
        if (def == null || !def.canEvolve()) return false;
        if (adminBypass) return true;
        return playerLevel >= def.requiredEvoLevel() && weaponKills >= def.requiredEvoKills();
    }

    public static long computeCooldownRemainingMs(long readyAtMs, long nowMs) {
        return Math.max(0L, readyAtMs - nowMs);
    }

    public static boolean shouldTriggerMeleeCombo(float attackCooldown) {
        return attackCooldown >= MIN_MELEE_COMBO_COOLDOWN;
    }

    public static boolean shouldTriggerAirSwingVfx(float attackCooldown) {
        return attackCooldown >= MIN_AIR_SWING_COOLDOWN;
    }

    public static double capPvpBurstDamage(double rawDamage, boolean inSafeZone) {
        if (inSafeZone) return 0.0;
        return Math.min(MAX_PVP_MELEE_DAMAGE, Math.max(0.0, rawDamage));
    }

    private void sendActionBarRouted(Player player, ActionBarArbiter.Priority priority, Component msg, int holdTicks) {
        if (player == null || msg == null) return;
        ActionBarArbiter arbiter = plugin.getActionBarArbiter();
        if (arbiter != null) {
            arbiter.send(player, priority, msg, holdTicks);
        } else {
            player.sendActionBar(msg);
        }
    }

    public boolean tryEvolveHeldWeapon(Player player, boolean adminBypass) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        LegendaryWeaponDef def = identifyWeaponForVisualCombat(hand).orElse(null);
        if (def == null) {
            player.sendMessage(mm.deserialize("<#f5c542>Evolusi</#f5c542> <dark_gray>·</dark_gray> <red>Pegang senjata legendaris di tangan kanan terlebih dahulu.</red>"));
            return false;
        }
        if (!def.canEvolve()) {
            player.sendMessage(mm.deserialize("<#f5c542>Evolusi</#f5c542> <dark_gray>·</dark_gray> <yellow>Senjata ini sudah berada di tahap evolusi tertinggi.</yellow>"));
            return false;
        }
        PlayerData data = plugin.getPlayerDataService() != null
                ? plugin.getPlayerDataService().getCached(player.getUniqueId()).orElse(null)
                : null;
        int level = data != null ? data.getLevel() : 1;
        int kills = getWeaponKills(hand);

        if (!isEvolutionEligible(def, level, kills, adminBypass)) {
            player.sendMessage(mm.deserialize("<#f5c542>Evolusi</#f5c542> <dark_gray>·</dark_gray> <red>Syarat belum terpenuhi!</red> <gray>Butuh Lv."
                    + def.requiredEvoLevel() + " (kamu Lv." + level + ") & "
                    + def.requiredEvoKills() + " Kill (baru " + kills + ").</gray>"));
            return false;
        }

        LegendaryWeaponDef next = getWeaponDef(def.evolvesToId()).orElse(null);
        if (next == null) return false;

        if (isMmoItemsItem(hand)) {
            ItemStack evolved = createBestWeaponItem(next.id());
            if (evolved == null) return false;
            player.getInventory().setItemInMainHand(evolved);
        } else {
            if (hand.getType() != next.material()) {
                hand.setType(next.material());
            }
            applyWeaponMetadata(hand, next, kills);
        }
        vfx.playForgeEvolutionCeremony(player);

        if (ApexsionsCoreProvider.isAvailable()) {
            ApexsionsCoreAPI api = ApexsionsCoreProvider.get();
            String rankKey = api.getPlayerRankKey(player.getUniqueId());
            api.broadcastPerViewer(viewerHasPack -> {
                String badge = com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(rankKey, viewerHasPack, false);
                String rankPrefix = (badge != null && !badge.isBlank()) ? badge + " " : "";
                return mm.deserialize("<#f5c542><bold>EVOLUSI SENJATA</bold></#f5c542> <dark_gray>·</dark_gray> "
                        + rankPrefix + "<white>" + player.getName()
                        + "</white> <gray>berhasil membangkitkan</gray> " + next.displayName() + "<gray>!</gray>");
            });
        } else {
            Bukkit.broadcast(mm.deserialize("<#f5c542><bold>EVOLUSI SENJATA</bold></#f5c542> <dark_gray>·</dark_gray> <white>"
                    + player.getName() + "</white> <gray>berhasil membangkitkan</gray> " + next.displayName() + "<gray>!</gray>"));
        }
        return true;
    }

    public static boolean isAdminLobbyPreviewAllowed(boolean inSafeZone, boolean isAdmin) {
        return inSafeZone && isAdmin;
    }

    private boolean isSafeZoneWorld(Location loc) {
        if (loc == null || loc.getWorld() == null) return true;
        String wn = loc.getWorld().getName().toLowerCase(Locale.ROOT);
        return wn.equals("lobby") || wn.equals("spawn");
    }

    // --- Combat Event Handlers (Mapped 1:1 to Master Blueprint) ---

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMeleeAttack(EntityDamageByEntityEvent event) {
        // Shield Parry Detection (defender blocks attacker!)
        if (event.getEntity() instanceof Player defender && defender.isBlocking()) {
            Location shieldLoc = defender.getEyeLocation().add(defender.getEyeLocation().getDirection().multiply(1.0)).add(0, -0.35, 0);
            boolean holdingEarthShield = isEarthShieldEquipped(defender);
            vfx.playAnimatedShieldBarrier(shieldLoc, defender.getLocation().getYaw(), holdingEarthShield ? 1.55f : 1.3f, 16);
            if (holdingEarthShield) {
                vfx.spawnParticleRing(shieldLoc, WeaponSkillEngine.elementDust(WeaponElement.VERDANT, 1.25f), 1.4, 16);
            }
            vfx.playLayeredSound(shieldLoc, "apexsions:combat.shield_summon", Sound.ITEM_SHIELD_BLOCK, 0.9f, holdingEarthShield ? 1.05f : 1.15f);
            if (event.getDamager() instanceof LivingEntity attacker) {
                Vector push = attacker.getLocation().toVector().subtract(defender.getLocation().toVector()).normalize()
                        .multiply(holdingEarthShield ? 0.70 : 0.55).setY(0.22);
                attacker.setVelocity(attacker.getVelocity().add(push));
                if (holdingEarthShield && !isSafeZoneWorld(defender.getLocation())) {
                    attacker.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 1));
                }
            }
            return;
        }

        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;

        // SafeZone Lobby PvP protection (never rely solely on WorldGuard regions)
        if (target instanceof Player && isSafeZoneWorld(target.getLocation())) {
            event.setCancelled(true);
            return;
        }

        ItemStack hand = attacker.getInventory().getItemInMainHand();
        LegendaryWeaponDef def = identifyWeaponForVisualCombat(hand).orElse(null);
        if (def == null) return;
        boolean mmoItem = isMmoItemsItem(hand);
        boolean fullSwing = shouldTriggerMeleeCombo(attacker.getAttackCooldown());

        if (!fullSwing) {
            if (target instanceof Player) {
                event.setDamage(capPvpBurstDamage(event.getDamage(), false));
            }
            return;
        }

        long now = System.currentTimeMillis();
        ComboState prev = combos.get(attacker.getUniqueId());
        int step = (prev == null) ? 1 : computeNextComboStep(prev.step(), now - prev.lastHitMs());
        combos.put(attacker.getUniqueId(), new ComboState(step, now));
        airSwingCooldowns.put(attacker.getUniqueId(), now + 350L);

        // Only apply legacy damage/lifesteal on standalone /weapon items (MMOItems manages its own stats!)
        if (!mmoItem) {
            double extra = def.bonusDamage();
            // Wrath Cleaver & Oni Kanabo execution bonus below 30% HP
            if (("wrath_cleaver".equals(def.id()) || "oni_kanabo".equals(def.id()))
                    && target.getHealth() / Math.max(1.0, target.getMaxHealth()) < 0.30) {
                extra += 4.5;
            }
            // Combo 3 Finisher +25% bonus!
            if (step == 3) {
                extra += event.getDamage() * 0.25;
            }
            event.setDamage(event.getDamage() + extra);

            // Gluttony lifesteal 12%
            if ("gluttony_fang".equals(def.id()) || "ravenous_evo".equals(def.id())) {
                double heal = Math.min(3.5, event.getDamage() * 0.12);
                attacker.setHealth(Math.min(attacker.getMaxHealth(), attacker.getHealth() + heal));
            }
        }

        if (target instanceof Player) {
            event.setDamage(capPvpBurstDamage(event.getDamage(), false));
        }

        WeaponElement el = def.element();
        Location hitLoc = target.getLocation().add(0, target.getHeight() * 0.55, 0);
        float pitchRand = 0.92f + ThreadLocalRandom.current().nextFloat() * 0.22f;

        // Detect vanilla critical (falling) or backstab (>120 deg behind target)
        boolean isCrit = attacker.getFallDistance() > 0.0f && !attacker.isOnGround() && !attacker.isInWater();
        Vector toAttacker = attacker.getLocation().toVector().subtract(target.getLocation().toVector()).normalize();
        boolean isBackstab = target.getLocation().getDirection().dot(toAttacker) < -0.5;

        boolean isPierceWeapon = def.id().contains("spear") || def.id().contains("trident")
                || def.id().contains("rapier") || def.id().contains("lance") || def.id().contains("halberd");

        if (step == 1) {
            if (isPierceWeapon) vfx.playAnimatedPierce(attacker, el, 1.55f);
            else vfx.playAnimatedSlash(attacker, el, false, 1.55f, 0f);
            vfx.spawnBillboardVfx(hitLoc, el.hitImpact, 1.35f, 10, Display.Billboard.CENTER);
            vfx.playLayeredSound(hitLoc, el.swingSound, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, pitchRand);
        } else if (step == 2) {
            vfx.playAnimatedSlash(attacker, el, true, 1.65f, -8f);
            vfx.spawnBillboardVfx(hitLoc, el.hitImpact, 1.45f, 10, Display.Billboard.CENTER);
            vfx.playLayeredSound(hitLoc, el.swingSound, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.85f, pitchRand + 0.15f);
        } else {
            // Combo 3 X-Slash Finisher!
            vfx.playAnimatedCrossSlash(attacker, el, 1.85f);
            vfx.spawnBillboardVfx(hitLoc, el.critImpact, 1.85f, 14, Display.Billboard.CENTER);
            vfx.spawnParticleRing(hitLoc, WeaponSkillEngine.elementDust(el, 1.2f), 1.35, 14);
            vfx.playLayeredSound(hitLoc, el.impactSound, Sound.ENTITY_PLAYER_ATTACK_CRIT, 0.95f, 1.0f);
            if (!mmoItem) {
                Vector kb = attacker.getLocation().getDirection().normalize().multiply(0.45).setY(0.18);
                target.setVelocity(target.getVelocity().add(kb));
            }
        }

        if (isCrit || isBackstab) {
            vfx.spawnBillboardVfx(hitLoc.clone().add(0, 0.25, 0), el.critImpact, 1.75f, 12, Display.Billboard.CENTER);
            vfx.playLayeredSound(hitLoc, "littleroom_crownsplitter:halberd_strike", Sound.ENTITY_PLAYER_ATTACK_STRONG, 0.75f, 1.25f);
        }
        if (plugin.getAudioManager() != null && plugin.getApi() != null
                && plugin.getApi().hasCustomResourcePack(attacker.getUniqueId())) {
            plugin.getAudioManager().playSlashSfx(attacker, step);
        }
        if (plugin.getCombatHudService() != null) {
            plugin.getCombatHudService().onWeaponSwing(attacker, step);
        }
        if ("avarice_greed".equals(def.id())) {
            vfx.spawnBillboardVfx(hitLoc, VfxModel.COIN_BURST, 1.2f, 14, Display.Billboard.CENTER);
        }
        if (!mmoItem) {
            skillEngine.handleMeleePassive(attacker, target, def, isSafeZoneWorld(attacker.getLocation()));
        }
    }

    /**
     * Soft Left-Click air swing slash arc VFX (only LEFT_CLICK_AIR on a charged swing,
     * never advances combo counter and never fires when breaking blocks).
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onBasicSwingVfx(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.LEFT_CLICK_AIR && action != Action.LEFT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        LegendaryWeaponDef def = identifyWeaponForVisualCombat(hand).orElse(null);
        if (def == null) return;
        if (def.material() == Material.BOW || def.material() == Material.CROSSBOW || def.material() == Material.SHIELD) return;
        if (def.bonusDamage() <= 0.0) return;

        boolean mmoItem = isMmoItemsItem(hand);

        // Shift + Left Click triggers Forbidden Art Ultimate on Stage 2+/3 standalone melee weapons
        if (player.isSneaking() && def.hasUltimateUnlocked()) {
            if (!mmoItem) {
                boolean inSafeZone = isSafeZoneWorld(player.getLocation());
                boolean visualOnly = false;
                if (inSafeZone) {
                    if (isAdminLobbyPreviewAllowed(true, player.hasPermission(Permissions.ADMIN))) {
                        visualOnly = true;
                    } else {
                        sendActionBarRouted(player, ActionBarArbiter.Priority.CRITICAL,
                                mm.deserialize("<yellow>Forbidden Art dinonaktifkan di SafeZone Lobby.</yellow>"), 30);
                        return;
                    }
                }
                String cdKey = player.getUniqueId() + ":" + def.id() + ":FA";
                long now = System.currentTimeMillis();
                long rem = computeCooldownRemainingMs(skillCooldowns.getOrDefault(cdKey, 0L), now);
                if (rem > 0) {
                    sendActionBarRouted(player, ActionBarArbiter.Priority.CRITICAL,
                            mm.deserialize("<light_purple>Cooldown Forbidden Art:</light_purple> <white>"
                                    + String.format(Locale.US, "%.1f", rem / 1000.0) + " dtk</white>"), 25);
                    return;
                }
                skillCooldowns.put(cdKey, now + (visualOnly ? 2000L : FORBIDDEN_ART_COOLDOWN_MS));
                skillEngine.execForbiddenArt(player, def, visualOnly);
            }
            // Suppress overlapping basic swing arc whenever sneaking on Stage 2+ weapon
            return;
        }

        if (action != Action.LEFT_CLICK_AIR) return;
        if (!shouldTriggerAirSwingVfx(player.getAttackCooldown())) return;

        long now = System.currentTimeMillis();
        if (now < airSwingCooldowns.getOrDefault(player.getUniqueId(), 0L)) return;
        airSwingCooldowns.put(player.getUniqueId(), now + 420L);

        WeaponElement el = def.element();
        float pitchRand = 0.94f + ThreadLocalRandom.current().nextFloat() * 0.20f;
        boolean isPierceWeapon = def.id().contains("spear") || def.id().contains("trident")
                || def.id().contains("rapier") || def.id().contains("lance") || def.id().contains("halberd");
        if (isPierceWeapon) vfx.playAnimatedPierce(player, el, 1.3f);
        else vfx.playAnimatedSlash(player, el, false, 1.25f, 0f);
        vfx.playLayeredSound(player.getLocation(), el.swingSound, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.45f, pitchRand);
        if (plugin.getAudioManager() != null && plugin.getApi() != null
                && plugin.getApi().hasCustomResourcePack(player.getUniqueId())) {
            plugin.getAudioManager().playSlashSfx(player, 1);
        }
    }

    private boolean isEarthShieldEquipped(Player player) {
        return identifyWeaponForVisualCombat(player.getInventory().getItemInMainHand()).map(d -> "earth_shield".equals(d.id())).orElse(false)
                || identifyWeaponForVisualCombat(player.getInventory().getItemInOffHand()).map(d -> "earth_shield".equals(d.id())).orElse(false);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onWeaponSkillInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        LegendaryWeaponDef def = identifyWeapon(hand).orElse(null);
        if (def == null) return;
        if (def.material() == Material.BOW || def.material() == Material.CROSSBOW) return; // Handled on bow shoot/impact
        if (def.bonusDamage() <= 0.0) return; // Cosmetic tool skins don't intercept block tilling/mining

        boolean inSafeZone = isSafeZoneWorld(player.getLocation());
        boolean visualOnly = false;
        if (inSafeZone) {
            if (isAdminLobbyPreviewAllowed(true, player.hasPermission(Permissions.ADMIN))) {
                visualOnly = true;
            } else {
                sendActionBarRouted(player, ActionBarArbiter.Priority.CRITICAL,
                        mm.deserialize("<yellow>Skill senjata dinonaktifkan di area SafeZone Lobby.</yellow>"), 30);
                return;
            }
        }

        boolean wantUltimate = player.isSneaking();
        if (wantUltimate && !def.hasUltimateUnlocked()) {
            sendActionBarRouted(player, ActionBarArbiter.Priority.CRITICAL,
                    mm.deserialize("<red>Skill Ultimate terkunci! Evolusikan senjata ke Stage 2 (/weapon evolve).</red>"), 30);
            return;
        }

        String cdKey = player.getUniqueId() + ":" + def.id() + ":" + (wantUltimate ? "2" : "1");
        long now = System.currentTimeMillis();
        long rem = computeCooldownRemainingMs(skillCooldowns.getOrDefault(cdKey, 0L), now);
        if (rem > 0) {
            double sec = rem / 1000.0;
            sendActionBarRouted(player, ActionBarArbiter.Priority.CRITICAL,
                    mm.deserialize("<red>Cooldown " + (wantUltimate ? def.skill2Name() : def.skill1Name())
                            + ": <white>" + String.format(Locale.US, "%.1f", sec) + " dtk</white></red>"), 25);
            return;
        }

        int cdSec = visualOnly ? 2 : (wantUltimate ? def.skill2CooldownSec() : def.skill1CooldownSec());
        skillCooldowns.put(cdKey, now + (cdSec * 1000L));
        skillEngine.castSkill(player, def, wantUltimate, visualOnly);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onLegendaryBowShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player shooter)) return;
        if (!(event.getProjectile() instanceof Projectile proj)) return;
        ItemStack bow = event.getBow();
        LegendaryWeaponDef def = identifyWeapon(bow).orElse(null);
        if (def == null) return;

        boolean inSafeZone = isSafeZoneWorld(shooter.getLocation());
        boolean visualOnly = false;
        if (inSafeZone) {
            if (isAdminLobbyPreviewAllowed(true, shooter.hasPermission(Permissions.ADMIN))) {
                visualOnly = true;
            } else {
                return;
            }
        }

        boolean wantUlt = shooter.isSneaking() && def.hasUltimateUnlocked();
        String cdKey = shooter.getUniqueId() + ":" + def.id() + ":" + (wantUlt ? "2" : "1");
        long now = System.currentTimeMillis();
        if (computeCooldownRemainingMs(skillCooldowns.getOrDefault(cdKey, 0L), now) > 0) {
            return;
        }
        int cdSec = visualOnly ? 2 : (wantUlt ? def.skill2CooldownSec() : def.skill1CooldownSec());
        skillCooldowns.put(cdKey, now + (cdSec * 1000L));

        PersistentDataContainer pdc = proj.getPersistentDataContainer();
        pdc.set(keyArrowWeaponId, PersistentDataType.STRING, def.id());
        pdc.set(keyArrowUltimate, PersistentDataType.BYTE, (byte) (wantUlt ? 1 : 0));
        pdc.set(keyArrowVisualOnly, PersistentDataType.BYTE, (byte) (visualOnly ? 1 : 0));
        vfx.spawnParticleRing(shooter.getEyeLocation(), WeaponSkillEngine.elementDust(def.element(), 1.15f), 0.75, 12);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLegendaryArrowHit(ProjectileHitEvent event) {
        Projectile proj = event.getEntity();
        if (!(proj.getShooter() instanceof Player shooter)) return;
        PersistentDataContainer pdc = proj.getPersistentDataContainer();
        String weaponId = pdc.get(keyArrowWeaponId, PersistentDataType.STRING);
        if (weaponId == null) return;

        LegendaryWeaponDef def = getWeaponDef(weaponId).orElse(null);
        if (def == null) return;
        boolean ult = pdc.getOrDefault(keyArrowUltimate, PersistentDataType.BYTE, (byte) 0) == 1;
        boolean visualOnly = pdc.getOrDefault(keyArrowVisualOnly, PersistentDataType.BYTE, (byte) 0) == 1
                || isSafeZoneWorld(proj.getLocation());

        Location impact = event.getHitEntity() != null ? event.getHitEntity().getLocation() : proj.getLocation();
        skillEngine.handleBowArrowImpact(shooter, impact, def, ult, visualOnly);
        pdc.remove(keyArrowWeaponId);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWeaponKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        ItemStack hand = killer.getInventory().getItemInMainHand();
        LegendaryWeaponDef def = identifyWeaponForVisualCombat(hand).orElse(null);
        if (def == null) return;
        boolean mmoItem = isMmoItemsItem(hand);

        // Safe PDC-only kill tracking on BOTH standalone and MMOItems evolvable weapons (never mutates MMOItems lore!)
        int newKills = getWeaponKills(hand) + 1;
        if (def.canEvolve()) {
            if (!mmoItem) {
                applyWeaponMetadata(hand, def, newKills);
            } else {
                ItemMeta pdcMeta = hand.getItemMeta();
                if (pdcMeta != null) {
                    pdcMeta.getPersistentDataContainer().set(keyWeaponKills, PersistentDataType.INTEGER, newKills);
                    hand.setItemMeta(pdcMeta);
                }
            }
            if (newKills == def.requiredEvoKills()) {
                sendActionBarRouted(killer, ActionBarArbiter.Priority.CRITICAL,
                        mm.deserialize("<#f5c542><bold>EVOLUSI SIAP!</bold></#f5c542> <white>" + newKills + " Kill</white> · Ketik <yellow>/weapon evolve</yellow>"), 45);
                killer.sendMessage(mm.deserialize("<#f5c542>Evolusi Siap!</#f5c542> <gray>Senjatamu mencapai <white>"
                        + newKills + " Kill</white>. Ketik <yellow>/weapon evolve</yellow> untuk membangkitkannya!</gray>"));
            }
        }
        if (!mmoItem) {
            skillEngine.handleKillPassive(killer, event.getEntity(), def);
        }

        // Anti-spam 1s kill VFX burst (works for BOTH /weapon and MMOItems 3D weapons!)
        long now = System.currentTimeMillis();
        if (now - killFxCooldowns.getOrDefault(killer.getUniqueId(), 0L) >= 1000L) {
            killFxCooldowns.put(killer.getUniqueId(), now);
            vfx.spawnBillboardVfx(event.getEntity().getLocation().add(0, 1.0, 0), def.element().critImpact, 1.55f, 14, Display.Billboard.CENTER);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLowHpAwakening(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        double afterHp = player.getHealth() - event.getFinalDamage();
        if (afterHp <= 0.0 || afterHp / Math.max(1.0, player.getMaxHealth()) >= 0.35) return;

        ItemStack hand = player.getInventory().getItemInMainHand();
        LegendaryWeaponDef def = identifyWeaponForVisualCombat(hand).orElse(null);
        if (def == null || !def.hasUltimateUnlocked()) return;

        long now = System.currentTimeMillis();
        if (now < lowHpCooldowns.getOrDefault(player.getUniqueId(), 0L)) return;
        lowHpCooldowns.put(player.getUniqueId(), now + LOW_HP_COOLDOWN_MS);

        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 1, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, 1, false, false));
        vfx.playAnimatedShieldBarrier(player.getLocation().add(0, 1.1, 0), player.getLocation().getYaw(), 1.55f, 24);
        vfx.spawnBillboardVfx(player.getLocation().add(0, 1.0, 0), VfxModel.SPELL_HEAL, 1.6f, 20, Display.Billboard.CENTER);
        vfx.playLayeredSound(player.getLocation(), "apexsions:combat.shield_summon", Sound.ITEM_TOTEM_USE, 0.85f, 1.15f);
        sendActionBarRouted(player, ActionBarArbiter.Priority.COMBAT,
                mm.deserialize("<gold><bold>AWAKENING SHIELD</bold></gold> <gray>aktif saat HP <35%!</gray>"), 35);
    }

    @EventHandler
    public void onPlayerQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        UUID uid = event.getPlayer().getUniqueId();
        removeLivingAura(uid);
        combos.remove(uid);
        airSwingCooldowns.remove(uid);
        lowHpCooldowns.remove(uid);
        killFxCooldowns.remove(uid);
    }
}
