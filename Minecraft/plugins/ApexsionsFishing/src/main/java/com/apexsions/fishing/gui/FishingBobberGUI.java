package com.apexsions.fishing.gui;

import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.BobberCosmetic;
import com.apexsions.fishing.model.PlayerFishingStats;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fisch-style Cosmetic Bobber Wardrobe GUI (/fish bobber).
 * Lets players toggle AUTO (rod-matched bobber) or equip/unlock 10 sculpted 3D bobbers
 * including Black Hole Singularity, Sakura Water Lantern, Golden Duck, and Royal Crown.
 */
public class FishingBobberGUI implements InventoryHolder {

    private static final int SLOT_HEADER = 4;
    private static final int SLOT_AUTO = 10;
    private static final int SLOT_BACK = 31;
    private static final int[] BOBBER_SLOTS = {11, 12, 13, 14, 15, 16, 19, 20, 21, 22};

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<Integer, BobberCosmetic> slotToBobber = new HashMap<>();

    public FishingBobberGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 36, mm.deserialize("<#38bdf8><bold>Koleksi Pelampung 3D (Bobbers)</bold></#38bdf8>"));
        render();
    }

    public void open() {
        render();
        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void render() {
        inventory.clear();
        slotToBobber.clear();

        ItemStack glass = createGuiItem(Material.CYAN_STAINED_GLASS_PANE, " ", List.of(), 0);
        for (int i = 0; i < 36; i++) {
            if (i < 9 || i >= 27 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, glass);
            }
        }

        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        String selected = stats.getSelectedBobber();
        boolean isAuto = selected == null || selected.equalsIgnoreCase(BobberCosmetic.MODE_AUTO);

        inventory.setItem(SLOT_HEADER, createGuiItem(Material.ENDER_EYE,
                "<#38bdf8><bold>Pelampung 3D Gaya Fisch</bold></#38bdf8>",
                List.of(
                        "<gray>Ubah tampilan pelampung 3D yang mengapung</gray>",
                        "<gray>di air secara terpisah dari pancingan Anda!</gray>",
                        "",
                        "<gray>Pelampung aktif:</gray> " + formatSelectedLabel(selected)
                ), 0));

        inventory.setItem(SLOT_AUTO, createGuiItem(
                isAuto ? Material.LIME_DYE : Material.COMPASS,
                "<gold><bold>Mode Otomatis (Ikut Joran)</bold></gold>",
                List.of(
                        "<gray>Setiap pancingan otomatis melempar pelampung</gray>",
                        "<gray>3D pasangannya (Trident, Depths, Destiny, Heaven).</gray>",
                        "",
                        isAuto ? "<green><bold>✓ SEDANG DIPAKAI</bold></green>" : "<yellow>Klik untuk aktifkan Mode Otomatis</yellow>"
                ), 0));

        BobberCosmetic[] all = BobberCosmetic.values();
        for (int i = 0; i < all.length && i < BOBBER_SLOTS.length; i++) {
            BobberCosmetic b = all[i];
            int slot = BOBBER_SLOTS[i];
            slotToBobber.put(slot, b);

            boolean unlocked = b.isUnlockedFor(player, stats);
            boolean equipped = !isAuto && b.getId().equalsIgnoreCase(selected);

            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + b.getDescription() + "</gray>");
            lore.add("");
            if (equipped) {
                lore.add("<green><bold>✓ SEDANG DIPAKAI</bold></green>");
            } else if (unlocked) {
                lore.add("<aqua>Status: Terbuka</aqua>");
                lore.add("<yellow>Klik / Tap untuk pakai pelampung ini</yellow>");
            } else {
                lore.add("<red>Status: Terkunci</red>");
                lore.add("<gray>Cara buka gratis / beli:</gray>");
                lore.add("<gold>" + b.formatUnlockRequirement() + "</gold>");
                if (b.getPriceRupiah() > 0) {
                    lore.add("");
                    lore.add("<yellow>Klik / Tap untuk beli seharga <gold>Rp " + String.format("%,d", b.getPriceRupiah()) + "</gold></yellow>");
                }
            }

            inventory.setItem(slot, createGuiItem(
                    BobberCosmetic.ITEM_MATERIAL,
                    b.getDisplayName(),
                    lore,
                    b.getCustomModelData()
            ));
        }

        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Profil</bold></yellow>",
                List.of("<gray>Kembali ke menu utama memancing.</gray>"), 0));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == SLOT_BACK) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }

        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (slot == SLOT_AUTO) {
            stats.setSelectedBobber(BobberCosmetic.MODE_AUTO);
            plugin.getVaultStorage().savePlayerData(player.getUniqueId());
            if (plugin.getBobberService() != null) {
                plugin.getBobberService().refreshActiveBobber(player);
            }
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.9f, 1.3f);
            player.sendMessage(plugin.prefixedMessage("<green>Pelampung diatur ke <gold><bold>Mode Otomatis</bold></gold> (menyesuaikan joran Anda).</green>"));
            render();
            return;
        }

        BobberCosmetic chosen = slotToBobber.get(slot);
        if (chosen == null) return;

        if (chosen.isUnlockedFor(player, stats)) {
            stats.setSelectedBobber(chosen.getId());
            plugin.getVaultStorage().savePlayerData(player.getUniqueId());
            if (plugin.getBobberService() != null) {
                plugin.getBobberService().refreshActiveBobber(player);
            }
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, 1.4f);
            player.sendMessage(plugin.prefixedMessage("<green>Pelampung aktif diubah ke </green>")
                    .append(mm.deserialize(chosen.getDisplayName()))
                    .append(mm.deserialize("<green>!</green>")));
            render();
            return;
        }

        // Purchase cosmetic unlock with Rupiah
        long price = chosen.getPriceRupiah();
        if (price <= 0 || !ApexsionsEconomyProvider.isAvailable()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Pelampung ini terkunci. Syarat: <gold>" + chosen.formatUnlockRequirement() + "</gold>.</red>"));
            return;
        }
        var eco = ApexsionsEconomyProvider.get();
        if (!eco.has(player.getUniqueId(), "rupiah", price)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Saldo Rupiah belum cukup (butuh <gold>Rp " + String.format("%,d", price) + "</gold>).</red>"));
            return;
        }
        if (!eco.withdraw(player.getUniqueId(), "rupiah", price)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Gagal memproses pembelian pelampung.</red>"));
            return;
        }

        stats.unlockBobber(chosen.getId());
        stats.setSelectedBobber(chosen.getId());
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.25f);
        player.sendMessage(plugin.prefixedMessage("<green>Berhasil membuka & memasang pelampung </green>")
                .append(mm.deserialize(chosen.getDisplayName()))
                .append(mm.deserialize("<green> seharga <gold>Rp " + String.format("%,d", price) + "</gold>!</green>")));
        render();
    }

    private String formatSelectedLabel(String selected) {
        if (selected == null || selected.equalsIgnoreCase(BobberCosmetic.MODE_AUTO)) {
            return "<gold><bold>Otomatis (Ikut Joran)</bold></gold>";
        }
        BobberCosmetic b = BobberCosmetic.fromId(selected);
        return b != null ? b.getDisplayName() : "<gold>Otomatis</gold>";
    }

    private ItemStack createGuiItem(Material mat, String name, List<String> lore, int cmd) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            if (cmd > 0) {
                meta.setCustomModelData(cmd);
            }
            List<Component> lines = new ArrayList<>();
            for (String l : lore) {
                lines.add(mm.deserialize(l));
            }
            meta.lore(lines);
            item.setItemMeta(meta);
        }
        return item;
    }
}
