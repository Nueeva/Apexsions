package com.apexsions.chat.emoji;

import com.apexsions.chat.ApexsionsChatPlugin;
import com.apexsions.core.api.ApexsionsCoreAPI;
import com.apexsions.core.api.ApexsionsCoreProvider;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 27-slot Painted /emoji Picker Palette GUI showing all 16 Apexsions V5.5 chat emojis.
 * Clicking an emoji prints a one-click chat insertion shortcut so players never have to memorize codes.
 */
public class EmojiPickerGUI implements InventoryHolder {

    private static final int[] EMOJI_SLOTS = {
            0, 1, 2, 3, 4, 5, 6, 7,
            9, 10, 11, 12, 13, 14, 15, 16
    };
    private static final int SLOT_INFO = 8;
    private static final int SLOT_CLOSE = 22;

    private final ApexsionsChatPlugin plugin;
    private final Player player;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<Integer, ChatEmojiRegistry.EmojiEntry> slotMap = new HashMap<>();

    public EmojiPickerGUI(@NotNull ApexsionsChatPlugin plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.viewerHasPack = plugin.getApexsionsCoreHook() != null
                && plugin.getApexsionsCoreHook().hasCustomResourcePack(player.getUniqueId());

        Component title = resolveTitle();
        this.inventory = Bukkit.createInventory(this, 27, title);
        render();
    }

    private Component resolveTitle() {
        try {
            ApexsionsCoreAPI api = ApexsionsCoreProvider.get();
            if (api != null) {
                return api.buildPaintedMenuTitle(
                        "emoji",
                        "<#1e293b><bold>Palet Emoji Chat Apexsions</bold></#1e293b>",
                        player.getUniqueId()
                );
            }
        } catch (Throwable ignored) {}
        return mm.deserialize("<#1e293b><bold>Palet Emoji Chat Apexsions</bold></#1e293b>");
    }

    private ItemStack createFiller(Material fallbackGlass) {
        try {
            ApexsionsCoreAPI api = ApexsionsCoreProvider.get();
            if (api != null) {
                return api.createMenuFiller(player.getUniqueId(), fallbackGlass);
            }
        } catch (Throwable ignored) {}
        ItemStack glass = new ItemStack(fallbackGlass);
        ItemMeta meta = glass.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.empty());
            glass.setItemMeta(meta);
        }
        return glass;
    }

    public void open() {
        render();
        player.openInventory(inventory);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.55f, 1.2f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void render() {
        inventory.clear();
        slotMap.clear();

        ItemStack filler = createFiller(Material.PURPLE_STAINED_GLASS_PANE);
        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, filler);
        }

        List<ChatEmojiRegistry.EmojiEntry> all = ChatEmojiRegistry.getAll();
        for (int i = 0; i < all.size() && i < EMOJI_SLOTS.length; i++) {
            int slot = EMOJI_SLOTS[i];
            ChatEmojiRegistry.EmojiEntry entry = all.get(i);
            slotMap.put(slot, entry);

            ItemStack item = new ItemStack(entry.displayIcon());
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                Component preview = ChatEmojiRegistry.renderSingleEmoji(entry, viewerHasPack);
                meta.displayName(mm.deserialize("<!i><#f5c542><bold>" + entry.code() + "</bold></#f5c542> <dark_gray>·</dark_gray> ")
                        .append(preview));
                List<Component> lore = new ArrayList<>();
                lore.add(mm.deserialize("<!i><gray>Nama:</gray> <white>" + entry.label() + "</white>"));
                lore.add(mm.deserialize("<!i><gray>Ketik langsung di chat:</gray> <aqua>" + entry.code() + "</aqua>"));
                lore.add(Component.empty());
                lore.add(mm.deserialize("<!i><yellow>Klik untuk menyalin ke kotak chat!</yellow>"));
                meta.lore(lore);
                meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
                item.setItemMeta(meta);
            }
            inventory.setItem(slot, item);
        }

        // Slot 8: Info Book
        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta infoMeta = info.getItemMeta();
        if (infoMeta != null) {
            infoMeta.displayName(mm.deserialize("<!i><#c084fc><bold>Cara Pakai Emoji</bold></#c084fc>"));
            infoMeta.lore(List.of(
                    mm.deserialize("<!i><gray>Ketik kode seperti <aqua>:gg:</aqua> atau <aqua>:fire:</aqua></gray>"),
                    mm.deserialize("<!i><gray>di pesan chat mana saja!</gray>"),
                    Component.empty(),
                    mm.deserialize("<!i><gray>Atur tampilan emoji di <aqua>/hud</aqua>.</gray>")
            ));
            info.setItemMeta(infoMeta);
        }
        inventory.setItem(SLOT_INFO, info);

        // Slot 22: Close Button
        ItemStack close = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = close.getItemMeta();
        if (closeMeta != null) {
            closeMeta.displayName(mm.deserialize("<!i><red><bold>Tutup Palet</bold></red>"));
            close.setItemMeta(closeMeta);
        }
        inventory.setItem(SLOT_CLOSE, close);
    }

    public void handleClick(int slot) {
        if (slot == SLOT_CLOSE) {
            player.closeInventory();
            return;
        }
        ChatEmojiRegistry.EmojiEntry entry = slotMap.get(slot);
        if (entry == null) return;

        player.closeInventory();
        Component preview = ChatEmojiRegistry.renderSingleEmoji(entry, viewerHasPack);
        Component clickable = mm.deserialize("<#c084fc><bold>Emoji</bold></#c084fc> <dark_gray>·</dark_gray> ")
                .append(preview)
                .append(mm.deserialize(" <yellow><bold>[Klik untuk Masukkan " + entry.code() + " ke Chat]</bold></yellow>"))
                .clickEvent(ClickEvent.suggestCommand(entry.code() + " "))
                .hoverEvent(HoverEvent.showText(mm.deserialize("<gray>Klik untuk mengisi <aqua>" + entry.code() + "</aqua> di kotak chat.</gray>")));
        player.sendMessage(clickable);
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.35f);
    }

    public static class GuiListener implements Listener {
        @EventHandler
        public void onClick(InventoryClickEvent event) {
            if (!(event.getInventory().getHolder() instanceof EmojiPickerGUI gui)) return;
            event.setCancelled(true);
            if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
                return;
            }
            gui.handleClick(event.getSlot());
        }

        @EventHandler
        public void onDrag(InventoryDragEvent event) {
            if (event.getInventory().getHolder() instanceof EmojiPickerGUI) {
                event.setCancelled(true);
            }
        }
    }
}
