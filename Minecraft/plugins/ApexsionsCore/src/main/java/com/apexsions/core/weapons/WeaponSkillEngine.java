package com.apexsions.core.weapons;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.security.MovementSecurityListener;
import com.apexsions.core.ui.ActionBarArbiter;
import com.apexsions.core.vfx.AnimatedVfxSet;
import com.apexsions.core.vfx.SkillVfxModel;
import com.apexsions.core.vfx.VfxDisplayManager;
import com.apexsions.core.vfx.VfxModel;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

import static com.apexsions.core.weapons.WeaponSkillArchetype.*;

/**
 * V6.4 Choreographed Brutal-Legends / Viva-Fantasy / Samus2002 Weapon Skills Engine.
 *
 * Maps all 59 Apexsions weapons across 12 distinct multi-frame 3D combat archetypes
 * AND 5 anime/Brutal-Legends Forbidden Arts (Shift + Left Click Ultimate), pairing
 * Java-only 20-FPS ItemDisplay sequences + apexsions:combat.* SFX with crisp native
 * RGB particle arcs and vanilla fallback audio for Bedrock players.
 */
public class WeaponSkillEngine {

    public enum SkillTier {
        PRIMARY,
        SECONDARY,
        FORBIDDEN_ART
    }

    public record WeaponSkillProfile(
            WeaponSkillArchetype skill1,
            WeaponSkillArchetype skill2,
            ForbiddenArt forbiddenArt,
            SignaturePassive passive
    ) {
        public WeaponSkillProfile(WeaponSkillArchetype skill1, WeaponSkillArchetype skill2, SignaturePassive passive) {
            this(skill1, skill2, ForbiddenArt.NONE, passive);
        }
    }

    public static final int MAX_BLEED_STACKS = 5;
    public static final double MAX_PVP_SKILL1_DAMAGE = 9.0;
    public static final double MAX_PVP_ULTIMATE_DAMAGE = 14.0;
    public static final double MAX_PVP_FORBIDDEN_DAMAGE = 16.0;

    private final ApexsionsCorePlugin plugin;
    private final VfxDisplayManager vfx;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<String, WeaponSkillProfile> profiles = new HashMap<>();
    private final Map<UUID, Integer> bleedStacks = new ConcurrentHashMap<>();
    private final Map<UUID, Long> bleedExpiry = new ConcurrentHashMap<>();
    private final Map<UUID, Long> starMarkedUntil = new ConcurrentHashMap<>();
    private final Map<UUID, Long> mmoVisualCooldowns = new ConcurrentHashMap<>();

    public WeaponSkillEngine(ApexsionsCorePlugin plugin, VfxDisplayManager vfx) {
        this.plugin = plugin;
        this.vfx = vfx;
        registerAllWeaponProfiles();
    }

    private void registerAllWeaponProfiles() {
        // 4 Apexsions Signature Kingdom Weapons (Base + Awakened)
        reg("stormbreaker",                 CRESCENT_WAVE,   SKY_SWORD_RAIN,  ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.CHAIN_LIGHTNING);
        reg("stormbreaker_awakened",        CRESCENT_WAVE,   SKY_SWORD_RAIN,  ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.CHAIN_LIGHTNING);
        reg("solarflare_scythe",            WHIRLWIND_BURST, METEOR_CRASH,    ForbiddenArt.CATACLYSM_METEOR_BARRAGE,   SignaturePassive.NONE);
        reg("solarflare_scythe_awakened",   WHIRLWIND_BURST, METEOR_CRASH,    ForbiddenArt.CATACLYSM_METEOR_BARRAGE,   SignaturePassive.NONE);
        reg("sylvan_fang_halberd",          PIERCE_IMPALE,   PILLAR_DOMAIN,   ForbiddenArt.GAIA_SOVEREIGN_PILLAR_STORM, SignaturePassive.NONE);
        reg("sylvan_fang_halberd_awakened", PIERCE_IMPALE,   PILLAR_DOMAIN,   ForbiddenArt.GAIA_SOVEREIGN_PILLAR_STORM, SignaturePassive.NONE);
        reg("abyssal_trident",              TIDAL_WAVE,      BLACK_HOLE,      ForbiddenArt.ABYSSAL_TIDAL_VORTEX,       SignaturePassive.NONE);
        reg("abyssal_trident_awakened",     TIDAL_WAVE,      BLACK_HOLE,      ForbiddenArt.ABYSSAL_TIDAL_VORTEX,       SignaturePassive.NONE);

        // 12 Brutal Legends F4 & EBT Animated Weapons
        reg("doombringer_greatsword",       CRESCENT_WAVE,   METEOR_CRASH,    ForbiddenArt.CATACLYSM_METEOR_BARRAGE,   SignaturePassive.EXECUTE_BELOW_30);
        reg("blade_of_pride",               SHADOW_DASH,     SKY_SWORD_RAIN,  ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.NONE);
        reg("gluttony_fang",                CHAIN_PULL,      BLACK_HOLE,      ForbiddenArt.ABYSSAL_TIDAL_VORTEX,       SignaturePassive.LIFESTEAL_DEVOUR);
        reg("ravenous_evo",                 CHAIN_PULL,      BLACK_HOLE,      ForbiddenArt.ABYSSAL_TIDAL_VORTEX,       SignaturePassive.LIFESTEAL_DEVOUR);
        reg("envious_bow",                  ARCANE_VOLLEY,   SKY_SWORD_RAIN,  ForbiddenArt.NONE,                       SignaturePassive.CHAIN_LIGHTNING);
        reg("envy_crossbow_evo",            ARCANE_VOLLEY,   SKY_SWORD_RAIN,  ForbiddenArt.NONE,                       SignaturePassive.CHAIN_LIGHTNING);
        reg("sloth_scepter",                ARCANE_VOLLEY,   PILLAR_DOMAIN,   ForbiddenArt.CELESTIAL_ORBITAL_SANCTUM,  SignaturePassive.NONE);
        reg("crimson_gladius",              WHIRLWIND_BURST, SHADOW_DASH,     ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.HEMORRHAGE_BLEED);
        reg("radiant_gauntlet",             SEISMIC_LEAP,    SKY_SWORD_RAIN,  ForbiddenArt.CELESTIAL_ORBITAL_SANCTUM,  SignaturePassive.NONE);
        reg("avarice_greed",                WHIRLWIND_BURST, CHAIN_PULL,      ForbiddenArt.CELESTIAL_ORBITAL_SANCTUM,  SignaturePassive.MIDAS_GOLD_SPARK);
        reg("wrath_cleaver",                CRESCENT_WAVE,   SEISMIC_LEAP,    ForbiddenArt.CATACLYSM_METEOR_BARRAGE,   SignaturePassive.EXECUTE_BELOW_30);
        reg("imperial_pride",               SHADOW_DASH,     SKY_SWORD_RAIN,  ForbiddenArt.CELESTIAL_ORBITAL_SANCTUM,  SignaturePassive.NONE);

        // 7 Galaxy Combat Weapons + 4 Galaxy Cosmetic Tools
        reg("galaxy_sword",                 CRESCENT_WAVE,   METEOR_CRASH,    ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.STARMARKED_EXPLOSION);
        reg("galaxy_hammer",                SEISMIC_LEAP,    METEOR_CRASH,    ForbiddenArt.CATACLYSM_METEOR_BARRAGE,   SignaturePassive.STARMARKED_EXPLOSION);
        reg("galaxy_claws",                 SHADOW_DASH,     WHIRLWIND_BURST, ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.STARMARKED_EXPLOSION);
        reg("galaxy_sickle",                CHAIN_PULL,      BLACK_HOLE,      ForbiddenArt.ABYSSAL_TIDAL_VORTEX,       SignaturePassive.STARMARKED_EXPLOSION);
        reg("galaxy_mace",                  WHIRLWIND_BURST, METEOR_CRASH,    ForbiddenArt.CATACLYSM_METEOR_BARRAGE,   SignaturePassive.STARMARKED_EXPLOSION);
        reg("galaxy_wand",                  ARCANE_VOLLEY,   BLACK_HOLE,      ForbiddenArt.CELESTIAL_ORBITAL_SANCTUM,  SignaturePassive.STARMARKED_EXPLOSION);
        reg("galaxy_bow",                   ARCANE_VOLLEY,   METEOR_CRASH,    ForbiddenArt.NONE,                       SignaturePassive.STARMARKED_EXPLOSION);
        reg("galaxy_pickaxe",               COSMETIC_PULSE,  COSMETIC_PULSE,  ForbiddenArt.NONE,                       SignaturePassive.NONE);
        reg("galaxy_axe",                   COSMETIC_PULSE,  COSMETIC_PULSE,  ForbiddenArt.NONE,                       SignaturePassive.NONE);
        reg("galaxy_shovel",                COSMETIC_PULSE,  COSMETIC_PULSE,  ForbiddenArt.NONE,                       SignaturePassive.NONE);
        reg("galaxy_hoe",                   COSMETIC_PULSE,  COSMETIC_PULSE,  ForbiddenArt.NONE,                       SignaturePassive.NONE);

        // Full The Earth Set (15 items)
        reg("earth_greatsword",             CRESCENT_WAVE,   PILLAR_DOMAIN,   ForbiddenArt.GAIA_SOVEREIGN_PILLAR_STORM, SignaturePassive.NONE);
        reg("earth_rapier",                 PIERCE_IMPALE,   WHIRLWIND_BURST, ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.NONE);
        reg("earth_dagger",                 SHADOW_DASH,     SKY_SWORD_RAIN,  ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.NONE);
        reg("earth_scythe",                 WHIRLWIND_BURST, PILLAR_DOMAIN,   ForbiddenArt.GAIA_SOVEREIGN_PILLAR_STORM, SignaturePassive.NONE);
        reg("earth_spear",                  PIERCE_IMPALE,   SKY_SWORD_RAIN,  ForbiddenArt.GAIA_SOVEREIGN_PILLAR_STORM, SignaturePassive.NONE);
        reg("earth_trident",                TIDAL_WAVE,      PILLAR_DOMAIN,   ForbiddenArt.ABYSSAL_TIDAL_VORTEX,       SignaturePassive.NONE);
        reg("earth_hammer",                 SEISMIC_LEAP,    PILLAR_DOMAIN,   ForbiddenArt.GAIA_SOVEREIGN_PILLAR_STORM, SignaturePassive.NONE);
        reg("earth_staff",                  ARCANE_VOLLEY,   PILLAR_DOMAIN,   ForbiddenArt.GAIA_SOVEREIGN_PILLAR_STORM, SignaturePassive.NONE);
        reg("earth_bow",                    ARCANE_VOLLEY,   PILLAR_DOMAIN,   ForbiddenArt.NONE,                       SignaturePassive.NONE);
        reg("earth_crossbow",               ARCANE_VOLLEY,   SKY_SWORD_RAIN,  ForbiddenArt.NONE,                       SignaturePassive.NONE);
        reg("earth_shield",                 COSMETIC_PULSE,  COSMETIC_PULSE,  ForbiddenArt.NONE,                       SignaturePassive.NONE);
        reg("earth_pickaxe",                COSMETIC_PULSE,  COSMETIC_PULSE,  ForbiddenArt.NONE,                       SignaturePassive.NONE);
        reg("earth_axe",                    COSMETIC_PULSE,  COSMETIC_PULSE,  ForbiddenArt.NONE,                       SignaturePassive.NONE);
        reg("earth_shovel",                 COSMETIC_PULSE,  COSMETIC_PULSE,  ForbiddenArt.NONE,                       SignaturePassive.NONE);
        reg("earth_hoe",                    COSMETIC_PULSE,  COSMETIC_PULSE,  ForbiddenArt.NONE,                       SignaturePassive.NONE);

        // Galaxy Astral Dagger + Japanese Legends + CorePack Magma Staff
        reg("galaxy_dagger",                SHADOW_DASH,     BLACK_HOLE,      ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.STARMARKED_EXPLOSION);
        reg("samurai_katana",               SHADOW_DASH,     SKY_SWORD_RAIN,  ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.HEMORRHAGE_BLEED);
        reg("kitsune_shakujo",              ARCANE_VOLLEY,   METEOR_CRASH,    ForbiddenArt.CATACLYSM_METEOR_BARRAGE,   SignaturePassive.NONE);
        reg("oni_kanabo",                   SEISMIC_LEAP,    WHIRLWIND_BURST, ForbiddenArt.CATACLYSM_METEOR_BARRAGE,   SignaturePassive.EXECUTE_BELOW_30);
        reg("magma_staff",                  ARCANE_VOLLEY,   METEOR_CRASH,    ForbiddenArt.CATACLYSM_METEOR_BARRAGE,   SignaturePassive.NONE);

        // Soul Knight Boss Drop Weapons
        reg("soulknight_sword",             CRESCENT_WAVE,   SKY_SWORD_RAIN,  ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.EXECUTE_BELOW_30);
        reg("soulknight_spear",             PIERCE_IMPALE,   SEISMIC_LEAP,    ForbiddenArt.ABYSSAL_TIDAL_VORTEX,       SignaturePassive.STARMARKED_EXPLOSION);

        // V6.4 Brutal Legends Playlist Missing Originals (CMD 5087..5092)
        reg("celestial_scythe_antares",     WHIRLWIND_BURST, CHAIN_PULL,      ForbiddenArt.JUDGMENT_CUT_END,           SignaturePassive.HEMORRHAGE_BLEED);
        reg("darkness_blood_sword",         TIDAL_WAVE,      SEISMIC_LEAP,    ForbiddenArt.CATACLYSM_METEOR_BARRAGE,   SignaturePassive.LIFESTEAL_DEVOUR);
        reg("sin_of_pride_s1",              PIERCE_IMPALE,   SKY_SWORD_RAIN,  ForbiddenArt.CELESTIAL_ORBITAL_SANCTUM,  SignaturePassive.NONE);
        reg("sin_of_pride_s2",              SHADOW_DASH,     SKY_SWORD_RAIN,  ForbiddenArt.CELESTIAL_ORBITAL_SANCTUM,  SignaturePassive.EXECUTE_BELOW_30);
        reg("sin_of_pride_s3",              CRESCENT_WAVE,   BLACK_HOLE,      ForbiddenArt.CELESTIAL_ORBITAL_SANCTUM,  SignaturePassive.EXECUTE_BELOW_30);
        reg("maji_radiant_blade",           CRESCENT_WAVE,   SKY_SWORD_RAIN,  ForbiddenArt.CELESTIAL_ORBITAL_SANCTUM,  SignaturePassive.CHAIN_LIGHTNING);
    }

    private void reg(String id, WeaponSkillArchetype s1, WeaponSkillArchetype s2, ForbiddenArt fa, SignaturePassive passive) {
        profiles.put(id.toLowerCase(Locale.ROOT), new WeaponSkillProfile(s1, s2, fa, passive));
    }

    public WeaponSkillProfile getProfile(String weaponId) {
        if (weaponId == null) return new WeaponSkillProfile(CRESCENT_WAVE, METEOR_CRASH, ForbiddenArt.CATACLYSM_METEOR_BARRAGE, SignaturePassive.NONE);
        return profiles.getOrDefault(weaponId.toLowerCase(Locale.ROOT),
                new WeaponSkillProfile(CRESCENT_WAVE, METEOR_CRASH, ForbiddenArt.CATACLYSM_METEOR_BARRAGE, SignaturePassive.NONE));
    }

    public Map<String, WeaponSkillProfile> getAllProfiles() {
        return Collections.unmodifiableMap(profiles);
    }

    public void stop() {
        bleedStacks.clear();
        bleedExpiry.clear();
        starMarkedUntil.clear();
        mmoVisualCooldowns.clear();
    }

    private void sendCombatBar(Player player, String miniMsg, int holdTicks) {
        if (player == null) return;
        Component comp = mm.deserialize(miniMsg);
        ActionBarArbiter arbiter = plugin.getActionBarArbiter();
        if (arbiter != null) {
            arbiter.send(player, ActionBarArbiter.Priority.COMBAT, comp, holdTicks);
        } else {
            player.sendActionBar(comp);
        }
    }

    // --- Pure Testable Combat & Balance Helpers ---

    public static double computeCappedPvpDamage(double rawDamage, boolean ultimate) {
        double scaled = Math.max(0.0, rawDamage) * 0.65;
        return Math.min(ultimate ? MAX_PVP_ULTIMATE_DAMAGE : MAX_PVP_SKILL1_DAMAGE, scaled);
    }

    public static double computeCappedPvpForbiddenDamage(double rawDamage) {
        double scaled = Math.max(0.0, rawDamage) * 0.65;
        return Math.min(MAX_PVP_FORBIDDEN_DAMAGE, scaled);
    }

    public static int advanceBleedStacks(int current) {
        return Math.max(1, Math.min(MAX_BLEED_STACKS, current + 1));
    }

    public static Particle.DustOptions elementDust(WeaponElement el, float size) {
        Color col = switch (el) {
            case STORM -> Color.fromRGB(56, 189, 248);
            case SOLAR -> Color.fromRGB(249, 115, 22);
            case VERDANT -> Color.fromRGB(34, 197, 94);
            case VOID -> Color.fromRGB(168, 85, 247);
            case COSMIC -> Color.fromRGB(129, 140, 248);
            case CRIMSON -> Color.fromRGB(220, 38, 38);
            case FROST -> Color.fromRGB(125, 211, 252);
        };
        return new Particle.DustOptions(col, size);
    }

    private void grantMobilityGrace(Player player, long durationMs) {
        MovementSecurityListener msl = plugin.getMovementSecurityListener();
        if (msl != null && player != null) {
            msl.grantSkillMobilityGrace(player.getUniqueId(), durationMs);
        }
    }

    private boolean canHarm(LivingEntity target, Player caster, boolean visualOnly) {
        if (visualOnly || target == null || caster == null) return false;
        if (target.getUniqueId().equals(caster.getUniqueId())) return false;
        if (target.hasMetadata("NPC")) return false;
        if (target instanceof Player && !target.getWorld().getPVP()) return false;
        return true;
    }

    private void applySkillDamage(LivingEntity target, Player caster, WeaponElement el, double rawDmg, boolean ultimate, boolean visualOnly) {
        if (!canHarm(target, caster, visualOnly)) return;
        double dmg = (target instanceof Player) ? computeCappedPvpDamage(rawDmg, ultimate) : rawDmg;
        target.damage(dmg, caster);
        applyElementalStatus(el, target, ultimate);
    }

    private void applyForbiddenDamage(LivingEntity target, Player caster, WeaponElement el, double rawDmg, boolean visualOnly) {
        if (!canHarm(target, caster, visualOnly)) return;
        double dmg = (target instanceof Player) ? computeCappedPvpForbiddenDamage(rawDmg) : rawDmg;
        target.damage(dmg, caster);
        applyElementalStatus(el, target, true);
    }

    private void applyElementalStatus(WeaponElement el, LivingEntity target, boolean ultimate) {
        int dur = ultimate ? 90 : 55;
        switch (el) {
            case SOLAR, CRIMSON -> target.setFireTicks(Math.max(target.getFireTicks(), dur));
            case VERDANT -> target.addPotionEffect(new PotionEffect(PotionEffectType.POISON, dur, ultimate ? 1 : 0));
            case FROST -> target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, dur, ultimate ? 2 : 1));
            case VOID -> target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, dur, 0));
            case STORM -> target.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, target.getLocation().add(0, 1, 0), 16, 0.4, 0.5, 0.4, 0.1);
            case COSMIC -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, dur, 0));
                starMarkedUntil.put(target.getUniqueId(), System.currentTimeMillis() + 8000L);
            }
        }
    }

    // --- Passive Melee & Kill Hooks ---

    public void handleMeleePassive(Player attacker, LivingEntity target, LegendaryWeaponDef def, boolean visualOnly) {
        if (visualOnly || attacker == null || target == null || def == null) return;
        SignaturePassive passive = getProfile(def.id()).passive();
        Location hitLoc = target.getLocation().add(0, target.getHeight() * 0.55, 0);

        switch (passive) {
            case HEMORRHAGE_BLEED -> {
                long now = System.currentTimeMillis();
                int prev = now <= bleedExpiry.getOrDefault(target.getUniqueId(), 0L)
                        ? bleedStacks.getOrDefault(target.getUniqueId(), 0) : 0;
                int next = advanceBleedStacks(prev);
                bleedExpiry.put(target.getUniqueId(), now + 6000L);
                if (next >= MAX_BLEED_STACKS) {
                    bleedStacks.remove(target.getUniqueId());
                    vfx.spawnSkillProp(hitLoc, SkillVfxModel.BLOOD_SPLATTER, 1.85f, 16, Display.Billboard.CENTER);
                    vfx.spawnSkillProp(hitLoc.clone().add(0, 0.4, 0), SkillVfxModel.DEATH_MARK, 1.6f, 18, Display.Billboard.CENTER);
                    vfx.spawnParticleSphere(hitLoc, elementDust(WeaponElement.CRIMSON, 1.3f), 1.4, 24);
                    vfx.playLayeredSound(hitLoc, "apexsions:combat.soul_weaponsmash", Sound.ENTITY_PLAYER_ATTACK_CRIT, 0.9f, 0.85f);
                    applySkillDamage(target, attacker, WeaponElement.CRIMSON, 7.0, false, false);
                    sendCombatBar(attacker, "<red><bold>HEMORRHAGE BURST!</bold></red> <gray>(5/5 Stack)</gray>", 30);
                } else {
                    bleedStacks.put(target.getUniqueId(), next);
                    sendCombatBar(attacker, "<red>Bleed Stack:</red> <white>" + next + "/" + MAX_BLEED_STACKS + "</white>", 25);
                }
            }
            case STARMARKED_EXPLOSION -> {
                starMarkedUntil.put(target.getUniqueId(), System.currentTimeMillis() + 8000L);
                if (plugin.getCombatHudService() != null) {
                    plugin.getCombatHudService().showCombatStatus(attacker, "<light_purple>✦ Star-Marked!</light_purple>");
                }
            }
            case CHAIN_LIGHTNING -> {
                if (ThreadLocalRandom.current().nextInt(3) == 0) {
                    int chained = 0;
                    for (Entity e : target.getWorld().getNearbyEntities(target.getLocation(), 4.5, 3.0, 4.5)) {
                        if (chained >= 2) break;
                        if (e instanceof LivingEntity other && !other.getUniqueId().equals(target.getUniqueId())
                                && canHarm(other, attacker, false)) {
                            Location oLoc = other.getLocation().add(0, 1.0, 0);
                            vfx.spawnBillboardVfx(oLoc, VfxModel.LIGHTNING_BURST, 1.25f, 10, Display.Billboard.CENTER);
                            vfx.spawnParticleRing(oLoc, elementDust(WeaponElement.STORM, 1.1f), 0.9, 12);
                            other.damage(3.5, attacker);
                            chained++;
                        }
                    }
                }
            }
            default -> {}
        }
    }

    public void handleKillPassive(Player killer, LivingEntity victim, LegendaryWeaponDef def) {
        if (killer == null || victim == null || def == null) return;
        bleedStacks.remove(victim.getUniqueId());
        bleedExpiry.remove(victim.getUniqueId());
        Long marked = starMarkedUntil.remove(victim.getUniqueId());
        if (marked != null && System.currentTimeMillis() <= marked) {
            Location loc = victim.getLocation().add(0, 1.0, 0);
            vfx.spawnSkillProp(loc, SkillVfxModel.EXPLOSION_COSMIC, 2.0f, 18, Display.Billboard.CENTER);
            vfx.spawnParticleSphere(loc, elementDust(WeaponElement.COSMIC, 1.4f), 2.2, 28);
            vfx.playLayeredSound(loc, "apexsions:combat.abyssion_splash_big", Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.2f);
            for (Entity e : loc.getWorld().getNearbyEntities(loc, 3.8, 3.0, 3.8)) {
                if (e instanceof LivingEntity nearby && !nearby.getUniqueId().equals(victim.getUniqueId())) {
                    applySkillDamage(nearby, killer, WeaponElement.COSMIC, 6.0, false, false);
                }
            }
        }
    }

    // --- Active Skill 1, Skill 2 & Forbidden Art Dispatcher ---

    public void castSkill(Player caster, LegendaryWeaponDef def, boolean ultimate, boolean visualOnly) {
        if (caster == null || def == null || !plugin.isEnabled()) return;
        WeaponSkillProfile profile = getProfile(def.id());
        WeaponSkillArchetype archetype = ultimate ? profile.skill2() : profile.skill1();
        String skillName = ultimate ? def.skill2Name() : def.skill1Name();
        double rawDmg = ultimate ? (12.5 + def.bonusDamage() * 2.0) : (7.5 + def.bonusDamage() * 1.3);

        switch (archetype) {
            case CRESCENT_WAVE -> execCrescentWave(caster, def, rawDmg, ultimate, visualOnly);
            case SHADOW_DASH -> execShadowDash(caster, def, rawDmg, ultimate, visualOnly);
            case SKY_SWORD_RAIN -> execSkySwordRain(caster, def, rawDmg, ultimate, visualOnly);
            case METEOR_CRASH -> execMeteorCrash(caster, def, rawDmg, ultimate, visualOnly);
            case BLACK_HOLE -> execBlackHole(caster, def, rawDmg, ultimate, visualOnly);
            case SEISMIC_LEAP -> execSeismicLeap(caster, def, rawDmg, ultimate, visualOnly);
            case PILLAR_DOMAIN -> execPillarDomain(caster, def, rawDmg, ultimate, visualOnly);
            case WHIRLWIND_BURST -> execWhirlwindBurst(caster, def, rawDmg, ultimate, visualOnly);
            case ARCANE_VOLLEY -> execArcaneVolley(caster, def, rawDmg, ultimate, visualOnly);
            case TIDAL_WAVE -> execTidalWave(caster, def, rawDmg, ultimate, visualOnly);
            case PIERCE_IMPALE -> execPierceImpale(caster, def, rawDmg, ultimate, visualOnly);
            case CHAIN_PULL -> execChainPull(caster, def, rawDmg, ultimate, visualOnly);
            case COSMETIC_PULSE -> {
                Location l = caster.getLocation().add(0, 1.1, 0);
                vfx.spawnBillboardVfx(l, VfxModel.SPARKLE_BURST, 1.4f, 16, Display.Billboard.CENTER);
                vfx.spawnParticleRing(l, elementDust(def.element(), 1.0f), 1.4, 16);
                vfx.playLayeredSound(l, "apexsions:ui.rank_up", Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 1.25f);
            }
        }

        if (visualOnly) {
            sendCombatBar(caster, "<aqua>[Preview Lobby]</aqua> <gold><bold>" + skillName + "</bold></gold> <gray>(0 DMG)</gray>", 35);
        } else if (ultimate) {
            sendCombatBar(caster, "<gold><bold>SKILL 2:</bold></gold> <white>" + skillName + "</white>", 35);
        } else {
            sendCombatBar(caster, "<#f5c542>" + skillName + "</#f5c542> <gray>diaktifkan!</gray>", 30);
        }
    }

    public void execForbiddenArt(Player caster, LegendaryWeaponDef def, boolean visualOnly) {
        if (caster == null || def == null || vfx == null || !plugin.isEnabled()) return;
        ForbiddenArt art = getProfile(def.id()).forbiddenArt();
        if (art == ForbiddenArt.NONE) {
            castSkill(caster, def, true, visualOnly);
            return;
        }
        WeaponElement el = def.element();
        Particle.DustOptions dust = elementDust(el, 1.5f);
        double rawDmg = 18.0 + def.bonusDamage() * 2.4;
        Vector rawFwd = caster.getEyeLocation().getDirection().setY(0);
        Vector fwd = (rawFwd.lengthSquared() < 0.01 ? new Vector(0, 0, 1) : rawFwd).normalize();
        Location front = caster.getLocation().add(fwd.clone().multiply(4.6));

        grantMobilityGrace(caster, 4500L);

        switch (art) {
            case JUDGMENT_CUT_END -> {
                vfx.playAnimatedRuneCircle(front, el, dust, 2.8f, 4.5, 36);
                vfx.playLayeredSound(front, "apexsions:combat.abyssion_slash", Sound.ENTITY_WITHER_SPAWN, 0.85f, 1.35f);
                vfx.spawnAnimeCutBarrage(front, el, 4.4, 12, 22, () -> {
                    vfx.playAnimatedCrossSlash(caster, el, 2.15f);
                    vfx.spawnGroundShatter(front, el.shatter, 1.8f, 34);
                    vfx.playLayeredSound(front, "apexsions:combat.judgement_smash", Sound.ENTITY_WARDEN_SONIC_BOOM, 1.0f, 0.95f);
                    for (Entity e : front.getWorld().getNearbyEntities(front, 5.2, 3.8, 5.2)) {
                        if (e instanceof LivingEntity t) applyForbiddenDamage(t, caster, el, rawDmg, visualOnly);
                    }
                });
            }
            case CELESTIAL_ORBITAL_SANCTUM -> {
                Location center = caster.getLocation().clone();
                vfx.playAnimatedRuneCircle(center, el, dust, 3.0f, 4.8, 42);
                vfx.playLayeredSound(center, "apexsions:combat.judgement_leap", Sound.BLOCK_BEACON_ACTIVATE, 0.95f, 1.25f);
                var swordProp = AnimatedVfxSet.createShardItem(AnimatedVfxSet.judgementSwordFrames(el)[0]);
                vfx.spawnOrbitingPropRing(center, swordProp, dust, 8, 2.9, 1.15f, 28, release -> {
                    vfx.spawnParticleRing(release, dust, 1.5, 14);
                    vfx.spawnSkillProp(release, SkillVfxModel.RADIANT_BURST, 1.9f, 12, Display.Billboard.CENTER);
                    vfx.playLayeredSound(release, "apexsions:combat.warrior_pierce", Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.65f, 1.2f);
                    for (Entity e : release.getWorld().getNearbyEntities(release, 3.2, 3.0, 3.2)) {
                        if (e instanceof LivingEntity t) applyForbiddenDamage(t, caster, el, rawDmg * 0.45, visualOnly);
                    }
                });
            }
            case CATACLYSM_METEOR_BARRAGE -> {
                vfx.playAnimatedRuneCircle(front, el, dust, 3.3f, 5.4, 48);
                vfx.playLayeredSound(front, "apexsions:combat.rampage", Sound.ENTITY_BLAZE_SHOOT, 1.0f, 0.7f);
                double[][] drops = {{0, 0, -4, -3}, {2.8, -1.8, -3, 2.5}, {-2.6, 2.1, 3, -3.5}, {1.6, 3.0, -2, 3.2}, {-3.1, -1.5, 2.8, 2.4}, {0.4, -3.1, 0, 4.0}};
                SkillVfxModel meteor = (el == WeaponElement.COSMIC || el == WeaponElement.VOID) ? SkillVfxModel.METEOR_COSMIC : SkillVfxModel.METEOR_FIRE;
                SkillVfxModel boom = (el == WeaponElement.CRIMSON) ? SkillVfxModel.EXPLOSION_CRIMSON
                        : (el == WeaponElement.COSMIC || el == WeaponElement.VOID ? SkillVfxModel.EXPLOSION_COSMIC : SkillVfxModel.EXPLOSION_SOLAR);
                for (int i = 0; i < drops.length; i++) {
                    final int idx = i;
                    Location land = front.clone().add(drops[i][0], 0.0, drops[i][1]);
                    vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        if (!plugin.isEnabled()) return;
                        vfx.spawnFallingSkyProp(land, meteor, dust, el.particle, 14.0, drops[idx][2], drops[idx][3], 11, 2.0f, true, () -> {
                            vfx.spawnSkillProp(land.clone().add(0, 1.5, 0), boom, 2.9f, 20, Display.Billboard.CENTER);
                            vfx.spawnGroundShatter(land, el.shatter, 1.7f, 34);
                            vfx.playLayeredSound(land, "apexsions:combat.soul_weaponsmash", Sound.ENTITY_GENERIC_EXPLODE, 0.95f, 0.8f + idx * 0.06f);
                            for (Entity e : land.getWorld().getNearbyEntities(land, 4.2, 3.4, 4.2)) {
                                if (e instanceof LivingEntity t) applyForbiddenDamage(t, caster, el, rawDmg * 0.48, visualOnly);
                            }
                        });
                    }, 2L + idx * 4L));
                }
            }
            case ABYSSAL_TIDAL_VORTEX -> {
                vfx.playAnimatedRuneCircle(front, el, dust, 3.1f, 5.2, 44);
                vfx.spawnTidalWaveSweep(caster.getLocation().add(0, 0.8, 0), fwd, el, 2.6f, 14, null);
                vfx.playLayeredSound(front, "apexsions:combat.abyssion_wave", Sound.ENTITY_WARDEN_SONIC_BOOM, 1.0f, 0.8f);
                vfx.spawnBlackHoleVortex(front, SkillVfxModel.VORTEX_RING, SkillVfxModel.CHARGE_RING_VIOLET, dust, 5.0, 36,
                        () -> {
                            if (visualOnly) return;
                            Location pull = front.clone().add(0, 1.1, 0);
                            for (Entity e : front.getWorld().getNearbyEntities(front, 6.8, 4.2, 6.8)) {
                                if (e instanceof LivingEntity t && canHarm(t, caster, false)) {
                                    Vector pv = pull.toVector().subtract(t.getLocation().toVector());
                                    if (pv.lengthSquared() > 0.35) t.setVelocity(pv.normalize().multiply(0.46).setY(0.12));
                                }
                            }
                        },
                        () -> {
                            vfx.playAnimatedWhirlwind(front, el, 2.5f, 2);
                            vfx.spawnGroundShatter(front, el.shatter, 1.85f, 34);
                            vfx.playLayeredSound(front, "apexsions:combat.abyssion_splash_big", Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 0.85f);
                            for (Entity e : front.getWorld().getNearbyEntities(front, 5.8, 3.8, 5.8)) {
                                if (e instanceof LivingEntity t) applyForbiddenDamage(t, caster, el, rawDmg, visualOnly);
                            }
                        });
            }
            case GAIA_SOVEREIGN_PILLAR_STORM -> {
                Location center = caster.getLocation().clone();
                vfx.playAnimatedRuneCircle(center, el, dust, 3.1f, 5.0, 44);
                vfx.playAnimatedShieldBarrier(center.clone().add(0, 1.1, 0), caster.getLocation().getYaw(), 1.45f, 28);
                vfx.spawnRisingPillarRing(center, SkillVfxModel.THORN_SPIRE, dust, 6, 3.0, 1.45f, 38);
                vfx.playLayeredSound(center, "apexsions:combat.soul_stomp", Sound.ENTITY_EVOKER_FANGS_ATTACK, 1.0f, 0.9f);
                vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (!plugin.isEnabled()) return;
                    vfx.spawnRisingPillarRing(center, SkillVfxModel.THORN_SPIRE, dust, 8, 5.0, 1.75f, 38);
                    vfx.spawnParticleRing(center.clone().add(0, 0.3, 0), dust, 5.2, 28);
                    for (Entity e : center.getWorld().getNearbyEntities(center, 6.0, 3.8, 6.0)) {
                        if (e instanceof LivingEntity t) applyForbiddenDamage(t, caster, el, rawDmg, visualOnly);
                    }
                }, 8L));
            }
            default -> {}
        }

        sendCombatBar(caster,
                visualOnly
                        ? "<aqua>[Preview Lobby]</aqua> <light_purple><bold>✦ FORBIDDEN ART</bold></light_purple> <gray>(0 DMG)</gray>"
                        : "<light_purple><bold>✦ FORBIDDEN ART:</bold></light_purple> <white>" + formatArtLabel(art) + "</white>",
                40);
    }

    private static String formatArtLabel(ForbiddenArt art) {
        return switch (art) {
            case JUDGMENT_CUT_END -> "Judgment Cut End";
            case CELESTIAL_ORBITAL_SANCTUM -> "Celestial Orbital Sanctum";
            case CATACLYSM_METEOR_BARRAGE -> "Cataclysm Meteor Barrage";
            case ABYSSAL_TIDAL_VORTEX -> "Abyssal Tidal Vortex";
            case GAIA_SOVEREIGN_PILLAR_STORM -> "Gaia Sovereign Pillar Storm";
            default -> "Ultimate";
        };
    }

    /** Backward-compatible overload delegating to {@link #playMmoSkillVisual(Player, LegendaryWeaponDef, SkillTier)}. */
    public void playMmoSkillVisual(Player caster, LegendaryWeaponDef def, boolean ultimate) {
        playMmoSkillVisual(caster, def, ultimate ? SkillTier.SECONDARY : SkillTier.PRIMARY);
    }

    /**
     * Pure visual choreography bridge invoked when MMOItems/MythicLib casts an active weapon skill.
     * Deals 0 damage, 0 knockback, and 0 caster velocity mutations so MythicMobs owns balance.
     */
    public void playMmoSkillVisual(Player caster, LegendaryWeaponDef def, SkillTier tier) {
        if (caster == null || def == null || vfx == null || !plugin.isEnabled()) return;
        long now = System.currentTimeMillis();
        Long readyAt = mmoVisualCooldowns.get(caster.getUniqueId());
        if (readyAt != null && now < readyAt) return;
        mmoVisualCooldowns.put(caster.getUniqueId(), now + 350L);

        if (tier == SkillTier.FORBIDDEN_ART) {
            execForbiddenArt(caster, def, true);
            return;
        }

        boolean ultimate = (tier == SkillTier.SECONDARY);
        WeaponSkillProfile profile = getProfile(def.id());
        WeaponSkillArchetype archetype = ultimate ? profile.skill2() : profile.skill1();
        WeaponElement el = def.element();
        Particle.DustOptions dust = elementDust(el, 1.3f);

        Vector rawFwd = caster.getEyeLocation().getDirection().setY(0);
        final Vector fwd = (rawFwd.lengthSquared() < 0.01 ? new Vector(0, 0, 1) : rawFwd).normalize();

        switch (archetype) {
            case CRESCENT_WAVE -> {
                Location start = caster.getLocation().add(0, 1.15, 0).add(fwd.clone().multiply(1.0));
                vfx.playAnimatedSlash(caster, el, false, 1.7f, 0f);
                vfx.spawnTidalWaveSweep(start, fwd, el, 1.85f, 11, null);
                vfx.playLayeredSound(start, el.impactSound, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.75f, 0.95f);
            }
            case SHADOW_DASH -> {
                vfx.playAnimatedCharge(caster, el, 1.65f);
                for (int step = 1; step <= 2; step++) {
                    vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        if (!plugin.isEnabled() || !caster.isOnline()) return;
                        vfx.playAnimatedCrossSlash(caster, el, 1.55f);
                        vfx.spawnParticleRing(caster.getLocation().add(0, 0.9, 0), dust, 1.6, 14);
                    }, step * 3L));
                }
            }
            case SKY_SWORD_RAIN -> {
                Location center = caster.getLocation().add(fwd.clone().multiply(5.0));
                vfx.playAnimatedRuneCircle(center, el, dust, 2.5f, 3.8, 30);
                double[][] offsets = {{0, 0}, {2.2, 1.1}, {-2.2, -1.1}};
                var swordItem = AnimatedVfxSet.createShardItem(AnimatedVfxSet.judgementSwordFrames(el)[0]);
                for (int i = 0; i < offsets.length; i++) {
                    final int idx = i;
                    Location spot = center.clone().add(offsets[i][0], 0.0, offsets[i][1]);
                    vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        if (!plugin.isEnabled()) return;
                        vfx.spawnFallingSkyProp(spot, SkillVfxModel.FALLING_SWORD, dust, el.particle,
                                10.5, 0.0, 0.0, 8, 1.65f, false, () -> {
                                    vfx.spawnFrameSequence(spot.clone().add(0, 1.5, 0), AnimatedVfxSet.judgementSwordFrames(el),
                                            Display.Billboard.FIXED, null, null, 1.9f, 2, 1, null);
                                    vfx.spawnParticleRing(spot.clone().add(0, 0.25, 0), dust, 2.4, 16);
                                    if (idx == 0) vfx.spawnGroundShatter(spot, el.shatter, 1.35f, 24);
                                });
                    }, 2L + idx * 4L));
                }
            }
            case METEOR_CRASH -> {
                Location center = caster.getLocation().add(fwd.clone().multiply(5.2));
                boolean cosmic = (el == WeaponElement.COSMIC || el == WeaponElement.VOID);
                SkillVfxModel meteor = cosmic ? SkillVfxModel.METEOR_COSMIC : SkillVfxModel.METEOR_FIRE;
                SkillVfxModel boom = cosmic ? SkillVfxModel.EXPLOSION_COSMIC
                        : (el == WeaponElement.CRIMSON ? SkillVfxModel.EXPLOSION_CRIMSON : SkillVfxModel.EXPLOSION_SOLAR);
                vfx.playAnimatedRuneCircle(center, el, dust, 2.7f, 4.2, 30);
                double[][] drops = {{0, 0, -3.5, -2.5}, {2.4, -1.6, -3.0, 2.2}};
                for (int i = 0; i < drops.length; i++) {
                    final int idx = i;
                    Location land = center.clone().add(drops[i][0], 0.0, drops[i][1]);
                    vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        if (!plugin.isEnabled()) return;
                        vfx.spawnFallingSkyProp(land, meteor, dust, el.particle,
                                12.0, drops[idx][2], drops[idx][3], 10, 1.7f, true, () -> {
                                    vfx.spawnSkillProp(land.clone().add(0, 1.3, 0), boom, 2.4f, 18, Display.Billboard.CENTER);
                                    vfx.spawnGroundShatter(land, el.shatter, 1.45f, 28);
                                    vfx.spawnParticleRing(land.clone().add(0, 0.25, 0), dust, 3.2, 20);
                                });
                    }, 2L + idx * 5L));
                }
            }
            case BLACK_HOLE -> {
                Location center = caster.getLocation().add(fwd.clone().multiply(4.6));
                vfx.playAnimatedRuneCircle(center, el, dust, 2.5f, 4.2, 34);
                vfx.spawnBlackHoleVortex(center, SkillVfxModel.VORTEX_RING, SkillVfxModel.CHARGE_RING_VIOLET,
                        dust, 4.0, 30, null, () -> {
                            vfx.playAnimatedWhirlwind(center, el, 2.2f, 2);
                            vfx.spawnGroundShatter(center, VfxModel.SHATTER_VOID, 1.5f, 28);
                            vfx.spawnParticleSphere(center.clone().add(0, 1.1, 0), dust, 3.4, 28);
                        });
            }
            case SEISMIC_LEAP -> {
                vfx.playAnimatedCharge(caster, el, 1.5f);
                vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (!plugin.isEnabled() || !caster.isOnline()) return;
                    Location land = caster.getLocation().clone();
                    vfx.spawnGroundShatter(land, el.shatter, ultimate ? 1.6f : 1.3f, 28);
                    vfx.playAnimatedWhirlwind(land, el, 1.9f, 1);
                    for (int ring = 1; ring <= 3; ring++) {
                        final double r = ring * 1.4;
                        vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                            if (!plugin.isEnabled()) return;
                            vfx.spawnParticleRing(land.clone().add(0, 0.22, 0), dust, r, 20);
                        }, ring * 2L));
                    }
                }, 10L));
            }
            case PILLAR_DOMAIN -> {
                Location center = ultimate ? caster.getLocation().clone() : caster.getLocation().add(fwd.clone().multiply(4.2));
                SkillVfxModel pillar = (el == WeaponElement.FROST) ? SkillVfxModel.ICE_SPIKE : SkillVfxModel.THORN_SPIRE;
                double ringR = ultimate ? 3.8 : 2.6;
                vfx.playAnimatedRuneCircle(center, el, dust, ultimate ? 2.6f : 2.0f, ringR, 30);
                vfx.spawnRisingPillarRing(center, pillar, dust, ultimate ? 8 : 6, ringR, ultimate ? 1.4f : 1.15f, 30);
            }
            case WHIRLWIND_BURST -> {
                vfx.playAnimatedWhirlwind(caster.getLocation(), el, 2.25f, 2);
                vfx.playLayeredSound(caster.getLocation(), "apexsions:combat.whirlwind", Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.85f, 1.0f);
            }
            case ARCANE_VOLLEY -> {
                Location start = caster.getEyeLocation().add(0, -0.25, 0);
                Vector baseDir = start.getDirection().normalize();
                var item = AnimatedVfxSet.createShardItem(AnimatedVfxSet.animeCutBeamCmd(el));
                for (double deg : new double[]{-16.0, 0.0, 16.0}) {
                    Vector dir = baseDir.clone().rotateAroundY(Math.toRadians(deg));
                    vfx.spawnFlyingWaveProjectile(start.clone(), dir, item, dust, el.particle, 1.15f, 1.05, 11, null);
                }
            }
            case TIDAL_WAVE -> {
                Location start = caster.getLocation().add(0, 0.85, 0).add(fwd.clone().multiply(1.0));
                vfx.spawnTidalWaveSweep(start, fwd, el, 2.25f, 12, null);
                vfx.playLayeredSound(start, "apexsions:combat.abyssion_wave", Sound.ENTITY_GENERIC_SPLASH, 0.9f, 0.95f);
            }
            case PIERCE_IMPALE -> {
                vfx.playAnimatedPierce(caster, el, 1.95f);
                vfx.playLayeredSound(caster.getLocation(), "apexsions:combat.warrior_pierce", Sound.ITEM_TRIDENT_THROW, 0.9f, 1.1f);
            }
            case CHAIN_PULL -> {
                Location loc = caster.getEyeLocation().add(fwd.clone().multiply(2.4));
                loc.setYaw(caster.getLocation().getYaw());
                vfx.spawnFrameSequence(loc, AnimatedVfxSet.chainHookFrames(), Display.Billboard.FIXED,
                        null, null, 1.9f, 2, 1, null);
                vfx.playLayeredSound(loc, "apexsions:combat.chain", Sound.ITEM_CROSSBOW_SHOOT, 0.9f, 0.9f);
            }
            case COSMETIC_PULSE -> {
                Location l = caster.getLocation().add(0, 1.1, 0);
                vfx.spawnBillboardVfx(l, VfxModel.SPARKLE_BURST, 1.3f, 14, Display.Billboard.CENTER);
                vfx.spawnParticleRing(l, elementDust(el, 1.0f), 1.3, 14);
            }
        }
    }

    public void handleBowArrowImpact(Player shooter, Location impactLoc, LegendaryWeaponDef def, boolean ultimate, boolean visualOnly) {
        if (shooter == null || impactLoc == null || impactLoc.getWorld() == null || def == null || !plugin.isEnabled()) return;
        WeaponElement el = def.element();
        double rawDmg = ultimate ? (11.5 + def.bonusDamage() * 1.8) : (6.5 + def.bonusDamage() * 1.2);
        Particle.DustOptions dust = elementDust(el, 1.3f);

        if (ultimate && "galaxy_bow".equals(def.id())) {
            castMeteorsAt(shooter, impactLoc, def, rawDmg, visualOnly);
        } else if (ultimate && "earth_bow".equals(def.id())) {
            vfx.spawnSkillProp(impactLoc.clone().add(0, 0.25, 0), SkillVfxModel.THORN_SPIRE, 2.35f, 24, Display.Billboard.FIXED);
            vfx.spawnBillboardVfx(impactLoc.clone().add(0, 1.0, 0), VfxModel.SPELL_THORNS, 2.1f, 20, Display.Billboard.CENTER);
            vfx.spawnParticleRing(impactLoc.clone().add(0, 0.25, 0), dust, 3.4, 28);
            vfx.playLayeredSound(impactLoc, el.impactSound, Sound.BLOCK_ROOTED_DIRT_BREAK, 0.95f, 0.9f);
            for (Entity e : impactLoc.getWorld().getNearbyEntities(impactLoc, 4.0, 3.0, 4.0)) {
                if (e instanceof LivingEntity t) applySkillDamage(t, shooter, el, rawDmg, true, visualOnly);
            }
        } else if (ultimate) {
            castSkySwordsAt(shooter, impactLoc, def, rawDmg, visualOnly);
        } else {
            vfx.spawnBillboardVfx(impactLoc.clone().add(0, 1.1, 0), el.skill1Vfx, 1.85f, 16, Display.Billboard.CENTER);
            vfx.spawnParticleRing(impactLoc.clone().add(0, 0.2, 0), dust, 2.4, 20);
            vfx.playLayeredSound(impactLoc, el.impactSound,
                    el == WeaponElement.STORM ? Sound.ENTITY_LIGHTNING_BOLT_THUNDER : Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.85f, 1.1f);
            for (Entity e : impactLoc.getWorld().getNearbyEntities(impactLoc, 3.0, 2.8, 3.0)) {
                if (e instanceof LivingEntity t) applySkillDamage(t, shooter, el, rawDmg, false, visualOnly);
            }
        }
    }

    // =========================================================================
    // 12 CHOREOGRAPHED SKILL IMPLEMENTATIONS (MULTI-FRAME 3D + BEDROCK RGB)
    // =========================================================================

    private void execCrescentWave(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        WeaponElement el = def.element();
        Vector rawDir = caster.getEyeLocation().getDirection().setY(0);
        final Vector dir = (rawDir.lengthSquared() < 0.01 ? caster.getLocation().getDirection() : rawDir).normalize();
        Location start = caster.getLocation().add(0, 1.15, 0).add(dir.clone().multiply(1.0));

        vfx.playAnimatedSlash(caster, el, false, 1.85f, 0f);
        vfx.playLayeredSound(start, el.impactSound, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.95f, 0.9f);

        Set<UUID> hitOnce = new HashSet<>();
        vfx.spawnTidalWaveSweep(start, dir, el, 2.1f, 14, loc -> {
            for (Entity e : loc.getWorld().getNearbyEntities(loc, 2.1, 2.0, 2.1)) {
                if (e instanceof LivingEntity target && hitOnce.add(target.getUniqueId())) {
                    applySkillDamage(target, caster, el, rawDmg, ultimate, visualOnly);
                    if (!visualOnly && canHarm(target, caster, false)) {
                        target.setVelocity(target.getVelocity().add(dir.clone().multiply(0.45).setY(0.18)));
                    }
                    vfx.spawnBillboardVfx(target.getLocation().add(0, 1.0, 0), el.hitImpact, 1.5f, 10, Display.Billboard.CENTER);
                }
            }
        });
    }

    private void execTidalWave(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        WeaponElement el = def.element();
        Vector rawDir = caster.getEyeLocation().getDirection().setY(0);
        final Vector dir = (rawDir.lengthSquared() < 0.01 ? new Vector(0, 0, 1) : rawDir).normalize();
        Location start = caster.getLocation().add(0, 0.85, 0).add(dir.clone().multiply(1.0));

        vfx.playLayeredSound(start, "apexsions:combat.abyssion_wave", Sound.ENTITY_GENERIC_SPLASH, 1.0f, 0.9f);
        Set<UUID> hitOnce = new HashSet<>();
        vfx.spawnTidalWaveSweep(start, dir, el, ultimate ? 2.8f : 2.3f, 15, loc -> {
            for (Entity e : loc.getWorld().getNearbyEntities(loc, 2.4, 2.3, 2.4)) {
                if (e instanceof LivingEntity target && hitOnce.add(target.getUniqueId())) {
                    applySkillDamage(target, caster, el, rawDmg, ultimate, visualOnly);
                    if (!visualOnly && canHarm(target, caster, false)) {
                        target.setVelocity(dir.clone().multiply(0.75).setY(0.32));
                    }
                }
            }
        });
    }

    private void execPierceImpale(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        WeaponElement el = def.element();
        Location eye = caster.getEyeLocation();
        Vector dir = eye.getDirection().normalize();

        vfx.playAnimatedPierce(caster, el, ultimate ? 2.3f : 1.95f);
        vfx.playLayeredSound(eye, "apexsions:combat.warrior_pierce", Sound.ITEM_TRIDENT_THROW, 0.95f, 1.05f);

        Set<UUID> hitOnce = new HashSet<>();
        for (int dist = 1; dist <= 6; dist++) {
            Location probe = eye.clone().add(dir.clone().multiply(dist * 1.1));
            for (Entity e : probe.getWorld().getNearbyEntities(probe, 1.7, 1.7, 1.7)) {
                if (e instanceof LivingEntity target && hitOnce.add(target.getUniqueId())) {
                    applySkillDamage(target, caster, el, rawDmg, ultimate, visualOnly);
                    vfx.spawnBillboardVfx(target.getLocation().add(0, 1.0, 0), el.critImpact, 1.55f, 10, Display.Billboard.CENTER);
                }
            }
        }
    }

    private void execChainPull(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        WeaponElement el = def.element();
        Location eye = caster.getEyeLocation();
        Vector fwd = eye.getDirection().setY(0);
        if (fwd.lengthSquared() < 0.01) fwd = new Vector(0, 0, 1);
        fwd.normalize();

        Location mid = eye.clone().add(fwd.clone().multiply(3.0));
        mid.setYaw(eye.getYaw());
        vfx.spawnFrameSequence(mid, AnimatedVfxSet.chainHookFrames(), Display.Billboard.FIXED, null, null, 2.0f, 2, 1, null);
        vfx.playLayeredSound(mid, "apexsions:combat.chain", Sound.ITEM_CROSSBOW_SHOOT, 0.95f, 0.95f);

        Location pullTarget = caster.getLocation().add(fwd.clone().multiply(1.8)).add(0, 0.5, 0);
        vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!plugin.isEnabled() || !caster.isOnline()) return;
            for (Entity e : caster.getWorld().getNearbyEntities(mid, 4.5, 3.0, 4.5)) {
                if (e instanceof LivingEntity target && canHarm(target, caster, visualOnly)) {
                    Vector pv = pullTarget.toVector().subtract(target.getLocation().toVector());
                    if (pv.lengthSquared() > 0.2) target.setVelocity(pv.normalize().multiply(0.85).setY(0.26));
                    applySkillDamage(target, caster, el, rawDmg * 0.75, ultimate, visualOnly);
                    vfx.playLayeredSound(target.getLocation(), "apexsions:combat.chain_hit", Sound.ENTITY_PLAYER_ATTACK_STRONG, 0.85f, 1.1f);
                }
            }
        }, 4L));
    }

    private void execShadowDash(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        WeaponElement el = def.element();
        Location origin = caster.getLocation().clone();
        Vector dir = caster.getEyeLocation().getDirection().setY(0);
        if (dir.lengthSquared() < 0.01) dir = origin.getDirection().setY(0);
        dir.normalize();
        Particle.DustOptions dust = elementDust(el, 1.25f);

        grantMobilityGrace(caster, 3000L);
        vfx.playAnimatedCharge(caster, el, 1.75f);
        vfx.playLayeredSound(origin, "apexsions:combat.abyssion_dash", Sound.ENTITY_ENDERMAN_TELEPORT, 0.95f, 1.15f);
        caster.setVelocity(dir.clone().multiply(1.45).setY(0.24));

        Set<UUID> hitOnce = new HashSet<>();
        for (int step = 1; step <= 3; step++) {
            vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!plugin.isEnabled() || !caster.isOnline()) return;
                Location cur = caster.getLocation();
                vfx.playAnimatedCrossSlash(caster, el, 1.75f);
                vfx.spawnParticleRing(cur.clone().add(0, 1.0, 0), dust, 1.8, 16);
                for (Entity e : cur.getWorld().getNearbyEntities(cur, 2.6, 2.4, 2.6)) {
                    if (e instanceof LivingEntity target && hitOnce.add(target.getUniqueId())) {
                        applySkillDamage(target, caster, el, rawDmg, ultimate, visualOnly);
                        vfx.spawnSkillProp(target.getLocation().add(0, 1.1, 0), SkillVfxModel.DEATH_MARK, 1.55f, 14, Display.Billboard.CENTER);
                    }
                }
            }, step * 3L));
        }
    }

    private void execSkySwordRain(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        Location targetCenter = caster.getLocation().add(caster.getLocation().getDirection().setY(0).normalize().multiply(5.0));
        castSkySwordsAt(caster, targetCenter, def, rawDmg, visualOnly);
    }

    private void castSkySwordsAt(Player caster, Location center, LegendaryWeaponDef def, double rawDmg, boolean visualOnly) {
        WeaponElement el = def.element();
        Particle.DustOptions dust = elementDust(el, 1.35f);
        vfx.playAnimatedRuneCircle(center, el, dust, 2.8f, 4.4, 34);
        vfx.playLayeredSound(center, el.ultimateSound, Sound.BLOCK_BEACON_ACTIVATE, 0.9f, 1.25f);

        double[][] offsets = {{0, 0}, {2.4, 1.2}, {-2.4, -1.2}, {1.2, -2.5}, {-1.5, 2.3}};
        for (int i = 0; i < offsets.length; i++) {
            final int idx = i;
            Location dropSpot = center.clone().add(offsets[i][0], 0.0, offsets[i][1]);
            vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!plugin.isEnabled()) return;
                vfx.spawnFallingSkyProp(dropSpot, SkillVfxModel.FALLING_SWORD, dust, el.particle,
                        11.5, 0.0, 0.0, 9, 1.75f, false, () -> {
                            vfx.spawnFrameSequence(dropSpot.clone().add(0, 1.6, 0), AnimatedVfxSet.judgementSwordFrames(el),
                                    Display.Billboard.FIXED, null, null, 2.1f, 2, 1, null);
                            vfx.spawnParticleRing(dropSpot.clone().add(0, 0.25, 0), dust, 2.6, 18);
                            if (idx == 0) vfx.spawnGroundShatter(dropSpot, el.shatter, 1.55f, 28);
                            vfx.playLayeredSound(dropSpot, el.impactSound, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.85f, 1.0f + idx * 0.08f);
                            for (Entity e : dropSpot.getWorld().getNearbyEntities(dropSpot, 3.0, 3.2, 3.0)) {
                                if (e instanceof LivingEntity t) applySkillDamage(t, caster, el, rawDmg * 0.45, true, visualOnly);
                            }
                        });
            }, 3L + idx * 4L));
        }
    }

    private void execMeteorCrash(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        Location center = caster.getLocation().add(caster.getLocation().getDirection().setY(0).normalize().multiply(5.2));
        castMeteorsAt(caster, center, def, rawDmg, visualOnly);
    }

    private void castMeteorsAt(Player caster, Location center, LegendaryWeaponDef def, double rawDmg, boolean visualOnly) {
        WeaponElement el = def.element();
        boolean cosmic = (el == WeaponElement.COSMIC || el == WeaponElement.VOID);
        Particle.DustOptions dust = elementDust(el, 1.45f);
        SkillVfxModel meteor = cosmic ? SkillVfxModel.METEOR_COSMIC : SkillVfxModel.METEOR_FIRE;
        SkillVfxModel boom = cosmic ? SkillVfxModel.EXPLOSION_COSMIC
                : (el == WeaponElement.CRIMSON ? SkillVfxModel.EXPLOSION_CRIMSON : SkillVfxModel.EXPLOSION_SOLAR);

        vfx.playAnimatedRuneCircle(center, el, dust, 3.0f, 4.8, 36);
        vfx.playLayeredSound(center, el.ultimateSound, Sound.ENTITY_BLAZE_SHOOT, 1.0f, 0.7f);

        double[][] drops = {{0, 0, -4.0, -3.0}, {2.8, -1.8, -3.5, 2.5}, {-2.6, 2.1, 3.0, -3.5}};
        for (int i = 0; i < drops.length; i++) {
            final int idx = i;
            Location land = center.clone().add(drops[i][0], 0.0, drops[i][1]);
            vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!plugin.isEnabled()) return;
                vfx.spawnFallingSkyProp(land, meteor, dust, el.particle,
                        13.0, drops[idx][2], drops[idx][3], 12, 1.85f, true, () -> {
                            vfx.spawnSkillProp(land.clone().add(0, 1.4, 0), boom, 2.8f, 22, Display.Billboard.CENTER);
                            vfx.spawnGroundShatter(land, el.shatter, 1.65f, 34);
                            land.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, land.clone().add(0, 0.6, 0), 1, 0, 0, 0, 0);
                            vfx.spawnParticleRing(land.clone().add(0, 0.25, 0), dust, 3.8, 24);
                            vfx.playLayeredSound(land, "apexsions:combat.soul_weaponsmash", Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 0.85f + idx * 0.08f);
                            for (Entity e : land.getWorld().getNearbyEntities(land, 4.4, 3.4, 4.4)) {
                                if (e instanceof LivingEntity t) {
                                    applySkillDamage(t, caster, el, rawDmg * 0.55, true, visualOnly);
                                    if (!visualOnly && canHarm(t, caster, false)) {
                                        Vector launch = t.getLocation().toVector().subtract(land.toVector()).normalize().multiply(0.55).setY(0.42);
                                        t.setVelocity(launch);
                                    }
                                }
                            }
                        });
            }, 2L + idx * 6L));
        }
    }

    private void execBlackHole(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        WeaponElement el = def.element();
        Location center = caster.getLocation().add(caster.getLocation().getDirection().setY(0).normalize().multiply(4.8));
        Particle.DustOptions dust = elementDust(el, 1.4f);

        vfx.playAnimatedRuneCircle(center, el, dust, 2.8f, 4.8, 40);
        vfx.playLayeredSound(center, "apexsions:combat.soul_skill", Sound.BLOCK_END_PORTAL_SPAWN, 0.85f, 1.2f);

        vfx.spawnBlackHoleVortex(center, SkillVfxModel.VORTEX_RING, SkillVfxModel.CHARGE_RING_VIOLET,
                dust, 4.5, 36,
                () -> {
                    if (visualOnly) return;
                    Location pullPoint = center.clone().add(0, 1.1, 0);
                    for (Entity e : center.getWorld().getNearbyEntities(center, 6.2, 4.0, 6.2)) {
                        if (e instanceof LivingEntity t && canHarm(t, caster, false)) {
                            Vector pull = pullPoint.toVector().subtract(t.getLocation().toVector());
                            if (pull.lengthSquared() > 0.35) t.setVelocity(pull.normalize().multiply(0.42).setY(0.10));
                        }
                    }
                },
                () -> {
                    vfx.playAnimatedWhirlwind(center, el, 2.4f, 2);
                    vfx.spawnSkillProp(center.clone().add(0, 1.3, 0), SkillVfxModel.EXPLOSION_COSMIC, 3.0f, 22, Display.Billboard.CENTER);
                    vfx.spawnGroundShatter(center, VfxModel.SHATTER_VOID, 1.7f, 34);
                    vfx.spawnParticleSphere(center.clone().add(0, 1.2, 0), dust, 3.8, 36);
                    vfx.playLayeredSound(center, "apexsions:combat.abyssion_splash_big", Sound.ENTITY_WARDEN_SONIC_BOOM, 0.95f, 0.85f);
                    for (Entity e : center.getWorld().getNearbyEntities(center, 5.4, 3.8, 5.4)) {
                        if (e instanceof LivingEntity t) {
                            applySkillDamage(t, caster, el, rawDmg, true, visualOnly);
                            if (!visualOnly && ("gluttony_fang".equals(def.id()) || "ravenous_evo".equals(def.id())) && canHarm(t, caster, false)) {
                                caster.setHealth(Math.min(caster.getMaxHealth(), caster.getHealth() + 2.5));
                            }
                        }
                    }
                });
    }

    private void execSeismicLeap(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        WeaponElement el = def.element();
        Particle.DustOptions dust = elementDust(el, 1.4f);

        grantMobilityGrace(caster, 3800L);
        vfx.playAnimatedCharge(caster, el, 1.65f);
        vfx.playLayeredSound(caster.getLocation(), "apexsions:combat.judgement_leap", Sound.ENTITY_ENDER_DRAGON_FLAP, 0.9f, 1.15f);
        Vector fwd = caster.getLocation().getDirection().setY(0).normalize();
        caster.setVelocity(fwd.clone().multiply(0.55).setY(ultimate ? 0.95 : 0.72));

        vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!plugin.isEnabled() || !caster.isOnline()) return;
            grantMobilityGrace(caster, 2500L);
            caster.setVelocity(fwd.clone().multiply(0.35).setY(-1.55));
        }, 10L));

        vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!plugin.isEnabled() || !caster.isOnline()) return;
            caster.setFallDistance(0f);
            Location land = caster.getLocation().clone();
            vfx.spawnGroundShatter(land, el.shatter, ultimate ? 1.85f : 1.45f, 34);
            vfx.playAnimatedWhirlwind(land, el, 2.2f, 1);
            land.getWorld().spawnParticle(Particle.EXPLOSION, land.clone().add(0, 0.4, 0), 3, 0.6, 0.2, 0.6, 0);
            vfx.playLayeredSound(land, "apexsions:combat.soul_stomp", Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 0.9f);

            double radius = ultimate ? 5.6 : 4.2;
            for (Entity e : land.getWorld().getNearbyEntities(land, radius, 3.2, radius)) {
                if (e instanceof LivingEntity t) {
                    applySkillDamage(t, caster, el, rawDmg, ultimate, visualOnly);
                    if (!visualOnly && canHarm(t, caster, false)) {
                        Vector kb = t.getLocation().toVector().subtract(land.toVector()).normalize().multiply(0.75).setY(0.48);
                        t.setVelocity(kb);
                    }
                }
            }
            for (int ring = 1; ring <= 4; ring++) {
                final double r = ring * 1.4;
                vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (!plugin.isEnabled()) return;
                    vfx.spawnParticleRing(land.clone().add(0, 0.22, 0), dust, r, 24);
                }, ring * 2L));
            }
        }, 15L));
    }

    private void execPillarDomain(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        WeaponElement el = def.element();
        Location center = ultimate ? caster.getLocation().clone()
                : caster.getLocation().add(caster.getLocation().getDirection().setY(0).normalize().multiply(4.2));
        Particle.DustOptions dust = elementDust(el, 1.35f);
        boolean isFrost = (el == WeaponElement.FROST);
        SkillVfxModel pillar = isFrost ? SkillVfxModel.ICE_SPIKE : SkillVfxModel.THORN_SPIRE;

        double ringR = ultimate ? 4.2 : 2.8;
        vfx.playAnimatedRuneCircle(center, el, dust, ultimate ? 2.9f : 2.1f, ringR, 36);
        vfx.spawnRisingPillarRing(center, pillar, dust, ultimate ? 8 : 6, ringR, ultimate ? 1.55f : 1.25f, 36);
        vfx.playLayeredSound(center, el.ultimateSound, isFrost ? Sound.BLOCK_GLASS_BREAK : Sound.ENTITY_EVOKER_FANGS_ATTACK, 0.95f, 1.0f);

        if (!visualOnly && el == WeaponElement.VERDANT && ultimate) {
            caster.setHealth(Math.min(caster.getMaxHealth(), caster.getHealth() + 6.0));
            caster.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1, false, false));
            vfx.spawnBillboardVfx(caster.getLocation().add(0, 1.2, 0), VfxModel.SPELL_HEAL, 2.1f, 24, Display.Billboard.CENTER);
        }

        for (Entity e : center.getWorld().getNearbyEntities(center, ringR + 1.2, 3.4, ringR + 1.2)) {
            if (e instanceof LivingEntity t) {
                if (!visualOnly && el == WeaponElement.VERDANT && ultimate && t instanceof Player ally
                        && !ally.getUniqueId().equals(caster.getUniqueId()) && !center.getWorld().getPVP()) {
                    ally.setHealth(Math.min(ally.getMaxHealth(), ally.getHealth() + 4.0));
                    continue;
                }
                applySkillDamage(t, caster, el, rawDmg, ultimate, visualOnly);
                if (!visualOnly && canHarm(t, caster, false)) {
                    t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ultimate ? 80 : 50, 3));
                }
            }
        }
    }

    private void execWhirlwindBurst(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        WeaponElement el = def.element();
        boolean isGreed = "avarice_greed".equals(def.id());
        boolean isCrimson = (el == WeaponElement.CRIMSON);

        vfx.playAnimatedWhirlwind(caster.getLocation(), el, 2.35f, 2);
        vfx.playLayeredSound(caster.getLocation(), "apexsions:combat.whirlwind", Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.95f, 0.95f);

        for (int sweep = 0; sweep < 3; sweep++) {
            final int sw = sweep;
            vfx.trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!plugin.isEnabled() || !caster.isOnline()) return;
                Location c = caster.getLocation().clone();
                if (sw == 1 && isCrimson) {
                    vfx.spawnSkillProp(c.clone().add(0, 1.1, 0), SkillVfxModel.BLOOD_SPLATTER, 2.2f, 16, Display.Billboard.CENTER);
                } else if (sw == 1 && isGreed) {
                    vfx.spawnBillboardVfx(c.clone().add(0, 1.2, 0), VfxModel.COIN_BURST, 2.2f, 18, Display.Billboard.CENTER);
                }
                for (Entity e : c.getWorld().getNearbyEntities(c, 3.8, 2.6, 3.8)) {
                    if (e instanceof LivingEntity t) {
                        applySkillDamage(t, caster, el, rawDmg * 0.42, ultimate, visualOnly);
                        if (!visualOnly && isCrimson && canHarm(t, caster, false)) {
                            handleMeleePassive(caster, t, def, false);
                        } else if (!visualOnly && ("gluttony_fang".equals(def.id()) || "ravenous_evo".equals(def.id())) && canHarm(t, caster, false)) {
                            caster.setHealth(Math.min(caster.getMaxHealth(), caster.getHealth() + 1.5));
                        }
                    }
                }
            }, sw * 4L));
        }
    }

    private void execArcaneVolley(Player caster, LegendaryWeaponDef def, double rawDmg, boolean ultimate, boolean visualOnly) {
        WeaponElement el = def.element();
        Location start = caster.getEyeLocation().add(0, -0.25, 0);
        Vector baseDir = start.getDirection().normalize();
        Particle.DustOptions dust = elementDust(el, 1.2f);

        vfx.playLayeredSound(start, el.impactSound, Sound.ENTITY_EVOKER_CAST_SPELL, 0.9f, 1.25f);
        var item = AnimatedVfxSet.createShardItem(AnimatedVfxSet.animeCutBeamCmd(el));
        for (double deg : new double[]{-16.0, 0.0, 16.0}) {
            Vector dir = baseDir.clone().rotateAroundY(Math.toRadians(deg));
            Set<UUID> hit = new HashSet<>();
            vfx.spawnFlyingWaveProjectile(start.clone(), dir, item, dust, el.particle, 1.25f, 1.05, 14, loc -> {
                for (Entity e : loc.getWorld().getNearbyEntities(loc, 1.6, 1.6, 1.6)) {
                    if (e instanceof LivingEntity t && hit.add(t.getUniqueId())) {
                        applySkillDamage(t, caster, el, rawDmg * 0.65, ultimate, visualOnly);
                        vfx.spawnBillboardVfx(t.getLocation().add(0, 1.0, 0), el.hitImpact, 1.4f, 10, Display.Billboard.CENTER);
                    }
                }
            });
        }
    }
}
