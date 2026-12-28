package com.apexsions.core.gui.admin;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.cosmetics.gui.CosmeticsMainGUI;
import com.apexsions.core.gui.warp.WarpAdminGUI;
import com.apexsions.core.phase.PhaseGateManager;
import com.apexsions.core.region.Region;
import com.apexsions.core.resourcepack.ResourcePackTracker;
import com.apexsions.core.weapons.gui.WeaponArmoryGUI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 54-Slot Interactive Sub-Menu for ApexsionsCore administrative tools.
 */
public class CoreAdminSubGUI implements InventoryHolder {

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final boolean bedrockViewer;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public CoreAdminSubGUI(ApexsionsCorePlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.bedrockViewer = ResourcePackTracker.isBedrockPlayer(player.getUniqueId());
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#1e293b><bold>Panel ApexsionsCore</bold></#1e293b>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack border = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack decor = createGlass(Material.ORANGE_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack fill = createGlass(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            } else {
                inventory.setItem(i, fill);
            }
        }
        inventory.setItem(1, decor);
        inventory.setItem(7, decor);
        inventory.setItem(46, decor);
        inventory.setItem(52, decor);

        // Header Slot 4: Overview
        ItemStack header = new ItemStack(Material.NETHER_STAR);
        ItemMeta hMeta = header.getItemMeta();
        if (hMeta != null) {
            hMeta.displayName(mm.deserialize("<#f5c542><bold>Kontrol Sentral ApexsionsCore</bold></#f5c542>"));
            hMeta.lore(List.of(
                    mm.deserialize("<gray>Plugin:</gray> <#f5c542>ApexsionsCore v1.0.0</#f5c542>"),
                    mm.deserialize("<gray>Status:</gray> <green>Aktif (Paper " + Bukkit.getMinecraftVersion() + ")</green>"),
                    mm.deserialize("<gray>Total Kerajaan:</gray> <white>" + plugin.getRegionManager().getRegions().size() + " Kerajaan</white>"),
                    Component.empty(),
                    mm.deserialize("<gray>Pilih opsi di bawah untuk kontrol kerajaan dan navigasi.</gray>")
            ));
            header.setItemMeta(hMeta);
        }
        inventory.setItem(4, header);

        // Slot 19: Kits Management GUI
        inventory.setItem(19, createActionItem(Material.CHEST_MINECART, "<#f5c542><bold>Kelola Kit Kerajaan</bold></#f5c542>",
                List.of("<gray>Kelola kit kerajaan, pratinjau, dan armor set:</gray>",
                        "<dark_gray>·</dark_gray> <white>Buka Admin Kits Dashboard (/kitadmin)</white>",
                        "<dark_gray>·</dark_gray> <white>Buat Kit Baru (Maks 1 Full Set Armor)</white>",
                        "<dark_gray>·</dark_gray> <white>Atur Bonus Persentase Stat Armor Set</white>",
                        "",
                        "<#f5c542>Klik untuk membuka Admin Kits.</#f5c542>")));

        // Slot 20: Warp Management GUI
        inventory.setItem(20, createActionItem(Material.ENDER_PEARL, "<aqua><bold>Manajer Warp</bold></aqua>",
                List.of("<gray>Kelola seluruh titik warp server.</gray>", "<#f5c542>Klik untuk membuka Warp Admin.</#f5c542>")));

        // Slot 21: Set King Zenithar
        String kingZ = plugin.getConfigManager().getKingdomKing("ZENITHAR");
        inventory.setItem(21, createActionItem(Material.GOLD_BLOCK, "<#f5c542><bold>Raja Zenithar</bold></#f5c542>",
                List.of("<gray>Raja Saat Ini: <white>" + (kingZ.isEmpty() ? "Belum Ditunjuk" : kingZ) + "</white></gray>", "<#f5c542>Klik untuk menunjuk Raja Zenithar.</#f5c542>")));

        // Slot 22: Kingdom War Controls
        boolean isWar = plugin.getWarManager().isWarActive();
        inventory.setItem(22, createActionItem(isWar ? Material.NETHERITE_SWORD : Material.IRON_SWORD, "<red><bold>Kontrol Perang Kerajaan</bold></red>",
                List.of("<gray>Status Perang: " + (isWar ? "<red><bold>Aktif</bold></red>" : "<green>Damai</green>") + "</gray>",
                        isWar ? "<red>Klik untuk menghentikan perang.</red>" : "<#f5c542>Klik untuk memulai perang (30 menit).</#f5c542>")));

        // Slot 23: Set King Solterra
        String kingS = plugin.getConfigManager().getKingdomKing("SOLTERRA");
        inventory.setItem(23, createActionItem(Material.REDSTONE_BLOCK, "<red><bold>Raja Solterra</bold></red>",
                List.of("<gray>Raja Saat Ini: <white>" + (kingS.isEmpty() ? "Belum Ditunjuk" : kingS) + "</white></gray>", "<#f5c542>Klik untuk menunjuk Raja Solterra.</#f5c542>")));

        // Slot 24: Set King Sylvamoor
        String kingSyl = plugin.getConfigManager().getKingdomKing("SYLVAMOOR");
        inventory.setItem(24, createActionItem(Material.EMERALD_BLOCK, "<green><bold>Raja Sylvamoor</bold></green>",
                List.of("<gray>Raja Saat Ini: <white>" + (kingSyl.isEmpty() ? "Belum Ditunjuk" : kingSyl) + "</white></gray>", "<#f5c542>Klik untuk menunjuk Raja Sylvamoor.</#f5c542>")));

        // Slot 25: Custom Enchant Tool & ACE Panel
        inventory.setItem(25, createActionItem(Material.ENCHANTED_BOOK, "<light_purple><bold>Apexsions Custom Enchants</bold></light_purple>",
                List.of("<gray>Akses admin sihir dan batas enchant:</gray>",
                        "<dark_gray>·</dark_gray> <white>Buka Admin Hub /ace</white>",
                        "<dark_gray>·</dark_gray> <white>Batas Enchant (" + plugin.getConfigManager().getEnchantMultiplier() + "x batas vanilla)</white>",
                        "",
                        "<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Buka Panel /ace</white>",
                        "<aqua>Klik Kanan</aqua> <dark_gray>·</dark_gray> <white>Panduan /enchant</white>")));

        // Slot 28: Level Rewards Editor
        inventory.setItem(28, createActionItem(Material.CHEST, "<#f5c542><bold>Kelola Hadiah Level</bold></#f5c542>",
                List.of("<gray>Kelola hadiah Level 1-100 via Drag & Drop item.</gray>", "<#f5c542>Klik untuk membuka Editor Hadiah Level.</#f5c542>")));

        // Row 4: Spawn & System Configs (Slots 29..34)
        inventory.setItem(29, createActionItem(Material.BEACON, "<light_purple><bold>Atur Spawn Lobby</bold></light_purple>",
                List.of("<gray>Tetapkan titik spawn lobby pada posisimu.</gray>", "<#f5c542>Klik untuk menyimpan lokasi.</#f5c542>")));

        inventory.setItem(30, createActionItem(Material.GOLD_INGOT, "<#f5c542><bold>Ibu Kota Zenithar</bold></#f5c542>",
                List.of("<gray>Ibu kota kerajaan Zenithar.</gray>",
                        "",
                        "<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Teleport ke Ibu Kota</white>",
                        "<red>Shift + Klik Kanan</red> <dark_gray>·</dark_gray> <white>Atur spawn di sini</white>")));

        inventory.setItem(31, createActionItem(Material.FIRE_CHARGE, "<red><bold>Ibu Kota Solterra</bold></red>",
                List.of("<gray>Ibu kota kerajaan Solterra.</gray>",
                        "",
                        "<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Teleport ke Ibu Kota</white>",
                        "<red>Shift + Klik Kanan</red> <dark_gray>·</dark_gray> <white>Atur spawn di sini</white>")));

        inventory.setItem(32, createActionItem(Material.LILY_PAD, "<green><bold>Ibu Kota Sylvamoor</bold></green>",
                List.of("<gray>Ibu kota kerajaan Sylvamoor.</gray>",
                        "",
                        "<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Teleport ke Ibu Kota</white>",
                        "<red>Shift + Klik Kanan</red> <dark_gray>·</dark_gray> <white>Atur spawn di sini</white>")));

        inventory.setItem(33, createActionItem(Material.COMPASS, "<aqua><bold>Uji Coba Kingdom RTP</bold></aqua>",
                List.of("<gray>Teleport acak di wilayah kerajaan pemain.</gray>", "<#f5c542>Klik untuk uji coba RTP.</#f5c542>")));

        inventory.setItem(34, createActionItem(Material.REDSTONE, "<red><bold>Muat Ulang ApexsionsCore</bold></red>",
                List.of("<gray>Muat ulang seluruh berkas konfigurasi Core.</gray>", "<#f5c542>Klik untuk memuat ulang.</#f5c542>")));

        // Row 5 (37..40): Rank Switcher, Weapons 3D, Cosmetics 3D, Phase Gate
        inventory.setItem(37, createActionItem(Material.NAME_TAG, "<#f5c542><bold>Rank Switcher & Tester</bold></#f5c542>",
                List.of(
                        "<gray>Uji cepat 12 rank resmi & preview badge card.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Rank Switcher</white>"
                )));

        int weaponCount = plugin.getLegendaryWeaponManager() != null
                ? plugin.getLegendaryWeaponManager().getAllWeapons().size()
                : 0;
        inventory.setItem(38, createActionItem(Material.NETHERITE_SWORD, bedrockViewer ? 0 : 5001,
                "<#f5c542><bold>Armory Senjata</bold></#f5c542>",
                List.of(
                        "<gray>Katalog <white>" + weaponCount + " senjata & tool</white> berhalaman.</gray>",
                        "<gray>Ambil langsung, beri ke pemain & paksa evolusi.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Armory (/weapon)</white>"
                )));

        int cosmeticCount = plugin.getCosmeticsManager() != null
                ? plugin.getCosmeticsManager().getAllCosmetics().size()
                : 0;
        inventory.setItem(39, createActionItem(bedrockViewer ? Material.ELYTRA : Material.PAPER, bedrockViewer ? 0 : 7001,
                "<light_purple><bold>Koleksi Kosmetik</bold></light_purple>",
                List.of(
                        "<gray>Kelola & uji <white>" + cosmeticCount + " kosmetik</white> (Sayap, Mahkota, Aura).</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka /cosmetics</white>"
                )));

        PhaseGateManager gate = plugin.getPhaseGateManager();
        List<String> gateLore = new ArrayList<>();
        if (gate != null) {
            gateLore.add("<gray>Fase:</gray> <white>" + gate.getPhaseDisplayName() + "</white>");
            gateLore.add("<gray>Nether:</gray> " + (gate.isNetherLocked() ? "<red>TERSEGEL</red>" : "<green>TERBUKA</green>")
                    + " <dark_gray>·</dark_gray> <gray>End:</gray> " + (gate.isEndLocked() ? "<red>TERSEGEL</red>" : "<green>TERBUKA</green>"));
            gateLore.add("");
            gateLore.add("<#f5c542>▸ Klik Kiri</#f5c542> <white>Toggle Segel Nether</white>");
            gateLore.add("<aqua>▸ Klik Kanan</aqua> <white>Toggle Segel The End</white>");
        } else {
            gateLore.add("<red>PhaseGateManager belum aktif.</red>");
        }
        inventory.setItem(40, createActionItem(Material.END_PORTAL_FRAME, "<light_purple><bold>Segel Dimensi</bold></light_purple>", gateLore));

        // Slot 41: Daily Login Rewards Admin Editor
        inventory.setItem(41, createActionItem(Material.SUNFLOWER,
                "<#f5c542><bold>Kelola Hadiah Daily</bold></#f5c542>",
                List.of(
                        "<gray>Atur hadiah Login Streak 7 hari (/daily):</gray>",
                        "<dark_gray>·</dark_gray> <white>Rupiah, Core XP, Umpan & Crate Key</white>",
                        "<dark_gray>·</dark_gray> <white>Tersimpan di daily-rewards-config.yml</white>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Editor Hadiah Daily</white>"
                )));

        // Slot 49: Back to Master Hub
        ItemStack backBtn = createActionItem(Material.OAK_DOOR, "<gray><bold>Kembali ke Admin Hub</bold></gray>",
                List.of("<gray>Kembali ke menu utama panel administrasi.</gray>"));
        inventory.setItem(49, backBtn);
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 49) { // Back to Hub
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            new MasterAdminGUI(plugin, player).open();
            return;
        }

        if (slot == 19) { // Kits Management
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            player.closeInventory();
            new com.apexsions.core.kit.KitAdminListGUI(plugin, player).open();
            return;
        }

        if (slot == 20) { // Warp Admin GUI
            player.closeInventory();
            new WarpAdminGUI(plugin, player).open();
            return;
        }

        if (slot == 21) { // Set King Zenithar
            plugin.getAdminChatInputManager().startSession(player,
                    "Ketik nama pemain untuk dinobatkan sebagai Raja Zenithar:",
                    kingName -> {
                        player.performCommand("kingdom setking ZENITHAR " + kingName);
                        open();
                    },
                    this::open
            );
            return;
        }

        if (slot == 22) { // Kingdom War
            if (plugin.getWarManager().isWarActive()) {
                plugin.getWarManager().stopWar();
                player.sendMessage(mm.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <green>Perang kerajaan dihentikan oleh admin.</green>"));
            } else {
                List<Region> list = new ArrayList<>(plugin.getRegionManager().getRegions());
                if (list.size() >= 2) {
                    plugin.getWarManager().startWar(list.get(0), list.get(1), 30);
                    player.sendMessage(mm.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Perang kerajaan dideklarasikan selama 30 menit.</red>"));
                } else {
                    player.sendMessage(mm.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Dibutuhkan minimal 2 kerajaan untuk memulai perang.</red>"));
                }
            }
            player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7f, 1.0f);
            buildGUI();
            return;
        }

        if (slot == 23) { // Set King Solterra
            plugin.getAdminChatInputManager().startSession(player,
                    "Ketik nama pemain untuk dinobatkan sebagai Raja Solterra:",
                    kingName -> {
                        player.performCommand("kingdom setking SOLTERRA " + kingName);
                        open();
                    },
                    this::open
            );
            return;
        }

        if (slot == 24) { // Set King Sylvamoor
            plugin.getAdminChatInputManager().startSession(player,
                    "Ketik nama pemain untuk dinobatkan sebagai Raja Sylvamoor:",
                    kingName -> {
                        player.performCommand("kingdom setking SYLVAMOOR " + kingName);
                        open();
                    },
                    this::open
            );
            return;
        }

        if (slot == 25) { // Custom Enchant Tool & ACE Hub
            if (event.isRightClick()) {
                player.closeInventory();
                player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.8f, 1.2f);
                player.sendMessage(mm.deserialize("<#f5c542><bold>Panduan Custom Enchant</bold></#f5c542>"));
                player.sendMessage(mm.deserialize("<gray>Pegang item di tangan utama, lalu jalankan perintah:</gray>"));
                player.sendMessage(mm.deserialize("<#f5c542>/enchant <enchantment> <level></#f5c542> <dark_gray>·</dark_gray> <gray>contoh: /enchant sharpness 20</gray>"));
                player.sendMessage(mm.deserialize("<#f5c542>/enchant <player> <enchantment> <level></#f5c542> <dark_gray>·</dark_gray> <gray>contoh: /enchant " + player.getName() + " protection 12</gray>"));
                player.sendMessage(mm.deserialize("<#f5c542>/enchant remove <enchantment></#f5c542> <dark_gray>·</dark_gray> <gray>atau level 0 untuk menghapus enchant</gray>"));
                player.sendMessage(mm.deserialize("<gray>Batas level: <#f5c542>" + plugin.getConfigManager().getEnchantMultiplier() + "x batas vanilla</#f5c542> (Protection: 12, Mending: 4, Sharpness: 20).</gray>"));
            } else {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                player.closeInventory();
                player.performCommand("ace");
            }
            return;
        }

        if (slot == 28) { // Level Rewards Editor
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            player.openInventory(new AdminLevelRewardListGUI(plugin, player, 1).getInventory());
            return;
        }

        if (slot == 29) { // Set Lobby Spawn
            player.performCommand("ac setlobby");
            return;
        }

        if (slot == 30) { // Zenithar
            if (event.isShiftClick() && event.isRightClick()) {
                player.performCommand("ac setspawn ZENITHAR");
            } else {
                player.closeInventory();
                player.performCommand("ac spawn ZENITHAR");
            }
            return;
        }

        if (slot == 31) { // Solterra
            if (event.isShiftClick() && event.isRightClick()) {
                player.performCommand("ac setspawn SOLTERRA");
            } else {
                player.closeInventory();
                player.performCommand("ac spawn SOLTERRA");
            }
            return;
        }

        if (slot == 32) { // Sylvamoor
            if (event.isShiftClick() && event.isRightClick()) {
                player.performCommand("ac setspawn SYLVAMOOR");
            } else {
                player.closeInventory();
                player.performCommand("ac spawn SYLVAMOOR");
            }
            return;
        }

        if (slot == 33) { // Kingdom RTP
            player.closeInventory();
            plugin.getKingdomRtpService().executeRtp(player);
            return;
        }

        if (slot == 34) { // Reload Core
            plugin.getConfigManager().reload();
            if (plugin.getDailyRewardManager() != null) {
                plugin.getDailyRewardManager().loadRewardsConfig();
            }
            player.sendMessage(mm.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <green>ApexsionsCore berhasil dimuat ulang.</green>"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
            buildGUI();
            return;
        }

        if (slot == 37) { // Admin Rank Switcher
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new AdminRankSwitcherGUI(plugin, player).open();
            return;
        }

        if (slot == 38) { // 3D Weapons Armory
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new WeaponArmoryGUI(plugin, player, true).open();
            return;
        }

        if (slot == 39) { // 3D Cosmetics
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new CosmeticsMainGUI(plugin, player, true).open();
            return;
        }

        if (slot == 40) { // Phase Gate Toggle
            PhaseGateManager gate = plugin.getPhaseGateManager();
            if (gate != null) {
                if (event.isRightClick()) {
                    boolean nextLock = !gate.isEndLocked();
                    gate.setEndLocked(nextLock, true);
                    player.sendMessage(mm.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <gray>Portal The End kini "
                            + (nextLock ? "<red>DISEGEL</red>" : "<green>DIBUKA</green>") + ".</gray>"));
                } else {
                    boolean nextLock = !gate.isNetherLocked();
                    gate.setNetherLocked(nextLock, true);
                    player.sendMessage(mm.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <gray>Portal Nether kini "
                            + (nextLock ? "<red>DISEGEL</red>" : "<green>DIBUKA</green>") + ".</gray>"));
                }
                player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.2f);
                buildGUI();
            }
            return;
        }

        if (slot == 41) { // Daily Rewards Editor
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new AdminDailyRewardListGUI(plugin, player).open();
        }
    }

    private ItemStack createActionItem(Material mat, String name, List<String> loreLines) {
        return createActionItem(mat, 0, name, loreLines);
    }

    private ItemStack createActionItem(Material mat, int customModelData, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            if (customModelData > 0) {
                meta.setCustomModelData(customModelData);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
            List<Component> components = new ArrayList<>();
            for (String l : loreLines) {
                components.add(l.isEmpty() ? Component.empty() : mm.deserialize("<!i>" + l));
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
