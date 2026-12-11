package com.apexsions.customenchants.gui;

import com.apexsions.customenchants.ApexsionsCustomEnchantsPlugin;
import com.apexsions.customenchants.group.EnchantmentGroup;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * Interactive Admin GUI for adjusting tier costs, currency types, and shop odds.
 */
public class AdminTierPricingGUI implements InventoryHolder {

    private final ApexsionsCustomEnchantsPlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<Integer, EnchantmentGroup> slotGroupMap = new HashMap<>();

    public AdminTierPricingGUI(ApexsionsCustomEnchantsPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 45, mm.deserialize("<#f5c542><bold>Pengaturan Harga & Peluang Tier</bold></#f5c542>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();
        slotGroupMap.clear();

        ItemStack border = createItem(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>", null);
        for (int i = 0; i < 45; i++) {
            if (i < 9 || i >= 36 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            }
        }

        // Header slot 4
        inventory.setItem(4, createItem(Material.GOLD_BLOCK, "<#f5c542><bold>Harga & Mata Uang Tier</bold></#f5c542>", List.of(
                "<gray>Atur jenis mata uang dan nominal gacha per tier.</gray>",
                "",
                "<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Ganti mata uang (Rupiah / Diamond)</white>",
                "<#f5c542>Klik Kanan</#f5c542> <dark_gray>·</dark_gray> <white>Ubah status Aktif / Coming Soon</white>",
                "<#f5c542>Shift + Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <green>Tambah harga</green>",
                "<#f5c542>Shift + Klik Kanan</#f5c542> <dark_gray>·</dark_gray> <red>Kurangi harga</red>"
        )));

        // Tiers in Row 2 (Slots 10, 11, 12, 13, 14, 15, 16)
        String[] tierOrder = {"SIMPLE", "UNIQUE", "ELITE", "ULTIMATE", "LEGENDARY", "FABLED", "HEROIC"};
        int[] slots = {10, 11, 12, 13, 14, 15, 16};

        for (int i = 0; i < tierOrder.length; i++) {
            EnchantmentGroup grp = plugin.getGroupRegistry().getGroup(tierOrder[i]);
            if (grp == null) continue;

            int slot = slots[i];
            slotGroupMap.put(slot, grp);

            List<String> lore = new ArrayList<>();
            lore.add("<gray>Mata Uang:</gray> <#f5c542><bold>" + (grp.getCurrency().equalsIgnoreCase("diamond") ? "Diamond" : grp.getCurrency().toUpperCase()) + "</bold></#f5c542>");
            lore.add("<gray>Harga Gacha:</gray> <#f5c542><bold>" + grp.getFormattedCost() + "</bold></#f5c542>");
            lore.add("<gray>Status:</gray> " + (grp.isComingSoon() ? "<red>Coming Soon</red>" : (grp.isEnabled() ? "<green>Aktif</green>" : "<red>Nonaktif</red>")));
            lore.add("");
            lore.add("<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Ganti mata uang</white>");
            lore.add("<aqua>Klik Kanan</aqua> <dark_gray>·</dark_gray> <white>Ubah status</white>");
            lore.add("<green>Shift + Kiri</green> <dark_gray>·</dark_gray> <white>Tambah harga</white>");
            lore.add("<red>Shift + Kanan</red> <dark_gray>·</dark_gray> <white>Kurangi harga</white>");

            inventory.setItem(slot, createItem(grp.getIcon(), grp.getDisplayName(), lore));
        }

        // Specific Shop Settings Row 3 (Slots 21, 23)
        // Slot 21: Multiplier
        double mul = plugin.getSpecificBookMultiplier();
        inventory.setItem(21, createItem(Material.REPEATER, "<aqua><bold>Pengali Harga Toko Spesifik</bold></aqua>", List.of(
                "<gray>Faktor pengali harga beli buku spesifik:</gray>",
                "<#f5c542><bold>" + (int) mul + "x Harga Gacha</bold></#f5c542>",
                "",
                "<#f5c542>Klik untuk mengubah pengali (2x, 3x, 4x, 5x).</#f5c542>"
        )));

        // Slot 23: Success Chance
        int succ = (int) plugin.getSpecificBookSuccessChance();
        inventory.setItem(23, createItem(Material.EXPERIENCE_BOTTLE, "<green><bold>Peluang Sukses Buku Spesifik</bold></green>", List.of(
                "<gray>Persentase keberhasilan buku spesifik:</gray>",
                "<green><bold>" + succ + "%</bold></green>",
                "",
                "<#f5c542>Klik untuk mengubah persentase (40%, 50%, 60%, 75%).</#f5c542>"
        )));

        // Slot 40: Kembali ke Hub /ace
        inventory.setItem(40, createItem(Material.ARROW, "<#f5c542><bold>Kembali ke Admin Hub</bold></#f5c542>", List.of("<gray>Kembali ke menu /ace utama.</gray>")));
    }

    private ItemStack createItem(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat != null ? mat : Material.STONE);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            if (loreLines != null) {
                List<Component> cList = new ArrayList<>();
                for (String l : loreLines) {
                    cList.add(mm.deserialize(l));
                }
                meta.lore(cList);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 40) { // Return to Admin Hub
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new AceAdminHubGUI(plugin, player).open();
            return;
        }

        if (slot == 21) { // Multiplier cycle
            double mul = plugin.getSpecificBookMultiplier();
            double nextMul = mul >= 5.0 ? 2.0 : mul + 1.0;
            plugin.setSpecificBookMultiplier(nextMul);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            buildGUI();
            return;
        }

        if (slot == 23) { // Success chance cycle
            double cur = plugin.getSpecificBookSuccessChance();
            double next = cur >= 75.0 ? 40.0 : cur + 10.0;
            if (next == 70.0) next = 75.0;
            plugin.setSpecificBookSuccessChance(next);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            buildGUI();
            return;
        }

        EnchantmentGroup grp = slotGroupMap.get(slot);
        if (grp != null) {
            ClickType click = event.getClick();
            if (click == ClickType.LEFT) {
                // Toggle currency
                String cur = grp.getCurrency().equalsIgnoreCase("rupiah") ? "diamond" : "rupiah";
                grp.setCurrency(cur);
                // Adjust default scale when switching
                if (cur.equals("diamond") && grp.getCost() > 1000) {
                    grp.setCost(25.0);
                } else if (cur.equals("rupiah") && grp.getCost() < 1000) {
                    grp.setCost(50000.0);
                }
                plugin.getGroupRegistry().saveGroup(grp);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                buildGUI();
            } else if (click == ClickType.RIGHT) {
                // Toggle Coming soon / enabled
                if (grp.isComingSoon()) {
                    grp.setComingSoon(false);
                    grp.setEnabled(true);
                } else if (grp.isEnabled()) {
                    grp.setEnabled(false);
                } else {
                    grp.setComingSoon(true);
                }
                plugin.getGroupRegistry().saveGroup(grp);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                buildGUI();
            } else if (click == ClickType.SHIFT_LEFT) {
                // Increase price
                if (grp.getCurrency().equalsIgnoreCase("diamond")) {
                    grp.setCost(grp.getCost() + 5.0);
                } else {
                    grp.setCost(grp.getCost() + 10000.0);
                }
                plugin.getGroupRegistry().saveGroup(grp);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
                buildGUI();
            } else if (click == ClickType.SHIFT_RIGHT) {
                // Decrease price
                if (grp.getCurrency().equalsIgnoreCase("diamond")) {
                    grp.setCost(Math.max(1.0, grp.getCost() - 5.0));
                } else {
                    grp.setCost(Math.max(1000.0, grp.getCost() - 10000.0));
                }
                plugin.getGroupRegistry().saveGroup(grp);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.0f);
                buildGUI();
            }
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
