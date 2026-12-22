package com.apexsions.fishing.gui;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.RodAugment;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PyroFishingPro-inspired Socketable Rod Augment Workbench (/fish augment).
 * Lets players spend Fishing Entropy to install up to 3 permanent RPG augments directly
 * into their currently held fishing rod's PDC, or reset sockets anytime.
 */
public class RodAugmentGUI implements InventoryHolder {

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public static final int SLOT_WALLET = 4;
    public static final int SLOT_HELD_ROD = 13;
    public static final int SLOT_BACK = 45;
    public static final int SLOT_CLOSE = 49;
    public static final int SLOT_CLEAR_AUGMENTS = 53;

    // Symmetrical 2x4 grid for the 8 RodAugments
    private static final int[] AUGMENT_SLOTS = {20, 21, 23, 24, 29, 30, 32, 33};

    private final Map<Integer, RodAugment> slotToAugment = new LinkedHashMap<>();

    public RodAugmentGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(
                this,
                54,
                mm.deserialize("<#38bdf8><bold>Meja Augment Joran</bold></#38bdf8>")
        );
        RodAugment[] all = RodAugment.values();
        for (int i = 0; i < Math.min(all.length, AUGMENT_SLOTS.length); i++) {
            slotToAugment.put(AUGMENT_SLOTS[i], all[i]);
        }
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

        ItemStack blackGlass = createGuiItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of(), false);
        ItemStack blueGlass = createGuiItem(Material.BLUE_STAINED_GLASS_PANE, " ", List.of(), false);
        ItemStack lightGlass = createGuiItem(Material.LIGHT_BLUE_STAINED_GLASS_PANE, " ", List.of(), false);
        ItemStack cyanGlass = createGuiItem(Material.CYAN_STAINED_GLASS_PANE, " ", List.of(), false);

        for (int i = 0; i < 54; i++) {
            if (i == 0 || i == 8 || i == 45 || i == 53) {
                inventory.setItem(i, blackGlass);
            } else if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, blueGlass);
            } else if (i == 12 || i == 14 || i == 22 || i == 31 || i == 40) {
                inventory.setItem(i, lightGlass);
            } else {
                inventory.setItem(i, cyanGlass);
            }
        }

        long entropy = plugin.getVaultStorage().getStats(player.getUniqueId()).getEntropy();
        ItemStack held = player.getInventory().getItemInMainHand();
        boolean holdingRod = held.getType() == Material.FISHING_ROD;
        List<RodAugment> installed = holdingRod ? plugin.getRodManager().getRodAugments(held) : List.of();

        inventory.setItem(SLOT_WALLET, createGuiItem(Material.AMETHYST_SHARD,
                "<light_purple><bold>Saldo Entropy & Slot Joran</bold></light_purple>",
                List.of(
                        "<gray>Saldo Entropy:</gray> <light_purple><bold>" + String.format("%,d", entropy) + " Entropy</bold></light_purple>",
                        "<gray>Slot Terpakai:</gray> <aqua><bold>" + installed.size() + " / " + RodAugment.MAX_SLOTS_PER_ROD + "</bold></aqua>",
                        "",
                        "<gray>Dapatkan Entropy dengan memancing atau</gray>",
                        "<gray>memotong ikan di <yellow>/fish gut</yellow>.</gray>"
                ), true));

        if (holdingRod) {
            inventory.setItem(SLOT_HELD_ROD, held.clone());
        } else {
            inventory.setItem(SLOT_HELD_ROD, createGuiItem(Material.BARRIER,
                    "<red><bold>Pegang Joran di Tangan Kanan!</bold></red>",
                    List.of(
                            "<gray>Pegang pancingan yang ingin dipasang</gray>",
                            "<gray>Augment di tangan kanan, lalu buka ulang <yellow>/fish augment</yellow>.</gray>"
                    ), false));
        }

        for (Map.Entry<Integer, RodAugment> entry : slotToAugment.entrySet()) {
            int slot = entry.getKey();
            RodAugment aug = entry.getValue();
            boolean alreadyInstalled = installed.contains(aug);
            boolean slotsFull = installed.size() >= RodAugment.MAX_SLOTS_PER_ROD;
            boolean canAfford = entropy >= aug.getEntropyCost();

            List<String> lore = new ArrayList<>(aug.getDescriptionLines());
            lore.add("");
            lore.add("<gray>Biaya:</gray> <light_purple><bold>" + String.format("%,d", aug.getEntropyCost()) + " Entropy</bold></light_purple>");
            lore.add("");
            if (!holdingRod) {
                lore.add("<red>Pegang pancingan di tangan kanan dulu.</red>");
            } else if (alreadyInstalled) {
                lore.add("<green><bold>✓ SUDAH TERPASANG DI JORAN INI</bold></green>");
            } else if (slotsFull) {
                lore.add("<red>Slot joran penuh (3/3). Reset dulu jika ingin ganti.</red>");
            } else if (!canAfford) {
                lore.add("<red>Entropy kurang (butuh " + String.format("%,d", aug.getEntropyCost() - entropy) + " lagi).</red>");
            } else {
                lore.add("<yellow>▸ Klik untuk memasang Augment ini!</yellow>");
            }
            inventory.setItem(slot, createGuiItem(aug.getIcon(), aug.getDisplayName(), lore, alreadyInstalled));
        }

        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Hub Memancing</bold></yellow>",
                List.of("<gray>Kembali ke /fish.</gray>"), false));

        inventory.setItem(SLOT_CLOSE, createGuiItem(Material.BARRIER,
                "<red><bold>Tutup Meja Augment</bold></red>",
                List.of("<gray>Keluar dari workbench.</gray>"), false));

        inventory.setItem(SLOT_CLEAR_AUGMENTS, createGuiItem(Material.TNT,
                "<red><bold>Cabut Semua Augment</bold></red>",
                List.of(
                        "<gray>Kosongkan seluruh slot Augment di joran</gray>",
                        "<gray>yang sedang dipegang agar bisa diganti baru.</gray>",
                        "<dark_gray>(Entropy yang sudah dipakai tidak dikembalikan)</dark_gray>",
                        "",
                        installed.isEmpty() ? "<dark_gray>Belum ada Augment terpasang.</dark_gray>" : "<red>Shift + Klik untuk mengosongkan slot</red>"
                ), false));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        if (slot == SLOT_BACK) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }
        if (slot == SLOT_CLOSE) {
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }
        if (slot == SLOT_CLEAR_AUGMENTS) {
            if (!event.isShiftClick()) {
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.9f);
                player.sendMessage(plugin.prefixedMessage("<yellow>Gunakan <white>Shift + Klik</white> untuk konfirmasi mencabut semua Augment joran.</yellow>"));
                return;
            }
            ItemStack held = player.getInventory().getItemInMainHand();
            int removed = plugin.getRodManager().clearAugments(held);
            if (removed <= 0) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }
            player.playSound(player.getLocation(), Sound.BLOCK_GRINDSTONE_USE, 0.9f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<yellow>Berhasil mencabut <white>" + removed + " Augment</white> dari joran Anda.</yellow>"));
            render();
            return;
        }

        RodAugment aug = slotToAugment.get(slot);
        if (aug == null) return;

        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType() != Material.FISHING_ROD) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Pegang joran pancing di tangan kanan terlebih dahulu!</red>"));
            return;
        }

        List<RodAugment> current = plugin.getRodManager().getRodAugments(held);
        if (current.contains(aug)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<yellow>Augment ini sudah terpasang di joran Anda.</yellow>"));
            return;
        }
        if (current.size() >= RodAugment.MAX_SLOTS_PER_ROD) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Slot Augment penuh (maksimal " + RodAugment.MAX_SLOTS_PER_ROD + " per joran).</red>"));
            return;
        }

        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (!stats.spendEntropy(aug.getEntropyCost())) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Entropy tidak cukup!</red> <gray>Butuh <light_purple>"
                    + String.format("%,d", aug.getEntropyCost()) + " Entropy</light_purple> (saldo Anda: "
                    + String.format("%,d", stats.getEntropy()) + ").</gray>"));
            return;
        }

        if (!plugin.getRodManager().applyAugment(held, aug)) {
            // Refund safely if rod mutation failed
            stats.addEntropy(aug.getEntropyCost());
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        if (plugin.getGuideService() != null) {
            plugin.getGuideService().tryTriggerStep(player, com.apexsions.fishing.service.FishingGuideService.STEP_UPGRADE);
        }
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.85f, 1.35f);
        player.sendMessage(plugin.prefixedMessage("<green><bold>Augment Terpasang!</bold></green> "
                + aug.getDisplayName() + " <gray>kini aktif di joran Anda (" + aug.getShortEffect() + ").</gray>"));
        render();
    }

    private ItemStack createGuiItem(Material mat, String name, List<String> lore, boolean glowing) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            if (glowing) {
                meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            List<Component> compLore = new ArrayList<>();
            for (String l : lore) {
                compLore.add(l.isEmpty() ? Component.empty() : mm.deserialize("<!i>" + l));
            }
            meta.lore(compLore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
