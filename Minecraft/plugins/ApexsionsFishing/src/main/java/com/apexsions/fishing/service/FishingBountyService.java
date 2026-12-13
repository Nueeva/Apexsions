package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingLootItem;
import com.apexsions.fishing.model.PlayerFishingStats;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Angler Daily Bounties / Pesanan Ikan Harian (/fish bounty).
 * Rotates 3 deterministic daily fish delivery contracts in Asia/Jakarta time (UTC+7),
 * rewarding Rupiah (~2.5x value), Core XP, and Virtual Bait quotas.
 */
public class FishingBountyService {

    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public FishingBountyService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public @NotNull String getTodayKey() {
        return LocalDate.now(WIB).toString();
    }

    public @NotNull List<DailyBounty> getTodayBounties() {
        return generateBountiesForDate(LocalDate.now(WIB), plugin.getLootGenerator().getAllFishSpecies());
    }

    public static @NotNull List<DailyBounty> generateBountiesForDate(@NotNull LocalDate date,
                                                                     @NotNull List<FishingLootItem> allSpecies) {
        List<FishingLootItem> commonPool = allSpecies.stream()
                .filter(f -> f.getRarity() == FishRarity.COMMON || f.getRarity() == FishRarity.UNCOMMON)
                .toList();
        List<FishingLootItem> rarePool = allSpecies.stream()
                .filter(f -> f.getRarity() == FishRarity.RARE)
                .toList();
        List<FishingLootItem> epicPool = allSpecies.stream()
                .filter(f -> f.getRarity() == FishRarity.EPIC)
                .toList();

        Random rng = new Random(date.toEpochDay() * 31_337L + 9_719L);
        List<DailyBounty> result = new ArrayList<>(3);
        String dateKey = date.toString();

        if (!commonPool.isEmpty()) {
            FishingLootItem pick = commonPool.get(rng.nextInt(commonPool.size()));
            int qty = 3 + rng.nextInt(3); // 3..5 ekor
            long rewardRp = Math.max(1500L, Math.round(pick.getBasePrice() * qty * 2.8));
            result.add(new DailyBounty(
                    dateKey + ":0", 0, "Pesanan Pasar Harian", pick, qty, 0.0, rewardRp, 140L, 20
            ));
        }
        if (!rarePool.isEmpty()) {
            FishingLootItem pick = rarePool.get(rng.nextInt(rarePool.size()));
            double minWeight = Math.round((pick.getMinWeight() + (pick.getMaxWeight() - pick.getMinWeight()) * 0.35) * 10.0) / 10.0;
            long rewardRp = Math.max(4500L, Math.round(pick.getBasePrice() * 3.0));
            result.add(new DailyBounty(
                    dateKey + ":1", 1, "Pesanan Koki Kerajaan", pick, 1, minWeight, rewardRp, 300L, 40
            ));
        }
        if (!epicPool.isEmpty()) {
            FishingLootItem pick = epicPool.get(rng.nextInt(epicPool.size()));
            long rewardRp = Math.max(12000L, Math.round(pick.getBasePrice() * 2.8));
            result.add(new DailyBounty(
                    dateKey + ":2", 2, "Pesanan Kolektor Agung", pick, 1, 0.0, rewardRp, 600L, 75
            ));
        }
        return result;
    }

    public int countMatchingFishInInventory(@NotNull Player player, @NotNull DailyBounty bounty) {
        int found = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (matchesBounty(item, bounty)) {
                found += item.getAmount();
            }
        }
        return found;
    }

    public boolean matchesBounty(@org.jetbrains.annotations.Nullable ItemStack item, @NotNull DailyBounty bounty) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        var pdc = meta.getPersistentDataContainer();
        String fishId = pdc.get(plugin.getLootGenerator().keyFishId, PersistentDataType.STRING);
        if (fishId == null || !fishId.equalsIgnoreCase(bounty.targetFish().getId())) {
            return false;
        }
        if (bounty.minWeightKg() > 0.0) {
            double weight = pdc.getOrDefault(plugin.getLootGenerator().keyFishWeight, PersistentDataType.DOUBLE, 0.0);
            return weight + 1e-6 >= bounty.minWeightKg();
        }
        return true;
    }

    public boolean claimBounty(@NotNull Player player, @NotNull DailyBounty bounty) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (stats.hasClaimedBounty(bounty.claimKey())) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<yellow>Pesanan ini sudah Anda selesaikan hari ini.</yellow>"));
            return false;
        }

        int have = countMatchingFishInInventory(player, bounty);
        if (have < bounty.requiredCount()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Ikan di tas belum mencukupi</red> <gray>("
                    + have + "/" + bounty.requiredCount() + ").</gray>"));
            return false;
        }

        // Consume matching fish items cleanly from storage inventory
        int toRemove = bounty.requiredCount();
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length && toRemove > 0; i++) {
            ItemStack item = contents[i];
            if (!matchesBounty(item, bounty)) continue;
            int amt = item.getAmount();
            if (amt <= toRemove) {
                toRemove -= amt;
                contents[i] = null;
            } else {
                item.setAmount(amt - toRemove);
                toRemove = 0;
            }
        }
        player.getInventory().setStorageContents(contents);

        // Mark claimed & pay rewards
        stats.markBountyClaimed(bounty.claimKey());
        stats.addVirtualBait(bounty.rewardBait());
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());

        try {
            if (ApexsionsEconomyProvider.isAvailable()) {
                ApexsionsEconomyProvider.get().deposit(player.getUniqueId(), "rupiah", bounty.rewardRupiah());
            }
        } catch (Throwable ignored) {}
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().addXp(player.getUniqueId(), bounty.rewardCoreXp(), XpSource.FISHING);
            }
        } catch (Throwable ignored) {}

        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.25f);
        player.sendMessage(plugin.prefixedMessage(
                "<green><bold>Pesanan Selesai!</bold></green> <gray>Hadiah diterima: <gold>Rp "
                        + String.format("%,d", bounty.rewardRupiah())
                        + "</gold>, <aqua>+" + bounty.rewardCoreXp() + " XP</aqua>, <yellow>+"
                        + bounty.rewardBait() + " Umpan</yellow>.</gray>"));
        return true;
    }

    public record DailyBounty(
            String claimKey,
            int index,
            String title,
            FishingLootItem targetFish,
            int requiredCount,
            double minWeightKg,
            long rewardRupiah,
            long rewardCoreXp,
            int rewardBait
    ) {
        public String formatWeightReq() {
            return minWeightKg > 0.0 ? String.format(Locale.US, ">= %.1f kg", minWeightKg) : "Bebas";
        }
    }
}
