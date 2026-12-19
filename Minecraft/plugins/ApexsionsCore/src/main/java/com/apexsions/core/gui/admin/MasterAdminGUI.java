package com.apexsions.core.gui.admin;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.cosmetics.gui.CosmeticsMainGUI;
import com.apexsions.core.phase.PhaseGateManager;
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
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 54-Slot Centralized Master Admin Hub (/ac, /admingui, /aa) connecting all 9 Apexsions plugins
 * plus 3D Weapons Armory, 3D Cosmetics, Rank Switcher, and Phase Gate controls.
 *
 * Symmetrical 2x7 module grid:
 * - Row 2 (19..25): Core, Player Manager, Chat, Economy, Shop, BattlePass, Crates
 * - Row 3 (28..34): Weapons 3D, Cosmetics 3D, Fishing 3D, Custom Enchants, Media, Rank Switcher, Phase Gate
 */
public class MasterAdminGUI implements InventoryHolder {

    public static final int SLOT_PROFILE = 0;
    public static final int SLOT_STATUS = 4;
    public static final int SLOT_RELOAD_ALL = 8;

    // Row 2: Core & Economy Suite (7 symmetrical slots)
    public static final int SLOT_CORE = 19;
    public static final int SLOT_PLAYERS = 20;
    public static final int SLOT_CHAT = 21;
    public static final int SLOT_ECONOMY = 22;
    public static final int SLOT_SHOP = 23;
    public static final int SLOT_BATTLEPASS = 24;
    public static final int SLOT_CRATES = 25;

    // Row 3: 3D Content, Magic & Server Controls (7 symmetrical slots)
    public static final int SLOT_WEAPONS = 28;
    public static final int SLOT_COSMETICS = 29;
    public static final int SLOT_FISHING = 30;
    public static final int SLOT_ENCHANTS = 31;
    public static final int SLOT_MEDIA = 32;
    public static final int SLOT_RANKS = 33;
    public static final int SLOT_PHASE_GATE = 34;

    // Footer Actions
    public static final int SLOT_HELP = 48;
    public static final int SLOT_CLOSE = 49;
    public static final int SLOT_PLAYER_MENU = 50;

    /**
     * Canonical layout registry for unit verification (ensures symmetrical 2x7 grid & unique icons).
     */
    public static Map<Integer, Material> getModuleSlotLayout() {
        Map<Integer, Material> map = new LinkedHashMap<>();
        map.put(SLOT_CORE, Material.NETHER_STAR);
        map.put(SLOT_PLAYERS, Material.SPYGLASS);
        map.put(SLOT_CHAT, Material.WRITABLE_BOOK);
        map.put(SLOT_ECONOMY, Material.EMERALD);
        map.put(SLOT_SHOP, Material.GOLD_INGOT);
        map.put(SLOT_BATTLEPASS, Material.EXPERIENCE_BOTTLE);
        map.put(SLOT_CRATES, Material.ENDER_CHEST);

        map.put(SLOT_WEAPONS, Material.NETHERITE_SWORD);
        map.put(SLOT_COSMETICS, Material.ELYTRA);
        map.put(SLOT_FISHING, Material.FISHING_ROD);
        map.put(SLOT_ENCHANTS, Material.ENCHANTED_BOOK);
        map.put(SLOT_MEDIA, Material.PAINTING);
        map.put(SLOT_RANKS, Material.NAME_TAG);
        map.put(SLOT_PHASE_GATE, Material.END_PORTAL_FRAME);
        return map;
    }

    public static String resolveWeaponsSlotAction(boolean rightClick, boolean mmoItemsEnabled) {
        return (!rightClick && mmoItemsEnabled) ? "mi browse" : "armory_gui";
    }

    public static String resolveCosmeticsSlotAction(boolean rightClick, boolean oraxenEnabled) {
        return (rightClick && oraxenEnabled) ? "o inv" : "cosmetics_gui";
    }

    private static boolean isExternalPluginEnabled(String pluginName) {
        try {
            return Bukkit.getServer() != null && Bukkit.getPluginManager().isPluginEnabled(pluginName);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final boolean bedrockViewer;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public MasterAdminGUI(ApexsionsCorePlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.bedrockViewer = ResourcePackTracker.isBedrockPlayer(player.getUniqueId());
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#1e293b><bold>Apexsions · Admin Hub</bold></#1e293b>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack borderPane = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack accentPane = createGlass(Material.ORANGE_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack spacerPane = createGlass(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, borderPane);
            } else {
                inventory.setItem(i, spacerPane);
            }
        }
        inventory.setItem(1, accentPane);
        inventory.setItem(7, accentPane);
        inventory.setItem(46, accentPane);
        inventory.setItem(52, accentPane);

        // Header
        inventory.setItem(SLOT_PROFILE, createAdminProfileItem());
        inventory.setItem(SLOT_STATUS, createServerStatusItem());
        inventory.setItem(SLOT_RELOAD_ALL, createReloadAllItem());

        // --- Row 2 (19..25): Sistem Inti & Ekonomi ---
        inventory.setItem(SLOT_CORE, createModuleItem(Material.NETHER_STAR, 0,
                "<#f5c542><bold>ApexsionsCore</bold></#f5c542>",
                List.of(
                        "<gray>Kerajaan, Warp, Kit, Spawn, Perang & RTP.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Panel Core</white>"
                )));

        inventory.setItem(SLOT_PLAYERS, createModuleItem(Material.SPYGLASS, 0,
                "<aqua><bold>Manajer Pemain</bold></aqua>",
                List.of(
                        "<gray>Inspeksi saldo, level, kerajaan & moderasi.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Daftar Pemain</white>"
                )));

        inventory.setItem(SLOT_CHAT, createModuleItem(Material.WRITABLE_BOOK, 0,
                "<aqua><bold>ApexsionsChat</bold></aqua>",
                List.of(
                        "<gray>Laporan staf, mute global, siaran & chat game.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Panel Chat</white>"
                )));

        inventory.setItem(SLOT_ECONOMY, createModuleItem(Material.EMERALD, 0,
                "<green><bold>ApexsionsEconomy</bold></green>",
                List.of(
                        "<gray>Saldo Rupiah & Diamond, Lelang (/ah), Peringkat.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Panel Ekonomi</white>"
                )));

        inventory.setItem(SLOT_SHOP, createModuleItem(Material.GOLD_INGOT, 0,
                "<#f5c542><bold>ApexsionsShop</bold></#f5c542>",
                List.of(
                        "<gray>Toko Kerajaan, tren harga & Market Boom/Resesi.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Panel Shop</white>"
                )));

        inventory.setItem(SLOT_BATTLEPASS, createModuleItem(Material.EXPERIENCE_BOTTLE, 0,
                "<light_purple><bold>ApexsionsBattlepass</bold></light_purple>",
                List.of(
                        "<gray>Atur tier, beri pass premium & reset quest.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Panel BattlePass</white>"
                )));

        inventory.setItem(SLOT_CRATES, createModuleItem(Material.ENDER_CHEST, 0,
                "<#f5c542><bold>ApexsionsCrates</bold></#f5c542>",
                List.of(
                        "<gray>Editor crate, hadiah, kunci & toko kunci.</gray>",
                        "",
                        "<#f5c542>▸ Klik Kiri</#f5c542> <white>Buka Editor Crate</white>",
                        "<aqua>▸ Klik Kanan</aqua> <white>Admin Toko Kunci</white>"
                )));

        // --- Row 3 (28..34): Konten 3D, Sihir & Kontrol Server ---
        int weaponCount = plugin.getLegendaryWeaponManager() != null
                ? plugin.getLegendaryWeaponManager().getAllWeapons().size()
                : 0;
        boolean mmoItemsEnabled = isExternalPluginEnabled("MMOItems");
        inventory.setItem(SLOT_WEAPONS, createModuleItem(Material.NETHERITE_SWORD, bedrockViewer ? 0 : 5001,
                "<#f5c542><bold>Senjata 3D & MMOItems</bold></#f5c542>",
                mmoItemsEnabled
                        ? List.of(
                                "<gray>Katalog RPG <white>" + weaponCount + " senjata & tool 3D</white> + 33 skill pro.</gray>",
                                "<gray>Didukung penuh <aqua>MMOItems + MythicMobs</aqua>.</gray>",
                                "",
                                "<#f5c542>▸ Klik Kiri</#f5c542> <white>Katalog MMOItems (/mi browse)</white>",
                                "<aqua>▸ Klik Kanan</aqua> <white>Armory Legacy (/weapon)</white>"
                        )
                        : List.of(
                                "<gray>Katalog <white>" + weaponCount + " senjata & tool 3D</white> berhalaman.</gray>",
                                "<gray>Ambil 1 klik, beri ke pemain & paksa evolusi.</gray>",
                                "",
                                "<#f5c542>▸ Klik</#f5c542> <white>Buka Armory (/weapon)</white>"
                        )));

        int cosmeticCount = plugin.getCosmeticsManager() != null
                ? plugin.getCosmeticsManager().getAllCosmetics().size()
                : 0;
        boolean oraxenEnabled = isExternalPluginEnabled("Oraxen");
        inventory.setItem(SLOT_COSMETICS, createModuleItem(bedrockViewer ? Material.ELYTRA : Material.PAPER, bedrockViewer ? 0 : 7001,
                oraxenEnabled ? "<light_purple><bold>Kosmetik 3D & Oraxen</bold></light_purple>" : "<light_purple><bold>Kosmetik 3D</bold></light_purple>",
                oraxenEnabled
                        ? List.of(
                                "<gray>Koleksi <white>" + cosmeticCount + " kosmetik</white> (Sayap 0ms, Mahkota, Armor).</gray>",
                                "",
                                "<#f5c542>▸ Klik Kiri</#f5c542> <white>Lemari Kosmetik (/cosmetics)</white>",
                                "<aqua>▸ Klik Kanan</aqua> <white>Katalog Oraxen (/o inv)</white>"
                        )
                        : List.of(
                                "<gray>Koleksi <white>" + cosmeticCount + " kosmetik</white> (Sayap, Mahkota, Armor, Aura).</gray>",
                                "",
                                "<#f5c542>▸ Klik</#f5c542> <white>Buka Lemari Kosmetik (/cosmetics)</white>"
                        )));

        inventory.setItem(SLOT_FISHING, createModuleItem(Material.FISHING_ROD, 0,
                "<aqua><bold>ApexsionsFishing</bold></aqua>",
                List.of(
                        "<gray>Joran 3D, pelampung, kolam & brankas ikan.</gray>",
                        "",
                        "<#f5c542>▸ Klik Kiri</#f5c542> <white>Panel Admin Fishing</white>",
                        "<aqua>▸ Klik Kanan</aqua> <white>Rod Creator (/fish creator)</white>"
                )));

        inventory.setItem(SLOT_ENCHANTS, createModuleItem(Material.ENCHANTED_BOOK, 0,
                "<light_purple><bold>Custom Enchants</bold></light_purple>",
                List.of(
                        "<gray>Katalog sihir, harga tier & pembuat item (/ace).</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Panel /ace</white>"
                )));

        inventory.setItem(SLOT_MEDIA, createModuleItem(Material.PAINTING, 0,
                "<#f5c542><bold>ApexsionsMedia</bold></#f5c542>",
                List.of(
                        "<gray>Banner peta interaktif, tautan URL & hover glow.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Panel Media</white>"
                )));

        inventory.setItem(SLOT_RANKS, createModuleItem(Material.NAME_TAG, 0,
                "<#f5c542><bold>Rank Switcher & Tester</bold></#f5c542>",
                List.of(
                        "<gray>Uji cepat 11 rank resmi & preview badge card.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka Rank Switcher</white>"
                )));

        inventory.setItem(SLOT_PHASE_GATE, createPhaseGateItem());

        // Footer
        inventory.setItem(SLOT_HELP, createModuleItem(Material.BOOK, 0,
                "<yellow><bold>Panduan Perintah /ac</bold></yellow>",
                List.of(
                        "<gray>Tampilkan daftar ringkas perintah chat admin.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Kirim /ac help ke chat</white>"
                )));

        inventory.setItem(SLOT_CLOSE, createModuleItem(Material.BARRIER, 0,
                "<red><bold>Tutup Panel</bold></red>",
                List.of("<gray>Keluar dari Admin Hub.</gray>")));

        inventory.setItem(SLOT_PLAYER_MENU, createModuleItem(Material.COMPASS, 0,
                "<aqua><bold>Menu Pemain (/menu)</bold></aqua>",
                List.of(
                        "<gray>Pratinjau menu utama yang dilihat pemain biasa.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Buka /menu</white>"
                )));
    }

    private ItemStack createPhaseGateItem() {
        PhaseGateManager gate = plugin.getPhaseGateManager();
        List<String> lore = new ArrayList<>();
        if (gate != null) {
            lore.add("<gray>Fase Aktif:</gray> <white>" + gate.getPhaseDisplayName() + "</white>");
            lore.add("<gray>Nether:</gray> " + (gate.isNetherLocked() ? "<red>TERSEGEL</red>" : "<green>TERBUKA</green>")
                    + " <dark_gray>·</dark_gray> <gray>End:</gray> " + (gate.isEndLocked() ? "<red>TERSEGEL</red>" : "<green>TERBUKA</green>"));
            lore.add("");
            lore.add("<#f5c542>▸ Klik Kiri</#f5c542> <white>Toggle Segel Nether</white>");
            lore.add("<aqua>▸ Klik Kanan</aqua> <white>Toggle Segel The End</white>");
            lore.add("<gray>Ganti preset: /ac portal phase <1-4></gray>");
        } else {
            lore.add("<red>PhaseGateManager belum aktif.</red>");
        }
        return createModuleItem(Material.END_PORTAL_FRAME, 0,
                "<light_purple><bold>Segel Dimensi (Phase Gate)</bold></light_purple>",
                lore);
    }

    private ItemStack createAdminProfileItem() {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        if (item.getItemMeta() instanceof SkullMeta meta) {
            meta.setPlayerProfile(player.getPlayerProfile());
            meta.displayName(mm.deserialize("<!i><aqua><bold>Profil Administrator</bold></aqua>"));
            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<!i><gray>Nama:</gray> <white>" + player.getName() + "</white>"));
            lore.add(mm.deserialize("<!i><gray>Akses:</gray> " + (player.isOp() ? "<green>Penuh (OP)</green>" : "<aqua>Admin Hub</aqua>")));
            String lvl = plugin.getPlayerDataService() != null
                    ? plugin.getPlayerDataService().getCached(player.getUniqueId()).map(d -> String.valueOf(d.getLevel())).orElse("1")
                    : "1";
            lore.add(mm.deserialize("<!i><gray>Level:</gray> <#f5c542>" + lvl + "</#f5c542>"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createServerStatusItem() {
        ItemStack item = new ItemStack(Material.BEACON);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i><#f5c542><bold>Status Server Apexsions</bold></#f5c542>"));
            List<Component> lore = new ArrayList<>();

            MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
            MemoryUsage heap = memoryBean.getHeapMemoryUsage();
            long usedMB = heap.getUsed() / (1024 * 1024);
            long maxMB = heap.getMax() / (1024 * 1024);

            lore.add(mm.deserialize("<!i><gray>Memori RAM:</gray> <white>" + usedMB + " MB</white> <dark_gray>/</dark_gray> <#f5c542>" + maxMB + " MB</#f5c542>"));
            int totalOnline = Bukkit.getOnlinePlayers().size();
            int vanishedCount = plugin.getVanishManager() != null ? plugin.getVanishManager().getVanishedCount() : 0;
            String onlineTxt = totalOnline + (vanishedCount > 0 ? " <gray>(" + (totalOnline - vanishedCount) + " Publik + " + vanishedCount + " Vanished)</gray>" : "");
            lore.add(mm.deserialize("<!i><gray>Pemain Online:</gray> <green><bold>" + onlineTxt + "</bold></green>"));
            lore.add(mm.deserialize("<!i><gray>Status Perang:</gray> " + (plugin.getWarManager().isWarActive() ? "<red><bold>Aktif</bold></red>" : "<green>Damai</green>")));
            if (plugin.getPhaseGateManager() != null) {
                lore.add(mm.deserialize("<!i><gray>Fase Dunia:</gray> <aqua>" + plugin.getPhaseGateManager().getPhaseDisplayName() + "</aqua>"));
            }
            lore.add(mm.deserialize("<!i><gray>Suite Plugin:</gray> <green>9/9 Plugin Terintegrasi</green>"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createReloadAllItem() {
        return createModuleItem(Material.RECOVERY_COMPASS, 0,
                "<red><bold>Muat Ulang Semua Plugin</bold></red>",
                List.of(
                        "<gray>Reload konfigurasi seluruh 9 plugin Apexsions.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Muat ulang sekarang</white>"
                ));
    }

    private ItemStack createModuleItem(Material mat, int customModelData, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            if (customModelData > 0) {
                meta.setCustomModelData(customModelData);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_DYE);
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

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            return;
        }

        if (slot == SLOT_CLOSE) {
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        if (slot == SLOT_HELP) {
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.1f);
            player.performCommand("ac help");
            return;
        }

        if (slot == SLOT_PLAYER_MENU) {
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            player.performCommand("menu");
            return;
        }

        if (slot == SLOT_RELOAD_ALL) {
            player.closeInventory();
            player.performCommand("ac reload");
            player.performCommand("apexsionschat reload");
            player.performCommand("eco reload");
            player.performCommand("abp reload");
            player.performCommand("shop reload");
            player.performCommand("media reload");
            player.performCommand("crate reload");
            player.performCommand("ace reload");
            player.performCommand("fish reload");
            player.sendMessage(mm.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <green>Seluruh 9 plugin Apexsions berhasil dimuat ulang.</green>"));
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);
            return;
        }

        switch (slot) {
            case SLOT_CORE -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                new CoreAdminSubGUI(plugin, player).open();
            }
            case SLOT_PLAYERS -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                new PlayerManagerGUI(plugin, player).open();
            }
            case SLOT_CHAT -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                new ChatAdminSubGUI(plugin, player).open();
            }
            case SLOT_ECONOMY -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                new EconomyAdminSubGUI(plugin, player).open();
            }
            case SLOT_SHOP -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                new ShopAdminSubGUI(plugin, player).open();
            }
            case SLOT_BATTLEPASS -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                new BattlePassAdminSubGUI(plugin, player).open();
            }
            case SLOT_CRATES -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                player.closeInventory();
                if (event.isRightClick()) {
                    player.performCommand("crateshop admin");
                } else {
                    var mod = plugin.getAdminHubManager().getModule("crate");
                    if (mod.isPresent()) {
                        mod.get().open(player);
                    } else {
                        player.performCommand("crate editor");
                    }
                }
            }
            case SLOT_WEAPONS -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                String action = resolveWeaponsSlotAction(event.isRightClick(), isExternalPluginEnabled("MMOItems"));
                if ("mi browse".equals(action)) {
                    player.closeInventory();
                    player.performCommand("mi browse");
                } else {
                    new WeaponArmoryGUI(plugin, player, true).open();
                }
            }
            case SLOT_COSMETICS -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                String action = resolveCosmeticsSlotAction(event.isRightClick(), isExternalPluginEnabled("Oraxen"));
                if ("o inv".equals(action)) {
                    player.closeInventory();
                    player.performCommand("o inv");
                } else {
                    new CosmeticsMainGUI(plugin, player, true).open();
                }
            }
            case SLOT_FISHING -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                player.closeInventory();
                player.performCommand(event.isRightClick() ? "fish creator" : "fish admin");
            }
            case SLOT_ENCHANTS -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                player.closeInventory();
                player.performCommand("ace");
            }
            case SLOT_MEDIA -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                new MediaAdminSubGUI(plugin, player).open();
            }
            case SLOT_RANKS -> {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                new AdminRankSwitcherGUI(plugin, player).open();
            }
            case SLOT_PHASE_GATE -> {
                PhaseGateManager gate = plugin.getPhaseGateManager();
                if (gate == null) {
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                    return;
                }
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
            default -> {
                // Decorative glass / spacer
            }
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
