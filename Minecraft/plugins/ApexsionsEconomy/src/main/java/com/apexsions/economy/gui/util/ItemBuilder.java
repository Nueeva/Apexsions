package com.apexsions.economy.gui.util;

import com.apexsions.economy.util.ColorUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class ItemBuilder {

    private final ItemStack itemStack;
    private final ItemMeta meta;

    public ItemBuilder(Material material) {
        this.itemStack = new ItemStack(material != null ? material : Material.STONE);
        this.meta = itemStack.getItemMeta();
    }

    public ItemBuilder(Material material, int amount) {
        this.itemStack = new ItemStack(material != null ? material : Material.STONE, amount);
        this.meta = itemStack.getItemMeta();
    }

    public ItemBuilder(ItemStack item) {
        this.itemStack = (item != null && item.getType() != Material.AIR) ? item.clone() : new ItemStack(Material.STONE);
        this.meta = itemStack.getItemMeta();
    }

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    public ItemBuilder name(String name) {
        if (meta != null && name != null) {
            meta.setDisplayName(ColorUtil.colorize(name));
        }
        return this;
    }

    public ItemBuilder name(Component name) {
        if (meta != null && name != null) {
            meta.displayName(name.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        }
        return this;
    }

    public ItemBuilder miniName(String miniMessage) {
        if (meta != null && miniMessage != null) {
            meta.displayName(MINI_MESSAGE.deserialize(miniMessage)
                    .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        }
        return this;
    }

    public ItemBuilder lore(List<String> lore) {
        if (meta != null && lore != null) {
            meta.setLore(ColorUtil.colorize(lore));
        }
        return this;
    }

    public ItemBuilder loreComponents(List<Component> lore) {
        if (meta != null && lore != null) {
            List<Component> clean = new ArrayList<>(lore.size());
            for (Component line : lore) {
                clean.add(line.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            }
            meta.lore(clean);
        }
        return this;
    }

    public ItemBuilder miniLore(List<String> miniMessageLines) {
        if (meta != null && miniMessageLines != null) {
            List<Component> components = new ArrayList<>(miniMessageLines.size());
            for (String line : miniMessageLines) {
                if (line == null || line.isBlank()) {
                    components.add(Component.empty());
                } else {
                    components.add(MINI_MESSAGE.deserialize(line)
                            .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
                }
            }
            meta.lore(components);
        }
        return this;
    }

    public ItemBuilder addLoreLine(String line) {
        if (meta != null && line != null) {
            List<String> currentLore = meta.getLore();
            if (currentLore == null) currentLore = new ArrayList<>();
            currentLore.add(ColorUtil.colorize(line));
            meta.setLore(currentLore);
        }
        return this;
    }

    public ItemBuilder flags(ItemFlag... flags) {
        if (meta != null) {
            meta.addItemFlags(flags);
        }
        return this;
    }

    public ItemBuilder hideAttributes() {
        if (meta != null) {
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE);
        }
        return this;
    }

    public ItemBuilder skullOwner(org.bukkit.OfflinePlayer offlinePlayer) {
        if (meta instanceof org.bukkit.inventory.meta.SkullMeta skullMeta && offlinePlayer != null) {
            skullMeta.setOwningPlayer(offlinePlayer);
        }
        return this;
    }

    public ItemStack build() {
        if (meta != null) {
            itemStack.setItemMeta(meta);
        }
        return itemStack;
    }
}
