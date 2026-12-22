package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.economy.api.ApexsionsEconomyAPI;
import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingEnvironment;
import com.apexsions.fishing.model.FishingLootItem;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * PyroFishingPro-inspired Prime Fish (1.5x sell price) & Rotating Delivery Contracts (/fish delivery).
 * Rotates deterministically every 6 hours with zero disk state needed.
 */
public class PrimeFishDeliveryService {

    public static final long ROTATION_MS = 6L * 3600_000L;
    public static final double PRIME_MULTIPLIER = 1.5;

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private long lastAnnouncedBucket = -1L;
    private BukkitTask rotationTask;

    public record DeliveryContract(
            int index,
            String claimKey,
            String fishId,
            String displayName,
            Material icon,
            int customModelData,
            FishingEnvironment environment,
            int requiredCount,
            long rupiahReward,
            long entropyReward,
            int baitReward
    ) {}

    public PrimeFishDeliveryService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("settings.prime-delivery.enabled", true);
    }

    public static long getCurrentRotationBucket(long epochMs) {
        return Math.max(0L, epochMs / ROTATION_MS);
    }

    public long getSecondsUntilNextRotation(long nowEpochMs) {
        long bucket = getCurrentRotationBucket(nowEpochMs);
        long nextMs = (bucket + 1L) * ROTATION_MS;
        return Math.max(0L, (nextMs - nowEpochMs) / 1000L);
    }

    public static @NotNull List<String> computePrimeFishIds(long bucket, @NotNull List<FishingLootItem> pool) {
        if (pool.isEmpty()) return List.of();
        List<FishingLootItem> water = new ArrayList<>();
        List<FishingLootItem> exotic = new ArrayList<>();
        for (FishingLootItem item : pool) {
            if (!item.isFish()) continue;
            if (item.getRarity() == FishRarity.SECRET) continue;
            if (item.getEnvironment() == FishingEnvironment.LAVA || item.getEnvironment() == FishingEnvironment.VOID) {
                exotic.add(item);
            } else {
                water.add(item);
            }
        }
        Random rng = new Random(bucket * 0x9E3779B97F4A7C15L ^ 0x5A5A5A5AL);
        List<String> out = new ArrayList<>(2);
        if (!water.isEmpty()) {
            out.add(water.get(rng.nextInt(water.size())).getId().toLowerCase(Locale.ROOT));
        }
        if (!exotic.isEmpty()) {
            String pick = exotic.get(rng.nextInt(exotic.size())).getId().toLowerCase(Locale.ROOT);
            if (!out.contains(pick)) out.add(pick);
        }
        if (out.size() < 2 && pool.size() >= 2) {
            for (FishingLootItem it : pool) {
                String id = it.getId().toLowerCase(Locale.ROOT);
                if (!out.contains(id) && it.getRarity() != FishRarity.SECRET) {
                    out.add(id);
                    if (out.size() >= 2) break;
                }
            }
        }
        return out;
    }

    public static @NotNull List<DeliveryContract> buildContractsForBucket(long bucket, @NotNull List<FishingLootItem> pool) {
        List<FishingLootItem> eligible = new ArrayList<>();
        for (FishingLootItem item : pool) {
            if (item.isFish() && item.getRarity().getTierOrder() <= 4) {
                eligible.add(item);
            }
        }
        if (eligible.isEmpty()) return List.of();

        Random rng = new Random(bucket * 0xBF58476D1CE4E5B9L ^ 0x94D049BB133111EBL);
        List<FishingLootItem> copy = new ArrayList<>(eligible);
        List<DeliveryContract> contracts = new ArrayList<>(3);
        int count = Math.min(3, copy.size());
        for (int i = 0; i < count; i++) {
            FishingLootItem picked = copy.remove(rng.nextInt(copy.size()));
            int req = switch (picked.getRarity()) {
                case COMMON -> 3;
                case UNCOMMON -> 2;
                case RARE -> 1;
                default -> 1;
            };
            long rp = Math.max(1500L, Math.round(picked.getBasePrice() * req * 2.6));
            long ent = switch (picked.getRarity()) {
                case COMMON -> 90L;
                case UNCOMMON -> 160L;
                case RARE -> 280L;
                default -> 450L;
            };
            int bait = switch (picked.getRarity()) {
                case COMMON -> 10;
                case UNCOMMON -> 15;
                case RARE -> 25;
                default -> 35;
            };
            contracts.add(new DeliveryContract(
                    i,
                    "deliv_" + bucket + "_" + i,
                    picked.getId().toLowerCase(Locale.ROOT),
                    picked.getDisplayName(),
                    picked.getMaterial(),
                    picked.getCustomModelData(),
                    picked.getEnvironment(),
                    req,
                    rp,
                    ent,
                    bait
            ));
        }
        return contracts;
    }

    public @NotNull List<String> getPrimeFishIds() {
        return getPrimeFishIds(System.currentTimeMillis());
    }

    public @NotNull List<String> getPrimeFishIds(long epochMs) {
        return computePrimeFishIds(getCurrentRotationBucket(epochMs), plugin.getLootGenerator().getAllFishSpecies());
    }

    public double getPrimePriceMultiplier(@Nullable String fishId) {
        return getPrimePriceMultiplier(fishId, System.currentTimeMillis());
    }

    public double getPrimePriceMultiplier(@Nullable String fishId, long epochMs) {
        if (!isEnabled() || fishId == null || fishId.isBlank()) return 1.0;
        String key = fishId.toLowerCase(Locale.ROOT);
        return getPrimeFishIds(epochMs).contains(key) ? PRIME_MULTIPLIER : 1.0;
    }

    public @NotNull List<DeliveryContract> getActiveContracts() {
        return buildContractsForBucket(
                getCurrentRotationBucket(System.currentTimeMillis()),
                plugin.getLootGenerator().getAllFishSpecies()
        );
    }

    public boolean completeContract(@NotNull Player player, int contractIndex) {
        List<DeliveryContract> contracts = getActiveContracts();
        if (contractIndex < 0 || contractIndex >= contracts.size()) return false;
        DeliveryContract c = contracts.get(contractIndex);

        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (stats.hasClaimedDelivery(c.claimKey())) {
            player.sendMessage(plugin.prefixedMessage("<yellow>Kontrak pengiriman ini sudah kamu klaim pada rotasi ini.</yellow>"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            return false;
        }

        if (!ApexsionsEconomyProvider.isAvailable()) {
            player.sendMessage(plugin.prefixedMessage("<red>Sistem ekonomi sedang tidak tersedia. Kontrak ditunda.</red>"));
            return false;
        }

        PlayerInventory inv = player.getInventory();
        int available = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && !item.getType().isAir()
                    && c.fishId().equalsIgnoreCase(plugin.getLootGenerator().getFishId(item))) {
                available += item.getAmount();
            }
        }
        if (available < c.requiredCount()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Ikan kurang!</red> <gray>Butuh <yellow>"
                    + c.requiredCount() + "x</yellow> </gray>" + c.displayName()
                    + "<gray> (kamu punya <white>" + available + "</white>).</gray>"));
            return false;
        }

        // Deposit reward BEFORE consuming fish
        try {
            ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();
            if (eco.getCurrency("rupiah") == null) {
                player.sendMessage(plugin.prefixedMessage("<red>Mata uang Rupiah sedang tidak aktif.</red>"));
                return false;
            }
            eco.deposit(player.getUniqueId(), "rupiah", c.rupiahReward());
        } catch (Throwable t) {
            plugin.getLogger().warning("Gagal deposit reward delivery: " + t.getMessage());
            player.sendMessage(plugin.prefixedMessage("<red>Gagal menyetor hadiah kontrak. Ikan tetap aman.</red>"));
            return false;
        }

        int remaining = c.requiredCount();
        for (int i = 0; i < 36 && remaining > 0; i++) {
            ItemStack item = inv.getItem(i);
            if (item == null || item.getType().isAir()) continue;
            if (!c.fishId().equalsIgnoreCase(plugin.getLootGenerator().getFishId(item))) continue;
            int take = Math.min(remaining, item.getAmount());
            if (take >= item.getAmount()) {
                inv.setItem(i, null);
            } else {
                item.setAmount(item.getAmount() - take);
            }
            remaining -= take;
        }

        stats.markDeliveryClaimed(c.claimKey());
        stats.addEntropy(c.entropyReward());
        stats.addVirtualBait(c.baitReward());
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());

        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.25f);
        player.sendMessage(plugin.prefixedMessage("<green><bold>Kontrak Selesai!</bold></green> <gray>Hadiah:</gray> "
                + "<gold>Rp " + String.format("%,d", c.rupiahReward()) + "</gold> <dark_gray>·</dark_gray> "
                + "<light_purple>+" + c.entropyReward() + " Entropy</light_purple> <dark_gray>·</dark_gray> "
                + "<yellow>+" + c.baitReward() + " Umpan</yellow>"));

        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().sendToast(
                        player, "challenge",
                        new ItemStack(c.icon()),
                        "<gold><bold>Kontrak Selesai!</bold></gold>",
                        "<green>Rp " + String.format("%,d", c.rupiahReward()) + " · +" + c.entropyReward() + " Entropy</green>"
                );
            }
        } catch (Throwable ignored) {}
        return true;
    }

    public void startScheduler() {
        stopScheduler();
        if (!plugin.isEnabled()) return;
        this.lastAnnouncedBucket = getCurrentRotationBucket(System.currentTimeMillis());
        this.rotationTask = Bukkit.getScheduler().runTaskTimer(plugin, this::checkRollover, 20L * 60L, 20L * 60L);
    }

    private void checkRollover() {
        if (!isEnabled() || Bukkit.getServer() == null) return;
        long bucket = getCurrentRotationBucket(System.currentTimeMillis());
        if (lastAnnouncedBucket >= 0L && bucket != lastAnnouncedBucket) {
            lastAnnouncedBucket = bucket;
            List<String> primes = getPrimeFishIds(System.currentTimeMillis());
            StringBuilder names = new StringBuilder();
            for (String id : primes) {
                FishingLootItem info = plugin.getLootGenerator().getFishById(id);
                if (info != null) {
                    if (!names.isEmpty()) names.append(" & ");
                    names.append(info.getDisplayName());
                }
            }
            if (names.isEmpty()) return;
            Bukkit.broadcast(plugin.prefixedMessage(
                    "<gold><bold>Rotasi Primadona 1.5x!</bold></gold> <gray>Ikan harga x1.5 saat ini: </gray>"
                            + names + "<gray> (<yellow>/fish delivery</yellow>)</gray>"));
            try {
                if (ApexsionsCoreProvider.isAvailable()) {
                    ApexsionsCoreProvider.get().broadcastToast(
                            "goal",
                            new ItemStack(Material.GOLD_INGOT),
                            "<gold><bold>Ikan Primadona 1.5x!</bold></gold>",
                            "<yellow>Cek kontrak baru di /fish delivery</yellow>",
                            false,
                            "prime_" + bucket
                    );
                }
            } catch (Throwable ignored) {}
        }
    }

    public void stopScheduler() {
        if (rotationTask != null) {
            rotationTask.cancel();
            rotationTask = null;
        }
    }

    public void shutdownSync() {
        stopScheduler();
    }
}
