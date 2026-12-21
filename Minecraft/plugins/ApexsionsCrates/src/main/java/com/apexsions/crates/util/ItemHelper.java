package com.apexsions.crates.util;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import su.nightexpress.nightcore.bridge.item.AdaptedItem;
import su.nightexpress.nightcore.config.FileConfig;
import su.nightexpress.nightcore.integration.item.ItemBridge;
import su.nightexpress.nightcore.integration.item.ItemProviderKeys;
import su.nightexpress.nightcore.integration.item.bukkit.BukkitItem;
import su.nightexpress.nightcore.integration.item.codec.AdaptedItemCodec;
import su.nightexpress.nightcore.util.ItemTag;
import su.nightexpress.nightcore.util.Version;

import java.util.Optional;

public class ItemHelper {

    @NotNull
    public static AdaptedItem readOrPlaceholder(@NotNull FileConfig config, @NotNull String path) {
        return read(config, path).orElse(vanilla(CrateUtils.getQuestionStack()));
    }

    @NotNull
    public static Optional<AdaptedItem> read(@NotNull FileConfig config, @NotNull String path) {
        String oldType = config.getString(path + ".Type");
        if (oldType != null) {
            AdaptedItem adaptedItem = null;

            if (oldType.equalsIgnoreCase("vanilla")) {
                String itemTag = config.getString(path + ".ItemTag");
                if (itemTag != null) {
                    ItemTag tag = new ItemTag(itemTag, Version.MC_1_21.getDataVersion());
                    config.set(path + ".Tag", tag);
                    config.remove(path + ".ItemTag");
                }

                if (config.contains(path + ".Tag")) {
                    ItemTag tag = ItemTag.read(config, path + ".Tag");
                    adaptedItem = new BukkitItem(tag);
                    config.remove(path + ".Tag");
                }
            }
            else if (oldType.equalsIgnoreCase("custom")) {
                String handlerName = config.getString(path + ".Handler", "null");
                String itemId = config.getString(path + ".ItemId", "null");
                int amount = config.getInt(path + ".Amount");

                config.remove(path + ".Handler");
                config.remove(path + ".ItemId");
                config.remove(path + ".Amount");

                config.set(path + ".Provider", handlerName);
                config.set(path + ".Data.ID", itemId);
                config.set(path + ".Data.Amount", amount);
            }

            config.remove(path + ".Type");

            if (adaptedItem != null) {
                write(config, path, adaptedItem);
            }
        }

        if (!config.contains(path)) return Optional.empty();
        return Optional.of(AdaptedItemCodec.read(config, path));
    }

    public static void write(@NotNull FileConfig config, @NotNull String path, @NotNull AdaptedItem item) {
        AdaptedItemCodec.write(config, path, item);
    }

    public static boolean isVanilla(@NotNull AdaptedItem item) {
        return ItemProviderKeys.BUKKIT.equalsIgnoreCase(item.getProviderId());
    }

    public static boolean isCustom(@NotNull AdaptedItem item) {
        return !isVanilla(item);
    }

    @NotNull
    public static ItemStack toItemStack(@NotNull AdaptedItem item) {
        return item.itemStack().orElse(CrateUtils.getQuestionStack());
    }

    public static boolean isCustom(@NotNull ItemStack itemStack) {
        return ItemBridge.isAvailable() && !ItemBridge.get().isBukkitOnly(itemStack);
    }

    @NotNull
    public static AdaptedItem vanilla(@NotNull ItemStack itemStack) {
        return new BukkitItem(ItemTag.of(itemStack));
    }

    @NotNull
    public static AdaptedItem adapt(@NotNull ItemStack itemStack) {
        if (ItemBridge.isAvailable()) {
            AdaptedItem item = ItemBridge.get().adapt(itemStack).orElse(null);
            if (item != null && item.isValid()) return item;
        }
        return vanilla(itemStack);
    }

    @NotNull
    public static AdaptedItem adapt(@NotNull ItemStack itemStack, boolean allowCustoms) {
        return allowCustoms ? adapt(itemStack) : vanilla(itemStack);
    }
}
