package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishingEnvironment;
import com.apexsions.fishing.model.FishingSkill;
import com.apexsions.fishing.model.FishingZone;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.model.TrapRecord;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Lazy zero-lag Fish Trap engine (/fish trap, BARREL CMD 2202).
 * Computes accumulated catches purely from timestamps on open/harvest — zero background ticks per trap!
 */
public class FishTrapService {

    public static final String TRAP_GEAR_ID = "fish_trap";
    public static final int TRAP_CMD = 2202;
    public static final long TRAP_PRICE_RUPIAH = 25_000L;
    public static final long TRAP_PRICE_ENTROPY = 300L;
    public static final long DEFAULT_INTERVAL_MS = 300_000L;
    public static final int DEFAULT_MAX_CAPACITY = 12;

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    public final NamespacedKey keyTrapItem;

    public FishTrapService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
        this.keyTrapItem = new NamespacedKey(plugin, "fish_trap_item");
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("settings.traps.enabled", true);
    }

    public long getIntervalMs() {
        return Math.max(10_000L, plugin.getConfig().getLong("settings.traps.interval-seconds", 300L) * 1000L);
    }

    public int getMaxCapacity() {
        return Math.max(1, Math.min(32, plugin.getConfig().getInt("settings.traps.max-capacity", DEFAULT_MAX_CAPACITY)));
    }

    public static int computePendingCatches(long elapsedMs, long intervalMs, int maxCapacity) {
        long safeInterval = Math.max(1000L, intervalMs);
        int safeCap = Math.max(1, maxCapacity);
        if (elapsedMs <= 0L) return 0;
        long count = elapsedMs / safeInterval;
        return (int) Math.min(safeCap, count);
    }

    public int resolveMaxTraps(@NotNull Player player) {
        if (player.hasPermission("apexsions.fishing.admin") || player.hasPermission("apexsions.fishing.traps.4")) {
            return 4;
        }
        if (player.hasPermission("apexsions.fishing.traps.3")) return 3;
        if (player.hasPermission("apexsions.fishing.traps.2")) return 2;
        return 1;
    }

    public @NotNull ItemStack createTrapItem(int amount) {
        int clamped = Math.max(1, Math.min(16, amount));
        ItemStack stack = new ItemStack(Material.BARREL, clamped);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i><#f59e0b><bold>Perangkap Ikan (Fish Trap)</bold></#f59e0b>"));
            meta.setCustomModelData(TRAP_CMD);
            meta.getPersistentDataContainer().set(keyTrapItem, PersistentDataType.BYTE, (byte) 1);
            meta.lore(List.of(
                    mm.deserialize("<!i><gray>Klik kanan ke <aqua>Air</aqua> atau <gold>Lava</gold> untuk memasang.</gray>"),
                    mm.deserialize("<!i><gray>Menangkap ikan secara pasif (0 lag, maks " + getMaxCapacity() + " ikan)!</gray>"),
                    mm.deserialize("<!i>"),
                    mm.deserialize("<!i><yellow>▸ Kelola & panen di /fish trap</yellow>")
            ));
            stack.setItemMeta(meta);
        }
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().applyTooltipStyle(stack, "royal");
            }
        } catch (Throwable ignored) {}
        return stack;
    }

    public boolean isTrapItem(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.BARREL || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(keyTrapItem, PersistentDataType.BYTE);
    }

    public boolean tryPlaceTrap(@NotNull Player player, @NotNull Block clickedBlock, @NotNull ItemStack heldItem) {
        if (!isEnabled() || !isTrapItem(heldItem)) return false;

        FishingEnvironment env = detectLiquidEnvironment(clickedBlock);
        if (env == null) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<yellow>Pasang Perangkap Ikan langsung pada/di tepi <aqua>Air</aqua> atau <gold>Lava</gold>.</yellow>"));
            return true;
        }

        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        int maxAllowed = resolveMaxTraps(player);
        if (stats.getTraps().size() >= maxAllowed) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Batas Perangkap Ikanmu penuh (" + maxAllowed + " slot).</red> <gray>Ambil dulu via <yellow>/fish trap</yellow>.</gray>"));
            return true;
        }

        // Duplicate position guard
        String worldName = clickedBlock.getWorld().getName();
        for (TrapRecord existing : stats.getTraps()) {
            if (existing.worldName().equals(worldName)
                    && existing.x() == clickedBlock.getX()
                    && existing.y() == clickedBlock.getY()
                    && existing.z() == clickedBlock.getZ()) {
                player.sendMessage(plugin.prefixedMessage("<yellow>Sudah ada perangkap tercatat di koordinat ini.</yellow>"));
                return true;
            }
        }

        long now = System.currentTimeMillis();
        stats.addTrap(new TrapRecord(worldName, clickedBlock.getX(), clickedBlock.getY(), clickedBlock.getZ(), env, now, now, 1));
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());

        if (heldItem.getAmount() <= 1) {
            heldItem.setAmount(0);
        } else {
            heldItem.setAmount(heldItem.getAmount() - 1);
        }

        Location fx = clickedBlock.getLocation().add(0.5, 1.0, 0.5);
        clickedBlock.getWorld().spawnParticle(
                env == FishingEnvironment.LAVA ? Particle.FLAME : Particle.SPLASH, fx, 14, 0.35, 0.2, 0.35, 0.05);
        player.playSound(fx, Sound.BLOCK_BARREL_OPEN, 0.9f, 1.15f);
        player.sendMessage(plugin.prefixedMessage("<green><bold>Perangkap Dipasang!</bold></green> <gray>Mode <"
                + env.getAccentHex() + ">" + env.getDisplayName() + "</" + env.getAccentHex()
                + ">. Panen kapan saja di <yellow>/fish trap</yellow>.</gray>"));
        return true;
    }

    private @Nullable FishingEnvironment detectLiquidEnvironment(@NotNull Block clicked) {
        Material m = clicked.getType();
        if (m == Material.LAVA) return FishingEnvironment.LAVA;
        if (m == Material.WATER) return FishingEnvironment.WATER;
        // Check directly above and 4 horizontal neighbors
        Block[] check = {
                clicked.getRelative(0, 1, 0),
                clicked.getRelative(1, 0, 0),
                clicked.getRelative(-1, 0, 0),
                clicked.getRelative(0, 0, 1),
                clicked.getRelative(0, 0, -1),
                clicked.getRelative(0, -1, 0)
        };
        for (Block b : check) {
            if (b.getType() == Material.LAVA) return FishingEnvironment.LAVA;
            if (b.getType() == Material.WATER) return FishingEnvironment.WATER;
        }
        return null;
    }

    public int harvestTrap(@NotNull Player player, int trapIndex) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (trapIndex < 0 || trapIndex >= stats.getTraps().size()) return 0;
        TrapRecord trap = stats.getTraps().get(trapIndex);
        long now = System.currentTimeMillis();
        long interval = getIntervalMs();
        int pending = computePendingCatches(now - trap.lastCollectEpochMs(), interval, getMaxCapacity());
        if (pending <= 0) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.85f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<yellow>Perangkap ini belum menangkap ikan. Tunggu sebentar lagi.</yellow>"));
            return 0;
        }

        World w = Bukkit.getWorld(trap.worldName());
        FishingZone zone = w != null && plugin.getZoneManager() != null
                ? plugin.getZoneManager().getZoneAt(new Location(w, trap.x() + 0.5, trap.y() + 0.5, trap.z() + 0.5))
                : null;

        long totalEntropy = 0L;
        int entLvl = stats.getSkillLevel(FishingSkill.ENTROPY_HARVESTER.getId());
        double entMult = 1.0 + FishingSkill.ENTROPY_HARVESTER.getTotalBonus(entLvl);
        if (plugin.getGearService() != null) {
            entMult += plugin.getGearService().getPlayerSetBonus(player).entropyBonus();
        }

        int delivered = 0;
        for (int i = 0; i < pending; i++) {
            LootGenerator.CatchResult res = plugin.getLootGenerator().generateCatch(player, null, zone, trap.environment());
            if (res == null) continue;
            FishLeapAnimator.deliverSafely(player, res.item, plugin);
            delivered++;
            if (res.isFish) {
                stats.recordCatch(res.lootItem.getId(), res.lootItem.getDisplayName(), res.weightKg, res.isSecret);
                totalEntropy += Math.round(LootGenerator.calculateCatchEntropy(res.lootItem.getRarity(), false) * entMult * 0.65);
            }
        }

        stats.addEntropy(totalEntropy);
        long advanceMs = (long) pending * interval;
        long nextLast = Math.min(now, trap.lastCollectEpochMs() + advanceMs);
        stats.replaceTrap(trapIndex, trap.withLastCollectEpochMs(nextLast));
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.85f, 1.3f);
        player.sendMessage(plugin.prefixedMessage("<green><bold>Panen Perangkap!</bold></green> <gray>Mendapat <yellow>"
                + delivered + " hasil tangkapan</yellow> & <light_purple>+" + totalEntropy + " Entropy</light_purple>.</gray>"));
        return delivered;
    }

    public int harvestAllTraps(@NotNull Player player) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        int total = 0;
        for (int i = 0; i < stats.getTraps().size(); i++) {
            TrapRecord t = stats.getTraps().get(i);
            if (computePendingCatches(System.currentTimeMillis() - t.lastCollectEpochMs(), getIntervalMs(), getMaxCapacity()) > 0) {
                total += harvestTrap(player, i);
            }
        }
        if (total == 0) {
            player.sendMessage(plugin.prefixedMessage("<gray>Belum ada perangkap yang siap dipanen.</gray>"));
        }
        return total;
    }

    public boolean pickupTrap(@NotNull Player player, int trapIndex) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        TrapRecord removed = stats.removeTrapAtIndex(trapIndex);
        if (removed == null) return false;
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        FishLeapAnimator.deliverSafely(player, createTrapItem(1), plugin);
        player.playSound(player.getLocation(), Sound.BLOCK_BARREL_CLOSE, 0.9f, 1.0f);
        player.sendMessage(plugin.prefixedMessage("<aqua>Perangkap Ikan diambil kembali ke tasmu.</aqua>"));
        return true;
    }
}
