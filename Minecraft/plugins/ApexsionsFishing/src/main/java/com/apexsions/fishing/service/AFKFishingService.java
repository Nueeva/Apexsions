package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.economy.api.ApexsionsEconomyAPI;
import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.CatchType;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingZone;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public class AFKFishingService {

    public static final String PERM_AUTO_SELL_OVERFLOW = "apexsions.fishing.autosell.overflow";
    private static final double SECRET_SOUND_RADIUS_SQ = 24.0 * 24.0;

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    // Track both active catch timers AND delayed recast tasks so cancelCast stops everything cleanly
    private final Map<UUID, BukkitTask> activeTasks = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> recastTasks = new ConcurrentHashMap<>();

    public AFKFishingService(ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public boolean hasActiveSession(@NotNull UUID uuid) {
        return activeTasks.containsKey(uuid) || recastTasks.containsKey(uuid);
    }

    public boolean isAutoFishingEnabled(@NotNull Player player) {
        return plugin.getVaultStorage().getStats(player.getUniqueId()).isAutoFishingEnabled();
    }

    public boolean canAutoSellOverflow(@NotNull Player player) {
        return player.hasPermission(PERM_AUTO_SELL_OVERFLOW)
                || player.hasPermission("apexsions.fishing.admin");
    }

    public static boolean isProtectedFromAutoSell(@Nullable LootGenerator.CatchResult result) {
        if (result == null || result.lootItem == null) return true;
        return result.isSecret || result.lootItem.getRarity() == FishRarity.LEGENDARY;
    }

    public boolean toggleAutoTrashJunk(@NotNull Player player) {
        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        boolean next = !stats.isAutoTrashJunk();
        stats.setAutoTrashJunk(next);
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        return next;
    }

    public boolean toggleAutoSellOverflow(@NotNull Player player) {
        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        boolean next = !stats.isAutoSellOverflow();
        stats.setAutoSellOverflow(next);
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        return next;
    }

    private double tryAutoSellOverflowFish(@NotNull Player player, @NotNull ItemStack item) {
        if (!ApexsionsEconomyProvider.isAvailable()) return -1.0;
        double price = plugin.getLootGenerator().getEffectiveSellPrice(item);
        if (price <= 0.0) return -1.0;
        try {
            ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();
            if (eco.getCurrency("rupiah") == null) return -1.0;
            eco.deposit(player.getUniqueId(), "rupiah", price);
            return price;
        } catch (Throwable ex) {
            plugin.getLogger().warning("Gagal Auto-Sell overflow untuk " + player.getName() + ": " + ex.getMessage());
            return -1.0;
        }
    }

    public boolean toggleAutoFishing(@NotNull Player player) {
        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        boolean next = !stats.isAutoFishingEnabled();
        stats.setAutoFishingEnabled(next);
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        if (!next) {
            cancelCast(player);
        }
        return next;
    }

    public void setAutoFishingEnabled(@NotNull Player player, boolean enabled) {
        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        stats.setAutoFishingEnabled(enabled);
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        if (!enabled) {
            cancelCast(player);
        }
    }

    public void registerCast(Player player, FishHook hook, ItemStack rod) {
        if (!plugin.getConfig().getBoolean("settings.afk-fishing.enabled", true)) {
            return;
        }
        if (!isAutoFishingEnabled(player)) {
            return;
        }

        if (!plugin.getRodManager().canPlayerAutoCatch(player, rod)) {
            return;
        }

        if (!checkRodLevelAllowed(player, rod, true)) {
            cancelCast(player);
            if (hook != null && !hook.isDead()) {
                hook.remove();
            }
            return;
        }

        int bait = plugin.getVaultStorage().getStats(player.getUniqueId()).getVirtualBait();
        if (bait <= 0) {
            cancelCast(player);
            if (hook != null && !hook.isDead()) {
                hook.remove();
            }
            player.sendMessage(plugin.prefixedMessage("<red>Kuota umpan habis.</red> <gray>Pancingan Auto-Catch membutuhkan kuota umpan virtual. Beli di <yellow>/fish bait</yellow>.</gray>"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
            return;
        }

        Location checkLoc = hook != null ? hook.getLocation() : player.getLocation();
        FishingZone zone = resolveZone(checkLoc, player.getLocation());
        if (!checkZoneAfkAllowed(player, zone, true)) {
            cancelCast(player);
            if (hook != null && !hook.isDead()) {
                hook.remove();
            }
            return;
        }

        cancelCast(player);

        int delaySeconds = computeEffectiveAutoDelaySeconds(player, rod, zone);
        final long delayTicks = (long) delaySeconds * 20L;

        if (zone != null && plugin.getConfig().getBoolean("settings.zones.show-zone-actionbar", true)) {
            int communityAnglers = plugin.getZoneManager().countCommunityAnglersAt(checkLoc);
            String auraTag = communityAnglers >= 2
                    ? " <dark_gray>|</dark_gray> <green>Aura +" + (int) Math.round(plugin.getZoneManager().getCommunityAuraBonus(checkLoc) * 100) + "% (" + communityAnglers + ")</green>"
                    : "";
            player.sendActionBar(mm.deserialize("<#38bdf8>Zona</#38bdf8> ")
                    .append(mm.deserialize(zone.getDisplayName()))
                    .append(mm.deserialize(" <dark_gray>|</dark_gray> <yellow>Rate x" + zone.getRateMultiplier()
                            + "</yellow> <dark_gray>|</dark_gray> <gold>Rarity x" + zone.getRarityMultiplier() + "</gold>" + auraTag)));
        }

        final UUID uuid = player.getUniqueId();
        final int minDepth = Math.max(1, plugin.getConfig().getInt("settings.afk-fishing.min-water-depth", 2));
        final int[] state = new int[]{0, 0, 0, 0}; // [landed(0/1), waitAirTicks, waterTicks, dryBobTicks]

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || player.isDead() || hook == null || hook.isDead() || !hook.isValid()) {
                cancelCast(uuid);
                return;
            }
            if (!plugin.getConfig().getBoolean("settings.afk-fishing.enabled", true) || !isAutoFishingEnabled(player)) {
                cancelCast(uuid);
                return;
            }
            if (findHeldAutoCatchRod(player) == null) {
                cancelCast(uuid);
                return;
            }

            boolean inWater = isHookInWater(hook);
            if (state[0] == 0) {
                if (inWater) {
                    if (!hasValidWaterDepth(hook.getLocation(), minDepth)) {
                        cancelCast(uuid);
                        hook.remove();
                        player.sendMessage(plugin.prefixedMessage("<yellow>Air terlalu dangkal untuk Auto-Catch. Diperlukan minimal kedalaman " + minDepth + " blok air.</yellow>"));
                        return;
                    }
                    state[0] = 1;
                } else {
                    state[1] += 5;
                    if ((hook.isOnGround() && state[1] >= 30) || state[1] >= 120) {
                        cancelCast(uuid);
                        player.sendActionBar(mm.deserialize("<yellow>Kail tidak menyentuh air — Auto-Catch dibatalkan.</yellow>"));
                    }
                    return;
                }
            }

            if (inWater) {
                state[3] = 0;
                state[2] += 5;
            } else {
                state[3] += 5;
                if (state[3] >= 40) {
                    cancelCast(uuid);
                    return;
                }
            }

            if (state[2] >= delayTicks && (inWater || state[3] <= 20)) {
                if (inWater) {
                    performAutoCatch(player, hook, rod);
                }
            }
        }, 5L, 5L);

        activeTasks.put(uuid, task);
    }

    public void triggerBiteCatch(Player player, FishHook hook, ItemStack rod) {
        cancelCast(player);
        performAutoCatch(player, hook, rod);
    }

    public void cancelCast(@Nullable Player player) {
        if (player == null) return;
        cancelCast(player.getUniqueId());
    }

    public void cancelCast(@NotNull UUID uuid) {
        BukkitTask task = activeTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
        BukkitTask recast = recastTasks.remove(uuid);
        if (recast != null) {
            recast.cancel();
        }
    }

    public void cancelAll() {
        cancelAllTasks();
    }

    public void cancelAllTasks() {
        for (BukkitTask task : activeTasks.values()) {
            if (task != null) {
                task.cancel();
            }
        }
        activeTasks.clear();

        for (BukkitTask task : recastTasks.values()) {
            if (task != null) {
                task.cancel();
            }
        }
        recastTasks.clear();
    }

    private boolean checkRodLevelAllowed(Player player, ItemStack rod, boolean notify) {
        if (plugin.canBypassRodLevel(player)) {
            return true;
        }
        int minLevel = plugin.getRodManager().getMinLevel(rod);
        if (minLevel <= 0) return true;
        int playerLevel = plugin.getPlayerCoreLevel(player);
        if (playerLevel < minLevel) {
            if (notify) {
                player.sendMessage(plugin.configMessage(
                        "level-too-low",
                        "<red>Level belum mencukupi. Anda membutuhkan minimal <yellow>Level %d</yellow> untuk menggunakan pancingan ini.</red>",
                        minLevel
                ));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            }
            return false;
        }
        return true;
    }

    private @Nullable FishingZone resolveZone(Location primary, Location fallback) {
        FishingZone zone = plugin.getZoneManager().getZoneAt(primary);
        if (zone == null) {
            zone = plugin.getZoneManager().getZoneAt(fallback);
        }
        return zone;
    }

    private boolean checkZoneAfkAllowed(Player player, @Nullable FishingZone zone, boolean notify) {
        boolean requireZone = plugin.getConfig().getBoolean("settings.afk-fishing.require-zone", false);
        if (requireZone && (zone == null || !zone.isAfkAllowed())) {
            if (notify) {
                player.sendMessage(plugin.prefixedMessage("<red>AFK Fishing hanya diizinkan di dalam Zona Memancing resmi.</red>"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
            }
            return false;
        }
        if (zone != null && !zone.isAfkAllowed()) {
            if (notify) {
                player.sendMessage(plugin.prefixedMessage("<red>Zona ini tidak mengizinkan penggunaan Auto-Catch.</red>"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
            }
            return false;
        }
        return true;
    }

    public static int computeEffectiveAutoDelaySeconds(int baseSpeed, int lureLvl, double rankSpeed,
                                                       double zoneRate, double aura) {
        double effective = Math.max(3.0, baseSpeed - Math.max(0, lureLvl));
        if (zoneRate > 1.0) {
            effective = effective / zoneRate;
        }
        double speedFactor = Math.max(0.45, 1.0 - Math.max(0.0, rankSpeed) - Math.max(0.0, aura));
        return Math.max(3, (int) Math.round(effective * speedFactor));
    }

    public int computeEffectiveAutoDelaySeconds(@NotNull Player player, @Nullable ItemStack rod, @Nullable FishingZone zone) {
        int base = plugin.getRodManager().getCatchSpeed(rod);
        int lureLvl = (rod != null && rod.getType() == Material.FISHING_ROD)
                ? rod.getEnchantmentLevel(Enchantment.LURE)
                : 0;
        double zoneRate = zone != null ? zone.getRateMultiplier() : 1.0;
        double rankSpeed = AutoCatchRodManager.resolveAutofishSpeedBonus(player);
        double aura = plugin.getZoneManager() != null ? plugin.getZoneManager().getCommunityAuraBonus(player.getLocation()) : 0.0;
        return computeEffectiveAutoDelaySeconds(base, lureLvl, rankSpeed, zoneRate, aura);
    }

    private @Nullable ItemStack findHeldAutoCatchRod(@NotNull Player player) {
        ItemStack main = player.getInventory().getItemInMainHand();
        if (plugin.getRodManager().canPlayerAutoCatch(player, main)) {
            return main;
        }
        ItemStack off = player.getInventory().getItemInOffHand();
        if (plugin.getRodManager().canPlayerAutoCatch(player, off)) {
            return off;
        }
        return null;
    }

    public static boolean isWaterBlock(@Nullable Block block) {
        if (block == null) return false;
        Material type = block.getType();
        if (type == Material.WATER
                || type == Material.KELP
                || type == Material.KELP_PLANT
                || type == Material.SEAGRASS
                || type == Material.TALL_SEAGRASS
                || type == Material.BUBBLE_COLUMN) {
            return true;
        }
        return block.getBlockData() instanceof Waterlogged wl && wl.isWaterlogged();
    }

    private boolean isHookInWater(@NotNull FishHook hook) {
        if (hook.isInWater()) {
            return true;
        }
        Location loc = hook.getLocation();
        return isWaterBlock(loc.getBlock())
                || isWaterBlock(loc.clone().subtract(0, 0.35, 0).getBlock())
                || isWaterBlock(loc.clone().subtract(0, 0.65, 0).getBlock());
    }

    private boolean hasValidWaterDepth(@NotNull Location hookLoc, int minDepth) {
        if (minDepth <= 1) {
            return true;
        }
        Location checkLoc = hookLoc.clone();
        if (!isWaterBlock(checkLoc.getBlock())) {
            checkLoc.subtract(0, 0.5, 0);
        }
        for (int d = 0; d < minDepth; d++) {
            if (!isWaterBlock(checkLoc.getBlock())) {
                return false;
            }
            checkLoc.subtract(0, 1, 0);
        }
        return true;
    }

    private void performAutoCatch(Player player, FishHook hook, ItemStack rod) {
        UUID uuid = player.getUniqueId();
        BukkitTask prevTask = activeTasks.remove(uuid);
        if (prevTask != null) {
            prevTask.cancel();
        }

        if (!player.isOnline() || player.isDead() || hook == null || hook.isDead() || !hook.isValid()) {
            return;
        }

        if (!plugin.getConfig().getBoolean("settings.afk-fishing.enabled", true) || !isAutoFishingEnabled(player)) {
            hook.remove();
            return;
        }

        // 1. Validate water presence & real water depth (supports kelp/seagrass/waterlogged)
        if (!isHookInWater(hook)) {
            return;
        }

        Location hookLoc = hook.getLocation();
        int minDepth = Math.max(1, plugin.getConfig().getInt("settings.afk-fishing.min-water-depth", 2));
        if (!hasValidWaterDepth(hookLoc, minDepth)) {
            player.sendMessage(plugin.prefixedMessage("<yellow>Air terlalu dangkal untuk Auto-Catch. Diperlukan minimal kedalaman " + minDepth + " blok air.</yellow>"));
            return;
        }

        // 2. Validate currently held auto-catch rod & re-check minLevel + zone rules at bobber location
        boolean isOffHand = false;
        ItemStack currentRod = player.getInventory().getItemInMainHand();
        if (!plugin.getRodManager().canPlayerAutoCatch(player, currentRod)) {
            currentRod = player.getInventory().getItemInOffHand();
            isOffHand = true;
        }
        if (!plugin.getRodManager().canPlayerAutoCatch(player, currentRod)) {
            return;
        }

        if (!checkRodLevelAllowed(player, currentRod, true)) {
            hook.remove();
            return;
        }

        FishingZone zone = resolveZone(hookLoc, player.getLocation());
        if (!checkZoneAfkAllowed(player, zone, true)) {
            hook.remove();
            return;
        }

        // 3. Consume 1 Virtual Bait (unless Rank Bait-Save perk triggers!)
        var stats = plugin.getVaultStorage().getStats(uuid);
        double saveChance = AutoCatchRodManager.resolveBaitSaveChance(player);
        boolean baitSaved = stats.getVirtualBait() > 0 && saveChance > 0.0 && ThreadLocalRandom.current().nextDouble() < saveChance;
        boolean hasBait = baitSaved || stats.consumeVirtualBait();
        int remainingBait = stats.getVirtualBait();

        if (!hasBait) {
            hook.remove();
            player.sendMessage(plugin.prefixedMessage("<red>Kuota umpan habis.</red> <gray>Beli kuota umpan virtual di <yellow>/fish bait</yellow>.</gray>"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
            return;
        }

        // 4. Generate Catch (with active FishingZone bonuses)
        LootGenerator.CatchResult result = plugin.getLootGenerator().generateCatch(player, currentRod, zone);
        if (result == null) {
            // Refund consumed bait if loot table is misconfigured
            stats.addVirtualBait(1);
            hook.remove();
            player.sendMessage(plugin.prefixedMessage("<red>Tangkapan gagal: tabel loot memancing kosong. Hubungi admin server.</red>"));
            return;
        }

        // 5. Sound & Particle effects
        if (plugin.getConfig().getBoolean("settings.afk-fishing.sound-effects", true)) {
            player.playSound(hookLoc, Sound.ENTITY_FISHING_BOBBER_SPLASH, 1.0f, 1.2f);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
        }
        if (plugin.getConfig().getBoolean("settings.afk-fishing.particle-effects", true)) {
            World world = hookLoc.getWorld();
            if (world != null) {
                world.spawnParticle(Particle.SPLASH, hookLoc, 20, 0.3, 0.2, 0.3, 0.1);
                world.spawnParticle(Particle.BUBBLE, hookLoc, 12, 0.2, 0.2, 0.2, 0.05);
            }
        }

        // 6. Progression XP: ApexsionsCore XpSource.FISHING + optional vanilla zone XP
        awardAfkCoreXp(player, result, zone);
        if (zone != null && zone.getXpMultiplier() > 1.0) {
            int bonusExp = (int) Math.round(3 * (zone.getXpMultiplier() - 1.0));
            if (bonusExp > 0) {
                player.giveExp(bonusExp);
            }
        }

        // 7. Update player stats, Derby standings & schedule async save
        if (result.isFish) {
            stats.recordCatch(
                    result.lootItem.getId(),
                    result.lootItem.getDisplayName(),
                    result.weightKg,
                    result.isSecret
            );
            boolean precCut = plugin.getRodManager().hasAugment(currentRod, com.apexsions.fishing.model.RodAugment.PRECISION_CUTTING);
            stats.addEntropy(LootGenerator.calculateCatchEntropy(result.lootItem.getRarity(), precCut));
            if (plugin.getDerbyService() != null) {
                plugin.getDerbyService().recordCatch(player, result.lootItem.getRarity(), result.weightKg);
            }
            if (plugin.getTutorialService() != null) {
                plugin.getTutorialService().promptOnFirstCatch(player);
            }
            notifyBattlepassFishQuest(player);
        }
        plugin.getVaultStorage().savePlayerData(uuid);

        // 8. Secret-only global broadcast (1 clean line, local celebratory sound within 24 blocks)
        notifyRareCatch(player, result);

        // 9. Deliver item (Auto-Trash Junk -> Inventory -> Vault -> Sovereign+ Auto-Sell -> Stop AFK cleanly)
        boolean autoDeposit = plugin.getConfig().getBoolean("settings.afk-fishing.auto-deposit-to-vault-if-full", true);
        boolean trashedJunk = (result.lootItem.getCatchType() == CatchType.JUNK) && stats.isAutoTrashJunk();
        boolean stopAutoRecastFull = false;
        double autoSoldRevenue = 0.0;

        if (!trashedJunk) {
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(result.item);
            if (!overflow.isEmpty()) {
                boolean canOverflowSell = result.isFish
                        && !isProtectedFromAutoSell(result)
                        && stats.isAutoSellOverflow()
                        && canAutoSellOverflow(player);
                for (ItemStack left : overflow.values()) {
                    boolean deposited = autoDeposit && plugin.getVaultStorage().depositToVault(player, left);
                    if (deposited) {
                        continue;
                    }
                    if (canOverflowSell) {
                        double earned = tryAutoSellOverflowFish(player, left);
                        if (earned > 0.0) {
                            autoSoldRevenue += earned;
                            continue;
                        }
                    }
                    // Storage full & cannot auto-sell: drop only this final item and STOP Auto-Fish so items never pile up!
                    player.getWorld().dropItemNaturally(player.getLocation(), left);
                    stopAutoRecastFull = true;
                }
                if (stopAutoRecastFull) {
                    player.playSound(player.getLocation(), "minecraft:block.note_block.bass", 1.0f, 0.75f);
                    if (isProtectedFromAutoSell(result)) {
                        player.sendMessage(plugin.prefixedMessage("<gold>Inventori & Fishing Vault penuh — ikan langka dijatuhkan di kakimu dan Auto-Fish dihentikan otomatis agar aman.</gold>"));
                    } else {
                        player.sendMessage(plugin.prefixedMessage("<red>Inventori & Fishing Vault penuh — Auto-Fish dihentikan otomatis.</red> <gray>Kosongkan tas, perluas <yellow>/vault</yellow>, atau aktifkan <gold>Auto-Sell (Sovereign+)</gold> di <yellow>/fish</yellow>.</gray>"));
                    }
                }
            }
        }

        String savedTag = baitSaved ? " <green>[Hemat Umpan]</green>" : "";
        String soldTag = autoSoldRevenue > 0.0
                ? " <gold>[Auto-Sell +Rp " + String.format("%,d", Math.round(autoSoldRevenue)) + "]</gold>"
                : "";
        if (trashedJunk) {
            player.sendActionBar(mm.deserialize("<#38bdf8>Auto-Catch</#38bdf8> <dark_gray>›</dark_gray> <dark_gray>[Sampah Dibuang]</dark_gray> ")
                    .append(mm.deserialize(result.lootItem.getDisplayName()))
                    .append(mm.deserialize(" <dark_gray>|</dark_gray> <gray>Umpan:</gray> <yellow>" + remainingBait + "</yellow>" + savedTag)));
        } else if (result.isFish) {
            player.sendActionBar(mm.deserialize("<#38bdf8>Auto-Catch</#38bdf8> <dark_gray>›</dark_gray> ")
                    .append(mm.deserialize(result.lootItem.getDisplayName()))
                    .append(mm.deserialize(" <gold>(" + String.format(Locale.US, "%.2f", result.weightKg)
                            + " kg)</gold> <dark_gray>|</dark_gray> <gray>Umpan:</gray> <yellow>" + remainingBait + "</yellow>" + savedTag + soldTag)));
        } else if (result.lootItem.getCatchType() == CatchType.JUNK) {
            player.sendActionBar(mm.deserialize("<#38bdf8>Auto-Catch</#38bdf8> <dark_gray>›</dark_gray> <gray>Sampah:</gray> ")
                    .append(mm.deserialize(result.lootItem.getDisplayName()))
                    .append(mm.deserialize(" <dark_gray>|</dark_gray> <gray>Umpan:</gray> <yellow>" + remainingBait + "</yellow>" + savedTag)));
        } else if (result.lootItem.getCatchType() == CatchType.TREASURE) {
            player.sendActionBar(mm.deserialize("<#38bdf8>Auto-Catch</#38bdf8> <dark_gray>›</dark_gray> <aqua>Harta Karun:</aqua> ")
                    .append(mm.deserialize(result.lootItem.getDisplayName()))
                    .append(mm.deserialize(" <dark_gray>|</dark_gray> <gray>Umpan:</gray> <yellow>" + remainingBait + "</yellow>" + savedTag)));
        }

        // 10. Deduct Rod Durability if breakable
        boolean rodBroken = false;
        ItemMeta rMeta = currentRod.getItemMeta();
        if (rMeta != null && !rMeta.isUnbreakable() && rMeta instanceof Damageable dmg) {
            int unbreaking = currentRod.getEnchantmentLevel(Enchantment.UNBREAKING);
            boolean takeDmg = unbreaking <= 0 || ThreadLocalRandom.current().nextInt(unbreaking + 1) == 0;
            if (takeDmg) {
                int newDmg = dmg.getDamage() + 1;
                if (newDmg >= currentRod.getType().getMaxDurability()) {
                    if (isOffHand) {
                        player.getInventory().setItemInOffHand(null);
                    } else {
                        player.getInventory().setItemInMainHand(null);
                    }
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
                    player.sendMessage(plugin.prefixedMessage("<red>Pancingan Anda patah karena ketahanan habis.</red>"));
                    rodBroken = true;
                } else {
                    dmg.setDamage(newDmg);
                    currentRod.setItemMeta(dmg);
                    if (isOffHand) {
                        player.getInventory().setItemInOffHand(currentRod);
                    } else {
                        player.getInventory().setItemInMainHand(currentRod);
                    }
                }
            }
        }

        // 11. Remove old hook
        hook.remove();

        // 12. Tracked Auto-Recast Loop for continuous AFK fishing (halts cleanly if storage overflowed!)
        if (!rodBroken && !stopAutoRecastFull && plugin.getConfig().getBoolean("settings.afk-fishing.auto-recast", true)) {
            if (remainingBait <= 0) {
                player.sendMessage(plugin.prefixedMessage("<yellow>Kuota umpan habis. Auto-recast dihentikan. Isi ulang di <gold>/fish bait</gold>.</yellow>"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
                return;
            }

            BukkitTask prevRecast = recastTasks.remove(uuid);
            if (prevRecast != null) {
                prevRecast.cancel();
            }

            BukkitTask recastTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
                recastTasks.remove(uuid);
                if (!player.isOnline() || player.isDead()) return;
                if (!plugin.getConfig().getBoolean("settings.afk-fishing.enabled", true) || !isAutoFishingEnabled(player)) {
                    return;
                }

                ItemStack held = findHeldAutoCatchRod(player);
                if (held == null) {
                    return;
                }
                if (!checkRodLevelAllowed(player, held, false)) {
                    return;
                }
                if (plugin.getVaultStorage().getStats(uuid).getVirtualBait() <= 0) {
                    return;
                }
                FishingZone currentZone = plugin.getZoneManager().getZoneAt(player.getLocation());
                if (!checkZoneAfkAllowed(player, currentZone, false)) {
                    return;
                }
                FishHook existingHook = player.getFishHook();
                if (existingHook != null && existingHook.isValid() && !existingHook.isDead()) {
                    existingHook.remove();
                }
                FishHook newHook = player.launchProjectile(FishHook.class);
                if (plugin.getBobberService() != null) {
                    plugin.getBobberService().attachBobber(player, newHook, held);
                }
                registerCast(player, newHook, held);
            }, 25L);
            recastTasks.put(uuid, recastTask);
        }
    }

    private void awardAfkCoreXp(Player player, LootGenerator.CatchResult result, @Nullable FishingZone zone) {
        try {
            if (!ApexsionsCoreProvider.isAvailable()) return;
            long baseXp;
            if (result.isFish) {
                baseXp = switch (result.lootItem.getRarity()) {
                    case COMMON -> 5L;
                    case UNCOMMON -> 8L;
                    case RARE -> 15L;
                    case EPIC -> 25L;
                    case LEGENDARY -> 50L;
                    case SECRET -> 120L;
                };
            } else if (result.lootItem.getCatchType() == CatchType.TREASURE) {
                baseXp = 12L;
            } else {
                baseXp = 2L;
            }
            if (zone != null && zone.getXpMultiplier() > 1.0) {
                baseXp = Math.max(baseXp, Math.round(baseXp * zone.getXpMultiplier()));
            }
            ApexsionsCoreProvider.get().addXp(player.getUniqueId(), baseXp, XpSource.FISHING);
        } catch (Throwable ignored) {}
    }

    private void broadcastCatchWithRank(Player catcher, String rarityTag, String fishDisplayMm, String weightMm) {
        Component fishComp = mm.deserialize(fishDisplayMm);
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                var coreApi = ApexsionsCoreProvider.get();
                String rKey = coreApi.getPlayerRankKey(catcher.getUniqueId());
                coreApi.broadcastPerViewer(hasPack -> mm.deserialize(
                        plugin.getMessagePrefix()
                                + rarityTag + " "
                                + com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(rKey, hasPack)
                                + " <white><bold><player></bold></white> <gray>menangkap</gray> <fish> " + weightMm,
                        Placeholder.unparsed("player", catcher.getName()),
                        Placeholder.component("fish", fishComp)
                ));
                return;
            }
        } catch (Throwable ignored) {}
        Bukkit.broadcast(mm.deserialize(
                plugin.getMessagePrefix() + rarityTag + " <white><bold><player></bold></white> <gray>menangkap</gray> <fish> " + weightMm,
                Placeholder.unparsed("player", catcher.getName()),
                Placeholder.component("fish", fishComp)
        ));
    }

    public void notifyRareCatch(Player player, LootGenerator.CatchResult result) {
        if (result == null || result.lootItem == null) return;
        FishRarity rarity = result.lootItem.getRarity();
        String weightStr = String.format(Locale.US, "%.2f", result.weightKg);
        Location origin = player.getLocation();
        World world = origin != null ? origin.getWorld() : null;

        if (result.isSecret || rarity == FishRarity.SECRET) {
            if (plugin.getConfig().getBoolean("settings.broadcasts.secret-catch", true)) {
                broadcastCatchWithRank(player, "<#f43f5e><bold>[SECRET]</bold></#f43f5e>", result.lootItem.getDisplayName(), "<gold>(" + weightStr + " kg)</gold>");
                sendDiscordCatchAlert("SECRET", player.getName(), result.lootItem.getDisplayName(), weightStr);
            }
            if (world != null) {
                for (Player nearby : world.getPlayers()) {
                    if (nearby.getLocation().distanceSquared(origin) <= SECRET_SOUND_RADIUS_SQ) {
                        nearby.playSound(origin, "minecraft:ui.toast.challenge_complete", 0.85f, 1.15f);
                        nearby.playSound(origin, "minecraft:entity.player.levelup", 0.75f, 1.2f);
                    }
                }
                Location burst = origin.clone().add(0.0, 1.1, 0.0);
                world.spawnParticle(Particle.REVERSE_PORTAL, burst, 24, 0.45, 0.65, 0.45, 0.12);
                world.spawnParticle(Particle.END_ROD, burst, 18, 0.40, 0.65, 0.40, 0.06);
                world.spawnParticle(Particle.FIREWORK, burst, 12, 0.35, 0.50, 0.35, 0.06);
                triggerCoreFishingVfx(origin, true);
                try {
                    if (ApexsionsCoreProvider.isAvailable()) {
                        var coreApi = ApexsionsCoreProvider.get();
                        coreApi.spawnFloatingText(burst.clone().add(0, 0.8, 0), "<#f43f5e><bold>✦ SECRET! " + weightStr + " kg</bold></#f43f5e>", 1.25f, 36);
                        coreApi.broadcastToast("CHALLENGE", result.item, "<#f43f5e><bold>IKAN SECRET!</bold></#f43f5e>", result.lootItem.getDisplayName() + " <gold>(" + weightStr + " kg)</gold>", false, "fish_sec:" + player.getName());
                    }
                } catch (Throwable ignored) {}
            }
        } else if (rarity == FishRarity.LEGENDARY) {
            if (plugin.getConfig().getBoolean("settings.broadcasts.legendary-catch", true)) {
                broadcastCatchWithRank(player, "<#f5c542><bold>[LEGENDARY]</bold></#f5c542>", result.lootItem.getDisplayName(), "<yellow>(" + weightStr + " kg)</yellow>");
                sendDiscordCatchAlert("LEGENDARY", player.getName(), result.lootItem.getDisplayName(), weightStr);
            } else {
                player.sendMessage(mm.deserialize(
                        plugin.getMessagePrefix()
                                + "<gold><bold>[LEGENDARY]</bold></gold> <fish> <yellow>(" + weightStr + " kg)</yellow>",
                        Placeholder.component("fish", mm.deserialize(result.lootItem.getDisplayName()))
                ));
            }
            if (world != null) {
                for (Player nearby : world.getPlayers()) {
                    if (nearby.getLocation().distanceSquared(origin) <= SECRET_SOUND_RADIUS_SQ) {
                        nearby.playSound(origin, "minecraft:entity.player.levelup", 0.8f, 1.35f);
                        nearby.playSound(origin, "minecraft:block.amethyst_block.chime", 0.9f, 1.2f);
                    }
                }
                Location burst = origin.clone().add(0.0, 1.0, 0.0);
                world.spawnParticle(Particle.TOTEM_OF_UNDYING, burst, 20, 0.40, 0.50, 0.40, 0.14);
                world.spawnParticle(Particle.END_ROD, burst, 10, 0.32, 0.45, 0.32, 0.05);
                triggerCoreFishingVfx(origin, true);
                try {
                    if (ApexsionsCoreProvider.isAvailable()) {
                        var coreApi = ApexsionsCoreProvider.get();
                        coreApi.spawnFloatingText(burst.clone().add(0, 0.8, 0), "<#f5c542><bold>★ LEGENDARY! " + weightStr + " kg</bold></#f5c542>", 1.15f, 32);
                        coreApi.broadcastToast("GOAL", result.item, "<#f5c542><bold>Ikan Legendary!</bold></#f5c542>", result.lootItem.getDisplayName() + " <yellow>(" + weightStr + " kg)</yellow>", false, "fish_leg:" + player.getName());
                    }
                } catch (Throwable ignored) {}
            } else if (origin != null) {
                player.playSound(origin, "minecraft:entity.player.levelup", 0.8f, 1.35f);
            }
        } else if (rarity == FishRarity.EPIC && plugin.getConfig().getBoolean("settings.broadcasts.epic-personal-notify", true)) {
            player.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix()
                            + "<#c084fc><bold>[EPIC]</bold></#c084fc> <gray>Tangkapan langka:</gray> <fish> <yellow>("
                            + weightStr + " kg)</yellow>",
                    Placeholder.component("fish", mm.deserialize(result.lootItem.getDisplayName()))
            ));
            if (origin != null) {
                player.playSound(origin, "minecraft:block.amethyst_block.chime", 0.9f, 1.35f);
            }
            if (world != null) {
                Location burst = origin.clone().add(0.0, 1.0, 0.0);
                world.spawnParticle(Particle.WITCH, burst, 12, 0.35, 0.35, 0.35, 0.02);
                world.spawnParticle(Particle.END_ROD, burst, 6, 0.25, 0.35, 0.25, 0.03);
                triggerCoreFishingVfx(origin, false);
            }
        }
    }

    private void triggerCoreFishingVfx(Location loc, boolean secretOrLegendary) {
        if (loc == null) return;
        try {
            if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                com.apexsions.core.api.ApexsionsCoreProvider.get().playFishingCatchVfx(loc, secretOrLegendary);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * Soft reflection bridge to DiscordSRV global channel for SECRET / LEGENDARY fishing catches.
     */
    private void sendDiscordCatchAlert(String tier, String playerName, String rawDisplayName, String weightStr) {
        try {
            if (Bukkit.getServer() == null || Bukkit.getPluginManager() == null) return;
            var discord = Bukkit.getPluginManager().getPlugin("DiscordSRV");
            if (discord == null || !discord.isEnabled()) return;

            String plainFish = PlainTextComponentSerializer.plainText().serialize(mm.deserialize(rawDisplayName));
            String safePlayer = playerName.replace("@everyone", "@\u200beveryone").replace("@here", "@\u200bhere");
            String safeFish = plainFish.replace("@everyone", "@\u200beveryone").replace("@here", "@\u200bhere");
            String emoji = "SECRET".equals(tier) ? "🌌" : "🏆";
            String markdown = emoji + " **[" + tier + " CATCH]** **" + safePlayer + "** menangkap **" + safeFish + "** (" + weightStr + " kg) di `apexsions.com`!";

            Class<?> srvClass = Class.forName("github.scarsz.discordsrv.DiscordSRV");
            Object srv = srvClass.getMethod("getPlugin").invoke(null);
            if (srv == null) return;
            Object channel = srvClass.getMethod("getDestinationTextChannelForGameChannelName", String.class).invoke(srv, "global");
            if (channel == null) {
                channel = srvClass.getMethod("getMainTextChannel").invoke(srv);
            }
            if (channel == null) return;
            Object action = channel.getClass().getMethod("sendMessage", CharSequence.class).invoke(channel, markdown);
            if (action != null) {
                action.getClass().getMethod("queue").invoke(action);
            }
        } catch (Throwable ignored) {}
    }

    private void notifyBattlepassFishQuest(Player player) {
        if (player == null) return;
        try {
            Class<?> provider = Class.forName("com.apexsions.battlepass.api.ApexsionsBattlepassProvider");
            if ((boolean) provider.getMethod("isAvailable").invoke(null)) {
                Object api = provider.getMethod("get").invoke(null);
                api.getClass().getMethod("incrementQuestProgress", Player.class, String.class, String.class, int.class)
                        .invoke(api, player, "FISH", null, 1);
            }
        } catch (Throwable ignored) {}
    }
}
