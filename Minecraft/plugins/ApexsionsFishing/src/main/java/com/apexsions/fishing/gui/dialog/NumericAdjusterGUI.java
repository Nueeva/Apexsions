package com.apexsions.fishing.gui.dialog;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * In-game GUI numeric adjuster for ApexsionsFishing with direct Chat Input button
 * and clean InventoryCloseEvent cancellation handling.
 */
public class NumericAdjusterGUI implements InventoryHolder {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final Plugin plugin;
    private final Player player;
    private final String title;
    private final String prompt;
    private final int defaultValue;
    private final int min;
    private final int max;
    private final Consumer<Integer> onNumber;
    private final Runnable onCancel;
    private final Inventory inventory;

    private int currentValue;
    private boolean handled = false;

    public NumericAdjusterGUI(Plugin plugin, Player player, String title, String prompt,
                              int defaultValue, int min, int max,
                              Consumer<Integer> onNumber, Runnable onCancel) {
        this.plugin = plugin;
        this.player = player;
        this.title = title != null ? title : "Pengatur Angka";
        this.prompt = prompt != null ? prompt : "Sesuaikan nilai angka:";
        this.defaultValue = defaultValue;
        this.min = min;
        this.max = max;
        this.currentValue = Math.clamp(defaultValue, min, max);
        this.onNumber = onNumber;
        this.onCancel = onCancel;

        Component guiTitle = MM.deserialize("<#38bdf8><bold><title></bold></#38bdf8>", Placeholder.unparsed("title", this.title));
        this.inventory = Bukkit.createInventory(this, 27, guiTitle);
        render();
    }

    public void open() {
        this.handled = false;
        player.openInventory(inventory);
    }

    public void render() {
        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, filler);
        }

        inventory.setItem(4, createItem(Material.KNOWLEDGE_BOOK,
                "<yellow><bold>" + title + "</bold></yellow>",
                List.of(
                        "<gray>" + prompt + "</gray>",
                        "",
                        "<gray>Batas minimal: <white>" + min + "</white></gray>",
                        "<gray>Batas maksimal: <white>" + max + "</white></gray>",
                        "<gray>Nilai bawaan: <gold>" + defaultValue + "</gold></gray>"
                )));

        inventory.setItem(10, createItem(Material.RED_TERRACOTTA, "<red><bold>-100</bold></red>", List.of("<gray>Kurangi 100</gray>")));
        inventory.setItem(11, createItem(Material.ORANGE_TERRACOTTA, "<gold><bold>-10</bold></gold>", List.of("<gray>Kurangi 10</gray>")));
        inventory.setItem(12, createItem(Material.YELLOW_TERRACOTTA, "<yellow><bold>-1</bold></yellow>", List.of("<gray>Kurangi 1</gray>")));

        inventory.setItem(13, createItem(Material.EMERALD_BLOCK,
                "<green><bold>Nilai Saat Ini: " + currentValue + "</bold></green>",
                List.of(
                        "<gray>Gunakan tombol kiri/kanan untuk mengatur angka,</gray>",
                        "<gray>atau klik tombol Ketik via Chat di pojok kanan bawah.</gray>"
                )));

        inventory.setItem(14, createItem(Material.LIME_TERRACOTTA, "<green><bold>+1</bold></green>", List.of("<gray>Tambah 1</gray>")));
        inventory.setItem(15, createItem(Material.GREEN_TERRACOTTA, "<dark_green><bold>+10</bold></dark_green>", List.of("<gray>Tambah 10</gray>")));
        inventory.setItem(16, createItem(Material.CYAN_TERRACOTTA, "<aqua><bold>+100</bold></aqua>", List.of("<gray>Tambah 100</gray>")));

        inventory.setItem(20, createItem(Material.BARRIER, "<red><bold>Batalkan</bold></red>", List.of("<gray>Kembali tanpa menyimpan perubahan.</gray>")));
        inventory.setItem(22, createItem(Material.CLOCK, "<yellow><bold>Reset Bawaan</bold></yellow>", List.of("<gray>Kembalikan ke: <gold>" + defaultValue + "</gold></gray>")));
        inventory.setItem(24, createItem(Material.NETHER_STAR, "<green><bold>Terapkan Nilai</bold></green>", List.of("<gray>Simpan nilai <green>" + currentValue + "</green>.</gray>")));
        inventory.setItem(26, createItem(Material.OAK_SIGN, "<aqua><bold>Ketik Angka via Chat</bold></aqua>", List.of("<gray>Ketik langsung angka persis di chat.</gray>")));
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        switch (slot) {
            case 10 -> adjust(-100);
            case 11 -> adjust(-10);
            case 12 -> adjust(-1);
            case 14 -> adjust(1);
            case 15 -> adjust(10);
            case 16 -> adjust(100);
            case 20 -> {
                handled = true;
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 0.8f);
                player.closeInventory();
                if (onCancel != null && plugin.isEnabled()) {
                    Bukkit.getScheduler().runTask(plugin, onCancel);
                }
            }
            case 22 -> {
                currentValue = Math.clamp(defaultValue, min, max);
                player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.2f);
                render();
            }
            case 24 -> {
                handled = true;
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.3f);
                player.closeInventory();
                if (onNumber != null && plugin.isEnabled()) {
                    int val = currentValue;
                    Bukkit.getScheduler().runTask(plugin, () -> onNumber.accept(val));
                }
            }
            case 26 -> {
                handled = true;
                FishingInputGUI.openChatInput(plugin, player, title, prompt + " (" + min + " - " + max + ")", String.valueOf(currentValue), input -> {
                    try {
                        int val = Integer.parseInt(input.trim());
                        if (val < min || val > max) {
                            player.sendMessage(MM.deserialize("<red>Nilai harus berada di antara " + min + " dan " + max + ".</red>"));
                            if (onCancel != null) onCancel.run();
                            return;
                        }
                        if (onNumber != null) onNumber.accept(val);
                    } catch (NumberFormatException e) {
                        player.sendMessage(MM.deserialize("<red>Input '<val>' bukan angka bulat yang valid.</red>", Placeholder.unparsed("val", input)));
                        if (onCancel != null) onCancel.run();
                    }
                }, onCancel);
            }
            default -> {}
        }
    }

    public void handleClose(InventoryCloseEvent event) {
        if (!handled) {
            handled = true;
            if (onCancel != null && plugin.isEnabled() && player.isOnline()) {
                Bukkit.getScheduler().runTask(plugin, onCancel);
            }
        }
    }

    private void adjust(int delta) {
        long target = (long) currentValue + delta;
        if (target < min) target = min;
        if (target > max) target = max;
        currentValue = (int) target;

        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, delta > 0 ? 1.4f : 0.8f);
        render();
    }

    private ItemStack createItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(MM.deserialize(name));
            if (lore != null && !lore.isEmpty()) {
                List<Component> compLore = new ArrayList<>();
                for (String line : lore) {
                    compLore.add(MM.deserialize(line));
                }
                meta.lore(compLore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
