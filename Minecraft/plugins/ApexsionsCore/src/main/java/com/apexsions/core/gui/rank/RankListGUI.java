package com.apexsions.core.gui.rank;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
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
import java.util.List;

public class RankListGUI implements InventoryHolder {

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public RankListGUI(ApexsionsCorePlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#f5c542><bold>Daftar Rank Apexsions</bold></#f5c542>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack border = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack innerBg = createGlass(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack goldDecor = createGlass(Material.YELLOW_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            } else {
                inventory.setItem(i, innerBg);
            }
        }
        inventory.setItem(1, goldDecor);
        inventory.setItem(7, goldDecor);
        inventory.setItem(46, goldDecor);
        inventory.setItem(52, goldDecor);

        String currentRank = plugin.getLuckPermsHook() != null ? plugin.getLuckPermsHook().getPlayerRankKey(player) : "wanderer";
        boolean viewerHasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(player.getUniqueId());
        boolean viewerIsBedrock = com.apexsions.core.resourcepack.ResourcePackTracker.isBedrockPlayer(player.getUniqueId());
        String currentRankDisplay = com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(currentRank, viewerHasPack, viewerIsBedrock);

        // Header Slot 4: Overview
        ItemStack header = new ItemStack(Material.NETHER_STAR);
        ItemMeta hMeta = header.getItemMeta();
        if (hMeta != null) {
            hMeta.displayName(mm.deserialize("<#f5c542><bold>Daftar Rank Apexsions</bold></#f5c542>"));
            hMeta.lore(List.of(
                    mm.deserialize("<gray>5 Tingkat & 11 Rank resmi Apexsions.</gray>"),
                    Component.empty(),
                    mm.deserialize("<gray>Rank Anda:</gray> " + currentRankDisplay),
                    mm.deserialize("<gray>Toko Resmi:</gray> <yellow>web.apexsions.com/store</yellow>"),
                    Component.empty(),
                    mm.deserialize("<gray>Klik rank donatur untuk info toko web.</gray>")
            ));
            header.setItemMeta(hMeta);
        }
        inventory.setItem(4, header);

        // Row 1: Tingkat V — Pendiri (Ancestor)
        inventory.setItem(13, createRankCard("ancestor", Material.NETHER_STAR, viewerHasPack,
                "Tingkat V · Pendiri Apexsions",
                List.of(
                        "<gray>Kategori:</gray> <gold>Tingkat V (Pendiri)</gold>",
                        "<gray>Peran:</gray> <yellow>Pengembangan & arah utama Apexsions</yellow>"
                ), currentRank));

        // Row 2: Tingkat IV — Dewan Otoritas (Architect, Overseer & Duke)
        inventory.setItem(20, createRankCard("architect", Material.AMETHYST_CLUSTER, viewerHasPack,
                "Tingkat IV · Dewan Otoritas",
                List.of(
                        "<gray>Kategori:</gray> <light_purple>Tingkat IV (Dewan Otoritas)</light_purple>",
                        "<gray>Peran:</gray> <yellow>Perancangan dunia, bangunan & estetika realm</yellow>"
                ), currentRank));

        inventory.setItem(22, createRankCard("overseer", Material.ENDER_EYE, viewerHasPack,
                "Tingkat IV · Dewan Otoritas",
                List.of(
                        "<gray>Kategori:</gray> <gold>Tingkat IV (Dewan Otoritas)</gold>",
                        "<gray>Peran:</gray> <yellow>Stabilitas ekonomi & keseimbangan permainan</yellow>"
                ), currentRank));

        inventory.setItem(24, createRankCard("duke", Material.PINK_TULIP, viewerHasPack,
                "Tingkat IV · Dewan Otoritas",
                List.of(
                        "<gray>Kategori:</gray> <#ec4899>Tingkat IV (Dewan Otoritas)</#ec4899>",
                        "<gray>Peran:</gray> <yellow>Operator & pengawasan administrasi realm</yellow>"
                ), currentRank));

        // Row 3: Tingkat III — Staf (Warden & Herald)
        inventory.setItem(30, createRankCard("warden", Material.SHIELD, viewerHasPack,
                "Tingkat III · Head Staff",
                List.of(
                        "<gray>Kategori:</gray> <aqua>Tingkat III (Staf)</aqua>",
                        "<gray>Peran:</gray> <yellow>Pengawasan sistem & penegakan aturan</yellow>"
                ), currentRank));

        inventory.setItem(32, createRankCard("herald", Material.WRITABLE_BOOK, viewerHasPack,
                "Tingkat III · Staff & Moderator",
                List.of(
                        "<gray>Kategori:</gray> <light_purple>Tingkat III (Staf)</light_purple>",
                        "<gray>Peran:</gray> <yellow>Moderasi chat, bantuan warga & event</yellow>"
                ), currentRank));

        // Row 4: Tingkat II — Rank Donatur (Sions to Ascendant)
        inventory.setItem(38, createRankCard("sions", Material.BEACON, viewerHasPack,
                "Tingkat II · Apex Donator",
                List.of(
                        "<gray>Mewarisi seluruh benefit Emperor +</gray>",
                        "<green>·</green> <yellow>Bonus XP, Jual Toko, Bank & Limit AH Tertinggi</yellow>",
                        "<green>·</green> <yellow>Fishing: Hemat Umpan 50% & Kecepatan +25%</yellow>",
                        "<green>·</green> <yellow>Auto-Sell Ikan saat Tas Penuh (Aman Legendary/Secret)</yellow>",
                        "<green>·</green> <yellow>Nickname Format & Gradient + Kit Sions</yellow>"
                ), currentRank));

        inventory.setItem(39, createRankCard("emperor", Material.NETHERITE_SWORD, viewerHasPack,
                "Tingkat II · Donator Tier 4",
                List.of(
                        "<gray>Mewarisi seluruh benefit Sovereign +</gray>",
                        "<green>·</green> <yellow>Akses /repair, /feed & /hat</yellow>",
                        "<green>·</green> <yellow>Fishing: Hemat Umpan 40% & Kecepatan +20%</yellow>",
                        "<green>·</green> <yellow>Warna & Gradient Nickname + Kit Emperor</yellow>",
                        "<green>·</green> <yellow>Bonus XP, Bank, Jual Toko & Slot AH lebih besar</yellow>"
                ), currentRank));

        inventory.setItem(40, createRankCard("sovereign", Material.GOLD_BLOCK, viewerHasPack,
                "Tingkat II · Donator Tier 3",
                List.of(
                        "<gray>Mewarisi seluruh benefit Archon +</gray>",
                        "<green>·</green> <yellow>Fishing: Auto-Sell Ikan saat Tas Penuh</yellow>",
                        "<green>·</green> <yellow>Fishing: Hemat Umpan 30% & Kecepatan +15%</yellow>",
                        "<green>·</green> <yellow>Akses /anvil, /smithing, /nick Gradient & Kit Sovereign</yellow>"
                ), currentRank));

        inventory.setItem(41, createRankCard("archon", Material.DIAMOND, viewerHasPack,
                "Tingkat II · Donator Tier 2",
                List.of(
                        "<gray>Mewarisi seluruh benefit Ascendant +</gray>",
                        "<green>·</green> <yellow>Akses /workbench & /enderchest portabel</yellow>",
                        "<green>·</green> <yellow>Fishing: Auto-Fish Rod of the Depths, Hemat Umpan 20%, Speed +10%</yellow>",
                        "<green>·</green> <yellow>Bonus Bank & Kit Archon</yellow>"
                ), currentRank));

        inventory.setItem(42, createRankCard("ascendant", Material.EMERALD, viewerHasPack,
                "Tingkat II · Donator Tier 1",
                List.of(
                        "<gray>Mewarisi seluruh akses Wanderer +</gray>",
                        "<green>·</green> <yellow>Warna Nickname (/nick color) & Kit Ascendant</yellow>",
                        "<green>·</green> <yellow>Fishing: Auto-Fish Trident Rod & Hemat Umpan 10%</yellow>",
                        "<green>·</green> <yellow>Bonus XP, Jual Toko, Limit AH & Cooldown RTP lebih singkat</yellow>"
                ), currentRank));

        // Row 5: Tingkat I — Warga Standar (Wanderer), Close Button, & Panduan
        inventory.setItem(47, createRankCard("wanderer", Material.COMPASS, viewerHasPack,
                "Tingkat I · Warga Standar",
                List.of(
                        "<green>·</green> <gray>Akses penuh Kerajaan, Quest, BattlePass & Klaim Tanah</gray>",
                        "<green>·</green> <gray>Akses /fishing, Auto-Trash Sampah & /daily Streak</gray>",
                        "<green>·</green> <gray>Akses /kits, /ah, /shop, /trade & /tpa</gray>"
                ), currentRank));

        // Close Button (Slot 49)
        ItemStack closeBtn = createActionItem(Material.BARRIER, "<red><bold>Tutup Menu</bold></red>", List.of("<gray>Klik untuk menutup menu rank.</gray>"));
        inventory.setItem(49, closeBtn);

        // Panduan Kasta (Slot 51)
        ItemStack guideBtn = createActionItem(Material.BOOK, "<#f5c542><bold>Ringkasan Tingkatan Rank</bold></#f5c542>", List.of(
                "<gray>Klik untuk menampilkan ringkasan</gray>",
                "<gray>struktur 5 tingkat rank di chat.</gray>"
        ));
        inventory.setItem(51, guideBtn);
    }

    private ItemStack createRankCard(String rankKey, Material icon, boolean viewerHasPack, String subtitle, List<String> perks, String playerRank) {
        ItemStack item = new ItemStack(icon);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            boolean isBedrock = com.apexsions.core.resourcepack.ResourcePackTracker.isBedrockPlayer(player.getUniqueId());
            String badge = com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(rankKey, viewerHasPack, isBedrock);
            String hex = com.apexsions.core.api.IdentityFormatter.getRankHex(rankKey);
            String plain = com.apexsions.core.api.IdentityFormatter.getRankPlainName(rankKey);
            meta.displayName(mm.deserialize(badge + " <" + hex + "><bold>" + plain + "</bold></" + hex + ">"));
            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<gray>Peran:</gray> <white>" + subtitle + "</white>"));
            lore.add(Component.empty());
            lore.add(mm.deserialize("<gold><bold>Benefit & Fitur:</bold></gold>"));
            for (String perk : perks) {
                lore.add(mm.deserialize(" " + perk));
            }
            lore.add(Component.empty());

            boolean isCurrent = playerRank.equalsIgnoreCase(rankKey) || (rankKey.equalsIgnoreCase("wanderer") && playerRank.equalsIgnoreCase("default"));
            if (isCurrent) {
                lore.add(mm.deserialize("<green><bold>● Rank Anda Saat Ini</bold></green>"));
                meta.setEnchantmentGlintOverride(true);
            } else if (isDonatorRank(rankKey)) {
                lore.add(mm.deserialize("<yellow>Klik untuk membuka link toko donasi</yellow>"));
            }

            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private boolean isDonatorRank(String rankKey) {
        return switch (rankKey.toLowerCase()) {
            case "sions", "emperor", "sovereign", "archon", "ascendant" -> true;
            default -> false;
        };
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 49) {
            player.closeInventory();
            return;
        }

        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);

        if (slot >= 38 && slot <= 42) {
            if (plugin.getNativeDialogManager() != null && plugin.getNativeDialogManager().supportsNativeDialogs(player)) {
                plugin.getNativeDialogManager().showServerLinksDialog(
                        player,
                        "<#f5c542><bold>Webstore & Tautan Resmi Apexsions</bold></#f5c542>",
                        () -> player.sendMessage(mm.deserialize("<#f5c542>Apexsions Store</#f5c542> <dark_gray>›</dark_gray> <gray>Lihat rank donatur resmi di </gray><yellow><click:open_url:'https://web.apexsions.com/store'><hover:show_text:'<green>Buka https://web.apexsions.com/store</green>'><u>https://web.apexsions.com/store</u></click></yellow>"))
                );
                return;
            }
            player.closeInventory();
            player.sendMessage(mm.deserialize("<#f5c542>Apexsions Store</#f5c542> <dark_gray>›</dark_gray> <gray>Lihat rank donatur resmi di </gray><yellow><click:open_url:'https://web.apexsions.com/store'><hover:show_text:'<green>Buka https://web.apexsions.com/store</green>'><u>https://web.apexsions.com/store</u></click></yellow>"));
            return;
        }

        if (slot == 51) {
            player.closeInventory();
            player.sendMessage(mm.deserialize("<#f5c542>Daftar Tingkat Rank Apexsions</#f5c542>"));
            player.sendMessage(mm.deserialize("<gray>· Tier V:</gray> <#e53935>Ancestor</#e53935>"));
            player.sendMessage(mm.deserialize("<gray>· Tier IV:</gray> <#a855f7>Architect</#a855f7>, <#f59e0b>Overseer</#f59e0b> & <#ec4899>Duke</#ec4899>"));
            player.sendMessage(mm.deserialize("<gray>· Tier III:</gray> <#3b82f6>Warden</#3b82f6> & <#f43f5e>Herald</#f43f5e>"));
            player.sendMessage(mm.deserialize("<gray>· Tier II (Donatur):</gray> <#22d3ee>Sions</#22d3ee>, <#ef4444>Emperor</#ef4444>, <#f59e0b>Sovereign</#f59e0b>, <#38bdf8>Archon</#38bdf8>, <#34d399>Ascendant</#34d399>"));
            player.sendMessage(mm.deserialize("<gray>· Tier I:</gray> <#94a3b8>Wanderer</#94a3b8> <dark_gray>(Default)</dark_gray>"));
        }
    }

    private ItemStack createActionItem(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            List<Component> components = new ArrayList<>();
            for (String l : loreLines) {
                components.add(mm.deserialize(l));
            }
            meta.lore(components);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createGlass(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            item.setItemMeta(meta);
        }
        return item;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
