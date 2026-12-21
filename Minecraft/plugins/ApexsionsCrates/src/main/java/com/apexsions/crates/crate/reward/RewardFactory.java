package com.apexsions.crates.crate.reward;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import com.apexsions.crates.CratesPlugin;
import com.apexsions.crates.api.crate.Reward;
import com.apexsions.crates.api.crate.RewardType;
import com.apexsions.crates.crate.impl.Crate;
import com.apexsions.crates.crate.impl.Rarity;
import com.apexsions.crates.crate.limit.CooldownMode;
import com.apexsions.crates.crate.limit.LimitValues;
import com.apexsions.crates.crate.reward.impl.CommandReward;
import com.apexsions.crates.crate.reward.impl.ItemReward;
import com.apexsions.crates.util.ItemHelper;
import com.apexsions.crates.util.CrateUtils;
import su.nightexpress.nightcore.bridge.item.AdaptedItem;
import su.nightexpress.nightcore.config.FileConfig;
import su.nightexpress.nightcore.util.ItemUtil;
import su.nightexpress.nightcore.util.Lists;

public class RewardFactory {

    @NotNull
    public static Reward read(@NotNull CratesPlugin plugin, @NotNull Crate crate, @NotNull String id, @NotNull FileConfig config, @NotNull String path) {
        // ------- CONVERT ITEM - START -------
        if (config.contains(path + ".Preview")) {
            ItemStack previewItem = config.getItemEncoded(path + ".Preview");
            if (previewItem == null) previewItem = new ItemStack(Material.BARRIER);

            AdaptedItem item = ItemHelper.vanilla(previewItem);
            ItemHelper.write(config, path + ".PreviewData", item);
            config.remove(path + ".Preview");
        }
        // ------- CONVERT ITEM - END -------

        // ------- CONVERT LIMITS - START -------
        if (config.contains(path + ".Win_Limits")) {
            int winLimitAmount = config.getInt(path + ".Win_Limits.Amount", -1);
            long winLimitCooldown = config.getLong(path + ".Win_Limits.Cooldown", 0L);

            LimitValues winLimit = new LimitValues(winLimitAmount > 0, CooldownMode.CUSTOM, winLimitAmount, -1, winLimitCooldown, 0);
            winLimit.write(config, path + ".Win_Limit.Player");

            config.remove(path + ".Win_Limits");
        }
        // ------- CONVERT LIMITS - END -------


        // ------- CONVERT TYPE - START -------
        if (!config.contains(path + ".Type")) {
            if (!config.getStringList(path + ".Commands").isEmpty()) {
                config.set(path + ".Type", RewardType.COMMAND.name());
                config.remove(path + ".Items");
            }
            else {
                config.set(path + ".Type", RewardType.ITEM.name());
                config.remove(path + ".Commands");
                //config.remove(path + ".PreviewData");
            }
        }
        // ------- CONVERT TYPE - END -------

        String rarityId = String.valueOf(config.getString(path + ".Rarity"));
        Rarity rarity = plugin.getCrateManager().getRarity(rarityId);
        if (rarity == null) {
            plugin.error("Invalid rarity '" + rarityId + "', fallback to default rarity. Caused by '" + config.getFile().getName() + "' -> '" + path + "'.");
            rarity = plugin.getCrateManager().getMostCommonRarity().orElseThrow(() ->
                new IllegalStateException("No rarities configured; cannot resolve a fallback rarity. Caused by '" + config.getFile().getName() + "' -> '" + path + "'."));
        }

        RewardType type = config.getEnum(path + ".Type", RewardType.class, RewardType.ITEM);

        Reward reward = create(plugin, crate, id, rarity, type);
        reward.load(config, path);
        return reward;
    }

    @NotNull
    public static Reward wizardCreation(@NotNull CratesPlugin plugin, @NotNull Crate crate, @NotNull ItemStack source, @NotNull RewardType type, @NotNull AdaptedItem item) {
        String id = CrateUtils.generateRewardID(crate, source);
        Rarity rarity = plugin.getCrateManager().getMostCommonRarity().orElseThrow(() ->
            new IllegalStateException("Cannot create reward: no rarities are configured."));
        Reward reward = create(plugin, crate, id, rarity, type);

        if (reward instanceof ItemReward itemReward) {
            itemReward.setItems(Lists.newList(item));
        }
        else if (reward instanceof CommandReward commandReward) {
            commandReward.setPreview(item);
            commandReward.setName(ItemUtil.getNameSerialized(source));
            commandReward.setDescription(ItemUtil.getLoreSerialized(source));
        }

        return reward;
    }

    @NotNull
    public static Reward create(@NotNull CratesPlugin plugin,
                                @NotNull Crate crate,
                                @NotNull String id,
                                @NotNull Rarity rarity,
                                @NotNull RewardType type) {
        return switch (type) {
            case ITEM -> new ItemReward(plugin, crate, id, rarity);
            case COMMAND -> new CommandReward(plugin, crate, id, rarity);
        };
    }
}
