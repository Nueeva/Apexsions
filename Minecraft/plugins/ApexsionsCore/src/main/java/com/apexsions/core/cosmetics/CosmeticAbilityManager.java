package com.apexsions.core.cosmetics;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.security.MovementSecurityListener;
import com.apexsions.core.vfx.SkillVfxModel;
import com.apexsions.core.vfx.VfxDisplayManager;
import com.apexsions.core.vfx.VfxModel;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * V5.2 Active 3D Wing Mobility (Mid-Air Shift Dash / Double-Jump)
 * + 3 Native Armor Skin Set Passives (inspired by MMOItems-Pack crimson/dryad/cosmic sets).
 *
 * Java & Bedrock Safe:
 * - Never modifies allowFlight (zero fly-hack anti-cheat conflict).
 * - Grants MovementSecurityListener skill mobility grace before velocity/blink bursts.
 * - Armor set passives check active CosmeticsManager ARMOR_SKIN + >=2 worn armor pieces,
 *   working identically for both Java and Bedrock players.
 * - Dual-layer VFX (Java 3D props + Bedrock native RGB particles & vanilla layered sounds).
 */
public class CosmeticAbilityManager implements Listener {

    public static final long KINGDOM_WING_COOLDOWN_MS = 8_000L;
    public static final long STANDARD_WING_COOLDOWN_MS = 10_000L;
    public static final long BLOODTHIRST_COOLDOWN_MS = 20_000L;
    public static final long EMERALD_GALE_COOLDOWN_MS = 25_000L;
    public static final long DARK_MATTER_COOLDOWN_MS = 40_000L;
    public static final long GAIA_BULWARK_COOLDOWN_MS = 28_000L;
    public static final int MAX_STACKS = 5;

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Set<UUID> airDashUsed = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> wingCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> fallSafeUntil = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> bloodthirstStacks = new ConcurrentHashMap<>();
    private final Map<UUID, Long> bloodthirstCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> emeraldGaleCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> darkMatterStacks = new ConcurrentHashMap<>();
    private final Map<UUID, Long> darkMatterCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> gaiaBulwarkCooldowns = new ConcurrentHashMap<>();

    public CosmeticAbilityManager(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    public void stop() {
        airDashUsed.clear();
        wingCooldowns.clear();
        fallSafeUntil.clear();
        bloodthirstStacks.clear();
        bloodthirstCooldowns.clear();
        emeraldGaleCooldowns.clear();
        darkMatterStacks.clear();
        darkMatterCooldowns.clear();
        gaiaBulwarkCooldowns.clear();
    }

    // --- Pure Testable Helpers ---

    public static int advanceStack(int current, int max) {
        return Math.max(1, Math.min(max, current + 1));
    }

    public static boolean isCooldownReady(long readyAtMs, long nowMs) {
        return nowMs >= readyAtMs;
    }

    public static int countEquippedArmorMaterials(org.bukkit.Material... materials) {
        if (materials == null) return 0;
        int count = 0;
        for (org.bukkit.Material mat : materials) {
            if (mat != null && CosmeticDisplayManager.isArmorMaterial(mat)) {
                count++;
            }
        }
        return count;
    }

    public static int countEquippedArmorPieces(ItemStack[] armorContents) {
        if (armorContents == null) return 0;
        org.bukkit.Material[] mats = new org.bukkit.Material[armorContents.length];
        for (int i = 0; i < armorContents.length; i++) {
            mats[i] = armorContents[i] != null ? armorContents[i].getType() : null;
        }
        return countEquippedArmorMaterials(mats);
    }

    private boolean isSafeZoneWorld(Location loc) {
        if (loc == null || loc.getWorld() == null) return true;
        String wn = loc.getWorld().getName().toLowerCase(Locale.ROOT);
        return wn.equals("lobby") || wn.equals("spawn");
    }

    private void grantMobilityGrace(Player player, long durationMs) {
        fallSafeUntil.put(player.getUniqueId(), System.currentTimeMillis() + durationMs);
        MovementSecurityListener msl = plugin.getMovementSecurityListener();
        if (msl != null) {
            msl.grantSkillMobilityGrace(player.getUniqueId(), durationMs);
        }
    }

    // =========================================================================
    // 1. MID-AIR 3D WING DASH / DOUBLE-JUMP (SHIFT IN MID-AIR)
    // =========================================================================

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMoveGroundReset(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (player.isOnGround()) {
            airDashUsed.remove(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onMidAirSneakDash(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) return;
        if (player.isOnGround() || player.isFlying() || player.isGliding()
                || player.isInWater() || player.isClimbing() || player.isInsideVehicle()) {
            return;
        }
        CosmeticsManager cm = plugin.getCosmeticsManager();
        VfxDisplayManager vfx = plugin.getVfxDisplayManager();
        if (cm == null || vfx == null) return;

        CosmeticItem wings = cm.getActiveCosmeticItem(player.getUniqueId(), CosmeticType.WINGS);
        if (wings == null || !wings.getId().startsWith("wings_")) return;

        UUID uuid = player.getUniqueId();
        if (airDashUsed.contains(uuid)) return;

        long now = System.currentTimeMillis();
        long readyAt = wingCooldowns.getOrDefault(uuid, 0L);
        if (!isCooldownReady(readyAt, now)) return;

        airDashUsed.add(uuid);
        boolean safeZone = isSafeZoneWorld(player.getLocation());
        Location loc = player.getLocation().clone();
        Vector fwd = player.getEyeLocation().getDirection().setY(0);
        if (fwd.lengthSquared() < 0.01) fwd = loc.getDirection().setY(0);
        fwd.normalize();

        switch (wings.getId()) {
            case "wings_solar_seraphim" -> {
                wingCooldowns.put(uuid, now + KINGDOM_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 3200L);
                player.setVelocity(fwd.multiply(0.45).setY(0.82));
                if (!safeZone) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 60, 0, false, false));
                }
                vfx.spawnSkillProp(loc.clone().add(0, 0.6, 0), SkillVfxModel.FIRE_WAVE, 1.9f, 14, Display.Billboard.CENTER);
                vfx.spawnBillboardVfx(loc.clone().add(0, 0.3, 0), VfxModel.FIRE_BURST, 1.7f, 14, Display.Billboard.CENTER);
                vfx.spawnParticleRing(loc.clone().add(0, 0.3, 0), new Particle.DustOptions(Color.fromRGB(249, 115, 22), 1.3f), 1.6, 18);
                vfx.playLayeredSound(loc, "littleroom_oathbreaker:flap", Sound.ENTITY_BLAZE_SHOOT, 0.85f, 1.15f);
                if (plugin.getCombatHudService() != null) plugin.getCombatHudService().showWingCooldownBar(player, "Phoenix Updraft", KINGDOM_WING_COOLDOWN_MS / 1000.0);
                else player.sendActionBar(mm.deserialize("<gold><bold>Phoenix Updraft</bold></gold> <dark_gray>·</dark_gray> <gray>Sayap Solterra</gray>"));
            }
            case "wings_storm_valkyrie" -> {
                wingCooldowns.put(uuid, now + KINGDOM_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 3200L);
                player.setVelocity(fwd.multiply(1.05).setY(0.32));
                if (!safeZone) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 50, 1, false, false));
                }
                vfx.spawnBillboardVfx(loc.clone().add(0, 0.8, 0), VfxModel.LIGHTNING_BURST, 1.8f, 12, Display.Billboard.CENTER);
                vfx.spawnSkillProp(loc.clone().add(0, 0.7, 0), SkillVfxModel.BUFF_HASTE, 1.5f, 14, Display.Billboard.CENTER);
                vfx.spawnParticleRing(loc.clone().add(0, 0.8, 0), new Particle.DustOptions(Color.fromRGB(56, 189, 248), 1.3f), 1.5, 16);
                vfx.playLayeredSound(loc, "littleroom_crownsplitter:halberd_strike", Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.75f, 1.35f);
                if (plugin.getCombatHudService() != null) plugin.getCombatHudService().showWingCooldownBar(player, "Tempest Gale Dash", KINGDOM_WING_COOLDOWN_MS / 1000.0);
                else player.sendActionBar(mm.deserialize("<aqua><bold>Tempest Gale Dash</bold></aqua> <dark_gray>·</dark_gray> <gray>Sayap Zenithar</gray>"));
            }
            case "wings_sylvamoor_verdant" -> {
                wingCooldowns.put(uuid, now + KINGDOM_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 3400L);
                player.setVelocity(fwd.multiply(0.62).setY(0.72));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 50, 0, false, false));
                if (!safeZone) {
                    player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + 2.0));
                }
                vfx.spawnBillboardVfx(loc.clone().add(0, 0.6, 0), VfxModel.SPELL_HEAL, 1.7f, 16, Display.Billboard.CENTER);
                vfx.spawnParticleRing(loc.clone().add(0, 0.4, 0), new Particle.DustOptions(Color.fromRGB(34, 197, 94), 1.3f), 1.7, 18);
                vfx.playLayeredSound(loc, "littleroom_oathbreaker:flap", Sound.ENTITY_ENDER_DRAGON_FLAP, 0.8f, 1.3f);
                if (plugin.getCombatHudService() != null) plugin.getCombatHudService().showWingCooldownBar(player, "Sylvan Breeze Vault", KINGDOM_WING_COOLDOWN_MS / 1000.0);
                else player.sendActionBar(mm.deserialize("<green><bold>Sylvan Breeze Vault</bold></green> <dark_gray>·</dark_gray> <gray>Sayap Sylvamoor</gray>"));
            }
            case "wings_abyssal_rift" -> {
                wingCooldowns.put(uuid, now + KINGDOM_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 3200L);
                Location dest = computeSafeBlinkDestination(loc, fwd, 5);
                vfx.spawnSkillProp(loc.clone().add(0, 0.9, 0), SkillVfxModel.WARP_PORTAL_VIOLET, 1.85f, 14, Display.Billboard.CENTER);
                vfx.spawnParticleRing(loc.clone().add(0, 0.9, 0), new Particle.DustOptions(Color.fromRGB(168, 85, 247), 1.3f), 1.3, 16);
                player.teleport(dest);
                player.setVelocity(fwd.multiply(0.35).setY(0.18));
                vfx.spawnSkillProp(dest.clone().add(0, 0.9, 0), SkillVfxModel.WARP_PORTAL_VIOLET, 1.85f, 14, Display.Billboard.CENTER);
                vfx.spawnParticleRing(dest.clone().add(0, 0.9, 0), new Particle.DustOptions(Color.fromRGB(56, 189, 248), 1.3f), 1.3, 16);
                vfx.playLayeredSound(dest, "littleroom_oathbreaker:ghostsword_strike", Sound.ENTITY_ENDERMAN_TELEPORT, 0.85f, 1.2f);
                if (plugin.getCombatHudService() != null) plugin.getCombatHudService().showWingCooldownBar(player, "Rift Phase Blink", KINGDOM_WING_COOLDOWN_MS / 1000.0);
                else player.sendActionBar(mm.deserialize("<light_purple><bold>Rift Phase Blink</bold></light_purple> <dark_gray>·</dark_gray> <gray>Sayap Abyssal</gray>"));
            }
            case "wings_the_earth" -> {
                wingCooldowns.put(uuid, now + KINGDOM_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 3400L);
                player.setVelocity(fwd.multiply(0.70).setY(0.76));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 50, 0, false, false));
                vfx.spawnSkillProp(loc.clone().add(0, 0.15, 0), SkillVfxModel.THORN_SPIRE, 1.75f, 16, Display.Billboard.FIXED);
                vfx.spawnBillboardVfx(loc.clone().add(0, 0.6, 0), VfxModel.SPELL_THORNS, 1.7f, 14, Display.Billboard.CENTER);
                vfx.spawnParticleRing(loc.clone().add(0, 0.4, 0), new Particle.DustOptions(Color.fromRGB(34, 197, 94), 1.35f), 1.8, 18);
                vfx.playLayeredSound(loc, "littleroom_oathbreaker:flap", Sound.BLOCK_AZALEA_LEAVES_BREAK, 0.9f, 1.15f);
                if (plugin.getCombatHudService() != null) plugin.getCombatHudService().showWingCooldownBar(player, "Terra Surge", KINGDOM_WING_COOLDOWN_MS / 1000.0);
                else player.sendActionBar(mm.deserialize("<green><bold>Terra Surge</bold></green> <dark_gray>·</dark_gray> <gray>Sayap The Earth</gray>"));
            }
            case "wings_kitsune_tails" -> {
                wingCooldowns.put(uuid, now + KINGDOM_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 3200L);
                Location dest = computeSafeBlinkDestination(loc, fwd, 5);
                vfx.spawnSkillProp(loc.clone().add(0, 0.8, 0), SkillVfxModel.FIRE_WAVE, 1.7f, 14, Display.Billboard.CENTER);
                vfx.spawnParticleRing(loc.clone().add(0, 0.8, 0), new Particle.DustOptions(Color.fromRGB(249, 115, 22), 1.3f), 1.3, 16);
                player.teleport(dest);
                player.setVelocity(fwd.multiply(0.35).setY(0.22));
                vfx.spawnBillboardVfx(dest.clone().add(0, 0.8, 0), VfxModel.SPARKLE_BURST, 1.7f, 14, Display.Billboard.CENTER);
                vfx.spawnParticleRing(dest.clone().add(0, 0.8, 0), new Particle.DustOptions(Color.fromRGB(254, 240, 138), 1.3f), 1.3, 16);
                vfx.playLayeredSound(dest, "littleroom_crownsplitter:spell_1", Sound.ENTITY_FOX_TELEPORT, 0.9f, 1.25f);
                player.sendActionBar(mm.deserialize("<gold><bold>Foxfire Blink</bold></gold> <dark_gray>·</dark_gray> <gray>Kitsune Nine-Tails</gray>"));
            }
            case "wings_samurai_banner" -> {
                wingCooldowns.put(uuid, now + KINGDOM_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 3200L);
                player.setVelocity(fwd.multiply(1.10).setY(0.30));
                if (!safeZone) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 50, 1, false, false));
                }
                vfx.spawnSkillProp(loc.clone().add(0, 0.7, 0), SkillVfxModel.BUFF_HASTE, 1.6f, 14, Display.Billboard.CENTER);
                vfx.spawnParticleRing(loc.clone().add(0, 0.8, 0), new Particle.DustOptions(Color.fromRGB(220, 38, 38), 1.3f), 1.6, 16);
                vfx.playLayeredSound(loc, "apexsions:combat.warrior_charge", Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.85f, 1.3f);
                player.sendActionBar(mm.deserialize("<red><bold>Shogun Gale</bold></red> <dark_gray>·</dark_gray> <gray>Panji Samurai</gray>"));
            }
            case "wings_zero_brutal" -> {
                wingCooldowns.put(uuid, now + KINGDOM_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 3400L);
                Location dest = computeSafeBlinkDestination(loc, fwd, 6);
                vfx.playAnimatedCharge(player, com.apexsions.core.weapons.WeaponElement.VOID, 1.55f);
                player.teleport(dest);
                player.setVelocity(fwd.multiply(0.45).setY(0.24));
                vfx.playAnimatedSlash(player, com.apexsions.core.weapons.WeaponElement.VOID, false, 1.55f, 0f);
                vfx.spawnParticleRing(dest.clone().add(0, 0.8, 0), new Particle.DustOptions(Color.fromRGB(99, 102, 241), 1.35f), 1.6, 18);
                vfx.playLayeredSound(dest, "apexsions:combat.abyssion_dash", Sound.ENTITY_ENDERMAN_TELEPORT, 0.9f, 1.15f);
                if (plugin.getCombatHudService() != null) plugin.getCombatHudService().showWingCooldownBar(player, "Zero Rift Surge", KINGDOM_WING_COOLDOWN_MS / 1000.0);
                else player.sendActionBar(mm.deserialize("<light_purple><bold>Zero Rift Surge</bold></light_purple> <dark_gray>·</dark_gray> <gray>Sayap Zero</gray>"));
            }
            case "wings_seraphim_brutal" -> {
                wingCooldowns.put(uuid, now + KINGDOM_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 3800L);
                player.setVelocity(fwd.multiply(0.55).setY(0.92));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 60, 0, false, false));
                vfx.playAnimatedCharge(player, com.apexsions.core.weapons.WeaponElement.SOLAR, 1.65f);
                vfx.playAnimatedSlash(player, com.apexsions.core.weapons.WeaponElement.SOLAR, false, 1.65f, 20f);
                vfx.spawnParticleRing(loc.clone().add(0, 0.35, 0), new Particle.DustOptions(Color.fromRGB(251, 191, 36), 1.4f), 2.1, 22);
                vfx.playLayeredSound(loc, "apexsions:combat.judgement_leap", Sound.ENTITY_ENDER_DRAGON_FLAP, 0.95f, 1.2f);
                if (plugin.getCombatHudService() != null) plugin.getCombatHudService().showWingCooldownBar(player, "Seraphim Ascension", KINGDOM_WING_COOLDOWN_MS / 1000.0);
                else player.sendActionBar(mm.deserialize("<gold><bold>Seraphim Ascension</bold></gold> <dark_gray>·</dark_gray> <gray>Sayap Seraphim</gray>"));
            }
            case "wings_maji_radiant" -> {
                wingCooldowns.put(uuid, now + KINGDOM_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 3800L);
                player.setVelocity(fwd.multiply(0.92).setY(0.58));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 65, 0, false, false));
                vfx.playAnimatedCharge(player, com.apexsions.core.weapons.WeaponElement.STORM, 1.55f);
                vfx.spawnParticleRing(loc.clone().add(0, 0.6, 0), new Particle.DustOptions(Color.fromRGB(254, 240, 138), 1.35f), 1.9, 20);
                vfx.playLayeredSound(loc, "apexsions:combat.warrior_charge", Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.25f);
                if (plugin.getCombatHudService() != null) plugin.getCombatHudService().showWingCooldownBar(player, "Radiant Dawn Glide", KINGDOM_WING_COOLDOWN_MS / 1000.0);
                else player.sendActionBar(mm.deserialize("<yellow><bold>Radiant Dawn Glide</bold></yellow> <dark_gray>·</dark_gray> <gray>Sayap Maji</gray>"));
            }
            default -> {
                wingCooldowns.put(uuid, now + STANDARD_WING_COOLDOWN_MS);
                grantMobilityGrace(player, 2800L);
                player.setVelocity(fwd.multiply(0.42).setY(0.68));
                vfx.spawnBillboardVfx(loc.clone().add(0, 0.5, 0), VfxModel.SPARKLE_BURST, 1.45f, 14, Display.Billboard.CENTER);
                vfx.spawnParticleRing(loc.clone().add(0, 0.4, 0), new Particle.DustOptions(Color.fromRGB(224, 242, 254), 1.15f), 1.4, 14);
                vfx.playLayeredSound(loc, "littleroom_oathbreaker:flap", Sound.ENTITY_ENDER_DRAGON_FLAP, 0.7f, 1.25f);
            }
        }
    }

    private Location computeSafeBlinkDestination(Location origin, Vector fwd, int maxBlocks) {
        Location best = origin.clone();
        for (int step = 1; step <= maxBlocks; step++) {
            Location probe = origin.clone().add(fwd.clone().multiply(step));
            if (probe.getBlock().getType().isSolid() || probe.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
                break;
            }
            best = probe;
        }
        best.setYaw(origin.getYaw());
        best.setPitch(origin.getPitch());
        return best;
    }

    // =========================================================================
    // 2. 3 NATIVE ARMOR SKIN SET PASSIVES (BLOODTHIRST / EMERALD GALE / DARK MATTER)
    // =========================================================================

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onArmorOffensiveStack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof LivingEntity)) return;
        if (isSafeZoneWorld(attacker.getLocation())) return;

        CosmeticsManager cm = plugin.getCosmeticsManager();
        VfxDisplayManager vfx = plugin.getVfxDisplayManager();
        if (cm == null || vfx == null) return;

        String armorId = cm.getActiveCosmeticId(attacker.getUniqueId(), CosmeticType.ARMOR_SKIN);
        if (armorId == null) return;
        if (countEquippedArmorPieces(attacker.getInventory().getArmorContents()) < 2) return;

        UUID uuid = attacker.getUniqueId();
        long now = System.currentTimeMillis();

        if ("armor_vel_crimson".equals(armorId)) {
            if (!isCooldownReady(bloodthirstCooldowns.getOrDefault(uuid, 0L), now)) return;
            int next = advanceStack(bloodthirstStacks.getOrDefault(uuid, 0), MAX_STACKS);
            if (next >= MAX_STACKS) {
                bloodthirstStacks.remove(uuid);
                bloodthirstCooldowns.put(uuid, now + BLOODTHIRST_COOLDOWN_MS);
                attacker.setHealth(Math.min(attacker.getMaxHealth(), attacker.getHealth() + 5.0));
                Location loc = attacker.getLocation().add(0, 1.0, 0);
                vfx.spawnSkillProp(loc, SkillVfxModel.BLOOD_SPLATTER, 1.9f, 16, Display.Billboard.CENTER);
                vfx.spawnSkillProp(loc.clone().add(0, 0.3, 0), SkillVfxModel.BUFF_ATTACK, 1.5f, 18, Display.Billboard.CENTER);
                vfx.spawnParticleRing(loc, new Particle.DustOptions(Color.fromRGB(220, 38, 38), 1.4f), 2.4, 22);
                vfx.playLayeredSound(loc, "littleroom_crownsplitter:spell_1", Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.3f);
                attacker.sendActionBar(mm.deserialize("<red><bold>BLOODTHIRST AKTIF!</bold></red> <gray>(+2.5 Hati)</gray>"));
            } else {
                bloodthirstStacks.put(uuid, next);
                attacker.sendActionBar(mm.deserialize("<red>Bloodthirst:</red> <white>" + next + "/" + MAX_STACKS + "</white>"));
            }
        } else if ("armor_sloth_evo".equals(armorId)) {
            int next = advanceStack(darkMatterStacks.getOrDefault(uuid, 0), MAX_STACKS);
            darkMatterStacks.put(uuid, next);
            if (next == MAX_STACKS) {
                attacker.sendActionBar(mm.deserialize("<light_purple>Dark Matter Penuh:</light_purple> <white>5/5</white> <gray>(Void Shield Siap)</gray>"));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDamaged(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();

        // Cushion fall damage during active Wing Dash / Leap mobility grace
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL
                && now < fallSafeUntil.getOrDefault(uuid, 0L)) {
            event.setCancelled(true);
            player.setFallDistance(0f);
            return;
        }

        if (isSafeZoneWorld(player.getLocation())) return;
        CosmeticsManager cm = plugin.getCosmeticsManager();
        VfxDisplayManager vfx = plugin.getVfxDisplayManager();
        if (cm == null || vfx == null) return;

        String armorId = cm.getActiveCosmeticId(uuid, CosmeticType.ARMOR_SKIN);
        if (armorId == null) return;
        if (countEquippedArmorPieces(player.getInventory().getArmorContents()) < 2) return;

        // Envy Knight: Emerald Gale Counter Ring
        if ("armor_envy_knight".equals(armorId) && isCooldownReady(emeraldGaleCooldowns.getOrDefault(uuid, 0L), now)) {
            emeraldGaleCooldowns.put(uuid, now + EMERALD_GALE_COOLDOWN_MS);
            Location loc = player.getLocation().clone();
            player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + 3.0));
            vfx.spawnBillboardVfx(loc.clone().add(0, 1.0, 0), VfxModel.SPELL_THORNS, 1.85f, 18, Display.Billboard.CENTER);
            vfx.spawnBillboardVfx(loc.clone().add(0, 1.2, 0), VfxModel.SPELL_HEAL, 1.6f, 18, Display.Billboard.CENTER);
            vfx.spawnParticleRing(loc.clone().add(0, 0.25, 0), new Particle.DustOptions(Color.fromRGB(16, 185, 129), 1.35f), 3.0, 24);
            vfx.playLayeredSound(loc, "littleroom_crownsplitter:spell_1", Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f, 1.15f);
            for (Entity e : loc.getWorld().getNearbyEntities(loc, 3.2, 2.5, 3.2)) {
                if (e instanceof Monster mob) {
                    mob.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 1));
                } else if (e instanceof Player ally && !ally.getUniqueId().equals(uuid) && !loc.getWorld().getPVP()) {
                    ally.setHealth(Math.min(ally.getMaxHealth(), ally.getHealth() + 2.0));
                }
            }
            player.sendActionBar(mm.deserialize("<green><bold>EMERALD GALE!</bold></green> <gray>(Envy Knight Set)</gray>"));
            return;
        }

        // Sloth Evolution: Dark Matter Void Shield below 40% HP
        double afterHp = player.getHealth() - event.getFinalDamage();
        if ("armor_sloth_evo".equals(armorId)
                && afterHp > 0.0
                && (afterHp / Math.max(1.0, player.getMaxHealth())) < 0.40
                && darkMatterStacks.getOrDefault(uuid, 0) >= 1
                && isCooldownReady(darkMatterCooldowns.getOrDefault(uuid, 0L), now)) {
            darkMatterStacks.remove(uuid);
            darkMatterCooldowns.put(uuid, now + DARK_MATTER_COOLDOWN_MS);
            Location loc = player.getLocation().clone();
            player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 1, false, false));
            vfx.spawnSkillProp(loc.clone().add(0, 1.1, 0), SkillVfxModel.CHARGE_RING_VIOLET, 2.0f, 22, Display.Billboard.CENTER);
            vfx.spawnParticleSphere(loc.clone().add(0, 1.0, 0), new Particle.DustOptions(Color.fromRGB(168, 85, 247), 1.35f), 2.2, 24);
            vfx.playLayeredSound(loc, "littleroom_crownsplitter:aoe_spell", Sound.ITEM_TOTEM_USE, 0.75f, 1.25f);
            for (Entity e : loc.getWorld().getNearbyEntities(loc, 3.8, 2.5, 3.8)) {
                if (e instanceof Monster mob) {
                    Vector push = mob.getLocation().toVector().subtract(loc.toVector()).normalize().multiply(0.65).setY(0.25);
                    mob.setVelocity(push);
                }
            }
            player.sendActionBar(mm.deserialize("<light_purple><bold>VOID SHIELD!</bold></light_purple> <gray>(Sloth Evolution Set)</gray>"));
            return;
        }

        // The Earth Gaia: Gaia Bulwark on heavy hit (>= 3.0 damage or below 60% HP)
        if ("armor_the_earth".equals(armorId)
                && afterHp > 0.0
                && (event.getFinalDamage() >= 3.0 || (afterHp / Math.max(1.0, player.getMaxHealth())) < 0.60)
                && isCooldownReady(gaiaBulwarkCooldowns.getOrDefault(uuid, 0L), now)) {
            gaiaBulwarkCooldowns.put(uuid, now + GAIA_BULWARK_COOLDOWN_MS);
            Location loc = player.getLocation().clone();
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 80, 0, false, false));
            player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + 4.0));
            vfx.spawnSkillProp(loc.clone().add(0, 0.2, 0), SkillVfxModel.THORN_SPIRE, 1.95f, 22, Display.Billboard.FIXED);
            vfx.spawnBillboardVfx(loc.clone().add(0, 1.1, 0), VfxModel.SPELL_HEAL, 1.75f, 18, Display.Billboard.CENTER);
            vfx.spawnParticleRing(loc.clone().add(0, 0.25, 0), new Particle.DustOptions(Color.fromRGB(34, 197, 94), 1.4f), 3.2, 26);
            vfx.playLayeredSound(loc, "littleroom_crownsplitter:spell_1", Sound.ITEM_SHIELD_BLOCK, 0.9f, 1.05f);
            for (Entity e : loc.getWorld().getNearbyEntities(loc, 3.5, 2.5, 3.5)) {
                if (e instanceof Monster mob) {
                    mob.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1));
                }
            }
            player.sendActionBar(mm.deserialize("<green><bold>GAIA BULWARK!</bold></green> <gray>(+2 Hati · The Earth Set)</gray>"));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        airDashUsed.remove(uuid);
        wingCooldowns.remove(uuid);
        fallSafeUntil.remove(uuid);
        bloodthirstStacks.remove(uuid);
        bloodthirstCooldowns.remove(uuid);
        emeraldGaleCooldowns.remove(uuid);
        darkMatterStacks.remove(uuid);
        darkMatterCooldowns.remove(uuid);
        gaiaBulwarkCooldowns.remove(uuid);
    }
}
